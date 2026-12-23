//#if MC == 260102
package com.litematlist.preview;

import com.litematlist.LitematicaBridge;
import com.litematlist.LitematicaBridge.LayerFilter;
import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.PoseStack;
import com.litematlist.config.Hotkeys;
import com.mojang.blaze3d.platform.InputConstants;
import fi.dy.masa.litematica.schematic.LitematicaSchematic;
import fi.dy.masa.malilib.gui.widgets.WidgetBase;
import fi.dy.masa.malilib.util.LayerMode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.GlobalSettingsUniform;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.joml.*;
import org.lwjgl.system.MemoryStack;

import java.lang.Math;
import java.nio.ByteBuffer;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

// Extending malilib widget, but using vanilla inside
public class SchematicPreviewWidget extends WidgetBase {

    private final Renderer renderer = new Renderer(mc);
    private final Runnable tickAction = this::tick;
    private final List<AbstractWidget> buttons;
    private final Vector3f rotOrigin = new Vector3f();
    private final PreviewsCache cache;
    private final boolean nonStatic;
    private Path schematicFile;
    private LitematicaSchematic lastSchematic;
    private RenderTarget framebuffer;
    private boolean mouseDragging;
    private int lastMouseX;
    private int lastMouseY;
    private boolean fullscreen;
    private OnOffButton lastHoveredButton;
    private boolean freecam;
    private float distance;
    private float yRot;
    private float xRot;
    // 层级过滤（「同步投影渲染层」）：非 null 时只渲染原理图对应层级（切面自动可见），
    // 界面存续期间跟随渲染层规则变化自动重建
    private static final long LAYER_FILTER_DEBOUNCE_MS = 1000;
    // 按钮尺寸与图标纹理尺寸一致（22px）：绘制与点击判定均为 22x22
    private static final int BUTTON_SIZE = 22;
    @Nullable
    private final OnOffButton fullscreenButton;
    @Nullable
    private LayerFilter layerFilter;
    @Nullable
    private String lastAppliedLayerSignature;
    @Nullable
    private String pendingLayerSignature;
    private long pendingLayerSignatureTime;
    private boolean disposed;

    // ---- 全屏预览：方块悬停高亮、点击查看详情、角点选区与渲染层规则 ----
    @Nullable
    private BlockPos hoveredBlock;
    @Nullable
    private BlockPos selectedBlock;
    @Nullable
    private BlockPos leftPressBlock;
    private boolean leftDragged;
    private boolean leftPressed;
    private boolean hasHoverState;
    private int lastHoverMouseX, lastHoverMouseY;
    private double lastHoverCamX, lastHoverCamY, lastHoverCamZ;
    private float lastHoverPitch, lastHoverYaw;
    @Nullable
    private BlockPos outlineCachePos1, outlineCachePos2;
    @Nullable
    private java.util.List<AABB> outlineCacheBoxes1, outlineCacheBoxes2;
    private Object outlineCacheSchematic;
    @Nullable
    private BlockPos selectionCorner1, selectionCorner2;
    private boolean selectionHotkey1Held, selectionHotkey2Held;
    @Nullable
    private OnOffButton selectionButton;
    private boolean selectionUiVisible = true;
    @Nullable
    private OnOffButton layerButton;
    private boolean localSchematic;
    private boolean layerPanelVisible;
    private static final LayerMode[] LAYER_MODE_ORDER = {
            LayerMode.ALL, LayerMode.SINGLE_LAYER, LayerMode.LAYER_RANGE,
            LayerMode.ALL_BELOW, LayerMode.ALL_ABOVE
    };
    private LayerMode localLayerMode = LayerMode.ALL;
    private Direction.Axis localLayerAxis = Direction.Axis.Y;
    private int localLayerSingle;
    private int localLayerAbove;
    private int localLayerBelow;
    private int localLayerRangeMin;
    private int localLayerRangeMax;
    /** 坐标轴显示开关（所有预览实例共享，由左上角按钮切换） */
    public static boolean axesVisible;
    @Nullable
    private OnOffButton axesButton;
    /** 紧凑预览模式：只渲染原理图本身，不绘制按钮和方块信息面板（用于方块配置页内嵌） */
    private boolean compactPreview;

    public SchematicPreviewWidget(PreviewsCache cache, boolean nonStatic, @Nullable LayerFilter layerFilter) {
        super(0, 0, 0, 0);
        this.cache = cache;
        this.nonStatic = nonStatic;
        this.layerFilter = layerFilter;
        this.lastAppliedLayerSignature = LitematicaBridge.getRenderLayerStateSignature();
        buttons = new java.util.ArrayList<>();
        if (nonStatic) {
            buttons.add(new OnOffButton(
                    BUTTON_SIZE,
                    BUTTON_SIZE,
                    Component.translatable("litematlist.preview.fullscreen"),
                    this::toggleFullscreen,
                    PreviewManager.sprite("fullscreen_on"),
                    PreviewManager.sprite("fullscreen_on_focused"),
                    PreviewManager.sprite("fullscreen_off"),
                    PreviewManager.sprite("fullscreen_off_focused")
            ));
            buttons.add(new OnOffButton(
                    BUTTON_SIZE,
                    BUTTON_SIZE,
                    Component.translatable("litematlist.preview.freecam"),
                    this::toggleFreecam,
                    PreviewManager.sprite("freecam_on"),
                    PreviewManager.sprite("freecam_on_focused"),
                    PreviewManager.sprite("freecam_off"),
                    PreviewManager.sprite("freecam_off_focused")
            ));
            selectionButton = new OnOffButton(
                    BUTTON_SIZE,
                    BUTTON_SIZE,
                    Component.translatable("litematlist.preview.region"),
                    this::toggleSelectionUi,
                    PreviewManager.sprite("3d_region_off"),
                    PreviewManager.sprite("3d_region_off"),
                    PreviewManager.sprite("3d_region_on"),
                    PreviewManager.sprite("3d_region_on")
            );
            selectionButton.setOn(selectionUiVisible);
            buttons.add(selectionButton);
            layerButton = new OnOffButton(
                    BUTTON_SIZE,
                    BUTTON_SIZE,
                    Component.translatable("litematlist.preview.layers"),
                    this::toggleLayerPanel,
                    PreviewManager.sprite("floor_off"),
                    PreviewManager.sprite("floor_off"),
                    PreviewManager.sprite("floor_on"),
                    PreviewManager.sprite("floor_on")
            );
            layerButton.setOn(layerPanelVisible);
            buttons.add(layerButton);
            axesButton = new OnOffButton(
                    BUTTON_SIZE,
                    BUTTON_SIZE,
                    Component.translatable("litematlist.preview.axes"),
                    value -> axesVisible = value,
                    // OnOffButton 的前两个纹理用于关闭状态、后两个用于开启状态
                    PreviewManager.sprite("xyz_off"),
                    PreviewManager.sprite("xyz_off"),
                    PreviewManager.sprite("xyz_on"),
                    PreviewManager.sprite("xyz_on")
            );
            axesButton.setOn(axesVisible);
            buttons.add(axesButton);
        }
        fullscreenButton = nonStatic ? (OnOffButton) buttons.get(0) : null;
    }

    public void setSchematic(Path schematicFile) {
        this.schematicFile = schematicFile;
    }

    /** 紧凑预览模式：只渲染原理图本身，不绘制按钮和方块信息面板（用于方块配置页内嵌） */
    public void setCompactPreview(boolean compact) {
        this.compactPreview = compact;
    }

    public boolean compactMouseClicked(MouseButtonEvent click, boolean doubleClick) {
        return onMouseClickedImpl(click, doubleClick);
    }

    public void compactMouseReleased(MouseButtonEvent click) {
        onMouseReleasedImpl(click);
    }

    public boolean compactMouseScrolled(double x, double y, double horizontal, double vertical) {
        return onMouseScrolledImpl(x, y, horizontal, vertical);
    }

    // ==================== 填充 / 替换工具 ====================

    /** 当前加载的原理图 */
    @Nullable
    public LitematicaSchematic getLoadedSchematic() {
        return this.lastSchematic;
    }

    /** 当前原理图文件路径 */
    @Nullable
    public Path getSchematicFilePath() {
        return this.schematicFile;
    }

    /** 当前准星/鼠标悬停的方块状态（供填充工具中键选取） */
    @Nullable
    public BlockState getHoveredBlockState() {
        if (this.hoveredBlock == null || this.renderer.renderer == null) {
            return null;
        }
        return this.renderer.renderer.getHoverBlockState(this.hoveredBlock);
    }

    /** 判断某种坐标解释（2=区域局部，0=文件，1=渲染）是否与任一区域相交 */
    private boolean hasIntersection(int minX, int minY, int minZ, int maxX, int maxY, int maxZ,
                                    int mode, int originX, int originY, int originZ) {
        for (Map.Entry<String, BlockPos> entry : this.lastSchematic.getAreaPositions().entrySet()) {
            BlockPos areaPos = entry.getValue();
            BlockPos size = this.lastSchematic.getAreaSize(entry.getKey());
            if (areaPos == null || size == null) {
                continue;
            }
            int sizeX = Math.abs(size.getX());
            int sizeY = Math.abs(size.getY());
            int sizeZ = Math.abs(size.getZ());
            int areaMinX = areaPos.getX() + (size.getX() < 0 ? size.getX() + 1 : 0);
            int areaMinY = areaPos.getY() + (size.getY() < 0 ? size.getY() + 1 : 0);
            int areaMinZ = areaPos.getZ() + (size.getZ() < 0 ? size.getZ() + 1 : 0);
            int startX;
            int startY;
            int startZ;
            int endX;
            int endY;
            int endZ;
            if (mode == 2) {
                startX = Math.max(0, minX);
                startY = Math.max(0, minY);
                startZ = Math.max(0, minZ);
                endX = Math.min(sizeX - 1, maxX);
                endY = Math.min(sizeY - 1, maxY);
                endZ = Math.min(sizeZ - 1, maxZ);
            } else {
                int fileMinX = minX + (mode == 1 ? originX : 0);
                int fileMinY = minY + (mode == 1 ? originY : 0);
                int fileMinZ = minZ + (mode == 1 ? originZ : 0);
                int fileMaxX = maxX + (mode == 1 ? originX : 0);
                int fileMaxY = maxY + (mode == 1 ? originY : 0);
                int fileMaxZ = maxZ + (mode == 1 ? originZ : 0);
                startX = Math.max(fileMinX, areaMinX) - areaMinX;
                startY = Math.max(fileMinY, areaMinY) - areaMinY;
                startZ = Math.max(fileMinZ, areaMinZ) - areaMinZ;
                endX = Math.min(fileMaxX, areaMinX + sizeX - 1) - areaMinX;
                endY = Math.min(fileMaxY, areaMinY + sizeY - 1) - areaMinY;
                endZ = Math.min(fileMaxZ, areaMinZ + sizeZ - 1) - areaMinZ;
            }
            if (startX <= endX && startY <= endY && startZ <= endZ) {
                return true;
            }
        }
        return false;
    }

    /** 将选区范围内的方块全部替换为目标方块状态 */
    public boolean fillSelection(BlockState state) {
        BlockPos corner1 = getSelectionCornerFile(1);
        BlockPos corner2 = getSelectionCornerFile(2);
        if (corner1 == null || corner2 == null || this.lastSchematic == null) {
            return false;
        }
        int minX = Math.min(corner1.getX(), corner2.getX());
        int minY = Math.min(corner1.getY(), corner2.getY());
        int minZ = Math.min(corner1.getZ(), corner2.getZ());
        int maxX = Math.max(corner1.getX(), corner2.getX());
        int maxY = Math.max(corner1.getY(), corner2.getY());
        int maxZ = Math.max(corner1.getZ(), corner2.getZ());
        int originX = this.renderer.getAreasOrigin(0);
        int originY = this.renderer.getAreasOrigin(1);
        int originZ = this.renderer.getAreasOrigin(2);

        // 角点坐标按 .litematic 内部局部坐标处理：优先直接作为区域局部坐标，
        // 其次再尝试文件坐标/渲染坐标解释；先做范围预判，跳过与所有区域都不相交的解释
        int changed = 0;
        for (int mode : new int[]{2, 0, 1}) {
            if (!hasIntersection(minX, minY, minZ, maxX, maxY, maxZ, mode,
                    originX, originY, originZ)) {
                continue;
            }
            changed = fillPass(minX, minY, minZ, maxX, maxY, maxZ, state, mode,
                    originX, originY, originZ);
            if (changed > 0) {
                break;
            }
        }
        if (changed > 0) {
            // 重建网格，让填充结果立即出现在预览中
            this.renderer.rebuild(this.lastSchematic, effectiveLayerFilter());
        }
        com.litematlist.LitematListMod.LOGGER.info("[FillTool] fillSelection 实际修改方块数={}", changed);
        return changed > 0;
    }

    /**
     * 执行一次填充尝试。
     * mode 0：角点视为文件坐标；mode 1：角点视为渲染坐标（加 areasOrigin）；
     * mode 2：角点直接视为区域局部坐标。
     */
    private int fillPass(int minX, int minY, int minZ, int maxX, int maxY, int maxZ,
                         BlockState state, int mode, int originX, int originY, int originZ) {
        int changed = 0;
        for (Map.Entry<String, BlockPos> entry : this.lastSchematic.getAreaPositions().entrySet()) {
            String area = entry.getKey();
            BlockPos areaPos = entry.getValue();
            BlockPos size = this.lastSchematic.getAreaSize(area);
            fi.dy.masa.litematica.schematic.container.LitematicaBlockStateContainer container =
                    this.lastSchematic.getSubRegionContainer(area);
            if (areaPos == null || size == null || container == null) {
                continue;
            }
            int sizeX = Math.abs(size.getX());
            int sizeY = Math.abs(size.getY());
            int sizeZ = Math.abs(size.getZ());
            int areaMinX = areaPos.getX() + (size.getX() < 0 ? size.getX() + 1 : 0);
            int areaMinY = areaPos.getY() + (size.getY() < 0 ? size.getY() + 1 : 0);
            int areaMinZ = areaPos.getZ() + (size.getZ() < 0 ? size.getZ() + 1 : 0);
            int startX;
            int startY;
            int startZ;
            int endX;
            int endY;
            int endZ;
            if (mode == 2) {
                startX = Math.max(0, minX);
                startY = Math.max(0, minY);
                startZ = Math.max(0, minZ);
                endX = Math.min(sizeX - 1, maxX);
                endY = Math.min(sizeY - 1, maxY);
                endZ = Math.min(sizeZ - 1, maxZ);
            } else {
                int fileMinX = minX + (mode == 1 ? originX : 0);
                int fileMinY = minY + (mode == 1 ? originY : 0);
                int fileMinZ = minZ + (mode == 1 ? originZ : 0);
                int fileMaxX = maxX + (mode == 1 ? originX : 0);
                int fileMaxY = maxY + (mode == 1 ? originY : 0);
                int fileMaxZ = maxZ + (mode == 1 ? originZ : 0);
                startX = Math.max(fileMinX, areaMinX) - areaMinX;
                startY = Math.max(fileMinY, areaMinY) - areaMinY;
                startZ = Math.max(fileMinZ, areaMinZ) - areaMinZ;
                endX = Math.min(fileMaxX, areaMinX + sizeX - 1) - areaMinX;
                endY = Math.min(fileMaxY, areaMinY + sizeY - 1) - areaMinY;
                endZ = Math.min(fileMaxZ, areaMinZ + sizeZ - 1) - areaMinZ;
            }
            if (startX > endX || startY > endY || startZ > endZ) {
                continue;
            }
            Map<BlockPos, ?> tileEntities = this.lastSchematic.getBlockEntityMapForRegion(area);
            // 一次性删除选区内的方块实体，避免每个方块都分配 BlockPos
            if (tileEntities != null && !tileEntities.isEmpty()) {
                tileEntities.keySet().removeIf(p -> p.getX() >= startX && p.getX() <= endX
                        && p.getY() >= startY && p.getY() <= endY
                        && p.getZ() >= startZ && p.getZ() <= endZ);
            }
            for (int x = startX; x <= endX; x++) {
                for (int y = startY; y <= endY; y++) {
                    for (int z = startZ; z <= endZ; z++) {
                        container.set(x, y, z, state);
                        changed++;
                    }
                }
            }
        }
        return changed;
    }

    /**
     * 将角点选区内所有匹配 from 的方块替换为 to。
     * precise=true 时要求完整 BlockState（含特殊属性）相等；
     * false 时只匹配方块类型（类似原版 replace 指令）。
     */
    public int replaceBlocks(BlockState from, BlockState to, boolean precise) {
        if (from == null || to == null || this.lastSchematic == null) {
            return 0;
        }
        BlockPos corner1 = getSelectionCornerFile(1);
        BlockPos corner2 = getSelectionCornerFile(2);
        if (corner1 == null || corner2 == null) {
            return 0;
        }
        int minX = Math.min(corner1.getX(), corner2.getX());
        int minY = Math.min(corner1.getY(), corner2.getY());
        int minZ = Math.min(corner1.getZ(), corner2.getZ());
        int maxX = Math.max(corner1.getX(), corner2.getX());
        int maxY = Math.max(corner1.getY(), corner2.getY());
        int maxZ = Math.max(corner1.getZ(), corner2.getZ());
        int originX = this.renderer.getAreasOrigin(0);
        int originY = this.renderer.getAreasOrigin(1);
        int originZ = this.renderer.getAreasOrigin(2);

        // 与填充一致：先做范围预判，只扫描与区域相交的坐标解释
        int changed = 0;
        for (int mode : new int[]{2, 0, 1}) {
            if (!hasIntersection(minX, minY, minZ, maxX, maxY, maxZ, mode,
                    originX, originY, originZ)) {
                continue;
            }
            changed = replacePass(from, to, precise, minX, minY, minZ, maxX, maxY, maxZ, mode,
                    originX, originY, originZ);
            if (changed > 0) {
                break;
            }
        }
        if (changed > 0) {
            this.renderer.rebuild(this.lastSchematic, effectiveLayerFilter());
        }
        com.litematlist.LitematListMod.LOGGER.info(
                "[FillTool] replaceBlocks from={} to={} precise={} changed={}",
                from, to, precise, changed);
        return changed;
    }

    /** 在选区内执行一次替换尝试（mode 含义与 fillPass 相同） */
    private int replacePass(BlockState from, BlockState to, boolean precise,
                            int minX, int minY, int minZ, int maxX, int maxY, int maxZ,
                            int mode, int originX, int originY, int originZ) {
        int changed = 0;
        for (Map.Entry<String, BlockPos> entry : this.lastSchematic.getAreaPositions().entrySet()) {
            String area = entry.getKey();
            BlockPos areaPos = entry.getValue();
            BlockPos size = this.lastSchematic.getAreaSize(area);
            fi.dy.masa.litematica.schematic.container.LitematicaBlockStateContainer container =
                    this.lastSchematic.getSubRegionContainer(area);
            if (areaPos == null || size == null || container == null) {
                continue;
            }
            int sizeX = Math.abs(size.getX());
            int sizeY = Math.abs(size.getY());
            int sizeZ = Math.abs(size.getZ());
            int areaMinX = areaPos.getX() + (size.getX() < 0 ? size.getX() + 1 : 0);
            int areaMinY = areaPos.getY() + (size.getY() < 0 ? size.getY() + 1 : 0);
            int areaMinZ = areaPos.getZ() + (size.getZ() < 0 ? size.getZ() + 1 : 0);
            int startX;
            int startY;
            int startZ;
            int endX;
            int endY;
            int endZ;
            if (mode == 2) {
                startX = Math.max(0, minX);
                startY = Math.max(0, minY);
                startZ = Math.max(0, minZ);
                endX = Math.min(sizeX - 1, maxX);
                endY = Math.min(sizeY - 1, maxY);
                endZ = Math.min(sizeZ - 1, maxZ);
            } else {
                int fileMinX = minX + (mode == 1 ? originX : 0);
                int fileMinY = minY + (mode == 1 ? originY : 0);
                int fileMinZ = minZ + (mode == 1 ? originZ : 0);
                int fileMaxX = maxX + (mode == 1 ? originX : 0);
                int fileMaxY = maxY + (mode == 1 ? originY : 0);
                int fileMaxZ = maxZ + (mode == 1 ? originZ : 0);
                startX = Math.max(fileMinX, areaMinX) - areaMinX;
                startY = Math.max(fileMinY, areaMinY) - areaMinY;
                startZ = Math.max(fileMinZ, areaMinZ) - areaMinZ;
                endX = Math.min(fileMaxX, areaMinX + sizeX - 1) - areaMinX;
                endY = Math.min(fileMaxY, areaMinY + sizeY - 1) - areaMinY;
                endZ = Math.min(fileMaxZ, areaMinZ + sizeZ - 1) - areaMinZ;
            }
            if (startX > endX || startY > endY || startZ > endZ) {
                continue;
            }
            Map<BlockPos, ?> tileEntities = this.lastSchematic.getBlockEntityMapForRegion(area);
            for (int x = startX; x <= endX; x++) {
                for (int y = startY; y <= endY; y++) {
                    for (int z = startZ; z <= endZ; z++) {
                        BlockState current = container.get(x, y, z);
                        if (current == null) {
                            continue;
                        }
                        boolean matches = precise
                                ? current.equals(from)
                                : current.getBlock() == from.getBlock();
                        if (matches) {
                            container.set(x, y, z, to);
                            if (tileEntities != null) {
                                tileEntities.remove(new BlockPos(x, y, z));
                            }
                            changed++;
                        }
                    }
                }
            }
        }
        return changed;
    }

    /** 另存当前（已修改）原理图 */
    public boolean saveSchematicTo(Path file) {
        if (this.lastSchematic == null || file == null || file.getParent() == null) {
            return false;
        }
        return this.lastSchematic.writeToFile(file.getParent(), file.getFileName().toString(), true);
    }

    /** 丢弃内存中的填充修改，下次渲染重新从磁盘读取原文件 */
    public void discardSchematicChanges() {
        if (this.schematicFile != null) {
            this.cache.evict(this.schematicFile);
        }
        this.lastSchematic = null;
    }

    public void renderPreviewAndOverlay(GuiGraphicsExtractor context, int x, int y, int width, int height) {
        PreviewManager.addTickable(tickAction);
        if (x != this.x || y != this.y || width != this.width || height != this.height) {
            setPosition(x, y);
            setWidth(width);
            setHeight(height);
            resized();
        }
        int centerX = x + (width >> 1);
        int centerY = y + ((height - 10) >> 1);
        CompletableFuture<LitematicaSchematic> loadingSchematic = cache.getSchematic(schematicFile);
        if (loadingSchematic.isDone()) {
            LitematicaSchematic schematic;
            if (!loadingSchematic.isCompletedExceptionally() && (schematic = loadingSchematic.join()) != null) {
                int maxVolume = PreviewOptions.PREVIEW_MAX_VOLUME;
                Vec3i size;
                if (nonStatic || maxVolume == 0 || (size = schematic.getTotalSize()).getX() * size.getY() * size.getZ() <= maxVolume) {
                    if (lastSchematic == null || !(lastSchematic == schematic || Objects.equals(lastSchematic.getFile(), schematic.getFile()))) {
                        lastSchematic = schematic;
                        selectionCorner1 = null;
                        selectionCorner2 = null;
                        renderer.newSchematic(schematic, layerFilter);
                        resetCameraPos();
                    } else if (renderer.renderer == null) {
                        // 从方块选择/配置子界面返回时渲染器可能已释放，重建以免空指针
                        renderer.newSchematic(lastSchematic, effectiveLayerFilter());
                    }
                    if (!renderer.isBuildingTerrainOrStart()) {
                        renderPreviewAndOverlay(context, mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
                    } else {
                        context.centeredText(textRenderer, "Building terrain...", centerX, centerY, 0xFFBBBBBB);
                    }
                } else {
                    context.centeredText(textRenderer, "Too big", centerX, centerY, 0xFFBBBBBB);
                }
            } else {
                context.centeredText(textRenderer, "Preview load failed", centerX, centerY, 0xFFFF5555);
            }
        } else {
            context.centeredText(textRenderer, "Loading preview...", centerX, centerY, 0xFFBBBBBB);
        }
    }

    private void resized() {
        int x = this.x + 1;
        int y = this.y + 1;
        for (AbstractWidget button : buttons) {
            button.setPosition(x, y);
            x += button.getWidth() + 2;
        }
    }

    private void renderPreviewAndOverlay(GuiGraphicsExtractor context, float tickDelta) {
        if (fullscreen) {
            context.fill(0, 0, context.guiWidth(), context.guiHeight(), 0xFF000000);
        }
        boolean framebufferUpdated = prepareFramebuffer();
        if (nonStatic || framebufferUpdated || renderer.needsReRender()) {
            RenderSystem.getDevice().createCommandEncoder().clearColorAndDepthTextures(
                    framebuffer.getColorTexture(),
                    0,
                    framebuffer.getDepthTexture(),
                    1.0
            );
            renderer.render(framebuffer, tickDelta);
        }
        context.guiRenderState.addGuiElement(new BlitRenderState(
                RenderPipelines.GUI_TEXTURED,
                TextureSetup.singleTexture(framebuffer.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR)),
                new Matrix3x2f(context.pose()),
                x,
                y,
                x + width,
                y + height,
                0.0F,
                1.0F,
                1.0F,
                0.0F,
                0xFFFFFFFF,
                context.scissorStack.peek()
        ));
        updateHoveredBlock();
        renderOverlay(context, tickDelta);
    }

    private boolean prepareFramebuffer() {
        double scale = mc.getWindow().getGuiScale();
        int scaledWidth = (int) (scale * width);
        int scaledHeight = (int) (scale * height);
        if (framebuffer == null) {
            framebuffer = new TextureTarget("SchematicPreview", scaledWidth, scaledHeight, true);
            return true;
        }
        if (framebuffer.width != scaledWidth || framebuffer.height != scaledHeight) {
            framebuffer.resize(scaledWidth, scaledHeight);
            return true;
        }
        return false;
    }

    private void renderOverlay(GuiGraphicsExtractor context, float tickDelta) {
        if (this.compactPreview) {
            return;
        }
        int mouseX = getMouseX();
        int mouseY = getMouseY();
        PreviewOverlay26 overlay = new PreviewOverlay26(context);
        OnOffButton hoveredButton = null;
        for (AbstractWidget button : buttons) {
            if (!fullscreen && (button == selectionButton || button == layerButton || button == axesButton)) {
                continue;
            }
            if (button == layerButton && !localSchematic) {
                continue;
            }
            button.extractRenderState(context, mouseX, mouseY, tickDelta);
            // 26.x 的预览按钮是自绘控件，悬停提示需要手动绘制（最后统一画，避免被其他按钮盖住）
            if (button.isHovered() && button instanceof OnOffButton onOffButton) {
                hoveredButton = onOffButton;
            }
        }
        lastHoveredButton = hoveredButton;
        // 全屏界面中延后到角点/渲染层面板绘制完成后再画提示，避免提示被面板盖住
        if (hoveredButton != null && !fullscreen) {
            drawButtonTooltip(overlay, hoveredButton.getHoverText().getString(), mouseX, mouseY);
        }
        renderAxes(overlay);
        renderBlockHighlight(overlay);
        renderSelectedBlockInfo(overlay);
    }

    /** 绘制以原理图 0,0,0 为原点、仅沿北侧与西侧边框的红色 X 轴和蓝色 Z 轴 */
    private void renderAxes(PreviewOverlay26 overlay) {
        if (!axesVisible || this.lastSchematic == null || renderer.renderer == null) {
            return;
        }
        Vec3i size = this.lastSchematic.getTotalSize();
        if (size == null || size.getX() <= 0 || size.getZ() <= 0) {
            return;
        }
        PreviewProjection projection = buildProjection();
        // Minecraft 的 +X 为东
        drawAxisLine(overlay, projection, 0.0, 0.0, 0.0, size.getX(), 0.0, 0.0, 0xFFFF3333, "E(X)");
        // Minecraft 的 +Z 为南，蓝色轴标识应为 S(Z)
        drawAxisLine(overlay, projection, 0.0, 0.0, 0.0, 0.0, 0.0, size.getZ(), 0xFF3333FF, "S(Z)");
    }

    private void drawAxisLine(PreviewOverlay26 overlay, PreviewProjection projection,
                              double x0, double y0, double z0,
                              double x1, double y1, double z1, int color, String label) {
        double[] start = projection.project(x0, y0, z0);
        double[] end = projection.project(x1, y1, z1);
        if (start == null || end == null) {
            return;
        }
        overlay.line(start[0], start[1], end[0], end[1], color);
        overlay.line(start[0], start[1] + 1, end[0], end[1] + 1, color);
        double dx = end[0] - start[0];
        double dy = end[1] - start[1];
        double length = Math.sqrt(dx * dx + dy * dy);
        if (length > 1.0E-4) {
            double ux = dx / length;
            double uy = dy / length;
            double arrow = 8.0;
            double angle = Math.toRadians(25.0);
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            double ax = end[0] - arrow * (ux * cos - uy * sin);
            double ay = end[1] - arrow * (uy * cos + ux * sin);
            double bx = end[0] - arrow * (ux * cos + uy * sin);
            double by = end[1] - arrow * (uy * cos - ux * sin);
            overlay.line(end[0], end[1], ax, ay, color);
            overlay.line(end[0], end[1], bx, by, color);
        }
        overlay.text(label, (int) end[0] + 3, (int) end[1] - 10, color, true);
    }

    /**
     * 在全屏界面中于面板绘制完成后再绘制按钮悬停提示，确保提示位于最上层
     */
    public void renderButtonTooltip(GuiGraphicsExtractor context) {
        if (lastHoveredButton == null) {
            return;
        }
        PreviewOverlay26 overlay = new PreviewOverlay26(context);
        drawButtonTooltip(overlay, lastHoveredButton.getHoverText().getString(), getMouseX(), getMouseY());
    }

    private void drawButtonTooltip(PreviewOverlay26 overlay, String text, int mouseX, int mouseY) {
        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int width = overlay.textWidth(text) + 8;
        int x = Math.min(mouseX + 8, screenWidth - width - 2);
        int y = mouseY + 12;
        overlay.fill(x, y, x + width, y + 12, 0xF0000000);
        overlay.fill(x, y, x + width, y + 1, 0xFF55FFFF);
        overlay.text(text, x + 4, y + 3, 0xFFFFFFFF, false);
    }

    private void toggleFullscreen(boolean fullscreen) {
        if (fullscreen) {
            if (this.fullscreen) {
                return; // 已处于全屏界面中，避免再叠加打开一层全屏界面
            }
            mc.setScreen(new GuiSchematicPreviewFullscreen(mc.screen, this));
        } else {
            if (mc.screen != null) {
                mc.screen.onClose();
            }
        }
    }

    public void setFullScreen(boolean fullscreen) {
        this.fullscreen = fullscreen;
        if (fullscreenButton != null) {
            fullscreenButton.setOn(fullscreen);
        }
    }

    private void toggleFreecam(boolean freecam) {
        this.freecam = freecam;
        if (!freecam) {
            resetCameraPos();
        }
    }

    private void resetCameraPos() {
        Vec3i size = lastSchematic.getMetadata().getEnclosingSize();
        rotOrigin.set(size.getX() * 0.5F, size.getY() * 0.3F, size.getZ() * 0.5F);
        yRot = (float) PreviewOptions.PREVIEW_ROTATION_Y;
        xRot = (float) PreviewOptions.PREVIEW_ROTATION_X;
        distance = Mth.sqrt(Mth.lengthSquared(size.getX() * 0.5F, size.getY() * 0.7F, size.getZ() * 0.5F)) * 2.0F;
        updateRendererCameraPos();
        renderer.resetPosition();
    }

    private void updateRendererCameraPos() {
        renderer.setRotation(-xRot, yRot);
        Vector3f offset = getRotationVec(xRot, 180.0F + yRot).mul(-distance);
        renderer.setPos(rotOrigin.x + offset.x, rotOrigin.y + offset.y, rotOrigin.z + offset.z);
    }

    public void tick() {
        if (nonStatic) {
            renderer.tick();
            pollSelectionHotkeys();
            if (mouseDragging) {
                int x = getMouseX();
                int y = getMouseY();
                int deltaX = x - lastMouseX;
                int deltaY = y - lastMouseY;
                if (deltaX != 0 || deltaY != 0) {
                    if (Math.abs(deltaX) > 2 || Math.abs(deltaY) > 2) {
                        leftDragged = true;
                    }
                    mouseDragged(deltaX, deltaY);
                    lastMouseX = x;
                    lastMouseY = y;
                }
            }
            checkLayerFilterChanged();
        }
    }

    /**
     * 跟随「同步投影渲染层」的渲染层规则变化自动重建预览：
     * 签名变化后稳定 1 秒（防抖）才应用，避免玩家切换渲染层时反复重建。
     */
    private void checkLayerFilterChanged() {
        if (lastSchematic == null || schematicFile == null) {
            return;
        }
        if (localSchematic) {
            return;
        }
        String signature = LitematicaBridge.getRenderLayerStateSignature();
        if (Objects.equals(signature, lastAppliedLayerSignature)) {
            pendingLayerSignature = null;
            return;
        }
        long now = System.currentTimeMillis();
        if (Objects.equals(signature, pendingLayerSignature)) {
            if (now - pendingLayerSignatureTime < LAYER_FILTER_DEBOUNCE_MS) {
                return;
            }
            pendingLayerSignature = null;
            lastAppliedLayerSignature = signature;
            layerFilter = LitematicaBridge.computeRenderLayerFilter(schematicFile);
            renderer.newSchematic(lastSchematic, layerFilter);
        } else {
            pendingLayerSignature = signature;
            pendingLayerSignatureTime = now;
        }
    }

    // ---- 全屏预览增强：悬停/详情/容器/角点选区/渲染层规则 ----

    @Nullable
    public BlockPos getSelectionCornerFile(int corner) {
        BlockPos renderPos = corner == 1 ? selectionCorner1 : selectionCorner2;
        if (renderPos == null || renderer.renderer == null) {
            return null;
        }
        return renderer.renderer.toSchematicPos(renderPos);
    }

    public boolean setSelectionCornerFromSchematic(int corner, BlockPos schematicPos) {
        if (renderer.renderer == null) {
            return false;
        }
        setSelectionCorner(corner, renderer.renderer.toRenderPos(schematicPos));
        return true;
    }

    public void setSelectionCorner(int corner, @Nullable BlockPos renderPos) {
        if (corner == 1) {
            selectionCorner1 = renderPos;
        } else {
            selectionCorner2 = renderPos;
        }
    }

    private void toggleSelectionUi(boolean visible) {
        selectionUiVisible = visible;
    }

    public boolean isSelectionUiVisible() {
        return selectionUiVisible;
    }

    public void setLocalSchematic(boolean local) {
        this.localSchematic = local;
    }

    public boolean isLocalSchematic() {
        return localSchematic;
    }

    private void toggleLayerPanel(boolean visible) {
        layerPanelVisible = visible;
    }

    public boolean isLayerPanelVisible() {
        return layerPanelVisible;
    }

    public LayerMode getLocalLayerMode() {
        return localLayerMode;
    }

    public Direction.Axis getLocalLayerAxis() {
        return localLayerAxis;
    }

    public int getLocalLayerAxisSize() {
        if (lastSchematic == null) {
            return 1;
        }
        Vec3i size = lastSchematic.getTotalSize();
        if (size == null) {
            return 1;
        }
        int value = switch (localLayerAxis) {
            case X -> size.getX();
            case Z -> size.getZ();
            default -> size.getY();
        };
        return Math.max(1, value);
    }

    public int getLocalLayerValue(boolean isMax) {
        return switch (localLayerMode) {
            case SINGLE_LAYER -> localLayerSingle;
            case ALL_ABOVE -> localLayerAbove;
            case ALL_BELOW -> localLayerBelow;
            case LAYER_RANGE -> isMax ? localLayerRangeMax : localLayerRangeMin;
            default -> 0;
        };
    }

    public void cycleLocalLayerMode(boolean forward) {
        int index = 0;
        for (int i = 0; i < LAYER_MODE_ORDER.length; i++) {
            if (LAYER_MODE_ORDER[i] == localLayerMode) {
                index = i;
                break;
            }
        }
        int next = forward
                ? (index + 1) % LAYER_MODE_ORDER.length
                : (index + LAYER_MODE_ORDER.length - 1) % LAYER_MODE_ORDER.length;
        localLayerMode = LAYER_MODE_ORDER[next];
        clampLocalLayerValues();
        applyLocalLayerFilter();
    }

    public void cycleLocalLayerAxis(boolean forward) {
        Direction.Axis[] axes = Direction.Axis.values();
        int next = forward
                ? (localLayerAxis.ordinal() + 1) % axes.length
                : (localLayerAxis.ordinal() + axes.length - 1) % axes.length;
        localLayerAxis = axes[next];
        clampLocalLayerValues();
        applyLocalLayerFilter();
    }

    public boolean setLocalLayerValue(boolean isMax, int value) {
        if (value < 0 || value >= getLocalLayerAxisSize()) {
            return false;
        }
        switch (localLayerMode) {
            case SINGLE_LAYER -> localLayerSingle = value;
            case ALL_BELOW -> localLayerBelow = value;
            case ALL_ABOVE -> localLayerAbove = value;
            case LAYER_RANGE -> {
                if (isMax) {
                    localLayerRangeMax = Math.max(value, localLayerRangeMin);
                } else {
                    localLayerRangeMin = Math.min(value, localLayerRangeMax);
                }
            }
            default -> {
                return false;
            }
        }
        applyLocalLayerFilter();
        return true;
    }

    public void adjustLocalLayerValue(boolean isMax, int delta) {
        setLocalLayerValue(isMax, getLocalLayerValue(isMax) + delta);
    }

    private void clampLocalLayerValues() {
        int max = getLocalLayerAxisSize() - 1;
        localLayerSingle = Mth.clamp(localLayerSingle, 0, max);
        localLayerAbove = Mth.clamp(localLayerAbove, 0, max);
        localLayerBelow = Mth.clamp(localLayerBelow, 0, max);
        localLayerRangeMin = Mth.clamp(localLayerRangeMin, 0, max);
        localLayerRangeMax = Mth.clamp(localLayerRangeMax, 0, max);
        if (localLayerRangeMin > localLayerRangeMax) {
            int temp = localLayerRangeMin;
            localLayerRangeMin = localLayerRangeMax;
            localLayerRangeMax = temp;
        }
    }

    @Nullable
    private LayerFilter effectiveLayerFilter() {
        if (localSchematic) {
            return buildLocalLayerFilter();
        }
        return layerFilter;
    }

    private void applyLocalLayerFilter() {
        if (!localSchematic || lastSchematic == null || renderer.renderer == null) {
            return;
        }
        renderer.newSchematic(lastSchematic, buildLocalLayerFilter());
    }

    @Nullable
    private LayerFilter buildLocalLayerFilter() {
        if (localLayerMode == LayerMode.ALL) {
            return null;
        }
        int axis = localLayerAxis.ordinal();
        int origin = renderer.renderer.getAreasOrigin(axis);
        int min;
        int max;
        switch (localLayerMode) {
            case SINGLE_LAYER -> min = max = localLayerSingle + origin;
            case LAYER_RANGE -> {
                min = localLayerRangeMin + origin;
                max = localLayerRangeMax + origin;
            }
            case ALL_BELOW -> {
                min = Integer.MIN_VALUE;
                max = localLayerBelow + origin;
            }
            case ALL_ABOVE -> {
                min = localLayerAbove + origin;
                max = Integer.MAX_VALUE;
            }
            default -> {
                return null;
            }
        }
        return new LayerFilter(axis, min, max);
    }

    private void pollSelectionHotkeys() {
        if (!fullscreen) {
            selectionHotkey1Held = false;
            selectionHotkey2Held = false;
            return;
        }
        boolean held1 = isHotkeyHeld(Hotkeys.PREVIEW_CORNER_1);
        if (held1 && !selectionHotkey1Held) {
            applySelectionCornerFromCurrentBlock(1);
        }
        selectionHotkey1Held = held1;
        boolean held2 = isHotkeyHeld(Hotkeys.PREVIEW_CORNER_2);
        if (held2 && !selectionHotkey2Held) {
            applySelectionCornerFromCurrentBlock(2);
        }
        selectionHotkey2Held = held2;
    }

    /** 界面内直接读取物理按键状态（malilib 的 INGAME 热键在 GUI 中不会更新） */
    public boolean isHotkeyHeld(fi.dy.masa.malilib.config.options.ConfigHotkey hotkey) {
        java.util.List<Integer> keys = hotkey.getKeybind().getKeys();
        if (keys.isEmpty()) {
            return false;
        }
        for (int key : keys) {
            if (key < 0 || !InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), key)) {
                return false;
            }
        }
        return true;
    }

    private void applySelectionCornerFromCurrentBlock(int corner) {
        BlockPos target = selectedBlock != null ? selectedBlock : hoveredBlock;
        if (target != null) {
            setSelectionCorner(corner, target);
        }
    }

    private void updateHoveredBlock() {
        if (!fullscreen || renderer.renderer == null || lastSchematic == null
                || renderer.isBuildingTerrainOrStart()) {
            hoveredBlock = null;
            hasHoverState = false;
            return;
        }
        int mouseX = getMouseX();
        int mouseY = getMouseY();
        if (mouseX < this.x || mouseX >= this.x + this.width
                || mouseY < this.y || mouseY >= this.y + this.height) {
            hoveredBlock = null;
            hasHoverState = false;
            return;
        }
        if (hasHoverState && mouseX == lastHoverMouseX && mouseY == lastHoverMouseY
                && lastHoverCamX == renderer.lastRenderX()
                && lastHoverCamY == renderer.lastRenderY()
                && lastHoverCamZ == renderer.lastRenderZ()
                && lastHoverPitch == renderer.lastRenderPitch()
                && lastHoverYaw == renderer.lastRenderYaw()) {
            return;
        }
        hasHoverState = true;
        lastHoverMouseX = mouseX;
        lastHoverMouseY = mouseY;
        lastHoverCamX = renderer.lastRenderX();
        lastHoverCamY = renderer.lastRenderY();
        lastHoverCamZ = renderer.lastRenderZ();
        lastHoverPitch = renderer.lastRenderPitch();
        lastHoverYaw = renderer.lastRenderYaw();

        PreviewProjection projection = buildProjection();
        double ndcX = ((mouseX - this.x) + 0.5) / this.width * 2.0 - 1.0;
        double ndcY = 1.0 - ((mouseY - this.y) + 0.5) / this.height * 2.0;
        double dirX = projection.fx + projection.rx * (ndcX * projection.tanHalf * projection.aspect)
                + projection.ux * (ndcY * projection.tanHalf);
        double dirY = projection.fy + projection.ry * (ndcX * projection.tanHalf * projection.aspect)
                + projection.uy * (ndcY * projection.tanHalf);
        double dirZ = projection.fz + projection.rz * (ndcX * projection.tanHalf * projection.aspect)
                + projection.uz * (ndcY * projection.tanHalf);
        double length = Math.sqrt(dirX * dirX + dirY * dirY + dirZ * dirZ);
        if (length < 1e-6) {
            hoveredBlock = null;
            return;
        }
        dirX /= length;
        dirY /= length;
        dirZ /= length;

        Vec3i size = lastSchematic.getTotalSize();
        if (size == null) {
            hoveredBlock = null;
            return;
        }
        double maxDist = 2048.0;
        double tMin = 0.0;
        double tMax = maxDist;
        double[][] bounds = {{0.0, size.getX()}, {0.0, size.getY()}, {0.0, size.getZ()}};
        double[] origin = {projection.camX, projection.camY, projection.camZ};
        double[] dir = {dirX, dirY, dirZ};
        for (int axis = 0; axis < 3; axis++) {
            if (Math.abs(dir[axis]) < 1e-8) {
                if (origin[axis] < bounds[axis][0] || origin[axis] > bounds[axis][1]) {
                    hoveredBlock = null;
                    return;
                }
            } else {
                double t1 = (bounds[axis][0] - origin[axis]) / dir[axis];
                double t2 = (bounds[axis][1] - origin[axis]) / dir[axis];
                if (t1 > t2) {
                    double temp = t1;
                    t1 = t2;
                    t2 = temp;
                }
                tMin = Math.max(tMin, t1);
                tMax = Math.min(tMax, t2);
                if (tMin > tMax) {
                    hoveredBlock = null;
                    return;
                }
            }
        }

        double t = Math.max(0.0, tMin) + 0.0001;
        int x = (int) Math.floor(projection.camX + dirX * t);
        int y = (int) Math.floor(projection.camY + dirY * t);
        int z = (int) Math.floor(projection.camZ + dirZ * t);
        int stepX = dirX >= 0 ? 1 : -1;
        int stepY = dirY >= 0 ? 1 : -1;
        int stepZ = dirZ >= 0 ? 1 : -1;
        double tDeltaX = Math.abs(1.0 / dirX);
        double tDeltaY = Math.abs(1.0 / dirY);
        double tDeltaZ = Math.abs(1.0 / dirZ);
        double tMaxX = dirX == 0 ? Double.MAX_VALUE : ((stepX > 0 ? x + 1 : x) - projection.camX) / dirX;
        double tMaxY = dirY == 0 ? Double.MAX_VALUE : ((stepY > 0 ? y + 1 : y) - projection.camY) / dirY;
        double tMaxZ = dirZ == 0 ? Double.MAX_VALUE : ((stepZ > 0 ? z + 1 : z) - projection.camZ) / dirZ;
        while (tMaxX < t) tMaxX += tDeltaX;
        while (tMaxY < t) tMaxY += tDeltaY;
        while (tMaxZ < t) tMaxZ += tDeltaZ;

        BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 4096 && t <= tMax; i++) {
            mutable.set(x, y, z);
            var state = renderer.renderer.getHoverBlockState(mutable);
            if (state != null && !state.isAir()
                    && (state.getRenderShape() != net.minecraft.world.level.block.RenderShape.INVISIBLE
                    || !state.getFluidState().isEmpty())) {
                var shape = renderer.renderer.getHoverOutline(mutable);
                if (shape != null && !shape.isEmpty()) {
                    for (AABB box : shape.toAabbs()) {
                        double hit = intersectBox(
                                projection.camX, projection.camY, projection.camZ, dirX, dirY, dirZ,
                                x + box.minX, y + box.minY, z + box.minZ,
                                x + box.maxX, y + box.maxY, z + box.maxZ);
                        if (hit >= t - 0.001) {
                            hoveredBlock = mutable.immutable();
                            return;
                        }
                    }
                } else if (!state.getFluidState().isEmpty()) {
                    hoveredBlock = mutable.immutable();
                    return;
                }
            }
            if (tMaxX < tMaxY && tMaxX < tMaxZ) {
                x += stepX;
                t = tMaxX;
                tMaxX += tDeltaX;
            } else if (tMaxY < tMaxZ) {
                y += stepY;
                t = tMaxY;
                tMaxY += tDeltaY;
            } else {
                z += stepZ;
                t = tMaxZ;
                tMaxZ += tDeltaZ;
            }
        }
        hoveredBlock = null;
    }

    private static double intersectBox(double ox, double oy, double oz,
                                       double dx, double dy, double dz,
                                       double minX, double minY, double minZ,
                                       double maxX, double maxY, double maxZ) {
        double tMin = 0.0;
        double tMax = Double.MAX_VALUE;
        double[][] origin = {{ox, dx, minX, maxX}, {oy, dy, minY, maxY}, {oz, dz, minZ, maxZ}};
        for (double[] axis : origin) {
            if (Math.abs(axis[1]) < 1e-8) {
                if (axis[0] < axis[2] || axis[0] > axis[3]) {
                    return -1.0;
                }
            } else {
                double t1 = (axis[2] - axis[0]) / axis[1];
                double t2 = (axis[3] - axis[0]) / axis[1];
                if (t1 > t2) {
                    double temp = t1;
                    t1 = t2;
                    t2 = temp;
                }
                tMin = Math.max(tMin, t1);
                tMax = Math.min(tMax, t2);
                if (tMin > tMax) {
                    return -1.0;
                }
            }
        }
        return tMin;
    }

    private PreviewProjection buildProjection() {
        PreviewProjection projection = new PreviewProjection();
        projection.camX = renderer.lastRenderX();
        projection.camY = renderer.lastRenderY();
        projection.camZ = renderer.lastRenderZ();
        double pitchRad = Math.toRadians(renderer.lastRenderPitch());
        double yawRad = Math.toRadians(renderer.lastRenderYaw());
        double sinPitch = Math.sin(pitchRad);
        double cosPitch = Math.cos(pitchRad);
        double sinYaw = Math.sin(yawRad);
        double cosYaw = Math.cos(yawRad);
        projection.fx = -cosPitch * sinYaw;
        projection.fy = sinPitch;
        projection.fz = -cosPitch * cosYaw;
        projection.rx = cosYaw;
        projection.ry = 0.0;
        projection.rz = -sinYaw;
        projection.ux = sinPitch * sinYaw;
        projection.uy = cosPitch;
        projection.uz = sinPitch * cosYaw;
        projection.tanHalf = Math.tan(Math.toRadians(PreviewOptions.PREVIEW_FOV * 0.5));
        projection.aspect = this.width / (double) this.height;
        projection.centerX = this.x + this.width * 0.5;
        projection.centerY = this.y + this.height * 0.5;
        projection.halfW = this.width * 0.5;
        projection.halfH = this.height * 0.5;
        return projection;
    }

    private void renderBlockHighlight(PreviewOverlay26 overlay) {
        if (!fullscreen || renderer.renderer == null) {
            return;
        }
        PreviewProjection projection = buildProjection();
        renderSelectionFill(overlay, projection);
        if (selectedBlock != null) {
            drawBlockOutline(overlay, selectedBlock, 0xFFFFFF00, projection);
        }
        if (hoveredBlock != null && !hoveredBlock.equals(selectedBlock)) {
            drawBlockOutline(overlay, hoveredBlock, 0xFFFFFFFF, projection);
        }
        drawCornerOutline(overlay, selectionCorner1, 0xFFFF3333, projection);
        drawCornerOutline(overlay, selectionCorner2, 0xFF3333FF, projection);
    }

    private void drawCornerOutline(PreviewOverlay26 overlay, @Nullable BlockPos pos, int color,
                                   PreviewProjection projection) {
        if (pos == null) {
            return;
        }
        drawBoxOutline(overlay, pos.getX(), pos.getY(), pos.getZ(),
                pos.getX() + 1.0, pos.getY() + 1.0, pos.getZ() + 1.0, color, projection);
    }

    private void drawBlockOutline(PreviewOverlay26 overlay, BlockPos pos, int color,
                                  PreviewProjection projection) {
        java.util.List<AABB> boxes = getCachedOutlineBoxes(pos);
        if (boxes.isEmpty()) {
            drawBoxOutline(overlay, pos.getX(), pos.getY(), pos.getZ(),
                    pos.getX() + 1.0, pos.getY() + 1.0, pos.getZ() + 1.0, color, projection);
            return;
        }
        for (AABB box : boxes) {
            drawBoxOutline(overlay,
                    pos.getX() + box.minX, pos.getY() + box.minY, pos.getZ() + box.minZ,
                    pos.getX() + box.maxX, pos.getY() + box.maxY, pos.getZ() + box.maxZ,
                    color, projection);
        }
    }

    private java.util.List<AABB> getCachedOutlineBoxes(BlockPos pos) {
        if (outlineCacheSchematic != lastSchematic) {
            outlineCacheSchematic = lastSchematic;
            outlineCachePos1 = null;
            outlineCachePos2 = null;
            outlineCacheBoxes1 = null;
            outlineCacheBoxes2 = null;
        }
        if (pos.equals(outlineCachePos1) && outlineCacheBoxes1 != null) {
            return outlineCacheBoxes1;
        }
        if (pos.equals(outlineCachePos2) && outlineCacheBoxes2 != null) {
            return outlineCacheBoxes2;
        }
        var shape = renderer.renderer.getHoverOutline(pos);
        java.util.List<AABB> boxes = shape == null || shape.isEmpty()
                ? java.util.Collections.emptyList() : shape.toAabbs();
        if (outlineCachePos1 == null || outlineCachePos1.equals(pos)) {
            outlineCachePos1 = pos;
            outlineCacheBoxes1 = boxes;
        } else {
            outlineCachePos2 = pos;
            outlineCacheBoxes2 = boxes;
        }
        return boxes;
    }

    private void drawBoxOutline(PreviewOverlay26 overlay, double x0, double y0, double z0,
                                double x1, double y1, double z1, int color,
                                PreviewProjection projection) {
        x0 -= 0.002;
        y0 -= 0.002;
        z0 -= 0.002;
        x1 += 0.002;
        y1 += 0.002;
        z1 += 0.002;
        double[][] corners = {
                {x0, y0, z0}, {x1, y0, z0}, {x0, y1, z0}, {x1, y1, z0},
                {x0, y0, z1}, {x1, y0, z1}, {x0, y1, z1}, {x1, y1, z1}
        };
        int[][] edges = {
                {0, 1}, {1, 3}, {3, 2}, {2, 0},
                {4, 5}, {5, 7}, {7, 6}, {6, 4},
                {0, 4}, {1, 5}, {2, 6}, {3, 7}
        };
        double[][] projected = new double[corners.length][];
        for (int i = 0; i < corners.length; i++) {
            projected[i] = projection.project(corners[i][0], corners[i][1], corners[i][2]);
        }
        for (int[] edge : edges) {
            double[] p1 = projected[edge[0]];
            double[] p2 = projected[edge[1]];
            if (p1 == null || p2 == null) continue;
            overlay.line(p1[0], p1[1], p2[0], p2[1], color);
        }
    }

    private void renderSelectionFill(PreviewOverlay26 overlay, PreviewProjection projection) {
        if (selectionCorner1 == null || selectionCorner2 == null) {
            return;
        }
        double x0 = Math.min(selectionCorner1.getX(), selectionCorner2.getX());
        double y0 = Math.min(selectionCorner1.getY(), selectionCorner2.getY());
        double z0 = Math.min(selectionCorner1.getZ(), selectionCorner2.getZ());
        double x1 = Math.max(selectionCorner1.getX(), selectionCorner2.getX()) + 1.0;
        double y1 = Math.max(selectionCorner1.getY(), selectionCorner2.getY()) + 1.0;
        double z1 = Math.max(selectionCorner1.getZ(), selectionCorner2.getZ()) + 1.0;
        int color = 0x33FFFFFF;
        boolean inside = projection.camX > x0 && projection.camX < x1
                && projection.camY > y0 && projection.camY < y1
                && projection.camZ > z0 && projection.camZ < z1;
        if (inside || projection.camX < x0) {
            addSelectionQuad(overlay, projection, color,
                    new double[]{x0, y0, z0}, new double[]{x0, y0, z1},
                    new double[]{x0, y1, z1}, new double[]{x0, y1, z0});
        }
        if (inside || projection.camX > x1) {
            addSelectionQuad(overlay, projection, color,
                    new double[]{x1, y0, z1}, new double[]{x1, y0, z0},
                    new double[]{x1, y1, z0}, new double[]{x1, y1, z1});
        }
        if (inside || projection.camY < y0) {
            addSelectionQuad(overlay, projection, color,
                    new double[]{x0, y0, z1}, new double[]{x1, y0, z1},
                    new double[]{x1, y0, z0}, new double[]{x0, y0, z0});
        }
        if (inside || projection.camY > y1) {
            addSelectionQuad(overlay, projection, color,
                    new double[]{x0, y1, z0}, new double[]{x1, y1, z0},
                    new double[]{x1, y1, z1}, new double[]{x0, y1, z1});
        }
        if (inside || projection.camZ < z0) {
            addSelectionQuad(overlay, projection, color,
                    new double[]{x1, y0, z0}, new double[]{x1, y1, z0},
                    new double[]{x0, y1, z0}, new double[]{x0, y0, z0});
        }
        if (inside || projection.camZ > z1) {
            addSelectionQuad(overlay, projection, color,
                    new double[]{x0, y0, z1}, new double[]{x0, y1, z1},
                    new double[]{x1, y1, z1}, new double[]{x1, y0, z1});
        }
    }

    private void addSelectionQuad(PreviewOverlay26 overlay, PreviewProjection projection, int color,
                                  double[]... corners) {
        float[] xs = new float[4];
        float[] ys = new float[4];
        for (int i = 0; i < 4; i++) {
            double[] screen = projection.project(corners[i][0], corners[i][1], corners[i][2]);
            if (screen == null) {
                return;
            }
            xs[i] = (float) screen[0];
            ys[i] = (float) screen[1];
        }
        overlay.quad(xs, ys, color);
    }

    private void renderSelectedBlockInfo(PreviewOverlay26 overlay) {
        if (!fullscreen || selectedBlock == null || renderer.renderer == null) {
            return;
        }
        var state = renderer.renderer.getHoverBlockState(selectedBlock);
        BlockPos filePos = renderer.renderer.toSchematicPos(selectedBlock);
        String stateText = state.toString();
        int maxTextWidth = Math.max(80, this.width - 40);
        if (mc.font.width(stateText) > maxTextWidth) {
            stateText = mc.font.plainSubstrByWidth(stateText, maxTextWidth - 10) + "...";
        }
        String blockId = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        String[] lines = {
                net.minecraft.client.resources.language.I18n.get(
                        "litematlist.preview.block_info.name", state.getBlock().getName().getString()),
                net.minecraft.client.resources.language.I18n.get(
                        "litematlist.preview.block_info.id", blockId),
                net.minecraft.client.resources.language.I18n.get(
                        "litematlist.preview.block_info.pos",
                        filePos.getX(), filePos.getY(), filePos.getZ()),
                net.minecraft.client.resources.language.I18n.get(
                        "litematlist.preview.block_info.state", stateText)
        };
        int lineHeight = 10;
        int panelWidth = 0;
        for (String line : lines) {
            panelWidth = Math.max(panelWidth, mc.font.width(line));
        }
        panelWidth += 12;
        int panelHeight = lines.length * lineHeight + 10;
        int panelX = this.x + 8;
        int panelY = this.y + this.height - panelHeight - 14;
        overlay.fill(panelX, panelY, panelX + panelWidth, panelY + panelHeight, 0xD0000000);
        overlay.fill(panelX, panelY, panelX + panelWidth, panelY + 1, 0xFF55FFFF);
        int textY = panelY + 5;
        for (String line : lines) {
            overlay.text(line, panelX + 6, textY, 0xFFFFFFFF, false);
            textY += lineHeight;
        }
        overlay.text(net.minecraft.client.resources.language.I18n.get("litematlist.preview.block_info.hint"),
                panelX + 6, panelY + panelHeight + 3, 0xFFAAAAAA, false);
        renderSelectedContainer(overlay);
    }

    private void renderSelectedContainer(PreviewOverlay26 overlay) {
        if (!fullscreen || selectedBlock == null || renderer.renderer == null) {
            return;
        }
        if (!com.litematlist.config.Configs.FeatureToggles.CALCULATE_CONTAINER_DATA.getBooleanValue()) {
            return;
        }
        net.minecraft.world.level.block.entity.BlockEntity blockEntity = renderer.renderer.getHoverBlockEntity(selectedBlock);
        if (!(blockEntity instanceof net.minecraft.world.Container inventory)) {
            return;
        }
        int size = inventory.getContainerSize();
        if (size <= 0) {
            return;
        }
        boolean furnaceLike = blockEntity instanceof net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
        int columns;
        int rows;
        if (furnaceLike || size == 9) {
            columns = 3;
            rows = 3;
        } else {
            columns = Math.min(9, size);
            rows = (size + columns - 1) / columns;
        }
        int slotSize = 18;
        int panelWidth = columns * slotSize + 16;
        int panelHeight = rows * slotSize + 30;
        int panelX = this.x + this.width - panelWidth - 8;
        int panelY = this.y + 22;

        overlay.fill(panelX, panelY, panelX + panelWidth, panelY + panelHeight, 0xFFC6C6C6);
        overlay.fill(panelX, panelY, panelX + panelWidth, panelY + 1, 0xFF000000);
        overlay.fill(panelX, panelY + panelHeight - 1, panelX + panelWidth, panelY + panelHeight, 0xFF000000);
        overlay.fill(panelX, panelY, panelX + 1, panelY + panelHeight, 0xFF000000);
        overlay.fill(panelX + panelWidth - 1, panelY, panelX + panelWidth, panelY + panelHeight, 0xFF000000);

        var containerState = renderer.renderer.getHoverBlockState(selectedBlock);
        String title = containerState.getBlock().getName().getString();
        overlay.text(title, panelX + 8, panelY + 6, 0xFF404040, false);
        net.minecraft.world.item.ItemStack iconStack = containerState.getBlock().asItem().getDefaultInstance();
        if (!iconStack.isEmpty()) {
            overlay.item(iconStack, panelX + 8 + mc.font.width(title) + 4, panelY + 2);
        }
        if (furnaceLike) {
            String arrow = "→";
            int arrowX = panelX + 8 + slotSize + (slotSize - mc.font.width(arrow)) / 2;
            int arrowY = panelY + 18 + slotSize + 5;
            overlay.text(arrow, arrowX, arrowY, 0xFF404040, false);
        }
        for (int index = 0; index < size; index++) {
            int column;
            int row;
            if (furnaceLike) {
                if (index == 0) {
                    column = 0;
                    row = 0;
                } else if (index == 1) {
                    column = 0;
                    row = 2;
                } else {
                    column = 2;
                    row = 1;
                }
            } else {
                column = index % columns;
                row = index / columns;
            }
            int slotX = panelX + 8 + column * slotSize;
            int slotY = panelY + 18 + row * slotSize;
            overlay.fill(slotX, slotY, slotX + slotSize, slotY + slotSize, 0xFF373737);
            overlay.fill(slotX + 1, slotY + 1, slotX + slotSize - 1, slotY + slotSize - 1, 0xFF8B8B8B);
            net.minecraft.world.item.ItemStack stack = inventory.getItem(index);
            if (!stack.isEmpty()) {
                // 使用原版物品装饰绘制数量，保证数量位于图标上方
                overlay.itemWithDecorations(stack, slotX + 1, slotY + 1);
            }
        }
    }

    private static final class PreviewProjection {
        double camX, camY, camZ;
        double fx, fy, fz;
        double rx, ry, rz;
        double ux, uy, uz;
        double tanHalf, aspect;
        double centerX, centerY, halfW, halfH;

        @Nullable
        double[] project(double wx, double wy, double wz) {
            double vx = wx - camX;
            double vy = wy - camY;
            double vz = wz - camZ;
            double viewZ = vx * fx + vy * fy + vz * fz;
            if (viewZ <= 0.05) {
                return null;
            }
            double viewX = vx * rx + vy * ry + vz * rz;
            double viewY = vx * ux + vy * uy + vz * uz;
            double ndcX = viewX / (viewZ * tanHalf * aspect);
            double ndcY = viewY / (viewZ * tanHalf);
            return new double[]{centerX + ndcX * halfW, centerY - ndcY * halfH};
        }
    }

    private int getMouseX() {
        return (int) (mc.mouseHandler.xpos() * mc.getWindow().getGuiScaledWidth() / mc.getWindow().getScreenWidth());
    }

    private int getMouseY() {
        return (int) (mc.mouseHandler.ypos() * mc.getWindow().getGuiScaledHeight() / mc.getWindow().getScreenHeight());
    }

    private void mouseDragged(int deltaX, int deltaY) {
        float dX = ((float) deltaX / width) * 180.0F;
        float dY = ((float) deltaY / height) * 180.0F;
        if (freecam) {
            renderer.setRotation(renderer.getPitch() - dY, renderer.getYaw() - dX);
        } else {
            yRot = Mth.wrapDegrees(yRot - dX);
            xRot = Mth.clamp(xRot + dY, -90.0F, 90.0F);
            updateRendererCameraPos();
        }
    }

    @Override
    protected boolean onMouseClickedImpl(MouseButtonEvent click, boolean doubleClick) {
        if (nonStatic) {
            if (!this.compactPreview) {
                for (AbstractWidget button : buttons) {
                    if (!fullscreen && (button == selectionButton || button == layerButton || button == axesButton)) {
                        continue;
                    }
                    if (button == layerButton && !localSchematic) {
                        continue;
                    }
                    if (button.mouseClicked(click, doubleClick)) {
                        return true;
                    }
                }
            }
            boolean ctrlDown = Minecraft.getInstance().hasControlDown();
            if (ctrlDown && hoveredBlock != null && (click.button() == 0 || click.button() == 1)) {
                setSelectionCorner(click.button() == 0 ? 1 : 2, hoveredBlock);
                leftPressBlock = null;
                return true;
            }
            if (click.button() == 0) {
                lastMouseX = (int) click.x();
                lastMouseY = (int) click.y();
                leftPressBlock = hoveredBlock;
                leftDragged = false;
                leftPressed = true;
                mouseDragging = true;
                return true;
            }
        }
        return false;
    }

    @Override
    public void onMouseReleasedImpl(MouseButtonEvent click) {
        if (nonStatic && click.button() == 0) {
            if (leftPressed && !leftDragged) {
                selectedBlock = leftPressBlock;
            }
            leftPressed = false;
            leftPressBlock = null;
            leftDragged = false;
            mouseDragging = false;
        }
    }

    @Override
    public boolean onMouseScrolledImpl(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (nonStatic) {
            if (verticalAmount != 0.0F) {
                float am = -(float) verticalAmount;
                if (freecam) {
                    am *= 2.0F * (Minecraft.getInstance().hasShiftDown() ? 2.0F : 1.0F) * (Minecraft.getInstance().hasControlDown() ? 2.0F : 1.0F);
                    Vector3f move = getRotationVec(renderer.getPitch(), renderer.getYaw()).mul(am);
                    renderer.setPos(renderer.getX() + move.x, renderer.getY() + move.y, renderer.getZ() + move.z);
                } else {
                    distance = Mth.square(Math.max(0.0F, Mth.sqrt(distance) + am * 0.5F));
                    updateRendererCameraPos();
                }
            }
            return true;
        }
        return false;
    }

    public void removed() {
        if (disposed) {
            return; // 防止界面关闭与缓存清理重复调用导致重复释放
        }
        disposed = true;
        if (framebuffer != null) {
            framebuffer.destroyBuffers();
            framebuffer = null;
        }
        renderer.close();
        PreviewManager.removeTickable(tickAction);
    }

    private static Vector3f getRotationVec(float pitch, float yaw) {
        pitch = pitch * Mth.DEG_TO_RAD;
        yaw = yaw * Mth.DEG_TO_RAD;
        float h = Mth.cos(yaw);
        float i = Mth.sin(yaw);
        float j = Mth.cos(pitch);
        float k = Mth.sin(pitch);
        return new Vector3f(i * j, -k, h * j);
    }

    private static class Renderer {

        private final Minecraft mc;
        private final Quaternionf rotation = new Quaternionf();
        private final Vector3f lastRenderPos = new Vector3f();
        private final Vector3f prevPos = new Vector3f();
        private final Vector3f pos = new Vector3f(0.0F, 2.0F, 100.0F);
        private final Vector2f lastRenderRot = new Vector2f();
        private float lastRenderPitchDeg;
        private float lastRenderYawDeg;
        private final Vector2f prevRot = new Vector2f();
        private final Vector2f rot = new Vector2f();
        private final CameraRenderState cameraRenderState = new CameraRenderState();
        private SchematicPreviewRenderer renderer;
        private int lastChunksBuilt;
        private boolean schematicNew;
        @Nullable
        private ProjectionMatrixBuffer projectionMatrix;
        @Nullable
        private GpuBuffer globalUniform;

        private Renderer(Minecraft mc) {
            this.mc = mc;
        }

        private void tick() {
            resetPosition();
        }

        private void resetPosition() {
            prevPos.set(pos);
            prevRot.set(rot);
        }

        private float getX() {
            return pos.x;
        }

        private float getY() {
            return pos.y;
        }

        private float getZ() {
            return pos.z;
        }

        private float lastRenderX() {
            return lastRenderPos.x;
        }

        private float lastRenderY() {
            return lastRenderPos.y;
        }

        private float lastRenderZ() {
            return lastRenderPos.z;
        }

        private float lastRenderPitch() {
            return lastRenderPitchDeg;
        }

        private float lastRenderYaw() {
            return lastRenderYawDeg;
        }

        private void setPos(float x, float y, float z) {
            pos.set(x, y, z);
        }

        private float getPitch() {
            return rot.x;
        }

        private float getYaw() {
            return rot.y;
        }

        private void setRotation(float pitch, float yaw) {
            rot.set(Mth.clamp(pitch, -90.0F, 90.0F), Mth.wrapDegrees(yaw));
        }

        private void newSchematic(LitematicaSchematic schematic, @Nullable LayerFilter layerFilter) {
            if (renderer == null) {
                renderer = new SchematicPreviewRenderer(mc);
            }
            renderer.setup(schematic, layerFilter);
            schematicNew = true;
        }

        /** 完全重建渲染器和网格（填充修改后使用，确保不沿用旧网格） */
        private void rebuild(LitematicaSchematic schematic, @Nullable LayerFilter layerFilter) {
            if (renderer != null) {
                renderer.close();
            }
            renderer = new SchematicPreviewRenderer(mc);
            renderer.setup(schematic, layerFilter);
            schematicNew = true;
        }

        private int getAreasOrigin(int axis) {
            return renderer == null ? 0 : renderer.getAreasOrigin(axis);
        }

        private boolean isBuildingTerrainOrStart() {
            return renderer.isBuildingTerrain();
        }

        private boolean needsReRender() {
            return schematicNew || !pos.equals(lastRenderPos) || !rot.equals(lastRenderRot) || renderer.getBuiltChunksCount() != lastChunksBuilt;
        }

        private void render(RenderTarget framebuffer, float tickDelta) {
            schematicNew = false;

            if (isBuildingTerrainOrStart()) {
                return;
            }

            lastChunksBuilt = renderer.getBuiltChunksCount();
            lastRenderRot.set(Mth.lerp(tickDelta, prevRot.x, rot.x), Mth.rotLerp(tickDelta, prevRot.y, rot.y));
            lastRenderPitchDeg = lastRenderRot.x;
            lastRenderYawDeg = lastRenderRot.y;
            lastRenderPos.set(
                    Mth.lerp(tickDelta, prevPos.x, pos.x),
                    Mth.lerp(tickDelta, prevPos.y, pos.y),
                    Mth.lerp(tickDelta, prevPos.z, pos.z)
            );

            Matrix4fStack modelViewStack = RenderSystem.getModelViewStack();
            modelViewStack.pushMatrix();
            modelViewStack.set(new Matrix4f().rotation(rotation.rotationYXZ(
                    lastRenderRot.y * Mth.DEG_TO_RAD,
                    lastRenderRot.x * Mth.DEG_TO_RAD,
                    0.0F
            ).conjugate()));
            RenderSystem.backupProjectionMatrix();
            if (projectionMatrix == null) {
                projectionMatrix = new ProjectionMatrixBuffer("SchematicPreview");
            }
            RenderSystem.setProjectionMatrix(projectionMatrix.getBuffer(new Matrix4f().perspective(
                    (float) PreviewOptions.PREVIEW_FOV * Mth.DEG_TO_RAD,
                    (float) framebuffer.width / framebuffer.height,
                    0.05F,
                    4096.0F
            )), ProjectionType.PERSPECTIVE);
            GpuBuffer previousGlobalUniform = RenderSystem.getGlobalSettingsUniform();
            if (globalUniform == null) {
                globalUniform = RenderSystem.getDevice().createBuffer(() -> "SchematicPreview Global Settings UBO", 136, GlobalSettingsUniform.UBO_SIZE);
            }
            try (MemoryStack memoryStack = MemoryStack.stackPush()) {
                int floorX = Mth.floor(lastRenderPos.x);
                int floorY = Mth.floor(lastRenderPos.y);
                int floorZ = Mth.floor(lastRenderPos.z);
                ByteBuffer byteBuffer = Std140Builder.onStack(memoryStack, GlobalSettingsUniform.UBO_SIZE)
                        .putIVec3(floorX, floorY, floorZ)
                        .putVec3(floorX - lastRenderPos.x, floorY - lastRenderPos.y, floorZ - lastRenderPos.z)
                        .putVec2(Minecraft.getInstance().getWindow().getWidth(), Minecraft.getInstance().getWindow().getHeight())
                        .putFloat(1.0F)
                        .putFloat(0.0F)
                        .putInt(0)
                        .putInt(0)
                        .get();
                RenderSystem.getDevice().createCommandEncoder().writeToBuffer(globalUniform.slice(), byteBuffer);
            }
            RenderSystem.setGlobalSettingsUniform(globalUniform);

            // Draw layers
            cameraRenderState.initialized = true;
            cameraRenderState.orientation = rotation;
            cameraRenderState.pos = new Vec3(lastRenderPos.x, lastRenderPos.y, lastRenderPos.z);
            cameraRenderState.blockPos = BlockPos.containing(cameraRenderState.pos);
            mc.gameRenderer.getLighting().setupFor(Lighting.Entry.LEVEL);
            renderer.prepareRender(cameraRenderState, framebuffer);
            renderer.renderBlocks();
            if (PreviewOptions.RENDER_TILE) {
                renderer.renderBlockEntities(new PoseStack(), tickDelta);
            }

            RenderSystem.setGlobalSettingsUniform(previousGlobalUniform);
            RenderSystem.restoreProjectionMatrix();
            modelViewStack.popMatrix();
        }

        private void close() {
            if (renderer != null) {
                renderer.close();
                renderer = null;
            }
            if (projectionMatrix != null) {
                projectionMatrix.close();
                projectionMatrix = null;
            }
            if (globalUniform != null) {
                globalUniform.close();
                globalUniform = null;
            }
        }

    }

}
//#elseif MC == 260200
package com.litematlist.preview;

import com.litematlist.LitematicaBridge;
import com.litematlist.LitematicaBridge.LayerFilter;
import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.PoseStack;
import com.litematlist.config.Hotkeys;
import com.mojang.blaze3d.platform.InputConstants;
import fi.dy.masa.litematica.schematic.LitematicaSchematic;
import fi.dy.masa.malilib.gui.widgets.WidgetBase;
import fi.dy.masa.malilib.util.LayerMode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.GlobalSettingsUniform;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.joml.*;
import org.lwjgl.system.MemoryStack;

import java.lang.Math;
import java.nio.ByteBuffer;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

// Extending malilib widget, but using vanilla inside
public class SchematicPreviewWidget extends WidgetBase {

    private final Renderer renderer = new Renderer(mc);
    private final Runnable tickAction = this::tick;
    private final List<AbstractWidget> buttons;
    private final Vector3f rotOrigin = new Vector3f();
    private final PreviewsCache cache;
    private final boolean nonStatic;
    private Path schematicFile;
    private LitematicaSchematic lastSchematic;
    private RenderTarget framebuffer;
    private boolean mouseDragging;
    private int lastMouseX;
    private int lastMouseY;
    private boolean fullscreen;
    private OnOffButton lastHoveredButton;
    private boolean freecam;
    private float distance;
    private float yRot;
    private float xRot;
    // 层级过滤（「同步投影渲染层」）：非 null 时只渲染原理图对应层级（切面自动可见），
    // 界面存续期间跟随渲染层规则变化自动重建
    private static final long LAYER_FILTER_DEBOUNCE_MS = 1000;
    // 按钮尺寸与图标纹理尺寸一致（22px）：绘制与点击判定均为 22x22
    private static final int BUTTON_SIZE = 22;
    @Nullable
    private final OnOffButton fullscreenButton;
    @Nullable
    private LayerFilter layerFilter;
    @Nullable
    private String lastAppliedLayerSignature;
    @Nullable
    private String pendingLayerSignature;
    private long pendingLayerSignatureTime;
    private boolean disposed;

    // ---- 全屏预览：方块悬停高亮、点击查看详情、角点选区与渲染层规则 ----
    @Nullable
    private BlockPos hoveredBlock;
    @Nullable
    private BlockPos selectedBlock;
    @Nullable
    private BlockPos leftPressBlock;
    private boolean leftDragged;
    private boolean leftPressed;
    private boolean hasHoverState;
    private int lastHoverMouseX, lastHoverMouseY;
    private double lastHoverCamX, lastHoverCamY, lastHoverCamZ;
    private float lastHoverPitch, lastHoverYaw;
    @Nullable
    private BlockPos outlineCachePos1, outlineCachePos2;
    @Nullable
    private java.util.List<AABB> outlineCacheBoxes1, outlineCacheBoxes2;
    private Object outlineCacheSchematic;
    @Nullable
    private BlockPos selectionCorner1, selectionCorner2;
    private boolean selectionHotkey1Held, selectionHotkey2Held;
    @Nullable
    private OnOffButton selectionButton;
    private boolean selectionUiVisible = true;
    @Nullable
    private OnOffButton layerButton;
    private boolean localSchematic;
    private boolean layerPanelVisible;
    private static final LayerMode[] LAYER_MODE_ORDER = {
            LayerMode.ALL, LayerMode.SINGLE_LAYER, LayerMode.LAYER_RANGE,
            LayerMode.ALL_BELOW, LayerMode.ALL_ABOVE
    };
    private LayerMode localLayerMode = LayerMode.ALL;
    private Direction.Axis localLayerAxis = Direction.Axis.Y;
    private int localLayerSingle;
    private int localLayerAbove;
    private int localLayerBelow;
    private int localLayerRangeMin;
    private int localLayerRangeMax;
    /** 坐标轴显示开关（所有预览实例共享，由左上角按钮切换） */
    public static boolean axesVisible;
    @Nullable
    private OnOffButton axesButton;
    /** 紧凑预览模式：只渲染原理图本身，不绘制按钮和方块信息面板（用于方块配置页内嵌） */
    private boolean compactPreview;

    public SchematicPreviewWidget(PreviewsCache cache, boolean nonStatic, @Nullable LayerFilter layerFilter) {
        super(0, 0, 0, 0);
        this.cache = cache;
        this.nonStatic = nonStatic;
        this.layerFilter = layerFilter;
        this.lastAppliedLayerSignature = LitematicaBridge.getRenderLayerStateSignature();
        buttons = new java.util.ArrayList<>();
        if (nonStatic) {
            buttons.add(new OnOffButton(
                    BUTTON_SIZE,
                    BUTTON_SIZE,
                    Component.translatable("litematlist.preview.fullscreen"),
                    this::toggleFullscreen,
                    PreviewManager.sprite("fullscreen_on"),
                    PreviewManager.sprite("fullscreen_on_focused"),
                    PreviewManager.sprite("fullscreen_off"),
                    PreviewManager.sprite("fullscreen_off_focused")
            ));
            buttons.add(new OnOffButton(
                    BUTTON_SIZE,
                    BUTTON_SIZE,
                    Component.translatable("litematlist.preview.freecam"),
                    this::toggleFreecam,
                    PreviewManager.sprite("freecam_on"),
                    PreviewManager.sprite("freecam_on_focused"),
                    PreviewManager.sprite("freecam_off"),
                    PreviewManager.sprite("freecam_off_focused")
            ));
            selectionButton = new OnOffButton(
                    BUTTON_SIZE,
                    BUTTON_SIZE,
                    Component.translatable("litematlist.preview.region"),
                    this::toggleSelectionUi,
                    PreviewManager.sprite("3d_region_off"),
                    PreviewManager.sprite("3d_region_off"),
                    PreviewManager.sprite("3d_region_on"),
                    PreviewManager.sprite("3d_region_on")
            );
            selectionButton.setOn(selectionUiVisible);
            buttons.add(selectionButton);
            layerButton = new OnOffButton(
                    BUTTON_SIZE,
                    BUTTON_SIZE,
                    Component.translatable("litematlist.preview.layers"),
                    this::toggleLayerPanel,
                    PreviewManager.sprite("floor_off"),
                    PreviewManager.sprite("floor_off"),
                    PreviewManager.sprite("floor_on"),
                    PreviewManager.sprite("floor_on")
            );
            layerButton.setOn(layerPanelVisible);
            buttons.add(layerButton);
            axesButton = new OnOffButton(
                    BUTTON_SIZE,
                    BUTTON_SIZE,
                    Component.translatable("litematlist.preview.axes"),
                    value -> axesVisible = value,
                    // OnOffButton 的前两个纹理用于关闭状态、后两个用于开启状态
                    PreviewManager.sprite("xyz_off"),
                    PreviewManager.sprite("xyz_off"),
                    PreviewManager.sprite("xyz_on"),
                    PreviewManager.sprite("xyz_on")
            );
            axesButton.setOn(axesVisible);
            buttons.add(axesButton);
        }
        fullscreenButton = nonStatic ? (OnOffButton) buttons.get(0) : null;
    }

    public void setSchematic(Path schematicFile) {
        this.schematicFile = schematicFile;
    }

    /** 紧凑预览模式：只渲染原理图本身，不绘制按钮和方块信息面板（用于方块配置页内嵌） */
    public void setCompactPreview(boolean compact) {
        this.compactPreview = compact;
    }

    public boolean compactMouseClicked(MouseButtonEvent click, boolean doubleClick) {
        return onMouseClickedImpl(click, doubleClick);
    }

    public void compactMouseReleased(MouseButtonEvent click) {
        onMouseReleasedImpl(click);
    }

    public boolean compactMouseScrolled(double x, double y, double horizontal, double vertical) {
        return onMouseScrolledImpl(x, y, horizontal, vertical);
    }

    // ==================== 填充 / 替换工具 ====================

    /** 当前加载的原理图 */
    @Nullable
    public LitematicaSchematic getLoadedSchematic() {
        return this.lastSchematic;
    }

    /** 当前原理图文件路径 */
    @Nullable
    public Path getSchematicFilePath() {
        return this.schematicFile;
    }

    /** 当前准星/鼠标悬停的方块状态（供填充工具中键选取） */
    @Nullable
    public BlockState getHoveredBlockState() {
        if (this.hoveredBlock == null || this.renderer.renderer == null) {
            return null;
        }
        return this.renderer.renderer.getHoverBlockState(this.hoveredBlock);
    }

    /** 判断某种坐标解释（2=区域局部，0=文件，1=渲染）是否与任一区域相交 */
    private boolean hasIntersection(int minX, int minY, int minZ, int maxX, int maxY, int maxZ,
                                    int mode, int originX, int originY, int originZ) {
        for (Map.Entry<String, BlockPos> entry : this.lastSchematic.getAreaPositions().entrySet()) {
            BlockPos areaPos = entry.getValue();
            BlockPos size = this.lastSchematic.getAreaSize(entry.getKey());
            if (areaPos == null || size == null) {
                continue;
            }
            int sizeX = Math.abs(size.getX());
            int sizeY = Math.abs(size.getY());
            int sizeZ = Math.abs(size.getZ());
            int areaMinX = areaPos.getX() + (size.getX() < 0 ? size.getX() + 1 : 0);
            int areaMinY = areaPos.getY() + (size.getY() < 0 ? size.getY() + 1 : 0);
            int areaMinZ = areaPos.getZ() + (size.getZ() < 0 ? size.getZ() + 1 : 0);
            int startX;
            int startY;
            int startZ;
            int endX;
            int endY;
            int endZ;
            if (mode == 2) {
                startX = Math.max(0, minX);
                startY = Math.max(0, minY);
                startZ = Math.max(0, minZ);
                endX = Math.min(sizeX - 1, maxX);
                endY = Math.min(sizeY - 1, maxY);
                endZ = Math.min(sizeZ - 1, maxZ);
            } else {
                int fileMinX = minX + (mode == 1 ? originX : 0);
                int fileMinY = minY + (mode == 1 ? originY : 0);
                int fileMinZ = minZ + (mode == 1 ? originZ : 0);
                int fileMaxX = maxX + (mode == 1 ? originX : 0);
                int fileMaxY = maxY + (mode == 1 ? originY : 0);
                int fileMaxZ = maxZ + (mode == 1 ? originZ : 0);
                startX = Math.max(fileMinX, areaMinX) - areaMinX;
                startY = Math.max(fileMinY, areaMinY) - areaMinY;
                startZ = Math.max(fileMinZ, areaMinZ) - areaMinZ;
                endX = Math.min(fileMaxX, areaMinX + sizeX - 1) - areaMinX;
                endY = Math.min(fileMaxY, areaMinY + sizeY - 1) - areaMinY;
                endZ = Math.min(fileMaxZ, areaMinZ + sizeZ - 1) - areaMinZ;
            }
            if (startX <= endX && startY <= endY && startZ <= endZ) {
                return true;
            }
        }
        return false;
    }

    /** 将选区范围内的方块全部替换为目标方块状态 */
    public boolean fillSelection(BlockState state) {
        BlockPos corner1 = getSelectionCornerFile(1);
        BlockPos corner2 = getSelectionCornerFile(2);
        if (corner1 == null || corner2 == null || this.lastSchematic == null) {
            return false;
        }
        int minX = Math.min(corner1.getX(), corner2.getX());
        int minY = Math.min(corner1.getY(), corner2.getY());
        int minZ = Math.min(corner1.getZ(), corner2.getZ());
        int maxX = Math.max(corner1.getX(), corner2.getX());
        int maxY = Math.max(corner1.getY(), corner2.getY());
        int maxZ = Math.max(corner1.getZ(), corner2.getZ());
        int originX = this.renderer.getAreasOrigin(0);
        int originY = this.renderer.getAreasOrigin(1);
        int originZ = this.renderer.getAreasOrigin(2);

        // 角点坐标按 .litematic 内部局部坐标处理：优先直接作为区域局部坐标，
        // 其次再尝试文件坐标/渲染坐标解释；先做范围预判，跳过与所有区域都不相交的解释
        int changed = 0;
        for (int mode : new int[]{2, 0, 1}) {
            if (!hasIntersection(minX, minY, minZ, maxX, maxY, maxZ, mode,
                    originX, originY, originZ)) {
                continue;
            }
            changed = fillPass(minX, minY, minZ, maxX, maxY, maxZ, state, mode,
                    originX, originY, originZ);
            if (changed > 0) {
                break;
            }
        }
        if (changed > 0) {
            // 重建网格，让填充结果立即出现在预览中
            this.renderer.rebuild(this.lastSchematic, effectiveLayerFilter());
        }
        com.litematlist.LitematListMod.LOGGER.info("[FillTool] fillSelection 实际修改方块数={}", changed);
        return changed > 0;
    }

    /**
     * 执行一次填充尝试。
     * mode 0：角点视为文件坐标；mode 1：角点视为渲染坐标（加 areasOrigin）；
     * mode 2：角点直接视为区域局部坐标。
     */
    private int fillPass(int minX, int minY, int minZ, int maxX, int maxY, int maxZ,
                         BlockState state, int mode, int originX, int originY, int originZ) {
        int changed = 0;
        for (Map.Entry<String, BlockPos> entry : this.lastSchematic.getAreaPositions().entrySet()) {
            String area = entry.getKey();
            BlockPos areaPos = entry.getValue();
            BlockPos size = this.lastSchematic.getAreaSize(area);
            fi.dy.masa.litematica.schematic.container.LitematicaBlockStateContainer container =
                    this.lastSchematic.getSubRegionContainer(area);
            if (areaPos == null || size == null || container == null) {
                continue;
            }
            int sizeX = Math.abs(size.getX());
            int sizeY = Math.abs(size.getY());
            int sizeZ = Math.abs(size.getZ());
            int areaMinX = areaPos.getX() + (size.getX() < 0 ? size.getX() + 1 : 0);
            int areaMinY = areaPos.getY() + (size.getY() < 0 ? size.getY() + 1 : 0);
            int areaMinZ = areaPos.getZ() + (size.getZ() < 0 ? size.getZ() + 1 : 0);
            int startX;
            int startY;
            int startZ;
            int endX;
            int endY;
            int endZ;
            if (mode == 2) {
                startX = Math.max(0, minX);
                startY = Math.max(0, minY);
                startZ = Math.max(0, minZ);
                endX = Math.min(sizeX - 1, maxX);
                endY = Math.min(sizeY - 1, maxY);
                endZ = Math.min(sizeZ - 1, maxZ);
            } else {
                int fileMinX = minX + (mode == 1 ? originX : 0);
                int fileMinY = minY + (mode == 1 ? originY : 0);
                int fileMinZ = minZ + (mode == 1 ? originZ : 0);
                int fileMaxX = maxX + (mode == 1 ? originX : 0);
                int fileMaxY = maxY + (mode == 1 ? originY : 0);
                int fileMaxZ = maxZ + (mode == 1 ? originZ : 0);
                startX = Math.max(fileMinX, areaMinX) - areaMinX;
                startY = Math.max(fileMinY, areaMinY) - areaMinY;
                startZ = Math.max(fileMinZ, areaMinZ) - areaMinZ;
                endX = Math.min(fileMaxX, areaMinX + sizeX - 1) - areaMinX;
                endY = Math.min(fileMaxY, areaMinY + sizeY - 1) - areaMinY;
                endZ = Math.min(fileMaxZ, areaMinZ + sizeZ - 1) - areaMinZ;
            }
            if (startX > endX || startY > endY || startZ > endZ) {
                continue;
            }
            Map<BlockPos, ?> tileEntities = this.lastSchematic.getBlockEntityMapForRegion(area);
            // 一次性删除选区内的方块实体，避免每个方块都分配 BlockPos
            if (tileEntities != null && !tileEntities.isEmpty()) {
                tileEntities.keySet().removeIf(p -> p.getX() >= startX && p.getX() <= endX
                        && p.getY() >= startY && p.getY() <= endY
                        && p.getZ() >= startZ && p.getZ() <= endZ);
            }
            for (int x = startX; x <= endX; x++) {
                for (int y = startY; y <= endY; y++) {
                    for (int z = startZ; z <= endZ; z++) {
                        container.set(x, y, z, state);
                        changed++;
                    }
                }
            }
        }
        return changed;
    }

    /**
     * 将角点选区内所有匹配 from 的方块替换为 to。
     * precise=true 时要求完整 BlockState（含特殊属性）相等；
     * false 时只匹配方块类型（类似原版 replace 指令）。
     */
    public int replaceBlocks(BlockState from, BlockState to, boolean precise) {
        if (from == null || to == null || this.lastSchematic == null) {
            return 0;
        }
        BlockPos corner1 = getSelectionCornerFile(1);
        BlockPos corner2 = getSelectionCornerFile(2);
        if (corner1 == null || corner2 == null) {
            return 0;
        }
        int minX = Math.min(corner1.getX(), corner2.getX());
        int minY = Math.min(corner1.getY(), corner2.getY());
        int minZ = Math.min(corner1.getZ(), corner2.getZ());
        int maxX = Math.max(corner1.getX(), corner2.getX());
        int maxY = Math.max(corner1.getY(), corner2.getY());
        int maxZ = Math.max(corner1.getZ(), corner2.getZ());
        int originX = this.renderer.getAreasOrigin(0);
        int originY = this.renderer.getAreasOrigin(1);
        int originZ = this.renderer.getAreasOrigin(2);

        // 与填充一致：先做范围预判，只扫描与区域相交的坐标解释
        int changed = 0;
        for (int mode : new int[]{2, 0, 1}) {
            if (!hasIntersection(minX, minY, minZ, maxX, maxY, maxZ, mode,
                    originX, originY, originZ)) {
                continue;
            }
            changed = replacePass(from, to, precise, minX, minY, minZ, maxX, maxY, maxZ, mode,
                    originX, originY, originZ);
            if (changed > 0) {
                break;
            }
        }
        if (changed > 0) {
            this.renderer.rebuild(this.lastSchematic, effectiveLayerFilter());
        }
        com.litematlist.LitematListMod.LOGGER.info(
                "[FillTool] replaceBlocks from={} to={} precise={} changed={}",
                from, to, precise, changed);
        return changed;
    }

    /** 在选区内执行一次替换尝试（mode 含义与 fillPass 相同） */
    private int replacePass(BlockState from, BlockState to, boolean precise,
                            int minX, int minY, int minZ, int maxX, int maxY, int maxZ,
                            int mode, int originX, int originY, int originZ) {
        int changed = 0;
        for (Map.Entry<String, BlockPos> entry : this.lastSchematic.getAreaPositions().entrySet()) {
            String area = entry.getKey();
            BlockPos areaPos = entry.getValue();
            BlockPos size = this.lastSchematic.getAreaSize(area);
            fi.dy.masa.litematica.schematic.container.LitematicaBlockStateContainer container =
                    this.lastSchematic.getSubRegionContainer(area);
            if (areaPos == null || size == null || container == null) {
                continue;
            }
            int sizeX = Math.abs(size.getX());
            int sizeY = Math.abs(size.getY());
            int sizeZ = Math.abs(size.getZ());
            int areaMinX = areaPos.getX() + (size.getX() < 0 ? size.getX() + 1 : 0);
            int areaMinY = areaPos.getY() + (size.getY() < 0 ? size.getY() + 1 : 0);
            int areaMinZ = areaPos.getZ() + (size.getZ() < 0 ? size.getZ() + 1 : 0);
            int startX;
            int startY;
            int startZ;
            int endX;
            int endY;
            int endZ;
            if (mode == 2) {
                startX = Math.max(0, minX);
                startY = Math.max(0, minY);
                startZ = Math.max(0, minZ);
                endX = Math.min(sizeX - 1, maxX);
                endY = Math.min(sizeY - 1, maxY);
                endZ = Math.min(sizeZ - 1, maxZ);
            } else {
                int fileMinX = minX + (mode == 1 ? originX : 0);
                int fileMinY = minY + (mode == 1 ? originY : 0);
                int fileMinZ = minZ + (mode == 1 ? originZ : 0);
                int fileMaxX = maxX + (mode == 1 ? originX : 0);
                int fileMaxY = maxY + (mode == 1 ? originY : 0);
                int fileMaxZ = maxZ + (mode == 1 ? originZ : 0);
                startX = Math.max(fileMinX, areaMinX) - areaMinX;
                startY = Math.max(fileMinY, areaMinY) - areaMinY;
                startZ = Math.max(fileMinZ, areaMinZ) - areaMinZ;
                endX = Math.min(fileMaxX, areaMinX + sizeX - 1) - areaMinX;
                endY = Math.min(fileMaxY, areaMinY + sizeY - 1) - areaMinY;
                endZ = Math.min(fileMaxZ, areaMinZ + sizeZ - 1) - areaMinZ;
            }
            if (startX > endX || startY > endY || startZ > endZ) {
                continue;
            }
            Map<BlockPos, ?> tileEntities = this.lastSchematic.getBlockEntityMapForRegion(area);
            for (int x = startX; x <= endX; x++) {
                for (int y = startY; y <= endY; y++) {
                    for (int z = startZ; z <= endZ; z++) {
                        BlockState current = container.get(x, y, z);
                        if (current == null) {
                            continue;
                        }
                        boolean matches = precise
                                ? current.equals(from)
                                : current.getBlock() == from.getBlock();
                        if (matches) {
                            container.set(x, y, z, to);
                            if (tileEntities != null) {
                                tileEntities.remove(new BlockPos(x, y, z));
                            }
                            changed++;
                        }
                    }
                }
            }
        }
        return changed;
    }

    /** 另存当前（已修改）原理图 */
    public boolean saveSchematicTo(Path file) {
        if (this.lastSchematic == null || file == null || file.getParent() == null) {
            return false;
        }
        return this.lastSchematic.writeToFile(file.getParent(), file.getFileName().toString(), true);
    }

    /** 丢弃内存中的填充修改，下次渲染重新从磁盘读取原文件 */
    public void discardSchematicChanges() {
        if (this.schematicFile != null) {
            this.cache.evict(this.schematicFile);
        }
        this.lastSchematic = null;
    }

    public void renderPreviewAndOverlay(GuiGraphicsExtractor context, int x, int y, int width, int height) {
        PreviewManager.addTickable(tickAction);
        if (x != this.x || y != this.y || width != this.width || height != this.height) {
            setPosition(x, y);
            setWidth(width);
            setHeight(height);
            resized();
        }
        int centerX = x + (width >> 1);
        int centerY = y + ((height - 10) >> 1);
        CompletableFuture<LitematicaSchematic> loadingSchematic = cache.getSchematic(schematicFile);
        if (loadingSchematic.isDone()) {
            LitematicaSchematic schematic;
            if (!loadingSchematic.isCompletedExceptionally() && (schematic = loadingSchematic.join()) != null) {
                int maxVolume = PreviewOptions.PREVIEW_MAX_VOLUME;
                Vec3i size;
                if (nonStatic || maxVolume == 0 || (size = schematic.getTotalSize()).getX() * size.getY() * size.getZ() <= maxVolume) {
                    if (lastSchematic == null || !(lastSchematic == schematic || Objects.equals(lastSchematic.getFile(), schematic.getFile()))) {
                        lastSchematic = schematic;
                        selectionCorner1 = null;
                        selectionCorner2 = null;
                        renderer.newSchematic(schematic, layerFilter);
                        resetCameraPos();
                    } else if (renderer.renderer == null) {
                        // 从方块选择/配置子界面返回时渲染器可能已释放，重建以免空指针
                        renderer.newSchematic(lastSchematic, effectiveLayerFilter());
                    }
                    if (!renderer.isBuildingTerrainOrStart()) {
                        renderPreviewAndOverlay(context, mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
                    } else {
                        context.centeredText(textRenderer, "Building terrain...", centerX, centerY, 0xFFBBBBBB);
                    }
                } else {
                    context.centeredText(textRenderer, "Too big", centerX, centerY, 0xFFBBBBBB);
                }
            } else {
                context.centeredText(textRenderer, "Preview load failed", centerX, centerY, 0xFFFF5555);
            }
        } else {
            context.centeredText(textRenderer, "Loading preview...", centerX, centerY, 0xFFBBBBBB);
        }
    }

    private void resized() {
        int x = this.x + 1;
        int y = this.y + 1;
        for (AbstractWidget button : buttons) {
            button.setPosition(x, y);
            x += button.getWidth() + 2;
        }
    }

    private void renderPreviewAndOverlay(GuiGraphicsExtractor context, float tickDelta) {
        if (fullscreen) {
            context.fill(0, 0, context.guiWidth(), context.guiHeight(), 0xFF000000);
        }
        boolean framebufferUpdated = prepareFramebuffer();
        if (nonStatic || framebufferUpdated || renderer.needsReRender()) {
            RenderSystem.getDevice().createCommandEncoder().clearColorAndDepthTextures(
                    framebuffer.getColorTexture(),
                    new Vector4f(0, 0, 0, 0),
                    framebuffer.getDepthTexture(),
                    0.0
            );
            renderer.render(framebuffer, tickDelta);
        }
        context.guiRenderState.addBlitToCurrentLayer(new BlitRenderState(
                RenderPipelines.GUI_TEXTURED,
                TextureSetup.singleTexture(framebuffer.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR)),
                new Matrix3x2f(context.pose()),
                x,
                y,
                x + width,
                y + height,
                0.0F,
                1.0F,
                1.0F,
                0.0F,
                0xFFFFFFFF,
                context.scissorStack.peek()
        ));
        updateHoveredBlock();
        renderOverlay(context, tickDelta);
    }

    private boolean prepareFramebuffer() {
        double scale = mc.getWindow().getGuiScale();
        int scaledWidth = (int) (scale * width);
        int scaledHeight = (int) (scale * height);
        if (framebuffer == null) {
            framebuffer = new TextureTarget("SchematicPreview", scaledWidth, scaledHeight, true, GpuFormat.RGBA8_UNORM);
            return true;
        }
        if (framebuffer.width != scaledWidth || framebuffer.height != scaledHeight) {
            framebuffer.resize(scaledWidth, scaledHeight);
            return true;
        }
        return false;
    }

    private void renderOverlay(GuiGraphicsExtractor context, float tickDelta) {
        if (this.compactPreview) {
            return;
        }
        int mouseX = getMouseX();
        int mouseY = getMouseY();
        PreviewOverlay26 overlay = new PreviewOverlay26(context);
        OnOffButton hoveredButton = null;
        for (AbstractWidget button : buttons) {
            if (!fullscreen && (button == selectionButton || button == layerButton || button == axesButton)) {
                continue;
            }
            if (button == layerButton && !localSchematic) {
                continue;
            }
            button.extractRenderState(context, mouseX, mouseY, tickDelta);
            if (button.isHovered() && button instanceof OnOffButton onOffButton) {
                hoveredButton = onOffButton;
            }
        }
        lastHoveredButton = hoveredButton;
        // 全屏界面中延后到角点/渲染层面板绘制完成后再画提示，避免提示被面板盖住
        if (hoveredButton != null && !fullscreen) {
            drawButtonTooltip(overlay, hoveredButton.getHoverText().getString(), mouseX, mouseY);
        }
        renderAxes(overlay);
        renderBlockHighlight(overlay);
        renderSelectedBlockInfo(overlay);
    }

    /** 绘制以原理图 0,0,0 为原点、仅沿北侧与西侧边框的红色 X 轴和蓝色 Z 轴 */
    private void renderAxes(PreviewOverlay26 overlay) {
        if (!axesVisible || this.lastSchematic == null || renderer.renderer == null) {
            return;
        }
        Vec3i size = this.lastSchematic.getTotalSize();
        if (size == null || size.getX() <= 0 || size.getZ() <= 0) {
            return;
        }
        PreviewProjection projection = buildProjection();
        // Minecraft 的 +X 为东
        drawAxisLine(overlay, projection, 0.0, 0.0, 0.0, size.getX(), 0.0, 0.0, 0xFFFF3333, "E(X)");
        // Minecraft 的 +Z 为南，蓝色轴标识应为 S(Z)
        drawAxisLine(overlay, projection, 0.0, 0.0, 0.0, 0.0, 0.0, size.getZ(), 0xFF3333FF, "S(Z)");
    }

    private void drawAxisLine(PreviewOverlay26 overlay, PreviewProjection projection,
                              double x0, double y0, double z0,
                              double x1, double y1, double z1, int color, String label) {
        double[] start = projection.project(x0, y0, z0);
        double[] end = projection.project(x1, y1, z1);
        if (start == null || end == null) {
            return;
        }
        overlay.line(start[0], start[1], end[0], end[1], color);
        overlay.line(start[0], start[1] + 1, end[0], end[1] + 1, color);
        double dx = end[0] - start[0];
        double dy = end[1] - start[1];
        double length = Math.sqrt(dx * dx + dy * dy);
        if (length > 1.0E-4) {
            double ux = dx / length;
            double uy = dy / length;
            double arrow = 8.0;
            double angle = Math.toRadians(25.0);
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            double ax = end[0] - arrow * (ux * cos - uy * sin);
            double ay = end[1] - arrow * (uy * cos + ux * sin);
            double bx = end[0] - arrow * (ux * cos + uy * sin);
            double by = end[1] - arrow * (uy * cos - ux * sin);
            overlay.line(end[0], end[1], ax, ay, color);
            overlay.line(end[0], end[1], bx, by, color);
        }
        overlay.text(label, (int) end[0] + 3, (int) end[1] - 10, color, true);
    }

    /**
     * 在全屏界面中于面板绘制完成后再绘制按钮悬停提示，确保提示位于最上层
     */
    public void renderButtonTooltip(GuiGraphicsExtractor context) {
        if (lastHoveredButton == null) {
            return;
        }
        PreviewOverlay26 overlay = new PreviewOverlay26(context);
        drawButtonTooltip(overlay, lastHoveredButton.getHoverText().getString(), getMouseX(), getMouseY());
    }

    private void drawButtonTooltip(PreviewOverlay26 overlay, String text, int mouseX, int mouseY) {
        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int width = overlay.textWidth(text) + 8;
        int x = Math.min(mouseX + 8, screenWidth - width - 2);
        int y = mouseY + 12;
        overlay.fill(x, y, x + width, y + 12, 0xF0000000);
        overlay.fill(x, y, x + width, y + 1, 0xFF55FFFF);
        overlay.text(text, x + 4, y + 3, 0xFFFFFFFF, false);
    }

    private void toggleFullscreen(boolean fullscreen) {
        if (fullscreen) {
            if (this.fullscreen) {
                return; // 已处于全屏界面中，避免再叠加打开一层全屏界面
            }
            mc.gui.setScreen(new GuiSchematicPreviewFullscreen(mc.gui.screen(), this));
        } else {
            if (mc.gui.screen() != null) {
                mc.gui.screen().onClose();
            }
        }
    }

    public void setFullScreen(boolean fullscreen) {
        this.fullscreen = fullscreen;
        if (fullscreenButton != null) {
            fullscreenButton.setOn(fullscreen);
        }
    }

    private void toggleFreecam(boolean freecam) {
        this.freecam = freecam;
        if (!freecam) {
            resetCameraPos();
        }
    }

    private void resetCameraPos() {
        Vec3i size = lastSchematic.getMetadata().getEnclosingSize();
        rotOrigin.set(size.getX() * 0.5F, size.getY() * 0.3F, size.getZ() * 0.5F);
        yRot = (float) PreviewOptions.PREVIEW_ROTATION_Y;
        xRot = (float) PreviewOptions.PREVIEW_ROTATION_X;
        distance = Mth.sqrt(Mth.lengthSquared(size.getX() * 0.5F, size.getY() * 0.7F, size.getZ() * 0.5F)) * 2.0F;
        updateRendererCameraPos();
        renderer.resetPosition();
    }

    private void updateRendererCameraPos() {
        renderer.setRotation(-xRot, yRot);
        Vector3f offset = getRotationVec(xRot, 180.0F + yRot).mul(-distance);
        renderer.setPos(rotOrigin.x + offset.x, rotOrigin.y + offset.y, rotOrigin.z + offset.z);
    }

    public void tick() {
        if (nonStatic) {
            renderer.tick();
            pollSelectionHotkeys();
            if (mouseDragging) {
                int x = getMouseX();
                int y = getMouseY();
                int deltaX = x - lastMouseX;
                int deltaY = y - lastMouseY;
                if (deltaX != 0 || deltaY != 0) {
                    if (Math.abs(deltaX) > 2 || Math.abs(deltaY) > 2) {
                        leftDragged = true;
                    }
                    mouseDragged(deltaX, deltaY);
                    lastMouseX = x;
                    lastMouseY = y;
                }
            }
            checkLayerFilterChanged();
        }
    }

    /**
     * 跟随「同步投影渲染层」的渲染层规则变化自动重建预览：
     * 签名变化后稳定 1 秒（防抖）才应用，避免玩家切换渲染层时反复重建。
     */
    private void checkLayerFilterChanged() {
        if (lastSchematic == null || schematicFile == null) {
            return;
        }
        if (localSchematic) {
            return;
        }
        String signature = LitematicaBridge.getRenderLayerStateSignature();
        if (Objects.equals(signature, lastAppliedLayerSignature)) {
            pendingLayerSignature = null;
            return;
        }
        long now = System.currentTimeMillis();
        if (Objects.equals(signature, pendingLayerSignature)) {
            if (now - pendingLayerSignatureTime < LAYER_FILTER_DEBOUNCE_MS) {
                return;
            }
            pendingLayerSignature = null;
            lastAppliedLayerSignature = signature;
            layerFilter = LitematicaBridge.computeRenderLayerFilter(schematicFile);
            renderer.newSchematic(lastSchematic, layerFilter);
        } else {
            pendingLayerSignature = signature;
            pendingLayerSignatureTime = now;
        }
    }

    // ---- 全屏预览增强：悬停/详情/容器/角点选区/渲染层规则 ----

    @Nullable
    public BlockPos getSelectionCornerFile(int corner) {
        BlockPos renderPos = corner == 1 ? selectionCorner1 : selectionCorner2;
        if (renderPos == null || renderer.renderer == null) {
            return null;
        }
        return renderer.renderer.toSchematicPos(renderPos);
    }

    public boolean setSelectionCornerFromSchematic(int corner, BlockPos schematicPos) {
        if (renderer.renderer == null) {
            return false;
        }
        setSelectionCorner(corner, renderer.renderer.toRenderPos(schematicPos));
        return true;
    }

    public void setSelectionCorner(int corner, @Nullable BlockPos renderPos) {
        if (corner == 1) {
            selectionCorner1 = renderPos;
        } else {
            selectionCorner2 = renderPos;
        }
    }

    private void toggleSelectionUi(boolean visible) {
        selectionUiVisible = visible;
    }

    public boolean isSelectionUiVisible() {
        return selectionUiVisible;
    }

    public void setLocalSchematic(boolean local) {
        this.localSchematic = local;
    }

    public boolean isLocalSchematic() {
        return localSchematic;
    }

    private void toggleLayerPanel(boolean visible) {
        layerPanelVisible = visible;
    }

    public boolean isLayerPanelVisible() {
        return layerPanelVisible;
    }

    public LayerMode getLocalLayerMode() {
        return localLayerMode;
    }

    public Direction.Axis getLocalLayerAxis() {
        return localLayerAxis;
    }

    public int getLocalLayerAxisSize() {
        if (lastSchematic == null) {
            return 1;
        }
        Vec3i size = lastSchematic.getTotalSize();
        if (size == null) {
            return 1;
        }
        int value = switch (localLayerAxis) {
            case X -> size.getX();
            case Z -> size.getZ();
            default -> size.getY();
        };
        return Math.max(1, value);
    }

    public int getLocalLayerValue(boolean isMax) {
        return switch (localLayerMode) {
            case SINGLE_LAYER -> localLayerSingle;
            case ALL_ABOVE -> localLayerAbove;
            case ALL_BELOW -> localLayerBelow;
            case LAYER_RANGE -> isMax ? localLayerRangeMax : localLayerRangeMin;
            default -> 0;
        };
    }

    public void cycleLocalLayerMode(boolean forward) {
        int index = 0;
        for (int i = 0; i < LAYER_MODE_ORDER.length; i++) {
            if (LAYER_MODE_ORDER[i] == localLayerMode) {
                index = i;
                break;
            }
        }
        int next = forward
                ? (index + 1) % LAYER_MODE_ORDER.length
                : (index + LAYER_MODE_ORDER.length - 1) % LAYER_MODE_ORDER.length;
        localLayerMode = LAYER_MODE_ORDER[next];
        clampLocalLayerValues();
        applyLocalLayerFilter();
    }

    public void cycleLocalLayerAxis(boolean forward) {
        Direction.Axis[] axes = Direction.Axis.values();
        int next = forward
                ? (localLayerAxis.ordinal() + 1) % axes.length
                : (localLayerAxis.ordinal() + axes.length - 1) % axes.length;
        localLayerAxis = axes[next];
        clampLocalLayerValues();
        applyLocalLayerFilter();
    }

    public boolean setLocalLayerValue(boolean isMax, int value) {
        if (value < 0 || value >= getLocalLayerAxisSize()) {
            return false;
        }
        switch (localLayerMode) {
            case SINGLE_LAYER -> localLayerSingle = value;
            case ALL_BELOW -> localLayerBelow = value;
            case ALL_ABOVE -> localLayerAbove = value;
            case LAYER_RANGE -> {
                if (isMax) {
                    localLayerRangeMax = Math.max(value, localLayerRangeMin);
                } else {
                    localLayerRangeMin = Math.min(value, localLayerRangeMax);
                }
            }
            default -> {
                return false;
            }
        }
        applyLocalLayerFilter();
        return true;
    }

    public void adjustLocalLayerValue(boolean isMax, int delta) {
        setLocalLayerValue(isMax, getLocalLayerValue(isMax) + delta);
    }

    private void clampLocalLayerValues() {
        int max = getLocalLayerAxisSize() - 1;
        localLayerSingle = Mth.clamp(localLayerSingle, 0, max);
        localLayerAbove = Mth.clamp(localLayerAbove, 0, max);
        localLayerBelow = Mth.clamp(localLayerBelow, 0, max);
        localLayerRangeMin = Mth.clamp(localLayerRangeMin, 0, max);
        localLayerRangeMax = Mth.clamp(localLayerRangeMax, 0, max);
        if (localLayerRangeMin > localLayerRangeMax) {
            int temp = localLayerRangeMin;
            localLayerRangeMin = localLayerRangeMax;
            localLayerRangeMax = temp;
        }
    }

    @Nullable
    private LayerFilter effectiveLayerFilter() {
        if (localSchematic) {
            return buildLocalLayerFilter();
        }
        return layerFilter;
    }

    private void applyLocalLayerFilter() {
        if (!localSchematic || lastSchematic == null || renderer.renderer == null) {
            return;
        }
        renderer.newSchematic(lastSchematic, buildLocalLayerFilter());
    }

    @Nullable
    private LayerFilter buildLocalLayerFilter() {
        if (localLayerMode == LayerMode.ALL) {
            return null;
        }
        int axis = localLayerAxis.ordinal();
        int origin = renderer.renderer.getAreasOrigin(axis);
        int min;
        int max;
        switch (localLayerMode) {
            case SINGLE_LAYER -> min = max = localLayerSingle + origin;
            case LAYER_RANGE -> {
                min = localLayerRangeMin + origin;
                max = localLayerRangeMax + origin;
            }
            case ALL_BELOW -> {
                min = Integer.MIN_VALUE;
                max = localLayerBelow + origin;
            }
            case ALL_ABOVE -> {
                min = localLayerAbove + origin;
                max = Integer.MAX_VALUE;
            }
            default -> {
                return null;
            }
        }
        return new LayerFilter(axis, min, max);
    }

    private void pollSelectionHotkeys() {
        if (!fullscreen) {
            selectionHotkey1Held = false;
            selectionHotkey2Held = false;
            return;
        }
        boolean held1 = isHotkeyHeld(Hotkeys.PREVIEW_CORNER_1);
        if (held1 && !selectionHotkey1Held) {
            applySelectionCornerFromCurrentBlock(1);
        }
        selectionHotkey1Held = held1;
        boolean held2 = isHotkeyHeld(Hotkeys.PREVIEW_CORNER_2);
        if (held2 && !selectionHotkey2Held) {
            applySelectionCornerFromCurrentBlock(2);
        }
        selectionHotkey2Held = held2;
    }

    public boolean isHotkeyHeld(fi.dy.masa.malilib.config.options.ConfigHotkey hotkey) {
        java.util.List<Integer> keys = hotkey.getKeybind().getKeys();
        if (keys.isEmpty()) {
            return false;
        }
        for (int key : keys) {
            if (key < 0 || !InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), key)) {
                return false;
            }
        }
        return true;
    }

    private void applySelectionCornerFromCurrentBlock(int corner) {
        BlockPos target = selectedBlock != null ? selectedBlock : hoveredBlock;
        if (target != null) {
            setSelectionCorner(corner, target);
        }
    }

    private void updateHoveredBlock() {
        if (!fullscreen || renderer.renderer == null || lastSchematic == null
                || renderer.isBuildingTerrainOrStart()) {
            hoveredBlock = null;
            hasHoverState = false;
            return;
        }
        int mouseX = getMouseX();
        int mouseY = getMouseY();
        if (mouseX < this.x || mouseX >= this.x + this.width
                || mouseY < this.y || mouseY >= this.y + this.height) {
            hoveredBlock = null;
            hasHoverState = false;
            return;
        }
        if (hasHoverState && mouseX == lastHoverMouseX && mouseY == lastHoverMouseY
                && lastHoverCamX == renderer.lastRenderX()
                && lastHoverCamY == renderer.lastRenderY()
                && lastHoverCamZ == renderer.lastRenderZ()
                && lastHoverPitch == renderer.lastRenderPitch()
                && lastHoverYaw == renderer.lastRenderYaw()) {
            return;
        }
        hasHoverState = true;
        lastHoverMouseX = mouseX;
        lastHoverMouseY = mouseY;
        lastHoverCamX = renderer.lastRenderX();
        lastHoverCamY = renderer.lastRenderY();
        lastHoverCamZ = renderer.lastRenderZ();
        lastHoverPitch = renderer.lastRenderPitch();
        lastHoverYaw = renderer.lastRenderYaw();

        PreviewProjection projection = buildProjection();
        double ndcX = ((mouseX - this.x) + 0.5) / this.width * 2.0 - 1.0;
        double ndcY = 1.0 - ((mouseY - this.y) + 0.5) / this.height * 2.0;
        double dirX = projection.fx + projection.rx * (ndcX * projection.tanHalf * projection.aspect)
                + projection.ux * (ndcY * projection.tanHalf);
        double dirY = projection.fy + projection.ry * (ndcX * projection.tanHalf * projection.aspect)
                + projection.uy * (ndcY * projection.tanHalf);
        double dirZ = projection.fz + projection.rz * (ndcX * projection.tanHalf * projection.aspect)
                + projection.uz * (ndcY * projection.tanHalf);
        double length = Math.sqrt(dirX * dirX + dirY * dirY + dirZ * dirZ);
        if (length < 1e-6) {
            hoveredBlock = null;
            return;
        }
        dirX /= length;
        dirY /= length;
        dirZ /= length;

        Vec3i size = lastSchematic.getTotalSize();
        if (size == null) {
            hoveredBlock = null;
            return;
        }
        double maxDist = 2048.0;
        double tMin = 0.0;
        double tMax = maxDist;
        double[][] bounds = {{0.0, size.getX()}, {0.0, size.getY()}, {0.0, size.getZ()}};
        double[] origin = {projection.camX, projection.camY, projection.camZ};
        double[] dir = {dirX, dirY, dirZ};
        for (int axis = 0; axis < 3; axis++) {
            if (Math.abs(dir[axis]) < 1e-8) {
                if (origin[axis] < bounds[axis][0] || origin[axis] > bounds[axis][1]) {
                    hoveredBlock = null;
                    return;
                }
            } else {
                double t1 = (bounds[axis][0] - origin[axis]) / dir[axis];
                double t2 = (bounds[axis][1] - origin[axis]) / dir[axis];
                if (t1 > t2) {
                    double temp = t1;
                    t1 = t2;
                    t2 = temp;
                }
                tMin = Math.max(tMin, t1);
                tMax = Math.min(tMax, t2);
                if (tMin > tMax) {
                    hoveredBlock = null;
                    return;
                }
            }
        }

        double t = Math.max(0.0, tMin) + 0.0001;
        int x = (int) Math.floor(projection.camX + dirX * t);
        int y = (int) Math.floor(projection.camY + dirY * t);
        int z = (int) Math.floor(projection.camZ + dirZ * t);
        int stepX = dirX >= 0 ? 1 : -1;
        int stepY = dirY >= 0 ? 1 : -1;
        int stepZ = dirZ >= 0 ? 1 : -1;
        double tDeltaX = Math.abs(1.0 / dirX);
        double tDeltaY = Math.abs(1.0 / dirY);
        double tDeltaZ = Math.abs(1.0 / dirZ);
        double tMaxX = dirX == 0 ? Double.MAX_VALUE : ((stepX > 0 ? x + 1 : x) - projection.camX) / dirX;
        double tMaxY = dirY == 0 ? Double.MAX_VALUE : ((stepY > 0 ? y + 1 : y) - projection.camY) / dirY;
        double tMaxZ = dirZ == 0 ? Double.MAX_VALUE : ((stepZ > 0 ? z + 1 : z) - projection.camZ) / dirZ;
        while (tMaxX < t) tMaxX += tDeltaX;
        while (tMaxY < t) tMaxY += tDeltaY;
        while (tMaxZ < t) tMaxZ += tDeltaZ;

        BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 4096 && t <= tMax; i++) {
            mutable.set(x, y, z);
            var state = renderer.renderer.getHoverBlockState(mutable);
            if (state != null && !state.isAir()
                    && (state.getRenderShape() != net.minecraft.world.level.block.RenderShape.INVISIBLE
                    || !state.getFluidState().isEmpty())) {
                var shape = renderer.renderer.getHoverOutline(mutable);
                if (shape != null && !shape.isEmpty()) {
                    for (AABB box : shape.toAabbs()) {
                        double hit = intersectBox(
                                projection.camX, projection.camY, projection.camZ, dirX, dirY, dirZ,
                                x + box.minX, y + box.minY, z + box.minZ,
                                x + box.maxX, y + box.maxY, z + box.maxZ);
                        if (hit >= t - 0.001) {
                            hoveredBlock = mutable.immutable();
                            return;
                        }
                    }
                } else if (!state.getFluidState().isEmpty()) {
                    hoveredBlock = mutable.immutable();
                    return;
                }
            }
            if (tMaxX < tMaxY && tMaxX < tMaxZ) {
                x += stepX;
                t = tMaxX;
                tMaxX += tDeltaX;
            } else if (tMaxY < tMaxZ) {
                y += stepY;
                t = tMaxY;
                tMaxY += tDeltaY;
            } else {
                z += stepZ;
                t = tMaxZ;
                tMaxZ += tDeltaZ;
            }
        }
        hoveredBlock = null;
    }

    private static double intersectBox(double ox, double oy, double oz,
                                       double dx, double dy, double dz,
                                       double minX, double minY, double minZ,
                                       double maxX, double maxY, double maxZ) {
        double tMin = 0.0;
        double tMax = Double.MAX_VALUE;
        double[][] origin = {{ox, dx, minX, maxX}, {oy, dy, minY, maxY}, {oz, dz, minZ, maxZ}};
        for (double[] axis : origin) {
            if (Math.abs(axis[1]) < 1e-8) {
                if (axis[0] < axis[2] || axis[0] > axis[3]) {
                    return -1.0;
                }
            } else {
                double t1 = (axis[2] - axis[0]) / axis[1];
                double t2 = (axis[3] - axis[0]) / axis[1];
                if (t1 > t2) {
                    double temp = t1;
                    t1 = t2;
                    t2 = temp;
                }
                tMin = Math.max(tMin, t1);
                tMax = Math.min(tMax, t2);
                if (tMin > tMax) {
                    return -1.0;
                }
            }
        }
        return tMin;
    }

    private PreviewProjection buildProjection() {
        PreviewProjection projection = new PreviewProjection();
        projection.camX = renderer.lastRenderX();
        projection.camY = renderer.lastRenderY();
        projection.camZ = renderer.lastRenderZ();
        double pitchRad = Math.toRadians(renderer.lastRenderPitch());
        double yawRad = Math.toRadians(renderer.lastRenderYaw());
        double sinPitch = Math.sin(pitchRad);
        double cosPitch = Math.cos(pitchRad);
        double sinYaw = Math.sin(yawRad);
        double cosYaw = Math.cos(yawRad);
        projection.fx = -cosPitch * sinYaw;
        projection.fy = sinPitch;
        projection.fz = -cosPitch * cosYaw;
        projection.rx = cosYaw;
        projection.ry = 0.0;
        projection.rz = -sinYaw;
        projection.ux = sinPitch * sinYaw;
        projection.uy = cosPitch;
        projection.uz = sinPitch * cosYaw;
        projection.tanHalf = Math.tan(Math.toRadians(PreviewOptions.PREVIEW_FOV * 0.5));
        projection.aspect = this.width / (double) this.height;
        projection.centerX = this.x + this.width * 0.5;
        projection.centerY = this.y + this.height * 0.5;
        projection.halfW = this.width * 0.5;
        projection.halfH = this.height * 0.5;
        return projection;
    }

    private void renderBlockHighlight(PreviewOverlay26 overlay) {
        if (!fullscreen || renderer.renderer == null) {
            return;
        }
        PreviewProjection projection = buildProjection();
        renderSelectionFill(overlay, projection);
        if (selectedBlock != null) {
            drawBlockOutline(overlay, selectedBlock, 0xFFFFFF00, projection);
        }
        if (hoveredBlock != null && !hoveredBlock.equals(selectedBlock)) {
            drawBlockOutline(overlay, hoveredBlock, 0xFFFFFFFF, projection);
        }
        drawCornerOutline(overlay, selectionCorner1, 0xFFFF3333, projection);
        drawCornerOutline(overlay, selectionCorner2, 0xFF3333FF, projection);
    }

    private void drawCornerOutline(PreviewOverlay26 overlay, @Nullable BlockPos pos, int color,
                                   PreviewProjection projection) {
        if (pos == null) {
            return;
        }
        drawBoxOutline(overlay, pos.getX(), pos.getY(), pos.getZ(),
                pos.getX() + 1.0, pos.getY() + 1.0, pos.getZ() + 1.0, color, projection);
    }

    private void drawBlockOutline(PreviewOverlay26 overlay, BlockPos pos, int color,
                                  PreviewProjection projection) {
        java.util.List<AABB> boxes = getCachedOutlineBoxes(pos);
        if (boxes.isEmpty()) {
            drawBoxOutline(overlay, pos.getX(), pos.getY(), pos.getZ(),
                    pos.getX() + 1.0, pos.getY() + 1.0, pos.getZ() + 1.0, color, projection);
            return;
        }
        for (AABB box : boxes) {
            drawBoxOutline(overlay,
                    pos.getX() + box.minX, pos.getY() + box.minY, pos.getZ() + box.minZ,
                    pos.getX() + box.maxX, pos.getY() + box.maxY, pos.getZ() + box.maxZ,
                    color, projection);
        }
    }

    private java.util.List<AABB> getCachedOutlineBoxes(BlockPos pos) {
        if (outlineCacheSchematic != lastSchematic) {
            outlineCacheSchematic = lastSchematic;
            outlineCachePos1 = null;
            outlineCachePos2 = null;
            outlineCacheBoxes1 = null;
            outlineCacheBoxes2 = null;
        }
        if (pos.equals(outlineCachePos1) && outlineCacheBoxes1 != null) {
            return outlineCacheBoxes1;
        }
        if (pos.equals(outlineCachePos2) && outlineCacheBoxes2 != null) {
            return outlineCacheBoxes2;
        }
        var shape = renderer.renderer.getHoverOutline(pos);
        java.util.List<AABB> boxes = shape == null || shape.isEmpty()
                ? java.util.Collections.emptyList() : shape.toAabbs();
        if (outlineCachePos1 == null || outlineCachePos1.equals(pos)) {
            outlineCachePos1 = pos;
            outlineCacheBoxes1 = boxes;
        } else {
            outlineCachePos2 = pos;
            outlineCacheBoxes2 = boxes;
        }
        return boxes;
    }

    private void drawBoxOutline(PreviewOverlay26 overlay, double x0, double y0, double z0,
                                double x1, double y1, double z1, int color,
                                PreviewProjection projection) {
        x0 -= 0.002;
        y0 -= 0.002;
        z0 -= 0.002;
        x1 += 0.002;
        y1 += 0.002;
        z1 += 0.002;
        double[][] corners = {
                {x0, y0, z0}, {x1, y0, z0}, {x0, y1, z0}, {x1, y1, z0},
                {x0, y0, z1}, {x1, y0, z1}, {x0, y1, z1}, {x1, y1, z1}
        };
        int[][] edges = {
                {0, 1}, {1, 3}, {3, 2}, {2, 0},
                {4, 5}, {5, 7}, {7, 6}, {6, 4},
                {0, 4}, {1, 5}, {2, 6}, {3, 7}
        };
        double[][] projected = new double[corners.length][];
        for (int i = 0; i < corners.length; i++) {
            projected[i] = projection.project(corners[i][0], corners[i][1], corners[i][2]);
        }
        for (int[] edge : edges) {
            double[] p1 = projected[edge[0]];
            double[] p2 = projected[edge[1]];
            if (p1 == null || p2 == null) continue;
            overlay.line(p1[0], p1[1], p2[0], p2[1], color);
        }
    }

    private void renderSelectionFill(PreviewOverlay26 overlay, PreviewProjection projection) {
        if (selectionCorner1 == null || selectionCorner2 == null) {
            return;
        }
        double x0 = Math.min(selectionCorner1.getX(), selectionCorner2.getX());
        double y0 = Math.min(selectionCorner1.getY(), selectionCorner2.getY());
        double z0 = Math.min(selectionCorner1.getZ(), selectionCorner2.getZ());
        double x1 = Math.max(selectionCorner1.getX(), selectionCorner2.getX()) + 1.0;
        double y1 = Math.max(selectionCorner1.getY(), selectionCorner2.getY()) + 1.0;
        double z1 = Math.max(selectionCorner1.getZ(), selectionCorner2.getZ()) + 1.0;
        int color = 0x33FFFFFF;
        boolean inside = projection.camX > x0 && projection.camX < x1
                && projection.camY > y0 && projection.camY < y1
                && projection.camZ > z0 && projection.camZ < z1;
        if (inside || projection.camX < x0) {
            addSelectionQuad(overlay, projection, color,
                    new double[]{x0, y0, z0}, new double[]{x0, y0, z1},
                    new double[]{x0, y1, z1}, new double[]{x0, y1, z0});
        }
        if (inside || projection.camX > x1) {
            addSelectionQuad(overlay, projection, color,
                    new double[]{x1, y0, z1}, new double[]{x1, y0, z0},
                    new double[]{x1, y1, z0}, new double[]{x1, y1, z1});
        }
        if (inside || projection.camY < y0) {
            addSelectionQuad(overlay, projection, color,
                    new double[]{x0, y0, z1}, new double[]{x1, y0, z1},
                    new double[]{x1, y0, z0}, new double[]{x0, y0, z0});
        }
        if (inside || projection.camY > y1) {
            addSelectionQuad(overlay, projection, color,
                    new double[]{x0, y1, z0}, new double[]{x1, y1, z0},
                    new double[]{x1, y1, z1}, new double[]{x0, y1, z1});
        }
        if (inside || projection.camZ < z0) {
            addSelectionQuad(overlay, projection, color,
                    new double[]{x1, y0, z0}, new double[]{x1, y1, z0},
                    new double[]{x0, y1, z0}, new double[]{x0, y0, z0});
        }
        if (inside || projection.camZ > z1) {
            addSelectionQuad(overlay, projection, color,
                    new double[]{x0, y0, z1}, new double[]{x0, y1, z1},
                    new double[]{x1, y1, z1}, new double[]{x1, y0, z1});
        }
    }

    private void addSelectionQuad(PreviewOverlay26 overlay, PreviewProjection projection, int color,
                                  double[]... corners) {
        float[] xs = new float[4];
        float[] ys = new float[4];
        for (int i = 0; i < 4; i++) {
            double[] screen = projection.project(corners[i][0], corners[i][1], corners[i][2]);
            if (screen == null) {
                return;
            }
            xs[i] = (float) screen[0];
            ys[i] = (float) screen[1];
        }
        overlay.quad(xs, ys, color);
    }

    private void renderSelectedBlockInfo(PreviewOverlay26 overlay) {
        if (!fullscreen || selectedBlock == null || renderer.renderer == null) {
            return;
        }
        var state = renderer.renderer.getHoverBlockState(selectedBlock);
        BlockPos filePos = renderer.renderer.toSchematicPos(selectedBlock);
        String stateText = state.toString();
        int maxTextWidth = Math.max(80, this.width - 40);
        if (mc.font.width(stateText) > maxTextWidth) {
            stateText = mc.font.plainSubstrByWidth(stateText, maxTextWidth - 10) + "...";
        }
        String blockId = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        String[] lines = {
                net.minecraft.client.resources.language.I18n.get(
                        "litematlist.preview.block_info.name", state.getBlock().getName().getString()),
                net.minecraft.client.resources.language.I18n.get(
                        "litematlist.preview.block_info.id", blockId),
                net.minecraft.client.resources.language.I18n.get(
                        "litematlist.preview.block_info.pos",
                        filePos.getX(), filePos.getY(), filePos.getZ()),
                net.minecraft.client.resources.language.I18n.get(
                        "litematlist.preview.block_info.state", stateText)
        };
        int lineHeight = 10;
        int panelWidth = 0;
        for (String line : lines) {
            panelWidth = Math.max(panelWidth, mc.font.width(line));
        }
        panelWidth += 12;
        int panelHeight = lines.length * lineHeight + 10;
        int panelX = this.x + 8;
        int panelY = this.y + this.height - panelHeight - 14;
        overlay.fill(panelX, panelY, panelX + panelWidth, panelY + panelHeight, 0xD0000000);
        overlay.fill(panelX, panelY, panelX + panelWidth, panelY + 1, 0xFF55FFFF);
        int textY = panelY + 5;
        for (String line : lines) {
            overlay.text(line, panelX + 6, textY, 0xFFFFFFFF, false);
            textY += lineHeight;
        }
        overlay.text(net.minecraft.client.resources.language.I18n.get("litematlist.preview.block_info.hint"),
                panelX + 6, panelY + panelHeight + 3, 0xFFAAAAAA, false);
        renderSelectedContainer(overlay);
    }

    private void renderSelectedContainer(PreviewOverlay26 overlay) {
        if (!fullscreen || selectedBlock == null || renderer.renderer == null) {
            return;
        }
        if (!com.litematlist.config.Configs.FeatureToggles.CALCULATE_CONTAINER_DATA.getBooleanValue()) {
            return;
        }
        net.minecraft.world.level.block.entity.BlockEntity blockEntity = renderer.renderer.getHoverBlockEntity(selectedBlock);
        if (!(blockEntity instanceof net.minecraft.world.Container inventory)) {
            return;
        }
        int size = inventory.getContainerSize();
        if (size <= 0) {
            return;
        }
        boolean furnaceLike = blockEntity instanceof net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
        int columns;
        int rows;
        if (furnaceLike || size == 9) {
            columns = 3;
            rows = 3;
        } else {
            columns = Math.min(9, size);
            rows = (size + columns - 1) / columns;
        }
        int slotSize = 18;
        int panelWidth = columns * slotSize + 16;
        int panelHeight = rows * slotSize + 30;
        int panelX = this.x + this.width - panelWidth - 8;
        int panelY = this.y + 22;

        overlay.fill(panelX, panelY, panelX + panelWidth, panelY + panelHeight, 0xFFC6C6C6);
        overlay.fill(panelX, panelY, panelX + panelWidth, panelY + 1, 0xFF000000);
        overlay.fill(panelX, panelY + panelHeight - 1, panelX + panelWidth, panelY + panelHeight, 0xFF000000);
        overlay.fill(panelX, panelY, panelX + 1, panelY + panelHeight, 0xFF000000);
        overlay.fill(panelX + panelWidth - 1, panelY, panelX + panelWidth, panelY + panelHeight, 0xFF000000);

        var containerState = renderer.renderer.getHoverBlockState(selectedBlock);
        String title = containerState.getBlock().getName().getString();
        overlay.text(title, panelX + 8, panelY + 6, 0xFF404040, false);
        net.minecraft.world.item.ItemStack iconStack = containerState.getBlock().asItem().getDefaultInstance();
        if (!iconStack.isEmpty()) {
            overlay.item(iconStack, panelX + 8 + mc.font.width(title) + 4, panelY + 2);
        }
        if (furnaceLike) {
            String arrow = "→";
            int arrowX = panelX + 8 + slotSize + (slotSize - mc.font.width(arrow)) / 2;
            int arrowY = panelY + 18 + slotSize + 5;
            overlay.text(arrow, arrowX, arrowY, 0xFF404040, false);
        }
        for (int index = 0; index < size; index++) {
            int column;
            int row;
            if (furnaceLike) {
                if (index == 0) {
                    column = 0;
                    row = 0;
                } else if (index == 1) {
                    column = 0;
                    row = 2;
                } else {
                    column = 2;
                    row = 1;
                }
            } else {
                column = index % columns;
                row = index / columns;
            }
            int slotX = panelX + 8 + column * slotSize;
            int slotY = panelY + 18 + row * slotSize;
            overlay.fill(slotX, slotY, slotX + slotSize, slotY + slotSize, 0xFF373737);
            overlay.fill(slotX + 1, slotY + 1, slotX + slotSize - 1, slotY + slotSize - 1, 0xFF8B8B8B);
            net.minecraft.world.item.ItemStack stack = inventory.getItem(index);
            if (!stack.isEmpty()) {
                // 使用原版物品装饰绘制数量，保证数量位于图标上方
                overlay.itemWithDecorations(stack, slotX + 1, slotY + 1);
            }
        }
    }

    private static final class PreviewProjection {
        double camX, camY, camZ;
        double fx, fy, fz;
        double rx, ry, rz;
        double ux, uy, uz;
        double tanHalf, aspect;
        double centerX, centerY, halfW, halfH;

        @Nullable
        double[] project(double wx, double wy, double wz) {
            double vx = wx - camX;
            double vy = wy - camY;
            double vz = wz - camZ;
            double viewZ = vx * fx + vy * fy + vz * fz;
            if (viewZ <= 0.05) {
                return null;
            }
            double viewX = vx * rx + vy * ry + vz * rz;
            double viewY = vx * ux + vy * uy + vz * uz;
            double ndcX = viewX / (viewZ * tanHalf * aspect);
            double ndcY = viewY / (viewZ * tanHalf);
            return new double[]{centerX + ndcX * halfW, centerY - ndcY * halfH};
        }
    }

    private int getMouseX() {
        return (int) (mc.mouseHandler.xpos() * mc.getWindow().getGuiScaledWidth() / mc.getWindow().getScreenWidth());
    }

    private int getMouseY() {
        return (int) (mc.mouseHandler.ypos() * mc.getWindow().getGuiScaledHeight() / mc.getWindow().getScreenHeight());
    }

    private void mouseDragged(int deltaX, int deltaY) {
        float dX = ((float) deltaX / width) * 180.0F;
        float dY = ((float) deltaY / height) * 180.0F;
        if (freecam) {
            renderer.setRotation(renderer.getPitch() - dY, renderer.getYaw() - dX);
        } else {
            yRot = Mth.wrapDegrees(yRot - dX);
            xRot = Mth.clamp(xRot + dY, -90.0F, 90.0F);
            updateRendererCameraPos();
        }
    }

    @Override
    protected boolean onMouseClickedImpl(MouseButtonEvent click, boolean doubleClick) {
        if (nonStatic) {
            if (!this.compactPreview) {
                for (AbstractWidget button : buttons) {
                    if (!fullscreen && (button == selectionButton || button == layerButton || button == axesButton)) {
                        continue;
                    }
                    if (button == layerButton && !localSchematic) {
                        continue;
                    }
                    if (button.mouseClicked(click, doubleClick)) {
                        return true;
                    }
                }
            }
            boolean ctrlDown = Minecraft.getInstance().hasControlDown();
            if (ctrlDown && hoveredBlock != null && (click.button() == 0 || click.button() == 1)) {
                setSelectionCorner(click.button() == 0 ? 1 : 2, hoveredBlock);
                leftPressBlock = null;
                return true;
            }
            if (click.button() == 0) {
                lastMouseX = (int) click.x();
                lastMouseY = (int) click.y();
                leftPressBlock = hoveredBlock;
                leftDragged = false;
                leftPressed = true;
                mouseDragging = true;
                return true;
            }
        }
        return false;
    }

    @Override
    public void onMouseReleasedImpl(MouseButtonEvent click) {
        if (nonStatic && click.button() == 0) {
            if (leftPressed && !leftDragged) {
                selectedBlock = leftPressBlock;
            }
            leftPressed = false;
            leftPressBlock = null;
            leftDragged = false;
            mouseDragging = false;
        }
    }

    @Override
    public boolean onMouseScrolledImpl(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (nonStatic) {
            if (verticalAmount != 0.0F) {
                float am = -(float) verticalAmount;
                if (freecam) {
                    am *= 2.0F * (Minecraft.getInstance().hasShiftDown() ? 2.0F : 1.0F) * (Minecraft.getInstance().hasControlDown() ? 2.0F : 1.0F);
                    Vector3f move = getRotationVec(renderer.getPitch(), renderer.getYaw()).mul(am);
                    renderer.setPos(renderer.getX() + move.x, renderer.getY() + move.y, renderer.getZ() + move.z);
                } else {
                    distance = Mth.square(Math.max(0.0F, Mth.sqrt(distance) + am * 0.5F));
                    updateRendererCameraPos();
                }
            }
            return true;
        }
        return false;
    }

    public void removed() {
        if (disposed) {
            return; // 防止界面关闭与缓存清理重复调用导致重复释放
        }
        disposed = true;
        if (framebuffer != null) {
            framebuffer.destroyBuffers();
            framebuffer = null;
        }
        renderer.close();
        PreviewManager.removeTickable(tickAction);
    }

    private static Vector3f getRotationVec(float pitch, float yaw) {
        pitch = pitch * Mth.DEG_TO_RAD;
        yaw = yaw * Mth.DEG_TO_RAD;
        float h = Mth.cos(yaw);
        float i = Mth.sin(yaw);
        float j = Mth.cos(pitch);
        float k = Mth.sin(pitch);
        return new Vector3f(i * j, -k, h * j);
    }

    private static class Renderer {

        private final Minecraft mc;
        private final Quaternionf rotation = new Quaternionf();
        private final Vector3f lastRenderPos = new Vector3f();
        private final Vector3f prevPos = new Vector3f();
        private final Vector3f pos = new Vector3f(0.0F, 2.0F, 100.0F);
        private final Vector2f lastRenderRot = new Vector2f();
        private float lastRenderPitchDeg;
        private float lastRenderYawDeg;
        private final Vector2f prevRot = new Vector2f();
        private final Vector2f rot = new Vector2f();
        private final CameraRenderState cameraRenderState = new CameraRenderState();
        private SchematicPreviewRenderer renderer;
        private int lastChunksBuilt;
        private boolean schematicNew;
        @Nullable
        private ProjectionMatrixBuffer projectionMatrix;
        @Nullable
        private GpuBuffer globalUniform;

        private Renderer(Minecraft mc) {
            this.mc = mc;
        }

        private void tick() {
            resetPosition();
        }

        private void resetPosition() {
            prevPos.set(pos);
            prevRot.set(rot);
        }

        private float getX() {
            return pos.x;
        }

        private float getY() {
            return pos.y;
        }

        private float getZ() {
            return pos.z;
        }

        private float lastRenderX() {
            return lastRenderPos.x;
        }

        private float lastRenderY() {
            return lastRenderPos.y;
        }

        private float lastRenderZ() {
            return lastRenderPos.z;
        }

        private float lastRenderPitch() {
            return lastRenderPitchDeg;
        }

        private float lastRenderYaw() {
            return lastRenderYawDeg;
        }

        private void setPos(float x, float y, float z) {
            pos.set(x, y, z);
        }

        private float getPitch() {
            return rot.x;
        }

        private float getYaw() {
            return rot.y;
        }

        private void setRotation(float pitch, float yaw) {
            rot.set(Mth.clamp(pitch, -90.0F, 90.0F), Mth.wrapDegrees(yaw));
        }

        private void newSchematic(LitematicaSchematic schematic, @Nullable LayerFilter layerFilter) {
            if (renderer == null) {
                renderer = new SchematicPreviewRenderer(mc);
            }
            renderer.setup(schematic, layerFilter);
            schematicNew = true;
        }

        /** 完全重建渲染器和网格（填充修改后使用，确保不沿用旧网格） */
        private void rebuild(LitematicaSchematic schematic, @Nullable LayerFilter layerFilter) {
            if (renderer != null) {
                renderer.close();
            }
            renderer = new SchematicPreviewRenderer(mc);
            renderer.setup(schematic, layerFilter);
            schematicNew = true;
        }

        private int getAreasOrigin(int axis) {
            return renderer == null ? 0 : renderer.getAreasOrigin(axis);
        }

        private boolean isBuildingTerrainOrStart() {
            return renderer.isBuildingTerrain();
        }

        private boolean needsReRender() {
            return schematicNew || !pos.equals(lastRenderPos) || !rot.equals(lastRenderRot) || renderer.getBuiltChunksCount() != lastChunksBuilt;
        }

        private void render(RenderTarget framebuffer, float tickDelta) {
            schematicNew = false;

            if (isBuildingTerrainOrStart()) {
                return;
            }

            lastChunksBuilt = renderer.getBuiltChunksCount();
            lastRenderRot.set(Mth.lerp(tickDelta, prevRot.x, rot.x), Mth.rotLerp(tickDelta, prevRot.y, rot.y));
            lastRenderPitchDeg = lastRenderRot.x;
            lastRenderYawDeg = lastRenderRot.y;
            lastRenderPos.set(
                    Mth.lerp(tickDelta, prevPos.x, pos.x),
                    Mth.lerp(tickDelta, prevPos.y, pos.y),
                    Mth.lerp(tickDelta, prevPos.z, pos.z)
            );

            Matrix4fStack modelViewStack = RenderSystem.getModelViewStack();
            modelViewStack.pushMatrix();
            modelViewStack.set(new Matrix4f().rotation(rotation.rotationYXZ(
                    lastRenderRot.y * Mth.DEG_TO_RAD,
                    lastRenderRot.x * Mth.DEG_TO_RAD,
                    0.0F
            ).conjugate()));
            RenderSystem.backupProjectionMatrix();
            if (projectionMatrix == null) {
                projectionMatrix = new ProjectionMatrixBuffer("SchematicPreview");
            }
            RenderSystem.setProjectionMatrix(projectionMatrix.getBuffer(new Matrix4f().setPerspective(
                    (float) PreviewOptions.PREVIEW_FOV * Mth.DEG_TO_RAD,
                    (float) framebuffer.width / framebuffer.height,
                    4096.0F,
                    0.05F,
                    RenderSystem.getDevice().getDeviceInfo().isZZeroToOne()
            )), ProjectionType.PERSPECTIVE);
            // 手动写入 GlobalSettingsUniform（与26.1.2一致）
            GpuBuffer previousGlobalUniform = RenderSystem.getGlobalSettingsUniform();
            if (globalUniform == null) {
                globalUniform = RenderSystem.getDevice().createBuffer(() -> "SchematicPreview Global Settings UBO", 136, GlobalSettingsUniform.UBO_SIZE);
            }
            try (MemoryStack memoryStack = MemoryStack.stackPush()) {
                int floorX = Mth.floor(lastRenderPos.x);
                int floorY = Mth.floor(lastRenderPos.y);
                int floorZ = Mth.floor(lastRenderPos.z);
                ByteBuffer byteBuffer = Std140Builder.onStack(memoryStack, GlobalSettingsUniform.UBO_SIZE)
                        .putIVec3(floorX, floorY, floorZ)
                        .putVec3(floorX - lastRenderPos.x, floorY - lastRenderPos.y, floorZ - lastRenderPos.z)
                        .putVec2(mc.getWindow().getWidth(), mc.getWindow().getHeight())
                        .putFloat(1.0F)
                        .putFloat(0.0F)
                        .putInt(0)
                        .putInt(0)
                        .get();
                RenderSystem.getDevice().createCommandEncoder().writeToBuffer(globalUniform.slice(), byteBuffer);
            }
            RenderSystem.setGlobalSettingsUniform(globalUniform);

            // 设置 dummy fog 避免未绑定 Fog uniform 导致片段着色器输出零
            GpuBufferSlice previousFog = RenderSystem.getShaderFog();
            RenderSystem.setShaderFog(renderer.getDummyFog());

            // Draw layers
            cameraRenderState.initialized = true;
            cameraRenderState.orientation = rotation;
            cameraRenderState.pos = new Vec3(lastRenderPos.x, lastRenderPos.y, lastRenderPos.z);
            cameraRenderState.blockPos = BlockPos.containing(cameraRenderState.pos);
            mc.gameRenderer.lighting().setupFor(Lighting.Entry.LEVEL);
            renderer.prepareRender(cameraRenderState, framebuffer);
            renderer.renderBlocks();
            if (PreviewOptions.RENDER_TILE) {
                renderer.renderBlockEntities(new PoseStack(), tickDelta);
            }

            RenderSystem.setGlobalSettingsUniform(previousGlobalUniform);
            RenderSystem.setShaderFog(previousFog);
            RenderSystem.restoreProjectionMatrix();
            modelViewStack.popMatrix();
        }

        private void close() {
            if (renderer != null) {
                renderer.close();
                renderer = null;
            }
            if (projectionMatrix != null) {
                projectionMatrix.close();
                projectionMatrix = null;
            }
            if (globalUniform != null) {
                globalUniform.close();
                globalUniform = null;
            }
        }

    }

}
//#else
package com.litematlist.preview;

import com.litematlist.LitematicaBridge;
import com.litematlist.LitematicaBridge.LayerFilter;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.blaze3d.ProjectionType;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.blaze3d.vertex.PoseStack;
import com.litematlist.config.Hotkeys;
import com.mojang.blaze3d.platform.InputConstants;
import fi.dy.masa.litematica.schematic.LitematicaSchematic;
import fi.dy.masa.malilib.gui.widgets.WidgetBase;
import fi.dy.masa.malilib.util.LayerMode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.GlobalSettingsUniform;
import net.minecraft.client.renderer.Projection;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.joml.*;
import org.lwjgl.sdl.SDLMouse;
import org.lwjgl.system.MemoryStack;

import java.lang.Math;
import java.nio.ByteBuffer;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

// Extending malilib widget, but using vanilla inside
public class SchematicPreviewWidget extends WidgetBase {

    private final Renderer renderer = new Renderer(mc);
    private final Runnable tickAction = this::tick;
    private final List<AbstractWidget> buttons;
    private final Vector3f rotOrigin = new Vector3f();
    private final PreviewsCache cache;
    private final boolean nonStatic;
    private Path schematicFile;
    private LitematicaSchematic lastSchematic;
    private RenderTarget framebuffer;
    private boolean mouseDragging;
    private int lastMouseX;
    private int lastMouseY;
    private boolean fullscreen;
    private OnOffButton lastHoveredButton;
    private boolean freecam;
    private float distance;
    private float yRot;
    private float xRot;
    // 层级过滤（「同步投影渲染层」）：非 null 时只渲染原理图对应层级（切面自动可见），
    // 界面存续期间跟随渲染层规则变化自动重建
    private static final long LAYER_FILTER_DEBOUNCE_MS = 1000;
    // 按钮尺寸与图标纹理尺寸一致（22px）：绘制与点击判定均为 22x22
    private static final int BUTTON_SIZE = 22;
    @Nullable
    private final OnOffButton fullscreenButton;
    @Nullable
    private LayerFilter layerFilter;
    @Nullable
    private String lastAppliedLayerSignature;
    @Nullable
    private String pendingLayerSignature;
    private long pendingLayerSignatureTime;
    private boolean disposed;

    // ---- 全屏预览：方块悬停高亮、点击查看详情、角点选区与渲染层规则 ----
    @Nullable
    private BlockPos hoveredBlock;
    @Nullable
    private BlockPos selectedBlock;
    @Nullable
    private BlockPos leftPressBlock;
    private boolean leftDragged;
    private boolean leftPressed;
    private boolean hasHoverState;
    private int lastHoverMouseX, lastHoverMouseY;
    private double lastHoverCamX, lastHoverCamY, lastHoverCamZ;
    private float lastHoverPitch, lastHoverYaw;
    @Nullable
    private BlockPos outlineCachePos1, outlineCachePos2;
    @Nullable
    private java.util.List<AABB> outlineCacheBoxes1, outlineCacheBoxes2;
    private Object outlineCacheSchematic;
    @Nullable
    private BlockPos selectionCorner1, selectionCorner2;
    private boolean selectionHotkey1Held, selectionHotkey2Held;
    @Nullable
    private OnOffButton selectionButton;
    private boolean selectionUiVisible = true;
    @Nullable
    private OnOffButton layerButton;
    private boolean localSchematic;
    private boolean layerPanelVisible;
    private static final LayerMode[] LAYER_MODE_ORDER = {
            LayerMode.ALL, LayerMode.SINGLE_LAYER, LayerMode.LAYER_RANGE,
            LayerMode.ALL_BELOW, LayerMode.ALL_ABOVE
    };
    private LayerMode localLayerMode = LayerMode.ALL;
    private Direction.Axis localLayerAxis = Direction.Axis.Y;
    private int localLayerSingle;
    private int localLayerAbove;
    private int localLayerBelow;
    private int localLayerRangeMin;
    private int localLayerRangeMax;
    /** 坐标轴显示开关（所有预览实例共享，由左上角按钮切换） */
    public static boolean axesVisible;
    @Nullable
    private OnOffButton axesButton;
    /** 紧凑预览模式：只渲染原理图本身，不绘制按钮和方块信息面板（用于方块配置页内嵌） */
    private boolean compactPreview;

    public SchematicPreviewWidget(PreviewsCache cache, boolean nonStatic, @Nullable LayerFilter layerFilter) {
        super(0, 0, 0, 0);
        this.cache = cache;
        this.nonStatic = nonStatic;
        this.layerFilter = layerFilter;
        this.lastAppliedLayerSignature = LitematicaBridge.getRenderLayerStateSignature();
        buttons = new java.util.ArrayList<>();
        if (nonStatic) {
            buttons.add(new OnOffButton(
                    BUTTON_SIZE,
                    BUTTON_SIZE,
                    Component.translatable("litematlist.preview.fullscreen"),
                    this::toggleFullscreen,
                    PreviewManager.sprite("fullscreen_on"),
                    PreviewManager.sprite("fullscreen_on_focused"),
                    PreviewManager.sprite("fullscreen_off"),
                    PreviewManager.sprite("fullscreen_off_focused")
            ));
            buttons.add(new OnOffButton(
                    BUTTON_SIZE,
                    BUTTON_SIZE,
                    Component.translatable("litematlist.preview.freecam"),
                    this::toggleFreecam,
                    PreviewManager.sprite("freecam_on"),
                    PreviewManager.sprite("freecam_on_focused"),
                    PreviewManager.sprite("freecam_off"),
                    PreviewManager.sprite("freecam_off_focused")
            ));
            selectionButton = new OnOffButton(
                    BUTTON_SIZE,
                    BUTTON_SIZE,
                    Component.translatable("litematlist.preview.region"),
                    this::toggleSelectionUi,
                    PreviewManager.sprite("3d_region_off"),
                    PreviewManager.sprite("3d_region_off"),
                    PreviewManager.sprite("3d_region_on"),
                    PreviewManager.sprite("3d_region_on")
            );
            selectionButton.setOn(selectionUiVisible);
            buttons.add(selectionButton);
            layerButton = new OnOffButton(
                    BUTTON_SIZE,
                    BUTTON_SIZE,
                    Component.translatable("litematlist.preview.layers"),
                    this::toggleLayerPanel,
                    PreviewManager.sprite("floor_off"),
                    PreviewManager.sprite("floor_off"),
                    PreviewManager.sprite("floor_on"),
                    PreviewManager.sprite("floor_on")
            );
            layerButton.setOn(layerPanelVisible);
            buttons.add(layerButton);
            axesButton = new OnOffButton(
                    BUTTON_SIZE,
                    BUTTON_SIZE,
                    Component.translatable("litematlist.preview.axes"),
                    value -> axesVisible = value,
                    // OnOffButton 的前两个纹理用于关闭状态、后两个用于开启状态
                    PreviewManager.sprite("xyz_off"),
                    PreviewManager.sprite("xyz_off"),
                    PreviewManager.sprite("xyz_on"),
                    PreviewManager.sprite("xyz_on")
            );
            axesButton.setOn(axesVisible);
            buttons.add(axesButton);
        }
        fullscreenButton = nonStatic ? (OnOffButton) buttons.get(0) : null;
    }

    public void setSchematic(Path schematicFile) {
        this.schematicFile = schematicFile;
    }

    /** 紧凑预览模式：只渲染原理图本身，不绘制按钮和方块信息面板（用于方块配置页内嵌） */
    public void setCompactPreview(boolean compact) {
        this.compactPreview = compact;
    }

    public boolean compactMouseClicked(MouseButtonEvent click, boolean doubleClick) {
        return onMouseClickedImpl(click, doubleClick);
    }

    public void compactMouseReleased(MouseButtonEvent click) {
        onMouseReleasedImpl(click);
    }

    public boolean compactMouseScrolled(double x, double y, double horizontal, double vertical) {
        return onMouseScrolledImpl(x, y, horizontal, vertical);
    }

    // ==================== 填充 / 替换工具 ====================

    /** 当前加载的原理图 */
    @Nullable
    public LitematicaSchematic getLoadedSchematic() {
        return this.lastSchematic;
    }

    /** 当前原理图文件路径 */
    @Nullable
    public Path getSchematicFilePath() {
        return this.schematicFile;
    }

    /** 当前准星/鼠标悬停的方块状态（供填充工具中键选取） */
    @Nullable
    public BlockState getHoveredBlockState() {
        if (this.hoveredBlock == null || this.renderer.renderer == null) {
            return null;
        }
        return this.renderer.renderer.getHoverBlockState(this.hoveredBlock);
    }

    /** 判断某种坐标解释（2=区域局部，0=文件，1=渲染）是否与任一区域相交 */
    private boolean hasIntersection(int minX, int minY, int minZ, int maxX, int maxY, int maxZ,
                                    int mode, int originX, int originY, int originZ) {
        for (Map.Entry<String, BlockPos> entry : this.lastSchematic.getAreaPositions().entrySet()) {
            BlockPos areaPos = entry.getValue();
            BlockPos size = this.lastSchematic.getAreaSize(entry.getKey());
            if (areaPos == null || size == null) {
                continue;
            }
            int sizeX = Math.abs(size.getX());
            int sizeY = Math.abs(size.getY());
            int sizeZ = Math.abs(size.getZ());
            int areaMinX = areaPos.getX() + (size.getX() < 0 ? size.getX() + 1 : 0);
            int areaMinY = areaPos.getY() + (size.getY() < 0 ? size.getY() + 1 : 0);
            int areaMinZ = areaPos.getZ() + (size.getZ() < 0 ? size.getZ() + 1 : 0);
            int startX;
            int startY;
            int startZ;
            int endX;
            int endY;
            int endZ;
            if (mode == 2) {
                startX = Math.max(0, minX);
                startY = Math.max(0, minY);
                startZ = Math.max(0, minZ);
                endX = Math.min(sizeX - 1, maxX);
                endY = Math.min(sizeY - 1, maxY);
                endZ = Math.min(sizeZ - 1, maxZ);
            } else {
                int fileMinX = minX + (mode == 1 ? originX : 0);
                int fileMinY = minY + (mode == 1 ? originY : 0);
                int fileMinZ = minZ + (mode == 1 ? originZ : 0);
                int fileMaxX = maxX + (mode == 1 ? originX : 0);
                int fileMaxY = maxY + (mode == 1 ? originY : 0);
                int fileMaxZ = maxZ + (mode == 1 ? originZ : 0);
                startX = Math.max(fileMinX, areaMinX) - areaMinX;
                startY = Math.max(fileMinY, areaMinY) - areaMinY;
                startZ = Math.max(fileMinZ, areaMinZ) - areaMinZ;
                endX = Math.min(fileMaxX, areaMinX + sizeX - 1) - areaMinX;
                endY = Math.min(fileMaxY, areaMinY + sizeY - 1) - areaMinY;
                endZ = Math.min(fileMaxZ, areaMinZ + sizeZ - 1) - areaMinZ;
            }
            if (startX <= endX && startY <= endY && startZ <= endZ) {
                return true;
            }
        }
        return false;
    }

    /** 将选区范围内的方块全部替换为目标方块状态 */
    public boolean fillSelection(BlockState state) {
        BlockPos corner1 = getSelectionCornerFile(1);
        BlockPos corner2 = getSelectionCornerFile(2);
        if (corner1 == null || corner2 == null || this.lastSchematic == null) {
            return false;
        }
        int minX = Math.min(corner1.getX(), corner2.getX());
        int minY = Math.min(corner1.getY(), corner2.getY());
        int minZ = Math.min(corner1.getZ(), corner2.getZ());
        int maxX = Math.max(corner1.getX(), corner2.getX());
        int maxY = Math.max(corner1.getY(), corner2.getY());
        int maxZ = Math.max(corner1.getZ(), corner2.getZ());
        int originX = this.renderer.getAreasOrigin(0);
        int originY = this.renderer.getAreasOrigin(1);
        int originZ = this.renderer.getAreasOrigin(2);

        // 角点坐标按 .litematic 内部局部坐标处理：优先直接作为区域局部坐标，
        // 其次再尝试文件坐标/渲染坐标解释；先做范围预判，跳过与所有区域都不相交的解释
        int changed = 0;
        for (int mode : new int[]{2, 0, 1}) {
            if (!hasIntersection(minX, minY, minZ, maxX, maxY, maxZ, mode,
                    originX, originY, originZ)) {
                continue;
            }
            changed = fillPass(minX, minY, minZ, maxX, maxY, maxZ, state, mode,
                    originX, originY, originZ);
            if (changed > 0) {
                break;
            }
        }
        if (changed > 0) {
            // 重建网格，让填充结果立即出现在预览中
            this.renderer.rebuild(this.lastSchematic, effectiveLayerFilter());
        }
        com.litematlist.LitematListMod.LOGGER.info("[FillTool] fillSelection 实际修改方块数={}", changed);
        return changed > 0;
    }

    /**
     * 执行一次填充尝试。
     * mode 0：角点视为文件坐标；mode 1：角点视为渲染坐标（加 areasOrigin）；
     * mode 2：角点直接视为区域局部坐标。
     */
    private int fillPass(int minX, int minY, int minZ, int maxX, int maxY, int maxZ,
                         BlockState state, int mode, int originX, int originY, int originZ) {
        int changed = 0;
        for (Map.Entry<String, BlockPos> entry : this.lastSchematic.getAreaPositions().entrySet()) {
            String area = entry.getKey();
            BlockPos areaPos = entry.getValue();
            BlockPos size = this.lastSchematic.getAreaSize(area);
            fi.dy.masa.litematica.schematic.container.LitematicaBlockStateContainer container =
                    this.lastSchematic.getSubRegionContainer(area);
            if (areaPos == null || size == null || container == null) {
                continue;
            }
            int sizeX = Math.abs(size.getX());
            int sizeY = Math.abs(size.getY());
            int sizeZ = Math.abs(size.getZ());
            int areaMinX = areaPos.getX() + (size.getX() < 0 ? size.getX() + 1 : 0);
            int areaMinY = areaPos.getY() + (size.getY() < 0 ? size.getY() + 1 : 0);
            int areaMinZ = areaPos.getZ() + (size.getZ() < 0 ? size.getZ() + 1 : 0);
            int startX;
            int startY;
            int startZ;
            int endX;
            int endY;
            int endZ;
            if (mode == 2) {
                startX = Math.max(0, minX);
                startY = Math.max(0, minY);
                startZ = Math.max(0, minZ);
                endX = Math.min(sizeX - 1, maxX);
                endY = Math.min(sizeY - 1, maxY);
                endZ = Math.min(sizeZ - 1, maxZ);
            } else {
                int fileMinX = minX + (mode == 1 ? originX : 0);
                int fileMinY = minY + (mode == 1 ? originY : 0);
                int fileMinZ = minZ + (mode == 1 ? originZ : 0);
                int fileMaxX = maxX + (mode == 1 ? originX : 0);
                int fileMaxY = maxY + (mode == 1 ? originY : 0);
                int fileMaxZ = maxZ + (mode == 1 ? originZ : 0);
                startX = Math.max(fileMinX, areaMinX) - areaMinX;
                startY = Math.max(fileMinY, areaMinY) - areaMinY;
                startZ = Math.max(fileMinZ, areaMinZ) - areaMinZ;
                endX = Math.min(fileMaxX, areaMinX + sizeX - 1) - areaMinX;
                endY = Math.min(fileMaxY, areaMinY + sizeY - 1) - areaMinY;
                endZ = Math.min(fileMaxZ, areaMinZ + sizeZ - 1) - areaMinZ;
            }
            if (startX > endX || startY > endY || startZ > endZ) {
                continue;
            }
            Map<BlockPos, ?> tileEntities = this.lastSchematic.getBlockEntityMapForRegion(area);
            // 一次性删除选区内的方块实体，避免每个方块都分配 BlockPos
            if (tileEntities != null && !tileEntities.isEmpty()) {
                tileEntities.keySet().removeIf(p -> p.getX() >= startX && p.getX() <= endX
                        && p.getY() >= startY && p.getY() <= endY
                        && p.getZ() >= startZ && p.getZ() <= endZ);
            }
            for (int x = startX; x <= endX; x++) {
                for (int y = startY; y <= endY; y++) {
                    for (int z = startZ; z <= endZ; z++) {
                        container.set(x, y, z, state);
                        changed++;
                    }
                }
            }
        }
        return changed;
    }

    /**
     * 将角点选区内所有匹配 from 的方块替换为 to。
     * precise=true 时要求完整 BlockState（含特殊属性）相等；
     * false 时只匹配方块类型（类似原版 replace 指令）。
     */
    public int replaceBlocks(BlockState from, BlockState to, boolean precise) {
        if (from == null || to == null || this.lastSchematic == null) {
            return 0;
        }
        BlockPos corner1 = getSelectionCornerFile(1);
        BlockPos corner2 = getSelectionCornerFile(2);
        if (corner1 == null || corner2 == null) {
            return 0;
        }
        int minX = Math.min(corner1.getX(), corner2.getX());
        int minY = Math.min(corner1.getY(), corner2.getY());
        int minZ = Math.min(corner1.getZ(), corner2.getZ());
        int maxX = Math.max(corner1.getX(), corner2.getX());
        int maxY = Math.max(corner1.getY(), corner2.getY());
        int maxZ = Math.max(corner1.getZ(), corner2.getZ());
        int originX = this.renderer.getAreasOrigin(0);
        int originY = this.renderer.getAreasOrigin(1);
        int originZ = this.renderer.getAreasOrigin(2);

        // 与填充一致：先做范围预判，只扫描与区域相交的坐标解释
        int changed = 0;
        for (int mode : new int[]{2, 0, 1}) {
            if (!hasIntersection(minX, minY, minZ, maxX, maxY, maxZ, mode,
                    originX, originY, originZ)) {
                continue;
            }
            changed = replacePass(from, to, precise, minX, minY, minZ, maxX, maxY, maxZ, mode,
                    originX, originY, originZ);
            if (changed > 0) {
                break;
            }
        }
        if (changed > 0) {
            this.renderer.rebuild(this.lastSchematic, effectiveLayerFilter());
        }
        com.litematlist.LitematListMod.LOGGER.info(
                "[FillTool] replaceBlocks from={} to={} precise={} changed={}",
                from, to, precise, changed);
        return changed;
    }

    /** 在选区内执行一次替换尝试（mode 含义与 fillPass 相同） */
    private int replacePass(BlockState from, BlockState to, boolean precise,
                            int minX, int minY, int minZ, int maxX, int maxY, int maxZ,
                            int mode, int originX, int originY, int originZ) {
        int changed = 0;
        for (Map.Entry<String, BlockPos> entry : this.lastSchematic.getAreaPositions().entrySet()) {
            String area = entry.getKey();
            BlockPos areaPos = entry.getValue();
            BlockPos size = this.lastSchematic.getAreaSize(area);
            fi.dy.masa.litematica.schematic.container.LitematicaBlockStateContainer container =
                    this.lastSchematic.getSubRegionContainer(area);
            if (areaPos == null || size == null || container == null) {
                continue;
            }
            int sizeX = Math.abs(size.getX());
            int sizeY = Math.abs(size.getY());
            int sizeZ = Math.abs(size.getZ());
            int areaMinX = areaPos.getX() + (size.getX() < 0 ? size.getX() + 1 : 0);
            int areaMinY = areaPos.getY() + (size.getY() < 0 ? size.getY() + 1 : 0);
            int areaMinZ = areaPos.getZ() + (size.getZ() < 0 ? size.getZ() + 1 : 0);
            int startX;
            int startY;
            int startZ;
            int endX;
            int endY;
            int endZ;
            if (mode == 2) {
                startX = Math.max(0, minX);
                startY = Math.max(0, minY);
                startZ = Math.max(0, minZ);
                endX = Math.min(sizeX - 1, maxX);
                endY = Math.min(sizeY - 1, maxY);
                endZ = Math.min(sizeZ - 1, maxZ);
            } else {
                int fileMinX = minX + (mode == 1 ? originX : 0);
                int fileMinY = minY + (mode == 1 ? originY : 0);
                int fileMinZ = minZ + (mode == 1 ? originZ : 0);
                int fileMaxX = maxX + (mode == 1 ? originX : 0);
                int fileMaxY = maxY + (mode == 1 ? originY : 0);
                int fileMaxZ = maxZ + (mode == 1 ? originZ : 0);
                startX = Math.max(fileMinX, areaMinX) - areaMinX;
                startY = Math.max(fileMinY, areaMinY) - areaMinY;
                startZ = Math.max(fileMinZ, areaMinZ) - areaMinZ;
                endX = Math.min(fileMaxX, areaMinX + sizeX - 1) - areaMinX;
                endY = Math.min(fileMaxY, areaMinY + sizeY - 1) - areaMinY;
                endZ = Math.min(fileMaxZ, areaMinZ + sizeZ - 1) - areaMinZ;
            }
            if (startX > endX || startY > endY || startZ > endZ) {
                continue;
            }
            Map<BlockPos, ?> tileEntities = this.lastSchematic.getBlockEntityMapForRegion(area);
            for (int x = startX; x <= endX; x++) {
                for (int y = startY; y <= endY; y++) {
                    for (int z = startZ; z <= endZ; z++) {
                        BlockState current = container.get(x, y, z);
                        if (current == null) {
                            continue;
                        }
                        boolean matches = precise
                                ? current.equals(from)
                                : current.getBlock() == from.getBlock();
                        if (matches) {
                            container.set(x, y, z, to);
                            if (tileEntities != null) {
                                tileEntities.remove(new BlockPos(x, y, z));
                            }
                            changed++;
                        }
                    }
                }
            }
        }
        return changed;
    }

    /** 另存当前（已修改）原理图 */
    public boolean saveSchematicTo(Path file) {
        if (this.lastSchematic == null || file == null || file.getParent() == null) {
            return false;
        }
        return this.lastSchematic.writeToFile(file.getParent(), file.getFileName().toString(), true);
    }

    /** 丢弃内存中的填充修改，下次渲染重新从磁盘读取原文件 */
    public void discardSchematicChanges() {
        if (this.schematicFile != null) {
            this.cache.evict(this.schematicFile);
        }
        this.lastSchematic = null;
    }

    public void renderPreviewAndOverlay(GuiGraphicsExtractor context, int x, int y, int width, int height) {
        PreviewManager.addTickable(tickAction);
        if (x != this.x || y != this.y || width != this.width || height != this.height) {
            setPosition(x, y);
            setWidth(width);
            setHeight(height);
            resized();
        }
        int centerX = x + (width >> 1);
        int centerY = y + ((height - 10) >> 1);
        CompletableFuture<LitematicaSchematic> loadingSchematic = cache.getSchematic(schematicFile);
        if (loadingSchematic.isDone()) {
            LitematicaSchematic schematic;
            if (!loadingSchematic.isCompletedExceptionally() && (schematic = loadingSchematic.join()) != null) {
                int maxVolume = PreviewOptions.PREVIEW_MAX_VOLUME;
                Vec3i size;
                if (nonStatic || maxVolume == 0 || (size = schematic.getTotalSize()).getX() * size.getY() * size.getZ() <= maxVolume) {
                    if (lastSchematic == null || !(lastSchematic == schematic || Objects.equals(lastSchematic.getFile(), schematic.getFile()))) {
                        lastSchematic = schematic;
                        selectionCorner1 = null;
                        selectionCorner2 = null;
                        renderer.newSchematic(schematic, layerFilter);
                        resetCameraPos();
                    } else if (renderer.renderer == null) {
                        // 从方块选择/配置子界面返回时渲染器可能已释放，重建以免空指针
                        renderer.newSchematic(lastSchematic, effectiveLayerFilter());
                    }
                    if (!renderer.isBuildingTerrainOrStart()) {
                        renderPreviewAndOverlay(context, mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
                    } else {
                        context.centeredText(textRenderer, "Building terrain...", centerX, centerY, 0xFFBBBBBB);
                    }
                } else {
                    context.centeredText(textRenderer, "Too big", centerX, centerY, 0xFFBBBBBB);
                }
            } else {
                context.centeredText(textRenderer, "Preview load failed", centerX, centerY, 0xFFFF5555);
            }
        } else {
            context.centeredText(textRenderer, "Loading preview...", centerX, centerY, 0xFFBBBBBB);
        }
    }

    private void resized() {
        int x = this.x + 1;
        int y = this.y + 1;
        for (AbstractWidget button : buttons) {
            button.setPosition(x, y);
            x += button.getWidth() + 2;
        }
    }

    private void renderPreviewAndOverlay(GuiGraphicsExtractor context, float tickDelta) {
        if (fullscreen) {
            context.fill(0, 0, context.guiWidth(), context.guiHeight(), 0xFF000000);
        }
        boolean framebufferUpdated = prepareFramebuffer();
        if (nonStatic || framebufferUpdated || renderer.needsReRender()) {
            RenderSystem.getDevice().createCommandEncoder().clearColorAndDepthTextures(
                    framebuffer.getColorTexture(),
                    GuiRenderer.CLEAR_COLOR,
                    framebuffer.getDepthTexture(),
                    RenderSystem.DEFAULT_DEPTH_CLEAR_VALUE
            );
            renderer.render(framebuffer, tickDelta);
        }
        context.guiRenderState.addGuiElement(new BlitRenderState(
                RenderPipelines.GUI_TEXTURED,
                TextureSetup.singleTexture(framebuffer.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR)),
                new Matrix3x2f(context.pose()),
                x,
                y,
                x + width,
                y + height,
                0.0F,
                1.0F,
                1.0F,
                0.0F,
                0xFFFFFFFF,
                context.scissorStack.peek()
        ));
        updateHoveredBlock();
        renderOverlay(context, tickDelta);
    }

    private boolean prepareFramebuffer() {
        double scale = mc.getWindow().getGuiScale();
        int scaledWidth = (int) (scale * width);
        int scaledHeight = (int) (scale * height);
        if (framebuffer == null) {
            framebuffer = new TextureTarget("SchematicPreview", scaledWidth, scaledHeight, GpuFormat.RGBA8_UNORM, GpuFormat.D32_FLOAT);
            return true;
        }
        if (framebuffer.width != scaledWidth || framebuffer.height != scaledHeight) {
            framebuffer.resize(scaledWidth, scaledHeight);
            return true;
        }
        return false;
    }

    private void renderOverlay(GuiGraphicsExtractor context, float tickDelta) {
        if (this.compactPreview) {
            return;
        }
        int mouseX = getMouseX();
        int mouseY = getMouseY();
        PreviewOverlay26 overlay = new PreviewOverlay26(context);
        OnOffButton hoveredButton = null;
        for (AbstractWidget button : buttons) {
            if (!fullscreen && (button == selectionButton || button == layerButton || button == axesButton)) {
                continue;
            }
            if (button == layerButton && !localSchematic) {
                continue;
            }
            button.extractRenderState(context, mouseX, mouseY, tickDelta);
            if (button.isHovered() && button instanceof OnOffButton onOffButton) {
                hoveredButton = onOffButton;
            }
        }
        lastHoveredButton = hoveredButton;
        // 全屏界面中延后到角点/渲染层面板绘制完成后再画提示，避免提示被面板盖住
        if (hoveredButton != null && !fullscreen) {
            drawButtonTooltip(overlay, hoveredButton.getHoverText().getString(), mouseX, mouseY);
        }
        renderAxes(overlay);
        renderBlockHighlight(overlay);
        renderSelectedBlockInfo(overlay);
    }

    /** 绘制以原理图 0,0,0 为原点、仅沿北侧与西侧边框的红色 X 轴和蓝色 Z 轴 */
    private void renderAxes(PreviewOverlay26 overlay) {
        if (!axesVisible || this.lastSchematic == null || renderer.renderer == null) {
            return;
        }
        Vec3i size = this.lastSchematic.getTotalSize();
        if (size == null || size.getX() <= 0 || size.getZ() <= 0) {
            return;
        }
        PreviewProjection projection = buildProjection();
        // Minecraft 的 +X 为东
        drawAxisLine(overlay, projection, 0.0, 0.0, 0.0, size.getX(), 0.0, 0.0, 0xFFFF3333, "E(X)");
        // Minecraft 的 +Z 为南，蓝色轴标识应为 S(Z)
        drawAxisLine(overlay, projection, 0.0, 0.0, 0.0, 0.0, 0.0, size.getZ(), 0xFF3333FF, "S(Z)");
    }

    private void drawAxisLine(PreviewOverlay26 overlay, PreviewProjection projection,
                              double x0, double y0, double z0,
                              double x1, double y1, double z1, int color, String label) {
        double[] start = projection.project(x0, y0, z0);
        double[] end = projection.project(x1, y1, z1);
        if (start == null || end == null) {
            return;
        }
        overlay.line(start[0], start[1], end[0], end[1], color);
        overlay.line(start[0], start[1] + 1, end[0], end[1] + 1, color);
        double dx = end[0] - start[0];
        double dy = end[1] - start[1];
        double length = Math.sqrt(dx * dx + dy * dy);
        if (length > 1.0E-4) {
            double ux = dx / length;
            double uy = dy / length;
            double arrow = 8.0;
            double angle = Math.toRadians(25.0);
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            double ax = end[0] - arrow * (ux * cos - uy * sin);
            double ay = end[1] - arrow * (uy * cos + ux * sin);
            double bx = end[0] - arrow * (ux * cos + uy * sin);
            double by = end[1] - arrow * (uy * cos - ux * sin);
            overlay.line(end[0], end[1], ax, ay, color);
            overlay.line(end[0], end[1], bx, by, color);
        }
        overlay.text(label, (int) end[0] + 3, (int) end[1] - 10, color, true);
    }

    /**
     * 在全屏界面中于面板绘制完成后再绘制按钮悬停提示，确保提示位于最上层
     */
    public void renderButtonTooltip(GuiGraphicsExtractor context) {
        if (lastHoveredButton == null) {
            return;
        }
        PreviewOverlay26 overlay = new PreviewOverlay26(context);
        drawButtonTooltip(overlay, lastHoveredButton.getHoverText().getString(), getMouseX(), getMouseY());
    }

    private void drawButtonTooltip(PreviewOverlay26 overlay, String text, int mouseX, int mouseY) {
        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int width = overlay.textWidth(text) + 8;
        int x = Math.min(mouseX + 8, screenWidth - width - 2);
        int y = mouseY + 12;
        overlay.fill(x, y, x + width, y + 12, 0xF0000000);
        overlay.fill(x, y, x + width, y + 1, 0xFF55FFFF);
        overlay.text(text, x + 4, y + 3, 0xFFFFFFFF, false);
    }

    private void toggleFullscreen(boolean fullscreen) {
        if (fullscreen) {
            if (this.fullscreen) {
                return; // 已处于全屏界面中，避免再叠加打开一层全屏界面
            }
            mc.gui.setScreen(new GuiSchematicPreviewFullscreen(mc.gui.screen(), this));
        } else {
            Screen screen = mc.gui.screen();
            if (screen != null) {
                screen.onClose();
            }
        }
    }

    public void setFullScreen(boolean fullscreen) {
        this.fullscreen = fullscreen;
        if (fullscreenButton != null) {
            fullscreenButton.setOn(fullscreen);
        }
    }

    private void toggleFreecam(boolean freecam) {
        this.freecam = freecam;
        if (!freecam) {
            resetCameraPos();
        }
    }

    private void resetCameraPos() {
        Vec3i size = lastSchematic.getMetadata().getEnclosingSize();
        rotOrigin.set(size.getX() * 0.5F, size.getY() * 0.3F, size.getZ() * 0.5F);
        yRot = (float) PreviewOptions.PREVIEW_ROTATION_Y;
        xRot = (float) PreviewOptions.PREVIEW_ROTATION_X;
        distance = Mth.sqrt(Mth.lengthSquared(size.getX() * 0.5F, size.getY() * 0.7F, size.getZ() * 0.5F)) * 2.0F;
        updateRendererCameraPos();
        renderer.resetPosition();
    }

    private void updateRendererCameraPos() {
        renderer.setRotation(-xRot, yRot);
        Vector3f offset = getRotationVec(xRot, 180.0F + yRot).mul(-distance);
        renderer.setPos(rotOrigin.x + offset.x, rotOrigin.y + offset.y, rotOrigin.z + offset.z);
    }

    public void tick() {
        if (nonStatic) {
            renderer.tick();
            pollSelectionHotkeys();
            if (mouseDragging) {
                int x = getMouseX();
                int y = getMouseY();
                int deltaX = x - lastMouseX;
                int deltaY = y - lastMouseY;
                if (deltaX != 0 || deltaY != 0) {
                    if (Math.abs(deltaX) > 2 || Math.abs(deltaY) > 2) {
                        leftDragged = true;
                    }
                    mouseDragged(deltaX, deltaY);
                    lastMouseX = x;
                    lastMouseY = y;
                }
            }
            checkLayerFilterChanged();
        }
    }

    /**
     * 跟随「同步投影渲染层」的渲染层规则变化自动重建预览：
     * 签名变化后稳定 1 秒（防抖）才应用，避免玩家切换渲染层时反复重建。
     */
    private void checkLayerFilterChanged() {
        if (lastSchematic == null || schematicFile == null) {
            return;
        }
        if (localSchematic) {
            return;
        }
        String signature = LitematicaBridge.getRenderLayerStateSignature();
        if (Objects.equals(signature, lastAppliedLayerSignature)) {
            pendingLayerSignature = null;
            return;
        }
        long now = System.currentTimeMillis();
        if (Objects.equals(signature, pendingLayerSignature)) {
            if (now - pendingLayerSignatureTime < LAYER_FILTER_DEBOUNCE_MS) {
                return;
            }
            pendingLayerSignature = null;
            lastAppliedLayerSignature = signature;
            layerFilter = LitematicaBridge.computeRenderLayerFilter(schematicFile);
            renderer.newSchematic(lastSchematic, layerFilter);
        } else {
            pendingLayerSignature = signature;
            pendingLayerSignatureTime = now;
        }
    }

    // ---- 全屏预览增强：悬停/详情/容器/角点选区/渲染层规则 ----

    @Nullable
    public BlockPos getSelectionCornerFile(int corner) {
        BlockPos renderPos = corner == 1 ? selectionCorner1 : selectionCorner2;
        if (renderPos == null || renderer.renderer == null) {
            return null;
        }
        return renderer.renderer.toSchematicPos(renderPos);
    }

    public boolean setSelectionCornerFromSchematic(int corner, BlockPos schematicPos) {
        if (renderer.renderer == null) {
            return false;
        }
        setSelectionCorner(corner, renderer.renderer.toRenderPos(schematicPos));
        return true;
    }

    public void setSelectionCorner(int corner, @Nullable BlockPos renderPos) {
        if (corner == 1) {
            selectionCorner1 = renderPos;
        } else {
            selectionCorner2 = renderPos;
        }
    }

    private void toggleSelectionUi(boolean visible) {
        selectionUiVisible = visible;
    }

    public boolean isSelectionUiVisible() {
        return selectionUiVisible;
    }

    public void setLocalSchematic(boolean local) {
        this.localSchematic = local;
    }

    public boolean isLocalSchematic() {
        return localSchematic;
    }

    private void toggleLayerPanel(boolean visible) {
        layerPanelVisible = visible;
    }

    public boolean isLayerPanelVisible() {
        return layerPanelVisible;
    }

    public LayerMode getLocalLayerMode() {
        return localLayerMode;
    }

    public Direction.Axis getLocalLayerAxis() {
        return localLayerAxis;
    }

    public int getLocalLayerAxisSize() {
        if (lastSchematic == null) {
            return 1;
        }
        Vec3i size = lastSchematic.getTotalSize();
        if (size == null) {
            return 1;
        }
        int value = switch (localLayerAxis) {
            case X -> size.getX();
            case Z -> size.getZ();
            default -> size.getY();
        };
        return Math.max(1, value);
    }

    public int getLocalLayerValue(boolean isMax) {
        return switch (localLayerMode) {
            case SINGLE_LAYER -> localLayerSingle;
            case ALL_ABOVE -> localLayerAbove;
            case ALL_BELOW -> localLayerBelow;
            case LAYER_RANGE -> isMax ? localLayerRangeMax : localLayerRangeMin;
            default -> 0;
        };
    }

    public void cycleLocalLayerMode(boolean forward) {
        int index = 0;
        for (int i = 0; i < LAYER_MODE_ORDER.length; i++) {
            if (LAYER_MODE_ORDER[i] == localLayerMode) {
                index = i;
                break;
            }
        }
        int next = forward
                ? (index + 1) % LAYER_MODE_ORDER.length
                : (index + LAYER_MODE_ORDER.length - 1) % LAYER_MODE_ORDER.length;
        localLayerMode = LAYER_MODE_ORDER[next];
        clampLocalLayerValues();
        applyLocalLayerFilter();
    }

    public void cycleLocalLayerAxis(boolean forward) {
        Direction.Axis[] axes = Direction.Axis.values();
        int next = forward
                ? (localLayerAxis.ordinal() + 1) % axes.length
                : (localLayerAxis.ordinal() + axes.length - 1) % axes.length;
        localLayerAxis = axes[next];
        clampLocalLayerValues();
        applyLocalLayerFilter();
    }

    public boolean setLocalLayerValue(boolean isMax, int value) {
        if (value < 0 || value >= getLocalLayerAxisSize()) {
            return false;
        }
        switch (localLayerMode) {
            case SINGLE_LAYER -> localLayerSingle = value;
            case ALL_BELOW -> localLayerBelow = value;
            case ALL_ABOVE -> localLayerAbove = value;
            case LAYER_RANGE -> {
                if (isMax) {
                    localLayerRangeMax = Math.max(value, localLayerRangeMin);
                } else {
                    localLayerRangeMin = Math.min(value, localLayerRangeMax);
                }
            }
            default -> {
                return false;
            }
        }
        applyLocalLayerFilter();
        return true;
    }

    public void adjustLocalLayerValue(boolean isMax, int delta) {
        setLocalLayerValue(isMax, getLocalLayerValue(isMax) + delta);
    }

    private void clampLocalLayerValues() {
        int max = getLocalLayerAxisSize() - 1;
        localLayerSingle = Mth.clamp(localLayerSingle, 0, max);
        localLayerAbove = Mth.clamp(localLayerAbove, 0, max);
        localLayerBelow = Mth.clamp(localLayerBelow, 0, max);
        localLayerRangeMin = Mth.clamp(localLayerRangeMin, 0, max);
        localLayerRangeMax = Mth.clamp(localLayerRangeMax, 0, max);
        if (localLayerRangeMin > localLayerRangeMax) {
            int temp = localLayerRangeMin;
            localLayerRangeMin = localLayerRangeMax;
            localLayerRangeMax = temp;
        }
    }

    @Nullable
    private LayerFilter effectiveLayerFilter() {
        if (localSchematic) {
            return buildLocalLayerFilter();
        }
        return layerFilter;
    }

    private void applyLocalLayerFilter() {
        if (!localSchematic || lastSchematic == null || renderer.renderer == null) {
            return;
        }
        renderer.newSchematic(lastSchematic, buildLocalLayerFilter());
    }

    @Nullable
    private LayerFilter buildLocalLayerFilter() {
        if (localLayerMode == LayerMode.ALL) {
            return null;
        }
        int axis = localLayerAxis.ordinal();
        int origin = renderer.renderer.getAreasOrigin(axis);
        int min;
        int max;
        switch (localLayerMode) {
            case SINGLE_LAYER -> min = max = localLayerSingle + origin;
            case LAYER_RANGE -> {
                min = localLayerRangeMin + origin;
                max = localLayerRangeMax + origin;
            }
            case ALL_BELOW -> {
                min = Integer.MIN_VALUE;
                max = localLayerBelow + origin;
            }
            case ALL_ABOVE -> {
                min = localLayerAbove + origin;
                max = Integer.MAX_VALUE;
            }
            default -> {
                return null;
            }
        }
        return new LayerFilter(axis, min, max);
    }

    private void pollSelectionHotkeys() {
        if (!fullscreen) {
            selectionHotkey1Held = false;
            selectionHotkey2Held = false;
            return;
        }
        boolean held1 = isHotkeyHeld(Hotkeys.PREVIEW_CORNER_1);
        if (held1 && !selectionHotkey1Held) {
            applySelectionCornerFromCurrentBlock(1);
        }
        selectionHotkey1Held = held1;
        boolean held2 = isHotkeyHeld(Hotkeys.PREVIEW_CORNER_2);
        if (held2 && !selectionHotkey2Held) {
            applySelectionCornerFromCurrentBlock(2);
        }
        selectionHotkey2Held = held2;
    }

    public boolean isHotkeyHeld(fi.dy.masa.malilib.config.options.ConfigHotkey hotkey) {
        java.util.List<Integer> keys = hotkey.getKeybind().getKeys();
        if (keys.isEmpty()) {
            return false;
        }
        for (int key : keys) {
            if (key < 0 || !InputConstants.isKeyDown(key)) {
                return false;
            }
        }
        return true;
    }

    private void applySelectionCornerFromCurrentBlock(int corner) {
        BlockPos target = selectedBlock != null ? selectedBlock : hoveredBlock;
        if (target != null) {
            setSelectionCorner(corner, target);
        }
    }

    private void updateHoveredBlock() {
        if (!fullscreen || renderer.renderer == null || lastSchematic == null
                || renderer.isBuildingTerrainOrStart()) {
            hoveredBlock = null;
            hasHoverState = false;
            return;
        }
        int mouseX = getMouseX();
        int mouseY = getMouseY();
        if (mouseX < this.x || mouseX >= this.x + this.width
                || mouseY < this.y || mouseY >= this.y + this.height) {
            hoveredBlock = null;
            hasHoverState = false;
            return;
        }
        if (hasHoverState && mouseX == lastHoverMouseX && mouseY == lastHoverMouseY
                && lastHoverCamX == renderer.lastRenderX()
                && lastHoverCamY == renderer.lastRenderY()
                && lastHoverCamZ == renderer.lastRenderZ()
                && lastHoverPitch == renderer.lastRenderPitch()
                && lastHoverYaw == renderer.lastRenderYaw()) {
            return;
        }
        hasHoverState = true;
        lastHoverMouseX = mouseX;
        lastHoverMouseY = mouseY;
        lastHoverCamX = renderer.lastRenderX();
        lastHoverCamY = renderer.lastRenderY();
        lastHoverCamZ = renderer.lastRenderZ();
        lastHoverPitch = renderer.lastRenderPitch();
        lastHoverYaw = renderer.lastRenderYaw();

        PreviewProjection projection = buildProjection();
        double ndcX = ((mouseX - this.x) + 0.5) / this.width * 2.0 - 1.0;
        double ndcY = 1.0 - ((mouseY - this.y) + 0.5) / this.height * 2.0;
        double dirX = projection.fx + projection.rx * (ndcX * projection.tanHalf * projection.aspect)
                + projection.ux * (ndcY * projection.tanHalf);
        double dirY = projection.fy + projection.ry * (ndcX * projection.tanHalf * projection.aspect)
                + projection.uy * (ndcY * projection.tanHalf);
        double dirZ = projection.fz + projection.rz * (ndcX * projection.tanHalf * projection.aspect)
                + projection.uz * (ndcY * projection.tanHalf);
        double length = Math.sqrt(dirX * dirX + dirY * dirY + dirZ * dirZ);
        if (length < 1e-6) {
            hoveredBlock = null;
            return;
        }
        dirX /= length;
        dirY /= length;
        dirZ /= length;

        Vec3i size = lastSchematic.getTotalSize();
        if (size == null) {
            hoveredBlock = null;
            return;
        }
        double maxDist = 2048.0;
        double tMin = 0.0;
        double tMax = maxDist;
        double[][] bounds = {{0.0, size.getX()}, {0.0, size.getY()}, {0.0, size.getZ()}};
        double[] origin = {projection.camX, projection.camY, projection.camZ};
        double[] dir = {dirX, dirY, dirZ};
        for (int axis = 0; axis < 3; axis++) {
            if (Math.abs(dir[axis]) < 1e-8) {
                if (origin[axis] < bounds[axis][0] || origin[axis] > bounds[axis][1]) {
                    hoveredBlock = null;
                    return;
                }
            } else {
                double t1 = (bounds[axis][0] - origin[axis]) / dir[axis];
                double t2 = (bounds[axis][1] - origin[axis]) / dir[axis];
                if (t1 > t2) {
                    double temp = t1;
                    t1 = t2;
                    t2 = temp;
                }
                tMin = Math.max(tMin, t1);
                tMax = Math.min(tMax, t2);
                if (tMin > tMax) {
                    hoveredBlock = null;
                    return;
                }
            }
        }

        double t = Math.max(0.0, tMin) + 0.0001;
        int x = (int) Math.floor(projection.camX + dirX * t);
        int y = (int) Math.floor(projection.camY + dirY * t);
        int z = (int) Math.floor(projection.camZ + dirZ * t);
        int stepX = dirX >= 0 ? 1 : -1;
        int stepY = dirY >= 0 ? 1 : -1;
        int stepZ = dirZ >= 0 ? 1 : -1;
        double tDeltaX = Math.abs(1.0 / dirX);
        double tDeltaY = Math.abs(1.0 / dirY);
        double tDeltaZ = Math.abs(1.0 / dirZ);
        double tMaxX = dirX == 0 ? Double.MAX_VALUE : ((stepX > 0 ? x + 1 : x) - projection.camX) / dirX;
        double tMaxY = dirY == 0 ? Double.MAX_VALUE : ((stepY > 0 ? y + 1 : y) - projection.camY) / dirY;
        double tMaxZ = dirZ == 0 ? Double.MAX_VALUE : ((stepZ > 0 ? z + 1 : z) - projection.camZ) / dirZ;
        while (tMaxX < t) tMaxX += tDeltaX;
        while (tMaxY < t) tMaxY += tDeltaY;
        while (tMaxZ < t) tMaxZ += tDeltaZ;

        BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 4096 && t <= tMax; i++) {
            mutable.set(x, y, z);
            var state = renderer.renderer.getHoverBlockState(mutable);
            if (state != null && !state.isAir()
                    && (state.getRenderShape() != net.minecraft.world.level.block.RenderShape.INVISIBLE
                    || !state.getFluidState().isEmpty())) {
                var shape = renderer.renderer.getHoverOutline(mutable);
                if (shape != null && !shape.isEmpty()) {
                    for (AABB box : shape.toAabbs()) {
                        double hit = intersectBox(
                                projection.camX, projection.camY, projection.camZ, dirX, dirY, dirZ,
                                x + box.minX, y + box.minY, z + box.minZ,
                                x + box.maxX, y + box.maxY, z + box.maxZ);
                        if (hit >= t - 0.001) {
                            hoveredBlock = mutable.immutable();
                            return;
                        }
                    }
                } else if (!state.getFluidState().isEmpty()) {
                    hoveredBlock = mutable.immutable();
                    return;
                }
            }
            if (tMaxX < tMaxY && tMaxX < tMaxZ) {
                x += stepX;
                t = tMaxX;
                tMaxX += tDeltaX;
            } else if (tMaxY < tMaxZ) {
                y += stepY;
                t = tMaxY;
                tMaxY += tDeltaY;
            } else {
                z += stepZ;
                t = tMaxZ;
                tMaxZ += tDeltaZ;
            }
        }
        hoveredBlock = null;
    }

    private static double intersectBox(double ox, double oy, double oz,
                                       double dx, double dy, double dz,
                                       double minX, double minY, double minZ,
                                       double maxX, double maxY, double maxZ) {
        double tMin = 0.0;
        double tMax = Double.MAX_VALUE;
        double[][] origin = {{ox, dx, minX, maxX}, {oy, dy, minY, maxY}, {oz, dz, minZ, maxZ}};
        for (double[] axis : origin) {
            if (Math.abs(axis[1]) < 1e-8) {
                if (axis[0] < axis[2] || axis[0] > axis[3]) {
                    return -1.0;
                }
            } else {
                double t1 = (axis[2] - axis[0]) / axis[1];
                double t2 = (axis[3] - axis[0]) / axis[1];
                if (t1 > t2) {
                    double temp = t1;
                    t1 = t2;
                    t2 = temp;
                }
                tMin = Math.max(tMin, t1);
                tMax = Math.min(tMax, t2);
                if (tMin > tMax) {
                    return -1.0;
                }
            }
        }
        return tMin;
    }

    private PreviewProjection buildProjection() {
        PreviewProjection projection = new PreviewProjection();
        projection.camX = renderer.lastRenderX();
        projection.camY = renderer.lastRenderY();
        projection.camZ = renderer.lastRenderZ();
        double pitchRad = Math.toRadians(renderer.lastRenderPitch());
        double yawRad = Math.toRadians(renderer.lastRenderYaw());
        double sinPitch = Math.sin(pitchRad);
        double cosPitch = Math.cos(pitchRad);
        double sinYaw = Math.sin(yawRad);
        double cosYaw = Math.cos(yawRad);
        projection.fx = -cosPitch * sinYaw;
        projection.fy = sinPitch;
        projection.fz = -cosPitch * cosYaw;
        projection.rx = cosYaw;
        projection.ry = 0.0;
        projection.rz = -sinYaw;
        projection.ux = sinPitch * sinYaw;
        projection.uy = cosPitch;
        projection.uz = sinPitch * cosYaw;
        projection.tanHalf = Math.tan(Math.toRadians(PreviewOptions.PREVIEW_FOV * 0.5));
        projection.aspect = this.width / (double) this.height;
        projection.centerX = this.x + this.width * 0.5;
        projection.centerY = this.y + this.height * 0.5;
        projection.halfW = this.width * 0.5;
        projection.halfH = this.height * 0.5;
        return projection;
    }

    private void renderBlockHighlight(PreviewOverlay26 overlay) {
        if (!fullscreen || renderer.renderer == null) {
            return;
        }
        PreviewProjection projection = buildProjection();
        renderSelectionFill(overlay, projection);
        if (selectedBlock != null) {
            drawBlockOutline(overlay, selectedBlock, 0xFFFFFF00, projection);
        }
        if (hoveredBlock != null && !hoveredBlock.equals(selectedBlock)) {
            drawBlockOutline(overlay, hoveredBlock, 0xFFFFFFFF, projection);
        }
        drawCornerOutline(overlay, selectionCorner1, 0xFFFF3333, projection);
        drawCornerOutline(overlay, selectionCorner2, 0xFF3333FF, projection);
    }

    private void drawCornerOutline(PreviewOverlay26 overlay, @Nullable BlockPos pos, int color,
                                   PreviewProjection projection) {
        if (pos == null) {
            return;
        }
        drawBoxOutline(overlay, pos.getX(), pos.getY(), pos.getZ(),
                pos.getX() + 1.0, pos.getY() + 1.0, pos.getZ() + 1.0, color, projection);
    }

    private void drawBlockOutline(PreviewOverlay26 overlay, BlockPos pos, int color,
                                  PreviewProjection projection) {
        java.util.List<AABB> boxes = getCachedOutlineBoxes(pos);
        if (boxes.isEmpty()) {
            drawBoxOutline(overlay, pos.getX(), pos.getY(), pos.getZ(),
                    pos.getX() + 1.0, pos.getY() + 1.0, pos.getZ() + 1.0, color, projection);
            return;
        }
        for (AABB box : boxes) {
            drawBoxOutline(overlay,
                    pos.getX() + box.minX, pos.getY() + box.minY, pos.getZ() + box.minZ,
                    pos.getX() + box.maxX, pos.getY() + box.maxY, pos.getZ() + box.maxZ,
                    color, projection);
        }
    }

    private java.util.List<AABB> getCachedOutlineBoxes(BlockPos pos) {
        if (outlineCacheSchematic != lastSchematic) {
            outlineCacheSchematic = lastSchematic;
            outlineCachePos1 = null;
            outlineCachePos2 = null;
            outlineCacheBoxes1 = null;
            outlineCacheBoxes2 = null;
        }
        if (pos.equals(outlineCachePos1) && outlineCacheBoxes1 != null) {
            return outlineCacheBoxes1;
        }
        if (pos.equals(outlineCachePos2) && outlineCacheBoxes2 != null) {
            return outlineCacheBoxes2;
        }
        var shape = renderer.renderer.getHoverOutline(pos);
        java.util.List<AABB> boxes = shape == null || shape.isEmpty()
                ? java.util.Collections.emptyList() : shape.toAabbs();
        if (outlineCachePos1 == null || outlineCachePos1.equals(pos)) {
            outlineCachePos1 = pos;
            outlineCacheBoxes1 = boxes;
        } else {
            outlineCachePos2 = pos;
            outlineCacheBoxes2 = boxes;
        }
        return boxes;
    }

    private void drawBoxOutline(PreviewOverlay26 overlay, double x0, double y0, double z0,
                                double x1, double y1, double z1, int color,
                                PreviewProjection projection) {
        x0 -= 0.002;
        y0 -= 0.002;
        z0 -= 0.002;
        x1 += 0.002;
        y1 += 0.002;
        z1 += 0.002;
        double[][] corners = {
                {x0, y0, z0}, {x1, y0, z0}, {x0, y1, z0}, {x1, y1, z0},
                {x0, y0, z1}, {x1, y0, z1}, {x0, y1, z1}, {x1, y1, z1}
        };
        int[][] edges = {
                {0, 1}, {1, 3}, {3, 2}, {2, 0},
                {4, 5}, {5, 7}, {7, 6}, {6, 4},
                {0, 4}, {1, 5}, {2, 6}, {3, 7}
        };
        double[][] projected = new double[corners.length][];
        for (int i = 0; i < corners.length; i++) {
            projected[i] = projection.project(corners[i][0], corners[i][1], corners[i][2]);
        }
        for (int[] edge : edges) {
            double[] p1 = projected[edge[0]];
            double[] p2 = projected[edge[1]];
            if (p1 == null || p2 == null) continue;
            overlay.line(p1[0], p1[1], p2[0], p2[1], color);
        }
    }

    private void renderSelectionFill(PreviewOverlay26 overlay, PreviewProjection projection) {
        if (selectionCorner1 == null || selectionCorner2 == null) {
            return;
        }
        double x0 = Math.min(selectionCorner1.getX(), selectionCorner2.getX());
        double y0 = Math.min(selectionCorner1.getY(), selectionCorner2.getY());
        double z0 = Math.min(selectionCorner1.getZ(), selectionCorner2.getZ());
        double x1 = Math.max(selectionCorner1.getX(), selectionCorner2.getX()) + 1.0;
        double y1 = Math.max(selectionCorner1.getY(), selectionCorner2.getY()) + 1.0;
        double z1 = Math.max(selectionCorner1.getZ(), selectionCorner2.getZ()) + 1.0;
        int color = 0x33FFFFFF;
        boolean inside = projection.camX > x0 && projection.camX < x1
                && projection.camY > y0 && projection.camY < y1
                && projection.camZ > z0 && projection.camZ < z1;
        if (inside || projection.camX < x0) {
            addSelectionQuad(overlay, projection, color,
                    new double[]{x0, y0, z0}, new double[]{x0, y0, z1},
                    new double[]{x0, y1, z1}, new double[]{x0, y1, z0});
        }
        if (inside || projection.camX > x1) {
            addSelectionQuad(overlay, projection, color,
                    new double[]{x1, y0, z1}, new double[]{x1, y0, z0},
                    new double[]{x1, y1, z0}, new double[]{x1, y1, z1});
        }
        if (inside || projection.camY < y0) {
            addSelectionQuad(overlay, projection, color,
                    new double[]{x0, y0, z1}, new double[]{x1, y0, z1},
                    new double[]{x1, y0, z0}, new double[]{x0, y0, z0});
        }
        if (inside || projection.camY > y1) {
            addSelectionQuad(overlay, projection, color,
                    new double[]{x0, y1, z0}, new double[]{x1, y1, z0},
                    new double[]{x1, y1, z1}, new double[]{x0, y1, z1});
        }
        if (inside || projection.camZ < z0) {
            addSelectionQuad(overlay, projection, color,
                    new double[]{x1, y0, z0}, new double[]{x1, y1, z0},
                    new double[]{x0, y1, z0}, new double[]{x0, y0, z0});
        }
        if (inside || projection.camZ > z1) {
            addSelectionQuad(overlay, projection, color,
                    new double[]{x0, y0, z1}, new double[]{x0, y1, z1},
                    new double[]{x1, y1, z1}, new double[]{x1, y0, z1});
        }
    }

    private void addSelectionQuad(PreviewOverlay26 overlay, PreviewProjection projection, int color,
                                  double[]... corners) {
        float[] xs = new float[4];
        float[] ys = new float[4];
        for (int i = 0; i < 4; i++) {
            double[] screen = projection.project(corners[i][0], corners[i][1], corners[i][2]);
            if (screen == null) {
                return;
            }
            xs[i] = (float) screen[0];
            ys[i] = (float) screen[1];
        }
        overlay.quad(xs, ys, color);
    }

    private void renderSelectedBlockInfo(PreviewOverlay26 overlay) {
        if (!fullscreen || selectedBlock == null || renderer.renderer == null) {
            return;
        }
        var state = renderer.renderer.getHoverBlockState(selectedBlock);
        BlockPos filePos = renderer.renderer.toSchematicPos(selectedBlock);
        String stateText = state.toString();
        int maxTextWidth = Math.max(80, this.width - 40);
        if (mc.font.width(stateText) > maxTextWidth) {
            stateText = mc.font.plainSubstrByWidth(stateText, maxTextWidth - 10) + "...";
        }
        String blockId = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        String[] lines = {
                net.minecraft.client.resources.language.I18n.get(
                        "litematlist.preview.block_info.name", state.getBlock().getName().getString()),
                net.minecraft.client.resources.language.I18n.get(
                        "litematlist.preview.block_info.id", blockId),
                net.minecraft.client.resources.language.I18n.get(
                        "litematlist.preview.block_info.pos",
                        filePos.getX(), filePos.getY(), filePos.getZ()),
                net.minecraft.client.resources.language.I18n.get(
                        "litematlist.preview.block_info.state", stateText)
        };
        int lineHeight = 10;
        int panelWidth = 0;
        for (String line : lines) {
            panelWidth = Math.max(panelWidth, mc.font.width(line));
        }
        panelWidth += 12;
        int panelHeight = lines.length * lineHeight + 10;
        int panelX = this.x + 8;
        int panelY = this.y + this.height - panelHeight - 14;
        overlay.fill(panelX, panelY, panelX + panelWidth, panelY + panelHeight, 0xD0000000);
        overlay.fill(panelX, panelY, panelX + panelWidth, panelY + 1, 0xFF55FFFF);
        int textY = panelY + 5;
        for (String line : lines) {
            overlay.text(line, panelX + 6, textY, 0xFFFFFFFF, false);
            textY += lineHeight;
        }
        overlay.text(net.minecraft.client.resources.language.I18n.get("litematlist.preview.block_info.hint"),
                panelX + 6, panelY + panelHeight + 3, 0xFFAAAAAA, false);
        renderSelectedContainer(overlay);
    }

    private void renderSelectedContainer(PreviewOverlay26 overlay) {
        if (!fullscreen || selectedBlock == null || renderer.renderer == null) {
            return;
        }
        if (!com.litematlist.config.Configs.FeatureToggles.CALCULATE_CONTAINER_DATA.getBooleanValue()) {
            return;
        }
        net.minecraft.world.level.block.entity.BlockEntity blockEntity = renderer.renderer.getHoverBlockEntity(selectedBlock);
        if (!(blockEntity instanceof net.minecraft.world.Container inventory)) {
            return;
        }
        int size = inventory.getContainerSize();
        if (size <= 0) {
            return;
        }
        boolean furnaceLike = blockEntity instanceof net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
        int columns;
        int rows;
        if (furnaceLike || size == 9) {
            columns = 3;
            rows = 3;
        } else {
            columns = Math.min(9, size);
            rows = (size + columns - 1) / columns;
        }
        int slotSize = 18;
        int panelWidth = columns * slotSize + 16;
        int panelHeight = rows * slotSize + 30;
        int panelX = this.x + this.width - panelWidth - 8;
        int panelY = this.y + 22;

        overlay.fill(panelX, panelY, panelX + panelWidth, panelY + panelHeight, 0xFFC6C6C6);
        overlay.fill(panelX, panelY, panelX + panelWidth, panelY + 1, 0xFF000000);
        overlay.fill(panelX, panelY + panelHeight - 1, panelX + panelWidth, panelY + panelHeight, 0xFF000000);
        overlay.fill(panelX, panelY, panelX + 1, panelY + panelHeight, 0xFF000000);
        overlay.fill(panelX + panelWidth - 1, panelY, panelX + panelWidth, panelY + panelHeight, 0xFF000000);

        var containerState = renderer.renderer.getHoverBlockState(selectedBlock);
        String title = containerState.getBlock().getName().getString();
        overlay.text(title, panelX + 8, panelY + 6, 0xFF404040, false);
        net.minecraft.world.item.ItemStack iconStack = containerState.getBlock().asItem().getDefaultInstance();
        if (!iconStack.isEmpty()) {
            overlay.item(iconStack, panelX + 8 + mc.font.width(title) + 4, panelY + 2);
        }
        if (furnaceLike) {
            String arrow = "→";
            int arrowX = panelX + 8 + slotSize + (slotSize - mc.font.width(arrow)) / 2;
            int arrowY = panelY + 18 + slotSize + 5;
            overlay.text(arrow, arrowX, arrowY, 0xFF404040, false);
        }
        for (int index = 0; index < size; index++) {
            int column;
            int row;
            if (furnaceLike) {
                if (index == 0) {
                    column = 0;
                    row = 0;
                } else if (index == 1) {
                    column = 0;
                    row = 2;
                } else {
                    column = 2;
                    row = 1;
                }
            } else {
                column = index % columns;
                row = index / columns;
            }
            int slotX = panelX + 8 + column * slotSize;
            int slotY = panelY + 18 + row * slotSize;
            overlay.fill(slotX, slotY, slotX + slotSize, slotY + slotSize, 0xFF373737);
            overlay.fill(slotX + 1, slotY + 1, slotX + slotSize - 1, slotY + slotSize - 1, 0xFF8B8B8B);
            net.minecraft.world.item.ItemStack stack = inventory.getItem(index);
            if (!stack.isEmpty()) {
                // 使用原版物品装饰绘制数量，保证数量位于图标上方
                overlay.itemWithDecorations(stack, slotX + 1, slotY + 1);
            }
        }
    }

    private static final class PreviewProjection {
        double camX, camY, camZ;
        double fx, fy, fz;
        double rx, ry, rz;
        double ux, uy, uz;
        double tanHalf, aspect;
        double centerX, centerY, halfW, halfH;

        @Nullable
        double[] project(double wx, double wy, double wz) {
            double vx = wx - camX;
            double vy = wy - camY;
            double vz = wz - camZ;
            double viewZ = vx * fx + vy * fy + vz * fz;
            if (viewZ <= 0.05) {
                return null;
            }
            double viewX = vx * rx + vy * ry + vz * rz;
            double viewY = vx * ux + vy * uy + vz * uz;
            double ndcX = viewX / (viewZ * tanHalf * aspect);
            double ndcY = viewY / (viewZ * tanHalf);
            return new double[]{centerX + ndcX * halfW, centerY - ndcY * halfH};
        }
    }

    private int getMouseX() {
        return (int) (mc.mouseHandler.xpos() * mc.getWindow().getGuiScaledWidth() / mc.getWindow().getScreenWidth());
    }

    private int getMouseY() {
        return (int) (mc.mouseHandler.ypos() * mc.getWindow().getGuiScaledHeight() / mc.getWindow().getScreenHeight());
    }

    private void mouseDragged(int deltaX, int deltaY) {
        float dX = ((float) deltaX / width) * 180.0F;
        float dY = ((float) deltaY / height) * 180.0F;
        if (freecam) {
            renderer.setRotation(renderer.getPitch() - dY, renderer.getYaw() - dX);
        } else {
            yRot = Mth.wrapDegrees(yRot - dX);
            xRot = Mth.clamp(xRot + dY, -90.0F, 90.0F);
            updateRendererCameraPos();
        }
    }

    @Override
    protected boolean onMouseClickedImpl(MouseButtonEvent click, boolean doubleClick) {
        if (nonStatic) {
            if (!this.compactPreview) {
                for (AbstractWidget button : buttons) {
                    if (!fullscreen && (button == selectionButton || button == layerButton || button == axesButton)) {
                        continue;
                    }
                    if (button == layerButton && !localSchematic) {
                        continue;
                    }
                    if (button.mouseClicked(click, doubleClick)) {
                        return true;
                    }
                }
            }
            boolean ctrlDown = Minecraft.getInstance().hasControlDown();
            if (ctrlDown && hoveredBlock != null
                    && (click.button() == SDLMouse.SDL_BUTTON_LEFT || click.button() == SDLMouse.SDL_BUTTON_RIGHT)) {
                setSelectionCorner(click.button() == SDLMouse.SDL_BUTTON_LEFT ? 1 : 2, hoveredBlock);
                leftPressBlock = null;
                return true;
            }
            if (click.button() == SDLMouse.SDL_BUTTON_LEFT) {
                lastMouseX = (int) click.x();
                lastMouseY = (int) click.y();
                leftPressBlock = hoveredBlock;
                leftDragged = false;
                leftPressed = true;
                mouseDragging = true;
                return true;
            }
        }
        return false;
    }

    @Override
    public void onMouseReleasedImpl(MouseButtonEvent click) {
        if (nonStatic && click.button() == SDLMouse.SDL_BUTTON_LEFT) {
            if (leftPressed && !leftDragged) {
                selectedBlock = leftPressBlock;
            }
            leftPressed = false;
            leftPressBlock = null;
            leftDragged = false;
            mouseDragging = false;
        }
    }

    @Override
    public boolean onMouseScrolledImpl(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (nonStatic) {
            if (verticalAmount != 0.0F) {
                float am = -(float) verticalAmount;
                if (freecam) {
                    am *= 2.0F * (Minecraft.getInstance().hasShiftDown() ? 2.0F : 1.0F) * (Minecraft.getInstance().hasControlDown() ? 2.0F : 1.0F);
                    Vector3f move = getRotationVec(renderer.getPitch(), renderer.getYaw()).mul(am);
                    renderer.setPos(renderer.getX() + move.x, renderer.getY() + move.y, renderer.getZ() + move.z);
                } else {
                    distance = Mth.square(Math.max(0.0F, Mth.sqrt(distance) + am * 0.5F));
                    updateRendererCameraPos();
                }
            }
            return true;
        }
        return false;
    }

    public void removed() {
        if (disposed) {
            return; // 防止界面关闭与缓存清理重复调用导致重复释放
        }
        disposed = true;
        if (framebuffer != null) {
            framebuffer.destroyBuffers();
            framebuffer = null;
        }
        renderer.close();
        PreviewManager.removeTickable(tickAction);
    }

    private static Vector3f getRotationVec(float pitch, float yaw) {
        pitch = pitch * Mth.DEG_TO_RAD;
        yaw = yaw * Mth.DEG_TO_RAD;
        float h = Mth.cos(yaw);
        float i = Mth.sin(yaw);
        float j = Mth.cos(pitch);
        float k = Mth.sin(pitch);
        return new Vector3f(i * j, -k, h * j);
    }

    private static class Renderer {

        private final Minecraft mc;
        private final Quaternionf rotation = new Quaternionf();
        private final Vector3f lastRenderPos = new Vector3f();
        private final Vector3f prevPos = new Vector3f();
        private final Vector3f pos = new Vector3f(0.0F, 2.0F, 100.0F);
        private final Vector2f lastRenderRot = new Vector2f();
        private float lastRenderPitchDeg;
        private float lastRenderYawDeg;
        private final Vector2f prevRot = new Vector2f();
        private final Vector2f rot = new Vector2f();
        private final CameraRenderState cameraRenderState = new CameraRenderState();
        private SchematicPreviewRenderer renderer;
        private int lastChunksBuilt;
        private boolean schematicNew;
        private final Projection projection = new Projection();
        @Nullable
        private ProjectionMatrixBuffer projectionMatrix;
        @Nullable
        private GpuBuffer globalUniform;

        private Renderer(Minecraft mc) {
            this.mc = mc;
        }

        private void tick() {
            resetPosition();
        }

        private void resetPosition() {
            prevPos.set(pos);
            prevRot.set(rot);
        }

        private float getX() {
            return pos.x;
        }

        private float getY() {
            return pos.y;
        }

        private float getZ() {
            return pos.z;
        }

        private float lastRenderX() {
            return lastRenderPos.x;
        }

        private float lastRenderY() {
            return lastRenderPos.y;
        }

        private float lastRenderZ() {
            return lastRenderPos.z;
        }

        private float lastRenderPitch() {
            return lastRenderPitchDeg;
        }

        private float lastRenderYaw() {
            return lastRenderYawDeg;
        }

        private void setPos(float x, float y, float z) {
            pos.set(x, y, z);
        }

        private float getPitch() {
            return rot.x;
        }

        private float getYaw() {
            return rot.y;
        }

        private void setRotation(float pitch, float yaw) {
            rot.set(Mth.clamp(pitch, -90.0F, 90.0F), Mth.wrapDegrees(yaw));
        }

        private void newSchematic(LitematicaSchematic schematic, @Nullable LayerFilter layerFilter) {
            if (renderer == null) {
                renderer = new SchematicPreviewRenderer(mc);
            }
            renderer.setup(schematic, layerFilter);
            schematicNew = true;
        }

        /** 完全重建渲染器和网格（填充修改后使用，确保不沿用旧网格） */
        private void rebuild(LitematicaSchematic schematic, @Nullable LayerFilter layerFilter) {
            if (renderer != null) {
                renderer.close();
            }
            renderer = new SchematicPreviewRenderer(mc);
            renderer.setup(schematic, layerFilter);
            schematicNew = true;
        }

        private int getAreasOrigin(int axis) {
            return renderer == null ? 0 : renderer.getAreasOrigin(axis);
        }

        private boolean isBuildingTerrainOrStart() {
            return renderer.isBuildingTerrain();
        }

        private boolean needsReRender() {
            return schematicNew || !pos.equals(lastRenderPos) || !rot.equals(lastRenderRot) || renderer.getBuiltChunksCount() != lastChunksBuilt;
        }

        private void render(RenderTarget framebuffer, float tickDelta) {
            schematicNew = false;

            if (isBuildingTerrainOrStart()) {
                return;
            }

            lastChunksBuilt = renderer.getBuiltChunksCount();
            lastRenderRot.set(Mth.lerp(tickDelta, prevRot.x, rot.x), Mth.rotLerp(tickDelta, prevRot.y, rot.y));
            lastRenderPitchDeg = lastRenderRot.x;
            lastRenderYawDeg = lastRenderRot.y;
            lastRenderPos.set(
                    Mth.lerp(tickDelta, prevPos.x, pos.x),
                    Mth.lerp(tickDelta, prevPos.y, pos.y),
                    Mth.lerp(tickDelta, prevPos.z, pos.z)
            );

            Matrix4fStack modelViewStack = RenderSystem.getModelViewStack();
            modelViewStack.pushMatrix();
            modelViewStack.set(new Matrix4f().rotation(rotation.rotationYXZ(
                    lastRenderRot.y * Mth.DEG_TO_RAD,
                    lastRenderRot.x * Mth.DEG_TO_RAD,
                    0.0F
            ).conjugate()));
            RenderSystem.backupProjectionMatrix();
            if (projectionMatrix == null) {
                projectionMatrix = new ProjectionMatrixBuffer("SchematicPreview");
            }
            projection.setupPerspective(
                    0.05F,
                    4096.0F,
                    (float) PreviewOptions.PREVIEW_FOV,
                    framebuffer.width,
                    framebuffer.height
            );
            RenderSystem.setProjectionMatrix(projectionMatrix.getBuffer(projection), ProjectionType.PERSPECTIVE);
            GpuBuffer previousGlobalUniform = RenderSystem.getGlobalSettingsUniform();
            if (globalUniform == null) {
                globalUniform = RenderSystem.getDevice().createBuffer(() -> "SchematicPreview Global Settings UBO", 136, GlobalSettingsUniform.UBO_SIZE);
            }
            try (MemoryStack memoryStack = MemoryStack.stackPush()) {
                int floorX = Mth.floor(lastRenderPos.x);
                int floorY = Mth.floor(lastRenderPos.y);
                int floorZ = Mth.floor(lastRenderPos.z);
                ByteBuffer byteBuffer = Std140Builder.onStack(memoryStack, GlobalSettingsUniform.UBO_SIZE)
                        .putIVec3(floorX, floorY, floorZ)
                        .putFloat(1.0F)
                        .putVec3(floorX - lastRenderPos.x, floorY - lastRenderPos.y, floorZ - lastRenderPos.z)
                        .putFloat(0.0F)
                        .putVec2(Minecraft.getInstance().getWindow().getWidth(), Minecraft.getInstance().getWindow().getHeight())
                        .putInt(0)
                        .putInt(0)
                        .get();
                RenderSystem.getDevice().createCommandEncoder().writeToBuffer(globalUniform.slice(), byteBuffer);
            }
            RenderSystem.setGlobalSettingsUniform(globalUniform);

            // Draw layers
            cameraRenderState.initialized = true;
            cameraRenderState.orientation = rotation;
            cameraRenderState.pos = new Vec3(lastRenderPos.x, lastRenderPos.y, lastRenderPos.z);
            cameraRenderState.blockPos = BlockPos.containing(cameraRenderState.pos);
            mc.gameRenderer.lighting().setupFor(Lighting.Entry.LEVEL);
            renderer.prepareRender(cameraRenderState, framebuffer);
            renderer.renderBlocks();
            if (PreviewOptions.RENDER_TILE) {
                renderer.renderBlockEntities(new PoseStack(), tickDelta);
            }

            RenderSystem.setGlobalSettingsUniform(previousGlobalUniform);
            RenderSystem.restoreProjectionMatrix();
            modelViewStack.popMatrix();
        }

        private void close() {
            if (renderer != null) {
                renderer.close();
                renderer = null;
            }
            if (projectionMatrix != null) {
                projectionMatrix.close();
                projectionMatrix = null;
            }
            if (globalUniform != null) {
                globalUniform.close();
                globalUniform = null;
            }
        }

    }

}
//#endif
