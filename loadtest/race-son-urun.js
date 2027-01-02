// Yarış testi: iki satıcı aynı son ürünü aynı anda satmaya çalışır.
// Miktarı 1 olan ürün, iki gerçek eşzamanlı satış isteği; tam bir tanesi başarılı olmalı.
import http from 'k6/http'
import { check, sleep } from 'k6'
import { BASE, jsonHeaders, ornekIdler } from './lib.js'

export const options = {
  vus: 1,
  iterations: 1
}

function giris(user, pass) {
  const csrfYanit = http.get(`${BASE}/api/kullanicilar/giris/sirket-profili?kod=yuktesti`)
  const xsrfCerez = csrfYanit.cookies && csrfYanit.cookies['XSRF-TOKEN']
  const xsrf = xsrfCerez && xsrfCerez.length ? xsrfCerez[0].value : ''
  const r = http.post(`${BASE}/api/kullanicilar/giris`,
    JSON.stringify({ username: user, password: pass }),
    { headers: { 'Content-Type': 'application/json', 'X-XSRF-TOKEN': xsrf } })
  if (r.status !== 200) throw new Error(`Giris basarisiz: ${r.status} ${r.body}`)
  const j = r.json()
  if (j.token) return j.token
  const r2 = http.post(`${BASE}/api/kullanicilar/giris-sirket`,
    JSON.stringify({ girisToken: j.girisToken, sirketId: 5 }),
    { headers: { 'Content-Type': 'application/json', 'X-XSRF-TOKEN': xsrf } })
  if (r2.status !== 200) throw new Error(`Sirket secimi basarisiz: ${r2.status} ${r2.body}`)
  const jwtCerez = r2.cookies && r2.cookies.jwt
  if (jwtCerez && jwtCerez.length) return jwtCerez[0].value
  const govde = r2.json()
  if (govde.token) return govde.token
  throw new Error('Giris tokeni bulunamadi')
}

export function setup() {
  const token = giris('admin_test', 'Test1234!')
  const h = jsonHeaders(token)
  const idler = ornekIdler(token)
  const stokGovde = {
    ad: 'Yaris Son Urun',
    stokKodu: 'YARIS-' + Date.now(),
    barkod: String(Date.now()),
    birim: 'ADET',
    fiyat: 50,
    miktar: 1,
    kdvOrani: 20
  }
  const sr = http.post(`${BASE}/api/stoklar`, JSON.stringify(stokGovde), { headers: h })
  if (sr.status !== 201 && sr.status !== 200) throw new Error(`Stok olusturulamadi: ${sr.status} ${sr.body}`)
  const stokId = sr.json().id
  console.log(`Yaris urunu olusturuldu: stokId=${stokId}, miktar=1`)
  return { token, cariId: idler.cariId, stokId }
}

export default function (data) {
  const govde = {
    tarih: new Date().toISOString().slice(0, 10),
    tur: 'SATIS',
    durum: 'KESILDI',
    cariHesapId: data.cariId,
    kalemler: [{
      aciklama: 'Yaris testi satislar',
      adet: 1,
      birimFiyat: 50,
      kdvOrani: 20,
      stokId: data.stokId,
      tutar: 50
    }]
  }
  const h = jsonHeaders(data.token)
  const istekler = []
  for (let i = 0; i < 2; i++) {
    istekler.push({
      method: 'POST',
      url: `${BASE}/api/faturalar`,
      body: JSON.stringify(govde),
      params: { headers: h, tags: { endpoint: 'yaris-satis' }, responseCallback: http.expectedStatuses(200, 201, 400, 409) }
    })
  }
  const sonuclar = http.batch(istekler)
  const detaylar = sonuclar.map((r) => ({ durum: r.status, govde: r.body ? r.body.slice(0, 160) : '' }))
  let basarili = 0
  sonuclar.forEach((r) => { if (r.status === 200 || r.status === 201) basarili++ })

  sleep(0.3)
  const stok = http.get(`${BASE}/api/stoklar/${data.stokId}`, { headers: h })
  const kalan = stok.status === 200 ? Number(stok.json().miktar) : null

  console.log(`YARIS sonuc: satis1=${detaylar[0].durum} (${detaylar[0].govde}), satis2=${detaylar[1].durum} (${detaylar[1].govde})`)
  console.log(`YARIS kalan stok=${kalan}, basarili islem=${basarili}`)

  check(basarili, { 'tam olarak 1 satis basarili': (n) => n === 1 })
  check(kalan, { 'stok 0 kaldi (negatif degil)': (m) => m === 0 })
}
