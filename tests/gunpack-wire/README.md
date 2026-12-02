# Gun-pack payload codec test

Gradle compiles this test against the production output and Minecraft/Netty compile dependencies, without game stubs. It exercises both actual payload stream codecs, the real legacy NBT-encoded DataType map, the 32767-character and packet-size fallback checks, and a complete new snapshot frame/codec round trip. This does not start NeoForge, establish a connection, or exercise a recipe viewer.
