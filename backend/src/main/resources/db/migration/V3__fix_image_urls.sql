-- V3: Fix product image URLs that were saved with a broken localhost:8080 prefix
-- e.g. "http://localhost:8080https://res.cloudinary.com/..." → "https://res.cloudinary.com/..."
-- This runs automatically on startup via Flyway — safe to run multiple times (idempotent).

UPDATE product_images
SET url = REGEXP_REPLACE(url, '^http://localhost:[0-9]+', '')
WHERE url ~ '^http://localhost:[0-9]+(https?://.+)';
