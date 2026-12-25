/**
 * Rol/izin koruması (E2E).
 *
 * İki senaryo ailesi:
 *  1) USER rolü, roller ucu boş döndüğünde (yetkisiz) → izin isteyen tüm
 *     modül rotaları /yetki-reddi'ne düşer. Admin rotaları ayrıca test edilir.
 *  2) USER rolü yetkili (roller ucu gerçek yetki kodlarını döndürür) → aynı
 *     rotalar açılır; kısıt eklemek yetkili kullanıcı akışını bozmaz (regresyon).
 *
 * NOT: Genel yakalayıcı EN BAŞA tanımlanır: Cypress aynı isteğe birden fazla
 * intercept uygulandığında EN SON tanımlananı seçer. Catch-all sonda kalsaydı
 * `/api/kullanicilar/ben` ve `/api/yetkiler/roller` mock'larını gölgeler,
 * `hasPermission` her koşulda false döner ve testin varlık sebebi anlamsızlaşırdı.
 */

const GIRIS_CEVABI = {
  id: 2,
  username: 'user',
  displayName: 'User',
  role: 'USER',
  token: 'test-token',
  sirketId: 1,
  sirketAdi: 'Test',
  twoFactorGerekli: false,
  sirketler: [{ id: 1, ad: 'Test' }]
}

const BEN_CEVABI = {
  id: 2,
  username: 'user',
  displayName: 'User',
  role: 'USER',
  sirketId: 1,
  companyName: 'Test'
}

/** Ortak API mock'ları; `rollerCevabi` verilirse yetki listesi mock'lanır. */
function mocklariKur(rollerCevabi) {
  cy.intercept('GET', '/api/**', { statusCode: 200, body: [] }).as('catchAll')
  cy.intercept('POST', '/api/kullanicilar/giris', { statusCode: 200, body: GIRIS_CEVABI }).as('login')
  cy.intercept('POST', '/api/kullanicilar/giris-sirket', {
    statusCode: 200,
    body: {
      id: 2,
      username: 'user',
      displayName: 'User',
      role: 'USER',
      token: 'test-token',
      sirketId: 1,
      sirketAdi: 'Test',
      companyName: 'Test'
    }
  }).as('girisSirket')
  cy.intercept('GET', '/api/sirketler/aktif', []).as('sirketler')
  cy.intercept('GET', '/api/kullanicilar/ben', { statusCode: 200, body: BEN_CEVABI }).as('ben')
  cy.intercept('GET', '/api/yetkiler/roller', { statusCode: 200, body: rollerCevabi }).as('roller')
  cy.intercept('GET', '/api/yetkiler/moduller', []).as('moduller')
  cy.intercept('GET', '/api/yetkiler', []).as('yetkiler')
  cy.intercept('GET', '/api/doviz', []).as('doviz')
  cy.intercept('GET', '/api/dashboard', {
    statusCode: 200,
    body: {
      toplamCariSayisi: 0,
      toplamBakiye: 0,
      toplamFatura: 0,
      toplamStok: 0,
      aylikGelirGider: [],
      sonHareketler: [],
      enCokSatanlar: []
    }
  }).as('dashboard')
}

function girisYap() {
  cy.visit('/giris')
  cy.get('[data-test="giris-username"]').type('user')
  cy.get('input[type="password"]').type('123456')
  cy.contains('Giriş Yap').click()
  cy.wait('@login')
  cy.get('body').then(($body) => {
    if ($body.find('.p-dialog-mask').length > 0) {
      cy.get('body').type('{esc}')
      cy.wait(300)
    }
  })
}

describe('Rol koruması — yetkisiz USER', () => {
  beforeEach(() => {
    // Roller ucu boş: kullanıcının hiçbir modül yetkisi yok.
    mocklariKur([])
    girisYap()
  })

  it('admin rotalarına giremez', () => {
    cy.visit('/kullanicilar')
    cy.url().should('include', '/yetki-reddi')

    cy.visit('/sirketler')
    cy.url().should('include', '/yetki-reddi')

    cy.visit('/sistem')
    cy.url().should('include', '/yetki-reddi')

    cy.visit('/yedekler')
    cy.url().should('include', '/yetki-reddi')

    cy.visit('/sistem-durum')
    cy.url().should('include', '/yetki-reddi')

    cy.visit('/butceler')
    cy.url().should('include', '/yetki-reddi')

    cy.visit('/denetim')
    cy.url().should('include', '/yetki-reddi')
  })

  it('izin isteyen modül rotalarına giremez', () => {
    cy.visit('/faturalar')
    cy.url().should('include', '/yetki-reddi')

    cy.visit('/cari-hesaplar')
    cy.url().should('include', '/yetki-reddi')

    cy.visit('/stoklar')
    cy.url().should('include', '/yetki-reddi')
  })

  it('hassas ekranlar (K2) izin istiyor: onay ayarları / masraflar / kritik stok', () => {
    cy.visit('/onay-ayarlari')
    cy.url().should('include', '/yetki-reddi')

    cy.visit('/masraflar')
    cy.url().should('include', '/yetki-reddi')

    cy.visit('/kritik-stok')
    cy.url().should('include', '/yetki-reddi')
  })

  it('menü izni ile router izni eşleşen rotalar (Y4) reddedilir', () => {
    cy.visit('/crm')
    cy.url().should('include', '/yetki-reddi')

    cy.visit('/crm-merkezi')
    cy.url().should('include', '/yetki-reddi')

    cy.visit('/adres-defteri')
    cy.url().should('include', '/yetki-reddi')

    cy.visit('/e-fatura')
    cy.url().should('include', '/yetki-reddi')

    cy.visit('/teslimatlar')
    cy.url().should('include', '/yetki-reddi')
  })
})

describe('Rol koruması — yetkili USER (regresyon)', () => {
  beforeEach(() => {
    mocklariKur([
      {
        id: 1,
        ad: 'USER',
        yetkiler: [
          { kod: 'FATURA_READ' },
          { kod: 'CARI_READ' },
          { kod: 'STOK_READ' },
          { kod: 'SIPARIS_READ' },
          { kod: 'FINANS_READ' },
          { kod: 'SISTEM_READ' }
        ]
      }
    ])
    girisYap()
  })

  it('yetkisi olan modül rotaları açılır', () => {
    cy.visit('/faturalar')
    cy.url().should('include', '/faturalar')
    cy.url().should('not.include', '/yetki-reddi')

    cy.visit('/stoklar')
    cy.url().should('include', '/stoklar')
    cy.url().should('not.include', '/yetki-reddi')
  })

  it('hassas ekranlar yetkili kullanıcıya açık kalır (K2 regresyon)', () => {
    cy.visit('/onay-ayarlari')
    cy.url().should('include', '/onay-ayarlari')
    cy.url().should('not.include', '/yetki-reddi')

    cy.visit('/masraflar')
    cy.url().should('include', '/masraflar')
    cy.url().should('not.include', '/yetki-reddi')

    cy.visit('/kritik-stok')
    cy.url().should('include', '/kritik-stok')
    cy.url().should('not.include', '/yetki-reddi')
  })

  it('admin rotaları yine kapalıdır', () => {
    cy.visit('/kullanicilar')
    cy.url().should('include', '/yetki-reddi')
  })

  it('SISTEM_READ ile eski yedek rotası Sistem Merkezi Yedekleme sekmesini açar', () => {
    cy.intercept('GET', '/api/sistem/yedekleme/ozet', {
      statusCode: 200,
      body: { yedekler: [], zamanlama: null, gecmis: [] }
    }).as('yedekOzet')
    cy.intercept('GET', '/api/sistem/yedekleme/gecmis', { statusCode: 200, body: [] }).as('yedekGecmis')
    cy.intercept('GET', '/api/sistem/yedekleme/cloud-config', { statusCode: 200, body: {} }).as('yedekCloud')

    cy.visit('/yedekler')
    cy.location('pathname').should('eq', '/sistem')
    cy.location('search').should('include', 'sekme=yedekleme')
    cy.url().should('not.include', '/yetki-reddi')
    cy.get('[data-test="sm-tab-yedekleme"]').should('have.class', 'sm-sekme--aktif')
  })
})
