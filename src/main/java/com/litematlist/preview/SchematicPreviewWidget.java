package com.litematlist.preview;

import com.litematlist.config.Configs;
import com.litematlist.config.Hotkeys;
import com.litematlist.schematic.LitematicaBridge;
import com.litematlist.schematic.LitematicaBridge.LayerFilter;
//#if MC == 260200
//$$ import com.mojang.blaze3d.GpuFormat;
//#endif
//#if MC >= 12104
import com.mojang.blaze3d.ProjectionType;
//#endif
//#if MC >= 12111 && MC < 260300
//$$ import com.mojang.blaze3d.buffers.GpuBuffer;
//#endif
//#if MC == 260200
//$$ import com.mojang.blaze3d.buffers.GpuBufferSlice;
//#endif
//#if MC >= 12111
//$$ import com.mojang.blaze3d.buffers.Std140Builder;
//#endif
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
//#if MC < 12108
//$$ import com.mojang.blaze3d.platform.GlStateManager;
//#endif
import com.mojang.blaze3d.platform.InputConstants;
//#if MC >= 12108
import com.mojang.blaze3d.platform.Lighting;
//#elseif MC < 12101
//$$ import com.mojang.blaze3d.platform.Window;
//#endif
import com.mojang.blaze3d.systems.RenderSystem;
//#if MC >= 12101 && MC < 12108
//$$ import com.mojang.blaze3d.vertex.BufferBuilder;
//$$ import com.mojang.blaze3d.vertex.BufferUploader;
//$$ import com.mojang.blaze3d.vertex.DefaultVertexFormat;
//#elseif MC >= 12111 && MC < 260300
//$$ import com.mojang.blaze3d.textures.FilterMode;
//#endif
import com.mojang.blaze3d.vertex.PoseStack;
//#if MC == 11701
//$$ import com.mojang.math.Matrix4f;
//$$ import com.mojang.math.Quaternion;
//$$ import com.mojang.math.Vector3f;
//#elseif MC >= 12101 && MC < 12108
//$$ import com.mojang.blaze3d.vertex.Tesselator;
//$$ import com.mojang.blaze3d.vertex.VertexFormat;
//#endif
//#if MC >= 12001 && MC < 12104
//$$ import com.mojang.blaze3d.vertex.VertexSorting;
//#elseif MC >= 260300
//$$ import com.mojang.renderpearl.api.GpuFormat;
//$$ import com.mojang.renderpearl.api.buffers.GpuBuffer;
//$$ import com.mojang.renderpearl.api.textures.FilterMode;
//#endif

import fi.dy.masa.litematica.schematic.LitematicaSchematic;
import fi.dy.masa.litematica.schematic.container.LitematicaBlockStateContainer;
import fi.dy.masa.malilib.config.options.ConfigHotkey;
import fi.dy.masa.malilib.gui.widgets.WidgetBase;
import fi.dy.masa.malilib.util.LayerMode;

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
import net.minecraft.client.gui.components.AbstractWidget;
//#if MC >= 260300
//$$ import net.minecraft.client.gui.render.GuiRenderer;
//#endif
//#if MC >= 12108
import net.minecraft.client.gui.render.TextureSetup;
//#endif
//#if MC >= 12108 && MC < 260102
import net.minecraft.client.gui.render.state.BlitRenderState;
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 260300 || MC == 260400
//$$ import net.minecraft.client.gui.screens.Screen;
//#endif
//#if MC == 12101
//$$ import net.minecraft.client.renderer.GameRenderer;
//#elseif MC == 12104
//$$ import net.minecraft.client.renderer.CoreShaders;
//#endif
//#if MC >= 12110
import net.minecraft.client.input.MouseButtonEvent;
//#elseif MC < 12108
//$$ import net.minecraft.client.renderer.RenderType;
//#endif
//#if MC >= 12111
//$$ import net.minecraft.client.renderer.GlobalSettingsUniform;
//#endif
//#if MC >= 12108 && MC < 260102
import net.minecraft.client.renderer.PerspectiveProjectionMatrixBuffer;
//#elseif MC >= 260300
//$$ import net.minecraft.client.renderer.Projection;
//#endif
//#if MC >= 260102
//$$ import net.minecraft.client.renderer.ProjectionMatrixBuffer;
//#endif
//#if MC >= 12108 && MC < 260400
import net.minecraft.client.renderer.RenderPipelines;
//#endif
//#if MC >= 12110 && MC < 260102
import net.minecraft.client.renderer.state.CameraRenderState;
//#elseif MC >= 260102
//$$ import net.minecraft.client.renderer.state.gui.BlitRenderState;
//$$ import net.minecraft.client.renderer.state.level.CameraRenderState;
//#endif
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
//#if MC == 11701
//$$ import net.minecraft.core.Registry;
//#endif
import net.minecraft.core.Vec3i;
//#if MC >= 11904
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
//#else
//$$ import net.minecraft.network.chat.TranslatableComponent;
//#endif
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
//#if MC >= 12110
import net.minecraft.world.phys.Vec3;
//#endif

import org.jetbrains.annotations.Nullable;
//#if MC >= 12108
import org.joml.Matrix3x2f;
//#endif
//#if MC >= 11904
import org.joml.Matrix4f;
//#endif
//#if MC >= 12101
import org.joml.Matrix4fStack;
//#endif
//#if MC >= 11904
import org.joml.Quaternionf;
import org.joml.Vector2f;
import org.joml.Vector3f;
//#endif
//#if MC < 12101
//$$ import org.lwjgl.opengl.GL11;
//$$ import org.lwjgl.opengl.GL30;
//#endif
//#if MC >= 12108 && MC < 12111

//#elseif MC < 12108
//$$
//$$ import java.io.File;
//#elseif MC == 260200
//$$ import org.joml.Vector4f;
//#elseif MC >= 260300
//$$ import org.lwjgl.sdl.SDLMouse;
//#endif
//#if MC >= 12111
//$$ import org.lwjgl.system.MemoryStack;
//$$
//$$ import java.nio.ByteBuffer;
//#endif
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

// Extending malilib widget, but using vanilla inside
public class SchematicPreviewWidget extends WidgetBase {
//#if MC == 260400
//$$
    //$$ // 26.4 起 Mth.clamp 被移除，使用本地实现代替
    //$$ private static float clampValue(float value, float min, float max) {
        //$$ return value < min ? min : Math.min(value, max);
    //$$ }
//$$
    //$$ private static double clampValue(double value, double min, double max) {
        //$$ return value < min ? min : Math.min(value, max);
    //$$ }
//$$
    //$$ private static int clampValue(int value, int min, int max) {
        //$$ return Math.max(min, Math.min(max, value));
    //$$ }
//#endif

    private final Renderer renderer = new Renderer(mc);
    private final Runnable tickAction = this::tick;
    private final List<AbstractWidget> buttons;
    private final Vector3f rotOrigin = new Vector3f();
    private final PreviewsCache cache;
    private final boolean nonStatic;
//#if MC >= 12108
    private Path schematicFile;
//#else
    //$$ private File schematicFile;
//#endif
    private LitematicaSchematic lastSchematic;
    private RenderTarget framebuffer;
    private boolean mouseDragging;
    private int lastMouseX;
    private int lastMouseY;
    private boolean fullscreen;
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12104 || MC == 12111
//$$
    //$$ /** 当前悬停的预览按钮（需在面板绘制完成后手动绘制提示） */
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12104 || MC == 12111 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
    //$$ private OnOffButton lastHoveredButton;
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12104 || MC == 12111
//$$
//#endif
    private boolean freecam;
    private float distance;
    private float yRot;
    private float xRot;
//#if MC < 12108
    //$$ private boolean scissor;
//#endif
    // 层级过滤（「同步投影渲染层」）：非 null 时只渲染原理图对应层级（切面自动可见），
    // 界面存续期间跟随渲染层规则变化自动重建
    private static final long LAYER_FILTER_DEBOUNCE_MS = 1000;
    // 按钮尺寸与图标纹理尺寸一致（22px）：绘制与点击判定均为 22x22
    private static final int BUTTON_SIZE = 22;
    @Nullable private final OnOffButton fullscreenButton;
    @Nullable private LayerFilter layerFilter;
    @Nullable private String lastAppliedLayerSignature;
    @Nullable private String pendingLayerSignature;
    private long pendingLayerSignatureTime;
    private boolean disposed;

    @Nullable private BlockPos hoveredBlock;
    @Nullable private BlockPos selectedBlock;
    @Nullable private BlockPos leftPressBlock;
    private boolean leftDragged;
//#if MC < 260102

    /** 是否在预览区域按下过左键（用于区分配置 UI 的点击，避免误清空已选方块） */
//#endif
    private boolean leftPressed;
//#if MC < 260102

    /** 上次悬停计算时的鼠标/相机状态，未变化时跳过射线检测 */
//#endif
    private boolean hasHoverState;
//#if MC < 260102

//#endif
    private int lastHoverMouseX, lastHoverMouseY;
    private double lastHoverCamX, lastHoverCamY, lastHoverCamZ;
    private float lastHoverPitch, lastHoverYaw;
//#if MC < 260102

    /** 两个轮廓盒缓存（悬停 + 已选中），避免每帧重复计算 VoxelShape */
//#endif
    @Nullable private BlockPos outlineCachePos1, outlineCachePos2;
//#if MC < 260102

//#endif
    @Nullable private List<AABB> outlineCacheBoxes1, outlineCacheBoxes2;
    private Object outlineCacheSchematic;
//#if MC < 260102

    /** 选区角点（渲染空间坐标），两个都设置后高亮整个长方体区域 */
//#endif
    @Nullable private BlockPos selectionCorner1, selectionCorner2;
//#if MC < 260102

//#endif
    private boolean selectionHotkey1Held, selectionHotkey2Held;
    @Nullable private OnOffButton selectionButton;
//#if MC < 260102

    /** 角点选区开关：控制全屏预览里角点标题与坐标输入框的显示 */
    private boolean selectionUiVisible = false;

//#else
    //$$ private boolean selectionUiVisible = true;
//#endif
    @Nullable private OnOffButton layerButton;
//#if MC < 260102

    /** 本地原理图：可以在预览内自定义渲染层规则（从投影同步的原理图沿用投影规则） */
//#endif
    private boolean localSchematic;
//#if MC < 260102

//#endif
    private boolean layerPanelVisible;
//#if MC < 260102

    /** 固定的层级模式顺序，避免不同 malilib 版本 cycle 顺序不一致 */
//#endif
    private static final LayerMode[] LAYER_MODE_ORDER = {
        LayerMode.ALL,
        LayerMode.SINGLE_LAYER,
        LayerMode.LAYER_RANGE,
        LayerMode.ALL_BELOW,
        LayerMode.ALL_ABOVE
    };
//#if MC < 260102

//#endif
    private LayerMode localLayerMode = LayerMode.ALL;
    private Direction.Axis localLayerAxis = Direction.Axis.Y;
    private int localLayerSingle;
    private int localLayerAbove;
    private int localLayerBelow;
    private int localLayerRangeMin;
    private int localLayerRangeMax;
//#if MC >= 260102
//$$
    //$$ /** 坐标轴显示开关（所有预览实例共享，由左上角按钮切换） */
    //$$ public static boolean axesVisible;
//$$
    //$$ @Nullable private OnOffButton axesButton;
//$$
    //$$ /** 紧凑预览模式：只渲染原理图本身，不绘制按钮和方块信息面板（用于方块配置页内嵌） */
    //$$ private boolean compactPreview;
//#endif

    public SchematicPreviewWidget(
            PreviewsCache cache, boolean nonStatic, @Nullable LayerFilter layerFilter) {
        super(0, 0, 0, 0);
        this.cache = cache;
        this.nonStatic = nonStatic;
        this.layerFilter = layerFilter;
        this.lastAppliedLayerSignature = LitematicaBridge.getRenderLayerStateSignature();
        buttons = new ArrayList<>();
        if (nonStatic) {
            buttons.add(
                    new OnOffButton(
                            BUTTON_SIZE,
                            BUTTON_SIZE,
//#if MC >= 11904
                            Component.translatable("litematlist.preview.fullscreen"),
//#else
                            //$$ new TranslatableComponent("litematlist.preview.fullscreen"),
//#endif
                            this::toggleFullscreen,
                            PreviewManager.sprite("fullscreen_on"),
                            PreviewManager.sprite("fullscreen_on_focused"),
                            PreviewManager.sprite("fullscreen_off"),
                            PreviewManager.sprite("fullscreen_off_focused")));
            buttons.add(
                    new OnOffButton(
                            BUTTON_SIZE,
                            BUTTON_SIZE,
//#if MC >= 11904
                            Component.translatable("litematlist.preview.freecam"),
//#else
                            //$$ new TranslatableComponent("litematlist.preview.freecam"),
//#endif
                            this::toggleFreecam,
                            PreviewManager.sprite("freecam_on"),
                            PreviewManager.sprite("freecam_on_focused"),
                            PreviewManager.sprite("freecam_off"),
                            PreviewManager.sprite("freecam_off_focused")));
//#if MC < 260102
            // 角点选区开关：控制全屏预览中角点坐标输入面板的显示
//#endif
            selectionButton =
                    new OnOffButton(
                            BUTTON_SIZE,
                            BUTTON_SIZE,
//#if MC >= 11904
                            Component.translatable("litematlist.preview.region"),
//#else
                            //$$ new TranslatableComponent("litematlist.preview.region"),
//#endif
                            this::toggleSelectionUi,
                            PreviewManager.sprite("3d_region_off"),
                            PreviewManager.sprite("3d_region_off"),
                            PreviewManager.sprite("3d_region_on"),
                            PreviewManager.sprite("3d_region_on"));
            selectionButton.setOn(selectionUiVisible);
            buttons.add(selectionButton);
//#if MC < 260102
            // 渲染层规则按钮：仅本地原理图可用，点击在全屏界面左侧显示层级控制面板
//#endif
            layerButton =
                    new OnOffButton(
                            BUTTON_SIZE,
                            BUTTON_SIZE,
//#if MC >= 11904
                            Component.translatable("litematlist.preview.layers"),
//#else
                            //$$ new TranslatableComponent("litematlist.preview.layers"),
//#endif
                            this::toggleLayerPanel,
                            PreviewManager.sprite("floor_off"),
                            PreviewManager.sprite("floor_off"),
                            PreviewManager.sprite("floor_on"),
                            PreviewManager.sprite("floor_on"));
            layerButton.setOn(layerPanelVisible);
            buttons.add(layerButton);
            axesButton =
                    new OnOffButton(
                            BUTTON_SIZE,
                            BUTTON_SIZE,
//#if MC >= 11904
                            Component.translatable("litematlist.preview.axes"),
//#else
                            //$$ new TranslatableComponent("litematlist.preview.axes"),
//#endif
                            value -> axesVisible = value,
                            // OnOffButton 的前两个纹理用于关闭状态、后两个用于开启状态
                            PreviewManager.sprite("xyz_off"),
                            PreviewManager.sprite("xyz_off"),
                            PreviewManager.sprite("xyz_on"),
                            PreviewManager.sprite("xyz_on"));
            axesButton.setOn(axesVisible);
            buttons.add(axesButton);
        }
        fullscreenButton = nonStatic ? (OnOffButton) buttons.get(0) : null;
    }

//#if MC >= 12108
    public void setSchematic(Path schematicFile) {
//#else
    //$$ public void setSchematic(File schematicFile) {
//#endif
        this.schematicFile = schematicFile;
    }

//#if MC >= 12001 && MC < 260102
    public void renderPreviewAndOverlay(GuiGraphics context, int x, int y, int width, int height) {
//#elseif MC < 12001
    //$$ public void renderPreviewAndOverlay(
            //$$ PoseStack matrixStack, int x, int y, int width, int height) {
//#endif
//#if MC < 260102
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
            if (!loadingSchematic.isCompletedExceptionally()
                    && (schematic = loadingSchematic.join()) != null) {
                int maxVolume = PreviewOptions.PREVIEW_MAX_VOLUME;
                Vec3i size = schematic.getTotalSize();
                if (nonStatic
                        || maxVolume == 0
                        || PreviewFiles.fitsVolume(
                                size.getX(), size.getY(), size.getZ(), maxVolume)) {
                    if (lastSchematic == null
                            || !(lastSchematic == schematic
                                    || Objects.equals(
                                            lastSchematic.getFile(), schematic.getFile()))) {
                        lastSchematic = schematic;
                        // 换原理图后旧的选区坐标不再有意义
                        selectionCorner1 = null;
                        selectionCorner2 = null;
                        renderer.newSchematic(schematic, layerFilter);
                        resetCameraPos();
                    } else if (renderer.renderer == null) {
                        // 从方块选择/配置子界面返回时渲染器可能已释放，重建以免空指针
                        renderer.newSchematic(lastSchematic, effectiveLayerFilter());
                    }
                    if (!renderer.isBuildingTerrainOrStart()) {
//#endif
//#if MC >= 12101 && MC < 260102
                        renderPreviewAndOverlay(
//#elseif MC < 12001
                        //$$ renderPreviewAndOverlay(matrixStack, mc.getFrameTime());
                    //$$ } else {
                        //$$ drawCenteredStringWithShadow(
                                //$$ centerX, centerY, 0xFFBBBBBB, "Building terrain...", matrixStack);
                    //$$ }
                //$$ } else {
                    //$$ drawCenteredStringWithShadow(
                            //$$ centerX, centerY, 0xFFBBBBBB, "Too big", matrixStack);
                //$$ }
            //$$ } else {
                //$$ drawCenteredStringWithShadow(
                        //$$ centerX, centerY, 0xFFFF5555, "Preview load failed", matrixStack);
            //$$ }
        //$$ } else {
            //$$ drawCenteredStringWithShadow(
                    //$$ centerX, centerY, 0xFFBBBBBB, "Loading preview...", matrixStack);
//#elseif MC == 12001
                        //$$ renderPreviewAndOverlay(context, mc.getFrameTime());
//#endif
//#if MC >= 12104 && MC < 260102
                                context, mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
//#elseif MC == 12101
                                //$$ context, mc.getTimer().getGameTimeDeltaPartialTick(true));
//#endif
//#if MC >= 12001 && MC < 260102
                    } else {
                        context.drawCenteredString(
                                textRenderer, "Building terrain...", centerX, centerY, 0xFFBBBBBB);
                    }
                } else {
                    context.drawCenteredString(
                            textRenderer, "Too big", centerX, centerY, 0xFFBBBBBB);
                }
            } else {
                context.drawCenteredString(
                        textRenderer, "Preview load failed", centerX, centerY, 0xFFFF5555);
            }
        } else {
            context.drawCenteredString(
                    textRenderer, "Loading preview...", centerX, centerY, 0xFFBBBBBB);
//#endif
//#if MC < 260102
        }
        if (this.lastSchematic != null) {
//#endif
//#if MC >= 12001 && MC < 260102
            renderAxes(new PreviewOverlay(context));
//#elseif MC < 12001
            //$$ renderAxes(new PreviewOverlay(matrixStack));
//#endif
//#if MC < 260102
        }
    }

    private void resized() {
        int x = this.x + 1;
        int y = this.y + 1;
        for (AbstractWidget button : buttons) {
//#endif
//#if MC >= 11904 && MC < 260102
            button.setPosition(x, y);
//#elseif MC == 11701
            //$$ // 1.17.1 的 ClickableWidget 无 setPosition，直接写坐标字段 x/y
            //$$ button.x = x;
            //$$ button.y = y;
//#endif
//#if MC < 260102
            x += button.getWidth() + 2;
        }
    }

//#endif
//#if MC >= 12001 && MC < 260102
    private void renderPreviewAndOverlay(GuiGraphics context, float tickDelta) {
//#elseif MC < 12001
    //$$ private void renderPreviewAndOverlay(PoseStack matrixStack, float tickDelta) {
//#endif
//#if MC < 260102
        if (fullscreen) {
//#endif
//#if MC >= 12001 && MC < 260102
            context.fill(0, 0, context.guiWidth(), context.guiHeight(), 0xFF000000);
//#elseif MC < 12001
            //$$ GuiComponent.fill(
                    //$$ matrixStack,
                    //$$ 0,
                    //$$ 0,
                    //$$ mc.getWindow().getGuiScaledWidth(),
                    //$$ mc.getWindow().getGuiScaledHeight(),
                    //$$ 0xFF000000);
//#endif
//#if MC < 260102
        }
//#endif
//#if MC == 12104
        //$$ // 1.21.2+ 的 DrawContext 会批量缓存 GUI 绘制，直接做原始 GL 渲染前必须先 flush
        //$$ context.flush();
//#endif
//#if MC < 260102
        boolean framebufferUpdated = prepareFramebuffer();
        if (nonStatic || framebufferUpdated || renderer.needsReRender()) {
//#endif
//#if MC < 12108
            //$$ if (scissor) {
                //$$ GlStateManager._disableScissorTest();
            //$$ }
//#endif
//#if MC < 12101
            //$$ // make sure the clear (including its alpha) really lands in the framebuffer
            //$$ RenderSystem.colorMask(true, true, true, true);
//#endif
//#if MC >= 12108 && MC < 260102
            RenderSystem.getDevice()
                    .createCommandEncoder()
                    .clearColorAndDepthTextures(
                            framebuffer.getColorTexture(), 0, framebuffer.getDepthTexture(), 1.0);
//#elseif MC < 12104
            //$$ framebuffer.clear(Minecraft.ON_OSX);
            //$$ framebuffer.bindWrite(true);
//#elseif MC == 12104
            //$$ framebuffer.clear();
//#endif
//#if MC < 260102
            renderer.render(framebuffer, tickDelta);
//#endif
//#if MC < 12108
            //$$ mc.getMainRenderTarget().bindWrite(true);
            //$$ if (scissor) {
                //$$ GlStateManager._enableScissorTest();
            //$$ }
        //$$ }
//#endif
//#if MC < 12101
        //$$ blitPreviewFramebuffer();
//#elseif MC >= 12101 && MC < 12108
        //$$ RenderSystem.backupProjectionMatrix();
        //$$ Matrix4f projMat =
                //$$ new Matrix4f()
                        //$$ .setOrtho(
                                //$$ 0.0F,
                                //$$ mc.getWindow().getWidth(),
                                //$$ mc.getWindow().getHeight(),
                                //$$ 0.0F,
                                //$$ 1000.0F,
                                //$$ 21000.0F);
//#endif
//#if MC == 12101
        //$$ RenderSystem.setProjectionMatrix(projMat, VertexSorting.ORTHOGRAPHIC_Z);
//#elseif MC == 12104
        //$$ RenderSystem.setProjectionMatrix(projMat, ProjectionType.ORTHOGRAPHIC);
//#endif
//#if MC >= 12101 && MC < 12108
        //$$ RenderSystem.setShaderTexture(0, framebuffer.getColorTextureId());
//#endif
//#if MC == 12101
        //$$ RenderSystem.setShader(GameRenderer::getPositionTexShader);
//#elseif MC == 12104
        //$$ RenderSystem.setShader(CoreShaders.POSITION_TEX);
//#endif
//#if MC >= 12108 && MC < 260102
        }
        context.guiRenderState.submitGuiElement(
                new BlitRenderState(
                        RenderPipelines.GUI_TEXTURED,
//#elseif MC >= 12101 && MC < 12108
        //$$ RenderSystem.disableDepthTest();
        //$$ RenderSystem.depthMask(false);
        //$$ Matrix4f matrix4f = context.pose().last().pose();
        //$$ BufferBuilder bufferBuilder =
                //$$ Tesselator.getInstance()
                        //$$ .begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        //$$ float scaleFactor = (float) mc.getWindow().getGuiScale();
        //$$ float x1 = x * scaleFactor;
        //$$ float y1 = y * scaleFactor;
        //$$ float x2 = (x + width) * scaleFactor;
        //$$ float y2 = (y + height) * scaleFactor;
        //$$ bufferBuilder.addVertex(matrix4f, x1, y1, 0.0F).setUv(0.0F, 1.0F);
        //$$ bufferBuilder.addVertex(matrix4f, x1, y2, 0.0F).setUv(0.0F, 0.0F);
        //$$ bufferBuilder.addVertex(matrix4f, x2, y2, 0.0F).setUv(1.0F, 0.0F);
        //$$ bufferBuilder.addVertex(matrix4f, x2, y1, 0.0F).setUv(1.0F, 1.0F);
        //$$ BufferUploader.drawWithShader(bufferBuilder.buildOrThrow());
        //$$ RenderSystem.depthMask(true);
        //$$ RenderSystem.enableDepthTest();
        //$$ RenderSystem.restoreProjectionMatrix();
//#endif
//#if MC >= 12108 && MC < 12111
                        TextureSetup.singleTexture(framebuffer.getColorTextureView()),
//#elseif MC == 12111
                        //$$ TextureSetup.singleTexture(
                                //$$ framebuffer.getColorTextureView(),
                                //$$ RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR)),
//#endif
//#if MC >= 12108 && MC < 260102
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
                        context.scissorStack.peek()));
//#endif
//#if MC < 260102
        // 全屏预览：根据当前鼠标位置更新悬停方块（用于高亮与点击详情）
        updateHoveredBlock();
//#endif
//#if MC < 12001
        //$$ renderOverlay(matrixStack, tickDelta);
    //$$ }
//$$
//#endif
//#if MC >= 12001 && MC < 260102
        renderOverlay(context, tickDelta);
//#elseif MC == 11701
    //$$ /**
     //$$ * Copies the preview framebuffer into the main framebuffer with a raw GL blit.
     //$$ */
//#endif
//#if MC == 12001
    //$$ }
//$$
//#endif
//#if MC >= 11904 && MC < 12101
    //$$ /**
     //$$ * Copies the preview framebuffer into the main framebuffer with a raw GL blit.
     //$$ * Sampling the framebuffer texture through a shader proved unreliable here, a plain
     //$$ * framebuffer-to-framebuffer copy involves no texture sampling, shaders or matrices.
     //$$ */
//#endif
//#if MC < 12101
    //$$ private void blitPreviewFramebuffer() {
        //$$ Window window = mc.getWindow();
        //$$ RenderTarget main = mc.getMainRenderTarget();
        //$$ double scale = window.getGuiScale();
        //$$ int destX1 = (int) Math.round(x * scale);
        //$$ int destX2 = (int) Math.round((x + width) * scale);
        //$$ int destY1 = window.getHeight() - (int) Math.round((y + height) * scale);
        //$$ int destY2 = window.getHeight() - (int) Math.round(y * scale);
        //$$ GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, framebuffer.frameBufferId);
        //$$ GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, main.frameBufferId);
        //$$ GL30.glBlitFramebuffer(
                //$$ 0,
                //$$ 0,
                //$$ framebuffer.viewWidth,
                //$$ framebuffer.viewHeight,
                //$$ destX1,
                //$$ destY1,
                //$$ destX2,
                //$$ destY2,
                //$$ GL11.GL_COLOR_BUFFER_BIT,
                //$$ GL11.GL_NEAREST);
        //$$ GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, main.frameBufferId);
//#endif
//#if MC >= 11904 && MC < 12101
        //$$ // make sure both binding points are really back on the main framebuffer, GlStateManager
        //$$ // does
        //$$ // not track the separate read/draw binding targets
//#endif
//#if MC < 12101
        //$$ GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.frameBufferId);
        //$$ GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, main.frameBufferId);
//#endif
//#if MC < 260102
    }

    private boolean prepareFramebuffer() {
        double scale = mc.getWindow().getGuiScale();
        int scaledWidth = (int) (scale * width);
        int scaledHeight = (int) (scale * height);
        if (framebuffer == null) {
//#endif
//#if MC < 12104
            //$$ framebuffer = new TextureTarget(scaledWidth, scaledHeight, true, Minecraft.ON_OSX);
//#endif
//#if MC >= 11904 && MC < 12101
            //$$ // the preview is copied into the main framebuffer with a raw blit, which replaces
            //$$ // pixels
            //$$ // instead of blending them, so the preview background has to be opaque
//#endif
//#if MC < 12101
            //$$ framebuffer.setClearColor(0.07F, 0.07F, 0.07F, 1.0F);
//#elseif MC == 12104
            //$$ framebuffer = new TextureTarget(scaledWidth, scaledHeight, true);
//#endif
//#if MC >= 12108 && MC < 260102
            framebuffer = new TextureTarget("SchematicPreview", scaledWidth, scaledHeight, true);
//#elseif MC >= 12101 && MC < 12108
            //$$ framebuffer.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
//#endif
//#if MC < 260102
            return true;
        }
//#endif
//#if MC < 12108
        //$$ if (framebuffer.viewWidth != scaledWidth || framebuffer.viewHeight != scaledHeight) {
//#endif
//#if MC >= 12108 && MC < 260102
        if (framebuffer.width != scaledWidth || framebuffer.height != scaledHeight) {
//#elseif MC < 12104
            //$$ framebuffer.resize(scaledWidth, scaledHeight, Minecraft.ON_OSX);
//#endif
//#if MC >= 12104 && MC < 260102
            framebuffer.resize(scaledWidth, scaledHeight);
//#endif
//#if MC < 260102
            return true;
        }
        return false;
    }

    /** 坐标轴显示开关（所有预览实例共享，由左上角按钮切换） */
    public static boolean axesVisible;

    private OnOffButton axesButton;

//#endif
    /** 紧凑预览模式：只渲染原理图本身，不绘制按钮和方块信息面板（用于方块配置页内嵌） */
//#if MC < 260102
    private boolean compactPreview;

//#endif
    public void setCompactPreview(boolean compact) {
        this.compactPreview = compact;
    }

//#if MC >= 12110
    public boolean compactMouseClicked(MouseButtonEvent click, boolean doubleClick) {
        return onMouseClickedImpl(click, doubleClick);
    }

    public void compactMouseReleased(MouseButtonEvent click) {
        onMouseReleasedImpl(click);
//#else
    //$$ public boolean compactMouseClicked(int mouseX, int mouseY, int mouseButton) {
        //$$ return onMouseClickedImpl(mouseX, mouseY, mouseButton);
    //$$ }
//$$
    //$$ public void compactMouseReleased(int mouseX, int mouseY, int mouseButton) {
        //$$ onMouseReleasedImpl(mouseX, mouseY, mouseButton);
//#endif
    }

//#if MC < 260102
    public boolean compactMouseScrolled(int mouseX, int mouseY, double verticalAmount) {
//#endif
//#if MC < 12101
        //$$ return onMouseScrolledImpl(mouseX, mouseY, verticalAmount);
    //$$ }
//$$
//#endif
//#if MC >= 12101 && MC < 260102
        return onMouseScrolledImpl(mouseX, mouseY, 0.0, verticalAmount);
    }

//#elseif MC < 12001
    //$$ private void renderOverlay(PoseStack matrixStack, float tickDelta) {
//#endif
//#if MC >= 12001 && MC < 260102
    private void renderOverlay(GuiGraphics context, float tickDelta) {
//#endif
//#if MC < 260102
        if (this.compactPreview) {
            return;
        }
//#endif
//#if MC >= 11904 && MC < 260102
        int mouseX = getMouseX();
        int mouseY = getMouseY();
//#elseif MC == 11701
        //$$ int mouseX = screenMouseX();
        //$$ int mouseY = screenMouseY();
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12104 || MC == 12111
        //$$ OnOffButton hoveredButton = null;
//#endif
//#if MC < 260102
        for (AbstractWidget button : buttons) {
            // 角点选区按钮仅在全屏预览中显示；渲染层规则按钮只对本地原理图显示
            if (!fullscreen && (button == selectionButton || button == layerButton)) {
                continue;
            }
            if (button == layerButton && !localSchematic) {
                continue;
            }
//#endif
//#if MC >= 12001 && MC < 260102
            button.render(context, mouseX, mouseY, tickDelta);
//#elseif MC < 12001
            //$$ button.render(matrixStack, mouseX, mouseY, tickDelta);
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12104 || MC == 12111
            //$$ if (button.isHovered() && button instanceof OnOffButton onOffButton) {
                //$$ hoveredButton = onOffButton;
            //$$ }
        //$$ }
        //$$ this.lastHoveredButton = hoveredButton;
//#endif
//#if MC < 12101
//$$
//#endif
//#if MC == 12101 || MC == 12108 || MC == 12110
        }
//#elseif MC < 12001
        //$$ PreviewOverlay overlay = new PreviewOverlay(matrixStack);
//#endif
//#if MC >= 12101 && MC < 260102

//#endif
//#if MC >= 12001 && MC < 260102
        PreviewOverlay overlay = new PreviewOverlay(context);
//#endif
//#if MC < 260102
        renderBlockHighlight(overlay);
        renderSelectedBlockInfo(overlay);
//#endif
//#if MC < 12101
        //$$ if (!fullscreen) {
            //$$ renderButtonTooltip(overlay);
        //$$ }
    //$$ }
//$$
    //$$ /**
     //$$ * 旧版本按钮自带 tooltip 会在 drawContents 之前绘制，被预览与配置面板覆盖；
     //$$ * 这里改为在全屏界面最后统一绘制。
     //$$ */
    //$$ public void renderButtonTooltip(PreviewOverlay overlay) {
//#elseif MC == 12104 || MC == 12111
    //$$ }
//$$
    //$$ /**
     //$$ * 在全屏界面中于角点/渲染层面板绘制完成后再绘制按钮悬停提示，确保提示位于最上层
     //$$ */
    //$$ public void renderButtonTooltip(GuiGraphics context) {
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12104 || MC == 12111
        //$$ if (this.lastHoveredButton == null) {
            //$$ return;
        //$$ }
        //$$ String text = this.lastHoveredButton.getHoverText().getString();
//#endif
//#if MC == 11701
        //$$ int mouseX = screenMouseX();
        //$$ int mouseY = screenMouseY();
//#elseif MC == 12104 || MC == 12111
        //$$ PreviewOverlay tooltipOverlay = new PreviewOverlay(context);
//#endif
//#if MC == 11904 || MC == 12001 || MC == 12104 || MC == 12111
        //$$ int mouseX = getMouseX();
        //$$ int mouseY = getMouseY();
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12104 || MC == 12111
        //$$ int screenWidth = mc.getWindow().getGuiScaledWidth();
//#endif
//#if MC < 12101
        //$$ int width = overlay.textWidth(text) + 8;
//#elseif MC == 12104 || MC == 12111
        //$$ int width = tooltipOverlay.textWidth(text) + 8;
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12104 || MC == 12111
        //$$ int x = Math.min(mouseX + 8, screenWidth - width - 2);
        //$$ int y = mouseY + 12;
//#endif
//#if MC < 12101
        //$$ overlay.pushAboveItems();
        //$$ overlay.fill(x, y, x + width, y + 12, 0xF0000000);
        //$$ overlay.fill(x, y, x + width, y + 1, 0xFF55FFFF);
        //$$ overlay.text(text, x + 4, y + 3, 0xFFFFFFFF, false);
        //$$ overlay.popAboveItems();
//#elseif MC == 12104 || MC == 12111
        //$$ tooltipOverlay.fill(x, y, x + width, y + 12, 0xF0000000);
        //$$ tooltipOverlay.fill(x, y, x + width, y + 1, 0xFF55FFFF);
        //$$ tooltipOverlay.text(text, x + 4, y + 3, 0xFFFFFFFF, false);
//#elseif MC >= 260102
    //$$ public boolean compactMouseScrolled(double x, double y, double horizontal, double vertical) {
        //$$ return onMouseScrolledImpl(x, y, horizontal, vertical);
//#endif
    }

    @Nullable
    public LitematicaSchematic getLoadedSchematic() {
        return this.lastSchematic;
    }

    @Nullable
    public Path getSchematicFilePath() {
//#if MC >= 12108
        return this.schematicFile;
//#else
        //$$ return this.schematicFile == null ? null : this.schematicFile.toPath();
//#endif
//#if MC >= 260102
    //$$ }
//$$
    //$$ /** 当前准星/鼠标悬停的方块状态（供填充工具中键选取） */
    //$$ @Nullable
    //$$ public BlockState getHoveredBlockState() {
        //$$ if (this.hoveredBlock == null || this.renderer.renderer == null) {
            //$$ return null;
        //$$ }
        //$$ return this.renderer.renderer.getHoverBlockState(this.hoveredBlock);
//#endif
    }

    /** 判断某种坐标解释（2=区域局部，0=文件，1=渲染）是否与任一区域相交 */
    private boolean hasIntersection(
            int minX,
            int minY,
            int minZ,
            int maxX,
            int maxY,
            int maxZ,
            int mode,
            int originX,
            int originY,
            int originZ) {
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
        for (int mode : new int[] {2, 0, 1}) {
            if (!hasIntersection(
                    minX, minY, minZ, maxX, maxY, maxZ, mode, originX, originY, originZ)) {
                continue;
            }
            changed =
                    fillPass(
                            minX, minY, minZ, maxX, maxY, maxZ, state, mode, originX, originY,
                            originZ);
            if (changed > 0) {
                break;
            }
        }
        if (changed > 0) {
//#if MC < 260102
            // 重建网格，让填充结果立即出现在预览中（同时重建渲染器，避免沿用旧网格）
//#else
            //$$ // 重建网格，让填充结果立即出现在预览中
//#endif
            this.renderer.rebuild(this.lastSchematic, effectiveLayerFilter());
        }

        return changed > 0;
    }

    /**
     * 执行一次填充尝试。
     * mode 0：角点视为文件坐标；mode 1：角点视为渲染坐标（加 areasOrigin）；
     * mode 2：角点直接视为区域局部坐标。
     */
    private int fillPass(
            int minX,
            int minY,
            int minZ,
            int maxX,
            int maxY,
            int maxZ,
            BlockState state,
            int mode,
            int originX,
            int originY,
            int originZ) {
        int changed = 0;
        for (Map.Entry<String, BlockPos> entry : this.lastSchematic.getAreaPositions().entrySet()) {
            String area = entry.getKey();
            BlockPos areaPos = entry.getValue();
            BlockPos size = this.lastSchematic.getAreaSize(area);
            LitematicaBlockStateContainer container =
                    this.lastSchematic.getSubRegionContainer(area);
            if (areaPos == null || size == null || container == null) {
                continue;
            }
//#if MC < 260102
            // .litematic 中的 Size 可能为负数，容器实际尺寸取绝对值
//#endif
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
                tileEntities
                        .keySet()
                        .removeIf(
                                p ->
                                        p.getX() >= startX
                                                && p.getX() <= endX
                                                && p.getY() >= startY
                                                && p.getY() <= endY
                                                && p.getZ() >= startZ
                                                && p.getZ() <= endZ);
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
        for (int mode : new int[] {2, 0, 1}) {
            if (!hasIntersection(
                    minX, minY, minZ, maxX, maxY, maxZ, mode, originX, originY, originZ)) {
                continue;
            }
            changed =
                    replacePass(
                            from, to, precise, minX, minY, minZ, maxX, maxY, maxZ, mode, originX,
                            originY, originZ);
            if (changed > 0) {
                break;
            }
        }
        if (changed > 0) {
            this.renderer.rebuild(this.lastSchematic, effectiveLayerFilter());
        }

        return changed;
    }

    /** 在选区内执行一次替换尝试（mode 含义与 fillPass 相同） */
    private int replacePass(
            BlockState from,
            BlockState to,
            boolean precise,
            int minX,
            int minY,
            int minZ,
            int maxX,
            int maxY,
            int maxZ,
            int mode,
            int originX,
            int originY,
            int originZ) {
        int changed = 0;
        for (Map.Entry<String, BlockPos> entry : this.lastSchematic.getAreaPositions().entrySet()) {
            String area = entry.getKey();
            BlockPos areaPos = entry.getValue();
            BlockPos size = this.lastSchematic.getAreaSize(area);
            LitematicaBlockStateContainer container =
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
                        boolean matches =
                                precise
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

    public boolean saveSchematicTo(Path file) {
        if (this.lastSchematic == null || file == null || file.getParent() == null) {
            return false;
        }
        return this.lastSchematic.writeToFile(
//#if MC >= 12108
                file.getParent(), file.getFileName().toString(), true);
//#else
                //$$ file.getParent().toFile(), file.getFileName().toString(), true);
//#endif
    }

    /** 丢弃内存中的填充修改，下次渲染重新从磁盘读取原文件 */
    public void discardSchematicChanges() {
        if (this.schematicFile != null) {
//#if MC >= 12108
            this.cache.evict(this.schematicFile);
//#else
            //$$ // 旧版本缓存没有 evict，直接关闭缓存以强制重新读取
            //$$ this.cache.close();
//#endif
        }
        this.lastSchematic = null;
//#if MC >= 260102
    //$$ }
//$$
    //$$ public void renderPreviewAndOverlay(
            //$$ GuiGraphicsExtractor context, int x, int y, int width, int height) {
        //$$ PreviewManager.addTickable(tickAction);
        //$$ if (x != this.x || y != this.y || width != this.width || height != this.height) {
            //$$ setPosition(x, y);
            //$$ setWidth(width);
            //$$ setHeight(height);
            //$$ resized();
        //$$ }
        //$$ int centerX = x + (width >> 1);
        //$$ int centerY = y + ((height - 10) >> 1);
        //$$ CompletableFuture<LitematicaSchematic> loadingSchematic = cache.getSchematic(schematicFile);
        //$$ if (loadingSchematic.isDone()) {
            //$$ LitematicaSchematic schematic;
            //$$ if (!loadingSchematic.isCompletedExceptionally()
                    //$$ && (schematic = loadingSchematic.join()) != null) {
                //$$ int maxVolume = PreviewOptions.PREVIEW_MAX_VOLUME;
                //$$ Vec3i size = schematic.getTotalSize();
                //$$ if (nonStatic
                        //$$ || maxVolume == 0
                        //$$ || PreviewFiles.fitsVolume(
                                //$$ size.getX(), size.getY(), size.getZ(), maxVolume)) {
                    //$$ if (lastSchematic == null
                            //$$ || !(lastSchematic == schematic
                                    //$$ || Objects.equals(
                                            //$$ lastSchematic.getFile(), schematic.getFile()))) {
                        //$$ lastSchematic = schematic;
                        //$$ selectionCorner1 = null;
                        //$$ selectionCorner2 = null;
                        //$$ renderer.newSchematic(schematic, layerFilter);
                        //$$ resetCameraPos();
                    //$$ } else if (renderer.renderer == null) {
                        //$$ // 从方块选择/配置子界面返回时渲染器可能已释放，重建以免空指针
                        //$$ renderer.newSchematic(lastSchematic, effectiveLayerFilter());
                    //$$ }
                    //$$ if (!renderer.isBuildingTerrainOrStart()) {
                        //$$ renderPreviewAndOverlay(
                                //$$ context, mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
                    //$$ } else {
                        //$$ context.centeredText(
                                //$$ textRenderer, "Building terrain...", centerX, centerY, 0xFFBBBBBB);
                    //$$ }
                //$$ } else {
                    //$$ context.centeredText(textRenderer, "Too big", centerX, centerY, 0xFFBBBBBB);
                //$$ }
            //$$ } else {
                //$$ context.centeredText(
                        //$$ textRenderer, "Preview load failed", centerX, centerY, 0xFFFF5555);
            //$$ }
        //$$ } else {
            //$$ context.centeredText(textRenderer, "Loading preview...", centerX, centerY, 0xFFBBBBBB);
        //$$ }
    //$$ }
//$$
    //$$ private void resized() {
        //$$ int x = this.x + 1;
        //$$ int y = this.y + 1;
        //$$ for (AbstractWidget button : buttons) {
            //$$ button.setPosition(x, y);
            //$$ x += button.getWidth() + 2;
        //$$ }
    //$$ }
//$$
    //$$ private void renderPreviewAndOverlay(GuiGraphicsExtractor context, float tickDelta) {
        //$$ if (fullscreen) {
            //$$ context.fill(0, 0, context.guiWidth(), context.guiHeight(), 0xFF000000);
        //$$ }
        //$$ boolean framebufferUpdated = prepareFramebuffer();
        //$$ if (nonStatic || framebufferUpdated || renderer.needsReRender()) {
            //$$ RenderSystem.getDevice()
                    //$$ .createCommandEncoder()
                    //$$ .clearColorAndDepthTextures(
//#endif
//#if MC == 260102
                            //$$ framebuffer.getColorTexture(), 0, framebuffer.getDepthTexture(), 1.0);
//#elseif MC >= 260200
                            //$$ framebuffer.getColorTexture(),
//#endif
//#if MC == 260200
                            //$$ new Vector4f(0, 0, 0, 0),
//#elseif MC >= 260300
                            //$$ GuiRenderer.CLEAR_COLOR,
//#endif
//#if MC >= 260200
                            //$$ framebuffer.getDepthTexture(),
//#endif
//#if MC == 260200
                            //$$ 0.0);
//#elseif MC >= 260300
                            //$$ RenderSystem.DEFAULT_DEPTH_CLEAR_VALUE);
//#endif
//#if MC >= 260102
            //$$ renderer.render(framebuffer, tickDelta);
        //$$ }
//#endif
//#if MC == 260102 || MC == 260300 || MC == 260400
        //$$ context.guiRenderState.addGuiElement(
//#elseif MC == 260200
        //$$ context.guiRenderState.addBlitToCurrentLayer(
//#endif
//#if MC >= 260102
                //$$ new BlitRenderState(
//#endif
//#if MC >= 260102 && MC < 260400
                        //$$ RenderPipelines.GUI_TEXTURED,
//#elseif MC == 260400
                        //$$ GuiPipeline.TEXTURED,
//#endif
//#if MC >= 260102
                        //$$ TextureSetup.singleTexture(
                                //$$ framebuffer.getColorTextureView(),
                                //$$ RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR)),
                        //$$ new Matrix3x2f(context.pose()),
                        //$$ x,
                        //$$ y,
                        //$$ x + width,
                        //$$ y + height,
                        //$$ 0.0F,
                        //$$ 1.0F,
                        //$$ 1.0F,
                        //$$ 0.0F,
                        //$$ 0xFFFFFFFF,
                        //$$ context.scissorStack.peek()));
        //$$ updateHoveredBlock();
        //$$ renderOverlay(context, tickDelta);
    //$$ }
//$$
    //$$ private boolean prepareFramebuffer() {
        //$$ double scale = mc.getWindow().getGuiScale();
        //$$ int scaledWidth = (int) (scale * width);
        //$$ int scaledHeight = (int) (scale * height);
        //$$ if (framebuffer == null) {
//#endif
//#if MC == 260102
            //$$ framebuffer = new TextureTarget("SchematicPreview", scaledWidth, scaledHeight, true);
//#elseif MC >= 260200
            //$$ framebuffer =
                    //$$ new TextureTarget(
                            //$$ "SchematicPreview",
                            //$$ scaledWidth,
                            //$$ scaledHeight,
//#endif
//#if MC == 260200
                            //$$ true,
                            //$$ GpuFormat.RGBA8_UNORM);
//#elseif MC >= 260300
                            //$$ GpuFormat.RGBA8_UNORM,
                            //$$ GpuFormat.D32_FLOAT);
//#endif
//#if MC >= 260102
            //$$ return true;
        //$$ }
        //$$ if (framebuffer.width != scaledWidth || framebuffer.height != scaledHeight) {
            //$$ framebuffer.resize(scaledWidth, scaledHeight);
            //$$ return true;
        //$$ }
        //$$ return false;
    //$$ }
//$$
    //$$ private void renderOverlay(GuiGraphicsExtractor context, float tickDelta) {
        //$$ if (this.compactPreview) {
            //$$ return;
        //$$ }
        //$$ int mouseX = getMouseX();
        //$$ int mouseY = getMouseY();
        //$$ PreviewOverlay overlay = new PreviewOverlay(context);
        //$$ OnOffButton hoveredButton = null;
        //$$ for (AbstractWidget button : buttons) {
            //$$ if (!fullscreen
                    //$$ && (button == selectionButton
                            //$$ || button == layerButton
                            //$$ || button == axesButton)) {
                //$$ continue;
            //$$ }
            //$$ if (button == layerButton && !localSchematic) {
                //$$ continue;
            //$$ }
//#endif
//#if MC >= 260102 && MC < 260400
            //$$ button.extractRenderState(context, mouseX, mouseY, tickDelta);
//#endif
//#if MC == 260102
            //$$ // 26.x 的预览按钮是自绘控件，悬停提示需要手动绘制（最后统一画，避免被其他按钮盖住）
//#elseif MC == 260400
            //$$ button.extractRenderState(context);
//#endif
//#if MC >= 260102
            //$$ if (button.isHovered() && button instanceof OnOffButton onOffButton) {
                //$$ hoveredButton = onOffButton;
            //$$ }
        //$$ }
        //$$ lastHoveredButton = hoveredButton;
        //$$ // 全屏界面中延后到角点/渲染层面板绘制完成后再画提示，避免提示被面板盖住
        //$$ if (hoveredButton != null && !fullscreen) {
            //$$ drawButtonTooltip(overlay, hoveredButton.getHoverText().getString(), mouseX, mouseY);
        //$$ }
        //$$ renderAxes(overlay);
        //$$ renderBlockHighlight(overlay);
        //$$ renderSelectedBlockInfo(overlay);
    //$$ }
//$$
    //$$ /** 绘制以原理图 0,0,0 为原点、仅沿北侧与西侧边框的红色 X 轴和蓝色 Z 轴 */
    //$$ private void renderAxes(PreviewOverlay overlay) {
        //$$ if (!axesVisible || this.lastSchematic == null || renderer.renderer == null) {
            //$$ return;
        //$$ }
        //$$ Vec3i size = this.lastSchematic.getTotalSize();
        //$$ if (size == null || size.getX() <= 0 || size.getZ() <= 0) {
            //$$ return;
        //$$ }
        //$$ PreviewProjection projection = buildProjection();
        //$$ // Minecraft 的 +X 为东
        //$$ drawAxisLine(overlay, projection, 0.0, 0.0, 0.0, size.getX(), 0.0, 0.0, 0xFFFF3333, "E(X)");
        //$$ // Minecraft 的 +Z 为南，蓝色轴标识应为 S(Z)
        //$$ drawAxisLine(overlay, projection, 0.0, 0.0, 0.0, 0.0, 0.0, size.getZ(), 0xFF3333FF, "S(Z)");
    //$$ }
//$$
    //$$ private void drawAxisLine(
            //$$ PreviewOverlay overlay,
            //$$ PreviewProjection projection,
            //$$ double x0,
            //$$ double y0,
            //$$ double z0,
            //$$ double x1,
            //$$ double y1,
            //$$ double z1,
            //$$ int color,
            //$$ String label) {
        //$$ double[] start = projection.project(x0, y0, z0);
        //$$ double[] end = projection.project(x1, y1, z1);
        //$$ if (start == null || end == null) {
            //$$ return;
        //$$ }
        //$$ overlay.line(start[0], start[1], end[0], end[1], color);
        //$$ overlay.line(start[0], start[1] + 1, end[0], end[1] + 1, color);
        //$$ double dx = end[0] - start[0];
        //$$ double dy = end[1] - start[1];
        //$$ double length = Math.sqrt(dx * dx + dy * dy);
        //$$ if (length > 1.0E-4) {
            //$$ double ux = dx / length;
            //$$ double uy = dy / length;
            //$$ double arrow = 8.0;
            //$$ double angle = Math.toRadians(25.0);
            //$$ double cos = Math.cos(angle);
            //$$ double sin = Math.sin(angle);
            //$$ double ax = end[0] - arrow * (ux * cos - uy * sin);
            //$$ double ay = end[1] - arrow * (uy * cos + ux * sin);
            //$$ double bx = end[0] - arrow * (ux * cos + uy * sin);
            //$$ double by = end[1] - arrow * (uy * cos - ux * sin);
            //$$ overlay.line(end[0], end[1], ax, ay, color);
            //$$ overlay.line(end[0], end[1], bx, by, color);
        //$$ }
        //$$ overlay.text(label, (int) end[0] + 3, (int) end[1] - 10, color, true);
    //$$ }
//$$
    //$$ /**
     //$$ * 在全屏界面中于面板绘制完成后再绘制按钮悬停提示，确保提示位于最上层
     //$$ */
    //$$ public void renderButtonTooltip(GuiGraphicsExtractor context) {
        //$$ if (lastHoveredButton == null) {
            //$$ return;
        //$$ }
        //$$ PreviewOverlay overlay = new PreviewOverlay(context);
        //$$ drawButtonTooltip(
                //$$ overlay, lastHoveredButton.getHoverText().getString(), getMouseX(), getMouseY());
    //$$ }
//$$
    //$$ private void drawButtonTooltip(PreviewOverlay overlay, String text, int mouseX, int mouseY) {
        //$$ int screenWidth = mc.getWindow().getGuiScaledWidth();
        //$$ int width = overlay.textWidth(text) + 8;
        //$$ int x = Math.min(mouseX + 8, screenWidth - width - 2);
        //$$ int y = mouseY + 12;
        //$$ overlay.fill(x, y, x + width, y + 12, 0xF0000000);
        //$$ overlay.fill(x, y, x + width, y + 1, 0xFF55FFFF);
        //$$ overlay.text(text, x + 4, y + 3, 0xFFFFFFFF, false);
//#endif
    }

    private void toggleFullscreen(boolean fullscreen) {
        if (fullscreen) {
            if (this.fullscreen) {
                return; // 已处于全屏界面中，避免再叠加打开一层全屏界面
            }
//#if MC < 260200
            mc.setScreen(new GuiSchematicPreviewFullscreen(mc.screen, this));
        } else {
            if (mc.screen != null) {
                mc.screen.onClose();
//#else
            //$$ mc.gui.setScreen(new GuiSchematicPreviewFullscreen(mc.gui.screen(), this));
        //$$ } else {
//#endif
//#if MC == 260200
            //$$ if (mc.gui.screen() != null) {
                //$$ mc.gui.screen().onClose();
//#elseif MC >= 260300
            //$$ Screen screen = mc.gui.screen();
            //$$ if (screen != null) {
                //$$ screen.onClose();
//#endif
            }
        }
    }

    public void setFullScreen(boolean fullscreen) {
//#if MC < 260102
        boolean wasFullscreen = this.fullscreen;
//#endif
        this.fullscreen = fullscreen;
        if (fullscreenButton != null) {
            fullscreenButton.setOn(fullscreen);
//#if MC < 260102
        }
        // 仅在首次进入全屏时关闭角点选区；从方块选择/配置界面返回时保留当前状态
        if (fullscreen && !wasFullscreen) {
            this.selectionUiVisible = false;
            if (this.selectionButton != null) {
                this.selectionButton.setOn(false);
            }
//#endif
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
//#if MC == 11701
        //$$ float halfX = size.getX() * 0.5F;
        //$$ float height = size.getY() * 0.7F;
        //$$ float halfZ = size.getZ() * 0.5F;
        //$$ distance = Mth.sqrt(halfX * halfX + height * height + halfZ * halfZ) * 2.5F;
//#elseif MC >= 11904 && MC < 12101
        //$$ // MathHelper.magnitude is already the length of the vector, no extra sqrt here
        //$$ // (1.21's float overload returns the squared length, which is why the official code takes a
        //$$ // sqrt)
//#endif
//#if MC >= 11904
        distance =
//#endif
//#if MC >= 12101
                Mth.sqrt(
                                Mth.lengthSquared(
                                        size.getX() * 0.5F, size.getY() * 0.7F, size.getZ() * 0.5F))
                        * 2.0F;
//#elseif MC >= 11904 && MC < 12101
                //$$ (float) Mth.length(size.getX() * 0.5F, size.getY() * 0.7F, size.getZ() * 0.5F)
                        //$$ * 2.5F;
//#endif
        updateRendererCameraPos();
        renderer.resetPosition();
    }

    private void updateRendererCameraPos() {
        renderer.setRotation(-xRot, yRot);
//#if MC >= 11904
        Vector3f offset = getRotationVec(xRot, 180.0F + yRot).mul(-distance);
        renderer.setPos(rotOrigin.x + offset.x, rotOrigin.y + offset.y, rotOrigin.z + offset.z);
//#else
        //$$ Vector3f offset = getRotationVec(xRot, 180.0F + yRot);
        //$$ offset.mul(-distance);
        //$$ renderer.setPos(
                //$$ rotOrigin.x() + offset.x(), rotOrigin.y() + offset.y(), rotOrigin.z() + offset.z());
//#endif
//#if MC < 12108
    //$$ }
//$$
    //$$ public void setScissor(boolean scissor) {
        //$$ this.scissor = scissor;
//#endif
    }

    public void tick() {
        if (nonStatic) {
            renderer.tick();
            pollSelectionHotkeys();
            if (mouseDragging) {
//#if MC >= 11904
                int x = getMouseX();
                int y = getMouseY();
//#else
                //$$ int x = screenMouseX();
                //$$ int y = screenMouseY();
//#endif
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
//#if MC < 260102
        // 本地原理图使用预览内的层级规则，不跟随投影的渲染层
//#endif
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
//#if MC >= 12108
            layerFilter = LitematicaBridge.computeRenderLayerFilter(schematicFile);
//#else
            //$$ layerFilter = LitematicaBridge.computeRenderLayerFilter(schematicFile.toPath());
//#endif
            renderer.newSchematic(lastSchematic, layerFilter);
        } else {
            pendingLayerSignature = signature;
            pendingLayerSignatureTime = now;
        }
    }

//#if MC >= 11904 && MC < 260102
    private int getMouseX() {
//#elseif MC == 11701
    //$$ private int screenMouseX() {
//#endif
//#if MC < 260102
        return (int)
                (mc.mouseHandler.xpos()
                        * mc.getWindow().getGuiScaledWidth()
                        / mc.getWindow().getScreenWidth());
    }

//#endif
//#if MC >= 11904 && MC < 260102
    private int getMouseY() {
//#elseif MC == 11701
    //$$ private int screenMouseY() {
//#endif
//#if MC < 260102
        return (int)
                (mc.mouseHandler.ypos()
                        * mc.getWindow().getGuiScaledHeight()
                        / mc.getWindow().getScreenHeight());
    }

    /** 选区角点（.litematic 文件坐标），未设置时返回 null */
//#endif
    @Nullable
    public BlockPos getSelectionCornerFile(int corner) {
        BlockPos renderPos = corner == 1 ? selectionCorner1 : selectionCorner2;
        if (renderPos == null || renderer.renderer == null) {
            return null;
        }
        return renderer.renderer.toSchematicPos(renderPos);
    }

//#if MC < 260102
    /** 用 .litematic 文件坐标设置选区角点（坐标输入框使用） */
//#endif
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
//#if MC < 260102
        }
    }

    /** 轮询「角点1/2坐标同步」快捷键：界面内直接读取物理按键，按下沿触发一次 */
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
    public boolean isHotkeyHeld(ConfigHotkey hotkey) {
        List<Integer> keys = hotkey.getKeybind().getKeys();
        if (keys.isEmpty()) {
            return false;
        }
        for (int key : keys) {
//#endif
//#if MC >= 12110 && MC < 260102
            if (key < 0 || !InputConstants.isKeyDown(mc.getWindow(), key)) {
//#elseif MC < 12110
            //$$ if (key < 0 || !InputConstants.isKeyDown(mc.getWindow().getWindow(), key)) {
//#endif
//#if MC < 260102
                return false;
            }
        }
        return true;
    }

    /** 取当前选中的方块（没有则取悬停方块）作为角点 */
    private void applySelectionCornerFromCurrentBlock(int corner) {
        BlockPos target = selectedBlock != null ? selectedBlock : hoveredBlock;
        if (target != null) {
            setSelectionCorner(corner, target);
//#endif
        }
    }

    private void toggleSelectionUi(boolean visible) {
        selectionUiVisible = visible;
    }

    public boolean isSelectionUiVisible() {
        return selectionUiVisible;
    }

//#if MC < 260102
    /** 当前准星/鼠标悬停的方块状态（供填充工具中键选取） */
    @Nullable
    public BlockState getHoveredBlockState() {
        if (this.hoveredBlock == null || this.renderer.renderer == null) {
            return null;
        }
        return this.renderer.renderer.getHoverBlockState(this.hoveredBlock);
    }

    /** 是否本地原理图（非从「已加载原理图」同步而来），决定渲染层规则按钮是否可用 */
//#endif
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

//#if MC < 260102
    /** 当前轴向上的原理图长度（层级取值范围 0..size-1） */
//#endif
    public int getLocalLayerAxisSize() {
        if (lastSchematic == null) {
            return 1;
        }
        Vec3i size = lastSchematic.getTotalSize();
        if (size == null) {
            return 1;
        }
        int value =
                switch (localLayerAxis) {
                    case X -> size.getX();
                    case Z -> size.getZ();
                    default -> size.getY();
                };
        return Math.max(1, value);
    }

//#if MC < 260102
    /** 读取当前模式下生效的层级数值（LAYER_RANGE 的 isMax 区分最大/最小值） */
//#endif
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
        int next =
                forward
                        ? (index + 1) % LAYER_MODE_ORDER.length
                        : (index + LAYER_MODE_ORDER.length - 1) % LAYER_MODE_ORDER.length;
        localLayerMode = LAYER_MODE_ORDER[next];
        clampLocalLayerValues();
        applyLocalLayerFilter();
    }

    public void cycleLocalLayerAxis(boolean forward) {
        Direction.Axis[] axes = Direction.Axis.values();
        int next =
                forward
                        ? (localLayerAxis.ordinal() + 1) % axes.length
                        : (localLayerAxis.ordinal() + axes.length - 1) % axes.length;
        localLayerAxis = axes[next];
        clampLocalLayerValues();
        applyLocalLayerFilter();
    }

//#if MC < 260102
    /**
     * 设置层级数值：超出原理图轴向长度视为无效（不生效）。
     * LAYER_RANGE 下会保持 min ≤ max，与投影的层级范围行为一致。
     */
//#endif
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
//#if MC < 260400
        localLayerSingle = Mth.clamp(localLayerSingle, 0, max);
        localLayerAbove = Mth.clamp(localLayerAbove, 0, max);
        localLayerBelow = Mth.clamp(localLayerBelow, 0, max);
        localLayerRangeMin = Mth.clamp(localLayerRangeMin, 0, max);
        localLayerRangeMax = Mth.clamp(localLayerRangeMax, 0, max);
//#else
        //$$ localLayerSingle = clampValue(localLayerSingle, 0, max);
        //$$ localLayerAbove = clampValue(localLayerAbove, 0, max);
        //$$ localLayerBelow = clampValue(localLayerBelow, 0, max);
        //$$ localLayerRangeMin = clampValue(localLayerRangeMin, 0, max);
        //$$ localLayerRangeMax = clampValue(localLayerRangeMax, 0, max);
//#endif
        if (localLayerRangeMin > localLayerRangeMax) {
            int temp = localLayerRangeMin;
            localLayerRangeMin = localLayerRangeMax;
            localLayerRangeMax = temp;
        }
    }

//#if MC < 260102
    /** 当前生效的渲染层过滤：本地原理图使用面板规则，同步来源使用投影规则 */
//#endif
    @Nullable
    private LayerFilter effectiveLayerFilter() {
        if (localSchematic) {
            return buildLocalLayerFilter();
        }
        return layerFilter;
    }

//#if MC < 260102
    /** 本地层级规则 → 渲染器过滤（数值为原理图内部 0 基坐标，换算为文件坐标） */
//#endif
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

//#if MC < 260102
    /**
     * 全屏预览：从鼠标位置向原理图发射体素射线，更新悬停方块。
     * 使用 WorldSchematicWrapper#getBlockState，因此天然遵守「同步投影渲染层」过滤：
     * 只有实际被渲染出来的方块才能被选中。
     */
//#else
    //$$ private void pollSelectionHotkeys() {
        //$$ if (!fullscreen) {
            //$$ selectionHotkey1Held = false;
            //$$ selectionHotkey2Held = false;
            //$$ return;
        //$$ }
        //$$ boolean held1 = isHotkeyHeld(Hotkeys.PREVIEW_CORNER_1);
        //$$ if (held1 && !selectionHotkey1Held) {
            //$$ applySelectionCornerFromCurrentBlock(1);
        //$$ }
        //$$ selectionHotkey1Held = held1;
        //$$ boolean held2 = isHotkeyHeld(Hotkeys.PREVIEW_CORNER_2);
        //$$ if (held2 && !selectionHotkey2Held) {
            //$$ applySelectionCornerFromCurrentBlock(2);
        //$$ }
        //$$ selectionHotkey2Held = held2;
    //$$ }
//$$
//#endif
//#if MC == 260102
    //$$ /** 界面内直接读取物理按键状态（malilib 的 INGAME 热键在 GUI 中不会更新） */
//#endif
//#if MC >= 260102
    //$$ public boolean isHotkeyHeld(ConfigHotkey hotkey) {
        //$$ List<Integer> keys = hotkey.getKeybind().getKeys();
        //$$ if (keys.isEmpty()) {
            //$$ return false;
        //$$ }
        //$$ for (int key : keys) {
//#endif
//#if MC >= 260102 && MC < 260300
            //$$ if (key < 0 || !InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), key)) {
//#elseif MC >= 260300
            //$$ if (key < 0 || !InputConstants.isKeyDown(key)) {
//#endif
//#if MC >= 260102
                //$$ return false;
            //$$ }
        //$$ }
        //$$ return true;
    //$$ }
//$$
    //$$ private void applySelectionCornerFromCurrentBlock(int corner) {
        //$$ BlockPos target = selectedBlock != null ? selectedBlock : hoveredBlock;
        //$$ if (target != null) {
            //$$ setSelectionCorner(corner, target);
        //$$ }
    //$$ }
//$$
//#endif
    private void updateHoveredBlock() {
        if (!fullscreen
                || renderer.renderer == null
                || lastSchematic == null
                || renderer.isBuildingTerrainOrStart()) {
            hoveredBlock = null;
            hasHoverState = false;
            return;
        }
//#if MC >= 11904
        int mouseX = getMouseX();
        int mouseY = getMouseY();
//#else
        //$$ int mouseX = screenMouseX();
        //$$ int mouseY = screenMouseY();
//#endif
        if (mouseX < this.x
                || mouseX >= this.x + this.width
                || mouseY < this.y
                || mouseY >= this.y + this.height) {
            hoveredBlock = null;
            hasHoverState = false;
            return;
        }
//#if MC < 260102
        // 鼠标、相机位置和角度都没变化时无需重复射线检测
//#endif
        if (hasHoverState
                && mouseX == lastHoverMouseX
                && mouseY == lastHoverMouseY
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
        double dirX =
                projection.fx
                        + projection.rx * (ndcX * projection.tanHalf * projection.aspect)
                        + projection.ux * (ndcY * projection.tanHalf);
        double dirY =
                projection.fy
                        + projection.ry * (ndcX * projection.tanHalf * projection.aspect)
                        + projection.uy * (ndcY * projection.tanHalf);
        double dirZ =
                projection.fz
                        + projection.rz * (ndcX * projection.tanHalf * projection.aspect)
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
//#if MC < 260102
        // 先做射线-AABB 求进入距离，避免在远离模型时无意义地逐格遍历
//#endif
        double tMin = 0.0;
        double tMax = maxDist;
//#if MC < 260102
        double[][] bounds = {
            {0.0, size.getX()},
            {0.0, size.getY()},
            {0.0, size.getZ()}
        };
//#else
        //$$ double[][] bounds = {{0.0, size.getX()}, {0.0, size.getY()}, {0.0, size.getZ()}};
//#endif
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
        double tMaxX =
                dirX == 0 ? Double.MAX_VALUE : ((stepX > 0 ? x + 1 : x) - projection.camX) / dirX;
        double tMaxY =
                dirY == 0 ? Double.MAX_VALUE : ((stepY > 0 ? y + 1 : y) - projection.camY) / dirY;
        double tMaxZ =
                dirZ == 0 ? Double.MAX_VALUE : ((stepZ > 0 ? z + 1 : z) - projection.camZ) / dirZ;
//#if MC < 260102
        // 射线从 AABB 入口开始，可能已经越过某些轴的下一个边界，先推进到当前 t 之后
//#endif
        while (tMaxX < t) tMaxX += tDeltaX;
        while (tMaxY < t) tMaxY += tDeltaY;
        while (tMaxZ < t) tMaxZ += tDeltaZ;

        BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 4096 && t <= tMax; i++) {
            mutable.set(x, y, z);
            var state = renderer.renderer.getHoverBlockState(mutable);
            if (state != null
                    && !state.isAir()
                    && (state.getRenderShape() != RenderShape.INVISIBLE
                            || !state.getFluidState().isEmpty())) {
//#if MC < 260102
                // 按方块实际模型轮廓做碰撞：台阶、活板门、栅栏等只命中可见部分
//#endif
                var shape = renderer.renderer.getHoverOutline(mutable);
                if (shape != null && !shape.isEmpty()) {
//#if MC < 260102
                    for (var box : shape.toAabbs()) {
//#else
                    //$$ for (AABB box : shape.toAabbs()) {
//#endif
                        double hit =
                                intersectBox(
                                        projection.camX,
                                        projection.camY,
                                        projection.camZ,
                                        dirX,
                                        dirY,
                                        dirZ,
                                        x + box.minX,
                                        y + box.minY,
                                        z + box.minZ,
                                        x + box.maxX,
                                        y + box.maxY,
                                        z + box.maxZ);
                        if (hit >= t - 0.001) {
                            hoveredBlock = mutable.immutable();
                            return;
                        }
                    }
                } else if (!state.getFluidState().isEmpty()) {
//#if MC < 260102

//#endif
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

//#if MC < 260102
    /** 射线与轴对齐盒相交，返回进入距离；未相交返回 -1 */
//#endif
    private static double intersectBox(
            double ox,
            double oy,
            double oz,
            double dx,
            double dy,
            double dz,
            double minX,
            double minY,
            double minZ,
            double maxX,
            double maxY,
            double maxZ) {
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

//#if MC < 260102
    /** 构建与 3D 预览相机一致的投影参数（用于把方块角点投影到 GUI 坐标） */
//#endif
    private PreviewProjection buildProjection() {
        PreviewProjection projection = new PreviewProjection();
        projection.camX = renderer.lastRenderX();
        projection.camY = renderer.lastRenderY();
        projection.camZ = renderer.lastRenderZ();
//#if MC < 260102

        // 由相机俯仰/偏航直接计算基向量（各版本通用）：
        // 视图旋转 rotationYXZ(yaw, pitch)，其逆作用于 (0,0,-1)/(1,0,0)/(0,1,0)。
//#endif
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
//#if MC < 260102

//#endif
        projection.tanHalf = Math.tan(Math.toRadians(PreviewOptions.PREVIEW_FOV * 0.5));
        projection.aspect = this.width / (double) this.height;
        projection.centerX = this.x + this.width * 0.5;
        projection.centerY = this.y + this.height * 0.5;
        projection.halfW = this.width * 0.5;
        projection.halfH = this.height * 0.5;
        return projection;
    }

//#if MC < 260102
    /** 绘制以原理图 0,0,0 为原点、仅沿北侧与西侧边框的红色 X 轴和蓝色 Z 轴 */
    private void renderAxes(PreviewOverlay overlay) {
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

    private void drawAxisLine(
            PreviewOverlay overlay,
            PreviewProjection projection,
            double x0,
            double y0,
            double z0,
            double x1,
            double y1,
            double z1,
            int color,
            String label) {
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

    /** 绘制悬停（白色）与已选中（黄色）方块的 2D 投影线框 */
//#endif
    private void renderBlockHighlight(PreviewOverlay overlay) {
        if (!fullscreen || renderer.renderer == null) {
            return;
        }
        PreviewProjection projection = buildProjection();
//#if MC < 260102
        // 角点选区关闭时，同时移除 3D 场景中的选区高亮与角点轮廓
        if (selectionUiVisible) {
            // 选区立方体表面以低透明度白色高亮
            renderSelectionFill(overlay, projection);
            drawCornerOutline(overlay, selectionCorner1, 0xFFFF3333, projection);
            drawCornerOutline(overlay, selectionCorner2, 0xFF3333FF, projection);
        }
//#else
        //$$ renderSelectionFill(overlay, projection);
//#endif
        if (selectedBlock != null) {
            drawBlockOutline(overlay, selectedBlock, 0xFFFFFF00, projection);
        }
        if (hoveredBlock != null && !hoveredBlock.equals(selectedBlock)) {
            drawBlockOutline(overlay, hoveredBlock, 0xFFFFFFFF, projection);
        }
//#if MC >= 260102
        //$$ drawCornerOutline(overlay, selectionCorner1, 0xFFFF3333, projection);
        //$$ drawCornerOutline(overlay, selectionCorner2, 0xFF3333FF, projection);
//#endif
    }

    private void drawCornerOutline(
            PreviewOverlay overlay,
            @Nullable BlockPos pos,
            int color,
            PreviewProjection projection) {
        if (pos == null) {
            return;
        }
        drawBoxOutline(
                overlay,
                pos.getX(),
                pos.getY(),
                pos.getZ(),
                pos.getX() + 1.0,
                pos.getY() + 1.0,
                pos.getZ() + 1.0,
                color,
                projection);
    }

    private void drawBlockOutline(
            PreviewOverlay overlay, BlockPos pos, int color, PreviewProjection projection) {
//#if MC < 260102
        // 使用方块实际模型轮廓（台阶/活板门等），与碰撞检测保持一致
//#endif
        List<AABB> boxes = getCachedOutlineBoxes(pos);
        if (boxes.isEmpty()) {
            drawBoxOutline(
                    overlay,
                    pos.getX(),
                    pos.getY(),
                    pos.getZ(),
                    pos.getX() + 1.0,
                    pos.getY() + 1.0,
                    pos.getZ() + 1.0,
                    color,
                    projection);
            return;
        }
//#if MC < 260102
        for (var box : boxes) {
//#else
        //$$ for (AABB box : boxes) {
//#endif
            drawBoxOutline(
                    overlay,
                    pos.getX() + box.minX,
                    pos.getY() + box.minY,
                    pos.getZ() + box.minZ,
                    pos.getX() + box.maxX,
                    pos.getY() + box.maxY,
                    pos.getZ() + box.maxZ,
                    color,
                    projection);
        }
    }

//#if MC < 260102
    /** 带两格缓存的轮廓盒读取（悬停与选中方块各占一格） */
//#endif
    private List<AABB> getCachedOutlineBoxes(BlockPos pos) {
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
        List<AABB> boxes =
                shape == null || shape.isEmpty() ? Collections.emptyList() : shape.toAabbs();
        if (outlineCachePos1 == null || outlineCachePos1.equals(pos)) {
            outlineCachePos1 = pos;
            outlineCacheBoxes1 = boxes;
        } else {
            outlineCachePos2 = pos;
            outlineCacheBoxes2 = boxes;
        }
        return boxes;
    }

    private void drawBoxOutline(
            PreviewOverlay overlay,
            double x0,
            double y0,
            double z0,
            double x1,
            double y1,
            double z1,
            int color,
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

//#if MC < 260102
    /** 选区长方体的表面填充：只画朝向相机的面，避免背面叠加导致颜色变深 */
//#endif
    private void renderSelectionFill(PreviewOverlay overlay, PreviewProjection projection) {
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
        boolean inside =
                projection.camX > x0
                        && projection.camX < x1
                        && projection.camY > y0
                        && projection.camY < y1
                        && projection.camZ > z0
                        && projection.camZ < z1;
        if (inside || projection.camX < x0) {
            addSelectionQuad(
                    overlay,
                    projection,
                    color,
                    new double[] {x0, y0, z0},
                    new double[] {x0, y0, z1},
                    new double[] {x0, y1, z1},
                    new double[] {x0, y1, z0});
        }
        if (inside || projection.camX > x1) {
            addSelectionQuad(
                    overlay,
                    projection,
                    color,
                    new double[] {x1, y0, z1},
                    new double[] {x1, y0, z0},
                    new double[] {x1, y1, z0},
                    new double[] {x1, y1, z1});
        }
        if (inside || projection.camY < y0) {
            addSelectionQuad(
                    overlay,
                    projection,
                    color,
                    new double[] {x0, y0, z1},
                    new double[] {x1, y0, z1},
                    new double[] {x1, y0, z0},
                    new double[] {x0, y0, z0});
        }
        if (inside || projection.camY > y1) {
            addSelectionQuad(
                    overlay,
                    projection,
                    color,
                    new double[] {x0, y1, z0},
                    new double[] {x1, y1, z0},
                    new double[] {x1, y1, z1},
                    new double[] {x0, y1, z1});
        }
        if (inside || projection.camZ < z0) {
            addSelectionQuad(
                    overlay,
                    projection,
                    color,
                    new double[] {x1, y0, z0},
                    new double[] {x1, y1, z0},
                    new double[] {x0, y1, z0},
                    new double[] {x0, y0, z0});
        }
        if (inside || projection.camZ > z1) {
            addSelectionQuad(
                    overlay,
                    projection,
                    color,
                    new double[] {x0, y0, z1},
                    new double[] {x0, y1, z1},
                    new double[] {x1, y1, z1},
                    new double[] {x1, y0, z1});
        }
    }

    private void addSelectionQuad(
            PreviewOverlay overlay, PreviewProjection projection, int color, double[]... corners) {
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

//#if MC < 260102
    private static String tr(String key, Object... args) {
        return I18n.get(key, args);
    }

    /** 左击方块后显示的详情面板（含相对 .litematic 文件的坐标） */
//#endif
    private void renderSelectedBlockInfo(PreviewOverlay overlay) {
        if (!fullscreen || selectedBlock == null || renderer.renderer == null) {
            return;
        }
        var state = renderer.renderer.getHoverBlockState(selectedBlock);
        BlockPos filePos = renderer.renderer.toSchematicPos(selectedBlock);
        String stateText = state.toString();
        int maxTextWidth = Math.max(80, this.width - 40);
//#if MC < 260102
        if (this.textRenderer.width(stateText) > maxTextWidth) {
            stateText = this.textRenderer.plainSubstrByWidth(stateText, maxTextWidth - 10) + "...";
        }
//#endif
//#if MC == 11701
        //$$ String blockId = Registry.BLOCK.getKey(state.getBlock()).toString();
//#elseif MC >= 260102
        //$$ if (mc.font.width(stateText) > maxTextWidth) {
            //$$ stateText = mc.font.plainSubstrByWidth(stateText, maxTextWidth - 10) + "...";
        //$$ }
//#endif
//#if MC >= 11904
        String blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
//#endif
        String[] lines = {
//#if MC < 260102
            tr("litematlist.preview.block_info.name", state.getBlock().getName().getString()),
            tr("litematlist.preview.block_info.id", blockId),
            tr(
//#else
            //$$ I18n.get("litematlist.preview.block_info.name", state.getBlock().getName().getString()),
            //$$ I18n.get("litematlist.preview.block_info.id", blockId),
            //$$ I18n.get(
//#endif
                    "litematlist.preview.block_info.pos",
                    filePos.getX(),
                    filePos.getY(),
                    filePos.getZ()),
//#if MC < 260102
            tr("litematlist.preview.block_info.state", stateText)
//#else
            //$$ I18n.get("litematlist.preview.block_info.state", stateText)
//#endif
        };
        int lineHeight = 10;
        int panelWidth = 0;
        for (String line : lines) {
//#if MC < 260102
            panelWidth = Math.max(panelWidth, this.textRenderer.width(line));
//#else
            //$$ panelWidth = Math.max(panelWidth, mc.font.width(line));
//#endif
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
        overlay.text(
//#if MC < 260102
                tr("litematlist.preview.block_info.hint"),
//#else
                //$$ I18n.get("litematlist.preview.block_info.hint"),
//#endif
                panelX + 6,
                panelY + panelHeight + 3,
                0xFFAAAAAA,
                false);
//#if MC < 260102

        // 容器方块：在右侧显示容器内物品（原版容器 UI 风格）
//#endif
        renderSelectedContainer(overlay);
    }

//#if MC < 260102
    /** 选中容器方块时，在屏幕右侧以原版容器 UI 风格显示其中的物品 */
//#endif
    private void renderSelectedContainer(PreviewOverlay overlay) {
        if (!fullscreen || selectedBlock == null || renderer.renderer == null) {
            return;
        }
        if (!Configs.FeatureToggles.CALCULATE_CONTAINER_DATA.getBooleanValue()) {
            return;
        }
        BlockEntity blockEntity = renderer.renderer.getHoverBlockEntity(selectedBlock);
        if (!(blockEntity instanceof Container inventory)) {
            return;
        }
        int size = inventory.getContainerSize();
        if (size <= 0) {
            return;
        }
        boolean furnaceLike = blockEntity instanceof AbstractFurnaceBlockEntity;
        int columns;
        int rows;
        if (furnaceLike || size == 9) {
//#if MC < 260102
            // 熔炉类：输入/燃料/输出特殊排版；合成器、投掷器、发射器：3x3
//#endif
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
//#if MC < 260102
        // 容器 UI 固定在右上方，距离窗口顶部 22px
//#endif
        int panelY = this.y + 22;

//#if MC < 260102
        // 原版容器风格：浅灰底 + 黑色边框 + 深色槽位
//#endif
        overlay.fill(panelX, panelY, panelX + panelWidth, panelY + panelHeight, 0xFFC6C6C6);
        overlay.fill(panelX, panelY, panelX + panelWidth, panelY + 1, 0xFF000000);
        overlay.fill(
                panelX,
                panelY + panelHeight - 1,
                panelX + panelWidth,
                panelY + panelHeight,
                0xFF000000);
        overlay.fill(panelX, panelY, panelX + 1, panelY + panelHeight, 0xFF000000);
        overlay.fill(
                panelX + panelWidth - 1,
                panelY,
                panelX + panelWidth,
                panelY + panelHeight,
                0xFF000000);

//#if MC < 260102
        BlockState containerState = renderer.renderer.getHoverBlockState(selectedBlock);
//#else
        //$$ var containerState = renderer.renderer.getHoverBlockState(selectedBlock);
//#endif
        String title = containerState.getBlock().getName().getString();
        overlay.text(title, panelX + 8, panelY + 6, 0xFF404040, false);
//#if MC < 260102
        // 容器名称右侧显示其物品形式图标
//#endif
        ItemStack iconStack = containerState.getBlock().asItem().getDefaultInstance();
        if (!iconStack.isEmpty()) {
//#if MC < 260102
            overlay.item(iconStack, panelX + 8 + this.textRenderer.width(title) + 4, panelY + 2);
        }

//#else
            //$$ overlay.item(iconStack, panelX + 8 + mc.font.width(title) + 4, panelY + 2);
        //$$ }
//#endif
        if (furnaceLike) {
//#if MC < 260102
            // 输入 → 输出 的箭头，燃料在输入下方
//#endif
            String arrow = "→";
//#if MC < 260102
            int arrowX = panelX + 8 + slotSize + (slotSize - this.textRenderer.width(arrow)) / 2;
//#else
            //$$ int arrowX = panelX + 8 + slotSize + (slotSize - mc.font.width(arrow)) / 2;
//#endif
            int arrowY = panelY + 18 + slotSize + 5;
            overlay.text(arrow, arrowX, arrowY, 0xFF404040, false);
        }
//#if MC < 260102

//#endif
        for (int index = 0; index < size; index++) {
            int column;
            int row;
            if (furnaceLike) {
//#if MC < 260102
                // 原版熔炉布局：0=输入（左上）、1=燃料（左下）、2=输出（右中）
//#endif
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
            overlay.fill(
                    slotX + 1, slotY + 1, slotX + slotSize - 1, slotY + slotSize - 1, 0xFF8B8B8B);
            ItemStack stack = inventory.getItem(index);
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

//#if MC < 260102
        /** @return {screenX, screenY}；点在相机后方时返回 null */
//#else
        //$$ @Nullable
//#endif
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
            return new double[] {centerX + ndcX * halfW, centerY - ndcY * halfH};
        }
    }

//#if MC >= 260102
    //$$ private int getMouseX() {
//#endif
//#if MC >= 260102 && MC < 260400
        //$$ return (int)
                //$$ (mc.mouseHandler.xpos()
                        //$$ * mc.getWindow().getGuiScaledWidth()
                        //$$ / mc.getWindow().getScreenWidth());
//#elseif MC == 260400
        //$$ return (int) mc.mouseHandler.getScaledXPos(mc.getWindow());
//#endif
//#if MC >= 260102
    //$$ }
//$$
    //$$ private int getMouseY() {
//#endif
//#if MC >= 260102 && MC < 260400
        //$$ return (int)
                //$$ (mc.mouseHandler.ypos()
                        //$$ * mc.getWindow().getGuiScaledHeight()
                        //$$ / mc.getWindow().getScreenHeight());
//#elseif MC == 260400
        //$$ return (int) mc.mouseHandler.getScaledYPos(mc.getWindow());
//#endif
//#if MC >= 260102
    //$$ }
//$$
//#endif
    private void mouseDragged(int deltaX, int deltaY) {
        float dX = ((float) deltaX / width) * 180.0F;
        float dY = ((float) deltaY / height) * 180.0F;
        if (freecam) {
            renderer.setRotation(renderer.getPitch() - dY, renderer.getYaw() - dX);
        } else {
            yRot = Mth.wrapDegrees(yRot - dX);
//#if MC < 260400
            xRot = Mth.clamp(xRot + dY, -90.0F, 90.0F);
//#else
            //$$ xRot = clampValue(xRot + dY, -90.0F, 90.0F);
//#endif
            updateRendererCameraPos();
        }
    }

    @Override
//#if MC >= 12110
    protected boolean onMouseClickedImpl(MouseButtonEvent click, boolean doubleClick) {
//#else
    //$$ protected boolean onMouseClickedImpl(int mouseX, int mouseY, int mouseButton) {
//#endif
        if (nonStatic) {
//#if MC < 260102
            for (AbstractWidget button : buttons) {
                if (!fullscreen && (button == selectionButton || button == layerButton)) {
                    continue;
                }
                if (button == layerButton && !localSchematic) {
                    continue;
                }
//#endif
//#if MC >= 12110 && MC < 260102
                if (button.mouseClicked(click, doubleClick)) {
//#elseif MC < 12110
                //$$ if (button.mouseClicked(mouseX, mouseY, mouseButton)) {
//#endif
//#if MC < 260102
                    return true;
                }
            }
            // Ctrl+左键设置角点1，Ctrl+右键设置角点2（参考投影模组的角点选区）
//#endif
//#if MC >= 12110 && MC < 260102
            boolean ctrlDown =
                    InputConstants.isKeyDown(mc.getWindow(), InputConstants.KEY_LCONTROL)
                            || InputConstants.isKeyDown(
                                    mc.getWindow(), InputConstants.KEY_RCONTROL);
//#elseif MC < 12110
            //$$ boolean ctrlDown = Screen.hasControlDown();
            //$$ if (ctrlDown && hoveredBlock != null && (mouseButton == 0 || mouseButton == 1)) {
                //$$ setSelectionCorner(mouseButton == 0 ? 1 : 2, hoveredBlock);
//#else
            //$$ if (!this.compactPreview) {
                //$$ for (AbstractWidget button : buttons) {
                    //$$ if (!fullscreen
                            //$$ && (button == selectionButton
                                    //$$ || button == layerButton
                                    //$$ || button == axesButton)) {
                        //$$ continue;
                    //$$ }
                    //$$ if (button == layerButton && !localSchematic) {
                        //$$ continue;
                    //$$ }
                    //$$ if (button.mouseClicked(click, doubleClick)) {
                        //$$ return true;
                    //$$ }
                //$$ }
            //$$ }
            //$$ boolean ctrlDown = Minecraft.getInstance().hasControlDown();
//#endif
//#if MC >= 12110 && MC < 260300
            if (ctrlDown && hoveredBlock != null && (click.button() == 0 || click.button() == 1)) {
                setSelectionCorner(click.button() == 0 ? 1 : 2, hoveredBlock);
//#elseif MC >= 260300
            //$$ if (ctrlDown
                    //$$ && hoveredBlock != null
                    //$$ && (click.button() == SDLMouse.SDL_BUTTON_LEFT
                            //$$ || click.button() == SDLMouse.SDL_BUTTON_RIGHT)) {
                //$$ setSelectionCorner(
                        //$$ click.button() == SDLMouse.SDL_BUTTON_LEFT ? 1 : 2, hoveredBlock);
//#endif
                leftPressBlock = null;
                return true;
            }
//#if MC >= 12110 && MC < 260300
            if (click.button() == 0) {
//#elseif MC < 12110
            //$$ if (mouseButton == 0) {
                //$$ lastMouseX = mouseX;
                //$$ lastMouseY = mouseY;
//#else
            //$$ if (click.button() == SDLMouse.SDL_BUTTON_LEFT) {
//#endif
//#if MC >= 12110
                lastMouseX = (int) click.x();
                lastMouseY = (int) click.y();
//#endif
//#if MC < 260102
                // 记录按下时是否指向方块，松开时未拖动则视为“查看详情”
//#endif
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
//#if MC >= 12110
    public void onMouseReleasedImpl(MouseButtonEvent click) {
//#else
    //$$ public void onMouseReleasedImpl(int mouseX, int mouseY, int mouseButton) {
        //$$ if (nonStatic && mouseButton == 0) {
//#endif
//#if MC >= 12110 && MC < 260300
        if (nonStatic && click.button() == 0) {
//#elseif MC >= 260300
        //$$ if (nonStatic && click.button() == SDLMouse.SDL_BUTTON_LEFT) {
//#endif
            if (leftPressed && !leftDragged) {
//#if MC < 260102
                // 未拖动：左击方块查看详情，点击空白处关闭；
                // 配置 UI 上的点击不会进入这里，因此不会清空已选方块
//#endif
                selectedBlock = leftPressBlock;
            }
            leftPressed = false;
            leftPressBlock = null;
            leftDragged = false;
            mouseDragging = false;
        }
    }

    @Override
//#if MC >= 12101
    public boolean onMouseScrolledImpl(
//#else
    //$$ public boolean onMouseScrolledImpl(int mouseX, int mouseY, double verticalAmount) {
//#endif
//#if MC >= 12110
            double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
//#elseif MC >= 12101 && MC < 12110
            //$$ int mouseX, int mouseY, double horizontalAmount, double verticalAmount) {
//#endif
        if (nonStatic) {
            if (verticalAmount != 0.0F) {
                float am = -(float) verticalAmount;
                if (freecam) {
                    am *=
                            2.0F
//#if MC < 12110
                                    //$$ * (Screen.hasShiftDown() ? 2.0F : 1.0F)
                                    //$$ * (Screen.hasControlDown() ? 2.0F : 1.0F);
//#endif
//#if MC >= 12110
                                    * (Minecraft.getInstance().hasShiftDown() ? 2.0F : 1.0F)
                                    * (Minecraft.getInstance().hasControlDown() ? 2.0F : 1.0F);
//#elseif MC == 11701
                    //$$ Vector3f move = getRotationVec(renderer.getPitch(), renderer.getYaw());
                    //$$ move.mul(am);
//#endif
//#if MC >= 11904
                    Vector3f move = getRotationVec(renderer.getPitch(), renderer.getYaw()).mul(am);
//#endif
                    renderer.setPos(
//#if MC >= 11904
                            renderer.getX() + move.x,
                            renderer.getY() + move.y,
                            renderer.getZ() + move.z);
//#else
                            //$$ renderer.getX() + move.x(),
                            //$$ renderer.getY() + move.y(),
                            //$$ renderer.getZ() + move.z());
//#endif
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
//#if MC >= 11904
        private final Quaternionf rotation = new Quaternionf();
//#endif
        private final Vector3f lastRenderPos = new Vector3f();
        private final Vector3f prevPos = new Vector3f();
        private final Vector3f pos = new Vector3f(0.0F, 2.0F, 100.0F);
//#if MC >= 11904
        private final Vector2f lastRenderRot = new Vector2f();
//#else
        //$$ private float prevPitch;
        //$$ private float prevYaw;
//#endif
//#if MC < 260102

        /** 最近一帧插值后的相机俯仰/偏航（跨版本统一读取） */
//#endif
        private float lastRenderPitchDeg;
//#if MC < 260102

//#endif
        private float lastRenderYawDeg;
//#if MC >= 11904
        private final Vector2f prevRot = new Vector2f();
        private final Vector2f rot = new Vector2f();
//#else
        //$$ private float pitch;
        //$$ private float yaw;
//#endif
//#if MC >= 12110
        private final CameraRenderState cameraRenderState = new CameraRenderState();
//#endif
        private SchematicPreviewRenderer renderer;
        private int lastChunksBuilt;
        private boolean schematicNew;
//#if MC >= 12108 && MC < 260102
        @Nullable private PerspectiveProjectionMatrixBuffer projectionMatrix;
//#elseif MC >= 260300
        //$$ private final Projection projection = new Projection();
//#endif
//#if MC >= 260102
        //$$ @Nullable private ProjectionMatrixBuffer projectionMatrix;
//#endif
//#if MC >= 12111
        //$$ @Nullable private GpuBuffer globalUniform;
//#endif

        private Renderer(Minecraft mc) {
            this.mc = mc;
        }

        private void tick() {
            resetPosition();
        }

        private void resetPosition() {
//#if MC >= 11904
            prevPos.set(pos);
            prevRot.set(rot);
//#else
            //$$ prevPos.load(pos);
            //$$ prevPitch = pitch;
            //$$ prevYaw = yaw;
//#endif
        }

        private float getX() {
//#if MC >= 11904
            return pos.x;
//#else
            //$$ return pos.x();
//#endif
        }

        private float getY() {
//#if MC >= 11904
            return pos.y;
//#else
            //$$ return pos.y();
//#endif
        }

        private float getZ() {
//#if MC >= 11904
            return pos.z;
//#else
            //$$ return pos.z();
//#endif
        }

        private float lastRenderX() {
//#if MC >= 11904
            return lastRenderPos.x;
//#else
            //$$ return lastRenderPos.x();
//#endif
        }

        private float lastRenderY() {
//#if MC >= 11904
            return lastRenderPos.y;
//#else
            //$$ return lastRenderPos.y();
//#endif
        }

        private float lastRenderZ() {
//#if MC >= 11904
            return lastRenderPos.z;
//#else
            //$$ return lastRenderPos.z();
//#endif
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
//#if MC >= 11904
            return rot.x;
//#else
            //$$ return pitch;
//#endif
        }

        private float getYaw() {
//#if MC >= 11904
            return rot.y;
//#else
            //$$ return yaw;
//#endif
        }

        private void setRotation(float pitch, float yaw) {
//#if MC >= 11904 && MC < 260400
            rot.set(Mth.clamp(pitch, -90.0F, 90.0F), Mth.wrapDegrees(yaw));
//#elseif MC == 11701
            //$$ this.pitch = Mth.clamp(pitch, -90.0F, 90.0F);
            //$$ this.yaw = Mth.wrapDegrees(yaw);
//#else
            //$$ rot.set(clampValue(pitch, -90.0F, 90.0F), Mth.wrapDegrees(yaw));
//#endif
        }

//#if MC >= 12101 && MC < 260102
        private void newSchematic(LitematicaSchematic schematic, @Nullable LayerFilter filter) {
//#else
        //$$ private void newSchematic(
                //$$ LitematicaSchematic schematic, @Nullable LayerFilter layerFilter) {
//#endif
            if (renderer == null) {
                renderer = new SchematicPreviewRenderer(mc);
            }
//#if MC >= 12101 && MC < 260102
            renderer.setup(schematic, filter);
//#else
            //$$ renderer.setup(schematic, layerFilter);
//#endif
            schematicNew = true;
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
        //$$ }
//$$
//#endif
//#if MC < 12101
        //$$ private boolean isBuildDone() {
            //$$ return renderer.isBuildDone();
//#endif
//#if MC < 260102
        }

//#endif
        /** 完全重建渲染器和网格（填充修改后使用，确保不沿用旧网格） */
//#if MC < 260102
        private void rebuild(LitematicaSchematic schematic, @Nullable LayerFilter filter) {
//#else
        //$$ private void rebuild(LitematicaSchematic schematic, @Nullable LayerFilter layerFilter) {
//#endif
            if (renderer != null) {
                renderer.close();
            }
            renderer = new SchematicPreviewRenderer(mc);
//#if MC < 260102
            renderer.setup(schematic, filter);
//#else
            //$$ renderer.setup(schematic, layerFilter);
//#endif
            schematicNew = true;
        }

        private int getAreasOrigin(int axis) {
            return renderer == null ? 0 : renderer.getAreasOrigin(axis);
        }

        private boolean isBuildingTerrainOrStart() {
            return renderer.isBuildingTerrain();
        }

        private boolean needsReRender() {
            return schematicNew
                    || !pos.equals(lastRenderPos)
//#if MC >= 11904
                    || !rot.equals(lastRenderRot)
//#else
                    //$$ || pitch != prevPitch
                    //$$ || yaw != prevYaw
//#endif
                    || renderer.getBuiltChunksCount() != lastChunksBuilt;
        }

        private void render(RenderTarget framebuffer, float tickDelta) {
            schematicNew = false;

            if (isBuildingTerrainOrStart()) {
                return;
            }

            lastChunksBuilt = renderer.getBuiltChunksCount();
//#if MC < 12108
//$$
            //$$ RenderSystem.backupProjectionMatrix();
//#endif
//#if MC == 11701
            //$$ // 1.17.1 的 Matrix4f.projectionMatrix 是正交投影；
            //$$ // 透视投影必须使用 viewboxMatrix（FOV 单位为角度）
//#endif
//#if MC < 12108
            //$$ Matrix4f projectionMatrix =
//#endif
//#if MC == 11701
                    //$$ Matrix4f.perspective(
                            //$$ (double) PreviewOptions.PREVIEW_FOV,
                            //$$ (float) framebuffer.viewWidth / framebuffer.viewHeight,
                            //$$ 0.05F,
                            //$$ 4096.0F);
//#elseif MC >= 11904 && MC < 12108
                    //$$ new Matrix4f()
                            //$$ .perspective(
                                    //$$ (float) PreviewOptions.PREVIEW_FOV * Mth.DEG_TO_RAD,
                                    //$$ (float) framebuffer.viewWidth / framebuffer.viewHeight,
                                    //$$ 0.05F,
//#endif
//#if MC >= 11904 && MC < 12101
                                    //$$ 4096.0F);
//#endif
//#if MC == 11904
            //$$ // MC 1.19.4 has no per-frame vertex sorter here, translucent geometry is sorted when
            //$$ // the
            //$$ // chunk buffer is built (see SchematicPreviewRenderer.BuiltChunk)
//#endif
//#if MC < 12001
            //$$ RenderSystem.setProjectionMatrix(projectionMatrix);
//#endif
//#if MC == 11701
            //$$ float lastYaw = Mth.rotLerp(tickDelta, prevYaw, yaw);
            //$$ float lastPitch = Mth.lerp(tickDelta, prevPitch, pitch);
            //$$ lastRenderPitchDeg = lastPitch;
            //$$ lastRenderYawDeg = lastYaw;
            //$$ // 1.17.1 无 JOML：用 MC 自带的 Quaternion/Matrix4f 构建相机旋转矩阵
            //$$ Quaternion quaternion =
                    //$$ Quaternion.fromYXZ(lastYaw * Mth.DEG_TO_RAD, lastPitch * Mth.DEG_TO_RAD, 0.0F);
            //$$ quaternion.conj();
            //$$ Matrix4f rotationMatrix = new Matrix4f(quaternion);
//#elseif MC >= 12101 && MC < 12108
                                    //$$ 1024.0F);
//#endif
//#if MC >= 12001 && MC < 12104
            //$$ RenderSystem.setProjectionMatrix(projectionMatrix, VertexSorting.DISTANCE_TO_ORIGIN);
//#elseif MC == 12104
            //$$ RenderSystem.setProjectionMatrix(projectionMatrix, ProjectionType.PERSPECTIVE);
//#endif
//#if MC >= 11904
            lastRenderRot.set(
                    Mth.lerp(tickDelta, prevRot.x, rot.x),
                    Mth.rotLerp(tickDelta, prevRot.y, rot.y));
            lastRenderPitchDeg = lastRenderRot.x;
            lastRenderYawDeg = lastRenderRot.y;
//#endif
//#if MC >= 12108
            lastRenderPos.set(
                    Mth.lerp(tickDelta, prevPos.x, pos.x),
                    Mth.lerp(tickDelta, prevPos.y, pos.y),
                    Mth.lerp(tickDelta, prevPos.z, pos.z));

            Matrix4fStack modelViewStack = RenderSystem.getModelViewStack();
            modelViewStack.pushMatrix();
            modelViewStack.set(
//#elseif MC >= 11904 && MC < 12108
            //$$ Matrix4f rotationMatrix =
//#endif
//#if MC >= 11904
                    new Matrix4f()
                            .rotation(
                                    rotation.rotationYXZ(
                                                    lastRenderRot.y * Mth.DEG_TO_RAD,
                                                    lastRenderRot.x * Mth.DEG_TO_RAD,
                                                    0.0F)
//#endif
//#if MC >= 11904 && MC < 12108
                                            //$$ .conjugate());
//#endif
//#if MC < 12101
            //$$ PoseStack modelViewStack = RenderSystem.getModelViewStack();
            //$$ modelViewStack.pushPose();
//#endif
//#if MC >= 11904 && MC < 12101
            //$$ // MC 1.20.1: the GUI model view carries its own z offset (about -11000), which would
            //$$ // push
            //$$ // the whole schematic far beyond the far plane. Start from identity instead.
//#endif
//#if MC < 12101
            //$$ modelViewStack.setIdentity();
//#endif
//#if MC == 11701
            //$$ modelViewStack.last().pose().multiply(rotationMatrix);
//#elseif MC >= 11904 && MC < 12101
            //$$ modelViewStack.mulPoseMatrix(rotationMatrix);
//#elseif MC >= 12101 && MC < 12108
            //$$ Matrix4fStack modelViewStack = RenderSystem.getModelViewStack();
            //$$ modelViewStack.pushMatrix();
            //$$ modelViewStack.set(rotationMatrix);
//#endif
//#if MC < 12104
            //$$ RenderSystem.applyModelViewMatrix();
//#endif
//#if MC < 12108
//$$
            //$$ lastRenderPos.set(
//#endif
//#if MC >= 12108
                                            .conjugate()));
            RenderSystem.backupProjectionMatrix();
            if (projectionMatrix == null) {
//#elseif MC == 11701
                    //$$ Mth.lerp(tickDelta, prevPos.x(), pos.x()),
                    //$$ Mth.lerp(tickDelta, prevPos.y(), pos.y()),
                    //$$ Mth.lerp(tickDelta, prevPos.z(), pos.z()));
            //$$ renderer.prepareRender(
                    //$$ lastRenderPos.x(), lastRenderPos.y(), lastRenderPos.z(), framebuffer);
//#else
                    //$$ Mth.lerp(tickDelta, prevPos.x, pos.x),
                    //$$ Mth.lerp(tickDelta, prevPos.y, pos.y),
                    //$$ Mth.lerp(tickDelta, prevPos.z, pos.z));
//#endif
//#if MC >= 12108 && MC < 260102
                projectionMatrix = new PerspectiveProjectionMatrixBuffer("SchematicPreview");
//#elseif MC >= 260102
                //$$ projectionMatrix = new ProjectionMatrixBuffer("SchematicPreview");
//#endif
//#if MC >= 12108
            }
//#endif
//#if MC >= 260300
            //$$ projection.setupPerspective(
                    //$$ 0.05F,
                    //$$ 4096.0F,
                    //$$ (float) PreviewOptions.PREVIEW_FOV,
                    //$$ framebuffer.width,
                    //$$ framebuffer.height);
//#endif
//#if MC >= 12108
            RenderSystem.setProjectionMatrix(
//#endif
//#if MC >= 12108 && MC < 260300
                    projectionMatrix.getBuffer(
                            new Matrix4f()
//#endif
//#if MC >= 12108 && MC < 260200
                                    .perspective(
//#elseif MC == 260200
                                    //$$ .setPerspective(
//#endif
//#if MC >= 12108 && MC < 260300
                                            (float) PreviewOptions.PREVIEW_FOV * Mth.DEG_TO_RAD,
                                            (float) framebuffer.width / framebuffer.height,
//#endif
//#if MC == 260200
                                            //$$ 4096.0F,
//#endif
//#if MC >= 12108 && MC < 260300
                                            0.05F,
//#endif
//#if MC >= 12108 && MC < 260200
                                            4096.0F)),
//#elseif MC == 260200
                                            //$$ RenderSystem.getDevice()
                                                    //$$ .getDeviceInfo()
                                                    //$$ .isZZeroToOne())),
//#endif
//#if MC >= 12108 && MC < 260300
                    ProjectionType.PERSPECTIVE);
//#endif
//#if MC == 12111
            //$$ // 1.21.11 起区块渲染依赖全局 UBO（相机所在方块坐标、相机位置等），
            //$$ // 离屏预览必须写入自己的相机参数，否则方块位置/雾效会跟随玩家相机
//#elseif MC == 260200
            //$$ // 手动写入 GlobalSettingsUniform（与26.1.2一致）
//#elseif MC >= 260300
                    //$$ projectionMatrix.getBuffer(projection), ProjectionType.PERSPECTIVE);
//#endif
//#if MC >= 12111
            //$$ GpuBuffer previousGlobalUniform = RenderSystem.getGlobalSettingsUniform();
            //$$ if (globalUniform == null) {
                //$$ globalUniform =
                        //$$ RenderSystem.getDevice()
                                //$$ .createBuffer(
                                        //$$ () -> "SchematicPreview Global Settings UBO",
//#endif
//#if MC == 12111
                                        //$$ GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST,
//#elseif MC >= 260102
                                        //$$ 136,
//#endif
//#if MC >= 12111
                                        //$$ GlobalSettingsUniform.UBO_SIZE);
            //$$ }
            //$$ try (MemoryStack memoryStack = MemoryStack.stackPush()) {
                //$$ int floorX = Mth.floor(lastRenderPos.x);
                //$$ int floorY = Mth.floor(lastRenderPos.y);
                //$$ int floorZ = Mth.floor(lastRenderPos.z);
                //$$ ByteBuffer byteBuffer =
                        //$$ Std140Builder.onStack(memoryStack, GlobalSettingsUniform.UBO_SIZE)
                                //$$ .putIVec3(floorX, floorY, floorZ)
//#endif
//#if MC >= 260300
                                //$$ .putFloat(1.0F)
//#endif
//#if MC >= 12111
                                //$$ .putVec3(
                                        //$$ floorX - lastRenderPos.x,
                                        //$$ floorY - lastRenderPos.y,
                                        //$$ floorZ - lastRenderPos.z)
//#endif
//#if MC >= 260300
                                //$$ .putFloat(0.0F)
//#endif
//#if MC == 12111 || MC == 260102 || MC == 260300 || MC == 260400
                                //$$ .putVec2(
//#endif
//#if MC == 12111
                                        //$$ mc.getWindow().getScreenWidth(),
                                        //$$ mc.getWindow().getScreenHeight())
//#elseif MC == 260102 || MC == 260300 || MC == 260400
                                        //$$ Minecraft.getInstance().getWindow().getWidth(),
                                        //$$ Minecraft.getInstance().getWindow().getHeight())
//#elseif MC == 260200
                                //$$ .putVec2(mc.getWindow().getWidth(), mc.getWindow().getHeight())
//#endif
//#if MC >= 12111 && MC < 260300
                                //$$ .putFloat(1.0F)
                                //$$ .putFloat(0.0F)
//#endif
//#if MC >= 12111
                                //$$ .putInt(0)
                                //$$ .putInt(0)
                                //$$ .get();
                //$$ RenderSystem.getDevice()
                        //$$ .createCommandEncoder()
                        //$$ .writeToBuffer(globalUniform.slice(), byteBuffer);
            //$$ }
            //$$ RenderSystem.setGlobalSettingsUniform(globalUniform);
//#endif
//#if MC == 260200
//$$
            //$$ // 设置 dummy fog 避免未绑定 Fog uniform 导致片段着色器输出零
            //$$ GpuBufferSlice previousFog = RenderSystem.getShaderFog();
            //$$ RenderSystem.setShaderFog(renderer.getDummyFog());
//#endif
//#if MC >= 12108

//#endif
//#if MC >= 12110
            cameraRenderState.initialized = true;
            cameraRenderState.orientation = rotation;
            cameraRenderState.pos = new Vec3(lastRenderPos.x, lastRenderPos.y, lastRenderPos.z);
//#endif
//#if MC >= 12110 && MC < 260102
            cameraRenderState.entityPos = cameraRenderState.pos;
//#endif
//#if MC >= 12110
            cameraRenderState.blockPos = BlockPos.containing(cameraRenderState.pos);
//#endif
//#if MC >= 12108 && MC < 260200
            mc.gameRenderer.getLighting().setupFor(Lighting.Entry.LEVEL);
//#endif
//#if MC >= 11904 && MC < 12110
            //$$ renderer.prepareRender(lastRenderPos.x, lastRenderPos.y, lastRenderPos.z, framebuffer);
//#endif
//#if MC < 12108
            //$$ renderer.renderLayer(RenderType.solid());
            //$$ renderer.renderLayer(RenderType.cutoutMipped());
            //$$ renderer.renderLayer(RenderType.cutout());
            //$$ renderer.renderLayer(RenderType.translucent());
//#elseif MC >= 260200
            //$$ mc.gameRenderer.lighting().setupFor(Lighting.Entry.LEVEL);
//#endif
//#if MC >= 12110
            renderer.prepareRender(cameraRenderState, framebuffer);
//#endif
//#if MC >= 12108
            renderer.renderBlocks();
//#endif
            if (PreviewOptions.RENDER_TILE) {
//#if MC >= 12108
                renderer.renderBlockEntities(new PoseStack(), tickDelta);
//#else
                //$$ renderer.renderBlockEntities(
                        //$$ new PoseStack(), mc.renderBuffers().bufferSource(), tickDelta);
//#endif
            }

//#if MC >= 12111
            //$$ RenderSystem.setGlobalSettingsUniform(previousGlobalUniform);
//#endif
//#if MC == 260200
            //$$ RenderSystem.setShaderFog(previousFog);
//#endif
            RenderSystem.restoreProjectionMatrix();
//#if MC >= 12101
            modelViewStack.popMatrix();
//#else
            //$$ modelViewStack.popPose();
//#endif
//#if MC < 12104
            //$$ RenderSystem.applyModelViewMatrix();
//#endif
        }

        private void close() {
            if (renderer != null) {
                renderer.close();
                renderer = null;
//#if MC >= 12111
            //$$ }
            //$$ if (projectionMatrix != null) {
                //$$ projectionMatrix.close();
                //$$ projectionMatrix = null;
            //$$ }
            //$$ if (globalUniform != null) {
                //$$ globalUniform.close();
                //$$ globalUniform = null;
//#endif
            }
        }
    }
}
