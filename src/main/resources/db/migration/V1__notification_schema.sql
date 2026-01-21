-- =====================================================
-- Notification System Schema for SQL Server
-- =====================================================

-- Main notification table
CREATE TABLE notification (
    id uniqueidentifier PRIMARY KEY DEFAULT NEWID(),
    title NVARCHAR(255) NOT NULL,
    body NVARCHAR(4000) NOT NULL,
    ws_mode VARCHAR(20) NOT NULL DEFAULT 'NONE',
    ws_dialog_group_key VARCHAR(100) NULL,
    created_at DATETIME2 NOT NULL DEFAULT SYSUTCDATETIME(),
    CONSTRAINT chk_notification_ws_mode CHECK (ws_mode IN ('NONE', 'DIALOG', 'INBOX'))
);

-- Audience targeting (group or user)
CREATE TABLE notification_audience (
    id uniqueidentifier PRIMARY KEY DEFAULT NEWID(),
    notification_id uniqueidentifier NOT NULL,
    audience_type VARCHAR(20) NOT NULL,
    audience_value VARCHAR(100) NOT NULL,
    CONSTRAINT fk_audience_notification FOREIGN KEY (notification_id) 
        REFERENCES notification(id) ON DELETE CASCADE,
    CONSTRAINT chk_audience_type CHECK (audience_type IN ('GROUP', 'USER'))
);

-- Materialized recipients (expanded from audiences)
CREATE TABLE notification_recipient (
    id uniqueidentifier PRIMARY KEY DEFAULT NEWID(),
    notification_id uniqueidentifier NOT NULL,
    user_id VARCHAR(100) NOT NULL,
    CONSTRAINT fk_recipient_notification FOREIGN KEY (notification_id) 
        REFERENCES notification(id) ON DELETE CASCADE,
    CONSTRAINT uk_recipient UNIQUE (notification_id, user_id)
);

-- Selected channels for notification
CREATE TABLE notification_channel (
    id uniqueidentifier PRIMARY KEY DEFAULT NEWID(),
    notification_id uniqueidentifier NOT NULL,
    channel VARCHAR(20) NOT NULL,
    CONSTRAINT fk_channel_notification FOREIGN KEY (notification_id) 
        REFERENCES notification(id) ON DELETE CASCADE,
    CONSTRAINT uk_channel UNIQUE (notification_id, channel),
    CONSTRAINT chk_channel CHECK (channel IN ('EMAIL', 'SMS', 'WEBSOCKET'))
);

-- Transactional outbox for reliable event processing
CREATE TABLE outbox_event (
    id uniqueidentifier PRIMARY KEY DEFAULT NEWID(),
    aggregate_id uniqueidentifier NOT NULL,
    event_type VARCHAR(100) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'NEW',
    attempt_count INT NOT NULL DEFAULT 0,
    next_attempt_at DATETIME2 NOT NULL DEFAULT SYSUTCDATETIME(),
    locked_by VARCHAR(100) NULL,
    locked_at DATETIME2 NULL,
    created_at DATETIME2 NOT NULL DEFAULT SYSUTCDATETIME(),
    CONSTRAINT chk_outbox_status CHECK (status IN ('NEW', 'PROCESSING', 'DONE', 'FAILED'))
);

CREATE INDEX idx_outbox_status_next ON outbox_event(status, next_attempt_at);

-- Delivery tasks per user/channel
CREATE TABLE delivery_task (
    id uniqueidentifier PRIMARY KEY DEFAULT NEWID(),
    notification_id uniqueidentifier NOT NULL,
    user_id VARCHAR(100) NOT NULL,
    channel VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    attempt_count INT NOT NULL DEFAULT 0,
    next_attempt_at DATETIME2 NOT NULL DEFAULT SYSUTCDATETIME(),
    last_error NVARCHAR(1000) NULL,
    locked_by VARCHAR(100) NULL,
    locked_at DATETIME2 NULL,
    created_at DATETIME2 NOT NULL DEFAULT SYSUTCDATETIME(),
    CONSTRAINT chk_delivery_status CHECK (status IN ('PENDING', 'PROCESSING', 'SENT', 'DEAD')),
    CONSTRAINT chk_delivery_channel CHECK (channel IN ('EMAIL', 'SMS', 'WEBSOCKET'))
);

CREATE INDEX idx_delivery_status_next_channel ON delivery_task(status, next_attempt_at, channel);
CREATE INDEX idx_delivery_user_channel ON delivery_task(user_id, channel);

-- Delivery receipt (idempotency - prevent duplicate deliveries)
CREATE TABLE delivery_receipt (
    id uniqueidentifier PRIMARY KEY DEFAULT NEWID(),
    notification_id uniqueidentifier NOT NULL,
    user_id VARCHAR(100) NOT NULL,
    channel VARCHAR(20) NOT NULL,
    delivered_at DATETIME2 NOT NULL DEFAULT SYSUTCDATETIME(),
    CONSTRAINT uk_delivery_receipt UNIQUE (notification_id, user_id, channel),
    CONSTRAINT chk_receipt_channel CHECK (channel IN ('EMAIL', 'SMS', 'WEBSOCKET'))
);

-- Read receipt (user read status, not per session)
CREATE TABLE read_receipt (
    id uniqueidentifier PRIMARY KEY DEFAULT NEWID(),
    notification_id uniqueidentifier NOT NULL,
    user_id VARCHAR(100) NOT NULL,
    read_at DATETIME2 NOT NULL DEFAULT SYSUTCDATETIME(),
    read_source VARCHAR(30) NOT NULL,
    CONSTRAINT uk_read_receipt UNIQUE (notification_id, user_id),
    CONSTRAINT chk_read_source CHECK (read_source IN ('DIALOG_CLOSED', 'INBOX_OPENED'))
);

-- Index for efficient catch-up queries
CREATE INDEX idx_notification_created ON notification(created_at);
CREATE INDEX idx_delivery_receipt_user ON delivery_receipt(user_id, channel, notification_id);
CREATE INDEX idx_read_receipt_user ON read_receipt(user_id, notification_id);
