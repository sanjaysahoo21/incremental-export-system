ALTER TABLE users DISABLE TRIGGER ALL;

INSERT INTO users (name, email, created_at, updated_at, is_deleted)
SELECT 
    'User ' || seq,
    'user' || seq || '@example.com',
    NOW() - (random() * interval '30 days'),
    NOW() - (random() * interval '7 days'),
    CASE WHEN random() < 0.015 THEN TRUE ELSE FALSE END
FROM generate_series(1, 100000) AS seq
ON CONFLICT (email) DO NOTHING;

UPDATE users SET updated_at = created_at WHERE updated_at < created_at;

ALTER TABLE users ENABLE TRIGGER ALL;