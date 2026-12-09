package org.delcom.ifs25028springbootquizmaker.adapter.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.delcom.ifs25028springbootquizmaker.domain.exception.UnsupportedFileException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FileStorageTest {

    private ByteArrayInputStream content() {
        return new ByteArrayInputStream(new byte[] {1, 2, 3});
    }

    @Test
    void saveStoresFileWithUuidNameAndKeepsExtension(@TempDir Path dir) throws Exception {
        FileStorage storage = new FileStorage(dir.resolve("uploads").toString());

        String stored = storage.save("Foto Saya.PNG", content());

        assertTrue(stored.endsWith(".png"));
        assertFalse(stored.contains("Foto"));
        assertTrue(Files.exists(storage.getRoot().resolve(stored)));
        assertEquals(3, Files.size(storage.getRoot().resolve(stored)));
    }

    @Test
    void saveRejectsNonImageNamesAndMissingExtension(@TempDir Path dir) {
        FileStorage storage = new FileStorage(dir.toString());

        assertThrows(UnsupportedFileException.class, () -> storage.save("virus.exe", content()));
        assertThrows(UnsupportedFileException.class, () -> storage.save("tanpa-ekstensi", content()));
        assertThrows(UnsupportedFileException.class, () -> storage.save(null, content()));
    }

    @Test
    void saveWrapsIoError(@TempDir Path dir) throws Exception {
        Path notADirectory = Files.createFile(dir.resolve("file-biasa"));
        FileStorage storage = new FileStorage(notADirectory.toString());

        assertThrows(UncheckedIOException.class, () -> storage.save("a.png", content()));
    }

    @Test
    void deleteRemovesFileAndIgnoresUnsafeInput(@TempDir Path dir) throws Exception {
        FileStorage storage = new FileStorage(dir.toString());
        String stored = storage.save("a.jpg", content());
        Path outside = Files.createFile(dir.getParent().resolve("luar-" + stored));

        storage.delete(stored);
        storage.delete(stored);        // sudah tidak ada, tidak error
        storage.delete(null);
        storage.delete("../" + outside.getFileName()); // di luar folder, tidak dihapus

        assertFalse(Files.exists(storage.getRoot().resolve(stored)));
        assertTrue(Files.exists(outside));
        Files.delete(outside);
    }

    @Test
    void deleteWrapsIoError(@TempDir Path dir) throws Exception {
        FileStorage storage = new FileStorage(dir.toString());
        Path folder = Files.createDirectory(dir.resolve("folder"));
        Files.createFile(folder.resolve("isi.txt"));

        // menghapus folder yang tidak kosong memicu IOException
        assertThrows(UncheckedIOException.class, () -> storage.delete("folder"));
    }

    @Test
    void getLocationAlwaysEndsWithSlash(@TempDir Path dir) {
        assertTrue(new FileStorage(dir.toString()).getLocation().endsWith("/"));
        assertTrue(new FileStorage(dir.resolve("belum-ada").toString()).getLocation().endsWith("/belum-ada/"));
    }
}