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
[hidden]{display:none!important}small{opacity:.65}.c{backdrop-filter:blur(8px);transition:transform .15s}.c:active{transform:scale(.99)}button:active{filter:brightness(1.3);transform:scale(.96)}
nav{backdrop-filter:blur(14px);border-radius:22px 22px 0 0}nav button.on{background:linear-gradient(135deg,#3d5bff,#c2408f);box-shadow:0 4px 16px #7b3ff288}
.bar{height:10px;border-radius:6px;background:linear-gradient(90deg,#ffd166,#c2408f);margin:3px 0 9px}
/* پوسته‌ی تازه */
:root{--a:#4f6bff;--b:#c2408f}body[data-t="1"]{--a:#0fb37a;--b:#0a7ea4}body[data-t="2"]{--a:#f59e0b;--b:#dc2626}
body{background:radial-gradient(700px 420px at 100% -5%,color-mix(in srgb,var(--a) 45%,transparent),transparent),radial-gradient(600px 420px at -10% 45%,color-mix(in srgb,var(--b) 35%,transparent),transparent),#070a1a fixed}
h3{background:linear-gradient(120deg,var(--a),var(--b));box-shadow:0 12px 34px color-mix(in srgb,var(--a) 40%,transparent)}
.c{border-radius:24px;background:linear-gradient(165deg,#ffffff1a,#ffffff06);border:1px solid #ffffff24}
.g>*{border-top:3px solid var(--a);border-radius:20px}
button{border-radius:16px;font-weight:700}input,select,textarea{border-radius:16px}input:focus,select:focus,textarea:focus{outline:2px solid var(--a)}
nav{left:8px;right:8px;bottom:8px;border-radius:26px;border:1px solid #ffffff24;gap:2px;padding-left:4px;padding-right:4px}nav button{flex:1;min-width:0;margin:0;padding:8px 0;font-size:10px;white-space:nowrap}
nav button.on,.bar{background:linear-gradient(90deg,var(--a),var(--b))}
.flt{display:flex;gap:8px}
.c,button,input,textarea,select{box-shadow:inset 0 1px 0 #ffffff66,inset 0 -10px 18px #0003,0 8px 20px #0005!important;border:1px solid #ffffff55!important}
.c{background:linear-gradient(180deg,#ffffff2e,#ffffff0a 40%,#ffffff08)!important;backdrop-filter:blur(14px);-webkit-backdrop-filter:blur(14px)}
</style>
<h3>🎱 مدیریت ضربه نهایی</h3>
<form class=c id=login onsubmit="event.preventDefault();localStorage.k=key.value.trim();load()"><input name=username autocomplete=username value=admin readonly><input id=key name=password type=password autocomplete=current-password placeholder="ADMIN_KEY"><button type=submit class=ok>ورود</button></form>
<div id=app hidden>
<section id=s0></section>
<section id=s1 hidden><div class=flt><input id=minC type=number placeholder="حداقل جام" oninput="draw()"><input id=minN type=number placeholder="حداقل سکه" oninput="draw()"></div><input id=qc inputmode=numeric placeholder="🔎 جستجو با کد کاربر" oninput="draw()"><input id=q placeholder="نام، کد یا یادداشت" oninput="draw()"><select id=f onchange="draw()"><option value=all>همه<option value=on>آنلاین<option value=new>تازه‌وارد (۷ روز)<option value=idle>غایب (بیش از ۷ روز)<option value=ban>مسدود<option value=flag>برد مشکوک<option value=note>دارای یادداشت</select><select id=o onchange="draw()"><option value=cups>بیشترین جام<option value=wins>بیشترین برد<option value=seen>آخرین بازدید<option value=coins>بیشترین سکه<option value=born>جدیدترین<option value=week>برد این هفته<option value=month>برد این ماه</select><div class=c><b id=cnt></b><br><button onclick="pickAll()">انتخاب نتایج (تا ۴۰)</button><button onclick="sel.clear();draw()">لغو</button><button class=ok onclick="bulk('gift')">هدیه گروهی</button><button class=no onclick="bulk('ban')">مسدودی گروهی</button></div><div id=list></div></section>
<section id=s2 hidden>
<div class=c><b>پیام و رویداد</b><select id=np onchange="if(np.value)text.value=np.value"><option value="">قالب آماده…</select><button onclick="saveTpl('news')">ذخیره متن به‌عنوان قالب</button><select id=type><option value=news>اعلان<option value=week>رویداد هفتگی<option value=month>رویداد ماهانه</select><textarea id=text rows=3 maxlength=500></textarea><input id=delay type=number placeholder="انتشار اعلان چند ساعت بعد؟ (خالی = الان)"><button class=ok onclick="post(text.value)">ارسال</button><button class=no onclick="ui('این بخش پاک شود؟').then(y=>y&&post(''))">پاک کردن</button></div>
<div class=c><b>هدیه‌ی همگانی</b><input id=all type=number placeholder="تعداد سکه"><button class=ok onclick="giftAll('week')">فعال‌های هفته</button><button onclick="giftAll('')">همه</button></div></section>
<div class=c><b>جایزه‌ی برترین‌ها</b><br><small>نفر اول کل مبلغ، دوم نصف، سوم یک‌چهارم (بدون مسدود و مشکوک)</small><input id=prize type=number placeholder="جایزه‌ی نفر اول"><button class=ok onclick="reward('week')">برترین‌های هفته</button><button onclick="reward('month')">برترین‌های ماه</button></div></section>
<section id=s3 hidden>
<div class=c><b>🔑 ورود با جیمیل</b><input id=gid placeholder="Web Client ID"><button class=ok onclick="act('','gid',gid.value)">ذخیره</button></div>
<div class=c><b>بازیابی پشتیبان</b><textarea id=bk rows=3 placeholder="متن پشتیبان را اینجا بچسبانید"></textarea><button class=no onclick="restore()">بازیابی برد و یادداشت</button></div>
<div class=c><b>📊 نظرسنجی</b><input id=pq placeholder="متن سؤال"><select id=pt><option value=single>تک‌انتخابی<option value=multi>چندانتخابی<option value=yesno>بله / خیر<option value=stars>امتیاز ۱ تا ۵ ستاره<option value=emoji>شکلک رضایت<option value=text>پاسخ متنی</select><textarea id=po rows=4 placeholder="گزینه‌ها، هر خط یکی (فقط تک و چندانتخابی)"></textarea><select id=ps><option value=1>نتایج به کاربر نشان داده شود<option value=0>نتایج مخفی بماند</select><button class=ok onclick="poll({q:pq.value,type:pt.value,opts:po.value,show:ps.value==='1'})">انتشار</button><button onclick="poll()">نمایش نتایج</button><div id=pr></div></div>
<div class=c><b>🛠️ حالت تعمیرات پیشرفته</b><br><small>کل برنامه قفل می‌شود</small><input id=mm type=number placeholder="مدت به دقیقه (خالی = نامحدود)"><input id=mt placeholder="پیام کوتاه (اختیاری)"><button id=mb onclick="toggle()"></button></div>
<div class=c><b>🎙️ ویس و 💬 چت</b><br>
<label><input type=checkbox id=tcalls style="width:auto"> ویس فعال</label><br><small>حداکثر طول هر ویس (ثانیه، ۳ تا ۱۵)</small><input id=tsec type=number min=3 max=15>
<label><input type=checkbox id=tcu style="width:auto" onchange="talkLock()"> ویس روزانه نامحدود</label><br><small>سقف ویس هر نفر در روز</small><input id=tcd type=number min=1>
<label><input type=checkbox id=tvu style="width:auto" onchange="talkLock()"> ویس در هر بازی نامحدود</label><br><small>سقف ویس هر نفر در هر بازی</small><input id=tvg type=number min=1>
<label><input type=checkbox id=textra style="width:auto" onchange="talkLock()"> فروش ویس اضافه با سکه</label><br><small>فقط وقتی سقف روزانه‌ی ویس محدود باشد</small><br><small>تعداد ویس هر بسته</small><input id=tvp type=number min=1><small>قیمت هر بسته (سکه)</small><input id=tprice type=number><small>حداکثر بسته در روز</small><input id=tmax type=number><hr>
<label><input type=checkbox id=cex style="width:auto"> فروش پیام چت اضافه با سکه</label><br><small>فقط وقتی سقف روزانه‌ی چت محدود باشد</small><br><small>تعداد پیام هر بسته</small><input id=cpk type=number min=1><small>قیمت هر بسته (سکه)</small><input id=cpr type=number><small>حداکثر بسته در روز</small><input id=cmx type=number>
<label><input type=checkbox id=tchat style="width:auto"> چت فعال</label><br>
<label><input type=checkbox id=tdu style="width:auto" onchange="talkLock()"> پیام روزانه نامحدود</label><br><small>سقف پیام هر نفر در روز</small><input id=tdd type=number min=1>
<label><input type=checkbox id=tgu style="width:auto" onchange="talkLock()"> پیام در هر بازی نامحدود</label><br><small>سقف پیام هر نفر در هر بازی</small><input id=tgg type=number min=1>
<button class=ok onclick="saveTalk()">ذخیره</button></div>
<div class=c><b>📊 مصرف سرور</b><br><small id=ub></small><br><a href="https://dash.cloudflare.com/" target=_blank style="color:#ffd166">داشبورد کلودفلر (مصرف دقیق)</a></div>
<div class=c><b>🏅 برندگان در انتظار تأیید</b><div id=cl></div></div>
<div class=c><b>🃏 کارت طلایی</b><br><small>تعداد کارت در هر خرید</small><input id=kn type=number><small>قیمت آن (سکه)</small><input id=kc type=number><small>تعداد کارت هر میز و چوب را در «میزها و چوب‌ها» بنویسید.</small><button class=ok onclick="saveCards()">ذخیره</button></div>
<div class=c><b>📨 پیام‌های کاربران</b><div id=ib></div></div>
<div class=c><b>🔗 ارتباط با ما (لینک‌ها)</b><br><small>هر کدام خالی باشد در برنامه نشان داده نمی‌شود</small><br><small>تلگرام</small><input id=ln_telegram dir=ltr placeholder="https://..."><small>اینستاگرام</small><input id=ln_instagram dir=ltr placeholder="https://..."><small>یوتیوب</small><input id=ln_youtube dir=ltr placeholder="https://..."><small>واتساپ</small><input id=ln_whatsapp dir=ltr placeholder="https://..."><small>ایتا</small><input id=ln_eitaa dir=ltr placeholder="https://..."><small>روبیکا</small><input id=ln_rubika dir=ltr placeholder="https://..."><small>بله</small><input id=ln_bale dir=ltr placeholder="https://..."><small>سروش</small><input id=ln_soroush dir=ltr placeholder="https://..."><small>وب‌سایت</small><input id=ln_site dir=ltr placeholder="https://..."><button class=ok onclick="saveLinks()">ذخیره</button></div>
<div class=c><b>💬 چت داخل بازی</b><br><small>هر خط یک مورد؛ برای حذف، خط را پاک کنید</small><br><small>اموجی‌ها</small><textarea id=ce rows=5></textarea><small>پیام‌های فوری</small><textarea id=cq rows=5></textarea><button class=ok onclick="act('','chatset',{emojis:ce.value,quick:cq.value})">ذخیره</button></div>
<div class=c><b>🎮 سقف بازی روزانه‌ی هر بازیکن</b><br><small>آنلاین</small><input id=l_online type=number min=0><label><input type=checkbox id=u_online style="width:auto" onchange="l_online.disabled=this.checked"> نامحدود</label><br><small>ربات</small><input id=l_robot type=number min=0><label><input type=checkbox id=u_robot style="width:auto" onchange="l_robot.disabled=this.checked"> نامحدود</label><br><small>بلوتوثی</small><input id=l_bt type=number min=0><label><input type=checkbox id=u_bt style="width:auto" onchange="l_bt.disabled=this.checked"> نامحدود</label><br><button class=ok onclick="saveLimits()">ذخیره</button></div>
<div class=c><b>کلمات ممنوع در نام و چت</b><textarea id=words rows=3 placeholder="با ویرگول جدا کنید"></textarea><button onclick="act('','words',words.value)">ذخیره</button></div>
<div class=c><b>رنگ برنامه</b><br><button onclick="theme(0)">بنفش</button><button class=ok onclick="theme(130)">سبزآبی</button><button class=no onclick="theme(90)">گرم</button></div>
<div class=c><b>ورودی‌های مسابقه آنلاین</b><br><small>۱ تا ۸ گزینه</small><div id=fl></div><button onclick="addFee('')">➕ گزینه‌ی جدید</button><button class=ok onclick="saveShop()">ذخیره</button></div>
<div class=c><b>🚚 انتقال سرور</b><button onclick="exportAll()">کپی خروجی کامل</button><textarea id=imp rows=3 placeholder="خروجی کامل را اینجا بچسبانید"></textarea><button class=no onclick="importAll()">ورود به این سرور</button></div>
<div class=c><button onclick="backup()">کپی پشتیبان بازیکنان</button><button class=no onclick="localStorage.clear();location.reload()">خروج</button></div>
<div class=c id=log></div></section>
<section id=s4 hidden>
<div class=c><b>🎁 دعوت دوستان</b><br><label><input type=checkbox id=ion style="width:auto"> فعال</label><br><small>پاداش کسی که کد را وارد می‌کند (سکه)</small><input id=ir type=number><small>پاداش صاحب کد (سکه)</small><input id=ii type=number><small>سقف دعوت هر نفر</small><input id=im type=number><small>فقط حساب‌های ساخته‌شده در چند روز اخیر (۰ = بدون محدودیت)</small><input id=id_ type=number><button class=ok onclick="saveInvite()">ذخیره</button><div id=ivs></div></div>
<div class=c><b>📅 حاضری روزانه</b><br><small>سکه‌ی هر روز پشت‌سرهم، خودکار واریز می‌شود</small><div class=g id=days></div><label><input type=checkbox id=aon style="width:auto"> فعال</label><br><button class=ok onclick="saveAttend()">ذخیره</button></div>
<div class=c><b>💰 کارمزد و پاداش</b><br><small>کسر از هر ورودی (٪): با ۲۰ و ورودی ۱۰۰، برنده ۱۸۰ می‌گیرد</small><input id=pc type=number placeholder="درصد کسر"><small>کسر از ورودی در بازی دوستانه (٪)</small><input id=pf type=number placeholder="درصد کسر دوستانه"><input id=pr type=number placeholder="پاداش برد مقابل ربات (سکه)"><input id=pb type=number placeholder="پاداش برد بلوتوثی (سکه)"><input id=pm type=number placeholder="حداکثر برد پاداش‌دار در روز"><button class=ok onclick="act('','pay',{cut:pc.value,fcut:pf.value,robot:pr.value,bt:pb.value,cap:pm.value})">ذخیره</button></div><div class=c><b>🏁 رویداد رقابتی (جایزه‌ی خودکار)</b><br><small>رتبه‌بندی بر اساس جامِ بازی آنلاین از لحظه‌ی شروع تا پایان</small><input id=rt placeholder="عنوان"><div id=pz></div><button onclick="addPrize()">➕ نفر بعدی</button><button class=no onclick="pz.lastChild&&pz.lastChild.remove()">➖ حذف آخرین نفر</button><input id=rd type=number placeholder="مدت (روز)"><input id=rf type=number placeholder="حداقل ورودی مسابقه (۰ = همه)"><small>خالی یا ۰ یعنی بدون شرط (رایگان و فوری). ویرایش رویداد، شرط‌های ورود را تغییر نمی‌دهد.</small><input id=ec type=number placeholder="ورودی: سکه"><input id=eg type=number placeholder="ورودی: کارت طلایی"><input id=en type=number placeholder="حداقل نفرات برای شروع"><input id=eh type=number placeholder="مهلت ثبت‌نام (ساعت)"><input id=ed type=number placeholder="شروع چند ساعت بعد از تکمیل"><textarea id=rx rows=3 placeholder="قوانین دیگر؛ هر خط یک قانون (فقط نمایشی)"></textarea><button class=ok onclick="saveRace()">ذخیره رویداد</button></div><div id=races></div>
<div class=c><b>🏆 چالش برد</b><select id=tpl onchange="useTpl()"></select><input id=ct placeholder="عنوان"><select id=cty><option value=wins>هدف: تعداد برد<option value=cups>هدف: جمع جام</select><input id=cg type=number placeholder="مقدار هدف (برد یا جام)"><input id=cc type=number placeholder="کارت طلایی جایزه (اختیاری)"><input id=cf type=number placeholder="حداقل ورودی مسابقه (۰ = همه)"><input id=cp type=number placeholder="سقف برد قابل‌شمارش در روز (۰ = نامحدود)"><textarea id=cx rows=3 placeholder="قوانین دیگر؛ هر خط یک قانون (فقط نمایشی)"></textarea><input id=cr type=number placeholder="جایزه (سکه)"><input id=cd type=number placeholder="مدت (روز)"><button class=ok onclick="saveCh()">ذخیره چالش</button><button onclick="saveTpl('ch')">ذخیره به‌عنوان قالب</button><button onclick="edit='';ct.value=cg.value=cr.value=cd.value=''">فرم تازه</button></div>
<div id=chs></div><div class=c><b>📨 پیام‌های فرستاده‌شده</b><div id=sent></div></div><div class=c><b>🗂 قالب‌های من</b><div id=mine></div></div></section>
<section id=s5 hidden>
<div class=c><b>🧾 خریدها</b><div id=buys></div></div>
<div class=c><b>تنظیمات بازار</b><small><br>قیمت پیش‌فرض میز و چوب (تومان)</small><input id=sp type=number><small>سکه‌ی هدیه با هر خرید میز/چوب</small><input id=sb type=number><small>کلید عمومی RSA (از پیشخان بازار)</small><textarea id=sr rows=3 dir=ltr></textarea><small>کلید تخفیف پویا (اختیاری)</small><input id=sj type=password dir=ltr></div>
<div class=c><b>🪙 بسته‌های سکه</b><div id=packs></div><button onclick="addPack({sku:'',title:'',coins:'',price:'',on:true})">➕ بسته‌ی جدید</button></div>
<div class=c><b>🎱 میزها و چوب‌ها</b><br><small>قیمت خالی = قیمت پیش‌فرض</small><div id=shop class=g style="grid-template-columns:1fr 1fr"></div></div>
<button class=ok onclick="saveShop()">ذخیره فروشگاه</button><button onclick="skus()">کپی فهرست محصولات برای پیشخان</button></section>
<nav><button class=on onclick="tab(0)">📊<br>داشبورد</button><button onclick="tab(1)">👥<br>بازیکنان</button><button onclick="tab(2)">🎁<br>ارسال</button><button onclick="tab(3)">⚙️<br>ابزار</button><button onclick="tab(4)">🏆<br>رویداد</button><button onclick="tab(5)">🛒<br>فروشگاه</button></nav></div>
<div id=sh hidden><div><p id=sm></p><input id=si><button class=ok id=sy>تأیید</button><button id=sn>انصراف</button></div></div><div id=tt hidden></div>
<script>
let D,found=[];const W=6048e5,sel=new Set();
function count(){cnt.textContent='انتخاب‌شده: '+sel.size}
function pickAll(){sel.clear();for(const p of found.slice(0,40))sel.add(p.code);draw()}
async function bulk(a){if(!sel.size)return toast('بازیکنی انتخاب نشده',true);const x=await ui(a==='gift'?'چند سکه به هر نفر؟':'چند ساعت؟ (۰ = دائمی)',a==='gift'?'':'24');if(x===null||!/^[0-9]+$/.test(x)||(a==='gift'&&!Number(x))||!await ui('برای '+sel.size+' نفر انجام شود؟'))return;try{for(const c of [...sel]){await api('/admin/act',{code:c,action:a,value:Number(x)});sel.delete(c)}toast('انجام شد')}catch(e){fail(e)}load()}
async function reward(w){const n=Number(prize.value);if(n>0&&await ui('جایزه به برترین‌ها داده شود؟')){prize.value='';act(w,'top',n)}}
async function restore(){if(bk.value&&await ui('برد و یادداشت‌ها جایگزین شوند؟')){act('','restore',bk.value);bk.value=''}}
async function api(path,body){const r=await fetch(path,{method:body?'POST':'GET',headers:{Authorization:'Bearer '+localStorage.k},body:body&&JSON.stringify(body)});if(!r.ok)throw r.status;return r.json()}
function toast(m,bad){tt.textContent=m;tt.style.background=bad?'#b5173a':'';tt.hidden=false;clearTimeout(tt.t);tt.t=setTimeout(()=>tt.hidden=true,2500)}
// پنجره‌ی پایین: بدون مقدار = تأیید، با مقدار = ورودی
function ui(m,v){return new Promise(done=>{sm.textContent=m;si.hidden=v===undefined;si.value=v??'';sh.hidden=false;sy.onclick=()=>{sh.hidden=true;done(v===undefined?true:si.value)};sn.onclick=()=>{sh.hidden=true;done(null)}})}
function fail(e){toast(e===401?'رمز اشتباه است':'خطا '+e,true)}
function el(tag,txt,cls){const e=document.createElement(tag);e.textContent=txt;if(cls)e.className=cls;return e}
function tab(n){for(let i=0;i<6;i++){document.getElementById('s'+i).hidden=i!==n;document.querySelectorAll('nav button')[i].className=i===n?'on':''}}
function when(t){return t?new Date(t).toLocaleString('fa-IR',{dateStyle:'short',timeStyle:'short'}):'نامشخص'}
async function load(){try{D=await api('/admin/players');login.hidden=true;app.hidden=false;usage();if(!pz.children.length)setPrizes(['','','']);dash();draw();tools();events();raceList();shopForm();inviteForm();sales();gid.value=D.cfg.gid||''}catch(e){fail(e)}}
async function act(code,action,value){try{await api('/admin/act',{code,action,value});toast('انجام شد؛ برای دیدن تغییر «تازه‌سازی» را بزنید')}catch(e){fail(e)}}
async function post(v){try{await api('/admin/post',{type:type.value,text:v,delay:delay.value});text.value=delay.value='';toast('انجام شد');load()}catch(e){fail(e)}}
async function giftAll(who){const n=Number(all.value);if(n>0&&await ui(n+' سکه برای '+(who?'فعال‌های هفته':'همه')+' ارسال شود؟')){all.value='';act(who,'giftall',n)}}
function dash(){s0.textContent='';const P=D.players,g=el('div','','g'),t=D.days[364];
for(const [n,v] of [['آنلاین',D.online],['بازیکنان',P.length],['فعال امروز',t.active],['جدید امروز',t.born],['بازی امروز',t.games],['مشکوک',P.filter(p=>p.flag).length],['کل سکه‌ها',P.reduce((a,p)=>a+(p.coins||0),0).toLocaleString('fa-IR')],['میانگین سکه',Math.round(P.reduce((a,p)=>a+(p.coins||0),0)/Math.max(1,P.filter(p=>p.coins!==null).length))],['گزارش سکه',P.filter(p=>p.coins!==null).length+' نفر']]){const c=el('div',n,'c');c.prepend(el('b',v));g.append(c)}
s0.append(g);
const seg=el('div','📅 بازه‌ی نمودارها (۲ تا ۳۶۵ روز)','c'),days=el('input','');days.type='number';days.min=2;days.max=365;days.value=range;seg.append(days);
const setRange=v=>{range=Math.min(365,Math.max(2,Math.floor(Number(v))||7));localStorage.range=range;dash()};days.onchange=()=>setRange(days.value);
for(const v of [7,14,30,90,365]){const b=el('button',v+' روز',v===range?'ok':'');b.onclick=()=>setRange(v);seg.append(b)}s0.append(seg);
for(const [k,n,col] of [['games','🎱 بازی‌ها','#5ee7ff'],['active','👀 بازدید روزانه','#2ee59d'],['born','🆕 ثبت‌نام','#c58bff']]){const a=D.days.slice(-range).map(d=>d[k]||0),c=el('div',n+' • جمع: '+a.reduce((x,y)=>x+y,0).toLocaleString('fa-IR'),'c');c.append(chart(k,dayLabels(a.length),a,col));s0.append(c)}
const r=el('div','میزهای زنده','c');for(const fee of D.cfg.fees){const x=D.rooms[fee]||{play:0,wait:0};r.append(el('div','ورودی '+fee+': '+x.play/2+' بازی، '+x.wait+' منتظر'))}
const rc=el('div','🔌 اتصال دوباره (امروز)','c'),sumR=k=>D.days.slice(-range).reduce((x,d)=>x+(d[k]||0),0).toLocaleString('fa-IR'),td=k=>(t[k]||0).toLocaleString('fa-IR');
for(const [k,n] of [['drop','قطعی در بازی'],['retry','درخواست اتصال دوباره'],['rejoin','برگشت موفق'],['gone','برنگشتند']])rc.append(el('div',n+': '+td(k)+'  •  در '+range+' روز: '+sumR(k)));
const rv=D.days.slice(-range).map(d=>d.retry||0);rc.append(chart('retry',dayLabels(rv.length),rv,'#ff9f43'));
const qa=el('div','⚡ دسترسی سریع','c');for(const [n,go] of [['🔎 جستجوی بازیکن',()=>{tab(1);q.focus()}],['⚠️ مشکوک‌ها',()=>{tab(1);f.value='flag';draw()}],['🟢 آنلاین‌ها',()=>{tab(1);f.value='on';draw()}],['🎁 ارسال هدیه',()=>tab(2)]]){const z=el('button',n);z.onclick=go;qa.append(z)}
g.after(qa);
const b=el('button','تازه‌سازی');b.onclick=load;s0.append(r,rc,b)}
function thumb(id,size){const i=el('img','');i.src='/thumbs/'+(/^(tbl|cue)/.test(id)?id:'coin')+'.webp';i.loading='lazy';i.style.cssText='width:'+size+'px;height:'+size+'px;object-fit:contain;flex:none';return i}
function label(id){const x=ITEMS.find(a=>a[0]===id);return x?(id[0]==='t'?'میز ':'چوب ')+x[1]:id}
function strip(ids){const r=el('div','');for(const id of ids){const i=thumb(id,56);i.title=label(id);r.append(i)}return r}
function buyRow(b){const r=el('div','','c');r.style.cssText='display:flex;gap:10px;align-items:center';const item=/^(tbl|cue)/.test(b.sku);r.append(thumb(b.sku,56),el('div',(item?label(b.sku):b.title)+' • '+b.price.toLocaleString('fa-IR')+' تومان • '+b.name+(b.code?' ('+b.code+')':'')+' • '+when(b.t)));return r}
function pick(p){const o=el('div','');o.style.cssText='position:fixed;inset:0;background:#080c22;overflow:auto;padding:14px;z-index:8';const x=el('button','بستن','no');x.onclick=()=>o.remove();const g=el('div','','g');
for(const [id] of ITEMS){if(id==='tbl0'||id==='cue0')continue;const has=p.items.includes(id)||D.buys.some(b=>b.code===p.code&&b.sku===id),c=el('div',label(id)+(has?' ✓':''),'c');c.prepend(thumb(id,80));c.style.opacity=has?.4:1;if(!has)c.onclick=async()=>{if(await ui(label(id)+' به '+p.name+' هدیه شود؟')){o.remove();await act(p.code,'giftitem',id);toast('هدیه ثبت شد')}};g.append(c)}
o.append(x,el('h3','هدیه به '+p.name),g);document.body.append(o)}
function sales(){buys.textContent='';buys.append(el('div','تعداد: '+D.buys.length+' • جمع تقریبی: '+D.buys.reduce((a,b)=>a+b.price,0).toLocaleString('fa-IR')+' تومان'));for(const b of D.buys.slice(0,100))buys.append(buyRow(b))}
function norm(x){return String(x).trim().toUpperCase().replace(/[۰-۹٠-٩]/g,d=>d.charCodeAt(0)&15)}
function draw(){list.textContent='';const now=Date.now(),test={all:()=>1,on:p=>p.on,new:p=>now-p.born<W,idle:p=>p.seen&&now-p.seen>W,ban:p=>p.ban,flag:p=>p.flag,note:p=>p.note}[f.value];
found=D.players.filter(p=>test(p)&&(p.cups||0)>=+minC.value&&(p.coins||0)>=+minN.value&&(p.name+' '+p.code+' '+p.email+' '+p.note).includes(q.value)&&(!qc.value.trim()||norm(p.code).includes(norm(qc.value)))).sort((a,b)=>b[o.value]-a[o.value]);
list.append(el('small',found.length+' نتیجه'));
for(const [title,group] of [['✅ ثبت‌نام با جیمیل',found.filter(p=>p.gm)],['👤 بدون جیمیل',found.filter(p=>!p.gm)]]){list.append(el('h3',title+' • '+group.length+' نفر'));for(const [n,p] of group.slice(0,100).entries()){const d=el('details','','c');d.append(el('summary',(p.on?'🟢 ':'')+p.name+(p.ban?' ⛔':'')+(p.flag?' ⚠️':'')+' • 🏆 '+p.cups+' • برد '+p.wins));d.firstChild.prepend(el('b',(n+1)+'.'));
const av=el('span',[...p.name][0]||'؟','av');av.style.background='hsl('+p.code%360+' 65% 45%)';d.firstChild.prepend(av);const k=el('input','');k.type='checkbox';k.style.width='auto';k.checked=sel.has(p.code);k.onclick=e=>{e.stopPropagation();k.checked?sel.add(p.code):sel.delete(p.code);count()};d.firstChild.prepend(k);d.append(el('div','هفته '+p.week+' • ماه '+p.month));d.append(el('div','🪙 '+(p.coins===null?'گزارش نشده':p.coins)+' • سطح '+(p.level||'؟')+(p.take?' • کسر در انتظار '+p.take:'')));if(p.items.length){d.append(el('div','🎁 هدیه‌شده:'));d.append(strip(p.items))}const mine=D.buys.filter(b=>b.code===p.code);if(mine.length){d.append(el('div','🛒 خریدها:'));for(const b of mine)d.append(buyRow(b))}
const came=D.invites.find(v=>v.whoCode===p.code),brought=D.invites.filter(v=>v.byCode===p.code);
if(came)d.append(el('div','🎁 با دعوتِ '+came.by+' آمده'));if(brought.length){d.append(el('div','👥 دعوت کرده ('+brought.length+' نفر):'));for(const v of brought)d.append(el('div','↳ '+v.who))}
if(p.email)d.append(el('div','✉️ '+p.email));d.append(el('div','کد '+p.code+' • آخرین بازدید: '+when(p.seen)));
if(p.gift)d.append(el('div','هدیه در انتظار: '+p.gift));if(p.until&&p.ban)d.append(el('div','مسدود تا '+when(p.until)));if(p.note)d.append(el('div','📝 '+p.note));
const btn=(t,fn,cls)=>{const b=el('button',t,cls);b.onclick=fn;d.append(b)},ask=async(a,m,v)=>{const x=await ui(m,v??'');if(x!==null&&x.trim())act(p.code,a,x.trim())};
btn('🗑 حذف کامل حساب',()=>confirm('حساب '+p.name+' برای همیشه حذف شود؟ برگشت ندارد.')&&act(p.code,'delete'),'no');
btn('✉️ پیام خصوصی',()=>ask('msg','متن پیام برای '+p.name));
btn('هدیه سکه',()=>ask('gift','چند سکه؟'),'ok');btn('🎁 هدیه میز/چوب',()=>pick(p),'ok');
if(p.ban)btn('رفع مسدودی',()=>act(p.code,'ban',false),'ok');else btn('مسدود',async()=>{const h=await ui('چند ساعت؟ (۰ = دائمی، عدد انگلیسی)','24');if(h!==null&&/^[0-9]+$/.test(h))act(p.code,'ban',Number(h))},'no');
btn('کسر سکه',()=>ask('take','چند سکه کم شود؟'),'no');btn('قطع اتصال',()=>act(p.code,'kick'));btn('یادداشت',()=>ask('note','یادداشت',p.note));btn('تغییر نام',()=>ask('name','نام جدید',p.name));
btn('اصلاح برد',()=>ask('wins','تعداد برد (برد هفته و ماه صفر می‌شود)',p.wins),'no');
if(p.flag)btn('رفع نشان مشکوک',()=>act(p.code,'clear'));list.append(d)}}count()}
async function toggle(){const v=!D.cfg.maint;if(await ui(v?'کل برنامه برای همه بسته شود؟':'برنامه باز شود؟')){await act('','maint',{on:v,mins:Number(mm.value),msg:mt.value});load()}}
async function poll(body){try{const x=await api('/admin/poll',body);if(body&&body.q){pq.value=po.value='';toast('انجام شد')}pr.textContent='';for(const p of x.polls){const c=el('div','','c');c.append(el('b',p.q+' • '+p.n+' رأی'));p.opts.forEach((o,i)=>{const n=p.counts[i],pc=p.n?Math.round(n*100/p.n):0,bar=el('div','');bar.style.cssText='height:8px;border-radius:4px;background:#5ee7ff;width:'+pc+'%';c.append(el('div',o+': '+n+' ('+pc+'٪)'),bar)});for(const t of p.texts)c.append(el('div','• '+t));const on=p.active!==false,sh=p.show!==false,a=el('button',on?'✅ فعال — غیرفعال کن':'⛔ غیرفعال — فعال کن'),v=el('button',sh?'👁 نتایج پیداست — مخفی کن':'🙈 نتایج مخفی — نشان بده');a.onclick=()=>poll({id:p.id,active:!on});v.onclick=()=>poll({id:p.id,show:!sh});c.append(a,v);const d=el('button','حذف نظرسنجی','no');d.onclick=async()=>{if(await ui('این نظرسنجی حذف شود؟'))poll({del:p.id})};c.append(d);pr.append(c)}}catch(e){fail(e)}}
function talkLock(){tcd.disabled=tcu.checked;textra.disabled=tcu.checked;tmax.disabled=tprice.disabled=tvp.disabled=tcu.checked||!textra.checked;tvg.disabled=tvu.checked;tdd.disabled=tdu.checked;tgg.disabled=tgu.checked}
async function saveTalk(){if((!tcu.checked&&!(tcd.value>0))||(!tvu.checked&&!(tvg.value>0))||(!tdu.checked&&!(tdd.value>0))||(!tgu.checked&&!(tgg.value>0)))return toast('عدد سقف را بنویسید یا نامحدود را بزنید',true);await act('','talk',{chat:tchat.checked,chatDaily:tdu.checked?0:tdd.value,chatGame:tgu.checked?0:tgg.value,calls:tcalls.checked,sec:tsec.value,callDaily:tcu.checked?0:tcd.value,callGame:tvu.checked?0:tvg.value,vpack:tvp.value,extra:textra.checked,extraMax:tmax.value,price:tprice.value,chatExtra:cex.checked,chatPack:cpk.value,chatPrice:cpr.value,chatMax:cmx.value});toast('ذخیره شد')}
function talkForm(){const t=D.cfg.talk;tcalls.checked=t.calls;tsec.value=t.sec||10;tcu.checked=!t.callDaily;tcd.value=t.callDaily||'';tvu.checked=!t.callGame;tvg.value=t.callGame||'';tvp.value=t.vpack||10;textra.checked=t.extra;tmax.value=t.extraMax;tprice.value=t.price;cex.checked=!!t.chatExtra;cpk.value=t.chatPack||10;cpr.value=t.chatPrice??100;cmx.value=t.chatMax??3;tchat.checked=t.chat;tdu.checked=!t.chatDaily;tdd.value=t.chatDaily||'';tgu.checked=!t.chatGame;tgg.value=t.chatGame||'';talkLock()}
function tools(){talkForm();mb.textContent=D.cfg.maint?'روشن است — خاموش کن':'خاموش است — روشن کن';mb.className=D.cfg.maint?'no':'ok';words.value=D.cfg.words.join('، ');
log.textContent='گزارش کارهای مدیر';const N={gift:'هدیه',giftall:'هدیه همگانی',ban:'مسدودی',wins:'اصلاح برد',note:'یادداشت',name:'تغییر نام',kick:'قطع اتصال',clear:'رفع نشان',maint:'تعمیرات',words:'کلمات ممنوع',talk:'ویس و چت',top:'جایزه برترین‌ها',restore:'بازیابی',newsedit:'ویرایش اعلان',newsdel:'حذف اعلان',attend:'حاضری',chsave:'چالش',chdel:'حذف چالش',tpsave:'قالب',tpdel:'حذف قالب',take:'کسر سکه',rsave:'رویداد رقابتی',rdel:'حذف رویداد',rend:'پایان رویداد',shop:'قیمت‌ها'};
for(const l of D.log.slice(0,30))log.append(el('div',when(l.t)+' • '+N[l.action]+' '+l.code+' '+l.value))}
async function backup(){try{await navigator.clipboard.writeText(JSON.stringify(D.players));toast('کپی شد')}catch(e){toast('کپی نشد',true)}}
let range=Number(localStorage.range)||30,edit='',redit='';
async function exportAll(){try{const d=await api('/admin/act',{action:'export'});await navigator.clipboard.writeText(JSON.stringify(d));toast('خروجی کامل کپی شد')}catch(e){fail(e)}}
async function importAll(){if(imp.value&&await ui('اطلاعات این سرور بازنویسی شود؟')){await act('','import',imp.value);imp.value=''}}
const ITEMS=[["tbl0","کلاسیک سبز",0],["tbl1","فیروزه نئونی",60],["tbl2","آبی سلطنتی",70],["tbl3","بنفش نئون",90],["tbl4","یخ‌زده",90],["tbl5","شرابی اشرافی",100],["tbl6","گدازه",120],["tbl8","آبنوس سبز",80],["tbl9","آرکید نئون",130],["tbl10","فیروزه باستانی",120],["tbl11","کهکشان بنفش",160],["tbl12","زمرد برگی",140],["tbl13","فولاد صنعتی",90],["tbl14","کریستال یخی",130],["tbl15","موج آبی",120],["tbl17","ارغوانی گوتیک",150],["tbl18","کاشی ایرانی",170],["tbl19","نیمه‌شب کروم",100],["tbl20","غروب نارنجی",110],["tbl21","قرمز کربنی",130],["tbl22","آرت‌دکو آبی",180],["tbl23","الماس سیاه",200],["tbl25","سیاه و سفید",150],["tbl26","زمرد سلطنتی",220],["tbl27","زرد سلطنتی",190],["tbl28","فولاد یخی",110],["tbl29","آبی کروم",100],["tbl30","آبی و عاج",140],["tbl31","آمتیست کریستال",170],["tbl32","مس صنعتی",130],["tbl33","گل‌سرخ",120],["tbl34","شبکه‌ی نئونی",150],["tbl35","بلوط سبز",100],["tbl36","سبز گردویی",90],["tbl37","مسابقه‌ای سیاه",160],["tbl38","کهربایی فیروزه‌ای",180],["cue0","کلاسیک افرا و آبنوس",0],["cue1","آبی اقیانوسی",30],["cue2","الماس سرمه‌ای",40],["cue3","گردوی طلایی",50],["cue4","ماهون شرابی",60],["cue5","ستاره بنفش",80],["cue6","زمرد برگی",90],["cue7","صدف مروارید",100],["cue8","کربن آبی",120],["cue9","بنفش سایبری",140],["cue10","نقره‌ای آینده",160],["cue11","سیاه و سبز لیمویی",180],["cue12","یخی الماسی",70],["cue13","سیاه و کهربایی",75],["cue14","صورتی و بنفش",80],["cue15","سیاه و سفید مارپیچ",85],["cue16","گردو و سبز تیره",90],["cue17","افرای آبی",95],["cue18","مرجانی و فیروزه‌ای",100],["cue19","رعد بنفش",150],["cue20","سایبر نئون",170],["cue21","آتشین",190],["cue22","نئون آبی",200],["cue23","اژدهای زمردین",220],["cue24","یاقوت سرخ",230],["cue25","رعد سفید و آبی",210],["cue26","کهکشان بنفش",240],["cue27","یخ بلورین",210],["cue28","موج آبی",160],["cue29","عاج و طلا",250],["cue30","کربن سبز",140],["cue31","موج طلایی",200],["cue32","افرای یاقوتی آبی",130],["cue33","گدازه صورتی",170],["cue34","شفق قطبی",190],["cue35","آمتیست",180],["cue36","ملاکیت و ماهگونی",230],["cue37","کهربا و فیروزه",220],["cue38","صدف سیاه",200],["cue39","سبز مسابقه",110],["cue40","رز یاقوتی",240],["cue41","رعد یاقوت آبی",210],["cue42","هولوگرام",230],["cue43","سرمه‌ای و گردو",150],["cue44","موج مروارید",250],["cue45","سبز لیزری",180]];
function inp(box,label,value,type){const i=el('input','');i.type=type||'text';i.value=value??'';i.placeholder=label;box.append(el('small',label),i);return i}
function check(box,on){const l=el('label','فعال در فروشگاه '),i=el('input','');i.type='checkbox';i.style.width='auto';i.checked=on;l.prepend(i);box.append(l);return i}
function addPack(p){const c=el('div','','c'),img=el('img','');img.src='/thumbs/coin.webp';img.width=56;c.append(img);const sku=inp(c,'شناسه محصول (SKU)',p.sku),title=inp(c,'نام بسته',p.title),coins=inp(c,'تعداد سکه',p.coins,'number'),price=inp(c,'قیمت (تومان)',p.price,'number'),on=check(c,p.on),x=el('button','حذف','no');x.onclick=()=>c.remove();c.append(x);c.get=()=>({sku:sku.value,title:title.value,coins:coins.value,price:price.value,on:on.checked});packs.append(c)}
function addFee(v){const r=el('div','');r.style.display='flex';const i=el('input','');i.type='number';i.value=v;const x=el('button','حذف','no');x.onclick=()=>r.remove();r.append(i,x);fl.append(r)}
function inviteForm(){const c=D.cfg.invite;ion.checked=c.on;ir.value=c.reward;ii.value=c.inviter;im.value=c.max;id_.value=c.days;ivs.textContent='';ivs.append(el('div','دعوت‌های ثبت‌شده: '+D.invites.length));const groups=new Map();for(const v of D.invites){if(!groups.has(v.by))groups.set(v.by,[]);groups.get(v.by).push(v)}
for(const [by,list] of [...groups].sort((a,b)=>b[1].length-a[1].length)){const c=el('div','','c');c.append(el('b','👤 دعوت‌کننده: '+by+' • '+list.length+' نفر'));for(const v of list)c.append(el('div','↳ آمده با کد: '+v.who+' • '+when(v.t)));ivs.append(c)}}
async function saveInvite(){if(await ui('تنظیمات دعوت ذخیره شود؟'))act('','invite',{on:ion.checked,reward:ir.value,inviter:ii.value,max:im.value,days:id_.value})}
function shopForm(){const S=D.cfg.store;fl.textContent='';D.cfg.fees.forEach(addFee);sp.value=S.price;sb.value=S.bonus;sr.value=S.rsa;sj.value=S.jwt;packs.textContent='';S.packs.forEach(addPack);shop.textContent='';
for(const [id,name] of ITEMS){if(id==='tbl0'||id==='cue0')continue;const c=el('div','','c'),img=el('img',''),o=S.items[id]||{};img.src='/thumbs/'+id+'.webp';img.loading='lazy';img.style.cssText='width:100%;height:80px;object-fit:contain';c.append(img,el('div',(id[0]==='t'?'میز ':'چوب ')+name));const price=inp(c,'تومان',o.price,'number'),on=check(c,!o.off),gold=inp(c,'کارت طلایی لازم',(D.cfg.cards?.items||{})[id]||'','number');c.get=()=>[id,{price:price.value,off:!on.checked,cards:gold.value}];shop.append(c)}}
async function saveShop(){if(!await ui('تغییرات فروشگاه ذخیره شوند؟'))return;const items=Object.fromEntries([...shop.children].map(c=>c.get()).filter(([,v])=>v.price||v.off||v.cards));act('','shop',{fees:[...fl.querySelectorAll('input')].map(i=>i.value),price:sp.value,bonus:sb.value,rsa:sr.value,jwt:sj.value,packs:[...packs.children].map(c=>c.get()),items})}
function skus(){const S=D.cfg.store,rows=[...S.packs.map(p=>[p.sku,p.title,p.price*10]),...ITEMS.filter(([id])=>id!=='tbl0'&&id!=='cue0').map(([id,n])=>[id,n,(S.items[id]?.price||S.price)*10])];navigator.clipboard.writeText('SKU,title,price_rial\\n'+rows.map(r=>r.join(',')).join('\\n')).then(()=>toast('کپی شد'),()=>toast('کپی نشد',true))}
function addPrize(v,k){if(pz.children.length>=50)return;const row=el('div',''),n=pz.children.length+1;row.style.cssText='display:flex;gap:6px';for(const [val,hint] of [[v,'سکه‌ی نفر '+n],[k,'کارت طلایی نفر '+n]]){const i=el('input','');i.type='number';i.placeholder=hint;i.value=val||'';row.append(i)}pz.append(row)}
function setPrizes(a,k){pz.textContent='';a.forEach((v,i)=>addPrize(v,(k||[])[i]))}
function usage(){const u=D.usage;ub.textContent='درخواست امروز: '+u.hits+' • کلیدهای ذخیره‌شده: '+u.keys+' • حجم تقریبی داده: '+u.kb+' KB'}
async function saveRace(){const v={title:rt.value.trim(),prizes:[...pz.children].map(r=>Number(r.children[0].value)||0),cardPrizes:[...pz.children].map(r=>Number(r.children[1].value)||0),days:rd.value,minFee:rf.value,rules:rx.value,costCoins:ec.value,costCards:eg.value,minPlayers:en.value,regHours:eh.value,delayHours:ed.value};if(!v.title||!(v.prizes[0]>0||v.cardPrizes[0]>0)||!(v.days>0))return toast('عنوان، جایزه‌ی اول و مدت لازم است',true);await act(redit,'rsave',v);redit='';rf.value=rx.value='';rt.value=rd.value='';setPrizes(['','',''])}
function raceList(){const P=D.cfg.pay;[[pc,P.cut],[pf,P.fcut??P.cut],[pr,P.robot],[pb,P.bt],[pm,P.cap]].forEach(([i,v])=>{if(i.value==='')i.value=v});races.textContent='';for(const r of D.cfg.races){const info=r.paid?'✅ پرداخت شد: '+r.winners:(r.join?(r.joined||[]).length+' ثبت‌نام • ':'')+(r.wait?'در انتظار ثبت‌نام':'تا '+when(r.end))+' • جوایز '+r.prizes.map((v,i)=>v+' سکه'+(r.cardPrizes?.[i]?' + '+r.cardPrizes[i]+' کارت':'')).join(' / ');row(races,r.title,info,r.paid?null:()=>{redit=r.id;rt.value=r.title;setPrizes(r.prizes,r.cardPrizes||r.prizes.map(()=>r.cards||0));rd.value=Math.ceil((r.end-Date.now())/864e5);rf.value=r.minFee||'';rx.value=r.rules||'';rt.scrollIntoView()},()=>act(r.id,'rdel'));if(!r.paid){const b=el('button','🏁 پایان و پرداخت','ok');b.onclick=async()=>{if(await ui('همین الان تمام شود و جایزه‌ها پرداخت شوند؟'))act(r.id,'rend')};races.lastChild.append(b)}}}
// کارت‌ها جمع می‌شوند تا صفحه خلوت بماند
for(const c of document.querySelectorAll('#s2>.c,#s3>.c,#s4>.c')){const h=c.firstElementChild;if(!h||h.tagName!=='B')continue;const body=el('div','');while(h.nextSibling)body.append(h.nextSibling);body.hidden=true;c.append(body);h.style.display='block';h.textContent+='  ▾';h.onclick=()=>body.hidden=!body.hidden}
const PRE=[{title:'سه‌گانه‌ی امروز',goal:3,reward:300,days:1},{title:'جنگجوی هفته',goal:15,reward:2000,days:7},{title:'آخر هفته‌ی داغ',goal:5,reward:700,days:2},{title:'قهرمان ماه',goal:50,reward:10000,days:30}];
const MSG=['🎉 رویداد ویژه شروع شد! وارد شوید و جایزه بگیرید.','🛠 بازی به‌زودی برای به‌روزرسانی چند دقیقه بسته می‌شود.','🏆 برندگان هفته اعلام شدند. تبریک!','🎁 هدیه‌ی سکه برای شما ارسال شد.'];
function theme(h){localStorage.h=h;document.body.style.filter='';for(const e of document.querySelectorAll('h3,nav'))e.style.filter='hue-rotate('+h+'deg)'}
function row(box,title,sub,onEdit,onDel){const c=el('div','','c');c.append(el('b',title),el('div',sub));if(onEdit){const b=el('button','✏️ ویرایش');b.onclick=onEdit;c.append(b)}const x=el('button','🗑 حذف','no');x.onclick=async()=>{if(await ui('حذف شود؟'))onDel()};c.append(x);box.append(c)}
function fill(x){ct.value=x.title;cg.value=x.goal;cr.value=x.reward;cd.value=x.days;cty.value=x.type||'wins';cf.value=x.minFee||'';cc.value=x.cards||'';cp.value=x.cap||'';cx.value=x.rules||''}
function tpls(){return PRE.concat(D.cfg.templates.filter(t=>t.kind==='ch'))}
function useTpl(){const x=tpls()[tpl.value];if(x){edit='';fill(x)}}
function form(){return{title:ct.value.trim(),goal:cg.value,reward:cr.value,days:cd.value,type:cty.value,cards:cc.value,minFee:cf.value,cap:cp.value,rules:cx.value}}
async function saveCh(){const v=form(),isNew=!edit;if(!v.title||!(v.goal>0)||!(v.reward>0||v.cards>0)||!(v.days>0))return toast('همه‌ی خانه‌ها را پر کنید',true);await act(edit,'chsave',v);edit='';if(isNew&&await ui('اعلان چالش هم فرستاده شود؟')){try{await api('/admin/post',{type:'news',text:'🏆 '+v.title+': '+v.goal+(v.type==='cups'?' جام':' برد')+'، جایزه '+v.reward+' سکه'});load()}catch(e){fail(e)}}}
async function saveTpl(kind){const v=kind==='ch'?form():{title:text.value.slice(0,40),text:text.value};if(!v.title)return toast('اول متن یا عنوان را بنویسید',true);v.kind=kind;await act('','tpsave',v);toast('قالب ذخیره شد')}
function saveLimits(){const v={};for(const k of ['online','robot','bt'])v[k]=window['u_'+k].checked?-1:Number(window['l_'+k].value)||0;act('','limits',v)}
function saveAttend(){act('','attend',{on:aon.checked,rewards:[...days.querySelectorAll('input')].map(i=>i.value)})}
function inbox(){ib.textContent='';const list=D.inbox||[];if(!list.length)ib.textContent='پیامی نیست';for(const m of list){const d=document.createElement('div');d.className='c';d.style.whiteSpace='pre-wrap';d.textContent=m.email+'\\nکد کاربری: '+m.code+' • '+m.name+'\\n'+new Date(m.t).toLocaleString('fa-IR')+'\\n\\n'+m.text;const b=document.createElement('button');b.className='no';b.textContent='حذف';b.onclick=()=>act('','delmsg',m.id);d.append(document.createElement('br'),b);ib.append(d)}}
const LINKS=['telegram','instagram','youtube','whatsapp','eitaa','rubika','bale','soroush','site'];
function saveLinks(){const v={};for(const k of LINKS)v[k]=window['ln_'+k].value;act('','links',v)}
function claims(){cl.textContent=(D.claims||[]).length?'':'موردی نیست';for(const x of D.claims||[]){const d=el('div','','c');d.style.whiteSpace='pre-wrap';d.textContent=x.title+'\\n'+x.name+' • کد '+x.code+'\\nجایزه: '+x.coins+' سکه، '+x.cards+' کارت';const r=el('div','');r.textContent=(x.bad?'⚠️ مشکوک\\n':'✅ نشانه‌ی تقلب دیده نشد\\n')+x.report;r.hidden=true;const btn=(t,c,f)=>{const b=el('button',t,c);b.onclick=f;d.append(b)};d.append(r);btn('🔍 بررسی بازی‌ها','',()=>r.hidden=!r.hidden);btn('تأیید و پرداخت','ok',async()=>{if(await ui('جایزه پرداخت شود؟'))act('','claim',{id:x.id,ok:1})});btn('رد','no',async()=>{if(await ui('این جایزه رد شود؟'))act('','claim',{id:x.id,ok:0})});cl.append(d)}}
function cards(){const k=D.cfg.cards||{};kn.value=k.n||'';kc.value=k.coins||'';}
function saveCards(){act('','cards',{n:kn.value,coins:kc.value})}
function events(){claims();cards();inbox();for(const k of LINKS)window['ln_'+k].value=(D.cfg.links||{})[k]||'';const cs=D.cfg.chatSet||{emojis:['😀','😂','😍','😎','😅','😡','👏','👍','🔥','🎱'],quick:['سلام 👋','بزن بریم!','ضربه عالی 👏','شانس آوردی 😅','خسته نباشی']};ce.value=cs.emojis.join(String.fromCharCode(10));cq.value=cs.quick.join(String.fromCharCode(10));for(const k of ['online','robot','bt']){const n=D.cfg.limits[k],i=window['l_'+k];window['u_'+k].checked=n<0;i.disabled=n<0;i.value=n<0?'':n}aon.checked=D.cfg.attend.on;days.textContent='';D.cfg.attend.rewards.forEach((v,i)=>{const c=el('div','روز '+(i+1),'c'),n=el('input','');n.type='number';n.value=v;c.append(n);days.append(c)});
tpl.textContent='';const o=el('option','قالب آماده…');o.value='';tpl.append(o);tpls().forEach((t,i)=>{const o=el('option',t.title);o.value=i;tpl.append(o)});
np.length=1;for(const t of MSG.concat(D.cfg.templates.filter(t=>t.kind==='news').map(t=>t.text))){const o=el('option',t.slice(0,40));o.value=t;np.append(o)}
chs.textContent='';for(const c of D.cfg.challenges)row(chs,c.title,c.goal+(c.type==='cups'?' جام':' برد')+' • '+c.reward+' سکه • '+(c.end>Date.now()?'تا '+when(c.end):'تمام شده'),()=>{edit=c.id;fill(c);ct.scrollIntoView();toast('ذخیره، مدت را از امروز می‌شمارد')},()=>act(c.id,'chdel'));
sent.textContent='';for(const n of D.news.news)row(sent,n.text,(n.t>Date.now()?'⏳ زمان‌بندی: ':'')+when(n.t),async()=>{const v=await ui('ویرایش اعلان',n.text);if(v&&v.trim())act(String(n.t),'newsedit',v.trim())},()=>act(String(n.t),'newsdel'));
for(const [k,name] of [['week','رویداد هفتگی'],['month','رویداد ماهانه']])if(D.news[k]){const set=async v=>{try{await api('/admin/post',{type:k,text:v});load()}catch(e){fail(e)}};row(sent,name,D.news[k],async()=>{const v=await ui('ویرایش '+name,D.news[k]);if(v&&v.trim())set(v.trim())},()=>set(''))}
mine.textContent='';for(const t of D.cfg.templates)row(mine,t.title,t.kind==='ch'?'چالش':'پیام',null,()=>act(t.id,'tpdel'))}
if(localStorage.h)theme(Number(localStorage.h));


const dayLabels=n=>Array.from({length:n},(_,i)=>new Date(Date.now()-(n-1-i)*864e5).toLocaleDateString('fa-IR',{month:'numeric',day:'numeric'}));
const KINDS=[['bar','ستونی'],['cyl','استوانه‌ای'],['hbar','میله‌ای افقی'],['line','خطی'],['area','مساحتی'],['pie','دایره‌ای']];
const PAL=['#ffd166','#5ee7ff','#2ee59d','#c58bff','#ff8fa3','#ff9f43','#5a8bff','#a3e635','#f472b6','#94a3b8'];
function chart(id,labels,vals,col){col=col||'#ffd166';const w=el('div',''),sel=el('select',''),box=el('div','');
for(const [v,n] of KINDS){const o=el('option','نمودار '+n);o.value=v;sel.append(o)}
try{sel.value=localStorage['ch_'+id]||'bar'}catch(e){}
const a=vals.map(v=>Math.max(0,v||0)),fa=v=>Math.round(v).toLocaleString('fa-IR'),top=Math.max(1,...a),sum=a.reduce((x,y)=>x+y,0),n=a.length;
function draw(){const t=sel.value,W=320/(n||1);let s='';const R=(x,y,wd,h,f,rx)=>'<rect x="'+x+'" y="'+y+'" width="'+wd+'" height="'+h+'" rx="'+(rx||2)+'" fill="'+f+'"/>';
if(!sum){box.textContent='هنوز داده‌ای ثبت نشده';return}
if(t==='bar'||t==='cyl')a.forEach((v,i)=>{const h=v/top*130,x=i*W+W*.15,b=W*.7,y=140-h;s+=R(x,y,b,h,col);if(t==='cyl'&&v)s+='<rect x="'+(x+b*.6)+'" y="'+y+'" width="'+b*.4+'" height="'+h+'" fill="#0004"/><ellipse cx="'+(x+b/2)+'" cy="140" rx="'+b/2+'" ry="'+Math.min(4,b/4)+'" fill="'+col+'"/><ellipse cx="'+(x+b/2)+'" cy="'+y+'" rx="'+b/2+'" ry="'+Math.min(4,b/4)+'" fill="'+col+'" stroke="#fff8"/>'});
if(t==='line'||t==='area'){const pts=a.map((v,i)=>(i*W+W/2)+','+(140-v/top*130)).join(' ');if(t==='area')s+='<polygon points="'+W/2+',140 '+pts+' '+(320-W/2)+',140" fill="'+col+'" opacity=".35"/>';s+='<polyline points="'+pts+'" fill="none" stroke="'+col+'" stroke-width="2.5"/>';a.forEach((v,i)=>s+='<circle cx="'+(i*W+W/2)+'" cy="'+(140-v/top*130)+'" r="2.5" fill="'+col+'"/>')}
if(t==='pie'){let at=0;a.forEach((v,i)=>{if(!v)return;const p=v/sum*100;s+='<circle cx="160" cy="80" r="40" fill="none" stroke="'+PAL[i%PAL.length]+'" stroke-width="70" pathLength="100" stroke-dasharray="'+p+' '+(100-p)+'" stroke-dashoffset="'+(-at)+'"/>';at+=p})}
box.innerHTML='';if(t!=='hbar'){box.innerHTML='<svg viewBox="0 0 320 160" style="width:100%;direction:ltr;margin-top:8px">'+s+'</svg>'}
a.forEach((v,i)=>{if(n>12&&!v)return;const r=el('div',labels[i]+': '+fa(v));r.style.fontSize='12px';if(t==='pie')r.style.borderRight='10px solid '+PAL[i%PAL.length],r.style.paddingRight='6px';if(t==='hbar'){const b=el('div','');b.style.cssText='height:10px;border-radius:5px;background:'+col+';width:'+v/top*100+'%';r.append(b)}box.append(r)})}
sel.onchange=()=>{try{localStorage['ch_'+id]=sel.value}catch(e){}draw()};draw();w.append(sel,box);return w}
const IN=[['win','برد آنلاین'],['robot','برد ربات'],['bt','برد بلوتوثی'],['play','پاداش پایان بازی'],['refund','برگشت ورودی'],['buy','خرید سکه'],['bonus','هدیه‌ی اولین آنلاین'],['gift','هدیه‌ی مدیر و جایزه']];
const OUT=[['fee','ورودی مسابقه'],['loss','هزینه‌ی باخت'],['shop','خرید از فروشگاه'],['card','خرید کارت'],['event','ورودی رویداد'],['take','کسر مدیر']];
function coinReport(box){const days=Object.entries(D.flow||{}).sort().slice(-range),tot=k=>days.reduce((s,[,d])=>s+(d[k]||0),0),fa=v=>v.toLocaleString('fa-IR');
const all=(list)=>list.reduce((s,[k])=>s+tot(k),0),lab=days.map(([d])=>new Date(d.slice(3)).toLocaleDateString('fa-IR',{month:'numeric',day:'numeric'}));
box('🟨 کارت طلایی موجود: '+fa(D.players.reduce((s,p)=>s+(p.cards||0),0)));
box('🔥 سکه‌ی نابودشده با کارمزد: '+fa(tot('cut')));
const sumDay=(list,d)=>list.reduce((s,[k])=>s+(d[k]||0),0);
box('⚖️ سکه‌ی اضافه و کم‌شده در یک نمودار').append(chart2('both',lab,days.map(([,d])=>sumDay(IN,d)),days.map(([,d])=>sumDay(OUT,d))));
for(const [id,name,list,col] of [['in','➕ سکه‌ی اضافه‌شده',IN,'#2ee59d'],['out','➖ سکه‌ی کم‌شده',OUT,'#ff8fa3']]){
box(name+' از هر منبع • جمع: '+fa(all(list))).append(chart(id+'k',list.map(x=>x[1]),list.map(([k])=>tot(k)),col));
box(name+' روزانه').append(chart(id+'d',lab,days.map(([,d])=>list.reduce((s,[k])=>s+(d[k]||0),0)),col))}}
function chart2(id,labels,A,B){const w=el('div',''),sel=el('select',''),box=el('div',''),C=['#2ee59d','#ff8fa3'],N=['اضافه‌شده','کم‌شده'];
for(const [v,n] of KINDS){const o=el('option','نمودار '+n);o.value=v;sel.append(o)}
try{sel.value=localStorage['ch_'+id]||'bar'}catch(e){}
const S=[A,B],n=labels.length,top=Math.max(1,...A,...B),sum=S.map(a=>a.reduce((x,y)=>x+y,0)),fa=v=>v.toLocaleString('fa-IR');
function draw(){const t=sel.value,W=320/(n||1),Y=v=>140-v/top*130;let s='';box.innerHTML='';
if(!(sum[0]+sum[1])){box.textContent='هنوز داده‌ای ثبت نشده';return}
S.forEach((a,k)=>{if(t==='bar'||t==='cyl')a.forEach((v,i)=>{const b=W*.4,x=i*W+W*.1+k*b,y=Y(v);s+='<rect x="'+x+'" y="'+y+'" width="'+b+'" height="'+(140-y)+'" fill="'+C[k]+'"/>';if(t==='cyl'&&v)s+='<rect x="'+(x+b*.6)+'" y="'+y+'" width="'+b*.4+'" height="'+(140-y)+'" fill="#0004"/><ellipse cx="'+(x+b/2)+'" cy="'+y+'" rx="'+b/2+'" ry="'+Math.min(4,b/4)+'" fill="'+C[k]+'" stroke="#fff8"/>'});
if(t==='line'||t==='area'){const pts=a.map((v,i)=>(i*W+W/2)+','+Y(v)).join(' ');if(t==='area')s+='<polygon points="'+W/2+',140 '+pts+' '+(320-W/2)+',140" fill="'+C[k]+'" opacity=".3"/>';s+='<polyline points="'+pts+'" fill="none" stroke="'+C[k]+'" stroke-width="2.5"/>';a.forEach((v,i)=>s+='<circle cx="'+(i*W+W/2)+'" cy="'+Y(v)+'" r="2.5" fill="'+C[k]+'"/>')}});
if(t==='pie'){let at=0;sum.forEach((v,k)=>{const q=v/(sum[0]+sum[1])*100;s+='<circle cx="160" cy="80" r="40" fill="none" stroke="'+C[k]+'" stroke-width="70" pathLength="100" stroke-dasharray="'+q+' '+(100-q)+'" stroke-dashoffset="'+(-at)+'"/>';at+=q})}
if(t!=='hbar')box.innerHTML='<svg viewBox="0 0 320 160" style="width:100%;direction:ltr;margin-top:8px">'+s+'</svg>';
N.forEach((m,k)=>{const r=el('div','● '+m+': '+fa(sum[k]));r.style.color=C[k];box.append(r)});
labels.forEach((l,i)=>{if(n>12&&!A[i]&&!B[i])return;const r=el('div',l+': +'+fa(A[i])+' / −'+fa(B[i]));r.style.fontSize='12px';if(t==='hbar')S.forEach((a,k)=>{const h=el('div','');h.style.cssText='height:9px;border-radius:5px;margin:2px 0;background:'+C[k]+';width:'+a[i]/top*100+'%';r.append(h)});box.append(r)})}
sel.onchange=()=>{try{localStorage['ch_'+id]=sel.value}catch(e){}draw()};draw();w.append(sel,box);return w}
function line(a,col){col=col||'#ffd166';const N='http://www.w3.org/2000/svg',s=document.createElementNS(N,'svg'),have=a.filter(v=>v!=null),w=document.createElement('div');
if(!have.length){w.textContent='هنوز داده‌ای برای این بازه ثبت نشده';return w}
const top=Math.max(1,...have),fa=v=>Math.round(v).toLocaleString('fa-IR'),date=i=>new Date(Date.now()-(a.length-1-i)*864e5).toLocaleDateString('fa-IR',{month:'short',day:'numeric'});
const tag=(t,o,txt)=>{const e=document.createElementNS(N,t);for(const k in o)e.setAttribute(k,o[k]);if(txt!=null)e.textContent=txt;s.append(e);return e};
s.setAttribute('viewBox','0 0 320 170');s.style.cssText='width:100%;direction:ltr;touch-action:pan-y;margin-top:8px';
const X=i=>a.length>1?44+i*268/(a.length-1):178,Y=v=>140-v/top*125;
for(const f of top<2?[0,1]:[0,.5,1]){tag('line',{x1:44,x2:312,y1:Y(top*f),y2:Y(top*f),stroke:'#ffffff22','stroke-dasharray':'3 4'});tag('text',{x:40,y:Y(top*f)+3,fill:'#aab4e0','font-size':9,'text-anchor':'end'},fa(top*f))}
for(const i of [...new Set([0,Math.floor((a.length-1)/2),a.length-1])])tag('text',{x:X(i),y:158,fill:'#aab4e0','font-size':9,'text-anchor':i===0?'start':i===a.length-1?'end':'middle'},date(i));
const pt=a.map((v,i)=>v==null?null:[X(i),Y(v),v,i]).filter(Boolean),path='M'+pt.map(q=>q[0].toFixed(1)+' '+q[1].toFixed(1)).join(' L');
tag('path',{d:path+' L'+pt[pt.length-1][0]+' 140 L'+pt[0][0]+' 140 Z',fill:col,opacity:.16});
tag('path',{d:path,fill:'none',stroke:col,'stroke-width':2.4,'stroke-linejoin':'round','stroke-linecap':'round'});
if(pt.length<=45)for(const q of pt)tag('circle',{cx:q[0],cy:q[1],r:2.6,fill:col});
const mark=tag('line',{x1:0,x2:0,y1:10,y2:140,stroke:'#fff',opacity:0}),dot=tag('circle',{r:4.5,fill:'#fff',stroke:col,'stroke-width':2,opacity:0}),info=document.createElement('small');
const last=pt[pt.length-1];info.textContent='آخرین: '+fa(last[2])+' • بیشینه: '+fa(top)+' • میانگین: '+fa(have.reduce((x,y)=>x+y,0)/have.length)+' • برای دیدن هر روز لمس کنید';
s.onclick=s.onpointermove=e=>{const r=s.getBoundingClientRect(),x=(e.clientX-r.left)/r.width*320,q=pt.reduce((b,p)=>Math.abs(p[0]-x)<Math.abs(b[0]-x)?p:b);mark.setAttribute('x1',q[0]);mark.setAttribute('x2',q[0]);mark.setAttribute('opacity',.35);dot.setAttribute('cx',q[0]);dot.setAttribute('cy',q[1]);dot.setAttribute('opacity',1);info.textContent=date(q[3])+': '+fa(q[2])};
w.append(s,info);return w}
const baseDash=dash;
dash=function(){baseDash();
const box=(title)=>{const c=document.createElement('div');c.className='c';const b=document.createElement('b');b.textContent=title;c.append(b);s0.append(c);return c};
const btn=(c,t,f)=>{const b=document.createElement('button');b.textContent=t;b.onclick=f;c.append(b)};
const on=D.cfg.showCount!==false,a=box('👁 تعداد آنلاین در بازی: '+(on?'روشن':'خاموش'));a.append(document.createElement('br'));
btn(a,on?'خاموش کردن':'روشن کردن',()=>act('','showCount',!on));
const top=[...D.players].sort((x,y)=>(y.cups||0)-(x.cups||0)).slice(0,10),max=Math.max(1,...top.map(x=>x.cups||0)),ch=box('🏆 ده بازیکن برتر (جام)');
for(const x of top){const t=document.createElement('div');t.textContent=x.name+' — '+(x.cups||0);const bar=document.createElement('div');bar.className='bar';bar.style.width=(100*(x.cups||0)/max)+'%';ch.append(t,bar)}
const e=box('🧰 ابزار سریع');e.append(document.createElement('br'));
btn(e,'کپی فهرست بازیکنان (CSV)',()=>{const csv='name,code,cups,wins\\n'+D.players.map(x=>['"'+String(x.name).replace(/"/g,'""').replace(/^[=+@-]/,"'$&")+'"',x.code,x.cups||0,x.wins||0].join()).join('\\n');navigator.clipboard.writeText(csv).then(()=>toast('کپی شد'),()=>toast('کپی نشد',1))});
btn(e,'تازه‌سازی',()=>load());
const reg=D.players.filter(x=>x.gm).length,idle=D.players.filter(x=>!x.played&&!x.wins&&!x.cups),u=box('👥 وضعیت ثبت‌نام');
for(const l of ['با جیمیل: '+reg,'بدون ثبت‌نام: '+(D.players.length-reg),'بدون فعالیت (هیچ بازی آنلاین): '+idle.length]){const t=document.createElement('div');t.textContent=l;u.append(t)}
const dt=document.createElement('details'),sm=document.createElement('summary');sm.textContent='فهرست بدون فعالیت';dt.append(sm);
for(const x of idle.slice(0,200)){const t=document.createElement('div');t.textContent=x.name+' ('+x.code+')';dt.append(t)}u.append(dt);
for(const [k,n] of [['coins','💰 کل سکه‌ها'],['avg','⚖️ میانگین سکه']]){const c=box(n+' (روزانه)');const v=D.days.slice(-range).map(d=>d[k]);c.append(chart(k,dayLabels(v.length),v,k==='coins'?'#ffd166':'#ff8fa3'))}
coinReport(box);
s0.insertBefore(u,s0.children[1]||null);
btn(e,'🎨 تغییر رنگ پنل',()=>{localStorage.t=(+(localStorage.t||0)+1)%3;document.body.dataset.t=localStorage.t});
const d0=D.days[D.days.length-1]||{},d1=D.days[D.days.length-2]||{},rep=box('📋 گزارش امروز (نسبت به دیروز)');
const lines=[['بازی','games'],['بازدید','active'],['ثبت‌نام','born']].map(([n,k])=>{const x=d0[k]||0,y=d1[k]||0;return n+': '+x+'  '+(x>y?'▲ '+(x-y):x<y?'▼ '+(y-x):'— بدون تغییر')});
for(const l of lines){const t=document.createElement('div');t.textContent=l;rep.append(t)}
btn(rep,'کپی گزارش',()=>navigator.clipboard.writeText(lines.join('\\n')).then(()=>toast('کپی شد'),()=>toast('کپی نشد',1)));
document.body.dataset.t=localStorage.t||0;s0.insertBefore(rep,s0.children[1]||null);
};
if(localStorage.k)load()
</script></html>`;
