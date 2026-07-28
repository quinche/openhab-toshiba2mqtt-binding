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
package org.openhab.binding.toshiba2mqtt.internal.dto;

import org.eclipse.jdt.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/**
 * DTO for the {@code <prefix>/<slug>/state} JSON payload published by the
 * toshiba2mqtt Python service.
 *
 * Example:
 *
 * <pre>
 * {"name":"Wohnzimmer","power":"ON","mode":"HEAT","temperature":21,
 *  "fan":"AUTO","swing":"OFF","air_pure_ion":"OFF","merit_a":"OFF",
 *  "merit_b":"OFF","power_select":"POWER_100","indoor_temperature":20.5,
 *  "outdoor_temperature":8.0,"self_cleaning":"OFF","wireless_led":"ON"}
 * </pre>
 *
 * Numeric fields are typed as Double so that both integer and decimal JSON
 * values parse cleanly; temperature setpoint is exposed as an integer by the
 * handler.
 *
 * @author OpenClaw assistant - Initial contribution
 */
public class StateDTO {
    public @Nullable String name;
    public @Nullable String power;
    public @Nullable String mode;
    public @Nullable Double temperature;
    public @Nullable String fan;
    public @Nullable String swing;

    @SerializedName("air_pure_ion")
    public @Nullable String airPureIon;

    @SerializedName("merit_a")
    public @Nullable String meritA;

    @SerializedName("merit_b")
    public @Nullable String meritB;

    @SerializedName("power_select")
    public @Nullable String powerSelect;

    @SerializedName("indoor_temperature")
    public @Nullable Double indoorTemperature;

    @SerializedName("outdoor_temperature")
    public @Nullable Double outdoorTemperature;

    @SerializedName("self_cleaning")
    public @Nullable String selfCleaning;

    @SerializedName("wireless_led")
    public @Nullable String wirelessLed;
}
