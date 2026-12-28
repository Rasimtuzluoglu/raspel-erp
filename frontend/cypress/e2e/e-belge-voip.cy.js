describe('e-Belge ve Cagri Merkezi (VoIP)', () => {
  const OZET = {
    edefterSayisi: 5,
    taslakEdefter: 2,
    gonderilenEdefter: 3,
    esmmSayisi: 4,
    taslakEsmm: 1,
    gonderilenEsmm: 3,
    toplamTahsilEdilecek: 12500,
    basariliGonderim: 6,
    hataliGonderim: 1,
    saglayiciTanimli: false
  }
  const EDEFTER = {
    id: 11,
    defterNo: 'DEF-2026-12',
    donemYil: 2026,
    donemAy: 12,
    defterTuru: 'YEVMIYE',
    durum: 'TASLAK',
    kayitSayisi: 14,
    toplamBorc: 10000,
    toplamAlacak: 10000,
    olusturmaTarihi: '2026-12-20T09:00:00',
    gonderimTarihi: null
  }
  const EDEFTER_DETAY = {
    edefter: { ...EDEFTER, aciklama: 'Aralik defteri' },
    gonderimler: []
  }
  const EDEFTER_HATA_DETAY = {
    edefter: EDEFTER,
    gonderimler: [
      {
        id: 3,
        istekNo: 'REQ-1',
        durum: 'HATA',
        mesaj: 'Saglayici tanimli degil',
        entegratorAdi: null,
        olusturmaTarihi: '2026-12-21T10:00:00'
      }
    ]
  }
  const SMM = {
    id: 21,
    smmNo: 'SMM-2026-001',
    musteriCariId: 5,
    musteriAd: 'Acme Ltd.',
    musteriVergiNo: '1234567890',
    tarih: '2026-12-15',
    brutTutar: 200,
    kdvTutar: 40,
    netTutar: 240,
    stopajTutar: 20,
    tahsilEdilecek: 220,
    durum: 'TASLAK',
    gonderimTarihi: null,
    olusturmaTarihi: '2026-12-15T09:00:00'
  }
  const SMM_DETAY = {
    esmm: {
      ...SMM,
      kdvOrani: 20,
      stopajOrani: 10,
      aciklama: 'Aralik',
      kalemler: [{ id: 1, aciklama: 'Danismanlik', miktar: 2, birimFiyat: 100 }]
    },
    gonderimler: []
  }
  const SMM_GONDERILDI = {
    esmm: { ...SMM_DETAY.esmm, durum: 'GONDERILDI', gonderimTarihi: '2026-12-22T11:00:00' },
    gonderimler: [
      {
        id: 5,
        istekNo: 'SMM-REQ-1',
        durum: 'BASARILI',
        mesaj: 'OK',
        entegratorAdi: 'Logo',
        olusturmaTarihi: '2026-12-22T11:00:00'
      }
    ]
  }
  const E_AYAR = {
    entegratorAdi: 'Logo',
    apiUrl: 'https://api.logo.example',
    apiAnahtarTanimli: true,
    apiAnahtarMaskeli: '••••1234',
    ortam: 'TEST',
    aktif: true,
    saglayiciTanimli: false,
    uygulamaUrlTanimli: false,
    guncellemeTarihi: '2026-12-20T09:00:00'
  }

  const V_OZET = {
    toplamCagri: 10,
    gelenCagri: 4,
    gidenCagri: 6,
    cevaplanan: 7,
    cevapsiz: 1,
    mesgul: 1,
    basarisiz: 1,
    toplamSureSn: 600,
    ortalamaSureSn: 95,
    bugunCagri: 2,
    saglayiciTanimli: false
  }
  const ARAMA = {
    id: 5,
    cagriNo: 'C-2026-005',
    yon: 'GELEN',
    durum: 'TAMAMLANDI',
    karsiTaraf: '05551112233',
    karsiAd: 'Ali Veli',
    musteriCariId: 9,
    musteriAd: 'Acme Ltd.',
    kullaniciId: 2,
    kullaniciAd: 'Ayse Yonetici',
    dahiliNo: '101',
    baslangicTarihi: '2026-12-20T09:00:00',
    cevaplanmaTarihi: '2026-12-20T09:00:05',
    bitisTarihi: '2026-12-20T09:02:10',
    sureSn: 125,
    kayitUrl: 'https://kayit.example/c-5.mp3',
    notlar: 'Eski not',
    saglayici: 'TWILIO',
    saglayiciCagriId: 'SC-5',
    olusturmaTarihi: '2026-12-20T09:00:00'
  }
  const ARAMA_DETAY = {
    cagri: ARAMA,
    olaylar: [
      { id: 1, olay: 'CALIYOR', aciklama: 'Cagri baslatildi', olusturmaTarihi: '2026-12-20T09:00:00' }
    ]
  }
  const BEKLEYEN = {
    id: 77,
    cagriNo: 'C-2026-077',
    karsiTaraf: '05559998877',
    karsiAd: 'Zeynep Kaya',
    musteriCariId: 5,
    dahiliNo: '102',
    durum: 'CALIYOR',
    baslangicTarihi: new Date(Date.now() - 5000).toISOString(),
    sureSn: 5,
    saglayiciCagriId: 'SC-77'
  }
  const V_AYAR = {
    saglayici: 'TWILIO',
    apiUrl: 'https://api.twilio.example',
    apiAnahtarTanimli: true,
    apiAnahtarMaskeli: '****4321',
    dahiliNo: '100',
    aramaYetkisi: true,
    gelenWebhookAnahtari: 'wh-123',
    webhookYolu: '/api/voip/webhook/wh-123',
    aktif: true,
    saglayiciTanimli: true,
    uygulamaUrlTanimli: true,
    guncellemeTarihi: '2026-12-20T09:00:00'
  }

  it('e-Belge: e-Defter olusturur, gonderim hatasini gosterir ve ayar kaydeder', () => {
    cy.girisYap()
    cy.intercept('GET', '/api/e-belge/ozet', { statusCode: 200, body: OZET }).as('ozet')
    cy.intercept('GET', '/api/e-belge/ayar', { statusCode: 200, body: E_AYAR }).as('ayar')
    cy.intercept('GET', '/api/e-belge/edefterler?*', {
      statusCode: 200,
      body: { content: [EDEFTER], totalElements: 1, totalPages: 1, number: 0, size: 20 }
    }).as('edefterler')
    cy.intercept('POST', '/api/e-belge/edefterler', (req) => {
      req.reply({ statusCode: 200, body: EDEFTER_DETAY })
    }).as('edefterOlustur')
    cy.intercept('GET', '/api/e-belge/edefterler/11', { statusCode: 200, body: EDEFTER_HATA_DETAY }).as(
      'edefterDetay'
    )
    cy.intercept('POST', '/api/e-belge/edefterler/11/gonder', {
      statusCode: 400,
      body: { message: 'Saglayici tanimli degil' }
    }).as('edefterGonder')
    cy.intercept('PUT', '/api/e-belge/ayar', (req) => {
      req.reply({
        statusCode: 200,
        body: { ...E_AYAR, ...req.body, apiAnahtarTanimli: false, apiAnahtarMaskeli: null }
      })
    }).as('ayarKaydet')

    cy.visit('/e-belge')
    cy.wait('@ozet')
    cy.wait('@edefterler')
    cy.get('[data-test="eBelge-saglayici-uyari"]').should('contain', 'yapılandırılmadı')
    cy.get('[data-test="edefter-satir-11"]').should('contain', 'DEF-2026-12').and('contain', 'Aralık 2026')

    cy.get('[data-test="eBelge-yeni-edefter"]').click()
    cy.get('[data-test="edefter-yeni-aciklama"]').type('Aralik defteri')
    cy.get('[data-test="edefter-form-kaydet"]').click()
    cy.wait('@edefterOlustur').its('request.body').should((govde) => {
      expect(govde.donemYil).to.eq(new Date().getFullYear())
      expect(govde.donemAy).to.eq(new Date().getMonth() + 1)
      expect(govde.defterTuru).to.eq('YEVMIYE')
      expect(govde.aciklama).to.eq('Aralik defteri')
    })
    cy.get('[data-test="edefter-detay-dialog"]').should('be.visible').and('contain', 'DEF-2026-12')

    cy.get('[data-test="edefter-gonder"]').click()
    cy.get('[data-test="onay-onayla"]').click()
    cy.wait('@edefterGonder')
    cy.get('.p-toast-message').should('contain', 'Saglayici tanimli degil')
    cy.wait('@edefterDetay')
    cy.get('[data-test="edefter-detay-hata-mesaji"]').should('contain', 'Saglayici tanimli degil')
    cy.get('[data-test="edefter-detay-kapat"]').click()

    cy.get('[data-test="eBelge-tab-ayarlar"]').click()
    cy.wait('@ayar')
    cy.get('[data-test="eBelge-anahtar-temizle"]').click()
    cy.get('[data-test="eBelge-ayar-kaydet"]').click()
    cy.wait('@ayarKaydet').its('request.body').should((govde) => {
      expect(govde.apiAnahtarTemizle).to.eq(true)
      expect(govde).to.not.have.property('apiAnahtar')
    })
    cy.get('.p-toast-message').should('contain', 'Entegratör ayarları kaydedildi')
  })

  it('e-Belge: e-SMM olusturur, canli onizlemeyi gunceller ve gonderir', () => {
    cy.girisYap()
    cy.intercept('GET', '/api/e-belge/ozet', { statusCode: 200, body: OZET }).as('ozet')
    cy.intercept('GET', '/api/e-belge/ayar', { statusCode: 200, body: E_AYAR })
    cy.intercept('GET', '/api/e-belge/edefterler?*', {
      statusCode: 200,
      body: { content: [], totalElements: 0, totalPages: 0, number: 0, size: 20 }
    })
    cy.intercept('GET', '/api/e-belge/esmmler?*', {
      statusCode: 200,
      body: { content: [SMM], totalElements: 1, totalPages: 1, number: 0, size: 20 }
    }).as('esmmler')
    cy.intercept('GET', '/api/e-belge/cariler*', {
      statusCode: 200,
      body: [{ id: 5, ad: 'Acme Ltd.', vergiNo: '1234567890', email: null, telefon: null }]
    }).as('cariler')
    cy.intercept('POST', '/api/e-belge/esmmler', (req) => {
      req.reply({ statusCode: 200, body: SMM_DETAY })
    }).as('esmmOlustur')
    cy.intercept('GET', '/api/e-belge/esmmler/21', { statusCode: 200, body: SMM_GONDERILDI }).as(
      'esmmDetay'
    )
    cy.intercept('POST', '/api/e-belge/esmmler/21/gonder', { statusCode: 200, body: SMM_GONDERILDI }).as(
      'esmmGonder'
    )

    cy.visit('/e-belge')
    cy.wait('@ozet')
    cy.get('[data-test="eBelge-tab-esmm"]').click()
    cy.wait('@esmmler')
    cy.get('[data-test="esmm-satir-21"]').should('contain', 'Acme Ltd.')

    cy.get('[data-test="eBelge-yeni-esmm"]').click()
    cy.wait('@cariler')
    cy.get('[data-test="esmm-musteri-sec"]').click()
    cy.contains('.p-select-option', 'Acme Ltd.').click()
    cy.get('[data-test="esmm-musteri-ad"]').should('have.value', 'Acme Ltd.')
    cy.get('[data-test="esmm-musteri-vergi"]').should('have.value', '1234567890')

    cy.get('[data-test="esmm-kalem-aciklama-0"]').type('Danismanlik')
    cy.get('[data-test="esmm-kalem-miktar-0"]').find('input').clear().type('2')
    cy.get('[data-test="esmm-kalem-fiyat-0"]').find('input').clear().type('100')
    cy.get('[data-test="esmm-stopaj-orani"]').find('input').clear().type('10')
    cy.get('[data-test="esmm-onizleme-brut"]').should('contain', '200')
    cy.get('[data-test="esmm-onizleme-kdv"]').should('contain', '40')
    cy.get('[data-test="esmm-onizleme-stopaj"]').should('contain', '20')
    cy.get('[data-test="esmm-onizleme-tahsil"]').should('contain', '220')

    cy.get('[data-test="esmm-form-kaydet"]').click()
    cy.wait('@esmmOlustur').its('request.body').should((govde) => {
      expect(govde.musteriCariId).to.eq(5)
      expect(govde.musteriAd).to.eq('Acme Ltd.')
      expect(govde.kdvOrani).to.eq(20)
      expect(govde.stopajOrani).to.eq(10)
      expect(govde.kalemler[0]).to.deep.eq({ aciklama: 'Danismanlik', miktar: 2, birimFiyat: 100 })
    })
    cy.get('[data-test="esmm-detay-dialog"]').should('be.visible').and('contain', 'SMM-2026-001')

    cy.get('[data-test="esmm-gonder"]').click()
    cy.get('[data-test="onay-onayla"]').click()
    cy.wait('@esmmGonder')
    cy.wait('@esmmDetay')
    cy.get('[data-test="esmm-detay-dialog"]').should('contain', 'Gönderildi')
  })

  it('VoIP: ayar webhook adresini gosterir, kopyalar ve tikla-arada hatayi gosterir', () => {
    cy.girisYap()
    cy.intercept('GET', '/api/voip/ozet', { statusCode: 200, body: V_OZET }).as('ozet')
    cy.intercept('GET', '/api/voip/gelen-bekleyen', { statusCode: 200, body: [] })
    cy.intercept('GET', '/api/voip/aramalar?*', {
      statusCode: 200,
      body: { content: [], totalElements: 0, totalPages: 0, number: 0, size: 20 }
    }).as('aramalar')
    cy.intercept('GET', '/api/voip/ayar', { statusCode: 200, body: V_AYAR }).as('ayar')
    cy.intercept('GET', '/api/voip/kullanicilar', { statusCode: 200, body: [{ id: 2, ad: 'Ayse Yonetici' }] })
    cy.intercept('GET', '/api/voip/cariler*', {
      statusCode: 200,
      body: [{ id: 9, ad: 'Acme Ltd.', telefon: '05551112233', email: null }]
    }).as('cariler')
    cy.intercept('POST', '/api/voip/aramalar', {
      statusCode: 400,
      body: { message: 'VoIP sağlayıcısı yapılandırılmadı' }
    }).as('aramaBaslat')

    cy.visit('/voip')
    cy.wait('@ozet')
    cy.get('[data-test="voip-saglayici-uyari"]').should('contain', 'VoIP sağlayıcısı yapılandırılmadı')

    cy.get('[data-test="voip-tab-ayarlar"]').click()
    cy.wait('@ayar')
    cy.get('[data-test="voip-webhook-adres"]').should('contain', '/api/voip/webhook/wh-123')
    cy.get('[data-test="voip-webhook-kopyala"]').click()
    cy.get('.p-toast-message').should('contain', 'Webhook adresi kopyalandı')

    cy.get('[data-test="voip-tab-tiklama"]').click()
    cy.get('[data-test="voip-tiklama-saglayici-notu"]').should('be.visible')
    cy.get('[data-test="tiklama-musteri"]').click()
    cy.contains('.p-select-option', 'Acme Ltd.').click()
    cy.get('[data-test="tiklama-telefon"]').should('have.value', '05551112233')
    cy.get('[data-test="tiklama-ara"]').click()
    cy.wait('@aramaBaslat').its('request.body').should((govde) => {
      expect(govde.telefon).to.eq('05551112233')
      expect(govde.musteriCariId).to.eq(9)
    })
    cy.get('[data-test="tiklama-sonuc-hata"]').should('contain', 'VoIP sağlayıcısı yapılandırılmadı')
    cy.get('.p-toast-message').should('contain', 'VoIP sağlayıcısı yapılandırılmadı')
  })

  it('VoIP: cagri detayini ve notlari gunceller, gelen arama dialogunu yonetir', () => {
    cy.girisYap()
    cy.intercept('GET', '/api/voip/ozet', { statusCode: 200, body: V_OZET }).as('ozet')
    cy.intercept('GET', '/api/voip/gelen-bekleyen', { statusCode: 200, body: [BEKLEYEN] }).as(
      'gelenBekleyen'
    )
    cy.intercept('GET', '/api/voip/aramalar?*', {
      statusCode: 200,
      body: { content: [ARAMA], totalElements: 1, totalPages: 1, number: 0, size: 20 }
    }).as('aramalar')
    cy.intercept('GET', '/api/voip/aramalar/5', { statusCode: 200, body: ARAMA_DETAY }).as('aramaDetay')
    cy.intercept('PUT', '/api/voip/aramalar/5/not', (req) => {
      req.reply({
        statusCode: 200,
        body: { cagri: { ...ARAMA, notlar: req.body.notlar }, olaylar: ARAMA_DETAY.olaylar }
      })
    }).as('notKaydet')
    cy.intercept('PATCH', '/api/voip/aramalar/77/durum', (req) => {
      req.reply({ statusCode: 200, body: { cagri: ARAMA, olaylar: [] } })
    }).as('durumGuncelle')
    cy.intercept('GET', '/api/voip/ayar', { statusCode: 200, body: V_AYAR })
    cy.intercept('GET', '/api/voip/kullanicilar', { statusCode: 200, body: [] })
    cy.intercept('GET', '/api/voip/cariler*', { statusCode: 200, body: [] })

    cy.visit('/voip')
    cy.wait('@ozet')
    cy.wait('@aramalar')
    cy.wait('@gelenBekleyen')
    cy.get('[data-test="voip-gelen-dialog"]')
      .should('be.visible')
      .and('contain', '05559998877')
      .and('contain', 'Zeynep Kaya')
    cy.get('[data-test="voip-gelen-kapat"]').click()
    cy.get('[data-test="voip-gelen-banner"]').should('contain', '05559998877')
    cy.get('[data-test="arama-satir-5"]').should('contain', 'C-2026-005').and('contain', '2:05')

    cy.get('[data-test="arama-detay-5"]').click()
    cy.wait('@aramaDetay')
    cy.get('[data-test="arama-detay-dialog"]').should('contain', 'C-2026-005').and('contain', 'Cagri baslatildi')
    cy.get('[data-test="arama-olaylar"]').should('contain', 'Çalıyor')
    cy.get('[data-test="arama-not-duzenle"]').click()
    cy.get('[data-test="arama-not-textarea"]').clear().type('Musteri geri arayacak')
    cy.get('[data-test="arama-not-kaydet"]').click()
    cy.wait('@notKaydet').its('request.body').should('deep.eq', { notlar: 'Musteri geri arayacak' })
    cy.get('.p-toast-message').should('contain', 'Notlar kaydedildi')
    cy.get('[data-test="arama-detay-kapat"]').click()

    cy.reload()
    cy.wait('@ozet')
    cy.wait('@gelenBekleyen')
    cy.get('[data-test="voip-gelen-dialog"]')
      .should('be.visible')
      .and('contain', '05559998877')
      .and('contain', 'Zeynep Kaya')
      .and('contain', '102')
    cy.get('[data-test="voip-gelen-gecen-sure"]').invoke('text').should('match', /^\d+:\d{2}$/)
    cy.get('[data-test="voip-gelen-cevapla"]').click()
    cy.wait('@durumGuncelle').its('request.body').should('deep.eq', { durum: 'CEVAPLANDI' })
    cy.get('.p-toast-message').should('contain', 'Çağrı durumu güncellendi')
    cy.get('[data-test="voip-gelen-reddet"]').click()
    cy.get('[data-test="onay-onayla"]').click()
    cy.wait('@durumGuncelle').its('request.body').should('deep.eq', { durum: 'IPTAL' })
  })
})
