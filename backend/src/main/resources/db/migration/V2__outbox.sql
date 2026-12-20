create table outbox_events(
 id bigint primary key references notifications,
 attempts int default 0, sent timestamptz, consumed timestamptz,
 next_attempt timestamptz default now()
);
create index pending_notifications on outbox_events(next_attempt) where sent is null;
create function enqueue_notice() returns trigger language plpgsql as $$
begin
 insert into outbox_events(id) values(new.id);
 return new;
end $$;
create trigger notification_outbox after insert on notifications for each row execute function enqueue_notice();
create function select_next_number() returns text language sql volatile as $body$
 select lpad(n, greatest(6,length(n)), '0') from (select nextval('numbers')::text n) s
$body$;
alter table tickets alter column number set default ('RX-'||to_char(now() at time zone 'UTC','YYYY')||'-'||(select_next_number()));

