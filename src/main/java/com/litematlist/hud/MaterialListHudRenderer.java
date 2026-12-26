package com.litematlist.hud;

import com.litematlist.LitematicReader;
import com.litematlist.config.Configs;
import com.litematlist.gui.MaterialDataStore;
import com.litematlist.gui.MaterialListScreen;
import com.litematlist.material.MaterialAmounts;
import com.litematlist.material.upload.UploadedMaterials;
import com.litematlist.stocking.StockingManager;
import com.litematlist.util.I18n;
//#if MC == 11701
//$$ import com.mojang.blaze3d.systems.RenderSystem;
//#endif
//#if MC < 12001
//$$ import com.mojang.blaze3d.vertex.PoseStack;
//#endif
//#if MC < 260102

//#else
//$$
//$$ import fi.dy.masa.malilib.render.GuiContext;
//#endif
import fi.dy.masa.malilib.util.InventoryUtils;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
//#if MC >= 12001 && MC < 260102
import net.minecraft.client.gui.GuiGraphics;
//#elseif MC < 12001
//$$ import net.minecraft.client.gui.GuiComponent;
//#else
//$$ import net.minecraft.client.gui.GuiGraphicsExtractor;
//#endif
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 材料列表 HUD 渲染器 —— 在游戏屏幕上渲染已上传材料列表的前 N 项。
 * 多项性能优化：名称缓存、预计算尺寸、跳过空潜影盒、合并矩阵、增量更新。
 */
public class MaterialListHudRenderer {

    private static final List<HudItem> hudItems = new ArrayList<>();
    private static long lastRefreshTime = 0;
    private static long lastInventoryScan = 0;
    private static final long REFRESH_COOLDOWN = 200;
    private static int currentPage = 0;

    /** 内部的 HUD 条目（mutable missing 用于增量更新） */
    public static class HudItem {
        public final ItemStack stack;
        public final String name;
        public final int totalCount;
        public int missing;

        public HudItem(ItemStack stack, String name, int totalCount, int missing) {
            this.stack = stack;
            this.name = name;
            this.totalCount = totalCount;
            this.missing = missing;
        }
    }

    public static List<HudItem> getHudItems() {
        return hudItems;
    }

    public static volatile boolean hudDirty = false;

    public static void markDirty() {
        hudDirty = true;
    }

    public static int getCurrentPage() {
        return currentPage;
    }

    private static boolean isForwardFill() {
        return Configs.FeatureToggles.HUD_FORWARD_FILL.getBooleanValue();
    }

    private static boolean onlyMissing() {
        return isForwardFill() || MaterialDataStore.persistedHideNoMissing;
    }

    public static void nextPage() {
        changePage(1);
    }

    public static void prevPage() {
        changePage(-1);
    }

    private static void changePage(int delta) {
        currentPage += delta;
        forwardFillRowY.clear();
        forwardFillAnimLastNanos = 0L;
        recomputeCachedDimensions();
    }

//#if MC >= 260102
    //$$ /** 用当前缓存的背包数据重算所有 HUD 条目的缺失数量 */
    //$$ private static void recomputeAllMissing() {
        //$$ for (HudItem hi : hudItems) {
            //$$ int have = getInventoryHave(hi.stack.getItem());
            //$$ have += getStockingHave(hi.stack.getItem());
            //$$ hi.missing = Math.max(0, hi.totalCount - have);
        //$$ }
    //$$ }
//$$
//#endif
    private static final Map<Item, String> nameCache = new HashMap<>();

    private static String getCachedName(Item item, LitematicReader.MaterialEntry m) {
        return nameCache.computeIfAbsent(item, k -> new ItemStack(item).getHoverName().getString());
    }

    public static void clearNameCache() {
        nameCache.clear();
    }

    public static void clearHudItems() {
        hudItems.clear();
        nameCache.clear();
        lastKnownInventory.clear();
        lastRefreshTime = 0;
        lastInventoryScan = 0;
        currentPage = 0;
        cachedTotalW = 0;
        cachedTotalH = 0;
        cachedLineHeight = 0;
        cachedIconSize = 0;
        cachedPageW = 0;
        cachedPageText = "";
        cachedMaxNameW = 0;
        cachedCountMaxW = 0;
        cachedMaxNumW = 0;
        cachedMaxSuffixW = 0;
        cachedFontSize = -1;
        cachedMaxLines = -1;
//#if MC >= 260102
        //$$ cachedBgAlpha = -1;
//#endif
        cachedVisibleIndices = new int[0];
        cachedForwardFill = false;
        forwardFillRowY.clear();
        forwardFillAnimLastNanos = 0L;
//#if MC < 260102
        cachedBgAlpha = -1;
//#endif
    }

    private static int cachedTotalW = 0, cachedTotalH = 0;
    private static int cachedLineHeight = 0, cachedIconSize = 0;
    private static int cachedPageW = 0;
    private static String cachedPageText = "";
    private static int cachedMaxNameW = 0;
    private static int cachedCountMaxW = 0;
    private static int cachedMaxNumW = 0;
    private static int cachedMaxSuffixW = 0;
    private static int cachedFontSize = -1, cachedMaxLines = -1, cachedBgAlpha = -1;
    private static int cachedCurrentPage = -1;
//#if MC < 260102

    /** 前移填补模式下当前实际渲染的条目下标（缓存，背包变化时重算） */
//#endif
    private static int[] cachedVisibleIndices = new int[0];
//#if MC < 260102

//#endif
    private static boolean cachedForwardFill = false;

    /** 前移填补模式的「波纹」动画：条目下标 → 当前动画 Y 坐标 */
    private static final Map<Integer, Float> forwardFillRowY = new HashMap<>();

    private static long forwardFillAnimLastNanos = 0L;
    private static float cachedScale = 1.0f;
    private static boolean cachedShowBox = false, cachedShowGroup = false;

    private static Map<Item, Integer> lastKnownInventory = new HashMap<>();
    private static Boolean lastCountInventoryEnabled = null;

    /** 同色潜影盒的内容可能变化。收到通知后比较展开的库存，冷却期间保留待处理标记。 */
    public static void updateMissingCounts() {
        if (hudItems.isEmpty()) return;
        long now = System.currentTimeMillis();
        if (now - lastInventoryScan < REFRESH_COOLDOWN) {
            markDirty();
            return;
        }
        lastInventoryScan = now;
        Map<Item, Integer> inventory = scanInventory();
        if (inventory.equals(lastKnownInventory)) return;
        lastKnownInventory = inventory;
        recomputeAllMissing();
        recomputeCachedDimensions();
//#if MC < 260102
    }

    /** HUD 的「背包已有」：仅在【是否计算背包数据】开启时统计玩家背包 */
    private static int getInventoryHave(Item item) {
        if (!Configs.FeatureToggles.COUNT_INVENTORY_MATERIALS.getBooleanValue()) return 0;
        return lastKnownInventory.getOrDefault(item, 0);
//#endif
    }

    /** HUD 的「已有」= 背包 + 已分配给当前上传列表的备货区域缓存 */
    private static int getStockingHave(Item item) {
        MaterialListScreen.LoadedEntry uploaded = MaterialListScreen.getUploadedEntry();
        if (uploaded == null) return 0;
        if (uploaded.isProject()) {
            return StockingManager.getItemCountForProject(
                    uploaded.name(), MaterialListScreen.getProjectEntries(uploaded.name()), item);
        }
        if (uploaded.filePath() != null) {
            return StockingManager.getItemCountForPath(uploaded.filePath(), item);
        }
        return 0;
//#if MC >= 260102
    //$$ }
//$$
    //$$ /** HUD 的「背包已有」：仅在【是否计算背包数据】开启时统计玩家背包 */
    //$$ private static int getInventoryHave(Item item) {
        //$$ if (!Configs.FeatureToggles.COUNT_INVENTORY_MATERIALS.getBooleanValue()) return 0;
        //$$ return lastKnownInventory.getOrDefault(item, 0);
//#endif
    }

    /** 仅空列表的每 tick 重试需要限频。切换列表、忽略和备货绑定变化立即生效。 */
    public static void refreshHud() {
        long now = System.currentTimeMillis();
        if (hudItems.isEmpty() && now - lastRefreshTime < REFRESH_COOLDOWN) return;
        lastRefreshTime = now;

        MaterialListScreen.LoadedEntry uploaded = MaterialListScreen.getUploadedEntry();
        if (uploaded == null) {
            hudItems.clear();
            return;
        }

        String sortName = MaterialDataStore.persistedDetailSortMode;
        Set<Item> pinned =
                uploaded.filePath() != null
                        ? MaterialDataStore.getPinnedForPath(uploaded.filePath())
                        : new HashSet<>();

        List<LitematicReader.MaterialEntry> materials = UploadedMaterials.read(uploaded);
        if (uploaded.isProject()) {
            materials.sort(
                    Comparator.comparingInt(LitematicReader.MaterialEntry::category)
                            .thenComparing(
                                    Comparator.comparingInt(
                                                    LitematicReader.MaterialEntry::totalCount)
                                            .reversed()));
        }
        if (materials.isEmpty()) {
            hudItems.clear();
            return;
        }

        lastKnownInventory = scanInventory();
        lastInventoryScan = now;
        forwardFillRowY.clear();
        forwardFillAnimLastNanos = 0L;
        hudItems.clear();
        nameCache.clear();

        // 构建条目：先按替换后的物品ID合并（同一物品的多个来源，以及被替换成同一物品的项，
        // 在 HUD 显示层合并为一项、数量相加；材料列表表格界面不做合并），
        // 再使用 lastKnownInventory 计算初始 missing
        Map<Item, Integer> mergedTotals = new LinkedHashMap<>();
        Map<Item, String> mergedNames = new HashMap<>();
        for (LitematicReader.MaterialEntry m : materials) {
            Item item = m.item();
            mergedTotals.merge(item, m.totalCount(), MaterialAmounts::add);
            mergedNames.putIfAbsent(item, getCachedName(item, m));
        }
//#if MC == 12101 || MC == 12110 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400

//#endif
        List<HudItem> allItems = new ArrayList<>();
        for (Map.Entry<Item, Integer> e : mergedTotals.entrySet()) {
            Item item = e.getKey();
            int total = e.getValue();
            int have = getInventoryHave(item);
            have += getStockingHave(item);
            int missing = Math.max(0, total - have);
            ItemStack stack = new ItemStack(item);
            if (stack.isEmpty()) continue;
            allItems.add(new HudItem(stack, mergedNames.get(item), total, missing));
        }

        List<HudItem> pinnedItems = new ArrayList<>();
        List<HudItem> normalItems = new ArrayList<>();
        for (HudItem hi : allItems) {
            if (pinned.contains(hi.stack.getItem())) {
                pinnedItems.add(hi);
            } else {
                normalItems.add(hi);
            }
        }

        Comparator<HudItem> cmp = getComparator(sortName);
        if (cmp != null) normalItems.sort(cmp);

        hudItems.addAll(pinnedItems);
        hudItems.addAll(normalItems);

        recomputeCachedDimensions();
//#if MC < 260102
    }

    /** 用当前背包 + 备货区域重新计算所有 HUD 条目的缺失数量 */
    private static void recomputeAllMissing() {
        for (HudItem hi : hudItems) {
            int have = getInventoryHave(hi.stack.getItem());
            have += getStockingHave(hi.stack.getItem());
            hi.missing = Math.max(0, hi.totalCount - have);
        }
//#endif
    }

    /**
     * 强制刷新 HUD（忽略冷却），用于「是否计算容器数据」等全局解析设置切换时立即生效。
     */
    public static void forceRefreshHud() {
        lastRefreshTime = 0;
        refreshHud();
    }

    static void recomputeCachedDimensions() {
        Minecraft client = Minecraft.getInstance();
        int fontSize = Math.max(1, Math.min(32, MaterialDataStore.persistedHudFontSize));
        int maxLines = Math.max(1, Math.min(20, MaterialDataStore.persistedHudMaxLines));
        int bgAlpha = Math.max(0, Math.min(100, MaterialDataStore.persistedHudBgAlpha));
        float scale = fontSize / 10.0f;

        String format = getHudFormat();
        boolean customFormat = DEFAULT_HUD_FORMAT.equals(format) == false;
        List<HudFormatSegment> formatSegments = customFormat ? parseHudFormat(format) : List.of();
        cachedFormatString = format;
        cachedCustomFormat = customFormat;
        cachedFormatSegments = formatSegments;

        boolean forwardFill = isForwardFill();
        cachedForwardFill = forwardFill;
        boolean filter = onlyMissing();
        HudPage page =
                HudPage.select(
                        hudItems.size(),
                        currentPage,
                        maxLines,
                        i -> !filter || hudItems.get(i).missing > 0);
        currentPage = page.index();
        cachedVisibleIndices = page.rows();
        int startIdx = page.start();
        int endIdx = startIdx + cachedVisibleIndices.length;
        int pageTotal = page.total();

        if (cachedVisibleIndices.length == 0) {
            cachedTotalW = 0;
            cachedTotalH = 0;
            cachedLineHeight = 0;
            cachedIconSize = 0;
            cachedPageText = "";
            cachedMaxNameW = 0;
            cachedCountMaxW = 0;
            cachedMaxNumW = 0;
            cachedMaxSuffixW = 0;
            cachedPrefixMaxW = 0;
            cachedPipedMaxW = new int[0];
            cachedShowBox = MaterialDataStore.persistedHudShowBox;
            cachedShowGroup = MaterialDataStore.persistedHudShowGroup;
            cachedFontSize = fontSize;
            cachedMaxLines = maxLines;
            cachedBgAlpha = bgAlpha;
            cachedCurrentPage = currentPage;
            return;
        }

        // 全部行都参与宽度计算（含 missing==0 的行，修复箱子/工作台等不缺物品时不显示的问题）
        // 默认格式沿用「名称列 + 数量列」布局；自定义格式中只有被两个 | 夹住的片段按列宽对齐。
        int lineHeight = (int) (10 * scale);
        int iconSize = lineHeight;
        int maxNameW = 0;
        int maxNumW = 0;
        int maxSuffixW = 0;
        int maxRowW = 0;
        int prefixMaxW = 0;
        int[] pipedMaxW = new int[formatSegments.size()];

        if (customFormat) {
            int segCount = formatSegments.size();
            boolean rightAligned = hudAnchor() == 2 || hudAnchor() == 3;
            if (segCount <= 2) {
                // 没有 | 或只有一个 |：不存在被两个 | 夹住的片段，全部按自然宽度排列
                for (int i : cachedVisibleIndices) {
                    HudItem hi = hudItems.get(i);
                    int rowW = 0;
                    for (HudFormatSegment segment : formatSegments) {
                        rowW += measureHudSegment(segment, hi, client.font, scale, iconSize);
                    }
                    if (rowW > maxRowW) maxRowW = rowW;
                }
            } else {
                // 前缀与各 |...| 片段：记录当前页的最大宽度作为对齐基准
                for (int i : cachedVisibleIndices) {
                    HudItem hi = hudItems.get(i);
                    int prefixW =
                            measureHudSegment(
                                    formatSegments.get(0), hi, client.font, scale, iconSize);
                    if (prefixW > prefixMaxW) prefixMaxW = prefixW;
                    for (int s = 1; s < segCount - 1; s++) {
                        int w =
                                measureHudSegment(
                                        formatSegments.get(s), hi, client.font, scale, iconSize);
                        if (w > pipedMaxW[s]) pipedMaxW[s] = w;
                    }
                }
                int lastPiped = segCount - 2;
                for (int i : cachedVisibleIndices) {
                    HudItem hi = hudItems.get(i);
                    int rowW = prefixMaxW;
                    for (int s = 1; s <= lastPiped; s++) {
                        // 左侧锚点时，最后一段的实际内容紧跟其后（不占满整列），
                        // 让 | 之后的普通文字按自然位置排列
                        rowW +=
                                (s == lastPiped && !rightAligned)
                                        ? measureHudSegment(
                                                formatSegments.get(s),
                                                hi,
                                                client.font,
                                                scale,
                                                iconSize)
                                        : pipedMaxW[s];
                    }
                    rowW +=
                            measureHudSegment(
                                    formatSegments.get(segCount - 1),
                                    hi,
                                    client.font,
                                    scale,
                                    iconSize);
                    if (rowW > maxRowW) maxRowW = rowW;
                }
            }
        } else {
            for (int i : cachedVisibleIndices) {
                int w = (int) (client.font.width(hudItems.get(i).name) * scale);
                if (w > maxNameW) maxNameW = w;
                int nw = (int) (client.font.width(String.valueOf(hudItems.get(i).missing)) * scale);
                if (nw > maxNumW) maxNumW = nw;
                int sw =
                        (int)
                                (client.font.width(formatHudCountSuffix(hudItems.get(i).missing))
                                        * scale);
                if (sw > maxSuffixW) maxSuffixW = sw;
            }
        }
        int maxCountW = maxNumW + maxSuffixW;

        int totalH = maxLines * lineHeight + 4;

        // 页码：两种模式都显示（前移填补模式下按缺失>0的条目数计算）
        String pageText = (startIdx + 1) + "-" + endIdx + "/" + pageTotal;
        int pageW = (int) (client.font.width(pageText) * scale);
        int pageH = (int) (8 * scale);
        totalH += pageH + 2;

        int totalW =
                customFormat
                        ? Math.max(maxRowW, pageW) + 8
                        : (int) (iconSize + 4 + maxNameW + 4 + maxCountW + 8);

        cachedTotalW = totalW;
        cachedTotalH = totalH;
        cachedLineHeight = lineHeight;
        cachedIconSize = iconSize;
        cachedPrefixMaxW = prefixMaxW;
        cachedPipedMaxW = pipedMaxW;
        cachedPageW = pageW;
        cachedPageText = pageText;
        cachedMaxNameW = maxNameW;
        cachedCountMaxW = maxCountW;
        cachedMaxNumW = maxNumW;
        cachedMaxSuffixW = maxSuffixW;
        cachedFontSize = fontSize;
        cachedMaxLines = maxLines;
        cachedBgAlpha = bgAlpha;
        cachedCurrentPage = currentPage;
        cachedScale = scale;
        cachedShowBox = MaterialDataStore.persistedHudShowBox;
        cachedShowGroup = MaterialDataStore.persistedHudShowGroup;
    }

    /** 包级可见：HudConfigScreen 拖拽预览使用实际 HUD 宽度 */
    static int getCachedTotalW() {
        if (cachedTotalW <= 0 && !hudItems.isEmpty()) recomputeCachedDimensions();
        return cachedTotalW;
    }

    /** 包级可见：HudConfigScreen 拖拽预览使用实际 HUD 高度 */
    static int getCachedTotalH() {
        if (cachedTotalH <= 0 && !hudItems.isEmpty()) recomputeCachedDimensions();
        return cachedTotalH;
    }

    /** HUD 校准锚点：0=左上(默认) 1=左下 2=右上 3=右下 */
    private static int hudAnchor() {
        int a = MaterialDataStore.persistedHudAnchor;
        return (a >= 0 && a <= 3) ? a : 0;
    }

    /**
     * HUD 左上角实际 X 坐标。
     * 绝对模式直接返回持久化的左上角 X；
     * 比例模式按锚点换算：左侧锚点从左边缘量起，右侧锚点从右边缘量起（HUD 右缘距右边距为偏移量）。
     */
    public static int getEffectiveHudX() {
        if (!MaterialDataStore.persistedHudUseRatio) return MaterialDataStore.persistedHudX;
        Minecraft client = Minecraft.getInstance();
        if (client == null || client.getWindow() == null) return MaterialDataStore.persistedHudX;
        int sw = client.getWindow().getGuiScaledWidth();
        if (sw <= 0) return MaterialDataStore.persistedHudX;
        int offset = Math.round(MaterialDataStore.persistedHudRatioX * sw);
        int a = hudAnchor();
        if (a == 2 || a == 3) {
            return sw - getCachedTotalW() - offset;
        }
        return offset;
    }

    /** HUD 左上角实际 Y 坐标：比例模式按锚点换算，下侧锚点从下边缘量起（HUD 下缘距下边距为偏移量）。 */
    public static int getEffectiveHudY() {
        if (!MaterialDataStore.persistedHudUseRatio) return MaterialDataStore.persistedHudY;
        Minecraft client = Minecraft.getInstance();
        if (client == null || client.getWindow() == null) return MaterialDataStore.persistedHudY;
        int sh = client.getWindow().getGuiScaledHeight();
        if (sh <= 0) return MaterialDataStore.persistedHudY;
        int offset = Math.round(MaterialDataStore.persistedHudRatioY * sh);
        int a = hudAnchor();
        if (a == 1 || a == 3) {
            return sh - getCachedTotalH() - offset;
        }
        return offset;
    }

    /** 由左上角绝对坐标按指定锚点换算比例 X（供锚点/比例开关切换时保持 HUD 位置一致）。 */
    public static float ratioXFor(int absX, int screenW, int anchor, int hudW) {
        if (screenW <= 0) return 0f;
        if (anchor == 2 || anchor == 3) return (screenW - absX - hudW) / (float) screenW;
        return absX / (float) screenW;
    }

    /** 由左上角绝对坐标按指定锚点换算比例 Y（供锚点/比例开关切换时保持 HUD 位置一致）。 */
    public static float ratioYFor(int absY, int screenH, int anchor, int hudH) {
        if (screenH <= 0) return 0f;
        if (anchor == 1 || anchor == 3) return (screenH - absY - hudH) / (float) screenH;
        return absY / (float) screenH;
    }

//#if MC >= 260102
    //$$ /**
     //$$ * 格式化 HUD 中显示的数量：按配置追加盒(1728)/组(64)量级换算，两位小数。
     //$$ * 例如 1730 且双开关开启 → "1730(1.00盒,27.03组)"；只开盒 → "1730(1.00盒)；只开组 → "1730(27.03组)"。
     //$$ */
    //$$ public static String formatHudCount(int count) {
        //$$ return String.valueOf(count) + formatHudCountSuffix(count);
    //$$ }
//$$
//#endif
    /** 默认格式：与原有 HUD 布局完全一致，走原有绘制路径。 */
    public static final String DEFAULT_HUD_FORMAT = "[icon][name]|[item]|([box],[stack])";

    private enum HudFormatTokenType {
        ICON,
        NAME,
        ITEM,
        BOX,
        STACK,
        LITERAL
    }

    private record HudFormatToken(HudFormatTokenType type, String text) {}

    /** 按 | 分隔的格式片段；aligned=true 表示位于两个 | 之间，按 HUD 校准位置居左/居右。 */
    private record HudFormatSegment(boolean aligned, List<HudFormatToken> tokens) {}

    private static String cachedFormatString = null;
    private static boolean cachedCustomFormat = false;
    private static List<HudFormatSegment> cachedFormatSegments = List.of();
    private static int cachedPrefixMaxW = 0;
    private static int[] cachedPipedMaxW = new int[0];

    /** 当前生效的 HUD 行格式；空字符串/未设置时回退到默认格式。 */
    public static String getHudFormat() {
        String format = MaterialDataStore.persistedHudFormat;
        return (format == null || format.isEmpty()) ? DEFAULT_HUD_FORMAT : format;
    }

    /**
     * 解析格式串：先按 | 分段，每段内再识别五个变量。
     * | 本身不显示，仅作为片段的边界；位于两个 | 之间的片段按 HUD 校准位置对齐，
     * 其余片段按格式顺序依次排列。片段宽度取当前页所有行中的最大值，形成对齐基准。
     */
    private static List<HudFormatSegment> parseHudFormat(String format) {
        List<HudFormatSegment> segments = new ArrayList<>();
        String[] parts = format.split("\\|", -1);
        for (int s = 0; s < parts.length; s++) {
            boolean aligned = s > 0 && s < parts.length - 1;
            segments.add(new HudFormatSegment(aligned, parseHudFormatTokens(parts[s])));
        }
        return segments;
    }

    private static List<HudFormatToken> parseHudFormatTokens(String format) {
        List<HudFormatToken> tokens = new ArrayList<>();
        StringBuilder literal = new StringBuilder();
        int i = 0;
        while (i < format.length()) {
            HudFormatTokenType type = null;
            int len = 0;
            if (format.startsWith("[icon]", i)) {
                type = HudFormatTokenType.ICON;
                len = 6;
            } else if (format.startsWith("[name]", i)) {
                type = HudFormatTokenType.NAME;
                len = 6;
            } else if (format.startsWith("[item]", i)) {
                type = HudFormatTokenType.ITEM;
                len = 6;
            } else if (format.startsWith("[box]", i)) {
                type = HudFormatTokenType.BOX;
                len = 5;
            } else if (format.startsWith("[stack]", i)) {
                type = HudFormatTokenType.STACK;
                len = 7;
            }

            if (type == null) {
                literal.append(format.charAt(i));
                i++;
                continue;
            }
            if (literal.length() > 0) {
                tokens.add(new HudFormatToken(HudFormatTokenType.LITERAL, literal.toString()));
                literal.setLength(0);
            }
            tokens.add(new HudFormatToken(type, ""));
            i += len;
        }
        if (literal.length() > 0) {
            tokens.add(new HudFormatToken(HudFormatTokenType.LITERAL, literal.toString()));
        }
        return tokens;
    }

    private static String formatBoxValue(int count) {
        return String.format(
                Locale.ROOT, "%.2f%s", count / 1728.0, I18n.tr("litematlist.hud.box_unit"));
    }

    private static String formatStackValue(int count) {
        return String.format(
                Locale.ROOT, "%.2f%s", count / 64.0, I18n.tr("litematlist.hud.group_unit"));
    }

    /** 按格式片段测量宽度（供自定义格式计算各列宽度）。 */
    private static int measureHudSegment(
//#if MC < 260102
            HudFormatSegment segment, HudItem item, Font tr, float scale, int iconSize) {
//#else
            //$$ HudFormatSegment segment, HudItem item, Font font, float scale, int iconSize) {
//#endif
        int width = 0;
        boolean showBox = MaterialDataStore.persistedHudShowBox;
        boolean showGroup = MaterialDataStore.persistedHudShowGroup;
        for (HudFormatToken token : segment.tokens()) {
            switch (token.type()) {
                case ICON -> width += iconSize;
//#if MC < 260102
                case NAME -> width += (int) (tr.width(item.name) * scale);
                case ITEM -> width += (int) (tr.width(String.valueOf(item.missing)) * scale);
//#else
                //$$ case NAME -> width += (int) (font.width(item.name) * scale);
                //$$ case ITEM -> width += (int) (font.width(String.valueOf(item.missing)) * scale);
//#endif
                case BOX -> {
                    if (showBox && item.missing > 0) {
//#if MC < 260102
                        width += (int) (tr.width(formatBoxValue(item.missing)) * scale);
//#else
                        //$$ width += (int) (font.width(formatBoxValue(item.missing)) * scale);
//#endif
                    }
                }
                case STACK -> {
                    if (showGroup && item.missing > 0) {
//#if MC < 260102
                        width += (int) (tr.width(formatStackValue(item.missing)) * scale);
                    }
                }
                case LITERAL -> width += (int) (tr.width(token.text()) * scale);
//#else
                        //$$ width += (int) (font.width(formatStackValue(item.missing)) * scale);
                    //$$ }
                //$$ }
                //$$ case LITERAL -> width += (int) (font.width(token.text()) * scale);
//#endif
            }
        }
        return width;
//#if MC < 260102
    }

    /**
     * 格式化 HUD 中显示的数量：按配置追加盒(1728)/组(64)量级换算，两位小数。
     * 例如 1730 且双开关开启 → "1730(1.00盒,27.03组)"；只开盒 → "1730(1.00盒)；只开组 → "1730(27.03组)"。
     */
    public static String formatHudCount(int count) {
        return String.valueOf(count) + formatHudCountSuffix(count);
//#endif
    }

    /** 数量显示的「(盒,组)」后缀部分（不含红字数字）；不需要后缀时返回空串。 */
    public static String formatHudCountSuffix(int count) {
        if (count <= 0) return "";
        boolean showBox = MaterialDataStore.persistedHudShowBox;
        boolean showGroup = MaterialDataStore.persistedHudShowGroup;
        if (!showBox && !showGroup) return "";
        StringBuilder sb = new StringBuilder("(");
        if (showBox) {
            sb.append(
                    String.format(
                            Locale.ROOT,
                            "%.2f%s",
                            count / 1728.0,
                            I18n.tr("litematlist.hud.box_unit")));
        }
        if (showBox && showGroup) sb.append(',');
        if (showGroup) {
            sb.append(
                    String.format(
                            Locale.ROOT,
                            "%.2f%s",
                            count / 64.0,
                            I18n.tr("litematlist.hud.group_unit")));
        }
        return sb.append(')').toString();
    }

//#if MC == 11701 || MC == 11904 || MC == 260102
    //$$ /**
     //$$ * 按颜色分段绘制 HUD 数量：
     //$$ * 主数量保持红/绿，"(x盒,y组)"后缀中括号与逗号为白色、盒数为 #9542C1、组数为 #FFCA3A。
     //$$ */
//#endif
//#if MC >= 12101 && MC < 260102
    /**
     * 按颜色分段绘制 HUD 数量（整列左对齐，绿"0"与红色数字同起点）：
     * 主数量保持红/绿，"(x盒,y组)"后缀中括号与逗号为白色、盒数为 #3E153E、组数为 #FFCA3A。
     */
//#elseif MC < 12001
    //$$ private static void drawHudCount(PoseStack matrices, Font tr, int count, int leftX, int y) {
//#elseif MC == 12001 || MC == 260200 || MC == 260300 || MC == 260400
    //$$ /**
     //$$ * 按颜色分段绘制 HUD 数量（整列左对齐，绿"0"与红色数字同起点）：
     //$$ * 主数量保持红/绿，"(x盒,y组)"后缀中括号与逗号为白色、盒数为 #9542C1、组数为 #FFCA3A。
     //$$ */
//#endif
//#if MC >= 12001 && MC < 260102
    private static void drawHudCount(GuiGraphics context, Font tr, int count, int leftX, int y) {
//#elseif MC == 260102
    //$$ private static void drawHudCount(GuiContext ctx, Font font, int count, int leftX, int y) {
//#elseif MC >= 260200
    //$$ private static void drawHudCount(GuiContext context, int count, int leftX, int y) {
        //$$ Minecraft client = Minecraft.getInstance();
//#endif
        int mainColor = count > 0 ? Configs.Colors.HUD_MISSING_COUNT.getIntegerValue() : 0xFF55FF55;
        String countStr = String.valueOf(count);
        if (count <= 0
                || (!MaterialDataStore.persistedHudShowBox
                        && !MaterialDataStore.persistedHudShowGroup)) {
//#if MC >= 12001 && MC < 260102
            context.drawString(tr, countStr, leftX, y, mainColor, false);
//#elseif MC < 12001
            //$$ tr.draw(matrices, countStr, leftX, y, mainColor);
//#elseif MC == 260102
            //$$ ctx.drawString(font, countStr, leftX, y, mainColor);
//#else
            //$$ context.drawString(client.font, countStr, leftX, y, mainColor);
//#endif
            return;
        }

        boolean showBox = MaterialDataStore.persistedHudShowBox;
        boolean showGroup = MaterialDataStore.persistedHudShowGroup;
        int cx = leftX;

//#if MC >= 12001 && MC < 260102
        context.drawString(tr, countStr, cx, y, mainColor, false);
//#elseif MC < 12001
        //$$ tr.draw(matrices, countStr, cx, y, mainColor);
//#endif
//#if MC < 260102
        cx += tr.width(countStr);

//#endif
//#if MC >= 12001 && MC < 260102
        cx = appendColored(context, tr, "(", cx, y, 0xFFFFFFFF);
//#elseif MC < 12001
        //$$ cx = appendColored(matrices, tr, "(", cx, y, 0xFFFFFFFF);
//#elseif MC == 260102
        //$$ ctx.drawString(font, countStr, cx, y, mainColor);
        //$$ cx += font.width(countStr);
//$$
        //$$ cx = appendColored(ctx, font, "(", cx, y, 0xFFFFFFFF);
//#else
        //$$ context.drawString(client.font, countStr, cx, y, mainColor);
        //$$ cx += client.font.width(countStr);
//$$
        //$$ cx = appendColored(context, "(", cx, y, 0xFFFFFFFF);
//#endif
        if (showBox) {
            cx =
                    appendColored(
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260200 || MC == 260300 || MC == 260400
                            context,
//#elseif MC < 12001
                            //$$ matrices,
//#endif
//#if MC < 260102
                            tr,
//#elseif MC == 260102
                            //$$ ctx,
                            //$$ font,
//#endif
                            String.format(
                                    Locale.ROOT,
                                    "%.2f%s",
                                    count / 1728.0,
                                    I18n.tr("litematlist.hud.box_unit")),
                            cx,
                            y,
                            Configs.Colors.HUD_MISSING_BOX.getIntegerValue());
        }
        if (showBox && showGroup) {
//#if MC >= 12001 && MC < 260102
            cx = appendColored(context, tr, ",", cx, y, 0xFFFFFFFF);
//#elseif MC < 12001
            //$$ cx = appendColored(matrices, tr, ",", cx, y, 0xFFFFFFFF);
//#elseif MC == 260102
            //$$ cx = appendColored(ctx, font, ",", cx, y, 0xFFFFFFFF);
//#else
            //$$ cx = appendColored(context, ",", cx, y, 0xFFFFFFFF);
//#endif
        }
        if (showGroup) {
            cx =
                    appendColored(
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260200 || MC == 260300 || MC == 260400
                            context,
//#elseif MC < 12001
                            //$$ matrices,
//#endif
//#if MC < 260102
                            tr,
//#elseif MC == 260102
                            //$$ ctx,
                            //$$ font,
//#endif
                            String.format(
                                    Locale.ROOT,
                                    "%.2f%s",
                                    count / 64.0,
                                    I18n.tr("litematlist.hud.group_unit")),
                            cx,
                            y,
                            Configs.Colors.HUD_MISSING_GROUP.getIntegerValue());
        }
//#if MC >= 12001 && MC < 260102
        appendColored(context, tr, ")", cx, y, 0xFFFFFFFF);
//#elseif MC < 12001
        //$$ appendColored(matrices, tr, ")", cx, y, 0xFFFFFFFF);
//#elseif MC == 260102
        //$$ appendColored(ctx, font, ")", cx, y, 0xFFFFFFFF);
//#else
        //$$ appendColored(context, ")", cx, y, 0xFFFFFFFF);
//#endif
    }

    /** 以指定颜色绘制一段文字，并返回下一个片段的起始 X 坐标 */
//#if MC < 260200
    private static int appendColored(
//#endif
//#if MC >= 12001 && MC < 260102
            GuiGraphics context, Font tr, String text, int x, int y, int color) {
        context.drawString(tr, text, x, y, color, false);
//#elseif MC < 12001
            //$$ PoseStack matrices, Font tr, String text, int x, int y, int color) {
        //$$ tr.draw(matrices, text, x, y, color);
//#endif
//#if MC < 260102
        return x + tr.width(text);
    }

    /** 自定义格式的整行绘制：只有被两个 | 夹住的片段按 HUD 校准位置居左/居右。 */
    private static void drawCustomHudRow(
//#endif
//#if MC >= 12001 && MC < 260102
            GuiGraphics context,
//#elseif MC < 12001
            //$$ PoseStack matrices,
//#endif
//#if MC < 260102
            Minecraft client,
            HudItem item,
            int startX,
            int textY,
            float fontScale) {
        int iconY = textY - 1;
        float itemScale = cachedIconSize / 16.0f;
        boolean showBox = MaterialDataStore.persistedHudShowBox;
        boolean showGroup = MaterialDataStore.persistedHudShowGroup;
        int countColor =
                item.missing > 0 ? Configs.Colors.HUD_MISSING_COUNT.getIntegerValue() : 0xFF55FF55;
        Font tr = client.font;
        boolean rightAligned = hudAnchor() == 2 || hudAnchor() == 3;
        int segCount = cachedFormatSegments.size();

        if (segCount <= 2) {
            // 没有 | 或只有一个 |：不存在被两个 | 夹住的片段，所有内容按自然宽度依次绘制
            int cursorX = startX;
            for (HudFormatSegment segment : cachedFormatSegments) {
                cursorX =
                        drawHudSegmentTokens(
//#endif
//#if MC >= 12001 && MC < 260102
                                context,
//#elseif MC < 12001
                                //$$ matrices,
//#endif
//#if MC < 260102
                                tr,
                                item,
                                segment,
                                cursorX,
                                textY,
                                fontScale,
                                itemScale,
                                showBox,
                                showGroup,
                                countColor);
            }
            return;
        }

        // 第一个 | 之前：内容左对齐，列宽取本页最大值作为对齐基准
        drawHudSegmentTokens(
//#endif
//#if MC >= 12001 && MC < 260102
                context,
//#elseif MC < 12001
                //$$ matrices,
//#endif
//#if MC < 260102
                tr,
                item,
                cachedFormatSegments.get(0),
                startX,
                textY,
                fontScale,
                itemScale,
                showBox,
                showGroup,
                countColor);
        int cursorX = startX + cachedPrefixMaxW;
        int lastPiped = segCount - 2;
        for (int s = 1; s <= lastPiped; s++) {
            HudFormatSegment segment = cachedFormatSegments.get(s);
            int segMaxW = s < cachedPipedMaxW.length ? cachedPipedMaxW[s] : 0;
            int segW = measureHudSegment(segment, item, tr, fontScale, cachedIconSize);
            int segX = rightAligned ? cursorX + segMaxW - segW : cursorX;
            drawHudSegmentTokens(
//#endif
//#if MC >= 12001 && MC < 260102
                    context,
//#elseif MC < 12001
                    //$$ matrices,
//#endif
//#if MC < 260102
                    tr,
                    item,
                    segment,
                    segX,
                    textY,
                    fontScale,
                    itemScale,
                    showBox,
                    showGroup,
                    countColor);
            // 左侧锚点：最后一段之后按自然宽度继续，| 后的文字不会被人为分散对齐
            cursorX += (s == lastPiped && !rightAligned) ? segW : segMaxW;
        }

        // 最后一个 | 之后：紧跟对齐片段，按自然宽度绘制
        drawHudSegmentTokens(
//#endif
//#if MC >= 12001 && MC < 260102
                context,
//#elseif MC < 12001
                //$$ matrices,
//#endif
//#if MC < 260102
                tr,
                item,
                cachedFormatSegments.get(segCount - 1),
                cursorX,
                textY,
                fontScale,
                itemScale,
                showBox,
                showGroup,
                countColor);
    }

    /** 绘制一个格式片段内的所有变量与文字，返回绘制后的 X 坐标。 */
    private static int drawHudSegmentTokens(
//#endif
//#if MC >= 12001 && MC < 260102
            GuiGraphics context,
//#elseif MC < 12001
            //$$ PoseStack matrices,
//#endif
//#if MC < 260102
            Font tr,
            HudItem item,
            HudFormatSegment segment,
            int cursorX,
            int textY,
            float fontScale,
            float itemScale,
            boolean showBox,
            boolean showGroup,
            int countColor) {
        int iconY = textY - 1;
        for (HudFormatToken token : segment.tokens()) {
            switch (token.type()) {
                case ICON -> {
//#endif
//#if MC >= 12001 && MC < 260102
                    drawCustomHudItem(context, item.stack, cursorX, iconY, itemScale);
//#elseif MC < 12001
                    //$$ drawCustomHudItem(matrices, item.stack, cursorX, iconY, itemScale);
//#endif
//#if MC < 260102
                    cursorX += cachedIconSize;
                }
                case NAME -> {
                    String text = item.name;
                    drawScaledText(
//#endif
//#if MC >= 12001 && MC < 260102
                            context,
//#elseif MC < 12001
                            //$$ matrices,
//#endif
//#if MC < 260102
                            tr,
                            text,
                            cursorX,
                            textY,
                            Configs.Colors.HUD_NAME.getIntegerValue(),
                            fontScale);
                    cursorX += (int) (tr.width(text) * fontScale);
                }
                case ITEM -> {
                    String text = String.valueOf(item.missing);
//#endif
//#if MC >= 12001 && MC < 260102
                    drawScaledText(context, tr, text, cursorX, textY, countColor, fontScale);
//#elseif MC < 12001
                    //$$ drawScaledText(matrices, tr, text, cursorX, textY, countColor, fontScale);
//#endif
//#if MC < 260102
                    cursorX += (int) (tr.width(text) * fontScale);
                }
                case BOX -> {
                    if (showBox && item.missing > 0) {
                        String text = formatBoxValue(item.missing);
                        int color = Configs.Colors.HUD_MISSING_BOX.getIntegerValue();
//#endif
//#if MC >= 12001 && MC < 260102
                        drawScaledText(context, tr, text, cursorX, textY, color, fontScale);
//#elseif MC < 12001
                        //$$ drawScaledText(matrices, tr, text, cursorX, textY, color, fontScale);
//#endif
//#if MC < 260102
                        cursorX += (int) (tr.width(text) * fontScale);
                    }
                }
                case STACK -> {
                    if (showGroup && item.missing > 0) {
                        String text = formatStackValue(item.missing);
                        int color = Configs.Colors.HUD_MISSING_GROUP.getIntegerValue();
//#endif
//#if MC >= 12001 && MC < 260102
                        drawScaledText(context, tr, text, cursorX, textY, color, fontScale);
//#elseif MC < 12001
                        //$$ drawScaledText(matrices, tr, text, cursorX, textY, color, fontScale);
//#endif
//#if MC < 260102
                        cursorX += (int) (tr.width(text) * fontScale);
                    }
                }
                case LITERAL -> {
                    if (token.text().isEmpty() == false) {
                        drawScaledText(
//#endif
//#if MC >= 12001 && MC < 260102
                                context, tr, token.text(), cursorX, textY, 0xFFFFFFFF, fontScale);
//#elseif MC < 12001
                                //$$ matrices, tr, token.text(), cursorX, textY, 0xFFFFFFFF, fontScale);
//#endif
//#if MC < 260102
                        cursorX += (int) (tr.width(token.text()) * fontScale);
                    }
                }
            }
        }
        return cursorX;
    }

    /** 自定义格式下绘制物品图标（缩放与未缩放两种情况）。 */
    private static void drawCustomHudItem(
//#endif
//#if MC >= 12001 && MC < 260102
            GuiGraphics context, ItemStack stack, int x, int y, float itemScale) {
//#elseif MC < 12001
            //$$ PoseStack matrices, ItemStack stack, int x, int y, float itemScale) {
//#endif
//#if MC < 260102
        if (itemScale == 1.0f) {
//#endif
//#if MC == 11701
            //$$ Minecraft.getInstance().getItemRenderer().renderGuiItem(stack, x, y);
//#elseif MC == 11904
            //$$ Minecraft.getInstance()
                    //$$ .getItemRenderer()
                    //$$ .renderAndDecorateFakeItem(matrices, stack, x, y);
//#endif
//#if MC >= 12001 && MC < 260102
            context.renderItem(stack, x, y);
        } else {
            drawScaledItem(context, stack, x, y, itemScale);
//#elseif MC < 12001
        //$$ } else {
            //$$ drawScaledItem(matrices, stack, x, y, itemScale);
//#endif
//#if MC < 260102
        }
//#elseif MC == 260102
            //$$ GuiContext ctx, Font font, String text, int x, int y, int color) {
        //$$ ctx.drawString(font, text, x, y, color);
        //$$ return x + font.width(text);
//#else
    //$$ private static int appendColored(GuiContext context, String text, int x, int y, int color) {
        //$$ Minecraft client = Minecraft.getInstance();
        //$$ context.drawString(client.font, text, x, y, color);
        //$$ return x + client.font.width(text);
//#endif
    }

    private static Map<Item, Integer> scanInventory() {
        Minecraft client = Minecraft.getInstance();
        Map<Item, Integer> playerInventory = new HashMap<>();
        if (client.player != null) {
            for (int i = 0; i < client.player.getInventory().getContainerSize(); i++) {
                ItemStack stack = client.player.getInventory().getItem(i);
                if (stack.isEmpty()) continue;
                Item stackItem = stack.getItem();
                playerInventory.merge(stackItem, stack.getCount(), Integer::sum);

                if (InventoryUtils.shulkerBoxHasItems(stack)) {
                    for (ItemStack boxStack : InventoryUtils.getStoredItems(stack)) {
                        if (!boxStack.isEmpty()) {
                            playerInventory.merge(
                                    boxStack.getItem(), boxStack.getCount(), Integer::sum);
                        }
                    }
                }
            }
        }
        return playerInventory;
    }

    private static Comparator<HudItem> getComparator(String sortName) {
        if (sortName == null || sortName.equals("NONE")) return null;
        return switch (sortName) {
            case "TOTAL_DESC" -> Comparator.comparingInt((HudItem h) -> h.totalCount).reversed();
            case "TOTAL_ASC" -> Comparator.comparingInt(h -> h.totalCount);
            case "MISS_DESC" -> Comparator.comparingInt((HudItem h) -> h.missing).reversed();
            case "MISS_ASC" -> Comparator.comparingInt(h -> h.missing);
            default -> null;
        };
    }

//#if MC >= 12001 && MC < 260102
    public static void render(GuiGraphics context) {
//#elseif MC < 12001
    //$$ public static void render(PoseStack matrices) {
//#else
    //$$ public static void render(GuiGraphicsExtractor gfx) {
//#endif
        if (!MaterialDataStore.persistedHudVisible) return;
//#if MC < 260200
        if (Minecraft.getInstance().options.hideGui) return;
//#else
        //$$ if (Minecraft.getInstance().gui.hud.isHidden()) return;
//#endif
        if (hudItems.isEmpty()) return;

        // 【是否计算背包数据】开关切换后立即重算，无需等待背包变化
        boolean countInventory = Configs.FeatureToggles.COUNT_INVENTORY_MATERIALS.getBooleanValue();
        if (lastCountInventoryEnabled == null) {
            lastCountInventoryEnabled = countInventory;
        } else if (lastCountInventoryEnabled.booleanValue() != countInventory) {
            lastCountInventoryEnabled = countInventory;
//#if MC < 260102
            recomputeAllMissing();
//#else
            //$$ for (HudItem hi : hudItems) {
                //$$ int have = getInventoryHave(hi.stack.getItem());
                //$$ have += getStockingHave(hi.stack.getItem());
                //$$ hi.missing = Math.max(0, hi.totalCount - have);
            //$$ }
//#endif
            recomputeCachedDimensions();
        }
//#if MC >= 260102
//$$
        //$$ GuiContext ctx = GuiContext.fromGuiGraphics(gfx);
//#endif

        int x = getEffectiveHudX();
        int y = getEffectiveHudY();

        int fontSize = Math.max(1, Math.min(32, MaterialDataStore.persistedHudFontSize));
        int maxLines = Math.max(1, Math.min(20, MaterialDataStore.persistedHudMaxLines));
        int bgAlpha = Math.max(0, Math.min(100, MaterialDataStore.persistedHudBgAlpha));
        if (fontSize != cachedFontSize
                || maxLines != cachedMaxLines
                || bgAlpha != cachedBgAlpha
                || currentPage != cachedCurrentPage
                || isForwardFill() != cachedForwardFill
                || MaterialDataStore.persistedHudShowBox != cachedShowBox
                || MaterialDataStore.persistedHudShowGroup != cachedShowGroup
                || getHudFormat().equals(cachedFormatString) == false) {
            recomputeCachedDimensions();
        }

        if (cachedVisibleIndices.length == 0) return;
        if (cachedTotalW <= 0 || cachedTotalH <= 0) return;

        Minecraft client = Minecraft.getInstance();

        int bgColor = (bgAlpha * 255 / 100) << 24 | 0x000000;
//#if MC >= 12001 && MC < 260102
        context.fill(x, y, x + cachedTotalW, y + cachedTotalH, bgColor);
//#elseif MC < 12001
        //$$ GuiComponent.fill(matrices, x, y, x + cachedTotalW, y + cachedTotalH, bgColor);
//#else
        //$$ ctx.fill(x, y, x + cachedTotalW, y + cachedTotalH, bgColor);
//#endif

        float itemScale = cachedIconSize / 16.0f;
        float fontScale = fontSize / 10.0f;
//#if MC >= 12001

//#endif
        // 图标等比缩放到与文字同高；文字按 fontScale 缩放，使「字号设置」真正生效，
        // 并继承游戏 GUI 缩放（HUD 绘制在 GUI 缩放坐标系中）→ 实际大小 = UI大小 × 字号倍率。
//#if MC >= 260102
//$$
//#endif
        int visibleLine = 0;
        // 前移填补模式：条目目标行位置变化时平滑过渡（波纹前移/删除）
        float rowAnimFactor = 1.0f;
        HashSet<Integer> rowStillVisible = null;
        if (cachedForwardFill) {
            long now = System.nanoTime();
            float dt =
                    forwardFillAnimLastNanos == 0L
                            ? 0.05f
                            : Math.min(0.25f, (now - forwardFillAnimLastNanos) / 1.0e9f);
            forwardFillAnimLastNanos = now;
            rowAnimFactor = 1.0f - (float) Math.exp(-dt * 18.0f);
            rowStillVisible = new HashSet<>();
        } else if (forwardFillAnimLastNanos != 0L || !forwardFillRowY.isEmpty()) {
            forwardFillAnimLastNanos = 0L;
            forwardFillRowY.clear();
        }
        for (int i : cachedVisibleIndices) {
            HudItem hi = hudItems.get(i);
            int targetLineY = y + 2 + visibleLine * cachedLineHeight;
            visibleLine++;
            int lineY = targetLineY;
            if (rowStillVisible != null) {
                rowStillVisible.add(i);
                Float prevY = forwardFillRowY.get(i);
                float curY =
                        prevY == null ? targetLineY : prevY + (targetLineY - prevY) * rowAnimFactor;
                if (Math.abs(targetLineY - curY) < 0.5f) curY = targetLineY;
                forwardFillRowY.put(i, curY);
                lineY = Math.round(curY);
            }
            if (cachedCustomFormat) {
//#if MC >= 12001 && MC < 260102
                drawCustomHudRow(context, client, hi, x + 2, lineY + 1, fontScale);
//#elseif MC < 12001
                //$$ drawCustomHudRow(matrices, client, hi, x + 2, lineY + 1, fontScale);
//#else
                //$$ drawCustomHudRow(gfx, ctx, client.font, hi, x + 2, lineY + 1, fontScale);
//#endif
                continue;
            }
//#if MC >= 12101

//#endif
            if (itemScale == 1.0f) {
//#if MC == 11701
                //$$ Minecraft.getInstance().getItemRenderer().renderGuiItem(hi.stack, x + 2, lineY);
//#elseif MC == 11904
                //$$ Minecraft.getInstance()
                        //$$ .getItemRenderer()
                        //$$ .renderAndDecorateFakeItem(matrices, hi.stack, x + 2, lineY);
//#endif
//#if MC >= 12001 && MC < 260102
                context.renderItem(hi.stack, x + 2, lineY);
            } else {
                drawScaledItem(context, hi.stack, x + 2, lineY, itemScale);
//#elseif MC < 12001
            //$$ } else {
                //$$ drawScaledItem(matrices, hi.stack, x + 2, lineY, itemScale);
//#else
                //$$ gfx.item(hi.stack, x + 2, lineY);
            //$$ } else {
                //$$ drawScaledItem(gfx, hi.stack, x + 2, lineY, itemScale);
//#endif
            }
//#if MC >= 12101

//#endif
            drawScaledText(
//#if MC >= 12001 && MC < 260102
                    context,
//#elseif MC < 12001
                    //$$ matrices,
//#else
                    //$$ gfx,
                    //$$ ctx,
//#endif
                    client.font,
                    hi.name,
                    x + 2 + cachedIconSize + 4,
                    lineY + 1,
                    Configs.Colors.HUD_NAME.getIntegerValue(),
                    fontScale);
//#if MC >= 12101

//#endif
            // 数量起始 X：默认整列按最宽数量左对齐（保持原行为）；
            // 右侧锚点时红字统一右对齐到「HUD 右缘 - 盒/组最大宽度」，盒/组紧跟在红字右侧
            int countLeftX = x + cachedTotalW - 8 - cachedCountMaxW;
            int anchor = hudAnchor();
            if (anchor == 2 || anchor == 3) {
                int numW = (int) (client.font.width(String.valueOf(hi.missing)) * fontScale);
                int numberRightX = x + cachedTotalW - 8 - cachedMaxSuffixW;
                countLeftX = numberRightX - numW;
            }
//#if MC >= 12001 && MC < 260102
            drawScaledHudCount(context, client.font, hi.missing, countLeftX, lineY + 1, fontScale);
//#elseif MC < 12001
            //$$ drawScaledHudCount(matrices, client.font, hi.missing, countLeftX, lineY + 1, fontScale);
//#else
            //$$ drawScaledHudCount(gfx, ctx, client.font, hi.missing, countLeftX, lineY + 1, fontScale);
//#endif
        }
        if (rowStillVisible != null) forwardFillRowY.keySet().retainAll(rowStillVisible);

//#if MC < 260102
        // 页码（前移填补模式下按缺失>0的条目数计算页数）
//#endif
        {
            int pageY = y + 2 + maxLines * cachedLineHeight + 2;
            drawScaledText(
//#if MC >= 12001 && MC < 260102
                    context,
//#elseif MC < 12001
                    //$$ matrices,
//#else
                    //$$ gfx,
                    //$$ ctx,
//#endif
                    client.font,
                    cachedPageText,
                    x + (cachedTotalW - cachedPageW) / 2,
                    pageY,
                    0xFFAAAAAA,
                    fontScale);
        }
    }

//#if MC >= 260102
    //$$ /** 自定义格式的整行绘制：只有被两个 | 夹住的片段按 HUD 校准位置居左/居右。 */
    //$$ private static void drawCustomHudRow(
            //$$ GuiGraphicsExtractor gfx,
            //$$ GuiContext ctx,
            //$$ Font font,
            //$$ HudItem item,
            //$$ int startX,
            //$$ int textY,
            //$$ float fontScale) {
        //$$ float itemScale = cachedIconSize / 16.0f;
        //$$ boolean showBox = MaterialDataStore.persistedHudShowBox;
        //$$ boolean showGroup = MaterialDataStore.persistedHudShowGroup;
        //$$ int countColor =
                //$$ item.missing > 0 ? Configs.Colors.HUD_MISSING_COUNT.getIntegerValue() : 0xFF55FF55;
        //$$ boolean rightAligned = hudAnchor() == 2 || hudAnchor() == 3;
        //$$ int segCount = cachedFormatSegments.size();
//$$
        //$$ if (segCount <= 2) {
            //$$ // 没有 | 或只有一个 |：不存在被两个 | 夹住的片段，所有内容按自然宽度依次绘制
            //$$ int cursorX = startX;
            //$$ for (HudFormatSegment segment : cachedFormatSegments) {
                //$$ cursorX =
                        //$$ drawHudSegmentTokens(
                                //$$ gfx,
                                //$$ ctx,
                                //$$ font,
                                //$$ item,
                                //$$ segment,
                                //$$ cursorX,
                                //$$ textY,
                                //$$ fontScale,
                                //$$ itemScale,
                                //$$ showBox,
                                //$$ showGroup,
                                //$$ countColor);
            //$$ }
            //$$ return;
        //$$ }
//$$
        //$$ // 第一个 | 之前：内容左对齐，列宽取本页最大值作为对齐基准
        //$$ drawHudSegmentTokens(
                //$$ gfx,
                //$$ ctx,
                //$$ font,
                //$$ item,
                //$$ cachedFormatSegments.get(0),
                //$$ startX,
                //$$ textY,
                //$$ fontScale,
                //$$ itemScale,
                //$$ showBox,
                //$$ showGroup,
                //$$ countColor);
        //$$ int cursorX = startX + cachedPrefixMaxW;
        //$$ int lastPiped = segCount - 2;
        //$$ for (int s = 1; s <= lastPiped; s++) {
            //$$ HudFormatSegment segment = cachedFormatSegments.get(s);
            //$$ int segMaxW = s < cachedPipedMaxW.length ? cachedPipedMaxW[s] : 0;
            //$$ int segW = measureHudSegment(segment, item, font, fontScale, cachedIconSize);
            //$$ int segX = rightAligned ? cursorX + segMaxW - segW : cursorX;
            //$$ drawHudSegmentTokens(
                    //$$ gfx,
                    //$$ ctx,
                    //$$ font,
                    //$$ item,
                    //$$ segment,
                    //$$ segX,
                    //$$ textY,
                    //$$ fontScale,
                    //$$ itemScale,
                    //$$ showBox,
                    //$$ showGroup,
                    //$$ countColor);
            //$$ // 左侧锚点：最后一段之后按自然宽度继续，| 后的文字不会被人为分散对齐
            //$$ cursorX += (s == lastPiped && !rightAligned) ? segW : segMaxW;
        //$$ }
//$$
        //$$ // 最后一个 | 之后：紧跟对齐片段，按自然宽度绘制
        //$$ drawHudSegmentTokens(
                //$$ gfx,
                //$$ ctx,
                //$$ font,
                //$$ item,
                //$$ cachedFormatSegments.get(segCount - 1),
                //$$ cursorX,
                //$$ textY,
                //$$ fontScale,
                //$$ itemScale,
                //$$ showBox,
                //$$ showGroup,
                //$$ countColor);
    //$$ }
//$$
    //$$ /** 绘制一个格式片段内的所有变量与文字，返回绘制后的 X 坐标。 */
    //$$ private static int drawHudSegmentTokens(
            //$$ GuiGraphicsExtractor gfx,
            //$$ GuiContext ctx,
            //$$ Font font,
            //$$ HudItem item,
            //$$ HudFormatSegment segment,
            //$$ int cursorX,
            //$$ int textY,
            //$$ float fontScale,
            //$$ float itemScale,
            //$$ boolean showBox,
            //$$ boolean showGroup,
            //$$ int countColor) {
        //$$ int iconY = textY - 1;
        //$$ for (HudFormatToken token : segment.tokens()) {
            //$$ switch (token.type()) {
                //$$ case ICON -> {
                    //$$ if (itemScale == 1.0f) {
                        //$$ gfx.item(item.stack, cursorX, iconY);
                    //$$ } else {
                        //$$ drawScaledItem(gfx, item.stack, cursorX, iconY, itemScale);
                    //$$ }
                    //$$ cursorX += cachedIconSize;
                //$$ }
                //$$ case NAME -> {
                    //$$ String text = item.name;
                    //$$ drawScaledText(
                            //$$ gfx,
                            //$$ ctx,
                            //$$ font,
                            //$$ text,
                            //$$ cursorX,
                            //$$ textY,
                            //$$ Configs.Colors.HUD_NAME.getIntegerValue(),
                            //$$ fontScale);
                    //$$ cursorX += (int) (font.width(text) * fontScale);
                //$$ }
                //$$ case ITEM -> {
                    //$$ String text = String.valueOf(item.missing);
                    //$$ drawScaledText(gfx, ctx, font, text, cursorX, textY, countColor, fontScale);
                    //$$ cursorX += (int) (font.width(text) * fontScale);
                //$$ }
                //$$ case BOX -> {
                    //$$ if (showBox && item.missing > 0) {
                        //$$ String text = formatBoxValue(item.missing);
                        //$$ drawScaledText(
                                //$$ gfx,
                                //$$ ctx,
                                //$$ font,
                                //$$ text,
                                //$$ cursorX,
                                //$$ textY,
                                //$$ Configs.Colors.HUD_MISSING_BOX.getIntegerValue(),
                                //$$ fontScale);
                        //$$ cursorX += (int) (font.width(text) * fontScale);
                    //$$ }
                //$$ }
                //$$ case STACK -> {
                    //$$ if (showGroup && item.missing > 0) {
                        //$$ String text = formatStackValue(item.missing);
                        //$$ drawScaledText(
                                //$$ gfx,
                                //$$ ctx,
                                //$$ font,
                                //$$ text,
                                //$$ cursorX,
                                //$$ textY,
                                //$$ Configs.Colors.HUD_MISSING_GROUP.getIntegerValue(),
                                //$$ fontScale);
                        //$$ cursorX += (int) (font.width(text) * fontScale);
                    //$$ }
                //$$ }
                //$$ case LITERAL -> {
                    //$$ if (token.text().isEmpty() == false) {
                        //$$ drawScaledText(
                                //$$ gfx,
                                //$$ ctx,
                                //$$ font,
                                //$$ token.text(),
                                //$$ cursorX,
                                //$$ textY,
                                //$$ 0xFFFFFFFF,
                                //$$ fontScale);
                        //$$ cursorX += (int) (font.width(token.text()) * fontScale);
                    //$$ }
                //$$ }
            //$$ }
        //$$ }
        //$$ return cursorX;
    //$$ }
//$$
//#endif
    /** 绘制按 fontScale 缩放的文字（fontScale==1 时走最快路径）。 */
    private static void drawScaledText(
//#if MC >= 12001 && MC < 260102
            GuiGraphics context, Font tr, String text, int x, int y, int color, float fontScale) {
//#elseif MC < 12001
            //$$ PoseStack matrices, Font tr, String text, int x, int y, int color, float fontScale) {
//#else
            //$$ GuiGraphicsExtractor gfx,
            //$$ GuiContext ctx,
            //$$ Font font,
            //$$ String text,
            //$$ int x,
            //$$ int y,
            //$$ int color,
            //$$ float fontScale) {
//#endif
        if (fontScale == 1.0f) {
//#if MC >= 12001 && MC < 260102
            context.drawString(tr, text, x, y, color, false);
            return;
        }
//#elseif MC < 12001
            //$$ tr.draw(matrices, text, x, y, color);
            //$$ return;
        //$$ }
        //$$ matrices.pushPose();
        //$$ matrices.translate((float) x, (float) y, 0.0f);
        //$$ matrices.scale(fontScale, fontScale, 1.0f);
        //$$ tr.draw(matrices, text, 0, 0, color);
        //$$ matrices.popPose();
//#endif
//#if MC >= 12108 && MC < 260102
        context.pose().pushMatrix();
        context.pose().translate((float) x, (float) y);
        context.pose().scale(fontScale, fontScale);
//#elseif MC >= 12001 && MC < 12108
        //$$ context.pose().pushPose();
        //$$ context.pose().translate((float) x, (float) y, 0.0f);
        //$$ context.pose().scale(fontScale, fontScale, 1.0f);
//#endif
//#if MC >= 12001 && MC < 260102
        context.drawString(tr, text, 0, 0, color, false);
//#endif
//#if MC >= 12108 && MC < 260102
        context.pose().popMatrix();
//#elseif MC >= 12001 && MC < 12108
        //$$ context.pose().popPose();
//#endif
//#if MC < 260102
    }

    /** 绘制按 fontScale 缩放的彩色数量（右对齐由调用方给定的 leftX 决定）。 */
//#else
            //$$ ctx.drawString(font, text, x, y, color);
            //$$ return;
        //$$ }
        //$$ gfx.pose().pushMatrix();
        //$$ gfx.pose().translate((float) x, (float) y);
        //$$ gfx.pose().scale(fontScale, fontScale);
        //$$ ctx.drawString(font, text, 0, 0, color);
        //$$ gfx.pose().popMatrix();
    //$$ }
//$$
    //$$ /** 绘制按 fontScale 缩放的彩色数量（对齐由调用方给定的 leftX 决定）。 */
//#endif
    private static void drawScaledHudCount(
//#if MC >= 12001 && MC < 260102
            GuiGraphics context, Font tr, int count, int leftX, int y, float fontScale) {
//#elseif MC < 12001
            //$$ PoseStack matrices, Font tr, int count, int leftX, int y, float fontScale) {
//#else
            //$$ GuiGraphicsExtractor gfx,
            //$$ GuiContext ctx,
            //$$ Font font,
            //$$ int count,
            //$$ int leftX,
            //$$ int y,
            //$$ float fontScale) {
//#endif
        if (fontScale == 1.0f) {
//#if MC >= 12001 && MC < 260102
            drawHudCount(context, tr, count, leftX, y);
            return;
        }
//#elseif MC < 12001
            //$$ drawHudCount(matrices, tr, count, leftX, y);
            //$$ return;
        //$$ }
        //$$ matrices.pushPose();
        //$$ matrices.translate((float) leftX, (float) y, 0.0f);
        //$$ matrices.scale(fontScale, fontScale, 1.0f);
        //$$ drawHudCount(matrices, tr, count, 0, 0);
        //$$ matrices.popPose();
//#endif
//#if MC >= 12108 && MC < 260102
        context.pose().pushMatrix();
        context.pose().translate((float) leftX, (float) y);
        context.pose().scale(fontScale, fontScale);
//#elseif MC >= 12001 && MC < 12108
        //$$ context.pose().pushPose();
        //$$ context.pose().translate((float) leftX, (float) y, 0.0f);
        //$$ context.pose().scale(fontScale, fontScale, 1.0f);
//#endif
//#if MC >= 12001 && MC < 260102
        drawHudCount(context, tr, count, 0, 0);
//#endif
//#if MC >= 12108 && MC < 260102
        context.pose().popMatrix();
//#elseif MC >= 12001 && MC < 12108
        //$$ context.pose().popPose();
//#elseif MC == 260102
            //$$ drawHudCount(ctx, font, count, leftX, y);
//#elseif MC >= 260200
            //$$ drawHudCount(ctx, count, leftX, y);
//#endif
//#if MC >= 260102
            //$$ return;
        //$$ }
        //$$ gfx.pose().pushMatrix();
        //$$ gfx.pose().translate((float) leftX, (float) y);
        //$$ gfx.pose().scale(fontScale, fontScale);
//#endif
//#if MC == 260102
        //$$ drawHudCount(ctx, font, count, 0, 0);
//#elseif MC >= 260200
        //$$ drawHudCount(ctx, count, 0, 0);
//#endif
//#if MC >= 260102
        //$$ gfx.pose().popMatrix();
//#endif
    }

    /** 缩放绘制物品图标（仅在 scale != 1.0 时使用） */
    private static void drawScaledItem(
//#if MC < 12001
            //$$ PoseStack matrices, ItemStack stack, int x, int y, float scale) {
//#endif
//#if MC >= 12001 && MC < 260102
            GuiGraphics context, ItemStack stack, int x, int y, float scale) {
//#elseif MC == 11701
        //$$ // 1.17.1 的 ItemRenderer 使用 RenderSystem 的模型视图栈，必须在全局栈上做位移与缩放，
        //$$ // 否则传入的 MatrixStack 不会生效，图标会被画到 (0,0) 而看似未渲染
        //$$ PoseStack modelView = RenderSystem.getModelViewStack();
        //$$ modelView.pushPose();
        //$$ modelView.translate((float) x, (float) y, 0.0f);
        //$$ modelView.scale(scale, scale, 1.0f);
        //$$ RenderSystem.applyModelViewMatrix();
        //$$ Minecraft.getInstance().getItemRenderer().renderGuiItem(stack, 0, 0);
        //$$ modelView.popPose();
        //$$ RenderSystem.applyModelViewMatrix();
//#elseif MC == 11904
        //$$ matrices.pushPose();
        //$$ matrices.translate((float) x, (float) y, 0.0f);
        //$$ matrices.scale(scale, scale, 1.0f);
        //$$ Minecraft.getInstance().getItemRenderer().renderAndDecorateFakeItem(matrices, stack, 0, 0);
        //$$ matrices.popPose();
//#endif
//#if MC >= 12108 && MC < 260102
        context.pose().pushMatrix();
        context.pose().translate((float) x, (float) y);
        context.pose().scale(scale, scale);
//#elseif MC >= 12001 && MC < 12108
        //$$ context.pose().pushPose();
        //$$ context.pose().translate((float) x, (float) y, 0.0f);
        //$$ context.pose().scale(scale, scale, 1.0f);
//#endif
//#if MC >= 12001 && MC < 260102
        context.renderItem(stack, 0, 0);
//#endif
//#if MC >= 12108 && MC < 260102
        context.pose().popMatrix();
//#elseif MC >= 12001 && MC < 12108
        //$$ context.pose().popPose();
//#elseif MC >= 260102
            //$$ GuiGraphicsExtractor gfx, ItemStack stack, int x, int y, float scale) {
        //$$ gfx.pose().pushMatrix();
        //$$ gfx.pose().translate((float) x, (float) y);
        //$$ gfx.pose().scale(scale, scale);
        //$$ gfx.item(stack, 0, 0);
        //$$ gfx.pose().popMatrix();
//#endif
    }
}
