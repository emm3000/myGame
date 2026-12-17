DROP TABLE "town_events";--> statement-breakpoint
DROP TABLE "earned_skills";--> statement-breakpoint
DROP TABLE "town_buildings";--> statement-breakpoint
DROP TABLE "town_waiting_work";--> statement-breakpoint
DROP TABLE "towns";--> statement-breakpoint
ALTER TABLE "players" DROP COLUMN "report_read_at";--> statement-breakpoint
ALTER TABLE "players" DROP COLUMN "report_served_at";--> statement-breakpoint
DROP TYPE "public"."town_event_kind";--> statement-breakpoint
DROP TYPE "public"."town_hire";--> statement-breakpoint
DROP TYPE "public"."town_building";--> statement-breakpoint
DROP TYPE "public"."town_resource";