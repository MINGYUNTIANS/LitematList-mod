package com.litematlist.gui;

import com.litematlist.I18n;
import com.litematlist.LitematListMod;
import com.litematlist.MaterialListImporter;
import fi.dy.masa.litematica.gui.GuiSchematicBrowserBase;
import fi.dy.masa.litematica.gui.widgets.WidgetSchematicBrowser;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
import fi.dy.masa.malilib.gui.interfaces.IFileBrowserIconProvider;
import fi.dy.masa.malilib.gui.interfaces.IGuiIcon;
import fi.dy.masa.malilib.gui.widgets.WidgetDirectoryEntry;
import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase;
import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase.DirectoryEntry;
import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase.DirectoryEntryType;
//#if MC == 12108 || MC == 12110 || MC == 12111
import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase.FileFilter;
//#endif
import net.minecraft.client.MinecraftClient;
//#if MC == 12104
//$$import net.minecraft.client.render.RenderLayer;
//#endif
//#if MC == 12111
//$$import net.minecraft.client.input.KeyInput;
//#endif
//#if MC == 12111
//$$import fi.dy.masa.malilib.render.GuiContext;
//#endif
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
import net.minecraft.client.gui.DrawContext;
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101
//$$import net.minecraft.client.render.BufferBuilder;
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101
//$$import net.minecraft.client.render.BufferRenderer;
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101
//$$import net.minecraft.client.render.GameRenderer;
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101
//$$import com.mojang.blaze3d.systems.RenderSystem;
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101
//$$import net.minecraft.client.render.Tessellator;
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101
//$$import net.minecraft.client.render.VertexFormat;
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101
//$$import net.minecraft.client.render.VertexFormats;
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
import net.minecraft.client.gl.RenderPipelines;
//#endif
//#if MC == 12110
import net.minecraft.client.input.KeyInput;
//#endif
//#if MC == 12110 || MC == 12111
import net.minecraft.client.gui.Click;
//#endif
import net.minecraft.util.Identifier;

import java.io.IOException;
import java.nio.file.Path;
//#if MC == 11701 || MC == 11904
//$$import net.minecraft.client.gui.DrawableHelper;
//#endif
//#if MC == 11701 || MC == 11904
//$$import net.minecraft.client.util.math.MatrixStack;
//#endif

/**
 * txt 材料列表文件浏览器 —— 继承 Litematica 的 GuiSchematicBrowserBase，
 * 浏览 litematlist 文件夹中的 .txt 文件，显示预览信息。
 * 只显示 .txt 文件，过滤掉 .litematic 等其他格式。
 */
public class TxtBrowserScreen extends GuiSchematicBrowserBase {

    private final GuiBase parent;
    private MaterialListImporter.PreviewInfo previewInfo;
    private Path lastPreviewPath;
    private ButtonGeneric renameBtn;
    private final BrowserFileSelection21 fileSelection;
    private ButtonGeneric deleteBtn;
    private String deleteLabel = "";
    private int deleteX;
    private int deleteWidth;
    private String renameLabel = "";
    private int renameX;
    private int renameWidth;

    public TxtBrowserScreen(GuiBase parent) {
        super(10, 20);
        LitematListMod.LOGGER.info("[TxtBrowserScreen] 构造开始");
        this.parent = parent;
        this.title = I18n.tr("litematlist.title.import_txt");
//#if MC == 12108 || MC == 12110 || MC == 12111
        this.fileSelection = new BrowserFileSelection21(this::getListWidget, getDefaultDirectory());
//#else
//$$        this.fileSelection = new BrowserFileSelection21(this::getListWidget, getDefaultDirectory().toPath());
//#endif
        LitematListMod.LOGGER.info("[TxtBrowserScreen] 构造完成, dir={}", getDefaultDirectory());
    }

    @Override
    public String getBrowserContext() {
        return "litematlist_txt_browser";
    }

    @Override
//#if MC == 12108 || MC == 12110 || MC == 12111
    public Path getDefaultDirectory() {
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$    public java.io.File getDefaultDirectory() {
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
        return MinecraftClient.getInstance().runDirectory.toPath().resolve("litematlist");
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$        return new java.io.File(MinecraftClient.getInstance().runDirectory, "litematlist");
//#endif
    }

    @Override
    protected WidgetSchematicBrowser createListWidget(int listX, int listY) {
        return new WidgetSchematicBrowser(listX, listY, 100, 100, this, entry -> updateRenameButtonState()) {
            @Override
//#if MC == 12108 || MC == 12110 || MC == 12111
            protected FileFilter getFileFilter() {
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$            protected java.io.FileFilter getFileFilter() {
//#endif
                return FILE_FILTER;
            }

            @Override
//#if MC == 12108 || MC == 12110 || MC == 12111
            protected Path getRootDirectory() {
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$            protected java.io.File getRootDirectory() {
//#endif
                return getDefaultDirectory();
            }

            @Override
            protected WidgetDirectoryEntry createListEntryWidget(int x, int y, int listIndex, boolean isOdd, DirectoryEntry entry) {
                // 使用自定义图标提供器替换默认的 Litematica 图标
                IFileBrowserIconProvider customProvider = new IconProviderWrapper(this.iconProvider);
                return new WidgetDirectoryEntry(x, y, this.browserEntryWidth, this.getBrowserEntryHeightFor(entry),
                        isOdd, entry, listIndex, this, customProvider);
            }
        };
    }

    /**
     * 包装 IFileBrowserIconProvider，为 .txt/.json 文件返回自定义图标，其余委托给原始提供器。
     */
    private static class IconProviderWrapper implements IFileBrowserIconProvider {
        private final IFileBrowserIconProvider delegate;

        IconProviderWrapper(IFileBrowserIconProvider delegate) {
            this.delegate = delegate;
        }

        @Override public IGuiIcon getIconRoot() { return delegate.getIconRoot(); }
        @Override public IGuiIcon getIconUp() { return delegate.getIconUp(); }
        @Override public IGuiIcon getIconCreateDirectory() { return delegate.getIconCreateDirectory(); }
        @Override public IGuiIcon getIconSearch() { return delegate.getIconSearch(); }
        @Override public IGuiIcon getIconDirectory() { return delegate.getIconDirectory(); }

        @Override
//#if MC == 12108 || MC == 12110 || MC == 12111
        public IGuiIcon getIconForFile(Path file) {
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$        public IGuiIcon getIconForFile(java.io.File file) {
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
            String name = file.getFileName().toString().toLowerCase();
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$            String name = file.getName().toLowerCase();
//#endif
            if (name.endsWith(".txt")) return TXT_GUI_ICON;
            if (name.endsWith(".json")) return JSON_GUI_ICON;
            if (name.endsWith(".csv")) return CSV_GUI_ICON;
            return delegate.getIconForFile(file);
        }
    }

    private static final IGuiIcon TXT_GUI_ICON = new SimpleGuiIcon(
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            Identifier.of("litematlist", "textures/gui/file_txt.png"), 12, 12);
//#elseif MC == 11701
//$$            new Identifier("litematlist", "textures/gui/file_txt.png"), 12, 12);
//#endif
    private static final IGuiIcon JSON_GUI_ICON = new SimpleGuiIcon(
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            Identifier.of("litematlist", "textures/gui/file_json.png"), 12, 12);
//#elseif MC == 11701
//$$            new Identifier("litematlist", "textures/gui/file_json.png"), 12, 12);
//#endif
    private static final IGuiIcon CSV_GUI_ICON = new SimpleGuiIcon(
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            Identifier.of("litematlist", "textures/gui/file_csv.png"), 12, 12);
//#elseif MC == 11701
//$$            new Identifier("litematlist", "textures/gui/file_csv.png"), 12, 12);
//#endif

    private record SimpleGuiIcon(Identifier texture, int width, int height) implements IGuiIcon {
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        @Override public int getU() { return 0; }
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        @Override public int getV() { return 0; }
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        @Override public int getWidth() { return width; }
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        @Override public int getHeight() { return height; }
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        @Override public Identifier getTexture() { return texture; }
//#endif
        @Override
//#if MC == 12108 || MC == 12110
        public void renderAt(DrawContext drawContext, int x, int y, float zLevel, boolean enabled, boolean selected) {
//#elseif MC == 12104
//$$        public void renderAt(int x, int y, float zLevel, boolean enabled, boolean selected, DrawContext drawContext) {
//#elseif MC == 12111
//$$        public void renderAt(GuiContext drawContext, int x, int y, float zLevel, boolean enabled, boolean selected) {
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
            drawContext.drawTexture(RenderPipelines.GUI_TEXTURED, texture, x, y, 0, 0, width, height, width, height);
//#elseif MC == 12104
//$$            drawContext.drawTexture(RenderLayer::getGuiTextured, texture, x, y, 0, 0, width, height, width, height);
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101
//$$        public void renderAt(int x, int y, float zLevel, boolean disabled, boolean selected) {
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101
//$$            // MaLib 的 drawTexturedRect 假定纹理为 256x256（1/256 像素缩放），
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$            // 直接用它绘制小图标只会采到左上角几个像素（这里是白色），
//#elseif MC == 12101
//$$            // 直接用它绘制 32x32 的小图标只会采到左上角几个像素（这里是白色），
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101
//$$            // 因此改用归一化纹理坐标直接绘制完整纹理。
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$            // 注意：每个顶点末尾必须调用 .next() 提交顶点数据，否则整批顶点为空、图标不可见。
//#endif
//#if MC == 11701
//$$            RenderSystem.setShader(GameRenderer::getPositionTexShader);
//#elseif MC == 11904 || MC == 12001 || MC == 12101
//$$            RenderSystem.setShader(GameRenderer::getPositionTexProgram);
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101
//$$            RenderSystem.applyModelViewMatrix();
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101
//$$            RenderSystem.setShaderTexture(0, texture);
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101
//$$            RenderSystem.enableBlend();
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101
//$$            RenderSystem.defaultBlendFunc();
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101
//$$            Tessellator tessellator = Tessellator.getInstance();
//#endif
//#if MC == 12101
//$$            BufferBuilder buffer = tessellator.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE);
//#endif
//#if MC == 12101
//$$            buffer.vertex(x, y + height, zLevel).texture(0.0F, 1.0F);
//#endif
//#if MC == 12101
//$$            buffer.vertex(x + width, y + height, zLevel).texture(1.0F, 1.0F);
//#endif
//#if MC == 12101
//$$            buffer.vertex(x + width, y, zLevel).texture(1.0F, 0.0F);
//#endif
//#if MC == 12101
//$$            buffer.vertex(x, y, zLevel).texture(0.0F, 0.0F);
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$            BufferBuilder buffer = tessellator.getBuffer();
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$            buffer.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE);
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$            buffer.vertex(x, y + height, zLevel).texture(0.0F, 1.0F).next();
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$            buffer.vertex(x + width, y + height, zLevel).texture(1.0F, 1.0F).next();
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$            buffer.vertex(x + width, y, zLevel).texture(1.0F, 0.0F).next();
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$            buffer.vertex(x, y, zLevel).texture(0.0F, 0.0F).next();
//#endif
//#if MC == 11904 || MC == 12001 || MC == 12101
//$$            BufferRenderer.drawWithGlobalProgram(buffer.end());
//#endif
//#if MC == 11701
//$$            buffer.end();
//#endif
//#if MC == 11701
//$$            BufferRenderer.draw(buffer);
//#endif
        }
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$        @Override public int getU() { return 0; }
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$        @Override public int getV() { return 0; }
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$        @Override public int getWidth() { return width; }
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$        @Override public int getHeight() { return height; }
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$        @Override public Identifier getTexture() { return texture; }
//#endif
    }

    /** 只接受 .txt 和 .json 文件的过滤器（目录由基类处理，此处不重复接受） */
//#if MC == 12108 || MC == 12110 || MC == 12111
    private static final FileFilter FILE_FILTER = new FileFilter() {
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$    private static final java.io.FileFilter FILE_FILTER = new java.io.FileFilter() {
//#endif
        @Override
//#if MC == 12108 || MC == 12110 || MC == 12111
        public boolean accept(Path entry) throws IOException {
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$        public boolean accept(java.io.File entry) {
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
            if (java.nio.file.Files.isDirectory(entry)) {
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$            if (entry.isDirectory()) {
//#endif
                return false; // 目录由基类的 DIRECTORY_FILTER 处理，避免重复
            }
//#if MC == 12108 || MC == 12110 || MC == 12111
            String name = entry.getFileName().toString().toLowerCase();
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$            String name = entry.getName().toLowerCase();
//#endif
            return name.endsWith(".txt") || name.endsWith(".json") || name.endsWith(".csv");
        }
    };

    @Override
    public void initGui() {
        LitematListMod.LOGGER.info("[TxtBrowserScreen] initGui 开始");
        super.initGui();
        LitematListMod.LOGGER.info("[TxtBrowserScreen] super.initGui 完成, widget={}", getListWidget());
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

        // 「重命名」：未选中文件时显示为灰色（仍可点击，点击无选区则不动作）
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
                MinecraftClient.getInstance().setScreen(parent));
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
//#if MC == 12108 || MC == 12110 || MC == 12111
        Path oldPath = entry.getFullPath();
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$        Path oldPath = entry.getFullPath().toPath();
//#endif
        String oldFileName = oldPath.getFileName().toString();
        int dot = oldFileName.lastIndexOf('.');
        String oldBaseName = dot > 0 ? oldFileName.substring(0, dot) : oldFileName;
        MinecraftClient.getInstance().setScreen(new RenameScreen(this, oldBaseName, newName -> {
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

    /** 更新重命名按钮外观：无选区时显示灰色文本，但保持可点击（点击时再校验选区） */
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
//#if MC == 12110 || MC == 12111
    public boolean onMouseClicked(Click click, boolean doubleClick) {
        if (this.fileSelection.onMouseClicked(click.x(), click.y(), click.button())) {
            return true;
        }
        if (click.getKeycode() == 0 && isDeleteButtonHovered((int) click.x(), (int) click.y())
                && this.fileSelection.hasSelectedFiles()) {
            this.fileSelection.beginDelete();
            return true;
        }
        if (click.getKeycode() == 0 && isRenameButtonHovered((int) click.x(), (int) click.y())
                && getSelectedFileEntry() != null) {
            renameSelected();
            return true;
        }
        return super.onMouseClicked(click, doubleClick);
    }
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108
//$$    public boolean onMouseClicked(int mouseX, int mouseY, int mouseButton) {
//$$        if (this.fileSelection.onMouseClicked(mouseX, mouseY, mouseButton)) {
//$$            return true;
//$$        }
//$$        if (mouseButton == 0 && isDeleteButtonHovered(mouseX, mouseY)
//$$                && this.fileSelection.hasSelectedFiles()) {
//$$            this.fileSelection.beginDelete();
//$$            return true;
//$$        }
//$$        if (mouseButton == 0 && isRenameButtonHovered(mouseX, mouseY)
//$$                && getSelectedFileEntry() != null) {
//$$            renameSelected();
//$$            return true;
//$$        }
//$$        return super.onMouseClicked(mouseX, mouseY, mouseButton);
//$$    }
//#endif

    @Override
//#if MC == 12110 || MC == 12111
    public boolean keyPressed(KeyInput keyInput) {
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108
//$$    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
//#endif
        if (this.fileSelection.onKeyPressed(
//#if MC == 12110 || MC == 12111
                keyInput.key()
//#else
//$$                keyCode
//#endif
        )) {
            return true;
        }
//#if MC == 12110 || MC == 12111
        if (keyInput.key() == 256) { // ESC
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108
//$$        if (keyCode == 256) { // ESC
//#endif
            // 优先让文件浏览器处理：搜索框开启时 ESC 先关闭搜索，而非退出本界面
            WidgetSchematicBrowser widget = getListWidget();
//#if MC == 12110 || MC == 12111
            if (widget != null && widget.onKeyTyped(keyInput)) {
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108
//$$            if (widget != null && widget.onKeyTyped(keyCode, scanCode, modifiers)) {
//#endif
                return true;
            }
            // 搜索框未消费 ESC → 返回上一级菜单
            MinecraftClient.getInstance().setScreen(parent);
            return true;
        }
//#if MC == 12110 || MC == 12111
        return super.keyPressed(keyInput);
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108
//$$        return super.keyPressed(keyCode, scanCode, modifiers);
//#endif
    }

//#if MC == 12110 || MC == 12111
    @Override
    public boolean mouseReleased(Click click) {
        if (this.fileSelection.onMouseReleased(click.x(), click.y(), click.button())) {
            return true;
        }
        return super.mouseReleased(click);
    }
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108
//$$    @Override
//$$    public boolean mouseReleased(double mouseX, double mouseY, int mouseButton) {
//$$        if (this.fileSelection.onMouseReleased(mouseX, mouseY, mouseButton)) {
//$$            return true;
//$$        }
//$$        return super.mouseReleased(mouseX, mouseY, mouseButton);
//$$    }
//#endif

    @Override
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
    public void render(DrawContext drawContext, int mouseX, int mouseY, float partialTicks) {
//#elseif MC == 11701 || MC == 11904
//$$    public void render(MatrixStack matrices, int mouseX, int mouseY, float partialTicks) {
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        this.renderBackground(drawContext, mouseX, mouseY, partialTicks);
//#elseif MC == 11701 || MC == 11904
//$$        this.renderBackground(matrices);
//#elseif MC == 12001
//$$        this.renderBackground(drawContext);
//#endif
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        super.render(drawContext, mouseX, mouseY, partialTicks);
//#elseif MC == 11701 || MC == 11904
//$$        super.render(matrices, mouseX, mouseY, partialTicks);
//#endif
        // 选中文件后才允许重命名
        updateRenameButtonState();
        updateDeleteButtonState();
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        drawPreviewInfo(drawContext);
//#elseif MC == 11701 || MC == 11904
//$$        drawPreviewInfo(matrices);
//#endif
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        this.fileSelection.render(drawContext, mouseX, mouseY);
//#elseif MC == 11701 || MC == 11904
//$$        this.fileSelection.render(matrices, mouseX, mouseY);
//#endif
    }

//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
    private void drawPreviewInfo(DrawContext drawContext) {
//#elseif MC == 11701 || MC == 11904
//$$    private void drawPreviewInfo(MatrixStack matrices) {
//#endif
        WidgetSchematicBrowser widget = getListWidget();
        if (widget == null) return;

        // 右侧预览面板 —— 固定右对齐
        int panelW = 178;
        int panelX = this.width - panelW;
        int panelY = 20;
        int panelH = this.height - 80;

        // 面板背景
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        drawContext.fill(panelX, panelY, panelX + panelW, panelY + panelH, 0x60000000);
//#elseif MC == 11701 || MC == 11904
//$$        DrawableHelper.fill(matrices, panelX, panelY, panelX + panelW, panelY + panelH, 0x60000000);
//#endif
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        drawContext.fill(panelX + 1, panelY + 1, panelX + panelW - 1, panelY + panelH - 1, 0x40000000);
//#elseif MC == 11701 || MC == 11904
//$$        DrawableHelper.fill(matrices, panelX + 1, panelY + 1, panelX + panelW - 1, panelY + panelH - 1, 0x40000000);
//#endif

        // 面板标题
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        drawContext.drawCenteredTextWithShadow(this.textRenderer,
//#endif
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
                I18n.tr("litematlist.title.preview_info"),
//#endif
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
                panelX + panelW / 2, panelY + 6, 0xFFFFFFFF);
//#endif
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        drawContext.fill(panelX + 8, panelY + 20, panelX + panelW - 8, panelY + 21, 0x40FFFFFF);
//#endif
//#if MC == 11701 || MC == 11904
//$$        this.textRenderer.drawWithShadow(matrices, I18n.tr("litematlist.title.preview_info"), panelX + panelW / 2 - this.textRenderer.getWidth(I18n.tr("litematlist.title.preview_info")) / 2, panelY + 6, 0xFFFFFFFF);
//#endif
//#if MC == 11701 || MC == 11904
//$$        DrawableHelper.fill(matrices, panelX + 8, panelY + 20, panelX + panelW - 8, panelY + 21, 0x40FFFFFF);
//#endif

        DirectoryEntry entry = widget.getLastSelectedEntry();
        if (entry != null && entry.getType() == DirectoryEntryType.FILE) {
            String name = entry.getDisplayName();
            String lowerName = name.toLowerCase();
            if (lowerName.endsWith(".txt") || lowerName.endsWith(".json") || lowerName.endsWith(".csv")) {
//#if MC == 12108 || MC == 12110 || MC == 12111
                Path path = entry.getFullPath();
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$                java.io.File pathFile = entry.getFullPath();
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$            Path path = pathFile.toPath();
//#elseif MC == 12101 || MC == 12104
//$$                Path path = pathFile.toPath();
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
                if (previewInfo == null || !path.equals(lastPreviewPath)) {
//#elseif MC == 11701 || MC == 11904 || MC == 12001
//$$            if (previewInfo == null || !path.equals(lastPreviewPath)) {
//#endif
                    previewInfo = MaterialListImporter.parsePreview(path);
                    lastPreviewPath = path;
                }
                if (previewInfo != null) {
                    int x = panelX + 12;
                    int y = panelY + 30;
                    int maxTextWidth = panelW - 24; // 左右各留 12px
                    int color = 0xFFAAAAAA;

                    String nameText = I18n.tr("litematlist.preview.name") + ": " + previewInfo.schematicName();
                    nameText = trimToWidth(nameText, maxTextWidth);
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
                    drawContext.drawText(this.textRenderer, nameText, x, y, color, false);
//#elseif MC == 11701 || MC == 11904
//$$                    this.textRenderer.draw(matrices, nameText, x, y, color);
//#endif

//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
                    drawContext.drawText(this.textRenderer,
//#endif
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
                            I18n.tr("litematlist.preview.total") + ": " + previewInfo.totalItems(),
//#endif
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
                            x, y + 13, color, false);
//#endif
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
                    drawContext.drawText(this.textRenderer,
//#endif
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
                            I18n.tr("litematlist.preview.missing") + ": " + previewInfo.totalMissing(),
//#endif
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
                            x, y + 26, color, false);
//#endif
//#if MC == 11701 || MC == 11904
//$$                    this.textRenderer.draw(matrices, I18n.tr("litematlist.preview.total") + ": " + previewInfo.totalItems(), x, y + 13, color);
//#endif
//#if MC == 11701 || MC == 11904
//$$                    this.textRenderer.draw(matrices, I18n.tr("litematlist.preview.missing") + ": " + previewInfo.totalMissing(), x, y + 26, color);
//#endif
                } else {
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
                    drawContext.drawText(this.textRenderer,
//#endif
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
                            I18n.tr("litematlist.import.error"),
//#endif
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
                            panelX + 12, panelY + 30, 0xFFFF5555, false);
//#endif
//#if MC == 11701 || MC == 11904
//$$                    this.textRenderer.draw(matrices, I18n.tr("litematlist.import.error"), panelX + 12, panelY + 30, 0xFFFF5555);
//#endif
                }
            }
        } else {
            previewInfo = null;
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            drawContext.drawText(this.textRenderer,
//#endif
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
                    I18n.tr("litematlist.preview.name") + ": ---",
//#endif
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
                    panelX + 12, panelY + 30, 0xFF666666, false);
//#endif
//#if MC == 11701 || MC == 11904
//$$            this.textRenderer.draw(matrices, I18n.tr("litematlist.preview.name") + ": ---", panelX + 12, panelY + 30, 0xFF666666);
//#endif
        }
    }

    private String trimToWidth(String text, int maxWidth) {
        if (this.textRenderer.getWidth(text) > maxWidth) {
            return this.textRenderer.trimToWidth(text, maxWidth - 10) + "...";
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

//#if MC == 12108 || MC == 12110 || MC == 12111
        Path path = entry.getFullPath();
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$        java.io.File pathFile = entry.getFullPath();
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$        Path path = pathFile.toPath();
//#endif
        LitematListMod.LOGGER.info("[TxtBrowserScreen] 开始导入: {}", path);

        MaterialListImporter.ImportResult result = MaterialListImporter.importFromFile(path);
        if (result != null) {
                MaterialListScreen.addEntry(result.schematicName(), path, false);
                MaterialDataStore.cacheMaterialList(path, result.materials());
                LitematListMod.LOGGER.info("[TxtBrowserScreen] 导入成功: {}, {} 种物品", result.schematicName(), result.materials().size());
                MinecraftClient.getInstance().setScreen(new MaterialListScreen());
            } else {
                LitematListMod.LOGGER.warn("[TxtBrowserScreen] 导入失败: 格式不符或物品验证失败: {}", path);
                MaterialListScreen.setError(I18n.tr("litematlist.import.error"));
                MinecraftClient.getInstance().setScreen(new MaterialListScreen());
            }
    }
}