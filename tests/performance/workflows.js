import http from 'k6/http'
import {sleep,check} from 'k6'
import crypto from 'k6/crypto'
import {Counter} from 'k6/metrics'
const base='http://127.0.0.1:18085/api/v1/'
const arrival=__ENV.MODE==='arrival'
const completed=new Counter('completed_workflows')
const reads=new Counter('successful_arrivals')
export const options={
 scenarios:arrival?{throughput:{executor:'ramping-arrival-rate',startRate:10,timeUnit:'1s',preAllocatedVUs:16,maxVUs:44,stages:[{duration:'10s',target:200},{duration:'40s',target:200},{duration:'10s',target:0}]}}:
 {mixed:{executor:'ramping-vus',startVUs:1,stages:[{duration:'10s',target:5},{duration:'40s',target:5},{duration:'10s',target:0}],gracefulRampDown:'20s'}},
 thresholds:{http_req_failed:[{threshold:'rate<0.02',abortOnFail:true,delayAbortEval:'8s'}],http_req_duration:[{threshold:'p(95)<1500',abortOnFail:true,delayAbortEval:'12s'}]},
 summaryTrendStats:['avg','med','p(90)','p(95)','p(99)','max']
}
function login(name){
 const r=http.post(base+'auth/login',JSON.stringify({email:name+'@rx.test',password:__ENV.DEMO_PASSWORD}),{headers:{'X-Resolve':'1','Content-Type':'application/json'}})
 if(r.status!==200)throw Error('Test login failed')
 return {'Content-Type':'application/json',Authorization:'Bearer '+r.json('token')}
}
let emp,engineers={}
export default function(){
 if(!emp)emp=login('load'+__VU)
 const get=(path)=>http.get(base+path,{headers:emp})
 if(arrival){const r=get('tickets');if(check(r,{'list OK':v=>v.status===200}))reads.add(1);return}
 const uuid=crypto.sha256(crypto.randomBytes(12),'hex').slice(0,32).replace(/(.{8})(.{4})(.{4})(.{4})(.{12})/,'$1-$2-$3-$4-$5')
 const res=http.post(base+'tickets',JSON.stringify({title:'Station '+uuid,description:'Monitor flicker under load',category:'Hardware',impact:2,urgency:3}),{headers:{...emp,'Idempotency-Key':uuid}})
 if(res.status!==200)throw Error('Create rejected')
 const path='tickets/'+res.json('id')
 function step(){sleep(.23+Math.random()*.27)}
 function detail(){step();return get(path).json('ticket')}
 const t=detail()
 const who=t.engineer.split('@')[0]
 if(!engineers[who])engineers[who]=login(who)
 function update(h,action,text,v){
 step()
 if(http.post(base+path,JSON.stringify({action,text,version:v}),{headers:h}).status!==200)throw Error('Transition failed')
 }
 update(engineers[who],'IN_PROGRESS','',t.version)
 update(emp,'comment','Connected second monitor',detail().version)
 update(engineers[who],'RESOLVED','Replaced display cable',detail().version)
 if(detail().status==='RESOLVED')completed.add(1)
 for(const uri of ['tickets','tickets','metrics','tickets','tickets','metrics','tickets','tickets','metrics','tickets','resources/articles']){step();get(uri)}
}
