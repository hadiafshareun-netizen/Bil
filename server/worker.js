import PAGE from './panel.js';
// فقط مسیر بازی باز است؛ هر چیز دیگری رد می‌شود
export default {
  fetch(req, env) {
    const url = new URL(req.url);
    const p = url.pathname;
    if (p === '/privacy') return new Response('<!doctype html><html lang=fa dir=rtl><meta charset=utf-8><meta name=viewport content="width=device-width,initial-scale=1"><body style="font-family:sans-serif;padding:20px;line-height:2"><h2>حریم خصوصی بازی بیلیارد</h2>'
      + '<p>برای بازی آنلاین این اطلاعات روی سرور ذخیره می‌شود: شناسه‌ی تصادفی دستگاه، نام نمایشی، سکه، سطح، جام، بردها، خریدها و در صورت ورود با جیمیل، نشانی ایمیل.</p>'
      + '<p>پرداخت‌ها از طریق کافه‌بازار انجام می‌شود و اطلاعات کارت بانکی به ما نمی‌رسد.</p><p>دوربین فقط برای خواندن کد QR و دسترسی بلوتوث و مکان (در اندرویدهای قدیمی) فقط برای اتصال دو گوشی است.</p>'
      + '<p>این اطلاعات برای تبلیغات فروخته نمی‌شود. برای پرسش یا درخواست درباره‌ی اطلاعات خود، از راه پشتیبانی درج‌شده در صفحه‌ی بازی در بازار تماس بگیرید.</p>', { headers: { 'content-type': 'text/html; charset=utf-8' } });
    const ok = p === '/play' || p === '/bell' ? req.headers.get('Upgrade') === 'websocket' : ['/board', '/news', '/me', '/find', '/join', '/online', '/admin', '/admin/post', '/admin/players', '/admin/act', '/account', '/iap', '/price', '/invite', '/friend', '/contact', '/card', '/status', '/vote', '/admin/poll'].includes(p);
    if (!ok) return new Response('Not found', { status: 404 });
    return env.HUB.get(env.HUB.idFromName('main')).fetch(req);
  }
};
const banned = u => !!u?.ban && (!u.until || u.until > Date.now());
const TALK = { callGame: 0, vpack: 10, chatExtra: false, chatPack: 10, chatPrice: 100, chatMax: 3, sec: 10, chat: true, chatDaily: 0, chatGame: 0, calls: true, callDaily: 0, extra: false, extraMax: 3, price: 100 };
const BAD = 'کیر کیری کون کونی کسکش کصکش کسخل کصخل کسمغز کسننه کصننه جنده جاکش دیوث قحبه مادرجنده مادرقحبه حرومزاده حرامزاده پدرسگ پدرسوخته لاشی گوه گایید گاییدم گاییدمت بیناموس fuck fucker fucking shit bitch asshole dick pussy whore cunt motherfucker kir kos koon kooni jende koskesh kosnane'.split(' ');
const SUF = ['', 'ها', 'های', 'ی', 'ت', 'م', 'ش', 'تون', 'تو', 'مون', 'شون', 'ا'];
const norm = s => s.toLowerCase().replace(/[يى]/g, 'ی').replace(/ك/g, 'ک').replace(/[أإآ]/g, 'ا').replace(/ة/g, 'ه').replace(/[\u200c\u0640\p{Mn}]/gu, '').replace(/(.)\1+/gu, '$1');
export function clean(text, extra = []) {
  const words = new Set([...BAD, ...extra.filter(w => !w.includes(' '))].map(norm).filter(Boolean)), whole = norm(text);
  if (extra.some(w => w.includes(' ') && whole.includes(norm(w)))) return '***';
  const bad = t => { const n = norm(t); return SUF.some(s => n.endsWith(s) && words.has(n.slice(0, n.length - s.length))) || [...words].some(w => w.length >= 5 && n.includes(w)); };
  return text.replace(/(?<![\p{L}\p{M}\p{N}])\p{L}(?:[^\p{L}\p{N}]+\p{L}(?![\p{L}\p{M}\p{N}])){2,}/gu, m => bad(m.replace(/[^\p{L}]/gu, '')) ? '***' : m)
    .replace(/[\p{L}\p{M}\p{N}\u200c]+/gu, m => bad(m) ? '***' : m);
}
const TYPES = new Set(['LV','PIC','NAME','CFG','AIM','AIMS','AIMOFF','PLACE','CHAT','MSG','VOICE','CALL','SHOT','STATE','SEQ','SYNC']);
const fa = new Intl.DateTimeFormat('en-US-u-ca-persian', { year: 'numeric', month: 'numeric', timeZone: 'Asia/Tehran' });
const day = t => Math.floor((t + 126e5) / 864e5);        // روز به وقت تهران
const weekKey = t => Math.floor((day(t) - 2) / 7);      // هفته از شنبه
const monthKey = t => fa.format(t);                     // ماه شمسی
// شناسه‌ی وب گوگل (محرمانه نیست)؛ از پنل هم می‌توان آن را عوض کرد
const GOOGLE_WEB_ID = '487397050889-u2ca0lcsk5arv9tomtb9sfh8jpcrt8l3.apps.googleusercontent.com';
const STORE = { price: 50000, bonus: 1000, rsa: '', jwt: '', items: {}, packs: [
  { sku: 'coin1000', title: 'بسته ۱۰۰۰ سکه', coins: 1000, price: 10000, on: true },
  { sku: 'coin3000', title: 'بسته ۳۰۰۰ سکه', coins: 3000, price: 25000, on: true },
  { sku: 'coin5000', title: 'بسته ۵۰۰۰ سکه', coins: 5000, price: 35000, on: true }] };
const INVITE = { on: true, reward: 1000, inviter: 1000, max: 50, days: 7 };
const PKG = 'com.billiards.game';
const isItem = s => /^(tbl|cue)[1-9]\d{0,2}$/.test(s);
const bytes = s => Uint8Array.from(atob(s), c => c.charCodeAt(0));
const b64u = b => btoa(String.fromCharCode(...new Uint8Array(b))).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
export class Hub {
  constructor(state, env) { this.env = env; this.state = state; this.hits = new Map(); this.seen = new Map(); this.rate = new WeakMap(); this.lost = new Map(); }
  limit(ip, now) {
    if (this.hits.size > 5000) this.hits.clear();
    const list = (this.hits.get(ip) || []).filter(t => now - t < 60000);
    if (list.length >= 90) return false;
    this.hits.set(ip, [...list, now]);
    return true;
  }
  // کلی: جام از زمان نصب. هر رویداد: فقط جام بازی‌های آنلاین در بازه‌ی همان رویداد
  async board(me) {
    const now = Date.now(), c = await this.cfg();
    if (!this.snap || now - this.snap.t > 120000) this.snap = { t: now, all: [...(await this.state.storage.list({ prefix: 'p:' })).entries()] };
    const all = this.snap.all;
    const row = (id, u, cups) => ({ name: u.name, code: u.code || '', me: id === 'p:' + me, cups, wins: u.all || 0 });
    const top = list => { list.forEach((r, i) => r.rank = i + 1); return list.filter(r => r.rank <= 50 || r.me); };
    const rows = top(all.filter(([id, u]) => id === 'p:' + me || (!banned(u) && !u.flag)).map(([id, u]) => row(id, u, u.cups || 0)).filter(r => r.cups > 0 || r.wins > 0).sort((a, b) => b.cups - a.cups || b.wins - a.wins));
    const events = c.races.filter(r => now - r.end < 864e5).map(r => ({ id: r.id, title: r.title, prizes: r.prizes, cardPrizes: r.cardPrizes || r.prizes.map(() => r.cards || 0), left: Math.max(0, Math.floor((r.end - now) / 1000)),
      rows: top(this.ranked(all, r.id).map(([id, u]) => row(id, u, u.ev[r.id]))) }));
    return Response.json({ rows, events });
  }
  ranked(all, id) {
    return all.filter(([, u]) => !banned(u) && !u.flag && u.ev?.[id] > 0).sort((a, b) => b[1].ev[id] - a[1].ev[id] || (a[1].evt?.[id] || 0) - (b[1].evt?.[id] || 0));
  }
  async news(guest) {
    const now = Date.now(), left = key => { let n = 1; while (n < 32 && key(now + n * 864e5) === key(now)) n++; return n; };
    const d = (await this.state.storage.get('news')) || { news: [], week: '', month: '' };
    const c = await this.cfg(), u = (await this.state.storage.get('p:' + guest)) || {};
    const challenges = c.challenges.filter(x => x.end > now).map(x => ({ title: x.title, type: x.type, minFee: x.minFee, cap: x.cap, rules: x.rules, goal: x.goal, reward: x.reward, cards: x.cards || 0, have: Math.min(x.goal, u.ch?.[x.id] || 0), left: Math.ceil((x.end - now) / 36e5) }));
    const today = u.claim === day(now), streak = today || u.claim === day(now) - 1 ? u.streak || 0 : 0;
    const attend = c.attend.on ? { rewards: c.attend.rewards, done: today ? (streak - 1) % 7 + 1 : streak % 7, today } : null;
    const races = c.races.filter(r => !r.paid).map(r => ({ id: r.id, join: !!r.join, joined: !!r.joined?.includes(guest), wait: !!r.wait, closed: !!r.closed, count: (r.joined || []).length, min: r.minPlayers || 0, startIn: Math.max(0, Math.ceil(((r.start || 0) - now) / 36e5)), costCoins: r.costCoins || 0, costCards: r.costCards || 0, title: r.title, minFee: r.minFee, rules: r.rules, prizes: r.prizes, cardPrizes: r.cardPrizes || r.prizes.map(() => r.cards || 0), have: u.ev?.[r.id] || 0, left: Math.max(0, Math.ceil((r.end - now) / 36e5)) }));
    return Response.json({ races, challenges, attend, news: d.news.filter(n => n.t <= now), polls: await this.polls(guest), week: d.week, month: d.month, weekLeft: left(weekKey), monthLeft: left(monthKey) });
  }
  admin(req) {
    const key = this.env.ADMIN_KEY;
    return !!key && key.length >= 16 && req.headers.get('Authorization') === 'Bearer ' + key;
  }
  async cfg() { const c = { maint: false, words: [], talk: {}, attend: { on: false, rewards: [50, 75, 100, 150, 200, 300, 500] }, challenges: [], races: [], templates: [], limits: { online: -1, robot: -1, bt: -1 }, fees: [250, 500, 1000], pay: { cut: 20, fcut: 20, robot: 0, bt: 0, cap: 10 }, prices: {}, ...(await this.state.storage.get('cfg')) }; if (c.mUntil && Date.now() >= c.mUntil) c.maint = false; c.gid ||= GOOGLE_WEB_ID; c.store = { ...STORE, ...c.store }; c.invite = { ...INVITE, ...c.invite }; c.talk = { ...TALK, ...c.talk }; return c; }
  async stat(field) {
    const k = 'st:' + day(Date.now()), d = (await this.state.storage.get(k)) || { games: 0, active: 0, born: 0 };
    d[field] = (d[field] || 0) + 1; await this.state.storage.put(k, d);
  }
  // پایان رویداد رقابتی: سه نفر اول خودکار جایزه می‌گیرند
  async refund(r) { for (const g of r.joined || []) if (r.costCoins || r.costCards) await this.claim(g, '↩️ بازگشت ورودی ' + r.title, r.costCoins, r.costCards); }
  async join(q) {
    const db = this.state.storage, g = q.get('guest') || '';
    await this.settle();
    const c = await this.cfg(), u = await db.get('p:' + g), r = c.races.find(x => x.id === q.get('id'));
    if (!u || banned(u) || !r || r.paid) return Response.json({ ok: false });
    if (r.joined?.includes(g)) return Response.json({ ok: true, fresh: false, cards: u.cards || 0 });
    if (r.closed || (u.cards || 0) < (r.costCards || 0)) return Response.json({ ok: false });
    u.cards = (u.cards || 0) - (r.costCards || 0); await db.put('p:' + g, u);
    r.joined = [...(r.joined || []), g]; await db.put('cfg', c); await this.settle();
    return Response.json({ ok: true, fresh: true, coins: r.costCoins || 0, cards: u.cards });
  }
  async settle() {
    const c = await this.cfg(), now = Date.now(), db = this.state.storage;
    for (const r of c.races) {
      if (r.wait && !r.paid && r.end > now) {
        const n = (r.joined || []).length, full = r.minPlayers && n >= r.minPlayers, late = r.regEnd && now >= r.regEnd;
        if (full || (late && !r.minPlayers)) {
          r.wait = false; r.closed = true; r.start = now + r.delayHours * 36e5; r.end = r.start + r.days * 864e5; await db.put('cfg', c);
          for (const g of r.joined || []) { const u = await db.get('p:' + g); if (u) { u.msg = '🏁 رویداد ' + r.title + ' تکمیل شد؛ ' + (r.delayHours ? r.delayHours + ' ساعت دیگر شروع می‌شود' : 'همین حالا شروع شد'); await db.put('p:' + g, u); } }
        } else if (late) r.end = now;
      }
      if (r.paid || r.end > now) continue;
      if (r.wait) { r.paid = true; r.winners = 'لغو شد (به حد نصاب نرسید)'; await db.put('cfg', c); await this.refund(r); continue; }
      r.paid = true; await db.put('cfg', c);
      const top = this.ranked([...(await db.list({ prefix: 'p:' }))], r.id).slice(0, r.prizes.length);
      for (const [i, [id, u]] of top.entries()) { await this.claim(id.slice(2), '🏁 رویداد ' + r.title + ' (نفر ' + (i + 1) + ')', r.prizes[i], r.cardPrizes?.[i] ?? r.cards); }
      r.winners = top.map(([, u], i) => (i + 1) + '. ' + u.name + ' (' + r.prizes[i] + ' سکه)').join('، ') || 'بدون برنده';
      await db.put('cfg', c);
      const d = (await db.get('news')) || { news: [], week: '', month: '' };
      d.news = [{ t: now, text: '🏁 ' + r.title + ' تمام شد: ' + r.winners }, ...d.news].slice(0, 20);
      await db.put('news', d);
    }
    const next = c.races.filter(r => !r.paid).map(r => r.end);
    if (next.length) await db.setAlarm(Math.min(...next));
  }
  alarm() { return this.settle(); }
  // ثبت‌نام/ورود با گوگل؛ پس از ورود، ذخیره با توکن نشست انجام می‌شود
  async account(req) {
    const { idToken, session, guest, save } = await req.json(), db = this.state.storage;
    if (!save || JSON.stringify(save).length > 20000) return new Response('bad', { status: 400 });
    if (session) {
      const [sub, secret] = String(session).split('.'), a = await db.get('g:' + sub);
      if (!a || a.secret !== secret) return new Response('denied', { status: 401 });
      a.save = save; await db.put('g:' + sub, a);
      return Response.json({ ok: true });
    }
    const { gid } = await this.cfg();
    if (!gid) return new Response('off', { status: 503 });
    const res = await fetch('https://oauth2.googleapis.com/tokeninfo?id_token=' + encodeURIComponent(String(idToken)));
    const t = res.ok ? await res.json() : {};
    if (t.aud !== gid || !['accounts.google.com', 'https://accounts.google.com'].includes(t.iss) || !(t.exp * 1000 > Date.now()) || !t.sub) return new Response('denied', { status: 401 });
    let a = await db.get('g:' + t.sub);
    const old = !!a;
    if (!a) {
      if (!/^[0-9a-f-]{36}$/.test(guest)) return new Response('bad', { status: 400 });
      if (await db.get('gl:' + guest)) return new Response('linked', { status: 409 });
      a = { guest, save, born: Date.now() };
      await db.put('gl:' + guest, t.sub);
    }
    a.secret = crypto.randomUUID(); a.email = t.email || '';
    await db.put('g:' + t.sub, a);
    return Response.json({ session: t.sub + '.' + a.secret, guest: a.guest, email: a.email, save: old ? a.save : null });
  }
  // تأیید امضای بازار و ثبت خرید؛ هر توکن فقط برای یک بازیکن سکه می‌دهد
  async iap(req) {
    const { guest, json, sig } = await req.json(), { store } = await this.cfg(), db = this.state.storage;
    if (!/^[0-9a-f-]{36}$/.test(guest) || !store.rsa) return new Response('bad', { status: 400 });
    let p;
    try {
      const key = await crypto.subtle.importKey('spki', bytes(store.rsa), { name: 'RSASSA-PKCS1-v1_5', hash: 'SHA-1' }, false, ['verify']);
      if (!await crypto.subtle.verify('RSASSA-PKCS1-v1_5', key, bytes(sig), new TextEncoder().encode(json))) throw 0;
      p = JSON.parse(json);
    } catch { return new Response('denied', { status: 401 }); }
    if (p.packageName !== PKG || !p.purchaseToken || p.purchaseState) return new Response('denied', { status: 401 });
    const sku = String(p.productId), pack = store.packs.find(x => x.sku === sku);
    if (!pack && !isItem(sku)) return new Response('unknown', { status: 404 });
    let a = await db.get('iap:' + p.purchaseToken);
    if (!a) {
      const state = await this.bazaar(sku, p.purchaseToken);
      // retry: بازار در دسترس نیست؛ خرید رد نمی‌شود و بعداً دوباره بررسی می‌شود
      if (state === 'retry') return new Response('retry', { status: 503 });
      if (state === 'bad') return new Response('denied', { status: 402 });
      a = { guest, sku, coins: pack ? pack.coins : store.bonus, t: Date.now(), price: pack?.price ?? store.items[sku]?.price ?? store.price };
      await db.put('iap:' + p.purchaseToken, a);
    }
    return Response.json({ coins: a.guest === guest ? a.coins : 0 });
  }
  // استعلام از خود بازار؛ کلید فقط در Secretهای سرور است
  async bazaar(sku, token) {
    const secret = this.env.BAZAAR_API_SECRET;
    if (!secret) return 'ok'; // هنوز تنظیم نشده: فقط بررسی امضا
    try {
      const url = 'https://pardakht.cafebazaar.ir/devapi/v2/api/validate/' + PKG + '/inapp/' + encodeURIComponent(sku) + '/purchases/' + encodeURIComponent(token) + '/';
      const res = await fetch(url, { headers: { 'CAFEBAZAAR-PISHKHAN-API-SECRET': secret }, signal: AbortSignal.timeout(8000) });
      if (res.status === 404) return 'bad';
      if (!res.ok) { console.log('bazaar', res.status); return 'retry'; }
      const { purchaseState } = await res.json();
      return purchaseState === 0 ? 'ok' : purchaseState === undefined ? 'retry' : 'bad';
    } catch { return 'retry'; }
  }
  // توکن «تخفیف پویا»ی بازار: قیمت پنل (ریال) با امضای HS256
  async price(sku) {
    const { store } = await this.cfg(), pack = store.packs.find(x => x.sku === sku && x.on);
    const toman = pack ? pack.price : isItem(sku) && !store.items[sku]?.off ? store.items[sku]?.price ?? store.price : 0;
    if (!store.jwt || !toman) return Response.json({ token: '' });
    const enc = s => new TextEncoder().encode(s);
    const body = b64u(enc(JSON.stringify({ alg: 'HS256', typ: 'JWT' }))) + '.' + b64u(enc(JSON.stringify({ price: toman * 10, package_name: PKG, sku, exp: Math.floor(Date.now() / 1000) + 600 })));
    const key = await crypto.subtle.importKey('raw', enc(store.jwt), { name: 'HMAC', hash: 'SHA-256' }, false, ['sign']);
    return Response.json({ token: body + '.' + b64u(await crypto.subtle.sign('HMAC', key, enc(body))) });
  }
  // کد دعوت: فقط با نشست معتبر جیمیل؛ همه‌ی شرط‌ها در سرور بررسی می‌شود
  async invite(req) {
    const { session, use } = await req.json(), db = this.state.storage;
    const [sub, secret] = String(session).split('.'), a = await db.get('g:' + sub);
    if (!a || !secret || a.secret !== secret) return new Response('denied', { status: 401 });
    const { invite: c } = await this.cfg();
    while (!a.code) {
      const code = String(1000000 + crypto.getRandomValues(new Uint32Array(1))[0] % 9000000);
      if (!(await db.get('inv:' + code))) { a.code = code; await db.put('inv:' + code, sub); await db.put('g:' + sub, a); }
    }
    const reply = error => Response.json({ error, on: c.on, code: a.code, used: !!a.used, count: a.count || 0, max: c.max, reward: c.reward, inviter: c.inviter });
    if (!use) return reply('');
    if (!c.on) return reply('دعوت دوستان فعلاً غیرفعال است');
    if (a.used) return reply('قبلاً یک کد دعوت ثبت کرده‌ای');
    const owner = await db.get('inv:' + String(use)), o = owner && await db.get('g:' + owner);
    if (!o) return reply('کد دعوت پیدا نشد');
    if (owner === sub) return reply('کد خودت را نمی‌توانی ثبت کنی');
    if (o.used === a.code) return reply('این دوست با کد خودت دعوت شده است');
    if (c.days && !(Date.now() - a.born < c.days * 864e5)) return reply('کد دعوت فقط برای حساب‌های تازه است');
    if ((o.count || 0) >= c.max) return reply('سقف دعوت این کد پر شده است');
    const me = (await db.get('p:' + a.guest)) || { all: 0 }, him = (await db.get('p:' + o.guest)) || { all: 0 };
    if (banned(me) || banned(him)) return reply('حساب مسدود است');
    a.used = String(use); a.usedAt = Date.now(); o.count = (o.count || 0) + 1;
    me.gift = (me.gift || 0) + c.reward; him.gift = (him.gift || 0) + c.inviter;
    await db.put({ ['g:' + sub]: a, ['g:' + owner]: o, ['p:' + a.guest]: me, ['p:' + o.guest]: him });
    return reply('');
  }
  // روزی یک نقطه برای نمودار کل و میانگین سکه
  async snapshot(force) {
    const db = this.state.storage, k = 'st:' + day(Date.now()), d = (await db.get(k)) || { games: 0, active: 0, born: 0 };
    if (d.coins !== undefined && !force) return;
    const all = [...(await db.list({ prefix: 'p:' })).values()].filter(u => u.coins !== undefined);
    d.coins = all.reduce((a, u) => a + u.coins, 0); d.avg = all.length ? Math.round(d.coins / all.length) : 0;
    await db.put(k, d);
  }
  async players(req) {
    if (!this.admin(req)) return new Response('denied', { status: 401 });
    const db = this.state.storage, all = [...(await db.list({ prefix: 'p:' })).entries()];
    await this.online('').json();
    await this.snapshot(true);
    const socks = this.state.getWebSockets().map(s => s.deserializeAttachment()), on = new Set([...this.seen.keys(), ...socks.map(a => a.guest)]);
    const rooms = {}; for (const a of socks) { if (a.bell || a.dead) continue; const k = a.room.split('-')[0]; rooms[k] ||= { play: 0, wait: 0 }; rooms[k][a.peer ? 'play' : 'wait']++; }
    const st = await db.list({ prefix: 'st:' }), days = Array.from({ length: 365 }, (_, i) => st.get('st:' + (day(Date.now()) - 364 + i)) || { games: 0, active: 0, born: 0 });
    const sales = [...(await db.list({ prefix: 'iap:' })).values()].sort((a, b) => b.t - a.t);
    const code = new Map(all.map(([id, u]) => [id.slice(2), u])), cfg = await this.cfg();
    const buys = sales.map(a => ({ sku: a.sku, t: a.t, price: a.price || 0, code: code.get(a.guest)?.code || '', name: code.get(a.guest)?.name || 'ناشناس', title: cfg.store.packs.find(x => x.sku === a.sku)?.title || a.sku }));
    const accts = [...(await db.list({ prefix: 'g:' })).values()], owner = new Map(accts.map(a => [a.code, a]));
    const who = a => (code.get(a?.guest)?.name || a?.email || 'ناشناس') + (code.get(a?.guest)?.code ? ' (' + code.get(a.guest).code + ')' : '');
    const pc = a => code.get(a?.guest)?.code || '';
    const invites = accts.filter(a => a.used).sort((a, b) => b.usedAt - a.usedAt).map(a => ({ who: who(a), by: who(owner.get(a.used)), whoCode: pc(a), byCode: pc(owner.get(a.used)), t: a.usedAt }));
    const mail = new Map([...(await db.list({ prefix: 'g:' })).values()].map(a => ['p:' + a.guest, a.email]));
    return Response.json({ flow: Object.fromEntries(await this.state.storage.list({ prefix: 'fl:', reverse: true, limit: 60 })), claims: await this.claims(), usage: await this.usage(), inbox: (await db.get('inbox')) || [],  invites, buys, online: on.size, rooms, days, news: (await db.get('news')) || { news: [], week: '', month: '' }, cfg: await this.cfg(), log: (await db.get('log')) || [],
      players: all.filter(([, u]) => u.code).map(([id, u]) => ({ items: u.items || [], played: !!u.played, cups: u.cups || 0, cards: u.cards || 0, gm: mail.has(id), email: mail.get(id) || '', name: u.name || '', code: u.code, wins: u.all, week: u.week?.k === weekKey(Date.now()) ? u.week.n : 0, month: u.month?.k === monthKey(Date.now()) ? u.month.n : 0, coins: u.coins ?? null, level: u.level || 0, take: u.take || 0, ban: banned(u), until: u.until || 0, gift: u.gift || 0, note: u.note || '', seen: u.seen || 0, born: u.born || 0, flag: !!u.flag, on: on.has(id.slice(2)) })) });
  }
  async act(req) {
    if (!this.admin(req)) return new Response('denied', { status: 401 });
    const { code, action, value } = await req.json(), db = this.state.storage, now = Date.now();
    const num = Math.min(1e6, Math.max(0, Math.floor(Number(value) || 0)));
    const log = async () => db.put('log', [{ t: now, action, code: code || '', value: String(value?.title ?? (typeof value === 'object' ? '' : value) ?? '').slice(0, 60) }, ...((await db.get('log')) || [])].slice(0, 100));
    if (action === 'export') return Response.json(Object.fromEntries(await db.list()));
    if (action === 'import') {
      let data; try { data = JSON.parse(value); } catch {}
      if (!data || typeof data !== 'object') return new Response('bad', { status: 400 });
      for (const [k, v] of Object.entries(data)) if (/^((p|c|g|gl|st|iap|inv):|cfg$|news$|log$)/.test(k)) await db.put(k, v);
      return Response.json({ ok: true });
    }
    if (action === 'delete') {
      const guest = await db.get('c:' + code);
      if (!guest) return new Response('none', { status: 404 });
      for (const s of this.state.getWebSockets()) if (s.deserializeAttachment().guest === guest) s.close(4003, 'deleted');
      const sub = await db.get('gl:' + guest), a = sub && await db.get('g:' + sub);
      if (a?.code) await db.delete('inv:' + a.code);
      if (sub) await db.delete('g:' + sub);
      for (const k of ['p:' + guest, 'c:' + code, 'gl:' + guest]) await db.delete(k);
      this.seen.delete(guest); this.snap = null;
      await log();
      return Response.json({ ok: true });
    }
    if (action === 'msg') {
      const g = await db.get('c:' + code), u = g && await db.get('p:' + g);
      if (!u) return new Response('none', { status: 404 });
      u.msg = String(value).trim().slice(0, 300); await db.put('p:' + g, u);
      return Response.json({ ok: true });
    }
    if (action === 'limits') {
      const c = await this.cfg(), lim = v => Number(v) < 0 ? -1 : Math.min(1000, Math.floor(Number(v) || 0));
      c.limits = { online: lim(value?.online), robot: lim(value?.robot), bt: lim(value?.bt) };
      await db.put('cfg', c);
    }
    else if (action === 'pay') { const c = await this.cfg(), int = (v, m) => Math.min(m, Math.max(0, Math.floor(Number(v) || 0))); c.pay = { cut: int(value?.cut, 100), fcut: int(value?.fcut, 100), robot: int(value?.robot, 1e5), bt: int(value?.bt, 1e5), cap: int(value?.cap, 1000) }; await db.put('cfg', c); }
    else if (action === 'showCount') { const c = await this.cfg(); c.showCount = !!value; await db.put('cfg', c); }
    else if (action === 'gid') { const c = await this.cfg(); c.gid = String(value).trim().slice(0, 200); await db.put('cfg', c); }
    else if (action === 'shop') {
      const c = await this.cfg(), int = v => Math.min(1e6, Math.max(0, Math.floor(Number(v) || 0)));
      const fees = [...new Set((value?.fees || []).map(int).filter(n => n > 0))];
      if (!fees.length || fees.length > 8) return new Response('bad', { status: 400 });
      c.fees = fees.sort((a, b) => a - b);
      const big = v => Math.min(1e8, Math.max(0, Math.floor(Number(v) || 0)));
      const packs = (value?.packs || []).slice(0, 30).map(x => ({ sku: String(x.sku).trim(), title: String(x.title).slice(0, 40), coins: int(x.coins), price: big(x.price), on: !!x.on }));
      if (packs.some(x => !/^[a-z0-9_.]{1,60}$/i.test(x.sku) || isItem(x.sku) || !x.coins || !x.price) || new Set(packs.map(x => x.sku)).size !== packs.length) return new Response('bad', { status: 400 });
      const items = Object.fromEntries(Object.entries(value?.items || {}).filter(([k]) => isItem(k)).map(([k, v]) => [k, { price: v.price ? big(v.price) : undefined, off: !!v.off }]));
      c.cards = { ...c.cards, items: Object.fromEntries(Object.entries(value?.items || {}).filter(([k, v]) => isItem(k) && int(v.cards)).map(([k, v]) => [k, int(v.cards)])) };
      c.store = { price: big(value?.price) || STORE.price, bonus: int(value?.bonus), rsa: String(value?.rsa || '').replace(/\s/g, '').slice(0, 1000), jwt: String(value?.jwt || '').trim().slice(0, 1000), packs, items };
      await db.put('cfg', c);
    } else if (action === 'invite') {
      const c = await this.cfg(), int = v => Math.min(1e6, Math.max(0, Math.floor(Number(v) || 0)));
      c.invite = { on: !!value?.on, reward: int(value?.reward), inviter: int(value?.inviter), max: int(value?.max), days: int(value?.days) };
      await db.put('cfg', c);
    } else if (['rsave', 'rdel', 'rend'].includes(action)) {
      const c = await this.cfg(), int = v => Math.min(1e6, Math.max(0, Math.floor(Number(v) || 0))), old = c.races.find(x => x.id === code);
      if (action === 'rdel' && old && !old.paid) await this.refund(old);
      if (action === 'rdel') c.races = c.races.filter(x => x.id !== code);
      else if (action === 'rend') { if (old) old.end = now; }
      else {
        const item = { title: String(value?.title || '').slice(0, 80), prizes: (Array.isArray(value?.prizes) ? value.prizes : []).slice(0, 50).map(int), end: now + Math.min(365, Math.max(1, int(value?.days))) * 864e5, minFee: int(value?.minFee), rules: String(value?.rules || '').slice(0, 500), cardPrizes: (Array.isArray(value?.cardPrizes) ? value.cardPrizes : []).slice(0, 50).map(v => Math.min(1000, int(v))) };
        for (const k of ['costCoins', 'costCards', 'minPlayers', 'delayHours', 'regHours']) item[k] = int(value?.[k]);
        item.days = Math.min(365, Math.max(1, int(value?.days)));
        item.wait = !!(item.minPlayers || item.regHours); item.join = item.wait || !!(item.costCoins || item.costCards);
        if (item.regHours) item.regEnd = now + item.regHours * 36e5;
        if (item.wait) item.end = now + 3650 * 864e5;
        if (old && !old.paid) Object.assign(old, { title: item.title, prizes: item.prizes, cardPrizes: item.cardPrizes, rules: item.rules, minFee: item.minFee }); else c.races = [{ id: crypto.randomUUID(), ...item }, ...c.races].slice(0, 20);
      }
      await db.put('cfg', c); await this.settle();
    } else if (action === 'newsedit' || action === 'newsdel') {
      const d = (await db.get('news')) || { news: [] };
      const poll = d.news.find(n => n.t === Number(code))?.poll;
      if (action === 'newsdel' && poll) { await db.put('polls', ((await db.get('polls')) || []).filter(x => x.id !== poll)); await this.wipeVotes(poll); }
      d.news = action === 'newsdel' ? d.news.filter(n => n.t !== Number(code)) : d.news.map(n => n.t === Number(code) ? { ...n, text: String(value).slice(0, 500) } : n);
      await db.put('news', d);
    } else if (['attend', 'chsave', 'chdel', 'tpsave', 'tpdel'].includes(action)) {
      const c = await this.cfg(), int = v => Math.min(1e6, Math.max(0, Math.floor(Number(v) || 0)));
      if (action === 'attend') c.attend = { on: !!value?.on, rewards: Array.from({ length: 7 }, (_, i) => int(value?.rewards?.[i])) };
      else if (action === 'chdel') c.challenges = c.challenges.filter(x => x.id !== code);
      else if (action === 'tpdel') c.templates = c.templates.filter(x => x.id !== code);
      else {
        const list = action === 'chsave' ? c.challenges : c.templates, old = list.find(x => x.id === code);
        const item = { id: old?.id || crypto.randomUUID(), title: String(value?.title || '').slice(0, 80), text: String(value?.text || '').slice(0, 500), kind: value?.kind === 'ch' ? 'ch' : 'news', goal: Math.max(1, int(value?.goal)), reward: int(value?.reward), cards: Math.min(1000, int(value?.cards)), days: Math.min(365, Math.max(1, int(value?.days))), type: value?.type === 'cups' ? 'cups' : 'wins', minFee: int(value?.minFee), cap: int(value?.cap), rules: String(value?.rules || '').slice(0, 500) };
        item.end = now + item.days * 864e5;
        if (old) Object.assign(old, item); else if (list.length < 30) list.push(item);
      }
      await db.put('cfg', c);
    } else if (action === 'cards') {
      const c = await this.cfg(), int = v => Math.min(1e6, Math.max(0, Math.floor(Number(v) || 0)));
      c.cards = { ...c.cards, n: int(value?.n), coins: int(value?.coins) };
      await db.put('cfg', c);
    } else if (action === 'claim') {
      const list = (await db.get('claims')) || [], x = list.find(y => y.id === value?.id);
      if (x) {
        await db.put('claims', list.filter(y => y !== x));
        const u = value.ok && await db.get('p:' + x.guest);
        if (u) { u.gift = (u.gift || 0) + x.coins; u.cardGift = (u.cardGift || 0) + x.cards; await db.put('p:' + x.guest, u); }
      }
    } else if (action === 'links') {
      const c = await this.cfg();
      c.links = {};
      for (const k of ['telegram', 'instagram', 'youtube', 'whatsapp', 'eitaa', 'rubika', 'bale', 'soroush', 'site']) {
        const v = String(value?.[k] || '').trim().slice(0, 200);
        if (v) c.links[k] = v.startsWith('https://') ? v : 'https://' + v.replace(/^http:\/\//, '');
      }
      await db.put('cfg', c);
    } else if (action === 'delmsg') {
      await db.put('inbox', ((await db.get('inbox')) || []).filter(m => m.id !== value));
    } else if (action === 'chatset') {
      const c = await this.cfg(), list = v => String(v || '').split('\n').map(x => x.replace(/[|]/g, ' ').trim().slice(0, 30)).filter(Boolean).slice(0, 30);
      c.chatSet = { emojis: list(value?.emojis), quick: list(value?.quick) };
      await db.put('cfg', c);
    } else if (action === 'talk') {
      const c = await this.cfg(), int = v => Math.min(1e6, Math.max(0, Math.floor(Number(v) || 0)));
      c.talk = { callGame: int(value?.callGame), vpack: Math.max(1, int(value?.vpack)), chatExtra: !!value?.chatExtra, chatPack: Math.max(1, int(value?.chatPack)), chatPrice: int(value?.chatPrice), chatMax: int(value?.chatMax), chat: !!value?.chat, chatDaily: int(value?.chatDaily), chatGame: int(value?.chatGame), calls: !!value?.calls, sec: Math.min(15, Math.max(3, int(value?.sec) || 10)), callDaily: int(value?.callDaily), extra: !!value?.extra, extraMax: int(value?.extraMax), price: int(value?.price) };
      await db.put('cfg', c);
    } else if (action === 'maint' || action === 'words') {
      const c = await this.cfg();
      if (action === 'maint') { c.maint = !!value?.on; const m = Math.min(10080, Number(value?.mins) || 0); c.mUntil = c.maint && m > 0 ? Date.now() + m * 6e4 : 0; c.mMsg = String(value?.msg || '').slice(0, 150); } else c.words = String(value).split(/[,،\n]/).map(w => w.trim().toLowerCase()).filter(Boolean).slice(0, 200);
      await db.put('cfg', c);
    } else if (action === 'top') {
      const f = code === 'month' ? 'month' : 'week', k = f === 'month' ? monthKey(now) : weekKey(now);
      const top = [...(await db.list({ prefix: 'p:' }))].filter(([, u]) => !banned(u) && !u.flag && u[f]?.k === k).sort((a, b) => b[1][f].n - a[1][f].n).slice(0, 3);
      for (const [i, [id, u]] of top.entries()) { u.gift = Math.min(1e6, (u.gift || 0) + Math.floor(num / 2 ** i)); await db.put(id, u); }
    } else if (action === 'restore') {
      // فقط برد و یادداشتِ بازیکنان موجود برمی‌گردد
      let list; try { list = JSON.parse(value); } catch {}
      if (!Array.isArray(list)) return new Response('bad', { status: 400 });
      for (const p of list.slice(0, 5000)) {
        const guest = await db.get('c:' + p?.code), u = guest && await db.get('p:' + guest);
        if (!u) continue;
        u.all = Math.max(0, Math.floor(Number(p.wins) || 0)); u.note = String(p.note || '').slice(0, 300);
        await db.put('p:' + guest, u);
      }
    } else if (action === 'giftall') {
      for (const [id, u] of await db.list({ prefix: 'p:' })) {
        if (banned(u) || (code === 'week' && !(now - u.seen < 6048e5))) continue;
        u.gift = Math.min(1e6, (u.gift || 0) + num); await db.put(id, u);
      }
    } else {
      const guest = await db.get('c:' + code), u = guest && await db.get('p:' + guest);
      if (!u) return new Response('none', { status: 404 });
      if (action === 'gift') u.gift = Math.min(1e6, (u.gift || 0) + num);
      else if (action === 'giftitem') { if (!isItem(String(value))) return new Response('bad', { status: 400 }); u.items = [...new Set([...(u.items || []), String(value)])]; }
      else if (action === 'take') u.take = Math.min(1e6, (u.take || 0) + num);
      else if (action === 'ban') { u.ban = value !== false; u.until = num ? now + num * 36e5 : 0; }
      else if (action === 'wins') { u.all = num; delete u.week; delete u.month; }
      else if (action === 'note') u.note = String(value).slice(0, 300);
      else if (action === 'name') u.name = u.lock = String(value).slice(0, 30);
      else if (action === 'clear') u.flag = false;
      await db.put('p:' + guest, u);
      if (banned(u) || action === 'kick') for (const s of this.state.getWebSockets()) if (s.deserializeAttachment().guest === guest) s.close(4003, 'admin');
    }
    await log();
    return Response.json({ ok: true });
  }
  // حضور + ثبت بازیکن + تحویل هدیه‌ی مدیر
  async beat(guest, name, coins, level, cups, flow) {
    if (flow && await this.state.storage.get('p:' + guest)) {
      const key = 'fl:' + new Date().toISOString().slice(0, 10), day = (await this.state.storage.get(key)) || {};
      for (const part of flow.split(',').slice(0, 20)) {
        const [k, v] = part.split(':'), n = Math.min(1e7, Math.floor(Number(v)));
        if (/^(win|cut|robot|bt|play|refund|buy|bonus|gift|fee|loss|shop|card|event|take)$/.test(k) && n > 0) day[k] = (day[k] || 0) + n;
      }
      await this.state.storage.put(key, day);
    }
    let msg = '';
    let gift = 0, cardGift = 0, items = [];
    if (/^[0-9a-f-]{36}$/.test(guest)) {
      const db = this.state.storage;
      let u = await db.get('p:' + guest);
      if (name && (!u || !u.code || u.name !== name.slice(0, 30))) { await this.me(guest, name); u = await db.get('p:' + guest); }
      if (u) {
        let changed = false;
        items = u.items || [];
        const now = Date.now(), old = u.seen || 0, first = day(old) !== day(now);
        if (first) { await this.stat('active'); await this.snapshot(false); }
        let claimed = false;
        const today = day(now);
        if (u.claim !== today && !banned(u)) {
          const { attend } = await this.cfg();
          if (attend.on) {
            u.streak = u.claim === today - 1 ? (u.streak || 0) + 1 : 1;
            u.claim = today; claimed = true;
            u.gift = (u.gift || 0) + attend.rewards[(u.streak - 1) % 7];
          }
        }
        if (u.gift) { gift = u.gift; u.gift = 0; }
        if (u.msg) { msg = u.msg; delete u.msg; }
        // نسخه‌ی جدید بازی سکه و سطح را گزارش می‌دهد؛ کسر سکه فقط برای همین نسخه
        if (coins !== null) {
          const n = Math.max(0, Math.floor(Number(coins) || 0));
          if (u.take) { gift -= u.take; u.take = 0; changed = true; }
          const k = Math.min(1e7, Math.max(0, Math.floor(Number(cups) || 0)));
          if (cups != null && k < (u.cups || 0)) { u.cups = k; changed = true; }
          if (u.coins !== n) { u.coins = n; u.level = Math.floor(Number(level) || 1); changed = true; }
        }
        if (changed || claimed || gift || msg || first || now - old > 600000) { u.seen = now; await db.put('p:' + guest, u); }
      }
    }
    const { count } = await this.online(guest).json();
    const { fees, gid = '', store } = await this.cfg(), { jwt, ...pub } = store;
    const showCount = (await this.cfg()).showCount !== false;
    return Response.json({ count: showCount ? count : 0, showCount, talk: 1, limits: (await this.cfg()).limits, rules: { ...(await this.cfg()).talk, ...(await this.cfg()).chatSet }, words: (await this.cfg()).words, msg, gift, cardGift, cards: (await this.cfg()).cards || {}, items, fees, gid, store: { ...pub, dyn: !!jwt }, pay: (await this.cfg()).pay });
  }
  async gmail(guest) { return [...(await this.state.storage.list({ prefix: 'g:' })).values()].some(a => a.guest === guest); }
  view(x, mine) {
    const ended = !!x.end && x.end <= Date.now(), voted = mine !== undefined;
    const open = x.results === 'always' || (x.results === 'voted' && (voted || ended)) || (x.results === 'ended' && ended);
    return { id: x.id, q: x.q, desc: x.desc, type: x.type, opts: x.opts, min: x.min, max: x.max, end: x.end, ended, voted, mine: mine ?? '', gmail: x.gmail, n: x.n, results: open, counts: open ? x.counts : [], avg: open && x.n ? x.sum / x.n : 0 };
  }
  async polls(guest) {
    const out = [];
    for (const x of (await this.state.storage.get('polls')) || []) if (x.active !== false) out.push(this.view(x, await this.state.storage.get('v:' + x.id + ':' + guest)));
    return out;
  }
  async vote(q) {
    const db = this.state.storage, guest = q.get('guest') || '', all = (await db.get('polls')) || [], x = all.find(p => p.id === q.get('id'));
    const no = why => Response.json({ error: why });
    if (!x || x.active === false || !(await db.get('p:' + guest))) return no('این نظرسنجی در دسترس نیست');
    if (x.end && x.end <= Date.now()) return no('مهلت رأی‌گیری تمام شده');
    if (x.gmail && !(await this.gmail(guest))) return no('برای رأی دادن باید با جیمیل وارد شوید');
    const k = 'v:' + x.id + ':' + guest;
    // هر کاربر فقط یک بار
    if ((await db.get(k)) !== undefined) return no('قبلاً رأی داده‌اید');
    let a = String(q.get('a') || '').trim().slice(0, 300);
    if (x.type === 'text') { if (!a) return no('متنی ننوشته‌اید'); x.texts = [a, ...x.texts].slice(0, 200); }
    else if (x.type === 'number') {
      const v = Number(a);
      if (!a || !Number.isInteger(v) || v < x.min || v > x.max) return no('عدد نامعتبر');
      x.sum += v;
    } else {
      const pick = [...new Set(a.split(',').map(Number))].filter(i => Number.isInteger(i) && i >= 0 && i < x.opts.length);
      if (x.type === 'multi' ? pick.length < x.min || pick.length > x.max : pick.length !== 1) return no('تعداد انتخاب درست نیست');
      for (const i of pick) { x.counts[i]++; if (x.type === 'stars') x.sum += i + 1; }
      a = pick.join(',');
    }
    x.n++;
    await db.put('polls', all); await db.put(k, a);
    return Response.json({ poll: this.view(x, a) });
  }
  async wipeVotes(id) { for (const k of (await this.state.storage.list({ prefix: 'v:' + id + ':' })).keys()) await this.state.storage.delete(k); }
  // ساخت یا ویرایش؛ نوع نظرسنجی بعد از ساخت عوض نمی‌شود
  shape(v, old) {
    const types = ['single', 'multi', 'yesno', 'stars', 'emoji', 'text', 'number'], type = old?.type || (types.includes(v.type) ? v.type : 'single');
    const int = (s, d, lo, hi) => Math.min(hi, Math.max(lo, Number.isFinite(parseInt(s)) ? parseInt(s) : d));
    const q = String(v.q || '').trim().slice(0, 200);
    let opts = [...new Set((v.opts || []).map(s => String(s).trim().slice(0, 60)).filter(Boolean))].slice(0, 12), min = 1, max = 1;
    if (type === 'yesno') opts = ['👍 بله', '👎 خیر'];
    if (type === 'emoji') opts = ['😍', '🙂', '😐', '🙁'];
    if (type === 'stars') { max = old ? old.max : int(v.max, 5, 3, 10); opts = Array.from({ length: max }, (_, i) => (i + 1) + ' ★'); }
    if (type === 'number') { opts = []; min = old ? old.min : int(v.min, 0, -1000, 1000); max = old ? old.max : int(v.max, 10, min + 1, min + 1000); }
    if (type === 'text') opts = [];
    if (type === 'multi') { max = int(v.max, opts.length, 1, opts.length || 1); min = int(v.min, 1, 1, max); }
    if (!q || (['single', 'multi'].includes(type) && opts.length < 2)) return null;
    const hours = Number(v.hours);
    return { type, q, desc: String(v.desc || '').trim().slice(0, 300), opts, min, max, gmail: !!v.gmail, results: ['voted', 'always', 'ended', 'never'].includes(v.results) ? v.results : 'voted',
      end: v.hours === '' || v.hours == null ? old?.end || 0 : hours > 0 ? Date.now() + Math.min(8760, hours) * 36e5 : 0 };
  }
  async adminPoll(req) {
    if (!this.admin(req)) return new Response('denied', { status: 401 });
    const db = this.state.storage;
    let all = (await db.get('polls')) || [];
    if (req.method === 'POST') {
      const v = await req.json(), x = all.find(y => y.id === v.id);
      const d = (await db.get('news')) || { news: [], week: '', month: '' };
      if (v.action === 'del') { all = all.filter(y => y !== x); d.news = d.news.filter(n => n.poll !== v.id); await this.wipeVotes(v.id); }
      else if (v.action === 'reset' && x) { x.counts = x.opts.map(() => 0); x.texts = []; x.n = x.sum = 0; await this.wipeVotes(x.id); }
      else if (v.action === 'active' && x) x.active = x.active === false;
      else if (v.action === 'close' && x) x.end = x.end && x.end <= Date.now() ? 0 : Date.now();
      else if (v.action === 'save') {
        const s = this.shape(v, x);
        if (!s) return new Response('bad', { status: 400 });
        if (x) {
          s.counts = s.opts.map(o => x.counts[x.opts.indexOf(o)] || 0);
          Object.assign(x, s);
          for (const n of d.news) if (n.poll === x.id) n.text = '📊 نظرسنجی: ' + s.q;
        } else {
          const id = crypto.randomUUID().slice(0, 8);
          all = [{ id, ...s, counts: s.opts.map(() => 0), texts: [], n: 0, sum: 0, active: true }, ...all].slice(0, 10);
          if (v.announce) d.news = [{ t: Date.now(), poll: id, text: '📊 نظرسنجی تازه: ' + s.q }, ...d.news].slice(0, 20);
        }
      }
      await db.put('news', d); await db.put('polls', all);
    }
    return Response.json({ polls: all });
  }
  async post(req) {
    if (!this.admin(req)) return new Response('denied', { status: 401 });
    const { type, text, delay } = await req.json(), v = String(text || '').slice(0, 500);
    const d = (await this.state.storage.get('news')) || { news: [], week: '', month: '' };
    if (type === 'week' || type === 'month') d[type] = v;
    else d.news = v ? [{ t: Date.now() + Math.min(720, Math.max(0, Number(delay) || 0)) * 36e5, text: v }, ...d.news].slice(0, 20) : [];
    await this.state.storage.put('news', d);
    return Response.json({ ok: true });
  }
  async clean(name) {
    name = String(name).replace(/[\u0000-\u001f\u202a-\u202e\u2066-\u2069|]/g, '');
    const n = name.toLowerCase();
    return (await this.cfg()).words.some(w => n.includes(w)) ? 'بازیکن' : String(name).slice(0, 30);
  }
  async win(sub, name, cups, fee = 0, opp = '') {
    const now = Date.now(), u = (await this.state.storage.get('p:' + sub)) || { all: 0 };
    u.name = u.lock || await this.clean(name); u.all++;
    u.log = [...(u.log || []), { t: now, o: opp, f: fee }].slice(-100);
    const h = Math.floor(now / 36e5); u.hour = { k: h, n: u.hour?.k === h ? u.hour.n + 1 : 1 };
    if (u.hour.n > 12) u.flag = true;
    await this.stat('games');
    const ev = {};
    for (const r of (await this.cfg()).races) if (!r.paid && now < r.end && cups > 0 && fee >= (r.minFee || 0) && !r.wait && now >= (r.start || 0) && (!r.join || r.joined?.includes(sub))) { ev[r.id] = (u.ev?.[r.id] || 0) + cups; u.evt = { ...u.evt, [r.id]: now }; }
    u.ev = { ...u.ev, ...ev };
    const done = {};
    for (const c of (await this.cfg()).challenges) {
      if (now > c.end) continue;
      const have = u.ch?.[c.id] || 0, t = u.cd?.[c.id], today = t?.d === day(now) ? t.n : 0;
      done[c.id] = have;
      if (fee < (c.minFee || 0) || (c.cap && today >= c.cap)) continue;
      u.cd = { ...u.cd, [c.id]: { d: day(now), n: today + 1 } };
      done[c.id] = have + (c.type === 'cups' ? cups : 1);
      if (have < c.goal && done[c.id] >= c.goal) await this.claim(sub, '🏆 چالش ' + c.title, c.reward, c.cards);
    }
    u.ch = done;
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
    // بازی کوتاه‌تر از ۲۰ ثانیه ثبت نمی‌شود (جلوگیری از ساختن برد)
    if (!(Date.now() - a.t >= 20000)) return;
    const win = claim === '1' ? a : b;
    if (win.room.split('-')[1]) return; // بازی دوستانه: بدون جام و امتیاز
    await this.award(win.guest, (claim === '1' ? b : a).guest, Math.floor(Number(win.room.split('-')[0]) / 10), Math.floor(Number((win.guest === a.guest ? b : a).room.split('-')[0]) / 10));
    await this.win(win.guest, win.name || 'بازیکن', Math.floor(Number(win.room.split('-')[0]) / 10), Number(win.room.split('-')[0]), (win.guest === a.guest ? b : a).guest);
  }
  async award(winner, loser, n, ln = n) {
    const db = this.state.storage, w = await db.get('p:' + winner), l = await db.get('p:' + loser);
    if (w) { w.played = true; w.cups = Math.min(1e7, (w.cups || 0) + n); await db.put('p:' + winner, w); }
    if (l) { const c = l.cups || 0; l.played = true; l.cups = Math.max(0, c - Math.floor(c >= 500 ? ln / 2 : c >= 400 ? ln / 4 : 0)); await db.put('p:' + loser, l); }
  }
  async me(guest, name) {
    if (!/^[0-9a-f-]{36}$/.test(guest)) return new Response('Bad request', { status: 400 });
    const db = this.state.storage, u = (await db.get('p:' + guest)) || { all: 0 };
    if (!u.born && !u.code) { u.born = Date.now(); await this.stat('born'); }
    while (!u.code) {
      const c = String(100000 + crypto.getRandomValues(new Uint32Array(1))[0] % 900000);
      if (!(await db.get('c:' + c))) { u.code = c; await db.put('c:' + c, guest); }
    }
    u.name = u.lock || await this.clean(name || u.name || 'بازیکن');
    await db.put('p:' + guest, u);
    return Response.json({ code: u.code });
  }
  async friend(guest, op, code, fee) {
    const db = this.state.storage, me = await db.get('p:' + guest);
    if (!me?.code || banned(me)) return new Response('denied', { status: 403 });
    const get = async c => { const g = await db.get('c:' + c); return g ? [g, await db.get('p:' + g)] : []; };
    let note = '';
    const hour = Date.now() - 3600000, today = new Date().toISOString().slice(0, 10);
    const fresh = () => { me.req = (me.req || []).filter(c => me.reqAt?.[c] > hour); };
    fresh();
    let ask = null;
    if (op === 'poll' && me.req.length) { const [, who] = await get(me.req[0]); if (who) ask = { code: me.req[0], name: who.name }; }
    if (op === 'invite' || op === 'poll' || op === 'yes' || op === 'no' || op === 'cancel') return this.duel(guest, me, op, code, fee, get, ask);
    if (op !== 'list') {
      const [id, u] = await get(code);
      if (!u || id === guest) return new Response('none', { status: 404 });
      const add = (a, c) => [...new Set([...(a || []), c])].slice(-200), del = (a, c) => (a || []).filter(x => x !== c);
      const join = () => { me.fr = add(me.fr, code); u.fr = add(u.fr, me.code); me.req = del(me.req, code); u.req = del(u.req, me.code); };
      if (op === 'add') {
        if (me.fr?.includes(code)) note = 'already';
        else if (me.req?.includes(code)) { join(); note = 'friends'; }
        else if (me.asked?.[code] === today) note = 'daily';
        else { u.req = add(u.req, me.code); u.reqAt = { ...u.reqAt, [me.code]: Date.now() }; me.asked = { ...me.asked, [code]: today }; note = 'sent'; this.ring(id); }
      } else if (op === 'accept' && me.req?.includes(code)) join();
      else if (op === 'reject') me.req = del(me.req, code);
      else if (op === 'remove') { me.fr = del(me.fr, code); u.fr = del(u.fr, me.code); }
      await db.put('p:' + id, u); await db.put('p:' + guest, me);
    }
    const names = async list => { const out = []; for (const c of list || []) { const [, u] = await get(c); if (u) out.push({ code: c, name: u.name }); } return out; };
    return Response.json({ note, friends: await names(me.fr), requests: await names(me.req) });
  }
  async usage() {
    const all = await this.state.storage.list({ limit: 5000 });
    let bytes = 0;
    for (const [k, v] of all) bytes += new TextEncoder().encode(k + JSON.stringify(v)).length;
    return { hits: this.reqs?.n || 0, keys: all.size, kb: Math.round(bytes / 1024) };
  }
  // درخواست بازی بین دوستان: ۵ دقیقه اعتبار؛ بعد از هر رد، فاصله‌ی درخواست بعدی بیشتر می‌شود
  async duel(guest, me, op, code, fee, get, ask) {
    const db = this.state.storage, now = Date.now();
    this.duels ||= new Map(); this.alive ||= new Map();
    for (const [k, d] of this.duels) if (d.end < now) this.duels.delete(k);
    this.alive.set(guest, now);
    const left = d => Math.max(0, Math.round((d.end - now) / 1000));
    if (op === 'invite') {
      const [id] = await get(code);
      if (!id || !me.fr?.includes(code) || !(await this.cfg()).fees.includes(fee)) return Response.json({ note: 'no' });
      const cool = await db.get('cd:' + guest + ':' + id);
      if (cool?.until > now) return Response.json({ note: 'wait', left: Math.round((cool.until - now) / 1000) });
      const busy = !this.state.getWebSockets('b:' + id).length || [...this.duels].some(([k, d]) => k === id || d.from === id);
      if (busy) return Response.json({ note: 'busy' });
      const [, him] = await get(code);
      this.duels.set(id, { from: guest, name: me.name, to: him.name, fee, room: String(100000 + Math.floor(Math.random() * 900000)), end: now + 300000, state: 'wait' });
      this.ring(id);
      return Response.json({ note: 'sent' });
    }
    if (op === 'cancel') { for (const [k, d] of this.duels) if (d.from === guest) { this.duels.delete(k); this.ring(k); } return Response.json({ note: 'ok' }); }
    if (op === 'yes' || op === 'no') {
      const d = this.duels.get(guest);
      if (!d || d.state !== 'wait') return Response.json({ note: 'gone' });
      d.state = op; d.end = now + 60000; this.ring(d.from);
      const key = 'cd:' + d.from + ':' + guest;
      if (op === 'yes') await db.delete(key);
      else { const n = ((await db.get(key))?.n || 0) + 1; await db.put(key, { n, until: now + Math.min(30, 2 + (n - 1) * 3) * 60000 }); }
      return Response.json({ note: 'ok', room: d.room });
    }
    const mine = this.duels.get(guest);
    let out = null;
    for (const [k, d] of this.duels) if (d.from === guest) {
      out = { state: d.state, name: d.to, fee: d.fee, room: d.room, left: left(d) };
      if (d.state !== 'wait') this.duels.delete(k);
    }
    return Response.json({ in: mine?.state === 'wait' ? { name: mine.name, fee: mine.fee } : null, out, req: ask });
  }
  async contact(req) {
    const db = this.state.storage;
    if (req.method !== 'POST') return Response.json({ links: (await this.cfg()).links || {} });
    const body = await req.json().catch(() => ({}));
    const [sub, secret] = String(body.session || '').split('.'), a = await db.get('g:' + sub);
    if (!a || !secret || a.secret !== secret) return new Response('login', { status: 401 });
    const text = String(body.text || '').trim().slice(0, 500), today = new Date().toISOString().slice(0, 10);
    if (!text) return new Response('empty', { status: 400 });
    if (a.msgDay === today) return new Response('daily', { status: 429 });
    a.msgDay = today;
    await db.put('g:' + sub, a);
    const p = await db.get('p:' + a.guest), inbox = (await db.get('inbox')) || [];
    inbox.unshift({ id: crypto.randomUUID(), t: Date.now(), email: a.email, code: p?.code || '', name: p?.name || '', text });
    await db.put('inbox', inbox.slice(0, 200));
    return Response.json({ ok: true });
  }
  async claim(guest, title, coins, cards) {
    const list = (await this.state.storage.get('claims')) || [];
    list.push({ id: crypto.randomUUID(), t: Date.now(), guest, title, coins: coins || 0, cards: cards || 0 });
    await this.state.storage.put('claims', list.slice(-300));
  }
  // برندگان در انتظار تأیید همراه بررسی بردهای اخیرشان
  async claims() {
    const db = this.state.storage, out = [];
    for (const x of (await db.get('claims')) || []) {
      const u = (await db.get('p:' + x.guest)) || {}, log = u.log || [], per = {};
      for (const g of log) per[g.o] = (per[g.o] || 0) + 1;
      const same = Math.max(0, ...Object.values(per)), fast = log.filter((g, i) => i && g.t - log[i - 1].t < 90000).length;
      const bad = !!u.flag || fast > 2 || (log.length >= 6 && same > log.length / 2);
      out.push({ id: x.id, t: x.t, title: x.title, coins: x.coins, cards: x.cards, name: u.name || '', code: u.code || '', bad,
        report: 'برد بررسی‌شده: ' + log.length + ' • حریف متفاوت: ' + Object.keys(per).length + ' • بیشترین برد از یک حریف: ' + same + ' • برد با فاصله‌ی کمتر از ۹۰ ثانیه: ' + fast + (u.flag ? ' • نشان مشکوک دارد' : '') });
    }
    return out;
  }
  // موجودی کارت طلایی روی سرور نگه داشته می‌شود
  async card(q) {
    const db = this.state.storage, guest = q.get('guest') || '', u = await db.get('p:' + guest);
    if (!u || banned(u)) return new Response('denied', { status: 403 });
    const cfg = (await this.cfg()).cards || {}, op = q.get('op');
    // بار اول کارت‌هایی که قبلاً روی گوشی بوده منتقل می‌شود
    u.cards = (u.cards ?? Math.min(100, Math.max(0, Math.floor(Number(q.get('have')) || 0)))) + (u.cardGift || 0);
    u.cardGift = 0;
    let ok = true;
    if (op === 'buy') { ok = cfg.n > 0 && cfg.coins > 0; if (ok) u.cards += cfg.n; }
    else if (op === 'use') {
      const item = q.get('item') || '', need = cfg.items?.[item];
      ok = !!need && u.cards >= need && !u.items?.includes(item);
      if (ok) { u.cards -= need; u.items = [...(u.items || []), item]; }
    }
    await db.put('p:' + guest, u);
    return Response.json({ ok, cards: u.cards });
  }
  async find(code) {
    const guest = await this.state.storage.get('c:' + code), u = guest && await this.state.storage.get('p:' + guest);
    return u ? Response.json({ code, name: u.name, wins: u.all }) : new Response('none', { status: 404 });
  }
  // حاضر = در ۱۵۰ ثانیه‌ی اخیر خبر داده، یا الان در بازی/صف است
  online(guest) {
    const now = Date.now();
    if (/^[0-9a-f-]{36}$/.test(guest)) this.seen.set(guest, now);
    for (const [g, t] of this.seen) if (now - t > 700000) this.seen.delete(g);
    const all = new Set(this.seen.keys());
    for (const s of this.state.getWebSockets()) if (s.readyState === 1) all.add(s.deserializeAttachment().guest);
    return Response.json({ count: all.size });
  }
  async fetch(req) {
    const day_ = new Date().toISOString().slice(0, 10);
    if (this.reqs?.d !== day_) this.reqs = (await this.state.storage.get('hits:' + day_)) || { d: day_, n: 0 };
    if (++this.reqs.n % 25 === 0) await this.state.storage.put('hits:' + day_, this.reqs);
    const url = new URL(req.url), ip = req.headers.get('CF-Connecting-IP') || '?', now = Date.now();
    const guarded = url.pathname.startsWith('/admin/');
    this.fails ||= new Map();
    const bad = (this.fails.get(ip) || []).filter(t => now - t < 900000);
    if (guarded && bad.length >= 10) return new Response('Too many', { status: 429 });
    if (!guarded && Number(req.headers.get('Content-Length') || 0) > 100000) return new Response('Too large', { status: 413 });
    try {
      const res = await this.route(req);
      if (guarded && res.status === 401) { if (this.fails.size > 5000) this.fails.clear(); this.fails.set(ip, [...bad, now]); }
      return res;
    } catch (e) { console.error(e); return new Response('Bad request', { status: 400 }); }
  }
  async route(req) {
    const url = new URL(req.url), now = Date.now();
    const ip = req.headers.get('CF-Connecting-IP') || '?';
    if (url.pathname === '/admin') return new Response(PAGE, { headers: { 'content-type': 'text/html; charset=utf-8', 'x-frame-options': 'DENY', 'x-content-type-options': 'nosniff', 'referrer-policy': 'no-referrer', 'content-security-policy': "default-src 'self'; script-src 'unsafe-inline'; style-src 'unsafe-inline'; img-src 'self' data: blob:; frame-ancestors 'none'; base-uri 'none'", 'cache-control': 'no-store' } });
    if (!this.limit(ip, now)) return new Response('Too many', { status: 429 });
    await this.settle();
    if (url.pathname === '/account' && req.method === 'POST') return this.account(req);
    if (url.pathname === '/iap' && req.method === 'POST') return this.iap(req);
    if (url.pathname === '/price') return this.price(url.searchParams.get('sku') || '');
    if (url.pathname === '/invite' && req.method === 'POST') return this.invite(req);
    if (url.pathname === '/board') return this.board(url.searchParams.get('guest'));
    if (url.pathname === '/online') return this.beat(url.searchParams.get('guest') || '', url.searchParams.get('name') || '', url.searchParams.get('coins'), url.searchParams.get('level'), url.searchParams.get('cups'), url.searchParams.get('flow'));
    if (url.pathname === '/me') return this.me(url.searchParams.get('guest') || '', url.searchParams.get('name'));
    if (url.pathname === '/friend') return this.friend(url.searchParams.get('guest') || '', url.searchParams.get('op'), url.searchParams.get('code') || '', Number(url.searchParams.get('fee')) || 0);
    if (url.pathname === '/contact') return this.contact(req);
    if (url.pathname === '/card') return this.card(url.searchParams);
    if (url.pathname === '/join') return this.join(url.searchParams);
    if (url.pathname === '/find') return this.find(url.searchParams.get('code'));
    if (url.pathname === '/news') return this.news(url.searchParams.get('guest') || '');
    if (url.pathname === '/status') { const c = await this.cfg(); return Response.json({ maint: c.maint, left: c.mUntil ? Math.max(0, c.mUntil - Date.now()) : 0, msg: c.mMsg || '' }); }
    if (url.pathname === '/vote') return this.vote(url.searchParams);
    if (url.pathname === '/admin/poll') return this.adminPoll(req);
    if (url.pathname === '/admin/post' && req.method === 'POST') return this.post(req);
    if (url.pathname === '/admin/players') return this.players(req);
    if (url.pathname === '/admin/act' && req.method === 'POST') return this.act(req);
    if (url.pathname === '/bell') return this.bell(url.searchParams.get('guest') || '');
    const guest = url.searchParams.get('guest') || '', room = url.searchParams.get('room') || '';
    if (!/^[0-9a-f-]{36}$/.test(guest) || !/^\d{1,7}(-\d{1,6})?$/.test(room) || !(await this.cfg()).fees.includes(Number(room.split('-')[0])))
      return new Response('Bad request', { status: 400 });
    if ((await this.cfg()).maint) return new Response('maintenance', { status: 503 });
    if (banned(await this.state.storage.get('p:' + guest))) return new Response('banned', { status: 403 });
    const v2 = url.searchParams.get('v') === '2';
    if (url.searchParams.get('resume') === '1') return this.resume(guest, room);
    // هر بازیکن فقط یک اتصال دارد
    const held = this.lost.get(guest);
    if (held) { this.forget(guest); this.end(held.a); }
    for (const w of this.state.getWebSockets()) { const x = w.deserializeAttachment(); if (!x.bell && !x.dead && x.guest === guest) { w.serializeAttachment({ ...x, dead: true }); this.end(x); w.close(4001, 'replaced'); } }
    const [client, ws] = Object.values(new WebSocketPair());
    const other = this.state.getWebSockets().find(w => {
      const a = w.deserializeAttachment();
      return w.readyState === 1 && !a.bell && !a.dead && !a.opp && !a.peer && a.room.split('-')[1] === room.split('-')[1] && a.guest !== guest;
    });
    const id = crypto.randomUUID(), a = { id, guest, room, peer: null, t: Date.now(), v2 };
    this.state.acceptWebSocket(ws, [id]);
    if (other) {
      const o = other.deserializeAttachment();
      o.peer = id; a.peer = o.id; o.t = a.t; o.opp = guest; a.opp = o.guest;
      // اتصال دوباره فقط وقتی هر دو طرف نسخه‌ی جدید دارند
      o.re = a.re = !!(o.v2 && v2); other.serializeAttachment(o);
    }
    ws.serializeAttachment(a);
    if (other) { const re = a.re ? '|R' : ''; other.send('MATCHED|0' + re); ws.send('MATCHED|1' + re); }
    return new Response(null, { status: 101, webSocket: client });
  }
  // زنگ: اتصال بی‌کار؛ گوشی فقط وقتی خبری هست از سرور سؤال می‌کند
  async bell(guest) {
    const u = await this.state.storage.get('p:' + guest);
    if (!u || banned(u)) return new Response('denied', { status: 403 });
    for (const w of this.state.getWebSockets('b:' + guest)) w.close(4001, 'replaced');
    const [client, ws] = Object.values(new WebSocketPair());
    this.state.acceptWebSocket(ws, ['b:' + guest]);
    ws.serializeAttachment({ bell: true, guest });
    if (this.duels?.has(guest) || u.req?.length) ws.send('RING');
    return new Response(null, { status: 101, webSocket: client });
  }
  ring(id) { for (const w of this.state.getWebSockets('b:' + id)) try { w.send('RING'); } catch {} }
  // بازیکنی که اینترنتش قطع شده تا ۳۰ ثانیه جایش محفوظ است
  socketOf(guest) { return this.state.getWebSockets().find(w => { const x = w.deserializeAttachment(); return !x.bell && !x.dead && x.guest === guest && w.readyState === 1; }); }
  forget(guest) { clearTimeout(this.lost.get(guest)?.timer); this.lost.delete(guest); }
  // پایان قطعی: حریف هم از بازی بیرون می‌آید
  end(a) {
    if (!a.opp) return;
    this.forget(a.opp);
    const o = this.socketOf(a.opp);
    if (o && o.deserializeAttachment().opp === a.guest) try { o.close(4000, 'left'); } catch {}
  }
  async resume(guest, room) {
    await this.stat('retry');
    const old = this.socketOf(guest), a = this.lost.get(guest)?.a || old?.deserializeAttachment();
    const other = a?.opp && this.socketOf(a.opp), mate = other?.deserializeAttachment();
    if (!a?.re || a.room !== room || !((mate && mate.opp === guest) || this.lost.has(a.opp))) return new Response('gone', { status: 410 });
    if (old) { old.serializeAttachment({ ...old.deserializeAttachment(), dead: true }); try { old.close(4001, 'replaced'); } catch {} }
    this.forget(guest);
    const [client, ws] = Object.values(new WebSocketPair());
    const id = crypto.randomUUID(), next = { ...a, id, peer: null, dead: false };
    this.state.acceptWebSocket(ws, [id]);
    if (mate) { next.peer = mate.id; mate.peer = id; other.serializeAttachment(mate); }
    ws.serializeAttachment(next);
    ws.send('RESUMED');
    if (mate) other.send('PEER|1'); else ws.send('PEER|0');
    await this.stat('rejoin');
    return new Response(null, { status: 101, webSocket: client });
  }
  peer(ws) { const id = ws.deserializeAttachment().peer; return id ? this.state.getWebSockets(id)[0] : null; }
  webSocketMessage(ws, msg) {
    if (ws.deserializeAttachment().bell) return;
    if (msg === 'RESULT|0' || msg === 'RESULT|1') return this.result(ws, msg.slice(7));
    const sec = Math.floor(Date.now() / 1000);
    let r = this.rate.get(ws);
    if (!r || r.sec !== sec) this.rate.set(ws, r = { sec, n: 0 });
    // سیل پیام، پیام بزرگ یا نوع ناشناخته: قطع اتصال
    if (++r.n > 60 || typeof msg !== 'string' || msg.length > 8000 || /^(AIM|AIMS|SHOT|PLACE|STATE|SEQ)\|.*(NaN|Infinity)/.test(msg) || !TYPES.has(msg.split('|', 1)[0]))
      return ws.close(1008, 'bad');
    if (msg.startsWith('NAME|')) {
      const a = ws.deserializeAttachment();
      a.name = msg.split('|')[1].slice(0, 30); ws.serializeAttachment(a);
    }
    const o = this.peer(ws);
    if (!o || o.readyState !== 1) return;
    const chat = msg.startsWith('MSG|') || msg.startsWith('CHAT|');
    if (!chat && msg !== 'VOICE|REQ') return o.send(msg);
    // قانون‌های پنل: خاموش بودن تماس و چت، سقف پیام هر بازی و کلمات ممنوع
    return this.cfg().then(c => {
      if (o.readyState !== 1) return;
      if (!chat) return c.talk.calls ? o.send(msg) : ws.send('VOICE|END');
      const a = ws.deserializeAttachment();
      a.chats = (a.chats || 0) + 1; ws.serializeAttachment(a);
      if (!c.talk.chat || (c.talk.chatGame && a.chats > c.talk.chatGame)) return;
      o.send(msg.startsWith('CHAT|') ? msg : 'MSG|' + clean(msg.slice(4, 64), c.words));
    });
  }
  webSocketClose(ws, code) { return this.drop(ws, code); }
  webSocketError(ws) { return this.drop(ws, 1006); }
  async drop(ws, code) {
    const a = ws.deserializeAttachment();
    try { ws.close(1000); } catch {}
    if (a.bell || a.dead) return;
    ws.serializeAttachment({ ...a, dead: true });
    // کد ۱۰۰۰ یعنی خودش خارج شده؛ کدهای ۴۰۰۰ به بعد یعنی سرور بسته است
    if (!a.re || code === 1000 || code === 1008 || code >= 4000 || a.claim !== undefined) return this.end(a);
    this.forget(a.guest);
    this.lost.set(a.guest, { a, timer: setTimeout(() => { this.lost.delete(a.guest); this.end(a); this.stat('gone'); }, 30000) });
    const o = this.socketOf(a.opp);
    if (o) o.send('PEER|0');
    await this.stat('drop');
  }
}
