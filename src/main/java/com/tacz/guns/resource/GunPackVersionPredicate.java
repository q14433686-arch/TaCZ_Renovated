package com.tacz.guns.resource;

import java.math.BigInteger;
import java.util.Arrays;
import java.util.regex.Pattern;

/**
 * Loader-independent gun-pack version predicates. Supports Fabric-style conjunctions and
 * wildcards as well as Maven-style interval unions used by universal gun packs.
 * Build metadata does not affect a semantic-version comparison.
 */
public final class GunPackVersionPredicate {
    private static final Pattern UNION = Pattern.compile("(?<=[\\])]),\\s*(?=[\\[(])");
    private static final Pattern INTERVAL = Pattern.compile("([\\[(])\\s*([^,\\[\\]()\\s]*)\\s*(?:,\\s*([^,\\[\\]()\\s]*)\\s*)?([\\])])");
    private static final Pattern SEMVER = Pattern.compile("([0-9]+(?:\\.[0-9]+)*)(?:-([0-9A-Za-z-]+(?:\\.[0-9A-Za-z-]+)*))?(?:\\+[^\\s]+)?");
    private static final Pattern WILDCARD = Pattern.compile("([0-9]+(?:\\.[0-9]+)*)\\.(?:[xX*])(?:\\.(?:[xX*]))*");

    private GunPackVersionPredicate() {}

    public static boolean matches(String spec, String version) {
        if (spec == null || spec.isBlank() || version == null || version.isBlank()) {
            throw new IllegalArgumentException("Missing version or range");
        }
        String range = spec.trim();
        if (range.startsWith("[") || range.startsWith("(")) {
            boolean result = false;
            // Do not stop at the first match: every alternative must be well formed.
            for (String part : UNION.split(range, -1)) {
                var m = INTERVAL.matcher(part.trim());
                if (!m.matches()) throw new IllegalArgumentException("Malformed version range: " + spec);
                String lower = m.group(2), upper = m.group(3);
                if (upper == null) {
                    if (!m.group(1).equals("[") || !m.group(4).equals("]") || lower.isEmpty()) {
                        throw new IllegalArgumentException("Malformed exact version: " + part);
                    }
                    result |= term("=" + lower, version);
                } else {
                    boolean matchesLower = lower.isEmpty() || term((m.group(1).equals("[") ? ">=" : ">") + lower, version);
                    boolean matchesUpper = upper.isEmpty() || term((m.group(4).equals("]") ? "<=" : "<") + upper, version);
                    result |= matchesLower && matchesUpper;
                }
            }
            return result;
        }
        boolean result = true;
        for (String term : range.split("\\s+")) result &= term(term, version);
        return result;
    }

    private static boolean term(String term, String actual) {
        if (term.equals("*")) return true;
        String op = "=";
        for (String candidate : new String[]{">=", "<=", ">", "<", "=", "~", "^"}) {
            if (term.startsWith(candidate)) {
                op = candidate;
                term = term.substring(candidate.length());
                break;
            }
        }
        if (term.isEmpty()) throw new IllegalArgumentException("Missing version in predicate");
        var wildcard = WILDCARD.matcher(term);
        Version value = Version.parse(actual);
        if (wildcard.matches()) {
            if (!op.equals("=")) throw new IllegalArgumentException("Wildcard requires equality: " + term);
            if (value == null) return false;
            String[] prefix = wildcard.group(1).split("\\.");
            for (int i = 0; i < prefix.length; i++) {
                if (!value.component(i).equals(new BigInteger(prefix[i]))) return false;
            }
            return true;
        }
        if (term.indexOf('*') >= 0 || term.matches(".*(?:^|\\.)[xX](?:\\.|$).*")) {
            throw new IllegalArgumentException("Invalid wildcard version: " + term);
        }
        Version reference = Version.parse(term);
        if (reference == null && (op.equals(">") || op.equals("<"))) {
            // Fabric rejects exclusive comparisons against a non-semantic reference.
            throw new IllegalArgumentException("Exclusive predicate requires a semantic version: " + term);
        }
        if (value == null || reference == null) {
            // Inclusive comparisons involving a non-semver value are exact strings;
            // never guess an ordering for a loader's arbitrary version text.
            return !op.equals(">") && !op.equals("<") && actual.equals(term);
        }
        int cmp = value.compareTo(reference);
        return switch (op) {
            case ">=" -> cmp >= 0;
            case "<=" -> cmp <= 0;
            case ">" -> cmp > 0;
            case "<" -> cmp < 0;
            case "~" -> cmp >= 0 && value.component(0).equals(reference.component(0))
                    && value.component(1).equals(reference.component(1));
            case "^" -> cmp >= 0 && value.component(0).equals(reference.component(0));
            default -> cmp == 0;
        };
    }

    private record Version(BigInteger[] components, String prerelease) implements Comparable<Version> {
        static Version parse(String text) {
            var match = SEMVER.matcher(text);
            if (!match.matches()) return null;
            return new Version(Arrays.stream(match.group(1).split("\\.")).map(BigInteger::new).toArray(BigInteger[]::new), match.group(2));
        }
        BigInteger component(int i) { return i < components.length ? components[i] : BigInteger.ZERO; }
        @Override public int compareTo(Version other) {
            for (int i = 0; i < Math.max(components.length, other.components.length); i++) {
                int result = component(i).compareTo(other.component(i));
                if (result != 0) return result;
            }
            if (prerelease == null || other.prerelease == null) {
                return prerelease == null ? (other.prerelease == null ? 0 : 1) : -1;
            }
            String[] a = prerelease.split("\\."), b = other.prerelease.split("\\.");
            for (int i = 0; i < Math.min(a.length, b.length); i++) {
                boolean aNumeric = a[i].matches("0|[1-9][0-9]*"), bNumeric = b[i].matches("0|[1-9][0-9]*");
                int result = aNumeric && bNumeric ? new BigInteger(a[i]).compareTo(new BigInteger(b[i]))
                        : aNumeric != bNumeric ? (aNumeric ? -1 : 1) : a[i].compareTo(b[i]);
                if (result != 0) return result;
            }
            return Integer.compare(a.length, b.length);
        }
    }
}
