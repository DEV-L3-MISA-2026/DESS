-- academic (PPL-5): a program version is created for an existing academic
-- period, chosen from a list, instead of typed effective dates.
-- Versions created before this change keep no period; the column stays
-- nullable so they remain valid. A period that a version uses cannot be
-- deleted.

ALTER TABLE program_version
    ADD COLUMN academic_period_id bigint;

ALTER TABLE program_version
    ADD CONSTRAINT fk_program_version_period
        FOREIGN KEY (academic_period_id) REFERENCES period (id);

CREATE INDEX ix_program_version_period ON program_version (academic_period_id);
