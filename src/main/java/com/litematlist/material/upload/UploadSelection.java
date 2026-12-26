package com.litematlist.material.upload;

import java.nio.file.Path;
import java.util.List;

/** PlayerControl++ 持久化选择。普通上传标志属于 TweakerMore，不能用于兜底。 */
public final class UploadSelection {
    private UploadSelection() {}

    public interface Source {
        String name();

        Path filePath();

        boolean isProject();
    }

    public static String key(Source source) {
        if (source.filePath() != null) return source.filePath().toString();
        return (source.isProject() ? "project:" : "manual:") + source.name();
    }

    public static <T extends Source> T find(String selected, List<T> entries) {
        if (selected == null || selected.isEmpty()) return null;
        T legacy = null;
        for (T entry : entries) {
            if (selected.equals(key(entry))) return entry;
            // 旧版只保存无文件条目的显示名。
            if (entry.filePath() == null && selected.equals(entry.name())) legacy = entry;
        }
        return legacy;
    }
}
