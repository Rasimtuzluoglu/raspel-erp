import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import i18n from '../../i18n.js'

const { kullaniciAPI } = vi.hoisted(() => ({
  kullaniciAPI: {
    ben: vi.fn(),
    cikis: vi.fn(),
    oturumUzat: vi.fn()
  }
}))

vi.mock('../../api/index.js', () => ({
  apiClient: { get: vi.fn() },
  sirketAPI: { getById: vi.fn() },
  kullaniciAPI
}))

let wrapper

const kur = async (oturumBitisYerel, ek = {}) => {
  const pinia = createPinia()
  setActivePinia(pinia)
  const { useAuthStore } = await import('../../stores/authStore.js')
  const auth = useAuthStore()
  auth.kullanici = { id: 1, username: 'admin', role: 'ADMIN' }
  auth.oturumBitisYerel = oturumBitisYerel
  Object.assign(auth, ek)
  const OturumSayaci = (await import('../OturumSayaci.vue')).default
  wrapper = mount(OturumSayaci, { global: { plugins: [pinia, i18n] } })
  return auth
}

describe('OturumSayaci — kalan sure gosterimi', () => {
  const SIMDI = 1_700_000_000_000
  const SA = 60 * 60 * 1000

  beforeEach(() => {
    vi.spyOn(Date, 'now').mockReturnValue(SIMDI)
    localStorage.clear()
    sessionStorage.clear()
    kullaniciAPI.ben.mockResolvedValue({ data: { id: 1, username: 'admin', role: 'ADMIN' } })
  })

  afterEach(() => {
    wrapper?.unmount()
    wrapper = undefined
    vi.restoreAllMocks()
  })

  it('7 gunluk oturumda 3 haneli saat yerine "6g 23sa" gosterir', async () => {
    // 7 gun - 1 saat = 6 gun 23 saat kaldi.
    await kur(SIMDI + 7 * 24 * SA - SA)
    const sure = wrapper.find('.oturum-sure')
    expect(sure.exists()).toBe(true)
    expect(sure.text()).toBe('6g 23sa')
  })

  it('8 gunden uzun sure (saat sapmasi) gosterilmez', async () => {
    await kur(SIMDI + 30 * 24 * SA)
    expect(wrapper.find('.oturum-sayaci').exists()).toBe(false)
  })

  it('yerel bitis yoksa tokenExpiresAt degerine duser', async () => {
    const bitis = SIMDI + 4 * 60 * 1000 + 9 * 1000
    await kur(null, { oturumBitisYerel: null, tokenExpiresAt: bitis })
    expect(wrapper.find('.oturum-sure').text()).toBe('04:09')
  })
})
