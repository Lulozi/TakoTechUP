package moe.takochan.takotech.coremod.mixin.gt;

import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

import com.cleanroommc.modularui.factory.PlayerInventoryGuiData;

import gregtech.common.gui.modularui.item.ToolboxInventoryGui;
import moe.takochan.takotech.common.item.ic2.ItemToolboxPlus;
import moe.takochan.takotech.utils.I18nUtils;

@Mixin(value = ToolboxInventoryGui.class, remap = false)
public abstract class ToolboxInventoryGuiMixin {

    @Shadow
    @Final
    private PlayerInventoryGuiData data;

    @ModifyConstant(method = "build", constant = @Constant(stringValue = "GT5U.gui.text.toolbox.title"))
    private String takotech$modifyToolboxTitle(String titleKey) {
        ItemStack toolbox = data.getUsedItemStack();
        return toolbox != null && toolbox.getItem() instanceof ItemToolboxPlus ? I18nUtils.gui("toolbox_plus.title")
            : titleKey;
    }
}
