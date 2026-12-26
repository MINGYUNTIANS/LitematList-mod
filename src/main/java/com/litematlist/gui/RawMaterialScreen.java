package com.litematlist.gui;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.litematlist.LitematListMod;
import com.litematlist.LitematicReader.MaterialEntry;
import com.litematlist.RawMaterialTreeAnalyzer;
import com.litematlist.RecipeTreeNode;
import com.litematlist.config.Configs;
import com.litematlist.gui.MaterialDataStore.RawMaterialEntry;
import com.litematlist.gui.config.RawMaterialConfigScreen;
import com.litematlist.material.MaterialListExporter;
import com.litematlist.material.upload.UploadedMaterials;
import com.litematlist.stocking.StockingManager;
import com.litematlist.util.I18n;
import com.litematlist.util.PinyinSearch;
import com.litematlist.util.TextWidthUtils;
//#if MC >= 12110 && MC < 260102
import com.mojang.blaze3d.platform.InputConstants;
//#elseif MC < 12001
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
//#if MC >= 12001 && MC < 260102
import net.minecraft.client.gui.GuiGraphics;
//#elseif MC < 12001
//$$ import net.minecraft.client.gui.GuiComponent;
//#else
//$$ import net.minecraft.client.gui.GuiGraphicsExtractor;
//#endif
import net.minecraft.client.gui.components.EditBox;
//#if MC < 12101
//$$ import net.minecraft.client.gui.screens.Screen;
//#endif
//#if MC >= 12110
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
//#elseif MC == 11701
//$$ import net.minecraft.core.NonNullList;
//$$ import net.minecraft.core.Registry;
//#elseif MC == 12104
//$$ import net.minecraft.client.renderer.RenderType;
//#endif
//#if MC >= 12108 && MC < 260102
import net.minecraft.client.renderer.RenderPipelines;
//#elseif MC == 260102
//$$ import net.minecraft.core.Holder;
//#endif
//#if MC >= 11904
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
//#endif
//#if MC < 260200
import net.minecraft.network.chat.ClickEvent;
//#endif
import net.minecraft.network.chat.Component;
//#if MC == 11701
//$$ import net.minecraft.network.chat.TextComponent;
//$$ import net.minecraft.network.chat.TranslatableComponent;
//#endif
//#if MC < 12111
import net.minecraft.resources.ResourceLocation;
//#endif
//#if MC == 11701
//$$ import net.minecraft.tags.Tag;
//$$ import net.minecraft.tags.TagCollection;
//#elseif MC >= 12111
//$$ import net.minecraft.resources.Identifier;
//#endif
//#if MC < 260400
import net.minecraft.util.Mth;
//#endif
//#if MC < 12001
//$$ import net.minecraft.world.item.CreativeModeTab;
//#endif
//#if MC == 11904
//$$ import net.minecraft.world.item.CreativeModeTabs;
//#endif
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

//#if MC >= 260102
//$$ import org.apache.commons.lang3.tuple.Pair;
//#endif
//#if MC < 260300
import org.lwjgl.glfw.GLFW;
//#endif

import java.io.BufferedWriter;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

//#if MC >= 12101
/**
 * 原材料横向树状图界面：以配方树形式展示原材料溯源结果。
 * 支持配方层数选择、节点折叠/展开、JSON导出、冗余列表。
 */
//#endif
public class RawMaterialScreen extends GuiBase {
//#if MC == 260400
//$$
    //$$ // 26.4 起 Mth.clamp 被移除，使用本地实现代替
    //$$ private static double clampValue(double value, double min, double max) {
        //$$ return value < min ? min : Math.min(value, max);
    //$$ }
//$$
    //$$ private static int clampValue(int value, int min, int max) {
        //$$ return Math.max(min, Math.min(max, value));
    //$$ }
//#endif

    private final GuiBase parent;
    private final String schematicName;
    private final Path filePath;
    private String pathKey;

    private List<RecipeTreeNode> treeRoots = new ArrayList<>();
    private boolean initialLoad = true;
    private boolean analyzing = false;

//#if MC >= 260102
    //$$ /** 分片分析（每 tick 一片，最多 20 片） */
    //$$ private RawMaterialTreeAnalyzer pendingAnalyzer = null;
//$$
    //$$ private long lastAnalyzeSliceNano = 0;
    //$$ private int analyzeSliceCount = 0;
    //$$ private double analysisSavedScrollX = 0;
    //$$ private double analysisSavedScrollY = 0;
    //$$ private boolean analysisRestoreScroll = false;
//$$
//#endif
    private List<RawMaterialEntry> redundancyItems = new ArrayList<>();

    private int displayDepth = 5;
    private static final int MIN_DEPTH = 0;
    private static final int MAX_DEPTH = 10;

    private EditBox depthField;
    private boolean depthFieldFocused = false;

//#if MC < 12111
    private static final ResourceLocation SEARCH_ICON =
//#endif
//#if MC == 11701
            //$$ new ResourceLocation("litematlist", "textures/gui/search.png");
//#elseif MC >= 11904 && MC < 12101
            //$$ ResourceLocation.tryBuild("litematlist", "textures/gui/search.png");
//#endif
//#if MC >= 12101 && MC < 12111
            ResourceLocation.fromNamespaceAndPath("litematlist", "textures/gui/search.png");
//#elseif MC < 12101
    //$$ private static final int SEARCH_ICON_SIZE = 21;
//#else
    //$$ private static final Identifier SEARCH_ICON =
//#endif
//#if MC == 12111 || MC == 260200 || MC == 260300 || MC == 260400
            //$$ Identifier.fromNamespaceAndPath("litematlist", "textures/gui/search.png");
//#elseif MC == 260102
            //$$ Identifier.parse("litematlist:textures/gui/search.png");
//#endif
//#if MC >= 12101
    private static final int SEARCH_ICON_SIZE = 21; // 图标纹理实际为 21x21，按 1:1 显示
//#endif
    private static final int SEARCH_ICON_DEFAULT_Y = 58;
    private static final int SEARCH_FIELD_W = 75;
    private static final int SEARCH_FIELD_H = 16;
    private static final int SEARCH_NAV_BTN_SIZE = 16;
//#if MC >= 12101 && MC < 260102
    private static final int DRAG_THRESHOLD = 16; // 位移超过 4px（平方距离）判定为拖动
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 260102
    //$$ private static final int DRAG_THRESHOLD = 16;
//#endif
//#if MC < 260102

//#endif
//#if MC < 12111
    private static final ResourceLocation ZOOM_IN_ICON =
//#endif
//#if MC >= 12101 && MC < 12111
            ResourceLocation.fromNamespaceAndPath("litematlist", "textures/gui/zoom/zoom_in.png");
//#elseif MC == 11701
            //$$ new ResourceLocation("litematlist", "textures/gui/zoom/zoom_in.png");
//#elseif MC >= 11904 && MC < 12101
            //$$ ResourceLocation.tryBuild("litematlist", "textures/gui/zoom/zoom_in.png");
//#endif
//#if MC < 12111
    private static final ResourceLocation ZOOM_OUT_ICON =
//#endif
//#if MC >= 12101 && MC < 12111
            ResourceLocation.fromNamespaceAndPath("litematlist", "textures/gui/zoom/zoom_out.png");
//#elseif MC == 11701
            //$$ new ResourceLocation("litematlist", "textures/gui/zoom/zoom_out.png");
//#elseif MC >= 11904 && MC < 12101
            //$$ ResourceLocation.tryBuild("litematlist", "textures/gui/zoom/zoom_out.png");
//#elseif MC >= 260200
    //$$ private static final int DRAG_THRESHOLD = 16; // 位移平方距离超过阈值判定为拖动
//#endif
//#if MC >= 260102
//$$
//#endif
//#if MC >= 12111
    //$$ private static final Identifier ZOOM_IN_ICON =
//#endif
//#if MC == 12111 || MC == 260200 || MC == 260300 || MC == 260400
            //$$ Identifier.fromNamespaceAndPath("litematlist", "textures/gui/zoom/zoom_in.png");
//#elseif MC == 260102
            //$$ Identifier.parse("litematlist:textures/gui/zoom/zoom_in.png");
//#endif
//#if MC >= 12111
    //$$ private static final Identifier ZOOM_OUT_ICON =
//#endif
//#if MC == 12111 || MC == 260200 || MC == 260300 || MC == 260400
            //$$ Identifier.fromNamespaceAndPath("litematlist", "textures/gui/zoom/zoom_out.png");
//#elseif MC == 260102
            //$$ Identifier.parse("litematlist:textures/gui/zoom/zoom_out.png");
//#endif
    private static final int ZOOM_BTN_SIZE = 16;
//#if MC >= 12101 && MC < 260102
    private static final int ZOOM_MIN_PERCENT = 10; // 最小一档：10%（缩到极限）
    private static final int ZOOM_MAX_PERCENT = 200; // 最大一档：200%（放大的上限）
    private static final int ZOOM_STEP_PERCENT = 10; // 每档 ±10%，共 20 档（10 → 20 → … → 200）
    private static final int ZOOM_DEFAULT_PERCENT = 100; // 默认档位：100%（原大小）
//#else
    //$$ private static final int ZOOM_MIN_PERCENT = 10;
    //$$ private static final int ZOOM_MAX_PERCENT = 200;
    //$$ private static final int ZOOM_STEP_PERCENT = 10;
    //$$ private static final int ZOOM_DEFAULT_PERCENT = 100;
//#endif
    private boolean treeZoomEnabled = false;
//#if MC >= 12101
    // 静态保存缩放百分比：跨界面往返、替换物品、退出界面后均保持（并根据世界持久化到 persistence.json）
//#endif
    private static int treeZoomPercent = ZOOM_DEFAULT_PERCENT;
    private int zoomOutBtnX = 0;
    private int zoomInBtnX = 0;
    private int zoomBarY = 0;
//#if MC >= 12101 && MC < 260200
    // 缩放渲染时：原始屏幕鼠标坐标（悬浮提示用）
//#endif
//#if MC < 260200
    private int frameScreenMouseX = 0;
    private int frameScreenMouseY = 0;
//#endif
    private boolean searchVisible = false;
    private EditBox searchField;
    private final List<NodeLayout> searchMatches = new ArrayList<>();
    private int searchIndex = -1;
    private String lastSearchKeyword = "";
    private NodeLayout currentSearchMatch = null;
//#if MC >= 12101 && MC < 260102
    // 搜索控件的动态位置（放大镜图标为锚点，长按可拖动）；searchIconX = -1 表示尚未定位，首次布局时默认放到屏幕右侧
//#elseif MC >= 260102
    //$$ // 搜索控件的动态位置（放大镜图标为锚点，长按可拖动）；searchIconX = -1 表示尚未定位
//#endif
    private int searchIconX = -1;
    private int searchIconY = SEARCH_ICON_DEFAULT_Y;
//#if MC >= 12101
    // 拖动状态：按下放大镜后移动超过阈值才进入拖动，否则松开视为点击
//#endif
    private boolean searchDragPending = false;
    private boolean searchDragging = false;
    private double searchDragMouseDownX = 0;
    private double searchDragMouseDownY = 0;
    private int searchDragStartIconX = 0;
    private int searchDragStartIconY = 0;
//#if MC >= 12101
    // 每帧计算出的布局：输入框位置、信息行位置
//#endif
    private int searchFieldX = 0;
    private int searchFieldY = 0;
    private int searchNavX = 0;
    private int searchNavY = 0;
    private int searchUpBtnX = 0;
    private int searchDownBtnX = 0;
    private int searchBtnY = 0; // ↑↓按钮实际Y（右侧放不下时下移到信息行下方）

    private static final int NODE_WIDTH = 112;
    private static final int NODE_HEIGHT = 20;
    private static final int COLUMN_SPACING = 60;
    private static final int VERTICAL_SPACING = 6;
    private static final int TREE_LEFT_MARGIN = 20;
    private static final int CONTROLS_BOTTOM = 62;
    private static final int TREE_BOTTOM_OFFSET = 44;
    private static final int MAX_NAME_CHARS = 6;

    private double scrollX = 0;
    private double scrollY = 0;
    private double maxScrollX = 0;
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260200 || MC == 260300 || MC == 260400
    // 树状图水平滚动下限：缩放状态开启且树整体小于视口时为负数（允许整体平移、两侧不出屏），其余状态为 0
//#elseif MC == 260102
    //$$ // 树状图水平滚动下限：缩放状态开启且树整体小于视口时为负数（允许整体平移），其余状态为 0
//#endif
    private double minScrollX = 0;
    private double maxScrollY = 0;
    private boolean isDraggingTree = false;
    private double dragStartX = 0;
    private double dragStartY = 0;
    private double dragScrollStartX = 0;
    private double dragScrollStartY = 0;

    private static class NodeLayout {
        RecipeTreeNode node;
        int x, y;
        int subtreeHeight;
        boolean collapsed = false;
        List<NodeLayout> children = new ArrayList<>();
        String parentItemId = null;
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260102 || MC == 260300 || MC == 260400
        String grandparentItemId = null;

        String getGrandparentItemId() {
            return grandparentItemId;
        }
//#endif
    }

    private List<NodeLayout> rootLayouts = new ArrayList<>();
    private int totalTreeWidth = 0;
    private int totalTreeHeight = 0;

    private NodeLayout hoveredNode = null;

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
//#elseif MC >= 260200
    //$$ private String pendingNodeTooltip = null;
//$$
//#endif
//#if MC >= 12111
    //$$ private static final Identifier EXPAND_NORMAL =
//#endif
//#if MC == 12111 || MC == 260200 || MC == 260300 || MC == 260400
            //$$ Identifier.fromNamespaceAndPath("litematlist", "textures/gui/expand/expand_normal.png");
//#elseif MC == 260102
            //$$ Identifier.parse("litematlist:textures/gui/expand/expand_normal.png");
//#endif
//#if MC >= 12111
    //$$ private static final Identifier EXPAND_HOVERED =
//#endif
//#if MC == 12111 || MC == 260200 || MC == 260300 || MC == 260400
            //$$ Identifier.fromNamespaceAndPath(
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260200 || MC == 260300 || MC == 260400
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
//#elseif MC == 260102
            //$$ Identifier.parse("litematlist:textures/gui/expand/expand_hovered.png");
//#endif
//#if MC >= 12111
    //$$ private static final Identifier COLLAPSE_NORMAL =
//#endif
//#if MC == 12111 || MC == 260200 || MC == 260300 || MC == 260400
            //$$ Identifier.fromNamespaceAndPath(
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260200 || MC == 260300 || MC == 260400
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
//#elseif MC == 260102
            //$$ Identifier.parse("litematlist:textures/gui/expand/collapse_normal.png");
//#endif
//#if MC >= 12111
    //$$ private static final Identifier COLLAPSE_HOVERED =
//#endif
//#if MC == 12111 || MC == 260200 || MC == 260300 || MC == 260400
            //$$ Identifier.fromNamespaceAndPath(
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260200 || MC == 260300 || MC == 260400
                    "litematlist", "textures/gui/expand/collapse_hovered.png");
//#elseif MC == 260102
            //$$ Identifier.parse("litematlist:textures/gui/expand/collapse_hovered.png");
//#endif
    private static final int EXPAND_ICON_SIZE = 12;

//#if MC < 12111
    private static final ResourceLocation GEAR_ICON =
//#endif
//#if MC >= 12101 && MC < 12111
            ResourceLocation.fromNamespaceAndPath("litematlist", "textures/gui/gear.png");
//#elseif MC == 11701
            //$$ new ResourceLocation("litematlist", "textures/gui/gear.png");
//#elseif MC >= 11904 && MC < 12101
            //$$ ResourceLocation.tryBuild("litematlist", "textures/gui/gear.png");
//#else
    //$$ private static final Identifier GEAR_ICON =
//#endif
//#if MC == 12111 || MC == 260200 || MC == 260300 || MC == 260400
            //$$ Identifier.fromNamespaceAndPath("litematlist", "textures/gui/gear.png");
//#elseif MC == 260102
            //$$ Identifier.parse("litematlist:textures/gui/gear.png");
//#endif
    private static final int GEAR_ICON_SIZE = 12;

    private static final int RECIPE_ICON_SIZE = 14;
    private NodeLayout hoveredRecipeNode = null;

//#if MC < 12111
    private static final ResourceLocation DEPTH_NORMAL =
//#endif
//#if MC >= 12101 && MC < 12111
            ResourceLocation.fromNamespaceAndPath(
                    "litematlist", "textures/gui/depth/depth_normal.png");
//#elseif MC == 11701
            //$$ new ResourceLocation("litematlist", "textures/gui/depth/depth_normal.png");
//#elseif MC >= 11904 && MC < 12101
            //$$ ResourceLocation.tryBuild("litematlist", "textures/gui/depth/depth_normal.png");
//#endif
//#if MC < 12111
    private static final ResourceLocation DEPTH_HOVERED =
//#endif
//#if MC >= 12101 && MC < 12111
            ResourceLocation.fromNamespaceAndPath(
                    "litematlist", "textures/gui/depth/depth_hovered.png");
//#elseif MC == 11701
            //$$ new ResourceLocation("litematlist", "textures/gui/depth/depth_hovered.png");
//#elseif MC >= 11904 && MC < 12101
            //$$ ResourceLocation.tryBuild("litematlist", "textures/gui/depth/depth_hovered.png");
//#endif
//#if MC < 12111
    private static final ResourceLocation DEPTH_LOCKED =
//#endif
//#if MC >= 12101 && MC < 12111
            ResourceLocation.fromNamespaceAndPath(
                    "litematlist", "textures/gui/depth/depth_locked.png");
//#elseif MC == 11701
            //$$ new ResourceLocation("litematlist", "textures/gui/depth/depth_locked.png");
//#elseif MC >= 11904 && MC < 12101
            //$$ ResourceLocation.tryBuild("litematlist", "textures/gui/depth/depth_locked.png");
//#else
    //$$ private static final Identifier DEPTH_NORMAL =
//#endif
//#if MC == 12111 || MC == 260200 || MC == 260300 || MC == 260400
            //$$ Identifier.fromNamespaceAndPath("litematlist", "textures/gui/depth/depth_normal.png");
//#elseif MC == 260102
            //$$ Identifier.parse("litematlist:textures/gui/depth/depth_normal.png");
//#endif
//#if MC >= 12111
    //$$ private static final Identifier DEPTH_HOVERED =
//#endif
//#if MC == 12111 || MC == 260200 || MC == 260300 || MC == 260400
            //$$ Identifier.fromNamespaceAndPath("litematlist", "textures/gui/depth/depth_hovered.png");
//#elseif MC == 260102
            //$$ Identifier.parse("litematlist:textures/gui/depth/depth_hovered.png");
//#endif
//#if MC >= 12111
    //$$ private static final Identifier DEPTH_LOCKED =
//#endif
//#if MC == 12111 || MC == 260200 || MC == 260300 || MC == 260400
            //$$ Identifier.fromNamespaceAndPath("litematlist", "textures/gui/depth/depth_locked.png");
//#elseif MC == 260102
            //$$ Identifier.parse("litematlist:textures/gui/depth/depth_locked.png");
//#endif
    private static final int DEPTH_ICON_SIZE = 20;
    private boolean depthIconHovered = false;

    private static final Map<String, Set<String>> COLLAPSED_PATHS = new HashMap<>();

//#if MC >= 12101
    /** 同步折叠：同步替换开启时按物品 ID 记录折叠状态，树中所有相同物品一起折叠 */
//#endif
    private static final Set<String> SYNC_COLLAPSED_ITEM_IDS = new HashSet<>();

    private static boolean creativeSortEnabled = false;

    private static boolean syncReplacementEnabled = true;

//#if MC < 260102
    private RawMaterialTreeAnalyzer pendingAnalyzer = null;
    private long lastAnalyzeSliceNano = 0;
    private int analyzeSliceCount = 0;
    private double analysisSavedScrollX = 0;
    private double analysisSavedScrollY = 0;
    private boolean analysisRestoreScroll = false;

//#endif
    private boolean goingToSubScreen = false;

    private int creativeSortBtnX = 0;
    private int creativeSortBtnW = 0;
    private int syncReplaceBtnX = 0;
    private int syncReplaceBtnW = 0;
    private int exportRawBtnX = 0;
    private int exportRawBtnW = 0;

    private boolean hasPendingChanges = false;

    private static final int SCROLLBAR_THICKNESS = 6;
    private static final int SCROLLBAR_MIN_THUMB = 16;
    private boolean draggingVScrollbar = false;
    private boolean draggingHScrollbar = false;
    private double vScrollbarDragStartY = 0;
    private double hScrollbarDragStartX = 0;
    private double vScrollStartValue = 0;
    private double hScrollStartValue = 0;

    public RawMaterialScreen(GuiBase parent, String schematicName, Path filePath) {
        super();
        this.parent = parent;
        this.schematicName = schematicName;
        this.filePath = filePath;
        this.pathKey = filePath != null ? filePath.toString() : schematicName;
        this.displayDepth = MaterialDataStore.getRawRecipeDepth(this.pathKey);
        this.title = I18n.tr("litematlist.title.raw_materials", schematicName);
    }

//#if MC >= 12101
    /**
     * 判断是否来自项目文件夹。
     * 项目文件路径在 .minecraft/litematlist/project/<project>/...
     */
//#endif
    private boolean isFromProjectFolder() {
        if (this.filePath == null) return false;
//#if MC >= 12101
        // filePath 是 .minecraft/litematlist/project/<project>/<file>.litematic
//#else
//$$
//#endif
        Path parent = this.filePath.getParent();
        if (parent == null) return false;
        Path grandParent = parent.getParent();
        if (grandParent == null) return false;
        return "project".equals(grandParent.getFileName().toString());
    }

    private String getProjectFolderName() {
        if (this.filePath == null || this.filePath.getParent() == null) return "";
        return this.filePath.getParent().getFileName().toString();
    }

    private Path getRawMaterialExportPath(String filename) {
        Path mcDir = Minecraft.getInstance().gameDirectory.toPath().resolve("litematlist");
        if (isFromProjectFolder()) {
            String projectName = getProjectFolderName();
            return mcDir.resolve(PersistenceFiles.directoryName(projectName))
                    .resolve("rawmaterials")
                    .resolve(filename);
        } else {
            return mcDir.resolve("rawmaterials").resolve(filename);
        }
    }

//#if MC >= 12101
    /** 获取表式JSON正确的导出路径（统一放 treetable 文件夹） */
//#endif
    private Path getTreeTableExportPath(String filename) {
        Path mcDir = Minecraft.getInstance().gameDirectory.toPath().resolve("litematlist");
        return mcDir.resolve("treetable").resolve(filename);
    }

    @Override
    public void initGui() {
        super.initGui();

//#if MC >= 12101 && MC < 260200
        // 树状图缩放控制（配置-通用开关）；缩放百分比为静态持久化值，进入界面不再重置
//#elseif MC < 12101
        //$$ // tree view zoom control toggle (config - general)
//#else
        //$$ // 树状图缩放开关（【配置】-【通用】）
//#endif
        this.treeZoomEnabled = Configs.Generic.TREE_ZOOM_CONTROL.getBooleanValue();

//#if MC >= 12101
        // 新布局: 标签 → 输入框 → [+-]图标
//#endif
        int fieldX = 60;
        int depthCtrlY = 34;

        if (depthField == null) {
            this.depthField =
//#if MC >= 11904
                    new EditBox(this.font, fieldX + 3, depthCtrlY + 1, 24, 14, Component.empty());
//#else
                    //$$ new EditBox(
                            //$$ this.font, fieldX + 3, depthCtrlY + 1, 24, 14, new TextComponent(""));
//#endif
            this.depthField.setMaxLength(2);
            this.depthField.setValue(String.valueOf(displayDepth));
//#if MC < 260200
            this.depthField.setBordered(false);
//#else
            //$$ // this.depthField.setDrawsBackground(false);
//#endif
            this.addWidget(this.depthField);
        } else {
            this.depthField.setX(fieldX + 3);
//#if MC >= 11904
            this.depthField.setY(depthCtrlY + 1);
//#else
            //$$ this.depthField.y = depthCtrlY + 1;
//#endif
            this.depthField.setValue(String.valueOf(displayDepth));
            this.addWidget(this.depthField);
        }

        if (searchField == null) {
            this.searchField =
//#if MC >= 11904
                    new EditBox(this.font, 0, 0, SEARCH_FIELD_W, SEARCH_FIELD_H, Component.empty());
//#else
                    //$$ new EditBox(
                            //$$ this.font, 0, 0, SEARCH_FIELD_W, SEARCH_FIELD_H, new TextComponent(""));
//#endif
            this.searchField.setMaxLength(32);
//#if MC < 260200
            this.searchField.setBordered(false);
//#endif
            this.searchField.setValue("");
            this.addWidget(this.searchField);
        } else {
            this.addWidget(this.searchField);
        }
        computeSearchLayout();
        this.searchField.setX(searchFieldX);
//#if MC >= 11904
        this.searchField.setY(searchFieldY);
//#else
        //$$ this.searchField.y = searchFieldY;
//#endif
//#if MC < 260102
        this.searchField.setVisible(this.searchVisible);
//#endif
        if (!this.searchVisible) {
//#if MC >= 11904
            this.searchField.setFocused(false);
//#else
            //$$ this.setFocused(null);
//#endif
        }

        int depthIconX = fieldX + 30;

        String creativeSortLabel =
                creativeSortEnabled
                        ? I18n.tr("litematlist.button.creative_sort_on")
                        : I18n.tr("litematlist.button.creative_sort_off");
        creativeSortBtnW = this.font.width(creativeSortLabel) + 10;
        creativeSortBtnX = depthIconX + DEPTH_ICON_SIZE + 4;
//#if MC >= 12101
        // 按钮白字不渲染"开/关"，彩色文字单独覆盖
//#else
//$$
//#endif
        String creativeSortBtnLabel = "";
        ButtonGeneric creativeSortBtn =
                new ButtonGeneric(
                        creativeSortBtnX, depthCtrlY, creativeSortBtnW, 20, creativeSortBtnLabel);
        creativeSortBtn.setRenderDefaultBackground(true);
        this.addButton(
                creativeSortBtn,
                (IButtonActionListener)
                        (b, mb) -> {
                            creativeSortEnabled = !creativeSortEnabled;
                            hasPendingChanges = true;
                            initGui();
                        });

        String syncReplaceLabel =
                syncReplacementEnabled
                        ? I18n.tr("litematlist.button.sync_replace_on")
                        : I18n.tr("litematlist.button.sync_replace_off");
        syncReplaceBtnW = this.font.width(syncReplaceLabel) + 10;
        syncReplaceBtnX = creativeSortBtnX + creativeSortBtnW + 4;
//#if MC >= 12101
        // 按钮白字不渲染"开/关"，彩色文字单独覆盖
//#else
//$$
//#endif
        String syncReplaceBtnLabel = "";
        ButtonGeneric syncReplaceBtn =
                new ButtonGeneric(
                        syncReplaceBtnX, depthCtrlY, syncReplaceBtnW, 20, syncReplaceBtnLabel);
        syncReplaceBtn.setRenderDefaultBackground(true);
        this.addButton(
                syncReplaceBtn,
                (IButtonActionListener)
                        (b, mb) -> {
                            syncReplacementEnabled = !syncReplacementEnabled;
                            initGui();
                        });

        String exportTableJsonLabel = I18n.tr("litematlist.button.export_table_json");
        int exportTableJsonBtnW = this.font.width(exportTableJsonLabel) + 10;
        ButtonGeneric exportJsonBtn =
                new ButtonGeneric(
                        syncReplaceBtnX + syncReplaceBtnW + 4,
                        depthCtrlY,
                        exportTableJsonBtnW,
                        20,
                        exportTableJsonLabel);
        exportJsonBtn.setRenderDefaultBackground(true);
        this.addButton(exportJsonBtn, (IButtonActionListener) (b, mb) -> exportTreeAsJson());

        String reanalyzeLabel = I18n.tr("litematlist.button.reanalyze");
        int reanalyzeBtnW = this.font.width(reanalyzeLabel) + 10;
        int reanalyzeBtnX = syncReplaceBtnX + syncReplaceBtnW + 4 + exportTableJsonBtnW + 4;
        ButtonGeneric reanalyzeBtn =
                new ButtonGeneric(reanalyzeBtnX, depthCtrlY, reanalyzeBtnW, 20, reanalyzeLabel);
        reanalyzeBtn.setRenderDefaultBackground(true);
        this.addButton(
                reanalyzeBtn,
                (IButtonActionListener)
                        (b, mb) -> {
                            initialLoad = true;
                            initGui();
                        });

        String exportLabel = I18n.tr("litematlist.button.export_raw");
        int exportBtnW = this.font.width(exportLabel) + 10;
        int exportRawBtnX = reanalyzeBtnX + reanalyzeBtnW + 4;
        ButtonGeneric exportBtn =
                new ButtonGeneric(exportRawBtnX, depthCtrlY, exportBtnW, 20, exportLabel);
        this.exportRawBtnX = exportRawBtnX;
        this.exportRawBtnW = exportBtnW;
        exportBtn.setRenderDefaultBackground(true);
        this.addButton(
                exportBtn,
                (IButtonActionListener)
                        (b, mb) -> {
//#if MC >= 12110 && MC < 260200
                            long window = Minecraft.getInstance().getWindow().handle();
//#elseif MC < 12110
                            //$$ long window = Minecraft.getInstance().getWindow().getWindow();
//#elseif MC == 260200
                            //$$ long window = GLFW.glfwGetCurrentContext();
//#endif
//#if MC < 260300
                            boolean shift =
                                    GLFW.glfwGetKey(window, GLFW.GLFW_KEY_LEFT_SHIFT)
                                                    == GLFW.GLFW_PRESS
                                            || GLFW.glfwGetKey(window, GLFW.GLFW_KEY_RIGHT_SHIFT)
                                                    == GLFW.GLFW_PRESS;
                            boolean alt =
                                    GLFW.glfwGetKey(window, GLFW.GLFW_KEY_LEFT_ALT)
                                                    == GLFW.GLFW_PRESS
                                            || GLFW.glfwGetKey(window, GLFW.GLFW_KEY_RIGHT_ALT)
                                                    == GLFW.GLFW_PRESS;
//#else
                            //$$ boolean shift = GuiBase.isShiftDown();
                            //$$ boolean alt = GuiBase.isAltDown();
//#endif
                            if (alt) {
                                exportAsJson();
                            } else if (shift) {
                                exportAsCsv();
                            } else {
                                exportAsTxt();
                            }
                        });

        String rawConfigLabel = I18n.tr("litematlist.button.raw_material_config");
        int rawConfigBtnW = this.font.width(rawConfigLabel) + 16;
        int rawConfigBtnX = this.width - rawConfigBtnW - 20;
        ButtonGeneric rawConfigBtn =
                new ButtonGeneric(
                        rawConfigBtnX, depthCtrlY - 24, rawConfigBtnW, 20, rawConfigLabel);
        rawConfigBtn.setRenderDefaultBackground(true);
        this.addButton(
                rawConfigBtn,
                (IButtonActionListener)
                        (b, mb) -> {
//#if MC < 260200
                            Minecraft.getInstance().setScreen(new RawMaterialConfigScreen(this));
//#else
                            //$$ Minecraft.getInstance()
                                    //$$ .setScreenAndShow(new RawMaterialConfigScreen(this));
//#endif
                        });

        String redundancyLabel = I18n.tr("litematlist.button.redundancy_list");
        int redundancyBtnW = this.font.width(redundancyLabel) + 16;
        ButtonGeneric redundancyBtn =
                new ButtonGeneric(
                        rawConfigBtnX - 4 - redundancyBtnW,
                        depthCtrlY - 24,
                        redundancyBtnW,
                        20,
                        redundancyLabel);
        redundancyBtn.setRenderDefaultBackground(true);
        this.addButton(
                redundancyBtn,
                (IButtonActionListener)
                        (b, mb) -> {
                            MaterialDataStore.rawMaterialRedundancy.put(
                                    pathKey, new ArrayList<>(redundancyItems));
                            MaterialDataStore.savePersistence();
                            Minecraft.getInstance()
//#if MC < 260200
                                    .setScreen(
//#else
                                    //$$ .setScreenAndShow(
//#endif
                                            new RedundancyListScreen(
                                                    this, schematicName, filePath));
                        });

        int buttonY = this.height - 38;
        ButtonGeneric backBtn =
                new ButtonGeneric(
                        this.width / 2 - 60, buttonY, 120, 20, I18n.tr("litematlist.button.back"));
        backBtn.setRenderDefaultBackground(true);
        this.addButton(
                backBtn,
                (IButtonActionListener)
                        (b, mb) -> {
                            saveCollapseState();
//#if MC < 260200
                            Minecraft.getInstance().setScreen(parent);
//#else
                            //$$ Minecraft.getInstance().setScreenAndShow(parent);
//#endif
                        });

        if (goingToSubScreen) {
            goingToSubScreen = false;
//#if MC >= 12101
            // 从子界面返回时，重新加载分析以确保忽略/替换状态同步
//#else
//$$
//#endif
            double savedSX = this.scrollX;
            double savedSY = this.scrollY;
            loadOrAnalyze();
//#if MC < 260400
            this.scrollX = Mth.clamp(savedSX, this.minScrollX, this.maxScrollX);
//#endif
//#if MC < 260200
            this.scrollY = Math.min(savedSY, this.maxScrollY);
//#elseif MC >= 260200 && MC < 260400
            //$$ this.scrollY = Mth.clamp(savedSY, 0, this.maxScrollY);
//#else
            //$$ this.scrollX = clampValue(savedSX, this.minScrollX, this.maxScrollX);
            //$$ this.scrollY = clampValue(savedSY, 0, this.maxScrollY);
//#endif
        } else if (!analyzing) {
            loadOrAnalyze();
        }
    }

    @Override
    public void removed() {
        pendingAnalyzer = null;
        analyzing = false;
        saveCollapseState();
        if (!goingToSubScreen) {
//#if MC >= 12101
            // 真正离开界面时标记需要重新加载，确保材料列表变动后同步
//#else
//$$
//#endif
            initialLoad = true;
            hasPendingChanges = false;
        }
        super.removed();
    }

    private void saveCollapseState() {
        Set<String> collapsed = new HashSet<>();
        for (NodeLayout root : rootLayouts) {
            collectCollapsedPaths(root, "", collapsed);
        }
        if (syncReplacementEnabled) {
//#if MC >= 12101
            // 同步折叠由 SYNC_COLLAPSED_ITEM_IDS 单独维护，避免路径持久化残留
//#else
//$$
//#endif
            collapsed.removeIf(
                    path ->
                            SYNC_COLLAPSED_ITEM_IDS.contains(
                                    path.substring(path.lastIndexOf('>') + 1)));
        }
        if (!collapsed.isEmpty()) {
            COLLAPSED_PATHS.put(pathKey, collapsed);
        } else {
            COLLAPSED_PATHS.remove(pathKey);
        }
    }

    private void collectCollapsedPaths(NodeLayout layout, String prefix, Set<String> out) {
        String path = prefix.isEmpty() ? layout.node.itemId : prefix + ">" + layout.node.itemId;
        if (layout.collapsed) {
            out.add(path);
        }
        for (NodeLayout child : layout.children) {
            collectCollapsedPaths(child, path, out);
        }
    }

    private void restoreCollapseState() {
        Set<String> collapsed = COLLAPSED_PATHS.get(pathKey);
        if (collapsed == null || collapsed.isEmpty()) return;
        for (NodeLayout root : rootLayouts) {
            restoreCollapseStateRecursive(root, "", collapsed);
        }
    }

    private void restoreCollapseStateRecursive(
            NodeLayout layout, String prefix, Set<String> collapsed) {
        String path = prefix.isEmpty() ? layout.node.itemId : prefix + ">" + layout.node.itemId;
        if (collapsed.contains(path)) {
            layout.collapsed = true;
        }
        for (NodeLayout child : layout.children) {
            restoreCollapseStateRecursive(child, path, collapsed);
        }
    }

    private void reanalyze() {
        initialLoad = true;
        initGui();
    }

//#if MC >= 12101
    /** 供 IgnoredItemsScreen 回调 */
//#else
    //$$ /** 渚?IgnoredItemsScreen 鍥炶皟 */
//#endif
    void rebuildRows() {
        initialLoad = true;
        initGui();
    }

//#if MC < 260102
    /** 树状图根节点的“已有”数量：背包（含潜影盒）+ 对应列表/项目已绑定的备货区域 */
//#else
    //$$ /** 树状图根节点的“已有”数量：背包（含潜影盒） */
//#endif
    private int getTreeHaveCount(MaterialEntry entry) {
        int have =
                entry.isExact() && entry.exactStack() != null
                        ? MaterialDetailScreen.getExactPlayerCount(entry.exactStack())
                        : MaterialDetailScreen.getPlayerItemCount(entry.item());
        ItemStack exact = entry.isExact() ? entry.exactStack() : null;
        if (filePath != null) {
            have += StockingManager.getCountForPath(filePath, entry.item(), exact);
        } else {
            have +=
                    StockingManager.getCountForProject(
                            schematicName,
                            MaterialListScreen.getProjectEntries(schematicName),
                            entry.item(),
                            exact);
        }
        return have;
    }

    private void loadOrAnalyze() {
        double savedScrollX = this.scrollX;
        double savedScrollY = this.scrollY;
        treeRoots.clear();
        rootLayouts.clear();
        redundancyItems.clear();
        scrollX = 0;
        scrollY = 0;
        String pathKey = filePath != null ? filePath.toString() : schematicName;

        List<MaterialEntry> entries = UploadedMaterials.readForTree(schematicName, filePath);
        if (entries != null && Configs.Generic.HIDE_NO_MISSING_IN_TREE.getBooleanValue()) {
            entries =
                    entries.stream()
                            .filter(
                                    e ->
                                            e.item() != null
                                                    && e.totalCount() - getTreeHaveCount(e) > 0)
                            .collect(Collectors.toList());
        }

        if (entries != null && !entries.isEmpty()) {
            analyzing = true;
//#if MC >= 12101 && MC < 260102
            // 在主线程执行分析，因为RecipeBookUtils需要访问客户端数据
//#elseif MC < 12101
//$$
//#endif
            RawMaterialTreeAnalyzer analyzer = new RawMaterialTreeAnalyzer();
            analyzer.setMaxDepth(displayDepth);
//#if MC < 260102
            try {
                analyzer.beginAnalyze(entries);
                this.pendingAnalyzer = analyzer;
                this.lastAnalyzeSliceNano = 0;
                this.analyzeSliceCount = 0;
                this.analysisSavedScrollX = savedScrollX;
                this.analysisSavedScrollY = savedScrollY;
                this.analysisRestoreScroll = !initialLoad;
            } finally {
//#endif
//#if MC >= 12101 && MC < 260102
                // 无论分析成功与否都必须复位，否则渲染将一直卡在"正在分析中"、搜索图标和树都不再显示
//#endif
//#if MC < 260102
                // 分片模式下由 finishAnalysis() 复位 analyzing
            }
//#else
            //$$ analyzer.beginAnalyze(entries);
            //$$ this.pendingAnalyzer = analyzer;
            //$$ this.lastAnalyzeSliceNano = 0;
            //$$ this.analyzeSliceCount = 0;
            //$$ this.analysisSavedScrollX = savedScrollX;
            //$$ this.analysisSavedScrollY = savedScrollY;
            //$$ this.analysisRestoreScroll = !initialLoad;
//#endif
        }

        if (initialLoad) {
            initialLoad = false;
        } else {

//#if MC < 260400
            this.scrollX = Mth.clamp(savedScrollX, minScrollX, maxScrollX);
            this.scrollY = Mth.clamp(savedScrollY, 0, maxScrollY);
//#else
            //$$ this.scrollX = clampValue(savedScrollX, minScrollX, maxScrollX);
            //$$ this.scrollY = clampValue(savedScrollY, 0, maxScrollY);
//#endif
        }
    }

    /** 每帧推进一片分析：约每 50ms 一片，最多 20 片；20 片仍未完成则一次性完成剩余 */
    private void advanceAnalysis() {
        if (pendingAnalyzer == null) return;
        long now = System.nanoTime();
        if (analyzeSliceCount > 0 && now - lastAnalyzeSliceNano < 50_000_000L) return;
        lastAnalyzeSliceNano = now;
        analyzeSliceCount++;
        if (analyzeSliceCount <= 20) {
            long deadline = now + 8_000_000L;
            while (pendingAnalyzer.hasPendingEntries() && System.nanoTime() < deadline) {
                pendingAnalyzer.analyzeNextEntry();
            }
        } else {
            while (pendingAnalyzer.hasPendingEntries()) {
                pendingAnalyzer.analyzeNextEntry();
            }
        }
        if (!pendingAnalyzer.hasPendingEntries()) {
            finishAnalysis();
        }
    }

    private void finishAnalysis() {
        RawMaterialTreeAnalyzer.TreeResult result = pendingAnalyzer.finishAnalyze();
        treeRoots = result.roots();
        redundancyItems = result.redundancy();
        pendingAnalyzer = null;
        if (creativeSortEnabled) {
            sortByCreativeOrder();
        }
        computeLayout();
        analyzing = false;
        if (analysisRestoreScroll) {
//#if MC < 260400
            this.scrollX = Mth.clamp(analysisSavedScrollX, minScrollX, maxScrollX);
            this.scrollY = Mth.clamp(analysisSavedScrollY, 0, maxScrollY);
//#else
            //$$ this.scrollX = clampValue(analysisSavedScrollX, minScrollX, maxScrollX);
            //$$ this.scrollY = clampValue(analysisSavedScrollY, 0, maxScrollY);
//#endif
        }
        analysisRestoreScroll = false;
    }

    private void computeLayout() {
        rootLayouts.clear();
        if (treeRoots.isEmpty()) return;

        Set<String> collapsed = COLLAPSED_PATHS.get(pathKey);
        if (collapsed == null) collapsed = Collections.emptySet();

//#if MC >= 12101
        // 第一阶段：递归计算每个节点的subtreeHeight（折叠节点高度为NODE_HEIGHT）
//#endif
        for (RecipeTreeNode root : treeRoots) {
            NodeLayout layout = computeNodeLayout(root, 0, "", collapsed);
            rootLayouts.add(layout);
        }

//#if MC >= 12101
        // 第二阶段：从上到下分配绝对位置，子节点垂直堆叠
//#endif
        int currentY = CONTROLS_BOTTOM;
        for (NodeLayout root : rootLayouts) {
            int rootCenterY = currentY + root.subtreeHeight / 2;
            assignPositions(root, 0, rootCenterY);
            currentY += root.subtreeHeight + VERTICAL_SPACING;
        }

        totalTreeHeight = Math.max(0, currentY - VERTICAL_SPACING);

        int maxDepth = 0;
        for (NodeLayout rl : rootLayouts) {
            int d = computeDepth(rl);
            if (d > maxDepth) maxDepth = d;
        }
        totalTreeWidth = maxDepth * (NODE_WIDTH + COLUMN_SPACING) + TREE_LEFT_MARGIN;

//#if MC < 12101
        //$$ // max scroll ranges follow the current zoom level (or flat layout when zoom disabled)
//#endif
        updateMaxScroll();
    }

//#if MC >= 12101
    /**
     * 递归计算节点布局：子节点垂直堆叠，折叠节点的subtreeHeight为NODE_HEIGHT。
     */
//#endif
    private NodeLayout computeNodeLayout(
            RecipeTreeNode node, int depth, String path, Set<String> collapsed) {
        NodeLayout layout = new NodeLayout();
        layout.node = node;

        String currentPath = path.isEmpty() ? node.itemId : path + ">" + node.itemId;

        if (collapsed.contains(currentPath)
                || (syncReplacementEnabled && SYNC_COLLAPSED_ITEM_IDS.contains(node.itemId))) {
//#if MC >= 12101
            // 折叠的节点：高度仅为NODE_HEIGHT，不展开子节点
//#else
//$$
//#endif
            layout.collapsed = true;
            layout.subtreeHeight = NODE_HEIGHT;
            return layout;
        }

        if (node.isLeaf()) {
            layout.subtreeHeight = NODE_HEIGHT;
        } else {
            List<NodeLayout> childLayouts = new ArrayList<>();
            int totalHeight = 0;
            int n = node.subMaterials.size();
            for (int i = 0; i < n; i++) {
                NodeLayout cl =
                        computeNodeLayout(
                                node.subMaterials.get(i), depth + 1, currentPath, collapsed);
                cl.parentItemId = node.itemId;
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260102 || MC == 260300 || MC == 260400
                cl.grandparentItemId = layout.parentItemId;
//#endif
                childLayouts.add(cl);
                totalHeight += cl.subtreeHeight;
                if (i < n - 1) {
                    totalHeight += VERTICAL_SPACING;
                }
            }
            layout.children = childLayouts;
            layout.subtreeHeight = Math.max(NODE_HEIGHT, totalHeight);
        }

        return layout;
    }

//#if MC >= 12101
    /**
     * 分配绝对位置：子节点从父节点subtree顶部开始垂直堆叠。
     */
//#endif
    private void assignPositions(NodeLayout layout, int depth, int parentCenterY) {
        layout.x = TREE_LEFT_MARGIN + depth * (NODE_WIDTH + COLUMN_SPACING);
        layout.y = parentCenterY;

        if (!layout.children.isEmpty() && !layout.collapsed) {
            int childY = parentCenterY - layout.subtreeHeight / 2;
            for (NodeLayout child : layout.children) {
                int childCenterY = childY + child.subtreeHeight / 2;
                assignPositions(child, depth + 1, childCenterY);
                childY += child.subtreeHeight + VERTICAL_SPACING;
            }
        }
    }

    private int computeDepth(NodeLayout layout) {
        int maxD = 1;
        for (NodeLayout child : layout.children) {
            int d = computeDepth(child) + 1;
            if (d > maxD) maxD = d;
        }
        return maxD;
    }

//#if MC < 12101
    //$$ private void computeSearchLayout() {
        //$$ if (searchIconX < 0) {
            //$$ searchIconX = Math.max(2, this.width - SCROLLBAR_THICKNESS - 4 - SEARCH_ICON_SIZE);
        //$$ }
        //$$ if (searchIconX + SEARCH_ICON_SIZE + 6 + SEARCH_FIELD_W + 2 <= this.width - 2) {
            //$$ searchFieldX = searchIconX + SEARCH_ICON_SIZE + 6;
            //$$ searchFieldY = searchIconY + (SEARCH_ICON_SIZE - SEARCH_FIELD_H) / 2;
        //$$ } else {
            //$$ searchFieldX = Mth.clamp(searchIconX, 0, Math.max(0, this.width - SEARCH_FIELD_W - 2));
            //$$ searchFieldY = searchIconY + SEARCH_ICON_SIZE + 4;
        //$$ }
        //$$ searchNavY =
                //$$ Math.max(searchIconY + SEARCH_ICON_SIZE + 4, searchFieldY + SEARCH_FIELD_H + 4);
        //$$ searchNavX = searchFieldX;
    //$$ }
//$$
    //$$ private void clampSearchPosition() {
        //$$ int minX = 2;
        //$$ int maxX = this.width - SCROLLBAR_THICKNESS - 4 - SEARCH_ICON_SIZE;
        //$$ searchIconX = Mth.clamp(searchIconX, minX, Math.max(minX, maxX));
        //$$ int minY = CONTROLS_BOTTOM;
        //$$ int maxY = (this.height - TREE_BOTTOM_OFFSET) - SEARCH_ICON_SIZE;
        //$$ searchIconY = Mth.clamp(searchIconY, minY, Math.max(minY, maxY));
        //$$ computeSearchLayout();
    //$$ }
//$$
    //$$ private float currentZoomScale() {
        //$$ return this.treeZoomEnabled ? treeZoomPercent / 100.0F : 1.0F;
    //$$ }
//$$
    //$$ public static int getTreeZoomPercent() {
        //$$ return treeZoomPercent;
    //$$ }
//$$
    //$$ public static void setTreeZoomPercent(int percent) {
        //$$ int clamped = Math.max(ZOOM_MIN_PERCENT, Math.min(ZOOM_MAX_PERCENT, percent));
        //$$ int steps = (clamped - ZOOM_MIN_PERCENT + ZOOM_STEP_PERCENT / 2) / ZOOM_STEP_PERCENT;
        //$$ treeZoomPercent = Math.min(ZOOM_MAX_PERCENT, ZOOM_MIN_PERCENT + steps * ZOOM_STEP_PERCENT);
    //$$ }
//$$
    //$$ static void clearWorldState() {
        //$$ COLLAPSED_PATHS.clear();
        //$$ SYNC_COLLAPSED_ITEM_IDS.clear();
        //$$ resetTreeZoomPercent();
    //$$ }
//$$
    //$$ public static void resetTreeZoomPercent() {
        //$$ treeZoomPercent = ZOOM_DEFAULT_PERCENT;
    //$$ }
//$$
    //$$ private int cullRightW() {
        //$$ float zs = currentZoomScale();
        //$$ return zs != 1.0F ? (int) (this.width / zs) : this.width;
    //$$ }
//$$
    //$$ private int cullTopW() {
        //$$ return CONTROLS_BOTTOM;
    //$$ }
//$$
    //$$ private int cullBottomW() {
        //$$ float zs = currentZoomScale();
        //$$ int bottom = this.height - TREE_BOTTOM_OFFSET;
        //$$ return zs != 1.0F
                //$$ ? Math.max(cullTopW() + 1, (int) ((bottom - CONTROLS_BOTTOM * (1.0F - zs)) / zs))
                //$$ : bottom;
    //$$ }
//$$
    //$$ private void updateMaxScroll() {
        //$$ float zs = currentZoomScale();
        //$$ if (this.treeZoomEnabled) {
            //$$ int viewW = Math.max(1, (int) (this.width / zs));
            //$$ double a = TREE_LEFT_MARGIN + totalTreeWidth - viewW;
            //$$ double b = TREE_LEFT_MARGIN;
            //$$ minScrollX = Math.min(a, b);
            //$$ maxScrollX = Math.max(a, b);
        //$$ } else {
            //$$ int visibleWidth = Math.max(1, (int) ((this.width - TREE_LEFT_MARGIN) / zs));
            //$$ minScrollX = 0;
            //$$ maxScrollX = Math.max(0, totalTreeWidth - visibleWidth);
        //$$ }
        //$$ int visibleHeight =
                //$$ Math.max(1, (int) ((this.height - CONTROLS_BOTTOM - TREE_BOTTOM_OFFSET) / zs));
        //$$ maxScrollY = Math.max(0, totalTreeHeight - visibleHeight);
        //$$ scrollX = Mth.clamp(scrollX, minScrollX, maxScrollX);
        //$$ scrollY = Mth.clamp(scrollY, 0, maxScrollY);
    //$$ }
//$$
//#endif
//#if MC < 12001
    //$$ private void drawTooltipFixed(PoseStack matrices, Component text) {
//#elseif MC == 12001
    //$$ private void drawTooltipFixed(GuiGraphics ctx, Component text) {
//#endif
//#if MC < 12101
        //$$ float zs = currentZoomScale();
        //$$ if (zs != 1.0F) {
//#endif
//#if MC < 12001
            //$$ matrices.pushPose();
            //$$ matrices.translate(0.0D, (double) (-CONTROLS_BOTTOM * (1.0F - zs) / zs), 0.0D);
            //$$ matrices.scale(1.0F / zs, 1.0F / zs, 1.0F);
            //$$ this.renderTooltip(matrices, text, frameScreenMouseX, frameScreenMouseY);
            //$$ matrices.popPose();
        //$$ } else {
            //$$ this.renderTooltip(matrices, text, frameScreenMouseX, frameScreenMouseY);
//#elseif MC == 12001
            //$$ ctx.pose().pushPose();
            //$$ ctx.pose().translate(0.0D, (double) (-CONTROLS_BOTTOM * (1.0F - zs) / zs), 0.0D);
            //$$ ctx.pose().scale(1.0F / zs, 1.0F / zs, 1.0F);
            //$$ ctx.renderTooltip(this.font, text, frameScreenMouseX, frameScreenMouseY);
            //$$ ctx.pose().popPose();
        //$$ } else {
            //$$ ctx.renderTooltip(this.font, text, frameScreenMouseX, frameScreenMouseY);
//#endif
//#if MC < 12101
        //$$ }
    //$$ }
//$$
    //$$ private void computeZoomBarLayout() {
        //$$ int pctW = this.font.width("200%");
        //$$ int totalW = ZOOM_BTN_SIZE * 2 + 12 + pctW;
        //$$ zoomOutBtnX = this.width - 8 - totalW;
        //$$ zoomInBtnX = zoomOutBtnX + ZOOM_BTN_SIZE + 12 + pctW;
        //$$ zoomBarY = this.height - TREE_BOTTOM_OFFSET - 2;
    //$$ }
//$$
//#endif
//#if MC < 12001
    //$$ private void drawZoomBar(PoseStack matrices, int mouseX, int mouseY) {
//#elseif MC == 12001
    //$$ private void drawZoomBar(GuiGraphics ctx, int mouseX, int mouseY) {
//#endif
//#if MC < 12101
        //$$ computeZoomBarLayout();
        //$$ String pct = treeZoomPercent + "%";
        //$$ int pctW = this.font.width(pct);
        //$$ int pctX = (zoomOutBtnX + ZOOM_BTN_SIZE + zoomInBtnX) / 2 - pctW / 2;
//#endif
//#if MC < 12001
        //$$ this.font.draw(matrices, pct, pctX, zoomBarY + (ZOOM_BTN_SIZE - 8) / 2, 0xFFFFFFFF);
//#elseif MC == 12001
        //$$ ctx.drawString(this.font, pct, pctX, zoomBarY + (ZOOM_BTN_SIZE - 8) / 2, 0xFFFFFFFF, false);
//#endif
//#if MC < 12101
//$$
        //$$ boolean outHover =
                //$$ mouseX >= zoomOutBtnX - 2
                        //$$ && mouseX < zoomOutBtnX + ZOOM_BTN_SIZE + 2
                        //$$ && mouseY >= zoomBarY - 2
                        //$$ && mouseY < zoomBarY + ZOOM_BTN_SIZE + 2;
        //$$ if (outHover) {
//#endif
//#if MC < 12001
            //$$ GuiComponent.fill(
                    //$$ matrices,
//#elseif MC == 12001
            //$$ ctx.fill(
//#endif
//#if MC < 12101
                    //$$ zoomOutBtnX - 2,
                    //$$ zoomBarY - 2,
                    //$$ zoomOutBtnX + ZOOM_BTN_SIZE + 2,
                    //$$ zoomBarY + ZOOM_BTN_SIZE + 2,
                    //$$ 0x40FFFFFF);
        //$$ }
//#endif
//#if MC < 12001
        //$$ RenderSystem.setShaderTexture(0, ZOOM_OUT_ICON);
        //$$ GuiComponent.blit(
                //$$ matrices,
//#elseif MC == 12001
        //$$ ctx.blit(
                //$$ ZOOM_OUT_ICON,
//#endif
//#if MC < 12101
                //$$ zoomOutBtnX,
                //$$ zoomBarY,
                //$$ 0.0f,
                //$$ 0.0f,
                //$$ ZOOM_BTN_SIZE,
                //$$ ZOOM_BTN_SIZE,
                //$$ ZOOM_BTN_SIZE,
                //$$ ZOOM_BTN_SIZE);
//$$
        //$$ boolean inHover =
                //$$ mouseX >= zoomInBtnX - 2
                        //$$ && mouseX < zoomInBtnX + ZOOM_BTN_SIZE + 2
                        //$$ && mouseY >= zoomBarY - 2
                        //$$ && mouseY < zoomBarY + ZOOM_BTN_SIZE + 2;
        //$$ if (inHover) {
//#endif
//#if MC < 12001
            //$$ GuiComponent.fill(
                    //$$ matrices,
//#elseif MC == 12001
            //$$ ctx.fill(
//#endif
//#if MC < 12101
                    //$$ zoomInBtnX - 2,
                    //$$ zoomBarY - 2,
                    //$$ zoomInBtnX + ZOOM_BTN_SIZE + 2,
                    //$$ zoomBarY + ZOOM_BTN_SIZE + 2,
                    //$$ 0x40FFFFFF);
        //$$ }
//#endif
//#if MC < 12001
        //$$ RenderSystem.setShaderTexture(0, ZOOM_IN_ICON);
        //$$ GuiComponent.blit(
                //$$ matrices,
//#elseif MC == 12001
        //$$ ctx.blit(
                //$$ ZOOM_IN_ICON,
//#endif
//#if MC < 12101
                //$$ zoomInBtnX,
                //$$ zoomBarY,
                //$$ 0.0f,
                //$$ 0.0f,
                //$$ ZOOM_BTN_SIZE,
                //$$ ZOOM_BTN_SIZE,
                //$$ ZOOM_BTN_SIZE,
                //$$ ZOOM_BTN_SIZE);
    //$$ }
//$$
    //$$ /**
     //$$ * 「开/关」状态文字在按钮标签中的起始下标。
     //$$ * 兼容英文（空格分隔，如 "Creative Sort: ON"）与中文（全角冒号，如 "创造模式排序：开"）。
     //$$ */
    //$$ private static int toggleStateStart(String label) {
        //$$ int idx = label.lastIndexOf(' ');
        //$$ if (idx < 0) idx = Math.max(label.lastIndexOf('：'), label.lastIndexOf(':'));
        //$$ if (idx < 0) return Math.max(0, label.length() - 1);
        //$$ return idx + 1;
    //$$ }
//$$
    //$$ private void drawSearchNavButton(
//#endif
//#if MC < 12001
            //$$ PoseStack matrices, int bx, int by, String arrow, int mouseX, int mouseY) {
//#elseif MC == 12001
            //$$ GuiGraphics ctx, int bx, int by, String arrow, int mouseX, int mouseY) {
//#endif
//#if MC < 12101
        //$$ boolean hovered =
                //$$ mouseX >= bx
                        //$$ && mouseX < bx + SEARCH_NAV_BTN_SIZE
                        //$$ && mouseY >= by
                        //$$ && mouseY < by + SEARCH_NAV_BTN_SIZE;
        //$$ int bg = hovered ? 0xFF555555 : 0xFF303030;
        //$$ int border = hovered ? 0xFFCCCCCC : 0xFF888888;
//#endif
//#if MC < 12001
        //$$ GuiComponent.fill(matrices, bx, by, bx + SEARCH_NAV_BTN_SIZE, by + SEARCH_NAV_BTN_SIZE, bg);
        //$$ GuiComponent.fill(matrices, bx, by, bx + SEARCH_NAV_BTN_SIZE, by + 1, border);
        //$$ GuiComponent.fill(
                //$$ matrices,
//#elseif MC == 12001
        //$$ ctx.fill(bx, by, bx + SEARCH_NAV_BTN_SIZE, by + SEARCH_NAV_BTN_SIZE, bg);
        //$$ ctx.fill(bx, by, bx + SEARCH_NAV_BTN_SIZE, by + 1, border);
        //$$ ctx.fill(
//#endif
//#if MC < 12101
                //$$ bx,
                //$$ by + SEARCH_NAV_BTN_SIZE - 1,
                //$$ bx + SEARCH_NAV_BTN_SIZE,
                //$$ by + SEARCH_NAV_BTN_SIZE,
                //$$ border);
//#endif
//#if MC < 12001
        //$$ GuiComponent.fill(matrices, bx, by, bx + 1, by + SEARCH_NAV_BTN_SIZE, border);
        //$$ GuiComponent.fill(
                //$$ matrices,
//#elseif MC == 12001
        //$$ ctx.fill(bx, by, bx + 1, by + SEARCH_NAV_BTN_SIZE, border);
        //$$ ctx.fill(
//#endif
//#if MC < 12101
                //$$ bx + SEARCH_NAV_BTN_SIZE - 1,
                //$$ by,
                //$$ bx + SEARCH_NAV_BTN_SIZE,
                //$$ by + SEARCH_NAV_BTN_SIZE,
                //$$ border);
//#endif
//#if MC < 12001
        //$$ this.font.drawShadow(
                //$$ matrices,
//#elseif MC == 12001
        //$$ ctx.drawCenteredString(
                //$$ this.font,
//#endif
//#if MC < 12101
                //$$ arrow,
//#endif
//#if MC < 12001
                //$$ bx + SEARCH_NAV_BTN_SIZE / 2 - this.font.width(arrow) / 2,
//#elseif MC == 12001
                //$$ bx + SEARCH_NAV_BTN_SIZE / 2,
//#endif
//#if MC < 12101
                //$$ by + (SEARCH_NAV_BTN_SIZE - 8) / 2,
                //$$ 0xFFFFFFFF);
    //$$ }
//$$
    //$$ private void refreshSearchMatches() {
        //$$ if (searchField == null) {
            //$$ searchMatches.clear();
            //$$ searchIndex = -1;
            //$$ currentSearchMatch = null;
            //$$ return;
        //$$ }
        //$$ String kw = searchField.getValue().trim().toLowerCase(Locale.ROOT);
        //$$ boolean kwChanged = !kw.equals(lastSearchKeyword);
        //$$ lastSearchKeyword = kw;
//$$
        //$$ List<NodeLayout> matches = new ArrayList<>();
        //$$ if (searchVisible && !kw.isEmpty()) {
            //$$ List<NodeLayout> allNodes = new ArrayList<>();
            //$$ for (NodeLayout root : rootLayouts) {
                //$$ collectVisibleNodes(root, allNodes);
            //$$ }
            //$$ allNodes.sort(
                    //$$ (a, b) -> a.x != b.x ? Integer.compare(a.x, b.x) : Integer.compare(a.y, b.y));
            //$$ boolean numericKw = kw.matches("\\d+");
            //$$ for (NodeLayout node : allNodes) {
                //$$ boolean hit;
                //$$ if (numericKw) {
                    //$$ hit = String.valueOf(node.node.count).contains(kw);
                //$$ } else {
                    //$$ String name = node.node.itemId;
                    //$$ Item item = node.node.getItem();
                    //$$ if (item != null) name = item.getDescription().getString();
                    //$$ hit = PinyinSearch.matches(kw, name, node.node.itemId);
                //$$ }
                //$$ if (hit) {
                    //$$ matches.add(node);
                //$$ }
            //$$ }
        //$$ }
        //$$ searchMatches.clear();
        //$$ searchMatches.addAll(matches);
//$$
        //$$ if (matches.isEmpty()) {
            //$$ searchIndex = -1;
            //$$ currentSearchMatch = null;
            //$$ return;
        //$$ }
        //$$ if (kwChanged || searchIndex < 0 || searchIndex >= matches.size()) {
            //$$ searchIndex = 0;
            //$$ scrollToMatch(matches.get(0));
        //$$ }
        //$$ currentSearchMatch = matches.get(searchIndex);
    //$$ }
//$$
    //$$ /** 收集树中所有可见节点（折叠节点只收集自身，展开节点连同子节点一起收集），供树状图搜索使用 */
    //$$ private void collectVisibleNodes(NodeLayout layout, List<NodeLayout> out) {
        //$$ out.add(layout);
        //$$ if (layout.collapsed || layout.children.isEmpty()) {
            //$$ return;
        //$$ }
        //$$ for (NodeLayout child : layout.children) {
            //$$ collectVisibleNodes(child, out);
        //$$ }
    //$$ }
//$$
    //$$ private void scrollToMatch(NodeLayout match) {
        //$$ int sx = match.x - (int) scrollX;
        //$$ int sy = match.y - (int) scrollY - NODE_HEIGHT / 2;
        //$$ int treeTop = cullTopW();
        //$$ int treeBottom = cullBottomW();
        //$$ int treeRight = cullRightW();
        //$$ if (sx < TREE_LEFT_MARGIN || sx + NODE_WIDTH > treeRight - TREE_LEFT_MARGIN) {
            //$$ scrollX = Mth.clamp(match.x - treeRight / 2, minScrollX, maxScrollX);
        //$$ }
        //$$ if (sy < treeTop || sy + NODE_HEIGHT > treeBottom) {
            //$$ scrollY = Mth.clamp(match.y - treeTop - (treeBottom - treeTop) / 2, 0, maxScrollY);
        //$$ }
    //$$ }
//$$
    //$$ @Override
//#endif
//#if MC >= 12101 && MC < 260102
    @Override
//#elseif MC < 12001
    //$$ public void render(PoseStack matrices, int mouseX, int mouseY, float delta) {
//#endif
//#if MC >= 12001 && MC < 260102
    public void render(GuiGraphics drawContext, int mouseX, int mouseY, float delta) {
//#elseif MC >= 260102 && MC < 260400
    //$$ @Override
    //$$ public void extractRenderState(
//#endif
//#if MC == 260102
            //$$ GuiGraphicsExtractor drawContext, int mouseX, int mouseY, float partialTicks) {
//#elseif MC >= 260200 && MC < 260400
            //$$ GuiGraphicsExtractor drawContext, int mouseX, int mouseY, float delta) {
//#elseif MC == 260400
    //$$ @Override
    //$$ public void extractRenderState(GuiGraphicsExtractor drawContext) {
        //$$ int mouseX = drawContext.mouseX();
        //$$ int mouseY = drawContext.mouseY();
        //$$ float delta = drawContext.partialTicks();
//#endif
        advanceAnalysis();
//#if MC < 12001
        //$$ this.renderBackground(matrices);
//#elseif MC == 12001
        //$$ this.renderBackground(drawContext);
//#endif
//#if MC >= 12101 && MC < 260102
        this.renderBackground(drawContext, mouseX, mouseY, delta);
//#elseif MC < 12101
//$$
//#elseif MC >= 260102 && MC < 260400
        //$$ GuiContext ctx = GuiContext.fromGuiGraphics(drawContext);
//#endif
//#if MC >= 260200 && MC < 260400
        //$$ this.extractBackground(drawContext, mouseX, mouseY, delta);
//#elseif MC == 260400
        //$$ this.extractBackground(drawContext);
//#endif
//#if MC >= 12101

        // 刷新搜索匹配列表（树数据或关键字变化时重建，并自动定位首个匹配项）
//#endif
        refreshSearchMatches();

//#if MC >= 12001 && MC < 260102
        super.render(drawContext, mouseX, mouseY, delta);
//#elseif MC < 12001
        //$$ super.render(matrices, mouseX, mouseY, delta);
//#elseif MC == 260102
        //$$ super.extractRenderState(drawContext, mouseX, mouseY, partialTicks);
//#elseif MC >= 260200 && MC < 260400
        //$$ super.extractRenderState(drawContext, mouseX, mouseY, delta);
//#else
        //$$ super.extractRenderState(drawContext);
//#endif

        {
            String fullLabel =
                    creativeSortEnabled
                            ? I18n.tr("litematlist.button.creative_sort_on")
                            : I18n.tr("litematlist.button.creative_sort_off");
//#if MC < 260102
            int stateStart = toggleStateStart(fullLabel);
            String prefix = fullLabel.substring(0, stateStart);
            String state = fullLabel.substring(stateStart);
//#else
            //$$ int stateStart = fullLabel.lastIndexOf(' ');
            //$$ if (stateStart < 0) stateStart = fullLabel.length() - 1;
            //$$ String prefix = fullLabel.substring(0, stateStart + 1);
            //$$ String state = fullLabel.substring(stateStart + 1);
//#endif
            int prefixW = this.font.width(prefix);
            int stateColor = creativeSortEnabled ? 0xFF55FF55 : 0xFFFF5555;
            int textStartX = creativeSortBtnX + (creativeSortBtnW - this.font.width(fullLabel)) / 2;
//#if MC >= 12001 && MC < 260102
            drawContext.drawString(this.font, prefix, textStartX, 39, 0xFFFFFFFF, false);
            drawContext.drawString(this.font, state, textStartX + prefixW, 39, stateColor, false);
//#elseif MC < 12001
            //$$ this.font.draw(matrices, prefix, textStartX, 39, 0xFFFFFFFF);
            //$$ this.font.draw(matrices, state, textStartX + prefixW, 39, stateColor);
//#elseif MC >= 260102 && MC < 260400
            //$$ ctx.drawString(this.font, prefix, textStartX, 39, 0xFFFFFFFF);
            //$$ ctx.drawString(this.font, state, textStartX + prefixW, 39, stateColor);
//#else
            //$$ drawContext.text(this.font, prefix, textStartX, 39, 0xFFFFFFFF, false);
            //$$ drawContext.text(this.font, state, textStartX + prefixW, 39, stateColor, false);
//#endif
        }

        {
            String fullLabel =
                    syncReplacementEnabled
                            ? I18n.tr("litematlist.button.sync_replace_on")
                            : I18n.tr("litematlist.button.sync_replace_off");
//#if MC < 260102
            int stateStart = toggleStateStart(fullLabel);
            String prefix = fullLabel.substring(0, stateStart);
            String state = fullLabel.substring(stateStart);
//#else
            //$$ int stateStart = fullLabel.lastIndexOf(' ');
            //$$ if (stateStart < 0) stateStart = fullLabel.length() - 1;
            //$$ String prefix = fullLabel.substring(0, stateStart + 1);
            //$$ String state = fullLabel.substring(stateStart + 1);
//#endif
            int prefixW = this.font.width(prefix);
            int stateColor = syncReplacementEnabled ? 0xFF55FF55 : 0xFFFF5555;
            int textStartX = syncReplaceBtnX + (syncReplaceBtnW - this.font.width(fullLabel)) / 2;
//#if MC >= 12001 && MC < 260102
            drawContext.drawString(this.font, prefix, textStartX, 39, 0xFFFFFFFF, false);
            drawContext.drawString(this.font, state, textStartX + prefixW, 39, stateColor, false);
//#elseif MC < 12001
            //$$ this.font.draw(matrices, prefix, textStartX, 39, 0xFFFFFFFF);
            //$$ this.font.draw(matrices, state, textStartX + prefixW, 39, stateColor);
//#elseif MC >= 260102 && MC < 260400
            //$$ ctx.drawString(this.font, prefix, textStartX, 39, 0xFFFFFFFF);
            //$$ ctx.drawString(this.font, state, textStartX + prefixW, 39, stateColor);
//#else
            //$$ drawContext.text(this.font, prefix, textStartX, 39, 0xFFFFFFFF, false);
            //$$ drawContext.text(this.font, state, textStartX + prefixW, 39, stateColor, false);
//#endif
        }

        computeSearchLayout();
        boolean searchIconHovered =
                mouseX >= searchIconX
                        && mouseX < searchIconX + SEARCH_ICON_SIZE
                        && mouseY >= searchIconY
                        && mouseY < searchIconY + SEARCH_ICON_SIZE;
        if (searchIconHovered) {
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260200 || MC == 260300 || MC == 260400
            drawContext.fill(
//#elseif MC < 12001
            //$$ GuiComponent.fill(
                    //$$ matrices,
//#else
            //$$ ctx.fill(
//#endif
                    searchIconX - 1,
                    searchIconY - 1,
                    searchIconX + SEARCH_ICON_SIZE + 1,
                    searchIconY + SEARCH_ICON_SIZE + 1,
                    0x40FFFFFF);
        }
//#if MC >= 12101 && MC < 260200
        // 21x21 纹理按 1:1 绘制
//#elseif MC < 12001
        //$$ RenderSystem.setShaderTexture(0, SEARCH_ICON);
        //$$ GuiComponent.blit(
                //$$ matrices,
//#endif
//#if MC >= 12001 && MC < 260102
        drawContext.blit(
//#endif
//#if MC >= 12108 && MC < 260102
                RenderPipelines.GUI_TEXTURED,
//#elseif MC == 12104
                //$$ RenderType::guiTextured,
//#endif
//#if MC >= 12001 && MC < 260102
                SEARCH_ICON,
//#endif
//#if MC < 260102
                searchIconX,
                searchIconY,
                0.0f,
                0.0f,
                SEARCH_ICON_SIZE,
                SEARCH_ICON_SIZE,
                SEARCH_ICON_SIZE,
                SEARCH_ICON_SIZE);
//#elseif MC == 260102
        //$$ drawIconTexture(ctx, SEARCH_ICON, searchIconX, searchIconY, SEARCH_ICON_SIZE);
//#else
        //$$ drawIconTexture(drawContext, SEARCH_ICON, searchIconX, searchIconY, SEARCH_ICON_SIZE);
//#endif

        if (analyzing) {
//#if MC >= 12001 && MC < 260102
            drawContext.drawCenteredString(
//#elseif MC < 12001
            //$$ this.font.drawShadow(
                    //$$ matrices,
//#elseif MC == 260102
            //$$ ctx.drawCenteredString(
//#else
            //$$ drawContext.centeredText(
//#endif
//#if MC >= 12001
                    this.font,
//#endif
                    I18n.tr("litematlist.raw_materials.analyzing"),
//#if MC >= 12001
                    this.width / 2,
//#else
                    //$$ this.width / 2
                            //$$ - this.font.width(I18n.tr("litematlist.raw_materials.analyzing")) / 2,
//#endif
                    (this.height - 100) / 2,
                    0xFFFFFF55);
            return;
        }

        if (treeRoots.isEmpty()) {
//#if MC >= 12001 && MC < 260102
            drawContext.drawCenteredString(
//#elseif MC < 12001
            //$$ this.font.drawShadow(
                    //$$ matrices,
//#elseif MC == 260102
            //$$ ctx.drawCenteredString(
//#else
            //$$ drawContext.centeredText(
//#endif
//#if MC >= 12001
                    this.font,
//#endif
                    I18n.tr("litematlist.raw_materials.empty"),
//#if MC >= 12001
                    this.width / 2,
//#else
                    //$$ this.width / 2
                            //$$ - this.font.width(I18n.tr("litematlist.raw_materials.empty")) / 2,
//#endif
                    (this.height - 100) / 2,
                    0x80FFFFFF);
        } else {
//#if MC >= 12101
            // 渲染树（整体缩放预览时应用矩阵缩放，命中检测使用换算后的世界坐标）
//#else
//$$
//#endif
            hoveredNode = null;
            hoveredRecipeNode = null;
//#if MC < 260200
            this.frameScreenMouseX = mouseX;
            this.frameScreenMouseY = mouseY;
//#else
            //$$ pendingNodeTooltip = null;
//#endif
            float zs = currentZoomScale();
            boolean zoomed = zs != 1.0F;
//#if MC >= 12101 && MC < 260102
            // 缩放矩阵以屏幕原点为锚点会向原点收缩，先平移补偿使世界 y=CONTROLS_BOTTOM 恒对齐屏幕 y=CONTROLS_BOTTOM
//#endif
            float zsOffsetY = zoomed ? CONTROLS_BOTTOM * (1.0F - zs) : 0.0F;
            int wMouseX = zoomed ? (int) (mouseX / zs) : mouseX;
            int wMouseY = zoomed ? (int) ((mouseY - zsOffsetY) / zs) : mouseY;
            int treeAreaBottom = cullBottomW();
//#if MC < 12101
//$$
//#endif
            if (zoomed) {
//#if MC < 12001
                //$$ matrices.pushPose();
                //$$ matrices.translate(0.0D, (double) zsOffsetY, 0.0D);
                //$$ matrices.scale(zs, zs, 1.0F);
//#elseif MC >= 12001 && MC < 12108
                //$$ drawContext.pose().pushPose();
//#endif
//#if MC >= 12108
                drawContext.pose().pushMatrix();
                drawContext.pose().translate(0.0F, zsOffsetY);
                drawContext.pose().scale(zs, zs);
//#elseif MC == 12001
                //$$ drawContext.pose().translate(0.0D, (double) zsOffsetY, 0.0D);
                //$$ drawContext.pose().scale(zs, zs, 1.0F);
//#elseif MC >= 12101 && MC < 12108
                //$$ drawContext.pose().translate(0.0F, zsOffsetY, 0.0f);
                //$$ drawContext.pose().scale(zs, zs, 1.0f);
//#endif
            }

            for (NodeLayout root : rootLayouts) {
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260200 || MC == 260300 || MC == 260400
                renderConnectors(drawContext, root, wMouseX, wMouseY);
//#elseif MC < 12001
                //$$ renderConnectors(matrices, root, wMouseX, wMouseY);
//#else
                //$$ renderConnectors(ctx, root, wMouseX, wMouseY);
//#endif
            }

            for (NodeLayout root : rootLayouts) {
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260200 || MC == 260300 || MC == 260400
                renderNodeTree(drawContext, root, wMouseX, wMouseY, treeAreaBottom);
//#elseif MC < 12001
                //$$ renderNodeTree(matrices, root, wMouseX, wMouseY, treeAreaBottom);
//#else
                //$$ renderNodeTree(ctx, root, wMouseX, wMouseY, treeAreaBottom);
//#endif
            }

            if (zoomed) {
//#if MC >= 12108
                drawContext.pose().popMatrix();
//#elseif MC < 12001
                //$$ matrices.popPose();
//#else
                //$$ drawContext.pose().popPose();
//#endif
//#if MC >= 260200
            //$$ }
//$$
            //$$ // 节点悬停提示：名称显示完整ID，数量显示换算量级（缩放矩阵已还原，使用屏幕坐标绘制）
            //$$ if (pendingNodeTooltip != null) {
                //$$ drawTooltipBox(drawContext, pendingNodeTooltip, mouseX, mouseY);
//#endif
            }

            if (hoveredRecipeNode != null && hoveredNode == null) {
                RecipeTreeNode rn = hoveredRecipeNode.node;
                if ((rn.alternativeRecipeTypes != null && !rn.alternativeRecipeTypes.isEmpty())
                        || rn.recipeVariantCount > 1) {
//#if MC < 12001
                    //$$ this.renderTooltip(
                            //$$ matrices,
//#endif
//#if MC >= 12108 && MC < 260102
                    drawContext.setTooltipForNextFrame(
//#elseif MC == 11701
                            //$$ new TextComponent(I18n.tr("litematlist.recipe.alt_available")),
//#elseif MC >= 12001 && MC < 12108
                    //$$ drawContext.renderTooltip(
//#endif
//#if MC >= 12001 && MC < 260102
                            this.font,
//#endif
//#if MC >= 11904 && MC < 260102
                            Component.literal(I18n.tr("litematlist.recipe.alt_available")),
//#elseif MC >= 260200
                    //$$ // tooltip replaced with manual rendering
                    //$$ drawTooltipBox(
                            //$$ drawContext,
                            //$$ I18n.tr("litematlist.recipe.alt_available"),
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260200 || MC == 260300 || MC == 260400
                            mouseX,
                            mouseY);
//#else
                    //$$ ctx.getGuiGraphics()
                            //$$ .setTooltipForNextFrame(
                                    //$$ this.font,
                                    //$$ Component.literal(I18n.tr("litematlist.recipe.alt_available")),
                                    //$$ mouseX,
                                    //$$ mouseY);
//#endif
                }
            }

            if (mouseX >= exportRawBtnX
                    && mouseX < exportRawBtnX + exportRawBtnW
                    && mouseY >= 34
                    && mouseY < 54) {
//#if MC < 260200
                String[] lines = I18n.tr("litematlist.button.export_raw_tip").split("\n");
                List<Component> tooltipLines = new ArrayList<>();
                for (String line : lines) {
//#endif
//#if MC >= 11904 && MC < 260200
                    tooltipLines.add(Component.literal(line));
//#elseif MC == 11701
                    //$$ tooltipLines.add(new TextComponent(line));
//#endif
//#if MC < 260200
                }
//#endif
//#if MC >= 12108 && MC < 260102
                drawContext.setComponentTooltipForNextFrame(
                        this.font, tooltipLines, mouseX, mouseY);
//#elseif MC < 12001
                //$$ this.renderComponentTooltip(matrices, tooltipLines, mouseX, mouseY);
//#elseif MC >= 12001 && MC < 12108
                //$$ drawContext.renderComponentTooltip(this.font, tooltipLines, mouseX, mouseY);
//#elseif MC == 260102
                //$$ ctx.getGuiGraphics()
                        //$$ .setComponentTooltipForNextFrame(this.font, tooltipLines, mouseX, mouseY);
//#else
                //$$ String exportTip =
                        //$$ I18n.tr("litematlist.button.export_raw_tip").replace("\n", " | ");
                //$$ drawTooltipBox(drawContext, exportTip, mouseX, mouseY);
//#endif
            }
        }

//#if MC >= 12101
        // 新布局: 标签 → 输入框 → [+-]图标
//#endif
        int fieldX = 60;
        int depthCtrlY = 34;

//#if MC >= 12101
        // "层数:" 标签（纯白色，无阴影）
//#endif
        String depthLabel = I18n.tr("litematlist.tree.depth_label");
//#if MC >= 12001 && MC < 260102
        drawContext.drawString(this.font, depthLabel, 18, depthCtrlY + 4, 0xFFFFFFFF, false);
//#elseif MC < 12001
        //$$ this.font.draw(matrices, depthLabel, 18, depthCtrlY + 4, 0xFFFFFFFF);
//$$
        //$$ GuiComponent.fill(
                //$$ matrices, fieldX - 2, depthCtrlY, fieldX + 26, depthCtrlY + 18, 0xFFFFFFFF);
        //$$ GuiComponent.fill(
                //$$ matrices, fieldX - 1, depthCtrlY + 1, fieldX + 25, depthCtrlY + 17, 0xFF111111);
//#elseif MC == 260102
        //$$ ctx.drawString(this.font, depthLabel, 18, depthCtrlY + 4, 0xFFFFFFFF);
//#else
        //$$ drawContext.text(this.font, depthLabel, 18, depthCtrlY + 4, 0xFFFFFFFF, false);
//#endif
//#if MC >= 12001

//#endif
//#if MC >= 12101
        // 输入框区域（先渲染，在图标左边）
//#endif
//#if MC >= 12001
        drawContext.fill(fieldX - 2, depthCtrlY, fieldX + 26, depthCtrlY + 18, 0xFFFFFFFF);
        drawContext.fill(fieldX - 1, depthCtrlY + 1, fieldX + 25, depthCtrlY + 17, 0xFF111111);
//#endif
        if (depthField != null) {
            String txt = depthField.getValue();
//#if MC >= 12001 && MC < 260102
            drawContext.drawString(this.font, txt, fieldX + 3, depthCtrlY + 4, 0xFFFFFFFF, false);
//#elseif MC < 12001
            //$$ this.font.draw(matrices, txt, fieldX + 3, depthCtrlY + 4, 0xFFFFFFFF);
//#elseif MC == 260102
            //$$ ctx.drawString(this.font, txt, fieldX + 3, depthCtrlY + 4, 0xFFFFFFFF);
//#else
            //$$ drawContext.text(this.font, txt, fieldX + 3, depthCtrlY + 4, 0xFFFFFFFF, false);
//#endif
            if (depthField.isFocused() && System.currentTimeMillis() % 1000 < 500) {
                int cp = depthField.getCursorPosition();
                String bc = txt.substring(0, Math.min(cp, txt.length()));
                int cx = fieldX + 3 + this.font.width(bc);
//#if MC >= 12001
                drawContext.fill(cx, depthCtrlY + 3, cx + 1, depthCtrlY + 15, 0xFFFFFFFF);
//#else
                //$$ GuiComponent.fill(
                        //$$ matrices, cx, depthCtrlY + 3, cx + 1, depthCtrlY + 15, 0xFFFFFFFF);
//#endif
            }
        }

        int depthIconX = fieldX + 30;
        depthIconHovered =
                mouseX >= depthIconX
                        && mouseX < depthIconX + DEPTH_ICON_SIZE
                        && mouseY >= depthCtrlY
                        && mouseY < depthCtrlY + DEPTH_ICON_SIZE;
//#if MC < 12111
        ResourceLocation depthIcon = depthIconHovered ? DEPTH_HOVERED : DEPTH_NORMAL;
//#endif
//#if MC < 12001
        //$$ RenderSystem.setShaderTexture(0, depthIcon);
        //$$ GuiComponent.blit(
                //$$ matrices,
//#elseif MC >= 12111
        //$$ Identifier depthIcon = depthIconHovered ? DEPTH_HOVERED : DEPTH_NORMAL;
//#endif
//#if MC >= 12001 && MC < 260102
        drawContext.blit(
//#endif
//#if MC >= 12108 && MC < 260102
                RenderPipelines.GUI_TEXTURED,
//#elseif MC == 12104
                //$$ RenderType::guiTextured,
//#endif
//#if MC >= 12001 && MC < 260102
                depthIcon,
//#endif
//#if MC < 260102
                depthIconX,
                depthCtrlY,
                0.0f,
                0.0f,
                DEPTH_ICON_SIZE,
                DEPTH_ICON_SIZE,
                DEPTH_ICON_SIZE,
                DEPTH_ICON_SIZE);
//#elseif MC == 260102
        //$$ drawIconTexture(ctx, depthIcon, depthIconX, depthCtrlY, DEPTH_ICON_SIZE);
//#else
        //$$ drawIconTexture(drawContext, depthIcon, depthIconX, depthCtrlY, DEPTH_ICON_SIZE);
//#endif

        if (this.searchVisible) {
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260200 || MC == 260300 || MC == 260400

//#elseif MC < 12001
            //$$ GuiComponent.fill(
                    //$$ matrices,
//#endif
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260200 || MC == 260300 || MC == 260400
            drawContext.fill(
//#elseif MC == 260102
//$$
            //$$ ctx.fill(
//#endif
                    searchFieldX - 2,
                    searchFieldY - 1,
                    searchFieldX + SEARCH_FIELD_W + 2,
                    searchFieldY + SEARCH_FIELD_H + 1,
                    0xFFFFFFFF);
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260200 || MC == 260300 || MC == 260400
            drawContext.fill(
//#elseif MC < 12001
            //$$ GuiComponent.fill(
                    //$$ matrices,
//#else
            //$$ ctx.fill(
//#endif
                    searchFieldX - 1,
                    searchFieldY,
                    searchFieldX + SEARCH_FIELD_W + 1,
                    searchFieldY + SEARCH_FIELD_H,
                    0xFF111111);
            if (searchField != null) {
                String txt = searchField.getValue();
                String shown = txt;
                int availW = SEARCH_FIELD_W - 8;
                if (this.font.width(txt) > availW) {
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 260102
                    //$$ shown =
//#endif
//#if MC < 12101
                            //$$ this.font.plainSubstrByWidth(txt, availW - this.font.width("\u2026"))
                                    //$$ + "\u2026";
                //$$ }
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260200 || MC == 260300 || MC == 260400
                    shown = this.font.plainSubstrByWidth(txt, availW - this.font.width("…")) + "…";
                }
//#elseif MC < 12001
                //$$ this.font.draw(matrices, shown, searchFieldX + 3, searchFieldY + 3, 0xFFFFFFFF);
//#endif
//#if MC >= 12001 && MC < 260102
                drawContext.drawString(
//#elseif MC >= 260200
                //$$ drawContext.text(
//#endif
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260200 || MC == 260300 || MC == 260400
                        this.font, shown, searchFieldX + 3, searchFieldY + 3, 0xFFFFFFFF, false);
//#elseif MC == 260102
                            //$$ this.font
                                            //$$ .substrByWidth(
                                                    //$$ Component.literal(txt),
                                                    //$$ availW - this.font.width("…"))
                                            //$$ .getString()
                                    //$$ + "…";
                //$$ }
                //$$ ctx.drawString(this.font, shown, searchFieldX + 3, searchFieldY + 3, 0xFFFFFFFF);
//#endif
                if (searchField.isFocused() && System.currentTimeMillis() % 1000 < 500) {
                    int cp = Math.min(searchField.getCursorPosition(), txt.length());
                    String bc = txt.substring(0, cp);
                    int cx = searchFieldX + 3 + this.font.width(bc);
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260200 || MC == 260300 || MC == 260400
                    drawContext.fill(
//#elseif MC < 12001
                    //$$ GuiComponent.fill(
                            //$$ matrices,
//#else
                    //$$ ctx.fill(
//#endif
                            cx,
                            searchFieldY + 2,
                            cx + 1,
                            searchFieldY + SEARCH_FIELD_H - 2,
                            0xFFFFFFFF);
                }
            }

//#if MC >= 12101
            // 匹配信息 + 上下导航按钮（↑=上一个匹配项，↓=下一个匹配项）
//#endif
            int total = searchMatches.size();
            String info =
//#if MC >= 12101
                    total > 0 ? "共" + total + "个匹配项," + (searchIndex + 1) + "/" + total : "共0个匹配项";
//#else
                    //$$ total > 0
                            //$$ ? "\u5171"
                                    //$$ + total
                                    //$$ + "\u4e2a\u5339\u914d\u9879,"
                                    //$$ + (searchIndex + 1)
                                    //$$ + "/"
                                    //$$ + total
                            //$$ : "\u51710\u4e2a\u5339\u914d\u9879";
//#endif
            int infoW = this.font.width(info);
//#if MC >= 12101 && MC < 260200
            // 信息行以 searchNavX 为起点（图标靠右时整体左移，保证不越出屏幕）
//#elseif MC < 12001
            //$$ this.font.draw(matrices, info, searchNavX, searchNavY + 4, 0xFFFFFFFF);
//#endif
//#if MC >= 12001 && MC < 260102
            drawContext.drawString(this.font, info, searchNavX, searchNavY + 4, 0xFFFFFFFF, false);
//#elseif MC == 260102
            //$$ ctx.drawString(this.font, info, searchNavX, searchNavY + 4, 0xFFFFFFFF);
//#elseif MC >= 260200
            //$$ // 信息行以 searchNavX 为起点，与输入框最左侧严格对齐
            //$$ drawContext.text(this.font, info, searchNavX, searchNavY + 4, 0xFFFFFFFF, false);
//#endif

            if (total > 0) {
                searchUpBtnX = searchNavX + infoW + 8;
                searchDownBtnX = searchUpBtnX + SEARCH_NAV_BTN_SIZE + 4;
                // ↑↓按钮超出屏幕右缘时换行到信息行下方（第三排），左对齐信息行，避免按钮被截断出屏
                if (searchDownBtnX + SEARCH_NAV_BTN_SIZE + 2 > this.width - 2) {
                    searchUpBtnX = searchNavX;
                    searchDownBtnX = searchUpBtnX + SEARCH_NAV_BTN_SIZE + 4;
                    searchBtnY = searchNavY + 15;
                } else {
                    searchBtnY = searchNavY;
                }
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260200 || MC == 260300 || MC == 260400
                drawSearchNavButton(drawContext, searchUpBtnX, searchBtnY, "↑", mouseX, mouseY);
                drawSearchNavButton(drawContext, searchDownBtnX, searchBtnY, "↓", mouseX, mouseY);
//#elseif MC < 12001
                //$$ drawSearchNavButton(matrices, searchUpBtnX, searchBtnY, "\u2191", mouseX, mouseY);
                //$$ drawSearchNavButton(matrices, searchDownBtnX, searchBtnY, "\u2193", mouseX, mouseY);
//#elseif MC == 12001
                //$$ drawSearchNavButton(
                        //$$ drawContext, searchUpBtnX, searchBtnY, "\u2191", mouseX, mouseY);
                //$$ drawSearchNavButton(
                        //$$ drawContext, searchDownBtnX, searchBtnY, "\u2193", mouseX, mouseY);
//#else
                //$$ drawSearchNavButton(ctx, searchUpBtnX, searchBtnY, "↑", mouseX, mouseY);
                //$$ drawSearchNavButton(ctx, searchDownBtnX, searchBtnY, "↓", mouseX, mouseY);
//#endif
            }
        }

        if (this.treeZoomEnabled) {
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260200 || MC == 260300 || MC == 260400
            drawZoomBar(drawContext, mouseX, mouseY);
//#elseif MC < 12001
            //$$ drawZoomBar(matrices, mouseX, mouseY);
//#else
            //$$ drawZoomBar(ctx, mouseX, mouseY);
//#endif
        }

//#if MC >= 12101
        // 右下角斜体提示：界面可用鼠标拖动
//#endif
        String dragHint = I18n.tr("litematlist.raw_materials.drag_hint");
        int hintW = this.font.width(dragHint);
//#if MC < 12001
        //$$ this.font.draw(
                //$$ matrices,
//#endif
//#if MC >= 12001 && MC < 260102
        drawContext.drawString(
//#elseif MC == 11701
                //$$ new TextComponent(dragHint).withStyle(s -> s.withItalic(true)),
//#elseif MC == 260102
        //$$ ctx.drawString(
//#elseif MC >= 260200
        //$$ drawContext.text(
//#endif
//#if MC >= 12001
                this.font,
//#endif
//#if MC >= 11904 && MC < 260102
                Component.literal(dragHint).withStyle(s -> s.withItalic(true)),
//#elseif MC == 260102
                //$$ Component.literal(dragHint).withStyle(style -> style.withItalic(true)),
//#elseif MC >= 260200
                //$$ Component.literal(dragHint),
//#endif
                this.width - hintW - 10,
                this.height - 18,
//#if MC == 11701 || MC == 11904 || MC == 260102
                //$$ 0x60FFFFFF);
//$$
//#endif
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260200 || MC == 260300 || MC == 260400
                0x60FFFFFF,
                false);

        renderScrollbars(drawContext, mouseX, mouseY);
//#elseif MC < 12001
        //$$ renderScrollbars(matrices, mouseX, mouseY);
//#else
        //$$ renderScrollbars(ctx, mouseX, mouseY);
//#endif

        int[] counts = countNodes();
        String stats = I18n.tr("litematlist.raw_materials.stats", counts[0], counts[1]);
//#if MC >= 12001 && MC < 260102
        drawContext.drawString(this.font, stats, 10, this.height - 21, 0x80FFFFFF);
//#elseif MC < 12001
        //$$ this.font.drawShadow(matrices, stats, 10, this.height - 21, 0x80FFFFFF);
//#elseif MC == 260102
        //$$ ctx.drawString(this.font, stats, 10, this.height - 21, 0x80FFFFFF);
//#else
        //$$ drawContext.text(this.font, stats, 10, this.height - 21, 0x80FFFFFF);
//#endif
//#if MC >= 260102
    //$$ }
//$$
    //$$ private void renderNodeTree(
//#endif
//#if MC == 260102
            //$$ GuiContext ctx, NodeLayout layout, int mouseX, int mouseY, int treeAreaBottom) {
//#elseif MC >= 260200
            //$$ GuiGraphicsExtractor drawContext,
            //$$ NodeLayout layout,
            //$$ int mouseX,
            //$$ int mouseY,
            //$$ int treeAreaBottom) {
        //$$ // Using gfx directly
//#endif
//#if MC >= 260102
        //$$ int screenX = layout.x - (int) scrollX;
        //$$ int nodeCenterY = layout.y - (int) scrollY;
        //$$ int screenY = nodeCenterY - NODE_HEIGHT / 2;
//$$
        //$$ if (screenX + NODE_WIDTH < 0
                //$$ || screenX > cullRightW()
                //$$ || screenY + NODE_HEIGHT < cullTopW()
                //$$ || screenY > treeAreaBottom) {
            //$$ if (!layout.collapsed) {
                //$$ for (NodeLayout child : layout.children) {
//#endif
//#if MC == 260102
                    //$$ renderNodeTree(ctx, child, mouseX, mouseY, treeAreaBottom);
//#elseif MC >= 260200
                    //$$ renderNodeTree(drawContext, child, mouseX, mouseY, treeAreaBottom);
//#endif
//#if MC >= 260102
                //$$ }
            //$$ }
            //$$ return;
        //$$ }
//$$
        //$$ boolean isHovered =
                //$$ mouseX >= screenX
                        //$$ && mouseX < screenX + NODE_WIDTH
                        //$$ && mouseY >= screenY
                        //$$ && mouseY < screenY + NODE_HEIGHT;
        //$$ boolean isSearchMatch = (layout == this.currentSearchMatch);
        //$$ int bgColor = isSearchMatch ? 0x90B8860B : (isHovered ? 0xB0404040 : 0x80000000);
        //$$ if (isHovered) {
            //$$ hoveredNode = layout;
        //$$ }
//$$
        //$$ boolean isLeaf = layout.node.isLeaf();
        //$$ int borderColor = isSearchMatch ? 0xFFB8860B : (isLeaf ? 0xFF558855 : 0xFF5588AA);
        //$$ if (layout.collapsed && !isSearchMatch) borderColor = 0xFFCC8844;
//$$
//#endif
//#if MC == 260102
        //$$ ctx.fill(screenX, screenY, screenX + NODE_WIDTH, screenY + NODE_HEIGHT, bgColor);
        //$$ ctx.fill(screenX, screenY, screenX + 3, screenY + NODE_HEIGHT, borderColor);
//#elseif MC >= 260200
        //$$ drawContext.fill(screenX, screenY, screenX + NODE_WIDTH, screenY + NODE_HEIGHT, bgColor);
        //$$ drawContext.fill(screenX, screenY, screenX + 3, screenY + NODE_HEIGHT, borderColor);
//#endif
//#if MC >= 260102
//$$
        //$$ var item = layout.node.getItem();
        //$$ ItemStack renderStack =
                //$$ layout.node.exactStack != null
                        //$$ ? layout.node.exactStack
                        //$$ : (item != null ? new ItemStack(item) : ItemStack.EMPTY);
        //$$ if (!renderStack.isEmpty()) {
//#endif
//#if MC == 260102
            //$$ ctx.fakeItem(renderStack, screenX + 6, screenY + 2);
//#elseif MC >= 260200
            //$$ drawContext.item(renderStack, screenX + 6, screenY + 2);
//#endif
//#if MC >= 260102
        //$$ }
//$$
        //$$ String fullName = layout.node.itemId;
        //$$ if (layout.node.exactStack != null) {
            //$$ fullName = layout.node.exactStack.getHoverName().getString();
        //$$ } else if (item != null) {
//#endif
//#if MC == 260102
            //$$ fullName = item.getName(new ItemStack(item)).getString();
//#elseif MC >= 260200
            //$$ fullName = new ItemStack(item).getHoverName().getString();
//#endif
//#if MC >= 260102
        //$$ }
//$$
        //$$ // 数量紧挨名称，折叠图标在最右边；通配物品显示齿轮替换图标
        //$$ String countStr = "x" + layout.node.count;
        //$$ int countW = this.font.width(countStr);
//$$
        //$$ boolean isWildcard = layout.node.wildcardSubMaterial;
        //$$ int expandIconX = 0;
        //$$ int gearIconX = 0;
        //$$ int nameEndX = screenX + NODE_WIDTH - 6;
//$$
        //$$ if (!layout.node.isLeaf()) {
            //$$ expandIconX = screenX + NODE_WIDTH - EXPAND_ICON_SIZE - 4;
            //$$ nameEndX = expandIconX - 4;
        //$$ }
//$$
        //$$ if (isWildcard) {
            //$$ if (expandIconX > 0) {
                //$$ gearIconX = expandIconX - GEAR_ICON_SIZE - 2;
                //$$ nameEndX = gearIconX - 4;
            //$$ } else {
                //$$ gearIconX = screenX + NODE_WIDTH - GEAR_ICON_SIZE - 4;
                //$$ nameEndX = gearIconX - 4;
            //$$ }
        //$$ }
//$$
        //$$ int nameStartX = screenX + 26;
        //$$ int maxAvailWidth = nameEndX - nameStartX - countW - 4;
//#endif
//#if MC == 260102
        //$$ String displayName =
                //$$ this.font.substrByWidth(Component.literal(fullName), maxAvailWidth).getString();
//#elseif MC >= 260200
        //$$ String displayName = this.font.plainSubstrByWidth(fullName, maxAvailWidth);
//#endif
//#if MC >= 260102
        //$$ if (displayName.length() < fullName.length()) {
            //$$ String withEllipsis =
//#endif
//#if MC == 260102
                    //$$ this.font
                            //$$ .substrByWidth(
                                    //$$ Component.literal(fullName),
                                    //$$ maxAvailWidth - this.font.width("…"))
                            //$$ .getString();
//#elseif MC >= 260200
                    //$$ this.font.plainSubstrByWidth(fullName, maxAvailWidth - this.font.width("…"));
//#endif
//#if MC >= 260102
            //$$ displayName = withEllipsis + "…";
        //$$ }
        //$$ int displayNameW = this.font.width(displayName);
//$$
        //$$ int countX = nameStartX + displayNameW + 4;
//#endif
//#if MC == 260102
        //$$ ctx.drawString(this.font, displayName, nameStartX, screenY + 5, 0xFFFFFFFF);
        //$$ ctx.drawString(this.font, countStr, countX, screenY + 5, 0xFFAAAAAA);
//#elseif MC >= 260200
        //$$ drawContext.text(this.font, displayName, nameStartX, screenY + 5, 0xFFFFFFFF);
        //$$ drawContext.text(this.font, countStr, countX, screenY + 5, 0xFFAAAAAA);
//#endif
//#if MC >= 260102
//$$
        //$$ if (isWildcard && gearIconX > 0) {
            //$$ int gearY = screenY + (NODE_HEIGHT - GEAR_ICON_SIZE) / 2;
            //$$ boolean gearHovered =
                    //$$ mouseX >= gearIconX
                            //$$ && mouseX < gearIconX + GEAR_ICON_SIZE
                            //$$ && mouseY >= gearY
                            //$$ && mouseY < gearY + GEAR_ICON_SIZE;
//#endif
//#if MC == 260102
            //$$ drawIconTexture(ctx, GEAR_ICON, gearIconX, gearY, GEAR_ICON_SIZE);
//#elseif MC >= 260200
            //$$ drawIconTexture(drawContext, GEAR_ICON, gearIconX, gearY, GEAR_ICON_SIZE);
//#endif
//#if MC >= 260102
        //$$ }
//$$
        //$$ if (!layout.node.isLeaf()) {
            //$$ int iconY = screenY + (NODE_HEIGHT - EXPAND_ICON_SIZE) / 2;
            //$$ boolean iconHovered =
                    //$$ mouseX >= expandIconX
                            //$$ && mouseX < expandIconX + EXPAND_ICON_SIZE
                            //$$ && mouseY >= iconY
                            //$$ && mouseY < iconY + EXPAND_ICON_SIZE;
            //$$ Identifier icon;
            //$$ if (layout.collapsed) {
                //$$ icon = iconHovered ? EXPAND_HOVERED : EXPAND_NORMAL;
            //$$ } else {
                //$$ icon = iconHovered ? COLLAPSE_HOVERED : COLLAPSE_NORMAL;
            //$$ }
//#endif
//#if MC == 260102
            //$$ drawIconTexture(ctx, icon, expandIconX, iconY, EXPAND_ICON_SIZE);
//#elseif MC >= 260200
            //$$ drawIconTexture(drawContext, icon, expandIconX, iconY, EXPAND_ICON_SIZE);
//#endif
//#if MC >= 260102
        //$$ }
//$$
        //$$ // 悬停提示：名称上显示完整ID，数量上显示换算量级
        //$$ if (item != null) {
            //$$ boolean nameHovered =
                    //$$ mouseX >= nameStartX
                            //$$ && mouseX < nameStartX + displayNameW
                            //$$ && mouseY >= screenY
                            //$$ && mouseY < screenY + NODE_HEIGHT;
            //$$ boolean countHovered =
                    //$$ mouseX >= countX
                            //$$ && mouseX < countX + countW
                            //$$ && mouseY >= screenY
                            //$$ && mouseY < screenY + NODE_HEIGHT;
            //$$ if (nameHovered) {
//#endif
//#if MC >= 260102 && MC < 260300
                //$$ String tip = fullName + " (" + layout.node.itemId + ")";
//#endif
//#if MC == 260102
                //$$ drawTooltipFixed(ctx, Component.literal(tip));
//#elseif MC == 260200
                //$$ drawTooltipFixed(Component.literal(tip));
//#elseif MC >= 260300
                //$$ drawTooltipFixed(Component.literal(fullName + " (" + layout.node.itemId + ")"));
//#endif
//#if MC >= 260102
            //$$ } else if (countHovered) {
                //$$ // 换算量级：与 MaterialDetailScreen 格式一致
                //$$ int count = layout.node.count;
                //$$ int shulker = count / 1728;
                //$$ int remainder = count % 1728;
                //$$ int stacks = remainder / 64;
                //$$ int items = remainder % 64;
                //$$ double shulkerFloat = (double) count / 1728.0;
                //$$ String tip =
                        //$$ String.format(
                                //$$ "%d = %d×1728 + %d×64 + %d  |  %d×64+%d  |  %.2f 潜影盒",
                                //$$ count,
                                //$$ shulker,
                                //$$ stacks,
                                //$$ items,
                                //$$ shulker * 27 + stacks,
                                //$$ items,
                                //$$ shulkerFloat);
//#endif
//#if MC == 260102
                //$$ drawTooltipFixed(ctx, Component.literal(tip));
//#elseif MC >= 260200
                //$$ drawTooltipFixed(Component.literal(tip));
//#endif
//#if MC >= 260102
            //$$ } else if (isHovered) {
//$$
//#endif
//#if MC >= 260102 && MC < 260300
                //$$ String tip = fullName + " (" + layout.node.itemId + ")";
//#endif
//#if MC == 260102
                //$$ drawTooltipFixed(ctx, Component.literal(tip));
//#elseif MC == 260200
                //$$ drawTooltipFixed(Component.literal(tip));
//#elseif MC >= 260300
                //$$ drawTooltipFixed(Component.literal(fullName + " (" + layout.node.itemId + ")"));
//#endif
//#if MC >= 260102
            //$$ }
        //$$ }
//$$
        //$$ if (!layout.collapsed) {
            //$$ for (NodeLayout child : layout.children) {
//#endif
//#if MC == 260102
                //$$ renderNodeTree(ctx, child, mouseX, mouseY, treeAreaBottom);
            //$$ }
        //$$ }
//#elseif MC >= 260200
                //$$ renderNodeTree(drawContext, child, mouseX, mouseY, treeAreaBottom);
            //$$ }
        //$$ }
//#endif
//#if MC >= 260300
    //$$ }
//$$
    //$$ /**
     //$$ * 缩放渲染中以屏幕坐标绘制不随缩放放大的节点悬浮提示。
     //$$ * 26.3 无原生 tooltip API：此处先记录待绘文本，待缩放矩阵还原后再由 drawTooltipBox 手绘。
     //$$ */
    //$$ private void drawTooltipFixed(Component text) {
        //$$ pendingNodeTooltip = text.getString();
//#endif
//#if MC >= 260200
    //$$ }
//$$
    //$$ /** 绘制简易悬停提示框（26.x 无原生 tooltip API，统一手绘黑框+白字） */
    //$$ private void drawTooltipBox(
            //$$ GuiGraphicsExtractor drawContext, String tip, int mouseX, int mouseY) {
        //$$ int tipW = this.font.width(tip) + 8;
        //$$ int tipH = 16;
        //$$ int tipX = mouseX + 12;
        //$$ int tipY = mouseY - 20;
        //$$ if (tipX + tipW > this.width) tipX = this.width - tipW - 4;
        //$$ if (tipY < 4) tipY = mouseY + 16;
        //$$ drawContext.fill(tipX, tipY, tipX + tipW, tipY + tipH, 0xCC000000);
        //$$ drawContext.fill(tipX + 1, tipY + 1, tipX + tipW - 1, tipY + tipH - 1, 0xCC333333);
        //$$ drawContext.text(this.font, tip, tipX + 4, tipY + 4, 0xFFFFFFFF);
//#endif
//#if MC >= 260102
    //$$ }
//$$
    //$$ /** 渲染独立纹理图标（26.x：blitSprite 依赖图集注册，自定义纹理需用 bindTexture+blit，注意blit参数为角点坐标） */
//#endif
//#if MC == 260102
    //$$ private void drawIconTexture(GuiContext ctx, Identifier textureId, int x, int y, int size) {
        //$$ Pair<GpuTextureView, GpuSampler> pair = ctx.bindTexture(textureId);
//#elseif MC >= 260200
    //$$ private void drawIconTexture(
            //$$ GuiGraphicsExtractor drawContext, Identifier textureId, int x, int y, int size) {
        //$$ Pair<GpuTextureView, GpuSampler> pair =
                //$$ GuiContext.fromGuiGraphics(drawContext).bindTexture(textureId);
//#endif
//#if MC >= 260102
        //$$ if (pair != null && pair.getLeft() != null) {
//#endif
//#if MC == 260102
            //$$ ctx.blit(
//#elseif MC >= 260200
            //$$ drawContext.blit(
//#endif
//#if MC >= 260102
                    //$$ pair.getLeft(),
                    //$$ pair.getRight(),
                    //$$ x,
                    //$$ y,
                    //$$ x + size,
                    //$$ y + size,
                    //$$ 0.0f,
                    //$$ 1.0f,
                    //$$ 0.0f,
                    //$$ 1.0f);
        //$$ }
    //$$ }
//$$
//#endif
//#if MC == 260102
    //$$ private void renderConnectors(GuiContext ctx, NodeLayout layout, int mouseX, int mouseY) {
//#elseif MC >= 260200
    //$$ private void renderConnectors(
            //$$ GuiGraphicsExtractor drawContext, NodeLayout layout, int mouseX, int mouseY) {
//#endif
//#if MC >= 260102
        //$$ if (layout.collapsed || layout.children.isEmpty()) return;
//$$
        //$$ int parentRightX = layout.x - (int) scrollX + NODE_WIDTH;
        //$$ int parentCenterY = layout.y - (int) scrollY;
        //$$ int treeAreaBottom = cullBottomW();
//$$
        //$$ // 父节点超出可视区域则不渲染连线
        //$$ if (parentRightX + COLUMN_SPACING < 0
                //$$ || parentRightX > cullRightW()
                //$$ || parentCenterY < cullTopW()
                //$$ || parentCenterY > treeAreaBottom) {
//$$
            //$$ for (NodeLayout child : layout.children) {
//#endif
//#if MC == 260102
                //$$ renderConnectors(ctx, child, mouseX, mouseY);
//#elseif MC >= 260200
                //$$ renderConnectors(drawContext, child, mouseX, mouseY);
//#endif
//#if MC >= 260102
            //$$ }
            //$$ return;
        //$$ }
//$$
        //$$ List<NodeLayout> visibleChildren = new ArrayList<>();
        //$$ int minChildY = Integer.MAX_VALUE;
        //$$ int maxChildY = Integer.MIN_VALUE;
//$$
        //$$ for (NodeLayout child : layout.children) {
            //$$ int childLeftX = child.x - (int) scrollX;
            //$$ int childCenterY = child.y - (int) scrollY;
            //$$ if (childLeftX > cullRightW()
                    //$$ || childLeftX + NODE_WIDTH < 0
                    //$$ || childCenterY < cullTopW()
                    //$$ || childCenterY > treeAreaBottom) {
                //$$ continue;
            //$$ }
            //$$ visibleChildren.add(child);
            //$$ if (childCenterY < minChildY) minChildY = childCenterY;
            //$$ if (childCenterY > maxChildY) maxChildY = childCenterY;
        //$$ }
//$$
        //$$ if (visibleChildren.isEmpty()) {
            //$$ for (NodeLayout child : layout.children) {
//#endif
//#if MC == 260102
                //$$ renderConnectors(ctx, child, mouseX, mouseY);
//#elseif MC >= 260200
                //$$ renderConnectors(drawContext, child, mouseX, mouseY);
//#endif
//#if MC >= 260102
            //$$ }
            //$$ return;
        //$$ }
//$$
        //$$ int midX = parentRightX + COLUMN_SPACING / 2;
//$$
//#endif
//#if MC == 260102
        //$$ drawHLine(ctx, parentRightX, midX, parentCenterY, 0x60FFFFFF);
//#elseif MC >= 260200
        //$$ drawHLine(drawContext, parentRightX, midX, parentCenterY, 0x60FFFFFF);
//#endif
//#if MC >= 260102
//$$
        //$$ String recipeType = layout.node.recipeType;
        //$$ if (recipeType != null && !recipeType.isEmpty() && !"base".equals(recipeType)) {
            //$$ int iconX = (parentRightX + midX) / 2 - RECIPE_ICON_SIZE / 2;
            //$$ int iconY = parentCenterY - RECIPE_ICON_SIZE / 2;
//$$
            //$$ // 裁剪检查（使用已定义的treeAreaBottom）
            //$$ if (iconX + RECIPE_ICON_SIZE >= 0
                    //$$ && iconX <= cullRightW()
                    //$$ && iconY + RECIPE_ICON_SIZE >= cullTopW()
                    //$$ && iconY <= treeAreaBottom) {
                //$$ ItemStack stationItem = getRecipeStationItem(recipeType);
                //$$ if (stationItem != null) {
//#endif
//#if MC == 260102
                    //$$ ctx.fakeItem(stationItem, iconX, iconY);
//#elseif MC >= 260200
                    //$$ drawContext.item(stationItem, iconX, iconY);
//#endif
//#if MC >= 260102
                //$$ }
//$$
                //$$ if (mouseX >= iconX
                        //$$ && mouseX < iconX + RECIPE_ICON_SIZE
                        //$$ && mouseY >= iconY
                        //$$ && mouseY < iconY + RECIPE_ICON_SIZE) {
                    //$$ hoveredRecipeNode = layout;
                //$$ }
            //$$ }
        //$$ }
//$$
        //$$ if (visibleChildren.size() == 1) {
            //$$ // 只有一个子节点时，直接画L形线
            //$$ NodeLayout child = visibleChildren.get(0);
            //$$ int childCenterY = child.y - (int) scrollY;
//#endif
//#if MC == 260102
            //$$ drawVLine(ctx, midX, parentCenterY, childCenterY, 0x60FFFFFF);
//#elseif MC >= 260200
            //$$ drawVLine(drawContext, midX, parentCenterY, childCenterY, 0x60FFFFFF);
//#endif
//#if MC >= 260102
            //$$ int childLeftX = child.x - (int) scrollX;
//#endif
//#if MC == 260102
            //$$ drawHLine(ctx, midX, childLeftX, childCenterY, 0x60FFFFFF);
//#elseif MC >= 260200
            //$$ drawHLine(drawContext, midX, childLeftX, childCenterY, 0x60FFFFFF);
//#endif
//#if MC >= 260102
        //$$ } else {
            //$$ // 多个子节点：从最上到最下画竖线，然后分别画水平线连到每个子节点
//#endif
//#if MC == 260102
            //$$ drawVLine(ctx, midX, minChildY, maxChildY, 0x60FFFFFF);
//#elseif MC >= 260200
            //$$ drawVLine(drawContext, midX, minChildY, maxChildY, 0x60FFFFFF);
//#endif
//#if MC >= 260102
//$$
            //$$ for (NodeLayout child : visibleChildren) {
                //$$ int childLeftX = child.x - (int) scrollX;
                //$$ int childCenterY = child.y - (int) scrollY;
//$$
//#endif
//#if MC == 260102
                //$$ drawHLine(ctx, midX, childLeftX, childCenterY, 0x60FFFFFF);
//#elseif MC >= 260200
                //$$ drawHLine(drawContext, midX, childLeftX, childCenterY, 0x60FFFFFF);
//#endif
//#if MC >= 260102
            //$$ }
        //$$ }
//$$
        //$$ for (NodeLayout child : layout.children) {
//#endif
//#if MC == 260102
            //$$ renderConnectors(ctx, child, mouseX, mouseY);
        //$$ }
    //$$ }
//$$
    //$$ private void drawHLine(GuiGraphicsExtractor ctx, int x1, int x2, int y, int color) {
//#elseif MC >= 260200
            //$$ renderConnectors(drawContext, child, mouseX, mouseY);
        //$$ }
    //$$ }
//$$
    //$$ private void drawHLine(GuiGraphicsExtractor drawContext, int x1, int x2, int y, int color) {
//#endif
//#if MC >= 260102
        //$$ if (x1 > x2) {
            //$$ int t = x1;
            //$$ x1 = x2;
            //$$ x2 = t;
        //$$ }
        //$$ int treeAreaTop = cullTopW();
        //$$ int treeAreaBottom = cullBottomW();
        //$$ int treeAreaRight = cullRightW();
        //$$ if (y < treeAreaTop || y > treeAreaBottom) return;
        //$$ if (x2 < 0 || x1 > treeAreaRight) return;
        //$$ x1 = Math.max(x1, 0);
        //$$ x2 = Math.min(x2, treeAreaRight);
//#endif
//#if MC == 260102
        //$$ if (x1 <= x2) ctx.fill(x1, y, x2 + 1, y + 1, color);
    //$$ }
//$$
    //$$ private void drawVLine(GuiGraphicsExtractor ctx, int x, int y1, int y2, int color) {
//#elseif MC >= 260200
        //$$ if (x1 <= x2) drawContext.fill(x1, y, x2 + 1, y + 1, color);
    //$$ }
//$$
    //$$ private void drawVLine(GuiGraphicsExtractor drawContext, int x, int y1, int y2, int color) {
//#endif
//#if MC >= 260102
        //$$ if (y1 > y2) {
            //$$ int t = y1;
            //$$ y1 = y2;
            //$$ y2 = t;
        //$$ }
        //$$ int treeAreaTop = cullTopW();
        //$$ int treeAreaBottom = cullBottomW();
        //$$ int treeAreaRight = cullRightW();
        //$$ if (x < 0 || x > treeAreaRight) return;
        //$$ if (y2 < treeAreaTop || y1 > treeAreaBottom) return;
        //$$ y1 = Math.max(y1, treeAreaTop);
        //$$ y2 = Math.min(y2, treeAreaBottom);
//#endif
//#if MC == 260102
        //$$ if (y1 <= y2) ctx.fill(x, y1, x + 1, y2 + 1, color);
//#elseif MC >= 260200
        //$$ if (y1 <= y2) drawContext.fill(x, y1, x + 1, y2 + 1, color);
//#endif
    }

//#if MC >= 12101
    /** 计算搜索控件的当前布局：输入框位置（右侧优先、放不下转图标下方）、信息行位置 */
    private void computeSearchLayout() {
        // 首次布局：图标默认定位到屏幕右侧（贴近滚动条但不遮挡）
        if (searchIconX < 0) {
            searchIconX = Math.max(2, this.width - SCROLLBAR_THICKNESS - 4 - SEARCH_ICON_SIZE);
        }
        // 输入框默认在放大镜右侧；右侧展开会超出屏幕时改放图标下方
        if (searchIconX + SEARCH_ICON_SIZE + 6 + SEARCH_FIELD_W + 2 <= this.width - 2) {
            searchFieldX = searchIconX + SEARCH_ICON_SIZE + 6;
            searchFieldY = searchIconY + (SEARCH_ICON_SIZE - SEARCH_FIELD_H) / 2;
        } else {
            // 图标下方展开：输入框同样不能越出屏幕左右边界
//#endif
//#if MC >= 12101 && MC < 260400
            searchFieldX = Mth.clamp(searchIconX, 0, Math.max(0, this.width - SEARCH_FIELD_W - 2));
//#elseif MC == 260400
            //$$ searchFieldX = clampValue(searchIconX, 0, Math.max(0, this.width - SEARCH_FIELD_W - 2));
//#endif
//#if MC >= 12101
            searchFieldY = searchIconY + SEARCH_ICON_SIZE + 4;
        }
        searchNavY =
                Math.max(searchIconY + SEARCH_ICON_SIZE + 4, searchFieldY + SEARCH_FIELD_H + 4);
//#endif
//#if MC >= 12101 && MC < 260200
        // 信息行与输入框最左侧严格对齐（右缘超出屏幕时允许越界显示，跟随输入框移动）
//#elseif MC >= 260200
        //$$ // 信息行与输入框最左侧严格对齐（与"共x个匹配项"左缘）
//#endif
//#if MC >= 12101
        searchNavX = searchFieldX;
    }

//#endif
//#if MC >= 12101 && MC < 260102
    /** 拖动时约束搜索图标位置：只按图标自身体积计算，左右不超出屏幕（且不遮右侧滚动条），上下不越过滚动条的高度范围 */
//#elseif MC >= 260102
    //$$ /** 拖动时约束搜索图标位置：左右不超出屏幕（且不遮右侧滚动条），上下不越过滚动条的高度范围 */
//#endif
//#if MC >= 12101
    private void clampSearchPosition() {
        int minX = 2;
        int maxX = this.width - SCROLLBAR_THICKNESS - 4 - SEARCH_ICON_SIZE;
//#endif
//#if MC >= 12101 && MC < 260400
        searchIconX = Mth.clamp(searchIconX, minX, Math.max(minX, maxX));
//#elseif MC == 260400
        //$$ searchIconX = clampValue(searchIconX, minX, Math.max(minX, maxX));
//#endif
//#if MC >= 12101
        int minY = CONTROLS_BOTTOM;
        int maxY = (this.height - TREE_BOTTOM_OFFSET) - SEARCH_ICON_SIZE;
//#endif
//#if MC >= 12101 && MC < 260400
        searchIconY = Mth.clamp(searchIconY, minY, Math.max(minY, maxY));
//#elseif MC == 260400
        //$$ searchIconY = clampValue(searchIconY, minY, Math.max(minY, maxY));
//#endif
//#if MC >= 12101
        computeSearchLayout();
    }

    /** 当前生效的缩放倍率（100% 为原大小） */
    private float currentZoomScale() {
        return this.treeZoomEnabled ? treeZoomPercent / 100.0F : 1.0F;
    }

    /** 当前持久化的缩放百分比（供 MaterialDetailScreen 写 persistence.json 用） */
    public static int getTreeZoomPercent() {
        return treeZoomPercent;
    }

    /** 从持久化数据恢复缩放百分比，并归一化到合法档位 */
    public static void setTreeZoomPercent(int percent) {
        int clamped = Math.max(ZOOM_MIN_PERCENT, Math.min(ZOOM_MAX_PERCENT, percent));
        int steps = (clamped - ZOOM_MIN_PERCENT + ZOOM_STEP_PERCENT / 2) / ZOOM_STEP_PERCENT;
        treeZoomPercent = Math.min(ZOOM_MAX_PERCENT, ZOOM_MIN_PERCENT + steps * ZOOM_STEP_PERCENT);
    }

    /** 重置为默认档位（切换世界时调用，随后由新世界持久化数据覆盖） */
    static void clearWorldState() {
        COLLAPSED_PATHS.clear();
        SYNC_COLLAPSED_ITEM_IDS.clear();
        resetTreeZoomPercent();
    }

    public static void resetTreeZoomPercent() {
        treeZoomPercent = ZOOM_DEFAULT_PERCENT;
    }

    /** 可视区域右边界（世界坐标；缩放时按比例缩小可视范围） */
    private int cullRightW() {
        float zs = currentZoomScale();
        return zs != 1.0F ? (int) (this.width / zs) : this.width;
    }

//#endif
//#if MC >= 12101 && MC < 260102
    /** 可视区域上边界（世界坐标；缩放矩阵已含平移锚点补偿，上边界恒等于控件区下沿） */
//#endif
//#if MC >= 12101
    private int cullTopW() {
        return CONTROLS_BOTTOM;
    }

//#endif
//#if MC >= 12101 && MC < 260102
    /** 可视区域下边界（世界坐标；扣除缩放矩阵的平移补偿后再按比例换算） */
//#endif
//#if MC >= 12101
    private int cullBottomW() {
        float zs = currentZoomScale();
        int bottom = this.height - TREE_BOTTOM_OFFSET;
        return zs != 1.0F
                ? Math.max(cullTopW() + 1, (int) ((bottom - CONTROLS_BOTTOM * (1.0F - zs)) / zs))
                : bottom;
    }

    /** 重算最大滚动距离（随缩放档位变化），并把当前滚动值夹回合法区间 */
    private void updateMaxScroll() {
        float zs = currentZoomScale();
        if (this.treeZoomEnabled) {
            // 缩放状态开启：树可在屏幕内整体平移，但左右两侧均不能被拖出屏幕。
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260200 || MC == 260300 || MC == 260400
            // 内容世界范围 [0, totalTreeWidth]，渲染时在此基础上再加 TREE_LEFT_MARGIN。
//#endif
//#if MC >= 12101
            int viewW = Math.max(1, (int) (this.width / zs));
            double a = TREE_LEFT_MARGIN + totalTreeWidth - viewW;
            double b = TREE_LEFT_MARGIN;
            minScrollX = Math.min(a, b); // 树整体小于视口（缩小档位）时 a<b：负值下限允许整体平移
            maxScrollX = Math.max(a, b);
        } else {
            int visibleWidth = Math.max(1, (int) ((this.width - TREE_LEFT_MARGIN) / zs));
            minScrollX = 0;
            maxScrollX = Math.max(0, totalTreeWidth - visibleWidth);
        }
        int visibleHeight =
                Math.max(1, (int) ((this.height - CONTROLS_BOTTOM - TREE_BOTTOM_OFFSET) / zs));
        maxScrollY = Math.max(0, totalTreeHeight - visibleHeight);
//#endif
//#if MC >= 12101 && MC < 260400
        scrollX = Mth.clamp(scrollX, minScrollX, maxScrollX);
        scrollY = Mth.clamp(scrollY, 0, maxScrollY);
//#endif
//#if MC >= 12101 && MC < 260300
    }

//#endif
//#if MC >= 12101 && MC < 260200
    /** 缩放渲染中以屏幕坐标绘制不随缩放放大的节点悬浮提示 */
//#endif
//#if MC >= 12101 && MC < 260102
    private void drawTooltipFixed(GuiGraphics ctx, Component text) {
        float zs = currentZoomScale();
        if (zs != 1.0F) {
//#endif
//#if MC >= 12108 && MC < 260102
            ctx.pose().pushMatrix();
            ctx.pose().translate(0.0F, -CONTROLS_BOTTOM * (1.0F - zs) / zs);
            ctx.pose().scale(1.0F / zs, 1.0F / zs);
            ctx.setTooltipForNextFrame(this.font, text, frameScreenMouseX, frameScreenMouseY);
            ctx.pose().popMatrix();
        } else {
            ctx.setTooltipForNextFrame(this.font, text, frameScreenMouseX, frameScreenMouseY);
//#elseif MC >= 12101 && MC < 12108
            //$$ ctx.pose().pushPose();
            //$$ ctx.pose().translate(0.0F, -CONTROLS_BOTTOM * (1.0F - zs) / zs, 0.0f);
            //$$ ctx.pose().scale(1.0F / zs, 1.0F / zs, 1.0f);
            //$$ ctx.renderTooltip(this.font, text, frameScreenMouseX, frameScreenMouseY);
            //$$ ctx.pose().popPose();
        //$$ } else {
            //$$ ctx.renderTooltip(this.font, text, frameScreenMouseX, frameScreenMouseY);
//#endif
//#if MC >= 12101 && MC < 260102
        }
//#elseif MC == 260102
    //$$ private void drawTooltipFixed(GuiContext ctx, Component text) {
        //$$ ctx.getGuiGraphics()
                //$$ .setTooltipForNextFrame(this.font, text, frameScreenMouseX, frameScreenMouseY);
//#elseif MC == 260200
    //$$ /** 缩放渲染中的节点悬停提示定位：按屏幕坐标固定（不随缩放矩阵放大）。
     //$$ *  26.x 无原生 tooltip API，故记录文本后在缩放矩阵还原时用手绘黑框绘制。 */
    //$$ private void drawTooltipFixed(Component text) {
        //$$ this.pendingNodeTooltip = text.getString();
//#elseif MC == 260400
        //$$ scrollX = clampValue(scrollX, minScrollX, maxScrollX);
        //$$ scrollY = clampValue(scrollY, 0, maxScrollY);
//#endif
//#if MC >= 12101
    }

    /** 计算右下角缩放控制条布局：【-】 xxx% 【+】 */
    private void computeZoomBarLayout() {
        int pctW = this.font.width("200%"); // 按最大档位预留宽度，避免切换档位时按钮左右跳动
        int totalW = ZOOM_BTN_SIZE * 2 + 12 + pctW;
        zoomOutBtnX = this.width - 8 - totalW;
        zoomInBtnX = zoomOutBtnX + ZOOM_BTN_SIZE + 12 + pctW;
        zoomBarY = this.height - TREE_BOTTOM_OFFSET - 2; // 右下角，避开水平滚动条与拖动提示
    }

//#endif
//#if MC >= 12101 && MC < 260102
    private void drawZoomBar(GuiGraphics ctx, int mouseX, int mouseY) {
//#elseif MC == 260102
    //$$ private void drawZoomBar(GuiContext ctx, int mouseX, int mouseY) {
//#elseif MC >= 260200
    //$$ private void drawZoomBar(GuiGraphicsExtractor drawContext, int mouseX, int mouseY) {
//#endif
//#if MC >= 12101
        computeZoomBarLayout();
        String pct = treeZoomPercent + "%";
        int pctW = this.font.width(pct);
        int pctX = (zoomOutBtnX + ZOOM_BTN_SIZE + zoomInBtnX) / 2 - pctW / 2;
//#endif
//#if MC >= 12101 && MC < 260102
        ctx.drawString(this.font, pct, pctX, zoomBarY + (ZOOM_BTN_SIZE - 8) / 2, 0xFFFFFFFF, false);
//#elseif MC == 260102
        //$$ ctx.drawString(this.font, pct, pctX, zoomBarY + (ZOOM_BTN_SIZE - 8) / 2, 0xFFFFFFFF);
//#elseif MC >= 260200
        //$$ drawContext.text(
                //$$ this.font, pct, pctX, zoomBarY + (ZOOM_BTN_SIZE - 8) / 2, 0xFFFFFFFF, false);
//#endif
//#if MC >= 12101

        boolean outHover =
                mouseX >= zoomOutBtnX - 2
                        && mouseX < zoomOutBtnX + ZOOM_BTN_SIZE + 2
                        && mouseY >= zoomBarY - 2
                        && mouseY < zoomBarY + ZOOM_BTN_SIZE + 2;
        if (outHover) {
//#endif
//#if MC >= 12101 && MC < 260200
            ctx.fill(
//#elseif MC >= 260200
            //$$ drawContext.fill(
//#endif
//#if MC >= 12101
                    zoomOutBtnX - 2,
                    zoomBarY - 2,
                    zoomOutBtnX + ZOOM_BTN_SIZE + 2,
                    zoomBarY + ZOOM_BTN_SIZE + 2,
                    0x40FFFFFF);
        }
//#endif
//#if MC >= 12101 && MC < 260102
        ctx.blit(
//#endif
//#if MC >= 12108 && MC < 260102
                RenderPipelines.GUI_TEXTURED,
//#elseif MC == 12104
                //$$ RenderType::guiTextured,
//#endif
//#if MC >= 12101 && MC < 260102
                ZOOM_OUT_ICON,
                zoomOutBtnX,
                zoomBarY,
                0.0f,
                0.0f,
                ZOOM_BTN_SIZE,
                ZOOM_BTN_SIZE,
                ZOOM_BTN_SIZE,
                ZOOM_BTN_SIZE);
//#elseif MC == 260102
        //$$ drawIconTexture(ctx, ZOOM_OUT_ICON, zoomOutBtnX, zoomBarY, ZOOM_BTN_SIZE);
//#elseif MC >= 260200
        //$$ drawIconTexture(drawContext, ZOOM_OUT_ICON, zoomOutBtnX, zoomBarY, ZOOM_BTN_SIZE);
//#endif
//#if MC >= 12101

        boolean inHover =
                mouseX >= zoomInBtnX - 2
                        && mouseX < zoomInBtnX + ZOOM_BTN_SIZE + 2
                        && mouseY >= zoomBarY - 2
                        && mouseY < zoomBarY + ZOOM_BTN_SIZE + 2;
        if (inHover) {
//#endif
//#if MC >= 12101 && MC < 260200
            ctx.fill(
//#elseif MC >= 260200
            //$$ drawContext.fill(
//#endif
//#if MC >= 12101
                    zoomInBtnX - 2,
                    zoomBarY - 2,
                    zoomInBtnX + ZOOM_BTN_SIZE + 2,
                    zoomBarY + ZOOM_BTN_SIZE + 2,
                    0x40FFFFFF);
        }
//#endif
//#if MC >= 12101 && MC < 260102
        ctx.blit(
//#endif
//#if MC >= 12108 && MC < 260102
                RenderPipelines.GUI_TEXTURED,
//#elseif MC == 12104
                //$$ RenderType::guiTextured,
//#endif
//#if MC >= 12101 && MC < 260102
                ZOOM_IN_ICON,
                zoomInBtnX,
                zoomBarY,
                0.0f,
                0.0f,
                ZOOM_BTN_SIZE,
                ZOOM_BTN_SIZE,
                ZOOM_BTN_SIZE,
                ZOOM_BTN_SIZE);
    }

    /**
     * 「开/关」状态文字在按钮标签中的起始下标。
     * 兼容英文（空格分隔，如 "Creative Sort: ON"）与中文（全角冒号，如 "创造模式排序：开"）。
     */
    private static int toggleStateStart(String label) {
        int idx = label.lastIndexOf(' ');
        if (idx < 0) idx = Math.max(label.lastIndexOf('：'), label.lastIndexOf(':'));
        if (idx < 0) return Math.max(0, label.length() - 1);
        return idx + 1;
//#elseif MC == 260102
        //$$ drawIconTexture(ctx, ZOOM_IN_ICON, zoomInBtnX, zoomBarY, ZOOM_BTN_SIZE);
//#elseif MC >= 260200
        //$$ drawIconTexture(drawContext, ZOOM_IN_ICON, zoomInBtnX, zoomBarY, ZOOM_BTN_SIZE);
//#endif
//#if MC >= 12101
    }

    /** 绘制正方形导航按钮（↑/↓），悬停时变亮 */
    private void drawSearchNavButton(
//#endif
//#if MC >= 12101 && MC < 260102
            GuiGraphics ctx, int bx, int by, String arrow, int mouseX, int mouseY) {
//#elseif MC == 260102
            //$$ GuiContext ctx, int bx, int by, String arrow, int mouseX, int mouseY) {
//#elseif MC >= 260200
            //$$ GuiGraphicsExtractor drawContext,
            //$$ int bx,
            //$$ int by,
            //$$ String arrow,
            //$$ int mouseX,
            //$$ int mouseY) {
//#endif
//#if MC >= 12101
        boolean hovered =
                mouseX >= bx
                        && mouseX < bx + SEARCH_NAV_BTN_SIZE
                        && mouseY >= by
                        && mouseY < by + SEARCH_NAV_BTN_SIZE;
        int bg = hovered ? 0xFF555555 : 0xFF303030;
        int border = hovered ? 0xFFCCCCCC : 0xFF888888;
//#endif
//#if MC >= 12101 && MC < 260200
        ctx.fill(bx, by, bx + SEARCH_NAV_BTN_SIZE, by + SEARCH_NAV_BTN_SIZE, bg);
        ctx.fill(bx, by, bx + SEARCH_NAV_BTN_SIZE, by + 1, border);
        ctx.fill(
//#elseif MC >= 260200
        //$$ drawContext.fill(bx, by, bx + SEARCH_NAV_BTN_SIZE, by + SEARCH_NAV_BTN_SIZE, bg);
        //$$ drawContext.fill(bx, by, bx + SEARCH_NAV_BTN_SIZE, by + 1, border);
        //$$ drawContext.fill(
//#endif
//#if MC >= 12101
                bx,
                by + SEARCH_NAV_BTN_SIZE - 1,
                bx + SEARCH_NAV_BTN_SIZE,
                by + SEARCH_NAV_BTN_SIZE,
                border);
//#endif
//#if MC >= 12101 && MC < 260200
        ctx.fill(bx, by, bx + 1, by + SEARCH_NAV_BTN_SIZE, border);
        ctx.fill(
//#elseif MC >= 260200
        //$$ drawContext.fill(bx, by, bx + 1, by + SEARCH_NAV_BTN_SIZE, border);
        //$$ drawContext.fill(
//#endif
//#if MC >= 12101
                bx + SEARCH_NAV_BTN_SIZE - 1,
                by,
                bx + SEARCH_NAV_BTN_SIZE,
                by + SEARCH_NAV_BTN_SIZE,
                border);
//#endif
//#if MC >= 12101 && MC < 260200
        ctx.drawCenteredString(
//#elseif MC >= 260200
        //$$ drawContext.centeredText(
//#endif
//#if MC >= 12101
                this.font,
                arrow,
                bx + SEARCH_NAV_BTN_SIZE / 2,
                by + (SEARCH_NAV_BTN_SIZE - 8) / 2,
                0xFFFFFFFF);
    }

//#endif
//#if MC >= 12101 && MC < 260102
    /** 每帧刷新匹配列表：收集树中所有可见节点（含中间节点），按屏幕"从左到右、从上到下"排序后过滤出名称包含关键字的项 */
//#elseif MC == 260102
    //$$ /** 每帧刷新匹配列表：收集树中所有可见叶子节点，按屏幕"从左到右、从上到下"排序后过滤出匹配项 */
//#elseif MC >= 260200
    //$$ /** 每帧刷新匹配列表：收集树中显示的所有叶子节点，按屏幕"从左到右、从上到下"排序后过滤出名称包含关键字的项 */
//#endif
//#if MC >= 12101
    private void refreshSearchMatches() {
        if (searchField == null) {
            searchMatches.clear();
            searchIndex = -1;
            currentSearchMatch = null;
            return;
        }
        String kw = searchField.getValue().trim().toLowerCase(Locale.ROOT);
        boolean kwChanged = !kw.equals(lastSearchKeyword);
        lastSearchKeyword = kw;

        List<NodeLayout> matches = new ArrayList<>();
        if (searchVisible && !kw.isEmpty()) {
            // 先收集所有可见节点（含带配方的中间节点，如海晶灯），再按屏幕坐标排序（x 优先、y 其次），实现"从左到右、从上到下"
            List<NodeLayout> allNodes = new ArrayList<>();
            for (NodeLayout root : rootLayouts) {
                collectVisibleNodes(root, allNodes);
            }
            allNodes.sort(
                    (a, b) -> a.x != b.x ? Integer.compare(a.x, b.x) : Integer.compare(a.y, b.y));
            // 纯数字关键字：匹配节点数量（数量文本包含该数字）；否则匹配中文名称或英文物品ID
            boolean numericKw = kw.matches("\\d+");
            for (NodeLayout node : allNodes) {
                boolean hit;
                if (numericKw) {
                    hit = String.valueOf(node.node.count).contains(kw);
                } else {
                    String name = node.node.itemId;
                    Item item = node.node.getItem();
//#endif
//#if MC >= 12104 && MC < 260102
                    if (item != null) name = item.getName().getString();
//#elseif MC == 12101
                    //$$ if (item != null) name = item.getDescription().getString();
//#elseif MC == 260102
                    //$$ if (item != null) name = item.getName(new ItemStack(item)).getString();
//#endif
//#if MC >= 12101 && MC < 260200
                    // 中文名 / 拼音全拼（xiangmumuban）/ 拼音首字母（xmmb）/ 英文ID
//#elseif MC >= 260200
                    //$$ if (item != null) name = new ItemStack(item).getHoverName().getString();
                    //$$ // 中文名 / 拼音全拼 / 拼音首字母 / 英文ID
//#endif
//#if MC >= 12101
                    hit = PinyinSearch.matches(kw, name, node.node.itemId);
                }
                if (hit) {
                    matches.add(node);
                }
            }
        }
        searchMatches.clear();
        searchMatches.addAll(matches);

        if (matches.isEmpty()) {
            searchIndex = -1;
            currentSearchMatch = null;
            return;
        }
        if (kwChanged || searchIndex < 0 || searchIndex >= matches.size()) {
            searchIndex = 0;
            scrollToMatch(matches.get(0));
        }
        currentSearchMatch = matches.get(searchIndex);
    }

    /** 收集树中所有可见节点（折叠节点只收集自身，展开节点连同子节点一起收集），供树状图搜索使用 */
    private void collectVisibleNodes(NodeLayout layout, List<NodeLayout> out) {
        out.add(layout);
        if (layout.collapsed || layout.children.isEmpty()) {
            return;
        }
        for (NodeLayout child : layout.children) {
            collectVisibleNodes(child, out);
        }
    }

    /** 自动滚动视口，使匹配节点可见（居中显示） */
    private void scrollToMatch(NodeLayout match) {
        int sx = match.x - (int) scrollX;
        int sy = match.y - (int) scrollY - NODE_HEIGHT / 2;
        int treeTop = cullTopW();
        int treeBottom = cullBottomW();
        int treeRight = cullRightW();
        if (sx < TREE_LEFT_MARGIN || sx + NODE_WIDTH > treeRight - TREE_LEFT_MARGIN) {
//#endif
//#if MC >= 12101 && MC < 260400
            scrollX = Mth.clamp(match.x - treeRight / 2, minScrollX, maxScrollX);
//#elseif MC == 260400
            //$$ scrollX = clampValue(match.x - treeRight / 2, minScrollX, maxScrollX);
//#endif
//#if MC >= 12101
        }
        if (sy < treeTop || sy + NODE_HEIGHT > treeBottom) {
//#endif
//#if MC >= 12101 && MC < 260400
            scrollY = Mth.clamp(match.y - treeTop - (treeBottom - treeTop) / 2, 0, maxScrollY);
        }
    }

//#endif
//#if MC < 260102
    private void renderNodeTree(
//#endif
//#if MC >= 12001 && MC < 260102
            GuiGraphics ctx, NodeLayout layout, int mouseX, int mouseY, int treeAreaBottom) {
//#elseif MC < 12001
            //$$ PoseStack matrices, NodeLayout layout, int mouseX, int mouseY, int treeAreaBottom) {
//#endif
//#if MC < 260102
        int screenX = layout.x - (int) scrollX;
        int nodeCenterY = layout.y - (int) scrollY;
        int screenY = nodeCenterY - NODE_HEIGHT / 2;

        if (screenX + NODE_WIDTH < 0
                || screenX > cullRightW()
                || screenY + NODE_HEIGHT < cullTopW()
                || screenY > treeAreaBottom) {
            if (!layout.collapsed) {
                for (NodeLayout child : layout.children) {
//#endif
//#if MC >= 12001 && MC < 260102
                    renderNodeTree(ctx, child, mouseX, mouseY, treeAreaBottom);
//#elseif MC < 12001
                    //$$ renderNodeTree(matrices, child, mouseX, mouseY, treeAreaBottom);
//#endif
//#if MC < 260102
                }
            }
            return;
        }

        boolean isHovered =
                mouseX >= screenX
                        && mouseX < screenX + NODE_WIDTH
                        && mouseY >= screenY
                        && mouseY < screenY + NODE_HEIGHT;
        boolean isSearchMatch = (layout == this.currentSearchMatch);
        int bgColor = isSearchMatch ? 0x90B8860B : (isHovered ? 0xB0404040 : 0x80000000);
        if (isHovered) {
            hoveredNode = layout;
        }

        boolean isLeaf = layout.node.isLeaf();
        int borderColor = isSearchMatch ? 0xFFB8860B : (isLeaf ? 0xFF558855 : 0xFF5588AA);
        if (layout.collapsed && !isSearchMatch) borderColor = 0xFFCC8844;

//#endif
//#if MC >= 12001 && MC < 260102
        ctx.fill(screenX, screenY, screenX + NODE_WIDTH, screenY + NODE_HEIGHT, bgColor);
        ctx.fill(screenX, screenY, screenX + 3, screenY + NODE_HEIGHT, borderColor);
//#elseif MC < 12001
        //$$ GuiComponent.fill(
                //$$ matrices, screenX, screenY, screenX + NODE_WIDTH, screenY + NODE_HEIGHT, bgColor);
        //$$ GuiComponent.fill(
                //$$ matrices, screenX, screenY, screenX + 3, screenY + NODE_HEIGHT, borderColor);
//#endif
//#if MC < 260102

        var item = layout.node.getItem();
        ItemStack renderStack =
                layout.node.exactStack != null
                        ? layout.node.exactStack
                        : (item != null ? new ItemStack(item) : ItemStack.EMPTY);
        if (!renderStack.isEmpty()) {
//#endif
//#if MC >= 12001 && MC < 260102
            ctx.renderItem(renderStack, screenX + 6, screenY + 2);
//#elseif MC == 11701
            //$$ MaterialDetailScreen.drawVanillaItemIcon(renderStack, screenX + 6, screenY + 2);
//#elseif MC == 11904
            //$$ Minecraft.getInstance()
                    //$$ .getItemRenderer()
                    //$$ .renderAndDecorateFakeItem(matrices, renderStack, screenX + 6, screenY + 2);
//#endif
//#if MC < 260102
        }

        String fullName = layout.node.itemId;
        if (layout.node.exactStack != null) {
//#endif
//#if MC >= 12104 && MC < 260102
            fullName = layout.node.exactStack.getStyledHoverName().getString();
//#elseif MC < 12104
            //$$ fullName = layout.node.exactStack.getHoverName().getString();
//#endif
//#if MC < 260102
        } else if (item != null) {
//#endif
//#if MC >= 12104 && MC < 260102
            fullName = item.getName().getString();
//#elseif MC < 12104
            //$$ fullName = item.getDescription().getString();
//#endif
//#if MC < 260102
        }

//#endif
//#if MC >= 12101 && MC < 260102
        // 数量紧挨名称，折叠图标在最右边；通配物品显示齿轮替换图标
//#endif
//#if MC < 260102
        String countStr = "x" + layout.node.count;
        int countW = this.font.width(countStr);

        boolean isWildcard = layout.node.wildcardSubMaterial;
        int expandIconX = 0;
        int gearIconX = 0;
        int nameEndX = screenX + NODE_WIDTH - 6;

        if (!layout.node.isLeaf()) {
            expandIconX = screenX + NODE_WIDTH - EXPAND_ICON_SIZE - 4;
            nameEndX = expandIconX - 4;
        }

        if (isWildcard) {
            if (expandIconX > 0) {
                gearIconX = expandIconX - GEAR_ICON_SIZE - 2;
                nameEndX = gearIconX - 4;
            } else {
                gearIconX = screenX + NODE_WIDTH - GEAR_ICON_SIZE - 4;
                nameEndX = gearIconX - 4;
            }
        }

        int nameStartX = screenX + 26;
        int maxAvailWidth = nameEndX - nameStartX - countW - 4;
        String displayName = this.font.plainSubstrByWidth(fullName, maxAvailWidth);
        if (displayName.length() < fullName.length()) {
            String withEllipsis =
//#endif
//#if MC >= 12101 && MC < 260102
                    this.font.plainSubstrByWidth(fullName, maxAvailWidth - this.font.width("…"));
            displayName = withEllipsis + "…";
//#elseif MC < 12101
                    //$$ this.font.plainSubstrByWidth(fullName, maxAvailWidth - this.font.width("..."));
            //$$ displayName = withEllipsis + "...";
//#endif
//#if MC < 260102
        }
        int displayNameW = this.font.width(displayName);

        int countX = nameStartX + displayNameW + 4;
//#endif
//#if MC >= 12001 && MC < 260102
        ctx.drawString(this.font, displayName, nameStartX, screenY + 5, 0xFFFFFFFF);
        ctx.drawString(this.font, countStr, countX, screenY + 5, 0xFFAAAAAA);
//#elseif MC < 12001
        //$$ this.font.drawShadow(matrices, displayName, nameStartX, screenY + 5, 0xFFFFFFFF);
        //$$ this.font.drawShadow(matrices, countStr, countX, screenY + 5, 0xFFAAAAAA);
//#endif
//#if MC < 260102

        if (isWildcard && gearIconX > 0) {
            int gearY = screenY + (NODE_HEIGHT - GEAR_ICON_SIZE) / 2;
            boolean gearHovered =
                    mouseX >= gearIconX
                            && mouseX < gearIconX + GEAR_ICON_SIZE
                            && mouseY >= gearY
                            && mouseY < gearY + GEAR_ICON_SIZE;
//#endif
//#if MC >= 12001 && MC < 260102
            ctx.blit(
//#elseif MC < 12001
            //$$ RenderSystem.setShaderTexture(0, GEAR_ICON);
            //$$ GuiComponent.blit(
                    //$$ matrices,
//#endif
//#if MC >= 12108 && MC < 260102
                    RenderPipelines.GUI_TEXTURED,
//#elseif MC == 12104
                    //$$ RenderType::guiTextured,
//#endif
//#if MC >= 12001 && MC < 260102
                    GEAR_ICON,
//#endif
//#if MC < 260102
                    gearIconX,
                    gearY,
                    0.0f,
                    0.0f,
                    GEAR_ICON_SIZE,
                    GEAR_ICON_SIZE,
                    GEAR_ICON_SIZE,
                    GEAR_ICON_SIZE);
        }

        if (!layout.node.isLeaf()) {
            int iconY = screenY + (NODE_HEIGHT - EXPAND_ICON_SIZE) / 2;
            boolean iconHovered =
                    mouseX >= expandIconX
                            && mouseX < expandIconX + EXPAND_ICON_SIZE
                            && mouseY >= iconY
                            && mouseY < iconY + EXPAND_ICON_SIZE;
//#endif
//#if MC < 12111
            ResourceLocation icon;
//#elseif MC == 12111
            //$$ Identifier icon;
//#endif
//#if MC < 260102
            if (layout.collapsed) {
                icon = iconHovered ? EXPAND_HOVERED : EXPAND_NORMAL;
            } else {
                icon = iconHovered ? COLLAPSE_HOVERED : COLLAPSE_NORMAL;
            }
//#endif
//#if MC >= 12001 && MC < 260102
            ctx.blit(
//#elseif MC < 12001
            //$$ RenderSystem.setShaderTexture(0, icon);
            //$$ GuiComponent.blit(
                    //$$ matrices,
//#endif
//#if MC >= 12108 && MC < 260102
                    RenderPipelines.GUI_TEXTURED,
//#elseif MC == 12104
                    //$$ RenderType::guiTextured,
//#endif
//#if MC >= 12001 && MC < 260102
                    icon,
//#endif
//#if MC < 260102
                    expandIconX,
                    iconY,
                    0.0f,
                    0.0f,
                    EXPAND_ICON_SIZE,
                    EXPAND_ICON_SIZE,
                    EXPAND_ICON_SIZE,
                    EXPAND_ICON_SIZE);
        }

        // 悬停提示：名称上显示完整ID，数量上显示换算量级
        if (item != null) {
            boolean nameHovered =
                    mouseX >= nameStartX
                            && mouseX < nameStartX + displayNameW
                            && mouseY >= screenY
                            && mouseY < screenY + NODE_HEIGHT;
            boolean countHovered =
                    mouseX >= countX
                            && mouseX < countX + countW
                            && mouseY >= screenY
                            && mouseY < screenY + NODE_HEIGHT;
            if (nameHovered) {
                String tip = fullName + " (" + layout.node.itemId + ")";
//#endif
//#if MC >= 12001 && MC < 260102
                drawTooltipFixed(ctx, Component.literal(tip));
//#elseif MC == 11701
                //$$ drawTooltipFixed(matrices, new TextComponent(tip));
//#elseif MC == 11904
                //$$ drawTooltipFixed(matrices, Component.literal(tip));
//#endif
//#if MC < 260102
            } else if (countHovered) {
                // 换算量级：与 MaterialDetailScreen 格式一致
                int count = layout.node.count;
                int shulker = count / 1728;
                int remainder = count % 1728;
                int stacks = remainder / 64;
                int items = remainder % 64;
                double shulkerFloat = (double) count / 1728.0;
                String tip =
                        String.format(
                                "%d = %d×1728 + %d×64 + %d  |  %d×64+%d  |  %.2f 潜影盒",
                                count,
                                shulker,
                                stacks,
                                items,
                                shulker * 27 + stacks,
                                items,
                                shulkerFloat);
//#endif
//#if MC >= 12001 && MC < 260102
                drawTooltipFixed(ctx, Component.literal(tip));
//#elseif MC == 11701
                //$$ drawTooltipFixed(matrices, new TextComponent(tip));
//#elseif MC == 11904
                //$$ drawTooltipFixed(matrices, Component.literal(tip));
//#endif
//#if MC < 260102
            } else if (isHovered) {

                String tip = fullName + " (" + layout.node.itemId + ")";
//#endif
//#if MC >= 12001 && MC < 260102
                drawTooltipFixed(ctx, Component.literal(tip));
//#elseif MC == 11701
                //$$ drawTooltipFixed(matrices, new TextComponent(tip));
//#elseif MC == 11904
                //$$ drawTooltipFixed(matrices, Component.literal(tip));
//#endif
//#if MC < 260102
            }
        }

        if (!layout.collapsed) {
            for (NodeLayout child : layout.children) {
//#endif
//#if MC >= 12001 && MC < 260102
                renderNodeTree(ctx, child, mouseX, mouseY, treeAreaBottom);
            }
        }
    }

    private void renderConnectors(GuiGraphics ctx, NodeLayout layout, int mouseX, int mouseY) {
//#elseif MC < 12001
                //$$ renderNodeTree(matrices, child, mouseX, mouseY, treeAreaBottom);
            //$$ }
        //$$ }
    //$$ }
//$$
    //$$ private void renderConnectors(PoseStack matrices, NodeLayout layout, int mouseX, int mouseY) {
//#endif
//#if MC < 260102
        if (layout.collapsed || layout.children.isEmpty()) return;

        int parentRightX = layout.x - (int) scrollX + NODE_WIDTH;
        int parentCenterY = layout.y - (int) scrollY;
        int treeAreaBottom = cullBottomW();

//#endif
//#if MC >= 12101 && MC < 260102
        // 父节点超出可视区域则不渲染连线
//#endif
//#if MC < 260102
        if (parentRightX + COLUMN_SPACING < 0
                || parentRightX > cullRightW()
                || parentCenterY < cullTopW()
                || parentCenterY > treeAreaBottom) {

            for (NodeLayout child : layout.children) {
//#endif
//#if MC >= 12001 && MC < 260102
                renderConnectors(ctx, child, mouseX, mouseY);
//#elseif MC < 12001
                //$$ renderConnectors(matrices, child, mouseX, mouseY);
//#endif
//#if MC < 260102
            }
            return;
        }

        List<NodeLayout> visibleChildren = new ArrayList<>();
        int minChildY = Integer.MAX_VALUE;
        int maxChildY = Integer.MIN_VALUE;

        for (NodeLayout child : layout.children) {
            int childLeftX = child.x - (int) scrollX;
            int childCenterY = child.y - (int) scrollY;
            if (childLeftX > cullRightW()
                    || childLeftX + NODE_WIDTH < 0
                    || childCenterY < cullTopW()
                    || childCenterY > treeAreaBottom) {
                continue;
            }
            visibleChildren.add(child);
            if (childCenterY < minChildY) minChildY = childCenterY;
            if (childCenterY > maxChildY) maxChildY = childCenterY;
        }

        if (visibleChildren.isEmpty()) {
            for (NodeLayout child : layout.children) {
//#endif
//#if MC >= 12001 && MC < 260102
                renderConnectors(ctx, child, mouseX, mouseY);
//#elseif MC < 12001
                //$$ renderConnectors(matrices, child, mouseX, mouseY);
//#endif
//#if MC < 260102
            }
            return;
        }

        int midX = parentRightX + COLUMN_SPACING / 2;

//#endif
//#if MC >= 12001 && MC < 260102
        drawHLine(ctx, parentRightX, midX, parentCenterY, 0x60FFFFFF);
//#elseif MC < 12001
        //$$ drawHLine(matrices, parentRightX, midX, parentCenterY, 0x60FFFFFF);
//#endif
//#if MC < 260102

        String recipeType = layout.node.recipeType;
        if (recipeType != null && !recipeType.isEmpty() && !"base".equals(recipeType)) {
            int iconX = (parentRightX + midX) / 2 - RECIPE_ICON_SIZE / 2;
            int iconY = parentCenterY - RECIPE_ICON_SIZE / 2;

//#endif
//#if MC >= 12101 && MC < 260102
            // 裁剪检查（使用已定义的treeAreaBottom）
//#endif
//#if MC < 260102
            if (iconX + RECIPE_ICON_SIZE >= 0
                    && iconX <= cullRightW()
                    && iconY + RECIPE_ICON_SIZE >= cullTopW()
                    && iconY <= treeAreaBottom) {
                ItemStack stationItem = getRecipeStationItem(recipeType);
                if (stationItem != null) {
//#endif
//#if MC >= 12001 && MC < 260102
                    ctx.renderItem(stationItem, iconX, iconY);
//#elseif MC == 11701
                    //$$ MaterialDetailScreen.drawVanillaItemIcon(stationItem, iconX, iconY);
//#elseif MC == 11904
                    //$$ Minecraft.getInstance()
                            //$$ .getItemRenderer()
                            //$$ .renderAndDecorateFakeItem(matrices, stationItem, iconX, iconY);
//#endif
//#if MC < 260102
                }

                if (mouseX >= iconX
                        && mouseX < iconX + RECIPE_ICON_SIZE
                        && mouseY >= iconY
                        && mouseY < iconY + RECIPE_ICON_SIZE) {
                    hoveredRecipeNode = layout;
                }
            }
        }

        if (visibleChildren.size() == 1) {
//#endif
//#if MC >= 12101 && MC < 260102
            // 只有一个子节点时，直接画L形线
//#elseif MC < 12101
//$$
//#endif
//#if MC < 260102
            NodeLayout child = visibleChildren.get(0);
            int childCenterY = child.y - (int) scrollY;
//#endif
//#if MC >= 12001 && MC < 260102
            drawVLine(ctx, midX, parentCenterY, childCenterY, 0x60FFFFFF);
//#elseif MC < 12001
            //$$ drawVLine(matrices, midX, parentCenterY, childCenterY, 0x60FFFFFF);
//#endif
//#if MC < 260102
            int childLeftX = child.x - (int) scrollX;
//#endif
//#if MC >= 12001 && MC < 260102
            drawHLine(ctx, midX, childLeftX, childCenterY, 0x60FFFFFF);
        } else {
//#elseif MC < 12001
            //$$ drawHLine(matrices, midX, childLeftX, childCenterY, 0x60FFFFFF);
        //$$ } else {
//$$
            //$$ drawVLine(matrices, midX, minChildY, maxChildY, 0x60FFFFFF);
//#endif
//#if MC >= 12101 && MC < 260102
            // 多个子节点：从最上到最下画竖线，然后分别画水平线连到每个子节点
//#elseif MC == 12001
//$$
//#endif
//#if MC >= 12001 && MC < 260102
            drawVLine(ctx, midX, minChildY, maxChildY, 0x60FFFFFF);
//#endif
//#if MC < 260102

            for (NodeLayout child : visibleChildren) {
                int childLeftX = child.x - (int) scrollX;
                int childCenterY = child.y - (int) scrollY;

//#endif
//#if MC >= 12001 && MC < 260102
                drawHLine(ctx, midX, childLeftX, childCenterY, 0x60FFFFFF);
//#elseif MC < 12001
                //$$ drawHLine(matrices, midX, childLeftX, childCenterY, 0x60FFFFFF);
//#endif
//#if MC < 260102
            }
        }

        for (NodeLayout child : layout.children) {
//#endif
//#if MC >= 12001 && MC < 260102
            renderConnectors(ctx, child, mouseX, mouseY);
        }
    }

    private void drawHLine(GuiGraphics ctx, int x1, int x2, int y, int color) {
//#elseif MC < 12001
            //$$ renderConnectors(matrices, child, mouseX, mouseY);
        //$$ }
    //$$ }
//$$
    //$$ private void drawHLine(PoseStack matrices, int x1, int x2, int y, int color) {
//#endif
//#if MC < 260102
        if (x1 > x2) {
            int t = x1;
            x1 = x2;
            x2 = t;
        }
        int treeAreaTop = cullTopW();
        int treeAreaBottom = cullBottomW();
        int treeAreaRight = cullRightW();
        if (y < treeAreaTop || y > treeAreaBottom) return;
        if (x2 < 0 || x1 > treeAreaRight) return;
        x1 = Math.max(x1, 0);
        x2 = Math.min(x2, treeAreaRight);
//#endif
//#if MC >= 12001 && MC < 260102
        if (x1 <= x2) ctx.fill(x1, y, x2 + 1, y + 1, color);
    }

    private void drawVLine(GuiGraphics ctx, int x, int y1, int y2, int color) {
//#elseif MC < 12001
        //$$ if (x1 <= x2) GuiComponent.fill(matrices, x1, y, x2 + 1, y + 1, color);
    //$$ }
//$$
    //$$ private void drawVLine(PoseStack matrices, int x, int y1, int y2, int color) {
//#endif
//#if MC < 260102
        if (y1 > y2) {
            int t = y1;
            y1 = y2;
            y2 = t;
        }
        int treeAreaTop = cullTopW();
        int treeAreaBottom = cullBottomW();
        int treeAreaRight = cullRightW();
        if (x < 0 || x > treeAreaRight) return;
        if (y2 < treeAreaTop || y1 > treeAreaBottom) return;
        y1 = Math.max(y1, treeAreaTop);
        y2 = Math.min(y2, treeAreaBottom);
//#endif
//#if MC >= 12001 && MC < 260102
        if (y1 <= y2) ctx.fill(x, y1, x + 1, y2 + 1, color);
//#elseif MC < 12001
        //$$ if (y1 <= y2) GuiComponent.fill(matrices, x, y1, x + 1, y2 + 1, color);
//#endif
//#if MC < 260102
    }

    @Override
//#endif
//#if MC < 12110
    //$$ public boolean mouseClicked(double mouseX, double mouseY, int mouseButton) {
        //$$ if (super.mouseClicked(mouseX, mouseY, mouseButton)) return true;
//#endif
//#if MC >= 12110 && MC < 260102
    public boolean onMouseClicked(MouseButtonEvent click, boolean isDrag) {
        if (super.onMouseClicked(click, isDrag)) return true;
        int mouseX = (int) click.x();
        int mouseY = (int) click.y();
//#elseif MC < 12101
        //$$ mouseX = (int) mouseX;
        //$$ mouseY = (int) mouseY;
//#endif
//#if MC >= 12101 && MC < 260102
        // 树整体缩放时，树区域的命中检测使用换算后的世界坐标（扣除缩放矩阵的平移补偿）
//#elseif MC == 260400
            //$$ scrollY = clampValue(match.y - treeTop - (treeBottom - treeTop) / 2, 0, maxScrollY);
        //$$ }
    //$$ }
//$$
//#endif
//#if MC >= 260102
    //$$ @Override
    //$$ public boolean onMouseClicked(MouseButtonEvent event, boolean isDrag) {
        //$$ if (super.onMouseClicked(event, isDrag)) return true;
        //$$ int mouseX = (int) event.x();
        //$$ int mouseY = (int) event.y();
        //$$ // 树整体缩放时，树区域的命中检测使用换算后的世界坐标
//#endif
        float zoomScaleNow = currentZoomScale();
//#if MC >= 12110
        int worldMouseX = zoomScaleNow != 1.0F ? (int) (mouseX / zoomScaleNow) : mouseX;
//#elseif MC < 12101
        //$$ int worldMouseX = zoomScaleNow != 1.0F ? (int) (mouseX / zoomScaleNow) : (int) mouseX;
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12110 || MC == 12111 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
        int worldMouseY =
//#else
        //$$ double worldMouseX = zoomScaleNow != 1.0F ? (mouseX / zoomScaleNow) : mouseX;
        //$$ double worldMouseY =
//#endif
                zoomScaleNow != 1.0F
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12110 || MC == 12111 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
                        ? (int) ((mouseY - CONTROLS_BOTTOM * (1.0F - zoomScaleNow)) / zoomScaleNow)
//#endif
//#if MC < 12101
                        //$$ : (int) mouseY;
//#elseif MC >= 12101 && MC < 12110
                        //$$ ? ((mouseY - CONTROLS_BOTTOM * (1.0F - zoomScaleNow)) / zoomScaleNow)
//#endif
//#if MC >= 12101
                        : mouseY;
//#endif

//#if MC < 260102
        // 点击层数输入框以外的空白处：取消输入焦点，并把输入值应用到当前树状图
        {
            int depthFieldX = 60;
            int depthFieldY = 34;
            boolean insideDepthField =
                    mouseX >= depthFieldX
                            && mouseX < depthFieldX + 26
                            && mouseY >= depthFieldY
                            && mouseY < depthFieldY + 18;
            if (!insideDepthField && depthField != null && depthField.isFocused()) {
//#endif
//#if MC >= 11904 && MC < 260102
                depthField.setFocused(false);
//#elseif MC == 11701
                //$$ this.setFocused(null);
//#endif
//#if MC < 260102
                applyDepthFromField();
            }
        }
//#endif
        int treeAreaTop = CONTROLS_BOTTOM;
        int treeAreaBottom = this.height - TREE_BOTTOM_OFFSET;
        int treeAreaHeight = treeAreaBottom - treeAreaTop;

        if (maxScrollY > 0
                && mouseX >= this.width - SCROLLBAR_THICKNESS - 2
                && mouseX < this.width
                && mouseY >= treeAreaTop
                && mouseY <= treeAreaBottom) {
            int trackH = treeAreaHeight;
            int thumbH =
                    Math.max(
                            SCROLLBAR_MIN_THUMB,
                            (int)
                                    ((double) treeAreaHeight
                                            / (totalTreeHeight + treeAreaHeight)
                                            * treeAreaHeight));
            int thumbY = treeAreaTop + (int) ((double) scrollY / maxScrollY * (trackH - thumbH));
            if (mouseY >= thumbY && mouseY < thumbY + thumbH) {
                draggingVScrollbar = true;
                vScrollbarDragStartY = mouseY;
                vScrollStartValue = scrollY;
                return true;
            } else {

                scrollY =
//#if MC < 260400
                        Mth.clamp(
//#else
                        //$$ clampValue(
//#endif
                                (double) (mouseY - treeAreaTop - thumbH / 2)
                                        / (trackH - thumbH)
                                        * maxScrollY,
                                0,
                                maxScrollY);
                return true;
            }
        }

        if (maxScrollX > minScrollX
                && mouseY >= this.height - 4
                && mouseY < this.height
                && mouseX >= 0
                && mouseX < this.width) {
            int trackW = this.width;
            int thumbW =
                    Math.max(
                            SCROLLBAR_MIN_THUMB,
                            (int) ((double) this.width / (totalTreeWidth + this.width) * trackW));
            double range = maxScrollX - minScrollX;
            int thumbX = (int) ((scrollX - minScrollX) / range * (trackW - thumbW));
            if (mouseX >= thumbX && mouseX < thumbX + thumbW) {
                draggingHScrollbar = true;
                hScrollbarDragStartX = mouseX;
                hScrollStartValue = scrollX;
                return true;
            } else {
                scrollX = minScrollX + (double) (mouseX - thumbW / 2) / (trackW - thumbW) * range;
                return true;
            }
        }

        int fieldX = 60;
        int depthCtrlY = 34;
        int depthIconX = fieldX + 30;
        if (mouseX >= depthIconX
                && mouseX < depthIconX + DEPTH_ICON_SIZE
                && mouseY >= depthCtrlY
                && mouseY < depthCtrlY + DEPTH_ICON_SIZE) {
//#if MC >= 12110 && MC < 260102
            if (click.button() == 0) {
//#elseif MC < 12110
            //$$ if (mouseButton == 0) {
//#elseif MC >= 260102 && MC < 260300
            //$$ if (event.button() == 0) {
//#else
            //$$ if (event.button() == 1) {
//#endif
//#if MC >= 12101

//#endif
                if (displayDepth < MAX_DEPTH) {
//#if MC < 12101
//$$
//#endif
                    displayDepth++;
                    if (depthField != null) depthField.setValue(String.valueOf(displayDepth));
                    MaterialDataStore.setRawRecipeDepth(this.pathKey, displayDepth);
                    MaterialDataStore.savePersistence();
                    reanalyze();
                }
//#if MC >= 12110 && MC < 260102
            } else if (click.button() == 1) {
//#elseif MC < 12110
            //$$ } else if (mouseButton == 1) {
//#elseif MC >= 260102 && MC < 260300
            //$$ } else if (event.button() == 1) {
//#else
            //$$ } else if (event.button() == 3) { // 26.3 SDL：右键=3（旧 GLFW 为 1）
//#endif
//#if MC >= 12101

//#endif
                if (displayDepth > MIN_DEPTH) {
//#if MC < 12101
//$$
//#endif
                    displayDepth--;
                    if (depthField != null) depthField.setValue(String.valueOf(displayDepth));
                    MaterialDataStore.setRawRecipeDepth(this.pathKey, displayDepth);
                    MaterialDataStore.savePersistence();
                    reanalyze();
                }
            }
            return true;
        }

        if (mouseX >= fieldX
                && mouseX < fieldX + 26
                && mouseY >= depthCtrlY
                && mouseY < depthCtrlY + 18) {
            if (depthField != null) {
//#if MC >= 11904
                depthField.setFocused(true);
            }
            if (searchField != null && searchVisible) searchField.setFocused(false);
//#else
                //$$ this.setFocused(depthField);
            //$$ }
            //$$ if (searchField != null && searchVisible) this.setFocused(null);
//#endif
            return true;
        }

        if (this.treeZoomEnabled
//#if MC >= 12110 && MC < 260102
                && click.button() == 0
//#elseif MC < 12110
                //$$ && mouseButton == 0
//#elseif MC >= 260102 && MC < 260300
                //$$ && event.button() == 0
//#else
                //$$ && event.button() == 1
//#endif
                && mouseY >= zoomBarY - 2
                && mouseY < zoomBarY + ZOOM_BTN_SIZE + 2) {
            if (mouseX >= zoomOutBtnX - 2 && mouseX < zoomOutBtnX + ZOOM_BTN_SIZE + 2) {
                if (treeZoomPercent > ZOOM_MIN_PERCENT) {
                    treeZoomPercent =
                            Math.max(ZOOM_MIN_PERCENT, treeZoomPercent - ZOOM_STEP_PERCENT);
                    updateMaxScroll();
//#if MC >= 12101 && MC < 260200
                    MaterialDataStore.savePersistence(); // 缩放档位立即持久化（按世界隔离）
//#else
                    //$$ MaterialDataStore.savePersistence();
//#endif
                }
                return true;
            }
            if (mouseX >= zoomInBtnX - 2 && mouseX < zoomInBtnX + ZOOM_BTN_SIZE + 2) {
                if (treeZoomPercent < ZOOM_MAX_PERCENT) {
                    treeZoomPercent =
                            Math.min(ZOOM_MAX_PERCENT, treeZoomPercent + ZOOM_STEP_PERCENT);
                    updateMaxScroll();
//#if MC >= 12101 && MC < 260200
                    MaterialDataStore.savePersistence(); // 缩放档位立即持久化（按世界隔离）
//#else
                    //$$ MaterialDataStore.savePersistence();
//#endif
                }
                return true;
            }
        }

//#if MC >= 12101
        // 自愈：点击不在放大镜上时，清除可能残留的按拖状态，
        // 防止后续 mouseReleased 误把"点击输入框/导航按钮"当成"点击放大镜"而收起搜索界面
//#endif
        boolean onSearchIcon =
//#if MC >= 12110 && MC < 260102
                click.button() == 0
//#elseif MC < 12110
                //$$ mouseButton == 0
//#elseif MC >= 260102 && MC < 260300
                //$$ event.button() == 0
//#else
                //$$ event.button() == 1
//#endif
                        && mouseX >= searchIconX
                        && mouseX < searchIconX + SEARCH_ICON_SIZE
                        && mouseY >= searchIconY
                        && mouseY < searchIconY + SEARCH_ICON_SIZE;
        if (!onSearchIcon) {
            searchDragPending = false;
            searchDragging = false;
        }
//#if MC >= 12101
        // 放大镜按下：先记录按下状态（区分"点击切换显示"与"长按拖动位置"，判定在 mouseDragged / mouseReleased）
//#endif
//#if MC >= 12110 && MC < 260102
        if (click.button() == 0
//#elseif MC < 12110
        //$$ if (mouseButton == 0
//#elseif MC >= 260102 && MC < 260300
        //$$ if (event.button() == 0
//#else
        //$$ if (event.button() == 1
//#endif
                && mouseX >= searchIconX
                && mouseX < searchIconX + SEARCH_ICON_SIZE
                && mouseY >= searchIconY
                && mouseY < searchIconY + SEARCH_ICON_SIZE) {
            searchDragPending = true;
//#if MC >= 12110 && MC < 260102
            searchDragMouseDownX = click.x();
            searchDragMouseDownY = click.y();
//#elseif MC < 12110
            //$$ searchDragMouseDownX = mouseX;
            //$$ searchDragMouseDownY = mouseY;
//#else
            //$$ searchDragMouseDownX = event.x();
            //$$ searchDragMouseDownY = event.y();
//#endif
            searchDragStartIconX = searchIconX;
            searchDragStartIconY = searchIconY;
//#if MC >= 11904
            if (depthField != null) depthField.setFocused(false);
//#else
            //$$ if (depthField != null) this.setFocused(null);
//#endif
            return true;
        }
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12110 || MC == 12111 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400

//#endif
        if (searchVisible) {
//#if MC >= 12101

//#endif
            if (mouseX >= searchFieldX - 2
                    && mouseX < searchFieldX + SEARCH_FIELD_W + 2
                    && mouseY >= searchFieldY - 1
                    && mouseY < searchFieldY + SEARCH_FIELD_H + 1) {
                if (searchField != null) {
//#if MC >= 11904
                    searchField.setFocused(true);
                }
                if (depthField != null) depthField.setFocused(false);
//#else
                    //$$ this.setFocused(searchField);
                //$$ }
                //$$ if (depthField != null) this.setFocused(null);
//#endif
                return true;
            }
//#if MC >= 12101
            // 匹配导航按钮（↑=上一个匹配项，↓=下一个匹配项）
//#endif
//#if MC >= 12110 && MC < 260102
            if (click.button() == 0
//#elseif MC < 12110
            //$$ if (mouseButton == 0
//#elseif MC >= 260102 && MC < 260300
            //$$ if (event.button() == 0
//#else
            //$$ if (event.button() == 1
//#endif
                    && !searchMatches.isEmpty()
                    && mouseY >= searchBtnY
                    && mouseY < searchBtnY + SEARCH_NAV_BTN_SIZE) {
                if (mouseX >= searchUpBtnX && mouseX < searchUpBtnX + SEARCH_NAV_BTN_SIZE) {
                    refreshSearchMatches();
                    if (!searchMatches.isEmpty()) {
                        searchIndex =
                                (searchIndex - 1 + searchMatches.size()) % searchMatches.size();
                        currentSearchMatch = searchMatches.get(searchIndex);
                        scrollToMatch(currentSearchMatch);
                    }
//#if MC >= 12101
                    // 导航后保持输入框焦点，用户可继续编辑搜索文字
//#elseif MC == 11701
                    //$$ if (searchField != null) this.setFocused(searchField);
//#endif
//#if MC >= 11904
                    if (searchField != null) searchField.setFocused(true);
//#endif
                    return true;
                }
                if (mouseX >= searchDownBtnX && mouseX < searchDownBtnX + SEARCH_NAV_BTN_SIZE) {
                    refreshSearchMatches();
                    if (!searchMatches.isEmpty()) {
                        searchIndex = (searchIndex + 1) % searchMatches.size();
                        currentSearchMatch = searchMatches.get(searchIndex);
                        scrollToMatch(currentSearchMatch);
                    }
//#if MC >= 12101
                    // 导航后保持输入框焦点，用户可继续编辑搜索文字
//#elseif MC == 11701
                    //$$ if (searchField != null) this.setFocused(searchField);
//#endif
//#if MC >= 11904
                    if (searchField != null) searchField.setFocused(true);
//#endif
                    return true;
                }
            }
        }

//#if MC >= 12110 && MC < 260102
        if (click.button() == 0) {
//#elseif MC < 12110
        //$$ if (mouseButton == 0) {
//#elseif MC >= 260102 && MC < 260300
        //$$ if (event.button() == 0) {
//#else
        //$$ if (event.button() == 1) {
//#endif

            if (hoveredRecipeNode != null && hoveredNode == null) {
                RecipeTreeNode node = hoveredRecipeNode.node;
                if ((node.alternativeRecipeTypes != null && !node.alternativeRecipeTypes.isEmpty())
                        || node.recipeVariantCount > 1) {
                    final double savedSX = this.scrollX;
                    final double savedSY = this.scrollY;
                    String newType =
                            RawMaterialTreeAnalyzer.toggleRecipeChoice(
                                    node.itemId,
                                    node.recipeType,
                                    node.alternativeRecipeTypes,
                                    node.recipeVariantCount);

                    reanalyze();
//#if MC < 260400
                    this.scrollX = Mth.clamp(savedSX, this.minScrollX, this.maxScrollX);
//#else
                    //$$ this.scrollX = clampValue(savedSX, this.minScrollX, this.maxScrollX);
//#endif
                    this.scrollY = Math.min(savedSY, this.maxScrollY);
                    return true;
                }
            }

            if (hoveredNode != null) {
                int nodeScreenY = hoveredNode.y - (int) scrollY - NODE_HEIGHT / 2;
                int nodeScreenX = hoveredNode.x - (int) scrollX;

//#if MC >= 12101
                // 齿轮替换图标点击（通配物品的子材料）
//#endif
                if (hoveredNode.node.wildcardSubMaterial) {
//#if MC < 12101
//$$
//#endif
                    int gearX;
                    if (!hoveredNode.node.isLeaf()) {
                        gearX =
                                nodeScreenX
                                        + NODE_WIDTH
                                        - EXPAND_ICON_SIZE
                                        - 4
                                        - GEAR_ICON_SIZE
                                        - 2;
                    } else {
                        gearX = nodeScreenX + NODE_WIDTH - GEAR_ICON_SIZE - 4;
                    }
                    int gearY = nodeScreenY + (NODE_HEIGHT - GEAR_ICON_SIZE) / 2;
                    if (worldMouseX >= gearX
                            && worldMouseX < gearX + GEAR_ICON_SIZE
                            && worldMouseY >= gearY
                            && worldMouseY < gearY + GEAR_ICON_SIZE) {
                        openWildcardReplacement(hoveredNode);
                        return true;
                    }
                }

                if (!hoveredNode.node.isLeaf()) {
                    int iconX = hoveredNode.x - (int) scrollX + NODE_WIDTH - EXPAND_ICON_SIZE - 4;
                    int iconY = nodeScreenY + (NODE_HEIGHT - EXPAND_ICON_SIZE) / 2;
                    if (worldMouseX >= iconX
                            && worldMouseX < iconX + EXPAND_ICON_SIZE
                            && worldMouseY >= iconY
                            && worldMouseY < iconY + EXPAND_ICON_SIZE) {
                        boolean newCollapsed = !hoveredNode.collapsed;
                        hoveredNode.collapsed = newCollapsed;
                        if (syncReplacementEnabled) {
//#if MC >= 12101
                            // 同步折叠：整个树状图中所有相同物品一起折叠/展开
                            // 先清除该物品的路径折叠残留，避免旧路径状态覆盖同步展开
//#else
//$$
//#endif
                            Set<String> savedPaths = COLLAPSED_PATHS.get(pathKey);
                            if (savedPaths != null) {
                                savedPaths.removeIf(
                                        p ->
                                                p.substring(p.lastIndexOf('>') + 1)
                                                        .equals(hoveredNode.node.itemId));
                                if (savedPaths.isEmpty()) COLLAPSED_PATHS.remove(pathKey);
                            }
                            if (newCollapsed) {
                                SYNC_COLLAPSED_ITEM_IDS.add(hoveredNode.node.itemId);
                            } else {
                                SYNC_COLLAPSED_ITEM_IDS.remove(hoveredNode.node.itemId);
                            }
                            computeLayout();
                            saveCollapseState();
                        } else {
                            saveCollapseState();
                            computeLayout();
                        }
                        return true;
                    }
                }

                return true;
            }

            if (mouseY >= CONTROLS_BOTTOM && mouseY <= this.height - TREE_BOTTOM_OFFSET) {
//#if MC < 12101
//$$
//#endif
                isDraggingTree = true;
                dragStartX = worldMouseX;
                dragStartY = worldMouseY;
                dragScrollStartX = scrollX;
                dragScrollStartY = scrollY;
                return true;
            }
        }
        return false;
    }

    @Override
//#if MC >= 12110 && MC < 260102
    public boolean mouseDragged(MouseButtonEvent click, double deltaX, double deltaY) {
//#elseif MC < 12110
    //$$ public boolean mouseDragged(
            //$$ double mouseX, double mouseY, int mouseButton, double deltaX, double deltaY) {
//#else
    //$$ public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
//#endif
        if (draggingVScrollbar) {
            int treeAreaTop = CONTROLS_BOTTOM;
            int treeAreaBottom = this.height - TREE_BOTTOM_OFFSET;
            int treeAreaHeight = treeAreaBottom - treeAreaTop;
            int trackH = treeAreaHeight;
            int thumbH =
                    Math.max(
                            SCROLLBAR_MIN_THUMB,
                            (int)
                                    ((double) treeAreaHeight
                                            / (totalTreeHeight + treeAreaHeight)
                                            * treeAreaHeight));
//#if MC >= 12110 && MC < 260102
            double delta = (click.y() - vScrollbarDragStartY) / (trackH - thumbH) * maxScrollY;
//#elseif MC < 12110
            //$$ double delta = (mouseY - vScrollbarDragStartY) / (trackH - thumbH) * maxScrollY;
//#else
            //$$ double delta = (event.y() - vScrollbarDragStartY) / (trackH - thumbH) * maxScrollY;
//#endif
//#if MC < 260400
            scrollY = Mth.clamp(vScrollStartValue + delta, 0, maxScrollY);
//#else
            //$$ scrollY = clampValue(vScrollStartValue + delta, 0, maxScrollY);
//#endif
            return true;
        }
        if (draggingHScrollbar) {
            int trackW = this.width;
            int thumbW =
                    Math.max(
                            SCROLLBAR_MIN_THUMB,
                            (int) ((double) this.width / (totalTreeWidth + this.width) * trackW));
            double delta =
//#if MC >= 12110 && MC < 260102
                    (click.x() - hScrollbarDragStartX)
//#elseif MC < 12110
                    //$$ (mouseX - hScrollbarDragStartX) / (trackW - thumbW) * (maxScrollX - minScrollX);
//#else
                    //$$ (event.x() - hScrollbarDragStartX)
//#endif
//#if MC >= 12110
                            / (trackW - thumbW)
                            * (maxScrollX - minScrollX);
//#endif
//#if MC < 260400
            scrollX = Mth.clamp(hScrollStartValue + delta, minScrollX, maxScrollX);
//#else
            //$$ scrollX = clampValue(hScrollStartValue + delta, minScrollX, maxScrollX);
//#endif
            return true;
        }
        if (isDraggingTree) {
            float zs = currentZoomScale();
//#if MC >= 12110 && MC < 260102
            double wx = zs != 1.0F ? click.x() / zs : click.x();
            double wy = zs != 1.0F ? (click.y() - CONTROLS_BOTTOM * (1.0F - zs)) / zs : click.y();
//#elseif MC < 12110
            //$$ double wx = zs != 1.0F ? mouseX / zs : mouseX;
            //$$ double wy = zs != 1.0F ? (mouseY - CONTROLS_BOTTOM * (1.0F - zs)) / zs : mouseY;
//#else
            //$$ double wx = zs != 1.0F ? event.x() / zs : event.x();
            //$$ double wy = zs != 1.0F ? (event.y() - CONTROLS_BOTTOM * (1.0F - zs)) / zs : event.y();
//#endif
//#if MC < 260400
            scrollX = Mth.clamp(dragScrollStartX - ((int) wx - dragStartX), minScrollX, maxScrollX);
            scrollY = Mth.clamp(dragScrollStartY - ((int) wy - dragStartY), 0, maxScrollY);
//#else
            //$$ scrollX =
                    //$$ clampValue(dragScrollStartX - ((int) wx - dragStartX), minScrollX, maxScrollX);
            //$$ scrollY = clampValue(dragScrollStartY - ((int) wy - dragStartY), 0, maxScrollY);
//#endif
            return true;
        }
//#if MC >= 12101
        // 长按放大镜拖动：位移超过阈值进入拖动，实时更新控件位置
//#endif
        if (searchDragPending && !searchDragging) {
//#if MC >= 12110 && MC < 260102
            double dx = click.x() - searchDragMouseDownX;
            double dy = click.y() - searchDragMouseDownY;
//#elseif MC < 12110
            //$$ double dx = mouseX - searchDragMouseDownX;
            //$$ double dy = mouseY - searchDragMouseDownY;
//#else
            //$$ double dx = event.x() - searchDragMouseDownX;
            //$$ double dy = event.y() - searchDragMouseDownY;
//#endif
            if (dx * dx + dy * dy > DRAG_THRESHOLD) {
                searchDragging = true;
                if (searchField != null) {
//#if MC >= 11904
                    searchField.setFocused(false);
//#else
                    //$$ this.setFocused(null);
//#endif
                }
            }
        }
        if (searchDragging) {
//#if MC >= 12110 && MC < 260102
            searchIconX = searchDragStartIconX + (int) (click.x() - searchDragMouseDownX);
            searchIconY = searchDragStartIconY + (int) (click.y() - searchDragMouseDownY);
//#elseif MC < 12110
            //$$ searchIconX = searchDragStartIconX + (int) (mouseX - searchDragMouseDownX);
            //$$ searchIconY = searchDragStartIconY + (int) (mouseY - searchDragMouseDownY);
//#else
            //$$ searchIconX = searchDragStartIconX + (int) (event.x() - searchDragMouseDownX);
            //$$ searchIconY = searchDragStartIconY + (int) (event.y() - searchDragMouseDownY);
//#endif
            clampSearchPosition();
            if (searchField != null) {
                searchField.setX(searchFieldX);
//#if MC >= 11904
                searchField.setY(searchFieldY);
//#else
                //$$ searchField.y = searchFieldY;
//#endif
            }
            return true;
        }
//#if MC >= 12110 && MC < 260102
        return super.mouseDragged(click, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent click) {
//#elseif MC < 12110
        //$$ return super.mouseDragged(mouseX, mouseY, mouseButton, deltaX, deltaY);
    //$$ }
//$$
    //$$ @Override
    //$$ public boolean mouseReleased(double mouseX, double mouseY, int mouseButton) {
//#else
        //$$ return super.mouseDragged(event, deltaX, deltaY);
    //$$ }
//$$
    //$$ @Override
    //$$ public boolean mouseReleased(MouseButtonEvent event) {
//#endif
        if (draggingVScrollbar) {
            draggingVScrollbar = false;
            return true;
        }
        if (draggingHScrollbar) {
            draggingHScrollbar = false;
            return true;
        }
        if (isDraggingTree) {
            isDraggingTree = false;
            return true;
        }
        if (searchDragPending || searchDragging) {
            if (!searchDragging) {
//#if MC >= 12101
                // 未拖动视为点击：切换搜索框显示/隐藏
//#endif
                searchVisible = !searchVisible;
                if (searchField != null) {
                    if (searchVisible) {
//#if MC < 260102
                        searchField.setVisible(true);
//#endif
//#if MC >= 11904
                        searchField.setFocused(true);
//#else
                        //$$ this.setFocused(searchField);
//#endif
//#if MC < 12101
                        //$$ searchField.moveCursorToEnd();
                    //$$ } else {
//#endif
//#if MC >= 12101
                        searchField.moveCursorToEnd(false);
                    } else {
//#elseif MC == 11701
                        //$$ this.setFocused(null);
//#endif
//#if MC >= 11904
                        searchField.setFocused(false);
//#endif
//#if MC < 260102
                        searchField.setVisible(false);
//#endif
                    }
                }
            }
            searchDragPending = false;
            searchDragging = false;
            return true;
        }
//#if MC < 12110
        //$$ return super.mouseReleased(mouseX, mouseY, mouseButton);
    //$$ }
//$$
    //$$ @Override
//#endif
//#if MC >= 12110 && MC < 260102
        return super.mouseReleased(click);
//#elseif MC < 12101
    //$$ public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
//#elseif MC >= 260102
        //$$ return super.mouseReleased(event);
//#endif
//#if MC >= 12110
    }

    @Override
//#endif
//#if MC >= 12101
    public boolean mouseScrolled(
            double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
//#endif
//#if MC < 260102
        // MaLiLib 会把按钮上的滚轮事件当成点击：鼠标位于顶部控制区时不向下分发，避免误触发按钮
        if (mouseY < CONTROLS_BOTTOM) {
            return true;
        }
//#endif
        if (mouseY >= CONTROLS_BOTTOM && mouseY <= this.height - TREE_BOTTOM_OFFSET) {
            float zs = currentZoomScale();
//#if MC >= 12101 && MC < 260400
            scrollX = Mth.clamp(scrollX - horizontalAmount * 20 / zs, minScrollX, maxScrollX);
            scrollY = Mth.clamp(scrollY - verticalAmount * 20 / zs, 0, maxScrollY);
//#elseif MC < 12101
            //$$ // 1.20.1 的滚轮事件只有纵向分量：按住 Shift 时视为横向滚动
            //$$ if (Screen.hasShiftDown()) {
                //$$ scrollX = Mth.clamp(scrollX - amount * 20 / zs, minScrollX, maxScrollX);
            //$$ } else {
                //$$ scrollY = Mth.clamp(scrollY - amount * 20 / zs, 0, maxScrollY);
            //$$ }
//#else
            //$$ scrollX = clampValue(scrollX - horizontalAmount * 20 / zs, minScrollX, maxScrollX);
            //$$ scrollY = clampValue(scrollY - verticalAmount * 20 / zs, 0, maxScrollY);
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
            if (searchVisible && searchField != null && searchField.isFocused()) {
                searchVisible = false;
//#if MC < 260102
                searchField.setVisible(false);
//#endif
//#if MC >= 11904
                searchField.setFocused(false);
//#else
                //$$ this.setFocused(null);
//#endif
                return true;
            }
            if (depthField != null && depthField.isFocused()) {
//#if MC >= 11904
                depthField.setFocused(false);
//#else
                //$$ this.setFocused(null);
//#endif
                applyDepthFromField();
                return true;
            }
            saveCollapseState();
//#if MC < 260200
            Minecraft.getInstance().setScreen(parent);
//#else
            //$$ Minecraft.getInstance().setScreenAndShow(parent);
//#endif
            return true;
        }
//#if MC >= 12110 && MC < 260102
        if (keyInput.key() == 257 || keyInput.key() == 335) { // Enter or NumPad Enter
//#elseif MC < 12110
        //$$ if (keyCode == 257 || keyCode == 335) { // Enter or NumPad Enter
//#elseif MC >= 260102 && MC < 260300
        //$$ if (event.key() == 257 || event.key() == 335) { // Enter or NumPad Enter
//#else
        //$$ if (event.key() == 40 || event.key() == 88) { // Enter / 小键盘Enter（26.3 SDL scancode：40/88）
//#endif
            if (searchVisible && searchField != null && searchField.isFocused()) {
                refreshSearchMatches();
                if (!searchMatches.isEmpty()) {
                    searchIndex = (searchIndex + 1) % searchMatches.size();
                    currentSearchMatch = searchMatches.get(searchIndex);
                    scrollToMatch(currentSearchMatch);
                }
                return true;
            }
            if (depthField != null && depthField.isFocused()) {
//#if MC >= 11904
                depthField.setFocused(false);
//#else
                //$$ this.setFocused(null);
//#endif
                applyDepthFromField();
                return true;
            }
        }
        if (depthField != null && depthField.isFocused()) {
//#if MC >= 12110 && MC < 260102
            if (depthField.keyPressed(keyInput)) {
//#elseif MC < 12110
            //$$ if (depthField.keyPressed(keyCode, scanCode, modifiers)) {
//#else
            //$$ if (depthField.keyPressed(event)) {
//#endif
                return true;
            }
        }
        if (searchVisible && searchField != null && searchField.isFocused()) {
//#if MC >= 12101
            // Ctrl+V 粘贴：支持把外部（聊天框、文本文件等）的中文/英文直接粘贴进搜索框
//#else
            //$$ // Ctrl+V paste: support pasting Chinese/English from external sources into the search
            //$$ // box
            //$$ long window = Minecraft.getInstance().getWindow().getWindow();
//#endif
//#if MC < 12110
            //$$ if (keyCode == GLFW.GLFW_KEY_V
//#endif
//#if MC >= 12110 && MC < 260102
            if (keyInput.key() == InputConstants.KEY_V
                    && InputConstants.isKeyDown(
                            Minecraft.getInstance().getWindow(), InputConstants.KEY_LCONTROL)) {
//#elseif MC < 12101
                    //$$ && GLFW.glfwGetKey(window, GLFW.GLFW_KEY_LEFT_CONTROL) == GLFW.GLFW_PRESS) {
//#elseif MC >= 12101 && MC < 12110
                    //$$ && GLFW.glfwGetKey(
                                    //$$ Minecraft.getInstance().getWindow().getWindow(),
                                    //$$ GLFW.GLFW_KEY_LEFT_CONTROL)
                            //$$ == GLFW.GLFW_PRESS) {
//#elseif MC == 260102
            //$$ if (event.key() == GLFW.GLFW_KEY_V && (event.modifiers() & 0x2) != 0) {
//#elseif MC >= 260300
            //$$ if (event.isPaste()) {
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260102 || MC == 260300 || MC == 260400
                String clip = Minecraft.getInstance().keyboardHandler.getClipboard();
                if (clip != null && !clip.isEmpty()) {
                    StringBuilder sb = new StringBuilder();
                    for (char c : clip.toCharArray()) {
                        if (c >= 32 && c != 127) sb.append(c);
                    }
                    String insert = sb.toString();
                    String before = searchField.getValue();
                    if (!insert.isEmpty() && before.length() < 32) {
                        if (insert.length() > 32 - before.length()) {
                            insert = insert.substring(0, 32 - before.length());
                        }
                        int pos = Math.min(searchField.getCursorPosition(), before.length());
                        String after = before.substring(0, pos) + insert + before.substring(pos);
                        searchField.setValue(after);
//#endif
//#if MC >= 12101 && MC < 260102
                        searchField.moveCursorTo(pos + insert.length(), false);
//#elseif MC < 12101
                        //$$ searchField.moveCursorTo(pos + insert.length());
//#elseif MC == 260102 || MC == 260300 || MC == 260400
                        //$$ searchField.setCursorPosition(pos + insert.length());
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260102 || MC == 260300 || MC == 260400
                    }
                }
                return true;
//#endif
//#if MC < 260200
            }
//#endif
//#if MC >= 12110 && MC < 260102
            if (searchField.keyPressed(keyInput)) {
//#elseif MC < 12110
            //$$ if (searchField.keyPressed(keyCode, scanCode, modifiers)) {
//#elseif MC == 260200
            //$$ if (event.key() == GLFW.GLFW_KEY_V) {
                //$$ long window = GLFW.glfwGetCurrentContext();
                //$$ boolean ctrl =
                        //$$ GLFW.glfwGetKey(window, GLFW.GLFW_KEY_LEFT_CONTROL) == GLFW.GLFW_PRESS
                                //$$ || GLFW.glfwGetKey(window, GLFW.GLFW_KEY_RIGHT_CONTROL)
                                        //$$ == GLFW.GLFW_PRESS;
                //$$ if (ctrl) {
                    //$$ String clip = Minecraft.getInstance().keyboardHandler.getClipboard();
                    //$$ if (clip != null && !clip.isEmpty()) {
                        //$$ StringBuilder sb = new StringBuilder();
                        //$$ for (char c : clip.toCharArray()) {
                            //$$ if (c >= 32 && c != 127) sb.append(c);
                        //$$ }
                        //$$ String insert = sb.toString();
                        //$$ String before = searchField.getValue();
                        //$$ if (!insert.isEmpty() && before.length() < 32) {
                            //$$ if (insert.length() > 32 - before.length()) {
                                //$$ insert = insert.substring(0, 32 - before.length());
                            //$$ }
                            //$$ int pos = Math.min(searchField.getCursorPosition(), before.length());
                            //$$ String after =
                                    //$$ before.substring(0, pos) + insert + before.substring(pos);
                            //$$ searchField.setValue(after);
                            //$$ searchField.setCursorPosition(pos + insert.length());
                        //$$ }
                    //$$ }
                    //$$ return true;
                //$$ }
//#endif
//#if MC >= 260200
            //$$ }
//#endif
//#if MC >= 260102
            //$$ if (searchField.keyPressed(event)) {
//#endif
                return true;
            }
            return true;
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
        if (searchVisible && searchField != null && searchField.isFocused()) {
//#if MC >= 12101 && MC < 260102
            // Ctrl 组合字符（如 Ctrl+V 产生的'v'）不写入搜索框，避免与快捷键处理重复
//#endif
//#if MC >= 12110 && MC < 260102
            if ((charInput.modifiers() & 0x2) != 0) {
//#elseif MC < 12110
            //$$ if ((modifiers & 0x2) != 0) {
//#elseif MC == 260102
//$$
//#endif
//#if MC >= 260102
            //$$ if (searchField.charTyped(event)) {
//#endif
                return true;
            }
//#if MC >= 12101 && MC < 260102
            // 与【查看材料列表】【原材料配置】界面一致：优先由组件自身处理字符
//#endif
//#if MC >= 12110 && MC < 260102
            if (searchField.charTyped(charInput)) {
//#elseif MC < 12110
            //$$ if (searchField.charTyped(chr, modifiers)) {
//#endif
//#if MC < 260102
                return true;
            }
//#endif
//#if MC >= 12101
            // 兜底：组件未处理时手动插入可见字符（覆盖中文等输入法提交码点）
//#else
            //$$ int cp = (int) chr;
//#endif
//#if MC >= 12110 && MC < 260102
            int cp = charInput.codepoint();
//#elseif MC >= 12101 && MC < 12110
            //$$ int cp = chr;
//#elseif MC >= 260102
            //$$ int cp = event.codepoint();
//#endif
            if (cp >= 32 && cp != 127 && searchField.getValue().length() < 32) {
                String before = searchField.getValue();
                int pos = Math.min(searchField.getCursorPosition(), before.length());
                String after =
                        before.substring(0, pos) + Character.toString(cp) + before.substring(pos);
                searchField.setValue(after);
//#if MC >= 12101 && MC < 260102
                searchField.moveCursorTo(pos + 1, false);
//#elseif MC < 12101
                //$$ searchField.moveCursorTo(pos + 1);
//#else
                //$$ searchField.setCursorPosition(pos + 1);
//#endif
            }
            return true;
        }
        if (depthField != null && depthField.isFocused()) {
//#if MC >= 12101

//#endif
//#if MC < 12110
            //$$ if (Character.isDigit(chr)) {
//#endif
//#if MC < 12101
//$$
//#endif
//#if MC >= 12110 && MC < 260102
            if (Character.isDigit(charInput.codepoint())) {
                if (depthField.charTyped(charInput)) {
//#elseif MC < 12110
                //$$ if (depthField.charTyped(chr, modifiers)) {
//#else
            //$$ if (Character.isDigit(event.codepoint())) {
                //$$ if (depthField.charTyped(event)) {
//#endif
                    return true;
                }
            }
            return true;
        }
//#if MC >= 12110 && MC < 260102
        return super.charTyped(charInput);
//#elseif MC < 12110
        //$$ return super.charTyped(chr, modifiers);
//#else
        //$$ return super.charTyped(event);
//#endif
    }

    private void applyDepthFromField() {
        if (depthField == null) return;
        try {
            int val = Integer.parseInt(depthField.getValue().trim());
//#if MC < 260400
            val = Mth.clamp(val, MIN_DEPTH, MAX_DEPTH);
//#else
            //$$ val = clampValue(val, MIN_DEPTH, MAX_DEPTH);
//#endif
            if (val != displayDepth) {
                displayDepth = val;
                depthField.setValue(String.valueOf(displayDepth));
                MaterialDataStore.setRawRecipeDepth(this.pathKey, displayDepth);
                MaterialDataStore.savePersistence();
                reanalyze();
            }
        } catch (NumberFormatException e) {
            depthField.setValue(String.valueOf(displayDepth));
        }
    }

    private void exportTreeAsJson() {
        String timestamp = new SimpleDateFormat("yyyy-MM-dd_HH.mm.ss").format(new Date());
        String baseName = schematicName.replaceAll("[^a-zA-Z0-9_\\u4e00-\\u9fa5]", "_");
        String filename = baseName + "-treetable-" + timestamp + ".json";
        Path exportPath = getTreeTableExportPath(filename);

        Set<String> collapsedPaths = new HashSet<>();
        for (NodeLayout root : rootLayouts) {
            collectCollapsedPaths(root, "", collapsedPaths);
        }

        try {
            Files.createDirectories(exportPath.getParent());
            try (BufferedWriter writer =
                    new BufferedWriter(
                            new OutputStreamWriter(
                                    new FileOutputStream(exportPath.toFile()),
                                    StandardCharsets.UTF_8))) {
                Gson gson = new GsonBuilder().setPrettyPrinting().create();
                JsonArray rootArray = new JsonArray();
                for (RecipeTreeNode root : treeRoots) {
                    rootArray.add(root.toJson(collapsedPaths));
                }
                String json = gson.toJson(rootArray);
                writer.write(json);
            }

            Minecraft client = Minecraft.getInstance();
            if (client.player != null) {
//#if MC < 260200
                Component link =
//#endif
//#if MC >= 11904 && MC < 260200
                        Component.literal(filename)
//#elseif MC == 11701
                        //$$ new TextComponent(filename)
//#endif
//#if MC < 260200
                                .withStyle(
                                        style ->
                                                style.withClickEvent(
//#endif
//#if MC >= 12108 && MC < 260102
                                                                new ClickEvent.OpenFile(
//#elseif MC < 12108
                                                                //$$ new ClickEvent(
                                                                        //$$ ClickEvent.Action.OPEN_FILE,
//#endif
//#if MC < 260102
                                                                        exportPath.toString()))
//#elseif MC == 260102
                                                                //$$ new ClickEvent.OpenFile(exportPath))
//#endif
//#if MC < 260200
                                                        .withUnderlined(true)
                                                        .withColor(0x55FFFF));
//#endif
//#if MC < 12101
                //$$ Component msg =
//#endif
//#if MC == 11701
                        //$$ new TranslatableComponent("litematlist.message.exported_tree").append(link);
//#elseif MC >= 11904 && MC < 12101
                        //$$ Component.translatable("litematlist.message.exported_tree").append(link);
//#elseif MC >= 260200
                //$$ Component link = Component.literal(filename);
//#endif
//#if MC >= 12101
                Component msg = Component.literal("§a配方树已导出为JSON: ").append(link);
//#endif
//#if MC < 260102
                client.player.displayClientMessage(msg, false);
//#else
                //$$ client.player.sendSystemMessage(msg);
//#endif
            }
        } catch (Exception e) {
            LitematListMod.LOGGER.error("导出配方树失败", e);
        }
    }

//#if MC >= 12101
    /**
     * 收集树状图的叶子节点（完全展开，折叠节点作为叶子）。
     * 每个叶子节点包含：物品ID、数量、配方说明。
     */
//#endif
    private List<String[]> collectLeafNodes() {
        List<String[]> leaves = new ArrayList<>();
        for (NodeLayout root : rootLayouts) {
            collectLeafNodesRecursive(root, leaves);
        }
        return leaves;
    }

    private void collectLeafNodesRecursive(NodeLayout layout, List<String[]> out) {
        if (layout.collapsed || layout.children.isEmpty()) {
//#if MC < 12101
//$$
//#endif
//#if MC >= 12101
            // 折叠节点或无子节点 = 叶子节点
//#elseif MC == 11701
            //$$ Item item = Registry.ITEM.get(ResourceLocation.tryParse(layout.node.itemId));
//#else
            //$$ Item item = BuiltInRegistries.ITEM.get(ResourceLocation.tryParse(layout.node.itemId));
//#endif
//#if MC == 12101
            //$$ Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(layout.node.itemId));
//#endif
//#if MC >= 12104 && MC < 12111
            Item item = BuiltInRegistries.ITEM.getValue(ResourceLocation.parse(layout.node.itemId));
//#elseif MC < 12104
            //$$ String itemName = item != null ? item.getDescription().getString() : layout.node.itemId;
//#elseif MC == 12111
            //$$ Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(layout.node.itemId));
//#endif
//#if MC >= 12104 && MC < 260102
            String itemName = item != null ? item.getName().getString() : layout.node.itemId;
//#elseif MC == 260102
            //$$ Item item =
                    //$$ BuiltInRegistries.ITEM
                            //$$ .get(Identifier.parse(layout.node.itemId))
                            //$$ .map(Holder::value)
                            //$$ .orElse(null);
//#elseif MC >= 260200
            //$$ var ref = BuiltInRegistries.ITEM.get(Identifier.parse(layout.node.itemId));
            //$$ Item item = ref.isPresent() ? ref.get().value() : null;
//#endif
//#if MC >= 260102
            //$$ String itemName =
                    //$$ item != null
//#endif
//#if MC == 260102
                            //$$ ? item.getName(new ItemStack(item)).getString()
//#elseif MC >= 260200
                            //$$ ? new ItemStack(item).getHoverName().getString()
//#endif
//#if MC >= 260102
                            //$$ : layout.node.itemId;
//#endif
            out.add(
                    new String[] {
                        layout.node.itemId,
                        itemName,
                        String.valueOf(layout.node.count),
                        layout.node.recipeType != null ? layout.node.recipeType : ""
                    });
        } else {
            for (NodeLayout child : layout.children) {
                collectLeafNodesRecursive(child, out);
            }
        }
    }

//#if MC >= 12101
    /** 导出为 TXT 格式（与 MaterialDetailScreen 格式一致） */
//#endif
    private void exportAsTxt() {
        try {
            String timestamp = new SimpleDateFormat("yyyy-MM-dd_HH.mm.ss").format(new Date());
            String filename =
                    "raw_materials_"
                            + schematicName.replaceAll("[^a-zA-Z0-9_\\u4e00-\\u9fa5]", "_")
                            + "_"
                            + timestamp
                            + ".txt";
            Path exportPath = getRawMaterialExportPath(filename);
            Files.createDirectories(exportPath.getParent());

            List<String[]> leaves = collectLeafNodes();
            try (BufferedWriter w =
                    new BufferedWriter(
                            new OutputStreamWriter(
                                    new FileOutputStream(exportPath.toFile()),
                                    StandardCharsets.UTF_8))) {
//#if MC >= 12101
                String title = "原理图'" + schematicName + "'原材料";
//#else
                //$$ String title = "原理图\'" + schematicName + "\'原材料";
//#endif
                w.write("+---------+-------+---------+");
                w.newLine();
                w.write("| " + TextWidthUtils.padToWidth(title, 25) + " |");
                w.newLine();
                w.write("+---------+-------+---------+");
                w.newLine();
                w.write("| Item    | Count | Recipe  |");
                w.newLine();
                w.write("+---------+-------+---------+");
                w.newLine();
                for (String[] leaf : leaves) {
                    String name = leaf[1];
                    if (TextWidthUtils.displayWidth(name) > 9)
                        name = TextWidthUtils.truncateByWidth(name, 9);
                    String recipe = leaf[3];
                    if (recipe.length() > 9) recipe = recipe.substring(0, 9);
                    w.write(String.format("| %-9s | %5s | %-9s |", name, leaf[2], recipe));
                    w.newLine();
                }
                w.write("+---------+-------+---------+");
                w.newLine();
            }

            sendExportMessage("TXT", filename, exportPath);
        } catch (Exception e) {
//#if MC >= 12101
            LitematListMod.LOGGER.error("导出TXT失败", e);
        }
    }

    /** 导出为 JSON 格式（与 MaterialDetailScreen 格式一致，仅叶子节点） */
//#else
            //$$ LitematListMod.LOGGER.error("瀵煎嚭TXT澶辫触", e);
        //$$ }
    //$$ }
//$$
//#endif
    private void exportAsJson() {
        try {
            String timestamp = new SimpleDateFormat("yyyy-MM-dd_HH.mm.ss").format(new Date());
            String filename =
                    "raw_materials_"
                            + schematicName.replaceAll("[^a-zA-Z0-9_\\u4e00-\\u9fa5]", "_")
                            + "_"
                            + timestamp
                            + ".json";
            Path exportPath = getRawMaterialExportPath(filename);
            Files.createDirectories(exportPath.getParent());

            List<String[]> leaves = collectLeafNodes();
            try (BufferedWriter w =
                    new BufferedWriter(
                            new OutputStreamWriter(
                                    new FileOutputStream(exportPath.toFile()),
                                    StandardCharsets.UTF_8))) {
                w.write("{");
                w.newLine();
                w.write("  \"Name\": \"" + MaterialListExporter.jsonEscape(schematicName) + "\",");
                w.newLine();
//#if MC >= 12101
                String title = "原理图'" + schematicName + "'原材料";
//#else
                //$$ String title = "原理图\'" + schematicName + "\'原材料";
//#endif
                w.write("  \"Title\": \"" + MaterialListExporter.jsonEscape(title) + "\",");
                w.newLine();
                w.write("  \"Multiplier\": 1,");
                w.newLine();
                String dateStr =
                        new SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss Z", Locale.ENGLISH)
                                .format(new Date());
                w.write("  \"Date\": \"" + dateStr + "\",");
                w.newLine();
                w.write("  \"Items\": [");
                w.newLine();
                boolean first = true;
                for (String[] leaf : leaves) {
                    if (!first) {
                        w.write(",");
                        w.newLine();
                    }
                    first = false;
                    w.write("    {");
                    w.write("\"Item\": \"" + MaterialListExporter.jsonEscape(leaf[0]) + "\", ");
                    w.write("\"Name\": \"" + MaterialListExporter.jsonEscape(leaf[1]) + "\", ");
                    w.write("\"Count\": " + leaf[2] + "");
                    if (!leaf[3].isEmpty()) {
                        w.write(
                                ", \"Recipe\": \""
                                        + MaterialListExporter.jsonEscape(leaf[3])
                                        + "\"");
                    }
                    w.write("}");
                }
                w.newLine();
                w.write("  ]");
                w.newLine();
                w.write("}");
                w.newLine();
            }

            sendExportMessage("JSON", filename, exportPath);
        } catch (Exception e) {
//#if MC >= 12101
            LitematListMod.LOGGER.error("导出JSON失败", e);
        }
    }

    /** 导出为 CSV 格式（与 MaterialDetailScreen 格式一致） */
//#else
            //$$ LitematListMod.LOGGER.error("瀵煎嚭JSON澶辫触", e);
        //$$ }
    //$$ }
//$$
//#endif
    private void exportAsCsv() {
        try {
            String timestamp = new SimpleDateFormat("yyyy-MM-dd_HH.mm.ss").format(new Date());
            String filename =
                    "raw_materials_"
                            + schematicName.replaceAll("[^a-zA-Z0-9_\\u4e00-\\u9fa5]", "_")
                            + "_"
                            + timestamp
                            + ".csv";
            Path exportPath = getRawMaterialExportPath(filename);
            Files.createDirectories(exportPath.getParent());

            List<String[]> leaves = collectLeafNodes();
            try (BufferedWriter w =
                    new BufferedWriter(
                            new OutputStreamWriter(
                                    new FileOutputStream(exportPath.toFile()),
                                    StandardCharsets.UTF_8))) {
                w.write("Item,Name,Count,Recipe");
                w.newLine();
                for (String[] leaf : leaves) {
                    String[] escaped = new String[leaf.length];
                    for (int i = 0; i < leaf.length; i++) {
                        if (leaf[i].contains(",")
                                || leaf[i].contains("\"")
                                || leaf[i].contains("\r")
                                || leaf[i].contains("\n")) {
                            escaped[i] = "\"" + leaf[i].replace("\"", "\"\"") + "\"";
                        } else {
                            escaped[i] = leaf[i];
                        }
                    }
                    w.write(String.join(",", escaped));
                    w.newLine();
                }
            }

            sendExportMessage("CSV", filename, exportPath);
        } catch (Exception e) {
//#if MC >= 12101
            LitematListMod.LOGGER.error("导出CSV失败", e);
//#else
            //$$ LitematListMod.LOGGER.error("瀵煎嚭CSV澶辫触", e);
//#endif
        }
    }

    private void sendExportMessage(String fmt, String filename, Path exportPath) {
        Minecraft client = Minecraft.getInstance();
        if (client.player != null) {
//#if MC < 260200
            Component link =
//#endif
//#if MC >= 11904 && MC < 260200
                    Component.literal(filename)
//#elseif MC == 11701
                    //$$ new TextComponent(filename)
//#endif
//#if MC < 260200
                            .withStyle(
                                    style ->
                                            style.withClickEvent(
//#endif
//#if MC >= 12108 && MC < 260102
                                                            new ClickEvent.OpenFile(
//#elseif MC < 12108
                                                            //$$ new ClickEvent(
                                                                    //$$ ClickEvent.Action.OPEN_FILE,
//#endif
//#if MC < 260102
                                                                    exportPath.toString()))
//#elseif MC == 260102
                                                            //$$ new ClickEvent.OpenFile(exportPath))
//#endif
//#if MC < 260200
                                                    .withUnderlined(true)
                                                    .withColor(0x55FFFF));
//#endif
//#if MC < 260102
            client.player.displayClientMessage(
//#endif
//#if MC == 11701
                    //$$ new TranslatableComponent("litematlist.message.exported_raw", fmt).append(link),
//#elseif MC >= 11904 && MC < 12101
                    //$$ Component.translatable("litematlist.message.exported_raw", fmt).append(link),
//#endif
//#if MC >= 12101 && MC < 260102
                    Component.literal("§a原材料已导出为" + fmt + ": ").append(link), false);
//#elseif MC < 12101
                    //$$ false);
//#elseif MC >= 260200
            //$$ Component link = Component.literal(filename);
//#endif
//#if MC >= 260102
            //$$ client.player.sendSystemMessage(
                    //$$ Component.literal("§a原材料已导出为" + fmt + ": ").append(link));
//#endif
        }
    }

    private static ItemStack getRecipeStationItem(String recipeType) {
        return switch (recipeType) {
            case "crafting_shaped", "crafting_shapeless" -> new ItemStack(Items.CRAFTING_TABLE);
            case "smelting" -> new ItemStack(Items.FURNACE);
            case "stonecutting" -> new ItemStack(Items.STONECUTTER);
            case "smithing" -> new ItemStack(Items.SMITHING_TABLE);
            default -> null;
        };
    }

//#if MC >= 12101
    /**
     * 打开通配物品替换选择器，允许玩家将通配物品替换为同类物品。
     */
//#endif
    private void openWildcardReplacement(NodeLayout layout) {
        String itemId = layout.node.itemId;
        String parentId = layout.parentItemId;
        final double savedScrollX = this.scrollX;
        final double savedScrollY = this.scrollY;
//#if MC >= 12101
        // 收集同类物品（相同物品标签组）
//#else
//$$
//#endif
        Set<Item> compatibleItems = getCompatibleItems(itemId);
        goingToSubScreen = true;
        Minecraft.getInstance()
//#if MC < 260200
                .setScreen(
//#else
                //$$ .setScreenAndShow(
//#endif
                        new BlockPickerScreen(
                                this,
                                selectedItem -> {
//#if MC >= 11904
                                    String newId =
                                            BuiltInRegistries.ITEM.getKey(selectedItem).toString();
//#else
                                    //$$ String newId = Registry.ITEM.getKey(selectedItem).toString();
//#endif

                                    if (syncReplacementEnabled) {
//#if MC >= 12101
                                        // 全局同步替换：所有相同子材料都被替换
//#else
//$$
//#endif
                                        RawMaterialTreeAnalyzer.setWildcardReplacement(
                                                itemId, newId);
                                    } else {
//#if MC >= 12101
                                        // 仅当前上下文替换：只替换当前父物品下的子材料
//#else
//$$
//#endif
                                        String effectiveParentId =
                                                parentId != null ? parentId : itemId;
                                        RawMaterialTreeAnalyzer.setContextWildcardReplacement(
                                                effectiveParentId, itemId, newId);
                                    }
//#if MC < 12101
//$$
                                    //$$ boolean isBookshelfChain =
                                            //$$ "minecraft:chiseled_bookshelf".equals(parentId);
                                    //$$ if (!isBookshelfChain && parentId != null) {
//$$
                                        //$$ String grandparentId = layout.getGrandparentItemId();
                                        //$$ isBookshelfChain =
                                                //$$ "minecraft:chiseled_bookshelf"
                                                        //$$ .equals(grandparentId);
                                    //$$ }
                                    //$$ if (isBookshelfChain) {
                                        //$$ if (itemId.endsWith("_planks")) {
//$$
                                            //$$ String linkedSlab = itemId.replace("_planks", "_slab");
                                            //$$ String newSlab = newId.replace("_planks", "_slab");
                                            //$$ if (syncReplacementEnabled) {
                                                //$$ RawMaterialTreeAnalyzer.setWildcardReplacement(
                                                        //$$ linkedSlab, newSlab);
                                            //$$ } else {
                                                //$$ RawMaterialTreeAnalyzer
                                                        //$$ .setContextWildcardReplacement(
                                                                //$$ parentId, linkedSlab, newSlab);
                                            //$$ }
                                        //$$ } else if (itemId.endsWith("_slab")) {
//$$
                                            //$$ String linkedPlank = itemId.replace("_slab", "_planks");
                                            //$$ String newPlank = newId.replace("_slab", "_planks");
                                            //$$ if (syncReplacementEnabled) {
                                                //$$ RawMaterialTreeAnalyzer.setWildcardReplacement(
                                                        //$$ linkedPlank, newPlank);
                                            //$$ } else {
                                                //$$ RawMaterialTreeAnalyzer
                                                        //$$ .setContextWildcardReplacement(
                                                                //$$ parentId, linkedPlank, newPlank);
                                            //$$ }
                                        //$$ }
                                    //$$ }
//#endif
                                    hasPendingChanges = true;
//#if MC >= 12101
                                    // 强制重分析配方树，确保替换立即生效
//#else
//$$
//#endif
                                    loadOrAnalyze();

                                    this.scrollX =
//#if MC < 260400
                                            Mth.clamp(
//#else
                                            //$$ clampValue(
//#endif
                                                    savedScrollX, this.minScrollX, this.maxScrollX);
//#if MC < 260200
                                    this.scrollY = Math.min(savedScrollY, this.maxScrollY);
//#elseif MC >= 260200 && MC < 260400
                                    //$$ this.scrollY = Mth.clamp(savedScrollY, 0, this.maxScrollY);
//#else
                                    //$$ this.scrollY = clampValue(savedScrollY, 0, this.maxScrollY);
//#endif
                                },
                                compatibleItems));
    }

//#if MC >= 12101
    /**
     * 获取与指定物品兼容的同类物品集合（基于物品标签组）。
     * 例如：橡木木板 → 所有木板变种，石剑 → 所有石质工具等。
     */
//#endif
    private Set<Item> getCompatibleItems(String itemId) {
        Set<Item> collected = new LinkedHashSet<>();
//#if MC >= 12104 && MC < 12111
        Item targetItem = BuiltInRegistries.ITEM.getValue(ResourceLocation.parse(itemId));
//#elseif MC == 11701
        //$$ Item targetItem = Registry.ITEM.get(ResourceLocation.tryParse(itemId));
//#elseif MC >= 11904 && MC < 12101
        //$$ Item targetItem = BuiltInRegistries.ITEM.get(ResourceLocation.tryParse(itemId));
//#elseif MC == 12101
        //$$ Item targetItem = BuiltInRegistries.ITEM.get(ResourceLocation.parse(itemId));
//#elseif MC == 12111
        //$$ Item targetItem = BuiltInRegistries.ITEM.getValue(Identifier.parse(itemId));
//#elseif MC == 260102
        //$$ Item targetItem =
                //$$ BuiltInRegistries.ITEM
                        //$$ .get(Identifier.parse(itemId))
                        //$$ .map(Holder::value)
                        //$$ .orElse(null);
//#else
        //$$ Item targetItem = BuiltInRegistries.ITEM.getOptional(Identifier.parse(itemId)).orElse(null);
//#endif
        if (targetItem == null) return collected;

//#if MC >= 12101
        // 策略1：查找物品所属的标签，收集同标签物品
//#elseif MC == 11701
        //$$ // 1.17.1：标签体系为 TagGroup（1.18.2 起才有 Registry.getEntryList/streamTags）
        //$$ var tagWorld = Minecraft.getInstance().level;
        //$$ if (tagWorld != null) {
            //$$ TagCollection<Item> itemTags =
                    //$$ tagWorld.getTagManager().getOrEmpty(Registry.ITEM_REGISTRY);
            //$$ for (ResourceLocation tagId : itemTags.getMatchingTags(targetItem)) {
                //$$ Tag<Item> tag = itemTags.getTag(tagId);
                //$$ if (tag != null) {
                    //$$ collected.addAll(tag.getValues());
                //$$ }
//#endif
//#if MC >= 11904
        var registry =
                Minecraft.getInstance().level != null
                        ? Minecraft.getInstance().level.registryAccess()
                        : null;
        if (registry != null) {
//#endif
//#if MC >= 12104
            var itemTags = registry.lookup(Registries.ITEM);
//#elseif MC >= 11904 && MC < 12104
            //$$ var itemTags = registry.registry(Registries.ITEM);
//#endif
//#if MC >= 11904
            if (itemTags.isPresent()) {
                var tagRegistry = itemTags.get();
                tagRegistry
//#endif
//#if MC >= 12101 && MC < 260200
                        .getTags()
//#elseif MC >= 11904 && MC < 12101
                        //$$ .getTagNames()
//#elseif MC >= 260200
                        //$$ .listTags()
//#endif
//#if MC >= 11904
                        .forEach(
//#endif
//#if MC == 11904 || MC == 12001 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
                                tag -> {
//#endif
//#if MC >= 11904 && MC < 12101
                                    //$$ var tagEntries = tagRegistry.getTag(tag);
                                    //$$ if (tagEntries.isPresent()) {
                                        //$$ boolean contains =
                                                //$$ tagEntries.get().stream()
                                                        //$$ .anyMatch(e -> e.value() == targetItem);
                                        //$$ if (contains) {
                                            //$$ tagEntries.get().forEach(e -> collected.add(e.value()));
                                        //$$ }
                                    //$$ }
                                //$$ });
//#endif
//#if MC < 12101
            //$$ }
        //$$ }
//$$
//#elseif MC == 12101
                                //$$ pair -> {
                                    //$$ var tag = pair.getSecond();
//#endif
//#if MC >= 12101
                                    boolean contains = false;
                                    for (var entry : tag) {
                                        if (entry.value() == targetItem) {
                                            contains = true;
                                            break;
                                        }
                                    }
                                    if (contains) {
                                        for (var entry : tag) {
                                            collected.add(entry.value());
                                        }
                                    }
                                });
            }
        }

        // 策略2：如果没有找到同类物品，至少包含目标物品自身
//#endif
        if (collected.isEmpty()) {
            collected.add(targetItem);
        }

//#if MC >= 12101
        // 策略2.5：显式添加同类物品（标签查找可能遗漏的变种）
//#endif
        addExplicitCompatibleItems(collected, itemId);

//#if MC >= 12101
        // 策略3：按物品类型过滤，避免跨类型混入（如羊毛替换页面显示所有染色物品）
//#endif
        Set<Item> filtered = filterByItemType(collected, itemId);
        return filtered;
    }

//#if MC >= 12101
    /**
     * 显式添加同类物品（标签查找可能遗漏的变种）。
     * 例如：圆石和黑石在同一标签，但深板岩圆石可能不在，需要显式添加。
     */
//#endif
    private void addExplicitCompatibleItems(Set<Item> collected, String itemId) {
//#if MC >= 12101
        // 圆石类：确保深板岩圆石和黑石都在列表中
//#endif
        if (itemId.equals("minecraft:cobblestone")
                || itemId.equals("minecraft:blackstone")
                || itemId.equals("minecraft:cobbled_deepslate")) {
            addItemById(collected, "minecraft:cobblestone");
            addItemById(collected, "minecraft:blackstone");
            addItemById(collected, "minecraft:cobbled_deepslate");
        }

        if (itemId.equals("minecraft:sand") || itemId.equals("minecraft:gravel")) {
            addItemById(collected, "minecraft:sand");
            addItemById(collected, "minecraft:gravel");
        }

        if (itemId.equals("minecraft:coal") || itemId.equals("minecraft:charcoal")) {
            addItemById(collected, "minecraft:coal");
            addItemById(collected, "minecraft:charcoal");
//#if MC == 12110
        }
        // 收纳袋（无色 + 16色），确保17色家族完整（标签查找可能遗漏部分变种）
        if (itemId.equals("minecraft:bundle") || itemId.endsWith("_bundle")) {
            for (Item item : BuiltInRegistries.ITEM) {
                String id = BuiltInRegistries.ITEM.getKey(item).toString();
                if (id.equals("minecraft:bundle") || id.endsWith("_bundle")) {
                    collected.add(item);
                }
            }
        }
        // 苔藓/藤蔓互替（苔石、苔石砖的溯源配方）
        if (itemId.equals("minecraft:moss_block") || itemId.equals("minecraft:vine")) {
            addItemById(collected, "minecraft:moss_block");
            addItemById(collected, "minecraft:vine");
//#endif
        }
//#if MC >= 12108
        // 鸡蛋（1.21.5+ 共 3 种，用于蛋糕配方，互相通配）
        if (itemId.equals("minecraft:egg")
                || itemId.equals("minecraft:brown_egg")
                || itemId.equals("minecraft:blue_egg")) {
            addItemById(collected, "minecraft:egg");
            addItemById(collected, "minecraft:brown_egg");
            addItemById(collected, "minecraft:blue_egg");
        }
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12111 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
        //$$ // 收纳袋（无色 + 16色），确保17色家族完整（标签查找可能遗漏部分变种）
        //$$ if (itemId.equals("minecraft:bundle") || itemId.endsWith("_bundle")) {
//#endif
//#if MC == 11701
            //$$ for (Item item : Registry.ITEM) {
                //$$ String id = Registry.ITEM.getKey(item).toString();
//#elseif MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12111 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
            //$$ for (Item item : BuiltInRegistries.ITEM) {
                //$$ String id = BuiltInRegistries.ITEM.getKey(item).toString();
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12111 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
                //$$ if (id.equals("minecraft:bundle") || id.endsWith("_bundle")) {
                    //$$ collected.add(item);
                //$$ }
            //$$ }
        //$$ }
        //$$ // 苔藓/藤蔓互替（苔石、苔石砖的溯源配方）
        //$$ if (itemId.equals("minecraft:moss_block") || itemId.equals("minecraft:vine")) {
            //$$ addItemById(collected, "minecraft:moss_block");
            //$$ addItemById(collected, "minecraft:vine");
        //$$ }
//#endif
    }

    private void addItemById(Set<Item> collected, String itemId) {
//#if MC >= 12104 && MC < 12111
        Item item = BuiltInRegistries.ITEM.getValue(ResourceLocation.parse(itemId));
//#elseif MC == 11701
        //$$ Item item = Registry.ITEM.get(ResourceLocation.tryParse(itemId));
//#elseif MC >= 11904 && MC < 12101
        //$$ Item item = BuiltInRegistries.ITEM.get(ResourceLocation.tryParse(itemId));
//#elseif MC == 12101
        //$$ Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(itemId));
//#elseif MC == 12111
        //$$ Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(itemId));
//#elseif MC == 260102
        //$$ Item item =
                //$$ BuiltInRegistries.ITEM
                        //$$ .get(Identifier.parse(itemId))
                        //$$ .map(Holder::value)
                        //$$ .orElse(null);
//#else
        //$$ Item item = BuiltInRegistries.ITEM.getOptional(Identifier.parse(itemId)).orElse(null);
//#endif
        if (item != null) {
            collected.add(item);
        }
    }

//#if MC >= 12101
    /**
     * 按物品类型过滤，只保留与目标物品同类型的变种。
     * 例如：羊毛只保留 _wool 结尾的，木板只保留 _planks 结尾的。
     */
//#endif
    private Set<Item> filterByItemType(Set<Item> items, String itemId) {
        String typeSuffix = null;
        if (itemId.endsWith("_wool")) typeSuffix = "_wool";
        else if (itemId.endsWith("_planks")) typeSuffix = "_planks";
        else if (itemId.endsWith("_slab")) typeSuffix = "_slab";
        else if (itemId.endsWith("_bed")) typeSuffix = "_bed";
        else if (itemId.equals("minecraft:bundle") || itemId.endsWith("_bundle"))
            typeSuffix = "_bundle";
        else if (itemId.endsWith("_leaves")
                || itemId.equals("minecraft:azalea_leaves")
                || itemId.equals("minecraft:flowering_azalea_leaves")) typeSuffix = "_leaves";
        else if (itemId.startsWith("minecraft:wooden_")) typeSuffix = "wooden_";
        else if (itemId.startsWith("minecraft:stone_")) typeSuffix = "stone_";
        else if (itemId.equals("minecraft:cobblestone")
                || itemId.equals("minecraft:blackstone")
                || itemId.equals("minecraft:cobbled_deepslate")) typeSuffix = "cobblestone_like";
        else if (itemId.equals("minecraft:sand") || itemId.equals("minecraft:gravel"))
            typeSuffix = "sand_gravel";
        else if (itemId.equals("minecraft:moss_block") || itemId.equals("minecraft:vine"))
            typeSuffix = "moss_vine";
//#if MC >= 260102
        //$$ else if (RawMaterialTreeAnalyzer.isLogFamily(itemId)) typeSuffix = "log_family";
//#endif
//#if MC >= 12108
        else if (itemId.equals("minecraft:egg")
                || itemId.equals("minecraft:brown_egg")
                || itemId.equals("minecraft:blue_egg")) typeSuffix = "egg_family";
//#endif
//#if MC < 260102
        else if (RawMaterialTreeAnalyzer.isLogFamily(itemId)) typeSuffix = "log_family";
//#endif

        if (typeSuffix == null) return items;
//#if MC >= 12101

//#endif
        Set<Item> filtered = new LinkedHashSet<>();
        for (Item item : items) {
//#if MC >= 11904
            String id = BuiltInRegistries.ITEM.getKey(item).toString();
//#else
            //$$ String id = Registry.ITEM.getKey(item).toString();
//#endif
            if (typeSuffix.equals("wooden_") && id.startsWith("minecraft:wooden_")) {
                filtered.add(item);
            } else if (typeSuffix.equals("stone_") && id.startsWith("minecraft:stone_")) {
                filtered.add(item);
            } else if (typeSuffix.equals("cobblestone_like")
                    && (id.equals("minecraft:cobblestone")
                            || id.equals("minecraft:blackstone")
                            || id.equals("minecraft:cobbled_deepslate"))) {
                filtered.add(item);
            } else if (typeSuffix.equals("sand_gravel")
                    && (id.equals("minecraft:sand") || id.equals("minecraft:gravel"))) {
                filtered.add(item);
            } else if (typeSuffix.equals("moss_vine")
                    && (id.equals("minecraft:moss_block") || id.equals("minecraft:vine"))) {
                filtered.add(item);
//#if MC >= 260102
            //$$ } else if (typeSuffix.equals("log_family") && RawMaterialTreeAnalyzer.isLogFamily(id)) {
                //$$ filtered.add(item);
//#endif
//#if MC >= 12108
            } else if (typeSuffix.equals("egg_family")
                    && (id.equals("minecraft:egg")
                            || id.equals("minecraft:brown_egg")
                            || id.equals("minecraft:blue_egg"))) {
                // 鸡蛋家族：仅 1.21.5+ 的 3 种鸡蛋互相替换（避免混入海龟蛋、龙蛋等）
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111 || MC == 260200 || MC == 260300 || MC == 260400
                filtered.add(item);
//#endif
//#if MC < 260102
            } else if (typeSuffix.equals("log_family") && RawMaterialTreeAnalyzer.isLogFamily(id)) {
                // 原木家族：只有原木/木头/菌柄/菌核互相替换（标签查找会带上树叶、疣块等，需过滤）
//#endif
//#if MC < 260200
                filtered.add(item);
//#endif
            } else if (typeSuffix.equals("_leaves") && id.endsWith("_leaves")) {
                filtered.add(item);
            } else if (typeSuffix.equals("_bundle")
                    && (id.equals("minecraft:bundle") || id.endsWith("_bundle"))) {
                // 收纳袋家族：无色 bundle + 16色 *_bundle（与羊毛同为染色通配，避免混入其他可染色物品）
                filtered.add(item);
            } else if (typeSuffix.startsWith("_") && id.endsWith(typeSuffix)) {
//#if MC >= 11904
                // 半砖特殊处理：只保留木板半砖（对应木板存在的才是木板半砖）
//#endif
                if (typeSuffix.equals("_slab")) {
//#if MC < 12101
//$$
//#endif
                    String plankId = id.replace("_slab", "_planks");
//#if MC >= 12101 && MC < 12111
                    if (BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(plankId))) {
//#elseif MC == 11701
                    //$$ if (Registry.ITEM.containsKey(ResourceLocation.tryParse(plankId))) {
//#elseif MC >= 11904 && MC < 12101
                    //$$ if (BuiltInRegistries.ITEM.containsKey(ResourceLocation.tryParse(plankId))) {
//#elseif MC >= 12111 && MC < 260200
                    //$$ if (BuiltInRegistries.ITEM.containsKey(Identifier.parse(plankId))) {
//#else
                    //$$ if (BuiltInRegistries.ITEM.getOptional(Identifier.parse(plankId)).isPresent()) {
//#endif
                        filtered.add(item);
                    }
                } else {
                    filtered.add(item);
                }
            }
        }
        return filtered.isEmpty() ? items : filtered;
    }

//#if MC >= 12101
    /**
     * 按创造模式物品栏顺序对 treeRoots 排序。
     */
//#endif
    private void sortByCreativeOrder() {
        Map<String, Integer> sortOrder = buildCreativeSortOrder();
        treeRoots.sort(
                (a, b) -> {
                    int orderA = sortOrder.getOrDefault(a.itemId, Integer.MAX_VALUE);
                    int orderB = sortOrder.getOrDefault(b.itemId, Integer.MAX_VALUE);
                    return Integer.compare(orderA, orderB);
                });
    }

//#if MC >= 12101
    /**
     * 构建创造模式物品栏排序映射：物品ID → 排序位置。
     */
//#endif
    private Map<String, Integer> buildCreativeSortOrder() {
        Map<String, Integer> order = new LinkedHashMap<>();
//#if MC < 12001
//$$
//#endif
//#if MC >= 12001
        Minecraft client = Minecraft.getInstance();
        if (client.level == null) return order;

//#elseif MC == 11701
        //$$ // 1.18.2：物品组为静态数组（ItemGroup.GROUPS），物品列表通过 appendStacks 填充
//#else
        //$$ // 1.19.4：物品组为静态列表（ItemGroups.getGroups()），无 ITEM_GROUP 注册表
//#endif
//#if MC >= 12104
        var registry = client.level.registryAccess().lookup(Registries.CREATIVE_MODE_TAB);
//#elseif MC >= 12001 && MC < 12104
        //$$ var registry = client.level.registryAccess().registry(Registries.CREATIVE_MODE_TAB);
//#endif
//#if MC >= 12001
        if (registry.isEmpty()) return order;

//#endif
        int groupIndex = 0;
//#if MC >= 12001
        for (var group : registry.get()) {
//#elseif MC == 11701
        //$$ for (CreativeModeTab group : CreativeModeTab.TABS) {
            //$$ NonNullList<ItemStack> stacks = NonNullList.create();
            //$$ group.fillItemList(stacks);
//#else
        //$$ for (CreativeModeTab group : CreativeModeTabs.allTabs()) {
//#endif
            int itemIndex = 0;
//#if MC >= 11904
            for (ItemStack stack : group.getDisplayItems()) {
                String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
//#else
            //$$ for (ItemStack stack : stacks) {
                //$$ String id = Registry.ITEM.getKey(stack.getItem()).toString();
//#endif
                if (!order.containsKey(id)) {
                    order.put(id, groupIndex * 10000 + itemIndex);
                }
                itemIndex++;
            }
            groupIndex++;
        }
        return order;
    }

//#if MC >= 12001 && MC < 260102
    private void renderScrollbars(GuiGraphics ctx, int mouseX, int mouseY) {
//#elseif MC < 12001
    //$$ private void renderScrollbars(PoseStack matrices, int mouseX, int mouseY) {
//#elseif MC == 260102
    //$$ private void renderScrollbars(GuiContext ctx, int mouseX, int mouseY) {
//#else
    //$$ private void renderScrollbars(GuiGraphicsExtractor drawContext, int mouseX, int mouseY) {
//#endif
        int treeAreaTop = CONTROLS_BOTTOM;
        int treeAreaBottom = this.height - TREE_BOTTOM_OFFSET;
        int treeAreaHeight = treeAreaBottom - treeAreaTop;
        int treeAreaWidth = this.width;

        if (maxScrollY > 0) {
            int trackX = this.width - SCROLLBAR_THICKNESS - 2;
            int trackY = treeAreaTop;
            int trackH = treeAreaHeight;

//#if MC >= 12001 && MC < 260200
            ctx.fill(trackX, trackY, trackX + SCROLLBAR_THICKNESS, trackY + trackH, 0x30FFFFFF);
//#elseif MC < 12001
            //$$ GuiComponent.fill(
                    //$$ matrices,
                    //$$ trackX,
                    //$$ trackY,
                    //$$ trackX + SCROLLBAR_THICKNESS,
                    //$$ trackY + trackH,
                    //$$ 0x30FFFFFF);
//#else
            //$$ drawContext.fill(
                    //$$ trackX, trackY, trackX + SCROLLBAR_THICKNESS, trackY + trackH, 0x30FFFFFF);
//#endif

            int thumbH =
                    Math.max(
                            SCROLLBAR_MIN_THUMB,
                            (int)
                                    ((double) treeAreaHeight
                                            / (totalTreeHeight + treeAreaHeight)
                                            * treeAreaHeight));
            int thumbY = trackY + (int) ((double) scrollY / maxScrollY * (trackH - thumbH));
            int thumbColor = draggingVScrollbar ? 0xA0FFFFFF : 0x60FFFFFF;
            if (!draggingVScrollbar
                    && mouseX >= trackX
                    && mouseX < trackX + SCROLLBAR_THICKNESS
                    && mouseY >= thumbY
                    && mouseY < thumbY + thumbH) {
                thumbColor = 0x80FFFFFF;
            }
//#if MC >= 12001 && MC < 260200
            ctx.fill(trackX, thumbY, trackX + SCROLLBAR_THICKNESS, thumbY + thumbH, thumbColor);
//#elseif MC < 12001
            //$$ GuiComponent.fill(
                    //$$ matrices,
                    //$$ trackX,
                    //$$ thumbY,
                    //$$ trackX + SCROLLBAR_THICKNESS,
                    //$$ thumbY + thumbH,
                    //$$ thumbColor);
//#else
            //$$ drawContext.fill(
                    //$$ trackX, thumbY, trackX + SCROLLBAR_THICKNESS, thumbY + thumbH, thumbColor);
//#endif
        }

        if (maxScrollX > minScrollX) {
            int hScrollbarHeight = 4;
            int trackY = this.height - hScrollbarHeight;
            int trackX = 0;
            int trackW = treeAreaWidth;

//#if MC >= 12001 && MC < 260200
            ctx.fill(trackX, trackY, trackX + trackW, trackY + hScrollbarHeight, 0x30FFFFFF);
//#elseif MC < 12001
            //$$ GuiComponent.fill(
                    //$$ matrices,
                    //$$ trackX,
                    //$$ trackY,
                    //$$ trackX + trackW,
                    //$$ trackY + hScrollbarHeight,
                    //$$ 0x30FFFFFF);
//#else
            //$$ drawContext.fill(
                    //$$ trackX, trackY, trackX + trackW, trackY + hScrollbarHeight, 0x30FFFFFF);
//#endif

            int thumbW =
                    Math.max(
                            SCROLLBAR_MIN_THUMB,
                            (int)
                                    ((double) treeAreaWidth
                                            / (totalTreeWidth + treeAreaWidth)
                                            * trackW));
            int thumbX =
                    trackX
                            + (int)
                                    ((scrollX - minScrollX)
                                            / (maxScrollX - minScrollX)
                                            * (trackW - thumbW));
            int thumbColor = draggingHScrollbar ? 0xA0FFFFFF : 0x60FFFFFF;
            if (!draggingHScrollbar
                    && mouseX >= thumbX
                    && mouseX < thumbX + thumbW
                    && mouseY >= trackY
                    && mouseY < trackY + hScrollbarHeight) {
                thumbColor = 0x80FFFFFF;
            }
//#if MC >= 12001 && MC < 260200
            ctx.fill(thumbX, trackY, thumbX + thumbW, trackY + hScrollbarHeight, thumbColor);
//#elseif MC < 12001
            //$$ GuiComponent.fill(
                    //$$ matrices,
                    //$$ thumbX,
                    //$$ trackY,
                    //$$ thumbX + thumbW,
                    //$$ trackY + hScrollbarHeight,
                    //$$ thumbColor);
//#else
            //$$ drawContext.fill(
                    //$$ thumbX, trackY, thumbX + thumbW, trackY + hScrollbarHeight, thumbColor);
//#endif
        }
    }

//#if MC >= 12101
    /**
     * 计算树中总物品项数和原材料项数。
     * @return [总物品项数, 原材料项数]
     */
//#endif
    private int[] countNodes() {
        int totalItems = 0;
        int rawMaterials = 0;
        for (NodeLayout root : rootLayouts) {
            int[] counts = countNodesRecursive(root);
            totalItems += counts[0];
            rawMaterials += counts[1];
        }
        return new int[] {totalItems, rawMaterials};
    }

    private int[] countNodesRecursive(NodeLayout layout) {
        int totalItems = 1;
        int rawMaterials = layout.node.isLeaf() ? 1 : 0;
        if (!layout.collapsed) {
            for (NodeLayout child : layout.children) {
                int[] childCounts = countNodesRecursive(child);
                totalItems += childCounts[0];
                rawMaterials += childCounts[1];
            }
        }
        return new int[] {totalItems, rawMaterials};
    }
}
