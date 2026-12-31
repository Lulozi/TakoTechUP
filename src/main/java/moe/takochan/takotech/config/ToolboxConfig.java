package moe.takochan.takotech.config;

import com.gtnewhorizon.gtnhlib.config.Config;

import moe.takochan.takotech.common.Reference;

@Config(modid = Reference.MODID, configSubDirectory = "TakoTechUP", filename = "config", category = "toolbox")
public class ToolboxConfig {

    @Config.LangKey("config.takotech.toolbox.renderToolTip.name")
    @Config.Comment("鼠标悬停在轮盘扇区上时，额外显示该工具的完整物品提示。")
    @Config.DefaultBoolean(true)
    public static boolean renderToolTip;

    @Config.LangKey("config.takotech.toolbox.unifiedMenuKey.name")
    @Config.Comment("打开时只提供一个工具选择菜单按键，同一个键既可短按也可长按；关闭后分别设置短按与长按按键。")
    @Config.DefaultBoolean(true)
    public static boolean unifiedMenuKey;

    @Config.LangKey("config.takotech.toolbox.unifiedMenuStyle.name")
    @Config.Comment("打开时短按与长按共用同一个菜单主题；关闭后分别设置短按与长按的菜单主题。")
    @Config.DefaultBoolean(true)
    public static boolean unifiedMenuStyle;

    @Config.LangKey("config.takotech.toolbox.menuStyle.name")
    @Config.Comment("短按与长按共用的菜单主题，仅在开启统一菜单主题时生效。")
    @Config.DefaultEnum("TokoUP")
    public static ToolboxMenuStyle menuStyle;

    @Config.LangKey("config.takotech.toolbox.shortPressMenuStyle.name")
    @Config.Comment("短按打开菜单时使用的主题，仅在关闭统一菜单主题时单独生效。")
    @Config.DefaultEnum("TokoUP")
    public static ToolboxMenuStyle shortPressMenuStyle;

    @Config.LangKey("config.takotech.toolbox.longPressMenuStyle.name")
    @Config.Comment("长按打开菜单时使用的主题，仅在关闭统一菜单主题时单独生效。")
    @Config.DefaultEnum("TokoUP")
    public static ToolboxMenuStyle longPressMenuStyle;
}
