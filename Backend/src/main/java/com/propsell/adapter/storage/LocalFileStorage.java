package com.propsell.adapter.storage;

import com.propsell.config.AppProperties;
import com.propsell.domain.port.FileStorage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * ADAPTER: keeps uploaded photos in a folder on disk and serves them at /files/...
 * On Railway the disk is wiped on every deploy unless you attach a Volume (see the guide).
 * To use S3 or Cloudinary later, write another FileStorage class and remove this one.
 */
@Component
public class LocalFileStorage implements FileStorage {

    private static final Map<String, String> EXTENSIONS = Map.of(
            "image/jpeg", ".jpg", "image/png", ".png", "image/webp", ".webp");

    private final Path directory;
    private final AppProperties.Uploads config;

    public LocalFileStorage(AppProperties props) {
        this.config = props.uploads();
        this.directory = Path.of(config.directory()).toAbsolutePath();
    }

    @Override
    public String store(String originalFilename, String contentType, byte[] data) {
        String extension = EXTENSIONS.get(contentType == null ? "" : contentType);
        if (extension == null) {
            throw new IllegalArgumentException("Only JPG, PNG or WebP images are allowed.");
        }
        String name = UUID.randomUUID() + extension; // never trust the uploaded file name
        try {
            Files.createDirectories(directory);
            Files.write(directory.resolve(name), data);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not save the image", e);
        }
        return config.publicBaseUrl() + config.publicPath() + "/" + name;
    }
}
