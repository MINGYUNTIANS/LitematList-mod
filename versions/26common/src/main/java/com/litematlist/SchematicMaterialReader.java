package com.litematlist;

import fi.dy.masa.litematica.schematic.LitematicaSchematic;
import fi.dy.masa.litematica.schematic.SchematicaSchematic;
import fi.dy.masa.litematica.schematic.container.LitematicaBlockStateContainer;
import fi.dy.masa.litematica.util.FileType;
import fi.dy.masa.litematica.util.WorldUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 非 .litematic 原理图（.schem / .nbt / .schematic）的材料统计。
 * .schem 与 .nbt 由 Litematica 直接读取；.schematic 优先走 Litematica 的转换，
 * 失败时反射读取 SchematicaSchematic 的方块容器，保证至少能生成材料列表。
 */
public final class SchematicMaterialReader {

    private SchematicMaterialReader() {
    }

    /** 该扩展名是否由本类负责解析 */
    public static boolean isSupported(Path filePath) {
        if (filePath == null) return false;
        FileType type = FileType.fromName(filePath.getFileName().toString());
        return type == FileType.SPONGE_SCHEMATIC
                || type == FileType.VANILLA_STRUCTURE
                || type == FileType.SCHEMATICA_SCHEMATIC;
    }

    public static List<LitematicReader.MaterialEntry> load(Path filePath) {
        if (filePath == null) return Collections.emptyList();
        try {
            FileType type = FileType.fromName(filePath.getFileName().toString());
            if (type == FileType.SCHEMATICA_SCHEMATIC) {
                return loadSchematica(filePath);
            }
            if (type == FileType.SPONGE_SCHEMATIC || type == FileType.VANILLA_STRUCTURE) {
                Path dir = filePath.toAbsolutePath().getParent();
                if (dir == null) return Collections.emptyList();
                LitematicaSchematic schematic = LitematicaSchematic.createFromFile(
                        dir, filePath.getFileName().toString(), type);
                return schematic != null ? countMaterials(schematic) : Collections.emptyList();
            }
        } catch (Exception e) {
            LitematListMod.LOGGER.error("[SchematicMaterialReader] 解析原理图失败: {}", filePath, e);
        }
        return Collections.emptyList();
    }

    private static List<LitematicReader.MaterialEntry> loadSchematica(Path filePath) {
        // 直接读取 SchematicaSchematic 经 DataFixer 转换后的方块容器，
        // 不调用 WorldUtils 转换，避免 Litematica 读取失败时弹出红字提示
        try {
            SchematicaSchematic schematic = SchematicaSchematic.createFromFile(filePath);
            if (schematic == null) return Collections.emptyList();
            LitematicaBlockStateContainer container = findBlockContainer(schematic);
            if (container == null) return Collections.emptyList();
            Map<Item, Integer> counts = new LinkedHashMap<>();
            countContainer(container, counts);
            return toEntries(counts);
        } catch (Throwable t) {
            LitematListMod.LOGGER.warn("[SchematicMaterialReader] 直接读取 Schematica 容器失败: {}", filePath, t);
            return Collections.emptyList();
        }
    }

    private static LitematicaBlockStateContainer findBlockContainer(SchematicaSchematic schematic) throws Exception {
        for (Field field : SchematicaSchematic.class.getDeclaredFields()) {
            if (LitematicaBlockStateContainer.class.isAssignableFrom(field.getType())) {
                field.setAccessible(true);
                return (LitematicaBlockStateContainer) field.get(schematic);
            }
        }
        return null;
    }

    /** .schematic 预览：把 DataFixer 转换后的方块容器包装成 LitematicaSchematic */
    public static LitematicaSchematic createPreviewSchematic(Path filePath) {
        try {
            SchematicaSchematic schematic = SchematicaSchematic.createFromFile(filePath);
            if (schematic == null) return null;
            LitematicaBlockStateContainer container = findBlockContainer(schematic);
            if (container == null) return null;
            LitematicaSchematic target = newEmptySchematic(filePath);
            if (target == null) return null;
            Vec3i size = container.getSize();
            // 预览摄像机与体积判断都读取 metadata 的 enclosingSize，必须补上，否则尺寸为 0
            if (target.getMetadata() != null) {
                target.getMetadata().setEnclosingSize(size);
            }
            for (Field field : LitematicaSchematic.class.getDeclaredFields()) {
                if (!Map.class.isAssignableFrom(field.getType())) continue;
                field.setAccessible(true);
                Object value = field.get(target);
                if (!(value instanceof Map)) continue;
                @SuppressWarnings("unchecked")
                Map<String, Object> map = (Map<String, Object>) value;
                String name = field.getName();
                if (name.equals("blockContainers")) {
                    map.put("main", container);
                } else if (name.contains("tileEntities")) {
                    map.put("main", new HashMap<>());
                } else if (name.contains("entities")) {
                    map.put("main", new ArrayList<>());
                } else if (name.contains("Positions")) {
                    map.put("main", BlockPos.ZERO);
                } else if (name.contains("Sizes")) {
                    map.put("main", new BlockPos(size.getX(), size.getY(), size.getZ()));
                }
            }
            LitematListMod.LOGGER.info("[SchematicMaterialReader] 已构造 .schematic 预览: {} ({}x{}x{})",
                    filePath, size.getX(), size.getY(), size.getZ());
            return target;
        } catch (Throwable t) {
            LitematListMod.LOGGER.warn("[SchematicMaterialReader] .schematic 预览包装失败: {}", filePath, t);
            return null;
        }
    }

    private static LitematicaSchematic newEmptySchematic(Path filePath) {
        for (Constructor<?> ctor : LitematicaSchematic.class.getDeclaredConstructors()) {
            Class<?>[] types = ctor.getParameterTypes();
            if (types.length == 3 && types[1] == CompoundTag.class && types[2] == FileType.class) {
                try {
                    ctor.setAccessible(true);
                    return (LitematicaSchematic) ctor.newInstance(filePath, new CompoundTag(), FileType.SCHEMATICA_SCHEMATIC);
                } catch (Throwable ignored) {
                }
            }
        }
        return null;
    }

    private static List<LitematicReader.MaterialEntry> countMaterials(LitematicaSchematic schematic) {
        Map<Item, Integer> counts = new LinkedHashMap<>();
        for (String area : schematic.getAreas().keySet()) {
            LitematicaBlockStateContainer container = schematic.getSubRegionContainer(area);
            if (container == null) continue;
            countContainer(container, counts);
        }
        return toEntries(counts);
    }

    private static void countContainer(LitematicaBlockStateContainer container, Map<Item, Integer> counts) {
        Vec3i size = container.getSize();
        for (int y = 0; y < size.getY(); y++) {
            for (int z = 0; z < size.getZ(); z++) {
                for (int x = 0; x < size.getX(); x++) {
                    BlockState state = container.get(x, y, z);
                    if (state == null || state.isAir()) continue;
                    Item item = state.getBlock().asItem();
                    if (item == Items.AIR) continue;
                    counts.merge(item, 1, Integer::sum);
                }
            }
        }
    }

    private static List<LitematicReader.MaterialEntry> toEntries(Map<Item, Integer> counts) {
        List<LitematicReader.MaterialEntry> result = new ArrayList<>(counts.size());
        for (Map.Entry<Item, Integer> entry : counts.entrySet()) {
            Item item = entry.getKey();
            result.add(new LitematicReader.MaterialEntry(item,
                    item.getName(new net.minecraft.world.item.ItemStack(item)).getString(), entry.getValue()));
        }
        return result;
    }
}
