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
    // 本仓（26.2）当前只接入了 26.3 的 Molang 运行时契约组；其余 CORE/YSM/API/LIGHT
    // 组依赖 26.3 的隔离夹具，尚未移植，按下表把它们置空而不是伪造通过。
    private static final long EXPECTED_CORE_TESTS = 1;
    private static final List<String> CORE = List.of(
            "com.tacz.guns.util.time.GunTimeTest"
    );
    private static final String YSM_CLASS = "com.tacz.guns.compat.ysm.YsmCompatContractTest";
    private static final long EXPECTED_YSM_TESTS = 0;
    private static final List<String> API = List.of();
    private static final long EXPECTED_API_TESTS = 0;
    private static final List<String> MOLANG = List.of(
            "com.tacz.guns.client.particle.ParticleMolangContractTest",
            "com.tacz.guns.client.particle.ParticleMolangRuntimeTest"
    );
    private static final long EXPECTED_MOLANG_TESTS = 11;
    private static final String LIGHT_CLASS = "com.tacz.guns.client.render.light.WorldFlashExtractionContractTest";
    private static final long EXPECTED_LIGHT_TESTS = 0;
    private static final String ISSUE_CLASS = "com.tacz.guns.item.ReloadKnownIssuesTest";
    private static final Set<String> EXPECTED_ISSUES = Set.of();

    public static void main(String[] args) {
        if (args.length != 1 || !(args[0].equals("core") || args[0].equals("known")
                || args[0].equals("ysm") || args[0].equals("api") || args[0].equals("molang") || args[0].equals("light"))) {
            System.err.println("Usage: SuiteLauncher core|known|ysm|api|molang|light");
            System.exit(2);
        }
        boolean known = args[0].equals("known");
        boolean ysm = args[0].equals("ysm");
        boolean api = args[0].equals("api");
        boolean molang = args[0].equals("molang");
        boolean light = args[0].equals("light");
        var classes = known ? List.of(ISSUE_CLASS) : ysm ? List.of(YSM_CLASS)
                : api ? API : molang ? MOLANG : light ? List.of(LIGHT_CLASS) : CORE;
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
            long expected = ysm ? EXPECTED_YSM_TESTS : api ? EXPECTED_API_TESTS
                    : molang ? EXPECTED_MOLANG_TESTS : light ? EXPECTED_LIGHT_TESTS : EXPECTED_CORE_TESTS;
            if (summary.getTestsFoundCount() != expected) {
                System.err.printf("Expected %d %s tests, discovered %d; review changes and update the manifest count.%n",
                        expected, ysm ? "YSM fixture" : api ? "production API" : molang ? "Molang fixture" : light ? "light fixture" : "core", summary.getTestsFoundCount());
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
