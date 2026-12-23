package com.litematlist.preview;

import com.litematlist.LitematListMod;
import com.litematlist.LitematicaBridge.LayerFilter;
import com.mojang.renderpearl.api.pipeline.IndexType;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.SectionBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexSorting;
import fi.dy.masa.litematica.render.schematic.block.BlockModelRendererSchematic;
import fi.dy.masa.litematica.render.schematic.block.IBlockOutputSchematic;
import fi.dy.masa.litematica.schematic.LitematicaSchematic;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.DynamicGpuData;
import net.minecraft.client.renderer.RenderPassLayouts;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.block.FluidRenderer;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.chunk.ChunkSectionLayerGroup;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.SingleThreadedRandomSource;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.Optional;
import java.util.OptionalDouble;

public class SchematicPreviewRenderer implements AutoCloseable {

    private final WorldSchematicWrapper world;
    private final FluidRenderer fluidRenderer;
    private final ModelManager modelManager;
    private final BlockEntityRenderDispatcher blockEntityRenderManager;
    private final SubmitNodeStorage submitNodeStorage;
    private final FeatureRenderDispatcher renderDispatcher;
    private final List<ChunkEntry> chunks = new ArrayList<>();
    private final Vector3f pos = new Vector3f(Float.MIN_VALUE, Float.MIN_VALUE, Float.MIN_VALUE);
    private ChunkPos chunkPos = new ChunkPos(Integer.MIN_VALUE, Integer.MIN_VALUE);
    private CameraRenderState cameraRenderState;
    private boolean updated;
    private boolean canceled;
    private RenderTarget target;
    private GpuSampler textureSampler;

    public SchematicPreviewRenderer(Minecraft mc) {
        world = new WorldSchematicWrapper(mc);
        modelManager = mc.getModelManager();
        fluidRenderer = new FluidRenderer(modelManager.getFluidStateModelSet());
        blockEntityRenderManager = mc.getBlockEntityRenderDispatcher();
        submitNodeStorage = new SubmitNodeStorage();
        renderDispatcher = mc.gameRenderer.featureRenderDispatcher();
    }

    public void setup(LitematicaSchematic schematic, @Nullable LayerFilter layerFilter) {
        close();
        world.setSchematic(schematic, layerFilter);

        int height = world.getSize().getY();
        int chunksX = world.getSize().getX() >>> 4;
        int chunksZ = world.getSize().getZ() >>> 4;

        for (int chunkX = 0; chunkX <= chunksX; chunkX++) {
            for (int chunkZ = 0; chunkZ <= chunksZ; chunkZ++) {
                ChunkPos chunkPos = new ChunkPos(chunkX, chunkZ);
                chunks.add(new ChunkEntry(chunkPos, CompletableFuture.supplyAsync(() -> {
                    BuiltChunk chunk = new BuiltChunk();
                    BlockModelRendererSchematic blockModelRenderer = new BlockModelRendererSchematic();
                    blockModelRenderer.enableCache();
                    BlockPos.MutableBlockPos worldPos = new BlockPos.MutableBlockPos();
                    int chunkStartX = chunkPos.getMinBlockX();
                    int chunkStartZ = chunkPos.getMinBlockZ();
                    int chunkEndX = chunkStartX + 16;
                    int chunkEndZ = chunkStartZ + 16;
                    int sectionCount = (height + 15) >> 4;

                    // 26.4 的顶点位置压缩为 4 位（0~16），必须按 16 高的 section 分别构建，
                    // 由 ChunkSectionInfo 的 y 提供 section 原点平移。
                    for (int sectionY = 0; sectionY < sectionCount; sectionY++) {
                        final int sectionIndex = sectionY;
                        // 26.4 压缩面格式每个面只存一个颜色；Litematica 的 AO 处理器把
                        // 生物群系着色与 AO 明暗都写进逐顶点颜色里，这里拆回「整面基色 + 逐顶点亮度」，
                        // 否则树叶等带生物群系着色的方块会显示为白色。
                        QuadInstance quadInstance = new QuadInstance();
                        int[] vertexColors = new int[4];
                        IBlockOutputSchematic blockOutput = (bx, by, bz, quad, inst) -> {
                            ChunkSectionLayer layer = quad.materialInfo().layer();
                            int r = 0, g = 0, b = 0, a = 0;
                            for (int v = 0; v < 4; v++) {
                                int c = inst.getColor(v);
                                vertexColors[v] = c;
                                r = Math.max(r, (c >> 16) & 0xFF);
                                g = Math.max(g, (c >> 8) & 0xFF);
                                b = Math.max(b, c & 0xFF);
                                a = Math.max(a, (c >>> 24) & 0xFF);
                            }
                            int tint = (a << 24) | (r << 16) | (g << 8) | b;
                            int tintLum = luminance(tint);
                            for (int v = 0; v < 4; v++) {
                                int brightness = tintLum <= 0 ? 255
                                        : (int) Math.min(255L, (255L * luminance(vertexColors[v]) + tintLum / 2) / tintLum);
                                quadInstance.setBrightness(v, (short) brightness);
                                quadInstance.setLightCoords(v, inst.getLightCoords(v));
                            }
                            quadInstance.setColor(tint);
                            quadInstance.setOverlayCoords(inst.overlayCoords());
                            chunk.getBuilder(sectionIndex, layer).addQuad(bx, by, bz, quad, quadInstance);
                        };
                        FluidRenderer.Output fluidOutput = (layer, fx, fy, fz, quad, a, b, c) ->
                                chunk.getBuilder(sectionIndex, layer).addFluidQuad(fx, fy, fz, quad, a, b, c);

                        int startY = sectionY << 4;
                        int endY = Math.min(height, startY + 16);
                        for (int y = startY; y < endY; y++) {
                            for (int z = chunkStartZ; z < chunkEndZ; z++) {
                                for (int x = chunkStartX; x < chunkEndX; x++) {
                                    if (canceled) {
                                        chunk.close();
                                        return null;
                                    }
                                    worldPos.set(x, y, z);
                                    BlockState state = world.getBlockState(worldPos);
                                    FluidState fluid = state.getFluidState();
                                    boolean renderFluid = !fluid.isEmpty();
                                    boolean renderBlock = state.getRenderShape() == RenderShape.MODEL;
                                    Vec3 offset = new Vec3(x & 0xF, y & 0xF, z & 0xF);

                                    if (renderFluid) {
                                        fluidRenderer.tesselate(world, worldPos, fluidOutput, state, fluid);
                                    }
                                    if (renderBlock) {
                                        BlockStateModel model = modelManager.getBlockStateModelSet().get(state);
                                        blockModelRenderer.tessellateBlock(
                                                world,
                                                state,
                                                worldPos,
                                                offset,
                                                model,
                                                state.getSeed(worldPos),
                                                blockOutput
                                        );
                                    }
                                }
                            }
                        }
                    }
                    blockModelRenderer.disableCache();
                    return chunk;
                })));
            }
        }
    }

    public net.minecraft.world.level.block.state.BlockState getHoverBlockState(BlockPos pos) {
        return world.getBlockState(pos);
    }

    public net.minecraft.world.phys.shapes.VoxelShape getHoverOutline(BlockPos pos) {
        return world.getBlockState(pos).getShape(world, pos);
    }

    public net.minecraft.world.level.block.entity.BlockEntity getHoverBlockEntity(BlockPos pos) {
        return world.getBlockEntity(pos);
    }

    public BlockPos toSchematicPos(BlockPos renderPos) {
        return world.toSchematicPos(renderPos);
    }

    public BlockPos toRenderPos(BlockPos schematicPos) {
        return world.toRenderPos(schematicPos);
    }

    public int getAreasOrigin(int axis) {
        return world.getAreasOrigin(axis);
    }

    public void prepareRender(CameraRenderState cameraRenderState, RenderTarget target) {
        this.cameraRenderState = cameraRenderState;
        this.target = target;
        updated = !pos.equals((float) cameraRenderState.pos.x, (float) cameraRenderState.pos.y, (float) cameraRenderState.pos.z);
        if (updated) {
            pos.set(cameraRenderState.pos.x, cameraRenderState.pos.y, cameraRenderState.pos.z);
            ChunkPos newChunkPos = new ChunkPos(Mth.floor(cameraRenderState.pos.x) >> 4, Mth.floor(cameraRenderState.pos.z) >> 4);
            if (!this.chunkPos.equals(newChunkPos)) {
                this.chunkPos = newChunkPos;
                chunks.sort(Comparator.comparingInt(chunk -> -(Math.abs(chunk.pos().x() - newChunkPos.x()) + Math.abs(chunk.pos().z() - newChunkPos.z()))));
            }
        }
    }

    private ChunkSectionsToRender prepareChunks(GpuTextureView blockAtlas) {
        Iterator<ChunkEntry> chunkIterator = chunks.iterator();
        EnumMap<ChunkSectionLayer, List<ChunkSectionsToRender.DrawSeparateDrawGroup>> drawsPerLayer = new EnumMap<>(ChunkSectionLayer.class);
        int maxIndices = 0;

        for (ChunkSectionLayer chunkSectionLayer : ChunkSectionLayer.values()) {
            drawsPerLayer.put(chunkSectionLayer, new ArrayList<>());
        }

        List<DynamicGpuData.ChunkSectionInfo> chunkSectionInfos = new ArrayList<>();

        while (chunkIterator.hasNext()) {
            ChunkEntry chunk = chunkIterator.next();
            if (!chunk.future.isDone()) {
                continue;
            }
            BuiltChunk built = chunk.future.join();
            if (built == null) {
                continue;
            }
            VertexSorting vertexSorter = VertexSorting.byDistance(pos.x - chunk.pos().getMinBlockX(), pos.y, pos.z - chunk.pos().getMinBlockZ());

            built.uploadAll(vertexSorter);
            if (updated) {
                built.resortTransparent(vertexSorter);
            }

            for (ChunkSectionLayer layer : ChunkSectionLayer.values()) {
                List<SectionLayerKey> sectionKeys = built.buffers.keySet().stream()
                        .filter(key -> key.layer() == layer)
                        .sorted(Comparator.comparingInt(SectionLayerKey::sectionY))
                        .toList();
                for (SectionLayerKey sectionKey : sectionKeys) {
                    SectionBuffers sectionBuffers = built.buffers.get(sectionKey);
                    if (sectionBuffers == null) {
                        continue;
                    }
                    // 26.4 地形顶点缓冲为「压缩面数据 + 烘培面数据」两段式：
                    // 烘培面区起始于 faceCount * vertexBufferFaceSize 字节处，
                    // ChunkSectionInfo 的偏移单位是 16 字节（RGBA32_UINT texel）。
                    int uniformIndex = chunkSectionInfos.size();
                    int faceCount = sectionBuffers.indexCount() / 6;
                    int bakedFaceStartIndex = (int) ((long) faceCount * layer.vertexBufferFaceSize() / 16L);
                    chunkSectionInfos.add(new DynamicGpuData.ChunkSectionInfo(
                            chunk.pos().getMinBlockX(),
                            sectionKey.sectionY() << 4,
                            chunk.pos().getMinBlockZ(),
                            1.0F,
                            0,
                            bakedFaceStartIndex
                    ));

                    GpuBuffer indexBuffer;
                    IndexType indexType;
                    if (sectionBuffers.indexBuffer() == null) {
                        if (sectionBuffers.indexCount() > maxIndices) {
                            maxIndices = sectionBuffers.indexCount();
                        }
                        indexBuffer = null;
                        indexType = null;
                    } else {
                        indexBuffer = sectionBuffers.indexBuffer();
                        indexType = sectionBuffers.indexType();
                    }

                    int finalUniformIndex = uniformIndex;
                    drawsPerLayer.get(layer)
                            .add(new ChunkSectionsToRender.DrawSeparateDrawGroup(
                                    sectionBuffers.vertexBuffer().slice(),
                                    indexBuffer == null ? null : indexBuffer.slice(),
                                    indexType,
                                    List.of(new RenderPass.Draw<GpuBufferSlice[]>(
                                            0,
                                            sectionBuffers.indexCount(),
                                            0,
                                            (gpuBufferSlices, uniformUploader) -> uniformUploader.setUniform("ChunkSection", gpuBufferSlices[finalUniformIndex])
                                    ))
                            ));
                }
            }
        }

        // Translucent chunks are sorted back to front, so the furthest one has to be drawn first
        drawsPerLayer.computeIfPresent(ChunkSectionLayer.TRANSLUCENT, (layer, draws) -> draws.reversed());

        GpuBufferSlice terrainTransform = RenderSystem.getDynamicUniforms().writeTerrainTransform(
                RenderSystem.getModelViewMatrixCopy(),
                blockAtlas.getWidth(0),
                blockAtlas.getHeight(0)
        );
        GpuBufferSlice[] gpuBufferSlices = RenderSystem.getDynamicUniforms().writeChunkSections(
                chunkSectionInfos.toArray(new DynamicGpuData.ChunkSectionInfo[0])
        );
        if (maxIndices != 0) {
            // ChunkSectionsToRender only reads the already-sized buffer, and the shared one is not
            // resized again between the level pass and the GUI pass, so grow it here
            RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS).getBuffer(maxIndices);
        }
        return new ChunkSectionsToRender.DrawSeparate(terrainTransform, drawsPerLayer, maxIndices, gpuBufferSlices);
    }

    public void renderBlocks() {
        if (target == null) {
            return;
        }
        if (textureSampler == null) {
            // maxLod = 0：禁用 mipmap。树叶等 cutout 贴图在低 mip 级别会因透明像素
            // 参与平均而整体变暗，预览镜头通常离方块很远，必须避免这种距离暗化。
            textureSampler = RenderSystem.getDevice()
                    .createSampler(AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE, FilterMode.LINEAR, FilterMode.LINEAR, 1, OptionalDouble.of(0.0));
        }
        GpuTextureView blockAtlas = Minecraft.getInstance().getTextureManager().getTexture(TextureAtlas.LOCATION_BLOCKS).textureView();
        ChunkSectionsToRender chunkSectionsToRender = prepareChunks(blockAtlas);
        renderChunkSectionsLayer(chunkSectionsToRender, blockAtlas, ChunkSectionLayerGroup.OPAQUE);
        renderChunkSectionsLayer(chunkSectionsToRender, blockAtlas, ChunkSectionLayerGroup.TRANSLUCENT);
    }

    private void renderChunkSectionsLayer(ChunkSectionsToRender chunks, GpuTextureView blockAtlas, ChunkSectionLayerGroup group) {
        try (RenderPass renderPass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
                () -> "SchematicPreview " + group.label(),
                RenderPassLayouts.COLOR_DEPTH,
                target.getColorTextureView(),
                new GpuTextureView[]{target.hasDepth() ? target.getDepthTextureView() : null}
        )) {
            RenderSystem.bindDefaultUniforms(renderPass);
            chunks.renderGroup(group, renderPass, textureSampler, blockAtlas, null, false, false);
        }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public void renderBlockEntities(PoseStack stack, float tickDelta) {
        if (target == null || getBuiltChunksCount() != chunks.size()) {
            return;
        }
        world.getBlockEntities().forEach((pos, blockEntitySupplier) -> {
            BlockEntity blockEntity = blockEntitySupplier.get();
            if (blockEntity != null) {
                BlockEntityRenderer renderer = blockEntityRenderManager.getRenderer(blockEntity);
                if (renderer != null) {
                    BlockEntityRenderState renderState = renderer.createRenderState();
                    stack.pushPose();
                    stack.translate(pos.getX() - this.pos.x, pos.getY() - this.pos.y, pos.getZ() - this.pos.z);
                    try {
                        renderer.extractRenderState(blockEntity, renderState, tickDelta, cameraRenderState.pos, null);
                        renderer.submit(renderState, stack, submitNodeStorage, cameraRenderState);
                    } catch (Exception e) {
                        LitematListMod.LOGGER.debug("Exception while rendering preview block entity", e);
                    }
                    stack.popPose();
                }
            }
        });
        try (
                FeatureRenderDispatcher.PreparedFrame frame = renderDispatcher.prepareFrame(submitNodeStorage);
                RenderPass renderPass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
                        () -> "SchematicPreview block entities",
                        RenderPassLayouts.COLOR_DEPTH,
                        target.getColorTextureView(),
                        new GpuTextureView[]{target.hasDepth() ? target.getDepthTextureView() : null}
                )
        ) {
            RenderSystem.bindDefaultUniforms(renderPass);
            FeatureRenderDispatcher.renderAllFeatures(renderPass, frame);
        }
    }

    public int getBuiltChunksCount() {
        return (int) chunks.stream().map(ChunkEntry::future).filter(CompletableFuture::isDone).count();
    }

    public boolean isBuildingTerrain() {
        return !chunks.isEmpty() && chunks.stream().map(ChunkEntry::future).noneMatch(CompletableFuture::isDone);
    }

    @Override
    public void close() {
        canceled = true;
        chunks.stream().map(ChunkEntry::future).map(CompletableFuture::join).filter(Objects::nonNull).forEach(BuiltChunk::close);
        canceled = false;
        chunks.clear();
        pos.set(Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE);
        chunkPos = new ChunkPos(Integer.MIN_VALUE, Integer.MIN_VALUE);
        if (textureSampler != null) {
            textureSampler.close();
            textureSampler = null;
        }
    }

    private record ChunkEntry(ChunkPos pos, CompletableFuture<@Nullable BuiltChunk> future) {}

    private record SectionBuffers(
            GpuBuffer vertexBuffer,
            GpuBuffer indexBuffer,
            int indexCount,
            IndexType indexType
    ) implements AutoCloseable {

        @Override
        public void close() {
            vertexBuffer.close();
            if (indexBuffer != null) {
                indexBuffer.close();
            }
        }
    }

    /** 颜色的感知亮度（0 ~ 255000），用于把逐顶点 AO 明暗拆回亮度通道 */
    private static int luminance(int argb) {
        int r = (argb >> 16) & 0xFF;
        int g = (argb >> 8) & 0xFF;
        int b = argb & 0xFF;
        return r * 299 + g * 587 + b * 114;
    }

    private record SectionLayerKey(int sectionY, ChunkSectionLayer layer) {
    }

    private record BuiltChunk(
            Map<SectionLayerKey, SectionBufferBuilder> builderCache,
            Map<SectionLayerKey, ByteBufferBuilder> allocatorCache,
            Map<SectionLayerKey, MeshData> builtBuffers,
            Map<SectionLayerKey, MeshData.SortState> sortStates,
            Map<SectionLayerKey, SectionBuffers> buffers
    ) implements AutoCloseable {

        private BuiltChunk() {
            this(new LinkedHashMap<>(), new LinkedHashMap<>(), new HashMap<>(), new HashMap<>(), new HashMap<>());
        }

        private void uploadAll(VertexSorting vertexSorter) {
            for (Map.Entry<SectionLayerKey, SectionBufferBuilder> entry : builderCache.entrySet()) {
                SectionLayerKey key = entry.getKey();
                if (buffers.containsKey(key)) {
                    continue;
                }
                MeshData built = entry.getValue().build();
                if (built == null) {
                    continue;
                }
                builtBuffers.put(key, built);
                if (key.layer() == ChunkSectionLayer.TRANSLUCENT) {
                    MeshData.SortState sortState = built.sortQuads(allocatorCache.get(key), vertexSorter, key.layer());
                    if (sortState != null) {
                        sortStates.put(key, sortState);
                    }
                }
                // 26.4 地形顶点数据通过 TEXEL_BUFFER 绑定（ChunkSectionsToRender 视其为纹理），
                // 必须使用 UNIFORM_TEXEL_BUFFER 用途，否则无法绑定/采样。
                GpuBuffer vertexBuffer = RenderSystem.getDevice().createBuffer(
                        () -> "SchematicPreview vertex buffer",
                        GpuBuffer.USAGE_UNIFORM_TEXEL_BUFFER | GpuBuffer.USAGE_COPY_DST,
                        built.vertexBuffer()
                );
                GpuBuffer indexBuffer = built.indexBuffer() != null
                        ? RenderSystem.getDevice().createBuffer(
                        () -> "SchematicPreview index buffer",
                        GpuBuffer.USAGE_INDEX | GpuBuffer.USAGE_COPY_DST,
                        built.indexBuffer()
                )
                        : null;
                buffers.put(key, new SectionBuffers(vertexBuffer, indexBuffer, built.drawState().indexCount(), built.drawState().indexType()));
            }
        }

        private void resortTransparent(VertexSorting vertexSorter) {
            for (Map.Entry<SectionLayerKey, MeshData.SortState> entry : sortStates.entrySet()) {
                SectionBuffers sectionBuffers = buffers.get(entry.getKey());
                if (sectionBuffers == null || sectionBuffers.indexBuffer() == null || sectionBuffers.indexBuffer().isClosed()) {
                    continue;
                }
                try (ByteBufferBuilder.Result result = entry.getValue().buildSortedIndexBuffer(allocatorCache.get(entry.getKey()), vertexSorter)) {
                    if (result != null) {
                        RenderSystem.getDevice().createCommandEncoder()
                                .writeToBuffer(sectionBuffers.indexBuffer().slice(), result.byteBuffer());
                    }
                }
            }
        }

        private SectionBufferBuilder getBuilder(int sectionY, ChunkSectionLayer layer) {
            SectionLayerKey key = new SectionLayerKey(sectionY, layer);
            return builderCache.computeIfAbsent(key, ignored -> new SectionBufferBuilder(
                    getAllocator(key),
                    PrimitiveTopology.QUADS,
                    layer
            ));
        }

        private ByteBufferBuilder getAllocator(SectionLayerKey key) {
            return allocatorCache.computeIfAbsent(key, ignored -> new ByteBufferBuilder(1536));
        }

        @Override
        public void close() {
            allocatorCache.values().forEach(ByteBufferBuilder::close);
            builtBuffers.values().forEach(MeshData::close);
            buffers.values().forEach(SectionBuffers::close);
        }
    }

}