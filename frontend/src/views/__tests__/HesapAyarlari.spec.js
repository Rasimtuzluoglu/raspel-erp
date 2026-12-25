import { describe, it, expect, vi, beforeEach } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { createRouter, createMemoryHistory } from 'vue-router'
import ToastService from 'primevue/toastservice'
import ConfirmationService from 'primevue/confirmationservice'
import PrimeVue from 'primevue/config'
import { useAuthStore } from '../../stores/authStore.js'
import { kullaniciAPI, aiConfigAPI, apiTokenAPI, sirketAPI } from '../../api/index.js'
import {
  useBildirimTercihleri,
  bildirimTercihleriniSifirla
} from '../../composables/useBildirimTercihleri.js'
import i18n from '../../i18n.js'
import Card from 'primevue/card'
import ToggleSwitch from 'primevue/toggleswitch'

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
      { path: '/yetki-yonetimi', component: BosSayfa },
      { path: '/subeler', component: BosSayfa },
      { path: '/donemler', component: BosSayfa },
      { path: '/yedekler', component: BosSayfa },
      { path: '/sistem', component: BosSayfa },
      { path: '/sistem-durum', component: BosSayfa },
      { path: '/veri-aktar', component: BosSayfa },
      { path: '/onay-ayarlari', component: BosSayfa },
      { path: '/kategoriler', component: BosSayfa },
      { path: '/yasal', component: BosSayfa },
      { path: '/yeni-yil-sihirbazi', component: BosSayfa },
      { path: '/anomaliler', component: BosSayfa },
      { path: '/profil', redirect: { path: '/hesap-ayarlari', query: { bolum: 'profil' } } }
    ]
  })
  await router.push(baslangic)
  await router.isReady()
  return router
}

const gorunumKur = async (rol = 'USER', baslangic = '/hesap-ayarlari', secenekler = {}) => {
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
  if (secenekler.sirketId != null) auth.sirketId = secenekler.sirketId
  if (secenekler.yetkiler !== undefined) {
    auth.yetkiler = secenekler.yetkiler
    auth.yetkiYuklendi = true
  }
  const router = await rotaKur(baslangic)
  const HesapAyarlari = (await import('../HesapAyarlari.vue')).default
  const yerelStubs = { ...stubs, Button: butonStub, Tag: etiketStub, ...(secenekler.stubs || {}) }
  const yerelComponents = { Card, ...(secenekler.components || {}) }
  if (secenekler.gercekToggle) {
    delete yerelStubs.ToggleSwitch
    yerelComponents.ToggleSwitch = ToggleSwitch
  }
  const eklentiler = [pinia, router, ToastService, ConfirmationService, i18n]
  if (secenekler.gercekToggle) eklentiler.push(PrimeVue)
  const wrapper = mount(HesapAyarlari, {
    global: {
      stubs: yerelStubs,
      components: yerelComponents,
      plugins: eklentiler
    }
  })
  await flushPromises()
  return { wrapper, router, auth }
}

const kaydetButonu = (wrapper) => wrapper.find('[data-test="bolum-kaydet"]')

beforeEach(() => {
  bildirimTercihleriniSifirla()
})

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
    expect(wrapper.findAll('.ozet-kart')).toHaveLength(4)
    expect(wrapper.find('.ayarlar-nav-merkez').classes()).toContain('aktif')
    expect(wrapper.find('.bolum-ust').isVisible()).toBe(false)
  })

  it('gizli tablist/TabView DOM da kalmaz; sadece aktif bolum render edilir', async () => {
    const { wrapper } = await gorunumKur('USER', '/hesap-ayarlari?bolum=profil')
    expect(wrapper.find('.p-tabview').exists()).toBe(false)
    expect(wrapper.find('[role="tablist"]').exists()).toBe(false)
    expect(wrapper.find('[data-bolum="profil"]').exists()).toBe(true)
    expect(wrapper.find('[data-bolum="guvenlik"]').exists()).toBe(false)
    expect(wrapper.findAll('h2').filter((h) => h.classes().includes('bolum-baslik'))).toHaveLength(1)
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
    expect(wrapper.vm.aktifAnahtar).toBe('profil')
    expect(wrapper.vm.bolumSecim).toBe('profil')
    expect(wrapper.find('.ozet').exists()).toBe(false)
    expect(wrapper.find('.bolum-ust').isVisible()).toBe(true)
  })

  it('nav tiklamasi URL e yazar, aktif stili ve basligi gunceller', async () => {
    const { wrapper, router } = await gorunumKur('ADMIN')
    const ogeler = wrapper.findAll('.ayarlar-nav-oge')
    expect(ogeler.length).toBe(7)
    expect(ogeler.map((o) => o.text())).not.toContain(i18n.global.t('hesapAyarlari.sistem'))

    await ogeler[4].trigger('click')
    await flushPromises()
    await wrapper.vm.$nextTick()

    expect(router.currentRoute.value.query.bolum).toBe('entegrasyonlar')
    expect(wrapper.vm.bolumSecim).toBe('entegrasyonlar')
    expect(ogeler[4].classes()).toContain('aktif')
    expect(wrapper.find('.bolum-baslik').text()).toBe(i18n.global.t('hesapAyarlari.entegrasyonlar'))
  })

  it('admin olmayan kullanicida nav ve mobil secici admin bolumlerini gizler', async () => {
    const { wrapper } = await gorunumKur('USER', '/hesap-ayarlari?bolum=profil')
    const etiketler = wrapper.findAll('.ayarlar-nav-oge').map((o) => o.text())
    expect(etiketler).toHaveLength(6)
    expect(etiketler).not.toContain(i18n.global.t('hesapAyarlari.entegrasyonlar'))
    expect(etiketler).not.toContain(i18n.global.t('hesapAyarlari.sistem'))
    expect(etiketler).toContain(i18n.global.t('hesapAyarlari.marka'))

    const degerler = wrapper.findAll('[data-test="bolum-secici"] option').map((o) => o.attributes('value'))
    expect(degerler).toEqual([
      'genelBakis',
      'profil',
      'guvenlik',
      'gorunum',
      'bildirimler',
      'yazdirma',
      'marka'
    ])
  })

  it('DRIVER icin Marka ve Yazdirma bolumleri/kartlari gizlenir', async () => {
    const { wrapper } = await gorunumKur('DRIVER')
    const etiketler = wrapper.findAll('.ayarlar-nav-oge').map((o) => o.text())
    expect(etiketler).not.toContain(i18n.global.t('hesapAyarlari.marka'))
    expect(etiketler).not.toContain(i18n.global.t('hesapAyarlari.yazdirma'))
    expect(wrapper.find('[data-test="ozet-marka-duzenle"]').exists()).toBe(false)
    expect(wrapper.findAll('.ozet-kart')).toHaveLength(3)
    expect(wrapper.findAll('[data-test="bolum-secici"] option').map((o) => o.attributes('value')))
      .not.toContain('yazdirma')
  })

  it('DRIVER dogrudan yazdirma bolumune gelirse bilgi ve donus gorur', async () => {
    const { wrapper } = await gorunumKur('DRIVER', '/hesap-ayarlari?bolum=yazdirma')
    expect(wrapper.find('[data-test="bolum-erisim-yok"]').exists()).toBe(true)
    expect(wrapper.find('[data-bolum="yazdirma"]').exists()).toBe(false)
    expect(wrapper.find('[data-test="fis-durum"]').exists()).toBe(false)
  })

  it('TEMA paletleri tek kaynaktan 6 renk olarak sunulur (Görünüm)', async () => {
    const { wrapper } = await gorunumKur('USER', '/hesap-ayarlari?bolum=gorunum')
    const noktalar = wrapper.findAll('.renk-dot')
    expect(noktalar).toHaveLength(6)
    const etiketler = noktalar.map((n) => n.attributes('aria-label'))
    expect(etiketler).toContain(i18n.global.t('hesapAyarlari.renkPembe'))
    expect(etiketler).toContain(i18n.global.t('hesapAyarlari.renkTurkuaz'))
  })

  it('profil firma adi alani aciklanir ve admin icin sirket bilgilerine baglanti verir', async () => {
    const kullanici = await gorunumKur('USER', '/hesap-ayarlari?bolum=profil')
    expect(kullanici.wrapper.find('#profil-firma-adi-yardim').exists()).toBe(true)
    expect(kullanici.wrapper.find('[data-test="profil-sirket-baglanti"]').exists()).toBe(false)

    const admin = await gorunumKur('ADMIN', '/hesap-ayarlari?bolum=profil')
    const baglanti = admin.wrapper.find('[data-test="profil-sirket-baglanti"]')
    expect(baglanti.exists()).toBe(true)
    await baglanti.trigger('click')
    await flushPromises()
    expect(admin.router.currentRoute.value.path).toBe('/sirketler')
  })

  it('admin olmayan dogrudan admin bolumu isteginde cikmaz sokak yerine bilgi ve donus gorur', async () => {
    const { wrapper, router } = await gorunumKur('USER', '/hesap-ayarlari?bolum=entegrasyonlar')
    expect(wrapper.find('[data-test="bolum-erisim-yok"]').exists()).toBe(true)
    expect(wrapper.find('.ai-ayar-kart').exists()).toBe(false)
    expect(wrapper.find('[data-bolum="entegrasyonlar"]').exists()).toBe(false)
    expect(wrapper.find('.bolum-ust-sag').exists()).toBe(false)

    await wrapper.find('[data-test="erisim-genel-bakis"]').trigger('click')
    await flushPromises()
    await wrapper.vm.$nextTick()
    expect(router.currentRoute.value.query.bolum).toBeUndefined()
    expect(wrapper.vm.genelBakis).toBe(true)
    expect(wrapper.find('.ozet').exists()).toBe(true)
  })

  it('kaldirilan sistem bolumu URL ile acilamaz; Guncelleme baglantisi Sistem Merkezi Guncellemeler sekmesine gider', async () => {
    const sistem = await gorunumKur('ADMIN', '/hesap-ayarlari?bolum=sistem')
    expect(sistem.wrapper.find('.ozet').exists()).toBe(true)
    expect(sistem.wrapper.find('[data-bolum="sistem"]').exists()).toBe(false)

    const entegrasyon = await gorunumKur('ADMIN', '/hesap-ayarlari?bolum=entegrasyonlar')
    const bolum = entegrasyon.wrapper.find('[data-bolum="entegrasyonlar"]')
    expect(bolum.exists()).toBe(true)
    expect(bolum.find('[data-test="guncelleme-karti"]').exists()).toBe(false)
    expect(bolum.find('[data-test="guncelleme-kontrol"]').exists()).toBe(false)
    expect(bolum.text()).not.toContain(i18n.global.t('hesapAyarlari.githubdanGuncellemeAl'))
    const link = bolum.find('[data-test="guncelleme-sistem-merkezi-link"]')
    expect(link.exists()).toBe(true)
    expect(link.element.tagName).toBe('A')
    expect(link.attributes('href')).toBe('/sistem?sekme=guncellemeler')
    expect(link.text()).toContain(i18n.global.t('hesapAyarlari.guncellemeleriSistemMerkezindeAc'))
    expect(bolum.text()).toContain(i18n.global.t('hesapAyarlari.guncellemeSistemMerkeziAciklama'))
    await link.trigger('click')
    await flushPromises()
    expect(entegrasyon.router.currentRoute.value.path).toBe('/sistem')
    expect(entegrasyon.router.currentRoute.value.query.sekme).toBe('guncellemeler')
  })

  it('admin olmayan marka bolumune (DRIVER) dogrudan gelirse bilgi ve donus gorur', async () => {
    const { wrapper } = await gorunumKur('DRIVER', '/hesap-ayarlari?bolum=marka')
    expect(wrapper.find('[data-test="bolum-erisim-yok"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="marka-hata"]').exists()).toBe(false)
    expect(wrapper.find('.marka-onizleme').exists()).toBe(false)
  })

  it('Genel Bakis kartlari rol kuralina uyar (entegrasyon admin, marka backend rolleri)', async () => {
    const kullanici = await gorunumKur('USER')
    expect(kullanici.wrapper.find('[data-test="ozet-ai-yonet"]').exists()).toBe(false)
    expect(kullanici.wrapper.find('[data-test="ozet-marka-duzenle"]').exists()).toBe(true)
    expect(kullanici.wrapper.findAll('.ozet-kart')).toHaveLength(4)

    const admin = await gorunumKur('ADMIN')
    expect(admin.wrapper.find('[data-test="ozet-ai-yonet"]').exists()).toBe(true)
    expect(admin.wrapper.find('[data-test="ozet-marka-duzenle"]').exists()).toBe(true)
    expect(admin.wrapper.findAll('.ozet-kart')).toHaveLength(5)

    const muhasebe = await gorunumKur('MUHASEBE')
    expect(muhasebe.wrapper.find('[data-test="ozet-ai-yonet"]').exists()).toBe(false)
    expect(muhasebe.wrapper.find('[data-test="ozet-marka-duzenle"]').exists()).toBe(true)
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
      'yazdirma',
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

  it('Yönetim grubu 4 alt grupta yetki/role göre filtrelenir; Genel Bakışta mükerrer hızlı bağlantı kartı yok', async () => {
    // Admin tüm yönetim bağlantılarını 4 alt grupta görür.
    const admin = await gorunumKur('ADMIN')
    expect(admin.wrapper.find('.ozet-baglantilar').exists()).toBe(false)
    const adminLinkler = admin.wrapper.findAll('.ayarlar-nav .ayarlar-nav-baglanti')
    expect(adminLinkler).toHaveLength(11)
    expect(admin.wrapper.findAll('.ayarlar-nav .ayarlar-nav-baglanti i:first-child')).toHaveLength(11)
    expect(admin.wrapper.find('.ayarlar-nav').text()).toContain(i18n.global.t('hesapAyarlari.grupSistem'))
    expect(i18n.global.t('hesapAyarlari.grupSistem')).toBe('Kurumsal')
    for (const grup of ['organizasyon', 'erisim', 'veriSistem', 'kurallar']) {
      expect(admin.wrapper.find(`.ayarlar-nav [data-test="yonetim-grup-${grup}"]`).exists()).toBe(true)
    }
    expect(admin.wrapper.find('.ayarlar-nav [data-test="yonetim-sirketler"]').exists()).toBe(true)
    expect(admin.wrapper.find('.ayarlar-nav [data-test="yonetim-kullanicilar"]').exists()).toBe(true)
    expect(admin.wrapper.find('.ayarlar-nav [data-test="yonetim-yeni-yil-sihirbazi"]').exists()).toBe(true)
    expect(admin.wrapper.find('.ayarlar-nav [data-test="yonetim-kategoriler"]').exists()).toBe(true)
    expect(admin.wrapper.find('.ayarlar-nav [data-test="yonetim-yasal"]').exists()).toBe(true)
    expect(admin.wrapper.find('.ayarlar-nav [data-test="yonetim-sistem-merkezi"]').exists()).toBe(true)
    expect(admin.wrapper.find('.ayarlar-nav [data-test="yonetim-yedekler"]').exists()).toBe(false)
    expect(admin.wrapper.find('.ayarlar-nav [data-test="yonetim-sistem-durum"]').exists()).toBe(false)
    expect(admin.wrapper.find('.ayarlar-nav [data-test="yonetim-anomaliler"]').exists()).toBe(false)

    // SISTEM_READ + RAPOR_READ olan USER: admin-only sayfalar ve izinsiz kategoriler gizli.
    const kullanici = await gorunumKur('USER', '/hesap-ayarlari?bolum=profil', {
      yetkiler: ['SISTEM_READ', 'RAPOR_READ']
    })
    const kLinkler = kullanici.wrapper.findAll('.ayarlar-nav .ayarlar-nav-baglanti')
    expect(kLinkler).toHaveLength(6)
    for (const key of ['subeler', 'donemler', 'veri-aktar', 'sistem-merkezi', 'onay-ayarlari', 'yasal']) {
      expect(kullanici.wrapper.find(`.ayarlar-nav [data-test="yonetim-${key}"]`).exists()).toBe(true)
    }
    for (const key of ['sirketler', 'kullanicilar', 'yetki-yonetimi', 'kategoriler', 'yeni-yil-sihirbazi']) {
      expect(kullanici.wrapper.find(`.ayarlar-nav [data-test="yonetim-${key}"]`).exists()).toBe(false)
    }
    expect(kullanici.wrapper.find('.ayarlar-nav [data-test="yonetim-grup-erisim"]').exists()).toBe(false)
    expect(kullanici.wrapper.find('.ayarlar-nav [data-test="yonetim-grup-organizasyon"]').exists()).toBe(true)

    // Hiçbir izni olmayan kullanıcıda yalnız izin istemeyen Yasal Metinler görünür.
    const yetkisiz = await gorunumKur('USER', '/hesap-ayarlari?bolum=profil', { yetkiler: [] })
    expect(yetkisiz.wrapper.findAll('.ayarlar-nav .ayarlar-nav-baglanti')).toHaveLength(1)
    expect(yetkisiz.wrapper.find('.ayarlar-nav [data-test="yonetim-yasal"]').exists()).toBe(true)
    expect(yetkisiz.wrapper.find('[data-test="yonetim-mobil"]').exists()).toBe(true)
  })

  it('Yönetim bağlantıları mobil listede de alt gruplarla görünür ve hedef sayfaya yönlendirir', async () => {
    const { wrapper, router } = await gorunumKur('ADMIN')
    const mobil = wrapper.find('[data-test="yonetim-mobil"]')
    expect(mobil.exists()).toBe(true)
    expect(mobil.findAll('.ayarlar-nav-baglanti')).toHaveLength(11)
    for (const grup of ['organizasyon', 'erisim', 'veriSistem', 'kurallar']) {
      expect(mobil.find(`[data-test="yonetim-mobil-grup-${grup}"]`).exists()).toBe(true)
    }
    expect(mobil.find('[data-test="yonetim-mobil-onay-ayarlari"]').exists()).toBe(true)
    expect(mobil.find('[data-test="yonetim-mobil-sistem-merkezi"]').exists()).toBe(true)

    const baglanti = wrapper.find('.ayarlar-nav [data-test="yonetim-kullanicilar"]')
    await baglanti.trigger('click')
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

  it('Google eski kayitli Gemini modelini guncel varsayilan modele duser', async () => {
    const aiSpy = vi.spyOn(aiConfigAPI, 'getConfig').mockResolvedValue({
      data: { provider: 'GOOGLE', model: 'gemini-2.5-flash', apiKey: 'AQ.****abcd', durum: 'AKTIF' }
    })
    const tokenSpy = vi.spyOn(apiTokenAPI, 'listele').mockResolvedValue({ data: [] })

    const { wrapper } = await gorunumKur('ADMIN', '/hesap-ayarlari?bolum=entegrasyonlar')
    await flushPromises()
    await wrapper.vm.$nextTick()

    expect(wrapper.vm.aiForm.provider).toBe('GOOGLE')
    expect(wrapper.vm.aiForm.model).toBe('gemini-3.5-flash-lite')
    aiSpy.mockRestore()
    tokenSpy.mockRestore()
  })

  it('bildirim tercihleri tek liste konteynerinde satirlar halinde gosterilir', async () => {
    const { wrapper } = await gorunumKur('USER', '/hesap-ayarlari?bolum=bildirimler')
    await flushPromises()
    await wrapper.vm.$nextTick()
    const liste = wrapper.find('.tercih-liste')
    expect(liste.exists()).toBe(true)
    expect(wrapper.findAll('.tercih-satir').length).toBe(10)
    // Masaustu/PWA kanal yonetimi de Ayarlar Bildirimler bolumunde.
    expect(wrapper.find('[data-test="bildirim-kanallari"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="bildirim-kanallari"]').text()).toContain(
      i18n.global.t('bildirim.masaustuBaslik')
    )
    expect(wrapper.find('[data-test="bildirim-kanallari"]').text()).toContain(
      i18n.global.t('bildirim.pushBaslik')
    )
  })

  it('Genel Bakis Marka kartinda logo yuklenirken logoYok yanip sonmez', async () => {
    let coz
    const bekleyen = new Promise((r) => { coz = r })
    const logoSpy = vi.spyOn(sirketAPI, 'getById').mockReturnValue(bekleyen)
    const { wrapper } = await gorunumKur('USER', undefined, { sirketId: 1 })

    expect(wrapper.find('[data-test="ozet-logo-durum"]').exists()).toBe(false)
    expect(wrapper.find('.ozet-durum .skeleton-item').exists()).toBe(true)

    coz({ data: { logoUrl: '/logo.png' } })
    await flushPromises()
    await wrapper.vm.$nextTick()
    const etiket = wrapper.find('[data-test="ozet-logo-durum"]')
    expect(etiket.exists()).toBe(true)
    expect(etiket.text()).toBe(i18n.global.t('hesapAyarlari.logoVar'))
    logoSpy.mockRestore()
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

  it('Marka bölümünde admin için Şirketler yönlendirmesi görünür, USER/MUHASEBE için gizlidir', async () => {
    const admin = await gorunumKur('ADMIN', '/hesap-ayarlari?bolum=marka')
    const baglanti = admin.wrapper.find('[data-test="marka-sirketler-baglanti"]')
    expect(baglanti.exists()).toBe(true)
    await baglanti.trigger('click')
    await flushPromises()
    expect(admin.router.currentRoute.value.path).toBe('/sirketler')

    const kullanici = await gorunumKur('USER', '/hesap-ayarlari?bolum=marka')
    expect(kullanici.wrapper.find('[data-test="marka-sirketler-baglanti"]').exists()).toBe(false)
    const muhasebe = await gorunumKur('MUHASEBE', '/hesap-ayarlari?bolum=marka')
    expect(muhasebe.wrapper.find('[data-test="marka-sirketler-baglanti"]').exists()).toBe(false)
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

    useBildirimTercihleri().tercihAyarla('STOK', false)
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

describe('Faz 2 — rol, tembel yukleme ve hata durumlari', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
  })

  it('mount ta admin olmayan icin admin uclari cagrilmaz; admin uclari ilk bolum acilisinda bir kez cagrilir', async () => {
    const aiSpy = vi.spyOn(aiConfigAPI, 'getConfig').mockResolvedValue({
      data: { provider: 'OPENAI', model: 'gpt-4o', durum: 'YAPILANDIRILMADI' }
    })
    const tokenSpy = vi.spyOn(apiTokenAPI, 'listele').mockResolvedValue({ data: [] })

    // USER: mount ve dogrudan admin bolumu istegi => istek yok.
    const kullanici = await gorunumKur('USER')
    expect(aiSpy).not.toHaveBeenCalled()
    expect(tokenSpy).not.toHaveBeenCalled()
    await kullanici.router.replace('/hesap-ayarlari?bolum=entegrasyonlar')
    await flushPromises()
    await kullanici.wrapper.vm.$nextTick()
    expect(aiSpy).not.toHaveBeenCalled()
    expect(tokenSpy).not.toHaveBeenCalled()

    // ADMIN: mount ta istek yok; entegrasyonlar acilinca bir kez; tekrar acilista tekrar yok.
    const admin = await gorunumKur('ADMIN')
    expect(aiSpy).not.toHaveBeenCalled()
    expect(tokenSpy).not.toHaveBeenCalled()

    await admin.router.replace('/hesap-ayarlari?bolum=entegrasyonlar')
    await flushPromises()
    await admin.wrapper.vm.$nextTick()
    expect(aiSpy).toHaveBeenCalledTimes(1)
    expect(tokenSpy).toHaveBeenCalledTimes(1)

    await admin.router.replace('/hesap-ayarlari?bolum=profil')
    await flushPromises()
    await admin.router.replace('/hesap-ayarlari?bolum=entegrasyonlar')
    await flushPromises()
    await admin.wrapper.vm.$nextTick()
    expect(aiSpy).toHaveBeenCalledTimes(1)
    expect(tokenSpy).toHaveBeenCalledTimes(1)

    aiSpy.mockRestore()
    tokenSpy.mockRestore()
  })

  it('AI yukleme hatasinda mesaj ve Tekrar Dene gosterir; tekrar deneme basarili olunca form acilir', async () => {
    const aiSpy = vi.spyOn(aiConfigAPI, 'getConfig')
      .mockRejectedValueOnce(new Error('ai boom'))
      .mockResolvedValueOnce({ data: { provider: 'OPENAI', model: 'gpt-4o', durum: 'AKTIF' } })
    const tokenSpy = vi.spyOn(apiTokenAPI, 'listele').mockResolvedValue({ data: [] })

    const { wrapper } = await gorunumKur('ADMIN', '/hesap-ayarlari?bolum=entegrasyonlar')
    await flushPromises()
    await wrapper.vm.$nextTick()

    const hata = wrapper.find('[data-test="ai-hata"]')
    expect(hata.exists()).toBe(true)
    expect(hata.text()).toContain(i18n.global.t('common.retry'))

    await hata.find('button').trigger('click')
    await flushPromises()
    await wrapper.vm.$nextTick()

    expect(aiSpy).toHaveBeenCalledTimes(2)
    expect(wrapper.find('[data-test="ai-hata"]').exists()).toBe(false)
    expect(wrapper.find('.ai-ayar-kart .form-grid').exists()).toBe(true)
    aiSpy.mockRestore()
    tokenSpy.mockRestore()
  })

  it('token listesi yukleme hatasinda bos listeden ayrisir; Tekrar Dene ile liste gelir', async () => {
    const tokenSpy = vi.spyOn(apiTokenAPI, 'listele')
      .mockRejectedValueOnce(new Error('token boom'))
      .mockResolvedValueOnce({ data: [{ id: 1, ad: 'CI Token', olusturmaTarihi: null }] })
    const aiSpy = vi.spyOn(aiConfigAPI, 'getConfig').mockResolvedValue({
      data: { provider: 'OPENAI', model: 'gpt-4o', durum: 'YAPILANDIRILMADI' }
    })

    const { wrapper } = await gorunumKur('ADMIN', '/hesap-ayarlari?bolum=entegrasyonlar')
    await flushPromises()
    await wrapper.vm.$nextTick()

    const hata = wrapper.find('[data-test="token-hata"]')
    expect(hata.exists()).toBe(true)
    expect(wrapper.find('.token-liste').exists()).toBe(false)

    await hata.find('button').trigger('click')
    await flushPromises()
    await wrapper.vm.$nextTick()

    expect(tokenSpy).toHaveBeenCalledTimes(2)
    expect(wrapper.find('[data-test="token-hata"]').exists()).toBe(false)
    expect(wrapper.find('.token-liste').exists()).toBe(true)
    expect(wrapper.findAll('.token-satir')).toHaveLength(1)
    tokenSpy.mockRestore()
    aiSpy.mockRestore()
  })

  it('oturumlar yukleme hatasinda hata + Tekrar Dene gosterir ve tekrar dener', async () => {
    const oturumSpy = vi.spyOn(kullaniciAPI, 'aktifOturumlar')
      .mockRejectedValueOnce(new Error('oturum boom'))
      .mockResolvedValueOnce({ data: [] })

    const { wrapper } = await gorunumKur('USER', '/hesap-ayarlari?bolum=guvenlik')
    await flushPromises()
    await wrapper.vm.$nextTick()

    const hata = wrapper.find('[data-test="oturum-hata"]')
    expect(hata.exists()).toBe(true)
    expect(wrapper.text()).toContain(i18n.global.t('hesapAyarlari.aktifOturumlar'))
    expect(wrapper.text()).toContain(i18n.global.t('hesapAyarlari.oturumAciklama'))

    await hata.find('button').trigger('click')
    await flushPromises()
    await wrapper.vm.$nextTick()

    expect(oturumSpy).toHaveBeenCalledTimes(2)
    expect(wrapper.find('[data-test="oturum-hata"]').exists()).toBe(false)
    oturumSpy.mockRestore()
  })

  it('bildirim tercihleri yukleme hatasinda hata + Tekrar Dene gosterir ve tekrar dener', async () => {
    const tercihSpy = vi.spyOn(kullaniciAPI, 'bildirimTercihleriGetir')
      .mockRejectedValueOnce(new Error('tercih boom'))
      .mockResolvedValueOnce({ data: [] })

    const { wrapper } = await gorunumKur('USER', '/hesap-ayarlari?bolum=bildirimler')
    await flushPromises()
    await wrapper.vm.$nextTick()

    const hata = wrapper.find('[data-test="bildirim-hata"]')
    expect(hata.exists()).toBe(true)
    expect(wrapper.find('.tercih-liste').exists()).toBe(false)

    await hata.find('button').trigger('click')
    await flushPromises()
    await wrapper.vm.$nextTick()

    expect(tercihSpy).toHaveBeenCalledTimes(2)
    expect(wrapper.find('[data-test="bildirim-hata"]').exists()).toBe(false)
    expect(wrapper.findAll('.tercih-satir')).toHaveLength(10)
    tercihSpy.mockRestore()
  })

  it('marka logo yukleme hatasi bos durumdan ayrilir; Tekrar Dene ile logo gelir', async () => {
    const logoSpy = vi.spyOn(sirketAPI, 'getById')
      .mockRejectedValueOnce(new Error('logo boom'))
      .mockResolvedValueOnce({ data: { logoUrl: '/logo.png' } })

    const { wrapper } = await gorunumKur('USER', '/hesap-ayarlari?bolum=marka', { sirketId: 1 })
    await flushPromises()
    await wrapper.vm.$nextTick()

    const hata = wrapper.find('[data-test="marka-hata"]')
    expect(hata.exists()).toBe(true)
    expect(wrapper.find('.marka-onizleme').exists()).toBe(false)

    await hata.find('button').trigger('click')
    await flushPromises()
    await wrapper.vm.$nextTick()

    expect(logoSpy).toHaveBeenCalledTimes(2)
    expect(wrapper.find('[data-test="marka-hata"]').exists()).toBe(false)
    expect(wrapper.find('.marka-onizleme').exists()).toBe(true)
    logoSpy.mockRestore()
  })

  it('AI kartinda model alani tam genislik ve footer hiyerarsisi duzenlidir', async () => {
    const aiSpy = vi.spyOn(aiConfigAPI, 'getConfig').mockResolvedValue({
      data: { provider: 'GOOGLE', model: 'gemini-3.5-flash-lite', apiKey: 'AIza****', durum: 'AKTIF' }
    })
    const tokenSpy = vi.spyOn(apiTokenAPI, 'listele').mockResolvedValue({ data: [] })
    const { wrapper } = await gorunumKur('ADMIN', '/hesap-ayarlari?bolum=entegrasyonlar')
    await flushPromises()
    await wrapper.vm.$nextTick()

    const kaynak = readFileSync(join(process.cwd(), 'src/views/HesapAyarlari.vue'), 'utf8')
    expect(kaynak).toContain('class="form-grid ai-form-grid"')
    expect(kaynak).toMatch(/\.ai-form-grid\s*\{[^}]*grid-template-columns:\s*minmax\(0, 1fr\)/)
    expect(kaynak).toMatch(/\.ai-model-alan,\s*\.ai-api-key-alan\s*\{[^}]*grid-column:\s*1 \/ -1/)
    expect(kaynak).toMatch(/\.ai-kaldir-btn\s*\{[^}]*margin-right:\s*auto/)
    expect(kaynak).toContain(':placeholder="aiKeyPlaceholder"')

    const kart = wrapper.find('.ai-ayar-kart')
    expect(kart.exists()).toBe(true)
    const butonlar = kart.findAll('.p-card-footer button')
    // Kaldir (danger outlined) en geride; Test Et ikincil; Kaydet birincil.
    expect(butonlar).toHaveLength(3)
    expect(butonlar[0].classes()).toContain('ai-kaldir-btn')

    // Placeholder saglayiciya gore degisir.
    expect(wrapper.vm.aiKeyPlaceholder).toBe(i18n.global.t('hesapAyarlari.apiKeyPlaceholderGemini'))
    wrapper.vm.aiForm.provider = 'ANTHROPIC'
    await wrapper.vm.$nextTick()
    expect(wrapper.vm.aiKeyPlaceholder).toBe(i18n.global.t('hesapAyarlari.apiKeyPlaceholderAnthropic'))
    wrapper.vm.aiForm.provider = 'OPENAI'
    await wrapper.vm.$nextTick()
    expect(wrapper.vm.aiKeyPlaceholder).toBe(i18n.global.t('hesapAyarlari.apiKeyPlaceholderOpenai'))
    expect(kaynak).toContain('apiKeyPlaceholderGemini')
    expect(kaynak).toContain('apiKeyPlaceholderAnthropic')
    expect(kaynak).toContain('apiKeyPlaceholderOpenai')
    aiSpy.mockRestore()
    tokenSpy.mockRestore()
  })

  it('AI kartinda API Key altinda saglayiciya gore yardim baglantisi dogru hedef ve guvenli rel ile gosterilir', async () => {
    const aiSpy = vi.spyOn(aiConfigAPI, 'getConfig').mockResolvedValue({
      data: { provider: 'OPENAI', model: 'gpt-4o', durum: 'YAPILANDIRILMADI' }
    })
    const tokenSpy = vi.spyOn(apiTokenAPI, 'listele').mockResolvedValue({ data: [] })
    const { wrapper } = await gorunumKur('ADMIN', '/hesap-ayarlari?bolum=entegrasyonlar')
    await flushPromises()
    await wrapper.vm.$nextTick()

    const beklenen = {
      OPENAI: 'https://platform.openai.com/api-keys',
      GOOGLE: 'https://aistudio.google.com/app/apikey',
      ANTHROPIC: 'https://console.anthropic.com/settings/keys'
    }
    for (const [saglayici, url] of Object.entries(beklenen)) {
      wrapper.vm.aiForm.provider = saglayici
      await wrapper.vm.$nextTick()
      const link = wrapper.find('[data-test="ai-api-key-yardim"]')
      expect(link.exists(), saglayici).toBe(true)
      expect(link.element.tagName).toBe('A')
      expect(link.attributes('href')).toBe(url)
      expect(link.attributes('target')).toBe('_blank')
      expect(link.attributes('rel')).toBe('noopener noreferrer')
      expect(link.text()).toContain(i18n.global.t('hesapAyarlari.apiKeyNasilAlinir'))
    }

    wrapper.vm.aiForm.provider = 'BILINMEYEN'
    await wrapper.vm.$nextTick()
    expect(wrapper.find('[data-test="ai-api-key-yardim"]').exists()).toBe(false)

    aiSpy.mockRestore()
    tokenSpy.mockRestore()
  })

  it('basarili baglanti testi kalici kutu gosterir; kaydetme, silme ve yeniden yuklemede sifirlanir', async () => {
    const aiSpy = vi.spyOn(aiConfigAPI, 'getConfig').mockResolvedValue({
      data: { provider: 'OPENAI', model: 'gpt-4o', apiKey: 'sk-****abcd', durum: 'AKTIF' }
    })
    const tokenSpy = vi.spyOn(apiTokenAPI, 'listele').mockResolvedValue({ data: [] })
    const testSpy = vi.spyOn(aiConfigAPI, 'testConnection').mockResolvedValue({
      data: { success: true, message: 'Tüm modeller yanıt verdi' }
    })
    const saveSpy = vi.spyOn(aiConfigAPI, 'saveConfig').mockResolvedValue({
      data: { durum: 'AKTIF', apiKey: 'sk-****abcd' }
    })
    const { wrapper } = await gorunumKur('ADMIN', '/hesap-ayarlari?bolum=entegrasyonlar')
    await flushPromises()
    await wrapper.vm.$nextTick()

    expect(wrapper.find('[data-test="ai-test-sonuc"]').exists()).toBe(false)
    await wrapper.vm.aiBaglantiTestEt()
    await flushPromises()
    await wrapper.vm.$nextTick()

    const kutu = wrapper.find('[data-test="ai-test-sonuc"]')
    expect(kutu.exists()).toBe(true)
    expect(kutu.attributes('role')).toBe('status')
    expect(kutu.classes()).toContain('ai-test-sonuc--basarili')
    expect(kutu.text()).toContain(i18n.global.t('hesapAyarlari.aiTestBasariliBaslik'))
    expect(kutu.text()).toContain('Tüm modeller yanıt verdi')
    expect(kutu.find('.ai-test-sonuc-saat').text()).toMatch(/\d{2}:\d{2}/)

    // Kaydetmeye baslayinca onceki test sonucu temizlenir.
    await wrapper.vm.aiConfigKaydet()
    await flushPromises()
    expect(wrapper.find('[data-test="ai-test-sonuc"]').exists()).toBe(false)

    // Yeniden test + config yeniden yukleme temizler.
    await wrapper.vm.aiBaglantiTestEt()
    await flushPromises()
    expect(wrapper.find('[data-test="ai-test-sonuc"]').exists()).toBe(true)
    await wrapper.vm.aiConfigGetir()
    await flushPromises()
    expect(wrapper.find('[data-test="ai-test-sonuc"]').exists()).toBe(false)

    // Yeniden test + silme temizler.
    await wrapper.vm.aiBaglantiTestEt()
    await flushPromises()
    expect(wrapper.find('[data-test="ai-test-sonuc"]').exists()).toBe(true)
    const delSpy = vi.spyOn(aiConfigAPI, 'deleteConfig').mockResolvedValue({ data: {} })
    await wrapper.vm.aiYapilandirmasiniSil()
    await flushPromises()
    expect(wrapper.find('[data-test="ai-test-sonuc"]').exists()).toBe(false)

    expect(testSpy).toHaveBeenCalled()
    expect(saveSpy).toHaveBeenCalled()
    delSpy.mockRestore()
    testSpy.mockRestore()
    saveSpy.mockRestore()
    aiSpy.mockRestore()
    tokenSpy.mockRestore()
  })

  it('basarisiz baglanti testinde hata kutusu backend mesajini ve saati gosterir', async () => {
    const aiSpy = vi.spyOn(aiConfigAPI, 'getConfig').mockResolvedValue({
      data: { provider: 'OPENAI', model: 'gpt-4o', apiKey: 'sk-****abcd', durum: 'AKTIF' }
    })
    const tokenSpy = vi.spyOn(apiTokenAPI, 'listele').mockResolvedValue({ data: [] })
    const testSpy = vi.spyOn(aiConfigAPI, 'testConnection').mockRejectedValue({
      response: { data: { message: 'API anahtarı reddedildi' } }
    })
    const { wrapper } = await gorunumKur('ADMIN', '/hesap-ayarlari?bolum=entegrasyonlar')
    await flushPromises()
    await wrapper.vm.$nextTick()

    await wrapper.vm.aiBaglantiTestEt()
    await flushPromises()
    await wrapper.vm.$nextTick()

    const kutu = wrapper.find('[data-test="ai-test-sonuc"]')
    expect(kutu.exists()).toBe(true)
    expect(kutu.attributes('role')).toBe('alert')
    expect(kutu.classes()).toContain('ai-test-sonuc--hata')
    expect(kutu.text()).toContain(i18n.global.t('hesapAyarlari.aiTestBasarisizBaslik'))
    expect(kutu.text()).toContain('API anahtarı reddedildi')

    // Basarisiz (success=false) yanit da hata kutusuna yazilir.
    testSpy.mockResolvedValueOnce({ data: { success: false, message: 'Model bulunamadı' } })
    await wrapper.vm.aiBaglantiTestEt()
    await flushPromises()
    await wrapper.vm.$nextTick()
    expect(wrapper.find('[data-test="ai-test-sonuc"]').text()).toContain('Model bulunamadı')
    testSpy.mockRestore()
    aiSpy.mockRestore()
    tokenSpy.mockRestore()
  })

  it('bildirim toggle larinin her biri erisilebilir label ile iliskilendirilmistir', async () => {
    const { wrapper } = await gorunumKur('USER', '/hesap-ayarlari?bolum=bildirimler', { gercekToggle: true })
    await flushPromises()
    await wrapper.vm.$nextTick()

    const inputlar = wrapper.findAll('input').filter((i) => (i.attributes('id') || '').startsWith('bildirim-'))
    expect(inputlar).toHaveLength(10)
    for (const input of inputlar) {
      const id = input.attributes('id')
      expect(wrapper.find(`label[for="${id}"]`).exists()).toBe(true)
    }
    expect(wrapper.findAll('.tercih-satir label')).toHaveLength(10)
  })
})
