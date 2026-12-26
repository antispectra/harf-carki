// Emülatördeki uygulamanın içine bakar (yalnız geliştirici derlemesinde). Canlı veritabanına yazmaz, giriş yapmaz.
import { execSync } from 'child_process';
import { writeFileSync } from 'fs';
const H = 'io.github.harfcarki.app', w = t => new Promise(r => setTimeout(r, t));
const adb = k => { try { return execSync('adb ' + k, { encoding:'utf8', stdio:['ignore', 'pipe', 'pipe'], maxBuffer:5e7 }).trim(); } catch (e){ return 'HATA ' + String(e.stderr || e.message).slice(0, 200); } };
const foto = ad => { try { writeFileSync(`cikti/${ad}.png`, execSync('adb exec-out screencap -p', { maxBuffer:5e7 })); } catch (e){ console.log('foto', e.message); } };
const ust = () => (adb('shell dumpsys activity activities').match(/topResumedActivity=.*?\s(\S+\/\S+)/) || [])[1];
let hata = 0; const bak = (ad, ok, ek = '') => { console.log((ok ? '✓ ' : '✗ ') + ad + (ek === '' ? '' : '  →  ' + ek)); if (!ok) hata++; };
let ws, n = 0; const W = new Map();
async function baglan(){
  for (let i = 0; i < 40; i++){ const p = adb('shell pidof ' + H); if (/^\d+$/.test(p)){ adb(`forward tcp:9333 localabstract:webview_devtools_remote_${p}`);
      try { const s = (await (await fetch('http://127.0.0.1:9333/json')).json()).find(x => x.type === 'page'); if (s){ ws = new WebSocket(s.webSocketDebuggerUrl); await new Promise((a, b) => { ws.onopen = a; ws.onerror = b; }); ws.onmessage = e => { const m = JSON.parse(e.data); if (W.has(m.id)){ W.get(m.id)(m); W.delete(m.id); } }; return s.url; } } catch {} }
    await w(1500); }
  throw new Error('sayfaya bağlanılamadı');
}
const S = f => Promise.race([new Promise(r => { const id = ++n; W.set(id, m => r(m.result?.exceptionDetails ? 'HATA ' + (m.result.exceptionDetails.exception?.description || '').slice(0, 200) : m.result?.result?.value));
  ws.send(JSON.stringify({ id, method:'Runtime.evaluate', params:{ expression:`(${f})()`, awaitPromise:true, returnByValue:true, userGesture:true } })); }), w(15000).then(() => 'ZAMAN AŞIMI')]);

adb('logcat -c'); adb(`shell am start -n ${H}/.PermActivity`); await w(5000); foto('1-izin'); bak('İzin ekranı açılıyor', /PermActivity/.test(ust() || ''), ust());
adb(`shell am start -n ${H}/.MainActivity`); const u = await baglan(); await w(6000); foto('2-oyun');
bak('Oyun uygulamanın içinde açılıyor', /MainActivity/.test(ust() || ''), ust() + ' ' + u);
bak('Köprü ve paket', await S(() => !!window.YEREL && document.title === 'Harf Çarkı'), await S(() => JSON.stringify(YEREL.durum)));
{ const t0 = Date.now(); let ok = false; while (!ok && Date.now() - t0 < 45000){ ok = await S(() => fbReady && !!FB && !!FB.M) === true; if (!ok) await w(500); }
  bak('Hesap bağlantısı hazır', ok, ((Date.now() - t0) / 1000 + 6).toFixed(1) + ' sn');
  console.log('  ağ:', await S(async () => { const o = []; for (const u of ['https://identitytoolkit.googleapis.com/', 'https://firestore.googleapis.com/', 'https://www.gstatic.com/generate_204']){ const t = performance.now(); try { await fetch(u, { mode:'no-cors' }); o.push(new URL(u).hostname + ' ' + Math.round(performance.now() - t) + 'ms'); } catch (e){ o.push(new URL(u).hostname + ' ' + e.message); } } return o.join(', '); }));
  console.log('  isim listesi:', await S(async () => { try { const d = await FB.F.getDoc(FB.F.doc(FB.db, 'config', 'names')); return 'geldi ' + d.exists(); } catch (e){ return e.code || e.message; } })); }
bak('Sözlük', await S(() => NAMESET.tr.size > 1000), await S(() => NAMESET.tr.size + ' isim'));
bak('Servis çalışanı yok', await S(() => navigator.serviceWorker.controller === null));
console.log('  sürüm yazısı:', await S(() => document.getElementById('appVer').textContent), '| ekran', await S(() => innerWidth + 'x' + innerHeight), '| motor', await S(() => (navigator.userAgent.match(/Chrome\/[\d.]+/) || [])[0]));
await S(() => { try { closeTut(); } catch {} }); await w(500); await S(() => { openSettings(); }); await w(1200); foto('3-ayarlar');
adb('shell input keyevent 4'); await w(1200); bak('Geri: ayarlar kapanır, uygulama kalır', await S(() => navTop() === null) && /MainActivity/.test(ust() || ''));
adb('shell input keyevent 4'); await w(1500); bak('Geri: ana ekrandan çıkar', !/harfcarki/.test(ust() || ''), ust());
adb(`shell am start -a android.intent.action.VIEW -d 'https://harfcarki.github.io/?oda=ABC234' ${H}`); await w(2500); bak('Davet linki uygulamada açılır', await S(() => linkRoom === 'ABC234') || /MainActivity/.test(ust() || ''), await S(() => String(linkRoom)));
bak('Bildirim izni', await S(() => Notification.permission) === 'granted', await S(() => Notification.permission));
await S(() => { document.getElementById('testDm').onclick(); }); await w(2500); const b = adb('shell dumpsys notification --noredact'); bak('Mesaj bildirimi ve düğmeleri', /deneme mesaj bildirimidir/.test(b) && /Cevapla/.test(b) && /Okundu olarak/.test(b));
adb('shell cmd statusbar expand-notifications'); await w(1500); foto('4-bildirim'); adb('shell cmd statusbar collapse');
const tok = await S(async () => { try { const t = await FB.M.getToken(FB.M.getMessaging()); return t ? 'alındı (' + t.length + ' harf)' : 'boş'; } catch (e){ return 'hata: ' + e.message; } }); bak('Bildirim kaydı (FCM)', /alındı/.test(tok), tok);
bak('Mikrofon', await S(async () => { const s = await navigator.mediaDevices.getUserMedia({ audio:true }); const r = new MediaRecorder(s).mimeType; s.getTracks().forEach(t => t.stop()); return r; }).then(r => { console.log('  ', r); return !/HATA|ZAMAN/.test(String(r)); }));
bak('Ekran açık kalıyor', await S(async () => { await keepAwake(true); return !!wakeLock; }) === true && /KEEP_SCREEN_ON/.test(adb('shell dumpsys window windows')));
await S(() => { updCheck(); }); await w(6000); console.log('  güncelleme:', await S(() => document.getElementById('updMsg').textContent + ' [' + UPD.st + ']'));
await S(() => { navigator.share({ text:'deneme', files:[new File(['x'], 'a.png', { type:'image/png' })] }); }); await w(2500); foto('5-paylas'); bak('Paylaşma penceresi', !/harfcarki.*MainActivity/.test(ust() || ''), ust()); adb('shell input keyevent 4'); await w(1000);
console.log('  Google hata kodu:', await S(() => Promise.race([YEREL.cagir('google').then(() => 'kimlik geldi', e => e.name + ' / ' + e.code + ' / ' + e.message), new Promise(r => setTimeout(() => r('pencere açık bekliyor'), 7000))]))); console.log('  ekrandaki:', ust()); foto('6-google-pencere'); adb('shell input keyevent 4'); await w(800);
await S(() => { document.getElementById('gSign') && (document.getElementById('aCons').checked = true, document.getElementById('gSign').onclick()); }); await w(5000); foto('6-google'); console.log('  Google giriş ekranı:', ust(), '|', await S(() => document.getElementById('aMsg').textContent));
adb('shell input keyevent 4'); await w(800); adb('shell svc wifi disable'); adb('shell svc data disable'); adb(`shell am force-stop ${H}`); await w(1000); adb(`shell am start -n ${H}/.MainActivity`); await baglan(); await w(5000);
bak('İnternetsiz açılıyor', await S(() => document.title === 'Harf Çarkı' && NAMESET.tr.size > 1000)); foto('7-internetsiz');
const c = adb('logcat -d -b crash'); bak('Çökme yok', !/harfcarki|FATAL EXCEPTION/.test(c), c.split('\n').filter(x => /FATAL|Caused|signal/.test(x)).slice(0, 5).join(' | '));
console.log(adb('logcat -d').split('\n').filter(x => /chromium.*CONSOLE.*(Uncaught|Error)/.test(x)).slice(0, 8).map(x => x.slice(0, 260)).join('\n'));
console.log(hata ? `\n${hata} kontrol geçmedi` : '\nHepsi geçti'); process.exit(hata ? 1 : 0);
