-- Add service categories without overwriting categories already managed by an administrator.
INSERT INTO categories (name_en, name_hi)
SELECT 'RO Services', 'आरओ सेवाएँ'
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE LOWER(name_en) = LOWER('RO Services'));

INSERT INTO categories (name_en, name_hi)
SELECT 'AC Services', 'एसी सेवाएँ'
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE LOWER(name_en) = LOWER('AC Services'));
