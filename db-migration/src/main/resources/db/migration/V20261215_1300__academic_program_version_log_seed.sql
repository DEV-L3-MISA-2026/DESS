-- academic: seed the lifecycle log for program versions already created.

INSERT INTO program_version_log (program_version_id, action, occurred_at)
SELECT id, 'CREATED', now()
FROM program_version
WHERE NOT EXISTS (
    SELECT 1
    FROM program_version_log log
    WHERE log.program_version_id = program_version.id
);
