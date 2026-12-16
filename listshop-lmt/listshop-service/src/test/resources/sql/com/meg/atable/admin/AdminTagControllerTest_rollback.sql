/*
 * The List Shop
 *
 * Copyright (c) 2026.
 */

DELETE FROM category_tags WHERE tag_id IN (999999, 888888);
DELETE FROM list_category WHERE category_id = 26751;
DELETE FROM list_layout WHERE layout_id = 26750;

--- new user, and single list
delete
from users
where user_id in (101010);
delete
from tag_relation
where child_tag_id in (999999, 888888,777777,666666);
delete
from tag
where tag_id in (999999, 888888,777777,666666);


delete from food_category_mapping where category_id in (3,13,18);
delete from tag_relation where child_tag_id  in (888999, 8881009, 8881019, 9991019,9991029,9991039);
delete from food_categories where category_id in (3,13,18);
delete from foods where food_id in (9000, 9001, 9002, 9003, 9004, 9005);
delete from tag where tag_id in (888999, 8881009, 8881019, 9991019,9991029,9991039);
delete from factors where factor_id > 500;
delete from food_conversions where fdc_id > 0;
