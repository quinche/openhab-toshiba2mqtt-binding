# Building the Toshiba2MQTT binding

> **Status:** This binding is **built and running in production** against
> openHAB **5.1.4** (parent POM `5.1.5-SNAPSHOT`, Java 21). The steps below are
> the verified procedure used to build and deploy it. If you only want to run
> it, grab the prebuilt JAR from the
> [Releases](https://github.com/quinche/openhab-toshiba2mqtt-binding/releases)
> page instead (see [README](README.md) → Installation).

## Prerequisites

- **JDK 21** (e.g. Azul Zulu 21)
- **Maven 3.9+**
- An **openhab-addons** checkout whose branch/version matches this binding's
  parent POM (see step 2).

## Build inside an openhab-addons checkout (recommended)

This is the officially supported path and the easiest way to resolve all
dependencies (openHAB core, the MQTT transport bundle, Spotless/Checkstyle,
bnd/OSGi tooling). The reactor picks the bundle up automatically once it is
placed under `bundles/` — no manual `bundles/pom.xml` edit is required for a
local build.

1. Clone openHAB add-ons on the **matching branch**. This binding targets
   `5.1.5-SNAPSHOT` (the `5.1.x` branch, compatible with an openHAB 5.1.4
   runtime):

   ```bash
   git clone --depth 1 --branch 5.1.x https://github.com/openhab/openhab-addons.git
   cd openhab-addons
   ```

2. **Verify the parent version matches.** The
   `org.openhab.addons.reactor.bundles` version in this binding's `pom.xml`
   **must equal** the checkout's:

   ```bash
   grep -m1 "<version>" bundles/pom.xml     # e.g. 5.1.5-SNAPSHOT
   ```

   If it differs (e.g. you checked out `main` which is a newer SNAPSHOT), set
   the parent `<version>` in this binding's `pom.xml` accordingly, otherwise the
   parent POM is unresolvable.

3. Place this binding into the checkout:

   ```bash
   git clone https://github.com/quinche/openhab-toshiba2mqtt-binding.git \
       bundles/org.openhab.binding.toshiba2mqtt
   ```

4. Build just this bundle (from the binding folder; it finds the parent reactor
   automatically):

   ```bash
   cd bundles/org.openhab.binding.toshiba2mqtt
   mvn spotless:apply          # auto-format to satisfy the strict style checks
   mvn clean install -DskipTests
   ```

   The resulting bundle is
   `target/org.openhab.binding.toshiba2mqtt-<version>.jar`.

## Installing into a running openHAB

Copy the built bundle into the addons folder. **Pick the real bundle JAR**, not
the `-sources`/`-javadoc` artifacts:

```bash
JAR=$(ls -t target/*.jar | grep -v sources | grep -v javadoc | head -1)
echo "Deploying: $JAR"
sudo cp "$JAR" /usr/share/openhab/addons/
sudo chown openhab:openhab /usr/share/openhab/addons/org.openhab.binding.toshiba2mqtt-*.jar
```

Self-built bindings must go into the `addons/` folder — they cannot be added via
`addons.cfg` (that only knows official store add-ons). The MQTT transport
feature (`openhab-transport-mqtt`) is required and is pulled in automatically as
long as the **MQTT Binding** is installed (it is also declared in
`src/main/feature/feature.xml`).

Verify the bundle is active:

```bash
ssh -p 8101 openhab@localhost "bundle:list | grep -i toshiba"   # → Active
```

## Tips & gotchas (learned the hard way)

- **`spotless:apply` first.** The openHAB build enforces strict formatting,
  null-safety (`@NonNullByDefault`), and an exact license header
  (`Copyright (c) 2010-2025 Contributors to the openHAB project` — note the
  year matches the branch, e.g. 2025 for 5.1.x). Running `mvn spotless:apply`
  before `install` avoids most style-check failures. The repo is already stored
  pre-formatted, so a fresh clone typically needs no manual formatting.
- **Grab the right JAR.** `ls -t target/*.jar | head -1` often picks the
  `-sources.jar`. Always filter out `-sources` and `-javadoc` (see the deploy
  snippet above), and delete any stale `-sources.jar` you may have copied into
  `addons/` by mistake.
- **New/changed channels not showing?** After deploying a JAR with modified
  thing-types, an existing text-config thing may still show its old channel
  list. Re-load the things file to force a re-subscribe:
  `touch /etc/openhab/things/<your>.things`. If the thing-type XML itself seems
  cached, a full cache clear + restart is the reliable fallback:

  ```bash
  sudo systemctl stop openhab
  sudo rm -rf /var/lib/openhab/cache/org.eclipse.osgi
  sudo systemctl start openhab
  ```

- **Retained values arrive late/NULL right after deploy.** The handler
  re-subscribes deterministically on every broker (re)connect, but if a thing
  initialises before the broker link is up, a retained topic value can lag a
  minute or two. A things-file reload (`touch`) forces the re-subscribe.

## Stand-alone build (advanced / not recommended)

Building outside the addons reactor means providing the openHAB core artifacts
and the bnd/OSGi packaging yourself (explicit `provided`-scope dependencies for
`org.openhab.core`, `org.openhab.core.thing`,
`org.openhab.core.config.discovery`, `org.openhab.core.io.transport.mqtt`, plus
the reactor's bnd instructions). This is significantly more work than the
reactor build and is only worth it if you cannot use an addons checkout.
