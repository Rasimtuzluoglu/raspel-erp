// v1.47.0: Perakende raporları ve çok kalemli şube transferi ekranları (mock API).
describe('v1.47.0 perakende raporları ve şube transferleri', () => {
  it('perakende raporlarında Z raporu ve şube performansı sekmelerini gösterir', () => {
    cy.viewport(1400, 900)
    cy.girisYap()

    cy.intercept('GET', '**/api/raporlar/perakende/z-raporu*', {
      statusCode: 200,
      body: {
        baslangic: '2026-12-01',
        bitis: '2026-12-19',
        vardiyaSayisi: 2,
        acikVardiyaSayisi: 1,
        satisAdedi: 5,
        toplamSatis: 1250,
        nakit: 700,
        kart: 400,
        veresiye: 150,
        diger: 0,
        iade: 20,
        iptal: 10,
        nakitFark: -5,
        vardiyalar: [{
          vardiyaId: 1,
          kasaAd: 'Kasa 1',
          subeAd: 'Merkez',
          kasiyerAd: 'Ayşe',
          acilisZamani: '2026-12-19T08:00:00',
          kapanisZamani: null,
          satisToplam: 900,
          nakit: 500,
          fark: -5
        }]
      }
    }).as('zRaporu')
    cy.intercept('GET', '**/api/raporlar/perakende/sube-performansi*', {
      statusCode: 200,
      body: [{
        subeId: 1,
        subeAd: 'Merkez',
        satisAdedi: 3,
        ciro: 1000,
        ortalamaSepet: 333.33,
        maliyet: 600,
        brutKar: 400,
        marjYuzde: 40,
        iadeTutari: 10,
        iptalAdedi: 1
      }]
    }).as('subePerformansi')

    cy.visit('/perakende-raporlari')
    cy.wait('@zRaporu')
    cy.contains('Z Raporu').should('be.visible')
    cy.contains('1.250,00').should('be.visible')
    cy.contains('Kasa 1').should('be.visible')

    cy.contains('button', 'Şube Performansı').click()
    cy.wait('@subePerformansi')
    cy.contains('Merkez').should('be.visible')
    cy.contains('%40').should('be.visible')
  })

  it('şube transferleri listesini ve yolda stok özetini gösterir', () => {
    cy.viewport(1400, 900)
    cy.girisYap()

    cy.intercept('GET', '**/api/sube-transferler/transit*', {
      statusCode: 200,
      body: [{ transferId: 1, transferNo: 'TRF-1-2026-000001', transitMiktar: 5 }]
    }).as('transit')
    cy.intercept('GET', '**/api/sube-transferler*', {
      statusCode: 200,
      body: [{
        id: 1,
        transferNo: 'TRF-1-2026-000001',
        kaynakSubeAd: 'Merkez',
        kaynakDepoAd: 'Ana Depo',
        hedefSubeAd: 'Depo',
        hedefDepoAd: 'Şube Depo',
        durum: 'ONAYLANDI',
        kalemler: [{ id: 11 }],
        olusturmaTarihi: '2026-12-19T10:00:00'
      }]
    }).as('transferler')
    cy.intercept('GET', '**/api/depolar*', { statusCode: 200, body: [] }).as('depolar')

    cy.visit('/sube-transferleri')
    cy.wait('@transferler')
    cy.wait('@transit')
    cy.contains('TRF-1-2026-000001').should('be.visible')
    cy.contains('Onaylandı').should('be.visible')
    cy.contains('Yolda (Transit)').should('be.visible')
  })
})
