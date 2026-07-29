# Toshiba2MQTT Binding

This binding integrates Toshiba air conditioners into openHAB via the
[toshiba2mqtt](https://github.com/quinche/toshiba2mqtt) Python service, which
bridges Toshiba ACs to MQTT.

> **⚠️ Prerequisite — the [toshiba2mqtt](https://github.com/quinche/toshiba2mqtt) service.**
> This binding does **not** talk to Toshiba's cloud directly. It consumes the
> MQTT topics published by the companion **toshiba2mqtt** Python service, which
> handles the Toshiba cloud login and the Azure IoT Hub push channel. You must
> have that service running and connected to your MQTT broker first. Auto-discovery
> relies on its retained `<prefix>/+/supported` topics.

Unlike the generic MQTT binding, this binding opens **its own** MQTT connection
using the openHAB MQTT transport bundle
(`org.openhab.core.io.transport.mqtt.MqttBrokerConnection`) and provides
automatic discovery of AC units by listening to the retained
`<prefix>/+/supported` topics.

> **Status:** Built and running in production against openHAB **5.1.4**
> (parent POM `5.1.5-SNAPSHOT`, Java 21). Bridge + AC auto-discovery, control,
> live state, and energy reporting are verified working. Retained values are
> delivered reliably across restarts via a deterministic re-subscribe on broker
> (re)connect.

## Installation

**Option A — prebuilt JAR (quickest):** download the latest
`org.openhab.binding.toshiba2mqtt-*.jar` from the
[Releases](https://github.com/quinche/openhab-toshiba2mqtt-binding/releases)
page, drop it into `<openhab>/addons/`, and make sure the **MQTT Binding**
(which pulls in the `openhab-transport-mqtt` feature) is installed. Then set up
a bridge + things (see the example below).

**Option B — build it yourself:** see [BUILD.md](BUILD.md) for the full,
verified build & deploy procedure (build inside an `openhab-addons` checkout,
JDK 21 + Maven).

> Either way you also need the companion **toshiba2mqtt** service running and
> connected to the same MQTT broker (see prerequisite above).

## Reference bindings

The implementation was modelled on real, current bindings from the
[openhab/openhab-addons](https://github.com/openhab/openhab-addons) repository:

- **`org.openhab.binding.mqtt`** (`AbstractBrokerHandler`) — pattern for a
  `BaseBridgeHandler` that owns an `MqttBrokerConnection`, implements
  `MqttConnectionObserver`, and manages topic subscriptions. This binding's
  broker handler follows the same connect/observe/subscribe lifecycle, but
  creates the connection directly from bridge configuration instead of relying
  on the broker-discovery service used by the `mqtt` binding.
- **`org.openhab.binding.mqtt.generic` / `mqtt.homeassistant`** — pattern for
  `MqttMessageSubscriber` state consumers and `MqttBrokerConnection.publish(...)`
  for commands.
- **`org.openhab.binding.mielecloud`** — pattern for a bridge-bound discovery
  service based on `AbstractThingHandlerDiscoveryService<T>` and the
  `pom.xml` structure for openHAB 5.x add-ons.

The MQTT transport API (`MqttBrokerConnection`, `MqttMessageSubscriber`,
`MqttConnectionObserver`, `MqttWillAndTestament`) was verified directly against
`openhab-core` `main`.

## Supported Things

| Thing type | Kind   | Description                                             |
|------------|--------|---------------------------------------------------------|
| `broker`   | Bridge | MQTT connection to the toshiba2mqtt broker + discovery. |
| `ac`       | Thing  | A single Toshiba AC unit.                               |

## Discovery

1. Create and configure a `toshiba2mqtt:broker` bridge (host, port, credentials,
   prefix).
2. The bridge connects to the broker and subscribes to `<prefix>/+/supported`.
3. Because these topics are **retained**, every already-known unit is delivered
   immediately, and each produces an inbox discovery result of type `ac`.
4. Accept the unit from the inbox; the resulting thing is pre-populated with the
   `slug` (and the friendly `name` as a property).

## Bridge Configuration (`broker`)

| Parameter  | Type    | Required | Default        | Description                                    |
|------------|---------|----------|----------------|------------------------------------------------|
| `host`     | text    | yes      | –              | MQTT broker hostname/IP.                        |
| `port`     | integer | no       | `1883`         | MQTT broker port.                               |
| `secure`   | boolean | no       | `false`        | Use TLS/SSL.                                    |
| `username` | text    | no       | –              | MQTT username.                                  |
| `password` | text    | no       | –              | MQTT password.                                  |
| `prefix`   | text    | no       | `toshiba2mqtt` | MQTT topic prefix used by the service.          |
| `qos`      | integer | no       | `0`            | MQTT QoS (0/1/2).                               |
| `clientId` | text    | no       | –              | Fixed client ID; empty = auto-generated.        |

## Thing Configuration (`ac`)

| Parameter | Type | Required | Description                                    |
|-----------|------|----------|------------------------------------------------|
| `slug`    | text | yes      | The `<slug>` topic segment, e.g. `wohnzimmer`. |

## Channels

| Channel              | Item Type          | RO | Reads from                         | Writes to                        |
|----------------------|--------------------|----|------------------------------------|----------------------------------|
| `power`              | Switch             |    | `state.power`                      | `set/power` (`ON`/`OFF`)         |
| `mode`               | String             |    | `state.mode`                       | `set/mode`                       |
| `temperature`        | Number:Temperature |    | `state.temperature`                | `set/temperature` (integer °C)   |
| `fan`                | String             |    | `state.fan`                        | `set/fan`                        |
| `swing`              | String             |    | `state.swing`                      | `set/swing`                      |
| `airPureIon`         | Switch             |    | `state.air_pure_ion`               | `set/air_pure_ion` (`ON`/`OFF`)  |
| `meritA`             | String             |    | `state.merit_a`                    | `set/merit_a`                    |
| `meritB`             | String             |    | `state.merit_b`                    | `set/merit_b`                    |
| `powerSelect`        | String             |    | `state.power_select`               | `set/power_select` (`50/75/100`) |
| `indoorTemperature`  | Number:Temperature | ✓  | `state.indoor_temperature`         | –                                |
| `outdoorTemperature` | Number:Temperature | ✓  | `state.outdoor_temperature`        | –                                |
| `selfCleaning`       | Switch             | ✓  | `state.self_cleaning`              | –                                |
| `wirelessLed`        | Switch             | ✓  | `state.wireless_led`               | –                                |
| `energy`             | Number:Energy      | ✓  | `<prefix>/<slug>/energy_wh` (Wh)   | –                                |
| `energyThisMonth`    | Number:Energy      | ✓  | `<prefix>/<slug>/energy_this_month` (Wh) | –                          |
| `energyMonthly`      | String (JSON)      | ✓  | `<prefix>/<slug>/energy_monthly`   | –                                |

The handler primarily reads the consolidated `<prefix>/<slug>/state` JSON topic.
Availability is tracked via `<prefix>/<slug>/available`. Energy figures are read
from the dedicated numeric topics `<prefix>/<slug>/energy_wh` (year-to-date) and
`<prefix>/<slug>/energy_this_month` (current calendar month). `energyMonthly`
carries the raw per-month JSON (`{"year":2026,"unit":"Wh","months":{"01":..}}`)
for rules/UIs that want the full breakdown.

> These energy topics are published by the toshiba2mqtt service for units that
> report energy. Note: the Toshiba cloud only exposes **monthly** granularity
> (no hourly/daily), so `energyThisMonth` updates roughly every 10 minutes as a
> slow-moving cumulative counter that resets at the start of each month.

### Hourly counter recipe (derived in openHAB)

The cloud does not expose hourly energy, but you can derive a per-hour counter
from `energyThisMonth` (a monotonic within-month counter) with two Items and two
rules per unit. Requires persistence with `restoreOnStartup` so the baseline
survives restarts.

**Items:**

```java
Number:Energy Toshiba_Living_EnergyMonth   "Month [%.3f kWh]"    { channel="toshiba2mqtt:ac:local:living:energyThisMonth" }
Number:Energy Toshiba_Living_HourBaseline  "Baseline [%.3f kWh]"
Number:Energy Toshiba_Living_HourEnergy    "This hour [%.3f kWh]"
```

**Rules:**

```java
import org.openhab.core.library.types.QuantityType
import org.openhab.core.library.unit.Units

rule "Living hour counter update"
when
    Item Toshiba_Living_EnergyMonth changed
then
    val nowState = Toshiba_Living_EnergyMonth.state
    if (nowState instanceof QuantityType<?>) {
        val double nowWh = nowState.toUnit(Units.WATT_HOUR).doubleValue
        val baseState = Toshiba_Living_HourBaseline.state
        if (baseState instanceof QuantityType<?>) {
            val double baseWh = baseState.toUnit(Units.WATT_HOUR).doubleValue
            var double diff = nowWh - baseWh
            if (diff < 0) {      // month rollover: counter reset -> re-baseline
                Toshiba_Living_HourBaseline.postUpdate(QuantityType.valueOf(nowWh, Units.WATT_HOUR))
                diff = 0
            }
            Toshiba_Living_HourEnergy.postUpdate(QuantityType.valueOf(diff, Units.WATT_HOUR))
        } else {
            Toshiba_Living_HourBaseline.postUpdate(QuantityType.valueOf(nowWh, Units.WATT_HOUR))
            Toshiba_Living_HourEnergy.postUpdate(QuantityType.valueOf(0, Units.WATT_HOUR))
        }
    }
end

rule "Living hour counter reset"
when
    Time cron "0 0 * * * ?"   // every full hour
then
    val nowState = Toshiba_Living_EnergyMonth.state
    if (nowState instanceof QuantityType<?>) {
        val double nowWh = nowState.toUnit(Units.WATT_HOUR).doubleValue
        Toshiba_Living_HourBaseline.postUpdate(QuantityType.valueOf(nowWh, Units.WATT_HOUR))
        Toshiba_Living_HourEnergy.postUpdate(QuantityType.valueOf(0, Units.WATT_HOUR))
    }
end
```

`HourEnergy` tracks consumption since the top of the hour and resets to 0 every
full hour. Because the source updates ~every 10 min, the value moves in steps,
not continuously.

### `power_select` note

The `supported`/`state` topics use the enum form (`POWER_50`, `POWER_75`,
`POWER_100`), while the command topic (`set/power_select`) expects the bare
number (`50`, `75`, `100`) per the service spec. The handler accepts either form
from openHAB and always publishes the bare number.

## Example (textual `.things`)

```
Bridge toshiba2mqtt:broker:home "Toshiba Broker" [ host="192.168.1.10", port=1883, username="mqtt", password="secret", prefix="toshiba2mqtt" ] {
    Thing ac wohnzimmer "Wohnzimmer AC" [ slug="wohnzimmer" ]
}
```
