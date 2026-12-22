/**
 * Kritik ekran gorsel denetimi: Dashboard, Faturalar, Stoklar, Ayarlar, Hizli Satis.
 * 1440x900 ve 390x844, acik ve koyu tema. Her kombinasyon icin yatay tasma
 * olmadigini dogrular ve ekran goruntusu alir.
 */
describe('Kritik ekranlar gorsel denetimi', () => {
  const viewports = [
    { name: 'w1440', width: 1440, height: 900 },
    { name: 'w390', width: 390, height: 844 }
  ]

  const temalar = ['light', 'dark']

  const sayfalar = [
    ['dashboard', '/'],
    ['faturalar', '/faturalar'],
    ['stoklar', '/stoklar'],
    ['ayarlar', '/hesap-ayarlari'],
    ['hizli-satis', '/hizli-satis']
  ]

  const kokpitVerisi = {
    donem: { kod: 'BU_AY', etiket: 'Bu Ay' },
    ozet: [
      { anahtar: 'netNakit', etiket: 'Net Nakit', deger: 120000, degisimYuzde: 4.2, sparkline: [90000, 100000, 120000], kritik: false, hedef: { route: '/kasa', query: {} } },
      { anahtar: 'alacak', etiket: 'Alacak', deger: 90000, kritik: false, hedef: { route: '/cari-hesaplar', query: {} } },
      { anahtar: 'verecek', etiket: 'Verecek', deger: 40000, kritik: false, hedef: { route: '/cari-hesaplar', query: {} } },
      { anahtar: 'netCalismaSermayesi', etiket: 'Net Calisma Sermayesi', deger: 170000, kritik: false, hedef: { route: '/cari-hesaplar', query: {} } },
      { anahtar: 'ciro', etiket: 'Donem Cirosu', deger: 300000, degisimYuzde: 12, sparkline: [4, 5, 6], kritik: false, hedef: { route: '/faturalar', query: {} } },
      { anahtar: 'brutKar', etiket: 'Donem Kari', deger: 80000, degisimYuzde: 8, sparkline: [7, 8, 9], kritik: false, hedef: { route: '/raporlar', query: {} } },
      { anahtar: 'marj', etiket: 'Kar Marji', deger: 26.6, kritik: false, hedef: { route: '/raporlar', query: {} } },
      { anahtar: 'vadesiGecen', etiket: 'Vadesi Gecen', deger: 15000, kritik: true, hedef: { route: '/tahsilat', query: {} } }
    ],
    kritikDurum: [
      { anahtar: 'vadesiGecen', etiket: 'Vadesi Gecen Fatura', seviye: 'KRITIK', tutar: 15000, adet: 3, hedef: { route: '/tahsilat', query: {} } },
      { anahtar: 'kritikStok', etiket: 'Kritik Stok', seviye: 'WARN', tutar: null, adet: 5, hedef: { route: '/stoklar', query: {} } },
      { anahtar: 'bekleyenOnay', etiket: 'Bekleyen Onay', seviye: 'BILGI', tutar: null, adet: 2, hedef: { route: '/onaylar', query: {} } }
    ],
    nakit: {
      kasa: 20000,
      banka: 100000,
      toplam: 120000,
      trendYuzde: 4.2,
      sparkline: [90000, 100000, 120000],
      gunlukAkis: [{ tarih: '2026-10-28', giris: 1000, cikis: 500, net: 500 }],
      projeksiyon: {
        baslangicBakiyesi: 120000,
        toplamBeklenenGiris: 5000,
        toplamBeklenenCikis: 3000,
        tahminiBitisBakiyesi: 140000,
        gunSayisi: 30,
        gunluk: [{ tarih: '2026-10-28', giris: 1000, cikis: 500, net: 500, kumulatif: 120000 }]
      },
      hedef: { route: '/kasa', query: {} }
    },
    alacakVerecek: {
      alacakToplam: 60000,
      verecekToplam: 20000,
      net: 40000,
      tahsilatOrani: 70,
      yaslanma: [{ anahtar: 'VADEDI_GELMEMIS', etiket: 'Vadesi Gelmemiş', tutar: 25000 }],
      borclular: [{ cariId: 1, ad: 'Musteri A', tutar: 5000 }],
      tedarikciler: [{ cariId: 2, ad: 'Tedarikci A', tutar: 3000 }],
      hedef: { route: '/cari-hesaplar', query: {} }
    },
    karMarj: {
      ciro: 100000,
      maliyet: 70000,
      kar: 30000,
      marj: 30,
      maliyetsizKalem: 0,
      trend: [{ ay: '2026-10', ciro: 90000, maliyet: 65000, kar: 25000, marj: 27.8 }],
      urunler: [{ id: 1, ad: 'Urun A', ciro: 10000, maliyet: 6000, kar: 4000, marj: 40 }],
      cariler: [{ id: 2, ad: 'Cari A', ciro: 12000, maliyet: 7000, kar: 5000, marj: 41.7 }],
      hedef: { route: '/raporlar', query: {} }
    },
    faturaSiparis: {
      durumlar: [{ anahtar: 'KESILDI', etiket: 'Kesildi', adet: 10, tutar: 10000 }],
      vadesiGecenTutar: 15000,
      vadesiGecenAdet: 3,
      vadesiGecenFaturalar: [],
      tahsilatOrani: 70,
      siparisDurumlari: [{ anahtar: 'TEKLIF', etiket: 'Teklif', adet: 4, tutar: null }],
      hedef: { route: '/tahsilat', query: {} }
    },
    takvim: { toplamGiris: 100, toplamCikis: 50, net: 50, gunler: [] },
    icgoruler: []
  }

  const stoklar = [
    { id: 1, ad: 'Ultra Dayanikli Endustriyel Palet 120x100cm', stokKodu: 'PLT-001', barkod: '8690123456789', fiyat: 450, satisFiyati: 450, miktar: 120, minMiktar: 10, birim: 'Adet', kategori: 'Ambalaj', marka: 'RasPel', stokGrubu: 'Mamul' },
    { id: 2, ad: 'Strech Film 50cm x 300m Rulo', stokKodu: 'STR-050', barkod: '8690123456790', fiyat: 185, satisFiyati: 185, miktar: 340, minMiktar: 5, birim: 'Rulo', kategori: 'Sarf', marka: 'Marmara', stokGrubu: 'Mamul' },
    { id: 3, ad: 'Koli Bandi Seffaf 45x100', stokKodu: 'BND-045', barkod: '8690123456791', fiyat: 35, satisFiyati: 35, miktar: 600, minMiktar: 5, birim: 'Adet', kategori: 'Sarf', marka: 'Marmara', stokGrubu: 'Mamul' },
    { id: 4, ad: 'Cemberleme Tokasi Sac 32mm', stokKodu: 'TKA-012', barkod: '8690123456792', fiyat: 12.5, satisFiyati: 12.5, miktar: 1500, minMiktar: 20, birim: 'Adet', kategori: 'Baglanti', marka: 'VidaSan', stokGrubu: 'Hammadde' }
  ]

  const faturalar = [
    { id: 1, faturaNumarasi: 'FTR-2026-000524', cariHesapAd: 'Atlas Lojistik ve Tasimacilik A.S.', tarih: '2026-02-21', tur: 'SATIS', durum: 'KESILDI', araToplam: 70000, kdv: 14000, genelToplam: 84000, odenenTutar: 50000, kalanTutar: 34000, vadeTarihi: '2026-03-21', odemeDurumu: 'KISMI' },
    { id: 2, faturaNumarasi: 'FTR-2026-000525', cariHesapAd: 'Mavi Dagıtım San. Tic.', tarih: '2026-02-20', tur: 'SATIS', durum: 'TASLAK', araToplam: 12000, kdv: 2400, genelToplam: 14400, odenenTutar: 0, kalanTutar: 14400, odemeDurumu: 'ODENMEDI' },
    { id: 3, faturaNumarasi: 'FTR-2026-000526', cariHesapAd: 'Delta Insaat Ltd.', tarih: '2026-02-19', tur: 'ALIS', durum: 'IPTAL', araToplam: 30000, kdv: 6000, genelToplam: 36000, odemeDurumu: 'ODENDI' }
  ]

  beforeEach(() => {
    // Genel yakalayici EN BASTA: sonradan tanimlanan ozel mock'lar gecersiz olmasin.
    cy.intercept('GET', '/api/**', { statusCode: 200, body: [] }).as('catchAll')
    cy.intercept('POST', '/api/**', { statusCode: 200, body: {} }).as('catchAllPost')
    cy.intercept('PUT', '/api/**', { statusCode: 200, body: {} }).as('catchAllPut')

    cy.intercept('GET', '/api/kullanicilar/ben', {
      statusCode: 200,
      body: { id: 1, username: 'admin', displayName: 'Ahmet Yilmaz', role: 'ADMIN', sirketId: 1, companyName: 'RasPel Teknoloji A.S.', sahaKullanici: false }
    }).as('ben')
    cy.intercept('GET', '/api/sirketler/aktif', {
      statusCode: 200,
      body: [{ id: 1, ad: 'RasPel Teknoloji A.S.', aktif: true }]
    }).as('sirketler')
    cy.intercept('GET', '/api/yetkiler/roller', { statusCode: 200, body: ['ADMIN'] }).as('roller')
    cy.intercept('GET', '/api/yetkiler/moduller', {
      statusCode: 200,
      body: ['CARI', 'FATURA', 'STOK', 'BANKA', 'KASA', 'SIPARIS', 'SATINALMA', 'PERSONEL', 'MUHASEBE', 'RAPOR']
    }).as('moduller')
    cy.intercept('GET', '/api/yetkiler', { statusCode: 200, body: [] }).as('yetkiler')
    cy.intercept('GET', '/api/doviz', {
      statusCode: 200,
      body: [{ kod: 'USD', alis: 36.45, satis: 36.52, degisim: 0.15 }, { kod: 'EUR', alis: 38.1, satis: 38.22, degisim: -0.08 }]
    }).as('doviz')

    cy.intercept('GET', '/api/dashboard/kokpit*', { statusCode: 200, body: kokpitVerisi }).as('kokpit')
    cy.intercept('GET', '/api/dashboard/tercihler*', { statusCode: 200, body: { duzen: null } }).as('tercihler')
    cy.intercept('GET', '/api/dashboard/akis*', { statusCode: 200, body: [] }).as('akis')
    cy.intercept('GET', '/api/dashboard/gorevler*', { statusCode: 200, body: [] }).as('gorevler')
    cy.intercept('GET', '/api/dashboard/grafikler*', {
      statusCode: 200,
      body: {
        kategoriSatislari: [{ kategori: 'Gida', tutar: 12000 }, { kategori: 'Ambalaj', tutar: 4000 }],
        aylikGelirGider: [{ ay: '2026-11', gelir: 9000, gider: 3000 }, { ay: '2026-12', gelir: 12000, gider: 4000 }],
        enCokSatanlar: [{ stokAd: 'MDF Lam 18mm', stokKodu: 'MDF-18', satisMiktari: 255 }],
        kasaBanka: { kasa: 20000, banka: 100000 },
        stokDegeri: { toplamDeger: 177535, kritikAdet: 2, kategoriler: [{ kategori: 'Gida', deger: 95080, adet: 5 }] },
        hedef: { ciro: 100000, gerceklesen: 80000, kar: 30000, hedefKar: 35000 },
        butceGerceklesen: [],
        gunlukSatisTrendi: [{ tarih: '2026-11-01', tutar: 1000, adet: 1 }],
        kategoriKarliligi: [{ kategori: 'Gida', ciro: 4000, maliyet: 2500, kar: 1500, marj: 37.5, adet: 3 }],
        odemeYontemiDagilimi: [{ yontem: 'NAKIT', tutar: 3000, adet: 2 }]
      }
    }).as('grafikler')
    cy.intercept('GET', '/api/dashboard', { statusCode: 200, body: kokpitVerisi }).as('dashboardLegacy')

    // Stoklar / Faturalar (generic once, ozel sonra)
    cy.intercept('GET', '/api/stoklar*', { statusCode: 200, body: stoklar }).as('stoklarGenel')
    cy.intercept('GET', '**/api/stoklar/filtreli*', {
      statusCode: 200,
      body: { content: stoklar, totalElements: stoklar.length, totalPages: 1 }
    }).as('stoklarFiltreli')
    cy.intercept('GET', '**/api/stoklar/ara*', { statusCode: 200, body: stoklar }).as('stoklarAra')
    cy.intercept('GET', '/api/stoklar/ozet*', {
      statusCode: 200,
      body: { toplamUrun: stoklar.length, toplamDeger: 250000, kritikStok: 0 }
    }).as('stoklarOzet')
    cy.intercept('GET', '/api/stoklar/gruplama-dagilimi*', {
      statusCode: 200,
      body: { kategoriler: [], markalar: [], stokGruplari: [] }
    }).as('stokDagilim')

    cy.intercept('GET', '/api/faturalar*', { statusCode: 200, body: faturalar }).as('faturalar')
    cy.intercept('GET', '/api/faturalar/ozet*', {
      statusCode: 200,
      body: { toplamFatura: 524, kesilenFatura: 489, toplamTutar: 1845200, bekleyenTutar: 34000, vadesiGecenTutar: 15000, vadesiGecenAdet: 3 }
    }).as('faturaOzet')

    cy.intercept('GET', '/api/cari-hesaplar*', {
      statusCode: 200,
      body: [
        { id: 1, ad: 'Atlas Lojistik ve Tasimacilik A.S.', bakiye: 240000, tur: 'MUSTERI', telefon: '0212 555 0192', il: 'Istanbul' },
        { id: 2, ad: 'Mavi Dagıtım San. Tic.', bakiye: 185000, tur: 'MUSTERI', il: 'Ankara' },
        { id: 3, ad: 'Delta Insaat Ltd.', bakiye: -72300, tur: 'TEDARIKCI', il: 'Istanbul' }
      ]
    }).as('cariHesaplar')
    cy.intercept('GET', '/api/kategoriler*', { statusCode: 200, body: [] }).as('kategoriler')
    cy.intercept('GET', '/api/depolar*', { statusCode: 200, body: [{ id: 1, ad: 'Ana Depo', subeId: 1, sirketId: 1 }] }).as('depolar')
    cy.intercept('GET', '/api/subeler*', { statusCode: 200, body: [{ id: 1, ad: 'Merkez Sube', sirketId: 1, aktif: true }] }).as('subeler')
    cy.intercept('GET', '/api/ai-config', { statusCode: 200, body: { provider: 'OPENAI', model: 'gpt-4o', aktif: true, durum: 'AKTIF' } }).as('aiConfig')
    cy.intercept('GET', '/api/sistem/durum', { statusCode: 200, body: { durum: 'OK' } }).as('sistemDurum')

    // POS katalog uclari (hizli satis)
    cy.posKatalogMockla(stoklar)
  })

  const ziyaretEt = (yol, tema) => {
    cy.visit(yol, {
      onBeforeLoad(win) {
        win.localStorage.setItem('raspel_erp_auth', JSON.stringify({
          kullanici: { id: 1, username: 'admin', displayName: 'Ahmet Yilmaz', role: 'ADMIN', sahaKullanici: false },
          companyName: 'RasPel Teknoloji A.S.',
          sirketId: 1,
          sirketAdi: 'RasPel Teknoloji A.S.',
          yetkiler: ['*'],
          token: 'mock',
          tokenExpiresAt: Date.now() + 60 * 60 * 1000
        }))
        win.localStorage.setItem('raspel_erp_session_politika_v2', '1')
        win.localStorage.setItem('raspel_erp_theme', tema)
        win.localStorage.setItem('raspel_primary_color', '#0f766e')
        win.localStorage.setItem('raspel_onboarding_tamam', '1')
        win.localStorage.setItem('raspel_erp_onboarding_atlandi', '1')
        win.localStorage.setItem('raspel_gosterilen_ipuclari', '[]')
        win.localStorage.setItem('raspel_dashboard_yogunluk', 'kompakt')
      }
    })
  }

  temalar.forEach((tema) => {
    viewports.forEach((vp) => {
      sayfalar.forEach(([ad, yol]) => {
        it(`${ad} @${vp.name} ${tema}`, () => {
          cy.viewport(vp.width, vp.height)
          ziyaretEt(yol, tema)
          cy.get('.main-content', { timeout: 20000 }).should('exist')
          cy.get('h1', { timeout: 15000 }).should('have.length.at.least', 1)
          cy.wait(900)
          cy.document().then((doc) => {
            const kok = doc.documentElement
            const bulgular = []
            if (kok.scrollWidth > kok.clientWidth + 2) {
              bulgular.push({ tip: 'yatay-tasma', scrollWidth: kok.scrollWidth, clientWidth: kok.clientWidth })
            }
            expect(bulgular, `${ad} @${vp.name} ${tema}: ${JSON.stringify(bulgular)}`).to.deep.equal([])
          })
          cy.screenshot(`kritik/${tema}/${vp.name}/${ad}`, { capture: 'viewport', overwrite: true })
        })
      })
    })
  })
})
