ALTER TABLE providers ADD COLUMN price_from INTEGER;
ALTER TABLE providers ADD COLUMN price_unit VARCHAR(20) NOT NULL DEFAULT 'ON_REQUEST';
ALTER TABLE providers DROP COLUMN price_range;

ALTER TABLE providers
    ADD CONSTRAINT chk_providers_price_from
        CHECK (price_from IS NULL OR price_from BETWEEN 0 AND 1000000);

ALTER TABLE providers
    ADD CONSTRAINT chk_providers_price_unit
        CHECK (price_unit IN ('PER_VISIT', 'PER_HOUR', 'PER_MONTH', 'PER_JOB', 'ON_REQUEST'));

ALTER TABLE providers
    ADD CONSTRAINT chk_providers_price_consistency
        CHECK ((price_unit = 'ON_REQUEST' AND price_from IS NULL)
            OR (price_unit <> 'ON_REQUEST' AND price_from IS NOT NULL));
