import { apiClient } from '../client.js'

// Anasayfa (dashboard) uclari.
// NOT: Mevcut `getData()` legacy tek-uç sozlesmesini korur; yeni anasayfa
// parcali uclari kullanir (ozet -> gorevler/icgoruler -> grafikler/akis).
export const dashboardAPI = {
  getData() {
    return apiClient.get('/dashboard')
  },
  // `params` verilmezse backend varsayilani (BU_AY) kullanilir; eski cagrilar
  // parametresiz calismaya devam eder.
  ozet(params) {
    return params
      ? apiClient.get('/dashboard/ozet', { params })
      : apiClient.get('/dashboard/ozet')
  },
  gorevler() {
    return apiClient.get('/dashboard/gorevler')
  },
  // Vadesi aralikta olan faturalar (en fazla 93 gun, en fazla 200 kayit).
  vadeler(params) {
    return apiClient.get('/dashboard/vadeler', { params })
  },
  // `params` (or. { donem }) verilmezse eski parametresiz cagri korunur.
  grafikler(params) {
    return params
      ? apiClient.get('/dashboard/grafikler', { params })
      : apiClient.get('/dashboard/grafikler')
  },
  akis(params) {
    return apiClient.get('/dashboard/akis', { params })
  },
  icgoruler() {
    return apiClient.get('/dashboard/icgoruler')
  },
  // Secili donem icin urun/cari bazli kar-marj analizi.
  karAnalizi(params) {
    return apiClient.get('/dashboard/kar-analizi', { params })
  },
  // Finans kokpiti: tek istekte ozet, kritik durum ve dort finans bolumu.
  kokpit(params) {
    return apiClient.get('/dashboard/kokpit', { params })
  },
  tercihGetir() {
    return apiClient.get('/dashboard/tercihler')
  },
  tercihKaydet(data) {
    return apiClient.put('/dashboard/tercihler', data)
  }
}

export const raporAPI = {
  cariEkstre(params) {
    return apiClient.get('/raporlar/cari-ekstre', { params })
  },
  gelirGider(params) {
    return apiClient.get('/raporlar/gelir-gider', { params })
  },
  kdv(params) {
    return apiClient.get('/raporlar/kdv', { params })
  },
  yaslandirma(params) {
    // `referansTarih` verilmezse backend bugünü esas alır.
    return apiClient.get('/raporlar/yaslandirma', { params })
  },
  kdvBeyanname(donem) {
    return apiClient.get('/raporlar/kdv-beyanname', { params: { donem } })
  },
  baBs(params) {
    return apiClient.get('/raporlar/ba-bs', { params })
  },
  cariKarlilik(params) {
    return apiClient.get('/raporlar/cari-karlilik', { params })
  },
  tedarikciUrunler() {
    return apiClient.get('/raporlar/tedarikci-urunler')
  },
  urunKarlilik() {
    return apiClient.get('/raporlar/urun-karlilik')
  },
  stokDegerleme() {
    return apiClient.get('/raporlar/stok-degerleme')
  },
  siparisOnerisi() {
    return apiClient.get('/raporlar/siparis-onerisi')
  },
  temsilciPerformans(params) {
    return apiClient.get('/raporlar/temsilci-performans', { params })
  },
  nakitAkisiProjeksiyonu(gun = 30) {
    return apiClient.get('/raporlar/nakit-akisi-projeksiyonu', { params: { gun } })
  },
  nakitAkisiSenaryosu(data) {
    return apiClient.post('/ai/nakit-akisi-senaryosu', data)
  },
  aiKullanim() {
    return apiClient.get('/ai/kullanim', { meta: { sessiz: true } })
  },
  butceGerceklesen(params) {
    return apiClient.get('/raporlar/butce-gerceklesen', { params })
  },
  butceGerceklesenPdf(params) {
    return apiClient.get('/raporlar/butce-gerceklesen/pdf', { params, responseType: 'blob' })
  },
  cariEkstrePdf(params) {
    return apiClient.get('/raporlar/cari-ekstre/pdf', { params, responseType: 'blob' })
  },
  yaslandirmaPdf(params) {
    return apiClient.get('/raporlar/yaslandirma/pdf', { params, responseType: 'blob' })
  },
  gelirGiderPdf(params) {
    return apiClient.get('/raporlar/gelir-gider/pdf', { params, responseType: 'blob' })
  },
  cariKarlilikPdf(params) {
    return apiClient.get('/raporlar/cari-karlilik/pdf', { params, responseType: 'blob' })
  },
  pivot(params) {
    return apiClient.get('/raporlar/pivot', { params })
  },
  karlilikAnalizi(params) {
    return apiClient.get('/raporlar/karlilik-analizi', { params })
  },
  karlilikDetay(params) {
    return apiClient.get('/raporlar/karlilik-detay', { params })
  },
  stokKar360(params) {
    return apiClient.get('/raporlar/stok-kar-360', { params })
  },
  calisanPerformans360() {
    return apiClient.get('/raporlar/calisan-performans-360')
  },
  musteriSegment() {
    return apiClient.get('/raporlar/musteri-segment')
  },
  faturaGecmis(params) {
    return apiClient.get('/raporlar/fatura-gecmis', { params })
  },
  faturaGecmisPdf(params) {
    return apiClient.get('/raporlar/fatura-gecmis/pdf', { params, responseType: 'blob' })
  },
  faturaGecmisExcel(params) {
    return apiClient.get('/raporlar/fatura-gecmis/excel', { params, responseType: 'blob' })
  },
  epostaGonderPdf(pdfBlob, alici, baslik, dosyaAdi) {
    const fd = new FormData()
    const parca = pdfBlob instanceof Blob ? pdfBlob : new Blob([pdfBlob != null ? pdfBlob : ''])
    const ad = typeof dosyaAdi === 'string' && dosyaAdi ? dosyaAdi : 'rapor.pdf'
    fd.append('dosya', parca, ad)
    fd.append('alici', alici != null ? String(alici) : '')
    if (typeof baslik === 'string' && baslik) fd.append('baslik', baslik)
    if (typeof dosyaAdi === 'string' && dosyaAdi) fd.append('dosyaAdi', dosyaAdi)
    return apiClient.post('/raporlar/eposta', fd, { headers: { 'Content-Type': 'multipart/form-data' } })
  }
}

export const perakendeRaporAPI = {
  zRaporu(params = {}) {
    return apiClient.get('/raporlar/perakende/z-raporu', { params })
  },
  subePerformansi(params = {}) {
    return apiClient.get('/raporlar/perakende/sube-performansi', { params })
  },
  stokDevir(params = {}) {
    return apiClient.get('/raporlar/perakende/stok-devir', { params })
  },
  kampanyaSadakat(params = {}) {
    return apiClient.get('/raporlar/perakende/kampanya-sadakat', { params })
  },
  kasiyerPerformansi(params = {}) {
    return apiClient.get('/raporlar/perakende/kasiyer-performansi', { params })
  }
}

export const yoneticiKokpitAPI = {
  getVeriler(params) {
    return apiClient.get('/yonetici-kokpit', { params })
  },
  hedefKaydet(data) {
    return apiClient.post('/yonetici-kokpit/hedef', data)
  },
  karlilikAnalizi(params) {
    return apiClient.get('/yonetici-kokpit/karlilik-analizi', { params })
  }
}

