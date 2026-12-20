begin;
set local jit=off;
create temporary table staff as select generate_series(1,200) id;
create temporary table b as select i id,1+i%200 engineer from generate_series(1,100000) i;
analyze b;
analyze staff;
explain (analyze,buffers) select u.id,(select count(*) from b where engineer=u.id) as jobs from staff u order by u.id;
explain (analyze,buffers) select u.id,(select count(*) from b where engineer=u.id) as jobs from staff u order by u.id;
explain (analyze,buffers) select u.id,(select count(*) from b where engineer=u.id) as jobs from staff u order by u.id;
explain (analyze,buffers) select u.id,(select count(*) from b where engineer=u.id) as jobs from staff u order by u.id;

explain (analyze,buffers) select u.id,count(b.id) as jobs from staff u left join b on b.engineer=u.id group by u.id order by u.id;
explain (analyze,buffers) select u.id,count(b.id) as jobs from staff u left join b on b.engineer=u.id group by u.id order by u.id;
explain (analyze,buffers) select u.id,count(b.id) as jobs from staff u left join b on b.engineer=u.id group by u.id order by u.id;
explain (analyze,buffers) select u.id,count(b.id) as jobs from staff u left join b on b.engineer=u.id group by u.id order by u.id;

rollback;
