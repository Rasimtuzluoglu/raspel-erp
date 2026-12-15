const AUTH_ANAHTAR = 'raspel_erp_auth'
const OTURUM_POLITIKA_ANAHTAR = 'raspel_erp_session_politika_v2'

const oturum = (rol) => ({
  kullanici: {
    id: rol === 'ADMIN' ? 1 : 9,
    username: rol === 'ADMIN' ? 'admin' : 'muhasebe',
    displayName: rol === 'ADMIN' ? 'Test Yönetici' : 'Test Muhasebe',
    role: rol,
    sahaKullanici: false
  },
  companyName: 'Test Şirketi',
  sirketId: 1,
  sirketAdi: 'Test Şirketi',
  yetkiler: rol === 'ADMIN' ? ['*'] : ['RAPOR_READ'],
  tokenExpiresAt: Date.now() + 60 * 60 * 1000
})

const girisKur = (rol) => ({
  onBeforeLoad(win) {
    win.localStorage.setItem(AUTH_ANAHTAR, JSON.stringify(oturum(rol)))
    win.localStorage.setItem(OTURUM_POLITIKA_ANAHTAR, '1')
    win.localStorage.setItem('raspel_gorulen_surum', '1.1.0')
    win.localStorage.setItem('raspel_erp_onboarding_atlandi', '1')
    win.localStorage.setItem('raspel_gosterilen_ipuclari', '[]')
  }
})

const anomaliler = () => [
  {
    id: 'a1',
    tur: 'MUKERRER_FATURA',
    seviye: 'YUKSEK',
    baslik: 'Mükerrer fatura şüphesi',
    aciklama: 'Aynı gün ve aynı tutarda iki fatura kesilmiş.',
    oneri: 'Fatura numaralarını karşılaştırın.',
    ilgiliKayitId: 11,
    ilgiliKayitNo: 'FTR-2026-000011',
    durum: null,
    durumSebebi: null,
    sorumluId: 5,
    sorumluAd: 'Ayşe Yönetici',
    cariId: 1,
    cariAd: 'Acme Ltd.',
    tutar: 100,
    snoozeUntil: null,
    tespitTarihi: '2026-11-28T10:15:00'
  },
  {
    id: 'a2',
    tur: 'MUKERRER_FATURA',
    seviye: 'ORTA',
    baslik: 'Mükerrer fatura şüphesi (2)',
    aciklama: 'Aynı gün ikinci fatura.',
    oneri: 'Fatura numaralarını karşılaştırın.',
    ilgiliKayitId: 12,
    ilgiliKayitNo: 'FTR-2026-000012',
    durum: null,
    durumSebebi: null,
    sorumluId: null,
    sorumluAd: null,
    cariId: 1,
    cariAd: 'Acme Ltd.',
    tutar: 200,
    snoozeUntil: null,
    tespitTarihi: '2026-11-28T10:15:00'
  },
  {
    id: 'a3',
    tur: 'MUKERRER_ODEME',
    seviye: 'YUKSEK',
    baslik: 'Mükerrer ödeme şüphesi',
    aciklama: 'Aynı faturaya iki tahsilat.',
    oneri: 'Hareketleri karşılaştırın.',
    ilgiliKayitId: 36,
    ilgiliKayitNo: 'FTR-2026-000012',
    durum: 'INCELENDI',
    durumSebebi: null,
    sorumluId: 5,
    sorumluAd: 'Ayşe Yönetici',
    cariId: 2,
    cariAd: 'Beta Market',
    tutar: 120000,
    snoozeUntil: null,
    tespitTarihi: '2026-11-27T16:40:00'
  },
  {
    id: 'a4',
    tur: 'YUKSEK_TUTAR',
    seviye: 'DUSUK',
    baslik: 'Gizlenen izleme sinyali',
    aciklama: 'Düşük öncelikli izleme kaydı.',
    oneri: 'Gerekirse tekrar açın.',
    ilgiliKayitId: 13,
    ilgiliKayitNo: 'FTR-2026-000013',
    durum: 'YOK_SAYILDI',
    durumSebebi: 'Mükerrer değil',
    sorumluId: null,
    sorumluAd: null,
    cariId: 2,
    cariAd: 'Beta Market',
    tutar: 600,
    snoozeUntil: null,
    tespitTarihi: '2026-11-26T09:05:00'
  },
  {
    id: 'a5',
    tur: 'MUKERRER_FATURA',
    seviye: 'YUKSEK',
    baslik: 'Ertelenen mükerrer fatura',
    aciklama: 'Daha sonra incelenecek.',
    oneri: 'Erteleme süresini bekleyin.',
    ilgiliKayitId: 15,
    ilgiliKayitNo: 'FTR-2026-000015',
    durum: null,
    durumSebebi: null,
    sorumluId: null,
    sorumluAd: null,
    cariId: 1,
    cariAd: 'Acme Ltd.',
    tutar: 300,
    snoozeUntil: '2099-01-01T00:00:00',
    tespitTarihi: '2026-11-25T08:00:00'
  }
]

const kullanicilar = () => [
  { id: 5, ad: 'Ayşe Yönetici', rol: 'ADMIN' },
  { id: 6, ad: 'Mehmet Muhasebe', rol: 'MUHASEBE' }
]

const cokluAnomaliler = (adet = 45) => Array.from({ length: adet }, (_, i) => ({
  id: `p${i + 1}`,
  tur: 'MUKERRER_FATURA',
  seviye: i % 2 === 0 ? 'YUKSEK' : 'ORTA',
  baslik: `Toplu bulgu ${i + 1}`,
  aciklama: 'Sayfalama testi',
  oneri: 'İnceleyin',
  ilgiliKayitId: 1000 + i,
  ilgiliKayitNo: `FTR-P-${String(i + 1).padStart(4, '0')}`,
  durum: null,
  durumSebebi: null,
  sorumluId: null,
  sorumluAd: null,
  cariId: 1,
  cariAd: 'Acme Ltd.',
  tutar: 100 + i,
  snoozeUntil: null,
  tespitTarihi: new Date(Date.UTC(2026, 10, 28, 10, 0, 0) - i * 60000).toISOString()
}))

const seviyeSira = { YUKSEK: 0, ORTA: 1, DUSUK: 2 }

const etkinDurum = (a) => {
  if (a.snoozeUntil && Date.parse(a.snoozeUntil) > Date.now()) return 'ERTELENDI'
  return a.durum || 'ACIK'
}

const sunucuOzet = (liste) => ({
  toplam: liste.length,
  acik: liste.filter((a) => etkinDurum(a) === 'ACIK').length,
  yuksek: liste.filter((a) => a.seviye === 'YUKSEK'
    && !['YOK_SAYILDI', 'ERTELENDI'].includes(etkinDurum(a))).length,
  incelendi: liste.filter((a) => etkinDurum(a) === 'INCELENDI').length,
  gizlenen: liste.filter((a) => etkinDurum(a) === 'YOK_SAYILDI').length,
  ertelenen: liste.filter((a) => etkinDurum(a) === 'ERTELENDI').length,
  atanmamis: liste.filter((a) => a.sorumluId == null
    && !['YOK_SAYILDI', 'ERTELENDI'].includes(etkinDurum(a))).length
})

const tekDeger = (deger) => (Array.isArray(deger) ? deger[0] : deger)

const sayfaYaniti = (liste, query = {}) => {
  const durum = String(tekDeger(query.durum) || 'AKTIF')
  const seviyeHam = tekDeger(query.seviye)
  const seviyeler = seviyeHam ? String(seviyeHam).split(',') : []
  const q = tekDeger(query.q) ? String(tekDeger(query.q)).toLocaleLowerCase('tr-TR') : ''
  const sorumluHam = tekDeger(query.sorumluId)
  const sorumluId = sorumluHam == null || sorumluHam === '' ? null : Number(sorumluHam)
  const page = Math.max(0, Number(tekDeger(query.page)) || 0)
  const size = Math.max(1, Math.min(Number(tekDeger(query.size)) || 20, 100))

  const filtreli = liste
    .filter((a) => {
      const d = etkinDurum(a)
      if (durum === 'AKTIF') {
        if (d !== 'ACIK' && d !== 'INCELENDI') return false
      } else if (durum !== 'TUMU' && d !== durum) return false
      if (seviyeler.length && !seviyeler.includes(a.seviye)) return false
      const tur = tekDeger(query.tur)
      if (tur && tur !== 'TUMU' && a.tur !== tur) return false
      if (sorumluId === -1 && a.sorumluId != null) return false
      if (sorumluId !== null && sorumluId !== -1
        && String(a.sorumluId ?? '') !== String(sorumluId)) return false
      if (q) {
        const havuz = [a.baslik, a.aciklama, a.oneri, a.ilgiliKayitNo, a.cariAd]
          .map((x) => (x == null ? '' : String(x)))
          .join(' ')
          .toLocaleLowerCase('tr-TR')
        if (!havuz.includes(q)) return false
      }
      return true
    })
    .sort((a, b) => {
      const fark = (seviyeSira[a.seviye] ?? 3) - (seviyeSira[b.seviye] ?? 3)
      if (fark !== 0) return fark
      return String(b.tespitTarihi || '').localeCompare(String(a.tespitTarihi || ''))
    })

  const bas = Math.min(page * size, filtreli.length)
  return {
    content: filtreli.slice(bas, bas + size),
    totalElements: filtreli.length,
    page,
    size,
    totalPages: Math.ceil(filtreli.length / size),
    ozet: sunucuOzet(liste)
  }
}

const kayitAnahtari = (req) => decodeURIComponent(req.url.split('/anomaliler/')[1].split('/')[0])

const apiHazirla = (rol = 'ADMIN', anomaliListesi = anomaliler()) => {
  const liste = anomaliListesi.map((a) => ({ ...a }))
  const bul = (id) => liste.find((a) => a.id === id)
  const sorumluAd = (id) => kullanicilar().find((k) => k.id === Number(id))?.ad || null

  // Kok-goreli desen: `**/api/**` Vite dev'de `/src/api/index.js` modulunu de
  // yakalayip uygulamanin acilmasini engelliyordu (CI preview'da gorunmez).
  cy.intercept('GET', '/api/**', { statusCode: 200, body: [] })
  cy.intercept('GET', '**/api/kullanicilar/ben', {
    statusCode: 200,
    body: oturum(rol).kullanici
  }).as('ben')
  // Guard artik yetkileri sunucudan bekliyor; rol tanimi mock'lanmazsa
  // MUHASEBE gibi roller RAPOR_READ iznini alamayip /yetki-reddi'ne duser.
  cy.intercept('GET', '**/api/yetkiler/roller', {
    statusCode: 200,
    body: [{ ad: rol, yetkiler: (oturum(rol).yetkiler || []).map((kod) => ({ kod })) }]
  }).as('roller')
  cy.intercept('GET', '**/api/anomaliler/sorumlular', {
    statusCode: 200,
    body: kullanicilar()
  }).as('sorumlular')
  cy.intercept('GET', '**/api/anomaliler/sayfa*', (req) => {
    const url = new URL(req.url)
    const sorgu = Object.fromEntries(url.searchParams.entries())
    req.reply({ statusCode: 200, body: sayfaYaniti(liste, sorgu) })
  }).as('sayfa')
  cy.intercept('GET', '**/api/anomaliler/ozet', {
    statusCode: 200,
    body: sunucuOzet(liste)
  }).as('ozet')

  cy.intercept('GET', '**/api/anomaliler/vaka*', (req) => {
    const url = new URL(req.url)
    const tur = url.searchParams.get('tur')
    const cariId = url.searchParams.get('cariId')
    const uyeler = liste.filter((a) => a.tur === tur
      && String(a.cariId ?? '') === (cariId ?? ''))
    const sayfaDisi = uyeler[0]
      ? [{ ...uyeler[0], id: 'sayfa-disi', baslik: 'Sayfa dışı mükerrer kayıt' }]
      : []
    req.reply({
      statusCode: 200,
      body: {
        tur,
        cariId: cariId ? Number(cariId) : null,
        adet: uyeler.length + sayfaDisi.length,
        toplamTutar: 0,
        uyeler: [...uyeler, ...sayfaDisi]
      }
    })
  }).as('vaka')

  cy.intercept('GET', '**/api/anomaliler/kural-ayarlari', {
    statusCode: 200,
    body: { yuksekTutarEsik: 500000, varsayilanYuksekTutarEsik: 500000 }
  }).as('kuralAyarlari')

  cy.intercept('PUT', '**/api/anomaliler/kural-ayarlari', (req) => {
    req.reply({
      statusCode: 200,
      body: {
        yuksekTutarEsik: req.body.yuksekTutarEsik,
        varsayilanYuksekTutarEsik: 500000
      }
    })
  }).as('kuralKaydet')

  cy.intercept('POST', '**/api/anomaliler/kural-ayarlari/dry-run', (req) => {
    req.reply({
      statusCode: 200,
      body: {
        yuksekTutarEsik: req.body.yuksekTutarEsik,
        mevcutEsik: 500000,
        yuksekTutarAdet: 3,
        toplamAdet: 8,
        ornekler: [
          { id: 'o1', baslik: 'Örnek yüksek tutar 1', kayitNo: 'FTR-2026-000021', tutar: 450000 },
          { id: 'o2', baslik: 'Örnek yüksek tutar 2', kayitNo: 'FTR-2026-000022', tutar: 480000 },
          { id: 'o3', baslik: 'Örnek yüksek tutar 3', kayitNo: 'FTR-2026-000023', tutar: 510000 },
          { id: 'o4', baslik: 'Örnek yüksek tutar 4', kayitNo: 'FTR-2026-000024', tutar: 540000 },
          { id: 'o5', baslik: 'Örnek yüksek tutar 5', kayitNo: 'FTR-2026-000025', tutar: 570000 }
        ]
      }
    })
  }).as('kuralDryRun')

  cy.intercept('PUT', '**/api/anomaliler/toplu-durum', (req) => {
    for (const id of req.body.anahtarlar || []) {
      const kayit = bul(id)
      if (kayit) {
        kayit.durum = req.body.durum === 'ACIK' ? null : req.body.durum
        kayit.durumSebebi = req.body.durum === 'ACIK' ? null : (req.body.sebep || null)
      }
    }
    req.reply({ statusCode: 204 })
  }).as('topluDurum')

  cy.intercept('PUT', '**/api/anomaliler/toplu-ata', (req) => {
    for (const id of req.body.anahtarlar || []) {
      const kayit = bul(id)
      if (kayit) {
        kayit.sorumluId = req.body.sorumluId ?? null
        kayit.sorumluAd = sorumluAd(req.body.sorumluId)
      }
    }
    req.reply({ statusCode: 204 })
  }).as('topluAta')

  cy.intercept('PUT', '**/api/anomaliler/toplu-ertele', (req) => {
    for (const id of req.body.anahtarlar || []) {
      const kayit = bul(id)
      if (kayit) {
        kayit.snoozeUntil = req.body.gun > 0
          ? new Date(Date.now() + req.body.gun * 86400000).toISOString()
          : null
      }
    }
    req.reply({ statusCode: 204 })
  }).as('topluErtele')

  cy.intercept('PUT', '**/api/anomaliler/*/durum', (req) => {
    const kayit = bul(kayitAnahtari(req))
    if (kayit) {
      kayit.durum = req.body.durum === 'ACIK' ? null : req.body.durum
      kayit.durumSebebi = req.body.durum === 'ACIK' ? null : (req.body.sebep || null)
    }
    req.reply({ statusCode: 204 })
  }).as('durum')

  cy.intercept('PUT', '**/api/anomaliler/*/ata', (req) => {
    const kayit = bul(kayitAnahtari(req))
    if (kayit) {
      kayit.sorumluId = req.body.sorumluId ?? null
      kayit.sorumluAd = sorumluAd(req.body.sorumluId)
    }
    req.reply({ statusCode: 204 })
  }).as('ata')

  cy.intercept('PUT', '**/api/anomaliler/*/ertele', (req) => {
    const kayit = bul(kayitAnahtari(req))
    if (kayit) {
      kayit.snoozeUntil = req.body.gun > 0
        ? new Date(Date.now() + req.body.gun * 86400000).toISOString()
        : null
    }
    req.reply({ statusCode: 204 })
  }).as('ertele')
}

const ziyaret = (rol = 'ADMIN', yol = '/anomaliler') => {
  cy.visit(yol, girisKur(rol))
  cy.wait('@sayfa')
  cy.wait('@sorumlular')
}

const sorguParametreleri = (request) => new URL(request.url).searchParams

describe('Anomaliler - gelen kutusu', () => {
  it('özet sayaçları, filtreler ve satır durumları tutarlıdır', () => {
    apiHazirla()
    ziyaret()

    cy.get('[data-test="anomali-satir"]').should('have.length', 3)
    cy.get('[data-test="anomali-cip-ACIK"] .anomali-ozet-deger').should('have.text', '2')
    cy.get('[data-test="anomali-cip-YUKSEK"] .anomali-ozet-deger').should('have.text', '2')
    cy.get('[data-test="anomali-cip-INCELENDI"] .anomali-ozet-deger').should('have.text', '1')
    cy.get('[data-test="anomali-cip-YOK_SAYILDI"] .anomali-ozet-deger').should('have.text', '1')
    cy.get('[data-test="anomali-cip-ERTELENEN"] .anomali-ozet-deger').should('have.text', '1')
    cy.get('[data-test="anomali-kural-ayarlari"]').should('be.visible')

    cy.get('[data-test="anomali-satir"]').first().find('[data-test="anomali-durum"]').should('have.text', 'Açık')

    cy.get('[data-test="anomali-cip-YOK_SAYILDI"]').click()
    cy.get('[data-test="anomali-satir"]').should('have.length', 1)
    cy.get('[data-test="anomali-satir"] [data-test="anomali-durum"]').should('have.text', 'Yok sayıldı')

    cy.get('[data-test="anomali-cip-YOK_SAYILDI"]').click()
    cy.get('[data-test="anomali-satir"]').should('have.length', 3)

    cy.get('[data-test="anomali-arama"]').type('FTR-2026-000011')
    cy.get('[data-test="anomali-satir"]').should('have.length', 1)
    cy.get('[data-test="anomali-satir"]').should('contain', 'Mükerrer fatura şüphesi')
  })

  it('500 hatasında hata paneli gösterir, başarı boş durumu göstermez', () => {
    apiHazirla()
    cy.intercept('GET', '**/api/anomaliler/sayfa*', {
      statusCode: 500,
      body: { message: 'Sunucu hatası' }
    }).as('anomalilerHata')
    cy.visit('/anomaliler', girisKur('ADMIN'))
    cy.wait('@anomalilerHata')

    cy.get('[data-test="anomali-hata"]').should('be.visible').and('contain', 'Anomaliler yüklenemedi')
    cy.get('[data-test="anomali-hata"]').find('button').should('contain', 'Tekrar Dene')
    cy.get('[data-test="anomali-bos"]').should('not.exist')
    cy.contains('Harika').should('not.exist')
  })

  it('gerçek boş durumda sade mesaj gösterir', () => {
    apiHazirla('ADMIN', [])
    ziyaret()

    cy.get('[data-test="anomali-bos"]').should('be.visible').and('contain', 'Açık bulgu yok')
    cy.get('[data-test="anomali-hata"]').should('not.exist')
    cy.get('[data-test="anomali-satir"]').should('not.exist')
  })

  it('satır çekmecesi incelendi aksiyonunu PUT eder', () => {
    apiHazirla()
    ziyaret()

    cy.get('[data-test="anomali-satir"]').first().click()
    cy.get('[data-test="anomali-detay-baslik"]').should('be.visible').and('contain', 'Mükerrer fatura şüphesi')
    cy.get('[data-test="anomali-detay"]').should('contain', 'FTR-2026-000011')
    cy.get('[data-test="anomali-kaynak"]').should('be.visible')

    cy.get('[data-test="anomali-incelendi"]').click()
    cy.wait('@durum').its('request.body').should('deep.include', { durum: 'INCELENDI' })

    cy.get('[data-test="anomali-satir"]').first().find('[data-test="anomali-durum"]').should('have.text', 'İncelendi')
  })

  it('kaynak bağlantısı faturaya gider', () => {
    apiHazirla()
    ziyaret()

    cy.get('[data-test="anomali-satir"]').first().click()
    cy.get('[data-test="anomali-kaynak"]').click()

    cy.url().should('include', '/faturalar')
    cy.url().should('include', 'no=FTR-2026-000011')
  })

  it('yok say sebep zorunludur ve sebeple PUT eder', () => {
    apiHazirla()
    ziyaret()

    cy.get('[data-test="anomali-satir"]').first().click()
    cy.get('[data-test="anomali-yoksay"]').click()

    cy.get('[data-test="anomali-sebep"]').should('be.visible')
    cy.get('[data-test="anomali-sebep-onay"]').should('be.disabled')

    cy.get('[data-test="anomali-sebep"]')
      .invoke('val', 'Farklı siparişlere ait')
      .trigger('input')
    cy.get('[data-test="anomali-sebep"]').should('have.value', 'Farklı siparişlere ait')
    cy.get('[data-test="anomali-sebep-onay"]').should('not.be.disabled').click()
    cy.wait('@durum').its('request.body').should('deep.include', {
      durum: 'YOK_SAYILDI',
      sebep: 'Farklı siparişlere ait'
    })

    cy.get('[data-test="anomali-satir"]').should('have.length', 2)
  })

  it('satır seçimi ve toplu İncelendi PUT gövdesini doğru üretir', () => {
    apiHazirla()
    ziyaret()

    cy.get('[data-test="anomali-sec"]').eq(0).click()
    cy.get('[data-test="anomali-sec"]').eq(1).click()

    cy.get('[data-test="anomali-toplu-bar"]').should('be.visible').and('contain', '2 seçili')
    cy.get('[data-test="anomali-toplu-incelendi"]').click()
    cy.wait('@topluDurum').its('request.body').should('deep.include', {
      anahtarlar: ['a1', 'a3'],
      durum: 'INCELENDI'
    })

    cy.get('[data-test="anomali-toplu-bar"]').should('not.exist')
  })

  it('tümünü seç görünen satırları seçer ve seçim temizlenir', () => {
    apiHazirla()
    ziyaret()

    cy.get('[data-test="anomali-tumunu-sec"]').click()
    cy.get('[data-test="anomali-toplu-bar"]').should('contain', '3 seçili')
    cy.get('[data-test="anomali-sec"]').should('have.length', 3)

    cy.get('[data-test="anomali-toplu-temizle"]').click()
    cy.get('[data-test="anomali-toplu-bar"]').should('not.exist')
  })

  it('toplu yok say sebep zorunludur ve gövdeyi doğru gönderir', () => {
    apiHazirla()
    ziyaret()

    cy.get('[data-test="anomali-sec"]').eq(0).click()
    cy.get('[data-test="anomali-toplu-yoksay"]').click()

    cy.get('[data-test="anomali-sebep"]').should('be.visible')
    cy.get('[data-test="anomali-sebep-onay"]').should('be.disabled')

    cy.get('[data-test="anomali-sebep"]')
      .invoke('val', 'Toplu inceleme sonucu')
      .trigger('input')
    cy.get('[data-test="anomali-sebep-onay"]').should('not.be.disabled').click()
    cy.wait('@topluDurum').its('request.body').should('deep.include', {
      anahtarlar: ['a1'],
      durum: 'YOK_SAYILDI',
      sebep: 'Toplu inceleme sonucu'
    })
  })

  it('toplu ata seçilen kullanıcıyı gönderir', () => {
    apiHazirla()
    ziyaret()

    cy.get('[data-test="anomali-sec"]').eq(0).click()
    cy.get('[data-test="anomali-sec"]').eq(1).click()
    cy.get('[data-test="anomali-toplu-ata"]').click()

    cy.get('[data-test="anomali-ata-sec"]').select('5')
    cy.get('[data-test="anomali-toplu-ata-onay"]').click()
    cy.wait('@topluAta').its('request.body').should('deep.include', {
      anahtarlar: ['a1', 'a3'],
      sorumluId: 5
    })
  })

  it('çekmeceden tekil sorumlu ataması PUT eder ve satırı günceller', () => {
    apiHazirla()
    ziyaret()

    cy.get('[data-test="anomali-satir"]').first().click()
    cy.get('[data-test="anomali-sorumlu-sec"]').select('6')
    cy.wait('@ata').its('request.body').should('deep.include', { sorumluId: 6 })

    cy.get('[data-test="anomali-satir"]').first()
      .find('[data-test="anomali-sorumlu"]').should('contain', 'Mehmet Muhasebe')
  })

  it('sorumlu filtresi atanmamış kayıtları getirir', () => {
    apiHazirla()
    ziyaret()

    cy.get('[data-test="anomali-filtre-sorumlu"]').click()
    cy.get('.p-select-option').contains('Atanmamış').click()

    cy.get('[data-test="anomali-satir"]').should('have.length', 1)
    cy.get('[data-test="anomali-satir"]').should('contain', 'Mükerrer fatura şüphesi (2)')
  })

  it('ertelenen filtresi yalnız ertelenen kaydı rozetle gösterir', () => {
    apiHazirla()
    ziyaret()

    cy.get('[data-test="anomali-cip-ERTELENEN"]').should('contain', '1')
    cy.get('[data-test="anomali-cip-ERTELENEN"]').click()

    cy.get('[data-test="anomali-satir"]').should('have.length', 1)
    cy.get('[data-test="anomali-satir"]').should('contain', 'Ertelenen mükerrer fatura')
    cy.get('[data-test="anomali-ertelendi-rozet"]').should('be.visible').and('contain', 'Ertelendi')

    cy.get('[data-test="anomali-cip-ERTELENEN"]').click()
    cy.get('[data-test="anomali-satir"]').should('have.length', 3)
  })

  it('tekil ertele PUT gövdesini doğru gönderir', () => {
    apiHazirla()
    ziyaret()

    cy.get('[data-test="anomali-satir"]').first().click()
    cy.get('[data-test="anomali-ertele"]').click()
    cy.get('[data-test="anomali-ertele-3"]').click()
    cy.wait('@ertele').its('request.body').should('deep.include', { gun: 3 })
  })

  it('toplu ertele seçili kayıtları doğru günle gönderir', () => {
    apiHazirla()
    ziyaret()

    cy.get('[data-test="anomali-sec"]').eq(0).click()
    cy.get('[data-test="anomali-sec"]').eq(1).click()
    cy.get('[data-test="anomali-toplu-ertele"]').click()
    cy.get('[data-test="anomali-ertele-7"]').click()
    cy.wait('@topluErtele').its('request.body').should('deep.include', {
      anahtarlar: ['a1', 'a3'],
      gun: 7
    })
  })

  it('vaka görünümü grupları, üyeleri ve üye detayını gösterir', () => {
    apiHazirla()
    ziyaret()

    cy.get('[data-test="anomali-sec"]').first().click()
    cy.get('[data-test="anomali-gorunum-vaka"]').click()

    cy.get('[data-test="anomali-toplu-bar"]').should('not.exist')
    cy.get('[data-test="anomali-tumunu-sec"]').should('not.exist')
    cy.get('.anomali-liste-meta').should('contain', '2 vaka')
    cy.get('[data-test="anomali-vaka-satir"]').should('have.length', 2)

    cy.get('[data-test="anomali-vaka-satir"]').first()
      .should('contain', 'Acme Ltd.')
      .and('contain', '2 kayıt')
      .and('contain', '300,00')
      .click()
    cy.wait('@vaka')

    cy.get('[data-test="anomali-vaka-uyeler"]').should('be.visible')
    cy.get('[data-test="anomali-vaka-tam-bilgi"]').should('contain', 'Sayfada 2')
      .and('contain', 'toplam 4 kayıt')
    cy.get('[data-test="anomali-vaka-uye"]').should('have.length', 4)
    cy.get('[data-test="anomali-vaka-uye"]').last().should('contain', 'Sayfa dışı mükerrer kayıt')
    cy.get('[data-test="anomali-vaka-uye"]').first().click()
    cy.get('[data-test="anomali-detay-baslik"]').should('contain', 'Mükerrer fatura şüphesi')
  })

  it('ertelemeyi kaldır gun=0 gönderir', () => {
    apiHazirla()
    ziyaret()

    cy.get('[data-test="anomali-cip-ERTELENEN"]').click()
    cy.get('[data-test="anomali-satir"]').click()
    cy.get('[data-test="anomali-ertele"]').click()
    cy.get('[data-test="anomali-ertelemeyi-kaldir"]').click()
    cy.wait('@ertele').its('request.body').should('deep.include', { gun: 0 })
  })

  it('filtreler /sayfa sorgusuna eşlenir ve URL query’sine yazılır', () => {
    apiHazirla()
    ziyaret()

    cy.get('[data-test="anomali-cip-YOK_SAYILDI"]').click()
    cy.wait('@sayfa').then(({ request }) => {
      const params = sorguParametreleri(request)
      expect(params.get('durum')).to.eq('YOK_SAYILDI')
      expect(params.get('page')).to.eq('0')
    })

    cy.get('[data-test="anomali-filtre-seviye"]').click()
    cy.get('.p-select-option').contains('Yüksek').click()
    cy.wait('@sayfa').then(({ request }) => {
      expect(sorguParametreleri(request).get('seviye')).to.eq('YUKSEK')
    })

    cy.get('[data-test="anomali-filtre-sorumlu"]').click()
    cy.get('.p-select-option').contains('Atanmamış').click()
    cy.wait('@sayfa').then(({ request }) => {
      expect(sorguParametreleri(request).get('sorumluId')).to.eq('-1')
    })

    cy.url().should('include', 'durum=YOK_SAYILDI')
    cy.url().should('include', 'seviye=YUKSEK')
    cy.url().should('include', 'sorumlu=-1')
  })

  it('sayfalama page parametresini ve URL query’sini günceller', () => {
    apiHazirla('ADMIN', cokluAnomaliler(45))
    ziyaret()

    cy.get('[data-test="anomali-satir"]').should('have.length', 20)
    cy.get('[data-test="anomali-sayfa-bilgi"]').should('contain', 'Sayfa 1 / 3').and('contain', '45 kayıt')
    cy.get('[data-test="anomali-sayfa-onceki"]').should('be.disabled')

    cy.get('[data-test="anomali-sayfa-sonraki"]').click()
    cy.wait('@sayfa').then(({ request }) => {
      expect(sorguParametreleri(request).get('page')).to.eq('1')
    })
    cy.url().should('include', 'sayfa=1')
    cy.get('[data-test="anomali-sayfa-bilgi"]').should('contain', 'Sayfa 2 / 3')
    cy.get('[data-test="anomali-satir"]').should('have.length', 20)

    cy.get('[data-test="anomali-sayfa-onceki"]').click()
    cy.wait('@sayfa').then(({ request }) => {
      expect(sorguParametreleri(request).get('page')).to.eq('0')
    })
    cy.url().should('not.include', 'sayfa=')
    cy.get('[data-test="anomali-sayfa-bilgi"]').should('contain', 'Sayfa 1 / 3')
  })

  it('URL query’sindeki filtreleri açılışta uygular', () => {
    apiHazirla()
    ziyaret('ADMIN', '/anomaliler?durum=ERTELENDI&seviye=YUKSEK&tur=MUKERRER_FATURA&q=ertelenen&sorumlu=-1&sayfa=0')

    cy.get('[data-test="anomali-satir"]').should('have.length', 1)
    cy.get('[data-test="anomali-ertelendi-rozet"]').should('be.visible').and('contain', 'Ertelendi')
    cy.get('[data-test="anomali-filtre-durum"]').should('contain', 'Ertelenen')
  })

  it('Excel aktif filtreleri ve sorumluyu gönderir', () => {
    apiHazirla()
    ziyaret()

    cy.get('[data-test="anomali-cip-YOK_SAYILDI"]').click()
    cy.wait('@sayfa')
    cy.get('[data-test="anomali-filtre-seviye"]').click()
    cy.get('.p-select-option').contains('Yüksek').click()
    cy.wait('@sayfa')
    cy.get('[data-test="anomali-filtre-sorumlu"]').click()
    cy.get('.p-select-option').contains('Atanmamış').click()
    cy.wait('@sayfa')
    cy.get('[data-test="anomali-arama"]').type('FTR')
    cy.wait('@sayfa')

    cy.window().then((win) => {
      cy.stub(win.URL, 'createObjectURL').returns('blob:anomali')
      cy.stub(win.URL, 'revokeObjectURL')
      cy.stub(win.HTMLAnchorElement.prototype, 'click')
    })
    cy.intercept('GET', '**/api/exports/anomaliler*', { statusCode: 200, body: 'x' }).as('excel')
    cy.get('[data-test="anomali-excel"]').click()
    cy.wait('@excel').then(({ request }) => {
      const params = sorguParametreleri(request)
      expect(params.get('durum')).to.eq('YOK_SAYILDI')
      expect(params.get('seviye')).to.eq('YUKSEK')
      expect(params.get('sorumluId')).to.eq('-1')
      expect(params.get('q')).to.eq('FTR')
      expect(params.has('page')).to.eq(false)
      expect(params.has('size')).to.eq(false)
    })
  })

  it('özet global kalır, liste toplamı totalElements ile gösterilir', () => {
    apiHazirla()
    ziyaret()

    cy.get('[data-test="anomali-cip-YOK_SAYILDI"]').click()
    cy.get('[data-test="anomali-satir"]').should('have.length', 1)
    cy.get('[data-test="anomali-cip-ACIK"] .anomali-ozet-deger').should('have.text', '2')
    cy.get('[data-test="anomali-cip-ERTELENEN"] .anomali-ozet-deger').should('have.text', '1')
    cy.get('[data-test="anomali-sayfa-bilgi"]').should('contain', 'Sayfa 1 / 1').and('contain', '1 kayıt')
  })

  it('kural ayarları butonu admin için görünür ve mevcut eşiği yükler', () => {
    apiHazirla()
    ziyaret()

    cy.get('[data-test="anomali-kural-ayarlari"]').should('be.visible').click()
    cy.wait('@kuralAyarlari')

    cy.get('[data-test="anomali-kural-dialog"]').should('be.visible')
    cy.get('[data-test="anomali-kural-mevcut"]').should('contain', '500.000,00')
    cy.get('[data-test="anomali-kural-varsayilan"]').should('contain', '500.000,00')
    cy.get('[data-test="anomali-esik-input"]').should('have.value', '500000')
  })

  it('önizleme dry-run gönderir ve ilk 5 örneği gösterir', () => {
    apiHazirla()
    ziyaret()

    cy.get('[data-test="anomali-kural-ayarlari"]').click()
    cy.wait('@kuralAyarlari')
    cy.get('[data-test="anomali-esik-input"]').clear().type('400000')
    cy.get('[data-test="anomali-kural-onizle"]').click()

    cy.wait('@kuralDryRun').its('request.body').should('deep.include', { yuksekTutarEsik: 400000 })
    cy.get('[data-test="anomali-kural-onizleme-sonuc"]')
      .should('contain', '3 yüksek tutar sinyali')
      .and('contain', '500.000,00')
    cy.get('[data-test="anomali-kural-ornek"]').should('have.length', 5)
    cy.get('[data-test="anomali-kural-ornek"]').first()
      .should('contain', 'Örnek yüksek tutar 1')
      .and('contain', 'FTR-2026-000021')
      .and('contain', '450.000,00')
  })

  it('kaydet eşiği PUT eder, dialogu kapatır ve listeyi tazeler', () => {
    apiHazirla()
    ziyaret()

    cy.get('[data-test="anomali-kural-ayarlari"]').click()
    cy.wait('@kuralAyarlari')
    cy.get('[data-test="anomali-esik-input"]').clear().type('400000')
    cy.get('[data-test="anomali-kural-kaydet"]').click()

    cy.wait('@kuralKaydet').its('request.body').should('deep.include', { yuksekTutarEsik: 400000 })
    cy.get('[data-test="anomali-kural-dialog"]').should('not.exist')
    cy.wait('@sayfa')
    cy.get('body').should('contain', 'Yüksek tutar eşiği güncellendi')
  })

  it('sıfır eşikte kaydet ve önizle kapalıdır, hata gösterilir', () => {
    apiHazirla()
    ziyaret()

    cy.get('[data-test="anomali-kural-ayarlari"]').click()
    cy.wait('@kuralAyarlari')
    cy.get('[data-test="anomali-esik-input"]').clear().type('0')

    cy.get('[data-test="anomali-kural-onizle"]').should('be.disabled')
    cy.get('[data-test="anomali-kural-kaydet"]').should('be.disabled')
    cy.get('[data-test="anomali-esik-hata"]').should('be.visible').and('contain', "0'dan büyük")
  })

  it('ADMIN olmayan kullanıcı kural ayarları butonunu görmez', () => {
    apiHazirla('MUHASEBE')
    ziyaret('MUHASEBE')

    cy.get('[data-test="anomali-kural-ayarlari"]').should('not.exist')
  })

  it('390pxte ilk satir 720px altinda ve yatay tasma yok', () => {
    apiHazirla()
    cy.viewport(390, 844)
    ziyaret()

    cy.get('[data-test="anomali-satir"]').first().then(($el) => {
      expect($el[0].getBoundingClientRect().top).to.be.lessThan(720)
    })
    cy.document().then((doc) => {
      expect(doc.documentElement.scrollWidth).to.be.at.most(390)
    })
  })

  it('MUHASEBE rolü sayfayı görür, kural ayarları bağlantısını görmez', () => {
    apiHazirla('MUHASEBE')
    ziyaret('MUHASEBE')

    cy.get('[data-test="anomali-satir"]').should('have.length', 3)
    cy.get('[data-test="anomali-kural-ayarlari"]').should('not.exist')
  })

  it('sayfa boyutu URL query ile taşınır ve isteğe yansır', () => {
    apiHazirla()
    ziyaret()

    cy.get('[data-test="anomali-sayfa-boyut"]').select('50')
    cy.wait('@sayfa').then(({ request }) => {
      expect(sorguParametreleri(request).get('size')).to.eq('50')
    })
    cy.location('search').should('contain', 'size=50')
  })

  it('URL’deki sayfa boyutu açılış isteğinde kullanılır', () => {
    apiHazirla()
    ziyaret('ADMIN', '/anomaliler?size=50')

    cy.get('[data-test="anomali-sayfa-boyut"]').should('have.value', '50')
    cy.get('@sayfa.all').then((calls) => {
      const son = calls[calls.length - 1]
      expect(sorguParametreleri(son.request).get('size')).to.eq('50')
    })
  })

  it('IP listesi Hesap Ayarlari > Guvenlik kartinda yalniz admin icin gorunur', () => {
    apiHazirla()
    cy.visit('/hesap-ayarlari', girisKur('ADMIN'))
    cy.get('.ayarlar-nav-oge').eq(1).click()

    cy.get('[data-test="ip-whitelist-ayarlari"]').should('be.visible')
    cy.get('[data-test="ip-yeni"]').should('be.visible')
  })
})
