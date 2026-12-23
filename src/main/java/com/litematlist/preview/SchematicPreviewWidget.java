package com.litematlist.preview;

//#if MC == 11701 || MC == 11904 || MC == 12001
//$$import com.litematlist.LitematicaBridge;
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$import com.litematlist.LitematicaBridge.LayerFilter;
//#endif
//#if MC == 12111
//$$import com.mojang.blaze3d.buffers.GpuBuffer;
//#endif
//#if MC == 12111
//$$import com.mojang.blaze3d.buffers.Std140Builder;
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
import com.mojang.blaze3d.systems.ProjectionType;
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$import com.mojang.blaze3d.platform.GlStateManager;
//#endif
import com.mojang.blaze3d.systems.RenderSystem;
//#if MC == 12001 || MC == 12101
//$$import com.mojang.blaze3d.systems.VertexSorter;
//#elseif MC == 12104
//$$import com.mojang.blaze3d.systems.ProjectionType;
//#endif
//#if MC == 12111
//$$import com.mojang.blaze3d.textures.FilterMode;
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
import com.litematlist.LitematicaBridge;
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
import com.litematlist.LitematicaBridge.LayerFilter;
//#endif
import fi.dy.masa.litematica.schematic.LitematicaSchematic;
import fi.dy.masa.malilib.gui.widgets.WidgetBase;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
//#if MC == 12111
//$$import net.minecraft.client.gl.GlobalSettings;
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
import net.minecraft.client.gl.RenderPipelines;
//#elseif MC == 12104
//$$import net.minecraft.client.gl.ShaderProgramKeys;
//#endif
import net.minecraft.client.gl.SimpleFramebuffer;
//#if MC == 12110 || MC == 12111
import net.minecraft.client.gui.Click;
//#endif
//#if MC == 12110
import net.minecraft.client.gui.ScreenRect;
//#endif
//#if MC == 12110
import net.minecraft.client.gui.render.state.SimpleGuiElementRenderState;
//#endif
//#if MC == 12110
import com.mojang.blaze3d.pipeline.RenderPipeline;
//#endif
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
import net.minecraft.client.gui.DrawContext;
//#elseif MC == 11701 || MC == 11904
//$$import net.minecraft.client.gui.DrawableHelper;
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
import net.minecraft.client.gui.render.state.TexturedQuadGuiElementRenderState;
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108
//$$import net.minecraft.client.gui.screen.Screen;
//#endif
import net.minecraft.client.gui.widget.ClickableWidget;
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
import net.minecraft.client.render.*;
//#endif
//#if MC == 11701
//$$import net.minecraft.client.render.RenderLayer;
//#endif
//#if MC == 11701
//$$import net.minecraft.client.render.VertexConsumerProvider;
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$import net.minecraft.client.util.Window;
//#endif
//#if MC == 12110 || MC == 12111
import net.minecraft.client.render.state.CameraRenderState;
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
import net.minecraft.client.texture.TextureSetup;
//#endif
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
//#if MC == 11701
//$$import net.minecraft.text.TranslatableText;
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
import net.minecraft.util.math.BlockPos;
import net.minecraft.block.BlockState;
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
import net.minecraft.client.util.InputUtil;
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
import fi.dy.masa.malilib.util.LayerMode;
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
import net.minecraft.util.math.Direction;
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
import com.litematlist.config.Hotkeys;
//#endif
import net.minecraft.util.math.MathHelper;
//#if MC == 11701
//$$import net.minecraft.util.math.Matrix4f;
//#endif
//#if MC == 11701
//$$import net.minecraft.util.math.Quaternion;
//#endif
//#if MC == 11701
//$$import net.minecraft.util.math.Vec3f;
//#endif
//#if MC == 12110 || MC == 12111
import net.minecraft.util.math.Vec3d;
//#endif
import net.minecraft.util.math.Vec3i;
import org.jetbrains.annotations.Nullable;
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
import org.joml.*;
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$import org.lwjgl.opengl.GL11;
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$import org.lwjgl.opengl.GL30;
//#endif
//#if MC == 12111
//$$import org.lwjgl.system.MemoryStack;
//#endif

//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$import java.io.File;
//#endif
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
import java.lang.Math;
//#endif
//#if MC == 12111
//$$import java.nio.ByteBuffer;
//#endif
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

// Extending malilib widget, but using vanilla inside
public class SchematicPreviewWidget extends WidgetBase {

    private final Renderer renderer = new Renderer(mc);
    private final Runnable tickAction = this::tick;
    private final List<ClickableWidget> buttons;
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
    private final Vector3f rotOrigin = new Vector3f();
//#elseif MC == 11701
//$$    private final Vec3f rotOrigin = new Vec3f();
//#endif
    private final PreviewsCache cache;
    private final boolean nonStatic;
//#if MC == 12108 || MC == 12110 || MC == 12111
    private Path schematicFile;
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$    private File schematicFile;
//#endif
    private LitematicaSchematic lastSchematic;
    private Framebuffer framebuffer;
    private boolean mouseDragging;
    private int lastMouseX;
    private int lastMouseY;
    private boolean fullscreen;
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12104 || MC == 12111
//$$    /** 当前悬停的预览按钮（需在面板绘制完成后手动绘制提示） */
//$$    private OnOffButton lastHoveredButton;
//#endif
    private boolean freecam;
    private float distance;
    private float yRot;
    private float xRot;
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$    private boolean scissor;
//#endif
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
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
    // ---- 全屏预览：方块悬停高亮、点击查看详情、角点选区与渲染层规则 ----
    @Nullable
    private BlockPos hoveredBlock;
    @Nullable
    private BlockPos selectedBlock;
    @Nullable
    private BlockPos leftPressBlock;
    private boolean leftDragged;
    /** 是否在预览区域按下过左键（用于区分配置 UI 的点击，避免误清空已选方块） */
    private boolean leftPressed;
    /** 上次悬停计算时的鼠标/相机状态，未变化时跳过射线检测 */
    private boolean hasHoverState;
    private int lastHoverMouseX, lastHoverMouseY;
    private double lastHoverCamX, lastHoverCamY, lastHoverCamZ;
    private float lastHoverPitch, lastHoverYaw;
    /** 两个轮廓盒缓存（悬停 + 已选中），避免每帧重复计算 VoxelShape */
    @Nullable
    private BlockPos outlineCachePos1, outlineCachePos2;
    @Nullable
    private java.util.List<net.minecraft.util.math.Box> outlineCacheBoxes1, outlineCacheBoxes2;
    private Object outlineCacheSchematic;
    /** 选区角点（渲染空间坐标），两个都设置后高亮整个长方体区域 */
    @Nullable
    private BlockPos selectionCorner1, selectionCorner2;
    private boolean selectionHotkey1Held, selectionHotkey2Held;
    @Nullable
    private OnOffButton selectionButton;
    /** 角点选区开关：控制全屏预览里角点标题与坐标输入框的显示 */
    private boolean selectionUiVisible = false;
    @Nullable
    private OnOffButton layerButton;
    /** 本地原理图：可以在预览内自定义渲染层规则（从投影同步的原理图沿用投影规则） */
    private boolean localSchematic;
    private boolean layerPanelVisible;
    /** 固定的层级模式顺序，避免不同 malilib 版本 cycle 顺序不一致 */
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
//#endif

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
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
                    Text.translatable("litematlist.preview.fullscreen"),
//#elseif MC == 11701
//$$                    new TranslatableText("litematlist.preview.fullscreen"),
//#endif
                    this::toggleFullscreen,
                    PreviewManager.sprite("fullscreen_on"),
                    PreviewManager.sprite("fullscreen_on_focused"),
                    PreviewManager.sprite("fullscreen_off"),
                    PreviewManager.sprite("fullscreen_off_focused")
            ));
            buttons.add(new OnOffButton(
                    BUTTON_SIZE,
                    BUTTON_SIZE,
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
                    Text.translatable("litematlist.preview.freecam"),
//#elseif MC == 11701
//$$                    new TranslatableText("litematlist.preview.freecam"),
//#endif
                    this::toggleFreecam,
                    PreviewManager.sprite("freecam_on"),
                    PreviewManager.sprite("freecam_on_focused"),
                    PreviewManager.sprite("freecam_off"),
                    PreviewManager.sprite("freecam_off_focused")
            ));
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            // 角点选区开关：控制全屏预览中角点坐标输入面板的显示
            selectionButton = new OnOffButton(
                    BUTTON_SIZE,
                    BUTTON_SIZE,
//#if MC == 11701
//$$                    new TranslatableText("litematlist.preview.region"),
//#else
                    Text.translatable("litematlist.preview.region"),
//#endif
                    this::toggleSelectionUi,
                    PreviewManager.sprite("3d_region_off"),
                    PreviewManager.sprite("3d_region_off"),
                    PreviewManager.sprite("3d_region_on"),
                    PreviewManager.sprite("3d_region_on")
            );
            selectionButton.setOn(selectionUiVisible);
            buttons.add(selectionButton);
            // 渲染层规则按钮：仅本地原理图可用，点击在全屏界面左侧显示层级控制面板
            layerButton = new OnOffButton(
                    BUTTON_SIZE,
                    BUTTON_SIZE,
//#if MC == 11701
//$$                    new TranslatableText("litematlist.preview.layers"),
//#else
                    Text.translatable("litematlist.preview.layers"),
//#endif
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
//#if MC == 11701
//$$                    new TranslatableText("litematlist.preview.axes"),
//#else
                    Text.translatable("litematlist.preview.axes"),
//#endif
                    value -> axesVisible = value,
                    // OnOffButton 的前两个纹理用于关闭状态、后两个用于开启状态
                    PreviewManager.sprite("xyz_off"),
                    PreviewManager.sprite("xyz_off"),
                    PreviewManager.sprite("xyz_on"),
                    PreviewManager.sprite("xyz_on")
            );
            axesButton.setOn(axesVisible);
            buttons.add(axesButton);
//#endif
        }
        fullscreenButton = nonStatic ? (OnOffButton) buttons.get(0) : null;
    }

//#if MC == 12108 || MC == 12110 || MC == 12111
    public void setSchematic(Path schematicFile) {
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$    public void setSchematic(File schematicFile) {
//#endif
        this.schematicFile = schematicFile;
    }

//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
    public void renderPreviewAndOverlay(DrawContext context, int x, int y, int width, int height) {
//#elseif MC == 11701 || MC == 11904
//$$    public void renderPreviewAndOverlay(MatrixStack matrixStack, int x, int y, int width, int height) {
//#endif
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
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
                        // 换原理图后旧的选区坐标不再有意义
                        selectionCorner1 = null;
                        selectionCorner2 = null;
//#endif
                        renderer.newSchematic(schematic, layerFilter);
                        resetCameraPos();
                    } else if (renderer.renderer == null) {
                        // 从方块选择/配置子界面返回时渲染器可能已释放，重建以免空指针
                        renderer.newSchematic(lastSchematic, effectiveLayerFilter());
                    }
                    if (!renderer.isBuildingTerrainOrStart()) {
//#if MC == 12108 || MC == 12110 || MC == 12111
                        renderPreviewAndOverlay(context, mc.getRenderTickCounter().getTickProgress(true));
//#elseif MC == 11701 || MC == 11904
//$$                        renderPreviewAndOverlay(matrixStack, mc.getTickDelta());
//#elseif MC == 12001
//$$                        renderPreviewAndOverlay(context, mc.getTickDelta());
//#elseif MC == 12101 || MC == 12104
//$$                        renderPreviewAndOverlay(context, mc.getRenderTickCounter().getTickDelta(true));
//#endif
                    } else {
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
                        context.drawCenteredTextWithShadow(textRenderer, "Building terrain...", centerX, centerY, 0xFFBBBBBB);
//#elseif MC == 11701 || MC == 11904
//$$                        drawCenteredStringWithShadow(centerX, centerY, 0xFFBBBBBB, "Building terrain...", matrixStack);
//#endif
                    }
                } else {
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
                    context.drawCenteredTextWithShadow(textRenderer, "Too big", centerX, centerY, 0xFFBBBBBB);
//#elseif MC == 11701 || MC == 11904
//$$                    drawCenteredStringWithShadow(centerX, centerY, 0xFFBBBBBB, "Too big", matrixStack);
//#endif
                }
            } else {
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
                context.drawCenteredTextWithShadow(textRenderer, "Preview load failed", centerX, centerY, 0xFFFF5555);
//#elseif MC == 11701 || MC == 11904
//$$                drawCenteredStringWithShadow(centerX, centerY, 0xFFFF5555, "Preview load failed", matrixStack);
//#endif
            }
        } else {
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            context.drawCenteredTextWithShadow(textRenderer, "Loading preview...", centerX, centerY, 0xFFBBBBBB);
//#elseif MC == 11701 || MC == 11904
//$$            drawCenteredStringWithShadow(centerX, centerY, 0xFFBBBBBB, "Loading preview...", matrixStack);
//#endif
        }
        if (this.lastSchematic != null) {
//#if MC == 11701 || MC == 11904
//$$            renderAxes(new PreviewOverlay(matrixStack));
//#else
            renderAxes(new PreviewOverlay(context));
//#endif
        }
    }

    private void resized() {
        int x = this.x + 1;
        int y = this.y + 1;
        for (ClickableWidget button : buttons) {
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            button.setPosition(x, y);
//#endif
//#if MC == 11701
//$$            // 1.17.1 的 ClickableWidget 无 setPosition，直接写坐标字段 x/y
//#endif
//#if MC == 11701
//$$            button.x = x;
//#endif
//#if MC == 11701
//$$            button.y = y;
//#endif
            x += button.getWidth() + 2;
        }
    }

//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
    private void renderPreviewAndOverlay(DrawContext context, float tickDelta) {
//#elseif MC == 11701 || MC == 11904
//$$    private void renderPreviewAndOverlay(MatrixStack matrixStack, float tickDelta) {
//#endif
        if (fullscreen) {
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            context.fill(0, 0, context.getScaledWindowWidth(), context.getScaledWindowHeight(), 0xFF000000);
//#elseif MC == 11701 || MC == 11904
//$$            DrawableHelper.fill(matrixStack, 0, 0, mc.getWindow().getScaledWidth(), mc.getWindow().getScaledHeight(), 0xFF000000);
//#endif
        }
//#if MC == 12104
//$$        // 1.21.2+ 的 DrawContext 会批量缓存 GUI 绘制，直接做原始 GL 渲染前必须先 flush
//#endif
//#if MC == 12104
//$$        context.draw();
//#endif
        boolean framebufferUpdated = prepareFramebuffer();
        if (nonStatic || framebufferUpdated || renderer.needsReRender()) {
//#if MC == 12108 || MC == 12110 || MC == 12111
            RenderSystem.getDevice().createCommandEncoder().clearColorAndDepthTextures(
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
                    framebuffer.getColorAttachment(),
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
                    0,
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
                    framebuffer.getDepthAttachment(),
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
                    1.0
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
            );
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$            if (scissor) {
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$                GlStateManager._disableScissorTest();
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$            }
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$            // make sure the clear (including its alpha) really lands in the framebuffer
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$            RenderSystem.colorMask(true, true, true, true);
//#endif
//#if MC == 12104
//$$            framebuffer.clear();
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101
//$$            framebuffer.clear(MinecraftClient.IS_SYSTEM_MAC);
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101
//$$            framebuffer.beginWrite(true);
//#endif
            renderer.render(framebuffer, tickDelta);
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$            mc.getFramebuffer().beginWrite(true);
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$            if (scissor) {
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$                GlStateManager._enableScissorTest();
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$            }
//#endif
        }
//#if MC == 12108 || MC == 12110 || MC == 12111
        context.state.addSimpleElement(new TexturedQuadGuiElementRenderState(
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
                RenderPipelines.GUI_TEXTURED,
//#endif
//#if MC == 12108 || MC == 12110
                TextureSetup.withoutGlTexture(framebuffer.getColorAttachmentView()),
//#elseif MC == 12111
//$$                TextureSetup.of(framebuffer.getColorAttachmentView(), RenderSystem.getSamplerCache().get(FilterMode.LINEAR)),
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
                new Matrix3x2f(context.getMatrices()),
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
                x,
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
                y,
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
                x + width,
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
                y + height,
//#endif
//#if MC == 12101 || MC == 12104
//$$        RenderSystem.backupProjectionMatrix();
//#endif
//#if MC == 12101 || MC == 12104
//$$        Matrix4f projMat = new Matrix4f().setOrtho(
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
                0.0F,
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
                1.0F,
//#elseif MC == 12101 || MC == 12104
//$$                mc.getWindow().getFramebufferWidth(),
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
                1.0F,
//#elseif MC == 12101 || MC == 12104
//$$                mc.getWindow().getFramebufferHeight(),
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
                0.0F,
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
                0xFFFFFFFF,
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
                context.scissorStack.peekLast()
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
        ));
//#endif
//#if MC == 12101 || MC == 12104
//$$                1000.0F,
//#endif
//#if MC == 12101 || MC == 12104
//$$                21000.0F
//#endif
//#if MC == 12101 || MC == 12104
//$$        );
//#endif
//#if MC == 12101
//$$        RenderSystem.setProjectionMatrix(projMat, VertexSorter.BY_Z);
//#elseif MC == 12104
//$$        RenderSystem.setProjectionMatrix(projMat, ProjectionType.ORTHOGRAPHIC);
//#endif
//#if MC == 12101 || MC == 12104
//$$        RenderSystem.setShaderTexture(0, framebuffer.getColorAttachment());
//#endif
//#if MC == 12101
//$$        RenderSystem.setShader(GameRenderer::getPositionTexProgram);
//#elseif MC == 12104
//$$        RenderSystem.setShader(ShaderProgramKeys.POSITION_TEX);
//#endif
//#if MC == 12101 || MC == 12104
//$$        RenderSystem.disableDepthTest();
//#endif
//#if MC == 12101 || MC == 12104
//$$        RenderSystem.depthMask(false);
//#endif
//#if MC == 12101 || MC == 12104
//$$        Matrix4f matrix4f = context.getMatrices().peek().getPositionMatrix();
//#endif
//#if MC == 12101 || MC == 12104
//$$        BufferBuilder bufferBuilder = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE);
//#endif
//#if MC == 12101 || MC == 12104
//$$        float scaleFactor = (float) mc.getWindow().getScaleFactor();
//#endif
//#if MC == 12101 || MC == 12104
//$$        float x1 = x * scaleFactor;
//#endif
//#if MC == 12101 || MC == 12104
//$$        float y1 = y * scaleFactor;
//#endif
//#if MC == 12101 || MC == 12104
//$$        float x2 = (x + width) * scaleFactor;
//#endif
//#if MC == 12101 || MC == 12104
//$$        float y2 = (y + height) * scaleFactor;
//#endif
//#if MC == 12101 || MC == 12104
//$$        bufferBuilder.vertex(matrix4f, x1, y1, 0.0F).texture(0.0F, 1.0F);
//#endif
//#if MC == 12101 || MC == 12104
//$$        bufferBuilder.vertex(matrix4f, x1, y2, 0.0F).texture(0.0F, 0.0F);
//#endif
//#if MC == 12101 || MC == 12104
//$$        bufferBuilder.vertex(matrix4f, x2, y2, 0.0F).texture(1.0F, 0.0F);
//#endif
//#if MC == 12101 || MC == 12104
//$$        bufferBuilder.vertex(matrix4f, x2, y1, 0.0F).texture(1.0F, 1.0F);
//#endif
//#if MC == 12101 || MC == 12104
//$$        BufferRenderer.drawWithGlobalProgram(bufferBuilder.end());
//#endif
//#if MC == 12101 || MC == 12104
//$$        RenderSystem.depthMask(true);
//#endif
//#if MC == 12101 || MC == 12104
//$$        RenderSystem.enableDepthTest();
//#endif
//#if MC == 12101 || MC == 12104
//$$        RenderSystem.restoreProjectionMatrix();
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$        blitPreviewFramebuffer();
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        // 全屏预览：根据当前鼠标位置更新悬停方块（用于高亮与点击详情）
        updateHoveredBlock();
//#endif
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        renderOverlay(context, tickDelta);
//#elseif MC == 11701 || MC == 11904
//$$        renderOverlay(matrixStack, tickDelta);
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$    }
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$
//#endif
//#if MC == 11701
//$$    /**
//$$     * Copies the preview framebuffer into the main framebuffer with a raw GL blit.
//$$     */
//#elseif MC == 11904 || MC == 12001
//$$    /**
//$$     * Copies the preview framebuffer into the main framebuffer with a raw GL blit.
//$$     * Sampling the framebuffer texture through a shader proved unreliable here, a plain
//$$     * framebuffer-to-framebuffer copy involves no texture sampling, shaders or matrices.
//$$     */
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$    private void blitPreviewFramebuffer() {
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$        Window window = mc.getWindow();
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$        Framebuffer main = mc.getFramebuffer();
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$        double scale = window.getScaleFactor();
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$        int destX1 = (int) Math.round(x * scale);
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$        int destX2 = (int) Math.round((x + width) * scale);
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$        int destY1 = window.getFramebufferHeight() - (int) Math.round((y + height) * scale);
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$        int destY2 = window.getFramebufferHeight() - (int) Math.round(y * scale);
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, framebuffer.fbo);
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, main.fbo);
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$        GL30.glBlitFramebuffer(
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$                0, 0, framebuffer.viewportWidth, framebuffer.viewportHeight,
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$                destX1, destY1, destX2, destY2,
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$                GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$        );
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$        GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, main.fbo);
//#endif
//#if MC == 11904 || MC == 12001
//$$        // make sure both binding points are really back on the main framebuffer, GlStateManager does
//#endif
//#if MC == 11904 || MC == 12001
//$$        // not track the separate read/draw binding targets
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.fbo);
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, main.fbo);
//#endif
    }

    private boolean prepareFramebuffer() {
        double scale = mc.getWindow().getScaleFactor();
        int scaledWidth = (int) (scale * width);
        int scaledHeight = (int) (scale * height);
        if (framebuffer == null) {
//#if MC == 12108 || MC == 12110 || MC == 12111
            framebuffer = new SimpleFramebuffer("SchematicPreview", scaledWidth, scaledHeight, true);
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101
//$$            framebuffer = new SimpleFramebuffer(scaledWidth, scaledHeight, true, MinecraftClient.IS_SYSTEM_MAC);
//#elseif MC == 12104
//$$            framebuffer = new SimpleFramebuffer(scaledWidth, scaledHeight, true);
//#endif
//#if MC == 12101 || MC == 12104
//$$            framebuffer.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
//#endif
//#if MC == 11904 || MC == 12001
//$$            // the preview is copied into the main framebuffer with a raw blit, which replaces pixels
//#endif
//#if MC == 11904 || MC == 12001
//$$            // instead of blending them, so the preview background has to be opaque
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$            framebuffer.setClearColor(0.07F, 0.07F, 0.07F, 1.0F);
//#endif
            return true;
        }
//#if MC == 12108 || MC == 12110 || MC == 12111
        if (framebuffer.textureWidth != scaledWidth || framebuffer.textureHeight != scaledHeight) {
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$        if (framebuffer.viewportWidth != scaledWidth || framebuffer.viewportHeight != scaledHeight) {
//#endif
//#if MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            framebuffer.resize(scaledWidth, scaledHeight);
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101
//$$            framebuffer.resize(scaledWidth, scaledHeight, MinecraftClient.IS_SYSTEM_MAC);
//#endif
            return true;
        }
        return false;
    }

    /** 坐标轴显示开关（所有预览实例共享，由左上角按钮切换） */
    public static boolean axesVisible;
    private OnOffButton axesButton;

    /** 紧凑预览模式：只渲染原理图本身，不绘制按钮和方块信息面板（用于方块配置页内嵌） */
    private boolean compactPreview;

    public void setCompactPreview(boolean compact) {
        this.compactPreview = compact;
    }

//#if MC == 12110 || MC == 12111
    public boolean compactMouseClicked(Click click, boolean doubleClick) {
        return onMouseClickedImpl(click, doubleClick);
    }

    public void compactMouseReleased(Click click) {
        onMouseReleasedImpl(click);
    }
//#else
//$$    public boolean compactMouseClicked(int mouseX, int mouseY, int mouseButton) {
//$$        return onMouseClickedImpl(mouseX, mouseY, mouseButton);
//$$    }
//$$
//$$    public void compactMouseReleased(int mouseX, int mouseY, int mouseButton) {
//$$        onMouseReleasedImpl(mouseX, mouseY, mouseButton);
//$$    }
//#endif

    public boolean compactMouseScrolled(int mouseX, int mouseY, double verticalAmount) {
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        return onMouseScrolledImpl(mouseX, mouseY, 0.0, verticalAmount);
//#else
//$$        return onMouseScrolledImpl(mouseX, mouseY, verticalAmount);
//#endif
    }

//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
    private void renderOverlay(DrawContext context, float tickDelta) {
//#elseif MC == 11701 || MC == 11904
//$$    private void renderOverlay(MatrixStack matrixStack, float tickDelta) {
//#endif
        if (this.compactPreview) {
            return;
        }
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        int mouseX = getMouseX();
//#elseif MC == 11701
//$$        int mouseX = screenMouseX();
//#endif
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        int mouseY = getMouseY();
//#elseif MC == 11701
//$$        int mouseY = screenMouseY();
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12104 || MC == 12111
//$$        OnOffButton hoveredButton = null;
//#endif
        for (ClickableWidget button : buttons) {
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            // 角点选区按钮仅在全屏预览中显示；渲染层规则按钮只对本地原理图显示
            if (!fullscreen && (button == selectionButton || button == layerButton)) {
                continue;
            }
            if (button == layerButton && !localSchematic) {
                continue;
            }
//#endif
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            button.render(context, mouseX, mouseY, tickDelta);
//#elseif MC == 11701 || MC == 11904
//$$            button.render(matrixStack, mouseX, mouseY, tickDelta);
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12104 || MC == 12111
//$$            if (button.isHovered() && button instanceof OnOffButton onOffButton) {
//$$                hoveredButton = onOffButton;
//$$            }
//#endif
        }
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12104 || MC == 12111
//$$        this.lastHoveredButton = hoveredButton;
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        // 方块高亮与点击详情面板
//#if MC == 11701 || MC == 11904
//$$        PreviewOverlay overlay = new PreviewOverlay(matrixStack);
//#else
        PreviewOverlay overlay = new PreviewOverlay(context);
//#endif
        renderBlockHighlight(overlay);
        renderSelectedBlockInfo(overlay);
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$        if (!fullscreen) {
//$$            renderButtonTooltip(overlay);
//$$        }
//#endif
//#endif
    }

//#if MC == 12104 || MC == 12111
//$$    /**
//$$     * 在全屏界面中于角点/渲染层面板绘制完成后再绘制按钮悬停提示，确保提示位于最上层
//$$     */
//$$    public void renderButtonTooltip(net.minecraft.client.gui.DrawContext context) {
//$$        if (this.lastHoveredButton == null) {
//$$            return;
//$$        }
//$$        String text = this.lastHoveredButton.getHoverText().getString();
//$$        PreviewOverlay tooltipOverlay = new PreviewOverlay(context);
//$$        int mouseX = getMouseX();
//$$        int mouseY = getMouseY();
//$$        int screenWidth = mc.getWindow().getScaledWidth();
//$$        int width = tooltipOverlay.textWidth(text) + 8;
//$$        int x = Math.min(mouseX + 8, screenWidth - width - 2);
//$$        int y = mouseY + 12;
//$$        tooltipOverlay.fill(x, y, x + width, y + 12, 0xF0000000);
//$$        tooltipOverlay.fill(x, y, x + width, y + 1, 0xFF55FFFF);
//$$        tooltipOverlay.text(text, x + 4, y + 3, 0xFFFFFFFF, false);
//$$    }
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$    /**
//$$     * 旧版本按钮自带 tooltip 会在 drawContents 之前绘制，被预览与配置面板覆盖；
//$$     * 这里改为在全屏界面最后统一绘制。
//$$     */
//$$    public void renderButtonTooltip(PreviewOverlay overlay) {
//$$        if (this.lastHoveredButton == null) {
//$$            return;
//$$        }
//$$        String text = this.lastHoveredButton.getHoverText().getString();
//#if MC == 11701
//$$        int mouseX = screenMouseX();
//$$        int mouseY = screenMouseY();
//#else
//$$        int mouseX = getMouseX();
//$$        int mouseY = getMouseY();
//#endif
//$$        int screenWidth = mc.getWindow().getScaledWidth();
//$$        int width = overlay.textWidth(text) + 8;
//$$        int x = Math.min(mouseX + 8, screenWidth - width - 2);
//$$        int y = mouseY + 12;
//$$        overlay.pushAboveItems();
//$$        overlay.fill(x, y, x + width, y + 12, 0xF0000000);
//$$        overlay.fill(x, y, x + width, y + 1, 0xFF55FFFF);
//$$        overlay.text(text, x + 4, y + 3, 0xFFFFFFFF, false);
//$$        overlay.popAboveItems();
//$$    }
//#endif

    // ==================== 填充 / 替换工具 ====================

    /** 当前加载的原理图 */
    @Nullable
    public LitematicaSchematic getLoadedSchematic() {
        return this.lastSchematic;
    }

    /** 当前原理图文件路径 */
    @Nullable
    public Path getSchematicFilePath() {
//#if MC == 12108 || MC == 12110 || MC == 12111
        return this.schematicFile;
//#else
//$$        return this.schematicFile == null ? null : this.schematicFile.toPath();
//#endif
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
        com.litematlist.LitematListMod.LOGGER.info(
                "[FillTool] fillSelection range=({}, {}, {})..({}, {}, {}) origin=({}, {}, {}) areas={}",
                minX, minY, minZ, maxX, maxY, maxZ, originX, originY, originZ,
                this.lastSchematic.getAreaPositions());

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
            // 重建网格，让填充结果立即出现在预览中（同时重建渲染器，避免沿用旧网格）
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
            // .litematic 中的 Size 可能为负数，容器实际尺寸取绝对值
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
        if (changed > 0) {
            com.litematlist.LitematListMod.LOGGER.info(
                    "[FillTool] 填充尝试 mode={} 成功，修改 {} 个方块", mode, changed);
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
//#if MC == 12108 || MC == 12110 || MC == 12111
        return this.lastSchematic.writeToFile(file.getParent(), file.getFileName().toString(), true);
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$        return this.lastSchematic.writeToFile(file.getParent().toFile(), file.getFileName().toString(), true);
//#endif
    }

    /** 丢弃内存中的填充修改，下次渲染重新从磁盘读取原文件 */
    public void discardSchematicChanges() {
        if (this.schematicFile != null) {
//#if MC == 12108 || MC == 12110 || MC == 12111
            this.cache.evict(this.schematicFile);
//#else
//$$            // 旧版本缓存没有 evict，直接关闭缓存以强制重新读取
//$$            this.cache.close();
//#endif
        }
        this.lastSchematic = null;
    }

    private void toggleFullscreen(boolean fullscreen) {
        if (fullscreen) {
            if (this.fullscreen) {
                return; // 已处于全屏界面中，避免再叠加打开一层全屏界面
            }
            mc.setScreen(new GuiSchematicPreviewFullscreen(mc.currentScreen, this));
        } else {
            if (mc.currentScreen != null) {
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
                mc.currentScreen.close();
//#elseif MC == 11701
//$$                mc.currentScreen.onClose();
//#endif
            }
        }
    }

    public void setFullScreen(boolean fullscreen) {
        boolean wasFullscreen = this.fullscreen;
        this.fullscreen = fullscreen;
        if (fullscreenButton != null) {
            fullscreenButton.setOn(fullscreen);
        }
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        // 仅在首次进入全屏时关闭角点选区；从方块选择/配置界面返回时保留当前状态
        if (fullscreen && !wasFullscreen) {
            this.selectionUiVisible = false;
            if (this.selectionButton != null) {
                this.selectionButton.setOn(false);
            }
        }
//#endif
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
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        distance = MathHelper.sqrt(MathHelper.magnitude(size.getX() * 0.5F, size.getY() * 0.7F, size.getZ() * 0.5F)) * 2.0F;
//#endif
//#if MC == 11904 || MC == 12001
//$$        // MathHelper.magnitude is already the length of the vector, no extra sqrt here
//#endif
//#if MC == 11904 || MC == 12001
//$$        // (1.21's float overload returns the squared length, which is why the official code takes a sqrt)
//#endif
//#if MC == 11904 || MC == 12001
//$$        distance = (float) MathHelper.magnitude(size.getX() * 0.5F, size.getY() * 0.7F, size.getZ() * 0.5F) * 2.5F;
//#endif
//#if MC == 11701
//$$        float halfX = size.getX() * 0.5F;
//#endif
//#if MC == 11701
//$$        float height = size.getY() * 0.7F;
//#endif
//#if MC == 11701
//$$        float halfZ = size.getZ() * 0.5F;
//#endif
//#if MC == 11701
//$$       distance = MathHelper.sqrt(halfX * halfX + height * height + halfZ * halfZ) * 2.5F;
//#endif
        updateRendererCameraPos();
        renderer.resetPosition();
    }

    private void updateRendererCameraPos() {
        renderer.setRotation(-xRot, yRot);
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        Vector3f offset = getRotationVec(xRot, 180.0F + yRot).mul(-distance);
//#endif
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        renderer.setPos(rotOrigin.x + offset.x, rotOrigin.y + offset.y, rotOrigin.z + offset.z);
//#endif
//#if MC == 11701
//$$        Vec3f offset = getRotationVec(xRot, 180.0F + yRot);
//#endif
//#if MC == 11701
//$$        offset.scale(-distance);
//#endif
//#if MC == 11701
//$$        renderer.setPos(rotOrigin.getX() + offset.getX(), rotOrigin.getY() + offset.getY(), rotOrigin.getZ() + offset.getZ());
//#endif
    }

//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$    public void setScissor(boolean scissor) {
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$        this.scissor = scissor;
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$    }
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$
//#endif
    public void tick() {
        if (nonStatic) {
            renderer.tick();
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            pollSelectionHotkeys();
//#endif
            if (mouseDragging) {
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
                int x = getMouseX();
//#elseif MC == 11701
//$$                int x = screenMouseX();
//#endif
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
                int y = getMouseY();
//#elseif MC == 11701
//$$                int y = screenMouseY();
//#endif
                int deltaX = x - lastMouseX;
                int deltaY = y - lastMouseY;
                if (deltaX != 0 || deltaY != 0) {
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
                    if (Math.abs(deltaX) > 2 || Math.abs(deltaY) > 2) {
                        leftDragged = true;
                    }
//#endif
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
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        // 本地原理图使用预览内的层级规则，不跟随投影的渲染层
        if (localSchematic) {
            return;
        }
//#endif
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
//#if MC == 12108 || MC == 12110 || MC == 12111
            layerFilter = LitematicaBridge.computeRenderLayerFilter(schematicFile);
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$            layerFilter = LitematicaBridge.computeRenderLayerFilter(schematicFile.toPath());
//#endif
            renderer.newSchematic(lastSchematic, layerFilter);
        } else {
            pendingLayerSignature = signature;
            pendingLayerSignatureTime = now;
        }
    }

//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
    private int getMouseX() {
//#elseif MC == 11701
//$$    private int screenMouseX() {
//#endif
        return (int) (mc.mouse.getX() * mc.getWindow().getScaledWidth() / mc.getWindow().getWidth());
    }

//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
    private int getMouseY() {
//#elseif MC == 11701
//$$    private int screenMouseY() {
//#endif
        return (int) (mc.mouse.getY() * mc.getWindow().getScaledHeight() / mc.getWindow().getHeight());
    }

//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
    /** 选区角点（.litematic 文件坐标），未设置时返回 null */
    @Nullable
    public BlockPos getSelectionCornerFile(int corner) {
        BlockPos renderPos = corner == 1 ? selectionCorner1 : selectionCorner2;
        if (renderPos == null || renderer.renderer == null) {
            return null;
        }
        return renderer.renderer.toSchematicPos(renderPos);
    }

    /** 用 .litematic 文件坐标设置选区角点（坐标输入框使用） */
    public boolean setSelectionCornerFromSchematic(int corner, BlockPos schematicPos) {
        if (renderer.renderer == null) {
            return false;
        }
        setSelectionCorner(corner, renderer.renderer.toRenderPos(schematicPos));
        return true;
    }

    /** 用渲染空间坐标设置选区角点 */
    public void setSelectionCorner(int corner, @Nullable BlockPos renderPos) {
        if (corner == 1) {
            selectionCorner1 = renderPos;
        } else {
            selectionCorner2 = renderPos;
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
    public boolean isHotkeyHeld(fi.dy.masa.malilib.config.options.ConfigHotkey hotkey) {
        java.util.List<Integer> keys = hotkey.getKeybind().getKeys();
        if (keys.isEmpty()) {
            return false;
        }
        for (int key : keys) {
//#if MC == 12110 || MC == 12111
            if (key < 0 || !InputUtil.isKeyPressed(mc.getWindow(), key)) {
                return false;
            }
//#else
//$$            if (key < 0 || !InputUtil.isKeyPressed(mc.getWindow().getHandle(), key)) {
//$$                return false;
//$$            }
//#endif
        }
        return true;
    }

    /** 取当前选中的方块（没有则取悬停方块）作为角点 */
    private void applySelectionCornerFromCurrentBlock(int corner) {
        BlockPos target = selectedBlock != null ? selectedBlock : hoveredBlock;
        if (target != null) {
            setSelectionCorner(corner, target);
        }
    }

    private void toggleSelectionUi(boolean visible) {
        selectionUiVisible = visible;
    }

    public boolean isSelectionUiVisible() {
        return selectionUiVisible;
    }

    /** 当前准星/鼠标悬停的方块状态（供填充工具中键选取） */
    @Nullable
    public BlockState getHoveredBlockState() {
        if (this.hoveredBlock == null || this.renderer.renderer == null) {
            return null;
        }
        return this.renderer.renderer.getHoverBlockState(this.hoveredBlock);
    }

    /** 是否本地原理图（非从「已加载原理图」同步而来），决定渲染层规则按钮是否可用 */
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

    /** 当前轴向上的原理图长度（层级取值范围 0..size-1） */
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

    /** 读取当前模式下生效的层级数值（LAYER_RANGE 的 isMax 区分最大/最小值） */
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

    /**
     * 设置层级数值：超出原理图轴向长度视为无效（不生效）。
     * LAYER_RANGE 下会保持 min ≤ max，与投影的层级范围行为一致。
     */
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
        localLayerSingle = MathHelper.clamp(localLayerSingle, 0, max);
        localLayerAbove = MathHelper.clamp(localLayerAbove, 0, max);
        localLayerBelow = MathHelper.clamp(localLayerBelow, 0, max);
        localLayerRangeMin = MathHelper.clamp(localLayerRangeMin, 0, max);
        localLayerRangeMax = MathHelper.clamp(localLayerRangeMax, 0, max);
        if (localLayerRangeMin > localLayerRangeMax) {
            int temp = localLayerRangeMin;
            localLayerRangeMin = localLayerRangeMax;
            localLayerRangeMax = temp;
        }
    }

    /** 当前生效的渲染层过滤：本地原理图使用面板规则，同步来源使用投影规则 */
    @Nullable
    private LayerFilter effectiveLayerFilter() {
        if (localSchematic) {
            return buildLocalLayerFilter();
        }
        return layerFilter;
    }

    /** 本地层级规则 → 渲染器过滤（数值为原理图内部 0 基坐标，换算为文件坐标） */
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

    /**
     * 全屏预览：从鼠标位置向原理图发射体素射线，更新悬停方块。
     * 使用 WorldSchematicWrapper#getBlockState，因此天然遵守「同步投影渲染层」过滤：
     * 只有实际被渲染出来的方块才能被选中。
     */
    private void updateHoveredBlock() {
        if (!fullscreen || renderer.renderer == null || lastSchematic == null
                || renderer.isBuildingTerrainOrStart()) {
            hoveredBlock = null;
            hasHoverState = false;
            return;
        }
//#if MC == 11701
//$$        int mouseX = screenMouseX();
//$$        int mouseY = screenMouseY();
//#else
        int mouseX = getMouseX();
        int mouseY = getMouseY();
//#endif
        if (mouseX < this.x || mouseX >= this.x + this.width
                || mouseY < this.y || mouseY >= this.y + this.height) {
            hoveredBlock = null;
            hasHoverState = false;
            return;
        }
        // 鼠标、相机位置和角度都没变化时无需重复射线检测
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
        // 先做射线-AABB 求进入距离，避免在远离模型时无意义地逐格遍历
        double tMin = 0.0;
        double tMax = maxDist;
        double[][] bounds = {
                {0.0, size.getX()},
                {0.0, size.getY()},
                {0.0, size.getZ()}
        };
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
        double tMaxX = dirX == 0 ? Double.MAX_VALUE
                : ((stepX > 0 ? x + 1 : x) - projection.camX) / dirX;
        double tMaxY = dirY == 0 ? Double.MAX_VALUE
                : ((stepY > 0 ? y + 1 : y) - projection.camY) / dirY;
        double tMaxZ = dirZ == 0 ? Double.MAX_VALUE
                : ((stepZ > 0 ? z + 1 : z) - projection.camZ) / dirZ;
        // 射线从 AABB 入口开始，可能已经越过某些轴的下一个边界，先推进到当前 t 之后
        while (tMaxX < t) tMaxX += tDeltaX;
        while (tMaxY < t) tMaxY += tDeltaY;
        while (tMaxZ < t) tMaxZ += tDeltaZ;

        BlockPos.Mutable mutable = new BlockPos.Mutable();
        for (int i = 0; i < 4096 && t <= tMax; i++) {
            mutable.set(x, y, z);
            var state = renderer.renderer.getHoverBlockState(mutable);
            if (state != null && !state.isAir()
                    && (state.getRenderType() != net.minecraft.block.BlockRenderType.INVISIBLE
                    || !state.getFluidState().isEmpty())) {
                // 按方块实际模型轮廓做碰撞：台阶、活板门、栅栏等只命中可见部分
                var shape = renderer.renderer.getHoverOutline(mutable);
                if (shape != null && !shape.isEmpty()) {
                    for (var box : shape.getBoundingBoxes()) {
                        double hit = intersectBox(
                                projection.camX, projection.camY, projection.camZ, dirX, dirY, dirZ,
                                x + box.minX, y + box.minY, z + box.minZ,
                                x + box.maxX, y + box.maxY, z + box.maxZ);
                        if (hit >= t - 0.001) {
                            hoveredBlock = mutable.toImmutable();
                            return;
                        }
                    }
                } else if (!state.getFluidState().isEmpty()) {
                    // 无轮廓的流体按整块处理
                    hoveredBlock = mutable.toImmutable();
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

    /** 射线与轴对齐盒相交，返回进入距离；未相交返回 -1 */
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

    /** 构建与 3D 预览相机一致的投影参数（用于把方块角点投影到 GUI 坐标） */
    private PreviewProjection buildProjection() {
        PreviewProjection projection = new PreviewProjection();
        projection.camX = renderer.lastRenderX();
        projection.camY = renderer.lastRenderY();
        projection.camZ = renderer.lastRenderZ();

        // 由相机俯仰/偏航直接计算基向量（各版本通用）：
        // 视图旋转 rotationYXZ(yaw, pitch)，其逆作用于 (0,0,-1)/(1,0,0)/(0,1,0)。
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

    private void drawAxisLine(PreviewOverlay overlay, PreviewProjection projection,
                              double x0, double y0, double z0,
                              double x1, double y1, double z1, int color, String label) {
        double[] start = projection.project(x0, y0, z0);
        double[] end = projection.project(x1, y1, z1);
        if (start == null || end == null) {
            return;
        }
        overlay.line(start[0], start[1], end[0], end[1], color);
        overlay.line(start[0], start[1] + 1, end[0], end[1] + 1, color);
        // 箭头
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
    private void renderBlockHighlight(PreviewOverlay overlay) {
        if (!fullscreen || renderer.renderer == null) {
            return;
        }
        PreviewProjection projection = buildProjection();
        // 角点选区关闭时，同时移除 3D 场景中的选区高亮与角点轮廓
        if (selectionUiVisible) {
            // 选区立方体表面以低透明度白色高亮
            renderSelectionFill(overlay, projection);
            drawCornerOutline(overlay, selectionCorner1, 0xFFFF3333, projection);
            drawCornerOutline(overlay, selectionCorner2, 0xFF3333FF, projection);
        }
        if (selectedBlock != null) {
            drawBlockOutline(overlay, selectedBlock, 0xFFFFFF00, projection);
        }
        if (hoveredBlock != null && !hoveredBlock.equals(selectedBlock)) {
            drawBlockOutline(overlay, hoveredBlock, 0xFFFFFFFF, projection);
        }
    }

    private void drawCornerOutline(PreviewOverlay overlay, @Nullable BlockPos pos, int color, PreviewProjection projection) {
        if (pos == null) {
            return;
        }
        drawBoxOutline(overlay, pos.getX(), pos.getY(), pos.getZ(),
                pos.getX() + 1.0, pos.getY() + 1.0, pos.getZ() + 1.0, color, projection);
    }

    private void drawBlockOutline(PreviewOverlay overlay, BlockPos pos, int color, PreviewProjection projection) {
        // 使用方块实际模型轮廓（台阶/活板门等），与碰撞检测保持一致
        java.util.List<net.minecraft.util.math.Box> boxes = getCachedOutlineBoxes(pos);
        if (boxes.isEmpty()) {
            drawBoxOutline(overlay, pos.getX(), pos.getY(), pos.getZ(),
                    pos.getX() + 1.0, pos.getY() + 1.0, pos.getZ() + 1.0, color, projection);
            return;
        }
        for (var box : boxes) {
            drawBoxOutline(overlay,
                    pos.getX() + box.minX, pos.getY() + box.minY, pos.getZ() + box.minZ,
                    pos.getX() + box.maxX, pos.getY() + box.maxY, pos.getZ() + box.maxZ,
                    color, projection);
        }
    }

    /** 带两格缓存的轮廓盒读取（悬停与选中方块各占一格） */
    private java.util.List<net.minecraft.util.math.Box> getCachedOutlineBoxes(BlockPos pos) {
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
        java.util.List<net.minecraft.util.math.Box> boxes = shape == null || shape.isEmpty()
                ? java.util.Collections.emptyList() : shape.getBoundingBoxes();
        if (outlineCachePos1 == null || outlineCachePos1.equals(pos)) {
            outlineCachePos1 = pos;
            outlineCacheBoxes1 = boxes;
        } else {
            outlineCachePos2 = pos;
            outlineCacheBoxes2 = boxes;
        }
        return boxes;
    }

    private void drawBoxOutline(PreviewOverlay overlay, double x0, double y0, double z0,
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

    /** 选区长方体的表面填充：只画朝向相机的面，避免背面叠加导致颜色变深 */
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

    private void addSelectionQuad(PreviewOverlay overlay, PreviewProjection projection, int color,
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

    private static String tr(String key, Object... args) {
        return net.minecraft.client.resource.language.I18n.translate(key, args);
    }

    /** 左击方块后显示的详情面板（含相对 .litematic 文件的坐标） */
    private void renderSelectedBlockInfo(PreviewOverlay overlay) {
        if (!fullscreen || selectedBlock == null || renderer.renderer == null) {
            return;
        }
        var state = renderer.renderer.getHoverBlockState(selectedBlock);
        BlockPos filePos = renderer.renderer.toSchematicPos(selectedBlock);
        String stateText = state.toString();
        int maxTextWidth = Math.max(80, this.width - 40);
        if (this.textRenderer.getWidth(stateText) > maxTextWidth) {
            stateText = this.textRenderer.trimToWidth(stateText, maxTextWidth - 10) + "...";
        }
//#if MC == 11701
//$$        String blockId = net.minecraft.util.registry.Registry.BLOCK.getId(state.getBlock()).toString();
//#else
        String blockId = net.minecraft.registry.Registries.BLOCK.getId(state.getBlock()).toString();
//#endif
        String[] lines = {
                tr("litematlist.preview.block_info.name", state.getBlock().getName().getString()),
                tr("litematlist.preview.block_info.id", blockId),
                tr("litematlist.preview.block_info.pos",
                        filePos.getX(), filePos.getY(), filePos.getZ()),
                tr("litematlist.preview.block_info.state", stateText)
        };
        int lineHeight = 10;
        int panelWidth = 0;
        for (String line : lines) {
            panelWidth = Math.max(panelWidth, this.textRenderer.getWidth(line));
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
        overlay.text(tr("litematlist.preview.block_info.hint"),
                panelX + 6, panelY + panelHeight + 3, 0xFFAAAAAA, false);

        // 容器方块：在右侧显示容器内物品（原版容器 UI 风格）
        renderSelectedContainer(overlay);
    }

    /** 选中容器方块时，在屏幕右侧以原版容器 UI 风格显示其中的物品 */
    private void renderSelectedContainer(PreviewOverlay overlay) {
        if (!fullscreen || selectedBlock == null || renderer.renderer == null) {
            return;
        }
        if (!com.litematlist.config.Configs.FeatureToggles.CALCULATE_CONTAINER_DATA.getBooleanValue()) {
            return;
        }
        net.minecraft.block.entity.BlockEntity blockEntity = renderer.renderer.getHoverBlockEntity(selectedBlock);
        if (!(blockEntity instanceof net.minecraft.inventory.Inventory inventory)) {
            return;
        }
        int size = inventory.size();
        if (size <= 0) {
            return;
        }
        boolean furnaceLike = blockEntity instanceof net.minecraft.block.entity.AbstractFurnaceBlockEntity;
        int columns;
        int rows;
        if (furnaceLike || size == 9) {
            // 熔炉类：输入/燃料/输出特殊排版；合成器、投掷器、发射器：3x3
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
        // 容器 UI 固定在右上方，距离窗口顶部 22px
        int panelY = this.y + 22;

        // 原版容器风格：浅灰底 + 黑色边框 + 深色槽位
        overlay.fill(panelX, panelY, panelX + panelWidth, panelY + panelHeight, 0xFFC6C6C6);
        overlay.fill(panelX, panelY, panelX + panelWidth, panelY + 1, 0xFF000000);
        overlay.fill(panelX, panelY + panelHeight - 1, panelX + panelWidth, panelY + panelHeight, 0xFF000000);
        overlay.fill(panelX, panelY, panelX + 1, panelY + panelHeight, 0xFF000000);
        overlay.fill(panelX + panelWidth - 1, panelY, panelX + panelWidth, panelY + panelHeight, 0xFF000000);

        net.minecraft.block.BlockState containerState = renderer.renderer.getHoverBlockState(selectedBlock);
        String title = containerState.getBlock().getName().getString();
        overlay.text(title, panelX + 8, panelY + 6, 0xFF404040, false);
        // 容器名称右侧显示其物品形式图标
        net.minecraft.item.ItemStack iconStack = containerState.getBlock().asItem().getDefaultStack();
        if (!iconStack.isEmpty()) {
            overlay.item(iconStack, panelX + 8 + this.textRenderer.getWidth(title) + 4, panelY + 2);
        }

        if (furnaceLike) {
            // 输入 → 输出 的箭头，燃料在输入下方
            String arrow = "→";
            int arrowX = panelX + 8 + slotSize + (slotSize - this.textRenderer.getWidth(arrow)) / 2;
            int arrowY = panelY + 18 + slotSize + 5;
            overlay.text(arrow, arrowX, arrowY, 0xFF404040, false);
        }

        for (int index = 0; index < size; index++) {
            int column;
            int row;
            if (furnaceLike) {
                // 原版熔炉布局：0=输入（左上）、1=燃料（左下）、2=输出（右中）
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
            net.minecraft.item.ItemStack stack = inventory.getStack(index);
            if (!stack.isEmpty()) {
                // 使用原版物品装饰绘制数量，保证数量位于图标上方
                overlay.itemWithDecorations(stack, slotX + 1, slotY + 1);
            }
        }
    }

    /** 与 3D 预览相机一致的透视投影 */
    private static final class PreviewProjection {
        double camX, camY, camZ;
        double fx, fy, fz;
        double rx, ry, rz;
        double ux, uy, uz;
        double tanHalf, aspect;
        double centerX, centerY, halfW, halfH;

        /** @return {screenX, screenY}；点在相机后方时返回 null */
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
//#endif

    private void mouseDragged(int deltaX, int deltaY) {
        float dX = ((float) deltaX / width) * 180.0F;
        float dY = ((float) deltaY / height) * 180.0F;
        if (freecam) {
            renderer.setRotation(renderer.getPitch() - dY, renderer.getYaw() - dX);
        } else {
            yRot = MathHelper.wrapDegrees(yRot - dX);
            xRot = MathHelper.clamp(xRot + dY, -90.0F, 90.0F);
            updateRendererCameraPos();
        }
    }

    @Override
//#if MC == 12110 || MC == 12111
    protected boolean onMouseClickedImpl(Click click, boolean doubleClick) {
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108
//$$    protected boolean onMouseClickedImpl(int mouseX, int mouseY, int mouseButton) {
//#endif
        if (nonStatic) {
            for (ClickableWidget button : buttons) {
                if (!fullscreen && (button == selectionButton || button == layerButton)) {
                    continue;
                }
                if (button == layerButton && !localSchematic) {
                    continue;
                }
//#if MC == 12110 || MC == 12111
                if (button.mouseClicked(click, doubleClick)) {
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108
//$$                if (button.mouseClicked(mouseX, mouseY, mouseButton)) {
//#endif
                    return true;
                }
            }
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            // Ctrl+左键设置角点1，Ctrl+右键设置角点2（参考投影模组的角点选区）
//#if MC == 12110 || MC == 12111
            boolean ctrlDown = InputUtil.isKeyPressed(mc.getWindow(), InputUtil.GLFW_KEY_LEFT_CONTROL)
                    || InputUtil.isKeyPressed(mc.getWindow(), InputUtil.GLFW_KEY_RIGHT_CONTROL);
            if (ctrlDown && hoveredBlock != null && (click.button() == 0 || click.button() == 1)) {
                setSelectionCorner(click.button() == 0 ? 1 : 2, hoveredBlock);
                leftPressBlock = null;
                return true;
            }
//#else
//$$            boolean ctrlDown = Screen.hasControlDown();
//$$            if (ctrlDown && hoveredBlock != null && (mouseButton == 0 || mouseButton == 1)) {
//$$                setSelectionCorner(mouseButton == 0 ? 1 : 2, hoveredBlock);
//$$                leftPressBlock = null;
//$$                return true;
//$$            }
//#endif
//#endif
//#if MC == 12110 || MC == 12111
            if (click.button() == 0) {
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108
//$$            if (mouseButton == 0) {
//#endif
//#if MC == 12110 || MC == 12111
                lastMouseX = (int) click.x();
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108
//$$                lastMouseX = mouseX;
//#endif
//#if MC == 12110 || MC == 12111
                lastMouseY = (int) click.y();
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108
//$$                lastMouseY = mouseY;
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
                // 记录按下时是否指向方块，松开时未拖动则视为“查看详情”
                leftPressBlock = hoveredBlock;
                leftDragged = false;
                leftPressed = true;
//#endif
                mouseDragging = true;
                return true;
            }
        }
        return false;
    }

    @Override
//#if MC == 12110 || MC == 12111
    public void onMouseReleasedImpl(Click click) {
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108
//$$    public void onMouseReleasedImpl(int mouseX, int mouseY, int mouseButton) {
//#endif
//#if MC == 12110 || MC == 12111
        if (nonStatic && click.button() == 0) {
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108
//$$        if (nonStatic && mouseButton == 0) {
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            if (leftPressed && !leftDragged) {
                // 未拖动：左击方块查看详情，点击空白处关闭；
                // 配置 UI 上的点击不会进入这里，因此不会清空已选方块
                selectedBlock = leftPressBlock;
            }
            leftPressed = false;
            leftPressBlock = null;
            leftDragged = false;
//#endif
            mouseDragging = false;
        }
    }

    @Override
//#if MC == 12110 || MC == 12111
    public boolean onMouseScrolledImpl(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
//#elseif MC == 11701 || MC == 11904 || MC == 12001
//$$    public boolean onMouseScrolledImpl(int mouseX, int mouseY, double verticalAmount) {
//#elseif MC == 12101 || MC == 12104 || MC == 12108
//$$    public boolean onMouseScrolledImpl(int mouseX, int mouseY, double horizontalAmount, double verticalAmount) {
//#endif
        if (nonStatic) {
            if (verticalAmount != 0.0F) {
                float am = -(float) verticalAmount;
                if (freecam) {
//#if MC == 12110 || MC == 12111
                    am *= 2.0F * (MinecraftClient.getInstance().isShiftPressed() ? 2.0F : 1.0F) * (MinecraftClient.getInstance().isCtrlPressed() ? 2.0F : 1.0F);
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108
//$$                    am *= 2.0F * (Screen.hasShiftDown() ? 2.0F : 1.0F) * (Screen.hasControlDown() ? 2.0F : 1.0F);
//#endif
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
                    Vector3f move = getRotationVec(renderer.getPitch(), renderer.getYaw()).mul(am);
//#endif
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
                    renderer.setPos(renderer.getX() + move.x, renderer.getY() + move.y, renderer.getZ() + move.z);
//#endif
//#if MC == 11701
//$$                    Vec3f move = getRotationVec(renderer.getPitch(), renderer.getYaw());
//#endif
//#if MC == 11701
//$$                    move.scale(am);
//#endif
//#if MC == 11701
//$$                    renderer.setPos(renderer.getX() + move.getX(), renderer.getY() + move.getY(), renderer.getZ() + move.getZ());
//#endif
                } else {
                    distance = MathHelper.square(Math.max(0.0F, MathHelper.sqrt(distance) + am * 0.5F));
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
            framebuffer.delete();
            framebuffer = null;
        }
        renderer.close();
        PreviewManager.removeTickable(tickAction);
    }

//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
    private static Vector3f getRotationVec(float pitch, float yaw) {
//#elseif MC == 11701
//$$    private static Vec3f getRotationVec(float pitch, float yaw) {
//#endif
        pitch = pitch * MathHelper.RADIANS_PER_DEGREE;
        yaw = yaw * MathHelper.RADIANS_PER_DEGREE;
        float h = MathHelper.cos(yaw);
        float i = MathHelper.sin(yaw);
        float j = MathHelper.cos(pitch);
        float k = MathHelper.sin(pitch);
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        return new Vector3f(i * j, -k, h * j);
//#elseif MC == 11701
//$$        return new Vec3f(i * j, -k, h * j);
//#endif
    }

    private static class Renderer {

        private final MinecraftClient mc;
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        private final Quaternionf rotation = new Quaternionf();
//#elseif MC == 11701
//$$        private final Vec3f lastRenderPos = new Vec3f();
//#endif
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        private final Vector3f lastRenderPos = new Vector3f();
//#elseif MC == 11701
//$$        private final Vec3f prevPos = new Vec3f();
//#endif
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        private final Vector3f prevPos = new Vector3f();
//#elseif MC == 11701
//$$        private final Vec3f pos = new Vec3f(0.0F, 2.0F, 100.0F);
//#endif
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        private final Vector3f pos = new Vector3f(0.0F, 2.0F, 100.0F);
//#elseif MC == 11701
//$$        private float prevPitch;
//#endif
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        private final Vector2f lastRenderRot = new Vector2f();
//#elseif MC == 11701
//$$        private float prevYaw;
//#endif
        /** 最近一帧插值后的相机俯仰/偏航（跨版本统一读取） */
        private float lastRenderPitchDeg;
        private float lastRenderYawDeg;
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        private final Vector2f prevRot = new Vector2f();
//#elseif MC == 11701
//$$        private float pitch;
//#endif
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        private final Vector2f rot = new Vector2f();
//#elseif MC == 11701
//$$        private float yaw;
//#endif
//#if MC == 12110 || MC == 12111
        private final CameraRenderState cameraRenderState = new CameraRenderState();
//#endif
        private SchematicPreviewRenderer renderer;
        private int lastChunksBuilt;
        private boolean schematicNew;
//#if MC == 12108 || MC == 12110 || MC == 12111
        @Nullable
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
        private RawProjectionMatrix projectionMatrix;
//#endif
//#if MC == 12111
//$$        @Nullable
//#endif
//#if MC == 12111
//$$        private GpuBuffer globalUniform;
//#endif

        private Renderer(MinecraftClient mc) {
            this.mc = mc;
        }

        private void tick() {
            resetPosition();
        }

        private void resetPosition() {
            prevPos.set(pos);
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            prevRot.set(rot);
//#endif
//#if MC == 11701
//$$            prevPitch = pitch;
//#endif
//#if MC == 11701
//$$            prevYaw = yaw;
//#endif
        }

        private float getX() {
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            return pos.x;
//#elseif MC == 11701
//$$            return pos.getX();
//#endif
        }

        private float getY() {
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            return pos.y;
//#elseif MC == 11701
//$$            return pos.getY();
//#endif
        }

        private float getZ() {
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            return pos.z;
//#elseif MC == 11701
//$$            return pos.getZ();
//#endif
        }

        private float lastRenderX() {
//#if MC == 11701
//$$            return lastRenderPos.getX();
//#else
            return lastRenderPos.x;
//#endif
        }

        private float lastRenderY() {
//#if MC == 11701
//$$            return lastRenderPos.getY();
//#else
            return lastRenderPos.y;
//#endif
        }

        private float lastRenderZ() {
//#if MC == 11701
//$$            return lastRenderPos.getZ();
//#else
            return lastRenderPos.z;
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
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            return rot.x;
//#elseif MC == 11701
//$$            return pitch;
//#endif
        }

        private float getYaw() {
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            return rot.y;
//#elseif MC == 11701
//$$            return yaw;
//#endif
        }

        private void setRotation(float pitch, float yaw) {
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            rot.set(MathHelper.clamp(pitch, -90.0F, 90.0F), MathHelper.wrapDegrees(yaw));
//#endif
//#if MC == 11701
//$$            this.pitch = MathHelper.clamp(pitch, -90.0F, 90.0F);
//#endif
//#if MC == 11701
//$$            this.yaw = MathHelper.wrapDegrees(yaw);
//#endif
        }

//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        private void newSchematic(LitematicaSchematic schematic, @Nullable LayerFilter filter) {
//#elseif MC == 11701 || MC == 11904 || MC == 12001
//$$        private void newSchematic(LitematicaSchematic schematic, @Nullable LayerFilter layerFilter) {
//#endif
            if (renderer == null) {
                renderer = new SchematicPreviewRenderer(mc);
            }
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            renderer.setup(schematic, filter);
//#elseif MC == 11701 || MC == 11904 || MC == 12001
//$$            renderer.setup(schematic, layerFilter);
//#endif
            schematicNew = true;
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$        }
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$        private boolean isBuildDone() {
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$            return renderer.isBuildDone();
//#endif
        }

        /** 完全重建渲染器和网格（填充修改后使用，确保不沿用旧网格） */
        private void rebuild(LitematicaSchematic schematic, @Nullable LayerFilter filter) {
            if (renderer != null) {
                renderer.close();
            }
            renderer = new SchematicPreviewRenderer(mc);
            renderer.setup(schematic, filter);
            schematicNew = true;
        }

        private int getAreasOrigin(int axis) {
            return renderer == null ? 0 : renderer.getAreasOrigin(axis);
        }

        private boolean isBuildingTerrainOrStart() {
            return renderer.isBuildingTerrain();
        }

        private boolean needsReRender() {
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            return schematicNew || !pos.equals(lastRenderPos) || !rot.equals(lastRenderRot) || renderer.getBuiltChunksCount() != lastChunksBuilt;
//#elseif MC == 11701
//$$            return schematicNew || !pos.equals(lastRenderPos) || pitch != prevPitch || yaw != prevYaw || renderer.getBuiltChunksCount() != lastChunksBuilt;
//#endif
        }

        private void render(Framebuffer framebuffer, float tickDelta) {
            schematicNew = false;

            if (isBuildingTerrainOrStart()) {
                return;
            }

            lastChunksBuilt = renderer.getBuiltChunksCount();
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$            RenderSystem.backupProjectionMatrix();
//#endif
//#if MC == 11701
//$$            // 1.17.1 的 Matrix4f.projectionMatrix 是正交投影；
//$$            // 透视投影必须使用 viewboxMatrix（FOV 单位为角度）
//$$            Matrix4f projectionMatrix = Matrix4f.viewboxMatrix(
//#elseif MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$            Matrix4f projectionMatrix = new Matrix4f().perspective(
//#endif
//#if MC == 11701
//$$                    (double) PreviewOptions.PREVIEW_FOV,
//#elseif MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$                    (float) PreviewOptions.PREVIEW_FOV * MathHelper.RADIANS_PER_DEGREE,
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$                    (float) framebuffer.viewportWidth / framebuffer.viewportHeight,
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$                    0.05F,
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$                    4096.0F
//#elseif MC == 12101 || MC == 12104
//$$                    1024.0F
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$            );
//#endif
//#if MC == 12001 || MC == 12101
//$$            RenderSystem.setProjectionMatrix(projectionMatrix, VertexSorter.BY_DISTANCE);
//#elseif MC == 12104
//$$            RenderSystem.setProjectionMatrix(projectionMatrix, ProjectionType.PERSPECTIVE);
//#endif
//#if MC == 11904
//$$            // MC 1.19.4 has no per-frame vertex sorter here, translucent geometry is sorted when the
//#endif
//#if MC == 11904
//$$            // chunk buffer is built (see SchematicPreviewRenderer.BuiltChunk)
//#endif
//#if MC == 11701 || MC == 11904
//$$            RenderSystem.setProjectionMatrix(projectionMatrix);
//#endif
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            lastRenderRot.set(MathHelper.lerp(tickDelta, prevRot.x, rot.x), MathHelper.lerpAngleDegrees(tickDelta, prevRot.y, rot.y));
            lastRenderPitchDeg = lastRenderRot.x;
            lastRenderYawDeg = lastRenderRot.y;
//#endif
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$            Matrix4f rotationMatrix = new Matrix4f().rotation(rotation.rotationYXZ(
//#endif
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$                    lastRenderRot.y * MathHelper.RADIANS_PER_DEGREE,
//#endif
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$                    lastRenderRot.x * MathHelper.RADIANS_PER_DEGREE,
//#endif
//#if MC == 11701
//$$            float lastYaw = MathHelper.lerpAngleDegrees(tickDelta, prevYaw, yaw);
//#endif
//#if MC == 11701
//$$            float lastPitch = MathHelper.lerp(tickDelta, prevPitch, pitch);
//$$            lastRenderPitchDeg = lastPitch;
//$$            lastRenderYawDeg = lastYaw;
//#endif
//#if MC == 11701
//$$            // 1.17.1 无 JOML：用 MC 自带的 Quaternion/Matrix4f 构建相机旋转矩阵
//#endif
//#if MC == 11701
//$$            Quaternion quaternion = Quaternion.fromEulerYxz(
//#endif
//#if MC == 11701
//$$                    lastYaw * MathHelper.RADIANS_PER_DEGREE,
//#endif
//#if MC == 11701
//$$                    lastPitch * MathHelper.RADIANS_PER_DEGREE,
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$                    0.0F
//#endif
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$            ).conjugate());
//#endif
//#if MC == 11701
//$$            );
//#endif
//#if MC == 11701
//$$            quaternion.conjugate();
//#endif
//#if MC == 11701
//$$            Matrix4f rotationMatrix = new Matrix4f(quaternion);
//#endif
//#if MC == 12101 || MC == 12104
//$$            Matrix4fStack modelViewStack = RenderSystem.getModelViewStack();
//#endif
//#if MC == 12101 || MC == 12104
//$$            modelViewStack.pushMatrix();
//#endif
//#if MC == 12101 || MC == 12104
//$$            modelViewStack.set(rotationMatrix);
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$            MatrixStack modelViewStack = RenderSystem.getModelViewStack();
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$            modelViewStack.push();
//#endif
//#if MC == 11904 || MC == 12001
//$$            // MC 1.20.1: the GUI model view carries its own z offset (about -11000), which would push
//#endif
//#if MC == 11904 || MC == 12001
//$$            // the whole schematic far beyond the far plane. Start from identity instead.
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$            modelViewStack.loadIdentity();
//#endif
//#if MC == 11701
//$$            modelViewStack.peek().getModel().multiply(rotationMatrix);
//#elseif MC == 11904 || MC == 12001
//$$            modelViewStack.multiplyPositionMatrix(rotationMatrix);
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101
//$$            RenderSystem.applyModelViewMatrix();
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$            // Draw layers
//#endif
            lastRenderPos.set(
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
                    MathHelper.lerp(tickDelta, prevPos.x, pos.x),
//#elseif MC == 11701
//$$                    MathHelper.lerp(tickDelta, prevPos.getX(), pos.getX()),
//#endif
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
                    MathHelper.lerp(tickDelta, prevPos.y, pos.y),
//#elseif MC == 11701
//$$                    MathHelper.lerp(tickDelta, prevPos.getY(), pos.getY()),
//#endif
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
                    MathHelper.lerp(tickDelta, prevPos.z, pos.z)
//#elseif MC == 11701
//$$                    MathHelper.lerp(tickDelta, prevPos.getZ(), pos.getZ())
//#endif
            );
//#if MC == 12108 || MC == 12110 || MC == 12111

//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
            Matrix4fStack modelViewStack = RenderSystem.getModelViewStack();
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
            modelViewStack.pushMatrix();
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
            modelViewStack.set(new Matrix4f().rotation(rotation.rotationYXZ(
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
                    lastRenderRot.y * MathHelper.RADIANS_PER_DEGREE,
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
                    lastRenderRot.x * MathHelper.RADIANS_PER_DEGREE,
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
                    0.0F
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
            ).conjugate()));
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
            RenderSystem.backupProjectionMatrix();
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
            if (projectionMatrix == null) {
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
                projectionMatrix = new RawProjectionMatrix("SchematicPreview");
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
            }
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
            RenderSystem.setProjectionMatrix(projectionMatrix.set(new Matrix4f().perspective(
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
                    (float) PreviewOptions.PREVIEW_FOV * MathHelper.RADIANS_PER_DEGREE,
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
                    (float) framebuffer.textureWidth / framebuffer.textureHeight,
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
                    0.05F,
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
                    4096.0F
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
            )), ProjectionType.PERSPECTIVE);
//#endif
//#if MC == 12111
//$$            // 1.21.11 起区块渲染依赖全局 UBO（相机所在方块坐标、相机位置等），
//#endif
//#if MC == 12111
//$$            // 离屏预览必须写入自己的相机参数，否则方块位置/雾效会跟随玩家相机
//#endif
//#if MC == 12111
//$$            GpuBuffer previousGlobalUniform = RenderSystem.getGlobalSettingsUniform();
//#endif
//#if MC == 12111
//$$            if (globalUniform == null) {
//#endif
//#if MC == 12111
//$$                globalUniform = RenderSystem.getDevice().createBuffer(
//#endif
//#if MC == 12111
//$$                        () -> "SchematicPreview Global Settings UBO",
//#endif
//#if MC == 12111
//$$                        GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST,
//#endif
//#if MC == 12111
//$$                        GlobalSettings.SIZE
//#endif
//#if MC == 12111
//$$                );
//#endif
//#if MC == 12111
//$$            }
//#endif
//#if MC == 12111
//$$            try (MemoryStack memoryStack = MemoryStack.stackPush()) {
//#endif
//#if MC == 12111
//$$                int floorX = MathHelper.floor(lastRenderPos.x);
//#endif
//#if MC == 12111
//$$                int floorY = MathHelper.floor(lastRenderPos.y);
//#endif
//#if MC == 12111
//$$                int floorZ = MathHelper.floor(lastRenderPos.z);
//#endif
//#if MC == 12111
//$$                ByteBuffer byteBuffer = Std140Builder.onStack(memoryStack, GlobalSettings.SIZE)
//#endif
//#if MC == 12111
//$$                        .putIVec3(floorX, floorY, floorZ)
//#endif
//#if MC == 12111
//$$                        .putVec3(floorX - lastRenderPos.x, floorY - lastRenderPos.y, floorZ - lastRenderPos.z)
//#endif
//#if MC == 12111
//$$                        .putVec2(mc.getWindow().getWidth(), mc.getWindow().getHeight())
//#endif
//#if MC == 12111
//$$                        .putFloat(1.0F)
//#endif
//#if MC == 12111
//$$                        .putFloat(0.0F)
//#endif
//#if MC == 12111
//$$                        .putInt(0)
//$$                        .putInt(0)
//#endif
//#if MC == 12111
//$$                        .get();
//#endif
//#if MC == 12111
//$$                RenderSystem.getDevice().createCommandEncoder().writeToBuffer(globalUniform.slice(), byteBuffer);
//#endif
//#if MC == 12111
//$$            }
//#endif
//#if MC == 12111
//$$            RenderSystem.setGlobalSettingsUniform(globalUniform);
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
            // Draw layers
//#endif
//#if MC == 12110 || MC == 12111
            cameraRenderState.initialized = true;
//#endif
//#if MC == 12110 || MC == 12111
            cameraRenderState.orientation = rotation;
//#endif
//#if MC == 12110 || MC == 12111
            cameraRenderState.pos = new Vec3d(lastRenderPos.x, lastRenderPos.y, lastRenderPos.z);
//#endif
//#if MC == 12110 || MC == 12111
            cameraRenderState.entityPos = cameraRenderState.pos;
//#endif
//#if MC == 12110 || MC == 12111
            cameraRenderState.blockPos = BlockPos.ofFloored(cameraRenderState.pos);
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
            mc.gameRenderer.getDiffuseLighting().setShaderLights(DiffuseLighting.Type.LEVEL);
//#endif
//#if MC == 12110 || MC == 12111
            renderer.prepareRender(cameraRenderState, framebuffer);
//#elseif MC == 11701
//$$            renderer.prepareRender(lastRenderPos.getX(), lastRenderPos.getY(), lastRenderPos.getZ(), framebuffer);
//#elseif MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108
//$$            renderer.prepareRender(lastRenderPos.x, lastRenderPos.y, lastRenderPos.z, framebuffer);
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
            renderer.renderBlocks();
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$            renderer.renderLayer(RenderLayer.getSolid());
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$            renderer.renderLayer(RenderLayer.getCutoutMipped());
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$            renderer.renderLayer(RenderLayer.getCutout());
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$            renderer.renderLayer(RenderLayer.getTranslucent());
//#endif
            if (PreviewOptions.RENDER_TILE) {
//#if MC == 12108 || MC == 12110 || MC == 12111
                renderer.renderBlockEntities(new MatrixStack(), tickDelta);
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$                renderer.renderBlockEntities(new MatrixStack(), mc.getBufferBuilders().getEntityVertexConsumers(), tickDelta);
//#endif
            }

//#if MC == 12111
//$$            RenderSystem.setGlobalSettingsUniform(previousGlobalUniform);
//#endif
            RenderSystem.restoreProjectionMatrix();
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            modelViewStack.popMatrix();
//#elseif MC == 11701 || MC == 11904 || MC == 12001
//$$            modelViewStack.pop();
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101
//$$            RenderSystem.applyModelViewMatrix();
//#endif
        }

        private void close() {
            if (renderer != null) {
                renderer.close();
                renderer = null;
            }
//#if MC == 12111
//$$            if (projectionMatrix != null) {
//#endif
//#if MC == 12111
//$$                projectionMatrix.close();
//#endif
//#if MC == 12111
//$$                projectionMatrix = null;
//#endif
//#if MC == 12111
//$$            }
//#endif
//#if MC == 12111
//$$            if (globalUniform != null) {
//#endif
//#if MC == 12111
//$$                globalUniform.close();
//#endif
//#if MC == 12111
//$$                globalUniform = null;
//#endif
//#if MC == 12111
//$$            }
//#endif
        }

    }

}
//#if MC == 11701
//$$
//#endif
//#if MC == 12110 || MC == 12111

//#endif