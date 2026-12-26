export default `<!doctype html><html lang=fa dir=rtl><meta charset=utf-8><meta name=viewport content="width=device-width,initial-scale=1"><style>
body{margin:0;padding:12px;font-family:sans-serif;color:#fff;background:radial-gradient(circle at 80% 0,#3a2a8a,transparent 60%),#0a0f2c fixed;min-height:100vh}
h2{text-align:center;color:#ffd54f}.c{background:#ffffff14;border:1px solid #ffffff33;border-radius:18px;padding:12px;margin:8px 0}
button{border:0;border-radius:14px;padding:9px 13px;margin:3px;color:#fff;background:linear-gradient(#5ec3ff,#3d5bff)}.no{background:linear-gradient(#ff6b6b,#a4161a)}.ok{background:linear-gradient(#35d07f,#0b6b4a)}
input,textarea,select{box-sizing:border-box;width:100%;padding:11px;margin:4px 0;border-radius:12px;border:1px solid #ffffff33;background:#111a45;color:#fff}</style>
<h2>🎱 مدیریت ضربه نهایی</h2>
<div class=c id=login><input id=key type=password placeholder="ADMIN_KEY"><button class=ok onclick="enter()">ورود</button></div>
<div id=app hidden>
<div class=c id=stats></div>
<div class=c><select id=type><option value=news>اعلان<option value=week>رویداد هفتگی<option value=month>رویداد ماهانه</select><textarea id=text rows=3 maxlength=500></textarea><button class=ok onclick="post(text.value)">ارسال</button><button class=no onclick="confirm('پاک شود؟')&&post('')">پاک کردن این بخش</button></div>
<div class=c><button onclick="load()">تازه‌سازی</button><button class=no onclick="localStorage.clear();location.reload()">خروج</button><input id=q placeholder="جستجوی نام یا کد" oninput="draw()"></div>
<div id=list></div></div>
<script>
let players=[];
async function api(path,body){const r=await fetch(path,{method:body?'POST':'GET',headers:{Authorization:'Bearer '+localStorage.k},body:body&&JSON.stringify(body)});if(!r.ok)throw r.status;return r.json()}
function fail(e){alert(e===401?'رمز اشتباه است':'خطا '+e)}
function el(tag,txt,cls){const e=document.createElement(tag);e.textContent=txt;if(cls)e.className=cls;return e}
async function load(){try{const d=await api('/admin/players');players=d.players;stats.textContent='آنلاین: '+d.online+'  •  بازیکنان: '+players.length+'  •  مسدود: '+players.filter(p=>p.ban).length;login.hidden=true;app.hidden=false;draw()}catch(e){fail(e)}}
function enter(){localStorage.k=key.value.trim();load()}
async function act(code,action,value){try{await api('/admin/act',{code,action,value});load()}catch(e){fail(e)}}
async function post(v){try{await api('/admin/post',{type:type.value,text:v});text.value='';alert('انجام شد')}catch(e){fail(e)}}
function draw(){list.textContent='';for(const p of players.filter(p=>(p.name+p.code).includes(q.value)).slice(0,100)){
const c=el('div','','c');c.append(el('b',p.name+(p.ban?' ⛔':'')),el('div','کد '+p.code+'  •  برد '+p.wins+(p.gift?'  •  هدیه در انتظار '+p.gift:'')));
const btn=(t,f,cls)=>{const b=el('button',t,cls);b.onclick=f;c.append(b)};
btn('هدیه سکه',()=>{const n=Number(prompt('چند سکه؟'));if(n>0)act(p.code,'gift',n)},'ok');
btn(p.ban?'رفع مسدودی':'مسدود',()=>act(p.code,'ban',!p.ban),'no');
btn('صفر کردن برد',()=>confirm('مطمئنید؟')&&act(p.code,'reset'),'no');list.append(c)}}
if(localStorage.k)load()
</script></html>`;
