package com.tacz.guns.resource.pojo.data.gun;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.tacz.guns.api.item.attachment.AttachmentType;
import com.tacz.guns.resource.CommonAssetsManager;
import net.minecraft.resources.Identifier;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/** Real GunData/Gson data forms and the legacy API, without a game client or server. */
public final class BuiltInAttachmentDataTest {
    private static final Gson GSON = CommonAssetsManager.GSON;
    private static final Identifier A = Identifier.parse("fixture:a");
    private static final Identifier B = Identifier.parse("fixture:b");
    private static final Identifier C = Identifier.parse("fixture:c");

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static GunData parse(String body) {
        return GSON.fromJson("{\"builtin_attachments\":" + body + "}", GunData.class);
    }

    private static void invalid(String body) {
        try {
            parse(body);
            throw new AssertionError("invalid OEM option accepted: " + body);
        } catch (JsonParseException expected) {
            // expected
        }
    }

    private static void legacyAndExtendedForms() {
        GunData empty = GSON.fromJson("{}", GunData.class);
        check(empty.getBuiltInAttachments().isEmpty() && empty.getBuiltInAttachmentOptions().isEmpty(), "legacy empty map");
        check(empty.getBuiltInAttachments() == empty.getBuiltInAttachments(), "legacy view remains stable");

        GunData legacy = parse("{\"scope\":\"fixture:a\"}");
        BuiltInAttachment option = legacy.getBuiltInAttachmentOptions().get(AttachmentType.SCOPE);
        check(option.getAttachments().equals(List.of(A)) && option.getDisplayAttachment().equals(A)
                && option.getDefaultAttachment() == null && !option.isShowIcon(), "legacy string is display-only initially");
        check(legacy.getBuiltInAttachments().equals(Map.of(AttachmentType.SCOPE, A)), "legacy display API");
        var serialized = JsonParser.parseString(GSON.toJson(legacy)).getAsJsonObject().getAsJsonObject("builtin_attachments");
        // Gson's default Map serializer writes the enum's Java name as the key.
        var serializedDisplay = serialized.get(AttachmentType.SCOPE.name());
        check(serializedDisplay != null && serializedDisplay.isJsonPrimitive() && serializedDisplay.getAsString().equals(A.toString()),
                "legacy serialization remains an old-compatible string");
        check(GSON.fromJson(GSON.toJson(legacy), GunData.class).getBuiltInAttachmentOptions().equals(legacy.getBuiltInAttachmentOptions()),
                "legacy round trip retains roles");

        GunData array = parse("{\"scope\":[\"fixture:a\",\"fixture:b\"]}");
        BuiltInAttachment choices = array.getBuiltInAttachmentOptions().get(AttachmentType.SCOPE);
        check(choices.getAttachments().equals(List.of(A, B)) && choices.getDefaultAttachment() == null
                && choices.getDisplayAttachment() == null && choices.isShowIcon(), "array is choices, not display/default");
        check(array.getBuiltInAttachments().isEmpty(), "legacy API does not invent a display for choices");

        GunData object = parse("{\"scope\":{\"attachments\":[\"fixture:a\"],\"default_attached\":\"fixture:b\","
                + "\"default\":\"fixture:c\",\"display_attachment\":\"fixture:c\",\"show_icon\":false}}");
        BuiltInAttachment rich = object.getBuiltInAttachmentOptions().get(AttachmentType.SCOPE);
        check(rich.getAttachments().equals(List.of(A, B)) && rich.getDefaultAttachment().equals(B)
                && rich.getDisplayAttachment().equals(C) && !rich.isShowIcon(), "default, display, icon and choices stay distinct");
        check(object.getBuiltInAttachments().get(AttachmentType.SCOPE).equals(C), "legacy display API projects only display");
        check(GSON.fromJson(GSON.toJson(object), GunData.class).getBuiltInAttachmentOptions().equals(object.getBuiltInAttachmentOptions()),
                "extended object round trip retains roles");

        GunData alias = parse("{\"stock\":{\"attachments\":\"fixture:a\",\"default\":\"fixture:a\"}}");
        BuiltInAttachment aliasOption = alias.getBuiltInAttachmentOptions().get(AttachmentType.STOCK);
        check(aliasOption.getAttachments().equals(List.of(A)) && aliasOption.getDefaultAttachment().equals(A)
                && aliasOption.getDisplayAttachment() == null && aliasOption.isShowIcon(), "string choices and default alias");
        check(alias.getBuiltInAttachments().isEmpty(), "a default install is not an empty-slot display");

        invalid("{\"scope\":42}");
        invalid("{\"scope\":[\"fixture:a\",42]}");
        invalid("{\"scope\":{\"attachments\":true}}");
        invalid("{\"scope\":{\"display_attachment\":\"fixture:invalid space\"}}");
        try {
            choices.getAttachments().add(C);
            throw new AssertionError("OEM choice lists must be immutable");
        } catch (UnsupportedOperationException expected) {
            // expected
        }
    }

    private static void legacyMapMutations() {
        GunData data = parse("{\"scope\":{\"attachments\":[\"fixture:a\"],\"default_attached\":\"fixture:a\","
                + "\"display_attachment\":\"fixture:b\"},\"stock\":\"fixture:c\"}");
        Map<AttachmentType, Identifier> legacy = data.getBuiltInAttachments();
        check(legacy.put(AttachmentType.SCOPE, C).equals(B), "put returns the previous display");
        BuiltInAttachment scope = data.getBuiltInAttachmentOptions().get(AttachmentType.SCOPE);
        check(scope.getAttachments().equals(List.of(A)) && scope.getDefaultAttachment().equals(A)
                && scope.getDisplayAttachment().equals(C), "put preserves rich install/default data");
        legacy.entrySet().stream().filter(e -> e.getKey() == AttachmentType.STOCK).findFirst().orElseThrow().setValue(B);
        check(legacy.get(AttachmentType.STOCK).equals(B)
                && data.getBuiltInAttachmentOptions().get(AttachmentType.STOCK).getAttachments().equals(List.of(B)),
                "entry setValue updates an old-style value");
        check(legacy.remove(AttachmentType.SCOPE).equals(C) && !legacy.containsKey(AttachmentType.SCOPE),
                "removing a rich display hides only that legacy entry");
        scope = data.getBuiltInAttachmentOptions().get(AttachmentType.SCOPE);
        check(scope.getAttachments().equals(List.of(A)) && scope.getDefaultAttachment().equals(A)
                && scope.getDisplayAttachment() == null, "removing display preserves options/default");
        legacy.put(AttachmentType.MUZZLE, A);
        legacy.clear();
        check(legacy.isEmpty() && data.getBuiltInAttachmentOptions().containsKey(AttachmentType.SCOPE)
                && !data.getBuiltInAttachmentOptions().containsKey(AttachmentType.MUZZLE),
                "clear removes visible legacy entries, not hidden OEM choices");
        check(GSON.fromJson(GSON.toJson(data), GunData.class).getBuiltInAttachmentOptions().equals(data.getBuiltInAttachmentOptions()),
                "mutated data still round trips");
    }

    private static void shippedLegacyPack() throws Exception {
        Path guns = Path.of("src/main/resources/assets/tacz/custom/tacz_default_gun/data/tacz/data/guns");
        int filesChecked = 0;
        int legacyDisplays = 0;
        try (var files = Files.list(guns)) {
            for (Path file : files.filter(path -> path.toString().endsWith("_data.json")).toList()) {
                var root = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
                var raw = root.get("builtin_attachments");
                var isolated = new com.google.gson.JsonObject();
                if (raw != null) isolated.add("builtin_attachments", raw);
                GunData data = GSON.fromJson(isolated, GunData.class);
                filesChecked++;
                if (raw == null) {
                    check(data.getBuiltInAttachments().isEmpty(), file + " lacks an old display");
                    continue;
                }
                for (var entry : raw.getAsJsonObject().entrySet()) {
                    if (!entry.getValue().isJsonPrimitive() || !entry.getValue().getAsJsonPrimitive().isString()) continue;
                    AttachmentType type = GSON.fromJson(GSON.toJson(entry.getKey()), AttachmentType.class);
                    Identifier id = Identifier.parse(entry.getValue().getAsString());
                    BuiltInAttachment parsed = data.getBuiltInAttachmentOptions().get(type);
                    check(parsed != null && parsed.getAttachments().equals(List.of(id))
                                    && id.equals(parsed.getDisplayAttachment()) && parsed.getDefaultAttachment() == null
                                    && !parsed.isShowIcon() && id.equals(data.getBuiltInAttachments().get(type)),
                            file + " legacy attachment remains a display, not an installed item");
                    legacyDisplays++;
                }
            }
        }
        check(filesChecked >= 50 && legacyDisplays >= 1, "shipped old data fixtures were actually read");
    }

    public static void main(String[] args) throws Exception {
        legacyAndExtendedForms();
        legacyMapMutations();
        shippedLegacyPack();
        System.out.println("Production GunData OEM forms, shipped legacy data and writable display view passed real Gson");
    }
}
