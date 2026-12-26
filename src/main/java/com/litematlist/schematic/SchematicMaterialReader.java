package com.litematlist.schematic;

import com.litematlist.LitematListMod;
import com.litematlist.LitematicReader;

import fi.dy.masa.litematica.schematic.LitematicaSchematic;
//#if MC >= 260102
//$$ import fi.dy.masa.litematica.schematic.SchematicaSchematic;
//#endif
import fi.dy.masa.litematica.schematic.container.LitematicaBlockStateContainer;
import fi.dy.masa.litematica.util.FileType;

//#if MC >= 260102
//$$ import net.minecraft.core.BlockPos;
//#endif
import net.minecraft.core.Vec3i;
//#if MC >= 260102
//$$ import net.minecraft.nbt.CompoundTag;
//#endif
import net.minecraft.world.item.Item;
//#if MC >= 260102
//$$ import net.minecraft.world.item.ItemStack;
//#endif
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;

//#if MC >= 260102
//$$ import java.lang.reflect.Constructor;
//$$ import java.lang.reflect.Field;
//#endif
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
//#if MC >= 260102
//$$ import java.util.HashMap;
//#endif
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

//#if MC < 260102
/**
 * .schem / .nbt / .schematic 的材料统计入口。
 * .schem 与 .nbt 由 Litematica 直接读取；.schematic 交给 {@link SchematicaSupport}
 * 直接使用 DataFixer 转换后的方块容器，避免触发 Litematica 的失败提示。
 */
//#else
//$$ /**
 //$$ * 非 .litematic 原理图（.schem / .nbt / .schematic）的材料统计。
 //$$ * .schem 与 .nbt 由 Litematica 直接读取；.schematic 优先走 Litematica 的转换，
 //$$ * 失败时反射读取 SchematicaSchematic 的方块容器，保证至少能生成材料列表。
 //$$ */
//#endif
public final class SchematicMaterialReader {

    private SchematicMaterialReader() {}

    public static boolean isSupported(Path filePath) {
        if (filePath == null) return false;
//#if MC < 260102
        if (SchematicaSupport.isSchematica(filePath)) return true;
//#endif
//#if MC >= 12106
        FileType type = FileType.fromName(filePath.getFileName().toString());
//#else
        //$$ FileType type = FileType.fromFile(filePath.toFile());
//#endif
//#if MC < 260102
        return type == FileType.SPONGE_SCHEMATIC || type == FileType.VANILLA_STRUCTURE;
//#else
        //$$ return type == FileType.SPONGE_SCHEMATIC
                //$$ || type == FileType.VANILLA_STRUCTURE
                //$$ || type == FileType.SCHEMATICA_SCHEMATIC;
//#endif
    }

    public static List<LitematicReader.MaterialEntry> load(Path filePath) {
        if (filePath == null) return Collections.emptyList();
//#if MC < 260102
        if (SchematicaSupport.isSchematica(filePath)) {
            return SchematicaSupport.readMaterials(filePath);
        }
//#endif
        try {
//#if MC >= 12106
            FileType type = FileType.fromName(filePath.getFileName().toString());
//#else
            //$$ FileType type = FileType.fromFile(filePath.toFile());
//#endif
//#if MC >= 260102
            //$$ if (type == FileType.SCHEMATICA_SCHEMATIC) {
                //$$ return loadSchematica(filePath);
            //$$ }
//#endif
            if (type == FileType.SPONGE_SCHEMATIC || type == FileType.VANILLA_STRUCTURE) {
//#if MC < 260102
                Path parent = filePath.toAbsolutePath().getParent();
                if (parent == null) return Collections.emptyList();
//#else
                //$$ Path dir = filePath.toAbsolutePath().getParent();
                //$$ if (dir == null) return Collections.emptyList();
//#endif
                LitematicaSchematic schematic =
                        LitematicaSchematic.createFromFile(
//#if MC >= 12106 && MC < 260102
                                parent, filePath.getFileName().toString(), type);
//#elseif MC < 12106
                                //$$ parent.toFile(), filePath.getFileName().toString(), type);
//#else
                                //$$ dir, filePath.getFileName().toString(), type);
//#endif
                return schematic != null ? countMaterials(schematic) : Collections.emptyList();
            }
        } catch (Exception e) {
            LitematListMod.LOGGER.error("[SchematicMaterialReader] 解析原理图失败: {}", filePath, e);
        }
        return Collections.emptyList();
//#if MC >= 260102
    //$$ }
//$$
    //$$ private static List<LitematicReader.MaterialEntry> loadSchematica(Path filePath) {
        //$$ // 直接读取 SchematicaSchematic 经 DataFixer 转换后的方块容器，
        //$$ // 不调用 WorldUtils 转换，避免 Litematica 读取失败时弹出红字提示
        //$$ try {
            //$$ SchematicaSchematic schematic = SchematicaSchematic.createFromFile(filePath);
            //$$ if (schematic == null) return Collections.emptyList();
            //$$ LitematicaBlockStateContainer container = findBlockContainer(schematic);
            //$$ if (container == null) return Collections.emptyList();
            //$$ Map<Item, Integer> counts = new LinkedHashMap<>();
            //$$ countContainer(container, counts);
            //$$ return toEntries(counts);
        //$$ } catch (Throwable t) {
            //$$ LitematListMod.LOGGER.warn(
                    //$$ "[SchematicMaterialReader] 直接读取 Schematica 容器失败: {}", filePath, t);
            //$$ return Collections.emptyList();
        //$$ }
    //$$ }
//$$
    //$$ private static LitematicaBlockStateContainer findBlockContainer(SchematicaSchematic schematic)
            //$$ throws Exception {
        //$$ for (Field field : SchematicaSchematic.class.getDeclaredFields()) {
            //$$ if (LitematicaBlockStateContainer.class.isAssignableFrom(field.getType())) {
                //$$ field.setAccessible(true);
                //$$ return (LitematicaBlockStateContainer) field.get(schematic);
            //$$ }
        //$$ }
        //$$ return null;
    //$$ }
//$$
    //$$ /** .schematic 预览：把 DataFixer 转换后的方块容器包装成 LitematicaSchematic */
    //$$ public static LitematicaSchematic createPreviewSchematic(Path filePath) {
        //$$ try {
            //$$ SchematicaSchematic schematic = SchematicaSchematic.createFromFile(filePath);
            //$$ if (schematic == null) return null;
            //$$ LitematicaBlockStateContainer container = findBlockContainer(schematic);
            //$$ if (container == null) return null;
            //$$ LitematicaSchematic target = newEmptySchematic(filePath);
            //$$ if (target == null) return null;
            //$$ Vec3i size = container.getSize();
            //$$ // 预览摄像机与体积判断都读取 metadata 的 enclosingSize，必须补上，否则尺寸为 0
            //$$ if (target.getMetadata() != null) {
                //$$ target.getMetadata().setEnclosingSize(size);
            //$$ }
            //$$ for (Field field : LitematicaSchematic.class.getDeclaredFields()) {
                //$$ if (!Map.class.isAssignableFrom(field.getType())) continue;
                //$$ field.setAccessible(true);
                //$$ Object value = field.get(target);
                //$$ if (!(value instanceof Map)) continue;
                //$$ @SuppressWarnings("unchecked")
                //$$ Map<String, Object> map = (Map<String, Object>) value;
                //$$ String name = field.getName();
                //$$ if (name.equals("blockContainers")) {
                    //$$ map.put("main", container);
                //$$ } else if (name.contains("tileEntities")) {
                    //$$ map.put("main", new HashMap<>());
                //$$ } else if (name.contains("entities")) {
                    //$$ map.put("main", new ArrayList<>());
                //$$ } else if (name.contains("Positions")) {
                    //$$ map.put("main", BlockPos.ZERO);
                //$$ } else if (name.contains("Sizes")) {
                    //$$ map.put("main", new BlockPos(size.getX(), size.getY(), size.getZ()));
                //$$ }
            //$$ }
//$$
            //$$ return target;
        //$$ } catch (Throwable t) {
            //$$ LitematListMod.LOGGER.warn(
                    //$$ "[SchematicMaterialReader] .schematic 预览包装失败: {}", filePath, t);
            //$$ return null;
        //$$ }
    //$$ }
//$$
    //$$ private static LitematicaSchematic newEmptySchematic(Path filePath) {
        //$$ for (Constructor<?> ctor : LitematicaSchematic.class.getDeclaredConstructors()) {
            //$$ Class<?>[] types = ctor.getParameterTypes();
            //$$ if (types.length == 3 && types[1] == CompoundTag.class && types[2] == FileType.class) {
                //$$ try {
                    //$$ ctor.setAccessible(true);
                    //$$ return (LitematicaSchematic)
                            //$$ ctor.newInstance(
                                    //$$ filePath, new CompoundTag(), FileType.SCHEMATICA_SCHEMATIC);
                //$$ } catch (Throwable ignored) {
                //$$ }
            //$$ }
        //$$ }
        //$$ return null;
//#endif
    }

    private static List<LitematicReader.MaterialEntry> countMaterials(
            LitematicaSchematic schematic) {
        Map<Item, Integer> counts = new LinkedHashMap<>();
        for (String area : schematic.getAreas().keySet()) {
            LitematicaBlockStateContainer container = schematic.getSubRegionContainer(area);
            if (container == null) continue;
            countContainer(container, counts);
        }
        return toEntries(counts);
    }

    private static void countContainer(
            LitematicaBlockStateContainer container, Map<Item, Integer> counts) {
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
            result.add(
                    new LitematicReader.MaterialEntry(
//#if MC >= 12104 && MC < 260102
                            item, item.getName().getString(), entry.getValue()));
//#elseif MC < 12104
                            //$$ item, item.getDescription().getString(), entry.getValue()));
//#else
                            //$$ item, item.getName(new ItemStack(item)).getString(), entry.getValue()));
//#endif
        }
        return result;
    }
}
