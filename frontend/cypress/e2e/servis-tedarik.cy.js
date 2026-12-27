describe('Teknik Servis ve Tedarik Merkezi', () => {
  const SERVIS_OZET = {
    acik: 3,
    planlanan: 2,
    yolda: 1,
    sahada: 1,
    tamamlanan: 5,
    gecikmis: 1,
    bugun: 2,
    toplam: 10
  }
  const IS_EMRI = {
    id: 10,
    isEmriNo: 'SE-1001',
    baslik: 'Klima arizasi',
    durum: 'YENI',
    oncelik: 'YUKSEK',
    musteriAd: 'Acme Ltd.',
    cihazAdi: 'Klima',
    atananKullaniciId: 2,
    atananAd: 'Mehmet Usta',
    randevuBaslangic: '2099-01-02T10:00:00',
    randevuBitis: '2099-01-02T12:00:00',
    slaHedef: '2099-01-03T10:00:00',
    gecikmis: false,
    ucret: 1500,
    olusturmaTarihi: '2026-12-01T09:00:00'
  }
  const SERVIS_DETAY = {
    isEmri: {
      ...IS_EMRI,
      aciklama: 'Detay aciklama',
      iletisimTelefon: '05551112233',
      adres: 'Ornek Mah. 1',
      cihazSeriNo: 'SN-1',
      garantiBitis: '2099-12-31',
      slaDakika: 240,
      notlar: 'Notlar',
      cariId: null,
      olusturanAd: 'Admin',
      guncellemeTarihi: '2026-12-01T09:30:00',
      tamamlanmaTarihi: null
    },
    kalemler: [
      {
        id: 1,
        tur: 'HIZMET',
        stokId: null,
        aciklama: 'Bakim',
        adet: 1,
        birimFiyat: 500,
        kdvOrani: 20,
        toplam: 600,
        stokDusuldu: false
      }
    ],
    olaylar: [
      {
        id: 1,
        tur: 'OLUSTURULDU',
        aciklama: 'Is emri olusturuldu',
        kullaniciAd: 'Admin',
        olusturmaTarihi: '2026-12-01T09:00:00'
      }
    ]
  }

  const RFQ_OZET = { taslak: 1, teklifToplaniyor: 2, degerlendirme: 1, sipariseDonustu: 0, iptal: 0, toplam: 4 }
  const RFQ = {
    id: 1,
    rfqNo: 'RFQ-1001',
    baslik: 'Ofis malzemeleri',
    durum: 'TASLAK',
    sonTeklifTarihi: '2099-01-10T10:00:00',
    tedarikciSayisi: 2,
    teklifSayisi: 1,
    enIyiToplam: 15000,
    olusturmaTarihi: '2026-12-01T09:00:00'
  }
  const TEKLIF_ACME = {
    id: 31,
    rfqTedarikciId: 21,
    cariId: 5,
    cariAd: 'Acme Ltd.',
    paraBirimi: 'TRY',
    gecerlilikTarihi: '2099-02-01',
    teslimSuresiGun: 5,
    genelToplam: 360,
    notlar: null,
    durum: 'VERILDI',
    kalemler: [
      { id: 41, rfqKalemId: 11, birimFiyat: 100, miktar: 2, kdvOrani: 20, toplam: 240, markaModel: 'A1', teslimSuresiGun: 5 },
      { id: 42, rfqKalemId: 12, birimFiyat: 100, miktar: 1, kdvOrani: 20, toplam: 120, markaModel: 'B1', teslimSuresiGun: 5 }
    ]
  }
  const TEKLIF_BETA = {
    id: 32,
    rfqTedarikciId: 22,
    cariId: 6,
    cariAd: 'Beta A.S.',
    paraBirimi: 'TRY',
    gecerlilikTarihi: '2099-02-10',
    teslimSuresiGun: 7,
    genelToplam: 322,
    notlar: null,
    durum: 'VERILDI',
    kalemler: [
      { id: 43, rfqKalemId: 11, birimFiyat: 80, miktar: 2, kdvOrani: 20, toplam: 192, markaModel: 'X2', teslimSuresiGun: 7 },
      { id: 44, rfqKalemId: 12, birimFiyat: 108, miktar: 1, kdvOrani: 20, toplam: 130, markaModel: 'Y2', teslimSuresiGun: 7 }
    ]
  }
  const RFQ_DETAY = {
    rfq: { ...RFQ, durum: 'TEKLIF_TOPLANIYOR', aciklama: 'Aylik ofis ihtiyaclari' },
    kalemler: [
      { id: 11, stokId: null, aciklama: 'Kalem A', miktar: 2, birim: 'Adet', hedefFiyat: 100 },
      { id: 12, stokId: null, aciklama: 'Kalem B', miktar: 1, birim: 'Adet', hedefFiyat: 50 }
    ],
    tedarikciler: [
      {
        id: 21,
        cariId: 5,
        cariAd: 'Acme Ltd.',
        durum: 'TEKLIF_VERILDI',
        teklifLinki: '/tedarik/teklif/tok-acme',
        gonderimTarihi: '2026-12-01T10:00:00',
        teklifVermeTarihi: '2026-12-02T10:00:00'
      },
      {
        id: 22,
        cariId: 6,
        cariAd: 'Beta A.S.',
        durum: 'DAVET_EDILDI',
        teklifLinki: '/tedarik/teklif/tok-beta',
        gonderimTarihi: '2026-12-01T10:00:00',
        teklifVermeTarihi: null
      }
    ],
    teklifler: [TEKLIF_ACME, TEKLIF_BETA]
  }
  const RFQ_DETAY_SECILDI = {
    ...RFQ_DETAY,
    rfq: { ...RFQ_DETAY.rfq, durum: 'DEGERLENDIRME' },
    teklifler: [
      { ...TEKLIF_ACME, durum: 'KAYBETTI' },
      { ...TEKLIF_BETA, durum: 'KAZANDI' }
    ]
  }

  const PUBLIC_VERI = {
    rfq: {
      baslik: 'Ofis malzemeleri',
      aciklama: 'Aylik ofis ihtiyaclari',
      sonTeklifTarihi: '2099-01-10T10:00:00',
      durum: 'TEKLIF_TOPLANIYOR'
    },
    tedarikci: { cariAd: 'Acme Ltd.' },
    kalemler: [{ id: 11, aciklama: 'Kalem A', miktar: 2, birim: 'Adet', hedefFiyat: 100 }],
    teklif: null,
    teklifVerilebilir: true,
    durumMesaji: null
  }

  it('Servis: KPI, liste, detay ve durum gecisi', () => {
    cy.girisYap()
    cy.intercept('GET', '/api/servis/ozet', { statusCode: 200, body: SERVIS_OZET }).as('servisOzet')
    cy.intercept('GET', '/api/servis/is-emirleri?*', {
      statusCode: 200,
      body: { content: [IS_EMRI], totalElements: 1, totalPages: 1, number: 0, size: 20 }
    }).as('servisListe')
    cy.intercept('GET', '/api/servis/kullanicilar', {
      statusCode: 200,
      body: [{ id: 2, ad: 'Mehmet Usta' }]
    }).as('servisKullanicilar')
    cy.intercept('GET', '/api/servis/is-emirleri/10', { statusCode: 200, body: SERVIS_DETAY }).as('servisDetay')
    cy.intercept('PATCH', '/api/servis/is-emirleri/10/durum', (req) => {
      req.reply({
        statusCode: 200,
        body: { ...SERVIS_DETAY, isEmri: { ...SERVIS_DETAY.isEmri, durum: req.body.durum } }
      })
    }).as('servisDurum')

    cy.visit('/servis')
    cy.wait('@servisOzet')
    cy.wait('@servisListe')
    cy.get('[data-test="servis-kpi"]').should('contain', 'Açık').and('contain', 'Gecikmiş')
    cy.get('[data-test="servis-satir-10"]')
      .should('contain', 'SE-1001')
      .and('contain', 'Acme Ltd.')
      .and('contain', 'Mehmet Usta')

    cy.get('[data-test="servis-detay-10"]').click()
    cy.wait('@servisDetay')
    cy.get('[data-test="servis-detay-dialog"]').should('contain', 'Klima arizasi')
    cy.get('[data-test="servis-kalemler"]').should('contain', 'Bakim')
    cy.get('[data-test="servis-durum-PLANLANDI"]').click()
    cy.wait('@servisDurum').its('request.body').should('deep.include', { durum: 'PLANLANDI' })
  })

  it('Servis: yeni is emri olusturur', () => {
    cy.girisYap()
    cy.intercept('GET', '/api/servis/ozet', { statusCode: 200, body: SERVIS_OZET }).as('servisOzet')
    cy.intercept('GET', '/api/servis/is-emirleri?*', {
      statusCode: 200,
      body: { content: [IS_EMRI], totalElements: 1, totalPages: 1, number: 0, size: 20 }
    }).as('servisListe')
    cy.intercept('GET', '/api/servis/kullanicilar', { statusCode: 200, body: [] }).as('servisKullanicilar')
    cy.intercept('POST', '/api/servis/is-emirleri', (req) => {
      req.reply({
        statusCode: 200,
        body: { ...SERVIS_DETAY, isEmri: { ...SERVIS_DETAY.isEmri, ...req.body, id: 11, isEmriNo: 'SE-1002' } }
      })
    }).as('servisOlustur')

    cy.visit('/servis')
    cy.wait('@servisListe')
    cy.get('[data-test="servis-yeni"]').click()
    cy.get('.p-dialog').should('be.visible')
    cy.wait(300)
    cy.get('[data-test="servis-baslik"]').click().type('Yeni is emri').should('have.value', 'Yeni is emri')
    cy.get('[data-test="servis-musteri"]').click().type('Beta A.S.')
    cy.get('[data-test="servis-oncelik"]').click()
    cy.contains('[role="option"]', 'Acil').click()
    cy.get('[data-test="servis-kaydet"]').click()
    cy.wait('@servisOlustur').its('request.body').should((govde) => {
      expect(govde).to.include({ baslik: 'Yeni is emri', musteriAd: 'Beta A.S.', oncelik: 'ACIL' })
    })
  })

  it('Tedarik: RFQ detay, kazanan teklif secimi ve siparise donusturme', () => {
    cy.girisYap()
    cy.intercept('GET', '/api/tedarik/rfq/ozet', { statusCode: 200, body: RFQ_OZET }).as('rfqOzet')
    cy.intercept('GET', '/api/tedarik/rfq?*', {
      statusCode: 200,
      body: { content: [RFQ], totalElements: 1, totalPages: 1, number: 0, size: 20 }
    }).as('rfqListe')
    cy.intercept('GET', '/api/tedarik/rfq/1', { statusCode: 200, body: RFQ_DETAY }).as('rfqDetay')
    cy.intercept('POST', '/api/tedarik/rfq/1/teklif-sec', { statusCode: 200, body: RFQ_DETAY_SECILDI }).as('rfqTeklifSec')
    cy.intercept('POST', '/api/tedarik/rfq/1/siparise-donustur', {
      statusCode: 200,
      body: { siparisId: 77, siparisNo: 'SIP-2026-0007' }
    }).as('rfqSiparis')

    cy.visit('/tedarik')
    cy.wait('@rfqOzet')
    cy.wait('@rfqListe')
    cy.get('[data-test="rfq-kpi"]').should('contain', 'Taslak').and('contain', 'Teklif Toplanıyor')
    cy.get('[data-test="rfq-satir-1"]').should('contain', 'RFQ-1001').and('contain', 'Ofis malzemeleri')

    cy.get('[data-test="rfq-detay-1"]').click()
    cy.wait('@rfqDetay')
    cy.get('[data-test="rfq-matris"]').should('contain', 'Kalem A').and('contain', 'Beta A.S.')
    cy.get('[data-test="rfq-linkler"]').should('contain', '/tedarik/teklif/tok-acme')
    cy.get('[data-test="rfq-teklif-sec-32"]').click()
    cy.get('[data-test="onay-onayla"]').click()
    cy.wait('@rfqTeklifSec').its('request.body').should('deep.include', { teklifId: 32 })
    cy.get('[data-test="rfq-siparise-donustur"]').click()
    cy.get('[data-test="onay-onayla"]').click()
    cy.wait('@rfqSiparis')
    cy.get('[data-test="rfq-siparis-basarili"]').should('contain', 'SIP-2026-0007')
    cy.get('[data-test="rfq-satinalma-link"]').should('have.attr', 'href', '/satinalma')
  })

  it('Tedarik: tedarikci listesi ve puan verme', () => {
    cy.girisYap()
    cy.intercept('GET', '/api/tedarik/rfq/ozet', { statusCode: 200, body: RFQ_OZET }).as('rfqOzet')
    cy.intercept('GET', '/api/tedarik/rfq?*', {
      statusCode: 200,
      body: { content: [RFQ], totalElements: 1, totalPages: 1, number: 0, size: 20 }
    }).as('rfqListe')
    cy.intercept('GET', '/api/tedarik/tedarikciler*', {
      statusCode: 200,
      body: [
        { cariId: 5, ad: 'Acme Ltd.', rfqSayisi: 2, kazanilanRfq: 1, siparisSayisi: 3, ortalamaPuan: 4.5, puanSayisi: 2 }
      ]
    }).as('tedarikciler')
    cy.intercept('POST', '/api/tedarik/tedarikci-puanlari', { statusCode: 200, body: { id: 9, puan: 5 } }).as('puanOlustur')

    cy.visit('/tedarik')
    cy.wait('@rfqListe')
    cy.get('[data-test="tedarik-tab-puanlar"]').click()
    cy.wait('@tedarikciler')
    cy.get('[data-test="puan-satir-5"]').should('contain', 'Acme Ltd.').and('contain', '4,5 / 5')
    cy.get('[data-test="puan-ver-5"]').click()
    cy.get('.p-dialog').should('be.visible')
    cy.get('[data-test="puan-deger"]').click()
    cy.contains('[role="option"]', '5').click()
    cy.get('[data-test="puan-not"]').click().type('Hizli teslim')
    cy.get('[data-test="puan-kaydet"]').click()
    cy.wait('@puanOlustur').its('request.body').should((govde) => {
      expect(govde).to.deep.include({ cariId: 5, puan: 5, not: 'Hizli teslim' })
    })
  })

  it('Public teklif: formu doldurur ve teklifi gonderir', () => {
    cy.girisYap()
    cy.intercept('GET', '/api/tedarik/public/teklif/tok-cy', { statusCode: 200, body: PUBLIC_VERI }).as('publicTeklif')
    cy.intercept('POST', '/api/tedarik/public/teklif/tok-cy', (req) => {
      req.reply({ statusCode: 200, body: { teklifId: 9, genelToplam: 288, durum: 'VERILDI' } })
    }).as('publicTeklifGonder')

    cy.visit('/tedarik/teklif/tok-cy')
    cy.wait('@publicTeklif')
    cy.get('[data-test="tt-tedarikci"]').should('contain', 'Acme Ltd.')
    cy.get('[data-test="tt-form"]').should('be.visible')
    cy.get('[data-test="tt-fiyat-11"] input').clear().type('120')
    cy.get('[data-test="tt-kdv-11"]').click()
    cy.contains('[role="option"]', '%20').click()
    cy.get('[data-test="tt-marka-11"]').click().type('Marka X')
    cy.get('[data-test="tt-gonder"]').click()
    cy.wait('@publicTeklifGonder').its('request.body').should((govde) => {
      expect(govde.paraBirimi).to.eq('TRY')
      expect(govde.kalemler[0]).to.deep.include({ rfqKalemId: 11, birimFiyat: 120, kdvOrani: 20, markaModel: 'Marka X' })
    })
    cy.get('[data-test="tt-basarili"]').should('be.visible').and('contain', 'Teklifiniz Alındı')
  })
})
