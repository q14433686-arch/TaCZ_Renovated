package net.minecraft.locale;
public class Language {
    private static final Language INSTANCE = new Language();
    public static Language getInstance() { return INSTANCE; }
    public String getOrDefault(String key) { return key; }
}
