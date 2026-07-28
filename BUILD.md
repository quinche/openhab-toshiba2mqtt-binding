# Building the Toshiba2MQTT binding

> **Honest status:** This binding was written by static analysis against the
> current openHAB 5.x API (openHAB core, targeting the
> `org.openhab.addons.reactor.bundles` parent version `5.1.5-SNAPSHOT` to match
> an openHAB 5.1.4 runtime, Java 21).
> It has **NOT been compiled or runtime-tested** on the machine that generated
> it — no JDK/Maven was available there. A first real compile pass is required
> and will very likely surface small fixes (imports, exact SI unit constants,
> minor API signature drift between core snapshots). Treat this as a solid,
> near-complete draft rather than a verified artifact.

## Recommended: build inside an openhab-addons checkout

This is the officially supported path and the easiest way to resolve all
dependencies (openHAB core, the MQTT transport bundle, the build toolchain,
Spotless/Checkstyle, bnd/OSGi tooling).

1. Install prerequisites:
   - JDK **21**
   - Maven **3.9+**

2. Clone openHAB add-ons (matching the version in `pom.xml`):

   ```bash
   git clone https://github.com/openhab/openhab-addons.git
   cd openhab-addons
   ```

   **Important:** the `org.openhab.addons.reactor.bundles` version in this
   binding's `pom.xml` **must match** the version in the checkout's
   `bundles/pom.xml`. This binding currently targets `5.1.5-SNAPSHOT` (the
   `5.1.x` branch, compatible with an openHAB 5.1.4 runtime). If you build
   against a different branch/tag, set the parent `<version>` in `pom.xml` to
   whatever `grep -m1 "<version>" bundles/pom.xml` reports.

3. Copy this binding into the checkout:

   ```bash
   cp -r /path/to/openhab-toshiba2mqtt bundles/org.openhab.binding.toshiba2mqtt
   ```

4. Register the module in `bundles/pom.xml` (add a `<module>` line) and add a
   feature entry in `bom/openhab-addons/pom.xml` if you want it in the BOM
   (optional for a local build).

5. Build just this bundle:

   ```bash
   cd bundles/org.openhab.binding.toshiba2mqtt
   mvn clean install
   ```

   To skip the (strict) code-style checks during early iteration:

   ```bash
   mvn clean install -DskipChecks -Dspotless.check.skip=true
   ```

6. The resulting bundle is `target/org.openhab.binding.toshiba2mqtt-<version>.jar`.

## Installing into a running openHAB

- Drop the built `.jar` into `<openhab>/addons/`, **or**
- From the Karaf console:

  ```
  feature:repo-add mvn:org.openhab.addons.bundles/org.openhab.binding.toshiba2mqtt/<version>/xml/features
  feature:install openhab-binding-toshiba2mqtt
  ```

The binding requires the MQTT transport feature `openhab-transport-mqtt`, which
is declared as a dependency in `src/main/feature/feature.xml` and is part of
openHAB core (also pulled in automatically if you have the `MQTT Binding`
installed).

## Stand-alone build (advanced / not recommended)

Building outside the addons reactor means you must provide the openHAB core
artifacts and the bnd/OSGi packaging yourself. You would need to:

- Add explicit `<dependency>` entries for `org.openhab.core`,
  `org.openhab.core.thing`, `org.openhab.core.config.discovery`,
  `org.openhab.core.io.transport.mqtt`, and the HiveMQ MQTT client transitive
  deps, all with `provided` scope.
- Reproduce the bnd instructions/packaging that the reactor parent supplies.

This is significantly more work than the reactor build and is only worth it if
you cannot use an addons checkout. Prefer the reactor build above.

## Likely first-compile fixups to watch for

- **SI unit constants**: the code uses `org.openhab.core.library.unit.SIUnits.CELSIUS`
  and `org.openhab.core.library.unit.Units.WATT_HOUR`. Confirm these exact names
  in your core version (they are stable, but verify).
- **`AbstractThingHandlerDiscoveryService` constructor arity**: verified against
  core `main`; if you build against an older 5.x tag, check the constructor
  signature (`(Class<T>, Set<ThingTypeUID>, int, boolean)`).
- **Unused imports / Spotless formatting**: the openHAB build enforces strict
  formatting and license headers. Run `mvn spotless:apply` to auto-format.
- **`bridgeStatusChanged` signature**: uses
  `org.openhab.core.thing.ThingStatusInfo`; confirm it is imported/qualified
  correctly (it is fully qualified in the source to avoid ambiguity).
