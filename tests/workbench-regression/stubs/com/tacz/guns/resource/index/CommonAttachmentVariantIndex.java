package com.tacz.guns.resource.index;

import com.tacz.guns.resource.ICommonResourceProvider;
import com.tacz.guns.resource.pojo.AttachmentVariantIndexPOJO;

public class CommonAttachmentVariantIndex {
    public static CommonAttachmentVariantIndex getInstance(AttachmentVariantIndexPOJO pojo, ICommonResourceProvider resources) {
        return new CommonAttachmentVariantIndex();
    }

    public AttachmentVariantIndexPOJO getPojo() {
        return null;
    }
}