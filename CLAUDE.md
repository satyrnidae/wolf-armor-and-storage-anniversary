# CLAUDE.md

Fabric mod `wolfarmor` (package `dev.satyrn.wolfarmor`) for Minecraft 26.3. Required on the server, optional on a
client. The design is in `docs/specs/2026-12-01-wolfarmor-fabric-design.md`. The code wins if the two differ.

## Commands

Java 25 is required, JDK at `C:\Users\maskr\.jdks\temurin-25.0.4.1`. Loom is `net.fabricmc.fabric-loom` with Mojang names.

```
./gradlew build            compile, test, jar, standalone resource pack
./gradlew runServer        development server in run/
./gradlew runClient        development client
cd datapack && npm run build   mc-build, asset JSON, copy into src/main/resources
```

Edit the sources in `datapack/src`, `datapack/tiers.js` and `datapack/scripts`. Do not edit `src/main/resources/data` or
the generated JSON in `src/main/resources/assets`. Textures and sounds there are hand made and are not generated.

## Rules

- Register nothing in a game registry. A vanilla client must join.
- Mixins stay thin. Logic lives in plain classes.
- Item definitions are datapack files. Chest, weapon and name logic is Java.
- Every commit is signed. The subject starts with a gitmoji. Comment lines are at most 120 characters.
- A sentinel mod adds a review line to edited files. Never remove it and never force a stage.
