-- Remove only the reserved demo accounts created by DevSampleDataRunner.
-- Categories and localities remain available for the real search filters.
DELETE FROM reports
WHERE (target_type = 'PROVIDER' AND target_id IN (
        SELECT p.id
        FROM providers p
        JOIN users u ON u.id = p.user_id
        WHERE u.email LIKE 'sample.provider.%@example.test'
    ))
   OR (target_type = 'RECOMMENDATION' AND target_id IN (
        SELECT r.id
        FROM recommendations r
        WHERE r.provider_id IN (
            SELECT p.id
            FROM providers p
            JOIN users u ON u.id = p.user_id
            WHERE u.email LIKE 'sample.provider.%@example.test'
        )
           OR r.user_id IN (
            SELECT id FROM users WHERE email = 'neighbour@example.test'
        )
    ))
   OR (target_type = 'CONVERSATION' AND target_id IN (
        SELECT c.id
        FROM conversations c
        WHERE c.customer_id IN (
            SELECT id FROM users
            WHERE email LIKE 'sample.provider.%@example.test'
               OR email = 'neighbour@example.test'
        )
           OR c.provider_id IN (
            SELECT p.id
            FROM providers p
            JOIN users u ON u.id = p.user_id
            WHERE u.email LIKE 'sample.provider.%@example.test'
        )
    ));

DELETE FROM users
WHERE email LIKE 'sample.provider.%@example.test'
   OR email = 'neighbour@example.test';
