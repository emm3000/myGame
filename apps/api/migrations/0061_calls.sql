CREATE TABLE "calls" (
	"id" uuid PRIMARY KEY NOT NULL,
	"player_id" uuid NOT NULL,
	"story_id" text NOT NULL,
	"phrase_word_ids" text[] NOT NULL,
	"said_word_ids" text[] NOT NULL,
	"answered_at" timestamp with time zone NOT NULL,
	"first_reply_at" timestamp with time zone,
	"finished_at" timestamp with time zone,
	"reply_count" integer NOT NULL,
	"request_count" integer NOT NULL,
	"model_id" text,
	"prompt_id" text,
	"served_model" text,
	"prompt_tokens" integer,
	"cached_tokens" integer,
	"completion_tokens" integer,
	"last_failure" text,
	CONSTRAINT "calls_three_phrases" CHECK (cardinality("calls"."phrase_word_ids") = 3),
	CONSTRAINT "calls_said_among_phrases" CHECK ("calls"."said_word_ids" <@ "calls"."phrase_word_ids"),
	CONSTRAINT "calls_first_reply_counted" CHECK ("calls"."reply_count" >= 0 AND ("calls"."reply_count" > 0) = ("calls"."first_reply_at" IS NOT NULL)),
	CONSTRAINT "calls_finished_after_a_reply" CHECK ("calls"."finished_at" IS NULL OR "calls"."first_reply_at" IS NOT NULL),
	CONSTRAINT "calls_usage_whole" CHECK (num_nonnulls("calls"."model_id", "calls"."prompt_id", "calls"."served_model", "calls"."prompt_tokens", "calls"."cached_tokens", "calls"."completion_tokens") IN (0, 6))
);
--> statement-breakpoint
ALTER TABLE "calls" ADD CONSTRAINT "calls_player_id_players_id_fk" FOREIGN KEY ("player_id") REFERENCES "public"."players"("id") ON DELETE cascade ON UPDATE no action;--> statement-breakpoint
CREATE UNIQUE INDEX "calls_one_unreplied_per_player" ON "calls" USING btree ("player_id") WHERE "calls"."first_reply_at" IS NULL;--> statement-breakpoint
CREATE INDEX "calls_first_reply_at" ON "calls" USING btree ("first_reply_at");