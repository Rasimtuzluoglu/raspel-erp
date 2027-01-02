// Ofis senaryosu: 5 eszamanli gercekci kullanici (karisik okuma/yazma), 5 dk
import http from 'k6/http'
import { sleep } from 'k6'
import { BASE, jsonHeaders, okumaKarisi, barkodAra, ornekIdler } from './lib.js'

export const options = {
  scenarios: {
    ofis: {
      executor: 'constant-vus',
      exec: 'ofisAkisi',
      vus: 5,
      duration: '5m'
    }
  },
  thresholds: {
    http_req_failed: ['rate<0.01'],
    http_req_duration: ['p(95)<1000', 'p(99)<2000'],
    'http_req_duration{endpoint:POST /api/faturalar}': ['p(95)<1500']
  }
}

function giris(user, pass, xsrf, ip) {
  const basliklar = { 'Content-Type': 'application/json', 'X-XSRF-TOKEN': xsrf, 'X-Forwarded-For': ip }
  const r = http.post(`${BASE}/api/kullanicilar/giris`,
    JSON.stringify({ username: user, password: pass }),
    { headers: basliklar })
  if (r.status !== 200) throw new Error(`Giris basarisiz: ${user} ${r.status} ${r.body}`)
  const j = r.json()
  if (j.token) return j.token
  const r2 = http.post(`${BASE}/api/kullanicilar/giris-sirket`,
    JSON.stringify({ girisToken: j.girisToken, sirketId: 5 }),
    { headers: basliklar })
  if (r2.status !== 200) throw new Error(`Sirket secimi basarisiz: ${user} ${r2.status} ${r2.body}`)
  const jwtCerez = r2.cookies && r2.cookies.jwt
  if (jwtCerez && jwtCerez.length) return jwtCerez[0].value
  const govde = r2.json()
  if (govde.token) return govde.token
  throw new Error(`Giris tokeni bulunamadi: ${user}`)
}

function satis(data) {
  const kalemler = [{
    aciklama: 'Ofis yuk testi kalemi',
    adet: 1,
    birimFiyat: 100,
    kdvOrani: 20,
    stokId: data.stokId,
    tutar: 100
  }]
  const govde = {
    tarih: new Date().toISOString().slice(0, 10),
    tur: 'SATIS',
    durum: 'KESILDI',
    cariHesapId: data.cariId,
    kalemler: kalemler
  }
  return http.post(`${BASE}/api/faturalar`, JSON.stringify(govde), {
    headers: jsonHeaders(data.token),
    tags: { endpoint: 'POST /api/faturalar' }
  })
}

export function setup() {
  // Tek XSRF cifti tum girislere yeter (cerez kavanozu paylasilmaz).
  const profil = http.get(`${BASE}/api/kullanicilar/giris/sirket-profili?kod=yuktesti`)
  const yanitCerez = profil.cookies && profil.cookies['XSRF-TOKEN']
  let xsrf = yanitCerez && yanitCerez.length ? yanitCerez[0].value : ''
  if (!xsrf) {
    const ham = (profil.headers && profil.headers['Set-Cookie']) ? String(profil.headers['Set-Cookie']) : ''
    const m = ham.match(/XSRF-TOKEN=([^;]+)/)
    xsrf = m ? m[1] : ''
  }
  const kullanicilar = ['yukofis1', 'yukofis2', 'yukofis3', 'yukofis4', 'yukofis5']
  const tokenler = []
  let n = 0
  for (const k of kullanicilar) {
    n += 1
    const ip = '10.99.50.' + n
    tokenler.push(giris(k, 'Test1234!', xsrf, ip))
    sleep(0.25)
  }
  const ip = '10.99.50.99'
  const adminToken = giris('admin_test', 'Test1234!', xsrf, ip)
  const idler = ornekIdler(adminToken)
  if (!idler.cariId || !idler.stokId) throw new Error('Test sirketinde cari/stok bulunamadi')
  return { tokenler, cariId: idler.cariId, stokId: idler.stokId }
}

export function ofisAkisi(data) {
  const token = data.tokenler[(__VU - 1) % 5]
  if (Math.random() < 0.3) {
    satis({ token, cariId: data.cariId, stokId: data.stokId })
  } else {
    okumaKarisi(token)
    if (Math.random() < 0.4) {
      try {
        barkodAra(token)
      } catch (e) {
        // barkod arama 404 olabilir; yuk profilinde onemli degil
      }
    }
  }
  sleep(Math.random() * 2 + 0.8)
}
