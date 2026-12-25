// فقط مسیر بازی باز است؛ هر چیز دیگری رد می‌شود
export default {
  fetch(req, env) {
    const url = new URL(req.url);
    if (url.pathname !== '/play' || req.headers.get('Upgrade') !== 'websocket')
      return new Response('Not found', { status: 404 });
    return env.HUB.get(env.HUB.idFromName('main')).fetch(req);
  }
};
const TYPES = new Set(['LV','PIC','NAME','CFG','AIM','AIMOFF','PLACE','CHAT','CALL','SHOT','STATE']);
export class Hub {
  constructor(state) { this.state = state; this.hits = new Map(); this.rate = new WeakMap(); }
  fetch(req) {
    const url = new URL(req.url), now = Date.now();
    const ip = req.headers.get('CF-Connecting-IP') || '?';
    const guest = url.searchParams.get('guest') || '', room = url.searchParams.get('room') || '';
    if (!/^[0-9a-f-]{36}$/.test(guest) || !/^(250|500|1000)(-\d{1,6})?$/.test(room))
      return new Response('Bad request', { status: 400 });
    // حداکثر ۳۰ اتصال در دقیقه از هر آی‌پی
    if (this.hits.size > 5000) this.hits.clear();
    const list = (this.hits.get(ip) || []).filter(t => now - t < 60000);
    if (list.length >= 30) return new Response('Too many', { status: 429 });
    this.hits.set(ip, [...list, now]);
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
    const sec = Math.floor(Date.now() / 1000);
    let r = this.rate.get(ws);
    if (!r || r.sec !== sec) this.rate.set(ws, r = { sec, n: 0 });
    // سیل پیام، پیام بزرگ یا نوع ناشناخته: قطع اتصال
    if (++r.n > 60 || typeof msg !== 'string' || msg.length > 8000 || !TYPES.has(msg.split('|', 1)[0]))
      return ws.close(1008, 'bad');
    const o = this.peer(ws);
    if (o && o.readyState === 1) o.send(msg);
  }
  webSocketClose(ws) { this.drop(ws); }
  webSocketError(ws) { this.drop(ws); }
  drop(ws) { try { this.peer(ws)?.close(4000, 'left'); } catch {} try { ws.close(1000); } catch {} }
}
