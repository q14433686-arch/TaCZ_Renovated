package com.tacz.guns.resource.pojo.data.attachment;

/**
 * Variant gameplay data.
 *
 * <p>The fixed 1.2 donor ships this as an empty class: all observable variant behaviour
 * (zoom, view groups, scope lens) currently lives in the display file. It is kept as a
 * distinct, addressable resource so the index can validate that the referenced data file
 * exists, and so later fields do not silently change the display schema.</p>
 */
public class VariantData {
}
