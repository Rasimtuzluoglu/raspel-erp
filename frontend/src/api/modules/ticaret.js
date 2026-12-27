import { apiClient } from '../client.js'
import { idempotencyAnahtari } from '../idempotency.js'

export const cariHesapAPI = {
  getAll(params) {
    return apiClient.get('/cari-hesaplar', { params })
  },
  filtreli(params) {
    return apiClient.get('/cari-hesaplar/filtreli', { params })
  },
  ozet() {
    return apiClient.get('/cari-hesaplar/ozet')
  },
  etiketler() {
    return apiClient.get('/cari-hesaplar/etiketler', { meta: { sessiz: true } })
  },
  getById(id) {
    return apiClient.get(`/cari-hesaplar/${id}`)
  },
  search(query, config = {}) {
    return apiClient.get('/cari-hesaplar/search', { ...config, params: { q: query } })
  },
  create(data) {
    return apiClient.post('/cari-hesaplar', data)
  },
  update(id, data) {
    return apiClient.put(`/cari-hesaplar/${id}`, data)
  },
  delete(id) {
    return apiClient.delete(`/cari-hesaplar/${id}`)
  },
  topluSil(ids) {
    return apiClient.delete('/cari-hesaplar/toplu-sil', { data: ids })
  },
  getFiyatlar(id) {
    return apiClient.get(`/cari-hesaplar/${id}/fiyatlar`)
  },
  fiyatKaydet(id, data) {
    return apiClient.post(`/cari-hesaplar/${id}/fiyatlar`, data)
  },
  fiyatSil(fiyatId) {
    return apiClient.delete(`/cari-hesaplar/fiyatlar/${fiyatId}`)
  },
  kart(id) {
    return apiClient.get(`/cari-hesaplar/${id}/kart`)
  },
  kartNotlar(id, params) {
    return apiClient.get(`/cari-hesaplar/${id}/kart/notlar`, { params })
  },
  kartFirsatlar(id, params) {
    return apiClient.get(`/cari-hesaplar/${id}/kart/firsatlar`, { params })
  },
  kartFiyatlar(id, params) {
    return apiClient.get(`/cari-hesaplar/${id}/kart/fiyatlar`, { params })
  },
  kartTaksitler(id, params) {
    return apiClient.get(`/cari-hesaplar/${id}/kart/taksitler`, { params })
  },
  riskliCariler() {
    return apiClient.get('/cari-hesaplar/riskli')
  },
  topluGuncelle(data) {
    return apiClient.post('/cari-hesaplar/toplu-guncelle', data)
  },
  adresler(id) {
    return apiClient.get(`/cari-hesaplar/${id}/adresler`)
  },
  adresEkle(id, data) {
    return apiClient.post(`/cari-hesaplar/${id}/adresler`, data)
  },
  adresGuncelle(id, adresId, data) {
    return apiClient.put(`/cari-hesaplar/${id}/adresler/${adresId}`, data)
  },
  adresSil(id, adresId) {
    return apiClient.delete(`/cari-hesaplar/${id}/adresler/${adresId}`)
  }
}

export const hareketAPI = {
  getByCariHesap(cariHesapId, params) {
    return apiClient.get(`/hareketler/cari/${cariHesapId}`, { params })
  },
  getSon(limit = 5) {
    return apiClient.get(`/hareketler/son/${limit}`)
  },
  getAll() {
    return apiClient.get('/hareketler')
  },
  filtrele(params) {
    return apiClient.get('/hareketler', { params })
  },
  create(data) {
    return apiClient.post('/hareketler', data)
  },
  update(id, data) {
    return apiClient.put(`/hareketler/${id}`, data)
  },
  delete(id) {
    return apiClient.delete(`/hareketler/${id}`)
  },
  iptal(id) {
    return apiClient.post(`/hareketler/${id}/iptal`)
  },
  acilis(data) {
    return apiClient.post('/hareketler/acilis', data)
  }
}

export const faturaAPI = {
  getAll(params, config = {}) {
    return apiClient.get('/faturalar', { ...config, params })
  },
  ozet(params) {
    return apiClient.get('/faturalar/ozet', { params })
  },
  getById(id) {
    return apiClient.get(`/faturalar/${id}`)
  },
  getByNumara(faturaNumarasi) {
    return apiClient.get(`/faturalar/numara/${encodeURIComponent(faturaNumarasi)}`)
  },
  paraIzi(id) {
    return apiClient.get(`/faturalar/${id}/para-izi`)
  },
  yenidenHesapla(id, kaydet = false) {
    return apiClient.post(`/faturalar/${id}/yeniden-hesapla`, null, { params: { kaydet } })
  },
  create(data, idempotencyKey) {
    // Idempotency anahtari: ag tekrarinda/çift tıklamada mükerrer fatura oluşmasını engeller.
    // Çevrimdışı kuyruk, kaydın kendi kalıcı anahtarını geçirir; böylece yeniden denemeler
    // sunucuda aynı kayda düşer (mükerrer fatura oluşmaz).
    return apiClient.post('/faturalar', data, {
      headers: { 'X-Idempotency-Key': idempotencyKey || idempotencyAnahtari() }
    })
  },
  update(id, data) {
    return apiClient.put(`/faturalar/${id}`, data)
  },
  updateDurum(id, durum) {
    return apiClient.put(`/faturalar/${id}/durum`, { durum })
  },
  iptaliGeriAl(id) {
    return apiClient.post(`/faturalar/${id}/iptali-geri-al`)
  },
  delete(id) {
    return apiClient.delete(`/faturalar/${id}`)
  },
  gonderEmail(id) {
    return apiClient.post(`/faturalar/${id}/gonder-email`)
  },
  cariSonUrunler(cariId, limit = 10) {
    return apiClient.get(`/faturalar/cari/${cariId}/son-urunler`, { params: { limit } })
  },
  cariSonFatura(cariId) {
    return apiClient.get(`/faturalar/cari/${cariId}/son-fatura`)
  },
  cariUrunFiyatGecmisi(cariId, stokId) {
    return apiClient.get(`/faturalar/cari/${cariId}/stok/${stokId}/fiyat-gecmisi`)
  },
  cariFaturalari(cariId, params) {
    return apiClient.get(`/faturalar/cari/${cariId}`, { params })
  },
  stokFiyatGecmisi(stokId) {
    return apiClient.get(`/faturalar/stok/${stokId}/fiyat-gecmisi`)
  },
  gecmis(id) {
    return apiClient.get(`/faturalar/${id}/gecmis`)
  },
  yazdirmaKaydet(id, data) {
    return apiClient.post(`/faturalar/${id}/yazdirma`, data || {})
  }
}

export const eFaturaAPI = {
  getTumu(params) {
    return apiClient.get('/e-fatura', { params })
  },
  getById(id) {
    return apiClient.get(`/e-fatura/${id}`)
  },
  faturaIleGetir(faturaId) {
    // Kaydı henüz oluşturulmamış fatura için 404 beklenen durumdur; global
    // hata toast'ı üretmesin (çağıran `efaturaYukle` hatayı sessizce yutar).
    return apiClient.get(`/e-fatura/fatura/${faturaId}`, { meta: { sessiz: true } })
  },
  olustur(faturaId, senaryo = 'TEMELFATURA', tip = 'SATIS') {
    return apiClient.post(`/e-fatura/olustur/${faturaId}`, null, { params: { senaryo, tip } })
  },
  gibGonder(id) {
    return apiClient.post(`/e-fatura/${id}/gib-gonder`)
  },
  durumSorgula(id) {
    return apiClient.post(`/e-fatura/${id}/durum-sorgula`)
  },
  xmlIndir(id) {
    return apiClient.get(`/e-fatura/${id}/xml`, { responseType: 'blob' })
  }
}

export const siparisAPI = {
  getAll(params, config = {}) {
    return apiClient.get('/siparisler', { ...config, params })
  },
  getById(id) {
    return apiClient.get(`/siparisler/${id}`)
  },
  create(data) {
    return apiClient.post('/siparisler', data)
  },
  durumGuncelle(id, durum) {
    return apiClient.put(`/siparisler/${id}/durum`, { durum })
  },
  isEmriOlustur(id, data) {
    return apiClient.post(`/siparisler/${id}/is-emri`, data)
  },
  soforAta(id, driverId) {
    return apiClient.post(`/siparisler/${id}/sofor-ata`, { driverId })
  },
  delete(id) {
    return apiClient.delete(`/siparisler/${id}`)
  }
}

export const irsaliyeAPI = {
  getAll(params) {
    return apiClient.get('/irsaliyeler', { params })
  },
  filtreli(params) {
    return apiClient.get('/irsaliyeler/filtreli', { params })
  },
  ozet(params) {
    return apiClient.get('/irsaliyeler/ozet', { params })
  },
  getById(id) {
    return apiClient.get(`/irsaliyeler/${id}`)
  },
  create(data) {
    return apiClient.post('/irsaliyeler', data)
  },
  update(id, data) {
    return apiClient.put(`/irsaliyeler/${id}`, data)
  },
  durumGuncelle(id, durum) {
    return apiClient.put(`/irsaliyeler/${id}/durum`, { durum })
  },
  hazirla(id) {
    return apiClient.post(`/irsaliyeler/${id}/hazirla`)
  },
  sevk(id, data) {
    return apiClient.post(`/irsaliyeler/${id}/sevk`, data)
  },
  teslim(id, data) {
    return apiClient.post(`/irsaliyeler/${id}/teslim`, data)
  },
  sevkiGeriAl(id) {
    return apiClient.post(`/irsaliyeler/${id}/sevki-geri-al`)
  },
  iptal(id, aciklama) {
    return apiClient.post(`/irsaliyeler/${id}/iptal`, { aciklama })
  },
  faturayaDonustur(id) {
    return apiClient.post(`/irsaliyeler/${id}/faturaya-donustur`)
  },
  topluFatura(ids) {
    return apiClient.post('/irsaliyeler/toplu-fatura', { ids })
  },
  delete(id) {
    return apiClient.delete(`/irsaliyeler/${id}`)
  }
}

export const siparisTakipAPI = {
  zincir(params) {
    return apiClient.get('/siparis-takip', { params })
  },
  ozet() {
    return apiClient.get('/siparis-takip/ozet')
  },
  soforler() {
    return apiClient.get('/siparis-takip/soforler')
  }
}

export const iadeAPI = {
  getAll() {
    return apiClient.get('/iadeler')
  },
  getById(id) {
    return apiClient.get(`/iadeler/${id}`)
  },
  create(data) {
    return apiClient.post('/iadeler', data)
  },
  update(id, data) {
    return apiClient.put(`/iadeler/${id}`, data)
  },
  durumGuncelle(id, durum, yoneticiOnayToken = null) {
    const govde = { durum }
    if (yoneticiOnayToken) govde.yoneticiOnayToken = yoneticiOnayToken
    return apiClient.put(`/iadeler/${id}/durum`, govde)
  },
  delete(id) {
    return apiClient.delete(`/iadeler/${id}`)
  }
}

export const fiyatListesiAPI = {
  getAll() {
    return apiClient.get('/fiyat-listesi')
  },
  getById(id) {
    return apiClient.get(`/fiyat-listesi/${id}`)
  },
  create(data) {
    return apiClient.post('/fiyat-listesi', data)
  },
  update(id, data) {
    return apiClient.put(`/fiyat-listesi/${id}`, data)
  },
  delete(id) {
      return apiClient.delete(`/fiyat-listesi/${id}`)
    }
  }

  export const iskontoKuraliAPI = {
    getAll(params) {
      return apiClient.get('/iskonto-kurallari', { params })
    },
    getById(id) {
      return apiClient.get(`/iskonto-kurallari/${id}`)
    },
    create(data) {
      return apiClient.post('/iskonto-kurallari', data)
    },
    update(id, data) {
      return apiClient.put(`/iskonto-kurallari/${id}`, data)
    },
    delete(id) {
      return apiClient.delete(`/iskonto-kurallari/${id}`)
    },
    hesapla(params) {
      return apiClient.get('/iskonto-kurallari/hesapla', { params })
    }
  }

export const posKampanyaAPI = {
  getAll() {
    return apiClient.get('/pos-kampanyalar')
  },
  create(data) {
    return apiClient.post('/pos-kampanyalar', data)
  },
  update(id, data) {
    return apiClient.put(`/pos-kampanyalar/${id}`, data)
  },
  delete(id) {
    return apiClient.delete(`/pos-kampanyalar/${id}`)
  },
  hesapla(data) {
    return apiClient.post('/pos-kampanyalar/hesapla', data)
  },
  yoneticiOnay(data) {
    return apiClient.post('/pos-kampanyalar/yonetici-onay', data)
  },
  ayarlarGet() {
    return apiClient.get('/pos-kampanyalar/ayarlar')
  },
  ayarlarUpdate(data) {
    return apiClient.put('/pos-kampanyalar/ayarlar', data)
  },
  hediyeCekleriGetAll() {
    return apiClient.get('/pos-kampanyalar/hediye-cekleri')
  },
  hediyeCekiOlustur(data) {
    return apiClient.post('/pos-kampanyalar/hediye-cekleri', data)
  },
  hediyeCekiGuncelle(id, data) {
    return apiClient.put(`/pos-kampanyalar/hediye-cekleri/${id}`, data)
  },
  hediyeCekiKodGetir(kod) {
    return apiClient.get(`/pos-kampanyalar/hediye-cekleri/kod/${encodeURIComponent(kod)}`)
  }
}

export const sadakatAPI = {
  ekstre(cariHesapId, params) {
    return apiClient.get(`/sadakat/ekstre/${cariHesapId}`, { params })
  }
}

export const degisimKrediAPI = {
  acik(cariHesapId) {
    return apiClient.get('/degisim-kredileri/acik', {
      params: cariHesapId != null ? { cariHesapId } : {}
    })
  },
  liste(cariHesapId) {
    return apiClient.get('/degisim-kredileri', {
      params: cariHesapId != null ? { cariHesapId } : {}
    })
  },
  iadeIle(iadeId) {
    return apiClient.get(`/degisim-kredileri/iade/${iadeId}`)
  }
}

export const subeTransferAPI = {
  listele(params = {}) {
    return apiClient.get('/sube-transferler', { params })
  },
  transit() {
    return apiClient.get('/sube-transferler/transit')
  },
  detay(id) {
    return apiClient.get(`/sube-transferler/${id}`)
  },
  olustur(data) {
    return apiClient.post('/sube-transferler', data)
  },
  onayla(id) {
    return apiClient.post(`/sube-transferler/${id}/onayla`)
  },
  reddet(id, sebep) {
    return apiClient.post(`/sube-transferler/${id}/reddet`, { sebep })
  },
  iptal(id) {
    return apiClient.post(`/sube-transferler/${id}/iptal`)
  },
  sevkEt(id, data = {}) {
    return apiClient.post(`/sube-transferler/${id}/sevk`, data)
  },
  kabulEt(id, data = {}) {
    return apiClient.post(`/sube-transferler/${id}/kabul`, data)
  }
}

export const tedarikSiparisOneriAPI = {
  oneriler(params = {}) {
    return apiClient.get('/tedarik-siparis-onerileri', { params })
  },
  taslakOlustur(data) {
    return apiClient.post('/tedarik-siparis-onerileri/taslak', data)
  }
}

export const crmAPI = {
  getFirsatlar(params) {
    return apiClient.get('/crm/firsatlar', { params })
  },
  firsatOlustur(data) {
    return apiClient.post('/crm/firsatlar', data)
  },
  firsatGuncelle(id, data) {
    return apiClient.put(`/crm/firsatlar/${id}`, data)
  },
  firsatSil(id) {
      return apiClient.delete(`/crm/firsatlar/${id}`)
    },
    // Lead
    getLeadler(params) {
      return apiClient.get('/crm/leadler', { params })
    },
    leadOlustur(data) {
      return apiClient.post('/crm/leadler', data)
    },
    leadGuncelle(id, data) {
      return apiClient.put(`/crm/leadler/${id}`, data)
    },
    leadDonustur(id, cariHesapId) {
      return apiClient.put(`/crm/leadler/${id}/donustur`, null, { params: { cariHesapId } })
    },
    leadSil(id) {
      return apiClient.delete(`/crm/leadler/${id}`)
    },
    // Aktivite
    getAktiviteler(params) {
      return apiClient.get('/crm/aktiviteler', { params })
    },
    aktiviteOlustur(data) {
      return apiClient.post('/crm/aktiviteler', data)
    },
    aktiviteTamamla(id, tamamlandi = true) {
      return apiClient.put(`/crm/aktiviteler/${id}/tamamla`, null, { params: { tamamlandi } })
    },
    aktiviteSil(id) {
      return apiClient.delete(`/crm/aktiviteler/${id}`)
    },
    // Kampanya
    getKampanyalar(params) {
      return apiClient.get('/crm/kampanyalar', { params })
    },
    kampanyaOlustur(data) {
      return apiClient.post('/crm/kampanyalar', data)
    },
    kampanyaGuncelle(id, data) {
      return apiClient.put(`/crm/kampanyalar/${id}`, data)
    },
    kampanyaSil(id) {
      return apiClient.delete(`/crm/kampanyalar/${id}`)
    }
}

/**
 * CRM Musteri Zekasi & Operasyon API'leri.
 * Musteri 360, segment/kar/risk/temsilci/teklif-donusum analitikleri,
 * ziyaret, sikayet, anket ve musteri profili/ozel gun islemleri.
 */
export const crmZekaAPI = {
  // --- Analitik / Musteri Zekasi ---
  ozet() {
    return apiClient.get('/crm/zeka/ozet')
  },
  yenile() {
    return apiClient.post('/crm/zeka/yenile')
  },
  musteriler(params = {}) {
    return apiClient.get('/crm/zeka/musteriler', { params })
  },
  musteri(cariId) {
    return apiClient.get(`/crm/zeka/musteriler/${cariId}`)
  },
  segmentler() {
    return apiClient.get('/crm/zeka/segmentler')
  },
  karlilik(params = {}) {
    return apiClient.get('/crm/zeka/karlilik', { params })
  },
  temsilciler(params = {}) {
    return apiClient.get('/crm/zeka/temsilciler', { params })
  },
  teklifDonusum(params = {}) {
    return apiClient.get('/crm/zeka/teklif-donusum', { params })
  },
  riskSinyalleri(params = {}) {
    return apiClient.get('/crm/zeka/risk-sinyalleri', { params })
  },
  riskYoksay(id, neden = '') {
    return apiClient.post(`/crm/zeka/risk-sinyalleri/${id}/yoksay`, { neden })
  },
  oneriler(cariId) {
    return apiClient.get(`/crm/zeka/musteriler/${cariId}/oneriler`)
  },
  memnuniyet(params = {}) {
    return apiClient.get('/crm/zeka/memnuniyet', { params })
  },

  // --- Musteri profili / ozel gun / fiyat gecmisi ---
  profil(cariId) {
    return apiClient.get(`/crm/musteriler/${cariId}/profil`)
  },
  profilKaydet(cariId, data) {
    return apiClient.put(`/crm/musteriler/${cariId}/profil`, data)
  },
  ozelGunEkle(cariId, data) {
    return apiClient.post(`/crm/musteriler/${cariId}/ozel-gunler`, data)
  },
  ozelGunSil(id) {
    return apiClient.delete(`/crm/ozel-gunler/${id}`)
  },
  fiyatGecmisi(cariId, params = {}) {
    return apiClient.get(`/crm/musteriler/${cariId}/fiyat-gecmisi`, { params })
  },

  // --- Ziyaret takvimi ---
  ziyaretler(params = {}) {
    return apiClient.get('/crm/ziyaretler', { params })
  },
  ziyaretOlustur(data) {
    return apiClient.post('/crm/ziyaretler', data)
  },
  ziyaretGuncelle(id, data) {
    return apiClient.put(`/crm/ziyaretler/${id}`, data)
  },
  ziyaretDurum(id, durum, notlar) {
    return apiClient.patch(`/crm/ziyaretler/${id}/durum`, { durum, notlar })
  },
  ziyaretSil(id) {
    return apiClient.delete(`/crm/ziyaretler/${id}`)
  },

  // --- Sikayet gecmisi ---
  sikayetler(params = {}) {
    return apiClient.get('/crm/sikayetler', { params })
  },
  sikayetOlustur(data) {
    return apiClient.post('/crm/sikayetler', data)
  },
  sikayetGuncelle(id, data) {
    return apiClient.put(`/crm/sikayetler/${id}`, data)
  },
  sikayetDurum(id, durum, cozumNotu) {
    return apiClient.patch(`/crm/sikayetler/${id}/durum`, { durum, cozumNotu })
  },
  sikayetSil(id) {
    return apiClient.delete(`/crm/sikayetler/${id}`)
  },

  // --- Memnuniyet anketleri ---
  anketler() {
    return apiClient.get('/crm/anketler')
  },
  anketOlustur(data) {
    return apiClient.post('/crm/anketler', data)
  },
  anketGuncelle(id, data) {
    return apiClient.put(`/crm/anketler/${id}`, data)
  },
  anketSil(id) {
    return apiClient.delete(`/crm/anketler/${id}`)
  },
  anketDavetOlustur(id, cariHesapId) {
    return apiClient.post(`/crm/anketler/${id}/davet`, { cariHesapId })
  },
  anketCevaplari(params = {}) {
    return apiClient.get('/crm/anketler/cevaplar', { params })
  },
  anketPublic(token) {
    return apiClient.get(`/crm/anket/public/${encodeURIComponent(token)}`)
  },
  anketCevapla(token, data) {
    return apiClient.post(`/crm/anket/public/${encodeURIComponent(token)}`, data)
  }
}

export const satinalmaTalepAPI = {
  getAll(params) {
    return apiClient.get('/satinalma-talepler', { params })
  },
  getById(id) {
    return apiClient.get(`/satinalma-talepler/${id}`)
  },
  create(data) {
    return apiClient.post('/satinalma-talepler', data)
  },
  update(id, data) {
    return apiClient.put(`/satinalma-talepler/${id}`, data)
  },
  durumGuncelle(id, durum) {
    return apiClient.put(`/satinalma-talepler/${id}/durum`, { durum })
  },
  delete(id) {
    return apiClient.delete(`/satinalma-talepler/${id}`)
  }
}

export const satinalmaSiparisAPI = {
  getAll(params) {
    return apiClient.get('/satinalma-siparisler', { params })
  },
  getById(id) {
    return apiClient.get(`/satinalma-siparisler/${id}`)
  },
  create(data) {
    return apiClient.post('/satinalma-siparisler', data)
  },
  update(id, data) {
    return apiClient.put(`/satinalma-siparisler/${id}`, data)
  },
  durumGuncelle(id, durum) {
    return apiClient.put(`/satinalma-siparisler/${id}/durum`, { durum })
  },
  faturayaCevir(id) {
    return apiClient.post(`/satinalma-siparisler/${id}/faturaya-cevir`)
  },
  delete(id) {
    return apiClient.delete(`/satinalma-siparisler/${id}`)
  }
}

export const teklifAPI = {
  getAll(params) {
    return apiClient.get('/teklifler', { params })
  },
  getById(id) {
    return apiClient.get(`/teklifler/${id}`)
  },
  create(data) {
    return apiClient.post('/teklifler', data)
  },
  update(id, data) {
    return apiClient.put(`/teklifler/${id}`, data)
  },
  delete(id) {
    return apiClient.delete(`/teklifler/${id}`)
  },
  durumGuncelle(id, durum) {
    return apiClient.patch(`/teklifler/${id}/durum`, { durum })
  },
  revizyonOlustur(id) {
    return apiClient.post(`/teklifler/${id}/revizyon`)
  },
  sipariseDonustur(id) {
    return apiClient.post(`/teklifler/${id}/siparise-donustur`)
  },
  faturayaDonustur(id) {
    return apiClient.post(`/teklifler/${id}/faturaya-donustur`)
  }
}

export const tekrarlayanFaturaAPI = {
  getAll() {
    return apiClient.get('/tekrarlayan-faturalar')
  },
  getById(id) {
    return apiClient.get(`/tekrarlayan-faturalar/${id}`)
  },
  create(data) {
    return apiClient.post('/tekrarlayan-faturalar', data)
  },
  update(id, data) {
    return apiClient.put(`/tekrarlayan-faturalar/${id}`, data)
  },
  delete(id) {
    return apiClient.delete(`/tekrarlayan-faturalar/${id}`)
  },
  uret(id) {
    return apiClient.post(`/tekrarlayan-faturalar/${id}/uret`)
  }
}

export const teslimatAPI = {
  suruculer() {
    return apiClient.get('/drivers')
  },
  byDriver() {
    return apiClient.get('/deliveries/by-driver')
  },
  board(params = {}) {
    return apiClient.get('/deliveries/board', { params })
  },
  ozet() {
    return apiClient.get('/deliveries/ozet')
  },
  teslimatlar(driverId) {
    return apiClient.get('/deliveries', { params: { driverId } })
  },
  olustur(data) {
    return apiClient.post('/deliveries', data)
  },
  durumGuncelle(id, durum, sebep = null) {
    return apiClient.patch(`/deliveries/${id}/status`, { durum, sebep })
  },
  fotoYukle(id, file) {
    const form = new FormData()
    form.append('file', file)
    return apiClient.post(`/deliveries/${id}/foto`, form)
  },
  gecmis(id) {
    return apiClient.get(`/deliveries/${id}/gecmis`)
  },
  getById(id) {
    return apiClient.get(`/deliveries/${id}`)
  },
  teslimEt(id, data, imzaFile) {
    const form = new FormData()
    if (data?.teslimAlanAd != null) form.append('teslimAlanAd', data.teslimAlanAd)
    if (data?.teslimNotu != null) form.append('teslimNotu', data.teslimNotu)
    if (data?.teslimKonum != null) form.append('teslimKonum', data.teslimKonum)
    if (imzaFile) form.append('file', imzaFile)
    return apiClient.post(`/deliveries/${id}/teslim`, form)
  },
  teslimEtSiparis(siparisId, data, imzaFile) {
    const form = new FormData()
    if (data?.teslimAlanAd != null) form.append('teslimAlanAd', data.teslimAlanAd)
    if (data?.teslimNotu != null) form.append('teslimNotu', data.teslimNotu)
    if (data?.teslimKonum != null) form.append('teslimKonum', data.teslimKonum)
    if (imzaFile) form.append('file', imzaFile)
    return apiClient.post(`/deliveries/siparis/${siparisId}/teslim`, form)
  },
  fis(id) {
    return apiClient.get(`/deliveries/${id}/fis`, { responseType: 'blob' })
  }
}

