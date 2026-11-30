package net.minecraft.core; import java.util.ArrayList;
public class NonNullList<T> extends ArrayList<T> { public static <T> NonNullList<T> create(){return new NonNullList<>();} }
