import http from 'k6/http'
import {sleep,check} from 'k6'
const n=Number(__ENV.USERS||5),seconds=n===5?60:n===25?180:300
const ramp=n>=250?45:10
export const options={stages:[{duration:ramp+'s',target:n},{duration:seconds-2*ramp+'s',target:n},{duration:ramp+'s',target:0}],thresholds:{http_req_duration:[{threshold:'p(95)<1500',abortOnFail:true,delayAbortEval:'20s'}],http_req_failed:[{threshold:'rate<0.02',abortOnFail:true,delayAbortEval:'10s'}]},summaryTrendStats:['avg','med','p(90)','p(95)','p(99)','max']}
const base=__ENV.LARGE==='1'?'http://127.0.0.1:18085/api/v1/':'http://127.0.0.1:18083/api/v1/'
let token,id
export default function(){
 if(!token){
 let email=(__ENV.LARGE==='1'?'load'+__VU:__VU<=5?'employee'+(__VU===1?'':__VU):'load'+__VU)+'@rx.test'
 token=http.post(base+'auth/login',JSON.stringify({email,password:__ENV.DEMO_PASSWORD}),{headers:{'X-Resolve':'1','Content-Type':'application/json'}}).json('token')
 }
 let r=Math.random(),url=!id||r<.45?'tickets':r<.7?'tickets/'+id:r<.93?'metrics':'resources/articles'
 let res=http.get(base+url,{headers:{Authorization:'Bearer '+token}})
 check(res,{'authorized':x=>x.status===200})
 if(url==='tickets'&&res.status===200)id=res.json('0.id')
 sleep(.5+Math.random())
}

