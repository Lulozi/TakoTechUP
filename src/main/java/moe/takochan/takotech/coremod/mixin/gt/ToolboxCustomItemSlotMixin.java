package moe.takochan.takotech.coremod.mixin.gt;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import com.cleanroommc.modularui.screen.viewport.ModularGuiContext;
import com.cleanroommc.modularui.theme.WidgetThemeEntry;
import com.cleanroommc.modularui.widgets.slot.ItemSlot;

import gregtech.api.enums.ToolboxSlot;
import moe.takochan.takotech.client.ToolSlotHighlight;

/**
 * 给工具箱界面的槽位挂上可用工具高亮。
 */
@Mixin(targets = "gregtech.common.gui.modularui.item.ToolboxInventoryGui$CustomItemSlot", remap = false)
public abstract class ToolboxCustomItemSlotMixin extends ItemSlot {

    @Shadow
    @Final
    private ToolboxSlot slot;

    @Override
    public void draw(ModularGuiContext context, WidgetThemeEntry<?> theme) {
        ToolSlotHighlight.drawBackground(slot);
        super.draw(context, theme);
        ToolSlotHighlight.drawBorder(slot);
    }
}
