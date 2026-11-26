-- Feed pictures are base64 data URLs (tens of KB): VARCHAR(300) is far too short.
-- Temporary: this column will hold a URL once pictures move to file storage.
ALTER TABLE "Feed" ALTER COLUMN picture TYPE TEXT;