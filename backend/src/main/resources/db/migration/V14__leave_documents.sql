CREATE TABLE public.leave_documents (
    leave_id bigint PRIMARY KEY REFERENCES public.leave_applications(id) ON DELETE CASCADE,
    extension varchar(3) NOT NULL CHECK (extension IN ('pdf','jpg','png')),
    payload bytea NOT NULL CHECK (octet_length(payload) BETWEEN 1 AND 921600)
);
