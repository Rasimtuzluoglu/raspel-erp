describe('Abonelikler ve Pazarlama', () => {
  const ABONELIK = {
    id: 10,
    aboneNo: 'AB-1001',
    cariId: 5,
    cariAd: 'Acme Ltd.',
    planId: 1,
    planAd: 'Pro Plan',
    baslangicTarihi: '2026-01-01',
    bitisTarihi: null,
    sonrakiFaturaTarihi: '2027-01-01',
    durum: 'AKTIF',
    otomatikYenile: true,
    fiyat: 1500,
    periyot: 'AYLIK',
    kdvOrani: 20,
    paraBirimi: 'TRY',
    notlar: null,
    olusturmaTarihi: '2026-01-01T09:00:00'
  }
  const PLAN = {
    id: 1,
    ad: 'Pro Plan',
    aciklama: 'Profesyonel paket',
    tutar: 1500,
    paraBirimi: 'TRY',
    periyot: 'AYLIK',
    kdvOrani: 20,
    aktif: true,
    aboneSayisi: 8
  }
  const SABLON = {
    id: 1,
    ad: 'Kis Sablonu',
    tur: 'EPOSTA',
    konu: 'Kis firsatlari',
    icerik: 'Merhaba',
    aktif: true,
    guncellemeTarihi: '2026-12-01T09:00:00'
  }
  const SEGMENT = {
    id: 2,
    ad: 'Aktif Cariler',
    aciklama: 'Son 90 gun aktif',
    minBakiye: 100,
    maxBakiye: null,
    il: 'Istanbul',
    etiket: null,
    epostaAlici: 3,
    smsAlici: 2
  }
  const KAMPANYA = {
    id: 1,
    ad: 'Kis Kampanyasi',
    tur: 'EPOSTA',
    sablonId: 1,
    sablonAd: 'Kis Sablonu',
    segmentId: 2,
    segmentAd: 'Aktif Cariler',
    konu: 'Kis firsatlari',
    icerik: 'Merhaba',
    planlananTarih: null,
    durum: 'TASLAK',
    toplamAlici: 10,
    gonderilen: 0,
    hataSayisi: 0,
    hataMesaji: null,
    olusturmaTarihi: '2026-12-01T09:00:00',
    guncellemeTarihi: '2026-12-01T09:00:00'
  }
  const IZIN = {
    cariId: 5,
    ad: 'Ayse Yilmaz',
    email: 'ayse@ornek.com',
    telefon: '05551112233',
    onay: false,
    iysOnayi: false,
    aboneliktenCikti: false,
    guncellemeTarihi: '2026-12-01T09:00:00'
  }

  const pazarlamaMocklari = () => {
    cy.intercept('GET', '/api/pazarlama/kampanyalar?*', {
      statusCode: 200,
      body: { content: [KAMPANYA], totalElements: 1, totalPages: 1, number: 0, size: 20 }
    }).as('kampanyalar')
    cy.intercept('GET', '/api/pazarlama/sablonlar*', { statusCode: 200, body: [SABLON] }).as('sablonlar')
    cy.intercept('GET', '/api/pazarlama/segmentler', { statusCode: 200, body: [SEGMENT] }).as('segmentler')
  }

  it('Abonelikler: KPI, liste ve plan sekmesi gorunur', () => {
    cy.girisYap()
    cy.intercept('GET', '/api/abonelikler/ozet', {
      statusCode: 200,
      body: {
        aktif: 12,
        duraklatilan: 1,
        iptal: 2,
        planSayisi: 2,
        mrr: 45000,
        yillikGelir: 540000,
        yaklasan30: 5,
        buAyFatura: 4,
        buAyTutar: 38000
      }
    }).as('abonelikOzet')
    cy.intercept('GET', '/api/abonelikler/planlar', { statusCode: 200, body: [PLAN] }).as('abonelikPlanlar')
    cy.intercept('GET', '/api/abonelikler/abonelikler?*', {
      statusCode: 200,
      body: { content: [ABONELIK], totalElements: 1, totalPages: 1, number: 0, size: 20 }
    }).as('abonelikListe')

    cy.visit('/abonelikler')
    cy.wait('@abonelikOzet')
    cy.wait('@abonelikListe')
    cy.get('[data-test="abonelik-kpi"]').should('contain', 'Aktif Abonelik').and('contain', '12')
    cy.get('[data-test="abonelik-satir-10"]').should('contain', 'AB-1001').and('contain', 'Acme Ltd.')
    cy.get('[data-test="abonelik-tab-planlar"]').click()
    cy.get('[data-test="plan-kart-1"]').should('contain', 'Pro Plan').and('contain', 'KDV')
  })

  it('Pazarlama: yeni kampanya olusturur', () => {
    cy.girisYap()
    pazarlamaMocklari()
    cy.intercept('POST', '/api/pazarlama/kampanyalar', (req) => {
      req.reply({
        statusCode: 200,
        body: { ...KAMPANYA, ...req.body, id: 2, durum: 'TASLAK' }
      })
    }).as('kampanyaOlustur')

    cy.visit('/pazarlama')
    cy.wait('@kampanyalar')
    cy.wait('@sablonlar')
    cy.wait('@segmentler')
    cy.get('[data-test="kampanya-listesi"]').should('contain', 'Kis Kampanyasi')
    cy.get('[data-test="kampanya-yeni"]').click()
    cy.get('.p-dialog').should('be.visible')
    cy.wait(300)
    cy.get('[data-test="kampanya-ad"]').click().type('Yeni Kampanya').should('have.value', 'Yeni Kampanya')
    cy.get('[data-test="kampanya-segment"]').click()
    cy.contains('[role="option"]', 'Aktif Cariler').click()
    cy.get('[data-test="kampanya-konu"]').type('Yeni firsat').should('have.value', 'Yeni firsat')
    cy.get('[data-test="kampanya-icerik"]').type('Merhaba dunya').should('have.value', 'Merhaba dunya')
    cy.get('[data-test="kampanya-degisken-ad"]').click()
    cy.get('[data-test="kampanya-kaydet"]').click()
    cy.wait('@kampanyaOlustur').its('request.body').should((govde) => {
      expect(govde).to.include({ ad: 'Yeni Kampanya', tur: 'EPOSTA', segmentId: 2, konu: 'Yeni firsat' })
      expect(govde.icerik).to.contain('Merhaba dunya')
      expect(govde.icerik).to.contain('{{ad}}')
    })
  })

  it('Pazarlama: saglayici yoksa gonderim hatasini gosterir', () => {
    cy.girisYap()
    pazarlamaMocklari()
    cy.intercept('POST', '/api/pazarlama/kampanyalar/1/gonder', {
      statusCode: 200,
      body: { ...KAMPANYA, durum: 'HATA', hataMesaji: 'E-posta sağlayıcısı yapılandırılmadı' }
    }).as('kampanyaGonder')

    cy.visit('/pazarlama')
    cy.wait('@kampanyalar')
    cy.get('[data-test="kampanya-gonder-1"]').click()
    cy.get('[data-test="onay-onayla"]').click()
    cy.wait('@kampanyaGonder')
    cy.get('[data-test="kampanya-hata-kutu"]')
      .should('be.visible')
      .and('contain', 'E-posta sağlayıcısı yapılandırılmadı')
  })

  it('Pazarlama: izin sekmesinde onay degisikligini kaydeder', () => {
    cy.girisYap()
    pazarlamaMocklari()
    cy.intercept('GET', '/api/pazarlama/izinler?*', {
      statusCode: 200,
      body: { content: [IZIN], totalElements: 1, totalPages: 1, number: 0, size: 20 }
    }).as('izinler')
    cy.intercept('PUT', '/api/pazarlama/izinler/5', (req) => {
      req.reply({
        statusCode: 200,
        body: { cariId: 5, ...req.body, aboneliktenCikti: false }
      })
    }).as('izinGuncelle')

    cy.visit('/pazarlama')
    cy.get('[data-test="pazarlama-tab-izinler"]').click()
    cy.wait('@izinler')
    cy.get('[data-test="izin-aciklama"]').should('contain', 'İYS')
    cy.get('[data-test="izin-satir-5"]').should('contain', 'Ayse Yilmaz')
    cy.get('[data-test="izin-kaydet-5"]').should('be.disabled')
    cy.get('[data-test="izin-onay-5"] input[type="checkbox"]').check({ force: true })
    cy.get('[data-test="izin-kaydet-5"]').should('not.be.disabled').click()
    cy.wait('@izinGuncelle').its('request.body').should('deep.include', { onay: true, iysOnayi: false })
  })
})
