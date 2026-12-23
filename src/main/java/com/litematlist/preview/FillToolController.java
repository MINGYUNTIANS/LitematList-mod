package com.litematlist.preview;

import com.litematlist.config.Hotkeys;
import com.litematlist.gui.MaterialListScreen;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
//#if MC == 12110 || MC == 12111
import net.minecraft.client.gui.Click;
//#endif
import net.minecraft.item.ItemStack;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;

/**
 * 全屏预览的「填充 / 替换」工具。
 *
 * <p>负责折叠/展开、填充开关、替换开关、目标方块选择、区域填充/替换确认、退出时另存 litematic。</p>
 * <p>所有绘制走 {@link PreviewOverlay}，以兼容 1.17.1 ~ 1.21.11 的 GUI 绘制 API 差异。</p>
 */
public class FillToolController {

    private enum Modal {
        NONE,
        CONFIRM_FILL,
        CONFIRM_REPLACE,
        CONFIRM_SAVE,
        NO_SELECTION,
        NO_BLOCKS
    }

    /** 方块配置槽位：填充模式只有 FILL；替换模式上行为 SECONDARY、下行为 PRIMARY */
    private enum BlockRole {
        FILL,
        PRIMARY,
        SECONDARY
    }

    private static final int EXPAND_X = 8;
    private static final int EXPAND_Y = 102;
    private static final int EXPAND_W = 11;
    private static final int EXPAND_H = 7;
    private static final int FILL_X = 8;
    private static final int FILL_Y = 109;
    private static final int FILL_SIZE = 22;
    private static final int REPLACE_X = 32;
    private static final int REPLACE_Y = 109;
    private static final int REPLACE_SIZE = 22;
    private static final int BLOCK_X = 8;
    private static final int BLOCK_Y = 136;
    private static final int BLOCK_SIZE = 18;
    private static final int ROW_GAP = 22;
    private static final int GEAR_X = 29;
    private static final int GEAR_Y = 137;
    private static final int GEAR_SIZE = 16;
    private static final int FILL_BTN_X = 48;
    private static final int FILL_BTN_Y = 135;
    private static final int FILL_BTN_H = 20;
    private static final int REPLACE_BTN_X = 48;
    private static final int REPLACE_BTN_Y = 157;
    private static final int REPLACE_BTN_H = 20;

    private final GuiSchematicPreviewFullscreen screen;
    private final SchematicPreviewWidget preview;
    private final MinecraftClient mc = MinecraftClient.getInstance();

    private boolean expanded;
    private boolean fillEnabled;
    private boolean replaceEnabled;
    /** 三个互相独立的方块配置：填充模式使用 fillState，替换模式使用主/次两个状态 */
    /** 静态保存，直到客户端重启才清空（跨全屏预览界面保留） */
    private static BlockState fillState;
    private static BlockState replacePrimaryState;
    private static BlockState replaceSecondaryState;
    private boolean fillExecuted;
    /** 右键菜单对应的方块行：0=主方块，1=次方块，-1=关闭 */
    private int blockMenuRow = -1;
    private Path filledFile;
    private String saveSuffix = "_filled";
    private Modal modal = Modal.NONE;

    public FillToolController(GuiSchematicPreviewFullscreen screen, SchematicPreviewWidget preview) {
        this.screen = screen;
        this.preview = preview;
    }

    // ==================== 渲染 ====================

    public void render(PreviewOverlay overlay, int mouseX, int mouseY) {
        if (!this.preview.isSelectionUiVisible()) {
            return;
        }
        String hoverText = null;
        // 折叠/展开
        boolean expandHovered = isInside(mouseX, mouseY, EXPAND_X, EXPAND_Y, EXPAND_W, EXPAND_H);
        overlay.texture(expandHovered
                        ? (this.expanded ? "textures/gui/expand/collapse_hovered.png" : "textures/gui/expand/expand_hovered.png")
                        : (this.expanded ? "textures/gui/expand/collapse_normal.png" : "textures/gui/expand/expand_normal.png"),
                EXPAND_X, EXPAND_Y, EXPAND_W, EXPAND_H);
        if (expandHovered) {
            hoverText = tr(this.expanded ? "litematlist.preview.fill.collapse_tip"
                    : "litematlist.preview.fill.expand_tip");
        }

        if (this.expanded) {
            boolean fillHovered = isInside(mouseX, mouseY, FILL_X, FILL_Y, FILL_SIZE, FILL_SIZE);
            overlay.texture(this.fillEnabled
                            ? "textures/gui/3d_pre/fill_on.png"
                            : "textures/gui/3d_pre/fill_off.png",
                    FILL_X, FILL_Y, FILL_SIZE, FILL_SIZE);
            if (fillHovered) {
                hoverText = tr(this.fillEnabled ? "litematlist.preview.fill.on" : "litematlist.preview.fill.off");
            }

            // 替换开关：与填充互斥
            boolean replaceHovered = isInside(mouseX, mouseY, REPLACE_X, REPLACE_Y, REPLACE_SIZE, REPLACE_SIZE);
            overlay.texture(this.replaceEnabled
                            ? "textures/gui/3d_pre/replace_on.png"
                            : "textures/gui/3d_pre/replace_off.png",
                    REPLACE_X, REPLACE_Y, REPLACE_SIZE, REPLACE_SIZE);
            if (replaceHovered) {
                hoverText = tr(this.replaceEnabled
                        ? "litematlist.preview.fill.replace_on" : "litematlist.preview.fill.replace_off");
            }

            if (this.fillEnabled) {
                hoverText = renderBlockRow(overlay, mouseX, mouseY, 0, this.fillState,
                        BlockRole.FILL, hoverText);
                if (this.fillState != null) {
                    String fillText = tr("litematlist.preview.fill.button");
                    int fillWidth = overlay.textWidth(fillText) + 12;
                    boolean fillBtnHovered = isInside(mouseX, mouseY, FILL_BTN_X, FILL_BTN_Y, fillWidth, FILL_BTN_H);
                    drawButton(overlay, FILL_BTN_X, FILL_BTN_Y, fillWidth, FILL_BTN_H,
                            fillText, fillBtnHovered);
                }
            } else if (this.replaceEnabled) {
                // 替换模式：次方块（被替换）在上，主方块（要放置）在下
                hoverText = renderBlockRow(overlay, mouseX, mouseY, 0, this.replaceSecondaryState,
                        BlockRole.SECONDARY, hoverText);
                hoverText = renderBlockRow(overlay, mouseX, mouseY, 1, this.replacePrimaryState,
                        BlockRole.PRIMARY, hoverText);
                String replaceText = tr("litematlist.preview.fill.replace_button");
                int replaceWidth = overlay.textWidth(replaceText) + 12;
                boolean replaceBtnHovered = isInside(mouseX, mouseY, REPLACE_BTN_X, REPLACE_BTN_Y,
                        replaceWidth, REPLACE_BTN_H);
                drawButton(overlay, REPLACE_BTN_X, REPLACE_BTN_Y, replaceWidth, REPLACE_BTN_H,
                        replaceText, replaceBtnHovered);
            }
        }

        if (this.blockMenuRow >= 0) {
            renderBlockMenu(overlay, mouseX, mouseY);
        } else if (hoverText != null) {
            // 所有填充工具元素的悬停提示统一最后绘制，确保位于配置面板最上层
            drawTooltip(overlay, hoverText, mouseX, mouseY);
        }

        if (this.modal != Modal.NONE) {
            renderModal(overlay, mouseX, mouseY);
        }
    }

    /** 绘制一行方块配置，返回该行产生的悬停提示 */
    private String renderBlockRow(PreviewOverlay overlay, int mouseX, int mouseY, int row,
                                  BlockState state, BlockRole role, String hoverText) {
        int blockY = BLOCK_Y + row * ROW_GAP;
        if (state == null) {
            boolean addHovered = isInside(mouseX, mouseY, BLOCK_X, blockY, BLOCK_SIZE, BLOCK_SIZE);
            overlay.fill(BLOCK_X, blockY, BLOCK_X + BLOCK_SIZE, blockY + BLOCK_SIZE,
                    addHovered ? 0xFF5A5A5A : 0xFF333333);
            overlay.fill(BLOCK_X, blockY, BLOCK_X + BLOCK_SIZE, blockY + 1, 0xFF55FFFF);
            String plus = "+";
            overlay.text(plus, BLOCK_X + (BLOCK_SIZE - overlay.textWidth(plus)) / 2,
                    blockY + 5, 0xFFFFFFFF, false);
            if (addHovered) {
                if (this.replaceEnabled && role == BlockRole.SECONDARY) {
                    return tr("litematlist.preview.fill.add_secondary_replaced_tip");
                }
                if (this.replaceEnabled && role == BlockRole.PRIMARY) {
                    return tr("litematlist.preview.fill.add_primary_replace_tip");
                }
                return tr(role == BlockRole.SECONDARY
                        ? "litematlist.preview.fill.add_secondary_tip"
                        : "litematlist.preview.fill.add_tip");
            }
            return hoverText;
        }
        drawBlockIcon(overlay, state, BLOCK_X + 1, blockY + 1);
        int gearY = GEAR_Y + row * ROW_GAP;
        boolean gearHovered = isInside(mouseX, mouseY, GEAR_X, gearY, GEAR_SIZE, GEAR_SIZE);
        overlay.texture("textures/gui/gear.png", GEAR_X, gearY, GEAR_SIZE, GEAR_SIZE);
        if (gearHovered) {
            return tr("litematlist.preview.fill.gear_tip");
        }
        if (isInside(mouseX, mouseY, BLOCK_X, blockY, BLOCK_SIZE, BLOCK_SIZE)) {
            return tr(switch (role) {
                case SECONDARY -> "litematlist.preview.fill.secondary_tip";
                case PRIMARY -> "litematlist.preview.fill.primary_tip";
                default -> "litematlist.preview.fill.fill_tip";
            });
        }
        return hoverText;
    }

    /** 无物品形式的方块（空气/水/岩浆等）用地图颜色色块代替物品图标 */
    private void drawBlockIcon(PreviewOverlay overlay, BlockState state, int x, int y) {
        ItemStack stack = new ItemStack(state.getBlock().asItem());
        if (!stack.isEmpty()) {
            overlay.item(stack, x, y);
            return;
        }
        int color = 0xFF000000 | state.getBlock().getDefaultMapColor().color;
        if ((color & 0xFFFFFF) == 0) {
            overlay.fill(x, y, x + 8, y + 8, 0xFFC0C0C0);
            overlay.fill(x + 8, y + 8, x + 16, y + 16, 0xFFC0C0C0);
            overlay.fill(x + 8, y, x + 16, y + 8, 0xFF808080);
            overlay.fill(x, y + 8, x + 8, y + 16, 0xFF808080);
        } else {
            overlay.fill(x, y, x + 16, y + 16, color);
        }
        overlay.fill(x, y, x + 16, y + 1, 0x80000000);
        overlay.fill(x, y + 15, x + 16, y + 16, 0x80000000);
        overlay.fill(x, y, x + 1, y + 16, 0x80000000);
        overlay.fill(x + 15, y, x + 16, y + 16, 0x80000000);
    }

    private void renderBlockMenu(PreviewOverlay overlay, int mouseX, int mouseY) {
        String text = tr("litematlist.preview.fill.remove_block");
        int width = overlay.textWidth(text) + 16;
        int x = BLOCK_X;
        int y = BLOCK_Y + this.blockMenuRow * ROW_GAP + BLOCK_SIZE;
        boolean hover = isInside(mouseX, mouseY, x, y, width, 18);
        overlay.fill(x, y, x + width, y + 18, hover ? 0xFF5A5A5A : 0xFF303030);
        overlay.fill(x, y, x + width, y + 1, 0xFF55FFFF);
        overlay.text(text, x + 8, y + 5, 0xFFFFFFFF, false);
    }

    private void renderModal(PreviewOverlay overlay, int mouseX, int mouseY) {
        int screenWidth = this.screen.width;
        int screenHeight = this.screen.height;
        overlay.fill(0, 0, screenWidth, screenHeight, 0x99000000);
        int panelWidth = 300;
        int panelHeight = 86;
        int left = (screenWidth - panelWidth) / 2;
        int top = (screenHeight - panelHeight) / 2;
        overlay.fill(left, top, left + panelWidth, top + panelHeight, 0xFF202020);
        overlay.fill(left, top, left + panelWidth, top + 1, 0xFF55FFFF);
        String message;
        if (this.modal == Modal.CONFIRM_FILL) {
            message = tr("litematlist.preview.fill.confirm_fill");
        } else if (this.modal == Modal.CONFIRM_REPLACE) {
            // 提示中用实际方块名称替换“主方块/次方块”
            String secondaryName = this.replaceSecondaryState != null
                    ? this.replaceSecondaryState.getBlock().getName().getString() : "-";
            String primaryName = this.replacePrimaryState != null
                    ? this.replacePrimaryState.getBlock().getName().getString() : "-";
            message = com.litematlist.I18n.tr("litematlist.preview.fill.confirm_replace",
                    secondaryName, primaryName);
        } else if (this.modal == Modal.NO_SELECTION) {
            message = tr("litematlist.preview.fill.no_selection");
        } else if (this.modal == Modal.NO_BLOCKS) {
            message = tr("litematlist.preview.fill.no_blocks");
        } else {
            message = tr("litematlist.preview.fill.save_prompt");
        }
        overlay.text(message, left + (panelWidth - overlay.textWidth(message)) / 2,
                top + 22, 0xFFFFFFFF, false);
        if (this.modal == Modal.NO_SELECTION || this.modal == Modal.NO_BLOCKS) {
            String ok = tr("litematlist.preview.fill.confirm");
            int okWidth = overlay.textWidth(ok) + 16;
            int okX = left + (panelWidth - okWidth) / 2;
            int okY = top + panelHeight - 28;
            boolean okHovered = isInside(mouseX, mouseY, okX, okY, okWidth, 18);
            drawButton(overlay, okX, okY, okWidth, 18, ok, okHovered);
            return;
        }
        boolean confirmStyle = this.modal == Modal.CONFIRM_FILL || this.modal == Modal.CONFIRM_REPLACE;
        String no = tr(confirmStyle ? "litematlist.preview.fill.cancel" : "litematlist.preview.fill.no");
        String yes = tr(confirmStyle ? "litematlist.preview.fill.confirm" : "litematlist.preview.fill.yes");
        int noWidth = overlay.textWidth(no) + 16;
        int yesWidth = overlay.textWidth(yes) + 16;
        int gap = 16;
        int totalWidth = noWidth + gap + yesWidth;
        int startX = left + (panelWidth - totalWidth) / 2;
        int buttonY = top + panelHeight - 28;
        boolean noHovered = isInside(mouseX, mouseY, startX, buttonY, noWidth, 18);
        boolean yesHovered = isInside(mouseX, mouseY, startX + noWidth + gap, buttonY, yesWidth, 18);
        drawButton(overlay, startX, buttonY, noWidth, 18, no, noHovered);
        int yesX = startX + noWidth + gap;
        drawButton(overlay, yesX, buttonY, yesWidth, 18, yes, yesHovered);
    }

    private void drawButton(PreviewOverlay overlay, int x, int y, int width, int height,
                            String text, boolean hovered) {
        overlay.fill(x, y, x + width, y + height, hovered ? 0xFF8B8B8B : 0xFF6E6E6E);
        overlay.fill(x, y, x + width, y + 1, 0xFF000000);
        overlay.fill(x, y + height - 1, x + width, y + height, 0xFF000000);
        overlay.fill(x, y, x + 1, y + height, 0xFF000000);
        overlay.fill(x + width - 1, y, x + width, y + height, 0xFF000000);
        overlay.text(text, x + (width - overlay.textWidth(text)) / 2, y + (height - 8) / 2,
                0xFFFFFFFF, true);
    }

    // ==================== 输入 ====================

//#if MC == 12110 || MC == 12111
    public boolean onMouseClicked(Click click) {
        return onMouseClickedAt(click.x(), click.y(), click.button());
    }
//#endif

    public boolean onMouseClickedAt(double mouseX, double mouseY, int button) {
        if (this.modal != Modal.NONE) {
            handleModalClick((int) mouseX, (int) mouseY);
            return true;
        }
        // 长按主/次方块热键 + 鼠标中键：按当前模式写入对应配置槽（不会切换模式）
        if (button == 2) {
            boolean primaryHeld = this.preview.isHotkeyHeld(Hotkeys.PREVIEW_PICK_PRIMARY);
            boolean secondaryHeld = this.preview.isHotkeyHeld(Hotkeys.PREVIEW_PICK_SECONDARY);
            if (primaryHeld || secondaryHeld) {
                BlockState hovered = this.preview.getHoveredBlockState();
                if (hovered != null) {
                    if (this.fillEnabled) {
                        // 填充模式：两个快捷键都指向填充配置
                        this.fillState = hovered;
                        return true;
                    }
                    if (this.replaceEnabled) {
                        if (primaryHeld) {
                            this.replacePrimaryState = hovered;
                        } else {
                            this.replaceSecondaryState = hovered;
                        }
                        return true;
                    }
                }
            }
        }
        if (!this.preview.isSelectionUiVisible()) {
            this.blockMenuRow = -1;
            return false;
        }
        if (this.blockMenuRow >= 0) {
            String removeText = tr("litematlist.preview.fill.remove_block");
            int menuWidth = this.mc.textRenderer.getWidth(removeText) + 16;
            int menuY = BLOCK_Y + this.blockMenuRow * ROW_GAP + BLOCK_SIZE;
            boolean insideMenu = isInside(mouseX, mouseY, BLOCK_X, menuY, menuWidth, 18);
            int row = this.blockMenuRow;
            this.blockMenuRow = -1;
            if (insideMenu && button == 0) {
                setRowState(row, null);
                return true;
            }
            return true;
        }
        if (button == 1) {
            // 右击已选方块：弹出小型菜单
            if (this.expanded) {
                if (this.fillEnabled && this.fillState != null
                        && isInside(mouseX, mouseY, BLOCK_X, BLOCK_Y, BLOCK_SIZE, BLOCK_SIZE)) {
                    this.blockMenuRow = 0;
                    return true;
                }
                if (this.replaceEnabled) {
                    for (int row = 0; row < 2; row++) {
                        if (getRowState(row) != null && isInside(mouseX, mouseY,
                                BLOCK_X, BLOCK_Y + row * ROW_GAP, BLOCK_SIZE, BLOCK_SIZE)) {
                            this.blockMenuRow = row;
                            return true;
                        }
                    }
                }
            }
            return false;
        }
        if (button != 0) {
            return false;
        }
        if (isInside(mouseX, mouseY, EXPAND_X, EXPAND_Y, EXPAND_W, EXPAND_H)) {
            this.expanded = !this.expanded;
            this.blockMenuRow = -1;
            return true;
        }
        if (!this.expanded) {
            return false;
        }
        if (isInside(mouseX, mouseY, FILL_X, FILL_Y, FILL_SIZE, FILL_SIZE)) {
            this.fillEnabled = !this.fillEnabled;
            if (this.fillEnabled) {
                this.replaceEnabled = false;
            }
            return true;
        }
        if (isInside(mouseX, mouseY, REPLACE_X, REPLACE_Y, REPLACE_SIZE, REPLACE_SIZE)) {
            this.replaceEnabled = !this.replaceEnabled;
            if (this.replaceEnabled) {
                this.fillEnabled = false;
            }
            return true;
        }
        if (this.fillEnabled) {
            if (handleModeClick(mouseX, mouseY, 0)) {
                return true;
            }
            int fillWidth = this.mc.textRenderer.getWidth(tr("litematlist.preview.fill.button")) + 12;
            if (isInside(mouseX, mouseY, FILL_BTN_X, FILL_BTN_Y, fillWidth, FILL_BTN_H)) {
                if (this.preview.getSelectionCornerFile(1) == null
                        || this.preview.getSelectionCornerFile(2) == null) {
                    this.modal = Modal.NO_SELECTION;
                } else {
                    this.modal = Modal.CONFIRM_FILL;
                }
                return true;
            }
            return false;
        }
        if (this.replaceEnabled) {
            if (handleModeClick(mouseX, mouseY, 0) || handleModeClick(mouseX, mouseY, 1)) {
                return true;
            }
            int replaceWidth = this.mc.textRenderer.getWidth(
                    tr("litematlist.preview.fill.replace_button")) + 12;
            if (isInside(mouseX, mouseY, REPLACE_BTN_X, REPLACE_BTN_Y, replaceWidth, REPLACE_BTN_H)) {
                if (this.preview.getSelectionCornerFile(1) == null
                        || this.preview.getSelectionCornerFile(2) == null) {
                    this.modal = Modal.NO_SELECTION;
                } else if (this.replacePrimaryState == null || this.replaceSecondaryState == null) {
                    this.modal = Modal.NO_BLOCKS;
                } else {
                    this.modal = Modal.CONFIRM_REPLACE;
                }
                return true;
            }
        }
        return false;
    }

    /** 当前模式下某一行对应的方块配置 */
    private BlockState getRowState(int row) {
        if (this.fillEnabled) {
            return row == 0 ? this.fillState : null;
        }
        if (this.replaceEnabled) {
            return row == 0 ? this.replaceSecondaryState : this.replacePrimaryState;
        }
        return null;
    }

    /** 写入当前模式下某一行对应的方块配置 */
    private void setRowState(int row, BlockState state) {
        if (this.fillEnabled) {
            this.fillState = state;
        } else if (this.replaceEnabled) {
            if (row == 0) {
                this.replaceSecondaryState = state;
            } else {
                this.replacePrimaryState = state;
            }
        }
    }

    /** 处理某一行方块/齿轮的点击；返回是否消费 */
    private boolean handleModeClick(double mouseX, double mouseY, int row) {
        BlockState state = getRowState(row);
        int blockY = BLOCK_Y + row * ROW_GAP;
        int gearY = GEAR_Y + row * ROW_GAP;
        if (state == null) {
            if (isInside(mouseX, mouseY, BLOCK_X, blockY, BLOCK_SIZE, BLOCK_SIZE)) {
                openBlockPicker(row);
                return true;
            }
            return false;
        }
        if (isInside(mouseX, mouseY, GEAR_X, gearY, GEAR_SIZE, GEAR_SIZE)) {
            openBlockConfig(row);
            return true;
        }
        return false;
    }

    public boolean onKeyPressed(int key) {
        if (key == 256 && this.blockMenuRow >= 0) {
            this.blockMenuRow = -1;
            return true;
        }
        if (key == 256 && (this.modal == Modal.CONFIRM_FILL || this.modal == Modal.CONFIRM_REPLACE
                || this.modal == Modal.NO_SELECTION || this.modal == Modal.NO_BLOCKS)) {
            this.modal = Modal.NONE;
            return true;
        }
        return this.modal != Modal.NONE;
    }

    /** 界面关闭前调用；有未保存的填充时拦截并打开独立的保存确认界面 */
    public boolean requestClose() {
        if (this.fillExecuted) {
            this.screen.beginInternalScreenSwitch();
            this.mc.setScreen(new PreviewSaveScreen(this.screen, this));
            return true;
        }
        return false;
    }

    /** 保存确认界面：保存并关闭预览 */
    public void saveAndCloseFromConfirm() {
        saveAndClose(true);
    }

    /** 保存确认界面：放弃修改并关闭预览 */
    public void discardAndClose() {
        this.preview.discardSchematicChanges();
        this.fillExecuted = false;
        this.filledFile = null;
        this.saveSuffix = "_filled";
        this.modal = Modal.NONE;
        this.screen.closeToParent();
    }

    private void handleModalClick(int mouseX, int mouseY) {
        int screenWidth = this.screen.width;
        int screenHeight = this.screen.height;
        int panelWidth = 300;
        int panelHeight = 86;
        int left = (screenWidth - panelWidth) / 2;
        int top = (screenHeight - panelHeight) / 2;
        String no = tr(this.modal == Modal.CONFIRM_FILL
                ? "litematlist.preview.fill.cancel" : "litematlist.preview.fill.no");
        String yes = tr(this.modal == Modal.CONFIRM_FILL
                ? "litematlist.preview.fill.confirm" : "litematlist.preview.fill.yes");
        int noWidth = this.mc.textRenderer.getWidth(no) + 16;
        int yesWidth = this.mc.textRenderer.getWidth(yes) + 16;
        int gap = 16;
        int totalWidth = noWidth + gap + yesWidth;
        int startX = left + (panelWidth - totalWidth) / 2;
        int buttonY = top + panelHeight - 28;
        if (this.modal == Modal.NO_SELECTION || this.modal == Modal.NO_BLOCKS) {
            String ok = tr("litematlist.preview.fill.confirm");
            int okWidth = this.mc.textRenderer.getWidth(ok) + 16;
            int okX = left + (panelWidth - okWidth) / 2;
            if (isInside(mouseX, mouseY, okX, buttonY, okWidth, 18)) {
                this.modal = Modal.NONE;
            }
            return;
        }
        boolean confirmStyle = this.modal == Modal.CONFIRM_FILL || this.modal == Modal.CONFIRM_REPLACE;
        if (isInside(mouseX, mouseY, startX, buttonY, noWidth, 18)) {
            if (confirmStyle) {
                this.modal = Modal.NONE;
            } else {
                saveAndClose(false);
            }
            return;
        }
        int yesX = startX + noWidth + gap;
        if (isInside(mouseX, mouseY, yesX, buttonY, yesWidth, 18)) {
            if (this.modal == Modal.CONFIRM_FILL) {
                if (this.fillState != null) {
                    boolean changed = this.preview.fillSelection(this.fillState);
                    this.fillExecuted = this.fillExecuted || changed;
                    com.litematlist.LitematListMod.LOGGER.info(
                            "[FillTool] 区域填充: state={}, corner1={}, corner2={}, changed={}",
                            this.fillState, this.preview.getSelectionCornerFile(1),
                            this.preview.getSelectionCornerFile(2), changed);
                    if (changed) {
                        // 延迟到关闭界面时统一写盘，避免确认操作同步写文件造成卡顿
                        this.saveSuffix = "_filled";
                        this.filledFile = null;
                    }
                }
                this.modal = Modal.NONE;
            } else if (this.modal == Modal.CONFIRM_REPLACE) {
                if (this.replacePrimaryState != null && this.replaceSecondaryState != null) {
                    boolean precise = com.litematlist.config.Configs.FeatureToggles.PRECISE_REPLACE
                            .getBooleanValue();
                    int changed = this.preview.replaceBlocks(
                            this.replaceSecondaryState, this.replacePrimaryState, precise);
                    this.fillExecuted = this.fillExecuted || changed > 0;
                    com.litematlist.LitematListMod.LOGGER.info(
                            "[FillTool] 方块替换: from={}, to={}, precise={}, changed={}",
                            this.replaceSecondaryState, this.replacePrimaryState, precise, changed);
                    if (changed > 0) {
                        // 延迟到关闭界面时统一写盘，避免确认操作同步写文件造成卡顿
                        this.saveSuffix = "_replaced";
                        this.filledFile = null;
                    }
                }
                this.modal = Modal.NONE;
            } else {
                saveAndClose(true);
            }
        }
    }

    private void saveAndClose(boolean updateEntryPath) {
        Path source = this.preview.getSchematicFilePath();
        Path saved = saveFilledCopy();
        if (saved == null) {
            saved = this.filledFile;
        }
        if (updateEntryPath && source != null && saved != null) {
            MaterialListScreen.updateEntryPath(source, saved);
        }
        this.preview.discardSchematicChanges();
        this.fillExecuted = false;
        this.filledFile = null;
        this.saveSuffix = "_filled";
        this.modal = Modal.NONE;
        this.screen.closeToParent();
    }

    /** 将当前（已修改）原理图写入 schematics/litematlist_change */
    private Path saveFilledCopy() {
        Path source = this.preview.getSchematicFilePath();
        if (source == null) {
            return null;
        }
        try {
            // 编辑结果统一输出到实例目录的 schematics/litematlist_change
            Path dir = this.mc.runDirectory.toPath().resolve("schematics").resolve("litematlist_change");
            if (dir == null) {
                return null;
            }
            Files.createDirectories(dir);
            String base = com.litematlist.gui.PathStorage.baseName(source.getFileName().toString());
            Path target = dir.resolve(base + this.saveSuffix + ".litematic");
            if (this.preview.saveSchematicTo(target)) {
                com.litematlist.LitematListMod.LOGGER.info("[FillTool] 已保存修改后的原理图: {}", target);
                return target;
            }
            com.litematlist.LitematListMod.LOGGER.warn("[FillTool] 保存修改后的原理图失败: {}", target);
        } catch (IOException e) {
            com.litematlist.LitematListMod.LOGGER.warn("[FillTool] 保存填充后的原理图失败", e);
        }
        return null;
    }

    // ==================== 子界面 ====================

    private void openBlockPicker(int row) {
        Consumer<BlockState> onPick = state -> {
            setRowState(row, state);
            this.mc.setScreen(this.screen);
        };
        this.screen.beginInternalScreenSwitch();
        this.mc.setScreen(new FillBlockPickerScreen(this.screen, onPick));
    }

    private void openBlockConfig(int row) {
        BlockState initial = getRowState(row);
        if (initial == null) {
            return;
        }
        Consumer<BlockState> onConfirm = state -> {
            setRowState(row, state);
            this.mc.setScreen(this.screen);
        };
        this.screen.beginInternalScreenSwitch();
        this.mc.setScreen(new FillBlockStateConfigScreen(this.screen, initial, onConfirm));
    }

    // ==================== 工具 ====================

    private void drawTooltip(PreviewOverlay overlay, String text, int mouseX, int mouseY) {
        int screenWidth = this.screen.width;
        int width = overlay.textWidth(text) + 8;
        int x = Math.min(mouseX + 8, screenWidth - width - 2);
        int y = mouseY + 12;
        // 旧版本物品图标以更高 z 绘制，提示需再抬高一层，避免被方块图标盖住
        overlay.pushAboveItems();
        overlay.fill(x, y, x + width, y + 12, 0xF0000000);
        overlay.fill(x, y, x + width, y + 1, 0xFF55FFFF);
        overlay.text(text, x + 4, y + 3, 0xFFFFFFFF, false);
        overlay.popAboveItems();
    }

    private static boolean isInside(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    private static String tr(String key) {
        return net.minecraft.client.resource.language.I18n.translate(key);
    }
}
