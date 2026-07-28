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

import java.util.List;

import org.eclipse.jdt.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/**
 * DTO for the {@code <prefix>/<slug>/supported} JSON payload published by the
 * toshiba2mqtt Python service.
 *
 * Example:
 *
 * <pre>
 * {"name":"Wohnzimmer","modes":["AUTO","COOL",...],"fan":["AUTO",...],
 *  "swing":["OFF",...],"power_select":["POWER_50",...],
 *  "merit_a":["OFF",...],"merit_b":["OFF",...],"air_pure_ion":["OFF"],
 *  "energy_report":true}
 * </pre>
 *
 * @author OpenClaw assistant - Initial contribution
 */
public class SupportedDTO {
    public @Nullable String name;
    public @Nullable List<String> modes;
    public @Nullable List<String> fan;
    public @Nullable List<String> swing;

    @SerializedName("power_select")
    public @Nullable List<String> powerSelect;

    @SerializedName("merit_a")
    public @Nullable List<String> meritA;

    @SerializedName("merit_b")
    public @Nullable List<String> meritB;

    @SerializedName("air_pure_ion")
    public @Nullable List<String> airPureIon;

    @SerializedName("energy_report")
    public @Nullable Boolean energyReport;
}
