ALTER TABLE tickets
    ADD CONSTRAINT chk_tickets_type
    CHECK (ticket_type IN ('INCIDENT', 'SERVICE_REQUEST'));
