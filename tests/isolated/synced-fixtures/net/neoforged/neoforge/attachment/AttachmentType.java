package net.neoforged.neoforge.attachment;
import java.util.function.Supplier;
public record AttachmentType<T>(Supplier<T> factory) { }
