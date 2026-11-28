package com.tacz.guns.resource;

/** Version comparisons run the production parser without loading Minecraft or a mod loader. */
public final class GunPackVersionPredicateTest {
    private static void yes(String spec, String version) {
        if (!GunPackVersionPredicate.matches(spec, version)) throw new AssertionError(spec + " should match " + version);
    }
    private static void no(String spec, String version) {
        if (GunPackVersionPredicate.matches(spec, version)) throw new AssertionError(spec + " should not match " + version);
    }
    private static void bad(String spec) {
        try {
            GunPackVersionPredicate.matches(spec, "1.21.11");
            throw new AssertionError("Expected invalid range: " + spec);
        } catch (IllegalArgumentException expected) {
            // Expected.
        }
    }
    public static void main(String[] args) {
        yes("[1.21.1],[1.21.11]", "1.21.11");
        yes(">=1.21.10 <1.22", "1.21.11");
        no(">=1.21.10 <1.22", "1.22");
        yes("[1.2.0]", "1.2.0+neoforge.1.21.11.R1");
        no("[1.1.8,1.2.0)", "1.2.0+metadata");
        no("(1.2.0,)", "1.2.0");
        no("1.1.8", "1.2.0");
        yes(">=1.1.8", "1.2.0");
        no(">=1.2", "1.1.8+neoforge");
        yes("*", "1.21.11");
        yes("1.21.x", "1.21.11");
        yes("1.x.x", "1.21.11");
        no("1.20.x", "1.21.11");
        yes("~1.21.1", "1.21.11");
        no("~1.21.1", "1.22.0");
        yes("^0.2.0", "0.5.1"); // Fabric's ^ means the same major, including zero.
        no("^1.2.0", "2.0.0");
        no(">=1.2.0", "1.2.0-rc.2");
        yes(">1.2.0-rc.2 <1.2.0", "1.2.0-rc.10");
        yes("named-release", "named-release");
        bad(">named-release");
        bad("[1,2");
        bad("[1.21.11],[1,2"); // even a later malformed alternative is validated
        bad(">=1.x");
        bad("1.x.2");
        bad("");
        System.out.println("Gun-pack version predicates passed");
    }
}
