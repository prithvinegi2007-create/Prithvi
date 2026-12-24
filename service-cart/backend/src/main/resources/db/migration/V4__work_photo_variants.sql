ALTER TABLE work_photos ADD COLUMN thumbnail_url VARCHAR(500);
ALTER TABLE work_photos ADD COLUMN storage_key VARCHAR(200);

UPDATE work_photos SET thumbnail_url = image_url WHERE thumbnail_url IS NULL;
UPDATE work_photos SET caption = SUBSTRING(caption, 1, 120)
    WHERE caption IS NOT NULL AND LENGTH(caption) > 120;
ALTER TABLE work_photos ALTER COLUMN thumbnail_url SET NOT NULL;
ALTER TABLE work_photos ALTER COLUMN caption SET DATA TYPE VARCHAR(120);
