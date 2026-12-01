// Open Peeps (CC0, Pablo Stanley) parçalarını uygulamanın okuyacağı tek bir JSON dosyasına aktarır.
// Çıktı: app/src/main/assets/characters/open_peeps_v1.json
//
// Yöntem: DiceBear'ın birleştirme şablonu, bilinen parçalar ve ayırt edici "nöbetçi" renklerle
// bir kez çalıştırılır; sonra bu parçalar ve renkler {{yer tutucu}} ile değiştirilir. Böylece
// uygulama, kütüphaneyi çalıştırmadan aynı birleştirmeyi Kotlin'de yapabilir.
import { createAvatar } from '@dicebear/core';
import * as openPeeps from '@dicebear/open-peeps';
import { head, face, facialHair, accessories } from './node_modules/@dicebear/open-peeps/lib/components/index.js';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../../..');
const OUT = path.join(ROOT, 'app/src/main/assets/characters/open_peeps_v1.json');

const NOBETCI = { skin: '#010203', clothing: '#040506', headContrast: '#070809' };
const colors = NOBETCI;
const yerTut = (s) => s
  .replaceAll(NOBETCI.skin, '{{skin}}')
  .replaceAll(NOBETCI.clothing, '{{clothing}}')
  .replaceAll(NOBETCI.headContrast, '{{hair}}');

const ORNEK = { head: 'afro', face: 'smile', facialHair: 'full', accessories: 'glasses' };
const tam = createAvatar(openPeeps, {
  seed: 'disa-aktar',
  head: [ORNEK.head], face: [ORNEK.face],
  facialHair: [ORNEK.facialHair], facialHairProbability: 100,
  accessories: [ORNEK.accessories], accessoriesProbability: 100,
  maskProbability: 0,
  skinColor: [NOBETCI.skin.slice(1)], clothingColor: [NOBETCI.clothing.slice(1)], headContrastColor: [NOBETCI.headContrast.slice(1)],
}).toString();

const parca = (grup, ad) => grup[ad]({}, colors);
let cerceve = tam;
for (const [yer, grup] of [['head', head], ['face', face], ['facialHair', facialHair], ['accessories', accessories]]) {
  const svg = parca(grup, ORNEK[yer]);
  if (!cerceve.includes(svg)) throw new Error(`Parça çerçevede bulunamadı: ${yer}`);
  cerceve = cerceve.replace(svg, `{{${yer}}}`);
}
// Lisans bilgisi metadata olarak kalır; maske kullanılmıyor (boş grup).
cerceve = yerTut(cerceve);
for (const r of Object.values(NOBETCI)) if (cerceve.includes(r)) throw new Error('Nöbetçi renk kaldı');

const grupAktar = (grup) => Object.fromEntries(Object.keys(grup).map((ad) => [ad, yerTut(parca(grup, ad))]));
const veri = {
  surum: 1,
  kaynak: 'Open Peeps by Pablo Stanley (https://www.openpeeps.com/) — CC0 1.0; DiceBear remix (design CC0, code MIT)',
  viewBox: '0 0 704 704',
  cerceve,
  parcalar: {
    head: grupAktar(head),
    face: grupAktar(face),
    facialHair: grupAktar(facialHair),
    accessories: grupAktar(accessories),
  },
  // Sade renkli paletler (ten, saç; kıyafet için pastel tonlar).
  palet: {
    skin: ['ffdbb4', 'edb98a', 'd08b5b', 'ae5d29', '694d3d'],
    hair: ['2c1b18', '4a312c', '724133', 'a55728', 'b58143', 'd6b370', 'ecdcbf', 'e8e1e1', 'f59797', 'c93305'],
    clothing: ['e78276', 'ffcf77', 'fdea6b', '78e185', '9ddadb', '8fa7df', 'e279c7', 'b9a7e8', 'f2b48f', 'a7c4a0'],
  },
};
fs.mkdirSync(path.dirname(OUT), { recursive: true });
fs.writeFileSync(OUT, JSON.stringify(veri));
console.log(`yazıldı: ${path.relative(ROOT, OUT)} (${(fs.statSync(OUT).size / 1024).toFixed(0)} KB)`,
  Object.fromEntries(Object.entries(veri.parcalar).map(([k, v]) => [k, Object.keys(v).length])));
