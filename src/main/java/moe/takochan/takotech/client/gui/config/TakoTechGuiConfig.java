package moe.takochan.takotech.client.gui.config;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.MathHelper;

import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import com.gtnewhorizon.gtnhlib.config.ConfigurationManager;

import moe.takochan.takotech.config.OreCellStyle;
import moe.takochan.takotech.config.TakoTechConfig;
import moe.takochan.takotech.config.ToolboxConfig;
import moe.takochan.takotech.config.ToolboxMenuStyle;
import moe.takochan.takotech.config.WebControllerConfig;

/**
 * 模组配置界面。
 *
 * <p>
 * 三组条目依次为矿典匹配、Web 控制器、高级工具箱。
 */
public class TakoTechGuiConfig extends GuiScreen {

    // 内容区左右留白
    private static final int MARGIN = 20;
    // 条目高度
    private static final int GROUP_HEIGHT = 20;
    private static final int SIMPLE_ROW_HEIGHT = 22;
    private static final int ENUM_ROW_HEIGHT = 34;
    // 右侧控件宽度
    private static final int CONTROL_WIDTH = 150;
    // 样式按钮间距
    private static final int BUTTON_GAP = 4;

    private static final String LANG_PREFIX = "config.takotech.";
    // 样式按钮顺序：塔可UP → GT → 塔可
    private static final ToolboxMenuStyle[] STYLE_ORDER = { ToolboxMenuStyle.TokoUP, ToolboxMenuStyle.GregTech,
        ToolboxMenuStyle.Toko };
    // 元件图标按钮顺序：高版本 → 旧版本
    private static final OreCellStyle[] CELL_STYLE_ORDER = { OreCellStyle.New, OreCellStyle.Old };

    private final GuiScreen parent;
    private final Pending pending = new Pending();
    private final List<Row> rows = new ArrayList<>();

    private int scroll;
    private int listTop;
    private int listBottom;
    // 正在编辑的文本框及其缓冲区
    private Row editingRow;
    private String editBuffer = "";

    public TakoTechGuiConfig(GuiScreen parent) {
        this.parent = parent;
        pending.load();
    }

    @Override
    public void initGui() {
        buttonList.clear();
        // 底部两个固定按钮
        buttonList
            .add(new GuiButton(0, width / 2 - 154, height - 28, 150, 20, I18n.format("gui.takotech.config.done")));
        buttonList
            .add(new GuiButton(1, width / 2 + 4, height - 28, 150, 20, I18n.format("gui.takotech.config.cancel")));
        listTop = 28;
        listBottom = height - 34;
        rebuildRows();
    }

    /**
     * 按当前开关状态重建条目。
     */
    private void rebuildRows() {
        rows.clear();
        rows.add(Row.group(text("config.takotech.group.ore")));
        rows.add(
            Row.text("oreDefs", text("config.takotech.ore.oreDefs.name"), text("config.takotech.ore.oreDefs.comment")));
        rows.add(Row.enum2("cellStyle", name("ore.cellStyle"), comment("ore.cellStyle")));

        rows.add(Row.group(text("config.takotech.group.web")));
        rows.add(Row.bool("webEnabled", name("web.isEnabled"), comment("web.isEnabled")));
        rows.add(Row.bool("allowSelfHosting", name("web.allowSelfHosting"), comment("web.allowSelfHosting")));
        rows.add(Row.text("serverAddress", name("web.defaultServerAddress"), comment("web.defaultServerAddress")));
        rows.add(Row.text("port", name("web.defaultPort"), comment("web.defaultPort")));
        rows.add(Row.bool("useSSL", name("web.useSSL"), comment("web.useSSL")));

        rows.add(Row.group(text("config.takotech.group.toolbox")));
        rows.add(Row.bool("renderToolTip", name("toolbox.renderToolTip"), comment("toolbox.renderToolTip")));
        rows.add(Row.bool("unifiedMenuKey", name("toolbox.unifiedMenuKey"), comment("toolbox.unifiedMenuKey")));
        rows.add(Row.bool("unifiedMenuStyle", name("toolbox.unifiedMenuStyle"), comment("toolbox.unifiedMenuStyle")));
        if (pending.unifiedMenuStyle) {
            rows.add(Row.enum3("menuStyle", name("toolbox.menuStyle"), comment("toolbox.menuStyle")));
        } else {
            rows.add(
                Row.enum3("shortStyle", name("toolbox.shortPressMenuStyle"), comment("toolbox.shortPressMenuStyle")));
            rows.add(Row.enum3("longStyle", name("toolbox.longPressMenuStyle"), comment("toolbox.longPressMenuStyle")));
        }
        clampScroll();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        drawCenteredString(fontRendererObj, text("gui.takotech.config.title"), width / 2, 12, 0xFFFFFF);

        listTop = 28;
        listBottom = height - 34;

        ScaledResolution resolution = new ScaledResolution(mc, mc.displayWidth, mc.displayHeight);
        int scale = resolution.getScaleFactor();
        // 裁剪出滚动区域
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(
            (MARGIN - 4) * scale,
            (height - listBottom) * scale,
            (width - (MARGIN - 4) * 2) * scale,
            (listBottom - listTop) * scale);

        int y = listTop - scroll;
        for (Row row : rows) {
            int height = row.height();
            if (y + height >= listTop && y <= listBottom) drawRow(row, y, mouseX, mouseY);
            y += height;
        }
        GL11.glDisable(GL11.GL_SCISSOR_TEST);

        drawScrollBar();
        super.drawScreen(mouseX, mouseY, partialTicks);

        Row hovered = rowAt(mouseX, mouseY);
        if (editingRow == null && hovered != null && !hovered.comment.isEmpty()) {
            drawHoveringText(
                fontRendererObj.listFormattedStringToWidth(hovered.comment, 190),
                mouseX,
                mouseY,
                fontRendererObj);
        }
    }

    // region 绘制

    private void drawRow(Row row, int y, int mouseX, int mouseY) {
        switch (row.kind) {
            case Row.GROUP: {
                // 分组标题与分隔线
                drawString(fontRendererObj, row.label, MARGIN, y + 6, 0xFFFFA0);
                int lineY = y + GROUP_HEIGHT - 3;
                drawRect(MARGIN, lineY, width - MARGIN, lineY + 1, 0x40FFFFFF);
                break;
            }
            case Row.BOOL: {
                drawString(fontRendererObj, row.label, MARGIN, y + 7, 0xE0E0E0);
                boolean value = pending.boolOf(row.id);
                int buttonX = width - MARGIN - CONTROL_WIDTH;
                drawButton(
                    buttonX,
                    y + 2,
                    CONTROL_WIDTH,
                    18,
                    isInside(mouseX, mouseY, buttonX, y + 2, CONTROL_WIDTH, 18),
                    text(value ? "gui.takotech.config.on" : "gui.takotech.config.off"),
                    true);
                break;
            }
            case Row.ENUM: {
                drawString(fontRendererObj, row.label, MARGIN, y + 4, 0xE0E0E0);
                int value = pending.styleIndexOf(row.id);
                int totalWidth = width - MARGIN * 2;
                int buttonWidth = (totalWidth - BUTTON_GAP * (STYLE_ORDER.length - 1)) / STYLE_ORDER.length;
                for (int i = 0; i < STYLE_ORDER.length; i++) {
                    int buttonX = MARGIN + i * (buttonWidth + BUTTON_GAP);
                    int buttonY = y + 14;
                    boolean selected = i == value;
                    boolean hovered = isInside(mouseX, mouseY, buttonX, buttonY, buttonWidth, 18);
                    drawButton(buttonX, buttonY, buttonWidth, 18, hovered, styleName(STYLE_ORDER[i]), selected);
                }
                break;
            }
            case Row.ENUM2: {
                drawString(fontRendererObj, row.label, MARGIN, y + 4, 0xE0E0E0);
                int value = pending.cellStyleIndex();
                int totalWidth = width - MARGIN * 2;
                int buttonWidth = (totalWidth - BUTTON_GAP) / 2;
                for (int i = 0; i < CELL_STYLE_ORDER.length; i++) {
                    int buttonX = MARGIN + i * (buttonWidth + BUTTON_GAP);
                    int buttonY = y + 14;
                    boolean selected = i == value;
                    boolean hovered = isInside(mouseX, mouseY, buttonX, buttonY, buttonWidth, 18);
                    drawButton(
                        buttonX,
                        buttonY,
                        buttonWidth,
                        18,
                        hovered,
                        cellStyleName(CELL_STYLE_ORDER[i]),
                        selected);
                }
                break;
            }
            case Row.TEXT:
            default: {
                drawString(fontRendererObj, row.label, MARGIN, y + 7, 0xE0E0E0);
                int fieldX = width - MARGIN - CONTROL_WIDTH;
                boolean hovered = isInside(mouseX, mouseY, fieldX, y + 2, CONTROL_WIDTH, 18);
                boolean editing = editingRow == row;
                int borderColor = editing ? 0xFFFFFFFF : (hovered ? 0xFFA0A0A0 : 0xFF555555);
                drawRect(fieldX - 1, y + 1, fieldX + CONTROL_WIDTH + 1, y + 21, borderColor);
                drawRect(fieldX, y + 2, fieldX + CONTROL_WIDTH, y + 20, 0xFF000000);
                String value = editing ? editBuffer : pending.textOf(row.id);
                // 内容过长时从右侧截断
                String shown = value;
                if (fontRendererObj.getStringWidth(shown) > CONTROL_WIDTH - 8) {
                    shown = fontRendererObj
                        .trimStringToWidth(shown, CONTROL_WIDTH - 8 - fontRendererObj.getStringWidth("..."));
                    shown = "..." + shown;
                }
                drawString(fontRendererObj, shown, fieldX + 4, y + 7, 0xFFFFFF);
                if (editing && (System.currentTimeMillis() / 500L) % 2L == 0L) {
                    int caretX = fieldX + 4 + Math.min(fontRendererObj.getStringWidth(value), CONTROL_WIDTH - 8);
                    drawRect(caretX, y + 5, caretX + 1, y + 17, 0xFFFFFFFF);
                }
                break;
            }
        }
    }

    private void drawButton(int x, int y, int width, int height, boolean hovered, String label, boolean selected) {
        drawButton(x, y, width, height, hovered, label, null, selected);
    }

    /**
     * 手绘按钮，支持单行或两行文字。
     */
    private void drawButton(int x, int y, int width, int height, boolean hovered, String label, String subLabel,
        boolean selected) {
        int fill = selected ? (hovered ? 0xFF7A9E52 : 0xFF5D7A3E) : (hovered ? 0xFF6E6E6E : 0xFF4A4A4A);
        drawRect(x, y, x + width, y + height, fill);
        drawRect(x, y, x + width, y + 1, 0xFFC8C8C8);
        drawRect(x, y, x + 1, y + height, 0xFFC8C8C8);
        drawRect(x, y + height - 1, x + width, y + height, 0xFF242424);
        drawRect(x + width - 1, y, x + width, y + height, 0xFF242424);
        if (subLabel == null) {
            drawCenteredString(fontRendererObj, label, x + width / 2, y + (height - 8) / 2, 0xFFFFFF);
        } else {
            drawCenteredString(fontRendererObj, label, x + width / 2, y + 2, 0xFFFFFF);
            drawCenteredString(fontRendererObj, subLabel, x + width / 2, y + 11, 0xFFC8C8C8);
        }
    }

    private void drawScrollBar() {
        int contentHeight = contentHeight();
        int viewHeight = listBottom - listTop;
        if (contentHeight <= viewHeight) return;

        int barX = width - MARGIN + 8;
        int barWidth = 4;
        drawRect(barX, listTop, barX + barWidth, listBottom, 0x30FFFFFF);
        int thumbHeight = Math.max(12, viewHeight * viewHeight / contentHeight);
        int thumbY = listTop + (viewHeight - thumbHeight) * scroll / Math.max(1, contentHeight - viewHeight);
        drawRect(barX, thumbY, barX + barWidth, thumbY + thumbHeight, 0x90FFFFFF);
    }
    // endregion

    // region 交互

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) {
        if (mouseButton != 0) return;
        if (mouseY > listBottom) {
            commitEditing();
            super.mouseClicked(mouseX, mouseY, mouseButton);
            return;
        }

        Row row = rowAt(mouseX, mouseY);
        if (row == null) {
            commitEditing();
            return;
        }

        int rowY = rowTop(row);
        switch (row.kind) {
            case Row.BOOL: {
                commitEditing();
                int buttonX = width - MARGIN - CONTROL_WIDTH;
                if (isInside(mouseX, mouseY, buttonX, rowY + 2, CONTROL_WIDTH, 18)) {
                    boolean value = !pending.boolOf(row.id);
                    pending.setBool(row.id, value);
                    // 统一样式开关会改变下方条目，切换后重建
                    if ("unifiedMenuStyle".equals(row.id)) rebuildRows();
                }
                break;
            }
            case Row.ENUM: {
                commitEditing();
                int totalWidth = width - MARGIN * 2;
                int buttonWidth = (totalWidth - BUTTON_GAP * (STYLE_ORDER.length - 1)) / STYLE_ORDER.length;
                for (int i = 0; i < STYLE_ORDER.length; i++) {
                    int buttonX = MARGIN + i * (buttonWidth + BUTTON_GAP);
                    if (isInside(mouseX, mouseY, buttonX, rowY + 14, buttonWidth, 18)) {
                        pending.setStyleIndex(row.id, i);
                        break;
                    }
                }
                break;
            }
            case Row.ENUM2: {
                commitEditing();
                int totalWidth = width - MARGIN * 2;
                int buttonWidth = (totalWidth - BUTTON_GAP) / 2;
                for (int i = 0; i < CELL_STYLE_ORDER.length; i++) {
                    int buttonX = MARGIN + i * (buttonWidth + BUTTON_GAP);
                    if (isInside(mouseX, mouseY, buttonX, rowY + 14, buttonWidth, 18)) {
                        pending.setCellStyleIndex(i);
                        break;
                    }
                }
                break;
            }
            case Row.TEXT:
            default: {
                int fieldX = width - MARGIN - CONTROL_WIDTH;
                if (isInside(mouseX, mouseY, fieldX, rowY + 2, CONTROL_WIDTH, 18)) {
                    if (editingRow != row) {
                        commitEditing();
                        editingRow = row;
                        editBuffer = pending.textOf(row.id);
                    }
                } else {
                    commitEditing();
                }
                break;
            }
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        if (editingRow != null) {
            switch (keyCode) {
                case 1:
                    commitEditing();
                    return;
                case 28:
                    commitEditing();
                    return;
                case 14:
                    if (!editBuffer.isEmpty()) editBuffer = editBuffer.substring(0, editBuffer.length() - 1);
                    return;
                default:
                    // 只接受可显示字符
                    if (typedChar >= 32 && typedChar != 127) editBuffer = editBuffer + typedChar;
                    return;
            }
        }
        if (keyCode == 1) {
            mc.displayGuiScreen(parent);
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == 0) {
            commitEditing();
            pending.apply();
            ConfigurationManager.save(TakoTechConfig.class, WebControllerConfig.class, ToolboxConfig.class);
            mc.displayGuiScreen(parent);
        } else if (button.id == 1) {
            mc.displayGuiScreen(parent);
        }
    }

    @Override
    public void handleMouseInput() {
        super.handleMouseInput();
        int delta = Mouse.getEventDWheel();
        if (delta == 0) return;
        scroll -= Integer.signum(delta) * SIMPLE_ROW_HEIGHT;
        clampScroll();
    }

    /**
     * 把文本框内容写回待保存值。
     */
    private void commitEditing() {
        if (editingRow == null) return;
        pending.setText(editingRow.id, editBuffer);
        editingRow = null;
        editBuffer = "";
    }

    private void clampScroll() {
        scroll = MathHelper.clamp_int(scroll, 0, Math.max(0, contentHeight() - (listBottom - listTop)));
    }

    // endregion

    // region 命中判定与坐标

    private int contentHeight() {
        int height = 0;
        for (Row row : rows) {
            height += row.height();
        }
        return height;
    }

    /**
     * 条目顶部坐标，含滚动偏移。
     */
    private int rowTop(Row target) {
        int y = listTop - scroll;
        for (Row row : rows) {
            if (row == target) return y;
            y += row.height();
        }
        return -1;
    }

    private Row rowAt(int mouseX, int mouseY) {
        if (mouseX < MARGIN - 4 || mouseX > width - MARGIN + 4) return null;
        if (mouseY < listTop || mouseY > listBottom) return null;
        int y = listTop - scroll;
        for (Row row : rows) {
            int height = row.height();
            if (mouseY >= y && mouseY < y + height) return row;
            y += height;
        }
        return null;
    }

    private static boolean isInside(int mouseX, int mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }
    // endregion

    // region 文案

    private String styleName(ToolboxMenuStyle style) {
        return text("config.takotech.toolbox.style." + style.name());
    }

    private String cellStyleName(OreCellStyle style) {
        return text("config.takotech.ore.cellStyle.style." + style.name());
    }

    private static String text(String key) {
        return I18n.format(key);
    }

    private static String name(String suffix) {
        return I18n.format(LANG_PREFIX + suffix + ".name");
    }

    private static String comment(String suffix) {
        return I18n.format(LANG_PREFIX + suffix + ".comment");
    }
    // endregion

    /**
     * 一条配置项。
     */
    private static final class Row {

        static final int GROUP = 0;
        static final int BOOL = 1;
        static final int ENUM = 2;
        static final int TEXT = 3;
        static final int ENUM2 = 4;

        final int kind;
        // 字段标识，用于从 Pending 读写值
        final String id;
        final String label;
        final String comment;

        private Row(int kind, String id, String label, String comment) {
            this.kind = kind;
            this.id = id;
            this.label = label;
            this.comment = comment;
        }

        static Row group(String label) {
            return new Row(GROUP, "", label, "");
        }

        static Row bool(String id, String label, String comment) {
            return new Row(BOOL, id, label, comment);
        }

        static Row enum3(String id, String label, String comment) {
            return new Row(ENUM, id, label, comment);
        }

        static Row enum2(String id, String label, String comment) {
            return new Row(ENUM2, id, label, comment);
        }

        static Row text(String id, String label, String comment) {
            return new Row(TEXT, id, label, comment);
        }

        int height() {
            switch (kind) {
                case GROUP:
                    return GROUP_HEIGHT;
                case ENUM:
                case ENUM2:
                    return ENUM_ROW_HEIGHT;
                default:
                    return SIMPLE_ROW_HEIGHT;
            }
        }
    }

    /**
     * 界面上待保存的值：点「完成」才写回配置，点「取消」丢弃。
     */
    private static final class Pending {

        private String oreDefs;
        private OreCellStyle cellStyle;
        private boolean isEnabled;
        private boolean allowSelfHosting;
        private String serverAddress;
        private String port;
        private boolean useSSL;
        private boolean renderToolTip;
        private boolean unifiedMenuKey;
        private boolean unifiedMenuStyle;
        private ToolboxMenuStyle menuStyle;
        private ToolboxMenuStyle shortStyle;
        private ToolboxMenuStyle longStyle;

        void load() {
            oreDefs = TakoTechConfig.oreDefs == null ? "" : String.join(", ", TakoTechConfig.oreDefs);
            cellStyle = TakoTechConfig.cellStyle == null ? OreCellStyle.Old : TakoTechConfig.cellStyle;
            isEnabled = WebControllerConfig.isEnabled;
            allowSelfHosting = WebControllerConfig.allowSelfHosting;
            serverAddress = WebControllerConfig.defaultServerAddress;
            port = String.valueOf(WebControllerConfig.defaultPort);
            useSSL = WebControllerConfig.useSSL;
            renderToolTip = ToolboxConfig.renderToolTip;
            unifiedMenuKey = ToolboxConfig.unifiedMenuKey;
            unifiedMenuStyle = ToolboxConfig.unifiedMenuStyle;
            menuStyle = ToolboxConfig.menuStyle == null ? ToolboxMenuStyle.TokoUP : ToolboxConfig.menuStyle;
            shortStyle = ToolboxConfig.shortPressMenuStyle == null ? ToolboxMenuStyle.TokoUP
                : ToolboxConfig.shortPressMenuStyle;
            longStyle = ToolboxConfig.longPressMenuStyle == null ? ToolboxMenuStyle.TokoUP
                : ToolboxConfig.longPressMenuStyle;
        }

        void apply() {
            TakoTechConfig.oreDefs = parseOreDefs(oreDefs);
            TakoTechConfig.cellStyle = cellStyle;
            WebControllerConfig.isEnabled = isEnabled;
            WebControllerConfig.allowSelfHosting = allowSelfHosting;
            WebControllerConfig.defaultServerAddress = serverAddress;
            WebControllerConfig.defaultPort = parsePort(port);
            WebControllerConfig.useSSL = useSSL;
            ToolboxConfig.renderToolTip = renderToolTip;
            ToolboxConfig.unifiedMenuKey = unifiedMenuKey;
            ToolboxConfig.unifiedMenuStyle = unifiedMenuStyle;
            ToolboxConfig.menuStyle = menuStyle;
            ToolboxConfig.shortPressMenuStyle = shortStyle;
            ToolboxConfig.longPressMenuStyle = longStyle;
        }

        private static String[] parseOreDefs(String raw) {
            List<String> values = new ArrayList<>();
            for (String part : raw.split(",")) {
                String value = part.trim();
                if (!value.isEmpty()) values.add(value);
            }
            return values.toArray(new String[0]);
        }

        private static int parsePort(String raw) {
            try {
                return MathHelper.clamp_int(Integer.parseInt(raw.trim()), 0, 65535);
            } catch (NumberFormatException e) {
                // 非数字退回默认端口
                return 11451;
            }
        }

        boolean boolOf(String id) {
            switch (id) {
                case "webEnabled":
                    return isEnabled;
                case "allowSelfHosting":
                    return allowSelfHosting;
                case "useSSL":
                    return useSSL;
                case "renderToolTip":
                    return renderToolTip;
                case "unifiedMenuKey":
                    return unifiedMenuKey;
                default:
                    return unifiedMenuStyle;
            }
        }

        void setBool(String id, boolean value) {
            switch (id) {
                case "webEnabled":
                    isEnabled = value;
                    break;
                case "allowSelfHosting":
                    allowSelfHosting = value;
                    break;
                case "useSSL":
                    useSSL = value;
                    break;
                case "renderToolTip":
                    renderToolTip = value;
                    break;
                case "unifiedMenuKey":
                    unifiedMenuKey = value;
                    break;
                default:
                    unifiedMenuStyle = value;
                    break;
            }
        }

        /**
         * 当前样式在按钮中的位置。
         */
        int styleIndexOf(String id) {
            ToolboxMenuStyle style;
            switch (id) {
                case "shortStyle":
                    style = shortStyle;
                    break;
                case "longStyle":
                    style = longStyle;
                    break;
                default:
                    style = menuStyle;
                    break;
            }
            for (int i = 0; i < STYLE_ORDER.length; i++) {
                if (STYLE_ORDER[i] == style) return i;
            }
            return 0;
        }

        int cellStyleIndex() {
            for (int i = 0; i < CELL_STYLE_ORDER.length; i++) {
                if (CELL_STYLE_ORDER[i] == cellStyle) return i;
            }
            return 0;
        }

        void setCellStyleIndex(int index) {
            cellStyle = CELL_STYLE_ORDER[MathHelper.clamp_int(index, 0, CELL_STYLE_ORDER.length - 1)];
        }

        void setStyleIndex(String id, int index) {
            ToolboxMenuStyle style = STYLE_ORDER[MathHelper.clamp_int(index, 0, STYLE_ORDER.length - 1)];
            switch (id) {
                case "shortStyle":
                    shortStyle = style;
                    break;
                case "longStyle":
                    longStyle = style;
                    break;
                default:
                    menuStyle = style;
                    break;
            }
        }

        String textOf(String id) {
            switch (id) {
                case "oreDefs":
                    return oreDefs;
                case "serverAddress":
                    return serverAddress;
                case "port":
                    return port;
                default:
                    return "";
            }
        }

        void setText(String id, String value) {
            switch (id) {
                case "oreDefs":
                    oreDefs = value;
                    break;
                case "serverAddress":
                    serverAddress = value;
                    break;
                case "port":
                    port = value;
                    break;
                default:
                    break;
            }
        }
    }
}
