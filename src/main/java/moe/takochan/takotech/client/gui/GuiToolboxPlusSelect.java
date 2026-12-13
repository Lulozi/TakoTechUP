package moe.takochan.takotech.client.gui;

import static moe.takochan.takotech.common.Reference.NEI_MOD_ID;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;

import org.lwjgl.opengl.GL11;

import codechicken.nei.VisiblityData;
import codechicken.nei.api.INEIGuiHandler;
import codechicken.nei.api.TaggedInventoryArea;
import cpw.mods.fml.common.Optional;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.enums.ToolboxSlot;
import moe.takochan.takotech.client.ToolboxToolSuggestion;
import moe.takochan.takotech.client.gui.container.ContainerToolboxPlusSelect;
import moe.takochan.takotech.client.settings.ToolboxMenuInputState;
import moe.takochan.takotech.common.loader.ItemLoader;
import moe.takochan.takotech.config.ToolboxConfig;
import moe.takochan.takotech.config.ToolboxMenuStyle;
import moe.takochan.takotech.constants.NBTConstants;
import moe.takochan.takotech.network.NetworkHandler;
import moe.takochan.takotech.network.PacketToolboxSelected;
import moe.takochan.takotech.utils.SectorVertexUtils;
import moe.takochan.takotech.utils.ToolboxHelper;

/**
 * 工具箱的工具选择菜单。
 *
 * <p>
 * 三种样式共用开关动画、命中判定与输入语义，只在排布与配色上区分。
 */
@SideOnly(Side.CLIENT)
@Optional.Interface(modid = NEI_MOD_ID, iface = "codechicken.nei.api.INEIGuiHandler")
public class GuiToolboxPlusSelect extends GuiContainer implements INEIGuiHandler {

    // 半径比例，以屏幕短边的一半为基准，取自 GT 原版 RadialMenu
    private static final float RADIUS_IN_RATIO = 0.25F;
    private static final float RADIUS_OUT_RATIO = 0.60F;
    // 开关动画：0.92 倍缩放到 1 倍，140ms 内完成
    private static final float TRANSITION_START_SCALE = 0.92F;
    private static final long TRANSITION_DURATION_NANOS = 140_000_000L;
    // Toko 配色：深灰半透明，悬停金色
    private static final float[] TOKO_SECTOR_COLOR = { 0x33 / 255F, 0x33 / 255F, 0x33 / 255F, 0x80 / 255F };
    private static final float[] TOKO_HOVER_COLOR = { 1F, 0xDD / 255F, 0x60 / 255F, 1F };
    // GT 配色：黑色 40% 透明，悬停灰色
    private static final float[] GT_SECTOR_COLOR = { 0F, 0F, 0F, 0.4F };
    private static final float[] GT_HOVER_COLOR = { 0.25F, 0.25F, 0.25F, 1F };
    // 首个扇区中心角：Toko 正下方，GT 正右方
    private static final double TOKO_FIRST_SECTOR_ANGLE = 90D;
    private static final double GT_FIRST_SECTOR_ANGLE = 0D;
    // Toko 只剩一把工具时的角度（正上方）
    private static final double TOKO_SINGLE_TOOL_ANGLE = 270D;
    // GT 环 8 等分，0° 是取消项
    private static final int GT_SECTOR_COUNT = 8;
    private static final int GT_BOTTOM_SECTOR_INDEX = 2;
    // 正下方扇区，融合样式在此插入工具箱
    private static final double GT_BOTTOM_SECTOR_ANGLE = 90D;
    // 可用工具扇区的呼吸周期
    private static final int SUGGESTION_PULSE_MS = 1600;
    // 图标与红叉尺寸，与 GT 原版一致
    private static final int ICON_SIZE = 18;
    private static final int CROSS_SIZE = 16;
    private static final String GT_DESELECT_LABEL_KEY = "GT5U.gui.text.toolbox.radial.unselect";
    // 空槽红叉，取自 GT
    private static final ResourceLocation CROSS_TEXTURE = new ResourceLocation(
        "takotech",
        "textures/gui/toolbox/cross.png");
    // 空槽剪影：GT 的 toolbox_slot_<工具>.png
    private static final String GT_SLOT_ICON_DIR = "textures/items/toolbox/toolbox_slot_";
    private static final Map<ToolboxSlot, ResourceLocation> SLOT_ICON_CACHE = new HashMap<>();
    private static final Map<String, List<List<float[][]>>> SECTOR_CACHE = new HashMap<>();
    private static final Minecraft MC = Minecraft.getMinecraft();
    private static ItemStack TOOLBOX_ICON;

    // 当前样式的扇区内容
    private final List<MenuOption> options = new ArrayList<>();
    // 关联的容器实例
    private final ContainerToolboxPlusSelect container;
    // 本次菜单的输入会话
    private final ToolboxMenuInputState.Session session;
    private final ToolboxMenuStyle style;
    // 界面出现时刻，用于识别过早松开
    private final long openedAtNanos;
    private long closingStartedAtNanos;
    private boolean closing;
    // 当前悬停的扇区索引
    private int hoveredIndex = -1;
    // 是否正在手持从工具箱分离出来的工具
    private boolean detachedToolbox;
    // 分离工具所在槽位，融合样式要剔除它
    private int activeSlot = -1;
    // 选取工具后，关闭时补一次手部挥动
    private boolean swingOnClose;
    // 准星方块可用的槽位
    private Set<Integer> suggestedSlots = Collections.emptySet();

    public GuiToolboxPlusSelect(ContainerToolboxPlusSelect container) {
        super(container);
        this.container = container;
        session = ToolboxMenuInputState.getActiveSession();
        style = session == null || session.getStyle() == null ? ToolboxMenuStyle.TokoUP : session.getStyle();
        openedAtNanos = System.nanoTime();
    }

    /**
     * 初始化界面并加载扇区内容；界面使用全屏坐标。
     */
    @Override
    public void initGui() {
        this.xSize = this.width;
        this.ySize = this.height;
        super.initGui();

        EntityPlayer player = container.getPlayer();
        ItemStack held = player.inventory.getCurrentItem();
        // 手持物不同步时直接关闭
        if (!ToolboxHelper.isItemToolbox(held)) {
            closeMenu();
            return;
        }
        loadOptions(held);
        // 打开时记录准星方块可用的工具
        suggestedSlots = ToolboxToolSuggestion.current();
    }

    /**
     * 绘制轮盘本体。
     */
    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        // 关闭动画期间不更新悬停
        hoveredIndex = closing ? -1 : findOptionIndexAt(mouseX, mouseY);
        if (options.isEmpty()) return;

        float alpha = getTransitionAlpha();
        if (alpha <= 0.01F) return;

        int centerX = width / 2;
        int centerY = height / 2;
        float radiusIn = getRadiusIn();
        float radiusOut = getRadiusOut();
        float iconRadius = (radiusIn + radiusOut) / 2F;

        GL11.glPushMatrix();
        GL11.glTranslatef(centerX, centerY, 0F);
        GL11.glScalef(getMenuScale(), getMenuScale(), 1F);
        GL11.glTranslatef(-centerX, -centerY, 0F);

        drawSectors(centerX, centerY, radiusIn, radiusOut, alpha);

        for (int i = 0; i < options.size(); i++) {
            drawOptionIcon(i, centerX, centerY, iconRadius, alpha);
        }

        // 文字最后绘制
        for (int i = 0; i < options.size(); i++) {
            drawOptionLabel(i, centerX, centerY, iconRadius, alpha);
        }

        GL11.glColor4f(1F, 1F, 1F, 1F);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glPopMatrix();
    }

    /**
     * 绘制悬停的物品提示。
     */
    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        if (closing || !ToolboxConfig.renderToolTip) return;
        // 淡入结束后再显示提示
        if (getTransitionAlpha() < 0.99F) return;
        if (hoveredIndex < 0 || hoveredIndex >= options.size()) return;

        MenuOption option = options.get(hoveredIndex);
        if (option.kind == OptionKind.TOOL && option.stack != null) {
            // 界面左上角即屏幕原点
            renderToolTip(option.stack, mouseX - guiLeft, mouseY - guiTop);
        } else if (option.kind == OptionKind.TOOLBOX && detachedToolbox) {
            renderToolTip(getToolboxIcon(), mouseX - guiLeft, mouseY - guiTop);
        }
    }

    @Override
    public void drawDefaultBackground() {}

    /**
     * 处理输入：短按菜单由点击决定，长按菜单在松开时按光标位置选取。
     */
    @Override
    public void handleInput() {
        // 关闭动画期间仍需消费输入，避免关闭后误触
        super.handleInput();
        if (closing) return;
        if (session == null || session.isHandled() || !session.isReleased()) return;

        // 再次按下菜单键：松开即关闭
        if (session.shouldCloseOnRelease()) {
            closeMenu();
            return;
        }
        if (!session.shouldSelectOnRelease()) return;

        // 界面打开前就已松开：只关闭不选取
        if (session.getReleasedAtNanos() < openedAtNanos) {
            closeMenu();
            return;
        }

        session.markHandled();
        selectOptionAt(session.getReleaseMouseX(), session.getReleaseMouseY());
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) {
        if (closing) return;
        if (mouseButton == 0) {
            // 左键选取，空白处只关闭
            selectOptionAt(mouseX, mouseY);
        } else if (mouseButton == 1) {
            // 右键等同返回
            closeMenu();
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        if (closing) return;
        if (keyCode == 1 || keyCode == MC.gameSettings.keyBindInventory.getKeyCode()) {
            // ESC 与背包键只关闭
            closeMenu();
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        if (!closing || System.nanoTime() - closingStartedAtNanos < TRANSITION_DURATION_NANOS) return;
        // 界面已被关闭时不重复处理
        if (MC.currentScreen != this) return;

        if (swingOnClose && MC.thePlayer != null) {
            // 补一次手部挥动
            MC.thePlayer.swingItem();
        }
        if (MC.thePlayer != null) {
            // 先关容器再退出界面
            MC.thePlayer.closeScreen();
        }
        MC.displayGuiScreen(null);
    }

    @Override
    public void onGuiClosed() {
        super.onGuiClosed();
        if (session != null) session.markHandled();
    }

    // region NEI
    @Override
    @Optional.Method(modid = NEI_MOD_ID)
    public VisiblityData modifyVisiblity(GuiContainer gui, VisiblityData currentVisibility) {
        // 菜单打开时隐藏 NEI 面板
        currentVisibility.showNEI = false;
        return currentVisibility;
    }

    @Override
    @Optional.Method(modid = NEI_MOD_ID)
    public Iterable<Integer> getItemSpawnSlots(GuiContainer gui, ItemStack item) {
        return null;
    }

    @Override
    @Optional.Method(modid = NEI_MOD_ID)
    public List<TaggedInventoryArea> getInventoryAreas(GuiContainer gui) {
        return null;
    }

    @Override
    @Optional.Method(modid = NEI_MOD_ID)
    public boolean handleDragNDrop(GuiContainer gui, int mousex, int mousey, ItemStack draggedStack, int button) {
        return true;
    }

    @Override
    @Optional.Method(modid = NEI_MOD_ID)
    public boolean hideItemPanelSlot(GuiContainer gui, int x, int y, int w, int h) {
        return true;
    }
    // endregion

    /**
     * 按当前样式构造扇区内容。
     */
    private void loadOptions(ItemStack held) {
        options.clear();
        // 手持物不是工具箱时不留扇区
        if (!ToolboxHelper.isItemToolbox(held)) return;

        ItemStack toolbox = ToolboxHelper.getToolbox(held)
            .orElse(null);
        if (toolbox == null) return;

        detachedToolbox = ToolboxHelper.hasDetachedToolbox(held);
        activeSlot = detachedToolbox ? readActiveSlot(held) : -1;

        switch (style) {
            case Toko:
                // Toko：只列已装工具，分离后才有归还入口
                if (detachedToolbox) options.add(MenuOption.toolbox());
                for (ToolboxSlot slot : ToolboxSlot.TOOL_SLOTS) {
                    ItemStack tool = ToolboxHelper.getStackInSlot(toolbox, slot.getSlotID());
                    if (tool != null) options.add(MenuOption.tool(slot.getSlotID(), tool));
                }
                for (ToolboxSlot slot : ToolboxSlot.GENERIC_SLOTS) {
                    ItemStack tool = ToolboxHelper.getStackInSlot(toolbox, slot.getSlotID());
                    if (tool != null) options.add(MenuOption.tool(slot.getSlotID(), tool));
                }
                break;
            case GregTech:
                loadGregTechOptions(held, toolbox);
                break;
            case TokoUP:
            default:
                loadFusedOptions(held, toolbox);
                break;
        }
    }

    /**
     * GT 样式：取消项 + 7 个标准槽，通用槽里的工具补在末尾。
     */
    private void loadGregTechOptions(ItemStack held, ItemStack toolbox) {
        options.add(MenuOption.unselect());
        for (ToolboxSlot slot : ToolboxSlot.TOOL_SLOTS) {
            options.add(buildSlotOption(held, toolbox, slot));
        }
        for (ToolboxSlot slot : ToolboxSlot.GENERIC_SLOTS) {
            ItemStack tool = ToolboxHelper.getStackInSlot(toolbox, slot.getSlotID());
            if (tool != null) options.add(MenuOption.tool(slot.getSlotID(), tool));
        }
    }

    /**
     * 构造单个槽位的扇区内容。
     *
     * <p>
     * 分离中的工具仍算占用原槽位；空槽带上槽位类型，用于绘制对应的工具剪影。
     */
    private MenuOption buildSlotOption(ItemStack held, ItemStack toolbox, ToolboxSlot slot) {
        ItemStack tool = ToolboxHelper.getStackInSlot(toolbox, slot.getSlotID());
        if (tool == null && detachedToolbox
            && slot.getSlotID() == activeSlot
            && ToolboxHelper.isMetaGeneratedTool(held)) {
            tool = held;
        }
        return tool == null ? MenuOption.empty(slot) : MenuOption.tool(slot.getSlotID(), tool);
    }

    /**
     * 融合样式：闭环 7 扇区，顺序对齐 GT；分离后工具箱插入正下方。
     */
    private void loadFusedOptions(ItemStack held, ItemStack toolbox) {
        List<MenuOption> slots = new ArrayList<>();
        for (ToolboxSlot slot : ToolboxSlot.TOOL_SLOTS) {
            slots.add(buildFusedSlotOption(toolbox, slot));
        }
        for (ToolboxSlot slot : ToolboxSlot.GENERIC_SLOTS) {
            ItemStack tool = ToolboxHelper.getStackInSlot(toolbox, slot.getSlotID());
            if (tool != null) slots.add(MenuOption.tool(slot.getSlotID(), tool));
        }

        if (!detachedToolbox) {
            options.addAll(slots);
            return;
        }

        // 分离工具的原格让给工具箱
        List<MenuOption> compacted = new ArrayList<>(slots.size());
        for (MenuOption option : slots) {
            if (option.slot == activeSlot) continue;
            compacted.add(option);
        }
        int insertAt = Math.min(GT_BOTTOM_SECTOR_INDEX - 1, compacted.size());
        compacted.add(insertAt, MenuOption.toolbox());
        options.addAll(compacted);
    }

    /**
     * 融合样式的单格内容。
     */
    private MenuOption buildFusedSlotOption(ItemStack toolbox, ToolboxSlot slot) {
        ItemStack tool = ToolboxHelper.getStackInSlot(toolbox, slot.getSlotID());
        return tool == null ? MenuOption.empty(slot) : MenuOption.tool(slot.getSlotID(), tool);
    }

    private int readActiveSlot(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        return tag == null ? -1 : tag.getInteger(NBTConstants.TOOLBOX_SLOT);
    }

    private void drawSectors(int centerX, int centerY, float radiusIn, float radiusOut, float alpha) {
        int count = options.size();
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDisable(GL11.GL_TEXTURE_2D);

        List<List<float[][]>> sectors = SECTOR_CACHE.computeIfAbsent(
            cacheKey(count, radiusIn, radiusOut),
            key -> SectorVertexUtils.generateSectorVertex(count, radiusIn, radiusOut, getFirstSectorAngle(count)));
        Tessellator tess = Tessellator.instance;
        tess.startDrawingQuads();
        for (int i = 0; i < count; i++) {
            float[] color = getSectorColor(i);
            float sectorAlpha = color[3] * alpha;
            // 可用工具扇区用悬停色渐灭渐亮，悬停时保持常量
            if (isSuggestedSector(i)) {
                color = getHoverSectorColor();
                sectorAlpha = color[3] * alpha * (i == hoveredIndex ? 1F : getSuggestionPulse());
            }
            tess.setColorRGBA_F(color[0], color[1], color[2], sectorAlpha);

            for (float[][] segment : sectors.get(i)) {
                float[] pos1Out = segment[0];
                float[] pos1In = segment[1];
                float[] pos2In = segment[2];
                float[] pos2Out = segment[3];

                tess.addVertex(centerX + pos1Out[0], centerY + pos1Out[1], zLevel);
                tess.addVertex(centerX + pos1In[0], centerY + pos1In[1], zLevel);
                tess.addVertex(centerX + pos2In[0], centerY + pos2In[1], zLevel);
                tess.addVertex(centerX + pos2Out[0], centerY + pos2Out[1], zLevel);
            }
        }
        tess.draw();

        // 保持混合与贴图状态供后续图标沿用
        GL11.glEnable(GL11.GL_TEXTURE_2D);
    }

    private void drawOptionIcon(int index, int centerX, int centerY, float iconRadius, float alpha) {
        MenuOption option = options.get(index);
        int[] iconPos = getOptionIconPosition(index, centerX, centerY, iconRadius);

        switch (option.kind) {
            case TOOL:
                drawItemIcon(option.stack, iconPos[0], iconPos[1], alpha);
                break;
            case TOOLBOX:
                if (detachedToolbox) drawItemIcon(getToolboxIcon(), iconPos[0], iconPos[1], alpha);
                break;
            case EMPTY:
                // 空槽：工具剪影 + 红叉
                drawEmptySlot(option, iconPos[0], iconPos[1], alpha);
                break;
            case UNSELECT:
            default:
                // 取消项只画文字
                break;
        }
    }

    /**
     * 扇区是否对应准星方块可处理的工具。
     */
    private boolean isSuggestedSector(int index) {
        MenuOption option = options.get(index);
        return option.slot >= 0 && suggestedSlots.contains(option.slot);
    }

    /**
     * 不含悬停判定的高亮扇区颜色。
     */
    private float[] getHoverSectorColor() {
        return style == ToolboxMenuStyle.GregTech ? GT_HOVER_COLOR : TOKO_HOVER_COLOR;
    }

    /**
     * 可用工具扇区的呼吸系数。
     */
    private float getSuggestionPulse() {
        long startedAt = closing ? closingStartedAtNanos : openedAtNanos;
        double elapsed = Math.max(0L, System.nanoTime() - startedAt) / 1.0E6D;
        double phase = elapsed % SUGGESTION_PULSE_MS / (double) SUGGESTION_PULSE_MS * Math.PI * 2D;
        return 0.25F + 0.75F * (float) ((Math.cos(phase) + 1D) / 2D);
    }

    /**
     * 绘制扇区文字：取消项常驻，其余扇区仅悬停时显示名称。
     */
    private void drawOptionLabel(int index, int centerX, int centerY, float iconRadius, float alpha) {
        if (alpha < 0.05F) return;

        MenuOption option = options.get(index);
        boolean unselect = option.kind == OptionKind.UNSELECT;
        String label = unselect ? getDeselectLabel() : getHoverName(index, option);
        if (label == null || label.isEmpty()) return;

        // 取消项贴扇区折行，悬停名称画在轮盘中央
        int wrapWidth = unselect ? getSectorChordWidth(iconRadius) : getCenterLabelWidth();
        List<String> lines = new ArrayList<>();
        for (Object line : MC.fontRenderer.listFormattedStringToWidth(label, wrapWidth)) {
            lines.add(String.valueOf(line));
        }
        if (lines.isEmpty()) return;

        int[] iconPos = getOptionIconPosition(index, centerX, centerY, iconRadius);
        int color = ((int) (alpha * 255F) << 24) | 0xFFFFFF;
        int lineHeight = MC.fontRenderer.FONT_HEIGHT;
        // 取消项按图标居中，悬停名称按圆心居中
        int startY = unselect ? iconPos[1] + (ICON_SIZE - lines.size() * lineHeight) / 2
            : centerY - lines.size() * lineHeight / 2;

        GL11.glPushMatrix();
        GL11.glDisable(GL11.GL_LIGHTING);
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            int lineX = unselect ? iconPos[0] + (ICON_SIZE - MC.fontRenderer.getStringWidth(line)) / 2
                : centerX - MC.fontRenderer.getStringWidth(line) / 2;
            MC.fontRenderer.drawString(line, lineX, startY + i * lineHeight, color);
        }
        GL11.glPopMatrix();
    }

    /**
     * 中央空洞可用的文字宽度。
     */
    private int getCenterLabelWidth() {
        return Math.max(48, (int) (getRadiusIn() * 2F * 0.9F));
    }

    /**
     * 取消项文字。
     */
    private String getDeselectLabel() {
        String label = StatCollector.translateToLocal(GT_DESELECT_LABEL_KEY);
        return label == null || GT_DESELECT_LABEL_KEY.equals(label) ? null : label;
    }

    /**
     * 悬停扇区的名称。
     */
    private String getHoverName(int index, MenuOption option) {
        if (index != hoveredIndex || closing) return null;
        switch (option.kind) {
            case TOOL:
                return option.stack == null ? null : option.stack.getDisplayName();
            case TOOLBOX:
                return detachedToolbox ? getToolboxIcon().getDisplayName() : null;
            default:
                return null;
        }
    }

    /**
     * 图标半径处的扇区弦长，用作标签折行宽度。
     */
    private int getSectorChordWidth(float iconRadius) {
        int count = Math.max(1, options.size());
        return (int) (2F * iconRadius * Math.sin(Math.PI / count));
    }

    /**
     * 计算扇区图标的左上角坐标。
     */
    private int[] getOptionIconPosition(int index, int centerX, int centerY, float iconRadius) {
        double angle = Math.toRadians(getOptionAngle(index));
        return new int[] { (int) Math.round(centerX + iconRadius * Math.cos(angle) - ICON_SIZE / 2D),
            (int) Math.round(centerY + iconRadius * Math.sin(angle) - ICON_SIZE / 2D) };
    }

    /**
     * 单个扇区的中心角度。
     */
    private double getOptionAngle(int index) {
        int count = options.size();
        // Toko 单工具时移到正上方
        if (style == ToolboxMenuStyle.Toko && count == 1 && options.get(0).kind == OptionKind.TOOL) {
            return TOKO_SINGLE_TOOL_ANGLE;
        }
        return getFirstSectorAngle(count) + index * (360D / count);
    }

    /**
     * 绘制 GT 风格空槽：工具剪影 + 红叉。
     */
    private void drawEmptySlot(MenuOption option, int iconX, int iconY, float alpha) {
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

        ResourceLocation silhouette = getSlotSilhouette(option.toolSlot);
        if (silhouette != null) drawTexture(silhouette, iconX, iconY, ICON_SIZE, ICON_SIZE, alpha);

        // 红叉略小居中，露出剪影
        int crossOffset = (ICON_SIZE - CROSS_SIZE) / 2;
        drawTexture(CROSS_TEXTURE, iconX + crossOffset, iconY + crossOffset, CROSS_SIZE, CROSS_SIZE, alpha);
        GL11.glColor4f(1F, 1F, 1F, 1F);
    }

    /**
     * 槽位对应的工具剪影，通用槽没有剪影。
     */
    private ResourceLocation getSlotSilhouette(ToolboxSlot slot) {
        if (slot == null || slot.isGeneric()) return null;
        return SLOT_ICON_CACHE.computeIfAbsent(
            slot,
            key -> new ResourceLocation(
                "gregtech",
                GT_SLOT_ICON_DIR + key.name()
                    .toLowerCase(Locale.ROOT) + ".png"));
    }

    /**
     * 按整张贴图绘制，避免裁切。
     */
    private void drawTexture(ResourceLocation texture, int x, int y, int width, int height, float alpha) {
        MC.getTextureManager()
            .bindTexture(texture);
        GL11.glColor4f(1F, 1F, 1F, alpha);
        Tessellator tess = Tessellator.instance;
        tess.startDrawingQuads();
        tess.addVertexWithUV(x, y + height, zLevel, 0D, 1D);
        tess.addVertexWithUV(x + width, y + height, zLevel, 1D, 1D);
        tess.addVertexWithUV(x + width, y, zLevel, 1D, 0D);
        tess.addVertexWithUV(x, y, zLevel, 0D, 0D);
        tess.draw();
    }

    /**
     * 绘制物品图标；与 GT 一致，直接铺图标贴图。
     */
    private void drawItemIcon(ItemStack stack, int x, int y, float alpha) {
        if (stack == null) return;
        IIcon icon = stack.getIconIndex();
        if (icon == null) {
            drawItemWithRenderer(stack, x, y, alpha);
            return;
        }

        boolean blockTexture = stack.getItem()
            .getSpriteNumber() == 0;
        MC.getTextureManager()
            .bindTexture(blockTexture ? TextureMap.locationBlocksTexture : TextureMap.locationItemsTexture);

        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

        // 半透明投影
        drawIconQuad(icon, x + 1, y + 1, 0F, 0F, 0F, 0.55F * alpha);
        drawIconQuad(icon, x, y, 1F, 1F, 1F, alpha);

        GL11.glColor4f(1F, 1F, 1F, 1F);
    }

    /**
     * 把图标贴图铺到 18×18 平面。
     */
    private void drawIconQuad(IIcon icon, int x, int y, float red, float green, float blue, float alpha) {
        Tessellator tess = Tessellator.instance;
        tess.startDrawingQuads();
        tess.setColorRGBA_F(red, green, blue, alpha);
        tess.addVertexWithUV(x, y + ICON_SIZE, zLevel, icon.getMinU(), icon.getMaxV());
        tess.addVertexWithUV(x + ICON_SIZE, y + ICON_SIZE, zLevel, icon.getMaxU(), icon.getMaxV());
        tess.addVertexWithUV(x + ICON_SIZE, y, zLevel, icon.getMaxU(), icon.getMinV());
        tess.addVertexWithUV(x, y, zLevel, icon.getMinU(), icon.getMinV());
        tess.draw();
    }

    /**
     * 没有图标贴图时的兜底：走物品渲染器。
     */
    private void drawItemWithRenderer(ItemStack stack, int x, int y, float alpha) {
        GL11.glPushMatrix();
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(1F, 1F, 1F, alpha);
        Tessellator.instance.setColorOpaque_F(1F, 1F, 1F);
        RenderHelper.enableGUIStandardItemLighting();
        itemRender.renderItemAndEffectIntoGUI(MC.fontRenderer, MC.getTextureManager(), stack, x, y);
        RenderHelper.disableStandardItemLighting();
        GL11.glPopMatrix();
        GL11.glColor4f(1F, 1F, 1F, 1F);
    }

    private float[] getSectorColor(int index) {
        boolean hovered = index == hoveredIndex;
        if (style == ToolboxMenuStyle.GregTech) return hovered ? GT_HOVER_COLOR : GT_SECTOR_COLOR;
        return hovered ? TOKO_HOVER_COLOR : TOKO_SECTOR_COLOR;
    }

    /**
     * 扇区是否有可选取的内容。
     */
    private boolean isSelectable(MenuOption option) {
        switch (option.kind) {
            case TOOL:
                return option.stack != null;
            case TOOLBOX:
                // 分离后才可归还
                return detachedToolbox;
            case UNSELECT:
                // 取消项始终可点
                return true;
            case EMPTY:
            default:
                return false;
        }
    }

    /**
     * 命中测试：偏移半扇区后取索引。
     */
    private int findOptionIndexAt(int mouseX, int mouseY) {
        int count = options.size();
        if (count == 0) return -1;

        double dx = (mouseX - width / 2D) / getMenuScale();
        double dy = (mouseY - height / 2D) / getMenuScale();
        double distance = Math.sqrt(dx * dx + dy * dy);
        if (distance < getRadiusIn() || distance > getRadiusOut()) return -1;

        double anglePerSector = 360D / count;
        double relative = (Math.toDegrees(Math.atan2(dy, dx)) - getFirstSectorAngle(count) + anglePerSector / 2D)
            % 360D;
        if (relative < 0) relative += 360D;

        int index = (int) (relative / anglePerSector);
        return index >= count ? count - 1 : index;
    }

    /**
     * 选取光标所在扇区，空白或不可选只关闭。
     */
    private void selectOptionAt(int mouseX, int mouseY) {
        int index = findOptionIndexAt(mouseX, mouseY);
        if (index >= 0) {
            MenuOption option = options.get(index);
            // 短按菜单里点空槽保持菜单
            if (option.kind == OptionKind.EMPTY && !isHoldMenu()) return;
            if (isSelectable(option)) {
                NetworkHandler.NETWORK.sendToServer(new PacketToolboxSelected(option.slot));
                swingOnClose = true;
            }
        }
        closeMenu();
    }

    /**
     * 菜单是否为长按语义。
     */
    private boolean isHoldMenu() {
        return session != null && session.isHoldMode();
    }

    private void closeMenu() {
        if (closing) return;
        if (session != null) session.markHandled();
        // 动画期间锁住输入
        closing = true;
        closingStartedAtNanos = System.nanoTime();
    }

    private float getTransitionAlpha() {
        long startedAt = closing ? closingStartedAtNanos : openedAtNanos;
        float elapsed = Math.min(1F, (System.nanoTime() - startedAt) / (float) TRANSITION_DURATION_NANOS);
        float easedElapsed = elapsed * elapsed * (3F - 2F * elapsed);
        return closing ? 1F - easedElapsed : easedElapsed;
    }

    private float getMenuScale() {
        return TRANSITION_START_SCALE + (1F - TRANSITION_START_SCALE) * getTransitionAlpha();
    }

    private float getRadiusIn() {
        return RADIUS_IN_RATIO * Math.min(width, height) / 2F;
    }

    private float getRadiusOut() {
        return RADIUS_OUT_RATIO * Math.min(width, height) / 2F;
    }

    /**
     * 首个扇区中心角；融合样式让 1 号扇区落在正下方。
     */
    private double getFirstSectorAngle(int count) {
        if (style == ToolboxMenuStyle.Toko) return TOKO_FIRST_SECTOR_ANGLE;
        if (style == ToolboxMenuStyle.GregTech) return GT_FIRST_SECTOR_ANGLE;
        return GT_BOTTOM_SECTOR_ANGLE - 360D / Math.max(1, count);
    }

    /**
     * 顶点缓存键：扇区数、半径与起始角。
     */
    private String cacheKey(int count, float radiusIn, float radiusOut) {
        return count + ":"
            + Math.round(radiusIn)
            + ":"
            + Math.round(radiusOut)
            + ":"
            + (int) getFirstSectorAngle(count);
    }

    private static ItemStack getToolboxIcon() {
        // 只构造一次
        if (TOOLBOX_ICON == null) TOOLBOX_ICON = new ItemStack(ItemLoader.ITEM_TOOLBOX_PLUS);
        return TOOLBOX_ICON;
    }

    /**
     * 扇区内容类型。
     */
    private enum OptionKind {
        TOOL,
        TOOLBOX,
        EMPTY,
        UNSELECT
    }

    /**
     * 扇区内容：工具、工具箱、空槽或取消项。
     */
    private static final class MenuOption {

        private final OptionKind kind;
        private final int slot;
        private final ItemStack stack;
        // 空槽所属的工具槽，用于绘制剪影
        private final ToolboxSlot toolSlot;

        private MenuOption(OptionKind kind, int slot, ItemStack stack, ToolboxSlot toolSlot) {
            this.kind = kind;
            this.slot = slot;
            this.stack = stack;
            this.toolSlot = toolSlot;
        }

        private static MenuOption toolbox() {
            return new MenuOption(OptionKind.TOOLBOX, -1, null, null);
        }

        private static MenuOption tool(int slot, ItemStack stack) {
            return new MenuOption(OptionKind.TOOL, slot, stack, null);
        }

        private static MenuOption empty(ToolboxSlot toolSlot) {
            return new MenuOption(OptionKind.EMPTY, toolSlot.getSlotID(), null, toolSlot);
        }

        private static MenuOption unselect() {
            return new MenuOption(OptionKind.UNSELECT, -1, null, null);
        }
    }
}
