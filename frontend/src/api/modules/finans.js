import { apiClient } from '../client.js'
import { idempotencyAnahtari } from '../idempotency.js'

export const bankaAPI = {
  getAll(params = { size: 500 }, config = {}) {
    return apiClient.get('/bankalar', { ...config, params })
  },
  ozet() {
    return apiClient.get('/bankalar/ozet')
  },
  getById(id) {
    return apiClient.get(`/bankalar/${id}`)
  },
  create(data) {
    return apiClient.post('/bankalar', data)
  },
  update(id, data) {
    return apiClient.put(`/bankalar/${id}`, data)
  },
  delete(id) {
    return apiClient.delete(`/bankalar/${id}`)
  },
  /**
   * Manuel banka hareketi ekler (borc/alacaktan tam biri > 0).
   * Dovizli bankada borc/alacak hesap para birimindedir; opsiyonel `kur`
   * gonderilmezse islem tarihi kuru kullanilir.
   */
  addHareket(bankaId, data) {
    return apiClient.post(`/bankalar/${bankaId}/hareketler`, data)
  },
  /** Yalnizca manuel banka hareketini siler. */
  deleteHareket(bankaId, hareketId) {
    return apiClient.delete(`/bankalar/${bankaId}/hareketler/${hareketId}`)
  }
}

export const bankaMutabakatAPI = {
  listele(bankaId, params) {
    return apiClient.get(`/bankalar/${bankaId}/mutabakat`, { params })
  },
  yukle(bankaId, dosya) {
    const formData = new FormData()
    formData.append('dosya', dosya)
    return apiClient.post(`/bankalar/${bankaId}/mutabakat/yukle`, formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  },
  otomatikEslestir(bankaId) {
    return apiClient.post(`/bankalar/${bankaId}/mutabakat/otomatik-eslestir`)
  },
  eslestir(bankaId, hareketId, faturaId) {
    return apiClient.post(`/bankalar/${bankaId}/mutabakat/${hareketId}/eslestir/${faturaId}`)
  },
  eslestirmeyiKaldir(bankaId, hareketId) {
    return apiClient.post(`/bankalar/${bankaId}/mutabakat/${hareketId}/eslestirmeyi-kaldir`)
  },
  /** Islenmemis ekstre satirini cari/masraf/gelir/virman olarak isler. */
  isle(bankaId, hareketId, data) {
    return apiClient.post(`/bankalar/${bankaId}/mutabakat/${hareketId}/isle`, data)
  },
  /** Islenmis ekstre satirinin islemini geri alir. */
  islemGeriAl(bankaId, hareketId) {
    return apiClient.post(`/bankalar/${bankaId}/mutabakat/${hareketId}/islem-geri-al`)
  },
  sil(bankaId) {
    return apiClient.delete(`/bankalar/${bankaId}/mutabakat`)
  }
}

export const kasaAPI = {
  getAll(params = { size: 500 }, config = {}) {
    return apiClient.get('/kasalar', { ...config, params })
  },
  ozet() {
    return apiClient.get('/kasalar/ozet')
  },
  getById(id) {
    return apiClient.get(`/kasalar/${id}`)
  },
  create(data) {
    return apiClient.post('/kasalar', data)
  },
  update(id, data) {
    return apiClient.put(`/kasalar/${id}`, data)
  },
  delete(id) {
    return apiClient.delete(`/kasalar/${id}`)
  },
  getHareketler(id) {
    return apiClient.get(`/kasalar/${id}/hareketler`)
  },
  /** Dovizli kasada `tutar` hesap para birimindedir; opsiyonel `kur` gonderilebilir. */
  addHareket(id, data) {
    return apiClient.post(`/kasalar/${id}/hareketler`, data)
  },
  deleteHareket(hareketId) {
    return apiClient.delete(`/kasalar/hareketler/${hareketId}`)
  },
  aktar(data) {
    return apiClient.post('/kasalar/aktar', data)
  },
  bankayaAktar(data) {
    return apiClient.post('/kasalar/bankaya-aktar', data)
  },
  bankadanAktar(data) {
    return apiClient.post('/kasalar/bankadan-aktar', data)
  },
  gunSonu(params = {}) {
    return apiClient.get('/kasalar/gun-sonu', { params })
  },
  getAllKasalar() {
    return apiClient.get('/kasalar', { params: { size: 500 } })
  }
}

export const butceAPI = {  getAll(params = { size: 500 }) {
    return apiClient.get('/butceler', { params })
  },
  filtreli(params = {}) {
    return apiClient.get('/butceler/filtreli', { params })
  },
  ozet(params = {}) {
    return apiClient.get('/butceler/ozet', { params })
  },
  kategoriler(params = {}) {
    return apiClient.get('/butceler/kategoriler', { params })
  },
  gerceklesen(params = {}) {
    return apiClient.get('/butceler/gerceklesen', { params })
  },
  gerceklesenPdf(params = {}) {
    return apiClient.get('/butceler/gerceklesen/pdf', { params, responseType: 'blob' })
  },
  matris(params = {}) {
    return apiClient.get('/butceler/matris', { params })
  },
  kopyala(data) {
    return apiClient.post('/butceler/kopyala', data)
  },
  onayBekleyen(params = {}) {
    return apiClient.get('/butceler/onay-bekleyen', { params })
  },
  onayla(id) {
    return apiClient.put(`/butceler/${id}/onayla`)
  },
  reddet(id, gerekce) {
    return apiClient.put(`/butceler/${id}/reddet`, { gerekce })
  },
  revizyonlar(id) {
    return apiClient.get(`/butceler/${id}/revizyonlar`)
  },
  getById(id) {
    return apiClient.get(`/butceler/${id}`)
  },
  create(data) {
    return apiClient.post('/butceler', data)
  },
  update(id, data) {
    return apiClient.put(`/butceler/${id}`, data)
  },
  delete(id) {
    return apiClient.delete(`/butceler/${id}`)
  }
}

export const masrafAPI = {
  getAll(params = { size: 500 }) {
    return apiClient.get('/masraflar', { params })
  },
  ozet() {
    return apiClient.get('/masraflar/ozet')
  },
  filtreli(params) {
    return apiClient.get('/masraflar/filtreli', { params })
  },
  /** Masraf merkezi bazli rapor: baslangic/bitis (YYYY-MM-DD). */
  masrafMerkeziRaporu(params = {}) {
    return apiClient.get('/masraflar/masraf-merkezi', { params })
  },
  getById(id) {
    return apiClient.get(`/masraflar/${id}`)
  },
  create(data) {
    return apiClient.post('/masraflar', data)
  },
  update(id, data) {
    return apiClient.put(`/masraflar/${id}`, data)
  },
  delete(id) {
    return apiClient.delete(`/masraflar/${id}`)
  }
}

export const cekSenetAPI = {
  getAll(params) {
    return apiClient.get('/cek-senet', { params })
  },
  /** Sunucu tarafı filtreli/sayfalı liste: q, tur, durum, cariId, baslangic, bitis, vadeAralik, minTutar, protesto, page, size, sort. */
  filtreli(params = {}) {
    return apiClient.get('/cek-senet/filtreli', { params })
  },
  /** Portföy KPI özeti (adet + tutar kırılımı). */
  ozet(params = {}) {
    return apiClient.get('/cek-senet/ozet', { params })
  },
  /** Gün bazlı vade takvimi; aralık en fazla 62 gün olabilir. */
  takvim(params = {}) {
    return apiClient.get('/cek-senet/takvim', { params })
  },
  getById(id) {
    return apiClient.get(`/cek-senet/${id}`)
  },
  create(data) {
    return apiClient.post('/cek-senet', data)
  },
  update(id, data) {
    return apiClient.put(`/cek-senet/${id}`, data)
  },
  /** Geriye uyum: string durum veya { durum, kasaId, bankaId, faturaId } nesnesi kabul eder. */
  durumGuncelle(id, durum) {
    const govde = typeof durum === 'string' ? { durum } : (durum || {})
    return apiClient.put(`/cek-senet/${id}/durum`, govde)
  },
  /** Tahsilatı gerekçeyle geri al (yalnız TAHSIL_EDILDI). */
  tahsilIptal(id, gerekce) {
    return apiClient.post(`/cek-senet/${id}/tahsil-iptal`, { gerekce })
  },
  /** Çek/senedi cariye ciro et. */
  ciro(id, data) {
    return apiClient.post(`/cek-senet/${id}/ciro`, data)
  },
  /** Ciro iadesi: CIRO_EDILDI -> IADE. */
  ciroIade(id) {
    return apiClient.post(`/cek-senet/${id}/ciro-iade`)
  },
  /** İade alınan çek/senedi portföye geri al. */
  iadeAl(id) {
    return apiClient.post(`/cek-senet/${id}/iade-al`)
  },
  /** Teminata ver. */
  teminat(id, aciklama) {
    return apiClient.post(`/cek-senet/${id}/teminat`, { aciklama })
  },
  /** Teminat iadesi: TEMINATTA -> PORTFOY. */
  teminatIade(id) {
    return apiClient.post(`/cek-senet/${id}/teminat-iade`)
  },
  /** Protesto et (terminal durum). */
  protesto(id, aciklama) {
    return apiClient.post(`/cek-senet/${id}/protesto`, { aciklama })
  },
  delete(id) {
    return apiClient.delete(`/cek-senet/${id}`)
  }
}

export const virmanAPI = {
  /** Sunucu taraflı filtreli/sayfalı virman listesi: q, tur, durum, baslangic, bitis, page, size. */
  liste(params = {}) {
    return apiClient.get('/virman', { params })
  },
  /** Virman KPI özeti (adet + tutar kırılımı). */
  ozet() {
    return apiClient.get('/virman/ozet')
  },
  /** Yeni virman oluşturur (201 döner). */
  olustur(data) {
    return apiClient.post('/virman', data)
  },
  /** Virmanı gerekçeyle iptal eder; data: { gerekce }. */
  iptal(id, data) {
    return apiClient.post(`/virman/${id}/iptal`, data)
  }
}

export const avansAPI = {
  /** Avans listesi + KPI ozeti: cariId, q. */
  ozet(params = {}) {
    return apiClient.get('/avanslar', { params })
  },
  /** Avans mahsup gecmisi (cariId filtreli). */
  mahsuplar(params = {}) {
    return apiClient.get('/avanslar/mahsuplar', { params })
  },
  /** Manuel avans mahsubu olusturur (201 done). */
  mahsupEt(data) {
    return apiClient.post('/avanslar/mahsup', data)
  },
  /** Avans mahsubunu iptal eder (204 done). */
  mahsupIptal(id) {
    return apiClient.delete(`/avanslar/mahsup/${id}`)
  }
}

export const dovizAPI = {
  getKurlar() {
    return apiClient.get('/doviz/kurlar')
  },
  /** getKurlar icin kisayol ad (sozlesmedeki `kurlar()` kullanimi). */
  kurlar() {
    return apiClient.get('/doviz/kurlar')
  },
  guncelle() {
    return apiClient.post('/doviz/guncelle')
  },
  cevir(tutar, kaynak = 'TRY', hedef = 'USD') {
    return apiClient.get('/doviz/cevir', { params: { tutar, kaynak, hedef } })
  }
}

// NOT: `hareketAPI` (POST /hareketler) tek kaynaktan, `./ticaret.js` icinden
// gelir ve `api/index.js` uzerinden disa aktarilir. Tedarikci odemesi de ayni
// ucu kullanir: { cariHesapId, tur:'ODEME', tutar, odemeYontemi, kasaId?,
// bankaId?, faturaId?, aciklama, hareketTarihi }. Burada ikinci bir
// `hareketAPI` tanimlamak `api/index.js`'te "Duplicate export" hatasi verir.

export const tahsilatAPI = {
  ozet(params = {}) {
    return apiClient.get('/tahsilat', { params })
  },
  /** Yaşlandırma listesi + global özet; q/aralik/sadeceGecikmis/minTutar destekli. */
  filtreliOzet(params = {}) {
    return apiClient.get('/tahsilat', { params })
  },
  hatirlat(cariId) {
    return apiClient.post(`/tahsilat/${cariId}/hatirlat`)
  },
  gecmis(params = {}) {
    return apiClient.get('/tahsilat/gecmis', { params })
  },
  /** İşlem bazlı geçmiş: Page<TahsilatIslemDTO>. */
  gecmisFiltreli(params = {}) {
    return apiClient.get('/tahsilat/gecmis', { params })
  },
  /** İşlem iptali; gerekçe zorunlu (min 3 karakter). */
  iptal(islemId, gerekce) {
    return apiClient.post(`/tahsilat/islem/${islemId}/iptal`, { gerekce })
  },
  /** Hedef/gerçekleşme + 6 aylık trend. */
  performans(params = {}) {
    return apiClient.get('/tahsilat/performans', { params })
  },
  /** Aylık hedef upsert (ADMIN/MUHASEBE). */
  hedefKaydet(data) {
    return apiClient.put('/tahsilat/hedef', data)
  },
  /** Seçili carilere toplu e-posta hatırlatması. */
  topluHatirlat(cariIds) {
    return apiClient.post('/tahsilat/toplu-hatirlat', { cariIds })
  },
  gir(data, idempotencyKey) {
    // data: { cariId, tutar, odemeYontemi, taksitKurum, taksitTutar, taksitId, posTerminaliId, komisyonTutar, valorTarihi, aciklama, hareketTarihi }
    // Idempotency anahtarı: çift tıklama / ağ titremesi mükerrer tahsilat
    // oluşturmasın. Çağıran anahtarı kendisi üretip TUTMALDIR; çağrı başına
    // üretilen anahtar korumayı işe yaramaz hale getirir.
    return apiClient.post('/tahsilat', data, {
      headers: { 'X-Idempotency-Key': idempotencyKey || idempotencyAnahtari() }
    })
  }
}

export const taksitAPI = {
  listele(params) {
    return apiClient.get('/taksitler', { params })
  },
  yaklasan(gun = 30) {
    return apiClient.get('/taksitler/yaklasan', { params: { gun } })
  },
  takvim(yil, ay) {
    return apiClient.get('/taksitler/takvim', { params: { yil, ay } })
  },
  ozet() {
    return apiClient.get('/taksitler/ozet')
  },
  planOlustur(data) {
    // data: { cariId, toplamTutar, taksitSayisi, baslangicTarihi, periyotAy, kurum, faturaId, aciklama }
    return apiClient.post('/taksitler/plan', data)
  },
  planlar(params) {
    return apiClient.get('/taksitler/planlar', { params })
  },
  planDetay(planNo) {
    return apiClient.get(`/taksitler/plan/${planNo}`)
  },
  planSil(planNo) {
    return apiClient.delete(`/taksitler/plan/${planNo}`)
  },
  ode(id, data) {
    return apiClient.post(`/taksitler/${id}/ode`, data || {})
  },
  sil(id) {
    return apiClient.delete(`/taksitler/${id}`)
  }
}

export const posAPI = {
  liste() {
    return apiClient.get('/pos-terminalleri')
  },
  aktif() {
    return apiClient.get('/pos-terminalleri/aktif')
  },
  ozet() {
    return apiClient.get('/pos-terminalleri/ozet')
  },
  musteriler(id) {
    return apiClient.get(`/pos-terminalleri/${id}/musteriler`)
  },
  gunSonu() {
    return apiClient.post('/pos-terminalleri/gun-sonu')
  },
  gunSonuRapor() {
    return apiClient.get('/pos-terminalleri/gun-sonu/rapor')
  },
  olustur(data) {
    return apiClient.post('/pos-terminalleri', data)
  },
  guncelle(id, data) {
    return apiClient.put(`/pos-terminalleri/${id}`, data)
  },
  sil(id) {
    return apiClient.delete(`/pos-terminalleri/${id}`)
  }
}

// Kasiyer vardiyasi + kasa sayimi (acilis/kapanis, kupur sayimi, X/Z raporu).
export const posVardiyaAPI = {
  ac(data) {
    return apiClient.post('/pos-vardiyalar/ac', data)
  },
  listele(params = {}) {
    return apiClient.get('/pos-vardiyalar', { params })
  },
  aktif(kasaId) {
    return apiClient.get('/pos-vardiyalar/aktif', { params: { kasaId } })
  },
  getById(id) {
    return apiClient.get(`/pos-vardiyalar/${id}`)
  },
  kapat(id, data) {
    return apiClient.post(`/pos-vardiyalar/${id}/kapat`, data)
  },
  nakitHareket(id, data) {
    return apiClient.post(`/pos-vardiyalar/${id}/nakit-hareket`, data)
  },
  xRaporu(id) {
    return apiClient.get(`/pos-vardiyalar/${id}/x-raporu`)
  },
  zRaporu(id) {
    return apiClient.get(`/pos-vardiyalar/${id}/z-raporu`)
  }
}

export const muhasebeAPI = {
  getHesapPlani() {
    return apiClient.get('/muhasebe/hesap-plani')
  },
  hesapOlustur(data) {
    return apiClient.post('/muhasebe/hesap-plani', data)
  },
  hesapGuncelle(id, data) {
    return apiClient.put(`/muhasebe/hesap-plani/${id}`, data)
  },
  hesapSil(id) {
    return apiClient.delete(`/muhasebe/hesap-plani/${id}`)
  },
  getFisler(params) {
    return apiClient.get('/muhasebe/fisler', { params })
  },
  getFis(id) {
    return apiClient.get(`/muhasebe/fisler/${id}`)
  },
  fisOlustur(data) {
    return apiClient.post('/muhasebe/fisler', data)
  },
  fisIptal(id) {
    return apiClient.post(`/muhasebe/fisler/${id}/iptal`)
  },
  getMizan(params) {
    return apiClient.get('/muhasebe/mizan', { params })
  },
  getDefteriKebir(params) {
    return apiClient.get('/muhasebe/defteri-kebir', { params })
  },
  getBilanco() {
    return apiClient.get('/muhasebe/bilanco')
  },
  getKarZarar(params) {
    return apiClient.get('/muhasebe/kar-zarar', { params })
  },
  fxDegerleme(tarih) {
    return apiClient.post('/muhasebe/fx-degerleme', null, { params: { tarih } })
  }
}

export const demirbasAPI = {
  getAll(params = {}) {
    return apiClient.get('/demirbaslar', { params })
  },
  ozet() {
    return apiClient.get('/demirbaslar/ozet')
  },
  getir(id) {
    return apiClient.get(`/demirbaslar/${id}`)
  },
  plan(id) {
    return apiClient.get(`/demirbaslar/${id}/plan`)
  },
  olustur(data) {
    return apiClient.post('/demirbaslar', data)
  },
  guncelle(id, data) {
    return apiClient.put(`/demirbaslar/${id}`, data)
  },
  sil(id) {
    return apiClient.delete(`/demirbaslar/${id}`)
  },
  cikis(id, data) {
    return apiClient.post(`/demirbaslar/${id}/cikis`, data)
  },
  donemIsle(yil, ay) {
    return apiClient.post('/demirbaslar/donem-isle', null, { params: { yil, ay } })
  },
  excel(params = {}) {
    return apiClient.get('/demirbaslar/excel', { params, responseType: 'blob' })
  }
}
