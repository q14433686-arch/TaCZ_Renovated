import org.junit.platform.engine.support.descriptor.ClassSource;
import org.junit.platform.engine.discovery.DiscoverySelectors;
import org.junit.platform.engine.support.descriptor.MethodSource;
import org.junit.platform.launcher.LauncherDiscoveryRequest;
import org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder;
import org.junit.platform.launcher.core.LauncherFactory;
import org.junit.platform.launcher.listeners.SummaryGeneratingListener;
import org.opentest4j.AssertionFailedError;

import java.io.PrintWriter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/** Deliberately separate passing contracts from the expected, unresolved failures. */
public final class SuiteLauncher {
    // A reviewed manifest count prevents a silently removed @Test from producing a green run.
    private static final long EXPECTED_CORE_TESTS = 145;
    private static final List<String> CORE = List.of(
            "com.tacz.guns.client.gameplay.ClientActionTasksTest",
            "com.tacz.guns.client.gameplay.ShotEnvelopeTest",
            "com.tacz.guns.client.render.scope.ScopeHullFilterTest",
            "com.tacz.guns.client.render.scope.ScopeClipPolicyTest",
            "com.tacz.guns.client.render.light.SpillFieldTest",
            "com.tacz.guns.client.renderer.item.FirstPersonRenderMathTest",
            "com.tacz.guns.client.resource.DisplayBakeTest",
            "com.tacz.guns.client.resource.DisplayBakeContractTest",
            "com.tacz.guns.item.MagazineCapacityTest",
            "com.tacz.guns.resource.GunPackVersionsTest",
            "com.tacz.guns.resource.manager.AttachmentScriptManagerTest",
            "com.tacz.guns.util.CycleTaskTest",
            "com.tacz.guns.util.time.GunTimeTest",
            "com.tacz.guns.util.AmmoBoxReplacementTest",
            "com.tacz.guns.util.GunAttachmentChangeTest",
            "com.tacz.guns.util.RenderDistanceTest",
            "com.tacz.guns.util.AmmoConservationContractTest",
            "com.tacz.guns.util.AttachmentContractTest",
            "com.tacz.guns.util.RenderDistanceContractTest",
            "com.tacz.guns.mixin.client.GuiScopeHookContractTest",
            "com.tacz.guns.item.ReloadContractTest",
            "com.tacz.guns.item.LuaReloadContractTest",
            "com.tacz.guns.item.LuaReloadSafetyTest",
            "com.tacz.guns.item.BundledLuaReloadContractTest",
            "com.tacz.guns.resource.network.GunPackSyncContractTest"
    );
    private static final List<String> LR = List.of(
            "me.xjqsh.lrtactical.LrIntegrationContractTest",
            "me.xjqsh.lrtactical.LrSyncContractTest",
            "me.xjqsh.lrtactical.LrEffectsPacketContractTest",
            "me.xjqsh.lrtactical.LrCapabilityLifecycleTest",
            "me.xjqsh.lrtactical.SyncedDataHolderIdentityTest",
            "me.xjqsh.lrtactical.item.melee.CombatDataComboTest",
            "com.tacz.guns.client.network.ClientPacketConnectionContractTest",
            "com.tacz.guns.compat.playeranimator.pal.PalAnimationFactoryContractTest",
            "me.xjqsh.lrtactical.compat.pal.LrPalMovementContractTest"
    );
    private static final long EXPECTED_LR_TESTS = 58;
    private static final List<String> LR_COMBAT = List.of(
            "me.xjqsh.lrtactical.capability.CombatPropertiesContractTest",
            "me.xjqsh.lrtactical.client.input.MeleeInputContractTest",
            "me.xjqsh.lrtactical.effect.EffectCureProtectionContractTest",
            "me.xjqsh.lrtactical.entity.ThrowableMotionContractTest",
            "me.xjqsh.lrtactical.event.LrCombatEventsContractTest",
            "me.xjqsh.lrtactical.mixin.common.LrShieldBlockContractTest",
            "me.xjqsh.lrtactical.item.LrShieldEffectsContractTest");
    private static final long EXPECTED_LR_COMBAT_TESTS = 71; // LrShieldBlockContractTest rewritten to the 26.4 contract (11 -> 6)
    private static final List<String> HUD = List.of(
            "com.tacz.guns.client.tuning.TuningShareMigrationContractTest",
            "com.tacz.guns.client.tuning.TuningProfileMigrationContractTest",
            "com.tacz.guns.client.tuning.ForeignCrosshairsBridgeContractTest",
            "com.tacz.guns.client.tuning.foreign.Cs2CodesTest",
            "com.tacz.guns.client.tuning.foreign.ForeignCodesTest",
            "com.tacz.guns.client.renderer.crosshair.GunCrosshairRenderContractTest",
            "com.tacz.guns.client.gui.ViewTuningScreenContractTest",
            "com.tacz.guns.client.gui.HudAssignmentsContractTest"
    );
    private static final long EXPECTED_HUD_TESTS = 43;
    private static final List<String> JSON = List.of(
            "com.tacz.guns.client.tuning.TuningProfileStoreJsonContractTest",
            "me.xjqsh.lrtactical.item.melee.CombatDataJsonContractTest"
    );
    private static final long EXPECTED_JSON_TESTS = 6;
    private static final String SYNCED_DATA_CLASS = "com.tacz.guns.entity.sync.core.DataHolderPersistenceContractTest";
    private static final long EXPECTED_SYNCED_DATA_TESTS = 38;
    private static final String LOOT_CLASS = "com.tacz.guns.loot.GunPackLootContractTest";
    private static final long EXPECTED_LOOT_TESTS = 10;
    private static final String REGISTRY_CLASS = "com.tacz.guns.entity.sync.core.SyncedKeyRegistryContractTest";
    private static final long EXPECTED_REGISTRY_TESTS = 16;
    private static final String HANDSHAKE_CLASS = "com.tacz.guns.network.message.handshake.SyncedHandshakeContractTest";
    private static final long EXPECTED_HANDSHAKE_TESTS = 10;
    private static final String CONVERTER_CLASS = "com.tacz.guns.resource.convert.UniversalPackConverterConditionsTest";
    private static final long EXPECTED_CONVERTER_TESTS = 8;
    private static final String REI_CLASS = "com.tacz.guns.compat.rei.display.GunSmithTableDisplayContractTest";
    private static final long EXPECTED_REI_TESTS = 2;
    private static final String CONTROLLABLE_CLASS = "com.tacz.guns.compat.controllable.ControllableContractTest";
    private static final long EXPECTED_CONTROLLABLE_TESTS = 10;
    private static final String YSM_CLASS = "com.tacz.guns.compat.ysm.YsmCompatContractTest";
    private static final long EXPECTED_YSM_TESTS = 9;
    private static final List<String> API = List.of(
            "com.tacz.guns.compat.ysm.ProductionGunApiContractTest",
            "com.tacz.guns.compat.iris.IrisHandPhaseContractTest",
            "com.tacz.guns.compat.iris.IrisThermalDepthBiasContractTest",
            "com.tacz.guns.compat.iris.IrisWorldPhaseContractTest",
            "com.tacz.guns.compat.iris.IrisHandAssignmentWarmupTest",
            "com.tacz.guns.compat.iris.IrisWorldHookSignaturesTest",
            "com.tacz.guns.compat.iris.IrisWorldScopeSourceTest",
            "com.tacz.guns.compat.iris.IrisAssignmentContractTest"
    );
    private static final long EXPECTED_API_TESTS = 52;
    private static final String IRIS_LAZY_CLASS = "com.tacz.guns.compat.iris.IrisLazyHandIntegrationTest";
    private static final long EXPECTED_IRIS_LAZY_TESTS = 5;
    private static final String IRIS_WORLD_CLASS = "com.tacz.guns.compat.iris.IrisWorldScopeBindingTest";
    private static final long EXPECTED_IRIS_WORLD_TESTS = 10;
    private static final String IRIS_MATERIAL_CLASS = "com.tacz.guns.compat.iris.IrisHandMaterialRegistrationTest";
    private static final long EXPECTED_IRIS_MATERIAL_TESTS = 10;
    private static final String SCOPE_CLASS = "com.tacz.guns.client.render.scope.ScopeMaskLifecycleContractTest";
    private static final long EXPECTED_SCOPE_TESTS = 16;
    private static final String THERMAL_CLASS = "com.tacz.guns.client.render.scope.ScopeThermalMaterialContractTest";
    private static final long EXPECTED_THERMAL_TESTS = 13;
    private static final List<String> MOLANG = List.of(
            "com.tacz.guns.client.particle.ParticleMolangContractTest",
            "com.tacz.guns.client.particle.ParticleMolangRuntimeTest"
    );
    private static final long EXPECTED_MOLANG_TESTS = 11;
    private static final List<String> LIGHT = List.of(
            "com.tacz.guns.client.render.light.WorldFlashExtractionContractTest",
            "com.tacz.guns.client.render.light.DisplayRackHighlightContractTest"
    );
    private static final long EXPECTED_LIGHT_TESTS = 35;
    private static final List<String> MESH = List.of(
            "cn.sh1rocu.tacz.compat.meshloader.core.PolyMeshGeometryContractTest",
            "cn.sh1rocu.tacz.compat.meshloader.core.PolyMeshCacheContractTest",
            "cn.sh1rocu.tacz.compat.meshloader.core.MeshReloadContractTest",
            "cn.sh1rocu.tacz.compat.meshloader.model.PolyMeshSubmissionContractTest"
    );
    private static final long EXPECTED_MESH_TESTS = 24;
    private static final List<String> SYNC = List.of(
            "com.tacz.guns.client.model.ShellRegistryContractTest",
            "com.tacz.guns.client.model.InputContextContractTest",
            "com.tacz.guns.client.model.listener.camera.RecoilCameraContractTest",
            "com.tacz.guns.client.event.CameraRecoilApplicationContractTest",
            "com.tacz.guns.entity.TargetMinecartDamageContractTest",
            "com.tacz.guns.client.gui.GunPreviewScissorContractTest",
            "com.tacz.guns.compat.iris.ScopePipelinePrewarmContractTest",
            "com.tacz.guns.item.ItemNameContractTest",
            "com.tacz.guns.event.DimensionTravelContractTest",
            "com.tacz.guns.init.AttributeRegistryContractTest",
            "com.tacz.guns.resource.manager.TableRecipeConditionContractTest"
    );
    private static final long EXPECTED_SYNC_TESTS = 54;
    private static final String ISSUE_CLASS = "com.tacz.guns.item.ReloadKnownIssuesTest";
    private static final Set<String> EXPECTED_ISSUES = Set.of(
            "reentrantSourceFillsIntCounterAndRejectsRefund",
            "reentrantSourceDestroysGunAndRejectsRefund",
            "reentrantFuelSourceRemovesAllCapacityDuringDebit",
            "reentrantFuelSourceRemovesAllCapacityDuringRespawnDebit",
            "reentrantDirectInventoryReloadLosesPaidOverflow"
    );

    public static void main(String[] args) {
        if (args.length != 1 || !(args[0].equals("core") || args[0].equals("known")
                || args[0].equals("ysm") || args[0].equals("api") || args[0].equals("iris-lazy")
                || args[0].equals("iris-world") || args[0].equals("iris-material") || args[0].equals("scope")
                || args[0].equals("thermal") || args[0].equals("molang") || args[0].equals("light") || args[0].equals("mesh") || args[0].equals("sync")
                || args[0].equals("controllable") || args[0].equals("rei") || args[0].equals("lr") || args[0].equals("lr-combat") || args[0].equals("hud") || args[0].equals("json") || args[0].equals("synced-data") || args[0].equals("registry") || args[0].equals("handshake") || args[0].equals("loot") || args[0].equals("converter"))) {
            System.err.println("Usage: SuiteLauncher core|known|ysm|api|iris-lazy|iris-world|iris-material|scope|thermal|molang|light|mesh|sync|controllable|rei|lr|lr-combat|hud|json|synced-data|registry|handshake|loot|converter");
            System.exit(2);
        }
        boolean known = args[0].equals("known");
        boolean converter = args[0].equals("converter");
        boolean syncedData = args[0].equals("synced-data");
        boolean registry = args[0].equals("registry");
        boolean handshake = args[0].equals("handshake");
        boolean loot = args[0].equals("loot");
        boolean lr = args[0].equals("lr");
        boolean lrCombat = args[0].equals("lr-combat");
        boolean hud = args[0].equals("hud");
        boolean json = args[0].equals("json");
        boolean rei = args[0].equals("rei");
        boolean controllable = args[0].equals("controllable");
        boolean ysm = args[0].equals("ysm");
        boolean api = args[0].equals("api");
        boolean irisLazy = args[0].equals("iris-lazy");
        boolean irisWorld = args[0].equals("iris-world");
        boolean irisMaterial = args[0].equals("iris-material");
        boolean scope = args[0].equals("scope");
        boolean thermal = args[0].equals("thermal");
        boolean molang = args[0].equals("molang");
        boolean light = args[0].equals("light");
        boolean mesh = args[0].equals("mesh");
        boolean sync = args[0].equals("sync");
        var classes = known ? List.of(ISSUE_CLASS) : converter ? List.of(CONVERTER_CLASS) : syncedData ? List.of(SYNCED_DATA_CLASS) : registry ? List.of(REGISTRY_CLASS) : handshake ? List.of(HANDSHAKE_CLASS) : loot ? List.of(LOOT_CLASS) : lr ? LR : lrCombat ? LR_COMBAT : hud ? HUD : json ? JSON : rei ? List.of(REI_CLASS) : controllable ? List.of(CONTROLLABLE_CLASS) : ysm ? List.of(YSM_CLASS)
                : api ? API : irisLazy ? List.of(IRIS_LAZY_CLASS) : irisWorld ? List.of(IRIS_WORLD_CLASS)
                : irisMaterial ? List.of(IRIS_MATERIAL_CLASS) : scope ? List.of(SCOPE_CLASS)
                : thermal ? List.of(THERMAL_CLASS) : molang ? MOLANG : light ? LIGHT : mesh ? MESH : sync ? SYNC : CORE;
        var builder = LauncherDiscoveryRequestBuilder.request();
        for (String name : classes) builder.selectors(DiscoverySelectors.selectClass(name));
        LauncherDiscoveryRequest request = builder.build();
        var launcher = LauncherFactory.create();
        var plan = launcher.discover(request);
        for (String name : classes) {
            boolean found = plan.getRoots().stream().flatMap(root -> plan.getDescendants(root).stream())
                    .filter(id -> id.getSource().orElse(null) instanceof ClassSource source && source.getClassName().equals(name))
                    .anyMatch(id -> plan.getDescendants(id).stream().anyMatch(test -> test.isTest()));
            if (!found) {
                System.err.println("No tests discovered for " + name);
                System.exit(1);
            }
        }
        var listener = new SummaryGeneratingListener();
        launcher.registerTestExecutionListeners(listener);
        launcher.execute(request);
        var summary = listener.getSummary();
        if (!known) {
            summary.printTo(new PrintWriter(System.out, true));
            summary.printFailuresTo(new PrintWriter(System.err, true));
            long expected = converter ? EXPECTED_CONVERTER_TESTS : syncedData ? EXPECTED_SYNCED_DATA_TESTS : registry ? EXPECTED_REGISTRY_TESTS : handshake ? EXPECTED_HANDSHAKE_TESTS : loot ? EXPECTED_LOOT_TESTS : lr ? EXPECTED_LR_TESTS : lrCombat ? EXPECTED_LR_COMBAT_TESTS : hud ? EXPECTED_HUD_TESTS : json ? EXPECTED_JSON_TESTS : rei ? EXPECTED_REI_TESTS : controllable ? EXPECTED_CONTROLLABLE_TESTS : ysm ? EXPECTED_YSM_TESTS : api ? EXPECTED_API_TESTS
                    : irisLazy ? EXPECTED_IRIS_LAZY_TESTS : irisWorld ? EXPECTED_IRIS_WORLD_TESTS
                    : irisMaterial ? EXPECTED_IRIS_MATERIAL_TESTS : scope ? EXPECTED_SCOPE_TESTS
                    : thermal ? EXPECTED_THERMAL_TESTS : molang ? EXPECTED_MOLANG_TESTS : light ? EXPECTED_LIGHT_TESTS
                    : mesh ? EXPECTED_MESH_TESTS : sync ? EXPECTED_SYNC_TESTS : EXPECTED_CORE_TESTS;
            if (summary.getTestsFoundCount() != expected) {
                System.err.printf("Expected %d %s tests, discovered %d; review changes and update the manifest count.%n",
                        expected, args[0], summary.getTestsFoundCount());
                System.exit(1);
            }
            if (summary.getTestsStartedCount() != summary.getTestsFoundCount()
                    || summary.getTestsFailedCount() != 0 || summary.getTestsSkippedCount() != 0
                    || summary.getTestsAbortedCount() != 0 || summary.getContainersFailedCount() != 0) System.exit(1);
            return;
        }
        var seen = new HashSet<String>();
        boolean unexpected = summary.getTestsFoundCount() != EXPECTED_ISSUES.size()
                || summary.getTestsStartedCount() != EXPECTED_ISSUES.size()
                || summary.getTestsFailedCount() != EXPECTED_ISSUES.size()
                || summary.getTestsSkippedCount() != 0 || summary.getTestsAbortedCount() != 0
                || summary.getContainersFailedCount() != 0;
        var descriptions = new TreeSet<String>();
        for (var failure : summary.getFailures()) {
            var source = failure.getTestIdentifier().getSource().orElse(null);
            var error = failure.getException();
            if (!(source instanceof MethodSource method) || !ISSUE_CLASS.equals(method.getClassName())
                    || !EXPECTED_ISSUES.contains(method.getMethodName()) || !seen.add(method.getMethodName())
                    || !(error instanceof AssertionFailedError) || error.getMessage() == null
                    || !error.getMessage().startsWith("XFAIL:")) {
                unexpected = true;
            } else {
                descriptions.add(method.getMethodName() + ": " + error.getMessage());
            }
        }
        if (!seen.equals(EXPECTED_ISSUES)) unexpected = true;
        if (unexpected) {
            System.err.println("Known-issue probes changed, were skipped, or failed for an unexpected reason; review them.");
            summary.printTo(new PrintWriter(System.err, true));
            summary.printFailuresTo(new PrintWriter(System.err, true));
            System.exit(1);
        }
        System.out.println("KNOWN OPEN ISSUES: " + descriptions.size() + " expected assertion failures (NOT passes):");
        descriptions.forEach(description -> System.out.println("  " + description));
        System.out.println("These failures are reported separately; use the strict flag to fail the overall command.");
    }
}
