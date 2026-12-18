// Faz 1 / Is Paketi 4: Iade/degisim (neden + hasarli kalem + onay) ve
// POS hizli musteri / veresiye / sadakat puani. Tum API'ler mock'lanir.
describe('Iade ve POS Sadakat Akislari', () => {
  const cari = {
    id: 5,
    ad: 'Ayşe Yılmaz',
    bakiye: -200,
    krediLimiti: 1000,
    sadakatPuan: 100
  }

  const urunler = [
    {
      id: 1,
      ad: 'Test Ürün',
      stokKodu: 'STK-1',
      barkod: '1234567890',
      fiyat: 100,
      satisFiyati: 100,
      miktar: 50,
      birim: 'Adet',
      kategori: 'Gıda',
      marka: 'Güneş',
      stokGrubu: 'Mamul'
    }
  ]

  const iadeKaydi = (ek = {}) => ({
    id: 1,
    iadeFisNo: 'IAD-000001',
    tarih: '2026-12-18',
    cariHesapAd: 'ABC Ltd',
    cariHesapId: 5,
    tur: 'SATIS',
    tutar: 1500,
    durum: 'TASLAK',
    aciklama: '',
    nedenKodu: 'KUSURLU_URUN',
    nedenAciklama: '',
    yoneticiOnayGerekli: false,
    kalemler: [
      { id: 1, stokId: 10, miktar: 2, birimFiyat: 100, kdvOrani: 20, stokDurumu: 'SATILABILIR' }
    ],
    ...ek
  })

  // ------------------------------------------------------------- IADELER ---
  describe('Iadeler ekrani (/iadeler)', () => {
    const iadeHazirla = (liste = [iadeKaydi()]) => {
      cy.viewport(1440, 900)
      cy.girisYap()
      cy.intercept('GET', '**/api/iadeler', { statusCode: 200, body: liste }).as('iadeListe')
      cy.intercept('GET', '**/api/iadeler/1', { statusCode: 200, body: liste[0] || iadeKaydi() }).as('iadeDetay')
      cy.intercept('GET', '**/api/stoklar*', {
        statusCode: 200,
        body: { content: [{ id: 10, ad: 'Vida M8' }], totalElements: 1, totalPages: 1 }
      }).as('stoklar')
      cy.intercept('GET', '**/api/cari-hesaplar*', {
        statusCode: 200,
        body: { content: [{ id: 5, ad: 'ABC Ltd' }], totalElements: 1, totalPages: 1 }
      }).as('cariler')
      cy.intercept('GET', '**/api/faturalar*', {
        statusCode: 200,
        body: { content: [], totalElements: 0, totalPages: 0 }
      }).as('faturalar')
      cy.intercept('GET', '**/api/kasalar*', { statusCode: 200, body: [] }).as('kasalar')
      cy.intercept('GET', '**/api/bankalar*', { statusCode: 200, body: [] }).as('bankalar')
    }

    it('yeni iade formu neden + hasarli kalem zorunluluklarini uygular ve payload uretir', () => {
      iadeHazirla()
      cy.intercept('POST', '/api/iadeler', (req) => {
        req.reply({ statusCode: 200, body: { id: 2, ...req.body } })
      }).as('iadeOlustur')
      cy.visit('/iadeler')
      cy.wait('@iadeListe')
      cy.contains('button', 'Yeni İade').click()
      cy.get('.p-dialog').should('be.visible')

      // Neden: Diğer (2. select; 1. iade turu)
      cy.get('.p-dialog .p-select').eq(1).click()
      cy.contains('.p-select-overlay .p-select-option', 'Diğer').click()
      cy.get('[data-test="iade-neden-aciklama"]').should('be.visible')

      cy.contains('.p-dialog button', 'Kalem Ekle').click()
      cy.get('.kalem-kart').should('have.length', 1)
      cy.get('.kalem-kart .p-togglebutton').contains('Hasarlı').click()
      cy.get('.kalem-hasar-alan input').should('be.visible')

      // Eksik aciklamalarla kaydedilmez
      cy.contains('.p-dialog button', 'Kaydet').click()
      cy.get('.alan-hata-metin').should('have.length', 2)

      cy.get('[data-test="iade-neden-aciklama"]').type('Müşteri vazgeçti')
      cy.get('.kalem-hasar-alan input').type('Kutu ezik')
      cy.contains('.p-dialog button', 'Kaydet').click()

      cy.wait('@iadeOlustur').then(({ request }) => {
        expect(request.body.nedenKodu).to.eq('DIGER')
        expect(request.body.nedenAciklama).to.eq('Müşteri vazgeçti')
        expect(request.body.kalemler[0].stokDurumu).to.eq('HASARLI')
        expect(request.body.kalemler[0].hasarAciklama).to.eq('Kutu ezik')
      })
    })

    it('yoneticiOnayGerekli ise onay diyalogu acilir, token yalniz durum govdesine gider', () => {
      iadeHazirla([iadeKaydi({ yoneticiOnayGerekli: true, tutar: 1500 })])
      cy.intercept('POST', '/api/pos-kampanyalar/yonetici-onay', {
        statusCode: 200,
        body: { onayToken: 'iade-tok-1', kullaniciId: 1, kullaniciAd: 'Mudur', gecerlilikSaniye: 300 }
      }).as('iadeYoneticiOnay')
      cy.intercept('PUT', '/api/iadeler/1/durum', (req) => {
        req.reply({ statusCode: 200, body: iadeKaydi({ durum: 'TAMAMLANDI', ...req.body }) })
      }).as('iadeDurum')

      cy.visit('/iadeler')
      cy.wait('@iadeListe')
      cy.get('.p-datatable-tbody tr').first().find('button[aria-label="Tamamla"]').click()
      cy.get('.yonetici-onay').should('be.visible')
      cy.get('.yonetici-onay input[type="text"]').type('mudur')
      cy.get('.yonetici-onay input[type="password"]').type('Dogru123')
      cy.get('[data-test="pos-yonetici-onayla"]').click()

      cy.wait('@iadeYoneticiOnay')
      cy.wait('@iadeDurum').then(({ request }) => {
        expect(request.body).to.deep.eq({ durum: 'TAMAMLANDI', yoneticiOnayToken: 'iade-tok-1' })
      })
      cy.window().then((win) => {
        const depo = Object.keys(win.localStorage).map((k) => win.localStorage.getItem(k))
        expect(depo.join(' ')).to.not.contain('iade-tok-1')
        expect(depo.join(' ')).to.not.contain('Dogru123')
      })
    })
  })

  // ------------------------------------------------------------ POS AKISI ---
  describe('POS (/hizli-satis) veresiye ve sadakat puani', () => {
    const ayarlar = {
      yoneticiOnayEsigiTutar: 100,
      yoneticiOnayEsigiYuzde: 20,
      iadeOnayEsigiTutar: 1000
    }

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

    const posHazirla = (faturaYanit) => {
      cy.viewport(1600, 900)
      cy.girisYap()
      cy.posKatalogMockla(urunler)
      cy.intercept('GET', '**/api/pos-kampanyalar/ayarlar', { statusCode: 200, body: ayarlar }).as('posAyarlar')
      cy.intercept('POST', '**/api/pos-kampanyalar/hesapla', (req) => {
        req.reply({ statusCode: 200, body: hesaplaYaniti(req.body || {}) })
      }).as('hesapla')
      cy.intercept('GET', '**/api/cari-hesaplar/5/fiyatlar', { statusCode: 200, body: [] }).as('cariFiyatlar')
      cy.intercept('GET', '**/api/cari-hesaplar/5', { statusCode: 200, body: cari }).as('cariDetay')
      cy.intercept('GET', '**/api/cari-hesaplar/filtreli*', {
        statusCode: 200,
        body: { content: [cari], totalElements: 1, totalPages: 1 }
      }).as('cariAra')
      cy.intercept('GET', '**/api/drivers', { statusCode: 200, body: [] })
      cy.intercept('POST', '/api/faturalar', (req) => {
        req.reply({ statusCode: 200, body: faturaYanit })
      }).as('satisOlustur')
      cy.intercept('POST', '/api/faturalar/*/yazdirma', { statusCode: 200, body: {} })
      cy.visit('/hizli-satis?cariHesapId=5')
      cy.window().then((win) => {
        cy.stub(win, 'print')
        cy.stub(win, 'open').returns({
          document: { write() {}, close() {} },
          focus() {},
          print() {}
        })
      })
      cy.get('.pos-container').should('exist')
      cy.get('.secili-musteri-ad').should('contain', 'Ayşe Yılmaz')
    }

    const urunEkle = () => {
      cy.get('input.komut-kutu-girdi').type('1234567890{enter}')
      cy.get('.sepet-item').should('have.length', 1)
    }

    it('musteri bakiye/puani gorunur; veresiye + puan kullanimi payload i ve ozet satirlari', () => {
      posHazirla({
        id: 77,
        faturaNumarasi: 'FTR-TEST-0002',
        sadakatKullanilanPuan: 30,
        sadakatKazanilanPuan: 7
      })
      cy.get('.musteri-ozet').should('contain', '200,00').and('contain', '100')

      urunEkle()
      cy.get('.ozet-puan-satir').should('contain', '100 puan kullanılabilir')
      cy.get('.ozet-puan-satir input').clear().type('30').blur()
      cy.get('.sticky-tutar strong').should('contain', '70,00')

      cy.get('.yeni-odeme-btn').click()
      cy.get('.p-dialog').should('be.visible')
      cy.contains('.odeme-yontem-btn', 'Veresiye').click()
      cy.get('.odeme-detay .veresiye-not').should('be.visible')
      cy.get('.odeme-footer-kalan').should('not.exist')

      cy.get('[data-test="pos-odeme-tamamla"]').click()
      cy.wait('@satisOlustur').then(({ request }) => {
        expect(request.body.odemeYontemi).to.eq('VERESIYE')
        expect(request.body.odenenTutar).to.eq(0)
        expect(request.body.odemeDurumu).to.eq('ODENMEDI')
        expect(request.body.sadakatKullanPuan).to.eq(30)
        expect(request.body.kasaId).to.eq(null)
        expect(request.body.bankaId).to.eq(null)
        expect(request.body.posTerminaliId).to.eq(null)
        expect(request.body.cariHesapId).to.eq(5)
        expect(request.body).to.not.have.property('kuponKodu')
      })
      cy.get('.satis-ozet').should('be.visible')
      cy.get('.satis-ozet').should('contain', 'Kullanılan Puan')
      cy.get('.satis-ozet').should('contain', 'Kazanılan Puan')
    })

    it('puan kullanan satis cevrimdisi kalirsa kuyruga yazilmaz, sepet korunur', () => {
      posHazirla({ id: 77, faturaNumarasi: 'FTR-TEST-0002' })
      cy.intercept('POST', '/api/faturalar', { forceNetworkError: true }).as('satisAgHatasi')
      urunEkle()
      cy.get('.ozet-puan-satir input').clear().type('30').blur()
      cy.get('.yeni-odeme-btn').click()
      cy.get('[data-test="pos-odeme-tamamla"]').click()
      cy.wait('@satisAgHatasi')
      cy.get('.p-toast-message').should('contain', 'puan kullanan satış kuyruğa alınamaz')
      cy.window().then((win) => {
        expect(win.localStorage.getItem('raspel_offline_satis_kuyrugu')).to.be.null
      })
      cy.get('.sepet-item').should('have.length', 1)
    })
  })
})
