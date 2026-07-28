# Toshiba2MQTT Binding

This binding integrates Toshiba air conditioners into openHAB via the
[toshiba2mqtt](https://github.com/quinche/toshiba2mqtt) Python service, which
bridges Toshiba ACs to MQTT.

Unlike the generic MQTT binding, this binding opens **its own** MQTT connection
using the openHAB MQTT transport bundle
(`org.openhab.core.io.transport.mqtt.MqttBrokerConnection`) and provides
automatic discovery of AC units by listening to the retained
`<prefix>/+/supported` topics.

> **Status:** This binding has been written against the openHAB 5.x API
> (openHAB core `5.3.0-SNAPSHOT`, Java 21) but has **not yet been compiled or
> runtime-tested**. See [BUILD.md](BUILD.md) for how to build it and the
> honest list of open risks.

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

The handler primarily reads the consolidated `<prefix>/<slug>/state` JSON topic.
Availability is tracked via `<prefix>/<slug>/available`. Energy is read from the
dedicated `<prefix>/<slug>/energy_wh` numeric topic.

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
