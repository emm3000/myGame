CREATE TYPE "public"."sentence_grade" AS ENUM('close', 'missed');--> statement-breakpoint
ALTER TYPE "public"."review_format" ADD VALUE 'sentence';--> statement-breakpoint
ALTER TABLE "pending_reviews" ADD COLUMN "typed_sentence" text;--> statement-breakpoint
ALTER TABLE "review_log" ADD COLUMN "sentence_grade" "sentence_grade";--> statement-breakpoint
ALTER TABLE "review_log" ADD CONSTRAINT "review_log_sentence_grade_terms" CHECK ("review_log"."sentence_grade" IS NULL OR "review_log"."format"::text = 'sentence');