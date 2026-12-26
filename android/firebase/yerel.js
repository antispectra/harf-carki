/* Harf Çarkı — uygulama köprüsü. Yalnız Android uygulamasının içinde yüklenir; sitede hiç çalışmaz.
   Oyunun kullandığı tarayıcı özelliklerini (paylaşma, bildirim, ekranı açık tutma) Android karşılıklarına bağlar. */
(() => {
  const A = window.HCApp, durum = window.HC_DURUM; if (!A || !durum) return;
  let n = 0; const bekleyen = new Map(), olaylar = {};
  A.onmessage = e => {
    const m = JSON.parse(e.data);
    if (m.olay){ (olaylar[m.olay] || []).forEach(f => { try { f(m.veri); } catch(x){ console.warn(x); } }); return; }
    const b = bekleyen.get(m.id); if (!b) return; bekleyen.delete(m.id);
    if (m.hata) b[1](Object.assign(new Error(m.hata), { name:m.ad || 'Error', code:m.kod })); else b[0](m.sonuc);
  };
  const cagir = (is, veri) => new Promise((ok, no) => { const id = ++n; bekleyen.set(id, [ok, no]); A.postMessage(JSON.stringify({ id, is, veri:veri || {} })); });
  const dinle = (o, f) => (olaylar[o] = olaylar[o] || []).push(f);
  window.YEREL = { durum, cagir, dinle };
  const koy = (o, k, v) => Object.defineProperty(o, k, { configurable:true, get:() => v });

  // Paylaşma
  const b64 = f => new Promise((ok, no) => { const r = new FileReader(); r.onload = () => ok(String(r.result).split(',')[1]); r.onerror = no; r.readAsDataURL(f); });
  koy(navigator, 'canShare', () => true);
  koy(navigator, 'share', async d => { const f = (d.files || [])[0];
    await cagir('paylas', { metin:[d.text, d.url].filter(Boolean).join(' '), ...(f ? { dosya:await b64(f), ad:f.name, tur:f.type } : {}) }); });

  // Ekran açık kalsın
  koy(navigator, 'wakeLock', { request:async () => { cagir('uyanik', { acik:true }); const s = new EventTarget(); s.release = async () => { cagir('uyanik', { acik:false }); s.dispatchEvent(new Event('release')); }; return s; } });

  // Bildirim izni ve gösterme
  const goster = (baslik, o = {}) => cagir('bildirim', { title:baslik, body:o.body || '', tag:o.tag || 'genel', url:(o.data && o.data.url) || './', type:(o.data && o.data.type) || '',
    a1:(o.actions && o.actions[0] && o.actions[0].title) || '', a2:(o.actions && o.actions[1] && o.actions[1].title) || '' });
  class Bildirim { constructor(b, o){ goster(b, o); } static get permission(){ return durum.bildirim; } static async requestPermission(){ durum.bildirim = await cagir('bildirimIzni'); return durum.bildirim; } }
  Object.defineProperty(window, 'Notification', { configurable:true, writable:true, value:Bildirim });

  // Servis çalışanının yerini uygulama tutar
  const sw = new EventTarget(), kayit = { showNotification:goster, update:async () => {}, active:{ postMessage(m){
    if (m && m.iz === 'swv') setTimeout(() => sw.dispatchEvent(new MessageEvent('message', { data:{ iz:'swv', v:'uygulama ' + durum.surum, max:2 } })), 0);
    if (m && m.iz === 'testdm') goster(m.title, { body:m.body, tag:'dm-test', data:{ url:'./?dm=test', type:'dm' } }); } } };
  Object.assign(sw, { register:async () => kayit, ready:Promise.resolve(kayit), getRegistration:async () => kayit, controller:null });
  koy(navigator, 'serviceWorker', sw);
  dinle('git', url => { if (typeof handleNav === 'function') handleNav(url); });
  dinle('izin', v => { durum.bildirim = v; try { pushInit(); } catch(_){} });
})();
