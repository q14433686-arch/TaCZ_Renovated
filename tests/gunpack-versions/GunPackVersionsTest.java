package com.tacz.guns.resource;

import org.apache.maven.artifact.versioning.ArtifactVersion;
import org.apache.maven.artifact.versioning.DefaultArtifactVersion;
import org.apache.maven.artifact.versioning.InvalidVersionSpecificationException;

/**
 * Standalone regression for the 1.2.0 gun-pack version predicates (sister-aligned validation
 * semantics, Maven matching). Pure logic only — no Minecraft, no FML: matches() never touches
 * ModList, so dependenciesMatch is out of scope here.
 */
public final class GunPackVersionsTest {
    public static void main(String[] args) throws Exception {
        // Exact bracketed versions (the 1.2.0 default pack declares "minecraft": "[1.21.11]").
        check(GunPackVersions.matches("[1.21.11]", ver("1.21.11")), "[1.21.11] matches 1.21.11");
        check(!GunPackVersions.matches("[1.21.11]", ver("1.21.1")), "[1.21.11] rejects 1.21.1");
        check(!GunPackVersions.matches("[1.21.11]", ver("1.21.11.1")), "[1.21.11] rejects 1.21.11.1");

        // Bare exact versions.
        check(GunPackVersions.matches("1.1.8", ver("1.1.8")), "bare exact matches");
        check(!GunPackVersions.matches("1.1.8", ver("1.1.9")), "bare exact rejects neighbor");

        // Unions are OR-ed (sister grammar).
        check(GunPackVersions.matches("[1.21.1],[1.21.11]", ver("1.21.1")), "union lower");
        check(GunPackVersions.matches("[1.21.1],[1.21.11]", ver("1.21.11")), "union upper");
        check(!GunPackVersions.matches("[1.21.1],[1.21.11]", ver("1.21.2")), "union rejects middle");
        check(GunPackVersions.matches("[1.0,2.0], [3.0]", ver("3.0")), "union with space");

        // Intervals with inclusive/exclusive bounds and open ends.
        check(GunPackVersions.matches("[1.21,1.22)", ver("1.21.11")), "range inside");
        check(!GunPackVersions.matches("[1.21,1.22)", ver("1.22")), "range upper exclusive");
        check(GunPackVersions.matches("(1.21.10,)", ver("1.21.11")), "open lower matches above");
        check(!GunPackVersions.matches("(1.21.10,)", ver("1.21.10")), "open lower rejects bound");
        check(GunPackVersions.matches("[,1.21.11]", ver("1.21.1")), "open lower bound inclusive");
        check(GunPackVersions.matches("[1.0,]", ver("5.0")), "empty upper is unbounded");
        check(GunPackVersions.matches("(,)", ver("9.9")), "no bounds means any");

        // >= / > pre-conversion (existing line semantics, charter 7.4).
        check(GunPackVersions.matches(">=1.1.8", ver("1.1.8")), ">= lower inclusive");
        check(GunPackVersions.matches(">=1.1.8", ver("1.2.0")), ">= above");
        check(!GunPackVersions.matches(">=1.1.8", ver("1.1.7")), ">= rejects below");
        check(!GunPackVersions.matches(">1.1.8", ver("1.1.8")), "> rejects bound");
        check(GunPackVersions.matches(">1.1.8", ver("1.1.9")), "> above");

        // Malformed specs are rejected with the sister line's error semantics.
        checkThrows("[1.21.11", "unclosed interval");
        checkThrows("(1.21.11]", "single-bound paren form");
        checkThrows("[1.21.11)", "single-bound mixed brackets");
        checkThrows("[1.21.11,1.21.12,1.22]", "double comma in one alternative");
        checkThrows(null, "null spec");
        checkThrows("", "blank spec");
        checkThrows("   ", "whitespace spec");

        // Build metadata is stripped by the caller before matching (charter 7.4).
        ArtifactVersion withMeta = GunPackVersions.stripBuildMetadata(
                new DefaultArtifactVersion("1.1.8+neoforge.1.21.11.R3-hotfix4"));
        check(GunPackVersions.matches("[1.1.8]", withMeta), "stripped build metadata matches exact");
        check(GunPackVersions.matches(">=1.1.8", withMeta), "stripped build metadata matches >=");

        System.out.println("PASS: gun-pack version predicates (exact/union/range/>=/malformed/metadata)");
    }

    private static ArtifactVersion ver(String s) {
        return new DefaultArtifactVersion(s);
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            System.err.println("FAIL: " + message);
            System.exit(1);
        }
    }

    private static void checkThrows(String spec, String message) {
        try {
            GunPackVersions.matches(spec, ver("1.21.11"));
        } catch (IllegalArgumentException e) {
            return;
        } catch (InvalidVersionSpecificationException e) {
            System.err.println("FAIL: " + message + " threw wrong type: " + e);
            System.exit(1);
        }
        System.err.println("FAIL: " + message + " did not throw");
        System.exit(1);
    }
}