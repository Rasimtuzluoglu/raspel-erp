import { apiClient } from '../client.js'

export const stokAPI = {
  getAll(params) {
    return apiClient.get('/stoklar', { params })
  },
  ara(q, config = {}) {
    return apiClient.get('/stoklar/ara', { ...config, params: { q } })
  },
  // Satış ekranı (typeahead) için sınırlı öneri. `ara` kullanılmaz: limiti
  // yok ve LIKE '%q%' ile tüm katalogu tarar; `ara` ayrıca stok listesini
  // üzerine yazar.
  satisOnerileri(q, limit = 20) {
    return apiClient.get('/stoklar/satis-onerileri', { params: { q, limit } })
  },
  // Kategori / üretim tipi değerleri + ürün sayıları (tüm katalog).
  // Liste çipleri ve toplu fiyat hedef listesi bunu kullanır; sayfa verisinden
  // hesaplanırsa çipler kaybolur ve sayaçlar yanlış olur.
  gruplamaDagilimi() {
    return apiClient.get('/stoklar/gruplama-dagilimi')
  },
  barkodIleBul(kod) {
    return apiClient.get(`/stoklar/barkod/${encodeURIComponent(kod)}`)
  },
  // Barkod cozumleme: birincil + ek barkod + terazi (EAN-13 gomulu fiyat/agirlik).
  // Bulunamazsa 404 doner; cagiran taraf eski arama akisina duser.
  barkodCozumle(kod) {
    return apiClient.get(`/stoklar/barkod-cozumle/${encodeURIComponent(kod)}`)
  },
  barkodlar(id) {
    return apiClient.get(`/stoklar/${id}/barkodlar`)
  },
  barkodEkle(id, data) {
    return apiClient.post(`/stoklar/${id}/barkodlar`, data)
  },
  barkodSil(barkodId) {
    return apiClient.delete(`/stoklar/barkodlar/${barkodId}`)
  },
  varyantlar(id) {
    return apiClient.get(`/stoklar/${id}/varyantlar`)
  },
  varyantEkle(id, varyantlar) {
    return apiClient.post(`/stoklar/${id}/varyantlar`, { varyantlar })
  },
  etiketQr(id, barkod) {
    const params = barkod ? { barkod } : undefined
    return apiClient.get(`/stoklar/${id}/etiket-qr`, { params, responseType: 'blob' })
  },
  etiketPdf(id, tip, barkod) {
    const params = { tip }
    if (barkod) params.barkod = barkod
    return apiClient.get(`/stoklar/${id}/etiket`, { params, responseType: 'blob' })
  },
  topluEtiket(payload) {
    return apiClient.post('/stoklar/etiketler', payload, { responseType: 'blob' })
  },
  barkodOnerisi() {
    return apiClient.get('/stoklar/barkod-onerisi')
  },
  barkodUret(idler) {
    return apiClient.post('/stoklar/barkod-uret', { idler })
  },
  filtreli(params) {
    return apiClient.get('/stoklar/filtreli', { params })
  },
  enCokSatanlar(limit = 12) {
    return apiClient.get('/stoklar/en-cok-satanlar', { params: { limit } })
  },
  kritik() {
    return apiClient.get('/stoklar/kritik')
  },
  // Liste ekrani ust ozeti (KPI): toplam urun, kritik adet, toplam deger, kategori.
  ozet() {
    return apiClient.get('/stoklar/ozet')
  },
  talepTahmini() {
    return apiClient.get('/stoklar/talep-tahmini')
  },
  analiz(id, params) {
    return apiClient.get(`/stoklar/${id}/analiz`, { params })
  },
  alisOzet(id, params) {
    return apiClient.get(`/stoklar/${id}/alis-ozet`, { params })
  },
  satisOzet(id, params) {
    return apiClient.get(`/stoklar/${id}/satis-ozet`, { params })
  },
  karlilik(id, params) {
    return apiClient.get(`/stoklar/${id}/karlilik`, { params })
  },
  tedarikciAnaliz(id, params) {
    return apiClient.get(`/stoklar/${id}/tedarikci-analiz`, { params })
  },
  musteriAnaliz(id, params) {
    return apiClient.get(`/stoklar/${id}/musteri-analiz`, { params })
  },
  islemGecmisi(id, params) {
    return apiClient.get(`/stoklar/${id}/islem-gecmisi`, { params })
  },
  islemGecmisiSayfali(id, params) {
    return apiClient.get(`/stoklar/${id}/islem-gecmisi-sayfali`, { params })
  },
  aylikFiyat(id, params) {
    return apiClient.get(`/stoklar/${id}/aylik-fiyat`, { params })
  },
  getById(id) {
    return apiClient.get(`/stoklar/${id}`)
  },
  create(data) {
    return apiClient.post('/stoklar', data)
  },
  update(id, data) {
    return apiClient.put(`/stoklar/${id}`, data)
  },
  delete(id) {
    return apiClient.delete(`/stoklar/${id}`)
  },
  getHareketler(id) {
    return apiClient.get(`/stoklar/${id}/hareketler`)
  },
  getFiyatlar(id) {
    return apiClient.get(`/stoklar/${id}/fiyatlar`)
  },
  getFiyatlarToplu(ids) {
    const liste = Array.isArray(ids) ? ids : []
    return apiClient.get('/stoklar/fiyatlar', { params: { ids: liste.join(',') } })
  },
  topluCreate(list) {
    return apiClient.post('/stoklar/toplu', list)
  },
  fiyatEkle(id, data) {
    return apiClient.post(`/stoklar/${id}/fiyatlar`, data)
  },
  fiyatGuncelle(fiyatId, data) {
    return apiClient.put(`/stoklar/fiyatlar/${fiyatId}`, data)
  },
  fiyatSil(fiyatId) {
    return apiClient.delete(`/stoklar/fiyatlar/${fiyatId}`)
  },
  addHareket(id, data) {
    return apiClient.post(`/stoklar/${id}/hareketler`, data)
  },
  deleteHareket(hareketId) {
    return apiClient.delete(`/stoklar/hareketler/${hareketId}`)
  },
  topluFiyatGuncelle(data) {
    return apiClient.post('/stoklar/toplu-fiyat-guncelle', data)
  }
}

export const depoAPI = {
  getAll(params, config = {}) {
    return apiClient.get('/depolar', { ...config, params })
  },
  sayfali(params) {
    return apiClient.get('/depolar', { params })
  },
  detayOzet(id) {
    return apiClient.get(`/depolar/${id}/ozet`)
  },
  stokSayfali(id, params) {
    return apiClient.get(`/depolar/${id}/stoklar/sayfali`, { params })
  },
  hareketler(id, params) {
    return apiClient.get(`/depolar/${id}/hareketler`, { params })
  },
  export(params) {
    return apiClient.get('/depolar/export', { params, responseType: 'blob' })
  },
  ozet() {
    return apiClient.get('/depolar/ozet')
  },
  getById(id) {
    return apiClient.get(`/depolar/${id}`)
  },
  create(data) {
    return apiClient.post('/depolar', data)
  },
  update(id, data) {
    return apiClient.put(`/depolar/${id}`, data)
  },
  delete(id) {
    return apiClient.delete(`/depolar/${id}`)
  },
  getStoklar(id) {
    return apiClient.get(`/depolar/${id}/stoklar`)
  },
  stokDagilimi() {
    return apiClient.get('/depolar/stok-dagilimi')
  },
  stokEkle(id, data) {
    return apiClient.post(`/depolar/${id}/stok-ekle`, data)
  },
  stokCikar(id, data) {
    return apiClient.post(`/depolar/${id}/stok-cikar`, data)
  },
  transfer(data) {
    return apiClient.post('/depolar/transfer', data)
  }
}

export const depoTransferAPI = {
  getAll() {
    return apiClient.get('/depo-transferler')
  },
  sayfali(params) {
    return apiClient.get('/depo-transferler/sayfali', { params })
  },
  create(data) {
    return apiClient.post('/depo-transferler', data)
  },
  onayla(id) {
    return apiClient.post(`/depo-transferler/${id}/onayla`)
  },
  reddet(id, sebep) {
    return apiClient.post(`/depo-transferler/${id}/reddet`, { sebep })
  }
}

export const kategoriAPI = {
  // Geriye uyumlu ad: sayfali Spring `Page<KategoriDTO>` yaniti doner.
  getAll(params) {
    return apiClient.get('/kategoriler', { params })
  },
  // Sayfali duz liste (`kapsam, q, aktif, ustKategoriId, page, size, sort`).
  listele(params) {
    return apiClient.get('/kategoriler', { params })
  },
  // 2 seviyeli agac (ust kategoriler + altKategoriler).
  agac(params) {
    return apiClient.get('/kategoriler/agac', { params })
  },
  // { toplam, aktif, pasif, altKategori }
  ozet(params) {
    return apiClient.get('/kategoriler/ozet', { params })
  },
  // Dropdown icin aktif kategoriler (ustKategoriId / ustKategoriAd dolu).
  secenekler(params) {
    return apiClient.get('/kategoriler/secenekler', { params })
  },
  getById(id) {
    return apiClient.get(`/kategoriler/${id}`)
  },
  // { kategoriId, ad, toplam, detaylar: [{ modul, adet }] }
  kullanim(id) {
    return apiClient.get(`/kategoriler/${id}/kullanim`)
  },
  create(data) {
    return apiClient.post('/kategoriler', data)
  },
  update(id, data) {
    return apiClient.put(`/kategoriler/${id}`, data)
  },
  delete(id) {
    return apiClient.delete(`/kategoriler/${id}`)
  },
  arsivle(id) {
    return apiClient.post(`/kategoriler/${id}/arsivle`)
  },
  aktiflestir(id) {
    return apiClient.post(`/kategoriler/${id}/aktiflestir`)
  },
  birlestir(data) {
    return apiClient.post('/kategoriler/birlestir', data)
  },
  // Personel masraf kodlari (salt-okunur).
  sistemKategorileri() {
    return apiClient.get('/kategoriler/sistem-kategorileri')
  }
}

export const stokSeriAPI = {
  getAll() {
    return apiClient.get('/stok-seri')
  },
  ozet(gun = 30) {
    return apiClient.get('/stok-seri/ozet', { params: { gun } })
  },
  filtreli(params = {}) {
    return apiClient.get('/stok-seri/filtreli', { params })
  },
  create(data) {
    return apiClient.post('/stok-seri', data)
  },
  update(id, data) {
    return apiClient.put(`/stok-seri/${id}`, data)
  },
  delete(id) {
    return apiClient.delete(`/stok-seri/${id}`)
  },
  sonKullanma(gun = 30) {
    return apiClient.get('/stok-seri/son-kullanma', { params: { gun } })
  }
}

export const uretimAPI = {
  receteler() {
    return apiClient.get('/uretim/receteler')
  },
  receteOlustur(data) {
    return apiClient.post('/uretim/receteler', data)
  },
  receteGuncelle(id, data) {
    return apiClient.put(`/uretim/receteler/${id}`, data)
  },
  receteSil(id) {
    return apiClient.delete(`/uretim/receteler/${id}`)
  },
  emirler() {
    return apiClient.get('/uretim/emirler')
  },
  emirlerFiltreli(params = {}) {
    return apiClient.get('/uretim/emirler/filtreli', { params })
  },
  emirOlustur(data) {
    return apiClient.post('/uretim/emirler', data)
  },
  emirBaslat(id) {
    return apiClient.post(`/uretim/emirler/${id}/baslat`)
  },
  emirTamamla(id, data) {
    return apiClient.post(`/uretim/emirler/${id}/tamamla`, data || {})
  },
  emirIptal(id, aciklama) {
    return apiClient.post(`/uretim/emirler/${id}/iptal`, { aciklama })
  },
  emirGecmis(id) {
    return apiClient.get(`/uretim/emirler/${id}/gecmis`)
  },
  emirHatAta(id, hatId) {
    return apiClient.put(`/uretim/emirler/${id}/hat`, null, { params: { hatId } })
  },
  hatlar() {
    return apiClient.get('/uretim/hatlar')
  },
  hatOlustur(data) {
    return apiClient.post('/uretim/hatlar', data)
  },
  hatGuncelle(id, data) {
    return apiClient.put(`/uretim/hatlar/${id}`, data)
  },
  hatSil(id) {
    return apiClient.delete(`/uretim/hatlar/${id}`)
  },
  satinalmaTalebi(id) {
    return apiClient.post(`/uretim/emirler/${id}/satinalma-talebi`)
  },
  siparistenEmir(siparisId) {
    return apiClient.post(`/uretim/emirler/siparisten/${siparisId}`)
  },
  ihtiyac(urunId, miktar) {
    return apiClient.get('/uretim/ihtiyac', { params: { urunId, miktar } })
  },
  ozet() {
    return apiClient.get('/uretim/ozet')
  },
  analiz(params = {}) {
    return apiClient.get('/uretim/analiz', { params })
  },
  takvim(params = {}) {
    return apiClient.get('/uretim/takvim', { params })
  }
}

export const stokDuzeltmeAPI = {
  gecmis() {
    return apiClient.get('/stok-duzeltme')
  },
  duzelt(data) {
    return apiClient.post('/stok-duzeltme', data)
  }
}

export const stokSayimAPI = {
  getAll(params = { size: 500 }) {
    return apiClient.get('/stok-sayim', { params })
  },
  ozet() {
    return apiClient.get('/stok-sayim/ozet')
  },
  filtreli(params = {}) {
    return apiClient.get('/stok-sayim/filtreli', { params })
  },
  getById(id) {
    return apiClient.get(`/stok-sayim/${id}`)
  },
  create(data) {
    return apiClient.post('/stok-sayim', data)
  },
  update(id, data) {
    return apiClient.put(`/stok-sayim/${id}`, data)
  },
  durumGuncelle(id, durum) {
    return apiClient.put(`/stok-sayim/${id}/durum`, { durum })
  },
  tara(data) {
    return apiClient.post('/stok-sayim/tarama', data)
  },
  delete(id) {
    return apiClient.delete(`/stok-sayim/${id}`)
  }
}

/**
 * Stok Zekasi API: uyumluluk/alternatif, rulo, lokasyon, siparis toplama,
 * rezervasyon, sayim oturumu, yaslandirma ve hareket gecmisi.
 */
export const stokZekasiAPI = {
  ozet() {
    return apiClient.get('/stok-zekasi/ozet')
  },
  iliskiler(params = {}) {
    return apiClient.get('/stok-zekasi/iliskiler', { params })
  },
  iliskiKaydet(data) {
    return apiClient.post('/stok-zekasi/iliskiler', data)
  },
  iliskiSil(id) {
    return apiClient.delete(`/stok-zekasi/iliskiler/${id}`)
  },
  uyumluUrunler(stokId) {
    return apiClient.get(`/stok-zekasi/stoklar/${stokId}/uyumlu`)
  },
  alternatifler(stokId) {
    return apiClient.get(`/stok-zekasi/stoklar/${stokId}/alternatifler`)
  },
  rulolar(params = {}) {
    return apiClient.get('/stok-zekasi/rulolar', { params })
  },
  ruloGiris(data) {
    return apiClient.post('/stok-zekasi/rulo-giris', data)
  },
  ruloCikis(data) {
    return apiClient.post('/stok-zekasi/rulo-cikis', data)
  },
  lokasyonlar(params = {}) {
    return apiClient.get('/stok-zekasi/lokasyonlar', { params })
  },
  lokasyonKaydet(data) {
    return apiClient.post('/stok-zekasi/lokasyonlar', data)
  },
  lokasyonSil(id) {
    return apiClient.delete(`/stok-zekasi/lokasyonlar/${id}`)
  },
  lokasyonStokAyarla(id, data) {
    return apiClient.put(`/stok-zekasi/lokasyonlar/${id}/stok`, data)
  },
  yaslandirma() {
    return apiClient.get('/stok-zekasi/yaslandirma')
  },
  hareketGecmisi(stokId, params = {}) {
    return apiClient.get(`/stok-zekasi/stoklar/${stokId}/hareket-gecmisi`, { params })
  },
  toplamalar(params = {}) {
    return apiClient.get('/stok-zekasi/toplamalar', { params })
  },
  toplamaOlustur(data) {
    return apiClient.post('/stok-zekasi/toplamalar', data)
  },
  toplama(id) {
    return apiClient.get(`/stok-zekasi/toplamalar/${id}`)
  },
  toplamaTara(id, barkod) {
    return apiClient.post(`/stok-zekasi/toplamalar/${id}/tara`, { barkod })
  },
  kalemTopla(id, kalemId, data) {
    return apiClient.post(`/stok-zekasi/toplamalar/${id}/kalem/${kalemId}/topla`, data)
  },
  kalemFarkNedeni(id, kalemId, neden) {
    return apiClient.put(`/stok-zekasi/toplamalar/${id}/kalem/${kalemId}/fark-nedeni`, { neden })
  },
  toplamaTamamla(id) {
    return apiClient.post(`/stok-zekasi/toplamalar/${id}/tamamla`)
  },
  toplamaIptal(id) {
    return apiClient.post(`/stok-zekasi/toplamalar/${id}/iptal`)
  },
  sayimOturumlari() {
    return apiClient.get('/stok-zekasi/sayim-oturumlari')
  },
  sayimOturumuOlustur(data = {}) {
    return apiClient.post('/stok-zekasi/sayim-oturumlari', data)
  },
  sayimOturumu(id) {
    return apiClient.get(`/stok-zekasi/sayim-oturumlari/${id}`)
  },
  sayimTara(id, barkod, adet) {
    return apiClient.post(`/stok-zekasi/sayim-oturumlari/${id}/tara`, { barkod, adet })
  },
  sayimSatirGuncelle(id, satirId, sayilanMiktar) {
    return apiClient.put(`/stok-zekasi/sayim-oturumlari/${id}/satir/${satirId}`, { sayilanMiktar })
  },
  sayimTamamla(id) {
    return apiClient.post(`/stok-zekasi/sayim-oturumlari/${id}/tamamla`)
  },
  sayimIptal(id) {
    return apiClient.post(`/stok-zekasi/sayim-oturumlari/${id}/iptal`)
  }
}
