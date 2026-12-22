describe('Hızlı Satış (POS)', () => {
  const urun = {
    id: 1,
    ad: 'Test Ürün',
    stokKodu: 'STK-1',
    barkod: '1234567890',
    fiyat: 100,
    satisFiyati: 100,
    miktar: 50,
    birim: 'Adet',
    kategori: 'Gıda',
    marka: 'Güneş',
    stokGrubu: 'Mamul'
  }

  const stoksuzUrun = {
    id: 2,
    ad: 'Zzz Stoksuz Ürün',
    stokKodu: 'STK-2',
    barkod: '2222222222',
    fiyat: 50,
    satisFiyati: 50,
    miktar: 0,
    birim: 'Adet',
    kategori: 'Ambalaj',
    marka: 'Marmara',
    stokGrubu: 'Aksesuar'
  }

  // Barkodu olmayan urun: etikette stok kodu kodlanir, tarama stok koduyla bulmali.
  const kodluUrun = {
    id: 3,
    ad: 'Kodlu Ürün',
    stokKodu: 'MDF-18',
    barkod: '',
    fiyat: 75,
    satisFiyati: 75,
    miktar: 10,
    birim: 'Adet',
    kategori: 'Yapı',
    marka: 'VidaSan',
    stokGrubu: 'Hammadde'
  }

  const tusGonder = (key, ek = {}) => {
    cy.window().then((win) => {
      win.dispatchEvent(new KeyboardEvent('keydown', { key, bubbles: true, ...ek }))
    })
  }

  beforeEach(() => {
    cy.girisYap()
    // POS katalog uclari (filtreli + ara + dagilim + en-cok-satanlar + legacy getAll)
    // TEK yerden mock'lanir; aksi halde barkod taramasi "bulunamadi" diyip
    // "Yeni Urun Olustur" diyalogu aciliyordu ve sonraki type() mask'e takiliyordu.
    cy.posKatalogMockla([urun, stoksuzUrun, kodluUrun])
    cy.intercept('POST', '/api/faturalar', {
      statusCode: 200,
      body: { id: 99, faturaNumarasi: 'FTR-TEST-0001' }
    }).as('satisOlustur')
    // Sofor listesi + teslimat kaydi (POS'tan sofor atama akisi)
    cy.intercept('GET', '/api/drivers', {
      statusCode: 200,
      body: [{ id: 5, ad: 'Ali Şoför', rol: 'DRIVER', bekleyenTeslimatSayisi: 0 }]
    }).as('suruculer')
    cy.intercept('POST', '/api/deliveries', { statusCode: 201, body: { id: 1 } }).as('teslimatOlustur')
    // Fiş yazdırma izi: mock'lanmazsa 401 döner ve global oturum kapatma devreye girer.
    cy.intercept('POST', '/api/faturalar/*/yazdirma', { statusCode: 200, body: {} }).as('yazdirmaKaydet')
    cy.visit('/hizli-satis')
    // Yazdirma penceresini etkisiz kil
    cy.window().then((win) => {
      cy.stub(win, 'print')
      cy.stub(win, 'open').returns({
        document: { write() {}, close() {} },
        focus() {},
        print() {}
      })
    })
  })

  it('POS ekranı yüklenir', () => {
    cy.get('.pos-container').should('exist')
    cy.contains('Hızlı Satış').should('exist')
    // Bölüm varsayılanları: müşteri, sepet ve ödeme AÇIK gelir (kasiyer her şeyi görür).
    cy.contains('.pos-bolum-baslik', 'Müşteri').should('have.attr', 'aria-expanded', 'true')
    cy.get('.sepet-baslik .katlanir-ikon-btn').should('have.attr', 'aria-expanded', 'true')
    // Yeni akis: odeme paneli yerine tek "Odeme Al" aksiyonu var.
    cy.get('.yeni-odeme-btn').should('be.visible').and('contain', 'Ödeme Al')
  })

  it('kısayol ipucu şeridi düğme ile açılıp kapatılabilir', () => {
    cy.get('.pos-ipucu').should('not.exist')
    cy.get('.pos-ipucu-btn').click()
    cy.get('.pos-ipucu').should('be.visible')
    cy.get('.pos-ipucu-kapat').click()
    cy.get('.pos-ipucu').should('not.exist')
  })

  // Faz4: "?" artık POS'ta global KisayolRehberi'ni degil YEREL ipucu seridini
  // acar (useKisayollar'daki `ipucu` eylemi). Once ipucu yalnizca dugmeyle
  // acilabiliyordu; belgede "?" kisayolu varmis gibi anlatiliyordu.
  it('"?" yerel kısayol ipucu şeridini açar', () => {
    // `useKisayollar`da `?` isleyicisi `girdiMi()` kontrolune takilir
    // (`document.activeElement`). Barkod alani otomatik odakli oldugu icin once
    // odagi birakmak gerekir; yoksa `?` metin alanina yazilir.
    // Barkod alani otomatik odakli oldugu icin once odagi birakmak gerekir;
    // yoksa `?` metin alanina yazilir. `.blur()` odakli eleman ister; garanti
    // icin once `.focus()`.
    cy.get('input.komut-kutu-girdi').focus().blur()
    cy.get('.pos-ipucu').should('not.exist')
    cy.get('body').type('?')
    cy.get('.pos-ipucu').should('be.visible')
    // Yeni kisayollar seritte gorunmeli
    cy.get('.pos-ipucu').should('contain', 'F8').and('contain', 'F11').and('contain', 'F7')
    cy.get('.pos-ipucu-kapat').click()
    cy.get('.pos-ipucu').should('not.exist')
  })

  // Faz4: urun izgarasi klavyeye acildi. Once kartlar YALNIZCA fareyle
  // secilebiliyordu; ok tuslari sepette geziyordu.
  it('↓ ile ürün ızgarasına girilir ve ok tuşları kartı gezer', () => {
    // Urun katalogu asenkron yuklenir; islem oncesi kartlarin gelmesini bekle.
    cy.get('.product-card').should('have.length.at.least', 1)
    cy.get('input.komut-kutu-girdi').focus().type('{downarrow}')
    // Odakli kart isaretlenmeli
    cy.get('.product-grid .izgara-odakli').should('have.length', 1)
    cy.get('.product-grid .izgara-odakli .product-name').then(($ad) => {
      const ilkAd = $ad.text()
      tusGonder('ArrowDown')
      cy.get('.product-grid .izgara-odakli .product-name').should('not.have.text', ilkAd)
      tusGonder('ArrowUp')
      cy.get('.product-grid .izgara-odakli .product-name').should('have.text', ilkAd)
    })
  })

  it('ızgarada Enter ürünü sepete ekler', () => {
    cy.get('.product-card').should('have.length.at.least', 1)
    cy.get('input.komut-kutu-girdi').focus().type('{downarrow}')
    cy.get('.product-grid .izgara-odakli .product-name').then(($ad) => {
      const ad = $ad.text()
      tusGonder('Enter')
      cy.get('.sepet-item').should('have.length', 1)
      cy.get('.sepet-item').should('contain', ad)
    })
  })

  // Faz4: hizli adet. Once 20 adet almak icin karti 20 kez tiklamak gerekiyordu.
  it('ızgarada rakam + Enter miktarlı ekleme yapar', () => {
    cy.get('.product-card').should('have.length.at.least', 1)
    cy.get('input.komut-kutu-girdi').focus().type('{downarrow}')
    // Izgara STOKTA OLAN ilk karta odaklanir (stoksuz kart Enter'de sadece
    // uyari uretirdi; kasiyer olu secimle karsilasmasin diye).
    cy.get('.product-grid .izgara-odakli').should('not.have.class', 'stok-yok')

    tusGonder('5')
    cy.get('.product-grid .izgara-odakli').then(($k) => {
      const ad = $k.find('.product-name').text()
      tusGonder('Enter')
      cy.get('.sepet-item').should('have.length', 1)
      cy.get('.sepet-item').should('contain', ad)
      // REDTEAM/Faz2: adet girdisi `PosAdetGirisi` bilesenine tasindi.
      cy.get('.sepet-item .adet-girdi').should('have.value', '5')
    })
  })

  it('sağ tık adet penceresini açar', () => {
    cy.get('.product-card').should('have.length.at.least', 1)
    cy.contains('.product-card', 'Test Ürün').rightclick()
    cy.get('.adet-popover').should('be.visible')
    cy.get('.adet-popover-ad').should('contain', 'Test Ürün')
    cy.get('.adet-popover-govde').should('exist')
    // Vazgeç ile kapanır
    cy.get('.adet-popover').contains('button', 'İptal').click()
    cy.get('.adet-popover').should('not.exist')
  })

  // Faz4: geri al artik klavyeye bagli. Once yalnizca fare ile basilabiliyordu.
  it('G ile son satır işlemi geri alınır', () => {
    cy.get('input.komut-kutu-girdi').type('1234567890{enter}')
    cy.get('.sepet-item').should('have.length', 1)
    // Delete aktif satir uzerinde calisir; satiri sec (tutara tiklamak satiri
    // aktive eder, urun adi dugmesine denk gelmez).
    cy.get('.sepet-item').first().find('.sepet-tutar').click()
    cy.get('.sepet-item.aktif-satir').should('exist')
    tusGonder('Delete')
    cy.get('.sepet-item').should('have.length', 0)
    // Silinen satır G ile geri gelir
    tusGonder('g')
    cy.get('.sepet-item').should('have.length', 1)
    cy.get('.sepet-item').should('contain', 'Test Ürün')
  })

  it('D ile aktif satır çoğaltılır ve G ile çoğaltma geri alınır', () => {
    cy.get('input.komut-kutu-girdi').type('1234567890{enter}')
    cy.get('.sepet-item').should('have.length', 1)
    cy.get('.sepet-item').first().find('.sepet-tutar').click()
    cy.get('.sepet-item.aktif-satir').should('exist')
    tusGonder('d')
    cy.get('.sepet-item').should('have.length', 2)
    // Çoğaltma geri alınması KOPYAYI kaldırmalı, yenisini eklememeli
    tusGonder('g')
    cy.get('.sepet-item').should('have.length', 1)
  })

  // Faz4: F8 fiş yazdırma. Once buton "Yazdır (F9)" etiketliydi ama F9
  // satisi tamamliyordu; yazdirma yalnizca Ctrl+P ile mumkundu.
  it('F8 fiş yazdırma kısayolu çalışır (yanlış F9 etiketi düzeltildi)', () => {
    cy.get('.pos-container').should('exist')
    cy.get('input.komut-kutu-girdi').type('1234567890{enter}')
    cy.get('.sepet-item').should('have.length', 1)
    // `window.open` ve `print` zaten `beforeEach`'te stub'lanir; burada tekrar
    // sarmak "already wrapped" hatasi verir.
    tusGonder('F8')
    // Fiş bölümü görünür olmalı ve düğme artık F8'i yazmalı
    cy.get('details.fis-detay').should('exist')
    cy.contains('.fis-ayarlar button', 'F8').should('exist')
    cy.contains('.fis-ayarlar button', 'F9').should('not.exist')
  })

  it('F7 bugünkü satışlar diyaloğunu açar', () => {
    cy.get('.pos-container').should('exist')
    tusGonder('F7')
    cy.get('.p-dialog').should('be.visible')
    cy.get('.p-dialog').should('contain', 'Bugünkü')
  })

  // Faz4: ödeme yöntemi T (taksit) kısayolu eklendi; N/K/H vardı, T yoktu.
  it('T taksit ödeme yöntemini seçer', () => {
    cy.get('.pos-container').should('exist')
    cy.get('input.komut-kutu-girdi').type('1234567890{enter}')
    cy.get('.sepet-item').should('have.length', 1)
    cy.get('.yeni-odeme-btn').click()
    tusGonder('t')
    cy.get('.odeme-yontem-btn.active').should('contain', 'Taksit')
    // Taksit alanlari acilir (kurum / tutar / taksit sayisi)
    cy.get('.taksit-panel').scrollIntoView().should('be.visible')
  })

  it('F2 sepeti temizler', () => {
    cy.get('input.komut-kutu-girdi').type('1234567890{enter}')
    cy.get('.sepet-item').should('have.length', 1)
    tusGonder('F2')
    cy.get('.sepet-item').should('have.length', 0)
    cy.contains('Sepete ürün ekleyin').should('exist')
  })

  it('barkod ile ürün ekleyip perakende satışı tamamlar', () => {
    cy.get('input.komut-kutu-girdi').type('1234567890{enter}')
    cy.get('.sepet-item').should('have.length', 1)

    // Müşteri yerine Perakende moduna geç
    cy.get('.musteri-modu').contains('Perakende').click()
    cy.get('.yeni-odeme-btn').click()
    cy.get('[data-test="pos-odeme-tamamla"]').click()

    cy.wait('@satisOlustur').its('response.statusCode').should('eq', 200)
    cy.get('.satis-ozet').should('be.visible')
    cy.contains('FTR-TEST-0001').should('exist')
  })

  // Faz6: odeme akisi tek yoldan tamamlanir; ozet kapaninca kasiyer yeni
  // okutmaya hazir olmali (fareyle kutuya tiklamak zorunda kalmadan).
  it('satış özeti kapanınca barkod alanına odak döner', () => {
    cy.get('input.komut-kutu-girdi').type('1234567890{enter}')
    cy.get('.sepet-item').should('have.length', 1)
    cy.get('.musteri-modu').contains('Perakende').click()
    cy.get('.yeni-odeme-btn').click()
    cy.get('[data-test="pos-odeme-tamamla"]').click()
    cy.wait('@satisOlustur')

    cy.contains('.p-dialog button', 'Yeni Satış').click()
    cy.get('.satis-ozet').should('not.exist')
    cy.focused().should('have.class', 'komut-kutu-girdi')
  })

  // Faz6: fis YALNIZ sepette urun varken basilabiliyordu. Satistan sonra sepet
  // temizlendigi icin "fisi tekrar ver" istegi karsilanamiyordu.
  it('satıştan sonra fiş yeniden yazdırılabilir', () => {
    cy.get('input.komut-kutu-girdi').type('1234567890{enter}')
    cy.get('.sepet-item').should('have.length', 1)
    cy.get('.musteri-modu').contains('Perakende').click()
    cy.get('.yeni-odeme-btn').click()
    cy.get('[data-test="pos-odeme-tamamla"]').click()
    cy.wait('@satisOlustur')
    cy.contains('.p-dialog button', 'Yeni Satış').click()

    // Sepet bos ama fis bolumu (son satis snapshot'i) duruyor.
    cy.get('.sepet-item').should('have.length', 0)
    cy.get('details.fis-detay').should('exist').and('contain', 'Test Ürün')
    cy.get('details.fis-detay .fis-ayarlar button').contains('F8').click({ force: true })
    cy.wait('@yazdirmaKaydet')
  })

  // Faz6: ad aramasinda ("vida") urun yoksa "Yeni Urun" formu ACILMAZ.
  it('ad aramasında eşleşme yoksa yeni ürün formu açılmaz', () => {
    cy.intercept('GET', '**/api/stoklar/ara*', { statusCode: 200, body: [] }).as('bosAra')
    cy.get('input.komut-kutu-girdi').type('olmayan urun{enter}')
    cy.get('.p-toast-message').should('contain', 'Bulunamadı')
    // Barkod benzeri olmadigi icin yeni urun diyalogu acilmaz.
    cy.get('.p-dialog').should('not.exist')
    cy.get('.sepet-item').should('have.length', 0)
  })

  // Faz6: basarili eklemeden sonra arama kutusu ve oneriler temizlenir; aksi
  // halde bir sonraki urune kadar izgara eski aramayla filtrelenmis kaliyordu.
  it('barkod okutulduktan sonra arama durumu sıfırlanır', () => {
    cy.get('input.komut-kutu-girdi').type('1234567890{enter}')
    cy.get('.sepet-item').should('have.length', 1)
    cy.get('input.komut-kutu-girdi').should('have.value', '')
    // Izgara tam listeye doner (3 mock urun).
    cy.get('.product-card').should('have.length', 3)
  })

  // Faz6: ad aramasi sonuc buldugunda ILK sonuc sepete eklenir (kasiyer
  // oneriden secmis gibi davranir); bos "yeni urun" formu ile karsilasmaz.
  it('ad aramasında ilk sonuç sepete eklenir', () => {
    cy.get('input.komut-kutu-girdi').type('vida{enter}')
    cy.get('.sepet-item').should('have.length', 1)
    cy.get('.sepet-item').should('contain', 'Test Ürün')
    cy.get('.p-dialog').should('not.exist')
  })

  // REDTEAM/Faz5: F9/F10 artik satisi TAMAMLAMAZ (kazara kayit engeli).
  // DAVRANIS DEGISIKLIGI: Musteri modu seciliyken musteri yoksa "Satisi Tamamla"
  // butonu artik DISABLED; eskiden tiklanip "Musteri gerekli" uyarisi cikiyordu.
  it('müşteri modu seçiliyken müşteri yoksa tamamlama engellenir', () => {
    cy.get('input.komut-kutu-girdi').type('1234567890{enter}')
    cy.get('.sepet-item').should('have.length', 1)
    // Varsayılan Perakende; müşteri-gerekli senaryosu için Müşteri moduna geç.
    cy.get('.musteri-modu').contains('Müşteri').click()
    // Ödeme akışı müşteri yokken açılmaz.
    cy.get('.yeni-odeme-btn').should('be.disabled')
    cy.get('@satisOlustur.all').should('have.length', 0)
  })

  it('F9 yalnızca ödeme durumunu değiştirir, satışı tamamlamaz', () => {
    cy.get('input.komut-kutu-girdi').type('1234567890{enter}')
    cy.get('.sepet-item').should('have.length', 1)
    tusGonder('F9')
    // Ödeme "Tam" seçilir ama satış OLUŞMAZ.
    cy.get('@satisOlustur.all').should('have.length', 0)
    cy.get('.yeni-odeme-btn').should('be.visible')
  })

  it('ürün kartları stok adedi, fiyat ve KDV notunu gösterir', () => {
    cy.get('.product-card').should('have.length', 3)
    cy.contains('.product-card', 'Test Ürün').within(() => {
      cy.get('.product-stok-satir').should('be.visible').and('contain', 'Stok: 50 Adet')
      cy.get('.product-price').should('contain', '100')
      cy.get('.kdv-not').should('be.visible')
      cy.get('.product-gorsel').should('exist')
    })
    // Stokta olmayan ürün görsel olarak işaretli ve stok satırı kırmızı olmalı
    cy.contains('.product-card', 'Zzz Stoksuz Ürün').within(() => {
      cy.get('.product-stok-satir').should('contain', 'Stok yok').and('have.class', 'yok')
    })
    cy.contains('.product-card', 'Zzz Stoksuz Ürün').should('have.class', 'stok-yok')
  })

  it('stokta olmayan ürün sepete eklenmez', () => {
    cy.contains('.product-card', 'Zzz Stoksuz Ürün').click()
    cy.get('.sepet-item').should('have.length', 0)
    cy.contains('stok kalmadı').should('exist')
  })

  it('barkodsuz üründe stok kodu ile tarama ürünü bulur', () => {
    // Etiketlerde barkod yerine stok kodu kodlanır; arama stok kodunu da kapsar.
    cy.get('input.komut-kutu-girdi').type('MDF-18{enter}')
    cy.get('.sepet-item').should('have.length', 1)
    cy.contains('.sepet-item', 'Kodlu Ürün').should('exist')
  })

  it('fiş modu (fiyatlı/fiyatsız) satış için geçici değiştirilebilir', () => {
    // Fiş modu, sipariş özeti sağ kolonda görünürken erişilebilir olmalı.
    cy.get('input.komut-kutu-girdi').type('1234567890{enter}')
    cy.get('.sepet-item').should('have.length', 1)
    cy.get('.fis-modu-satir').should('exist')
    cy.contains('.fis-modu-satir button', 'Fiyatlı').should('have.attr', 'aria-pressed', 'true')
    cy.contains('.fis-modu-satir button', 'Fiyatsız').scrollIntoView().click({ force: true })
    cy.contains('.fis-modu-satir button', 'Fiyatsız').should('have.attr', 'aria-pressed', 'true')
    cy.contains('.fis-modu-satir button', 'Fiyatlı').should('have.attr', 'aria-pressed', 'false')
  })

  it('filtreler ve tercihler popover ile yönetilir', () => {
    // Filtreler tek bir popover'da toplanır (araç çubuğu sade kalır)
    cy.get('.filtre-btn').click()
    cy.get('.filtre-panel').should('be.visible')
    cy.contains('.filtre-panel', 'Kategori').should('exist')
    cy.contains('.filtre-panel', 'Marka').should('exist')
    cy.contains('.filtre-panel', 'Stok Grubu').should('exist')
    cy.get('body').type('{esc}')

    // Tercihler tek menüde: büyük yazı, onay iste, otomatik yazdırma, kısayol ipucu
    cy.get('.pos-tercih-btn').click()
    cy.get('.tercih-panel').should('be.visible')
    cy.get('.tercih-satir').should('have.length', 4)
  })

  it('filtre seçenekleri ürün verisinden türetilir (tanım gerekmez)', () => {
    // Kategori hızlı çipleri ürünlerde yazılı değerlerden gelir.
    cy.contains('.kategori-cipler .kategori-cip', 'Gıda').should('exist')
    cy.contains('.kategori-cipler .kategori-cip', 'Yapı').should('exist')

    // Marka filtresi de ürün alanından türetilir.
    cy.get('.filtre-btn').click()
    cy.get('.filtre-panel .p-select').eq(1).click()
    cy.contains('.p-select-overlay .p-select-option', 'VidaSan').should('exist')
    cy.get('body').type('{esc}')
    cy.get('body').type('{esc}')
  })

  it('şoför seçilmeden satış tamamlanır ve teslimat kaydı açılmaz', () => {
    cy.get('input.komut-kutu-girdi').type('1234567890{enter}')
    cy.get('.sepet-item').should('have.length', 1)
    cy.get('.musteri-modu').contains('Perakende').click()
    cy.get('.yeni-odeme-btn').click()
    cy.get('[data-test="pos-odeme-tamamla"]').click()
    cy.wait('@satisOlustur')
    cy.get('@teslimatOlustur.all').should('have.length', 0)
  })

  it('şoför seçilince teslimat adresi zorunludur', () => {
    cy.get('input.komut-kutu-girdi').type('1234567890{enter}')
    cy.get('.musteri-modu').contains('Perakende').click()
    cy.contains('.pos-bolum-baslik', 'Teslimat').click()
    cy.get('#hizli-teslim-sofor').click()
    cy.contains('.p-select-overlay .p-select-option', 'Ali Şoför').click()
    cy.get('.yeni-odeme-btn').click()
    cy.get('[data-test="pos-odeme-tamamla"]').click()
    cy.contains('teslimat adresi zorunludur').should('exist')
    cy.get('@satisOlustur.all').should('have.length', 0)
  })

  it('şoför ve adres ile satışta teslimat kaydı açılır', () => {
    cy.get('input.komut-kutu-girdi').type('1234567890{enter}')
    cy.get('.musteri-modu').contains('Perakende').click()
    cy.contains('.pos-bolum-baslik', 'Teslimat').click()
    cy.get('#hizli-teslim-sofor').click()
    cy.contains('.p-select-overlay .p-select-option', 'Ali Şoför').click()
    cy.get('#hizli-teslim-adres').type('Test Mah. 1. Sok No:5')
    cy.get('.yeni-odeme-btn').click()
    cy.get('[data-test="pos-odeme-tamamla"]').click()
    cy.wait('@satisOlustur')
    cy.wait('@teslimatOlustur').its('request.body').then((body) => {
      expect(body.faturaId).to.eq(99)
      expect(body.driverId).to.eq(5)
      expect(body.teslimatAdresi).to.contain('Test Mah')
      expect(body.durum).to.eq('BEKLEMEDE')
    })
  })

  // FAZ C: komut yuzeyi (usePosKomut) — tek kutudan barkod / miktar / musteri.
  it('"N*barkod" komutu urunu N adet ekler', () => {
    cy.get('input.komut-kutu-girdi').type('3*1234567890{enter}')
    cy.get('.sepet-item').should('have.length', 1)
    cy.get('.sepet-item .adet-girdi').should('have.value', '3')
  })

  it('"barkod*N" (sonek) komutu da adedi uygular', () => {
    cy.get('input.komut-kutu-girdi').type('1234567890*4{enter}')
    cy.get('.sepet-item').should('have.length', 1)
    cy.get('.sepet-item .adet-girdi').should('have.value', '4')
  })

  it('"@ad" komutu musteri moduna gecirir', () => {
    cy.get('input.komut-kutu-girdi').type('@Ali Veli{enter}')
    cy.get('.musteri-modu').contains('Müşteri').should('have.attr', 'aria-pressed', 'true')
  })

  // FAZ G: kart modu (vitrin <-> yogun).
  it('kart modu butonu yogun/vitrin arasinda gecis yapar', () => {
    cy.get('.pos-container').should('not.have.class', 'pos-kart-yogun')
    cy.get('.kart-modu-btn').click()
    cy.get('.pos-container').should('have.class', 'pos-kart-yogun')
    cy.get('.kart-modu-btn').click()
    cy.get('.pos-container').should('not.have.class', 'pos-kart-yogun')
  })

  it('POS dar ekranlarda yatay taşma yapmaz', () => {
    cy.viewport(1280, 800)
    cy.visit('/hizli-satis')
    cy.window().then((win) => {
      expect(win.document.documentElement.scrollWidth).to.be.at.most(win.document.documentElement.clientWidth + 1)
    })
    cy.viewport(1024, 768)
    cy.window().then((win) => {
      expect(win.document.documentElement.scrollWidth).to.be.at.most(win.document.documentElement.clientWidth + 1)
    })
  })

  // Faz7: cekmece yalniz perdeye dokunarak kapaniyordu; kapali cekmece de
  // Tab/ekran okuyucu icin gezilebilir kaliyordu.
  it('mobil sepet çekmecesi inert olur, kapatma düğmesi ve Esc ile kapanır', () => {
    cy.viewport(1024, 800)
    cy.get('.pos-container').should('exist')
    cy.get('.pos-right').should('have.attr', 'inert')
    cy.get('.sepet-fab').click()
    cy.get('.pos-right').should('have.class', 'acik').and('not.have.attr', 'inert')
    cy.get('.sepet-drawer-kapat').should('be.visible')
    tusGonder('Escape')
    cy.get('.pos-right').should('not.have.class', 'acik')
    cy.get('.pos-right').should('have.attr', 'inert')
  })

  // Faz7: F4/Enter ile adet duzenleme OLU sinifa odaklaniyordu (`.sepet-adet-input`
  // hic render edilmiyordu); gercek girdi `.adet-girdi`.
  it('sepet satırında Enter adet girdisine odaklanır', () => {
    cy.get('input.komut-kutu-girdi').type('1234567890{enter}')
    cy.get('.sepet-item').should('have.length', 1)
    // Satir merkezine tiklamak artik urun adi butonuna denk geliyor
    // (`.sepet-ad-degistir`, `@click.stop` ile urun degistirme acar). Secim
    // icin etkilesimsiz tutar alanina tikla; davranis ayni.
    cy.get('.sepet-item').first().find('.sepet-tutar').click()
    cy.get('input.komut-kutu-girdi').focus().blur()
    tusGonder('Enter')
    cy.focused().should('have.class', 'adet-girdi')
  })

  // Faz7: siralama iki yonlu (fiyat artan secildiginde en ucuz once gelir).
  it('fiyat artan sıralaması en ucuz ürünü başa alır', () => {
    cy.get('.product-card').should('have.length.at.least', 2)
    cy.get('.siralama-dropdown').click()
    cy.contains('.p-select-overlay .p-select-option', 'Fiyat (düşük').click()
    cy.get('.product-card .product-name').first().should('contain', 'Zzz Stoksuz Ürün')
  })

  it('müşteri seçiliyken manuel birim fiyatı gecikmeli cari fiyatı tarafından ezilmez', () => {
    const cari = { id: 5, ad: 'Ayşe Yılmaz', tur: 'MUSTERI', bakiye: 0, sadakatPuan: 0 }
    cy.intercept('GET', '**/api/cari-hesaplar/5/fiyatlar', { statusCode: 200, body: [] })
    cy.intercept('GET', '**/api/cari-hesaplar/5', { statusCode: 200, body: cari }).as('cariDetay')
    cy.intercept('GET', '**/api/cari-hesaplar/filtreli*', {
      statusCode: 200,
      body: { content: [cari], totalElements: 1, totalPages: 1 }
    }).as('cariAra')
    // Cari fiyat geçmişi cevabı bilinçli GECİKTİRİLİR: kullanıcı cevap
    // gelmeden manuel fiyat yazar; cevap gelince değer korunmalıdır.
    cy.intercept(
      'GET',
      '**/api/faturalar/cari/5/stok/1/fiyat-gecmisi',
      {
        delay: 3000,
        statusCode: 200,
        body: { sonFiyat: 80, gecmis: [{ tarih: '2026-01-01' }] }
      }
    ).as('cariFiyatGecmisi')

    cy.visit('/hizli-satis?cariHesapId=5')
    cy.get('.secili-musteri-ad', { timeout: 15000 }).should('contain', 'Ayşe Yılmaz')

    cy.get('input.komut-kutu-girdi').type('1234567890{enter}')
    cy.get('.sepet-item').should('have.length', 1)
    cy.get('.sepet-item .fiyat-giris-input').clear().type('123,45{enter}')
    cy.get('.sepet-item .fiyat-giris-input').should('have.value', '123.45')
    cy.get('.sepet-item [data-test="sepet-manuel-rozet"]').should('contain', 'Manuel')
    cy.get('.sepet-item .fiyat-tip-select').should('have.value', 'Manuel Fiyat')

    // Gecikmeli cari cevabı geldikten sonra da manuel fiyat EZİLMEZ.
    cy.wait('@cariFiyatGecmisi', { timeout: 10000 })
    cy.get('.sepet-item .fiyat-giris-input').should('have.value', '123.45')
    cy.get('.sepet-item .fiyat-tip-select').should('have.value', 'Manuel Fiyat')
    // Cari geçmişi bilgisi yine doldurulur.
    cy.get('.sepet-item .sepet-son-alis').should('contain', '80')
  })
})
