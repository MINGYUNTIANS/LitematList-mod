package com.litematlist.preview;

import com.litematlist.LitematListMod;
import com.litematlist.SchematicaSupport;
import fi.dy.masa.litematica.schematic.LitematicaSchematic;
import fi.dy.masa.litematica.util.FileType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Util;

//#if MC == 12108 || MC == 12110 || MC == 12111
import java.nio.file.Path;
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$import java.io.File;
//#endif
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * 原理图异步加载缓存（搬自 SchematicPreview，仅保留全屏预览所需部分）。
 */
public class PreviewsCache implements AutoCloseable {

//#if MC == 12108 || MC == 12110 || MC == 12111
    private final Map<Path, CompletableFuture<LitematicaSchematic>> schematics = new HashMap<>();
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$    private final Map<File, CompletableFuture<LitematicaSchematic>> schematics = new HashMap<>();
//#endif
    private boolean closed = false;

//#if MC == 12108 || MC == 12110 || MC == 12111
    public CompletableFuture<LitematicaSchematic> getSchematic(Path file) {
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$    public CompletableFuture<LitematicaSchematic> getSchematic(File file) {
//#endif
        closed = false;
        if (FileType.fromFile(file) == FileType.SCHEMATICA_SCHEMATIC) {
            return schematics.computeIfAbsent(file, this::loadSchematicaAsync);
        }
        return schematics.computeIfAbsent(file, f -> CompletableFuture.supplyAsync(() ->
//#if MC == 12108 || MC == 12110 || MC == 12111
                LitematicaSchematic.createFromFile(f.getParent(), f.getFileName().toString(), FileType.fromFile(f)),
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$                LitematicaSchematic.createFromFile(f.getParentFile(), f.getName(), FileType.fromFile(f)),
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
                Util.getDownloadWorkerExecutor()
//#elseif MC == 11701 || MC == 11904 || MC == 12001
//$$                Util.getMainWorkerExecutor()
//#endif
        ));
    }

//#if MC == 12108 || MC == 12110 || MC == 12111
    /** .schematic 需要客户端线程执行 DataFixer 转换，转换后直接包装成预览用原理图 */
    private CompletableFuture<LitematicaSchematic> loadSchematicaAsync(Path file) {
        CompletableFuture<LitematicaSchematic> future = new CompletableFuture<>();
        MinecraftClient.getInstance().execute(() ->
                future.complete(SchematicaSupport.createPreviewSchematic(file)));
        return future;
    }
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$    /** .schematic 需要客户端线程执行 DataFixer 转换，转换后直接包装成预览用原理图 */
//$$    private CompletableFuture<LitematicaSchematic> loadSchematicaAsync(File file) {
//$$        CompletableFuture<LitematicaSchematic> future = new CompletableFuture<>();
//$$        MinecraftClient.getInstance().execute(() ->
//$$                future.complete(SchematicaSupport.createPreviewSchematic(file.toPath())));
//$$        return future;
//$$    }
//#endif

    public void tickClose() {
        if (!closed && MinecraftClient.getInstance().currentScreen == null) {
            close();
        }
    }

//#if MC == 12108 || MC == 12110 || MC == 12111
    /** 移除指定文件的缓存，使下次渲染重新从磁盘读取 */
    public void evict(Path file) {
        CompletableFuture<LitematicaSchematic> future = schematics.remove(file);
        if (future != null) {
            future.cancel(true);
        }
    }
//#endif

    @Override
    public void close() {
        schematics.values().forEach(f -> f.cancel(true));
        schematics.clear();
        closed = true;
    }
}
