-- ==============================================================================
-- VignanVault - Development Seed Data (Roles & Academic Metadata)
-- ==============================================================================

INSERT INTO roles (name) VALUES
    ('STUDENT'),
    ('FACULTY'),
    ('ADMIN')
ON CONFLICT (name) DO NOTHING;

INSERT INTO branches (code, name) VALUES
    ('CSE', 'Computer Science & Engineering'),
    ('CSE-AI&ML', 'CSE (Artificial Intelligence & ML)'),
    ('CSE-DS', 'CSE (Data Science)'),
    ('AI&DS', 'Artificial Intelligence & Data Science'),
    ('ECE', 'Electronics & Communication Engg.'),
    ('EEE', 'Electrical & Electronics Engg.'),
    ('MECH', 'Mechanical Engineering'),
    ('CIVIL', 'Civil Engineering'),
    ('IT', 'Information Technology')
ON CONFLICT (code) DO NOTHING;

INSERT INTO academic_years (year_number, label, short_label) VALUES
    (1, '1st Year', 'Year 1'),
    (2, '2nd Year', 'Year 2'),
    (3, '3rd Year', 'Year 3'),
    (4, '4th Year', 'Year 4')
ON CONFLICT (year_number) DO NOTHING;

INSERT INTO semesters (year_id, code, label)
SELECT y.id, s.code, s.label
FROM (VALUES
    (1, '1-1', 'Semester 1-1'),
    (1, '1-2', 'Semester 1-2'),
    (2, '2-1', 'Semester 2-1'),
    (2, '2-2', 'Semester 2-2'),
    (3, '3-1', 'Semester 3-1'),
    (3, '3-2', 'Semester 3-2'),
    (4, '4-1', 'Semester 4-1'),
    (4, '4-2', 'Semester 4-2')
) AS s(year_num, code, label)
JOIN academic_years y ON y.year_number = s.year_num
ON CONFLICT (code) DO NOTHING;
