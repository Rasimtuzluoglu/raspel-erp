// Erisilebilirlik regresyon kapisi.
// Lighthouse'ta elle dogrulanan A11y 100 sonucunu CI'da kalici hale getirir.
// API'ler mock'landigi icin gercek backend gerekmez; bos durum + kabuk denetlenir.
const SAYFALAR = [
  { yol: '/', ad: 'Dashboard' },
  { yol: '/stoklar', ad: 'Stoklar' },
  { yol: '/cari-hesaplar', ad: 'Cari hesaplar' },
  { yol: '/faturalar', ad: 'Faturalar' },
  { yol: '/onaylar', ad: 'Onaylar' },
  { yol: '/sohbet', ad: 'Sohbet' },
  { yol: '/hizli-satis', ad: 'Hizli satis' },
  { yol: '/demirbaslar', ad: 'Demirbaslar' },
  { yol: '/pos-kampanyalar', ad: 'POS kampanyalari' },
  { yol: '/abonelikler', ad: 'Abonelikler' },
  { yol: '/pazarlama', ad: 'Pazarlama' }
]

// Projenin kendi kural seti: WCAG 2.1 A/AA. PrimeVue'nun kendi bilesenleri
// disinda kalan ihlaller testi kirmizi yapar.
const AXE_SECENEKLERI = {
  runOnly: {
    type: 'tag',
    values: ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa']
  },
  includedImpacts: ['critical', 'serious'],
  retries: 2,
  interval: 200
}

describe('Erisilebilirlik smoke', () => {
  for (const sayfa of SAYFALAR) {
    it(`${sayfa.ad} (${sayfa.yol}) axe ihlali icermez`, () => {
      cy.girisYap()
      cy.visit(sayfa.yol)
      cy.injectAxe()
      // Veri/gorunum oturana kadar kisa bekleme; bos durum bilesenleri de denetlenir.
      cy.get('main', { timeout: 15000 }).should('exist')
      cy.checkA11y(null, AXE_SECENEKLERI)
    })
  }
})
