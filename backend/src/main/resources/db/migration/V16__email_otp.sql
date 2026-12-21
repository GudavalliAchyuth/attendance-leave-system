ALTER TABLE public.users
    ADD COLUMN first_login_email_required BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN otp_email VARCHAR(255);

-- Block legacy shared accounts until the administrator confirms a real inbox.
UPDATE public.users SET first_login_email_required = TRUE
WHERE activation_code_hash IS NOT NULL;

ALTER TABLE public.users DROP CONSTRAINT chk_initial_password_state,
    DROP COLUMN activation_code_hash,
    ADD CONSTRAINT chk_initial_password_state CHECK (
        (initial_password_expires_at IS NULL AND NOT first_login_email_required)
        OR (initial_password_expires_at IS NOT NULL
            AND role IN ('TRAINER','LEARNER') AND last_login_at IS NULL)
    );

CREATE TABLE public.email_otp (
    user_id BIGINT PRIMARY KEY REFERENCES public.users(id) ON DELETE CASCADE,
    digest VARCHAR(64),
    nonce VARCHAR(36) NOT NULL,
    issued_at TIMESTAMPTZ NOT NULL,
    attempts INTEGER NOT NULL DEFAULT 0,
    window_start TIMESTAMPTZ NOT NULL,
    sends INTEGER NOT NULL
);
