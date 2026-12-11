ALTER TABLE tickets
    ADD COLUMN jira_issue_key VARCHAR(32),
    ADD COLUMN jira_issue_url TEXT,
    ADD COLUMN jira_issue_type VARCHAR(30),
    ADD COLUMN jira_status_name VARCHAR(100),
    ADD COLUMN jira_status_summary VARCHAR(24);

ALTER TABLE tickets
    ADD CONSTRAINT uk_tickets_jira_issue_key UNIQUE (jira_issue_key),
    ADD CONSTRAINT chk_tickets_jira_status_summary
        CHECK (
            jira_status_summary IS NULL
            OR jira_status_summary IN (
                'PENDIENTE', 'EN_DESARROLLO', 'COMPLETADO', 'EN_SEGUIMIENTO'
            )
        );
