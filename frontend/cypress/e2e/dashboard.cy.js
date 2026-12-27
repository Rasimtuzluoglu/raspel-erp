/**
 * Anasayfa finans kokpiti E2E — gerçek backend GEREKMEZ.
 *
 * Oturum localStorage'dan kurulur; tüm `/api/**` çağrıları `cy.intercept` ile
 * mock'lanır. Testler deploy edilmiş uygulamada (:80) da çalışır.
 */

const AUTH_ANAHTAR = 'raspel_erp_auth'
const OTURUM_POLITIKA_ANAHTAR = 'raspel_erp_session_politika_v2'

const oturumVerisi = {
  kullanici: {
    id: 1,
    username: 'admin',
    displayName: 'Test Yönetici',
    role: 'ADMIN',
    sahaKullanici: false
  },
  companyName: 'Test Şirketi',
  sirketId: 1,
  sirketAdi: 'Test Şirketi',
  yetkiler: ['*'],
  tokenExpiresAt: Date.now() + 60 * 60 * 1000
}

const kokpitVerisi = {
  donem: { kod: 'BU_AY', etiket: 'Bu Ay' },
  ozet: [
    { anahtar: 'netNakit', etiket: 'Net Nakit', deger: 120000, degisimYuzde: 4.2, sparkline: [1, 2, 3], kritik: false, hedef: { route: '/kasa', query: {} } },
    { anahtar: 'alacak', etiket: 'Alacak', deger: 90000, kritik: false, hedef: { route: '/cari-hesaplar', query: { bakiyeYonu: 'alacak' } } },
    { anahtar: 'verecek', etiket: 'Verecek', deger: 40000, kritik: false, hedef: { route: '/cari-hesaplar', query: { bakiyeYonu: 'borc' } } },
    { anahtar: 'netCalismaSermayesi', etiket: 'Net Çalışma Sermayesi', deger: 170000, kritik: false, hedef: { route: '/cari-hesaplar', query: {} } },
    { anahtar: 'ciro', etiket: 'Dönem Cirosu', deger: 300000, degisimYuzde: 12, sparkline: [4, 5, 6], kritik: false, hedef: { route: '/faturalar', query: {} } },
    { anahtar: 'brutKar', etiket: 'Dönem Kârı', deger: 80000, degisimYuzde: 8, sparkline: [7, 8, 9], kritik: false, hedef: { route: '/raporlar', query: {} } },
    { anahtar: 'marj', etiket: 'Kâr Marjı', deger: 26.6, kritik: false, hedef: { route: '/raporlar', query: {} } },
    { anahtar: 'vadesiGecen', etiket: 'Vadesi Geçen', deger: 15000, kritik: true, hedef: { route: '/tahsilat', query: {} } }
  ],
  kritikDurum: [
    { anahtar: 'vadesiGecen', etiket: 'Vadesi Geçen Fatura', seviye: 'KRITIK', tutar: 15000, adet: 3, hedef: { route: '/tahsilat', query: {} } },
    { anahtar: 'kritikStok', etiket: 'Kritik Stok', seviye: 'WARN', tutar: null, adet: 5, hedef: { route: '/stoklar', query: { kritik: '1' } } },
    { anahtar: 'likiditeTrendi', etiket: 'Likidite Trendi', seviye: 'BILGI', tutar: 4.2, adet: null, hedef: { route: '/kasa', query: {} } }
  ],
  nakit: {
    kasa: 20000,
    banka: 100000,
    toplam: 120000,
    trendYuzde: 4.2,
    sparkline: [90000, 100000, 120000],
    gunlukAkis: [
      { tarih: '2026-10-28', giris: 1000, cikis: 500, net: 500 },
      { tarih: '2026-10-29', giris: 1200, cikis: 700, net: 500 }
    ],
    projeksiyon: {
      baslangicBakiyesi: 120000,
      toplamBeklenenGiris: 5000,
      toplamBeklenenCikis: 3000,
      tahminiBitisBakiyesi: 140000,
      gunSayisi: 30,
      gunluk: [
        { tarih: '2026-10-28', kumulatif: 120000 },
        { tarih: '2026-10-29', kumulatif: 140000 }
      ]
    },
    hedef: { route: '/kasa', query: {} }
  },
  alacakVerecek: {
    alacakToplam: 60000,
    verecekToplam: 20000,
    net: 40000,
    tahsilatOrani: 70,
    yaslanma: [
      { anahtar: 'VADEDI_GELMEMIS', etiket: 'Vadesi Gelmemiş', tutar: 25000 },
      { anahtar: 'GUN_0_30', etiket: '0-30 Gün', tutar: 15000 },
      { anahtar: 'GUN_31_60', etiket: '31-60 Gün', tutar: 10000 },
      { anahtar: 'GUN_61_90', etiket: '61-90 Gün', tutar: 6000 },
      { anahtar: 'GUN_90_PLUS', etiket: '90+ Gün', tutar: 4000 }
    ],
    borclular: [{ cariId: 1, ad: 'Müşteri A', tutar: 5000 }],
    tedarikciler: [{ cariId: 2, ad: 'Tedarikçi A', tutar: 3000 }],
    hedef: { route: '/cari-hesaplar', query: {} }
  },
  karMarj: {
    ciro: 100000,
    maliyet: 70000,
    kar: 30000,
    marj: 30,
    maliyetsizKalem: 3,
    trend: [
      { ay: '2026-10', ciro: 90000, maliyet: 65000, kar: 25000, marj: 27.8 },
      { ay: '2026-11', ciro: 100000, maliyet: 70000, kar: 30000, marj: 30 }
    ],
    urunler: [{ id: 1, ad: 'Ürün A', ciro: 10000, maliyet: 6000, kar: 4000, marj: 40 }],
    cariler: [{ id: 2, ad: 'Cari A', ciro: 12000, maliyet: 7000, kar: 5000, marj: 41.7 }],
    hedef: { route: '/raporlar', query: {} }
  },
  faturaSiparis: {
    durumlar: [
      { anahtar: 'KESILDI', etiket: 'Kesildi', adet: 10, tutar: 10000 },
      { anahtar: 'VADESI_GECEN', etiket: 'Vadesi Geçen', adet: 3, tutar: 1500 }
    ],
    vadesiGecenTutar: 1500,
    vadesiGecenAdet: 3,
    vadesiGecenFaturalar: [
      { faturaId: 1, faturaNumarasi: 'FTR-1', cariAd: 'Müşteri A', vadeTarihi: '2026-10-01', kalanTutar: 500, gecikmeGun: 10 }
    ],
    tahsilatOrani: 70,
    siparisDurumlari: [
      { anahtar: 'TEKLIF', etiket: 'Teklif', adet: 4, tutar: null },
      { anahtar: 'TESLIM_EDILDI', etiket: 'Teslim edildi', adet: 2, tutar: null }
    ],
    hedef: { route: '/tahsilat', query: {} }
  }
}

const userOturumVerisi = {
  ...oturumVerisi,
  kullanici: {
    ...oturumVerisi.kullanici,
    role: 'USER'
  },
  yetkiler: []
}

const apiMockla = (rol = 'ADMIN', veri = kokpitVerisi, rolYetkileri = null, bildirimVerisi = null) => {
  // Yol-baslı desen kullan: `**/api/**` Vite dev modül URL'sini
  // (`/src/api/index.js`) de yakalayıp uygulamanın boot'unu bozuyordu.
  cy.intercept('GET', '/api/**', { statusCode: 200, body: [] }).as('catchAll')
  cy.intercept('POST', '/api/**', { statusCode: 200, body: {} }).as('catchAllPost')
  cy.intercept('PUT', '/api/**', { statusCode: 200, body: {} }).as('catchAllPut')

  cy.intercept('GET', '/api/kullanicilar/ben', {
    statusCode: 200,
    body: {
      id: 1,
      username: 'admin',
      displayName: 'Test Yönetici',
      role: rol,
      sirketId: 1,
      companyName: 'Test Şirketi',
      sahaKullanici: false
    }
  }).as('ben')

  cy.intercept('GET', '/api/dashboard/kokpit*', (req) => {
    req.reply({ statusCode: 200, body: veri })
  }).as('kokpit')

  cy.intercept('GET', '/api/dashboard/tercihler*', {
    statusCode: 200,
    body: { duzen: null }
  }).as('tercihler')

  cy.intercept('GET', '/api/dashboard/grafikler*', {
    statusCode: 200,
    body: {
      kategoriSatislari: [
        { kategori: 'Gıda', tutar: 12000 },
        { kategori: 'Ambalaj', tutar: 4000 }
      ],
      aylikGelirGider: [
        { ay: '2026-11', gelir: 9000, gider: 3000 },
        { ay: '2026-12', gelir: 12000, gider: 4000 }
      ],
      enCokSatanlar: [{ stokAd: 'MDF Lam 18mm', stokKodu: 'MDF-18', satisMiktari: 255 }],
      kasaBanka: { kasa: 80110.5, banka: 48777 },
      stokDegeri: {
        toplamDeger: 177535,
        kritikAdet: 2,
        kategoriler: [{ kategori: 'Gıda', deger: 95080, adet: 5 }]
      },
      gunlukSatisTrendi: [
        { tarih: '2026-11-01', tutar: 1000, adet: 1 },
        { tarih: '2026-11-02', tutar: 3000, adet: 2 }
      ],
      kategoriKarliligi: [
        { kategori: 'Gıda', ciro: 4000, maliyet: 2500, kar: 1500, marj: 37.5, adet: 3 }
      ],
      odemeYontemiDagilimi: [
        { yontem: 'NAKIT', tutar: 3000, adet: 2 },
        { yontem: 'KART', tutar: 1000, adet: 1 }
      ],
      hedef: { ciro: 0, gerceklesen: 0, kar: 0, hedefKar: 0 },
      butceGerceklesen: []
    }
  }).as('grafikler')

  const akisVerisi = Array.from({ length: 12 }, (_, i) => {
    const turler = ['TAHSILAT', 'FATURA', 'ODEME', 'SIPARIS']
    const tur = turler[i % turler.length]
    return {
      tur,
      baslik: `${tur} kaydı ${i + 1}`,
      aciklama: i % 3 === 0 ? 'Açıklama' : null,
      tutar: 1000 + i * 100,
      tarih: new Date(Date.now() - i * 600000).toISOString(),
      route: '/faturalar',
      ikon: 'pi pi-file',
      renk: '#3b82f6'
    }
  })
  cy.intercept('GET', '/api/dashboard/akis*', { statusCode: 200, body: akisVerisi }).as('akis')

  cy.intercept('GET', '/api/dashboard/gorevler*', {
    statusCode: 200,
    body: [
      { tur: 'ONAY_IZIN', baslik: 'İzin Onayı', adet: 2, tutar: null, oncelik: 90, route: '/onaylar?tur=IZIN', ikon: 'pi pi-calendar', renk: '#3b82f6' },
      { tur: 'ONAY_MASRAF', baslik: 'Masraf Onayı', adet: 1, tutar: 2500, oncelik: 85, route: '/onaylar?tur=MASRAF', ikon: 'pi pi-wallet', renk: '#f59e0b' },
      { tur: 'VADESI_GECEN', baslik: 'Vadesi Geçen', adet: 3, tutar: 15000, oncelik: 95, route: '/tahsilat', ikon: 'pi pi-exclamation-triangle', renk: '#ef4444' },
      { tur: 'KRITIK_STOK', baslik: 'Kritik Stok', adet: 5, tutar: null, oncelik: 82, route: '/stoklar?kritik=1', ikon: 'pi pi-box', renk: '#8b5cf6' },
      { tur: 'ONAY_SIPARIS', baslik: 'Sipariş Onayı', adet: 1, tutar: null, oncelik: 80, route: '/onaylar?tur=SIPARIS', ikon: 'pi pi-shopping-cart', renk: '#0f766e' },
      { tur: 'BEKLEYEN_TESLIMAT', baslik: 'Bekleyen Teslimat', adet: 2, tutar: null, oncelik: 60, route: '/teslimatlar', ikon: 'pi pi-truck', renk: '#64748b' }
    ]
  }).as('gorevler')

  cy.intercept('PUT', '/api/dashboard/tercihler*', (req) => {
    req.reply({ statusCode: 200, body: { duzen: req.body?.duzen || null } })
  }).as('tercihKaydet')

  cy.intercept('GET', '/api/exports/dashboard*', {
    statusCode: 200,
    headers: { 'content-type': 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' },
    body: 'xlsx'
  }).as('excel')

  // Catch-all'dan sonra tanimlanir: Cypress'te son route oncelik kazanir.
  if (rolYetkileri) {
    cy.intercept('GET', '/api/yetkiler/roller', { statusCode: 200, body: rolYetkileri }).as('rolYetkileri')
  }

  // Bildirim zili: verilen liste varsa catch-all'i ezer. Okunmamis spesifik
  // desen sonra tanimlanir; `/api/bildirimler*` ile ayni istegi yakalasa da
  // Cypress'te son tanimli route kazanir.
  if (bildirimVerisi) {
    cy.intercept('GET', '/api/bildirimler*', { statusCode: 200, body: bildirimVerisi }).as('bildirimler')
    cy.intercept('GET', '/api/bildirimler/okunmamis*', {
      statusCode: 200,
      body: { adet: bildirimVerisi.length }
    }).as('bildirimOkunmamis')
  }
}

const anasayfaAc = (oturum = oturumVerisi, veri = kokpitVerisi, rolYetkileri = null, bildirimVerisi = null) => {
  apiMockla(oturum?.kullanici?.role || 'ADMIN', veri, rolYetkileri, bildirimVerisi)
  cy.visit('/', {
    onBeforeLoad(win) {
      win.localStorage.setItem(AUTH_ANAHTAR, JSON.stringify(oturum))
      win.localStorage.setItem(OTURUM_POLITIKA_ANAHTAR, '1')
      win.localStorage.setItem('raspel_gorulen_surum', '1.1.0')
      win.localStorage.setItem('raspel_erp_onboarding_atlandi', '1')
      win.localStorage.setItem('raspel_gosterilen_ipuclari', '[]')
    }
  })
  cy.url().should('not.include', '/giris')
  cy.wait('@kokpit', { timeout: 20000 })
  cy.wait('@akis', { timeout: 20000 })
  cy.wait('@gorevler', { timeout: 20000 })
  cy.get('[data-test="finans-ozet-bandi"]', { timeout: 20000 }).should('be.visible')
}

const yatayTasmaYok = () => {
  cy.document().then((doc) => {
    const kok = doc.documentElement
    expect(kok.scrollWidth, 'yatay taşma').to.be.at.most(kok.clientWidth + 1)
  })
}

/** Tek sayıda kalan detay kartı iki kolonu kaplamalı (yarım satır boşluğu yok). */
const sonDetayKartiTamGenislik = (anahtar) => {
  // Detay bolumleri sekme (tabpanel) olarak tek tek gorunur; ilgili sekmeyi ac.
  cy.get(`[data-test="kokpit-tab-${anahtar}"]`).click()
  cy.get('[data-test="kokpit-bolumler"]').then(($grid) => {
    const genislik = $grid[0].getBoundingClientRect().width
    cy.get(`[data-test="kokpit-bolum-${anahtar}"]`).should(($kart) => {
      expect($kart[0].getBoundingClientRect().width, 'son detay kartı genişliği')
        .to.be.closeTo(genislik, 2)
    })
  })
}

/**
 * 390 px yatay taşma denetimi.
 * Atalardaki `overflow-x` kırpması `documentElement.scrollWidth` değerini
 * viewport genişliğine sabitlediği için görünür düzen kaplarının kutuları ayrıca
 * viewport ile karşılaştırılır. İç kaydırması bilinçli olan `.kokpit-donem` ve
 * `.akis-filtreler` yalnız dış kutusuyla denetlenir; çocukları listeye alınmaz.
 */
const yatayTasmaDenetimi = () => {
  const seciciler = [
    '.kokpit-sayfa',
    '.kokpit-filtre',
    '.kokpit-hero',
    '.kokpit-orta',
    '.kokpit-bolumler',
    '.kokpit-bolum',
    '.finans-ozet-bandi',
    '.kokpit-hizli-islemler',
    '.kokpit-akis',
    '.kokpit-bekleyen',
    '.kpi-kart'
  ]
  for (const secici of seciciler) {
    // Sinif adi degisirse denetim sessizce bos gecmesin: her secici en az bir oge bulmali.
    cy.get(secici)
      .should('have.length.at.least', 1)
      .each(($el) => {
        const kutu = $el[0].getBoundingClientRect()
        if (kutu.width <= 0 || kutu.height <= 0) return
        const genislik = $el[0].ownerDocument.documentElement.clientWidth
        const ad = `${$el[0].tagName.toLowerCase()}.${String($el[0].className).split(' ')[0]}`
        expect(kutu.left, `${ad} sol kenar`).to.be.at.least(-0.5)
        expect(kutu.right, `${ad} sağ kenar`).to.be.at.most(genislik + 0.5)
      })
  }
}

describe('Anasayfa finans kokpiti', () => {
  it('kokpit-ilk-yukleme: oncelikli metrikler, akis ve bekleyen isler gorunur', () => {
    cy.viewport(1440, 900)
    anasayfaAc()

    cy.contains('h1', 'Ana Sayfa').should('be.visible')
    cy.get('[data-test="kokpit-global-filtre"]').should('have.css', 'position', 'relative')
    // Öncelikli 4 KPI büyük kart; vadesi geçen kritik şeritte gösterildiği için
    // kalan 3 metrik kompakt çip olur (tekrar edilmez).
    cy.get('[data-test="finans-ozet-bandi"] .finans-ust [data-test^="kpi-"]').should('have.length', 4)
    cy.get('[data-test="finans-ikincil"] [data-test^="kpi-alt-"]').should('have.length', 3)
    cy.get('[data-test="kpi-alt-vadesiGecen"]').should('not.exist')
    cy.get('[data-test="kritik-durum-seridi"]').should('be.visible')

    // İlk ekran öncelikleri: hızlı işlemler, son işlemler, bekleyen işler.
    cy.get('[data-test="kokpit-hizli-islemler"]').should('be.visible')
    cy.get('[data-test="kokpit-akis"]').should('be.visible')
    cy.contains('[data-test="kokpit-akis"]', 'TAHSILAT kaydı 1').should('be.visible')
    cy.get('[data-test="kokpit-akis"] [data-test^="akis-oge-"]').should('have.length', 5)
    cy.get('[data-test="akis-tumunu-gor"]').should('contain', '12')
    cy.get('[data-test="kokpit-bekleyen-isler"]').should('be.visible')
    cy.get('[data-test="bekleyen-oge-ONAY_IZIN"]').should('be.visible')
    // Kritik şeritle aynı olan satırlar (vadesi geçen / kritik stok) tekrarlanmaz;
    // aksiyon görevleri (onay, masraf, bekleyen teslimat) kartta kalır.
    cy.get('[data-test="bekleyen-oge-VADESI_GECEN"]').should('not.exist')
    cy.get('[data-test="bekleyen-oge-KRITIK_STOK"]').should('not.exist')
    cy.get('[data-test="bekleyen-oge-ONAY_MASRAF"]').should('be.visible')
    cy.get('[data-test="bekleyen-oge-BEKLEYEN_TESLIMAT"]').should('be.visible')

    // Bölge sırası: Bugün (Son İşlemler + Bekleyen İşler) grafiklerden önce gelir.
    cy.get('[data-test="kokpit-grafikler"]').then(($grafik) => {
      cy.get('[data-test="kokpit-bekleyen-isler"]').should(($bekleyen) => {
        const sonra = $bekleyen[0].compareDocumentPosition($grafik[0]) & Node.DOCUMENT_POSITION_FOLLOWING
        expect(sonra, 'Bugün bölümü grafiklerden önce').to.be.greaterThan(0)
      })
    })
    cy.get('.kokpit-bugun h2').should('contain', 'Bugün')
    cy.get('.kokpit-analiz h2').should('contain', 'Analiz')
    cy.get('[data-test="kokpit-icgoruler"]').should('not.exist')

    // Grafikler: varsayılan 4 yüksek sinyal kartı; kalanlar "Tüm grafikler" ile açılır.
    cy.get('[data-test="grafik-gelir-gider-karti"]').should('be.visible')
    cy.get('[data-test="grafik-kategori-karti"]').should('be.visible')
    cy.get('[data-test="grafik-trend-karti"]').should('be.visible')
    cy.get('[data-test="grafik-kategori-karlilik-karti"]').should('be.visible')
    for (const gizli of ['grafik-odeme-karti', 'grafik-en-cok-satan-karti', 'grafik-kasa-banka-karti', 'grafik-stok-karti']) {
      cy.get(`[data-test="${gizli}"]`).should('not.exist')
    }
    cy.get('[data-test="kokpit-tum-grafikler"]')
      .should('have.attr', 'aria-expanded', 'false')
      .and('contain', 'Tüm grafikler (4)')
      .click()
    cy.get('[data-test="kokpit-tum-grafikler"]')
      .should('have.attr', 'aria-expanded', 'true')
      .and('contain', 'Daha az grafik')
    cy.get('[data-test="grafik-odeme-karti"]').should('be.visible')
    cy.get('[data-test="grafik-en-cok-satan-karti"]').should('be.visible')
    cy.get('[data-test="grafik-kasa-banka-karti"]').should('be.visible')
    cy.get('[data-test="grafik-stok-karti"]').should('be.visible')
    cy.get('[data-test="kokpit-tum-grafikler"]').click()
    cy.get('[data-test="grafik-odeme-karti"]').should('not.exist')

    // Detay bölümleri sekmeli: ilk açılışta yalnız aktif sekme (nakit) mount edilir.
    cy.get('[data-test="kokpit-sekmeler"] [role="tab"]').should('have.length', 4)
    cy.get('[data-test="kokpit-bolum-nakit"]').should('be.visible')
    cy.get('[data-test="kokpit-bolumler"] > *').should('have.length', 1)
    for (const anahtar of ['alacakVerecek', 'karMarj', 'faturaSiparis', 'nakit']) {
      cy.get(`[data-test="kokpit-tab-${anahtar}"]`).click()
      cy.get(`[data-test="kokpit-bolum-${anahtar}"]`).should('be.visible')
      cy.get('[data-test="kokpit-bolumler"] > *').should('have.length', 1)
    }

    // Görünür "Düzenle" tetikleyicisi özelleştirme çekmecesini açar (menüdeki tetikleyici de kalır).
    cy.get('[data-test="kokpit-duzenle"]').should('be.visible').click()
    cy.get('[data-test="kokpit-ozellestirme"]').should('be.visible')
    cy.get('[data-test="ozellestirme-kapat"]').click()
    cy.get('[data-test="kokpit-ozellestirme"]').should('not.exist')
    // Nakit takvimi varsayılan kapalı (ikincil bölge).
    cy.get('[data-test="nakit-takvimi"]').should('not.exist')
    yatayTasmaYok()
    // Canlı duyuru alanı görsel olarak gizli olmalı; yoksa "Son güncelleme" iki kez görünür.
    // Not: Cypress 1×1 kırpılmış (.sr-only) öğeleri de "görünür" saydığı için
    // görünürlük yerine gerçek kutu ölçüsü ve kırpma stili doğrulanır.
    cy.get('[data-test="dashboard-kokpit"] [role="status"]')
      .should('have.class', 'sr-only')
      .and('have.css', 'position', 'absolute')
      .and('have.css', 'overflow', 'hidden')
      .and(($el) => {
        const stil = window.getComputedStyle($el[0])
        const kirpilmis = (stil.clip && stil.clip !== 'auto') ||
          (stil.clipPath && stil.clipPath !== 'none')
        expect(kirpilmis, 'canlı duyuru kırpma kuralı').to.eq(true)
        const kutu = $el[0].getBoundingClientRect()
        expect(kutu.width, 'canlı duyuru genişliği').to.be.at.most(1)
        expect(kutu.height, 'canlı duyuru yüksekliği').to.be.at.most(1)
      })
  })

  it('kokpit-akis: satira tiklayinca ilgili ekrana gider', () => {
    cy.viewport(1440, 900)
    anasayfaAc()

    cy.get('[data-test="akis-oge-0"]').click()
    cy.url().should('include', '/faturalar')
  })

  it('kokpit-akis: tumunu gor/ac ve tur filtresi', () => {
    cy.viewport(1440, 900)
    anasayfaAc()

    cy.get('[data-test="akis-tumunu-gor"]').click()
    cy.get('[data-test="kokpit-akis"] [data-test^="akis-oge-"]').should('have.length', 12)
    cy.get('[data-test="akis-tumunu-gor"]').click()
    // Varsayilan (daraltilmis) gorunum 5 kayit gosterir.
    cy.get('[data-test="kokpit-akis"] [data-test^="akis-oge-"]').should('have.length', 5)

    cy.get('[data-test="akis-filtre-FATURA"]').click()
    cy.get('[data-test="kokpit-akis"] [data-test^="akis-oge-"]').should('have.length', 3)
    cy.get('[data-test="kokpit-akis"]').should('contain', 'FATURA kaydı')
  })

  it('kokpit-bekleyen: gorev satiri sorguyla yonlendirir', () => {
    cy.viewport(1440, 900)
    anasayfaAc()

    cy.get('[data-test="bekleyen-oge-ONAY_IZIN"]').click()
    cy.url().should('include', '/onaylar')
    cy.url().should('include', 'tur=IZIN')
  })

  it('kokpit-yogunluk: kompakt/ferah gecisi kalici', () => {
    cy.viewport(1440, 900)
    anasayfaAc()

    cy.get('[data-test="dashboard-kokpit"]').should('have.class', 'kokpit-sayfa--kompakt')
    cy.get('[data-test="kokpit-yogunluk"]').click()
    cy.get('[data-test="dashboard-kokpit"]').should('have.class', 'kokpit-sayfa--ferah')
    cy.window().then((win) => {
      expect(win.localStorage.getItem('raspel_dashboard_yogunluk')).to.eq('ferah')
    })
  })

  it('kokpit-takvim: varsayilan kapali, acilinca takvim gorunur', () => {
    cy.viewport(1440, 900)
    anasayfaAc()

    cy.get('[data-test="kokpit-takvim-ac"]').scrollIntoView().click()
    cy.get('[data-test="nakit-takvimi"]').should('be.visible')
    cy.get('[data-test="kokpit-takvim-ac"]').should('have.attr', 'aria-expanded', 'true')
  })

  it('kokpit-donem-filtresi: dönem değişince kokpit ve grafikler yeni dönemle istenir', () => {
    cy.viewport(1440, 900)
    anasayfaAc()

    // Yeni dönem etiketli grafik kartı: başlıkta seçili dönem, rolling kartta sabit etiket.
    cy.get('[data-test="grafik-kategori-karti"]').should('contain', 'Bu Ay')
    cy.get('[data-test="grafik-gelir-gider-karti"]').should('contain', 'Son 12 Ay')

    cy.intercept('GET', '/api/dashboard/grafikler*', (req) => {
      req.reply({
        statusCode: 200,
        body: { kategoriSatislari: [{ kategori: 'Gıda', tutar: 500 }], aylikGelirGider: [] }
      })
    }).as('grafiklerGecenAy')

    cy.get('[data-test="donem-GECEN_AY"]').click()
    cy.wait('@kokpit').then(({ request }) => {
      expect(request.query.donem).to.eq('GECEN_AY')
    })
    cy.wait('@grafiklerGecenAy').then(({ request }) => {
      expect(request.query.donem).to.eq('GECEN_AY')
    })
    cy.get('[data-test="grafik-kategori-karti"] .panel-kart-baslik').should('contain', 'Geçen Ay')
    cy.get('[data-test="grafik-gelir-gider-karti"] .panel-kart-baslik')
      .should('contain', 'Son 12 Ay')
      .and('not.contain', 'Geçen Ay')
  })

  it('kokpit-kritik-serit-detay: kritik öğe hedef rotaya yönlendirir (gorevSec ile aynı kural)', () => {
    cy.viewport(1440, 900)
    anasayfaAc()

    cy.get('[data-test="kritik-oge-vadesiGecen"]').click()
    cy.url().should('include', '/tahsilat')
    cy.get('[data-test="hizli-tahsilat-katman"]').should('not.exist')
  })

  it('kokpit-ozellestirme: bölüm gizlenir ve düzen kaydedilir', () => {
    cy.viewport(1440, 900)
    anasayfaAc()

    cy.get('[data-test="kokpit-menu"]').click()
    cy.get('[data-test="kokpit-ozellestir"]').click()
    cy.get('[data-test="kokpit-ozellestirme"]').should('be.visible')

    cy.get('[data-test="ozellestirme-gorunurluk-karMarj"]').uncheck({ force: true })
    cy.get('[data-test="kokpit-bolum-karMarj"]').should('not.exist')
    cy.get('[data-test="kokpit-tab-karMarj"]').should('not.exist')
    // Lazy mount: yalnız aktif panel DOM'da kalır (sekme sayısı 3'e düşer).
    cy.get('[data-test="kokpit-bolumler"] > *').should('have.length', 1)
    cy.get('[data-test="kokpit-sekmeler"] [role="tab"]').should('have.length', 3)

    cy.get('[data-test="ozellestirme-kaydet"]').click()
    cy.wait('@tercihKaydet').then(({ request }) => {
      expect(request.body.duzen.gorunurBolumler).not.to.include('karMarj')
    })
    cy.get('[data-test="kokpit-ozellestirme"]').should('not.exist')
    // Ozellestirme kapandiktan sonra kalan son sekme tam genislikte gorunur.
    sonDetayKartiTamGenislik('faturaSiparis')
  })

  it('kokpit-canli-yenileme: yenile düğmesi kokpiti tazeler', () => {
    cy.viewport(1440, 900)
    anasayfaAc()

    cy.get('[data-test="kokpit-yenile"]').click()
    cy.wait('@kokpit')
    cy.get('[data-test="finans-ozet-bandi"]').should('be.visible')
  })

  it('kokpit-hizli-islemler: tahsilat ve onay diyalogları açılır', () => {
    cy.viewport(1440, 900)
    anasayfaAc()

    cy.get('[data-test="hizli-tahsilat"]').click()
    cy.get('[data-test="hizli-tahsilat-katman"]').should('be.visible')
    cy.get('[data-test="hizli-tahsilat-kapat"]').click()
    cy.get('[data-test="hizli-tahsilat-katman"]').should('not.exist')

    cy.get('[data-test="hizli-onaylar"]').click()
    cy.get('[data-test="kokpit-onay-katman"]').should('be.visible')
    cy.get('[data-test="kokpit-onay-kapat"]').click()
    cy.get('[data-test="kokpit-onay-katman"]').should('not.exist')
  })

  it('kokpit-hizli-islemler-user: onaysiz ve yetkisiz kullaniciya bos CTA gosterilmez', () => {
    cy.viewport(1440, 900)
    anasayfaAc(userOturumVerisi, { ...kokpitVerisi, karMarj: null })

    // Finans/masraf/onay islemleri ADMIN veya MUHASEBE ister; yetkisiz USER'da
    // fatura yazma izni de yoksa hicbir olu aksiyon gosterilmez, not gorunur.
    for (const secici of [
      'hizli-onaylar',
      'hizli-tahsilat',
      'hizli-odeme',
      'hizli-yeni-fatura',
      'hizli-masraf'
    ]) {
      cy.get(`[data-test="${secici}"]`).should('not.exist')
    }
    cy.get('[data-test="hizli-yetki-yok"]').should('be.visible')
    // Yetkisiz rolde kar/marj gelmez: 3 sekme kalir, son kart yarim satir boslugu birakmaz.
    cy.get('[data-test="kokpit-bolum-karMarj"]').should('not.exist')
    cy.get('[data-test="kokpit-sekmeler"] [role="tab"]').should('have.length', 3)
    cy.get('[data-test="kokpit-bolumler"] > *').should('have.length', 1)
    sonDetayKartiTamGenislik('faturaSiparis')
  })

  it('kokpit-hizli-islemler-user-yetkili: yalniz fatura aksiyonu kalir, birincil ve tam genislik olur', () => {
    cy.viewport(1440, 900)
    const yetkiliUser = { ...userOturumVerisi, yetkiler: ['FATURA_READ', 'FATURA_WRITE'] }
    anasayfaAc(yetkiliUser, { ...kokpitVerisi, karMarj: null }, [
      { ad: 'USER', yetkiler: [{ kod: 'FATURA_READ' }, { kod: 'FATURA_WRITE' }] }
    ])
    cy.wait('@rolYetkileri')

    cy.get('[data-test="kokpit-hizli-islemler"] .hizli-islem').should('have.length', 1)
    cy.get('[data-test="hizli-yeni-fatura"]')
      .should('be.visible')
      .and('have.class', 'hizli-islem--birincil')
      .then(($el) => {
        const kart = $el[0].getBoundingClientRect()
        const liste = $el[0].closest('.hizli-liste').getBoundingClientRect()
        expect(kart.width, 'tam genislik').to.be.closeTo(liste.width, 2)
      })
    for (const secici of ['hizli-onaylar', 'hizli-tahsilat', 'hizli-odeme', 'hizli-masraf']) {
      cy.get(`[data-test="${secici}"]`).should('not.exist')
    }
    cy.get('[data-test="kokpit-bolum-karMarj"]').should('not.exist')
    cy.get('[data-test="kokpit-sekmeler"] [role="tab"]').should('have.length', 3)
    cy.get('[data-test="kokpit-bolumler"] > *').should('have.length', 1)
    sonDetayKartiTamGenislik('faturaSiparis')
  })

  it('kokpit-820px: ust bar statik, ikon hedefleri 44px, sabit bar cakismasi yok', () => {
    cy.viewport(820, 1180)
    anasayfaAc()

    cy.get('[data-test="kokpit-global-filtre"]').should('have.css', 'position', 'static')
    // Hedef tam 44 px.
    cy.get('[data-test="kokpit-global-filtre"] .kokpit-ikon-buton')
      .should('have.length.at.least', 2)
      .each(($el) => {
        const stil = window.getComputedStyle($el[0])
        expect(parseFloat(stil.width), 'ikon hedefi genişliği').to.be.at.least(44)
        expect(parseFloat(stil.height), 'ikon hedefi yüksekliği').to.be.at.least(44)
      })
    // 900 px altinda kabuk sabit ust bara gecer; ust bar statik kalir.
    cy.get('.sidebar').should('be.visible').then(($sidebar) => {
      cy.get('[data-test="kokpit-global-filtre"]').then(($filtre) => {
        const bar = $sidebar[0].getBoundingClientRect()
        const filtre = $filtre[0].getBoundingClientRect()
        expect(filtre.top, 'ust bar ile çakışma').to.be.at.least(bar.bottom - 0.5)
      })
    })
    yatayTasmaYok()
  })

  it('kokpit-kpi-kirilim: odak metrik tam satir, 1152 iki kolon, 1440 uc kolon', () => {
    const izgaraKolonlari = () => cy.get('[data-test="finans-ust"]').then(($el) => (
      window.getComputedStyle($el[0]).gridTemplateColumns.split(' ').filter(Boolean)
    ))

    cy.viewport(1152, 900)
    anasayfaAc()
    izgaraKolonlari().should('have.length', 2)

    cy.viewport(1440, 900)
    anasayfaAc()
    izgaraKolonlari().should('have.length', 3)
    // Odak metrik (ilk kart) tum izgara satirini kaplar.
    cy.get('[data-test="kpi-ciro"]').then(($el) => {
      const kart = $el[0].getBoundingClientRect()
      const izgara = $el[0].parentElement.getBoundingClientRect()
      expect(kart.width).to.be.at.least(izgara.width - 2)
    })
  })

  it('kokpit-ust-bar-kayar: 1440 ve 1024 kaydirinca ust bar yukari kayar', () => {
    for (const genislik of [1440, 1024]) {
      cy.viewport(genislik, 900)
      anasayfaAc()
      cy.get('[data-test="kokpit-global-filtre"]').should('have.css', 'position', 'relative')
      cy.scrollTo(0, 400)
      cy.window().its('scrollY').should('be.greaterThan', 0)
      cy.get('[data-test="kokpit-global-filtre"]').should(($el) => {
        const top = $el[0].getBoundingClientRect().top
        expect(top, `${genislik}px ust bar top`).to.be.lessThan(0)
      })
    }
  })

  it('kokpit-390px: yatay tasma yok, mobil sikistirma uygulanir', () => {
    cy.viewport(390, 844)
    anasayfaAc()

    yatayTasmaYok()
    cy.get('[data-test="kokpit-bolumler"]').should(($grid) => {
      const kolonlar = window.getComputedStyle($grid[0]).gridTemplateColumns.split(' ').filter(Boolean)
      expect(kolonlar.length).to.eq(1)
    })
    // Mobil: akış 5 kayıt, bekleyen işler 3 kayıt + "tümünü gör".
    cy.get('[data-test="kokpit-akis"] [data-test^="akis-oge-"]').should('have.length', 5)
    cy.get('[data-test="kokpit-bekleyen-isler"] [data-test^="bekleyen-oge-"]').should('have.length', 3)
    cy.get('[data-test="bekleyen-tumunu-gor"]').should('be.visible')
    // Hızlı işlemler mobilde tek kolon sakin liste (Aksiyon Merkezi).
    cy.get('[data-test="kokpit-hizli-islemler"] .hizli-liste').should(($liste) => {
      const stil = window.getComputedStyle($liste[0])
      expect(stil.display).to.eq('flex')
      expect(stil.flexDirection).to.eq('column')
    })
    cy.get('[data-test="hizli-tahsilat"]').then(($el) => {
      const dugme = $el[0].getBoundingClientRect()
      const liste = $el[0].parentElement.getBoundingClientRect()
      expect(dugme.width).to.be.at.least(liste.width - 2)
    })
    yatayTasmaYok()
  })

  it('390px viewportta yatay tasma olmaz', () => {
    cy.viewport(390, 844)
    anasayfaAc()
    cy.get('[data-test="dashboard-kokpit"]', { timeout: 20000 }).should('exist')
    cy.document().then((doc) => {
      expect(doc.documentElement.scrollWidth).to.be.at.most(390)
    })
    yatayTasmaDenetimi()
    cy.get('[data-test="kokpit-global-filtre"]').should('have.css', 'position', 'static')
  })

  it('kokpit-genis-ekran: 1920, 2560 ve 3840ta icerik genisler, tasma olmaz', () => {
    const beklenen = [
      // Global zoom kaldirildi: sidebar 230 CSS px, icerik alani bir miktar daraldi.
      { genislik: 1920, enAz: 1600, enCok: 1720 },
      { genislik: 2560, enAz: 2200, enCok: 2350 },
      // 4K: 2800 CSS tavan
      { genislik: 3840, enAz: 2700, enCok: 2850 }
    ]
    for (const { genislik, enAz, enCok } of beklenen) {
      cy.viewport(genislik, 1080)
      anasayfaAc()
      yatayTasmaYok()
      cy.get('.kokpit-sayfa').then(($el) => {
        const icerikGenisligi = $el[0].getBoundingClientRect().width
        expect(icerikGenisligi, `${genislik}px içerik genişliği`).to.be.within(enAz, enCok)
      })
      if (genislik >= 2300) {
        // ≥2300: akış iki iç kolona bölünür, hero sağ rayı 540px'te kapanır.
        cy.get('.akis-gruplar').should('have.css', 'column-count', '2')
        cy.get('.kokpit-hero-sag').should(($el) => {
          const stil = $el[0].ownerDocument.defaultView.getComputedStyle($el[0])
          expect(parseFloat(stil.width), 'hero sağ kolon genişliği').to.be.at.most(540.5)
        })
      }
    }
  })

  it('kokpit-nakit-serit: 1440x900 ilk ekranda projeksiyon seridi', () => {
    cy.viewport(1440, 900)
    anasayfaAc()

    cy.get('[data-test="kokpit-nakit-serit"]')
      .should('be.visible')
      .then(($el) => {
        const kutu = $el[0].getBoundingClientRect()
        expect(kutu.bottom, 'nakit seridi fold icinde').to.be.at.most(900)
      })
    cy.get('[data-test="kokpit-nakit-serit-grafik"]').should('exist')
    cy.get('[data-test="kokpit-nakit-serit-detay"]')
      .should('be.visible')
      .and('have.attr', 'href', '/kasa')
  })

  it('kokpit-excel: dışa aktarma isteği gönderilir', () => {
    cy.viewport(1440, 900)
    anasayfaAc()

    cy.get('[data-test="kokpit-menu"]').click()
    cy.get('[data-test="kokpit-excel"]').click()
    cy.wait('@excel')
  })

  it('bildirim-zili: panel zile bagli acilir, orta kisim kayar, tasmaz', () => {
    cy.viewport(1440, 900)
    const bildirimler = Array.from({ length: 12 }, (_, i) => ({
      id: i + 1,
      tur: i % 2 === 0 ? 'STOK' : 'FATURA',
      baslik: `Bildirim ${i + 1}`,
      mesaj: `Mesaj ${i + 1}`,
      tarih: '2026-10-28T10:00:00'
    }))
    anasayfaAc(oturumVerisi, kokpitVerisi, null, bildirimler)

    // Giris animasyonu (translate/scale) bitmeden olcum alma: transform
    // getBoundingClientRect'i gecici olarak kaydirir.
    const animasyonBitti = () => cy.get('.bildirim-panel').should(($el) => {
      expect($el[0].classList.contains('panel-enter-active'), 'giris animasyonu bitti').to.equal(false)
    })

    cy.get('.bildirim-zili > button').click()
    cy.get('.bildirim-panel').should('be.visible')
    animasyonBitti()
    cy.get('[data-test="bildirim-panel-sayi"]').should('contain', '12')
    cy.get('.bildirim-panel .panel-ok').should('exist')
    cy.get('.bildirim-panel .panel-kaydir').should('exist')

    cy.get('.bildirim-zili > button').then(($zil) => {
      const bell = $zil[0].getBoundingClientRect()
      cy.get('.bildirim-panel').then(($panel) => {
        const el = $panel[0]
        const panel = el.getBoundingClientRect()
        expect(panel.bottom, 'panel zilin 10px ustunde').to.be.closeTo(bell.top - 10, 2)
        expect(panel.left, 'panel sol kenar').to.be.closeTo(12, 1)
        expect(panel.width, 'panel genisligi').to.be.at.most(360)
        expect(panel.right, 'panel sag kenar viewport icinde').to.be.at.most(1440)
        expect(panel.top, 'panel ust kenar viewport icinde').to.be.at.least(0)

        const ok = el.querySelector('.panel-ok').getBoundingClientRect()
        expect((ok.left + ok.right) / 2, 'centik zil merkezinde').to.be.closeTo(
          bell.left + bell.width / 2,
          3
        )

        // Uzun listede yalniz orta bolum kayar; baslik ve alt buton sabit kalir.
        const baslik = el.querySelector('.panel-baslik').getBoundingClientRect()
        const alt = el.querySelector('.panel-alt').getBoundingClientRect()
        const kaydir = el.querySelector('.panel-kaydir')
        expect(kaydir.scrollHeight, 'liste kaydirilabilir').to.be.greaterThan(kaydir.clientHeight)
        kaydir.scrollTop = kaydir.scrollHeight
        expect(el.querySelector('.panel-baslik').getBoundingClientRect().top, 'baslik sabit')
          .to.be.closeTo(baslik.top, 0.5)
        expect(el.querySelector('.panel-alt').getBoundingClientRect().bottom, 'alt sabit')
          .to.be.closeTo(alt.bottom, 0.5)
        kaydir.scrollTop = 0

        // Alt buton ve etiketi panel icine sigar.
        const btn = el.querySelector('[data-test="bildirim-tum-ayarlar"]')
        const etiket = btn.querySelector('.p-button-label') || btn
        const btnKutu = btn.getBoundingClientRect()
        const etiketKutu = etiket.getBoundingClientRect()
        expect(etiketKutu.left, 'etiket buton icinde').to.be.at.least(btnKutu.left - 0.5)
        expect(etiketKutu.right, 'etiket buton icinde').to.be.at.most(btnKutu.right + 0.5)
        expect(btnKutu.right, 'buton panel icinde').to.be.at.most(panel.right + 0.5)
        expect(btnKutu.bottom, 'buton panel icinde').to.be.at.most(panel.bottom + 0.5)
      })
    })
    yatayTasmaYok()

    // Zil tekrar tiklaninca kapanir; disari tiklama ve Escape de kapatir.
    cy.get('.bildirim-zili > button').click()
    cy.get('.bildirim-panel').should('not.exist')

    cy.get('.bildirim-zili > button').click()
    cy.get('.bildirim-panel').should('be.visible')
    cy.document().then((doc) => doc.body.click())
    cy.get('.bildirim-panel').should('not.exist')

    cy.get('.bildirim-zili > button').click()
    cy.get('.bildirim-panel').should('be.visible')
    cy.get('body').type('{esc}')
    cy.get('.bildirim-panel').should('not.exist')

    // 390x844: mobil cekmece acikken zil gorunur; panel viewport icine sigar.
    cy.viewport(390, 844)
    cy.get('.hamburger-btn').should('be.visible').click()
    cy.get('.sidebar.mobil-acik').should('exist')
    cy.get('.bildirim-zili > button').should('be.visible').click()
    cy.get('.bildirim-panel').should('be.visible')
    animasyonBitti()
    cy.get('.bildirim-zili > button').then(($zil) => {
      const bell = $zil[0].getBoundingClientRect()
      cy.get('.bildirim-panel').then(($panel) => {
        const panel = $panel[0].getBoundingClientRect()
        expect(panel.bottom, 'mobil panel zilin 10px ustunde').to.be.closeTo(bell.top - 10, 2)
        expect(panel.left, 'mobil panel sol kenar').to.be.closeTo(12, 1)
        expect(panel.width, 'mobil panel genisligi').to.be.at.most(360)
        expect(panel.right, 'mobil panel sag kenar').to.be.at.most(390)
        expect(panel.top, 'mobil panel ust kenar').to.be.at.least(0)
      })
    })
    yatayTasmaYok()
    cy.get('.bildirim-zili > button').click()
    cy.get('.bildirim-panel').should('not.exist')

    // Bos liste: 1920x1080'de kisa, ortalanmis bos durum; panel yine zile bagli.
    cy.viewport(1920, 1080)
    anasayfaAc(oturumVerisi, kokpitVerisi, null, [])
    cy.get('.bildirim-zili > button').click()
    cy.get('.bildirim-panel').should('be.visible')
    animasyonBitti()
    cy.get('.panel-bos').should('be.visible')
    cy.get('.panel-bos-ikon').then(($ikon) => {
      const kutu = $ikon[0].getBoundingClientRect()
      expect(kutu.width, 'bos ikon genisligi').to.be.closeTo(44, 1)
      expect(kutu.height, 'bos ikon yuksekligi').to.be.closeTo(44, 1)
    })
    cy.get('.bildirim-panel').should(($panel) => {
      const panel = $panel[0].getBoundingClientRect()
      const bell = $panel[0].ownerDocument.querySelector('.bildirim-zili > button').getBoundingClientRect()
      expect(panel.bottom, '1920 panel zilin 10px ustunde').to.be.closeTo(bell.top - 10, 2)
      expect(panel.left, '1920 panel sol kenar').to.be.closeTo(12, 1)
      expect(panel.right, '1920 panel sag kenar').to.be.at.most(1920)
      expect(panel.height, 'bos durum paneli asiri yuksek degil').to.be.at.most(300)
    })

    // Panel acikken viewport kuculurse resize ile yeniden konumlanir.
    cy.viewport(1280, 720)
    cy.get('.bildirim-panel').should(($panel) => {
      const panel = $panel[0].getBoundingClientRect()
      const bell = $panel[0].ownerDocument.querySelector('.bildirim-zili > button').getBoundingClientRect()
      expect(panel.bottom, '1280 panel zilin 10px ustunde').to.be.closeTo(bell.top - 10, 2)
      expect(panel.left, '1280 panel sol kenar').to.be.closeTo(12, 1)
      expect(panel.right, '1280 panel sag kenar').to.be.at.most(1280)
      expect(panel.top, '1280 panel ust kenar').to.be.at.least(0)
    })

    // Acik tema: konum degismez, kart zemini tema tokenindan gelir.
    cy.document().then((doc) => doc.documentElement.setAttribute('data-theme', 'light'))
    cy.get('.bildirim-panel').should(($panel) => {
      const panel = $panel[0].getBoundingClientRect()
      const bell = $panel[0].ownerDocument.querySelector('.bildirim-zili > button').getBoundingClientRect()
      expect(window.getComputedStyle($panel[0]).backgroundColor, 'acik tema kart zemini')
        .to.eq('rgb(255, 255, 255)')
      expect(panel.bottom, 'acik tema konumu degismez').to.be.closeTo(bell.top - 10, 2)
    })
  })
})
