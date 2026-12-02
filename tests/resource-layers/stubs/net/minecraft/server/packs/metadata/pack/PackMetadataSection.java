package net.minecraft.server.packs.metadata.pack;
import net.minecraft.network.chat.Component;
import net.minecraft.util.InclusiveRange;
public record PackMetadataSection(Component description, InclusiveRange<PackFormat> format) {}
