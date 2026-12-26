package com.litematlist.gui;

import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** 临时文件和存档同目录，序列化或关闭失败时保留上一次成功写入的数据。 */
final class PersistenceFiles {
    private PersistenceFiles() {}

    @FunctionalInterface
    interface WriteAction {
        void write(Writer writer) throws IOException;
    }

    static void save(Path file, WriteAction action) throws IOException {
        Path directory = Files.createDirectories(file.toAbsolutePath().getParent());
        Path temporary = Files.createTempFile(directory, "litematlist-", ".tmp");
        try {
            try (Writer writer = Files.newBufferedWriter(temporary, StandardCharsets.UTF_8)) {
                action.write(writer);
            }
            try {
                Files.move(
                        temporary,
                        file,
                        StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException unsupported) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    static Path backup(Path source) throws IOException {
        Path backup = Files.createTempFile(source.getParent(), "persistence-", ".invalid.json");
        return Files.copy(source, backup, StandardCopyOption.REPLACE_EXISTING);
    }

    static String directoryName(String name) {
        String safe = name.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_").strip();
        return safe.isEmpty() || safe.equals(".") || safe.equals("..") ? "_" : safe;
    }
}
