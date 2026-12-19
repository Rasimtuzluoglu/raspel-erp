// Backlog paketi: yedek geri yükleme tatbikatı UI (mock API).
describe('Yedek geri yükleme tatbikatı', () => {
  it('Yedekler ekranından dry-run tatbikatı çalıştırır ve sonucu gösterir', () => {
    cy.viewport(1400, 900)
    cy.girisYap()

    cy.intercept('GET', '**/api/backups/schedule', {
      statusCode: 200,
      body: { autoCron: '0 0 3 * * ?', totalBackups: 1, totalSize: 512, counts: {}, lastBackup: null }
    })
    cy.intercept('GET', '**/api/backups/cloud-config', {
      statusCode: 200,
      body: { status: 'DEVRE_DISI', enabled: false, provider: 'MINIO' }
    })
    cy.intercept('GET', '**/api/backups/dogrula', {
      statusCode: 200,
      body: {
        durum: 'OK',
        sonYedek: 'raspelerp_DAILY_20261219_030000.sql.gz',
        yasSaat: 1,
        butunluk: true,
        toplamYedek: 1
      }
    })
    cy.intercept('GET', '**/api/backups', {
      statusCode: 200,
      body: [{
        filename: 'raspelerp_DAILY_20261219_030000.sql.gz',
        type: 'DAILY', size: 512, lastModified: Date.now()
      }]
    })
    cy.intercept('POST', '**/api/backups/tatbikat*', {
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
    cy.contains('button', 'Geri Yükleme Tatbikatı', { timeout: 15000 }).should('be.visible').click()
    cy.wait('@tatbikat')
    cy.contains('Tatbikat başarılı').should('be.visible')
    cy.contains('raspelerp_DAILY_20261219_030000.sql.gz').should('be.visible')
  })
})
