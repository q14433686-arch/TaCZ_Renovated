package com.tacz.guns.resource;

/** In-memory provider double; the production manager is compiled against the real game. */
public final class CommonAssetsManager {
    private static ICommonResourceProvider provider = new EmptyProvider();

    private CommonAssetsManager() {
    }

    public static void setProvider(ICommonResourceProvider value) {
        provider = value == null ? new EmptyProvider() : value;
    }

    public static ICommonResourceProvider get() {
        return provider;
    }

    private static final class EmptyProvider implements ICommonResourceProvider {
        @Override public com.tacz.guns.resource.pojo.data.gun.GunData getGunData(net.minecraft.resources.Identifier id) { return null; }
        @Override public com.tacz.guns.resource.pojo.data.attachment.AttachmentData getAttachmentData(net.minecraft.resources.Identifier id) { return null; }
        @Override public com.tacz.guns.resource.pojo.data.block.BlockData getBlockData(net.minecraft.resources.Identifier id) { return null; }
        @Override public com.tacz.guns.resource.filter.RecipeFilter getRecipeFilter(net.minecraft.resources.Identifier id) { return null; }
        @Override public com.tacz.guns.resource.index.CommonGunIndex getGunIndex(net.minecraft.resources.Identifier id) { return null; }
        @Override public com.tacz.guns.resource.index.CommonAmmoIndex getAmmoIndex(net.minecraft.resources.Identifier id) { return null; }
        @Override public com.tacz.guns.resource.index.CommonAttachmentIndex getAttachmentIndex(net.minecraft.resources.Identifier id) { return null; }
        @Override public com.tacz.guns.resource.index.CommonBlockIndex getBlockIndex(net.minecraft.resources.Identifier id) { return null; }
        @Override public org.luaj.vm2.LuaTable getScript(net.minecraft.resources.Identifier id) { return null; }
        @Override public java.util.Set<java.util.Map.Entry<net.minecraft.resources.Identifier, com.tacz.guns.resource.index.CommonGunIndex>> getAllGuns() { return java.util.Set.of(); }
        @Override public java.util.Set<java.util.Map.Entry<net.minecraft.resources.Identifier, com.tacz.guns.resource.index.CommonAmmoIndex>> getAllAmmos() { return java.util.Set.of(); }
        @Override public java.util.Set<java.util.Map.Entry<net.minecraft.resources.Identifier, com.tacz.guns.resource.index.CommonAttachmentIndex>> getAllAttachments() { return java.util.Set.of(); }
        @Override public java.util.Set<java.util.Map.Entry<net.minecraft.resources.Identifier, com.tacz.guns.resource.index.CommonBlockIndex>> getAllBlocks() { return java.util.Set.of(); }
        @Override public java.util.Set<String> getAttachmentTags(net.minecraft.resources.Identifier id) { return java.util.Set.of(); }
        @Override public java.util.Set<String> getAllowAttachmentTags(net.minecraft.resources.Identifier id) { return java.util.Set.of(); }
        @Override public com.tacz.guns.resource.pojo.data.recipe.TableRecipe getTableRecipe(net.minecraft.resources.Identifier id) { return null; }
        @Override public java.util.Set<java.util.Map.Entry<net.minecraft.resources.Identifier, com.tacz.guns.resource.pojo.data.recipe.TableRecipe>> getAllTableRecipes() { return java.util.Set.of(); }
    }
}
