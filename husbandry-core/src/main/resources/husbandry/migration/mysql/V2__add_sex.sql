-- Each animal's sex: 'female' or 'male'. Animals recorded before Husbandry 0.6.0 have none, and Husbandry works theirs
-- out from the rest of the row until it next saves them. Used by both MySQL and MariaDB.
ALTER TABLE {prefix}studbook ADD COLUMN sex VARCHAR(16);
