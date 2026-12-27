describe('Kalite, Bakim ve PLM', () => {
  const KALITE_OZET = {
    planSayisi: 4,
    aktifPlan: 3,
    kayitSayisi: 12,
    uygunsuzKayit: 2,
    ncrAcik: 1,
    ncrToplam: 3,
    uygunOran: 83.3
  }
  const PLAN = {
    id: 1,
    planNo: 'KP-001',
    ad: 'Gelen Kalite Kontrol',
    aciklama: 'Giriş kontrolü',
    urunId: null,
    receteId: null,
    durum: 'AKTIF',
    noktaSayisi: 2,
    kayitSayisi: 5,
    olusturmaTarihi: '2026-12-01T10:00:00'
  }
  const PLAN_DETAY = {
    plan: PLAN,
    noktalar: [
      { id: 11, sira: 1, ad: 'Görsel kontrol', kontrolTuru: 'GORSEL', hedefDeger: null, toleransMin: null, toleransMax: null, birim: null, zorunlu: true },
      { id: 12, sira: 2, ad: 'Çap', kontrolTuru: 'OLCUM', hedefDeger: '10', toleransMin: 9.5, toleransMax: 10.5, birim: 'mm', zorunlu: true }
    ]
  }
  const KAYIT = {
    id: 5,
    planId: 1,
    planAd: 'Gelen Kalite Kontrol',
    noktaId: 12,
    noktaAd: 'Çap',
    uretimEmriId: null,
    lotNo: 'LOT-1',
    ornekAdet: 5,
    olcumDeger: 10.1,
    sonuc: 'UYGUN',
    aciklama: null,
    kaydedenAd: 'Admin',
    olusturmaTarihi: '2026-12-02T10:00:00'
  }
  const NCR = {
    id: 7,
    ncrNo: 'NCR-001',
    baslik: 'Yüzey çiziği',
    durum: 'ACIK',
    kaynak: 'URETIM',
    sorumluKullaniciId: 2,
    sorumluAd: 'Mehmet Usta',
    hedefTarih: '2026-12-20',
    kapanmaTarihi: null,
    olusturmaTarihi: '2026-12-05T09:00:00'
  }
  const NCR_DETAY = {
    ...NCR,
    aciklama: 'Detay açıklama',
    kokNeden: 'Kök neden',
    duzelticiFaaliyet: 'Düzeltici faaliyet',
    onleyiciFaaliyet: 'Önleyici faaliyet',
    uretimEmriId: 44,
    urunId: null,
    cariId: null
  }

  const BAKIM_OZET = {
    ekipmanSayisi: 5,
    aktifEkipman: 4,
    acikEmir: 2,
    gecikmisEmir: 1,
    arizaliEkipman: 1,
    buHaftaBakim: 3,
    toplamMaliyet: 12500
  }
  const EKIPMAN = {
    id: 3,
    ekipmanKodu: 'EKP-001',
    ad: 'CNC Torna',
    kategori: 'Tezgah',
    marka: 'Mazak',
    model: 'QT-200',
    seriNo: 'SN-1',
    lokasyon: 'Üretim A',
    durum: 'AKTIF',
    periyodikGun: 30,
    sonBakimTarihi: '2026-11-01',
    sonrakiBakimTarihi: '2026-12-01',
    bakimGecikti: true,
    sorumluKullaniciId: 2
  }
  const EMIR = {
    id: 10,
    emirNo: 'BE-1001',
    ekipmanId: 3,
    ekipmanAd: 'CNC Torna',
    tur: 'PERIYODIK',
    baslik: 'Aylık bakım',
    durum: 'ACIK',
    oncelik: 'NORMAL',
    planlananTarih: '2026-12-10',
    atananKullaniciId: 2,
    atananAd: 'Mehmet Usta',
    maliyet: 0,
    olusturmaTarihi: '2026-12-01T09:00:00'
  }
  const EMIR_DETAY = {
    emir: { ...EMIR, aciklama: 'Bakım detayı' },
    kalemler: [{ id: 1, tur: 'ISGUCU', aciklama: 'Bakım işçiliği', miktar: 2, birimFiyat: 500, toplam: 1000 }],
    ekipman: { id: 3, ekipmanKodu: 'EKP-001', ad: 'CNC Torna', seriNo: 'SN-1', lokasyon: 'Üretim A', durum: 'AKTIF', periyodikGun: 30, sonBakimTarihi: '2026-11-01', sonrakiBakimTarihi: '2026-12-01' }
  }
  const EMIR_DETAY_KALEMLI = {
    ...EMIR_DETAY,
    kalemler: [
      ...EMIR_DETAY.kalemler,
      { id: 2, tur: 'PARCA', aciklama: 'Rulman', miktar: 1, birimFiyat: 250, toplam: 250 }
    ]
  }

  const PLM_OZET = {
    revizyonSayisi: 3,
    aktifRevizyon: 1,
    talepAcik: 2,
    talepOnayda: 1,
    talepToplam: 5,
    dokumanSayisi: 4,
    yayindaDokuman: 2
  }
  const REVIZYON = {
    id: 1,
    urunId: 1,
    urunAd: 'Redüktör',
    revizyonKodu: 'REV-A',
    ad: 'İlk revizyon',
    durum: 'TASLAK',
    gecerlilikTarihi: '2027-01-01',
    kalemSayisi: 1,
    olusturmaTarihi: '2026-12-01T09:00:00'
  }
  const REVIZYON_DETAY = {
    revizyon: REVIZYON,
    kalemler: [{ id: 11, hammaddeId: 5, hammaddeAd: 'Çelik', aciklama: 'Gövde', miktar: 2, birim: 'kg', fireOrani: 5, sira: 1 }]
  }
  const TALEP = {
    id: 30,
    talepNo: 'ECR-001',
    baslik: 'Motor değişimi',
    durum: 'ONAYLANDI',
    oncelik: 'YUKSEK',
    kaynak: 'MUHENDISLIK',
    urunId: 1,
    urunAd: 'Redüktör',
    hedefTarih: '2027-02-01',
    olusturmaTarihi: '2026-12-03T09:00:00'
  }
  const TALEP_DETAY = {
    ...TALEP,
    aciklama: 'Talep açıklaması',
    mevcutRevizyonId: 1,
    hedefRevizyonId: 2,
    gerekce: 'Verimlilik artışı',
    etkiAnalizi: 'Üretim hattı etkilenir',
    sorumluKullaniciId: 2
  }
  const DOKUMAN = {
    id: 40,
    urunId: 1,
    urunAd: 'Redüktör',
    kod: 'DOK-001',
    ad: 'Montaj resmi',
    tip: 'TEKNIK_RESIM',
    versiyon: 1,
    durum: 'TASLAK',
    revizyonId: 1,
    belgeId: 100,
    oncekiDokumanId: null,
    aciklama: 'Montaj çizimi',
    olusturmaTarihi: '2026-12-04T09:00:00'
  }
  const DOKUMAN_V2 = { ...DOKUMAN, id: 41, versiyon: 2, ad: 'Montaj resmi v2', durum: 'TASLAK', oncekiDokumanId: 40 }
  const GECMIS = [DOKUMAN_V2, DOKUMAN]

  it('Kalite: plan detayi, kayit ekleme ve NCR durum gecisi', () => {
    cy.girisYap()
    cy.intercept('GET', '/api/kalite/ozet', { statusCode: 200, body: KALITE_OZET }).as('kaliteOzet')
    cy.intercept('GET', '/api/kalite/planlar?*', {
      statusCode: 200,
      body: { content: [PLAN], totalElements: 1, totalPages: 1, number: 0, size: 20 }
    }).as('planListe')
    cy.intercept('GET', '/api/kalite/planlar/1', { statusCode: 200, body: PLAN_DETAY }).as('planDetay')
    cy.intercept('GET', '/api/kalite/kayitlar?*', (req) => {
      const planId = req.query.planId
      req.reply({
        statusCode: 200,
        body: planId
          ? { content: [KAYIT], totalElements: 1, totalPages: 1, number: 0, size: 20 }
          : { content: [], totalElements: 0, totalPages: 0, number: 0, size: 20 }
      })
    }).as('kayitListe')
    cy.intercept('POST', '/api/kalite/kayitlar', (req) => {
      req.reply({ statusCode: 200, body: { ...KAYIT, id: 6, ...req.body } })
    }).as('kayitOlustur')
    cy.intercept('GET', '/api/kalite/ncr?*', {
      statusCode: 200,
      body: { content: [NCR], totalElements: 1, totalPages: 1, number: 0, size: 20 }
    }).as('ncrListe')
    cy.intercept('GET', '/api/kalite/ncr/7', { statusCode: 200, body: NCR_DETAY }).as('ncrDetay')
    cy.intercept('PATCH', '/api/kalite/ncr/7/durum', (req) => {
      req.reply({ statusCode: 200, body: { ...NCR_DETAY, durum: req.body.durum } })
    }).as('ncrDurum')
    cy.intercept('GET', '/api/kalite/kullanicilar', { statusCode: 200, body: [{ id: 2, ad: 'Mehmet Usta' }] })

    cy.visit('/kalite')
    cy.wait('@kaliteOzet')
    cy.wait('@planListe')
    cy.get('[data-test="kalite-kpi"]').should('contain', 'Uygunluk Oranı').and('contain', '83,3%')
    cy.get('[data-test="plan-satir-1"]').should('contain', 'KP-001').and('contain', 'Gelen Kalite Kontrol')

    cy.get('[data-test="plan-detay-1"]').click()
    cy.wait('@planDetay')
    cy.get('[data-test="plan-detay-dialog"]').should('contain', 'Gelen Kalite Kontrol')
    cy.get('[data-test="plan-noktalar"]').should('contain', 'Görsel kontrol').and('contain', '9.5 – 10.5')
    cy.get('[data-test="plan-detay-kapat"]').click()

    cy.get('[data-test="kalite-tab-kayitlar"]').click()
    cy.get('[data-test="kayit-liste-bos"]').should('exist')
    cy.get('[data-test="kalite-yeni-kayit"]').click()
    cy.get('[data-test="kayit-plan"]').click()
    cy.contains('[role="option"]', 'KP-001').click()
    cy.wait('@planDetay')
    cy.get('[data-test="kayit-nokta"]').click()
    cy.contains('[role="option"]', 'Çap').click()
    cy.get('[data-test="kayit-lot"]').type('LOT-CY')
    cy.get('[data-test="kayit-ornek"] input').clear().type('3')
    cy.get('[data-test="kayit-olcum"] input').clear().type('10')
    cy.get('[data-test="kayit-kaydet"]').click()
    cy.wait('@kayitOlustur').its('request.body').should((govde) => {
      expect(govde.planId).to.eq(1)
      expect(govde.noktaId).to.eq(12)
      expect(govde.lotNo).to.eq('LOT-CY')
      expect(govde.ornekAdet).to.eq(3)
      expect(govde.olcumDeger).to.eq(10)
    })

    cy.get('[data-test="kalite-tab-ncr"]').click()
    cy.wait('@ncrListe')
    cy.get('[data-test="ncr-satir-7"]').should('contain', 'NCR-001').and('contain', 'Yüzey çiziği')
    cy.get('[data-test="ncr-detay-7"]').click()
    cy.wait('@ncrDetay')
    cy.get('[data-test="ncr-detay-dialog"]').should('contain', 'Kök neden')
    cy.get('[data-test="ncr-durum-INCELEME"]').click()
    cy.wait('@ncrDurum').its('request.body').should('deep.include', { durum: 'INCELEME' })
  })

  it('Kalite: yeni kontrol plani olusturur', () => {
    cy.girisYap()
    cy.intercept('GET', '/api/kalite/ozet', { statusCode: 200, body: KALITE_OZET }).as('kaliteOzet')
    cy.intercept('GET', '/api/kalite/planlar?*', {
      statusCode: 200,
      body: { content: [PLAN], totalElements: 1, totalPages: 1, number: 0, size: 20 }
    }).as('planListe')
    cy.intercept('POST', '/api/kalite/planlar', (req) => {
      req.reply({
        statusCode: 200,
        body: { plan: { ...PLAN, ...req.body, id: 2, planNo: 'KP-002' }, noktalar: [] }
      })
    }).as('planOlustur')

    cy.visit('/kalite')
    cy.wait('@planListe')
    cy.get('[data-test="kalite-yeni-plan"]').click()
    cy.get('.p-dialog').should('be.visible')
    cy.wait(300)
    cy.get('[data-test="plan-ad"]').type('Yeni Kontrol Planı')
    cy.get('[data-test="nokta-ad-0"]').type('Çap kontrolü')
    cy.get('[data-test="nokta-tur-0"]').click()
    cy.contains('[role="option"]', 'Ölçüm').click()
    cy.get('[data-test="nokta-hedef-0"]').type('10')
    cy.get('[data-test="nokta-birim-0"]').type('mm')
    cy.get('[data-test="plan-kaydet"]').click()
    cy.wait('@planOlustur').its('request.body').should((govde) => {
      expect(govde.ad).to.eq('Yeni Kontrol Planı')
      expect(govde.noktalar).to.have.length(1)
      expect(govde.noktalar[0]).to.include({ ad: 'Çap kontrolü', kontrolTuru: 'OLCUM', hedefDeger: '10', birim: 'mm' })
    })
  })

  it('Bakim: ekipman detayi, emir kalem ekleme ve durum gecisi', () => {
    cy.girisYap()
    cy.intercept('GET', '/api/bakim/ozet', { statusCode: 200, body: BAKIM_OZET }).as('bakimOzet')
    cy.intercept('GET', '/api/bakim/ekipmanlar?*', {
      statusCode: 200,
      body: { content: [EKIPMAN], totalElements: 1, totalPages: 1, number: 0, size: 20 }
    }).as('ekipmanListe')
    cy.intercept('GET', '/api/bakim/ekipmanlar/3', {
      statusCode: 200,
      body: { ekipman: EKIPMAN, emirler: [EMIR], arizalar: [] }
    }).as('ekipmanDetay')
    cy.intercept('GET', '/api/bakim/emirler?*', {
      statusCode: 200,
      body: { content: [EMIR], totalElements: 1, totalPages: 1, number: 0, size: 20 }
    }).as('emirListe')
    cy.intercept('GET', '/api/bakim/emirler/10', { statusCode: 200, body: EMIR_DETAY }).as('emirDetay')
    cy.intercept('POST', '/api/bakim/emirler/10/kalemler', { statusCode: 200, body: EMIR_DETAY_KALEMLI }).as('kalemEkle')
    cy.intercept('PATCH', '/api/bakim/emirler/10/durum', (req) => {
      req.reply({
        statusCode: 200,
        body: { ...EMIR_DETAY, emir: { ...EMIR_DETAY.emir, durum: req.body.durum } }
      })
    }).as('emirDurum')
    cy.intercept('GET', '/api/bakim/kullanicilar', { statusCode: 200, body: [{ id: 2, ad: 'Mehmet Usta' }] })
    cy.intercept('GET', '/api/bakim/arizalar?*', { statusCode: 200, body: { content: [], totalElements: 0, totalPages: 0, number: 0, size: 20 } })

    cy.visit('/bakim')
    cy.wait('@bakimOzet')
    cy.wait('@ekipmanListe')
    cy.get('[data-test="bakim-kpi"]').should('contain', 'Ekipman').and('contain', 'Gecikmiş Emir')
    cy.get('[data-test="ekipman-satir-3"]').should('contain', 'EKP-001').and('contain', 'CNC Torna').and('contain', 'Gecikmiş')

    cy.get('[data-test="ekipman-detay-3"]').click()
    cy.wait('@ekipmanDetay')
    cy.get('[data-test="ekipman-detay-dialog"]').should('contain', 'CNC Torna')
    cy.get('[data-test="ekipman-emirler"]').should('contain', 'BE-1001')
    cy.get('[data-test="ekipman-detay-kapat"]').click()

    cy.get('[data-test="bakim-tab-emirler"]').click()
    cy.wait('@emirListe')
    cy.get('[data-test="emir-satir-10"]').should('contain', 'BE-1001').and('contain', 'Aylık bakım')
    cy.get('[data-test="emir-detay-10"]').click()
    cy.wait('@emirDetay')
    cy.get('[data-test="emir-detay-dialog"]').should('contain', 'Bakım işçiliği')
    cy.get('[data-test="emir-kalem-tur"]').click()
    cy.contains('[role="option"]', 'Parça').click()
    cy.get('[data-test="emir-kalem-aciklama"]').type('Rulman')
    cy.get('[data-test="emir-kalem-miktar"] input').clear().type('1')
    cy.get('[data-test="emir-kalem-fiyat"] input').clear().type('250')
    cy.get('[data-test="emir-kalem-ekle"]').click()
    cy.wait('@kalemEkle').its('request.body').should('deep.include', {
      tur: 'PARCA',
      aciklama: 'Rulman',
      miktar: 1,
      birimFiyat: 250
    })
    cy.get('[data-test="emir-kalemler"]').should('contain', 'Rulman')
    cy.get('[data-test="emir-durum-PLANLANDI"]').click()
    cy.wait('@emirDurum').its('request.body').should('deep.include', { durum: 'PLANLANDI' })
  })

  it('PLM: revizyon durumu, talep Uygula ve dokuman yeni versiyon', () => {
    cy.girisYap()
    cy.intercept('GET', '/api/plm/ozet', { statusCode: 200, body: PLM_OZET }).as('plmOzet')
    cy.intercept('GET', '/api/plm/urunler*', {
      statusCode: 200,
      body: [{ id: 1, ad: 'Redüktör', kod: 'URN-001' }]
    }).as('urunler')
    cy.intercept('GET', '/api/plm/revizyonlar?*', {
      statusCode: 200,
      body: { content: [REVIZYON], totalElements: 1, totalPages: 1, number: 0, size: 20 }
    }).as('revizyonListe')
    cy.intercept('GET', '/api/plm/revizyonlar/1', { statusCode: 200, body: REVIZYON_DETAY }).as('revizyonDetay')
    cy.intercept('PATCH', '/api/plm/revizyonlar/1/durum', (req) => {
      req.reply({ statusCode: 200, body: { revizyon: { ...REVIZYON, durum: req.body.durum }, kalemler: REVIZYON_DETAY.kalemler } })
    }).as('revizyonDurum')
    cy.intercept('GET', '/api/plm/talepler?*', {
      statusCode: 200,
      body: { content: [TALEP], totalElements: 1, totalPages: 1, number: 0, size: 20 }
    }).as('talepListe')
    cy.intercept('GET', '/api/plm/talepler/30', { statusCode: 200, body: TALEP_DETAY }).as('talepDetay')
    cy.intercept('PATCH', '/api/plm/talepler/30/durum', (req) => {
      req.reply({ statusCode: 200, body: { ...TALEP_DETAY, durum: req.body.durum } })
    }).as('talepDurum')
    cy.intercept('GET', '/api/plm/dokumanlar?*', {
      statusCode: 200,
      body: { content: [DOKUMAN], totalElements: 1, totalPages: 1, number: 0, size: 20 }
    }).as('dokumanListe')
    cy.intercept('GET', '/api/plm/dokumanlar/40', { statusCode: 200, body: DOKUMAN }).as('dokumanDetay')
    cy.intercept('GET', '/api/plm/dokumanlar/40/gecmis', { statusCode: 200, body: GECMIS }).as('dokumanGecmis')
    cy.intercept('POST', '/api/plm/dokumanlar/40/yeni-versiyon', { statusCode: 200, body: DOKUMAN_V2 }).as('yeniVersiyon')
    cy.intercept('GET', '/api/plm/dokumanlar/41/gecmis', { statusCode: 200, body: GECMIS }).as('dokumanGecmis2')
    cy.intercept('GET', '/api/plm/kullanicilar', { statusCode: 200, body: [{ id: 2, ad: 'Mehmet Mühendis' }] })

    cy.visit('/plm')
    cy.wait('@plmOzet')
    cy.wait('@revizyonListe')
    cy.get('[data-test="plm-kpi"]').should('contain', 'Revizyon').and('contain', 'Yayında Doküman')
    cy.get('[data-test="revizyon-satir-1"]').should('contain', 'REV-A').and('contain', 'Redüktör')

    cy.get('[data-test="revizyon-detay-1"]').click()
    cy.wait('@revizyonDetay')
    cy.get('[data-test="revizyon-detay-dialog"]').should('contain', 'REV-A')
    cy.get('[data-test="revizyon-bom"]').should('contain', 'Çelik')
    cy.get('[data-test="revizyon-durum-ONAYDA"]').click()
    cy.wait('@revizyonDurum').its('request.body').should('deep.include', { durum: 'ONAYDA' })
    cy.get('[data-test="revizyon-detay-kapat"]').click()

    cy.get('[data-test="plm-tab-talepler"]').click()
    cy.wait('@talepListe')
    cy.get('[data-test="talep-satir-30"]').should('contain', 'ECR-001').and('contain', 'Motor değişimi')
    cy.get('[data-test="talep-detay-30"]').click()
    cy.wait('@talepDetay')
    cy.get('[data-test="talep-detay-dialog"]').should('contain', 'Verimlilik artışı')
    cy.get('[data-test="talep-durum-UYGULANDI"]').click()
    cy.get('[data-test="onay-onayla"]').click()
    cy.wait('@talepDurum').its('request.body').should('deep.include', { durum: 'UYGULANDI' })
    cy.get('[data-test="talep-detay-kapat"]').click()

    cy.get('[data-test="plm-tab-dokumanlar"]').click()
    cy.wait('@dokumanListe')
    cy.get('[data-test="dokuman-satir-40"]').should('contain', 'DOK-001').and('contain', 'Montaj resmi')
    cy.get('[data-test="dokuman-detay-40"]').click()
    cy.wait('@dokumanDetay')
    cy.wait('@dokumanGecmis')
    cy.get('[data-test="dokuman-detay-dialog"]').should('contain', 'Montaj resmi')
    cy.get('[data-test="dokuman-gecmis"]').should('contain', 'Montaj resmi v2')

    cy.get('[data-test="dokuman-yeni-versiyon"]').click()
    cy.get('[data-test="versiyon-ad"]').clear().type('Montaj resmi v2')
    cy.get('[data-test="versiyon-belge"] input').clear().type('101')
    cy.get('[data-test="versiyon-aciklama"]').type('Revize edildi')
    cy.get('[data-test="versiyon-kaydet"]').click()
    cy.wait('@yeniVersiyon').its('request.body').should((govde) => {
      expect(govde).to.include({ ad: 'Montaj resmi v2', belgeId: 101, aciklama: 'Revize edildi' })
    })
    cy.wait('@dokumanGecmis2')
    cy.get('[data-test="dokuman-detay-dialog"]').should('contain', 'Montaj resmi v2')
  })
})
