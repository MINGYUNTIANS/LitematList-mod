//#if MC == 260102
package com.litematlist.preview;

import com.litematlist.config.Configs;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.render.GuiContext;
import fi.dy.masa.malilib.util.LayerMode;
import fi.dy.masa.malilib.util.StringUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

public class GuiSchematicPreviewFullscreen extends GuiBase {

    private static final int CORNER_PANEL_X = 8;
    // 预览自带的按钮位于左上角，输入面板下移避开
    private static final int CORNER_PANEL_Y = 30;
    private static final int CORNER_LABEL_WIDTH = 34;
    private static final int CORNER_FIELD_WIDTH = 42;
    private static final int CORNER_FIELD_HEIGHT = 16;
    private static final int CORNER_FIELD_GAP = 4;
    private static final int CORNER_ROW_HEIGHT = 22;
    /** 角点坐标绝对值上限（含） */
    private static final int CORNER_LIMIT = 4998;
    private static final String[] AXIS_NAMES = {"x", "y", "z"};

    private static final int LAYER_PANEL_X = 8;
    private static final int LAYER_ROW_HEIGHT = 22;
    private static final int LAYER_LABEL_WIDTH = 34;
    private static final int LAYER_FIELD_WIDTH = 50;
    private static final int LAYER_ADJUST_WIDTH = 16;
    /** 渲染层面板首行 Y：至少位于填充/替换模块下方，避免重叠 */
    private static final int LAYER_PANEL_MIN_TOP = 221;

    private final SchematicPreviewWidget preview;
    private final FillToolController fillTool;
    /** 打开填充工具子界面时暂时保留预览控件，避免 widget 被释放 */
    private boolean internalScreenSwitch;
    @Nullable
    private EditBox[] cornerFields;
    @Nullable
    private BlockPos lastCorner1;
    @Nullable
    private BlockPos lastCorner2;
    private boolean syncingCornerFields;
    @Nullable
    private EditBox layerField1;
    @Nullable
    private EditBox layerField2;
    private boolean syncingLayerFields;

    public GuiSchematicPreviewFullscreen(Screen parent, SchematicPreviewWidget preview) {
        setParent(parent);
        this.preview = preview;
        this.fillTool = new FillToolController(this, preview);
    }

    @Override
    public void initGui() {
        super.initGui();
        this.internalScreenSwitch = false;
        addWidget(preview);
        preview.setFullScreen(true);
        initCornerPanel();
        initLayerPanel();
    }

    private static Component textOf(String value) {
        return Component.literal(value);
    }

    private void initCornerPanel() {
        this.cornerFields = new EditBox[6];
        for (int corner = 0; corner < 2; corner++) {
            int rowY = cornerRowY(corner);
            for (int axis = 0; axis < 3; axis++) {
                int fieldX = CORNER_PANEL_X + CORNER_LABEL_WIDTH
                        + axis * (CORNER_FIELD_WIDTH + CORNER_FIELD_GAP);
                EditBox field = new EditBox(this.font, fieldX, rowY,
                        CORNER_FIELD_WIDTH, CORNER_FIELD_HEIGHT, textOf(AXIS_NAMES[axis]));
                field.setMaxLength(16);
                final int fieldCorner = corner + 1;
                field.setResponder(text -> {
                    if (!this.syncingCornerFields) {
                        applyCornerFromFields(fieldCorner);
                    }
                });
                this.cornerFields[corner * 3 + axis] = field;
                this.addRenderableWidget(field);
            }
        }
        // 不再自动聚焦角点输入框：否则进入 3D 预览后 ESC 只会让输入框失焦，
        // 玩家必须按两次 ESC 才能退出。需要输入坐标时点击输入框即可。
    }

    private void initLayerPanel() {
        this.layerField1 = new EditBox(this.font, 0, 0, LAYER_FIELD_WIDTH, CORNER_FIELD_HEIGHT, textOf("0"));
        this.layerField1.setMaxLength(16);
        this.layerField1.setResponder(text -> {
            if (!this.syncingLayerFields) {
                applyLayerFieldValue(this.layerField1, this.preview.getLocalLayerMode() == LayerMode.LAYER_RANGE);
            }
        });
        this.layerField2 = new EditBox(this.font, 0, 0, LAYER_FIELD_WIDTH, CORNER_FIELD_HEIGHT, textOf("0"));
        this.layerField2.setMaxLength(16);
        this.layerField2.setResponder(text -> {
            if (!this.syncingLayerFields) {
                applyLayerFieldValue(this.layerField2, false);
            }
        });
        this.addRenderableWidget(this.layerField1);
        this.addRenderableWidget(this.layerField2);
    }

    private static int cornerRowY(int corner) {
        return CORNER_PANEL_Y + 4 + corner * CORNER_ROW_HEIGHT;
    }

    private void applyCornerFromFields(int corner) {
        if (this.cornerFields == null) {
            return;
        }
        int base = (corner - 1) * 3;
        int[] values = new int[3];
        for (int axis = 0; axis < 3; axis++) {
            EditBox field = this.cornerFields[base + axis];
            if (field == null) {
                return;
            }
            int value;
            try {
                value = Integer.parseInt(field.getValue().trim());
            } catch (NumberFormatException e) {
                return;
            }
            if (value < -CORNER_LIMIT || value > CORNER_LIMIT) {
                return;
            }
            values[axis] = value;
        }
        this.preview.setSelectionCornerFromSchematic(corner,
                new BlockPos(values[0], values[1], values[2]));
    }

    private void syncCornerFields() {
        if (this.cornerFields == null) {
            return;
        }
        BlockPos corner1 = this.preview.getSelectionCornerFile(1);
        BlockPos corner2 = this.preview.getSelectionCornerFile(2);
        if (!Objects.equals(corner1, this.lastCorner1)) {
            this.lastCorner1 = corner1;
            if (!isCornerRowFocused(0)) {
                setCornerRowText(0, corner1);
            }
        }
        if (!Objects.equals(corner2, this.lastCorner2)) {
            this.lastCorner2 = corner2;
            if (!isCornerRowFocused(1)) {
                setCornerRowText(1, corner2);
            }
        }
    }

    private void setCornerRowText(int corner, @Nullable BlockPos pos) {
        if (this.cornerFields == null) {
            return;
        }
        int base = corner * 3;
        int[] values = pos == null ? null : new int[]{pos.getX(), pos.getY(), pos.getZ()};
        this.syncingCornerFields = true;
        try {
            for (int axis = 0; axis < 3; axis++) {
                EditBox field = this.cornerFields[base + axis];
                if (field != null) {
                    field.setValue(values == null ? "" : String.valueOf(values[axis]));
                }
            }
        } finally {
            this.syncingCornerFields = false;
        }
    }

    private boolean isCornerRowFocused(int corner) {
        if (this.cornerFields == null) {
            return false;
        }
        for (int axis = 0; axis < 3; axis++) {
            EditBox field = this.cornerFields[corner * 3 + axis];
            if (field != null && field.isFocused()) {
                return true;
            }
        }
        return false;
    }

    private int getFocusedCornerRow() {
        for (int corner = 0; corner < 2; corner++) {
            if (isCornerRowFocused(corner)) {
                return corner;
            }
        }
        return -1;
    }

    private String selectionDimensionsText() {
        BlockPos corner1 = this.preview.getSelectionCornerFile(1);
        BlockPos corner2 = this.preview.getSelectionCornerFile(2);
        if (corner1 == null || corner2 == null) {
            return tr("litematlist.preview.selection.size", "-", "-", "-");
        }
        int dx = Math.abs(corner1.getX() - corner2.getX()) + 1;
        int dy = Math.abs(corner1.getY() - corner2.getY()) + 1;
        int dz = Math.abs(corner1.getZ() - corner2.getZ()) + 1;
        return tr("litematlist.preview.selection.size", dx, dy, dz);
    }

    private void renderCornerPanel(PreviewOverlay26 overlay, GuiContext ctx, int mouseX, int mouseY,
                                   float partialTicks) {
        if (this.cornerFields == null) {
            return;
        }
        if (!this.preview.isSelectionUiVisible()) {
            if (getFocusedCornerRow() >= 0) {
                this.setFocused((net.minecraft.client.gui.components.events.GuiEventListener) null);
            }
            return;
        }
        syncCornerFields();
        int fieldsWidth = 3 * CORNER_FIELD_WIDTH + 2 * CORNER_FIELD_GAP;
        int panelWidth = CORNER_LABEL_WIDTH + fieldsWidth + 16;
        int panelHeight = 2 * CORNER_ROW_HEIGHT + 38;
        int panelLeft = CORNER_PANEL_X - 4;
        int panelTop = CORNER_PANEL_Y - 4;
        overlay.fill(panelLeft, panelTop, panelLeft + panelWidth, panelTop + panelHeight, 0xB0000000);
        overlay.fill(panelLeft, panelTop, panelLeft + panelWidth, panelTop + 1, 0xFF55FFFF);
        int row1Y = cornerRowY(0);
        int row2Y = cornerRowY(1);
        overlay.text(tr("litematlist.preview.corner.1"), CORNER_PANEL_X, row1Y + 4, 0xFFFF5555, false);
        overlay.text(tr("litematlist.preview.corner.2"), CORNER_PANEL_X, row2Y + 4, 0xFF5555FF, false);
        for (EditBox field : this.cornerFields) {
            if (field != null) {
                field.extractWidgetRenderState(ctx, mouseX, mouseY, partialTicks);
            }
        }
        overlay.text(selectionDimensionsText(), CORNER_PANEL_X, row2Y + 20, 0xFFAAAAAA, false);
        overlay.text(tr("litematlist.preview.corner.hint"), CORNER_PANEL_X, row2Y + 30, 0xFFAAAAAA, false);
    }

    /** 使用本模组自己的语言键，避免不同 malilib 版本翻译格式差异 */
    private static String tr(String key, Object... args) {
        return net.minecraft.client.resources.language.I18n.get(key, args);
    }

    private static String layerModeNameKey(LayerMode mode) {
        return switch (mode) {
            case SINGLE_LAYER -> "litematlist.preview.layer.single";
            case LAYER_RANGE -> "litematlist.preview.layer.range";
            case ALL_BELOW -> "litematlist.preview.layer.below";
            case ALL_ABOVE -> "litematlist.preview.layer.above";
            default -> "litematlist.preview.layer.all";
        };
    }

    private String layerModeText() {
        LayerMode mode = this.preview.getLocalLayerMode();
        return tr("litematlist.preview.layer.mode", tr(layerModeNameKey(mode)));
    }

    private String layerAxisText() {
        return tr("litematlist.preview.layer.axis", this.preview.getLocalLayerAxis().name());
    }

    private int layerValueRows() {
        LayerMode mode = this.preview.getLocalLayerMode();
        if (mode == LayerMode.ALL) {
            return 0;
        }
        return mode == LayerMode.LAYER_RANGE ? 2 : 1;
    }

    private int layerPanelRows() {
        return 1 + layerValueRows();
    }

    private int layerPanelTop() {
        int maxHeight = 3 * LAYER_ROW_HEIGHT + 8;
        int preferred = (this.height - maxHeight) / 2 - 5;
        int top = Math.max(preferred, LAYER_PANEL_MIN_TOP);
        // 左下角方块信息面板高度固定 50、底部留 14px；范围模式面板底部与其保持 8px 间距
        int blockInfoTop = this.height - 64;
        int maxTop = blockInfoTop - maxHeight - 8;
        if (maxTop > 0) {
            top = Math.min(top, maxTop);
        }
        return Math.max(0, top);
    }

    /** 渲染层面板固定紧贴屏幕左侧 */
    private int layerPanelX() {
        return LAYER_PANEL_X;
    }

    private int layerRowY(int row) {
        return layerPanelTop() + 4 + row * LAYER_ROW_HEIGHT;
    }

    private int layerPanelWidth() {
        int modeWidth = this.font.width(layerModeText()) + 12;
        int axisWidth = this.font.width(layerAxisText()) + 12;
        int valueWidth = LAYER_LABEL_WIDTH + LAYER_FIELD_WIDTH + 2 + LAYER_ADJUST_WIDTH;
        int rowWidth = this.preview.getLocalLayerMode() == LayerMode.ALL
                ? modeWidth : modeWidth + 2 + axisWidth;
        return Math.max(40, Math.max(rowWidth, valueWidth)) + 12;
    }

    private int layerButtonWidth(String text) {
        return this.font.width(text) + 12;
    }

    @Nullable
    private LayerMode layerValueMode() {
        LayerMode mode = this.preview.getLocalLayerMode();
        return mode == LayerMode.ALL ? null : mode;
    }

    private String layerValueLabel(int row) {
        LayerMode mode = this.preview.getLocalLayerMode();
        String key;
        if (mode == LayerMode.LAYER_RANGE) {
            key = row == 0 ? "litematlist.preview.layer.max"
                    : "litematlist.preview.layer.min";
        } else {
            key = "litematlist.preview.layer.value";
        }
        return tr(key) + ":";
    }

    private void applyLayerFieldValue(EditBox field, boolean isMax) {
        int value;
        try {
            value = Integer.parseInt(field.getValue().trim());
        } catch (NumberFormatException e) {
            return;
        }
        this.preview.setLocalLayerValue(isMax, value);
    }

    private void syncLayerFields() {
        if (this.layerField1 == null || this.layerField2 == null) {
            return;
        }
        if (!this.preview.isLayerPanelVisible() || !this.preview.isLocalSchematic()
                || layerValueMode() == null) {
            if (isLayerFieldFocused()) {
                this.setFocused((net.minecraft.client.gui.components.events.GuiEventListener) null);
            }
            return;
        }
        boolean range = this.preview.getLocalLayerMode() == LayerMode.LAYER_RANGE;
        this.syncingLayerFields = true;
        try {
            String primary = String.valueOf(this.preview.getLocalLayerValue(range));
            if (!this.layerField1.isFocused() && !this.layerField1.getValue().equals(primary)) {
                this.layerField1.setValue(primary);
            }
            String secondary = String.valueOf(this.preview.getLocalLayerValue(false));
            if (!this.layerField2.isFocused() && !this.layerField2.getValue().equals(secondary)) {
                this.layerField2.setValue(secondary);
            }
        } finally {
            this.syncingLayerFields = false;
        }
    }

    private boolean isLayerFieldFocused() {
        return (this.layerField1 != null && this.layerField1.isFocused())
                || (this.layerField2 != null && this.layerField2.isFocused());
    }

    private void renderLayerPanel(PreviewOverlay26 overlay, GuiContext ctx, int mouseX, int mouseY,
                                  float partialTicks) {
        if (this.layerField1 == null || this.layerField2 == null) {
            return;
        }
        if (!this.preview.isLayerPanelVisible() || !this.preview.isLocalSchematic()) {
            if (isLayerFieldFocused()) {
                this.setFocused((net.minecraft.client.gui.components.events.GuiEventListener) null);
            }
            return;
        }
        syncLayerFields();
        LayerMode mode = this.preview.getLocalLayerMode();
        int panelX = layerPanelX();
        int panelLeft = panelX - 4;
        int panelTop = layerPanelTop() - 4;
        int panelWidth = layerPanelWidth();
        int panelHeight = layerPanelRows() * LAYER_ROW_HEIGHT + 8;
        overlay.fill(panelLeft, panelTop, panelLeft + panelWidth, panelTop + panelHeight, 0xB0000000);
        overlay.fill(panelLeft, panelTop, panelLeft + panelWidth, panelTop + 1, 0xFF55FFFF);

        String modeText = layerModeText();
        int modeX = panelX;
        int modeY = layerRowY(0);
        drawTextButton(overlay, modeX, modeY, layerButtonWidth(modeText), CORNER_FIELD_HEIGHT,
                modeText, isInside(mouseX, mouseY, modeX, modeY, layerButtonWidth(modeText), CORNER_FIELD_HEIGHT));

        if (mode == LayerMode.ALL) {
            return;
        }
        String axisText = layerAxisText();
        int axisWidth = layerButtonWidth(axisText);
        int axisX = panelX + layerButtonWidth(modeText) + 2;
        int axisY = modeY;
        drawTextButton(overlay, axisX, axisY, axisWidth, CORNER_FIELD_HEIGHT,
                axisText, isInside(mouseX, mouseY, axisX, axisY, axisWidth, CORNER_FIELD_HEIGHT));

        boolean range = mode == LayerMode.LAYER_RANGE;
        int valueX = panelX + LAYER_LABEL_WIDTH;
        for (int row = 0; row < layerValueRows(); row++) {
            int rowY = layerRowY(1 + row);
            overlay.text(layerValueLabel(row), panelX, rowY + 4, 0xFFDDDDDD, false);
            EditBox field = row == 0 ? this.layerField1 : this.layerField2;
            if (field == null) {
                continue;
            }
            field.setX(valueX);
            field.setY(rowY);
            field.setWidth(LAYER_FIELD_WIDTH);
            field.extractWidgetRenderState(ctx, mouseX, mouseY, partialTicks);
            int adjustX = valueX + LAYER_FIELD_WIDTH + 2;
            boolean hovered = isInside(mouseX, mouseY, adjustX, rowY, LAYER_ADJUST_WIDTH, CORNER_FIELD_HEIGHT);
            drawTextButton(overlay, adjustX, rowY, LAYER_ADJUST_WIDTH, CORNER_FIELD_HEIGHT,
                    "±", hovered);
        }
        if (!range && this.layerField2.isFocused()) {
            this.setFocused((net.minecraft.client.gui.components.events.GuiEventListener) null);
        }
    }

    private void drawTextButton(PreviewOverlay26 overlay, int x, int y, int width, int height,
                                String text, boolean hovered) {
        overlay.fill(x, y, x + width, y + height, hovered ? 0xFF8B8B8B : 0xFF6E6E6E);
        overlay.fill(x, y, x + width, y + 1, 0xFF000000);
        overlay.fill(x, y + height - 1, x + width, y + height, 0xFF000000);
        overlay.fill(x, y, x + 1, y + height, 0xFF000000);
        overlay.fill(x + width - 1, y, x + width, y + height, 0xFF000000);
        overlay.text(text, x + (width - this.font.width(text)) / 2, y + 4, 0xFFFFFFFF, false);
    }

    private static boolean isInside(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    @Override
    protected void drawContents(GuiContext ctx, int mouseX, int mouseY, float partialTicks) {
        preview.renderPreviewAndOverlay(ctx, 0, 0, width, height);
        if (Configs.Generic.SHOW_ESC_HINT.getBooleanValue()) {
            Minecraft client = Minecraft.getInstance();
            String text = tr("litematlist.preview.exit_hint");
            int textWidth = client.font.width(text);
            int screenWidth = client.getWindow().getGuiScaledWidth();
            int x = (screenWidth - textWidth) / 2;
            int y = 8;
            ctx.fill(x - 4, y - 2, x + textWidth + 4, y + 12, 0x80000000);
            ctx.text(client.font, text, x, y, 0xFFFFFFFF, false);
        }
        PreviewOverlay26 overlay = new PreviewOverlay26(ctx);
        renderCornerPanel(overlay, ctx, mouseX, mouseY, partialTicks);
        renderLayerPanel(overlay, ctx, mouseX, mouseY, partialTicks);
        this.fillTool.render(overlay, mouseX, mouseY);
        preview.renderButtonTooltip(ctx);
    }

    @Override
    public boolean onMouseClicked(MouseButtonEvent event, boolean isDrag) {
        if (this.fillTool.onMouseClickedAt(event.x(), event.y(), event.button())) {
            return true;
        }
        if (handleLayerPanelClick(event)) {
            return true;
        }
        if (handleCornerPanelClick(event)) {
            return true;
        }
        this.setFocused((net.minecraft.client.gui.components.events.GuiEventListener) null);
        return super.onMouseClicked(event, isDrag);
    }

    private boolean handleCornerPanelClick(MouseButtonEvent event) {
        if (!this.preview.isSelectionUiVisible() || this.cornerFields == null) {
            return false;
        }
        for (EditBox field : this.cornerFields) {
            if (field != null && field.isMouseOver(event.x(), event.y())) {
                this.setFocused((net.minecraft.client.gui.components.events.GuiEventListener) field);
                field.setFocused(true);
                field.mouseClicked(event, false);
                return true;
            }
        }
        return false;
    }

    private boolean handleLayerPanelClick(MouseButtonEvent event) {
        if (this.layerField1 == null || this.layerField2 == null
                || !this.preview.isLayerPanelVisible() || !this.preview.isLocalSchematic()) {
            return false;
        }
        double mouseX = event.x();
        double mouseY = event.y();
        int button = event.button();
        LayerMode mode = this.preview.getLocalLayerMode();
        String modeText = layerModeText();
        int panelX = layerPanelX();
        int modeY = layerRowY(0);
        if (isInside(mouseX, mouseY, panelX, modeY, layerButtonWidth(modeText), CORNER_FIELD_HEIGHT)) {
            this.setFocused((net.minecraft.client.gui.components.events.GuiEventListener) null);
            this.preview.cycleLocalLayerMode(button != 1);
            syncLayerFields();
            return true;
        }
        if (mode == LayerMode.ALL) {
            return false;
        }
        String axisText = layerAxisText();
        int axisWidth = layerButtonWidth(axisText);
        int axisX = panelX + layerButtonWidth(modeText) + 2;
        int axisY = modeY;
        if (isInside(mouseX, mouseY, axisX, axisY, axisWidth, CORNER_FIELD_HEIGHT)) {
            this.setFocused((net.minecraft.client.gui.components.events.GuiEventListener) null);
            this.preview.cycleLocalLayerAxis(button != 1);
            syncLayerFields();
            return true;
        }
        boolean range = mode == LayerMode.LAYER_RANGE;
        int valueX = panelX + LAYER_LABEL_WIDTH;
        for (int row = 0; row < layerValueRows(); row++) {
            int rowY = layerRowY(1 + row);
            EditBox field = row == 0 ? this.layerField1 : this.layerField2;
            if (field == null) {
                continue;
            }
            if (field.isMouseOver(mouseX, mouseY)) {
                this.setFocused((net.minecraft.client.gui.components.events.GuiEventListener) field);
                field.setFocused(true);
                field.mouseClicked(event, false);
                return true;
            }
            int adjustX = valueX + LAYER_FIELD_WIDTH + 2;
            if (isInside(mouseX, mouseY, adjustX, rowY, LAYER_ADJUST_WIDTH, CORNER_FIELD_HEIGHT)) {
                this.setFocused((net.minecraft.client.gui.components.events.GuiEventListener) null);
                int delta = button == 1 ? -1 : 1;
                Minecraft client = Minecraft.getInstance();
                if (client.hasShiftDown()) {
                    delta *= 16;
                }
                if (client.hasControlDown()) {
                    delta *= 64;
                }
                boolean isMax = range && row == 0;
                this.preview.adjustLocalLayerValue(isMax, delta);
                syncLayerFields();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int escapeKey = PreviewKeyCodes.ESCAPE;
        int enterKey = PreviewKeyCodes.ENTER;
        if (this.fillTool.onKeyPressed(event.key())) {
            return true;
        }
        if (this.preview.isSelectionUiVisible()) {
            int focusedRow = getFocusedCornerRow();
            if (event.key() == enterKey && focusedRow >= 0) {
                applyCornerFromFields(focusedRow + 1);
                return true;
            }
            if (event.key() == escapeKey && focusedRow >= 0) {
                this.setFocused((net.minecraft.client.gui.components.events.GuiEventListener) null);
                return true;
            }
        }
        if (this.preview.isLayerPanelVisible() && this.preview.isLocalSchematic() && isLayerFieldFocused()) {
            if (event.key() == escapeKey) {
                this.setFocused((net.minecraft.client.gui.components.events.GuiEventListener) null);
                return true;
            }
        }
        if (event.key() == escapeKey) {
            // MaLib 的 ESC 处理会直接 setScreen(parent)，绕过 onClose()；
            // 这里统一接管，确保填充/替换的修改在退出前弹出保存确认。
            if (this.fillTool.requestClose()) {
                return true;
            }
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        if (this.fillTool.requestClose()) {
            return;
        }
        mc.setScreen(getParent());
    }

    /** 保存/放弃修改后正式关闭预览界面（同时释放预览渲染资源） */
    public void closeToParent() {
        this.internalScreenSwitch = false;
        preview.setFullScreen(false);
        preview.removed();
        mc.setScreen(getParent());
    }

    /** 标记即将临时切换到填充工具子界面，保留预览控件状态 */
    public void beginInternalScreenSwitch() {
        this.internalScreenSwitch = true;
    }

    @Override
    public void removed() {
        this.setFocused((net.minecraft.client.gui.components.events.GuiEventListener) null);
        if (this.internalScreenSwitch) {
            // 临时打开方块选择/配置界面，保留预览控件及其渲染资源
            return;
        }
        preview.setFullScreen(false);
        preview.removed();
    }
}
//#elseif MC == 260200
package com.litematlist.preview;

import com.litematlist.config.Configs;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.render.GuiContext;
import fi.dy.masa.malilib.util.LayerMode;
import fi.dy.masa.malilib.util.StringUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

public class GuiSchematicPreviewFullscreen extends GuiBase {

    private static final int CORNER_PANEL_X = 8;
    // 预览自带的按钮位于左上角，输入面板下移避开
    private static final int CORNER_PANEL_Y = 30;
    private static final int CORNER_LABEL_WIDTH = 34;
    private static final int CORNER_FIELD_WIDTH = 42;
    private static final int CORNER_FIELD_HEIGHT = 16;
    private static final int CORNER_FIELD_GAP = 4;
    private static final int CORNER_ROW_HEIGHT = 22;
    /** 角点坐标绝对值上限（含） */
    private static final int CORNER_LIMIT = 4998;
    private static final String[] AXIS_NAMES = {"x", "y", "z"};

    private static final int LAYER_PANEL_X = 8;
    private static final int LAYER_ROW_HEIGHT = 22;
    private static final int LAYER_LABEL_WIDTH = 34;
    private static final int LAYER_FIELD_WIDTH = 50;
    private static final int LAYER_ADJUST_WIDTH = 16;
    /** 渲染层面板首行 Y：至少位于填充/替换模块下方，避免重叠 */
    private static final int LAYER_PANEL_MIN_TOP = 221;

    private final SchematicPreviewWidget preview;
    private final FillToolController fillTool;
    /** 打开填充工具子界面时暂时保留预览控件，避免 widget 被释放 */
    private boolean internalScreenSwitch;
    @Nullable
    private EditBox[] cornerFields;
    @Nullable
    private BlockPos lastCorner1;
    @Nullable
    private BlockPos lastCorner2;
    private boolean syncingCornerFields;
    @Nullable
    private EditBox layerField1;
    @Nullable
    private EditBox layerField2;
    private boolean syncingLayerFields;

    public GuiSchematicPreviewFullscreen(Screen parent, SchematicPreviewWidget preview) {
        setParent(parent);
        this.preview = preview;
        this.fillTool = new FillToolController(this, preview);
    }

    @Override
    public void initGui() {
        super.initGui();
        this.internalScreenSwitch = false;
        addWidget(preview);
        preview.setFullScreen(true);
        initCornerPanel();
        initLayerPanel();
    }

    private static Component textOf(String value) {
        return Component.literal(value);
    }

    private void initCornerPanel() {
        this.cornerFields = new EditBox[6];
        for (int corner = 0; corner < 2; corner++) {
            int rowY = cornerRowY(corner);
            for (int axis = 0; axis < 3; axis++) {
                int fieldX = CORNER_PANEL_X + CORNER_LABEL_WIDTH
                        + axis * (CORNER_FIELD_WIDTH + CORNER_FIELD_GAP);
                EditBox field = new EditBox(this.font, fieldX, rowY,
                        CORNER_FIELD_WIDTH, CORNER_FIELD_HEIGHT, textOf(AXIS_NAMES[axis]));
                field.setMaxLength(16);
                final int fieldCorner = corner + 1;
                field.setResponder(text -> {
                    if (!this.syncingCornerFields) {
                        applyCornerFromFields(fieldCorner);
                    }
                });
                this.cornerFields[corner * 3 + axis] = field;
                this.addRenderableWidget(field);
            }
        }
        // 不再自动聚焦角点输入框：否则进入 3D 预览后 ESC 只会让输入框失焦，
        // 玩家必须按两次 ESC 才能退出。需要输入坐标时点击输入框即可。
    }

    private void initLayerPanel() {
        this.layerField1 = new EditBox(this.font, 0, 0, LAYER_FIELD_WIDTH, CORNER_FIELD_HEIGHT, textOf("0"));
        this.layerField1.setMaxLength(16);
        this.layerField1.setResponder(text -> {
            if (!this.syncingLayerFields) {
                applyLayerFieldValue(this.layerField1, this.preview.getLocalLayerMode() == LayerMode.LAYER_RANGE);
            }
        });
        this.layerField2 = new EditBox(this.font, 0, 0, LAYER_FIELD_WIDTH, CORNER_FIELD_HEIGHT, textOf("0"));
        this.layerField2.setMaxLength(16);
        this.layerField2.setResponder(text -> {
            if (!this.syncingLayerFields) {
                applyLayerFieldValue(this.layerField2, false);
            }
        });
        this.addRenderableWidget(this.layerField1);
        this.addRenderableWidget(this.layerField2);
    }

    private static int cornerRowY(int corner) {
        return CORNER_PANEL_Y + 4 + corner * CORNER_ROW_HEIGHT;
    }

    private void applyCornerFromFields(int corner) {
        if (this.cornerFields == null) {
            return;
        }
        int base = (corner - 1) * 3;
        int[] values = new int[3];
        for (int axis = 0; axis < 3; axis++) {
            EditBox field = this.cornerFields[base + axis];
            if (field == null) {
                return;
            }
            int value;
            try {
                value = Integer.parseInt(field.getValue().trim());
            } catch (NumberFormatException e) {
                return;
            }
            if (value < -CORNER_LIMIT || value > CORNER_LIMIT) {
                return;
            }
            values[axis] = value;
        }
        this.preview.setSelectionCornerFromSchematic(corner,
                new BlockPos(values[0], values[1], values[2]));
    }

    private void syncCornerFields() {
        if (this.cornerFields == null) {
            return;
        }
        BlockPos corner1 = this.preview.getSelectionCornerFile(1);
        BlockPos corner2 = this.preview.getSelectionCornerFile(2);
        if (!Objects.equals(corner1, this.lastCorner1)) {
            this.lastCorner1 = corner1;
            if (!isCornerRowFocused(0)) {
                setCornerRowText(0, corner1);
            }
        }
        if (!Objects.equals(corner2, this.lastCorner2)) {
            this.lastCorner2 = corner2;
            if (!isCornerRowFocused(1)) {
                setCornerRowText(1, corner2);
            }
        }
    }

    private void setCornerRowText(int corner, @Nullable BlockPos pos) {
        if (this.cornerFields == null) {
            return;
        }
        int base = corner * 3;
        int[] values = pos == null ? null : new int[]{pos.getX(), pos.getY(), pos.getZ()};
        this.syncingCornerFields = true;
        try {
            for (int axis = 0; axis < 3; axis++) {
                EditBox field = this.cornerFields[base + axis];
                if (field != null) {
                    field.setValue(values == null ? "" : String.valueOf(values[axis]));
                }
            }
        } finally {
            this.syncingCornerFields = false;
        }
    }

    private boolean isCornerRowFocused(int corner) {
        if (this.cornerFields == null) {
            return false;
        }
        for (int axis = 0; axis < 3; axis++) {
            EditBox field = this.cornerFields[corner * 3 + axis];
            if (field != null && field.isFocused()) {
                return true;
            }
        }
        return false;
    }

    private int getFocusedCornerRow() {
        for (int corner = 0; corner < 2; corner++) {
            if (isCornerRowFocused(corner)) {
                return corner;
            }
        }
        return -1;
    }

    private String selectionDimensionsText() {
        BlockPos corner1 = this.preview.getSelectionCornerFile(1);
        BlockPos corner2 = this.preview.getSelectionCornerFile(2);
        if (corner1 == null || corner2 == null) {
            return tr("litematlist.preview.selection.size", "-", "-", "-");
        }
        int dx = Math.abs(corner1.getX() - corner2.getX()) + 1;
        int dy = Math.abs(corner1.getY() - corner2.getY()) + 1;
        int dz = Math.abs(corner1.getZ() - corner2.getZ()) + 1;
        return tr("litematlist.preview.selection.size", dx, dy, dz);
    }

    private void renderCornerPanel(PreviewOverlay26 overlay, GuiContext ctx, int mouseX, int mouseY,
                                   float partialTicks) {
        if (this.cornerFields == null) {
            return;
        }
        if (!this.preview.isSelectionUiVisible()) {
            if (getFocusedCornerRow() >= 0) {
                this.setFocused((net.minecraft.client.gui.components.events.GuiEventListener) null);
            }
            return;
        }
        syncCornerFields();
        int fieldsWidth = 3 * CORNER_FIELD_WIDTH + 2 * CORNER_FIELD_GAP;
        int panelWidth = CORNER_LABEL_WIDTH + fieldsWidth + 16;
        int panelHeight = 2 * CORNER_ROW_HEIGHT + 38;
        int panelLeft = CORNER_PANEL_X - 4;
        int panelTop = CORNER_PANEL_Y - 4;
        overlay.fill(panelLeft, panelTop, panelLeft + panelWidth, panelTop + panelHeight, 0xB0000000);
        overlay.fill(panelLeft, panelTop, panelLeft + panelWidth, panelTop + 1, 0xFF55FFFF);
        int row1Y = cornerRowY(0);
        int row2Y = cornerRowY(1);
        overlay.text(tr("litematlist.preview.corner.1"), CORNER_PANEL_X, row1Y + 4, 0xFFFF5555, false);
        overlay.text(tr("litematlist.preview.corner.2"), CORNER_PANEL_X, row2Y + 4, 0xFF5555FF, false);
        for (EditBox field : this.cornerFields) {
            if (field != null) {
                field.extractWidgetRenderState(ctx, mouseX, mouseY, partialTicks);
            }
        }
        overlay.text(selectionDimensionsText(), CORNER_PANEL_X, row2Y + 20, 0xFFAAAAAA, false);
        overlay.text(tr("litematlist.preview.corner.hint"), CORNER_PANEL_X, row2Y + 30, 0xFFAAAAAA, false);
    }

    /** 使用本模组自己的语言键，避免不同 malilib 版本翻译格式差异 */
    private static String tr(String key, Object... args) {
        return net.minecraft.client.resources.language.I18n.get(key, args);
    }

    private static String layerModeNameKey(LayerMode mode) {
        return switch (mode) {
            case SINGLE_LAYER -> "litematlist.preview.layer.single";
            case LAYER_RANGE -> "litematlist.preview.layer.range";
            case ALL_BELOW -> "litematlist.preview.layer.below";
            case ALL_ABOVE -> "litematlist.preview.layer.above";
            default -> "litematlist.preview.layer.all";
        };
    }

    private String layerModeText() {
        LayerMode mode = this.preview.getLocalLayerMode();
        return tr("litematlist.preview.layer.mode", tr(layerModeNameKey(mode)));
    }

    private String layerAxisText() {
        return tr("litematlist.preview.layer.axis", this.preview.getLocalLayerAxis().name());
    }

    private int layerValueRows() {
        LayerMode mode = this.preview.getLocalLayerMode();
        if (mode == LayerMode.ALL) {
            return 0;
        }
        return mode == LayerMode.LAYER_RANGE ? 2 : 1;
    }

    private int layerPanelRows() {
        return 1 + layerValueRows();
    }

    private int layerPanelTop() {
        int maxHeight = 3 * LAYER_ROW_HEIGHT + 8;
        int preferred = (this.height - maxHeight) / 2 - 5;
        int top = Math.max(preferred, LAYER_PANEL_MIN_TOP);
        // 左下角方块信息面板高度固定 50、底部留 14px；范围模式面板底部与其保持 8px 间距
        int blockInfoTop = this.height - 64;
        int maxTop = blockInfoTop - maxHeight - 8;
        if (maxTop > 0) {
            top = Math.min(top, maxTop);
        }
        return Math.max(0, top);
    }

    /** 渲染层面板固定紧贴屏幕左侧 */
    private int layerPanelX() {
        return LAYER_PANEL_X;
    }

    private int layerRowY(int row) {
        return layerPanelTop() + 4 + row * LAYER_ROW_HEIGHT;
    }

    private int layerPanelWidth() {
        int modeWidth = this.font.width(layerModeText()) + 12;
        int axisWidth = this.font.width(layerAxisText()) + 12;
        int valueWidth = LAYER_LABEL_WIDTH + LAYER_FIELD_WIDTH + 2 + LAYER_ADJUST_WIDTH;
        int rowWidth = this.preview.getLocalLayerMode() == LayerMode.ALL
                ? modeWidth : modeWidth + 2 + axisWidth;
        return Math.max(40, Math.max(rowWidth, valueWidth)) + 12;
    }

    private int layerButtonWidth(String text) {
        return this.font.width(text) + 12;
    }

    @Nullable
    private LayerMode layerValueMode() {
        LayerMode mode = this.preview.getLocalLayerMode();
        return mode == LayerMode.ALL ? null : mode;
    }

    private String layerValueLabel(int row) {
        LayerMode mode = this.preview.getLocalLayerMode();
        String key;
        if (mode == LayerMode.LAYER_RANGE) {
            key = row == 0 ? "litematlist.preview.layer.max"
                    : "litematlist.preview.layer.min";
        } else {
            key = "litematlist.preview.layer.value";
        }
        return tr(key) + ":";
    }

    private void applyLayerFieldValue(EditBox field, boolean isMax) {
        int value;
        try {
            value = Integer.parseInt(field.getValue().trim());
        } catch (NumberFormatException e) {
            return;
        }
        this.preview.setLocalLayerValue(isMax, value);
    }

    private void syncLayerFields() {
        if (this.layerField1 == null || this.layerField2 == null) {
            return;
        }
        if (!this.preview.isLayerPanelVisible() || !this.preview.isLocalSchematic()
                || layerValueMode() == null) {
            if (isLayerFieldFocused()) {
                this.setFocused((net.minecraft.client.gui.components.events.GuiEventListener) null);
            }
            return;
        }
        boolean range = this.preview.getLocalLayerMode() == LayerMode.LAYER_RANGE;
        this.syncingLayerFields = true;
        try {
            String primary = String.valueOf(this.preview.getLocalLayerValue(range));
            if (!this.layerField1.isFocused() && !this.layerField1.getValue().equals(primary)) {
                this.layerField1.setValue(primary);
            }
            String secondary = String.valueOf(this.preview.getLocalLayerValue(false));
            if (!this.layerField2.isFocused() && !this.layerField2.getValue().equals(secondary)) {
                this.layerField2.setValue(secondary);
            }
        } finally {
            this.syncingLayerFields = false;
        }
    }

    private boolean isLayerFieldFocused() {
        return (this.layerField1 != null && this.layerField1.isFocused())
                || (this.layerField2 != null && this.layerField2.isFocused());
    }

    private void renderLayerPanel(PreviewOverlay26 overlay, GuiContext ctx, int mouseX, int mouseY,
                                  float partialTicks) {
        if (this.layerField1 == null || this.layerField2 == null) {
            return;
        }
        if (!this.preview.isLayerPanelVisible() || !this.preview.isLocalSchematic()) {
            if (isLayerFieldFocused()) {
                this.setFocused((net.minecraft.client.gui.components.events.GuiEventListener) null);
            }
            return;
        }
        syncLayerFields();
        LayerMode mode = this.preview.getLocalLayerMode();
        int panelX = layerPanelX();
        int panelLeft = panelX - 4;
        int panelTop = layerPanelTop() - 4;
        int panelWidth = layerPanelWidth();
        int panelHeight = layerPanelRows() * LAYER_ROW_HEIGHT + 8;
        overlay.fill(panelLeft, panelTop, panelLeft + panelWidth, panelTop + panelHeight, 0xB0000000);
        overlay.fill(panelLeft, panelTop, panelLeft + panelWidth, panelTop + 1, 0xFF55FFFF);

        String modeText = layerModeText();
        int modeX = panelX;
        int modeY = layerRowY(0);
        drawTextButton(overlay, modeX, modeY, layerButtonWidth(modeText), CORNER_FIELD_HEIGHT,
                modeText, isInside(mouseX, mouseY, modeX, modeY, layerButtonWidth(modeText), CORNER_FIELD_HEIGHT));

        if (mode == LayerMode.ALL) {
            return;
        }
        String axisText = layerAxisText();
        int axisWidth = layerButtonWidth(axisText);
        int axisX = panelX + layerButtonWidth(modeText) + 2;
        int axisY = modeY;
        drawTextButton(overlay, axisX, axisY, axisWidth, CORNER_FIELD_HEIGHT,
                axisText, isInside(mouseX, mouseY, axisX, axisY, axisWidth, CORNER_FIELD_HEIGHT));

        boolean range = mode == LayerMode.LAYER_RANGE;
        int valueX = panelX + LAYER_LABEL_WIDTH;
        for (int row = 0; row < layerValueRows(); row++) {
            int rowY = layerRowY(1 + row);
            overlay.text(layerValueLabel(row), panelX, rowY + 4, 0xFFDDDDDD, false);
            EditBox field = row == 0 ? this.layerField1 : this.layerField2;
            if (field == null) {
                continue;
            }
            field.setX(valueX);
            field.setY(rowY);
            field.setWidth(LAYER_FIELD_WIDTH);
            field.extractWidgetRenderState(ctx, mouseX, mouseY, partialTicks);
            int adjustX = valueX + LAYER_FIELD_WIDTH + 2;
            boolean hovered = isInside(mouseX, mouseY, adjustX, rowY, LAYER_ADJUST_WIDTH, CORNER_FIELD_HEIGHT);
            drawTextButton(overlay, adjustX, rowY, LAYER_ADJUST_WIDTH, CORNER_FIELD_HEIGHT,
                    "±", hovered);
        }
        if (!range && this.layerField2.isFocused()) {
            this.setFocused((net.minecraft.client.gui.components.events.GuiEventListener) null);
        }
    }

    private void drawTextButton(PreviewOverlay26 overlay, int x, int y, int width, int height,
                                String text, boolean hovered) {
        overlay.fill(x, y, x + width, y + height, hovered ? 0xFF8B8B8B : 0xFF6E6E6E);
        overlay.fill(x, y, x + width, y + 1, 0xFF000000);
        overlay.fill(x, y + height - 1, x + width, y + height, 0xFF000000);
        overlay.fill(x, y, x + 1, y + height, 0xFF000000);
        overlay.fill(x + width - 1, y, x + width, y + height, 0xFF000000);
        overlay.text(text, x + (width - this.font.width(text)) / 2, y + 4, 0xFFFFFFFF, false);
    }

    private static boolean isInside(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    @Override
    protected void drawContents(GuiContext ctx, int mouseX, int mouseY, float partialTicks) {
        preview.renderPreviewAndOverlay(ctx, 0, 0, width, height);
        if (Configs.Generic.SHOW_ESC_HINT.getBooleanValue()) {
            Minecraft client = Minecraft.getInstance();
            String text = tr("litematlist.preview.exit_hint");
            int textWidth = client.font.width(text);
            int screenWidth = client.getWindow().getGuiScaledWidth();
            int x = (screenWidth - textWidth) / 2;
            int y = 8;
            ctx.fill(x - 4, y - 2, x + textWidth + 4, y + 12, 0x80000000);
            ctx.text(client.font, text, x, y, 0xFFFFFFFF, false);
        }
        PreviewOverlay26 overlay = new PreviewOverlay26(ctx);
        renderCornerPanel(overlay, ctx, mouseX, mouseY, partialTicks);
        renderLayerPanel(overlay, ctx, mouseX, mouseY, partialTicks);
        this.fillTool.render(overlay, mouseX, mouseY);
        preview.renderButtonTooltip(ctx);
    }

    @Override
    public boolean onMouseClicked(MouseButtonEvent event, boolean isDrag) {
        if (this.fillTool.onMouseClickedAt(event.x(), event.y(), event.button())) {
            return true;
        }
        if (handleLayerPanelClick(event)) {
            return true;
        }
        if (handleCornerPanelClick(event)) {
            return true;
        }
        this.setFocused((net.minecraft.client.gui.components.events.GuiEventListener) null);
        return super.onMouseClicked(event, isDrag);
    }

    private boolean handleCornerPanelClick(MouseButtonEvent event) {
        if (!this.preview.isSelectionUiVisible() || this.cornerFields == null) {
            return false;
        }
        for (EditBox field : this.cornerFields) {
            if (field != null && field.isMouseOver(event.x(), event.y())) {
                this.setFocused((net.minecraft.client.gui.components.events.GuiEventListener) field);
                field.setFocused(true);
                field.mouseClicked(event, false);
                return true;
            }
        }
        return false;
    }

    private boolean handleLayerPanelClick(MouseButtonEvent event) {
        if (this.layerField1 == null || this.layerField2 == null
                || !this.preview.isLayerPanelVisible() || !this.preview.isLocalSchematic()) {
            return false;
        }
        double mouseX = event.x();
        double mouseY = event.y();
        int button = event.button();
        LayerMode mode = this.preview.getLocalLayerMode();
        String modeText = layerModeText();
        int panelX = layerPanelX();
        int modeY = layerRowY(0);
        if (isInside(mouseX, mouseY, panelX, modeY, layerButtonWidth(modeText), CORNER_FIELD_HEIGHT)) {
            this.setFocused((net.minecraft.client.gui.components.events.GuiEventListener) null);
            this.preview.cycleLocalLayerMode(button != 1);
            syncLayerFields();
            return true;
        }
        if (mode == LayerMode.ALL) {
            return false;
        }
        String axisText = layerAxisText();
        int axisWidth = layerButtonWidth(axisText);
        int axisX = panelX + layerButtonWidth(modeText) + 2;
        int axisY = modeY;
        if (isInside(mouseX, mouseY, axisX, axisY, axisWidth, CORNER_FIELD_HEIGHT)) {
            this.setFocused((net.minecraft.client.gui.components.events.GuiEventListener) null);
            this.preview.cycleLocalLayerAxis(button != 1);
            syncLayerFields();
            return true;
        }
        boolean range = mode == LayerMode.LAYER_RANGE;
        int valueX = panelX + LAYER_LABEL_WIDTH;
        for (int row = 0; row < layerValueRows(); row++) {
            int rowY = layerRowY(1 + row);
            EditBox field = row == 0 ? this.layerField1 : this.layerField2;
            if (field == null) {
                continue;
            }
            if (field.isMouseOver(mouseX, mouseY)) {
                this.setFocused((net.minecraft.client.gui.components.events.GuiEventListener) field);
                field.setFocused(true);
                field.mouseClicked(event, false);
                return true;
            }
            int adjustX = valueX + LAYER_FIELD_WIDTH + 2;
            if (isInside(mouseX, mouseY, adjustX, rowY, LAYER_ADJUST_WIDTH, CORNER_FIELD_HEIGHT)) {
                this.setFocused((net.minecraft.client.gui.components.events.GuiEventListener) null);
                int delta = button == 1 ? -1 : 1;
                Minecraft client = Minecraft.getInstance();
                if (client.hasShiftDown()) {
                    delta *= 16;
                }
                if (client.hasControlDown()) {
                    delta *= 64;
                }
                boolean isMax = range && row == 0;
                this.preview.adjustLocalLayerValue(isMax, delta);
                syncLayerFields();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int escapeKey = PreviewKeyCodes.ESCAPE;
        int enterKey = PreviewKeyCodes.ENTER;
        if (this.fillTool.onKeyPressed(event.key())) {
            return true;
        }
        if (this.preview.isSelectionUiVisible()) {
            int focusedRow = getFocusedCornerRow();
            if (event.key() == enterKey && focusedRow >= 0) {
                applyCornerFromFields(focusedRow + 1);
                return true;
            }
            if (event.key() == escapeKey && focusedRow >= 0) {
                this.setFocused((net.minecraft.client.gui.components.events.GuiEventListener) null);
                return true;
            }
        }
        if (this.preview.isLayerPanelVisible() && this.preview.isLocalSchematic() && isLayerFieldFocused()) {
            if (event.key() == escapeKey) {
                this.setFocused((net.minecraft.client.gui.components.events.GuiEventListener) null);
                return true;
            }
        }
        if (event.key() == escapeKey) {
            // MaLib 的 ESC 处理会直接 setScreen(parent)，绕过 onClose()；
            // 这里统一接管，确保填充/替换的修改在退出前弹出保存确认。
            if (this.fillTool.requestClose()) {
                return true;
            }
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        if (this.fillTool.requestClose()) {
            return;
        }
        mc.gui.setScreen(getParent());
    }

    /** 保存/放弃修改后正式关闭预览界面（同时释放预览渲染资源） */
    public void closeToParent() {
        this.internalScreenSwitch = false;
        preview.setFullScreen(false);
        preview.removed();
        mc.gui.setScreen(getParent());
    }

    /** 标记即将临时切换到填充工具子界面，保留预览控件状态 */
    public void beginInternalScreenSwitch() {
        this.internalScreenSwitch = true;
    }

    @Override
    public void removed() {
        this.setFocused((net.minecraft.client.gui.components.events.GuiEventListener) null);
        if (this.internalScreenSwitch) {
            // 临时打开方块选择/配置界面，保留预览控件及其渲染资源
            return;
        }
        preview.setFullScreen(false);
        preview.removed();
    }
}
//#else
package com.litematlist.preview;

import com.litematlist.config.Configs;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.render.GuiContext;
import fi.dy.masa.malilib.util.LayerMode;
import fi.dy.masa.malilib.util.StringUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.sdl.SDLMouse;

import java.util.Objects;

public class GuiSchematicPreviewFullscreen extends GuiBase {

    private static final int CORNER_PANEL_X = 8;
    // 预览自带的按钮位于左上角，输入面板下移避开
    private static final int CORNER_PANEL_Y = 30;
    private static final int CORNER_LABEL_WIDTH = 34;
    private static final int CORNER_FIELD_WIDTH = 42;
    private static final int CORNER_FIELD_HEIGHT = 16;
    private static final int CORNER_FIELD_GAP = 4;
    private static final int CORNER_ROW_HEIGHT = 22;
    /** 角点坐标绝对值上限（含） */
    private static final int CORNER_LIMIT = 4998;
    private static final String[] AXIS_NAMES = {"x", "y", "z"};

    private static final int LAYER_PANEL_X = 8;
    private static final int LAYER_ROW_HEIGHT = 22;
    private static final int LAYER_LABEL_WIDTH = 34;
    private static final int LAYER_FIELD_WIDTH = 50;
    private static final int LAYER_ADJUST_WIDTH = 16;
    /** 渲染层面板首行 Y：至少位于填充/替换模块下方，避免重叠 */
    private static final int LAYER_PANEL_MIN_TOP = 221;

    private final SchematicPreviewWidget preview;
    private final FillToolController fillTool;
    /** 打开填充工具子界面时暂时保留预览控件，避免 widget 被释放 */
    private boolean internalScreenSwitch;
    @Nullable
    private EditBox[] cornerFields;
    @Nullable
    private BlockPos lastCorner1;
    @Nullable
    private BlockPos lastCorner2;
    private boolean syncingCornerFields;
    @Nullable
    private EditBox layerField1;
    @Nullable
    private EditBox layerField2;
    private boolean syncingLayerFields;

    public GuiSchematicPreviewFullscreen(Screen parent, SchematicPreviewWidget preview) {
        setParent(parent);
        this.preview = preview;
        this.fillTool = new FillToolController(this, preview);
    }

    @Override
    public void initGui() {
        super.initGui();
        this.internalScreenSwitch = false;
        addWidget(preview);
        preview.setFullScreen(true);
        initCornerPanel();
        initLayerPanel();
    }

    private static Component textOf(String value) {
        return Component.literal(value);
    }

    private void initCornerPanel() {
        this.cornerFields = new EditBox[6];
        for (int corner = 0; corner < 2; corner++) {
            int rowY = cornerRowY(corner);
            for (int axis = 0; axis < 3; axis++) {
                int fieldX = CORNER_PANEL_X + CORNER_LABEL_WIDTH
                        + axis * (CORNER_FIELD_WIDTH + CORNER_FIELD_GAP);
                EditBox field = new EditBox(this.font, fieldX, rowY,
                        CORNER_FIELD_WIDTH, CORNER_FIELD_HEIGHT, textOf(AXIS_NAMES[axis]));
                field.setMaxLength(16);
                final int fieldCorner = corner + 1;
                field.setResponder(text -> {
                    if (!this.syncingCornerFields) {
                        applyCornerFromFields(fieldCorner);
                    }
                });
                this.cornerFields[corner * 3 + axis] = field;
                this.addRenderableWidget(field);
            }
        }
        // 不再自动聚焦角点输入框：否则进入 3D 预览后 ESC 只会让输入框失焦，
        // 玩家必须按两次 ESC 才能退出。需要输入坐标时点击输入框即可。
    }

    private void initLayerPanel() {
        this.layerField1 = new EditBox(this.font, 0, 0, LAYER_FIELD_WIDTH, CORNER_FIELD_HEIGHT, textOf("0"));
        this.layerField1.setMaxLength(16);
        this.layerField1.setResponder(text -> {
            if (!this.syncingLayerFields) {
                applyLayerFieldValue(this.layerField1, this.preview.getLocalLayerMode() == LayerMode.LAYER_RANGE);
            }
        });
        this.layerField2 = new EditBox(this.font, 0, 0, LAYER_FIELD_WIDTH, CORNER_FIELD_HEIGHT, textOf("0"));
        this.layerField2.setMaxLength(16);
        this.layerField2.setResponder(text -> {
            if (!this.syncingLayerFields) {
                applyLayerFieldValue(this.layerField2, false);
            }
        });
        this.addRenderableWidget(this.layerField1);
        this.addRenderableWidget(this.layerField2);
    }

    private static int cornerRowY(int corner) {
        return CORNER_PANEL_Y + 4 + corner * CORNER_ROW_HEIGHT;
    }

    private void applyCornerFromFields(int corner) {
        if (this.cornerFields == null) {
            return;
        }
        int base = (corner - 1) * 3;
        int[] values = new int[3];
        for (int axis = 0; axis < 3; axis++) {
            EditBox field = this.cornerFields[base + axis];
            if (field == null) {
                return;
            }
            int value;
            try {
                value = Integer.parseInt(field.getValue().trim());
            } catch (NumberFormatException e) {
                return;
            }
            if (value < -CORNER_LIMIT || value > CORNER_LIMIT) {
                return;
            }
            values[axis] = value;
        }
        this.preview.setSelectionCornerFromSchematic(corner,
                new BlockPos(values[0], values[1], values[2]));
    }

    private void syncCornerFields() {
        if (this.cornerFields == null) {
            return;
        }
        BlockPos corner1 = this.preview.getSelectionCornerFile(1);
        BlockPos corner2 = this.preview.getSelectionCornerFile(2);
        if (!Objects.equals(corner1, this.lastCorner1)) {
            this.lastCorner1 = corner1;
            if (!isCornerRowFocused(0)) {
                setCornerRowText(0, corner1);
            }
        }
        if (!Objects.equals(corner2, this.lastCorner2)) {
            this.lastCorner2 = corner2;
            if (!isCornerRowFocused(1)) {
                setCornerRowText(1, corner2);
            }
        }
    }

    private void setCornerRowText(int corner, @Nullable BlockPos pos) {
        if (this.cornerFields == null) {
            return;
        }
        int base = corner * 3;
        int[] values = pos == null ? null : new int[]{pos.getX(), pos.getY(), pos.getZ()};
        this.syncingCornerFields = true;
        try {
            for (int axis = 0; axis < 3; axis++) {
                EditBox field = this.cornerFields[base + axis];
                if (field != null) {
                    field.setValue(values == null ? "" : String.valueOf(values[axis]));
                }
            }
        } finally {
            this.syncingCornerFields = false;
        }
    }

    private boolean isCornerRowFocused(int corner) {
        if (this.cornerFields == null) {
            return false;
        }
        for (int axis = 0; axis < 3; axis++) {
            EditBox field = this.cornerFields[corner * 3 + axis];
            if (field != null && field.isFocused()) {
                return true;
            }
        }
        return false;
    }

    private int getFocusedCornerRow() {
        for (int corner = 0; corner < 2; corner++) {
            if (isCornerRowFocused(corner)) {
                return corner;
            }
        }
        return -1;
    }

    private String selectionDimensionsText() {
        BlockPos corner1 = this.preview.getSelectionCornerFile(1);
        BlockPos corner2 = this.preview.getSelectionCornerFile(2);
        if (corner1 == null || corner2 == null) {
            return tr("litematlist.preview.selection.size", "-", "-", "-");
        }
        int dx = Math.abs(corner1.getX() - corner2.getX()) + 1;
        int dy = Math.abs(corner1.getY() - corner2.getY()) + 1;
        int dz = Math.abs(corner1.getZ() - corner2.getZ()) + 1;
        return tr("litematlist.preview.selection.size", dx, dy, dz);
    }

    private void renderCornerPanel(PreviewOverlay26 overlay, GuiContext ctx, int mouseX, int mouseY,
                                   float partialTicks) {
        if (this.cornerFields == null) {
            return;
        }
        if (!this.preview.isSelectionUiVisible()) {
            if (getFocusedCornerRow() >= 0) {
                this.setFocused((net.minecraft.client.gui.components.events.GuiEventListener) null);
            }
            return;
        }
        syncCornerFields();
        int fieldsWidth = 3 * CORNER_FIELD_WIDTH + 2 * CORNER_FIELD_GAP;
        int panelWidth = CORNER_LABEL_WIDTH + fieldsWidth + 16;
        int panelHeight = 2 * CORNER_ROW_HEIGHT + 38;
        int panelLeft = CORNER_PANEL_X - 4;
        int panelTop = CORNER_PANEL_Y - 4;
        overlay.fill(panelLeft, panelTop, panelLeft + panelWidth, panelTop + panelHeight, 0xB0000000);
        overlay.fill(panelLeft, panelTop, panelLeft + panelWidth, panelTop + 1, 0xFF55FFFF);
        int row1Y = cornerRowY(0);
        int row2Y = cornerRowY(1);
        overlay.text(tr("litematlist.preview.corner.1"), CORNER_PANEL_X, row1Y + 4, 0xFFFF5555, false);
        overlay.text(tr("litematlist.preview.corner.2"), CORNER_PANEL_X, row2Y + 4, 0xFF5555FF, false);
        for (EditBox field : this.cornerFields) {
            if (field != null) {
                field.extractWidgetRenderState(ctx, mouseX, mouseY, partialTicks);
            }
        }
        overlay.text(selectionDimensionsText(), CORNER_PANEL_X, row2Y + 20, 0xFFAAAAAA, false);
        overlay.text(tr("litematlist.preview.corner.hint"), CORNER_PANEL_X, row2Y + 30, 0xFFAAAAAA, false);
    }

    /** 使用本模组自己的语言键，避免不同 malilib 版本翻译格式差异 */
    private static String tr(String key, Object... args) {
        return net.minecraft.client.resources.language.I18n.get(key, args);
    }

    private static String layerModeNameKey(LayerMode mode) {
        return switch (mode) {
            case SINGLE_LAYER -> "litematlist.preview.layer.single";
            case LAYER_RANGE -> "litematlist.preview.layer.range";
            case ALL_BELOW -> "litematlist.preview.layer.below";
            case ALL_ABOVE -> "litematlist.preview.layer.above";
            default -> "litematlist.preview.layer.all";
        };
    }

    private String layerModeText() {
        LayerMode mode = this.preview.getLocalLayerMode();
        return tr("litematlist.preview.layer.mode", tr(layerModeNameKey(mode)));
    }

    private String layerAxisText() {
        return tr("litematlist.preview.layer.axis", this.preview.getLocalLayerAxis().name());
    }

    private int layerValueRows() {
        LayerMode mode = this.preview.getLocalLayerMode();
        if (mode == LayerMode.ALL) {
            return 0;
        }
        return mode == LayerMode.LAYER_RANGE ? 2 : 1;
    }

    private int layerPanelRows() {
        return 1 + layerValueRows();
    }

    private int layerPanelTop() {
        int maxHeight = 3 * LAYER_ROW_HEIGHT + 8;
        int preferred = (this.height - maxHeight) / 2 - 5;
        int top = Math.max(preferred, LAYER_PANEL_MIN_TOP);
        // 左下角方块信息面板高度固定 50、底部留 14px；范围模式面板底部与其保持 8px 间距
        int blockInfoTop = this.height - 64;
        int maxTop = blockInfoTop - maxHeight - 8;
        if (maxTop > 0) {
            top = Math.min(top, maxTop);
        }
        return Math.max(0, top);
    }

    /** 渲染层面板固定紧贴屏幕左侧 */
    private int layerPanelX() {
        return LAYER_PANEL_X;
    }

    private int layerRowY(int row) {
        return layerPanelTop() + 4 + row * LAYER_ROW_HEIGHT;
    }

    private int layerPanelWidth() {
        int modeWidth = this.font.width(layerModeText()) + 12;
        int axisWidth = this.font.width(layerAxisText()) + 12;
        int valueWidth = LAYER_LABEL_WIDTH + LAYER_FIELD_WIDTH + 2 + LAYER_ADJUST_WIDTH;
        int rowWidth = this.preview.getLocalLayerMode() == LayerMode.ALL
                ? modeWidth : modeWidth + 2 + axisWidth;
        return Math.max(40, Math.max(rowWidth, valueWidth)) + 12;
    }

    private int layerButtonWidth(String text) {
        return this.font.width(text) + 12;
    }

    @Nullable
    private LayerMode layerValueMode() {
        LayerMode mode = this.preview.getLocalLayerMode();
        return mode == LayerMode.ALL ? null : mode;
    }

    private String layerValueLabel(int row) {
        LayerMode mode = this.preview.getLocalLayerMode();
        String key;
        if (mode == LayerMode.LAYER_RANGE) {
            key = row == 0 ? "litematlist.preview.layer.max"
                    : "litematlist.preview.layer.min";
        } else {
            key = "litematlist.preview.layer.value";
        }
        return tr(key) + ":";
    }

    private void applyLayerFieldValue(EditBox field, boolean isMax) {
        int value;
        try {
            value = Integer.parseInt(field.getValue().trim());
        } catch (NumberFormatException e) {
            return;
        }
        this.preview.setLocalLayerValue(isMax, value);
    }

    private void syncLayerFields() {
        if (this.layerField1 == null || this.layerField2 == null) {
            return;
        }
        if (!this.preview.isLayerPanelVisible() || !this.preview.isLocalSchematic()
                || layerValueMode() == null) {
            if (isLayerFieldFocused()) {
                this.setFocused((net.minecraft.client.gui.components.events.GuiEventListener) null);
            }
            return;
        }
        boolean range = this.preview.getLocalLayerMode() == LayerMode.LAYER_RANGE;
        this.syncingLayerFields = true;
        try {
            String primary = String.valueOf(this.preview.getLocalLayerValue(range));
            if (!this.layerField1.isFocused() && !this.layerField1.getValue().equals(primary)) {
                this.layerField1.setValue(primary);
            }
            String secondary = String.valueOf(this.preview.getLocalLayerValue(false));
            if (!this.layerField2.isFocused() && !this.layerField2.getValue().equals(secondary)) {
                this.layerField2.setValue(secondary);
            }
        } finally {
            this.syncingLayerFields = false;
        }
    }

    private boolean isLayerFieldFocused() {
        return (this.layerField1 != null && this.layerField1.isFocused())
                || (this.layerField2 != null && this.layerField2.isFocused());
    }

    private void renderLayerPanel(PreviewOverlay26 overlay, GuiContext ctx, int mouseX, int mouseY,
                                  float partialTicks) {
        if (this.layerField1 == null || this.layerField2 == null) {
            return;
        }
        if (!this.preview.isLayerPanelVisible() || !this.preview.isLocalSchematic()) {
            if (isLayerFieldFocused()) {
                this.setFocused((net.minecraft.client.gui.components.events.GuiEventListener) null);
            }
            return;
        }
        syncLayerFields();
        LayerMode mode = this.preview.getLocalLayerMode();
        int panelX = layerPanelX();
        int panelLeft = panelX - 4;
        int panelTop = layerPanelTop() - 4;
        int panelWidth = layerPanelWidth();
        int panelHeight = layerPanelRows() * LAYER_ROW_HEIGHT + 8;
        overlay.fill(panelLeft, panelTop, panelLeft + panelWidth, panelTop + panelHeight, 0xB0000000);
        overlay.fill(panelLeft, panelTop, panelLeft + panelWidth, panelTop + 1, 0xFF55FFFF);

        String modeText = layerModeText();
        int modeX = panelX;
        int modeY = layerRowY(0);
        drawTextButton(overlay, modeX, modeY, layerButtonWidth(modeText), CORNER_FIELD_HEIGHT,
                modeText, isInside(mouseX, mouseY, modeX, modeY, layerButtonWidth(modeText), CORNER_FIELD_HEIGHT));

        if (mode == LayerMode.ALL) {
            return;
        }
        String axisText = layerAxisText();
        int axisWidth = layerButtonWidth(axisText);
        int axisX = panelX + layerButtonWidth(modeText) + 2;
        int axisY = modeY;
        drawTextButton(overlay, axisX, axisY, axisWidth, CORNER_FIELD_HEIGHT,
                axisText, isInside(mouseX, mouseY, axisX, axisY, axisWidth, CORNER_FIELD_HEIGHT));

        boolean range = mode == LayerMode.LAYER_RANGE;
        int valueX = panelX + LAYER_LABEL_WIDTH;
        for (int row = 0; row < layerValueRows(); row++) {
            int rowY = layerRowY(1 + row);
            overlay.text(layerValueLabel(row), panelX, rowY + 4, 0xFFDDDDDD, false);
            EditBox field = row == 0 ? this.layerField1 : this.layerField2;
            if (field == null) {
                continue;
            }
            field.setX(valueX);
            field.setY(rowY);
            field.setWidth(LAYER_FIELD_WIDTH);
            field.extractWidgetRenderState(ctx, mouseX, mouseY, partialTicks);
            int adjustX = valueX + LAYER_FIELD_WIDTH + 2;
            boolean hovered = isInside(mouseX, mouseY, adjustX, rowY, LAYER_ADJUST_WIDTH, CORNER_FIELD_HEIGHT);
            drawTextButton(overlay, adjustX, rowY, LAYER_ADJUST_WIDTH, CORNER_FIELD_HEIGHT,
                    "±", hovered);
        }
        if (!range && this.layerField2.isFocused()) {
            this.setFocused((net.minecraft.client.gui.components.events.GuiEventListener) null);
        }
    }

    private void drawTextButton(PreviewOverlay26 overlay, int x, int y, int width, int height,
                                String text, boolean hovered) {
        overlay.fill(x, y, x + width, y + height, hovered ? 0xFF8B8B8B : 0xFF6E6E6E);
        overlay.fill(x, y, x + width, y + 1, 0xFF000000);
        overlay.fill(x, y + height - 1, x + width, y + height, 0xFF000000);
        overlay.fill(x, y, x + 1, y + height, 0xFF000000);
        overlay.fill(x + width - 1, y, x + width, y + height, 0xFF000000);
        overlay.text(text, x + (width - this.font.width(text)) / 2, y + 4, 0xFFFFFFFF, false);
    }

    private static boolean isInside(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    @Override
    protected void drawContents(GuiContext ctx, int mouseX, int mouseY, float partialTicks) {
        preview.renderPreviewAndOverlay(ctx, 0, 0, width, height);
        if (Configs.Generic.SHOW_ESC_HINT.getBooleanValue()) {
            Minecraft client = Minecraft.getInstance();
            String text = tr("litematlist.preview.exit_hint");
            int textWidth = client.font.width(text);
            int screenWidth = client.getWindow().getGuiScaledWidth();
            int x = (screenWidth - textWidth) / 2;
            int y = 8;
            ctx.fill(x - 4, y - 2, x + textWidth + 4, y + 12, 0x80000000);
            ctx.text(client.font, text, x, y, 0xFFFFFFFF, false);
        }
        PreviewOverlay26 overlay = new PreviewOverlay26(ctx);
        renderCornerPanel(overlay, ctx, mouseX, mouseY, partialTicks);
        renderLayerPanel(overlay, ctx, mouseX, mouseY, partialTicks);
        this.fillTool.render(overlay, mouseX, mouseY);
        preview.renderButtonTooltip(ctx);
    }

    @Override
    public boolean onMouseClicked(MouseButtonEvent event, boolean isDrag) {
        if (this.fillTool.onMouseClickedAt(event.x(), event.y(), event.button())) {
            return true;
        }
        if (handleLayerPanelClick(event)) {
            return true;
        }
        if (handleCornerPanelClick(event)) {
            return true;
        }
        this.setFocused((net.minecraft.client.gui.components.events.GuiEventListener) null);
        return super.onMouseClicked(event, isDrag);
    }

    private boolean handleCornerPanelClick(MouseButtonEvent event) {
        if (!this.preview.isSelectionUiVisible() || this.cornerFields == null) {
            return false;
        }
        for (EditBox field : this.cornerFields) {
            if (field != null && field.isMouseOver(event.x(), event.y())) {
                this.setFocused((net.minecraft.client.gui.components.events.GuiEventListener) field);
                field.setFocused(true);
                field.mouseClicked(event, false);
                return true;
            }
        }
        return false;
    }

    private boolean handleLayerPanelClick(MouseButtonEvent event) {
        if (this.layerField1 == null || this.layerField2 == null
                || !this.preview.isLayerPanelVisible() || !this.preview.isLocalSchematic()) {
            return false;
        }
        double mouseX = event.x();
        double mouseY = event.y();
        int button = event.button();
        LayerMode mode = this.preview.getLocalLayerMode();
        String modeText = layerModeText();
        int panelX = layerPanelX();
        int modeY = layerRowY(0);
        if (isInside(mouseX, mouseY, panelX, modeY, layerButtonWidth(modeText), CORNER_FIELD_HEIGHT)) {
            this.setFocused((net.minecraft.client.gui.components.events.GuiEventListener) null);
            this.preview.cycleLocalLayerMode(button != SDLMouse.SDL_BUTTON_RIGHT);
            syncLayerFields();
            return true;
        }
        if (mode == LayerMode.ALL) {
            return false;
        }
        String axisText = layerAxisText();
        int axisWidth = layerButtonWidth(axisText);
        int axisX = panelX + layerButtonWidth(modeText) + 2;
        int axisY = modeY;
        if (isInside(mouseX, mouseY, axisX, axisY, axisWidth, CORNER_FIELD_HEIGHT)) {
            this.setFocused((net.minecraft.client.gui.components.events.GuiEventListener) null);
            this.preview.cycleLocalLayerAxis(button != SDLMouse.SDL_BUTTON_RIGHT);
            syncLayerFields();
            return true;
        }
        boolean range = mode == LayerMode.LAYER_RANGE;
        int valueX = panelX + LAYER_LABEL_WIDTH;
        for (int row = 0; row < layerValueRows(); row++) {
            int rowY = layerRowY(1 + row);
            EditBox field = row == 0 ? this.layerField1 : this.layerField2;
            if (field == null) {
                continue;
            }
            if (field.isMouseOver(mouseX, mouseY)) {
                this.setFocused((net.minecraft.client.gui.components.events.GuiEventListener) field);
                field.setFocused(true);
                field.mouseClicked(event, false);
                return true;
            }
            int adjustX = valueX + LAYER_FIELD_WIDTH + 2;
            if (isInside(mouseX, mouseY, adjustX, rowY, LAYER_ADJUST_WIDTH, CORNER_FIELD_HEIGHT)) {
                this.setFocused((net.minecraft.client.gui.components.events.GuiEventListener) null);
                int delta = button == 1 ? -1 : 1;
                Minecraft client = Minecraft.getInstance();
                if (client.hasShiftDown()) {
                    delta *= 16;
                }
                if (client.hasControlDown()) {
                    delta *= 64;
                }
                boolean isMax = range && row == 0;
                this.preview.adjustLocalLayerValue(isMax, delta);
                syncLayerFields();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int escapeKey = PreviewKeyCodes.ESCAPE;
        int enterKey = PreviewKeyCodes.ENTER;
        if (this.fillTool.onKeyPressed(event.key())) {
            return true;
        }
        if (this.preview.isSelectionUiVisible()) {
            int focusedRow = getFocusedCornerRow();
            if (event.key() == enterKey && focusedRow >= 0) {
                applyCornerFromFields(focusedRow + 1);
                return true;
            }
            if (event.key() == escapeKey && focusedRow >= 0) {
                this.setFocused((net.minecraft.client.gui.components.events.GuiEventListener) null);
                return true;
            }
        }
        if (this.preview.isLayerPanelVisible() && this.preview.isLocalSchematic() && isLayerFieldFocused()) {
            if (event.key() == escapeKey) {
                this.setFocused((net.minecraft.client.gui.components.events.GuiEventListener) null);
                return true;
            }
        }
        if (event.key() == escapeKey) {
            // MaLib 的 ESC 处理会直接 setScreen(parent)，绕过 onClose()；
            // 这里统一接管，确保填充/替换的修改在退出前弹出保存确认。
            if (this.fillTool.requestClose()) {
                return true;
            }
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        if (this.fillTool.requestClose()) {
            return;
        }
        mc.gui.setScreen(getParent());
    }

    /** 保存/放弃修改后正式关闭预览界面（同时释放预览渲染资源） */
    public void closeToParent() {
        this.internalScreenSwitch = false;
        preview.setFullScreen(false);
        preview.removed();
        mc.gui.setScreen(getParent());
    }

    /** 标记即将临时切换到填充工具子界面，保留预览控件状态 */
    public void beginInternalScreenSwitch() {
        this.internalScreenSwitch = true;
    }

    @Override
    public void removed() {
        this.setFocused((net.minecraft.client.gui.components.events.GuiEventListener) null);
        if (this.internalScreenSwitch) {
            // 临时打开方块选择/配置界面，保留预览控件及其渲染资源
            return;
        }
        preview.setFullScreen(false);
        preview.removed();
    }
}
//#endif
