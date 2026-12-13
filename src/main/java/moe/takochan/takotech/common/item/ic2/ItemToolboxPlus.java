package moe.takochan.takotech.common.item.ic2;

import static moe.takochan.takotech.client.settings.GameSettings.selectTool;

import java.util.List;
import java.util.Optional;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.common.items.ItemGTToolbox;
import moe.takochan.takotech.client.tabs.TakoTechTabs;
import moe.takochan.takotech.common.data.ToolData;
import moe.takochan.takotech.common.item.IBaseItem;
import moe.takochan.takotech.constants.NameConstants;
import moe.takochan.takotech.utils.CommonUtils;
import moe.takochan.takotech.utils.I18nUtils;
import moe.takochan.takotech.utils.ToolboxHelper;

public class ItemToolboxPlus extends ItemGTToolbox implements IBaseItem {

    public ItemToolboxPlus() {
        super("takotech." + NameConstants.ITEM_TOOLBOX_PLUS, "Tool Box Plus", "");
        setTextureName(CommonUtils.resource(NameConstants.ITEM_TOOLBOX_PLUS));
    }

    // ==================== 静态方法代理到 ToolboxHelper ====================

    /**
     * @deprecated 使用 {@link ToolboxHelper#getToolItems(ItemStack)}
     */
    @Deprecated
    public static List<ToolData> getToolItems(ItemStack itemStack) {
        return ToolboxHelper.getToolItems(itemStack);
    }

    /**
     * @deprecated 使用 {@link ToolboxHelper#setItemToSlot(ItemStack, int, ItemStack)}
     */
    @Deprecated
    public static void setItemToSlot(ItemStack itemStack, int slot, ItemStack toolStack) {
        ToolboxHelper.setItemToSlot(itemStack, slot, toolStack);
    }

    /**
     * @deprecated 使用 {@link ToolboxHelper#getStackInSlot(ItemStack, int)}
     */
    @Deprecated
    public static ItemStack getStackInSlot(ItemStack itemStack, int slot) {
        return ToolboxHelper.getStackInSlot(itemStack, slot);
    }

    /**
     * @deprecated 使用 {@link ToolboxHelper#getToolbox(ItemStack)}
     */
    @Deprecated
    public static Optional<ItemStack> getToolbox(ItemStack itemStack) {
        return ToolboxHelper.getToolbox(itemStack);
    }

    /**
     * @deprecated 使用 {@link ToolboxHelper#isItemToolbox(ItemStack)}
     */
    @Deprecated
    public static boolean isItemToolbox(ItemStack itemStack) {
        return ToolboxHelper.isItemToolbox(itemStack);
    }

    /**
     * @deprecated 使用 {@link ToolboxHelper#isToolboxPlus(ItemStack)}
     */
    @Deprecated
    public static boolean isToolboxPlus(ItemStack itemStack) {
        return ToolboxHelper.isToolboxPlus(itemStack);
    }

    /**
     * @deprecated 使用 {@link ToolboxHelper#isMetaGeneratedTool(ItemStack)}
     */
    @Deprecated
    public static boolean isMetaGeneratedTool(ItemStack itemStack) {
        return ToolboxHelper.isMetaGeneratedTool(itemStack);
    }

    @Override
    public void onUpdate(ItemStack toolbox, World world, Entity entity, int slot, boolean isInHand) {
        if (!world.isRemote && ToolboxHelper.hasLegacyLayout(toolbox)) {
            ToolboxHelper.migrateLegacyContents(toolbox, null);
        }
        super.onUpdate(toolbox, world, entity, slot, isInHand);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack toolbox, World world, EntityPlayer player) {
        if (!world.isRemote) {
            ToolboxHelper.migrateLegacyContents(toolbox, player);
        }
        return super.onItemRightClick(toolbox, world, player);
    }

    /**
     * 屏蔽 GT 的选取切换，只拦截本模组工具箱。
     *
     * @param toolbox 工具箱物品
     * @param player  玩家
     * @return 恒为 true，表示事件已处理
     */
    @Override
    public boolean onPickBlock(ItemStack toolbox, EntityPlayer player) {
        return true;
    }

    /**
     * 添加物品信息
     *
     * @param itemStack       物品堆栈
     * @param player          玩家
     * @param lines           信息列表
     * @param displayMoreInfo 是否显示更多信息
     */
    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(final ItemStack itemStack, final EntityPlayer player, final List<String> lines,
        final boolean displayMoreInfo) {
        super.addInformation(itemStack, player, lines, displayMoreInfo);
        // 去掉 GT 的签名行与副标题
        lines.removeIf(ItemToolboxPlus::isDecorativeTooltipLine);
        GameSettings gameSettings = Minecraft.getMinecraft().gameSettings;
        replaceToolboxTooltip(
            lines,
            "GT5U.item.toolbox.tooltip.open_toolbox",
            gameSettings.keyBindUseItem,
            gameSettings.keyBindUseItem,
            "toolbox_plus.open_toolbox");
        // 用原 pick-block 文本定位 GT 提示，替换成本模组的按键
        int selectToolTooltipIndex = replaceToolboxTooltip(
            lines,
            "GT5U.item.toolbox.tooltip.select_tool",
            selectTool,
            gameSettings.keyBindPickBlock,
            "toolbox_plus.select_tool");
        // 统一按键时长按键码与短按相同，不能读 holdTool 自己的键码
        int holdKeyCode = moe.takochan.takotech.client.settings.GameSettings.getHoldKeyCode();
        String holdToolTooltip = I18nUtils
            .tooltip(NameConstants.ITEM_TOOLBOX_PLUS_DESC, I18nUtils.keyDisplayNameBracketed(holdKeyCode));
        if (selectToolTooltipIndex >= 0) {
            lines.add(selectToolTooltipIndex + 1, holdToolTooltip);
        } else {
            lines.add(holdToolTooltip);
        }
    }

    /**
     * 是否为 GT 附带的装饰性文案（签名、副标题）。
     */
    private static boolean isDecorativeTooltipLine(String line) {
        if (line == null) return false;
        return line.contains("Querns") || line.contains("epic")
            || line.contains("engineering journey")
            || line.contains("史诗")
            || line.contains("工程之旅");
    }

    private static int replaceToolboxTooltip(List<String> lines, String translationKey, KeyBinding displayKeyBinding,
        KeyBinding sourceKeyBinding, String replacementKey) {
        String current = StatCollector
            .translateToLocalFormatted(translationKey, I18n.format(sourceKeyBinding.getKeyDescription()));
        int index = lines.indexOf(current);
        if (index >= 0) lines.set(index, I18nUtils.tooltip(replacementKey, formatKeyBinding(displayKeyBinding)));
        return index;
    }

    private static String formatKeyBinding(KeyBinding keyBinding) {
        return I18nUtils.keyDisplayNameBracketed(keyBinding.getKeyCode());
    }

    /**
     * 注册图标
     *
     * @param register 图标注册器
     */
    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister register) {
        mIcon = register.registerIcon(getIconString());
    }

    @Override
    public String getName() {
        return NameConstants.ITEM_TOOLBOX_PLUS;
    }

    /**
     * 注册物品
     */
    @Override
    public void register() {
        setCreativeTab(TakoTechTabs.getInstance());
    }

    /**
     * 获取基础图标
     *
     * @return 基础图标
     */
    @SideOnly(Side.CLIENT)
    public IIcon getBaseIcon() {
        return getIconFromDamage(0);
    }

}
