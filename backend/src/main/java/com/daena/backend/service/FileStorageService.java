package com.daena.backend.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;
import java.util.Set;

/**
 * Cloudinary file storage — handles images, videos and PDFs.
 *
 * Folder structure in Cloudinary:
 *   daena/products/   — product images
 *   daena/hero/       — hero background videos
 *   daena/receipts/   — payment receipts
 *   daena/lookbook/   — campaign / lookbook images
 *   daena/docs/       — PDF documents
 *   daena/videos/     — general videos
 *
 * Size limits:
 *   Images → 10 MB
 *   Videos → 500 MB
 *   PDFs   → 20 MB
 */
@Service
public class FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(FileStorageService.class);

    @Value("${cloudinary.cloud-name}")
    private String cloudName;

    @Value("${cloudinary.api-key}")
    private String apiKey;

    @Value("${cloudinary.api-secret}")
    private String apiSecret;

    private static final long MAX_IMAGE_BYTES = 10L  * 1024 * 1024;   // 10 MB
    private static final long MAX_VIDEO_BYTES = 500L * 1024 * 1024;   // 500 MB
    private static final long MAX_PDF_BYTES   = 20L  * 1024 * 1024;   // 20 MB

    private static final Set<String> IMAGE_TYPES = Set.of(
        "image/jpeg", "image/jpg", "image/png", "image/webp", "image/gif", "image/svg+xml"
    );
    private static final Set<String> VIDEO_TYPES = Set.of(
        "video/mp4", "video/webm", "video/ogg", "video/quicktime", "video/x-msvideo", "video/avi"
    );
    private static final Set<String> DOC_TYPES = Set.of(
        "application/pdf"
    );

    private Cloudinary cloudinary;

    @PostConstruct
    public void init() {
        cloudinary = new Cloudinary(ObjectUtils.asMap(
            "cloud_name", cloudName,
            "api_key",    apiKey,
            "api_secret", apiSecret,
            "secure",     true
        ));
        log.info("Cloudinary initialized — cloud: {}", cloudName);
    }

    /**
     * Upload any file to Cloudinary.
     * @param file   the multipart file
     * @param folder folder name under daena/ (e.g. "products", "hero")
     * @return secure Cloudinary URL
     */
    public String store(MultipartFile file, String folder) throws IOException {
        if (file == null || file.isEmpty()) throw new IOException("File is empty");

        String ct = normalise(file.getContentType());

        if (!isImage(ct) && !isVideo(ct) && !isPdf(ct)) {
            throw new IOException("Unsupported type: " + ct +
                ". Allowed: images (jpg/png/webp/gif/svg), videos (mp4/webm/mov/avi), PDF");
        }

        if (isImage(ct) && file.getSize() > MAX_IMAGE_BYTES) throw new IOException("Image exceeds 10 MB");
        if (isVideo(ct) && file.getSize() > MAX_VIDEO_BYTES) throw new IOException("Video exceeds 500 MB");
        if (isPdf(ct)   && file.getSize() > MAX_PDF_BYTES)   throw new IOException("PDF exceeds 20 MB");

        String resourceType = isVideo(ct) ? "video" : isPdf(ct) ? "raw" : "image";

        @SuppressWarnings("unchecked")
        Map<String, Object> result = cloudinary.uploader().upload(
            file.getBytes(),
            ObjectUtils.asMap(
                "folder",          "daena/" + folder,
                "resource_type",   resourceType,
                "unique_filename", true,
                "overwrite",       false
            )
        );

        String url = (String) result.get("secure_url");
        log.info("Uploaded {} ({} bytes) → {}", file.getOriginalFilename(), file.getSize(), url);
        return url;
    }

    /**
     * Delete a file from Cloudinary by its full URL.
     */
    public void delete(String url) {
        if (url == null || url.isBlank()) return;
        try {
            String resourceType = url.contains("/video/") ? "video"
                                : url.contains("/raw/")   ? "raw"
                                : "image";
            String publicId = extractPublicId(url);
            cloudinary.uploader().destroy(publicId,
                ObjectUtils.asMap("resource_type", resourceType));
            log.info("Deleted Cloudinary asset: {}", publicId);
        } catch (Exception e) {
            log.warn("Failed to delete {}: {}", url, e.getMessage());
        }
    }

    // ── Convenience wrappers ───────────────────────────────────────────────

    public String storeProductImage(MultipartFile file) throws IOException { return store(file, "products"); }
    public String storeHeroVideo(MultipartFile file)    throws IOException { return store(file, "hero"); }
    public String storeReceipt(MultipartFile file)      throws IOException { return store(file, "receipts"); }
    public String storeLookbook(MultipartFile file)     throws IOException { return store(file, "lookbook"); }
    public String storePdf(MultipartFile file)          throws IOException { return store(file, "docs"); }

    // ── Type checks ────────────────────────────────────────────────────────

    public boolean isImage(String ct) { return ct != null && IMAGE_TYPES.contains(ct); }
    public boolean isVideo(String ct) { return ct != null && VIDEO_TYPES.contains(ct); }
    public boolean isPdf(String ct)   { return ct != null && DOC_TYPES.contains(ct); }

    // ── Helpers ────────────────────────────────────────────────────────────

    private String normalise(String ct) { return ct == null ? "" : ct.toLowerCase().trim(); }

    private String extractPublicId(String url) {
        int q = url.indexOf('?');
        if (q >= 0) url = url.substring(0, q);
        int idx = url.indexOf("/upload/");
        if (idx < 0) return url;
        String after = url.substring(idx + "/upload/".length());
        // strip version e.g. v1234567890/
        if (after.startsWith("v") && after.contains("/")) {
            int slash = after.indexOf('/');
            if (after.substring(1, slash).matches("\\d+")) after = after.substring(slash + 1);
        }
        int dot = after.lastIndexOf('.');
        return dot >= 0 ? after.substring(0, dot) : after;
    }
}
