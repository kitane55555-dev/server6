
package edu.platform.platform.media.controller;

import edu.platform.platform.media.entity.MediaFile;
import edu.platform.platform.media.service.MediaStorageService;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

@RestController
@RequestMapping("/api/media")
public class MediaController {

    private final MediaStorageService mediaStorageService;

    public MediaController(MediaStorageService mediaStorageService) {
        this.mediaStorageService = mediaStorageService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> upload(
            @RequestParam("file") MultipartFile file
    ) throws IOException {
        MediaFile saved = mediaStorageService.upload(file);

        return ResponseEntity.ok(Map.of(
                "id", saved.getId(),
                "originalFilename", saved.getOriginalFilename(),
                "contentType", saved.getContentType(),
                "fileSize", saved.getFileSize(),
                "uploadedAt", saved.getUploadedAt().toString()
        ));
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getMetadata(@PathVariable Long id) {
        MediaFile file = mediaStorageService.getMetadata(id);

        return ResponseEntity.ok(Map.of(
                "id", file.getId(),
                "originalFilename", file.getOriginalFilename(),
                "contentType", file.getContentType(),
                "fileSize", file.getFileSize(),
                "uploadedAt", file.getUploadedAt().toString()
        ));
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<ByteArrayResource> download(
            @PathVariable Long id
    ) throws IOException {
        MediaFile file = mediaStorageService.getMetadata(id);
        byte[] content = mediaStorageService.download(id);

        String disposition = ContentDisposition.attachment()
                .filename(file.getOriginalFilename(), StandardCharsets.UTF_8)
                .build()
                .toString();

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.getContentType()))
                .contentLength(content.length)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition)
                .body(new ByteArrayResource(content));
    }
}