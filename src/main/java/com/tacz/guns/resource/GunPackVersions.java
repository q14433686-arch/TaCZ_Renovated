package com.tacz.guns.resource;

import net.neoforged.fml.ModList;
import org.apache.maven.artifact.versioning.ArtifactVersion;
import org.apache.maven.artifact.versioning.DefaultArtifactVersion;
import org.apache.maven.artifact.versioning.InvalidVersionSpecificationException;
import org.apache.maven.artifact.versioning.VersionRange;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Gun-pack dependency predicates for the NeoForge line.
 *
 * <p>Ported from the Fabric sister line's {@code GunPackVersions} (1.2.0 content baseline,
 * {@code 05232859}): the same validation semantics — malformed exact/interval specs are
 * rejected, comma-separated bracketed alternatives are OR-ed, a spec with no bound text at
 * all means "any version" — but matching runs on Maven {@link VersionRange} instead of
 * Fabric's {@code VersionPredicate}, the NeoForge loader surface. Build metadata
 * ("+...") is stripped from mod versions before comparison (charter 7.4), matching the
 * sister line's semver behaviour of ignoring build metadata.</p>
 *
 * <p>Supported spec forms: bracketed intervals and unions ({@code [1.21.1],[1.21.11]},
 * {@code [1.21,1.22)}, {@code (1.21.10,)}, {@code [1.21.11]}), exact bare versions
 * ({@code 1.21.11}), {@code >=x} and {@code >x}. Fabric-only predicate sugar ({@code ~},
 * {@code ^}, {@code *}, comma conjunctions outside bracketed unions) is not translated on
 * this line; such a spec raises {@link InvalidVersionSpecificationException} and the pack
 * is skipped with a warning. Recorded in docs/records/PORT_120_TO_12111_20261223.md.</p>
 */
public final class GunPackVersions {
    private static final Pattern UNION = Pattern.compile("(?<=[\\])]),\\s*(?=[\\[(])");
    private static final Pattern INTERVAL = Pattern.compile("([\\[(])\\s*([^,\\[\\]()\\s]*)\\s*(?:,\\s*([^,\\[\\]()\\s]*)\\s*)?([\\])])");

    private GunPackVersions() {
    }

    /**
     * True when {@code version} satisfies {@code spec}. Callers pass versions with build
     * metadata already stripped ({@link #stripBuildMetadata}); the MC version string
     * ({@code SharedConstants.getCurrentVersion().name()}) carries none.
     */
    public static boolean matches(String spec, ArtifactVersion version) throws InvalidVersionSpecificationException {
        if (spec == null || spec.isBlank()) {
            throw new IllegalArgumentException("Missing version range");
        }
        String range = spec.trim();
        if (!range.startsWith("[") && !range.startsWith("(")) {
            return parseGunPackRange(range).containsVersion(version); // bare/exact, >=, > (Maven semantics)
        }
        // Bracketed spec: validate every alternative with the sister grammar, then let Maven
        // evaluate the normalized union (Maven natively OR-s comma-separated intervals).
        StringBuilder normalized = new StringBuilder();
        boolean hasBound = false;
        for (String part : UNION.split(range, -1)) {
            Matcher m = INTERVAL.matcher(part.trim());
            if (!m.matches()) {
                throw new IllegalArgumentException("Malformed version range: " + spec);
            }
            String lower = m.group(2);
            String upper = m.group(3);
            if (upper == null) {
                // Single-bound form is an exact version and must be [x]; (x] and (x) are rejected.
                if (!m.group(1).equals("[") || !m.group(4).equals("]") || lower.isEmpty()) {
                    throw new IllegalArgumentException("Malformed exact version: " + part);
                }
                if (normalized.length() > 0) {
                    normalized.append(',');
                }
                normalized.append('[').append(lower).append(']');
                hasBound = true;
            } else {
                if (normalized.length() > 0) {
                    normalized.append(',');
                }
                // An empty upper bound means "unbounded above": Maven wants ')', not a bare comma + ']'.
                String close = upper.isEmpty() ? ")" : upper + m.group(4);
                normalized.append(m.group(1)).append(lower).append(',').append(close);
                hasBound = hasBound || !lower.isEmpty() || !upper.isEmpty();
            }
        }
        if (!hasBound) {
            // No bound text anywhere: "any version" (the sister line's "*" case). Maven's
            // empty-spec range does not reliably match every version, so short-circuit here.
            return true;
        }
        return VersionRange.createFromVersionSpec(normalized.toString()).containsVersion(version);
    }

    /**
     * Dependency gate used when scanning gun packs. With {@code advisoryMinecraft} the
     * {@code minecraft} entry is skipped here — the loader checks it advisory-only (warn,
     * do not skip the pack), matching the sister line. Every other entry must resolve to
     * an installed mod whose version satisfies the spec.
     */
    static boolean dependenciesMatch(Map<String, String> dependencies, boolean advisoryMinecraft) throws InvalidVersionSpecificationException {
        if (dependencies == null) {
            return true;
        }
        for (Map.Entry<String, String> entry : dependencies.entrySet()) {
            String id = entry.getKey();
            if (advisoryMinecraft && id.equals("minecraft")) {
                continue;
            }
            // This is a bundled port, not a second mod container with TaCZ's version.
            ArtifactVersion version = "lrtactical".equals(id)
                    ? new DefaultArtifactVersion("0.3.0")
                    : ModList.get().getModContainerById(id)
                            .map(mod -> stripBuildMetadata(mod.getModInfo().getVersion()))
                            .orElse(null);
            if (version == null || !matches(entry.getValue(), version)) {
                return false;
            }
        }
        return true;
    }

    /** Installed-mod lookup + build-metadata strip + {@link #matches}. Used by the legacy pack.json checker. */
    static boolean modVersionMatches(String modId, String spec) throws InvalidVersionSpecificationException {
        ArtifactVersion version = ModList.get().getModContainerById(modId)
                .map(mod -> stripBuildMetadata(mod.getModInfo().getVersion()))
                .orElse(null);
        return version != null && matches(spec, version);
    }

    static VersionRange parseGunPackRange(String spec) throws InvalidVersionSpecificationException {
        String trimmed = spec.trim();
        if (trimmed.startsWith(">=")) {
            return VersionRange.createFromVersionSpec("[" + trimmed.substring(2).trim() + ",)");
        }
        if (trimmed.startsWith(">")) {
            return VersionRange.createFromVersionSpec("(" + trimmed.substring(1).trim() + ",)");
        }
        if (trimmed.startsWith("[") || trimmed.startsWith("(")) {
            return VersionRange.createFromVersionSpec(trimmed);
        }
        // Sister parity: a bare version is an EXACT match. Maven's bare spec would mean
        // ">= x" (the old 1.1.8 line relied on that); the sister line's VersionPredicate
        // treats it as exact. Ecosystem packs use explicit ">=x" or bracketed "[x]".
        return VersionRange.createFromVersionSpec("[" + trimmed + "]");
    }

    static ArtifactVersion stripBuildMetadata(ArtifactVersion version) {
        String raw = version.toString();
        int plus = raw.indexOf('+');
        if (plus >= 0) {
            return new DefaultArtifactVersion(raw.substring(0, plus));
        }
        return version;
    }
}