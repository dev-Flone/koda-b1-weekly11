-- Active: 1796896836276@@127.0.0.1@5432@helpdesk_db@public
-- Active: 1796896836276@@127.0.0.1@5432@kairn

UPDATE users
SET password_hash = '$2a$10$QwMoP4UwHvR8jkI/rP4Ige5HUzgxqHzOzgh4Jg.1YCBSk.qpueH4S'
WHERE username = 'admin';

UPDATE users
SET password_hash = '$2a$10$Oo8PdKpcUhLJuz1bRxZo/OYdttmICRobHXn5UrbAOMGhdhtqVQtzy'
WHERE username = 'supervisor.it';

UPDATE users
SET password_hash = '$2a$10$2.KYGbOpzU14hajBEgDTeutianX6OYzGOFQwUCkSpU0VZXj3VMXhu'
WHERE username = 'agent.it01';

UPDATE users
SET password_hash = '$2a$10$2.KYGbOpzU14hajBEgDTeutianX6OYzGOFQwUCkSpU0VZXj3VMXhu'
WHERE username = 'agent.it02';


drop DATABASE helpdesk_db;

CREATE DATABASE helpdesk_db;

