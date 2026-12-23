package com.litematlist.preview;

import com.litematlist.config.Configs;
import fi.dy.masa.malilib.gui.GuiBase;
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
import fi.dy.masa.malilib.util.LayerMode;
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
import fi.dy.masa.malilib.util.StringUtils;
//#endif
//#if MC == 12111
//$$import fi.dy.masa.malilib.render.GuiContext;
//#endif
import net.minecraft.client.MinecraftClient;
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110
import net.minecraft.client.gui.DrawContext;
//#elseif MC == 11701 || MC == 11904
//$$import net.minecraft.client.gui.DrawableHelper;
//#endif
//#if MC == 12110 || MC == 12111
import net.minecraft.client.gui.Click;
//#endif
//#if MC == 12110 || MC == 12111
import net.minecraft.client.input.KeyInput;
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
import net.minecraft.client.gui.widget.TextFieldWidget;
//#endif
import net.minecraft.client.gui.screen.Screen;
//#if MC == 11701
//$$import net.minecraft.text.LiteralText;
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
import net.minecraft.text.Text;
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
import net.minecraft.util.math.BlockPos;
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
import net.minecraft.util.math.Direction;
//#endif
//#if MC == 11701 || MC == 11904
//$$import net.minecraft.client.util.math.MatrixStack;
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
import org.jetbrains.annotations.Nullable;
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
import java.util.Objects;
//#endif

public class GuiSchematicPreviewFullscreen extends GuiBase {

    private final SchematicPreviewWidget preview;
    private final FillToolController fillTool;
    /** 打开填充工具子界面时暂时保留预览控件，避免 widget 被释放 */
    private boolean internalScreenSwitch;
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
    // 全屏预览选区坐标输入面板（两角点各三个输入框，与投影模组一致）
    private static final int CORNER_PANEL_X = 8;
    // 预览自带的按钮位于左上角 (1,1)-(93,23)，输入面板下移避开
    private static final int CORNER_PANEL_Y = 30;
    private static final int CORNER_LABEL_WIDTH = 34;
    private static final int CORNER_FIELD_WIDTH = 42;
    private static final int CORNER_FIELD_HEIGHT = 16;
    private static final int CORNER_FIELD_GAP = 4;
    private static final int CORNER_ROW_HEIGHT = 22;
    /** 角点坐标绝对值上限（含） */
    private static final int CORNER_LIMIT = 4998;
    private static final String[] AXIS_NAMES = {"x", "y", "z"};
    @Nullable
    private TextFieldWidget[] cornerFields;
    @Nullable
    private BlockPos lastCorner1;
    @Nullable
    private BlockPos lastCorner2;
    /** 程序同步输入框内容时抑制 changedListener 的即时应用 */
    private boolean syncingCornerFields;

    // 渲染层规则面板（仅本地原理图）：层级/轴向/层级数值
    private static final int LAYER_PANEL_X = 8;
    private static final int LAYER_ROW_HEIGHT = 22;
    private static final int LAYER_LABEL_WIDTH = 34;
    private static final int LAYER_FIELD_WIDTH = 50;
    private static final int LAYER_ADJUST_WIDTH = 16;
    @Nullable
    private TextFieldWidget layerField1;
    @Nullable
    private TextFieldWidget layerField2;
    private boolean syncingLayerFields;
//#endif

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
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        initCornerPanel();
        initLayerPanel();
//#endif
    }

//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
    private static Text textOf(String value) {
//#if MC == 11701
//$$        return new LiteralText(value);
//#else
        return Text.literal(value);
//#endif
    }

    private void initCornerPanel() {
        this.cornerFields = new TextFieldWidget[6];
        for (int corner = 0; corner < 2; corner++) {
            int rowY = cornerRowY(corner);
            for (int axis = 0; axis < 3; axis++) {
                int fieldX = CORNER_PANEL_X + CORNER_LABEL_WIDTH
                        + axis * (CORNER_FIELD_WIDTH + CORNER_FIELD_GAP);
                TextFieldWidget field = new TextFieldWidget(this.textRenderer, fieldX, rowY,
                        CORNER_FIELD_WIDTH, CORNER_FIELD_HEIGHT, textOf(AXIS_NAMES[axis]));
                field.setMaxLength(16);
                final int fieldCorner = corner + 1;
                field.setChangedListener(text -> {
                    if (!this.syncingCornerFields) {
                        applyCornerFromFields(fieldCorner);
                    }
                });
                this.cornerFields[corner * 3 + axis] = field;
                this.addSelectableChild(field);
            }
        }
        // 不再自动聚焦角点输入框：否则进入 3D 预览后 ESC 只会让输入框失焦，
        // 玩家必须按两次 ESC 才能退出。需要输入坐标时点击输入框即可。
    }

    private void initLayerPanel() {
        this.layerField1 = new TextFieldWidget(this.textRenderer, 0, 0,
                LAYER_FIELD_WIDTH, CORNER_FIELD_HEIGHT, textOf("0"));
        this.layerField1.setMaxLength(16);
        this.layerField1.setChangedListener(text -> {
            if (!this.syncingLayerFields) {
                applyLayerFieldValue(this.layerField1, this.preview.getLocalLayerMode() == LayerMode.LAYER_RANGE);
            }
        });
        this.layerField2 = new TextFieldWidget(this.textRenderer, 0, 0,
                LAYER_FIELD_WIDTH, CORNER_FIELD_HEIGHT, textOf("0"));
        this.layerField2.setMaxLength(16);
        this.layerField2.setChangedListener(text -> {
            if (!this.syncingLayerFields) {
                applyLayerFieldValue(this.layerField2, false);
            }
        });
        this.addSelectableChild(this.layerField1);
        this.addSelectableChild(this.layerField2);
    }

    private static int cornerRowY(int corner) {
        return CORNER_PANEL_Y + 4 + corner * CORNER_ROW_HEIGHT;
    }

    /** 输入变化立即更新角点；任一分量非法（非整数或绝对值超过 4998）时不生效 */
    private void applyCornerFromFields(int corner) {
        if (this.cornerFields == null) {
            return;
        }
        int base = (corner - 1) * 3;
        int[] values = new int[3];
        for (int axis = 0; axis < 3; axis++) {
            TextFieldWidget field = this.cornerFields[base + axis];
            if (field == null) {
                return;
            }
            int value;
            try {
                value = Integer.parseInt(field.getText().trim());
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

    /** 角点被 Ctrl+点击/快捷键改写时同步输入框内容（正在输入的整行不打断） */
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
                TextFieldWidget field = this.cornerFields[base + axis];
                if (field != null) {
                    field.setText(values == null ? "" : String.valueOf(values[axis]));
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
            TextFieldWidget field = this.cornerFields[corner * 3 + axis];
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

    /** 选区立方体的 XYZ 棱长（包含首尾方块） */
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

    private void renderCornerPanel(PreviewOverlay overlay, Object drawContext, int mouseX, int mouseY,
                                   float partialTicks) {
        if (this.cornerFields == null) {
            return;
        }
        if (!this.preview.isSelectionUiVisible()) {
            if (getFocusedCornerRow() >= 0) {
                this.setFocused((net.minecraft.client.gui.Element) null);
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
        for (TextFieldWidget field : this.cornerFields) {
            if (field != null) {
                renderTextField(field, drawContext, mouseX, mouseY, partialTicks);
            }
        }
        overlay.text(selectionDimensionsText(), CORNER_PANEL_X, row2Y + 20, 0xFFAAAAAA, false);
        overlay.text(tr("litematlist.preview.corner.hint"), CORNER_PANEL_X, row2Y + 30, 0xFFAAAAAA, false);
    }

    // ---- 渲染层规则面板（复刻投影【配置】-【渲染层】的模式/轴向/数值控件） ----

    /** 使用本模组自己的语言键，避免旧版 malilib 翻译格式差异 */
    private static String tr(String key, Object... args) {
        return net.minecraft.client.resource.language.I18n.translate(key, args);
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

    /** 渲染层面板首行 Y：至少位于填充工具（含右键菜单）下方，避免窄窗口时重叠 */
    private static final int LAYER_PANEL_MIN_TOP = 221;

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
        int modeWidth = this.textRenderer.getWidth(layerModeText()) + 12;
        int axisWidth = this.textRenderer.getWidth(layerAxisText()) + 12;
        int valueWidth = LAYER_LABEL_WIDTH + LAYER_FIELD_WIDTH + 2 + LAYER_ADJUST_WIDTH;
        int rowWidth = this.preview.getLocalLayerMode() == LayerMode.ALL
                ? modeWidth : modeWidth + 2 + axisWidth;
        return Math.max(40, Math.max(rowWidth, valueWidth)) + 12;
    }

    private int layerButtonWidth(String text) {
        return this.textRenderer.getWidth(text) + 12;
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

    private void applyLayerFieldValue(TextFieldWidget field, boolean isMax) {
        int value;
        try {
            value = Integer.parseInt(field.getText().trim());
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
                this.setFocused((net.minecraft.client.gui.Element) null);
            }
            return;
        }
        boolean range = this.preview.getLocalLayerMode() == LayerMode.LAYER_RANGE;
        this.syncingLayerFields = true;
        try {
            String primary = String.valueOf(this.preview.getLocalLayerValue(range));
            if (!this.layerField1.isFocused() && !this.layerField1.getText().equals(primary)) {
                this.layerField1.setText(primary);
            }
            String secondary = String.valueOf(this.preview.getLocalLayerValue(false));
            if (!this.layerField2.isFocused() && !this.layerField2.getText().equals(secondary)) {
                this.layerField2.setText(secondary);
            }
        } finally {
            this.syncingLayerFields = false;
        }
    }

    private boolean isLayerFieldFocused() {
        return (this.layerField1 != null && this.layerField1.isFocused())
                || (this.layerField2 != null && this.layerField2.isFocused());
    }

    private void renderLayerPanel(PreviewOverlay overlay, Object drawContext, int mouseX, int mouseY,
                                  float partialTicks) {
        if (this.layerField1 == null || this.layerField2 == null) {
            return;
        }
        if (!this.preview.isLayerPanelVisible() || !this.preview.isLocalSchematic()) {
            if (isLayerFieldFocused()) {
                this.setFocused((net.minecraft.client.gui.Element) null);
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

        // 层级模式按钮
        String modeText = layerModeText();
        int modeX = panelX;
        int modeY = layerRowY(0);
        drawTextButton(overlay, modeX, modeY, layerButtonWidth(modeText), CORNER_FIELD_HEIGHT,
                modeText, isInside(mouseX, mouseY, modeX, modeY, layerButtonWidth(modeText), CORNER_FIELD_HEIGHT));

        if (mode == LayerMode.ALL) {
            return;
        }
        // 轴向按钮（与层级按钮同一行，和投影的渲染层配置一致）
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
            TextFieldWidget field = row == 0 ? this.layerField1 : this.layerField2;
            if (field == null) {
                continue;
            }
            setTextFieldPosition(field, valueX, rowY);
            field.setWidth(LAYER_FIELD_WIDTH);
            renderTextField(field, drawContext, mouseX, mouseY, partialTicks);
            int adjustX = valueX + LAYER_FIELD_WIDTH + 2;
            boolean hovered = isInside(mouseX, mouseY, adjustX, rowY, LAYER_ADJUST_WIDTH, CORNER_FIELD_HEIGHT);
            drawTextButton(overlay, adjustX, rowY, LAYER_ADJUST_WIDTH, CORNER_FIELD_HEIGHT,
                    "±", hovered);
        }
        // range 模式下第二行为最小值（Litematica 顺序：最大在上、最小在下）
        if (!range && this.layerField2.isFocused()) {
            this.setFocused((net.minecraft.client.gui.Element) null);
        }
    }

    private void drawTextButton(PreviewOverlay overlay, int x, int y, int width, int height,
                                String text, boolean hovered) {
        overlay.fill(x, y, x + width, y + height, hovered ? 0xFF8B8B8B : 0xFF6E6E6E);
        overlay.fill(x, y, x + width, y + 1, 0xFF000000);
        overlay.fill(x, y + height - 1, x + width, y + height, 0xFF000000);
        overlay.fill(x, y, x + 1, y + height, 0xFF000000);
        overlay.fill(x + width - 1, y, x + width, y + height, 0xFF000000);
        overlay.text(text, x + (width - this.textRenderer.getWidth(text)) / 2, y + 4, 0xFFFFFFFF, false);
    }

    /** 输入框位置：1.17.1 无 setX/setY，直接写坐标字段 */
    private static void setTextFieldPosition(TextFieldWidget field, int x, int y) {
//#if MC == 11701
//$$        field.x = x;
//$$        field.y = y;
//#else
        field.setX(x);
        field.setY(y);
//#endif
    }

    /** 输入框绘制：1.17.1/1.19.4 使用 MatrixStack */
    private static void renderTextField(TextFieldWidget field, Object drawContext, int mouseX, int mouseY,
                                        float partialTicks) {
//#if MC == 11701 || MC == 11904
//$$        field.render((MatrixStack) drawContext, mouseX, mouseY, partialTicks);
//#else
        field.render((net.minecraft.client.gui.DrawContext) drawContext, mouseX, mouseY, partialTicks);
//#endif
    }

    private static boolean isInside(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }
//#endif

    @Override
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110
    protected void drawContents(DrawContext drawContext, int mouseX, int mouseY, float partialTicks) {
//#elseif MC == 11701 || MC == 11904
//$$    protected void drawContents(MatrixStack matrixStack, int mouseX, int mouseY, float partialTicks) {
//#elseif MC == 12111
//$$    protected void drawContents(GuiContext drawContext, int mouseX, int mouseY, float partialTicks) {
//#endif
//#if MC == 12104
//$$        drawContext.getMatrices().push();
//#endif
//#if MC == 12104
//$$        drawContext.getMatrices().translate(0.0F, 0.0F, 1000.0F);
//#endif
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        preview.renderPreviewAndOverlay(drawContext, 0, 0, width, height);
//#elseif MC == 11701 || MC == 11904
//$$        preview.renderPreviewAndOverlay(matrixStack, 0, 0, width, height);
//#endif
        // 在原版 SchematicPreview 全屏界面里该提示由模组的 mixin 绘制，这里内置实现
        if (Configs.Generic.SHOW_ESC_HINT.getBooleanValue()) {
            MinecraftClient client = MinecraftClient.getInstance();
            String text = tr("litematlist.preview.exit_hint");
            int textWidth = client.textRenderer.getWidth(text);
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            int x = (drawContext.getScaledWindowWidth() - textWidth) / 2;
//#endif
//#if MC == 11701 || MC == 11904
//$$            int screenWidth = client.getWindow().getScaledWidth();
//$$            int x = (screenWidth - textWidth) / 2;
//#endif
            int y = 8;
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            drawContext.fill(x - 4, y - 2, x + textWidth + 4, y + 12, 0x80000000);
            drawContext.drawText(client.textRenderer, text, x, y, 0xFFFFFFFF, false);
//#elseif MC == 11701 || MC == 11904
//$$            DrawableHelper.fill(matrixStack, x - 4, y - 2, x + textWidth + 4, y + 12, 0x80000000);
//$$            client.textRenderer.draw(matrixStack, text, x, y, 0xFFFFFFFF);
//#endif
        }
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
//#if MC == 11701 || MC == 11904
//$$        PreviewOverlay overlay = new PreviewOverlay(matrixStack);
//$$        Object uiContext = matrixStack;
//#else
        PreviewOverlay overlay = new PreviewOverlay(drawContext);
        Object uiContext = drawContext;
//#endif
        renderCornerPanel(overlay, uiContext, mouseX, mouseY, partialTicks);
        renderLayerPanel(overlay, uiContext, mouseX, mouseY, partialTicks);
        this.fillTool.render(overlay, mouseX, mouseY);
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$        // 旧版本按钮提示最后绘制，避免被角点/渲染层/填充面板遮挡
//$$        preview.renderButtonTooltip(overlay);
//#endif
//#if MC == 12104 || MC == 12111
//$$        // 按钮提示最后绘制，避免被角点/渲染层面板遮挡
//$$        preview.renderButtonTooltip(drawContext);
//#endif
//#if MC == 12104
//$$        // 1.21.4 的预览在 +1000 深度绘制，面板与提示需保持在同一深度内
//$$        drawContext.getMatrices().pop();
//#endif
//#endif
    }

//#if MC == 12110 || MC == 12111
    @Override
    public boolean mouseClicked(Click click, boolean doubleClick) {
        // 填充工具的弹窗/图标优先
        if (this.fillTool.onMouseClicked(click)) {
            return true;
        }
        // 面板优先：全屏预览控件会覆盖整个屏幕，必须在这里先接管输入框与按钮的点击
        if (handleLayerPanelClick(click, doubleClick)) {
            return true;
        }
        if (handleCornerPanelClick(click, doubleClick)) {
            return true;
        }
        // 点击预览区域时取消输入焦点，避免输入框继续吞按键
        this.setFocused((net.minecraft.client.gui.Element) null);
        return super.mouseClicked(click, doubleClick);
    }
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108
//$$    @Override
//$$    public boolean onMouseClicked(int mouseX, int mouseY, int mouseButton) {
//$$        if (this.fillTool.onMouseClickedAt(mouseX, mouseY, mouseButton)) {
//$$            return true;
//$$        }
//$$        if (handleLayerPanelClick(mouseX, mouseY, mouseButton)) {
//$$            return true;
//$$        }
//$$        if (handleCornerPanelClick(mouseX, mouseY, mouseButton)) {
//$$            return true;
//$$        }
//$$        this.setFocused((net.minecraft.client.gui.Element) null);
//$$        return super.onMouseClicked(mouseX, mouseY, mouseButton);
//$$    }
//#endif

//#if MC == 12110 || MC == 12111
    private boolean handleCornerPanelClick(Click click, boolean doubleClick) {
        if (!this.preview.isSelectionUiVisible() || this.cornerFields == null) {
            return false;
        }
        for (TextFieldWidget field : this.cornerFields) {
            if (field != null && field.isMouseOver(click.x(), click.y())) {
                this.setFocused(field);
                field.mouseClicked(click, doubleClick);
                return true;
            }
        }
        return false;
    }

    private boolean handleLayerPanelClick(Click click, boolean doubleClick) {
        if (!this.preview.isLayerPanelVisible() || !this.preview.isLocalSchematic()) {
            return false;
        }
        double mouseX = click.x();
        double mouseY = click.y();
        int button = click.button();
        LayerMode mode = this.preview.getLocalLayerMode();
        String modeText = layerModeText();
        int panelX = layerPanelX();
        int modeY = layerRowY(0);
        if (isInside(mouseX, mouseY, panelX, modeY, layerButtonWidth(modeText), CORNER_FIELD_HEIGHT)) {
            this.setFocused((net.minecraft.client.gui.Element) null);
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
            this.setFocused((net.minecraft.client.gui.Element) null);
            this.preview.cycleLocalLayerAxis(button != 1);
            syncLayerFields();
            return true;
        }
        // ± 调节按钮优先判定：输入框命中区域若与按钮相邻，先处理按钮，避免点击被输入框吞掉
        if (handleLayerValueClick(mouseX, mouseY, button)) {
            return true;
        }
        if (handleLayerFieldClick(click, doubleClick)) {
            return true;
        }
        return false;
    }

    private boolean handleLayerFieldClick(Click click, boolean doubleClick) {
        if (this.layerField1 == null || this.layerField2 == null || layerValueMode() == null) {
            return false;
        }
        for (int row = 0; row < layerValueRows(); row++) {
            TextFieldWidget field = row == 0 ? this.layerField1 : this.layerField2;
            if (field != null && field.isMouseOver(click.x(), click.y())) {
                this.setFocused(field);
                field.mouseClicked(click, doubleClick);
                return true;
            }
        }
        return false;
    }
//#else
//$$    private boolean handleCornerPanelClick(int mouseX, int mouseY, int mouseButton) {
//$$        if (!this.preview.isSelectionUiVisible() || this.cornerFields == null) {
//$$            return false;
//$$        }
//$$        for (TextFieldWidget field : this.cornerFields) {
//$$            if (field != null && field.isMouseOver(mouseX, mouseY)) {
//$$                this.setFocused(field);
//$$                field.mouseClicked(mouseX, mouseY, mouseButton);
//$$                return true;
//$$            }
//$$        }
//$$        return false;
//$$    }
//$$
//$$    private boolean handleLayerPanelClick(int mouseX, int mouseY, int mouseButton) {
//$$        if (!this.preview.isLayerPanelVisible() || !this.preview.isLocalSchematic()) {
//$$            return false;
//$$        }
//$$        LayerMode mode = this.preview.getLocalLayerMode();
//$$        String modeText = layerModeText();
//$$        int panelX = layerPanelX();
//$$        int modeY = layerRowY(0);
//$$        if (isInside(mouseX, mouseY, panelX, modeY, layerButtonWidth(modeText), CORNER_FIELD_HEIGHT)) {
//$$            this.setFocused((net.minecraft.client.gui.Element) null);
//$$            this.preview.cycleLocalLayerMode(mouseButton != 1);
//$$            syncLayerFields();
//$$            return true;
//$$        }
//$$        if (mode == LayerMode.ALL) {
//$$            return false;
//$$        }
//$$        String axisText = layerAxisText();
//$$        int axisWidth = layerButtonWidth(axisText);
//$$        int axisX = panelX + layerButtonWidth(modeText) + 2;
//$$        int axisY = modeY;
//$$        if (isInside(mouseX, mouseY, axisX, axisY, axisWidth, CORNER_FIELD_HEIGHT)) {
//$$            this.setFocused((net.minecraft.client.gui.Element) null);
//$$            this.preview.cycleLocalLayerAxis(mouseButton != 1);
//$$            syncLayerFields();
//$$            return true;
//$$        }
//$$        if (handleLayerValueClick(mouseX, mouseY, mouseButton)) {
//$$            return true;
//$$        }
//$$        if (this.layerField1 != null && this.layerField2 != null && layerValueMode() != null) {
//$$            for (int row = 0; row < layerValueRows(); row++) {
//$$                TextFieldWidget field = row == 0 ? this.layerField1 : this.layerField2;
//$$                if (field != null && field.isMouseOver(mouseX, mouseY)) {
//$$                    this.setFocused(field);
//$$                    field.mouseClicked(mouseX, mouseY, mouseButton);
//$$                    return true;
//$$                }
//$$            }
//$$        }
//$$        return false;
//$$    }
//#endif

//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
    private boolean handleLayerValueClick(double mouseX, double mouseY, int button) {
        if (this.layerField1 == null || this.layerField2 == null) {
            return false;
        }
        LayerMode mode = this.preview.getLocalLayerMode();
        boolean range = mode == LayerMode.LAYER_RANGE;
        int valueX = layerPanelX() + LAYER_LABEL_WIDTH;
        for (int row = 0; row < layerValueRows(); row++) {
            int rowY = layerRowY(1 + row);
            TextFieldWidget field = row == 0 ? this.layerField1 : this.layerField2;
            if (field == null) {
                continue;
            }
            int adjustX = valueX + LAYER_FIELD_WIDTH;
            if (isInside(mouseX, mouseY, adjustX, rowY, LAYER_ADJUST_WIDTH + 2, CORNER_FIELD_HEIGHT)) {
                // 先取消输入框焦点，否则输入框会一直显示点击时的旧值
                this.setFocused((net.minecraft.client.gui.Element) null);
                int delta = button == 1 ? -1 : 1;
                MinecraftClient client = MinecraftClient.getInstance();
//#if MC == 12110 || MC == 12111
                if (client.isShiftPressed()) {
                    delta *= 16;
                }
                if (client.isCtrlPressed()) {
                    delta *= 64;
                }
//#else
//$$                if (Screen.hasShiftDown()) {
//$$                    delta *= 16;
//$$                }
//$$                if (Screen.hasControlDown()) {
//$$                    delta *= 64;
//$$                }
//#endif
                boolean isMax = range && row == 0;
                this.preview.adjustLocalLayerValue(isMax, delta);
                syncLayerFields();
                return true;
            }
        }
        return false;
    }
//#endif

//#if MC == 12110 || MC == 12111
    @Override
    public boolean keyPressed(KeyInput input) {
        int key = input.key();
        if (this.fillTool.onKeyPressed(key)) {
            return true;
        }
        if (this.preview.isSelectionUiVisible()) {
            int focusedRow = getFocusedCornerRow();
            if (key == 257 && focusedRow >= 0) { // 回车：立即应用
                applyCornerFromFields(focusedRow + 1);
                return true;
            }
            if (key == 256 && focusedRow >= 0) { // 输入状态下 ESC 先取消焦点
                this.setFocused((net.minecraft.client.gui.Element) null);
                return true;
            }
        }
        if (this.preview.isLayerPanelVisible() && this.preview.isLocalSchematic() && isLayerFieldFocused()) {
            if (key == 256) {
                this.setFocused((net.minecraft.client.gui.Element) null);
                return true;
            }
        }
        if (key == 256) {
            // MaLib 的 ESC 处理可能直接 setScreen(parent)，这里先接管保存确认
            if (this.fillTool.requestClose()) {
                return true;
            }
        }
        return super.keyPressed(input);
    }
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108
//$$    @Override
//$$    public boolean onKeyTyped(int keyCode, int scanCode, int modifiers) {
//$$        if (this.fillTool.onKeyPressed(keyCode)) {
//$$            return true;
//$$        }
//$$        if (this.preview.isSelectionUiVisible()) {
//$$            int focusedRow = getFocusedCornerRow();
//$$            if (keyCode == 257 && focusedRow >= 0) {
//$$                applyCornerFromFields(focusedRow + 1);
//$$                return true;
//$$            }
//$$            if (keyCode == 256 && focusedRow >= 0) {
//$$                this.setFocused((net.minecraft.client.gui.Element) null);
//$$                return true;
//$$            }
//$$        }
//$$        if (this.preview.isLayerPanelVisible() && this.preview.isLocalSchematic() && isLayerFieldFocused()) {
//$$            if (keyCode == 256) {
//$$                this.setFocused((net.minecraft.client.gui.Element) null);
//$$                return true;
//$$            }
//$$        }
//$$        if (keyCode == 256) {
//$$            if (this.fillTool.requestClose()) {
//$$                return true;
//$$            }
//$$        }
//$$        return super.onKeyTyped(keyCode, scanCode, modifiers);
//$$    }
//#endif

    @Override
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
    public void close() {
//#elseif MC == 11701
//$$    public void onClose() {
//#endif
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
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        this.setFocused((net.minecraft.client.gui.Element) null);
//#endif
        if (this.internalScreenSwitch) {
            // 临时打开方块选择/配置界面，保留预览控件及其渲染资源
            return;
        }
        preview.setFullScreen(false);
        preview.removed();
    }

}
//#if MC == 12108 || MC == 12110 || MC == 12111

//#endif
