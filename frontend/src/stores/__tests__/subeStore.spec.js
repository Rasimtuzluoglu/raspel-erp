import { describe, it, expect, vi, beforeEach } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'

const { getAktif } = vi.hoisted(() => ({ getAktif: vi.fn() }))

vi.mock('../../api/index.js', () => ({
  subeAPI: { getAktif },
  kullaniciAPI: { ben: vi.fn(), cikis: vi.fn(), sirketDegistir: vi.fn() },
  sirketAPI: { getById: vi.fn() },
  apiClient: { get: vi.fn(), post: vi.fn() }
}))

import { useAuthStore } from '../authStore.js'
import { useSubeStore } from '../subeStore.js'
import { subeBasligiOku, subeBasligiSifirla } from '../../api/subeBaglami.js'

const SUBELER = [
  { id: 2, ad: 'Merkez', aktif: true },
  { id: 3, ad: 'Depo', aktif: true }
]

const yeniPinia = (kullanici, sirketId = 1) => {
  const pinia = createPinia()
  setActivePinia(pinia)
  const auth = useAuthStore()
  auth.kullanici = kullanici
  auth.sirketId = sirketId
  return { pinia, auth }
}

describe('subeStore', () => {
  beforeEach(() => {
    localStorage.clear()
    subeBasligiSifirla()
    getAktif.mockReset()
    getAktif.mockResolvedValue({ data: SUBELER })
  })

  it('ADMIN varsayilan olarak Tum Subeler modundadir ve baslik gondermez', async () => {
    yeniPinia({ id: 1, role: 'ADMIN', subeIds: [] })
    const store = useSubeStore()
    await store.subeYukle()
    expect(store.subeler).toHaveLength(2)
    expect(store.tumSubeler).toBe(true)
    expect(store.aktifSubeId).toBeNull()
    expect(store.aktifSubeBasligi).toBeNull()
    expect(subeBasligiOku()).toBeNull()
    expect(store.seciciGorunur).toBe(true)
    expect(store.tumSubelerGorunur).toBe(true)
  })

  it('sube secimi X-Sube-Id basligini ve surumu gunceller, kaydedilir', async () => {
    yeniPinia({ id: 1, role: 'ADMIN', subeIds: [] })
    const store = useSubeStore()
    await store.subeYukle()
    expect(store.subeDegistir('3')).toBe(true)
    expect(store.aktifSubeId).toBe(3)
    expect(store.tumSubeler).toBe(false)
    expect(store.aktifSubeBasligi).toBe('3')
    expect(subeBasligiOku()).toBe('3')
    expect(store.surum).toBe(1)
    expect(JSON.parse(localStorage.getItem('raspel_erp_sube_1_1'))).toEqual({ subeId: 3, tumu: false })

    expect(store.subeDegistir('TUMU')).toBe(true)
    expect(store.tumSubeler).toBe(true)
    expect(subeBasligiOku()).toBeNull()
    expect(store.surum).toBe(2)
  })

  it('kayitli secim ayni kullanici icin geri yuklenir', async () => {
    yeniPinia({ id: 1, role: 'ADMIN', subeIds: [] })
    const ilk = useSubeStore()
    await ilk.subeYukle()
    ilk.subeDegistir('2')

    subeBasligiSifirla()
    yeniPinia({ id: 1, role: 'ADMIN', subeIds: [] })
    const ikinci = useSubeStore()
    await ikinci.subeYukle()
    expect(ikinci.aktifSubeId).toBe(2)
    expect(ikinci.tumSubeler).toBe(false)
    expect(subeBasligiOku()).toBe('2')
  })

  it('farkli kullanici secimi onceki kullanicidan devralmaz', async () => {
    yeniPinia({ id: 1, role: 'ADMIN', subeIds: [] })
    const ilk = useSubeStore()
    await ilk.subeYukle()
    ilk.subeDegistir('2')

    subeBasligiSifirla()
    yeniPinia({ id: 2, role: 'ADMIN', subeIds: [] })
    const ikinci = useSubeStore()
    await ikinci.subeYukle()
    expect(ikinci.tumSubeler).toBe(true)
    expect(ikinci.aktifSubeId).toBeNull()
  })

  it('kisitli kullanici atanmis subeler arasindan secer ve varsayilana duser', async () => {
    yeniPinia({ id: 7, role: 'USER', subeIds: [2, 3], varsayilanSubeId: 3, tumSubeler: false })
    const store = useSubeStore()
    await store.subeYukle()
    expect(store.tumSubelerGorunur).toBe(false)
    expect(store.aktifSubeId).toBe(3)
    expect(store.tumSubeler).toBe(false)
    expect(store.aktifSubeBasligi).toBe('3')
    expect(subeBasligiOku()).toBe('3')

    expect(store.subeDegistir('TUMU')).toBe(false)
    expect(store.aktifSubeId).toBe(3)
    expect(store.tumSubeler).toBe(false)

    expect(store.subeDegistir('2')).toBe(true)
    expect(store.aktifSubeId).toBe(2)
    expect(subeBasligiOku()).toBe('2')

    expect(store.subeDegistir('99')).toBe(false)
    expect(store.aktifSubeId).toBe(2)
  })

  it('kisitli kullanicida atanmamis sube listeye girmez', async () => {
    getAktif.mockResolvedValue({ data: [{ id: 2, ad: 'Merkez', aktif: true }] })
    yeniPinia({ id: 7, role: 'USER', subeIds: [2], varsayilanSubeId: 2, tumSubeler: false })
    const store = useSubeStore()
    await store.subeYukle()
    expect(store.subeler.map((s) => s.id)).toEqual([2])
    expect(store.seciciGorunur).toBe(false)
  })

  it('ayni oturumda tekrar cagri tek istek atar', async () => {
    yeniPinia({ id: 1, role: 'ADMIN' })
    const store = useSubeStore()
    await Promise.all([store.subeYukle(), store.subeYukle()])
    expect(getAktif).toHaveBeenCalledTimes(1)
    await store.subeYukle()
    expect(getAktif).toHaveBeenCalledTimes(1)
  })

  it('istek hatasinda oturumu bozmaz ve baslik gondermez', async () => {
    getAktif.mockRejectedValue(new Error('offline'))
    yeniPinia({ id: 1, role: 'ADMIN' })
    const store = useSubeStore()
    await store.subeYukle()
    expect(store.subeler).toEqual([])
    expect(store.aktifSubeId).toBeNull()
    expect(store.yuklendi).toBe(false)
    expect(subeBasligiOku()).toBeNull()
  })

  it('cikis yapinca sube kapsami ve baslik sifirlanir', async () => {
    const { auth } = yeniPinia({ id: 1, role: 'ADMIN' })
    const store = useSubeStore()
    await store.subeYukle()
    store.subeDegistir('2')
    expect(subeBasligiOku()).toBe('2')

    auth.kullanici = null
    await store.subeYukle()
    expect(store.subeler).toEqual([])
    expect(store.aktifSubeId).toBeNull()
    expect(subeBasligiOku()).toBeNull()
    expect(store.yuklendi).toBe(false)
  })
})
