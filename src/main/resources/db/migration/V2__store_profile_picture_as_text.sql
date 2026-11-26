-- The profile picture is a base64 data URL (tens of KB): VARCHAR(300) is far too short.
-- Temporary: this column will hold a URL once pictures move to file storage.
ALTER TABLE "Profile" ALTER COLUMN picture TYPE TEXT;