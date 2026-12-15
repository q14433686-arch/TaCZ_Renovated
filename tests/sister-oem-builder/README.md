# OEM default builder fixture

`OemBuilderTest` compiles the production gun/attachment builders, virtual marker, default selection and raw gun recipe result against isolated registry and item-component doubles. It checks explicit opt-in, pack eligibility, physical recipe precedence, input copying and failure/marker-stripping setters. The separate legacy fixture is compiled against frozen pre-OEM builder signatures and run with the production builder first on the classpath.

These are deterministic unit fixtures, not Minecraft's real component codecs, loaded registries, a running NeoForge server, or the real client UI. The production creative-tab entry point is separately traced against a builder double by `sisterAmmoRefitTest`.
