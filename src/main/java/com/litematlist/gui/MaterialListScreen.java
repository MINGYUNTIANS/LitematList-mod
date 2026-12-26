package com.litematlist.gui;

import com.litematlist.LitematListMod;
import com.litematlist.gui.browser.NewEntryScreen;
import com.litematlist.gui.browser.SchematicBrowserScreen;
import com.litematlist.gui.browser.TxtBrowserScreen;
import com.litematlist.gui.config.GuiConfigs;
import com.litematlist.gui.stocking.StockingAreaScreen;
import com.litematlist.hud.HudConfigScreen;
import com.litematlist.hud.MaterialListHudRenderer;
import com.litematlist.integration.MaterialListInjector;
import com.litematlist.integration.SyncmaticaBridge;
import com.litematlist.material.upload.UploadSelection;
import com.litematlist.preview.SchematicPreviewHelper;
import com.litematlist.schematic.LitematicaBridge;
import com.litematlist.stocking.StockingManager;
import com.litematlist.util.I18n;
//#if MC < 12001
//$$ import com.mojang.blaze3d.systems.RenderSystem;
//$$ import com.mojang.blaze3d.vertex.PoseStack;
//#elseif MC >= 260102 && MC < 260300
//$$ import com.mojang.blaze3d.textures.GpuSampler;
//$$ import com.mojang.blaze3d.textures.GpuTextureView;
//#elseif MC >= 260300
//$$ import com.mojang.renderpearl.api.textures.GpuSampler;
//$$ import com.mojang.renderpearl.api.textures.GpuTextureView;
//#endif

import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
//#if MC >= 260102
//$$ import fi.dy.masa.malilib.render.GuiContext;
//#endif

import net.minecraft.client.Minecraft;
//#if MC < 12001
//$$ import net.minecraft.client.gui.GuiComponent;
//#endif
//#if MC >= 12001 && MC < 260102
import net.minecraft.client.gui.GuiGraphics;
//#elseif MC == 11701
//$$ import net.minecraft.network.chat.TextComponent;
//#endif
//#if MC == 12104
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
import net.minecraft.client.input.MouseButtonEvent;
//#endif
//#if MC >= 12108 && MC < 260400
import net.minecraft.client.renderer.RenderPipelines;
//#endif
//#if MC >= 260102
//$$ import net.minecraft.client.renderer.state.gui.BlitRenderState;
//#endif
//#if MC >= 11904 && MC < 260200
import net.minecraft.network.chat.Component;
//#endif
//#if MC < 12111
import net.minecraft.resources.ResourceLocation;
//#endif
//#if MC < 12101
//$$ import net.minecraft.util.FormattedCharSequence;
//#elseif MC >= 12111
//$$ import net.minecraft.resources.Identifier;
//#endif

//#if MC >= 260102
//$$ import org.apache.commons.lang3.tuple.Pair;
//$$ import org.joml.Matrix3x2f;
//#endif
//#if MC < 260300
import org.lwjgl.glfw.GLFW;
//#endif

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class MaterialListScreen extends GuiBase {

    private static final List<LoadedEntry> loadedEntries = new ArrayList<>();

    private int scrollOffset = 0;
    private static final int ROW_HEIGHT = 22;
    private static final int HEADER_TOP = 35;
    private static final int HEADER_HEIGHT = 18;
    private static final int LIST_TOP = HEADER_TOP + HEADER_HEIGHT + 2;
    private static final int PIN_AREA_WIDTH = 22;
    private static final int PIN_ICON_SIZE = 16;
    private static final int PIN_ICON_X = 10;
    private static final int PIN_ICON_Y_OFFSET = 2;
    private int visibleRows;
    private boolean scrollbarDragging = false;

    private static String errorMessage = null;
    private static long errorMessageTime = 0;

    public static void setError(String msg) {
        errorMessage = msg;
        errorMessageTime = System.currentTimeMillis();
    }

//#if MC < 12111
    private static final ResourceLocation PIN_EMPTY =
//#endif
//#if MC >= 12101 && MC < 12111
            ResourceLocation.fromNamespaceAndPath("litematlist", "textures/gui/pin/empty.png");
//#elseif MC == 11701
            //$$ new ResourceLocation("litematlist", "textures/gui/pin/empty.png");
//#elseif MC >= 11904 && MC < 12101
            //$$ ResourceLocation.tryBuild("litematlist", "textures/gui/pin/empty.png");
//#endif
//#if MC < 12111
    private static final ResourceLocation PIN_FAVORITE =
//#endif
//#if MC >= 12101 && MC < 12111
            ResourceLocation.fromNamespaceAndPath("litematlist", "textures/gui/pin/favorite.png");
//#elseif MC == 11701
            //$$ new ResourceLocation("litematlist", "textures/gui/pin/favorite.png");
//#elseif MC >= 11904 && MC < 12101
            //$$ ResourceLocation.tryBuild("litematlist", "textures/gui/pin/favorite.png");
//#endif
//#if MC < 12111
    private static final ResourceLocation PIN_HOVERED_EMPTY =
//#endif
//#if MC >= 12101 && MC < 12111
            ResourceLocation.fromNamespaceAndPath(
                    "litematlist", "textures/gui/pin/hovered_empty.png");
//#elseif MC == 11701
            //$$ new ResourceLocation("litematlist", "textures/gui/pin/hovered_empty.png");
//#elseif MC >= 11904 && MC < 12101
            //$$ ResourceLocation.tryBuild("litematlist", "textures/gui/pin/hovered_empty.png");
//#endif
//#if MC < 12111
    private static final ResourceLocation PIN_HOVERED_FAVORITE =
//#endif
//#if MC >= 12101 && MC < 12111
            ResourceLocation.fromNamespaceAndPath(
                    "litematlist", "textures/gui/pin/hovered_favorite.png");
//#elseif MC == 11701
            //$$ new ResourceLocation("litematlist", "textures/gui/pin/hovered_favorite.png");
//#elseif MC >= 11904 && MC < 12101
            //$$ ResourceLocation.tryBuild("litematlist", "textures/gui/pin/hovered_favorite.png");
//#endif
//#if MC < 12111
    private static final ResourceLocation PIN_FOCUSED =
//#endif
//#if MC >= 12101 && MC < 12111
            ResourceLocation.fromNamespaceAndPath(
                    "litematlist", "textures/gui/pin/focused_outline.png");
//#elseif MC == 11701
            //$$ new ResourceLocation("litematlist", "textures/gui/pin/focused_outline.png");
//#elseif MC >= 11904 && MC < 12101
            //$$ ResourceLocation.tryBuild("litematlist", "textures/gui/pin/focused_outline.png");
//#endif
//#if MC < 12111
    private static final ResourceLocation FOLDER_ICON =
//#endif
//#if MC >= 12101 && MC < 12111
            ResourceLocation.fromNamespaceAndPath("litematlist", "textures/gui/folder.png");
//#elseif MC == 11701
            //$$ new ResourceLocation("litematlist", "textures/gui/folder.png");
//#elseif MC >= 11904 && MC < 12101
            //$$ ResourceLocation.tryBuild("litematlist", "textures/gui/folder.png");
//#endif
//#if MC < 12111
    private static final ResourceLocation SYNC_LOGO_TEXTURE =
//#endif
//#if MC >= 12101 && MC < 12111
            ResourceLocation.fromNamespaceAndPath(
                    "litematlist", "textures/gui/syncmatica_logo.png");
//#elseif MC == 11701
            //$$ new ResourceLocation("litematlist", "textures/gui/syncmatica_logo.png");
//#elseif MC >= 11904 && MC < 12101
            //$$ ResourceLocation.tryBuild("litematlist", "textures/gui/syncmatica_logo.png");
//#else
    //$$ private static final Identifier PIN_EMPTY =
            //$$ Identifier.fromNamespaceAndPath("litematlist", "textures/gui/pin/empty.png");
    //$$ private static final Identifier PIN_FAVORITE =
            //$$ Identifier.fromNamespaceAndPath("litematlist", "textures/gui/pin/favorite.png");
    //$$ private static final Identifier PIN_HOVERED_EMPTY =
            //$$ Identifier.fromNamespaceAndPath("litematlist", "textures/gui/pin/hovered_empty.png");
    //$$ private static final Identifier PIN_HOVERED_FAVORITE =
            //$$ Identifier.fromNamespaceAndPath("litematlist", "textures/gui/pin/hovered_favorite.png");
    //$$ private static final Identifier PIN_FOCUSED =
            //$$ Identifier.fromNamespaceAndPath("litematlist", "textures/gui/pin/focused_outline.png");
    //$$ private static final Identifier FOLDER_ICON =
            //$$ Identifier.fromNamespaceAndPath("litematlist", "textures/gui/folder.png");
    //$$ private static final Identifier SYNC_LOGO_TEXTURE =
            //$$ Identifier.fromNamespaceAndPath("litematlist", "textures/gui/syncmatica_logo.png");
//#endif

    private enum SortMode {
        NONE,
        NAME_ASC,
        NAME_DESC
    }

    private SortMode sortMode = SortMode.NONE;

    private int draggedIndex = -1;
    private int dragStartY = 0;
    private boolean isDragging = false;

    private int syncBtnX, syncBtnY, syncBtnW, syncBtnH;
    private int importBtnX, importBtnY, importBtnW, importBtnH;
    private int addBtnX, addBtnY, addBtnW, addBtnH;

    private final List<PreviewBtnInfo> previewBtnInfos = new ArrayList<>();

    private record PreviewBtnInfo(int x, int y, int w, int h, boolean disabled) {}

    public MaterialListScreen() {
        super();
        this.title = I18n.tr("litematlist.title.material_list");
    }

    @Override
    public void initGui() {
        super.initGui();

        int listHeight = this.height - 40 - 5 - LIST_TOP;
        this.visibleRows = listHeight / ROW_HEIGHT;

//#if MC < 260102
        // "新建项目[+]" 按钮 —— 放在表头右侧，点击后选择新建项目文件夹或空材料列表
//#else
        //$$ // "新建项目材料列表[+]" 按钮 —— 放在表头右侧
//#endif
        String newProjLabel = I18n.tr("litematlist.button.new_project");
        int newProjW = this.font.width(newProjLabel) + 16;
        ButtonGeneric newProjBtn =
                new ButtonGeneric(
                        34 + getHeaderTextWidth() + 16,
                        HEADER_TOP,
                        newProjW,
                        HEADER_HEIGHT,
                        newProjLabel);
        newProjBtn.setRenderDefaultBackground(true);
        this.addButton(
                newProjBtn,
                (IButtonActionListener)
//#if MC < 260102
                        (b, mb) -> Minecraft.getInstance().setScreen(new NewEntryScreen(this)));
//#else
                        //$$ (b, mb) ->
                                //$$ Minecraft.getInstance().setScreenAndShow(new NewEntryScreen(this)));
//#endif

        int buttonY = this.height - 38;
        int btnW = 80;
        int gap = 5;
//#if MC >= 12101
        int totalBtnW = 5 * btnW + 4 * gap; // 5 个按钮 + 4 个间隔
//#else
        //$$ int totalBtnW = 5 * btnW + 4 * gap;
//#endif
        int startX = (this.width - totalBtnW) / 2;

        importBtnX = startX;
        importBtnY = buttonY;
        importBtnW = btnW;
        importBtnH = 20;
        ButtonGeneric importBtn =
                new ButtonGeneric(
                        importBtnX,
                        importBtnY,
                        importBtnW,
                        importBtnH,
                        I18n.tr("litematlist.button.import_list_file"));
        importBtn.setRenderDefaultBackground(true);
        this.addButton(
                importBtn,
                (IButtonActionListener)
                        (b, mb) -> {
//#if MC < 260102
                            Minecraft client = Minecraft.getInstance();
                            // 延迟到下一 tick 打开，避免在按钮 mouseClicked 回调内同步 setScreen
                            // 触发 GuiSchematicBrowserBase/WidgetSchematicBrowser 的重入初始化问题。
                            client.execute(
                                    () -> {
                                        try {
                                            TxtBrowserScreen screen = new TxtBrowserScreen(this);
                                            client.setScreen(screen);

                                        } catch (Throwable t) {
                                            LitematListMod.LOGGER.error(
                                                    "[MaterialListScreen] 打开导入界面失败", t);
                                        }
                                    });
//#else
                            //$$ Minecraft.getInstance().setScreenAndShow(new TxtBrowserScreen(this));
//#endif
                        });

        addBtnX = startX + btnW + gap;
        addBtnY = buttonY;
        addBtnW = btnW;
        addBtnH = 20;
        ButtonGeneric addBtn =
                new ButtonGeneric(
                        addBtnX,
                        addBtnY,
                        addBtnW,
                        addBtnH,
                        I18n.tr("litematlist.button.add_material_list"));
        addBtn.setRenderDefaultBackground(true);
        this.addButton(
                addBtn,
                (IButtonActionListener)
                        (b, mb) -> {
//#if MC < 260102
                            Minecraft.getInstance().setScreen(new SchematicBrowserScreen(this));
//#else
                            //$$ Minecraft.getInstance()
                                    //$$ .setScreenAndShow(new SchematicBrowserScreen(this));
//#endif
                        });

        syncBtnX = startX + 2 * (btnW + gap);
        syncBtnY = buttonY;
        syncBtnW = btnW;
        syncBtnH = 20;
        ButtonGeneric syncBtn =
                new ButtonGeneric(
                        syncBtnX,
                        syncBtnY,
                        syncBtnW,
                        syncBtnH,
                        I18n.tr("litematlist.button.sync_from_projection"));
        syncBtn.setRenderDefaultBackground(true);
        this.addButton(
                syncBtn,
                (IButtonActionListener)
                        (b, mb) -> {
                            if (SyncmaticaBridge.isModLoaded() && isShiftKeyDown()) {
                                // shift+点击：从 Syncmatica 同步已认领的材料
                                syncFromSyncmatica();
                            } else {
                                syncFromLitematica();
                            }
                            this.scrollOffset = 0;
                            initGui();
                        });

        ButtonGeneric closeBtn =
                new ButtonGeneric(
                        startX + 3 * (btnW + gap),
                        buttonY,
                        btnW,
                        20,
                        I18n.tr("litematlist.button.close"));
        closeBtn.setRenderDefaultBackground(true);
        this.addButton(
                closeBtn,
                (IButtonActionListener)
                        (b, mb) -> {
                            closeGui(true);
                        });

        ButtonGeneric configBtn =
                new ButtonGeneric(
                        startX + 4 * (btnW + gap),
                        buttonY,
                        btnW,
                        20,
                        I18n.tr("litematlist.button.config"));
        configBtn.setRenderDefaultBackground(true);
        this.addButton(
                configBtn,
                (IButtonActionListener)
                        (b, mb) -> {
//#if MC < 260102
                            Minecraft.getInstance().setScreen(new GuiConfigs());
//#else
                            //$$ Minecraft.getInstance().setScreenAndShow(new GuiConfigs());
//#endif
                        });

        // 「上传区域」按钮（主页面右上角，作者署名下方；在右侧）
        {
            String uploadLabel = I18n.tr("litematlist.button.upload_area");
            int uploadW = this.font.width(uploadLabel) + 16;
            int uploadAreaBtnX = this.width - uploadW - 10;
            int uploadAreaBtnY = 26;
            ButtonGeneric uploadAreaBtn =
                    new ButtonGeneric(uploadAreaBtnX, uploadAreaBtnY, uploadW, 20, uploadLabel);
            uploadAreaBtn.setRenderDefaultBackground(true);
            this.addButton(
                    uploadAreaBtn,
                    (IButtonActionListener)
                            (b, mb) -> {
                                Minecraft.getInstance()
//#if MC < 260102
                                        .setScreen(new UploadAreaScreen(MaterialListScreen.this));
//#else
                                        //$$ .setScreenAndShow(
                                                //$$ new UploadAreaScreen(MaterialListScreen.this));
//#endif
                            });
//#if MC < 260200

//#endif
            // HUD界面设置按钮（上传区域左侧）
            String hudConfigLabel = I18n.tr("litematlist.button.hud_config");
            int hudConfigW = this.font.width(hudConfigLabel) + 16;
            // 备货区域按钮：位于「HUD界面设置」与「上传区域」之间
            String stockingLabel = I18n.tr("litematlist.button.stocking_area");
            int stockingW = this.font.width(stockingLabel) + 16;
            int stockingX = this.width - uploadW - 10 - 8 - stockingW;
            ButtonGeneric stockingBtn =
                    new ButtonGeneric(stockingX, 26, stockingW, 20, stockingLabel);
            stockingBtn.setRenderDefaultBackground(true);
            this.addButton(
                    stockingBtn,
                    (IButtonActionListener)
                            (b, mb) -> {
                                Minecraft.getInstance()
//#if MC < 260102
                                        .setScreen(new StockingAreaScreen(MaterialListScreen.this));
//#else
                                        //$$ .setScreenAndShow(
                                                //$$ new StockingAreaScreen(MaterialListScreen.this));
//#endif
                            });
            ButtonGeneric hudConfigBtn =
                    new ButtonGeneric(
                            stockingX - hudConfigW - 8, 26, hudConfigW, 20, hudConfigLabel);
            hudConfigBtn.setRenderDefaultBackground(true);
            this.addButton(
                    hudConfigBtn,
                    (IButtonActionListener)
                            (b, mb) -> {
//#if MC < 260102
                                Minecraft.getInstance().setScreen(new HudConfigScreen(this));
//#else
                                //$$ Minecraft.getInstance().setScreenAndShow(new HudConfigScreen(this));
//#endif
                            });
        }

        createRowButtons();
    }

    /** 按文字实际宽度计算按钮最小宽度（左右各 4px 内边距） */
    private int buttonWidth(String label) {
        return Math.max(20, this.font.width(label) + 8);
    }

    private void createRowButtons() {
        int visibleRows = this.getVisibleRows();
        List<LoadedEntry> display = getDisplayEntries();
        int maxIdx = Math.min(display.size(), scrollOffset + visibleRows);
        boolean previewAvailable = SchematicPreviewHelper.isAvailable();

        previewBtnInfos.clear();

        for (int i = scrollOffset; i < maxIdx; i++) {
            LoadedEntry entry = display.get(i);
            int rowY = LIST_TOP + (i - scrollOffset) * ROW_HEIGHT;
            final int rowIdx = loadedEntries.indexOf(entry);

            if (entry.isProject) {
                boolean locked = entry.uploaded;
                int btnW = buttonWidth(I18n.tr("litematlist.button.rename"));
                int openBtnW = buttonWidth(I18n.tr("litematlist.button.open"));
                int settingsBtnW = buttonWidth(I18n.tr("litematlist.button.settings"));
                int deleteBtnW = buttonWidth(I18n.tr("litematlist.button.delete"));
                int viewTotalW = buttonWidth(I18n.tr("litematlist.button.view_total_material"));
                int rawMaterialsW = buttonWidth(I18n.tr("litematlist.button.raw_materials"));
                int gap = 2;
                int deleteX = this.width - 12 - deleteBtnW;
                int settingsX = deleteX - settingsBtnW - gap;
                int viewTotalX = settingsX - viewTotalW - gap;
                int rawMaterialsX = viewTotalX - rawMaterialsW - gap;
                int renameX = rawMaterialsX - btnW - gap;
                int openX = renameX - openBtnW - gap;

                ButtonGeneric openBtn =
                        new ButtonGeneric(
                                openX, rowY + 1, openBtnW, 20, I18n.tr("litematlist.button.open"));
                openBtn.setRenderDefaultBackground(true);
                final String projectId = entry.name();
                this.addButton(
                        openBtn,
                        (IButtonActionListener)
                                (b, mb) -> {
                                    List<LoadedEntry> children = getProjectEntries(projectId);
                                    Minecraft.getInstance()
//#if MC < 260102
                                            .setScreen(
//#else
                                            //$$ .setScreenAndShow(
//#endif
                                                    new ProjectScreen(this, projectId, children));
                                });

                ButtonGeneric renameBtn =
                        new ButtonGeneric(
                                renameX, rowY + 1, btnW, 20, I18n.tr("litematlist.button.rename"));
                renameBtn.setRenderDefaultBackground(true);
                if (locked) renameBtn.setEnabled(false);
                final int idx = rowIdx;
                this.addButton(
                        renameBtn,
                        (IButtonActionListener)
                                (b, mb) ->
                                        Minecraft.getInstance()
//#if MC < 260102
                                                .setScreen(
//#else
                                                //$$ .setScreenAndShow(
//#endif
                                                        new RenameScreen(this, idx, entry.name())));

                ButtonGeneric rawMaterialsBtn =
                        new ButtonGeneric(
                                rawMaterialsX,
                                rowY + 1,
                                rawMaterialsW,
                                20,
                                I18n.tr("litematlist.button.raw_materials"));
                rawMaterialsBtn.setRenderDefaultBackground(true);
                this.addButton(
                        rawMaterialsBtn,
                        (IButtonActionListener)
                                (b, mb) -> {
                                    List<LoadedEntry> children = getProjectEntries(projectId);
                                    Minecraft.getInstance()
//#if MC < 260102
                                            .setScreen(
//#else
                                            //$$ .setScreenAndShow(
//#endif
                                                    new RawMaterialScreen(this, projectId, null));
                                });

                ButtonGeneric viewTotalBtn =
                        new ButtonGeneric(
                                viewTotalX,
                                rowY + 1,
                                viewTotalW,
                                20,
                                I18n.tr("litematlist.button.view_total_material"));
                viewTotalBtn.setRenderDefaultBackground(true);
                this.addButton(
                        viewTotalBtn,
                        (IButtonActionListener)
                                (b, mb) -> {
                                    List<LoadedEntry> children = getProjectEntries(projectId);
                                    Minecraft.getInstance()
//#if MC < 260102
                                            .setScreen(
//#else
                                            //$$ .setScreenAndShow(
//#endif
                                                    new ProjectSummaryScreen(
                                                            this, projectId, children));
                                });

                ButtonGeneric settingsBtn =
                        new ButtonGeneric(
                                settingsX,
                                rowY + 1,
                                settingsBtnW,
                                20,
                                I18n.tr("litematlist.button.settings"));
                settingsBtn.setRenderDefaultBackground(true);
//#if MC < 260102
                // 设置按钮始终可用；上传占用只在设置界面内禁用对应上传按钮
//#endif
                this.addButton(
                        settingsBtn,
                        (IButtonActionListener)
                                (b, mb) ->
                                        Minecraft.getInstance()
//#if MC < 260102
                                                .setScreen(new MaterialConfigScreen(this, entry)));
//#else
                                                //$$ .setScreenAndShow(
                                                        //$$ new MaterialConfigScreen(this, entry)));
//#endif

                ButtonGeneric deleteBtn =
                        new ButtonGeneric(
                                deleteX,
                                rowY + 1,
                                deleteBtnW,
                                20,
                                I18n.tr("litematlist.button.delete"));
                deleteBtn.setRenderDefaultBackground(true);
                if (locked || isPcpUploaded(entry)) deleteBtn.setEnabled(false);
                final int idx2 = rowIdx;
                final String projName = entry.name();
                this.addButton(
                        deleteBtn,
                        (IButtonActionListener)
                                (b, mb) -> {
                                    Minecraft.getInstance()
//#if MC < 260102
                                            .setScreen(
//#else
                                            //$$ .setScreenAndShow(
//#endif
                                                    new ConfirmScreen(
                                                            MaterialListScreen.this,
                                                            I18n.tr(
                                                                    "litematlist.warn.delete_project_title"),
                                                            I18n.tr(
                                                                    "litematlist.warn.delete_project",
                                                                    projName),
                                                            () -> deleteProject(idx2)));
                                });
                continue;
            }

            boolean locked = entry.uploaded;

            if (entry.manualList) {
                int addToProjW = buttonWidth(I18n.tr("litematlist.button.add_to_project"));
                int renameW = buttonWidth(I18n.tr("litematlist.button.rename"));
                int viewBtnW = buttonWidth(I18n.tr("litematlist.button.view_material_list"));
                int removeBtnW = buttonWidth(I18n.tr("litematlist.button.remove"));
                int gap = 2;
                int removeX = this.width - 12 - removeBtnW;
                int settingsWidth = buttonWidth(I18n.tr("litematlist.button.settings"));
                int settingsX = removeX - settingsWidth - gap;
                int viewX = settingsX - viewBtnW - gap;

                ButtonGeneric settings =
                        new ButtonGeneric(
                                settingsX,
                                rowY + 1,
                                settingsWidth,
                                20,
                                I18n.tr("litematlist.button.settings"));
                settings.setRenderDefaultBackground(true);
                this.addButton(
                        settings,
                        (IButtonActionListener)
                                (button, mouse) ->
                                        Minecraft.getInstance()
//#if MC < 260102
                                                .setScreen(new MaterialConfigScreen(this, entry)));
//#else
                                                //$$ .setScreenAndShow(
                                                        //$$ new MaterialConfigScreen(this, entry)));
//#endif

                int renameX = viewX - renameW - gap;
                int addToProjX = renameX - addToProjW - gap;

                ButtonGeneric addToProjBtn =
                        new ButtonGeneric(
                                addToProjX,
                                rowY + 1,
                                addToProjW,
                                20,
                                I18n.tr("litematlist.button.add_to_project"));
                addToProjBtn.setRenderDefaultBackground(true);
                if (locked || isPcpUploaded(entry)) addToProjBtn.setEnabled(false);
                final int moveIdx = rowIdx;
                this.addButton(
                        addToProjBtn,
                        (IButtonActionListener)
                                (b, mb) -> {
                                    List<LoadedEntry> projects = getProjectList();
                                    if (projects.isEmpty()) return;
                                    Minecraft.getInstance()
//#if MC < 260102
                                            .setScreen(
//#else
                                            //$$ .setScreenAndShow(
//#endif
                                                    new ProjectSelectScreen(
                                                            this, moveIdx, projects));
                                });

                ButtonGeneric renameBtn =
                        new ButtonGeneric(
                                renameX,
                                rowY + 1,
                                renameW,
                                20,
                                I18n.tr("litematlist.button.rename"));
                renameBtn.setRenderDefaultBackground(true);
                if (locked) renameBtn.setEnabled(false);
                final int renameIdx = rowIdx;
                this.addButton(
                        renameBtn,
                        (IButtonActionListener)
                                (b, mb) ->
                                        Minecraft.getInstance()
//#if MC < 260102
                                                .setScreen(
//#else
                                                //$$ .setScreenAndShow(
//#endif
                                                        new RenameScreen(
                                                                this, renameIdx, entry.name())));

                ButtonGeneric viewBtn =
                        new ButtonGeneric(
                                viewX,
                                rowY + 1,
                                viewBtnW,
                                20,
                                I18n.tr("litematlist.button.view_material_list"));
                viewBtn.setRenderDefaultBackground(true);
                this.addButton(
                        viewBtn,
                        (IButtonActionListener)
                                (b, mb) ->
                                        Minecraft.getInstance()
//#if MC < 260102
                                                .setScreen(
//#else
                                                //$$ .setScreenAndShow(
//#endif
                                                        new MaterialDetailScreen(
                                                                this,
                                                                entry.name(),
                                                                entry.filePath())));

                ButtonGeneric removeBtn =
                        new ButtonGeneric(
                                removeX,
                                rowY + 1,
                                removeBtnW,
                                20,
                                I18n.tr("litematlist.button.remove"));
                removeBtn.setRenderDefaultBackground(true);
                if (locked || isPcpUploaded(entry)) removeBtn.setEnabled(false);
                final int removeIdx = rowIdx;
                this.addButton(
                        removeBtn,
                        (IButtonActionListener)
                                (b, mb) -> {
                                    removeEntry(removeIdx);
                                    scrollOffset =
                                            Math.min(
                                                    scrollOffset,
                                                    Math.max(
                                                            0,
                                                            loadedEntries.size()
                                                                    - getVisibleRows()));
                                    initGui();
                                });
                continue;
            }

            if (SyncmaticaBridge.isSyncPath(entry.filePath())) {
                int rawMaterialsW = buttonWidth(I18n.tr("litematlist.button.raw_materials"));
                int viewBtnW = buttonWidth(I18n.tr("litematlist.button.view_material_list"));
                int settingsBtnW = buttonWidth(I18n.tr("litematlist.button.settings"));
                int removeBtnW = buttonWidth(I18n.tr("litematlist.button.remove"));
                int gap = 2;
                int removeX = this.width - 12 - removeBtnW;
                int settingsX = removeX - settingsBtnW - gap;
                int viewX = settingsX - viewBtnW - gap;
                int rawMaterialsX = viewX - rawMaterialsW - gap;

                ButtonGeneric rawMaterialsBtn =
                        new ButtonGeneric(
                                rawMaterialsX,
                                rowY + 1,
                                rawMaterialsW,
                                20,
                                I18n.tr("litematlist.button.raw_materials"));
                rawMaterialsBtn.setRenderDefaultBackground(true);
                this.addButton(
                        rawMaterialsBtn,
                        (IButtonActionListener)
                                (b, mb) ->
                                        Minecraft.getInstance()
//#if MC < 260102
                                                .setScreen(
//#else
                                                //$$ .setScreenAndShow(
//#endif
                                                        new RawMaterialScreen(
                                                                this,
                                                                entry.name(),
                                                                entry.filePath())));

                ButtonGeneric viewBtn =
                        new ButtonGeneric(
                                viewX,
                                rowY + 1,
                                viewBtnW,
                                20,
                                I18n.tr("litematlist.button.view_material_list"));
                viewBtn.setRenderDefaultBackground(true);
                this.addButton(
                        viewBtn,
                        (IButtonActionListener)
                                (b, mb) ->
                                        Minecraft.getInstance()
//#if MC < 260102
                                                .setScreen(
//#else
                                                //$$ .setScreenAndShow(
//#endif
                                                        new MaterialDetailScreen(
                                                                this,
                                                                entry.name(),
                                                                entry.filePath())));

                ButtonGeneric settingsBtn =
                        new ButtonGeneric(
                                settingsX,
                                rowY + 1,
                                settingsBtnW,
                                20,
                                I18n.tr("litematlist.button.settings"));
                settingsBtn.setRenderDefaultBackground(true);
                this.addButton(
                        settingsBtn,
                        (IButtonActionListener)
                                (b, mb) ->
                                        Minecraft.getInstance()
//#if MC < 260102
                                                .setScreen(new MaterialConfigScreen(this, entry)));
//#else
                                                //$$ .setScreenAndShow(
                                                        //$$ new MaterialConfigScreen(this, entry)));
//#endif

                ButtonGeneric removeBtn =
                        new ButtonGeneric(
                                removeX,
                                rowY + 1,
                                removeBtnW,
                                20,
                                I18n.tr("litematlist.button.remove"));
                removeBtn.setRenderDefaultBackground(true);
                final int syncRemoveIdx = rowIdx;
                this.addButton(
                        removeBtn,
                        (IButtonActionListener)
                                (b, mb) -> {
                                    removeEntry(syncRemoveIdx);
                                    scrollOffset =
                                            Math.min(
                                                    scrollOffset,
                                                    Math.max(
                                                            0,
                                                            loadedEntries.size()
                                                                    - getVisibleRows()));
                                    initGui();
                                });
                continue;
            }

            int addToProjW = buttonWidth(I18n.tr("litematlist.button.add_to_project"));
            int previewBtnW =
                    Math.max(
                            buttonWidth(I18n.tr("litematlist.button.preview_schematic")),
                            buttonWidth(I18n.tr("litematlist.button.rename")));
            int rawMaterialsW = buttonWidth(I18n.tr("litematlist.button.raw_materials"));
            int viewBtnW = buttonWidth(I18n.tr("litematlist.button.view_material_list"));
            int settingsBtnW = buttonWidth(I18n.tr("litematlist.button.settings"));
            int removeBtnW = buttonWidth(I18n.tr("litematlist.button.remove"));
            int gap = 2;
            int removeX = this.width - 12 - removeBtnW;
            int settingsX = removeX - settingsBtnW - gap;
            int viewX = settingsX - viewBtnW - gap;
            int rawMaterialsX = viewX - rawMaterialsW - gap;
            int previewX = rawMaterialsX - previewBtnW - gap;
            int addToProjX = previewX - addToProjW - gap;

            ButtonGeneric addToProjBtn =
                    new ButtonGeneric(
                            addToProjX,
                            rowY + 1,
                            addToProjW,
                            20,
                            I18n.tr("litematlist.button.add_to_project"));
            addToProjBtn.setRenderDefaultBackground(true);
            if (locked || isPcpUploaded(entry)) addToProjBtn.setEnabled(false);
            final int moveIdx = rowIdx;
            this.addButton(
                    addToProjBtn,
                    (IButtonActionListener)
                            (b, mb) -> {
                                List<LoadedEntry> projects = getProjectList();
                                if (projects.isEmpty()) return;
                                Minecraft.getInstance()
//#if MC < 260102
                                        .setScreen(
//#else
                                        //$$ .setScreenAndShow(
//#endif
                                                new ProjectSelectScreen(this, moveIdx, projects));
                            });

            if (!SyncmaticaBridge.isSyncPath(entry.filePath())
                    && !isTxtEntry(entry)
                    && !isJsonEntry(entry)
                    && !isCsvEntry(entry)) {
                ButtonGeneric previewBtn =
                        new ButtonGeneric(
                                previewX,
                                rowY + 1,
                                previewBtnW,
                                20,
                                I18n.tr("litematlist.button.preview_schematic"));
                previewBtn.setRenderDefaultBackground(true);
                if (!previewAvailable) {
                    previewBtn.setEnabled(false);
                }
                this.addButton(
                        previewBtn,
                        (IButtonActionListener)
                                (b, mb) -> {
                                    SchematicPreviewHelper.openFullscreenPreview(
                                            this, entry.filePath(), entry.fromLitematica());
                                });
                previewBtnInfos.add(
                        new PreviewBtnInfo(previewX, rowY + 1, previewBtnW, 20, !previewAvailable));
            } else if (isTxtEntry(entry) || isJsonEntry(entry) || isCsvEntry(entry)) {
                ButtonGeneric renameBtn =
                        new ButtonGeneric(
                                previewX,
                                rowY + 1,
                                previewBtnW,
                                20,
                                I18n.tr("litematlist.button.rename"));
                renameBtn.setRenderDefaultBackground(true);
                if (locked) renameBtn.setEnabled(false);
                final int renameIdx = rowIdx;
                this.addButton(
                        renameBtn,
                        (IButtonActionListener)
                                (b, mb) -> {
                                    Minecraft.getInstance()
//#if MC < 260102
                                            .setScreen(
//#else
                                            //$$ .setScreenAndShow(
//#endif
                                                    new RenameScreen(
                                                            this, renameIdx, entry.name()));
                                });
            }

            ButtonGeneric rawMaterialsBtn =
                    new ButtonGeneric(
                            rawMaterialsX,
                            rowY + 1,
                            rawMaterialsW,
                            20,
                            I18n.tr("litematlist.button.raw_materials"));
            rawMaterialsBtn.setRenderDefaultBackground(true);
            this.addButton(
                    rawMaterialsBtn,
                    (IButtonActionListener)
                            (b, mb) -> {
                                Minecraft.getInstance()
//#if MC < 260102
                                        .setScreen(
//#else
                                        //$$ .setScreenAndShow(
//#endif
                                                new RawMaterialScreen(
                                                        this, entry.name(), entry.filePath()));
                            });

            ButtonGeneric viewBtn =
                    new ButtonGeneric(
                            viewX,
                            rowY + 1,
                            viewBtnW,
                            20,
                            I18n.tr("litematlist.button.view_material_list"));
            viewBtn.setRenderDefaultBackground(true);
//#if MC >= 260102
            //$$ final int viewIdx = rowIdx;
//#endif
            this.addButton(
                    viewBtn,
                    (IButtonActionListener)
                            (b, mb) -> {
                                Minecraft.getInstance()
//#if MC < 260102
                                        .setScreen(
//#else
                                        //$$ .setScreenAndShow(
//#endif
                                                new MaterialDetailScreen(
                                                        this, entry.name(), entry.filePath()));
                            });

            ButtonGeneric settingsBtn =
                    new ButtonGeneric(
                            settingsX,
                            rowY + 1,
                            settingsBtnW,
                            20,
                            I18n.tr("litematlist.button.settings"));
            settingsBtn.setRenderDefaultBackground(true);
            this.addButton(
                    settingsBtn,
                    (IButtonActionListener)
                            (b, mb) ->
                                    Minecraft.getInstance()
//#if MC < 260102
                                            .setScreen(new MaterialConfigScreen(this, entry)));
//#else
                                            //$$ .setScreenAndShow(
                                                    //$$ new MaterialConfigScreen(this, entry)));
//#endif

            ButtonGeneric removeBtn =
                    new ButtonGeneric(
                            removeX,
                            rowY + 1,
                            removeBtnW,
                            20,
                            I18n.tr("litematlist.button.remove"));
            removeBtn.setRenderDefaultBackground(true);
            if (locked || isPcpUploaded(entry)) removeBtn.setEnabled(false);
            final int removeIdx = rowIdx;
            this.addButton(
                    removeBtn,
                    (IButtonActionListener)
                            (b, mb) -> {
                                removeEntry(removeIdx);
                                scrollOffset =
                                        Math.min(
                                                scrollOffset,
                                                Math.max(
                                                        0,
                                                        loadedEntries.size() - getVisibleRows()));
                                initGui();
                            });
        }
    }

    private int getVisibleRows() {
        return (this.height - 40 - 5 - LIST_TOP) / ROW_HEIGHT;
    }

    private List<LoadedEntry> getDisplayEntries() {
        // 只显示根级别条目（projectId == null）
        List<LoadedEntry> entries = new ArrayList<>();
        for (LoadedEntry e : loadedEntries) {
            if (e.projectId == null) entries.add(e);
        }

        List<LoadedEntry> projects = new ArrayList<>();
        List<LoadedEntry> materials = new ArrayList<>();
        for (LoadedEntry e : entries) {
            if (e.isProject) projects.add(e);
            else materials.add(e);
        }

        Comparator<LoadedEntry> nameCmp =
                (sortMode == SortMode.NAME_ASC)
                        ? Comparator.comparing(LoadedEntry::name, String.CASE_INSENSITIVE_ORDER)
                        : (sortMode == SortMode.NAME_DESC)
                                ? Comparator.comparing(
                                                LoadedEntry::name, String.CASE_INSENSITIVE_ORDER)
                                        .reversed()
                                : null;

        if (nameCmp != null) {
            projects.sort(nameCmp);
        }
//#if MC >= 12101
        // 材料列表：置顶优先，然后按名称
//#endif
        if (nameCmp != null) {
            materials.sort(
                    (a, b) -> {
                        int c = Boolean.compare(!a.pinned, !b.pinned);
                        if (c != 0) return c;
                        return nameCmp != null ? nameCmp.compare(a, b) : 0;
                    });
        } else {
            materials.sort(Comparator.comparing((LoadedEntry e) -> !e.pinned));
        }

        projects.addAll(materials);
        return projects;
    }

    private void cycleSortMode() {
        switch (sortMode) {
            case NONE -> sortMode = SortMode.NAME_ASC;
            case NAME_ASC -> sortMode = SortMode.NAME_DESC;
            case NAME_DESC -> sortMode = SortMode.NONE;
        }

        // 应用排序到 loadedEntries（保留项目内条目）
        List<LoadedEntry> subEntries = new ArrayList<>();
        for (LoadedEntry e : loadedEntries) {
            if (e.projectId != null) subEntries.add(e);
        }
        List<LoadedEntry> sorted = getDisplayEntries();
        loadedEntries.clear();
        loadedEntries.addAll(sorted);
        loadedEntries.addAll(subEntries);
        scrollOffset = 0;
        initGui();
    }

    private void togglePin(int displayIndex) {
        List<LoadedEntry> display = getDisplayEntries();
        if (displayIndex < 0 || displayIndex >= display.size()) return;
        LoadedEntry entry = display.get(displayIndex);
        if (entry.isProject) return;
        if (SyncmaticaBridge.isSyncPath(entry.filePath())) return;
        entry.pinned = !entry.pinned;
//#if MC >= 12101

//#endif
        MaterialDataStore.savePersistence();

        // 重新排序：只重排根级别条目，保留项目内条目
        List<LoadedEntry> projects = new ArrayList<>();
        for (LoadedEntry e : loadedEntries) {
            if (e.projectId != null) projects.add(e);
        }
        List<LoadedEntry> reordered = getDisplayEntries();
        loadedEntries.clear();
        loadedEntries.addAll(reordered);
        loadedEntries.addAll(projects);
        initGui();
    }

    private int getRowAtY(int mouseY) {
        if (mouseY < LIST_TOP) return -1;
        List<LoadedEntry> display = getDisplayEntries();
        int row = (mouseY - LIST_TOP) / ROW_HEIGHT + scrollOffset;
        if (row >= display.size()) return -1;
        return row;
    }

    private boolean isInPinArea(int mouseX) {
        return mouseX >= PIN_ICON_X && mouseX <= PIN_ICON_X + PIN_ICON_SIZE;
    }

    @Override
//#if MC >= 12110 && MC < 260102
    public boolean onMouseClicked(MouseButtonEvent click, boolean isDrag) {
        if (super.onMouseClicked(click, isDrag)) return true;

        int mouseX = (int) click.x();
        int mouseY = (int) click.y();
        int button = click.button();
//#elseif MC < 12101
    //$$ public boolean mouseClicked(double mouseX, double mouseY, int mouseButton) {
        //$$ if (super.mouseClicked(mouseX, mouseY, mouseButton)) return true;
        //$$ int button = mouseButton;
//#elseif MC >= 12101 && MC < 12110
    //$$ public boolean onMouseClicked(int mouseX, int mouseY, int button) {
        //$$ if (super.onMouseClicked(mouseX, mouseY, button)) return true;
//#else
    //$$ public boolean onMouseClicked(MouseButtonEvent event, boolean isDrag) {
        //$$ if (super.onMouseClicked(event, isDrag)) return true;
//$$
        //$$ int mouseX = (int) event.x();
        //$$ int mouseY = (int) event.y();
        //$$ int button = event.button();
//#endif

//#if MC < 260300
        if (button == 0) {
//#else
        //$$ if (button == 1) { // 左键（26.3 SDL：1，旧 GLFW 为 0）
//#endif
            // 检测表头点击（仅"名称"文字区域）
            int headerRight = 34 + getHeaderTextWidth() + 10;
            if (mouseY >= HEADER_TOP
                    && mouseY <= HEADER_TOP + HEADER_HEIGHT
                    && mouseX >= 10
                    && mouseX <= headerRight) {
//#if MC >= 12101

//#endif
                cycleSortMode();
                return true;
            }

            // 检测置顶区域点击（项目文件夹不响应）
            List<LoadedEntry> display = getDisplayEntries();
            int row = getRowAtY((int) mouseY);
            if (row >= 0 && row < display.size() && isInPinArea((int) mouseX)) {
                LoadedEntry entry = display.get(row);
                if (!entry.isProject) {
                    togglePin(row);
                    return true;
                }
            }

            // 检测列表区域拖拽（非按钮区域，非置顶区域）
            if (row >= 0
                    && row < display.size()
                    && mouseX >= 10 + PIN_AREA_WIDTH
                    && mouseX < this.width - 210) {
                draggedIndex = row;
                dragStartY = (int) mouseY;
                isDragging = false;
//#if MC >= 12101

//#endif
                return true;
            }
        }

        List<LoadedEntry> display = getDisplayEntries();
        int listBottom = LIST_TOP + visibleRows * ROW_HEIGHT;
        int scrollbarX = this.width - 6;
        int scrollbarWidth = 3;
        if (display.size() > visibleRows
                && mouseX >= scrollbarX
                && mouseX <= scrollbarX + scrollbarWidth
                && mouseY >= LIST_TOP
                && mouseY <= listBottom) {
            int trackHeight = listBottom - LIST_TOP;
            int maxScroll = Math.max(1, display.size() - visibleRows);
            scrollOffset =
                    Math.max(
                            0,
                            Math.min(
                                    maxScroll,
                                    (int) ((float) (mouseY - LIST_TOP) / trackHeight * maxScroll)));
            scrollbarDragging = true;
            initGui();
            return true;
        }
//#if MC >= 260102
//$$
//#endif
        return false;
    }

    @Override
//#if MC < 12110
    //$$ public boolean mouseDragged(
//#endif
//#if MC >= 12110 && MC < 260102
    public boolean mouseDragged(MouseButtonEvent click, double deltaX, double deltaY) {
        int mouseY = (int) click.y();
        int button = click.button();
//#elseif MC < 12101
            //$$ double mouseX, double mouseY, int mouseButton, double deltaX, double deltaY) {
        //$$ int button = mouseButton;
//#elseif MC >= 12101 && MC < 12110
            //$$ double mouseX, double mouseY, int button, double deltaX, double deltaY) {
//#else
    //$$ public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
        //$$ int mouseY = (int) event.y();
        //$$ int button = event.button();
//#endif

//#if MC < 260300
        if (scrollbarDragging && button == 0) {
//#else
        //$$ if (scrollbarDragging && button == 1) {
//#endif
            List<LoadedEntry> display = getDisplayEntries();
            int listBottom = LIST_TOP + visibleRows * ROW_HEIGHT;
            int trackHeight = listBottom - LIST_TOP;
            int maxScroll = Math.max(1, display.size() - visibleRows);
            scrollOffset =
                    Math.max(
                            0,
                            Math.min(
                                    maxScroll,
                                    (int) ((float) (mouseY - LIST_TOP) / trackHeight * maxScroll)));
            initGui();
            return true;
        }

//#if MC < 260300
        if (draggedIndex >= 0 && button == 0) {
//#else
        //$$ if (draggedIndex >= 0 && button == 1) {
//#endif
            List<LoadedEntry> display = getDisplayEntries();
//#if MC >= 12110
            int currentRow = getRowAtY(mouseY);
//#else
            //$$ int currentRow = getRowAtY((int) mouseY);
//#endif
            if (currentRow >= 0
                    && currentRow < display.size()
                    && currentRow != draggedIndex
                    && Math.abs(mouseY - dragStartY) > 5) {
                // 防止跨置顶边界拖拽：置顶项不能拖到非置顶项下方，反之亦然
                LoadedEntry dragged = display.get(draggedIndex);
                LoadedEntry target = display.get(currentRow);
                if (dragged.isProject != target.isProject) {
                    return true;
                }
                if (!dragged.isProject && dragged.pinned != target.pinned) {
                    return true;
                }
                isDragging = true;
                Collections.swap(
                        loadedEntries,
                        loadedEntries.indexOf(dragged),
                        loadedEntries.indexOf(target));
//#if MC >= 12101

//#endif
                draggedIndex = currentRow;
//#if MC >= 12110
                dragStartY = mouseY;
//#else
                //$$ dragStartY = (int) mouseY;
//#endif
                sortMode = SortMode.NONE;
                initGui();
            }
            return true;
        }
//#if MC >= 12110 && MC < 260102
        return super.mouseDragged(click, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent click) {
//#elseif MC < 12101
        //$$ return super.mouseDragged(mouseX, mouseY, mouseButton, deltaX, deltaY);
    //$$ }
//$$
    //$$ @Override
    //$$ public boolean mouseReleased(double mouseX, double mouseY, int mouseButton) {
//#elseif MC >= 12101 && MC < 12110
        //$$ return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    //$$ }
//$$
    //$$ @Override
    //$$ public boolean mouseReleased(double mouseX, double mouseY, int button) {
//#else
        //$$ return super.mouseDragged(event, deltaX, deltaY);
    //$$ }
//$$
    //$$ @Override
    //$$ public boolean mouseReleased(MouseButtonEvent event) {
//#endif
        if (scrollbarDragging) {
            scrollbarDragging = false;
            return true;
        }
        if (draggedIndex >= 0) {
//#if MC >= 12101

//#endif
            draggedIndex = -1;
            isDragging = false;
            return true;
        }
//#if MC >= 12110 && MC < 260102
        return super.mouseReleased(click);
//#elseif MC < 12101
        //$$ return super.mouseReleased(mouseX, mouseY, mouseButton);
//#elseif MC >= 12101 && MC < 12110
        //$$ return super.mouseReleased(mouseX, mouseY, button);
//#else
        //$$ return super.mouseReleased(event);
//#endif
    }

    /**
     * 添加条目（手动添加，fromLitematica = false）。
     */
    public static void addEntry(String name, Path filePath) {
        addEntry(name, filePath, false);
    }

    public static void addEntry(String name, Path filePath, boolean fromLitematica) {
        boolean exists =
                loadedEntries.stream()
                        .anyMatch(e -> e.filePath != null && e.filePath.equals(filePath));
        if (!exists) {
            loadedEntries.add(new LoadedEntry(name, filePath, fromLitematica));

            MaterialDataStore.savePersistence();
        }
    }

    private void syncFromLitematica() {

        if (!LitematicaBridge.isAvailable()) {
            LitematListMod.LOGGER.warn("[MaterialListScreen] Litematica 不可用，跳过同步");
            return;
        }

        List<LitematicaBridge.SchematicInfo> litematicaList =
                LitematicaBridge.getLoadedSchematics();

        Set<Path> loadedPaths = new HashSet<>();
        for (LitematicaBridge.SchematicInfo info : litematicaList) {
            if (info.filePath() != null) {
                loadedPaths.add(info.filePath());
                addEntry(info.name(), info.filePath(), true);
            }
        }

        loadedEntries.removeIf(
                entry ->
                        entry.fromLitematica()
                                && !loadedPaths.contains(entry.filePath())
                                && entry.projectId == null
                                && !entry.pinned);
        MaterialDataStore.savePersistence();
    }

    /** 当前是否按住 Shift 键（左右 Shift 任一） */
    private static boolean isShiftKeyDown() {
//#if MC >= 12110 && MC < 260200
        long window = Minecraft.getInstance().getWindow().handle();
//#elseif MC < 12110
        //$$ long window = Minecraft.getInstance().getWindow().getWindow();
//#elseif MC == 260200
        //$$ long window = GLFW.glfwGetCurrentContext();
//#endif
//#if MC < 260300
        return GLFW.glfwGetKey(window, GLFW.GLFW_KEY_LEFT_SHIFT) == GLFW.GLFW_PRESS
                || GLFW.glfwGetKey(window, GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
//#else
        //$$ return GuiBase.isShiftDown();
//#endif
    }

    /** 查找「在Syncmatica认领的材料」条目（不存在则返回 null） */
    private LoadedEntry findSyncmaticaEntry() {
        for (LoadedEntry e : loadedEntries) {
            if (SyncmaticaBridge.isSyncPath(e.filePath())) {
                return e;
            }
        }
        return null;
    }

    /**
     * shift+【从投影同步】：创建（或复用）「在Syncmatica认领的材料」条目并拉取最新认领数据。
     * 列表数据本身不持久化——每次打开该列表界面时都会重新向 Syncmatica 拉取。
     */
    private void syncFromSyncmatica() {

        LoadedEntry syncEntry = findSyncmaticaEntry();
        if (syncEntry == null) {
            syncEntry =
                    new LoadedEntry(
                            I18n.tr("litematlist.name.syncmatica_claimed"),
                            SyncmaticaBridge.SYNC_PATH,
                            false);
            loadedEntries.add(syncEntry);
        }
        int count = SyncmaticaBridge.loadClaimedMaterialEntries().size();
        MaterialDataStore.savePersistence();
        setError(I18n.tr("litematlist.msg.syncmatica_synced", count));
    }

    @Override
//#if MC >= 12001 && MC < 260102
    public void render(GuiGraphics drawContext, int mouseX, int mouseY, float partialTicks) {
//#elseif MC < 12001
    //$$ public void render(PoseStack matrices, int mouseX, int mouseY, float partialTicks) {
        //$$ this.renderBackground(matrices);
//$$
        //$$ drawListBackground(matrices);
        //$$ drawHeader(matrices, mouseX, mouseY);
        //$$ drawUploadedRedBackgrounds(matrices);
        //$$ super.render(matrices, mouseX, mouseY, partialTicks);
        //$$ drawListContent(matrices, mouseX, mouseY);
        //$$ drawHeaderText(matrices);
        //$$ drawSyncTooltip(matrices, mouseX, mouseY);
        //$$ drawImportBtnTooltip(matrices, mouseX, mouseY);
        //$$ drawAddBtnTooltip(matrices, mouseX, mouseY);
        //$$ drawPreviewTooltip(matrices, mouseX, mouseY);
        //$$ drawPreviewDisabledTooltip(matrices, mouseX, mouseY);
        //$$ drawPinTooltip(matrices, mouseX, mouseY);
//#endif
//#if MC >= 12101 && MC < 260102
        this.renderBackground(drawContext, mouseX, mouseY, partialTicks);
//#elseif MC == 12001
        //$$ this.renderBackground(drawContext);
//#endif
//#if MC >= 12001 && MC < 260102

        drawListBackground(drawContext);
        drawHeader(drawContext, mouseX, mouseY);
        drawUploadedRedBackgrounds(drawContext);
        super.render(drawContext, mouseX, mouseY, partialTicks);
        drawListContent(drawContext, mouseX, mouseY);
        drawHeaderText(drawContext);
        drawSyncTooltip(drawContext, mouseX, mouseY);
        drawImportBtnTooltip(drawContext, mouseX, mouseY);
        drawAddBtnTooltip(drawContext, mouseX, mouseY);
        drawPreviewTooltip(drawContext, mouseX, mouseY);
        drawPreviewDisabledTooltip(drawContext, mouseX, mouseY);
        drawPinTooltip(drawContext, mouseX, mouseY);
//#elseif MC >= 260102 && MC < 260400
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
//#elseif MC == 260400
        //$$ this.extractBackground(gfx);
//#endif
//#if MC >= 260102
//$$
        //$$ drawListBackground(ctx);
        //$$ drawHeader(ctx, mouseX, mouseY);
        //$$ drawUploadedRedBackgrounds(ctx);
//#endif
//#if MC >= 260102 && MC < 260400
        //$$ super.extractRenderState(gfx, mouseX, mouseY, partialTicks);
//#elseif MC == 260400
        //$$ super.extractRenderState(gfx);
//#endif
//#if MC >= 260102
        //$$ drawListContent(ctx, mouseX, mouseY);
        //$$ drawHeaderText(ctx);
        //$$ drawSyncTooltip(ctx, mouseX, mouseY);
        //$$ drawImportBtnTooltip(ctx, mouseX, mouseY);
        //$$ drawAddBtnTooltip(ctx, mouseX, mouseY);
        //$$ drawPreviewTooltip(ctx, mouseX, mouseY);
        //$$ drawPreviewDisabledTooltip(ctx, mouseX, mouseY);
        //$$ drawPinTooltip(ctx, mouseX, mouseY);
//#endif
    }

    private int getHeaderTextWidth() {
        String fullText =
                I18n.tr("litematlist.header.name")
                        + switch (sortMode) {
                            case NAME_ASC -> "  ▲";
                            case NAME_DESC -> "  ▼";
                            case NONE -> "  ⇅";
                        };
        return this.font.width(fullText);
    }

//#if MC >= 12001 && MC < 260102
    private void drawHeader(GuiGraphics drawContext, int mouseX, int mouseY) {
//#elseif MC < 12001
    //$$ private void drawHeader(PoseStack matrices, int mouseX, int mouseY) {
//#else
    //$$ private void drawHeader(GuiContext ctx, int mouseX, int mouseY) {
//#endif
        // 表头背景仅覆盖"名称"文字区域
        int headerRight = 34 + getHeaderTextWidth() + 10;
//#if MC >= 12001 && MC < 260102
        drawContext.fill(10, HEADER_TOP, headerRight, HEADER_TOP + HEADER_HEIGHT, 0x60000000);
//#elseif MC < 12001
        //$$ GuiComponent.fill(
                //$$ matrices, 10, HEADER_TOP, headerRight, HEADER_TOP + HEADER_HEIGHT, 0x60000000);
//#else
        //$$ ctx.fill(10, HEADER_TOP, headerRight, HEADER_TOP + HEADER_HEIGHT, 0x60000000);
//#endif

        boolean hovered =
                mouseY >= HEADER_TOP
                        && mouseY <= HEADER_TOP + HEADER_HEIGHT
                        && mouseX >= 10
                        && mouseX <= headerRight;
        if (hovered) {
//#if MC >= 12001 && MC < 260102
            drawContext.fill(10, HEADER_TOP, headerRight, HEADER_TOP + HEADER_HEIGHT, 0x30FFFFFF);
//#elseif MC < 12001
            //$$ GuiComponent.fill(
                    //$$ matrices, 10, HEADER_TOP, headerRight, HEADER_TOP + HEADER_HEIGHT, 0x30FFFFFF);
//#else
            //$$ ctx.fill(10, HEADER_TOP, headerRight, HEADER_TOP + HEADER_HEIGHT, 0x30FFFFFF);
//#endif
        }
        // 文字移到 drawHeaderText 中，在 render() 最顶层绘制
    }

//#if MC >= 12001 && MC < 260102
    private void drawHeaderText(GuiGraphics drawContext) {
//#elseif MC < 12001
    //$$ private void drawHeaderText(PoseStack matrices) {
//#else
    //$$ private void drawHeaderText(GuiContext ctx) {
//#endif
        String fullText =
                I18n.tr("litematlist.header.name")
                        + switch (sortMode) {
                            case NAME_ASC -> "  ▲";
                            case NAME_DESC -> "  ▼";
                            case NONE -> "  ⇅";
                        };
//#if MC >= 12001 && MC < 260102
        drawContext.drawString(this.font, fullText, 34, HEADER_TOP + 5, 0xFFFFFFFF);
    }

    private void drawListBackground(GuiGraphics drawContext) {
//#elseif MC < 12001
        //$$ this.font.drawShadow(matrices, fullText, 34, HEADER_TOP + 5, 0xFFFFFFFF);
    //$$ }
//$$
    //$$ private void drawListBackground(PoseStack matrices) {
//#else
        //$$ ctx.drawString(this.font, fullText, 34, HEADER_TOP + 5, 0xFFFFFFFF);
    //$$ }
//$$
    //$$ private void drawListBackground(GuiContext ctx) {
//#endif
        int visibleRows = this.getVisibleRows();
        int listBottom = LIST_TOP + visibleRows * ROW_HEIGHT;
//#if MC >= 12001 && MC < 260102
        drawContext.fill(8, LIST_TOP - 2, this.width - 8, listBottom + 2, 0x40000000);
//#elseif MC < 12001
        //$$ GuiComponent.fill(matrices, 8, LIST_TOP - 2, this.width - 8, listBottom + 2, 0x40000000);
//#else
        //$$ ctx.fill(8, LIST_TOP - 2, this.width - 8, listBottom + 2, 0x40000000);
//#endif

        List<LoadedEntry> display = getDisplayEntries();
        int maxIdx = Math.min(display.size(), scrollOffset + visibleRows);
        for (int i = scrollOffset; i < maxIdx; i++) {
            int rowY = LIST_TOP + (i - scrollOffset) * ROW_HEIGHT;
            LoadedEntry entry = (i < display.size()) ? display.get(i) : null;
            int color;
            if (i == draggedIndex && isDragging) {
                color = 0x60FFFF00;
            } else if (entry != null && isPcpUploaded(entry) && !entry.uploaded) {
                color = 0xFF1E3A8A; // 深蓝色背景（仅 PlayerControl++；同时上传时优先红色）
            } else {
                color = ((i - scrollOffset) % 2 == 0) ? 0x20FFFFFF : 0x10FFFFFF;
            }
//#if MC >= 12001 && MC < 260102
            drawContext.fill(10, rowY, this.width - 10, rowY + ROW_HEIGHT, color);
        }
    }

    private void drawListContent(GuiGraphics drawContext, int mouseX, int mouseY) {
//#elseif MC < 12001
            //$$ GuiComponent.fill(matrices, 10, rowY, this.width - 10, rowY + ROW_HEIGHT, color);
        //$$ }
    //$$ }
//$$
    //$$ private void drawListContent(PoseStack matrices, int mouseX, int mouseY) {
//#else
            //$$ ctx.fill(10, rowY, this.width - 10, rowY + ROW_HEIGHT, color);
        //$$ }
    //$$ }
//$$
    //$$ private void drawListContent(GuiContext ctx, int mouseX, int mouseY) {
//#endif
        // 右上角作者署名（留出边距，便于以后添加按钮）
        String watermark = "By Bilibili 命运天S";
        int watermarkW = this.font.width(watermark);
        int watermarkX = this.width - watermarkW - 28;
//#if MC >= 12001 && MC < 260102
        drawContext.drawString(this.font, watermark, watermarkX, 12, 0xFF55FFFF, false);
//#elseif MC < 12001
        //$$ this.font.draw(matrices, watermark, watermarkX, 12, 0xFF55FFFF);
//#else
        //$$ ctx.drawString(this.font, watermark, watermarkX, 12, 0xFF55FFFF);
//#endif

        if (mouseX >= watermarkX
                && mouseX <= watermarkX + watermarkW
                && mouseY >= 12
                && mouseY <= 22) {
//#if MC < 12001
            //$$ this.renderTooltip(
                    //$$ matrices,
//#endif
//#if MC >= 12108 && MC < 260102
            drawContext.setTooltipForNextFrame(
//#elseif MC == 11701
                    //$$ new TextComponent(I18n.tr("litematlist.tooltip.author_signature")),
//#elseif MC >= 12001 && MC < 12108
            //$$ drawContext.renderTooltip(
//#endif
//#if MC >= 12001 && MC < 260102
                    this.font,
//#endif
//#if MC >= 11904 && MC < 260102
                    Component.literal(I18n.tr("litematlist.tooltip.author_signature")),
//#endif
//#if MC < 260102
                    mouseX,
                    mouseY);
//#else
            //$$ drawTooltipBox(ctx, I18n.tr("litematlist.tooltip.author_signature"), mouseX, mouseY);
//#endif
        }
        List<LoadedEntry> displayForCount = getDisplayEntries();
        drawCenteredText(
//#if MC >= 12001 && MC < 260102
                drawContext,
//#elseif MC < 12001
                //$$ matrices,
//#else
                //$$ ctx,
//#endif
                I18n.tr("litematlist.info.total_lists", displayForCount.size()),
                this.width / 2,
                24,
                0xFFFFFFFF);

//#if MC >= 12101
        // 错误提示（红字，3秒后消失）
//#else
        //$$ // 错误提示（红字，2秒后消失）
//#endif
        if (errorMessage != null) {
            if (System.currentTimeMillis() - errorMessageTime > 2000) {
                errorMessage = null;
            } else {
//#if MC < 260102
                drawCenteredText(
//#endif
//#if MC >= 12001 && MC < 260102
                        drawContext, errorMessage, this.width / 2, this.height - 56, 0xFFFF5555);
//#elseif MC < 12001
                        //$$ matrices, errorMessage, this.width / 2, this.height - 56, 0xFFFF5555);
//#else
                //$$ drawCenteredText(ctx, errorMessage, this.width / 2, this.height - 56, 0xFFFF5555);
//#endif
            }
        }

        if (displayForCount.isEmpty()) {
            drawCenteredText(
//#if MC >= 12001 && MC < 260102
                    drawContext,
//#elseif MC < 12001
                    //$$ matrices,
//#else
                    //$$ ctx,
//#endif
                    I18n.tr("litematlist.info.no_lists"),
                    this.width / 2,
                    this.height / 2 - 10,
                    0xFFFFFFFF);
            return;
        }

        int visibleRows = this.getVisibleRows();
        List<LoadedEntry> display = getDisplayEntries();
        int maxIdx = Math.min(display.size(), scrollOffset + visibleRows);
//#if MC >= 12101 && MC < 260102

        int buttonAreaStart = this.width - 280;
//#endif
        for (int i = scrollOffset; i < maxIdx; i++) {
            if (i >= display.size()) break;
            LoadedEntry entry = display.get(i);
            int rowY = LIST_TOP + (i - scrollOffset) * ROW_HEIGHT;

            // 行悬停高亮（覆盖整行，在按钮下层）
            boolean rowHovered =
                    mouseX >= 10
                            && mouseX <= this.width - 10
                            && mouseY >= rowY
                            && mouseY < rowY + ROW_HEIGHT;
            if (rowHovered) {
//#if MC >= 12001 && MC < 260102
                drawContext.fill(10, rowY, this.width - 10, rowY + ROW_HEIGHT, 0x40FFFFFF);
//#elseif MC < 12001
                //$$ GuiComponent.fill(
                        //$$ matrices, 10, rowY, this.width - 10, rowY + ROW_HEIGHT, 0x40FFFFFF);
//#else
                //$$ ctx.fill(10, rowY, this.width - 10, rowY + ROW_HEIGHT, 0x40FFFFFF);
//#endif
            }

            if (entry.isProject) {

//#if MC >= 12001 && MC < 260102
                drawContext.blit(
//#elseif MC < 12001
                //$$ RenderSystem.setShaderTexture(0, FOLDER_ICON);
                //$$ GuiComponent.blit(
                        //$$ matrices,
//#endif
//#if MC >= 12108 && MC < 260102
                        RenderPipelines.GUI_TEXTURED,
//#elseif MC == 12104
                        //$$ RenderType::guiTextured,
//#elseif MC >= 260102
                //$$ drawTextureIcon(
                        //$$ ctx,
//#endif
//#if MC >= 12001
                        FOLDER_ICON,
//#endif
                        PIN_ICON_X,
                        rowY + PIN_ICON_Y_OFFSET,
//#if MC < 260102
                        0.0f,
                        0.0f,
                        PIN_ICON_SIZE,
                        PIN_ICON_SIZE,
//#endif
                        PIN_ICON_SIZE,
                        PIN_ICON_SIZE);

                // 文件夹名称：最多 30 个英文字符，超出折叠为 "..."，悬停显示完整名称
                String folderName = entry.name();
                if (folderName.length() > 30) {
                    folderName = folderName.substring(0, 30) + "...";
                }
//#if MC >= 12001 && MC < 260102
                drawContext.drawString(this.font, folderName, 34, rowY + 5, 0xFFFFFFFF, false);
//#elseif MC < 12001
                //$$ this.font.draw(matrices, folderName, 34, rowY + 5, 0xFFFFFFFF);
//#else
                //$$ ctx.drawString(this.font, folderName, 34, rowY + 5, 0xFFFFFFFF);
//#endif
                if (mouseX >= 34
                        && mouseX <= 34 + this.font.width(folderName)
                        && mouseY >= rowY
                        && mouseY < rowY + ROW_HEIGHT) {
//#if MC >= 12001 && MC < 260102
                    drawTooltipBox(drawContext, entry.name(), mouseX, mouseY);
//#elseif MC < 12001
                    //$$ drawTooltipBox(matrices, entry.name(), mouseX, mouseY);
//#else
                    //$$ drawTooltipBox(ctx, entry.name(), mouseX, mouseY);
//#endif
                }
                continue;
            }

//#if MC >= 12101
            // 置顶指示器（Syncmatica 认领材料条目显示专属 logo 图标，不参与置顶）
//#endif
            int pinX = PIN_ICON_X;
            int pinY = rowY + PIN_ICON_Y_OFFSET;
            boolean pinHovered =
                    mouseX >= pinX
                            && mouseX <= pinX + PIN_ICON_SIZE
                            && mouseY >= pinY
                            && mouseY <= pinY + PIN_ICON_SIZE;

            if (SyncmaticaBridge.isSyncPath(entry.filePath())) {
//#if MC >= 12001 && MC < 260102
                drawContext.blit(
//#elseif MC < 12001
                //$$ RenderSystem.setShaderTexture(0, SYNC_LOGO_TEXTURE);
                //$$ GuiComponent.blit(
                        //$$ matrices,
//#endif
//#if MC >= 12108 && MC < 260102
                        RenderPipelines.GUI_TEXTURED,
//#elseif MC == 12104
                        //$$ RenderType::guiTextured,
//#endif
//#if MC >= 12001 && MC < 260102
                        SYNC_LOGO_TEXTURE,
//#endif
//#if MC < 260102
                        pinX,
                        pinY,
                        0.0f,
                        0.0f,
                        PIN_ICON_SIZE,
                        PIN_ICON_SIZE,
                        PIN_ICON_SIZE,
                        PIN_ICON_SIZE);
            } else {
//#endif
//#if MC < 12111
                ResourceLocation pinTexture;
//#elseif MC == 260102
                //$$ drawTextureIcon(ctx, SYNC_LOGO_TEXTURE, pinX, pinY, PIN_ICON_SIZE, PIN_ICON_SIZE);
//#elseif MC >= 260200
                //$$ drawPinIcon(ctx, SYNC_LOGO_TEXTURE, pinX, pinY);
//#endif
//#if MC >= 260102
            //$$ } else {
//#endif
//#if MC >= 12111
                //$$ Identifier pinTexture;
//#endif
                if (entry.pinned) {
                    pinTexture = pinHovered ? PIN_HOVERED_FAVORITE : PIN_FAVORITE;
                } else {
                    pinTexture = pinHovered ? PIN_HOVERED_EMPTY : PIN_EMPTY;
                }
//#if MC >= 12001 && MC < 260102
                drawContext.blit(
//#elseif MC < 12001
                //$$ RenderSystem.setShaderTexture(0, pinTexture);
                //$$ GuiComponent.blit(
                        //$$ matrices,
//#endif
//#if MC >= 12108 && MC < 260102
                        RenderPipelines.GUI_TEXTURED,
//#elseif MC == 12104
                        //$$ RenderType::guiTextured,
//#endif
//#if MC >= 12001 && MC < 260102
                        pinTexture,
//#endif
//#if MC < 260102
                        pinX,
                        pinY,
                        0.0f,
                        0.0f,
                        PIN_ICON_SIZE,
                        PIN_ICON_SIZE,
                        PIN_ICON_SIZE,
                        PIN_ICON_SIZE);
//#else
                //$$ drawPinIcon(ctx, pinTexture, pinX, pinY);
//$$
                //$$ if (pinHovered) {
                    //$$ drawPinIcon(ctx, PIN_FOCUSED, pinX, pinY);
                //$$ }
//#endif
            }

            // 原理图名称：名称最多 30 个英文字符，超出折叠为 "..."，类型说明紧随其后
            String displayName = entry.name();
            String typeSuffix = "";
            if (isTxtEntry(entry)) {
                typeSuffix = "（txt）";
            } else if (isJsonEntry(entry)) {
                typeSuffix = "（JSON）";
            } else if (isCsvEntry(entry)) {
                typeSuffix = "（CSV）";
            }
            boolean truncated = false;
            if (displayName.length() > 30) {
                displayName = displayName.substring(0, 30) + "...";
                truncated = true;
            }
            displayName = displayName + typeSuffix;
//#if MC >= 12001 && MC < 260102
            drawContext.drawString(this.font, displayName, 34, rowY + 5, 0xFFFFFFFF, false);
//#elseif MC < 12001
            //$$ this.font.draw(matrices, displayName, 34, rowY + 5, 0xFFFFFFFF);
//#else
            //$$ ctx.drawString(this.font, displayName, 34, rowY + 5, 0xFFFFFFFF);
//#endif

            if (truncated
                    && mouseX >= 34
                    && mouseX <= 34 + this.font.width(displayName)
                    && mouseY >= rowY
                    && mouseY < rowY + ROW_HEIGHT) {
//#if MC >= 12001 && MC < 260102
                drawTooltipBox(drawContext, entry.name(), mouseX, mouseY);
//#elseif MC < 12001
                //$$ drawTooltipBox(matrices, entry.name(), mouseX, mouseY);
//#else
                //$$ drawTooltipBox(ctx, entry.name(), mouseX, mouseY);
//#endif
            }
        }

        if (display.size() > visibleRows) {
            int listBottom = LIST_TOP + visibleRows * ROW_HEIGHT;
            String scrollInfo =
                    (scrollOffset + 1)
                            + "-"
                            + Math.min(scrollOffset + visibleRows, display.size())
                            + " / "
                            + display.size();
//#if MC >= 12001 && MC < 260102
            drawCenteredText(drawContext, scrollInfo, this.width / 2, listBottom + 5, 0xFFFFFFFF);
//#elseif MC < 12001
            //$$ drawCenteredText(matrices, scrollInfo, this.width / 2, listBottom + 5, 0xFFFFFFFF);
//#else
            //$$ drawCenteredText(ctx, scrollInfo, this.width / 2, listBottom + 5, 0xFFFFFFFF);
//#endif

//#if MC >= 12101
            int scrollbarX = this.width - 6;
//#endif
            int scrollbarWidth = 3;
            int listHeight = listBottom - LIST_TOP;
//#if MC < 12101
            //$$ int scrollbarX = this.width - 6;
//$$
//#endif
//#if MC >= 12101 && MC < 260102

//#elseif MC < 12001
            //$$ GuiComponent.fill(
                    //$$ matrices,
                    //$$ scrollbarX,
                    //$$ LIST_TOP,
                    //$$ scrollbarX + scrollbarWidth,
                    //$$ listBottom,
                    //$$ 0x30FFFFFF);
//#endif
//#if MC >= 12001 && MC < 260102
            drawContext.fill(
                    scrollbarX, LIST_TOP, scrollbarX + scrollbarWidth, listBottom, 0x30FFFFFF);
//#elseif MC >= 260102
//$$
            //$$ ctx.fill(scrollbarX, LIST_TOP, scrollbarX + scrollbarWidth, listBottom, 0x30FFFFFF);
//#endif

            float ratio = (float) visibleRows / display.size();
            int thumbHeight = Math.max(6, (int) (listHeight * ratio));
            int maxScroll = Math.max(1, display.size() - visibleRows);
            int thumbY =
                    LIST_TOP
                            + (int) ((listHeight - thumbHeight) * (float) scrollOffset / maxScroll);
//#if MC >= 12001 && MC < 260102
            drawContext.fill(
//#elseif MC < 12001
            //$$ GuiComponent.fill(
                    //$$ matrices,
//#else
            //$$ ctx.fill(
//#endif
                    scrollbarX,
                    thumbY,
                    scrollbarX + scrollbarWidth,
                    thumbY + thumbHeight,
                    0x80FFFFFF);
        }
    }

//#if MC >= 12101
    /** 绘制"从投影同步"按钮的悬停提示（未安装 Syncmatica 时不显示第二行） */
//#elseif MC < 12001
    //$$ private void drawSyncTooltip(PoseStack matrices, int mouseX, int mouseY) {
//#endif
//#if MC >= 12001 && MC < 260102
    private void drawSyncTooltip(GuiGraphics drawContext, int mouseX, int mouseY) {
//#elseif MC >= 260102
    //$$ private void drawSyncTooltip(GuiContext ctx, int mouseX, int mouseY) {
//#endif
        if (mouseX >= syncBtnX
                && mouseX <= syncBtnX + syncBtnW
                && mouseY >= syncBtnY
                && mouseY <= syncBtnY + syncBtnH) {
            String tip = I18n.tr("litematlist.tooltip.sync_from_projection");
            if (SyncmaticaBridge.isModLoaded()) {
                tip = tip + "\n" + I18n.tr("litematlist.tooltip.sync_shift_syncmatica");
            }
            String[] lines = tip.split("\n");
//#if MC >= 12101 && MC < 260200
            List<Component> tooltipLines = new ArrayList<>();
//#elseif MC < 12101
            //$$ List<FormattedCharSequence> tooltipLines = new ArrayList<>();
//#else
            //$$ int tipW = 8;
//#endif
            for (String line : lines) {
//#if MC == 11701
                //$$ tooltipLines.add(new TextComponent(line).getVisualOrderText());
//#elseif MC >= 11904 && MC < 12101
                //$$ tooltipLines.add(Component.literal(line).getVisualOrderText());
//#endif
//#if MC < 12101
            //$$ }
//#endif
//#if MC >= 12101 && MC < 260200
                tooltipLines.add(Component.literal(line));
            }
//#elseif MC < 12001
            //$$ this.renderTooltip(matrices, tooltipLines, mouseX, mouseY);
        //$$ }
    //$$ }
//$$
    //$$ private void drawImportBtnTooltip(PoseStack matrices, int mouseX, int mouseY) {
//#elseif MC == 12001
            //$$ drawContext.renderTooltip(this.font, tooltipLines, mouseX, mouseY);
//#endif
//#if MC >= 12108 && MC < 260102
            drawContext.setComponentTooltipForNextFrame(this.font, tooltipLines, mouseX, mouseY);
//#elseif MC >= 12101 && MC < 12108
            //$$ drawContext.renderComponentTooltip(this.font, tooltipLines, mouseX, mouseY);
//#endif
//#if MC >= 12001 && MC < 260102
        }
    }

    private void drawImportBtnTooltip(GuiGraphics drawContext, int mouseX, int mouseY) {
//#elseif MC == 260102
            //$$ ctx.getGuiGraphics()
                    //$$ .setComponentTooltipForNextFrame(this.font, tooltipLines, mouseX, mouseY);
//#elseif MC >= 260200
                //$$ tipW = Math.max(tipW, this.font.width(line) + 8);
            //$$ }
            //$$ int tipH = lines.length * 12 + 4;
            //$$ int tipX = mouseX + 12;
            //$$ int tipY = mouseY - 20 - (lines.length - 1) * 12;
            //$$ if (tipX + tipW > this.width) tipX = this.width - tipW - 4;
            //$$ if (tipY < 4) tipY = mouseY + 16;
//$$
            //$$ ctx.fill(tipX, tipY, tipX + tipW, tipY + tipH, 0xCC000000);
            //$$ ctx.fill(tipX + 1, tipY + 1, tipX + tipW - 1, tipY + tipH - 1, 0xCC333333);
            //$$ int lineY = tipY + 4;
            //$$ for (String line : lines) {
                //$$ ctx.drawString(this.font, line, tipX + 4, lineY, 0xFFFFFFFF);
                //$$ lineY += 12;
            //$$ }
//#endif
//#if MC >= 260102
        //$$ }
    //$$ }
//$$
    //$$ private void drawImportBtnTooltip(GuiContext ctx, int mouseX, int mouseY) {
//#endif
        if (mouseX >= importBtnX
                && mouseX <= importBtnX + importBtnW
                && mouseY >= importBtnY
                && mouseY <= importBtnY + importBtnH) {
//#if MC < 260102
            drawTooltipBox(
//#endif
//#if MC >= 12001 && MC < 260102
                    drawContext, I18n.tr("litematlist.tooltip.import_list_file"), mouseX, mouseY);
        }
    }

    private void drawAddBtnTooltip(GuiGraphics drawContext, int mouseX, int mouseY) {
//#elseif MC < 12001
                    //$$ matrices, I18n.tr("litematlist.tooltip.import_list_file"), mouseX, mouseY);
        //$$ }
    //$$ }
//$$
    //$$ private void drawAddBtnTooltip(PoseStack matrices, int mouseX, int mouseY) {
//#else
            //$$ drawTooltipBox(ctx, I18n.tr("litematlist.tooltip.import_list_file"), mouseX, mouseY);
        //$$ }
    //$$ }
//$$
    //$$ private void drawAddBtnTooltip(GuiContext ctx, int mouseX, int mouseY) {
//#endif
        if (mouseX >= addBtnX
                && mouseX <= addBtnX + addBtnW
                && mouseY >= addBtnY
                && mouseY <= addBtnY + addBtnH) {
//#if MC < 260102
            drawTooltipBox(
//#endif
//#if MC >= 12001 && MC < 260102
                    drawContext, I18n.tr("litematlist.tooltip.add_material_list"), mouseX, mouseY);
        }
    }

    private void drawPreviewTooltip(GuiGraphics drawContext, int mouseX, int mouseY) {
//#elseif MC < 12001
                    //$$ matrices, I18n.tr("litematlist.tooltip.add_material_list"), mouseX, mouseY);
        //$$ }
    //$$ }
//$$
    //$$ private void drawPreviewTooltip(PoseStack matrices, int mouseX, int mouseY) {
//#else
            //$$ drawTooltipBox(ctx, I18n.tr("litematlist.tooltip.add_material_list"), mouseX, mouseY);
        //$$ }
    //$$ }
//$$
    //$$ private void drawPreviewTooltip(GuiContext ctx, int mouseX, int mouseY) {
//#endif
        for (PreviewBtnInfo info : previewBtnInfos) {
            if (mouseX >= info.x
                    && mouseX <= info.x + info.w
                    && mouseY >= info.y
                    && mouseY <= info.y + info.h) {
                drawTooltipBox(
//#if MC >= 12001 && MC < 260102
                        drawContext,
//#elseif MC < 12001
                        //$$ matrices,
//#else
                        //$$ ctx,
//#endif
                        I18n.tr("litematlist.tooltip.fullscreen_preview") + " (ESC)",
                        mouseX,
                        mouseY);
                return;
            }
        }
    }

    /** 绘制被禁用的「预览原理图」按钮的悬停提示（未安装 SchematicPreview 时） */
//#if MC >= 12001 && MC < 260102
    private void drawPreviewDisabledTooltip(GuiGraphics drawContext, int mouseX, int mouseY) {
//#elseif MC < 12001
    //$$ private void drawPreviewDisabledTooltip(PoseStack matrices, int mouseX, int mouseY) {
//#else
    //$$ private void drawPreviewDisabledTooltip(GuiContext ctx, int mouseX, int mouseY) {
//#endif
        for (PreviewBtnInfo info : previewBtnInfos) {
            if (info.disabled
                    && mouseX >= info.x
                    && mouseX <= info.x + info.w
                    && mouseY >= info.y
                    && mouseY <= info.y + info.h) {
                drawTooltipBox(
//#if MC >= 12001 && MC < 260102
                        drawContext,
//#elseif MC < 12001
                        //$$ matrices,
//#endif
//#if MC < 260102
                        I18n.tr("litematlist.tooltip.no_schematic_preview"),
                        mouseX,
                        mouseY);
                return;
            }
        }
    }

//#endif
//#if MC >= 12001 && MC < 260102
    private void drawPinTooltip(GuiGraphics drawContext, int mouseX, int mouseY) {
//#elseif MC < 12001
    //$$ private void drawPinTooltip(PoseStack matrices, int mouseX, int mouseY) {
//#else
                        //$$ ctx, I18n.tr("litematlist.tooltip.no_schematic_preview"), mouseX, mouseY);
                //$$ return;
            //$$ }
        //$$ }
    //$$ }
//$$
    //$$ private void drawPinTooltip(GuiContext ctx, int mouseX, int mouseY) {
//#endif
        List<LoadedEntry> display = getDisplayEntries();
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12110 || MC == 12111 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
        int row = getRowAtY(mouseY);
//#else
        //$$ int row = getRowAtY((int) mouseY);
//#endif
        if (row >= 0 && row < display.size() && isInPinArea(mouseX)) {
            LoadedEntry entry = display.get(row);
            if (entry.isProject) return;
            if (SyncmaticaBridge.isSyncPath(entry.filePath())) return;
            String tip =
                    entry.pinned
                            ? I18n.tr("litematlist.tooltip.unpin")
                            : I18n.tr("litematlist.tooltip.pin");
//#if MC >= 12001 && MC < 260102
            drawTooltipBox(drawContext, tip, mouseX, mouseY);
//#elseif MC < 12001
            //$$ drawTooltipBox(matrices, tip, mouseX, mouseY);
//#else
            //$$ drawTooltipBox(ctx, tip, mouseX, mouseY);
//#endif
        }
    }

    /** 绘制已上传条目的红色背景（整行，在按钮层下方） */
//#if MC >= 12001 && MC < 260102
    private void drawUploadedRedBackgrounds(GuiGraphics drawContext) {
//#elseif MC < 12001
    //$$ private void drawUploadedRedBackgrounds(PoseStack matrices) {
//#else
    //$$ private void drawUploadedRedBackgrounds(GuiContext ctx) {
//#endif
        int visibleRows = this.getVisibleRows();
        List<LoadedEntry> display = getDisplayEntries();
        int maxIdx = Math.min(display.size(), scrollOffset + visibleRows);
        for (int i = scrollOffset; i < maxIdx; i++) {
            if (i >= display.size()) break;
            LoadedEntry entry = display.get(i);
            int rowY = LIST_TOP + (i - scrollOffset) * ROW_HEIGHT;
            if (entry.uploaded) {
//#if MC < 12001
                //$$ GuiComponent.fill(
                        //$$ matrices, 10, rowY, this.width - 10, rowY + ROW_HEIGHT, 0xFFAB0508);
            //$$ }
        //$$ }
    //$$ }
//$$
    //$$ private void drawTooltipBox(PoseStack matrices, String tip, int mouseX, int mouseY) {
//#endif
//#if MC == 11701
        //$$ this.renderTooltip(matrices, new TextComponent(tip), mouseX, mouseY);
//#elseif MC == 11904
        //$$ this.renderTooltip(matrices, Component.literal(tip), mouseX, mouseY);
//#endif
//#if MC >= 12001 && MC < 260102
                drawContext.fill(10, rowY, this.width - 10, rowY + ROW_HEIGHT, 0xFFAB0508);
            }
        }
    }

    private void drawTooltipBox(GuiGraphics drawContext, String tip, int mouseX, int mouseY) {
//#elseif MC < 12001
    //$$ }
//$$
    //$$ private void drawCenteredText(PoseStack matrices, String text, int centerX, int y, int color) {
//#endif
//#if MC >= 12108 && MC < 260102
        drawContext.setTooltipForNextFrame(this.font, Component.literal(tip), mouseX, mouseY);
//#elseif MC >= 12001 && MC < 12108
        //$$ drawContext.renderTooltip(this.font, Component.literal(tip), mouseX, mouseY);
//#endif
//#if MC >= 12001 && MC < 260102
    }

    private void drawCenteredText(
            GuiGraphics drawContext, String text, int centerX, int y, int color) {
//#elseif MC >= 260102
                //$$ ctx.fill(10, rowY, this.width - 10, rowY + ROW_HEIGHT, 0xFFAB0508);
            //$$ }
        //$$ }
    //$$ }
//$$
    //$$ private void drawTooltipBox(GuiContext ctx, String tip, int mouseX, int mouseY) {
        //$$ int tipW = this.font.width(tip) + 8;
        //$$ int tipH = 16;
        //$$ int tipX = mouseX + 12;
        //$$ int tipY = mouseY - 20;
        //$$ if (tipX + tipW > this.width) tipX = this.width - tipW - 4;
        //$$ if (tipY < 4) tipY = mouseY + 16;
//$$
        //$$ ctx.fill(tipX, tipY, tipX + tipW, tipY + tipH, 0xCC000000);
        //$$ ctx.fill(tipX + 1, tipY + 1, tipX + tipW - 1, tipY + tipH - 1, 0xCC333333);
        //$$ ctx.drawString(this.font, tip, tipX + 4, tipY + 4, 0xFFFFFFFF);
    //$$ }
//$$
    //$$ private void drawCenteredText(GuiContext ctx, String text, int centerX, int y, int color) {
//#endif
        int width = this.font.width(text);
//#if MC >= 12001 && MC < 260102
        drawContext.drawString(this.font, text, centerX - width / 2, y, color, false);
//#elseif MC < 12001
        //$$ this.font.draw(matrices, text, centerX - width / 2, y, color);
//#endif
//#if MC < 260102
    }

    @Override
//#endif
//#if MC < 12101
    //$$ public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
//#elseif MC >= 260102
        //$$ ctx.drawString(this.font, text, centerX - width / 2, y, color);
    //$$ }
//$$
    //$$ private void drawPinIcon(GuiContext ctx, Identifier textureId, int x, int y) {
        //$$ Pair<GpuTextureView, GpuSampler> pair = ctx.bindTexture(textureId);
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
                        //$$ x + PIN_ICON_SIZE,
                        //$$ y + PIN_ICON_SIZE,
                        //$$ 0.0f,
                        //$$ 1.0f,
                        //$$ 0.0f,
                        //$$ 1.0f,
                        //$$ 0xFFFFFFFF,
                        //$$ null);
        //$$ ctx.addSimpleElementToCurrentLayer(blit);
    //$$ }
//$$
    //$$ private void drawTextureIcon(GuiContext ctx, Identifier textureId, int x, int y, int w, int h) {
        //$$ Pair<GpuTextureView, GpuSampler> pair = ctx.bindTexture(textureId);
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
                        //$$ x + w,
                        //$$ y + h,
                        //$$ 0.0f,
                        //$$ 1.0f,
                        //$$ 0.0f,
                        //$$ 1.0f,
                        //$$ 0xFFFFFFFF,
                        //$$ null);
        //$$ ctx.addSimpleElementToCurrentLayer(blit);
    //$$ }
//$$
    //$$ @Override
//#endif
//#if MC >= 12101
    public boolean mouseScrolled(
            double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
//#endif
        int visibleRows = this.getVisibleRows();
        List<LoadedEntry> display = getDisplayEntries();
        if (mouseY >= LIST_TOP && mouseY <= LIST_TOP + visibleRows * ROW_HEIGHT) {
//#if MC >= 12101
            scrollOffset = Math.max(0, scrollOffset - (int) verticalAmount);
//#else
            //$$ scrollOffset = Math.max(0, scrollOffset - (int) amount);
//#endif
            int maxOffset = Math.max(0, display.size() - visibleRows);
            scrollOffset = Math.min(scrollOffset, maxOffset);
            initGui();
            return true;
        }
//#if MC >= 12101
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
//#else
        //$$ return super.mouseScrolled(mouseX, mouseY, amount);
//#endif
    }

    public static class LoadedEntry implements UploadSelection.Source {
        private final String name;
        private final Path filePath;
        private final boolean fromLitematica;
        boolean pinned;
//#if MC < 260102
        String projectId; // 所属项目ID（null=根列表）
        boolean isProject;
        boolean manualList; // 是否为玩家手动创建的空材料列表（无对应文件）
//#else
        //$$ public String projectId; // 所属项目ID（null=根列表）
        //$$ public boolean isProject;
        //$$ public boolean manualList;
//#endif
//#if MC < 260300
        String hotkey; // 快捷打开此材料列表的快捷键（存储 GLFW 键码字符串，""=未设置）
//#else
        //$$ String hotkey; // 快捷打开此材料列表的快捷键（存储按键码字符串，26.3 起为 SDL scancode，""=未设置）
//#endif
        boolean uploaded; // TweakerMore 上传区，按世界持久化

        public LoadedEntry(String name, Path filePath, boolean fromLitematica) {
            this.name = name;
            this.filePath = filePath;
            this.fromLitematica = fromLitematica;
            this.pinned = false;
            this.projectId = null;
            this.isProject = false;
            this.manualList = false;
            this.hotkey = "";
            this.uploaded = false;
        }

        public String name() {
            return name;
        }

        public Path filePath() {
            return filePath;
        }

        public boolean fromLitematica() {
            return fromLitematica;
        }

        public String hotkey() {
            return hotkey;
        }

        public boolean uploaded() {
            return uploaded;
        }

        public boolean isProject() {
            return isProject;
        }

        public boolean isInProject() {
            return projectId != null;
        }

        public boolean isManualList() {
            return manualList;
        }
    }

    public static boolean isTxtEntry(LoadedEntry entry) {
        return entry.filePath != null
                && entry.filePath.getFileName().toString().toLowerCase().endsWith(".txt");
    }

    public static boolean isJsonEntry(LoadedEntry entry) {
        return entry.filePath != null
                && entry.filePath.getFileName().toString().toLowerCase().endsWith(".json");
    }

    public static boolean isCsvEntry(LoadedEntry entry) {
        return entry.filePath != null
                && entry.filePath.getFileName().toString().toLowerCase().endsWith(".csv");
    }

    /** 检查条目是否已上传至 PlayerControl++ */
    private static boolean isPcpUploaded(LoadedEntry entry) {
        String selected = MaterialDataStore.playerControlPlusUploaded;
        return selected != null
                && (selected.equals(UploadSelection.key(entry))
                        || entry.filePath() == null && entry.name().equals(selected));
    }

    /** 不要求先打开上传界面，也不借用 TweakerMore 的上传状态。 */
    public static LoadedEntry getPlayerControlEntry() {
        if (MaterialDataStore.getWorldId() == null) return null;
        MaterialDataStore.ensurePersistenceLoaded();
        return UploadSelection.find(MaterialDataStore.playerControlPlusUploaded, loadedEntries);
    }

    public static List<LoadedEntry> getLoadedEntries() {
        return new ArrayList<>(loadedEntries);
    }

    public static void clearLoadedEntries() {
        loadedEntries.clear();
    }

    /** 内部添加条目（供持久化加载使用），返回创建的条目或已存在的条目 */
    public static LoadedEntry addEntryInternal(
            String name, Path filePath, boolean fromLitematica, boolean pinned) {
        return addEntryInternal(name, filePath, fromLitematica, pinned, false, false);
    }

//#if MC < 260102
    /** 内部添加条目（区分项目文件夹/手动材料列表），返回创建的条目或已存在的条目 */
//#endif
    public static LoadedEntry addEntryInternal(
            String name,
            Path filePath,
            boolean fromLitematica,
            boolean pinned,
            boolean isProject,
            boolean manualList) {
        for (LoadedEntry e : loadedEntries) {
            if (filePath == null) {
//#if MC < 260102
                // 项目文件夹与手动材料列表都没有文件路径，按「类型 + 名称」去重
//#endif
                if (e.filePath == null
                        && e.name().equals(name)
                        && e.isProject == isProject
                        && e.manualList == manualList) return e;
//#if MC < 260102
            } else if (filePath.equals(e.filePath)) {
//#else
            //$$ } else if (e.filePath != null && e.filePath.equals(filePath)) {
//#endif
                return e;
            }
        }
        LoadedEntry entry = new LoadedEntry(name, filePath, fromLitematica);
        entry.pinned = pinned;
        entry.isProject = isProject;
        entry.manualList = manualList;
        loadedEntries.add(entry);
        return entry;
    }

    /** 移除条目并清理其持久化数据（替换、忽略） */
    private void removeEntry(int index) {
        if (index < 0 || index >= loadedEntries.size()) return;
        LoadedEntry entry = loadedEntries.remove(index);
        if (entry.filePath() != null) {
            MaterialDataStore.cleanupPathData(entry.filePath());
            StockingManager.onListRemoved(entry.filePath());
        } else if (entry.manualList) {
            MaterialDataStore.removeManualMaterials("manual:" + entry.name());
        }
        MaterialDataStore.savePersistence();
    }

    public static void renameEntry(int index, String newName) {
        if (index < 0 || index >= loadedEntries.size()) return;
        LoadedEntry old = loadedEntries.get(index);
        String oldName = old.name();
        LoadedEntry renamed = new LoadedEntry(newName, old.filePath(), old.fromLitematica());
        renamed.pinned = old.pinned;
        renamed.projectId = old.projectId;
        renamed.isProject = old.isProject;
        renamed.manualList = old.manualList;
        renamed.hotkey = old.hotkey;
        renamed.uploaded = old.uploaded;
        loadedEntries.set(index, renamed);
        if (isPcpUploaded(old))
            MaterialDataStore.playerControlPlusUploaded = UploadSelection.key(renamed);
//#if MC < 260102
        // 如果是项目文件夹/手动材料列表，迁移手动添加材料与数量修改数据
//#endif
        if (old.isProject) {
            MaterialDataStore.renameListData("project:" + oldName, "project:" + newName);
        }
        if (old.manualList) {
            MaterialDataStore.renameListData("manual:" + oldName, "manual:" + newName);
        }
        // 如果是项目文件夹，同步更新所有子条目的 projectId
        if (old.isProject) {
            for (LoadedEntry e : loadedEntries) {
                if (oldName.equals(e.projectId)) {
                    e.projectId = newName;
                }
            }
            StockingManager.onProjectRenamed(oldName, newName);
        }
        MaterialDataStore.savePersistence();
    }

    /** 本地文件在浏览器中被重命名后，同步主界面条目的显示名与路径 */
    public static void onLocalFileRenamed(Path oldPath, Path newPath) {
        String newName = PathStorage.baseName(newPath.getFileName().toString());
        for (int i = 0; i < loadedEntries.size(); i++) {
            LoadedEntry old = loadedEntries.get(i);
            if (old.filePath() != null && old.filePath().equals(oldPath)) {
                LoadedEntry renamed = new LoadedEntry(newName, newPath, old.fromLitematica());
                renamed.pinned = old.pinned;
                renamed.projectId = old.projectId;
                renamed.isProject = old.isProject;
                renamed.hotkey = old.hotkey;
                renamed.uploaded = old.uploaded;
                loadedEntries.set(i, renamed);
            }
        }
        MaterialDataStore.onPathRenamed(oldPath, newPath);
    }

    /** 修改指定条目的文件路径（填充后另存时使用） */
    public static void updateEntryPath(Path oldPath, Path newPath) {
        for (int i = 0; i < loadedEntries.size(); i++) {
            LoadedEntry old = loadedEntries.get(i);
            if (old.filePath() != null && old.filePath().equals(oldPath)) {
                LoadedEntry moved = new LoadedEntry(old.name(), newPath, old.fromLitematica());
                moved.pinned = old.pinned;
                moved.projectId = old.projectId;
                moved.isProject = old.isProject;
                moved.hotkey = old.hotkey;
                moved.uploaded = old.uploaded;
                loadedEntries.set(i, moved);
            }
        }
        MaterialDataStore.onPathRenamed(oldPath, newPath);
    }

    public static void createProject(String name) {
        LoadedEntry project = new LoadedEntry(name, null, false);
        project.isProject = true;
        project.pinned = true;
        project.projectId = null;
        loadedEntries.add(project);
        MaterialDataStore.savePersistence();
    }

//#if MC < 260102
    /** 创建空的普通材料列表（无对应文件，物品全部由玩家手动添加） */
//#endif
    public static void createManualList(String name) {
        LoadedEntry entry = new LoadedEntry(name, null, false);
        entry.manualList = true;
        entry.projectId = null;
        loadedEntries.add(entry);
        MaterialDataStore.savePersistence();
    }

//#if MC < 260102
    /** 是否已存在同名的项目文件夹或材料列表（用于新建时重名检查） */
//#endif
    public static boolean hasEntryName(String name) {
        for (LoadedEntry e : loadedEntries) {
            if (e.name().equals(name)) return true;
        }
        return false;
    }

    public static List<LoadedEntry> getProjectList() {
        List<LoadedEntry> projects = new ArrayList<>();
        for (LoadedEntry e : loadedEntries) {
            if (e.isProject && e.projectId == null) projects.add(e);
        }
        return projects;
    }

    public static List<LoadedEntry> getProjectEntries(String projectId) {
        List<LoadedEntry> entries = new ArrayList<>();
        for (LoadedEntry e : loadedEntries) {
            if (projectId.equals(e.projectId) && !e.isProject) entries.add(e);
        }
        return entries;
    }

    /** 获取当前已上传到「上传区域」的条目（无则返回 null） */
    public static LoadedEntry getUploadedEntry() {
        for (LoadedEntry e : loadedEntries) {
            if (e.uploaded) return e;
        }
        return null;
    }

    /** 将条目上传到「上传区域」（同时只能有一个），并注入到 Litematica DataManager */
    public static void uploadEntry(LoadedEntry entry) {
        for (LoadedEntry e : loadedEntries) {
            e.uploaded = (e == entry);
        }
        // 立即注入材料列表到 Litematica 的 DataManager
        if (entry.isProject) {
            MaterialListInjector.injectFromProject(entry);
        } else {
            MaterialListInjector.injectFromEntry(entry);
        }
        // 同步注入状态，防止 injectIfNeeded 立即重复注入
        MaterialListInjector.markInjected(entry);

        MaterialListHudRenderer.refreshHud();
    }

    public static void clearUploadedEntry() {
        for (LoadedEntry e : loadedEntries) {
            e.uploaded = false;
        }
        MaterialListInjector.clearInjection();
        // 立刻通知 HUD：撤出后 HUD 同步为空表。
        // 必须用 forceRefreshHud（先清零 lastRefreshTime 再刷新），否则会被普通刷新的 200ms 冷却吞掉；
        // 主循环只在 hudItems 为空时才自动重建，若不在此处主动刷新，已撤出的旧材料会一直留在 HUD 上。
        MaterialListHudRenderer.forceRefreshHud();
    }

    public static void moveToProject(int index, String projectId) {
        if (index < 0 || index >= loadedEntries.size()) return;
        LoadedEntry entry = loadedEntries.get(index);
        entry.projectId = projectId;
        MaterialDataStore.savePersistence();
    }

    public static void moveOutOfProject(int index) {
        if (index < 0 || index >= loadedEntries.size()) return;
        LoadedEntry entry = loadedEntries.get(index);
        entry.projectId = null;
        MaterialDataStore.savePersistence();
    }

    private void deleteProject(int index) {
        if (index < 0 || index >= loadedEntries.size()) return;
        LoadedEntry project = loadedEntries.get(index);
        if (!project.isProject) return;

        StockingManager.onProjectRemoved(project.name(), getProjectEntries(project.name()));
//#if MC < 260102
        // 清理项目级与项目内手动材料列表的持久化数据
//#endif
        MaterialDataStore.removeManualMaterials("project:" + project.name());
        for (LoadedEntry child : getProjectEntries(project.name())) {
            if (child.manualList) {
                MaterialDataStore.removeManualMaterials("manual:" + child.name());
            }
        }

        loadedEntries.removeIf(e -> project.name().equals(e.projectId));
        // 删除项目本身（重新查找位置，因为子条目移除后索引可能已变化）
        for (int i = 0; i < loadedEntries.size(); i++) {
            if (loadedEntries.get(i).isProject
                    && loadedEntries.get(i).name().equals(project.name())) {
                loadedEntries.remove(i);
                break;
            }
        }
        MaterialDataStore.savePersistence();
    }
}
