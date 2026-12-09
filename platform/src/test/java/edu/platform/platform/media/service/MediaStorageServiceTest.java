
package edu.platform.platform.media.service;

import edu.platform.platform.media.entity.MediaFile;
import edu.platform.platform.media.repository.MediaFileRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class MediaStorageServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void shouldDeleteStoredFileWhenMetadataSavingFails() throws IOException {
        MediaFileRepository repository = mock(MediaFileRepository.class);

        when(repository.saveAndFlush(any(MediaFile.class)))
                .thenThrow(new RuntimeException("Database error"));

        MediaStorageService service =
                new MediaStorageService(repository, tempDir.toString());

        byte[] pngContent = {
                (byte) 0x89, 0x50, 0x4E, 0x47,
                0x0D, 0x0A, 0x1A, 0x0A
        };

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "test.png",
                "image/png",
                pngContent
        );

        assertThrows(RuntimeException.class, () -> service.upload(file));

        try (var files = Files.list(tempDir)) {
            assertEquals(
                    0,
                    files.count(),
                    "Файл должен быть удалён после ошибки БД"
            );
        }

        verify(repository).saveAndFlush(any(MediaFile.class));
    }

    @Test
    void shouldKeepStoredFileWhenMetadataSavingSucceeds() throws IOException {
        MediaFileRepository repository = mock(MediaFileRepository.class);

        when(repository.saveAndFlush(any(MediaFile.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        MediaStorageService service =
                new MediaStorageService(repository, tempDir.toString());

        byte[] pngContent = {
                (byte) 0x89, 0x50, 0x4E, 0x47,
                0x0D, 0x0A, 0x1A, 0x0A
        };

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "test.png",
                "image/png",
                pngContent
        );

        MediaFile saved = service.upload(file);

        assertNotNull(saved);
        assertEquals("image/png", saved.getContentType());
        assertEquals((long) pngContent.length, saved.getFileSize());

        Path storedFile = tempDir.resolve(saved.getStorageFilename());

        assertTrue(
                Files.exists(storedFile),
                "Файл должен остаться на диске после успешного сохранения"
        );

        assertArrayEquals(pngContent, Files.readAllBytes(storedFile));

        verify(repository).saveAndFlush(any(MediaFile.class));
    }
}