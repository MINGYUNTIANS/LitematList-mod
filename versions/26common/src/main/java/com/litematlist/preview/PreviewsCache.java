//#if MC == 260102
package com.litematlist.preview;

import com.litematlist.SchematicMaterialReader;
import fi.dy.masa.litematica.schematic.LitematicaSchematic;
import fi.dy.masa.litematica.util.FileType;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * 原理图异步加载缓存（搬自 SchematicPreview，仅保留全屏预览所需部分）。
 */
public class PreviewsCache implements AutoCloseable {

    private final Map<Path, CompletableFuture<LitematicaSchematic>> schematics = new HashMap<>();
    private boolean closed = false;

    public CompletableFuture<LitematicaSchematic> getSchematic(Path file) {
        closed = false;
        if (FileType.fromFile(file) == FileType.SCHEMATICA_SCHEMATIC) {
            return schematics.computeIfAbsent(file, f -> CompletableFuture.supplyAsync(
                    () -> SchematicMaterialReader.createPreviewSchematic(f), Minecraft.getInstance()));
        }
        return schematics.computeIfAbsent(file, f -> CompletableFuture.supplyAsync(() ->
                LitematicaSchematic.createFromFile(f.getParent(), f.getFileName().toString(), FileType.fromFile(f)),
                Util.nonCriticalIoPool()
        ));
    }

    public void tickClose() {
        if (!closed && Minecraft.getInstance().screen == null) {
            close();
        }
    }

    /** 移除指定文件的缓存，使下次渲染重新从磁盘读取 */
    public void evict(Path file) {
        CompletableFuture<LitematicaSchematic> future = schematics.remove(file);
        if (future != null) {
            future.cancel(true);
        }
    }

    @Override
    public void close() {
        schematics.values().forEach(f -> f.cancel(true));
        schematics.clear();
        closed = true;
    }

}
//#elseif MC == 260200
package com.litematlist.preview;

import com.litematlist.SchematicMaterialReader;
import fi.dy.masa.litematica.schematic.LitematicaSchematic;
import fi.dy.masa.litematica.util.FileType;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * 原理图异步加载缓存（搬自 SchematicPreview，仅保留全屏预览所需部分）。
 */
public class PreviewsCache implements AutoCloseable {

    private final Map<Path, CompletableFuture<LitematicaSchematic>> schematics = new HashMap<>();
    private boolean closed = false;

    public CompletableFuture<LitematicaSchematic> getSchematic(Path file) {
        closed = false;
        if (FileType.fromFile(file) == FileType.SCHEMATICA_SCHEMATIC) {
            return schematics.computeIfAbsent(file, f -> CompletableFuture.supplyAsync(
                    () -> SchematicMaterialReader.createPreviewSchematic(f), Minecraft.getInstance()));
        }
        return schematics.computeIfAbsent(file, f -> {
            com.litematlist.LitematListMod.LOGGER.info("[Preview] 开始读取原理图: {}", f);
            CompletableFuture<LitematicaSchematic> future = CompletableFuture.supplyAsync(() -> {
                LitematicaSchematic schematic = LitematicaSchematic.createFromFile(
                        f.getParent(), f.getFileName().toString(), FileType.fromFile(f));
                com.litematlist.LitematListMod.LOGGER.info("[Preview] 读取完成: {} -> {}", f,
                        schematic == null ? "null" : ("areas=" + schematic.getAreas().size()
                                + ", size=" + schematic.getTotalSize()));
                return schematic;
            }, Util.nonCriticalIoPool());
            future.whenComplete((s, t) -> {
                if (t != null) {
                    com.litematlist.LitematListMod.LOGGER.error("[Preview] 读取异常: {}", f, t);
                }
            });
            return future;
        });
    }

    public void tickClose() {
        if (!closed && Minecraft.getInstance().gui.screen() == null) {
            close();
        }
    }

    /** 移除指定文件的缓存，使下次渲染重新从磁盘读取 */
    public void evict(Path file) {
        CompletableFuture<LitematicaSchematic> future = schematics.remove(file);
        if (future != null) {
            future.cancel(true);
        }
    }

    @Override
    public void close() {
        schematics.values().forEach(f -> f.cancel(true));
        schematics.clear();
        closed = true;
    }

}
//#else
package com.litematlist.preview;

import com.litematlist.SchematicMaterialReader;
import fi.dy.masa.litematica.schematic.LitematicaSchematic;
import fi.dy.masa.litematica.util.FileType;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * 原理图异步加载缓存（搬自 SchematicPreview，仅保留全屏预览所需部分）。
 */
public class PreviewsCache implements AutoCloseable {

    private final Map<Path, CompletableFuture<LitematicaSchematic>> schematics = new HashMap<>();
    private boolean closed = false;

    public CompletableFuture<LitematicaSchematic> getSchematic(Path file) {
        closed = false;
        if (FileType.fromFile(file) == FileType.SCHEMATICA_SCHEMATIC) {
            return schematics.computeIfAbsent(file, f -> CompletableFuture.supplyAsync(
                    () -> SchematicMaterialReader.createPreviewSchematic(f), Minecraft.getInstance()));
        }
        return schematics.computeIfAbsent(file, f -> CompletableFuture.supplyAsync(() ->
                LitematicaSchematic.createFromFile(f.getParent(), f.getFileName().toString(), FileType.fromFile(f)),
                Util.nonCriticalIoPool()
        ));
    }

    public void tickClose() {
        if (!closed && Minecraft.getInstance().gui.screen() == null) {
            close();
        }
    }

    /** 移除指定文件的缓存，使下次渲染重新从磁盘读取 */
    public void evict(Path file) {
        CompletableFuture<LitematicaSchematic> future = schematics.remove(file);
        if (future != null) {
            future.cancel(true);
        }
    }

    @Override
    public void close() {
        schematics.values().forEach(f -> f.cancel(true));
        schematics.clear();
        closed = true;
    }

}
//#endif
