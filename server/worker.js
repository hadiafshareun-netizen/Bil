import PAGE from './panel.js';
// فقط مسیر بازی باز است؛ هر چیز دیگری رد می‌شود
export default {
  fetch(req, env) {
    const url = new URL(req.url);
    const p = url.pathname;
    const ok = p === '/play' ? req.headers.get('Upgrade') === 'websocket' : ['/board', '/news', '/me', '/find', '/online', '/admin', '/admin/post', '/admin/players', '/admin/act'].includes(p);
    if (!ok) return new Response('Not found', { status: 404 });
    return env.HUB.get(env.HUB.idFromName('main')).fetch(req);
  }
};
const TYPES = new Set(['LV','PIC','NAME','CFG','AIM','AIMOFF','PLACE','CHAT','CALL','SHOT','STATE']);
const fa = new Intl.DateTimeFormat('en-US-u-ca-persian', { year: 'numeric', month: 'numeric', timeZone: 'Asia/Tehran' });
const day = t => Math.floor((t + 126e5) / 864e5);        // روز به وقت تهران
const weekKey = t => Math.floor((day(t) - 2) / 7);      // هفته از شنبه
const monthKey = t => fa.format(t);                     // ماه شمسی
export class Hub {
  constructor(state, env) { this.env = env; this.state = state; this.hits = new Map(); this.seen = new Map(); this.rate = new WeakMap(); }
  limit(ip, now) {
    if (this.hits.size > 5000) this.hits.clear();
    const list = (this.hits.get(ip) || []).filter(t => now - t < 60000);
    if (list.length >= 90) return false;
    this.hits.set(ip, [...list, now]);
    return true;
  }
  async board(period, me) {
    const now = Date.now(), k = period === 'week' ? weekKey(now) : period === 'month' ? monthKey(now) : null;
    const all = [...(await this.state.storage.list({ prefix: 'p:' })).entries()];
    const rows = all.map(([id, u]) => ({ name: u.name, code: u.code || '', me: id === 'p:' + me, wins: k === null ? u.all : u[period]?.k === k ? u[period].n : 0 }))
      .filter(r => r.wins > 0).sort((a, b) => b.wins - a.wins);
    rows.forEach((r, i) => r.rank = i + 1);
    return Response.json({ rows: rows.filter(r => r.rank <= 50 || r.me) });
  }
  async news() {
    const now = Date.now(), left = key => { let n = 1; while (n < 32 && key(now + n * 864e5) === key(now)) n++; return n; };
    const d = (await this.state.storage.get('news')) || { news: [], week: '', month: '' };
    return Response.json({ ...d, weekLeft: left(weekKey), monthLeft: left(monthKey) });
  }
  admin(req) {
    const key = this.env.ADMIN_KEY;
    return !!key && key.length >= 16 && req.headers.get('Authorization') === 'Bearer ' + key;
  }
  async players(req) {
    if (!this.admin(req)) return new Response('denied', { status: 401 });
    const all = [...(await this.state.storage.list({ prefix: 'p:' })).values()];
    const online = (await this.online('').json()).count;
    return Response.json({ online, players: all.filter(u => u.code).map(u => ({ name: u.name || '', code: u.code, wins: u.all, ban: !!u.ban, gift: u.gift || 0 })).sort((a, b) => b.wins - a.wins) });
  }
  async act(req) {
    if (!this.admin(req)) return new Response('denied', { status: 401 });
    const { code, action, value } = await req.json(), db = this.state.storage;
    const guest = await db.get('c:' + code), u = guest && await db.get('p:' + guest);
    if (!u) return new Response('none', { status: 404 });
    if (action === 'gift') u.gift = Math.min(1e6, (u.gift || 0) + Math.max(0, Math.floor(Number(value) || 0)));
    else if (action === 'ban') u.ban = !!value;
    else if (action === 'reset') { u.all = 0; delete u.week; delete u.month; }
    await db.put('p:' + guest, u);
    if (u.ban) for (const s of this.state.getWebSockets()) if (s.deserializeAttachment().guest === guest) s.close(4003, 'ban');
    return Response.json({ ok: true });
  }
  // حضور + ثبت بازیکن + تحویل هدیه‌ی مدیر
  async beat(guest, name) {
    let gift = 0;
    if (/^[0-9a-f-]{36}$/.test(guest)) {
      const db = this.state.storage;
      let u = await db.get('p:' + guest);
      if (name && (!u || !u.code || u.name !== name.slice(0, 30))) { await this.me(guest, name); u = await db.get('p:' + guest); }
      if (u?.gift) { gift = u.gift; u.gift = 0; await db.put('p:' + guest, u); }
    }
    const { count } = await this.online(guest).json();
    return Response.json({ count, gift });
  }
  async post(req) {
    if (!this.admin(req)) return new Response('denied', { status: 401 });
    const { type, text } = await req.json(), v = String(text || '').slice(0, 500);
    const d = (await this.state.storage.get('news')) || { news: [], week: '', month: '' };
    if (type === 'week' || type === 'month') d[type] = v;
    else d.news = v ? [{ t: Date.now(), text: v }, ...d.news].slice(0, 20) : [];
    await this.state.storage.put('news', d);
    return Response.json({ ok: true });
  }
  async win(sub, name) {
    const now = Date.now(), u = (await this.state.storage.get('p:' + sub)) || { all: 0 };
    u.name = name; u.all++;
    for (const [f, k] of [['week', weekKey(now)], ['month', monthKey(now)]]) u[f] = { k, n: u[f]?.k === k ? u[f].n + 1 : 1 };
    await this.state.storage.put('p:' + sub, u);
  }
  // برد فقط وقتی ثبت می‌شود که هر دو طرف یک نتیجه بدهند
  async result(ws, claim) {
    const a = ws.deserializeAttachment(), o = this.peer(ws);
    if (!o || a.claim !== undefined) return;
    a.claim = claim; ws.serializeAttachment(a);
    const b = o.deserializeAttachment();
    if (b.claim === undefined || b.claim === claim) return;
    const win = claim === '1' ? a : b;
    await this.win(win.guest, win.name || 'بازیکن');
  }
  async me(guest, name) {
    if (!/^[0-9a-f-]{36}$/.test(guest)) return new Response('Bad request', { status: 400 });
    const db = this.state.storage, u = (await db.get('p:' + guest)) || { all: 0 };
    while (!u.code) {
      const c = String(100000 + crypto.getRandomValues(new Uint32Array(1))[0] % 900000);
      if (!(await db.get('c:' + c))) { u.code = c; await db.put('c:' + c, guest); }
    }
    u.name = String(name || u.name || 'بازیکن').slice(0, 30);
    await db.put('p:' + guest, u);
    return Response.json({ code: u.code });
  }
  async find(code) {
    const guest = await this.state.storage.get('c:' + code), u = guest && await this.state.storage.get('p:' + guest);
    return u ? Response.json({ code, name: u.name, wins: u.all }) : new Response('none', { status: 404 });
  }
  // حاضر = در ۱۵۰ ثانیه‌ی اخیر خبر داده، یا الان در بازی/صف است
  online(guest) {
    const now = Date.now();
    if (/^[0-9a-f-]{36}$/.test(guest)) this.seen.set(guest, now);
    for (const [g, t] of this.seen) if (now - t > 150000) this.seen.delete(g);
    const all = new Set(this.seen.keys());
    for (const s of this.state.getWebSockets()) if (s.readyState === 1) all.add(s.deserializeAttachment().guest);
    return Response.json({ count: all.size });
  }
  async fetch(req) {
    const url = new URL(req.url), now = Date.now();
    const ip = req.headers.get('CF-Connecting-IP') || '?';
    if (url.pathname === '/admin') return new Response(PAGE, { headers: { 'content-type': 'text/html; charset=utf-8', 'x-frame-options': 'DENY', 'cache-control': 'no-store' } });
    if (!this.limit(ip, now)) return new Response('Too many', { status: 429 });
    if (url.pathname === '/board') return this.board(url.searchParams.get('period'), url.searchParams.get('guest'));
    if (url.pathname === '/online') return this.beat(url.searchParams.get('guest') || '', url.searchParams.get('name') || '');
    if (url.pathname === '/me') return this.me(url.searchParams.get('guest') || '', url.searchParams.get('name'));
    if (url.pathname === '/find') return this.find(url.searchParams.get('code'));
    if (url.pathname === '/news') return this.news();
    if (url.pathname === '/admin/post' && req.method === 'POST') return this.post(req);
    if (url.pathname === '/admin/players') return this.players(req);
    if (url.pathname === '/admin/act' && req.method === 'POST') return this.act(req);
    const guest = url.searchParams.get('guest') || '', room = url.searchParams.get('room') || '';
    if (!/^[0-9a-f-]{36}$/.test(guest) || !/^(250|500|1000)(-\d{1,6})?$/.test(room))
      return new Response('Bad request', { status: 400 });
    if ((await this.state.storage.get('p:' + guest))?.ban) return new Response('banned', { status: 403 });
    // هر بازیکن فقط یک اتصال دارد
    for (const w of this.state.getWebSockets()) if (w.deserializeAttachment().guest === guest) w.close(4001, 'replaced');
    const [client, ws] = Object.values(new WebSocketPair());
    const other = this.state.getWebSockets().find(w => {
      const a = w.deserializeAttachment();
      return w.readyState === 1 && !a.peer && a.room === room && a.guest !== guest;
    });
    const id = crypto.randomUUID(), a = { id, guest, room, peer: null };
    this.state.acceptWebSocket(ws, [id]);
    if (other) {
      const o = other.deserializeAttachment();
      o.peer = id; a.peer = o.id; other.serializeAttachment(o);
    }
    ws.serializeAttachment(a);
    if (other) { other.send('MATCHED|0'); ws.send('MATCHED|1'); }
    return new Response(null, { status: 101, webSocket: client });
  }
  peer(ws) { const id = ws.deserializeAttachment().peer; return id ? this.state.getWebSockets(id)[0] : null; }
  webSocketMessage(ws, msg) {
    if (msg === 'RESULT|0' || msg === 'RESULT|1') return this.result(ws, msg.slice(7));
    const sec = Math.floor(Date.now() / 1000);
    let r = this.rate.get(ws);
    if (!r || r.sec !== sec) this.rate.set(ws, r = { sec, n: 0 });
    // سیل پیام، پیام بزرگ یا نوع ناشناخته: قطع اتصال
    if (++r.n > 60 || typeof msg !== 'string' || msg.length > 8000 || !TYPES.has(msg.split('|', 1)[0]))
      return ws.close(1008, 'bad');
    if (msg.startsWith('NAME|')) {
      const a = ws.deserializeAttachment();
      a.name = msg.split('|')[1].slice(0, 30); ws.serializeAttachment(a);
    }
    const o = this.peer(ws);
    if (o && o.readyState === 1) o.send(msg);
  }
  webSocketClose(ws) { this.drop(ws); }
  webSocketError(ws) { this.drop(ws); }
  drop(ws) { try { this.peer(ws)?.close(4000, 'left'); } catch {} try { ws.close(1000); } catch {} }
}
