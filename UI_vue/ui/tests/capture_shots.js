/* 截图脚本：登录各角色并截取关键页面，输出到 shots/ 目录 */
const { spawn } = require('child_process')
const http = require('http')
const fs = require('fs')
const WebSocket = require('ws')
const EDGE = 'C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe'
const PORT = 9335
const BASE = 'http://localhost:9876'
const OUT = 'D:/zhouchang/MentorSelectGuide_WHUCS/shots'
function get(url){return new Promise((res,rej)=>http.get(url,r=>{let d='';r.on('data',c=>d+=c);r.on('end',()=>res(JSON.parse(d)))}).on('error',rej))}
class CDP{constructor(ws){this.ws=ws;this.id=0;this.pending=new Map();ws.on('message',raw=>{const m=JSON.parse(raw);if(m.id&&this.pending.has(m.id)){this.pending.get(m.id)(m);this.pending.delete(m.id)}})}send(method,params={}){const id=++this.id;return new Promise(r=>{this.pending.set(id,r);this.ws.send(JSON.stringify({id,method,params}))})}}
async function main(){
  if(!fs.existsSync(OUT)) fs.mkdirSync(OUT,{recursive:true})
  const edge=spawn(EDGE,['--headless=new',`--remote-debugging-port=${PORT}`,'--no-first-run','--disable-gpu','--window-size=1440,900','--user-data-dir=C:/Users/30538/AppData/Local/Temp/cb-edge-shots','about:blank'],{stdio:'ignore'})
  await new Promise(r=>setTimeout(r,2500))
  const targets=await get(`http://127.0.0.1:${PORT}/json/list`)
  const ws=new WebSocket(targets.find(t=>t.type==='page').webSocketDebuggerUrl)
  await new Promise(r=>ws.on('open',r))
  const cdp=new CDP(ws)
  await cdp.send('Page.enable'); await cdp.send('Emulation.setDeviceMetricsOverride',{width:1440,height:900,deviceScaleFactor:1,mobile:false})

  const shots=[
    { name:'01-登录页', path:'/login', user:null },
    { name:'02-学生首页', path:'/', user:{username:'20230101',nickname:'李同学',role:'STUDENT',id:3} },
    { name:'03-AI导师匹配', path:'/ai/teacher-match', user:{username:'20230101',nickname:'李同学',role:'STUDENT',id:3} },
    { name:'04-导师库', path:'/teachers', user:{username:'20230101',nickname:'李同学',role:'STUDENT',id:3} },
    { name:'05-项目广场', path:'/projects', user:{username:'20230101',nickname:'李同学',role:'STUDENT',id:3} },
    { name:'06-AI学习助手', path:'/learning/assistant', user:{username:'20230101',nickname:'李同学',role:'STUDENT',id:3} },
    { name:'07-成长画像', path:'/growth', user:{username:'20230101',nickname:'李同学',role:'STUDENT',id:3} },
    { name:'08-教师工作台', path:'/teacher/dashboard', user:{username:'teacher_chen',nickname:'陈老师',role:'TEACHER',id:2} },
    { name:'09-申请审核', path:'/teacher/applications', user:{username:'teacher_chen',nickname:'陈老师',role:'TEACHER',id:2} },
    { name:'10-管理仪表盘', path:'/admin/dashboard', user:{username:'admin',nickname:'管理员',role:'ADMIN',id:1} },
    { name:'11-用户管理', path:'/admin/users', user:{username:'admin',nickname:'管理员',role:'ADMIN',id:1} },
    { name:'12-AI模型管理', path:'/admin/models', user:{username:'admin',nickname:'管理员',role:'ADMIN',id:1} }
  ]
  let lastUserKey='__init__'
  for(const s of shots){
    const userKey=s.user?s.user.username:'guest'
    await cdp.send('Page.navigate',{url:BASE+'/'})
    await new Promise(r=>setTimeout(r,700))
    if(s.user){
      const uj=JSON.stringify(JSON.stringify(s.user))
      await cdp.send('Runtime.evaluate',{expression:'localStorage.setItem("user",'+uj+')'})
    } else {
      await cdp.send('Runtime.evaluate',{expression:'localStorage.removeItem("user")'})
    }
    await cdp.send('Page.navigate',{url:BASE+s.path})
    await new Promise(r=>setTimeout(r,2200))
    const shot=await cdp.send('Page.captureScreenshot',{format:'png',captureBeyondViewport:false})
    const file=OUT+'/'+s.name+'.png'
    fs.writeFileSync(file,Buffer.from(shot.result.data,'base64'))
    console.log('saved',file)
  }
  ws.close(); edge.kill(); process.exit(0)
}
main().catch(e=>{console.error(e);process.exit(1)})
