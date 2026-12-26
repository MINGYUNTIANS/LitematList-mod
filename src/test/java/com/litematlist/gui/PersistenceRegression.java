package com.litematlist.gui;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class PersistenceRegression {
    private PersistenceRegression() {}

    public static void run() throws IOException {
        Path directory = Files.createTempDirectory("material-state");
        Path file = directory.resolve("persistence.json");
        try {
            PersistenceFiles.save(file, writer -> writer.write("original"));
            try {
                PersistenceFiles.save(file, writer -> {
                    writer.write("incomplete");
                    throw new IOException("interrupted");
                });
                throw new AssertionError("Expected an interrupted save");
            } catch (IOException expected) {
                check("original".equals(Files.readString(file)));
            }
            Path backup = PersistenceFiles.backup(file);
            try {
                PersistenceFiles.save(file, writer -> writer.write("updated"));
                check("original".equals(Files.readString(backup)));
                check("updated".equals(Files.readString(file)));
            } finally {
                Files.deleteIfExists(backup);
            }
            check("_".equals(PersistenceFiles.directoryName("..")));
            check("a_b_c".equals(PersistenceFiles.directoryName("a/b\\c")));
        } finally {
            Files.deleteIfExists(file);
            Files.deleteIfExists(directory);
        }
    }

    private static void check(boolean condition) {
        if (!condition) throw new AssertionError("Incorrect persisted state");
    }
}
