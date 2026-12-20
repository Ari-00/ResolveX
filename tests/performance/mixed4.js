import http from 'k6/http'
import {sleep} from 'k6'
import crypto from 'k6/crypto'
import {Trend,Rate,Counter} from 'k6/metrics'
const target=Number(__ENV.USERS)
const root='http://127.0.0.1:18083/api/v1/'
const complete=new Counter('completed'),failed=new Rate('workflow_errors')
const operations=['login','list','create','detail','accept','comment','resolve','reopen','analytics','articles']
const trends=Object.fromEntries(operations.map(x=>[x,new Trend('rx_'+x,true)]))
export const options={stages:[{duration:'15s',target},{duration:'30s',target},{duration:'15s',target:0}],thresholds:{workflow_errors:[{threshold:'rate<0.02',abortOnFail:true,delayAbortEval:'12s'}],http_req_failed:[{threshold:'rate<0.02',abortOnFail:true,delayAbortEval:'12s'}],http_req_duration:[{threshold:'p(95)<1500',abortOnFail:true,delayAbortEval:'15s'}]},summaryTrendStats:['avg','med','p(90)','p(95)','p(99)','max']}
let sessions={}
function call(op,user,path,data,key){
 let headers={'Content-Type':'application/json','X-Resolve':'1'}
 if(user){
  if(!sessions[user])sessions[user]=call('login',null,'auth/login',{email:user,password:__ENV.DEMO_PASSWORD}).token
  headers.Authorization='Bearer '+sessions[user]
 }
 if(key)headers['Idempotency-Key']=key
 let res=http.request(data?'POST':'GET',root+path,data?JSON.stringify(data):null,{headers,tags:{name:op},timeout:'10s'})
 trends[op].add(res.timings.duration)
 if(res.status!==200)throw Error(op+' '+res.status)
 return res.body?res.json():null
}
export default function(){
 const employee='load'+__VU+'@rx.test'
 function think(){sleep(.24+Math.random()*.25)}
 try{
 call('list',employee,'tickets');think()
 let id=crypto.sha256(crypto.randomBytes(12),'hex').slice(0,32).replace(/(.{8})(.{4})(.{4})(.{4})(.{12})/,'$1-$2-$3-$4-$5')
 let path='tickets/'+call('create',employee,'tickets',{title:'Workstation '+id,description:'External display error',category:'Hardware',impact:2,urgency:3},id).id
 function read(){think();return call('detail',employee,path).ticket}
 let ticket=read()
 function move(op,action,actor,text=''){if(!actor)throw Error('unassigned');call(op,actor,path,{version:ticket.version,action,text});ticket=read()}
 move('accept','IN_PROGRESS',ticket.engineer)
 move('comment','comment',employee,'Cable replaced')
 move('resolve','RESOLVED',ticket.engineer,'Display restored')
 if(__ITER%3===0){move('reopen','REOPENED',employee);move('accept','IN_PROGRESS',ticket.engineer);move('resolve','RESOLVED',ticket.engineer,'Driver updated')}
 if(ticket.status!=='RESOLVED')throw Error('state')
 call('analytics',employee,'metrics');think()
 call('articles',employee,'resources/articles');think()
 call('list',employee,'tickets');think()
 failed.add(false);complete.add(1)
 }catch(e){failed.add(true);console.error(String(e));sleep(1)}
}
