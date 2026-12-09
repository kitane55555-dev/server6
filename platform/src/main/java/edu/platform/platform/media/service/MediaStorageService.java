
package edu.platform.platform.media.service;

import edu.platform.platform.media.entity.MediaFile;
import edu.platform.platform.media.repository.MediaFileRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

@Service
public class MediaStorageService {

    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024;

    private final MediaFileRepository mediaFileRepository;
    private final Path storageDirectory;

    public MediaStorageService(
            MediaFileRepository mediaFileRepository,
            @Value("${app.media.storage-dir:uploads}") String storageDirectory
    ) throws IOException {
        this.mediaFileRepository = mediaFileRepository;
        this.storageDirectory = Path.of(storageDirectory)
                .toAbsolutePath()
                .normalize();

        Files.createDirectories(this.storageDirectory);
    }

    public MediaFile upload(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Файл пустой");
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException(
                    "Размер файла не должен превышать 5 МБ"
            );
        }

        byte[] content = file.getBytes();
        String contentType = detectContentType(content);

        String storageFilename = UUID.randomUUID().toString();
        Path destination = storageDirectory.resolve(storageFilename);

        MediaFile mediaFile = new MediaFile();
        mediaFile.setOriginalFilename(safeOriginalFilename(file.getOriginalFilename()));
        mediaFile.setStorageFilename(storageFilename);
        mediaFile.setContentType(contentType);
        mediaFile.setFileSize((long) content.length);

        boolean fileSaved = false;

        try {
            Files.write(destination, content);
            fileSaved = true;

            return mediaFileRepository.saveAndFlush(mediaFile);
        } catch (RuntimeException | IOException exception) {
            if (fileSaved) {
                try {
                    Files.deleteIfExists(destination);
                } catch (IOException cleanupException) {
                    exception.addSuppressed(cleanupException);
                }
            }

            throw exception;
        }
    }

    public MediaFile getMetadata(Long id) {
        return mediaFileRepository.findById(id)
                .orElseThrow(() ->
                        new MediaNotFoundException("Файл не найден: " + id)
                );
    }

    public byte[] download(Long id) throws IOException {
        MediaFile mediaFile = getMetadata(id);

        Path filePath = storageDirectory
                .resolve(mediaFile.getStorageFilename())
                .normalize();

        if (!filePath.getParent().equals(storageDirectory)
                || !Files.isRegularFile(filePath)) {
            throw new MediaNotFoundException(
                    "Файл отсутствует в хранилище: " + id
            );
        }

        return Files.readAllBytes(filePath);
    }

    private String detectContentType(byte[] content) {
        if (content.length >= 8
                && content[0] == (byte) 0x89
                && content[1] == 0x50
                && content[2] == 0x4E
                && content[3] == 0x47
                && content[4] == 0x0D
                && content[5] == 0x0A
                && content[6] == 0x1A
                && content[7] == 0x0A) {
            return "image/png";
        }

        if (content.length >= 3
                && content[0] == (byte) 0xFF
                && content[1] == (byte) 0xD8
                && content[2] == (byte) 0xFF) {
            return "image/jpeg";
        }

        if (content.length >= 12
                && content[0] == 'R'
                && content[1] == 'I'
                && content[2] == 'F'
                && content[3] == 'F'
                && content[8] == 'W'
                && content[9] == 'E'
                && content[10] == 'B'
                && content[11] == 'P') {
            return "image/webp";
        }

        throw new IllegalArgumentException(
                "Поддерживаются только изображения PNG, JPEG и WEBP"
        );
    }

    private String safeOriginalFilename(String filename) {
        if (filename == null || filename.isBlank()) {
            return "image";
        }

        String normalized = filename.replace('\\', '/');
        String name = normalized.substring(normalized.lastIndexOf('/') + 1);

        if (name.length() > 255) {
            name = name.substring(name.length() - 255);
        }

        return name.isBlank() ? "image" : name;
    }
}