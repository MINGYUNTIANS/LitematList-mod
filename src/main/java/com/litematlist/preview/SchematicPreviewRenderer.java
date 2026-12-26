package com.litematlist.preview;

import com.litematlist.LitematListMod;
import com.litematlist.schematic.LitematicaBridge.LayerFilter;
//#if MC == 12104
//$$ import com.mojang.blaze3d.buffers.BufferUsage;
//#elseif MC == 260200
//$$ import com.mojang.blaze3d.IndexType;
//$$ import com.mojang.blaze3d.PrimitiveTopology;
//#endif
//#if MC >= 12108 && MC < 260300
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
//#endif
//#if MC == 260200
//$$ import com.mojang.blaze3d.buffers.Std140Builder;
//$$ import com.mojang.blaze3d.buffers.Std140SizeCalculator;
//#endif
import com.mojang.blaze3d.pipeline.RenderTarget;
//#if MC >= 12108 && MC < 260300
import com.mojang.blaze3d.systems.RenderPass;
//#endif
import com.mojang.blaze3d.systems.RenderSystem;
//#if MC == 260102
//$$ import com.mojang.blaze3d.textures.AddressMode;
//#endif
//#if MC >= 12111 && MC < 260300
//$$ import com.mojang.blaze3d.textures.FilterMode;
//#endif
//#if MC >= 260102 && MC < 260300
//$$ import com.mojang.blaze3d.textures.GpuSampler;
//#endif
//#if MC >= 12111 && MC < 260300
//$$ import com.mojang.blaze3d.textures.GpuTextureView;
//#endif
//#if MC < 260400
import com.mojang.blaze3d.vertex.BufferBuilder;
//#endif
//#if MC >= 12101
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
//#endif
import com.mojang.blaze3d.vertex.PoseStack;
//#if MC < 12108
//$$ import com.mojang.blaze3d.vertex.VertexBuffer;
//#endif
//#if MC < 12101
//$$ import com.mojang.blaze3d.vertex.VertexConsumer;
//#endif
//#if MC >= 12108 && MC < 260200
import com.mojang.blaze3d.vertex.VertexFormat;
//#elseif MC == 11701
//$$ import com.mojang.math.Vector3f;
//#elseif MC == 260400
//$$ import com.mojang.blaze3d.vertex.QuadInstance;
//$$ import com.mojang.blaze3d.vertex.SectionBufferBuilder;
//#endif
//#if MC >= 12001
import com.mojang.blaze3d.vertex.VertexSorting;
//#endif
//#if MC < 260300

//#endif
//#if MC >= 12101 && MC < 260102
import fi.dy.masa.litematica.render.schematic.IBufferBuilderPatch;
//#elseif MC >= 260300
//$$ import com.mojang.renderpearl.api.buffers.GpuBuffer;
//$$ import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
//$$ import com.mojang.renderpearl.api.commands.RenderPass;
//$$ import com.mojang.renderpearl.api.pipeline.IndexType;
//$$ import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
//$$ import com.mojang.renderpearl.api.textures.AddressMode;
//$$ import com.mojang.renderpearl.api.textures.FilterMode;
//$$ import com.mojang.renderpearl.api.textures.GpuSampler;
//$$ import com.mojang.renderpearl.api.textures.GpuTextureView;
//$$
//#endif
//#if MC >= 260102 && MC < 260400
//$$ import fi.dy.masa.litematica.render.schematic.BlockModelRendererSchematic;
//$$ import fi.dy.masa.litematica.render.schematic.IBlockOutputSchematic;
//#elseif MC == 260400
//$$ import fi.dy.masa.litematica.render.schematic.block.BlockModelRendererSchematic;
//$$ import fi.dy.masa.litematica.render.schematic.block.IBlockOutputSchematic;
//#endif
import fi.dy.masa.litematica.schematic.LitematicaSchematic;

//#if MC >= 260102 && MC < 260300
//$$ import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
//$$
//#endif
import net.minecraft.client.Minecraft;
//#if MC >= 12108 && MC < 260300
import net.minecraft.client.renderer.DynamicUniforms;
//#elseif MC == 12104
//$$ import net.minecraft.client.renderer.CompiledShaderProgram;
//#endif
//#if MC < 260102
import net.minecraft.client.renderer.ItemBlockRenderTypes;
//#endif
//#if MC < 12110
//$$ import net.minecraft.client.renderer.LightTexture;
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12111
//$$ import net.minecraft.client.renderer.MultiBufferSource;
//#endif
//#if MC < 12108
//$$ import net.minecraft.client.renderer.RenderType;
//#endif
//#if MC < 12104
//$$ import net.minecraft.client.renderer.ShaderInstance;
//#elseif MC >= 260300
//$$ import net.minecraft.client.renderer.DynamicGpuData;
//#endif
//#if MC == 260400
//$$ import net.minecraft.client.renderer.RenderPassLayouts;
//#endif
//#if MC == 12110 || MC == 12111 || MC == 260102 || MC == 260300 || MC == 260400
import net.minecraft.client.renderer.SubmitNodeStorage;
//#endif
//#if MC < 260102
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
//#else
//$$ import net.minecraft.client.renderer.block.FluidRenderer;
//$$ import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
//#endif
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
//#if MC >= 12110
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
//#endif
//#if MC >= 12108
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
//#endif
//#if MC >= 12111
//$$ import net.minecraft.client.renderer.chunk.ChunkSectionLayerGroup;
//$$ import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;
//#endif
//#if MC >= 12108 && MC < 260102
import net.minecraft.client.renderer.chunk.SectionBuffers;
//#endif
//#if MC == 12110 || MC == 12111 || MC == 260102 || MC == 260300 || MC == 260400
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
//#endif
//#if MC >= 12110 && MC < 260102
import net.minecraft.client.renderer.state.CameraRenderState;
//#endif
//#if MC < 260102
import net.minecraft.client.renderer.texture.OverlayTexture;
//#elseif MC == 260102
//$$ import net.minecraft.client.renderer.state.GameRenderState;
//#endif
//#if MC >= 260102
//$$ import net.minecraft.client.renderer.state.level.CameraRenderState;
//#endif
//#if MC >= 12111
//$$ import net.minecraft.client.renderer.texture.TextureAtlas;
//#endif
//#if MC >= 260102
//$$ import net.minecraft.client.resources.model.ModelManager;
//#endif
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
//#if MC >= 11904 && MC < 260400
import net.minecraft.util.RandomSource;
//#endif
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
//#if MC >= 11904 && MC < 260400
import net.minecraft.world.level.levelgen.SingleThreadedRandomSource;
//#endif
import net.minecraft.world.level.material.FluidState;
//#if MC == 12108 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
//$$ import net.minecraft.world.phys.Vec3;
//#endif
import net.minecraft.world.phys.shapes.VoxelShape;

import org.jetbrains.annotations.Nullable;
//#if MC >= 12108 && MC < 260300
import org.joml.Matrix4f;
//#endif
//#if MC >= 11904
import org.joml.Vector3f;
//#endif
//#if MC >= 12108 && MC < 12111
import org.joml.Vector4f;
//#endif
//#if MC < 260200

//#elseif MC == 260200
//$$ import org.lwjgl.system.MemoryStack;
//$$
//$$ import java.nio.ByteBuffer;
//#else
//$$
//#endif
import java.util.ArrayList;
import java.util.Comparator;
//#if MC >= 12108
import java.util.EnumMap;
//#endif
import java.util.HashMap;
//#if MC >= 260102
//$$ import java.util.Iterator;
//#endif
//#if MC == 260400
//$$ import java.util.LinkedHashMap;
//#endif
import java.util.List;
import java.util.Map;
import java.util.Objects;
//#if MC == 11701
//$$ import java.util.Random;
//#elseif MC >= 260200 && MC < 260400
//$$ import java.util.Optional;
//#endif
//#if MC >= 12108
import java.util.OptionalDouble;
//#endif
//#if MC >= 12108 && MC < 260200
import java.util.OptionalInt;
//#endif
import java.util.concurrent.CompletableFuture;

//#if MC == 12111
//$$ /**
 //$$ * 原理图离屏渲染器（1.21.11 渲染管线重构版）：
 //$$ * 与原版区块渲染一致，按方块层把每个区块的顶点写进共享 UBO（ChunkSection），
 //$$ * 再按 BlockRenderLayerGroup（OPAQUE/TRANSLUCENT/TRIPWIRE）分别提交绘制 pass。
 //$$ */
//#endif
public class SchematicPreviewRenderer implements AutoCloseable {

//#if MC >= 12108 && MC < 260102
    private static final ChunkSectionLayer[] BLOCK_RENDER_LAYER_ORDER =
            new ChunkSectionLayer[] {
                ChunkSectionLayer.SOLID,
                ChunkSectionLayer.CUTOUT,
//#endif
//#if MC >= 12108 && MC < 12111
                ChunkSectionLayer.CUTOUT_MIPPED,
//#endif
//#if MC >= 12108 && MC < 260102
                ChunkSectionLayer.TRANSLUCENT,
                ChunkSectionLayer.TRIPWIRE
            };
//#endif
//#if MC == 12111
    //$$ private final Minecraft mc;
//#endif
    private final WorldSchematicWrapper world;
//#if MC < 260102
    private final BlockRenderDispatcher blockRenderManager;
//#endif
//#if MC < 12110
    //$$ private final BlockEntityRenderDispatcher blockEntityRenderDispatcher;
//#elseif MC >= 260102
    //$$ private final FluidRenderer fluidRenderer;
    //$$ private final ModelManager modelManager;
//#endif
//#if MC >= 12110
    private final BlockEntityRenderDispatcher blockEntityRenderManager;
//#endif
//#if MC >= 12110 && MC < 260200
    private final SubmitNodeStorage orderedRenderCommandQueue;
//#endif
//#if MC == 12108 || MC == 12110 || MC == 260102
    private final CustomVertexConsumerProvider customVertexConsumerProvider;
//#elseif MC == 12111
    //$$ private final MultiBufferSource.BufferSource immediate;
//#elseif MC >= 260300
    //$$ private final SubmitNodeStorage submitNodeStorage;
//#endif
//#if MC == 12110 || MC == 12111 || MC == 260102 || MC == 260300 || MC == 260400
    private final FeatureRenderDispatcher renderDispatcher;
//#endif
    private final List<ChunkEntry> chunks = new ArrayList<>();
    private final Vector3f pos = new Vector3f(Float.MIN_VALUE, Float.MIN_VALUE, Float.MIN_VALUE);
//#if MC < 260102
    private final Vector3f lastPos =
            new Vector3f(Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE);
    private ChunkPos lastChunkPos = new ChunkPos(Integer.MIN_VALUE, Integer.MIN_VALUE);
//#else
    //$$ private ChunkPos chunkPos = new ChunkPos(Integer.MIN_VALUE, Integer.MIN_VALUE);
//#endif
//#if MC >= 12110
    private CameraRenderState cameraRenderState;
//#endif
    private boolean updated;
    private boolean canceled;
    private RenderTarget target;
//#if MC == 260102 || MC == 260300 || MC == 260400
    //$$ private GpuSampler textureSampler;
//#elseif MC == 260200
    //$$ private GpuBufferSlice dummyFog;
    //$$ private GpuBuffer dummyFogBuffer;
    //$$ private static final int FOG_UBO_SIZE =
            //$$ new Std140SizeCalculator()
                    //$$ .putVec4()
                    //$$ .putFloat()
                    //$$ .putFloat()
                    //$$ .putFloat()
                    //$$ .putFloat()
                    //$$ .putFloat()
                    //$$ .putFloat()
                    //$$ .get();
//#endif

    public SchematicPreviewRenderer(Minecraft mc) {
//#if MC == 12111
        //$$ this.mc = mc;
//#endif
        world = new WorldSchematicWrapper(mc);
//#if MC < 260102
        blockRenderManager = mc.getBlockRenderer();
//#endif
//#if MC < 12110
        //$$ blockEntityRenderDispatcher = mc.getBlockEntityRenderDispatcher();
//#endif
//#if MC < 12108
    //$$ }
//$$
//#endif
//#if MC < 12101
    //$$ public void setup(LitematicaSchematic schematic, @Nullable LayerFilter layerFilter) {
//#elseif MC >= 260102
        //$$ modelManager = mc.getModelManager();
        //$$ fluidRenderer = new FluidRenderer(modelManager.getFluidStateModelSet());
//#endif
//#if MC >= 12110
        blockEntityRenderManager = mc.getBlockEntityRenderDispatcher();
//#endif
//#if MC >= 12110 && MC < 260200
        orderedRenderCommandQueue = new SubmitNodeStorage();
//#endif
//#if MC == 12108 || MC == 12110 || MC == 260102
        customVertexConsumerProvider =
                new CustomVertexConsumerProvider(mc.renderBuffers().bufferSource());
//#elseif MC == 12111
        //$$ immediate = mc.renderBuffers().bufferSource();
//#endif
//#if MC >= 12110 && MC < 260200
        renderDispatcher =
                new FeatureRenderDispatcher(
                        orderedRenderCommandQueue,
//#endif
//#if MC >= 12110 && MC < 260102
                        blockRenderManager,
//#elseif MC == 260102
                        //$$ modelManager,
//#endif
//#if MC == 12110 || MC == 260102
                        customVertexConsumerProvider,
//#elseif MC == 12111
                        //$$ immediate,
//#endif
//#if MC >= 12110 && MC < 260200
                        mc.getAtlasManager(),
                        new DummyOutlineVertexConsumerProvider(),
                        new DummyVertexConsumerProvider(),
//#endif
//#if MC >= 12110 && MC < 260102
                        mc.font);
//#elseif MC == 260102
                        //$$ mc.font,
                        //$$ new GameRenderState());
//#endif
//#if MC >= 12108 && MC < 260300
    }

//#endif
//#if MC >= 12101 && MC < 260300
    public void setup(LitematicaSchematic schematic, @Nullable LayerFilter filter) {
//#elseif MC >= 260300
        //$$ submitNodeStorage = new SubmitNodeStorage();
        //$$ renderDispatcher = mc.gameRenderer.featureRenderDispatcher();
    //$$ }
//$$
    //$$ public void setup(LitematicaSchematic schematic, @Nullable LayerFilter layerFilter) {
//#endif
        close();
//#if MC >= 12101 && MC < 260300
        world.setSchematic(schematic, filter);
//#else
        //$$ world.setSchematic(schematic, layerFilter);
//#endif

        int height = world.getSize().getY();
        int chunksX = world.getSize().getX() >>> 4;
        int chunksZ = world.getSize().getZ() >>> 4;

        for (int chunkX = 0; chunkX <= chunksX; chunkX++) {
            for (int chunkZ = 0; chunkZ <= chunksZ; chunkZ++) {
                ChunkPos chunkPos = new ChunkPos(chunkX, chunkZ);
                chunks.add(
                        new ChunkEntry(
                                chunkPos,
                                CompletableFuture.supplyAsync(
                                        () -> {
//#if MC >= 11904 && MC < 260400
                                            RandomSource random = new SingleThreadedRandomSource(0);
//#elseif MC == 11701
                                            //$$ Random random = new Random(0);
//#endif
                                            BuiltChunk chunk = new BuiltChunk();
//#if MC < 260102
                                            PoseStack matrices = new PoseStack();
//#else
                                            //$$ BlockModelRendererSchematic blockModelRenderer =
                                                    //$$ new BlockModelRendererSchematic();
                                            //$$ blockModelRenderer.enableCache();
//#endif
                                            BlockPos.MutableBlockPos worldPos =
                                                    new BlockPos.MutableBlockPos();
                                            int chunkStartX = chunkPos.getMinBlockX();
                                            int chunkStartZ = chunkPos.getMinBlockZ();
                                            int chunkEndX = chunkStartX + 16;
                                            int chunkEndZ = chunkStartZ + 16;
//#if MC >= 260102 && MC < 260400
//$$
                                            //$$ IBlockOutputSchematic blockOutput =
                                                    //$$ (bx, by, bz, quad, inst) -> {
                                                        //$$ ChunkSectionLayer layer =
                                                                //$$ quad.materialInfo().layer();
                                                        //$$ BufferBuilder builder =
                                                                //$$ chunk.getBuilderByLayer(layer);
                                                        //$$ builder.putBlockBakedQuad(
                                                                //$$ bx, by, bz, quad, inst);
                                                    //$$ };
//$$
//#endif
//#if MC < 260400
                                            for (int y = 0; y < height; y++) {
                                                for (int z = chunkStartZ; z < chunkEndZ; z++) {
                                                    for (int x = chunkStartX; x < chunkEndX; x++) {
                                                        if (canceled) {
                                                            chunk.close();
                                                            return null;
                                                        }
                                                        worldPos.set(x, y, z);
                                                        BlockState state =
                                                                world.getBlockState(worldPos);
                                                        FluidState fluid = state.getFluidState();
                                                        boolean renderFluid = !fluid.isEmpty();
                                                        boolean renderBlock =
                                                                state.getRenderShape()
                                                                        == RenderShape.MODEL;
//#endif
//#if MC < 260102
                                                        if (renderFluid || renderBlock) {
                                                            matrices.pushPose();
                                                            matrices.translate(
                                                                    worldPos.getX() & 0xF,
                                                                    worldPos.getY(),
                                                                    worldPos.getZ() & 0xF);
//#elseif MC == 260400
                                            //$$ int sectionCount = (height + 15) >> 4;
//$$
                                            //$$ // 26.4 的顶点位置压缩为 4 位（0~16），必须按 16 高的 section 分别构建，
                                            //$$ // 由 ChunkSectionInfo 的 y 提供 section 原点平移。
                                            //$$ for (int sectionY = 0;
                                                    //$$ sectionY < sectionCount;
                                                    //$$ sectionY++) {
                                                //$$ final int sectionIndex = sectionY;
                                                //$$ // 26.4 压缩面格式每个面只存一个颜色；Litematica 的 AO 处理器把
                                                //$$ // 生物群系着色与 AO 明暗都写进逐顶点颜色里，这里拆回「整面基色 + 逐顶点亮度」，
                                                //$$ // 否则树叶等带生物群系着色的方块会显示为白色。
                                                //$$ QuadInstance quadInstance = new QuadInstance();
                                                //$$ int[] vertexColors = new int[4];
                                                //$$ IBlockOutputSchematic blockOutput =
                                                        //$$ (bx, by, bz, quad, inst) -> {
                                                            //$$ ChunkSectionLayer layer =
                                                                    //$$ quad.materialInfo().layer();
                                                            //$$ int r = 0, g = 0, b = 0, a = 0;
                                                            //$$ for (int v = 0; v < 4; v++) {
                                                                //$$ int c = inst.getColor(v);
                                                                //$$ vertexColors[v] = c;
                                                                //$$ r = Math.max(r, (c >> 16) & 0xFF);
                                                                //$$ g = Math.max(g, (c >> 8) & 0xFF);
                                                                //$$ b = Math.max(b, c & 0xFF);
                                                                //$$ a = Math.max(a, (c >>> 24) & 0xFF);
                                                            //$$ }
                                                            //$$ int tint =
                                                                    //$$ (a << 24) | (r << 16) | (g << 8)
                                                                            //$$ | b;
                                                            //$$ int tintLum = luminance(tint);
                                                            //$$ for (int v = 0; v < 4; v++) {
                                                                //$$ int brightness =
                                                                        //$$ tintLum <= 0
                                                                                //$$ ? 255
                                                                                //$$ : (int)
                                                                                        //$$ Math.min(
                                                                                                //$$ 255L,
                                                                                                //$$ (255L
                                                                                                                        //$$ * luminance(
                                                                                                                                //$$ vertexColors[
                                                                                                                                        //$$ v])
                                                                                                                //$$ + tintLum
                                                                                                                        //$$ / 2)
                                                                                                        //$$ / tintLum);
                                                                //$$ quadInstance.setBrightness(
                                                                        //$$ v, (short) brightness);
                                                                //$$ quadInstance.setLightCoords(
                                                                        //$$ v, inst.getLightCoords(v));
                                                            //$$ }
                                                            //$$ quadInstance.setColor(tint);
                                                            //$$ quadInstance.setOverlayCoords(
                                                                    //$$ inst.overlayCoords());
                                                            //$$ chunk.getBuilder(sectionIndex, layer)
                                                                    //$$ .addQuad(
                                                                            //$$ bx,
                                                                            //$$ by,
                                                                            //$$ bz,
                                                                            //$$ quad,
                                                                            //$$ quadInstance);
                                                        //$$ };
                                                //$$ FluidRenderer.Output fluidOutput =
                                                        //$$ (layer, fx, fy, fz, quad, a, b, c) ->
                                                                //$$ chunk.getBuilder(
                                                                                //$$ sectionIndex, layer)
                                                                        //$$ .addFluidQuad(
                                                                                //$$ fx, fy, fz, quad, a,
                                                                                //$$ b, c);
//$$
                                                //$$ int startY = sectionY << 4;
                                                //$$ int endY = Math.min(height, startY + 16);
                                                //$$ for (int y = startY; y < endY; y++) {
                                                    //$$ for (int z = chunkStartZ; z < chunkEndZ; z++) {
                                                        //$$ for (int x = chunkStartX;
                                                                //$$ x < chunkEndX;
                                                                //$$ x++) {
                                                            //$$ if (canceled) {
                                                                //$$ chunk.close();
                                                                //$$ return null;
                                                            //$$ }
                                                            //$$ worldPos.set(x, y, z);
                                                            //$$ BlockState state =
                                                                    //$$ world.getBlockState(worldPos);
                                                            //$$ FluidState fluid =
                                                                    //$$ state.getFluidState();
                                                            //$$ boolean renderFluid = !fluid.isEmpty();
                                                            //$$ boolean renderBlock =
                                                                    //$$ state.getRenderShape()
                                                                            //$$ == RenderShape.MODEL;
                                                            //$$ Vec3 offset =
                                                                    //$$ new Vec3(
                                                                            //$$ x & 0xF, y & 0xF,
                                                                            //$$ z & 0xF);
//$$
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260400
                                                            if (renderFluid) {
//#endif
//#if MC >= 11904 && MC < 12101
                                                                //$$ // MC 1.20.1: fluid vertices use
                                                                //$$ // section-relative Y, so compensate
                                                                //$$ // the section origin
//#endif
//#if MC >= 12108 && MC < 260102
                                                                ChunkSectionLayer layer =
//#elseif MC < 12108
                                                                //$$ RenderType layer =
//#endif
//#if MC < 260102
                                                                        ItemBlockRenderTypes
                                                                                .getRenderLayer(
                                                                                        fluid);
//#endif
//#if MC >= 12101 && MC < 260102
                                                                BufferBuilder builder =
//#elseif MC < 12101
                                                                //$$ PreviewBufferBuilder builder =
//#endif
//#if MC < 260102
                                                                        chunk.getBuilderByLayer(
                                                                                layer);
//#endif
//#if MC >= 12101 && MC < 260102
                                                                ((IBufferBuilderPatch) builder)
                                                                        .litematica$setOffsetY(
                                                                                (worldPos.getY()
                                                                                                >> 4)
                                                                                        << 4);
//#elseif MC < 12101
                                                                //$$ builder.setYOffset(
                                                                        //$$ (worldPos.getY() >> 4)
                                                                                //$$ << 4);
//#endif
//#if MC < 260102
                                                                blockRenderManager.renderLiquid(
                                                                        worldPos, world, builder,
//#elseif MC == 260400
                                                                //$$ fluidRenderer.tesselate(
                                                                        //$$ world,
                                                                        //$$ worldPos,
                                                                        //$$ fluidOutput,
                                                                        //$$ state,
//#endif
//#if MC >= 11904 && MC < 260102
                                                                        state, fluid);
//#elseif MC == 11701 || MC == 260400
                                                                        //$$ fluid);
//#endif
//#if MC >= 12101 && MC < 260102
                                                                ((IBufferBuilderPatch) builder)
                                                                        .litematica$setOffsetY(
                                                                                0.0F);
//#elseif MC < 12101
                                                                //$$ builder.setYOffset(0.0);
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260400
                                                            }
                                                            if (renderBlock) {
//#endif
//#if MC >= 12108 && MC < 260102
                                                                ChunkSectionLayer layer =
//#elseif MC < 12108
                                                                //$$ RenderType layer =
//#endif
//#if MC < 260102
                                                                        ItemBlockRenderTypes
                                                                                .getChunkRenderType(
                                                                                        state);
                                                                BufferBuilder builder =
                                                                        chunk.getBuilderByLayer(
                                                                                layer);
                                                                blockRenderManager
                                                                        .getModelRenderer()
                                                                        .tesselateWithAO(
                                                                                world,
                                                                                blockRenderManager
                                                                                        .getBlockModel(
//#endif
//#if MC >= 12108 && MC < 260102
                                                                                                state)
                                                                                        .collectParts(
                                                                                                random),
//#elseif MC < 12108
                                                                                                //$$ state),
//#endif
//#if MC < 260102
                                                                                state,
                                                                                worldPos,
                                                                                matrices,
                                                                                builder,
                                                                                true,
//#endif
//#if MC < 12108
                                                                                //$$ random,
                                                                                //$$ state.getSeed(
                                                                                        //$$ worldPos),
//#endif
//#if MC < 260102
                                                                                OverlayTexture
                                                                                        .NO_OVERLAY);
                                                            }
                                                            matrices.popPose();
                                                        }
                                                    }
                                                }
                                            }
//#elseif MC >= 260102 && MC < 260400
                                                        //$$ Vec3 offset = new Vec3(x & 0xF, y, z & 0xF);
//$$
                                                        //$$ if (renderFluid) {
                                                            //$$ FluidRenderer.Output fluidOutput =
                                                                    //$$ chunk::getBuilderByLayer;
                                                            //$$ fluidRenderer.tesselate(
                                                                    //$$ world,
                                                                    //$$ worldPos,
                                                                    //$$ fluidOutput,
                                                                    //$$ state,
                                                                    //$$ fluid);
                                                        //$$ }
                                                        //$$ if (renderBlock) {
                                                            //$$ BlockStateModel model =
                                                                    //$$ modelManager
                                                                            //$$ .getBlockStateModelSet()
                                                                            //$$ .get(state);
                                                            //$$ blockModelRenderer.tessellateBlock(
                                                                    //$$ world,
                                                                    //$$ state,
                                                                    //$$ worldPos,
                                                                    //$$ offset,
                                                                    //$$ model,
                                                                    //$$ state.getSeed(worldPos),
                                                                    //$$ blockOutput);
//#else
                                                                //$$ BlockStateModel model =
                                                                        //$$ modelManager
                                                                                //$$ .getBlockStateModelSet()
                                                                                //$$ .get(state);
                                                                //$$ blockModelRenderer.tessellateBlock(
                                                                        //$$ world,
                                                                        //$$ state,
                                                                        //$$ worldPos,
                                                                        //$$ offset,
                                                                        //$$ model,
                                                                        //$$ state.getSeed(worldPos),
                                                                        //$$ blockOutput);
                                                            //$$ }
//#endif
//#if MC >= 260102
                                                        //$$ }
                                                    //$$ }
                                                //$$ }
                                            //$$ }
                                            //$$ blockModelRenderer.disableCache();
//#endif
                                            return chunk;
                                        })));
            }
        }
    }

//#if MC < 260102
    /** 全屏预览悬停检测：读取渲染空间中的方块状态（含层级过滤，范围外为 AIR） */
//#endif
    public BlockState getHoverBlockState(BlockPos pos) {
        return world.getBlockState(pos);
    }

//#if MC < 260102
    /** 全屏预览悬停检测：按方块实际模型轮廓取碰撞箱（台阶/活板门等不再是整方块） */
//#endif
    public VoxelShape getHoverOutline(BlockPos pos) {
        return world.getBlockState(pos).getShape(world, pos);
    }

//#if MC < 260102
    /** 全屏预览：读取方块实体（容器方块可从中读取物品列表） */
//#endif
    public BlockEntity getHoverBlockEntity(BlockPos pos) {
        return world.getBlockEntity(pos);
    }

//#if MC < 260102
    /** 渲染空间坐标 → .litematic 文件坐标 */
//#endif
    public BlockPos toSchematicPos(BlockPos renderPos) {
        return world.toSchematicPos(renderPos);
    }

//#if MC < 260102
    /** .litematic 文件坐标 → 渲染空间坐标 */
//#endif
    public BlockPos toRenderPos(BlockPos schematicPos) {
        return world.toRenderPos(schematicPos);
    }

//#if MC < 260102
    /** 指定轴向的文件原点坐标（供预览内层级规则换算） */
//#endif
    public int getAreasOrigin(int axis) {
        return world.getAreasOrigin(axis);
    }

//#if MC >= 12110
    public void prepareRender(CameraRenderState cameraRenderState, RenderTarget target) {
        this.cameraRenderState = cameraRenderState;
//#else
    //$$ public void prepareRender(float x, float y, float z, RenderTarget target) {
//#endif
        this.target = target;
//#if MC >= 12110 && MC < 260102
        pos.set(cameraRenderState.pos.x, cameraRenderState.pos.y, cameraRenderState.pos.z);
//#elseif MC < 12110
        //$$ pos.set(x, y, z);
//#endif
//#if MC < 260102
        updated = !lastPos.equals(pos);
//#else
        //$$ updated =
                //$$ !pos.equals(
                        //$$ (float) cameraRenderState.pos.x,
                        //$$ (float) cameraRenderState.pos.y,
                        //$$ (float) cameraRenderState.pos.z);
//#endif
        if (updated) {
//#if MC >= 12110 && MC < 260102
            lastPos.set(cameraRenderState.pos.x, cameraRenderState.pos.y, cameraRenderState.pos.z);
            ChunkPos chunkPos =
//#elseif MC < 12110
            //$$ lastPos.set(x, y, z);
            //$$ ChunkPos chunkPos = new ChunkPos(Mth.floor(x) >> 4, Mth.floor(z) >> 4);
//#else
            //$$ pos.set(cameraRenderState.pos.x, cameraRenderState.pos.y, cameraRenderState.pos.z);
            //$$ ChunkPos newChunkPos =
//#endif
//#if MC >= 12110
                    new ChunkPos(
                            Mth.floor(cameraRenderState.pos.x) >> 4,
                            Mth.floor(cameraRenderState.pos.z) >> 4);
//#endif
//#if MC < 260102
            if (!lastChunkPos.equals(chunkPos)) {
                lastChunkPos = chunkPos;
//#else
            //$$ if (!this.chunkPos.equals(newChunkPos)) {
                //$$ this.chunkPos = newChunkPos;
//#endif
                chunks.sort(
                        Comparator.comparingInt(
                                chunk ->
//#if MC < 260102
                                        -(Math.abs(chunk.pos.x - chunkPos.x)
                                                + Math.abs(chunk.pos.z - chunkPos.z))));
            }
        }
    }

//#endif
//#if MC < 12108
    //$$ public void renderLayer(RenderType layer) {
        //$$ layer.setupRenderState();
//#endif
//#if MC < 12101
        //$$ boolean startedDrawing = false;
        //$$ for (ChunkEntry chunkEntry : chunks) {
            //$$ if (!chunkEntry.future.isDone()) {
                //$$ continue;
            //$$ }
            //$$ BuiltChunk chunk = chunkEntry.future.join();
            //$$ if (chunk == null) {
                //$$ continue;
            //$$ }
            //$$ chunk.uploadBufferIfNot(layer);
            //$$ VertexBuffer buffer = chunk.buffers.get(layer);
            //$$ if (buffer == null) {
                //$$ continue;
            //$$ }
            //$$ ShaderInstance shader = RenderSystem.getShader();
//#endif
//#if MC == 11701
            //$$ // 1.17.1：chunkOffset uniform 必须在该 (chunk) 程序使用时上传
//#elseif MC >= 11904 && MC < 12101
            //$$ // MC 1.20.1: the chunk offset uniform must be uploaded while the (chunk) program is in
            //$$ // use
//#endif
//#if MC < 12101
            //$$ shader.apply();
            //$$ if (shader.CHUNK_OFFSET != null) {
                //$$ shader.CHUNK_OFFSET.set(
//#endif
//#if MC == 11701
                        //$$ chunkEntry.pos.getMinBlockX() - pos.x(),
                        //$$ -pos.y(),
                        //$$ chunkEntry.pos.getMinBlockZ() - pos.z());
//#elseif MC >= 11904 && MC < 12101
                        //$$ chunkEntry.pos.getMinBlockX() - pos.x,
                        //$$ -pos.y,
                        //$$ chunkEntry.pos.getMinBlockZ() - pos.z);
//#endif
//#if MC < 12101
                //$$ shader.CHUNK_OFFSET.upload();
            //$$ }
            //$$ target.bindWrite(true);
//#endif
//#if MC == 11701
            //$$ // 1.17.1：VertexBuffer 不会自行绑定顶点数组，需调用方绑定
//#elseif MC >= 11904 && MC < 12101
            //$$ // MC 1.20.1: VertexBuffer.draw(...) does not bind its own vertex array, the caller has
            //$$ // to
//#endif
//#if MC < 12101
            //$$ buffer.bind();
            //$$ buffer.drawWithShader(
                    //$$ RenderSystem.getModelViewMatrix(), RenderSystem.getProjectionMatrix(), shader);
//#endif
//#if MC == 11701
            //$$ buffer.drawChunkLayer();
//#endif
//#if MC < 12101
            //$$ VertexBuffer.unbind();
            //$$ startedDrawing = true;
        //$$ }
//#endif
//#if MC >= 11904 && MC < 12101
        //$$ if (startedDrawing) {
            //$$ layer.format().clearBufferState();
        //$$ }
//#endif
//#if MC < 12101
        //$$ VertexBuffer.unbind();
//#elseif MC >= 12101 && MC < 12108
        //$$ chunks.forEach(
                //$$ chunkEntry -> {
                    //$$ if (!chunkEntry.future.isDone()) {
                        //$$ return;
                    //$$ }
                    //$$ BuiltChunk chunk = chunkEntry.future.join();
                    //$$ if (chunk == null) {
                        //$$ return;
                    //$$ }
                    //$$ boolean uploaded = chunk.uploadBufferIfNot(layer);
                    //$$ VertexBuffer buffer = chunk.buffers.get(layer);
                    //$$ if (buffer == null) {
                        //$$ return;
                    //$$ }
                    //$$ if (updated || uploaded) {
                        //$$ chunk.resortTransparent(
                                //$$ layer,
                                //$$ VertexSorting.byDistance(
                                        //$$ pos.x - chunkEntry.pos.getMinBlockX(),
                                        //$$ pos.y,
                                        //$$ pos.z - chunkEntry.pos.getMinBlockZ()));
                    //$$ }
//#endif
//#if MC == 12101
                    //$$ ShaderInstance shader = RenderSystem.getShader();
//#elseif MC == 12104
                    //$$ CompiledShaderProgram shader = RenderSystem.getShader();
//#endif
//#if MC >= 12101 && MC < 12108
                    //$$ shader.apply();
//#endif
//#if MC == 12101
                    //$$ if (shader.CHUNK_OFFSET != null) {
                        //$$ shader.CHUNK_OFFSET.set(
//#elseif MC == 12104
                    //$$ if (shader.MODEL_OFFSET != null) {
                        //$$ shader.MODEL_OFFSET.set(
//#endif
//#if MC >= 12101 && MC < 12108
                                //$$ chunkEntry.pos.getMinBlockX() - pos.x,
                                //$$ -pos.y,
                                //$$ chunkEntry.pos.getMinBlockZ() - pos.z);
//#endif
//#if MC == 12101
                        //$$ shader.CHUNK_OFFSET.upload();
//#elseif MC == 12104
                        //$$ shader.MODEL_OFFSET.upload();
//#endif
//#if MC >= 12101 && MC < 12108
                    //$$ }
                    //$$ buffer.bind();
                    //$$ target.bindWrite(true);
                    //$$ buffer.drawWithShader(
                            //$$ RenderSystem.getModelViewMatrix(),
                            //$$ RenderSystem.getProjectionMatrix(),
                            //$$ shader);
                    //$$ shader.apply();
//#endif
//#if MC == 12101
                    //$$ if (shader.CHUNK_OFFSET != null) {
                        //$$ shader.CHUNK_OFFSET.set(0.0F, 0.0F, 0.0F);
                        //$$ shader.CHUNK_OFFSET.upload();
//#elseif MC == 12104
                    //$$ if (shader.MODEL_OFFSET != null) {
                        //$$ shader.MODEL_OFFSET.set(0.0F, 0.0F, 0.0F);
                        //$$ shader.MODEL_OFFSET.upload();
//#endif
//#if MC >= 12101 && MC < 12108
                    //$$ }
                //$$ });
//#endif
//#if MC >= 12108 && MC < 12111
    public void renderBlocks() {
//#elseif MC < 12108
        //$$ layer.clearRenderState();
//#elseif MC == 12111
    //$$ /**
     //$$ * 收集所有区块的绘制对象：每个区块一个 ChunkSection 信息（携带区块原点的绝对坐标），
     //$$ * 顶点排序按「相机到区块原点」的距离进行，与原版区块渲染语义一致。
     //$$ */
//#else
                                        //$$ -(Math.abs(chunk.pos().x() - newChunkPos.x())
                                                //$$ + Math.abs(chunk.pos().z() - newChunkPos.z()))));
            //$$ }
        //$$ }
    //$$ }
//$$
//#endif
//#if MC == 260200
    //$$ @SuppressWarnings({"rawtypes", "unchecked"})
//#endif
//#if MC >= 12111 && MC < 260300
    //$$ private ChunkSectionsToRender prepareChunks() {
//#elseif MC >= 260300
    //$$ private ChunkSectionsToRender prepareChunks(GpuTextureView blockAtlas) {
        //$$ Iterator<ChunkEntry> chunkIterator = chunks.iterator();
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111 || MC == 260300
        EnumMap<ChunkSectionLayer, List<RenderPass.Draw<GpuBufferSlice[]>>> drawsPerLayer =
                new EnumMap<>(ChunkSectionLayer.class);
//#endif
//#if MC >= 12108 && MC < 260102
        int maxIndicesRequired = 0;
//#endif
//#if MC >= 12108 && MC < 12111
        List<DynamicUniforms.Transform> dynamicTransforms = new ArrayList<>();

        VertexSorting vertexSorter = VertexSorting.byDistance(pos.x, pos.y, pos.z);
//#endif
//#if MC >= 12108 && MC < 260102
        for (ChunkSectionLayer layer : BLOCK_RENDER_LAYER_ORDER) {
            drawsPerLayer.put(layer, new ArrayList<>());
//#endif
//#if MC >= 12108 && MC < 12111

            for (ChunkEntry chunk : chunks) {
                if (chunk.future.isDone()) {
                    BuiltChunk built = chunk.future.join();
                    built.uploadBuffer(layer, vertexSorter);
                    SectionBuffers buffers = built.buffers.get(layer);
                    if (buffers != null) {
                        if (updated) {
                            built.resortTransparent(layer, vertexSorter);
                        }

                        GpuBuffer gpuBuffer;
                        VertexFormat.IndexType indexType;
                        if (buffers.getIndexBuffer() == null) {
                            maxIndicesRequired =
                                    Math.max(maxIndicesRequired, buffers.getIndexCount());

                            gpuBuffer = null;
                            indexType = null;
                        } else {
                            gpuBuffer = buffers.getIndexBuffer();
                            indexType = buffers.getIndexType();
                        }

                        int j = dynamicTransforms.size();
                        dynamicTransforms.add(
                                new DynamicUniforms.Transform(
                                        RenderSystem.getModelViewMatrix(),
                                        new Vector4f(1.0F),
                                        new Vector3f(
                                                chunk.pos.getMinBlockX() - pos.x,
                                                -pos.y,
                                                chunk.pos.getMinBlockZ() - pos.z),
                                        new Matrix4f(),
                                        1.0F));
                        drawsPerLayer
                                .get(layer)
                                .add(
                                        new RenderPass.Draw<>(
                                                0,
                                                buffers.getVertexBuffer(),
                                                gpuBuffer,
                                                indexType,
                                                0,
                                                buffers.getIndexCount(),
                                                (gpuBufferSlicesx, uniformUploader) ->
                                                        uniformUploader.upload(
                                                                "DynamicTransforms",
                                                                gpuBufferSlicesx[j])));
                    }
                }
            }
        }

//#elseif MC >= 260102 && MC < 260300
        //$$ Iterator<ChunkEntry> chunkIterator = chunks.iterator();
        //$$ EnumMap<ChunkSectionLayer, Int2ObjectOpenHashMap<List<RenderPass.Draw<GpuBufferSlice[]>>>>
                //$$ enumMap = new EnumMap<>(ChunkSectionLayer.class);
//#elseif MC == 260400
        //$$ EnumMap<ChunkSectionLayer, List<ChunkSectionsToRender.DrawSeparateDrawGroup>>
                //$$ drawsPerLayer = new EnumMap<>(ChunkSectionLayer.class);
//#endif
//#if MC >= 260102
        //$$ int maxIndices = 0;
//$$
        //$$ for (ChunkSectionLayer chunkSectionLayer : ChunkSectionLayer.values()) {
//#endif
//#if MC >= 260102 && MC < 260300
            //$$ enumMap.put(chunkSectionLayer, new Int2ObjectOpenHashMap<>());
//#endif
//#if MC >= 12111 && MC < 260300
        //$$ }
//$$
        //$$ List<DynamicUniforms.ChunkSectionInfo> chunkSectionInfos = new ArrayList<>();
//#endif
//#if MC == 12111
        //$$ GpuTextureView atlasView =
                //$$ mc.getTextureManager().getTexture(TextureAtlas.LOCATION_BLOCKS).getTextureView();
        //$$ int atlasWidth = atlasView.getWidth(0);
        //$$ int atlasHeight = atlasView.getHeight(0);
//$$
        //$$ for (ChunkEntry chunk : chunks) {
//#elseif MC >= 260102 && MC < 260300
        //$$ GpuTextureView blockAtlas =
                //$$ Minecraft.getInstance()
                        //$$ .getTextureManager()
                        //$$ .getTexture(TextureAtlas.LOCATION_BLOCKS)
                        //$$ .getTextureView();
        //$$ int atlasWidth = blockAtlas.getWidth(0);
        //$$ int atlasHeight = blockAtlas.getHeight(0);
//#elseif MC >= 260300
            //$$ drawsPerLayer.put(chunkSectionLayer, new ArrayList<>());
        //$$ }
//$$
        //$$ List<DynamicGpuData.ChunkSectionInfo> chunkSectionInfos = new ArrayList<>();
//#endif
//#if MC >= 260102
//$$
        //$$ while (chunkIterator.hasNext()) {
            //$$ ChunkEntry chunk = chunkIterator.next();
//#endif
//#if MC >= 12111
            //$$ if (!chunk.future.isDone()) {
                //$$ continue;
            //$$ }
            //$$ BuiltChunk built = chunk.future.join();
            //$$ if (built == null) {
                //$$ continue;
            //$$ }
            //$$ VertexSorting vertexSorter =
                    //$$ VertexSorting.byDistance(
//#endif
//#if MC == 12111
                            //$$ pos.x - chunk.pos.getMinBlockX(),
//#elseif MC >= 260102
                            //$$ pos.x - chunk.pos().getMinBlockX(),
//#endif
//#if MC >= 12111
                            //$$ pos.y,
//#endif
//#if MC == 12111
                            //$$ pos.z - chunk.pos.getMinBlockZ());
//$$
            //$$ int infoIndex = -1;
            //$$ for (ChunkSectionLayer layer : BLOCK_RENDER_LAYER_ORDER) {
//#elseif MC >= 260102
                            //$$ pos.z - chunk.pos().getMinBlockZ());
//#endif
//#if MC >= 260102 && MC < 260400
            //$$ int uniformIndex = -1;
//#elseif MC == 260400
//$$
            //$$ built.uploadAll(vertexSorter);
            //$$ if (updated) {
                //$$ built.resortTransparent(vertexSorter);
            //$$ }
//#endif
//#if MC >= 260102
//$$
            //$$ for (ChunkSectionLayer layer : ChunkSectionLayer.values()) {
//#endif
//#if MC >= 12111 && MC < 260400
                //$$ built.uploadBuffer(layer, vertexSorter);
                //$$ if (updated) {
                    //$$ built.resortTransparent(layer, vertexSorter);
                //$$ }
//#endif
//#if MC == 12111
                //$$ SectionBuffers buffers = built.buffers.get(layer);
                //$$ if (buffers != null) {
                    //$$ if (infoIndex == -1) {
                        //$$ infoIndex = chunkSectionInfos.size();
                        //$$ chunkSectionInfos.add(
                                //$$ new DynamicUniforms.ChunkSectionInfo(
                                        //$$ new Matrix4f(RenderSystem.getModelViewMatrix()),
                                        //$$ chunk.pos.getMinBlockX(),
//#elseif MC >= 260102 && MC < 260400
                //$$ SectionBuffers sectionBuffers = built.buffers.get(layer);
                //$$ if (sectionBuffers == null) {
                    //$$ continue;
                //$$ }
                //$$ if (uniformIndex == -1) {
                    //$$ uniformIndex = chunkSectionInfos.size();
//#endif
//#if MC == 260200
                    //$$ Matrix4f modelView = new Matrix4f(RenderSystem.getModelViewMatrixCopy());
//#elseif MC == 260400
                //$$ List<SectionLayerKey> sectionKeys =
                        //$$ built.buffers.keySet().stream()
                                //$$ .filter(key -> key.layer() == layer)
                                //$$ .sorted(Comparator.comparingInt(SectionLayerKey::sectionY))
                                //$$ .toList();
                //$$ for (SectionLayerKey sectionKey : sectionKeys) {
                    //$$ SectionBuffers sectionBuffers = built.buffers.get(sectionKey);
                    //$$ if (sectionBuffers == null) {
                        //$$ continue;
                    //$$ }
                    //$$ // 26.4 地形顶点缓冲为「压缩面数据 + 烘培面数据」两段式：
                    //$$ // 烘培面区起始于 faceCount * vertexBufferFaceSize 字节处，
                    //$$ // ChunkSectionInfo 的偏移单位是 16 字节（RGBA32_UINT texel）。
                    //$$ int uniformIndex = chunkSectionInfos.size();
                    //$$ int faceCount = sectionBuffers.indexCount() / 6;
                    //$$ int bakedFaceStartIndex =
                            //$$ (int) ((long) faceCount * layer.vertexBufferFaceSize() / 16L);
//#endif
//#if MC >= 260102
                    //$$ chunkSectionInfos.add(
//#endif
//#if MC >= 260102 && MC < 260300
                            //$$ new DynamicUniforms.ChunkSectionInfo(
//#endif
//#if MC == 260102
                                    //$$ new Matrix4f(RenderSystem.getModelViewMatrix()),
//#elseif MC == 260200
                                    //$$ modelView,
//#elseif MC >= 260300
                            //$$ new DynamicGpuData.ChunkSectionInfo(
//#endif
//#if MC >= 260102
                                    //$$ chunk.pos().getMinBlockX(),
//#endif
//#if MC >= 260102 && MC < 260400
                                    //$$ 0,
//#elseif MC == 260400
                                    //$$ sectionKey.sectionY() << 4,
//#endif
//#if MC >= 260102
                                    //$$ chunk.pos().getMinBlockZ(),
//#endif
//#if MC == 260102 || MC == 260200 || MC == 260400
                                    //$$ 1.0F,
//#endif
//#if MC >= 260102 && MC < 260300
                                    //$$ atlasWidth,
                                    //$$ atlasHeight));
//#elseif MC == 260300
                                    //$$ 1.0F));
//#endif
//#if MC >= 260102 && MC < 260400
                //$$ }
//$$
                //$$ GpuBuffer indexBuffer;
//#endif
//#if MC == 260102
                //$$ VertexFormat.IndexType indexType;
//#elseif MC >= 260200 && MC < 260400
                //$$ IndexType indexType;
//#endif
//#if MC >= 260102 && MC < 260400
                //$$ if (sectionBuffers.indexBuffer() == null) {
                    //$$ if (sectionBuffers.indexCount() > maxIndices) {
                        //$$ maxIndices = sectionBuffers.indexCount();
                    //$$ }
                    //$$ indexBuffer = null;
                    //$$ indexType = null;
                //$$ } else {
                    //$$ indexBuffer = sectionBuffers.indexBuffer();
                    //$$ indexType = sectionBuffers.indexType();
                //$$ }
//$$
                //$$ int finalUniformIndex = uniformIndex;
//#endif
//#if MC >= 260102 && MC < 260300
                //$$ enumMap.get(layer)
                        //$$ .computeIfAbsent(0, ignored -> new ArrayList<>())
//#elseif MC == 260300
                //$$ drawsPerLayer
                        //$$ .get(layer)
//#endif
//#if MC >= 260102 && MC < 260400
                        //$$ .add(
//#endif
//#if MC == 260102 || MC == 260300
                                //$$ new RenderPass.Draw<>(
//#elseif MC == 260200
                                //$$ new RenderPass.Draw<GpuBufferSlice[]>(
//#endif
//#if MC >= 12111 && MC < 260400
                                        //$$ 0,
//#endif
//#if MC == 12111
                                        //$$ chunk.pos.getMinBlockZ(),
                                        //$$ 1.0F,
                                        //$$ atlasWidth,
                                        //$$ atlasHeight));
                    //$$ }
//$$
                    //$$ GpuBuffer gpuBuffer;
                    //$$ VertexFormat.IndexType indexType;
                    //$$ if (buffers.getIndexBuffer() == null) {
                        //$$ maxIndicesRequired = Math.max(maxIndicesRequired, buffers.getIndexCount());
                        //$$ gpuBuffer = null;
//#elseif MC == 260400
                                    //$$ 0,
                                    //$$ bakedFaceStartIndex));
//$$
                    //$$ GpuBuffer indexBuffer;
                    //$$ IndexType indexType;
                    //$$ if (sectionBuffers.indexBuffer() == null) {
                        //$$ if (sectionBuffers.indexCount() > maxIndices) {
                            //$$ maxIndices = sectionBuffers.indexCount();
                        //$$ }
                        //$$ indexBuffer = null;
//#endif
//#if MC == 12111 || MC == 260400
                        //$$ indexType = null;
                    //$$ } else {
//#endif
//#if MC == 12111
                        //$$ gpuBuffer = buffers.getIndexBuffer();
                        //$$ indexType = buffers.getIndexType();
                    //$$ }
//$$
                    //$$ int finalInfoIndex = infoIndex;
//#elseif MC == 260400
                        //$$ indexBuffer = sectionBuffers.indexBuffer();
                        //$$ indexType = sectionBuffers.indexType();
                    //$$ }
//$$
                    //$$ int finalUniformIndex = uniformIndex;
//#endif
//#if MC == 12111 || MC == 260400
                    //$$ drawsPerLayer
                            //$$ .get(layer)
                            //$$ .add(
//#endif
//#if MC == 12111
                                    //$$ new RenderPass.Draw<>(
                                            //$$ 0,
                                            //$$ buffers.getVertexBuffer(),
                                            //$$ gpuBuffer,
//#elseif MC == 260400
                                    //$$ new ChunkSectionsToRender.DrawSeparateDrawGroup(
                                            //$$ sectionBuffers.vertexBuffer().slice(),
                                            //$$ indexBuffer == null ? null : indexBuffer.slice(),
//#endif
//#if MC == 12111 || MC == 260400
                                            //$$ indexType,
//#endif
//#if MC == 12111
                                            //$$ 0,
                                            //$$ buffers.getIndexCount(),
                                            //$$ (gpuBufferSlices, uniformUploader) ->
                                                    //$$ uniformUploader.upload(
                                                            //$$ "ChunkSection",
                                                            //$$ gpuBufferSlices[finalInfoIndex])));
                //$$ }
            //$$ }
        //$$ }
//$$
        //$$ GpuBufferSlice[] chunkSections =
//#elseif MC >= 260102 && MC < 260400
                                        //$$ sectionBuffers.vertexBuffer(),
                                        //$$ indexBuffer,
                                        //$$ indexType,
                                        //$$ 0,
                                        //$$ sectionBuffers.indexCount(),
                                        //$$ 0,
                                        //$$ (gpuBufferSlices, uniformUploader) ->
//#endif
//#if MC >= 260102 && MC < 260300
                                                //$$ uniformUploader.upload(
//#elseif MC == 260300
                                                //$$ uniformUploader.setUniform(
//#endif
//#if MC >= 260102 && MC < 260400
                                                        //$$ "ChunkSection",
                                                        //$$ gpuBufferSlices[finalUniformIndex])));
//#elseif MC == 260400
                                            //$$ List.of(
                                                    //$$ new RenderPass.Draw<GpuBufferSlice[]>(
                                                            //$$ 0,
                                                            //$$ sectionBuffers.indexCount(),
                                                            //$$ 0,
                                                            //$$ (gpuBufferSlices, uniformUploader) ->
                                                                    //$$ uniformUploader.setUniform(
                                                                            //$$ "ChunkSection",
                                                                            //$$ gpuBufferSlices[
                                                                                    //$$ finalUniformIndex])))));
                //$$ }
//#endif
//#if MC >= 260102
            //$$ }
        //$$ }
//$$
//#endif
//#if MC >= 260300
        //$$ // Translucent chunks are sorted back to front, so the furthest one has to be drawn first
        //$$ drawsPerLayer.computeIfPresent(
                //$$ ChunkSectionLayer.TRANSLUCENT, (layer, draws) -> draws.reversed());
//$$
        //$$ GpuBufferSlice terrainTransform =
                //$$ RenderSystem.getDynamicUniforms()
                        //$$ .writeTerrainTransform(
                                //$$ RenderSystem.getModelViewMatrixCopy(),
                                //$$ blockAtlas.getWidth(0),
                                //$$ blockAtlas.getHeight(0));
//#endif
//#if MC >= 260102
        //$$ GpuBufferSlice[] gpuBufferSlices =
//#endif
//#if MC >= 12111
                //$$ RenderSystem.getDynamicUniforms()
                        //$$ .writeChunkSections(
//#endif
//#if MC == 12111
                                //$$ chunkSectionInfos.toArray(DynamicUniforms.ChunkSectionInfo[]::new));
        //$$ return new ChunkSectionsToRender(
                //$$ atlasView, drawsPerLayer, maxIndicesRequired, chunkSections);
    //$$ }
//$$
    //$$ /**
     //$$ * 提交一个渲染层组（原版 SectionRenderState.renderSection 会指向主帧缓冲，
     //$$ * 这里必须自写 pass 指向预览自己的帧缓冲）。
     //$$ */
//#elseif MC >= 260102 && MC < 260300
                                //$$ chunkSectionInfos.toArray(new DynamicUniforms.ChunkSectionInfo[0]));
        //$$ return new ChunkSectionsToRender(blockAtlas, enumMap, maxIndices, gpuBufferSlices);
//#elseif MC >= 260300
                                //$$ chunkSectionInfos.toArray(new DynamicGpuData.ChunkSectionInfo[0]));
        //$$ if (maxIndices != 0) {
            //$$ // ChunkSectionsToRender only reads the already-sized buffer, and the shared one is not
            //$$ // resized again between the level pass and the GUI pass, so grow it here
            //$$ RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS).getBuffer(maxIndices);
        //$$ }
        //$$ return new ChunkSectionsToRender.DrawSeparate(
                //$$ terrainTransform, drawsPerLayer, maxIndices, gpuBufferSlices);
//#endif
//#if MC >= 260102
    //$$ }
//$$
    //$$ public void renderBlocks() {
        //$$ if (target == null) {
            //$$ return;
        //$$ }
//#endif
//#if MC == 260102 || MC == 260300 || MC == 260400
        //$$ if (textureSampler == null) {
//#endif
//#if MC == 260400
            //$$ // maxLod = 0：禁用 mipmap。树叶等 cutout 贴图在低 mip 级别会因透明像素
            //$$ // 参与平均而整体变暗，预览镜头通常离方块很远，必须避免这种距离暗化。
//#endif
//#if MC == 260102 || MC == 260300 || MC == 260400
            //$$ textureSampler =
//#elseif MC == 260200
        //$$ if (dummyFog == null) {
            //$$ dummyFogBuffer =
//#endif
//#if MC >= 260102
                    //$$ RenderSystem.getDevice()
//#endif
//#if MC == 260102 || MC == 260300 || MC == 260400
                            //$$ .createSampler(
                                    //$$ AddressMode.CLAMP_TO_EDGE,
                                    //$$ AddressMode.CLAMP_TO_EDGE,
                                    //$$ FilterMode.LINEAR,
                                    //$$ FilterMode.LINEAR,
                                    //$$ 1,
//#endif
//#if MC == 260102 || MC == 260300
                                    //$$ OptionalDouble.empty());
//#elseif MC == 260200
                            //$$ .createBuffer(
                                    //$$ () -> "SchematicPreview dummy fog",
                                    //$$ GpuBuffer.USAGE_MAP_WRITE
                                            //$$ | GpuBuffer.USAGE_UNIFORM
                                            //$$ | GpuBuffer.USAGE_COPY_DST,
                                    //$$ FOG_UBO_SIZE);
            //$$ dummyFog = dummyFogBuffer.slice();
            //$$ try (MemoryStack stack = MemoryStack.stackPush()) {
                //$$ ByteBuffer data =
                        //$$ Std140Builder.onStack(stack, FOG_UBO_SIZE)
                                //$$ .putVec4(0, 0, 0, 0) // FogColor = transparent
                                //$$ .putFloat(999999.0f) // FogEnvironmentalStart
                                //$$ .putFloat(999999.0f) // FogEnvironmentalEnd
                                //$$ .putFloat(999999.0f) // FogRenderDistanceStart
                                //$$ .putFloat(999999.0f) // FogRenderDistanceEnd
                                //$$ .putFloat(999999.0f)
                                //$$ .putFloat(999999.0f)
                                //$$ .get();
                //$$ RenderSystem.getDevice().createCommandEncoder().writeToBuffer(dummyFog, data);
            //$$ }
//#endif
//#if MC >= 260102 && MC < 260300
        //$$ }
        //$$ ChunkSectionsToRender chunkSectionsToRender = prepareChunks();
        //$$ renderChunkSectionsLayer(chunkSectionsToRender, ChunkSectionLayerGroup.OPAQUE);
        //$$ renderChunkSectionsLayer(chunkSectionsToRender, ChunkSectionLayerGroup.TRANSLUCENT);
    //$$ }
//$$
//#endif
//#if MC == 260200
    //$$ @SuppressWarnings({"rawtypes", "unchecked"})
//#elseif MC == 260400
                                    //$$ OptionalDouble.of(0.0));
//#endif
//#if MC >= 260300
        //$$ }
        //$$ GpuTextureView blockAtlas =
                //$$ Minecraft.getInstance()
                        //$$ .getTextureManager()
                        //$$ .getTexture(TextureAtlas.LOCATION_BLOCKS)
//#endif
//#if MC == 260300
                        //$$ .getTextureView();
//#elseif MC == 260400
                        //$$ .textureView();
//#endif
//#if MC >= 260300
        //$$ ChunkSectionsToRender chunkSectionsToRender = prepareChunks(blockAtlas);
        //$$ renderChunkSectionsLayer(chunkSectionsToRender, blockAtlas, ChunkSectionLayerGroup.OPAQUE);
        //$$ renderChunkSectionsLayer(
                //$$ chunkSectionsToRender, blockAtlas, ChunkSectionLayerGroup.TRANSLUCENT);
    //$$ }
//$$
//#endif
//#if MC >= 12111
    //$$ private void renderChunkSectionsLayer(
//#endif
//#if MC == 12111
            //$$ ChunkSectionsToRender sections, ChunkSectionLayerGroup group) {
//#endif
//#if MC >= 12108 && MC < 260102
        RenderSystem.AutoStorageIndexBuffer shapeIndexBuffer =
//#elseif MC >= 260102 && MC < 260300
            //$$ ChunkSectionsToRender chunks, ChunkSectionLayerGroup group) {
//#endif
//#if MC == 260102
        //$$ RenderSystem.AutoStorageIndexBuffer autoStorageIndexBuffer =
//#endif
//#if MC >= 12108 && MC < 260200
                RenderSystem.getSequentialBuffer(VertexFormat.Mode.QUADS);
//#endif
//#if MC >= 12108 && MC < 12111
        GpuBuffer gpuBuffer =
                maxIndicesRequired == 0 ? null : shapeIndexBuffer.getBuffer(maxIndicesRequired);
        VertexFormat.IndexType indexType = maxIndicesRequired == 0 ? null : shapeIndexBuffer.type();

        GpuBufferSlice[] dynamicTransformsGpuBuffers =
                RenderSystem.getDynamicUniforms()
                        .writeTransforms(
                                dynamicTransforms.toArray(DynamicUniforms.Transform[]::new));
//#elseif MC == 12111
        //$$ GpuBuffer indexBuffer =
                //$$ sections.maxIndicesRequired() == 0
//#elseif MC == 260200
        //$$ var autoStorageIndexBuffer = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
//#endif
//#if MC >= 260102 && MC < 260300
        //$$ GpuBuffer sharedIndexBuffer =
                //$$ chunks.maxIndicesRequired() == 0
//#endif
//#if MC >= 12111 && MC < 260300
                        //$$ ? null
//#endif
//#if MC == 12111
                        //$$ : shapeIndexBuffer.getBuffer(sections.maxIndicesRequired());
        //$$ VertexFormat.IndexType indexType =
                //$$ sections.maxIndicesRequired() == 0 ? null : shapeIndexBuffer.type();
//#elseif MC >= 260102 && MC < 260300
                        //$$ : autoStorageIndexBuffer.getBuffer(chunks.maxIndicesRequired());
//#endif
//#if MC == 260102
        //$$ VertexFormat.IndexType sharedIndexType =
//#elseif MC == 260200
        //$$ IndexType sharedIndexType =
//#endif
//#if MC >= 260102 && MC < 260300
                //$$ chunks.maxIndicesRequired() == 0 ? null : autoStorageIndexBuffer.type();
        //$$ Minecraft minecraft = Minecraft.getInstance();
//#endif
//#if MC == 260102
        //$$ GpuSampler blockSampler = textureSampler;
//#elseif MC == 260200
        //$$ GpuSampler blockSampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
//#endif
//#if MC >= 12108 && MC < 260300

//#elseif MC >= 260300
            //$$ ChunkSectionsToRender chunks, GpuTextureView blockAtlas, ChunkSectionLayerGroup group) {
//#endif
//#if MC >= 12108
        try (RenderPass renderPass =
                RenderSystem.getDevice()
                        .createCommandEncoder()
                        .createRenderPass(
//#endif
//#if MC >= 12108 && MC < 12111
                                () -> "SchematicPreview",
//#elseif MC >= 12111
                                //$$ () -> "SchematicPreview " + group.label(),
//#endif
//#if MC == 260400
                                //$$ RenderPassLayouts.COLOR_DEPTH,
//#endif
//#if MC >= 12108
                                target.getColorTextureView(),
//#endif
//#if MC >= 12108 && MC < 260200
                                OptionalInt.empty(),
//#elseif MC >= 260200 && MC < 260400
                                //$$ Optional.empty(),
//#endif
//#if MC >= 12108 && MC < 260400
                                target.getDepthTextureView(),
                                OptionalDouble.empty())) {
//#elseif MC == 260400
                                //$$ new GpuTextureView[] {
                                    //$$ target.hasDepth() ? target.getDepthTextureView() : null
                                //$$ })) {
//#endif
//#if MC >= 12108
            RenderSystem.bindDefaultUniforms(renderPass);
//#endif
//#if MC >= 12108 && MC < 12111
            renderPass.bindSampler(
//#elseif MC == 12111
            //$$ renderPass.bindTexture(
//#endif
//#if MC >= 12108 && MC < 260102
                    "Sampler2",
//#endif
//#if MC >= 12108 && MC < 12111
                    Minecraft.getInstance().gameRenderer.lightTexture().getTextureView());

            for (ChunkSectionLayer layer : BLOCK_RENDER_LAYER_ORDER) {
                List<RenderPass.Draw<GpuBufferSlice[]>> draws = drawsPerLayer.get(layer);
//#elseif MC == 12111
                    //$$ mc.gameRenderer.lightTexture().getTextureView(),
                    //$$ RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
//#elseif MC == 260200
            //$$ renderPass.bindTexture("Sampler0", chunks.textureView(), blockSampler);
//#endif
//#if MC >= 260102 && MC < 260300
            //$$ renderPass.bindTexture("Sampler2", minecraft.gameRenderer.lightmap(), blockSampler);
//#endif
//#if MC >= 12111 && MC < 260300
//$$
            //$$ for (ChunkSectionLayer layer : group.layers()) {
//#endif
//#if MC == 12111
                //$$ List<RenderPass.Draw<GpuBufferSlice[]>> draws = sections.drawsPerLayer().get(layer);
//#endif
//#if MC >= 12108 && MC < 260102
                if (!draws.isEmpty()) {
                    if (layer == ChunkSectionLayer.TRANSLUCENT) {
                        draws = draws.reversed();
                    }

                    renderPass.setPipeline(layer.pipeline());
//#endif
//#if MC >= 12108 && MC < 12111
                    renderPass.bindSampler("Sampler0", layer.textureView());
//#elseif MC == 12111
                    //$$ renderPass.bindTexture(
                            //$$ "Sampler0",
                            //$$ sections.textureView(),
                            //$$ RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
//#elseif MC >= 260102 && MC < 260300
                //$$ Int2ObjectOpenHashMap<List<RenderPass.Draw<GpuBufferSlice[]>>> drawGroups =
                        //$$ chunks.drawGroupsPerLayer().get(layer);
                //$$ if (drawGroups == null) {
                    //$$ continue;
                //$$ }
                //$$ renderPass.setPipeline(layer.pipeline());
//#endif
//#if MC == 260102
                //$$ renderPass.bindTexture("Sampler0", chunks.textureView(), blockSampler);
//#endif
//#if MC >= 260102 && MC < 260300
                //$$ for (List<RenderPass.Draw<GpuBufferSlice[]>> draws : drawGroups.values()) {
                    //$$ if (draws.isEmpty()) {
                        //$$ continue;
                    //$$ }
                    //$$ List<RenderPass.Draw<GpuBufferSlice[]>> drawList =
                            //$$ layer == ChunkSectionLayer.TRANSLUCENT ? draws.reversed() : draws;
//#endif
//#if MC >= 12108 && MC < 260300
                    renderPass.drawMultipleIndexed(
//#endif
//#if MC >= 12108 && MC < 260102
                            draws,
//#endif
//#if MC >= 12108 && MC < 12111
                            gpuBuffer,
//#elseif MC == 12111
                            //$$ indexBuffer,
//#endif
//#if MC >= 12108 && MC < 260102
                            indexType,
//#endif
//#if MC >= 12108 && MC < 12111
                            List.of("DynamicTransforms"),
                            dynamicTransformsGpuBuffers);
                }
            }
        }
//#elseif MC >= 260102 && MC < 260300
                            //$$ drawList,
                            //$$ sharedIndexBuffer,
                            //$$ sharedIndexType,
//#endif
//#if MC >= 12111 && MC < 260300
                            //$$ List.of("ChunkSection"),
//#endif
//#if MC == 12111
                            //$$ sections.chunkSectionInfos());
                //$$ }
            //$$ }
        //$$ }
    //$$ }
//$$
    //$$ public void renderBlocks() {
        //$$ ChunkSectionsToRender sections = prepareChunks();
        //$$ renderChunkSectionsLayer(sections, ChunkSectionLayerGroup.OPAQUE);
        //$$ renderChunkSectionsLayer(sections, ChunkSectionLayerGroup.TRANSLUCENT);
        //$$ renderChunkSectionsLayer(sections, ChunkSectionLayerGroup.TRIPWIRE);
//#elseif MC >= 260102 && MC < 260300
                            //$$ chunks.chunkSectionInfos());
                //$$ }
            //$$ }
//#elseif MC == 260300
            //$$ chunks.renderGroup(group, renderPass, textureSampler, blockAtlas, false);
//#elseif MC == 260400
            //$$ chunks.renderGroup(group, renderPass, textureSampler, blockAtlas, null, false, false);
//#endif
//#if MC >= 260102
        //$$ }
//#endif
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
//#if MC >= 12108
    public void renderBlockEntities(PoseStack stack, float tickDelta) {
//#else
    //$$ public void renderBlockEntities(
            //$$ PoseStack stack, MultiBufferSource.BufferSource vertexConsumers, float tickDelta) {
//#endif
//#if MC < 260300
        if (getBuiltChunksCount() != chunks.size()) {
            return;
        }
//#endif
//#if MC == 12108 || MC == 12110 || MC == 260102
        customVertexConsumerProvider.setFramebuffer(target);
//#elseif MC < 12101
        //$$ target.bindWrite(true);
//#elseif MC >= 12101 && MC < 12108
        //$$ CustomVertexConsumerProvider customVertexConsumers =
                //$$ new CustomVertexConsumerProvider(vertexConsumers, target);
//#endif
//#if MC == 12108
        //$$ Vec3 cameraPos = new Vec3(pos);
//#elseif MC >= 260300
        //$$ if (target == null || getBuiltChunksCount() != chunks.size()) {
            //$$ return;
        //$$ }
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
        world.getBlockEntities()
                .forEach(
                        (pos, blockEntitySupplier) -> {
                            BlockEntity blockEntity = blockEntitySupplier.get();
                            if (blockEntity != null) {
                                BlockEntityRenderer renderer =
//#endif
//#if MC == 12110 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
                                        blockEntityRenderManager.getRenderer(blockEntity);
//#elseif MC < 12110
                                        //$$ blockEntityRenderDispatcher.getRenderer(blockEntity);
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
                                if (renderer != null) {
//#endif
//#if MC == 12110 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
                                    BlockEntityRenderState renderState =
                                            renderer.createRenderState();
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
                                    stack.pushPose();
                                    stack.translate(
//#endif
//#if MC >= 11904 && MC < 12111
                                            pos.getX() - lastPos.x,
                                            pos.getY() - lastPos.y,
                                            pos.getZ() - lastPos.z);
//#elseif MC == 11701
                                            //$$ pos.getX() - lastPos.x(),
                                            //$$ pos.getY() - lastPos.y(),
                                            //$$ pos.getZ() - lastPos.z());
//#elseif MC >= 260102
                                            //$$ pos.getX() - this.pos.x,
                                            //$$ pos.getY() - this.pos.y,
                                            //$$ pos.getZ() - this.pos.z);
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
                                    try {
//#endif
//#if MC == 12110 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
                                        renderer.extractRenderState(
//#elseif MC < 12110
                                        //$$ renderer.render(
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
                                                blockEntity,
//#endif
//#if MC == 12110 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
                                                renderState,
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
                                                tickDelta,
//#endif
//#if MC == 12110 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
                                                cameraRenderState.pos,
                                                null);
//#endif
//#if MC == 12110 || MC == 260102 || MC == 260300 || MC == 260400
                                        renderer.submit(
                                                renderState,
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260102 || MC == 260300 || MC == 260400
                                                stack,
//#endif
//#if MC < 12101
                                                //$$ vertexConsumers,
//#elseif MC >= 12101 && MC < 12108
                                                //$$ customVertexConsumers,
//#elseif MC == 12108
                                                //$$ customVertexConsumerProvider,
//#endif
//#if MC < 12110
                                                //$$ LightTexture.FULL_BRIGHT,
//#endif
//#if MC == 12110 || MC == 260102
                                                orderedRenderCommandQueue,
//#elseif MC < 12108
                                                //$$ OverlayTexture.NO_OVERLAY);
//#elseif MC == 12108
                                                //$$ OverlayTexture.NO_OVERLAY,
                                                //$$ cameraPos);
//#elseif MC >= 260300
                                                //$$ submitNodeStorage,
//#endif
//#if MC == 12110 || MC == 260102 || MC == 260300 || MC == 260400
                                                cameraRenderState);
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
                                    } catch (Exception e) {
                                        LitematListMod.LOGGER.debug(
                                                "Exception while rendering preview block entity",
                                                e);
                                    }
                                    stack.popPose();
                                }
                            }
                        });
//#endif
//#if MC == 12110 || MC == 260102
        renderDispatcher.renderAllFeatures();
//#elseif MC < 12101
        //$$ vertexConsumers.endBatch();
//#elseif MC >= 12101 && MC < 12108
        //$$ customVertexConsumers.endBatch();
//#endif
//#if MC == 12108 || MC == 12110 || MC == 260102
        customVertexConsumerProvider.endBatch();
//#elseif MC == 12111
        //$$ // 方块实体走原版实体顶点缓冲管线：用 outputColorTextureOverride 把所有即时绘制重定向到预览帧缓冲
        //$$ GpuTextureView previousColor = RenderSystem.outputColorTextureOverride;
        //$$ GpuTextureView previousDepth = RenderSystem.outputDepthTextureOverride;
        //$$ RenderSystem.outputColorTextureOverride = target.getColorTextureView();
        //$$ RenderSystem.outputDepthTextureOverride = target.getDepthTextureView();
        //$$ try {
            //$$ world.getBlockEntities()
                    //$$ .forEach(
                            //$$ (pos, blockEntitySupplier) -> {
                                //$$ BlockEntity blockEntity = blockEntitySupplier.get();
                                //$$ if (blockEntity != null) {
                                    //$$ BlockEntityRenderer renderer =
                                            //$$ blockEntityRenderManager.getRenderer(blockEntity);
                                    //$$ if (renderer != null) {
                                        //$$ BlockEntityRenderState renderState =
                                                //$$ renderer.createRenderState();
                                        //$$ stack.pushPose();
                                        //$$ stack.translate(
                                                //$$ pos.getX() - lastPos.x,
                                                //$$ pos.getY() - lastPos.y,
                                                //$$ pos.getZ() - lastPos.z);
                                        //$$ try {
                                            //$$ renderer.extractRenderState(
                                                    //$$ blockEntity,
                                                    //$$ renderState,
                                                    //$$ tickDelta,
                                                    //$$ cameraRenderState.pos,
                                                    //$$ null);
                                            //$$ renderer.submit(
                                                    //$$ renderState,
                                                    //$$ stack,
                                                    //$$ orderedRenderCommandQueue,
                                                    //$$ cameraRenderState);
                                        //$$ } catch (Exception e) {
                                            //$$ LitematListMod.LOGGER.debug(
                                                    //$$ "Exception while rendering preview block entity",
                                                    //$$ e);
                                        //$$ }
                                        //$$ stack.popPose();
                                    //$$ }
                                //$$ }
                            //$$ });
            //$$ renderDispatcher.renderAllFeatures();
            //$$ immediate.endBatch();
        //$$ } finally {
            //$$ RenderSystem.outputColorTextureOverride = previousColor;
            //$$ RenderSystem.outputDepthTextureOverride = previousDepth;
//#elseif MC >= 260300
        //$$ try (FeatureRenderDispatcher.PreparedFrame frame =
                        //$$ renderDispatcher.prepareFrame(submitNodeStorage);
                //$$ RenderPass renderPass =
                        //$$ RenderSystem.getDevice()
                                //$$ .createCommandEncoder()
                                //$$ .createRenderPass(
                                        //$$ () -> "SchematicPreview block entities",
//#endif
//#if MC == 260400
                                        //$$ RenderPassLayouts.COLOR_DEPTH,
//#endif
//#if MC >= 260300
                                        //$$ target.getColorTextureView(),
//#endif
//#if MC == 260300
                                        //$$ Optional.empty(),
                                        //$$ target.getDepthTextureView(),
                                        //$$ OptionalDouble.empty())) {
//#elseif MC == 260400
                                        //$$ new GpuTextureView[] {
                                            //$$ target.hasDepth() ? target.getDepthTextureView() : null
                                        //$$ })) {
//#endif
//#if MC >= 260300
            //$$ RenderSystem.bindDefaultUniforms(renderPass);
            //$$ FeatureRenderDispatcher.renderAllFeatures(renderPass, frame);
//#endif
//#if MC == 12111 || MC == 260300 || MC == 260400
        //$$ }
//#endif
    }

    public int getBuiltChunksCount() {
        return (int)
                chunks.stream().map(ChunkEntry::future).filter(CompletableFuture::isDone).count();
    }

//#if MC == 260200
    //$$ public GpuBufferSlice getDummyFog() {
        //$$ return dummyFog;
    //$$ }
//$$
//#endif
    public boolean isBuildingTerrain() {
        return !chunks.isEmpty()
                && chunks.stream().map(ChunkEntry::future).noneMatch(CompletableFuture::isDone);
//#if MC < 12108
    //$$ }
//$$
    //$$ public boolean isBuildDone() {
        //$$ return chunks.stream().map(ChunkEntry::future).allMatch(CompletableFuture::isDone);
//#endif
    }

    @Override
    public void close() {
        canceled = true;
        chunks.stream()
                .map(ChunkEntry::future)
                .map(CompletableFuture::join)
                .filter(Objects::nonNull)
                .forEach(BuiltChunk::close);
        canceled = false;
        chunks.clear();
//#if MC < 260102
        lastPos.set(Float.MIN_VALUE, Float.MIN_VALUE, Float.MIN_VALUE);
//#endif
        pos.set(Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE);
//#if MC < 260102
        lastChunkPos = new ChunkPos(Integer.MIN_VALUE, Integer.MIN_VALUE);
//#else
        //$$ chunkPos = new ChunkPos(Integer.MIN_VALUE, Integer.MIN_VALUE);
//#endif
//#if MC >= 12110 && MC < 260200
        renderDispatcher.close();
//#endif
//#if MC == 260102 || MC == 260300 || MC == 260400
        //$$ if (textureSampler != null) {
            //$$ textureSampler.close();
            //$$ textureSampler = null;
//#elseif MC == 260200
        //$$ if (dummyFogBuffer != null) {
            //$$ dummyFogBuffer.close();
            //$$ dummyFogBuffer = null;
            //$$ dummyFog = null;
//#endif
//#if MC >= 260102
        //$$ }
//#endif
    }

    private record ChunkEntry(ChunkPos pos, CompletableFuture<@Nullable BuiltChunk> future) {}

//#if MC >= 260102
    //$$ private record SectionBuffers(
//#endif
//#if MC == 260102
            //$$ GpuBuffer vertexBuffer,
            //$$ GpuBuffer indexBuffer,
            //$$ int indexCount,
            //$$ VertexFormat.IndexType indexType)
//#elseif MC >= 260200
            //$$ GpuBuffer vertexBuffer, GpuBuffer indexBuffer, int indexCount, IndexType indexType)
//#endif
//#if MC >= 260102
            //$$ implements AutoCloseable {
//$$
        //$$ @Override
        //$$ public void close() {
            //$$ vertexBuffer.close();
            //$$ if (indexBuffer != null) {
                //$$ indexBuffer.close();
            //$$ }
        //$$ }
    //$$ }
//$$
//#endif
//#if MC == 260400
    //$$ /** 颜色的感知亮度（0 ~ 255000），用于把逐顶点 AO 明暗拆回亮度通道 */
    //$$ private static int luminance(int argb) {
        //$$ int r = (argb >> 16) & 0xFF;
        //$$ int g = (argb >> 8) & 0xFF;
        //$$ int b = argb & 0xFF;
        //$$ return r * 299 + g * 587 + b * 114;
    //$$ }
//$$
    //$$ private record SectionLayerKey(int sectionY, ChunkSectionLayer layer) {}
//$$
//#endif
    private record BuiltChunk(
//#if MC < 12101
            //$$ Map<RenderType, PreviewBufferBuilder> builderCache,
//#elseif MC >= 12101 && MC < 12108
            //$$ Map<RenderType, BufferBuilder> builderCache,
            //$$ Map<RenderType, ByteBufferBuilder> allocatorCache,
            //$$ Map<RenderType, MeshData> builtBuffers,
            //$$ Map<RenderType, MeshData.SortState> sortStates,
//#endif
//#if MC >= 12108 && MC < 260400
            Map<ChunkSectionLayer, BufferBuilder> builderCache,
            Map<ChunkSectionLayer, ByteBufferBuilder> allocatorCache,
            Map<ChunkSectionLayer, MeshData> builtBuffers,
            Map<ChunkSectionLayer, MeshData.SortState> sortStates,
            Map<ChunkSectionLayer, SectionBuffers> buffers)
//#elseif MC < 12108
            //$$ Map<RenderType, VertexBuffer> buffers)
//#else
            //$$ Map<SectionLayerKey, SectionBufferBuilder> builderCache,
            //$$ Map<SectionLayerKey, ByteBufferBuilder> allocatorCache,
            //$$ Map<SectionLayerKey, MeshData> builtBuffers,
            //$$ Map<SectionLayerKey, MeshData.SortState> sortStates,
            //$$ Map<SectionLayerKey, SectionBuffers> buffers)
//#endif
            implements AutoCloseable {

        private BuiltChunk() {
//#if MC >= 12101
            this(
//#else
            //$$ this(new HashMap<>(), new HashMap<>());
//#endif
//#if MC >= 12101 && MC < 260400
                    new HashMap<>(),
                    new HashMap<>(),
//#elseif MC == 260400
                    //$$ new LinkedHashMap<>(),
                    //$$ new LinkedHashMap<>(),
//#endif
//#if MC >= 12101
                    new HashMap<>(),
                    new HashMap<>(),
                    new HashMap<>());
//#endif
        }

//#if MC < 12108
        //$$ private boolean uploadBufferIfNot(RenderType layer) {
            //$$ VertexBuffer buffer = buffers.get(layer);
            //$$ if (buffer != null) {
                //$$ return false;
            //$$ }
//#endif
//#if MC >= 12108 && MC < 260400
        private void uploadBuffer(ChunkSectionLayer layer, VertexSorting vertexSorter) {
//#elseif MC < 12101
            //$$ PreviewBufferBuilder builder = builderCache.get(layer);
//#endif
//#if MC >= 12108 && MC < 260102
            SectionBuffers buffers = this.buffers.get(layer);
            if (buffers != null) {
//#elseif MC >= 260102 && MC < 260400
            //$$ if (buffers.containsKey(layer)) {
//#endif
//#if MC >= 12108 && MC < 260400
                return;
            }
//#endif
//#if MC >= 12101 && MC < 260400
            BufferBuilder builder = builderCache.get(layer);
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 260102 || MC == 260200 || MC == 260300
            //$$ if (builder == null) {
//#endif
//#if MC < 12108
                //$$ return false;
            //$$ }
//#endif
//#if MC == 11701
            //$$ // 1.17.1：BufferBuilder.end() 后由 VertexBuffer.upload(BufferBuilder) 内部 popData 上传
//#elseif MC >= 11904 && MC < 12101
            //$$ if (layer == RenderType.translucent()) {
//#endif
//#if MC == 11904
                //$$ // MC 1.19.4 sorts translucent quads while the buffer is built, the sorter needs the
                //$$ // camera position at that point (relative to the chunk origin)
                //$$ builder.setQuadSortOrigin(8, 8, 8);
//#elseif MC == 12001
                //$$ builder.setQuadSorting(VertexSorting.byDistance(8, 8, 8));
//#endif
//#if MC >= 11904 && MC < 12101
            //$$ }
            //$$ BufferBuilder.RenderedBuffer built;
//#elseif MC >= 12101 && MC < 12108
            //$$ MeshData built;
//#endif
//#if MC < 12108
            //$$ try {
//#endif
//#if MC == 11701
                //$$ builder.end();
                //$$ buffer = new VertexBuffer();
                //$$ buffer.bind();
                //$$ buffer.upload(builder);
                //$$ VertexBuffer.unbind();
//#elseif MC >= 11904 && MC < 12101
                //$$ built = builder.endOrDiscardIfEmpty();
//#elseif MC >= 12101 && MC < 12108
                //$$ built = builder.build();
//#endif
//#if MC >= 12108 && MC < 260102
            if (builder == null || !builder.building) {
//#elseif MC < 12108
            //$$ } catch (Exception e) {
                //$$ return false;
            //$$ }
//#endif
//#if MC >= 12108 && MC < 260400
                return;
            }
            MeshData built = builder.build();
//#endif
//#if MC >= 11904 && MC < 260400
            if (built == null) {
//#endif
//#if MC >= 11904 && MC < 12108
                //$$ return false;
            //$$ }
//#endif
//#if MC >= 12108 && MC < 260400
                return;
            }
//#elseif MC == 11904
            //$$ // MC 1.19.4 has no VertexBuffer.Usage, static usage is implied
            //$$ buffer = new VertexBuffer();
//#endif
//#if MC >= 12101 && MC < 260400
            builtBuffers.put(layer, built);
//#endif
//#if MC >= 12108 && MC < 260400
            if (layer == ChunkSectionLayer.TRANSLUCENT) {
//#elseif MC >= 12101 && MC < 12108
            //$$ if (layer == RenderType.translucent()) {
//#endif
//#if MC >= 12101 && MC < 260400
                MeshData.SortState sortState =
//#endif
//#if MC >= 12108 && MC < 260400
                        built.sortQuads(allocatorCache.get(layer), vertexSorter);
//#elseif MC >= 12101 && MC < 12108
                        //$$ built.sortQuads(
                                //$$ allocatorCache.get(layer), VertexSorting.DISTANCE_TO_ORIGIN);
//#endif
//#if MC >= 12101 && MC < 260400
                if (sortState != null) {
                    sortStates.put(layer, sortState);
                }
            }
//#endif
//#if MC >= 12001 && MC < 12104
            //$$ buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
//#elseif MC == 12104
            //$$ buffer = new VertexBuffer(BufferUsage.STATIC_WRITE);
//#endif
//#if MC >= 11904 && MC < 12108
            //$$ buffer.bind();
            //$$ buffer.upload(built);
//#endif
//#if MC >= 11904 && MC < 12101
            //$$ VertexBuffer.unbind();
//#endif
//#if MC < 12108
            //$$ buffers.put(layer, buffer);
            //$$ return true;
        //$$ }
//$$
//#endif
//#if MC >= 12108 && MC < 260400
            GpuBuffer vertexBuffer =
                    RenderSystem.getDevice()
                            .createBuffer(
                                    () -> "SchematicPreview vertex buffer",
                                    GpuBuffer.USAGE_VERTEX | GpuBuffer.USAGE_COPY_DST,
                                    built.vertexBuffer());
            GpuBuffer indexBuffer =
                    built.indexBuffer() != null
                            ? RenderSystem.getDevice()
                                    .createBuffer(
                                            () -> "SchematicPreview index buffer",
                                            GpuBuffer.USAGE_INDEX | GpuBuffer.USAGE_COPY_DST,
                                            built.indexBuffer())
                            : null;
//#elseif MC < 12101
        //$$ private PreviewBufferBuilder getBuilderByLayer(RenderType layer) {
//#elseif MC >= 12101 && MC < 12108
        //$$ private void resortTransparent(RenderType layer, VertexSorting vertexSorter) {
            //$$ MeshData.SortState sortState = sortStates().get(layer);
//#endif
//#if MC >= 12108 && MC < 260102
            buffers =
//#elseif MC >= 260102 && MC < 260400
            //$$ buffers.put(
                    //$$ layer,
//#endif
//#if MC >= 12108 && MC < 260400
                    new SectionBuffers(
                            vertexBuffer,
                            indexBuffer,
                            built.drawState().indexCount(),
//#endif
//#if MC >= 12108 && MC < 260102
                            built.drawState().indexType());
            this.buffers.put(layer, buffers);
//#elseif MC >= 260102 && MC < 260400
                            //$$ built.drawState().indexType()));
//#endif
//#if MC >= 12108 && MC < 260400
        }

        private void resortTransparent(ChunkSectionLayer layer, VertexSorting vertexSorter) {
            MeshData.SortState sortState = sortStates.get(layer);
//#endif
//#if MC >= 12101 && MC < 260102
            if (sortState != null) {
//#endif
//#if MC >= 12101 && MC < 12108
                //$$ VertexBuffer buffer = buffers().get(layer);
                //$$ if (buffer != null) {
                    //$$ ByteBufferBuilder allocator = getAllocatorByLayer(layer);
                    //$$ ByteBufferBuilder.Result result =
                            //$$ sortState.buildSortedIndexBuffer(allocator, vertexSorter);
//#elseif MC == 260400
        //$$ private void uploadAll(VertexSorting vertexSorter) {
            //$$ for (Map.Entry<SectionLayerKey, SectionBufferBuilder> entry : builderCache.entrySet()) {
                //$$ SectionLayerKey key = entry.getKey();
                //$$ if (buffers.containsKey(key)) {
                    //$$ continue;
                //$$ }
                //$$ MeshData built = entry.getValue().build();
                //$$ if (built == null) {
                    //$$ continue;
                //$$ }
                //$$ builtBuffers.put(key, built);
                //$$ if (key.layer() == ChunkSectionLayer.TRANSLUCENT) {
                    //$$ MeshData.SortState sortState =
                            //$$ built.sortQuads(allocatorCache.get(key), vertexSorter, key.layer());
                    //$$ if (sortState != null) {
                        //$$ sortStates.put(key, sortState);
                    //$$ }
                //$$ }
                //$$ // 26.4 地形顶点数据通过 TEXEL_BUFFER 绑定（ChunkSectionsToRender 视其为纹理），
                //$$ // 必须使用 UNIFORM_TEXEL_BUFFER 用途，否则无法绑定/采样。
                //$$ GpuBuffer vertexBuffer =
                        //$$ RenderSystem.getDevice()
                                //$$ .createBuffer(
                                        //$$ () -> "SchematicPreview vertex buffer",
                                        //$$ GpuBuffer.USAGE_UNIFORM_TEXEL_BUFFER
                                                //$$ | GpuBuffer.USAGE_COPY_DST,
                                        //$$ built.vertexBuffer());
                //$$ GpuBuffer indexBuffer =
                        //$$ built.indexBuffer() != null
                                //$$ ? RenderSystem.getDevice()
                                        //$$ .createBuffer(
                                                //$$ () -> "SchematicPreview index buffer",
                                                //$$ GpuBuffer.USAGE_INDEX | GpuBuffer.USAGE_COPY_DST,
                                                //$$ built.indexBuffer())
                                //$$ : null;
                //$$ buffers.put(
                        //$$ key,
                        //$$ new SectionBuffers(
                                //$$ vertexBuffer,
                                //$$ indexBuffer,
                                //$$ built.drawState().indexCount(),
                                //$$ built.drawState().indexType()));
            //$$ }
        //$$ }
//$$
        //$$ private void resortTransparent(VertexSorting vertexSorter) {
            //$$ for (Map.Entry<SectionLayerKey, MeshData.SortState> entry : sortStates.entrySet()) {
                //$$ SectionBuffers sectionBuffers = buffers.get(entry.getKey());
                //$$ if (sectionBuffers == null
                        //$$ || sectionBuffers.indexBuffer() == null
                        //$$ || sectionBuffers.indexBuffer().isClosed()) {
                    //$$ continue;
                //$$ }
                //$$ try (ByteBufferBuilder.Result result =
                        //$$ entry.getValue()
                                //$$ .buildSortedIndexBuffer(
                                        //$$ allocatorCache.get(entry.getKey()), vertexSorter)) {
//#endif
//#if MC == 12101 || MC == 12104 || MC == 260400
                    //$$ if (result != null) {
//#endif
//#if MC >= 12108 && MC < 260102
                SectionBuffers buffers = this.buffers.get(layer);
                if (buffers != null) {
                    GpuBuffer indexBuffer = buffers.getIndexBuffer();
                    if (indexBuffer != null && !indexBuffer.isClosed()) {
                        ByteBufferBuilder allocator = getAllocatorByLayer(layer);
                        try (ByteBufferBuilder.Result result =
                                sortState.buildSortedIndexBuffer(allocator, vertexSorter)) {
                            if (result != null) {
                                RenderSystem.getDevice()
                                        .createCommandEncoder()
                                        .writeToBuffer(indexBuffer.slice(), result.byteBuffer());
                            }
                        }
                    }
//#elseif MC >= 12101 && MC < 12108
                        //$$ buffer.bind();
                        //$$ buffer.uploadIndexBuffer(result);
                    //$$ }
                //$$ }
            //$$ }
        //$$ }
//$$
        //$$ private BufferBuilder getBuilderByLayer(RenderType layer) {
//#elseif MC >= 260102 && MC < 260400
            //$$ if (sortState == null) {
                //$$ return;
            //$$ }
            //$$ SectionBuffers sectionBuffers = buffers.get(layer);
            //$$ if (sectionBuffers == null
                    //$$ || sectionBuffers.indexBuffer() == null
                    //$$ || sectionBuffers.indexBuffer().isClosed()) {
                //$$ return;
            //$$ }
            //$$ ByteBufferBuilder allocator = getAllocatorByLayer(layer);
            //$$ try (ByteBufferBuilder.Result result =
                    //$$ sortState.buildSortedIndexBuffer(allocator, vertexSorter)) {
                //$$ if (result != null) {
                    //$$ RenderSystem.getDevice()
                            //$$ .createCommandEncoder()
                            //$$ .writeToBuffer(
                                    //$$ sectionBuffers.indexBuffer().slice(), result.byteBuffer());
//#endif
//#if MC >= 12108 && MC < 260400
                }
            }
        }

        private BufferBuilder getBuilderByLayer(ChunkSectionLayer layer) {
//#elseif MC == 260400
                        //$$ RenderSystem.getDevice()
                                //$$ .createCommandEncoder()
                                //$$ .writeToBuffer(
                                        //$$ sectionBuffers.indexBuffer().slice(), result.byteBuffer());
                    //$$ }
                //$$ }
            //$$ }
        //$$ }
//$$
        //$$ private SectionBufferBuilder getBuilder(int sectionY, ChunkSectionLayer layer) {
            //$$ SectionLayerKey key = new SectionLayerKey(sectionY, layer);
//#endif
            return builderCache.computeIfAbsent(
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260102 || MC == 260200 || MC == 260300
                    layer,
//#endif
//#if MC >= 12108 && MC < 260102
                    l ->
//#elseif MC < 12101
                    //$$ l -> {
                        //$$ PreviewBufferBuilder builder = new PreviewBufferBuilder(l.bufferSize());
                        //$$ builder.begin(l.mode(), l.format());
                        //$$ return builder;
                    //$$ });
//#elseif MC >= 12101 && MC < 12108
                    //$$ layer, l -> new BufferBuilder(getAllocatorByLayer(l), l.mode(), l.format()));
        //$$ }
//$$
        //$$ private ByteBufferBuilder getAllocatorByLayer(RenderType layer) {
            //$$ return allocatorCache.computeIfAbsent(
                    //$$ layer, l -> new ByteBufferBuilder(l.bufferSize()));
//#elseif MC == 260400
                    //$$ key,
//#endif
//#if MC >= 260102
                    //$$ ignored ->
//#endif
//#if MC >= 12108 && MC < 260400
                            new BufferBuilder(
//#endif
//#if MC >= 12108 && MC < 260102
                                    getAllocatorByLayer(l),
                                    l.pipeline().getVertexFormatMode(),
                                    l.pipeline().getVertexFormat()));
//#elseif MC >= 260102 && MC < 260400
                                    //$$ getAllocatorByLayer(layer),
//#endif
//#if MC == 260102
                                    //$$ layer.pipeline().getVertexFormatMode(),
                                    //$$ layer.pipeline().getVertexFormat()));
//#elseif MC == 260200
                                    //$$ layer.pipeline().getPrimitiveTopology(),
//#elseif MC == 260300
                                    //$$ layer.pipeline(false).getPrimitiveTopology(),
//#endif
//#if MC >= 260200 && MC < 260400
                                    //$$ layer.vertexFormat()));
//#endif
//#if MC >= 12108 && MC < 260400
        }

        private ByteBufferBuilder getAllocatorByLayer(ChunkSectionLayer layer) {
//#endif
//#if MC >= 12108 && MC < 260102
            return allocatorCache.computeIfAbsent(layer, l -> new ByteBufferBuilder(1536));
//#elseif MC >= 260102 && MC < 260400
            //$$ return allocatorCache.computeIfAbsent(layer, ignored -> new ByteBufferBuilder(1536));
//#elseif MC == 260400
                            //$$ new SectionBufferBuilder(
                                    //$$ getAllocator(key), PrimitiveTopology.QUADS, layer));
        //$$ }
//$$
        //$$ private ByteBufferBuilder getAllocator(SectionLayerKey key) {
            //$$ return allocatorCache.computeIfAbsent(key, ignored -> new ByteBufferBuilder(1536));
//#endif
        }

        @Override
        public void close() {
//#if MC >= 12101
            allocatorCache.values().forEach(ByteBufferBuilder::close);
            builtBuffers.values().forEach(MeshData::close);
//#endif
//#if MC < 12108
            //$$ buffers.values().forEach(VertexBuffer::close);
//#endif
//#if MC < 12101
        //$$ }
    //$$ }
//$$
//#endif
//#if MC == 11701
    //$$ /**
     //$$ * 1.17.1 的流体渲染器写入区块内相对 Y 坐标，而本预览按绝对原理图 Y 排布，补上缺失的 Y 偏移。
     //$$ */
//#elseif MC >= 11904 && MC < 12101
    //$$ /**
     //$$ * MC 1.20.1's fluid renderer writes section-relative Y coordinates, while this preview
     //$$ * places everything at absolute schematic Y. This subclass adds the missing Y offset.
     //$$ */
//#endif
//#if MC >= 12108
            buffers.values().forEach(SectionBuffers::close);
//#elseif MC < 12101
    //$$ private static class PreviewBufferBuilder extends BufferBuilder {
//$$
        //$$ private double offsetY;
//$$
        //$$ private PreviewBufferBuilder(int initialCapacity) {
            //$$ super(initialCapacity);
        //$$ }
//$$
        //$$ private void setYOffset(double offsetY) {
            //$$ this.offsetY = offsetY;
        //$$ }
//$$
        //$$ @Override
        //$$ public VertexConsumer vertex(double x, double y, double z) {
            //$$ return super.vertex(x, y + offsetY, z);
//#endif
        }
    }
}
