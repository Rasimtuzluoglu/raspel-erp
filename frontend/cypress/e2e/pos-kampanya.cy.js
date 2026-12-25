import { POS_DB_SURUM } from '../../src/composables/posDeposu.js'
// Faz 1 / Is Paketi 3: POS kampanya ve indirim motoru (yonetim + POS entegrasyonu).
// Tum API'ler mock'lanir (backend gerekmez).
describe('POS Kampanya ve Indirim Motoru', () => {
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

  const kampanyaListesi = [
    {
      id: 1,
      ad: 'Sepette %10',
      aciklama: 'Kupon ile',
      tur: 'YUZDE',
      kapsamTuru: 'TUM_SEPET',
      hedefDeger: null,
      hedefAd: null,
      deger: 10,
      alAdet: null,
      odeAdet: null,
      minTutar: null,
      minAdet: null,
      maksimumIndirim: null,
      kuponKodu: 'KUPON10',
      oncelik: 100,
      birlesebilir: true,
      gecerliBaslangic: '2026-01-01',
      gecerliBitis: '2026-12-31',
      aktif: true
    }
  ]

  const cekListesi = [
    {
      id: 5,
      kod: 'CEK5',
      tutar: 100,
      kalanTutar: 60,
      gecerliBaslangic: null,
      gecerliBitis: null,
      aktif: true,
      aciklama: 'Hediye'
    }
  ]

  const ayarlar = { yoneticiOnayEsigiTutar: 100, yoneticiOnayEsigiYuzde: 20, iadeOnayEsigiTutar: 1000 }

  // ---------------------------------------------------------------- YONETIM ---
  describe('Yonetici ekrani (/pos-kampanyalar)', () => {
    beforeEach(() => {
      cy.viewport(1440, 900)
      cy.girisYap()
      cy.intercept('GET', '/api/pos-kampanyalar', { statusCode: 200, body: kampanyaListesi }).as('kampanyaListe')
      cy.intercept('GET', '/api/pos-kampanyalar/hediye-cekleri', { statusCode: 200, body: cekListesi }).as('hediyeListe')
      cy.intercept('GET', '/api/pos-kampanyalar/ayarlar', { statusCode: 200, body: ayarlar }).as('ayarGet')
      cy.intercept('GET', '**/api/stoklar*', {
        statusCode: 200,
        body: { content: urunler, totalElements: urunler.length, totalPages: 1 }
      }).as('stoklar')
    })

    it('kampanya listesini gosterir ve kuponlu kampanya olusturur', () => {
      cy.intercept('POST', '/api/pos-kampanyalar', (req) => {
        req.reply({ statusCode: 201, body: { id: 99, ...req.body } })
      }).as('kampanyaOlustur')

      cy.visit('/pos-kampanyalar')
      cy.wait('@kampanyaListe')
      cy.contains('.page-header-heading', 'POS Kampanyaları').should('be.visible')
      cy.get('[data-test="pos-kampanya-tablosu"]').should('contain', 'Sepette %10')
      cy.get('[data-test="pos-kampanya-tablosu"]').should('contain', 'KUPON10')

      cy.get('[data-test="pos-yeni-kampanya"]').click()
      cy.get('.p-dialog').should('be.visible')
      // PrimeVue Dialog giris animasyonu bitince kapatma dugmesine odaklanir;
      // odaklanma tamamlanmadan yazmaya baslarsak odak ortada calinir.
      cy.get('.p-dialog-close-button').should('be.focused')
      cy.get('[data-test="kampanya-ad"]').type('Kupon Kampanya')
      cy.get('[data-test="kampanya-deger"] input').clear().type('10')
      cy.get('[data-test="kampanya-kupon"]').type('yeni10')
      cy.get('[data-test="pos-kampanya-kaydet"]').click()

      cy.wait('@kampanyaOlustur').then(({ request }) => {
        expect(request.body.ad).to.eq('Kupon Kampanya')
        expect(request.body.tur).to.eq('YUZDE')
        expect(request.body.kapsamTuru).to.eq('TUM_SEPET')
        expect(request.body.deger).to.eq(10)
        expect(request.body.kuponKodu).to.eq('YENI10')
        expect(request.body).to.not.have.property('hedefAd')
      })
      cy.get('body').should(($b) => { expect($b.find('.p-dialog:visible').length).to.eq(0) })
    })

    it('hediye cekleri sekmesi kullanilan/kalan tutari gosterir, duzenleme tutar gondermez', () => {
      cy.intercept('PUT', '/api/pos-kampanyalar/hediye-cekleri/5', (req) => {
        req.reply({ statusCode: 200, body: { ...cekListesi[0], ...req.body } })
      }).as('hediyeGuncelle')

      cy.visit('/pos-kampanyalar')
      cy.wait('@kampanyaListe')
      cy.contains('.sekme-satiri button', 'Hediye Çekleri').click()
      cy.wait('@hediyeListe')
      cy.get('[data-test="pos-hediye-ceki-tablosu"]').should('contain', 'CEK5')
      cy.get('[data-test="pos-hediye-ceki-tablosu"]').should('contain', '40,00')
      cy.get('[data-test="pos-hediye-ceki-tablosu"]').should('contain', '60,00')

      cy.contains('[data-test="pos-hediye-ceki-tablosu"] tr', 'CEK5').find('button').click()
      cy.get('.p-dialog').should('be.visible')
      cy.get('[data-test="hediye-tutar"]').should('not.exist')
      cy.get('.p-dialog').contains('button', 'Kaydet').click()

      cy.wait('@hediyeGuncelle').then(({ request }) => {
        expect(request.body).to.not.have.property('tutar')
        expect(request.body).to.not.have.property('kod')
        expect(request.body).to.have.property('aktif')
      })
    })

    it('ayarlar sekmesinden yonetici onay esikleri kaydedilir', () => {
      cy.intercept('PUT', '/api/pos-kampanyalar/ayarlar', (req) => {
        req.reply({ statusCode: 200, body: req.body })
      }).as('ayarKaydet')

      cy.visit('/pos-kampanyalar')
      cy.wait('@kampanyaListe')
      cy.contains('.sekme-satiri button', 'Ayarlar').click()
      cy.get('[data-test="ayar-tutar"] input').clear().type('250')
      cy.get('[data-test="ayar-yuzde"] input').clear().type('15')
      cy.get('[data-test="ayar-iade-esik"] input').clear().type('750')
      cy.get('[data-test="pos-ayarlar-kaydet"]').click()

      cy.wait('@ayarKaydet').then(({ request }) => {
        expect(request.body).to.deep.eq({
          yoneticiOnayEsigiTutar: 250,
          yoneticiOnayEsigiYuzde: 15,
          iadeOnayEsigiTutar: 750
        })
      })
    })
  })

  // --------------------------------------------------------------- POS AKISI ---
  describe('POS satis ekrani (/hizli-satis)', () => {
    const hesaplaYaniti = (body) => {
      const kalemler = body.kalemler || []
      const araToplam = kalemler.reduce(
        (s, k) => s + Number(k.adet || 0) * Number(k.birimFiyat || 0),
        0
      )
      const kupon = String(body.kuponKodu || '').toUpperCase()
      const hediye = String(body.hediyeCekiKodu || '').toUpperCase()
      const manuelGiris = Number(body.manuelIndirim || 0)

      let kampanyaIndirimi = 0
      const kampanyalar = []
      let kuponSonuc = null
      if (kupon === 'KUPON10') {
        kampanyaIndirimi = Math.round(araToplam * 10) / 100
        kampanyalar.push({
          id: 1,
          ad: 'Sepette %10',
          tur: 'YUZDE',
          kapsamTuru: 'TUM_SEPET',
          kuponKodu: 'KUPON10',
          indirimTutari: kampanyaIndirimi,
          aciklama: null
        })
        kuponSonuc = { kod: 'KUPON10', gecerli: true, uygulandi: true, mesaj: null, kampanyaId: 1 }
      } else if (kupon) {
        kuponSonuc = {
          kod: kupon,
          gecerli: false,
          uygulandi: false,
          mesaj: 'Geçersiz kupon',
          kampanyaId: null
        }
      }

      const manuelIndirim = Math.min(manuelGiris, Math.max(0, araToplam - kampanyaIndirimi))
      let hediyeCeki = null
      let hediyeTutari = 0
      if (hediye === 'CEK5') {
        const kalan = Math.max(0, araToplam - kampanyaIndirimi - manuelIndirim)
        hediyeTutari = Math.min(5, kalan)
        hediyeCeki = {
          kod: 'CEK5',
          gecerli: true,
          kullanilacakTutar: hediyeTutari,
          kalanBakiye: 55,
          mesaj: null
        }
      } else if (hediye) {
        hediyeCeki = {
          kod: hediye,
          gecerli: false,
          kullanilacakTutar: 0,
          kalanBakiye: null,
          mesaj: 'Geçersiz hediye çeki'
        }
      }

      const genelToplam = Math.max(0, araToplam - kampanyaIndirimi - manuelIndirim - hediyeTutari)
      const oran =
        araToplam > 0 ? Math.round((manuelIndirim * 10000) / araToplam) / 100 : 0
      const yoneticiOnayiGerekli =
        manuelIndirim > 0 && (manuelIndirim >= 100 || oran >= 20)

      return {
        araToplam,
        kampanyaIndirimi,
        manuelIndirim,
        hediyeCekiTutari: hediyeTutari,
        genelToplam,
        kampanyalar,
        kupon: kuponSonuc,
        hediyeCeki,
        satirIndirimleri: [],
        yoneticiOnayiGerekli,
        yoneticiOnayEsigiTutar: 100,
        yoneticiOnayEsigiYuzde: 20,
        manuelIndirimOrani: oran
      }
    }

    const posHazirla = () => {
      cy.viewport(1600, 900)
      cy.girisYap()
      cy.posKatalogMockla(urunler)
      cy.intercept('GET', '**/api/pos-kampanyalar/ayarlar', { statusCode: 200, body: ayarlar }).as(
        'posAyarlar'
      )
      cy.intercept('POST', '**/api/pos-kampanyalar/hesapla', (req) => {
        req.reply({ statusCode: 200, body: hesaplaYaniti(req.body || {}) })
      }).as('hesapla')
      cy.intercept('POST', '**/api/pos-kampanyalar/yonetici-onay', (req) => {
        if (req.body && req.body.sifre === 'Dogru123') {
          req.reply({
            statusCode: 200,
            body: {
              onayToken: 'onay-token-1',
              kullaniciId: 1,
              kullaniciAd: 'Mudur',
              gecerlilikSaniye: 300
            }
          })
        } else {
          req.reply({
            statusCode: 400,
            body: { message: 'Yönetici kullanıcı adı veya şifre hatalı' }
          })
        }
      }).as('yoneticiOnay')
      cy.intercept('GET', '**/api/drivers', { statusCode: 200, body: [] })
      cy.intercept('POST', '/api/faturalar', {
        statusCode: 200,
        body: { id: 99, faturaNumarasi: 'FTR-TEST-0001' }
      }).as('satisOlustur')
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

    const urunEkle = () => {
      cy.get('input.komut-kutu-girdi').type('1234567890{enter}')
      cy.get('.sepet-item').should('have.length', 1)
    }

    beforeEach(() => {
      posHazirla()
    })

    it('kupon girilince onizleme satirlari gorunur ve fatura kampanya alanlarini tasir', () => {
      urunEkle()
      cy.get('.kampanya-girdi').eq(0).type('KUPON10')
      cy.get('.kampanya-uygula-btn').eq(0).click()
      cy.wait('@hesapla')
      cy.get('.kampanya-satir').should('contain', 'Sepette %10')
      cy.get('.ozet-kampanya-satir').should('contain', '10,00')
      cy.get('.kampanya-durum').should('contain', 'Kupon uygulandı')

      cy.get('.yeni-odeme-btn').click()
      cy.get('.p-dialog').should('be.visible')
      cy.contains('.p-dialog button', 'Satışı Tamamla').click()
      cy.wait('@satisOlustur').then(({ request }) => {
        expect(request.body.kampanyaUygula).to.eq(true)
        expect(request.body.kuponKodu).to.eq('KUPON10')
        expect(request.body.indirim).to.eq(0)
        expect(request.body).to.not.have.property('yoneticiOnayToken')
        expect(request.body).to.not.have.property('hediyeCekiKodu')
      })
      cy.get('body').should(($b) => { expect($b.find('.p-dialog:visible').length).to.eq(0) })
    })

    it('hediye ceki kodu onizlemesi ve satis payloadi', () => {
      urunEkle()
      cy.get('.kampanya-girdi').eq(1).type('CEK5')
      cy.get('.kampanya-uygula-btn').eq(1).click()
      cy.wait('@hesapla')
      cy.get('.ozet-hediye-satir').should('contain', 'CEK5')
      cy.get('.ozet-hediye-satir').should('contain', '5,00')
      cy.get('.kampanya-durum').should('contain', 'Kullanılacak')

      cy.get('.yeni-odeme-btn').click()
      cy.contains('.p-dialog button', 'Satışı Tamamla').click()
      cy.wait('@satisOlustur').then(({ request }) => {
        expect(request.body.kampanyaUygula).to.eq(true)
        expect(request.body.hediyeCekiKodu).to.eq('CEK5')
        expect(request.body).to.not.have.property('kuponKodu')
      })
    })

    it('yonetici onayi: yanlis sifre hata verir, dogru sifre token alir ve satis tamamlanir', () => {
      urunEkle()
      // 2 adet x 100 = 200; 150 TL manuel indirim esigi asar.
      cy.get('input.komut-kutu-girdi').type('1234567890{enter}')
      cy.get('.sepet-item .sepet-tutar').should('contain', '200,00')
      cy.get('.indirim-input input').clear().type('150')
      cy.wait('@hesapla')

      cy.get('.yeni-odeme-btn').click()
      cy.get('.yonetici-onay').should('be.visible')
      cy.get('.yonetici-onay input[type="text"]').type('mudur')
      cy.get('.yonetici-onay input[type="password"]').type('yanlis')
      cy.get('[data-test="pos-yonetici-onayla"]').click()
      cy.wait('@yoneticiOnay')
      cy.get('.yonetici-hata').should('be.visible')
      // Sifre alani sunucu hatasindan sonra bos gelir.
      cy.get('.yonetici-onay input[type="password"]').should('have.value', '')

      cy.get('.yonetici-onay input[type="password"]').type('Dogru123')
      cy.get('[data-test="pos-yonetici-onayla"]').click()
      cy.wait('@yoneticiOnay')
      cy.get('.yonetici-onay').should('not.be.visible')
      cy.get('.p-dialog').should('be.visible')

      cy.contains('.p-dialog button', 'Satışı Tamamla').click()
      cy.wait('@satisOlustur').then(({ request }) => {
        expect(request.body.kampanyaUygula).to.eq(true)
        expect(request.body.yoneticiOnayToken).to.eq('onay-token-1')
        expect(request.body.indirim).to.eq(150)
        expect(request.body).to.not.have.property('sifre')
        expect(request.body).to.not.have.property('kullaniciAdi')
      })
      cy.window().then((win) => {
        const depo = Object.keys(win.localStorage).map((k) => win.localStorage.getItem(k))
        expect(depo.join(' ')).to.not.contain('onay-token-1')
        expect(depo.join(' ')).to.not.contain('Dogru123')
      })
    })

    it('kuponlu satis ag hatasinda kuyruga yazilmaz, sepet korunur', () => {
      cy.intercept('POST', '/api/faturalar', { forceNetworkError: true }).as('satisAgHatasi')
      urunEkle()
      cy.get('.kampanya-girdi').eq(0).type('KUPON10')
      cy.get('.kampanya-uygula-btn').eq(0).click()
      cy.wait('@hesapla')
      cy.get('.yeni-odeme-btn').click()
      cy.contains('.p-dialog button', 'Satışı Tamamla').click()
      cy.wait('@satisAgHatasi')
      cy.get('.p-toast-message').should('contain', 'Çevrimdışıyken kuponlu satış kuyruğa alınamaz')
      cy.window().then((win) => {
        expect(win.localStorage.getItem('raspel_offline_satis_kuyrugu')).to.be.null
      })
      cy.get('.sepet-item').should('have.length', 1)
    })

    it('kampanyasiz cevrimdisi satis normal sekilde kuyruga alinir (token yok)', () => {
      cy.intercept('POST', '/api/faturalar', { forceNetworkError: true }).as('satisAgHatasi')
      urunEkle()
      cy.get('.yeni-odeme-btn').click()
      cy.contains('.p-dialog button', 'Satışı Tamamla').click()
      cy.wait('@satisAgHatasi')
      cy.get('.p-toast-message').should('contain', 'Çevrimdışı satış kuyruğa alındı')
      cy.window().then((win) => new Promise((resolve, reject) => {
        const istek = win.indexedDB.open('raspel-pos', POS_DB_SURUM)
        istek.onupgradeneeded = () => {
          const db = istek.result
          if (!db.objectStoreNames.contains('satis_kuyrugu')) db.createObjectStore('satis_kuyrugu', { keyPath: 'id' })
          if (!db.objectStoreNames.contains('katalog')) db.createObjectStore('katalog', { keyPath: 'anahtar' })
        }
        istek.onsuccess = () => {
          const db = istek.result
          if (!db.objectStoreNames.contains('satis_kuyrugu')) return resolve([])
          const req = db.transaction('satis_kuyrugu', 'readonly').objectStore('satis_kuyrugu').getAll()
          req.onsuccess = () => resolve(req.result || [])
          req.onerror = () => reject(req.error)
        }
        istek.onerror = () => reject(istek.error)
      })).then((kuyruk) => {
        expect(kuyruk).to.have.length(1)
        expect(kuyruk[0].satis).to.not.have.property('yoneticiOnayToken')
        expect(kuyruk[0].satis).to.not.have.property('kuponKodu')
        expect(kuyruk[0].satis).to.not.have.property('hediyeCekiKodu')
        expect(kuyruk[0].sirketId).to.eq(1)
        cy.window().then((win) => {
          expect(win.localStorage.getItem('raspel_offline_satis_kuyrugu')).to.be.null
        })
      })
    })

    it('390px mobilde kampanya girdileri tasmaz ve dokunma hedefi 44px', () => {
      cy.viewport(390, 844)
      cy.reload()
      cy.get('.pos-container').should('exist')
      urunEkle()
      // Mobilde sepet cekmecesini ac.
      cy.get('.sepet-fab').click()
      cy.get('.kampanya-bolumu').should('be.visible')
      cy.get('.kampanya-bolumu').then(($el) => {
        expect($el[0].scrollWidth).to.be.at.most($el[0].clientWidth + 1)
      })
      cy.get('.kampanya-girdi').then(($girdiler) => {
        for (const el of $girdiler) {
          expect(el.getBoundingClientRect().height).to.be.at.least(44)
        }
      })
    })
  })
})
