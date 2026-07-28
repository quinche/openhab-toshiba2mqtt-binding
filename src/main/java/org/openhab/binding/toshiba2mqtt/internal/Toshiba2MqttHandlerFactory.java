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
import org.openhab.core.thing.Bridge;
import org.openhab.core.thing.Thing;
import org.openhab.core.thing.ThingTypeUID;
import org.openhab.core.thing.binding.BaseThingHandlerFactory;
import org.openhab.core.thing.binding.ThingHandler;
import org.openhab.core.thing.binding.ThingHandlerFactory;
import org.osgi.service.component.annotations.Component;

/**
 * The {@link Toshiba2MqttHandlerFactory} is responsible for creating things and
 * thing handlers.
 *
 * @author OpenClaw assistant - Initial contribution
 */
@NonNullByDefault
@Component(configurationPid = "binding.toshiba2mqtt", service = ThingHandlerFactory.class)
public class Toshiba2MqttHandlerFactory extends BaseThingHandlerFactory {

    @Override
    public boolean supportsThingType(ThingTypeUID thingTypeUID) {
        return Toshiba2MqttBindingConstants.SUPPORTED_THING_TYPES.contains(thingTypeUID);
    }

    @Override
    protected @Nullable ThingHandler createHandler(Thing thing) {
        ThingTypeUID thingTypeUID = thing.getThingTypeUID();

        if (Toshiba2MqttBindingConstants.THING_TYPE_BROKER.equals(thingTypeUID)) {
            return new Toshiba2MqttBrokerHandler((Bridge) thing);
        } else if (Toshiba2MqttBindingConstants.THING_TYPE_AC.equals(thingTypeUID)) {
            return new Toshiba2MqttAcHandler(thing);
        }

        return null;
    }
}
