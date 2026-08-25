# Create: Pneumatic Express — Forge 1.20.1 source reconstruction

This repository reconstructs the exact upstream-only `create_pneumatic_express-1.0.1-forge-1.20.1.jar` used in the desktop `MAIN` instance, from **Create: Pneumatic Express 1.0.1** by **Covalscy** — [GitHub](https://github.com/covalscy) · [CurseForge](https://www.curseforge.com/minecraft/mc-mods/create-pneumatic-express). The original MIT license and attribution remain in [`LICENSE`](LICENSE).

It is not the author's original source tree: Java was recovered from the released jar with CFR, cleaned for readability, and built against Forge 1.20.1 official mappings. [`UPSTREAM_HANDOFF.md`](UPSTREAM_HANDOFF.md) describes the provenance, loader boundary, and remaining in-game test.

## Scope

- Uses the 69-entry desktop jar (SHA-256 `519955E55296C3C31A56CC1E9A3595EC381B85B84703158163493664C8E4347A`) as its exact feature/resource scope. A rebuild is not presented as bit-for-bit reproducible because the source was reconstructed and recompiled.
- Contains no `PneumaticRegulator` experiment or other pack-only behavior.
- Does not implement, test, or make a claim about a fluid valve.
- Builds with Java 17 and Forge 1.20.1 once three compile-only jars are placed in `libs/` (see below).

## Build

`build.gradle` resolves Create, Ponder, and Registrate from a `flatDir` repository at `libs/`, so the
three jars are matched **by filename**. They are not redistributed here. Create these exact names:

| file to place in `libs/` | what it is | where it comes from |
|---|---|---|
| `create-1.20.1-6.0.8.jar` | Create 6.0.8 for Minecraft 1.20.1, Forge | the Create CurseForge/Modrinth 1.20.1 Forge file |
| `Ponder-Forge-1.20.1-1.0.91.jar` | Ponder 1.0.91, Forge 1.20.1 | shipped inside Create 6.0.8 as a JarJar dependency, or from Ponder's own 1.20.1 Forge release |
| `Registrate-MC1.20-1.3.3.jar` | Registrate 1.3.3 for MC 1.20 | Registrate's 1.20 release |

Any Create build whose API these sources compile against will do; those are simply the versions this
port was compiled and verified with. Then, with **Java 17** selected:

```powershell
.\gradlew.bat build
```

```bash
./gradlew build
```

`gradlew`/`gradlew.bat` here are two-line launchers that hand straight to the official
`gradle-wrapper.jar` (Gradle 8.8), so `java` must be on `PATH`. Gradle itself is downloaded by the
wrapper as usual.

No mod jars, Gradle caches, local dependencies, or test-profile files are tracked. The capability
bridge still needs a clean in-game Forge 1.20.1 smoke test.
