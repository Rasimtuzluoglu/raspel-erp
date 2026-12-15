import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { createRouter, createMemoryHistory } from 'vue-router'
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
  InputText: true,
  Dropdown: true,
  ToggleSwitch: true,
  Message: true,
  IlkZiyaretIpuclari: true
}

// Tiklanabilir, disabled durumunu tasiyan Button stub'i (PrimeVue Button yerine).
const butonStub = {
  name: 'Button',
  props: ['label', 'icon', 'disabled', 'loading', 'severity', 'outlined', 'text', 'size'],
  emits: ['click'],
  template: '<button type="button" :disabled="disabled" @click="$emit(\'click\')"><span class="btn-label">{{ label }}</span></button>'
}

const etiketStub = {
  name: 'Tag',
  props: ['value', 'severity'],
  template: '<span class="tag-stub" :data-severity="severity">{{ value }}</span>'
}

const BosSayfa = { template: '<div />' }

const rotaKur = async (baslangic = '/hesap-ayarlari') => {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/hesap-ayarlari', name: 'HesapAyarlari', component: BosSayfa },
      { path: '/kullanicilar', component: BosSayfa },
      { path: '/sirketler', component: BosSayfa },
      { path: '/subeler', component: BosSayfa },
      { path: '/yedekler', component: BosSayfa },
      { path: '/profil', redirect: { path: '/hesap-ayarlari', query: { bolum: 'profil' } } }
    ]
  })
  await router.push(baslangic)
  await router.isReady()
  return router
}

const gorunumKur = async (rol = 'USER', baslangic = '/hesap-ayarlari') => {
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
  const router = await rotaKur(baslangic)
  const HesapAyarlari = (await import('../HesapAyarlari.vue')).default
  const wrapper = mount(HesapAyarlari, {
    global: {
      stubs: { ...stubs, Button: butonStub, Tag: etiketStub },
      components: { Card },
      plugins: [pinia, router, ToastService, ConfirmationService, i18n]
    }
  })
  await flushPromises()
  return { wrapper, router }
}

const kaydetButonu = (wrapper) => wrapper.find('[data-test="bolum-kaydet"]')

describe('Genel Bakış ve URL senkronu', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
  })

  it('varsayilan olarak ozeti acar ve kaydet cubugunu gizler', async () => {
    const { wrapper, router } = await gorunumKur('USER')

    expect(wrapper.vm.genelBakis).toBe(true)
    expect(wrapper.vm.bolumSecim).toBe('genelBakis')
    expect(router.currentRoute.value.query.bolum).toBeUndefined()
    expect(wrapper.find('.ozet').exists()).toBe(true)
    expect(wrapper.findAll('.ozet-kart')).toHaveLength(6)
    expect(wrapper.find('.ayarlar-nav-merkez').classes()).toContain('aktif')
    expect(wrapper.find('.bolum-ust').isVisible()).toBe(false)
  })

  it('?bolum=guvenlik query si ile ilgili bolumu acar', async () => {
    const { wrapper, router } = await gorunumKur('USER', '/hesap-ayarlari?bolum=guvenlik')

    expect(router.currentRoute.value.query.bolum).toBe('guvenlik')
    expect(wrapper.vm.genelBakis).toBe(false)
    expect(wrapper.vm.bolumSecim).toBe('guvenlik')
    expect(wrapper.find('.ozet').exists()).toBe(false)
    expect(wrapper.find('.bolum-ust').isVisible()).toBe(true)
    expect(wrapper.find('.bolum-baslik').text()).toBe(i18n.global.t('hesapAyarlari.guvenlik'))
    expect(wrapper.findAll('.ayarlar-nav-oge')[1].classes()).toContain('aktif')
    expect(wrapper.findAll('.ayarlar-nav-oge')[1].attributes('aria-current')).toBe('page')
  })

  it('bilinmeyen bolum degeri genel bakisa duser', async () => {
    const { wrapper } = await gorunumKur('USER', '/hesap-ayarlari?bolum=olmayan-bolum')

    expect(wrapper.vm.genelBakis).toBe(true)
    expect(wrapper.vm.bolumSecim).toBe('genelBakis')
    expect(wrapper.find('.ozet').exists()).toBe(true)
  })

  it('Profili duzenle genel bakistan profil bolumunu acar ve URL i gunceller', async () => {
    const { wrapper, router } = await gorunumKur('USER')

    await wrapper.find('[data-test="ozet-profil-duzenle"]').trigger('click')
    await flushPromises()
    await wrapper.vm.$nextTick()

    expect(router.currentRoute.value.query.bolum).toBe('profil')
    expect(wrapper.vm.genelBakis).toBe(false)
    expect(wrapper.vm.aktifBolum).toBe(0)
    expect(wrapper.vm.bolumSecim).toBe('profil')
    expect(wrapper.find('.ozet').exists()).toBe(false)
    expect(wrapper.find('.bolum-ust').isVisible()).toBe(true)
  })

  it('nav tiklamasi URL e yazar, aktif stili ve basligi gunceller', async () => {
    const { wrapper, router } = await gorunumKur('USER')
    const ogeler = wrapper.findAll('.ayarlar-nav-oge')
    expect(ogeler.length).toBe(8)

    await ogeler[4].trigger('click')
    await flushPromises()
    await wrapper.vm.$nextTick()

    expect(router.currentRoute.value.query.bolum).toBe('entegrasyonlar')
    expect(wrapper.vm.bolumSecim).toBe('entegrasyonlar')
    expect(ogeler[4].classes()).toContain('aktif')
    expect(wrapper.find('.bolum-baslik').text()).toBe(i18n.global.t('hesapAyarlari.entegrasyonlar'))
  })

  it('mobil secici bolum degisimini URL e yazar ve genel bakisa donebilir', async () => {
    const { wrapper, router } = await gorunumKur('USER', '/hesap-ayarlari?bolum=profil')
    const secici = wrapper.find('[data-test="bolum-secici"]')
    const degerler = secici.findAll('option').map((o) => o.attributes('value'))
    expect(degerler).toEqual([
      'genelBakis',
      'profil',
      'guvenlik',
      'gorunum',
      'bildirimler',
      'entegrasyonlar',
      'yazdirma',
      'sistem',
      'marka'
    ])

    await secici.setValue('yazdirma')
    await flushPromises()
    await wrapper.vm.$nextTick()
    expect(router.currentRoute.value.query.bolum).toBe('yazdirma')
    expect(wrapper.find('.bolum-baslik').text()).toBe(i18n.global.t('hesapAyarlari.yazdirma'))

    await secici.setValue('genelBakis')
    await flushPromises()
    await wrapper.vm.$nextTick()
    expect(router.currentRoute.value.query.bolum).toBeUndefined()
    expect(wrapper.vm.genelBakis).toBe(true)
    expect(wrapper.find('.ozet').exists()).toBe(true)
  })

  it('disaridan query degisimi (geri/ileri) UI i senkronlar', async () => {
    const { wrapper, router } = await gorunumKur('USER')

    await router.replace('/hesap-ayarlari?bolum=guvenlik')
    await flushPromises()
    await wrapper.vm.$nextTick()
    expect(wrapper.vm.genelBakis).toBe(false)
    expect(wrapper.find('.bolum-baslik').text()).toBe(i18n.global.t('hesapAyarlari.guvenlik'))

    await router.replace('/hesap-ayarlari')
    await flushPromises()
    await wrapper.vm.$nextTick()
    expect(wrapper.vm.genelBakis).toBe(true)
    expect(wrapper.find('.ozet').exists()).toBe(true)
  })

  it('anahtar tabanli bolumSec gecersiz anahtari yok sayar', async () => {
    const { wrapper, router } = await gorunumKur('USER')

    wrapper.vm.bolumSec('yok-boyle-bolum')
    await flushPromises()
    expect(router.currentRoute.value.query.bolum).toBeUndefined()

    wrapper.vm.bolumSec('marka')
    await flushPromises()
    await wrapper.vm.$nextTick()
    expect(router.currentRoute.value.query.bolum).toBe('marka')
    expect(wrapper.vm.bolumSecim).toBe('marka')
  })

  it('/profil rotasi profil bolumune yonlendirir', async () => {
    const { wrapper, router } = await gorunumKur('USER', '/profil')
    expect(router.currentRoute.value.path).toBe('/hesap-ayarlari')
    expect(router.currentRoute.value.query.bolum).toBe('profil')
    expect(wrapper.vm.bolumSecim).toBe('profil')
  })

  it('guvenlik kartinda 2FA durumunu renkli etiketle gosterir', async () => {
    const { wrapper } = await gorunumKur('USER')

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
    const { wrapper } = await gorunumKur('USER')
    expect(wrapper.find('[data-test="hizli-subeler"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="hizli-bildirimler"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="hizli-kullanicilar"]').exists()).toBe(false)
    expect(wrapper.find('[data-test="hizli-sirketler"]').exists()).toBe(false)
    expect(wrapper.find('[data-test="hizli-yedekler"]').exists()).toBe(false)

    const admin = await gorunumKur('ADMIN')
    expect(admin.wrapper.find('[data-test="hizli-kullanicilar"]').exists()).toBe(true)
    expect(admin.wrapper.find('[data-test="hizli-sirketler"]').exists()).toBe(true)
    expect(admin.wrapper.find('[data-test="hizli-yedekler"]').exists()).toBe(true)
  })

  it('hizli baglantilar anahtarla dogru bolume gider', async () => {
    const { wrapper, router } = await gorunumKur('ADMIN')

    await wrapper.find('[data-test="hizli-bildirimler"]').trigger('click')
    await flushPromises()
    await wrapper.vm.$nextTick()
    expect(router.currentRoute.value.query.bolum).toBe('bildirimler')
    expect(wrapper.find('.bolum-baslik').text()).toBe(i18n.global.t('hesapAyarlari.bildirimler'))

    await router.replace('/hesap-ayarlari')
    await flushPromises()
    await wrapper.vm.$nextTick()

    await wrapper.find('[data-test="hizli-entegrasyonlar"]').trigger('click')
    await flushPromises()
    await wrapper.vm.$nextTick()
    expect(router.currentRoute.value.query.bolum).toBe('entegrasyonlar')
    expect(wrapper.find('.bolum-baslik').text()).toBe(i18n.global.t('hesapAyarlari.entegrasyonlar'))

    await router.replace('/hesap-ayarlari')
    await flushPromises()
    await wrapper.vm.$nextTick()

    await wrapper.find('[data-test="hizli-kullanicilar"]').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.path).toBe('/kullanicilar')
  })
})

describe('HesapAyarlari.vue', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
  })

  it('renders settings page without errors', async () => {
    const { wrapper } = await gorunumKur('USER')
    expect(wrapper.find('.hesap-ayarlari').exists()).toBe(true)
  })

  it('renders AI Settings card and inputs (admin)', async () => {
    const { wrapper } = await gorunumKur('ADMIN', '/hesap-ayarlari?bolum=entegrasyonlar')
    expect(wrapper.find('.ai-ayar-kart').exists()).toBe(true)
  })

  it('bildirim tercihleri tek liste konteynerinde satirlar halinde gosterilir', async () => {
    const { wrapper } = await gorunumKur('USER', '/hesap-ayarlari?bolum=bildirimler')
    await flushPromises()
    await wrapper.vm.$nextTick()
    const liste = wrapper.find('.tercih-liste')
    expect(liste.exists()).toBe(true)
    expect(wrapper.findAll('.tercih-satir').length).toBe(10)
  })

  it('token listesi kart konteynerinde render edilir (admin)', async () => {
    const { wrapper } = await gorunumKur('ADMIN', '/hesap-ayarlari?bolum=entegrasyonlar')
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
    const { wrapper } = await gorunumKur('ADMIN', '/hesap-ayarlari?bolum=entegrasyonlar')
    wrapper.vm.tokenlar = []
    wrapper.vm.yeniToken = ''
    await flushPromises()
    await wrapper.vm.$nextTick()
    expect(wrapper.find('.token-liste').exists()).toBe(true)
    expect(wrapper.find('.token-bos').exists()).toBe(true)
  })

  it('bolum degisince ust baslik ve aciklama guncellenir', async () => {
    const { wrapper } = await gorunumKur('USER', '/hesap-ayarlari?bolum=gorunum')
    await flushPromises()
    await wrapper.vm.$nextTick()

    expect(wrapper.find('.bolum-baslik').text()).toBe(i18n.global.t('hesapAyarlari.gorunum'))
    expect(wrapper.find('.bolum-aciklama').text()).toBe(
      i18n.global.t('hesapAyarlari.bolumAcinlamalari.gorunumMetni')
    )
  })

  it('profil kaydet sticky cubukta tektir; dirty olmadan pasif, degisince aktif, kaydedince pasif', async () => {
    const { wrapper } = await gorunumKur('USER', '/hesap-ayarlari?bolum=profil')
    const kaydet = kaydetButonu(wrapper)
    expect(kaydet.exists()).toBe(true)
    expect(kaydet.attributes('disabled')).toBeDefined()

    // Kart footer'inda ikinci bir "Profili Kaydet" butonu olmamali.
    const profilKaydetEtiketi = i18n.global.t('hesapAyarlari.profiliKaydet')
    const tumButonlar = wrapper.findAll('button').filter((b) => b.text() === profilKaydetEtiketi)
    expect(tumButonlar).toHaveLength(1)
    const footerMetinleri = wrapper.findAll('.p-card-footer').map((f) => f.text())
    expect(footerMetinleri.join(' ')).not.toContain(profilKaydetEtiketi)

    const spy = vi.spyOn(kullaniciAPI, 'beniGuncelle').mockResolvedValue({ data: {} })
    await kaydet.trigger('click')
    await flushPromises()
    expect(spy).not.toHaveBeenCalled()

    wrapper.vm.profilForm.displayName = 'Yeni Ad'
    await wrapper.vm.$nextTick()
    expect(kaydet.attributes('disabled')).toBeUndefined()

    await kaydet.trigger('click')
    await flushPromises()
    expect(spy).toHaveBeenCalledTimes(1)
    expect(spy).toHaveBeenCalledWith(expect.objectContaining({ displayName: 'Yeni Ad' }))
    expect(kaydet.attributes('disabled')).toBeDefined()

    // Kaydettikten sonra tekrar degisiklik yapilirsa buton yeniden aktiflesir.
    wrapper.vm.profilForm.displayName = 'Başka Ad'
    await wrapper.vm.$nextTick()
    expect(kaydet.attributes('disabled')).toBeUndefined()
    spy.mockRestore()
  })

  it('profildeki kaydedilmemis degisiklik bolum degisince korunur', async () => {
    const { wrapper, router } = await gorunumKur('USER', '/hesap-ayarlari?bolum=profil')
    wrapper.vm.profilForm.displayName = 'Kaydedilmedi'
    await wrapper.vm.$nextTick()
    expect(kaydetButonu(wrapper).attributes('disabled')).toBeUndefined()

    await router.replace('/hesap-ayarlari?bolum=guvenlik')
    await flushPromises()
    await wrapper.vm.$nextTick()
    expect(wrapper.vm.profilForm.displayName).toBe('Kaydedilmedi')

    await router.replace('/hesap-ayarlari?bolum=profil')
    await flushPromises()
    await wrapper.vm.$nextTick()
    expect(wrapper.vm.profilForm.displayName).toBe('Kaydedilmedi')
    expect(kaydetButonu(wrapper).attributes('disabled')).toBeUndefined()
  })

  it('bildirimlerde kopya Kaydet yoktur; sticky Kaydet dirty olmadan pasif, degisince aktif, kaydedince pasif', async () => {
    const { wrapper } = await gorunumKur('USER', '/hesap-ayarlari?bolum=bildirimler')
    const kaydet = kaydetButonu(wrapper)
    expect(kaydet.exists()).toBe(true)
    expect(kaydet.attributes('disabled')).toBeDefined()

    const kaydetEtiketi = i18n.global.t('common.save')
    const footerEtiketleri = wrapper
      .findAll('.p-card-footer .btn-label')
      .map((el) => el.text())
    expect(footerEtiketleri).not.toContain(kaydetEtiketi)

    const spy = vi.spyOn(kullaniciAPI, 'bildirimTercihleriGuncelle').mockResolvedValue({ data: {} })
    await kaydet.trigger('click')
    await flushPromises()
    expect(spy).not.toHaveBeenCalled()

    wrapper.vm.bildirimTipleri[0].secili = false
    await wrapper.vm.$nextTick()
    expect(kaydet.attributes('disabled')).toBeUndefined()

    await kaydet.trigger('click')
    await flushPromises()
    expect(spy).toHaveBeenCalledTimes(1)
    const gonderilen = spy.mock.calls[0][0]
    expect(gonderilen).not.toContain('STOK')
    expect(gonderilen).toContain('AJANDA')
    expect(kaydet.attributes('disabled')).toBeDefined()
    spy.mockRestore()
  })

  it('bolum aksiyon cubugundaki kaydet data-test secicisi ile profil kaydetmeyi tetikler', async () => {
    const { wrapper } = await gorunumKur('USER', '/hesap-ayarlari?bolum=profil')
    const spy = vi.spyOn(kullaniciAPI, 'beniGuncelle').mockResolvedValue({ data: {} })
    wrapper.vm.profilForm.companyName = 'Yeni Firma'
    await wrapper.vm.$nextTick()

    const kaydet = wrapper.find('[data-test="bolum-kaydet"]')
    expect(kaydet.exists()).toBe(true)
    await kaydet.trigger('click')
    await flushPromises()
    expect(spy).toHaveBeenCalledTimes(1)
    spy.mockRestore()
  })
})
