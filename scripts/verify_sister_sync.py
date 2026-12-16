#!/usr/bin/env python3
"""Static wiring/attribution checks for the 1.2.0 sync; NOT a build or integration test."""
from pathlib import Path
import json
import re
import unittest

ROOT = Path(__file__).resolve().parent.parent
JAVA = ROOT / "src/main/java"


def read(path):
    return (ROOT / path).read_text(encoding="utf-8")


def code(path):
    # The checked snippets do not contain comment delimiters in string literals.
    return re.sub(r"/\*.*?\*/|//[^\n]*", "", read(path), flags=re.S)


def body(path, marker, end_marker):
    source = code(path)
    start = source.index(marker)
    return source[start:source.index(end_marker, start)]


class SisterSyncWiring(unittest.TestCase):
    def test_no_legacy_forge_imports_in_production_sources(self):
        legacy = []
        for path in JAVA.rglob("*.java"):
            if re.search(r"(?m)^\s*import\s+net\.minecraftforge\.", path.read_text(encoding="utf-8")):
                legacy.append(str(path.relative_to(ROOT)))
        self.assertEqual([], legacy)

    def test_common_item_names_do_not_reference_client_indexes(self):
        for path, lookup in (
                ("src/main/java/com/tacz/guns/api/item/gun/AbstractGunItem.java", "getCommonGunIndex"),
                ("src/main/java/com/tacz/guns/item/AmmoItem.java", "getCommonAmmoIndex"),
                ("src/main/java/com/tacz/guns/item/AttachmentItem.java", "getCommonAttachmentIndex"),
                ("src/main/java/com/tacz/guns/item/GunSmithTableItem.java", "getCommonBlockIndex")):
            method = body(path, "public Component getName(", "\n    }")
            self.assertIn(lookup, method, path)
            self.assertIn("custom.tacz.error.no_name", method, path)
            for client_ref in ("getClient", "ClientAssetsManager", "net.minecraft.client"):
                self.assertNotIn(client_ref, method, path)
        for locale in ("en_us", "zh_cn"):
            lang = json.loads(read(f"src/main/resources/assets/tacz/lang/{locale}.json"))
            self.assertTrue(lang.get("custom.tacz.error.no_name"), locale)

    def test_mob_dimension_refresh_runs_after_success_on_the_returned_entity(self):
        event = code("src/main/java/com/tacz/guns/event/TravelToDimensionEvent.java")
        self.assertNotIn("EntityTravelToDimensionEvent", event)
        self.assertIn("void onMobDimensionChange(Entity entity)", event)
        self.assertIn("!(entity instanceof Player)", event)
        self.assertIn("IGunOperator.fromLivingEntity(livingEntity).initialData()", event)
        self.assertIn("PlayerEvent.PlayerChangedDimensionEvent", event)
        mixin = code("src/main/java/com/tacz/guns/mixin/common/EntityMixin.java")
        self.assertIn('method = "teleportCrossDimension(Lnet/minecraft/server/level/ServerLevel;'
                      'Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/portal/'
                      'TeleportTransition;)Lnet/minecraft/world/entity/Entity;"', mixin)
        self.assertIn('at = @At("RETURN")', mixin)
        self.assertIn("TravelToDimensionEvent.onMobDimensionChange(cir.getReturnValue())", mixin)
        config = json.loads(read("src/main/resources/tacz.mixins.json"))
        self.assertIn("common.EntityMixin", config["mixins"])

    def test_sister_bullet_resistance_id_aliases_the_existing_attribute(self):
        attributes = code("src/main/java/com/tacz/guns/init/ModAttributes.java")
        self.assertIn('"bullet_resistance"', attributes)
        self.assertIn('ATTRIBUTES.addAlias(Identifier.fromNamespaceAndPath(GunMod.MOD_ID, '
                      '"tacz.bullet_resistance"),', attributes)
        self.assertIn("BULLET_RESISTANCE.getId()", attributes)
        gun_mod = code("src/main/java/com/tacz/guns/GunMod.java")
        self.assertIn("ModAttributes.ATTRIBUTES.register(modEventBus)", gun_mod)
        self.assertIn("CommonRegistry::registerAttributes", gun_mod)
        self.assertIn("event.add(type, ModAttributes.BULLET_RESISTANCE)",
                      code("src/main/java/com/tacz/guns/init/CommonRegistry.java"))
        self.assertIn("living.getAttribute(ModAttributes.BULLET_RESISTANCE)",
                      code("src/main/java/com/tacz/guns/event/EntityDamageEvent.java"))

    def test_workbench_conditions_use_neoforge_reload_context_and_selected_source(self):
        assets = code("src/main/java/com/tacz/guns/resource/CommonAssetsManager.java")
        self.assertIn("event.getConditionContext()", assets)
        self.assertIn("registries.createSerializationContext", assets)
        self.assertIn("ICondition.conditionsMatched(conditionOps, json)", assets)
        self.assertIn(".orElse(false)", assets)
        manager = code("src/main/java/com/tacz/guns/resource/manager/TableRecipeManager.java")
        self.assertLess(manager.index("merged.putAll(current)"), manager.index("conditionsAllow(entry.getKey()"))
        self.assertIn("current.containsKey(entry.getKey())", manager)
        self.assertIn("ConditionalOps.DEFAULT_CONDITIONS_KEY", manager)
        self.assertIn("ConditionalOps.CONDITIONAL_VALUE_KEY", manager)
        self.assertIn("legacyConditionsMatch.test(element)", manager)
        self.assertIn("dataMap.containsKey(id)", manager)

    def test_generated_molang_package_is_reserved_for_child_loader(self):
        compiler = code("src/main/java/com/tacz/guns/client/particle/bedrock/molang/runtime/MolangCompiler.java")
        generated = "com/tacz/guns/client/particle/bedrock/molang/generated"
        self.assertIn('GENERATED_CLASS_PACKAGE = "' + generated + '"', compiler)
        self.assertIn('scriptClassName = GENERATED_CLASS_PACKAGE + "/MolangFunctionImpl_"', compiler)
        # FML's guardian protects every package that actually contains a mod class.
        self.assertFalse((JAVA / generated).exists(), "generated class package must stay absent from packaged sources")

    def test_criteria_use_registry_event_before_common_setup(self):
        registry = "src/main/java/com/tacz/guns/init/CommonRegistry.java"
        registration = body(registry, "void registerCriteria(", "void onSetupEvent(")
        self.assertIn("event.register(Registries.TRIGGER_TYPE", registration)
        self.assertIn('"target_hit"), TargetHitTrigger.INSTANCE', registration)
        self.assertIn('"gun_refit"), GunRefitTrigger.INSTANCE', registration)
        setup = body(registry, "void onSetupEvent(", "void onLoadComplete(")
        self.assertNotIn("TRIGGER_TYPE", setup)
        self.assertNotIn("Registry.register", setup)
        self.assertIn("addListener(CommonRegistry::registerCriteria)", code("src/main/java/com/tacz/guns/GunMod.java"))

    def test_gun_pack_loot_modifier_is_registered_and_packaged(self):
        gun_mod = code("src/main/java/com/tacz/guns/GunMod.java")
        registry = code("src/main/java/com/tacz/guns/init/ModLoot.java")
        modifier = code("src/main/java/com/tacz/guns/loot/GunPackLootModifier.java")
        injector = code("src/main/java/com/tacz/guns/loot/LootTableInjectorModifier.java")
        self.assertIn("ModLoot.GLOBAL_LOOT_MODIFIERS.register(modEventBus)", gun_mod)
        self.assertIn("NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS", registry)
        self.assertIn('"gun_pack_injection"', registry)
        self.assertIn("LootTableInjectorModifier.doApply(generatedLoot, context)", modifier)
        self.assertIn("context.getQueriedLootTableId()", injector)
        data = json.loads(read("src/main/resources/data/tacz/loot_modifiers/gun_pack_injection.json"))
        self.assertEqual("tacz:gun_pack_injection", data["type"])

    def test_synced_entity_persistence_attachment_and_legacy_hook_are_wired(self):
        registry = code("src/main/java/com/tacz/guns/init/CapabilityRegistry.java")
        section = registry[registry.index("DATA_HOLDER ="):registry.index("PERSISTENT_DATA =")]
        self.assertIn(".serialize(DataHolderPersistence.INSTANCE)", section)
        self.assertIn(".copyHandler((attachment, holder, provider) -> null)", section)
        provider = code("src/main/java/com/tacz/guns/entity/sync/core/DataHolderCapabilityProvider.java")
        for call in ("entity.getData(", "entity.getExistingData(", "entity.removeData("):
            self.assertIn(call + "CapabilityRegistry.DATA_HOLDER)", provider)
        self.assertNotIn("MapMaker", provider)
        mixin = code("src/main/java/com/tacz/guns/mixin/common/EntityMixin.java")
        self.assertIn('method = "load"', mixin)
        self.assertIn('Entity;readAdditionalSaveData(Lnet/minecraft/world/level/storage/ValueInput;)V', mixin)
        self.assertIn("DataHolderPersistence.loadLegacy((Entity) (Object) this, input)", mixin)
        config = json.loads(read("src/main/resources/tacz.mixins.json"))
        self.assertIn("common.EntityMixin", config["mixins"])

    def test_26_3_capability_and_gui_access_wiring(self):
        capability = code("src/main/java/com/tacz/guns/init/CapabilityRegistry.java")
        self.assertIn("event.registerBlockEntity(Capabilities.Item.BLOCK", capability)
        self.assertIn("AttachmentType.builder(() -> new CompoundTag())", capability)
        ring = code("src/main/java/com/tacz/guns/client/renderer/crosshair/RingBand.java")
        self.assertIn("gui.peekScissorStack()", ring)
        self.assertIn("gui.submitGuiElementRenderState(", ring)
        transforms = read("src/main/resources/META-INF/accesstransformer.cfg")
        self.assertIn("public net.minecraft.world.item.CreativeModeTabs CACHED_PARAMETERS", transforms)
        self.assertIn("public net.minecraft.client.particle.SingleQuadParticle setAlpha(F)V", transforms)

    def test_real_mae_uses_standard_compile_runtime_and_jarjar(self):
        build = code("build.gradle")
        self.assertIn('jarJar(implementation("com.maydaymemory:mae"))', build)
        self.assertIn("strictly '[1.1.4]'", build)
        # MDG 2.0.144 explicitly forbids the legacy configuration on MC 26.3.
        self.assertNotIn("additionalRuntimeClasspath(", build)
        for name in ("Pose.java", "DummyPose.java", "IEvaluationContext.java"):
            self.assertFalse((JAVA / "com/maydaymemory/mae/basic" / name).exists(), name)
        context = code("src/main/java/com/tacz/guns/client/particle/bedrock/molang/runtime/MolangContext.java")
        self.assertIn("implements IEvaluationContext", context)

    def test_relocated_code_license_notice_is_packaged_from_matching_source(self):
        licenses = ROOT / "src/main/resources/META-INF/licenses"
        for name in ("SimpleBedrockModel.NOTICE.md", "SimpleBedrockModel-LGPL-3.0.txt"):
            self.assertEqual((ROOT / "LICENSES" / name).read_bytes(), (licenses / name).read_bytes())
        self.assertIn("Copyright (c) 2024 MaydayMemory", (licenses / "MaydayAnimationEngine-MIT.txt").read_text())
        self.assertIn("SimpleBedrockModel-LGPL-3.0.txt", read("LICENSES.md"))

    def test_vanilla_gui_atlas_alias_is_added_without_copying_game_art(self):
        atlas = json.loads(read("src/main/resources/assets/minecraft/atlases/gui.json"))
        self.assertIn({"type": "minecraft:single", "resource": "minecraft:mob_effect/blindness",
                       "sprite": "lrtactical:mob_effect/blinded"}, atlas["sources"])
        self.assertFalse((ROOT / "src/main/resources/assets/minecraft/textures/mob_effect/blindness.png").exists())

    def test_ysm_facade_uses_neoforge_and_exposes_expected_signals(self):
        source = code("src/main/java/com/tacz/guns/compat/ysm/YsmCompat.java")
        self.assertIn('MOD_ID = "yes_steve_model"', source)
        self.assertIn("ModList.get().isLoaded(MOD_ID)", source)
        self.assertNotIn("net.fabricmc", source)
        for method in ("isHoldingGun", "getGunType", "getGunId", "isFiring", "isAiming",
                       "isReloading", "isMelee", "isDrawing", "getFireMode"):
            self.assertRegex(source, r"\b" + method + r"\(")
        self.assertIn("entity instanceof IGunOperator operator", source)

    def test_ysm_gun_handoff_is_opt_in_and_before_actual_submit(self):
        source = code("src/main/java/com/tacz/guns/mixin/client/FirstPersonHandsAndItemsRendererMixin.java")
        guard = source.index("YsmCompat.isGunItem(renderStack) && YsmCompat.isExternalGunRenderActive()")
        self.assertLess(source.index("geoRenderer.getModel(renderStack) == null"), guard)
        self.assertLess(guard, source.index("geoRenderer.renderFirstPerson("))
        facade = code("src/main/java/com/tacz/guns/compat/ysm/YsmCompat.java")
        self.assertIn("return externalGunRender && isEnabled()", facade)
        config = read("src/main/java/com/tacz/guns/config/client/RenderConfig.java")
        self.assertRegex(config, r'(?s)YSM_COMPAT = builder.*?\.define\("YsmCompat", true\)')

    def test_ysm_mark_is_cleared_at_tick_and_logout(self):
        path = "src/main/java/com/tacz/guns/client/event/ClientGameEvents.java"
        self.assertIn("YsmCompat.clearExternalGunRender()",
                      body(path, "void onClientTickPost(", "void onRenderFramePre("))
        self.assertIn("YsmCompat.clearExternalGunRender()",
                      body(path, "void onLoggingOut(", "void onLoggedIn("))

    def test_current_ysm_reflection_api_surface_remains_present(self):
        gun = code("src/main/java/com/tacz/guns/api/item/IGun.java")
        self.assertIn("static IGun getIGunOrNull(", gun)
        self.assertIn("static boolean mainHandHoldGun(LivingEntity livingEntity)", gun)
        self.assertIn("static FireMode getMainHandFireMode(LivingEntity livingEntity)", gun)
        self.assertIn("Identifier getGunId(ItemStack gun)", gun)
        self.assertIn("FireMode getFireMode(ItemStack gun)", gun)
        operator = code("src/main/java/com/tacz/guns/api/entity/IGunOperator.java")
        for signature in ("long getSynShootCoolDown()", "long getSynMeleeCoolDown()",
                          "long getSynDrawCoolDown()", "float getSynAimingProgress()",
                          "ReloadState getSynReloadState()"):
            self.assertIn(signature, operator)
        self.assertIn("long getClientShootCoolDown()", code("src/main/java/com/tacz/guns/api/client/gameplay/IClientPlayerGunOperator.java"))
        self.assertIn("long getCountDown()", code("src/main/java/com/tacz/guns/api/entity/ReloadState.java"))
        self.assertIn("String getType()", code("src/main/java/com/tacz/guns/resource/index/CommonGunIndex.java"))
        self.assertIn("getCommonGunIndex(Identifier gunId)", code("src/main/java/com/tacz/guns/api/TimelessAPI.java"))

    def test_iris_hand_switch_preserves_the_baseline_item_phase_gate_by_default(self):
        source = code("src/main/java/com/tacz/guns/mixin/client/FirstPersonHandsAndItemsRendererMixin.java")
        pos = source.index("RenderConfig.IRIS_HAND_PHASE_SPLIT_FIX == null")
        end = source.index("geoRenderer.renderFirstPerson(", pos)
        guard = source[pos:end]
        self.assertIn("RenderConfig.IRIS_HAND_PHASE_SPLIT_FIX.get()", guard)
        self.assertIn("!ShaderCompat.shouldRenderInCurrentHandPhase(renderStack)", guard)
        config = read("src/main/java/com/tacz/guns/config/client/RenderConfig.java")
        self.assertRegex(config, r'(?s)IRIS_HAND_PHASE_SPLIT_FIX = builder.*?\.define\("IrisHandPhaseSplitFix", true\)')

    def test_iris_world_hooks_are_version_gated_and_paired(self):
        config = json.loads(read("src/main/resources/tacz.iris.mixins.json"))
        self.assertIn("IrisWorldShaderMixin", config["client"])
        self.assertIn("IrisWorldPhaseMixin", config["client"])
        self.assertIn("IrisWorldPrewarmMixin", config["client"])
        plugin = code("src/main/java/com/tacz/guns/mixin/client/iris/IrisCompatMixinPlugin.java")
        for term in ("getLoadingModList().getModFileById(\"iris\")", "getContents()",
                     "targets/WorldRenderTargets.class", "pipeline/transform/WorldShaderTransformer.class",
                     "IrisWorldHookSignatures.matches(contents::readFile)"):
            self.assertIn(term, plugin)
        shader = code("src/main/java/com/tacz/guns/mixin/client/iris/IrisWorldShaderMixin.java")
        self.assertIn("WorldShaderTransformer;patchMatrices(Ljava/util/Map;Z)Ljava/util/Map;", shader)
        self.assertIn("ProgramSamplers;finish()V", shader)
        self.assertEqual(2, shader.count("require = 1"))
        self.assertLess(shader.index("tacz$scopeBinding.register(samplers)"), shader.index("original.call(samplers)"))
        self.assertIn("if (binding == null) return sources", shader)
        self.assertNotIn("beginDraw(", shader)
        self.assertNotIn("endDraw(", shader)

    def test_iris_world_phase_uses_actual_pass_and_owned_assignments_only(self):
        phase = code("src/main/java/com/tacz/guns/mixin/client/iris/IrisWorldPhaseMixin.java")
        self.assertIn("WorldRenderTargets$Phase;)Lnet/irisshaders/iris/pipeline/programs/ShaderKey;", phase)
        self.assertIn("Object key = original.call(iris, source, phase)", phase)
        self.assertIn('"tacz".equals(source.getLocation().getNamespace())', phase)
        self.assertIn("IrisCompat.ownsHandAssignment(source)", phase)
        self.assertIn("IrisWorldPhase.select(owned, phase, key)", phase)
        self.assertIn("require = 1", phase)
        compat = code("src/main/java/com/tacz/guns/compat/iris/IrisCompat.java")
        self.assertIn("new IdentityHashMap<>()", compat)
        self.assertIn("ASSIGNED_PIPELINES.put(pipeline, irisProgramName)", compat)
        self.assertIn('return "HAND".equals(program) || "HAND_TRANSLUCENT".equals(program)', compat)
        prewarm = code("src/main/java/com/tacz/guns/mixin/client/iris/IrisWorldPrewarmMixin.java")
        self.assertIn("forEachMapping(Lnet/irisshaders/iris/pipeline/IrisRenderingPipeline;Ljava/util/function/BiConsumer;)V", prewarm)
        self.assertIn("IrisWorldPhase.withAlternates", prewarm)
        self.assertIn("IrisCompat.ownsHandAssignment(pipeline)", prewarm)
        self.assertIn("argsOnly = true", prewarm)
        plugin = code("src/main/java/com/tacz/guns/mixin/client/iris/IrisCompatMixinPlugin.java")
        self.assertIn(".IrisWorldPrewarmMixin", plugin)

    def test_known_iris_hand_assignments_are_registered_before_level_render(self):
        game = code("src/main/java/com/tacz/guns/mixin/client/GameRendererMixin.java")
        frame = game[game.index('private void tacz$beginScopeFrame('):]
        self.assertIn("if (minecraft.level != null)", frame)
        self.assertLess(frame.index("ScopePipelinePrewarm.prepareIrisHandAssignments()"),
                        frame.index("ScopePipRenderer.prewarmShaderPipelineIfNeeded()"))
        warmup = code("src/main/java/com/tacz/guns/client/render/scope/ScopePipelinePrewarm.java")
        for term in ("ModList.get().isLoaded(CompatRegistry.IRIS)", "IrisHandAssignmentWarmup.runIndependent(",
                     "ScopeBodyRenderTypes::prepareIrisHandPipelines",
                     "ScopeTextRenderTypes::prepareIrisHandPipelines",
                     "IlluminatedMaterials::prepareIrisHandPipelines",
                     "SnowstormMaterials::prepareIrisHandPipelines"):
            self.assertIn(term, warmup)
        lit = code("src/main/java/com/tacz/guns/client/model/bedrock/IlluminatedMaterials.java")
        self.assertIn("for (Body body : Body.values())", lit)
        self.assertIn("new Pass(body, true)", lit)
        snow = code("src/main/java/com/tacz/guns/client/particle/bedrock/particle/world/SnowstormMaterials.java")
        self.assertIn("new Pass(false, false, true)", snow)
        self.assertIn("new Pass(false, true, true)", snow)

    def test_world_sampler_failure_cannot_silently_fall_back_to_albedo(self):
        bridge = code("src/main/java/com/tacz/guns/compat/iris/IrisWorldShaderScopeMask.java")
        self.assertIn('field(shader, "drawResources")', bridge)
        self.assertIn('getMethod("getWhitePixel")', bridge)
        self.assertIn("view.getWidth(0) == 1 && view.getHeight(0) == 1", bridge)
        self.assertIn("throw new IllegalStateException(\"Cannot register Iris WorldShader scope samplers", bridge)
        self.assertIn("!registered.containsKey(IrisWorldScopeSource.RETICLE)", bridge)
        self.assertIn("ScopeMaskTarget.current()", bridge)
        self.assertNotIn("clearColorTexture", bridge)
        self.assertNotIn("ThreadLocal", bridge)

    def test_scope_shadow_hook_reports_only_inside_the_prewarm_window(self):
        mixin = code("src/main/java/com/tacz/guns/mixin/client/iris/IrisShadowResolutionMixin.java")
        start = mixin.index("if (!IrisScopePipelineCompat.isBuildingScopePipeline())")
        reported = mixin.index("IrisScopePipelineCompat.noteShadowResolutionIntercepted()", start)
        self.assertLess(reported, mixin.index("RenderConfig.SCOPE_PIP_SHADOW_SCALE", reported))
        compat = code("src/main/java/com/tacz/guns/compat/iris/IrisScopePipelineCompat.java")
        self.assertIn("if (buildingScopePipeline)", compat)
        self.assertIn("scopeWasAbsent && !shadowHookRanDuringBuild && reducedShadowScaleRequested()", compat)

    def test_scope_shadow_help_does_not_promise_rebuild_on_dimension_change(self):
        key = "config.tacz.client.render.scope_pip_shadow_scale.desc"
        english = json.loads(read("src/main/resources/assets/tacz/lang/en_us.json"))[key]
        chinese = json.loads(read("src/main/resources/assets/tacz/lang/zh_cn.json"))[key]
        self.assertIn("rebuilt", english)
        self.assertNotIn("dimension", english.lower())
        self.assertIn("重建", chinese)
        self.assertNotIn("维度", chinese)
        config = read("src/main/java/com/tacz/guns/config/client/RenderConfig.java")
        start = config.index("SCOPE_PIP_SHADOW_SCALE = builder")
        end = config.index('.defineInRange("ScopePipShadowScale"', start)
        self.assertNotIn("change dimension", config[start:end].lower())
        for language in ("en_us", "zh_cn"):
            strings = json.loads(read("src/main/resources/assets/tacz/lang/" + language + ".json"))
            self.assertIn("config.tacz.client.render.scope_pip_shadow_scale.desc", strings)

    def test_scope_target_resize_is_scheduled_before_frame_preparation(self):
        renderer = body("src/main/java/com/tacz/guns/client/render/scope/ScopeMaskRenderer.java",
                        "public static void beginFrame()", "public static boolean hasMaskThisFrame()")
        self.assertIn("boolean previousMaskAvailable = ScopeMaskTarget.beginFrame()", renderer)
        self.assertIn("lensLastFrame = previousMaskAvailable ? lensThisFrame : null", renderer)
        self.assertIn("maskDrawnLastFrame = previousMaskAvailable && maskDrawnThisFrame", renderer)
        self.assertIn("viewmodelClipMaskLastFrame = previousMaskAvailable && viewmodelClipMaskThisFrame", renderer)
        game = code("src/main/java/com/tacz/guns/mixin/client/GameRendererMixin.java")
        self.assertRegex(game, r'@Inject\(method = "extract", at = @At\("HEAD"\)\)\s*'
                               r'private void tacz\$beginScopeFrame\([^)]*\)\s*\{[^}]*ScopeMaskRenderer\.beginFrame\(\)')
        target = body("src/main/java/com/tacz/guns/client/render/scope/ScopeMaskTarget.java",
                      "public static TextureTarget getOrCreate()", "private static TextureTarget replaceTarget(")
        self.assertRegex(target, r'if\s*\(target != null\)\s*\{\s*return target;\s*\}')
        self.assertIn("ScopeMaskTextureHandle.retarget(color, view)",
                      code("src/main/java/com/tacz/guns/client/render/scope/ScopeMaskTarget.java"))

    def test_scope_policy_consumes_sight_switch_and_both_mask_bits(self):
        source = code("src/main/java/com/tacz/guns/client/model/BedrockAttachmentModel.java")
        for term in ("RenderConfig.SCOPE_SIGHT_CLIP_FIX.get()", "!activeGroupIsScope()",
                     "RenderConfig.SCOPE_SIGHT_RETICLE_CLIP.get()", "ScopeClipPolicy.select(",
                     "ScopeClipPolicy.RETICLE", "ScopeClipPolicy.VIEWMODEL"):
            self.assertIn(term, source)

    def test_laser_debug_observes_actual_color_and_is_throttled(self):
        source = code("src/main/java/com/tacz/guns/client/model/functional/BeamRenderer.java")
        color = source.index("LaserColorUtil.getLaserColor(")
        enabled = source.index("RenderConfig.LASER_DEBUG.get()", color)
        submit = source.index("collector.submitCustomGeometry(", enabled)
        self.assertIn("lastLaserDebugLogMs", source[enabled:submit])
        self.assertIn("color & 0xFFFFFF", source[enabled:submit])

    def test_mesh_cache_is_invalidated_before_client_index_rebuild(self):
        reload = body("src/main/java/com/tacz/guns/client/resource/ClientAssetsManager.java",
                      "class ClientIndexReloadListener", "public AdsPreset getAdsPreset(")
        self.assertIn("barrier.wait(null).thenRunAsync(", reload)
        self.assertLess(reload.index("PolyMeshSupport.invalidateParseCache()"), reload.index("ClientIndexManager.reload()"))
        self.assertIn("gameExecutor", reload)
        self.assertIn("GUN_DISPLAY.values().forEach(GunDisplayInstance::retireModels)",
                      code("src/main/java/com/tacz/guns/client/resource/ClientIndexManager.java"))

    def test_mesh_gun_and_additional_magazine_share_the_first_person_scope_gate(self):
        source = code("src/main/java/cn/sh1rocu/tacz/compat/meshloader/model/TaczPolyMeshGunModel.java")
        self.assertIn("PolyMeshSubmission.submit(polyMeshModel.capture(poseStack, light)", source)
        self.assertEqual(2, source.count("PolyMeshSubmission.submit(polyMeshModel.captureSubtree("))
        self.assertGreaterEqual(source.count("transformType != null && transformType.firstPerson()"), 2)
        submit = code("src/main/java/cn/sh1rocu/tacz/compat/meshloader/model/PolyMeshSubmission.java")
        self.assertIn("ScopeBodyRenderTypes.clipForViewmodel(cutout, texture, true)", submit)
        self.assertIn("RenderTypes.entityTranslucent(texture)", submit)

    def test_mesh_diagnostic_config_defaults_and_localization(self):
        config = code("src/main/java/cn/sh1rocu/tacz/compat/meshloader/config/MeshyConfig.java")
        ui = code("src/main/java/com/tacz/guns/compat/cloth/client/RenderClothConfig.java")
        names = (("POLY_MIRROR_REVERSE_WINDING", "MeshPolyMirrorReverseWinding", "mesh_poly_mirror_reverse_winding"),
                 ("POLY_PREFER_PACK_NORMALS", "MeshPolyPreferPackNormals", "mesh_poly_prefer_pack_normals"),
                 ("POLY_INVERT_NORMALS", "MeshPolyInvertNormals", "mesh_poly_invert_normals"))
        languages = [json.loads(read("src/main/resources/assets/tacz/lang/" + lang + ".json")) for lang in ("en_us", "zh_cn")]
        for field, key, ui_key in names:
            self.assertIn(f'{field} = builder.define("{key}", false)', config)
            self.assertIn(f'MeshyConfig.{field}::set', ui)
            for language in languages:
                for suffix in ("", ".desc"):
                    self.assertTrue(language.get("config.tacz.client.render." + ui_key + suffix))

    def test_base_item_camera_debug_probe_is_gated_before_the_transform(self):
        source = body("src/main/java/com/tacz/guns/client/renderer/item/AnimateGeoItemRenderer.java",
                      "public void applyItemInHandCameraAnimation(BeforeRenderHandEvent event, ItemStack stack, float multiplier)",
                      "public void doExtraTransforms(")
        self.assertLess(source.index("RenderConfig.RECOIL_DEBUG.get()"), source.index("debugRecoilItemCam("))
        self.assertLess(source.index("debugRecoilItemCam("), source.index("poseStack.mulPose(quaternion)"))  # 26.2 PoseStack API: mulPose (26.3 renamed to rotate)

    def test_unimplemented_experimental_and_sway_config_values_are_marked_inert(self):
        config = read("src/main/java/com/tacz/guns/config/client/RenderConfig.java")
        for name in ("AIMING_SWAY_INTENSITY", "SCOPE_PIP_RELEASE_IDLE_PIPELINE", "SCOPE_PIP_IDLE_RELEASE_DELAY_FRAMES"):
            start = config.index(name + " = builder")
            end = config.index(".define", start)
            self.assertIn("no effect", config[start:end].lower(), name)


if __name__ == "__main__":
    unittest.main(verbosity=2)
