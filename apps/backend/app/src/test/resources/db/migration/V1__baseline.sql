--
-- PostgreSQL database dump
--


-- Dumped from database version 18.6 (Debian 18.6-1.pgdg13+2)
-- Dumped by pg_dump version 18.6 (Debian 18.6-1.pgdg13+2)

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
-- Name: account_token_kind; Type: TYPE; Schema: public; Owner: -
--

CREATE TYPE public.account_token_kind AS ENUM (
    'reset',
    'verify'
);


--
-- Name: feedback_kind; Type: TYPE; Schema: public; Owner: -
--

CREATE TYPE public.feedback_kind AS ENUM (
    'natural',
    'corrected',
    'unclear'
);


--
-- Name: memory_rating; Type: TYPE; Schema: public; Owner: -
--

CREATE TYPE public.memory_rating AS ENUM (
    'again',
    'hard',
    'good',
    'easy'
);


--
-- Name: memory_state; Type: TYPE; Schema: public; Owner: -
--

CREATE TYPE public.memory_state AS ENUM (
    'learning',
    'review',
    'relearning'
);


--
-- Name: placement_kind; Type: TYPE; Schema: public; Owner: -
--

CREATE TYPE public.placement_kind AS ENUM (
    'taken',
    'skipped'
);


--
-- Name: review_format; Type: TYPE; Schema: public; Owner: -
--

CREATE TYPE public.review_format AS ENUM (
    'recognition',
    'recall',
    'sentence'
);


--
-- Name: scaffold; Type: TYPE; Schema: public; Owner: -
--

CREATE TYPE public.scaffold AS ENUM (
    'es',
    'none'
);


--
-- Name: sentence_grade; Type: TYPE; Schema: public; Owner: -
--

CREATE TYPE public.sentence_grade AS ENUM (
    'close',
    'missed'
);


SET default_tablespace = '';

SET default_table_access_method = heap;

--
-- Name: account_tokens; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.account_tokens (
    token_digest text NOT NULL,
    player_id uuid NOT NULL,
    kind public.account_token_kind NOT NULL,
    expires_at timestamp with time zone NOT NULL,
    used_at timestamp with time zone,
    CONSTRAINT account_tokens_token_digest_hex CHECK ((token_digest ~ '^[0-9a-f]{64}$'::text))
);


--
-- Name: band_starts; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.band_starts (
    player_id uuid NOT NULL,
    band integer NOT NULL,
    started_at timestamp with time zone NOT NULL,
    CONSTRAINT band_starts_band_known CHECK (((band >= 1) AND (band <= 3)))
);


--
-- Name: cards; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.cards (
    player_id uuid NOT NULL,
    word_id text NOT NULL,
    state public.memory_state NOT NULL,
    step integer,
    stability double precision,
    difficulty double precision,
    last_review_at timestamp with time zone,
    last_rating public.memory_rating,
    entered_at timestamp with time zone NOT NULL,
    retained_at timestamp with time zone,
    CONSTRAINT cards_memory_bounds CHECK ((((stability IS NULL) OR (stability > (0)::double precision)) AND ((difficulty IS NULL) OR ((difficulty >= (1)::double precision) AND (difficulty <= (10)::double precision))))),
    CONSTRAINT cards_retained_at_last_review CHECK (((retained_at IS NULL) OR (retained_at = last_review_at))),
    CONSTRAINT cards_review_terms CHECK (((num_nulls(stability, difficulty, last_review_at, last_rating) = ANY (ARRAY[0, 4])) AND ((last_review_at IS NOT NULL) OR ((state)::text = 'learning'::text)))),
    CONSTRAINT cards_step_terms CHECK ((((step IS NULL) = ((state)::text = 'review'::text)) AND ((step IS NULL) OR (step >= 0))))
);


--
-- Name: pending_reviews; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.pending_reviews (
    player_id uuid NOT NULL,
    word_id text NOT NULL,
    hint_shown boolean NOT NULL,
    near_miss_answer text,
    shown_frame text,
    typed_sentence text
);


--
-- Name: placement_scores; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.placement_scores (
    player_id uuid NOT NULL,
    band integer NOT NULL,
    score integer NOT NULL,
    taken_at timestamp with time zone NOT NULL,
    CONSTRAINT placement_scores_band_known CHECK (((band >= 1) AND (band <= 3))),
    CONSTRAINT placement_scores_score_range CHECK (((score >= 0) AND (score <= 30)))
);


--
-- Name: placement_words; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.placement_words (
    player_id uuid NOT NULL,
    band integer NOT NULL,
    "position" integer NOT NULL,
    word_id text NOT NULL,
    CONSTRAINT placement_words_band_known CHECK (((band >= 1) AND (band <= 3))),
    CONSTRAINT placement_words_position_positive CHECK (("position" >= 1))
);


--
-- Name: placements; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.placements (
    player_id uuid NOT NULL,
    kind public.placement_kind NOT NULL,
    decided_at timestamp with time zone NOT NULL
);


--
-- Name: players; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.players (
    id uuid NOT NULL,
    email text NOT NULL,
    password_hash text NOT NULL,
    created_at timestamp with time zone NOT NULL,
    email_verified_at timestamp with time zone,
    scaffold public.scaffold NOT NULL,
    scaffold_version integer DEFAULT 0 NOT NULL
);


--
-- Name: retained_lessons; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.retained_lessons (
    player_id uuid NOT NULL,
    lesson_id text NOT NULL,
    retained_at timestamp with time zone NOT NULL
);


--
-- Name: review_log; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.review_log (
    id bigint NOT NULL,
    player_id uuid NOT NULL,
    word_id text NOT NULL,
    reviewed_at timestamp with time zone NOT NULL,
    format public.review_format NOT NULL,
    answer text NOT NULL,
    near_miss_answer text,
    hint_shown boolean NOT NULL,
    rating public.memory_rating NOT NULL,
    elapsed_days integer,
    before_state public.memory_state NOT NULL,
    before_step integer,
    before_stability double precision,
    before_difficulty double precision,
    before_last_review_at timestamp with time zone,
    before_last_rating public.memory_rating,
    before_entered_at timestamp with time zone NOT NULL,
    before_retained_at timestamp with time zone,
    after_state public.memory_state NOT NULL,
    after_step integer,
    after_stability double precision NOT NULL,
    after_difficulty double precision NOT NULL,
    after_last_review_at timestamp with time zone NOT NULL,
    after_last_rating public.memory_rating NOT NULL,
    after_entered_at timestamp with time zone NOT NULL,
    after_retained_at timestamp with time zone,
    shown_frame text,
    sentence_grade public.sentence_grade,
    CONSTRAINT review_log_elapsed_days_terms CHECK ((((elapsed_days IS NULL) = (before_last_review_at IS NULL)) AND ((elapsed_days IS NULL) OR (elapsed_days >= 0)))),
    CONSTRAINT review_log_sentence_grade_terms CHECK (((sentence_grade IS NULL) OR ((format)::text = 'sentence'::text)))
);


--
-- Name: review_log_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.review_log ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.review_log_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: sentence_feedback_requests; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.sentence_feedback_requests (
    id uuid NOT NULL,
    player_id uuid NOT NULL,
    word_id text NOT NULL,
    sentence text NOT NULL,
    reading text NOT NULL,
    asked_at timestamp with time zone NOT NULL,
    kind public.feedback_kind,
    correction text,
    model_id text,
    prompt_id text,
    served_model text,
    prompt_tokens integer,
    cached_tokens integer,
    completion_tokens integer,
    failure text,
    CONSTRAINT sentence_feedback_requests_answer_whole CHECK ((num_nonnulls(kind, model_id, prompt_id, served_model, prompt_tokens, cached_tokens, completion_tokens) = ANY (ARRAY[0, 7]))),
    CONSTRAINT sentence_feedback_requests_correction_when_corrected CHECK (((correction IS NOT NULL) = (NOT (kind IS DISTINCT FROM 'corrected'::public.feedback_kind)))),
    CONSTRAINT sentence_feedback_requests_one_end CHECK ((num_nonnulls(kind, failure) <= 1))
);


--
-- Name: sessions; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.sessions (
    token_digest text CONSTRAINT sessions_token_not_null NOT NULL,
    player_id uuid NOT NULL,
    expires_at timestamp with time zone NOT NULL,
    CONSTRAINT sessions_token_digest_hex CHECK ((token_digest ~ '^[0-9a-f]{64}$'::text))
);


--
-- Name: account_tokens account_tokens_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.account_tokens
    ADD CONSTRAINT account_tokens_pkey PRIMARY KEY (token_digest);


--
-- Name: band_starts band_starts_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.band_starts
    ADD CONSTRAINT band_starts_pkey PRIMARY KEY (player_id, band);


--
-- Name: cards cards_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.cards
    ADD CONSTRAINT cards_pkey PRIMARY KEY (player_id, word_id);


--
-- Name: pending_reviews pending_reviews_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.pending_reviews
    ADD CONSTRAINT pending_reviews_pkey PRIMARY KEY (player_id, word_id);


--
-- Name: placement_scores placement_scores_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.placement_scores
    ADD CONSTRAINT placement_scores_pkey PRIMARY KEY (player_id, band);


--
-- Name: placement_words placement_words_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.placement_words
    ADD CONSTRAINT placement_words_pkey PRIMARY KEY (player_id, band, "position");


--
-- Name: placement_words placement_words_word_unique; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.placement_words
    ADD CONSTRAINT placement_words_word_unique UNIQUE (player_id, band, word_id);


--
-- Name: placements placements_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.placements
    ADD CONSTRAINT placements_pkey PRIMARY KEY (player_id);


--
-- Name: players players_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.players
    ADD CONSTRAINT players_pkey PRIMARY KEY (id);


--
-- Name: retained_lessons retained_lessons_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.retained_lessons
    ADD CONSTRAINT retained_lessons_pkey PRIMARY KEY (player_id, lesson_id);


--
-- Name: review_log review_log_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.review_log
    ADD CONSTRAINT review_log_pkey PRIMARY KEY (id);


--
-- Name: sentence_feedback_requests sentence_feedback_requests_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.sentence_feedback_requests
    ADD CONSTRAINT sentence_feedback_requests_pkey PRIMARY KEY (id);


--
-- Name: sessions sessions_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.sessions
    ADD CONSTRAINT sessions_pkey PRIMARY KEY (token_digest);


--
-- Name: players_email_unique; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX players_email_unique ON public.players USING btree (lower(email));


--
-- Name: review_log_player_order; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX review_log_player_order ON public.review_log USING btree (player_id, reviewed_at, id);


--
-- Name: sentence_feedback_requests_answered_reading; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX sentence_feedback_requests_answered_reading ON public.sentence_feedback_requests USING btree (reading, asked_at) WHERE (kind IS NOT NULL);


--
-- Name: sentence_feedback_requests_asked_at; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX sentence_feedback_requests_asked_at ON public.sentence_feedback_requests USING btree (asked_at);


--
-- Name: account_tokens account_tokens_player_id_players_id_fk; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.account_tokens
    ADD CONSTRAINT account_tokens_player_id_players_id_fk FOREIGN KEY (player_id) REFERENCES public.players(id) ON DELETE CASCADE;


--
-- Name: band_starts band_starts_player_id_players_id_fk; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.band_starts
    ADD CONSTRAINT band_starts_player_id_players_id_fk FOREIGN KEY (player_id) REFERENCES public.players(id) ON DELETE CASCADE;


--
-- Name: cards cards_player_id_players_id_fk; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.cards
    ADD CONSTRAINT cards_player_id_players_id_fk FOREIGN KEY (player_id) REFERENCES public.players(id) ON DELETE CASCADE;


--
-- Name: pending_reviews pending_reviews_card_fk; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.pending_reviews
    ADD CONSTRAINT pending_reviews_card_fk FOREIGN KEY (player_id, word_id) REFERENCES public.cards(player_id, word_id) ON DELETE CASCADE;


--
-- Name: pending_reviews pending_reviews_player_id_players_id_fk; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.pending_reviews
    ADD CONSTRAINT pending_reviews_player_id_players_id_fk FOREIGN KEY (player_id) REFERENCES public.players(id) ON DELETE CASCADE;


--
-- Name: placement_scores placement_scores_placement_fk; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.placement_scores
    ADD CONSTRAINT placement_scores_placement_fk FOREIGN KEY (player_id) REFERENCES public.placements(player_id) ON DELETE CASCADE;


--
-- Name: placement_words placement_words_placement_fk; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.placement_words
    ADD CONSTRAINT placement_words_placement_fk FOREIGN KEY (player_id) REFERENCES public.placements(player_id) ON DELETE CASCADE;


--
-- Name: placements placements_player_id_players_id_fk; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.placements
    ADD CONSTRAINT placements_player_id_players_id_fk FOREIGN KEY (player_id) REFERENCES public.players(id) ON DELETE CASCADE;


--
-- Name: retained_lessons retained_lessons_player_id_players_id_fk; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.retained_lessons
    ADD CONSTRAINT retained_lessons_player_id_players_id_fk FOREIGN KEY (player_id) REFERENCES public.players(id) ON DELETE CASCADE;


--
-- Name: review_log review_log_player_id_players_id_fk; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.review_log
    ADD CONSTRAINT review_log_player_id_players_id_fk FOREIGN KEY (player_id) REFERENCES public.players(id) ON DELETE CASCADE;


--
-- Name: sentence_feedback_requests sentence_feedback_requests_player_id_players_id_fk; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.sentence_feedback_requests
    ADD CONSTRAINT sentence_feedback_requests_player_id_players_id_fk FOREIGN KEY (player_id) REFERENCES public.players(id) ON DELETE CASCADE;


--
-- Name: sessions sessions_player_id_players_id_fk; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.sessions
    ADD CONSTRAINT sessions_player_id_players_id_fk FOREIGN KEY (player_id) REFERENCES public.players(id) ON DELETE CASCADE;


--
-- PostgreSQL database dump complete
--


