-- Apply only to a fresh benchmark project after demo.sql (1,000 / 60 / 10,000).
begin;
select setseed(0.427);
update users set department=(array['IT','Finance','Operations'])[1+substring(email from '[0-9]+')::int%3],
 available=(role='EMPLOYEE' or substring(email from '[0-9]+')::int%10<>0)
 where email ~ '^(support|load)[0-9]+@rx.test$';
insert into engineer_skills select email,'Access' from users where role='ENGINEER' and skill<>'Access' and email like 'support%';
with ranked as (select t.id,u.department dept,row_number() over(order by t.number) i from tickets t join users u on u.email=t.creator),
events as (select *,case when i<=60 then 'OPEN' when i<=155 then 'ASSIGNED' when i<=280 then 'IN_PROGRESS' when i<=360 then 'PENDING_USER' when i<=390 then 'REOPENED' when i%3=0 then 'CLOSED' else 'RESOLVED' end new_status from ranked)
update tickets t set department=e.dept,status=e.new_status,
 engineer=case when e.new_status='OPEN' then null else 'support'||(1+((e.i-1)%60))||'@rx.test' end,
 created=case when e.i<=390 then now()-interval '7 minutes'-(e.i%25)*interval '1 minute' else t.created end,
 started=case when e.i<=390 then now()-interval '7 minutes'-(e.i%25)*interval '1 minute' else t.started end,
 updated=case when e.i<=390 then now() else t.updated end,
 responded=case when e.i<=155 then null when e.i<=390 then now()-interval '3 minutes' else t.responded end,
 deadline=case when e.i<=390 then now()+p.minutes*interval '1 minute'-interval '7 minutes'-(e.i%25)*interval '1 minute' else t.deadline end,
 resolved=case when e.i<=390 then null else t.resolved end,solution=case when e.i<=390 then null else t.solution end
from events e,policies p where e.id=t.id and p.priority=t.priority;
with eligible as (select department,array_agg(email order by email) agents from users where role='ENGINEER' and available and email like 'support%' group by department),
staff as (select t.id,e.agents,row_number() over(partition by t.department order by t.number) seq from tickets t join eligible e using(department) where t.engineer is not null)
update tickets t set engineer=s.agents[1+(s.seq-1)%cardinality(s.agents)] from staff s where t.id=s.id;
insert into preferences(email,alerts) select email,false from users where role in ('ENGINEER','EMPLOYEE') on conflict do nothing;
insert into history(ticket,actor,body,private,created)
select id,creator,'Service interrupted at workstation',false,created from tickets where right(number,1) in ('2','5','7');
insert into history(ticket,actor,body,private,created)
select id,'Workflow','REOPENED',false,updated from tickets where status='REOPENED';
insert into feedback select id,1+(right(number,2)::int%5) from tickets where resolved is not null and right(number,1) in ('1','2','3','4','5');
insert into attachments(ticket,ext,data) select id,'png',decode('89504e470d0a1a0a0000000d4948445200000001000000010804000000b51c0c020000000b4944415478da6364f80f00010501012718e3660000000049454e44ae426082','hex') from tickets where right(number,2)='00';
with cluster as (insert into incidents(title,category,severity,state,owner_email) values ('Remote service unavailable','Network',1,'CONFIRMED','admin@rx.test') returning id)
update tickets set title='Remote service unavailable',incident=(select id from cluster) where id in (select id from tickets where category='Network' and status='IN_PROGRESS' order by number limit 12);
commit;
