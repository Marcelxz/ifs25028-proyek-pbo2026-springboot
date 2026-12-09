package org.delcom.ifs25028springbootquizmaker.adapter.storage;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.delcom.ifs25028springbootquizmaker.domain.exception.UnsupportedFileException;

/** Menyimpan gambar (foto profil dan cover kuis) ke UPLOAD_DIR dengan nama UUID + ekstensi. */
public class FileStorage {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("png", "jpg", "jpeg", "gif", "webp");

    private final Path root;

    public FileStorage(String uploadDir) {
        this.root = Path.of(uploadDir).toAbsolutePath().normalize();
    }

    /** Folder tujuan upload. */
    public Path getRoot() {
        return root;
    }

    /** Lokasi folder dalam bentuk URI berakhiran "/", untuk pemetaan resource handler Spring. */
    public String getLocation() {
        String uri = root.toUri().toString();
        return uri.endsWith("/") ? uri : uri + "/";
    }

    /** Mengembalikan path relatif (nama file saja), contoh "3f2a...c1.png". */
    public String save(String originalFileName, InputStream content) throws UnsupportedFileException {
        String extension = extensionOf(originalFileName);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new UnsupportedFileException("Format gambar harus PNG, JPG, GIF, atau WEBP");
        }
        String storedName = UUID.randomUUID() + "." + extension;
        try {
            Files.createDirectories(root);
            Files.copy(content, root.resolve(storedName));
        } catch (IOException e) {
            throw new UncheckedIOException("Gagal menyimpan file", e);
        }
        return storedName;
    }

    /** Menghapus file lama (misal foto profil yang diganti). Aman terhadap null dan path di luar folder. */
    public void delete(String storedName) {
        if (storedName == null) {
            return;
        }
        Path target = root.resolve(storedName).normalize();
        if (!target.startsWith(root)) {
            return;
        }
        try {
            Files.deleteIfExists(target);
        } catch (IOException e) {
            throw new UncheckedIOException("Gagal menghapus file", e);
        }
    }

    private String extensionOf(String fileName) {
        if (fileName == null) {
            return "";
        }
        int dot = fileName.lastIndexOf('.');
        return dot < 0 ? "" : fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
    }
}