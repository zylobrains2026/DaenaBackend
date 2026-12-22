-- V4: Products may belong to a subcategory, a top-level category, or neither.
-- 1) products.subcategory_id becomes nullable
ALTER TABLE products ALTER COLUMN subcategory_id DROP NOT NULL;

-- 2) optional direct link to a top-level category
ALTER TABLE products ADD COLUMN IF NOT EXISTS category_id UUID;

-- 3) backfill category_id from the subcategory's parent for existing rows
UPDATE products p
SET category_id = s.category_id
FROM subcategories s
WHERE p.subcategory_id = s.id
  AND p.category_id IS NULL;

-- 4) index for category-based storefront listing
CREATE INDEX IF NOT EXISTS idx_products_category ON products (category_id);
