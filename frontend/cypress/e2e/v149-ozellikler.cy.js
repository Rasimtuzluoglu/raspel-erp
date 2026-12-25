// v1.49.0: Karma odeme, kalici sepet parklari, favori urun tuslari,
// Satis ekraninda barkod hizli ekleme + TASLAK kaydetme (mock API).
describe('v1.49.0 Satis ve Hizli Satis (POS) ozellikleri', () => {
  const urun = {
    id: 1,
    ad: 'Test Kahve',
    stokKodu: 'STK-1',
    barkod: '1234567890',
    fiyat: 100,
    satisFiyati: 100,
    miktar: 50,
    kdvOrani: 20,
    birim: 'Adet',
    kategori: 'Gida'
  }

  const kampanyaMocklari = () => {
    cy.intercept('GET', '/api/pos-kampanyalar/ayarlar', {
      statusCode: 200,
      body: { yoneticiOnayEsigiTutar: 1000, yoneticiOnayEsigiYuzde: 50 }
    })
    cy.intercept('POST', '/api/pos-kampanyalar/hesapla', (req) => {
      const kalemler = req.body?.kalemler || []
      const brut = kalemler.reduce(
        (top, k) => top + (Number(k.birimFiyat) || 0) * (Number(k.adet) || 0),
        0
      )
      const manuel = Math.min(Number(req.body?.manuelIndirim) || 0, brut)
      req.reply({
        statusCode: 200,
        body: {
          kampanyaIndirimi: 0,
          manuelIndirim: manuel,
          hediyeCekiTutari: 0,
          genelToplam: Math.max(0, brut - manuel),
          yoneticiOnayiGerekli: false,
          kampanyalar: []
        }
      })
    })
  }

  describe('Hizli Satis (POS)', () => {
    beforeEach(() => {
      cy.viewport(1600, 900)
      cy.girisYap()
      cy.posKatalogMockla([urun])
      kampanyaMocklari()
      cy.intercept('GET', '/api/drivers', { statusCode: 200, body: [] })
      cy.intercept('POST', '/api/faturalar', {
        statusCode: 200,
        body: { id: 99, faturaNumarasi: 'FTR-POS-0001' }
      }).as('satisOlustur')
      cy.intercept('POST', '/api/faturalar/*/yazdirma', { statusCode: 200, body: {} })
      cy.visit('/hizli-satis', {
        onBeforeLoad(win) {
          win.localStorage.setItem('raspel_pos_yeni_akis', 'true')
        }
      })
      cy.get('.pos-container').should('exist')
    })

    it('karma odeme: tender ekleme, kalan aktarma ve odemeler payloadi', () => {
      cy.get('input.komut-kutu-girdi').type('1234567890{enter}')
      cy.get('.sepet-item').should('have.length', 1)
      cy.get('.yeni-odeme-btn').click()
      cy.get('.p-dialog').should('be.visible')

      // Tek yontem -> karma odemeye gec
      cy.get('[data-test="karma-baslat"]').click()
      cy.get('[data-test="tender-liste"]').should('be.visible')
      cy.get('[data-test="tender-satir"]').should('have.length', 1)

      // Ilk tender tutarini 40 yap -> kalan 60, tamamla pasif
      // PrimeVue InputNumber (currency) native clear() ile temizlenmez; selectall + yaz + blur.
      cy.get('[data-test="tender-tutar"] input').first().type('{selectall}40').trigger('blur')
      cy.get('[data-test="tender-kalan"]').should('contain', '60')
      cy.get('[data-test="pos-odeme-tamamla"]').should('be.disabled')

      // Yeni tender ekle -> kalan tutar otomatik onerilir (60)
      cy.get('[data-test="tender-ekle"]').click()
      cy.get('[data-test="tender-satir"]').should('have.length', 2)
      cy.get('.tender-satir').eq(1).find('[data-test="tender-tutar"] input').invoke('val').should('match', /60/)
      cy.get('[data-test="pos-odeme-tamamla"]').should('not.be.disabled')

      cy.get('[data-test="pos-odeme-tamamla"]').click()
      cy.wait('@satisOlustur').its('request.body').then((govde) => {
        expect(govde.odemeler).to.have.length(2)
        expect(Number(govde.odemeler[0].tutar)).to.eq(40)
        expect(Number(govde.odemeler[1].tutar)).to.eq(60)
        expect(govde.odemeler[0].odemeYontemi).to.eq('NAKIT')
        expect(govde.odemeler[1].odemeYontemi).to.eq('NAKIT')
      })
    })

    it('sepet parki ve favori urunler kalici (IndexedDB) ve Alt+1 kisayolu', () => {
      // Favori ekle (yildiz)
      cy.get('[data-test="favori-yildiz"]').first().click({ force: true })
      cy.get('[data-test="favori-section"]').should('be.visible')
      cy.get('[data-test="favori-chip"]').should('have.length', 1)

      // Sepete ekle ve park et
      cy.get('input.komut-kutu-girdi').type('1234567890{enter}')
      cy.get('.sepet-item').should('have.length', 1)
      cy.get('.park-btn').click()
      cy.get('.park-chip').should('have.length', 1)

      // Sayfa yenilendikten sonra park ve favori korunur
      cy.reload()
      cy.get('.pos-container').should('exist')
      cy.get('.park-chip').should('have.length', 1)
      cy.get('[data-test="favori-section"]').should('be.visible')

      // Alt+1 favori urunu sepete ekler
      cy.get('body').trigger('keydown', { key: '1', code: 'Digit1', altKey: true })
      cy.get('.sepet-item').should('have.length', 1)
    })
  })

  describe('Satis (B2B)', () => {
    beforeEach(() => {
      cy.viewport(1440, 900)
      cy.girisYap()
      cy.intercept('GET', '/api/faturalar?*', {
        statusCode: 200,
        body: { content: [], totalElements: 0, totalPages: 0, size: 25, number: 0 }
      }).as('satisListesi')
      cy.intercept('GET', '/api/stoklar/barkod/8690000000001', {
        statusCode: 200,
        body: {
          id: 11,
          ad: 'Satis Kahve',
          stokKodu: 'STK-11',
          barkod: '8690000000001',
          satisFiyati: 120,
          fiyat: 120,
          kdvOrani: 20,
          miktar: 50,
          birim: 'Adet'
        }
      }).as('barkodBul')
      cy.intercept('GET', '**/api/stoklar/satis-onerileri*', {
        statusCode: 200,
        body: [
          {
            id: 11,
            ad: 'Satis Kahve',
            stokKodu: 'STK-11',
            barkod: '8690000000001',
            satisFiyati: 120,
            fiyat: 120,
            kdvOrani: 20,
            miktar: 50,
            birim: 'Adet'
          }
        ]
      })
      kampanyaMocklari()
      cy.visit('/satislar')
      cy.wait('@satisListesi')
    })

    it('barkodla hizli urun ekler, karma odeme secer ve TASLAK kaydeder', () => {
      cy.intercept('POST', '/api/faturalar', (req) => {
        req.reply({
          statusCode: 201,
          body: { id: 501, faturaNumarasi: 'FTR-TASLAK-1', ...req.body }
        })
      }).as('taslakKaydet')

      cy.get('.page-header button').first().click()
      cy.get('[data-test="satis-barkod"]').should('be.visible').type('8690000000001{enter}')
      cy.wait('@barkodBul')
      cy.get('.kalem-tablo .p-datatable-tbody tr').should('have.length', 1)
      cy.get('.kalem-tablo .p-datatable-tbody tr input').first().should('have.value', 'Satis Kahve')

      // Karma odeme tender listesi
      cy.get('[data-test="satis-karma-baslat"]').click()
      cy.get('[data-test="satis-taslak-kaydet"]').scrollIntoView().click()

      cy.wait('@taslakKaydet').its('request.body').then((govde) => {
        expect(govde.durum).to.eq('TASLAK')
        expect(govde.kalemler).to.have.length(1)
        expect(govde.kalemler[0].stokId).to.eq(11)
        expect(Number(govde.kalemler[0].adet)).to.eq(1)
      })
    })
  })
})
