begin;
create temporary table bench as select i id, i%1000 creator, now()-i*interval '1 minute' created from generate_series(1,100000) i;
analyze bench;
explain (analyze,buffers) select * from bench where creator=28 order by created desc limit 20;
explain (analyze,buffers) select * from bench where creator=28 order by created desc limit 20;
explain (analyze,buffers) select * from bench where creator=28 order by created desc limit 20;
explain (analyze,buffers) select * from bench where creator=28 order by created desc limit 20;

create index on bench(creator,created desc);
explain (analyze,buffers) select * from bench where creator=28 order by created desc limit 20;
explain (analyze,buffers) select * from bench where creator=28 order by created desc limit 20;
explain (analyze,buffers) select * from bench where creator=28 order by created desc limit 20;
explain (analyze,buffers) select * from bench where creator=28 order by created desc limit 20;

rollback;
