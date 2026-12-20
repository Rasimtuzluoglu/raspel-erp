import { describe, it, expect } from 'vitest'
import { ref } from 'vue'
import { useOdemeTenderlari } from '../useOdemeTenderlari.js'

describe('useOdemeTenderlari', () => {
  it('kalan tutar icin NAKIT tender ekler ve ozet uretir', () => {
    const t = useOdemeTenderlari({ hedefToplam: 100 })
    t.tenderEkle('NAKIT')
    expect(t.tenderler.value).toHaveLength(1)
    expect(t.tenderler.value[0].tutar).toBe(100)
    expect(t.ozet.value.odenenTutar).toBe(100)
    expect(t.ozet.value.kalanTutar).toBe(0)
    expect(t.ozet.value.odemeDurumu).toBe('ODENDI')
    expect(t.ozet.value.odemeYontemi).toBe('NAKIT')
    expect(t.ozet.value.gecerli).toBe(true)
  })

  it('nakit + veresiye karisik odemede KARMA ve KISMI_ODENDI uretir', () => {
    const t = useOdemeTenderlari({ hedefToplam: 100, musteriVar: true })
    t.tenderEkle('NAKIT', 40)
    t.tenderEkle('VERESIYE', 60)
    expect(t.ozet.value.odemeYontemi).toBe('KARMA')
    expect(t.ozet.value.odemeDurumu).toBe('KISMI_ODENDI')
    expect(t.ozet.value.odenenTutar).toBe(40)
    expect(t.ozet.value.kalanTutar).toBe(60)
    expect(t.ozet.value.gecerli).toBe(true)
    expect(t.veresiyeTutar.value).toBe(60)
  })

  it('musteri yokken VERESIYE yerine NAKIT eklenir', () => {
    const t = useOdemeTenderlari({ hedefToplam: 100, musteriVar: false })
    t.tenderEkle('VERESIYE', 100)
    expect(t.tenderler.value[0].odemeYontemi).toBe('NAKIT')
    expect(t.veresiyeTutar.value).toBe(0)
  })

  it('ikinci VERESIYE satiri eklemez, mevcut tutari artirir', () => {
    const t = useOdemeTenderlari({ hedefToplam: 100, musteriVar: true })
    t.tenderEkle('VERESIYE', 40)
    t.tenderEkle('VERESIYE', 60)
    expect(t.tenderler.value).toHaveLength(1)
    expect(t.tenderler.value[0].tutar).toBe(100)
  })

  it('kalanAktar son satira kalani ekler; satir yoksa yeni NAKIT acar', () => {
    const t = useOdemeTenderlari({ hedefToplam: 100 })
    t.kalanAktar()
    expect(t.tenderler.value).toHaveLength(1)
    expect(t.tenderler.value[0].tutar).toBe(100)

    const t2 = useOdemeTenderlari({ hedefToplam: 100, musteriVar: true })
    t2.tenderEkle('NAKIT', 30)
    t2.kalanAktar()
    expect(t2.tenderler.value[0].tutar).toBe(100)
    expect(t2.kalan.value).toBe(0)
  })

  it('toplam hedefi asinca fazla hesaplanir ve gecersiz olur', () => {
    const t = useOdemeTenderlari({ hedefToplam: 100 })
    t.tenderEkle('KART', 120)
    expect(t.fazla.value).toBe(20)
    expect(t.kalan.value).toBe(0)
    expect(t.ozet.value.gecerli).toBe(false)
  })

  it('hedefi kapatmayan tender listesi gecersizdir', () => {
    const t = useOdemeTenderlari({ hedefToplam: 100 })
    t.tenderEkle('NAKIT', 40)
    expect(t.kalan.value).toBe(60)
    expect(t.ozet.value.gecerli).toBe(false)
  })

  it('musteri kaldirilinca veresiye satiri NAKIT olur', async () => {
    const musteriVar = ref(true)
    const t = useOdemeTenderlari({ hedefToplam: 100, musteriVar })
    t.tenderEkle('VERESIYE', 100)
    expect(t.tenderler.value[0].odemeYontemi).toBe('VERESIYE')
    musteriVar.value = false
    await Promise.resolve()
    expect(t.tenderler.value[0].odemeYontemi).toBe('NAKIT')
  })

  it('degisim kredisi ozette odenen tutara dahil edilir', () => {
    const t = useOdemeTenderlari({
      hedefToplam: 70,
      krediTutar: 30,
      musteriVar: true
    })
    t.tenderEkle('VERESIYE', 70)
    expect(t.ozet.value.odenenTutar).toBe(30)
    expect(t.ozet.value.kalanTutar).toBe(70)
    expect(t.ozet.value.odemeDurumu).toBe('KISMI_ODENDI')
  })

  it('odemeSatirlari backend sozlesmesine uygun temiz satirlar uretir', () => {
    const t = useOdemeTenderlari({
      hedefToplam: 100,
      musteriVar: true,
      varsayilanKasaId: 5,
      varsayilanBankaId: 7,
      varsayilanPosId: 3
    })
    t.tenderEkle('NAKIT', 40)
    t.tenderEkle('KART', 60)
    const satirlar = t.odemeSatirlari.value
    expect(satirlar).toHaveLength(2)
    expect(satirlar[0]).toEqual({ odemeYontemi: 'NAKIT', tutar: 40, kasaId: 5 })
    expect(satirlar[1]).toEqual({ odemeYontemi: 'KART', tutar: 60, posTerminaliId: 3 })
  })

  it('tenderSil ve tenderTemizle listeyi gunceller', () => {
    const t = useOdemeTenderlari({ hedefToplam: 100 })
    const a = t.tenderEkle('NAKIT', 30)
    t.tenderEkle('KART', 30)
    t.tenderSil(a.id)
    expect(t.tenderler.value).toHaveLength(1)
    t.tenderTemizle()
    expect(t.tenderler.value).toHaveLength(0)
  })

  it('izinliYontemler disindaki yontem secilemez', () => {
    const t = useOdemeTenderlari({
      hedefToplam: 100,
      izinliYontemler: ['NAKIT', 'KART']
    })
    t.tenderEkle('TAKSIT', 50)
    expect(t.tenderler.value[0].odemeYontemi).toBe('NAKIT')
  })
})
