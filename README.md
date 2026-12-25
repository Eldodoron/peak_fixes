# PEAK Fixes

Targeted, version-aware performance and stability patches for the PEAK modpack (Minecraft `1.21.1`, NeoForge `21.1.265`).

## Included Fixes

| Mod | Mixin | Effect |
|---|---|---|
| **Shine** (`2.0.2`) | `ShineResourceDefaultsMixin` | Replaces the synchronized monitor in `version()` with a `volatile` read, eliminating lock contention across Sodium chunk-meshing workers and the Render thread particle loop. |
| **Shine** (`2.0.2`) | `BloomSelectionMixin` | Short-circuits bloom strength lookups to `0.0` immediately when `BloomConfig.get().enabled` is `false`. |
| **Distant Horizons** (`3.5.0`) | `DhChunkPosHashMixin` | Replaces `Objects.hash(x, z)` in `DhChunkPos.hashCode()` with allocation-free `31 * (31 + x) + z`. |
| **Distant Horizons** (`3.5.0`) | `DhPriorityTaskPickerQueueMixin` | Replaces `ConcurrentLinkedQueue` inside `PriorityTaskPicker$Executor` with `SizingConcurrentLinkedQueue` for O(1) `size()`. |
| **Punchy** (`3.2c`) | `PunchyClientMixin` | Suppresses redundant early retry and delayed settle reload passes triggered from the client tick handler, and logs elapsed time of the single legitimate `onResourceReloadBase` call. |
| **Simply Swords** (`1.70.2`) | `HivemindSwarmManagerMixin` | Tracks active `SimplySwordsBeeEntity` counts per level via NeoForge events and skips full-entity iteration in `hasActive(ServerLevel)` when zero bees are loaded. |

## Configuration

Generated at `config/peak_fixes-mixins.properties` on first launch. All toggles default to `true`:

```properties
fix.shine.lock_free_version=true
fix.shine.skip_when_bloom_disabled=true
fix.dh.fast_chunk_pos_hash=true
fix.dh.o1_priority_queue_size=true
fix.punchy.boot_dedup=true
fix.simplyswords.fast_hivemind_check=true
```

## Safety on Mod Updates

`PeakFixesMixinPlugin` checks both `LoadingModList` presence and target class existence via ASM before applying any Mixin. Missing mods (for example on PEAK-Lite) or refactored upstream classes are skipped cleanly with a log message instead of crashing startup.

## Building

Requires JDK 21 and Gradle (9.2.1 tested locally):

```powershell
gradle build
```

Output JAR: `build/libs/peak_fixes-1.0.0.jar`
