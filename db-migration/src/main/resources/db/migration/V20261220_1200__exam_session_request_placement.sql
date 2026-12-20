-- Placement proposé dès la demande de session par le professeur.
-- Mode libre explicite ou places attribuées, places bloquées gardées.
ALTER TABLE exam_session_request ADD COLUMN placement_mode VARCHAR(20);
ALTER TABLE exam_session_request ADD COLUMN proposed_seats VARCHAR(4000);
ALTER TABLE exam_session_request ADD COLUMN blocked_seats VARCHAR(1000);
