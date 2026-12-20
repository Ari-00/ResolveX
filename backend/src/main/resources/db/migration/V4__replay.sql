alter table outbox_events add column failed_at timestamptz;
alter table outbox_events add column failure_stage varchar(16);
alter table outbox_events add column replay_count integer not null default 0;
update outbox_events set failed_at=now(),failure_stage='PUBLISH' where attempts>=5 and sent is null and consumed is null;
create index failed_events on outbox_events(failed_at,id) where failed_at is not null and consumed is null;
create index available_offers on tickets(department,priority,created,id) where engineer is null and status='OPEN';
