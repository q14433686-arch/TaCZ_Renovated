/*
 * Portions adapted from Fabric Loader's version/predicate implementation.
 * Copyright 2016 FabricMC
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy at http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See META-INF/licenses/fabric-loader-APACHE-2.0.txt for the full License.
 * Adapted for NeoForge: loader-independent types, Minecraft/ModList lookup,
 * gun-pack Maven-interval parsing, and local dependency validation.
 */
package com.tacz.guns.resource;

import net.minecraft.SharedConstants;
import net.neoforged.fml.ModList;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.StringTokenizer;
import java.util.regex.Pattern;

/**
 * 枪包版本谓词（1.2.0 姊妹线 {@code GunPackVersions} 的 NeoForge 移植）。
 * <p>
 * 姊妹线直接用 Fabric Loader 的 {@code Version} / {@code VersionPredicate}。本线没有 Fabric，
 * 这里按 fabric-loader 的语义（{@code SemanticVersionImpl} / {@code VersionPredicateParser} /
 * {@code VersionComparisonOperator}）自带一份实现，行为与姊妹线逐条对齐：
 * <ul>
 *   <li>裸版本 / {@code =} / {@code >=} {@code <=} {@code >} {@code <} / {@code ~} {@code ^} / {@code 1.x} 通配；</li>
 *   <li>空格分隔表示 AND；非语义化版本只支持「相等」；</li>
 *   <li>Maven 区间（{@code [26.3]}、{@code [1.21.1],[26.3]}、{@code [26.3,)}）转成上述谓词后取 OR。</li>
 * </ul>
 * 比较时忽略 {@code +build} 元数据，因此 {@code 1.2.0+neoforge.26.3.R1} 满足 {@code >=1.2.0}。
 */
public final class GunPackVersions {
    private static final Pattern UNION = Pattern.compile("(?<=[\\])]),\\s*(?=[\\[(])");
    private static final Pattern INTERVAL = Pattern.compile("([\\[(])\\s*([^,\\[\\]()\\s]*)\\s*(?:,\\s*([^,\\[\\]()\\s]*)\\s*)?([\\])])");

    private GunPackVersions() {
    }

    public static boolean matches(String spec, Version version) throws VersionParsingException {
        if (spec == null || spec.isBlank()) throw new IllegalArgumentException("Missing version range");
        String range = spec.trim();
        if (!range.startsWith("[") && !range.startsWith("(")) {
            return parsePredicate(range).test(version); // keep bare/exact, *, >=, ~, ^ and conjunctions
        }
        boolean matches = false;
        for (String part : UNION.split(range, -1)) {
            var m = INTERVAL.matcher(part.trim());
            if (!m.matches()) throw new IllegalArgumentException("Malformed version range: " + spec);
            String lower = m.group(2), upper = m.group(3);
            var terms = new ArrayList<String>(2);
            if (upper == null) {
                if (!m.group(1).equals("[") || !m.group(4).equals("]") || lower.isEmpty()) {
                    throw new IllegalArgumentException("Malformed exact version: " + part);
                }
                terms.add("=" + lower);
            } else {
                if (!lower.isEmpty()) terms.add((m.group(1).equals("[") ? ">=" : ">") + lower);
                if (!upper.isEmpty()) terms.add((m.group(4).equals("]") ? "<=" : "<") + upper);
            }
            // Validate every alternative, even after a match. Joining alternatives with spaces would mean AND.
            matches |= parsePredicate(terms.isEmpty() ? "*" : String.join(" ", terms)).test(version);
        }
        return matches;
    }

    /**
     * @param advisoryMinecraft {@code gunpack.meta.json} 把 minecraft 视作「仅供参考」（不匹配时只告警并尝试 overlay）；
     *                          旧式 {@code pack.json} 检查器会把它视作强制依赖；该检查器目前无调用方。
     */
    static boolean dependenciesMatch(Map<String, String> dependencies, boolean advisoryMinecraft) throws VersionParsingException {
        if (dependencies == null) return true;
        for (var entry : dependencies.entrySet()) {
            String id = entry.getKey();
            if (advisoryMinecraft && id.equals("minecraft")) continue;
            // This is a bundled port, not a second mod container with TaCZ's version.
            Version version = id.equals("lrtactical") ? Version.parse("0.3.0") : installedVersion(id);
            if (version == null || !matches(entry.getValue(), version)) return false;
        }
        return true;
    }

    private static Version installedVersion(String id) {
        try {
            // 用 SharedConstants 而不是 ModList 里 "minecraft" 容器的版本号：枪包声明的是纯 MC 版本（如 26.3）。
            if (id.equals("minecraft")) return parseOrNull(SharedConstants.getCurrentVersion().name());
            return ModList.get().getModContainerById(id)
                    .map(mod -> parseOrNull(mod.getModInfo().getVersion().toString()))
                    .orElse(null);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static Version parseOrNull(String raw) {
        try {
            return Version.parse(raw);
        } catch (VersionParsingException e) {
            return null;
        }
    }

    // ------------------------------------------------------------------ version

    public static final class VersionParsingException extends Exception {
        public VersionParsingException(String message) {
            super(message);
        }

        public VersionParsingException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    /** fabric-loader {@code net.fabricmc.loader.api.Version} 的等价物。 */
    public interface Version extends Comparable<Version> {
        String getFriendlyString();

        static Version parse(String s) throws VersionParsingException {
            return parse(s, false);
        }

        static Version parse(String s, boolean storeX) throws VersionParsingException {
            if (s == null || s.isEmpty()) {
                throw new VersionParsingException("Version must be a non-empty string!");
            }
            try {
                return new SemanticVersion(s, storeX);
            } catch (VersionParsingException e) {
                return new StringVersion(s);
            }
        }
    }

    private static final class StringVersion implements Version {
        private final String version;

        StringVersion(String version) {
            this.version = version;
        }

        @Override
        public String getFriendlyString() {
            return version;
        }

        @Override
        public boolean equals(Object obj) {
            return obj instanceof StringVersion other && version.equals(other.version);
        }

        @Override
        public int hashCode() {
            return version.hashCode();
        }

        @Override
        public int compareTo(Version o) {
            return getFriendlyString().compareTo(o.getFriendlyString());
        }

        @Override
        public String toString() {
            return version;
        }
    }

    /** fabric-loader {@code SemanticVersionImpl} 的等价物（components / prerelease / build / 通配）。 */
    static final class SemanticVersion implements Version {
        static final int COMPONENT_WILDCARD = Integer.MIN_VALUE;
        private static final Pattern DOT_SEPARATED_ID = Pattern.compile("|[-0-9A-Za-z]+(\\.[-0-9A-Za-z]+)*");
        private static final Pattern UNSIGNED_INTEGER = Pattern.compile("0|[1-9][0-9]*");

        private final int[] components;
        private final String prerelease;
        private final String build;
        private final String friendlyName;

        SemanticVersion(String version, boolean storeX) throws VersionParsingException {
            int buildDelimPos = version.indexOf('+');
            String build;
            if (buildDelimPos >= 0) {
                build = version.substring(buildDelimPos + 1);
                version = version.substring(0, buildDelimPos);
            } else {
                build = null;
            }
            int dashDelimPos = version.indexOf('-');
            String prerelease;
            if (dashDelimPos >= 0) {
                prerelease = version.substring(dashDelimPos + 1);
                version = version.substring(0, dashDelimPos);
            } else {
                prerelease = null;
            }
            if (prerelease != null && !DOT_SEPARATED_ID.matcher(prerelease).matches()) {
                throw new VersionParsingException("Invalid prerelease string '" + prerelease + "'!");
            }
            if (version.endsWith(".")) {
                throw new VersionParsingException("Negative version number component found!");
            } else if (version.startsWith(".")) {
                throw new VersionParsingException("Missing version component!");
            }
            String[] componentStrings = version.split("\\.");
            if (componentStrings.length < 1) {
                throw new VersionParsingException("Did not provide version numbers!");
            }
            int[] components = new int[componentStrings.length];
            int firstWildcardIdx = -1;
            for (int i = 0; i < componentStrings.length; i++) {
                String compStr = componentStrings[i];
                if (storeX) {
                    if (compStr.equals("x") || compStr.equals("X") || compStr.equals("*")) {
                        if (prerelease != null) {
                            throw new VersionParsingException("Pre-release versions are not allowed to use X-ranges!");
                        }
                        components[i] = COMPONENT_WILDCARD;
                        if (firstWildcardIdx < 0) firstWildcardIdx = i;
                        continue;
                    } else if (i > 0 && components[i - 1] == COMPONENT_WILDCARD) {
                        throw new VersionParsingException("Interjacent wildcard (1.x.2) are disallowed!");
                    }
                }
                if (compStr.trim().isEmpty()) {
                    throw new VersionParsingException("Missing version number component!");
                }
                try {
                    components[i] = Integer.parseInt(compStr);
                    if (components[i] < 0) {
                        throw new VersionParsingException("Negative version number component '" + compStr + "'!");
                    }
                } catch (NumberFormatException e) {
                    throw new VersionParsingException("Could not parse version number component '" + compStr + "'!", e);
                }
            }
            if (storeX && components.length == 1 && components[0] == COMPONENT_WILDCARD) {
                throw new VersionParsingException("Versions of form 'x' or 'X' not allowed!");
            }
            if (firstWildcardIdx > 0 && components.length > firstWildcardIdx + 1) {
                components = Arrays.copyOf(components, firstWildcardIdx + 1);
            }
            this.components = components;
            this.prerelease = prerelease;
            this.build = build;
            this.friendlyName = buildFriendlyName();
        }

        SemanticVersion(int[] components, String prerelease, String build) {
            if (components.length == 0 || components[0] == COMPONENT_WILDCARD) {
                throw new IllegalArgumentException("Invalid components: " + Arrays.toString(components));
            }
            this.components = components;
            this.prerelease = prerelease;
            this.build = build;
            this.friendlyName = buildFriendlyName();
        }

        private String buildFriendlyName() {
            StringBuilder fnBuilder = new StringBuilder();
            boolean first = true;
            for (int i : components) {
                if (first) {
                    first = false;
                } else {
                    fnBuilder.append('.');
                }
                fnBuilder.append(i == COMPONENT_WILDCARD ? "x" : Integer.toString(i));
            }
            if (prerelease != null) {
                fnBuilder.append('-').append(prerelease);
            }
            if (build != null) {
                fnBuilder.append('+').append(build);
            }
            return fnBuilder.toString();
        }

        int getVersionComponentCount() {
            return components.length;
        }

        int getVersionComponent(int pos) {
            if (pos < 0) {
                throw new RuntimeException("Tried to access negative version number component!");
            } else if (pos >= components.length) {
                return components[components.length - 1] == COMPONENT_WILDCARD ? COMPONENT_WILDCARD : 0;
            } else {
                return components[pos];
            }
        }

        Optional<String> getPrereleaseKey() {
            return Optional.ofNullable(prerelease);
        }

        Optional<String> getBuildKey() {
            return Optional.ofNullable(build);
        }

        @Override
        public String getFriendlyString() {
            return friendlyName;
        }

        boolean hasWildcard() {
            for (int i : components) {
                if (i < 0) {
                    return true;
                }
            }
            return false;
        }

        private boolean equalsComponentsExactly(SemanticVersion other) {
            for (int i = 0; i < Math.max(getVersionComponentCount(), other.getVersionComponentCount()); i++) {
                if (getVersionComponent(i) != other.getVersionComponent(i)) {
                    return false;
                }
            }
            return true;
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof SemanticVersion other)) {
                return false;
            }
            if (!equalsComponentsExactly(other)) {
                return false;
            }
            return Objects.equals(prerelease, other.prerelease) && Objects.equals(build, other.build);
        }

        @Override
        public int hashCode() {
            return Arrays.hashCode(components) * 73 + (prerelease != null ? prerelease.hashCode() * 11 : 0) + (build != null ? build.hashCode() : 0);
        }

        @Override
        public String toString() {
            return getFriendlyString();
        }

        @Override
        public int compareTo(Version other) {
            if (!(other instanceof SemanticVersion o)) {
                return getFriendlyString().compareTo(other.getFriendlyString());
            }
            for (int i = 0; i < Math.max(getVersionComponentCount(), o.getVersionComponentCount()); i++) {
                int first = getVersionComponent(i);
                int second = o.getVersionComponent(i);
                if (first == COMPONENT_WILDCARD || second == COMPONENT_WILDCARD) {
                    continue;
                }
                int compare = Integer.compare(first, second);
                if (compare != 0) return compare;
            }
            Optional<String> prereleaseA = getPrereleaseKey();
            Optional<String> prereleaseB = o.getPrereleaseKey();
            if (prereleaseA.isPresent() || prereleaseB.isPresent()) {
                if (prereleaseA.isPresent() && prereleaseB.isPresent()) {
                    StringTokenizer prereleaseATokenizer = new StringTokenizer(prereleaseA.get(), ".");
                    StringTokenizer prereleaseBTokenizer = new StringTokenizer(prereleaseB.get(), ".");
                    while (prereleaseATokenizer.hasMoreElements()) {
                        if (prereleaseBTokenizer.hasMoreElements()) {
                            String partA = prereleaseATokenizer.nextToken();
                            String partB = prereleaseBTokenizer.nextToken();
                            if (UNSIGNED_INTEGER.matcher(partA).matches()) {
                                if (UNSIGNED_INTEGER.matcher(partB).matches()) {
                                    int compare = Integer.compare(partA.length(), partB.length());
                                    if (compare != 0) return compare;
                                } else {
                                    return -1;
                                }
                            } else {
                                if (UNSIGNED_INTEGER.matcher(partB).matches()) {
                                    return 1;
                                }
                            }
                            int compare = partA.compareTo(partB);
                            if (compare != 0) return compare;
                        } else {
                            return 1;
                        }
                    }
                    return prereleaseBTokenizer.hasMoreElements() ? -1 : 0;
                } else if (prereleaseA.isPresent()) {
                    return o.hasWildcard() ? 0 : -1;
                } else { // prereleaseB.isPresent()
                    return hasWildcard() ? 0 : 1;
                }
            } else {
                return 0;
            }
        }
    }

    // ------------------------------------------------------------------ predicates

    /** fabric-loader {@code VersionComparisonOperator} 的等价物（枚举顺序即「最长前缀优先」）。 */
    private enum Operator {
        GREATER_EQUAL(">=", true, false) {
            @Override
            boolean test(SemanticVersion a, SemanticVersion b) {
                return a.compareTo(b) >= 0;
            }
        },
        LESS_EQUAL("<=", false, true) {
            @Override
            boolean test(SemanticVersion a, SemanticVersion b) {
                return a.compareTo(b) <= 0;
            }
        },
        GREATER(">", false, false) {
            @Override
            boolean test(SemanticVersion a, SemanticVersion b) {
                return a.compareTo(b) > 0;
            }
        },
        LESS("<", false, false) {
            @Override
            boolean test(SemanticVersion a, SemanticVersion b) {
                return a.compareTo(b) < 0;
            }
        },
        EQUAL("=", true, true) {
            @Override
            boolean test(SemanticVersion a, SemanticVersion b) {
                return a.compareTo(b) == 0;
            }
        },
        SAME_TO_NEXT_MINOR("~", true, false) {
            @Override
            boolean test(SemanticVersion a, SemanticVersion b) {
                return a.compareTo(b) >= 0
                        && a.getVersionComponent(0) == b.getVersionComponent(0)
                        && a.getVersionComponent(1) == b.getVersionComponent(1);
            }
        },
        SAME_TO_NEXT_MAJOR("^", true, false) {
            @Override
            boolean test(SemanticVersion a, SemanticVersion b) {
                return a.compareTo(b) >= 0
                        && a.getVersionComponent(0) == b.getVersionComponent(0);
            }
        };

        private final String serialized;
        private final boolean minInclusive;
        private final boolean maxInclusive;

        Operator(String serialized, boolean minInclusive, boolean maxInclusive) {
            this.serialized = serialized;
            this.minInclusive = minInclusive;
            this.maxInclusive = maxInclusive;
        }

        abstract boolean test(SemanticVersion a, SemanticVersion b);

        boolean test(Version a, Version b) {
            if (a instanceof SemanticVersion sa && b instanceof SemanticVersion sb) {
                return test(sa, sb);
            } else if (minInclusive || maxInclusive) {
                return a.getFriendlyString().equals(b.getFriendlyString());
            } else {
                return false;
            }
        }
    }

    private interface Predicate {
        boolean test(Version version);
    }

    private static final Predicate ANY = version -> true;

    private record SingleTerm(Operator operator, Version reference) implements Predicate {
        @Override
        public boolean test(Version version) {
            Objects.requireNonNull(version, "null version");
            return operator.test(version, reference);
        }
    }

    /** fabric-loader {@code VersionPredicateParser.parse} 的等价物。 */
    private static Predicate parsePredicate(String predicate) throws VersionParsingException {
        if (predicate.isEmpty() || predicate.equals("*")) return ANY;
        List<Predicate> terms = new ArrayList<>();
        for (String s : predicate.split(" ")) {
            s = s.trim();
            if (s.isEmpty() || s.equals("*")) {
                continue;
            }
            Operator operator = Operator.EQUAL;
            for (Operator op : Operator.values()) {
                if (s.startsWith(op.serialized)) {
                    operator = op;
                    s = s.substring(op.serialized.length());
                    break;
                }
            }
            Version version = Version.parse(s, true);
            if (version instanceof SemanticVersion semVer) {
                if (semVer.hasWildcard()) { // .x version -> replace with conventional version by replacing the operator
                    if (operator != Operator.EQUAL) {
                        throw new VersionParsingException("Invalid predicate: " + predicate + ", version ranges with wildcards (.X) require using the equality operator or no operator at all!");
                    }
                    int[] newComponents = Arrays.copyOf(semVer.components, semVer.components.length - 1);
                    version = new SemanticVersion(newComponents, "", semVer.getBuildKey().orElse(null));
                    int compCount = semVer.components.length;
                    if (compCount <= 1) {
                        throw new IllegalStateException("invalid component count " + compCount + " for version " + semVer);
                    } else if (compCount <= 3) { // 2, 3 -> represent a.x as ^a-, a.b.x as ~a.b-
                        operator = compCount == 2 ? Operator.SAME_TO_NEXT_MAJOR : Operator.SAME_TO_NEXT_MINOR;
                    } else { // > 3 -> represent a.b.c.x as >=a.b.c- <a.b.(c+1)-
                        terms.add(new SingleTerm(Operator.GREATER_EQUAL, version));
                        newComponents = newComponents.clone();
                        newComponents[newComponents.length - 1]++;
                        version = new SemanticVersion(newComponents, "", null);
                        operator = Operator.LESS;
                    }
                }
            } else if (!operator.minInclusive && !operator.maxInclusive) { // non-semver without inclusive bound
                throw new VersionParsingException("Invalid predicate: " + predicate + ", version ranges need to be semantic version compatible to use operators that exclude the bound!");
            } else { // non-semver with inclusive bound
                operator = Operator.EQUAL;
            }
            terms.add(new SingleTerm(operator, version));
        }
        if (terms.isEmpty()) {
            return ANY;
        } else if (terms.size() == 1) {
            return terms.getFirst();
        } else {
            return version -> {
                for (Predicate term : terms) {
                    if (!term.test(version)) return false;
                }
                return true;
            };
        }
    }
}
