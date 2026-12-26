package com.litematlist.preview;

//#if MC < 260102
import com.litematlist.schematic.SchematicaSupport;
//#elseif MC == 260200
//$$ import com.litematlist.LitematListMod;
//#endif
//#if MC >= 260102
//$$ import com.litematlist.schematic.SchematicMaterialReader;
//#endif

import fi.dy.masa.litematica.schematic.LitematicaSchematic;
import fi.dy.masa.litematica.util.FileType;

//#if MC < 12111
import net.minecraft.Util;
//#endif
import net.minecraft.client.Minecraft;
//#if MC < 12111

//#endif
//#if MC < 12108
//$$ import java.io.File;
//#elseif MC >= 12111
//$$ import net.minecraft.util.Util;
//$$
//#endif
//#if MC >= 12108
import java.nio.file.Path;
//#endif
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * 原理图异步加载缓存（搬自 SchematicPreview，仅保留全屏预览所需部分）。
 */
public class PreviewsCache implements AutoCloseable {

//#if MC >= 12108
    private final Map<Path, CompletableFuture<LitematicaSchematic>> schematics = new HashMap<>();
//#else
    //$$ private final Map<File, CompletableFuture<LitematicaSchematic>> schematics = new HashMap<>();
//#endif
    private boolean closed = false;

//#if MC >= 12108
    public CompletableFuture<LitematicaSchematic> getSchematic(Path file) {
//#else
    //$$ public CompletableFuture<LitematicaSchematic> getSchematic(File file) {
//#endif
        closed = false;
        if (FileType.fromFile(file) == FileType.SCHEMATICA_SCHEMATIC) {
//#if MC < 260102
            return schematics.computeIfAbsent(file, this::loadSchematicaAsync);
//#else
            //$$ return schematics.computeIfAbsent(
                    //$$ file,
                    //$$ f ->
                            //$$ CompletableFuture.supplyAsync(
                                    //$$ () -> SchematicMaterialReader.createPreviewSchematic(f),
                                    //$$ Minecraft.getInstance()));
//#endif
        }
        return schematics.computeIfAbsent(
                file,
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260102 || MC == 260300 || MC == 260400
                f ->
                        CompletableFuture.supplyAsync(
                                () ->
                                        LitematicaSchematic.createFromFile(
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111 || MC == 260102 || MC == 260300 || MC == 260400
                                                f.getParent(),
                                                f.getFileName().toString(),
//#elseif MC < 12108
                                                //$$ f.getParentFile(),
                                                //$$ f.getName(),
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260102 || MC == 260300 || MC == 260400
                                                FileType.fromFile(f)),
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260102 || MC == 260300 || MC == 260400
                                Util.nonCriticalIoPool()));
//#elseif MC < 12101
                                //$$ Util.backgroundExecutor()));
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260300 || MC == 260400
    }

//#endif
//#if MC < 260102
    /** .schematic 需要客户端线程执行 DataFixer 转换，转换后直接包装成预览用原理图 */
//#endif
//#if MC >= 12108 && MC < 260102
    private CompletableFuture<LitematicaSchematic> loadSchematicaAsync(Path file) {
//#elseif MC < 12108
    //$$ private CompletableFuture<LitematicaSchematic> loadSchematicaAsync(File file) {
//#endif
//#if MC < 260102
        CompletableFuture<LitematicaSchematic> future = new CompletableFuture<>();
        Minecraft.getInstance()
//#endif
//#if MC >= 12108 && MC < 260102
                .execute(() -> future.complete(SchematicaSupport.createPreviewSchematic(file)));
//#elseif MC < 12108
                //$$ .execute(
                        //$$ () ->
                                //$$ future.complete(
                                        //$$ SchematicaSupport.createPreviewSchematic(file.toPath())));
//#endif
//#if MC < 260102
        return future;
//#elseif MC == 260200
                //$$ f -> {
                    //$$ CompletableFuture<LitematicaSchematic> future =
                            //$$ CompletableFuture.supplyAsync(
                                    //$$ () -> {
                                        //$$ LitematicaSchematic schematic =
                                                //$$ LitematicaSchematic.createFromFile(
                                                        //$$ f.getParent(),
                                                        //$$ f.getFileName().toString(),
                                                        //$$ FileType.fromFile(f));
//$$
                                        //$$ return schematic;
                                    //$$ },
                                    //$$ Util.nonCriticalIoPool());
                    //$$ future.whenComplete(
                            //$$ (s, t) -> {
                                //$$ if (t != null) {
                                    //$$ LitematListMod.LOGGER.error("[Preview] 读取异常: {}", f, t);
                                //$$ }
                            //$$ });
                    //$$ return future;
                //$$ });
//#endif
//#if MC < 260300
    }

//#endif
    public void tickClose() {
//#if MC < 260200
        if (!closed && Minecraft.getInstance().screen == null) {
//#else
        //$$ if (!closed && Minecraft.getInstance().gui.screen() == null) {
//#endif
            close();
//#if MC >= 12108
        }
    }

    /** 移除指定文件的缓存，使下次渲染重新从磁盘读取 */
    public void evict(Path file) {
        CompletableFuture<LitematicaSchematic> future = schematics.remove(file);
        if (future != null) {
            future.cancel(true);
//#endif
        }
    }

    @Override
    public void close() {
        schematics.values().forEach(f -> f.cancel(true));
        schematics.clear();
        closed = true;
    }
}
