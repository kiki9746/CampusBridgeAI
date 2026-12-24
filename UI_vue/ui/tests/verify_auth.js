/* 验证角色权限：学生访问管理页应被拦截，教师访问学生专属页应被拦截 */
const { spawn } = require('child_process')
const http = require('http')
const WebSocket = require('ws')
const EDGE = 'C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe'
const PORT = 9334
const BASE = 'http://localhost:9876'
function get(url){return new Promise((res,rej)=>http.get(url,r=>{let d='';r.on('data',c=>d+=c);r.on('end',()=>res(JSON.parse(d)))}).on('error',rej))}
class CDP{constructor(ws){this.ws=ws;this.id=0;this.pending=new Map();ws.on('message',raw=>{const m=JSON.parse(raw);if(m.id&&this.pending.has(m.id)){this.pending.get(m.id)(m);this.pending.delete(m.id)}})}send(method,params={}){const id=++this.id;return new Promise(r=>{this.pending.set(id,r);this.ws.send(JSON.stringify({id,method,params}))})}}
async function main(){
  const edge=spawn(EDGE,['--headless=new',`--remote-debugging-port=${PORT}`,'--no-first-run','--disable-gpu','--user-data-dir=C:/Users/30538/AppData/Local/Temp/cb-edge-auth','about:blank'],{stdio:'ignore'})
  await new Promise(r=>setTimeout(r,2500))
  const targets=await get(`http://127.0.0.1:${PORT}/json/list`)
  const ws=new WebSocket(targets.find(t=>t.type==='page').webSocketDebuggerUrl)
  await new Promise(r=>ws.on('open',r))
  const cdp=new CDP(ws)
  await cdp.send('Page.enable'); await cdp.send('Runtime.enable')

  const cases=[
    { user:'20230101', role:'STUDENT', path:'/admin/dashboard', expect:'/' },
    { user:'20230101', role:'STUDENT', path:'/teacher/dashboard', expect:'/' },
    { user:'teacher_chen', role:'TEACHER', path:'/admin/users', expect:'/teacher/dashboard' },
    { user:'teacher_chen', role:'TEACHER', path:'/growth', expect:'/teacher/dashboard' },
    { user:'admin', role:'ADMIN', path:'/teacher/dashboard', expect:'/admin/dashboard' }
  ]
  for(const c of cases){
    await cdp.send('Page.navigate',{url:BASE+'/'})
    await new Promise(r=>setTimeout(r,800))
    const userJson = JSON.stringify(JSON.stringify({ username: c.user, nickname: c.user, role: c.role, id: 1 }))
    await cdp.send('Runtime.evaluate', { expression: 'localStorage.setItem("user",' + userJson + ')' })
    await cdp.send('Page.navigate',{url:BASE+c.path})
    await new Promise(r=>setTimeout(r,1500))
    const r=await cdp.send('Runtime.evaluate',{expression:`location.pathname`,returnByValue:true})
    const got=r.result.result.value
    console.log(`${c.role} 访问 ${c.path} -> ${got} ${got===c.expect?'PASS':'FAIL(expected '+c.expect+')'}`)
  }
  ws.close(); edge.kill(); process.exit(0)
}
main().catch(e=>{console.error(e);process.exit(1)})
