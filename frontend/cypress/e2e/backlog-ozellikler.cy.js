// Backlog paketi: Sistem Merkezi > Yedekleme sekmesi (mock API).
// /yedekler eski rotası artık /sistem?sekme=yedekleme adresine yönlendirilir;
// ekran kanonik /api/sistem/yedekleme/** uçlarını kullanır.
describe('Sistem Merkezi > Yedekleme', () => {
  it('Yedekleme sekmesini yükler; doğrulama ve dry-run tatbikatı sonuçlarını gösterir', () => {
    cy.viewport(1400, 900)
    cy.girisYap()

    cy.intercept('GET', '**/api/sistem/yedekleme/ozet', {
      statusCode: 200,
      body: {
        yedekler: [{
          filename: 'raspelerp_DAILY_20261219_030000.sql.gz',
          tur: 'DAILY',
          boyut: 512,
          tarih: '2026-12-19T03:00:00',
          sha256: 'abcdef1234567890abcdef1234567890abcdef1234567890abcdef1234567890'
        }],
        zamanlama: {
          autoCron: '0 0 3 * * ?',
          totalBackups: 1,
          totalSize: 512,
          lastBackup: null,
          counts: { DAILY: 1, WEEKLY: 0, MONTHLY: 0, YEARLY: 0 },
          retention: { DAILY: 30, WEEKLY: 180, MONTHLY: 365, YEARLY: 3650 }
        },
        gecmis: []
      }
    }).as('yedekOzet')
    cy.intercept('GET', '**/api/sistem/yedekleme/gecmis', {
      statusCode: 200,
      body: []
    }).as('yedekGecmis')
    cy.intercept('GET', '**/api/sistem/yedekleme/cloud-config', {
      statusCode: 200,
      body: { status: 'DEVRE_DISI', enabled: false, provider: 'MINIO' }
    }).as('yedekCloud')
    cy.intercept('POST', '**/api/sistem/yedekleme/dogrula*', {
      statusCode: 200,
      body: {
        durum: 'OK',
        sonYedek: 'raspelerp_DAILY_20261219_030000.sql.gz',
        yasSaat: 1,
        butunluk: true,
        toplamYedek: 1
      }
    }).as('dogrula')
    cy.intercept('POST', '**/api/sistem/yedekleme/tatbikat*', {
      statusCode: 200,
      body: {
        durum: 'BASARILI',
        dryRun: true,
        filename: 'raspelerp_DAILY_20261219_030000.sql.gz',
        mesaj: 'Tatbikat başarılı: arşiv açıldı ve SQL dökümü doğrulandı; canlı veritabanına dokunulmadı.',
        acikBoyut: 2048,
        sureMs: 12
      }
    }).as('tatbikat')

    cy.visit('/yedekler')
    cy.location('pathname').should('eq', '/sistem')
    cy.location('search').should('include', 'sekme=yedekleme')
    cy.get('[data-test="sm-tab-yedekleme"]').should('have.class', 'sm-sekme--aktif')
    cy.wait('@yedekOzet')

    cy.contains('h2', 'Yedekleme Merkezi').should('be.visible')
    cy.contains('td', 'raspelerp_DAILY_20261219_030000.sql.gz').should('be.visible')
    cy.get('[data-test="yedek-zamanlama-DAILY"]').should('contain', '1').and('contain', '30')

    cy.contains('button', 'Yedekleri Doğrula', { timeout: 15000 }).should('be.visible').click()
    cy.wait('@dogrula')
    cy.contains('Yedek doğrulaması tamamlandı.').should('be.visible')

    cy.contains('button', 'Tatbikat (Dry-run)', { timeout: 15000 }).should('be.visible').click()
    cy.wait('@tatbikat')
    cy.contains('Geri yükleme tatbikatı tamamlandı.').should('be.visible')
  })
})
