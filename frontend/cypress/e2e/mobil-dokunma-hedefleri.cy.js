// Mobil dokunma hedefleri (44px) — Faturalar filtre cipleri, Cari/Stok ikon aksiyonlari.
describe('Mobil dokunma hedefleri (375px)', () => {
  const boyutKontrol = (etiket) => ($el) => {
    const r = $el[0].getBoundingClientRect()
    expect(r.width, `${etiket} genislik`).to.be.at.least(44)
    expect(r.height, `${etiket} yukseklik`).to.be.at.least(44)
  }

  beforeEach(() => {
    cy.viewport(375, 812)
  })

  it('Faturalar durum cipleri ve gelismis filtre dugmesi en az 44px', () => {
    cy.girisYap()
    cy.visit('/faturalar')
    cy.get('.durum-cipleri .app-cip').should('have.length.at.least', 4)
    cy.get('.durum-cipleri .app-cip').each(($el) => {
      const r = $el[0].getBoundingClientRect()
      expect(r.height, 'cip yukseklik').to.be.at.least(44)
    })
    cy.get('.filtre-gelismis-btn').then(boyutKontrol('gelismis filtre'))
  })

  it('Cari kart ve Stok toolbar ikon butonlari en az 44px', () => {
    cy.girisYap()
    cy.intercept('GET', '**/api/cari-hesaplar/filtreli*', {
      statusCode: 200,
      body: {
        content: [{ id: 1, ad: 'Test Cari', tur: 'Musteri', bakiye: 100, telefon: '0555 000 00 00' }],
        totalElements: 1,
        number: 0,
        size: 10
      }
    }).as('cariFiltreli')
    cy.intercept('GET', '**/api/cari-hesaplar/ozet', {
      statusCode: 200,
      body: { toplamKayit: 1, alacakli: 0, borclu: 100 }
    })

    cy.visit('/cari-hesaplar')
    cy.wait('@cariFiltreli')
    cy.get('.cari-kart-islemler .p-button').should('have.length.at.least', 2)
    cy.get('.cari-kart-islemler .p-button').each(($el) => {
      const r = $el[0].getBoundingClientRect()
      expect(r.width, 'cari aksiyon genislik').to.be.at.least(44)
      expect(r.height, 'cari aksiyon yukseklik').to.be.at.least(44)
    })

    cy.visit('/stoklar')
    cy.get('.toolbar .p-button-icon-only').should('have.length.at.least', 2)
    cy.get('.toolbar .p-button-icon-only').each(($el) => {
      const r = $el[0].getBoundingClientRect()
      expect(r.width, 'stok toolbar ikon genislik').to.be.at.least(44)
      expect(r.height, 'stok toolbar ikon yukseklik').to.be.at.least(44)
    })
  })
})
