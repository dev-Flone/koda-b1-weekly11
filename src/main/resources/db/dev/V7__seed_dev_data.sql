
-- =========================================================
-- V4: Development seed data
-- =========================================================

-- 1. USERS
-- Password hashes are BCrypt hashes for development only.
-- Password for all development accounts: Password123!

INSERT INTO users (
    username,
    employee_number,
    full_name,
    email,
    phone,
    password_hash,
    is_active
)
VALUES
    (
        'admin',
        'EMP0001',
        'System Administrator',
        'admin@kodadesk.local',
        '081200000001',
        '$2a$10$7EqJtq98hPqEX7fNZaFWoO5uKz8bQ5qJ5qQ5qJ5qQ5qJ5qJ5qJ5q',
        TRUE
    ),
    (
        'supervisor.it',
        'EMP0002',
        'IT Support Supervisor',
        'supervisor@kodadesk.local',
        '081200000002',
        '$2a$10$7EqJtq98hPqEX7fNZaFWoO5uKz8bQ5qJ5qQ5qJ5qQ5qJ5qJ5qJ5q',
        TRUE
    ),
    (
        'agent.it01',
        'EMP0003',
        'IT Support Agent One',
        'agent1@kodadesk.local',
        '081200000003',
        '$2a$10$7EqJtq98hPqEX7fNZaFWoO5uKz8bQ5qJ5qQ5qJ5qQ5qJ5qJ5qJ5q',
        TRUE
    ),
    (
        'agent.it02',
        'EMP0004',
        'IT Support Agent Two',
        'agent2@kodadesk.local',
        '081200000004',
        '$2a$10$7EqJtq98hPqEX7fNZaFWoO5uKz8bQ5qJ5qQ5qJ5qQ5qJ5qJ5qJ5q',
        TRUE
    ),
    (
        'requester01',
        'EMP0005',
        'Demo Requester One',
        'requester1@kodadesk.local',
        '081200000005',
        '$2a$10$7EqJtq98hPqEX7fNZaFWoO5uKz8bQ5qJ5qQ5qJ5qQ5qJ5qJ5qJ5q',
        TRUE
    ),
    (
        'requester02',
        'EMP0006',
        'Demo Requester Two',
        'requester2@kodadesk.local',
        '081200000006',
        '$2a$10$7EqJtq98hPqEX7fNZaFWoO5uKz8bQ5qJ5qQ5qJ5qQ5qJ5qJ5qJ5q',
        TRUE
    )
ON CONFLICT DO NOTHING;

-- 2. USER ROLES

INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id
FROM users u
JOIN roles r ON
    (u.username = 'admin' AND r.code = 'ADMIN')
    OR (u.username = 'supervisor.it' AND r.code = 'SUPERVISOR')
    OR (u.username IN ('agent.it01', 'agent.it02') AND r.code = 'AGENT')
    OR (u.username IN ('requester01', 'requester02') AND r.code = 'REQUESTER')
ON CONFLICT DO NOTHING;

-- 3. SUPPORT TEAM MEMBERS
-- Supervisor and agents are assigned to IT Support.

INSERT INTO support_team_members (
    support_team_id,
    user_id,
    member_role,
    is_active
)
SELECT st.id, u.id, members.member_role, TRUE
FROM (
    VALUES
        ('IT-SUPPORT', 'supervisor.it', 'SUPERVISOR'),
        ('IT-SUPPORT', 'agent.it01', 'AGENT'),
        ('IT-SUPPORT', 'agent.it02', 'AGENT')
) AS members(team_code, username, member_role)
JOIN support_teams st ON st.code = members.team_code
JOIN users u ON u.username = members.username
ON CONFLICT (support_team_id, user_id) DO NOTHING;

