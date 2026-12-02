package com.tacz.guns.client.model.papi;

import com.google.common.collect.Maps;
import net.minecraft.locale.Language;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.function.Function;

public final class PapiManager {
    private static final Map<String, Function<ItemStack, String>> PAPI = Maps.newHashMap();

    // 注册，不知道放哪里，先放这
    static {
        addPapi(PlayerNamePapi.NAME, new PlayerNamePapi());
        addPapi(AmmoCountPapi.NAME, new AmmoCountPapi());
    }

    public static void addPapi(String textKey, Function<ItemStack, String> function) {
        textKey = "%" + textKey + "%";
        PAPI.put(textKey, function);
    }

    /**
     * 解析枪包 display json 的 {@code text_show} 文字。
     *
     * <h2>为什么是 {@code Language#getOrDefault} 而不是 {@code I18n#get}</h2>
     * 上游 1.20.1 原文是 {@code I18n.language.getOrDefault(textKey)} —— <b>纯查表</b>：
     * 查不到就原样返回键。26.2 的 {@code I18n.language} 字段没了，移植时误换成了
     * {@code I18n.get(textKey)}，它俩<b>不等价</b>（26.2 {@code I18n.class} 字节码实读）：
     * <pre>
     * String s = Language.getInstance().getOrDefault(key);
     * try { return String.format(Locale.ROOT, s, args); }
     * catch (IllegalFormatException e) { return "Format error: " + s; }
     * </pre>
     * 多出来的这一步 {@code String.format} 对枪包是致命的：枪包经常把显示串<b>直接内联</b>
     * 在 {@code text_key} 里（MK5HD 就是 {@code "%ammo_count%"}），那不是语言键。于是链条变成
     * ① 查表落空 → 原样返回 {@code "%ammo_count%"}；② {@code String.format} 把 {@code %a...}
     * 当格式说明符解析 → {@code IllegalFormatException}；③ 返回 {@code "Format error: %ammo_count%"}；
     * ④ 下面 PAPI 的占位符循环照常把其中的 {@code %ammo_count%} 换成弹药数 ——
     * 于是垃圾串在前、真数字缀在最后。
     *
     * <p>结论：这里要的语义是「查得到就用翻译，查不到就原样返回键」，
     * 正是 {@code Language#getOrDefault}，而不是任何带格式化的包装。</p>
     *
     * <p><b>类名提醒</b>（2026-08-31 踩坑实据）：26.2 里这个类是
     * {@code net.minecraft.locale.Language}，<b>不是</b>
     * {@code net.minecraft.client.resources.language.Language} ——
     * 后者在 26.2 根本不存在（本仓 ci-log(728ca3c) 的
     * {@code cannot find symbol: class Language}）。{@code client.resources.language}
     * 包下只有 {@code I18n} 和 {@code ClientLanguage}（{@code Language} 的子类，
     * 本仓 {@code LanguageMixin} 挂的就是它）。</p>
     */
    public static String getTextShow(String textKey, ItemStack stack) {
        return getTextShow(textKey, stack, null);
    }

    /**
     * 第一人称渲染器能拿到本地玩家，据此解析「谁能看见这份数据」；公开的两参重载做不到。
     *
     * <p>纯查表：查不到就原样返回键本身。绝不能换成 {@code I18n.get()} —— 那是【格式化】
     * 接口，会多走一步 {@code String.format}（因果链见上面 javadoc）。</p>
     */
    public static String getTextShow(String textKey, ItemStack stack, @Nullable LocalPlayer localOwner) {
        String text = Language.getInstance().getOrDefault(textKey);
        for (var entry : PAPI.entrySet()) {
            String placeholder = entry.getKey();
            Function<ItemStack, String> provider = entry.getValue();
            // Do not override an addon which registered its own ammo_count provider.
            String data = provider.getClass() == AmmoCountPapi.class
                    ? ((AmmoCountPapi) provider).applyForLocalView(stack, localOwner)
                    : provider.apply(stack);
            text = text.replace(placeholder, data);
        }
        return text;
    }
}
