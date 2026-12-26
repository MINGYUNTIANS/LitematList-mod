package com.litematlist.preview;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class PreviewRegression {
    public static void run() {
        if (!PreviewFiles.fitsVolume(50, 50, 50, 125000)) throw new AssertionError("volume boundary");
        if (PreviewFiles.fitsVolume(1, 1, 125001, 125000)) throw new AssertionError("above limit");
        if (PreviewFiles.fitsVolume(65536, 65536, 65536, 125000)) throw new AssertionError("int overflow");
        if (PreviewFiles.fitsVolume(1 << 30, 1 << 30, 16, 125000)) throw new AssertionError("long overflow");
        if (PreviewFiles.fitsVolume(1, 1, 0, 125000)) throw new AssertionError("zero dimension");
        try {
            verifySave();
        } catch (IOException e) {
            throw new AssertionError(e);
        }
    }

    private static void verifySave() throws IOException {
        Path directory = Files.createTempDirectory("litematlist-preview");
        Path existing = directory.resolve("test.litematic");
        Path next = directory.resolve("test_2.litematic");
        try {
            Files.writeString(existing, "existing");
            try {
                PreviewFiles.saveCopy(directory, "test", path -> {
                    write(path);
                    return false;
                });
                throw new AssertionError("failed save was published");
            } catch (IOException expected) {
                try (var files = Files.list(directory)) {
                    if (files.count() != 1) throw new AssertionError("partial copy");
                }
            }
            Path saved = PreviewFiles.saveCopy(directory, "test", PreviewRegression::write);
            if (!saved.equals(next) || !"saved".equals(Files.readString(next))) throw new AssertionError("retry");
            if (!"existing".equals(Files.readString(existing))) throw new AssertionError("overwrite");
        } finally {
            Files.deleteIfExists(next);
            Files.deleteIfExists(existing);
            Files.delete(directory);
        }
    }

    private static boolean write(Path file) {
        try {
            Files.writeString(file, "saved");
            return true;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
