package moe.takochan.takotech.client.settings;

import moe.takochan.takotech.config.ToolboxMenuStyle;

/**
 * 一次工具选择菜单的输入会话。
 */
public final class ToolboxMenuInputState {

    private static Session activeSession;

    private ToolboxMenuInputState() {}

    public static Session begin(int keyCode, ToolboxMenuStyle menuStyle, Mode mode) {
        activeSession = new Session(keyCode, menuStyle, mode);
        return activeSession;
    }

    public static Session getActiveSession() {
        return activeSession;
    }

    /**
     * 菜单按键语义。
     */
    public enum Mode {
        /** 短按：菜单常驻，松开按键不生效。 */
        TOGGLE,
        /** 长按：松开按键时按光标位置选取或关闭。 */
        HOLD
    }

    public static final class Session {

        private final int keyCode;
        private final ToolboxMenuStyle menuStyle;
        // 短按会话可升级为长按，模式不能是 final
        private Mode mode;
        private boolean released;
        private boolean handled;
        // 菜单已打开时再次按下，松开即关闭
        private boolean closeOnRelease;
        private int releaseMouseX;
        private int releaseMouseY;
        private long releasedAtNanos;

        private Session(int keyCode, ToolboxMenuStyle menuStyle, Mode mode) {
            this.keyCode = keyCode;
            this.menuStyle = menuStyle;
            this.mode = mode;
        }

        public int getKeyCode() {
            return keyCode;
        }

        /**
         * 菜单样式在打开时锁定。
         */
        public ToolboxMenuStyle getStyle() {
            return menuStyle;
        }

        public boolean isHoldMode() {
            return mode == Mode.HOLD;
        }

        public boolean isReleased() {
            return released;
        }

        public boolean isHandled() {
            return handled;
        }

        /**
         * 本次松开是否关闭已打开的菜单。
         */
        public boolean shouldCloseOnRelease() {
            return closeOnRelease;
        }

        /**
         * 菜单已打开时再次按下，准备为“松开即关闭”。
         */
        public void armCloseOnRelease() {
            if (handled) return;
            // 复位为按下未松，否则后续 release 会被忽略
            released = false;
            closeOnRelease = true;
        }

        public int getReleaseMouseX() {
            return releaseMouseX;
        }

        public int getReleaseMouseY() {
            return releaseMouseY;
        }

        /**
         * 松开时刻，用于识别界面打开前就已松开。
         */
        public long getReleasedAtNanos() {
            return releasedAtNanos;
        }

        /**
         * 是否在松开时按光标位置选取。
         */
        public boolean shouldSelectOnRelease() {
            return mode == Mode.HOLD;
        }

        /**
         * 把短按会话升级为长按。
         */
        public void promoteToHold() {
            if (released || handled) return;
            mode = Mode.HOLD;
            closeOnRelease = false;
        }

        public void release(int mouseX, int mouseY) {
            if (released) return;
            released = true;
            releaseMouseX = mouseX;
            releaseMouseY = mouseY;
            releasedAtNanos = System.nanoTime();
        }

        public void markHandled() {
            handled = true;
        }
    }
}
