package com.tacz.guns.resource.manager;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.tacz.guns.api.modifier.JsonProperty;
import com.tacz.guns.resource.CommonAssetsManager;
import com.tacz.guns.resource.modifier.AttachmentPropertyManager;
import com.tacz.guns.resource.network.DataType;
import com.tacz.guns.resource.pojo.data.attachment.AttachmentData;


public class AttachmentDataManager extends CommonDataManager<AttachmentData> {

    public AttachmentDataManager() {
        super(DataType.ATTACHMENT_DATA, AttachmentData.class, CommonAssetsManager.GSON, "data/attachments", "AttachmentDataLoader");
    }

    @Override
    protected AttachmentData parseJson(JsonElement element) {
        return parseData(element, getGson());
    }

    public static AttachmentData parseData(JsonElement element, Gson gson) {
        AttachmentData data = gson.fromJson(element, AttachmentData.class);
        initModifiers(data, element, gson);
        return data;
    }

    public static void initModifiers(AttachmentData data, JsonElement element, Gson gson) {
        if (data == null || !element.isJsonObject()) {
            return;
        }
        JsonObject fields = element.getAsJsonObject();
        String json = gson.toJson(element);
        // hasJsonField covers the primary id and the legacy optional field — equivalent to the
        // sister line's fields.has(key) || getOptionalFieldList().anyMatch(fields::has).
        AttachmentPropertyManager.getModifiers().forEach((key, modifier) -> {
            if (modifier.hasJsonField(fields)) {
                JsonProperty<?> property = modifier.readJson(json);
                property.initComponents();
                data.addModifier(key, property);
            }
        });
    }
}