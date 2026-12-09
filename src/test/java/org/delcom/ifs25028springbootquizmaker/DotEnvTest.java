package org.delcom.ifs25028springbootquizmaker;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DotEnvTest {

    private static final List<String> TEST_KEYS = List.of(
            "TEST_DOTENV_A", "TEST_DOTENV_B", "TEST_DOTENV_C",
            "TEST_DOTENV_D", "TEST_DOTENV_E", "TEST_DOTENV_F");

    @AfterEach
    void cleanUp() {
        TEST_KEYS.forEach(System::clearProperty);
    }

    @Test
    void loadReadsKeyValueLines(@TempDir Path dir) throws Exception {
        System.setProperty("TEST_DOTENV_C", "sudah-ada");
        Path file = dir.resolve(".env");
        Files.write(file, List.of(
                "# komentar",
                "",
                "baris-tanpa-sama-dengan",
                "TEST_DOTENV_A=halo",
                "TEST_DOTENV_B=\"nilai berkutip\"",
                "TEST_DOTENV_C=baru",
                "TEST_DOTENV_D=x",                  // nilai 1 karakter
                "TEST_DOTENV_E=\"tanpa-penutup",    // kutip pembuka tanpa kutip penutup
                "TEST_DOTENV_F=",                   // nilai kosong
                "PATH=diabaikan"));                 // sudah ada di environment OS

        DotEnv.load(file);

        assertEquals("halo", System.getProperty("TEST_DOTENV_A"));
        assertEquals("nilai berkutip", System.getProperty("TEST_DOTENV_B"));
        assertEquals("sudah-ada", System.getProperty("TEST_DOTENV_C")); // tidak ditimpa
        assertEquals("x", System.getProperty("TEST_DOTENV_D"));
        assertEquals("\"tanpa-penutup", System.getProperty("TEST_DOTENV_E"));
        assertEquals("", System.getProperty("TEST_DOTENV_F"));
        assertNull(System.getProperty("PATH")); // environment OS diprioritaskan
    }

    @Test
    void loadIgnoresMissingFile(@TempDir Path dir) {
        DotEnv.load(dir.resolve("tidak-ada.env"));
        assertNull(System.getProperty("TEST_DOTENV_A"));
    }

    @Test
    void loadWrapsIoError(@TempDir Path dir) {
        // membaca folder sebagai file memicu IOException
        assertThrows(UncheckedIOException.class, () -> DotEnv.load(dir));
    }

    @Test
    void loadWithoutArgumentDoesNotThrow() {
        assertDoesNotThrow(() -> DotEnv.load());
    }
}