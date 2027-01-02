// Saha senaryosu: 7 eszamanli saha kullanicisi (konum akisi + saha okumalari), 5 dk
import http from 'k6/http'
import { sleep } from 'k6'
import { BASE, jsonHeaders } from './lib.js'

export const options = {
  scenarios: {
    saha: {
      executor: 'constant-vus',
      exec: 'sahaAkisi',
      vus: 7,
      duration: '5m'
    }
  },
  thresholds: {
    http_req_failed: ['rate<0.01'],
    http_req_duration: ['p(95)<1000'],
    'http_req_duration{endpoint:POST /api/saha/konum}': ['p(95)<1200']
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

function konumGonder(token) {
  const enlem = 41.0 + Math.random() * 0.05
  const boylam = 28.9 + Math.random() * 0.05
  const govde = {
    enlem: enlem,
    boylam: boylam,
    dogruluk: 5,
    hiz: Math.random() < 0.3 ? Math.round(Math.random() * 40) : null,
    kaynak: 'PERIYODIK'
  }
  return http.post(`${BASE}/api/saha/konum`, JSON.stringify(govde), {
    headers: jsonHeaders(token),
    tags: { endpoint: 'POST /api/saha/konum' }
  })
}

export function setup() {
  const profil = http.get(`${BASE}/api/kullanicilar/giris/sirket-profili?kod=yuktesti`)
  const yanitCerez = profil.cookies && profil.cookies['XSRF-TOKEN']
  let xsrf = yanitCerez && yanitCerez.length ? yanitCerez[0].value : ''
  if (!xsrf) {
    const ham = (profil.headers && profil.headers['Set-Cookie']) ? String(profil.headers['Set-Cookie']) : ''
    const m = ham.match(/XSRF-TOKEN=([^;]+)/)
    xsrf = m ? m[1] : ''
  }
  const kullanicilar = ['yuksaha1', 'yuksaha2', 'yuksaha3', 'yuksaha4', 'yuksaha5', 'yuksaha6', 'yuksaha7']
  const tokenler = []
  let n = 0
  for (const k of kullanicilar) {
    n += 1
    const ip = '10.99.60.' + n
    tokenler.push(giris(k, 'Test1234!', xsrf, ip))
    sleep(0.25)
  }
  return { tokenler }
}

export function sahaAkisi(data) {
  const token = data.tokenler[(__VU - 1) % 7]
  const r = Math.random()
  if (r < 0.6) {
    konumGonder(token)
  } else if (r < 0.85) {
    http.get(`${BASE}/api/saha/ozet`, { headers: jsonHeaders(token), tags: { endpoint: 'GET /api/saha/ozet' } })
  } else {
    http.get(`${BASE}/api/saha/konumlar`, { headers: jsonHeaders(token), tags: { endpoint: 'GET /api/saha/konumlar' } })
  }
  // Gercek saha ritmi: ortalama 15 sn'de bir islem (8-22 sn)
  sleep(Math.random() * 14 + 8)
}
