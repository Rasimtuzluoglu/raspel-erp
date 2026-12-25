// v1.48.0: Demirbas & amortisman ekrani + sube kapsamli rapor gorunumu (mock API).
describe('v1.48.0 demirbas ve sube kapsamli raporlar', () => {
  it('demirbas listesi, plan onizlemesi, donem isleme ve yeni kayit akisi', () => {
    cy.viewport(1400, 900)
    cy.girisYap()

    const demirbas = {
      id: 1, demirbasKodu: 'DM-001', ad: 'CNC Tezgah', kategori: 'Makine',
      alisTarihi: '2026-01-10', maliyetBedeli: 120000, faydaliOmurYil: 5,
      amortismanYontemi: 'NORMAL', kistUygula: false, kalintiDeger: 0,
      birikmisAmortisman: 2000, netDefterDegeri: 118000, durum: 'AKTIF'
    }
    cy.intercept({ method: 'GET', url: /\/api\/demirbaslar\?/ }, {
      statusCode: 200,
      body: { content: [demirbas], totalElements: 1, totalPages: 1, size: 200, number: 0 }
    }).as('dmListe')
    cy.intercept({ method: 'GET', url: /\/api\/demirbaslar\/ozet$/ }, {
      statusCode: 200,
      body: { toplamVarlik: 1, aktifVarlik: 1, toplamMaliyet: 120000, birikmisAmortisman: 2000, netDefterDegeri: 118000, buYilAmortisman: 2000 }
    }).as('dmOzet')
    cy.intercept({ method: 'GET', url: /\/api\/demirbaslar\/1\/plan$/ }, {
      statusCode: 200,
      body: [{ yil: 2026, ay: 1, tutar: 2000, birikmisAmortisman: 2000, netDefterDegeri: 118000, onizleme: true }]
    }).as('dmPlan')
    cy.intercept({ method: 'GET', url: /\/api\/demirbaslar\/1$/ }, {
      statusCode: 200,
      body: { ...demirbas, amortismanlar: [{ id: 7, yil: 2026, ay: 1, tutar: 2000, birikmisAmortisman: 2000 }] }
    }).as('dmDetay')
    cy.intercept({ method: 'POST', url: /\/api\/demirbaslar\/donem-isle/ }, {
      statusCode: 200,
      body: { yil: 2026, ay: 1, islenenAdet: 1, atlananAdet: 0, toplamTutar: 2000 }
    }).as('dmDonem')
    cy.intercept({ method: 'POST', url: /\/api\/demirbaslar$/ }, {
      statusCode: 201,
      body: { ...demirbas, id: 2, demirbasKodu: 'DM-002', ad: 'Kompresor' }
    }).as('dmKayit')

    cy.visit('/demirbaslar')
    cy.wait('@dmListe')
    cy.wait('@dmOzet')
    cy.contains('DM-001').should('be.visible')
    cy.contains('CNC Tezgah').should('be.visible')
    cy.get('[data-test="dm-kpi-toplam"]').should('contain', '1')

    cy.get('[data-test="dm-plan-1"]').click()
    cy.wait('@dmDetay')
    cy.wait('@dmPlan')
    cy.contains('Amortisman Planı (Önizleme)').should('be.visible')
    cy.contains('2026-01').should('be.visible')
    cy.contains('button', 'Kapat').click()

    cy.get('[data-test="dm-donem-ac"]').click()
    cy.get('.p-dialog-close-button').should('be.focused')
    cy.get('[data-test="dm-donem-yil"]').clear().type('2026')
    cy.get('[data-test="dm-donem-ay"]').select('1')
    cy.get('[data-test="dm-donem-kaydet"]').click()
    cy.wait('@dmDonem')
    cy.get('[data-test="dm-donem-sonuc"]').should('contain', '1')
    cy.contains('button', 'Kapat').click()

    cy.get('[data-test="dm-yeni"]').click()
    // PrimeVue Dialog giris animasyonu bitince kapatma dugmesine odaklanir;
    // odaklanma tamamlanmadan yazmaya baslarsak odak ortada calinir.
    cy.get('.p-dialog-close-button').should('be.focused')
    cy.get('[data-test="dm-form-kod"]').type('DM-002')
    cy.get('[data-test="dm-form-ad"]').type('Kompresor')
    cy.get('[data-test="dm-form-alis"]').invoke('val', '2026-02-01').trigger('input')
    cy.get('[data-test="dm-form-maliyet"]').clear().type('50000')
    cy.get('[data-test="dm-form-omur"]').clear().type('5')
    cy.get('[data-test="dm-form-kaydet"]').click()
    cy.wait('@dmKayit').its('request.body').then((govde) => {
      expect(govde.demirbasKodu).to.equal('DM-002')
      expect(govde.ad).to.equal('Kompresor')
      expect(Number(govde.maliyetBedeli)).to.equal(50000)
    })
  })

  it('sube kisitli kullanici Raporlar ekraninda sube kapsami rozetini gorur ve X-Sube-Id gonderir', () => {
    cy.viewport(1400, 900)
    cy.apiMocklariKur()
    const kullanici = {
      id: 2,
      username: 'sube',
      displayName: 'Sube Kullanici',
      role: 'USER',
      sirketId: 1,
      companyName: 'Test Sirketi',
      subeIds: [2],
      tumSubeler: false,
      varsayilanSubeId: 2
    }
    const yetkiler = ['RAPOR_READ', 'CARI_READ', 'FATURA_READ', 'STOK_READ', 'FINANS_READ', 'SIPARIS_READ']
    cy.intercept('GET', '**/api/kullanicilar/ben', { statusCode: 200, body: kullanici }).as('ben')
    cy.intercept('GET', '**/api/yetkiler/roller', {
      statusCode: 200,
      body: [{ role: 'USER', ad: 'USER', yetkiler }]
    }).as('roller')
    cy.intercept('GET', '**/api/subeler/aktif', {
      statusCode: 200,
      body: [{ id: 2, ad: 'Merkez', aktif: true }]
    }).as('subeAktif')
    cy.intercept({ method: 'GET', url: /\/api\/raporlar\/kdv\?/ }, {
      statusCode: 200,
      body: { toplamKdvCikis: 200, toplamKdvGiris: 120, kdvFarki: 80 }
    }).as('kdvRaporu')

    cy.visit('/raporlar', {
      onBeforeLoad(win) {
        win.localStorage.setItem('raspel_gorulen_surum', '1.1.0')
        win.localStorage.setItem('raspel_erp_onboarding_atlandi', '1')
        win.localStorage.setItem('raspel_gosterilen_ipuclari', '[]')
        win.localStorage.setItem('raspel_erp_session_politika_v2', '1')
        win.localStorage.setItem('raspel_erp_auth', JSON.stringify({
          kullanici,
          companyName: 'Test Sirketi',
          sirketId: 1,
          sirketAdi: 'Test Sirketi',
          yetkiler,
          tokenExpiresAt: null
        }))
      }
    })
    cy.wait('@subeAktif')
    cy.get('[data-test="raporlar-sube-kapsam"]').should('be.visible').and('contain', 'Merkez')

    cy.contains('.raporlar-nav-oge', 'KDV Raporu').click()
    cy.wait('@kdvRaporu').its('request.headers').should('have.property', 'x-sube-id', '2')
    cy.contains('KDV Raporu').should('be.visible')
  })
})
