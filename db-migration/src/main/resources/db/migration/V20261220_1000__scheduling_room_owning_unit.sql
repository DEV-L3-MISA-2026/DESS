-- scheduling: a room belongs to one institution unit (faculty, mention,
-- school level, any branch of the tree), the same way student_group and
-- period carry owning_unit_id. Null means unattached: exam room pickers
-- never fetch an unattached room by default, only through an explicit
-- widening by an authorized account. The unit id is checked against the
-- institution tree in the application, like the other owning_unit_id
-- columns, because the tree lives in XML configuration, not in SQL.
ALTER TABLE room
    ADD COLUMN owning_unit_id VARCHAR(100),
    ADD CONSTRAINT room_owning_unit_id_not_blank
        CHECK (owning_unit_id IS NULL OR btrim(owning_unit_id) <> '');

CREATE INDEX ix_room_owning_unit ON room (owning_unit_id);
