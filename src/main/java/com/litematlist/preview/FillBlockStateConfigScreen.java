package com.litematlist.preview;

import com.litematlist.LitematListMod;
//#if MC < 12001
//$$ import com.mojang.blaze3d.vertex.PoseStack;
//#elseif MC >= 260102
//$$ import com.litematlist.util.I18n;
//#endif

import fi.dy.masa.litematica.schematic.LitematicaSchematic;
import fi.dy.masa.litematica.selection.AreaSelection;
import fi.dy.masa.litematica.selection.Box;
import fi.dy.masa.malilib.gui.GuiBase;
//#if MC >= 260102
//$$ import fi.dy.masa.malilib.render.GuiContext;
//#endif

import net.minecraft.client.Minecraft;
//#if MC >= 12001 && MC < 260102
import net.minecraft.client.gui.GuiGraphics;
//#elseif MC >= 260102
//$$ import net.minecraft.client.gui.GuiGraphicsExtractor;
//#endif
import net.minecraft.client.gui.screens.Screen;
//#if MC >= 12110
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
//#endif
//#if MC < 260102
import net.minecraft.client.resources.language.I18n;
//#endif
import net.minecraft.core.BlockPos;
//#if MC != 11701
import net.minecraft.core.registries.BuiltInRegistries;
//#else
//$$ import net.minecraft.core.Registry;
//#endif
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

//#if MC < 260102
/**
 * 填充工具：方块特殊属性配置界面。
 * 左侧属性列表，右侧为可拖拽旋转的内嵌 3D 单方块预览。
 */
//#else
//$$ /**
 //$$ * 26.x 填充工具：方块特殊属性配置界面。
 //$$ * 左侧属性列表，右侧为可拖拽旋转的内嵌 3D 单方块预览。
 //$$ */
//#endif
public class FillBlockStateConfigScreen extends GuiBase {

    private static final int ROW_HEIGHT = 20;
    private static final int VALUE_HEIGHT = 18;
    private static final int MAX_VISIBLE_VALUES = 8;
    private static final int PREVIEW_WIDTH = 220;
    private static final int PREVIEW_HEIGHT = 108;
    private static final int PANEL_GAP = 12;
    private static final int CONTENT_HEIGHT = 190;

    private final Screen parent;
    private final Consumer<BlockState> onConfirm;
    private final List<Property<?>> properties = new ArrayList<>();
    private BlockState state;
    private int openProperty = -1;
    private int dropdownScroll;

    private int contentLeft;
    private int contentTop;
    private int panelWidth;
    private int previewLeft;
    private int previewTop;
    private int buttonY;
    private int cancelX;
    private int confirmX;
    private int changeX;
    private int changeY;
    private int changeWidth;
    private String changeLabel;

    private PreviewsCache previewCache;
    private SchematicPreviewWidget previewWidget;
    private Path previewFile;

    public FillBlockStateConfigScreen(
            Screen parent, BlockState initial, Consumer<BlockState> onConfirm) {
        super();
        this.parent = parent;
        this.state = initial;
        this.onConfirm = onConfirm;
        this.properties.addAll(initial.getProperties());
        this.properties.sort(Comparator.comparing(Property::getName));
    }

    @Override
    public void initGui() {
        super.initGui();
        this.panelWidth = Math.min(230, this.width / 2 - 40);
        int contentWidth = this.panelWidth + PANEL_GAP + PREVIEW_WIDTH;
        this.contentLeft = (this.width - contentWidth) / 2;
        this.contentTop = (this.height - CONTENT_HEIGHT) / 2;
        this.previewLeft = this.contentLeft + this.panelWidth + PANEL_GAP;
        this.previewTop = this.contentTop + 22;
        this.buttonY = this.previewTop + PREVIEW_HEIGHT + 8;
        this.confirmX = this.previewLeft + PREVIEW_WIDTH - 58;
        this.cancelX = this.confirmX - 62;
//#if MC < 260102
        // 右侧 3D 预览上方：更换方块按钮
//#endif
        this.changeLabel = tr("litematlist.preview.fill.change_block");
        this.changeWidth = Math.min(PREVIEW_WIDTH, this.font.width(this.changeLabel) + 20);
        this.changeX = this.previewLeft + (PREVIEW_WIDTH - this.changeWidth) / 2;
        this.changeY = this.contentTop;

        this.previewFile =
                Minecraft.getInstance()
                        .gameDirectory
                        .toPath()
                        .resolve("config")
                        .resolve("litematlist")
                        .resolve("fill_preview_block.litematic");
        if (this.previewCache == null) {
            this.previewCache = new PreviewsCache();
        }
        refreshPreviewWidget();
    }

    private void refreshPreviewWidget() {
        if (this.previewWidget != null) {
            this.previewWidget.removed();
            this.previewWidget = null;
        }
        writePreviewSchematic();
        if (this.previewCache != null && this.previewFile != null) {
//#if MC >= 12106
            this.previewCache.evict(this.previewFile);
//#else
            //$$ // 旧版本缓存以 File 为键且没有 evict，直接重建缓存以强制重新读取
            //$$ this.previewCache.close();
            //$$ this.previewCache = new PreviewsCache();
//#endif
            this.previewWidget = new SchematicPreviewWidget(this.previewCache, true, null);
            this.previewWidget.setCompactPreview(true);
//#if MC >= 12106
            this.previewWidget.setSchematic(this.previewFile);
//#else
            //$$ this.previewWidget.setSchematic(this.previewFile.toFile());
//#endif
        }
    }

    /** 生成一个只含当前方块状态的 1x1x1 litematic，供内嵌预览加载 */
    private void writePreviewSchematic() {
        try {
            Files.createDirectories(this.previewFile.getParent());
            AreaSelection selection = new AreaSelection();
            selection.setName("fill_preview");
            String region = selection.createNewSubRegionBox(BlockPos.ZERO, "Main");
            Box box = selection.getSubRegionBox(region);
            if (box != null) {
                box.setPos1(BlockPos.ZERO);
                box.setPos2(BlockPos.ZERO);
            }
            LitematicaSchematic schematic = LitematicaSchematic.createEmptySchematic(selection, "");
            if (schematic == null) {
                return;
            }
            var container = schematic.getSubRegionContainer(region);
            if (container == null) {
                return;
            }
            container.set(0, 0, 0, this.state);
            schematic.getMetadata().setName("fill_preview");
            schematic.writeToFile(
//#if MC >= 12106
                    this.previewFile.getParent(), this.previewFile.getFileName().toString(), true);
//#else
                    //$$ this.previewFile.getParent().toFile(),
                    //$$ this.previewFile.getFileName().toString(),
                    //$$ true);
//#endif
        } catch (Exception e) {
            LitematListMod.LOGGER.warn("[FillTool] 生成方块预览 litematic 失败", e);
        }
    }

    @Override
//#if MC < 12001
    //$$ public void render(PoseStack matrices, int mouseX, int mouseY, float partialTicks) {
        //$$ this.renderBackground(matrices);
        //$$ super.render(matrices, mouseX, mouseY, partialTicks);
        //$$ PreviewOverlay overlay = new PreviewOverlay(matrices);
//#endif
//#if MC >= 12001 && MC < 260102
    public void render(GuiGraphics drawContext, int mouseX, int mouseY, float partialTicks) {
//#elseif MC == 11701
        //$$ String blockId = Registry.BLOCK.getKey(this.state.getBlock()).toString();
//#endif
//#if MC >= 12101 && MC < 260102
        this.renderBackground(drawContext, mouseX, mouseY, partialTicks);
//#elseif MC == 12001
        //$$ this.renderBackground(drawContext);
//#endif
//#if MC >= 12001 && MC < 260102
        super.render(drawContext, mouseX, mouseY, partialTicks);
        PreviewOverlay overlay = new PreviewOverlay(drawContext);
//#elseif MC >= 260102 && MC < 260400
    //$$ public void extractRenderState(
            //$$ GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTicks) {
        //$$ this.extractBackground(gfx, mouseX, mouseY, partialTicks);
        //$$ super.extractRenderState(gfx, mouseX, mouseY, partialTicks);
//#elseif MC == 260400
    //$$ public void extractRenderState(GuiGraphicsExtractor gfx) {
        //$$ int mouseX = gfx.mouseX();
        //$$ int mouseY = gfx.mouseY();
        //$$ float partialTicks = gfx.partialTicks();
        //$$ this.extractBackground(gfx);
        //$$ super.extractRenderState(gfx);
//#endif
//#if MC >= 260102
        //$$ GuiContext ctx = GuiContext.fromGuiGraphics(gfx);
        //$$ PreviewOverlay overlay = new PreviewOverlay(ctx);
//$$
//#endif
//#if MC != 11701
        String blockId = BuiltInRegistries.BLOCK.getKey(this.state.getBlock()).toString();
//#endif
        overlay.text(blockId, this.contentLeft, this.contentTop, 0xFFFFFFFF, false);

//#if MC < 260102
        // 右侧 3D 预览上方的「更换为其他方块」按钮
//#endif
        drawButton(
                overlay,
                this.changeX,
                this.changeY,
                this.changeWidth,
                20,
                this.changeLabel,
                mouseX,
                mouseY);

//#if MC < 260102
        // 右侧内嵌 3D 预览
//#endif
        if (this.previewWidget != null) {
            this.previewWidget.renderPreviewAndOverlay(
//#if MC >= 12001 && MC < 260102
                    drawContext, this.previewLeft, this.previewTop, PREVIEW_WIDTH, PREVIEW_HEIGHT);
//#elseif MC < 12001
                    //$$ matrices, this.previewLeft, this.previewTop, PREVIEW_WIDTH, PREVIEW_HEIGHT);
//#else
                    //$$ gfx, this.previewLeft, this.previewTop, PREVIEW_WIDTH, PREVIEW_HEIGHT);
//#endif
        }
        overlay.fill(
                this.previewLeft,
                this.previewTop,
                this.previewLeft + PREVIEW_WIDTH,
                this.previewTop + 1,
                0xFF55FFFF);
        overlay.text(
                tr("litematlist.preview.fill.drag_hint"),
                this.previewLeft + 4,
                this.previewTop + PREVIEW_HEIGHT - 12,
                0xFFAAAAAA,
                false);

//#if MC < 260102
        // 左侧属性列表（原版按钮风格的浅灰行）
//#endif
        for (int index = 0; index < this.properties.size(); index++) {
            Property<?> property = this.properties.get(index);
            int x = this.contentLeft;
            int y = this.previewTop + index * ROW_HEIGHT;
            boolean hover =
                    mouseX >= x && mouseX < x + this.panelWidth && mouseY >= y && mouseY < y + 18;
            overlay.fill(x, y, x + this.panelWidth, y + 18, hover ? 0xFFB0B0B0 : 0xFFA0A0A0);
            overlay.fill(x, y, x + this.panelWidth, y + 1, 0xFFFFFFFF);
            overlay.fill(x, y + 17, x + this.panelWidth, y + 18, 0xFF555555);
            String value = property.getName() + "=[" + this.state.getValue(property) + "]";
            overlay.text(value, x + 5, y + 5, 0xFF202020, false);
        }

        if (this.openProperty >= 0 && this.openProperty < this.properties.size()) {
            Property<?> property = this.properties.get(this.openProperty);
            List<Object> values = new ArrayList<>(property.getPossibleValues());
            int visible = Math.min(values.size(), MAX_VISIBLE_VALUES);
            int listY = this.previewTop + this.openProperty * ROW_HEIGHT + 18;
            overlay.fill(
                    this.contentLeft,
                    listY,
                    this.contentLeft + this.panelWidth,
                    listY + visible * VALUE_HEIGHT + 2,
                    0xFF303030);
            for (int i = 0; i < visible; i++) {
                int valueIndex = this.dropdownScroll + i;
                if (valueIndex >= values.size()) {
                    break;
                }
                int y = listY + 1 + i * VALUE_HEIGHT;
                boolean hover =
                        mouseX >= this.contentLeft
                                && mouseX < this.contentLeft + this.panelWidth
                                && mouseY >= y
                                && mouseY < y + VALUE_HEIGHT;
                if (hover) {
                    overlay.fill(
                            this.contentLeft,
                            y,
                            this.contentLeft + this.panelWidth,
                            y + VALUE_HEIGHT,
                            0xFF3A6EA5);
                }
                overlay.text(
                        String.valueOf(values.get(valueIndex)),
                        this.contentLeft + 6,
                        y + 5,
                        0xFFFFFFFF,
                        false);
            }
        }

        drawButton(
                overlay,
                this.cancelX,
                this.buttonY,
                58,
                20,
                tr("litematlist.preview.fill.cancel"),
                mouseX,
                mouseY);
        drawButton(
                overlay,
                this.confirmX,
                this.buttonY,
                58,
                20,
                tr("litematlist.preview.fill.confirm"),
                mouseX,
                mouseY);
    }

    private static void drawButton(
            PreviewOverlay overlay,
            int x,
            int y,
            int width,
            int height,
            String text,
            int mouseX,
            int mouseY) {
        boolean hover = mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
        overlay.fill(x, y, x + width, y + height, hover ? 0xFF8B8B8B : 0xFF6E6E6E);
        overlay.fill(x, y, x + width, y + 1, 0xFF000000);
        overlay.fill(x, y + height - 1, x + width, y + height, 0xFF000000);
        overlay.fill(x, y, x + 1, y + height, 0xFF000000);
        overlay.fill(x + width - 1, y, x + width, y + height, 0xFF000000);
        overlay.text(
                text,
                x + (width - overlay.textWidth(text)) / 2,
                y + (height - 8) / 2,
                0xFFFFFFFF,
                true);
    }

//#if MC < 260102
    /** 进入 18 列方块选择界面，选中后回到本配置页并刷新属性与预览 */
//#endif
    private void openBlockPicker() {
        Minecraft client = Minecraft.getInstance();
//#if MC < 260200
        client.setScreen(
//#elseif MC == 260200
        //$$ client.setScreenAndShow(
//#else
        //$$ client.gui.setScreen(
//#endif
                new FillBlockPickerScreen(
                        this,
                        picked -> {
                            this.state = picked;
                            this.properties.clear();
                            this.properties.addAll(picked.getProperties());
                            this.properties.sort(Comparator.comparing(Property::getName));
                            this.openProperty = -1;
                            this.dropdownScroll = 0;
//#if MC < 260200
                            client.setScreen(this);
//#elseif MC == 260200
                            //$$ client.setScreenAndShow(this);
//#else
                            //$$ client.gui.setScreen(this);
//#endif
                        }));
    }

    @Override
//#if MC == 12110 || MC == 12111
    public boolean onMouseClicked(MouseButtonEvent click, boolean doubleClick) {
        int mouseX = (int) click.x();
        int mouseY = (int) click.y();
//#elseif MC < 12101
    //$$ public boolean mouseClicked(double mouseX, double mouseY, int mouseButton) {
        //$$ int mx = (int) mouseX;
        //$$ int my = (int) mouseY;
        //$$ if (mx >= this.changeX
                //$$ && mx < this.changeX + this.changeWidth
                //$$ && my >= this.changeY
                //$$ && my < this.changeY + 20) {
//#elseif MC >= 12101 && MC < 12110
    //$$ public boolean onMouseClicked(int mouseX, int mouseY, int mouseButton) {
//#else
    //$$ public boolean onMouseClicked(MouseButtonEvent event, boolean isDrag) {
        //$$ int mouseX = (int) event.x();
        //$$ int mouseY = (int) event.y();
//#endif
//#if MC >= 12110

//#endif
//#if MC >= 12101
        if (mouseX >= this.changeX
                && mouseX < this.changeX + this.changeWidth
                && mouseY >= this.changeY
                && mouseY < this.changeY + 20) {
//#endif
            openBlockPicker();
            return true;
        }
//#if MC >= 12110

//#endif
//#if MC == 12110 || MC == 12111
        // 预览区域：拖拽旋转 / 滚轮缩放
//#endif
        if (this.previewWidget != null
//#if MC >= 12101
                && mouseX >= this.previewLeft
                && mouseX < this.previewLeft + PREVIEW_WIDTH
                && mouseY >= this.previewTop
                && mouseY < this.previewTop + PREVIEW_HEIGHT) {
//#else
                //$$ && mx >= this.previewLeft
                //$$ && mx < this.previewLeft + PREVIEW_WIDTH
                //$$ && my >= this.previewTop
                //$$ && my < this.previewTop + PREVIEW_HEIGHT) {
            //$$ this.previewWidget.compactMouseClicked(mx, my, mouseButton);
//#endif
//#if MC == 12110 || MC == 12111
            this.previewWidget.compactMouseClicked(click, doubleClick);
//#elseif MC >= 12101 && MC < 12110
            //$$ this.previewWidget.compactMouseClicked(mouseX, mouseY, mouseButton);
//#elseif MC >= 260102
            //$$ this.previewWidget.compactMouseClicked(event, isDrag);
//#endif
            return true;
        }
//#if MC < 12101
        //$$ return handleGuiClick(mx, my, mouseButton);
//#elseif MC >= 12101 && MC < 12110
        //$$ return handleGuiClick(mouseX, mouseY, mouseButton);
//#endif
//#if MC == 12110 || MC == 12111

        return handleGuiClick(mouseX, mouseY, click.button());
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent click) {
//#elseif MC < 12110
    //$$ }
//$$
    //$$ @Override
    //$$ public boolean mouseReleased(double mouseX, double mouseY, int mouseButton) {
//#else
//$$
        //$$ return handleGuiClick(mouseX, mouseY, event.button());
    //$$ }
//$$
    //$$ @Override
    //$$ public boolean mouseReleased(MouseButtonEvent event) {
//#endif
        if (this.previewWidget != null) {
//#if MC == 12110 || MC == 12111
            this.previewWidget.compactMouseReleased(click);
        }
        return super.mouseReleased(click);
//#elseif MC < 12110
            //$$ this.previewWidget.compactMouseReleased((int) mouseX, (int) mouseY, mouseButton);
        //$$ }
        //$$ return super.mouseReleased(mouseX, mouseY, mouseButton);
//#else
            //$$ this.previewWidget.compactMouseReleased(event);
        //$$ }
        //$$ return super.mouseReleased(event);
//#endif
    }

    private boolean handleGuiClick(int mouseX, int mouseY, int button) {
//#if MC < 260102

//#endif
        if (mouseX >= this.cancelX
                && mouseX < this.cancelX + 58
                && mouseY >= this.buttonY
                && mouseY < this.buttonY + 20) {
//#if MC < 260200
            Minecraft.getInstance().setScreen(this.parent);
//#elseif MC == 260200
            //$$ Minecraft.getInstance().setScreenAndShow(this.parent);
//#else
            //$$ Minecraft.getInstance().gui.setScreen(this.parent);
//#endif
            return true;
        }
        if (mouseX >= this.confirmX
                && mouseX < this.confirmX + 58
                && mouseY >= this.buttonY
                && mouseY < this.buttonY + 20) {
            this.onConfirm.accept(this.state);
            return true;
        }

        if (this.openProperty >= 0 && this.openProperty < this.properties.size()) {
            Property<?> property = this.properties.get(this.openProperty);
            List<Object> values = new ArrayList<>(property.getPossibleValues());
            int visible = Math.min(values.size(), MAX_VISIBLE_VALUES);
            int listY = this.previewTop + this.openProperty * ROW_HEIGHT + 18;
            for (int i = 0; i < visible; i++) {
                int valueIndex = this.dropdownScroll + i;
                if (valueIndex >= values.size()) {
                    break;
                }
                int y = listY + 1 + i * VALUE_HEIGHT;
                if (mouseX >= this.contentLeft
                        && mouseX < this.contentLeft + this.panelWidth
                        && mouseY >= y
                        && mouseY < y + VALUE_HEIGHT) {
                    this.state = withValue(this.state, property, values.get(valueIndex));
                    this.openProperty = -1;
                    this.dropdownScroll = 0;
                    refreshPreviewWidget();
                    return true;
                }
            }
            this.openProperty = -1;
        }

        for (int index = 0; index < this.properties.size(); index++) {
            int y = this.previewTop + index * ROW_HEIGHT;
            if (mouseX >= this.contentLeft
                    && mouseX < this.contentLeft + this.panelWidth
                    && mouseY >= y
                    && mouseY < y + 18) {
                this.openProperty = this.openProperty == index ? -1 : index;
                this.dropdownScroll = 0;
                return true;
            }
        }
        return false;
    }

    @Override
//#if MC >= 12101
    public boolean mouseScrolled(
            double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
//#else
    //$$ public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        //$$ double vertical = amount;
//#endif
//#if MC >= 12101 && MC < 260102
        double vertical = verticalAmount;
//#endif
        if (this.previewWidget != null
                && mouseX >= this.previewLeft
                && mouseX < this.previewLeft + PREVIEW_WIDTH
                && mouseY >= this.previewTop
                && mouseY < this.previewTop + PREVIEW_HEIGHT) {
//#if MC < 260102
            return this.previewWidget.compactMouseScrolled((int) mouseX, (int) mouseY, vertical);
//#else
            //$$ return this.previewWidget.compactMouseScrolled(
                    //$$ mouseX, mouseY, horizontalAmount, verticalAmount);
//#endif
        }
        if (this.openProperty >= 0 && this.openProperty < this.properties.size()) {
            int size = this.properties.get(this.openProperty).getPossibleValues().size();
            int maxScroll = Math.max(0, size - MAX_VISIBLE_VALUES);
            this.dropdownScroll =
                    Math.max(
                            0,
//#if MC < 260102
                            Math.min(maxScroll, this.dropdownScroll - (int) Math.signum(vertical)));
//#else
                            //$$ Math.min(
                                    //$$ maxScroll,
                                    //$$ this.dropdownScroll - (int) Math.signum(verticalAmount)));
//#endif
            return true;
        }
//#if MC >= 12101
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
//#else
        //$$ return super.mouseScrolled(mouseX, mouseY, amount);
//#endif
    }

    @Override
//#if MC == 12110 || MC == 12111
    public boolean keyPressed(KeyEvent input) {
        if (input.key() == 256) {
//#elseif MC < 12110
    //$$ public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        //$$ if (keyCode == 256) {
//#else
    //$$ public boolean keyPressed(KeyEvent event) {
        //$$ if (event.key() == PreviewKeyCodes.ESCAPE) {
//#endif
//#if MC < 260200
            Minecraft.getInstance().setScreen(this.parent);
//#elseif MC == 260200
            //$$ Minecraft.getInstance().setScreenAndShow(this.parent);
//#else
            //$$ Minecraft.getInstance().gui.setScreen(this.parent);
//#endif
            return true;
        }
//#if MC == 12110 || MC == 12111
        return super.keyPressed(input);
//#elseif MC < 12110
        //$$ return super.keyPressed(keyCode, scanCode, modifiers);
//#else
        //$$ return super.keyPressed(event);
//#endif
    }

    @Override
    public void removed() {
        if (this.previewWidget != null) {
            this.previewWidget.removed();
            this.previewWidget = null;
        }
        if (this.previewCache != null) {
            this.previewCache.close();
            this.previewCache = null;
        }
        try {
            if (this.previewFile != null) {
                Files.deleteIfExists(this.previewFile);
            }
        } catch (Exception ignored) {
        }
        super.removed();
    }

    @SuppressWarnings("unchecked")
    private static <T extends Comparable<T>> BlockState withValue(
            BlockState state, Property<T> property, Object value) {
        return state.setValue(property, (T) value);
    }

    private static String tr(String key) {
//#if MC < 260102
        return I18n.get(key);
//#else
        //$$ return I18n.tr(key);
//#endif
    }
}
