/**
 * Axios istek interceptor'u icin secili sube basligi (X-Sube-Id).
 *
 * Pinia store ile api client arasindaki dairesel bagimliligi onlemek icin
 * aktif baslik burada tutulur. `subeStore` yukleme/secim sonrasi gunceller;
 * "Tum Subeler" modunda deger null olur ve baslik gonderilmez.
 */
let aktifSubeBasligi = null

export function subeBasligiAyarla(deger) {
  if (deger === null || deger === undefined || deger === '') {
    aktifSubeBasligi = null
    return
  }
  aktifSubeBasligi = String(deger)
}

export function subeBasligiOku() {
  return aktifSubeBasligi
}

export function subeBasligiSifirla() {
  aktifSubeBasligi = null
}
