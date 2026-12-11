package com.tacz.guns.compat.iris;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Pure source transformation for Iris 1.12's WorldShader path. */
public final class IrisWorldScopeSource {
    public static final String MASK = "tacz_ScopeMask112";
    public static final String RETICLE = "tacz_ScopeReticle112";
    private static final String DECLARATIONS = "\nuniform sampler2D " + MASK + ";\n"
            + "uniform sampler2D " + RETICLE + ";\n";

    // A 1x1 Iris-owned white texture means OFF. An actual mask is larger than
    // 1x1; the second sampler is the same mask only for inverse/reticle draws.
    // This avoids allocating/clearing black and white targets inside a render pass.
    private static final String BRANCH = """

                {
                    ivec2 tacz_dims = textureSize(tacz_ScopeMask112, 0);
                    if (any(greaterThan(tacz_dims, ivec2(1)))) {
                        vec2 tacz_size = vec2(tacz_dims);
                        vec2 tacz_uv = gl_FragCoord.xy / tacz_size;
                        vec2 tacz_sample = texture(tacz_ScopeMask112, tacz_uv).rg;
                        bool tacz_inside = tacz_sample.r > 0.5;
                        if (tacz_inside && tacz_sample.g < 0.999) {
                            float tacz_hits = 0.0;
                            float tacz_total = 0.0;
                            for (int tacz_r = 1; tacz_r <= 3; tacz_r++) {
                                float tacz_radius = 0.055 * float(tacz_r) / 3.0;
                                for (int tacz_i = 0; tacz_i < 8; tacz_i++) {
                                    float tacz_angle = 6.2831853 * float(tacz_i) / 8.0;
                                    vec2 tacz_offset = vec2(cos(tacz_angle), sin(tacz_angle)) * tacz_radius;
                                    tacz_offset.x *= tacz_size.y / max(tacz_size.x, 1.0);
                                    tacz_total += 1.0;
                                    tacz_hits += texture(tacz_ScopeMask112, tacz_uv + tacz_offset).r > 0.5 ? 1.0 : 0.0;
                                }
                            }
                            float tacz_depth = tacz_total > 0.0 ? tacz_hits / tacz_total : 1.0;
                            if (tacz_depth < 1.0 - tacz_sample.g) tacz_inside = false;
                        }
                        bool tacz_inverse = any(greaterThan(textureSize(tacz_ScopeReticle112, 0), ivec2(1)));
                        if (tacz_inside != tacz_inverse) discard;
                    }
                }
            """;

    private IrisWorldScopeSource() {}

    public static boolean eligible(String programName, boolean all, boolean enabled) {
        if (programName == null || !enabled) return false;
        String name = programName.toLowerCase(Locale.ROOT);
        return all || name.equals("hand") || name.startsWith("hand_") || name.equals("entities_eyes_trans");
    }

    /** A changed map is a copy; an unsupported/ambiguous source is returned untouched. */
    public static <K> Map<K, String> patch(Map<K, String> sources, String programName, boolean all, boolean enabled) {
        if (sources == null || !eligible(programName, all, enabled)) return sources;
        K fragment = null;
        for (K key : sources.keySet()) {
            if (key instanceof Enum<?> stage && stage.name().equals("FRAGMENT")) {
                fragment = key;
                break;
            }
        }
        if (fragment == null) return sources;
        String source = sources.get(fragment);
        if (source == null || source.contains(MASK) || source.contains(RETICLE)) return sources;
        Site site = findMain(source);
        if (site == null) return sources;
        String patched = source.substring(0, site.start) + DECLARATIONS
                + source.substring(site.start, site.brace + 1) + BRANCH + source.substring(site.brace + 1);
        Map<K, String> result = new LinkedHashMap<>(sources);
        result.put(fragment, patched);
        return result;
    }

    private record Site(int start, int brace) {}
    private record Token(String text, int start, int conditional, int depth) {}

    /** Find exactly one unconditional top-level definition, ignoring comments/directives. */
    private static Site findMain(String source) {
        List<Token> tokens = new ArrayList<>();
        int n = source.length(), i = 0, lineStart = 0, conditional = 0, depth = 0;
        while (i < n) {
            char c = source.charAt(i);
            if (c == '\n') { lineStart = ++i; continue; }
            if (Character.isWhitespace(c)) { i++; continue; }
            if (c == '#' && source.substring(lineStart, i).isBlank()) {
                int end = i;
                do {
                    int newline = source.indexOf('\n', end);
                    if (newline < 0) { end = n; break; }
                    end = newline + 1;
                    int before = newline - 1;
                    if (before >= i && source.charAt(before) == '\r') before--;
                    if (before < i || source.charAt(before) != '\\') break;
                } while (end < n);
                String directive = source.substring(i + 1, end).stripLeading();
                String word = directive.split("[^A-Za-z_]", 2)[0];
                if (word.equals("if") || word.equals("ifdef") || word.equals("ifndef")) conditional++;
                else if (word.equals("endif") && --conditional < 0) return null;
                int lastNewline = source.lastIndexOf('\n', end - 1);
                if (lastNewline >= i) lineStart = lastNewline + 1;
                i = end;
                continue;
            }
            if (c == '/' && i + 1 < n && source.charAt(i + 1) == '/') {
                int end = source.indexOf('\n', i + 2);
                i = end < 0 ? n : end;
                continue;
            }
            if (c == '/' && i + 1 < n && source.charAt(i + 1) == '*') {
                int end = source.indexOf("*/", i + 2);
                if (end < 0) return null;
                int lastNewline = source.lastIndexOf('\n', end + 1);
                if (lastNewline >= i) lineStart = lastNewline + 1;
                i = end + 2;
                continue;
            }
            if (c == '"' || c == '\'') {
                char quote = c;
                int start = i++;
                boolean closed = false;
                while (i < n) {
                    char next = source.charAt(i++);
                    if (next == '\\' && i < n) i++;
                    else if (next == quote) { closed = true; break; }
                    else if (next == '\n') lineStart = i;
                }
                if (!closed) return null;
                tokens.add(new Token("<literal>", start, conditional, depth));
                continue;
            }
            int start = i++;
            if (Character.isLetter(c) || c == '_') {
                while (i < n && (Character.isLetterOrDigit(source.charAt(i)) || source.charAt(i) == '_')) i++;
            }
            String text = source.substring(start, i);
            tokens.add(new Token(text, start, conditional, depth));
            if (c == '{') depth++;
            else if (c == '}' && --depth < 0) return null;
        }
        if (conditional != 0 || depth != 0) return null;
        Site found = null;
        for (int t = 0; t + 4 < tokens.size(); t++) {
            Token first = tokens.get(t);
            if (first.depth != 0 || !first.text.equals("void") || !tokens.get(t + 1).text.equals("main")
                    || !tokens.get(t + 2).text.equals("(")) continue;
            int close = t + 3;
            if (tokens.get(close).text.equals("void")) close++;
            if (close + 1 >= tokens.size() || !tokens.get(close).text.equals(")")
                    || !tokens.get(close + 1).text.equals("{")) continue;
            if (first.conditional != 0 || tokens.get(close + 1).conditional != 0 || found != null) return null;
            found = new Site(first.start, tokens.get(close + 1).start);
        }
        return found;
    }
}
