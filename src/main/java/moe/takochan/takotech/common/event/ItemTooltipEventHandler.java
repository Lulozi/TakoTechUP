package moe.takochan.takotech.common.event;

import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.items.MetaGeneratedTool;
import moe.takochan.takotech.client.settings.GameSettings;
import moe.takochan.takotech.constants.NBTConstants;
import moe.takochan.takotech.constants.NameConstants;
import moe.takochan.takotech.utils.CommonUtils;
import moe.takochan.takotech.utils.I18nUtils;

public class ItemTooltipEventHandler {

    @SideOnly(Side.CLIENT)
    @SubscribeEvent
    public void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.itemStack;
        List<String> tooltips = event.toolTip;
        if (stack != null) {
            if (stack.getItem() instanceof MetaGeneratedTool) {
                addToolBoxTip(stack, tooltips);
            }
        }

    }

    private void addToolBoxTip(ItemStack aStack, List<String> aList) {
        // 读取 NBT
        NBTTagCompound nbt = CommonUtils.openNbtData(aStack);
        // 仅有工具箱数据与槽位数据时才提示
        if (!nbt.hasKey(NBTConstants.TOOLBOX_DATA) || !nbt.hasKey(NBTConstants.TOOLBOX_SLOT)) return;

        // 与高级工具箱本体保持同样的短按 / 长按两行
        String selectLine = I18nUtils
            .tooltip("toolbox_plus.select_tool", I18nUtils.keyDisplayNameBracketed(GameSettings.getShortKeyCode()));
        String holdLine = I18nUtils.tooltip(
            NameConstants.ITEM_TOOLBOX_PLUS_DESC,
            I18nUtils.keyDisplayNameBracketed(GameSettings.getHoldKeyCode()));

        // 先清掉已有的同名行，避免重复
        aList.removeIf(line -> line.equals(selectLine) || line.equals(holdLine));
        aList.add("");
        aList.add(selectLine);
        aList.add(holdLine);
    }
}
