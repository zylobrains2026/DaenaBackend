package com.daena.backend.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@Order(1)
public class DatabaseMigration implements CommandLineRunner {

    private final JdbcTemplate jdbcTemplate;

    public DatabaseMigration(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(String... args) {
        System.out.println("🔄 Starting database migration...");
        migrateHasSizesColumn();
        migrateWishlistItemsTable();
        migrateBespokeInquiriesTable();
        migrateBespokeOrdersTable();
        migrateUsersPhoneNumber();
        migrateProductTaxonomyOptional();
        migrateImageUrls();
    }

    // ── Migration 1: has_sizes column ─────────────────────────────────────────

    private void migrateHasSizesColumn() {
        try {
            var result = jdbcTemplate.queryForList(
                "SELECT column_name FROM information_schema.columns " +
                "WHERE table_name = 'products' AND column_name = 'has_sizes'",
                String.class);
            if (result.isEmpty()) {
                System.out.println("⚠️  Column 'has_sizes' not found. Adding...");
                jdbcTemplate.execute(
                    "ALTER TABLE products ADD COLUMN has_sizes BOOLEAN NOT NULL DEFAULT true");
                System.out.println("✅ Added 'has_sizes' column to products table");
            } else {
                System.out.println("✅ Column 'has_sizes' already exists");
            }
        } catch (Exception e) {
            System.err.println("❌ has_sizes migration error: " + e.getMessage());
            try {
                jdbcTemplate.execute(
                    "ALTER TABLE products ADD COLUMN IF NOT EXISTS has_sizes BOOLEAN NOT NULL DEFAULT true");
                System.out.println("✅ Fallback has_sizes migration successful");
            } catch (Exception e2) {
                System.err.println("❌ Fallback also failed: " + e2.getMessage());
            }
        }
    }

    // ── Migration 2: wishlist_items table ─────────────────────────────────────

    private void migrateWishlistItemsTable() {
        try {
            var result = jdbcTemplate.queryForList(
                "SELECT table_name FROM information_schema.tables WHERE table_name = 'wishlist_items'",
                String.class);
            if (result.isEmpty()) {
                System.out.println("⚠️  Table 'wishlist_items' not found. Creating...");
                jdbcTemplate.execute("""
                    CREATE TABLE wishlist_items (
                        id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                        user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                        product_id UUID NOT NULL REFERENCES products(id) ON DELETE CASCADE,
                        variant_id UUID REFERENCES product_variants(id) ON DELETE CASCADE,
                        quantity INTEGER NOT NULL DEFAULT 1,
                        custom_measurements JSONB,
                        created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
                    )
                    """);
                jdbcTemplate.execute("CREATE INDEX idx_wishlist_items_user_id    ON wishlist_items(user_id)");
                jdbcTemplate.execute("CREATE INDEX idx_wishlist_items_product_id ON wishlist_items(product_id)");
                jdbcTemplate.execute("CREATE INDEX idx_wishlist_items_variant_id ON wishlist_items(variant_id)");
                jdbcTemplate.execute(
                    "CREATE UNIQUE INDEX idx_wishlist_unique_user_product_variant " +
                    "ON wishlist_items(user_id, product_id, " +
                    "COALESCE(variant_id, '00000000-0000-0000-0000-000000000000'::uuid))");
                System.out.println("✅ Created 'wishlist_items' table");
            } else {
                System.out.println("✅ Table 'wishlist_items' already exists");
            }
        } catch (Exception e) {
            System.err.println("❌ Wishlist migration error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // ── Migration 3: bespoke_inquiries table ──────────────────────────────────

    private void migrateBespokeInquiriesTable() {
        try {
            var result = jdbcTemplate.queryForList(
                "SELECT table_name FROM information_schema.tables WHERE table_name = 'bespoke_inquiries'",
                String.class);
            if (result.isEmpty()) {
                System.out.println("⚠️  Table 'bespoke_inquiries' not found. Creating...");
                jdbcTemplate.execute("""
                    CREATE TABLE bespoke_inquiries (
                        id             UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
                        name           TEXT        NOT NULL,
                        phone          TEXT        NOT NULL,
                        preferred_date DATE        NOT NULL,
                        purpose        TEXT        NOT NULL,
                        created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW()
                    )
                    """);
                jdbcTemplate.execute(
                    "CREATE INDEX IF NOT EXISTS idx_bespoke_inquiries_created ON bespoke_inquiries(created_at DESC)");
                jdbcTemplate.execute(
                    "CREATE INDEX IF NOT EXISTS idx_bespoke_inquiries_date ON bespoke_inquiries(preferred_date)");
                System.out.println("✅ Created 'bespoke_inquiries' table");
            } else {
                System.out.println("✅ Table 'bespoke_inquiries' already exists");
            }
        } catch (Exception e) {
            System.err.println("❌ bespoke_inquiries migration error: " + e.getMessage());
        }
    }

    // ── Migration 4: bespoke_orders table + order number function + trigger ───

    private void migrateBespokeOrdersTable() {
        try {
            var result = jdbcTemplate.queryForList(
                "SELECT table_name FROM information_schema.tables WHERE table_name = 'bespoke_orders'",
                String.class);
            if (result.isEmpty()) {
                System.out.println("⚠️  Table 'bespoke_orders' not found. Creating...");
                jdbcTemplate.execute("""
                    CREATE TABLE bespoke_orders (
                        id           UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
                        order_number TEXT        NOT NULL UNIQUE,
                        user_id      UUID        REFERENCES users(id) ON DELETE SET NULL,
                        email        TEXT        NOT NULL,
                        phone        TEXT,
                        bespoke_name TEXT        NOT NULL,
                        details      TEXT,
                        total_price  NUMERIC     NOT NULL,
                        advance_paid NUMERIC     NOT NULL DEFAULT 0,
                        time_frame   DATE        NOT NULL,
                        status       TEXT        NOT NULL DEFAULT 'processing'
                                     CHECK (status IN ('processing','finished','received','cancelled')),
                        admin_notes  TEXT,
                        created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                        updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW()
                    )
                    """);
                jdbcTemplate.execute(
                    "CREATE INDEX IF NOT EXISTS idx_bespoke_orders_user    ON bespoke_orders(user_id)");
                jdbcTemplate.execute(
                    "CREATE INDEX IF NOT EXISTS idx_bespoke_orders_number  ON bespoke_orders(order_number)");
                jdbcTemplate.execute(
                    "CREATE INDEX IF NOT EXISTS idx_bespoke_orders_status  ON bespoke_orders(status)");
                jdbcTemplate.execute(
                    "CREATE INDEX IF NOT EXISTS idx_bespoke_orders_created ON bespoke_orders(created_at DESC)");
                System.out.println("✅ Created 'bespoke_orders' table");
            } else {
                System.out.println("✅ Table 'bespoke_orders' already exists");
            }

            // Idempotent order number generator
            jdbcTemplate.execute("""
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
                END; $$
                """);

            // updated_at trigger function + trigger
            jdbcTemplate.execute("""
                CREATE OR REPLACE FUNCTION bespoke_orders_set_updated_at()
                RETURNS TRIGGER LANGUAGE plpgsql AS $$
                BEGIN NEW.updated_at = NOW(); RETURN NEW; END; $$
                """);
            jdbcTemplate.execute("""
                DO $$ BEGIN
                  IF NOT EXISTS (
                    SELECT 1 FROM pg_trigger WHERE tgname = 'trg_bespoke_orders_updated_at'
                  ) THEN
                    CREATE TRIGGER trg_bespoke_orders_updated_at
                    BEFORE UPDATE ON bespoke_orders
                    FOR EACH ROW EXECUTE FUNCTION bespoke_orders_set_updated_at();
                  END IF;
                END $$
                """);
            System.out.println("✅ Bespoke order-number function and trigger ready");

        } catch (Exception e) {
            System.err.println("❌ bespoke_orders migration error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // ── Migration 5: users.phone_number column ────────────────────────────────

    private void migrateUsersPhoneNumber() {
        try {
            var result = jdbcTemplate.queryForList(
                "SELECT column_name FROM information_schema.columns " +
                "WHERE table_name = 'users' AND column_name = 'phone_number'",
                String.class);
            if (result.isEmpty()) {
                System.out.println("⚠️  Column 'phone_number' missing from users table. Adding...");
                jdbcTemplate.execute(
                    "ALTER TABLE users ADD COLUMN IF NOT EXISTS phone_number VARCHAR(50)");
                System.out.println("✅ Added 'phone_number' to users table");
            } else {
                System.out.println("✅ users.phone_number already exists");
            }
        } catch (Exception e) {
            System.err.println("❌ users phone_number migration error: " + e.getMessage());
        }
    }

    // ── Migration 6: products may live under subcategory, category, or none ────

    private void migrateProductTaxonomyOptional() {
        try {
            // 6a) subcategory_id becomes nullable
            jdbcTemplate.execute(
                "ALTER TABLE products ALTER COLUMN subcategory_id DROP NOT NULL");
            System.out.println("✅ products.subcategory_id is now nullable");

            // 6b) optional direct category link
            jdbcTemplate.execute(
                "ALTER TABLE products ADD COLUMN IF NOT EXISTS category_id UUID");
            System.out.println("✅ products.category_id column present");

            // 6c) backfill category_id from the subcategory's parent
            int backfilled = jdbcTemplate.update(
                "UPDATE products p SET category_id = s.category_id " +
                "FROM subcategories s WHERE p.subcategory_id = s.id AND p.category_id IS NULL");
            System.out.println("✅ Backfilled category_id for " + backfilled + " product(s)");

            // 6d) index for category-based storefront listing
            jdbcTemplate.execute(
                "CREATE INDEX IF NOT EXISTS idx_products_category ON products (category_id)");
            System.out.println("✅ idx_products_category index present");
        } catch (Exception e) {
            System.err.println("❌ product taxonomy migration error: " + e.getMessage());
        }
    }

    // ── Migration 7: strip accidental localhost prefixes from image URLs ─────

    private void migrateImageUrls() {
        try {
            int fixed = jdbcTemplate.update(
                "UPDATE product_images SET url = REGEXP_REPLACE(url, '^http://localhost:[0-9]+', '') " +
                "WHERE url ~ '^http://localhost:[0-9]+'");
            System.out.println("✅ Cleaned " + fixed + " product image URL(s)");
        } catch (Exception e) {
            System.err.println("❌ image URL cleanup error: " + e.getMessage());
        }
    }
}
