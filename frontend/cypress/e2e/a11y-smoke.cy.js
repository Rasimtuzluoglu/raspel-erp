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
  { yol: '/pazarlama', ad: 'Pazarlama' },
  { yol: '/imzalar', ad: 'Dijital imzalar' },
  { yol: '/servis', ad: 'Teknik servis' },
  { yol: '/tedarik', ad: 'Tedarik merkezi' },
  { yol: '/kalite', ad: 'Kalite yonetimi' },
  { yol: '/bakim', ad: 'Bakim yonetimi' },
  { yol: '/plm', ad: 'PLM' },
  { yol: '/ise-alim', ad: 'Ise alim' },
  { yol: '/performans', ad: 'Performans' },
  { yol: '/ozluk', ad: 'Ozluk' },
  { yol: '/filo', ad: 'Filo' },
  { yol: '/ozel-alanlar', ad: 'Ozel alanlar' },
  { yol: '/otomasyon', ad: 'Otomasyon' },
  { yol: '/e-belge', ad: 'e-Belge' },
  { yol: '/voip', ad: 'VoIP' }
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

  it('Imza onay sayfasi (/imza/:token) axe ihlali icermez', () => {
    cy.girisYap()
    cy.intercept('GET', '/api/imzalar/public/tok-a11y', {
      statusCode: 200,
      body: {
        zarf: {
          baslik: 'Hizmet Sozlesmesi',
          aciklama: 'Belgeyi inceleyip imzalayin.',
          durum: 'GONDERILDI',
          sonTarih: '2099-12-31T10:00:00'
        },
        belge: { ad: 'sozlesme.pdf', mimeTipi: 'application/pdf', boyut: 2048, arsivNo: 'ARS-5' },
        katilimci: {
          ad: 'Ali Veli',
          eposta: 'ali@ornek.com',
          sira: 1,
          durum: 'GONDERILDI',
          imzaZamani: null,
          imzaHash: null
        },
        imzalanabilir: true,
        durumMesaji: null
      }
    }).as('publicImzaA11y')
    cy.visit('/imza/tok-a11y')
    cy.wait('@publicImzaA11y')
    cy.injectAxe()
    cy.get('[data-test="imza-onay-sayfa"]', { timeout: 15000 }).should('exist')
    cy.checkA11y(null, AXE_SECENEKLERI)
  })

  it('Tedarikci teklif sayfasi (/tedarik/teklif/:token) axe ihlali icermez', () => {
    cy.girisYap()
    cy.intercept('GET', '/api/tedarik/public/teklif/tok-a11y', {
      statusCode: 200,
      body: {
        rfq: {
          baslik: 'Ofis malzemeleri',
          aciklama: 'Aylik ofis ihtiyaclari',
          sonTeklifTarihi: '2099-01-10T10:00:00',
          durum: 'TEKLIF_TOPLANIYOR'
        },
        tedarikci: { cariAd: 'Acme Ltd.' },
        kalemler: [{ id: 11, aciklama: 'Kalem A', miktar: 2, birim: 'Adet', hedefFiyat: 100 }],
        teklif: null,
        teklifVerilebilir: true,
        durumMesaji: null
      }
    }).as('publicTeklifA11y')
    cy.visit('/tedarik/teklif/tok-a11y')
    cy.wait('@publicTeklifA11y')
    cy.injectAxe()
    cy.get('[data-test="tt-sayfa"]', { timeout: 15000 }).should('exist')
    cy.checkA11y(null, AXE_SECENEKLERI)
  })
})
