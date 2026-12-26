package com.litematlist.schematic;

//#if MC >= 12101
import fi.dy.masa.malilib.util.nbt.NbtUtils;
//#else
//$$ import com.litematlist.LitematicReader;
//#endif

import net.minecraft.nbt.ByteArrayTag;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.ShortTag;
import net.minecraft.nbt.Tag;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
//#if MC >= 12108
import java.util.Optional;
//#endif

/**
 * 诊断工具：分析 example 目录下的投影文件 NBT 结构。
 * 运行方式: gradlew runNbtAnalyzer
 */
public class NbtAnalyzer {

    public static void main(String[] args) throws Exception {
        Path[] dirs = {Path.of("build", "example"), Path.of("build", "example", "no2")};
        for (Path dir : dirs) {
            if (!Files.exists(dir)) {
                System.out.println("WARNING: directory not found: " + dir);
                continue;
            }
            try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir, "*.litematic")) {
                for (Path file : stream) {
                    System.out.println("\n========================================");
                    System.out.println(
                            "=== " + dir.getFileName() + "/" + file.getFileName() + " ===");
                    System.out.println("File size: " + Files.size(file) + " bytes");
                    analyzeFile(file);
                }
            }
        }
    }

    private static void analyzeFile(Path filePath) {
        try {
//#if MC >= 12101
            CompoundTag rootTag = NbtUtils.readNbtFromFileAsPath(filePath);
//#else
            //$$ CompoundTag rootTag = LitematicReader.readNbtFile(filePath);
//#endif
            if (rootTag == null) {
//#if MC >= 12101
                System.out.println("  ERROR: NbtUtils.readNbtFromFileAsPath returned null");
//#else
                //$$ System.out.println("  ERROR: readNbtFile returned null");
//#endif
                try {
                    byte[] raw = Files.readAllBytes(filePath);
                    System.out.println(
                            "  Raw first 4 bytes: "
                                    + String.format(
                                            "%02X %02X %02X %02X",
                                            raw[0] & 0xFF,
                                            raw[1] & 0xFF,
                                            raw[2] & 0xFF,
                                            raw[3] & 0xFF));
                    boolean isGzip = (raw[0] & 0xFF) == 0x1F && (raw[1] & 0xFF) == 0x8B;
                    System.out.println("  Is GZIP: " + isGzip);
                } catch (IOException e) {
                    System.out.println("  Cannot read raw bytes: " + e.getMessage());
                }
                return;
            }

//#if MC >= 12108
            System.out.println("  Top-level keys: " + rootTag.keySet());
//#else
            //$$ System.out.println("  Top-level keys: " + rootTag.getAllKeys());
//#endif

            if (rootTag.contains("Version")) {
//#if MC >= 12108
                System.out.println("  Version: " + rootTag.getInt("Version").orElse(-1));
//#else
                //$$ System.out.println("  Version: " + rootTag.getInt("Version"));
//#endif
            } else {
                System.out.println("  Version: MISSING");
            }

            // MinecraftDataVersion
            if (rootTag.contains("MinecraftDataVersion")) {
                System.out.println(
//#if MC >= 12108
                        "  MinecraftDataVersion: "
                                + rootTag.getInt("MinecraftDataVersion").orElse(-1));
//#else
                        //$$ "  MinecraftDataVersion: " + rootTag.getInt("MinecraftDataVersion"));
//#endif
            } else {
                System.out.println("  MinecraftDataVersion: MISSING");
            }

            if (rootTag.contains("SubVersion")) {
//#if MC < 12108
                //$$ System.out.println("  SubVersion: " + rootTag.getInt("SubVersion"));
            //$$ }
//$$
//#endif
//#if MC < 12101
            //$$ if (rootTag.contains("Metadata")) {
                //$$ CompoundTag meta = rootTag.getCompound("Metadata");
//#elseif MC >= 12101 && MC < 12108
            //$$ CompoundTag meta = rootTag.getCompound("Metadata");
            //$$ if (meta != null) {
//#endif
//#if MC < 12108
                //$$ System.out.println("  Metadata keys: " + meta.getAllKeys());
//#endif
//#if MC >= 12108
                System.out.println("  SubVersion: " + rootTag.getInt("SubVersion").orElse(-1));
            }

            Optional<CompoundTag> metaOpt = rootTag.getCompound("Metadata");
            if (metaOpt.isPresent()) {
                CompoundTag meta = metaOpt.get();
                System.out.println("  Metadata keys: " + meta.keySet());
//#elseif MC < 12101
                //$$ if (meta.contains("EnclosingSize")) {
                    //$$ CompoundTag size = meta.getCompound("EnclosingSize");
                    //$$ System.out.println(
                            //$$ "  Metadata.EnclosingSize: "
                                    //$$ + size.getInt("x")
                                    //$$ + "x"
                                    //$$ + size.getInt("y")
                                    //$$ + "x"
                                    //$$ + size.getInt("z"));
                //$$ } else {
                    //$$ System.out.println("  Metadata.EnclosingSize: MISSING");
                //$$ }
                //$$ if (meta.contains("Name")) {
                    //$$ System.out.println("  Metadata.Name: " + meta.getString("Name"));
//#else
                //$$ CompoundTag enclosingSize = meta.getCompound("EnclosingSize");
//#endif
//#if MC >= 12101
                System.out.println(
                        "  Metadata.EnclosingSize: "
                                + (meta.contains("EnclosingSize")
//#endif
//#if MC >= 12108
                                        ? meta.getCompound("EnclosingSize")
                                                .map(
                                                        c ->
                                                                c.getInt("x").orElse(0)
                                                                        + "x"
                                                                        + c.getInt("y").orElse(0)
                                                                        + "x"
                                                                        + c.getInt("z").orElse(0))
                                                .orElse("N/A")
//#elseif MC >= 12101 && MC < 12108
                                        //$$ ? (enclosingSize != null
                                                //$$ ? enclosingSize.getInt("x")
                                                        //$$ + "x"
                                                        //$$ + enclosingSize.getInt("y")
                                                        //$$ + "x"
                                                        //$$ + enclosingSize.getInt("z")
                                                //$$ : "N/A")
//#endif
//#if MC >= 12101
                                        : "MISSING"));
//#endif
//#if MC >= 12101 && MC < 12108
                //$$ String metaName = meta.getString("Name");
                //$$ if (!metaName.isEmpty()) {
                    //$$ System.out.println("  Metadata.Name: " + metaName);
//#endif
//#if MC >= 12108
                meta.getString("Name").ifPresent(n -> System.out.println("  Metadata.Name: " + n));
//#else
                //$$ }
//#endif
            } else {
                System.out.println("  Metadata: MISSING");
            }

//#if MC < 12101
            //$$ if (rootTag.contains("Regions")) {
                //$$ CompoundTag regions = rootTag.getCompound("Regions");
//#elseif MC >= 12101 && MC < 12108
            //$$ CompoundTag regions = rootTag.getCompound("Regions");
            //$$ if (regions != null) {
//#endif
//#if MC >= 12108
            Optional<CompoundTag> regionsOpt = rootTag.getCompound("Regions");
            if (regionsOpt.isPresent()) {
                CompoundTag regions = regionsOpt.get();
                System.out.println("  Regions count: " + regions.keySet().size());
                for (String regionName : regions.keySet()) {
//#else
                //$$ System.out.println("  Regions count: " + regions.getAllKeys().size());
                //$$ for (String regionName : regions.getAllKeys()) {
//#endif
                    System.out.println("    Region: '" + regionName + "'");
//#if MC < 12101
                    //$$ if (regions.contains(regionName)) {
                        //$$ CompoundTag region = regions.getCompound(regionName);
//#elseif MC >= 12101 && MC < 12108
                    //$$ CompoundTag region = regions.getCompound(regionName);
                    //$$ if (region != null) {
//#endif
//#if MC < 12108
                        //$$ System.out.println("      Region keys: " + region.getAllKeys());
//$$
//#endif
//#if MC >= 12108
                    Optional<CompoundTag> regionOpt = regions.getCompound(regionName);
                    if (regionOpt.isPresent()) {
                        CompoundTag region = regionOpt.get();
                        System.out.println("      Region keys: " + region.keySet());

                        Optional<CompoundTag> sizeOpt = region.getCompound("Size");
                        if (sizeOpt.isPresent()) {
                            CompoundTag size = sizeOpt.get();
//#elseif MC < 12101
                        //$$ if (region.contains("Size")) {
                            //$$ CompoundTag size = region.getCompound("Size");
//#else
                        //$$ CompoundTag size = region.getCompound("Size");
                        //$$ if (size != null) {
//#endif
                            for (String key : new String[] {"x", "y", "z"}) {
                                Tag elem = size.get(key);
                                if (elem != null) {
                                    System.out.println(
                                            "        Size."
                                                    + key
                                                    + ": type="
                                                    + elem.getId()
                                                    + " raw="
                                                    + getRawValue(elem));
                                }
                            }
//#if MC >= 12108
                            int sx = Math.abs(size.getInt("x").orElse(0));
                            int sy = Math.abs(size.getInt("y").orElse(0));
                            int sz = Math.abs(size.getInt("z").orElse(0));
//#else
                            //$$ int sx = Math.abs(size.getInt("x"));
                            //$$ int sy = Math.abs(size.getInt("y"));
                            //$$ int sz = Math.abs(size.getInt("z"));
//#endif
                            System.out.println(
                                    "      Size (abs): "
                                            + sx
                                            + "x"
                                            + sy
                                            + "x"
                                            + sz
                                            + " ("
                                            + (sx * sy * sz)
                                            + " blocks)");
                        } else {
                            System.out.println("      Size: MISSING");
                        }

                        // BlockStatePalette
//#if MC >= 12108
                        Optional<ListTag> paletteOpt = region.getList("BlockStatePalette");
                        if (paletteOpt.isPresent()) {
                            ListTag palette = paletteOpt.get();
//#elseif MC < 12101
                        //$$ if (region.contains("BlockStatePalette")) {
                            //$$ ListTag palette = region.getList("BlockStatePalette", 10);
//#else
                        //$$ ListTag palette = region.getList("BlockStatePalette", 10);
                        //$$ if (palette != null) {
//#endif
                            System.out.println(
                                    "      BlockStatePalette: " + palette.size() + " entries");
                            if (palette.size() > 0) {
                                Tag first = palette.get(0);
                                System.out.println("        First entry type: " + first.getId());
                                if (first instanceof CompoundTag firstTag) {
//#if MC >= 12108
                                    firstTag.getString("Name")
                                            .ifPresentOrElse(
                                                    name ->
                                                            System.out.println(
                                                                    "        First entry Name: "
                                                                            + name),
                                                    () ->
                                                            System.out.println(
                                                                    "        First entry Name: MISSING"));
//#elseif MC < 12101
                                    //$$ String name =
                                            //$$ firstTag.contains("Name")
                                                    //$$ ? firstTag.getString("Name")
                                                    //$$ : "MISSING";
                                    //$$ System.out.println("        First entry Name: " + name);
                                //$$ }
//#else
                                    //$$ String firstName = firstTag.getString("Name");
                                    //$$ System.out.println(
                                            //$$ "        First entry Name: "
                                                    //$$ + (firstName.isEmpty()
                                                            //$$ ? "MISSING"
                                                            //$$ : firstName));
//#endif
//#if MC >= 12101
                                }
                                // Show last few non-air entries
//#endif
                                int shown = 0;
                                for (int i = palette.size() - 1; i >= 0 && shown < 3; i--) {
                                    Tag e = palette.get(i);
                                    if (e instanceof CompoundTag tag) {
//#if MC >= 12108
                                        String name = tag.getString("Name").orElse("");
//#elseif MC < 12101
                                        //$$ String name =
                                                //$$ tag.contains("Name") ? tag.getString("Name") : "";
//#else
                                        //$$ String name = tag.getString("Name");
//#endif
                                        if (!name.contains("air")) {
                                            System.out.println(
                                                    "        Palette[" + i + "]: " + name);
                                            shown++;
                                        }
                                    }
                                }
                            }
                        } else {
                            System.out.println("      BlockStatePalette: MISSING");
                        }

                        Tag blockStates = region.get("BlockStates");
                        if (blockStates != null) {
                            System.out.println(
                                    "      BlockStates type: "
                                            + blockStates.getId()
                                            + " ("
                                            + blockStates.getClass().getSimpleName()
                                            + ")");
                            if (blockStates instanceof LongArrayTag longArray) {
                                System.out.println(
                                        "      BlockStates length: "
                                                + longArray.getAsLongArray().length
                                                + " longs");
                            } else if (blockStates instanceof IntArrayTag intArray) {
                                System.out.println(
                                        "      BlockStates length: "
                                                + intArray.getAsIntArray().length
                                                + " ints");
                            } else if (blockStates instanceof ByteArrayTag byteArray) {
                                System.out.println(
                                        "      BlockStates length: "
                                                + byteArray.getAsByteArray().length
                                                + " bytes");
                            }
                        } else {
                            System.out.println("      BlockStates: MISSING");
                        }
                    }
                }
            } else {
                System.out.println("  Regions: MISSING");
            }

            // Check for Sponge format
            if (rootTag.contains("Blocks")) {
                System.out.println("  Sponge 'Blocks' key present");
            }

        } catch (Exception e) {
            System.out.println("  EXCEPTION: " + e.getClass().getName() + ": " + e.getMessage());
            e.printStackTrace(System.out);
        }
    }

    private static String getRawValue(Tag elem) {
//#if MC >= 12108
        if (elem instanceof IntTag i) return String.valueOf(i.intValue());
        if (elem instanceof ShortTag s) return String.valueOf(s.shortValue());
        if (elem instanceof ByteTag b) return String.valueOf(b.byteValue());
//#else
        //$$ if (elem instanceof IntTag i) return String.valueOf(i.getAsInt());
        //$$ if (elem instanceof ShortTag s) return String.valueOf(s.getAsShort());
        //$$ if (elem instanceof ByteTag b) return String.valueOf(b.getAsByte());
//#endif
        return "type=" + elem.getId();
    }
}
