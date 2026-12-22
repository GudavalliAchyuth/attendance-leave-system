CREATE TABLE public.alert_email_queue (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id bigint NOT NULL REFERENCES public.users(id) ON DELETE CASCADE,
    kind text NOT NULL CHECK (kind IN ('LOW','AT_RISK','TRAINER','APPROVED','REJECTED')),
    event_key text NOT NULL,
    event_day date NOT NULL,
    recipient_digest bytea,
    message text,
    state text NOT NULL DEFAULT 'READY'
        CHECK (state IN ('READY','CLAIMED','ACCEPTED','FAILED','SKIPPED')),
    created_at timestamptz NOT NULL DEFAULT current_timestamp,
    UNIQUE (user_id, event_key)
);
CREATE INDEX alert_email_ready ON public.alert_email_queue(id) WHERE state='READY';
CREATE INDEX alert_email_history ON public.alert_email_queue(user_id,kind,event_day);
