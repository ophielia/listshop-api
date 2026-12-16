/*
 * The List Shop
 *
 * Copyright (c) 2026.
 */

-- LS-2627 Persist CategoryType in list_category
ALTER TABLE list_category ADD COLUMN category_type VARCHAR(50) DEFAULT 'PRODUCE';
UPDATE list_category SET category_type = 'PRODUCE';
ALTER TABLE list_category ALTER COLUMN category_type SET NOT NULL;
update list_category set category_type = 'MEAT' where name = 'Meat';
update list_category set category_type = 'DRY' where name = 'Dry';
update list_category set category_type = 'DAIRY' where name = 'Dairy';
update list_category set category_type = 'FROZEN' where name = 'Frozen';
update list_category set category_type = 'UNSPECIFIED' where name = 'Not (yet) categorized';
update list_category set category_type = 'OTHER' where name = 'Other';
