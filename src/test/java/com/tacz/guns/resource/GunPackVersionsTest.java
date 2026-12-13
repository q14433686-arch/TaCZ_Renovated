package com.tacz.guns.resource;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class GunPackVersionsTest {
    @Test
    void semanticAndMavenRangesIgnoreBuildMetadata() throws Exception {
        var version = GunPackVersions.Version.parse("1.2.0+neoforge.26.3.R1");
        assertTrue(GunPackVersions.matches("[1.2.0]", version));
        assertTrue(GunPackVersions.matches(">=1.1.8 <1.3", version));
        assertTrue(GunPackVersions.matches("[1.21.1],[1.2.0]", version));
        assertFalse(GunPackVersions.matches("[1.1.8,1.2.0)", version));
        assertFalse(GunPackVersions.matches("(1.2.0,)", version));
    }

    @Test
    void wildcardAndPrereleasePredicatesMatchTheSisterDialect() throws Exception {
        var version = GunPackVersions.Version.parse("1.2.3");
        assertTrue(GunPackVersions.matches("1.x", version));
        assertTrue(GunPackVersions.matches("1.2.x", version));
        assertTrue(GunPackVersions.matches("~1.2.0", version));
        assertFalse(GunPackVersions.matches("1.3.x", version));
        assertFalse(GunPackVersions.matches("^2", version));
        assertFalse(GunPackVersions.matches(">=1.2.3", GunPackVersions.Version.parse("1.2.3-beta")));
        assertTrue(GunPackVersions.matches("*", version));
    }

    @Test
    void malformedRangesAndUnmatchedRequiredDependenciesAreNotAccepted() throws Exception {
        var version = GunPackVersions.Version.parse("26.3");
        assertThrows(IllegalArgumentException.class, () -> GunPackVersions.matches("[1,2", version));
        assertThrows(IllegalArgumentException.class, () -> GunPackVersions.matches("[26.3],[broken", version));
        assertTrue(GunPackVersions.dependenciesMatch(Map.of("lrtactical", "[0.3.0]", "minecraft", "[1.21.1]"), true));
        assertFalse(GunPackVersions.dependenciesMatch(Map.of("lrtactical", ">=1"), true));
    }
}
