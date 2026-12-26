package com.litematlist.preview;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Predicate;

final class PreviewFiles {
    private PreviewFiles() {}

    static boolean fitsVolume(int x, int y, int z, int limit) {
        return x > 0 && y > 0 && z > 0 && (long) x * y <= limit / z;
    }

    /** 仅发布完整的副本。同名文件（包括其他实例同时保存的副本）不覆盖。 */
    static Path saveCopy(Path directory, String stem, Predicate<Path> writer) throws IOException {
        Files.createDirectories(directory);
        Path temporary = Files.createTempFile(directory, ".preview-", ".litematic");
        try {
            if (!writer.test(temporary) || Files.size(temporary) == 0) {
                throw new IOException("Schematic write failed for " + stem);
            }
            for (int index = 1; ; index++) {
                String suffix = index == 1 ? "" : "_" + index;
                Path target = directory.resolve(stem + suffix + ".litematic");
                try {
                    return Files.move(temporary, target);
                } catch (FileAlreadyExistsException collision) {
                    // 其他实例占用了该名称，保留临时文件并尝试下一个序号。
                }
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
