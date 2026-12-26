package com.litematlist.preview;

import com.google.common.base.Suppliers;
//#if MC >= 11904
import com.google.common.collect.ImmutableMap;
//#endif
//#if MC >= 12108
import com.litematlist.LitematListMod;
//#endif
import com.litematlist.schematic.LitematicaBridge.LayerFilter;

import fi.dy.masa.litematica.schematic.LitematicaSchematic;
import fi.dy.masa.litematica.schematic.container.LitematicaBlockStateContainer;
//#if MC >= 12111 && MC < 260200
//$$ import fi.dy.masa.malilib.util.data.tag.CompoundData;
//#endif
//#if MC >= 12111
//$$ import fi.dy.masa.malilib.util.data.tag.converter.DataConverterNbt;
//#endif

//#if MC >= 260102
//$$ import net.minecraft.client.ClientClockManager;
//#endif
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
//#if MC >= 260102
//$$ import net.minecraft.client.renderer.block.BlockAndTintGetter;
//#endif
import net.minecraft.core.BlockPos;
//#if MC < 260102
import net.minecraft.core.Direction;
//#endif
//#if MC >= 11904
import net.minecraft.core.Holder;
//#else
//$$ import net.minecraft.core.RegistryAccess;
//#endif
//#if MC >= 12104
import net.minecraft.core.HolderLookup;
//#endif
import net.minecraft.core.SectionPos;
import net.minecraft.core.Vec3i;
//#if MC >= 12110
import net.minecraft.core.particles.ExplosionParticleInfo;
//#endif
//#if MC == 11701 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
import net.minecraft.core.particles.ParticleOptions;
//#endif
//#if MC >= 12104
import net.minecraft.core.registries.BuiltInRegistries;
//#endif
//#if MC >= 11904
import net.minecraft.core.registries.Registries;
//#endif
//#if MC >= 12104
import net.minecraft.nbt.CompoundTag;
//#endif
//#if MC >= 12104 && MC < 12111
import net.minecraft.resources.ResourceLocation;
//#elseif MC >= 12111
//$$ import net.minecraft.resources.Identifier;
//#endif
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
//#if MC >= 12108
import net.minecraft.util.ProblemReporter;
//#elseif MC == 11701
//$$ import net.minecraft.tags.TagContainer;
//#endif
//#if MC >= 12110
import net.minecraft.util.random.WeightedList;
//#endif
import net.minecraft.world.Difficulty;
//#if MC >= 12101
import net.minecraft.world.TickRateManager;
//#endif
//#if MC >= 12111
//$$ import net.minecraft.world.attribute.EnvironmentAttributeSystem;
//#endif
//#if MC >= 260102
//$$ import net.minecraft.world.clock.ClockManager;
//#endif
//#if MC >= 12104
import net.minecraft.world.damagesource.DamageSource;
//#endif
import net.minecraft.world.entity.Entity;
//#if MC >= 12104 && MC < 12111
import net.minecraft.world.entity.boss.EnderDragonPart;
//#elseif MC >= 12111
//$$ import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
//#endif
import net.minecraft.world.entity.player.Player;
//#if MC >= 11904
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.flag.FeatureFlags;
//#endif
//#if MC >= 12101 && MC < 260300
import net.minecraft.world.item.alchemy.PotionBrewing;
//#endif
//#if MC >= 12104
import net.minecraft.world.item.crafting.RecipeAccess;
//#else
//$$ import net.minecraft.world.item.crafting.RecipeManager;
//#endif
import net.minecraft.world.level.BlockGetter;
//#if MC >= 260102
//$$ import net.minecraft.world.level.CardinalLighting;
//#endif
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ColorResolver;
//#if MC >= 12104
import net.minecraft.world.level.ExplosionDamageCalculator;
//#endif
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
//#if MC == 11701
//$$ import net.minecraft.world.level.TickList;
//#endif
import net.minecraft.world.level.biome.Biome;
//#if MC >= 11904
import net.minecraft.world.level.biome.Biomes;
//#endif
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
//#if MC >= 12104 && MC < 260300
import net.minecraft.world.level.block.entity.FuelValues;
//#endif
import net.minecraft.world.level.block.state.BlockState;
//#if MC >= 12108
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.chunk.ChunkAccess;
//#endif
import net.minecraft.world.level.chunk.ChunkSource;
import net.minecraft.world.level.chunk.DataLayer;
//#if MC < 12108
//$$ import net.minecraft.world.level.chunk.LevelChunk;
//#endif
//#if MC >= 12001
import net.minecraft.world.level.chunk.LightChunk;
//#endif
import net.minecraft.world.level.chunk.LightChunkGetter;
//#if MC >= 12110
import net.minecraft.world.level.chunk.PalettedContainerFactory;
//#endif
//#if MC >= 12108
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.chunk.status.ChunkStatus;
//#endif
//#if MC >= 11904
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
//#endif
import net.minecraft.world.level.entity.LevelEntityGetter;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.lighting.LayerLightEventListener;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
//#if MC >= 12101
import net.minecraft.world.level.saveddata.maps.MapId;
//#endif
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
//#if MC >= 12110
import net.minecraft.world.level.storage.LevelData;
//#endif
//#if MC >= 12108
import net.minecraft.world.level.storage.TagValueInput;
//#endif
//#if MC >= 11904
import net.minecraft.world.phys.Vec3;
//#endif
import net.minecraft.world.scores.Scoreboard;
//#if MC >= 12108
import net.minecraft.world.ticks.BlackholeTickAccess;
//#endif
//#if MC >= 11904
import net.minecraft.world.ticks.LevelTickAccess;
//#endif
//#if MC >= 12108
import net.minecraft.world.ticks.TickContainerAccess;
//#endif

import org.jetbrains.annotations.Nullable;

//#if MC >= 12104
import java.util.Collection;
//#endif
import java.util.HashMap;
import java.util.List;
import java.util.Map;
//#if MC >= 12108
import java.util.function.BooleanSupplier;
//#endif
import java.util.function.Supplier;

//#if MC == 11701
//$$ /**
 //$$ * 只读的原理图世界包装器（搬自 SchematicPreview，适配 1.17.1 的 World 构造与抽象方法）。
 //$$ */
//#endif
//#if MC < 260102
public class WorldSchematicWrapper extends Level implements LightChunkGetter {
    @Override
//#endif
//#if MC >= 12001 && MC < 260102
    public LightChunk getChunkForLighting(int x, int z) {
//#elseif MC < 12001
    //$$ public BlockGetter getChunkForLighting(int x, int z) {
//#endif
//#if MC < 260102
        return null;
    }
//#else
//$$ public class WorldSchematicWrapper extends Level implements LightChunkGetter, BlockAndTintGetter {
//#endif

    private final LevelLightEngine lightingProvider = new FakeLightingProvider(this);
//#if MC >= 12108
    private final FakeChunkManager fakeChunkManager = new FakeChunkManager();
    private final WorldBorder worldBorder = new WorldBorder();
//#endif
//#if MC >= 12110
    private final PalettedContainerFactory palettesFactory;
//#endif
    private final Map<String, BlockPos> areaPoses = new HashMap<>();
    private final Biome biome;
    private LitematicaSchematic schematic;
    private Vec3i areasOrigin = new Vec3i(0, 0, 0);
    private Vec3i size = new Vec3i(0, 0, 0);
    private BlockState[] blocksData;
    private Map<BlockPos, Supplier<BlockEntity>> blockEntities;
    private LayerFilter layerFilter;

    public WorldSchematicWrapper(Minecraft mc) {
        super(
                new ClientLevel.ClientLevelData(Difficulty.PEACEFUL, false, true),
                Level.OVERWORLD,
//#if MC >= 11904
                mc.level.registryAccess(),
                mc.level
                        .registryAccess()
//#else
                //$$ mc.level.dimensionType(),
//#endif
//#if MC >= 11904 && MC < 12104
                        //$$ .registryOrThrow(Registries.DIMENSION_TYPE)
                        //$$ .getHolderOrThrow(BuiltinDimensionTypes.OVERWORLD),
//#endif
//#if MC >= 12104
                        .lookupOrThrow(Registries.DIMENSION_TYPE)
                        .getOrThrow(BuiltinDimensionTypes.OVERWORLD),
//#else
                //$$ mc::getProfiler,
//#endif
                true,
//#if MC < 260400
                false,
//#endif
//#if MC >= 11904 && MC < 260400
                0L,
//#elseif MC == 11701
                //$$ 0L);
        //$$ biome = mc.level.getBiomeManager().getBiome(new BlockPos(0, 0, 0));
//#endif
//#if MC >= 11904
                0);
//#endif
//#if MC >= 12110
        palettesFactory = mc.level.palettedContainerFactory();
//#elseif MC >= 11904 && MC < 12104
        //$$ biome = registryAccess().registryOrThrow(Registries.BIOME).get(Biomes.PLAINS);
//#endif
//#if MC >= 12104
        biome = registryAccess().lookupOrThrow(Registries.BIOME).getValue(Biomes.PLAINS);
//#endif
    }

    public void setSchematic(LitematicaSchematic schematic, @Nullable LayerFilter filter) {
        this.schematic = schematic;
        this.layerFilter = filter;
        areaPoses.clear();
        schematic
                .getAreas()
                .forEach(
//#if MC >= 12101
                        (region, box) ->
                                areaPoses.put(region, BlockPos.min(box.getPos1(), box.getPos2())));
//#else
                        //$$ (region, box) -> {
                            //$$ BlockPos pos1 = box.getPos1();
                            //$$ BlockPos pos2 = box.getPos2();
                            //$$ areaPoses.put(
                                    //$$ region,
                                    //$$ new BlockPos(
                                            //$$ Math.min(pos1.getX(), pos2.getX()),
                                            //$$ Math.min(pos1.getY(), pos2.getY()),
                                            //$$ Math.min(pos1.getZ(), pos2.getZ())));
                        //$$ });
//#endif
        BlockPos.MutableBlockPos areasOrigin =
                new BlockPos.MutableBlockPos(
                        Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE);
        BlockPos.MutableBlockPos areasEnd =
                new BlockPos.MutableBlockPos(
                        Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE);
        areaPoses.forEach(
                (region, areaPos) -> {
                    areasOrigin.set(
                            Math.min(areasOrigin.getX(), areaPos.getX()),
                            Math.min(areasOrigin.getY(), areaPos.getY()),
                            Math.min(areasOrigin.getZ(), areaPos.getZ()));
                    Vec3i areaSize = schematic.getSubRegionContainer(region).getSize();
                    areasEnd.set(
                            Math.max(areasEnd.getX(), areaPos.getX() + areaSize.getX()),
                            Math.max(areasEnd.getY(), areaPos.getY() + areaSize.getY()),
                            Math.max(areasEnd.getZ(), areaPos.getZ() + areaSize.getZ()));
                });
        this.areasOrigin = areasOrigin;
        size = areasEnd.subtract(areasOrigin);
        blocksData = new BlockState[size.getX() * size.getY() * size.getZ()];
//#if MC >= 11904
        ImmutableMap.Builder<BlockPos, Supplier<BlockEntity>> blockEntitiesBuilder =
                ImmutableMap.builder();
//#else
        //$$ Map<BlockPos, Supplier<BlockEntity>> beMap = new HashMap<>();
//#endif
        areaPoses.forEach(
                (region, areaPos) -> {
                    BlockPos shift = areaPos.subtract(areasOrigin);
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
                    schematic
                            .getBlockEntityMapForRegion(region)
//#else
                    //$$ // 注意：litematica 不同版本 getBlockEntityMapForRegion 的返回值类型不一致
//#endif
//#if MC == 12111
                    //$$ // （旧版是原版 NbtCompound，新版是 malilib 的 CompoundData）。
                    //$$ // 以 raw Map 接收可避免编译期泛型在 lambda 字节码里插入到 NbtCompound 的强制转换
//#elseif MC == 260102
                    //$$ // （旧版是原版 CompoundTag，新版是 malilib 的 CompoundData）。
                    //$$ // 以 raw Map 接收可避免编译期泛型在 lambda 字节码里插入到 CompoundTag 的强制转换
//#endif
//#if MC >= 12111 && MC < 260200
                    //$$ // （编译依赖签名与实际运行模组不一致时会在此处抛 ClassCastException），
                    //$$ // 再在 toVanillaTag 里按运行时真实类型做转换，兼容两种模组版本。
                    //$$ rawBlockEntityMap(region)
//#endif
                            .forEach(
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260200 || MC == 260300 || MC == 260400
                                    (relPos, nbtCompound) -> {
//#else
                                    //$$ (relPos, nbtData) -> {
//#endif
                                        BlockPos pos = relPos.offset(shift);
                                        if (isFilteredOut(pos)) {
                                            return; // 层级过滤：范围外的方块实体不参与渲染，避免被切掉层出现悬空实体
                                        }
//#if MC >= 11904
                                        blockEntitiesBuilder.put(
//#else
                                        //$$ beMap.put(
//#endif
                                                pos,
                                                Suppliers.memoize(
                                                        () -> {
                                                            BlockEntity blockEntity =
//#if MC >= 12104
                                                                    silentCreateTileFromNbt(
//#else
                                                                    //$$ BlockEntity.loadStatic(
//#endif
                                                                            pos,
                                                                            getBlockState(pos),
//#if MC >= 12101 && MC < 12111
                                                                            nbtCompound,
//#elseif MC < 12101
                                                                            //$$ nbtCompound);
//#elseif MC >= 12111 && MC < 260200
                                                                            //$$ toVanillaTag(nbtData),
//#else
                                                                            //$$ DataConverterNbt
                                                                                    //$$ .toVanillaCompound(
                                                                                            //$$ nbtCompound),
//#endif
//#if MC >= 12101
                                                                            registryAccess());
//#endif
                                                            if (blockEntity != null) {
                                                                blockEntity.setLevel(this);
                                                            }
                                                            return blockEntity;
                                                        }));
                                    });
                });
//#if MC >= 11904
        blockEntities = blockEntitiesBuilder.buildKeepingLast();
//#else
        //$$ blockEntities = beMap;
    //$$ }
//$$
    //$$ @Override
    //$$ public RegistryAccess registryAccess() {
        //$$ return Minecraft.getInstance().level.registryAccess();
//#endif
//#if MC >= 12111 && MC < 260200
    //$$ }
//$$
    //$$ @SuppressWarnings("unchecked")
    //$$ private Map<BlockPos, Object> rawBlockEntityMap(String region) {
        //$$ return (Map<BlockPos, Object>) (Map<?, ?>) schematic.getBlockEntityMapForRegion(region);
    //$$ }
//$$
    //$$ private static CompoundTag toVanillaTag(Object nbtData) {
//#endif
//#if MC == 12111
        //$$ if (nbtData instanceof CompoundTag compound) {
            //$$ return compound;
//#elseif MC == 260102
        //$$ if (nbtData instanceof CompoundTag tag) {
            //$$ return tag;
//#endif
//#if MC >= 12111 && MC < 260200
        //$$ }
        //$$ return DataConverterNbt.toVanillaCompound((CompoundData) nbtData);
//#endif
//#if MC >= 12104
    }

    @Nullable
    private static BlockEntity silentCreateTileFromNbt(
            BlockPos pos, BlockState state, CompoundTag nbt, HolderLookup.Provider registries) {
//#endif
//#if MC >= 12108
        String string = nbt.getStringOr("id", "");
//#elseif MC == 12104
        //$$ String string = nbt.getString("id");
//#endif
//#if MC >= 12104 && MC < 12111
        ResourceLocation identifier = ResourceLocation.tryParse(string);
//#elseif MC >= 12111
        //$$ Identifier identifier = Identifier.tryParse(string);
//#endif
//#if MC >= 12104
        if (identifier == null) {
            return null;
        } else {
            return BuiltInRegistries.BLOCK_ENTITY_TYPE
                    .getOptional(identifier)
                    .map(
                            (type) -> {
                                try {
                                    return type.create(pos, state);
                                } catch (Exception e) {
                                    return null;
                                }
                            })
                    .map(
                            (blockEntity) -> {
//#endif
//#if MC >= 12108
                                try (ProblemReporter.ScopedCollector logging =
                                        new ProblemReporter.ScopedCollector(
                                                blockEntity.problemPath(), LitematListMod.LOGGER)) {
                                    blockEntity.loadWithComponents(
                                            TagValueInput.create(logging, registries, nbt));
//#elseif MC == 12104
                                //$$ try {
                                    //$$ blockEntity.loadWithComponents(nbt, registries);
//#endif
//#if MC >= 12104
                                    return blockEntity;
                                } catch (Exception e) {
                                    return null;
                                }
                            })
//#endif
//#if MC >= 12108
                    .orElse(null);
//#elseif MC == 12104
                    //$$ .orElseGet(
                            //$$ () -> {
                                //$$ return null;
                            //$$ });
//#endif
//#if MC >= 12104
        }
//#endif
    }

    public Vec3i getSize() {
        return size;
    }

//#if MC < 260102
    /**
     * 渲染坐标 → 原理图文件坐标。
     * 渲染空间是以 areasOrigin 为原点的局部坐标，加上 areasOrigin 即为
     * .litematic 文件包围盒中的绝对坐标。
     */
//#else
    //$$ @Override
    //$$ public LevelLightEngine getLightEngine() {
        //$$ return lightingProvider;
    //$$ }
//$$
    //$$ @Override
    //$$ public CardinalLighting cardinalLighting() {
        //$$ return CardinalLighting.DEFAULT;
    //$$ }
//$$
    //$$ @Override
    //$$ public int getBlockTint(BlockPos pos, ColorResolver colorResolver) {
        //$$ return colorResolver.getColor(biome, pos.getX(), pos.getZ());
    //$$ }
//$$
    //$$ @Override
//#endif
//#if MC >= 260102 && MC < 260400
    //$$ public Holder<Biome> getUncachedNoiseBiome(int biomeX, int biomeY, int biomeZ) {
//#elseif MC == 260400
    //$$ public Holder<Biome> getUncachedBiome(int biomeX, int biomeY, int biomeZ) {
//#endif
//#if MC >= 260102
        //$$ return this.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS);
    //$$ }
//$$
    //$$ @Override
    //$$ public int getSeaLevel() {
        //$$ return 0;
    //$$ }
//$$
//#endif
    public BlockPos toSchematicPos(BlockPos renderPos) {
        return renderPos.offset(areasOrigin);
    }

//#if MC < 260102
    /** 原理图文件坐标 → 渲染空间坐标（选区/点选输入时使用） */
//#endif
    public BlockPos toRenderPos(BlockPos schematicPos) {
        return schematicPos.subtract(areasOrigin);
    }

//#if MC < 260102
    /** 指定轴向的文件原点坐标（预览内层级数值换算为文件坐标时使用） */
//#endif
    public int getAreasOrigin(int axis) {
        return switch (axis) {
            case 0 -> areasOrigin.getX();
            case 2 -> areasOrigin.getZ();
            default -> areasOrigin.getY();
        };
    }

//#if MC < 260102
    @Override
    public float getShade(Direction direction, boolean shaded) {
        return 1.0F;
    }

    @Override
    public LevelLightEngine getLightEngine() {
        return lightingProvider;
    }

    @Override
    public int getBlockTint(BlockPos pos, ColorResolver colorResolver) {
        return colorResolver.getColor(biome, pos.getX(), pos.getZ());
    }

    @Override
//#endif
//#if MC >= 11904 && MC < 260102
    public Holder<Biome> getUncachedNoiseBiome(int biomeX, int biomeY, int biomeZ) {
//#elseif MC == 11701
    //$$ public Biome getUncachedNoiseBiome(int biomeX, int biomeY, int biomeZ) {
        //$$ return biome;
//#endif
//#if MC >= 12108 && MC < 260102
        return this.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS);
//#elseif MC >= 11904 && MC < 12108
        //$$ return null;
//#endif
//#if MC < 260102
    }

//#endif
//#if MC >= 12104 && MC < 260102
    @Override
    public int getSeaLevel() {
        return 0;
    }

//#endif
    @Nullable
    @Override
    public BlockEntity getBlockEntity(BlockPos pos) {
        Supplier<BlockEntity> supplier = blockEntities.get(pos);
        return supplier != null ? supplier.get() : null;
    }

//#if MC >= 12110
    @Override
    public void setRespawnData(LevelData.RespawnData spawnPoint) {}

    @Override
    public LevelData.RespawnData getRespawnData() {
        return null;
    }

//#endif
    @Nullable
    @Override
    public Entity getEntity(int id) {
        return null;
    }

//#if MC >= 12101
    @Override
//#endif
//#if MC >= 12104
    public Collection<EnderDragonPart> dragonParts() {
        return List.of();
    }

    @Override
//#endif
//#if MC >= 12101
    public TickRateManager tickRateManager() {
        return null;
    }

//#endif
    @Nullable
    @Override
//#if MC >= 12101
    public MapItemSavedData getMapData(MapId id) {
//#else
    //$$ public MapItemSavedData getMapData(String id) {
//#endif
        return null;
    }

    @Override
//#if MC < 12101
    //$$ public void setMapData(String id, MapItemSavedData state) {}
//$$
    //$$ @Override
    //$$ public int getFreeMapId() {
        //$$ return 0;
//#elseif MC >= 12101 && MC < 12108
    //$$ public void setMapData(MapId id, MapItemSavedData state) {}
//$$
    //$$ @Override
    //$$ public MapId getFreeMapId() {
        //$$ return null;
//#endif
//#if MC < 12108
    //$$ }
//$$
    //$$ @Override
//#endif
    public void destroyBlockProgress(int entityId, BlockPos pos, int progress) {}

    @Override
    public Scoreboard getScoreboard() {
        return null;
    }

    @Override
//#if MC >= 12104
    public RecipeAccess recipeAccess() {
//#else
    //$$ public RecipeManager getRecipeManager() {
//#endif
        return null;
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
    }

    @Override
//#endif
//#if MC == 11701
    //$$ public TagContainer getTagManager() {
        //$$ return null;
//#endif
//#if MC == 11701 || MC == 12104
    //$$ }
//$$
    //$$ @Override
//#endif
    protected LevelEntityGetter<Entity> getEntities() {
        return null;
    }

//#if MC >= 12101
    @Override
//#endif
//#if MC >= 260102
    //$$ public ClockManager clockManager() {
        //$$ return new ClientClockManager();
    //$$ }
//$$
    //$$ @Override
//#endif
//#if MC >= 12111
    //$$ public EnvironmentAttributeSystem environmentAttributes() {
        //$$ return EnvironmentAttributeSystem.builder().addDefaultLayers(this).build();
    //$$ }
//$$
//#endif
//#if MC >= 12111 && MC < 260300
    //$$ @Override
//#endif
//#if MC >= 12101 && MC < 260300
    public PotionBrewing potionBrewing() {
        return null;
    }

//#endif
//#if MC >= 12104 && MC < 260300
    @Override
    public FuelValues fuelValues() {
        return null;
    }

//#endif
    public Map<BlockPos, Supplier<BlockEntity>> getBlockEntities() {
        return blockEntities;
    }

    @Override
    public BlockState getBlockState(BlockPos pos) {
        if (blocksData == null
                || isFilteredOut(pos)
                || isOutOfSize(pos.getX(), pos.getY(), pos.getZ(), size)) {
            return Blocks.AIR.defaultBlockState();
        }
        int index = getBlocksDataIndex(pos);
        BlockState state = blocksData[index];
        if (state == null) {
            for (Map.Entry<String, BlockPos> areaEntry : areaPoses.entrySet()) {
                LitematicaBlockStateContainer container =
                        schematic.getSubRegionContainer(areaEntry.getKey());
                int x = pos.getX() - areaEntry.getValue().getX() + areasOrigin.getX();
                int y = pos.getY() - areaEntry.getValue().getY() + areasOrigin.getY();
                int z = pos.getZ() - areaEntry.getValue().getZ() + areasOrigin.getZ();
                if (!isOutOfSize(x, y, z, container.getSize())) {
                    return blocksData[index] = container.get(x, y, z);
                }
            }
        }
        return state != null ? state : Blocks.AIR.defaultBlockState();
    }

    private static boolean isOutOfSize(int x, int y, int z, Vec3i size) {
        return x < 0 || x >= size.getX() || y < 0 || y >= size.getY() || z < 0 || z >= size.getZ();
    }

//#if MC >= 11904
    /**
     * 层级过滤：把渲染空间坐标（file - areasOrigin）加上 areasOrigin 换算为原理图文件坐标后，
     * 判断该坐标是否在「同步投影渲染层」过滤区间之外。
     * 范围外一律视为 AIR，这样邻居面剔除会自然让切割处的面显示出来（切面不再破洞）。
     */
//#else
    //$$ /**
     //$$ * 层级过滤：把渲染空间坐标（file - areasOrigin）加上 areasOrigin 换算为原理图文件坐标后，
     //$$ * 判断该坐标是否在「同步投影渲染层」过滤区间之外。
     //$$ */
//#endif
    private boolean isFilteredOut(BlockPos renderPos) {
        if (layerFilter == null) {
            return false;
//#if MC < 12001
        //$$ }
//#endif
//#if MC == 11701
        //$$ int k;
        //$$ switch (layerFilter.axis()) {
            //$$ case 0 -> k = renderPos.getX() + areasOrigin.getX();
            //$$ case 2 -> k = renderPos.getZ() + areasOrigin.getZ();
            //$$ default -> k = renderPos.getY() + areasOrigin.getY();
//#endif
//#if MC == 11701 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
        }
//#endif
//#if MC >= 11904
        int k =
                switch (layerFilter.axis()) {
                    case 0 -> renderPos.getX() + areasOrigin.getX();
                    case 2 -> renderPos.getZ() + areasOrigin.getZ();
                    default -> renderPos.getY() + areasOrigin.getY();
                };
//#endif
        return !layerFilter.contains(k);
    }

    private int getBlocksDataIndex(BlockPos pos) {
        return pos.getY() * size.getX() * size.getZ() + pos.getZ() * size.getX() + pos.getX();
    }

    @Override
    public FluidState getFluidState(BlockPos pos) {
        return getBlockState(pos).getFluidState();
    }

    @Override
//#if MC >= 11904
    public void playSeededSound(
//#else
    //$$ public void playSound(
//#endif
//#if MC >= 12108
            @Nullable Entity source,
//#else
            //$$ @Nullable Player source,
//#endif
            double x,
            double y,
            double z,
//#if MC >= 11904
            Holder<SoundEvent> sound,
//#else
            //$$ SoundEvent sound,
//#endif
            SoundSource category,
            float volume,
//#if MC >= 11904
            float pitch,
            long seed) {}

    @Override
    public void playSeededSound(
//#else
            //$$ float pitch) {}
//$$
    //$$ @Override
    //$$ public void playSound(
//#endif
//#if MC >= 12108
            @Nullable Entity source,
//#else
            //$$ @Nullable Player source,
//#endif
            Entity entity,
//#if MC >= 11904
            Holder<SoundEvent> sound,
//#else
            //$$ SoundEvent sound,
//#endif
            SoundSource category,
            float volume,
//#if MC >= 11904
            float pitch,
            long seed) {}
//#else
            //$$ float pitch) {}
//#endif

    @Override
//#if MC < 12104
    //$$ public String gatherChunkSourceStats() {
        //$$ return getClass().getSimpleName();
    //$$ }
//$$
    //$$ @Override
    //$$ public int getHeight() {
        //$$ return 384;
    //$$ }
//$$
    //$$ @Override
    //$$ public int getMinBuildHeight() {
        //$$ return 0;
    //$$ }
//$$
    //$$ @Override
    //$$ public LevelChunk getChunk(int chunkX, int chunkZ) {
        //$$ return null;
    //$$ }
//$$
    //$$ @Override
//#endif
//#if MC >= 11904 && MC < 12104
    //$$ public FeatureFlagSet enabledFeatures() {
        //$$ return FeatureFlags.DEFAULT_FLAGS;
    //$$ }
//$$
    //$$ @Override
//#endif
//#if MC < 12104
    //$$ public void sendBlockUpdated(
            //$$ BlockPos pos, BlockState oldState, BlockState newState, int flags) {}
//$$
    //$$ @Override
    //$$ public BlockGetter getLevel() {
        //$$ return this;
    //$$ }
//$$
    //$$ @Override
//#endif
//#if MC == 11701
    //$$ public TickList<Block> getBlockTicks() {
//#elseif MC >= 11904 && MC < 12104
    //$$ public LevelTickAccess<Block> getBlockTicks() {
//#endif
//#if MC < 12104
        //$$ return null;
    //$$ }
//$$
    //$$ @Override
//#endif
//#if MC == 11701
    //$$ public TickList<Fluid> getLiquidTicks() {
//#elseif MC >= 11904 && MC < 12104
    //$$ public LevelTickAccess<Fluid> getFluidTicks() {
//#endif
//#if MC < 12104
        //$$ return null;
    //$$ }
//$$
    //$$ @Override
    //$$ public ChunkSource getChunkSource() {
        //$$ return null;
    //$$ }
//$$
    //$$ @Override
    //$$ public void levelEvent(@Nullable Player player, int eventId, BlockPos pos, int data) {}
//$$
    //$$ @Override
//#endif
//#if MC >= 12104
    public void explode(
            @Nullable Entity entity,
            @Nullable DamageSource damageSource,
            @Nullable ExplosionDamageCalculator behavior,
//#elseif MC == 11701
    //$$ public void gameEvent(@Nullable Entity entity, GameEvent event, BlockPos pos) {}
//$$
    //$$ @Override
    //$$ public void addParticle(
            //$$ ParticleOptions parameters,
//#endif
//#if MC == 11701 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
            double x,
            double y,
            double z,
//#endif
//#if MC >= 12104
            float power,
            boolean createFire,
            ExplosionInteraction explosionSourceType,
            ParticleOptions smallParticle,
            ParticleOptions largeParticle,
//#elseif MC == 11701
            //$$ double velocityX,
            //$$ double velocityY,
            //$$ double velocityZ) {}
//#elseif MC >= 11904 && MC < 12101
    //$$ public void gameEvent(GameEvent event, Vec3 emitterPos, GameEvent.Context emitter) {}
//#endif
//#if MC >= 12110
            WeightedList<ExplosionParticleInfo> blockParticles,
//#endif
//#if MC >= 12104
            Holder<SoundEvent> soundEvent) {}

    @Override
//#endif
//#if MC >= 12104 && MC < 260400
    public String gatherChunkSourceStats() {
        return getClass().getSimpleName();
    }

    @Override
//#endif
//#if MC >= 12104
    public int getHeight() {
        return 384;
    }

    @Override
    public int getMinY() {
        return 0;
    }

    @Override
//#endif
//#if MC == 12104
    //$$ public LevelChunk getChunk(int chunkX, int chunkZ) {
        //$$ return null;
    //$$ }
//$$
    //$$ @Override
//#endif
//#if MC >= 12104
    public FeatureFlagSet enabledFeatures() {
        return FeatureFlags.DEFAULT_FLAGS;
    }

    @Override
    public void sendBlockUpdated(
            BlockPos pos, BlockState oldState, BlockState newState, int flags) {}

    @Override
//#endif
//#if MC >= 260102
    //$$ public @org.jspecify.annotations.Nullable LightChunk getChunkForLighting(int i, int j) {
        //$$ return null;
    //$$ }
//$$
    //$$ @Override
//#endif
//#if MC >= 12104
    public BlockGetter getLevel() {
        return this;
    }

    @Override
    public LevelTickAccess<Block> getBlockTicks() {
//#endif
//#if MC >= 12108
        return BlackholeTickAccess.emptyLevelList();
//#elseif MC == 12104
        //$$ return null;
//#endif
//#if MC >= 12104
    }

    @Override
    public LevelTickAccess<Fluid> getFluidTicks() {
//#endif
//#if MC >= 12108
        return BlackholeTickAccess.emptyLevelList();
//#elseif MC == 12104
        //$$ return null;
//#endif
//#if MC >= 12104
    }

    @Override
    public ChunkSource getChunkSource() {
//#endif
//#if MC >= 12108
        return fakeChunkManager;
    }

    @Override
    public void levelEvent(@Nullable Entity source, int eventId, BlockPos pos, int data) {}
//#elseif MC == 12104
        //$$ return null;
    //$$ }
//$$
    //$$ @Override
    //$$ public void levelEvent(@Nullable Player player, int eventId, BlockPos pos, int data) {}
//#endif
//#if MC >= 12104

    @Override
//#endif
//#if MC >= 12101
    public void gameEvent(Holder<GameEvent> event, Vec3 emitterPos, GameEvent.Context emitter) {}
//#endif

    @Override
    public List<? extends Player> players() {
        return List.of();
    }

//#if MC >= 12108
    @Override
    public WorldBorder getWorldBorder() {
        return worldBorder;
    }

//#endif
    private static class FakeLightingProvider extends LevelLightEngine {

        private final LayerLightEventListener FULL_BRIGHT_VIEW =
                new LayerLightEventListener() {
                    @Nullable
                    @Override
                    public DataLayer getDataLayerData(SectionPos pos) {
                        return null;
                    }

                    @Override
                    public int getLightValue(BlockPos pos) {
                        return 15;
                    }

                    @Override
                    public void checkBlock(BlockPos pos) {}
//#if MC < 12001
//$$
                    //$$ @Override
                    //$$ public void onBlockEmissionIncrease(BlockPos pos, int level) {}
//#endif

                    @Override
                    public boolean hasLightWork() {
                        return false;
                    }

                    @Override
//#if MC >= 12001
                    public int runLightUpdates() {
//#else
                    //$$ public int runUpdates(
                            //$$ int maxUpdateCount,
                            //$$ boolean doSkylight,
                            //$$ boolean skipEdgeLightPropagation) {
//#endif
                        return 15;
                    }

                    @Override
                    public void updateSectionStatus(SectionPos pos, boolean notReady) {}

                    @Override
//#if MC >= 12001
                    public void setLightEnabled(ChunkPos pos, boolean retainData) {}

                    @Override
                    public void propagateLightSources(ChunkPos chunkPos) {}
//#else
                    //$$ public void enableLightSources(ChunkPos pos, boolean retainData) {}
//#endif
                };

        public FakeLightingProvider(LightChunkGetter chunkProvider) {
            super(chunkProvider, false, false);
        }

        @Override
        public LayerLightEventListener getLayerListener(LightLayer lightType) {
            return FULL_BRIGHT_VIEW;
//#if MC >= 12108
        }
    }

    private class FakeChunkManager extends ChunkSource {

        private final Map<ChunkPos, FakeChunk> fakeChunks = new HashMap<>();

        @Nullable
        @Override
        public ChunkAccess getChunk(int x, int z, ChunkStatus leastStatus, boolean create) {
            ChunkPos chunkPos = new ChunkPos(x, z);
            return fakeChunks.computeIfAbsent(chunkPos, FakeChunk::new);
        }

        @Override
        public void tick(BooleanSupplier shouldKeepTicking, boolean tickChunks) {}

        @Override
        public String gatherStats() {
            return "FakeChunkManager";
        }

        @Override
        public int getLoadedChunksCount() {
            return 0;
        }

        @Override
        public LevelLightEngine getLightEngine() {
            return lightingProvider;
        }

        @Override
        public BlockGetter getLevel() {
            return WorldSchematicWrapper.this;
        }
    }

    private class FakeChunk extends ChunkAccess {

        private final BlockPos chunkOrigin;

        public FakeChunk(ChunkPos pos) {
            super(
                    pos,
                    new UpgradeData(new CompoundTag(), WorldSchematicWrapper.this),
                    WorldSchematicWrapper.this,
//#endif
//#if MC >= 12110
                    palettesFactory,
//#elseif MC == 12108
                    //$$ WorldSchematicWrapper.this.registryAccess().lookupOrThrow(Registries.BIOME),
//#endif
//#if MC >= 12108
                    0,
                    null,
                    null);
            chunkOrigin = pos.getWorldPosition();
        }

        @Nullable
        @Override
        public BlockState setBlockState(BlockPos pos, BlockState state, int flags) {
            return null;
        }

        @Override
        public void setBlockEntity(BlockEntity blockEntity) {}

        @Override
        public void addEntity(Entity entity) {}

        @Override
        public ChunkStatus getPersistedStatus() {
            return ChunkStatus.FULL;
        }

        @Override
        public void removeBlockEntity(BlockPos pos) {}

        @Nullable
        @Override
        public CompoundTag getBlockEntityNbtForSaving(
                BlockPos pos, HolderLookup.Provider registries) {
            BlockEntity blockEntity = getBlockEntity(pos);
            if (blockEntity != null) {
                CompoundTag nbtCompound = blockEntity.saveWithFullMetadata(registries);
                nbtCompound.putBoolean("keepPacked", false);
                return nbtCompound;
            }
            return null;
        }

        @Override
        public TickContainerAccess<Block> getBlockTicks() {
            return BlackholeTickAccess.emptyContainer();
        }

        @Override
        public TickContainerAccess<Fluid> getFluidTicks() {
            return BlackholeTickAccess.emptyContainer();
        }

        @Override
        public PackedTicks getTicksForSerialization(long time) {
            return new PackedTicks(List.of(), List.of());
        }

        @Nullable
        @Override
        public BlockEntity getBlockEntity(BlockPos pos) {
            return WorldSchematicWrapper.this.getBlockEntity(chunkOrigin.offset(pos));
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            return WorldSchematicWrapper.this.getBlockState(chunkOrigin.offset(pos));
        }

        @Override
        public FluidState getFluidState(BlockPos pos) {
            return WorldSchematicWrapper.this.getFluidState(chunkOrigin.offset(pos));
//#endif
        }
    }
}
