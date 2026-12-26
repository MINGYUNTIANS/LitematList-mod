package com.litematlist.gui.browser;

import com.litematlist.LitematListMod;
import com.litematlist.gui.MaterialDataStore;
import com.litematlist.gui.MaterialListScreen;
import com.litematlist.gui.RenameScreen;
import com.litematlist.material.MaterialListImporter;
import com.litematlist.util.I18n;
//#if MC < 12104
//$$ import com.mojang.blaze3d.systems.RenderSystem;
//$$ import com.mojang.blaze3d.vertex.BufferBuilder;
//$$ import com.mojang.blaze3d.vertex.BufferUploader;
//$$ import com.mojang.blaze3d.vertex.DefaultVertexFormat;
//#endif
//#if MC < 12001
//$$ import com.mojang.blaze3d.vertex.PoseStack;
//#endif
//#if MC < 12104
//$$ import com.mojang.blaze3d.vertex.Tesselator;
//$$ import com.mojang.blaze3d.vertex.VertexFormat;
//#elseif MC >= 260102 && MC < 260300
//$$ import com.mojang.blaze3d.textures.GpuSampler;
//$$ import com.mojang.blaze3d.textures.GpuTextureView;
//#elseif MC >= 260300
//$$ import com.mojang.renderpearl.api.textures.GpuSampler;
//$$ import com.mojang.renderpearl.api.textures.GpuTextureView;
//#endif

import fi.dy.masa.litematica.gui.GuiSchematicBrowserBase;
import fi.dy.masa.litematica.gui.widgets.WidgetSchematicBrowser;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
import fi.dy.masa.malilib.gui.interfaces.IFileBrowserIconProvider;
import fi.dy.masa.malilib.gui.interfaces.IGuiIcon;
import fi.dy.masa.malilib.gui.widgets.WidgetDirectoryEntry;
//#if MC >= 260102
//$$ import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase;
//#endif
import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase.DirectoryEntry;
import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase.DirectoryEntryType;
//#if MC >= 12108 && MC < 260102
import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase.FileFilter;
//#endif
//#if MC >= 12111
//$$ import fi.dy.masa.malilib.render.GuiContext;
//#endif

import net.minecraft.client.Minecraft;
//#if MC >= 12001 && MC < 260102
import net.minecraft.client.gui.GuiGraphics;
//#elseif MC < 12001
//$$ import net.minecraft.client.gui.GuiComponent;
//#endif
//#if MC < 12104
//$$ import net.minecraft.client.renderer.GameRenderer;
//#elseif MC == 12104
//$$ import net.minecraft.client.renderer.RenderType;
//#elseif MC >= 260102
//$$ import net.minecraft.client.gui.GuiGraphicsExtractor;
//#endif
//#if MC == 260400
//$$ import net.minecraft.client.gui.GuiPipeline;
//#endif
//#if MC >= 260102
//$$ import net.minecraft.client.gui.render.TextureSetup;
//#endif
//#if MC >= 12110
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
//#endif
//#if MC >= 12108 && MC < 260400
import net.minecraft.client.renderer.RenderPipelines;
//#endif
//#if MC < 12111
import net.minecraft.resources.ResourceLocation;

//#endif
//#if MC < 12108
//$$ import java.io.File;
//$$ import java.io.FileFilter;
//#elseif MC >= 260102
//$$ import net.minecraft.client.renderer.state.gui.BlitRenderState;
//#endif
//#if MC >= 12111
//$$ import net.minecraft.resources.Identifier;
//#endif
//#if MC >= 260102
//$$
//$$ import org.apache.commons.lang3.tuple.Pair;
//$$ import org.joml.Matrix3x2f;
//#endif
//#if MC >= 12111
//$$
//#endif
//#if MC >= 12108
import java.io.IOException;
//#endif
import java.nio.file.Files;
import java.nio.file.Path;

//#if MC < 260102
/**
 * txt 材料列表文件浏览器 —— 继承 Litematica 的 GuiSchematicBrowserBase，
 * 浏览 litematlist 文件夹中的 .txt 文件，显示预览信息。
 * 只显示 .txt 文件，过滤掉 .litematic 等其他格式。
 */
//#else
//$$ /**
 //$$ * txt/JSON/CSV 材料列表文件浏览器（26.2 API）。
 //$$ */
//#endif
public class TxtBrowserScreen extends GuiSchematicBrowserBase {

    private final GuiBase parent;
    private MaterialListImporter.PreviewInfo previewInfo;
    private Path lastPreviewPath;
    private ButtonGeneric renameBtn;
//#if MC >= 260102
    //$$ private String renameLabel = "";
//#endif
    private final BrowserFileSelection fileSelection;
    private ButtonGeneric deleteBtn;
    private String deleteLabel = "";
    private int deleteX;
    private int deleteWidth;
//#if MC < 260102
    private String renameLabel = "";
//#else
    //$$ private int renameWidth;
//#endif
    private int renameX;
//#if MC < 260102
    private int renameWidth;
//#endif

    public TxtBrowserScreen(GuiBase parent) {
        super(10, 20);
//#if MC < 260102

//#endif
        this.parent = parent;
        this.title = I18n.tr("litematlist.title.import_txt");
//#if MC >= 12108
        this.fileSelection = new BrowserFileSelection(this::getListWidget, getDefaultDirectory());
//#else
        //$$ this.fileSelection =
                //$$ new BrowserFileSelection(this::getListWidget, getDefaultDirectory().toPath());
//#endif
    }

    @Override
    public String getBrowserContext() {
        return "litematlist_txt_browser";
    }

    @Override
//#if MC >= 12108
    public Path getDefaultDirectory() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("litematlist");
//#else
    //$$ public File getDefaultDirectory() {
        //$$ return new File(Minecraft.getInstance().gameDirectory, "litematlist");
//#endif
    }

    @Override
    protected WidgetSchematicBrowser createListWidget(int listX, int listY) {
        return new WidgetSchematicBrowser(
                listX, listY, 100, 100, this, entry -> updateRenameButtonState()) {
            @Override
//#if MC < 260102
            protected FileFilter getFileFilter() {
//#else
            //$$ protected WidgetFileBrowserBase.FileFilter getFileFilter() {
//#endif
                return FILE_FILTER;
            }

            @Override
//#if MC >= 12108
            protected Path getRootDirectory() {
//#else
            //$$ protected File getRootDirectory() {
//#endif
                return getDefaultDirectory();
            }

            @Override
            protected WidgetDirectoryEntry createListEntryWidget(
                    int x, int y, int listIndex, boolean isOdd, DirectoryEntry entry) {
//#if MC < 260102
                // 使用自定义图标提供器替换默认的 Litematica 图标
                IFileBrowserIconProvider customProvider =
                        new IconProviderWrapper(this.iconProvider);
//#endif
                return new WidgetDirectoryEntry(
                        x,
                        y,
                        this.browserEntryWidth,
                        this.getBrowserEntryHeightFor(entry),
                        isOdd,
                        entry,
                        listIndex,
                        this,
//#if MC < 260102
                        customProvider);
//#else
                        //$$ new CustomIconProvider(this.iconProvider)) {};
//#endif
            }
        };
    }

//#if MC < 260102
    /**
     * 包装 IFileBrowserIconProvider，为 .txt/.json 文件返回自定义图标，其余委托给原始提供器。
     */
    private static class IconProviderWrapper implements IFileBrowserIconProvider {
//#else
    //$$ /** 自定义图标提供器，为 txt/json/csv 返回自定义图标，其余委托原提供器 */
    //$$ private static class CustomIconProvider implements IFileBrowserIconProvider {
//#endif
        private final IFileBrowserIconProvider delegate;

//#if MC < 260102
        IconProviderWrapper(IFileBrowserIconProvider delegate) {
            this.delegate = delegate;
//#else
        //$$ CustomIconProvider(IFileBrowserIconProvider d) {
            //$$ this.delegate = d;
//#endif
        }

        @Override
        public IGuiIcon getIconRoot() {
            return delegate.getIconRoot();
        }

        @Override
        public IGuiIcon getIconUp() {
            return delegate.getIconUp();
        }

        @Override
        public IGuiIcon getIconCreateDirectory() {
            return delegate.getIconCreateDirectory();
        }

        @Override
        public IGuiIcon getIconSearch() {
            return delegate.getIconSearch();
        }

        @Override
        public IGuiIcon getIconDirectory() {
            return delegate.getIconDirectory();
        }

        @Override
//#if MC >= 12108
        public IGuiIcon getIconForFile(Path file) {
            String name = file.getFileName().toString().toLowerCase();
//#else
        //$$ public IGuiIcon getIconForFile(File file) {
            //$$ String name = file.getName().toLowerCase();
//#endif
            if (name.endsWith(".txt")) return TXT_GUI_ICON;
            if (name.endsWith(".json")) return JSON_GUI_ICON;
            if (name.endsWith(".csv")) return CSV_GUI_ICON;
            return delegate.getIconForFile(file);
        }
    }

    private static final IGuiIcon TXT_GUI_ICON =
            new SimpleGuiIcon(
//#if MC >= 12101 && MC < 12111
                    ResourceLocation.fromNamespaceAndPath(
                            "litematlist", "textures/gui/file_txt.png"),
//#elseif MC == 11701
                    //$$ new ResourceLocation("litematlist", "textures/gui/file_txt.png"), 12, 12);
//#elseif MC >= 11904 && MC < 12101
                    //$$ ResourceLocation.tryBuild("litematlist", "textures/gui/file_txt.png"), 12, 12);
//#else
                    //$$ Identifier.fromNamespaceAndPath("litematlist", "textures/gui/file_txt.png"),
//#endif
//#if MC >= 12101
                    12,
                    12);
//#endif
    private static final IGuiIcon JSON_GUI_ICON =
            new SimpleGuiIcon(
//#if MC >= 12101 && MC < 12111
                    ResourceLocation.fromNamespaceAndPath(
                            "litematlist", "textures/gui/file_json.png"),
//#elseif MC == 11701
                    //$$ new ResourceLocation("litematlist", "textures/gui/file_json.png"), 12, 12);
//#elseif MC >= 11904 && MC < 12101
                    //$$ ResourceLocation.tryBuild("litematlist", "textures/gui/file_json.png"), 12, 12);
//#else
                    //$$ Identifier.fromNamespaceAndPath("litematlist", "textures/gui/file_json.png"),
//#endif
//#if MC >= 12101
                    12,
                    12);
//#endif
    private static final IGuiIcon CSV_GUI_ICON =
            new SimpleGuiIcon(
//#if MC >= 12101 && MC < 12111
                    ResourceLocation.fromNamespaceAndPath(
                            "litematlist", "textures/gui/file_csv.png"),
//#elseif MC == 11701
                    //$$ new ResourceLocation("litematlist", "textures/gui/file_csv.png"), 12, 12);
//#elseif MC >= 11904 && MC < 12101
                    //$$ ResourceLocation.tryBuild("litematlist", "textures/gui/file_csv.png"), 12, 12);
//#else
                    //$$ Identifier.fromNamespaceAndPath("litematlist", "textures/gui/file_csv.png"),
//#endif
//#if MC >= 12101
                    12,
                    12);
//#endif

//#if MC < 12111
    private record SimpleGuiIcon(ResourceLocation texture, int width, int height)
            implements IGuiIcon {
//#elseif MC >= 260102
    //$$ /** 简单图标实现（对应 REF 的 SimpleGuiIcon）；TGT 渲染模型下用 BlitRenderState 绘制纹理 */
//#endif
//#if MC >= 12111
    //$$ private record SimpleGuiIcon(Identifier texture, int width, int height) implements IGuiIcon {
//#endif
        @Override
//#if MC >= 12101
        public int getU() {
            return 0;
        }

        @Override
        public int getV() {
            return 0;
        }

        @Override
        public int getWidth() {
            return width;
        }

        @Override
        public int getHeight() {
            return height;
        }

        @Override
//#endif
//#if MC >= 12101 && MC < 12111
        public ResourceLocation getTexture() {
//#elseif MC >= 12111
        //$$ public Identifier getTexture() {
//#endif
//#if MC >= 12101
            return texture;
        }

        @Override
//#endif
//#if MC < 12104
        //$$ public void renderAt(int x, int y, float zLevel, boolean disabled, boolean selected) {
            //$$ // MaLib 的 drawTexturedRect 假定纹理为 256x256（1/256 像素缩放），
//#endif
//#if MC < 12101
            //$$ // 直接用它绘制小图标只会采到左上角几个像素（这里是白色），
//#elseif MC == 12101
            //$$ // 直接用它绘制 32x32 的小图标只会采到左上角几个像素（这里是白色），
//#endif
//#if MC < 12104
            //$$ // 因此改用归一化纹理坐标直接绘制完整纹理。
//#endif
//#if MC < 12101
            //$$ // 注意：每个顶点末尾必须调用 .next() 提交顶点数据，否则整批顶点为空、图标不可见。
//#endif
//#if MC < 12104
            //$$ RenderSystem.setShader(GameRenderer::getPositionTexShader);
            //$$ RenderSystem.applyModelViewMatrix();
            //$$ RenderSystem.setShaderTexture(0, texture);
            //$$ RenderSystem.enableBlend();
            //$$ RenderSystem.defaultBlendFunc();
            //$$ Tesselator tessellator = Tesselator.getInstance();
//#endif
//#if MC < 12101
            //$$ BufferBuilder buffer = tessellator.getBuilder();
            //$$ buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
            //$$ buffer.vertex(x, y + height, zLevel).uv(0.0F, 1.0F).endVertex();
            //$$ buffer.vertex(x + width, y + height, zLevel).uv(1.0F, 1.0F).endVertex();
            //$$ buffer.vertex(x + width, y, zLevel).uv(1.0F, 0.0F).endVertex();
            //$$ buffer.vertex(x, y, zLevel).uv(0.0F, 0.0F).endVertex();
//#endif
//#if MC == 11701
            //$$ buffer.end();
            //$$ BufferUploader.end(buffer);
//#elseif MC >= 11904 && MC < 12101
            //$$ BufferUploader.drawWithShader(buffer.end());
//#endif
//#if MC >= 12104 && MC < 260400
        public void renderAt(
//#elseif MC < 12101
        //$$ }
//$$
        //$$ @Override
        //$$ public int getU() {
            //$$ return 0;
        //$$ }
//$$
        //$$ @Override
        //$$ public int getV() {
            //$$ return 0;
        //$$ }
//$$
        //$$ @Override
        //$$ public int getWidth() {
            //$$ return width;
        //$$ }
//$$
        //$$ @Override
        //$$ public int getHeight() {
            //$$ return height;
        //$$ }
//$$
        //$$ @Override
        //$$ public ResourceLocation getTexture() {
            //$$ return texture;
//#elseif MC == 12101
            //$$ BufferBuilder buffer =
                    //$$ tessellator.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
            //$$ buffer.addVertex(x, y + height, zLevel).setUv(0.0F, 1.0F);
            //$$ buffer.addVertex(x + width, y + height, zLevel).setUv(1.0F, 1.0F);
            //$$ buffer.addVertex(x + width, y, zLevel).setUv(1.0F, 0.0F);
            //$$ buffer.addVertex(x, y, zLevel).setUv(0.0F, 0.0F);
            //$$ BufferUploader.drawWithShader(buffer.buildOrThrow());
//#endif
//#if MC >= 12108 && MC < 12111
                GuiGraphics drawContext,
//#elseif MC == 12111
                //$$ GuiContext drawContext,
//#endif
//#if MC >= 12104 && MC < 260102
                int x,
                int y,
                float zLevel,
                boolean enabled,
//#endif
//#if MC >= 12108 && MC < 260102
                boolean selected) {
//#elseif MC == 12104
                //$$ boolean selected,
                //$$ GuiGraphics drawContext) {
//#endif
//#if MC >= 12104 && MC < 260102
            drawContext.blit(
//#endif
//#if MC >= 12108 && MC < 260102
                    RenderPipelines.GUI_TEXTURED,
                    texture,
                    x,
                    y,
                    0,
                    0,
                    width,
                    height,
                    width,
                    height);
//#elseif MC == 12104
                    //$$ RenderType::guiTextured, texture, x, y, 0, 0, width, height, width, height);
//#endif
//#if MC < 260102
        }
    }

    /** 只接受 .txt 和 .json 文件的过滤器（目录由基类处理，此处不重复接受） */
    private static final FileFilter FILE_FILTER =
            new FileFilter() {
                @Override
//#endif
//#if MC < 12108
                //$$ public boolean accept(File entry) {
                    //$$ if (entry.isDirectory()) {
//#elseif MC >= 260102 && MC < 260400
                //$$ GuiContext ctx, int x, int y, float zLevel, boolean enabled, boolean selected) {
//#elseif MC == 260400
        //$$ public void renderAt(GuiContext ctx, int x, int y, boolean enabled, boolean selected) {
//#endif
//#if MC >= 260102
            //$$ Pair<GpuTextureView, GpuSampler> pair = ctx.bindTexture(texture);
            //$$ if (pair == null) return;
            //$$ TextureSetup texSetup = TextureSetup.singleTexture(pair.getLeft(), pair.getRight());
            //$$ BlitRenderState blit =
                    //$$ new BlitRenderState(
//#endif
//#if MC >= 260102 && MC < 260400
                            //$$ RenderPipelines.GUI_TEXTURED,
//#elseif MC == 260400
                            //$$ GuiPipeline.TEXTURED,
//#endif
//#if MC >= 260102
                            //$$ texSetup,
                            //$$ new Matrix3x2f(),
                            //$$ x,
                            //$$ y,
                            //$$ x + width,
                            //$$ y + height,
                            //$$ 0.0f,
                            //$$ 1.0f,
                            //$$ 0.0f,
                            //$$ 1.0f,
                            //$$ 0xFFFFFFFF,
                            //$$ null);
            //$$ ctx.addSimpleElementToCurrentLayer(blit);
        //$$ }
    //$$ }
//$$
    //$$ /** 只接受 .txt, .json 和 .csv 文件的过滤器（目录由基类处理，此处不重复接受） */
    //$$ private static final WidgetFileBrowserBase.FileFilter FILE_FILTER =
            //$$ new WidgetFileBrowserBase.FileFilter() {
                //$$ @Override
//#endif
//#if MC >= 12108
                public boolean accept(Path entry) throws IOException {
//#endif
//#if MC >= 12108 && MC < 260102
                    if (Files.isDirectory(entry)) {
//#endif
//#if MC < 260102
                        return false; // 目录由基类的 DIRECTORY_FILTER 处理，避免重复
                    }
//#endif
//#if MC < 12108
                    //$$ String name = entry.getName().toLowerCase();
//#elseif MC >= 260102
                    //$$ if (Files.isDirectory(entry)) return false;
//#endif
//#if MC >= 12108
                    String name = entry.getFileName().toString().toLowerCase();
//#endif
                    return name.endsWith(".txt") || name.endsWith(".json") || name.endsWith(".csv");
                }
            };

    @Override
    public void initGui() {
//#if MC < 260102

//#endif
        super.initGui();
//#if MC < 260102

//#endif
        BrowserFileSelection.fixListBottomPadding(getListWidget());

        int buttonY = this.height - 38;
        int buttonGap = 10;
        this.renameWidth = Math.max(60, Math.min(100, (this.width - 40 - buttonGap * 3) / 4));
        this.deleteWidth = this.renameWidth;
        int totalWidth = this.renameWidth * 4 + buttonGap * 3;
        int startX = Math.max(8, (this.width - totalWidth) / 2);
        this.renameX = startX + this.renameWidth + buttonGap;
        this.deleteX = startX + (this.renameWidth + buttonGap) * 2;
        int backX = startX + (this.renameWidth + buttonGap) * 3;

        ButtonGeneric importBtn =
                new ButtonGeneric(
                        startX,
                        buttonY,
                        this.renameWidth,
                        20,
                        I18n.tr("litematlist.button.import_this_file"));
        importBtn.setRenderDefaultBackground(true);
        this.addButton(importBtn, (IButtonActionListener) (b, mb) -> importSelected());

//#if MC < 260102
        // 「重命名」：未选中文件时显示为灰色（仍可点击，点击无选区则不动作）
//#else
        //$$ // 「重命名」：未选中文件时显示为灰色（仍可点击，点击时再校验选区）
//#endif
        this.renameLabel = I18n.tr("litematlist.button.rename");
        this.renameBtn =
                new ButtonGeneric(
                        this.renameX, buttonY, this.renameWidth, 20, "§8" + this.renameLabel);
        this.renameBtn.setRenderDefaultBackground(true);
        this.addButton(this.renameBtn, (IButtonActionListener) (b, mb) -> renameSelected());

        // 「删除」：复选框勾选或左键选中的文件，删除前弹窗确认
        this.deleteLabel = I18n.tr("litematlist.button.delete");
        this.deleteBtn =
                new ButtonGeneric(
                        this.deleteX, buttonY, this.deleteWidth, 20, "§8" + this.deleteLabel);
        this.deleteBtn.setRenderDefaultBackground(true);
        this.addButton(
                this.deleteBtn,
                (IButtonActionListener) (b, mb) -> this.fileSelection.beginDelete());

        ButtonGeneric backBtn =
                new ButtonGeneric(
                        backX, buttonY, this.renameWidth, 20, I18n.tr("litematlist.button.back"));
        backBtn.setRenderDefaultBackground(true);
        this.addButton(
                backBtn,
//#if MC < 260102
                (IButtonActionListener) (b, mb) -> Minecraft.getInstance().setScreen(parent));
//#else
                //$$ (IButtonActionListener)
                        //$$ (b, mb) -> Minecraft.getInstance().setScreenAndShow(parent));
//#endif
    }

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

    private void renameSelected() {
        DirectoryEntry entry = getSelectedFileEntry();
        if (entry == null) return;
//#if MC >= 12108
        Path oldPath = entry.getFullPath();
//#else
        //$$ Path oldPath = entry.getFullPath().toPath();
//#endif
        String oldFileName = oldPath.getFileName().toString();
        int dot = oldFileName.lastIndexOf('.');
        String oldBaseName = dot > 0 ? oldFileName.substring(0, dot) : oldFileName;
        Minecraft.getInstance()
//#if MC < 260102
                .setScreen(
//#else
                //$$ .setScreenAndShow(
//#endif
                        new RenameScreen(
                                this,
                                oldBaseName,
                                newName -> {
                                    String finalName = buildRenamedFileName(oldFileName, newName);
                                    try {
                                        Files.move(oldPath, oldPath.resolveSibling(finalName));
                                        MaterialListScreen.onLocalFileRenamed(
                                                oldPath, oldPath.resolveSibling(finalName));

                                    } catch (Exception e) {
                                        LitematListMod.LOGGER.warn(
                                                "[TxtBrowserScreen] 重命名失败: {} -> {}",
                                                oldPath,
                                                finalName,
                                                e);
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

//#if MC < 260102
    /** 更新重命名按钮外观：无选区时显示灰色文本，但保持可点击（点击时再校验选区） */
//#endif
    private void updateRenameButtonState() {
        if (this.renameBtn == null) return;
        boolean available = getSelectedFileEntry() != null;
        this.renameBtn.setEnabled(available);
        this.renameBtn.setDisplayString(available ? this.renameLabel : "§8" + this.renameLabel);
    }

    private boolean isRenameButtonHovered(int mouseX, int mouseY) {
        int y = this.height - 38;
        return mouseX >= this.renameX
                && mouseX <= this.renameX + this.renameWidth
                && mouseY >= y
                && mouseY <= y + 20;
    }

    private boolean isDeleteButtonHovered(int mouseX, int mouseY) {
        int y = this.height - 38;
        return mouseX >= this.deleteX
                && mouseX <= this.deleteX + this.deleteWidth
                && mouseY >= y
                && mouseY <= y + 20;
    }

    private void updateDeleteButtonState() {
        if (this.deleteBtn == null) return;
        boolean available = this.fileSelection.hasSelectedFiles();
        this.deleteBtn.setEnabled(available);
        this.deleteBtn.setDisplayString(available ? this.deleteLabel : "§8" + this.deleteLabel);
    }

    @Override
//#if MC >= 12110 && MC < 260102
    public boolean onMouseClicked(MouseButtonEvent click, boolean doubleClick) {
        if (this.fileSelection.onMouseClicked(click.x(), click.y(), click.button())) {
//#elseif MC < 12110
    //$$ public boolean onMouseClicked(int mouseX, int mouseY, int mouseButton) {
        //$$ if (this.fileSelection.onMouseClicked(mouseX, mouseY, mouseButton)) {
//#else
    //$$ public boolean onMouseClicked(MouseButtonEvent event, boolean isDrag) {
//#endif
//#if MC >= 260102 && MC < 260300
        //$$ if (this.fileSelection.onMouseClicked(event.x(), event.y(), event.button())) {
//#elseif MC >= 260300
        //$$ int normalizedButton = event.button() == 1 ? 0 : event.button();
        //$$ if (this.fileSelection.onMouseClicked(event.x(), event.y(), normalizedButton)) {
//#endif
            return true;
        }
//#if MC >= 12110 && MC < 260102
        if (click.input() == 0
                && isDeleteButtonHovered((int) click.x(), (int) click.y())
//#elseif MC < 12110
        //$$ if (mouseButton == 0
                //$$ && isDeleteButtonHovered(mouseX, mouseY)
//#elseif MC >= 260102 && MC < 260300
        //$$ if (event.button() == 0
//#else
        //$$ if (event.button() == 1
//#endif
//#if MC >= 260102
                //$$ && isDeleteButtonHovered((int) event.x(), (int) event.y())
//#endif
                && this.fileSelection.hasSelectedFiles()) {
            this.fileSelection.beginDelete();
            return true;
        }
//#if MC >= 12110 && MC < 260102
        if (click.input() == 0
                && isRenameButtonHovered((int) click.x(), (int) click.y())
//#elseif MC < 12110
        //$$ if (mouseButton == 0
                //$$ && isRenameButtonHovered(mouseX, mouseY)
//#elseif MC >= 260102 && MC < 260300
        //$$ if (event.button() == 0
//#else
        //$$ if (event.button() == 1
//#endif
//#if MC >= 260102
                //$$ && isRenameButtonHovered((int) event.x(), (int) event.y())
//#endif
                && getSelectedFileEntry() != null) {
            renameSelected();
            return true;
        }
//#if MC >= 12110 && MC < 260102
        return super.onMouseClicked(click, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent keyInput) {
        if (this.fileSelection.onKeyPressed(keyInput.key())) {
//#elseif MC < 12110
        //$$ return super.onMouseClicked(mouseX, mouseY, mouseButton);
    //$$ }
//$$
    //$$ @Override
    //$$ public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        //$$ if (this.fileSelection.onKeyPressed(keyCode)) {
//#else
        //$$ return super.onMouseClicked(event, isDrag);
    //$$ }
//$$
    //$$ @Override
    //$$ public boolean mouseReleased(MouseButtonEvent event) {
//#endif
//#if MC >= 260102 && MC < 260300
        //$$ if (this.fileSelection.onMouseReleased(event.x(), event.y(), event.button())) {
//#elseif MC >= 260300
        //$$ int normalizedButton = event.button() == 1 ? 0 : event.button();
        //$$ if (this.fileSelection.onMouseReleased(event.x(), event.y(), normalizedButton)) {
//#endif
            return true;
        }
//#if MC >= 12110 && MC < 260102
        if (keyInput.key() == 256) {
//#elseif MC < 12110
        //$$ if (keyCode == 256) {
//#else
        //$$ return super.mouseReleased(event);
    //$$ }
//$$
    //$$ @Override
    //$$ public boolean keyPressed(KeyEvent event) {
//#endif
//#if MC >= 260102 && MC < 260300
        //$$ if (this.fileSelection.onKeyPressed(event.key())) {
//#elseif MC >= 260300
        //$$ int normalizedKey = event.key() == 41 ? 256 : event.key();
        //$$ if (this.fileSelection.onKeyPressed(normalizedKey)) {
//#endif
//#if MC >= 260102
            //$$ return true;
        //$$ }
//#endif
//#if MC >= 260102 && MC < 260300
        //$$ if (event.key() == 256) {
//#elseif MC >= 260300
        //$$ if (event.key() == 41) { // ESC（26.3 SDL scancode）
//#endif
            // 优先让文件浏览器处理：搜索框开启时 ESC 先关闭搜索，而非退出本界面
            WidgetSchematicBrowser widget = getListWidget();
//#if MC >= 12110 && MC < 260102
            if (widget != null && widget.onKeyTyped(keyInput)) {
//#elseif MC < 12110
            //$$ if (widget != null && widget.onKeyTyped(keyCode, scanCode, modifiers)) {
//#else
            //$$ if (widget != null && widget.onKeyTyped(event)) {
//#endif
                return true;
            }
            // 搜索框未消费 ESC → 返回上一级菜单
//#if MC < 260102
            Minecraft.getInstance().setScreen(parent);
//#else
            //$$ Minecraft.getInstance().setScreenAndShow(parent);
//#endif
            return true;
        }
//#if MC >= 12110 && MC < 260102
        return super.keyPressed(keyInput);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent click) {
        if (this.fileSelection.onMouseReleased(click.x(), click.y(), click.button())) {
//#elseif MC < 12110
        //$$ return super.keyPressed(keyCode, scanCode, modifiers);
    //$$ }
//$$
    //$$ @Override
    //$$ public boolean mouseReleased(double mouseX, double mouseY, int mouseButton) {
        //$$ if (this.fileSelection.onMouseReleased(mouseX, mouseY, mouseButton)) {
//#endif
//#if MC < 260102
            return true;
        }
//#endif
//#if MC < 12110
        //$$ return super.mouseReleased(mouseX, mouseY, mouseButton);
    //$$ }
//$$
    //$$ @Override
//#endif
//#if MC >= 12110 && MC < 260102
        return super.mouseReleased(click);
    }

    @Override
//#elseif MC < 12001
    //$$ public void render(PoseStack matrices, int mouseX, int mouseY, float partialTicks) {
        //$$ this.renderBackground(matrices);
        //$$ super.render(matrices, mouseX, mouseY, partialTicks);
//#endif
//#if MC >= 12001 && MC < 260102
    public void render(GuiGraphics drawContext, int mouseX, int mouseY, float partialTicks) {
//#endif
//#if MC >= 12101 && MC < 260102
        this.renderBackground(drawContext, mouseX, mouseY, partialTicks);
//#elseif MC == 12001
        //$$ this.renderBackground(drawContext);
//#endif
//#if MC >= 12001 && MC < 260102
        super.render(drawContext, mouseX, mouseY, partialTicks);
//#elseif MC >= 260102
        //$$ return super.keyPressed(event);
    //$$ }
//$$
    //$$ @Override
//#endif
//#if MC >= 260102 && MC < 260400
    //$$ public void extractRenderState(
            //$$ GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTicks) {
//#elseif MC == 260400
    //$$ public void extractRenderState(GuiGraphicsExtractor gfx) {
        //$$ int mouseX = gfx.mouseX();
        //$$ int mouseY = gfx.mouseY();
        //$$ float partialTicks = gfx.partialTicks();
//#endif
//#if MC >= 260102
        //$$ GuiContext ctx = GuiContext.fromGuiGraphics(gfx);
//#endif
//#if MC >= 260102 && MC < 260400
        //$$ this.extractBackground(gfx, mouseX, mouseY, partialTicks);
        //$$ super.extractRenderState(gfx, mouseX, mouseY, partialTicks);
//#elseif MC == 260400
        //$$ this.extractBackground(gfx);
        //$$ super.extractRenderState(gfx);
//#endif

        updateRenameButtonState();
        updateDeleteButtonState();
//#if MC >= 12001 && MC < 260102
        drawPreviewInfo(drawContext);
        this.fileSelection.render(drawContext, mouseX, mouseY);
    }

    private void drawPreviewInfo(GuiGraphics drawContext) {
//#elseif MC < 12001
        //$$ drawPreviewInfo(matrices);
        //$$ this.fileSelection.render(matrices, mouseX, mouseY);
    //$$ }
//$$
    //$$ private void drawPreviewInfo(PoseStack matrices) {
//#else
        //$$ drawPreviewInfo(ctx);
        //$$ this.fileSelection.render(ctx, mouseX, mouseY);
    //$$ }
//$$
    //$$ private void drawPreviewInfo(GuiContext ctx) {
//#endif
        WidgetSchematicBrowser widget = getListWidget();
        if (widget == null) return;

//#if MC < 260102
        // 右侧预览面板 —— 固定右对齐
//#endif
        int panelW = 178;
        int panelX = this.width - panelW;
        int panelY = 20;
        int panelH = this.height - 80;

//#if MC >= 12001 && MC < 260102
        drawContext.fill(panelX, panelY, panelX + panelW, panelY + panelH, 0x60000000);
        drawContext.fill(
                panelX + 1, panelY + 1, panelX + panelW - 1, panelY + panelH - 1, 0x40000000);

        drawContext.drawCenteredString(
//#elseif MC < 12001
        //$$ GuiComponent.fill(matrices, panelX, panelY, panelX + panelW, panelY + panelH, 0x60000000);
        //$$ GuiComponent.fill(
                //$$ matrices,
                //$$ panelX + 1,
                //$$ panelY + 1,
                //$$ panelX + panelW - 1,
                //$$ panelY + panelH - 1,
                //$$ 0x40000000);
//$$
        //$$ this.font.drawShadow(
                //$$ matrices,
//#else
        //$$ ctx.fill(panelX, panelY, panelX + panelW, panelY + panelH, 0x60000000);
        //$$ ctx.fill(panelX + 1, panelY + 1, panelX + panelW - 1, panelY + panelH - 1, 0x40000000);
//$$
        //$$ ctx.drawCenteredString(
//#endif
//#if MC >= 12001
                this.font,
//#endif
                I18n.tr("litematlist.title.preview_info"),
//#if MC >= 12001
                panelX + panelW / 2,
//#else
                //$$ panelX
                        //$$ + panelW / 2
                        //$$ - this.font.width(I18n.tr("litematlist.title.preview_info")) / 2,
//#endif
                panelY + 6,
                0xFFFFFFFF);
//#if MC >= 12001 && MC < 260102
        drawContext.fill(panelX + 8, panelY + 20, panelX + panelW - 8, panelY + 21, 0x40FFFFFF);
//#elseif MC < 12001
        //$$ GuiComponent.fill(
                //$$ matrices, panelX + 8, panelY + 20, panelX + panelW - 8, panelY + 21, 0x40FFFFFF);
//#else
        //$$ ctx.fill(panelX + 8, panelY + 20, panelX + panelW - 8, panelY + 21, 0x40FFFFFF);
//#endif

        DirectoryEntry entry = widget.getLastSelectedEntry();
        if (entry != null && entry.getType() == DirectoryEntryType.FILE) {
            String name = entry.getDisplayName();
            String lowerName = name.toLowerCase();
            if (lowerName.endsWith(".txt")
                    || lowerName.endsWith(".json")
                    || lowerName.endsWith(".csv")) {
//#if MC >= 12108
                Path path = entry.getFullPath();
//#else
                //$$ File pathFile = entry.getFullPath();
                //$$ Path path = pathFile.toPath();
//#endif
                if (previewInfo == null || !path.equals(lastPreviewPath)) {
                    previewInfo = MaterialListImporter.parsePreview(path);
                    lastPreviewPath = path;
                }
                if (previewInfo != null) {
                    int x = panelX + 12;
                    int y = panelY + 30;
//#if MC < 260102
                    int maxTextWidth = panelW - 24; // 左右各留 12px
//#else
                    //$$ int maxTextWidth = panelW - 24;
//#endif
                    int color = 0xFFAAAAAA;

                    String nameText =
                            I18n.tr("litematlist.preview.name")
                                    + ": "
                                    + previewInfo.schematicName();
                    nameText = trimToWidth(nameText, maxTextWidth);
//#if MC >= 12001 && MC < 260102
                    drawContext.drawString(this.font, nameText, x, y, color, false);

                    drawContext.drawString(
//#elseif MC < 12001
                    //$$ this.font.draw(matrices, nameText, x, y, color);
//$$
                    //$$ this.font.draw(
                            //$$ matrices,
//#else
                    //$$ ctx.drawString(this.font, nameText, x, y, color);
//$$
                    //$$ ctx.drawString(
//#endif
//#if MC >= 12001
                            this.font,
//#endif
                            I18n.tr("litematlist.preview.total") + ": " + previewInfo.totalItems(),
                            x,
                            y + 13,
//#if MC == 11701 || MC == 11904 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
                            //$$ color);
//#endif
//#if MC >= 12001 && MC < 260102
                            color,
                            false);
                    drawContext.drawString(
//#elseif MC < 12001
                    //$$ this.font.draw(
                            //$$ matrices,
//#else
                    //$$ ctx.drawString(
//#endif
//#if MC >= 12001
                            this.font,
//#endif
                            I18n.tr("litematlist.preview.missing")
                                    + ": "
                                    + previewInfo.totalMissing(),
                            x,
                            y + 26,
//#if MC == 11701 || MC == 11904 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
                            //$$ color);
                //$$ } else {
//#endif
//#if MC >= 12001 && MC < 260102
                            color,
                            false);
                } else {
                    drawContext.drawString(
//#elseif MC < 12001
                    //$$ this.font.draw(
                            //$$ matrices,
//#else
                    //$$ ctx.drawString(
//#endif
//#if MC >= 12001
                            this.font,
//#endif
                            I18n.tr("litematlist.import.error"),
                            panelX + 12,
                            panelY + 30,
//#if MC >= 12001 && MC < 260102
                            0xFFFF5555,
                            false);
//#else
                            //$$ 0xFFFF5555);
//#endif
                }
            }
        } else {
            previewInfo = null;
//#if MC >= 12001 && MC < 260102
            drawContext.drawString(
//#elseif MC < 12001
            //$$ this.font.draw(
                    //$$ matrices,
//#else
            //$$ ctx.drawString(
//#endif
//#if MC >= 12001
                    this.font,
//#endif
                    I18n.tr("litematlist.preview.name") + ": ---",
                    panelX + 12,
                    panelY + 30,
//#if MC >= 12001 && MC < 260102
                    0xFF666666,
                    false);
//#else
                    //$$ 0xFF666666);
//#endif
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

            var entries = widget.getCurrentEntries();
            if (entries != null && !entries.isEmpty()) {
                for (var e : entries) {
                    if (e.getType() == DirectoryEntryType.FILE) {
                        String lowerName = e.getDisplayName().toLowerCase();
                        if (lowerName.endsWith(".txt")
                                || lowerName.endsWith(".json")
                                || lowerName.endsWith(".csv")) {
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
        if (!lowerName.endsWith(".txt")
                && !lowerName.endsWith(".json")
                && !lowerName.endsWith(".csv")) {
            LitematListMod.LOGGER.warn("[TxtBrowserScreen] 选中文件不是 .txt 或 .json 或 .csv: {}", name);
            return;
        }

//#if MC >= 12108
        Path path = entry.getFullPath();
//#else
        //$$ File pathFile = entry.getFullPath();
        //$$ Path path = pathFile.toPath();
//#endif

        MaterialListImporter.ImportResult result = MaterialListImporter.importFromFile(path);
        if (result != null) {
            MaterialListScreen.addEntry(result.schematicName(), path, false);
            MaterialDataStore.cacheMaterialList(path, result.materials());

//#if MC < 260102
            Minecraft.getInstance().setScreen(new MaterialListScreen());
//#else
            //$$ Minecraft.getInstance().setScreenAndShow(new MaterialListScreen());
//#endif
        } else {
            LitematListMod.LOGGER.warn("[TxtBrowserScreen] 导入失败: 格式不符或物品验证失败: {}", path);
            MaterialListScreen.setError(I18n.tr("litematlist.import.error"));
//#if MC < 260102
            Minecraft.getInstance().setScreen(new MaterialListScreen());
//#else
            //$$ Minecraft.getInstance().setScreenAndShow(new MaterialListScreen());
//#endif
        }
    }
}
