//#if MC == 260102
package com.litematlist.preview;

import fi.dy.masa.litematica.schematic.LitematicaSchematic;
import fi.dy.masa.litematica.selection.AreaSelection;
import fi.dy.masa.litematica.selection.Box;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.render.GuiContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

/**
 * 26.x 填充工具：方块特殊属性配置界面。
 * 左侧属性列表，右侧为可拖拽旋转的内嵌 3D 单方块预览。
 */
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

    public FillBlockStateConfigScreen(Screen parent, BlockState initial, Consumer<BlockState> onConfirm) {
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
        this.changeLabel = tr("litematlist.preview.fill.change_block");
        this.changeWidth = Math.min(PREVIEW_WIDTH, this.font.width(this.changeLabel) + 20);
        this.changeX = this.previewLeft + (PREVIEW_WIDTH - this.changeWidth) / 2;
        this.changeY = this.contentTop;

        this.previewFile = Minecraft.getInstance().gameDirectory.toPath()
                .resolve("config").resolve("litematlist").resolve("fill_preview_block.litematic");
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
            this.previewCache.evict(this.previewFile);
            this.previewWidget = new SchematicPreviewWidget(this.previewCache, true, null);
            this.previewWidget.setCompactPreview(true);
            this.previewWidget.setSchematic(this.previewFile);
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
            schematic.writeToFile(this.previewFile.getParent(),
                    this.previewFile.getFileName().toString(), true);
        } catch (Exception e) {
            com.litematlist.LitematListMod.LOGGER.warn("[FillTool] 生成方块预览 litematic 失败", e);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTicks) {
        this.extractBackground(gfx, mouseX, mouseY, partialTicks);
        super.extractRenderState(gfx, mouseX, mouseY, partialTicks);
        GuiContext ctx = GuiContext.fromGuiGraphics(gfx);
        PreviewOverlay26 overlay = new PreviewOverlay26(ctx);

        String blockId = BuiltInRegistries.BLOCK.getKey(this.state.getBlock()).toString();
        overlay.text(blockId, this.contentLeft, this.contentTop, 0xFFFFFFFF, false);

        drawButton(overlay, this.changeX, this.changeY, this.changeWidth, 20,
                this.changeLabel, mouseX, mouseY);

        if (this.previewWidget != null) {
            this.previewWidget.renderPreviewAndOverlay(gfx, this.previewLeft, this.previewTop,
                    PREVIEW_WIDTH, PREVIEW_HEIGHT);
        }
        overlay.fill(this.previewLeft, this.previewTop, this.previewLeft + PREVIEW_WIDTH,
                this.previewTop + 1, 0xFF55FFFF);
        overlay.text(tr("litematlist.preview.fill.drag_hint"),
                this.previewLeft + 4, this.previewTop + PREVIEW_HEIGHT - 12, 0xFFAAAAAA, false);

        for (int index = 0; index < this.properties.size(); index++) {
            Property<?> property = this.properties.get(index);
            int x = this.contentLeft;
            int y = this.previewTop + index * ROW_HEIGHT;
            boolean hover = mouseX >= x && mouseX < x + this.panelWidth && mouseY >= y && mouseY < y + 18;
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
            overlay.fill(this.contentLeft, listY, this.contentLeft + this.panelWidth,
                    listY + visible * VALUE_HEIGHT + 2, 0xFF303030);
            for (int i = 0; i < visible; i++) {
                int valueIndex = this.dropdownScroll + i;
                if (valueIndex >= values.size()) {
                    break;
                }
                int y = listY + 1 + i * VALUE_HEIGHT;
                boolean hover = mouseX >= this.contentLeft && mouseX < this.contentLeft + this.panelWidth
                        && mouseY >= y && mouseY < y + VALUE_HEIGHT;
                if (hover) {
                    overlay.fill(this.contentLeft, y, this.contentLeft + this.panelWidth,
                            y + VALUE_HEIGHT, 0xFF3A6EA5);
                }
                overlay.text(String.valueOf(values.get(valueIndex)),
                        this.contentLeft + 6, y + 5, 0xFFFFFFFF, false);
            }
        }

        drawButton(overlay, this.cancelX, this.buttonY, 58, 20,
                tr("litematlist.preview.fill.cancel"), mouseX, mouseY);
        drawButton(overlay, this.confirmX, this.buttonY, 58, 20,
                tr("litematlist.preview.fill.confirm"), mouseX, mouseY);
    }

    private static void drawButton(PreviewOverlay26 overlay, int x, int y, int width, int height,
                                   String text, int mouseX, int mouseY) {
        boolean hover = mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
        overlay.fill(x, y, x + width, y + height, hover ? 0xFF8B8B8B : 0xFF6E6E6E);
        overlay.fill(x, y, x + width, y + 1, 0xFF000000);
        overlay.fill(x, y + height - 1, x + width, y + height, 0xFF000000);
        overlay.fill(x, y, x + 1, y + height, 0xFF000000);
        overlay.fill(x + width - 1, y, x + width, y + height, 0xFF000000);
        overlay.text(text, x + (width - overlay.textWidth(text)) / 2, y + (height - 8) / 2,
                0xFFFFFFFF, true);
    }

    private void openBlockPicker() {
        Minecraft client = Minecraft.getInstance();
        client.setScreen(new FillBlockPickerScreen(this, picked -> {
            this.state = picked;
            this.properties.clear();
            this.properties.addAll(picked.getProperties());
            this.properties.sort(Comparator.comparing(Property::getName));
            this.openProperty = -1;
            this.dropdownScroll = 0;
            client.setScreen(this);
        }));
    }

    // ==================== 输入 ====================

    @Override
    public boolean onMouseClicked(MouseButtonEvent event, boolean isDrag) {
        int mouseX = (int) event.x();
        int mouseY = (int) event.y();

        if (mouseX >= this.changeX && mouseX < this.changeX + this.changeWidth
                && mouseY >= this.changeY && mouseY < this.changeY + 20) {
            openBlockPicker();
            return true;
        }

        if (this.previewWidget != null && mouseX >= this.previewLeft && mouseX < this.previewLeft + PREVIEW_WIDTH
                && mouseY >= this.previewTop && mouseY < this.previewTop + PREVIEW_HEIGHT) {
            this.previewWidget.compactMouseClicked(event, isDrag);
            return true;
        }

        return handleGuiClick(mouseX, mouseY, event.button());
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (this.previewWidget != null) {
            this.previewWidget.compactMouseReleased(event);
        }
        return super.mouseReleased(event);
    }

    private boolean handleGuiClick(int mouseX, int mouseY, int button) {
        if (mouseX >= this.cancelX && mouseX < this.cancelX + 58
                && mouseY >= this.buttonY && mouseY < this.buttonY + 20) {
            Minecraft.getInstance().setScreen(this.parent);
            return true;
        }
        if (mouseX >= this.confirmX && mouseX < this.confirmX + 58
                && mouseY >= this.buttonY && mouseY < this.buttonY + 20) {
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
                if (mouseX >= this.contentLeft && mouseX < this.contentLeft + this.panelWidth
                        && mouseY >= y && mouseY < y + VALUE_HEIGHT) {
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
            if (mouseX >= this.contentLeft && mouseX < this.contentLeft + this.panelWidth
                    && mouseY >= y && mouseY < y + 18) {
                this.openProperty = this.openProperty == index ? -1 : index;
                this.dropdownScroll = 0;
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (this.previewWidget != null && mouseX >= this.previewLeft && mouseX < this.previewLeft + PREVIEW_WIDTH
                && mouseY >= this.previewTop && mouseY < this.previewTop + PREVIEW_HEIGHT) {
            return this.previewWidget.compactMouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
        }
        if (this.openProperty >= 0 && this.openProperty < this.properties.size()) {
            int size = this.properties.get(this.openProperty).getPossibleValues().size();
            int maxScroll = Math.max(0, size - MAX_VISIBLE_VALUES);
            this.dropdownScroll = Math.max(0, Math.min(maxScroll,
                    this.dropdownScroll - (int) Math.signum(verticalAmount)));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == 256) {
            Minecraft.getInstance().setScreen(this.parent);
            return true;
        }
        return super.keyPressed(event);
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
    private static <T extends Comparable<T>> BlockState withValue(BlockState state, Property<T> property, Object value) {
        return state.setValue(property, (T) value);
    }

    private static String tr(String key) {
        return com.litematlist.I18n.tr(key);
    }
}
//#elseif MC == 260200
package com.litematlist.preview;

import fi.dy.masa.litematica.schematic.LitematicaSchematic;
import fi.dy.masa.litematica.selection.AreaSelection;
import fi.dy.masa.litematica.selection.Box;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.render.GuiContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

/**
 * 26.x 填充工具：方块特殊属性配置界面。
 * 左侧属性列表，右侧为可拖拽旋转的内嵌 3D 单方块预览。
 */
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

    public FillBlockStateConfigScreen(Screen parent, BlockState initial, Consumer<BlockState> onConfirm) {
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
        this.changeLabel = tr("litematlist.preview.fill.change_block");
        this.changeWidth = Math.min(PREVIEW_WIDTH, this.font.width(this.changeLabel) + 20);
        this.changeX = this.previewLeft + (PREVIEW_WIDTH - this.changeWidth) / 2;
        this.changeY = this.contentTop;

        this.previewFile = Minecraft.getInstance().gameDirectory.toPath()
                .resolve("config").resolve("litematlist").resolve("fill_preview_block.litematic");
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
            this.previewCache.evict(this.previewFile);
            this.previewWidget = new SchematicPreviewWidget(this.previewCache, true, null);
            this.previewWidget.setCompactPreview(true);
            this.previewWidget.setSchematic(this.previewFile);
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
            schematic.writeToFile(this.previewFile.getParent(),
                    this.previewFile.getFileName().toString(), true);
        } catch (Exception e) {
            com.litematlist.LitematListMod.LOGGER.warn("[FillTool] 生成方块预览 litematic 失败", e);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTicks) {
        this.extractBackground(gfx, mouseX, mouseY, partialTicks);
        super.extractRenderState(gfx, mouseX, mouseY, partialTicks);
        GuiContext ctx = GuiContext.fromGuiGraphics(gfx);
        PreviewOverlay26 overlay = new PreviewOverlay26(ctx);

        String blockId = BuiltInRegistries.BLOCK.getKey(this.state.getBlock()).toString();
        overlay.text(blockId, this.contentLeft, this.contentTop, 0xFFFFFFFF, false);

        drawButton(overlay, this.changeX, this.changeY, this.changeWidth, 20,
                this.changeLabel, mouseX, mouseY);

        if (this.previewWidget != null) {
            this.previewWidget.renderPreviewAndOverlay(gfx, this.previewLeft, this.previewTop,
                    PREVIEW_WIDTH, PREVIEW_HEIGHT);
        }
        overlay.fill(this.previewLeft, this.previewTop, this.previewLeft + PREVIEW_WIDTH,
                this.previewTop + 1, 0xFF55FFFF);
        overlay.text(tr("litematlist.preview.fill.drag_hint"),
                this.previewLeft + 4, this.previewTop + PREVIEW_HEIGHT - 12, 0xFFAAAAAA, false);

        for (int index = 0; index < this.properties.size(); index++) {
            Property<?> property = this.properties.get(index);
            int x = this.contentLeft;
            int y = this.previewTop + index * ROW_HEIGHT;
            boolean hover = mouseX >= x && mouseX < x + this.panelWidth && mouseY >= y && mouseY < y + 18;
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
            overlay.fill(this.contentLeft, listY, this.contentLeft + this.panelWidth,
                    listY + visible * VALUE_HEIGHT + 2, 0xFF303030);
            for (int i = 0; i < visible; i++) {
                int valueIndex = this.dropdownScroll + i;
                if (valueIndex >= values.size()) {
                    break;
                }
                int y = listY + 1 + i * VALUE_HEIGHT;
                boolean hover = mouseX >= this.contentLeft && mouseX < this.contentLeft + this.panelWidth
                        && mouseY >= y && mouseY < y + VALUE_HEIGHT;
                if (hover) {
                    overlay.fill(this.contentLeft, y, this.contentLeft + this.panelWidth,
                            y + VALUE_HEIGHT, 0xFF3A6EA5);
                }
                overlay.text(String.valueOf(values.get(valueIndex)),
                        this.contentLeft + 6, y + 5, 0xFFFFFFFF, false);
            }
        }

        drawButton(overlay, this.cancelX, this.buttonY, 58, 20,
                tr("litematlist.preview.fill.cancel"), mouseX, mouseY);
        drawButton(overlay, this.confirmX, this.buttonY, 58, 20,
                tr("litematlist.preview.fill.confirm"), mouseX, mouseY);
    }

    private static void drawButton(PreviewOverlay26 overlay, int x, int y, int width, int height,
                                   String text, int mouseX, int mouseY) {
        boolean hover = mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
        overlay.fill(x, y, x + width, y + height, hover ? 0xFF8B8B8B : 0xFF6E6E6E);
        overlay.fill(x, y, x + width, y + 1, 0xFF000000);
        overlay.fill(x, y + height - 1, x + width, y + height, 0xFF000000);
        overlay.fill(x, y, x + 1, y + height, 0xFF000000);
        overlay.fill(x + width - 1, y, x + width, y + height, 0xFF000000);
        overlay.text(text, x + (width - overlay.textWidth(text)) / 2, y + (height - 8) / 2,
                0xFFFFFFFF, true);
    }

    private void openBlockPicker() {
        Minecraft client = Minecraft.getInstance();
        client.setScreenAndShow(new FillBlockPickerScreen(this, picked -> {
            this.state = picked;
            this.properties.clear();
            this.properties.addAll(picked.getProperties());
            this.properties.sort(Comparator.comparing(Property::getName));
            this.openProperty = -1;
            this.dropdownScroll = 0;
            client.setScreenAndShow(this);
        }));
    }

    // ==================== 输入 ====================

    @Override
    public boolean onMouseClicked(MouseButtonEvent event, boolean isDrag) {
        int mouseX = (int) event.x();
        int mouseY = (int) event.y();

        if (mouseX >= this.changeX && mouseX < this.changeX + this.changeWidth
                && mouseY >= this.changeY && mouseY < this.changeY + 20) {
            openBlockPicker();
            return true;
        }

        if (this.previewWidget != null && mouseX >= this.previewLeft && mouseX < this.previewLeft + PREVIEW_WIDTH
                && mouseY >= this.previewTop && mouseY < this.previewTop + PREVIEW_HEIGHT) {
            this.previewWidget.compactMouseClicked(event, isDrag);
            return true;
        }

        return handleGuiClick(mouseX, mouseY, event.button());
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (this.previewWidget != null) {
            this.previewWidget.compactMouseReleased(event);
        }
        return super.mouseReleased(event);
    }

    private boolean handleGuiClick(int mouseX, int mouseY, int button) {
        if (mouseX >= this.cancelX && mouseX < this.cancelX + 58
                && mouseY >= this.buttonY && mouseY < this.buttonY + 20) {
            Minecraft.getInstance().setScreenAndShow(this.parent);
            return true;
        }
        if (mouseX >= this.confirmX && mouseX < this.confirmX + 58
                && mouseY >= this.buttonY && mouseY < this.buttonY + 20) {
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
                if (mouseX >= this.contentLeft && mouseX < this.contentLeft + this.panelWidth
                        && mouseY >= y && mouseY < y + VALUE_HEIGHT) {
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
            if (mouseX >= this.contentLeft && mouseX < this.contentLeft + this.panelWidth
                    && mouseY >= y && mouseY < y + 18) {
                this.openProperty = this.openProperty == index ? -1 : index;
                this.dropdownScroll = 0;
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (this.previewWidget != null && mouseX >= this.previewLeft && mouseX < this.previewLeft + PREVIEW_WIDTH
                && mouseY >= this.previewTop && mouseY < this.previewTop + PREVIEW_HEIGHT) {
            return this.previewWidget.compactMouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
        }
        if (this.openProperty >= 0 && this.openProperty < this.properties.size()) {
            int size = this.properties.get(this.openProperty).getPossibleValues().size();
            int maxScroll = Math.max(0, size - MAX_VISIBLE_VALUES);
            this.dropdownScroll = Math.max(0, Math.min(maxScroll,
                    this.dropdownScroll - (int) Math.signum(verticalAmount)));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == 256) {
            Minecraft.getInstance().setScreenAndShow(this.parent);
            return true;
        }
        return super.keyPressed(event);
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
    private static <T extends Comparable<T>> BlockState withValue(BlockState state, Property<T> property, Object value) {
        return state.setValue(property, (T) value);
    }

    private static String tr(String key) {
        return com.litematlist.I18n.tr(key);
    }
}
//#else
package com.litematlist.preview;

import fi.dy.masa.litematica.schematic.LitematicaSchematic;
import fi.dy.masa.litematica.selection.AreaSelection;
import fi.dy.masa.litematica.selection.Box;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.render.GuiContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

/**
 * 26.x 填充工具：方块特殊属性配置界面。
 * 左侧属性列表，右侧为可拖拽旋转的内嵌 3D 单方块预览。
 */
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

    public FillBlockStateConfigScreen(Screen parent, BlockState initial, Consumer<BlockState> onConfirm) {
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
        this.changeLabel = tr("litematlist.preview.fill.change_block");
        this.changeWidth = Math.min(PREVIEW_WIDTH, this.font.width(this.changeLabel) + 20);
        this.changeX = this.previewLeft + (PREVIEW_WIDTH - this.changeWidth) / 2;
        this.changeY = this.contentTop;

        this.previewFile = Minecraft.getInstance().gameDirectory.toPath()
                .resolve("config").resolve("litematlist").resolve("fill_preview_block.litematic");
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
            this.previewCache.evict(this.previewFile);
            this.previewWidget = new SchematicPreviewWidget(this.previewCache, true, null);
            this.previewWidget.setCompactPreview(true);
            this.previewWidget.setSchematic(this.previewFile);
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
            schematic.writeToFile(this.previewFile.getParent(),
                    this.previewFile.getFileName().toString(), true);
        } catch (Exception e) {
            com.litematlist.LitematListMod.LOGGER.warn("[FillTool] 生成方块预览 litematic 失败", e);
        }
    }

    @Override
//#if MC == 260400
    public void extractRenderState(GuiGraphicsExtractor gfx) {
        int mouseX = gfx.mouseX();
        int mouseY = gfx.mouseY();
        float partialTicks = gfx.partialTicks();
        this.extractBackground(gfx);
        super.extractRenderState(gfx);
//#else
    public void extractRenderState(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTicks) {
        this.extractBackground(gfx, mouseX, mouseY, partialTicks);
        super.extractRenderState(gfx, mouseX, mouseY, partialTicks);
//#endif
        GuiContext ctx = GuiContext.fromGuiGraphics(gfx);
        PreviewOverlay26 overlay = new PreviewOverlay26(ctx);

        String blockId = BuiltInRegistries.BLOCK.getKey(this.state.getBlock()).toString();
        overlay.text(blockId, this.contentLeft, this.contentTop, 0xFFFFFFFF, false);

        drawButton(overlay, this.changeX, this.changeY, this.changeWidth, 20,
                this.changeLabel, mouseX, mouseY);

        if (this.previewWidget != null) {
            this.previewWidget.renderPreviewAndOverlay(gfx, this.previewLeft, this.previewTop,
                    PREVIEW_WIDTH, PREVIEW_HEIGHT);
        }
        overlay.fill(this.previewLeft, this.previewTop, this.previewLeft + PREVIEW_WIDTH,
                this.previewTop + 1, 0xFF55FFFF);
        overlay.text(tr("litematlist.preview.fill.drag_hint"),
                this.previewLeft + 4, this.previewTop + PREVIEW_HEIGHT - 12, 0xFFAAAAAA, false);

        for (int index = 0; index < this.properties.size(); index++) {
            Property<?> property = this.properties.get(index);
            int x = this.contentLeft;
            int y = this.previewTop + index * ROW_HEIGHT;
            boolean hover = mouseX >= x && mouseX < x + this.panelWidth && mouseY >= y && mouseY < y + 18;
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
            overlay.fill(this.contentLeft, listY, this.contentLeft + this.panelWidth,
                    listY + visible * VALUE_HEIGHT + 2, 0xFF303030);
            for (int i = 0; i < visible; i++) {
                int valueIndex = this.dropdownScroll + i;
                if (valueIndex >= values.size()) {
                    break;
                }
                int y = listY + 1 + i * VALUE_HEIGHT;
                boolean hover = mouseX >= this.contentLeft && mouseX < this.contentLeft + this.panelWidth
                        && mouseY >= y && mouseY < y + VALUE_HEIGHT;
                if (hover) {
                    overlay.fill(this.contentLeft, y, this.contentLeft + this.panelWidth,
                            y + VALUE_HEIGHT, 0xFF3A6EA5);
                }
                overlay.text(String.valueOf(values.get(valueIndex)),
                        this.contentLeft + 6, y + 5, 0xFFFFFFFF, false);
            }
        }

        drawButton(overlay, this.cancelX, this.buttonY, 58, 20,
                tr("litematlist.preview.fill.cancel"), mouseX, mouseY);
        drawButton(overlay, this.confirmX, this.buttonY, 58, 20,
                tr("litematlist.preview.fill.confirm"), mouseX, mouseY);
    }

    private static void drawButton(PreviewOverlay26 overlay, int x, int y, int width, int height,
                                   String text, int mouseX, int mouseY) {
        boolean hover = mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
        overlay.fill(x, y, x + width, y + height, hover ? 0xFF8B8B8B : 0xFF6E6E6E);
        overlay.fill(x, y, x + width, y + 1, 0xFF000000);
        overlay.fill(x, y + height - 1, x + width, y + height, 0xFF000000);
        overlay.fill(x, y, x + 1, y + height, 0xFF000000);
        overlay.fill(x + width - 1, y, x + width, y + height, 0xFF000000);
        overlay.text(text, x + (width - overlay.textWidth(text)) / 2, y + (height - 8) / 2,
                0xFFFFFFFF, true);
    }

    private void openBlockPicker() {
        Minecraft client = Minecraft.getInstance();
        client.gui.setScreen(new FillBlockPickerScreen(this, picked -> {
            this.state = picked;
            this.properties.clear();
            this.properties.addAll(picked.getProperties());
            this.properties.sort(Comparator.comparing(Property::getName));
            this.openProperty = -1;
            this.dropdownScroll = 0;
            client.gui.setScreen(this);
        }));
    }

    // ==================== 输入 ====================

    @Override
    public boolean onMouseClicked(MouseButtonEvent event, boolean isDrag) {
        int mouseX = (int) event.x();
        int mouseY = (int) event.y();

        if (mouseX >= this.changeX && mouseX < this.changeX + this.changeWidth
                && mouseY >= this.changeY && mouseY < this.changeY + 20) {
            openBlockPicker();
            return true;
        }

        if (this.previewWidget != null && mouseX >= this.previewLeft && mouseX < this.previewLeft + PREVIEW_WIDTH
                && mouseY >= this.previewTop && mouseY < this.previewTop + PREVIEW_HEIGHT) {
            this.previewWidget.compactMouseClicked(event, isDrag);
            return true;
        }

        return handleGuiClick(mouseX, mouseY, event.button());
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (this.previewWidget != null) {
            this.previewWidget.compactMouseReleased(event);
        }
        return super.mouseReleased(event);
    }

    private boolean handleGuiClick(int mouseX, int mouseY, int button) {
        if (mouseX >= this.cancelX && mouseX < this.cancelX + 58
                && mouseY >= this.buttonY && mouseY < this.buttonY + 20) {
            Minecraft.getInstance().gui.setScreen(this.parent);
            return true;
        }
        if (mouseX >= this.confirmX && mouseX < this.confirmX + 58
                && mouseY >= this.buttonY && mouseY < this.buttonY + 20) {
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
                if (mouseX >= this.contentLeft && mouseX < this.contentLeft + this.panelWidth
                        && mouseY >= y && mouseY < y + VALUE_HEIGHT) {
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
            if (mouseX >= this.contentLeft && mouseX < this.contentLeft + this.panelWidth
                    && mouseY >= y && mouseY < y + 18) {
                this.openProperty = this.openProperty == index ? -1 : index;
                this.dropdownScroll = 0;
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (this.previewWidget != null && mouseX >= this.previewLeft && mouseX < this.previewLeft + PREVIEW_WIDTH
                && mouseY >= this.previewTop && mouseY < this.previewTop + PREVIEW_HEIGHT) {
            return this.previewWidget.compactMouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
        }
        if (this.openProperty >= 0 && this.openProperty < this.properties.size()) {
            int size = this.properties.get(this.openProperty).getPossibleValues().size();
            int maxScroll = Math.max(0, size - MAX_VISIBLE_VALUES);
            this.dropdownScroll = Math.max(0, Math.min(maxScroll,
                    this.dropdownScroll - (int) Math.signum(verticalAmount)));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == 256) {
            Minecraft.getInstance().gui.setScreen(this.parent);
            return true;
        }
        return super.keyPressed(event);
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
    private static <T extends Comparable<T>> BlockState withValue(BlockState state, Property<T> property, Object value) {
        return state.setValue(property, (T) value);
    }

    private static String tr(String key) {
        return com.litematlist.I18n.tr(key);
    }
}
//#endif
