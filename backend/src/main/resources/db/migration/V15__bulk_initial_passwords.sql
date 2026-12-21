ALTER TABLE public.users
    ADD COLUMN initial_password_expires_at TIMESTAMPTZ,
    ADD COLUMN activation_code_hash VARCHAR(255),
    ADD CONSTRAINT chk_initial_password_state CHECK (
        (initial_password_expires_at IS NULL AND activation_code_hash IS NULL)
        OR (initial_password_expires_at IS NOT NULL
            AND role IN ('TRAINER','LEARNER') AND last_login_at IS NULL)
    );
