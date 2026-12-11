INSERT INTO "retained_lessons" ("player_id", "lesson_id", "retained_at")
SELECT "player_id", "lesson_id", "earned_at" FROM "earned_skills"
ON CONFLICT ("player_id", "lesson_id") DO NOTHING;
