/* 交互验证：AI 学习助手发消息、AI 导师匹配点击、收藏按钮 */
const { spawn } = require('child_process')
const http = require('http')
const WebSocket = require('ws')
const EDGE = 'C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe'
const PORT = 9336
const BASE = 'http://localhost:9876'
function get(url){return new Promise((res,rej)=>http.get(url,r=>{let d='';r.on('data',c=>d+=c);r.on('end',()=>res(JSON.parse(d)))}).on('error',rej))}
class CDP{constructor(ws){this.ws=ws;this.id=0;this.pending=new Map();this.events=[];ws.on('message',raw=>{const m=JSON.parse(raw);if(m.id&&this.pending.has(m.id)){this.pending.get(m.id)(m);this.pending.delete(m.id)}else if(m.method)this.events.push(m)})}send(method,params={}){const id=++this.id;return new Promise(r=>{this.pending.set(id,r);this.ws.send(JSON.stringify({id,method,params}))})}}
async function main(){
  const edge=spawn(EDGE,['--headless=new',`--remote-debugging-port=${PORT}`,'--no-first-run','--disable-gpu','--user-data-dir=C:/Users/30538/AppData/Local/Temp/cb-edge-interact','about:blank'],{stdio:'ignore'})
  await new Promise(r=>setTimeout(r,2500))
  const targets=await get(`http://127.0.0.1:${PORT}/json/list`)
  const ws=new WebSocket(targets.find(t=>t.type==='page').webSocketDebuggerUrl)
  await new Promise(r=>ws.on('open',r))
  const cdp=new CDP(ws)
  await cdp.send('Page.enable');await cdp.send('Runtime.enable')
  const uj=JSON.stringify(JSON.stringify({username:'20230101',nickname:'李同学',role:'STUDENT',id:3}))

  // 1. AI 学习助手发送消息
  await cdp.send('Page.navigate',{url:BASE+'/'})
  await new Promise(r=>setTimeout(r,700))
  await cdp.send('Runtime.evaluate',{expression:'localStorage.setItem("user",'+uj+')'})
  await cdp.send('Page.navigate',{url:BASE+'/learning/assistant'})
  await new Promise(r=>setTimeout(r,2000))
  const evalJs = `
    (function(){
      var ta = document.querySelector('.chat-input textarea');
      if(!ta) return 'NO_TEXTAREA';
      var setter = Object.getOwnPropertyDescriptor(window.HTMLTextAreaElement.prototype,'value').set;
      setter.call(ta,'请简要介绍机器学习的基本概念');
      ta.dispatchEvent(new Event('input',{bubbles:true}));
      var btns = Array.from(document.querySelectorAll('.chat-input button'));
      var send = btns.find(b=>b.innerText.includes('发送'));
      if(!send) return 'NO_SEND_BUTTON';
      send.click();
      return 'SENT';
    })()
  `
  let r = await cdp.send('Runtime.evaluate',{expression:evalJs,returnByValue:true})
  console.log('AI助手发送:', r.result.result.value)
  await new Promise(res=>setTimeout(res,6000))
  r = await cdp.send('Runtime.evaluate',{expression:`(function(){var b=document.querySelectorAll('.cb-chat__bubble');return JSON.stringify({count:b.length, last:b.length?b[b.length-1].innerText.slice(0,120):''})})()`,returnByValue:true})
  console.log('AI助手结果:', r.result.result.value)

  // 2. AI 导师匹配
  await cdp.send('Page.navigate',{url:BASE+'/ai/teacher-match'})
  await new Promise(r=>setTimeout(r,1800))
  r = await cdp.send('Runtime.evaluate',{expression:`
    (function(){
      var btns = Array.from(document.querySelectorAll('button'));
      var match = btns.find(b=>b.innerText.includes('开始 AI 匹配'));
      if(!match) return 'NO_MATCH_BUTTON';
      match.click();
      return 'CLICKED';
    })()
  `,returnByValue:true})
  console.log('AI匹配点击:', r.result.result.value)
  await new Promise(res=>setTimeout(res,6000))
  r = await cdp.send('Runtime.evaluate',{expression:`(function(){var items=document.querySelectorAll('.result-item');return JSON.stringify({count:items.length, first:items.length?items[0].innerText.slice(0,120):''})})()`,returnByValue:true})
  console.log('AI匹配结果:', r.result.result.value)

  ws.close();edge.kill();process.exit(0)
}
main().catch(e=>{console.error(e);process.exit(1)})
