describe('Ise Alim, Performans, Ozluk ve Filo', () => {
  const ISEALIM_OZET = {
    ilanSayisi: 2,
    acikIlan: 1,
    yayindaIlan: 1,
    basvuruSayisi: 5,
    yeniBasvuru: 2,
    mulakatSayisi: 3,
    teklifSayisi: 1,
    iseAlinan: 0,
    donusumOrani: 20
  }
  const ILAN = {
    id: 1,
    ilanNo: 'IL-001',
    baslik: 'Satış Temsilcisi',
    departman: 'Satış',
    pozisyon: 'Uzman',
    konum: 'İstanbul',
    calismaSekli: 'TAM_ZAMANLI',
    deneyimSeviyesi: 'ORTA',
    durum: 'YAYINDA',
    acilisTarihi: '2026-12-01',
    kapanisTarihi: null,
    basvuruSayisi: 5,
    maasAlt: 40000,
    maasUst: 60000,
    olusturmaTarihi: '2026-12-01T09:00:00'
  }
  const BASVURU = {
    id: 11,
    ilanId: 1,
    ilanBaslik: 'Satış Temsilcisi',
    adayAd: 'Ali',
    adaySoyad: 'Veli',
    adSoyad: 'Ali Veli',
    email: 'ali@ornek.com',
    telefon: '5551234567',
    durum: 'MULAKAT',
    puan: 4,
    kaynak: 'WEB',
    mulakatSayisi: 1,
    teklifVar: false,
    teklifDurumu: null,
    olusturmaTarihi: '2026-12-02T09:00:00'
  }
  const MULAKAT = {
    id: 5,
    tur: 'YUZYUZE',
    planlananTarih: '2027-01-10T10:00:00',
    sureDk: 45,
    konum: 'Ofis',
    mulakatciKullaniciId: 2,
    mulakatciAd: 'Ayşe Yönetici',
    durum: 'PLANLANDI',
    notlar: null,
    degerlendirme: null,
    puan: null
  }
  const TEKLIF = {
    id: 7,
    pozisyon: 'Satış Temsilcisi',
    maas: 45000,
    paraBirimi: 'TRY',
    baslangicTarihi: '2027-02-01',
    sonGecerlilik: '2027-01-20',
    durum: 'HAZIRLANDI',
    notlar: null
  }
  const basvuruDetay = (durum = 'MULAKAT', teklif = null) => ({
    basvuru: { ...BASVURU, durum, adayAd: 'Ali', adaySoyad: 'Veli' },
    mulakatlar: [MULAKAT],
    teklif
  })

  const PERF_OZET = {
    sablonSayisi: 1,
    donemSayisi: 1,
    acikDonem: 1,
    degerlendirmeSayisi: 1,
    tamamlananDegerlendirme: 0,
    ortalamaPuan: null,
    hedefSayisi: 0,
    tamamlananHedef: 0
  }
  const SABLON = {
    id: 1,
    ad: 'Yıllık Değerlendirme',
    aciklama: 'Tüm çalışanlar',
    donemTipi: 'YILLIK',
    durum: 'AKTIF',
    kriterSayisi: 1,
    olusturmaTarihi: '2026-12-01T09:00:00'
  }
  const KRITERLER = [{ id: 11, sira: 1, ad: 'İş Kalitesi', aciklama: null, agirlik: 100, hedefAciklama: null }]
  const DONEM = {
    id: 4,
    donemNo: 'DN-2026',
    ad: '2026 Yıllık Değerlendirme',
    sablonId: 1,
    sablonAd: 'Yıllık Değerlendirme',
    baslangicTarihi: '2026-01-01',
    bitisTarihi: '2026-12-31',
    durum: 'ACIK',
    degerlendirmeSayisi: 1,
    tamamlananSayisi: 0,
    olusturmaTarihi: '2026-01-02T09:00:00'
  }
  const DEGERLENDIRME = {
    id: 9,
    donemId: 4,
    donemAd: '2026 Yıllık Değerlendirme',
    personelId: 8,
    personelAd: 'Ali Veli',
    degerlendirenKullaniciId: 2,
    degerlendirenAd: 'Yönetici',
    durum: 'TASLAK',
    genelPuan: null,
    genelYorum: null,
    olusturmaTarihi: '2026-12-10T09:00:00',
    guncellemeTarihi: null
  }
  const DETAY_KRITERLER = [
    { kriterId: 11, kriterAd: 'İş Kalitesi', aciklama: null, agirlik: 100, hedefAciklama: null, puan: null, yorum: null }
  ]

  const OZLUK_OZET = {
    dosyaSayisi: 1,
    aktifDosya: 1,
    belgeSayisi: 1,
    eksikBelge: 0,
    suresiYaklasan: 0,
    suresiDolan: 0,
    acikGorev: 1,
    ayrildi: 0,
    buAyAyrilan: 0
  }
  const DOSYA = {
    id: 5,
    dosyaNo: 'OZ-001',
    personelId: 8,
    personelAd: 'Ali Veli',
    departman: 'Satış',
    pozisyon: 'Uzman',
    iseGirisTarihi: '2026-01-05',
    cikisTarihi: null,
    durum: 'AKTIF',
    belgeSayisi: 1,
    eksikBelgeSayisi: 0,
    acikGorevSayisi: 1,
    olusturmaTarihi: '2026-01-05T09:00:00'
  }
  const DOSYA_DETAY = {
    id: 5,
    dosyaNo: 'OZ-001',
    personelId: 8,
    personelAd: 'Ali Veli',
    departman: 'Satış',
    pozisyon: 'Uzman',
    durum: 'AKTIF',
    iseGirisTarihi: '2026-01-05',
    cikisTarihi: null,
    notlar: null,
    olusturanKullaniciId: 1,
    olusturanAd: 'Admin',
    olusturmaTarihi: '2026-01-05T09:00:00',
    guncellemeTarihi: null
  }
  const BELGE = {
    id: 21,
    tur: 'KIMLIK',
    ad: 'Kimlik fotokopisi',
    dosyaAdi: 'kimlik.pdf',
    belgeId: null,
    gecerlilikTarihi: '2030-01-01',
    hatirlatmaGun: 30,
    durum: 'GECERLI',
    aciklama: null,
    olusturmaTarihi: '2026-01-05T09:10:00'
  }
  const GOREV = {
    id: 1,
    baslik: 'Oryantasyon',
    aciklama: null,
    tur: 'ONBOARDING',
    sira: 1,
    zorunlu: true,
    durum: 'BEKLIYOR',
    atananKullaniciId: 2,
    atananAd: 'Ayşe İK',
    sonTarih: '2026-02-01',
    tamamlanmaTarihi: null
  }
  const OLAY = {
    id: 31,
    tur: 'OLUSTURMA',
    aciklama: 'Dosya oluşturuldu',
    kullaniciId: 1,
    kullaniciAd: 'Admin',
    olusturmaTarihi: '2026-01-05T09:00:00'
  }
  const dosyaDetay = ({ dosya = DOSYA_DETAY, belgeler = [BELGE], gorevler = [GOREV] } = {}) => ({
    dosya,
    belgeler,
    gorevler,
    olaylar: [OLAY]
  })

  const FILO_OZET = {
    aracSayisi: 1,
    aktifArac: 1,
    bakimdaArac: 0,
    arizaliArac: 0,
    surucuSayisi: 1,
    yakitTutari: 2000,
    bakimTutari: 0,
    masrafTutari: 0,
    toplamGider: 2000,
    buAyGider: 2000
  }
  const ARAC = {
    id: 3,
    plaka: '34 ABC 123',
    marka: 'Ford',
    model: 'Focus',
    yil: 2022,
    tur: 'OTOMOBIL',
    yakitTipi: 'DIZEL',
    renk: 'Beyaz',
    guncelKm: 52000,
    durum: 'AKTIF',
    surucuPersonelId: 8,
    surucuAd: 'Ali Veli',
    sigortaBitis: '2027-01-15',
    kaskoBitis: '2027-03-01',
    muayeneBitis: '2026-06-01',
    alisTarihi: '2024-01-10',
    alisFiyati: 850000,
    olusturmaTarihi: '2024-01-10T09:00:00'
  }
  const YAKIT = {
    id: 6,
    aracId: 3,
    aracPlaka: '34 ABC 123',
    plaka: '34 ABC 123',
    tarih: '2026-12-05',
    km: 52000,
    litre: 40,
    birimFiyat: 50,
    tutar: 2000,
    istasyon: 'Petrol Ofisi',
    yakitTipi: 'DIZEL',
    fisNo: 'F-1',
    aciklama: null
  }
  const ARAC_DETAY = {
    arac: ARAC,
    suruculer: [
      {
        id: 4,
        ad: 'Ali',
        soyad: 'Veli',
        adSoyad: 'Ali Veli',
        personelId: 8,
        telefon: '5551112233',
        ehliyetSinifi: 'B',
        ehliyetNo: 'EH-1',
        ehliyetBitis: '2028-01-01',
        aracId: 3,
        aracPlaka: '34 ABC 123',
        aktif: true
      }
    ],
    bakimlar: [],
    yakitlar: [YAKIT],
    masraflar: [],
    sigortalar: [],
    ozet: { yakitTutari: 2000, bakimTutari: 0, masrafTutari: 0, toplamGider: 2000, ortalamaTuketim: 7.2 }
  }
  const FILO_RAPOR = {
    ozet: {
      aracSayisi: 1,
      yakitTutari: 2000,
      bakimTutari: 0,
      masrafTutari: 0,
      toplamGider: 2000,
      toplamKm: 4000,
      ortalamaTuketim: 7.2
    },
    aracBazli: [
      {
        aracId: 3,
        plaka: '34 ABC 123',
        marka: 'Ford',
        model: 'Focus',
        yakitTutari: 2000,
        bakimTutari: 0,
        masrafTutari: 0,
        toplamGider: 2000,
        toplamKm: 4000,
        ortalamaTuketim: 7.2
      }
    ],
    aylik: [{ ay: '2026-12', yakitTutari: 2000, bakimTutari: 0, masrafTutari: 0, toplam: 2000 }]
  }

  it('Ise Alim: ilan detayi, teklif olusturma, gonderim ve ise alma', () => {
    cy.girisYap()
    cy.intercept('GET', '/api/ise-alim/ozet', { statusCode: 200, body: ISEALIM_OZET }).as('iseAlimOzet')
    cy.intercept('GET', '/api/ise-alim/ilanlar?*', {
      statusCode: 200,
      body: { content: [ILAN], totalElements: 1, totalPages: 1, number: 0, size: 20 }
    }).as('ilanListe')
    cy.intercept('GET', '/api/ise-alim/ilanlar/1', {
      statusCode: 200,
      body: {
        ilan: ILAN,
        basvurular: [BASVURU],
        istatistik: { basvuru: 5, mulakat: 3, teklif: 1, iseAlinan: 0 }
      }
    }).as('ilanDetay')
    cy.intercept('GET', '/api/ise-alim/basvurular?*', {
      statusCode: 200,
      body: { content: [BASVURU], totalElements: 1, totalPages: 1, number: 0, size: 20 }
    }).as('basvuruListe')
    cy.intercept('GET', '/api/ise-alim/basvurular/11', { statusCode: 200, body: basvuruDetay('MULAKAT', null) }).as(
      'basvuruDetay'
    )
    cy.intercept('GET', '/api/ise-alim/kullanicilar', { statusCode: 200, body: [{ id: 2, ad: 'Ayşe Yönetici' }] })
    cy.intercept('POST', '/api/ise-alim/basvurular/11/teklif', (req) => {
      req.reply({
        statusCode: 200,
        body: basvuruDetay('TEKLIF', { ...TEKLIF, ...req.body, id: 7, durum: 'HAZIRLANDI' })
      })
    }).as('teklifOlustur')
    cy.intercept('PATCH', '/api/ise-alim/teklifler/7/durum', (req) => {
      req.reply({
        statusCode: 200,
        body: basvuruDetay('TEKLIF', { ...TEKLIF, durum: req.body.durum })
      })
    }).as('teklifDurum')
    cy.intercept('POST', '/api/ise-alim/basvurular/11/ise-al', {
      statusCode: 200,
      body: { basvuruId: 11, personelId: 20, personelAd: 'Ali Veli', durum: 'ISE_ALINDI' }
    }).as('iseAl')

    cy.visit('/ise-alim')
    cy.wait('@iseAlimOzet')
    cy.wait('@ilanListe')
    cy.get('[data-test="ise-alim-kpi"]').should('contain', 'Açık İlan').and('contain', '20%')
    cy.get('[data-test="ilan-satir-1"]').should('contain', 'IL-001').and('contain', 'Satış Temsilcisi')

    cy.get('[data-test="ilan-detay-1"]').click()
    cy.wait('@ilanDetay')
    cy.get('[data-test="ilan-detay-dialog"]').should('contain', 'Satış Temsilcisi').and('contain', 'Ali Veli')
    cy.get('[data-test="ilan-detay-kapat"]').click()

    cy.get('[data-test="ise-alim-tab-basvurular"]').click()
    cy.wait('@basvuruListe')
    cy.get('[data-test="basvuru-satir-11"]').should('contain', 'Ali Veli').and('contain', 'Mülakat')
    cy.get('[data-test="basvuru-detay-11"]').click()
    cy.wait('@basvuruDetay')
    cy.get('[data-test="basvuru-detay-dialog"]').should('contain', 'Ali Veli').and('contain', 'Ayşe Yönetici')

    cy.get('[data-test="teklif-olustur"]').click()
    cy.get('[data-test="teklif-maas"] input').clear().type('50000')
    cy.get('[data-test="teklif-notlar"]').type('İyi şanslar')
    cy.get('[data-test="teklif-kaydet"]').click()
    cy.wait('@teklifOlustur').its('request.body').should((govde) => {
      expect(govde.maas).to.eq(50000)
      expect(govde.paraBirimi).to.eq('TRY')
      expect(govde.notlar).to.eq('İyi şanslar')
    })
    cy.get('[data-test="basvuru-teklif"]').should('contain', 'Hazırlandı')

    cy.get('[data-test="teklif-durum-GONDERILDI"]').click()
    cy.wait('@teklifDurum').its('request.body').should('deep.include', { durum: 'GONDERILDI' })

    cy.intercept('GET', '/api/ise-alim/basvurular/11', {
      statusCode: 200,
      body: basvuruDetay('TEKLIF', { ...TEKLIF, durum: 'GONDERILDI' })
    }).as('basvuruDetay2')
    cy.get('[data-test="basvuru-durum-ISE_ALINDI"]').click()
    cy.get('[data-test="ise-al-dialog"]').should('be.visible')
    cy.get('[data-test="ise-al-email"]').clear().type('ali@ornek.com')
    cy.get('[data-test="ise-al-kaydet"]').click()
    cy.wait('@iseAl').its('request.body').should((govde) => {
      expect(govde.rol).to.eq('USER')
      expect(govde.email).to.eq('ali@ornek.com')
    })
  })

  it('Performans: sablon agirlik dogrulamasi, degerlendirme kaydi ve tamamlama', () => {
    cy.girisYap()
    cy.intercept('GET', '/api/performans/ozet', { statusCode: 200, body: PERF_OZET }).as('perfOzet')
    cy.intercept('GET', '/api/performans/sablonlar?*', {
      statusCode: 200,
      body: { content: [SABLON], totalElements: 1, totalPages: 1, number: 0, size: 20 }
    }).as('sablonListe')
    cy.intercept('POST', '/api/performans/sablonlar', (req) => {
      req.reply({
        statusCode: 200,
        body: { sablon: { ...SABLON, ...req.body, id: 2 }, kriterler: KRITERLER }
      })
    }).as('sablonOlustur')
    cy.intercept('GET', '/api/performans/donemler?*', {
      statusCode: 200,
      body: { content: [DONEM], totalElements: 1, totalPages: 1, number: 0, size: 20 }
    }).as('donemListe')
    cy.intercept('GET', '/api/performans/donemler/4', {
      statusCode: 200,
      body: { donem: DONEM, degerlendirmeler: [DEGERLENDIRME] }
    }).as('donemDetay')
    cy.intercept('GET', '/api/performans/degerlendirmeler/9', {
      statusCode: 200,
      body: { degerlendirme: DEGERLENDIRME, kriterler: DETAY_KRITERLER }
    }).as('degerlendirme')
    cy.intercept('PUT', '/api/performans/degerlendirmeler/9', (req) => {
      req.reply({
        statusCode: 200,
        body: {
          degerlendirme: { ...DEGERLENDIRME, genelPuan: 4, genelYorum: req.body.genelYorum },
          kriterler: DETAY_KRITERLER.map((k) => ({ ...k, puan: 4 }))
        }
      })
    }).as('degerlendirmeKaydet')
    cy.intercept('PATCH', '/api/performans/degerlendirmeler/9/durum', (req) => {
      req.reply({
        statusCode: 200,
        body: {
          degerlendirme: { ...DEGERLENDIRME, durum: req.body.durum },
          kriterler: DETAY_KRITERLER.map((k) => ({ ...k, puan: 4 }))
        }
      })
    }).as('degerlendirmeDurum')

    cy.visit('/performans')
    cy.wait('@perfOzet')
    cy.wait('@sablonListe')
    cy.get('[data-test="performans-kpi"]').should('contain', 'Şablon').and('contain', 'Açık Dönem')
    cy.get('[data-test="sablon-satir-1"]').should('contain', 'Yıllık Değerlendirme')

    cy.get('[data-test="performans-yeni-sablon"]').click()
    cy.get('[data-test="sablon-ad"]').type('Çeyrek Değerlendirme')
    cy.get('[data-test="kriter-ad-0"]').type('İş Kalitesi')
    cy.get('[data-test="kriter-agirlik-0"] input').clear().type('40').blur()
    cy.get('[data-test="sablon-agirlik-toplam"]').should('contain', '40')
    cy.get('[data-test="sablon-agirlik-uyari"]').should('exist')
    cy.get('[data-test="sablon-kaydet"]').should('be.disabled')
    cy.get('[data-test="kriter-agirlik-0"] input').clear().type('100').blur()
    cy.get('[data-test="sablon-agirlik-uyari"]').should('not.exist')
    cy.get('[data-test="sablon-kaydet"]').click()
    cy.wait('@sablonOlustur').its('request.body').should((govde) => {
      expect(govde.ad).to.eq('Çeyrek Değerlendirme')
      expect(govde.kriterler[0]).to.include({ ad: 'İş Kalitesi', agirlik: 100 })
    })

    cy.get('[data-test="performans-tab-donemler"]').click()
    cy.wait('@donemListe')
    cy.get('[data-test="donem-satir-4"]').should('contain', 'DN-2026')
    cy.get('[data-test="donem-detay-4"]').click()
    cy.wait('@donemDetay')
    cy.get('[data-test="donem-degerlendirmeler"]').should('contain', 'Ali Veli')
    cy.get('[data-test="degerlendirme-ac-9"]').click()
    cy.wait('@degerlendirme')
    cy.get('[data-test="degerlendirme-dialog"]').should('contain', 'İş Kalitesi')
    cy.get('[data-test="degerlendirme-puan-0"] input').clear().type('4')
    cy.get('[data-test="degerlendirme-yorum-0"]').type('Başarılı')
    cy.get('[data-test="degerlendirme-genel-yorum"]').type('Genel olarak iyi')
    cy.get('[data-test="degerlendirme-kaydet"]').click()
    cy.wait('@degerlendirmeKaydet').its('request.body').should((govde) => {
      expect(govde.genelYorum).to.eq('Genel olarak iyi')
      expect(govde.puanlar[0]).to.include({ kriterId: 11, puan: 4, yorum: 'Başarılı' })
    })

    cy.get('[data-test="degerlendirme-tamamla"]').click()
    cy.get('[data-test="onay-onayla"]').click()
    cy.wait('@degerlendirmeDurum').its('request.body').should('deep.include', { durum: 'TAMAMLANDI' })
  })

  it('Ozluk: dosya detayi, belge ekleme, gorev tamamlama ve ayrilik islemi', () => {
    cy.girisYap()
    cy.intercept('GET', '/api/ozluk/ozet', { statusCode: 200, body: OZLUK_OZET }).as('ozlukOzet')
    cy.intercept('GET', '/api/ozluk/dosyalar?*', {
      statusCode: 200,
      body: { content: [DOSYA], totalElements: 1, totalPages: 1, number: 0, size: 20 }
    }).as('dosyaListe')
    cy.intercept('GET', '/api/ozluk/dosyalar/5', { statusCode: 200, body: dosyaDetay() }).as('dosyaDetay')
    cy.intercept('GET', '/api/ozluk/kullanicilar', { statusCode: 200, body: [{ id: 2, ad: 'Ayşe İK' }] })
    cy.intercept('POST', '/api/ozluk/dosyalar/5/belgeler', (req) => {
      req.reply({
        statusCode: 200,
        body: dosyaDetay({ belgeler: [BELGE, { ...BELGE, id: 22, tur: 'DIPLOMA', ad: req.body.ad }] })
      })
    }).as('belgeEkle')
    cy.intercept('PATCH', '/api/ozluk/gorevler/1/durum', (req) => {
      req.reply({
        statusCode: 200,
        body: dosyaDetay({ gorevler: [{ ...GOREV, durum: req.body.durum }] })
      })
    }).as('gorevDurum')
    cy.intercept('POST', '/api/ozluk/dosyalar/5/ayrilik', (req) => {
      req.reply({
        statusCode: 200,
        body: dosyaDetay({ dosya: { ...DOSYA_DETAY, durum: 'AYRILDI', cikisTarihi: req.body.cikisTarihi } })
      })
    }).as('ayrilik')

    cy.visit('/ozluk')
    cy.wait('@ozlukOzet')
    cy.wait('@dosyaListe')
    cy.get('[data-test="ozluk-kpi"]').should('contain', 'Aktif Dosya').and('contain', 'Eksik Belge')
    cy.get('[data-test="dosya-satir-5"]').should('contain', 'OZ-001').and('contain', 'Ali Veli')

    cy.get('[data-test="dosya-detay-5"]').click()
    cy.wait('@dosyaDetay')
    cy.get('[data-test="dosya-detay-dialog"]').should('contain', 'OZ-001').and('contain', 'Ali Veli')
    cy.get('[data-test="dosya-belgeler"]').should('contain', 'Kimlik fotokopisi')

    cy.get('[data-test="belge-ekle"]').click()
    cy.get('[data-test="belge-ad"]').type('Diploma')
    cy.get('[data-test="belge-dosya-adi"]').type('diploma.pdf')
    cy.get('[data-test="belge-kaydet"]').click()
    cy.wait('@belgeEkle').its('request.body').should((govde) => {
      expect(govde.tur).to.eq('KIMLIK')
      expect(govde.ad).to.eq('Diploma')
      expect(govde.dosyaAdi).to.eq('diploma.pdf')
    })
    cy.get('[data-test="dosya-belgeler"]').should('contain', 'Diploma')

    cy.get('[data-test="ozluk-detay-tab-gorevler"]').click()
    cy.get('[data-test="gorev-satir-1"]').should('contain', 'Oryantasyon')
    cy.get('[data-test="gorev-tamamla-1"]').click()
    cy.wait('@gorevDurum').its('request.body').should('deep.include', { durum: 'TAMAMLANDI' })

    cy.get('[data-test="ozluk-detay-tab-olaylar"]').click()
    cy.get('[data-test="dosya-olaylar"]').should('contain', 'Dosya oluşturuldu')

    cy.get('[data-test="dosya-ayrilik-btn"]').click()
    cy.get('[data-test="ayrilik-dialog"]').should('be.visible')
    cy.get('[data-test="ayrilik-aciklama"]').type('İstifa')
    cy.get('[data-test="ayrilik-kaydet"]').click()
    cy.wait('@ayrilik').its('request.body').should((govde) => {
      expect(govde.aciklama).to.eq('İstifa')
      expect(govde.cikisTarihi).to.be.a('string')
    })
  })

  it('Filo: arac olusturma, detay, yakit ekleme ve raporlar', () => {
    cy.girisYap()
    cy.intercept('GET', '/api/filo/ozet', { statusCode: 200, body: FILO_OZET }).as('filoOzet')
    cy.intercept('GET', '/api/filo/araclar?*', {
      statusCode: 200,
      body: { content: [ARAC], totalElements: 1, totalPages: 1, number: 0, size: 20 }
    }).as('aracListe')
    cy.intercept('GET', '/api/filo/araclar/3', { statusCode: 200, body: ARAC_DETAY }).as('aracDetay')
    cy.intercept('GET', '/api/filo/personeller*', { statusCode: 200, body: [{ id: 8, adSoyad: 'Ali Veli' }] })
    cy.intercept('POST', '/api/filo/araclar', (req) => {
      req.reply({ statusCode: 200, body: { ...ARAC, ...req.body, id: 9 } })
    }).as('aracOlustur')
    cy.intercept('POST', '/api/filo/yakitlar', (req) => {
      req.reply({ statusCode: 200, body: { ...YAKIT, ...req.body, id: 7 } })
    }).as('yakitOlustur')
    cy.intercept('GET', '/api/filo/yakitlar?*', {
      statusCode: 200,
      body: { content: [YAKIT], totalElements: 1, totalPages: 1, number: 0, size: 20 }
    }).as('yakitListe')
    cy.intercept('GET', '/api/filo/raporlar*', { statusCode: 200, body: FILO_RAPOR }).as('filoRapor')

    cy.visit('/filo')
    cy.wait('@filoOzet')
    cy.wait('@aracListe')
    cy.get('[data-test="filo-kpi"]').should('contain', 'Aktif Araç').and('contain', 'Bu Ay Gider')
    cy.get('[data-test="arac-satir-3"]').should('contain', '34 ABC 123').and('contain', 'Ali Veli')

    cy.get('[data-test="filo-yeni-arac"]').click()
    cy.get('[data-test="arac-plaka"]').type('34 XYZ 789')
    cy.get('[data-test="arac-marka"]').type('Toyota')
    cy.get('[data-test="arac-model"]').type('Corolla')
    cy.get('[data-test="arac-kaydet"]').click()
    cy.wait('@aracOlustur').its('request.body').should((govde) => {
      expect(govde.plaka).to.eq('34 XYZ 789')
      expect(govde.marka).to.eq('Toyota')
      expect(govde.model).to.eq('Corolla')
    })

    cy.get('[data-test="arac-detay-3"]').click()
    cy.wait('@aracDetay')
    cy.get('[data-test="arac-detay-dialog"]').should('contain', '34 ABC 123').and('contain', '7,2')
    cy.get('[data-test="arac-suruculer"]').should('contain', 'Ali Veli')

    cy.get('[data-test="arac-yakit-ekle"]').click()
    cy.get('[data-test="yakit-km"] input').clear().type('53000')
    cy.get('[data-test="yakit-litre"] input').clear().type('45')
    cy.get('[data-test="yakit-birim-fiyat"] input').clear().type('52')
    cy.get('[data-test="yakit-istasyon"]').type('Shell')
    cy.get('[data-test="yakit-kaydet"]').click()
    cy.wait('@yakitOlustur').its('request.body').should((govde) => {
      expect(govde.aracId).to.eq(3)
      expect(govde.km).to.eq(53000)
      expect(govde.litre).to.eq(45)
      expect(govde.birimFiyat).to.eq(52)
      expect(govde.istasyon).to.eq('Shell')
    })
    cy.get('[data-test="arac-detay-kapat"]').click()

    cy.get('[data-test="filo-tab-raporlar"]').click()
    cy.wait('@filoRapor')
    cy.get('[data-test="rapor-ozet"]').should('contain', '2.000,00')
    cy.get('[data-test="rapor-arac-tablo"]').should('contain', '34 ABC 123')
    cy.get('[data-test="rapor-aylik-tablo"]').should('contain', '12.2026')
  })
})
