//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
package com.litematlist;

import fi.dy.masa.litematica.schematic.LitematicaSchematic;
import fi.dy.masa.litematica.schematic.container.LitematicaBlockStateContainer;
import fi.dy.masa.litematica.util.FileType;
import net.minecraft.block.BlockState;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.util.math.Vec3i;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * .schem / .nbt / .schematic 的材料统计入口。
 * .schem 与 .nbt 由 Litematica 直接读取；.schematic 交给 {@link SchematicaSupport}
 * 直接使用 DataFixer 转换后的方块容器，避免触发 Litematica 的失败提示。
 */
public final class SchematicMaterialReader {

    private SchematicMaterialReader() {
    }

    /** 该扩展名是否由本类负责解析 */
    public static boolean isSupported(Path filePath) {
        if (filePath == null) return false;
        if (SchematicaSupport.isSchematica(filePath)) return true;
//#if MC == 12108 || MC == 12110 || MC == 12111
        FileType type = FileType.fromName(filePath.getFileName().toString());
//#else
//$$        FileType type = FileType.fromFile(filePath.toFile());
//#endif
        return type == FileType.SPONGE_SCHEMATIC || type == FileType.VANILLA_STRUCTURE;
    }

    public static List<LitematicReader.MaterialEntry> load(Path filePath) {
        if (filePath == null) return Collections.emptyList();
        if (SchematicaSupport.isSchematica(filePath)) {
            return SchematicaSupport.readMaterials(filePath);
        }
        try {
//#if MC == 12108 || MC == 12110 || MC == 12111
            FileType type = FileType.fromName(filePath.getFileName().toString());
//#else
//$$            FileType type = FileType.fromFile(filePath.toFile());
//#endif
            if (type == FileType.SPONGE_SCHEMATIC || type == FileType.VANILLA_STRUCTURE) {
                Path parent = filePath.toAbsolutePath().getParent();
                if (parent == null) return Collections.emptyList();
//#if MC == 12108 || MC == 12110 || MC == 12111
                LitematicaSchematic schematic = LitematicaSchematic.createFromFile(
                        parent, filePath.getFileName().toString(), type);
//#else
//$$                LitematicaSchematic schematic = LitematicaSchematic.createFromFile(
//$$                        parent.toFile(), filePath.getFileName().toString(), type);
//#endif
                return schematic != null ? countMaterials(schematic) : Collections.emptyList();
            }
        } catch (Exception e) {
            LitematListMod.LOGGER.error("[SchematicMaterialReader] 解析原理图失败: {}", filePath, e);
        }
        return Collections.emptyList();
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
            result.add(new LitematicReader.MaterialEntry(item, item.getName().getString(), entry.getValue()));
        }
        return result;
    }
}
//#endif
