package moe.takochan.takotech.client.settings;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import com.gtnewhorizon.gtnhlib.event.PickBlockEvent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import moe.takochan.takotech.config.ToolboxMenuStyle;
import moe.takochan.takotech.network.NetworkHandler;
import moe.takochan.takotech.network.PacketToolboxOpenSelectGUI;
import moe.takochan.takotech.utils.ToolboxHelper;

/**
 * 工具箱菜单的按键处理。
 *
 * <p>
 * 直接轮询按键物理状态，鼠标键与键盘键走同一条路径。
 */
@SideOnly(Side.CLIENT)
public class KeyHandler {

    // 同键模式下按住超过该时长，按长按处理
    private static final long LONG_PRESS_THRESHOLD_NANOS = 250_000_000L;

    // 上一刻的按键状态，用于识别按下边沿
    private boolean selectKeyWasDown;
    private boolean holdKeyWasDown;
    // 等待升级为长按的会话及其截止时刻
    private ToolboxMenuInputState.Session pendingHoldSession;
    private long pendingHoldAtNanos;

    /**
     * 客户端刻事件：处理按下边沿与长按松开。
     */
    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        Minecraft mc = Minecraft.getMinecraft();
        // 同步统一按键开关改动后的按键列表
        GameSettings.syncUnifiedBinding();

        KeyBinding selectBinding = GameSettings.selectTool;
        KeyBinding holdBinding = GameSettings.holdTool;
        if (selectBinding == null || holdBinding == null) return;

        boolean selectDown = isKeyDown(GameSettings.getShortKeyCode());
        boolean holdDown = isKeyDown(GameSettings.getHoldKeyCode());
        boolean selectPressed = selectDown && !selectKeyWasDown;
        boolean holdPressed = holdDown && !holdKeyWasDown;
        selectKeyWasDown = selectDown;
        holdKeyWasDown = holdDown;

        releaseSessionIfNeeded(mc);
        promotePendingHold(mc);

        if (mc.thePlayer == null || mc.currentScreen != null) return;

        boolean sameKey = GameSettings.isSameMenuKey();
        if (selectPressed) {
            ToolboxMenuInputState.Session openSession = ToolboxMenuInputState.getActiveSession();
            if (openSession != null && !openSession.isHandled()) {
                // 菜单已打开：再按一次在松开时关闭
                openSession.armCloseOnRelease();
                if (sameKey) {
                    // 按住超过阈值仍升级为长按选取
                    pendingHoldSession = openSession;
                    pendingHoldAtNanos = System.nanoTime() + LONG_PRESS_THRESHOLD_NANOS;
                }
            } else {
                // 同键模式先按短按打开常驻菜单，超过阈值再升级为长按
                ToolboxMenuInputState.Session session = openMenu(
                    mc,
                    GameSettings.getShortPressStyle(),
                    selectBinding,
                    ToolboxMenuInputState.Mode.TOGGLE);
                if (sameKey && session != null) {
                    pendingHoldSession = session;
                    pendingHoldAtNanos = System.nanoTime() + LONG_PRESS_THRESHOLD_NANOS;
                }
            }
        } else if (holdPressed && !sameKey) {
            openMenu(mc, GameSettings.getLongPressStyle(), holdBinding, ToolboxMenuInputState.Mode.HOLD);
        }
    }

    /**
     * 按住超过阈值时把会话升级为长按。
     */
    private void promotePendingHold(Minecraft mc) {
        ToolboxMenuInputState.Session session = pendingHoldSession;
        if (session == null) return;
        if (session.isReleased() || session.isHandled()) {
            pendingHoldSession = null;
            return;
        }
        if (!isKeyDown(session.getKeyCode())) {
            pendingHoldSession = null;
            return;
        }
        if (System.nanoTime() < pendingHoldAtNanos) return;

        session.promoteToHold();
        pendingHoldSession = null;
    }

    /**
     * 菜单键占用了原版选取键时，屏蔽选取方块。
     */
    @SubscribeEvent
    public void onPickBlock(PickBlockEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null) return;
        if (!GameSettings.isMenuKey(mc.gameSettings.keyBindPickBlock.getKeyCode())) return;
        if (!ToolboxHelper.isItemToolbox(mc.thePlayer.inventory.getCurrentItem())) return;

        // 该键此时属于工具菜单
        event.setCanceled(true);
    }

    /**
     * 按键松开时记录光标位置，交给界面完成选取或关闭。
     */
    private void releaseSessionIfNeeded(Minecraft mc) {
        ToolboxMenuInputState.Session session = ToolboxMenuInputState.getActiveSession();
        if (session == null || session.isReleased() || session.isHandled()) return;
        if (isKeyDown(session.getKeyCode())) return;

        ScaledResolution resolution = new ScaledResolution(mc, mc.displayWidth, mc.displayHeight);
        int mouseX = Mouse.getX() * resolution.getScaledWidth() / mc.displayWidth;
        int mouseY = resolution.getScaledHeight() - Mouse.getY() * resolution.getScaledHeight() / mc.displayHeight - 1;
        session.release(mouseX, mouseY);
    }

    private ToolboxMenuInputState.Session openMenu(Minecraft mc, ToolboxMenuStyle menuStyle, KeyBinding keyBinding,
        ToolboxMenuInputState.Mode mode) {
        EntityPlayer player = mc.thePlayer;
        if (player == null) return null;

        ItemStack held = player.inventory.getCurrentItem();
        if (!isValidToolbox(held)) return null;

        ToolboxMenuInputState.Session activeSession = ToolboxMenuInputState.getActiveSession();
        if (activeSession != null && !activeSession.isReleased() && !activeSession.isHandled()) return null;

        ToolboxMenuInputState.Session session = ToolboxMenuInputState
            .begin(keyBinding.getKeyCode(), menuStyle == null ? ToolboxMenuStyle.TokoUP : menuStyle, mode);
        NetworkHandler.NETWORK.sendToServer(new PacketToolboxOpenSelectGUI());
        return session;
    }

    /**
     * 检查物品能否打开工具菜单：工具箱本身或分离出来的工具。
     *
     * <p>
     * 空工具箱没有可切换的内容；分离出来的工具即使箱子已清空也要能打开，否则无法取回工具箱。
     *
     * @param stack 要检查的物品
     * @return 可打开菜单时返回 true
     */
    private boolean isValidToolbox(ItemStack stack) {
        if (!ToolboxHelper.isItemToolbox(stack)) return false;
        if (ToolboxHelper.hasDetachedToolbox(stack)) return true;

        ItemStack toolbox = ToolboxHelper.getToolbox(stack)
            .orElse(null);
        return toolbox != null && !ToolboxHelper.getToolItems(toolbox)
            .isEmpty();
    }

    /**
     * 按键是否按下；鼠标键键码为负数，键盘键为非负数。
     */
    public static boolean isKeyDown(int keyCode) {
        if (keyCode == Keyboard.KEY_NONE) return false;
        if (keyCode < 0) {
            int mouseButton = keyCode + 100;
            return mouseButton >= 0 && Mouse.isButtonDown(mouseButton);
        }
        return Keyboard.isKeyDown(keyCode);
    }
}
