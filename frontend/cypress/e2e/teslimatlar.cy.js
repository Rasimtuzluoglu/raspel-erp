const AUTH_ANAHTAR = 'raspel_erp_auth'
const OTURUM_POLITIKA_ANAHTAR = 'raspel_erp_session_politika_v2'

const gunStr = (fark = 0) => {
  const d = new Date()
  d.setDate(d.getDate() + fark)
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

const oturum = (rol) => ({
  kullanici: {
    id: rol === 'DRIVER' ? 5 : 1,
    username: rol === 'DRIVER' ? 'sofor' : 'admin',
    displayName: rol === 'DRIVER' ? 'Ali Şoför' : 'Test Yönetici',
    role: rol,
    sahaKullanici: false
  },
  companyName: 'Test Şirketi',
  sirketId: 1,
  sirketAdi: 'Test Şirketi',
  yetkiler: rol === 'ADMIN' ? ['*'] : [],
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

const boardVerisi = () => [
  {
    id: 1,
    faturaId: 101,
    faturaNumarasi: 'FTR-2026-000101',
    musteriAdi: 'Acme Ltd.',
    musteriTelefon: '05001112233',
    teslimatAdresi: 'Test Mah. 1. Sok No:5',
    beklenenTeslimTarihi: gunStr(0),
    driverId: 101,
    driverAd: 'Ali Şoför',
    durum: 'BEKLEMEDE',
    gecikti: false,
    siparisId: 11,
    notlar: 'Kapıcıya bırakılacak'
  },
  {
    id: 2,
    faturaId: 102,
    faturaNumarasi: 'FTR-2026-000102',
    musteriAdi: 'Beta Market',
    teslimatAdresi: 'Deneme Cad. 2',
    beklenenTeslimTarihi: gunStr(0),
    driverId: 102,
    driverAd: 'Ayşe Şoför',
    durum: 'YOLDA',
    gecikti: true
  },
  {
    id: 3,
    faturaId: 103,
    faturaNumarasi: 'FTR-2026-000103',
    musteriAdi: 'Gama Ticaret',
    teslimatAdresi: 'Örnek Sok. 3',
    beklenenTeslimTarihi: gunStr(0),
    driverId: 101,
    driverAd: 'Ali Şoför',
    durum: 'TESLIM_EDILDI',
    gecikti: false,
    teslimAlanAd: 'Müşteri A',
    teslimImzaUrl: '/api/uploads/imza.png',
    teslimTarihi: '2026-11-28T10:00:00'
  },
  {
    id: 4,
    faturaId: 104,
    faturaNumarasi: 'FTR-2026-000104',
    musteriAdi: 'Delta Ltd.',
    teslimatAdresi: 'Örnek Cad. 4',
    beklenenTeslimTarihi: null,
    driverId: 102,
    driverAd: 'Ayşe Şoför',
    durum: 'IPTAL',
    gecikti: false
  }
]

const gecmisVerisi = [
  { id: 1, teslimatId: 1, oncekiDurum: 'BEKLEMEDE', yeniDurum: 'YOLDA', olusturmaTarihi: '2026-11-28T09:00:00' }
]

const apiHazirla = (rol = 'ADMIN') => {
  // Catch-all once tanimlanir; sonraki spesifik mock'lar kazanir.
  // Vite'in /src/api/... modul isteklerini yakalamamak icin yalniz /api/ koku.
  cy.intercept({ method: 'GET', url: /^https?:\/\/[^/]+\/api\// }, { statusCode: 200, body: [] })
  cy.intercept('GET', '**/api/kullanicilar/ben', {
    statusCode: 200,
    body: oturum(rol).kullanici
  }).as('ben')
  cy.intercept('GET', '**/api/saha/ozet*', {
    statusCode: 200,
    body: { tarih: gunStr(0), teslimat: { bekleyen: 0, yolda: 0, bugunTeslimEdilen: 0, geciken: 0 }, ziyaret: { bugun: 0 }, talepler: { bekleyenIzin: 0, bekleyenMasraf: 0 } }
  }).as('sahaOzet')
  cy.intercept('GET', '**/api/deliveries/board*', { statusCode: 200, body: boardVerisi() }).as('board')
  cy.intercept('GET', '**/api/deliveries/*/gecmis*', { statusCode: 200, body: gecmisVerisi }).as('gecmis')
  cy.intercept('GET', '**/api/deliveries?*', { statusCode: 200, body: [] }).as('teslimatlar')
}

describe('Teslimatlar - Sevk Kontrol Kulesi', () => {
  it('DRIVER /teslimatlar yerine Saha Portali\'ne yonlendirilir', () => {
    apiHazirla('DRIVER')
    cy.visit('/teslimatlar', girisKur('DRIVER'))

    cy.url({ timeout: 15000 }).should('include', '/saha-portali')
    cy.url().should('not.include', '/teslimatlar')
  })

  it('ADMIN board: 3 kolon, ozet cipleri, gun ve sofor filtreleri, arama', () => {
    apiHazirla('ADMIN')
    cy.visit('/teslimatlar', girisKur('ADMIN'))
    cy.wait('@board')

    cy.get('[data-test="teslimat-board"]').should('be.visible')
    // 3 kolon ve kart dagilimi
    cy.get('[data-test="teslimat-kolon-BEKLEMEDE"] [data-test="teslimat-board-kart"]').should('have.length', 1)
    cy.get('[data-test="teslimat-kolon-YOLDA"] [data-test="teslimat-board-kart"]').should('have.length', 1)
    cy.get('[data-test="teslimat-kolon-TAMAMLANAN"] [data-test="teslimat-board-kart"]').should('have.length', 2)
    cy.get('[data-test="teslimat-board-sorunlu"]').should('have.length', 1)
    cy.get('[data-test="teslimat-board-gecikti"]').should('have.length', 1)

    // Ozet cipleri (filtreye gore)
    cy.get('[data-test="teslimat-board-ozet"]').should('contain', 'Bekleyen').and('contain', 'Geciken')

    // Gun sekmeleri
    cy.get('[data-test="teslimat-gun-TARIHSIZ"]').click()
    cy.get('[data-test="teslimat-board-kart"]').should('have.length', 1)
    cy.get('[data-test="teslimat-kolon-BEKLEMEDE"]').should('contain', 'Bu kolonda teslimat yok')
    cy.get('[data-test="teslimat-gun-BUGUN"]').click()
    cy.get('[data-test="teslimat-board-kart"]').should('have.length', 3)
    cy.get('[data-test="teslimat-gun-TUMU"]').click()
    cy.get('[data-test="teslimat-board-kart"]').should('have.length', 4)

    // Sofor filtresi
    cy.get('[data-test="teslimat-sofor-102"]').click()
    cy.get('[data-test="teslimat-board-kart"]').should('have.length', 2)
    cy.get('[data-test="teslimat-sofor-tumu"]').click()
    cy.get('[data-test="teslimat-board-kart"]').should('have.length', 4)

    // Arama (musteri)
    cy.get('[data-test="teslimat-arama"]').type('Acme')
    cy.get('[data-test="teslimat-board-kart"]').should('have.length', 1)
    cy.contains('[data-test="teslimat-board-kart"]', 'Acme Ltd.').should('exist')
    cy.get('[data-test="teslimat-arama"]').clear()

    // Yatay tasma yok
    cy.document().then((doc) => {
      expect(doc.documentElement.scrollWidth, 'yatay taşma').to.be.at.most(doc.documentElement.clientWidth + 1)
    })
  })

  it('kart tiklaninca detay cekmecesi acilir, imza modali calisir', () => {
    apiHazirla('ADMIN')
    cy.visit('/teslimatlar', girisKur('ADMIN'))
    cy.wait('@board')

    cy.get('[data-test="teslimat-kolon-BEKLEMEDE"] [data-test="teslimat-board-kart"]').first().click()

    cy.get('[data-test="teslimat-detay-baslik"]').should('be.visible').and('contain', 'Acme Ltd.')
    cy.get('[data-test="teslimat-detay"]').should('be.visible').and('contain', 'Ali Şoför')
    cy.get('[data-test="teslimat-board-harita"]').should('have.attr', 'href').and('include', 'google.com/maps')
    cy.get('[data-test="teslimat-gecmis"]').should('be.visible')
    cy.get('[data-test="teslimat-yolda"]').should('be.visible')
    cy.get('[data-test="teslimat-iptal"]').should('be.visible')

    cy.get('[data-test="teslimat-imzala"]').click()
    cy.contains('Dijital Teslimat').should('be.visible')
  })

  it('390px: kolonlar segment olur, tek kolon gorunur, tasma yok', () => {
    apiHazirla('ADMIN')
    cy.viewport(390, 844)
    cy.visit('/teslimatlar', girisKur('ADMIN'))
    cy.wait('@board')

    cy.get('[data-test="teslimat-segment-BEKLEMEDE"]').should('be.visible')
    cy.get('[data-test="teslimat-kolon-BEKLEMEDE"]').should('be.visible')
    cy.get('[data-test="teslimat-kolon-YOLDA"]').should('not.be.visible')

    cy.get('[data-test="teslimat-segment-YOLDA"]').click()
    cy.get('[data-test="teslimat-kolon-YOLDA"]').should('be.visible')
    cy.get('[data-test="teslimat-kolon-BEKLEMEDE"]').should('not.be.visible')

    cy.document().then((doc) => {
      expect(doc.documentElement.scrollWidth, '390 yatay taşma').to.be.at.most(390)
    })
  })
})
