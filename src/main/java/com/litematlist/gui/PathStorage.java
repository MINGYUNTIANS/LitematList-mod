package com.litematlist.gui;

//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
import net.minecraft.client.MinecraftClient;
//#else
//$$import net.minecraft.client.Minecraft;
//#endif

import java.nio.file.Path;

/**
 * 客户端目录相对路径存储工具。
 *
 * <p>主界面保存材料列表/原理图路径时使用相对游戏目录的路径，
 * 避免把玩家的系统绝对路径写入配置文件；读取时再还原为绝对路径。</p>
 */
public final class PathStorage {

    private PathStorage() {
    }

    /** 转为相对游戏目录的存储字符串；不在游戏目录内时保留绝对路径 */
    public static String toStoredPath(Path path) {
        if (path == null) {
            return "";
        }
        try {
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            Path runDir = MinecraftClient.getInstance().runDirectory.toPath().toAbsolutePath().normalize();
//#else
//$$            Path runDir = Minecraft.getInstance().gameDirectory.toPath().toAbsolutePath().normalize();
//#endif
            Path absolute = path.toAbsolutePath().normalize();
            if (absolute.startsWith(runDir)) {
                return runDir.relativize(absolute).toString().replace('\\', '/');
            }
        } catch (Exception ignored) {
        }
        return path.toString();
    }

    /** 还原存储字符串为绝对路径 */
    public static Path resolveStoredPath(String stored) {
        Path path = Path.of(stored);
        if (path.isAbsolute()) {
            return path;
        }
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        return MinecraftClient.getInstance().runDirectory.toPath().resolve(path).normalize();
//#else
//$$        return Minecraft.getInstance().gameDirectory.toPath().resolve(path).normalize();
//#endif
    }

    /** 去掉文件扩展名 */
    public static String baseName(String fileName) {
        int dot = fileName.lastIndexOf('.');
        return dot > 0 ? fileName.substring(0, dot) : fileName;
    }
}
