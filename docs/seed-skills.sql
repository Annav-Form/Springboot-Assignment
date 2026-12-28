-- Optional seed script for testing Developer and Project skill relationships
-- Run this against the devconnectb database after Hibernate creates the tables.

INSERT INTO skills (name, category) VALUES
    ('Java', 'Backend'),
    ('Spring Boot', 'Backend'),
    ('PostgreSQL', 'Database'),
    ('React', 'Frontend'),
    ('Docker', 'DevOps')
ON CONFLICT (name) DO NOTHING;

-- Verify inserted skill IDs (use these IDs in skillIds when creating/updating developers)
SELECT id, name, category FROM skills ORDER BY id;
