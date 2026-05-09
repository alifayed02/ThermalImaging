# NightVisionMod

> thermal night vision for Minecraft, built with Elide

A client-side Fabric mod that turns the vanilla night vision effect into a
thermal-vision renderer. When the player has night vision, the world is
desaturated into a cold blue/cyan view while heat sources, mobs, ores, and
active blocks are pushed into warmer palette bands. Bright areas also bloom,
so caves stay readable while overloaded light sources wash out detail.

The mod is rendering-focused: it rewrites the lightmap behavior, tags hot
terrain during chunk meshing, renders entity bodies with thermal gradients,
and finishes the frame with a bloom + colormap post-process.

## Structure

- [`elide.pkl`](./elide.pkl) - Project manifest; replaces `build.gradle`
- [`src/main/java/com/example/nightvisionmod/client`](./src/main/java/com/example/nightvisionmod/client) - Thermal state, heat tiers, armor handling, and model emission helpers
- [`src/main/java/com/example/nightvisionmod/mixin`](./src/main/java/com/example/nightvisionmod/mixin) - Fabric mixins for the lightmap, world render pass, block meshing, entity tinting, and model rendering
- [`src/main/resources`](./src/main/resources) - `fabric.mod.json`, mixin config, shader overrides, and post-effect chain definitions
- [`src/main/resources/assets/minecraft/shaders/core`](./src/main/resources/assets/minecraft/shaders/core) - Vanilla terrain/entity shader overrides used to encode and preserve thermal signals
- [`src/main/resources/assets/nightvisionmod/shaders/post`](./src/main/resources/assets/nightvisionmod/shaders/post) - Bloom and thermal colormap shaders

## Rendering Pipeline

- `ThermalState` enables the effect only while the local player has vanilla night vision.
- `LightmapRenderStateExtractorMixin` forces a full night-vision lightmap lift so dark caves remain visible.
- `AltModelBlockRendererImplMixin` computes per-block heat tiers and encodes them into vertex alpha during chunk meshing.
- `terrain.fsh` decodes those tiers, desaturates ordinary terrain, applies warm boosts to hot blocks, and preserves natural ore colors.
- `LivingEntityRendererMixin`, `ModelMixin`, and `ThermalModelRenderer` replace mob rendering with thermal body gradients; metal armor cools or blocks the signature.
- `LevelRendererMixin` runs the `night_vision` post chain, which applies bloom and maps the frame into the thermal palette.

## Build

```bash
elide minecraft build
```

The output jar is written to [`build/`](./build).

## Why Elide

[Elide](https://elide.dev) makes Gradle obsolete for this project. The whole
build is described by a tiny [`elide.pkl`](./elide.pkl) manifest instead of a
Gradle wrapper, `build.gradle`, plugin block, generated project files, daemon,
or separate JDK setup.

Elide resolves the Minecraft/Fabric classpath, applies access wideners,
compiles Java, and packages the mod from one command:

```bash
elide minecraft build
```

That removes the usual Gradle maintenance surface: no wrapper upgrades, no
plugin compatibility chase, no long-lived daemon state, and no project-specific
JVM bootstrap. For a small Fabric mod like this, the build tool becomes a
single binary plus a manifest, and the repository stays focused on mod code.

## Availability

> [!NOTE]
> Coming to [Modrinth](https://modrinth.com) soon.
