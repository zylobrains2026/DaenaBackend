-- Make subcategory_id nullable to allow products without subcategory
ALTER TABLE products
    ALTER COLUMN subcategory_id DROP NOT NULL;
