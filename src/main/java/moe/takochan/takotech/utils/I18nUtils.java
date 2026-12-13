package moe.takochan.takotech.utils;

import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.GameSettings;

public class I18nUtils {

    // 基础域名常量
    private static final String DOMAIN_TILE = "tile.takotech.%s.name";
    private static final String DOMAIN_GUI = "gui.takotech.%s";
    private static final String DOMAIN_TOOLTIP = "tooltip.takotech.%s";
    private static final String DOMAIN_KEY = "key.takotech.%s";
    private static final String DOMAIN_CHAT = "chat.takotech.%s";

    // Tile 实体名称
    public static String tile(String key) {
        return format(DOMAIN_TILE, key);
    }

    // GUI 文字
    public static String gui(String key) {
        return format(DOMAIN_GUI, key);
    }

    // 物品提示信息
    public static String tooltip(String key) {
        return format(DOMAIN_TOOLTIP, key);
    }

    // 按键绑定名称
    public static String key(String key) {
        return format(DOMAIN_KEY, key);
    }

    // 聊天提示
    public static String chat(String key) {
        return format(DOMAIN_CHAT, key);
    }

    // 鼠标键独立本地化
    public static String keyDisplayName(int keyCode) {
        if (keyCode >= 0) return GameSettings.getKeyDisplayString(keyCode);

        switch (keyCode) {
            case -100:
                return key("mouse.left");
            case -99:
                return key("mouse.right");
            case -98:
                return key("mouse.middle");
            default:
                return I18n.format("key.takotech.mouse.button", keyCode + 101);
        }
    }

    // 带参数的格式化方法
    public static String tooltip(String key, Object... args) {
        return I18n.format(String.format(DOMAIN_TOOLTIP, key), args);
    }

    // 提示文字中的按键样式
    public static String keyDisplayNameBracketed(int keyCode) {
        return "§6[" + keyDisplayName(keyCode) + "]§r";
    }

    // 通用格式化方法
    private static String format(String domain, String key) {
        return I18n.format(domain.replaceFirst("%s", key));
    }
}
