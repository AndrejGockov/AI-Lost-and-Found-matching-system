INSERT INTO auth_user (id, alias, name, email, role, active)
VALUES
    ('student2', NULL, 'Student Two', 'student2@finki.ukim.mk', 'STUDENT', TRUE),
    ('student3', NULL, 'Student Three', 'student3@finki.ukim.mk', 'STUDENT', TRUE),
    ('student4', NULL, 'Student Four', 'student4@finki.ukim.mk', 'STUDENT', TRUE),
    ('student5', NULL, 'Student Five', 'student5@finki.ukim.mk', 'STUDENT', TRUE)
    ON CONFLICT (id) DO NOTHING;