-- Covers approved-provider search filtered by status, category, locality and max price.
CREATE INDEX idx_providers_search_status_category_locality_price
    ON providers (status, category_id, locality_id, price_from);
CREATE INDEX idx_providers_search_status_locality
    ON providers (status, locality_id);
CREATE INDEX idx_providers_search_status_price
    ON providers (status, price_from, price_unit);
CREATE INDEX idx_providers_search_status_experience
    ON providers (status, experience_years);
CREATE INDEX idx_providers_search_status_checked
    ON providers (status, checked_by_admin);
CREATE INDEX idx_providers_search_status_availability
    ON providers (status, busy, busy_until);
CREATE INDEX idx_providers_search_status_created_at
    ON providers (status, created_at);
CREATE INDEX idx_provider_skills_skill_provider
    ON provider_skills (skill_id, provider_id);
-- Covers recommendation counts and lists grouped by provider.
CREATE INDEX idx_recommendations_provider_id
    ON recommendations (provider_id);
