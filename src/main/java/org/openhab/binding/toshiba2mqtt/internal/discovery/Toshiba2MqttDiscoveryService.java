/*
 * Copyright (c) 2010-2026 Contributors to the openHAB project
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
package org.openhab.binding.toshiba2mqtt.internal.discovery;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.openhab.binding.toshiba2mqtt.internal.Toshiba2MqttBindingConstants;
import org.openhab.binding.toshiba2mqtt.internal.Toshiba2MqttBrokerHandler;
import org.openhab.binding.toshiba2mqtt.internal.dto.SupportedDTO;
import org.openhab.core.config.discovery.AbstractThingHandlerDiscoveryService;
import org.openhab.core.config.discovery.DiscoveryResult;
import org.openhab.core.config.discovery.DiscoveryResultBuilder;
import org.openhab.core.io.transport.mqtt.MqttMessageSubscriber;
import org.openhab.core.thing.ThingTypeUID;
import org.openhab.core.thing.ThingUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;

/**
 * The {@link Toshiba2MqttDiscoveryService} listens on {@code <prefix>/+/supported}
 * (retained) topics that are published by the toshiba2mqtt Python service and
 * creates one discovery result per discovered AC unit, bound to the bridge.
 *
 * This uses the bridge-bound discovery pattern based on
 * {@link AbstractThingHandlerDiscoveryService}, the same base class used by
 * recent openHAB bindings (e.g. mielecloud). Instead of polling, it subscribes
 * to the retained MQTT topic through the bridge's own
 * {@link org.openhab.core.io.transport.mqtt.MqttBrokerConnection}.
 *
 * @author OpenClaw assistant - Initial contribution
 */
@NonNullByDefault
public class Toshiba2MqttDiscoveryService
        extends AbstractThingHandlerDiscoveryService<Toshiba2MqttBrokerHandler> implements MqttMessageSubscriber {

    private static final int DISCOVERY_TIMEOUT_SECONDS = 10;

    private final Logger logger = LoggerFactory.getLogger(Toshiba2MqttDiscoveryService.class);
    private final Gson gson = new Gson();

    private @Nullable String subscribedTopic;

    public Toshiba2MqttDiscoveryService() {
        super(Toshiba2MqttBrokerHandler.class, Toshiba2MqttBindingConstants.SUPPORTED_AC_THING_TYPES,
                DISCOVERY_TIMEOUT_SECONDS, true);
    }

    @Override
    public void initialize() {
        thingHandler.setDiscoveryService(this);
        super.initialize();
    }

    @Override
    public void dispose() {
        super.dispose();
        stopBackgroundScan();
        Toshiba2MqttBrokerHandler handler = thingHandler;
        if (handler != null) {
            handler.setDiscoveryService(null);
        }
    }

    private String supportedWildcardTopic() {
        return thingHandler.getPrefix() + "/+/" + Toshiba2MqttBindingConstants.TOPIC_SEG_SUPPORTED;
    }

    @Override
    protected void startScan() {
        startBackgroundScan();
    }

    @Override
    protected void startBackgroundDiscovery() {
        startBackgroundScan();
    }

    @Override
    protected void stopBackgroundDiscovery() {
        stopBackgroundScan();
    }

    /**
     * Subscribe to the retained supported-topic wildcard. Called both by the
     * discovery framework and by the bridge handler once the MQTT connection is up
     * (retained messages are re-delivered on each fresh subscription).
     */
    public synchronized void startBackgroundScan() {
        Toshiba2MqttBrokerHandler handler = thingHandler;
        if (handler == null) {
            return;
        }
        String topic = supportedWildcardTopic();
        String current = subscribedTopic;
        if (current != null && !current.equals(topic)) {
            handler.unsubscribe(current, this);
            subscribedTopic = null;
        }
        if (subscribedTopic == null) {
            handler.subscribe(topic, this);
            subscribedTopic = topic;
            logger.debug("Subscribed to discovery topic {}", topic);
        }
    }

    public synchronized void stopBackgroundScan() {
        Toshiba2MqttBrokerHandler handler = thingHandler;
        String current = subscribedTopic;
        if (handler != null && current != null) {
            handler.unsubscribe(current, this);
        }
        subscribedTopic = null;
    }

    @Override
    public void processMessage(String topic, byte[] payload) {
        Toshiba2MqttBrokerHandler handler = thingHandler;
        if (handler == null) {
            return;
        }
        String prefix = handler.getPrefix();
        // topic = <prefix>/<slug>/supported
        String expectedPrefix = prefix + "/";
        String expectedSuffix = "/" + Toshiba2MqttBindingConstants.TOPIC_SEG_SUPPORTED;
        if (!topic.startsWith(expectedPrefix) || !topic.endsWith(expectedSuffix)) {
            return;
        }
        String slug = topic.substring(expectedPrefix.length(), topic.length() - expectedSuffix.length());
        if (slug.isBlank() || slug.contains("/")) {
            return;
        }

        String json = new String(payload, StandardCharsets.UTF_8).trim();
        if (json.isEmpty()) {
            // Empty retained payload => unit removed. We do not remove things automatically.
            logger.debug("Empty supported payload for slug {}, ignoring", slug);
            return;
        }

        String name = slug;
        try {
            SupportedDTO dto = gson.fromJson(json, SupportedDTO.class);
            if (dto != null && dto.name != null && !dto.name.isBlank()) {
                name = dto.name;
            }
        } catch (JsonSyntaxException e) {
            logger.debug("Could not parse supported JSON for slug {}: {}", slug, e.getMessage());
        }

        ThingUID bridgeUID = handler.getThing().getUID();
        ThingTypeUID typeUID = Toshiba2MqttBindingConstants.THING_TYPE_AC;
        ThingUID thingUID = new ThingUID(typeUID, bridgeUID, slug);

        DiscoveryResult result = DiscoveryResultBuilder.create(thingUID).withBridge(bridgeUID)
                .withThingType(typeUID).withLabel("Toshiba AC " + name)
                .withProperty(Toshiba2MqttBindingConstants.CONFIG_SLUG, slug)
                .withProperty(Toshiba2MqttBindingConstants.PROPERTY_NAME, name)
                .withRepresentationProperty(Toshiba2MqttBindingConstants.CONFIG_SLUG).build();
        thingDiscovered(result);
        logger.debug("Discovered Toshiba AC unit: slug={} name={}", slug, name);
    }

    @Override
    public void activate(@Nullable Map<String, Object> config) {
        super.activate(config);
    }

    @Override
    public void deactivate() {
        super.deactivate();
    }
}
