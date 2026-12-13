package moe.takochan.takotech.client.settings;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.common.MinecraftForge;

import org.lwjgl.input.Keyboard;

import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.common.FMLCommonHandler;
import moe.takochan.takotech.config.ToolboxConfig;
import moe.takochan.takotech.config.ToolboxMenuStyle;
import moe.takochan.takotech.constants.NameConstants;
import moe.takochan.takotech.utils.I18nUtils;

/**
 * 工具选择菜单的按键绑定。
 *
 * <p>
 * 「使用统一菜单按键」默认开启，此时按键控制里只有一个键，短按与长按共用。
 */
public class GameSettings {

    /**
     * 鼠标中键的键码，鼠标键统一为 {@code -100 + 按键索引}。
     */
    public static final int MOUSE_MIDDLE = -98;

    // 短按：菜单常驻，点击选取
    public static KeyBinding selectTool;
    // 长按：松开即选取；统一按键时与短按共用键码
    public static KeyBinding holdTool;

    public GameSettings() {
        selectTool = new KeyBinding(
            I18nUtils.key(NameConstants.KEY_TOOLBOX_PLUS),
            MOUSE_MIDDLE,
            I18nUtils.key(NameConstants.KEY_CATEGORY));
        holdTool = new KeyBinding(
            I18nUtils.key(NameConstants.KEY_TOOLBOX_PLUS_HOLD),
            MOUSE_MIDDLE,
            I18nUtils.key(NameConstants.KEY_CATEGORY));
    }

    // 注册按键绑定
    public void register() {
        ClientRegistry.registerKeyBinding(selectTool);
        ClientRegistry.registerKeyBinding(holdTool);
        KeyHandler keyHandler = new KeyHandler();
        // 客户端刻与按键轮询挂在 FML 事件总线
        FMLCommonHandler.instance()
            .bus()
            .register(keyHandler);
        // 选取方块事件挂在 Forge 事件总线，需与上面共用同一个实例
        MinecraftForge.EVENT_BUS.register(keyHandler);
    }

    /**
     * 按当前配置同步按键绑定：统一按键时把长按绑定从列表中摘掉。
     *
     * <p>
     * 每刻调用，原版重载设置会按注册顺序重建列表。
     */
    public static void syncUnifiedBinding() {
        if (selectTool == null || holdTool == null) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc == null || mc.gameSettings == null) return;

        boolean unified = ToolboxConfig.unifiedMenuKey;
        KeyBinding[] current = mc.gameSettings.keyBindings;
        boolean listed = false;
        for (KeyBinding binding : current) {
            if (binding == holdTool) {
                listed = true;
                break;
            }
        }
        if (unified == !listed) return;

        List<KeyBinding> bindings = new ArrayList<>(Arrays.asList(current));
        if (unified) {
            // 统一按键时长按绑定不出现在按键控制里
            bindings.remove(holdTool);
        } else {
            bindings.add(holdTool);
        }
        mc.gameSettings.keyBindings = bindings.toArray(new KeyBinding[0]);
    }

    /**
     * 短按打开菜单时使用的样式。
     */
    public static ToolboxMenuStyle getShortPressStyle() {
        return ToolboxConfig.unifiedMenuStyle ? ToolboxConfig.menuStyle : ToolboxConfig.shortPressMenuStyle;
    }

    /**
     * 长按打开菜单时使用的样式。
     */
    public static ToolboxMenuStyle getLongPressStyle() {
        return ToolboxConfig.unifiedMenuStyle ? ToolboxConfig.menuStyle : ToolboxConfig.longPressMenuStyle;
    }

    /**
     * 短按键码。
     */
    public static int getShortKeyCode() {
        return selectTool.getKeyCode();
    }

    /**
     * 长按键码；统一按键时复用短按键码。
     */
    public static int getHoldKeyCode() {
        return ToolboxConfig.unifiedMenuKey ? selectTool.getKeyCode() : holdTool.getKeyCode();
    }

    /**
     * 该键是否被工具菜单占用。
     *
     * @param keyCode 键码
     * @return 短按或长按绑定了该键时返回 true
     */
    public static boolean isMenuKey(int keyCode) {
        if (keyCode == Keyboard.KEY_NONE) return false;
        return getShortKeyCode() == keyCode || getHoldKeyCode() == keyCode;
    }

    /**
     * 短按与长按是否同一个键；统一按键时恒为 true。
     */
    public static boolean isSameMenuKey() {
        int selectKeyCode = getShortKeyCode();
        return selectKeyCode != Keyboard.KEY_NONE && selectKeyCode == getHoldKeyCode();
    }

    /**
     * 按键是否按下，键盘与鼠标统一判断。
     */
    public static boolean isKeyDown(int keyCode) {
        if (keyCode == Keyboard.KEY_NONE) return false;
        return KeyHandler.isKeyDown(keyCode);
    }
}
