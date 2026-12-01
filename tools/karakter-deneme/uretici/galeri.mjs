// Open Peeps (CC0) ön deneme: karakterleri parametrelerden üretip bir HTML galerisi yazar.
// Aynı parametreler → her zaman aynı karakter. Ağ bağlantısı kullanmaz.
import { createAvatar } from '@dicebear/core';
import * as openPeeps from '@dicebear/open-peeps';
import fs from 'node:fs';

// "Sade renkli" palet: yumuşak, pastel kıyafet ve arka plan renkleri.
const K = { mavi: '8fa7df', yesil: '78e185', sari: 'ffcf77', pembe: 'e279c7', mercan: 'e78276', turkuaz: '9ddadb', limon: 'fdea6b' };
const SAC = { siyah: '2c1b18', kahve: '4a312c', kumral: '724133', kizil: 'a55728', sari: 'd6b370', gri: 'e8e1e1' };
const TEN = { acik: 'ffdbb4', bugday: 'edb98a', esmer: 'd08b5b', koyu: 'ae5d29', cokKoyu: '694d3d' };

function karakter(p, face) {
  return createAvatar(openPeeps, {
    seed: 'sabit',
    head: [p.head], face: [face ?? p.face],
    facialHair: p.facialHair ? [p.facialHair] : [], facialHairProbability: p.facialHair ? 100 : 0,
    accessories: p.accessories ? [p.accessories] : [], accessoriesProbability: p.accessories ? 100 : 0,
    maskProbability: 0,
    skinColor: [p.skin], headContrastColor: [p.hair], clothingColor: [p.clothing],
    backgroundColor: [p.bg ?? 'f4efe6'],
  }).toString();
}

// Uydurma arşivdeki kişiler — yazılı tariften elle seçilmiş parametreler (ileride bu seçimi Claude yapacak).
const kisiler = [
  { ad: 'Sen', tarif: 'Kısa kahverengi saçlı, genç, mavi kazak', head: 'shortCombover', face: 'smile', skin: TEN.bugday, hair: SAC.kahve, clothing: K.mavi },
  { ad: 'Annem', tarif: 'Gri topuz saçlı, gözlüklü, sıcak gülüşlü', head: 'grayBun', face: 'lovingGrin1', accessories: 'glasses', skin: TEN.acik, hair: SAC.gri, clothing: K.mercan },
  { ad: 'Babam', tarif: 'Kısa gri saçlı, bıyıklı, sakin', head: 'grayShort', face: 'calm', facialHair: 'moustache1', skin: TEN.bugday, hair: SAC.gri, clothing: K.yesil },
  { ad: 'Ayşe', tarif: 'Uzun kıvırcık kızıl saçlı, neşeli', head: 'longCurly', face: 'smileBig', skin: TEN.acik, hair: SAC.kizil, clothing: K.sari },
  { ad: 'Elif', tarif: 'Başörtülü, gözlüklü, düşünceli', head: 'hijab', face: 'explaining', accessories: 'glasses2', skin: TEN.bugday, hair: SAC.siyah, clothing: K.turkuaz },
  { ad: 'Mehmet', tarif: 'Kısa siyah saçlı, sakallı', head: 'short2', face: 'serious', facialHair: 'full', skin: TEN.esmer, hair: SAC.siyah, clothing: K.pembe },
];

const ifadeler = [['smile', 'Gülümsüyor'], ['smileBig', 'Çok mutlu'], ['awe', 'Şaşkın'], ['concerned', 'Endişeli'], ['tired', 'Yorgun'], ['eyesClosed', 'Gözler kapalı']];

const kart = (svg, alt, ust = '') =>
  `<figure>${svg}<figcaption><b>${ust}</b>${alt ? `<span>${alt}</span>` : ''}</figcaption></figure>`;

const ayse = kisiler[3];
const html = `<!doctype html><html lang="tr"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Karakter Ön Deneme</title>
<style>
:root{--bg:#faf7f2;--kart:#fff;--yazi:#2b2722;--soluk:#7a7268;--cizgi:#e8e1d6}
@media (prefers-color-scheme:dark){:root:not([data-theme="light"]){--bg:#1b1a19;--kart:#262422;--yazi:#efe9e1;--soluk:#a59d92;--cizgi:#3a3632}}
body{margin:0;background:var(--bg);color:var(--yazi);font:15px/1.5 system-ui,"Segoe UI",sans-serif}
main{max-width:1100px;margin:0 auto;padding:24px 16px 60px}
h1{margin:0 0 4px;font-size:24px} h2{margin:28px 0 10px;font-size:18px} p.alt{color:var(--soluk);margin:0 0 8px}
.izgara{display:grid;grid-template-columns:repeat(auto-fill,minmax(150px,1fr));gap:12px}
figure{margin:0;background:var(--kart);border:1px solid var(--cizgi);border-radius:16px;padding:10px;text-align:center}
figure svg{width:100%;height:auto;border-radius:12px;display:block}
figcaption{margin-top:6px;font-size:13px} figcaption b{display:block} figcaption span{color:var(--soluk)}
.canli svg{animation:nefes 3.2s ease-in-out infinite;transform-origin:50% 100%}
@keyframes nefes{0%,100%{transform:translateY(0) scale(1)}50%{transform:translateY(-1.5%) scale(1.012)}}
.kirp{position:relative} .kirp .b{position:absolute;inset:10px 10px auto 10px;opacity:0;animation:kirp 4s steps(1) infinite}
@keyframes kirp{0%,92%{opacity:0}93%,97%{opacity:1}98%,100%{opacity:0}}
</style></head><body><main>
<h1>Karakter sistemi · ön deneme</h1>
<p class="alt">Open Peeps (Pablo Stanley, CC0) · sade renkli · tümü bu bilgisayarda, parametrelerden üretildi. Aynı parametreler her seferinde aynı karakteri verir.</p>

<h2>1. Uydurma arşivdeki kişiler (yazılı tariften)</h2>
<div class="izgara">${kisiler.map(k => kart(karakter(k), k.tarif, k.ad)).join('')}</div>

<h2>2. Aynı karakter, farklı ifadeler (Ayşe)</h2>
<p class="alt">Saç, ten, kıyafet sabit; yalnızca yüz değişiyor. Sahnelerde duyguyu bu şekilde göstereceğiz.</p>
<div class="izgara">${ifadeler.map(([f, ad]) => kart(karakter(ayse, f), '', ad)).join('')}</div>

<h2>3. Canlılık denemesi: nefes + göz kırpma</h2>
<p class="alt">Uygulamada bu hareketler Compose ile yapılacak; burada fikir vermesi için tarayıcıda canlandırıldı.</p>
<div class="izgara">${kisiler.slice(0, 4).map(k =>
  `<figure class="canli kirp">${karakter(k)}<div class="b">${karakter(k, 'eyesClosed')}</div><figcaption><b>${k.ad}</b></figcaption></figure>`).join('')}</div>

<h2>4. Renk seçenekleri (Babam)</h2>
<p class="alt">5 ten rengi · saç rengi · istenen herhangi bir kıyafet rengi.</p>
<div class="izgara">${Object.entries(TEN).map(([ad, t], i) => kart(karakter({ ...kisiler[2], skin: t, clothing: Object.values(K)[i] }), '', ad)).join('')}</div>
</main></body></html>`;

fs.writeFileSync(new URL('../galeri.html', import.meta.url), html);
console.log('galeri.html yazıldı');
