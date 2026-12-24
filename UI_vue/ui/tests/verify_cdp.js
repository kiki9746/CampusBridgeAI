/* 临时验证脚本：通过 CDP 加载各路由，收集 console 错误与标题，验证渲染是否正常 */
const { spawn } = require('child_process')
const http = require('http')
const WebSocket = require('ws')

const EDGE = 'C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe'
const PORT = 9333
const BASE = 'http://localhost:9876'

function get(url) {
  return new Promise((resolve, reject) => {
    http.get(url, res => { let d = ''; res.on('data', c => d += c); res.on('end', () => resolve(JSON.parse(d))) }).on('error', reject)
  })
}

class CDP {
  constructor(ws) { this.ws = ws; this.id = 0; this.pending = new Map(); this.events = []
    ws.on('message', raw => {
      const msg = JSON.parse(raw)
      if (msg.id && this.pending.has(msg.id)) { this.pending.get(msg.id)(msg); this.pending.delete(msg.id) }
      else if (msg.method) this.events.push(msg)
    })
  }
  send(method, params = {}) {
    const id = ++this.id
    return new Promise(resolve => { this.pending.set(id, resolve); this.ws.send(JSON.stringify({ id, method, params })) })
  }
}

async function main() {
  const edge = spawn(EDGE, [
    '--headless=new', `--remote-debugging-port=${PORT}`, '--no-first-run', '--disable-gpu',
    '--user-data-dir=C:/Users/30538/AppData/Local/Temp/cb-edge-cdp', 'about:blank'
  ], { stdio: 'ignore' })

  await new Promise(r => setTimeout(r, 2500))
  const targets = await get(`http://127.0.0.1:${PORT}/json/list`)
  const page = targets.find(t => t.type === 'page')
  const ws = new WebSocket(page.webSocketDebuggerUrl)
  await new Promise(r => ws.on('open', r))
  const cdp = new CDP(ws)
  await cdp.send('Page.enable')
  await cdp.send('Runtime.enable')

  const args = process.argv.slice(2)
  const userArg = args.find(a => a.startsWith('--user='))
  const user = userArg ? userArg.split('=')[1] : null
  const routes = args.filter(a => !a.startsWith('--'))

  // 先访问首页以建立同源上下文，再注入登录态
  await cdp.send('Page.navigate', { url: BASE + '/' })
  await new Promise(r => setTimeout(r, 1200))
  if (user) {
    await cdp.send('Runtime.evaluate', {
      expression: `localStorage.setItem('user', ${JSON.stringify(JSON.stringify({ username: user, nickname: user, role: user === 'admin' ? 'ADMIN' : (user.startsWith('teacher') ? 'TEACHER' : 'STUDENT'), id: user === 'admin' ? 1 : (user.startsWith('teacher') ? 2 : 3) }))})`
    })
    await cdp.send('Page.reload')
    await new Promise(r => setTimeout(r, 1200))
  }

  const results = []
  for (const route of routes) {
    cdp.events = []
    const url = route.startsWith('http') ? route : BASE + (route.startsWith('/') ? route : '/' + route)
    await cdp.send('Page.navigate', { url })
    await new Promise(r => setTimeout(r, 1800))
    const evalRes = await cdp.send('Runtime.evaluate', {
      expression: `JSON.stringify({title:document.title, text:(document.body.innerText||'').slice(0,120), html:document.getElementById('app')?document.getElementById('app').innerHTML.length:0})`,
      returnByValue: true
    })
    const consoleErrors = cdp.events.filter(e => e.method === 'Runtime.exceptionThrown' ||
      (e.method === 'Runtime.consoleAPICalled' && e.params.type === 'error'))
      .map(e => e.method === 'Runtime.exceptionThrown'
        ? (e.params.exceptionDetails.exception?.description || e.params.exceptionDetails.text)
        : e.params.args.map(a => a.value || a.description).join(' '))
    let info = {}
    try { info = JSON.parse(evalRes.result.result.value) } catch (e) {}
    results.push({ route, title: info.title, appLen: info.html, text: (info.text || '').replace(/\n/g, ' ').slice(0, 80), errors: consoleErrors.slice(0, 3) })
  }

  console.log(JSON.stringify(results, null, 2))
  ws.close()
  edge.kill()
  process.exit(0)
}
main().catch(e => { console.error(e); process.exit(1) })
