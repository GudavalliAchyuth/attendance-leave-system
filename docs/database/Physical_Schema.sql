--
-- PostgreSQL database dump
--

\restrict IKz6KQvP3GbN3b5Gzk9zwerRy7pZxmun1wpw3adref6pxVOLUrCHUOozY4RTfrQ

-- Dumped from database version 17.12
-- Dumped by pg_dump version 17.12

SET statement_timeout = 0;
SET lock_timeout = 0;
SET idle_in_transaction_session_timeout = 0;
SET transaction_timeout = 0;
SET client_encoding = 'UTF8';
SET standard_conforming_strings = on;
SELECT pg_catalog.set_config('search_path', '', false);
SET check_function_bodies = false;
SET xmloption = content;
SET client_min_messages = warning;
SET row_security = off;

--
-- Name: btree_gist; Type: EXTENSION; Schema: -; Owner: -
--

CREATE EXTENSION IF NOT EXISTS btree_gist WITH SCHEMA public;


--
-- Name: EXTENSION btree_gist; Type: COMMENT; Schema: -; Owner: -
--

COMMENT ON EXTENSION btree_gist IS 'support for indexing common datatypes in GiST';


--
-- Name: has_unique_working_days(smallint[]); Type: FUNCTION; Schema: public; Owner: -
--

CREATE FUNCTION public.has_unique_working_days(days smallint[]) RETURNS boolean
    LANGUAGE sql IMMUTABLE STRICT
    AS $$
    SELECT cardinality(days) = (
        SELECT COUNT(DISTINCT day_number)
        FROM unnest(days) AS d(day_number)
    );
$$;


--
-- Name: set_updated_at(); Type: FUNCTION; Schema: public; Owner: -
--

CREATE FUNCTION public.set_updated_at() RETURNS trigger
    LANGUAGE plpgsql
    AS $$
BEGIN
    NEW.updated_at = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$;


SET default_tablespace = '';

SET default_table_access_method = heap;

--
-- Name: attendance; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.attendance (
    id bigint NOT NULL,
    learner_id bigint NOT NULL,
    batch_id bigint NOT NULL,
    attendance_date date NOT NULL,
    status character varying(20) DEFAULT 'PENDING'::character varying NOT NULL,
    leave_fraction numeric(2,1) DEFAULT 0.0 NOT NULL,
    leave_application_id bigint,
    marked_by bigint,
    remarks text,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    version bigint DEFAULT 0 NOT NULL,
    CONSTRAINT chk_attendance_leave_fraction CHECK ((leave_fraction = ANY (ARRAY[0.0, 0.5, 1.0]))),
    CONSTRAINT chk_attendance_leave_reference CHECK ((((leave_fraction = 0.0) AND (leave_application_id IS NULL)) OR ((leave_fraction > 0.0) AND (leave_application_id IS NOT NULL)))),
    CONSTRAINT chk_attendance_leave_status CHECK (((((status)::text = 'ON_LEAVE'::text) AND (leave_fraction = 1.0)) OR (((status)::text <> 'ON_LEAVE'::text) AND (leave_fraction < 1.0)))),
    CONSTRAINT chk_attendance_marked_by CHECK ((((status)::text = 'PENDING'::text) OR (marked_by IS NOT NULL))),
    CONSTRAINT chk_attendance_status CHECK (((status)::text = ANY ((ARRAY['PRESENT'::character varying, 'ABSENT'::character varying, 'LATE'::character varying, 'ON_LEAVE'::character varying, 'PENDING'::character varying])::text[]))),
    CONSTRAINT chk_attendance_version CHECK ((version >= 0))
);


--
-- Name: attendance_audit_logs; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.attendance_audit_logs (
    id bigint NOT NULL,
    attendance_id bigint NOT NULL,
    old_status character varying(20),
    new_status character varying(20) NOT NULL,
    old_values jsonb,
    new_values jsonb NOT NULL,
    changed_by bigint NOT NULL,
    change_reason text NOT NULL,
    changed_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT chk_attendance_audit_new_status CHECK (((new_status)::text = ANY ((ARRAY['PRESENT'::character varying, 'ABSENT'::character varying, 'LATE'::character varying, 'ON_LEAVE'::character varying, 'PENDING'::character varying])::text[]))),
    CONSTRAINT chk_attendance_audit_new_values CHECK ((jsonb_typeof(new_values) = 'object'::text)),
    CONSTRAINT chk_attendance_audit_old_status CHECK (((old_status IS NULL) OR ((old_status)::text = ANY ((ARRAY['PRESENT'::character varying, 'ABSENT'::character varying, 'LATE'::character varying, 'ON_LEAVE'::character varying, 'PENDING'::character varying])::text[])))),
    CONSTRAINT chk_attendance_audit_old_values CHECK (((old_values IS NULL) OR (jsonb_typeof(old_values) = 'object'::text))),
    CONSTRAINT chk_attendance_audit_reason CHECK ((length(TRIM(BOTH FROM change_reason)) > 0))
);


--
-- Name: attendance_audit_logs_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.attendance_audit_logs ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.attendance_audit_logs_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: attendance_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.attendance ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.attendance_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: batches; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.batches (
    id bigint NOT NULL,
    batch_code character varying(50) NOT NULL,
    batch_name character varying(150) NOT NULL,
    course_name character varying(150) NOT NULL,
    start_date date NOT NULL,
    end_date date NOT NULL,
    status character varying(20) DEFAULT 'ACTIVE'::character varying NOT NULL,
    working_days smallint[] DEFAULT ARRAY[(1)::smallint, (2)::smallint, (3)::smallint, (4)::smallint, (5)::smallint] NOT NULL,
    created_by bigint NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT chk_batches_code CHECK ((length(TRIM(BOTH FROM batch_code)) > 0)),
    CONSTRAINT chk_batches_course CHECK ((length(TRIM(BOTH FROM course_name)) > 0)),
    CONSTRAINT chk_batches_dates CHECK ((end_date >= start_date)),
    CONSTRAINT chk_batches_name CHECK ((length(TRIM(BOTH FROM batch_name)) > 0)),
    CONSTRAINT chk_batches_status CHECK (((status)::text = ANY ((ARRAY['ACTIVE'::character varying, 'COMPLETED'::character varying, 'INACTIVE'::character varying])::text[]))),
    CONSTRAINT chk_batches_unique_working_days CHECK (public.has_unique_working_days(working_days)),
    CONSTRAINT chk_batches_working_days CHECK (((array_ndims(working_days) = 1) AND ((cardinality(working_days) >= 1) AND (cardinality(working_days) <= 7)) AND (array_position(working_days, NULL::smallint) IS NULL) AND (working_days <@ ARRAY[(1)::smallint, (2)::smallint, (3)::smallint, (4)::smallint, (5)::smallint, (6)::smallint, (7)::smallint])))
);


--
-- Name: batches_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.batches ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.batches_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: holidays; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.holidays (
    id bigint NOT NULL,
    holiday_name character varying(150) NOT NULL,
    holiday_date date NOT NULL,
    batch_id bigint,
    description text,
    created_by bigint NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT chk_holidays_name CHECK ((length(TRIM(BOTH FROM holiday_name)) > 0))
);


--
-- Name: holidays_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.holidays ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.holidays_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: learner_batches; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.learner_batches (
    id bigint NOT NULL,
    learner_id bigint NOT NULL,
    batch_id bigint NOT NULL,
    assigned_from date NOT NULL,
    assigned_to date,
    assigned_by bigint NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT chk_learner_batches_dates CHECK (((assigned_to IS NULL) OR (assigned_to >= assigned_from)))
);


--
-- Name: learner_batches_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.learner_batches ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.learner_batches_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: learners; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.learners (
    id bigint NOT NULL,
    user_id bigint NOT NULL,
    learner_code character varying(50) NOT NULL,
    institution character varying(200),
    enrollment_date date NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    user_role character varying(20) GENERATED ALWAYS AS ('LEARNER'::character varying(20)) STORED,
    CONSTRAINT chk_learners_code CHECK ((length(TRIM(BOTH FROM learner_code)) > 0))
);


--
-- Name: learners_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.learners ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.learners_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: leave_applications; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.leave_applications (
    id bigint NOT NULL,
    learner_id bigint NOT NULL,
    leave_type character varying(20) NOT NULL,
    from_date date NOT NULL,
    to_date date NOT NULL,
    reason text NOT NULL,
    document_key character varying(500),
    status character varying(20) DEFAULT 'PENDING'::character varying NOT NULL,
    submitted_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    version bigint DEFAULT 0 NOT NULL,
    CONSTRAINT chk_leave_applications_dates CHECK ((to_date >= from_date)),
    CONSTRAINT chk_leave_applications_half_day CHECK ((((leave_type)::text <> 'HALF_DAY'::text) OR (from_date = to_date))),
    CONSTRAINT chk_leave_applications_reason CHECK ((length(TRIM(BOTH FROM reason)) > 0)),
    CONSTRAINT chk_leave_applications_status CHECK (((status)::text = ANY ((ARRAY['PENDING'::character varying, 'APPROVED'::character varying, 'REJECTED'::character varying, 'CANCELLED'::character varying])::text[]))),
    CONSTRAINT chk_leave_applications_type CHECK (((leave_type)::text = ANY ((ARRAY['FULL_DAY'::character varying, 'HALF_DAY'::character varying])::text[]))),
    CONSTRAINT chk_leave_applications_version CHECK ((version >= 0))
);


--
-- Name: leave_applications_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.leave_applications ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.leave_applications_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: leave_approvals; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.leave_approvals (
    id bigint NOT NULL,
    leave_application_id bigint NOT NULL,
    reviewed_by bigint NOT NULL,
    decision character varying(20) NOT NULL,
    remarks text,
    reviewed_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT chk_leave_approvals_decision CHECK (((decision)::text = ANY ((ARRAY['APPROVED'::character varying, 'REJECTED'::character varying])::text[])))
);


--
-- Name: leave_approvals_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.leave_approvals ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.leave_approvals_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: notifications; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.notifications (
    id bigint NOT NULL,
    user_id bigint NOT NULL,
    title character varying(200) NOT NULL,
    message text NOT NULL,
    type character varying(30) NOT NULL,
    is_read boolean DEFAULT false NOT NULL,
    read_at timestamp with time zone,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT chk_notifications_message CHECK ((length(TRIM(BOTH FROM message)) > 0)),
    CONSTRAINT chk_notifications_read_status CHECK ((((is_read = false) AND (read_at IS NULL)) OR ((is_read = true) AND (read_at IS NOT NULL)))),
    CONSTRAINT chk_notifications_title CHECK ((length(TRIM(BOTH FROM title)) > 0)),
    CONSTRAINT chk_notifications_type CHECK (((type)::text = ANY ((ARRAY['ATTENDANCE'::character varying, 'LEAVE'::character varying, 'BATCH'::character varying, 'ACCOUNT'::character varying, 'SYSTEM'::character varying])::text[])))
);


--
-- Name: notifications_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.notifications ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.notifications_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: password_reset_tokens; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.password_reset_tokens (
    id bigint NOT NULL,
    user_id bigint NOT NULL,
    token_hash character varying(255) NOT NULL,
    expires_at timestamp with time zone NOT NULL,
    used_at timestamp with time zone,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT chk_password_reset_token_expiry CHECK ((expires_at > created_at)),
    CONSTRAINT chk_password_reset_token_hash CHECK ((length(TRIM(BOTH FROM token_hash)) > 0)),
    CONSTRAINT chk_password_reset_token_usage CHECK (((used_at IS NULL) OR ((used_at >= created_at) AND (used_at <= expires_at))))
);


--
-- Name: password_reset_tokens_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.password_reset_tokens ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.password_reset_tokens_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: refresh_tokens; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.refresh_tokens (
    id bigint NOT NULL,
    user_id bigint NOT NULL,
    token_hash character varying(255) NOT NULL,
    expires_at timestamp with time zone NOT NULL,
    revoked_at timestamp with time zone,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT chk_refresh_token_expiry CHECK ((expires_at > created_at)),
    CONSTRAINT chk_refresh_token_hash CHECK ((length(TRIM(BOTH FROM token_hash)) > 0)),
    CONSTRAINT chk_refresh_token_revocation CHECK (((revoked_at IS NULL) OR (revoked_at >= created_at)))
);


--
-- Name: refresh_tokens_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.refresh_tokens ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.refresh_tokens_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: system_settings; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.system_settings (
    setting_key character varying(100) NOT NULL,
    setting_value jsonb NOT NULL,
    description text,
    updated_by bigint,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT chk_system_settings_key CHECK ((length(TRIM(BOTH FROM setting_key)) > 0)),
    CONSTRAINT chk_system_settings_value CHECK ((setting_value <> 'null'::jsonb))
);


--
-- Name: trainer_batches; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.trainer_batches (
    id bigint NOT NULL,
    trainer_id bigint NOT NULL,
    batch_id bigint NOT NULL,
    assigned_from date NOT NULL,
    assigned_to date,
    assigned_by bigint NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT chk_trainer_batches_dates CHECK (((assigned_to IS NULL) OR (assigned_to >= assigned_from)))
);


--
-- Name: trainer_batches_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.trainer_batches ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.trainer_batches_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: trainers; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.trainers (
    id bigint NOT NULL,
    user_id bigint NOT NULL,
    trainer_code character varying(50) NOT NULL,
    specialization character varying(150),
    joining_date date,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    user_role character varying(20) GENERATED ALWAYS AS ('TRAINER'::character varying(20)) STORED,
    CONSTRAINT chk_trainers_code CHECK ((length(TRIM(BOTH FROM trainer_code)) > 0))
);


--
-- Name: trainers_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.trainers ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.trainers_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: users; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.users (
    id bigint NOT NULL,
    username character varying(100) NOT NULL,
    email character varying(255) NOT NULL,
    password_hash character varying(255) NOT NULL,
    full_name character varying(150) NOT NULL,
    phone character varying(20),
    role character varying(20) NOT NULL,
    is_active boolean DEFAULT true NOT NULL,
    last_login_at timestamp with time zone,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT chk_users_email CHECK ((length(TRIM(BOTH FROM email)) > 0)),
    CONSTRAINT chk_users_email_format CHECK ((((email)::text = TRIM(BOTH FROM email)) AND ((email)::text ~ '^[^@[:space:]]+@[^@[:space:]]+$'::text))),
    CONSTRAINT chk_users_full_name CHECK ((length(TRIM(BOTH FROM full_name)) > 0)),
    CONSTRAINT chk_users_password CHECK ((length(TRIM(BOTH FROM password_hash)) > 0)),
    CONSTRAINT chk_users_role CHECK (((role)::text = ANY ((ARRAY['ADMIN'::character varying, 'TRAINER'::character varying, 'LEARNER'::character varying])::text[]))),
    CONSTRAINT chk_users_username CHECK ((length(TRIM(BOTH FROM username)) > 0)),
    CONSTRAINT chk_users_username_format CHECK ((((username)::text = TRIM(BOTH FROM username)) AND ((username)::text ~ '^[A-Za-z0-9_.-]+$'::text)))
);


--
-- Name: users_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.users ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.users_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: attendance_audit_logs attendance_audit_logs_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.attendance_audit_logs
    ADD CONSTRAINT attendance_audit_logs_pkey PRIMARY KEY (id);


--
-- Name: attendance attendance_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.attendance
    ADD CONSTRAINT attendance_pkey PRIMARY KEY (id);


--
-- Name: batches batches_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.batches
    ADD CONSTRAINT batches_pkey PRIMARY KEY (id);


--
-- Name: leave_applications ex_approved_leave_overlap; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.leave_applications
    ADD CONSTRAINT ex_approved_leave_overlap EXCLUDE USING gist (learner_id WITH =, daterange(from_date, to_date, '[]'::text) WITH &&) WHERE (((status)::text = 'APPROVED'::text));


--
-- Name: learner_batches ex_learner_batch_overlap; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.learner_batches
    ADD CONSTRAINT ex_learner_batch_overlap EXCLUDE USING gist (learner_id WITH =, daterange(assigned_from, assigned_to, '[]'::text) WITH &&);


--
-- Name: trainer_batches ex_trainer_batch_overlap; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.trainer_batches
    ADD CONSTRAINT ex_trainer_batch_overlap EXCLUDE USING gist (trainer_id WITH =, batch_id WITH =, daterange(assigned_from, assigned_to, '[]'::text) WITH &&);


--
-- Name: holidays holidays_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.holidays
    ADD CONSTRAINT holidays_pkey PRIMARY KEY (id);


--
-- Name: learner_batches learner_batches_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.learner_batches
    ADD CONSTRAINT learner_batches_pkey PRIMARY KEY (id);


--
-- Name: learners learners_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.learners
    ADD CONSTRAINT learners_pkey PRIMARY KEY (id);


--
-- Name: leave_applications leave_applications_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.leave_applications
    ADD CONSTRAINT leave_applications_pkey PRIMARY KEY (id);


--
-- Name: leave_approvals leave_approvals_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.leave_approvals
    ADD CONSTRAINT leave_approvals_pkey PRIMARY KEY (id);


--
-- Name: notifications notifications_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.notifications
    ADD CONSTRAINT notifications_pkey PRIMARY KEY (id);


--
-- Name: password_reset_tokens password_reset_tokens_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.password_reset_tokens
    ADD CONSTRAINT password_reset_tokens_pkey PRIMARY KEY (id);


--
-- Name: refresh_tokens refresh_tokens_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.refresh_tokens
    ADD CONSTRAINT refresh_tokens_pkey PRIMARY KEY (id);


--
-- Name: system_settings system_settings_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.system_settings
    ADD CONSTRAINT system_settings_pkey PRIMARY KEY (setting_key);


--
-- Name: trainer_batches trainer_batches_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.trainer_batches
    ADD CONSTRAINT trainer_batches_pkey PRIMARY KEY (id);


--
-- Name: trainers trainers_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.trainers
    ADD CONSTRAINT trainers_pkey PRIMARY KEY (id);


--
-- Name: attendance uq_attendance_learner_batch_date; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.attendance
    ADD CONSTRAINT uq_attendance_learner_batch_date UNIQUE (learner_id, batch_id, attendance_date);


--
-- Name: batches uq_batches_code; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.batches
    ADD CONSTRAINT uq_batches_code UNIQUE (batch_code);


--
-- Name: holidays uq_holidays_date_batch; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.holidays
    ADD CONSTRAINT uq_holidays_date_batch UNIQUE NULLS NOT DISTINCT (holiday_date, batch_id);


--
-- Name: learner_batches uq_learner_batches_assignment; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.learner_batches
    ADD CONSTRAINT uq_learner_batches_assignment UNIQUE (learner_id, batch_id, assigned_from);


--
-- Name: learners uq_learners_code; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.learners
    ADD CONSTRAINT uq_learners_code UNIQUE (learner_code);


--
-- Name: learners uq_learners_user; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.learners
    ADD CONSTRAINT uq_learners_user UNIQUE (user_id);


--
-- Name: leave_applications uq_leave_application_learner; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.leave_applications
    ADD CONSTRAINT uq_leave_application_learner UNIQUE (id, learner_id);


--
-- Name: leave_approvals uq_leave_final_decision; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.leave_approvals
    ADD CONSTRAINT uq_leave_final_decision UNIQUE (leave_application_id);


--
-- Name: password_reset_tokens uq_password_reset_token_hash; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.password_reset_tokens
    ADD CONSTRAINT uq_password_reset_token_hash UNIQUE (token_hash);


--
-- Name: refresh_tokens uq_refresh_token_hash; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.refresh_tokens
    ADD CONSTRAINT uq_refresh_token_hash UNIQUE (token_hash);


--
-- Name: trainer_batches uq_trainer_batches_assignment; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.trainer_batches
    ADD CONSTRAINT uq_trainer_batches_assignment UNIQUE (trainer_id, batch_id, assigned_from);


--
-- Name: trainers uq_trainers_code; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.trainers
    ADD CONSTRAINT uq_trainers_code UNIQUE (trainer_code);


--
-- Name: trainers uq_trainers_user; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.trainers
    ADD CONSTRAINT uq_trainers_user UNIQUE (user_id);


--
-- Name: users uq_users_id_role; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.users
    ADD CONSTRAINT uq_users_id_role UNIQUE (id, role);


--
-- Name: users users_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.users
    ADD CONSTRAINT users_pkey PRIMARY KEY (id);


--
-- Name: idx_attendance_audit_changed_by; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_attendance_audit_changed_by ON public.attendance_audit_logs USING btree (changed_by);


--
-- Name: idx_attendance_audit_record_date; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_attendance_audit_record_date ON public.attendance_audit_logs USING btree (attendance_id, changed_at DESC);


--
-- Name: idx_attendance_batch_date; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_attendance_batch_date ON public.attendance USING btree (batch_id, attendance_date);


--
-- Name: idx_attendance_date_status; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_attendance_date_status ON public.attendance USING btree (attendance_date, status);


--
-- Name: idx_attendance_learner_date; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_attendance_learner_date ON public.attendance USING btree (learner_id, attendance_date);


--
-- Name: idx_attendance_leave_application; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_attendance_leave_application ON public.attendance USING btree (leave_application_id) WHERE (leave_application_id IS NOT NULL);


--
-- Name: idx_batches_status; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_batches_status ON public.batches USING btree (status);


--
-- Name: idx_holidays_batch_date; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_holidays_batch_date ON public.holidays USING btree (batch_id, holiday_date);


--
-- Name: idx_learner_batches_batch_dates; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_learner_batches_batch_dates ON public.learner_batches USING btree (batch_id, assigned_from, assigned_to);


--
-- Name: idx_learner_batches_learner_dates; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_learner_batches_learner_dates ON public.learner_batches USING btree (learner_id, assigned_from, assigned_to);


--
-- Name: idx_leave_approvals_reviewer; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_leave_approvals_reviewer ON public.leave_approvals USING btree (reviewed_by);


--
-- Name: idx_leave_learner_status; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_leave_learner_status ON public.leave_applications USING btree (learner_id, status);


--
-- Name: idx_leave_status_submitted; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_leave_status_submitted ON public.leave_applications USING btree (status, submitted_at DESC);


--
-- Name: idx_notifications_unread; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_notifications_unread ON public.notifications USING btree (user_id, created_at DESC) WHERE (is_read = false);


--
-- Name: idx_notifications_user_created; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_notifications_user_created ON public.notifications USING btree (user_id, created_at DESC);


--
-- Name: idx_password_reset_expiry; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_password_reset_expiry ON public.password_reset_tokens USING btree (expires_at);


--
-- Name: idx_password_reset_user; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_password_reset_user ON public.password_reset_tokens USING btree (user_id);


--
-- Name: idx_refresh_tokens_expiry; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_refresh_tokens_expiry ON public.refresh_tokens USING btree (expires_at);


--
-- Name: idx_refresh_tokens_user; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_refresh_tokens_user ON public.refresh_tokens USING btree (user_id);


--
-- Name: idx_trainer_batches_batch_dates; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_trainer_batches_batch_dates ON public.trainer_batches USING btree (batch_id, assigned_from, assigned_to);


--
-- Name: idx_trainer_batches_trainer_dates; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_trainer_batches_trainer_dates ON public.trainer_batches USING btree (trainer_id, assigned_from, assigned_to);


--
-- Name: idx_users_role_active; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_users_role_active ON public.users USING btree (role, is_active);


--
-- Name: uq_learner_open_assignment; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_learner_open_assignment ON public.learner_batches USING btree (learner_id) WHERE (assigned_to IS NULL);


--
-- Name: uq_trainer_open_batch_assignment; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_trainer_open_batch_assignment ON public.trainer_batches USING btree (trainer_id, batch_id) WHERE (assigned_to IS NULL);


--
-- Name: uq_users_email; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_users_email ON public.users USING btree (lower((email)::text));


--
-- Name: uq_users_username; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_users_username ON public.users USING btree (lower((username)::text));


--
-- Name: attendance trg_attendance_updated_at; Type: TRIGGER; Schema: public; Owner: -
--

CREATE TRIGGER trg_attendance_updated_at BEFORE UPDATE ON public.attendance FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();


--
-- Name: batches trg_batches_updated_at; Type: TRIGGER; Schema: public; Owner: -
--

CREATE TRIGGER trg_batches_updated_at BEFORE UPDATE ON public.batches FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();


--
-- Name: learners trg_learners_updated_at; Type: TRIGGER; Schema: public; Owner: -
--

CREATE TRIGGER trg_learners_updated_at BEFORE UPDATE ON public.learners FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();


--
-- Name: leave_applications trg_leave_applications_updated_at; Type: TRIGGER; Schema: public; Owner: -
--

CREATE TRIGGER trg_leave_applications_updated_at BEFORE UPDATE ON public.leave_applications FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();


--
-- Name: system_settings trg_system_settings_updated_at; Type: TRIGGER; Schema: public; Owner: -
--

CREATE TRIGGER trg_system_settings_updated_at BEFORE UPDATE ON public.system_settings FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();


--
-- Name: trainers trg_trainers_updated_at; Type: TRIGGER; Schema: public; Owner: -
--

CREATE TRIGGER trg_trainers_updated_at BEFORE UPDATE ON public.trainers FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();


--
-- Name: users trg_users_updated_at; Type: TRIGGER; Schema: public; Owner: -
--

CREATE TRIGGER trg_users_updated_at BEFORE UPDATE ON public.users FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();


--
-- Name: attendance_audit_logs fk_attendance_audit_record; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.attendance_audit_logs
    ADD CONSTRAINT fk_attendance_audit_record FOREIGN KEY (attendance_id) REFERENCES public.attendance(id) ON DELETE RESTRICT;


--
-- Name: attendance_audit_logs fk_attendance_audit_user; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.attendance_audit_logs
    ADD CONSTRAINT fk_attendance_audit_user FOREIGN KEY (changed_by) REFERENCES public.users(id) ON DELETE RESTRICT;


--
-- Name: attendance fk_attendance_batch; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.attendance
    ADD CONSTRAINT fk_attendance_batch FOREIGN KEY (batch_id) REFERENCES public.batches(id) ON DELETE RESTRICT;


--
-- Name: attendance fk_attendance_learner; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.attendance
    ADD CONSTRAINT fk_attendance_learner FOREIGN KEY (learner_id) REFERENCES public.learners(id) ON DELETE RESTRICT;


--
-- Name: attendance fk_attendance_leave_application; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.attendance
    ADD CONSTRAINT fk_attendance_leave_application FOREIGN KEY (leave_application_id) REFERENCES public.leave_applications(id) ON DELETE RESTRICT;


--
-- Name: attendance fk_attendance_leave_learner; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.attendance
    ADD CONSTRAINT fk_attendance_leave_learner FOREIGN KEY (leave_application_id, learner_id) REFERENCES public.leave_applications(id, learner_id) ON DELETE RESTRICT;


--
-- Name: attendance fk_attendance_marked_by; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.attendance
    ADD CONSTRAINT fk_attendance_marked_by FOREIGN KEY (marked_by) REFERENCES public.users(id) ON DELETE RESTRICT;


--
-- Name: batches fk_batches_created_by; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.batches
    ADD CONSTRAINT fk_batches_created_by FOREIGN KEY (created_by) REFERENCES public.users(id) ON DELETE RESTRICT;


--
-- Name: holidays fk_holidays_batch; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.holidays
    ADD CONSTRAINT fk_holidays_batch FOREIGN KEY (batch_id) REFERENCES public.batches(id) ON DELETE RESTRICT;


--
-- Name: holidays fk_holidays_created_by; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.holidays
    ADD CONSTRAINT fk_holidays_created_by FOREIGN KEY (created_by) REFERENCES public.users(id) ON DELETE RESTRICT;


--
-- Name: learner_batches fk_learner_batches_assigned_by; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.learner_batches
    ADD CONSTRAINT fk_learner_batches_assigned_by FOREIGN KEY (assigned_by) REFERENCES public.users(id) ON DELETE RESTRICT;


--
-- Name: learner_batches fk_learner_batches_batch; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.learner_batches
    ADD CONSTRAINT fk_learner_batches_batch FOREIGN KEY (batch_id) REFERENCES public.batches(id) ON DELETE RESTRICT;


--
-- Name: learner_batches fk_learner_batches_learner; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.learner_batches
    ADD CONSTRAINT fk_learner_batches_learner FOREIGN KEY (learner_id) REFERENCES public.learners(id) ON DELETE RESTRICT;


--
-- Name: learners fk_learners_user; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.learners
    ADD CONSTRAINT fk_learners_user FOREIGN KEY (user_id) REFERENCES public.users(id) ON DELETE RESTRICT;


--
-- Name: learners fk_learners_user_role; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.learners
    ADD CONSTRAINT fk_learners_user_role FOREIGN KEY (user_id, user_role) REFERENCES public.users(id, role) ON DELETE RESTRICT;


--
-- Name: leave_applications fk_leave_applications_learner; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.leave_applications
    ADD CONSTRAINT fk_leave_applications_learner FOREIGN KEY (learner_id) REFERENCES public.learners(id) ON DELETE RESTRICT;


--
-- Name: leave_approvals fk_leave_approvals_application; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.leave_approvals
    ADD CONSTRAINT fk_leave_approvals_application FOREIGN KEY (leave_application_id) REFERENCES public.leave_applications(id) ON DELETE RESTRICT;


--
-- Name: leave_approvals fk_leave_approvals_reviewer; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.leave_approvals
    ADD CONSTRAINT fk_leave_approvals_reviewer FOREIGN KEY (reviewed_by) REFERENCES public.users(id) ON DELETE RESTRICT;


--
-- Name: notifications fk_notifications_user; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.notifications
    ADD CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES public.users(id) ON DELETE RESTRICT;


--
-- Name: password_reset_tokens fk_password_reset_tokens_user; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.password_reset_tokens
    ADD CONSTRAINT fk_password_reset_tokens_user FOREIGN KEY (user_id) REFERENCES public.users(id) ON DELETE RESTRICT;


--
-- Name: refresh_tokens fk_refresh_tokens_user; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.refresh_tokens
    ADD CONSTRAINT fk_refresh_tokens_user FOREIGN KEY (user_id) REFERENCES public.users(id) ON DELETE RESTRICT;


--
-- Name: system_settings fk_system_settings_updated_by; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.system_settings
    ADD CONSTRAINT fk_system_settings_updated_by FOREIGN KEY (updated_by) REFERENCES public.users(id) ON DELETE RESTRICT;


--
-- Name: trainer_batches fk_trainer_batches_assigned_by; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.trainer_batches
    ADD CONSTRAINT fk_trainer_batches_assigned_by FOREIGN KEY (assigned_by) REFERENCES public.users(id) ON DELETE RESTRICT;


--
-- Name: trainer_batches fk_trainer_batches_batch; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.trainer_batches
    ADD CONSTRAINT fk_trainer_batches_batch FOREIGN KEY (batch_id) REFERENCES public.batches(id) ON DELETE RESTRICT;


--
-- Name: trainer_batches fk_trainer_batches_trainer; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.trainer_batches
    ADD CONSTRAINT fk_trainer_batches_trainer FOREIGN KEY (trainer_id) REFERENCES public.trainers(id) ON DELETE RESTRICT;


--
-- Name: trainers fk_trainers_user; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.trainers
    ADD CONSTRAINT fk_trainers_user FOREIGN KEY (user_id) REFERENCES public.users(id) ON DELETE RESTRICT;


--
-- Name: trainers fk_trainers_user_role; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.trainers
    ADD CONSTRAINT fk_trainers_user_role FOREIGN KEY (user_id, user_role) REFERENCES public.users(id, role) ON DELETE RESTRICT;


--
-- PostgreSQL database dump complete
--

\unrestrict IKz6KQvP3GbN3b5Gzk9zwerRy7pZxmun1wpw3adref6pxVOLUrCHUOozY4RTfrQ