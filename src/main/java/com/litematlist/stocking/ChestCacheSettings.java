package com.litematlist.stocking;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.litematlist.LitematListMod;

import net.fabricmc.loader.api.FabricLoader;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 「缓存配置」：容器缓存有效时间（小时）的持久化。
 * 该值会覆盖箱子追踪（ChestTracker）的库存有效期判定。
 */
public final class ChestCacheSettings {

    public static final double DEFAULT_HOURS = 12.0;
    public static final double MIN_HOURS = 0.1;
    public static final double MAX_HOURS = 9999.9;

    private ChestCacheSettings() {}

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("litematlist/chest_cache.json");
    }

    public static double clamp(double hours) {
        if (Double.isNaN(hours) || Double.isInfinite(hours)) return DEFAULT_HOURS;
        return Math.max(MIN_HOURS, Math.min(MAX_HOURS, hours));
    }

    public static void load() {
        Path path = file();
        if (!Files.exists(path)) return;
        try (Reader reader =
                new InputStreamReader(new FileInputStream(path.toFile()), StandardCharsets.UTF_8)) {
//#if MC != 11701
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
//#else
            //$$ JsonObject root = new JsonParser().parse(reader).getAsJsonObject();
//#endif
            if (root.has("hours")) {
                ChestCacheHolder.hours = clamp(root.get("hours").getAsDouble());
            }
        } catch (Exception e) {
            LitematListMod.LOGGER.error("加载容器缓存配置失败", e);
        }
    }

    public static void save(double hours) {
        ChestCacheHolder.hours = clamp(hours);
        Path path = file();
        try {
            Files.createDirectories(path.getParent());
            JsonObject root = new JsonObject();
            root.addProperty("hours", ChestCacheHolder.hours);
            try (Writer writer =
                    new OutputStreamWriter(
                            new FileOutputStream(path.toFile()), StandardCharsets.UTF_8)) {
                writer.write(root.toString());
            }
        } catch (Exception e) {
            LitematListMod.LOGGER.error("保存容器缓存配置失败", e);
        }
    }
}
