package com.tacz.guns.resource.serialize;

import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import com.tacz.guns.resource.pojo.data.gun.BuiltInAttachment;
import net.minecraft.resources.Identifier;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

/** Parse the legacy display ID and the 1.2 OEM option forms without conflating their roles. */
public final class BuiltInAttachmentSerializer implements JsonDeserializer<BuiltInAttachment>, JsonSerializer<BuiltInAttachment> {
    @Override
    public BuiltInAttachment deserialize(JsonElement json, Type type, JsonDeserializationContext context) throws JsonParseException {
        List<Identifier> attachments = new ArrayList<>();
        Identifier initial = null;
        Identifier display = null;
        boolean showIcon = true;
        if (json.isJsonPrimitive() && json.getAsJsonPrimitive().isString()) {
            display = readId(json, context);
            attachments.add(display);
            showIcon = false;
        } else if (json.isJsonArray()) {
            readList(json.getAsJsonArray(), context, attachments);
        } else if (json.isJsonObject()) {
            JsonObject object = json.getAsJsonObject();
            JsonElement options = object.get("attachments");
            if (options != null) {
                if (options.isJsonArray()) readList(options.getAsJsonArray(), context, attachments);
                else if (options.isJsonPrimitive() && options.getAsJsonPrimitive().isString()) attachments.add(readId(options, context));
                else throw new JsonParseException("builtin attachments must be a string or string array");
            }
            JsonElement defaultId = object.has("default_attached") ? object.get("default_attached") : object.get("default");
            if (defaultId != null) {
                initial = readId(defaultId, context);
                if (!attachments.contains(initial)) attachments.add(initial);
            }
            JsonElement displayId = object.get("display_attachment");
            if (displayId != null) display = readId(displayId, context);
            JsonElement icon = object.get("show_icon");
            if (icon != null) showIcon = icon.getAsBoolean();
        } else {
            throw new JsonParseException("builtin attachment must be a string, array, or object");
        }
        return new BuiltInAttachment(attachments, initial, display, showIcon);
    }

    @Override
    public JsonElement serialize(BuiltInAttachment option, Type type, JsonSerializationContext context) {
        List<Identifier> attachments = option.getAttachments();
        Identifier display = option.getDisplayAttachment();
        Identifier initial = option.getDefaultAttachment();
        // Preserve the old wire/data representation when it exactly describes a legacy display.
        if (initial == null && display != null && !option.isShowIcon()
                && attachments.size() == 1 && attachments.get(0).equals(display)) {
            return context.serialize(display, Identifier.class);
        }
        JsonArray ids = new JsonArray();
        attachments.forEach(id -> ids.add(context.serialize(id, Identifier.class)));
        if (initial == null && display == null && option.isShowIcon()) return ids;
        JsonObject object = new JsonObject();
        object.add("attachments", ids);
        if (initial != null) object.add("default_attached", context.serialize(initial, Identifier.class));
        if (display != null) object.add("display_attachment", context.serialize(display, Identifier.class));
        if (!option.isShowIcon()) object.addProperty("show_icon", false);
        return object;
    }

    private static Identifier readId(JsonElement json, JsonDeserializationContext context) {
        if (!json.isJsonPrimitive() || !json.getAsJsonPrimitive().isString()) {
            throw new JsonParseException("Expected an OEM attachment ID");
        }
        Identifier result = context.deserialize(json, Identifier.class);
        if (result == null) throw new JsonParseException("Invalid OEM attachment ID: " + json);
        return result;
    }

    private static void readList(JsonArray array, JsonDeserializationContext context, List<Identifier> output) {
        array.forEach(element -> output.add(readId(element, context)));
    }
}
