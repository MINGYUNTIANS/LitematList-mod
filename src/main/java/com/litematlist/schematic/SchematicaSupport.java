//#if MC < 260102
package com.litematlist.schematic;

import com.litematlist.LitematListMod;
import com.litematlist.LitematicReader;

import fi.dy.masa.litematica.schematic.LitematicaSchematic;
import fi.dy.masa.litematica.schematic.SchematicaSchematic;
import fi.dy.masa.litematica.schematic.container.LitematicaBlockStateContainer;
import fi.dy.masa.litematica.util.FileType;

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
 * .schematic（MCEdit/Schematica）格式的统一支持。
 * <p>
 * 该格式保存的是数字方块 ID + Data/AddBlocks，必须经 Litematica 的 {@link SchematicaSchematic}
 * 使用 DataFixer 转换为现代 BlockState。这里统一处理：
 * <ul>
 *     <li>材料统计：直接统计转换后的方块容器；</li>
 *     <li>3D 预览：把转换后的方块容器反射包装成 {@link LitematicaSchematic}。</li>
 * </ul>
 * 不再调用 {@code LitematicaSchematic.createFromFile(..., SCHEMATICA)} 或
 * {@code WorldUtils.convertSchematicaSchematicToLitematicaSchematic}，避免 Litematica
 * 在读取失败时弹出“无法在...下解析原理图”的红字提示。
 */
public final class SchematicaSupport {

    private SchematicaSupport() {}

    /** 是否为 .schematic 文件（仅按扩展名判断，避免触发 Litematica 的格式探测与提示） */
    public static boolean isSchematica(Path file) {
        return file != null && file.getFileName().toString().toLowerCase().endsWith(".schematic");
    }

    /** 读取 .schematic 并统计材料；失败返回空列表 */
    public static List<LitematicReader.MaterialEntry> readMaterials(Path file) {
        LitematicaBlockStateContainer container = readContainer(file);
        if (container == null) {
            return Collections.emptyList();
        }
        Map<Item, Integer> counts = new LinkedHashMap<>();
        countContainer(container, counts);
        return toEntries(counts);
    }

    /** 读取 .schematic 经 DataFixer 转换后的方块容器 */
    public static LitematicaBlockStateContainer readContainer(Path file) {
        try {
//#endif
//#if MC >= 12108 && MC < 260102
            SchematicaSchematic source = SchematicaSchematic.createFromFile(file);
//#elseif MC < 12108
            //$$ SchematicaSchematic source = SchematicaSchematic.createFromFile(file.toFile());
//#endif
//#if MC < 260102
            if (source == null) {
                LitematListMod.LOGGER.warn("[SchematicaSupport] 读取失败: {}", file);
                return null;
            }
            for (Field field : SchematicaSchematic.class.getDeclaredFields()) {
                if (LitematicaBlockStateContainer.class.isAssignableFrom(field.getType())) {
                    field.setAccessible(true);
                    LitematicaBlockStateContainer container =
                            (LitematicaBlockStateContainer) field.get(source);
                    if (container != null) {
                        return container;
                    }
                }
            }
            LitematListMod.LOGGER.warn("[SchematicaSupport] 方块容器为空: {}", file);
        } catch (Throwable t) {
            LitematListMod.LOGGER.warn("[SchematicaSupport] 读取异常: {}", file, t);
        }
        return null;
    }

    /**
     * 创建用于 3D 预览的 LitematicaSchematic：用转换后的方块容器填充一个空的原理图对象。
     * 只在客户端线程调用（预览加载路径）。
     */
    public static LitematicaSchematic createPreviewSchematic(Path file) {
        LitematicaBlockStateContainer container = readContainer(file);
        if (container == null) {
            return null;
        }
        LitematicaSchematic target = newEmptySchematic(file);
        if (target == null) {
            LitematListMod.LOGGER.warn("[SchematicaSupport] 无法创建空原理图: {}", file);
            return null;
        }
        try {
            Vec3i size = container.getSize();
            // 预览摄像机与体积判断都读取 metadata 的 enclosingSize，必须补上，否则尺寸为 0
            if (target.getMetadata() != null) {
                target.getMetadata().setEnclosingSize(size);
            }
            for (Field field : LitematicaSchematic.class.getDeclaredFields()) {
                if (!Map.class.isAssignableFrom(field.getType())) {
                    continue;
                }
                field.setAccessible(true);
                Object value = field.get(target);
                if (!(value instanceof Map)) {
                    continue;
                }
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
                    map.put("main", new BlockPos(size));
                }
            }

            return target;
        } catch (Throwable t) {
            LitematListMod.LOGGER.warn("[SchematicaSupport] 包装预览原理图失败: {}", file, t);
            return null;
        }
    }

    /** 通过反射创建空的 LitematicaSchematic（各版本构造器签名不同） */
    private static LitematicaSchematic newEmptySchematic(Path file) {
        for (Constructor<?> ctor : LitematicaSchematic.class.getDeclaredConstructors()) {
            Class<?>[] types = ctor.getParameterTypes();
            if (types.length == 3 && types[1] == CompoundTag.class && types[2] == FileType.class) {
                try {
                    ctor.setAccessible(true);
                    Object dir = types[0] == Path.class ? file : file.toFile();
                    return (LitematicaSchematic)
                            ctor.newInstance(dir, new CompoundTag(), FileType.SCHEMATICA_SCHEMATIC);
                } catch (Throwable ignored) {
                }
            }
        }
        for (Constructor<?> ctor : LitematicaSchematic.class.getDeclaredConstructors()) {
            Class<?>[] types = ctor.getParameterTypes();
            if (types.length == 2 && types[1] == FileType.class) {
                try {
                    ctor.setAccessible(true);
                    Object dir = types[0] == Path.class ? file : file.toFile();
                    return (LitematicaSchematic)
                            ctor.newInstance(dir, FileType.SCHEMATICA_SCHEMATIC);
                } catch (Throwable ignored) {
                }
            }
        }
        return null;
    }

    private static void countContainer(
            LitematicaBlockStateContainer container, Map<Item, Integer> counts) {
        Vec3i size = container.getSize();
        for (int y = 0; y < size.getY(); y++) {
            for (int z = 0; z < size.getZ(); z++) {
                for (int x = 0; x < size.getX(); x++) {
                    BlockState state = container.get(x, y, z);
                    if (state == null || state.isAir()) {
                        continue;
                    }
                    Item item = state.getBlock().asItem();
                    if (item != Items.AIR) {
                        counts.merge(item, 1, Integer::sum);
                    }
                }
            }
        }
    }

    private static List<LitematicReader.MaterialEntry> toEntries(Map<Item, Integer> counts) {
        List<LitematicReader.MaterialEntry> result = new ArrayList<>(counts.size());
        for (Map.Entry<Item, Integer> entry : counts.entrySet()) {
            Item item = entry.getKey();
            result.add(
                    new LitematicReader.MaterialEntry(
//#endif
//#if MC >= 12104 && MC < 260102
                            item, item.getName().getString(), entry.getValue()));
//#elseif MC < 12104
                            //$$ item, item.getDescription().getString(), entry.getValue()));
//#endif
//#if MC < 260102
        }
        return result;
    }
}
//#endif
