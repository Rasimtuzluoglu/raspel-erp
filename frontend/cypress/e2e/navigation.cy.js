describe('Navigation', () => {
  beforeEach(() => {
    // Genel yakalayici EN BASA tanimlanir: Cypress aynı istege birden fazla
    // intercept uygulandığında EN SON tanımlananı seçer. Sonda kalsaydı
    // `/api/kullanicilar/ben` mock'unu gölgeler ve menü/gizli öğe kontrolleri
    // yanlış kullanıcı durumu üzerinden koşardı.
    cy.intercept('GET', '/api/**', { statusCode: 200, body: [] }).as('catchAll')

    cy.intercept('POST', '/api/kullanicilar/giris', {
      statusCode: 200,
      body: {
        id: 1, username: 'admin', displayName: 'Admin', role: 'ADMIN',
        token: 'test-token', sirketId: 1, sirketAdi: 'Test Şirketi',
        twoFactorGerekli: false,
        sirketler: [{ id: 1, ad: 'Test Şirketi' }]
      }
    }).as('login')
    cy.intercept('POST', '/api/kullanicilar/giris-sirket', {
      statusCode: 200,
      body: {
        id: 1, username: 'admin', displayName: 'Admin', role: 'ADMIN',
        token: 'test-token', sirketId: 1, sirketAdi: 'Test Şirketi', companyName: 'Test Şirketi'
      }
    }).as('girisSirket')
    cy.intercept('GET', '/api/sirketler/aktif', []).as('sirketler')
    cy.intercept('GET', '/api/kullanicilar/ben', {
      statusCode: 200,
      body: { id: 1, username: 'admin', displayName: 'Admin', role: 'ADMIN', sirketId: 1, companyName: 'Test Şirketi' }
    }).as('ben')
    cy.intercept('GET', '/api/yetkiler/roller', ['ADMIN']).as('roller')
    cy.intercept('GET', '/api/yetkiler/moduller', ['CARI', 'FATURA', 'STOK']).as('moduller')
    cy.intercept('GET', '/api/yetkiler', []).as('yetkiler')
    cy.intercept('GET', '/api/doviz', []).as('doviz')
    cy.intercept('GET', '/api/dashboard', {
      statusCode: 200,
      body: { toplamCariSayisi: 0, toplamBakiye: 0, toplamFatura: 0, toplamStok: 0, aylikGelirGider: [], sonHareketler: [], enCokSatanlar: [] }
    }).as('dashboard')
    // Sistem Merkezi/İstisna uçları: sayfa ilk açılışta boş durumla kararlı kalsın.
    cy.intercept('GET', '/api/sistem/**', { statusCode: 200, body: [] }).as('sistemCatchAll')
    cy.intercept('GET', '/api/sistem/audit/olaylar*', {
      statusCode: 200,
      body: { content: [], totalElements: 0, totalPages: 0 }
    }).as('sistemAuditOlaylar')
    cy.intercept('GET', '/api/sistem/yedekleme/ozet', {
      statusCode: 200,
      body: { yedekler: [], zamanlama: null, gecmis: [] }
    }).as('sistemYedekOzet')
    cy.intercept('GET', '/api/sistem/yedekleme/gecmis', { statusCode: 200, body: [] }).as('sistemYedekGecmis')
    cy.intercept('GET', '/api/sistem/yedekleme/cloud-config', { statusCode: 200, body: {} }).as('sistemYedekCloud')
    cy.intercept('GET', '/api/sistem/saglik', {
      statusCode: 200,
      body: { durum: 'UP', surum: '2.12.0', uptimeMs: 1000, bilesenler: {} }
    }).as('sistemSaglik')
    cy.intercept('GET', '/api/sistem/saglik/gecmis*', { statusCode: 200, body: [] }).as('sistemSaglikGecmis')
    cy.intercept('GET', '/api/istisna-kurallari*', { statusCode: 200, body: [] }).as('istisnaKurallari')

    cy.window().then((win) => {
      win.localStorage.setItem('raspel_erp_gelismis_mod', 'true')
    })

    cy.visit('/giris')
    cy.get('[data-test="giris-username"]').type('admin')
    cy.get('input[type="password"]').type('Admin123!')
    cy.contains('Giriş Yap').click()
    cy.wait('@login')
    cy.url().should('not.include', '/giris')
    cy.get('body').then(($body) => {
      if ($body.find('.p-dialog-mask').length > 0) {
        cy.get('body').type('{esc}')
        cy.wait(300)
      }
    })
  })

  it('should navigate to Dashboard', () => {
    cy.contains('Ana Sayfa').click()
    cy.get('[data-test="dashboard-kokpit"]').should('be.visible')
  })

  it('should navigate to Cari Hesaplar', () => {
    cy.contains('Cari').click()
    cy.url().should('include', '/cari-hesaplar')
  })

  it('should navigate to Faturalar', () => {
    cy.contains('Faturalar').click()
    cy.url().should('include', '/faturalar')
  })

  it('should navigate to Stok', () => {
    cy.contains('Stok').click()
    cy.url().should('include', '/stoklar')
  })

  it('should navigate to Banka', () => {
    cy.contains('Banka').click()
    cy.url().should('include', '/bankalar')
  })

  it('should navigate to Personel', () => {
    cy.contains('Personel').click()
    cy.url().should('include', '/personel')
  })

  it('sidebar yalnız operasyonel alanları ve Araçlar grubunu gösterir', () => {
    cy.get('.sidebar').should('be.visible')
    cy.get('.sidebar').within(() => {
      cy.contains('.menu-grup', 'İnsan Kaynakları').should('exist')
      cy.contains('.menu-grup', 'Araçlar').should('exist')
      cy.contains('Ayarlar').should('exist')
      cy.contains('.menu-grup', 'Yönetim').should('not.exist')
      cy.contains('Yedekleme').should('not.exist')
      cy.contains('Şirketler').should('not.exist')
      cy.contains('Kullanıcılar').should('not.exist')
      cy.contains('Sistem Durumu').should('not.exist')
      cy.contains('Kategoriler').should('not.exist')
    })
  })

  it('should navigate to Sistem Merkezi via Ayarlar > Yönetim (admin only)', () => {
    cy.visit('/hesap-ayarlari')
    cy.get('[data-test="yonetim-yedekler"]').should('not.exist')
    cy.get('[data-test="yonetim-sistem-durum"]').should('not.exist')
    cy.get('[data-test="yonetim-sistem-merkezi"]')
      .scrollIntoView()
      .should('be.visible')
      .should('have.attr', 'href', '/sistem')
      .click()
    cy.url().should('include', '/sistem')
    cy.url().should('not.include', '/yetki-reddi')
    cy.get('[data-test="page-header-ayarlar"]').should('not.exist')
    // Sistem Merkezi kendi sidebar girişidir; Ayarlar dönüş linki gösterilmez.
  })

  it('Ayarlar bölümünden gidilen yönetim sayfasında geri bağlantısı bölümü korur', () => {
    cy.visit('/hesap-ayarlari?bolum=guvenlik')
    cy.get('[data-test="yonetim-kullanicilar"]').scrollIntoView().should('be.visible').click()
    cy.url().should('include', '/kullanicilar')
    cy.get('[data-test="page-header-ayarlar"]')
      .should('have.attr', 'href', '/hesap-ayarlari?bolum=guvenlik')
      .click()
    cy.url().should('include', '/hesap-ayarlari?bolum=guvenlik')
  })

  it('doğrudan açılan yönetim sayfasında Ayarlar bağlantısı güvenli varsayılana döner', () => {
    cy.visit('/kullanicilar')
    cy.get('[data-test="page-header-ayarlar"]').should('have.attr', 'href', '/hesap-ayarlari')
  })

  it('eski /yedekler ve /sistem-durum rotaları Sistem Merkezi sekmelerine yönlendirir ve query korunur', () => {
    cy.visit('/yedekler?kor=1')
    cy.location('pathname').should('eq', '/sistem')
    cy.location('search').should('include', 'sekme=yedekleme').and('include', 'kor=1')
    cy.get('[data-test="sm-tab-yedekleme"]').should('have.class', 'sm-sekme--aktif')
    cy.get('[data-test="page-header-ayarlar"]').should('not.exist')

    cy.visit('/sistem-durum?kor=1')
    cy.location('pathname').should('eq', '/sistem')
    cy.location('search').should('include', 'sekme=saglik').and('include', 'kor=1')
    cy.get('[data-test="sm-tab-saglik"]').should('have.class', 'sm-sekme--aktif')
  })

  it('should logout successfully', () => {
    cy.get('.logout-icon-btn').click()
    cy.url().should('include', '/giris')
    cy.contains('Giriş Yap').should('be.visible')
  })

  it('gorunum ayarlari menusu acilirken sayfa kaymaz', () => {
    cy.viewport(1440, 520)
    cy.visit('/hesap-ayarlari')
    cy.get('.theme-toggle-btn').should('be.visible')
    cy.window().then((win) => {
      win.scrollTo(0, 0)
      expect(win.scrollY).to.eq(0)
    })
    cy.get('.theme-toggle-btn').click()
    cy.get('#theme-menu').should('be.visible')
    cy.get('#theme-menu .mode-btn').first().should('have.focus')
    cy.window().then((win) => {
      expect(win.scrollY, 'menu acilirken scrollY degismemeli').to.eq(0)
    })
    cy.get('body').type('{esc}')
    cy.get('#theme-menu').should('not.exist')
  })

  it('bilinmeyen rota 404 basligi gosterir, tekrarli breadcrumb ve ham yol gorunmez', () => {
    cy.visit('/olmayan-sayfa-xyz')
    cy.title().should('eq', 'Sayfa Bulunamadı · RasPel ERP')
    cy.contains('h1', '404').should('be.visible')
    cy.contains('Aradığınız sayfa bulunamadı.').should('be.visible')
    // Tek seviyeli sayfada "Ana Sayfa > Sayfa Bulunamadı" tekrari gizlenir.
    cy.get('.breadcrumb').should('not.exist')
    cy.get('.not-found').should('not.contain', 'olmayan')
    cy.contains('a', 'Ana Sayfaya Dön').should('be.visible')
  })

  it('Ctrl+K hizli arama dialogu erisilebilir semantik tasir', () => {
    cy.get('body').type('{ctrl}k')
    cy.get('.qs-modal')
      .should('have.attr', 'role', 'dialog')
      .and('have.attr', 'aria-modal', 'true')
      .and('have.attr', 'aria-label', 'Hızlı Arama')
    cy.get('.qs-input')
      .should('have.attr', 'role', 'combobox')
      .and('have.attr', 'aria-label')
    cy.get('body').type('{esc}')
    cy.get('.qs-overlay').should('not.exist')
  })

  it('Ctrl+K hizli aramada Tab odagi modal icinde dongusel kalir', () => {
    cy.get('body').type('{ctrl}k')
    cy.get('.qs-modal').should('be.visible')
    cy.get('.qs-input').should('have.focus')
    // Ilk odaktan Shift+Tab: son odaklanabilir ogeye sarar, modal disina cikmaz.
    cy.get('.qs-modal').trigger('keydown', { key: 'Tab', shiftKey: true })
    cy.get('.qs-modal .qs-komut').last().should('have.focus')
    // Son ogeden Tab: ilk ogeye (arama kutusu) doner.
    cy.get('.qs-modal').trigger('keydown', { key: 'Tab' })
    cy.get('.qs-input').should('have.focus')
    cy.get('body').type('{esc}')
    cy.get('.qs-overlay').should('not.exist')
  })
})
