describe('Yardim Masasi ve Bilgi Bankasi', () => {
  const TALEP = {
    id: 5,
    talepNo: 'DST-1005',
    konu: 'Fatura yazdirma sorunu',
    durum: 'ACIK',
    oncelik: 'YUKSEK',
    kategori: 'Fatura',
    kanal: 'WEB',
    kisiAd: 'Ayse Yilmaz',
    kisiEposta: 'ayse@ornek.com',
    kisiTelefon: '05551112233',
    atananKullaniciId: 2,
    atananAd: 'Mehmet Kaya',
    etiketler: ['fatura', 'acil'],
    sonMesajTarihi: '2026-12-01T10:00:00',
    olusturmaTarihi: '2026-12-01T09:00:00',
    ilkYanitGecikti: true,
    cozumGecikti: false
  }

  const DETAY = {
    talep: {
      ...TALEP,
      aciklama: 'Fatura PDF acilmiyor.',
      portalToken: 'tok-abc',
      ilkYanitHedef: '2026-12-01T12:00:00',
      cozumHedef: '2026-12-02T12:00:00'
    },
    mesajlar: [
      {
        id: 1,
        yon: 'MUSTERI',
        icerik: 'Merhaba, faturami indiremiyorum.',
        kullaniciId: null,
        gonderenAd: 'Ayse Yilmaz',
        olusturmaTarihi: '2026-12-01T09:05:00'
      },
      {
        id: 2,
        yon: 'IC_NOT',
        icerik: 'Log kaydini kontrol et.',
        kullaniciId: 2,
        gonderenAd: 'Mehmet Kaya',
        olusturmaTarihi: '2026-12-01T09:10:00'
      }
    ]
  }

  const MAKALE = {
    id: 11,
    baslik: 'Iade Sureci',
    ozet: 'Iade adimlari',
    icerik: '# Iade\n\n**Onemli** adim',
    kategori: 'Satis',
    etiketler: ['iade'],
    durum: 'YAYINDA',
    gorunurluk: 'SIRKET',
    olusturanAd: 'Ayse',
    guncelleyenAd: 'Mehmet',
    olusturmaTarihi: '2026-11-01T09:00:00',
    guncellemeTarihi: '2026-12-01T09:00:00',
    yayinTarihi: '2026-11-02T09:00:00',
    goruntulenme: 13,
    revizyonlar: [
      {
        id: 1,
        surumNo: 2,
        baslik: 'Iade Sureci',
        degisiklikNotu: 'Ornek eklendi',
        olusturanAd: 'Mehmet',
        olusturmaTarihi: '2026-12-01T09:00:00'
      }
    ]
  }

  beforeEach(() => {
    cy.intercept('GET', '/api/**', { statusCode: 200, body: [] }).as('catchAll')
    cy.intercept('POST', '/api/kullanicilar/giris', {
      statusCode: 200,
      body: {
        id: 1,
        username: 'admin',
        displayName: 'Admin',
        role: 'ADMIN',
        token: 'test-token',
        twoFactorGerekli: false,
        sirketler: [{ id: 1, ad: 'Test Şirketi' }],
        sirketId: 1,
        sirketAdi: 'Test Şirketi'
      }
    }).as('login')
    cy.intercept('POST', '/api/kullanicilar/giris-sirket', {
      statusCode: 200,
      body: {
        id: 1,
        username: 'admin',
        displayName: 'Admin',
        role: 'ADMIN',
        token: 'test-token',
        sirketId: 1,
        sirketAdi: 'Test Şirketi',
        companyName: 'Test Şirketi'
      }
    }).as('girisSirket')
    cy.intercept('GET', '/api/kullanicilar/ben', {
      statusCode: 200,
      body: { id: 1, username: 'admin', displayName: 'Admin', role: 'ADMIN', sirketId: 1, companyName: 'Test Şirketi' }
    }).as('ben')
    cy.intercept('GET', '/api/yetkiler/roller', ['ADMIN']).as('roller')
    cy.intercept('GET', '/api/yetkiler/moduller', ['CARI', 'FATURA', 'STOK']).as('moduller')
    cy.intercept('GET', '/api/yetkiler', []).as('yetkiler')
    cy.intercept('GET', '/api/doviz', []).as('doviz')
    cy.intercept('GET', '/api/sirketler/aktif', []).as('sirketler')
    cy.intercept('GET', '/api/dashboard', {
      statusCode: 200,
      body: { toplamCariSayisi: 0, toplamBakiye: 0, toplamFatura: 0, toplamStok: 0, sonHareketler: [], enCokSatanlar: [] }
    }).as('dashboard')

    cy.intercept('GET', '/api/destek/ozet', {
      statusCode: 200,
      body: { acik: 4, yeni: 1, beklemede: 2, cozuldu: 10, kapali: 3, gecikmis: 2, banaAtanan: 1, toplam: 20 }
    }).as('destekOzet')
    cy.intercept('GET', '/api/destek/kullanicilar', {
      statusCode: 200,
      body: [{ id: 2, ad: 'Mehmet Kaya' }]
    }).as('destekKullanicilar')
    cy.intercept('GET', '/api/destek/hazir-yanitlar', {
      statusCode: 200,
      body: [{ id: 1, baslik: 'Gecikme bilgisi', icerik: 'Talebinizi inceliyoruz.', kategori: 'Genel' }]
    }).as('destekHazir')
    cy.intercept('GET', '/api/destek/sla', { statusCode: 200, body: [] }).as('destekSla')
    cy.intercept('GET', '/api/destek/talepler?*', {
      statusCode: 200,
      body: { content: [TALEP], totalElements: 1, totalPages: 1, number: 0, size: 20 }
    }).as('destekTalepler')
    cy.intercept('GET', '/api/destek/talepler/5', { statusCode: 200, body: DETAY }).as('destekTalep')
    cy.intercept('PATCH', '/api/destek/talepler/5', (req) => {
      const govde = req.body || {}
      req.reply({
        statusCode: 200,
        body: {
          talep: { ...DETAY.talep, ...govde },
          mesajlar: DETAY.mesajlar
        }
      })
    }).as('destekGuncelle')
    cy.intercept('POST', '/api/destek/talepler/5/mesaj', (req) => {
      const govde = req.body || {}
      req.reply({
        statusCode: 200,
        body: {
          talep: DETAY.talep,
          mesajlar: [
            ...DETAY.mesajlar,
            {
              id: 3,
              yon: govde.yon || 'AJAN',
              icerik: govde.icerik,
              kullaniciId: 1,
              gonderenAd: 'Admin',
              olusturmaTarihi: '2026-12-01T09:20:00'
            }
          ]
        }
      })
    }).as('destekMesaj')

    cy.intercept('GET', '/api/destek/public/talep/tok-abc', {
      statusCode: 200,
      body: {
        talep: {
          talepNo: 'DST-1005',
          konu: 'Fatura yazdirma sorunu',
          durum: 'ACIK',
          oncelik: 'YUKSEK',
          olusturmaTarihi: '2026-12-01T09:00:00',
          sonMesajTarihi: '2026-12-01T10:00:00'
        },
        mesajlar: [
          { id: 1, yon: 'AJAN', icerik: 'Talebinizi inceliyoruz.', olusturmaTarihi: '2026-12-01T09:30:00' }
        ]
      }
    }).as('destekPortal')

    cy.intercept('GET', '/api/canli-destek/ayar', {
      statusCode: 200,
      body: { id: 1, widgetAnahtari: 'wid-123', aktif: true, karsilamaMesaji: 'Merhaba' }
    }).as('canliAyar')
    cy.intercept('GET', '/api/canli-destek/oturumlar*', {
      statusCode: 200,
      body: { content: [], totalElements: 0, totalPages: 0, number: 0, size: 20 }
    }).as('canliOturumlar')

    cy.intercept('GET', '/api/bilgi/makaleler?*', {
      statusCode: 200,
      body: { content: [MAKALE], totalElements: 1, totalPages: 1, number: 0, size: 20 }
    }).as('bilgiMakaleler')
    cy.intercept('GET', '/api/bilgi/makaleler/11', { statusCode: 200, body: MAKALE }).as('bilgiMakale')
    cy.intercept('POST', '/api/bilgi/makaleler', (req) => {
      const govde = req.body || {}
      req.reply({
        statusCode: 200,
        body: {
          ...MAKALE,
          id: 21,
          baslik: govde.baslik,
          ozet: govde.ozet,
          icerik: govde.icerik,
          kategori: govde.kategori,
          etiketler: govde.etiketler || [],
          durum: govde.durum,
          gorunurluk: govde.gorunurluk,
          revizyonlar: []
        }
      })
    }).as('bilgiOlustur')
    cy.intercept('DELETE', '/api/bilgi/makaleler/11', { statusCode: 204, body: '' }).as('bilgiSil')

    cy.visit('/giris', {
      onBeforeLoad(win) {
        win.localStorage.setItem('raspel_gorulen_surum', '1.1.0')
        win.localStorage.setItem('raspel_erp_onboarding_atlandi', '1')
        win.localStorage.setItem('raspel_gosterilen_ipuclari', '[]')
      }
    })
    cy.get('[data-test="giris-username"]', { timeout: 15000 }).type('admin')
    cy.get('[data-test="giris-password"]').type('Admin123!')
    cy.get('[data-test="giris-buton"]').click()
    cy.wait('@login')
    cy.wait('@girisSirket')
    cy.url().should('not.include', '/giris')
  })

  it('Yardim Masasi talepleri listeler, detay acar ve yanit gonderir', () => {
    cy.visit('/destek')
    cy.wait('@destekOzet')
    cy.wait('@destekTalepler')
    cy.get('[data-test="destek-kpi"]').should('be.visible')
    cy.get('[data-test="talep-satir-5"]').should('contain', 'DST-1005').click()
    cy.wait('@destekTalep')
    cy.get('[data-test="talep-mesajlari"]').should('contain', 'Merhaba, faturami indiremiyorum.')
    cy.get('[data-test="talep-mesajlari"]').should('contain', 'Log kaydini kontrol et.')

    cy.get('[data-test="detay-yanit"]').type('Merhaba, hemen bakiyorum.')
    cy.get('[data-test="detay-yanit-gonder"]').click()
    cy.wait('@destekMesaj').its('request.body').should('deep.include', { icerik: 'Merhaba, hemen bakiyorum.', yon: 'AJAN' })
    cy.get('[data-test="talep-mesajlari"]').should('contain', 'Merhaba, hemen bakiyorum.')

    cy.get('[data-test="talep-cozuldu"]').click()
    cy.wait('@destekGuncelle').its('request.body').should('deep.include', { durum: 'COZULDU' })
  })

  it('Yardim Masasi canli destek sekmesi widget ayarini gosterir', () => {
    cy.visit('/destek')
    cy.wait('@destekOzet')
    cy.get('[data-test="destek-tab-canli"]').click()
    cy.wait('@canliAyar')
    cy.get('[data-test="widget-anahtar"]').should('contain', 'wid-123')
    cy.get('[data-test="widget-embed"]').should('contain', '/canli-destek-widget.js')
    cy.get('[data-test="widget-embed"]').should('contain', 'data-key="wid-123"')
  })

  it('Bilgi Bankasi makale olusturur ve okur', () => {
    cy.visit('/bilgi-bankasi')
    cy.wait('@bilgiMakaleler')
    cy.get('[data-test="bilgi-makale-11"]').should('contain', 'Iade Sureci')

    cy.get('[data-test="bilgi-yeni"]').click()
    cy.get('[data-test="bilgi-form-baslik"]').type('Yeni surec')
    cy.get('[data-test="bilgi-form-kategori"]').type('Operasyon')
    cy.get('[data-test="bilgi-form-icerik"]').type('## Baslik\n\n- madde')
    cy.get('[data-test="bilgi-sekme-onizleme"]').click()
    cy.get('[data-test="bilgi-onizleme"]').should('contain', 'Baslik')
    cy.get('[data-test="bilgi-form-kaydet"]').click()
    cy.wait('@bilgiOlustur').its('request.body').should('deep.include', {
      baslik: 'Yeni surec',
      kategori: 'Operasyon',
      durum: 'TASLAK',
      gorunurluk: 'SIRKET'
    })
    cy.get('[data-test="bilgi-oku-baslik"]').should('contain', 'Yeni surec')
  })
})
