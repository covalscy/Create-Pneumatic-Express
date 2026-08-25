# Upstream handoff: Create: Pneumatic Express 1.0.1 on Forge 1.20.1

Hello Covalscy — this is a readable source reconstruction of the upstream-only Forge 1.20.1 build of your MIT-licensed Create: Pneumatic Express 1.0.1.

## Provenance

- The source began with the released Forge 1.20.1 jar, not with an original source checkout. It was reconstructed with CFR and adapted to Forge 1.20.1 official mappings; it is **not** presented as your original source tree.
- The target scope is the 69-entry desktop build, SHA-256 `519955E55296C3C31A56CC1E9A3595EC381B85B84703158163493664C8E4347A`. The rebuilt jar has the same entry layout, but is not claimed to be byte-identical because it was reconstructed and recompiled.
- Your copyright and MIT license are retained unchanged in [`LICENSE`](LICENSE).
- CFR boilerplate was removed only where it carried no technical meaning. Local binary inputs, caches, test profiles, and built jars are excluded.

## Forge 1.20.1 boundary

The port preserves the 1.0.1 gameplay surface: mechanical pumps move items through Create fluid pipes; glass pipes, smart-pipe routing, goggles data, packets, particles, and Ponder remain in scope.

The loader adaptation uses ForgeGradle 6, official mappings, Java 17, Forge `AttachCapabilitiesEvent<BlockEntity>` with `LazyOptional` for item-handler attachment, Forge packet/capability imports, and Forge mixin/refmap packaging.

The capability attachment to Create pipe block entities still needs a clean in-game Forge 1.20.1 smoke test. A useful test would cover chest extraction, normal/glass/encased pipes, pump endpoints, smart-pipe routing, and client packet rendering; a failure report should include the first relevant Forge log section and the tested topology.

## How to build

Java 17, and three compile-only jars placed in `libs/` by exact filename — `create-1.20.1-6.0.8.jar`,
`Ponder-Forge-1.20.1-1.0.91.jar`, `Registrate-MC1.20-1.3.3.jar`. `README.md` has the table with what
each one is and where it comes from. Nothing else is needed; the Gradle wrapper fetches Gradle 8.8.

## One thing worth a look while you are here: `sounds.json` resolves nothing

Not a port issue as far as we can tell, and possibly worth a fix in your own tree.

`assets/create_pneumatic_express/sounds.json` lists its sounds as **file paths** with no
`"type": "event"`:

```json
"pneumatic_suction": { "sounds": [
  "minecraft:block/bubble_column/bubble_column_bubbles",
  "minecraft:entity/breeze/inhale"
] }
```

Without `"type": "event"` those strings are read as paths under `assets/minecraft/sounds/`, not as
sound-event names, so they resolve only if a file sits at exactly that path. Two of them cannot
resolve on 1.20.1 under any reading: `entity/breeze/inhale` and `entity/breeze/shoot` belong to the
Breeze, which does not exist before 1.21. All three events register correctly in `ModSounds`; it is
only the resource entries that go nowhere.

Two ways out, both yours to pick: add `"type": "event"` and name real sound events, or point the
paths at files that exist in the target version.

## Deliberate exclusions

This repository contains no pack-only Regulator prototype and no fluid-valve feature. It makes no claim that either was implemented or tested.

If this is useful, please feel free to fork it, cherry-pick it, or replace it with your original source. The mod, the name, and the design are yours — https://github.com/covalscy — and this repository exists only to hand the Forge 1.20.1 work back to you in a form you can read. Say the word and it can be taken down, transferred, or you can be added to it directly.
