package moe.takochan.takotech.client;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.MovingObjectPosition.MovingObjectType;

import gregtech.api.enums.ToolboxSlot;
import gregtech.common.items.toolbox.ToolboxPickBlockDecider;
import gregtech.common.items.toolbox.pickblock.PickResults;

/**
 * 准星方块可用的工具槽位建议。
 */
public final class ToolboxToolSuggestion {

    private static final double DEFAULT_REACH = 5D;

    private static Set<Integer> cachedSlots = Collections.emptySet();
    private static long cachedTick = Long.MIN_VALUE;

    private ToolboxToolSuggestion() {}

    /**
     * 取当前准星方块的可用槽位，按游戏刻缓存。
     */
    public static Set<Integer> current() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || mc.thePlayer == null) return Collections.emptySet();

        long tick = mc.theWorld.getTotalWorldTime();
        if (tick != cachedTick) {
            cachedSlots = compute();
            cachedTick = tick;
        }
        return cachedSlots;
    }

    /**
     * 判断槽位是否被建议。
     */
    public static boolean isSuggested(ToolboxSlot slot) {
        return slot != null && current().contains(slot.getSlotID());
    }

    private static Set<Integer> compute() {
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayer player = mc.thePlayer;
        if (player == null || mc.theWorld == null) return Collections.emptySet();

        MovingObjectPosition target = getTarget(mc, player);
        if (target == null) return Collections.emptySet();

        PickResults results;
        try {
            results = ToolboxPickBlockDecider.getSuggestedTool(player, target);
        } catch (RuntimeException e) {
            return Collections.emptySet();
        }
        if (results == null) return Collections.emptySet();

        List<ToolboxSlot> slots = results.suggestedTools();
        if (slots == null || slots.isEmpty()) return Collections.emptySet();

        Set<Integer> ids = new HashSet<>();
        for (ToolboxSlot slot : slots) {
            if (slot != null) ids.add(slot.getSlotID());
        }
        return ids;
    }

    /**
     * 取准星命中的方块，界面打开时命中结果可能为空，按视线补算。
     */
    private static MovingObjectPosition getTarget(Minecraft mc, EntityPlayer player) {
        MovingObjectPosition target = mc.objectMouseOver;
        if (target != null && target.typeOfHit == MovingObjectType.BLOCK) return target;

        double reach = mc.playerController == null ? DEFAULT_REACH : mc.playerController.getBlockReachDistance();
        target = player.rayTrace(reach, 1F);
        return target != null && target.typeOfHit == MovingObjectType.BLOCK ? target : null;
    }
}
