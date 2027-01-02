import { describe, it, expect } from 'vitest'
import { usePosSepetParklari } from '../usePosSepetParklari.js'
import { bellekDeposu } from '../posDeposu.js'

const satir = (id, miktar = 1) => ({ id, ad: `Urun ${id}`, miktar })

describe('usePosSepetParklari', () => {
  it('sepeti park eder ve listeye ekler', () => {
    const p = usePosSepetParklari()
    const kayit = p.parkEt({ sepet: [satir(1)], musteri: { id: 9, ad: 'Ali' } })
    expect(kayit).toBeTruthy()
    expect(p.parklar.value).toHaveLength(1)
    expect(p.parklar.value[0].sepet[0].id).toBe(1)
    expect(p.parklar.value[0].musteri.ad).toBe('Ali')
  })

  it('parklanan sepet KOPYADIR (aktif sepet sonradan degisse de bozulmaz)', () => {
    const p = usePosSepetParklari()
    const aktif = [satir(1)]
    p.parkEt({ sepet: aktif })
    // Aktif sepet park sonrasi degistirilir.
    aktif[0].miktar = 99
    aktif.push(satir(2))
    expect(p.parklar.value[0].sepet).toHaveLength(1)
    expect(p.parklar.value[0].sepet[0].miktar).toBe(1)
  })

  it('park kopyasi manuel fiyat alanlarini korur', () => {
    const p = usePosSepetParklari()
    const aktif = [{ id: 1, ad: 'Urun 1', miktar: 1, fiyat: 120, fiyatTipi: 'Manuel Fiyat', fiyatManuel: true, fiyatlar: [{ ad: 'Manuel Fiyat', fiyat: 120 }] }]
    p.parkEt({ sepet: aktif })
    const park = p.parklar.value[0].sepet[0]
    expect(park.fiyatManuel).toBe(true)
    expect(park.fiyatTipi).toBe('Manuel Fiyat')
    expect(park.fiyat).toBe(120)
    expect(park.fiyatlar[0]).toEqual({ ad: 'Manuel Fiyat', fiyat: 120 })
  })

  it('park listesi ust sinirini asmaz', () => {
    const p = usePosSepetParklari({ maks: 2 })
    expect(p.parkEt({ sepet: [satir(1)] })).toBeTruthy()
    expect(p.parkEt({ sepet: [satir(2)] })).toBeTruthy()
    expect(p.parkEt({ sepet: [satir(3)] })).toBeNull()
    expect(p.parklar.value).toHaveLength(2)
    expect(p.doluMu.value).toBe(true)
  })

  it('devamEt parki dondurur ve listeden cikarir', () => {
    const p = usePosSepetParklari()
    const kayit = p.parkEt({ sepet: [satir(1)] })
    const geri = p.devamEt(kayit.id)
    expect(geri.sepet[0].id).toBe(1)
    expect(p.parklar.value).toHaveLength(0)
  })

  it('olmayan id ile devamEt null doner', () => {
    const p = usePosSepetParklari()
    expect(p.devamEt('yok')).toBeNull()
  })

  it('sil ve temizle', () => {
    const p = usePosSepetParklari()
    const a = p.parkEt({ sepet: [satir(1)] })
    p.parkEt({ sepet: [satir(2)] })
    p.sil(a.id)
    expect(p.parklar.value).toHaveLength(1)
    expect(p.parklar.value[0].sepet[0].id).toBe(2)
    p.temizle()
    expect(p.parklar.value).toHaveLength(0)
  })

  it('bos sepet de park edilebilir (kaza ile temizlige karsi)', () => {
    const p = usePosSepetParklari()
    const kayit = p.parkEt({})
    expect(kayit.sepet).toEqual([])
    expect(kayit.musteri).toBeNull()
  })

  it('depo verilince parklar kalicidir (yeni instance yukler)', async () => {
    const depo = bellekDeposu()
    const p = usePosSepetParklari({ depo })
    const kayit = p.parkEt({ baslik: 'Ali', sepet: [satir(1)], musteri: { id: 9, ad: 'Ali' } })
    await p.kaydetmeleriBekle()
    const p2 = usePosSepetParklari({ depo })
    await p2.yukle()
    expect(p2.parklar.value).toHaveLength(1)
    expect(p2.parklar.value[0].id).toBe(kayit.id)
    expect(p2.parklar.value[0].sepet[0].id).toBe(1)
    p2.devamEt(kayit.id)
    await p2.kaydetmeleriBekle()
    const p3 = usePosSepetParklari({ depo })
    await p3.yukle()
    expect(p3.parklar.value).toHaveLength(0)
  })

  it('depo temizle parklari kalici olarak siler', async () => {
    const depo = bellekDeposu()
    const p = usePosSepetParklari({ depo })
    p.parkEt({ sepet: [satir(1)] })
    p.temizle()
    await p.kaydetmeleriBekle()
    const p2 = usePosSepetParklari({ depo })
    await p2.yukle()
    expect(p2.parklar.value).toHaveLength(0)
  })
})

describe('usePosSepetParklari — dolu aktif sepetle park degistirme', () => {
  it('aktif sepet bosken parkDegistir dogrudan geri alir (mevcut davranis)', () => {
    const p = usePosSepetParklari()
    const kayit = p.parkEt({ baslik: 'Ali', sepet: [satir(10)], musteri: { id: 9, ad: 'Ali' } })
    const sonuc = p.parkDegistir({ id: kayit.id, sepet: [] })
    expect(sonuc.durum).toBe('geriAlindi')
    expect(sonuc.kayit.sepet[0].id).toBe(10)
    expect(p.parklar.value).toHaveLength(0)
  })

  it('dolu aktif sepette once aktif sepet park edilir, hedef sepet geri alinir', () => {
    const p = usePosSepetParklari({ maks: 5 })
    const hedef = p.parkEt({
      baslik: 'Ali',
      sepet: [satir(10, 2)],
      musteri: { id: 9, ad: 'Ali' }
    })
    const aktifSepet = [satir(1, 3), satir(2, 1)]

    const sonuc = p.parkDegistir({
      id: hedef.id,
      baslik: 'Mehmet',
      sepet: aktifSepet,
      musteri: { id: 5, ad: 'Mehmet' }
    })

    // Hedef sepet aktiflesmek uzere donduruldu.
    expect(sonuc.durum).toBe('degistirildi')
    expect(sonuc.kayit.id).toBe(hedef.id)
    expect(sonuc.kayit.sepet[0].id).toBe(10)
    expect(sonuc.kayit.sepet[0].miktar).toBe(2)
    expect(sonuc.kayit.musteri).toEqual({ id: 9, ad: 'Ali' })

    // Mevcut (dolu) sepet kaybolmadi; park listesinde YENI kayit olarak duruyor.
    expect(p.parklar.value).toHaveLength(1)
    const yeniPark = p.parklar.value[0]
    expect(yeniPark.id).not.toBe(hedef.id)
    expect(yeniPark.baslik).toBe('Mehmet')
    expect(yeniPark.sepet.map((s) => s.id)).toEqual([1, 2])
    expect(yeniPark.sepet[0].miktar).toBe(3)
    expect(yeniPark.musteri).toEqual({ id: 5, ad: 'Mehmet' })

    // Aktif sepet sonradan degisse de parktaki kopya bozulmaz.
    aktifSepet[0].miktar = 99
    expect(yeniPark.sepet[0].miktar).toBe(3)
  })

  it('park limiti doluyken de degistirme calisir (once hedef cikar, slot acilir)', () => {
    const p = usePosSepetParklari({ maks: 2 })
    const a = p.parkEt({ baslik: 'A', sepet: [satir(1)] })
    const b = p.parkEt({ baslik: 'B', sepet: [satir(2)] })
    expect(p.doluMu.value).toBe(true)

    const sonuc = p.parkDegistir({
      id: b.id,
      baslik: 'Aktif Sepet',
      sepet: [satir(99, 4)],
      musteri: null
    })

    expect(sonuc.durum).toBe('degistirildi')
    expect(sonuc.kayit.sepet[0].id).toBe(2)
    expect(p.parklar.value).toHaveLength(2)
    expect(p.parklar.value.map((x) => x.baslik).sort()).toEqual(['A', 'Aktif Sepet'])
    const yeniPark = p.parklar.value.find((x) => x.id !== a.id)
    expect(yeniPark.sepet[0].id).toBe(99)
    expect(yeniPark.sepet[0].miktar).toBe(4)
    expect(p.doluMu.value).toBe(true)
  })

  it('olmayan hedefte hicbir sey degismez', () => {
    const p = usePosSepetParklari()
    const a = p.parkEt({ baslik: 'A', sepet: [satir(1)] })
    const sonuc = p.parkDegistir({ id: 'yok', baslik: 'X', sepet: [satir(2)] })
    expect(sonuc.durum).toBe('yok')
    expect(p.parklar.value).toHaveLength(1)
    expect(p.parklar.value[0].id).toBe(a.id)
  })

  it('degistirme depoya yansir: eski hedef silinir, yeni park kaydedilir', async () => {
    const depo = bellekDeposu()
    const p = usePosSepetParklari({ depo, maks: 5 })
    const hedef = p.parkEt({ baslik: 'Hedef', sepet: [satir(10)] })
    await p.kaydetmeleriBekle()
    const sonuc = p.parkDegistir({ id: hedef.id, baslik: 'Yeni', sepet: [satir(20)] })
    expect(sonuc.durum).toBe('degistirildi')
    await p.kaydetmeleriBekle()

    const p2 = usePosSepetParklari({ depo, maks: 5 })
    await p2.yukle()
    expect(p2.parklar.value).toHaveLength(1)
    expect(p2.parklar.value[0].baslik).toBe('Yeni')
    expect(p2.parklar.value[0].sepet[0].id).toBe(20)
  })
})
