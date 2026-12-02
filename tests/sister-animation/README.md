# Animation and model regression test

This test uses the production classes and the Minecraft/JOML classes on the normal Gradle classpath. It exercises negative and quaternion rotation constraints, blend behavior, parsed Bedrock empty/invalid/valid sound maps, six-slot missing-face geometry, submitted vertex counts and zero-UV real faces. It does not initialize or render a Minecraft client, create an ocular FBO, or validate the sister branch's unported particle/snapshot pipeline.
