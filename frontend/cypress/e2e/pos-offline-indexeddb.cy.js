import { POS_DB_SURUM } from '../../src/composables/posDeposu.js'
// Aşama 1: POS çevrimdışı satış kuyruğu IndexedDB kalıcılığı, reload ve
// idempotency anahtarıyla senkronizasyon. Tüm API'ler mock'lanır.
describe('POS Offline-First (IndexedDB kuyruk)', () => {
  const urunler = [
    {
      id: 1,
      ad: 'Offline Test Urunu',
      stokKodu: 'STK-OFF-1',
      barkod: '1234567890',
      fiyat: 100,
      satisFiyati: 100,
      miktar: 50,
      birim: 'Adet',
      kategori: 'Gıda',
      marka: 'Test',
      stokGrubu: 'Mamul'
    }
  ]

  const ayarlar = { yoneticiOnayEsigiTutar: 100, yoneticiOnayEsigiYuzde: 20, iadeOnayEsigiTutar: 1000 }

  const hesaplaYaniti = (body) => {
    const kalemler = body.kalemler || []
    const araToplam = kalemler.reduce(
      (s, k) => s + Number(k.adet || 0) * Number(k.birimFiyat || 0),
      0
    )
    return {
      araToplam,
      kampanyaIndirimi: 0,
      manuelIndirim: 0,
      hediyeCekiTutari: 0,
      genelToplam: araToplam,
      kampanyalar: [],
      kupon: null,
      hediyeCeki: null,
      satirIndirimleri: [],
      yoneticiOnayiGerekli: false,
      yoneticiOnayEsigiTutar: 100,
      yoneticiOnayEsigiYuzde: 20,
      manuelIndirimOrani: 0
    }
  }

  const kuyrukOku = () =>
    cy.window().then(
      (win) =>
        new Promise((resolve, reject) => {
          const istek = win.indexedDB.open('raspel-pos', POS_DB_SURUM)
          istek.onupgradeneeded = () => {
            const db = istek.result
            if (!db.objectStoreNames.contains('satis_kuyrugu')) {
              db.createObjectStore('satis_kuyrugu', { keyPath: 'id' })
            }
            if (!db.objectStoreNames.contains('katalog')) {
              db.createObjectStore('katalog', { keyPath: 'anahtar' })
            }
          }
          istek.onsuccess = () => {
            const db = istek.result
            if (!db.objectStoreNames.contains('satis_kuyrugu')) {
              resolve([])
              return
            }
            const req = db.transaction('satis_kuyrugu', 'readonly').objectStore('satis_kuyrugu').getAll()
            req.onsuccess = () => resolve(req.result || [])
            req.onerror = () => reject(req.error)
          }
          istek.onerror = () => reject(istek.error)
        })
    )

  const posHazirla = ({ satisHata = false } = {}) => {
    cy.viewport(1600, 900)
    cy.girisYap()
    cy.posKatalogMockla(urunler)
    cy.intercept('GET', '**/api/pos-kampanyalar/ayarlar', { statusCode: 200, body: ayarlar }).as('posAyarlar')
    cy.intercept('POST', '**/api/pos-kampanyalar/hesapla', (req) => {
      req.reply({ statusCode: 200, body: hesaplaYaniti(req.body || {}) })
    }).as('hesapla')
    cy.intercept('GET', '**/api/drivers', { statusCode: 200, body: [] })
    if (satisHata) {
      cy.intercept('POST', '/api/faturalar', { forceNetworkError: true }).as('satisAgHatasi')
    } else {
      cy.intercept('POST', '/api/faturalar', {
        statusCode: 200,
        body: { id: 501, faturaNumarasi: 'FTR-OFF-501' }
      }).as('satisGonder')
    }
    cy.intercept('POST', '/api/faturalar/*/yazdirma', { statusCode: 200, body: {} })
    cy.visit('/hizli-satis')
    cy.window().then((win) => {
      cy.stub(win, 'print')
      cy.stub(win, 'open').returns({
        document: { write() {}, close() {} },
        focus() {},
        print() {}
      })
    })
    cy.get('.pos-container').should('exist')
  }

  it('cevrimdisi satis IndexedDB kuyruguna yazilir, reload sonrasi korunur ve gonderilir', () => {
    posHazirla({ satisHata: true })
    cy.window().then((win) => {
      // Onceki testlerden kalabilecek kuyruk/kilit temizligi.
      win.localStorage.removeItem('raspel_offline_satis_kuyrugu')
      win.localStorage.removeItem('raspel_pos_senkron_kilit')
    })

    cy.get('input.komut-kutu-girdi').type('1234567890{enter}')
    cy.get('.sepet-item').should('have.length', 1)
    cy.get('.yeni-odeme-btn').click()
    cy.get('.p-dialog').should('be.visible')
    cy.contains('.p-dialog button', 'Satışı Tamamla').click()
    cy.wait('@satisAgHatasi')

    cy.get('.bekleyen-satis-banner', { timeout: 15000 }).should('be.visible').and('contain', '1')
    kuyrukOku().then((kuyruk) => {
      expect(kuyruk).to.have.length(1)
      expect(kuyruk[0].sirketId).to.eq(1)
      expect(kuyruk[0].kullaniciId).to.eq(1)
      expect(kuyruk[0].anahtar).to.be.a('string').and.not.be.empty
      expect(kuyruk[0].satis).to.not.have.property('yoneticiOnayToken')
    })
    cy.window().then((win) => {
      expect(win.localStorage.getItem('raspel_offline_satis_kuyrugu')).to.be.null
    })

    cy.reload()
    cy.get('.pos-container').should('exist')
    cy.get('.bekleyen-satis-banner', { timeout: 15000 }).should('be.visible').and('contain', '1')
    kuyrukOku().then((kuyruk) => {
      expect(kuyruk).to.have.length(1)
      expect(kuyruk[0].sirketId).to.eq(1)
    })

    // Bağlantı gelince kuyruk aynı idempotency anahtarıyla gönderilir.
    let beklenenAnahtar = null
    kuyrukOku().then((kuyruk) => {
      beklenenAnahtar = kuyruk[0].anahtar
    })
    cy.intercept('POST', '/api/faturalar', {
      statusCode: 200,
      body: { id: 501, faturaNumarasi: 'FTR-OFF-501' }
    }).as('satisGonder')
    cy.get('.bekleyen-satis-banner button').click()
    cy.wait('@satisGonder').then(({ request }) => {
      const gonderilen = request.headers['x-idempotency-key'] || request.headers['X-Idempotency-Key']
      expect(gonderilen).to.eq(beklenenAnahtar)
    })
    cy.get('.bekleyen-satis-banner').should('not.exist')
    kuyrukOku().then((kuyruk) => {
      expect(kuyruk).to.have.length(0)
    })
  })

  it('eski localStorage kuyrugu IndexedDB kuyruguna tasinir ve eski anahtar temizlenir', () => {
    posHazirla({ satisHata: true })
    cy.window().then((win) => {
      win.localStorage.setItem(
        'raspel_offline_satis_kuyrugu',
        JSON.stringify([
          {
            id: 'eski-1',
            anahtar: 'ana-eski-1',
            satis: { tur: 'SATIS', genelToplam: 100 },
            meta: null,
            olusturma: 123
          }
        ])
      )
    })

    cy.reload()
    cy.get('.pos-container').should('exist')
    cy.get('.bekleyen-satis-banner', { timeout: 15000 }).should('be.visible').and('contain', '1')
    cy.window().then((win) => {
      expect(win.localStorage.getItem('raspel_offline_satis_kuyrugu')).to.be.null
    })
    kuyrukOku().then((kuyruk) => {
      expect(kuyruk).to.have.length(1)
      expect(kuyruk[0].id).to.eq('eski-1')
      expect(kuyruk[0].anahtar).to.eq('ana-eski-1')
      expect(kuyruk[0].sirketId).to.eq(1)
    })
  })
})
