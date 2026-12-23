CREATE TABLE IF NOT EXISTS item_match_notification (
                                                       id VARCHAR(255) PRIMARY KEY,
    lost_item_id VARCHAR(255) NOT NULL REFERENCES lost_item (id) ON DELETE CASCADE,
    found_item_id VARCHAR(255) NOT NULL REFERENCES found_item (id) ON DELETE CASCADE,
    date_notified TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    UNIQUE (lost_item_id, found_item_id)
    );