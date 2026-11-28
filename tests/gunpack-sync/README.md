# Gun-pack synchronization regression harness

These tests compile the production gzip framing, bounded receiver and new inner snapshot codec with a minimal `Identifier` and `Codec` stub. They exercise real gzip, UTF-8, chunk ordering, malformed and oversized declarations, connection-reset behavior at the receiver level, duplicate/truncated wire data and long JSON strings. They do **not** simulate NeoForge channel negotiation, Minecraft packet scheduling, real recipe-viewer events or an actual client/server connection.
