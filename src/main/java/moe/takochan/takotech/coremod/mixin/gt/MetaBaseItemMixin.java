package moe.takochan.takotech.coremod.mixin.gt;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import gregtech.api.items.MetaBaseItem;
import gregtech.api.items.MetaGeneratedTool;
import moe.takochan.takotech.client.settings.GameSettings;
import moe.takochan.takotech.constants.NBTConstants;
import moe.takochan.takotech.constants.NameConstants;
import moe.takochan.takotech.utils.CommonUtils;
import moe.takochan.takotech.utils.I18nUtils;

@Mixin(MetaBaseItem.class)
public abstract class MetaBaseItemMixin {

    /**
     * 在 addInformation 返回时补充工具箱提示。
     *
     * @param aStack  物品堆栈
     * @param aPlayer 玩家
     * @param aList   信息列表
     * @param aF3_H   是否按下 F3+H
     * @param ci      回调信息
     */
    @Inject(method = "addInformation", at = @At("RETURN"))
    public final void addInformation(ItemStack aStack, EntityPlayer aPlayer, List<String> aList, boolean aF3_H,
        CallbackInfo ci) {
        if (aStack.getItem() instanceof MetaGeneratedTool) {
            // 读取 NBT
            NBTTagCompound nbt = CommonUtils.openNbtData(aStack);
            // 仅有工具箱数据与槽位数据时才提示
            if (!nbt.hasKey(NBTConstants.TOOLBOX_DATA) || !nbt.hasKey(NBTConstants.TOOLBOX_SLOT)) return;
            // 短按与长按各一行
            aList.add("");
            aList.add(
                I18nUtils.tooltip(
                    "toolbox_plus.select_tool",
                    I18nUtils.keyDisplayNameBracketed(GameSettings.getShortKeyCode())));
            aList.add(
                I18nUtils.tooltip(
                    NameConstants.ITEM_TOOLBOX_PLUS_DESC,
                    I18nUtils.keyDisplayNameBracketed(GameSettings.getHoldKeyCode())));
        }
    }
}
