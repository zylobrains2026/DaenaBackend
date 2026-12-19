-- ============================================================
-- V2 — Frontend Tables
-- Tables used directly by the Next.js frontend via DATABASE_URL
-- ============================================================

-- ── VIP Appointments ─────────────────────────────────────────
-- Note: V1 created an `appointments` table with a different schema.
-- The frontend uses `vip_appointments` with extended fields.
CREATE TABLE IF NOT EXISTS vip_appointments (
    id               UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id          UUID,
    customer_email   VARCHAR(255),
    customer_name    VARCHAR(255) NOT NULL DEFAULT 'Unknown',
    customer_phone   VARCHAR(50)  NOT NULL DEFAULT 'Unknown',
    appointment_date DATE         NOT NULL,
    time_slot        VARCHAR(20)  NOT NULL,
    store_location   VARCHAR(100) DEFAULT 'Jhamsikhel',
    purpose          VARCHAR(50)  CHECK (purpose IN ('shopping_assistance','styling','custom_order')),
    special_requests TEXT,
    status           VARCHAR(20)  NOT NULL DEFAULT 'pending'
                     CHECK (status IN ('pending','confirmed','completed','cancelled')),
    admin_notes      TEXT,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_vip_appt_user_date ON vip_appointments(user_id, appointment_date);
CREATE INDEX IF NOT EXISTS idx_vip_appt_status    ON vip_appointments(status);
CREATE INDEX IF NOT EXISTS idx_vip_appt_date      ON vip_appointments(appointment_date);

-- ── Hero Config ───────────────────────────────────────────────
-- Single-row table for homepage hero video/poster URLs.
CREATE TABLE IF NOT EXISTS hero_config (
    id                  SERIAL       PRIMARY KEY,
    desktop_video_url   TEXT         NOT NULL DEFAULT '',
    mobile_video_url    TEXT         NOT NULL DEFAULT '',
    desktop_poster_url  TEXT         NOT NULL DEFAULT '',
    mobile_poster_url   TEXT         NOT NULL DEFAULT '',
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);
-- Insert default row if table is empty
INSERT INTO hero_config (desktop_video_url, mobile_video_url, desktop_poster_url, mobile_poster_url)
SELECT '', '', '', ''
WHERE NOT EXISTS (SELECT 1 FROM hero_config);

-- ── Maison Intro Config ───────────────────────────────────────
-- Single-row table for the homepage Maison Intro section content.
CREATE TABLE IF NOT EXISTS maison_intro_config (
    id                  SERIAL       PRIMARY KEY,
    headline            TEXT         NOT NULL DEFAULT 'Luxury Menswear Brand in Nepal',
    body_text           TEXT         NOT NULL DEFAULT 'Deana Harlandé is a luxury menswear brand in Nepal, based at our Signature House in Jhamsikhel, Lalitpur. We craft knitwear from pure Mongolian cashmere and Australian merino wool, hand-knitted in Nepal, alongside tailored jackets, Japanese denim, and cactus-leather accessories.',
    instagram_url       TEXT         NOT NULL DEFAULT 'https://www.instagram.com/deanaharlande/',
    cta_maison_href     TEXT         NOT NULL DEFAULT '/about',
    cta_knitwear_href   TEXT         NOT NULL DEFAULT '/men/knitwear',
    cta_bespoke_href    TEXT         NOT NULL DEFAULT '/bespoke',
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);
-- Insert default row if table is empty
INSERT INTO maison_intro_config DEFAULT VALUES
WHERE NOT EXISTS (SELECT 1 FROM maison_intro_config);

-- ── Customer Profile — lifetime_spend column ──────────────────
-- Add lifetime_spend alias column if the frontend queries it
ALTER TABLE customer_profiles
    ADD COLUMN IF NOT EXISTS lifetime_spend NUMERIC(14,2) NOT NULL DEFAULT 0;
