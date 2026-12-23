package com.tacz.guns.resource.convert;

import java.nio.file.Path;

/**
 * Universal gun-pack converter (1.20.1 gun packs -&gt; 1.21.11 format).
 *
 * <p>This revision lands the converter's anchor - the target/overlay identifiers and the {@link Result}
 * record - together with the convert-cluster support files ({@link LegacyItemStackUpgrader},
 * {@link ConversionValidation}, {@link PackConversionPlan}, {@link PackConversionRules}). The conversion
 * pipeline (convert / convertFile / convertRecipe / convertLoot and the loader-specific condition and
 * ingredient generation) lands in a subsequent round: those methods emit loader-specific condition and
 * ingredient types and must be re-expressed for NeoForge via the conditions/crafting CODECs (see
 * docs/records/PORT_120_TO_12111_20261223.md sections 3m/3n).</p>
 *
 * <p>Ported from the sister line's {@code UniversalPackConverter} ({@code 05232859}).</p>
 */
public final class UniversalPackConverter {
    public static final String TARGET = "1.21.11";
    public static final String OVERLAY = "compat_1_21_11";

    public record Result(PackConversionPlan report, Path reportPath, Path packPath) {
    }
}