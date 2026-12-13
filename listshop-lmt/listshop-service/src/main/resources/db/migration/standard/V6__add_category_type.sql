/*
 * The List Shop
 *
 * Copyright (c) 2026.
 */

-- LS-2627 Persist CategoryType in list_category
ALTER TABLE list_category ADD COLUMN category_type VARCHAR(50) DEFAULT 'PRODUCE';
UPDATE list_category SET category_type = 'PRODUCE';
ALTER TABLE list_category ALTER COLUMN category_type SET NOT NULL;
