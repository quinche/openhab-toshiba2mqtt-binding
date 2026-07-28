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
package org.openhab.binding.toshiba2mqtt.internal;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;

/**
 * Configuration for the {@link Toshiba2MqttBrokerHandler} bridge thing.
 *
 * @author OpenClaw assistant - Initial contribution
 */
@NonNullByDefault
public class Toshiba2MqttBrokerConfiguration {
    public String host = "";
    public int port = 1883;
    public boolean secure = false;
    public @Nullable String username;
    public @Nullable String password;
    public String prefix = "toshiba2mqtt";
    public int qos = 0;
    public @Nullable String clientId;
}
