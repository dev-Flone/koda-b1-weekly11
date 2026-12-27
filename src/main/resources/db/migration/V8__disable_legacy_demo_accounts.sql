UPDATE users
SET is_active = FALSE
WHERE username IN (
    'admin',
    'supervisor.it',
    'agent.it01',
    'agent.it02',
    'requester01',
    'requester02'
);

UPDATE support_team_members
SET is_active = FALSE
WHERE user_id IN (
    SELECT id
    FROM users
    WHERE username IN ('supervisor.it', 'agent.it01', 'agent.it02')
);
