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

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.openhab.binding.toshiba2mqtt.internal.dto.StateDTO;
import org.openhab.core.io.transport.mqtt.MqttMessageSubscriber;
import org.openhab.core.library.types.DecimalType;
import org.openhab.core.library.types.OnOffType;
import org.openhab.core.library.types.QuantityType;
import org.openhab.core.library.types.StringType;
import org.openhab.core.library.unit.SIUnits;
import org.openhab.core.library.unit.Units;
import org.openhab.core.thing.Bridge;
import org.openhab.core.thing.ChannelUID;
import org.openhab.core.thing.Thing;
import org.openhab.core.thing.ThingStatus;
import org.openhab.core.thing.ThingStatusDetail;
import org.openhab.core.thing.binding.BaseThingHandler;
import org.openhab.core.thing.binding.BridgeHandler;
import org.openhab.core.types.Command;
import org.openhab.core.types.RefreshType;
import org.openhab.core.types.State;
import org.openhab.core.types.UnDefType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;

/**
 * The {@link Toshiba2MqttAcHandler} represents a single Toshiba AC unit. It
 * subscribes to the unit's state topic (and its availability topic) through the
 * bridge's MQTT connection and translates channel commands into publishes on
 * {@code <prefix>/<slug>/set/<attr>}.
 *
 * The MQTT publish/subscribe usage mirrors the transport API used by the
 * official openHAB {@code mqtt} / {@code mqtt.homeassistant} bindings
 * ({@link MqttMessageSubscriber} + {@code MqttBrokerConnection.publish}).
 *
 * @author OpenClaw assistant - Initial contribution
 */
@NonNullByDefault
public class Toshiba2MqttAcHandler extends BaseThingHandler
        implements MqttMessageSubscriber, Toshiba2MqttBrokerHandler.ConnectionListener {

    private final Logger logger = LoggerFactory.getLogger(Toshiba2MqttAcHandler.class);
    private final Gson gson = new Gson();

    private Toshiba2MqttAcConfiguration config = new Toshiba2MqttAcConfiguration();
    private String slug = "";
    private @Nullable String stateTopic;
    private @Nullable String availableTopic;
    private @Nullable String energyTopic;
    private @Nullable String energyThisMonthTopic;
    private @Nullable String energyMonthlyTopic;

    public Toshiba2MqttAcHandler(Thing thing) {
        super(thing);
    }

    private @Nullable Toshiba2MqttBrokerHandler getBrokerHandler() {
        Bridge bridge = getBridge();
        if (bridge == null) {
            return null;
        }
        BridgeHandler handler = bridge.getHandler();
        if (handler instanceof Toshiba2MqttBrokerHandler brokerHandler) {
            return brokerHandler;
        }
        return null;
    }

    @Override
    public void initialize() {
        config = getConfigAs(Toshiba2MqttAcConfiguration.class);
        slug = config.slug.trim();
        if (slug.isEmpty()) {
            updateStatus(ThingStatus.OFFLINE, ThingStatusDetail.CONFIGURATION_ERROR, "Slug must be set");
            return;
        }

        Toshiba2MqttBrokerHandler broker = getBrokerHandler();
        if (broker == null) {
            updateStatus(ThingStatus.OFFLINE, ThingStatusDetail.BRIDGE_UNINITIALIZED, "Bridge missing");
            return;
        }

        String base = broker.getPrefix() + "/" + slug;
        stateTopic = base + "/" + Toshiba2MqttBindingConstants.TOPIC_SEG_STATE;
        availableTopic = base + "/" + Toshiba2MqttBindingConstants.TOPIC_SEG_AVAILABLE;
        energyTopic = base + "/" + Toshiba2MqttBindingConstants.TOPIC_SEG_ENERGY_WH;
        energyThisMonthTopic = base + "/" + Toshiba2MqttBindingConstants.TOPIC_SEG_ENERGY_THIS_MONTH;
        energyMonthlyTopic = base + "/" + Toshiba2MqttBindingConstants.TOPIC_SEG_ENERGY_MONTHLY;

        // Register as a connection listener. The broker calls onBrokerConnected()
        // now (if already connected) or as soon as the connection comes up, which
        // is the single deterministic place where we (re-)subscribe. This avoids
        // the previous race between initialize()/bridgeStatusChanged()/resubscribeAll
        // that could drop the retained energy_wh value.
        broker.registerConnectionListener(this);

        if (broker.isConnected()) {
            updateStatus(ThingStatus.ONLINE);
        } else {
            updateStatus(ThingStatus.OFFLINE, ThingStatusDetail.BRIDGE_OFFLINE, "Broker not connected");
        }
    }

    @Override
    public void onBrokerConnected() {
        Toshiba2MqttBrokerHandler broker = getBrokerHandler();
        if (broker == null) {
            return;
        }
        String s = stateTopic;
        String a = availableTopic;
        String e = energyTopic;
        String em = energyThisMonthTopic;
        String emo = energyMonthlyTopic;
        if (s != null) {
            broker.subscribe(s, this);
        }
        if (a != null) {
            broker.subscribe(a, this);
        }
        if (e != null) {
            broker.subscribe(e, this);
        }
        if (em != null) {
            broker.subscribe(em, this);
        }
        if (emo != null) {
            broker.subscribe(emo, this);
        }
        updateStatus(ThingStatus.ONLINE);
    }

    @Override
    public void dispose() {
        Toshiba2MqttBrokerHandler broker = getBrokerHandler();
        if (broker != null) {
            broker.unregisterConnectionListener(this);
            String s = stateTopic;
            String a = availableTopic;
            String e = energyTopic;
            String em = energyThisMonthTopic;
            String emo = energyMonthlyTopic;
            if (s != null) {
                broker.unsubscribe(s, this);
            }
            if (a != null) {
                broker.unsubscribe(a, this);
            }
            if (e != null) {
                broker.unsubscribe(e, this);
            }
            if (em != null) {
                broker.unsubscribe(em, this);
            }
            if (emo != null) {
                broker.unsubscribe(emo, this);
            }
        }
        super.dispose();
    }

    @Override
    public void handleCommand(ChannelUID channelUID, Command command) {
        if (command instanceof RefreshType) {
            // Retained topics push current state automatically on subscription; nothing to do.
            return;
        }

        Toshiba2MqttBrokerHandler broker = getBrokerHandler();
        if (broker == null) {
            logger.debug("Cannot handle command, no broker for {}", thing.getUID());
            return;
        }

        String channelId = channelUID.getId();
        @Nullable
        String attr = null;
        @Nullable
        String payload = null;

        switch (channelId) {
            case Toshiba2MqttBindingConstants.CHANNEL_POWER:
                attr = Toshiba2MqttBindingConstants.ATTR_POWER;
                payload = toOnOffPayload(command);
                break;
            case Toshiba2MqttBindingConstants.CHANNEL_AIR_PURE_ION:
                attr = Toshiba2MqttBindingConstants.ATTR_AIR_PURE_ION;
                payload = toOnOffPayload(command);
                break;
            case Toshiba2MqttBindingConstants.CHANNEL_MODE:
                attr = Toshiba2MqttBindingConstants.ATTR_MODE;
                payload = command.toString();
                break;
            case Toshiba2MqttBindingConstants.CHANNEL_FAN:
                attr = Toshiba2MqttBindingConstants.ATTR_FAN;
                payload = command.toString();
                break;
            case Toshiba2MqttBindingConstants.CHANNEL_SWING:
                attr = Toshiba2MqttBindingConstants.ATTR_SWING;
                payload = command.toString();
                break;
            case Toshiba2MqttBindingConstants.CHANNEL_MERIT_A:
                attr = Toshiba2MqttBindingConstants.ATTR_MERIT_A;
                payload = command.toString();
                break;
            case Toshiba2MqttBindingConstants.CHANNEL_MERIT_B:
                attr = Toshiba2MqttBindingConstants.ATTR_MERIT_B;
                payload = command.toString();
                break;
            case Toshiba2MqttBindingConstants.CHANNEL_POWER_SELECT:
                attr = Toshiba2MqttBindingConstants.ATTR_POWER_SELECT;
                payload = powerSelectPayload(command.toString());
                break;
            case Toshiba2MqttBindingConstants.CHANNEL_TEMPERATURE:
                attr = Toshiba2MqttBindingConstants.ATTR_TEMPERATURE;
                payload = temperaturePayload(command);
                break;
            default:
                logger.debug("Channel {} is read-only or unknown, ignoring command", channelId);
                return;
        }

        if (payload == null) {
            logger.debug("Could not derive payload for channel {} command {}", channelId, command);
            return;
        }

        String topic = broker.getPrefix() + "/" + slug + "/" + Toshiba2MqttBindingConstants.TOPIC_SEG_SET + "/" + attr;
        // Commands are not retained.
        broker.publish(topic, payload, false);
    }

    private @Nullable String toOnOffPayload(Command command) {
        if (command instanceof OnOffType onOff) {
            return onOff == OnOffType.ON ? Toshiba2MqttBindingConstants.PAYLOAD_ON
                    : Toshiba2MqttBindingConstants.PAYLOAD_OFF;
        }
        return null;
    }

    /**
     * Maps a power_select value to the numeric command payload (50/75/100) expected
     * by the Python service. Accepts either the raw number ("50") or the enum
     * ("POWER_50").
     */
    private @Nullable String powerSelectPayload(String value) {
        String v = value.trim().toUpperCase();
        if (v.startsWith("POWER_")) {
            v = v.substring("POWER_".length());
        }
        return switch (v) {
            case "50", "75", "100" -> v;
            default -> null;
        };
    }

    private @Nullable String temperaturePayload(Command command) {
        if (command instanceof QuantityType<?> quantity) {
            QuantityType<?> celsius = quantity.toUnit(SIUnits.CELSIUS);
            if (celsius == null) {
                logger.debug("Cannot convert temperature command {} to Celsius", command);
                return null;
            }
            return Integer.toString(celsius.intValue());
        }
        if (command instanceof DecimalType decimal) {
            return Integer.toString(decimal.intValue());
        }
        return null;
    }

    @Override
    public void processMessage(String topic, byte[] payload) {
        String value = new String(payload, StandardCharsets.UTF_8).trim();

        // Match by exact topic when known, but fall back to suffix matching so a
        // message is never dropped just because a topic field was not set yet at
        // the exact instant the (retained) message was delivered.
        if (matchesTopic(topic, availableTopic, Toshiba2MqttBindingConstants.TOPIC_SEG_AVAILABLE)) {
            if (Toshiba2MqttBindingConstants.PAYLOAD_ONLINE.equalsIgnoreCase(value)) {
                updateStatus(ThingStatus.ONLINE);
            } else if (Toshiba2MqttBindingConstants.PAYLOAD_OFFLINE.equalsIgnoreCase(value)) {
                updateStatus(ThingStatus.OFFLINE, ThingStatusDetail.COMMUNICATION_ERROR, "Unit reported offline");
            }
            return;
        }

        if (matchesTopic(topic, energyTopic, Toshiba2MqttBindingConstants.TOPIC_SEG_ENERGY_WH)) {
            updateEnergy(value);
            return;
        }

        if (matchesTopic(topic, energyThisMonthTopic,
                Toshiba2MqttBindingConstants.TOPIC_SEG_ENERGY_THIS_MONTH)) {
            updateEnergyThisMonth(value);
            return;
        }

        if (matchesTopic(topic, energyMonthlyTopic,
                Toshiba2MqttBindingConstants.TOPIC_SEG_ENERGY_MONTHLY)) {
            updateEnergyMonthly(value);
            return;
        }

        if (matchesTopic(topic, stateTopic, Toshiba2MqttBindingConstants.TOPIC_SEG_STATE)) {
            updateFromStateJson(value);
        }
    }

    /**
     * True if {@code topic} equals the resolved {@code expected} topic, or (as a
     * defensive fallback) ends with {@code /<slug>/<segment>} when the resolved
     * field is not available yet.
     */
    private boolean matchesTopic(String topic, @Nullable String expected, String segment) {
        if (expected != null) {
            return topic.equals(expected);
        }
        return topic.endsWith("/" + slug + "/" + segment);
    }

    private void updateEnergy(String value) {
        if (value.isEmpty()) {
            return;
        }
        try {
            BigDecimal wh = new BigDecimal(value);
            updateState(Toshiba2MqttBindingConstants.CHANNEL_ENERGY, new QuantityType<>(wh, Units.WATT_HOUR));
        } catch (NumberFormatException e) {
            logger.debug("Invalid energy_wh payload '{}': {}", value, e.getMessage());
        }
    }

    private void updateEnergyThisMonth(String value) {
        if (value.isEmpty()) {
            return;
        }
        try {
            BigDecimal wh = new BigDecimal(value);
            updateState(Toshiba2MqttBindingConstants.CHANNEL_ENERGY_THIS_MONTH,
                    new QuantityType<>(wh, Units.WATT_HOUR));
        } catch (NumberFormatException e) {
            logger.debug("Invalid energy_this_month payload '{}': {}", value, e.getMessage());
        }
    }

    private void updateEnergyMonthly(String value) {
        if (value.isEmpty()) {
            return;
        }
        // Published as JSON ({"year":..,"unit":"Wh","months":{"01":..}}); exposed
        // verbatim as a String so rules / UIs can parse the per-month detail.
        updateState(Toshiba2MqttBindingConstants.CHANNEL_ENERGY_MONTHLY, new StringType(value));
    }

    private void updateFromStateJson(String json) {
        if (json.isEmpty()) {
            return;
        }
        StateDTO state;
        try {
            state = gson.fromJson(json, StateDTO.class);
        } catch (JsonSyntaxException e) {
            logger.debug("Invalid state JSON for {}: {}", slug, e.getMessage());
            return;
        }
        if (state == null) {
            return;
        }

        updateSwitch(Toshiba2MqttBindingConstants.CHANNEL_POWER, state.power);
        updateStringChannel(Toshiba2MqttBindingConstants.CHANNEL_MODE, state.mode);
        updateTemperatureSetpoint(Toshiba2MqttBindingConstants.CHANNEL_TEMPERATURE, state.temperature);
        updateStringChannel(Toshiba2MqttBindingConstants.CHANNEL_FAN, state.fan);
        updateStringChannel(Toshiba2MqttBindingConstants.CHANNEL_SWING, state.swing);
        updateSwitch(Toshiba2MqttBindingConstants.CHANNEL_AIR_PURE_ION, state.airPureIon);
        updateStringChannel(Toshiba2MqttBindingConstants.CHANNEL_MERIT_A, state.meritA);
        updateStringChannel(Toshiba2MqttBindingConstants.CHANNEL_MERIT_B, state.meritB);
        updateStringChannel(Toshiba2MqttBindingConstants.CHANNEL_POWER_SELECT, state.powerSelect);
        updateTemperature(Toshiba2MqttBindingConstants.CHANNEL_INDOOR_TEMPERATURE, state.indoorTemperature);
        updateTemperature(Toshiba2MqttBindingConstants.CHANNEL_OUTDOOR_TEMPERATURE, state.outdoorTemperature);
        updateSwitch(Toshiba2MqttBindingConstants.CHANNEL_SELF_CLEANING, state.selfCleaning);
        updateSwitch(Toshiba2MqttBindingConstants.CHANNEL_WIRELESS_LED, state.wirelessLed);
    }

    private void updateSwitch(String channelId, @Nullable String value) {
        if (value == null) {
            return;
        }
        State state;
        if (Toshiba2MqttBindingConstants.PAYLOAD_ON.equalsIgnoreCase(value)) {
            state = OnOffType.ON;
        } else if (Toshiba2MqttBindingConstants.PAYLOAD_OFF.equalsIgnoreCase(value)) {
            state = OnOffType.OFF;
        } else {
            state = UnDefType.UNDEF;
        }
        updateState(channelId, state);
    }

    private void updateStringChannel(String channelId, @Nullable String value) {
        if (value == null) {
            return;
        }
        updateState(channelId, new StringType(value));
    }

    private void updateTemperatureSetpoint(String channelId, @Nullable Double value) {
        if (value == null) {
            return;
        }
        updateState(channelId, new QuantityType<>(value.intValue(), SIUnits.CELSIUS));
    }

    private void updateTemperature(String channelId, @Nullable Double value) {
        if (value == null) {
            return;
        }
        updateState(channelId, new QuantityType<>(value, SIUnits.CELSIUS));
    }

    @Override
    public void bridgeStatusChanged(org.openhab.core.thing.ThingStatusInfo bridgeStatusInfo) {
        // Subscriptions are handled centrally via onBrokerConnected() to avoid a
        // race that could drop retained values. Here we only reflect the bridge
        // status onto this thing; when the bridge comes ONLINE the broker will
        // (re-)fire onBrokerConnected() which performs the actual (re-)subscribe.
        if (bridgeStatusInfo.getStatus() == ThingStatus.ONLINE) {
            updateStatus(ThingStatus.ONLINE);
        } else {
            updateStatus(ThingStatus.OFFLINE, ThingStatusDetail.BRIDGE_OFFLINE);
        }
    }
}
