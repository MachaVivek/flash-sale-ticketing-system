CREATE TABLE outbox_events (
   id           UUID        PRIMARY KEY,
   aggregate_id UUID        NOT NULL,
   event_type   VARCHAR(50) NOT NULL,
   payload      JSONB       NOT NULL,
   attempts     INT         NOT NULL DEFAULT 0,
   created_at   TIMESTAMPTZ NOT NULL,
   published_at TIMESTAMPTZ NULL
);

-- Only index unpublished events so the outbox poller stays fast
CREATE INDEX idx_outbox_events_unpublished_created_at
    ON outbox_events (created_at)
    WHERE published_at IS NULL;

-- Standard ShedLock table for distributed @Scheduled locking
CREATE TABLE shedlock (
  name       VARCHAR(64)  PRIMARY KEY,
  lock_until TIMESTAMPTZ  NOT NULL,
  locked_at  TIMESTAMPTZ  NOT NULL,
  locked_by  VARCHAR(255) NOT NULL
);