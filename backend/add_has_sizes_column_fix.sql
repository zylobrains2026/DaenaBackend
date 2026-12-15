-- Add has_sizes column to products table
-- This column tracks whether a product requires size selection (true) or is size-free (false)

ALTER TABLE products 
ADD COLUMN IF NOT EXISTS has_sizes BOOLEAN NOT NULL DEFAULT true;

-- Verify the column was added
SELECT column_name, data_type, is_nullable, column_default
FROM information_schema.columns
WHERE table_name = 'products' AND column_name = 'has_sizes';

-- Show sample products with the new column
SELECT id, name, has_sizes, is_active 
FROM products 
LIMIT 5;
