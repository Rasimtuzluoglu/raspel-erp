import { describe, it, expect } from 'vitest'
import {
  kdvOrani,
  kalemMiktar,
  kalemNetTutar,
  kalemKdv,
  kalemTutar,
  kalemBrutKdv,
  teklifOzet,
  kdvDahilSatir,
  kdvDahilToplamlari
} from '../faturaHesapla.js'

describe('faturaHesapla', () => {
  it('kdvOrani bosken varsayilan 20 dondurur', () => {
    expect(kdvOrani({})).toBe(20)
    expect(kdvOrani({ kdvOrani: 0 })).toBe(0)
    expect(kdvOrani({ kdvOrani: 10 })).toBe(10)
  })

  it('kalemMiktar miktar veya adet alanini okur', () => {
    expect(kalemMiktar({ miktar: 3, adet: 5 })).toBe(3)
    expect(kalemMiktar({ adet: 5 })).toBe(5)
    expect(kalemMiktar({})).toBe(1)
  })

  it('kalemNetTutar KDV dahil brutten matrahi ayristirir (iskonto sonrasi)', () => {
    // 1000 (KDV dahil) x2 = 2000; %10 iskonto -> 1800; net = 1800/1.2 = 1500
    const net = kalemNetTutar({ birimFiyat: 1000, miktar: 2, iskontoOrani: 10, kdvOrani: 20 })
    expect(net).toBe(1500)
  })

  it('kalemKdv iskontolu brütten net cikarilarak bulunur', () => {
    const kdv = kalemKdv({ birimFiyat: 1000, miktar: 2, iskontoOrani: 10, kdvOrani: 20 })
    expect(kdv).toBe(300)
  })

  it('kalemTutar KDV dahil iskontolu brüt tutardir', () => {
    const tutar = kalemTutar({ birimFiyat: 100, adet: 1, kdvOrani: 20 })
    expect(tutar).toBe(100)
  })

  it('kalemBrutKdv brüt uzerinden hesaplar (teklif konvensiyonu)', () => {
    const kdv = kalemBrutKdv({ birimFiyat: 10000, miktar: 1, iskontoOrani: 10, kdvOrani: 20 })
    expect(kdv).toBe(2000)
  })

  it('teklifOzet genel iskonto KDVyi etkilemeden 11.000 verir', () => {
    const ozet = teklifOzet(
      [{ birimFiyat: 10000, miktar: 1, iskontoOrani: 0, kdvOrani: 20 }],
      10
    )
    expect(ozet.araToplam).toBe(10000)
    expect(ozet.kdv).toBe(2000)
    expect(ozet.iskontoTutari).toBe(1000)
    expect(ozet.genelToplam).toBe(11000)
  })

  it('teklifOzet satir iskontosu KDVyi etkilemeden 11.000 verir', () => {
    const ozet = teklifOzet(
      [{ birimFiyat: 10000, miktar: 1, iskontoOrani: 10, kdvOrani: 20 }],
      0
    )
    expect(ozet.araToplam).toBe(9000)
    expect(ozet.kdv).toBe(2000)
    expect(ozet.genelToplam).toBe(11000)
  })

  it('teklifOzet bos kalemlerde sifir dondurur', () => {
    const ozet = teklifOzet([], 10)
    expect(ozet.genelToplam).toBe(0)
  })

  it('kdvDahilSatir backend FaturaTutar ile ayni yuvarlamayi kullanir', () => {
    // 3 x 33.33 = 99.99 (KDV dahil %20) -> net 83.33, KDV 16.66
    const satir = kdvDahilSatir({ birimFiyat: 33.33, miktar: 3, kdvOrani: 20 })
    expect(satir.brut).toBe(99.99)
    expect(satir.net).toBe(83.33)
    expect(satir.kdv).toBe(16.66)
  })

  it('kdvDahilToplamlari satir netlerini ve KDVlerini toplar', () => {
    const ozet = kdvDahilToplamlari([
      { birimFiyat: 120, miktar: 2, kdvOrani: 20 },
      { birimFiyat: 55, miktar: 1, kdvOrani: 10 }
    ])
    // 240 -> net 200 / kdv 40 ; 55 -> net 50 / kdv 5
    expect(ozet.araToplam).toBe(250)
    expect(ozet.kdv).toBe(45)
    expect(ozet.genelToplam).toBe(295)
    expect(ozet.araToplam + ozet.kdv).toBe(ozet.genelToplam)
  })

  it('kdvDahilToplamlari KDV orani bosken varsayilan orani uygular', () => {
    const ozet = kdvDahilToplamlari([{ birimFiyat: 120, miktar: 1 }])
    expect(ozet.genelToplam).toBe(120)
    expect(ozet.kdv).toBe(20)
    expect(ozet.araToplam).toBe(100)
  })
})