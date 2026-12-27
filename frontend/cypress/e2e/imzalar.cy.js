describe('Dijital Imzalar ve public imza sayfasi', () => {
  const ZARF = {
    id: 10,
    baslik: 'Hizmet Sozlesmesi',
    aciklama: '2026 sozlesmesi',
    belgeId: 5,
    belgeAd: 'sozlesme.pdf',
    belgeArsivNo: 'ARS-5',
    durum: 'TASLAK',
    sonTarih: '2099-12-31T10:00:00',
    katilimciSayisi: 2,
    imzalananSayisi: 0,
    olusturanAd: 'Admin',
    olusturmaTarihi: '2026-12-01T09:00:00',
    tamamlanmaTarihi: null
  }

  const ZARF_GONDERILDI = {
    ...ZARF,
    id: 11,
    baslik: 'Gonderilen Zarf',
    durum: 'GONDERILDI',
    imzalananSayisi: 1
  }

  const DETAY = {
    zarf: { ...ZARF_GONDERILDI },
    belge: {
      id: 5,
      ad: 'sozlesme.pdf',
      arsivNo: 'ARS-5',
      mimeTipi: 'application/pdf',
      boyut: 2048,
      sha256: 'a'.repeat(64)
    },
    katilimcilar: [
      {
        id: 101,
        sira: 1,
        ad: 'Ali Veli',
        eposta: 'ali@ornek.com',
        telefon: '05551112233',
        rol: 'IMZALAYICI',
        durum: 'IMZALADI',
        gonderimTarihi: '2026-12-01T10:00:00',
        imzaZamani: '2026-12-01T11:00:00',
        imzaHash: 'b'.repeat(64),
        imzaLinki: null
      },
      {
        id: 102,
        sira: 2,
        ad: 'Ayse Yilmaz',
        eposta: 'ayse@ornek.com',
        telefon: null,
        rol: 'IMZALAYICI',
        durum: 'GONDERILDI',
        gonderimTarihi: '2026-12-01T11:00:00',
        imzaZamani: null,
        imzaHash: null,
        imzaLinki: '/imza/tok-abc'
      }
    ],
    olaylar: [
      {
        id: 1,
        tur: 'GONDERILDI',
        aciklama: 'Zarf gonderildi',
        katilimciAd: null,
        kullaniciAd: 'Admin',
        olusturmaTarihi: '2026-12-01T10:00:00'
      }
    ]
  }

  const PUBLIC_VERI = {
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

  const mocklariKur = () => {
    cy.intercept('GET', '/api/imzalar/ozet', {
      statusCode: 200,
      body: { taslak: 2, gonderilen: 1, tamamlanan: 3, iptal: 1, reddedilen: 1, toplam: 8 }
    }).as('imzaOzet')
    cy.intercept('GET', '/api/imzalar/zarflar?*', {
      statusCode: 200,
      body: { content: [ZARF, ZARF_GONDERILDI], totalElements: 2, totalPages: 1, number: 0, size: 20 }
    }).as('imzaZarflar')
    cy.intercept('GET', '/api/imzalar/zarflar/11', { statusCode: 200, body: DETAY }).as('imzaZarfDetay')
    cy.intercept('POST', '/api/imzalar/zarflar', (req) => {
      const govde = req.body || {}
      req.reply({
        statusCode: 200,
        body: {
          zarf: { ...ZARF, id: 12, baslik: govde.baslik, aciklama: govde.aciklama, sonTarih: govde.sonTarih },
          belge: DETAY.belge,
          katilimcilar: (govde.katilimcilar || []).map((k, i) => ({ ...k, id: 200 + i, sira: i + 1, durum: 'BEKLIYOR' })),
          olaylar: []
        }
      })
    }).as('zarfOlustur')
    cy.intercept('POST', '/api/imzalar/zarflar/10/gonder', {
      statusCode: 200,
      body: { ...DETAY, zarf: { ...ZARF, durum: 'GONDERILDI' } }
    }).as('zarfGonder')
    cy.intercept('GET', '/api/arsiv/belgeler*', {
      statusCode: 200,
      body: { content: [{ id: 5, dosyaAdi: 'sozlesme.pdf', arsivNo: 'ARS-5' }] }
    }).as('arsivBelgeler')

    cy.intercept('GET', '/api/imzalar/public/tok-abc', { statusCode: 200, body: PUBLIC_VERI }).as('publicZarf')
    cy.intercept('GET', '/api/imzalar/public/tok-abc/belge', {
      statusCode: 200,
      body: 'PDF-ICERIK',
      headers: { 'content-type': 'application/pdf' }
    }).as('publicBelge')
    cy.intercept('POST', '/api/imzalar/public/tok-abc/imzala', (req) => {
      const govde = req.body || {}
      req.reply({
        statusCode: 200,
        body: {
          ...PUBLIC_VERI,
          katilimci: {
            ...PUBLIC_VERI.katilimci,
            durum: 'IMZALADI',
            imzaZamani: '2026-12-28T12:00:00',
            imzaHash: 'c'.repeat(64)
          },
          imzalanabilir: false,
          tamamlandi: true,
          imzaGorseliAlindi: typeof govde.imzaGorseli === 'string'
        }
      })
    }).as('publicImzala')
  }

  beforeEach(() => {
    cy.girisYap()
    mocklariKur()
  })

  it('zarflari listeler, yeni zarf olusturur ve gonderir', () => {
    cy.visit('/imzalar')
    cy.wait('@imzaOzet')
    cy.wait('@imzaZarflar')
    cy.get('[data-test="imza-kpi"]').should('be.visible')
    cy.get('[data-test="imza-satir-10"]').should('contain', 'Hizmet Sozlesmesi').and('contain', 'sozlesme.pdf')

    cy.get('[data-test="imza-yeni"]').click()
    cy.wait('@arsivBelgeler')
    cy.get('[data-test="zarf-form"]').should('be.visible')
    // Dialog acilis animasyonu bitmeden tiklama arka plana gidebilir.
    cy.wait(400)
    cy.get('[data-test="zarf-baslik"]').type('Hizmet Sozlesmesi 2026')
    cy.get('[data-test="zarf-belge-sec"]').click()
    cy.get('.p-select-option', { timeout: 10000 }).contains('sozlesme.pdf').click()
    cy.get('[data-test="zarf-katilimci-ad-0"]').type('Ali Veli')
    cy.get('[data-test="zarf-katilimci-eposta-0"]').type('ali@ornek.com')
    cy.get('[data-test="zarf-kaydet"]').click()
    cy.wait('@zarfOlustur').then(({ request }) => {
      expect(request.body).to.deep.include({ baslik: 'Hizmet Sozlesmesi 2026', belgeId: 5 })
      expect(request.body.katilimcilar[0]).to.deep.include({ ad: 'Ali Veli', eposta: 'ali@ornek.com' })
    })
    cy.get('[data-test="zarf-form"]').should('not.exist')
    cy.get('[data-test="imza-satir-10"]').should('be.visible')

    cy.get('[data-test="imza-gonder-10"]').click()
    cy.get('[data-test="onay-dialog"]').should('be.visible')
    cy.get('[data-test="onay-onayla"]').click()
    cy.wait('@zarfGonder')
    cy.get('[data-test="onay-dialog"]').should('not.exist')
  })

  it('detayi acar, olaylari ve imza linkini kopyalar', () => {
    cy.visit('/imzalar', {
      onBeforeLoad(win) {
        win.__kopyalananLink = ''
        Object.defineProperty(win.navigator, 'clipboard', {
          value: {
            writeText: (deger) => {
              win.__kopyalananLink = deger
              return Promise.resolve()
            }
          },
          configurable: true
        })
      }
    })
    cy.wait('@imzaZarflar')
    cy.get('[data-test="imza-detay-11"]').click()
    cy.wait('@imzaZarfDetay')
    cy.get('[data-test="imza-katilimcilar"]').should('contain', 'Ali Veli').and('contain', 'Ayse Yilmaz')
    cy.get('[data-test="imza-katilimcilar"]').should('contain', 'İmzaladı').and('contain', 'Gönderildi')
    cy.get('[data-test="imza-olaylar"]').should('contain', 'Zarf gonderildi')
    cy.get('[data-test="imza-link-kopyala-101"]').should('not.exist')
    cy.get('[data-test="imza-link-kopyala-102"]').click()
    cy.location('origin').then((origin) => {
      cy.window().its('__kopyalananLink').should('eq', `${origin}/imza/tok-abc`)
    })
    cy.contains('İmza linki kopyalandı').should('be.visible')
  })

  it('public imza sayfasi belgeyi gosterir ve imzayi kaydeder', () => {
    cy.visit('/imza/tok-abc')
    cy.wait('@publicZarf')
    cy.get('[data-test="imza-onay-sayfa"]').should('contain', 'Hizmet Sozlesmesi')
    cy.get('[data-test="imza-katilimci"]').should('contain', 'Ali Veli')
    cy.get('[data-test="imza-belge"]').should('contain', 'sozlesme.pdf').and('contain', 'ARS-5')

    cy.get('[data-test="imza-belge-goruntule"]').click()
    cy.wait('@publicBelge')
    cy.get('iframe.io-cerceve').should('have.attr', 'src').and('include', 'blob:')

    cy.get('[data-test="imza-tuval"]').trigger('pointerdown', { clientX: 40, clientY: 60, pointerId: 1 })
    cy.get('[data-test="imza-tuval"]').trigger('pointermove', { clientX: 140, clientY: 90, pointerId: 1 })
    cy.get('[data-test="imza-tuval"]').trigger('pointerup', { clientX: 140, clientY: 90, pointerId: 1 })
    cy.get('[data-test="imza-kvkk"]').check()
    cy.get('[data-test="imza-imzala"]').click()
    cy.wait('@publicImzala')
      .its('request.body')
      .then((govde) => {
        expect(govde.kvkkOnay).to.eq(true)
        expect(govde.imzaGorseli).to.match(/^data:image\/png;base64,/)
      })
    cy.get('[data-test="imza-basarili"]').should('contain', 'Belge imzalandı')
    cy.get('[data-test="imza-tamamlandi"]').should('contain', 'Tüm imzalar tamamlandı')
  })
})
