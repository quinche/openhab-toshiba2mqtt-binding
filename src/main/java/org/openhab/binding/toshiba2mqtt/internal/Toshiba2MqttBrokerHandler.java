/*
 * Copyright (c) 2010-2025 Contributors to the openHAB project
 *
 * See the NOTICE file(s) distributed with this work for additional
 * information.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * http://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.openhab.binding.toshiba2mqtt.internal;

import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.openhab.binding.toshiba2mqtt.internal.discovery.Toshiba2MqttDiscoveryService;
import org.openhab.core.io.transport.mqtt.MqttBrokerConnection;
import org.openhab.core.io.transport.mqtt.MqttConnectionObserver;
import org.openhab.core.io.transport.mqtt.MqttConnectionState;
import org.openhab.core.io.transport.mqtt.MqttMessageSubscriber;
import org.openhab.core.thing.Bridge;
import org.openhab.core.thing.ChannelUID;
import org.openhab.core.thing.ThingStatus;
import org.openhab.core.thing.ThingStatusDetail;
import org.openhab.core.thing.binding.BaseBridgeHandler;
import org.openhab.core.thing.binding.ThingHandlerService;
import org.openhab.core.types.Command;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The {@link Toshiba2MqttBrokerHandler} is the bridge handler. It opens its own
 * {@link MqttBrokerConnection} to the configured MQTT broker, subscribes to the
 * {@code <prefix>/+/supported} topic tree to feed auto-discovery and re-broadcasts
 * incoming messages to registered per-topic listeners (the AC handlers).
 *
 * The MQTT transport usage (MqttBrokerConnection + MqttMessageSubscriber +
 * MqttConnectionObserver) follows the pattern used by the official
 * {@code org.openhab.binding.mqtt} broker binding
 * ({@code AbstractBrokerHandler}) and the {@code mqtt.homeassistant} binding,
 * but here the connection is created directly from the bridge configuration
 * instead of being injected by a broker-discovery service.
 *
 * @author OpenClaw assistant - Initial contribution
 */
@NonNullByDefault
public class Toshiba2MqttBrokerHandler extends BaseBridgeHandler implements MqttConnectionObserver {

    private final Logger logger = LoggerFactory.getLogger(Toshiba2MqttBrokerHandler.class);

    private Toshiba2MqttBrokerConfiguration config = new Toshiba2MqttBrokerConfiguration();
    private @Nullable MqttBrokerConnection connection;

    /**
     * Registered listeners keyed by the fully-qualified MQTT topic (wildcards
     * allowed). The transport de-duplicates raw subscriptions per topic, so we
     * keep our own map to fan a message out to multiple listeners if needed.
     */
    private final ConcurrentHashMap<String, CopyOnWriteArrayList<MqttMessageSubscriber>> listeners = new ConcurrentHashMap<>();

    /**
     * Handlers that want to (re-)subscribe their topics whenever the broker
     * connection is (re-)established. Registered by the AC things.
     */
    private final CopyOnWriteArrayList<ConnectionListener> connectionListeners = new CopyOnWriteArrayList<>();

    private volatile @Nullable Toshiba2MqttDiscoveryService discoveryService;

    /**
     * Callback for child handlers that need to react to broker (re-)connections.
     * Implemented by the AC handlers so they can (re-)subscribe their topics at a
     * well-defined point in time (after their topic fields are set), which is what
     * makes retained-message delivery reliable across restarts.
     */
    public interface ConnectionListener {
        void onBrokerConnected();
    }

    public void registerConnectionListener(ConnectionListener listener) {
        connectionListeners.addIfAbsent(listener);
        // If we are already connected, fire immediately so a late-joining handler
        // still gets its (retained) subscriptions right away.
        if (isConnected()) {
            try {
                listener.onBrokerConnected();
            } catch (RuntimeException e) {
                logger.warn("Connection listener failed on immediate notify: {}", e.getMessage());
            }
        }
    }

    public void unregisterConnectionListener(ConnectionListener listener) {
        connectionListeners.remove(listener);
    }

    public Toshiba2MqttBrokerHandler(Bridge bridge) {
        super(bridge);
    }

    @Override
    public Collection<Class<? extends ThingHandlerService>> getServices() {
        return Set.of(Toshiba2MqttDiscoveryService.class);
    }

    public void setDiscoveryService(@Nullable Toshiba2MqttDiscoveryService discoveryService) {
        this.discoveryService = discoveryService;
    }

    /**
     * @return the configured topic prefix without a trailing slash, e.g. {@code toshiba2mqtt}.
     */
    public String getPrefix() {
        String p = config.prefix;
        while (p.endsWith("/")) {
            p = p.substring(0, p.length() - 1);
        }
        return p;
    }

    @Override
    public void handleCommand(ChannelUID channelUID, Command command) {
        // The bridge itself has no channels.
    }

    @Override
    public void initialize() {
        config = getConfigAs(Toshiba2MqttBrokerConfiguration.class);

        if (config.host.isBlank()) {
            updateStatus(ThingStatus.OFFLINE, ThingStatusDetail.CONFIGURATION_ERROR, "Broker host must be set");
            return;
        }

        updateStatus(ThingStatus.UNKNOWN);

        String clientId = config.clientId;
        if (clientId != null && clientId.isBlank()) {
            clientId = null;
        }

        MqttBrokerConnection localConnection = new MqttBrokerConnection(config.host, config.port, config.secure,
                clientId);
        localConnection.setCredentials(config.username, config.password);
        try {
            localConnection.setQos(config.qos);
        } catch (IllegalArgumentException e) {
            logger.warn("Invalid QoS {} for bridge {}, falling back to 0", config.qos, thing.getUID());
        }
        // Notify us of connection changes so we can go online/offline.
        localConnection.addConnectionObserver(this);
        this.connection = localConnection;

        // Connect asynchronously; connectionStateChanged() will set the thing status.
        localConnection.start().exceptionally(e -> {
            logger.debug("MQTT connection to {} failed: {}", config.host, e.getMessage());
            connectionStateChanged(MqttConnectionState.DISCONNECTED, e);
            return false;
        });
    }

    @Override
    public void connectionStateChanged(MqttConnectionState state, @Nullable Throwable error) {
        if (state == MqttConnectionState.CONNECTED) {
            // Let the AC handlers (re-)compute topics and register their listeners
            // BEFORE we flip to ONLINE. This is the single, deterministic point at
            // which subscriptions happen, so retained values (e.g. energy_wh) are
            // delivered reliably instead of racing against bridgeStatusChanged().
            for (ConnectionListener listener : connectionListeners) {
                try {
                    listener.onBrokerConnected();
                } catch (RuntimeException e) {
                    logger.warn("Connection listener failed: {}", e.getMessage());
                }
            }
            // (Re-)subscribe everything currently registered now that the client is up.
            resubscribeAll();
            updateStatus(ThingStatus.ONLINE);
            // Kick off discovery subscription.
            Toshiba2MqttDiscoveryService ds = discoveryService;
            if (ds != null) {
                ds.startBackgroundScan();
            }
        } else if (state == MqttConnectionState.CONNECTING) {
            updateStatus(ThingStatus.UNKNOWN);
        } else {
            if (error == null) {
                updateStatus(ThingStatus.OFFLINE);
            } else {
                updateStatus(ThingStatus.OFFLINE, ThingStatusDetail.COMMUNICATION_ERROR, error.getMessage());
            }
        }
    }

    private void resubscribeAll() {
        MqttBrokerConnection localConnection = connection;
        if (localConnection == null) {
            return;
        }
        listeners.forEach((topic, subs) -> subs.forEach(sub -> localConnection.subscribe(topic, sub)));
    }

    /**
     * Register a listener for a specific (possibly wildcard) topic. If the connection is
     * already established the subscription is performed immediately, otherwise it will be
     * (re-)performed once the connection comes up.
     */
    public void subscribe(String topic, MqttMessageSubscriber subscriber) {
        listeners.computeIfAbsent(topic, t -> new CopyOnWriteArrayList<>()).addIfAbsent(subscriber);
        MqttBrokerConnection localConnection = connection;
        if (localConnection != null && localConnection.connectionState() == MqttConnectionState.CONNECTED) {
            localConnection.subscribe(topic, subscriber);
        }
    }

    /**
     * Unregister a previously registered listener.
     */
    public void unsubscribe(String topic, MqttMessageSubscriber subscriber) {
        List<MqttMessageSubscriber> subs = listeners.get(topic);
        if (subs != null) {
            subs.remove(subscriber);
            if (subs.isEmpty()) {
                listeners.remove(topic);
            }
        }
        MqttBrokerConnection localConnection = connection;
        if (localConnection != null) {
            localConnection.unsubscribe(topic, subscriber);
        }
    }

    /**
     * Publish a UTF-8 string payload to the given topic.
     *
     * @param topic full topic
     * @param payload string payload
     * @param retain retain flag
     */
    public void publish(String topic, String payload, boolean retain) {
        MqttBrokerConnection localConnection = connection;
        if (localConnection == null) {
            logger.warn("Cannot publish to {} - no MQTT connection", topic);
            return;
        }
        localConnection.publish(topic, payload.getBytes(StandardCharsets.UTF_8), localConnection.getQos(), retain)
                .exceptionally(e -> {
                    logger.warn("Failed to publish to {}: {}", topic, e.getMessage());
                    return false;
                });
    }

    public boolean isConnected() {
        MqttBrokerConnection localConnection = connection;
        return localConnection != null && localConnection.connectionState() == MqttConnectionState.CONNECTED;
    }

    @Override
    public void dispose() {
        MqttBrokerConnection localConnection = connection;
        if (localConnection != null) {
            localConnection.removeConnectionObserver(this);
            localConnection.stop();
        }
        connection = null;
        listeners.clear();
        super.dispose();
    }
}
