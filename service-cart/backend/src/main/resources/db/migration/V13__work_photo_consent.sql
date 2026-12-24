-- Retains when the provider affirmed permission to publish each uploaded work photo.
ALTER TABLE work_photos ADD COLUMN photo_consent_at TIMESTAMP WITH TIME ZONE NULL;
