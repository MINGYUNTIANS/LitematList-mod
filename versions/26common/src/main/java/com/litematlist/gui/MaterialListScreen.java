//#if MC == 260102
package com.litematlist.gui;

import com.litematlist.LitematicaBridge;
import com.litematlist.LitematListMod;
import com.litematlist.I18n;
import com.litematlist.SchematicPreviewHelper;
import com.litematlist.MaterialListImporter;
import com.litematlist.SyncmaticaBridge;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import fi.dy.masa.malilib.render.GuiContext;
import org.apache.commons.lang3.tuple.Pair;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.GpuSampler;
import org.joml.Matrix3x2f;

import java.nio.file.Path;
import java.util.*;

public class MaterialListScreen extends GuiBase {

    private static final List<LoadedEntry> loadedEntries = new ArrayList<>();
    private static String lastKnownWorldId = null;  // 防御性检测：跨存档时自动清理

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

    // ---- 错误提示 ----
    private static String errorMessage = null;
    private static long errorMessageTime = 0;

    /** 设置错误提示，2 秒后自动消失 */
    public static void setError(String msg) {
        errorMessage = msg;
        errorMessageTime = System.currentTimeMillis();
    }

    // ---- 置顶图标纹理 ----
    private static final Identifier PIN_EMPTY = Identifier.fromNamespaceAndPath("litematlist", "textures/gui/pin/empty.png");
    private static final Identifier PIN_FAVORITE = Identifier.fromNamespaceAndPath("litematlist", "textures/gui/pin/favorite.png");
    private static final Identifier PIN_HOVERED_EMPTY = Identifier.fromNamespaceAndPath("litematlist", "textures/gui/pin/hovered_empty.png");
    private static final Identifier PIN_HOVERED_FAVORITE = Identifier.fromNamespaceAndPath("litematlist", "textures/gui/pin/hovered_favorite.png");
    private static final Identifier PIN_FOCUSED = Identifier.fromNamespaceAndPath("litematlist", "textures/gui/pin/focused_outline.png");
    private static final Identifier FOLDER_ICON = Identifier.fromNamespaceAndPath("litematlist", "textures/gui/folder.png");
    private static final Identifier SYNC_LOGO_TEXTURE = Identifier.fromNamespaceAndPath("litematlist", "textures/gui/syncmatica_logo.png");

    // ---- 排序 ----
    private enum SortMode { NONE, NAME_ASC, NAME_DESC }
    private SortMode sortMode = SortMode.NONE;

    // ---- 拖拽 ----
    private int draggedIndex = -1;
    private int dragStartY = 0;
    private boolean isDragging = false;

    // ---- "从投影同步"按钮位置（用于 tooltip） ----
    private int syncBtnX, syncBtnY, syncBtnW, syncBtnH;

    // ---- "导入列表文件"和"添加材料列表"按钮位置（用于 tooltip） ----
    private int importBtnX, importBtnY, importBtnW, importBtnH;
    private int addBtnX, addBtnY, addBtnW, addBtnH;

    // ---- 预览按钮位置列表（用于 tooltip） ----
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

        // "新建项目材料列表[+]" 按钮 —— 放在表头右侧
        String newProjLabel = I18n.tr("litematlist.button.new_project");
        int newProjW = this.font.width(newProjLabel) + 16;
        ButtonGeneric newProjBtn = new ButtonGeneric(34 + getHeaderTextWidth() + 16, HEADER_TOP, newProjW, HEADER_HEIGHT, newProjLabel);
        newProjBtn.setRenderDefaultBackground(true);
        this.addButton(newProjBtn, (IButtonActionListener) (b, mb) ->
                Minecraft.getInstance().setScreenAndShow(new NewEntryScreen(this)));

        int buttonY = this.height - 38;
        int btnW = 80;
        int gap = 5;
        int totalBtnW = 5 * btnW + 4 * gap; // 5 个按钮 + 4 个间隔
        int startX = (this.width - totalBtnW) / 2;

        // 导入列表文件
        importBtnX = startX;
        importBtnY = buttonY;
        importBtnW = btnW;
        importBtnH = 20;
        ButtonGeneric importBtn = new ButtonGeneric(importBtnX, importBtnY, importBtnW, importBtnH, I18n.tr("litematlist.button.import_list_file"));
        importBtn.setRenderDefaultBackground(true);
        this.addButton(importBtn, (IButtonActionListener) (b, mb) -> {
            LitematListMod.LOGGER.info("[MaterialListScreen] 点击「导入列表文件」");
            Minecraft.getInstance().setScreenAndShow(new TxtBrowserScreen(this));
        });

        // 添加材料列表
        addBtnX = startX + btnW + gap;
        addBtnY = buttonY;
        addBtnW = btnW;
        addBtnH = 20;
        ButtonGeneric addBtn = new ButtonGeneric(addBtnX, addBtnY, addBtnW, addBtnH, I18n.tr("litematlist.button.add_material_list"));
        addBtn.setRenderDefaultBackground(true);
        this.addButton(addBtn, (IButtonActionListener) (b, mb) -> {
            LitematListMod.LOGGER.info("[MaterialListScreen] 点击「添加材料列表」");
            Minecraft.getInstance().setScreenAndShow(new SchematicBrowserScreen(this));
        });

        // 从投影同步（记录按钮位置用于 tooltip 渲染）
        syncBtnX = startX + 2 * (btnW + gap);
        syncBtnY = buttonY;
        syncBtnW = btnW;
        syncBtnH = 20;
        ButtonGeneric syncBtn = new ButtonGeneric(syncBtnX, syncBtnY, syncBtnW, syncBtnH, I18n.tr("litematlist.button.sync_from_projection"));
        syncBtn.setRenderDefaultBackground(true);
        this.addButton(syncBtn, (IButtonActionListener) (b, mb) -> {
            LitematListMod.LOGGER.info("[MaterialListScreen] 点击「从投影同步」");
            if (SyncmaticaBridge.isModLoaded() && isShiftKeyDown()) {
                // shift+点击：从 Syncmatica 同步已认领的材料
                syncFromSyncmatica();
            } else {
                syncFromLitematica();
            }
            this.scrollOffset = 0;
            initGui();
        });

        // 关闭
        ButtonGeneric closeBtn = new ButtonGeneric(startX + 3 * (btnW + gap), buttonY, btnW, 20, I18n.tr("litematlist.button.close"));
        closeBtn.setRenderDefaultBackground(true);
        this.addButton(closeBtn, (IButtonActionListener) (b, mb) -> {
            LitematListMod.LOGGER.info("[MaterialListScreen] 点击「关闭」");
            closeGui(true);
        });

        // 配置
        ButtonGeneric configBtn = new ButtonGeneric(startX + 4 * (btnW + gap), buttonY, btnW, 20, I18n.tr("litematlist.button.config"));
        configBtn.setRenderDefaultBackground(true);
        this.addButton(configBtn, (IButtonActionListener) (b, mb) -> {
            LitematListMod.LOGGER.info("[MaterialListScreen] 点击「配置」");
            Minecraft.getInstance().setScreenAndShow(new GuiConfigs());
        });

        // 「上传区域」按钮（主页面右上角，作者署名下方；在右侧）
        {
            String uploadLabel = I18n.tr("litematlist.button.upload_area");
            int uploadW = this.font.width(uploadLabel) + 16;
            int uploadAreaBtnX = this.width - uploadW - 10;
            int uploadAreaBtnY = 26;
            ButtonGeneric uploadAreaBtn = new ButtonGeneric(uploadAreaBtnX, uploadAreaBtnY, uploadW, 20, uploadLabel);
            uploadAreaBtn.setRenderDefaultBackground(true);
            this.addButton(uploadAreaBtn, (IButtonActionListener) (b, mb) -> {
                LitematListMod.LOGGER.info("[MaterialListScreen] 点击「上传区域」");
                Minecraft.getInstance().setScreenAndShow(new UploadAreaScreen(MaterialListScreen.this));
            });

            // HUD界面设置按钮（上传区域左侧）
            String hudConfigLabel = I18n.tr("litematlist.button.hud_config");
            int hudConfigW = this.font.width(hudConfigLabel) + 16;
            // 备货区域按钮：位于「HUD界面设置」与「上传区域」之间
            String stockingLabel = I18n.tr("litematlist.button.stocking_area");
            int stockingW = this.font.width(stockingLabel) + 16;
            int stockingX = this.width - uploadW - 10 - 8 - stockingW;
            ButtonGeneric stockingBtn = new ButtonGeneric(stockingX, 26, stockingW, 20, stockingLabel);
            stockingBtn.setRenderDefaultBackground(true);
            this.addButton(stockingBtn, (IButtonActionListener) (b, mb) -> {
                LitematListMod.LOGGER.info("[MaterialListScreen] 点击「备货区域」");
                Minecraft.getInstance().setScreenAndShow(new StockingAreaScreen(MaterialListScreen.this));
            });
            ButtonGeneric hudConfigBtn = new ButtonGeneric(stockingX - hudConfigW - 8, 26, hudConfigW, 20, hudConfigLabel);
            hudConfigBtn.setRenderDefaultBackground(true);
            this.addButton(hudConfigBtn, (IButtonActionListener) (b, mb) -> {
                LitematListMod.LOGGER.info("[MaterialListScreen] 点击「HUD界面设置」");
                Minecraft.getInstance().setScreenAndShow(new HudConfigScreen(this));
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
        LitematListMod.LOGGER.info("[MaterialListScreen] createRowButtons: previewAvailable={}, entries={}, scrollOffset={}, visibleRows={}",
                previewAvailable, loadedEntries.size(), scrollOffset, visibleRows);

        previewBtnInfos.clear();

        for (int i = scrollOffset; i < maxIdx; i++) {
            LoadedEntry entry = display.get(i);
            int rowY = LIST_TOP + (i - scrollOffset) * ROW_HEIGHT;
            final int rowIdx = loadedEntries.indexOf(entry);

            if (entry.isProject) {
                // 项目文件夹：6个按钮 [打开] [重命名] [原材料] [查看总材料列表] [设置] [删除]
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

                ButtonGeneric openBtn = new ButtonGeneric(openX, rowY + 1, openBtnW, 20, I18n.tr("litematlist.button.open"));
                openBtn.setRenderDefaultBackground(true);
                final String projectId = entry.name();
                this.addButton(openBtn, (IButtonActionListener) (b, mb) -> {
                    List<LoadedEntry> children = getProjectEntries(projectId);
                    Minecraft.getInstance().setScreenAndShow(new ProjectScreen(this, projectId, children));
                });

                ButtonGeneric renameBtn = new ButtonGeneric(renameX, rowY + 1, btnW, 20, I18n.tr("litematlist.button.rename"));
                renameBtn.setRenderDefaultBackground(true);
                if (locked) renameBtn.setEnabled(false);
                final int idx = rowIdx;
                this.addButton(renameBtn, (IButtonActionListener) (b, mb) ->
                        Minecraft.getInstance().setScreenAndShow(new RenameScreen(this, idx, entry.name())));

                ButtonGeneric rawMaterialsBtn = new ButtonGeneric(rawMaterialsX, rowY + 1, rawMaterialsW, 20, I18n.tr("litematlist.button.raw_materials"));
                rawMaterialsBtn.setRenderDefaultBackground(true);
                this.addButton(rawMaterialsBtn, (IButtonActionListener) (b, mb) -> {
                    List<LoadedEntry> children = getProjectEntries(projectId);
                    Minecraft.getInstance().setScreenAndShow(new RawMaterialScreen(this, projectId, null));
                });

                ButtonGeneric viewTotalBtn = new ButtonGeneric(viewTotalX, rowY + 1, viewTotalW, 20, I18n.tr("litematlist.button.view_total_material"));
                viewTotalBtn.setRenderDefaultBackground(true);
                this.addButton(viewTotalBtn, (IButtonActionListener) (b, mb) -> {
                    List<LoadedEntry> children = getProjectEntries(projectId);
                    Minecraft.getInstance().setScreenAndShow(new ProjectSummaryScreen(this, projectId, children));
                });

                ButtonGeneric settingsBtn = new ButtonGeneric(settingsX, rowY + 1, settingsBtnW, 20, I18n.tr("litematlist.button.settings"));
                settingsBtn.setRenderDefaultBackground(true);
                this.addButton(settingsBtn, (IButtonActionListener) (b, mb) ->
                        Minecraft.getInstance().setScreenAndShow(new MaterialConfigScreen(this, entry)));

                ButtonGeneric deleteBtn = new ButtonGeneric(deleteX, rowY + 1, deleteBtnW, 20, I18n.tr("litematlist.button.delete"));
                deleteBtn.setRenderDefaultBackground(true);
                if (locked) deleteBtn.setEnabled(false);
                final int idx2 = rowIdx;
                final String projName = entry.name();
                this.addButton(deleteBtn, (IButtonActionListener) (b, mb) -> {
                    Minecraft.getInstance().setScreenAndShow(new ConfirmScreen(
                            MaterialListScreen.this,
                            I18n.tr("litematlist.warn.delete_project_title"),
                            I18n.tr("litematlist.warn.delete_project", projName),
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
                int viewX = removeX - viewBtnW - gap;
                int renameX = viewX - renameW - gap;
                int addToProjX = renameX - addToProjW - gap;

                ButtonGeneric addToProjBtn = new ButtonGeneric(addToProjX, rowY + 1, addToProjW, 20, I18n.tr("litematlist.button.add_to_project"));
                addToProjBtn.setRenderDefaultBackground(true);
                if (locked) addToProjBtn.setEnabled(false);
                final int moveIdx = rowIdx;
                this.addButton(addToProjBtn, (IButtonActionListener) (b, mb) -> {
                    List<LoadedEntry> projects = getProjectList();
                    if (projects.isEmpty()) return;
                    Minecraft.getInstance().setScreenAndShow(new ProjectSelectScreen(this, moveIdx, projects));
                });

                ButtonGeneric renameBtn = new ButtonGeneric(renameX, rowY + 1, renameW, 20, I18n.tr("litematlist.button.rename"));
                renameBtn.setRenderDefaultBackground(true);
                if (locked) renameBtn.setEnabled(false);
                final int renameIdx = rowIdx;
                this.addButton(renameBtn, (IButtonActionListener) (b, mb) ->
                        Minecraft.getInstance().setScreenAndShow(new RenameScreen(this, renameIdx, entry.name())));

                ButtonGeneric viewBtn = new ButtonGeneric(viewX, rowY + 1, viewBtnW, 20, I18n.tr("litematlist.button.view_material_list"));
                viewBtn.setRenderDefaultBackground(true);
                this.addButton(viewBtn, (IButtonActionListener) (b, mb) ->
                        Minecraft.getInstance().setScreenAndShow(new MaterialDetailScreen(this, entry.name(), entry.filePath())));

                ButtonGeneric removeBtn = new ButtonGeneric(removeX, rowY + 1, removeBtnW, 20, I18n.tr("litematlist.button.remove"));
                removeBtn.setRenderDefaultBackground(true);
                if (locked || isPcpUploaded(entry)) removeBtn.setEnabled(false);
                final int removeIdx = rowIdx;
                this.addButton(removeBtn, (IButtonActionListener) (b, mb) -> {
                    removeEntry(removeIdx);
                    scrollOffset = Math.min(scrollOffset, Math.max(0, loadedEntries.size() - getVisibleRows()));
                    initGui();
                });
                continue;
            }

            if (SyncmaticaBridge.isSyncPath(entry.filePath())) {
                // Syncmatica 认领材料条目：仅 4 个按钮 [原材料] [查看材料列表] [设置] [移除]
                int rawMaterialsW = buttonWidth(I18n.tr("litematlist.button.raw_materials"));
                int viewBtnW = buttonWidth(I18n.tr("litematlist.button.view_material_list"));
                int settingsBtnW = buttonWidth(I18n.tr("litematlist.button.settings"));
                int removeBtnW = buttonWidth(I18n.tr("litematlist.button.remove"));
                int gap = 2;
                int removeX = this.width - 12 - removeBtnW;
                int settingsX = removeX - settingsBtnW - gap;
                int viewX = settingsX - viewBtnW - gap;
                int rawMaterialsX = viewX - rawMaterialsW - gap;

                ButtonGeneric rawMaterialsBtn = new ButtonGeneric(rawMaterialsX, rowY + 1, rawMaterialsW, 20, I18n.tr("litematlist.button.raw_materials"));
                rawMaterialsBtn.setRenderDefaultBackground(true);
                this.addButton(rawMaterialsBtn, (IButtonActionListener) (b, mb) ->
                        Minecraft.getInstance().setScreenAndShow(new RawMaterialScreen(this, entry.name(), entry.filePath())));

                ButtonGeneric viewBtn = new ButtonGeneric(viewX, rowY + 1, viewBtnW, 20, I18n.tr("litematlist.button.view_material_list"));
                viewBtn.setRenderDefaultBackground(true);
                this.addButton(viewBtn, (IButtonActionListener) (b, mb) ->
                        Minecraft.getInstance().setScreenAndShow(new MaterialDetailScreen(this, entry.name(), entry.filePath())));

                ButtonGeneric settingsBtn = new ButtonGeneric(settingsX, rowY + 1, settingsBtnW, 20, I18n.tr("litematlist.button.settings"));
                settingsBtn.setRenderDefaultBackground(true);
                this.addButton(settingsBtn, (IButtonActionListener) (b, mb) ->
                        Minecraft.getInstance().setScreenAndShow(new MaterialConfigScreen(this, entry)));

                ButtonGeneric removeBtn = new ButtonGeneric(removeX, rowY + 1, removeBtnW, 20, I18n.tr("litematlist.button.remove"));
                removeBtn.setRenderDefaultBackground(true);
                final int syncRemoveIdx = rowIdx;
                this.addButton(removeBtn, (IButtonActionListener) (b, mb) -> {
                    removeEntry(syncRemoveIdx);
                    scrollOffset = Math.min(scrollOffset, Math.max(0, loadedEntries.size() - getVisibleRows()));
                    initGui();
                });
                continue;
            }

            int addToProjW = buttonWidth(I18n.tr("litematlist.button.add_to_project"));
            int previewBtnW = Math.max(buttonWidth(I18n.tr("litematlist.button.preview_schematic")),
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

            // 添加至项目按钮（上传后禁用）
            ButtonGeneric addToProjBtn = new ButtonGeneric(addToProjX, rowY + 1, addToProjW, 20, I18n.tr("litematlist.button.add_to_project"));
            addToProjBtn.setRenderDefaultBackground(true);
            if (locked) addToProjBtn.setEnabled(false);
            final int moveIdx = rowIdx;
            this.addButton(addToProjBtn, (IButtonActionListener) (b, mb) -> {
                List<LoadedEntry> projects = getProjectList();
                if (projects.isEmpty()) return;
                Minecraft.getInstance().setScreenAndShow(new ProjectSelectScreen(this, moveIdx, projects));
            });

            if (!SyncmaticaBridge.isSyncPath(entry.filePath())
                    && !isTxtEntry(entry) && !isJsonEntry(entry) && !isCsvEntry(entry)) {
                ButtonGeneric previewBtn = new ButtonGeneric(previewX, rowY + 1, previewBtnW, 20, I18n.tr("litematlist.button.preview_schematic"));
                previewBtn.setRenderDefaultBackground(true);
                if (!previewAvailable) {
                    previewBtn.setEnabled(false);
                }
                this.addButton(previewBtn, (IButtonActionListener) (b, mb) -> {
                    LitematListMod.LOGGER.info("[MaterialListScreen] 点击「预览原理图」: name={}, path={}", entry.name(), entry.filePath());
                    SchematicPreviewHelper.openFullscreenPreview(this, entry.filePath(), entry.fromLitematica());
                });
                previewBtnInfos.add(new PreviewBtnInfo(previewX, rowY + 1, previewBtnW, 20, !previewAvailable));
            } else if (isTxtEntry(entry) || isJsonEntry(entry) || isCsvEntry(entry)) {
                ButtonGeneric renameBtn = new ButtonGeneric(previewX, rowY + 1, previewBtnW, 20, I18n.tr("litematlist.button.rename"));
                renameBtn.setRenderDefaultBackground(true);
                if (locked) renameBtn.setEnabled(false);
                final int renameIdx = rowIdx;
                this.addButton(renameBtn, (IButtonActionListener) (b, mb) -> {
                    Minecraft.getInstance().setScreenAndShow(new RenameScreen(this, renameIdx, entry.name()));
                });
            }

            ButtonGeneric rawMaterialsBtn = new ButtonGeneric(rawMaterialsX, rowY + 1, rawMaterialsW, 20, I18n.tr("litematlist.button.raw_materials"));
            rawMaterialsBtn.setRenderDefaultBackground(true);
            this.addButton(rawMaterialsBtn, (IButtonActionListener) (b, mb) -> {
                Minecraft.getInstance().setScreenAndShow(new RawMaterialScreen(this, entry.name(), entry.filePath()));
            });

            ButtonGeneric viewBtn = new ButtonGeneric(viewX, rowY + 1, viewBtnW, 20, I18n.tr("litematlist.button.view_material_list"));
            viewBtn.setRenderDefaultBackground(true);
            final int viewIdx = rowIdx;
            this.addButton(viewBtn, (IButtonActionListener) (b, mb) -> {
                Minecraft.getInstance().setScreenAndShow(new MaterialDetailScreen(this, entry.name(), entry.filePath()));
            });

            ButtonGeneric settingsBtn = new ButtonGeneric(settingsX, rowY + 1, settingsBtnW, 20, I18n.tr("litematlist.button.settings"));
            settingsBtn.setRenderDefaultBackground(true);
            this.addButton(settingsBtn, (IButtonActionListener) (b, mb) ->
                    Minecraft.getInstance().setScreenAndShow(new MaterialConfigScreen(this, entry)));

            ButtonGeneric removeBtn = new ButtonGeneric(removeX, rowY + 1, removeBtnW, 20, I18n.tr("litematlist.button.remove"));
            removeBtn.setRenderDefaultBackground(true);
            if (locked || isPcpUploaded(entry)) removeBtn.setEnabled(false);
            final int removeIdx = rowIdx;
            this.addButton(removeBtn, (IButtonActionListener) (b, mb) -> {
                removeEntry(removeIdx);
                scrollOffset = Math.min(scrollOffset, Math.max(0, loadedEntries.size() - getVisibleRows()));
                initGui();
            });
        }
    }

    private int getVisibleRows() {
        return (this.height - 40 - 5 - LIST_TOP) / ROW_HEIGHT;
    }

    // ==================== 排序 ====================

    private List<LoadedEntry> getDisplayEntries() {
        // 只显示根级别条目（projectId == null）
        List<LoadedEntry> entries = new ArrayList<>();
        for (LoadedEntry e : loadedEntries) {
            if (e.projectId == null) entries.add(e);
        }

        // 分离项目和非项目
        List<LoadedEntry> projects = new ArrayList<>();
        List<LoadedEntry> materials = new ArrayList<>();
        for (LoadedEntry e : entries) {
            if (e.isProject) projects.add(e);
            else materials.add(e);
        }

        // 组内排序：置顶优先，再按名称
        Comparator<LoadedEntry> nameCmp = (sortMode == SortMode.NAME_ASC)
                ? Comparator.comparing(LoadedEntry::name, String.CASE_INSENSITIVE_ORDER)
                : (sortMode == SortMode.NAME_DESC)
                ? Comparator.comparing(LoadedEntry::name, String.CASE_INSENSITIVE_ORDER).reversed()
                : null;

        if (nameCmp != null) {
            projects.sort(nameCmp);
        }
        // 材料列表：置顶优先，然后按名称
        if (nameCmp != null) {
            materials.sort((a, b) -> {
                int c = Boolean.compare(!a.pinned, !b.pinned);
                if (c != 0) return c;
                return nameCmp != null ? nameCmp.compare(a, b) : 0;
            });
        } else {
            materials.sort(Comparator.comparing((LoadedEntry e) -> !e.pinned));
        }

        // 合并：项目在前，材料在后
        projects.addAll(materials);
        return projects;
    }

    private void cycleSortMode() {
        switch (sortMode) {
            case NONE -> sortMode = SortMode.NAME_ASC;
            case NAME_ASC -> sortMode = SortMode.NAME_DESC;
            case NAME_DESC -> sortMode = SortMode.NONE;
        }
        LitematListMod.LOGGER.info("[MaterialListScreen] 排序模式切换为: {}", sortMode);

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

    // ==================== 置顶 ====================

    private void togglePin(int displayIndex) {
        List<LoadedEntry> display = getDisplayEntries();
        if (displayIndex < 0 || displayIndex >= display.size()) return;
        LoadedEntry entry = display.get(displayIndex);
        if (entry.isProject) return;
        if (SyncmaticaBridge.isSyncPath(entry.filePath())) return; // 认领材料条目不参与置顶
        entry.pinned = !entry.pinned;
        LitematListMod.LOGGER.info("[MaterialListScreen] 置顶切换: name={}, pinned={}", entry.name(), entry.pinned);
        MaterialDataStore.savePersistence();

        // 重新排序：只重排根级别条目，保留项目内条目
        List<LoadedEntry> projects = new ArrayList<>();
        for (LoadedEntry e : loadedEntries) {
            if (e.projectId != null) projects.add(e);
        }
        List<LoadedEntry> reordered = getDisplayEntries();
        loadedEntries.clear();
        loadedEntries.addAll(reordered);
        loadedEntries.addAll(projects); // 恢复项目内条目
        initGui();
    }

    // ==================== 拖拽重排 ====================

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
    public boolean onMouseClicked(MouseButtonEvent event, boolean isDrag) {
        if (super.onMouseClicked(event, isDrag)) return true;

        int mouseX = (int) event.x();
        int mouseY = (int) event.y();
        int button = event.button();

        if (button == 0) { // 左键
            // 检测表头点击（仅"名称"文字区域）
            int headerRight = 34 + getHeaderTextWidth() + 10;
            if (mouseY >= HEADER_TOP && mouseY <= HEADER_TOP + HEADER_HEIGHT
                    && mouseX >= 10 && mouseX <= headerRight) {
                LitematListMod.LOGGER.info("[MaterialListScreen] 点击表头「原理图名称」");
                cycleSortMode();
                return true;
            }

            // 检测置顶区域点击（项目文件夹不响应）
            List<LoadedEntry> display = getDisplayEntries();
            int row = getRowAtY((int)mouseY);
            if (row >= 0 && row < display.size() && isInPinArea((int)mouseX)) {
                LoadedEntry entry = display.get(row);
                if (!entry.isProject) {
                    togglePin(row);
                    return true;
                }
            }

            // 检测列表区域拖拽（非按钮区域，非置顶区域）
            if (row >= 0 && row < display.size() && mouseX >= 10 + PIN_AREA_WIDTH && mouseX < this.width - 210) {
                draggedIndex = row;
                dragStartY = (int)mouseY;
                isDragging = false;
                LitematListMod.LOGGER.info("[MaterialListScreen] 开始拖拽: row={}, name={}", row, display.get(row).name());
                return true;
            }
        }
        // 滚动条点击
        List<LoadedEntry> display = getDisplayEntries();
        int listBottom = LIST_TOP + visibleRows * ROW_HEIGHT;
        int scrollbarX = this.width - 6;
        int scrollbarWidth = 3;
        if (display.size() > visibleRows && mouseX >= scrollbarX && mouseX <= scrollbarX + scrollbarWidth
                && mouseY >= LIST_TOP && mouseY <= listBottom) {
            int trackHeight = listBottom - LIST_TOP;
            int maxScroll = Math.max(1, display.size() - visibleRows);
            scrollOffset = Math.max(0, Math.min(maxScroll, (int) ((float) (mouseY - LIST_TOP) / trackHeight * maxScroll)));
            scrollbarDragging = true;
            initGui();
            return true;
        }

        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
        int mouseY = (int) event.y();
        int button = event.button();

        if (scrollbarDragging && button == 0) {
            List<LoadedEntry> display = getDisplayEntries();
            int listBottom = LIST_TOP + visibleRows * ROW_HEIGHT;
            int trackHeight = listBottom - LIST_TOP;
            int maxScroll = Math.max(1, display.size() - visibleRows);
            scrollOffset = Math.max(0, Math.min(maxScroll, (int) ((float) (mouseY - LIST_TOP) / trackHeight * maxScroll)));
            initGui();
            return true;
        }

        if (draggedIndex >= 0 && button == 0) {
            List<LoadedEntry> display = getDisplayEntries();
            int currentRow = getRowAtY(mouseY);
            if (currentRow >= 0 && currentRow < display.size() && currentRow != draggedIndex && Math.abs(mouseY - dragStartY) > 5) {
                // 防止跨置顶边界拖拽：置顶项不能拖到非置顶项下方，反之亦然
                LoadedEntry dragged = display.get(draggedIndex);
                LoadedEntry target = display.get(currentRow);
                if (dragged.isProject != target.isProject) {
                    return true; // 不允许跨项目/材料边界交换
                }
                if (!dragged.isProject && dragged.pinned != target.pinned) {
                    return true; // 不允许跨置顶边界交换
                }
                isDragging = true;
                Collections.swap(loadedEntries, loadedEntries.indexOf(dragged), loadedEntries.indexOf(target));
                LitematListMod.LOGGER.info("[MaterialListScreen] 拖拽交换: {} <-> {}", draggedIndex, currentRow);
                draggedIndex = currentRow;
                dragStartY = mouseY;
                sortMode = SortMode.NONE;
                initGui();
            }
            return true;
        }
        return super.mouseDragged(event, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (scrollbarDragging) {
            scrollbarDragging = false;
            return true;
        }
        if (draggedIndex >= 0) {
            LitematListMod.LOGGER.info("[MaterialListScreen] 拖拽结束: draggedIndex={}, isDragging={}", draggedIndex, isDragging);
            draggedIndex = -1;
            isDragging = false;
            return true;
        }
        return super.mouseReleased(event);
    }

    /**
     * 添加条目（手动添加，fromLitematica = false）。
     */
    public static void addEntry(String name, Path filePath) {
        addEntry(name, filePath, false);
    }

    static void addEntry(String name, Path filePath, boolean fromLitematica) {
        boolean exists = loadedEntries.stream().anyMatch(e -> e.filePath != null && e.filePath.equals(filePath));
        if (!exists) {
            loadedEntries.add(new LoadedEntry(name, filePath, fromLitematica));
            LitematListMod.LOGGER.info("已添加材料列表: {} (fromLitematica={})", name, fromLitematica);
            MaterialDataStore.savePersistence();
        }
    }

    private void syncFromLitematica() {
        LitematListMod.LOGGER.info("[MaterialListScreen] 开始从投影同步...");
        if (!LitematicaBridge.isAvailable()) {
            LitematListMod.LOGGER.warn("[MaterialListScreen] Litematica 不可用，跳过同步");
            return;
        }

        List<LitematicaBridge.SchematicInfo> litematicaList = LitematicaBridge.getLoadedSchematics();
        LitematListMod.LOGGER.info("[MaterialListScreen] 从投影获取到 {} 个已加载原理图", litematicaList.size());
        Set<Path> loadedPaths = new HashSet<>();
        for (LitematicaBridge.SchematicInfo info : litematicaList) {
            if (info.filePath() != null) {
                loadedPaths.add(info.filePath());
                addEntry(info.name(), info.filePath(), true);
            }
        }

        loadedEntries.removeIf(entry ->
                entry.fromLitematica() && !loadedPaths.contains(entry.filePath()) && entry.projectId == null && !entry.pinned);
        MaterialDataStore.savePersistence();
        LitematListMod.LOGGER.info("[MaterialListScreen] 同步完成，当前共 {} 个条目", loadedEntries.size());
    }

    /** 当前是否按住 Shift 键（左右 Shift 任一） */
    private static boolean isShiftKeyDown() {
        long window = Minecraft.getInstance().getWindow().handle();
        return org.lwjgl.glfw.GLFW.glfwGetKey(window, org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT_SHIFT) == org.lwjgl.glfw.GLFW.GLFW_PRESS
                || org.lwjgl.glfw.GLFW.glfwGetKey(window, org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT_SHIFT) == org.lwjgl.glfw.GLFW.GLFW_PRESS;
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
        LitematListMod.LOGGER.info("[MaterialListScreen] 开始从 Syncmatica 同步认领材料...");
        LoadedEntry syncEntry = findSyncmaticaEntry();
        if (syncEntry == null) {
            syncEntry = new LoadedEntry(I18n.tr("litematlist.name.syncmatica_claimed"), SyncmaticaBridge.SYNC_PATH, false);
            loadedEntries.add(syncEntry);
            LitematListMod.LOGGER.info("[MaterialListScreen] 已创建「在Syncmatica认领的材料」条目");
        }
        int count = SyncmaticaBridge.loadClaimedMaterialEntries().size();
        MaterialDataStore.savePersistence();
        setError(I18n.tr("litematlist.msg.syncmatica_synced", count));
        LitematListMod.LOGGER.info("[MaterialListScreen] Syncmatica 认领材料同步完成: {} 种", count);
    }

    // ==================== 渲染 ====================

    @Override
    public void extractRenderState(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTicks) {
        GuiContext ctx = GuiContext.fromGuiGraphics(gfx);
        this.extractBackground(gfx, mouseX, mouseY, partialTicks);

        drawListBackground(ctx);
        drawHeader(ctx, mouseX, mouseY);
        drawUploadedRedBackgrounds(ctx); // 红色标识在按钮下方
        super.extractRenderState(gfx, mouseX, mouseY, partialTicks);
        drawListContent(ctx, mouseX, mouseY);
        drawHeaderText(ctx); // 表头文字在最顶层
        drawSyncTooltip(ctx, mouseX, mouseY);
        drawImportBtnTooltip(ctx, mouseX, mouseY);
        drawAddBtnTooltip(ctx, mouseX, mouseY);
        drawPreviewTooltip(ctx, mouseX, mouseY);
        drawPreviewDisabledTooltip(ctx, mouseX, mouseY);
        drawPinTooltip(ctx, mouseX, mouseY);
    }

    private int getHeaderTextWidth() {
        String fullText = I18n.tr("litematlist.header.name") + switch (sortMode) {
            case NAME_ASC -> "  ▲";
            case NAME_DESC -> "  ▼";
            case NONE -> "  ⇅";
        };
        return this.font.width(fullText);
    }

    private void drawHeader(GuiContext ctx, int mouseX, int mouseY) {
        // 表头背景仅覆盖"名称"文字区域
        int headerRight = 34 + getHeaderTextWidth() + 10;
        ctx.fill(10, HEADER_TOP, headerRight, HEADER_TOP + HEADER_HEIGHT, 0x60000000);

        boolean hovered = mouseY >= HEADER_TOP && mouseY <= HEADER_TOP + HEADER_HEIGHT
                && mouseX >= 10 && mouseX <= headerRight;
        if (hovered) {
            ctx.fill(10, HEADER_TOP, headerRight, HEADER_TOP + HEADER_HEIGHT, 0x30FFFFFF);
        }
        // 文字移到 drawHeaderText 中，在 render() 最顶层绘制
    }

    private void drawHeaderText(GuiContext ctx) {
        String fullText = I18n.tr("litematlist.header.name") + switch (sortMode) {
            case NAME_ASC -> "  ▲";
            case NAME_DESC -> "  ▼";
            case NONE -> "  ⇅";
        };
        ctx.drawString(this.font, fullText, 34, HEADER_TOP + 5, 0xFFFFFFFF);
    }

    private void drawListBackground(GuiContext ctx) {
        int visibleRows = this.getVisibleRows();
        int listBottom = LIST_TOP + visibleRows * ROW_HEIGHT;
        ctx.fill(8, LIST_TOP - 2, this.width - 8, listBottom + 2, 0x40000000);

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
            ctx.fill(10, rowY, this.width - 10, rowY + ROW_HEIGHT, color);
        }
    }

    private void drawListContent(GuiContext ctx, int mouseX, int mouseY) {
        // 右上角作者署名（留出边距，便于以后添加按钮）
        String watermark = "By Bilibili 命运天S";
        int watermarkW = this.font.width(watermark);
        int watermarkX = this.width - watermarkW - 28;
        ctx.drawString(this.font, watermark, watermarkX, 12, 0xFF55FFFF);
        // 作者署名悬停提示
        if (mouseX >= watermarkX && mouseX <= watermarkX + watermarkW && mouseY >= 12 && mouseY <= 22) {
            drawTooltipBox(ctx, I18n.tr("litematlist.tooltip.author_signature"), mouseX, mouseY);
        }
        List<LoadedEntry> displayForCount = getDisplayEntries();
        drawCenteredText(ctx,
                I18n.tr("litematlist.info.total_lists", displayForCount.size()), this.width / 2, 24, 0xFFFFFFFF);

        // 错误提示（红字，3秒后消失）
        if (errorMessage != null) {
            if (System.currentTimeMillis() - errorMessageTime > 2000) {
                errorMessage = null;
            } else {
                drawCenteredText(ctx, errorMessage, this.width / 2, this.height - 56, 0xFFFF5555);
            }
        }

        if (displayForCount.isEmpty()) {
            drawCenteredText(ctx,
                    I18n.tr("litematlist.info.no_lists"),
                    this.width / 2, this.height / 2 - 10, 0xFFFFFFFF);
            return;
        }

        int visibleRows = this.getVisibleRows();
        List<LoadedEntry> display = getDisplayEntries();
        int maxIdx = Math.min(display.size(), scrollOffset + visibleRows);
        for (int i = scrollOffset; i < maxIdx; i++) {
            if (i >= display.size()) break;
            LoadedEntry entry = display.get(i);
            int rowY = LIST_TOP + (i - scrollOffset) * ROW_HEIGHT;

            // 行悬停高亮（覆盖整行，在按钮下层）
            boolean rowHovered = mouseX >= 10 && mouseX <= this.width - 10
                    && mouseY >= rowY && mouseY < rowY + ROW_HEIGHT;
            if (rowHovered) {
                ctx.fill(10, rowY, this.width - 10, rowY + ROW_HEIGHT, 0x40FFFFFF);
            }

            if (entry.isProject) {
                // 项目文件夹：文件夹图标
                drawTextureIcon(ctx, FOLDER_ICON, PIN_ICON_X, rowY + PIN_ICON_Y_OFFSET, PIN_ICON_SIZE, PIN_ICON_SIZE);

                // 文件夹名称：最多 30 个英文字符，超出折叠为 "..."，悬停显示完整名称
                String folderName = entry.name();
                if (folderName.length() > 30) {
                    folderName = folderName.substring(0, 30) + "...";
                }
                ctx.drawString(this.font, folderName, 34, rowY + 5, 0xFFFFFFFF);
                if (mouseX >= 34 && mouseX <= 34 + this.font.width(folderName)
                        && mouseY >= rowY && mouseY < rowY + ROW_HEIGHT) {
                    drawTooltipBox(ctx, entry.name(), mouseX, mouseY);
                }
                continue;
            }

            // 置顶指示器（Syncmatica 认领材料条目显示专属 logo 图标，不参与置顶）
            int pinX = PIN_ICON_X;
            int pinY = rowY + PIN_ICON_Y_OFFSET;
            boolean pinHovered = mouseX >= pinX && mouseX <= pinX + PIN_ICON_SIZE
                    && mouseY >= pinY && mouseY <= pinY + PIN_ICON_SIZE;

            if (SyncmaticaBridge.isSyncPath(entry.filePath())) {
                drawTextureIcon(ctx, SYNC_LOGO_TEXTURE, pinX, pinY, PIN_ICON_SIZE, PIN_ICON_SIZE);
            } else {
                Identifier pinTexture;
                if (entry.pinned) {
                    pinTexture = pinHovered ? PIN_HOVERED_FAVORITE : PIN_FAVORITE;
                } else {
                    pinTexture = pinHovered ? PIN_HOVERED_EMPTY : PIN_EMPTY;
                }
                drawPinIcon(ctx, pinTexture, pinX, pinY);

                // 聚焦外框：悬停时叠加显示
                if (pinHovered) {
                    drawPinIcon(ctx, PIN_FOCUSED, pinX, pinY);
                }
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
            ctx.drawString(this.font, displayName, 34, rowY + 5, 0xFFFFFFFF);
            // 被折叠时悬停显示完整名称
            if (truncated && mouseX >= 34 && mouseX <= 34 + this.font.width(displayName)
                    && mouseY >= rowY && mouseY < rowY + ROW_HEIGHT) {
                drawTooltipBox(ctx, entry.name(), mouseX, mouseY);
            }
        }

        if (display.size() > visibleRows) {
            int listBottom = LIST_TOP + visibleRows * ROW_HEIGHT;
            String scrollInfo = (scrollOffset + 1) + "-" +
                    Math.min(scrollOffset + visibleRows, display.size()) + " / " + display.size();
            drawCenteredText(ctx, scrollInfo, this.width / 2, listBottom + 5, 0xFFFFFFFF);

            // 滚动条
            int scrollbarX = this.width - 6;
            int scrollbarWidth = 3;
            int listHeight = listBottom - LIST_TOP;
            // 轨道
            ctx.fill(scrollbarX, LIST_TOP, scrollbarX + scrollbarWidth, listBottom, 0x30FFFFFF);
            // 滑块
            float ratio = (float) visibleRows / display.size();
            int thumbHeight = Math.max(6, (int)(listHeight * ratio));
            int maxScroll = Math.max(1, display.size() - visibleRows);
            int thumbY = LIST_TOP + (int)((listHeight - thumbHeight) * (float) scrollOffset / maxScroll);
            ctx.fill(scrollbarX, thumbY, scrollbarX + scrollbarWidth, thumbY + thumbHeight, 0x80FFFFFF);
        }
    }

    /** 绘制"从投影同步"按钮的悬停提示（未安装 Syncmatica 时不显示第二行） */
    private void drawSyncTooltip(GuiContext ctx, int mouseX, int mouseY) {
        if (mouseX >= syncBtnX && mouseX <= syncBtnX + syncBtnW &&
                mouseY >= syncBtnY && mouseY <= syncBtnY + syncBtnH) {
            String tip = I18n.tr("litematlist.tooltip.sync_from_projection");
            if (SyncmaticaBridge.isModLoaded()) {
                tip = tip + "\n" + I18n.tr("litematlist.tooltip.sync_shift_syncmatica");
            }
            String[] lines = tip.split("\n");
            java.util.List<Component> tooltipLines = new java.util.ArrayList<>();
            for (String line : lines) {
                tooltipLines.add(Component.literal(line));
            }
            ctx.getGuiGraphics().setComponentTooltipForNextFrame(this.font, tooltipLines, mouseX, mouseY);
        }
    }

    /** 绘制"导入列表文件"按钮的悬停提示 */
    private void drawImportBtnTooltip(GuiContext ctx, int mouseX, int mouseY) {
        if (mouseX >= importBtnX && mouseX <= importBtnX + importBtnW &&
                mouseY >= importBtnY && mouseY <= importBtnY + importBtnH) {
            drawTooltipBox(ctx, I18n.tr("litematlist.tooltip.import_list_file"), mouseX, mouseY);
        }
    }

    /** 绘制"添加材料列表"按钮的悬停提示 */
    private void drawAddBtnTooltip(GuiContext ctx, int mouseX, int mouseY) {
        if (mouseX >= addBtnX && mouseX <= addBtnX + addBtnW &&
                mouseY >= addBtnY && mouseY <= addBtnY + addBtnH) {
            drawTooltipBox(ctx, I18n.tr("litematlist.tooltip.add_material_list"), mouseX, mouseY);
        }
    }

    /** 绘制"预览原理图"按钮的悬停提示 */
    private void drawPreviewTooltip(GuiContext ctx, int mouseX, int mouseY) {
        for (PreviewBtnInfo info : previewBtnInfos) {
            if (mouseX >= info.x && mouseX <= info.x + info.w &&
                    mouseY >= info.y && mouseY <= info.y + info.h) {
                drawTooltipBox(ctx, I18n.tr("litematlist.tooltip.fullscreen_preview") + " (ESC)", mouseX, mouseY);
                return;
            }
        }
    }

    /** 绘制被禁用的「预览原理图」按钮的悬停提示（未安装 SchematicPreview 时） */
    private void drawPreviewDisabledTooltip(GuiContext ctx, int mouseX, int mouseY) {
        for (PreviewBtnInfo info : previewBtnInfos) {
            if (info.disabled && mouseX >= info.x && mouseX <= info.x + info.w &&
                    mouseY >= info.y && mouseY <= info.y + info.h) {
                drawTooltipBox(ctx, I18n.tr("litematlist.tooltip.no_schematic_preview"), mouseX, mouseY);
                return;
            }
        }
    }

    /** 绘制置顶图标的悬停提示 */
    private void drawPinTooltip(GuiContext ctx, int mouseX, int mouseY) {
        List<LoadedEntry> display = getDisplayEntries();
        int row = getRowAtY(mouseY);
        if (row >= 0 && row < display.size() && isInPinArea(mouseX)) {
            LoadedEntry entry = display.get(row);
            if (entry.isProject) return;
            if (SyncmaticaBridge.isSyncPath(entry.filePath())) return; // 认领材料条目不参与置顶
            String tip = entry.pinned ? I18n.tr("litematlist.tooltip.unpin") : I18n.tr("litematlist.tooltip.pin");
            drawTooltipBox(ctx, tip, mouseX, mouseY);
        }
    }

    /** 绘制已上传条目的红色背景（整行，在按钮层下方） */
    private void drawUploadedRedBackgrounds(GuiContext ctx) {
        int visibleRows = this.getVisibleRows();
        List<LoadedEntry> display = getDisplayEntries();
        int maxIdx = Math.min(display.size(), scrollOffset + visibleRows);
        for (int i = scrollOffset; i < maxIdx; i++) {
            if (i >= display.size()) break;
            LoadedEntry entry = display.get(i);
            int rowY = LIST_TOP + (i - scrollOffset) * ROW_HEIGHT;
            if (entry.uploaded) {
                ctx.fill(10, rowY, this.width - 10, rowY + ROW_HEIGHT, 0xFFAB0508);
            }
        }
    }

    private void drawTooltipBox(GuiContext ctx, String tip, int mouseX, int mouseY) {
        int tipW = this.font.width(tip) + 8;
        int tipH = 16;
        int tipX = mouseX + 12;
        int tipY = mouseY - 20;
        if (tipX + tipW > this.width) tipX = this.width - tipW - 4;
        if (tipY < 4) tipY = mouseY + 16;

        ctx.fill(tipX, tipY, tipX + tipW, tipY + tipH, 0xCC000000);
        ctx.fill(tipX + 1, tipY + 1, tipX + tipW - 1, tipY + tipH - 1, 0xCC333333);
        ctx.drawString(this.font, tip, tipX + 4, tipY + 4, 0xFFFFFFFF);
    }

    private void drawCenteredText(GuiContext ctx, String text, int centerX, int y, int color) {
        int width = this.font.width(text);
        ctx.drawString(this.font, text, centerX - width / 2, y, color);
    }

    private void drawPinIcon(GuiContext ctx, Identifier textureId, int x, int y) {
        Pair<GpuTextureView, GpuSampler> pair = ctx.bindTexture(textureId);
        if (pair == null) return;
        TextureSetup texSetup = TextureSetup.singleTexture(pair.getLeft(), pair.getRight());
        BlitRenderState blit = new BlitRenderState(
                RenderPipelines.GUI_TEXTURED,
                texSetup,
                new Matrix3x2f(),
                x, y, x + PIN_ICON_SIZE, y + PIN_ICON_SIZE,
                0.0f, 1.0f, 0.0f, 1.0f,
                0xFFFFFFFF,
                null
        );
        ctx.addSimpleElementToCurrentLayer(blit);
    }

    private void drawTextureIcon(GuiContext ctx, Identifier textureId, int x, int y, int w, int h) {
        Pair<GpuTextureView, GpuSampler> pair = ctx.bindTexture(textureId);
        if (pair == null) return;
        TextureSetup texSetup = TextureSetup.singleTexture(pair.getLeft(), pair.getRight());
        BlitRenderState blit = new BlitRenderState(
                RenderPipelines.GUI_TEXTURED,
                texSetup,
                new Matrix3x2f(),
                x, y, x + w, y + h,
                0.0f, 1.0f, 0.0f, 1.0f,
                0xFFFFFFFF,
                null
        );
        ctx.addSimpleElementToCurrentLayer(blit);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int visibleRows = this.getVisibleRows();
        List<LoadedEntry> display = getDisplayEntries();
        if (mouseY >= LIST_TOP && mouseY <= LIST_TOP + visibleRows * ROW_HEIGHT) {
            scrollOffset = Math.max(0, scrollOffset - (int) verticalAmount);
            int maxOffset = Math.max(0, display.size() - visibleRows);
            scrollOffset = Math.min(scrollOffset, maxOffset);
            initGui();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    public static class LoadedEntry {
        private final String name;
        private final Path filePath;
        private final boolean fromLitematica;
        boolean pinned;
        public String projectId; // 所属项目ID（null=根列表）
        public boolean isProject;
        public boolean manualList; // 是否为项目文件夹
        String hotkey; // 快捷打开此材料列表的快捷键（存储 GLFW 键码字符串，""=未设置）
        boolean uploaded; // 是否已上传到「上传区域」（不持久化，切换世界后重置）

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

        public String name() { return name; }
        public Path filePath() { return filePath; }
        public boolean fromLitematica() { return fromLitematica; }
        public String hotkey() { return hotkey; }
        public boolean uploaded() { return uploaded; }
        public boolean isProject() { return isProject; }
        public boolean isManualList() { return manualList; }
    }

    public static boolean isTxtEntry(LoadedEntry entry) {
        return entry.filePath != null && entry.filePath.getFileName().toString().toLowerCase().endsWith(".txt");
    }

    public static boolean isJsonEntry(LoadedEntry entry) {
        return entry.filePath != null && entry.filePath.getFileName().toString().toLowerCase().endsWith(".json");
    }

    public static boolean isCsvEntry(LoadedEntry entry) {
        return entry.filePath != null && entry.filePath.getFileName().toString().toLowerCase().endsWith(".csv");
    }

    /** 检查条目是否已上传至 PlayerControl++ */
    private static boolean isPcpUploaded(LoadedEntry entry) {
        if (MaterialDataStore.playerControlPlusUploaded == null) return false;
        String p = entry.filePath() != null ? entry.filePath().toString() : entry.name();
        return p.equals(MaterialDataStore.playerControlPlusUploaded);
    }

    /** 获取已加载条目列表（供持久化使用） */
    public static List<LoadedEntry> getLoadedEntries() {
        return new ArrayList<>(loadedEntries);
    }

    /** 清空所有已加载条目（世界切换时使用） */
    public static void clearLoadedEntries() {
        loadedEntries.clear();
    }

    /** 内部添加条目（供持久化加载使用），返回创建的条目或已存在的条目 */
    public static LoadedEntry addEntryInternal(String name, Path filePath, boolean fromLitematica, boolean pinned) {
        return addEntryInternal(name, filePath, fromLitematica, pinned, false, false);
    }

    public static LoadedEntry addEntryInternal(String name, Path filePath, boolean fromLitematica,
                                               boolean pinned, boolean isProject, boolean manualList) {
        for (LoadedEntry e : loadedEntries) {
            if (filePath == null) {
                if (e.filePath == null && e.name().equals(name)
                        && e.isProject == isProject && e.manualList == manualList) return e;
            } else if (e.filePath != null && e.filePath.equals(filePath)) {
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
            com.litematlist.stocking.StockingManager.onListRemoved(entry.filePath());
        } else if (entry.manualList) {
            MaterialDataStore.removeManualMaterials("manual:" + entry.name());
        }
        MaterialDataStore.savePersistence();
    }

    /** 重命名条目 */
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
            com.litematlist.stocking.StockingManager.onProjectRenamed(oldName, newName);
        }
        MaterialDataStore.savePersistence();
        LitematListMod.LOGGER.info("[MaterialListScreen] 重命名: '{}' -> '{}'", oldName, newName);
    }

    // ==================== 项目操作 ====================

    /** 本地文件在浏览器中被重命名后，同步主界面条目的显示名与路径 */
    public static void onLocalFileRenamed(Path oldPath, Path newPath) {
        String newName = PathStorage.baseName(newPath.getFileName().toString());
        boolean changed = false;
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
                changed = true;
            }
        }
        MaterialPathMigration.onPathRenamed(oldPath, newPath);
        if (changed) {
            MaterialDataStore.savePersistence();
        }
    }

    /** 修改指定条目的文件路径（填充后另存时使用） */
    public static void updateEntryPath(Path oldPath, Path newPath) {
        boolean changed = false;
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
                changed = true;
            }
        }
        MaterialPathMigration.onPathRenamed(oldPath, newPath);
        if (changed) {
            MaterialDataStore.savePersistence();
        }
    }


    /** 创建项目文件夹 */
    public static void createProject(String name) {
        LoadedEntry project = new LoadedEntry(name, null, false);
        project.isProject = true;
        project.pinned = true; // 始终置顶
        project.projectId = null;
        loadedEntries.add(project);
        MaterialDataStore.savePersistence();
        LitematListMod.LOGGER.info("[MaterialListScreen] 创建项目: {}", name);
    }

    /** 获取所有项目列表 */
    public static void createManualList(String name) {
        LoadedEntry entry = new LoadedEntry(name, null, false);
        entry.manualList = true;
        entry.projectId = null;
        loadedEntries.add(entry);
        MaterialDataStore.savePersistence();
        LitematListMod.LOGGER.info("[MaterialListScreen] Created manual material list: {}", name);
    }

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

    /** 获取项目内的所有条目 */
    public static List<LoadedEntry> getProjectEntries(String projectId) {
        List<LoadedEntry> entries = new ArrayList<>();
        for (LoadedEntry e : loadedEntries) {
            if (projectId.equals(e.projectId) && !e.isProject) entries.add(e);
        }
        return entries;
    }

    // ==================== 上传区域 ====================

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
            com.litematlist.MaterialListInjector.injectFromProject(entry);
        } else {
            com.litematlist.MaterialListInjector.injectFromEntry(entry);
        }
        // 同步注入状态，防止 injectIfNeeded 立即重复注入
        com.litematlist.MaterialListInjector.markInjected(entry);
        // 刷新 HUD 显示
        MaterialListHudRenderer.refreshHud();
    }

    /** 撤出「上传区域」中的条目 */
    public static void clearUploadedEntry() {
        for (LoadedEntry e : loadedEntries) {
            e.uploaded = false;
        }
        com.litematlist.MaterialListInjector.clearInjection();
        // 立刻通知 HUD：撤出后 HUD 同步为空表。
        // 必须用 forceRefreshHud（先清零 lastRefreshTime 再刷新），否则会被普通刷新的 200ms 冷却吞掉；
        // 主循环只在 hudItems 为空时才自动重建，若不在此处主动刷新，已撤出的旧材料会一直留在 HUD 上。
        com.litematlist.gui.MaterialListHudRenderer.forceRefreshHud();
    }

    /** 将条目移动到项目中 */
    public static void moveToProject(int index, String projectId) {
        if (index < 0 || index >= loadedEntries.size()) return;
        LoadedEntry entry = loadedEntries.get(index);
        entry.projectId = projectId;
        MaterialDataStore.savePersistence();
        LitematListMod.LOGGER.info("[MaterialListScreen] 移动 '{}' 到项目 '{}'", entry.name(), projectId);
    }

    /** 将条目从项目中移出 */
    public static void moveOutOfProject(int index) {
        if (index < 0 || index >= loadedEntries.size()) return;
        LoadedEntry entry = loadedEntries.get(index);
        entry.projectId = null;
        MaterialDataStore.savePersistence();
        LitematListMod.LOGGER.info("[MaterialListScreen] 移出 '{}' 从项目", entry.name());
    }

    /** 删除项目及其所有子项 */
    private void deleteProject(int index) {
        if (index < 0 || index >= loadedEntries.size()) return;
        LoadedEntry project = loadedEntries.get(index);
        if (!project.isProject) return;

        com.litematlist.stocking.StockingManager.onProjectRemoved(project.name(), getProjectEntries(project.name()));
        MaterialDataStore.removeManualMaterials("project:" + project.name());
        for (LoadedEntry child : getProjectEntries(project.name())) {
            if (child.manualList) {
                MaterialDataStore.removeManualMaterials("manual:" + child.name());
            }
        }
        // 删除所有子项
        loadedEntries.removeIf(e -> project.name().equals(e.projectId));
        // 删除项目本身（重新查找位置，因为子条目移除后索引可能已变化）
        for (int i = 0; i < loadedEntries.size(); i++) {
            if (loadedEntries.get(i).isProject && loadedEntries.get(i).name().equals(project.name())) {
                loadedEntries.remove(i);
                break;
            }
        }
        MaterialDataStore.savePersistence();
        LitematListMod.LOGGER.info("[MaterialListScreen] 删除项目: {}", project.name());
    }
}
//#elseif MC == 260200
package com.litematlist.gui;

import com.litematlist.LitematicaBridge;
import com.litematlist.LitematListMod;
import com.litematlist.I18n;
import com.litematlist.SchematicPreviewHelper;
import com.litematlist.MaterialListImporter;
import com.litematlist.SyncmaticaBridge;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.resources.Identifier;
import fi.dy.masa.malilib.render.GuiContext;
import org.apache.commons.lang3.tuple.Pair;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.GpuSampler;
import org.joml.Matrix3x2f;

import java.nio.file.Path;
import java.util.*;

public class MaterialListScreen extends GuiBase {

    private static final List<LoadedEntry> loadedEntries = new ArrayList<>();
    private static String lastKnownWorldId = null;  // 防御性检测：跨存档时自动清理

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

    // ---- 错误提示 ----
    private static String errorMessage = null;
    private static long errorMessageTime = 0;

    /** 设置错误提示，2 秒后自动消失 */
    public static void setError(String msg) {
        errorMessage = msg;
        errorMessageTime = System.currentTimeMillis();
    }

    // ---- 置顶图标纹理 ----
    private static final Identifier PIN_EMPTY = Identifier.fromNamespaceAndPath("litematlist", "textures/gui/pin/empty.png");
    private static final Identifier PIN_FAVORITE = Identifier.fromNamespaceAndPath("litematlist", "textures/gui/pin/favorite.png");
    private static final Identifier PIN_HOVERED_EMPTY = Identifier.fromNamespaceAndPath("litematlist", "textures/gui/pin/hovered_empty.png");
    private static final Identifier PIN_HOVERED_FAVORITE = Identifier.fromNamespaceAndPath("litematlist", "textures/gui/pin/hovered_favorite.png");
    private static final Identifier PIN_FOCUSED = Identifier.fromNamespaceAndPath("litematlist", "textures/gui/pin/focused_outline.png");
    private static final Identifier FOLDER_ICON = Identifier.fromNamespaceAndPath("litematlist", "textures/gui/folder.png");
    private static final Identifier SYNC_LOGO_TEXTURE = Identifier.fromNamespaceAndPath("litematlist", "textures/gui/syncmatica_logo.png");

    // ---- 排序 ----
    private enum SortMode { NONE, NAME_ASC, NAME_DESC }
    private SortMode sortMode = SortMode.NONE;

    // ---- 拖拽 ----
    private int draggedIndex = -1;
    private int dragStartY = 0;
    private boolean isDragging = false;

    // ---- "从投影同步"按钮位置（用于 tooltip） ----
    private int syncBtnX, syncBtnY, syncBtnW, syncBtnH;

    // ---- "导入列表文件"和"添加材料列表"按钮位置（用于 tooltip） ----
    private int importBtnX, importBtnY, importBtnW, importBtnH;
    private int addBtnX, addBtnY, addBtnW, addBtnH;

    // ---- 预览按钮位置列表（用于 tooltip） ----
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

        // "新建项目材料列表[+]" 按钮 —— 放在表头右侧
        String newProjLabel = I18n.tr("litematlist.button.new_project");
        int newProjW = this.font.width(newProjLabel) + 16;
        ButtonGeneric newProjBtn = new ButtonGeneric(34 + getHeaderTextWidth() + 16, HEADER_TOP, newProjW, HEADER_HEIGHT, newProjLabel);
        newProjBtn.setRenderDefaultBackground(true);
        this.addButton(newProjBtn, (IButtonActionListener) (b, mb) ->
                Minecraft.getInstance().setScreenAndShow(new NewEntryScreen(this)));

        int buttonY = this.height - 38;
        int btnW = 80;
        int gap = 5;
        int totalBtnW = 5 * btnW + 4 * gap; // 5 个按钮 + 4 个间隔
        int startX = (this.width - totalBtnW) / 2;

        // 导入列表文件
        importBtnX = startX;
        importBtnY = buttonY;
        importBtnW = btnW;
        importBtnH = 20;
        ButtonGeneric importBtn = new ButtonGeneric(importBtnX, importBtnY, importBtnW, importBtnH, I18n.tr("litematlist.button.import_list_file"));
        importBtn.setRenderDefaultBackground(true);
        this.addButton(importBtn, (IButtonActionListener) (b, mb) -> {
            LitematListMod.LOGGER.info("[MaterialListScreen] 点击「导入列表文件」");
            Minecraft.getInstance().setScreenAndShow(new TxtBrowserScreen(this));
        });

        // 添加材料列表
        addBtnX = startX + btnW + gap;
        addBtnY = buttonY;
        addBtnW = btnW;
        addBtnH = 20;
        ButtonGeneric addBtn = new ButtonGeneric(addBtnX, addBtnY, addBtnW, addBtnH, I18n.tr("litematlist.button.add_material_list"));
        addBtn.setRenderDefaultBackground(true);
        this.addButton(addBtn, (IButtonActionListener) (b, mb) -> {
            LitematListMod.LOGGER.info("[MaterialListScreen] 点击「添加材料列表」");
            Minecraft.getInstance().setScreenAndShow(new SchematicBrowserScreen(this));
        });

        // 从投影同步（记录按钮位置用于 tooltip 渲染）
        syncBtnX = startX + 2 * (btnW + gap);
        syncBtnY = buttonY;
        syncBtnW = btnW;
        syncBtnH = 20;
        ButtonGeneric syncBtn = new ButtonGeneric(syncBtnX, syncBtnY, syncBtnW, syncBtnH, I18n.tr("litematlist.button.sync_from_projection"));
        syncBtn.setRenderDefaultBackground(true);
        this.addButton(syncBtn, (IButtonActionListener) (b, mb) -> {
            LitematListMod.LOGGER.info("[MaterialListScreen] 点击「从投影同步」");
            if (SyncmaticaBridge.isModLoaded() && isShiftKeyDown()) {
                // shift+点击：从 Syncmatica 同步已认领的材料
                syncFromSyncmatica();
            } else {
                syncFromLitematica();
            }
            this.scrollOffset = 0;
            initGui();
        });

        // 关闭
        ButtonGeneric closeBtn = new ButtonGeneric(startX + 3 * (btnW + gap), buttonY, btnW, 20, I18n.tr("litematlist.button.close"));
        closeBtn.setRenderDefaultBackground(true);
        this.addButton(closeBtn, (IButtonActionListener) (b, mb) -> {
            LitematListMod.LOGGER.info("[MaterialListScreen] 点击「关闭」");
            closeGui(true);
        });

        // 配置
        ButtonGeneric configBtn = new ButtonGeneric(startX + 4 * (btnW + gap), buttonY, btnW, 20, I18n.tr("litematlist.button.config"));
        configBtn.setRenderDefaultBackground(true);
        this.addButton(configBtn, (IButtonActionListener) (b, mb) -> {
            LitematListMod.LOGGER.info("[MaterialListScreen] 点击「配置」");
            Minecraft.getInstance().setScreenAndShow(new GuiConfigs());
        });

        // 「上传区域」按钮（主页面右上角，作者署名下方；在右侧）
        {
            String uploadLabel = I18n.tr("litematlist.button.upload_area");
            int uploadW = this.font.width(uploadLabel) + 16;
            int uploadAreaBtnX = this.width - uploadW - 10;
            int uploadAreaBtnY = 26;
            ButtonGeneric uploadAreaBtn = new ButtonGeneric(uploadAreaBtnX, uploadAreaBtnY, uploadW, 20, uploadLabel);
            uploadAreaBtn.setRenderDefaultBackground(true);
            this.addButton(uploadAreaBtn, (IButtonActionListener) (b, mb) -> {
                LitematListMod.LOGGER.info("[MaterialListScreen] 点击「上传区域」");
                Minecraft.getInstance().setScreenAndShow(new UploadAreaScreen(MaterialListScreen.this));
            });
            // HUD界面设置按钮（上传区域左侧）
            String hudConfigLabel = I18n.tr("litematlist.button.hud_config");
            int hudConfigW = this.font.width(hudConfigLabel) + 16;
            // 备货区域按钮：位于「HUD界面设置」与「上传区域」之间
            String stockingLabel = I18n.tr("litematlist.button.stocking_area");
            int stockingW = this.font.width(stockingLabel) + 16;
            int stockingX = this.width - uploadW - 10 - 8 - stockingW;
            ButtonGeneric stockingBtn = new ButtonGeneric(stockingX, 26, stockingW, 20, stockingLabel);
            stockingBtn.setRenderDefaultBackground(true);
            this.addButton(stockingBtn, (IButtonActionListener) (b, mb) -> {
                LitematListMod.LOGGER.info("[MaterialListScreen] 点击「备货区域」");
                Minecraft.getInstance().setScreenAndShow(new StockingAreaScreen(MaterialListScreen.this));
            });
            ButtonGeneric hudConfigBtn = new ButtonGeneric(stockingX - hudConfigW - 8, 26, hudConfigW, 20, hudConfigLabel);
            hudConfigBtn.setRenderDefaultBackground(true);
            this.addButton(hudConfigBtn, (IButtonActionListener) (b, mb) -> {
                LitematListMod.LOGGER.info("[MaterialListScreen] 点击「HUD界面设置」");
                Minecraft.getInstance().setScreenAndShow(new HudConfigScreen(this));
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
        LitematListMod.LOGGER.info("[MaterialListScreen] createRowButtons: previewAvailable={}, entries={}, scrollOffset={}, visibleRows={}",
                previewAvailable, loadedEntries.size(), scrollOffset, visibleRows);

        previewBtnInfos.clear();

        for (int i = scrollOffset; i < maxIdx; i++) {
            LoadedEntry entry = display.get(i);
            int rowY = LIST_TOP + (i - scrollOffset) * ROW_HEIGHT;
            final int rowIdx = loadedEntries.indexOf(entry);

            if (entry.isProject) {
                // 项目文件夹：6个按钮 [打开] [重命名] [原材料] [查看总材料列表] [设置] [删除]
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

                ButtonGeneric openBtn = new ButtonGeneric(openX, rowY + 1, openBtnW, 20, I18n.tr("litematlist.button.open"));
                openBtn.setRenderDefaultBackground(true);
                final String projectId = entry.name();
                this.addButton(openBtn, (IButtonActionListener) (b, mb) -> {
                    List<LoadedEntry> children = getProjectEntries(projectId);
                    Minecraft.getInstance().setScreenAndShow(new ProjectScreen(this, projectId, children));
                });

                ButtonGeneric renameBtn = new ButtonGeneric(renameX, rowY + 1, btnW, 20, I18n.tr("litematlist.button.rename"));
                renameBtn.setRenderDefaultBackground(true);
                if (locked) renameBtn.setEnabled(false);
                final int idx = rowIdx;
                this.addButton(renameBtn, (IButtonActionListener) (b, mb) ->
                        Minecraft.getInstance().setScreenAndShow(new RenameScreen(this, idx, entry.name())));

                ButtonGeneric rawMaterialsBtn = new ButtonGeneric(rawMaterialsX, rowY + 1, rawMaterialsW, 20, I18n.tr("litematlist.button.raw_materials"));
                rawMaterialsBtn.setRenderDefaultBackground(true);
                this.addButton(rawMaterialsBtn, (IButtonActionListener) (b, mb) -> {
                    List<LoadedEntry> children = getProjectEntries(projectId);
                    Minecraft.getInstance().setScreenAndShow(new RawMaterialScreen(this, projectId, null));
                });

                ButtonGeneric viewTotalBtn = new ButtonGeneric(viewTotalX, rowY + 1, viewTotalW, 20, I18n.tr("litematlist.button.view_total_material"));
                viewTotalBtn.setRenderDefaultBackground(true);
                this.addButton(viewTotalBtn, (IButtonActionListener) (b, mb) -> {
                    List<LoadedEntry> children = getProjectEntries(projectId);
                    Minecraft.getInstance().setScreenAndShow(new ProjectSummaryScreen(this, projectId, children));
                });

                ButtonGeneric settingsBtn = new ButtonGeneric(settingsX, rowY + 1, settingsBtnW, 20, I18n.tr("litematlist.button.settings"));
                settingsBtn.setRenderDefaultBackground(true);
                this.addButton(settingsBtn, (IButtonActionListener) (b, mb) ->
                        Minecraft.getInstance().setScreenAndShow(new MaterialConfigScreen(this, entry)));

                ButtonGeneric deleteBtn = new ButtonGeneric(deleteX, rowY + 1, deleteBtnW, 20, I18n.tr("litematlist.button.delete"));
                deleteBtn.setRenderDefaultBackground(true);
                if (locked) deleteBtn.setEnabled(false);
                final int idx2 = rowIdx;
                final String projName = entry.name();
                this.addButton(deleteBtn, (IButtonActionListener) (b, mb) -> {
                    Minecraft.getInstance().setScreenAndShow(new ConfirmScreen(
                            MaterialListScreen.this,
                            I18n.tr("litematlist.warn.delete_project_title"),
                            I18n.tr("litematlist.warn.delete_project", projName),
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
                int viewX = removeX - viewBtnW - gap;
                int renameX = viewX - renameW - gap;
                int addToProjX = renameX - addToProjW - gap;

                ButtonGeneric addToProjBtn = new ButtonGeneric(addToProjX, rowY + 1, addToProjW, 20, I18n.tr("litematlist.button.add_to_project"));
                addToProjBtn.setRenderDefaultBackground(true);
                if (locked) addToProjBtn.setEnabled(false);
                final int moveIdx = rowIdx;
                this.addButton(addToProjBtn, (IButtonActionListener) (b, mb) -> {
                    List<LoadedEntry> projects = getProjectList();
                    if (projects.isEmpty()) return;
                    Minecraft.getInstance().setScreenAndShow(new ProjectSelectScreen(this, moveIdx, projects));
                });

                ButtonGeneric renameBtn = new ButtonGeneric(renameX, rowY + 1, renameW, 20, I18n.tr("litematlist.button.rename"));
                renameBtn.setRenderDefaultBackground(true);
                if (locked) renameBtn.setEnabled(false);
                final int renameIdx = rowIdx;
                this.addButton(renameBtn, (IButtonActionListener) (b, mb) ->
                        Minecraft.getInstance().setScreenAndShow(new RenameScreen(this, renameIdx, entry.name())));

                ButtonGeneric viewBtn = new ButtonGeneric(viewX, rowY + 1, viewBtnW, 20, I18n.tr("litematlist.button.view_material_list"));
                viewBtn.setRenderDefaultBackground(true);
                this.addButton(viewBtn, (IButtonActionListener) (b, mb) ->
                        Minecraft.getInstance().setScreenAndShow(new MaterialDetailScreen(this, entry.name(), entry.filePath())));

                ButtonGeneric removeBtn = new ButtonGeneric(removeX, rowY + 1, removeBtnW, 20, I18n.tr("litematlist.button.remove"));
                removeBtn.setRenderDefaultBackground(true);
                if (locked || isPcpUploaded(entry)) removeBtn.setEnabled(false);
                final int removeIdx = rowIdx;
                this.addButton(removeBtn, (IButtonActionListener) (b, mb) -> {
                    removeEntry(removeIdx);
                    scrollOffset = Math.min(scrollOffset, Math.max(0, loadedEntries.size() - getVisibleRows()));
                    initGui();
                });
                continue;
            }

            if (SyncmaticaBridge.isSyncPath(entry.filePath())) {
                // Syncmatica 认领材料条目：仅 4 个按钮 [原材料] [查看材料列表] [设置] [移除]
                int rawMaterialsW = buttonWidth(I18n.tr("litematlist.button.raw_materials"));
                int viewBtnW = buttonWidth(I18n.tr("litematlist.button.view_material_list"));
                int settingsBtnW = buttonWidth(I18n.tr("litematlist.button.settings"));
                int removeBtnW = buttonWidth(I18n.tr("litematlist.button.remove"));
                int gap = 2;
                int removeX = this.width - 12 - removeBtnW;
                int settingsX = removeX - settingsBtnW - gap;
                int viewX = settingsX - viewBtnW - gap;
                int rawMaterialsX = viewX - rawMaterialsW - gap;

                ButtonGeneric rawMaterialsBtn = new ButtonGeneric(rawMaterialsX, rowY + 1, rawMaterialsW, 20, I18n.tr("litematlist.button.raw_materials"));
                rawMaterialsBtn.setRenderDefaultBackground(true);
                this.addButton(rawMaterialsBtn, (IButtonActionListener) (b, mb) ->
                        Minecraft.getInstance().setScreenAndShow(new RawMaterialScreen(this, entry.name(), entry.filePath())));

                ButtonGeneric viewBtn = new ButtonGeneric(viewX, rowY + 1, viewBtnW, 20, I18n.tr("litematlist.button.view_material_list"));
                viewBtn.setRenderDefaultBackground(true);
                this.addButton(viewBtn, (IButtonActionListener) (b, mb) ->
                        Minecraft.getInstance().setScreenAndShow(new MaterialDetailScreen(this, entry.name(), entry.filePath())));

                ButtonGeneric settingsBtn = new ButtonGeneric(settingsX, rowY + 1, settingsBtnW, 20, I18n.tr("litematlist.button.settings"));
                settingsBtn.setRenderDefaultBackground(true);
                this.addButton(settingsBtn, (IButtonActionListener) (b, mb) ->
                        Minecraft.getInstance().setScreenAndShow(new MaterialConfigScreen(this, entry)));

                ButtonGeneric removeBtn = new ButtonGeneric(removeX, rowY + 1, removeBtnW, 20, I18n.tr("litematlist.button.remove"));
                removeBtn.setRenderDefaultBackground(true);
                final int syncRemoveIdx = rowIdx;
                this.addButton(removeBtn, (IButtonActionListener) (b, mb) -> {
                    removeEntry(syncRemoveIdx);
                    scrollOffset = Math.min(scrollOffset, Math.max(0, loadedEntries.size() - getVisibleRows()));
                    initGui();
                });
                continue;
            }

            int addToProjW = buttonWidth(I18n.tr("litematlist.button.add_to_project"));
            int previewBtnW = Math.max(buttonWidth(I18n.tr("litematlist.button.preview_schematic")),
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

            // 添加至项目按钮（上传后禁用）
            ButtonGeneric addToProjBtn = new ButtonGeneric(addToProjX, rowY + 1, addToProjW, 20, I18n.tr("litematlist.button.add_to_project"));
            addToProjBtn.setRenderDefaultBackground(true);
            if (locked) addToProjBtn.setEnabled(false);
            final int moveIdx = rowIdx;
            this.addButton(addToProjBtn, (IButtonActionListener) (b, mb) -> {
                List<LoadedEntry> projects = getProjectList();
                if (projects.isEmpty()) return;
                Minecraft.getInstance().setScreenAndShow(new ProjectSelectScreen(this, moveIdx, projects));
            });

            if (!SyncmaticaBridge.isSyncPath(entry.filePath())
                    && !isTxtEntry(entry) && !isJsonEntry(entry) && !isCsvEntry(entry)) {
                ButtonGeneric previewBtn = new ButtonGeneric(previewX, rowY + 1, previewBtnW, 20, I18n.tr("litematlist.button.preview_schematic"));
                previewBtn.setRenderDefaultBackground(true);
                if (!previewAvailable) {
                    previewBtn.setEnabled(false);
                }
                this.addButton(previewBtn, (IButtonActionListener) (b, mb) -> {
                    LitematListMod.LOGGER.info("[MaterialListScreen] 点击「预览原理图」: name={}, path={}", entry.name(), entry.filePath());
                    SchematicPreviewHelper.openFullscreenPreview(this, entry.filePath(), entry.fromLitematica());
                });
                previewBtnInfos.add(new PreviewBtnInfo(previewX, rowY + 1, previewBtnW, 20, !previewAvailable));
            } else if (isTxtEntry(entry) || isJsonEntry(entry) || isCsvEntry(entry)) {
                ButtonGeneric renameBtn = new ButtonGeneric(previewX, rowY + 1, previewBtnW, 20, I18n.tr("litematlist.button.rename"));
                renameBtn.setRenderDefaultBackground(true);
                if (locked) renameBtn.setEnabled(false);
                final int renameIdx = rowIdx;
                this.addButton(renameBtn, (IButtonActionListener) (b, mb) -> {
                    Minecraft.getInstance().setScreenAndShow(new RenameScreen(this, renameIdx, entry.name()));
                });
            }

            ButtonGeneric rawMaterialsBtn = new ButtonGeneric(rawMaterialsX, rowY + 1, rawMaterialsW, 20, I18n.tr("litematlist.button.raw_materials"));
            rawMaterialsBtn.setRenderDefaultBackground(true);
            this.addButton(rawMaterialsBtn, (IButtonActionListener) (b, mb) -> {
                Minecraft.getInstance().setScreenAndShow(new RawMaterialScreen(this, entry.name(), entry.filePath()));
            });

            ButtonGeneric viewBtn = new ButtonGeneric(viewX, rowY + 1, viewBtnW, 20, I18n.tr("litematlist.button.view_material_list"));
            viewBtn.setRenderDefaultBackground(true);
            final int viewIdx = rowIdx;
            this.addButton(viewBtn, (IButtonActionListener) (b, mb) -> {
                Minecraft.getInstance().setScreenAndShow(new MaterialDetailScreen(this, entry.name(), entry.filePath()));
            });

            ButtonGeneric settingsBtn = new ButtonGeneric(settingsX, rowY + 1, settingsBtnW, 20, I18n.tr("litematlist.button.settings"));
            settingsBtn.setRenderDefaultBackground(true);
            this.addButton(settingsBtn, (IButtonActionListener) (b, mb) ->
                    Minecraft.getInstance().setScreenAndShow(new MaterialConfigScreen(this, entry)));

            ButtonGeneric removeBtn = new ButtonGeneric(removeX, rowY + 1, removeBtnW, 20, I18n.tr("litematlist.button.remove"));
            removeBtn.setRenderDefaultBackground(true);
            if (locked || isPcpUploaded(entry)) removeBtn.setEnabled(false);
            final int removeIdx = rowIdx;
            this.addButton(removeBtn, (IButtonActionListener) (b, mb) -> {
                removeEntry(removeIdx);
                scrollOffset = Math.min(scrollOffset, Math.max(0, loadedEntries.size() - getVisibleRows()));
                initGui();
            });
        }
    }

    private int getVisibleRows() {
        return (this.height - 40 - 5 - LIST_TOP) / ROW_HEIGHT;
    }

    // ==================== 排序 ====================

    private List<LoadedEntry> getDisplayEntries() {
        // 只显示根级别条目（projectId == null）
        List<LoadedEntry> entries = new ArrayList<>();
        for (LoadedEntry e : loadedEntries) {
            if (e.projectId == null) entries.add(e);
        }

        // 分离项目和非项目
        List<LoadedEntry> projects = new ArrayList<>();
        List<LoadedEntry> materials = new ArrayList<>();
        for (LoadedEntry e : entries) {
            if (e.isProject) projects.add(e);
            else materials.add(e);
        }

        // 组内排序：置顶优先，再按名称
        Comparator<LoadedEntry> nameCmp = (sortMode == SortMode.NAME_ASC)
                ? Comparator.comparing(LoadedEntry::name, String.CASE_INSENSITIVE_ORDER)
                : (sortMode == SortMode.NAME_DESC)
                ? Comparator.comparing(LoadedEntry::name, String.CASE_INSENSITIVE_ORDER).reversed()
                : null;

        if (nameCmp != null) {
            projects.sort(nameCmp);
        }
        // 材料列表：置顶优先，然后按名称
        if (nameCmp != null) {
            materials.sort((a, b) -> {
                int c = Boolean.compare(!a.pinned, !b.pinned);
                if (c != 0) return c;
                return nameCmp != null ? nameCmp.compare(a, b) : 0;
            });
        } else {
            materials.sort(Comparator.comparing((LoadedEntry e) -> !e.pinned));
        }

        // 合并：项目在前，材料在后
        projects.addAll(materials);
        return projects;
    }

    private void cycleSortMode() {
        switch (sortMode) {
            case NONE -> sortMode = SortMode.NAME_ASC;
            case NAME_ASC -> sortMode = SortMode.NAME_DESC;
            case NAME_DESC -> sortMode = SortMode.NONE;
        }
        LitematListMod.LOGGER.info("[MaterialListScreen] 排序模式切换为: {}", sortMode);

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

    // ==================== 置顶 ====================

    private void togglePin(int displayIndex) {
        List<LoadedEntry> display = getDisplayEntries();
        if (displayIndex < 0 || displayIndex >= display.size()) return;
        LoadedEntry entry = display.get(displayIndex);
        if (entry.isProject) return;
        if (SyncmaticaBridge.isSyncPath(entry.filePath())) return; // 认领材料条目不参与置顶
        entry.pinned = !entry.pinned;
        LitematListMod.LOGGER.info("[MaterialListScreen] 置顶切换: name={}, pinned={}", entry.name(), entry.pinned);
        MaterialDataStore.savePersistence();

        // 重新排序：只重排根级别条目，保留项目内条目
        List<LoadedEntry> projects = new ArrayList<>();
        for (LoadedEntry e : loadedEntries) {
            if (e.projectId != null) projects.add(e);
        }
        List<LoadedEntry> reordered = getDisplayEntries();
        loadedEntries.clear();
        loadedEntries.addAll(reordered);
        loadedEntries.addAll(projects); // 恢复项目内条目
        initGui();
    }

    // ==================== 拖拽重排 ====================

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
    public boolean onMouseClicked(MouseButtonEvent event, boolean isDrag) {
        if (super.onMouseClicked(event, isDrag)) return true;

        int mouseX = (int) event.x();
        int mouseY = (int) event.y();
        int button = event.button();

        if (button == 0) { // 左键
            // 检测表头点击（仅"名称"文字区域）
            int headerRight = 34 + getHeaderTextWidth() + 10;
            if (mouseY >= HEADER_TOP && mouseY <= HEADER_TOP + HEADER_HEIGHT
                    && mouseX >= 10 && mouseX <= headerRight) {
                LitematListMod.LOGGER.info("[MaterialListScreen] 点击表头「原理图名称」");
                cycleSortMode();
                return true;
            }

            // 检测置顶区域点击（项目文件夹不响应）
            List<LoadedEntry> display = getDisplayEntries();
            int row = getRowAtY((int)mouseY);
            if (row >= 0 && row < display.size() && isInPinArea((int)mouseX)) {
                LoadedEntry entry = display.get(row);
                if (!entry.isProject) {
                    togglePin(row);
                    return true;
                }
            }

            // 检测列表区域拖拽（非按钮区域，非置顶区域）
            if (row >= 0 && row < display.size() && mouseX >= 10 + PIN_AREA_WIDTH && mouseX < this.width - 210) {
                draggedIndex = row;
                dragStartY = (int)mouseY;
                isDragging = false;
                LitematListMod.LOGGER.info("[MaterialListScreen] 开始拖拽: row={}, name={}", row, display.get(row).name());
                return true;
            }
        }
        // 滚动条点击
        List<LoadedEntry> display = getDisplayEntries();
        int listBottom = LIST_TOP + visibleRows * ROW_HEIGHT;
        int scrollbarX = this.width - 6;
        int scrollbarWidth = 3;
        if (display.size() > visibleRows && mouseX >= scrollbarX && mouseX <= scrollbarX + scrollbarWidth
                && mouseY >= LIST_TOP && mouseY <= listBottom) {
            int trackHeight = listBottom - LIST_TOP;
            int maxScroll = Math.max(1, display.size() - visibleRows);
            scrollOffset = Math.max(0, Math.min(maxScroll, (int) ((float) (mouseY - LIST_TOP) / trackHeight * maxScroll)));
            scrollbarDragging = true;
            initGui();
            return true;
        }

        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
        int mouseY = (int) event.y();
        int button = event.button();

        if (scrollbarDragging && button == 0) {
            List<LoadedEntry> display = getDisplayEntries();
            int listBottom = LIST_TOP + visibleRows * ROW_HEIGHT;
            int trackHeight = listBottom - LIST_TOP;
            int maxScroll = Math.max(1, display.size() - visibleRows);
            scrollOffset = Math.max(0, Math.min(maxScroll, (int) ((float) (mouseY - LIST_TOP) / trackHeight * maxScroll)));
            initGui();
            return true;
        }

        if (draggedIndex >= 0 && button == 0) {
            List<LoadedEntry> display = getDisplayEntries();
            int currentRow = getRowAtY(mouseY);
            if (currentRow >= 0 && currentRow < display.size() && currentRow != draggedIndex && Math.abs(mouseY - dragStartY) > 5) {
                // 防止跨置顶边界拖拽：置顶项不能拖到非置顶项下方，反之亦然
                LoadedEntry dragged = display.get(draggedIndex);
                LoadedEntry target = display.get(currentRow);
                if (dragged.isProject != target.isProject) {
                    return true; // 不允许跨项目/材料边界交换
                }
                if (!dragged.isProject && dragged.pinned != target.pinned) {
                    return true; // 不允许跨置顶边界交换
                }
                isDragging = true;
                Collections.swap(loadedEntries, loadedEntries.indexOf(dragged), loadedEntries.indexOf(target));
                LitematListMod.LOGGER.info("[MaterialListScreen] 拖拽交换: {} <-> {}", draggedIndex, currentRow);
                draggedIndex = currentRow;
                dragStartY = mouseY;
                sortMode = SortMode.NONE;
                initGui();
            }
            return true;
        }
        return super.mouseDragged(event, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (scrollbarDragging) {
            scrollbarDragging = false;
            return true;
        }
        if (draggedIndex >= 0) {
            LitematListMod.LOGGER.info("[MaterialListScreen] 拖拽结束: draggedIndex={}, isDragging={}", draggedIndex, isDragging);
            draggedIndex = -1;
            isDragging = false;
            return true;
        }
        return super.mouseReleased(event);
    }

    /**
     * 添加条目（手动添加，fromLitematica = false）。
     */
    public static void addEntry(String name, Path filePath) {
        addEntry(name, filePath, false);
    }

    static void addEntry(String name, Path filePath, boolean fromLitematica) {
        boolean exists = loadedEntries.stream().anyMatch(e -> e.filePath != null && e.filePath.equals(filePath));
        if (!exists) {
            loadedEntries.add(new LoadedEntry(name, filePath, fromLitematica));
            LitematListMod.LOGGER.info("已添加材料列表: {} (fromLitematica={})", name, fromLitematica);
            MaterialDataStore.savePersistence();
        }
    }

    private void syncFromLitematica() {
        LitematListMod.LOGGER.info("[MaterialListScreen] 开始从投影同步...");
        if (!LitematicaBridge.isAvailable()) {
            LitematListMod.LOGGER.warn("[MaterialListScreen] Litematica 不可用，跳过同步");
            return;
        }

        List<LitematicaBridge.SchematicInfo> litematicaList = LitematicaBridge.getLoadedSchematics();
        LitematListMod.LOGGER.info("[MaterialListScreen] 从投影获取到 {} 个已加载原理图", litematicaList.size());
        Set<Path> loadedPaths = new HashSet<>();
        for (LitematicaBridge.SchematicInfo info : litematicaList) {
            if (info.filePath() != null) {
                loadedPaths.add(info.filePath());
                addEntry(info.name(), info.filePath(), true);
            }
        }

        loadedEntries.removeIf(entry ->
                entry.fromLitematica() && !loadedPaths.contains(entry.filePath()) && entry.projectId == null && !entry.pinned);
        MaterialDataStore.savePersistence();
        LitematListMod.LOGGER.info("[MaterialListScreen] 同步完成，当前共 {} 个条目", loadedEntries.size());
    }

    /** 当前是否按住 Shift 键（左右 Shift 任一） */
    private static boolean isShiftKeyDown() {
        long window = org.lwjgl.glfw.GLFW.glfwGetCurrentContext();
        return org.lwjgl.glfw.GLFW.glfwGetKey(window, org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT_SHIFT) == org.lwjgl.glfw.GLFW.GLFW_PRESS
                || org.lwjgl.glfw.GLFW.glfwGetKey(window, org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT_SHIFT) == org.lwjgl.glfw.GLFW.GLFW_PRESS;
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
        LitematListMod.LOGGER.info("[MaterialListScreen] 开始从 Syncmatica 同步认领材料...");
        LoadedEntry syncEntry = findSyncmaticaEntry();
        if (syncEntry == null) {
            syncEntry = new LoadedEntry(I18n.tr("litematlist.name.syncmatica_claimed"), SyncmaticaBridge.SYNC_PATH, false);
            loadedEntries.add(syncEntry);
            LitematListMod.LOGGER.info("[MaterialListScreen] 已创建「在Syncmatica认领的材料」条目");
        }
        int count = SyncmaticaBridge.loadClaimedMaterialEntries().size();
        MaterialDataStore.savePersistence();
        setError(I18n.tr("litematlist.msg.syncmatica_synced", count));
        LitematListMod.LOGGER.info("[MaterialListScreen] Syncmatica 认领材料同步完成: {} 种", count);
    }

    // ==================== 渲染 ====================

    @Override
    public void extractRenderState(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTicks) {
        GuiContext ctx = GuiContext.fromGuiGraphics(gfx);
        this.extractBackground(gfx, mouseX, mouseY, partialTicks);

        drawListBackground(ctx);
        drawHeader(ctx, mouseX, mouseY);
        drawUploadedRedBackgrounds(ctx); // 红色标识在按钮下方
        super.extractRenderState(gfx, mouseX, mouseY, partialTicks);
        drawListContent(ctx, mouseX, mouseY);
        drawHeaderText(ctx); // 表头文字在最顶层
        drawSyncTooltip(ctx, mouseX, mouseY);
        drawImportBtnTooltip(ctx, mouseX, mouseY);
        drawAddBtnTooltip(ctx, mouseX, mouseY);
        drawPreviewTooltip(ctx, mouseX, mouseY);
        drawPreviewDisabledTooltip(ctx, mouseX, mouseY);
        drawPinTooltip(ctx, mouseX, mouseY);
    }

    private int getHeaderTextWidth() {
        String fullText = I18n.tr("litematlist.header.name") + switch (sortMode) {
            case NAME_ASC -> "  ▲";
            case NAME_DESC -> "  ▼";
            case NONE -> "  ⇅";
        };
        return this.font.width(fullText);
    }

    private void drawHeader(GuiContext ctx, int mouseX, int mouseY) {
        // 表头背景仅覆盖"名称"文字区域
        int headerRight = 34 + getHeaderTextWidth() + 10;
        ctx.fill(10, HEADER_TOP, headerRight, HEADER_TOP + HEADER_HEIGHT, 0x60000000);

        boolean hovered = mouseY >= HEADER_TOP && mouseY <= HEADER_TOP + HEADER_HEIGHT
                && mouseX >= 10 && mouseX <= headerRight;
        if (hovered) {
            ctx.fill(10, HEADER_TOP, headerRight, HEADER_TOP + HEADER_HEIGHT, 0x30FFFFFF);
        }
        // 文字移到 drawHeaderText 中，在 render() 最顶层绘制
    }

    private void drawHeaderText(GuiContext ctx) {
        String fullText = I18n.tr("litematlist.header.name") + switch (sortMode) {
            case NAME_ASC -> "  ▲";
            case NAME_DESC -> "  ▼";
            case NONE -> "  ⇅";
        };
        ctx.drawString(this.font, fullText, 34, HEADER_TOP + 5, 0xFFFFFFFF);
    }

    private void drawListBackground(GuiContext ctx) {
        int visibleRows = this.getVisibleRows();
        int listBottom = LIST_TOP + visibleRows * ROW_HEIGHT;
        ctx.fill(8, LIST_TOP - 2, this.width - 8, listBottom + 2, 0x40000000);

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
            ctx.fill(10, rowY, this.width - 10, rowY + ROW_HEIGHT, color);
        }
    }

    private void drawListContent(GuiContext ctx, int mouseX, int mouseY) {
        // 右上角作者署名（留出边距，便于以后添加按钮）
        String watermark = "By Bilibili 命运天S";
        int watermarkW = this.font.width(watermark);
        int watermarkX = this.width - watermarkW - 28;
        ctx.drawString(this.font, watermark, watermarkX, 12, 0xFF55FFFF);
        // 作者署名悬停提示
        if (mouseX >= watermarkX && mouseX <= watermarkX + watermarkW && mouseY >= 12 && mouseY <= 22) {
            drawTooltipBox(ctx, I18n.tr("litematlist.tooltip.author_signature"), mouseX, mouseY);
        }
        List<LoadedEntry> displayForCount = getDisplayEntries();
        drawCenteredText(ctx,
                I18n.tr("litematlist.info.total_lists", displayForCount.size()), this.width / 2, 24, 0xFFFFFFFF);

        // 错误提示（红字，3秒后消失）
        if (errorMessage != null) {
            if (System.currentTimeMillis() - errorMessageTime > 2000) {
                errorMessage = null;
            } else {
                drawCenteredText(ctx, errorMessage, this.width / 2, this.height - 56, 0xFFFF5555);
            }
        }

        if (displayForCount.isEmpty()) {
            drawCenteredText(ctx,
                    I18n.tr("litematlist.info.no_lists"),
                    this.width / 2, this.height / 2 - 10, 0xFFFFFFFF);
            return;
        }

        int visibleRows = this.getVisibleRows();
        List<LoadedEntry> display = getDisplayEntries();
        int maxIdx = Math.min(display.size(), scrollOffset + visibleRows);
        for (int i = scrollOffset; i < maxIdx; i++) {
            if (i >= display.size()) break;
            LoadedEntry entry = display.get(i);
            int rowY = LIST_TOP + (i - scrollOffset) * ROW_HEIGHT;

            // 行悬停高亮（覆盖整行，在按钮下层）
            boolean rowHovered = mouseX >= 10 && mouseX <= this.width - 10
                    && mouseY >= rowY && mouseY < rowY + ROW_HEIGHT;
            if (rowHovered) {
                ctx.fill(10, rowY, this.width - 10, rowY + ROW_HEIGHT, 0x40FFFFFF);
            }

            if (entry.isProject) {
                // 项目文件夹：文件夹图标
                drawTextureIcon(ctx, FOLDER_ICON, PIN_ICON_X, rowY + PIN_ICON_Y_OFFSET, PIN_ICON_SIZE, PIN_ICON_SIZE);

                // 文件夹名称：最多 30 个英文字符，超出折叠为 "..."，悬停显示完整名称
                String folderName = entry.name();
                if (folderName.length() > 30) {
                    folderName = folderName.substring(0, 30) + "...";
                }
                ctx.drawString(this.font, folderName, 34, rowY + 5, 0xFFFFFFFF);
                if (mouseX >= 34 && mouseX <= 34 + this.font.width(folderName)
                        && mouseY >= rowY && mouseY < rowY + ROW_HEIGHT) {
                    drawTooltipBox(ctx, entry.name(), mouseX, mouseY);
                }
                continue;
            }

            // 置顶指示器（Syncmatica 认领材料条目显示专属 logo 图标，不参与置顶）
            int pinX = PIN_ICON_X;
            int pinY = rowY + PIN_ICON_Y_OFFSET;
            boolean pinHovered = mouseX >= pinX && mouseX <= pinX + PIN_ICON_SIZE
                    && mouseY >= pinY && mouseY <= pinY + PIN_ICON_SIZE;

            if (SyncmaticaBridge.isSyncPath(entry.filePath())) {
                drawPinIcon(ctx, SYNC_LOGO_TEXTURE, pinX, pinY);
            } else {
                Identifier pinTexture;
                if (entry.pinned) {
                    pinTexture = pinHovered ? PIN_HOVERED_FAVORITE : PIN_FAVORITE;
                } else {
                    pinTexture = pinHovered ? PIN_HOVERED_EMPTY : PIN_EMPTY;
                }
                drawPinIcon(ctx, pinTexture, pinX, pinY);

                // 聚焦外框：悬停时叠加显示
                if (pinHovered) {
                    drawPinIcon(ctx, PIN_FOCUSED, pinX, pinY);
                }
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
            ctx.drawString(this.font, displayName, 34, rowY + 5, 0xFFFFFFFF);
            // 被折叠时悬停显示完整名称
            if (truncated && mouseX >= 34 && mouseX <= 34 + this.font.width(displayName)
                    && mouseY >= rowY && mouseY < rowY + ROW_HEIGHT) {
                drawTooltipBox(ctx, entry.name(), mouseX, mouseY);
            }
        }

        if (display.size() > visibleRows) {
            int listBottom = LIST_TOP + visibleRows * ROW_HEIGHT;
            String scrollInfo = (scrollOffset + 1) + "-" +
                    Math.min(scrollOffset + visibleRows, display.size()) + " / " + display.size();
            drawCenteredText(ctx, scrollInfo, this.width / 2, listBottom + 5, 0xFFFFFFFF);

            // 滚动条
            int scrollbarX = this.width - 6;
            int scrollbarWidth = 3;
            int listHeight = listBottom - LIST_TOP;
            // 轨道
            ctx.fill(scrollbarX, LIST_TOP, scrollbarX + scrollbarWidth, listBottom, 0x30FFFFFF);
            // 滑块
            float ratio = (float) visibleRows / display.size();
            int thumbHeight = Math.max(6, (int)(listHeight * ratio));
            int maxScroll = Math.max(1, display.size() - visibleRows);
            int thumbY = LIST_TOP + (int)((listHeight - thumbHeight) * (float) scrollOffset / maxScroll);
            ctx.fill(scrollbarX, thumbY, scrollbarX + scrollbarWidth, thumbY + thumbHeight, 0x80FFFFFF);
        }
    }

    /** 绘制"从投影同步"按钮的悬停提示（未安装 Syncmatica 时不显示第二行） */
    private void drawSyncTooltip(GuiContext ctx, int mouseX, int mouseY) {
        if (mouseX >= syncBtnX && mouseX <= syncBtnX + syncBtnW &&
                mouseY >= syncBtnY && mouseY <= syncBtnY + syncBtnH) {
            String tip = I18n.tr("litematlist.tooltip.sync_from_projection");
            if (SyncmaticaBridge.isModLoaded()) {
                tip = tip + "\n" + I18n.tr("litematlist.tooltip.sync_shift_syncmatica");
            }
            String[] lines = tip.split("\n");
            int tipW = 8;
            for (String line : lines) {
                tipW = Math.max(tipW, this.font.width(line) + 8);
            }
            int tipH = lines.length * 12 + 4;
            int tipX = mouseX + 12;
            int tipY = mouseY - 20 - (lines.length - 1) * 12;
            if (tipX + tipW > this.width) tipX = this.width - tipW - 4;
            if (tipY < 4) tipY = mouseY + 16;

            ctx.fill(tipX, tipY, tipX + tipW, tipY + tipH, 0xCC000000);
            ctx.fill(tipX + 1, tipY + 1, tipX + tipW - 1, tipY + tipH - 1, 0xCC333333);
            int lineY = tipY + 4;
            for (String line : lines) {
                ctx.drawString(this.font, line, tipX + 4, lineY, 0xFFFFFFFF);
                lineY += 12;
            }
        }
    }

    /** 绘制"导入列表文件"按钮的悬停提示 */
    private void drawImportBtnTooltip(GuiContext ctx, int mouseX, int mouseY) {
        if (mouseX >= importBtnX && mouseX <= importBtnX + importBtnW &&
                mouseY >= importBtnY && mouseY <= importBtnY + importBtnH) {
            drawTooltipBox(ctx, I18n.tr("litematlist.tooltip.import_list_file"), mouseX, mouseY);
        }
    }

    /** 绘制"添加材料列表"按钮的悬停提示 */
    private void drawAddBtnTooltip(GuiContext ctx, int mouseX, int mouseY) {
        if (mouseX >= addBtnX && mouseX <= addBtnX + addBtnW &&
                mouseY >= addBtnY && mouseY <= addBtnY + addBtnH) {
            drawTooltipBox(ctx, I18n.tr("litematlist.tooltip.add_material_list"), mouseX, mouseY);
        }
    }

    /** 绘制"预览原理图"按钮的悬停提示 */
    private void drawPreviewTooltip(GuiContext ctx, int mouseX, int mouseY) {
        for (PreviewBtnInfo info : previewBtnInfos) {
            if (mouseX >= info.x && mouseX <= info.x + info.w &&
                    mouseY >= info.y && mouseY <= info.y + info.h) {
                drawTooltipBox(ctx, I18n.tr("litematlist.tooltip.fullscreen_preview") + " (ESC)", mouseX, mouseY);
                return;
            }
        }
    }

    /** 绘制被禁用的「预览原理图」按钮的悬停提示（未安装 SchematicPreview 时） */
    private void drawPreviewDisabledTooltip(GuiContext ctx, int mouseX, int mouseY) {
        for (PreviewBtnInfo info : previewBtnInfos) {
            if (info.disabled && mouseX >= info.x && mouseX <= info.x + info.w &&
                    mouseY >= info.y && mouseY <= info.y + info.h) {
                drawTooltipBox(ctx, I18n.tr("litematlist.tooltip.no_schematic_preview"), mouseX, mouseY);
                return;
            }
        }
    }

    /** 绘制置顶图标的悬停提示 */
    private void drawPinTooltip(GuiContext ctx, int mouseX, int mouseY) {
        List<LoadedEntry> display = getDisplayEntries();
        int row = getRowAtY(mouseY);
        if (row >= 0 && row < display.size() && isInPinArea(mouseX)) {
            LoadedEntry entry = display.get(row);
            if (entry.isProject) return;
            if (SyncmaticaBridge.isSyncPath(entry.filePath())) return; // 认领材料条目不参与置顶
            String tip = entry.pinned ? I18n.tr("litematlist.tooltip.unpin") : I18n.tr("litematlist.tooltip.pin");
            drawTooltipBox(ctx, tip, mouseX, mouseY);
        }
    }

    /** 绘制已上传条目的红色背景（整行，在按钮层下方） */
    private void drawUploadedRedBackgrounds(GuiContext ctx) {
        int visibleRows = this.getVisibleRows();
        List<LoadedEntry> display = getDisplayEntries();
        int maxIdx = Math.min(display.size(), scrollOffset + visibleRows);
        for (int i = scrollOffset; i < maxIdx; i++) {
            if (i >= display.size()) break;
            LoadedEntry entry = display.get(i);
            int rowY = LIST_TOP + (i - scrollOffset) * ROW_HEIGHT;
            if (entry.uploaded) {
                ctx.fill(10, rowY, this.width - 10, rowY + ROW_HEIGHT, 0xFFAB0508);
            }
        }
    }

    private void drawTooltipBox(GuiContext ctx, String tip, int mouseX, int mouseY) {
        int tipW = this.font.width(tip) + 8;
        int tipH = 16;
        int tipX = mouseX + 12;
        int tipY = mouseY - 20;
        if (tipX + tipW > this.width) tipX = this.width - tipW - 4;
        if (tipY < 4) tipY = mouseY + 16;

        ctx.fill(tipX, tipY, tipX + tipW, tipY + tipH, 0xCC000000);
        ctx.fill(tipX + 1, tipY + 1, tipX + tipW - 1, tipY + tipH - 1, 0xCC333333);
        ctx.drawString(this.font, tip, tipX + 4, tipY + 4, 0xFFFFFFFF);
    }

    private void drawCenteredText(GuiContext ctx, String text, int centerX, int y, int color) {
        int width = this.font.width(text);
        ctx.drawString(this.font, text, centerX - width / 2, y, color);
    }

    private void drawPinIcon(GuiContext ctx, Identifier textureId, int x, int y) {
        Pair<GpuTextureView, GpuSampler> pair = ctx.bindTexture(textureId);
        if (pair == null) return;
        TextureSetup texSetup = TextureSetup.singleTexture(pair.getLeft(), pair.getRight());
        BlitRenderState blit = new BlitRenderState(
                RenderPipelines.GUI_TEXTURED,
                texSetup,
                new Matrix3x2f(),
                x, y, x + PIN_ICON_SIZE, y + PIN_ICON_SIZE,
                0.0f, 1.0f, 0.0f, 1.0f,
                0xFFFFFFFF,
                null
        );
        ctx.addSimpleElementToCurrentLayer(blit);
    }

    private void drawTextureIcon(GuiContext ctx, Identifier textureId, int x, int y, int w, int h) {
        Pair<GpuTextureView, GpuSampler> pair = ctx.bindTexture(textureId);
        if (pair == null) return;
        TextureSetup texSetup = TextureSetup.singleTexture(pair.getLeft(), pair.getRight());
        BlitRenderState blit = new BlitRenderState(
                RenderPipelines.GUI_TEXTURED,
                texSetup,
                new Matrix3x2f(),
                x, y, x + w, y + h,
                0.0f, 1.0f, 0.0f, 1.0f,
                0xFFFFFFFF,
                null
        );
        ctx.addSimpleElementToCurrentLayer(blit);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int visibleRows = this.getVisibleRows();
        List<LoadedEntry> display = getDisplayEntries();
        if (mouseY >= LIST_TOP && mouseY <= LIST_TOP + visibleRows * ROW_HEIGHT) {
            scrollOffset = Math.max(0, scrollOffset - (int) verticalAmount);
            int maxOffset = Math.max(0, display.size() - visibleRows);
            scrollOffset = Math.min(scrollOffset, maxOffset);
            initGui();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    public static class LoadedEntry {
        private final String name;
        private final Path filePath;
        private final boolean fromLitematica;
        boolean pinned;
        public String projectId; // 所属项目ID（null=根列表）
        public boolean isProject;
        public boolean manualList; // 是否为项目文件夹
        String hotkey; // 快捷打开此材料列表的快捷键（存储 GLFW 键码字符串，""=未设置）
        boolean uploaded; // 是否已上传到「上传区域」（不持久化，切换世界后重置）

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

        public String name() { return name; }
        public Path filePath() { return filePath; }
        public boolean fromLitematica() { return fromLitematica; }
        public String hotkey() { return hotkey; }
        public boolean uploaded() { return uploaded; }
        public boolean isProject() { return isProject; }
        public boolean isManualList() { return manualList; }
    }

    public static boolean isTxtEntry(LoadedEntry entry) {
        return entry.filePath != null && entry.filePath.getFileName().toString().toLowerCase().endsWith(".txt");
    }

    public static boolean isJsonEntry(LoadedEntry entry) {
        return entry.filePath != null && entry.filePath.getFileName().toString().toLowerCase().endsWith(".json");
    }

    public static boolean isCsvEntry(LoadedEntry entry) {
        return entry.filePath != null && entry.filePath.getFileName().toString().toLowerCase().endsWith(".csv");
    }

    /** 检查条目是否已上传至 PlayerControl++ */
    private static boolean isPcpUploaded(LoadedEntry entry) {
        if (MaterialDataStore.playerControlPlusUploaded == null) return false;
        String p = entry.filePath() != null ? entry.filePath().toString() : entry.name();
        return p.equals(MaterialDataStore.playerControlPlusUploaded);
    }

    /** 获取已加载条目列表（供持久化使用） */
    public static List<LoadedEntry> getLoadedEntries() {
        return new ArrayList<>(loadedEntries);
    }

    /** 清空所有已加载条目（世界切换时使用） */
    public static void clearLoadedEntries() {
        loadedEntries.clear();
    }

    /** 内部添加条目（供持久化加载使用），返回创建的条目或已存在的条目 */
    public static LoadedEntry addEntryInternal(String name, Path filePath, boolean fromLitematica, boolean pinned) {
        return addEntryInternal(name, filePath, fromLitematica, pinned, false, false);
    }

    public static LoadedEntry addEntryInternal(String name, Path filePath, boolean fromLitematica,
                                               boolean pinned, boolean isProject, boolean manualList) {
        for (LoadedEntry e : loadedEntries) {
            if (filePath == null) {
                if (e.filePath == null && e.name().equals(name)
                        && e.isProject == isProject && e.manualList == manualList) return e;
            } else if (e.filePath != null && e.filePath.equals(filePath)) {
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
            com.litematlist.stocking.StockingManager.onListRemoved(entry.filePath());
        } else if (entry.manualList) {
            MaterialDataStore.removeManualMaterials("manual:" + entry.name());
        }
        MaterialDataStore.savePersistence();
    }

    /** 重命名条目 */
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
            com.litematlist.stocking.StockingManager.onProjectRenamed(oldName, newName);
        }
        MaterialDataStore.savePersistence();
        LitematListMod.LOGGER.info("[MaterialListScreen] 重命名: '{}' -> '{}'", oldName, newName);
    }

    // ==================== 项目操作 ====================

    /** 本地文件在浏览器中被重命名后，同步主界面条目的显示名与路径 */
    public static void onLocalFileRenamed(Path oldPath, Path newPath) {
        String newName = PathStorage.baseName(newPath.getFileName().toString());
        boolean changed = false;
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
                changed = true;
            }
        }
        MaterialPathMigration.onPathRenamed(oldPath, newPath);
        if (changed) {
            MaterialDataStore.savePersistence();
        }
    }

    /** 修改指定条目的文件路径（填充后另存时使用） */
    public static void updateEntryPath(Path oldPath, Path newPath) {
        boolean changed = false;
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
                changed = true;
            }
        }
        MaterialPathMigration.onPathRenamed(oldPath, newPath);
        if (changed) {
            MaterialDataStore.savePersistence();
        }
    }


    /** 创建项目文件夹 */
    public static void createProject(String name) {
        LoadedEntry project = new LoadedEntry(name, null, false);
        project.isProject = true;
        project.pinned = true; // 始终置顶
        project.projectId = null;
        loadedEntries.add(project);
        MaterialDataStore.savePersistence();
        LitematListMod.LOGGER.info("[MaterialListScreen] 创建项目: {}", name);
    }

    /** 获取所有项目列表 */
    public static void createManualList(String name) {
        LoadedEntry entry = new LoadedEntry(name, null, false);
        entry.manualList = true;
        entry.projectId = null;
        loadedEntries.add(entry);
        MaterialDataStore.savePersistence();
        LitematListMod.LOGGER.info("[MaterialListScreen] Created manual material list: {}", name);
    }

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

    /** 获取项目内的所有条目 */
    public static List<LoadedEntry> getProjectEntries(String projectId) {
        List<LoadedEntry> entries = new ArrayList<>();
        for (LoadedEntry e : loadedEntries) {
            if (projectId.equals(e.projectId) && !e.isProject) entries.add(e);
        }
        return entries;
    }

    // ==================== 上传区域 ====================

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
            com.litematlist.MaterialListInjector.injectFromProject(entry);
        } else {
            com.litematlist.MaterialListInjector.injectFromEntry(entry);
        }
        // 同步注入状态，防止 injectIfNeeded 立即重复注入
        com.litematlist.MaterialListInjector.markInjected(entry);
        // 刷新 HUD 显示
        MaterialListHudRenderer.refreshHud();
    }

    /** 撤出「上传区域」中的条目 */
    public static void clearUploadedEntry() {
        for (LoadedEntry e : loadedEntries) {
            e.uploaded = false;
        }
        com.litematlist.MaterialListInjector.clearInjection();
        // 立刻通知 HUD：撤出后 HUD 同步为空表。
        // 必须用 forceRefreshHud（先清零 lastRefreshTime 再刷新），否则会被普通刷新的 200ms 冷却吞掉；
        // 主循环只在 hudItems 为空时才自动重建，若不在此处主动刷新，已撤出的旧材料会一直留在 HUD 上。
        com.litematlist.gui.MaterialListHudRenderer.forceRefreshHud();
    }

    /** 将条目移动到项目中 */
    public static void moveToProject(int index, String projectId) {
        if (index < 0 || index >= loadedEntries.size()) return;
        LoadedEntry entry = loadedEntries.get(index);
        entry.projectId = projectId;
        MaterialDataStore.savePersistence();
        LitematListMod.LOGGER.info("[MaterialListScreen] 移动 '{}' 到项目 '{}'", entry.name(), projectId);
    }

    /** 将条目从项目中移出 */
    public static void moveOutOfProject(int index) {
        if (index < 0 || index >= loadedEntries.size()) return;
        LoadedEntry entry = loadedEntries.get(index);
        entry.projectId = null;
        MaterialDataStore.savePersistence();
        LitematListMod.LOGGER.info("[MaterialListScreen] 移出 '{}' 从项目", entry.name());
    }

    /** 删除项目及其所有子项 */
    private void deleteProject(int index) {
        if (index < 0 || index >= loadedEntries.size()) return;
        LoadedEntry project = loadedEntries.get(index);
        if (!project.isProject) return;

        com.litematlist.stocking.StockingManager.onProjectRemoved(project.name(), getProjectEntries(project.name()));
        MaterialDataStore.removeManualMaterials("project:" + project.name());
        for (LoadedEntry child : getProjectEntries(project.name())) {
            if (child.manualList) {
                MaterialDataStore.removeManualMaterials("manual:" + child.name());
            }
        }
        // 删除所有子项
        loadedEntries.removeIf(e -> project.name().equals(e.projectId));
        // 删除项目本身（重新查找位置，因为子条目移除后索引可能已变化）
        for (int i = 0; i < loadedEntries.size(); i++) {
            if (loadedEntries.get(i).isProject && loadedEntries.get(i).name().equals(project.name())) {
                loadedEntries.remove(i);
                break;
            }
        }
        MaterialDataStore.savePersistence();
        LitematListMod.LOGGER.info("[MaterialListScreen] 删除项目: {}", project.name());
    }
}
//#else
package com.litematlist.gui;

import com.litematlist.LitematicaBridge;
import com.litematlist.LitematListMod;
import com.litematlist.I18n;
import com.litematlist.SchematicPreviewHelper;
import com.litematlist.MaterialListImporter;
import com.litematlist.SyncmaticaBridge;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.input.MouseButtonEvent;
//#if MC == 260400
import net.minecraft.client.gui.GuiPipeline;
//#else
import net.minecraft.client.renderer.RenderPipelines;
//#endif
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.resources.Identifier;
import fi.dy.masa.malilib.render.GuiContext;
import org.apache.commons.lang3.tuple.Pair;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.renderpearl.api.textures.GpuSampler;
import org.joml.Matrix3x2f;

import java.nio.file.Path;
import java.util.*;

public class MaterialListScreen extends GuiBase {

    private static final List<LoadedEntry> loadedEntries = new ArrayList<>();
    private static String lastKnownWorldId = null;  // 防御性检测：跨存档时自动清理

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

    // ---- 错误提示 ----
    private static String errorMessage = null;
    private static long errorMessageTime = 0;

    /** 设置错误提示，2 秒后自动消失 */
    public static void setError(String msg) {
        errorMessage = msg;
        errorMessageTime = System.currentTimeMillis();
    }

    // ---- 置顶图标纹理 ----
    private static final Identifier PIN_EMPTY = Identifier.fromNamespaceAndPath("litematlist", "textures/gui/pin/empty.png");
    private static final Identifier PIN_FAVORITE = Identifier.fromNamespaceAndPath("litematlist", "textures/gui/pin/favorite.png");
    private static final Identifier PIN_HOVERED_EMPTY = Identifier.fromNamespaceAndPath("litematlist", "textures/gui/pin/hovered_empty.png");
    private static final Identifier PIN_HOVERED_FAVORITE = Identifier.fromNamespaceAndPath("litematlist", "textures/gui/pin/hovered_favorite.png");
    private static final Identifier PIN_FOCUSED = Identifier.fromNamespaceAndPath("litematlist", "textures/gui/pin/focused_outline.png");
    private static final Identifier FOLDER_ICON = Identifier.fromNamespaceAndPath("litematlist", "textures/gui/folder.png");
    private static final Identifier SYNC_LOGO_TEXTURE = Identifier.fromNamespaceAndPath("litematlist", "textures/gui/syncmatica_logo.png");

    // ---- 排序 ----
    private enum SortMode { NONE, NAME_ASC, NAME_DESC }
    private SortMode sortMode = SortMode.NONE;

    // ---- 拖拽 ----
    private int draggedIndex = -1;
    private int dragStartY = 0;
    private boolean isDragging = false;

    // ---- "从投影同步"按钮位置（用于 tooltip） ----
    private int syncBtnX, syncBtnY, syncBtnW, syncBtnH;

    // ---- "导入列表文件"和"添加材料列表"按钮位置（用于 tooltip） ----
    private int importBtnX, importBtnY, importBtnW, importBtnH;
    private int addBtnX, addBtnY, addBtnW, addBtnH;

    // ---- 预览按钮位置列表（用于 tooltip） ----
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

        // "新建项目材料列表[+]" 按钮 —— 放在表头右侧
        String newProjLabel = I18n.tr("litematlist.button.new_project");
        int newProjW = this.font.width(newProjLabel) + 16;
        ButtonGeneric newProjBtn = new ButtonGeneric(34 + getHeaderTextWidth() + 16, HEADER_TOP, newProjW, HEADER_HEIGHT, newProjLabel);
        newProjBtn.setRenderDefaultBackground(true);
        this.addButton(newProjBtn, (IButtonActionListener) (b, mb) ->
                Minecraft.getInstance().setScreenAndShow(new NewEntryScreen(this)));

        int buttonY = this.height - 38;
        int btnW = 80;
        int gap = 5;
        int totalBtnW = 5 * btnW + 4 * gap; // 5 个按钮 + 4 个间隔
        int startX = (this.width - totalBtnW) / 2;

        // 导入列表文件
        importBtnX = startX;
        importBtnY = buttonY;
        importBtnW = btnW;
        importBtnH = 20;
        ButtonGeneric importBtn = new ButtonGeneric(importBtnX, importBtnY, importBtnW, importBtnH, I18n.tr("litematlist.button.import_list_file"));
        importBtn.setRenderDefaultBackground(true);
        this.addButton(importBtn, (IButtonActionListener) (b, mb) -> {
            LitematListMod.LOGGER.info("[MaterialListScreen] 点击「导入列表文件」");
            Minecraft.getInstance().setScreenAndShow(new TxtBrowserScreen(this));
        });

        // 添加材料列表
        addBtnX = startX + btnW + gap;
        addBtnY = buttonY;
        addBtnW = btnW;
        addBtnH = 20;
        ButtonGeneric addBtn = new ButtonGeneric(addBtnX, addBtnY, addBtnW, addBtnH, I18n.tr("litematlist.button.add_material_list"));
        addBtn.setRenderDefaultBackground(true);
        this.addButton(addBtn, (IButtonActionListener) (b, mb) -> {
            LitematListMod.LOGGER.info("[MaterialListScreen] 点击「添加材料列表」");
            Minecraft.getInstance().setScreenAndShow(new SchematicBrowserScreen(this));
        });

        // 从投影同步（记录按钮位置用于 tooltip 渲染）
        syncBtnX = startX + 2 * (btnW + gap);
        syncBtnY = buttonY;
        syncBtnW = btnW;
        syncBtnH = 20;
        ButtonGeneric syncBtn = new ButtonGeneric(syncBtnX, syncBtnY, syncBtnW, syncBtnH, I18n.tr("litematlist.button.sync_from_projection"));
        syncBtn.setRenderDefaultBackground(true);
        this.addButton(syncBtn, (IButtonActionListener) (b, mb) -> {
            LitematListMod.LOGGER.info("[MaterialListScreen] 点击「从投影同步」");
            if (SyncmaticaBridge.isModLoaded() && isShiftKeyDown()) {
                // shift+点击：从 Syncmatica 同步已认领的材料
                syncFromSyncmatica();
            } else {
                syncFromLitematica();
            }
            this.scrollOffset = 0;
            initGui();
        });

        // 关闭
        ButtonGeneric closeBtn = new ButtonGeneric(startX + 3 * (btnW + gap), buttonY, btnW, 20, I18n.tr("litematlist.button.close"));
        closeBtn.setRenderDefaultBackground(true);
        this.addButton(closeBtn, (IButtonActionListener) (b, mb) -> {
            LitematListMod.LOGGER.info("[MaterialListScreen] 点击「关闭」");
            closeGui(true);
        });

        // 配置
        ButtonGeneric configBtn = new ButtonGeneric(startX + 4 * (btnW + gap), buttonY, btnW, 20, I18n.tr("litematlist.button.config"));
        configBtn.setRenderDefaultBackground(true);
        this.addButton(configBtn, (IButtonActionListener) (b, mb) -> {
            LitematListMod.LOGGER.info("[MaterialListScreen] 点击「配置」");
            Minecraft.getInstance().setScreenAndShow(new GuiConfigs());
        });

        // 「上传区域」按钮（主页面右上角，作者署名下方；在右侧）
        {
            String uploadLabel = I18n.tr("litematlist.button.upload_area");
            int uploadW = this.font.width(uploadLabel) + 16;
            int uploadAreaBtnX = this.width - uploadW - 10;
            int uploadAreaBtnY = 26;
            ButtonGeneric uploadAreaBtn = new ButtonGeneric(uploadAreaBtnX, uploadAreaBtnY, uploadW, 20, uploadLabel);
            uploadAreaBtn.setRenderDefaultBackground(true);
            this.addButton(uploadAreaBtn, (IButtonActionListener) (b, mb) -> {
                LitematListMod.LOGGER.info("[MaterialListScreen] 点击「上传区域」");
                Minecraft.getInstance().setScreenAndShow(new UploadAreaScreen(MaterialListScreen.this));
            });
            // HUD界面设置按钮（上传区域左侧）
            String hudConfigLabel = I18n.tr("litematlist.button.hud_config");
            int hudConfigW = this.font.width(hudConfigLabel) + 16;
            // 备货区域按钮：位于「HUD界面设置」与「上传区域」之间
            String stockingLabel = I18n.tr("litematlist.button.stocking_area");
            int stockingW = this.font.width(stockingLabel) + 16;
            int stockingX = this.width - uploadW - 10 - 8 - stockingW;
            ButtonGeneric stockingBtn = new ButtonGeneric(stockingX, 26, stockingW, 20, stockingLabel);
            stockingBtn.setRenderDefaultBackground(true);
            this.addButton(stockingBtn, (IButtonActionListener) (b, mb) -> {
                LitematListMod.LOGGER.info("[MaterialListScreen] 点击「备货区域」");
                Minecraft.getInstance().setScreenAndShow(new StockingAreaScreen(MaterialListScreen.this));
            });
            ButtonGeneric hudConfigBtn = new ButtonGeneric(stockingX - hudConfigW - 8, 26, hudConfigW, 20, hudConfigLabel);
            hudConfigBtn.setRenderDefaultBackground(true);
            this.addButton(hudConfigBtn, (IButtonActionListener) (b, mb) -> {
                LitematListMod.LOGGER.info("[MaterialListScreen] 点击「HUD界面设置」");
                Minecraft.getInstance().setScreenAndShow(new HudConfigScreen(this));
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
        LitematListMod.LOGGER.info("[MaterialListScreen] createRowButtons: previewAvailable={}, entries={}, scrollOffset={}, visibleRows={}",
                previewAvailable, loadedEntries.size(), scrollOffset, visibleRows);

        previewBtnInfos.clear();

        for (int i = scrollOffset; i < maxIdx; i++) {
            LoadedEntry entry = display.get(i);
            int rowY = LIST_TOP + (i - scrollOffset) * ROW_HEIGHT;
            final int rowIdx = loadedEntries.indexOf(entry);

            if (entry.isProject) {
                // 项目文件夹：6个按钮 [打开] [重命名] [原材料] [查看总材料列表] [设置] [删除]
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

                ButtonGeneric openBtn = new ButtonGeneric(openX, rowY + 1, openBtnW, 20, I18n.tr("litematlist.button.open"));
                openBtn.setRenderDefaultBackground(true);
                final String projectId = entry.name();
                this.addButton(openBtn, (IButtonActionListener) (b, mb) -> {
                    List<LoadedEntry> children = getProjectEntries(projectId);
                    Minecraft.getInstance().setScreenAndShow(new ProjectScreen(this, projectId, children));
                });

                ButtonGeneric renameBtn = new ButtonGeneric(renameX, rowY + 1, btnW, 20, I18n.tr("litematlist.button.rename"));
                renameBtn.setRenderDefaultBackground(true);
                if (locked) renameBtn.setEnabled(false);
                final int idx = rowIdx;
                this.addButton(renameBtn, (IButtonActionListener) (b, mb) ->
                        Minecraft.getInstance().setScreenAndShow(new RenameScreen(this, idx, entry.name())));

                ButtonGeneric rawMaterialsBtn = new ButtonGeneric(rawMaterialsX, rowY + 1, rawMaterialsW, 20, I18n.tr("litematlist.button.raw_materials"));
                rawMaterialsBtn.setRenderDefaultBackground(true);
                this.addButton(rawMaterialsBtn, (IButtonActionListener) (b, mb) -> {
                    List<LoadedEntry> children = getProjectEntries(projectId);
                    Minecraft.getInstance().setScreenAndShow(new RawMaterialScreen(this, projectId, null));
                });

                ButtonGeneric viewTotalBtn = new ButtonGeneric(viewTotalX, rowY + 1, viewTotalW, 20, I18n.tr("litematlist.button.view_total_material"));
                viewTotalBtn.setRenderDefaultBackground(true);
                this.addButton(viewTotalBtn, (IButtonActionListener) (b, mb) -> {
                    List<LoadedEntry> children = getProjectEntries(projectId);
                    Minecraft.getInstance().setScreenAndShow(new ProjectSummaryScreen(this, projectId, children));
                });

                ButtonGeneric settingsBtn = new ButtonGeneric(settingsX, rowY + 1, settingsBtnW, 20, I18n.tr("litematlist.button.settings"));
                settingsBtn.setRenderDefaultBackground(true);
                this.addButton(settingsBtn, (IButtonActionListener) (b, mb) ->
                        Minecraft.getInstance().setScreenAndShow(new MaterialConfigScreen(this, entry)));

                ButtonGeneric deleteBtn = new ButtonGeneric(deleteX, rowY + 1, deleteBtnW, 20, I18n.tr("litematlist.button.delete"));
                deleteBtn.setRenderDefaultBackground(true);
                if (locked) deleteBtn.setEnabled(false);
                final int idx2 = rowIdx;
                final String projName = entry.name();
                this.addButton(deleteBtn, (IButtonActionListener) (b, mb) -> {
                    Minecraft.getInstance().setScreenAndShow(new ConfirmScreen(
                            MaterialListScreen.this,
                            I18n.tr("litematlist.warn.delete_project_title"),
                            I18n.tr("litematlist.warn.delete_project", projName),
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
                int viewX = removeX - viewBtnW - gap;
                int renameX = viewX - renameW - gap;
                int addToProjX = renameX - addToProjW - gap;

                ButtonGeneric addToProjBtn = new ButtonGeneric(addToProjX, rowY + 1, addToProjW, 20, I18n.tr("litematlist.button.add_to_project"));
                addToProjBtn.setRenderDefaultBackground(true);
                if (locked) addToProjBtn.setEnabled(false);
                final int moveIdx = rowIdx;
                this.addButton(addToProjBtn, (IButtonActionListener) (b, mb) -> {
                    List<LoadedEntry> projects = getProjectList();
                    if (projects.isEmpty()) return;
                    Minecraft.getInstance().setScreenAndShow(new ProjectSelectScreen(this, moveIdx, projects));
                });

                ButtonGeneric renameBtn = new ButtonGeneric(renameX, rowY + 1, renameW, 20, I18n.tr("litematlist.button.rename"));
                renameBtn.setRenderDefaultBackground(true);
                if (locked) renameBtn.setEnabled(false);
                final int renameIdx = rowIdx;
                this.addButton(renameBtn, (IButtonActionListener) (b, mb) ->
                        Minecraft.getInstance().setScreenAndShow(new RenameScreen(this, renameIdx, entry.name())));

                ButtonGeneric viewBtn = new ButtonGeneric(viewX, rowY + 1, viewBtnW, 20, I18n.tr("litematlist.button.view_material_list"));
                viewBtn.setRenderDefaultBackground(true);
                this.addButton(viewBtn, (IButtonActionListener) (b, mb) ->
                        Minecraft.getInstance().setScreenAndShow(new MaterialDetailScreen(this, entry.name(), entry.filePath())));

                ButtonGeneric removeBtn = new ButtonGeneric(removeX, rowY + 1, removeBtnW, 20, I18n.tr("litematlist.button.remove"));
                removeBtn.setRenderDefaultBackground(true);
                if (locked || isPcpUploaded(entry)) removeBtn.setEnabled(false);
                final int removeIdx = rowIdx;
                this.addButton(removeBtn, (IButtonActionListener) (b, mb) -> {
                    removeEntry(removeIdx);
                    scrollOffset = Math.min(scrollOffset, Math.max(0, loadedEntries.size() - getVisibleRows()));
                    initGui();
                });
                continue;
            }

            if (SyncmaticaBridge.isSyncPath(entry.filePath())) {
                // Syncmatica 认领材料条目：仅 4 个按钮 [原材料] [查看材料列表] [设置] [移除]
                int rawMaterialsW = buttonWidth(I18n.tr("litematlist.button.raw_materials"));
                int viewBtnW = buttonWidth(I18n.tr("litematlist.button.view_material_list"));
                int settingsBtnW = buttonWidth(I18n.tr("litematlist.button.settings"));
                int removeBtnW = buttonWidth(I18n.tr("litematlist.button.remove"));
                int gap = 2;
                int removeX = this.width - 12 - removeBtnW;
                int settingsX = removeX - settingsBtnW - gap;
                int viewX = settingsX - viewBtnW - gap;
                int rawMaterialsX = viewX - rawMaterialsW - gap;

                ButtonGeneric rawMaterialsBtn = new ButtonGeneric(rawMaterialsX, rowY + 1, rawMaterialsW, 20, I18n.tr("litematlist.button.raw_materials"));
                rawMaterialsBtn.setRenderDefaultBackground(true);
                this.addButton(rawMaterialsBtn, (IButtonActionListener) (b, mb) ->
                        Minecraft.getInstance().setScreenAndShow(new RawMaterialScreen(this, entry.name(), entry.filePath())));

                ButtonGeneric viewBtn = new ButtonGeneric(viewX, rowY + 1, viewBtnW, 20, I18n.tr("litematlist.button.view_material_list"));
                viewBtn.setRenderDefaultBackground(true);
                this.addButton(viewBtn, (IButtonActionListener) (b, mb) ->
                        Minecraft.getInstance().setScreenAndShow(new MaterialDetailScreen(this, entry.name(), entry.filePath())));

                ButtonGeneric settingsBtn = new ButtonGeneric(settingsX, rowY + 1, settingsBtnW, 20, I18n.tr("litematlist.button.settings"));
                settingsBtn.setRenderDefaultBackground(true);
                this.addButton(settingsBtn, (IButtonActionListener) (b, mb) ->
                        Minecraft.getInstance().setScreenAndShow(new MaterialConfigScreen(this, entry)));

                ButtonGeneric removeBtn = new ButtonGeneric(removeX, rowY + 1, removeBtnW, 20, I18n.tr("litematlist.button.remove"));
                removeBtn.setRenderDefaultBackground(true);
                final int syncRemoveIdx = rowIdx;
                this.addButton(removeBtn, (IButtonActionListener) (b, mb) -> {
                    removeEntry(syncRemoveIdx);
                    scrollOffset = Math.min(scrollOffset, Math.max(0, loadedEntries.size() - getVisibleRows()));
                    initGui();
                });
                continue;
            }

            int addToProjW = buttonWidth(I18n.tr("litematlist.button.add_to_project"));
            int previewBtnW = Math.max(buttonWidth(I18n.tr("litematlist.button.preview_schematic")),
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

            // 添加至项目按钮（上传后禁用）
            ButtonGeneric addToProjBtn = new ButtonGeneric(addToProjX, rowY + 1, addToProjW, 20, I18n.tr("litematlist.button.add_to_project"));
            addToProjBtn.setRenderDefaultBackground(true);
            if (locked) addToProjBtn.setEnabled(false);
            final int moveIdx = rowIdx;
            this.addButton(addToProjBtn, (IButtonActionListener) (b, mb) -> {
                List<LoadedEntry> projects = getProjectList();
                if (projects.isEmpty()) return;
                Minecraft.getInstance().setScreenAndShow(new ProjectSelectScreen(this, moveIdx, projects));
            });

            if (!SyncmaticaBridge.isSyncPath(entry.filePath())
                    && !isTxtEntry(entry) && !isJsonEntry(entry) && !isCsvEntry(entry)) {
                ButtonGeneric previewBtn = new ButtonGeneric(previewX, rowY + 1, previewBtnW, 20, I18n.tr("litematlist.button.preview_schematic"));
                previewBtn.setRenderDefaultBackground(true);
                if (!previewAvailable) {
                    previewBtn.setEnabled(false);
                }
                this.addButton(previewBtn, (IButtonActionListener) (b, mb) -> {
                    LitematListMod.LOGGER.info("[MaterialListScreen] 点击「预览原理图」: name={}, path={}", entry.name(), entry.filePath());
                    SchematicPreviewHelper.openFullscreenPreview(this, entry.filePath(), entry.fromLitematica());
                });
                previewBtnInfos.add(new PreviewBtnInfo(previewX, rowY + 1, previewBtnW, 20, !previewAvailable));
            } else if (isTxtEntry(entry) || isJsonEntry(entry) || isCsvEntry(entry)) {
                ButtonGeneric renameBtn = new ButtonGeneric(previewX, rowY + 1, previewBtnW, 20, I18n.tr("litematlist.button.rename"));
                renameBtn.setRenderDefaultBackground(true);
                if (locked) renameBtn.setEnabled(false);
                final int renameIdx = rowIdx;
                this.addButton(renameBtn, (IButtonActionListener) (b, mb) -> {
                    Minecraft.getInstance().setScreenAndShow(new RenameScreen(this, renameIdx, entry.name()));
                });
            }

            ButtonGeneric rawMaterialsBtn = new ButtonGeneric(rawMaterialsX, rowY + 1, rawMaterialsW, 20, I18n.tr("litematlist.button.raw_materials"));
            rawMaterialsBtn.setRenderDefaultBackground(true);
            this.addButton(rawMaterialsBtn, (IButtonActionListener) (b, mb) -> {
                Minecraft.getInstance().setScreenAndShow(new RawMaterialScreen(this, entry.name(), entry.filePath()));
            });

            ButtonGeneric viewBtn = new ButtonGeneric(viewX, rowY + 1, viewBtnW, 20, I18n.tr("litematlist.button.view_material_list"));
            viewBtn.setRenderDefaultBackground(true);
            final int viewIdx = rowIdx;
            this.addButton(viewBtn, (IButtonActionListener) (b, mb) -> {
                Minecraft.getInstance().setScreenAndShow(new MaterialDetailScreen(this, entry.name(), entry.filePath()));
            });

            ButtonGeneric settingsBtn = new ButtonGeneric(settingsX, rowY + 1, settingsBtnW, 20, I18n.tr("litematlist.button.settings"));
            settingsBtn.setRenderDefaultBackground(true);
            this.addButton(settingsBtn, (IButtonActionListener) (b, mb) ->
                    Minecraft.getInstance().setScreenAndShow(new MaterialConfigScreen(this, entry)));

            ButtonGeneric removeBtn = new ButtonGeneric(removeX, rowY + 1, removeBtnW, 20, I18n.tr("litematlist.button.remove"));
            removeBtn.setRenderDefaultBackground(true);
            if (locked || isPcpUploaded(entry)) removeBtn.setEnabled(false);
            final int removeIdx = rowIdx;
            this.addButton(removeBtn, (IButtonActionListener) (b, mb) -> {
                removeEntry(removeIdx);
                scrollOffset = Math.min(scrollOffset, Math.max(0, loadedEntries.size() - getVisibleRows()));
                initGui();
            });
        }
    }

    private int getVisibleRows() {
        return (this.height - 40 - 5 - LIST_TOP) / ROW_HEIGHT;
    }

    // ==================== 排序 ====================

    private List<LoadedEntry> getDisplayEntries() {
        // 只显示根级别条目（projectId == null）
        List<LoadedEntry> entries = new ArrayList<>();
        for (LoadedEntry e : loadedEntries) {
            if (e.projectId == null) entries.add(e);
        }

        // 分离项目和非项目
        List<LoadedEntry> projects = new ArrayList<>();
        List<LoadedEntry> materials = new ArrayList<>();
        for (LoadedEntry e : entries) {
            if (e.isProject) projects.add(e);
            else materials.add(e);
        }

        // 组内排序：置顶优先，再按名称
        Comparator<LoadedEntry> nameCmp = (sortMode == SortMode.NAME_ASC)
                ? Comparator.comparing(LoadedEntry::name, String.CASE_INSENSITIVE_ORDER)
                : (sortMode == SortMode.NAME_DESC)
                ? Comparator.comparing(LoadedEntry::name, String.CASE_INSENSITIVE_ORDER).reversed()
                : null;

        if (nameCmp != null) {
            projects.sort(nameCmp);
        }
        // 材料列表：置顶优先，然后按名称
        if (nameCmp != null) {
            materials.sort((a, b) -> {
                int c = Boolean.compare(!a.pinned, !b.pinned);
                if (c != 0) return c;
                return nameCmp != null ? nameCmp.compare(a, b) : 0;
            });
        } else {
            materials.sort(Comparator.comparing((LoadedEntry e) -> !e.pinned));
        }

        // 合并：项目在前，材料在后
        projects.addAll(materials);
        return projects;
    }

    private void cycleSortMode() {
        switch (sortMode) {
            case NONE -> sortMode = SortMode.NAME_ASC;
            case NAME_ASC -> sortMode = SortMode.NAME_DESC;
            case NAME_DESC -> sortMode = SortMode.NONE;
        }
        LitematListMod.LOGGER.info("[MaterialListScreen] 排序模式切换为: {}", sortMode);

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

    // ==================== 置顶 ====================

    private void togglePin(int displayIndex) {
        List<LoadedEntry> display = getDisplayEntries();
        if (displayIndex < 0 || displayIndex >= display.size()) return;
        LoadedEntry entry = display.get(displayIndex);
        if (entry.isProject) return;
        if (SyncmaticaBridge.isSyncPath(entry.filePath())) return; // 认领材料条目不参与置顶
        entry.pinned = !entry.pinned;
        LitematListMod.LOGGER.info("[MaterialListScreen] 置顶切换: name={}, pinned={}", entry.name(), entry.pinned);
        MaterialDataStore.savePersistence();

        // 重新排序：只重排根级别条目，保留项目内条目
        List<LoadedEntry> projects = new ArrayList<>();
        for (LoadedEntry e : loadedEntries) {
            if (e.projectId != null) projects.add(e);
        }
        List<LoadedEntry> reordered = getDisplayEntries();
        loadedEntries.clear();
        loadedEntries.addAll(reordered);
        loadedEntries.addAll(projects); // 恢复项目内条目
        initGui();
    }

    // ==================== 拖拽重排 ====================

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
    public boolean onMouseClicked(MouseButtonEvent event, boolean isDrag) {
        if (super.onMouseClicked(event, isDrag)) return true;

        int mouseX = (int) event.x();
        int mouseY = (int) event.y();
        int button = event.button();

        if (button == 1) { // 左键（26.3 SDL：1，旧 GLFW 为 0）
            // 检测表头点击（仅"名称"文字区域）
            int headerRight = 34 + getHeaderTextWidth() + 10;
            if (mouseY >= HEADER_TOP && mouseY <= HEADER_TOP + HEADER_HEIGHT
                    && mouseX >= 10 && mouseX <= headerRight) {
                LitematListMod.LOGGER.info("[MaterialListScreen] 点击表头「原理图名称」");
                cycleSortMode();
                return true;
            }

            // 检测置顶区域点击（项目文件夹不响应）
            List<LoadedEntry> display = getDisplayEntries();
            int row = getRowAtY((int)mouseY);
            if (row >= 0 && row < display.size() && isInPinArea((int)mouseX)) {
                LoadedEntry entry = display.get(row);
                if (!entry.isProject) {
                    togglePin(row);
                    return true;
                }
            }

            // 检测列表区域拖拽（非按钮区域，非置顶区域）
            if (row >= 0 && row < display.size() && mouseX >= 10 + PIN_AREA_WIDTH && mouseX < this.width - 210) {
                draggedIndex = row;
                dragStartY = (int)mouseY;
                isDragging = false;
                LitematListMod.LOGGER.info("[MaterialListScreen] 开始拖拽: row={}, name={}", row, display.get(row).name());
                return true;
            }
        }
        // 滚动条点击
        List<LoadedEntry> display = getDisplayEntries();
        int listBottom = LIST_TOP + visibleRows * ROW_HEIGHT;
        int scrollbarX = this.width - 6;
        int scrollbarWidth = 3;
        if (display.size() > visibleRows && mouseX >= scrollbarX && mouseX <= scrollbarX + scrollbarWidth
                && mouseY >= LIST_TOP && mouseY <= listBottom) {
            int trackHeight = listBottom - LIST_TOP;
            int maxScroll = Math.max(1, display.size() - visibleRows);
            scrollOffset = Math.max(0, Math.min(maxScroll, (int) ((float) (mouseY - LIST_TOP) / trackHeight * maxScroll)));
            scrollbarDragging = true;
            initGui();
            return true;
        }

        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
        int mouseY = (int) event.y();
        int button = event.button();

        if (scrollbarDragging && button == 1) {
            List<LoadedEntry> display = getDisplayEntries();
            int listBottom = LIST_TOP + visibleRows * ROW_HEIGHT;
            int trackHeight = listBottom - LIST_TOP;
            int maxScroll = Math.max(1, display.size() - visibleRows);
            scrollOffset = Math.max(0, Math.min(maxScroll, (int) ((float) (mouseY - LIST_TOP) / trackHeight * maxScroll)));
            initGui();
            return true;
        }

        if (draggedIndex >= 0 && button == 1) {
            List<LoadedEntry> display = getDisplayEntries();
            int currentRow = getRowAtY(mouseY);
            if (currentRow >= 0 && currentRow < display.size() && currentRow != draggedIndex && Math.abs(mouseY - dragStartY) > 5) {
                // 防止跨置顶边界拖拽：置顶项不能拖到非置顶项下方，反之亦然
                LoadedEntry dragged = display.get(draggedIndex);
                LoadedEntry target = display.get(currentRow);
                if (dragged.isProject != target.isProject) {
                    return true; // 不允许跨项目/材料边界交换
                }
                if (!dragged.isProject && dragged.pinned != target.pinned) {
                    return true; // 不允许跨置顶边界交换
                }
                isDragging = true;
                Collections.swap(loadedEntries, loadedEntries.indexOf(dragged), loadedEntries.indexOf(target));
                LitematListMod.LOGGER.info("[MaterialListScreen] 拖拽交换: {} <-> {}", draggedIndex, currentRow);
                draggedIndex = currentRow;
                dragStartY = mouseY;
                sortMode = SortMode.NONE;
                initGui();
            }
            return true;
        }
        return super.mouseDragged(event, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (scrollbarDragging) {
            scrollbarDragging = false;
            return true;
        }
        if (draggedIndex >= 0) {
            LitematListMod.LOGGER.info("[MaterialListScreen] 拖拽结束: draggedIndex={}, isDragging={}", draggedIndex, isDragging);
            draggedIndex = -1;
            isDragging = false;
            return true;
        }
        return super.mouseReleased(event);
    }

    /**
     * 添加条目（手动添加，fromLitematica = false）。
     */
    public static void addEntry(String name, Path filePath) {
        addEntry(name, filePath, false);
    }

    static void addEntry(String name, Path filePath, boolean fromLitematica) {
        boolean exists = loadedEntries.stream().anyMatch(e -> e.filePath != null && e.filePath.equals(filePath));
        if (!exists) {
            loadedEntries.add(new LoadedEntry(name, filePath, fromLitematica));
            LitematListMod.LOGGER.info("已添加材料列表: {} (fromLitematica={})", name, fromLitematica);
            MaterialDataStore.savePersistence();
        }
    }

    private void syncFromLitematica() {
        LitematListMod.LOGGER.info("[MaterialListScreen] 开始从投影同步...");
        if (!LitematicaBridge.isAvailable()) {
            LitematListMod.LOGGER.warn("[MaterialListScreen] Litematica 不可用，跳过同步");
            return;
        }

        List<LitematicaBridge.SchematicInfo> litematicaList = LitematicaBridge.getLoadedSchematics();
        LitematListMod.LOGGER.info("[MaterialListScreen] 从投影获取到 {} 个已加载原理图", litematicaList.size());
        Set<Path> loadedPaths = new HashSet<>();
        for (LitematicaBridge.SchematicInfo info : litematicaList) {
            if (info.filePath() != null) {
                loadedPaths.add(info.filePath());
                addEntry(info.name(), info.filePath(), true);
            }
        }

        loadedEntries.removeIf(entry ->
                entry.fromLitematica() && !loadedPaths.contains(entry.filePath()) && entry.projectId == null && !entry.pinned);
        MaterialDataStore.savePersistence();
        LitematListMod.LOGGER.info("[MaterialListScreen] 同步完成，当前共 {} 个条目", loadedEntries.size());
    }

    /** 当前是否按住 Shift 键（左右 Shift 任一） */
    private static boolean isShiftKeyDown() {
        return fi.dy.masa.malilib.gui.GuiBase.isShiftDown();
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
        LitematListMod.LOGGER.info("[MaterialListScreen] 开始从 Syncmatica 同步认领材料...");
        LoadedEntry syncEntry = findSyncmaticaEntry();
        if (syncEntry == null) {
            syncEntry = new LoadedEntry(I18n.tr("litematlist.name.syncmatica_claimed"), SyncmaticaBridge.SYNC_PATH, false);
            loadedEntries.add(syncEntry);
            LitematListMod.LOGGER.info("[MaterialListScreen] 已创建「在Syncmatica认领的材料」条目");
        }
        int count = SyncmaticaBridge.loadClaimedMaterialEntries().size();
        MaterialDataStore.savePersistence();
        setError(I18n.tr("litematlist.msg.syncmatica_synced", count));
        LitematListMod.LOGGER.info("[MaterialListScreen] Syncmatica 认领材料同步完成: {} 种", count);
    }

    // ==================== 渲染 ====================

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
//#else
        this.extractBackground(gfx, mouseX, mouseY, partialTicks);
//#endif

        drawListBackground(ctx);
        drawHeader(ctx, mouseX, mouseY);
        drawUploadedRedBackgrounds(ctx); // 红色标识在按钮下方
//#if MC == 260400
        super.extractRenderState(gfx);
//#else
        super.extractRenderState(gfx, mouseX, mouseY, partialTicks);
//#endif
        drawListContent(ctx, mouseX, mouseY);
        drawHeaderText(ctx); // 表头文字在最顶层
        drawSyncTooltip(ctx, mouseX, mouseY);
        drawImportBtnTooltip(ctx, mouseX, mouseY);
        drawAddBtnTooltip(ctx, mouseX, mouseY);
        drawPreviewTooltip(ctx, mouseX, mouseY);
        drawPreviewDisabledTooltip(ctx, mouseX, mouseY);
        drawPinTooltip(ctx, mouseX, mouseY);
    }

    private int getHeaderTextWidth() {
        String fullText = I18n.tr("litematlist.header.name") + switch (sortMode) {
            case NAME_ASC -> "  ▲";
            case NAME_DESC -> "  ▼";
            case NONE -> "  ⇅";
        };
        return this.font.width(fullText);
    }

    private void drawHeader(GuiContext ctx, int mouseX, int mouseY) {
        // 表头背景仅覆盖"名称"文字区域
        int headerRight = 34 + getHeaderTextWidth() + 10;
        ctx.fill(10, HEADER_TOP, headerRight, HEADER_TOP + HEADER_HEIGHT, 0x60000000);

        boolean hovered = mouseY >= HEADER_TOP && mouseY <= HEADER_TOP + HEADER_HEIGHT
                && mouseX >= 10 && mouseX <= headerRight;
        if (hovered) {
            ctx.fill(10, HEADER_TOP, headerRight, HEADER_TOP + HEADER_HEIGHT, 0x30FFFFFF);
        }
        // 文字移到 drawHeaderText 中，在 render() 最顶层绘制
    }

    private void drawHeaderText(GuiContext ctx) {
        String fullText = I18n.tr("litematlist.header.name") + switch (sortMode) {
            case NAME_ASC -> "  ▲";
            case NAME_DESC -> "  ▼";
            case NONE -> "  ⇅";
        };
        ctx.drawString(this.font, fullText, 34, HEADER_TOP + 5, 0xFFFFFFFF);
    }

    private void drawListBackground(GuiContext ctx) {
        int visibleRows = this.getVisibleRows();
        int listBottom = LIST_TOP + visibleRows * ROW_HEIGHT;
        ctx.fill(8, LIST_TOP - 2, this.width - 8, listBottom + 2, 0x40000000);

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
            ctx.fill(10, rowY, this.width - 10, rowY + ROW_HEIGHT, color);
        }
    }

    private void drawListContent(GuiContext ctx, int mouseX, int mouseY) {
        // 右上角作者署名（留出边距，便于以后添加按钮）
        String watermark = "By Bilibili 命运天S";
        int watermarkW = this.font.width(watermark);
        int watermarkX = this.width - watermarkW - 28;
        ctx.drawString(this.font, watermark, watermarkX, 12, 0xFF55FFFF);
        // 作者署名悬停提示
        if (mouseX >= watermarkX && mouseX <= watermarkX + watermarkW && mouseY >= 12 && mouseY <= 22) {
            drawTooltipBox(ctx, I18n.tr("litematlist.tooltip.author_signature"), mouseX, mouseY);
        }
        List<LoadedEntry> displayForCount = getDisplayEntries();
        drawCenteredText(ctx,
                I18n.tr("litematlist.info.total_lists", displayForCount.size()), this.width / 2, 24, 0xFFFFFFFF);

        // 错误提示（红字，3秒后消失）
        if (errorMessage != null) {
            if (System.currentTimeMillis() - errorMessageTime > 2000) {
                errorMessage = null;
            } else {
                drawCenteredText(ctx, errorMessage, this.width / 2, this.height - 56, 0xFFFF5555);
            }
        }

        if (displayForCount.isEmpty()) {
            drawCenteredText(ctx,
                    I18n.tr("litematlist.info.no_lists"),
                    this.width / 2, this.height / 2 - 10, 0xFFFFFFFF);
            return;
        }

        int visibleRows = this.getVisibleRows();
        List<LoadedEntry> display = getDisplayEntries();
        int maxIdx = Math.min(display.size(), scrollOffset + visibleRows);
        for (int i = scrollOffset; i < maxIdx; i++) {
            if (i >= display.size()) break;
            LoadedEntry entry = display.get(i);
            int rowY = LIST_TOP + (i - scrollOffset) * ROW_HEIGHT;

            // 行悬停高亮（覆盖整行，在按钮下层）
            boolean rowHovered = mouseX >= 10 && mouseX <= this.width - 10
                    && mouseY >= rowY && mouseY < rowY + ROW_HEIGHT;
            if (rowHovered) {
                ctx.fill(10, rowY, this.width - 10, rowY + ROW_HEIGHT, 0x40FFFFFF);
            }

            if (entry.isProject) {
                // 项目文件夹：文件夹图标
                drawTextureIcon(ctx, FOLDER_ICON, PIN_ICON_X, rowY + PIN_ICON_Y_OFFSET, PIN_ICON_SIZE, PIN_ICON_SIZE);

                // 文件夹名称：最多 30 个英文字符，超出折叠为 "..."，悬停显示完整名称
                String folderName = entry.name();
                if (folderName.length() > 30) {
                    folderName = folderName.substring(0, 30) + "...";
                }
                ctx.drawString(this.font, folderName, 34, rowY + 5, 0xFFFFFFFF);
                if (mouseX >= 34 && mouseX <= 34 + this.font.width(folderName)
                        && mouseY >= rowY && mouseY < rowY + ROW_HEIGHT) {
                    drawTooltipBox(ctx, entry.name(), mouseX, mouseY);
                }
                continue;
            }

            // 置顶指示器（Syncmatica 认领材料条目显示专属 logo 图标，不参与置顶）
            int pinX = PIN_ICON_X;
            int pinY = rowY + PIN_ICON_Y_OFFSET;
            boolean pinHovered = mouseX >= pinX && mouseX <= pinX + PIN_ICON_SIZE
                    && mouseY >= pinY && mouseY <= pinY + PIN_ICON_SIZE;

            if (SyncmaticaBridge.isSyncPath(entry.filePath())) {
                drawPinIcon(ctx, SYNC_LOGO_TEXTURE, pinX, pinY);
            } else {
                Identifier pinTexture;
                if (entry.pinned) {
                    pinTexture = pinHovered ? PIN_HOVERED_FAVORITE : PIN_FAVORITE;
                } else {
                    pinTexture = pinHovered ? PIN_HOVERED_EMPTY : PIN_EMPTY;
                }
                drawPinIcon(ctx, pinTexture, pinX, pinY);

                // 聚焦外框：悬停时叠加显示
                if (pinHovered) {
                    drawPinIcon(ctx, PIN_FOCUSED, pinX, pinY);
                }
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
            ctx.drawString(this.font, displayName, 34, rowY + 5, 0xFFFFFFFF);
            // 被折叠时悬停显示完整名称
            if (truncated && mouseX >= 34 && mouseX <= 34 + this.font.width(displayName)
                    && mouseY >= rowY && mouseY < rowY + ROW_HEIGHT) {
                drawTooltipBox(ctx, entry.name(), mouseX, mouseY);
            }
        }

        if (display.size() > visibleRows) {
            int listBottom = LIST_TOP + visibleRows * ROW_HEIGHT;
            String scrollInfo = (scrollOffset + 1) + "-" +
                    Math.min(scrollOffset + visibleRows, display.size()) + " / " + display.size();
            drawCenteredText(ctx, scrollInfo, this.width / 2, listBottom + 5, 0xFFFFFFFF);

            // 滚动条
            int scrollbarX = this.width - 6;
            int scrollbarWidth = 3;
            int listHeight = listBottom - LIST_TOP;
            // 轨道
            ctx.fill(scrollbarX, LIST_TOP, scrollbarX + scrollbarWidth, listBottom, 0x30FFFFFF);
            // 滑块
            float ratio = (float) visibleRows / display.size();
            int thumbHeight = Math.max(6, (int)(listHeight * ratio));
            int maxScroll = Math.max(1, display.size() - visibleRows);
            int thumbY = LIST_TOP + (int)((listHeight - thumbHeight) * (float) scrollOffset / maxScroll);
            ctx.fill(scrollbarX, thumbY, scrollbarX + scrollbarWidth, thumbY + thumbHeight, 0x80FFFFFF);
        }
    }

    /** 绘制"从投影同步"按钮的悬停提示（未安装 Syncmatica 时不显示第二行） */
    private void drawSyncTooltip(GuiContext ctx, int mouseX, int mouseY) {
        if (mouseX >= syncBtnX && mouseX <= syncBtnX + syncBtnW &&
                mouseY >= syncBtnY && mouseY <= syncBtnY + syncBtnH) {
            String tip = I18n.tr("litematlist.tooltip.sync_from_projection");
            if (SyncmaticaBridge.isModLoaded()) {
                tip = tip + "\n" + I18n.tr("litematlist.tooltip.sync_shift_syncmatica");
            }
            String[] lines = tip.split("\n");
            int tipW = 8;
            for (String line : lines) {
                tipW = Math.max(tipW, this.font.width(line) + 8);
            }
            int tipH = lines.length * 12 + 4;
            int tipX = mouseX + 12;
            int tipY = mouseY - 20 - (lines.length - 1) * 12;
            if (tipX + tipW > this.width) tipX = this.width - tipW - 4;
            if (tipY < 4) tipY = mouseY + 16;

            ctx.fill(tipX, tipY, tipX + tipW, tipY + tipH, 0xCC000000);
            ctx.fill(tipX + 1, tipY + 1, tipX + tipW - 1, tipY + tipH - 1, 0xCC333333);
            int lineY = tipY + 4;
            for (String line : lines) {
                ctx.drawString(this.font, line, tipX + 4, lineY, 0xFFFFFFFF);
                lineY += 12;
            }
        }
    }

    /** 绘制"导入列表文件"按钮的悬停提示 */
    private void drawImportBtnTooltip(GuiContext ctx, int mouseX, int mouseY) {
        if (mouseX >= importBtnX && mouseX <= importBtnX + importBtnW &&
                mouseY >= importBtnY && mouseY <= importBtnY + importBtnH) {
            drawTooltipBox(ctx, I18n.tr("litematlist.tooltip.import_list_file"), mouseX, mouseY);
        }
    }

    /** 绘制"添加材料列表"按钮的悬停提示 */
    private void drawAddBtnTooltip(GuiContext ctx, int mouseX, int mouseY) {
        if (mouseX >= addBtnX && mouseX <= addBtnX + addBtnW &&
                mouseY >= addBtnY && mouseY <= addBtnY + addBtnH) {
            drawTooltipBox(ctx, I18n.tr("litematlist.tooltip.add_material_list"), mouseX, mouseY);
        }
    }

    /** 绘制"预览原理图"按钮的悬停提示 */
    private void drawPreviewTooltip(GuiContext ctx, int mouseX, int mouseY) {
        for (PreviewBtnInfo info : previewBtnInfos) {
            if (mouseX >= info.x && mouseX <= info.x + info.w &&
                    mouseY >= info.y && mouseY <= info.y + info.h) {
                drawTooltipBox(ctx, I18n.tr("litematlist.tooltip.fullscreen_preview") + " (ESC)", mouseX, mouseY);
                return;
            }
        }
    }

    /** 绘制被禁用的「预览原理图」按钮的悬停提示（未安装 SchematicPreview 时） */
    private void drawPreviewDisabledTooltip(GuiContext ctx, int mouseX, int mouseY) {
        for (PreviewBtnInfo info : previewBtnInfos) {
            if (info.disabled && mouseX >= info.x && mouseX <= info.x + info.w &&
                    mouseY >= info.y && mouseY <= info.y + info.h) {
                drawTooltipBox(ctx, I18n.tr("litematlist.tooltip.no_schematic_preview"), mouseX, mouseY);
                return;
            }
        }
    }

    /** 绘制置顶图标的悬停提示 */
    private void drawPinTooltip(GuiContext ctx, int mouseX, int mouseY) {
        List<LoadedEntry> display = getDisplayEntries();
        int row = getRowAtY(mouseY);
        if (row >= 0 && row < display.size() && isInPinArea(mouseX)) {
            LoadedEntry entry = display.get(row);
            if (entry.isProject) return;
            if (SyncmaticaBridge.isSyncPath(entry.filePath())) return; // 认领材料条目不参与置顶
            String tip = entry.pinned ? I18n.tr("litematlist.tooltip.unpin") : I18n.tr("litematlist.tooltip.pin");
            drawTooltipBox(ctx, tip, mouseX, mouseY);
        }
    }

    /** 绘制已上传条目的红色背景（整行，在按钮层下方） */
    private void drawUploadedRedBackgrounds(GuiContext ctx) {
        int visibleRows = this.getVisibleRows();
        List<LoadedEntry> display = getDisplayEntries();
        int maxIdx = Math.min(display.size(), scrollOffset + visibleRows);
        for (int i = scrollOffset; i < maxIdx; i++) {
            if (i >= display.size()) break;
            LoadedEntry entry = display.get(i);
            int rowY = LIST_TOP + (i - scrollOffset) * ROW_HEIGHT;
            if (entry.uploaded) {
                ctx.fill(10, rowY, this.width - 10, rowY + ROW_HEIGHT, 0xFFAB0508);
            }
        }
    }

    private void drawTooltipBox(GuiContext ctx, String tip, int mouseX, int mouseY) {
        int tipW = this.font.width(tip) + 8;
        int tipH = 16;
        int tipX = mouseX + 12;
        int tipY = mouseY - 20;
        if (tipX + tipW > this.width) tipX = this.width - tipW - 4;
        if (tipY < 4) tipY = mouseY + 16;

        ctx.fill(tipX, tipY, tipX + tipW, tipY + tipH, 0xCC000000);
        ctx.fill(tipX + 1, tipY + 1, tipX + tipW - 1, tipY + tipH - 1, 0xCC333333);
        ctx.drawString(this.font, tip, tipX + 4, tipY + 4, 0xFFFFFFFF);
    }

    private void drawCenteredText(GuiContext ctx, String text, int centerX, int y, int color) {
        int width = this.font.width(text);
        ctx.drawString(this.font, text, centerX - width / 2, y, color);
    }

    private void drawPinIcon(GuiContext ctx, Identifier textureId, int x, int y) {
        Pair<GpuTextureView, GpuSampler> pair = ctx.bindTexture(textureId);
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
                x, y, x + PIN_ICON_SIZE, y + PIN_ICON_SIZE,
                0.0f, 1.0f, 0.0f, 1.0f,
                0xFFFFFFFF,
                null
        );
        ctx.addSimpleElementToCurrentLayer(blit);
    }

    private void drawTextureIcon(GuiContext ctx, Identifier textureId, int x, int y, int w, int h) {
        Pair<GpuTextureView, GpuSampler> pair = ctx.bindTexture(textureId);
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
                x, y, x + w, y + h,
                0.0f, 1.0f, 0.0f, 1.0f,
                0xFFFFFFFF,
                null
        );
        ctx.addSimpleElementToCurrentLayer(blit);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int visibleRows = this.getVisibleRows();
        List<LoadedEntry> display = getDisplayEntries();
        if (mouseY >= LIST_TOP && mouseY <= LIST_TOP + visibleRows * ROW_HEIGHT) {
            scrollOffset = Math.max(0, scrollOffset - (int) verticalAmount);
            int maxOffset = Math.max(0, display.size() - visibleRows);
            scrollOffset = Math.min(scrollOffset, maxOffset);
            initGui();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    public static class LoadedEntry {
        private final String name;
        private final Path filePath;
        private final boolean fromLitematica;
        boolean pinned;
        public String projectId; // 所属项目ID（null=根列表）
        public boolean isProject;
        public boolean manualList; // 是否为项目文件夹
        String hotkey; // 快捷打开此材料列表的快捷键（存储按键码字符串，26.3 起为 SDL scancode，""=未设置）
        boolean uploaded; // 是否已上传到「上传区域」（不持久化，切换世界后重置）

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

        public String name() { return name; }
        public Path filePath() { return filePath; }
        public boolean fromLitematica() { return fromLitematica; }
        public String hotkey() { return hotkey; }
        public boolean uploaded() { return uploaded; }
        public boolean isProject() { return isProject; }
        public boolean isManualList() { return manualList; }
    }

    public static boolean isTxtEntry(LoadedEntry entry) {
        return entry.filePath != null && entry.filePath.getFileName().toString().toLowerCase().endsWith(".txt");
    }

    public static boolean isJsonEntry(LoadedEntry entry) {
        return entry.filePath != null && entry.filePath.getFileName().toString().toLowerCase().endsWith(".json");
    }

    public static boolean isCsvEntry(LoadedEntry entry) {
        return entry.filePath != null && entry.filePath.getFileName().toString().toLowerCase().endsWith(".csv");
    }

    /** 检查条目是否已上传至 PlayerControl++ */
    private static boolean isPcpUploaded(LoadedEntry entry) {
        if (MaterialDataStore.playerControlPlusUploaded == null) return false;
        String p = entry.filePath() != null ? entry.filePath().toString() : entry.name();
        return p.equals(MaterialDataStore.playerControlPlusUploaded);
    }

    /** 获取已加载条目列表（供持久化使用） */
    public static List<LoadedEntry> getLoadedEntries() {
        return new ArrayList<>(loadedEntries);
    }

    /** 清空所有已加载条目（世界切换时使用） */
    public static void clearLoadedEntries() {
        loadedEntries.clear();
    }

    /** 内部添加条目（供持久化加载使用），返回创建的条目或已存在的条目 */
    public static LoadedEntry addEntryInternal(String name, Path filePath, boolean fromLitematica, boolean pinned) {
        return addEntryInternal(name, filePath, fromLitematica, pinned, false, false);
    }

    public static LoadedEntry addEntryInternal(String name, Path filePath, boolean fromLitematica,
                                               boolean pinned, boolean isProject, boolean manualList) {
        for (LoadedEntry e : loadedEntries) {
            if (filePath == null) {
                if (e.filePath == null && e.name().equals(name)
                        && e.isProject == isProject && e.manualList == manualList) return e;
            } else if (e.filePath != null && e.filePath.equals(filePath)) {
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
            com.litematlist.stocking.StockingManager.onListRemoved(entry.filePath());
        } else if (entry.manualList) {
            MaterialDataStore.removeManualMaterials("manual:" + entry.name());
        }
        MaterialDataStore.savePersistence();
    }

    /** 重命名条目 */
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
            com.litematlist.stocking.StockingManager.onProjectRenamed(oldName, newName);
        }
        MaterialDataStore.savePersistence();
        LitematListMod.LOGGER.info("[MaterialListScreen] 重命名: '{}' -> '{}'", oldName, newName);
    }

    // ==================== 项目操作 ====================

    /** 本地文件在浏览器中被重命名后，同步主界面条目的显示名与路径 */
    public static void onLocalFileRenamed(Path oldPath, Path newPath) {
        String newName = PathStorage.baseName(newPath.getFileName().toString());
        boolean changed = false;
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
                changed = true;
            }
        }
        MaterialPathMigration.onPathRenamed(oldPath, newPath);
        if (changed) {
            MaterialDataStore.savePersistence();
        }
    }

    /** 修改指定条目的文件路径（填充后另存时使用） */
    public static void updateEntryPath(Path oldPath, Path newPath) {
        boolean changed = false;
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
                changed = true;
            }
        }
        MaterialPathMigration.onPathRenamed(oldPath, newPath);
        if (changed) {
            MaterialDataStore.savePersistence();
        }
    }


    /** 创建项目文件夹 */
    public static void createProject(String name) {
        LoadedEntry project = new LoadedEntry(name, null, false);
        project.isProject = true;
        project.pinned = true; // 始终置顶
        project.projectId = null;
        loadedEntries.add(project);
        MaterialDataStore.savePersistence();
        LitematListMod.LOGGER.info("[MaterialListScreen] 创建项目: {}", name);
    }

    /** 获取所有项目列表 */
    public static void createManualList(String name) {
        LoadedEntry entry = new LoadedEntry(name, null, false);
        entry.manualList = true;
        entry.projectId = null;
        loadedEntries.add(entry);
        MaterialDataStore.savePersistence();
        LitematListMod.LOGGER.info("[MaterialListScreen] Created manual material list: {}", name);
    }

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

    /** 获取项目内的所有条目 */
    public static List<LoadedEntry> getProjectEntries(String projectId) {
        List<LoadedEntry> entries = new ArrayList<>();
        for (LoadedEntry e : loadedEntries) {
            if (projectId.equals(e.projectId) && !e.isProject) entries.add(e);
        }
        return entries;
    }

    // ==================== 上传区域 ====================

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
            com.litematlist.MaterialListInjector.injectFromProject(entry);
        } else {
            com.litematlist.MaterialListInjector.injectFromEntry(entry);
        }
        // 同步注入状态，防止 injectIfNeeded 立即重复注入
        com.litematlist.MaterialListInjector.markInjected(entry);
        // 刷新 HUD 显示
        MaterialListHudRenderer.refreshHud();
    }

    /** 撤出「上传区域」中的条目 */
    public static void clearUploadedEntry() {
        for (LoadedEntry e : loadedEntries) {
            e.uploaded = false;
        }
        com.litematlist.MaterialListInjector.clearInjection();
        // 立刻通知 HUD：撤出后 HUD 同步为空表。
        // 必须用 forceRefreshHud（先清零 lastRefreshTime 再刷新），否则会被普通刷新的 200ms 冷却吞掉；
        // 主循环只在 hudItems 为空时才自动重建，若不在此处主动刷新，已撤出的旧材料会一直留在 HUD 上。
        com.litematlist.gui.MaterialListHudRenderer.forceRefreshHud();
    }

    /** 将条目移动到项目中 */
    public static void moveToProject(int index, String projectId) {
        if (index < 0 || index >= loadedEntries.size()) return;
        LoadedEntry entry = loadedEntries.get(index);
        entry.projectId = projectId;
        MaterialDataStore.savePersistence();
        LitematListMod.LOGGER.info("[MaterialListScreen] 移动 '{}' 到项目 '{}'", entry.name(), projectId);
    }

    /** 将条目从项目中移出 */
    public static void moveOutOfProject(int index) {
        if (index < 0 || index >= loadedEntries.size()) return;
        LoadedEntry entry = loadedEntries.get(index);
        entry.projectId = null;
        MaterialDataStore.savePersistence();
        LitematListMod.LOGGER.info("[MaterialListScreen] 移出 '{}' 从项目", entry.name());
    }

    /** 删除项目及其所有子项 */
    private void deleteProject(int index) {
        if (index < 0 || index >= loadedEntries.size()) return;
        LoadedEntry project = loadedEntries.get(index);
        if (!project.isProject) return;

        com.litematlist.stocking.StockingManager.onProjectRemoved(project.name(), getProjectEntries(project.name()));
        MaterialDataStore.removeManualMaterials("project:" + project.name());
        for (LoadedEntry child : getProjectEntries(project.name())) {
            if (child.manualList) {
                MaterialDataStore.removeManualMaterials("manual:" + child.name());
            }
        }
        // 删除所有子项
        loadedEntries.removeIf(e -> project.name().equals(e.projectId));
        // 删除项目本身（重新查找位置，因为子条目移除后索引可能已变化）
        for (int i = 0; i < loadedEntries.size(); i++) {
            if (loadedEntries.get(i).isProject && loadedEntries.get(i).name().equals(project.name())) {
                loadedEntries.remove(i);
                break;
            }
        }
        MaterialDataStore.savePersistence();
        LitematListMod.LOGGER.info("[MaterialListScreen] 删除项目: {}", project.name());
    }
}
//#endif
