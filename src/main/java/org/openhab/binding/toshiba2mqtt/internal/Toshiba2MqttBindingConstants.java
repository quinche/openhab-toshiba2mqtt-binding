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

import java.util.Set;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.openhab.core.thing.ThingTypeUID;

/**
 * The {@link Toshiba2MqttBindingConstants} class defines common constants, which are
 * used across the whole binding.
 *
 * @author OpenClaw assistant - Initial contribution
 */
@NonNullByDefault
public class Toshiba2MqttBindingConstants {

    public static final String BINDING_ID = "toshiba2mqtt";

    // List of all Thing Type UIDs
    public static final ThingTypeUID THING_TYPE_BROKER = new ThingTypeUID(BINDING_ID, "broker");
    public static final ThingTypeUID THING_TYPE_AC = new ThingTypeUID(BINDING_ID, "ac");

    public static final Set<ThingTypeUID> SUPPORTED_BRIDGE_THING_TYPES = Set.of(THING_TYPE_BROKER);
    public static final Set<ThingTypeUID> SUPPORTED_AC_THING_TYPES = Set.of(THING_TYPE_AC);
    public static final Set<ThingTypeUID> SUPPORTED_THING_TYPES = Set.of(THING_TYPE_BROKER, THING_TYPE_AC);

    // Thing configuration parameters
    public static final String CONFIG_SLUG = "slug";

    // Thing/Discovery properties
    public static final String PROPERTY_SLUG = "slug";
    public static final String PROPERTY_NAME = "name";

    // Channel IDs (must match thing-types.xml)
    public static final String CHANNEL_POWER = "power";
    public static final String CHANNEL_MODE = "mode";
    public static final String CHANNEL_TEMPERATURE = "temperature";
    public static final String CHANNEL_FAN = "fan";
    public static final String CHANNEL_SWING = "swing";
    public static final String CHANNEL_AIR_PURE_ION = "airPureIon";
    public static final String CHANNEL_MERIT_A = "meritA";
    public static final String CHANNEL_MERIT_B = "meritB";
    public static final String CHANNEL_POWER_SELECT = "powerSelect";
    public static final String CHANNEL_INDOOR_TEMPERATURE = "indoorTemperature";
    public static final String CHANNEL_OUTDOOR_TEMPERATURE = "outdoorTemperature";
    public static final String CHANNEL_SELF_CLEANING = "selfCleaning";
    public static final String CHANNEL_WIRELESS_LED = "wirelessLed";
    public static final String CHANNEL_ENERGY = "energy";
    public static final String CHANNEL_ENERGY_THIS_MONTH = "energyThisMonth";
    public static final String CHANNEL_ENERGY_MONTHLY = "energyMonthly";

    // MQTT attribute keys (as used by the toshiba2mqtt python service state JSON and
    // as the <attr> segment in per-attribute and set/<attr> topics)
    public static final String ATTR_POWER = "power";
    public static final String ATTR_MODE = "mode";
    public static final String ATTR_TEMPERATURE = "temperature";
    public static final String ATTR_FAN = "fan";
    public static final String ATTR_SWING = "swing";
    public static final String ATTR_AIR_PURE_ION = "air_pure_ion";
    public static final String ATTR_MERIT_A = "merit_a";
    public static final String ATTR_MERIT_B = "merit_b";
    public static final String ATTR_POWER_SELECT = "power_select";
    public static final String ATTR_INDOOR_TEMPERATURE = "indoor_temperature";
    public static final String ATTR_OUTDOOR_TEMPERATURE = "outdoor_temperature";
    public static final String ATTR_SELF_CLEANING = "self_cleaning";
    public static final String ATTR_WIRELESS_LED = "wireless_led";
    public static final String ATTR_ENERGY_WH = "energy_wh";
    public static final String ATTR_ENERGY_THIS_MONTH = "energy_this_month";
    public static final String ATTR_ENERGY_MONTHLY = "energy_monthly";

    // MQTT topic segments
    public static final String TOPIC_BRIDGE_STATE = "bridge/state";
    public static final String TOPIC_SEG_SUPPORTED = "supported";
    public static final String TOPIC_SEG_STATE = "state";
    public static final String TOPIC_SEG_AVAILABLE = "available";
    public static final String TOPIC_SEG_ENERGY_WH = "energy_wh";
    public static final String TOPIC_SEG_ENERGY_THIS_MONTH = "energy_this_month";
    public static final String TOPIC_SEG_ENERGY_MONTHLY = "energy_monthly";
    public static final String TOPIC_SEG_SET = "set";

    // MQTT payload constants
    public static final String PAYLOAD_ONLINE = "online";
    public static final String PAYLOAD_OFFLINE = "offline";
    public static final String PAYLOAD_ON = "ON";
    public static final String PAYLOAD_OFF = "OFF";
}
