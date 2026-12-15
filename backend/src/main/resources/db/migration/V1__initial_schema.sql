-- ============================================================
-- V1 — Initial Schema
-- Full baseline for Daena Harlandé backend
-- ============================================================

-- ── Users ────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS users (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    email           VARCHAR(255) NOT NULL UNIQUE,
    password        VARCHAR(255) NOT NULL,
    first_name      VARCHAR(100),
    last_name       VARCHAR(100),
    phone_number    VARCHAR(50),
    roles           TEXT[]      NOT NULL DEFAULT '{"CUSTOMER"}',
    is_enabled      BOOLEAN     NOT NULL DEFAULT true,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_users_email ON users(email);

-- ── Password Reset Tokens ────────────────────────────────────
CREATE TABLE IF NOT EXISTS password_reset_tokens (
    id          UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     UUID        NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token       VARCHAR(255) NOT NULL UNIQUE,
    otp         VARCHAR(10),
    expires_at  TIMESTAMPTZ NOT NULL,
    used        BOOLEAN     NOT NULL DEFAULT false,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_prt_token   ON password_reset_tokens(token);
CREATE INDEX IF NOT EXISTS idx_prt_user_id ON password_reset_tokens(user_id);

-- ── Categories ───────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS categories (
    id            UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    name          VARCHAR(100) NOT NULL UNIQUE,
    slug          VARCHAR(100) NOT NULL UNIQUE,
    description   TEXT,
    display_order INTEGER     NOT NULL DEFAULT 0,
    is_active     BOOLEAN     NOT NULL DEFAULT true,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- ── Subcategories ────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS subcategories (
    id            UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    category_id   UUID        NOT NULL REFERENCES categories(id) ON DELETE CASCADE,
    name          VARCHAR(100) NOT NULL,
    slug          VARCHAR(100) NOT NULL UNIQUE,
    description   TEXT,
    display_order INTEGER     NOT NULL DEFAULT 0,
    is_active     BOOLEAN     NOT NULL DEFAULT true,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_subcategories_category ON subcategories(category_id);

-- ── Products ─────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS products (
    id                  UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    subcategory_id      UUID        REFERENCES subcategories(id) ON DELETE SET NULL,
    name                VARCHAR(255) NOT NULL,
    slug                VARCHAR(255) NOT NULL UNIQUE,
    description         TEXT,
    base_price          NUMERIC(12,2) NOT NULL,
    material            VARCHAR(255),
    care_instructions   TEXT,
    fit_notes           TEXT,
    weight_grams        INTEGER,
    is_active           BOOLEAN     NOT NULL DEFAULT true,
    is_featured         BOOLEAN     NOT NULL DEFAULT false,
    is_best_seller      BOOLEAN     NOT NULL DEFAULT false,
    is_new_arrival      BOOLEAN     NOT NULL DEFAULT false,
    has_sizes           BOOLEAN     NOT NULL DEFAULT true,
    collection          VARCHAR(100),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_products_subcategory  ON products(subcategory_id);
CREATE INDEX IF NOT EXISTS idx_products_slug         ON products(slug);
CREATE INDEX IF NOT EXISTS idx_products_active       ON products(is_active);
CREATE INDEX IF NOT EXISTS idx_products_featured     ON products(is_featured);
CREATE INDEX IF NOT EXISTS idx_products_bestseller   ON products(is_best_seller);
CREATE INDEX IF NOT EXISTS idx_products_new_arrival  ON products(is_new_arrival);

-- ── Product Images ───────────────────────────────────────────
CREATE TABLE IF NOT EXISTS product_images (
    id            UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id    UUID        NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    url           TEXT        NOT NULL,
    alt_text      VARCHAR(255),
    is_primary    BOOLEAN     NOT NULL DEFAULT false,
    display_order INTEGER     NOT NULL DEFAULT 0,
    color_name    VARCHAR(100),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_product_images_product ON product_images(product_id);

-- ── Product Variants ─────────────────────────────────────────
CREATE TABLE IF NOT EXISTS product_variants (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id      UUID        NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    size            VARCHAR(50),
    color           VARCHAR(100),
    color_hex       VARCHAR(10),
    stock_quantity  INTEGER     NOT NULL DEFAULT 0,
    is_available    BOOLEAN     NOT NULL DEFAULT true,
    weight_grams    INTEGER,
    sku             VARCHAR(100) UNIQUE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_product_variants_product   ON product_variants(product_id);
CREATE INDEX IF NOT EXISTS idx_product_variants_available ON product_variants(is_available);
CREATE INDEX IF NOT EXISTS idx_product_variants_stock     ON product_variants(stock_quantity);
CREATE INDEX IF NOT EXISTS idx_product_variants_sku       ON product_variants(sku);

-- ── Size Guide Templates ─────────────────────────────────────
CREATE TABLE IF NOT EXISTS size_guide_templates (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    name            VARCHAR(100) NOT NULL UNIQUE,
    description     TEXT,
    sizes           TEXT[],
    measurements    TEXT[],
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- ── Product Size Guides ──────────────────────────────────────
CREATE TABLE IF NOT EXISTS product_size_guides (
    id                  UUID  PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id          UUID  NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    template_id         UUID  REFERENCES size_guide_templates(id) ON DELETE SET NULL,
    size_data           JSONB,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_psg_product ON product_size_guides(product_id);

-- ── Product Style-With (companion product) ───────────────────
CREATE TABLE IF NOT EXISTS product_style_with (
    id              UUID  PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id      UUID  NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    companion_id    UUID  NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    display_order   INTEGER NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (product_id, companion_id)
);

-- ── Product Collections ──────────────────────────────────────
CREATE TABLE IF NOT EXISTS product_collections (
    id            UUID  PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id    UUID  NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    collection    VARCHAR(100) NOT NULL,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_pc_product    ON product_collections(product_id);
CREATE INDEX IF NOT EXISTS idx_pc_collection ON product_collections(collection);

-- ── Currencies ───────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS currencies (
    id          UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    code        VARCHAR(10) NOT NULL UNIQUE,
    name        VARCHAR(100) NOT NULL,
    symbol      VARCHAR(10) NOT NULL,
    is_active   BOOLEAN     NOT NULL DEFAULT true,
    is_default  BOOLEAN     NOT NULL DEFAULT false,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- ── Exchange Rates ───────────────────────────────────────────
CREATE TABLE IF NOT EXISTS exchange_rates (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    from_currency   VARCHAR(10) NOT NULL,
    to_currency     VARCHAR(10) NOT NULL,
    rate            NUMERIC(18,6) NOT NULL,
    fetched_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (from_currency, to_currency)
);
CREATE INDEX IF NOT EXISTS idx_er_from ON exchange_rates(from_currency);
CREATE INDEX IF NOT EXISTS idx_er_to   ON exchange_rates(to_currency);

-- ── Orders ───────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS orders (
    id                  UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    order_number        VARCHAR(50) NOT NULL UNIQUE,
    user_id             UUID        REFERENCES users(id) ON DELETE SET NULL,
    email               VARCHAR(255) NOT NULL,
    guest_name          VARCHAR(255),
    order_status        VARCHAR(50) NOT NULL DEFAULT 'pending'
                        CHECK (order_status IN ('pending','confirmed','processing','shipped','delivered','cancelled')),
    payment_status      VARCHAR(50) NOT NULL DEFAULT 'pending'
                        CHECK (payment_status IN ('pending','paid','failed','refunded')),
    payment_method      VARCHAR(50),
    subtotal            NUMERIC(12,2) NOT NULL DEFAULT 0,
    discount_amount     NUMERIC(12,2) NOT NULL DEFAULT 0,
    discount_percentage NUMERIC(5,2)  NOT NULL DEFAULT 0,
    total               NUMERIC(12,2) NOT NULL DEFAULT 0,
    currency            VARCHAR(10)  NOT NULL DEFAULT 'NPR',
    shipping_address    JSONB,
    shipping_country    VARCHAR(100),
    tracking_number     VARCHAR(255),
    access_token        VARCHAR(255),
    stripe_session_id   VARCHAR(255),
    notes               TEXT,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_orders_user_id      ON orders(user_id);
CREATE INDEX IF NOT EXISTS idx_orders_number       ON orders(order_number);
CREATE INDEX IF NOT EXISTS idx_orders_status       ON orders(order_status);
CREATE INDEX IF NOT EXISTS idx_orders_payment      ON orders(payment_status);
CREATE INDEX IF NOT EXISTS idx_orders_created      ON orders(created_at DESC);
CREATE INDEX IF NOT EXISTS idx_orders_stripe       ON orders(stripe_session_id);

-- ── Order Items ──────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS order_items (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id        UUID        NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    product_id      UUID        REFERENCES products(id) ON DELETE SET NULL,
    variant_id      UUID        REFERENCES product_variants(id) ON DELETE SET NULL,
    product_name    VARCHAR(255) NOT NULL,
    variant_details VARCHAR(255),
    quantity        INTEGER     NOT NULL,
    unit_price      NUMERIC(12,2) NOT NULL,
    total_price     NUMERIC(12,2) NOT NULL,
    currency        VARCHAR(10)  NOT NULL DEFAULT 'NPR',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_order_items_order   ON order_items(order_id);
CREATE INDEX IF NOT EXISTS idx_order_items_product ON order_items(product_id);

-- ── Inventory Movements ──────────────────────────────────────
CREATE TABLE IF NOT EXISTS inventory_movements (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    variant_id      UUID        NOT NULL REFERENCES product_variants(id) ON DELETE CASCADE,
    movement_type   VARCHAR(50) NOT NULL,
    quantity_change INTEGER     NOT NULL,
    quantity_before INTEGER     NOT NULL,
    quantity_after  INTEGER     NOT NULL,
    reference_id    VARCHAR(255),
    reference_type  VARCHAR(50),
    notes           TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_inv_variant   ON inventory_movements(variant_id);
CREATE INDEX IF NOT EXISTS idx_inv_type      ON inventory_movements(movement_type);
CREATE INDEX IF NOT EXISTS idx_inv_created   ON inventory_movements(created_at DESC);

-- ── Wishlist Items ───────────────────────────────────────────
CREATE TABLE IF NOT EXISTS wishlist_items (
    id                  UUID  PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id             UUID  NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    product_id          UUID  NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    variant_id          UUID  REFERENCES product_variants(id) ON DELETE CASCADE,
    quantity            INTEGER NOT NULL DEFAULT 1,
    custom_measurements JSONB,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_wishlist_user    ON wishlist_items(user_id);
CREATE INDEX IF NOT EXISTS idx_wishlist_product ON wishlist_items(product_id);
CREATE UNIQUE INDEX IF NOT EXISTS idx_wishlist_unique
    ON wishlist_items(user_id, product_id,
       COALESCE(variant_id, '00000000-0000-0000-0000-000000000000'::uuid));

-- ── Customer Profiles (Membership / Tier) ────────────────────
CREATE TABLE IF NOT EXISTS customer_profiles (
    id                  UUID  PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id             UUID  NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE,
    tier                VARCHAR(20) NOT NULL DEFAULT 'regular'
                        CHECK (tier IN ('regular','loyal','premium','vip')),
    total_spent         NUMERIC(14,2) NOT NULL DEFAULT 0,
    order_count         INTEGER       NOT NULL DEFAULT 0,
    points              INTEGER       NOT NULL DEFAULT 0,
    is_vip_invited      BOOLEAN       NOT NULL DEFAULT false,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_cp_user ON customer_profiles(user_id);
CREATE INDEX IF NOT EXISTS idx_cp_tier ON customer_profiles(tier);

-- ── VIP Invitations ──────────────────────────────────────────
CREATE TABLE IF NOT EXISTS vip_invitations (
    id              UUID  PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id         UUID  NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    invited_by      UUID  REFERENCES users(id) ON DELETE SET NULL,
    status          VARCHAR(20) NOT NULL DEFAULT 'pending'
                    CHECK (status IN ('pending','accepted','declined')),
    message         TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_vip_inv_user ON vip_invitations(user_id);

-- ── VIP Appointments ─────────────────────────────────────────
CREATE TABLE IF NOT EXISTS appointments (
    id                  UUID  PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id             UUID  NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    preferred_date      DATE,
    preferred_time      VARCHAR(50),
    purpose             TEXT,
    notes               TEXT,
    status              VARCHAR(20) NOT NULL DEFAULT 'pending'
                        CHECK (status IN ('pending','confirmed','cancelled','completed')),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_appointments_user ON appointments(user_id);

-- ── Bespoke Inquiries ────────────────────────────────────────
CREATE TABLE IF NOT EXISTS bespoke_inquiries (
    id              UUID  PRIMARY KEY DEFAULT gen_random_uuid(),
    name            TEXT  NOT NULL,
    phone           TEXT  NOT NULL,
    preferred_date  DATE  NOT NULL,
    purpose         TEXT  NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_bespoke_inq_created ON bespoke_inquiries(created_at DESC);

-- ── Bespoke Orders ───────────────────────────────────────────
CREATE TABLE IF NOT EXISTS bespoke_orders (
    id              UUID  PRIMARY KEY DEFAULT gen_random_uuid(),
    order_number    TEXT  NOT NULL UNIQUE,
    user_id         UUID  REFERENCES users(id) ON DELETE SET NULL,
    email           TEXT  NOT NULL,
    phone           TEXT,
    bespoke_name    TEXT  NOT NULL,
    details         TEXT,
    total_price     NUMERIC(12,2) NOT NULL,
    advance_paid    NUMERIC(12,2) NOT NULL DEFAULT 0,
    time_frame      DATE  NOT NULL,
    status          TEXT  NOT NULL DEFAULT 'processing'
                    CHECK (status IN ('processing','finished','received','cancelled')),
    admin_notes     TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_bespoke_orders_user    ON bespoke_orders(user_id);
CREATE INDEX IF NOT EXISTS idx_bespoke_orders_number  ON bespoke_orders(order_number);
CREATE INDEX IF NOT EXISTS idx_bespoke_orders_status  ON bespoke_orders(status);
CREATE INDEX IF NOT EXISTS idx_bespoke_orders_created ON bespoke_orders(created_at DESC);

-- ── Bespoke order-number generator function ──────────────────
CREATE OR REPLACE FUNCTION generate_bespoke_order_number()
RETURNS TEXT LANGUAGE plpgsql AS $$
DECLARE
    yr  TEXT;
    seq INTEGER;
BEGIN
    yr := TO_CHAR(NOW(), 'YYYY');
    SELECT COUNT(*) + 1 INTO seq
    FROM bespoke_orders
    WHERE EXTRACT(YEAR FROM created_at) = EXTRACT(YEAR FROM NOW());
    RETURN 'BK-' || yr || '-' || LPAD(seq::TEXT, 4, '0');
END;
$$;

-- ── Updated-at trigger for bespoke_orders ────────────────────
CREATE OR REPLACE FUNCTION bespoke_orders_set_updated_at()
RETURNS TRIGGER LANGUAGE plpgsql AS $$
BEGIN
    NEW.updated_at = NOW();
    RETURN NEW;
END;
$$;

DO $$ BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_trigger WHERE tgname = 'trg_bespoke_orders_updated_at'
    ) THEN
        CREATE TRIGGER trg_bespoke_orders_updated_at
        BEFORE UPDATE ON bespoke_orders
        FOR EACH ROW EXECUTE FUNCTION bespoke_orders_set_updated_at();
    END IF;
END $$;
