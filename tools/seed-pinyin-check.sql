-- Seeds three memos for the pinyin search check. Pushed to the debug build's private DB
-- because `adb shell input text` cannot type Chinese. ASCII only in the SQL? No: the file
-- is UTF-8 and pushed as a file, so Chinese survives the trip.
DELETE FROM notes WHERE id LIKE 'pinyin-%';
INSERT INTO notes (id, title, content, createdAt, updatedAt, isPinned, isArchived, isDeleted, deletedAt, reminderAt, color, folderId, remoteEtag, lastSyncedAt, isDirty)
VALUES
  ('pinyin-1', '会议记录', '讨论排期与预算', strftime('%s','now') * 1000, strftime('%s','now') * 1000, 0, 0, 0, NULL, NULL, 0, NULL, NULL, NULL, 1),
  ('pinyin-2', '购物清单', '西红柿、鸡蛋', strftime('%s','now') * 1000 - 1000, strftime('%s','now') * 1000 - 1000, 0, 0, 0, NULL, NULL, 0, NULL, NULL, NULL, 1),
  ('pinyin-3', '重庆旅行', '洪崖洞夜景', strftime('%s','now') * 1000 - 2000, strftime('%s','now') * 1000 - 2000, 0, 0, 0, NULL, NULL, 0, NULL, NULL, NULL, 1);
