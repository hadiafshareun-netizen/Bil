export default `<!doctype html><html lang=fa dir=rtl><meta charset=utf-8><meta name=viewport content="width=device-width,initial-scale=1"><style>
:root{--g:#ffd166;--line:#ffffff1c}*{-webkit-tap-highlight-color:transparent}
body{margin:0;padding:14px 14px 96px;font-family:system-ui,sans-serif;color:#eef1ff;background:radial-gradient(600px 400px at 100% 0,#4b2fb966,transparent),radial-gradient(500px 400px at 0 40%,#0e8f7a44,transparent),#080c22 fixed;min-height:100vh}
h3{margin:0 0 12px;padding:18px;border-radius:24px;font-size:20px;background:linear-gradient(120deg,#3d5bff,#7b3ff2 60%,#c2408f);box-shadow:0 10px 30px #5a3bff55}
section{animation:in .25s ease}@keyframes in{from{opacity:0;transform:translateY(8px)}}
.c{background:linear-gradient(160deg,#ffffff14,#ffffff08);border:1px solid var(--line);border-radius:20px;padding:14px;margin:10px 0;box-shadow:0 6px 18px #0004}
.g{display:grid;grid-template-columns:1fr 1fr 1fr;gap:8px}.g .c{margin:0;text-align:center;font-size:12px;padding:12px 4px}.g b{display:block;font-size:26px;color:var(--g)}
button{border:0;border-radius:14px;padding:11px 14px;margin:3px;color:#fff;font:inherit;font-size:14px;background:linear-gradient(135deg,#4f8cff,#5a3bff);transition:transform .1s}button:active{transform:scale(.94)}
.no{background:linear-gradient(135deg,#ff6b81,#b5173a)}.ok{background:linear-gradient(135deg,#2ee59d,#08795a)}
input,textarea,select{box-sizing:border-box;width:100%;padding:13px;margin:5px 0;border-radius:14px;border:1px solid var(--line);background:#121a44;color:#fff;font:inherit}
input:focus,textarea:focus,select:focus{outline:2px solid #6d7dff}
nav{position:fixed;bottom:10px;left:10px;right:10px;display:flex;gap:4px;background:#141b45ee;border:1px solid var(--line);border-radius:22px;padding:6px;box-shadow:0 8px 30px #000a}
nav button{flex:1;margin:0;background:none;font-size:12px;opacity:.6}nav button.on{opacity:1;background:linear-gradient(135deg,#4f8cff,#7b3ff2)}
.bars{display:flex;align-items:flex-end;height:80px;gap:4px;direction:ltr;margin:10px 0 4px}.bars i{flex:1;background:linear-gradient(#5ee7ff,#5a3bff);border-radius:6px 6px 2px 2px;min-height:2px}
summary{display:flex;align-items:center;gap:10px;list-style:none;font-weight:bold}summary::-webkit-details-marker{display:none}
.av{flex:none;width:40px;height:40px;border-radius:50%;display:grid;place-items:center;font-size:18px}
#sh{position:fixed;inset:0;background:#000a;display:flex;align-items:flex-end;z-index:9}#sh>div{width:100%;background:#151d4a;border-radius:26px 26px 0 0;padding:20px;animation:in .2s}
#tt{position:fixed;top:12px;left:20px;right:20px;padding:14px;border-radius:16px;background:#08795a;text-align:center;z-index:10;box-shadow:0 8px 24px #0008}
[hidden]{display:none!important}small{opacity:.65}</style>
<h3>🎱 مدیریت ضربه نهایی</h3>
<div class=c id=login><input id=key type=password placeholder="ADMIN_KEY"><button class=ok onclick="localStorage.k=key.value.trim();load()">ورود</button></div>
<div id=app hidden>
<section id=s0></section>
<section id=s1 hidden><input id=q placeholder="نام، کد یا یادداشت" oninput="draw()"><select id=f onchange="draw()"><option value=all>همه<option value=on>آنلاین<option value=new>تازه‌وارد (۷ روز)<option value=idle>غایب (بیش از ۷ روز)<option value=ban>مسدود<option value=flag>برد مشکوک<option value=note>دارای یادداشت</select><select id=o onchange="draw()"><option value=wins>بیشترین برد<option value=seen>آخرین بازدید<option value=born>جدیدترین<option value=week>برد این هفته<option value=month>برد این ماه</select><div class=c><b id=cnt></b><br><button onclick="pickAll()">انتخاب نتایج (تا ۴۰)</button><button onclick="sel.clear();draw()">لغو</button><button class=ok onclick="bulk('gift')">هدیه گروهی</button><button class=no onclick="bulk('ban')">مسدودی گروهی</button></div><div id=list></div></section>
<section id=s2 hidden>
<div class=c><b>پیام و رویداد</b><select id=type><option value=news>اعلان<option value=week>رویداد هفتگی<option value=month>رویداد ماهانه</select><textarea id=text rows=3 maxlength=500></textarea><input id=delay type=number placeholder="انتشار اعلان چند ساعت بعد؟ (خالی = الان)"><button class=ok onclick="post(text.value)">ارسال</button><button class=no onclick="ui('این بخش پاک شود؟').then(y=>y&&post(''))">پاک کردن</button></div>
<div class=c><b>هدیه‌ی همگانی</b><input id=all type=number placeholder="تعداد سکه"><button class=ok onclick="giftAll('week')">فعال‌های هفته</button><button onclick="giftAll('')">همه</button></div></section>
<div class=c><b>جایزه‌ی برترین‌ها</b><br><small>نفر اول کل مبلغ، دوم نصف، سوم یک‌چهارم (بدون مسدود و مشکوک)</small><input id=prize type=number placeholder="جایزه‌ی نفر اول"><button class=ok onclick="reward('week')">برترین‌های هفته</button><button onclick="reward('month')">برترین‌های ماه</button></div></section>
<section id=s3 hidden>
<div class=c><b>بازیابی پشتیبان</b><textarea id=bk rows=3 placeholder="متن پشتیبان را اینجا بچسبانید"></textarea><button class=no onclick="restore()">بازیابی برد و یادداشت</button></div>
<div class=c><label><input type=checkbox id=auto style="width:auto"> تازه‌سازی خودکار داشبورد هر ۳۰ ثانیه</label></div>
<div class=c><b>حالت تعمیرات</b><br><small>بازی آنلاین جدید بسته می‌شود</small><br><button id=mb onclick="toggle()"></button></div>
<div class=c><b>کلمات ممنوع در نام</b><textarea id=words rows=3 placeholder="با ویرگول جدا کنید"></textarea><button onclick="act('','words',words.value)">ذخیره</button></div>
<div class=c><button onclick="backup()">کپی پشتیبان بازیکنان</button><button class=no onclick="localStorage.clear();location.reload()">خروج</button></div>
<div class=c id=log></div></section>
<nav><button class=on onclick="tab(0)">📊<br>داشبورد</button><button onclick="tab(1)">👥<br>بازیکنان</button><button onclick="tab(2)">🎁<br>ارسال</button><button onclick="tab(3)">⚙️<br>ابزار</button></nav></div>
<div id=sh hidden><div><p id=sm></p><input id=si><button class=ok id=sy>تأیید</button><button id=sn>انصراف</button></div></div><div id=tt hidden></div>
<script>
let D,found=[];const W=6048e5,sel=new Set();
function count(){cnt.textContent='انتخاب‌شده: '+sel.size}
function pickAll(){sel.clear();for(const p of found.slice(0,40))sel.add(p.code);draw()}
async function bulk(a){if(!sel.size)return toast('بازیکنی انتخاب نشده',true);const x=await ui(a==='gift'?'چند سکه به هر نفر؟':'چند ساعت؟ (۰ = دائمی)',a==='gift'?'':'24');if(x===null||!/^[0-9]+$/.test(x)||(a==='gift'&&!Number(x))||!await ui('برای '+sel.size+' نفر انجام شود؟'))return;try{for(const c of [...sel]){await api('/admin/act',{code:c,action:a,value:Number(x)});sel.delete(c)}toast('انجام شد')}catch(e){fail(e)}load()}
async function reward(w){const n=Number(prize.value);if(n>0&&await ui('جایزه به برترین‌ها داده شود؟')){prize.value='';act(w,'top',n)}}
async function restore(){if(bk.value&&await ui('برد و یادداشت‌ها جایگزین شوند؟')){act('','restore',bk.value);bk.value=''}}
setInterval(()=>{if(D&&auto.checked&&!s0.hidden&&!document.hidden)load()},30000);
async function api(path,body){const r=await fetch(path,{method:body?'POST':'GET',headers:{Authorization:'Bearer '+localStorage.k},body:body&&JSON.stringify(body)});if(!r.ok)throw r.status;return r.json()}
function toast(m,bad){tt.textContent=m;tt.style.background=bad?'#b5173a':'';tt.hidden=false;clearTimeout(tt.t);tt.t=setTimeout(()=>tt.hidden=true,2500)}
// پنجره‌ی پایین: بدون مقدار = تأیید، با مقدار = ورودی
function ui(m,v){return new Promise(done=>{sm.textContent=m;si.hidden=v===undefined;si.value=v??'';sh.hidden=false;sy.onclick=()=>{sh.hidden=true;done(v===undefined?true:si.value)};sn.onclick=()=>{sh.hidden=true;done(null)}})}
function fail(e){toast(e===401?'رمز اشتباه است':'خطا '+e,true)}
function el(tag,txt,cls){const e=document.createElement(tag);e.textContent=txt;if(cls)e.className=cls;return e}
function tab(n){for(let i=0;i<4;i++){document.getElementById('s'+i).hidden=i!==n;document.querySelectorAll('nav button')[i].className=i===n?'on':''}}
function when(t){return t?new Date(t).toLocaleString('fa-IR',{dateStyle:'short',timeStyle:'short'}):'نامشخص'}
async function load(){try{D=await api('/admin/players');login.hidden=true;app.hidden=false;dash();draw();tools()}catch(e){fail(e)}}
async function act(code,action,value){try{await api('/admin/act',{code,action,value});await load()}catch(e){fail(e)}}
async function post(v){try{await api('/admin/post',{type:type.value,text:v,delay:delay.value});text.value=delay.value='';toast('انجام شد');load()}catch(e){fail(e)}}
async function giftAll(who){const n=Number(all.value);if(n>0&&await ui(n+' سکه برای '+(who?'فعال‌های هفته':'همه')+' ارسال شود؟')){all.value='';act(who,'giftall',n)}}
function dash(){s0.textContent='';const P=D.players,g=el('div','','g'),t=D.days[13];
for(const [n,v] of [['آنلاین',D.online],['بازیکنان',P.length],['فعال امروز',t.active],['جدید امروز',t.born],['بازی امروز',t.games],['مشکوک',P.filter(p=>p.flag).length]]){const c=el('div',n,'c');c.prepend(el('b',v));g.append(c)}
s0.append(g);
for(const [k,n] of [['games','بازی‌ها'],['active','کاربر فعال'],['born','ثبت‌نام']]){const c=el('div',n+' در ۱۴ روز','c'),b=el('div','','bars'),max=Math.max(1,...D.days.map(d=>d[k]));for(const d of D.days){const i=el('i','');i.style.height=d[k]/max*100+'%';i.title=d[k];b.append(i)}c.append(b,el('small','بیشینه: '+max));s0.append(c)}
const r=el('div','میزهای زنده','c');for(const fee of [250,500,1000]){const x=D.rooms[fee]||{play:0,wait:0};r.append(el('div','ورودی '+fee+': '+x.play/2+' بازی، '+x.wait+' منتظر'))}
const b=el('button','تازه‌سازی');b.onclick=load;s0.append(r,b)}
function draw(){list.textContent='';const now=Date.now(),test={all:()=>1,on:p=>p.on,new:p=>now-p.born<W,idle:p=>p.seen&&now-p.seen>W,ban:p=>p.ban,flag:p=>p.flag,note:p=>p.note}[f.value];
found=D.players.filter(p=>test(p)&&(p.name+' '+p.code+' '+p.note).includes(q.value)).sort((a,b)=>b[o.value]-a[o.value]);
list.append(el('small',found.length+' نتیجه'));
for(const p of found.slice(0,100)){const d=el('details','','c');d.append(el('summary',(p.on?'🟢 ':'')+p.name+(p.ban?' ⛔':'')+(p.flag?' ⚠️':'')+' • برد '+p.wins));
const av=el('span',[...p.name][0]||'؟','av');av.style.background='hsl('+p.code%360+' 65% 45%)';d.firstChild.prepend(av);const k=el('input','');k.type='checkbox';k.style.width='auto';k.checked=sel.has(p.code);k.onclick=e=>{e.stopPropagation();k.checked?sel.add(p.code):sel.delete(p.code);count()};d.firstChild.prepend(k);d.append(el('div','هفته '+p.week+' • ماه '+p.month));d.append(el('div','کد '+p.code+' • آخرین بازدید: '+when(p.seen)));
if(p.gift)d.append(el('div','هدیه در انتظار: '+p.gift));if(p.until&&p.ban)d.append(el('div','مسدود تا '+when(p.until)));if(p.note)d.append(el('div','📝 '+p.note));
const btn=(t,fn,cls)=>{const b=el('button',t,cls);b.onclick=fn;d.append(b)},ask=async(a,m,v)=>{const x=await ui(m,v??'');if(x!==null&&x.trim())act(p.code,a,x.trim())};
btn('هدیه',()=>ask('gift','چند سکه؟'),'ok');
if(p.ban)btn('رفع مسدودی',()=>act(p.code,'ban',false),'ok');else btn('مسدود',async()=>{const h=await ui('چند ساعت؟ (۰ = دائمی، عدد انگلیسی)','24');if(h!==null&&/^[0-9]+$/.test(h))act(p.code,'ban',Number(h))},'no');
btn('قطع اتصال',()=>act(p.code,'kick'));btn('یادداشت',()=>ask('note','یادداشت',p.note));btn('تغییر نام',()=>ask('name','نام جدید',p.name));
btn('اصلاح برد',()=>ask('wins','تعداد برد (برد هفته و ماه صفر می‌شود)',p.wins),'no');
if(p.flag)btn('رفع نشان مشکوک',()=>act(p.code,'clear'));list.append(d)}count()}
async function toggle(){const v=!D.cfg.maint;if(await ui(v?'بازی آنلاین بسته شود؟':'بازی آنلاین باز شود؟'))act('','maint',v)}
function tools(){mb.textContent=D.cfg.maint?'روشن است — خاموش کن':'خاموش است — روشن کن';mb.className=D.cfg.maint?'no':'ok';words.value=D.cfg.words.join('، ');
log.textContent='گزارش کارهای مدیر';const N={gift:'هدیه',giftall:'هدیه همگانی',ban:'مسدودی',wins:'اصلاح برد',note:'یادداشت',name:'تغییر نام',kick:'قطع اتصال',clear:'رفع نشان',maint:'تعمیرات',words:'فیلتر نام',top:'جایزه برترین‌ها',restore:'بازیابی'};
for(const l of D.log.slice(0,30))log.append(el('div',when(l.t)+' • '+N[l.action]+' '+l.code+' '+l.value))}
async function backup(){try{await navigator.clipboard.writeText(JSON.stringify(D.players));toast('کپی شد')}catch(e){toast('کپی نشد',true)}}
if(localStorage.k)load()
</script></html>`;
