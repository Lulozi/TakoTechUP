package moe.takochan.takotech.client;

import net.minecraft.client.gui.Gui;

import org.lwjgl.opengl.GL11;

import gregtech.api.enums.ToolboxSlot;

/**
 * 工具箱槽位的可用工具高亮。
 */
public final class ToolSlotHighlight {

    private static final int SIZE = 18;
    // 每边分段数，段越少越省绘制，越多色带越顺
    private static final int SEGMENTS = 6;
    private static final int PULSE_MS = 1600;
    private static final int FLOW_MS = 2400;
    private static final float HUE_START = 0.30F;
    private static final float HUE_RANGE = 0.20F;
    // 高亮底色，取自菜单悬停色
    private static final int FILL_COLOR = 0xFFDD60;

    private ToolSlotHighlight() {}

    /**
     * 在物品下方绘制高亮底色。
     */
    public static void drawBackground(ToolboxSlot slot) {
        if (!isSuggested(slot)) return;

        int alpha = (int) (0xFF * 0.45F * getPulse());
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        Gui.drawRect(0, 0, SIZE, SIZE, (alpha << 24) | FILL_COLOR);
        GL11.glColor4f(1F, 1F, 1F, 1F);
    }

    /**
     * 在槽位本地坐标内绘制高亮边框。
     */
    public static void drawBorder(ToolboxSlot slot) {
        if (!isSuggested(slot)) return;

        float pulse = getPulse();
        float flow = (System.currentTimeMillis() % FLOW_MS) / (float) FLOW_MS;

        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

        // 顺时针一圈，颜色沿边框流动
        drawHorizontal(0, SIZE, 0, 0F, 0.25F, pulse, flow);
        drawVertical(SIZE - 1, 0, SIZE, 0.25F, 0.5F, pulse, flow);
        drawHorizontal(0, SIZE, SIZE - 1, 0.75F, 0.5F, pulse, flow);
        drawVertical(0, 0, SIZE, 0.75F, 1F, pulse, flow);

        GL11.glColor4f(1F, 1F, 1F, 1F);
    }

    private static boolean isSuggested(ToolboxSlot slot) {
        return slot != null && ToolboxToolSuggestion.current()
            .contains(slot.getSlotID());
    }

    /**
     * 渐灭渐亮的呼吸系数。
     */
    private static float getPulse() {
        double phase = (System.currentTimeMillis() % PULSE_MS) / (double) PULSE_MS * Math.PI * 2D;
        return 0.25F + 0.75F * (float) ((Math.sin(phase) + 1D) / 2D);
    }

    private static void drawHorizontal(int start, int end, int row, float fromPos, float toPos, float pulse,
        float flow) {
        for (int i = 0; i < SEGMENTS; i++) {
            int x1 = start + (end - start) * i / SEGMENTS;
            int x2 = start + (end - start) * (i + 1) / SEGMENTS;
            float pos = fromPos + (toPos - fromPos) * (i + 0.5F) / SEGMENTS;
            Gui.drawRect(Math.min(x1, x2), row, Math.max(x1, x2), row + 1, getColor(pos, pulse, flow));
        }
    }

    private static void drawVertical(int column, int start, int end, float fromPos, float toPos, float pulse,
        float flow) {
        for (int i = 0; i < SEGMENTS; i++) {
            int y1 = start + (end - start) * i / SEGMENTS;
            int y2 = start + (end - start) * (i + 1) / SEGMENTS;
            float pos = fromPos + (toPos - fromPos) * (i + 0.5F) / SEGMENTS;
            Gui.drawRect(column, Math.min(y1, y2), column + 1, Math.max(y1, y2), getColor(pos, pulse, flow));
        }
    }

    /**
     * 按边框位置与流动相位取渐变色。
     */
    private static int getColor(float position, float pulse, float flow) {
        float hue = (HUE_START + HUE_RANGE * ((position + flow) % 1F)) % 1F;
        float sector = hue * 6F;
        int index = (int) sector;
        float fraction = sector - index;
        float low = 1F - fraction;
        float high = fraction;

        float red;
        float green;
        float blue;
        switch (index) {
            case 0:
                red = 1F;
                green = high;
                blue = 0F;
                break;
            case 1:
                red = low;
                green = 1F;
                blue = 0F;
                break;
            case 2:
                red = 0F;
                green = 1F;
                blue = high;
                break;
            case 3:
                red = 0F;
                green = low;
                blue = 1F;
                break;
            case 4:
                red = high;
                green = 0F;
                blue = 1F;
                break;
            default:
                red = 1F;
                green = 0F;
                blue = low;
                break;
        }

        int alpha = (int) (0xFF * pulse) << 24;
        return alpha | ((int) (red * 0xFF) << 16) | ((int) (green * 0xFF) << 8) | (int) (blue * 0xFF);
    }
}
