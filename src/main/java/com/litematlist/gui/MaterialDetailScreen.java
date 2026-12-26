package com.litematlist.gui;

import static com.litematlist.gui.MaterialDataStore.ensurePersistenceLoaded;
import static com.litematlist.gui.MaterialDataStore.exactIgnoredItems;
import static com.litematlist.gui.MaterialDataStore.exactPinnedItems;
import static com.litematlist.gui.MaterialDataStore.exactReplacements;
import static com.litematlist.gui.MaterialDataStore.getReplacement;
import static com.litematlist.gui.MaterialDataStore.ignoredItems;
import static com.litematlist.gui.MaterialDataStore.importedMaterials;
import static com.litematlist.gui.MaterialDataStore.persistedAllowPin;
import static com.litematlist.gui.MaterialDataStore.persistedDetailSortMode;
import static com.litematlist.gui.MaterialDataStore.persistedHideNoMissing;
import static com.litematlist.gui.MaterialDataStore.pinnedItems;
import static com.litematlist.gui.MaterialDataStore.rawMaterialRedundancy;
import static com.litematlist.gui.MaterialDataStore.rawMaterials;
import static com.litematlist.gui.MaterialDataStore.reorderedItems;
import static com.litematlist.gui.MaterialDataStore.replacements;
import static com.litematlist.gui.MaterialDataStore.savePersistence;

import com.litematlist.LitematListMod;
import com.litematlist.LitematicReader;
import com.litematlist.config.Configs;
import com.litematlist.hud.MaterialListHudRenderer;
import com.litematlist.integration.MaterialListInjector;
import com.litematlist.integration.SyncmaticaBridge;
import com.litematlist.material.MaterialListExporter;
import com.litematlist.material.MaterialListImporter;
import com.litematlist.preview.FillBlockPickerScreen;
import com.litematlist.recipe.RawMaterialAnalyzer;
import com.litematlist.schematic.LitematicaBridge;
import com.litematlist.schematic.SchematicMaterialReader;
import com.litematlist.stocking.StockingManager;
import com.litematlist.util.I18n;
import com.litematlist.util.PinyinSearch;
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
import java.util.List;
import java.util.Map;
import java.util.Set;

//#if MC >= 12101
/**
 * 材料清单子界面 —— 参照投影的 MaterialList 界面布局。
 * 总计/已有/缺失左置，替换/忽略按钮贴右。
 */
//#endif
public class MaterialDetailScreen extends GuiBase {

    private final GuiBase parent;
    private final String schematicName;
    private final Path filePath;
    private final List<MaterialRow> rows = new ArrayList<>();
    private int scrollOffset = 0;
    private static final int ROW_HEIGHT = 22;
    private static final int HEADER_Y = 42;
    private static final int HEADER_HEIGHT = 16;
    private static final int LIST_TOP = HEADER_Y + HEADER_HEIGHT + 2;

    /** 名称列最大显示宽度（像素）：过长（如精确物品ID）时截断显示 */
    private static final int MAX_NAME_DISPLAY_WIDTH = 200;

    private int visibleRows;
    private boolean scrollbarDragging = false;
    private boolean loaded = false;
    private int hoveredRow = -1;
//#if MC >= 12101
    private int hoveredColumn = -1; // 0=总计, 1=已有, 2=缺失
//#else
    //$$ private int hoveredColumn = -1;
//#endif

    private Set<Item> currentIgnored;

    private Set<String> currentExactIgnored;

    private int replacingRow = -1;

    private boolean hideNoMissing = persistedHideNoMissing;
//#if MC < 12101
//$$
//#endif
    private int hideBtnX, hideBtnY, hideBtnW;
    private String hideBtnLabel = "";
//#if MC == 11701 || MC == 11904 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400

//#endif
    private int draggedRow = -1;
    private int dragStartY = 0;
    private boolean isDragging = false;

    private int colTotalX;
    private int colHaveX;
    private int colMissX;

    private SortMode sortMode = SortMode.NONE;

    private void initSortMode() {
//#if MC < 260102
        try {
            sortMode = SortMode.valueOf(persistedDetailSortMode);
        } catch (Exception e) {
            sortMode = SortMode.NONE;
//#else
        //$$ if (persistedDetailSortMode != null && !persistedDetailSortMode.equals("NONE")) {
            //$$ try {
                //$$ sortMode = SortMode.valueOf(persistedDetailSortMode);
            //$$ } catch (IllegalArgumentException e) {
                //$$ sortMode = SortMode.NONE;
            //$$ }
//#endif
        }
    }

    private enum SortMode {
        NONE(""),
//#if MC >= 12101
        TOTAL_DESC("▼"),
        TOTAL_ASC("▲"),
        HAVE_DESC("▼"),
        HAVE_ASC("▲"),
        MISS_DESC("▼"),
        MISS_ASC("▲");
//#else
        //$$ TOTAL_DESC("\u25BC"),
        //$$ TOTAL_ASC("\u25B2"),
        //$$ HAVE_DESC("\u25BC"),
        //$$ HAVE_ASC("\u25B2"),
        //$$ MISS_DESC("\u25BC"),
        //$$ MISS_ASC("\u25B2");
//#endif

        final String arrow;

        SortMode(String arrow) {
            this.arrow = arrow;
        }
    }

    private static final int BTN_REPLACE_W = 52;
    private static final int BTN_IGNORE_W = 52;
    private static final int BTN_CANCEL_W = 52;
    private static final int BTN_GAP = 2;
    private static final int BTN_RIGHT_MARGIN = 12;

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
    private static final ResourceLocation SEARCH_ICON =
//#endif
//#if MC >= 12101 && MC < 12111
            ResourceLocation.fromNamespaceAndPath("litematlist", "textures/gui/search.png");
//#elseif MC == 11701
            //$$ new ResourceLocation("litematlist", "textures/gui/search.png");
//#elseif MC >= 11904 && MC < 12101
            //$$ ResourceLocation.tryBuild("litematlist", "textures/gui/search.png");
//#endif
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
    //$$ private static final Identifier SEARCH_ICON =
            //$$ Identifier.fromNamespaceAndPath("litematlist", "textures/gui/search.png");
//$$
//#endif
//#if MC == 12111
    //$$ private static final Identifier EXPAND_NORMAL =
            //$$ Identifier.fromNamespaceAndPath("litematlist", "textures/gui/expand/expand_normal.png");
    //$$ private static final Identifier EXPAND_HOVERED =
            //$$ Identifier.fromNamespaceAndPath(
//#endif
//#if MC >= 12101 && MC < 260102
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
//#elseif MC == 12111
    //$$ private static final Identifier COLLAPSE_NORMAL =
            //$$ Identifier.fromNamespaceAndPath(
//#endif
//#if MC >= 12101 && MC < 260102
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
//#elseif MC == 12111
    //$$ private static final Identifier COLLAPSE_HOVERED =
            //$$ Identifier.fromNamespaceAndPath(
//#endif
//#if MC >= 12101 && MC < 260102
                    "litematlist", "textures/gui/expand/collapse_hovered.png");
//#endif
//#if MC < 260102
    private static final int EXPAND_ICON_SIZE = 16;

//#endif
    private boolean allowPin = persistedAllowPin;
    private int pinBtnX, pinBtnY, pinBtnW;
    private String pinBtnLabel = "";
    private Set<Item> currentPinned;

    private Set<String> currentExactPinned;

    private boolean searchActive = false;
    private String searchText = "";
    private EditBox searchField;
//#if MC >= 12101
    private boolean fromUploadArea = false; // 是否从上传区域进入（禁用替换/忽略）
//#else
    //$$ private boolean fromUploadArea = false;
//#endif

    /** 虚拟条目（备货区域材料列表）：不使用真实文件，也不参与备货绑定 */
    private boolean virtualEntry = false;

    private final Map<String, Integer> manualCounts = new HashMap<>();
//#if MC < 260102

//#endif
    private final Set<String> expandedItems = new HashSet<>();

//#if MC >= 260102
    //$$ /** persistence key used by manual materials / count overrides */
    //$$ private String listKey() {
        //$$ return filePath != null ? filePath.toString() : "manual:" + schematicName;
    //$$ }
//$$
//#endif
    private int buttonAreaStart;

    public MaterialDetailScreen(GuiBase parent, String schematicName, Path filePath) {
        this(parent, schematicName, filePath, false);
    }

    public MaterialDetailScreen(
            GuiBase parent, String schematicName, Path filePath, boolean fromUploadArea) {
        super();
        this.parent = parent;
        this.schematicName = schematicName;
        this.filePath = filePath;
        this.fromUploadArea = fromUploadArea;
        this.title = I18n.tr("litematlist.title.material_detail", schematicName);
//#if MC < 260102
        if (filePath != null) {
            this.currentIgnored = ignoredItems.computeIfAbsent(filePath, k -> new HashSet<>());
            this.currentPinned = pinnedItems.computeIfAbsent(filePath, k -> new HashSet<>());
            this.currentExactIgnored =
                    exactIgnoredItems.computeIfAbsent(filePath, k -> new HashSet<>());
            this.currentExactPinned =
                    exactPinnedItems.computeIfAbsent(filePath, k -> new HashSet<>());
        } else {
            // 手动材料列表没有对应文件，忽略/置顶等按路径存储的数据只在当前界面内有效
            this.currentIgnored = new HashSet<>();
            this.currentPinned = new HashSet<>();
            this.currentExactIgnored = new HashSet<>();
            this.currentExactPinned = new HashSet<>();
        }
//#else
        //$$ this.currentIgnored =
                //$$ filePath != null
                        //$$ ? ignoredItems.computeIfAbsent(filePath, k -> new HashSet<>())
                        //$$ : new HashSet<>();
        //$$ this.currentPinned =
                //$$ filePath != null
                        //$$ ? pinnedItems.computeIfAbsent(filePath, k -> new HashSet<>())
                        //$$ : new HashSet<>();
//#endif
        initSortMode();
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260200 || MC == 260300 || MC == 260400
    }

//#endif
//#if MC < 260102
    /** 当前列表在持久化数据中的标识：普通列表=文件路径，空材料列表=manual:名称 */
    private String listKey() {
        return filePath != null ? filePath.toString() : "manual:" + schematicName;
//#endif
//#if MC < 260200
    }

//#endif
    /** 备货区域材料列表：使用内存中的材料快照，不读写真实文件。 */
    public MaterialDetailScreen(
            GuiBase parent,
            String schematicName,
            Path filePath,
            boolean fromUploadArea,
            boolean virtualEntry) {
        this(parent, schematicName, filePath, fromUploadArea);
        this.virtualEntry = virtualEntry;
    }

    private boolean isEntryUploaded() {
        MaterialListScreen.LoadedEntry uploaded = MaterialListScreen.getUploadedEntry();
        return uploaded != null
                && uploaded.filePath() != null
                && uploaded.filePath().equals(filePath);
    }

//#if MC >= 12101
    /** 如果当前条目已上传，立即重新注入材料列表 */
//#endif
    private void reinjectIfUploaded() {
        MaterialListScreen.LoadedEntry uploaded = MaterialListScreen.getUploadedEntry();
        if (uploaded != null
                && uploaded.filePath() != null
                && uploaded.filePath().equals(filePath)) {
            MaterialListInjector.injectFromEntry(uploaded);
            MaterialListInjector.markInjected(uploaded);
        }
    }

//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260200 || MC == 260300 || MC == 260400
    /**
     * 全局解析设置（如「是否计算容器数据」）切换后重新加载并刷新界面。
     */
//#else
    //$$ /**
     //$$ * 全局解析设置（如「是否计算容器数据」）切换后重新加载材料并刷新界面。
     //$$ */
//#endif
    public void refreshAfterGlobalSettingChange() {
        this.loaded = false;
        initGui();
    }

    @Override
    public void initGui() {
        super.initGui();
        this.replacingRow = -1;
        this.visibleRows = (this.height - 100) / ROW_HEIGHT;

        if (!loaded) {
            loadMaterials();
            loaded = true;
        }
//#if MC >= 12101
        // 重新绑定 currentIgnored/currentPinned，确保它们引用 ignoredItems/pinnedItems 中的实际集合
        // （因为 ensurePersistenceLoaded 可能在 loadMaterials 中首次调用，需要刷新引用）
//#else
//$$
//#endif
        this.currentIgnored =
                filePath != null
                        ? ignoredItems.computeIfAbsent(filePath, k -> new HashSet<>())
                        : new HashSet<>();
        this.currentPinned =
                filePath != null
                        ? pinnedItems.computeIfAbsent(filePath, k -> new HashSet<>())
                        : new HashSet<>();
        this.currentExactIgnored =
                filePath != null
                        ? exactIgnoredItems.computeIfAbsent(filePath, k -> new HashSet<>())
                        : new HashSet<>();
        this.currentExactPinned =
                filePath != null
                        ? exactPinnedItems.computeIfAbsent(filePath, k -> new HashSet<>())
                        : new HashSet<>();
        calculateColumnPositions();

        this.buttonAreaStart =
                this.width
                        - BTN_RIGHT_MARGIN
                        - BTN_IGNORE_W
                        - BTN_GAP
                        - BTN_REPLACE_W
                        - BTN_GAP
                        - BTN_CANCEL_W
                        - BTN_GAP;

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
        // 右下角【刷新列表】按钮（原左下方位置的水平镜像）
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
                            this.loaded = false;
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
        if (!virtualEntry && filePath != null && StockingManager.hasBindingForPath(filePath)) {
            String unbindLabel = I18n.tr("litematlist.button.cancel_stocking");
            int unbindW = Math.max(90, this.font.width(unbindLabel) + 16);
            ButtonGeneric unbindBtn =
                    new ButtonGeneric(this.width / 2 + 65, buttonY, unbindW, 20, unbindLabel);
            unbindBtn.setRenderDefaultBackground(true);
            this.addButton(
                    unbindBtn,
                    (IButtonActionListener)
                            (btn, mb) -> {
                                StockingManager.unbindForPath(filePath);
                                initGui();
                            });
        }

        int ignoredCount = currentIgnored.size();
        String ignoredLabel =
                ignoredCount > 0
                        ? I18n.tr("litematlist.button.ignored_count", ignoredCount)
                        : I18n.tr("litematlist.button.ignored");
        int ignoredBtnW = Math.max(60, this.font.width(ignoredLabel) + 16);

//#if MC >= 12101
        // 隐藏不缺材料按钮 —— 放在"物品"表头上方
//#endif
        String hideLabel =
                hideNoMissing
                        ? I18n.tr("litematlist.button.hide_no_missing_on")
                        : I18n.tr("litematlist.button.hide_no_missing_off");
        int hideBtnW = Math.max(60, this.font.width(hideLabel) + 16);
        int hideBtnX = 20;
        int hideBtnY = 20;
        ButtonGeneric hideBtn = new ButtonGeneric(hideBtnX, hideBtnY, hideBtnW, 20, "");
        hideBtn.setRenderDefaultBackground(true);
        this.addButton(
                hideBtn,
                (IButtonActionListener)
                        (b, mb) -> {
                            hideNoMissing = !hideNoMissing;
                            persistedHideNoMissing = hideNoMissing;
                            savePersistence();
                            initGui();
                        });

        this.hideBtnX = hideBtnX;
        this.hideBtnY = hideBtnY;
        this.hideBtnW = hideBtnW;
        this.hideBtnLabel = hideLabel;

        String pinLabel =
                allowPin
                        ? I18n.tr("litematlist.button.allow_pin_on")
                        : I18n.tr("litematlist.button.allow_pin_off");
        int pinBtnW = Math.max(60, this.font.width(pinLabel) + 16);
        int pinBtnX = hideBtnX + hideBtnW + 4;
        int pinBtnY = 20;
        ButtonGeneric pinBtn = new ButtonGeneric(pinBtnX, pinBtnY, pinBtnW, 20, "");
        pinBtn.setRenderDefaultBackground(true);
        this.addButton(
                pinBtn,
                (IButtonActionListener)
                        (b, mb) -> {
                            allowPin = !allowPin;
                            persistedAllowPin = allowPin;
                            savePersistence();
                            initGui();
                        });
        this.pinBtnX = pinBtnX;
        this.pinBtnY = pinBtnY;
        this.pinBtnW = pinBtnW;
        this.pinBtnLabel = pinLabel;

        int exportBtnX = pinBtnX + pinBtnW + 4;
        ButtonGeneric exportTxtBtn =
                new ButtonGeneric(exportBtnX, 20, 70, 20, I18n.tr("litematlist.button.export_txt"));
        exportTxtBtn.setRenderDefaultBackground(true);
        this.addButton(exportTxtBtn, (IButtonActionListener) (b, mb) -> exportMaterials("txt"));

        ButtonGeneric exportJsonBtn =
                new ButtonGeneric(
                        exportBtnX + 74, 20, 70, 20, I18n.tr("litematlist.button.export_json"));
        exportJsonBtn.setRenderDefaultBackground(true);
        this.addButton(exportJsonBtn, (IButtonActionListener) (b, mb) -> exportMaterials("json"));

        ButtonGeneric exportCsvBtn =
                new ButtonGeneric(
                        exportBtnX + 148, 20, 70, 20, I18n.tr("litematlist.button.export_csv"));
        exportCsvBtn.setRenderDefaultBackground(true);
        this.addButton(exportCsvBtn, (IButtonActionListener) (b, mb) -> exportMaterials("csv"));

        int searchIconX = allowPin ? 33 : 15;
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
            this.searchField.setValue(searchText);
//#if MC < 260102
            this.addWidget(this.searchField);
//#else
            //$$ this.addRenderableWidget(this.searchField);
//#endif
        }

        ButtonGeneric ignoredBtn =
                new ButtonGeneric(this.width - ignoredBtnW - 12, 10, ignoredBtnW, 20, ignoredLabel);
        ignoredBtn.setRenderDefaultBackground(true);
        this.addButton(
                ignoredBtn,
                (IButtonActionListener)
                        (b, mb) -> {
                            Map<Item, Integer> ignoredTotals = new HashMap<>();
                            for (MaterialRow row : rows) {

                                if (!row.exact && currentIgnored.contains(row.item)) {
                                    ignoredTotals.put(row.item, getEffectiveTotal(row));
                                }
                            }
                            Minecraft.getInstance()
//#if MC < 260102
                                    .setScreen(
//#else
                                    //$$ .setScreenAndShow(
//#endif
                                            new IgnoredItemsScreen(
                                                    this,
                                                    schematicName,
                                                    filePath,
                                                    listKey(),
                                                    currentIgnored,
                                                    ignoredTotals));
                        });

        createRowButtons();
    }

    private void calculateColumnPositions() {
        int maxTotalWidth = this.font.width(I18n.tr("litematlist.header.total"));
        int maxHaveWidth = this.font.width(I18n.tr("litematlist.header.have"));
        int maxMissWidth = this.font.width(I18n.tr("litematlist.header.missing"));
        int maxNameWidth = this.font.width(I18n.tr("litematlist.header.item"));

        for (MaterialRow row : rows) {
            // 钳制名称列宽：精确物品ID可能非常长，避免撑爆列布局（有样式显示文本时按显示文本计宽）
            int nameWidth =
                    row.displayText != null
                            ? this.font.width(row.displayText)
                            : this.font.width(row.name);
            maxNameWidth = Math.max(maxNameWidth, Math.min(nameWidth, MAX_NAME_DISPLAY_WIDTH));
            maxTotalWidth =
                    Math.max(
                            maxTotalWidth, this.font.width(String.valueOf(getEffectiveTotal(row))));
        }

        int nameEndX = 35 + maxNameWidth + 20;
        colTotalX = nameEndX + 24;
        colHaveX = colTotalX + maxTotalWidth + 24;
        colMissX = colHaveX + maxHaveWidth + 24;
    }

    private void loadMaterials() {
        rows.clear();
        ensurePersistenceLoaded();
        manualCounts.clear();
        manualCounts.putAll(MaterialDataStore.getManualMaterials(listKey()));
        if (filePath == null) {
//#if MC < 260102
            // 空材料列表：没有文件来源，物品全部来自玩家手动添加
//#else
            //$$ // manual list: no file source, all rows come from player additions
//#endif
            buildManualOnlyRows();

            return;
        }
        try {
//#if MC >= 12101
            // 优先从导入缓存加载（txt 文件导入的材料）
//#else
//$$
//#endif
            List<LitematicReader.MaterialEntry> entries;
            if (importedMaterials.containsKey(filePath)) {
                entries = importedMaterials.get(filePath);

            } else if (filePath.toString().toLowerCase().endsWith(".txt")
                    || filePath.toString().toLowerCase().endsWith(".json")
                    || filePath.toString().toLowerCase().endsWith(".csv")) {
//#if MC >= 12101
                // txt/json 文件：重启后缓存已丢失，重新解析
//#endif

                MaterialListImporter.ImportResult result =
                        MaterialListImporter.importFromFile(filePath);
                if (result != null) {
                    entries = result.materials();
                    importedMaterials.put(filePath, entries);
                } else {
//#if MC >= 12101
                    LitematListMod.LOGGER.error("txt 文件重新解析失败: {}", filePath);
//#else
                    //$$ LitematListMod.LOGGER.error("Failed to sync txt material list: {0}", filePath);
//#endif
                    return;
                }
            } else if (SyncmaticaBridge.isSyncPath(filePath)) {
                // 「在Syncmatica认领的材料」：每次打开都向 Syncmatica 重新拉取最新认领数据
                entries = SyncmaticaBridge.loadClaimedMaterialEntries();

            } else {
                entries = loadLitematicEntries();
            }
            for (LitematicReader.MaterialEntry entry : entries) {
                Item item = entry.item();
                if (entry.isExact()) {
                    // 精确物品（带非默认组件的特殊物品）：name 保存精确物品ID（导出/悬停用，也是忽略/置顶/替换的稳定键），
//#if MC >= 12104 && MC < 260102
                    // 显示文本用 getFormattedName()（与游戏内物品名一致：自定义名自动斜体、稀有度颜色）
//#elseif MC == 12101
                    //$$ // 显示文本用 getName()（1.21.1 无 getFormattedName，取翻译后的物品名）
//#elseif MC >= 260102
                    //$$ // 显示文本用 getHoverName()（与游戏内物品名一致：自定义名自动斜体、稀有度颜色）
//#endif
                    ItemStack exactStack = entry.toItemStack();
                    String exactId = entry.blockName();
                    // 应用已保存的精确物品替换（展示替换后的物品，但保留精确键 row.name 与 exact 标记）
                    Map<String, String> exactFileRepl = exactReplacements.get(filePath.toString());
                    Item displayItem = item;
                    ItemStack displayStack = exactStack;
//#if MC >= 12104 && MC < 260102
                    Component displayText = exactStack.getStyledHoverName();
//#else
                    //$$ Component displayText = exactStack.getHoverName();
//#endif
                    if (exactFileRepl != null) {
                        String replId = exactFileRepl.get(exactId);
                        if (replId != null) {
//#if MC >= 11904
                            Item replaced =
//#else
                            //$$ Item replaced = Registry.ITEM.get(ResourceLocation.tryParse(replId));
//#endif
//#if MC >= 12104 && MC < 12111
                                    BuiltInRegistries.ITEM.getValue(ResourceLocation.parse(replId));
//#elseif MC >= 11904 && MC < 12101
                                    //$$ BuiltInRegistries.ITEM.get(ResourceLocation.tryParse(replId));
//#elseif MC == 12101
                                    //$$ BuiltInRegistries.ITEM.get(ResourceLocation.parse(replId));
//#elseif MC == 12111
                                    //$$ BuiltInRegistries.ITEM.getValue(Identifier.parse(replId));
//#elseif MC >= 260102
                                    //$$ BuiltInRegistries.ITEM
                                            //$$ .get(Identifier.parse(replId))
                                            //$$ .map(h -> h.value())
                                            //$$ .orElse(null);
//#endif
                            if (replaced != null && replaced != Items.AIR) {
                                displayItem = replaced;
                                displayStack = new ItemStack(replaced, entry.totalCount());
//#if MC >= 12104 && MC < 260102
                                displayText = replaced.getName().copy();
//#elseif MC < 12104
                                //$$ displayText = replaced.getDescription().copy();
//#else
                                //$$ displayText = replaced.getName(new ItemStack(replaced)).copy();
//#endif
                            }
                        }
                    }
                    rows.add(
                            new MaterialRow(
                                    displayStack,
                                    exactId,
                                    entry.totalCount(),
                                    displayItem,
                                    item, // originalItem 始终是原理图原始基础物品
                                    entry.missingCount(),
                                    true,
                                    displayText));
                    continue;
                }

                Item replaced = getReplacement(filePath, item);
                rows.add(
                        new MaterialRow(
                                new ItemStack(replaced, entry.totalCount()),
//#if MC >= 12104 && MC < 260102
                                replaced.getName().getString(),
//#elseif MC < 12104
                                //$$ replaced.getDescription().getString(),
//#else
                                //$$ replaced.getName(new ItemStack(replaced)).getString(),
//#endif
                                entry.totalCount(),
                                replaced,
//#if MC >= 12101
                                item, // originalItem 始终是原理图原始物品
//#else
                                //$$ item,
//#endif
                                entry.missingCount()));
            }
//#if MC >= 12101
            // 应用玩家修改过的总计数量（仅玩家导入的材料列表）
            if (Configs.Generic.ALLOW_EDIT_MATERIAL_COUNT.getBooleanValue()
                    && isPlayerImportedList()) {
                for (int i = 0; i < rows.size(); i++) {
                    MaterialRow row = rows.get(i);
                    Integer override =
                            MaterialDataStore.getMaterialCountOverride(
                                    filePath.toString(), materialCountKey(row));
                    if (override != null) {
                        int newTotal = Math.max(0, override);
                        int delta = newTotal - row.totalCount;
                        rows.set(
                                i,
                                new MaterialRow(
                                        row.itemStack,
                                        row.name,
                                        newTotal,
                                        row.item,
                                        row.originalItem,
                                        Math.max(0, row.missingCount + delta),
                                        row.exact,
                                        row.displayText));
                    }
                }
            }
            buildManualOnlyRows();
//#endif

        } catch (Exception e) {
//#if MC >= 12101
            LitematListMod.LOGGER.error("解析材料列表失败: {}", filePath, e);
//#else
            //$$ LitematListMod.LOGGER.error("Failed to sync material list: {0}", filePath, e);
//#endif
        }
//#if MC < 260102
    }

    /** 为本列表中不存在于文件来源的手动添加物品创建独立行 */
    private void buildManualOnlyRows() {
        Set<String> existing = new HashSet<>();
        for (MaterialRow row : rows) {
            if (row.exact) continue;
            String key = itemKey(row.item);
            if (!key.isEmpty()) existing.add(key);
        }
        for (Map.Entry<String, Integer> e : manualCounts.entrySet()) {
            if (e.getValue() == null || e.getValue() <= 0) continue;
            if (existing.contains(e.getKey())) continue;
            Item item = itemFromId(e.getKey());
            if (item == null || item == Items.AIR) continue;
            rows.add(
                    new MaterialRow(
//#endif
//#if MC >= 12104 && MC < 260102
                            new ItemStack(item), item.getName().getString(), 0, item, item, 0));
//#elseif MC < 12104
                            //$$ new ItemStack(item),
                            //$$ item.getDescription().getString(),
                            //$$ 0,
                            //$$ item,
                            //$$ item,
                            //$$ 0));
//#endif
//#if MC < 260102
        }
    }

    /** 物品注册ID（用于手动物品与折叠状态的稳定键） */
    private static String itemKey(Item item) {
//#endif
//#if MC >= 11904 && MC < 12111
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
//#elseif MC == 11701
        //$$ ResourceLocation id = Registry.ITEM.getKey(item);
//#elseif MC == 12111
        //$$ Identifier id = BuiltInRegistries.ITEM.getKey(item);
//#endif
//#if MC < 260102
        return id != null ? id.toString() : "";
    }

    /** 按注册ID解析物品（无效或不存在时返回 null） */
    private static Item itemFromId(String itemId) {
        try {
//#endif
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
//#endif
//#if MC < 260102
        } catch (Exception e) {
            return null;
        }
    }

    private int getManualCount(MaterialRow row) {
        if (row.exact) return 0;
        String key = itemKey(row.item);
        if (key.isEmpty()) return 0;
        Integer count = manualCounts.get(key);
        return count == null ? 0 : count;
    }

    /** 当前行显示的总计（原有数量 + 手动添加数量） */
    private int getEffectiveTotal(MaterialRow row) {
        return row.totalCount + getManualCount(row);
    }

    /** 该行是否可折叠（同时存在原有来源与手动添加来源） */
    private boolean isFoldable(MaterialRow row) {
        return !row.exact && row.totalCount > 0 && getManualCount(row) > 0;
    }

    private boolean isExpanded(MaterialRow row) {
        return isFoldable(row) && expandedItems.contains(itemKey(row.item));
    }

    /** 方块选择器选中后：要求输入数量，并写入本列表的手动添加材料 */
    private void onBlockPicked(BlockState state) {
        if (state == null) return;
        Item item = state.getBlock().asItem();
        if (item == null || item == Items.AIR) {
            return; // 没有物品形式的方块（水/岩浆/空气等）无法加入材料列表
        }
        String key = itemKey(item);
        Minecraft.getInstance()
                .setScreen(
                        new MaterialAmountInputScreen(
                                this,
                                new ItemStack(item),
//#endif
//#if MC >= 12104 && MC < 260102
                                item.getName().getString(),
//#elseif MC < 12104
                                //$$ item.getDescription().getString(),
//#endif
//#if MC < 260102
                                1,
                                1,
                                amount -> {
                                    MaterialDataStore.addManualMaterial(listKey(), key, amount);
                                    this.expandedItems.remove(key);
                                    this.loaded = false;
                                }));
//#endif
    }

    /**
     * 加载 .litematic 材料：
     * 本条目来自「从投影同步」且开启「同步投影渲染层」时，按投影当前渲染层规则过滤解析；
     * 解析完成后联动刷新上传区域数据与原材料表。
     */
    private List<LitematicReader.MaterialEntry> loadLitematicEntries() {
        LitematicaBridge.LayerFilter filter = null;
        boolean syncLayer =
                isSyncLayerEntry() && Configs.FeatureToggles.SYNC_RENDER_LAYER.getBooleanValue();
        if (syncLayer) {
            filter = LitematicaBridge.computeRenderLayerFilter(filePath);
        }
        List<LitematicReader.MaterialEntry> list;
        if (SchematicMaterialReader.isSupported(filePath)) {
            // .schem / .nbt / .schematic：走 Litematica 统一格式解析（与原材料界面共用缓存）
            list = MaterialListInjector.loadMaterialsCached(filePath);
            if (list == null) {
                list = Collections.emptyList();
            }
        } else {
            list = LitematicReader.loadMaterialList(filePath, filter);
        }

        if (syncLayer) {
            // 上传状态条目：立即更新上传区域数据（重新注入 DataManager + HUD）
            // 原材料列表：解析完成后联动重新分析，无需玩家打开原材料界面
            try {
                reinjectIfUploaded();
                MaterialListHudRenderer.forceRefreshHud();
                autoRefreshRawMaterials();
            } catch (Exception e) {
                LitematListMod.LOGGER.error("[MaterialDetailScreen] 同步投影渲染层联动刷新失败（已捕获，不影响游戏运行）", e);
            }
        }
        return list;
    }

    private boolean isSyncLayerEntry() {
        for (MaterialListScreen.LoadedEntry e : MaterialListScreen.getLoadedEntries()) {
            if (e.fromLitematica() && e.filePath() != null && e.filePath().equals(filePath)) {
                return true;
            }
        }
        return false;
    }

    /** 按新渲染层规则解析完成后，自动重新分析原材料表与冗余数据 */
    private void autoRefreshRawMaterials() {
        List<LitematicReader.MaterialEntry> materials =
                MaterialListInjector.loadMaterialsCached(filePath);
        if (materials == null || materials.isEmpty()) {
            return;
        }
        RawMaterialAnalyzer rawAnalyzer = new RawMaterialAnalyzer();
        RawMaterialAnalyzer.RawMaterialResult rawResult = rawAnalyzer.analyze(materials);
        String pathKey = filePath.toString();
        rawMaterials.put(pathKey, rawResult.rawMaterials());
        rawMaterialRedundancy.put(pathKey, rawResult.redundancy());
        savePersistence();
    }

    private void createRowButtons() {
        List<MaterialRow> displayRows = getSortedRows();
        int maxIdx = Math.min(displayRows.size(), scrollOffset + visibleRows);

        for (int i = scrollOffset; i < maxIdx; i++) {
            MaterialRow row = displayRows.get(i);
            int rowY = LIST_TOP + (i - scrollOffset) * ROW_HEIGHT;
            final int visibleIdx = i;

//#if MC < 260102
            final MaterialRow targetRow = row;
            boolean main = row.isMain();
            // 可折叠主行：替换/忽略/修改数量全部下移到展开后的来源子行中
            boolean foldableRow = main && !row.exact && row.baseCount > 0 && row.manualCount > 0;
//#endif
            int ignoreX = this.width - BTN_RIGHT_MARGIN - BTN_IGNORE_W;
            int replaceX = ignoreX - BTN_GAP - BTN_REPLACE_W;
            int cancelX = replaceX - BTN_GAP - BTN_CANCEL_W;
//#if MC < 260102
            boolean canReplaceIgnore =
                    row.isBaseSub() || row.isManualSub() || (main && !foldableRow);
//#else
//$$
            //$$ final MaterialRow targetRow = row;
            //$$ boolean main = row.isMain();
            //$$ boolean canReplaceIgnore = main;
//#endif

//#if MC >= 12101
            // 取消替换按钮（物品已被替换时显示，可恢复为原理图原始物品/精确物品原状）
//#endif
//#if MC < 260102
            if (canReplaceIgnore && !row.isManualSub() && row.item != row.originalItem) {
//#else
            //$$ if (canReplaceIgnore && row.item != row.originalItem) {
//#endif
                ButtonGeneric cancelBtn =
                        new ButtonGeneric(
                                cancelX,
                                rowY + 1,
                                BTN_CANCEL_W,
                                20,
                                I18n.tr("litematlist.button.cancel_replace"));
                cancelBtn.setRenderDefaultBackground(true);
                this.addButton(
                        cancelBtn,
                        (IButtonActionListener)
                                (b, mb) -> {
                                    restoreOriginalItem(targetRow);
                                    initGui();
                                });
            }

            if (canReplaceIgnore) {
                ButtonGeneric replaceBtn =
                        new ButtonGeneric(
                                replaceX,
                                rowY + 1,
                                BTN_REPLACE_W,
                                20,
                                I18n.tr("litematlist.button.replace"));
                replaceBtn.setRenderDefaultBackground(true);
                this.addButton(
                        replaceBtn,
                        (IButtonActionListener)
                                (b, mb) -> {
                                    replacingRow = visibleIdx;
                                    Minecraft.getInstance()
//#if MC < 260102
                                            .setScreen(
//#else
                                            //$$ .setScreenAndShow(
//#endif
                                                    new BlockPickerScreen(
                                                            this,
                                                            newItem ->
                                                                    replaceItem(
                                                                            targetRow, newItem)));
                                });
            }

            // 忽略按钮（置顶材料不显示忽略按钮，精确物品按精确ID判断）
            if (canReplaceIgnore && !isRowPinned(row)) {
                ButtonGeneric ignoreBtn =
                        new ButtonGeneric(
                                ignoreX,
                                rowY + 1,
                                BTN_IGNORE_W,
                                20,
                                I18n.tr("litematlist.button.ignore"));
                ignoreBtn.setRenderDefaultBackground(true);
                this.addButton(
                        ignoreBtn,
                        (IButtonActionListener)
                                (b, mb) -> {
//#if MC < 260102
                                    if (row.isManualSub()) {
                                        ignoreManualSource(row);
                                    } else {
                                        ignoreItem(visibleIdx);
                                    }
//#else
                                    //$$ ignoreItem(visibleIdx);
//#endif
                                    initGui();
                                });
            }

//#if MC < 260102
            // 修改数量按钮：原有来源子行（玩家导入列表）/ 手动添加子行 / 仅手动添加的独立行
            if (Configs.Generic.ALLOW_EDIT_MATERIAL_COUNT.getBooleanValue()) {
                boolean showBaseModify =
                        (row.isBaseSub() && isPlayerImportedList())
                                || (main && isPlayerImportedList() && row.manualCount == 0);
                boolean showManualModify =
                        (row.isManualSub() && row.manualCount > 0)
                                || (main && row.manualCount > 0 && row.baseCount == 0);
                if (showBaseModify || showManualModify) {
                    int modifyX = cancelX - BTN_GAP - BTN_IGNORE_W;
                    if (modifyX >= colMissX) {
                        ButtonGeneric modifyBtn =
                                new ButtonGeneric(
                                        modifyX,
                                        rowY + 1,
                                        BTN_IGNORE_W,
                                        20,
                                        I18n.tr("litematlist.button.modify_count"));
                        modifyBtn.setRenderDefaultBackground(true);
                        final MaterialRow modifyRow = row;
                        if (showManualModify) {
                            final String key = itemKey(row.item);
                            this.addButton(
                                    modifyBtn,
                                    (IButtonActionListener)
                                            (b, mb) ->
                                                    Minecraft.getInstance()
                                                            .setScreen(
                                                                    new MaterialAmountInputScreen(
                                                                            this,
                                                                            new ItemStack(row.item),
                                                                            row.name,
                                                                            row.manualCount,
                                                                            0,
                                                                            newValue -> {
                                                                                MaterialDataStore
                                                                                        .setManualMaterialCount(
                                                                                                listKey(),
                                                                                                key,
                                                                                                newValue);
                                                                                this.loaded = false;
                                                                            })));
                        } else {
                            this.addButton(
                                    modifyBtn,
                                    (IButtonActionListener)
                                            (b, mb) ->
                                                    Minecraft.getInstance()
                                                            .setScreen(
                                                                    new MaterialCountEditScreen(
                                                                            this,
                                                                            modifyRow.baseCount,
                                                                            newTotal -> {
                                                                                MaterialDataStore
                                                                                        .setMaterialCountOverride(
                                                                                                filePath
                                                                                                        .toString(),
                                                                                                materialCountKey(
                                                                                                        modifyRow),
                                                                                                newTotal);
                                                                                this.loaded = false;
                                                                            })));
                        }
                    }
//#else
            //$$ // 修改数量按钮（仅玩家导入的材料列表；放在「缺失」数量右侧，宽度与忽略按钮一致）
            //$$ boolean showBaseModify =
                    //$$ (row.isBaseSub() && isPlayerImportedList())
                            //$$ || (row.isMain() && isPlayerImportedList() && row.manualCount == 0);
            //$$ boolean showManualModify =
                    //$$ (row.isManualSub() && row.manualCount > 0)
                            //$$ || (row.isMain() && row.manualCount > 0 && row.baseCount == 0);
            //$$ if (Configs.Generic.ALLOW_EDIT_MATERIAL_COUNT.getBooleanValue()
                    //$$ && (showBaseModify || showManualModify)) {
                //$$ int missWidth =
                        //$$ this.font.width(
                                //$$ String.valueOf(Math.max(0, row.totalCount - getRowHaveCount(row))));
                //$$ int modifyX = Math.min(colMissX + missWidth + 8, replaceX - BTN_GAP - BTN_IGNORE_W);
                //$$ if (modifyX >= colMissX) {
                    //$$ ButtonGeneric modifyBtn =
                            //$$ new ButtonGeneric(
                                    //$$ modifyX,
                                    //$$ rowY + 1,
                                    //$$ BTN_IGNORE_W,
                                    //$$ 20,
                                    //$$ I18n.tr("litematlist.button.modify_count"));
                    //$$ modifyBtn.setRenderDefaultBackground(true);
                    //$$ final MaterialRow modifyRow = row;
                    //$$ this.addButton(
                            //$$ modifyBtn,
                            //$$ (IButtonActionListener)
                                    //$$ (b, mb) ->
                                            //$$ Minecraft.getInstance()
                                                    //$$ .setScreenAndShow(
                                                            //$$ new MaterialCountEditScreen(
                                                                    //$$ this,
                                                                    //$$ showManualModify
                                                                            //$$ ? modifyRow.manualCount
                                                                            //$$ : modifyRow.totalCount,
                                                                    //$$ newTotal -> {
                                                                        //$$ applyMaterialCountChange(
                                                                                //$$ modifyRow,
                                                                                //$$ newTotal);
                                                                        //$$ this.loaded = false;
                                                                    //$$ })));
//#endif
                }
            }
        }
    }

    private void ignoreItem(int visibleIdx) {
        replacingRow = -1;
        List<MaterialRow> displayRows = getSortedRows();
        if (visibleIdx >= 0 && visibleIdx < displayRows.size()) {
            MaterialRow row = displayRows.get(visibleIdx);
            if (row.exact) {
                // 精确物品：按精确ID加入忽略集合
                if (isRowPinned(row)) return;
                currentExactIgnored.add(row.name);
            } else {
                if (isRowPinned(row)) return;
                currentIgnored.add(row.item);
            }
            // 清除缓存的原材料分析数据，下一次打开原材料列表时重新分析（排除已忽略物品）
            String pathKey = listKey();
            rawMaterials.remove(pathKey);
            rawMaterialRedundancy.remove(pathKey);
            savePersistence();
            reinjectIfUploaded();
            MaterialListHudRenderer.refreshHud();
        }
    }

//#if MC < 260102
    /** 忽略「手动添加」来源：直接移除本列表中该物品的手动添加数量 */
    private void ignoreManualSource(MaterialRow row) {
        String key = itemKey(row.item);
        if (key.isEmpty()) {
            return;
        }
        MaterialDataStore.setManualMaterialCount(listKey(), key, 0);
        this.manualCounts.remove(key);
        this.expandedItems.remove(key);
        this.loaded = false;
        MaterialListHudRenderer.refreshHud();
    }

//#endif
    /** 当前条目是否为玩家导入的材料列表文件（txt/json/csv） */
    private boolean isPlayerImportedList() {
        if (filePath == null) return false;
        String name = filePath.getFileName().toString().toLowerCase();
        return name.endsWith(".txt") || name.endsWith(".json") || name.endsWith(".csv");
    }

    /** 修改数量使用的稳定物品键（精确物品按精确ID，普通物品按物品ID） */
    private static String materialCountKey(MaterialRow row) {
        if (row.exact) {
            return "exact:" + row.name;
        }
//#if MC >= 11904
        return BuiltInRegistries.ITEM.getKey(row.originalItem).toString();
//#else
        //$$ return Registry.ITEM.getKey(row.originalItem).toString();
//#endif
    }

    /** 该行是否已置顶（普通物品按 Item，精确物品按精确ID） */
    private boolean isRowPinned(MaterialRow row) {
        if (!allowPin) return false;
        return row.exact
                ? currentExactPinned.contains(row.name)
                : currentPinned.contains(row.originalItem);
    }

    /** 该行是否已忽略（普通物品按 Item，精确物品按精确ID） */
    private boolean isRowIgnored(MaterialRow row) {
        return row.exact
                ? currentExactIgnored.contains(row.name)
                : currentIgnored.contains(row.item);
    }

    /** 精确物品是否已被替换（替换映射按精确ID记录）；被替换后悬停不再显示原精确ID，取消替换后恢复。 */
    private boolean isExactReplaced(String exactId) {
        Map<String, String> exactFileRepl = exactReplacements.get(filePath.toString());
        return exactFileRepl != null && exactFileRepl.containsKey(exactId);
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
    //$$ private void drawWrappedTooltip(GuiGraphicsExtractor gfx, String text, int mouseX, int mouseY) {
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
        //$$ gfx.setComponentTooltipForNextFrame(this.font, lines, mouseX, mouseY);
//#endif
    }

    private List<MaterialRow> getVisibleRowsOnly() {
        List<MaterialRow> visible = new ArrayList<>();
        for (MaterialRow row : rows) {
            if (isRowIgnored(row)) continue;
            if (hideNoMissing) {
                int haveCount = getRowHaveCount(row);
                if (getEffectiveTotal(row) - haveCount <= 0) continue;
            }
            // 搜索过滤（中文名/拼音全拼/拼音首字母/英文ID；精确物品同时支持按完整精确ID搜索）
            if (searchActive && !searchText.isEmpty()) {
//#if MC >= 11904
                String itemId = BuiltInRegistries.ITEM.getKey(row.item).toString();
//#else
                //$$ String itemId = Registry.ITEM.getKey(row.item).toString();
//#endif
                String displayName =
                        row.displayText != null ? row.displayText.getString() : row.name;
                if (!PinyinSearch.matches(searchText, displayName, itemId)
                        && !row.name.contains(searchText)) continue;
            }
            visible.add(row);
        }

        List<Item> reorder = reorderedItems.get(filePath);
        if (reorder != null && !reorder.isEmpty()) {
            Map<Item, MaterialRow> rowMap = new HashMap<>();
            List<MaterialRow> exactRows = new ArrayList<>();
            for (MaterialRow row : visible) {
                if (row.exact) {
                    // 精确物品行不参与手动重排，保持在列表末尾
                    exactRows.add(row);
                    continue;
                }
                rowMap.put(row.originalItem, row);
            }
            List<MaterialRow> ordered = new ArrayList<>();
            for (Item item : reorder) {
                MaterialRow row = rowMap.get(item);
                if (row != null) {
                    ordered.add(row);
                    rowMap.remove(item);
                }
            }
            ordered.addAll(rowMap.values());
            ordered.addAll(exactRows);
            visible = ordered;
        }
//#if MC >= 12101
        // 标记材料模式：将已标记的材料排到最前面（精确物品按精确ID一并参与）
//#else
//$$
//#endif
        if (allowPin && (!currentPinned.isEmpty() || !currentExactPinned.isEmpty())) {
            List<MaterialRow> pinned = new ArrayList<>();
            List<MaterialRow> unpinned = new ArrayList<>();
            for (MaterialRow row : visible) {
                if (isRowPinned(row)) {
                    pinned.add(row);
                } else {
                    unpinned.add(row);
                }
            }
            pinned.addAll(unpinned);
            visible = pinned;
        }
        return visible;
    }

    public static int getPlayerItemCount(Item item) {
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
    private int getRowHaveCount(MaterialRow row) {
        int have = 0;
        // 「是否计算背包数据」关闭后不再统计玩家背包，只统计备货区域
        if (Configs.FeatureToggles.COUNT_INVENTORY_MATERIALS.getBooleanValue()) {
            if (row.exact && row.itemStack != null && !row.itemStack.isEmpty()) {
                have = getExactPlayerCount(row.itemStack);
            } else {
                have = getPlayerItemCount(row.item);
            }
        }
        // 已绑定到本材料列表的备货区域，其容器缓存也计入「已有」
        if (!virtualEntry && filePath != null) {
            have +=
                    StockingManager.getCountForPath(
                            filePath, row.item, row.exact ? row.itemStack : null);
        }
        return have;
    }

//#if MC >= 12101
    /** 玩家背包中与目标堆叠「物品+组件」完全一致的数量（含潜影盒内部） */
//#else
    //$$ /** 玩家背包中与目标堆叠「物品+NBT 数据」完全一致（忽略数量）的数量（含潜影盒内部） */
//#endif
    public static int getExactPlayerCount(ItemStack target) {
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
//#if MC == 11701
    //$$ }
//$$
    //$$ /** 与原版物品栏一致地绘制物品图标：先恢复深度测试，避免面片叠加显得过亮 */
    //$$ public static void drawVanillaItemIcon(ItemStack stack, int x, int y) {
        //$$ RenderSystem.enableDepthTest();
        //$$ Minecraft.getInstance().getItemRenderer().renderAndDecorateFakeItem(stack, x, y);
//#endif
    }

    /** 按实际像素宽度截断显示名（超出时以…结尾）；未超出返回原文 */
    private String truncateNameByWidth(String name, int maxWidth) {
        if (this.font.width(name) <= maxWidth) return name;
        String ellipsis = "…";
        int limit = maxWidth - this.font.width(ellipsis);
        int w = 0;
        for (int i = 0; i < name.length(); i++) {
            int cw = this.font.width(String.valueOf(name.charAt(i)));
            if (w + cw > limit) return name.substring(0, i) + ellipsis;
            w += cw;
        }
        return name;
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

//#if MC >= 260200
    //$$ /** 绘制简易悬停提示框（26.x 无原生 tooltip API，统一手绘黑框+白字） */
//#endif
//#if MC >= 260102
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
    private List<MaterialRow> getSortedRows() {
        List<MaterialRow> visible = getVisibleRowsOnly();

//#if MC >= 12101
        // 分离置顶和非置顶（精确物品按精确ID一并参与）
//#endif
        if (allowPin && (!currentPinned.isEmpty() || !currentExactPinned.isEmpty())) {
            List<MaterialRow> pinned = new ArrayList<>();
            List<MaterialRow> unpinned = new ArrayList<>();
            for (MaterialRow row : visible) {
                if (isRowPinned(row)) {
                    pinned.add(row);
                } else {
                    unpinned.add(row);
                }
            }
            pinned.addAll(unpinned);
            return flattenDisplayRows(pinned);
        }

        return flattenDisplayRows(visible);
    }

//#if MC < 260102
    /**
     * 将「原有来源 + 手动添加」折叠物品展开为固定行高的显示行：
     * 主行显示总计；展开后追加「材料列表」与「手动添加」两个来源子行。
     */
//#else
    //$$ /**
     //$$ * Flatten folded items into fixed-height display rows:
     //$$ * main row shows the total, expanded rows show list source and manual source.
     //$$ */
//#endif
    private List<MaterialRow> flattenDisplayRows(List<MaterialRow> parents) {
        List<MaterialRow> out = new ArrayList<>();
        for (MaterialRow row : parents) {
            int manual = getManualCount(row);
            int base = row.totalCount;
            int shownTotal = base + manual;
            out.add(
                    new MaterialRow(
                            row.itemStack,
                            row.name,
                            shownTotal,
                            row.item,
                            row.originalItem,
                            Math.max(0, shownTotal - getRowHaveCount(row)),
                            row.exact,
                            row.displayText,
                            base,
                            manual,
                            MaterialRow.ROW_MAIN));
            if (!row.exact && base > 0 && manual > 0 && expandedItems.contains(itemKey(row.item))) {
                out.add(
                        new MaterialRow(
                                row.itemStack,
                                row.name,
                                base,
                                row.item,
                                row.originalItem,
                                0,
                                row.exact,
                                row.displayText,
                                base,
                                manual,
                                MaterialRow.ROW_BASE));
                out.add(
                        new MaterialRow(
                                new ItemStack(row.item),
                                row.name,
                                manual,
                                row.item,
                                row.originalItem,
                                0,
                                false,
                                null,
//#if MC < 260102
                                0,
//#else
                                //$$ base,
//#endif
                                manual,
                                MaterialRow.ROW_MANUAL));
            }
        }
        return out;
//#if MC >= 260102
    //$$ }
//$$
    //$$ /** manual count of a row */
    //$$ private int getManualCount(MaterialRow row) {
        //$$ if (row.exact) return 0;
        //$$ String key = itemKey(row.item);
        //$$ if (key.isEmpty()) return 0;
        //$$ Integer count = manualCounts.get(key);
        //$$ return count == null ? 0 : count;
    //$$ }
//$$
    //$$ /** displayed total = file total + manual count */
    //$$ private int getEffectiveTotal(MaterialRow row) {
        //$$ return row.totalCount + getManualCount(row);
    //$$ }
//$$
    //$$ private boolean isFoldable(MaterialRow row) {
        //$$ return !row.exact && row.totalCount > 0 && getManualCount(row) > 0;
    //$$ }
//$$
    //$$ private boolean isExpanded(MaterialRow row) {
        //$$ return isFoldable(row) && expandedItems.contains(itemKey(row.item));
    //$$ }
//$$
    //$$ /** add rows for manual items that are not part of the file source */
    //$$ private void buildManualOnlyRows() {
        //$$ Set<String> existing = new HashSet<>();
        //$$ for (MaterialRow row : rows) {
            //$$ if (row.exact) continue;
            //$$ String key = itemKey(row.item);
            //$$ if (!key.isEmpty()) existing.add(key);
        //$$ }
        //$$ for (Map.Entry<String, Integer> e : manualCounts.entrySet()) {
            //$$ if (e.getValue() == null || e.getValue() <= 0) continue;
            //$$ if (existing.contains(e.getKey())) continue;
            //$$ Item item = itemFromId(e.getKey());
            //$$ if (item == null || item == Items.AIR) continue;
            //$$ rows.add(
                    //$$ new MaterialRow(
                            //$$ new ItemStack(item),
                            //$$ item.getName(new ItemStack(item)).getString(),
                            //$$ 0,
                            //$$ item,
                            //$$ item,
                            //$$ 0));
        //$$ }
    //$$ }
//$$
    //$$ /** registry id of an item, used as stable key */
    //$$ private static String itemKey(Item item) {
        //$$ Identifier id = BuiltInRegistries.ITEM.getKey(item);
        //$$ return id != null ? id.toString() : "";
    //$$ }
//$$
    //$$ /** resolve item by registry id */
    //$$ private static Item itemFromId(String itemId) {
        //$$ try {
            //$$ return BuiltInRegistries.ITEM
                    //$$ .get(Identifier.parse(itemId))
                    //$$ .map(h -> h.value())
                    //$$ .orElse(null);
        //$$ } catch (Exception e) {
            //$$ return null;
        //$$ }
    //$$ }
//$$
    //$$ /** picker callback: ask for amount then add to this list */
    //$$ private void onBlockPicked(BlockState state) {
        //$$ if (state == null) return;
        //$$ Item item = state.getBlock().asItem();
        //$$ if (item == null || item == Items.AIR) return;
        //$$ String key = itemKey(item);
        //$$ Minecraft.getInstance()
                //$$ .setScreenAndShow(
                        //$$ new MaterialAmountInputScreen(
                                //$$ this,
                                //$$ new ItemStack(item),
                                //$$ item.getName(new ItemStack(item)).getString(),
                                //$$ 1,
                                //$$ 1,
                                //$$ amount -> {
                                    //$$ MaterialDataStore.addManualMaterial(listKey(), key, amount);
                                    //$$ this.expandedItems.remove(key);
                                    //$$ this.loaded = false;
                                //$$ }));
    //$$ }
//$$
    //$$ /** write a new base total or manual count, depending on the row kind */
    //$$ private void applyMaterialCountChange(MaterialRow row, int newValue) {
        //$$ if (row.isManualSub()) {
            //$$ MaterialDataStore.setManualMaterialCount(listKey(), itemKey(row.item), newValue);
        //$$ } else if (row.isMain() && row.manualCount > 0 && row.baseCount == 0) {
            //$$ MaterialDataStore.setManualMaterialCount(listKey(), itemKey(row.item), newValue);
        //$$ } else {
            //$$ MaterialDataStore.setMaterialCountOverride(
                    //$$ filePath.toString(), materialCountKey(row), newValue);
        //$$ }
        //$$ this.loaded = false;
//#endif
    }

    private List<MaterialRow> sortRowList(List<MaterialRow> list) {
        List<SortableRow> sortable = new ArrayList<>();
        for (MaterialRow row : list) {
            int haveCount = getRowHaveCount(row);
            sortable.add(new SortableRow(row, haveCount, Math.max(0, row.totalCount - haveCount)));
        }

        Comparator<SortableRow> cmp =
                switch (sortMode) {
                    case TOTAL_DESC ->
                            Comparator.comparingInt((SortableRow r) -> r.row.totalCount).reversed();
                    case TOTAL_ASC -> Comparator.comparingInt(r -> r.row.totalCount);
                    case HAVE_DESC ->
                            Comparator.comparingInt((SortableRow r) -> r.haveCount).reversed();
                    case HAVE_ASC -> Comparator.comparingInt(r -> r.haveCount);
                    case MISS_DESC ->
                            Comparator.comparingInt((SortableRow r) -> r.missCount).reversed();
                    case MISS_ASC -> Comparator.comparingInt(r -> r.missCount);
                    default -> null;
                };

        if (cmp == null) return list;
        sortable.sort(cmp);
        return sortable.stream().map(r -> r.row).toList();
    }

    private record SortableRow(MaterialRow row, int haveCount, int missCount) {}

    private void handleHeaderClick(double mouseX, double mouseY) {
        if (mouseY < HEADER_Y || mouseY > HEADER_Y + HEADER_HEIGHT) return;

        SortMode newMode;
        if (mouseX >= colTotalX - 20 && mouseX <= colTotalX + 30) {
            newMode =
                    (sortMode == SortMode.TOTAL_DESC)
                            ? SortMode.TOTAL_ASC
                            : (sortMode == SortMode.TOTAL_ASC)
                                    ? SortMode.NONE
                                    : SortMode.TOTAL_DESC;
        } else if (mouseX >= colHaveX - 20 && mouseX <= colHaveX + 30) {
            newMode =
                    (sortMode == SortMode.HAVE_DESC)
                            ? SortMode.HAVE_ASC
                            : (sortMode == SortMode.HAVE_ASC) ? SortMode.NONE : SortMode.HAVE_DESC;
        } else if (mouseX >= colMissX - 20 && mouseX <= colMissX + 30) {
            newMode =
                    (sortMode == SortMode.MISS_DESC)
                            ? SortMode.MISS_ASC
                            : (sortMode == SortMode.MISS_ASC) ? SortMode.NONE : SortMode.MISS_DESC;
        } else return;
        sortMode = newMode;
        persistedDetailSortMode = sortMode.name();
        savePersistence();
        if (newMode != SortMode.NONE) {

            Comparator<MaterialRow> cmp =
                    switch (newMode) {
                        case TOTAL_DESC ->
                                Comparator.comparingInt((MaterialRow r) -> getEffectiveTotal(r))
                                        .reversed();
                        case TOTAL_ASC -> Comparator.comparingInt(r -> getEffectiveTotal(r));
                        case HAVE_DESC ->
                                Comparator.comparingInt(
                                                (MaterialRow r) ->
                                                        getEffectiveTotal(r) - r.missingCount)
                                        .reversed();
                        case HAVE_ASC ->
                                Comparator.comparingInt(r -> getEffectiveTotal(r) - r.missingCount);
                        case MISS_DESC ->
                                Comparator.comparingInt((MaterialRow r) -> r.missingCount)
                                        .reversed();
                        case MISS_ASC -> Comparator.comparingInt(r -> r.missingCount);
                        default -> null;
                    };
            if (cmp != null) rows.sort(cmp);
        }
        initGui();
    }

    private void replaceItem(MaterialRow target, Item newItem) {
//#if MC < 260102
        // 仅手动添加的物品：把手动数量迁移到新物品
//#endif
        if (target.baseCount == 0 && target.manualCount > 0) {
            String oldKey = itemKey(target.item);
            String newKey = itemKey(newItem);
            int count = manualCounts.containsKey(oldKey) ? manualCounts.get(oldKey) : 0;
            if (count > 0 && !oldKey.isEmpty() && !newKey.isEmpty() && !oldKey.equals(newKey)) {
                MaterialDataStore.setManualMaterialCount(listKey(), oldKey, 0);
                MaterialDataStore.addManualMaterial(listKey(), newKey, count);
            }
            this.expandedItems.remove(oldKey);
            this.loaded = false;
            return;
        }
        if (filePath == null) return;
//#if MC >= 12101
        String pathKey = filePath.toString();
//#endif
        // 精确物品：按精确ID记录替换映射，随后重建行（保留精确键 row.name 与 exact 标记）
        if (target.exact) {
//#if MC < 12101
            //$$ String pathKey = filePath.toString();
//#endif
//#if MC >= 11904 && MC < 12111
            ResourceLocation newId = BuiltInRegistries.ITEM.getKey(newItem);
//#elseif MC == 11701
            //$$ ResourceLocation newId = Registry.ITEM.getKey(newItem);
//#else
            //$$ Identifier newId = BuiltInRegistries.ITEM.getKey(newItem);
//#endif
            if (newId != null) {
                Map<String, String> exactFileRepl =
                        exactReplacements.computeIfAbsent(pathKey, k -> new HashMap<>());
                exactFileRepl.put(target.name, newId.toString());
            }
            savePersistence();
            rawMaterials.remove(pathKey);
            rawMaterialRedundancy.remove(pathKey);
            loadMaterials(); // 依据映射重建全部行，精确行展示替换后物品
            reinjectIfUploaded();
            MaterialListHudRenderer.refreshHud();
            initGui();
            return;
        }
        for (int i = 0; i < rows.size(); i++) {
            if (!rows.get(i).exact && rows.get(i).item == target.item) {
                MaterialRow old = rows.get(i);
                rows.set(
                        i,
                        new MaterialRow(
                                new ItemStack(newItem, old.totalCount),
//#if MC >= 12104 && MC < 260102
                                newItem.getName().getString(),
//#elseif MC < 12104
                                //$$ newItem.getDescription().getString(),
//#else
                                //$$ newItem.getName(new ItemStack(newItem)).getString(),
//#endif
                                old.totalCount,
                                newItem,
                                old.originalItem,
                                old.missingCount));
                break;
            }
        }

//#if MC < 12101
        //$$ String pathKey = filePath.toString();
//#endif
        Map<String, String> fileReplacements =
                replacements.computeIfAbsent(pathKey, k -> new HashMap<>());
//#if MC >= 11904 && MC < 12111
        ResourceLocation origId = BuiltInRegistries.ITEM.getKey(target.originalItem);
        ResourceLocation newId = BuiltInRegistries.ITEM.getKey(newItem);
//#elseif MC == 11701
        //$$ ResourceLocation origId = Registry.ITEM.getKey(target.originalItem);
        //$$ ResourceLocation newId = Registry.ITEM.getKey(newItem);
//#else
        //$$ Identifier origId = BuiltInRegistries.ITEM.getKey(target.originalItem);
        //$$ Identifier newId = BuiltInRegistries.ITEM.getKey(newItem);
//#endif
        if (origId != null && newId != null) {
            fileReplacements.put(origId.toString(), newId.toString());
        }
        savePersistence();
//#if MC >= 12101
        // 清除缓存的原材料分析数据，确保下次打开原材料列表时重新分析
//#else
//$$
//#endif
        rawMaterials.remove(pathKey);
        rawMaterialRedundancy.remove(pathKey);
        reinjectIfUploaded();
        MaterialListHudRenderer.refreshHud();
        initGui();
    }

    private void restoreOriginalItem(MaterialRow target) {
        if (filePath == null) return;
//#if MC >= 12101
        String pathKey = filePath.toString();
//#endif
        // 精确物品：从精确替换映射移除，随后重建行恢复原始精确堆叠（含组件）
        if (target.exact) {
//#if MC < 12101
            //$$ String pathKey = filePath.toString();
//#endif
            Map<String, String> exactFileRepl = exactReplacements.get(pathKey);
            if (exactFileRepl != null) {
                exactFileRepl.remove(target.name);
                if (exactFileRepl.isEmpty()) {
                    exactReplacements.remove(pathKey);
                }
            }
            savePersistence();
            rawMaterials.remove(pathKey);
            rawMaterialRedundancy.remove(pathKey);
            loadMaterials(); // 依据映射重建全部行，精确行恢复原状
            reinjectIfUploaded();
            MaterialListHudRenderer.refreshHud();
            replacingRow = -1;
            return;
        }
        for (int i = 0; i < rows.size(); i++) {
//#if MC >= 12101
            // 通过 originalItem 匹配：替换后 target.item 是旧物品，rows[i].item 是新物品，不能直接 == 比较
//#else
//$$
//#endif
            if (!rows.get(i).exact && rows.get(i).originalItem == target.originalItem) {
                MaterialRow old = rows.get(i);
                Item orig = old.originalItem;
                rows.set(
                        i,
                        new MaterialRow(
                                new ItemStack(orig, old.totalCount),
//#if MC >= 12104 && MC < 260102
                                orig.getName().getString(),
//#elseif MC < 12104
                                //$$ orig.getDescription().getString(),
//#else
                                //$$ orig.getName(new ItemStack(orig)).getString(),
//#endif
                                old.totalCount,
                                orig,
                                orig,
                                old.missingCount));
                break;
            }
        }

//#if MC < 12101
        //$$ String pathKey = filePath.toString();
//#endif
        Map<String, String> fileReplacements = replacements.get(pathKey);
        if (fileReplacements != null) {
//#if MC >= 11904 && MC < 12111
            ResourceLocation origId = BuiltInRegistries.ITEM.getKey(target.originalItem);
//#elseif MC == 11701
            //$$ ResourceLocation origId = Registry.ITEM.getKey(target.originalItem);
//#else
            //$$ Identifier origId = BuiltInRegistries.ITEM.getKey(target.originalItem);
//#endif
            if (origId != null) {
                fileReplacements.remove(origId.toString());
                if (fileReplacements.isEmpty()) {
                    replacements.remove(pathKey);
                }
            }
        }
        savePersistence();
//#if MC >= 12101
        // 清除缓存的原材料分析数据，确保下次打开原材料列表时重新分析
//#else
//$$
//#endif
        rawMaterials.remove(pathKey);
        rawMaterialRedundancy.remove(pathKey);
        reinjectIfUploaded();
        MaterialListHudRenderer.refreshHud();
        replacingRow = -1;
    }

    private void exportMaterials(String format) {
        try {
            Path mcRoot = Minecraft.getInstance().gameDirectory.toPath().resolve("litematlist");
            Path dir;

            if (this.filePath != null
                    && this.filePath.getParent() != null
                    && this.filePath.getParent().getParent() != null) {
                Path grandParent = this.filePath.getParent().getParent();
                if ("project".equals(grandParent.getFileName().toString())) {
//#if MC >= 12101
                    // 项目文件夹导出: .minecraft/litematlist/<project>/
//#else
//$$
//#endif
                    String projectName = this.filePath.getParent().getFileName().toString();
                    dir = mcRoot.resolve(PersistenceFiles.directoryName(projectName));
                } else {
                    dir = mcRoot;
                }
            } else {
                dir = mcRoot;
            }
            Files.createDirectories(dir);
            String dateStr = new SimpleDateFormat("yyyy-MM-dd_HH.mm.ss").format(new Date());
            String safeName = schematicName.replaceAll("[\\\\/:*?\"<>|]", "_");
            String fileName = safeName + "_" + dateStr + "." + format;
            Path filePath = dir.resolve(fileName);

            List<MaterialListExporter.Row> exportRows = new ArrayList<>();
            for (MaterialRow row : rows) {
                if (isRowIgnored(row)) continue;
//#if MC >= 11904 && MC < 12111
                ResourceLocation id = BuiltInRegistries.ITEM.getKey(row.item);
//#elseif MC == 11701
                //$$ ResourceLocation id = Registry.ITEM.getKey(row.item);
//#else
                //$$ Identifier id = BuiltInRegistries.ITEM.getKey(row.item);
//#endif
                String itemId = row.exact ? row.name : (id != null ? id.toString() : "unknown");
                int have = getRowHaveCount(row);
                int total = getEffectiveTotal(row);
                exportRows.add(
                        new MaterialListExporter.Row(
                                itemId,
                                row.name != null ? row.name : "",
                                total,
                                Math.max(0, total - have),
                                Math.min(have, total)));
            }
            String title = "原理图'" + schematicName + "'材料列表";
            if ("txt".equals(format)) {
                MaterialListExporter.writeTxt(filePath, title, exportRows);
            } else if ("csv".equals(format)) {
                MaterialListExporter.writeCsv(filePath, exportRows);
            } else {
                MaterialListExporter.writeJson(filePath, schematicName, title, exportRows);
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
//#endif
//#if MC == 11701 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
                client.player.displayClientMessage(msg, false);
//#elseif MC >= 11904 && MC < 12101
                        //$$ Component.translatable("litematlist.message.exported", fmt).append(link);
//#endif
//#if MC == 11904 || MC == 12001 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
                //$$ client.player.sendSystemMessage(msg);
//#endif
            }
        } catch (Exception e) {
//#if MC < 12101
            //$$ LitematListMod.LOGGER.error("Export failed", e);
        //$$ }
    //$$ }
//$$
    //$$ @Override
//#endif
//#if MC >= 12101
            LitematListMod.LOGGER.error("导出失败", e);
        }
    }

    @Override
//#elseif MC < 12001
    //$$ public void render(PoseStack matrices, int mouseX, int mouseY, float partialTicks) {
        //$$ this.renderBackground(matrices);
//#endif
//#if MC >= 12001 && MC < 260102
    public void render(GuiGraphics drawContext, int mouseX, int mouseY, float partialTicks) {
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

        List<MaterialRow> displayRows = getSortedRows();

        int listRight = this.width - 8;
        int listBottom = LIST_TOP + visibleRows * ROW_HEIGHT;

//#if MC >= 12001 && MC < 260102
        drawContext.fill(8, LIST_TOP - 2, listRight, listBottom + 2, 0x40000000);
//#elseif MC < 12001
        //$$ GuiComponent.fill(matrices, 8, LIST_TOP - 2, listRight, listBottom + 2, 0x40000000);
//#else
        //$$ ctx.fill(8, LIST_TOP - 2, listRight, listBottom + 2, 0x40000000);
//#endif

        hoveredRow = -1;
        hoveredColumn = -1;
        int maxIdx = Math.min(displayRows.size(), scrollOffset + visibleRows);

        for (int i = scrollOffset; i < maxIdx; i++) {
            MaterialRow row = displayRows.get(i);
            int rowY = LIST_TOP + (i - scrollOffset) * ROW_HEIGHT;
            boolean isReplacing = (replacingRow == i);

            if (isReplacing) {
//#if MC >= 12001 && MC < 260102
                drawContext.fill(10, rowY, listRight, rowY + ROW_HEIGHT, 0x60FFFF00);
//#elseif MC < 12001
                //$$ GuiComponent.fill(matrices, 10, rowY, listRight, rowY + ROW_HEIGHT, 0x60FFFF00);
//#else
                //$$ ctx.fill(10, rowY, listRight, rowY + ROW_HEIGHT, 0x60FFFF00);
//#endif
            } else if (mouseX >= 10
                    && mouseX <= listRight
                    && mouseY >= rowY
                    && mouseY < rowY + ROW_HEIGHT) {
                hoveredRow = row.isMain() ? i : hoveredRow;
//#if MC >= 12001 && MC < 260102
                drawContext.fill(10, rowY, listRight, rowY + ROW_HEIGHT, 0x40FFFFFF);
//#elseif MC < 12001
                //$$ GuiComponent.fill(matrices, 10, rowY, listRight, rowY + ROW_HEIGHT, 0x40FFFFFF);
//#endif
//#if MC < 260102

                if (row.isMain()) {
                    int totalW = this.font.width(String.valueOf(row.totalCount));
                    int haveW = this.font.width(String.valueOf(getRowHaveCount(row)));
                    int missW =
                            this.font.width(
                                    String.valueOf(
                                            Math.max(0, row.totalCount - getRowHaveCount(row))));

                    if (mouseX >= colTotalX - 10 && mouseX <= colTotalX + totalW + 10) {
                        hoveredColumn = 0;
                    } else if (mouseX >= colHaveX - 10 && mouseX <= colHaveX + haveW + 10) {
                        hoveredColumn = 1;
                    } else if (mouseX >= colMissX - 10 && mouseX <= colMissX + missW + 10) {
                        hoveredColumn = 2;
                    }
//#else
                //$$ ctx.fill(10, rowY, listRight, rowY + ROW_HEIGHT, 0x40FFFFFF);
//$$
                //$$ int totalW = this.font.width(String.valueOf(row.totalCount));
                //$$ int haveW = this.font.width(String.valueOf(getRowHaveCount(row)));
                //$$ int missW =
                        //$$ this.font.width(
                                //$$ String.valueOf(Math.max(0, row.totalCount - getRowHaveCount(row))));
//$$
                //$$ if (mouseX >= colTotalX - 10 && mouseX <= colTotalX + totalW + 10) {
                    //$$ hoveredColumn = 0;
                //$$ } else if (mouseX >= colHaveX - 10 && mouseX <= colHaveX + haveW + 10) {
                    //$$ hoveredColumn = 1;
                //$$ } else if (mouseX >= colMissX - 10 && mouseX <= colMissX + missW + 10) {
                    //$$ hoveredColumn = 2;
//#endif
                }
            } else if ((i - scrollOffset) % 2 == 0) {
//#if MC >= 12001 && MC < 260102
                drawContext.fill(10, rowY, listRight, rowY + ROW_HEIGHT, 0x10FFFFFF);
            }
        }

        drawContext.fill(8, HEADER_Y, listRight, HEADER_Y + HEADER_HEIGHT, 0x60000000);
//#elseif MC < 12001
                //$$ GuiComponent.fill(matrices, 10, rowY, listRight, rowY + ROW_HEIGHT, 0x10FFFFFF);
            //$$ }
        //$$ }
//$$
        //$$ GuiComponent.fill(matrices, 8, HEADER_Y, listRight, HEADER_Y + HEADER_HEIGHT, 0x60000000);
//#else
                //$$ ctx.fill(10, rowY, listRight, rowY + ROW_HEIGHT, 0x10FFFFFF);
            //$$ }
        //$$ }
//$$
        //$$ ctx.fill(8, HEADER_Y, listRight, HEADER_Y + HEADER_HEIGHT, 0x60000000);
//#endif

        int sortColX =
                switch (sortMode) {
                    case TOTAL_DESC, TOTAL_ASC -> colTotalX;
                    case HAVE_DESC, HAVE_ASC -> colHaveX;
                    case MISS_DESC, MISS_ASC -> colMissX;
                    default -> -1;
                };
        if (sortColX > 0) {
//#if MC >= 12001 && MC < 260102
            drawContext.fill(
                    sortColX - 20, HEADER_Y, sortColX + 30, HEADER_Y + HEADER_HEIGHT, 0x40FFFF88);
        }

        super.render(drawContext, mouseX, mouseY, partialTicks);
//#elseif MC < 12001
            //$$ GuiComponent.fill(
                    //$$ matrices,
                    //$$ sortColX - 20,
                    //$$ HEADER_Y,
                    //$$ sortColX + 30,
                    //$$ HEADER_Y + HEADER_HEIGHT,
                    //$$ 0x40FFFF88);
        //$$ }
//$$
        //$$ super.render(matrices, mouseX, mouseY, partialTicks);
//#else
            //$$ ctx.fill(sortColX - 20, HEADER_Y, sortColX + 30, HEADER_Y + HEADER_HEIGHT, 0x40FFFF88);
        //$$ }
//$$
//#endif
//#if MC >= 260102 && MC < 260400
        //$$ super.extractRenderState(gfx, mouseX, mouseY, partialTicks);
//#elseif MC == 260400
        //$$ super.extractRenderState(gfx);
//#endif

//#if MC >= 12101
        // 自定义渲染隐藏按钮文字（开=绿色，关=红色）
//#endif
        if (!hideBtnLabel.isEmpty()) {
//#if MC >= 12101
            int colonIdx = hideBtnLabel.indexOf("：");
            if (colonIdx < 0) colonIdx = hideBtnLabel.indexOf(":");
//#else
            //$$ int colonIdx = hideBtnLabel.indexOf(":");
            //$$ if (colonIdx < 0) colonIdx = hideBtnLabel.indexOf("：");
//#endif
            if (colonIdx > 0) {
                String prefix = hideBtnLabel.substring(0, colonIdx + 1);
                String status = hideBtnLabel.substring(colonIdx + 1);
                int prefixW = this.font.width(prefix);
                int textX = hideBtnX + 4;
                int textY = hideBtnY + 5;
//#if MC >= 12001 && MC < 260102
                drawContext.drawString(this.font, prefix, textX, textY, 0xFFFFFFFF);
//#elseif MC < 12001
                //$$ this.font.drawShadow(matrices, prefix, textX, textY, 0xFFFFFFFF);
//#else
                //$$ ctx.drawString(this.font, prefix, textX, textY, 0xFFFFFFFF);
//#endif
                int statusColor = hideNoMissing ? 0xFF55FF55 : 0xFFFF5555;
//#if MC >= 12001 && MC < 260102
                drawContext.drawString(this.font, status, textX + prefixW, textY, statusColor);
//#elseif MC < 12001
                //$$ this.font.drawShadow(matrices, status, textX + prefixW, textY, statusColor);
//#endif
//#if MC < 260102
            }
        }
//#endif
//#if MC < 12101
//$$
//#elseif MC >= 260102
                //$$ ctx.drawString(this.font, status, textX + prefixW, textY, statusColor);
            //$$ }
        //$$ }
//#endif
//#if MC >= 12101
        // 自定义渲染标记按钮文字（开=绿色，关=红色）
//#endif
        if (!pinBtnLabel.isEmpty()) {
//#if MC >= 12101
            int colonIdx = pinBtnLabel.indexOf("：");
            if (colonIdx < 0) colonIdx = pinBtnLabel.indexOf(":");
//#else
            //$$ int colonIdx = pinBtnLabel.indexOf(":");
            //$$ if (colonIdx < 0) colonIdx = pinBtnLabel.indexOf("：");
//#endif
            if (colonIdx > 0) {
                String prefix = pinBtnLabel.substring(0, colonIdx + 1);
                String status = pinBtnLabel.substring(colonIdx + 1);
                int prefixW = this.font.width(prefix);
                int textX = pinBtnX + 4;
                int textY = pinBtnY + 5;
//#if MC >= 12001 && MC < 260102
                drawContext.drawString(this.font, prefix, textX, textY, 0xFFFFFFFF);
//#elseif MC < 12001
                //$$ this.font.drawShadow(matrices, prefix, textX, textY, 0xFFFFFFFF);
//#else
                //$$ ctx.drawString(this.font, prefix, textX, textY, 0xFFFFFFFF);
//#endif
                int statusColor = allowPin ? 0xFF55FF55 : 0xFFFF5555;
//#if MC >= 12001 && MC < 260102
                drawContext.drawString(this.font, status, textX + prefixW, textY, statusColor);
//#elseif MC < 12001
                //$$ this.font.drawShadow(matrices, status, textX + prefixW, textY, statusColor);
//#else
                //$$ ctx.drawString(this.font, status, textX + prefixW, textY, statusColor);
//#endif
            }
        }

        // 悬停精确物品时待绘制的预览（在文字层之后绘制，保证在最上层）
        ItemStack hoveredExactStack = null;
        String hoveredFullName = null;
        String hoveredItemId = null; // 悬停普通物品图标时显示的物品ID
        for (int i = scrollOffset; i < maxIdx; i++) {
            MaterialRow row = displayRows.get(i);
            int rowY = LIST_TOP + (i - scrollOffset) * ROW_HEIGHT;

            if (!row.isMain()) {
                int subIconX = 23;
                int subNameX = 43;
                String label =
                        row.isManualSub()
                                ? I18n.tr("litematlist.label.manual_source")
                                : I18n.tr("litematlist.label.list_source");
                String subText = label + " " + row.totalCount;
//#if MC == 11701
                //$$ MaterialDetailScreen.drawVanillaItemIcon(row.itemStack, subIconX, rowY + 2);
//#elseif MC == 11904
                //$$ Minecraft.getInstance()
                        //$$ .getItemRenderer()
                        //$$ .renderAndDecorateFakeItem(matrices, row.itemStack, subIconX, rowY + 2);
//#endif
//#if MC >= 12001 && MC < 260102
                drawContext.renderItem(row.itemStack, subIconX, rowY + 2);
                drawContext.drawString(this.font, subText, subNameX, rowY + 5, 0xFFCCCCCC);
//#elseif MC < 12001
                //$$ this.font.drawShadow(matrices, subText, subNameX, rowY + 5, 0xFFCCCCCC);
//#else
                //$$ ctx.renderItem(row.itemStack, subIconX, rowY + 2);
                //$$ ctx.drawString(this.font, subText, subNameX, rowY + 5, 0xFFCCCCCC);
//#endif
                continue;
            }

            int iconX = 15;
            int nameX = 35;

//#if MC >= 12101
            // 标记材料模式：先画标记图标，再偏移物品图标和文字（精确物品按精确ID一并绘制）
//#endif
            if (allowPin && row.isMain()) {
                boolean isPinned = isRowPinned(row);
                boolean pinHovered =
                        mouseX >= 15
                                && mouseX <= 31
                                && mouseY >= rowY
                                && mouseY < rowY + ROW_HEIGHT;
//#if MC < 12111
                ResourceLocation pinTexture;
//#else
                //$$ Identifier pinTexture;
//#endif
                if (isPinned) {
                    pinTexture = pinHovered ? PIN_HOVERED_FAVORITE : PIN_FAVORITE;
                } else {
                    pinTexture = pinHovered ? PIN_HOVERED_EMPTY : PIN_EMPTY;
                }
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
            // 精确物品使用带样式文本渲染（自定义名自动斜体、稀有度颜色，与游戏内物品名一致）；过长时退化为截断纯文本
            Component nameText =
//#if MC >= 11904
                    row.displayText != null ? row.displayText : Component.literal(row.name);
//#else
                    //$$ row.displayText != null ? row.displayText : new TextComponent(row.name);
//#endif
            if (this.font.width(nameText) > MAX_NAME_DISPLAY_WIDTH) {
                String truncated =
                        truncateNameByWidth(nameText.getString(), MAX_NAME_DISPLAY_WIDTH);
//#if MC >= 12001 && MC < 260102
                drawContext.drawString(this.font, truncated, nameX, rowY + 5, 0xFFFFFFFF);
            } else {
                drawContext.drawString(this.font, nameText, nameX, rowY + 5, 0xFFFFFFFF);
            }
            drawContext.drawString(
//#elseif MC < 12001
                //$$ this.font.drawShadow(matrices, truncated, nameX, rowY + 5, 0xFFFFFFFF);
            //$$ } else {
                //$$ this.font.drawShadow(matrices, nameText, nameX, rowY + 5, 0xFFFFFFFF);
            //$$ }
            //$$ this.font.drawShadow(
                    //$$ matrices, String.valueOf(row.totalCount), colTotalX, rowY + 5, 0xFFFFFFFF);
//#else
                //$$ ctx.drawString(this.font, truncated, nameX, rowY + 5, 0xFFFFFFFF);
            //$$ } else {
                //$$ ctx.drawString(this.font, nameText, nameX, rowY + 5, 0xFFFFFFFF);
            //$$ }
            //$$ ctx.drawString(
//#endif
//#if MC >= 12001
                    this.font, String.valueOf(row.totalCount), colTotalX, rowY + 5, 0xFFFFFFFF);
//#endif
//#if MC < 260102
            // 折叠/展开图标：同时存在原有来源与手动添加时，在右侧显示（与【查看总材料列表】一致）
//#endif
            if (!row.exact && row.baseCount > 0 && row.manualCount > 0) {
                boolean expanded = expandedItems.contains(itemKey(row.item));
//#if MC < 260102
                int expandX =
                        this.width - BTN_RIGHT_MARGIN - BTN_IGNORE_W / 2 - EXPAND_ICON_SIZE / 2;
                boolean expHovered =
                        mouseX >= expandX
                                && mouseX <= expandX + EXPAND_ICON_SIZE
                                && mouseY >= rowY
                                && mouseY < rowY + ROW_HEIGHT;
//#endif
//#if MC < 12111
                ResourceLocation expIcon =
//#elseif MC == 12111
                //$$ Identifier expIcon =
//#endif
//#if MC < 260102
                        expanded
                                ? (expHovered ? COLLAPSE_HOVERED : COLLAPSE_NORMAL)
                                : (expHovered ? EXPAND_HOVERED : EXPAND_NORMAL);
//#endif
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
                        rowY + 3,
                        0.0f,
                        0.0f,
                        EXPAND_ICON_SIZE,
                        EXPAND_ICON_SIZE,
                        EXPAND_ICON_SIZE,
                        EXPAND_ICON_SIZE);
//#else
                //$$ String arrow = expanded ? "\u25BC" : "+";
                //$$ ctx.drawString(this.font, arrow, colTotalX - 11, rowY + 5, 0xFFAAAAAA);
//#endif
            }

            int haveCount = getRowHaveCount(row);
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
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12110 || MC == 12111 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400

//#endif
            // 精确物品：悬停图标时预览物品（含组件悬浮提示）
            if (row.exact
                    && mouseX >= iconX
                    && mouseX < iconX + 16
                    && mouseY >= rowY + 2
                    && mouseY < rowY + 18) {
                hoveredExactStack = row.itemStack;
            }
            // 普通物品：悬停图标显示对应物品ID（精确物品保留原有物品预览提示）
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
            // 精确物品悬停名称显示完整精确物品ID（已被替换的精确物品不再显示原ID）；普通物品仅名称被截断时显示完整名称
            // 名称悬停宽度取实际显示宽度（截断时为 MAX_NAME_DISPLAY_WIDTH），
            // 避免悬停热点延伸到数量列而与数量提示叠加
            int shownNameWidth = Math.min(this.font.width(nameText), MAX_NAME_DISPLAY_WIDTH);
            boolean nameHovered =
                    mouseX >= nameX
                            && mouseX < nameX + shownNameWidth
                            && mouseY >= rowY
                            && mouseY < rowY + ROW_HEIGHT;
            boolean exactIdSuppressed = row.exact && isExactReplaced(row.name);
            if (nameHovered
                    && ((row.exact && !exactIdSuppressed)
                            || this.font.width(nameText) > MAX_NAME_DISPLAY_WIDTH)) {
                hoveredFullName = row.name;
            }
        }

        int headerNameX = allowPin ? 53 : 35;

        int searchIconX = allowPin ? 33 : 15;
//#if MC < 12001
        //$$ RenderSystem.setShaderTexture(0, SEARCH_ICON);
        //$$ GuiComponent.blit(matrices, searchIconX, HEADER_Y + 1, 0.0f, 0.0f, 14, 14, 14, 14);
//#elseif MC >= 12001 && MC < 12104
        //$$ drawContext.blit(SEARCH_ICON, searchIconX, HEADER_Y + 1, 0.0f, 0.0f, 14, 14, 14, 14);
//#endif
//#if MC >= 12104 && MC < 260102
        drawContext.blit(
//#elseif MC < 12101
//$$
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

//#if MC >= 12101
        // 仅在悬停数值列时显示量级 tooltip
//#endif
        if (hoveredRow >= 0 && hoveredColumn >= 0 && hoveredRow < displayRows.size()) {
            MaterialRow hovered = displayRows.get(hoveredRow);
            int haveCount = getRowHaveCount(hovered);
            int missCount = Math.max(0, hovered.totalCount - haveCount);

            int tooltipValue =
                    switch (hoveredColumn) {
                        case 0 -> hovered.totalCount;
                        case 1 -> haveCount;
                        case 2 -> missCount;
                        default -> hovered.totalCount;
                    };

            String tooltip = formatCountTooltip(tooltipValue);
//#if MC == 11701
            //$$ this.renderTooltip(matrices, new TextComponent(tooltip), mouseX, mouseY);
//#elseif MC == 11904
            //$$ this.renderTooltip(matrices, Component.literal(tooltip), mouseX, mouseY);
//#elseif MC >= 12001 && MC < 12108
            //$$ drawContext.renderTooltip(this.font, Component.literal(tooltip), mouseX, mouseY);
//#endif
//#if MC < 12108
        //$$ }
//#endif
//#if MC >= 12108 && MC < 260102
            drawContext.setTooltipForNextFrame(
                    this.font, Component.literal(tooltip), mouseX, mouseY);
//#elseif MC < 12101
//$$
//#elseif MC >= 260102
            //$$ int tipW = this.font.width(tooltip) + 8;
            //$$ int tipX = mouseX + 12;
            //$$ int tipY = mouseY - 20;
            //$$ if (tipX + tipW > this.width) tipX = this.width - tipW - 4;
            //$$ if (tipY < 4) tipY = mouseY + 16;
            //$$ ctx.fill(tipX, tipY, tipX + tipW, tipY + 16, 0xCC000000);
            //$$ ctx.fill(tipX + 1, tipY + 1, tipX + tipW - 1, tipY + 15, 0xCC333333);
            //$$ ctx.drawString(this.font, tooltip, tipX + 4, tipY + 4, 0xFFFFFFFF);
//#endif
//#if MC >= 12108
        }
//#endif
//#if MC >= 12110

//#endif
        // 精确物品图标悬停预览（物品+组件悬浮提示）
        if (hoveredExactStack != null) {
//#if MC >= 12108 && MC < 260102
            drawContext.setTooltipForNextFrame(this.font, hoveredExactStack, mouseX, mouseY);
//#elseif MC < 12001
            //$$ this.renderTooltip(matrices, hoveredExactStack, mouseX, mouseY);
//#elseif MC >= 12001 && MC < 12108
            //$$ drawContext.renderTooltip(this.font, hoveredExactStack, mouseX, mouseY);
//#else
            //$$ gfx.setTooltipForNextFrame(this.font, hoveredExactStack, mouseX, mouseY);
//#endif
        }
        // 截断名称悬停显示完整精确物品ID（过长时按屏幕边界自动换行）
        if (hoveredFullName != null) {
//#if MC >= 12001 && MC < 260102
            drawWrappedTooltip(drawContext, hoveredFullName, mouseX, mouseY);
//#elseif MC < 12001
            //$$ drawWrappedTooltip(matrices, hoveredFullName, mouseX, mouseY);
//#endif
//#if MC < 260102
        }
//#endif
//#if MC >= 12101 && MC < 12110
//$$
//#elseif MC >= 260102
            //$$ drawWrappedTooltip(gfx, hoveredFullName, mouseX, mouseY);
        //$$ }
//#endif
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

        if (displayRows.size() > visibleRows) {
            String scrollInfo =
                    (scrollOffset + 1)
                            + "-"
                            + Math.min(scrollOffset + visibleRows, displayRows.size())
                            + " / "
                            + displayRows.size();
//#if MC >= 12001 && MC < 260102
            drawContext.drawCenteredString(
//#elseif MC < 12001
            //$$ this.font.drawShadow(
                    //$$ matrices,
                    //$$ scrollInfo,
                    //$$ this.width / 2 - this.font.width(scrollInfo) / 2,
                    //$$ listBottom + 5,
                    //$$ 0xFFFFFFFF);
//#else
            //$$ ctx.drawCenteredString(
//#endif
//#if MC >= 12001
                    this.font, scrollInfo, this.width / 2, listBottom + 5, 0xFFFFFFFF);
//#endif

            int scrollbarX = this.width - 6;
            int scrollbarWidth = 3;
            int listHeight = listBottom - LIST_TOP;

//#if MC >= 12001 && MC < 260102
            drawContext.fill(
                    scrollbarX, LIST_TOP, scrollbarX + scrollbarWidth, listBottom, 0x30FFFFFF);
//#elseif MC < 12001
            //$$ GuiComponent.fill(
                    //$$ matrices,
                    //$$ scrollbarX,
                    //$$ LIST_TOP,
                    //$$ scrollbarX + scrollbarWidth,
                    //$$ listBottom,
                    //$$ 0x30FFFFFF);
//#else
            //$$ ctx.fill(scrollbarX, LIST_TOP, scrollbarX + scrollbarWidth, listBottom, 0x30FFFFFF);
//#endif

            float ratio = (float) visibleRows / displayRows.size();
            int thumbHeight = Math.max(6, (int) (listHeight * ratio));
            int maxScroll = Math.max(1, displayRows.size() - visibleRows);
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

    @Override
//#if MC >= 12110 && MC < 260102
    public boolean onMouseClicked(MouseButtonEvent click, boolean isDrag) {
        if (super.onMouseClicked(click, isDrag)) return true;

        int mouseX = (int) click.x();
        int mouseY = (int) click.y();
        int button = click.button();

        // 拖拽事件处理（isDrag=true）
        if (isDrag) {
            if (button == 0) {

                if (scrollbarDragging) {
                    List<MaterialRow> displayRows = getSortedRows();
                    int listBottom = LIST_TOP + visibleRows * ROW_HEIGHT;
                    int trackHeight = listBottom - LIST_TOP;
                    int maxScroll = Math.max(1, displayRows.size() - visibleRows);
                    scrollOffset =
                            Math.max(
                                    0,
                                    Math.min(
                                            maxScroll,
                                            (int)
                                                    ((float) (mouseY - LIST_TOP)
                                                            / trackHeight
                                                            * maxScroll)));
                    initGui();
                    return true;
                }

                if (draggedRow >= 0 && Configs.Generic.ALLOW_MANUAL_REORDER.getBooleanValue()) {
                    List<MaterialRow> displayRows = getSortedRows();
                    int currentRow = getRowAtY(mouseY, displayRows);
                    if (currentRow >= 0
                            && currentRow != draggedRow
                            && Math.abs(mouseY - dragStartY) > 5) {

                        if (allowPin) {
                            MaterialRow dragged = displayRows.get(draggedRow);
                            MaterialRow target = displayRows.get(currentRow);
                            boolean draggedPinned = isRowPinned(dragged);
                            boolean targetPinned = isRowPinned(target);
                            if (draggedPinned != targetPinned) {
                                return true;
                            }
                        }
                        isDragging = true;

                        MaterialRow draggedItem = displayRows.get(draggedRow);
                        MaterialRow targetItem = displayRows.get(currentRow);
                        int actualDraggedIdx = rows.indexOf(draggedItem);
                        int actualTargetIdx = rows.indexOf(targetItem);
                        if (actualDraggedIdx >= 0 && actualTargetIdx >= 0) {
                            Collections.swap(rows, actualDraggedIdx, actualTargetIdx);
                            sortMode = SortMode.NONE;
                        }
                        draggedRow = currentRow;
                        dragStartY = mouseY;
                    }
                    return true;
                }
            }
            return false;
        }
//#elseif MC < 12101
    //$$ public boolean mouseClicked(double mouseX, double mouseY, int mouseButton) {
        //$$ if (super.mouseClicked(mouseX, mouseY, mouseButton)) return true;
//$$
        //$$ mouseX = (int) mouseX;
        //$$ mouseY = (int) mouseY;
//$$
        //$$ int button = mouseButton;
//$$
//#elseif MC >= 12101 && MC < 12110
    //$$ public boolean onMouseClicked(int mouseX, int mouseY, int button) {
        //$$ if (super.onMouseClicked(mouseX, mouseY, button)) return true;
//#endif
//#if MC >= 12101 && MC < 260102

        // 非拖拽事件（isDrag=false）
//#elseif MC >= 260102
    //$$ public boolean onMouseClicked(MouseButtonEvent event, boolean isDrag) {
        //$$ if (super.onMouseClicked(event, isDrag)) return true;
        //$$ if (isDrag) return false;
//$$
        //$$ int mouseX = (int) event.x();
        //$$ int mouseY = (int) event.y();
        //$$ int button = event.button();
//$$
//#endif
//#if MC < 260300
        if (button == 0) {
//#else
        //$$ if (button == 1) { // 26.3 SDL：左键=1
//#endif

            int searchIconX = allowPin ? 33 : 15;
            if (mouseX >= searchIconX
                    && mouseX <= searchIconX + 16
                    && mouseY >= HEADER_Y
                    && mouseY <= HEADER_Y + HEADER_HEIGHT) {
                searchActive = !searchActive;
                if (searchActive && searchField != null) {
//#if MC >= 11904
                    searchField.setFocused(true);
//#else
                    //$$ this.setFocused(searchField);
//#endif
                }
                if (!searchActive) {
                    searchText = "";
                    if (searchField != null) searchField.setValue("");
                }
                initGui();
                return true;
            }
            if (mouseY >= HEADER_Y && mouseY <= HEADER_Y + HEADER_HEIGHT) {
                handleHeaderClick(mouseX, mouseY);
                return true;
            }

//#if MC < 260102
            // 折叠/展开点击（右侧展开/折叠图标，与【查看总材料列表】一致）
//#endif
            List<MaterialRow> foldRows = getSortedRows();
//#if MC < 260102
            int foldRow = getRowAtY((int) mouseY, foldRows);
//#else
            //$$ int foldRow = getRowAtY(mouseY, foldRows);
//#endif
            if (foldRow >= 0 && foldRow < foldRows.size()) {
                MaterialRow foldTarget = foldRows.get(foldRow);
//#if MC < 260102
                int foldIconX =
                        this.width - BTN_RIGHT_MARGIN - BTN_IGNORE_W / 2 - EXPAND_ICON_SIZE / 2;
//#endif
                if (foldTarget.isMain()
                        && !foldTarget.exact
                        && foldTarget.baseCount > 0
                        && foldTarget.manualCount > 0
//#if MC < 260102
                        && mouseX >= foldIconX
                        && mouseX <= foldIconX + EXPAND_ICON_SIZE) {
//#else
                        //$$ && mouseX >= colTotalX - 15
                        //$$ && mouseX <= colTotalX + 2) {
//#endif
                    String key = itemKey(foldTarget.item);
                    if (!expandedItems.remove(key)) {
                        expandedItems.add(key);
                    }
                    initGui();
                    return true;
                }
            }

            if (allowPin) {
                List<MaterialRow> displayRows = getSortedRows();
//#if MC >= 12101
                int pinRow = getRowAtY(mouseY, displayRows);
//#else
                //$$ int pinRow = getRowAtY((int) mouseY, displayRows);
//#endif
                if (pinRow >= 0 && mouseX >= 15 && mouseX <= 31) {
                    MaterialRow row = displayRows.get(pinRow);
                    if (!row.isMain()) {
                        return true;
                    }

                    if (row.exact) {
                        if (currentExactPinned.contains(row.name)) {
                            currentExactPinned.remove(row.name);
                        } else {
                            currentExactPinned.add(row.name);
                        }
                    } else if (currentPinned.contains(row.originalItem)) {
                        currentPinned.remove(row.originalItem);
                    } else {
                        currentPinned.add(row.originalItem);
                    }
                    savePersistence();
                    initGui();
                    return true;
                }
            }

//#if MC >= 12101
            // 拖拽检测（仅在启用手动重排时）
//#endif
            if (Configs.Generic.ALLOW_MANUAL_REORDER.getBooleanValue()) {
                List<MaterialRow> displayRows = getSortedRows();
//#if MC >= 12101
                int row = getRowAtY(mouseY, displayRows);
//#else
                //$$ int row = getRowAtY((int) mouseY, displayRows);
//#endif
//#if MC < 260102
                if (row >= 0) {
//#else
                //$$ if (row >= 0 && displayRows.get(row).isMain()) {
//#endif

                    if (mouseX >= 10 && mouseX < this.width - 210) {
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

        List<MaterialRow> displayRows = getSortedRows();
        int listBottom = LIST_TOP + visibleRows * ROW_HEIGHT;
        int scrollbarX = this.width - 6;
        int scrollbarWidth = 3;
        if (displayRows.size() > visibleRows
                && mouseX >= scrollbarX
                && mouseX <= scrollbarX + scrollbarWidth
                && mouseY >= LIST_TOP
                && mouseY <= listBottom) {
            int trackHeight = listBottom - LIST_TOP;
            int maxScroll = Math.max(1, displayRows.size() - visibleRows);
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
//#if MC < 12101
            //$$ double mouseX, double mouseY, int mouseButton, double deltaX, double deltaY) {
        //$$ if (mouseButton == 0) {
//#elseif MC >= 12101 && MC < 12110
            //$$ double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        //$$ if (button == 0) {
//#endif
//#if MC < 12110
//$$
            //$$ if (scrollbarDragging) {
                //$$ List<MaterialRow> displayRows = getSortedRows();
                //$$ int listBottom = LIST_TOP + visibleRows * ROW_HEIGHT;
                //$$ int trackHeight = listBottom - LIST_TOP;
                //$$ int maxScroll = Math.max(1, displayRows.size() - visibleRows);
                //$$ scrollOffset =
                        //$$ Math.max(
                                //$$ 0,
                                //$$ Math.min(
                                        //$$ maxScroll,
                                        //$$ (int)
                                                //$$ ((float) ((int) mouseY - LIST_TOP)
                                                        //$$ / trackHeight
                                                        //$$ * maxScroll)));
                //$$ initGui();
                //$$ return true;
            //$$ }
//$$
            //$$ if (draggedRow >= 0 && Configs.Generic.ALLOW_MANUAL_REORDER.getBooleanValue()) {
                //$$ List<MaterialRow> displayRows = getSortedRows();
                //$$ int currentRow = getRowAtY((int) mouseY, displayRows);
                //$$ if (currentRow >= 0
                        //$$ && currentRow != draggedRow
                        //$$ && Math.abs((int) mouseY - dragStartY) > 5) {
//$$
                    //$$ if (allowPin) {
                        //$$ MaterialRow dragged = displayRows.get(draggedRow);
                        //$$ MaterialRow target = displayRows.get(currentRow);
                        //$$ boolean draggedPinned = isRowPinned(dragged);
                        //$$ boolean targetPinned = isRowPinned(target);
                        //$$ if (draggedPinned != targetPinned) {
                            //$$ return true;
                        //$$ }
                    //$$ }
                    //$$ isDragging = true;
//$$
                    //$$ MaterialRow draggedItem = displayRows.get(draggedRow);
                    //$$ MaterialRow targetItem = displayRows.get(currentRow);
                    //$$ int actualDraggedIdx = rows.indexOf(draggedItem);
                    //$$ int actualTargetIdx = rows.indexOf(targetItem);
                    //$$ if (actualDraggedIdx >= 0 && actualTargetIdx >= 0) {
                        //$$ Collections.swap(rows, actualDraggedIdx, actualTargetIdx);
                        //$$ sortMode = SortMode.NONE;
                    //$$ }
                    //$$ draggedRow = currentRow;
                    //$$ dragStartY = (int) mouseY;
                //$$ }
                //$$ return true;
            //$$ }
        //$$ }
//#endif
//#if MC >= 12110 && MC < 260102
    public boolean mouseDragged(MouseButtonEvent click, double deltaX, double deltaY) {
        // 拖拽逻辑已移至 onMouseClicked(click, isDrag=true) 中处理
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
    //$$ public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
        //$$ int mouseY = (int) event.y();
        //$$ int button = event.button();
//$$
//#endif
//#if MC >= 260102 && MC < 260300
        //$$ if (scrollbarDragging && button == 0) {
//#elseif MC >= 260300
        //$$ if (scrollbarDragging && button == 1) {
//#endif
//#if MC >= 260102
            //$$ List<MaterialRow> displayRows = getSortedRows();
            //$$ int listBottom = LIST_TOP + visibleRows * ROW_HEIGHT;
            //$$ int trackHeight = listBottom - LIST_TOP;
            //$$ int maxScroll = Math.max(1, displayRows.size() - visibleRows);
            //$$ scrollOffset =
                    //$$ Math.max(
                            //$$ 0,
                            //$$ Math.min(
                                    //$$ maxScroll,
                                    //$$ (int) ((float) (mouseY - LIST_TOP) / trackHeight * maxScroll)));
            //$$ initGui();
            //$$ return true;
        //$$ }
//$$
        //$$ if (draggedRow >= 0
//#endif
//#if MC >= 260102 && MC < 260300
                //$$ && button == 0
//#elseif MC >= 260300
                //$$ && button == 1
//#endif
//#if MC >= 260102
                //$$ && Configs.Generic.ALLOW_MANUAL_REORDER.getBooleanValue()) {
            //$$ List<MaterialRow> displayRows = getSortedRows();
            //$$ int currentRow = getRowAtY(mouseY, displayRows);
            //$$ if (currentRow >= 0 && currentRow != draggedRow && Math.abs(mouseY - dragStartY) > 5) {
//$$
                //$$ if (allowPin) {
                    //$$ MaterialRow dragged = displayRows.get(draggedRow);
                    //$$ MaterialRow target = displayRows.get(currentRow);
                    //$$ boolean draggedPinned = isRowPinned(dragged);
                    //$$ boolean targetPinned = isRowPinned(target);
                    //$$ if (draggedPinned != targetPinned) {
                        //$$ return true;
                    //$$ }
                //$$ }
                //$$ isDragging = true;
//$$
                //$$ MaterialRow draggedItem = displayRows.get(draggedRow);
                //$$ MaterialRow targetItem = displayRows.get(currentRow);
                //$$ int actualDraggedIdx = rows.indexOf(draggedItem);
                //$$ int actualTargetIdx = rows.indexOf(targetItem);
                //$$ if (actualDraggedIdx >= 0 && actualTargetIdx >= 0) {
                    //$$ Collections.swap(rows, actualDraggedIdx, actualTargetIdx);
//$$
                    //$$ saveReorderedItems();
                    //$$ sortMode = SortMode.NONE;
                    //$$ initGui();
                //$$ }
                //$$ draggedRow = currentRow;
                //$$ dragStartY = mouseY;
            //$$ }
            //$$ return true;
        //$$ }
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
        if (draggedRow >= 0) {
            if (isDragging) {
                saveReorderedItems();
//#if MC < 260102
                initGui();
//#endif
            }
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

    private int getRowAtY(int mouseY, List<MaterialRow> displayRows) {
        if (mouseY < LIST_TOP) return -1;
        int row = (mouseY - LIST_TOP) / ROW_HEIGHT + scrollOffset;
        if (row >= displayRows.size()) return -1;
        return row;
    }

    private void saveReorderedItems() {
        List<Item> order = new ArrayList<>();
        for (MaterialRow row : rows) {
            // 精确物品行不参与手动重排持久化
            if (!row.exact && !currentIgnored.contains(row.item)) {
                order.add(row.originalItem);
            }
        }
        reorderedItems.put(filePath, order);
    }

    @Override
//#if MC >= 12101
    public boolean mouseScrolled(
            double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
//#else
    //$$ public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
//#endif
        List<MaterialRow> displayRows = getSortedRows();
        if (mouseY >= LIST_TOP && mouseY <= LIST_TOP + visibleRows * ROW_HEIGHT) {
//#if MC >= 12101
            scrollOffset = Math.max(0, scrollOffset - (int) verticalAmount);
//#else
            //$$ scrollOffset = Math.max(0, scrollOffset - (int) amount);
//#endif
            int maxOffset = Math.max(0, displayRows.size() - visibleRows);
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
                if (searchField != null) searchField.setValue("");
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
//#if MC < 260200
                scrollOffset = 0;
//#endif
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
//#if MC < 260200
                scrollOffset = 0;
//#endif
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
//#endif
    }

    private record MaterialRow(
            ItemStack itemStack,
            String name,
            int totalCount,
            Item item,
            Item originalItem,
            int missingCount,
            boolean exact,
            Component displayText,
            int baseCount,
            int manualCount,
            int rowKind) {
        static final int ROW_MAIN = 0;
        static final int ROW_BASE = 1;
        static final int ROW_MANUAL = 2;

        /** 普通行便捷构造（exact=false，显示名直接用 name 纯文本） */
        MaterialRow(
                ItemStack itemStack,
                String name,
                int totalCount,
                Item item,
                Item originalItem,
                int missingCount) {
            this(
                    itemStack,
                    name,
                    totalCount,
                    item,
                    originalItem,
                    missingCount,
                    false,
                    null,
                    totalCount,
                    0,
                    ROW_MAIN);
        }

        MaterialRow(
                ItemStack itemStack,
                String name,
                int totalCount,
                Item item,
                Item originalItem,
                int missingCount,
                boolean exact,
                Component displayText) {
            this(
                    itemStack,
                    name,
                    totalCount,
                    item,
                    originalItem,
                    missingCount,
                    exact,
                    displayText,
                    totalCount,
                    0,
                    ROW_MAIN);
        }

        boolean isMain() {
            return rowKind == ROW_MAIN;
        }

        boolean isBaseSub() {
            return rowKind == ROW_BASE;
        }

        boolean isManualSub() {
            return rowKind == ROW_MANUAL;
        }
//#if MC >= 260102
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
