import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import ToastService from 'primevue/toastservice'
import ConfirmationService from 'primevue/confirmationservice'
import PrimeVue from 'primevue/config'
import i18n from '../../i18n.js'
import { useAuthStore } from '../../stores/authStore.js'

const postAxios = vi.fn(() => Promise.resolve({ data: {} }))
const getAxios = vi.fn(() => Promise.resolve({ data: [] }))
const putAxios = vi.fn(() => Promise.resolve({ data: {} }))
const deleteAxios = vi.fn(() => Promise.resolve({ data: {} }))

vi.mock('axios', () => {
  const instance = {
    get: (...args) => getAxios(...args),
    post: (...args) => postAxios(...args),
    put: (...args) => putAxios(...args),
    delete: (...args) => deleteAxios(...args),
    interceptors: { request: { use: vi.fn() }, response: { use: vi.fn() } }
  }
  return { default: { ...instance, create: vi.fn(() => instance) } }
})

const stubs = { Card: true, Button: true, InputText: true, Dropdown: true, Column: true, DataTable: true }

const mountSirketler = async () => {
  const Sirketler = (await import('../Sirketler.vue')).default
  const pinia = createPinia()
  setActivePinia(pinia)
  const wrapper = mount(Sirketler, {
    global: {
      stubs,
      plugins: [pinia, PrimeVue, ToastService, ConfirmationService, i18n]
    }
  })
  await flushPromises()
  return wrapper
}

describe('Sirketler.vue - şirket kodu', () => {
  beforeEach(() => {
    postAxios.mockReset()
    postAxios.mockResolvedValue({ data: {} })
    getAxios.mockReset()
    getAxios.mockImplementation(() => Promise.resolve({ data: [] }))
    putAxios.mockReset()
    putAxios.mockResolvedValue({ data: {} })
    deleteAxios.mockReset()
    deleteAxios.mockResolvedValue({ data: {} })
    i18n.global.locale.value = 'tr'
  })

  it('yeni şirket formunda kod alanı boş başlar', async () => {
    const wrapper = await mountSirketler()
    wrapper.vm.dialogAc()
    expect(wrapper.vm.form.kod).toBe('')
  })

  it('düzenlemede mevcut şirket kodu forma taşınır', async () => {
    const wrapper = await mountSirketler()
    wrapper.vm.dialogAc({ id: 3, ad: 'Test Şirket', kod: 'abc-holding' })
    expect(wrapper.vm.form.kod).toBe('abc-holding')
  })

  it('kaydet gövdesinde şirket kodu gönderilir', async () => {
    const wrapper = await mountSirketler()
    wrapper.vm.dialogAc()
    wrapper.vm.form.ad = 'Yeni Şirket'
    wrapper.vm.form.kod = 'yeni-kod'

    await wrapper.vm.kaydetAction()
    await flushPromises()

    expect(postAxios).toHaveBeenCalledWith(
      '/sirketler',
      expect.objectContaining({ kod: 'yeni-kod' })
    )
  })
})

describe('Sirketler.vue — logo yazma yolu ve marka senkronu', () => {
  const resim = () => new File(['logo'], 'logo.png', { type: 'image/png' })

  beforeEach(() => {
    postAxios.mockReset()
    postAxios.mockResolvedValue({ data: {} })
    getAxios.mockReset()
    getAxios.mockImplementation(() => Promise.resolve({ data: [] }))
    putAxios.mockReset()
    putAxios.mockResolvedValue({ data: {} })
    deleteAxios.mockReset()
    deleteAxios.mockResolvedValue({ data: {} })
    i18n.global.locale.value = 'tr'
  })

  it('mevcut şirkette logo uploadSirketLogo → updateLogo yolundan gider ve aktif şirket store logosunu günceller', async () => {
    const wrapper = await mountSirketler()
    const auth = useAuthStore()
    auth.sirketId = 5
    auth.sirketLogosunuAyarla('')
    const url = '/api/uploads/sirket-logos/s5/logo.png'
    postAxios.mockResolvedValueOnce({ data: { url } })

    wrapper.vm.dialogAc({ id: 5, ad: 'Aktif Şirket', logoUrl: '' })
    const event = { target: { files: [resim()], value: 'x' } }
    await wrapper.vm.logoSec(event)
    await flushPromises()

    expect(putAxios).toHaveBeenCalledWith(
      '/sirketler/5/logo',
      { logoUrl: url }
    )
    expect(wrapper.vm.form.logoUrl).toBe(url)
    expect(auth.sirketLogo).toBe(url)
  })

  it('başka şirketin logosu değişince aktif şirket store logosu etkilenmez', async () => {
    const wrapper = await mountSirketler()
    const auth = useAuthStore()
    auth.sirketId = 5
    auth.sirketLogosunuAyarla('/api/uploads/sirket-logos/s5/mevcut.png')
    postAxios.mockResolvedValueOnce({
      data: { url: '/api/uploads/sirket-logos/s6/logo.png' }
    })

    wrapper.vm.dialogAc({ id: 6, ad: 'Diğer Şirket', logoUrl: '' })
    await wrapper.vm.logoSec({ target: { files: [resim()], value: 'x' } })
    await flushPromises()

    expect(putAxios).toHaveBeenCalledWith(
      '/sirketler/6/logo',
      { logoUrl: '/api/uploads/sirket-logos/s6/logo.png' }
    )
    expect(auth.sirketLogo).toBe('/api/uploads/sirket-logos/s5/mevcut.png')
  })

  it('şirket güncelleme gövdesi logoUrl içermez (logo yalnızca logo ucundan yönetilir)', async () => {
    const wrapper = await mountSirketler()
    wrapper.vm.dialogAc({
      id: 5,
      ad: 'Eski Ad',
      kod: 'eski-kod',
      logoUrl: '/api/uploads/sirket-logos/s5/logo.png'
    })
    wrapper.vm.form.kod = 'yeni-kod'

    await wrapper.vm.kaydetAction()
    await flushPromises()

    const guncelleme = putAxios.mock.calls.find((cagri) => cagri[0] === '/sirketler/5')
    expect(guncelleme).toBeTruthy()
    expect(guncelleme[1]).toEqual(expect.objectContaining({ kod: 'yeni-kod', ad: 'Eski Ad' }))
    expect(guncelleme[1]).not.toHaveProperty('logoUrl')
  })

  it('aktif şirket logosu kaldırılınca deleteLogo çağrılır ve store logosu temizlenir', async () => {
    const wrapper = await mountSirketler()
    const auth = useAuthStore()
    auth.sirketId = 5
    auth.sirketLogosunuAyarla('/api/uploads/sirket-logos/s5/eski.png')
    wrapper.vm.dialogAc({ id: 5, ad: 'Aktif Şirket', logoUrl: '/api/uploads/sirket-logos/s5/eski.png' })

    await wrapper.vm.logoKaldir()
    await flushPromises()

    expect(deleteAxios).toHaveBeenCalledWith('/sirketler/5/logo')
    expect(wrapper.vm.form.logoUrl).toBe('')
    expect(auth.sirketLogo).toBe('')
  })
})
