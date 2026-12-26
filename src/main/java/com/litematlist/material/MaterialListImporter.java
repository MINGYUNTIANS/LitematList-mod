package com.litematlist.material;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.litematlist.LitematicReader;
import com.mojang.brigadier.StringReader;

//#if MC != 11701
import net.minecraft.client.Minecraft;
//#endif
//#if MC >= 260102
//$$ import net.minecraft.commands.arguments.item.ItemInput;
//#endif
import net.minecraft.commands.arguments.item.ItemParser;
//#if MC == 11701
//$$ import net.minecraft.core.Registry;
//#elseif MC >= 260102
//$$ import net.minecraft.core.Holder;
//#endif
//#if MC != 11701
import net.minecraft.core.registries.BuiltInRegistries;
//#endif
//#if MC >= 11904 && MC < 12101
//$$ import net.minecraft.core.registries.Registries;
//#endif
//#if MC < 12111
import net.minecraft.resources.ResourceLocation;
//#else
//$$ import net.minecraft.resources.Identifier;
//#endif
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MaterialListImporter {

    private static final Logger LOGGER =
            LoggerFactory.getLogger("litematlist.MaterialListImporter");
    private static final Gson GSON = new Gson();

    public record ImportResult(
            String schematicName,
            List<LitematicReader.MaterialEntry> materials,
            int totalItems,
            int totalMissing) {}

    /**
     * 预览信息（不完整解析，仅获取名称和统计）
     */
    public record PreviewInfo(String schematicName, int totalItems, int totalMissing) {}

    public static ImportResult importFromFile(Path filePath) {
        return load(filePath, isJson(filePath));
    }

    public static ImportResult importFromJson(Path filePath) {
        return load(filePath, true);
    }

    public static PreviewInfo parsePreview(Path filePath) {
        return preview(filePath, isJson(filePath));
    }

    public static PreviewInfo parseJsonPreview(Path filePath) {
        return preview(filePath, true);
    }

    private static boolean isJson(Path filePath) {
        return filePath.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".json");
    }

    private static MaterialTable readTable(Path filePath, boolean json) throws IOException {
        String filename = filePath.getFileName().toString();
        if (json) return MaterialJson.read(readJsonRoot(filePath), filename);
        try (BufferedReader input = Files.newBufferedReader(filePath, StandardCharsets.UTF_8)) {
            return filename.toLowerCase(Locale.ROOT).endsWith(".csv")
                    ? MaterialTable.readCsv(input, filename)
                    : MaterialTable.readTxt(input, filename);
        }
    }

    private static PreviewInfo preview(Path filePath, boolean json) {
        try {
            MaterialTable table = readTable(filePath, json);
            if (table.rows().isEmpty()) return null;
            int total = 0;
            int missing = 0;
            for (MaterialTable.Row row : table.rows()) {
                total = Math.addExact(total, row.total());
                missing = Math.addExact(missing, row.missing());
            }
            return new PreviewInfo(table.name(), total, missing);
        } catch (Exception e) {
            LOGGER.debug("无法预览材料列表: {}", filePath, e);
            return null;
        }
    }

    private static ImportResult load(Path filePath, boolean json) {
        try {
            MaterialTable table = readTable(filePath, json);
            List<LitematicReader.MaterialEntry> materials = resolve(table, json);
            if (materials.isEmpty()) return null;
            int total = 0;
            int missing = 0;
            for (LitematicReader.MaterialEntry material : materials) {
                total = Math.addExact(total, material.totalCount());
                missing = Math.addExact(missing, material.missingCount());
            }
            return new ImportResult(table.name(), materials, total, missing);
        } catch (Exception e) {
            LOGGER.error("导入材料列表失败: {}", filePath, e);
            return null;
        }
    }

    private record MaterialKey(Item item, String exactId) {}

    private static List<LitematicReader.MaterialEntry> resolve(MaterialTable table, boolean json) {
        Map<MaterialKey, MaterialTable.Row> counts = new LinkedHashMap<>();
        Map<String, ItemStack> stacks = new HashMap<>();
        for (MaterialTable.Row row : table.rows()) {
            String name = row.item();
            String base = baseItemIdOf(name);
            String exactId = null;
            Item item;
            if (!base.equals(name)) {
                ItemStack stack =
                        stacks.computeIfAbsent(name, MaterialListImporter::parseExactItemStack);
                if (stack != null && !stack.isEmpty()) {
                    item = stack.getItem();
                    exactId = name;
                } else {
                    // 旧 JSON 的组件在当前版本无法解码时仍保留基础物品需求。
                    item = findItem(json ? base : name);
                }
            } else {
                item = findItem(name);
            }
            if (item == Items.AIR) {
                LOGGER.warn("跳过未匹配物品: '{}'", name);
                continue;
            }
            counts.merge(
                    new MaterialKey(item, exactId),
                    row,
                    (a, b) ->
                            new MaterialTable.Row(
                                    a.item(),
                                    Math.addExact(a.total(), b.total()),
                                    Math.addExact(a.missing(), b.missing())));
        }

        List<LitematicReader.MaterialEntry> materials = new ArrayList<>();
        counts.forEach(
                (key, row) -> {
                    Item item = key.item();
                    if (key.exactId() == null) {
                        materials.add(
                                new LitematicReader.MaterialEntry(
                                        item,
//#if MC >= 12104 && MC < 260102
                                        item.getName().getString(),
//#elseif MC < 12104
                                        //$$ item.getDescription().getString(),
//#elseif MC == 260102
                                        //$$ item.getName(new ItemStack(item)).getString(),
//#else
                                        //$$ new ItemStack(item).getHoverName().getString(),
//#endif
                                        row.total(),
                                        row.missing()));
                    } else {
                        ItemStack stack = stacks.get(key.exactId()).copy();
                        stack.setCount(row.total());
                        materials.add(
                                new LitematicReader.MaterialEntry(
                                        item, key.exactId(), row.total(), row.missing(), stack));
                    }
                });
        materials.sort((a, b) -> Integer.compare(b.totalCount(), a.totalCount()));
        return materials;
    }

    /**
     * 读取 JSON 根元素。早期版本导出时未对物品ID内的引号转义，
     * 导致 JSON 语法非法；此处先按标准解析，失败时按行修复后再解析。
     */
    private static JsonElement readJsonRoot(Path filePath) {
        String content;
        try {
            content = new String(Files.readAllBytes(filePath), StandardCharsets.UTF_8);
        } catch (Exception e) {
            LOGGER.error("读取 JSON 文件失败: {}", filePath, e);
            return null;
        }
        try {
            JsonElement root = GSON.fromJson(content, JsonElement.class);
            if (root != null && root.isJsonNull() == false) {
                return root;
            }
        } catch (Exception ignored) {

        }
        try {
            JsonElement root = GSON.fromJson(repairMalformedJson(content), JsonElement.class);
            if (root != null && root.isJsonNull() == false) {

                return root;
            }
        } catch (Exception e) {
            LOGGER.error("JSON 解析失败: {}", filePath, e);
        }
        return null;
    }

    /** 逐行修复 Item 值中未转义的双引号（精确物品ID）。 */
    private static String repairMalformedJson(String content) {
        String[] lines = content.split("\n", -1);
        StringBuilder sb = new StringBuilder(content.length() + 256);
        for (int i = 0; i < lines.length; i++) {
            if (i > 0) sb.append('\n');
            sb.append(repairItemLine(lines[i]));
        }
        return sb.toString();
    }

    private static String repairItemLine(String line) {
        String key = "\"Item\": \"";
        int keyIdx = line.indexOf(key);
        if (keyIdx < 0) return line;
        int valueStart = keyIdx + key.length();
        int totalIdx = line.lastIndexOf("\", \"Total\":");
        if (totalIdx <= valueStart) return line;
        String value = line.substring(valueStart, totalIdx);
        return line.substring(0, valueStart)
                + MaterialListExporter.jsonEscape(value)
                + line.substring(totalIdx);
    }

    /** 精确物品ID（id[组件...] / id{...}）取其基础物品ID部分。 */
    private static String baseItemIdOf(String exactId) {
        int end = exactId.length();
        int bracket = exactId.indexOf('[');
        int brace = exactId.indexOf('{');
        if (bracket >= 0) end = Math.min(end, bracket);
        if (brace >= 0) end = Math.min(end, brace);
        return exactId.substring(0, end);
    }

//#if MC >= 11904 && MC < 260102
    /** 用原版 ItemStringReader 将精确物品ID解码为 ItemStack（含数据组件）；失败返回 null。 */
//#elseif MC == 11701
    //$$ /** 用原版 ItemStringReader 将精确物品ID解码为 ItemStack（含 NBT）；失败返回 null。 */
//#else
    //$$ /**
     //$$ * 用原版 ItemParser 将精确物品ID解码为 ItemStack（含数据组件）；失败返回 null。
     //$$ * 26.x mojmap 对应 yarn 的 ItemStringReader：ItemParser(HolderLookup.Provider).parse(StringReader)
     //$$ * 返回 ItemInput，再 createItemStack(int) 得到带组件的物品栈。
     //$$ */
//#endif
    private static ItemStack parseExactItemStack(String exactId) {
//#if MC != 11701
        Minecraft client = Minecraft.getInstance();
        if (client == null || client.level == null) return null;
//#endif
        try {
//#if MC >= 12101 && MC < 260102
            ItemParser reader = new ItemParser(client.level.registryAccess());
            ItemParser.ItemResult result = reader.parse(new StringReader(exactId));
//#elseif MC == 11701
            //$$ ItemParser reader = new ItemParser(new StringReader(exactId), true);
            //$$ reader.parse();
            //$$ ItemStack stack = new ItemStack(reader.getItem());
            //$$ if (reader.getNbt() != null) stack.setTag(reader.getNbt());
//#elseif MC >= 11904 && MC < 12101
            //$$ ItemParser.ItemResult result =
                    //$$ ItemParser.parseForItem(
                            //$$ client.level.registryAccess().lookupOrThrow(Registries.ITEM),
                            //$$ new StringReader(exactId));
//#endif
//#if MC >= 11904 && MC < 260102
            ItemStack stack = new ItemStack(result.item());
//#endif
//#if MC >= 12101 && MC < 260102
            stack.applyComponentsAndValidate(result.components());
//#elseif MC >= 11904 && MC < 12101
            //$$ stack.setTag(result.nbt());
//#endif
//#if MC < 260102
            return stack;
//#else
            //$$ ItemParser parser = new ItemParser(client.level.registryAccess());
            //$$ ItemInput input = parser.parse(new StringReader(exactId));
            //$$ return input.createItemStack(1);
//#endif
        } catch (Exception e) {
            LOGGER.debug("精确物品ID解码失败: {} ({})", exactId, e.getMessage());
            return null;
        }
    }

    private static Map<String, Item> itemByNameCache = null;

    private static void ensureItemCache() {
        if (itemByNameCache != null) return;
        itemByNameCache = new HashMap<>();
//#if MC != 11701
        for (Item item : BuiltInRegistries.ITEM) {
//#else
        //$$ for (Item item : Registry.ITEM) {
//#endif
            if (item == Items.AIR) continue;
            // 使用 getName().getString() 获取翻译后的显示名称（最可靠的方式）
//#if MC >= 12104 && MC < 260102
            String name = item.getName().getString();
//#elseif MC < 12104
            //$$ String name = item.getDescription().getString();
//#elseif MC == 260102
            //$$ String name = item.getName(new ItemStack(item)).getString();
//#else
            //$$ String name = new ItemStack(item).getHoverName().getString();
//#endif
            if (name != null && !name.isEmpty()) {
                itemByNameCache.putIfAbsent(name, item);
            }
            // 同时用 registry path 作为英文名/ID 匹配的 fallback
//#if MC >= 11904 && MC < 12111
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
//#elseif MC == 11701
            //$$ ResourceLocation id = Registry.ITEM.getKey(item);
//#else
            //$$ Identifier id = BuiltInRegistries.ITEM.getKey(item);
//#endif
            if (id != null) {
                String path = id.getPath().replace('_', ' ');
                itemByNameCache.putIfAbsent(path, item);
            }
        }
    }

    /**
     * 根据物品名（中文或英文）查找 Item。
     */
    private static Item findItem(String name) {
//#if MC < 12111
        ResourceLocation id = ResourceLocation.tryParse(name);
//#else
        //$$ Identifier id = Identifier.tryParse(name);
//#endif
        if (id != null) {
//#if MC >= 12104 && MC < 260102
            Item item = BuiltInRegistries.ITEM.getValue(id);
//#elseif MC == 11701
            //$$ Item item = Registry.ITEM.get(id);
//#elseif MC >= 11904 && MC < 12104
            //$$ Item item = BuiltInRegistries.ITEM.get(id);
//#else
            //$$ Item item = BuiltInRegistries.ITEM.get(id).map(Holder::value).orElse(Items.AIR);
//#endif
            if (item != Items.AIR) return item;
        }
        ensureItemCache();
        Item byName = itemByNameCache.get(name);
        if (byName != null) return byName;
//#if MC < 12111
        id =
                ResourceLocation.tryParse(
                        "minecraft:" + name.toLowerCase(Locale.ROOT).replace(' ', '_'));
//#endif
//#if MC == 11701
        //$$ if (id != null) return Registry.ITEM.get(id);
//#elseif MC >= 11904 && MC < 12104
        //$$ if (id != null) return BuiltInRegistries.ITEM.get(id);
//#elseif MC >= 12111
        //$$ id = Identifier.tryParse("minecraft:" + name.toLowerCase(Locale.ROOT).replace(' ', '_'));
//#endif
//#if MC >= 12104 && MC < 260102
        if (id != null) return BuiltInRegistries.ITEM.getValue(id);
//#elseif MC >= 260102
        //$$ if (id != null) return BuiltInRegistries.ITEM.get(id).map(Holder::value).orElse(Items.AIR);
//#endif
        return Items.AIR;
    }
}
