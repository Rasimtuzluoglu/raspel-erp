describe('Ozel Alanlar ve Otomasyon', () => {
  const VARLIK_TURLERI = [
    { kod: 'CARI', ad: 'Cari Hesap' },
    { kod: 'STOK', ad: 'Stok' },
    { kod: 'FATURA', ad: 'Fatura' },
    { kod: 'PERSONEL', ad: 'Personel' },
    { kod: 'PROJE', ad: 'Proje' },
    { kod: 'SIPARIS', ad: 'Sipariş' },
    { kod: 'GOREV', ad: 'Görev' }
  ]
  const OA_OZET = {
    varlikTuruSayisi: 7,
    alanSayisi: 2,
    aktifAlan: 2,
    degerSayisi: 5,
    formDuzeniSayisi: 1
  }
  const ALAN = {
    id: 1,
    varlikTuru: 'CARI',
    alanKodu: 'vergi_no',
    etiket: 'Vergi No',
    alanTipi: 'METIN',
    zorunlu: true,
    varsayilanDeger: null,
    secenekler: null,
    dogrulama: { min: 5 },
    sira: 1,
    aktif: true
  }
  const DEGER_YANIT = {
    varlikTuru: 'CARI',
    kayitId: 42,
    alanlar: [
      {
        alanId: 1,
        alanKodu: 'vergi_no',
        etiket: 'Vergi No',
        alanTipi: 'METIN',
        zorunlu: true,
        secenekler: null,
        dogrulama: { min: 5 },
        deger: '12345'
      }
    ]
  }

  const OT_OZET = {
    toplamKural: 4,
    aktifKural: 3,
    pasifKural: 1,
    bekleyenOlay: 2,
    islenenOlay: 10,
    hataOlay: 1,
    toplamCalisma: 20,
    son24SaatCalisma: 5,
    basariliCalisma: 18,
    hataliCalisma: 2
  }
  const KURAL = {
    id: 7,
    kuralNo: 'OT-001',
    ad: 'Vadesi Gecen Fatura',
    aciklama: 'Gecikmis faturalar icin bildirim',
    varlikTuru: 'FATURA',
    olay: 'GUNCELLENDI',
    durum: 'AKTIF',
    oncelik: 100,
    kosulSayisi: 1,
    aksiyonSayisi: 1,
    olusturmaTarihi: '2026-12-01T09:00:00',
    guncellemeTarihi: null
  }
  const KOSUL_DETAYLARI = [
    { alan: 'tutar', operator: 'BUYUK', beklenen: '1000', gercek: '5000', sonuc: true }
  ]
  const DENE_SONUCU = {
    kuralId: 7,
    kuralAd: KURAL.ad,
    kayitId: 5,
    olay: 'GUNCELLENDI',
    kosulSonucu: true,
    kosulDetaylari: KOSUL_DETAYLARI,
    simuleAksiyonlar: [
      { tip: 'BILDIRIM_OLUSTUR', hedef: 'Ayşe Yönetici', mesaj: 'Vadesi gecti', simule: true }
    ],
    calismaId: 21
  }
  const OLAY = {
    id: 31,
    olayTuru: 'FATURA',
    varlikTuru: 'FATURA',
    kayitId: 5,
    olay: 'GUNCELLENDI',
    durum: 'BEKLIYOR',
    idempotencyKey: 'abc1234567890',
    derinlik: 0,
    denemeSayisi: 0,
    hataMesaji: null,
    olusturmaTarihi: '2026-12-20T09:00:00',
    islemeTarihi: null
  }
  const OLAY_DETAY = {
    olay: { ...OLAY, veri: { tutar: 5000 } },
    calismalar: [
      {
        id: 21,
        kuralId: 7,
        kuralAd: KURAL.ad,
        mod: 'DRY_RUN',
        durum: 'TAMAMLANDI',
        derinlik: 0,
        idempotencyKey: 'x',
        hataMesaji: null,
        sonuc: DENE_SONUCU,
        olusturmaTarihi: '2026-12-20T09:00:00'
      }
    ]
  }
  const CALISMA = {
    id: 21,
    kuralId: 7,
    kuralAd: KURAL.ad,
    tetikleyiciVarlik: 'FATURA',
    kayitId: 5,
    olay: 'GUNCELLENDI',
    mod: 'CANLI',
    durum: 'TAMAMLANDI',
    derinlik: 0,
    idempotencyKey: 'x',
    hataMesaji: null,
    baslangicTarihi: '2026-12-20T09:00:00.000',
    bitisTarihi: '2026-12-20T09:00:00.250',
    olusturmaTarihi: '2026-12-20T09:00:00'
  }
  const CALISMA_DETAY = {
    calisma: {
      ...CALISMA,
      olayId: 31,
      tetikleyiciVeri: { tutar: 5000 },
      sonuc: {
        kosulSonucu: true,
        kosulDetaylari: KOSUL_DETAYLARI,
        aksiyonSonuclari: [
          {
            tip: 'BILDIRIM_OLUSTUR',
            hedef: 'Ayşe Yönetici',
            basarili: true,
            mesaj: 'Bildirim olusturuldu',
            referansId: 99
          }
        ]
      },
      olusturanKullaniciId: 1
    },
    loglar: [
      {
        id: 1,
        aksiyonTip: 'BILDIRIM_OLUSTUR',
        hedef: 'Ayşe Yönetici',
        basarili: true,
        mesaj: 'Bildirim olusturuldu',
        olusturmaTarihi: '2026-12-20T09:00:00'
      }
    ]
  }

  it('Ozel Alanlar: alan olusturur ve kayit degerlerini getirip kaydeder', () => {
    cy.girisYap()
    cy.intercept('GET', '/api/ozel-alanlar/ozet', { statusCode: 200, body: OA_OZET }).as('oaOzet')
    cy.intercept('GET', '/api/ozel-alanlar/varlik-turleri', { statusCode: 200, body: VARLIK_TURLERI })
    cy.intercept('GET', '/api/ozel-alanlar/alanlar?*', { statusCode: 200, body: [ALAN] }).as('alanListe')
    cy.intercept('POST', '/api/ozel-alanlar/alanlar', (req) => {
      req.reply({
        statusCode: 200,
        body: { ...ALAN, ...req.body, id: 9, olusturmaTarihi: '2026-12-20T09:00:00' }
      })
    }).as('alanOlustur')
    cy.intercept('GET', '/api/ozel-alanlar/degerler?*', { statusCode: 200, body: DEGER_YANIT }).as('degerler')
    cy.intercept('PUT', '/api/ozel-alanlar/degerler', (req) => {
      req.reply({
        statusCode: 200,
        body: {
          ...DEGER_YANIT,
          alanlar: DEGER_YANIT.alanlar.map((a) => ({
            ...a,
            deger: req.body.degerler[a.alanKodu] ?? null
          }))
        }
      })
    }).as('degerKaydet')

    cy.visit('/ozel-alanlar')
    cy.wait('@oaOzet')
    cy.wait('@alanListe')
    cy.get('[data-test="ozel-alan-kpi"]').should('contain', 'Alan Sayısı').and('contain', 'Aktif Alan')
    cy.get('[data-test="ozel-alan-satir-1"]').should('contain', 'Vergi No').and('contain', 'vergi_no')

    cy.get('[data-test="ozel-alan-yeni"]').click()
    cy.get('[data-test="alan-etiket"]').type('Vergi Numarası')
    cy.get('[data-test="alan-kodu"]').should('have.value', 'vergi_numarasi')
    cy.get('[data-test="ozel-alan-kaydet"]').click()
    cy.wait('@alanOlustur').its('request.body').should((govde) => {
      expect(govde.varlikTuru).to.eq('CARI')
      expect(govde.alanKodu).to.eq('vergi_numarasi')
      expect(govde.etiket).to.eq('Vergi Numarası')
      expect(govde.alanTipi).to.eq('METIN')
    })
    cy.get('[data-test="ozel-alan-form-dialog"]').should('not.exist')

    cy.get('[data-test="ozel-alan-tab-degerler"]').click()
    cy.get('[data-test="deger-kayit-id"]').type('42')
    cy.get('[data-test="deger-getir"]').click()
    cy.wait('@degerler').its('request.query').should((q) => {
      expect(q.varlikTuru).to.eq('CARI')
      expect(q.kayitId).to.eq('42')
    })
    cy.get('[data-test="deger-vergi_no"]').should('have.value', '12345')
    cy.get('[data-test="deger-vergi_no"]').clear().type('99999')
    cy.get('[data-test="deger-kaydet"]').click()
    cy.wait('@degerKaydet').its('request.body').should((govde) => {
      expect(govde.varlikTuru).to.eq('CARI')
      expect(govde.kayitId).to.eq('42')
      expect(govde.degerler.vergi_no).to.eq('99999')
    })
    cy.get('.p-toast-message').should('contain', 'Değerler kaydedildi')
  })

  it('Ozel Alanlar: form duzeni bolumu ekler, kaydeder ve varsayilana doner', () => {
    cy.girisYap()
    cy.intercept('GET', '/api/ozel-alanlar/ozet', { statusCode: 200, body: OA_OZET }).as('oaOzet')
    cy.intercept('GET', '/api/ozel-alanlar/varlik-turleri', { statusCode: 200, body: VARLIK_TURLERI })
    cy.intercept('GET', '/api/ozel-alanlar/alanlar?*', { statusCode: 200, body: [ALAN] }).as('alanListe')
    cy.intercept('GET', '/api/ozel-alanlar/form-duzeni?*', {
      statusCode: 200,
      body: { varlikTuru: 'CARI', bolumler: [], varsayilan: true }
    }).as('formDuzeni')
    cy.intercept('PUT', '/api/ozel-alanlar/form-duzeni', (req) => {
      req.reply({
        statusCode: 200,
        body: { varlikTuru: req.body.varlikTuru, bolumler: req.body.bolumler, varsayilan: false }
      })
    }).as('formDuzeniKaydet')
    cy.intercept('DELETE', '/api/ozel-alanlar/form-duzeni?*', {
      statusCode: 200,
      body: { varlikTuru: 'CARI', bolumler: [], varsayilan: true }
    }).as('formDuzeniSifirla')

    cy.visit('/ozel-alanlar')
    cy.wait('@alanListe')
    cy.get('[data-test="ozel-alan-tab-formDuzeni"]').click()
    cy.wait('@formDuzeni')
    cy.get('[data-test="form-duzeni-varsayilan-not"]').should('contain', 'Varsayılan düzen kullanılıyor')
    cy.get('[data-test="kullanilabilir-alanlar"]').should('contain', 'Vergi No')

    cy.get('[data-test="form-bolum-ekle"]').click()
    cy.get('[data-test="form-bolum-baslik-0"]').type('Vergi Bilgileri')
    cy.get('[data-test="form-bolum-secim-0"]').click()
    cy.get('.p-select-option').contains('Vergi No').click()
    cy.get('[data-test="form-bolum-alan-ekle-0"]').click()
    cy.get('[data-test="form-bolum-alan-0-vergi_no"]').should('contain', 'Vergi No')
    cy.get('[data-test="form-duzeni-kaydet"]').click()
    cy.wait('@formDuzeniKaydet').its('request.body').should((govde) => {
      expect(govde.varlikTuru).to.eq('CARI')
      expect(govde.bolumler).to.have.length(1)
      expect(govde.bolumler[0].baslik).to.eq('Vergi Bilgileri')
      expect(govde.bolumler[0].alanKodlari).to.deep.eq(['vergi_no'])
    })
    cy.get('[data-test="form-duzeni-varsayilan-not"]').should('not.exist')

    cy.get('[data-test="form-duzeni-sifirla"]').click()
    cy.get('[data-test="onay-onayla"]').click()
    cy.wait('@formDuzeniSifirla')
    cy.get('[data-test="form-duzeni-varsayilan-not"]').should('be.visible')
  })

  it('Otomasyon: kural olusturur, dry-run calistirir ve kuyrugu isler', () => {
    cy.girisYap()
    cy.intercept('GET', '/api/otomasyon/ozet', { statusCode: 200, body: OT_OZET }).as('otOzet')
    cy.intercept('GET', '/api/otomasyon/kurallar?*', {
      statusCode: 200,
      body: { content: [KURAL], totalElements: 1, totalPages: 1, number: 0, size: 20 }
    }).as('kuralListe')
    cy.intercept('GET', '/api/otomasyon/kullanicilar', {
      statusCode: 200,
      body: [
        { id: 1, ad: 'Admin' },
        { id: 3, ad: 'Ayşe Yönetici' }
      ]
    }).as('kullanicilar')
    cy.intercept('POST', '/api/otomasyon/kurallar', (req) => {
      req.reply({
        statusCode: 200,
        body: { ...KURAL, ...req.body, id: 8, kuralNo: 'OT-002' }
      })
    }).as('kuralOlustur')
    cy.intercept('POST', '/api/otomasyon/kurallar/7/dene', { statusCode: 200, body: DENE_SONUCU }).as('kuralDene')
    cy.intercept('POST', '/api/otomasyon/olaylar/isle', {
      statusCode: 200,
      body: { islenen: 3, basarili: 2, hatali: 1, atlanan: 0, olaylar: [] }
    }).as('kuyrukIsle')

    cy.visit('/otomasyon')
    cy.wait('@otOzet')
    cy.wait('@kuralListe')
    cy.get('[data-test="otomasyon-kpi"]').should('contain', 'Toplam Kural').and('contain', 'Bekleyen Olay')
    cy.get('[data-test="kural-satir-7"]').should('contain', 'OT-001').and('contain', 'Vadesi Gecen Fatura')

    cy.get('[data-test="kural-dene-7"]').click()
    cy.get('[data-test="dene-kayit-id"]').type('5')
    cy.get('[data-test="dene-veri"]').type('{"tutar": 5000}', { parseSpecialCharSequences: false })
    cy.get('[data-test="dene-calistir"]').click()
    cy.wait('@kuralDene').its('request.body').should((govde) => {
      expect(govde.kayitId).to.eq('5')
      expect(govde.veri).to.deep.eq({ tutar: 5000 })
    })
    cy.get('[data-test="dene-sonuc"]').should('contain', 'Kural tetiklenir').and('contain', 'Uygun')
    cy.get('[data-test="dene-kosul-tablo"]').should('contain', 'tutar').and('contain', 'Büyük')
    cy.get('[data-test="dene-aksiyonlar"]').should('contain', 'Bildirim Oluştur').and('contain', 'Simülasyon')
    cy.get('[data-test="dene-kapat"]').click()

    cy.get('[data-test="otomasyon-yeni-kural"]').click()
    cy.get('[data-test="kural-ad"]').type('Vade Hatirlatmasi')
    cy.get('[data-test="kural-varlik-turu"]').click()
    cy.contains('.p-select-option', 'Fatura').click()
    cy.get('[data-test="kural-olay"]').click()
    cy.contains('.p-select-option', 'Güncellendi').click()
    cy.get('[data-test="kosul-ekle"]').click()
    cy.get('[data-test="kosul-alan-0"]').type('tutar')
    cy.get('[data-test="kosul-operator-0"]').click()
    cy.get('.p-select-option').contains(/^Büyük$/).click()
    cy.get('[data-test="kosul-deger-0"]').type('1000')
    cy.get('[data-test="aksiyon-kullanici-0"]').click()
    cy.contains('.p-select-option', 'Ayşe Yönetici').click()
    cy.get('[data-test="aksiyon-baslik-0"]').type('Vade')
    cy.get('[data-test="aksiyon-mesaj-0"]').type('Vadesi gecti')
    cy.get('[data-test="kural-kaydet"]').click()
    cy.wait('@kuralOlustur').its('request.body').should((govde) => {
      expect(govde.ad).to.eq('Vade Hatirlatmasi')
      expect(govde.varlikTuru).to.eq('FATURA')
      expect(govde.olay).to.eq('GUNCELLENDI')
      expect(govde.kosullar[0]).to.include({ alan: 'tutar', operator: 'BUYUK', deger: '1000' })
      expect(govde.aksiyonlar[0]).to.include({
        tip: 'BILDIRIM_OLUSTUR',
        kullaniciId: 3,
        baslik: 'Vade',
        mesaj: 'Vadesi gecti'
      })
    })
    cy.get('[data-test="kural-form-dialog"]').should('not.exist')

    cy.get('[data-test="otomasyon-kuyruk-isle"]').click()
    cy.wait('@kuyrukIsle').its('request.body').should('deep.eq', {})
    cy.get('.p-toast-message').should(
      'contain',
      '3 olay işlendi (2 başarılı, 1 hatalı, 0 atlandı)'
    )
  })

  it('Otomasyon: olay yayinlar, olay detayini ve calisma gecmisini inceler', () => {
    cy.girisYap()
    cy.intercept('GET', '/api/otomasyon/ozet', { statusCode: 200, body: OT_OZET }).as('otOzet')
    cy.intercept('GET', '/api/otomasyon/kurallar?*', {
      statusCode: 200,
      body: { content: [KURAL], totalElements: 1, totalPages: 1, number: 0, size: 20 }
    }).as('kuralListe')
    cy.intercept('GET', '/api/otomasyon/kullanicilar', { statusCode: 200, body: [{ id: 3, ad: 'Ayşe Yönetici' }] })
    cy.intercept('GET', '/api/otomasyon/olaylar?*', {
      statusCode: 200,
      body: { content: [OLAY], totalElements: 1, totalPages: 1, number: 0, size: 20 }
    }).as('olayListe')
    cy.intercept('POST', '/api/otomasyon/olaylar', {
      statusCode: 200,
      body: { olayId: 32, durum: 'BEKLIYOR', mevcutMu: false, mesaj: 'Kuyruga alindi' }
    }).as('olayYayinla')
    cy.intercept('GET', '/api/otomasyon/olaylar/31', { statusCode: 200, body: OLAY_DETAY }).as('olayDetay')
    cy.intercept('GET', '/api/otomasyon/calismalar?*', {
      statusCode: 200,
      body: { content: [CALISMA], totalElements: 1, totalPages: 1, number: 0, size: 20 }
    }).as('calismaListe')
    cy.intercept('GET', '/api/otomasyon/calismalar/21', { statusCode: 200, body: CALISMA_DETAY }).as('calismaDetay')

    cy.visit('/otomasyon')
    cy.wait('@otOzet')
    cy.wait('@kuralListe')

    cy.get('[data-test="otomasyon-tab-olaylar"]').click()
    cy.wait('@olayListe')
    cy.get('[data-test="olay-satir-31"]').should('contain', 'Fatura').and('contain', 'Bekliyor')

    cy.get('[data-test="olay-yayinla-ac"]').click()
    cy.get('[data-test="olay-yayin-kayit"]').type('5')
    cy.get('[data-test="olay-yayin-idempotency"]').type('key-1')
    cy.get('[data-test="olay-yayin-veri"]').type('{"tutar": 5000}', { parseSpecialCharSequences: false })
    cy.get('[data-test="olay-yayinla-gonder"]').click()
    cy.wait('@olayYayinla').its('request.body').should((govde) => {
      expect(govde.varlikTuru).to.eq('CARI')
      expect(govde.kayitId).to.eq('5')
      expect(govde.olay).to.eq('OLUSTURULDU')
      expect(govde.idempotencyKey).to.eq('key-1')
      expect(govde.derinlik).to.eq(0)
      expect(govde.veri).to.deep.eq({ tutar: 5000 })
    })
    cy.get('.p-toast-message').should('contain', 'Olay kuyruğa alındı')

    cy.get('[data-test="olay-detay-31"]').click()
    cy.wait('@olayDetay')
    cy.get('[data-test="olay-detay-dialog"]').should('contain', 'Fatura').and('contain', 'Vadesi Gecen Fatura')
    cy.get('[data-test="olay-veri-json"]').should('contain', '"tutar": 5000')
    cy.get('[data-test="olay-calisma-21"]').click()
    cy.wait('@calismaDetay')
    cy.get('[data-test="calisma-detay-dialog"]')
      .should('contain', 'Tamamlandı')
      .and('contain', 'Başarılı')
      .and('contain', 'Referans ID: 99')
      .and('contain', 'Bildirim Oluştur')
    cy.get('[data-test="calisma-detay-kapat"]').click()
    cy.get('[data-test="olay-detay-kapat"]').click()

    cy.get('[data-test="otomasyon-tab-calismalar"]').click()
    cy.wait('@calismaListe')
    cy.get('[data-test="calisma-satir-21"]').should('contain', '250 ms').and('contain', 'Canlı')
    cy.get('[data-test="calisma-detay-21"]').click()
    cy.wait('@calismaDetay')
    cy.get('[data-test="calisma-detay-dialog"]')
      .should('contain', 'Vadesi Gecen Fatura')
      .and('contain', '"tutar": 5000')
    cy.get('[data-test="calisma-loglar"]').should('contain', 'Bildirim Oluştur')
  })
})
