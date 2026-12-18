// Terazi barkodu (EAN-13 gomulu agirlik/fiyat) ve ek barkod POS akisi.
describe('POS terazi ve ek barkod', () => {
  const elma = {
    id: 2,
    ad: 'Elma',
    stokKodu: 'ELM-1',
    barkod: '8690000000002',
    satisFiyati: 40,
    fiyat: 40,
    miktar: 50,
    birim: 'Kg',
    kdvOrani: 10,
    birimHacim: 1,
    agirlik: 0,
    teraziTipi: 'AGIRLIK',
    pluKodu: '12345'
  }

  beforeEach(() => {
    cy.viewport(1600, 900)
    cy.girisYap()
    cy.posKatalogMockla([elma])
    // Genel 404 once tanimlanir: Cypress'te son tanimlanan route oncelikli
    // oldugundan asagidaki ozel 200'ler bunu ezebilsin.
    cy.intercept('GET', '**/api/stoklar/barkod-cozumle/*', { statusCode: 404, body: {} })
    cy.intercept('GET', '**/api/stoklar/barkod-cozumle/2123450234002', {
      statusCode: 200,
      body: {
        barkod: '2123450234002',
        terazi: true,
        miktar: 0.234,
        birimFiyat: 40,
        pluKodu: '12345',
        stok: elma
      }
    }).as('teraziCozum')
    cy.intercept('GET', '**/api/stoklar/barkod-cozumle/8699999999999', {
      statusCode: 200,
      body: {
        barkod: '8699999999999',
        terazi: false,
        miktar: 1,
        birimFiyat: null,
        pluKodu: null,
        stok: { ...elma, id: 3, ad: 'Kestane', teraziTipi: null, pluKodu: null, birim: 'Adet' }
      }
    }).as('ekBarkodCozum')
    cy.visit('/hizli-satis')
    cy.get('.pos-container').should('exist')
  })

  it('AGIRLIK terazi barkodu kg miktari ve gomulu fiyatla sepete girer; miktar/fiyat kilitli', () => {
    cy.get('input.komut-kutu-girdi').type('2123450234002{enter}')
    cy.wait('@teraziCozum')
    cy.get('.sepet-item').should('have.length', 1)
    cy.get('.sepet-item').should('contain', 'Elma')
    cy.get('.sepet-terazi-rozet').should('exist')
    cy.get('.sepet-miktar-kilitli').should('contain', '0.234')
    cy.get('.sepet-item .fiyat-giris-input').should('be.disabled')
    cy.get('.sepet-item .fiyat-tip-select').should('be.disabled')
  })

  it('ek barkodla cozumlenen normal urun sepete eklenir', () => {
    cy.get('input.komut-kutu-girdi').type('8699999999999{enter}')
    cy.wait('@ekBarkodCozum')
    cy.get('.sepet-item').should('have.length', 1)
    cy.get('.sepet-item').should('contain', 'Kestane')
    cy.get('.sepet-terazi-rozet').should('not.exist')
  })
})
