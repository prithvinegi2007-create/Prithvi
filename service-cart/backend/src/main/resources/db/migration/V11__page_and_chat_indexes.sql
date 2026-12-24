-- V10's providers(status, category_id, locality_id, price_from) index covers the requested provider filter prefix.
-- V10's recommendations(provider_id) index supports provider recommendation lists and counts.
-- Restricts each provider's photo lookup used by profile galleries and first-thumbnail search cards.
CREATE INDEX idx_work_photos_provider_id
    ON work_photos (provider_id);
-- Supports chronological thread reads and polling by increasing message id.
CREATE INDEX idx_messages_conversation_id_id
    ON messages (conversation_id, id);
-- Supports customer inbox queries by participant.
CREATE INDEX idx_conversations_customer_id
    ON conversations (customer_id);
-- Supports provider inbox and reply-estimate queries by participant.
CREATE INDEX idx_conversations_provider_id
    ON conversations (provider_id);
-- Supports the admin report queue filtered by status.
CREATE INDEX idx_reports_status
    ON reports (status);
