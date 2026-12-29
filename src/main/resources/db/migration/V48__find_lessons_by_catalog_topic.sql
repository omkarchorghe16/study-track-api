-- Lessons were found by the topic's name, so topics of the same name in two roles shared one. Topics added from the catalog
-- now go by their catalog topic (LessonKeys). Saved lessons are copied to the new key; the old rows stay, harmless.
WITH RECURSIVE tree AS (
    SELECT id, topic_id, name::text AS path
    FROM study_track.subtopics
    WHERE parent_id IS NULL
    UNION ALL
    SELECT child.id, child.topic_id, tree.path || ' > ' || child.name
    FROM study_track.subtopics child
    JOIN tree ON child.parent_id = tree.id
), subjects AS (
    SELECT topic.name || ' > ' || tree.path AS old_text,
           'catalog topic ' || topic.catalog_topic_id || ' > ' || tree.path AS new_text
    FROM study_track.topics topic
    JOIN tree ON tree.topic_id = topic.id
    WHERE topic.catalog_topic_id IS NOT NULL
    UNION
    SELECT topic.name || ' > ', 'catalog topic ' || topic.catalog_topic_id || ' > '
    FROM study_track.topics topic
    WHERE topic.catalog_topic_id IS NOT NULL
), keys AS (
    SELECT encode(sha256(convert_to(btrim(regexp_replace(lower(old_text), '\s+', ' ', 'g')), 'UTF8')), 'hex') AS old_key,
           encode(sha256(convert_to(btrim(regexp_replace(lower(new_text), '\s+', ' ', 'g')), 'UTF8')), 'hex') AS new_key
    FROM subjects
)
INSERT INTO study_track.shared_lessons (lesson_key, content, llm_provider, llm_model, created_at, updated_at)
SELECT keys.new_key, lesson.content, lesson.llm_provider, lesson.llm_model, lesson.created_at, lesson.updated_at
FROM keys
JOIN study_track.shared_lessons lesson ON lesson.lesson_key = keys.old_key
ON CONFLICT (lesson_key) DO NOTHING;

COMMENT ON COLUMN study_track.shared_lessons.lesson_key IS 'SHA-256 of "catalog topic <id>" (or the name of a topic of the user''s own) and the subtopic names from the top down; copies of the same catalog topic share its lessons.';
