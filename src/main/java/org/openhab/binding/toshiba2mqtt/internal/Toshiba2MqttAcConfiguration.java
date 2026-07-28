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

import org.eclipse.jdt.annotation.NonNullByDefault;

/**
 * Configuration for the {@link Toshiba2MqttAcHandler} thing.
 *
 * @author OpenClaw assistant - Initial contribution
 */
@NonNullByDefault
public class Toshiba2MqttAcConfiguration {
    /**
     * The MQTT slug of the AC unit (the {@code <slug>} segment of the topic tree,
     * e.g. {@code wohnzimmer}).
     */
    public String slug = "";
}
