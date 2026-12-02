# Gun-pack layer regression harness

`gunPackVersionPredicateTest` and `gunPackLayersTest` are part of Gradle `check`. They compile the actual version parser, loader/supplier, overlay resolver, aggregate resources, legacy recipe converter, filters, language repair and attachment-tag merge, together with small Minecraft/NeoForge test doubles. Real directories and real JDK ZIP filesystem mounts exercise layering, independent openings, closing and path validation. Tests also cover list/get parity, parent directory aliases, a mocked actual mod version, legacy-version checks, filter serialization, tag accumulation and language salvage.

This is **not** a Minecraft reload, client/server connection, viewer, graphics or codec integration test. In particular, the NBT double handles JSON objects only; it does not exercise Mojang's actual SNBT parser or `NbtOps`. A complete build compiles the production sources against real dependencies separately; in-game validation remains necessary.
