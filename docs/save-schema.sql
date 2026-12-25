-- SQLite schema. Enable foreign keys on every connection.
PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS save_slots (
    slot INTEGER PRIMARY KEY CHECK (slot BETWEEN 1 AND 3),
    saved_at TEXT NOT NULL,
    format_version INTEGER NOT NULL CHECK (format_version = 1),
    player_name TEXT NOT NULL CHECK (length(trim(player_name)) > 0),
    room TEXT NOT NULL CHECK (room <> 'portal'),
    capacity INTEGER NOT NULL CHECK (capacity IN (10, 12)),
    quest TEXT NOT NULL CHECK (quest IN ('new','accepted','located','restored','complete')),
    unlocked INTEGER NOT NULL CHECK (unlocked IN (0, 1)),
    photo_badge INTEGER NOT NULL CHECK (photo_badge IN (0, 1))
);

-- One row per item, including a consumed cookie.
CREATE TABLE IF NOT EXISTS item_locations (
    slot INTEGER NOT NULL REFERENCES save_slots(slot) ON DELETE CASCADE,
    item TEXT NOT NULL,
    holder TEXT NOT NULL CHECK (holder <> 'portal' AND (holder <> 'consumed' OR item = 'cookie')),
    PRIMARY KEY (slot, item)
);

CREATE TABLE IF NOT EXISTS history (
    slot INTEGER NOT NULL REFERENCES save_slots(slot) ON DELETE CASCADE,
    step INTEGER NOT NULL CHECK (step >= 0),
    room TEXT NOT NULL CHECK (room <> 'portal'),
    PRIMARY KEY (slot, step)
);

CREATE TABLE IF NOT EXISTS visited (
    slot INTEGER NOT NULL REFERENCES save_slots(slot) ON DELETE CASCADE,
    room TEXT NOT NULL,
    PRIMARY KEY (slot, room)
);

-- Existing v0.4 slots have no campaign row.
CREATE TABLE IF NOT EXISTS campaign (
    slot INTEGER PRIMARY KEY REFERENCES save_slots(slot) ON DELETE CASCADE,
    version INTEGER NOT NULL CHECK (version = 5)
);

CREATE TABLE IF NOT EXISTS settings (
    preference TEXT PRIMARY KEY NOT NULL,
    value TEXT NOT NULL
);
