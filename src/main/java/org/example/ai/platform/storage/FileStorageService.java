package org.example.ai.platform.storage;

import org.example.ai.platform.config.StorageProperties;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

@Service
public class FileStorageService {

    private final Path rootPath;

    public FileStorageService(StorageProperties properties) throws IOException {
        this.rootPath = Paths.get(properties.getRoot()).toAbsolutePath().normalize();
        Files.createDirectories(rootPath);
    }

    public StoredFile store(String category, MultipartFile file) {
        try {
            String extension = StringUtils.getFilenameExtension(file.getOriginalFilename());
            String storedName = UUID.randomUUID() + (StringUtils.hasText(extension) ? "." + extension : "");
            Path categoryPath = rootPath.resolve(category);
            Files.createDirectories(categoryPath);
            Path destination = categoryPath.resolve(storedName).normalize();
            Files.copy(file.getInputStream(), destination, StandardCopyOption.REPLACE_EXISTING);
            return new StoredFile(rootPath.relativize(destination).toString().replace('\\', '/'), destination);
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to store file", exception);
        }
    }

    public Resource load(String relativePath) {
        return new FileSystemResource(rootPath.resolve(relativePath).normalize());
    }

    public void deleteIfExists(String relativePath) {
        try {
            Files.deleteIfExists(rootPath.resolve(relativePath).normalize());
        } catch (IOException ignored) {
        }
    }

    public record StoredFile(String relativePath, Path absolutePath) {
    }
}