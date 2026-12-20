-- Revision 5.1 forward-only migration: hot-path performance indexes + isolated recruiter demo workspace tables

create index if not exists outbox_ready_publish
  on outbox_events(id)
  where sent is null and sending_at is null and failed_at is null and attempts < 5;

create index if not exists tickets_engineer_perf
  on tickets(engineer)
  where resolved is not null;

create index if not exists tickets_department_status
  on tickets(department, status)
  where resolved is null;

create index if not exists history_ticket_public
  on history(ticket, id)
  where not private;

-- Isolated temporary workspaces for recruiter live demo (never touches real user/ticket tables)
create table if not exists demo_workspaces (
  id uuid primary key,
  created timestamptz not null default now(),
  expires_at timestamptz not null,
  ticket_count int not null default 0,
  last_activity timestamptz not null default now()
);

create index if not exists demo_workspaces_expiry on demo_workspaces(expires_at);

create table if not exists demo_users (
  workspace_id uuid not null references demo_workspaces(id) on delete cascade,
  email text not null,
  display_name text not null,
  role text not null check(role in ('EMPLOYEE','ENGINEER','ADMIN')),
  department text not null references departments(name),
  skill text references categories(name),
  available boolean not null default true,
  primary key(workspace_id, email)
);

create table if not exists demo_incidents (
  id serial primary key,
  workspace_id uuid not null references demo_workspaces(id) on delete cascade,
  title text not null,
  category text not null,
  severity int not null check(severity between 1 and 4),
  state text not null default 'SUSPECTED' check(state in ('SUSPECTED','CONFIRMED','REJECTED','RESOLVED')),
  root_cause text,
  created timestamptz not null default now()
);

create index if not exists demo_incidents_ws on demo_incidents(workspace_id, id desc);

create table if not exists demo_tickets (
  id uuid primary key default gen_random_uuid(),
  workspace_id uuid not null references demo_workspaces(id) on delete cascade,
  number text not null,
  title text not null,
  description text not null,
  category text not null references categories(name),
  department text not null references departments(name),
  impact int not null check(impact between 1 and 3),
  urgency int not null check(urgency between 1 and 3),
  priority int not null references policies(priority),
  status text not null check(status in ('OPEN','ASSIGNED','IN_PROGRESS','PENDING_USER','RESOLVED','CLOSED','REOPENED')) default 'OPEN',
  creator text not null,
  engineer text,
  incident_ref int references demo_incidents(id) on delete set null,
  created timestamptz not null default now(),
  updated timestamptz not null default now(),
  responded timestamptz,
  started timestamptz not null default now(),
  deadline timestamptz not null,
  resolved timestamptz,
  solution text,
  version int not null default 0,
  feedback_rating int check(feedback_rating between 1 and 5),
  unique(workspace_id, number)
);

create index if not exists demo_tickets_ws_created on demo_tickets(workspace_id, created desc);

create table if not exists demo_history (
  id bigserial primary key,
  workspace_id uuid not null references demo_workspaces(id) on delete cascade,
  ticket_id uuid not null references demo_tickets(id) on delete cascade,
  actor text not null,
  body text not null,
  private boolean not null default false,
  created timestamptz not null default now()
);

create index if not exists demo_history_ticket on demo_history(workspace_id, ticket_id, id);

create table if not exists demo_notifications (
  id bigserial primary key,
  workspace_id uuid not null references demo_workspaces(id) on delete cascade,
  recipient text not null,
  body text not null,
  created timestamptz not null default now()
);

create index if not exists demo_notifications_ws on demo_notifications(workspace_id, recipient, id desc);
