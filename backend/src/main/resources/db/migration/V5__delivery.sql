alter table outbox_events add column sending_at timestamptz;
alter table outbox_events add column delivery_attempts integer not null default 0;
create index interrupted_mail on outbox_events(sending_at) where sending_at is not null and consumed is null;
create index recent_open_category on tickets(category,created,id) where resolved is null;
