DELETE FROM "town_events" WHERE "kind" IN ('hiring_delivered', 'hiring_stopped', 'job_back', 'job_called_back', 'clean_up_done', 'clean_up_failed');--> statement-breakpoint
DROP TABLE "player_seen_tips";--> statement-breakpoint
DROP TABLE "town_hires";--> statement-breakpoint
DROP TABLE "town_hiring_orders";--> statement-breakpoint
DROP TABLE "site_clean_ups";--> statement-breakpoint
DROP TABLE "town_jobs";--> statement-breakpoint
DROP TYPE "public"."town_tip";--> statement-breakpoint
ALTER TABLE "towns" DROP COLUMN "seen_at";