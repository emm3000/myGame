CREATE TABLE "retained_lessons" (
	"player_id" uuid NOT NULL,
	"lesson_id" text NOT NULL,
	"retained_at" timestamp with time zone NOT NULL,
	CONSTRAINT "retained_lessons_pkey" PRIMARY KEY("player_id","lesson_id")
);
--> statement-breakpoint
ALTER TABLE "retained_lessons" ADD CONSTRAINT "retained_lessons_player_id_players_id_fk" FOREIGN KEY ("player_id") REFERENCES "public"."players"("id") ON DELETE cascade ON UPDATE no action;
--> statement-breakpoint
INSERT INTO "retained_lessons" ("player_id", "lesson_id", "retained_at")
SELECT "player_id", "lesson_id", "earned_at" FROM "earned_skills"
ON CONFLICT ("player_id", "lesson_id") DO NOTHING;