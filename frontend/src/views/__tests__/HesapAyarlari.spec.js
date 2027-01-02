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
import { AYAR_BOLUMLERI, AYAR_KAYIT_TIPLERI } from '../../config/ayarlar.js'
import {
  useBildirimTercihleri,
  bildirimTercihleriniSifirla
} from '../../composables/useBildirimTercihleri.js'
import i18n from '../../i18n.js'
import Card from 'primevue/card'
import ToggleSwitch from 'primevue/toggleswitch'
import AppSelect from '../../components/form/AppSelect.vue'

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
    expect(wrapper.findAll('.ozet-kart')).toHaveLength(6)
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

    const degerler = wrapper.findComponent(AppSelect).props('options').map((o) => o.value)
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
    expect(wrapper.find('[data-test="ozet-yazdirma-duzenle"]').exists()).toBe(false)
    expect(wrapper.find('[data-test="ozet-fatura-tasarim"]').exists()).toBe(false)
    expect(wrapper.find('[data-test="ozet-bildirim-duzenle"]').exists()).toBe(true)
    // DRIVER: Profil + Guvenlik + Gorunum + Bildirimler
    expect(wrapper.findAll('.ozet-kart')).toHaveLength(4)
    expect(wrapper.findComponent(AppSelect).props('options').map((o) => o.value))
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

  it('kaldirilan sistem bolumu URL ile acilamaz; guncelleme koprusu Entegrasyonlarda tutulmaz', async () => {
    const sistem = await gorunumKur('ADMIN', '/hesap-ayarlari?bolum=sistem')
    expect(sistem.wrapper.find('.ozet').exists()).toBe(true)
    expect(sistem.wrapper.find('[data-bolum="sistem"]').exists()).toBe(false)

    const entegrasyon = await gorunumKur('ADMIN', '/hesap-ayarlari?bolum=entegrasyonlar')
    const bolum = entegrasyon.wrapper.find('[data-bolum="entegrasyonlar"]')
    expect(bolum.exists()).toBe(true)
    expect(bolum.find('[data-test="guncelleme-karti"]').exists()).toBe(false)
    expect(bolum.find('[data-test="guncelleme-kontrol"]').exists()).toBe(false)
    // Entegrasyonlar'da ayri guncelleme koprusu yok; tek Sistem Merkezi girisi
    // Yonetim baglantilari listesindedir.
    expect(bolum.find('[data-test="guncelleme-sistem-merkezi"]').exists()).toBe(false)
    expect(bolum.find('[data-test="guncelleme-sistem-merkezi-link"]').exists()).toBe(false)
    expect(bolum.find('.sistem-kopru').exists()).toBe(false)
    const yonetimLink = entegrasyon.wrapper.find('.ayarlar-nav [data-test="yonetim-sistem-merkezi"]')
    expect(yonetimLink.exists()).toBe(true)
    expect(yonetimLink.attributes('href')).toBe('/sistem')
  })

  it('admin olmayan marka bolumune (DRIVER) dogrudan gelirse bilgi ve donus gorur', async () => {
    const { wrapper } = await gorunumKur('DRIVER', '/hesap-ayarlari?bolum=marka')
    expect(wrapper.find('[data-test="bolum-erisim-yok"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="marka-hata"]').exists()).toBe(false)
    expect(wrapper.find('.marka-onizleme').exists()).toBe(false)
  })

  it('Genel Bakis kartlari rol kuralina uyar (entegrasyon admin, marka/yazdirma backend rolleri)', async () => {
    const kullanici = await gorunumKur('USER')
    expect(kullanici.wrapper.find('[data-test="ozet-ai-yonet"]').exists()).toBe(false)
    expect(kullanici.wrapper.find('[data-test="ozet-marka-duzenle"]').exists()).toBe(true)
    expect(kullanici.wrapper.find('[data-test="ozet-yazdirma-duzenle"]').exists()).toBe(true)
    expect(kullanici.wrapper.findAll('.ozet-kart')).toHaveLength(6)

    const admin = await gorunumKur('ADMIN')
    expect(admin.wrapper.find('[data-test="ozet-ai-yonet"]').exists()).toBe(true)
    expect(admin.wrapper.find('[data-test="ozet-marka-duzenle"]').exists()).toBe(true)
    expect(admin.wrapper.find('[data-test="ozet-yazdirma-duzenle"]').exists()).toBe(true)
    expect(admin.wrapper.findAll('.ozet-kart')).toHaveLength(7)

    const muhasebe = await gorunumKur('MUHASEBE')
    expect(muhasebe.wrapper.find('[data-test="ozet-ai-yonet"]').exists()).toBe(false)
    expect(muhasebe.wrapper.find('[data-test="ozet-marka-duzenle"]').exists()).toBe(true)
    expect(muhasebe.wrapper.find('[data-test="ozet-yazdirma-duzenle"]').exists()).toBe(true)
    expect(muhasebe.wrapper.findAll('.ozet-kart')).toHaveLength(6)
  })

  it('mobil secici bolum degisimini URL e yazar ve genel bakisa donebilir', async () => {
    const { wrapper, router } = await gorunumKur('USER', '/hesap-ayarlari?bolum=profil')
    const secici = wrapper.findComponent(AppSelect)
    const degerler = secici.props('options').map((o) => o.value)
    expect(degerler).toEqual([
      'genelBakis',
      'profil',
      'guvenlik',
      'gorunum',
      'bildirimler',
      'yazdirma',
      'marka'
    ])

    secici.vm.$emit('update:modelValue', 'yazdirma')
    await flushPromises()
    await wrapper.vm.$nextTick()
    expect(router.currentRoute.value.query.bolum).toBe('yazdirma')
    expect(wrapper.find('.bolum-baslik').text()).toBe(i18n.global.t('hesapAyarlari.yazdirma'))

    secici.vm.$emit('update:modelValue', 'genelBakis')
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

    // ADMIN: Genel Bakis AI durum karti icin yukleme bir kez yapilir;
    // token listesi hala yalniz Entegrasyonlar acilinca cagrilir.
    const admin = await gorunumKur('ADMIN')
    expect(aiSpy).toHaveBeenCalledTimes(1)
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

describe('P0 — masaustu yerlesimi ve kirli veri korumasi', () => {
  const kaynakOku = (yol) => readFileSync(join(process.cwd(), yol), 'utf8')

  it('sol nav kendi icinde kayar; yonetim linkleri masaustunde tek satir olur', () => {
    const kaynak = kaynakOku('src/views/HesapAyarlari.vue')
    const navKurali = kaynak.match(/\.ayarlar-nav\s*\{[^}]*\}/)?.[0] || ''
    expect(navKurali).toMatch(/position:\s*sticky/)
    expect(navKurali).toMatch(/max-height:\s*calc\(100vh - var\(--space-8\)\)/)
    expect(navKurali).toMatch(/overflow-y:\s*auto/)
    expect(navKurali).toMatch(/overscroll-behavior:\s*contain/)
    expect(kaynak).toMatch(/\.ayarlar-nav-baglanti-metin small\s*\{\s*display:\s*none/)
    // Mobil yonetim listesi kopyasi aciklamalariyla yerinde kalir.
    expect(kaynak).toMatch(/class="yonetim-mobil"/)
    expect(kaynak).toMatch(/\.yonetim-mobil\s*\{/)
  })

  it('bolum izgarasi varsayilan tek sutun; yalniz ikili bolumler --ikili sinifi tasir', async () => {
    const kaynak = kaynakOku('src/views/HesapAyarlari.vue')
    expect(kaynak).toMatch(/\.sekme-icerik\s*\{[^}]*grid-template-columns:\s*minmax\(0, 1fr\)/)
    expect(kaynak).toMatch(
      /\.sekme-icerik--ikili\s*\{[^}]*grid-template-columns:\s*repeat\(2,\s*minmax\(0,\s*1fr\)\)/
    )
    // 3 sutuna kacan auto-fit kurali tamamen kalkti.
    expect(kaynak).not.toMatch(/auto-fit,\s*minmax\(min\(100%,\s*420px\)/)
    expect(kaynak).not.toMatch(/@media \(min-width: 1280px\)\s*\{\s*\.sekme-icerik/)
    // 900px ve altinda ikili duzen tek sutuna iner.
    expect(kaynak).toMatch(
      /@media \(max-width: 900px\)\s*\{[\s\S]*?\.sekme-icerik--ikili\s*\{[^}]*grid-template-columns:\s*minmax\(0, 1fr\)/
    )
    // Ayni satirdaki kartlar esit yukseklige esner, footer alta yaslanir.
    const kartKurali = kaynak.match(/\.ayar-kart\s*\{[^}]*\}/)?.[0] || ''
    expect(kartKurali).toMatch(/height:\s*100%/)
    expect(kartKurali).not.toMatch(/align-self:\s*start/)
    expect(kaynak).toMatch(/\.ayar-kart :deep\(\.p-card-content\)\s*\{[^}]*flex:\s*1/)
    expect(kaynak).toMatch(/\.ayar-kart :deep\(\.p-card-footer\)\s*\{[^}]*margin-top:\s*auto/)
    expect(kaynak).toMatch(/\.field\s*\{[^}]*max-width:\s*480px/)

    const { wrapper, router } = await gorunumKur('ADMIN')
    const beklenen = {
      profil: false,
      guvenlik: true,
      gorunum: false,
      bildirimler: false,
      entegrasyonlar: true,
      yazdirma: true,
      marka: false
    }
    for (const [bolum, ikili] of Object.entries(beklenen)) {
      await router.replace(`/hesap-ayarlari?bolum=${bolum}`)
      await flushPromises()
      await wrapper.vm.$nextTick()
      const kok = wrapper.find(`[data-bolum="${bolum}"]`)
      expect(kok.exists()).toBe(true)
      expect(kok.classes().includes('sekme-icerik--ikili')).toBe(ikili)
    }
  })

  it('bolum basligi odak halkasi yalniz baslik icerigini sarar; ust cubuk sag aksiyonu dikeyde ortalanir', () => {
    const kaynak = kaynakOku('src/views/HesapAyarlari.vue')
    const baslikKurali = kaynak.match(/\.bolum-baslik\s*\{[^}]*\}/)?.[0] || ''
    expect(baslikKurali).toMatch(/display:\s*inline-flex/)
    expect(baslikKurali).toMatch(/width:\s*fit-content/)
    expect(baslikKurali).toMatch(/max-width:\s*100%/)
    expect(kaynak).toMatch(/\.bolum-baslik:focus\s*\{[^}]*outline:\s*none/)
    expect(kaynak).toMatch(/\.bolum-baslik:focus-visible\s*\{[^}]*outline:\s*2px solid var\(--accent\)/)
    expect(kaynak).toMatch(/\.bolum-ust\s*\{[^}]*align-items:\s*center/)
    expect(kaynak).toMatch(/\.bolum-ust-sag\s*\{[^}]*justify-content:\s*flex-end/)
  })

  it('tek kartli bolumler okunabilir genislikte kalir; profil formu iki sutundur', () => {
    const kaynak = kaynakOku('src/views/HesapAyarlari.vue')
    expect(kaynak).toMatch(/--ayarlar-tek-maks:\s*1080px;/)
    expect(kaynak).toMatch(/\.sekme-icerik\s*\{[^}]*max-width:\s*var\(--ayarlar-tek-maks\)/)
    expect(kaynak).toMatch(/\.sekme-icerik--ikili\s*\{[^}]*max-width:\s*none/)
    expect(kaynak).toMatch(
      /\.profil-form-grid\s*\{[^}]*grid-template-columns:\s*repeat\(2,\s*minmax\(0,\s*1fr\)\)/
    )
    expect(kaynak).toMatch(/class="form-grid profil-form-grid"/)
  })

  it('guvenlik: 2FA durum rozeti ve tablolar icin sade stil kurallari vardir', () => {
    const kaynak = kaynakOku('src/views/HesapAyarlari.vue')
    expect(kaynak).toContain('data-test="iki-fa-durum"')
    expect(kaynak).toContain('data-test="oturum-bos"')
    expect(kaynak).toContain('class="oturum-tablo"')
    expect(kaynak).not.toContain('striped-rows')
    expect(kaynak).not.toContain('<EmptyState')
    expect(kaynak).toMatch(/\.oturum-tablo(?:\.p-datatable)? :deep\(\.p-datatable-thead > tr > th\)[\s\S]*?background:\s*transparent/)
    expect(kaynak).toMatch(/\.oturum-tablo(?:\.p-datatable)? :deep\(\.p-datatable-thead > tr > th\)[\s\S]*?color:\s*var\(--text-muted\)/)
    expect(kaynak).toMatch(/\.oturum-tablo(?:\.p-datatable)? :deep\(\.p-datatable-tbody > tr > td\)[\s\S]*?border-bottom:\s*1px solid var\(--border\)/)
    expect(kaynak).toMatch(
      /\.sekme-icerik--ikili \.ayarlar-grid > \.ayar-kart:last-child:nth-child\(odd\)\s*\{[^}]*grid-column:\s*1 \/ -1/
    )
  })

  it('guvenlik: 2FA basligi durum rozeti tasir ve oturum tablosu kompakt bos durum gosterir', async () => {
    const { wrapper } = await gorunumKur('ADMIN', '/hesap-ayarlari?bolum=guvenlik', {
      stubs: {
        DataTable: {
          props: ['value'],
          template: '<div class="p-datatable"><slot v-if="!value || !value.length" name="empty" /><slot /></div>'
        },
        Column: { template: '<div />' }
      }
    })
    await flushPromises()
    await wrapper.vm.$nextTick()
    await vi.waitFor(() => {
      expect(wrapper.find('[data-test="passkey-kart"]').exists()).toBe(true)
      expect(wrapper.find('[data-test="oturum-bos"]').exists()).toBe(true)
    })

    const rozet = wrapper.find('[data-test="iki-fa-durum"]')
    expect(rozet.exists()).toBe(true)
    expect(rozet.text()).toBe(i18n.global.t('hesapAyarlari.durumKapali'))
    expect(rozet.attributes('data-severity')).toBe('warn')

    wrapper.vm.twoFactorDurum = 'ACIK'
    await wrapper.vm.$nextTick()
    expect(wrapper.find('[data-test="iki-fa-durum"]').text()).toBe(
      i18n.global.t('hesapAyarlari.durumAcik')
    )
    expect(wrapper.find('[data-test="iki-fa-durum"]').attributes('data-severity')).toBe('success')

    const oturumBos = wrapper.find('[data-test="oturum-bos"]')
    expect(oturumBos.text()).toContain(i18n.global.t('hesapAyarlari.aktifOturumYok'))
    expect(oturumBos.find('i').exists()).toBe(true)
    expect(wrapper.find('.empty-state').exists()).toBe(false)
  })

  it('profil kartinda genis alanlar tam satir; sifre degistirme ince serit karttir', async () => {
    const { wrapper } = await gorunumKur('USER', '/hesap-ayarlari?bolum=profil')
    await flushPromises()
    await wrapper.vm.$nextTick()

    expect(wrapper.findAll('.field--tam')).toHaveLength(2)
    expect(wrapper.find('.sifre-serit').exists()).toBe(true)
    expect(wrapper.find('.sifre-serit h3').text()).toBe(i18n.global.t('hesapAyarlari.sifreDegistir'))
    expect(wrapper.find('.sifre-serit button').text()).toContain(i18n.global.t('hesapAyarlari.sifreDegistirBtn'))
    // Eski yarim kalan sifre karti (p-card) kaldirildi.
    expect(wrapper.find('.ayar-kart .pi-lock').exists()).toBe(false)
  })

  it('Marka bolumu iki sutunlu duzen ve aksiyonlari kart icinde sunar', async () => {
    const { wrapper } = await gorunumKur('ADMIN', '/hesap-ayarlari?bolum=marka', { sirketId: 1 })
    await flushPromises()
    await wrapper.vm.$nextTick()

    expect(wrapper.find('.marka-duzen').exists()).toBe(true)
    expect(wrapper.find('.marka-bilgi').exists()).toBe(true)
    expect(wrapper.find('[data-test="marka-sirketler-baglanti"]').exists()).toBe(true)
    // Bilgi sutunu eylemleri de tasir; ayri footer bosluk uretmez.
    expect(wrapper.find('.marka-bilgi .marka-eylemler').exists()).toBe(true)
    expect(wrapper.find('.marka-kart .p-card-footer').exists()).toBe(false)
  })

  it('bildirim listesi masaustunde iki sutuna acilir (kaynak kurali)', () => {
    const tercih = kaynakOku('src/components/BildirimTercihListesi.vue')
    expect(tercih).toMatch(
      /@media \(min-width: 1200px\)\s*\{\s*\.tercih-liste--ayarlar\s*\{[^}]*display:\s*grid[^}]*grid-template-columns:\s*repeat\(2,/
    )
  })

  it('kirli veri: bolum ici gecis uyari cikarmaz; nav ve ust cubuk isaret gosterir', async () => {
    const { wrapper, router } = await gorunumKur('ADMIN', '/hesap-ayarlari?bolum=profil')
    await flushPromises()
    await wrapper.vm.$nextTick()
    const onay = vi.spyOn(window, 'confirm').mockReturnValue(true)

    expect(wrapper.find('.ayarlar-nav-kirli').exists()).toBe(false)
    expect(wrapper.find('.bolum-ust-durum').exists()).toBe(false)

    wrapper.vm.profilForm.displayName = 'Kaydedilmedi'
    await wrapper.vm.$nextTick()
    expect(wrapper.vm.kirliMi).toBe(true)
    expect(wrapper.find('.ayarlar-nav-kirli').exists()).toBe(true)

    const profilOgesi = wrapper.findAll('.ayarlar-nav-oge')[0]
    expect(profilOgesi.find('.ayarlar-nav-kirli').exists()).toBe(true)
    expect(profilOgesi.text()).toContain(i18n.global.t('hesapAyarlari.kaydedilmemisDegisiklik'))
    expect(wrapper.find('.bolum-ust-durum').text()).toBe(i18n.global.t('hesapAyarlari.kaydedilmemisDegisiklik'))

    await router.replace('/hesap-ayarlari?bolum=guvenlik')
    await flushPromises()
    await wrapper.vm.$nextTick()
    expect(onay).not.toHaveBeenCalled()
    expect(router.currentRoute.value.query.bolum).toBe('guvenlik')
    expect(wrapper.vm.profilForm.displayName).toBe('Kaydedilmedi')
    expect(wrapper.find('.bolum-ust-durum').exists()).toBe(false)
    expect(wrapper.findAll('.ayarlar-nav-oge')[0].find('.ayarlar-nav-kirli').exists()).toBe(true)

    // Bildirimler tercihi degisince kendi nav ogesi de isaretlenir.
    useBildirimTercihleri().tercihAyarla('STOK', false)
    await wrapper.vm.$nextTick()
    expect(wrapper.findAll('.ayarlar-nav-oge')[3].find('.ayarlar-nav-kirli').exists()).toBe(true)

    onay.mockRestore()
    wrapper.unmount()
  })

  it('kirli veri: sayfadan cikista onay istenir, beforeunload yalniz kirliyken engeller', async () => {
    const { wrapper, router } = await gorunumKur('ADMIN', '/hesap-ayarlari?bolum=profil')
    await flushPromises()
    await wrapper.vm.$nextTick()
    const onay = vi.spyOn(window, 'confirm').mockReturnValue(false)

    // Temizken ne onay ne beforeunload devreye girer.
    expect(wrapper.vm.sayfadanAyrilmaOnayi()).toBe(true)
    expect(onay).not.toHaveBeenCalled()
    const temizOlay = { preventDefault: vi.fn(), returnValue: undefined }
    wrapper.vm.beforeUnloadUyari(temizOlay)
    expect(temizOlay.preventDefault).not.toHaveBeenCalled()

    wrapper.vm.profilForm.displayName = 'Kirli Ad'
    await wrapper.vm.$nextTick()
    const kirliOlay = { preventDefault: vi.fn(), returnValue: '' }
    wrapper.vm.beforeUnloadUyari(kirliOlay)
    expect(kirliOlay.preventDefault).toHaveBeenCalledTimes(1)
    expect(kirliOlay.returnValue).toBe('')

    // Onay reddedilince sayfadan cikilmaz.
    await router.push('/kullanicilar')
    await flushPromises()
    expect(onay).toHaveBeenCalledTimes(1)
    expect(router.currentRoute.value.path).toBe('/hesap-ayarlari')

    // Onay kabul edilince cikis tamamlanir.
    onay.mockReturnValue(true)
    await router.push('/kullanicilar')
    await flushPromises()
    expect(onay).toHaveBeenCalledTimes(2)
    expect(router.currentRoute.value.path).toBe('/kullanicilar')

    onay.mockRestore()
    wrapper.unmount()
  })

  it('bildirim tercihi kirliyken de sayfadan cikis ve nav isareti korunur', async () => {
    const { wrapper, router } = await gorunumKur('USER', '/hesap-ayarlari?bolum=bildirimler')
    await flushPromises()
    await wrapper.vm.$nextTick()
    const onay = vi.spyOn(window, 'confirm').mockReturnValue(false)

    useBildirimTercihleri().tercihAyarla('STOK', false)
    await wrapper.vm.$nextTick()
    expect(wrapper.vm.kirliMi).toBe(true)
    expect(wrapper.findAll('.ayarlar-nav-oge')[3].find('.ayarlar-nav-kirli').exists()).toBe(true)
    expect(wrapper.find('.bolum-ust-durum').exists()).toBe(true)

    await router.push('/kullanicilar')
    await flushPromises()
    expect(onay).toHaveBeenCalledTimes(1)
    expect(router.currentRoute.value.path).toBe('/hesap-ayarlari')

    onay.mockRestore()
    wrapper.unmount()
  })
})

describe('P1 — kaydetme modeli, Genel Bakis dengesi ve cila', () => {
  const dosyaOku = (yol) => readFileSync(join(process.cwd(), yol), 'utf8')
  const butonBlogu = (kaynak, iz) => {
    const idx = kaynak.indexOf(iz)
    if (idx < 0) return ''
    const bas = kaynak.lastIndexOf('<Button', idx)
    const son = kaynak.indexOf('/>', idx)
    return bas >= 0 && son > bas ? kaynak.slice(bas, son + 2) : ''
  }

  it('kaydetme modeli tek kaynakta tanimlanir ve her bölüm tur/not tasir', () => {
    expect(AYAR_BOLUMLERI.map((b) => [b.key, b.kayit])).toEqual([
      ['profil', 'toplu'],
      ['guvenlik', 'aninda'],
      ['gorunum', 'aninda'],
      ['bildirimler', 'toplu'],
      ['entegrasyonlar', 'kartIci'],
      ['yazdirma', 'otomatik'],
      ['marka', 'aninda']
    ])
    for (const bolum of AYAR_BOLUMLERI) {
      expect(AYAR_KAYIT_TIPLERI).toContain(bolum.kayit)
      if (bolum.kayit === 'toplu') expect(bolum.ustNotKey).toBeUndefined()
      else expect(bolum.ustNotKey).toBeTruthy()
    }
  })

  it('ust cubuk bölüme ozel durum notu gosterir; muğlak "Bolum ici islemler" kalkti', async () => {
    const { wrapper, router } = await gorunumKur('ADMIN')
    const notlar = {
      guvenlik: 'hesapAyarlari.bolumNotlari.guvenlikNotu',
      gorunum: 'hesapAyarlari.anindaUygulanir',
      entegrasyonlar: 'hesapAyarlari.bolumNotlari.entegrasyonlarNotu',
      yazdirma: 'hesapAyarlari.bolumNotlari.yazdirmaNotu',
      marka: 'hesapAyarlari.bolumNotlari.markaNotu'
    }
    for (const [bolum, i18nAnahtari] of Object.entries(notlar)) {
      await router.replace(`/hesap-ayarlari?bolum=${bolum}`)
      await flushPromises()
      await wrapper.vm.$nextTick()
      const not = wrapper.find('.bolum-ust-not')
      expect(not.exists(), bolum).toBe(true)
      expect(not.text(), bolum).toBe(i18n.global.t(i18nAnahtari))
      expect(wrapper.find('[data-test="bolum-kaydet"]').exists(), bolum).toBe(false)
    }
    for (const bolum of ['profil', 'bildirimler']) {
      await router.replace(`/hesap-ayarlari?bolum=${bolum}`)
      await flushPromises()
      await wrapper.vm.$nextTick()
      expect(wrapper.find('.bolum-ust-not').exists(), bolum).toBe(false)
      expect(wrapper.find('[data-test="bolum-kaydet"]').exists(), bolum).toBe(true)
    }
    expect(i18n.global.te('hesapAyarlari.bolumIciIslemler')).toBe(false)
  })

  it('profil kaydindan sonra kalici "Kaydedildi" durumu gorunur, yeniden kirli olunca kaybolur', async () => {
    const spy = vi.spyOn(kullaniciAPI, 'beniGuncelle').mockResolvedValue({ data: {} })
    const { wrapper } = await gorunumKur('USER', '/hesap-ayarlari?bolum=profil')
    await flushPromises()
    await wrapper.vm.$nextTick()
    expect(wrapper.find('.bolum-ust-durum--basarili').exists()).toBe(false)

    wrapper.vm.profilForm.displayName = 'Yeni Ad'
    await wrapper.vm.$nextTick()
    expect(wrapper.find('.bolum-ust-durum--basarili').exists()).toBe(false)
    expect(wrapper.find('.bolum-ust-durum').text()).toBe(
      i18n.global.t('hesapAyarlari.kaydedilmemisDegisiklik')
    )

    await wrapper.find('[data-test="bolum-kaydet"]').trigger('click')
    await flushPromises()
    await wrapper.vm.$nextTick()
    const basarili = wrapper.find('.bolum-ust-durum--basarili')
    expect(basarili.exists()).toBe(true)
    expect(basarili.text()).toBe(i18n.global.t('hesapAyarlari.kaydedildiDurumu'))
    expect(wrapper.findAll('.bolum-ust-durum')).toHaveLength(1)

    wrapper.vm.profilForm.displayName = 'Tekrar Degisti'
    await wrapper.vm.$nextTick()
    expect(wrapper.find('.bolum-ust-durum--basarili').exists()).toBe(false)
    expect(wrapper.find('.bolum-ust-durum').text()).toBe(
      i18n.global.t('hesapAyarlari.kaydedilmemisDegisiklik')
    )
    spy.mockRestore()
    wrapper.unmount()
  })

  it('bildirim kaydindan sonra kalici "Kaydedildi" durumu gorunur', async () => {
    const spy = vi.spyOn(kullaniciAPI, 'bildirimTercihleriGuncelle').mockResolvedValue({ data: {} })
    const { wrapper } = await gorunumKur('USER', '/hesap-ayarlari?bolum=bildirimler')
    await flushPromises()
    await wrapper.vm.$nextTick()

    useBildirimTercihleri().tercihAyarla('STOK', false)
    await wrapper.vm.$nextTick()
    await wrapper.find('[data-test="bolum-kaydet"]').trigger('click')
    await flushPromises()
    await wrapper.vm.$nextTick()
    const basarili = wrapper.find('.bolum-ust-durum--basarili')
    expect(basarili.exists()).toBe(true)
    expect(basarili.text()).toBe(i18n.global.t('hesapAyarlari.kaydedildiDurumu'))
    spy.mockRestore()
    wrapper.unmount()
  })

  it('Kaydet butonu temizken ikincil/outlined, kirliyken birincil olur', async () => {
    const { wrapper } = await gorunumKur('USER', '/hesap-ayarlari?bolum=profil')
    const kaydet = () => wrapper.findComponent('[data-test="bolum-kaydet"]')
    expect(kaydet().props('disabled')).toBe(true)
    expect(kaydet().props('outlined')).toBe(true)
    expect(kaydet().props('severity')).toBe('secondary')

    wrapper.vm.profilForm.displayName = 'Yeni Ad'
    await wrapper.vm.$nextTick()
    expect(kaydet().props('disabled')).toBe(false)
    expect(kaydet().props('outlined')).toBe(false)
    expect(kaydet().props('severity')).toBeUndefined()
  })

  it('oturum sayaci cakismasi: ayarlar ust cubugu icin app.css rezerv kurali vardir', () => {
    const appCss = dosyaOku('src/assets/app.css')
    expect(appCss).toMatch(
      /\.app-container:has\(> \.oturum-sayaci-sabit:not\(\.kritik\)\) \.hesap-ayarlari \.bolum-ust-sag\s*\{\s*padding-right:\s*112px !important;/
    )
    expect(appCss).toMatch(
      /\.app-container:has\(> \.oturum-sayaci-sabit\.kritik\) \.hesap-ayarlari \.bolum-ust-sag\s*\{\s*padding-right:\s*184px !important;/
    )
  })

  it('AI API anahtari ve goz butonu ayni satirda flex kalir (p-inputgroup kaldirildi)', async () => {
    const aiSpy = vi.spyOn(aiConfigAPI, 'getConfig').mockResolvedValue({
      data: { provider: 'GOOGLE', model: 'gemini-3.5-flash-lite', apiKey: 'AIza****', durum: 'AKTIF' }
    })
    const tokenSpy = vi.spyOn(apiTokenAPI, 'listele').mockResolvedValue({ data: [] })
    const { wrapper } = await gorunumKur('ADMIN', '/hesap-ayarlari?bolum=entegrasyonlar')
    await flushPromises()
    await wrapper.vm.$nextTick()

    const satir = wrapper.find('.ai-key-satir')
    expect(satir.exists()).toBe(true)
    expect(satir.find('.ai-key-input').exists()).toBe(true)
    expect(satir.findAll('button')).toHaveLength(1)
    expect(wrapper.find('.p-inputgroup').exists()).toBe(false)

    const kaynak = dosyaOku('src/views/HesapAyarlari.vue')
    expect(kaynak).toContain('class="ai-key-satir"')
    expect(kaynak).not.toContain('p-inputgroup')
    expect(kaynak).toMatch(/\.ai-key-satir\s*\{[^}]*display:\s*flex/)
    expect(kaynak).toMatch(/\.ai-key-satir :deep\(\.ai-key-input\)\s*\{[^}]*min-width:\s*0/)
    aiSpy.mockRestore()
    tokenSpy.mockRestore()
  })

  it('Fis segmentleri global ray gorunumuyle uyumlu: yalniz dolgu ve min genislik, ayirici yok', () => {
    const fis = dosyaOku('src/components/FisYazdirmaAyarlari.vue')
    expect(fis).toMatch(
      /\.fis-ayar-satir :deep\(\.app-segment \.p-togglebutton\)\s*\{[^}]*padding:\s*var\(--space-2\) var\(--space-5\)/
    )
    expect(fis).toContain('min-width: calc(var(--dokunma-hedef) * 2)')
    // Yerel ayirici yamasi kaldirildi; secili hap zaten ray icinde ayrilir.
    expect(fis).not.toMatch(/border-left/)
    expect(fis).not.toMatch(/p-togglebutton:first-child/)
    expect(dosyaOku('src/components/AppSegment.vue')).not.toContain('fis-ayar-satir')
  })

  it('tek birincil CTA: Guvenlik 2FA, Passkey/IP ve Profil sifre butonlari ikincil', () => {
    const hesap = dosyaOku('src/views/HesapAyarlari.vue')
    const kurBlogu = butonBlogu(hesap, ":label=\"t('hesapAyarlari.ikiFaKur')\"")
    expect(kurBlogu).not.toContain('outlined')
    expect(kurBlogu).not.toContain('secondary')
    const sifreBlogu = butonBlogu(hesap, ":label=\"t('hesapAyarlari.sifreDegistirBtn')\"")
    expect(sifreBlogu).toContain('outlined')
    expect(sifreBlogu).toContain('severity="secondary"')
    const passkey = butonBlogu(dosyaOku('src/components/PasskeyYonetimi.vue'), 'data-test="passkey-ekle"')
    expect(passkey).toContain('outlined')
    expect(passkey).toContain('severity="secondary"')
    const ip = butonBlogu(dosyaOku('src/components/anomali/IpWhitelistAyarlari.vue'), 'data-test="ip-yeni"')
    expect(ip).toContain('outlined')
    expect(ip).toContain('severity="secondary"')
  })

  it('Genel Bakis aksiyonlari tek tip ikincil (outlined + secondary) sunulur', () => {
    const hesap = dosyaOku('src/views/HesapAyarlari.vue')
    for (const dt of [
      'ozet-profil-duzenle',
      'ozet-sifre-degistir',
      'ozet-guvenlik-ayarlari',
      'ozet-passkey',
      'ozet-gorunum-duzenle',
      'ozet-bildirim-duzenle',
      'ozet-fatura-tasarim',
      'ozet-yazdirma-duzenle',
      'ozet-ai-yonet',
      'ozet-marka-duzenle'
    ]) {
      const blok = butonBlogu(hesap, `data-test="${dt}"`)
      expect(blok, dt).toContain('outlined')
      expect(blok, dt).toContain('severity="secondary"')
    }
  })

  it('baslik olcegi ve metin tekrari: ozet h2 17px, tekrarli kart aciklamalari kaldirildi', async () => {
    const kaynak = dosyaOku('src/views/HesapAyarlari.vue')
    expect(kaynak).toMatch(/\.ozet-baslik\s*\{[^}]*font-size:\s*var\(--font-xl\)/)
    expect(kaynak).not.toContain('profilAciklama')
    expect(kaynak).not.toContain('gorunumAciklama')
    expect(kaynak).toContain("t('hesapAyarlari.gorunumKartBaslik')")
    expect(i18n.global.te('hesapAyarlari.profilAciklama')).toBe(false)
    expect(i18n.global.te('hesapAyarlari.gorunumAciklama')).toBe(false)

    const { wrapper, router } = await gorunumKur('USER', '/hesap-ayarlari?bolum=profil')
    await flushPromises()
    await wrapper.vm.$nextTick()
    expect(wrapper.find('.kart-aciklama').exists()).toBe(false)

    await router.replace('/hesap-ayarlari?bolum=gorunum')
    await flushPromises()
    await wrapper.vm.$nextTick()
    expect(wrapper.find('.kart-aciklama').exists()).toBe(false)
    expect(wrapper.find('.p-card-title').text()).toBe(i18n.global.t('hesapAyarlari.gorunumKartBaslik'))
    expect(wrapper.find('.p-card-title').text()).not.toBe(i18n.global.t('hesapAyarlari.gorunum'))
    // Bolum aciklamasi metni korunur.
    expect(wrapper.find('.bolum-aciklama').text()).toBe(
      i18n.global.t('hesapAyarlari.bolumAcinlamalari.gorunumMetni')
    )
  })

  it('Genel Bakis: Profil tam genislik serit, kalan kartlar her genislikte 2 sutun, AI durumu on yuklenir', async () => {
    const aiSpy = vi.spyOn(aiConfigAPI, 'getConfig').mockResolvedValue({
      data: { provider: 'OPENAI', model: 'gpt-4o', durum: 'AKTIF' }
    })
    const { wrapper } = await gorunumKur('ADMIN')
    await flushPromises()
    await wrapper.vm.$nextTick()

    const kartlar = wrapper.findAll('.ozet-kart')
    expect(kartlar).toHaveLength(7)
    expect(kartlar[0].classes()).toContain('ozet-kart--profil')
    const aiDurum = wrapper.find('[data-test="ozet-ai-durum"]')
    expect(aiDurum.exists()).toBe(true)
    expect(aiDurum.text()).toBe(i18n.global.t('hesapAyarlari.aiBagli'))
    expect(wrapper.text()).not.toContain(i18n.global.t('hesapAyarlari.durumIcinBolumuAcin'))

    const kaynak = dosyaOku('src/views/HesapAyarlari.vue')
    expect(kaynak).toMatch(
      /\.ozet-grid\s*\{[^}]*grid-template-columns:\s*repeat\(2,\s*minmax\(0,\s*1fr\)\)/
    )
    expect(kaynak).not.toMatch(/\.ozet-grid\s*\{[^}]*repeat\(4,/)
    expect(kaynak).not.toMatch(/@media \(min-width: 1500px\)/)
    expect(kaynak).toMatch(/\.ozet-kart--profil\s*\{[^}]*grid-column:\s*1 \/ -1/)
    expect(kaynak).not.toMatch(/\.ozet-kart:last-child:nth-child\(odd\)/)
    aiSpy.mockRestore()
  })

  it('1024-1199 araligi secici duzenine duser; sol nav 1200px ve uzerinde acilir', () => {
    const kaynak = dosyaOku('src/views/HesapAyarlari.vue')
    expect(kaynak).toMatch(/@media \(max-width: 1199px\)/)
    expect(kaynak).toMatch(/@media \(min-width: 1200px\)/)
    expect(kaynak).not.toMatch(/@media \(max-width: 1023px\)/)
    expect(kaynak).not.toMatch(/@media \(min-width: 1024px\)/)
    const bas = kaynak.indexOf('@media (max-width: 1199px)')
    const son = kaynak.indexOf('@media (max-width: 900px)')
    const blok = kaynak.slice(bas, son)
    expect(blok).toMatch(/\.ayarlar-nav\s*\{\s*display:\s*none;/)
    expect(blok).toMatch(/\.bolum-secici\s*\{[^}]*display:\s*flex/)
    expect(blok).toMatch(/\.yonetim-mobil\s*\{[^}]*display:\s*flex/)
  })
})

describe('Genel Bakis zenginlestirilmis kartlar', () => {
  const dosyaOku = (yol) => readFileSync(join(process.cwd(), yol), 'utf8')

  it('sayfa genis ekranda mevcut alani kullanir ve ortalanir', () => {
    const kaynak = dosyaOku('src/views/HesapAyarlari.vue')
    expect(kaynak).toMatch(/--ayarlar-maks:\s*1600px;/)
    expect(kaynak).toMatch(/\.hesap-ayarlari\s*\{[^}]*max-width:\s*var\(--ayarlar-maks\);/)
    expect(kaynak).toMatch(/\.hesap-ayarlari\s*\{[^}]*margin-inline:\s*auto;/)
  })

  it('Profil kartinda e-posta, sirket ve hesap olusturma tarihi meta alani bulunur', async () => {
    const { wrapper, auth } = await gorunumKur('USER')
    expect(wrapper.find('.ozet-meta').exists()).toBe(true)
    expect(wrapper.find('[data-test="ozet-profil-duzenle"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="ozet-profil-eposta"]').text()).toBe('—')
    expect(wrapper.find('[data-test="ozet-profil-sirket"]').text()).toBe('RasPel')
    expect(wrapper.find('[data-test="ozet-profil-tarih"]').text()).toBe('—')

    auth.kullanici = {
      ...auth.kullanici,
      email: 'ada@raspel.com',
      olusturmaTarihi: '2024-01-15T10:00:00'
    }
    await wrapper.vm.$nextTick()
    expect(wrapper.find('[data-test="ozet-profil-eposta"]').text()).toBe('ada@raspel.com')
    expect(wrapper.find('[data-test="ozet-profil-tarih"]').text()).not.toBe('—')
  })

  it('Bildirimler karti tercih sayacini ve masaustu bildirim durumunu gosterir; buton bolumu acar', async () => {
    const tercihSpy = vi.spyOn(kullaniciAPI, 'bildirimTercihleriGetir').mockResolvedValue({
      data: ['STOK', 'FATURA']
    })
    const { wrapper, router } = await gorunumKur('USER')
    await flushPromises()
    await wrapper.vm.$nextTick()

    expect(tercihSpy).toHaveBeenCalled()
    expect(wrapper.vm.bildirimAcikSayisi).toBe(2)
    expect(wrapper.find('[data-test="ozet-bildirim-sayac"]').text()).toBe(
      i18n.global.t('hesapAyarlari.bildirimSayisi', { acik: 2, toplam: 10 })
    )
    const masaustu = wrapper.find('[data-test="ozet-masaustu-durum"]')
    expect(masaustu.text()).toBe(
      wrapper.vm.masaustuIzinli
        ? i18n.global.t('hesapAyarlari.durumAcik')
        : i18n.global.t('hesapAyarlari.durumKapali')
    )

    await wrapper.find('[data-test="ozet-bildirim-duzenle"]').trigger('click')
    await flushPromises()
    await wrapper.vm.$nextTick()
    expect(router.currentRoute.value.query.bolum).toBe('bildirimler')
    tercihSpy.mockRestore()
  })

  it('DRIVER icin Bildirimler karti vardir; Yazdirma karti tamamen gizlidir', async () => {
    const { wrapper } = await gorunumKur('DRIVER')
    expect(wrapper.find('[data-test="ozet-bildirim-duzenle"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="ozet-yazdirma-duzenle"]').exists()).toBe(false)
    expect(wrapper.find('[data-test="ozet-fatura-tasarim"]').exists()).toBe(false)
    expect(wrapper.find('[data-test="ozet-fis-ozet"]').exists()).toBe(false)
  })

  it('Yazdirma karti fis ozetini localStorage degerlerinden gosterir; butonlar bolumu/modalı acar', async () => {
    localStorage.setItem('raspel_fis_genislik', '58')
    localStorage.setItem('raspel_fis_fiyatli', 'false')
    const { wrapper, router } = await gorunumKur('USER')
    await flushPromises()
    await wrapper.vm.$nextTick()

    expect(wrapper.find('[data-test="ozet-fis-ozet"]').text()).toBe(
      i18n.global.t('hesapAyarlari.fisOzeti', {
        genislik: '58',
        fiyat: i18n.global.t('hesapAyarlari.fiyatsiz')
      })
    )

    // Fatura tasarim butonu mevcut modalı acar.
    await wrapper.find('[data-test="ozet-fatura-tasarim"]').trigger('click')
    expect(wrapper.vm.faturaTasarimModalAcik).toBe(true)
    wrapper.vm.faturaTasarimModalAcik = false
    await wrapper.vm.$nextTick()

    await wrapper.find('[data-test="ozet-yazdirma-duzenle"]').trigger('click')
    await flushPromises()
    await wrapper.vm.$nextTick()
    expect(router.currentRoute.value.query.bolum).toBe('yazdirma')

    localStorage.removeItem('raspel_fis_genislik')
    localStorage.removeItem('raspel_fis_fiyatli')
  })

  it('Entegrasyonlar karti AI bagliyken saglayici ve model bilgisini gosterir', async () => {
    const aiAktif = vi.spyOn(aiConfigAPI, 'getConfig').mockResolvedValue({
      data: { provider: 'OPENAI', model: 'gpt-4o', durum: 'AKTIF' }
    })
    const admin = await gorunumKur('ADMIN')
    await flushPromises()
    await admin.wrapper.vm.$nextTick()
    expect(admin.wrapper.find('[data-test="ozet-ai-saglayici"]').text()).toBe('OpenAI (ChatGPT)')
    expect(admin.wrapper.find('[data-test="ozet-ai-model"]').text()).toBe(
      i18n.global.t('hesapAyarlari.modelGpt4o')
    )
    expect(admin.wrapper.find('[data-test="ozet-ai-yonet"]').exists()).toBe(true)
    aiAktif.mockRestore()

    const aiYok = vi.spyOn(aiConfigAPI, 'getConfig').mockResolvedValue({
      data: { provider: 'OPENAI', model: 'gpt-4o', durum: 'YAPILANDIRILMADI' }
    })
    const admin2 = await gorunumKur('ADMIN')
    await flushPromises()
    await admin2.wrapper.vm.$nextTick()
    expect(admin2.wrapper.find('[data-test="ozet-ai-durum"]').exists()).toBe(true)
    expect(admin2.wrapper.find('[data-test="ozet-ai-saglayici"]').exists()).toBe(false)
    expect(admin2.wrapper.find('[data-test="ozet-ai-model"]').exists()).toBe(false)
    aiYok.mockRestore()
  })

  it('Marka karti sirket adini ve mevcut logo kontrollerini korur', async () => {
    const { wrapper } = await gorunumKur('USER')
    expect(wrapper.find('[data-test="ozet-marka-sirket"]').text()).toBe('RasPel')
    expect(wrapper.find('[data-test="ozet-marka-duzenle"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="ozet-logo-durum"]').exists() || wrapper.find('.ozet-durum .skeleton-item').exists()).toBe(true)
  })

  it('Yeni Genel Bakis anahtarlari tr ve en core modullerinde tanimli', () => {
    const tr = JSON.parse(dosyaOku('src/locales/tr/core.json')).hesapAyarlari
    const en = JSON.parse(dosyaOku('src/locales/en/core.json')).hesapAyarlari
    for (const anahtar of [
      'eposta',
      'sirket',
      'hesapOlusturma',
      'bildirimSayisi',
      'bildirimTurleri',
      'bildirimleriDuzenle',
      'faturaSablonu',
      'fisOzeti',
      'faturaSablonuTasarla',
      'yazdirmaAyarlari'
    ]) {
      expect(tr[anahtar], `tr.${anahtar}`).toBeTruthy()
      expect(en[anahtar], `en.${anahtar}`).toBeTruthy()
    }
  })
})

describe('P2 — tembel yukleme, tipografi, baslik ve temizlik', () => {
  const dosyaOku = (yol) => readFileSync(join(process.cwd(), yol), 'utf8')

  it('buton hedefi masaustunde 36px, dokunmatikte 44px token korunur', () => {
    const kaynak = dosyaOku('src/views/HesapAyarlari.vue')
    expect(kaynak).toMatch(
      /--ayarlar-hedef-masaustu:\s*calc\(var\(--dokunma-hedef\) - var\(--space-3\)\)/
    )
    expect(kaynak).toMatch(
      /\.hesap-ayarlari :deep\(\.p-button\),[\s\S]*?min-height:\s*var\(--ayarlar-hedef-masaustu\)/
    )
    expect(kaynak).toMatch(
      /@media \(pointer: coarse\)\s*\{[\s\S]*?min-height:\s*var\(--dokunma-hedef\)/
    )
    // Genel Bakis aksiyonlarinda masaustunu 44px'e kilitleyen eski kural kalmadi.
    expect(kaynak).not.toMatch(/\.ozet-aksiyonlar :deep\(\.p-button\)/)
    // IP listesi bileseni de masaustunde kompakt, dokunmatikte 44px hedef kullanir.
    const ip = dosyaOku('src/components/anomali/IpWhitelistAyarlari.vue')
    expect(ip).toMatch(/min-height:\s*calc\(var\(--dokunma-hedef\) - var\(--space-3\)\)/)
    expect(ip).toMatch(
      /@media \(pointer: coarse\)\s*\{[\s\S]*?min-height:\s*var\(--dokunma-hedef\)/
    )
  })

  it('form tipografisi 14px tabanli: etiket/giris --font-lg, aciklamalar --font-md', () => {
    const kaynak = dosyaOku('src/views/HesapAyarlari.vue')
    const fis = dosyaOku('src/components/FisYazdirmaAyarlari.vue')
    expect(kaynak).toMatch(/\.field label\s*\{[^}]*font-size:\s*var\(--font-lg\)/)
    expect(kaynak).toMatch(
      /\.hesap-ayarlari :deep\(\.p-inputtext\)\s*\{[^}]*font-size:\s*var\(--font-lg\)/
    )
    expect(kaynak).toMatch(
      /\.hesap-ayarlari :deep\(\.p-select-label\),[\s\S]*?font-size:\s*var\(--font-lg\)/
    )
    expect(kaynak).toMatch(/\.field-ipucu\s*\{[^}]*font-size:\s*var\(--font-md\)/)
    expect(kaynak).toMatch(/\.ai-api-key-yardim\s*\{[^}]*font-size:\s*var\(--font-md\)/)
    expect(kaynak).toMatch(/\.ai-api-key-alan small,\s*\n?\.hesap-ayarlari small\.p-error\s*\{[^}]*font-size:\s*var\(--font-md\)/)
    expect(kaynak).not.toMatch(/\.field label\s*\{[^}]*font-size:\s*var\(--font-sm\)/)
    expect(fis).toMatch(/\.fis-ayar-satir label\s*\{[^}]*font-size:\s*var\(--font-lg\)/)
  })

  it('agir alt bilesenler defineAsyncComponent ile tembel yuklenir ve bolum acilinca gorunur', async () => {
    const kaynak = dosyaOku('src/views/HesapAyarlari.vue')
    expect(kaynak).not.toMatch(/^import FisYazdirmaAyarlari from/m)
    expect(kaynak).not.toMatch(/^import PasskeyYonetimi from/m)
    expect(kaynak).not.toMatch(/^import IpWhitelistAyarlari from/m)
    expect(kaynak).toContain(
      "asyncAyarBileseni(() => import('../components/FisYazdirmaAyarlari.vue'))"
    )
    expect(kaynak).toContain(
      "asyncAyarBileseni(() => import('../components/PasskeyYonetimi.vue'))"
    )
    expect(kaynak).toContain(
      "asyncAyarBileseni(() => import('../components/anomali/IpWhitelistAyarlari.vue'))"
    )
    expect(kaynak).toMatch(/loadingComponent:\s*AyarlarAsyncYukleniyor/)
    expect(kaynak).toMatch(/errorComponent:\s*AyarlarAsyncHata/)
    expect(kaynak).toMatch(/onError\([^)]*\)\s*\{\s*basarisiz\(\)/)

    const { wrapper, router } = await gorunumKur('ADMIN', '/hesap-ayarlari?bolum=yazdirma')
    await vi.waitFor(() => {
      expect(wrapper.find('[data-test="fis-durum"]').exists()).toBe(true)
    })

    await router.replace('/hesap-ayarlari?bolum=guvenlik')
    await flushPromises()
    await wrapper.vm.$nextTick()
    await vi.waitFor(() => {
      expect(wrapper.find('[data-test="passkey-kart"]').exists()).toBe(true)
      expect(wrapper.find('[data-test="ip-whitelist-ayarlari"]').exists()).toBe(true)
    })
    expect(wrapper.find('.ayar-async-yukleniyor').exists()).toBe(false)
    expect(wrapper.findAll('.sekme-icerik .ayar-kart')).toHaveLength(4)
  })

  it('sekme basligi bolume gore guncellenir; sayfadan cikinca ezilmez', async () => {
    const { wrapper, router } = await gorunumKur('USER')
    await flushPromises()
    await wrapper.vm.$nextTick()
    expect(document.title).toBe(`${i18n.global.t('nav.hesapAyarlari')} · RasPel ERP`)

    await router.replace('/hesap-ayarlari?bolum=guvenlik')
    await flushPromises()
    await wrapper.vm.$nextTick()
    expect(document.title).toBe(`${i18n.global.t('hesapAyarlari.guvenlik')} · RasPel ERP`)

    await router.replace('/hesap-ayarlari?bolum=profil')
    await flushPromises()
    await wrapper.vm.$nextTick()
    expect(document.title).toBe(`${i18n.global.t('hesapAyarlari.profil')} · RasPel ERP`)

    // Sayfadan cikinca rota meta basligi devralir; bilesen basligi ezilmez.
    document.title = `${i18n.global.t('nav.kullanici')} · RasPel ERP`
    await router.replace('/kullanicilar')
    await flushPromises()
    await wrapper.vm.$nextTick()
    expect(document.title).toBe(`${i18n.global.t('nav.kullanici')} · RasPel ERP`)
    wrapper.unmount()
  })

  it('tanimsiz marka-onizleme-alan sinifi ve olu sistem koprusu kalmadi', () => {
    const kaynak = dosyaOku('src/views/HesapAyarlari.vue')
    expect(kaynak).not.toContain('marka-onizleme-alan')
    expect(kaynak).not.toContain('sistem-kopru')
    expect(kaynak).not.toContain('guncelleme-sistem-merkezi')
    expect(i18n.global.te('hesapAyarlari.bolumYuklenemedi')).toBe(true)
    expect(i18n.global.te('hesapAyarlari.guncellemeSistemMerkeziAciklama')).toBe(false)
    expect(i18n.global.te('hesapAyarlari.guncellemeleriSistemMerkezindeAc')).toBe(false)
  })
})
