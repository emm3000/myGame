CREATE TYPE "public"."feedback_kind" AS ENUM('natural', 'corrected', 'unclear');--> statement-breakpoint
CREATE TABLE "sentence_feedback_requests" (
	"id" uuid PRIMARY KEY NOT NULL,
	"player_id" uuid NOT NULL,
	"word_id" text NOT NULL,
	"sentence" text NOT NULL,
	"reading" text NOT NULL,
	"asked_at" timestamp with time zone NOT NULL,
	"kind" "feedback_kind",
	"correction" text,
	"model_id" text,
	"prompt_id" text,
	"served_model" text,
	"prompt_tokens" integer,
	"cached_tokens" integer,
	"completion_tokens" integer,
	"failure" text,
	CONSTRAINT "sentence_feedback_requests_one_end" CHECK (num_nonnulls("sentence_feedback_requests"."kind", "sentence_feedback_requests"."failure") <= 1),
	CONSTRAINT "sentence_feedback_requests_answer_whole" CHECK (num_nonnulls("sentence_feedback_requests"."kind", "sentence_feedback_requests"."model_id", "sentence_feedback_requests"."prompt_id", "sentence_feedback_requests"."served_model", "sentence_feedback_requests"."prompt_tokens", "sentence_feedback_requests"."cached_tokens", "sentence_feedback_requests"."completion_tokens") IN (0, 7)),
	CONSTRAINT "sentence_feedback_requests_correction_when_corrected" CHECK (("sentence_feedback_requests"."correction" IS NOT NULL) = ("sentence_feedback_requests"."kind" IS NOT DISTINCT FROM 'corrected'))
);
--> statement-breakpoint
ALTER TABLE "sentence_feedback_requests" ADD CONSTRAINT "sentence_feedback_requests_player_id_players_id_fk" FOREIGN KEY ("player_id") REFERENCES "public"."players"("id") ON DELETE cascade ON UPDATE no action;--> statement-breakpoint
CREATE INDEX "sentence_feedback_requests_answered_reading" ON "sentence_feedback_requests" USING btree ("reading","asked_at") WHERE "sentence_feedback_requests"."kind" IS NOT NULL;--> statement-breakpoint
CREATE INDEX "sentence_feedback_requests_asked_at" ON "sentence_feedback_requests" USING btree ("asked_at");