package com.daena.backend.controller;

import com.daena.backend.service.FileStorageService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

/**
 * File upload endpoints — all files go to AWS S3.
 *
 * POST /api/upload/image       — product images
 * POST /api/upload/video       — any video (hero background, campaign films)
 * POST /api/upload/hero-video  — hero section video (shortcut, same as /video)
 * POST /api/upload/receipt     — payment receipt images
 * DELETE /api/upload           — delete a file by URL
 */
@RestController
@RequestMapping("/api/upload")
@CrossOrigin(origins = {"http://localhost:3000", "https://deanaharlande.com"})
public class FileUploadController {

    private final FileStorageService storageService;

    public FileUploadController(FileStorageService storageService) {
        this.storageService = storageService;
    }

    // ── Images ────────────────────────────────────────────────────────────────

    @PostMapping("/image")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN', 'SELLER')")
    public ResponseEntity<Map<String, String>> uploadImage(
            @RequestParam("file") MultipartFile file) {
        try {
            String url = storageService.storeProductImage(file);
            return ResponseEntity.ok(Map.of("url", url));
        } catch (IOException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // ── Videos ────────────────────────────────────────────────────────────────

    @PostMapping("/video")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<Map<String, String>> uploadVideo(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "folder", defaultValue = "videos") String folder) {
        try {
            String url = storageService.store(file, folder);
            return ResponseEntity.ok(Map.of("url", url));
        } catch (IOException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/hero-video")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<Map<String, String>> uploadHeroVideo(
            @RequestParam("file") MultipartFile file) {
        try {
            String url = storageService.storeHeroVideo(file);
            return ResponseEntity.ok(Map.of("url", url));
        } catch (IOException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // ── Receipts ──────────────────────────────────────────────────────────────

    @PostMapping("/receipt")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, String>> uploadReceipt(
            @RequestParam("file") MultipartFile file) {
        try {
            String url = storageService.storeReceipt(file);
            return ResponseEntity.ok(Map.of("url", url));
        } catch (IOException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // ── Delete ────────────────────────────────────────────────────────────────

    @DeleteMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<Void> deleteFile(@RequestParam("url") String url) {
        storageService.delete(url);
        return ResponseEntity.noContent().build();
    }
}
