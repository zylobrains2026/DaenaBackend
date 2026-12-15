package com.daena.backend.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.util.Set;
import java.util.UUID;

/**
 * Unified file storage service — uploads everything to AWS S3.
 *
 * Supported types:
 *   • Images  — product photos, hero posters, receipts
 *   • Videos  — hero background videos, campaign films
 *   • Docs    — PDFs, any other binary (future use)
 *
 * S3 key structure:
 *   {folder}/{uuid}.{ext}
 *   e.g.  products/abc123.jpg
 *         hero/desktop-video.mp4
 *         receipts/xyz789.png
 *
 * Public URL returned:
 *   https://{bucket}.s3.{region}.amazonaws.com/{folder}/{uuid}.{ext}
 */
@Service
public class FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(FileStorageService.class);

    // ── S3 config ─────────────────────────────────────────────────────────────
    @Value("${app.storage.s3.bucket-name}")
    private String bucketName;

    @Value("${app.storage.s3.region:ap-south-1}")
    private String region;

    @Value("${app.storage.s3.access-key:#{null}}")
    private String accessKey;

    @Value("${app.storage.s3.secret-key:#{null}}")
    private String secretKey;

    // ── Size limits ───────────────────────────────────────────────────────────
    private static final long MAX_IMAGE_SIZE = 10L  * 1024 * 1024;   // 10 MB
    private static final long MAX_VIDEO_SIZE = 500L * 1024 * 1024;   // 500 MB

    // ── Allowed MIME types ────────────────────────────────────────────────────
    private static final Set<String> ALLOWED_IMAGE_TYPES = Set.of(
        "image/jpeg", "image/png", "image/webp", "image/gif", "image/svg+xml"
    );
    private static final Set<String> ALLOWED_VIDEO_TYPES = Set.of(
        "video/mp4", "video/webm", "video/ogg", "video/quicktime", "video/x-msvideo"
    );

    private S3Client s3;

    @PostConstruct
    public void init() {
        software.amazon.awssdk.services.s3.S3ClientBuilder builder = S3Client.builder()
            .region(Region.of(region));

        // If explicit credentials provided (dev/ECS env), use them.
        // Otherwise fall back to IAM role / default credential chain (recommended for ECS).
        if (accessKey != null && !accessKey.isBlank() && secretKey != null && !secretKey.isBlank()) {
            builder.credentialsProvider(
                StaticCredentialsProvider.create(
                    AwsBasicCredentials.create(accessKey, secretKey)
                )
            );
        }

        s3 = builder.build();
        log.info("S3 storage initialized — bucket: {}, region: {}", bucketName, region);
    }

    // ── Public API ────────────────────────────────────────────────────────────

    /**
     * Upload any file (image or video) to S3.
     *
     * @param file    the multipart upload
     * @param folder  S3 folder prefix, e.g. "products", "hero", "receipts"
     * @return        full public S3 URL
     */
    public String store(MultipartFile file, String folder) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IOException("File is empty");
        }

        String contentType = file.getContentType();
        boolean isVideo = isVideo(contentType);
        boolean isImage = isImage(contentType);

        if (!isImage && !isVideo) {
            throw new IOException("Unsupported file type: " + contentType +
                ". Allowed: images (jpg/png/webp/gif) and videos (mp4/webm/mov)");
        }

        long maxSize = isVideo ? MAX_VIDEO_SIZE : MAX_IMAGE_SIZE;
        if (file.getSize() > maxSize) {
            String limit = isVideo ? "500 MB" : "10 MB";
            throw new IOException("File exceeds " + limit + " limit");
        }

        String ext      = getExtension(file.getOriginalFilename(), contentType);
        String key      = folder + "/" + UUID.randomUUID() + ext;
        String mimeType = contentType != null ? contentType : "application/octet-stream";

        PutObjectRequest request = PutObjectRequest.builder()
            .bucket(bucketName)
            .key(key)
            .contentType(mimeType)
            .contentLength(file.getSize())
            // Public read so frontend can directly access the URL
            .acl(software.amazon.awssdk.services.s3.model.ObjectCannedACL.PUBLIC_READ)
            .build();

        s3.putObject(request, RequestBody.fromBytes(file.getBytes()));

        String url = toPublicUrl(key);
        log.info("Uploaded {} ({} bytes) → {}", file.getOriginalFilename(), file.getSize(), url);
        return url;
    }

    /**
     * Delete a file from S3 by its full public URL.
     *
     * @param url  the URL previously returned by {@link #store}
     */
    public void delete(String url) {
        if (url == null || url.isBlank()) return;
        try {
            // Extract S3 key from the full URL
            String key = url.substring(url.indexOf(bucketName + ".s3") >= 0
                ? url.indexOf("/", url.indexOf(".amazonaws.com/")) + 1
                : url.lastIndexOf("/") + 1);

            s3.deleteObject(DeleteObjectRequest.builder()
                .bucket(bucketName)
                .key(key)
                .build());

            log.info("Deleted S3 object: {}", key);
        } catch (Exception e) {
            log.warn("Failed to delete S3 object from URL {}: {}", url, e.getMessage());
        }
    }

    // ── Convenience wrappers ──────────────────────────────────────────────────

    /** Upload a product image. Returns public S3 URL. */
    public String storeProductImage(MultipartFile file) throws IOException {
        return store(file, "products");
    }

    /** Upload the hero background video. Returns public S3 URL. */
    public String storeHeroVideo(MultipartFile file) throws IOException {
        return store(file, "hero");
    }

    /** Upload a payment receipt image. Returns public S3 URL. */
    public String storeReceipt(MultipartFile file) throws IOException {
        return store(file, "receipts");
    }

    /** Upload a bespoke/lookbook image. Returns public S3 URL. */
    public String storeLookbook(MultipartFile file) throws IOException {
        return store(file, "lookbook");
    }

    // ── Validation helpers ────────────────────────────────────────────────────

    public boolean isImage(String contentType) {
        return contentType != null && ALLOWED_IMAGE_TYPES.contains(contentType.toLowerCase());
    }

    public boolean isVideo(String contentType) {
        return contentType != null && ALLOWED_VIDEO_TYPES.contains(contentType.toLowerCase());
    }

    // ── Private helpers ───────────────────────────────────────────────────────

    private String getExtension(String filename, String contentType) {
        // Try filename first
        if (filename != null && filename.contains(".")) {
            return filename.substring(filename.lastIndexOf(".")).toLowerCase();
        }
        // Fall back to content type
        if (contentType != null) {
            return switch (contentType.toLowerCase()) {
                case "image/jpeg"      -> ".jpg";
                case "image/png"       -> ".png";
                case "image/webp"      -> ".webp";
                case "image/gif"       -> ".gif";
                case "image/svg+xml"   -> ".svg";
                case "video/mp4"       -> ".mp4";
                case "video/webm"      -> ".webm";
                case "video/ogg"       -> ".ogv";
                case "video/quicktime" -> ".mov";
                case "video/x-msvideo" -> ".avi";
                default                -> ".bin";
            };
        }
        return ".jpg";
    }

    private String toPublicUrl(String key) {
        return "https://" + bucketName + ".s3." + region + ".amazonaws.com/" + key;
    }
}
