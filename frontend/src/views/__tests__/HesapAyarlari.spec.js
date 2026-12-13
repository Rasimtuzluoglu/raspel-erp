import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import ToastService from 'primevue/toastservice'
import ConfirmationService from 'primevue/confirmationservice'
import { useAuthStore } from '../../stores/authStore.js'
import { kullaniciAPI } from '../../api/index.js'
import i18n from '../../i18n.js'
import Card from 'primevue/card'

vi.mock('axios', () => ({
  default: {
    get: vi.fn(() => Promise.resolve({ data: { provider: 'OPENAI', model: 'gpt-4o', durum: 'YAPILANDIRILMADI' } })),
    post: vi.fn(() => Promise.resolve({ data: { status: 'SUCCESS' } })),
    put: vi.fn(() => Promise.resolve({ data: {} })),
    delete: vi.fn(() => Promise.resolve({ data: {} })),
    create: vi.fn(() => ({
      get: vi.fn(() => Promise.resolve({ data: { provider: 'OPENAI', model: 'gpt-4o', durum: 'YAPILANDIRILMADI' } })),
      post: vi.fn(() => Promise.resolve({ data: { status: 'SUCCESS' } })),
      put: vi.fn(() => Promise.resolve({ data: {} })),
      delete: vi.fn(() => Promise.resolve({ data: {} })),
      interceptors: { request: { use: vi.fn() }, response: { use: vi.fn() } }
    }))
  }
}))

const stubs = {
  Button: true,
  InputText: true,
  Dropdown: true,
  Tag: true,
  ToggleSwitch: true,
  Message: true,
  IlkZiyaretIpuclari: true
}

// Genel Bakış testleri için tıklanabilir buton ve metin okunabilir Tag stub'ı.
const tiklanabilirButon = {
  name: 'Button',
  props: ['label'],
  emits: ['click'],
  template: '<button type="button" @click="$emit(\'click\')"><slot /></button>'
}
const etiketStub = {
  name: 'Tag',
  props: ['value', 'severity'],
  template: '<span class="tag-stub" :data-severity="severity">{{ value }}</span>'
}

const gorunumKur = async (rol = 'USER') => {
  const pinia = createPinia()
  setActivePinia(pinia)
  const auth = useAuthStore()
  auth.kullanici = {
    id: 1,
    username: 'admin',
    displayName: 'Ada Lovelace',
    companyName: 'RasPel',
    role: rol
  }
  const HesapAyarlari = (await import('../HesapAyarlari.vue')).default
  return mount(HesapAyarlari, {
    global: {
      stubs: { ...stubs, Button: tiklanabilirButon, Tag: etiketStub },
      plugins: [pinia, ToastService, ConfirmationService, i18n]
    }
  })
}

describe('Genel Bakış', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
  })

  it('varsayilan olarak ozeti acar ve kaydet cubugunu gizler', async () => {
    const wrapper = await gorunumKur('USER')
    await flushPromises()

    expect(wrapper.vm.genelBakis).toBe(true)
    expect(wrapper.vm.bolumSecim).toBe('genelBakis')
    expect(wrapper.find('.ozet').exists()).toBe(true)
    expect(wrapper.findAll('.ozet-kart')).toHaveLength(6)
    expect(wrapper.find('.ayarlar-nav-merkez').classes()).toContain('aktif')
    expect(wrapper.find('.bolum-ust').isVisible()).toBe(false)
  })

  it('Profili duzenle genel bakistan profil bolumunu acar', async () => {
    const wrapper = await gorunumKur('USER')
    await flushPromises()

    await wrapper.find('[data-test="ozet-profil-duzenle"]').trigger('click')
    await flushPromises()

    expect(wrapper.vm.genelBakis).toBe(false)
    expect(wrapper.vm.aktifBolum).toBe(0)
    expect(wrapper.find('.ozet').exists()).toBe(false)
    expect(wrapper.find('.bolum-ust').isVisible()).toBe(true)
  })

  it('guvenlik kartinda 2FA durumunu renkli etiketle gosterir', async () => {
    const wrapper = await gorunumKur('USER')
    await flushPromises()

    wrapper.vm.twoFactorDurum = 'ACIK'
    await wrapper.vm.$nextTick()
    const etiket = wrapper.find('[data-test="ozet-2fa-durum"]')
    expect(etiket.text()).toBe(i18n.global.t('hesapAyarlari.durumAcik'))
    expect(etiket.attributes('data-severity')).toBe('success')

    wrapper.vm.twoFactorDurum = 'KAPALI'
    await wrapper.vm.$nextTick()
    expect(etiket.text()).toBe(i18n.global.t('hesapAyarlari.durumKapali'))
    expect(etiket.attributes('data-severity')).toBe('warn')
  })

  it('hizli baglantilari yetkiye gore filtreler', async () => {
    const kullanici = await gorunumKur('USER')
    await flushPromises()
    expect(kullanici.find('[data-test="hizli-subeler"]').exists()).toBe(true)
    expect(kullanici.find('[data-test="hizli-bildirimler"]').exists()).toBe(true)
    expect(kullanici.find('[data-test="hizli-kullanicilar"]').exists()).toBe(false)
    expect(kullanici.find('[data-test="hizli-sirketler"]').exists()).toBe(false)
    expect(kullanici.find('[data-test="hizli-yedekler"]').exists()).toBe(false)

    const admin = await gorunumKur('ADMIN')
    await flushPromises()
    expect(admin.find('[data-test="hizli-kullanicilar"]').exists()).toBe(true)
    expect(admin.find('[data-test="hizli-sirketler"]').exists()).toBe(true)
    expect(admin.find('[data-test="hizli-yedekler"]').exists()).toBe(true)
  })
})

describe('HesapAyarlari.vue', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
  })

  it('renders settings page without errors', async () => {
    const HesapAyarlari = (await import('../HesapAyarlari.vue')).default
    const wrapper = mount(HesapAyarlari, {
      global: { stubs, plugins: [createPinia(), ToastService, ConfirmationService, i18n] }
    })
    await flushPromises()
    expect(wrapper.find('.hesap-ayarlari').exists()).toBe(true)
  })

  it('renders AI Settings card and inputs (admin)', async () => {
    // Entegrasyonlar/sistem bölümleri yalnızca ADMIN için görünür.
    const pinia = createPinia()
    setActivePinia(pinia)
    const auth = useAuthStore()
    auth.kullanici = { id: 1, username: 'admin', role: 'ADMIN' }
    const HesapAyarlari = (await import('../HesapAyarlari.vue')).default
    const wrapper = mount(HesapAyarlari, {
      global: { stubs, plugins: [pinia, ToastService, ConfirmationService, i18n] }
    })
    await flushPromises()
    // Entegrasyonlar 5. bolum (index 4).
    wrapper.vm.aktifBolum = 4
    await wrapper.vm.$nextTick()
    expect(wrapper.find('.ai-ayar-kart').exists()).toBe(true)
  })

  it('sol dikey menu 8 bolum sunar; secim aktif sekmeyi degistirir', async () => {
    const HesapAyarlari = (await import('../HesapAyarlari.vue')).default
    const wrapper = mount(HesapAyarlari, {
      global: { stubs, plugins: [createPinia(), ToastService, ConfirmationService, i18n] }
    })
    await flushPromises()
    const ogeler = wrapper.findAll('.ayarlar-nav-oge')
    expect(ogeler.length).toBe(8)

    await ogeler[4].trigger('click')
    await wrapper.vm.$nextTick()
    expect(wrapper.vm.aktifBolum).toBe(4)
  })

  it('bildirim tercihleri tek liste konteynerinde satirlar halinde gosterilir', async () => {
    const HesapAyarlari = (await import('../HesapAyarlari.vue')).default
    const wrapper = mount(HesapAyarlari, {
      global: { stubs, components: { Card }, plugins: [createPinia(), ToastService, ConfirmationService, i18n] }
    })
    await flushPromises()
    wrapper.vm.aktifBolum = 3
    await flushPromises()
    await wrapper.vm.$nextTick()
    const liste = wrapper.find('.tercih-liste')
    expect(liste.exists()).toBe(true)
    expect(wrapper.findAll('.tercih-satir').length).toBe(10)
  })

  it('token listesi kart konteynerinde render edilir (admin)', async () => {
    const pinia = createPinia()
    setActivePinia(pinia)
    const auth = useAuthStore()
    auth.kullanici = { id: 1, username: 'admin', role: 'ADMIN' }
    const HesapAyarlari = (await import('../HesapAyarlari.vue')).default
    const wrapper = mount(HesapAyarlari, {
      global: { stubs, components: { Card }, plugins: [pinia, ToastService, ConfirmationService, i18n] }
    })
    await flushPromises()
    wrapper.vm.aktifBolum = 4
    wrapper.vm.tokenlar = [
      { id: 1, ad: 'CI Token', olusturmaTarihi: '2026-01-01T10:00:00' },
      { id: 2, ad: 'Bot', olusturmaTarihi: null }
    ]
    await flushPromises()
    await wrapper.vm.$nextTick()
    expect(wrapper.find('.token-liste').exists()).toBe(true)
    expect(wrapper.findAll('.token-satir').length).toBe(2)
    expect(wrapper.find('.token-bos').exists()).toBe(false)
  })

  it('token yoksa ikonlu bos durum gosterilir (admin)', async () => {
    const pinia = createPinia()
    setActivePinia(pinia)
    const auth = useAuthStore()
    auth.kullanici = { id: 1, username: 'admin', role: 'ADMIN' }
    const HesapAyarlari = (await import('../HesapAyarlari.vue')).default
    const wrapper = mount(HesapAyarlari, {
      global: { stubs, components: { Card }, plugins: [pinia, ToastService, ConfirmationService, i18n] }
    })
    await flushPromises()
    wrapper.vm.aktifBolum = 4
    wrapper.vm.tokenlar = []
    wrapper.vm.yeniToken = ''
    await flushPromises()
    await wrapper.vm.$nextTick()
    expect(wrapper.find('.token-liste').exists()).toBe(true)
    expect(wrapper.find('.token-bos').exists()).toBe(true)
  })

  it('bolum degisince ust baslik ve aciklama guncellenir', async () => {
    const HesapAyarlari = (await import('../HesapAyarlari.vue')).default
    const wrapper = mount(HesapAyarlari, {
      global: { stubs, plugins: [createPinia(), ToastService, ConfirmationService, i18n] }
    })
    await flushPromises()
    expect(wrapper.find('.bolum-baslik').text()).toBe(i18n.global.t('hesapAyarlari.profil'))

    wrapper.vm.aktifBolum = 2
    await flushPromises()
    await wrapper.vm.$nextTick()

    expect(wrapper.find('.bolum-baslik').text()).toBe(i18n.global.t('hesapAyarlari.gorunum'))
    expect(wrapper.find('.bolum-aciklama').text()).toBe(
      i18n.global.t('hesapAyarlari.bolumAcinlamalari.gorunumMetni')
    )
  })

  it('bolum aksiyon cubugundaki kaydet mevcut profilKaydet akisini tetikler', async () => {
    const HesapAyarlari = (await import('../HesapAyarlari.vue')).default
    // data-test ile bulunabilmesi icin Button'i tiklanabilir bir stub ile degistir.
    const buttonStub = {
      name: 'Button',
      props: ['label'],
      emits: ['click'],
      template: '<button type="button" @click="$emit(\'click\')"><slot /></button>'
    }
    const wrapper = mount(HesapAyarlari, {
      global: {
        stubs: { ...stubs, Button: buttonStub },
        plugins: [createPinia(), ToastService, ConfirmationService, i18n]
      }
    })
    await flushPromises()

    const spy = vi.spyOn(kullaniciAPI, 'beniGuncelle').mockResolvedValue({ data: {} })
    const kaydet = wrapper.find('[data-test="bolum-kaydet"]')
    expect(kaydet.exists()).toBe(true)

    await kaydet.trigger('click')
    await flushPromises()
    expect(spy).toHaveBeenCalledTimes(1)
    spy.mockRestore()
  })
})
