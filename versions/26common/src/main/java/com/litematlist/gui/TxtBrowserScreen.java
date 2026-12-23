//#if MC == 260102
package com.litematlist.gui;

import com.litematlist.I18n;
import com.litematlist.LitematListMod;
import com.litematlist.MaterialListImporter;
import fi.dy.masa.litematica.gui.GuiSchematicBrowserBase;
import fi.dy.masa.litematica.gui.widgets.WidgetSchematicBrowser;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
import fi.dy.masa.malilib.gui.widgets.WidgetDirectoryEntry;
import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase;
import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase.DirectoryEntry;
import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase.DirectoryEntryType;
import fi.dy.masa.malilib.render.GuiContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.resources.Identifier;
import org.apache.commons.lang3.tuple.Pair;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.GpuSampler;
import org.joml.Matrix3x2f;

import java.nio.file.Path;

/**
 * txt/JSON/CSV 材料列表文件浏览器（26.2 API）。
 */
public class TxtBrowserScreen extends GuiSchematicBrowserBase {

    private final GuiBase parent;
    private MaterialListImporter.PreviewInfo previewInfo;
    private Path lastPreviewPath;
    private ButtonGeneric renameBtn;
    private String renameLabel = "";
    private final BrowserFileSelection21 fileSelection;
    private ButtonGeneric deleteBtn;
    private String deleteLabel = "";
    private int deleteX;
    private int deleteWidth;
    private int renameWidth;
    private int renameX;

    public TxtBrowserScreen(GuiBase parent) {
        super(10, 20);
        this.parent = parent;
        this.title = I18n.tr("litematlist.title.import_txt");
        this.fileSelection = new BrowserFileSelection21(this::getListWidget, getDefaultDirectory());
    }

    @Override
    public String getBrowserContext() {
        return "litematlist_txt_browser";
    }

    @Override
    public Path getDefaultDirectory() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("litematlist");
    }

    @Override
    protected WidgetSchematicBrowser createListWidget(int listX, int listY) {
        return new WidgetSchematicBrowser(listX, listY, 100, 100, this, entry -> updateRenameButtonState()) {
            @Override
            protected WidgetFileBrowserBase.FileFilter getFileFilter() {
                return FILE_FILTER;
            }

            @Override
            protected Path getRootDirectory() {
                return getDefaultDirectory();
            }

            @Override
            protected WidgetDirectoryEntry createListEntryWidget(int x, int y, int listIndex, boolean isOdd, DirectoryEntry entry) {
                return new WidgetDirectoryEntry(x, y, this.browserEntryWidth, this.getBrowserEntryHeightFor(entry),
                        isOdd, entry, listIndex, this, new CustomIconProvider(this.iconProvider)) {};
            }
        };
    }

    /** 自定义图标提供器，为 txt/json/csv 返回自定义图标，其余委托原提供器 */
    private static class CustomIconProvider implements fi.dy.masa.malilib.gui.interfaces.IFileBrowserIconProvider {
        private final fi.dy.masa.malilib.gui.interfaces.IFileBrowserIconProvider delegate;
        CustomIconProvider(fi.dy.masa.malilib.gui.interfaces.IFileBrowserIconProvider d) { this.delegate = d; }
        @Override public fi.dy.masa.malilib.gui.interfaces.IGuiIcon getIconRoot() { return delegate.getIconRoot(); }
        @Override public fi.dy.masa.malilib.gui.interfaces.IGuiIcon getIconUp() { return delegate.getIconUp(); }
        @Override public fi.dy.masa.malilib.gui.interfaces.IGuiIcon getIconCreateDirectory() { return delegate.getIconCreateDirectory(); }
        @Override public fi.dy.masa.malilib.gui.interfaces.IGuiIcon getIconSearch() { return delegate.getIconSearch(); }
        @Override public fi.dy.masa.malilib.gui.interfaces.IGuiIcon getIconDirectory() { return delegate.getIconDirectory(); }
        @Override public fi.dy.masa.malilib.gui.interfaces.IGuiIcon getIconForFile(Path file) {
            String name = file.getFileName().toString().toLowerCase();
            if (name.endsWith(".txt")) return TXT_GUI_ICON;
            if (name.endsWith(".json")) return JSON_GUI_ICON;
            if (name.endsWith(".csv")) return CSV_GUI_ICON;
            return delegate.getIconForFile(file);
        }
    }

    private static final fi.dy.masa.malilib.gui.interfaces.IGuiIcon TXT_GUI_ICON = new SimpleGuiIcon(Identifier.fromNamespaceAndPath("litematlist", "textures/gui/file_txt.png"), 12, 12);
    private static final fi.dy.masa.malilib.gui.interfaces.IGuiIcon JSON_GUI_ICON = new SimpleGuiIcon(Identifier.fromNamespaceAndPath("litematlist", "textures/gui/file_json.png"), 12, 12);
    private static final fi.dy.masa.malilib.gui.interfaces.IGuiIcon CSV_GUI_ICON = new SimpleGuiIcon(Identifier.fromNamespaceAndPath("litematlist", "textures/gui/file_csv.png"), 12, 12);

    /** 简单图标实现（对应 REF 的 SimpleGuiIcon）；TGT 渲染模型下用 BlitRenderState 绘制纹理 */
    private record SimpleGuiIcon(Identifier texture, int width, int height) implements fi.dy.masa.malilib.gui.interfaces.IGuiIcon {
        @Override public int getU() { return 0; }
        @Override public int getV() { return 0; }
        @Override public int getWidth() { return width; }
        @Override public int getHeight() { return height; }
        @Override public Identifier getTexture() { return texture; }
        @Override
        public void renderAt(GuiContext ctx, int x, int y, float zLevel, boolean enabled, boolean selected) {
            Pair<GpuTextureView, GpuSampler> pair = ctx.bindTexture(texture);
            if (pair == null) return;
            TextureSetup texSetup = TextureSetup.singleTexture(pair.getLeft(), pair.getRight());
            BlitRenderState blit = new BlitRenderState(
                    RenderPipelines.GUI_TEXTURED,
                    texSetup,
                    new Matrix3x2f(),
                    x, y, x + width, y + height,
                    0.0f, 1.0f, 0.0f, 1.0f,
                    0xFFFFFFFF,
                    null
            );
            ctx.addSimpleElementToCurrentLayer(blit);
        }
    }

    /** 只接受 .txt, .json 和 .csv 文件的过滤器（目录由基类处理，此处不重复接受） */
    private static final WidgetFileBrowserBase.FileFilter FILE_FILTER = new WidgetFileBrowserBase.FileFilter() {
        @Override
        public boolean accept(Path entry) throws java.io.IOException {
            if (java.nio.file.Files.isDirectory(entry)) return false;
            String name = entry.getFileName().toString().toLowerCase();
            return name.endsWith(".txt") || name.endsWith(".json") || name.endsWith(".csv");
        }
    };

    @Override
    public void initGui() {
        super.initGui();
        BrowserFileSelection21.fixListBottomPadding(getListWidget());

        int buttonY = this.height - 38;
        int buttonGap = 10;
        this.renameWidth = Math.max(60, Math.min(100, (this.width - 40 - buttonGap * 3) / 4));
        this.deleteWidth = this.renameWidth;
        int totalWidth = this.renameWidth * 4 + buttonGap * 3;
        int startX = Math.max(8, (this.width - totalWidth) / 2);
        this.renameX = startX + this.renameWidth + buttonGap;
        this.deleteX = startX + (this.renameWidth + buttonGap) * 2;
        int backX = startX + (this.renameWidth + buttonGap) * 3;

        ButtonGeneric importBtn = new ButtonGeneric(startX, buttonY, this.renameWidth, 20,
                I18n.tr("litematlist.button.import_this_file"));
        importBtn.setRenderDefaultBackground(true);
        this.addButton(importBtn, (IButtonActionListener) (b, mb) -> importSelected());

        // 「重命名」：未选中文件时显示为灰色（仍可点击，点击时再校验选区）
        this.renameLabel = I18n.tr("litematlist.button.rename");
        this.renameBtn = new ButtonGeneric(this.renameX, buttonY, this.renameWidth, 20, "§8" + this.renameLabel);
        this.renameBtn.setRenderDefaultBackground(true);
        this.addButton(this.renameBtn, (IButtonActionListener) (b, mb) -> renameSelected());

        // 「删除」：复选框勾选或左键选中的文件，删除前弹窗确认
        this.deleteLabel = I18n.tr("litematlist.button.delete");
        this.deleteBtn = new ButtonGeneric(this.deleteX, buttonY, this.deleteWidth, 20, "§8" + this.deleteLabel);
        this.deleteBtn.setRenderDefaultBackground(true);
        this.addButton(this.deleteBtn, (IButtonActionListener) (b, mb) -> this.fileSelection.beginDelete());

        ButtonGeneric backBtn = new ButtonGeneric(backX, buttonY, this.renameWidth, 20,
                I18n.tr("litematlist.button.back"));
        backBtn.setRenderDefaultBackground(true);
        this.addButton(backBtn, (IButtonActionListener) (b, mb) ->
                Minecraft.getInstance().setScreenAndShow(parent));
    }

    /** 当前选中的、可导入的列表文件 */
    private DirectoryEntry getSelectedFileEntry() {
        WidgetSchematicBrowser widget = getListWidget();
        if (widget == null) return null;
        DirectoryEntry entry = widget.getLastSelectedEntry();
        if (entry == null || entry.getType() != DirectoryEntryType.FILE) return null;
        String lower = entry.getDisplayName().toLowerCase();
        if (lower.endsWith(".txt") || lower.endsWith(".json") || lower.endsWith(".csv")) {
            return entry;
        }
        return null;
    }

    /** 重命名选中的列表文件（保留扩展名） */
    private void renameSelected() {
        DirectoryEntry entry = getSelectedFileEntry();
        if (entry == null) return;
        Path oldPath = entry.getFullPath();
        String oldFileName = oldPath.getFileName().toString();
        int dot = oldFileName.lastIndexOf('.');
        String oldBaseName = dot > 0 ? oldFileName.substring(0, dot) : oldFileName;
        Minecraft.getInstance().setScreenAndShow(new RenameScreen(this, oldBaseName, newName -> {
            String finalName = buildRenamedFileName(oldFileName, newName);
            try {
                java.nio.file.Files.move(oldPath, oldPath.resolveSibling(finalName));
                MaterialListScreen.onLocalFileRenamed(oldPath, oldPath.resolveSibling(finalName));
                LitematListMod.LOGGER.info("[TxtBrowserScreen] 已重命名: {} -> {}", oldPath, finalName);
            } catch (Exception e) {
                LitematListMod.LOGGER.warn("[TxtBrowserScreen] 重命名失败: {} -> {}", oldPath, finalName, e);
            }
            previewInfo = null;
            lastPreviewPath = null;
        }));
    }

    /** 保留原扩展名，并替换 Windows 非法文件名字符 */
    private static String buildRenamedFileName(String oldFileName, String newName) {
        String cleaned = newName.trim().replaceAll("[\\\\/:*?\"<>|]", "_");
        int dot = oldFileName.lastIndexOf('.');
        String ext = dot > 0 ? oldFileName.substring(dot) : "";
        if (!ext.isEmpty() && !cleaned.toLowerCase().endsWith(ext.toLowerCase())) {
            cleaned += ext;
        }
        return cleaned;
    }

    private void updateRenameButtonState() {
        if (this.renameBtn == null) return;
        boolean available = getSelectedFileEntry() != null;
        this.renameBtn.setEnabled(available);
        this.renameBtn.setDisplayString(available ? this.renameLabel : "§8" + this.renameLabel);
    }

    private boolean isRenameButtonHovered(int mouseX, int mouseY) {
        int y = this.height - 38;
        return mouseX >= this.renameX && mouseX <= this.renameX + this.renameWidth
                && mouseY >= y && mouseY <= y + 20;
    }

    private boolean isDeleteButtonHovered(int mouseX, int mouseY) {
        int y = this.height - 38;
        return mouseX >= this.deleteX && mouseX <= this.deleteX + this.deleteWidth
                && mouseY >= y && mouseY <= y + 20;
    }

    private void updateDeleteButtonState() {
        if (this.deleteBtn == null) return;
        boolean available = this.fileSelection.hasSelectedFiles();
        this.deleteBtn.setEnabled(available);
        this.deleteBtn.setDisplayString(available ? this.deleteLabel : "§8" + this.deleteLabel);
    }

    @Override
    public boolean onMouseClicked(MouseButtonEvent event, boolean isDrag) {
        if (this.fileSelection.onMouseClicked(event.x(), event.y(), event.button())) {
            return true;
        }
        if (event.button() == 0 && isDeleteButtonHovered((int) event.x(), (int) event.y())
                && this.fileSelection.hasSelectedFiles()) {
            this.fileSelection.beginDelete();
            return true;
        }
        if (event.button() == 0 && isRenameButtonHovered((int) event.x(), (int) event.y())
                && getSelectedFileEntry() != null) {
            renameSelected();
            return true;
        }
        return super.onMouseClicked(event, isDrag);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (this.fileSelection.onMouseReleased(event.x(), event.y(), event.button())) {
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (this.fileSelection.onKeyPressed(event.key())) {
            return true;
        }
        if (event.key() == 256) { // ESC
            // 优先让文件浏览器处理：搜索框开启时 ESC 先关闭搜索，而非退出本界面
            WidgetSchematicBrowser widget = getListWidget();
            if (widget != null && widget.onKeyTyped(event)) {
                return true;
            }
            // 搜索框未消费 ESC → 返回上一级菜单
            Minecraft.getInstance().setScreenAndShow(parent);
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTicks) {
        GuiContext ctx = GuiContext.fromGuiGraphics(gfx);
        this.extractBackground(gfx, mouseX, mouseY, partialTicks);
        super.extractRenderState(gfx, mouseX, mouseY, partialTicks);
        // 选中文件后才允许重命名
        updateRenameButtonState();
        updateDeleteButtonState();
        drawPreviewInfo(ctx);
        this.fileSelection.render(ctx, mouseX, mouseY);
    }

    private void drawPreviewInfo(GuiContext ctx) {
        WidgetSchematicBrowser widget = getListWidget();
        if (widget == null) return;

        int panelW = 178;
        int panelX = this.width - panelW;
        int panelY = 20;
        int panelH = this.height - 80;

        ctx.fill(panelX, panelY, panelX + panelW, panelY + panelH, 0x60000000);
        ctx.fill(panelX + 1, panelY + 1, panelX + panelW - 1, panelY + panelH - 1, 0x40000000);

        ctx.drawCenteredString(this.font,
                I18n.tr("litematlist.title.preview_info"),
                panelX + panelW / 2, panelY + 6, 0xFFFFFFFF);
        ctx.fill(panelX + 8, panelY + 20, panelX + panelW - 8, panelY + 21, 0x40FFFFFF);

        DirectoryEntry entry = widget.getLastSelectedEntry();
        if (entry != null && entry.getType() == DirectoryEntryType.FILE) {
            String name = entry.getDisplayName();
            String lowerName = name.toLowerCase();
            if (lowerName.endsWith(".txt") || lowerName.endsWith(".json") || lowerName.endsWith(".csv")) {
                Path path = entry.getFullPath();
                if (previewInfo == null || !path.equals(lastPreviewPath)) {
                    previewInfo = MaterialListImporter.parsePreview(path);
                    lastPreviewPath = path;
                }
                if (previewInfo != null) {
                    int x = panelX + 12;
                    int y = panelY + 30;
                    int maxTextWidth = panelW - 24;
                    int color = 0xFFAAAAAA;

                    String nameText = I18n.tr("litematlist.preview.name") + ": " + previewInfo.schematicName();
                    nameText = trimToWidth(nameText, maxTextWidth);
                    ctx.drawString(this.font, nameText, x, y, color);

                    ctx.drawString(this.font,
                            I18n.tr("litematlist.preview.total") + ": " + previewInfo.totalItems(),
                            x, y + 13, color);
                    ctx.drawString(this.font,
                            I18n.tr("litematlist.preview.missing") + ": " + previewInfo.totalMissing(),
                            x, y + 26, color);
                } else {
                    ctx.drawString(this.font,
                            I18n.tr("litematlist.import.error"),
                            panelX + 12, panelY + 30, 0xFFFF5555);
                }
            }
        } else {
            previewInfo = null;
            ctx.drawString(this.font,
                    I18n.tr("litematlist.preview.name") + ": ---",
                    panelX + 12, panelY + 30, 0xFF666666);
        }
    }

    private String trimToWidth(String text, int maxWidth) {
        if (this.font.width(text) > maxWidth) {
            return this.font.plainSubstrByWidth(text, maxWidth - 10) + "...";
        }
        return text;
    }

    private void importSelected() {
        WidgetSchematicBrowser widget = getListWidget();
        if (widget == null) {
            LitematListMod.LOGGER.warn("[TxtBrowserScreen] widget is null");
            return;
        }

        DirectoryEntry entry = widget.getLastSelectedEntry();
        if (entry == null) {
            // 尝试从当前条目列表中获取
            var entries = widget.getCurrentEntries();
            if (entries != null && !entries.isEmpty()) {
                for (var e : entries) {
                    if (e.getType() == DirectoryEntryType.FILE) {
                        String lowerName = e.getDisplayName().toLowerCase();
                        if (lowerName.endsWith(".txt") || lowerName.endsWith(".json") || lowerName.endsWith(".csv")) {
                            entry = e;
                            break;
                        }
                    }
                }
            }
        }

        if (entry == null) {
            LitematListMod.LOGGER.warn("[TxtBrowserScreen] 未选中任何条目");
            return;
        }

        if (entry.getType() != DirectoryEntryType.FILE) {
            LitematListMod.LOGGER.warn("[TxtBrowserScreen] 选中的不是文件: {}", entry.getDisplayName());
            return;
        }

        String name = entry.getDisplayName();
        String lowerName = name.toLowerCase();
        if (!lowerName.endsWith(".txt") && !lowerName.endsWith(".json") && !lowerName.endsWith(".csv")) {
            LitematListMod.LOGGER.warn("[TxtBrowserScreen] 选中文件不是 .txt 或 .json 或 .csv: {}", name);
            return;
        }

        Path path = entry.getFullPath();
        LitematListMod.LOGGER.info("[TxtBrowserScreen] 开始导入: {}", path);

        MaterialListImporter.ImportResult result = MaterialListImporter.importFromFile(path);
        if (result != null) {
            MaterialListScreen.addEntry(result.schematicName(), path, false);
            MaterialDataStore.cacheMaterialList(path, result.materials());
            LitematListMod.LOGGER.info("[TxtBrowserScreen] 导入成功: {}, {} 种物品", result.schematicName(), result.materials().size());
            Minecraft.getInstance().setScreenAndShow(new MaterialListScreen());
        } else {
            LitematListMod.LOGGER.warn("[TxtBrowserScreen] 导入失败: 格式不符或物品验证失败: {}", path);
            MaterialListScreen.setError(I18n.tr("litematlist.import.error"));
            Minecraft.getInstance().setScreenAndShow(new MaterialListScreen());
        }
    }
}
//#elseif MC == 260200
package com.litematlist.gui;

import com.litematlist.I18n;
import com.litematlist.LitematListMod;
import com.litematlist.MaterialListImporter;
import fi.dy.masa.litematica.gui.GuiSchematicBrowserBase;
import fi.dy.masa.litematica.gui.widgets.WidgetSchematicBrowser;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
import fi.dy.masa.malilib.gui.widgets.WidgetDirectoryEntry;
import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase;
import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase.DirectoryEntry;
import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase.DirectoryEntryType;
import fi.dy.masa.malilib.render.GuiContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.resources.Identifier;
import org.apache.commons.lang3.tuple.Pair;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.GpuSampler;
import org.joml.Matrix3x2f;

import java.nio.file.Path;

/**
 * txt/JSON/CSV 材料列表文件浏览器（26.2 API）。
 */
public class TxtBrowserScreen extends GuiSchematicBrowserBase {

    private final GuiBase parent;
    private MaterialListImporter.PreviewInfo previewInfo;
    private Path lastPreviewPath;
    private ButtonGeneric renameBtn;
    private String renameLabel = "";
    private final BrowserFileSelection21 fileSelection;
    private ButtonGeneric deleteBtn;
    private String deleteLabel = "";
    private int deleteX;
    private int deleteWidth;
    private int renameWidth;
    private int renameX;

    public TxtBrowserScreen(GuiBase parent) {
        super(10, 20);
        this.parent = parent;
        this.title = I18n.tr("litematlist.title.import_txt");
        this.fileSelection = new BrowserFileSelection21(this::getListWidget, getDefaultDirectory());
    }

    @Override
    public String getBrowserContext() {
        return "litematlist_txt_browser";
    }

    @Override
    public Path getDefaultDirectory() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("litematlist");
    }

    @Override
    protected WidgetSchematicBrowser createListWidget(int listX, int listY) {
        return new WidgetSchematicBrowser(listX, listY, 100, 100, this, entry -> updateRenameButtonState()) {
            @Override
            protected WidgetFileBrowserBase.FileFilter getFileFilter() {
                return FILE_FILTER;
            }

            @Override
            protected Path getRootDirectory() {
                return getDefaultDirectory();
            }

            @Override
            protected WidgetDirectoryEntry createListEntryWidget(int x, int y, int listIndex, boolean isOdd, DirectoryEntry entry) {
                return new WidgetDirectoryEntry(x, y, this.browserEntryWidth, this.getBrowserEntryHeightFor(entry),
                        isOdd, entry, listIndex, this, new CustomIconProvider(this.iconProvider)) {};
            }
        };
    }

    /** 自定义图标提供器，为 txt/json/csv 返回自定义图标，其余委托原提供器 */
    private static class CustomIconProvider implements fi.dy.masa.malilib.gui.interfaces.IFileBrowserIconProvider {
        private final fi.dy.masa.malilib.gui.interfaces.IFileBrowserIconProvider delegate;
        CustomIconProvider(fi.dy.masa.malilib.gui.interfaces.IFileBrowserIconProvider d) { this.delegate = d; }
        @Override public fi.dy.masa.malilib.gui.interfaces.IGuiIcon getIconRoot() { return delegate.getIconRoot(); }
        @Override public fi.dy.masa.malilib.gui.interfaces.IGuiIcon getIconUp() { return delegate.getIconUp(); }
        @Override public fi.dy.masa.malilib.gui.interfaces.IGuiIcon getIconCreateDirectory() { return delegate.getIconCreateDirectory(); }
        @Override public fi.dy.masa.malilib.gui.interfaces.IGuiIcon getIconSearch() { return delegate.getIconSearch(); }
        @Override public fi.dy.masa.malilib.gui.interfaces.IGuiIcon getIconDirectory() { return delegate.getIconDirectory(); }
        @Override public fi.dy.masa.malilib.gui.interfaces.IGuiIcon getIconForFile(Path file) {
            String name = file.getFileName().toString().toLowerCase();
            if (name.endsWith(".txt")) return TXT_GUI_ICON;
            if (name.endsWith(".json")) return JSON_GUI_ICON;
            if (name.endsWith(".csv")) return CSV_GUI_ICON;
            return delegate.getIconForFile(file);
        }
    }

    private static final fi.dy.masa.malilib.gui.interfaces.IGuiIcon TXT_GUI_ICON = new SimpleGuiIcon(Identifier.fromNamespaceAndPath("litematlist", "textures/gui/file_txt.png"), 12, 12);
    private static final fi.dy.masa.malilib.gui.interfaces.IGuiIcon JSON_GUI_ICON = new SimpleGuiIcon(Identifier.fromNamespaceAndPath("litematlist", "textures/gui/file_json.png"), 12, 12);
    private static final fi.dy.masa.malilib.gui.interfaces.IGuiIcon CSV_GUI_ICON = new SimpleGuiIcon(Identifier.fromNamespaceAndPath("litematlist", "textures/gui/file_csv.png"), 12, 12);

    /** 简单图标实现（对应 REF 的 SimpleGuiIcon）；TGT 渲染模型下用 BlitRenderState 绘制纹理 */
    private record SimpleGuiIcon(Identifier texture, int width, int height) implements fi.dy.masa.malilib.gui.interfaces.IGuiIcon {
        @Override public int getU() { return 0; }
        @Override public int getV() { return 0; }
        @Override public int getWidth() { return width; }
        @Override public int getHeight() { return height; }
        @Override public Identifier getTexture() { return texture; }
        @Override
        public void renderAt(GuiContext ctx, int x, int y, float zLevel, boolean enabled, boolean selected) {
            Pair<GpuTextureView, GpuSampler> pair = ctx.bindTexture(texture);
            if (pair == null) return;
            TextureSetup texSetup = TextureSetup.singleTexture(pair.getLeft(), pair.getRight());
            BlitRenderState blit = new BlitRenderState(
                    RenderPipelines.GUI_TEXTURED,
                    texSetup,
                    new Matrix3x2f(),
                    x, y, x + width, y + height,
                    0.0f, 1.0f, 0.0f, 1.0f,
                    0xFFFFFFFF,
                    null
            );
            ctx.addSimpleElementToCurrentLayer(blit);
        }
    }

    /** 只接受 .txt, .json 和 .csv 文件的过滤器（目录由基类处理，此处不重复接受） */
    private static final WidgetFileBrowserBase.FileFilter FILE_FILTER = new WidgetFileBrowserBase.FileFilter() {
        @Override
        public boolean accept(Path entry) throws java.io.IOException {
            if (java.nio.file.Files.isDirectory(entry)) return false;
            String name = entry.getFileName().toString().toLowerCase();
            return name.endsWith(".txt") || name.endsWith(".json") || name.endsWith(".csv");
        }
    };

    @Override
    public void initGui() {
        super.initGui();
        BrowserFileSelection21.fixListBottomPadding(getListWidget());

        int buttonY = this.height - 38;
        int buttonGap = 10;
        this.renameWidth = Math.max(60, Math.min(100, (this.width - 40 - buttonGap * 3) / 4));
        this.deleteWidth = this.renameWidth;
        int totalWidth = this.renameWidth * 4 + buttonGap * 3;
        int startX = Math.max(8, (this.width - totalWidth) / 2);
        this.renameX = startX + this.renameWidth + buttonGap;
        this.deleteX = startX + (this.renameWidth + buttonGap) * 2;
        int backX = startX + (this.renameWidth + buttonGap) * 3;

        ButtonGeneric importBtn = new ButtonGeneric(startX, buttonY, this.renameWidth, 20,
                I18n.tr("litematlist.button.import_this_file"));
        importBtn.setRenderDefaultBackground(true);
        this.addButton(importBtn, (IButtonActionListener) (b, mb) -> importSelected());

        // 「重命名」：未选中文件时显示为灰色（仍可点击，点击时再校验选区）
        this.renameLabel = I18n.tr("litematlist.button.rename");
        this.renameBtn = new ButtonGeneric(this.renameX, buttonY, this.renameWidth, 20, "§8" + this.renameLabel);
        this.renameBtn.setRenderDefaultBackground(true);
        this.addButton(this.renameBtn, (IButtonActionListener) (b, mb) -> renameSelected());

        // 「删除」：复选框勾选或左键选中的文件，删除前弹窗确认
        this.deleteLabel = I18n.tr("litematlist.button.delete");
        this.deleteBtn = new ButtonGeneric(this.deleteX, buttonY, this.deleteWidth, 20, "§8" + this.deleteLabel);
        this.deleteBtn.setRenderDefaultBackground(true);
        this.addButton(this.deleteBtn, (IButtonActionListener) (b, mb) -> this.fileSelection.beginDelete());

        ButtonGeneric backBtn = new ButtonGeneric(backX, buttonY, this.renameWidth, 20,
                I18n.tr("litematlist.button.back"));
        backBtn.setRenderDefaultBackground(true);
        this.addButton(backBtn, (IButtonActionListener) (b, mb) ->
                Minecraft.getInstance().setScreenAndShow(parent));
    }

    /** 当前选中的、可导入的列表文件 */
    private DirectoryEntry getSelectedFileEntry() {
        WidgetSchematicBrowser widget = getListWidget();
        if (widget == null) return null;
        DirectoryEntry entry = widget.getLastSelectedEntry();
        if (entry == null || entry.getType() != DirectoryEntryType.FILE) return null;
        String lower = entry.getDisplayName().toLowerCase();
        if (lower.endsWith(".txt") || lower.endsWith(".json") || lower.endsWith(".csv")) {
            return entry;
        }
        return null;
    }

    /** 重命名选中的列表文件（保留扩展名） */
    private void renameSelected() {
        DirectoryEntry entry = getSelectedFileEntry();
        if (entry == null) return;
        Path oldPath = entry.getFullPath();
        String oldFileName = oldPath.getFileName().toString();
        int dot = oldFileName.lastIndexOf('.');
        String oldBaseName = dot > 0 ? oldFileName.substring(0, dot) : oldFileName;
        Minecraft.getInstance().setScreenAndShow(new RenameScreen(this, oldBaseName, newName -> {
            String finalName = buildRenamedFileName(oldFileName, newName);
            try {
                java.nio.file.Files.move(oldPath, oldPath.resolveSibling(finalName));
                MaterialListScreen.onLocalFileRenamed(oldPath, oldPath.resolveSibling(finalName));
                LitematListMod.LOGGER.info("[TxtBrowserScreen] 已重命名: {} -> {}", oldPath, finalName);
            } catch (Exception e) {
                LitematListMod.LOGGER.warn("[TxtBrowserScreen] 重命名失败: {} -> {}", oldPath, finalName, e);
            }
            previewInfo = null;
            lastPreviewPath = null;
        }));
    }

    /** 保留原扩展名，并替换 Windows 非法文件名字符 */
    private static String buildRenamedFileName(String oldFileName, String newName) {
        String cleaned = newName.trim().replaceAll("[\\\\/:*?\"<>|]", "_");
        int dot = oldFileName.lastIndexOf('.');
        String ext = dot > 0 ? oldFileName.substring(dot) : "";
        if (!ext.isEmpty() && !cleaned.toLowerCase().endsWith(ext.toLowerCase())) {
            cleaned += ext;
        }
        return cleaned;
    }

    private void updateRenameButtonState() {
        if (this.renameBtn == null) return;
        boolean available = getSelectedFileEntry() != null;
        this.renameBtn.setEnabled(available);
        this.renameBtn.setDisplayString(available ? this.renameLabel : "§8" + this.renameLabel);
    }

    private boolean isRenameButtonHovered(int mouseX, int mouseY) {
        int y = this.height - 38;
        return mouseX >= this.renameX && mouseX <= this.renameX + this.renameWidth
                && mouseY >= y && mouseY <= y + 20;
    }

    private boolean isDeleteButtonHovered(int mouseX, int mouseY) {
        int y = this.height - 38;
        return mouseX >= this.deleteX && mouseX <= this.deleteX + this.deleteWidth
                && mouseY >= y && mouseY <= y + 20;
    }

    private void updateDeleteButtonState() {
        if (this.deleteBtn == null) return;
        boolean available = this.fileSelection.hasSelectedFiles();
        this.deleteBtn.setEnabled(available);
        this.deleteBtn.setDisplayString(available ? this.deleteLabel : "§8" + this.deleteLabel);
    }

    @Override
    public boolean onMouseClicked(MouseButtonEvent event, boolean isDrag) {
        if (this.fileSelection.onMouseClicked(event.x(), event.y(), event.button())) {
            return true;
        }
        if (event.button() == 0 && isDeleteButtonHovered((int) event.x(), (int) event.y())
                && this.fileSelection.hasSelectedFiles()) {
            this.fileSelection.beginDelete();
            return true;
        }
        if (event.button() == 0 && isRenameButtonHovered((int) event.x(), (int) event.y())
                && getSelectedFileEntry() != null) {
            renameSelected();
            return true;
        }
        return super.onMouseClicked(event, isDrag);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (this.fileSelection.onMouseReleased(event.x(), event.y(), event.button())) {
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (this.fileSelection.onKeyPressed(event.key())) {
            return true;
        }
        if (event.key() == 256) { // ESC
            // 优先让文件浏览器处理：搜索框开启时 ESC 先关闭搜索，而非退出本界面
            WidgetSchematicBrowser widget = getListWidget();
            if (widget != null && widget.onKeyTyped(event)) {
                return true;
            }
            // 搜索框未消费 ESC → 返回上一级菜单
            Minecraft.getInstance().setScreenAndShow(parent);
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTicks) {
        GuiContext ctx = GuiContext.fromGuiGraphics(gfx);
        this.extractBackground(gfx, mouseX, mouseY, partialTicks);
        super.extractRenderState(gfx, mouseX, mouseY, partialTicks);
        // 选中文件后才允许重命名
        updateRenameButtonState();
        updateDeleteButtonState();
        drawPreviewInfo(ctx);
        this.fileSelection.render(ctx, mouseX, mouseY);
    }

    private void drawPreviewInfo(GuiContext ctx) {
        WidgetSchematicBrowser widget = getListWidget();
        if (widget == null) return;

        int panelW = 178;
        int panelX = this.width - panelW;
        int panelY = 20;
        int panelH = this.height - 80;

        ctx.fill(panelX, panelY, panelX + panelW, panelY + panelH, 0x60000000);
        ctx.fill(panelX + 1, panelY + 1, panelX + panelW - 1, panelY + panelH - 1, 0x40000000);

        ctx.drawCenteredString(this.font,
                I18n.tr("litematlist.title.preview_info"),
                panelX + panelW / 2, panelY + 6, 0xFFFFFFFF);
        ctx.fill(panelX + 8, panelY + 20, panelX + panelW - 8, panelY + 21, 0x40FFFFFF);

        DirectoryEntry entry = widget.getLastSelectedEntry();
        if (entry != null && entry.getType() == DirectoryEntryType.FILE) {
            String name = entry.getDisplayName();
            String lowerName = name.toLowerCase();
            if (lowerName.endsWith(".txt") || lowerName.endsWith(".json") || lowerName.endsWith(".csv")) {
                Path path = entry.getFullPath();
                if (previewInfo == null || !path.equals(lastPreviewPath)) {
                    previewInfo = MaterialListImporter.parsePreview(path);
                    lastPreviewPath = path;
                }
                if (previewInfo != null) {
                    int x = panelX + 12;
                    int y = panelY + 30;
                    int maxTextWidth = panelW - 24;
                    int color = 0xFFAAAAAA;

                    String nameText = I18n.tr("litematlist.preview.name") + ": " + previewInfo.schematicName();
                    nameText = trimToWidth(nameText, maxTextWidth);
                    ctx.drawString(this.font, nameText, x, y, color);

                    ctx.drawString(this.font,
                            I18n.tr("litematlist.preview.total") + ": " + previewInfo.totalItems(),
                            x, y + 13, color);
                    ctx.drawString(this.font,
                            I18n.tr("litematlist.preview.missing") + ": " + previewInfo.totalMissing(),
                            x, y + 26, color);
                } else {
                    ctx.drawString(this.font,
                            I18n.tr("litematlist.import.error"),
                            panelX + 12, panelY + 30, 0xFFFF5555);
                }
            }
        } else {
            previewInfo = null;
            ctx.drawString(this.font,
                    I18n.tr("litematlist.preview.name") + ": ---",
                    panelX + 12, panelY + 30, 0xFF666666);
        }
    }

    private String trimToWidth(String text, int maxWidth) {
        if (this.font.width(text) > maxWidth) {
            return this.font.plainSubstrByWidth(text, maxWidth - 10) + "...";
        }
        return text;
    }

    private void importSelected() {
        WidgetSchematicBrowser widget = getListWidget();
        if (widget == null) {
            LitematListMod.LOGGER.warn("[TxtBrowserScreen] widget is null");
            return;
        }

        DirectoryEntry entry = widget.getLastSelectedEntry();
        if (entry == null) {
            // 尝试从当前条目列表中获取
            var entries = widget.getCurrentEntries();
            if (entries != null && !entries.isEmpty()) {
                for (var e : entries) {
                    if (e.getType() == DirectoryEntryType.FILE) {
                        String lowerName = e.getDisplayName().toLowerCase();
                        if (lowerName.endsWith(".txt") || lowerName.endsWith(".json") || lowerName.endsWith(".csv")) {
                            entry = e;
                            break;
                        }
                    }
                }
            }
        }

        if (entry == null) {
            LitematListMod.LOGGER.warn("[TxtBrowserScreen] 未选中任何条目");
            return;
        }

        if (entry.getType() != DirectoryEntryType.FILE) {
            LitematListMod.LOGGER.warn("[TxtBrowserScreen] 选中的不是文件: {}", entry.getDisplayName());
            return;
        }

        String name = entry.getDisplayName();
        String lowerName = name.toLowerCase();
        if (!lowerName.endsWith(".txt") && !lowerName.endsWith(".json") && !lowerName.endsWith(".csv")) {
            LitematListMod.LOGGER.warn("[TxtBrowserScreen] 选中文件不是 .txt 或 .json 或 .csv: {}", name);
            return;
        }

        Path path = entry.getFullPath();
        LitematListMod.LOGGER.info("[TxtBrowserScreen] 开始导入: {}", path);

        MaterialListImporter.ImportResult result = MaterialListImporter.importFromFile(path);
        if (result != null) {
            MaterialListScreen.addEntry(result.schematicName(), path, false);
            MaterialDataStore.cacheMaterialList(path, result.materials());
            LitematListMod.LOGGER.info("[TxtBrowserScreen] 导入成功: {}, {} 种物品", result.schematicName(), result.materials().size());
            Minecraft.getInstance().setScreenAndShow(new MaterialListScreen());
        } else {
            LitematListMod.LOGGER.warn("[TxtBrowserScreen] 导入失败: 格式不符或物品验证失败: {}", path);
            MaterialListScreen.setError(I18n.tr("litematlist.import.error"));
            Minecraft.getInstance().setScreenAndShow(new MaterialListScreen());
        }
    }
}
//#else
package com.litematlist.gui;

import com.litematlist.I18n;
import com.litematlist.LitematListMod;
import com.litematlist.MaterialListImporter;
import fi.dy.masa.litematica.gui.GuiSchematicBrowserBase;
import fi.dy.masa.litematica.gui.widgets.WidgetSchematicBrowser;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
import fi.dy.masa.malilib.gui.widgets.WidgetDirectoryEntry;
import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase;
import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase.DirectoryEntry;
import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase.DirectoryEntryType;
import fi.dy.masa.malilib.render.GuiContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
//#if MC == 260400
import net.minecraft.client.gui.GuiPipeline;
//#else
import net.minecraft.client.renderer.RenderPipelines;
//#endif
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.resources.Identifier;
import org.apache.commons.lang3.tuple.Pair;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.renderpearl.api.textures.GpuSampler;
import org.joml.Matrix3x2f;

import java.nio.file.Path;

/**
 * txt/JSON/CSV 材料列表文件浏览器（26.2 API）。
 */
public class TxtBrowserScreen extends GuiSchematicBrowserBase {

    private final GuiBase parent;
    private MaterialListImporter.PreviewInfo previewInfo;
    private Path lastPreviewPath;
    private ButtonGeneric renameBtn;
    private String renameLabel = "";
    private final BrowserFileSelection21 fileSelection;
    private ButtonGeneric deleteBtn;
    private String deleteLabel = "";
    private int deleteX;
    private int deleteWidth;
    private int renameWidth;
    private int renameX;

    public TxtBrowserScreen(GuiBase parent) {
        super(10, 20);
        this.parent = parent;
        this.title = I18n.tr("litematlist.title.import_txt");
        this.fileSelection = new BrowserFileSelection21(this::getListWidget, getDefaultDirectory());
    }

    @Override
    public String getBrowserContext() {
        return "litematlist_txt_browser";
    }

    @Override
    public Path getDefaultDirectory() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("litematlist");
    }

    @Override
    protected WidgetSchematicBrowser createListWidget(int listX, int listY) {
        return new WidgetSchematicBrowser(listX, listY, 100, 100, this, entry -> updateRenameButtonState()) {
            @Override
            protected WidgetFileBrowserBase.FileFilter getFileFilter() {
                return FILE_FILTER;
            }

            @Override
            protected Path getRootDirectory() {
                return getDefaultDirectory();
            }

            @Override
            protected WidgetDirectoryEntry createListEntryWidget(int x, int y, int listIndex, boolean isOdd, DirectoryEntry entry) {
                return new WidgetDirectoryEntry(x, y, this.browserEntryWidth, this.getBrowserEntryHeightFor(entry),
                        isOdd, entry, listIndex, this, new CustomIconProvider(this.iconProvider)) {};
            }
        };
    }

    /** 自定义图标提供器，为 txt/json/csv 返回自定义图标，其余委托原提供器 */
    private static class CustomIconProvider implements fi.dy.masa.malilib.gui.interfaces.IFileBrowserIconProvider {
        private final fi.dy.masa.malilib.gui.interfaces.IFileBrowserIconProvider delegate;
        CustomIconProvider(fi.dy.masa.malilib.gui.interfaces.IFileBrowserIconProvider d) { this.delegate = d; }
        @Override public fi.dy.masa.malilib.gui.interfaces.IGuiIcon getIconRoot() { return delegate.getIconRoot(); }
        @Override public fi.dy.masa.malilib.gui.interfaces.IGuiIcon getIconUp() { return delegate.getIconUp(); }
        @Override public fi.dy.masa.malilib.gui.interfaces.IGuiIcon getIconCreateDirectory() { return delegate.getIconCreateDirectory(); }
        @Override public fi.dy.masa.malilib.gui.interfaces.IGuiIcon getIconSearch() { return delegate.getIconSearch(); }
        @Override public fi.dy.masa.malilib.gui.interfaces.IGuiIcon getIconDirectory() { return delegate.getIconDirectory(); }
        @Override public fi.dy.masa.malilib.gui.interfaces.IGuiIcon getIconForFile(Path file) {
            String name = file.getFileName().toString().toLowerCase();
            if (name.endsWith(".txt")) return TXT_GUI_ICON;
            if (name.endsWith(".json")) return JSON_GUI_ICON;
            if (name.endsWith(".csv")) return CSV_GUI_ICON;
            return delegate.getIconForFile(file);
        }
    }

    private static final fi.dy.masa.malilib.gui.interfaces.IGuiIcon TXT_GUI_ICON = new SimpleGuiIcon(Identifier.fromNamespaceAndPath("litematlist", "textures/gui/file_txt.png"), 12, 12);
    private static final fi.dy.masa.malilib.gui.interfaces.IGuiIcon JSON_GUI_ICON = new SimpleGuiIcon(Identifier.fromNamespaceAndPath("litematlist", "textures/gui/file_json.png"), 12, 12);
    private static final fi.dy.masa.malilib.gui.interfaces.IGuiIcon CSV_GUI_ICON = new SimpleGuiIcon(Identifier.fromNamespaceAndPath("litematlist", "textures/gui/file_csv.png"), 12, 12);

    /** 简单图标实现（对应 REF 的 SimpleGuiIcon）；TGT 渲染模型下用 BlitRenderState 绘制纹理 */
    private record SimpleGuiIcon(Identifier texture, int width, int height) implements fi.dy.masa.malilib.gui.interfaces.IGuiIcon {
        @Override public int getU() { return 0; }
        @Override public int getV() { return 0; }
        @Override public int getWidth() { return width; }
        @Override public int getHeight() { return height; }
        @Override public Identifier getTexture() { return texture; }
        @Override
//#if MC == 260400
        public void renderAt(GuiContext ctx, int x, int y, boolean enabled, boolean selected) {
//#else
        public void renderAt(GuiContext ctx, int x, int y, float zLevel, boolean enabled, boolean selected) {
//#endif
            Pair<GpuTextureView, GpuSampler> pair = ctx.bindTexture(texture);
            if (pair == null) return;
            TextureSetup texSetup = TextureSetup.singleTexture(pair.getLeft(), pair.getRight());
            BlitRenderState blit = new BlitRenderState(
//#if MC == 260400
                    GuiPipeline.TEXTURED,
//#else
                    RenderPipelines.GUI_TEXTURED,
//#endif
                    texSetup,
                    new Matrix3x2f(),
                    x, y, x + width, y + height,
                    0.0f, 1.0f, 0.0f, 1.0f,
                    0xFFFFFFFF,
                    null
            );
            ctx.addSimpleElementToCurrentLayer(blit);
        }
    }

    /** 只接受 .txt, .json 和 .csv 文件的过滤器（目录由基类处理，此处不重复接受） */
    private static final WidgetFileBrowserBase.FileFilter FILE_FILTER = new WidgetFileBrowserBase.FileFilter() {
        @Override
        public boolean accept(Path entry) throws java.io.IOException {
            if (java.nio.file.Files.isDirectory(entry)) return false;
            String name = entry.getFileName().toString().toLowerCase();
            return name.endsWith(".txt") || name.endsWith(".json") || name.endsWith(".csv");
        }
    };

    @Override
    public void initGui() {
        super.initGui();
        BrowserFileSelection21.fixListBottomPadding(getListWidget());

        int buttonY = this.height - 38;
        int buttonGap = 10;
        this.renameWidth = Math.max(60, Math.min(100, (this.width - 40 - buttonGap * 3) / 4));
        this.deleteWidth = this.renameWidth;
        int totalWidth = this.renameWidth * 4 + buttonGap * 3;
        int startX = Math.max(8, (this.width - totalWidth) / 2);
        this.renameX = startX + this.renameWidth + buttonGap;
        this.deleteX = startX + (this.renameWidth + buttonGap) * 2;
        int backX = startX + (this.renameWidth + buttonGap) * 3;

        ButtonGeneric importBtn = new ButtonGeneric(startX, buttonY, this.renameWidth, 20,
                I18n.tr("litematlist.button.import_this_file"));
        importBtn.setRenderDefaultBackground(true);
        this.addButton(importBtn, (IButtonActionListener) (b, mb) -> importSelected());

        // 「重命名」：未选中文件时显示为灰色（仍可点击，点击时再校验选区）
        this.renameLabel = I18n.tr("litematlist.button.rename");
        this.renameBtn = new ButtonGeneric(this.renameX, buttonY, this.renameWidth, 20, "§8" + this.renameLabel);
        this.renameBtn.setRenderDefaultBackground(true);
        this.addButton(this.renameBtn, (IButtonActionListener) (b, mb) -> renameSelected());

        // 「删除」：复选框勾选或左键选中的文件，删除前弹窗确认
        this.deleteLabel = I18n.tr("litematlist.button.delete");
        this.deleteBtn = new ButtonGeneric(this.deleteX, buttonY, this.deleteWidth, 20, "§8" + this.deleteLabel);
        this.deleteBtn.setRenderDefaultBackground(true);
        this.addButton(this.deleteBtn, (IButtonActionListener) (b, mb) -> this.fileSelection.beginDelete());

        ButtonGeneric backBtn = new ButtonGeneric(backX, buttonY, this.renameWidth, 20,
                I18n.tr("litematlist.button.back"));
        backBtn.setRenderDefaultBackground(true);
        this.addButton(backBtn, (IButtonActionListener) (b, mb) ->
                Minecraft.getInstance().setScreenAndShow(parent));
    }

    /** 当前选中的、可导入的列表文件 */
    private DirectoryEntry getSelectedFileEntry() {
        WidgetSchematicBrowser widget = getListWidget();
        if (widget == null) return null;
        DirectoryEntry entry = widget.getLastSelectedEntry();
        if (entry == null || entry.getType() != DirectoryEntryType.FILE) return null;
        String lower = entry.getDisplayName().toLowerCase();
        if (lower.endsWith(".txt") || lower.endsWith(".json") || lower.endsWith(".csv")) {
            return entry;
        }
        return null;
    }

    /** 重命名选中的列表文件（保留扩展名） */
    private void renameSelected() {
        DirectoryEntry entry = getSelectedFileEntry();
        if (entry == null) return;
        Path oldPath = entry.getFullPath();
        String oldFileName = oldPath.getFileName().toString();
        int dot = oldFileName.lastIndexOf('.');
        String oldBaseName = dot > 0 ? oldFileName.substring(0, dot) : oldFileName;
        Minecraft.getInstance().setScreenAndShow(new RenameScreen(this, oldBaseName, newName -> {
            String finalName = buildRenamedFileName(oldFileName, newName);
            try {
                java.nio.file.Files.move(oldPath, oldPath.resolveSibling(finalName));
                MaterialListScreen.onLocalFileRenamed(oldPath, oldPath.resolveSibling(finalName));
                LitematListMod.LOGGER.info("[TxtBrowserScreen] 已重命名: {} -> {}", oldPath, finalName);
            } catch (Exception e) {
                LitematListMod.LOGGER.warn("[TxtBrowserScreen] 重命名失败: {} -> {}", oldPath, finalName, e);
            }
            previewInfo = null;
            lastPreviewPath = null;
        }));
    }

    /** 保留原扩展名，并替换 Windows 非法文件名字符 */
    private static String buildRenamedFileName(String oldFileName, String newName) {
        String cleaned = newName.trim().replaceAll("[\\\\/:*?\"<>|]", "_");
        int dot = oldFileName.lastIndexOf('.');
        String ext = dot > 0 ? oldFileName.substring(dot) : "";
        if (!ext.isEmpty() && !cleaned.toLowerCase().endsWith(ext.toLowerCase())) {
            cleaned += ext;
        }
        return cleaned;
    }

    private void updateRenameButtonState() {
        if (this.renameBtn == null) return;
        boolean available = getSelectedFileEntry() != null;
        this.renameBtn.setEnabled(available);
        this.renameBtn.setDisplayString(available ? this.renameLabel : "§8" + this.renameLabel);
    }

    private boolean isRenameButtonHovered(int mouseX, int mouseY) {
        int y = this.height - 38;
        return mouseX >= this.renameX && mouseX <= this.renameX + this.renameWidth
                && mouseY >= y && mouseY <= y + 20;
    }

    private boolean isDeleteButtonHovered(int mouseX, int mouseY) {
        int y = this.height - 38;
        return mouseX >= this.deleteX && mouseX <= this.deleteX + this.deleteWidth
                && mouseY >= y && mouseY <= y + 20;
    }

    private void updateDeleteButtonState() {
        if (this.deleteBtn == null) return;
        boolean available = this.fileSelection.hasSelectedFiles();
        this.deleteBtn.setEnabled(available);
        this.deleteBtn.setDisplayString(available ? this.deleteLabel : "§8" + this.deleteLabel);
    }

    @Override
    public boolean onMouseClicked(MouseButtonEvent event, boolean isDrag) {
        int normalizedButton = event.button() == 1 ? 0 : event.button();
        if (this.fileSelection.onMouseClicked(event.x(), event.y(), normalizedButton)) {
            return true;
        }
        if (event.button() == 1 && isDeleteButtonHovered((int) event.x(), (int) event.y())
                && this.fileSelection.hasSelectedFiles()) {
            this.fileSelection.beginDelete();
            return true;
        }
        if (event.button() == 1 && isRenameButtonHovered((int) event.x(), (int) event.y())
                && getSelectedFileEntry() != null) {
            renameSelected();
            return true;
        }
        return super.onMouseClicked(event, isDrag);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        int normalizedButton = event.button() == 1 ? 0 : event.button();
        if (this.fileSelection.onMouseReleased(event.x(), event.y(), normalizedButton)) {
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int normalizedKey = event.key() == 41 ? 256 : event.key();
        if (this.fileSelection.onKeyPressed(normalizedKey)) {
            return true;
        }
        if (event.key() == 41) { // ESC（26.3 SDL scancode）
            // 优先让文件浏览器处理：搜索框开启时 ESC 先关闭搜索，而非退出本界面
            WidgetSchematicBrowser widget = getListWidget();
            if (widget != null && widget.onKeyTyped(event)) {
                return true;
            }
            // 搜索框未消费 ESC → 返回上一级菜单
            Minecraft.getInstance().setScreenAndShow(parent);
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
//#if MC == 260400
    public void extractRenderState(GuiGraphicsExtractor gfx) {
        int mouseX = gfx.mouseX();
        int mouseY = gfx.mouseY();
        float partialTicks = gfx.partialTicks();
//#else
    public void extractRenderState(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTicks) {
//#endif
        GuiContext ctx = GuiContext.fromGuiGraphics(gfx);
//#if MC == 260400
        this.extractBackground(gfx);
        super.extractRenderState(gfx);
//#else
        this.extractBackground(gfx, mouseX, mouseY, partialTicks);
        super.extractRenderState(gfx, mouseX, mouseY, partialTicks);
//#endif
        // 选中文件后才允许重命名
        updateRenameButtonState();
        updateDeleteButtonState();
        drawPreviewInfo(ctx);
        this.fileSelection.render(ctx, mouseX, mouseY);
    }

    private void drawPreviewInfo(GuiContext ctx) {
        WidgetSchematicBrowser widget = getListWidget();
        if (widget == null) return;

        int panelW = 178;
        int panelX = this.width - panelW;
        int panelY = 20;
        int panelH = this.height - 80;

        ctx.fill(panelX, panelY, panelX + panelW, panelY + panelH, 0x60000000);
        ctx.fill(panelX + 1, panelY + 1, panelX + panelW - 1, panelY + panelH - 1, 0x40000000);

        ctx.drawCenteredString(this.font,
                I18n.tr("litematlist.title.preview_info"),
                panelX + panelW / 2, panelY + 6, 0xFFFFFFFF);
        ctx.fill(panelX + 8, panelY + 20, panelX + panelW - 8, panelY + 21, 0x40FFFFFF);

        DirectoryEntry entry = widget.getLastSelectedEntry();
        if (entry != null && entry.getType() == DirectoryEntryType.FILE) {
            String name = entry.getDisplayName();
            String lowerName = name.toLowerCase();
            if (lowerName.endsWith(".txt") || lowerName.endsWith(".json") || lowerName.endsWith(".csv")) {
                Path path = entry.getFullPath();
                if (previewInfo == null || !path.equals(lastPreviewPath)) {
                    previewInfo = MaterialListImporter.parsePreview(path);
                    lastPreviewPath = path;
                }
                if (previewInfo != null) {
                    int x = panelX + 12;
                    int y = panelY + 30;
                    int maxTextWidth = panelW - 24;
                    int color = 0xFFAAAAAA;

                    String nameText = I18n.tr("litematlist.preview.name") + ": " + previewInfo.schematicName();
                    nameText = trimToWidth(nameText, maxTextWidth);
                    ctx.drawString(this.font, nameText, x, y, color);

                    ctx.drawString(this.font,
                            I18n.tr("litematlist.preview.total") + ": " + previewInfo.totalItems(),
                            x, y + 13, color);
                    ctx.drawString(this.font,
                            I18n.tr("litematlist.preview.missing") + ": " + previewInfo.totalMissing(),
                            x, y + 26, color);
                } else {
                    ctx.drawString(this.font,
                            I18n.tr("litematlist.import.error"),
                            panelX + 12, panelY + 30, 0xFFFF5555);
                }
            }
        } else {
            previewInfo = null;
            ctx.drawString(this.font,
                    I18n.tr("litematlist.preview.name") + ": ---",
                    panelX + 12, panelY + 30, 0xFF666666);
        }
    }

    private String trimToWidth(String text, int maxWidth) {
        if (this.font.width(text) > maxWidth) {
            return this.font.plainSubstrByWidth(text, maxWidth - 10) + "...";
        }
        return text;
    }

    private void importSelected() {
        WidgetSchematicBrowser widget = getListWidget();
        if (widget == null) {
            LitematListMod.LOGGER.warn("[TxtBrowserScreen] widget is null");
            return;
        }

        DirectoryEntry entry = widget.getLastSelectedEntry();
        if (entry == null) {
            // 尝试从当前条目列表中获取
            var entries = widget.getCurrentEntries();
            if (entries != null && !entries.isEmpty()) {
                for (var e : entries) {
                    if (e.getType() == DirectoryEntryType.FILE) {
                        String lowerName = e.getDisplayName().toLowerCase();
                        if (lowerName.endsWith(".txt") || lowerName.endsWith(".json") || lowerName.endsWith(".csv")) {
                            entry = e;
                            break;
                        }
                    }
                }
            }
        }

        if (entry == null) {
            LitematListMod.LOGGER.warn("[TxtBrowserScreen] 未选中任何条目");
            return;
        }

        if (entry.getType() != DirectoryEntryType.FILE) {
            LitematListMod.LOGGER.warn("[TxtBrowserScreen] 选中的不是文件: {}", entry.getDisplayName());
            return;
        }

        String name = entry.getDisplayName();
        String lowerName = name.toLowerCase();
        if (!lowerName.endsWith(".txt") && !lowerName.endsWith(".json") && !lowerName.endsWith(".csv")) {
            LitematListMod.LOGGER.warn("[TxtBrowserScreen] 选中文件不是 .txt 或 .json 或 .csv: {}", name);
            return;
        }

        Path path = entry.getFullPath();
        LitematListMod.LOGGER.info("[TxtBrowserScreen] 开始导入: {}", path);

        MaterialListImporter.ImportResult result = MaterialListImporter.importFromFile(path);
        if (result != null) {
            MaterialListScreen.addEntry(result.schematicName(), path, false);
            MaterialDataStore.cacheMaterialList(path, result.materials());
            LitematListMod.LOGGER.info("[TxtBrowserScreen] 导入成功: {}, {} 种物品", result.schematicName(), result.materials().size());
            Minecraft.getInstance().setScreenAndShow(new MaterialListScreen());
        } else {
            LitematListMod.LOGGER.warn("[TxtBrowserScreen] 导入失败: 格式不符或物品验证失败: {}", path);
            MaterialListScreen.setError(I18n.tr("litematlist.import.error"));
            Minecraft.getInstance().setScreenAndShow(new MaterialListScreen());
        }
    }
}
//#endif
