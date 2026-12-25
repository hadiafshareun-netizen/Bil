export default {
  fetch: (req, env) => env.HUB.get(env.HUB.idFromName('main')).fetch(req)
};
const json = (o, status = 200) => Response.json(o, { status });
export class Hub {
  constructor(state, env) { this.state = state; this.env = env; this.db = state.storage; }
  async fetch(req) {
    try { return await this.route(req, new URL(req.url)); }
    catch (e) { console.error(e); return json({ error: 'server' }, 500); }
  }
  async user(token) {
    const s = token && await this.db.get('s:' + token);
    if (!s || s.exp < Date.now()) return null;
    const u = await this.db.get('u:' + s.sub);
    return u && !u.ban ? u : null;
  }
  async route(req, url) {
    const p = url.pathname, token = (req.headers.get('Authorization') || '').replace('Bearer ', '');
    if (p === '/config') return json({ clientId: this.env.GOOGLE_CLIENT_ID || '' });
    if (p === '/login' && req.method === 'POST') {
      const { idToken } = await req.json();
      const r = await fetch('https://oauth2.googleapis.com/tokeninfo?id_token=' + encodeURIComponent(idToken));
      const g = r.ok ? await r.json() : null;
      if (!g || !this.env.GOOGLE_CLIENT_ID || g.aud !== this.env.GOOGLE_CLIENT_ID) return json({ error: 'login' }, 401);
      const u = await this.db.get('u:' + g.sub) || { sub: g.sub, created: Date.now(), ban: false, stats: {} };
      u.email = g.email; u.name = g.name || '';
      if (u.ban) return json({ error: 'banned' }, 403);
      if (!u.pid) { u.pid = ((await this.db.get('nextPid')) || 1000) + 1; await this.db.put('nextPid', u.pid); }
      const t = crypto.randomUUID() + crypto.randomUUID();
      await this.db.put('u:' + g.sub, u);
      await this.db.put('s:' + t, { sub: g.sub, exp: Date.now() + 30 * 864e5 });
      return json({ token: t, name: u.name, pid: u.pid, stats: u.stats });
    }
    if (p.startsWith('/admin/')) {
      const key = this.env.ADMIN_KEY;
      if (!key || key.length < 16 || token !== key) return json({ error: 'denied' }, 401);
      if (p === '/admin/players') return json([...(await this.db.list({ prefix: 'u:' })).values()]);
      if (p === '/admin/ban' && req.method === 'POST') {
        const { sub, ban } = await req.json(), u = await this.db.get('u:' + sub);
        if (!u) return json({ error: 'none' }, 404);
        u.ban = !!ban; await this.db.put('u:' + sub, u);
        if (u.ban) for (const w of this.state.getWebSockets()) if (w.deserializeAttachment().sub === sub) w.close(4003, 'ban');
        return json(u);
      }
    }
    let u = await this.user(token);
    const guest = url.searchParams.get('guest') || '';
    if (!u && p === '/play' && /^[0-9a-f-]{36}$/.test(guest)) u = { sub: 'g:' + guest };
    if (!u) return json({ error: 'auth' }, 401);
    if (p === '/sync' && req.method === 'POST') {
      const b = await req.json(), n = v => Math.max(0, Math.min(1e9, Math.floor(Number(v) || 0)));
      u.stats = { wallet: n(b.wallet), xp: Math.max(n(b.xp), n(u.stats.xp)), nick: String(b.nick || '').slice(0, 30) };
      await this.db.put('u:' + u.sub, u);
      return json({ ok: true });
    }
    if (p === '/play' && req.headers.get('Upgrade') === 'websocket') {
      const room = (url.searchParams.get('room') || '').slice(0, 12);
      const [client, ws] = Object.values(new WebSocketPair());
      const other = this.state.getWebSockets().find(w => {
        const a = w.deserializeAttachment();
        return w.readyState === 1 && !a.peer && a.room === room && a.sub !== u.sub;
      });
      const id = crypto.randomUUID(), a = { id, sub: u.sub, room, peer: null };
      this.state.acceptWebSocket(ws, [id]);
      if (other) {
        const o = other.deserializeAttachment();
        o.peer = id; a.peer = o.id; other.serializeAttachment(o);
      }
      ws.serializeAttachment(a);
      if (other) { other.send('MATCHED|0'); ws.send('MATCHED|1'); }
      return new Response(null, { status: 101, webSocket: client });
    }
    return json({ error: 'notfound' }, 404);
  }
  peer(ws) { const id = ws.deserializeAttachment().peer; return id ? this.state.getWebSockets(id)[0] : null; }
  webSocketMessage(ws, msg) {
    if (typeof msg !== 'string' || msg.length > 8000 || msg.startsWith('MATCHED')) return;
    const o = this.peer(ws);
    if (o && o.readyState === 1) o.send(msg);
  }
  webSocketClose(ws) { this.drop(ws); }
  webSocketError(ws) { this.drop(ws); }
  drop(ws) { try { this.peer(ws)?.close(4000, 'left'); } catch {} try { ws.close(1000); } catch {} }
}
