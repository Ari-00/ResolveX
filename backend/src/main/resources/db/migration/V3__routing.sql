create table engineer_skills (
 email text references users on delete cascade,
 category text references categories,
 primary key(email,category)
);
create table routing_config (
 id integer primary key check(id=1),
 version bigint not null default 0,
 skill integer not null check(skill between 0 and 100),
 capacity integer not null check(capacity between 0 and 100),
 availability integer not null check(availability between 0 and 100),
 performance integer not null check(performance between 0 and 100),
 check(skill+capacity+availability+performance=100)
);
insert into routing_config(id,skill,capacity,availability,performance) values (1,40,30,20,10);
create index auth_attempts on audit(actor,created) where action in ('failed','forgot');
create index events_recipient on notifications(recipient,id desc);
create index incidents_by_ticket on tickets(incident) where incident is not null;
create index active_engineers on tickets(engineer) where resolved is null;
create table preferences(
 email text primary key references users on delete cascade,
 display_name varchar(70) not null default '',
 dark boolean not null default false,
 alerts boolean not null default true
);
alter table tickets add constraint ticket_lifecycle check(status in ('OPEN','ASSIGNED','IN_PROGRESS','PENDING_USER','RESOLVED','CLOSED','REOPENED'));
create table incident_history(id bigserial primary key,incident integer references incidents,actor text,decision text,body text,created timestamptz default now());
create index incident_timeline on incident_history(incident,id);
