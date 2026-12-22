# hlsave Port Plan

Status: plan only. The current working mod is Forge 1.20.1.

## Targets

| Target | Loader | Minecraft | Java | Jar name |
|---|---|---|---|---|
| Current | Forge | 1.20.1 | 17 | `hlsave-forge-1.20.1-1.0.0.jar` |
| Port A | Fabric | 1.20.1 | 17 | `hlsave-fabric-1.20.1-1.0.0.jar` |
| Port B | NeoForge | 1.21.1 | 21 | `hlsave-neoforge-1.21.1-1.0.0.jar` |
| Port C | Fabric | 1.21.1 | 21 | `hlsave-fabric-1.21.1-1.0.0.jar` |

All jars use mod id `hlsave`, but each jar contains metadata for one loader only.
No jar contains another loader's metadata. Install only the jar for the running loader.
This avoids a duplicate-mod conflict when Sinytra Connector loads a Fabric jar on Forge/NeoForge.

## Project layout

Use one Gradle multi-project build at the repository root.

- `common-1.20.1`: shared code for Forge and Fabric 1.20.1. Uses official Mojang mappings.
- `common-1.21.1`: shared code for NeoForge and Fabric 1.21.1. Uses official Mojang mappings.
- `forge-1.20.1`: current loader glue and `mods.toml`.
- `fabric-1.20.1`: Fabric loader glue and `fabric.mod.json`.
- `neoforge-1.21.1`: NeoForge loader glue and `neoforge.mods.toml` / `META-INF/neoforge.mods.toml`.
- `fabric-1.21.1`: Fabric loader glue and `fabric.mod.json`.

Separate source sets are safer than resource filtering because each jar must have exactly one loader metadata file.
Each build task writes to `build/jars/<loader>-<mcversion>/`.

## Shared code split

Keep these in common:

- `logic/*`: `HLSaveService`, `SaveStorage`, `WorldSnapshot`, `ChunkSnapshot`, `PlayerSnapshot`.
- `data/*`: slot info, save index, action enum.
- `movement/HL1Movement`: movement math, bhop, crouch, speedometer values.
- Mixin classes for movement and vanilla autosave.
- Save menu screen and config screen widgets, behind small platform interfaces.

Put these behind a `Platform` interface in each loader module:

1. Config load/save and values.
2. Key mapping registration and client tick hook.
3. Packet send/receive: action, slots list, notify, with optional menu-open flag.
4. Server events: command registration, player join/leave, dimension change, death, server tick, stop.
5. HUD speedometer draw hook.
6. Config screen factory.

## Loader changes

### Fabric 1.20.1

- Build with Fabric Loom and Fabric API for 1.20.1.
- Use official Mojang mappings to keep common code close to Forge.
- Replace Forge `SimpleChannel` with Fabric networking payloads.
- Replace Forge config with a small JSON/TOML config file or Cloth Config Fabric.
- Register keys with `KeyBindingHelper`; tick with `ClientTickEvents`.
- Use `ServerTickEvents`, `ServerLifecycleEvents`, `ServerPlayerEvents` / Fabric API events.
- Use `HudRenderCallback` for the speedometer.
- Use a Fabric mixin config with the same movement mixins and `MinecraftServerMixin`.
- Reference Cloth Config Fabric only if the config screen is kept.

### NeoForge 1.21.1

- Build with NeoForge 21.1.x (ModDevGradle or NeoGradle, Java 21).
- Port common code to 1.21.1 APIs: `ResourceLocation` factories, `SavedData` factories, chunk NBT load/save, entity and player save data, teleport and effects.
- Replace `SimpleChannel` with `CustomPacketPayload` and `PayloadRegistrar`.
- Replace Forge config with NeoForge `ModConfigSpec`.
- Use NeoForge event bus for server, command, key and client events.
- Use NeoForge GUI layer event for the speedometer and config screen registration (Cloth Config NeoForge 1.21.1 if kept).
- Register `MinecraftServerMixin` and movement mixins in the NeoForge mixin config.
- Check every mixin target method signature against 1.21.1 before coding.

### Fabric 1.21.1

- Same structure as Fabric 1.20.1, with Fabric API for 1.21.1 and Java 21.
- Share 1.21.1 code with NeoForge where possible through `common-1.21.1`.
- Use 1.21.1 Fabric networking payloads and events.
- Check mixins against 1.21.1 mappings.

## Important behavior to preserve in every port

- Quick save (F6) updates `quick.dat` and does not open the save menu.
- Save menu (F8) opens only when the server packet asks for it.
- Dimension change autosaves after the new dimension starts.
- Normal Minecraft autosave and `/save-all` update the Half-Life autosave slot.
- Autosave skip on load works when the load changes dimension.
- No slope code, slope block or slope item exists.
- World snapshot restores blocks, block entities and entities.
- Vanilla autosave does not trigger an HL autosave for a pause save.

## Port order and checks

1. Prepare common/platform split without behavior changes; keep Forge 1.20.1 green.
2. Port Fabric 1.20.1. Build the jar, start the dev client with Fabric API and Cloth Config, then test quick save, menu, load, dimension autosave, `/save-all` autosave, bhop, crouch, speedometer and config screen.
3. Port NeoForge 1.21.1. Same tests on NeoForge.
4. Port Fabric 1.21.1. Same tests on Fabric.
5. Verify jar contents:
   - Forge jar has `META-INF/mods.toml`, no `fabric.mod.json`.
   - NeoForge jar has NeoForge metadata, no `fabric.mod.json`.
   - Fabric jars have `fabric.mod.json`, no Forge/NeoForge metadata.
   - Each jar has only its own refmap and mixin config.
   - Jar names include loader and Minecraft version.
6. Test Sinytra Connector separately: use only the Fabric 1.20.1 jar on Forge with Connector, with no Forge hlsave jar present.
