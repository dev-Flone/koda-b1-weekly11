INSERT INTO support_teams (code, name, description, is_active)
VALUES
    ('IT-SUPPORT', 'IT Support', 'Handles internal IT incidents and service requests', TRUE),
    ('HR-SUPPORT', 'Human Resources Support', 'Handles employee and human resources inquiries', TRUE)
ON CONFLICT (code) DO NOTHING;

INSERT INTO categories (support_team_id, code, name, description, is_active)
SELECT teams.id, categories.code, categories.name, categories.description, TRUE
FROM (
    VALUES
        ('IT-SUPPORT', 'HARDWARE', 'Hardware Issue', 'Computer, printer and peripheral problems'),
        ('IT-SUPPORT', 'SOFTWARE', 'Software Issue', 'Application, operating system and software problems'),
        ('IT-SUPPORT', 'NETWORK', 'Network Issue', 'Internet and internal network problems'),
        ('HR-SUPPORT', 'EMPLOYEE', 'Employee Inquiry', 'Employee administration and HR inquiries')
) AS categories(team_code, code, name, description)
JOIN support_teams teams ON teams.code = categories.team_code
ON CONFLICT (code) DO NOTHING;
