package com.litematlist.gui;

import com.litematlist.LitematListMod;
import com.litematlist.LitematicReader;
import com.litematlist.config.Configs;
import com.litematlist.hud.MaterialListHudRenderer;
import com.litematlist.material.MaterialAmounts;
import com.litematlist.material.MaterialListExporter;
import com.litematlist.material.upload.UploadedMaterials;
import com.litematlist.preview.FillBlockPickerScreen;
import com.litematlist.stocking.StockingManager;
import com.litematlist.util.I18n;
import com.litematlist.util.PinyinSearch;
import com.litematlist.util.TextWidthUtils;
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
import fi.dy.masa.malilib.util.InventoryUtils;

import net.minecraft.client.Minecraft;
//#if MC >= 12001 && MC < 260102
import net.minecraft.client.gui.GuiGraphics;
//#elseif MC < 12001
//$$ import net.minecraft.client.gui.GuiComponent;
//#else
//$$ import net.minecraft.client.gui.GuiGraphicsExtractor;
//#endif
//#if MC == 260400
//$$ import net.minecraft.client.gui.GuiPipeline;
//#endif
import net.minecraft.client.gui.components.EditBox;
//#if MC == 11701
//$$ import net.minecraft.core.Registry;
//#elseif MC == 12104
//$$ import net.minecraft.client.renderer.RenderType;
//#elseif MC >= 260102
//$$ import net.minecraft.client.gui.render.TextureSetup;
//#endif
//#if MC >= 12110
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
//#endif
//#if MC >= 12108 && MC < 260400
import net.minecraft.client.renderer.RenderPipelines;
//#endif
//#if MC >= 260102
//$$ import net.minecraft.client.renderer.state.gui.BlitRenderState;
//#endif
//#if MC >= 11904
import net.minecraft.core.registries.BuiltInRegistries;
//#endif
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
//#if MC == 11701
//$$ import net.minecraft.network.chat.TextComponent;
//$$ import net.minecraft.network.chat.TranslatableComponent;
//#endif
//#if MC < 12111
import net.minecraft.resources.ResourceLocation;
//#else
//$$ import net.minecraft.resources.Identifier;
//#endif
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
//#if MC >= 260102
//$$
//$$ import org.apache.commons.lang3.tuple.Pair;
//$$ import org.joml.Matrix3x2f;
//#endif

import java.nio.file.Files;
import java.nio.file.Path;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

//#if MC >= 12101
/**
 * 项目总材料列表 —— 合并项目内所有材料列表，支持共享忽略/置顶状态和来源明细展开。
 */
//#endif
public class ProjectSummaryScreen extends GuiBase {

    private final GuiBase parent;
    private final String projectName;
    private final List<MaterialListScreen.LoadedEntry> projectEntries;
    private final List<MergedRow> rows = new ArrayList<>();
    private int scrollOffset = 0;
    private static final int ROW_HEIGHT = 22;
    private static final int HEADER_Y = 42;
    private static final int HEADER_HEIGHT = 16;
    private static final int LIST_TOP = HEADER_Y + HEADER_HEIGHT + 2;
    private int visibleRows;
    private boolean scrollbarDragging = false;
    private boolean loaded = false;
    private int hoveredRow = -1;
    private int hoveredColumn = -1;

    private int draggedRow = -1;
    private int dragStartY = 0;
    private boolean isDragging = false;
//#if MC >= 12101
    private int draggedSubIndex = -1; // 子项拖拽：当前拖拽的可见子项索引
    private int draggedSubParentIdx = -1; // 子项拖拽：父 MergedRow 的显示索引
//#else
    //$$ private int draggedSubIndex = -1;
    //$$ private int draggedSubParentIdx = -1;
//#endif

    private boolean ignoreJustClicked = false;

    private final Set<String> currentIgnored = new HashSet<>();

    private final Set<String> expandedItems = new HashSet<>();

    private boolean hideNoMissing = MaterialDataStore.persistedHideNoMissing;
    private int hideBtnX, hideBtnY, hideBtnW;
    private String hideBtnLabel = "";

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
//#else
    //$$ private static final Identifier PIN_EMPTY =
            //$$ Identifier.fromNamespaceAndPath("litematlist", "textures/gui/pin/empty.png");
    //$$ private static final Identifier PIN_FAVORITE =
            //$$ Identifier.fromNamespaceAndPath("litematlist", "textures/gui/pin/favorite.png");
    //$$ private static final Identifier PIN_HOVERED_EMPTY =
            //$$ Identifier.fromNamespaceAndPath("litematlist", "textures/gui/pin/hovered_empty.png");
    //$$ private static final Identifier PIN_HOVERED_FAVORITE =
            //$$ Identifier.fromNamespaceAndPath("litematlist", "textures/gui/pin/hovered_favorite.png");
//#endif
    private boolean allowPin = MaterialDataStore.persistedAllowPin;
    private int pinBtnX, pinBtnY, pinBtnW;
    private String pinBtnLabel = "";
    private final Set<String> currentPinned = new HashSet<>();

//#if MC < 12111
    private static final ResourceLocation EXPAND_NORMAL =
//#endif
//#if MC >= 12101 && MC < 12111
            ResourceLocation.fromNamespaceAndPath(
                    "litematlist", "textures/gui/expand/expand_normal.png");
//#elseif MC == 11701
            //$$ new ResourceLocation("litematlist", "textures/gui/expand/expand_normal.png");
//#elseif MC >= 11904 && MC < 12101
            //$$ ResourceLocation.tryBuild("litematlist", "textures/gui/expand/expand_normal.png");
//#endif
//#if MC < 12111
    private static final ResourceLocation EXPAND_HOVERED =
//#endif
//#if MC >= 12101 && MC < 12111
            ResourceLocation.fromNamespaceAndPath(
//#elseif MC == 11701
            //$$ new ResourceLocation("litematlist", "textures/gui/expand/expand_hovered.png");
//#elseif MC >= 11904 && MC < 12101
            //$$ ResourceLocation.tryBuild("litematlist", "textures/gui/expand/expand_hovered.png");
//#else
    //$$ private static final Identifier EXPAND_NORMAL =
            //$$ Identifier.fromNamespaceAndPath("litematlist", "textures/gui/expand/expand_normal.png");
    //$$ private static final Identifier EXPAND_HOVERED =
            //$$ Identifier.fromNamespaceAndPath(
//#endif
//#if MC >= 12101
                    "litematlist", "textures/gui/expand/expand_hovered.png");
//#endif
//#if MC < 12111
    private static final ResourceLocation COLLAPSE_NORMAL =
//#endif
//#if MC >= 12101 && MC < 12111
            ResourceLocation.fromNamespaceAndPath(
//#elseif MC == 11701
            //$$ new ResourceLocation("litematlist", "textures/gui/expand/collapse_normal.png");
//#elseif MC >= 11904 && MC < 12101
            //$$ ResourceLocation.tryBuild("litematlist", "textures/gui/expand/collapse_normal.png");
//#else
    //$$ private static final Identifier COLLAPSE_NORMAL =
            //$$ Identifier.fromNamespaceAndPath(
//#endif
//#if MC >= 12101
                    "litematlist", "textures/gui/expand/collapse_normal.png");
//#endif
//#if MC < 12111
    private static final ResourceLocation COLLAPSE_HOVERED =
//#endif
//#if MC >= 12101 && MC < 12111
            ResourceLocation.fromNamespaceAndPath(
//#elseif MC == 11701
            //$$ new ResourceLocation("litematlist", "textures/gui/expand/collapse_hovered.png");
//#elseif MC >= 11904 && MC < 12101
            //$$ ResourceLocation.tryBuild("litematlist", "textures/gui/expand/collapse_hovered.png");
//#else
    //$$ private static final Identifier COLLAPSE_HOVERED =
            //$$ Identifier.fromNamespaceAndPath(
//#endif
//#if MC >= 12101
                    "litematlist", "textures/gui/expand/collapse_hovered.png");
//#endif
//#if MC < 12111
    private static final ResourceLocation SEARCH_ICON =
//#endif
//#if MC >= 12101 && MC < 12111
            ResourceLocation.fromNamespaceAndPath("litematlist", "textures/gui/search.png");
//#elseif MC == 11701
            //$$ new ResourceLocation("litematlist", "textures/gui/search.png");
//#elseif MC >= 11904 && MC < 12101
            //$$ ResourceLocation.tryBuild("litematlist", "textures/gui/search.png");
//#else
    //$$ private static final Identifier SEARCH_ICON =
            //$$ Identifier.fromNamespaceAndPath("litematlist", "textures/gui/search.png");
//#endif

    private int colTotalX, colHaveX, colMissX;
    private int ignoredBtnX, ignoredBtnY, ignoredBtnW, ignoredBtnH;

    private boolean searchActive = false;
    private String searchText = "";
    private EditBox searchField;
//#if MC >= 12101 && MC < 260102
    // 程序性 setText 同步期间忽略变更回调（1.21.10 的 setText 回调旧值，会与 searchText 振荡造成无限递归）
//#elseif MC < 12101
    //$$ // 程序性 setText 同步期间忽略变更回调（setText 回调旧值，会与 searchText 振荡造成无限递归）
//#endif
//#if MC < 260102
    private boolean updatingSearchField = false;
//#endif

    private static final int BTN_IGNORE_W = 52;
    private static final int BTN_REPLACE_W = 52;
    private static final int BTN_CANCEL_W = 52;
    private static final int BTN_RIGHT_MARGIN = 12;
    private static final int BTN_GAP = 4;
    private static final int EXPAND_ICON_SIZE = 16;

    /** 精确物品名称/ID 的显示宽度上限（超出则截断，悬停显示完整值） */
    private static final int MAX_PROJECT_NAME_WIDTH = 200;

    private enum SortMode {
        NONE(""),
        TOTAL_DESC("▼"),
        TOTAL_ASC("▲"),
        HAVE_DESC("▼"),
        HAVE_ASC("▲"),
        MISS_DESC("▼"),
        MISS_ASC("▲");
        final String arrow;

        SortMode(String arrow) {
            this.arrow = arrow;
        }
    }

    private SortMode sortMode = SortMode.NONE;

    private void initSortMode() {
//#if MC < 260102
        try {
            sortMode = SortMode.valueOf(MaterialDataStore.persistedProjectSortMode);
        } catch (Exception e) {
            sortMode = SortMode.NONE;
//#else
        //$$ if (MaterialDataStore.persistedProjectSortMode != null
                //$$ && !MaterialDataStore.persistedProjectSortMode.equals("NONE")) {
            //$$ try {
                //$$ sortMode = SortMode.valueOf(MaterialDataStore.persistedProjectSortMode);
            //$$ } catch (IllegalArgumentException e) {
                //$$ sortMode = SortMode.NONE;
            //$$ }
//#endif
        }
    }

    static final class SourceEntry {
        final String listName;
        final int count;
        final Item item;
//#if MC >= 12101
        final Item originalItem; // 替换前的原始物品，用于精确匹配忽略集
//#else
        //$$ final Item originalItem;
//#endif
        final Path filePath;
        final String key; // 稳定键：普通=替换后物品ID；精确=精确ID
        final boolean exact;
        final ItemStack exactStack; // 精确物品堆叠（普通为 null）
//#if MC < 260102
        final String manualKey; // 手动添加来源的存储键（非手动来源为 null）
//#endif

        SourceEntry(
                String listName,
                int count,
                Item item,
                Item originalItem,
                Path filePath,
                String key,
                boolean exact,
                ItemStack exactStack) {
            this(listName, count, item, originalItem, filePath, key, exact, exactStack, null);
        }

        SourceEntry(
                String listName,
                int count,
                Item item,
                Item originalItem,
                Path filePath,
                String key,
                boolean exact,
                ItemStack exactStack,
                String manualKey) {
            this.listName = listName;
            this.count = count;
            this.item = item;
            this.originalItem = originalItem;
            this.filePath = filePath;
            this.key = key;
            this.exact = exact;
            this.exactStack = exactStack;
            this.manualKey = manualKey;
        }

//#if MC >= 260102
        //$$ final String manualKey;
//$$
//#endif
        void setIgnored(boolean ignored) {
            if (manualKey != null) {
                String id = manualKey + "|" + key;
                if (ignored) MaterialDataStore.manuallyIgnored.add(id);
                else MaterialDataStore.manuallyIgnored.remove(id);
            } else if (exact) {
                Set<String> ids = MaterialDataStore.getExactIgnoredForPath(filePath);
                if (ignored) ids.add(key);
                else ids.remove(key);
            } else {
                Set<Item> items = MaterialDataStore.getIgnoredForPath(filePath);
                if (ignored) items.add(item);
                else items.remove(item);
                Set<String> raw = MaterialDataStore.rawMaterialIgnored.get(filePath.toString());
                if (!ignored && raw != null) raw.remove(key);
            }
        }
    }

    static final class MergedRow {
        final ItemStack itemStack;
        final String name; // 稳定显示名：普通=物品名；精确=精确ID
        final String key; // 稳定键：普通=物品ID；精确=精确ID
        final Component displayText; // 精确物品的带样式显示文本（普通为 null）
        int totalCount;
        final Item item;
        final boolean exact;
        final ItemStack exactStack; // 精确物品堆叠（普通为 null）
        final List<SourceEntry> sources;
        boolean expanded;
//#if MC >= 12101
        int category; // 材料分类（建筑材料/容器数据/实体数据/实体容器数据），取各来源最早分类
//#else
        //$$ int category;
//#endif

        MergedRow(
                ItemStack itemStack,
                String name,
                String key,
                Component displayText,
                int totalCount,
                Item item,
                boolean exact,
                ItemStack exactStack,
                List<SourceEntry> sources,
                int category) {
            this.itemStack = itemStack;
            this.name = name;
            this.key = key;
            this.displayText = displayText;
            this.totalCount = totalCount;
            this.item = item;
            this.exact = exact;
            this.exactStack = exactStack;
            this.sources = sources;
            this.category = category;
            this.expanded = false;
        }

        int getRowHeight() {
            return ROW_HEIGHT
                    + (expanded
                            ? (int) sources.stream().filter(s -> !isSourceIgnored(s)).count()
                                    * ROW_HEIGHT
                            : 0);
        }

        boolean isSourceIgnored(SourceEntry src) {
            if (src.manualKey != null)
                return MaterialDataStore.manuallyIgnored.contains(src.manualKey + "|" + src.key);
            return src.exact
                    ? MaterialDataStore.getExactIgnoredForPath(src.filePath).contains(src.key)
                    : MaterialDataStore.getIgnoredForPath(src.filePath).contains(src.item);
        }

        int getActiveTotal() {
            return sources.stream()
                    .filter(s -> !isSourceIgnored(s))
                    .mapToInt(s -> s.count)
                    .reduce(0, MaterialAmounts::add);
        }

        boolean hasActiveSources() {
            return sources.stream().anyMatch(s -> !isSourceIgnored(s));
        }

        boolean allSourcesIgnored() {
            return sources.stream().allMatch(this::isSourceIgnored);
        }
    }

    public ProjectSummaryScreen(
            GuiBase parent,
            String projectName,
            List<MaterialListScreen.LoadedEntry> projectEntries) {
        super();
        this.parent = parent;
        this.projectName = projectName;
        this.projectEntries = projectEntries;
        this.title = I18n.tr("litematlist.title.project_summary", projectName);
        initSortMode();
    }

    private int getRowY(int displayIndex) {
        List<MergedRow> display = getSortedRows();
        int y = LIST_TOP;
        for (int i = 0; i < displayIndex && i < display.size(); i++) {
            y += display.get(i).getRowHeight();
        }
        return y;
    }

    /**
     * 全局解析设置（如「是否计算容器数据」）切换后重新合并并刷新总材料列表。
     */
    public void refreshAfterGlobalSettingChange() {
        this.loaded = false;
        initGui();
    }

    @Override
    public void initGui() {
        super.initGui();
        this.visibleRows = (this.height - 100) / ROW_HEIGHT;

        if (!loaded) {
            loadMergedMaterials();
            loaded = true;
        }
        calculateColumnPositions();

        int buttonY = this.height - 38;

        String addItemLabel = I18n.tr("litematlist.button.add_item");
        int addItemW = Math.max(80, this.font.width(addItemLabel) + 16);
        ButtonGeneric addItemBtn = new ButtonGeneric(20, buttonY, addItemW, 20, addItemLabel);
        addItemBtn.setRenderDefaultBackground(true);
        this.addButton(
                addItemBtn,
                (IButtonActionListener)
                        (btn, mb) ->
                                Minecraft.getInstance()
//#if MC < 260102
                                        .setScreen(
//#else
                                        //$$ .setScreenAndShow(
//#endif
                                                new FillBlockPickerScreen(
                                                        this, this::onBlockPicked, true)));

//#if MC < 260102
        // 【刷新列表】按钮（原左下方位置的水平镜像）
//#endif
        String refreshLabel = I18n.tr("litematlist.button.refresh_list");
        int refreshW = Math.max(80, this.font.width(refreshLabel) + 16);
        ButtonGeneric refreshBtn =
                new ButtonGeneric(this.width - 20 - refreshW, buttonY, refreshW, 20, refreshLabel);
        refreshBtn.setRenderDefaultBackground(true);
        this.addButton(
                refreshBtn,
                (IButtonActionListener)
                        (btn, mb) -> {
                            loaded = false;
                            initGui();
                        });

        ButtonGeneric backButton =
                new ButtonGeneric(
                        this.width / 2 - 60, buttonY, 120, 20, I18n.tr("litematlist.button.back"));
        backButton.setRenderDefaultBackground(true);
        this.addButton(
                backButton,
//#if MC < 260102
                (IButtonActionListener) (btn, mb) -> Minecraft.getInstance().setScreen(parent));
//#else
                //$$ (IButtonActionListener)
                        //$$ (btn, mb) -> Minecraft.getInstance().setScreenAndShow(parent));
//#endif
        if (StockingManager.hasBindingForProject(projectName, projectEntries)) {
            String unbindLabel = I18n.tr("litematlist.button.cancel_stocking");
            int unbindW = Math.max(90, this.font.width(unbindLabel) + 16);
            ButtonGeneric unbindBtn =
                    new ButtonGeneric(this.width / 2 + 65, buttonY, unbindW, 20, unbindLabel);
            unbindBtn.setRenderDefaultBackground(true);
            this.addButton(
                    unbindBtn,
                    (IButtonActionListener)
                            (btn, mb) -> {
                                StockingManager.unbindForProject(projectName, projectEntries);
                                initGui();
                            });
        }

        boolean isEmpty = projectEntries.isEmpty();

        int ignoredCount = 0;
        for (MergedRow row : rows) {
            if (row.sources.stream().anyMatch(row::isSourceIgnored)) ignoredCount++;
        }
        String ignoredLabel =
                ignoredCount > 0
                        ? I18n.tr("litematlist.button.ignored_count", ignoredCount)
                        : I18n.tr("litematlist.button.ignored");
        int ignoredBtnW = Math.max(60, this.font.width(ignoredLabel) + 16);

        String hideLabel =
                hideNoMissing
                        ? I18n.tr("litematlist.button.hide_no_missing_on")
                        : I18n.tr("litematlist.button.hide_no_missing_off");
        int hideBtnW = Math.max(60, this.font.width(hideLabel) + 16);
        this.hideBtnX = 20;
        this.hideBtnY = 20;
        this.hideBtnW = hideBtnW;
        this.hideBtnLabel = hideLabel;
        ButtonGeneric hideBtn = new ButtonGeneric(hideBtnX, hideBtnY, hideBtnW, 20, "");
        hideBtn.setRenderDefaultBackground(true);
        if (isEmpty) hideBtn.setEnabled(false);
        this.addButton(
                hideBtn,
                (IButtonActionListener)
                        (b, mb) -> {
                            hideNoMissing = !hideNoMissing;
                            MaterialDataStore.persistedHideNoMissing = hideNoMissing;
                            MaterialDataStore.savePersistence();
                            initGui();
                        });

        String pinLabel =
                allowPin
                        ? I18n.tr("litematlist.button.allow_pin_on")
                        : I18n.tr("litematlist.button.allow_pin_off");
        int pinBtnW = Math.max(60, this.font.width(pinLabel) + 16);
        this.pinBtnX = hideBtnX + hideBtnW + 4;
        this.pinBtnY = 20;
        this.pinBtnW = pinBtnW;
        this.pinBtnLabel = pinLabel;
        ButtonGeneric pinBtn = new ButtonGeneric(pinBtnX, pinBtnY, pinBtnW, 20, "");
        pinBtn.setRenderDefaultBackground(true);
        if (isEmpty) pinBtn.setEnabled(false);
        this.addButton(
                pinBtn,
                (IButtonActionListener)
                        (b, mb) -> {
                            allowPin = !allowPin;
                            MaterialDataStore.persistedAllowPin = allowPin;
                            MaterialDataStore.savePersistence();
                            initGui();
                        });

        int exportBtnX = pinBtnX + pinBtnW + 4;
        ButtonGeneric exportTxtBtn =
                new ButtonGeneric(exportBtnX, 20, 70, 20, I18n.tr("litematlist.button.export_txt"));
        exportTxtBtn.setRenderDefaultBackground(true);
        if (isEmpty) exportTxtBtn.setEnabled(false);
        this.addButton(exportTxtBtn, (IButtonActionListener) (b, mb) -> exportMaterials("txt"));

        ButtonGeneric exportJsonBtn =
                new ButtonGeneric(
                        exportBtnX + 74, 20, 70, 20, I18n.tr("litematlist.button.export_json"));
        exportJsonBtn.setRenderDefaultBackground(true);
        if (isEmpty) exportJsonBtn.setEnabled(false);
        this.addButton(exportJsonBtn, (IButtonActionListener) (b, mb) -> exportMaterials("json"));

        ButtonGeneric exportCsvBtn =
                new ButtonGeneric(
                        exportBtnX + 148, 20, 70, 20, I18n.tr("litematlist.button.export_csv"));
        exportCsvBtn.setRenderDefaultBackground(true);
        if (isEmpty) exportCsvBtn.setEnabled(false);
        this.addButton(exportCsvBtn, (IButtonActionListener) (b, mb) -> exportMaterials("csv"));

//#if MC >= 12101
        // 搜索框（与 render 中绘制的搜索框位置一致：图标右侧 18px）
//#endif
        int searchIconX = (allowPin ? 53 : 35) - 20;
        if (searchField == null) {
            this.searchField =
//#if MC >= 11904
                    new EditBox(this.font, searchIconX + 18, HEADER_Y, 80, 14, Component.empty());
//#else
                    //$$ new EditBox(this.font, searchIconX + 18, HEADER_Y, 80, 14, TextComponent.EMPTY);
//#endif
            this.searchField.setMaxLength(50);
            this.searchField.setBordered(false);
            this.searchField.setValue(searchText);
//#if MC >= 12101 && MC < 260102
            // 文本变化统一回调：覆盖输入/粘贴/IME 提交等所有路径
//#endif
            this.searchField.setResponder(this::onSearchChanged);
//#if MC < 260102
            this.addWidget(this.searchField);
//#else
            //$$ this.addRenderableWidget(this.searchField);
//#endif
        } else {
            this.searchField.setX(searchIconX + 18);
//#if MC >= 11904
            this.searchField.setY(HEADER_Y);
//#else
            //$$ this.searchField.y = HEADER_Y;
//#endif
            if (!this.searchField.getValue().equals(searchText)) {
//#if MC < 260102
                // 同步期间忽略 setText 触发的变更回调，防止回调旧值与 searchText 振荡造成无限递归
                this.updatingSearchField = true;
                try {
                    this.searchField.setValue(searchText);
                } finally {
                    this.updatingSearchField = false;
                }
            }
            this.addWidget(this.searchField);
//#else
                //$$ this.searchField.setValue(searchText); // 相同文本不调用，防止触发 responder → initGui 无限递归
            //$$ }
            //$$ this.addRenderableWidget(this.searchField);
//#endif
        }

        ButtonGeneric ignoredBtn =
                new ButtonGeneric(this.width - ignoredBtnW - 12, 10, ignoredBtnW, 20, ignoredLabel);
        ignoredBtn.setRenderDefaultBackground(true);
        if (isEmpty) ignoredBtn.setEnabled(false);
        this.ignoredBtnX = this.width - ignoredBtnW - 12;
        this.ignoredBtnY = 10;
        this.ignoredBtnW = ignoredBtnW;
        this.ignoredBtnH = 20;
        this.addButton(ignoredBtn, (IButtonActionListener) (b, mb) -> openIgnoredScreen());

        createRowButtons();
    }

    private void openIgnoredScreen() {
        loaded = false;
//#if MC < 260102
        Minecraft.getInstance().setScreen(new ProjectIgnoredItemsScreen(this, projectName, rows));
//#else
        //$$ Minecraft.getInstance()
                //$$ .setScreenAndShow(new ProjectIgnoredItemsScreen(this, projectName, rows));
//#endif
    }

    List<MergedRow> mergedRows() {
        if (!loaded) {
            loadMergedMaterials();
            loaded = true;
        }
        return rows;
    }

    private void exportMaterials(String format) {
        try {
            Path dir =
                    Minecraft.getInstance()
                            .gameDirectory
                            .toPath()
                            .resolve("litematlist")
                            .resolve("project");
            Files.createDirectories(dir);
            String dateStr = new SimpleDateFormat("yyyy-MM-dd_HH.mm.ss").format(new Date());
            String fileName = "material_list_" + dateStr + "." + format;
            Path filePath = dir.resolve(fileName);

            List<MaterialListExporter.Row> exportRows = new ArrayList<>();
            for (MergedRow row : rows) {
                if (currentIgnored.contains(row.key)) continue;
                int have = getPlayerItemCount(row);
                exportRows.add(
                        new MaterialListExporter.Row(
                                row.key,
                                row.name != null ? row.name : "",
                                row.totalCount,
                                Math.max(0, row.totalCount - have),
                                Math.min(have, row.totalCount)));
            }
            String title = "项目'" + projectName + "'材料列表";
            if ("txt".equals(format)) {
                MaterialListExporter.writeTxt(filePath, title, exportRows);
            } else if ("json".equals(format)) {
                MaterialListExporter.writeJson(filePath, projectName, title, exportRows);
            } else {
                MaterialListExporter.writeCsv(filePath, exportRows);
            }

            Minecraft client = Minecraft.getInstance();
            if (client.player != null) {
                String fmt = format.toUpperCase();
                Component link =
//#if MC >= 11904
                        Component.literal(fileName)
//#else
                        //$$ new TextComponent(fileName)
//#endif
                                .withStyle(
                                        style ->
                                                style.withClickEvent(
//#if MC >= 12108
                                                                new ClickEvent.OpenFile(
//#else
                                                                //$$ new ClickEvent(
                                                                        //$$ ClickEvent.Action.OPEN_FILE,
//#endif
                                                                        filePath.toString()))
                                                        .withUnderlined(true)
                                                        .withColor(0x55FFFF));
//#if MC < 12101
                //$$ Component msg =
//#endif
//#if MC >= 12101
                Component msg = Component.literal("§a材料列表已导出为" + fmt + ": ").append(link);
//#elseif MC == 11701
                        //$$ new TranslatableComponent("litematlist.message.exported", fmt).append(link);
//#else
                        //$$ Component.translatable("litematlist.message.exported", fmt).append(link);
//#endif
//#if MC < 260102
                client.player.displayClientMessage(msg, false);
//#else
                //$$ client.player.sendSystemMessage(msg);
//#endif
            }
        } catch (Exception e) {
            LitematListMod.LOGGER.error("导出失败", e);
        }
    }

    /**
     * 绘制悬停提示：内容过长触及屏幕边界时自动换行，避免超出屏幕。
     * 按鼠标位置取较宽一侧的可用宽度，逐字符折行后以多行提示绘制。
     */
//#if MC >= 12001 && MC < 260102
    private void drawWrappedTooltip(GuiGraphics drawContext, String text, int mouseX, int mouseY) {
//#elseif MC < 12001
    //$$ private void drawWrappedTooltip(PoseStack matrices, String text, int mouseX, int mouseY) {
//#else
    //$$ private void drawWrappedTooltip(GuiContext ctx, String text, int mouseX, int mouseY) {
//#endif
        if (text == null || text.isEmpty()) {
            return;
        }
        int available = (mouseX > this.width / 2) ? mouseX - 12 : this.width - mouseX - 12;
        available = Math.max(80, Math.min(available, this.width - 24));
        List<Component> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            line.append(c);
            if (this.font.width(line.toString()) > available && line.length() > 1) {
                line.setLength(line.length() - 1);
//#if MC >= 11904
                lines.add(Component.literal(line.toString()));
//#else
                //$$ lines.add(new TextComponent(line.toString()));
//#endif
                line.setLength(0);
                line.append(c);
            }
        }
        if (line.length() > 0) {
//#if MC >= 11904
            lines.add(Component.literal(line.toString()));
//#else
            //$$ lines.add(new TextComponent(line.toString()));
//#endif
        }
//#if MC >= 12108 && MC < 260102
        drawContext.setComponentTooltipForNextFrame(this.font, lines, mouseX, mouseY);
//#elseif MC < 12001
        //$$ this.renderComponentTooltip(matrices, lines, mouseX, mouseY);
//#elseif MC >= 12001 && MC < 12108
        //$$ drawContext.renderComponentTooltip(this.font, lines, mouseX, mouseY);
//#else
        //$$ ctx.renderTooltip(this.font, lines, mouseX, mouseY);
//#endif
    }

    /** 来源是否来自玩家导入的材料列表文件（txt/json/csv） */
    private static boolean isImportedSource(SourceEntry src) {
        if (src.filePath == null) return false;
        String name = src.filePath.getFileName().toString().toLowerCase(Locale.ROOT);
        return name.endsWith(".txt") || name.endsWith(".json") || name.endsWith(".csv");
    }

    private void editSource(MergedRow row, SourceEntry src) {
        Minecraft.getInstance()
//#if MC < 260102
                .setScreen(
//#else
                //$$ .setScreenAndShow(
//#endif
                        new MaterialAmountInputScreen(
                                this,
                                new ItemStack(row.item),
                                row.name,
                                src.count,
                                0,
                                count -> {
                                    // 多来源逐项修改后，旧的项目总量不能再遮住新数量。
                                    Map<String, Integer> overrides =
                                            MaterialDataStore.materialCountOverrides.get(
                                                    "project:" + projectName);
                                    if (overrides != null) overrides.remove(row.key);
                                    if (src.manualKey != null) {
                                        MaterialDataStore.setManualMaterialCount(
                                                src.manualKey, src.key, count);
                                    } else {
                                        String id =
                                                src.exact
                                                        ? "exact:" + src.key
                                                        : itemKey(src.originalItem);
                                        MaterialDataStore.setMaterialCountOverride(
                                                src.filePath.toString(), id, count);
                                    }
                                    loaded = false;
                                    MaterialListHudRenderer.forceRefreshHud();
                                }));
    }

    private void applyMaterialCountOverride(MergedRow row) {
        if (!Configs.Generic.ALLOW_EDIT_MATERIAL_COUNT.getBooleanValue()) {
            return;
        }
        Integer override =
                MaterialDataStore.getMaterialCountOverride("project:" + projectName, row.key);
        if (override != null) {
            row.totalCount = Math.max(0, override);
        }
    }

    private void loadMergedMaterials() {
        rows.clear();
        Map<String, List<SourceEntry>> sourceMap = new LinkedHashMap<>();
        Map<String, String> itemNames = new HashMap<>();
        Map<String, Item> rowItems = new HashMap<>();
        Map<String, ItemStack> exactStacks = new HashMap<>();
        Map<String, Component> exactTexts = new HashMap<>();
        Set<String> exactKeys = new HashSet<>();
        Map<String, Integer> keyCategory = new HashMap<>(); // 稳定键 → 材料分类（取最早分类）

        for (MaterialListScreen.LoadedEntry entry : projectEntries) {
            Path filePath = entry.filePath();
            if (filePath == null && !entry.manualList) continue;
//#if MC >= 260102
            //$$ String listKey = filePath != null ? filePath.toString() : "manual:" + entry.name();
//#endif
            String listName = entry.name();
            if (MaterialListScreen.isTxtEntry(entry)) listName += "（txt）";
            else if (MaterialListScreen.isJsonEntry(entry)) listName += "（JSON）";
//#if MC < 260102
            String listKey = filePath != null ? filePath.toString() : "manual:" + entry.name();
//#endif

            try {
                for (LitematicReader.MaterialEntry me : UploadedMaterials.fileRows(filePath)) {
                    int count = UploadedMaterials.sourceCount(entry, me);
                    Item item =
                            me.isExact()
                                    ? UploadedMaterials.exactReplacement(filePath, me.blockName())
                                    : MaterialDataStore.getReplacement(filePath, me.item());
                    boolean keepExact = me.isExact() && item == null;
                    if (keepExact) item = me.item();
                    if (item == null || item == Items.AIR) continue;
                    String key = keepExact ? me.blockName() : itemKey(item);
                    String sourceKey = me.isExact() ? me.blockName() : key;
                    ItemStack exactStack = keepExact ? me.toItemStack() : null;
                    sourceMap
                            .computeIfAbsent(key, k -> new ArrayList<>())
                            .add(
                                    new SourceEntry(
                                            listName,
                                            count,
                                            item,
                                            me.item(),
                                            filePath,
                                            sourceKey,
                                            me.isExact(),
                                            exactStack));
                    rowItems.putIfAbsent(key, item);
                    keyCategory.merge(key, me.category(), Math::min);
                    if (keepExact) {
                        exactKeys.add(key);
                        exactStacks.putIfAbsent(key, exactStack);
//#if MC >= 12104
                        exactTexts.putIfAbsent(key, exactStack.getStyledHoverName());
                    } else {
//#else
                        //$$ exactTexts.putIfAbsent(key, exactStack.getHoverName());
                    //$$ } else {
                        //$$ itemNames.putIfAbsent(key, item.getDescription().getString());
//#endif
//#if MC >= 12104 && MC < 260102
                        itemNames.putIfAbsent(key, item.getName().getString());
//#elseif MC >= 260102
                        //$$ itemNames.putIfAbsent(key, item.getName(new ItemStack(item)).getString());
//#endif
                    }
                }
                addManualSources(
                        sourceMap,
                        itemNames,
                        rowItems,
                        keyCategory,
                        listKey,
//#if MC < 260102
                        I18n.tr("litematlist.label.manual_source") + " · " + entry.name());
//#else
                        //$$ I18n.tr("litematlist.label.manual_source") + " - " + entry.name());
//#endif
            } catch (Exception e) {
                LitematListMod.LOGGER.error("合并材料列表失败: {}", filePath, e);
            }
        }

        addManualSources(
                sourceMap,
                itemNames,
                rowItems,
                keyCategory,
                "project:" + projectName,
                I18n.tr("litematlist.label.manual_source"));

        currentIgnored.clear();
        currentPinned.clear();
        for (MaterialListScreen.LoadedEntry entry : projectEntries) {
            Path fp = entry.filePath();
            if (fp == null) continue;
//#if MC < 260102
            for (Item it : MaterialDataStore.getPinnedForPath(fp)) {
//#endif
//#if MC >= 11904 && MC < 12111
                ResourceLocation id = BuiltInRegistries.ITEM.getKey(it);
//#elseif MC == 11701
                //$$ ResourceLocation id = Registry.ITEM.getKey(it);
//#elseif MC == 12111
                //$$ Identifier id = BuiltInRegistries.ITEM.getKey(it);
//#endif
//#if MC < 260102
                if (id != null) currentPinned.add(id.toString());
//#else
            //$$ Set<Item> subPinned = MaterialDataStore.getPinnedForPath(fp);
            //$$ if (subPinned != null) {
                //$$ for (Item it : subPinned) {
                    //$$ Identifier id = BuiltInRegistries.ITEM.getKey(it);
                    //$$ if (id != null) currentPinned.add(id.toString());
                //$$ }
//#endif
            }
            currentPinned.addAll(MaterialDataStore.getExactPinnedForPath(fp));
        }

        Set<String> savedExpanded = new HashSet<>(expandedItems);
        expandedItems.clear();

        for (var entry : sourceMap.entrySet()) {
            String key = entry.getKey();
            List<SourceEntry> sources = entry.getValue();
            int total = sources.stream().mapToInt(s -> s.count).reduce(0, MaterialAmounts::add);
            MergedRow mr;
            if (exactKeys.contains(key)) {
                ItemStack exactStack = exactStacks.get(key);
                Item baseItem = rowItems.get(key);
//#if MC >= 11904
                ItemStack icon =
                        exactStack != null
                                ? exactStack.copyWithCount(total)
                                : new ItemStack(baseItem, total);
//#else
                //$$ ItemStack icon;
                //$$ if (exactStack != null) {
                    //$$ icon = exactStack.copy();
                    //$$ icon.setCount(total);
                //$$ } else {
                    //$$ icon = new ItemStack(baseItem, total);
                //$$ }
//#endif
                mr =
                        new MergedRow(
                                icon,
                                key,
                                key,
                                exactTexts.get(key),
                                total,
                                baseItem,
                                true,
                                exactStack,
                                sources,
                                keyCategory.getOrDefault(
                                        key, LitematicReader.MaterialEntry.CATEGORY_BUILDING));
            } else {
                Item item = rowItems.get(key);
                mr =
                        new MergedRow(
                                new ItemStack(item, total),
                                itemNames.get(key),
                                key,
                                null,
                                total,
                                item,
                                false,
                                null,
                                sources,
                                keyCategory.getOrDefault(
                                        key, LitematicReader.MaterialEntry.CATEGORY_BUILDING));
            }
            if (savedExpanded.contains(key) && sources.size() > 1) {
                mr.expanded = true;
                expandedItems.add(key);
            }
            rows.add(mr);
        }

//#if MC >= 12101
        // 只有所有来源都被忽略的才加入 currentIgnored
//#endif
        for (MergedRow row : rows) {
            if (row.allSourcesIgnored()) currentIgnored.add(row.key);
        }
//#if MC >= 260102
        //$$ // 初始顺序：分类优先（建筑材料→容器数据→实体数据→实体容器数据），组内按总计数量从高到低
//#endif

        for (MergedRow row : rows) {
            row.totalCount = row.getActiveTotal();
            applyMaterialCountOverride(row);
        }
//#if MC < 260102
        // 初始顺序：分类优先（建筑材料→容器数据→实体数据→实体容器数据），组内按总计数量从高到低
//#endif
        rows.sort(
                Comparator.comparingInt((MergedRow r) -> r.category)
                        .thenComparing(
                                Comparator.comparingInt((MergedRow r) -> r.totalCount).reversed()));
    }

//#if MC < 260102
    /** 将某个存储键下的手动添加材料作为来源加入合并表 */
//#endif
    private void addManualSources(
            Map<String, List<SourceEntry>> sourceMap,
            Map<String, String> itemNames,
            Map<String, Item> rowItems,
            Map<String, Integer> keyCategory,
            String manualKey,
            String sourceLabel) {
        Map<String, Integer> manual = MaterialDataStore.getManualMaterials(manualKey);
        for (Map.Entry<String, Integer> e : manual.entrySet()) {
            int count = e.getValue() == null ? 0 : e.getValue();
            if (count <= 0) continue;
            Item item = itemFromId(e.getKey());
            if (item == null || item == Items.AIR) continue;
            String key = e.getKey();
            sourceMap
                    .computeIfAbsent(key, k -> new ArrayList<>())
                    .add(
                            new SourceEntry(
                                    sourceLabel,
                                    count,
                                    item,
                                    item,
                                    null,
                                    key,
                                    false,
                                    null,
                                    manualKey));
//#if MC >= 12104 && MC < 260102
            itemNames.putIfAbsent(key, item.getName().getString());
//#elseif MC < 12104
            //$$ itemNames.putIfAbsent(key, item.getDescription().getString());
//#else
            //$$ itemNames.putIfAbsent(key, item.getName(new ItemStack(item)).getString());
//#endif
            rowItems.putIfAbsent(key, item);
            keyCategory.putIfAbsent(key, LitematicReader.MaterialEntry.CATEGORY_BUILDING);
        }
    }

//#if MC < 260102
    /** 按注册ID解析物品（无效或不存在时返回 null） */
//#endif
    private static Item itemFromId(String itemId) {
        try {
//#if MC < 12111
            ResourceLocation id = ResourceLocation.tryParse(itemId);
//#endif
//#if MC == 11701
            //$$ return id == null ? null : Registry.ITEM.get(id);
//#elseif MC >= 11904 && MC < 12104
            //$$ return id == null ? null : BuiltInRegistries.ITEM.get(id);
//#elseif MC == 12111
            //$$ Identifier id = Identifier.tryParse(itemId);
//#endif
//#if MC >= 12104 && MC < 260102
            return id == null ? null : BuiltInRegistries.ITEM.getValue(id);
//#elseif MC >= 260102
            //$$ return BuiltInRegistries.ITEM
                    //$$ .get(Identifier.parse(itemId))
                    //$$ .map(h -> h.value())
                    //$$ .orElse(null);
//#endif
        } catch (Exception e) {
            return null;
        }
    }

    private static String itemKey(Item item) {
//#if MC >= 11904 && MC < 12111
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
//#elseif MC == 11701
        //$$ ResourceLocation id = Registry.ITEM.getKey(item);
//#else
        //$$ Identifier id = BuiltInRegistries.ITEM.getKey(item);
//#endif
        return id != null ? id.toString() : "";
    }

//#if MC < 260102
    /** 方块选择器选中后：要求输入数量，并写入项目级手动添加材料 */
//#endif
    private void onBlockPicked(BlockState state) {
        if (state == null) return;
        Item item = state.getBlock().asItem();
//#if MC < 260102
        if (item == null || item == Items.AIR) {
            return; // 没有物品形式的方块无法加入材料列表
        }
//#endif
//#if MC >= 11904 && MC < 12111
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
//#elseif MC == 11701
        //$$ ResourceLocation id = Registry.ITEM.getKey(item);
//#elseif MC >= 260102
        //$$ if (item == null || item == Items.AIR) return;
//#endif
//#if MC >= 12111
        //$$ Identifier id = BuiltInRegistries.ITEM.getKey(item);
//#endif
        if (id == null) return;
        String key = id.toString();
        Minecraft.getInstance()
//#if MC < 260102
                .setScreen(
//#else
                //$$ .setScreenAndShow(
//#endif
                        new MaterialAmountInputScreen(
                                this,
                                new ItemStack(item),
//#if MC >= 12104 && MC < 260102
                                item.getName().getString(),
//#elseif MC < 12104
                                //$$ item.getDescription().getString(),
//#else
                                //$$ item.getName(new ItemStack(item)).getString(),
//#endif
                                1,
                                1,
                                amount -> {
                                    MaterialDataStore.addManualMaterial(
                                            "project:" + projectName, key, amount);
                                    expandedItems.remove(key);
                                    this.loaded = false;
                                }));
    }

    private void syncPinToSubLists(String key, boolean pinned) {
        for (MergedRow row : rows) {
            if (row.key.equals(key)) {
                for (SourceEntry src : row.sources) {
                    if (src.manualKey != null) continue;
                    if (src.exact) {
                        // 精确物品：同步到子列表的精确置顶集合
                        Set<String> subExact =
                                MaterialDataStore.getExactPinnedForPath(src.filePath);
                        if (pinned) subExact.add(src.key);
                        else subExact.remove(src.key);
                        continue;
                    }
                    Set<Item> subPinned = MaterialDataStore.getPinnedForPath(src.filePath);
                    if (subPinned != null) {
                        if (pinned) subPinned.add(src.item);
                        else subPinned.remove(src.item);
                    }
                }
                break;
            }
        }
    }

    private void createRowButtons() {
        List<MergedRow> displayRows = getSortedRows();
        // 替换/忽略后可见行数可能减少，夹取 scrollOffset 防止按钮全部消失
        scrollOffset =
                Math.max(0, Math.min(scrollOffset, Math.max(0, displayRows.size() - visibleRows)));
        int maxRenderY = this.height - 45;
        int cumulativeY = LIST_TOP;
        int count = 0;

        for (int i = scrollOffset; i < displayRows.size(); i++) {
            MergedRow row = displayRows.get(i);
            int rowY = cumulativeY;
//#if MC >= 12101
            if (rowY + row.getRowHeight() > maxRenderY) break; // 底部按钮区域，不创建按钮（与 render 一致）
//#else
            //$$ if (rowY + row.getRowHeight() > maxRenderY) break;
//#endif

//#if MC < 260102
            // 修改数量按钮：玩家导入列表来源（编辑总计）/ 仅手动添加来源（编辑手动数量）
//#else
            //$$ // 修改数量按钮（仅当该物品有来自玩家导入材料列表的有效来源；放在「缺失」数量右侧）
//#endif
            if (Configs.Generic.ALLOW_EDIT_MATERIAL_COUNT.getBooleanValue()
                    && row.sources.size() == 1) {
                SourceEntry source = row.sources.get(0);
                int modifyX =
                        this.width
                                - BTN_RIGHT_MARGIN
                                - BTN_IGNORE_W
                                - BTN_GAP
                                - BTN_REPLACE_W
                                - BTN_GAP
                                - BTN_CANCEL_W
                                - BTN_GAP
                                - BTN_IGNORE_W;
                if (modifyX >= colMissX && (source.manualKey != null || isImportedSource(source))) {
                    ButtonGeneric modifyBtn =
                            new ButtonGeneric(
                                    modifyX,
                                    rowY + 1,
                                    BTN_IGNORE_W,
                                    20,
                                    I18n.tr("litematlist.button.modify_count"));
                    modifyBtn.setRenderDefaultBackground(true);
                    if (source.manualKey != null) {
                        this.addButton(
                                modifyBtn,
                                (IButtonActionListener) (b, mb) -> editSource(row, source));
                    } else {
                        this.addButton(
                                modifyBtn,
                                (IButtonActionListener)
                                        (b, mb) ->
                                                Minecraft.getInstance()
//#if MC < 260102
                                                        .setScreen(
//#else
                                                        //$$ .setScreenAndShow(
//#endif
                                                                new MaterialCountEditScreen(
                                                                        this,
                                                                        row.totalCount,
                                                                        newTotal -> {
                                                                            MaterialDataStore
                                                                                    .setMaterialCountOverride(
                                                                                            "project:"
                                                                                                    + projectName,
                                                                                            row.key,
                                                                                            newTotal);
                                                                            loaded = false;
                                                                            MaterialListHudRenderer
                                                                                    .forceRefreshHud();
                                                                        })));
                    }
                }
            }

            if (row.sources.size() > 1) {
//#if MC >= 12101
                // 多来源：展开时显示替换/取消替换和忽略按钮
//#endif
                if (row.expanded) {
                    int subIdx = 0;
                    for (int j = 0; j < row.sources.size(); j++) {
                        SourceEntry src = row.sources.get(j);
                        boolean isIgnored = row.isSourceIgnored(src);
                        if (isIgnored) continue;
                        int subY = rowY + ROW_HEIGHT + subIdx * ROW_HEIGHT;
                        if (subY >= maxRenderY) break;
                        int ignoreX = this.width - BTN_RIGHT_MARGIN - BTN_IGNORE_W - 30;
//#if MC < 260102
                        int replaceX = ignoreX - BTN_REPLACE_W - BTN_GAP;
//#else
                        //$$ int replaceX = ignoreX - BTN_REPLACE_W - 4;
//#endif
                        final MergedRow r = row;
                        final SourceEntry s = src;
                        if (Configs.Generic.ALLOW_EDIT_MATERIAL_COUNT.getBooleanValue()
                                && (src.manualKey != null || isImportedSource(src))) {
                            int modifyX =
                                    replaceX - BTN_CANCEL_W - BTN_GAP - BTN_GAP - BTN_IGNORE_W;
                            if (modifyX >= colMissX) {
                                ButtonGeneric button =
                                        new ButtonGeneric(
                                                modifyX,
                                                subY + 1,
                                                BTN_IGNORE_W,
                                                20,
                                                I18n.tr("litematlist.button.modify_count"));
                                button.setRenderDefaultBackground(true);
                                this.addButton(
                                        button,
                                        (IButtonActionListener) (b, mb) -> editSource(row, src));
                            }
                        }

//#if MC >= 12101
                        if (!src.exact) {
                            if (src.item != src.originalItem) {

                                ButtonGeneric cancelBtn =
                                        new ButtonGeneric(
                                                replaceX,
                                                subY + 1,
                                                BTN_CANCEL_W,
                                                20,
                                                I18n.tr("litematlist.button.cancel_replace"));
                                cancelBtn.setRenderDefaultBackground(true);
                                this.addButton(
                                        cancelBtn,
                                        (IButtonActionListener)
                                                (b, mb) -> restoreSourceReplacement(r, s));
                            } else {

                                ButtonGeneric replaceBtn =
                                        new ButtonGeneric(
                                                replaceX,
                                                subY + 1,
                                                BTN_REPLACE_W,
                                                20,
                                                I18n.tr("litematlist.button.replace"));
                                replaceBtn.setRenderDefaultBackground(true);
                                this.addButton(
                                        replaceBtn,
                                        (IButtonActionListener) (b, mb) -> replaceSource(r, s));
                            }
//#else
                        //$$ if (!src.exact && src.item != src.originalItem) {
//$$
                            //$$ ButtonGeneric cancelBtn =
                                    //$$ new ButtonGeneric(
                                            //$$ replaceX,
                                            //$$ subY + 1,
                                            //$$ BTN_CANCEL_W,
                                            //$$ 20,
                                            //$$ I18n.tr("litematlist.button.cancel_replace"));
                            //$$ cancelBtn.setRenderDefaultBackground(true);
                            //$$ this.addButton(
                                    //$$ cancelBtn,
                                    //$$ (IButtonActionListener)
                                            //$$ (b, mb) -> restoreSourceReplacement(r, s));
                        //$$ } else if (!src.exact) {
//$$
                            //$$ ButtonGeneric replaceBtn =
                                    //$$ new ButtonGeneric(
                                            //$$ replaceX,
                                            //$$ subY + 1,
                                            //$$ BTN_REPLACE_W,
                                            //$$ 20,
                                            //$$ I18n.tr("litematlist.button.replace"));
                            //$$ replaceBtn.setRenderDefaultBackground(true);
                            //$$ this.addButton(
                                    //$$ replaceBtn,
                                    //$$ (IButtonActionListener) (b, mb) -> replaceSource(r, s));
//#endif
                        }

                        ButtonGeneric ignoreBtn =
                                new ButtonGeneric(
                                        ignoreX,
                                        subY + 1,
                                        BTN_IGNORE_W + 30,
                                        20,
                                        I18n.tr("litematlist.button.ignore"));
                        ignoreBtn.setRenderDefaultBackground(true);
                        this.addButton(
                                ignoreBtn, (IButtonActionListener) (b, mb) -> ignoreSource(s));
                        subIdx++;
                    }
                }
            } else {
//#if MC >= 12101
                // 单来源：显示替换/取消替换和忽略按钮
//#else
//$$
//#endif
                SourceEntry src = row.sources.get(0);
                int ignoreX = this.width - BTN_RIGHT_MARGIN - BTN_IGNORE_W;
//#if MC < 260102
                int replaceX = ignoreX - BTN_REPLACE_W - BTN_GAP;
//#else
                //$$ int replaceX = ignoreX - BTN_REPLACE_W - 4;
//#endif
                final MergedRow r = row;
                final SourceEntry s = src;

//#if MC >= 12101
                // 替换/取消替换按钮（精确物品不支持按物品替换，隐藏）
                if (!src.exact) {
                    if (src.item != src.originalItem) {
                        ButtonGeneric cancelBtn =
                                new ButtonGeneric(
                                        replaceX,
                                        rowY + 1,
                                        BTN_CANCEL_W,
                                        20,
                                        I18n.tr("litematlist.button.cancel_replace"));
                        cancelBtn.setRenderDefaultBackground(true);
                        this.addButton(
                                cancelBtn,
                                (IButtonActionListener) (b, mb) -> restoreSourceReplacement(r, s));
                    } else {
                        ButtonGeneric replaceBtn =
                                new ButtonGeneric(
                                        replaceX,
                                        rowY + 1,
                                        BTN_REPLACE_W,
                                        20,
                                        I18n.tr("litematlist.button.replace"));
                        replaceBtn.setRenderDefaultBackground(true);
                        this.addButton(
                                replaceBtn, (IButtonActionListener) (b, mb) -> replaceSource(r, s));
                    }
//#else
                //$$ if (!src.exact && src.item != src.originalItem) {
                    //$$ ButtonGeneric cancelBtn =
                            //$$ new ButtonGeneric(
                                    //$$ replaceX,
                                    //$$ rowY + 1,
                                    //$$ BTN_CANCEL_W,
                                    //$$ 20,
                                    //$$ I18n.tr("litematlist.button.cancel_replace"));
                    //$$ cancelBtn.setRenderDefaultBackground(true);
                    //$$ this.addButton(
                            //$$ cancelBtn,
                            //$$ (IButtonActionListener) (b, mb) -> restoreSourceReplacement(r, s));
                //$$ } else if (!src.exact) {
                    //$$ ButtonGeneric replaceBtn =
                            //$$ new ButtonGeneric(
                                    //$$ replaceX,
                                    //$$ rowY + 1,
                                    //$$ BTN_REPLACE_W,
                                    //$$ 20,
                                    //$$ I18n.tr("litematlist.button.replace"));
                    //$$ replaceBtn.setRenderDefaultBackground(true);
                    //$$ this.addButton(
                            //$$ replaceBtn, (IButtonActionListener) (b, mb) -> replaceSource(r, s));
//#endif
                }

                if (!(allowPin && currentPinned.contains(row.key))) {
                    ButtonGeneric ignoreBtn =
                            new ButtonGeneric(
                                    ignoreX,
                                    rowY + 1,
                                    BTN_IGNORE_W,
                                    20,
                                    I18n.tr("litematlist.button.ignore"));
                    ignoreBtn.setRenderDefaultBackground(true);
                    this.addButton(ignoreBtn, (IButtonActionListener) (b, mb) -> ignoreSource(src));
                }
            }

            cumulativeY += row.getRowHeight();
            count++;
            if (count >= visibleRows) break;
        }
    }

    private void ignoreSource(SourceEntry source) {
        source.setIgnored(true);
        MaterialDataStore.savePersistence();
        ignoreJustClicked = true;
        loaded = false;
        MaterialListHudRenderer.forceRefreshHud();
        initGui();
    }

    private void replaceSource(MergedRow parent, SourceEntry source) {
        Minecraft.getInstance()
//#if MC < 260102
                .setScreen(
//#else
                //$$ .setScreenAndShow(
//#endif
                        new BlockPickerScreen(
                                this,
                                newItem -> {
                                    if (source.manualKey != null) {
                                        String newId = itemKey(newItem);
                                        if (!newId.isEmpty()) {
                                            MaterialDataStore.moveManualMaterial(
                                                    source.manualKey, source.key, newId);
                                        }
                                    } else {
                                        MaterialDataStore.setReplacement(
                                                source.filePath, source.originalItem, newItem);
                                    }
                                    MaterialDataStore.savePersistence();
                                    loaded = false;
                                    MaterialListHudRenderer.refreshHud();
                                    initGui();
                                }));
    }

    private void restoreSourceReplacement(MergedRow parent, SourceEntry source) {
        MaterialDataStore.removeReplacement(source.filePath, source.originalItem);
        MaterialDataStore.savePersistence();
        loaded = false;
        MaterialListHudRenderer.refreshHud();
        initGui();
    }

    /** 搜索文本变化统一回调：任意输入路径（打字/粘贴/IME 提交）都会刷新过滤结果 */
    private void onSearchChanged(String text) {
//#if MC < 260102
        if (updatingSearchField) return; // 程序性 setText 的回调直接忽略
        if (text.equals(this.searchText)) return; // 相同文本不再重建，防止 setText 触发监听器造成无限递归
//#else
        //$$ if (text.equals(this.searchText)) return; // 相同文本不再重建，防止 setValue 触发 responder 造成无限递归
//#endif
        this.searchText = text;
//#if MC < 260200
        scrollOffset = 0;
//#endif
        initGui();
    }

    private List<MergedRow> getVisibleRowsOnly() {
        List<MergedRow> visible = new ArrayList<>();
        for (MergedRow row : rows) {
            if (row.hasActiveSources()) {
                if (hideNoMissing) {
                    if (row.totalCount - getPlayerItemCount(row) <= 0) continue;
                }
//#if MC >= 12101
                // 搜索过滤（中文名/拼音全拼/拼音首字母/英文ID），直接读输入框实时文本
//#else
                //$$ // 搜索过滤（中文名/拼音全拼/拼音首字母/英文ID）
//#endif
                if (searchActive) {
                    String query = searchField != null ? searchField.getValue() : searchText;
                    if (!query.isEmpty()) {
                        String itemId = row.key;
                        if (!PinyinSearch.matches(query, row.name, itemId)) continue;
                    }
                }
                visible.add(row);
            }
        }
        if (allowPin && !currentPinned.isEmpty()) {
            List<MergedRow> pinned = new ArrayList<>();
            List<MergedRow> unpinned = new ArrayList<>();
            for (MergedRow row : visible) {
                if (currentPinned.contains(row.key)) pinned.add(row);
                else unpinned.add(row);
            }
            pinned.addAll(unpinned);
            visible = pinned;
        }
        return visible;
    }

    private int getPlayerItemCount(Item item) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) return 0;
        int count = 0;
        for (int i = 0; i < 36; i++) {
            ItemStack stack = client.player.getInventory().getItem(i);
            if (stack.isEmpty()) continue;
            if (stack.getItem() == item) {
                count += stack.getCount();
            } else if (InventoryUtils.shulkerBoxHasItems(stack)) {
                for (ItemStack boxStack : InventoryUtils.getStoredItems(stack)) {
                    if (boxStack.getItem() == item) {
                        count += boxStack.getCount();
                    }
                }
            }
        }
        return count;
    }

    /** 计算行的已有数量：精确物品按「物品+组件」精确匹配，普通物品按物品类型匹配 */
    private int getPlayerItemCount(MergedRow row) {
        int have = 0;
        // 「是否计算背包数据」关闭后不再统计玩家背包，只统计备货区域
        if (Configs.FeatureToggles.COUNT_INVENTORY_MATERIALS.getBooleanValue()) {
            if (row.exact && row.exactStack != null && !row.exactStack.isEmpty()) {
                have = getExactPlayerCount(row.exactStack);
            } else {
                have = getPlayerItemCount(row.item);
            }
        }
        // 已绑定到本项目（或其子材料列表）的备货区域，其容器缓存也计入「已有」
        have +=
                StockingManager.getCountForProject(
                        projectName, projectEntries, row.item, row.exact ? row.exactStack : null);
        return have;
    }

//#if MC >= 12101
    /** 玩家背包中与目标堆叠「物品+组件」完全一致的数量（含潜影盒内部） */
//#else
    //$$ /** 玩家背包中与目标堆叠「物品+NBT 数据」完全一致（忽略数量）的数量（含潜影盒内部） */
//#endif
    private int getExactPlayerCount(ItemStack target) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) return 0;
        int count = 0;
        for (int i = 0; i < 36; i++) {
            ItemStack stack = client.player.getInventory().getItem(i);
            if (stack.isEmpty()) continue;
//#if MC >= 12101
            if (ItemStack.isSameItemSameComponents(stack, target)) {
//#else
            //$$ if (ItemStack.isSameItemSameTags(stack, target)) {
//#endif
                count += stack.getCount();
            } else if (InventoryUtils.shulkerBoxHasItems(stack)) {
                for (ItemStack boxStack : InventoryUtils.getStoredItems(stack)) {
//#if MC >= 12101
                    if (ItemStack.isSameItemSameComponents(boxStack, target)) {
//#else
                    //$$ if (ItemStack.isSameItemSameTags(boxStack, target)) {
//#endif
                        count += boxStack.getCount();
                    }
                }
            }
        }
        return count;
    }

    private String formatCountTooltip(int count) {
        int shulker = count / 1728;
        int remainder = count % 1728;
        int stacks = remainder / 64;
        int items = remainder % 64;
        double shulkerFloat = (double) count / 1728.0;
        return String.format(
                "%d = %d×1728 + %d×64 + %d  |  %d×64+%d  |  %.2f 潜影盒",
                count, shulker, stacks, items, shulker * 27 + stacks, items, shulkerFloat);
    }

//#if MC >= 260102
    //$$ /** 绘制简易悬停提示框（26.x 无原生 tooltip API，统一手绘黑框+白字） */
    //$$ private void drawTooltipBox(GuiContext ctx, String tip, int mouseX, int mouseY) {
        //$$ int tipW = this.font.width(tip) + 8;
        //$$ int tipH = 16;
        //$$ int tipX = mouseX + 12;
        //$$ int tipY = mouseY - 20;
        //$$ if (tipX + tipW > this.width) tipX = this.width - tipW - 4;
        //$$ if (tipY < 4) tipY = mouseY + 16;
        //$$ ctx.fill(tipX, tipY, tipX + tipW, tipY + tipH, 0xCC000000);
        //$$ ctx.fill(tipX + 1, tipY + 1, tipX + tipW - 1, tipY + tipH - 1, 0xCC333333);
        //$$ ctx.drawString(this.font, tip, tipX + 4, tipY + 4, 0xFFFFFFFF);
    //$$ }
//$$
//#endif
    private void calculateColumnPositions() {
        int maxTotalWidth = this.font.width(I18n.tr("litematlist.header.total"));
        int maxHaveWidth = this.font.width(I18n.tr("litematlist.header.have"));
        int maxMissWidth = this.font.width(I18n.tr("litematlist.header.missing"));
        int maxNameWidth = this.font.width(I18n.tr("litematlist.header.item"));

        for (MergedRow row : rows) {
            int nameW = this.font.width(row.name);
            if (row.exact) nameW = Math.min(nameW, MAX_PROJECT_NAME_WIDTH);
            maxNameWidth = Math.max(maxNameWidth, nameW);
            maxTotalWidth =
                    Math.max(maxTotalWidth, this.font.width(String.valueOf(row.totalCount)));
        }
        int nameEndX = 35 + maxNameWidth + 20;
        colTotalX = nameEndX + 24;
        colHaveX = colTotalX + maxTotalWidth + 24;
        colMissX = colHaveX + maxHaveWidth + 24;
    }

    private List<MergedRow> getSortedRows() {
        List<MergedRow> visible = getVisibleRowsOnly();
        if (allowPin && !currentPinned.isEmpty()) {
            List<MergedRow> pinned = new ArrayList<>();
            List<MergedRow> unpinned = new ArrayList<>();
            for (MergedRow row : visible) {
                if (currentPinned.contains(row.key)) pinned.add(row);
                else unpinned.add(row);
            }
            pinned.addAll(unpinned);
            return pinned;
        }
        return visible;
//#if MC < 260102
    }

    private List<MergedRow> sortRowList(List<MergedRow> list) {
        Comparator<MergedRow> cmp =
                switch (sortMode) {
                    case TOTAL_DESC ->
                            Comparator.comparingInt((MergedRow r) -> r.totalCount).reversed();
                    case TOTAL_ASC -> Comparator.comparingInt(r -> r.totalCount);
                    case HAVE_DESC ->
                            Comparator.comparingInt((MergedRow r) -> getPlayerItemCount(r))
                                    .reversed();
                    case HAVE_ASC -> Comparator.comparingInt(r -> getPlayerItemCount(r));
                    case MISS_DESC ->
                            Comparator.comparingInt(
                                            (MergedRow r) ->
                                                    Math.max(
                                                            0,
                                                            r.totalCount - getPlayerItemCount(r)))
                                    .reversed();
                    case MISS_ASC ->
                            Comparator.comparingInt(
                                    r -> Math.max(0, r.totalCount - getPlayerItemCount(r)));
                    default -> null;
                };
        if (cmp == null) return list;
        list.sort(cmp);
        return list;
//#endif
    }

    private void handleHeaderClick(double mouseX, double mouseY) {
        if (mouseY < HEADER_Y || mouseY > HEADER_Y + HEADER_HEIGHT) return;
        SortMode newMode;
        if (mouseX >= colTotalX - 20 && mouseX <= colTotalX + 30)
            newMode =
                    (sortMode == SortMode.TOTAL_DESC)
                            ? SortMode.TOTAL_ASC
                            : (sortMode == SortMode.TOTAL_ASC)
                                    ? SortMode.NONE
                                    : SortMode.TOTAL_DESC;
        else if (mouseX >= colHaveX - 20 && mouseX <= colHaveX + 30)
            newMode =
                    (sortMode == SortMode.HAVE_DESC)
                            ? SortMode.HAVE_ASC
                            : (sortMode == SortMode.HAVE_ASC) ? SortMode.NONE : SortMode.HAVE_DESC;
        else if (mouseX >= colMissX - 20 && mouseX <= colMissX + 30)
            newMode =
                    (sortMode == SortMode.MISS_DESC)
                            ? SortMode.MISS_ASC
                            : (sortMode == SortMode.MISS_ASC) ? SortMode.NONE : SortMode.MISS_DESC;
        else return;
        sortMode = newMode;
        MaterialDataStore.persistedProjectSortMode = sortMode.name();
        MaterialDataStore.savePersistence();
        if (newMode != SortMode.NONE) {
            // 一次性排序：将 rows 按当前模式排序
            Comparator<MergedRow> cmp = sortComparator(newMode);
            if (cmp != null) rows.sort(cmp);
        }
        initGui();
    }

    private Comparator<MergedRow> sortComparator(SortMode mode) {
        return switch (mode) {
            case TOTAL_DESC -> Comparator.comparingInt((MergedRow r) -> r.totalCount).reversed();
            case TOTAL_ASC -> Comparator.comparingInt(r -> r.totalCount);
            case HAVE_DESC ->
                    Comparator.comparingInt((MergedRow r) -> getPlayerItemCount(r)).reversed();
            case HAVE_ASC -> Comparator.comparingInt(r -> getPlayerItemCount(r));
            case MISS_DESC ->
                    Comparator.comparingInt(
                                    (MergedRow r) ->
                                            Math.max(0, r.totalCount - getPlayerItemCount(r)))
                            .reversed();
            case MISS_ASC ->
                    Comparator.comparingInt(r -> Math.max(0, r.totalCount - getPlayerItemCount(r)));
            default -> null;
        };
    }

    @Override
//#if MC >= 12001 && MC < 260102
    public void render(GuiGraphics drawContext, int mouseX, int mouseY, float partialTicks) {
//#elseif MC < 12001
    //$$ public void render(PoseStack matrices, int mouseX, int mouseY, float partialTicks) {
        //$$ this.renderBackground(matrices);
//#endif
//#if MC >= 12101 && MC < 260102
        this.renderBackground(drawContext, mouseX, mouseY, partialTicks);
//#elseif MC == 12001
        //$$ this.renderBackground(drawContext);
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

        if (rows.isEmpty()) {
//#if MC >= 12001 && MC < 260102
            drawContext.drawCenteredString(
//#elseif MC < 12001
            //$$ this.font.drawShadow(
                    //$$ matrices,
//#else
            //$$ ctx.drawCenteredString(
//#endif
//#if MC >= 12001
                    this.font,
//#endif
                    I18n.tr("litematlist.error.no_data"),
//#if MC >= 12001
                    this.width / 2,
//#else
                    //$$ this.width / 2 - this.font.width(I18n.tr("litematlist.error.no_data")) / 2,
//#endif
                    this.height / 2 - 10,
                    0xFFFFFFFF);
//#if MC >= 12001 && MC < 260102
            super.render(drawContext, mouseX, mouseY, partialTicks);
//#elseif MC < 12001
            //$$ super.render(matrices, mouseX, mouseY, partialTicks);
//#elseif MC >= 260102 && MC < 260400
            //$$ super.extractRenderState(gfx, mouseX, mouseY, partialTicks);
//#else
            //$$ super.extractRenderState(gfx);
//#endif
            return;
        }

        List<MergedRow> displayRows = getSortedRows();
        int listRight = this.width - 8;
//#if MC >= 12101
        int maxRenderY = this.height - 45; // 底部按钮区域上方，不渲染到此行以下
//#else
        //$$ int maxRenderY = this.height - 45;
//#endif
        int listBottom = LIST_TOP;
        int cumulativeY = LIST_TOP;
        int count = 0;
        for (int i = scrollOffset; i < displayRows.size() && count < visibleRows; i++) {
            int rowH = displayRows.get(i).getRowHeight();
            if (cumulativeY + rowH > maxRenderY) break;
            cumulativeY += rowH;
            count++;
        }
        listBottom = cumulativeY;
//#if MC >= 12001 && MC < 260102
        drawContext.fill(8, LIST_TOP - 2, listRight, listBottom + 2, 0x40000000);
//#elseif MC < 12001
        //$$ GuiComponent.fill(matrices, 8, LIST_TOP - 2, listRight, listBottom + 2, 0x40000000);
//#else
        //$$ ctx.fill(8, LIST_TOP - 2, listRight, listBottom + 2, 0x40000000);
//#endif

        hoveredRow = -1;
        hoveredColumn = -1;
        cumulativeY = LIST_TOP;
        count = 0;

        for (int i = scrollOffset; i < displayRows.size() && count < visibleRows; i++) {
            MergedRow row = displayRows.get(i);
            int rowY = cumulativeY;
            int rowH = row.getRowHeight();
            if (rowY + rowH > maxRenderY) break;

//#if MC >= 12101
            // 主行高亮（仅覆盖第一行，不含子项）
            if (mouseX >= 10
                    && mouseX <= listRight
                    && mouseY >= rowY
                    && mouseY < rowY + ROW_HEIGHT) {
//#else
            //$$ if (mouseX >= 10 && mouseX <= listRight && mouseY >= rowY && mouseY < rowY + rowH) {
//#endif
                hoveredRow = i;

                int totalW = this.font.width(String.valueOf(row.totalCount));
                int haveW = this.font.width(String.valueOf(getPlayerItemCount(row)));
                int missW =
                        this.font.width(
                                String.valueOf(
                                        Math.max(0, row.totalCount - getPlayerItemCount(row))));
                if (mouseX >= colTotalX - 10 && mouseX <= colTotalX + totalW + 10)
                    hoveredColumn = 0;
                else if (mouseX >= colHaveX - 10 && mouseX <= colHaveX + haveW + 10)
                    hoveredColumn = 1;
                else if (mouseX >= colMissX - 10 && mouseX <= colMissX + missW + 10)
                    hoveredColumn = 2;
//#if MC < 12101
            //$$ }
            //$$ if ((i - scrollOffset) % 2 == 0) {
//#endif
//#if MC >= 12101
            } else if ((i - scrollOffset) % 2 == 0) {
//#elseif MC < 12001
                //$$ GuiComponent.fill(matrices, 10, rowY, listRight, rowY + ROW_HEIGHT, 0x10FFFFFF);
//#endif
//#if MC >= 12001 && MC < 260102
                drawContext.fill(10, rowY, listRight, rowY + ROW_HEIGHT, 0x10FFFFFF);
//#endif
//#if MC < 260102
            }

//#endif
//#if MC >= 12101 && MC < 260102
            // 子项独立高亮检测（不在这里绘制，在 super.render 之后绘制以覆盖按钮区域）
//#elseif MC >= 260102
                //$$ ctx.fill(10, rowY, listRight, rowY + ROW_HEIGHT, 0x10FFFFFF);
            //$$ }
//$$
            //$$ // 子项独立高亮检测（不在这里绘制，在 super.extractRenderState 之后绘制以覆盖按钮区域）
//#endif
            if (row.expanded) {
                int subIdx = 0;
                for (int j = 0; j < row.sources.size(); j++) {
                    if (row.isSourceIgnored(row.sources.get(j))) continue;
                    int subY = rowY + ROW_HEIGHT + subIdx * ROW_HEIGHT;
                    boolean subHovered =
                            mouseX >= 10
                                    && mouseX <= listRight
                                    && mouseY >= subY
                                    && mouseY < subY + ROW_HEIGHT;
                    if (subHovered) {
                        hoveredRow = i;
                    }
                    subIdx++;
                }
            }

            cumulativeY += rowH;
            count++;
        }

//#if MC >= 12001 && MC < 260102
        drawContext.fill(8, HEADER_Y, listRight, HEADER_Y + HEADER_HEIGHT, 0x60000000);
        super.render(drawContext, mouseX, mouseY, partialTicks);
//#elseif MC < 12001
        //$$ GuiComponent.fill(matrices, 8, HEADER_Y, listRight, HEADER_Y + HEADER_HEIGHT, 0x60000000);
        //$$ super.render(matrices, mouseX, mouseY, partialTicks);
//#else
        //$$ ctx.fill(8, HEADER_Y, listRight, HEADER_Y + HEADER_HEIGHT, 0x60000000);
//#endif
//#if MC >= 260102 && MC < 260400
        //$$ super.extractRenderState(gfx, mouseX, mouseY, partialTicks);
//#elseif MC == 260400
        //$$ super.extractRenderState(gfx);
//#endif

        if (!hideBtnLabel.isEmpty()) {
            int colonIdx = hideBtnLabel.indexOf("：");
//#if MC >= 12101
            if (colonIdx < 0) colonIdx = hideBtnLabel.indexOf(":");
//#else
            //$$ if (colonIdx < 0) colonIdx = hideBtnLabel.indexOf("：");
            //$$ if (colonIdx < 0) colonIdx = hideBtnLabel.indexOf("：");
//#endif
            if (colonIdx > 0) {
                String prefix = hideBtnLabel.substring(0, colonIdx + 1);
                String status = hideBtnLabel.substring(colonIdx + 1);
//#if MC >= 12001 && MC < 260102
                drawContext.drawString(this.font, prefix, hideBtnX + 4, hideBtnY + 5, 0xFFFFFFFF);
                drawContext.drawString(
//#elseif MC < 12001
                //$$ this.font.drawShadow(matrices, prefix, hideBtnX + 4, hideBtnY + 5, 0xFFFFFFFF);
                //$$ this.font.drawShadow(
                        //$$ matrices,
//#else
                //$$ ctx.drawString(this.font, prefix, hideBtnX + 4, hideBtnY + 5, 0xFFFFFFFF);
                //$$ ctx.drawString(
//#endif
//#if MC >= 12001
                        this.font,
//#endif
                        status,
                        hideBtnX + 4 + this.font.width(prefix),
                        hideBtnY + 5,
                        hideNoMissing ? 0xFF55FF55 : 0xFFFF5555);
            }
        }
        if (!pinBtnLabel.isEmpty()) {
            int colonIdx = pinBtnLabel.indexOf("：");
//#if MC >= 12101
            if (colonIdx < 0) colonIdx = pinBtnLabel.indexOf(":");
//#else
            //$$ if (colonIdx < 0) colonIdx = pinBtnLabel.indexOf("：");
            //$$ if (colonIdx < 0) colonIdx = pinBtnLabel.indexOf("：");
//#endif
            if (colonIdx > 0) {
                String prefix = pinBtnLabel.substring(0, colonIdx + 1);
                String status = pinBtnLabel.substring(colonIdx + 1);
//#if MC >= 12001 && MC < 260102
                drawContext.drawString(this.font, prefix, pinBtnX + 4, pinBtnY + 5, 0xFFFFFFFF);
                drawContext.drawString(
//#elseif MC < 12001
                //$$ this.font.drawShadow(matrices, prefix, pinBtnX + 4, pinBtnY + 5, 0xFFFFFFFF);
                //$$ this.font.drawShadow(
                        //$$ matrices,
//#else
                //$$ ctx.drawString(this.font, prefix, pinBtnX + 4, pinBtnY + 5, 0xFFFFFFFF);
                //$$ ctx.drawString(
//#endif
//#if MC >= 12001
                        this.font,
//#endif
                        status,
                        pinBtnX + 4 + this.font.width(prefix),
                        pinBtnY + 5,
                        allowPin ? 0xFF55FF55 : 0xFFFF5555);
            }
        }

//#if MC >= 12101
        // 在按钮上方绘制悬停高亮（覆盖整行包括按钮区域）
//#endif
        if (hoveredRow >= 0 && hoveredRow < displayRows.size()) {
            MergedRow hovered = displayRows.get(hoveredRow);
            int hoverY = LIST_TOP;
            for (int i = scrollOffset; i < hoveredRow && i < displayRows.size(); i++) {
                hoverY += displayRows.get(i).getRowHeight();
            }
            int hoverH = ROW_HEIGHT;
//#if MC < 12101
            //$$ int cumulativeY2 = LIST_TOP;
            //$$ for (int i = scrollOffset; i < hoveredRow && i < displayRows.size(); i++) {
                //$$ cumulativeY2 += displayRows.get(i).getRowHeight();
            //$$ }
            //$$ int mainRowY = cumulativeY2;
            //$$ int subIdx = 0;
            //$$ for (int j = 0; j < hovered.sources.size(); j++) {
                //$$ if (hovered.isSourceIgnored(hovered.sources.get(j))) continue;
                //$$ int subY = mainRowY + ROW_HEIGHT + subIdx * ROW_HEIGHT;
                //$$ if (mouseY >= subY && mouseY < subY + ROW_HEIGHT) {
                    //$$ hoverY = subY;
                    //$$ hoverH = ROW_HEIGHT;
                    //$$ break;
                //$$ }
                //$$ subIdx++;
            //$$ }
//#endif
//#if MC >= 12101
            // 如果鼠标悬停在子项上，计算子项位置
            if (hovered.expanded) {
                int cumulativeY2 = LIST_TOP;
                for (int i = scrollOffset; i < hoveredRow && i < displayRows.size(); i++) {
                    cumulativeY2 += displayRows.get(i).getRowHeight();
                }
                int mainRowY = cumulativeY2;
                int subIdx = 0;
                for (int j = 0; j < hovered.sources.size(); j++) {
                    if (hovered.isSourceIgnored(hovered.sources.get(j))) continue;
                    int subY = mainRowY + ROW_HEIGHT + subIdx * ROW_HEIGHT;
                    if (mouseY >= subY && mouseY < subY + ROW_HEIGHT) {
                        hoverY = subY;
                        hoverH = ROW_HEIGHT;
                        break;
                    }
                    subIdx++;
                }
            }
            // 使用 this.width 覆盖整个屏幕宽度，确保按钮区域也被高亮
//#elseif MC < 12001
            //$$ GuiComponent.fill(matrices, 10, hoverY, this.width - 8, hoverY + hoverH, 0x40FFFFFF);
//#endif
//#if MC >= 12001 && MC < 260102
            drawContext.fill(10, hoverY, this.width - 8, hoverY + hoverH, 0x40FFFFFF);
//#elseif MC >= 260102
            //$$ ctx.fill(10, hoverY, this.width - 8, hoverY + hoverH, 0x40FFFFFF);
//#endif
        }

        cumulativeY = LIST_TOP;
        count = 0;
        int maxIdx = Math.min(displayRows.size(), scrollOffset + visibleRows);
        String hoveredFullName = null;
        ItemStack hoveredExactStack = null;
        String hoveredItemId = null; // 悬停普通物品图标时显示的物品ID

        for (int i = scrollOffset; i < maxIdx; i++) {
            MergedRow row = displayRows.get(i);
            int rowY = cumulativeY;
            int rowH = row.getRowHeight();
            if (rowY + rowH > maxRenderY) break;
            int iconX = 15, nameX = 35;

            if (allowPin) {
                boolean isPinned = currentPinned.contains(row.key);
                boolean pinHovered =
                        mouseX >= 15
                                && mouseX <= 31
                                && mouseY >= rowY
                                && mouseY < rowY + ROW_HEIGHT;
//#if MC < 12111
                ResourceLocation pinTexture =
//#else
                //$$ Identifier pinTexture =
//#endif
                        isPinned
                                ? (pinHovered ? PIN_HOVERED_FAVORITE : PIN_FAVORITE)
                                : (pinHovered ? PIN_HOVERED_EMPTY : PIN_EMPTY);
//#if MC >= 12104 && MC < 260102
                drawContext.blit(
//#elseif MC < 12001
                //$$ RenderSystem.setShaderTexture(0, pinTexture);
                //$$ GuiComponent.blit(matrices, 15, rowY + 2, 0.0f, 0.0f, 16, 16, 16, 16);
//#elseif MC >= 12001 && MC < 12104
                //$$ drawContext.blit(pinTexture, 15, rowY + 2, 0.0f, 0.0f, 16, 16, 16, 16);
//#endif
//#if MC >= 12108 && MC < 260102
                        RenderPipelines.GUI_TEXTURED,
//#elseif MC == 12104
                        //$$ RenderType::guiTextured,
//#endif
//#if MC >= 12104 && MC < 260102
                        pinTexture,
                        15,
                        rowY + 2,
                        0.0f,
                        0.0f,
                        16,
                        16,
                        16,
                        16);
//#elseif MC >= 260102
                //$$ drawTextureIcon(ctx, pinTexture, 15, rowY + 2, 16, 16);
//#endif
                iconX = 33;
                nameX = 53;
            }

//#if MC >= 12001 && MC < 260102
            drawContext.renderItem(row.itemStack, iconX, rowY + 2);
//#elseif MC == 11701
            //$$ MaterialDetailScreen.drawVanillaItemIcon(row.itemStack, iconX, rowY + 2);
//#elseif MC == 11904
            //$$ Minecraft.getInstance()
                    //$$ .getItemRenderer()
                    //$$ .renderAndDecorateFakeItem(matrices, row.itemStack, iconX, rowY + 2);
//#else
            //$$ ctx.renderItem(row.itemStack, iconX, rowY + 2);
//#endif
            // 精确物品使用带样式文本渲染（自定义名自动斜体、稀有度颜色）；过长时截断，悬停显示完整精确ID
            String nameStr = row.displayText != null ? row.displayText.getString() : row.name;
            boolean nameTruncated = this.font.width(nameStr) > MAX_PROJECT_NAME_WIDTH;
            if (nameTruncated)
                nameStr = TextWidthUtils.truncateByWidth(nameStr, MAX_PROJECT_NAME_WIDTH);
//#if MC >= 12001 && MC < 260102
            drawContext.drawString(this.font, nameStr, nameX, rowY + 5, 0xFFFFFFFF);
//#elseif MC < 12001
            //$$ this.font.drawShadow(matrices, nameStr, nameX, rowY + 5, 0xFFFFFFFF);
//#else
            //$$ ctx.drawString(this.font, nameStr, nameX, rowY + 5, 0xFFFFFFFF);
//#endif
            if ((row.exact || nameTruncated)
                    && mouseX >= nameX
                    && mouseX < nameX + MAX_PROJECT_NAME_WIDTH
                    && mouseY >= rowY
                    && mouseY < rowY + ROW_HEIGHT) {
                hoveredFullName = row.name;
            }
            // 精确物品图标悬停：显示物品悬浮提示（如带纹饰陶罐的名称+四行瓦片信息）
            if (row.exact
                    && mouseX >= iconX
                    && mouseX < iconX + 16
                    && mouseY >= rowY + 2
                    && mouseY < rowY + 18) {
                hoveredExactStack = row.itemStack;
            }
            // 普通物品图标悬停：显示对应物品ID（精确物品保留原有物品预览提示）
            if (!row.exact
                    && mouseX >= iconX
                    && mouseX < iconX + 16
                    && mouseY >= rowY + 2
                    && mouseY < rowY + 18) {
//#if MC >= 11904
                hoveredItemId = BuiltInRegistries.ITEM.getKey(row.item).toString();
//#else
                //$$ hoveredItemId = Registry.ITEM.getKey(row.item).toString();
//#endif
            }
//#if MC >= 12001 && MC < 260102
            drawContext.drawString(
//#elseif MC < 12001
            //$$ this.font.drawShadow(
                    //$$ matrices, String.valueOf(row.totalCount), colTotalX, rowY + 5, 0xFFFFFFFF);
//#else
            //$$ ctx.drawString(
//#endif
//#if MC >= 12001
                    this.font, String.valueOf(row.totalCount), colTotalX, rowY + 5, 0xFFFFFFFF);
//#endif
            int haveCount = getPlayerItemCount(row);
//#if MC >= 12001 && MC < 260102
            drawContext.drawString(
                    this.font, String.valueOf(haveCount), colHaveX, rowY + 5, 0xFFFFFFFF);
//#elseif MC < 12001
            //$$ this.font.drawShadow(
                    //$$ matrices, String.valueOf(haveCount), colHaveX, rowY + 5, 0xFFFFFFFF);
//#else
            //$$ ctx.drawString(this.font, String.valueOf(haveCount), colHaveX, rowY + 5, 0xFFFFFFFF);
//#endif
            int missCount = Math.max(0, row.totalCount - haveCount);
            int missColor =
                    missCount == 0
                            ? 0xFF55FF55
                            : (haveCount >= missCount ? 0xFFFFAA00 : 0xFFFF5555);
//#if MC >= 12001 && MC < 260102
            drawContext.drawString(
                    this.font, String.valueOf(missCount), colMissX, rowY + 5, missColor);
//#elseif MC < 12001
            //$$ this.font.drawShadow(
                    //$$ matrices, String.valueOf(missCount), colMissX, rowY + 5, missColor);
//#else
            //$$ ctx.drawString(this.font, String.valueOf(missCount), colMissX, rowY + 5, missColor);
//#endif

//#if MC >= 12101
            // 展开/折叠图标（居中于移除按钮中轴, 无按钮背景）
//#endif
            if (row.sources.size() > 1) {
//#if MC >= 12101
                int removeCenterX = this.width - 12 - 25; // 移除按钮宽50, 中轴
//#else
                //$$ int removeCenterX = this.width - 12 - 25;
//#endif
                int expandX = removeCenterX - EXPAND_ICON_SIZE / 2;
                boolean expHovered =
                        mouseX >= expandX
                                && mouseX <= expandX + EXPAND_ICON_SIZE
                                && mouseY >= rowY
                                && mouseY < rowY + ROW_HEIGHT;
//#if MC < 12111
                ResourceLocation expIcon;
//#else
                //$$ Identifier expIcon;
//#endif
                if (row.expanded) expIcon = expHovered ? COLLAPSE_HOVERED : COLLAPSE_NORMAL;
                else expIcon = expHovered ? EXPAND_HOVERED : EXPAND_NORMAL;
//#if MC >= 12001 && MC < 260102
                drawContext.blit(
//#elseif MC < 12001
                //$$ RenderSystem.setShaderTexture(0, expIcon);
                //$$ GuiComponent.blit(
                        //$$ matrices,
//#endif
//#if MC >= 12108 && MC < 260102
                        RenderPipelines.GUI_TEXTURED,
//#elseif MC == 12104
                        //$$ RenderType::guiTextured,
//#endif
//#if MC >= 12001 && MC < 260102
                        expIcon,
//#endif
//#if MC < 260102
                        expandX,
                        rowY + 2,
                        0.0f,
                        0.0f,
                        EXPAND_ICON_SIZE,
                        EXPAND_ICON_SIZE,
                        EXPAND_ICON_SIZE,
                        EXPAND_ICON_SIZE);
//#else
                //$$ drawTextureIcon(
                        //$$ ctx, expIcon, expandX, rowY + 2, EXPAND_ICON_SIZE, EXPAND_ICON_SIZE);
//#endif
            }

            if (row.expanded) {
                int subNameX = nameX + 10;
                int subIdx = 0;
                for (int j = 0; j < row.sources.size(); j++) {
                    SourceEntry src = row.sources.get(j);
                    if (row.isSourceIgnored(src)) continue;
                    int subY = rowY + ROW_HEIGHT + subIdx * ROW_HEIGHT;
//#if MC >= 12001 && MC < 260102
                    drawContext.fill(
//#elseif MC < 12001
                    //$$ GuiComponent.fill(
                            //$$ matrices,
//#else
                    //$$ ctx.fill(
//#endif
                            10,
                            subY,
                            listRight,
                            subY + ROW_HEIGHT,
                            (subIdx % 2 == 0) ? 0x18FFFFFF : 0x08FFFFFF);
                    ItemStack subIcon =
                            (src.exact && src.exactStack != null)
                                    ? src.exactStack
                                    : new ItemStack(src.item);
//#if MC >= 12001 && MC < 260102
                    drawContext.renderItem(subIcon, subNameX, subY + 2);
//#elseif MC == 11701
                    //$$ MaterialDetailScreen.drawVanillaItemIcon(subIcon, subNameX, subY + 2);
//#elseif MC == 11904
                    //$$ Minecraft.getInstance()
                            //$$ .getItemRenderer()
                            //$$ .renderAndDecorateFakeItem(matrices, subIcon, subNameX, subY + 2);
//#endif
//#if MC >= 12104 && MC < 260102
                    String subLabel = src.exact ? src.key : src.item.getName().getString();
//#elseif MC < 12104
                    //$$ String subLabel = src.exact ? src.key : src.item.getDescription().getString();
//#else
                    //$$ ctx.renderItem(subIcon, subNameX, subY + 2);
                    //$$ String subLabel =
                            //$$ src.exact
                                    //$$ ? src.key
                                    //$$ : src.item.getName(new ItemStack(src.item)).getString();
//#endif
                    String subText =
                            " - " + subLabel + " " + src.count + "  (" + src.listName + ")";
                    int textEndX = subNameX + 18 + this.font.width(subText);
//#if MC >= 12101
                    // 如果被替换，显示原物品图标和名称（精确物品不参与按物品替换）
//#else
//$$
//#endif
                    if (!src.exact && src.item != src.originalItem) {
                        int origIconX = textEndX + 4;
//#if MC >= 12001 && MC < 260102
                        drawContext.renderItem(
//#elseif MC == 11701
                        //$$ MaterialDetailScreen.drawVanillaItemIcon(
//#endif
//#if MC == 11701 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
                                new ItemStack(src.originalItem), origIconX, subY + 2);
//#elseif MC == 11904
                        //$$ Minecraft.getInstance()
                                //$$ .getItemRenderer()
                                //$$ .renderAndDecorateFakeItem(
                                        //$$ matrices,
                                        //$$ new ItemStack(src.originalItem),
                                        //$$ origIconX,
                                        //$$ subY + 2);
//#else
                        //$$ ctx.renderItem(new ItemStack(src.originalItem), origIconX, subY + 2);
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
                        //$$ String origText =
//#endif
//#if MC < 12104
                                //$$ " " + src.originalItem.getDescription().getString() + "（原有）";
//#endif
//#if MC >= 12104 && MC < 260102
                        String origText = " " + src.originalItem.getName().getString() + "（原有）";
//#elseif MC < 12001
                        //$$ this.font.drawShadow(
                                //$$ matrices, origText, origIconX + 18, subY + 5, 0xCCAAAAAA);
                    //$$ }
                    //$$ this.font.drawShadow(matrices, subText, subNameX + 18, subY + 5, 0xCCCCCCCC);
//#endif
//#if MC >= 12001 && MC < 260102
                        drawContext.drawString(
                                this.font, origText, origIconX + 18, subY + 5, 0xCCAAAAAA);
                    }
                    drawContext.drawString(this.font, subText, subNameX + 18, subY + 5, 0xCCCCCCCC);
//#endif
//#if MC < 12101
                    //$$ // 瀛愰」鏁伴噺绾?tooltip
//#elseif MC >= 260102
                                //$$ " "
                                        //$$ + src.originalItem
                                                //$$ .getName(new ItemStack(src.originalItem))
                                                //$$ .getString()
                                        //$$ + "（原有）";
                        //$$ ctx.drawString(this.font, origText, origIconX + 18, subY + 5, 0xCCAAAAAA);
                    //$$ }
                    //$$ ctx.drawString(this.font, subText, subNameX + 18, subY + 5, 0xCCCCCCCC);
//#endif
//#if MC >= 12101

//#endif
                    if (mouseX >= subNameX
                            && mouseX <= listRight
                            && mouseY >= subY
                            && mouseY < subY + ROW_HEIGHT) {
//#if MC < 12001
                        //$$ this.renderTooltip(
                                //$$ matrices,
//#endif
//#if MC >= 12108 && MC < 260102
                        drawContext.setTooltipForNextFrame(
//#elseif MC == 11701
                                //$$ new TextComponent(formatCountTooltip(src.count)),
//#elseif MC >= 12001 && MC < 12108
                        //$$ drawContext.renderTooltip(
//#endif
//#if MC >= 12001 && MC < 260102
                                this.font,
//#endif
//#if MC >= 11904 && MC < 260102
                                Component.literal(formatCountTooltip(src.count)),
//#endif
//#if MC < 260102
                                mouseX,
                                mouseY);
//#else
                        //$$ drawTooltipBox(ctx, formatCountTooltip(src.count), mouseX, mouseY);
//#endif
                    }
                    subIdx++;
                }
            }

            cumulativeY += row.getRowHeight();
            count++;
            if (count >= visibleRows) break;
        }

        int headerNameX = allowPin ? 53 : 35;

        int searchIconX = headerNameX - 20;
//#if MC < 12001
        //$$ RenderSystem.setShaderTexture(0, SEARCH_ICON);
        //$$ GuiComponent.blit(matrices, searchIconX, HEADER_Y + 1, 0.0f, 0.0f, 14, 14, 14, 14);
//#elseif MC >= 12001 && MC < 12104
        //$$ drawContext.blit(SEARCH_ICON, searchIconX, HEADER_Y + 1, 0.0f, 0.0f, 14, 14, 14, 14);
//#endif
//#if MC >= 12104 && MC < 260102
        drawContext.blit(
//#elseif MC < 12101
        //$$ // 先画"物品"文字（搜索框打开时覆盖在上面）
//#endif
//#if MC >= 12108 && MC < 260102
                RenderPipelines.GUI_TEXTURED,
//#elseif MC == 12104
                //$$ RenderType::guiTextured,
//#endif
//#if MC >= 12104 && MC < 260102
                SEARCH_ICON,
                searchIconX,
                HEADER_Y + 1,
                0.0f,
                0.0f,
                14,
                14,
                14,
                14);
//#elseif MC >= 260102
        //$$ drawTextureIcon(ctx, SEARCH_ICON, searchIconX, HEADER_Y + 1, 14, 14);
//#endif
//#if MC >= 12101
        // 搜索框打开时不绘制"物品"表头文字（搜索框覆盖该区域，避免与输入文字重叠冲突）
//#endif
        if (!searchActive) {
//#if MC >= 12001 && MC < 260102
            drawContext.drawString(
//#elseif MC < 12001
            //$$ this.font.drawShadow(
                    //$$ matrices,
//#else
            //$$ ctx.drawString(
//#endif
//#if MC >= 12001
                    this.font,
//#endif
                    I18n.tr("litematlist.header.item"),
                    headerNameX,
                    HEADER_Y + 3,
                    0xFFFFFFFF);
        }
        if (searchActive && searchField != null) {
//#if MC >= 12001 && MC < 260102
            drawContext.fill(
//#elseif MC < 12001
            //$$ GuiComponent.fill(
                    //$$ matrices,
//#else
            //$$ ctx.fill(
//#endif
                    searchIconX + 18 - 2,
                    HEADER_Y - 1,
                    searchIconX + 18 + 82,
                    HEADER_Y + 15,
                    0xFF000000);
//#if MC >= 12001 && MC < 260102
            drawContext.fill(
                    searchIconX + 18, HEADER_Y, searchIconX + 18 + 80, HEADER_Y + 14, 0xFF222222);
//#elseif MC < 12001
            //$$ GuiComponent.fill(
                    //$$ matrices,
                    //$$ searchIconX + 18,
                    //$$ HEADER_Y,
                    //$$ searchIconX + 18 + 80,
                    //$$ HEADER_Y + 14,
                    //$$ 0xFF222222);
//#else
            //$$ ctx.fill(searchIconX + 18, HEADER_Y, searchIconX + 18 + 80, HEADER_Y + 14, 0xFF222222);
//#endif
            String st = searchField.getValue();
//#if MC >= 12001 && MC < 260102
            drawContext.drawString(
                    this.font, st, searchIconX + 21, HEADER_Y + 3, 0xFFFFFFFF, false);
//#elseif MC < 12001
            //$$ this.font.draw(matrices, st, searchIconX + 21, HEADER_Y + 3, 0xFFFFFFFF);
//#else
            //$$ ctx.drawString(this.font, st, searchIconX + 21, HEADER_Y + 3, 0xFFFFFFFF);
//#endif
            if (searchField.isFocused() && System.currentTimeMillis() % 1000 < 500) {
                int cp = searchField.getCursorPosition();
                String bc = st.substring(0, Math.min(cp, st.length()));
                int cx = searchIconX + 21 + this.font.width(bc);
//#if MC >= 12001 && MC < 260102
                drawContext.fill(cx, HEADER_Y + 2, cx + 1, HEADER_Y + 12, 0xFFFFFFFF);
            }
        }
        drawContext.drawString(
//#elseif MC < 12001
                //$$ GuiComponent.fill(matrices, cx, HEADER_Y + 2, cx + 1, HEADER_Y + 12, 0xFFFFFFFF);
            //$$ }
        //$$ }
        //$$ this.font.drawShadow(
                //$$ matrices,
//#else
                //$$ ctx.fill(cx, HEADER_Y + 2, cx + 1, HEADER_Y + 12, 0xFFFFFFFF);
            //$$ }
        //$$ }
        //$$ ctx.drawString(
//#endif
//#if MC >= 12001
                this.font,
//#endif
                I18n.tr("litematlist.header.total")
                        + (sortMode == SortMode.TOTAL_DESC || sortMode == SortMode.TOTAL_ASC
                                ? sortMode.arrow
                                : ""),
                colTotalX,
                HEADER_Y + 3,
                0xFFFFFFFF);
//#if MC >= 12001 && MC < 260102
        drawContext.drawString(
//#elseif MC < 12001
        //$$ this.font.drawShadow(
                //$$ matrices,
//#else
        //$$ ctx.drawString(
//#endif
//#if MC >= 12001
                this.font,
//#endif
                I18n.tr("litematlist.header.have")
                        + (sortMode == SortMode.HAVE_DESC || sortMode == SortMode.HAVE_ASC
                                ? sortMode.arrow
                                : ""),
                colHaveX,
                HEADER_Y + 3,
                0xFFFFFFFF);
//#if MC >= 12001 && MC < 260102
        drawContext.drawString(
//#elseif MC < 12001
        //$$ this.font.drawShadow(
                //$$ matrices,
//#else
        //$$ ctx.drawString(
//#endif
//#if MC >= 12001
                this.font,
//#endif
                I18n.tr("litematlist.header.missing")
                        + (sortMode == SortMode.MISS_DESC || sortMode == SortMode.MISS_ASC
                                ? sortMode.arrow
                                : ""),
                colMissX,
                HEADER_Y + 3,
                0xFFFFFFFF);

        if (hoveredRow >= 0 && hoveredColumn >= 0 && hoveredRow < displayRows.size()) {
            MergedRow hovered = displayRows.get(hoveredRow);
            int haveCount = getPlayerItemCount(hovered);
            int val =
                    switch (hoveredColumn) {
                        case 0 -> hovered.totalCount;
                        case 1 -> haveCount;
                        case 2 -> Math.max(0, hovered.totalCount - haveCount);
                        default -> hovered.totalCount;
                    };
//#if MC < 12001
            //$$ this.renderTooltip(
//#endif
//#if MC >= 12108 && MC < 260102
            drawContext.setTooltipForNextFrame(
//#elseif MC == 11701
                    //$$ matrices, new TextComponent(formatCountTooltip(val)), mouseX, mouseY);
//#elseif MC == 11904
                    //$$ matrices, Component.literal(formatCountTooltip(val)), mouseX, mouseY);
//#elseif MC >= 12001 && MC < 12108
            //$$ drawContext.renderTooltip(
//#endif
//#if MC >= 12001 && MC < 260102
                    this.font, Component.literal(formatCountTooltip(val)), mouseX, mouseY);
//#elseif MC >= 260102
            //$$ drawTooltipBox(ctx, formatCountTooltip(val), mouseX, mouseY);
//#endif
        }
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12110 || MC == 12111 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400

//#endif
        // 精确物品图标悬停：物品悬浮提示（在名称提示之前绘制，名称提示叠于其上）
        if (hoveredExactStack != null) {
//#if MC >= 12108 && MC < 260102
            drawContext.setTooltipForNextFrame(this.font, hoveredExactStack, mouseX, mouseY);
//#elseif MC < 12001
            //$$ this.renderTooltip(matrices, hoveredExactStack, mouseX, mouseY);
//#elseif MC >= 12001 && MC < 12108
            //$$ drawContext.renderTooltip(this.font, hoveredExactStack, mouseX, mouseY);
//#else
            //$$ ctx.renderTooltip(this.font, ctx.itemTooltips(hoveredExactStack), mouseX, mouseY);
//#endif
        }
        // 悬停物品名：精确物品或名称被截断时显示完整名称/精确ID（过长时按屏幕边界自动换行）
        if (hoveredFullName != null) {
//#if MC >= 12001 && MC < 260102
            drawWrappedTooltip(drawContext, hoveredFullName, mouseX, mouseY);
//#elseif MC < 12001
            //$$ drawWrappedTooltip(matrices, hoveredFullName, mouseX, mouseY);
//#else
            //$$ drawWrappedTooltip(ctx, hoveredFullName, mouseX, mouseY);
//#endif
        }
        // 悬停普通物品图标显示对应物品ID
        if (hoveredItemId != null) {
//#if MC >= 12108 && MC < 260102
            drawContext.setTooltipForNextFrame(
                    this.font, Component.literal(hoveredItemId), mouseX, mouseY);
//#elseif MC == 11701
            //$$ this.renderTooltip(matrices, new TextComponent(hoveredItemId), mouseX, mouseY);
//#elseif MC == 11904
            //$$ this.renderTooltip(matrices, Component.literal(hoveredItemId), mouseX, mouseY);
//#elseif MC >= 12001 && MC < 12108
            //$$ drawContext.renderTooltip(this.font, Component.literal(hoveredItemId), mouseX, mouseY);
//#else
            //$$ drawTooltipBox(ctx, hoveredItemId, mouseX, mouseY);
//#endif
        }

        int totalContentHeight = 0;
        for (int i = 0; i < displayRows.size(); i++) {
            totalContentHeight += displayRows.get(i).getRowHeight();
        }
        int trackHeight = maxRenderY - LIST_TOP;
//#if MC >= 12101
        // 只有总内容超出可见区域时才显示滚动条
//#else
//$$
//#endif
        if (totalContentHeight > trackHeight) {
            int scrollInfoY = listBottom + 5;
            String scrollInfo =
                    (scrollOffset + 1)
                            + "-"
                            + Math.min(scrollOffset + visibleRows, displayRows.size())
                            + " / "
                            + displayRows.size();
//#if MC >= 12001 && MC < 260102
            drawContext.drawCenteredString(
                    this.font, scrollInfo, this.width / 2, scrollInfoY, 0xFFFFFFFF);
//#elseif MC < 12001
            //$$ this.font.drawShadow(
                    //$$ matrices,
                    //$$ scrollInfo,
                    //$$ this.width / 2 - this.font.width(scrollInfo) / 2,
                    //$$ scrollInfoY,
                    //$$ 0xFFFFFFFF);
//#endif
//#if MC < 12104
//$$
//#endif
//#if MC < 12101
            //$$ //  this.width - 6;
//#elseif MC >= 260102
            //$$ ctx.drawCenteredString(this.font, scrollInfo, this.width / 2, scrollInfoY, 0xFFFFFFFF);
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400

//#endif
//#if MC >= 12101
            // 滚动条（像素级计算，适配可变行高）
            int scrollbarX = this.width - 6;
//#endif
            int scrollbarWidth = 3;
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

            int scrolledPixels = 0;
            for (int i = 0; i < scrollOffset && i < displayRows.size(); i++) {
                scrolledPixels += displayRows.get(i).getRowHeight();
            }
            int maxScrollPixels = Math.max(1, totalContentHeight - trackHeight);
            float ratio = (float) trackHeight / totalContentHeight;
            int thumbHeight = Math.max(8, (int) (trackHeight * ratio));
            int thumbY =
                    LIST_TOP
                            + (int)
                                    ((trackHeight - thumbHeight)
                                            * (float) scrolledPixels
                                            / maxScrollPixels);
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

    @Override
//#if MC >= 12110 && MC < 260102
    public boolean onMouseClicked(MouseButtonEvent click, boolean isDrag) {
        if (super.onMouseClicked(click, isDrag)) return true;
//#elseif MC < 12101
    //$$ public boolean mouseClicked(double mouseX, double mouseY, int mouseButton) {
        //$$ if (super.mouseClicked(mouseX, mouseY, mouseButton)) return true;
//#elseif MC >= 12101 && MC < 12110
    //$$ public boolean onMouseClicked(int mouseX, int mouseY, int button) {
        //$$ if (super.onMouseClicked(mouseX, mouseY, button)) return true;
//#else
    //$$ public boolean onMouseClicked(MouseButtonEvent event, boolean isDrag) {
        //$$ if (super.onMouseClicked(event, isDrag)) return true;
//#endif
        if (ignoreJustClicked) {
            ignoreJustClicked = false;
            return true;
        }
//#if MC < 12110
//$$
//#endif
//#if MC >= 12110
        if (isDrag) return false;
//#elseif MC < 12101
        //$$ mouseX = (int) mouseX;
        //$$ mouseY = (int) mouseY;
        //$$ if (mouseButton == 0) {
//#else
        //$$ if (button == 0) {
//#endif
//#if MC >= 12110 && MC < 260102
        int mouseX = (int) click.x();
        int mouseY = (int) click.y();
        if (click.button() == 0) {
//#elseif MC >= 260102
        //$$ int mouseX = (int) event.x();
        //$$ int mouseY = (int) event.y();
//#endif
//#if MC >= 260102 && MC < 260300
        //$$ if (event.button() == 0) {
//#elseif MC >= 260300
        //$$ if (event.button() == 1) { // 26.3 SDL：左键=1
//#endif
            // 搜索框本体点击：优先聚焦（否则点击被表头逻辑吞掉，输入框永远无法获得焦点）
            int searchBoxX = (allowPin ? 53 : 35) - 20 + 18;
            if (searchActive
                    && searchField != null
                    && mouseX >= searchBoxX - 2
                    && mouseX <= searchBoxX + 82
                    && mouseY >= HEADER_Y - 1
                    && mouseY <= HEADER_Y + 15) {
//#if MC >= 11904
                searchField.setFocused(true);
//#else
                //$$ this.setFocused(searchField);
//#endif
                return true;
            }

            int searchIconX = (allowPin ? 53 : 35) - 20;
            if (mouseX >= searchIconX
                    && mouseX <= searchIconX + 16
                    && mouseY >= HEADER_Y
                    && mouseY <= HEADER_Y + HEADER_HEIGHT) {
                searchActive = !searchActive;
//#if MC >= 11904
                if (searchActive && searchField != null) searchField.setFocused(true);
//#else
                //$$ if (searchActive && searchField != null) this.setFocused(searchField);
//#endif
                if (!searchActive) {
                    searchText = "";
//#if MC < 260102
                    if (searchField != null) {
                        updatingSearchField = true;
                        try {
                            searchField.setValue("");
                        } finally {
                            updatingSearchField = false;
                        }
                    }
//#else
                    //$$ if (searchField != null) searchField.setValue("");
//#endif
                }
                initGui();
//#if MC >= 11904
                if (searchActive && searchField != null) searchField.setFocused(true);
//#else
                //$$ if (searchActive && searchField != null) this.setFocused(searchField);
//#endif
                return true;
            }

            if (mouseX >= ignoredBtnX
                    && mouseX <= ignoredBtnX + ignoredBtnW
                    && mouseY >= ignoredBtnY
                    && mouseY <= ignoredBtnY + ignoredBtnH) {
                openIgnoredScreen();
                return true;
            }

            if (mouseY >= HEADER_Y && mouseY <= HEADER_Y + HEADER_HEIGHT) {
                handleHeaderClick(mouseX, mouseY);
                return true;
            }

            List<MergedRow> displayRows = getSortedRows();
            int cumulativeY = LIST_TOP;
            int count = 0;
            int removeCenterX = this.width - 12 - 25;
            int expandX = removeCenterX - EXPAND_ICON_SIZE / 2;

            for (int i = scrollOffset; i < displayRows.size() && count < visibleRows; i++) {
                MergedRow row = displayRows.get(i);
                int rowY = cumulativeY;
                if (row.sources.size() > 1
                        && mouseX >= expandX
                        && mouseX <= expandX + EXPAND_ICON_SIZE
                        && mouseY >= rowY
                        && mouseY < rowY + ROW_HEIGHT) {
                    row.expanded = !row.expanded;
                    if (row.expanded) expandedItems.add(row.key);
                    else expandedItems.remove(row.key);
                    initGui();
                    return true;
                }
                cumulativeY += row.getRowHeight();
                count++;
            }

            if (allowPin) {
                displayRows = getSortedRows();
//#if MC >= 12101
                int pinRow = getRowAtY(mouseY, displayRows);
//#else
                //$$ int pinRow = getRowAtY((int) mouseY, displayRows);
//#endif
                if (pinRow >= 0 && mouseX >= 15 && mouseX <= 31) {
                    MergedRow row = displayRows.get(pinRow);
                    if (currentPinned.contains(row.key)) {
                        currentPinned.remove(row.key);
                        syncPinToSubLists(row.key, false);
                    } else {
                        currentPinned.add(row.key);
                        syncPinToSubLists(row.key, true);
                    }
                    MaterialDataStore.savePersistence();
                    initGui();
                    return true;
                }
            }

            if (Configs.Generic.ALLOW_MANUAL_REORDER.getBooleanValue()) {
                List<MergedRow> dragDisplay = getSortedRows();
//#if MC >= 12101
                int row = getRowAtY(mouseY, dragDisplay);
//#else
                //$$ int row = getRowAtY((int) mouseY, dragDisplay);
//#endif
                if (row >= 0
                        && row < dragDisplay.size()
                        && mouseX >= 10
                        && mouseX < this.width - 80) {

                    MergedRow parentRow = dragDisplay.get(row);
                    if (parentRow.expanded && mouseY >= getRowY(row) + ROW_HEIGHT) {

                        int subIdx = 0;
                        int subY = getRowY(row) + ROW_HEIGHT;
                        for (int j = 0; j < parentRow.sources.size(); j++) {
                            if (parentRow.isSourceIgnored(parentRow.sources.get(j))) continue;
                            if (mouseY >= subY && mouseY < subY + ROW_HEIGHT) {
                                if (parentRow.sources.size() > 1) {
                                    draggedSubIndex = subIdx;
                                    draggedSubParentIdx = row;
//#if MC >= 12101
                                    dragStartY = mouseY;
//#else
                                    //$$ dragStartY = (int) mouseY;
//#endif
                                    return true;
                                }
                                break;
                            }
                            subY += ROW_HEIGHT;
                            subIdx++;
                        }
                    } else {
                        draggedRow = row;
//#if MC >= 12101
                        dragStartY = mouseY;
//#else
                        //$$ dragStartY = (int) mouseY;
//#endif
                        isDragging = false;
                        return true;
                    }
                }
            }
        }

        List<MergedRow> displayRows = getSortedRows();
        int trackHeight = (this.height - 45) - LIST_TOP;
        int scrollbarX = this.width - 6;
        int scrollbarWidth = 3;
        int totalContentHeight = 0;
        for (MergedRow r : displayRows) totalContentHeight += r.getRowHeight();
        if (totalContentHeight > trackHeight
                && mouseX >= scrollbarX
                && mouseX <= scrollbarX + scrollbarWidth
                && mouseY >= LIST_TOP
                && mouseY <= LIST_TOP + trackHeight) {
            int maxScrollPixels = Math.max(1, totalContentHeight - trackHeight);
            int desiredPixels =
                    Math.max(
                            0,
                            Math.min(
                                    maxScrollPixels,
                                    (int)
                                            ((float) (mouseY - LIST_TOP)
                                                    / trackHeight
                                                    * maxScrollPixels)));
            int cumulativePixels = 0;
            int newOffset = 0;
            for (int i = 0; i < displayRows.size(); i++) {
                int h = displayRows.get(i).getRowHeight();
                if (cumulativePixels + h / 2 > desiredPixels) break;
                cumulativePixels += h;
                newOffset = i + 1;
            }
            scrollOffset =
                    Math.max(0, Math.min(newOffset, Math.max(0, displayRows.size() - visibleRows)));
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
        //$$ mouseY = (int) mouseY;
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
            List<MergedRow> displayRows = getSortedRows();
            int trackHeight = (this.height - 45) - LIST_TOP;
            int totalContentHeight = 0;
            for (MergedRow r : displayRows) totalContentHeight += r.getRowHeight();
            int maxScrollPixels = Math.max(1, totalContentHeight - trackHeight);
            int desiredPixels =
                    Math.max(
                            0,
                            Math.min(
                                    maxScrollPixels,
                                    (int)
                                            ((float) (mouseY - LIST_TOP)
                                                    / trackHeight
                                                    * maxScrollPixels)));
            int cumulativePixels = 0;
            int newOffset = 0;
            for (int i = 0; i < displayRows.size(); i++) {
                int h = displayRows.get(i).getRowHeight();
                if (cumulativePixels + h / 2 > desiredPixels) break;
                cumulativePixels += h;
                newOffset = i + 1;
            }
            scrollOffset =
                    Math.max(0, Math.min(newOffset, Math.max(0, displayRows.size() - visibleRows)));
            initGui();
            return true;
        }

        if (draggedSubIndex >= 0
                && draggedSubParentIdx >= 0
//#if MC < 260300
                && button == 0
//#else
                //$$ && button == 1
//#endif
                && Configs.Generic.ALLOW_MANUAL_REORDER.getBooleanValue()) {
            List<MergedRow> display = getSortedRows();
            if (draggedSubParentIdx < display.size()) {
                MergedRow parent = display.get(draggedSubParentIdx);
                if (parent.expanded && Math.abs(mouseY - dragStartY) > 5) {
//#if MC < 12101
//$$
//#endif
                    int targetSubIdx = 0;
                    int subY = getRowY(draggedSubParentIdx) + ROW_HEIGHT;
                    for (int j = 0; j < parent.sources.size(); j++) {
                        if (parent.isSourceIgnored(parent.sources.get(j))) continue;
                        if (mouseY >= subY && mouseY < subY + ROW_HEIGHT) {
                            if (targetSubIdx != draggedSubIndex) {
//#if MC >= 12101
                                // 将可见索引映射到实际 sources 列表索引
//#else
//$$
//#endif
                                int actualFrom = -1, actualTo = -1;
                                int visCount = 0;
                                for (int k = 0; k < parent.sources.size(); k++) {
                                    if (parent.isSourceIgnored(parent.sources.get(k))) continue;
                                    if (visCount == draggedSubIndex) actualFrom = k;
                                    if (visCount == targetSubIdx) actualTo = k;
                                    visCount++;
                                }
                                if (actualFrom >= 0 && actualTo >= 0 && actualFrom != actualTo) {
                                    Collections.swap(parent.sources, actualFrom, actualTo);
                                    draggedSubIndex = targetSubIdx;
                                    initGui();
                                }
                            }
                            break;
                        }
                        subY += ROW_HEIGHT;
                        targetSubIdx++;
                    }
                    return true;
                }
            }
        }

        if (draggedRow >= 0
//#if MC < 260300
                && button == 0
//#else
                //$$ && button == 1
//#endif
                && Configs.Generic.ALLOW_MANUAL_REORDER.getBooleanValue()) {
            List<MergedRow> display = getSortedRows();
//#if MC >= 12110
            int currentRow = getRowAtY(mouseY, display);
//#else
            //$$ int currentRow = getRowAtY((int) mouseY, display);
//#endif
            if (currentRow >= 0
                    && currentRow < display.size()
                    && currentRow != draggedRow
                    && Math.abs(mouseY - dragStartY) > 5) {

                if (allowPin) {
                    MergedRow dragged = display.get(draggedRow);
                    MergedRow target = display.get(currentRow);
                    boolean draggedPinned = currentPinned.contains(dragged.key);
                    boolean targetPinned = currentPinned.contains(target.key);
                    if (draggedPinned != targetPinned) {
                        return true;
                    }
                }
                isDragging = true;
                MergedRow draggedItem = display.get(draggedRow);
                MergedRow targetItem = display.get(currentRow);
                int actualDraggedIdx = rows.indexOf(draggedItem);
                int actualTargetIdx = rows.indexOf(targetItem);
                if (actualDraggedIdx >= 0 && actualTargetIdx >= 0) {
                    Collections.swap(rows, actualDraggedIdx, actualTargetIdx);
                    sortMode = SortMode.NONE;
                    initGui();
                }
                draggedRow = currentRow;
//#if MC < 260102
                dragStartY = (int) mouseY;
//#else
                //$$ dragStartY = mouseY;
//#endif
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
        if (draggedSubIndex >= 0 || draggedSubParentIdx >= 0) {
            draggedSubIndex = -1;
            draggedSubParentIdx = -1;
            return true;
        }
        if (draggedRow >= 0) {
            draggedRow = -1;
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

    private int getRowAtY(int mouseY, List<MergedRow> displayRows) {
        if (mouseY < LIST_TOP) return -1;
        int cumulativeY = LIST_TOP;
        int count = 0;
        for (int i = scrollOffset; i < displayRows.size() && count < visibleRows; i++) {
            MergedRow row = displayRows.get(i);
            int rowH = row.getRowHeight();
            if (mouseY >= cumulativeY && mouseY < cumulativeY + rowH) return i;
            cumulativeY += rowH;
            count++;
        }
        return -1;
    }

    @Override
//#if MC >= 12101
    public boolean mouseScrolled(
            double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
//#else
    //$$ public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
//#endif
        if (mouseY >= LIST_TOP && mouseY <= this.height - 45) {
//#if MC >= 12101
            scrollOffset = Math.max(0, scrollOffset - (int) verticalAmount);
//#else
            //$$ scrollOffset = Math.max(0, scrollOffset - (int) amount);
//#endif
            scrollOffset =
                    Math.min(scrollOffset, Math.max(0, getSortedRows().size() - visibleRows));
            initGui();
            return true;
        }
//#if MC >= 12101
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
//#else
        //$$ return super.mouseScrolled(mouseX, mouseY, amount);
//#endif
    }

    @Override
//#if MC >= 12110 && MC < 260102
    public boolean keyPressed(KeyEvent keyInput) {
        if (keyInput.key() == 256) {
//#elseif MC < 12110
    //$$ public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        //$$ if (keyCode == 256) {
//#else
    //$$ public boolean keyPressed(KeyEvent event) {
//#endif
//#if MC >= 260102 && MC < 260300
        //$$ if (event.key() == 256) {
//#elseif MC >= 260300
        //$$ if (event.key() == 41) { // ESC（26.3 SDL scancode）
//#endif
            if (searchActive) {
                searchActive = false;
                searchText = "";
//#if MC < 260102
                if (searchField != null) {
                    updatingSearchField = true;
                    try {
                        searchField.setValue("");
                    } finally {
                        updatingSearchField = false;
                    }
                }
//#else
                //$$ if (searchField != null) searchField.setValue("");
//#endif
                initGui();
                return true;
            }
//#if MC < 260102
            Minecraft.getInstance().setScreen(parent);
//#else
            //$$ Minecraft.getInstance().setScreenAndShow(parent);
//#endif
            return true;
        }
        if (searchActive && searchField != null && searchField.isFocused()) {
//#if MC >= 12110 && MC < 260102
            if (searchField.keyPressed(keyInput)) {
//#elseif MC < 12110
            //$$ if (searchField.keyPressed(keyCode, scanCode, modifiers)) {
//#else
            //$$ if (searchField.keyPressed(event)) {
//#endif
                searchText = searchField.getValue();
                initGui();
                return true;
            }
        }
//#if MC >= 12110 && MC < 260102
        return super.keyPressed(keyInput);
    }

    @Override
    public boolean charTyped(CharacterEvent charInput) {
//#elseif MC < 12110
        //$$ return super.keyPressed(keyCode, scanCode, modifiers);
    //$$ }
//$$
    //$$ @Override
    //$$ public boolean charTyped(char chr, int modifiers) {
//#else
        //$$ return super.keyPressed(event);
    //$$ }
//$$
    //$$ @Override
    //$$ public boolean charTyped(CharacterEvent event) {
//#endif
        if (searchActive && searchField != null && searchField.isFocused()) {
//#if MC >= 12110 && MC < 260102
            if (searchField.charTyped(charInput)) {
//#elseif MC < 12110
            //$$ if (searchField.charTyped(chr, modifiers)) {
//#else
            //$$ if (searchField.charTyped(event)) {
//#endif
                searchText = searchField.getValue();
                initGui();
                return true;
            }
        }
//#if MC >= 12110 && MC < 260102
        return super.charTyped(charInput);
//#elseif MC < 12110
        //$$ return super.charTyped(chr, modifiers);
//#else
        //$$ return super.charTyped(event);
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
//#endif
    }
}
