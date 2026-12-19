// Faz 2 / IP5: Sube secici, X-Sube-Id basligi ve secim kaliciligi (mock API).
describe('Sube kapsami (sube secici + X-Sube-Id)', () => {
  const subeler = [
    { id: 2, ad: 'Merkez', aktif: true },
    { id: 3, ad: 'Depo', aktif: true }
  ]

  const bosSayfa = { content: [], totalElements: 0, totalPages: 0, size: 50, number: 0 }

  it('ADMIN sube secince X-Sube-Id gonderir, Tum Subeler modunda gondermez ve secim kalici kalir', () => {
    cy.viewport(1400, 900)
    cy.girisYap()

    cy.intercept('GET', '**/api/subeler/aktif', { statusCode: 200, body: subeler }).as('subelerAktif')
    cy.intercept('GET', '**/api/faturalar*', (req) => {
      req.reply({ statusCode: 200, body: bosSayfa })
    }).as('faturalar')
    // Daha ozel rota listeden sonra tanimlanir (Cypress'te son tanim onceliklidir).
    cy.intercept('GET', '**/api/faturalar/ozet*', { statusCode: 200, body: {} })

    // Sube listesi ve sube kapsami icin gerekli yetkilerle fatura sayfasina git.
    cy.visit('/faturalar')
    cy.wait('@subelerAktif')
    cy.wait('@faturalar')

    cy.get('#sube-secici-select')
      .should('be.visible')
      .find('option')
      .then(($opsiyonlar) => {
        const metinler = [...$opsiyonlar].map((o) => o.textContent.trim())
        expect(metinler).to.deep.equal(['Tüm Şubeler', 'Merkez', 'Depo'])
      })

    cy.get('#sube-secici-select').select('3')
    cy.get('.faturalar-sayfa, main').should('exist')
    cy.window().then((win) => {
      const kayit = JSON.parse(win.localStorage.getItem('raspel_erp_sube_1_1'))
      expect(kayit).to.deep.equal({ subeId: 3, tumu: false })
    })
    cy.wait('@faturalar').its('request.headers').should('have.property', 'x-sube-id', '3')

    // Secim yenilemeden sonra da korunur ve istek ayni baslikla cikar.
    cy.reload()
    cy.wait('@subelerAktif')
    cy.get('#sube-secici-select').should('have.value', '3')
    cy.wait('@faturalar').its('request.headers').should('have.property', 'x-sube-id', '3')

    // Tum Subeler modu: baslik gonderilmez.
    cy.get('#sube-secici-select').select('TUMU')
    cy.wait('@faturalar').its('request.headers').should('not.have.property', 'x-sube-id')
    cy.window().then((win) => {
      const kayit = JSON.parse(win.localStorage.getItem('raspel_erp_sube_1_1'))
      expect(kayit).to.deep.equal({ subeId: null, tumu: true })
    })
  })
})
