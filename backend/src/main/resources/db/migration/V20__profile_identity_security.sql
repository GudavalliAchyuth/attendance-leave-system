CREATE OR REPLACE FUNCTION public.update_account_security_version()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    IF NEW.password_hash IS DISTINCT FROM OLD.password_hash
       OR NEW.is_active IS DISTINCT FROM OLD.is_active
       OR NEW.role IS DISTINCT FROM OLD.role
       OR NEW.email IS DISTINCT FROM OLD.email
       OR NEW.username IS DISTINCT FROM OLD.username
    THEN
        NEW.security_version := OLD.security_version + 1;
    ELSE
        NEW.security_version := OLD.security_version;
    END IF;

    RETURN NEW;
END;
$$;

-- Separate challenge state: never reuse login OTPs for email changes.
CREATE TABLE public.profile_email_change (
    user_id BIGINT PRIMARY KEY REFERENCES public.users(id) ON DELETE CASCADE,
    new_email VARCHAR(255) NOT NULL,
    security_version BIGINT NOT NULL CHECK (security_version >= 0),
    digest VARCHAR(64),
    nonce UUID NOT NULL,
    issued_at TIMESTAMPTZ NOT NULL,
    window_start TIMESTAMPTZ NOT NULL,
    attempts INTEGER NOT NULL DEFAULT 0 CHECK (attempts BETWEEN 0 AND 5),
    sends INTEGER NOT NULL CHECK (sends BETWEEN 1 AND 5)
);
