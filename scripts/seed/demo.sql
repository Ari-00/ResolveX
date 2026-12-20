-- Run once in an isolated development database after startup
begin;
select setseed(0.314);
insert into users(email,hash,role,department,skill)
select 'load'||i||'@rx.test',hash,'EMPLOYEE','IT','Network' from users,generate_series(1,:employees) i where email='employee@rx.test' on conflict do nothing;
insert into users(email,hash,role,department,skill,available)
select 'support'||i||'@rx.test',hash,'ENGINEER','IT',(array['Network','Hardware','Software','Access'])[1+i%4],false from users,generate_series(1,:engineers) i where email='employee@rx.test' on conflict do nothing;
with samples as (select i,now()-(1+random()*30)*interval '1 day' ts, (1+floor(random()*4))::int p, random()*interval '18 hour' elapsed from generate_series(1,:tickets) i)
insert into tickets(title,description,category,department,impact,urgency,priority,status,creator,engineer,created,started,updated,responded,deadline,resolved,solution)
select (array['VPN tunnel timeout','Laptop battery issue','Update failed','Account locked'])[1+i%4],'Synthetic service request '||i,(array['Network','Hardware','Software','Access'])[1+i%4],'IT',case p when 1 then 1 when 4 then 3 else 2 end,case p when 2 then 1 when 3 then 2 else case p when 1 then 1 else 3 end end,p,'RESOLVED','load'||(1+i%:employees)||'@rx.test','support'||(1+i%:engineers)||'@rx.test',ts,ts,ts+elapsed,ts+elapsed/4,ts+minutes*interval '1 minute',ts+elapsed,'Synthetic resolution' from samples join policies on priority=p;
commit;
