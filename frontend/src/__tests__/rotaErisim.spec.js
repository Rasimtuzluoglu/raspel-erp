import { describe, it, expect } from 'vitest'
import { rotaErisilebilirMi, onboardingAdimiVarMi } from '../config/rotaErisim.js'

const kullanici = ({ role = 'USER', perms = [], admin = false, saha = false, driver = false } = {}) => ({
  kullanici: { id: 1, role },
  isAdmin: admin,
  isSaha: saha,
  isDriver: driver,
  yetkiler: perms,
  yetkiYuklendi: true,
  hasPermission: (kod) => admin || role === 'ADMIN' || perms.includes(kod)
})

describe('rotaErisilebilirMi', () => {
  it('ADMIN tum rotalara erisebilir', () => {
    const admin = kullanici({ role: 'ADMIN', admin: true })
    for (const yol of ['/faturalar', '/faturalar/yeni', '/sirketler', '/sistem', '/onay-ayarlari']) {
      expect(rotaErisilebilirMi(admin, yol), yol).toBe(true)
    }
  })

  it('modul izni olmayan kullanici hedef rotaya erisemez', () => {
    const user = kullanici({ perms: ['CARI_READ'] })
    expect(rotaErisilebilirMi(user, '/cari-hesaplar')).toBe(true)
    expect(rotaErisilebilirMi(user, '/faturalar')).toBe(false)
    expect(rotaErisilebilirMi(user, '/faturalar/yeni')).toBe(false)
    expect(rotaErisilebilirMi(user, '/masraflar')).toBe(false)
    expect(rotaErisilebilirMi(user, '/stoklar')).toBe(false)
  })

  it('yeni fatura ve duzenleme rotalari FATURA_WRITE ister', () => {
    const okuyucu = kullanici({ perms: ['FATURA_READ'] })
    const yazici = kullanici({ perms: ['FATURA_READ', 'FATURA_WRITE'] })
    expect(rotaErisilebilirMi(okuyucu, '/faturalar')).toBe(true)
    expect(rotaErisilebilirMi(okuyucu, '/faturalar/yeni')).toBe(false)
    expect(rotaErisilebilirMi(okuyucu, '/faturalar/12/duzenle')).toBe(false)
    expect(rotaErisilebilirMi(yazici, '/faturalar/yeni')).toBe(true)
    expect(rotaErisilebilirMi(yazici, '/faturalar/12/duzenle')).toBe(true)
  })

  it('admin ve rol kisitli rotalar registry ile uyumludur', () => {
    const user = kullanici({ perms: ['SISTEM_READ', 'IK_READ'] })
    expect(rotaErisilebilirMi(user, '/sirketler')).toBe(false)
    expect(rotaErisilebilirMi(user, '/kullanicilar')).toBe(false)
    expect(rotaErisilebilirMi(user, '/butceler')).toBe(false)
    expect(rotaErisilebilirMi(user, '/maas-bordro')).toBe(false)
    expect(rotaErisilebilirMi(user, '/subeler')).toBe(true)
    expect(rotaErisilebilirMi(user, '/onay-ayarlari')).toBe(true)
    const muhasebe = kullanici({ role: 'MUHASEBE', perms: ['IK_READ', 'SISTEM_READ'] })
    expect(rotaErisilebilirMi(muhasebe, '/maas-bordro')).toBe(true)
    expect(rotaErisilebilirMi(muhasebe, '/demirbaslar')).toBe(true)
  })

  it('saha ve sofor beyaz listesi izin kontrolunden once calisir', () => {
    const saha = kullanici({ role: 'USER', saha: true })
    expect(rotaErisilebilirMi(saha, '/stoklar')).toBe(true)
    expect(rotaErisilebilirMi(saha, '/saha-portali')).toBe(true)
    expect(rotaErisilebilirMi(saha, '/faturalar')).toBe(false)
    expect(rotaErisilebilirMi(saha, '/onaylar')).toBe(false)
    expect(rotaErisilebilirMi(saha, '/')).toBe(true)
    const sofor = kullanici({ role: 'DRIVER', driver: true })
    expect(rotaErisilebilirMi(sofor, '/saha-portali')).toBe(true)
    expect(rotaErisilebilirMi(sofor, '/stoklar')).toBe(false)
    expect(rotaErisilebilirMi(sofor, '/')).toBe(false)
    expect(rotaErisilebilirMi(sofor, '/teslimatlar')).toBe(false)
  })

  it('dinamik detay yollari ust rotanin iznini devralir', () => {
    const user = kullanici({ perms: ['FATURA_READ'] })
    expect(rotaErisilebilirMi(user, '/faturalar/5')).toBe(true)
    expect(rotaErisilebilirMi(user, '/istisnalar')).toBe(false)
    expect(rotaErisilebilirMi(kullanici({ perms: ['ISTISNA_READ'] }), '/istisnalar/9')).toBe(true)
  })

  it('onboarding adimlari yalniz erisilebilir rotalari sayar', () => {
    expect(onboardingAdimiVarMi(kullanici({ perms: ['CARI_READ'] }))).toBe(true)
    expect(onboardingAdimiVarMi(kullanici({ perms: [] }))).toBe(false)
    expect(onboardingAdimiVarMi(kullanici({ role: 'ADMIN', admin: true }))).toBe(true)
  })

  it('bilinmeyen/eksik kullanici izole testlerde engellemez', () => {
    expect(rotaErisilebilirMi(null, '/faturalar')).toBe(true)
    expect(rotaErisilebilirMi({}, '/faturalar')).toBe(true)
  })
})
