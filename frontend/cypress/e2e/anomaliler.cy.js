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

const apiHazirla = (rol = 'ADMIN', anomaliYaniti = anomaliler()) => {
  cy.intercept('GET', '**/api/**', { statusCode: 200, body: [] })
  cy.intercept('GET', '**/api/kullanicilar/ben', {
    statusCode: 200,
    body: oturum(rol).kullanici
  }).as('ben')
  cy.intercept('GET', '**/api/anomaliler/sorumlular', {
    statusCode: 200,
    body: kullanicilar()
  }).as('sorumlular')
  cy.intercept('GET', '**/api/anomaliler', {
    statusCode: 200,
    body: anomaliYaniti
  }).as('anomaliler')
}

const ziyaret = (rol = 'ADMIN') => {
  cy.visit('/anomaliler', girisKur(rol))
  cy.wait('@anomaliler')
  cy.wait('@sorumlular')
}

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
    cy.get('[data-test="anomali-ip-listesi"]').should('be.visible')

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
    cy.intercept('GET', '**/api/anomaliler', {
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
    cy.intercept('PUT', '**/api/anomaliler/*/durum', { statusCode: 204 }).as('durum')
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
    cy.intercept('PUT', '**/api/anomaliler/*/durum', { statusCode: 204 }).as('durum')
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
    cy.intercept('PUT', '**/api/anomaliler/toplu-durum', { statusCode: 204 }).as('topluDurum')
    ziyaret()

    cy.get('[data-test="anomali-sec"]').eq(0).click()
    cy.get('[data-test="anomali-sec"]').eq(1).click()

    cy.get('[data-test="anomali-toplu-bar"]').should('be.visible').and('contain', '2 seçili')
    cy.get('[data-test="anomali-toplu-incelendi"]').click()
    cy.wait('@topluDurum').its('request.body').should('deep.include', {
      anahtarlar: ['a1', 'a2'],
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
    cy.intercept('PUT', '**/api/anomaliler/toplu-durum', { statusCode: 204 }).as('topluDurum')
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
    cy.intercept('PUT', '**/api/anomaliler/toplu-ata', { statusCode: 204 }).as('topluAta')
    ziyaret()

    cy.get('[data-test="anomali-sec"]').eq(0).click()
    cy.get('[data-test="anomali-sec"]').eq(1).click()
    cy.get('[data-test="anomali-toplu-ata"]').click()

    cy.get('[data-test="anomali-ata-sec"]').select('5')
    cy.get('[data-test="anomali-toplu-ata-onay"]').click()
    cy.wait('@topluAta').its('request.body').should('deep.include', {
      anahtarlar: ['a1', 'a2'],
      sorumluId: 5
    })
  })

  it('çekmeceden tekil sorumlu ataması PUT eder ve satırı günceller', () => {
    apiHazirla()
    cy.intercept('PUT', '**/api/anomaliler/*/ata', { statusCode: 204 }).as('ata')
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
    cy.intercept('PUT', '**/api/anomaliler/*/ertele', { statusCode: 204 }).as('ertele')
    ziyaret()

    cy.get('[data-test="anomali-satir"]').first().click()
    cy.get('[data-test="anomali-ertele"]').click()
    cy.get('[data-test="anomali-ertele-3"]').click()
    cy.wait('@ertele').its('request.body').should('deep.include', { gun: 3 })
  })

  it('toplu ertele seçili kayıtları doğru günle gönderir', () => {
    apiHazirla()
    cy.intercept('PUT', '**/api/anomaliler/toplu-ertele', { statusCode: 204 }).as('topluErtele')
    ziyaret()

    cy.get('[data-test="anomali-sec"]').eq(0).click()
    cy.get('[data-test="anomali-sec"]').eq(1).click()
    cy.get('[data-test="anomali-toplu-ertele"]').click()
    cy.get('[data-test="anomali-ertele-7"]').click()
    cy.wait('@topluErtele').its('request.body').should('deep.include', {
      anahtarlar: ['a1', 'a2'],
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

    cy.get('[data-test="anomali-vaka-uyeler"]').should('be.visible')
    cy.get('[data-test="anomali-vaka-uye"]').should('have.length', 2)
    cy.get('[data-test="anomali-vaka-uye"]').first().click()
    cy.get('[data-test="anomali-detay-baslik"]').should('contain', 'Mükerrer fatura şüphesi')
  })

  it('ertelemeyi kaldır gun=0 gönderir', () => {
    apiHazirla()
    cy.intercept('PUT', '**/api/anomaliler/*/ertele', { statusCode: 204 }).as('ertele')
    ziyaret()

    cy.get('[data-test="anomali-cip-ERTELENEN"]').click()
    cy.get('[data-test="anomali-satir"]').click()
    cy.get('[data-test="anomali-ertele"]').click()
    cy.get('[data-test="anomali-ertelemeyi-kaldir"]').click()
    cy.wait('@ertele').its('request.body').should('deep.include', { gun: 0 })
  })

  it('390pxte ilk satır 600px üstünde ve yatay taşma yok', () => {
    apiHazirla()
    cy.viewport(390, 844)
    ziyaret()

    cy.get('[data-test="anomali-satir"]').first().then(($el) => {
      expect($el[0].getBoundingClientRect().top).to.be.lessThan(600)
    })
    cy.document().then((doc) => {
      expect(doc.documentElement.scrollWidth).to.be.at.most(390)
    })
  })

  it('MUHASEBE rolü sayfayı görür, IP listesi bağlantısını görmez', () => {
    apiHazirla('MUHASEBE')
    ziyaret('MUHASEBE')

    cy.get('[data-test="anomali-satir"]').should('have.length', 3)
    cy.get('[data-test="anomali-ip-listesi"]').should('not.exist')
  })
})
