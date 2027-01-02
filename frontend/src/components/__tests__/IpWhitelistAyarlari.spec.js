import { describe, it, expect, vi, beforeEach } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { createRouter, createMemoryHistory } from 'vue-router'
import ToastService from 'primevue/toastservice'
import ConfirmationService from 'primevue/confirmationservice'
import i18n from '../../i18n.js'
import { useAuthStore } from '../../stores/authStore.js'
import IpWhitelistAyarlari from '../anomali/IpWhitelistAyarlari.vue'

const apiMocks = vi.hoisted(() => ({
  getIpWhitelist: vi.fn(),
  addIpWhitelist: vi.fn(),
  updateIpWhitelist: vi.fn(),
  deleteIpWhitelist: vi.fn(),
  ipWhitelist: vi.fn()
}))

vi.mock('../../api/index.js', () => ({
  apiClient: {},
  kullaniciAPI: {},
  sirketAPI: {},
  anomaliAPI: {
    getIpWhitelist: apiMocks.getIpWhitelist,
    addIpWhitelist: apiMocks.addIpWhitelist,
    updateIpWhitelist: apiMocks.updateIpWhitelist,
    deleteIpWhitelist: apiMocks.deleteIpWhitelist
  },
  excelAPI: { ipWhitelist: apiMocks.ipWhitelist }
}))

const CardStub = {
  template: '<section><header><slot name="title" /></header><div><slot name="content" /></div></section>'
}
const TagStub = {
  props: ['value'],
  template: '<span class="etiket">{{ value }}</span>'
}
const ButtonStub = {
  props: ['label', 'loading', 'icon', 'severity'],
  emits: ['click'],
  template: '<button type="button" @click="$emit(\'click\')"><slot />{{ label }}</button>'
}
const InputTextStub = {
  props: ['modelValue'],
  emits: ['update:modelValue'],
  template: '<input :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value)" />'
}
const CheckboxStub = {
  props: ['modelValue', 'binary'],
  emits: ['update:modelValue'],
  template: '<input type="checkbox" :checked="modelValue" @change="$emit(\'update:modelValue\', $event.target.checked)" />'
}

const BosSayfa = { template: '<div />' }

const liste = () => [
  { id: 1, ipAdresi: '10.0.0.0/24', aciklama: 'Merkez ofis', durum: 'AKTIF' },
  { id: 2, ipAdresi: '192.168.1.10', aciklama: 'Depo', durum: 'PASIF' }
]

let sonRouter

const kur = async (rol = 'ADMIN') => {
  const pinia = createPinia()
  setActivePinia(pinia)
  const auth = useAuthStore()
  auth.kullanici = { id: 1, username: 'admin', role: rol }
  auth.yetkiYuklendi = true
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/', component: BosSayfa },
      { path: '/anomaliler', component: BosSayfa }
    ]
  })
  await router.push('/')
  await router.isReady()
  sonRouter = router
  const wrapper = mount(IpWhitelistAyarlari, {
    global: {
      plugins: [pinia, router, i18n, ToastService, ConfirmationService],
      stubs: {
        Card: CardStub,
        Tag: TagStub,
        Button: ButtonStub,
        InputText: InputTextStub,
        Checkbox: CheckboxStub,
        SkeletonLoader: true
      }
    }
  })
  await flushPromises()
  return wrapper
}

describe('IpWhitelistAyarlari', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    apiMocks.getIpWhitelist.mockResolvedValue({ data: liste() })
    apiMocks.addIpWhitelist.mockResolvedValue({ data: liste() })
    apiMocks.updateIpWhitelist.mockResolvedValue({ data: liste() })
    apiMocks.deleteIpWhitelist.mockResolvedValue({ data: [] })
  })

  it('açılışta IP listesini yükler ve satırları gösterir', async () => {
    const wrapper = await kur()

    expect(apiMocks.getIpWhitelist).toHaveBeenCalledTimes(1)
    expect(wrapper.get('[data-test="ip-whitelist-ayarlari"]').exists()).toBe(true)
    const satirlar = wrapper.findAll('.ip-tablo tbody tr')
    expect(satirlar).toHaveLength(2)
    expect(satirlar[0].text()).toContain('10.0.0.0/24')
    expect(satirlar[1].text()).toContain('Depo')
    expect(wrapper.get('.ip-durum--pasif').text()).toBe(i18n.global.t('anomaliler.ipPasif'))
  })

  it('geçersiz IP kaydedilmez ve API çağrılmaz', async () => {
    const wrapper = await kur()

    await wrapper.get('[data-test="ip-yeni"]').trigger('click')
    await wrapper.get('#ip-adresi').setValue('999.1.1.1')
    await wrapper.get('[data-test="ip-form"]').trigger('submit')
    await flushPromises()

    expect(apiMocks.addIpWhitelist).not.toHaveBeenCalled()
  })

  it('geçerli IP eklendiğinde API çağrılır ve liste tazelenir', async () => {
    const wrapper = await kur()

    await wrapper.get('[data-test="ip-yeni"]').trigger('click')
    await wrapper.get('#ip-adresi').setValue('172.16.0.0/16')
    await wrapper.get('#ip-aciklama').setValue('Şube')
    await wrapper.get('[data-test="ip-form"]').trigger('submit')
    await flushPromises()

    expect(apiMocks.addIpWhitelist).toHaveBeenCalledWith({
      ipAdresi: '172.16.0.0/16',
      aciklama: 'Şube',
      durum: 'AKTIF'
    })
  })

  it('yükleme hatasında uyarı ve tekrar dene gösterir', async () => {
    apiMocks.getIpWhitelist.mockRejectedValueOnce({
      response: { data: { message: 'Liste okunamadı' } }
    })
    const wrapper = await kur()

    expect(wrapper.get('[role="alert"]').text()).toContain('Liste okunamadı')
    expect(wrapper.text()).toContain(i18n.global.t('common.tekrarDene'))
  })

  it('Hesap Ayarları anahtarlarını kullanır ve anomali kuralları bağlantısı Anomaliler sayfasına gider', async () => {
    const wrapper = await kur('ADMIN')
    expect(wrapper.text()).toContain(i18n.global.t('hesapAyarlari.ipListesi'))
    expect(wrapper.text()).toContain(i18n.global.t('hesapAyarlari.ipListesiAciklama'))

    const baglanti = wrapper.find('[data-test="ip-anomali-kurallari"]')
    expect(baglanti.exists()).toBe(true)
    await baglanti.trigger('click')
    await flushPromises()
    expect(sonRouter.currentRoute.value.path).toBe('/anomaliler')
  })

  it('RAPOR_READ yetkisi olmayan kullanıcıda anomali bağlantısı gizlenir', async () => {
    const wrapper = await kur('USER')
    expect(wrapper.find('[data-test="ip-anomali-kurallari"]').exists()).toBe(false)
  })

  it('tablo masaüstünde sabit min-width üretmez; yatay kaydırma yalnız dar ekranda dolu listede kalır', () => {
    const kaynak = readFileSync(
      join(process.cwd(), 'src/components/anomali/IpWhitelistAyarlari.vue'),
      'utf8'
    )
    const tabloKurali = kaynak.match(/\.ip-tablo\s*\{[^}]*\}/)?.[0] || ''
    expect(tabloKurali).toMatch(/min-width:\s*0/)
    expect(tabloKurali).not.toMatch(/min-width:\s*480px/)
    expect(kaynak).toMatch(/\.ip-tablo-sarmal\s*\{[^}]*overflow-x:\s*auto/)
    expect(kaynak).toMatch(
      /@media \(max-width: 620px\)[\s\S]*?\.ip-tablo-sarmal:has\(tbody tr\) \.ip-tablo\s*\{[^}]*min-width:\s*480px/
    )
    // Bos durum kompakt ve ortalidir.
    expect(kaynak).toMatch(/\.ip-bos\s*\{[^}]*font-size:\s*var\(--font-md\)/)
  })
})
