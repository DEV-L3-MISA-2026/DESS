-- academic: link each academic period to the institution hierarchy.
-- The owning unit is resolved automatically to the first root unit when a
-- period is created. Existing rows stay unlinked because the institution tree
-- is stored in XML, outside the database.
ALTER TABLE period
    ADD COLUMN owning_unit_id varchar(100);

CREATE INDEX ix_period_owning_unit ON period (owning_unit_id);
