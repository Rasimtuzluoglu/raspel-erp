import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import i18n from '../../i18n.js'
import { authKur } from '../../components/istisna/__tests__/testYardimci.js'

const api = vi.hoisted(() => ({
  istisnaAPI: {
    tara: vi.fn(),
    kullanicilar: vi.fn(),
    roller: vi.fn()
  },
  istisnaKuraliAPI: { liste: vi.fn(), guncelle: vi.fn() },
  istisnaEskalasyonAPI: { liste: vi.fn(), olustur: vi.fn(), guncelle: vi.fn(), sil: vi.fn() }
}))
const toastMocks = vi.hoisted(() => ({
  basarili: vi.fn(),
  hata: vi.fn(),
  uyari: vi.fn(),
  bilgi: vi.fn()
}))
const routeMocks = vi.hoisted(() => ({ query: {} }))
const routerMocks = vi.hoisted(() => ({
  push: vi.fn(),
  replace: vi.fn(() => Promise.resolve())
}))
const kuyrukYenile = vi.hoisted(() => vi.fn())

vi.mock('../../api/index.js', () => api)
vi.mock('../../composables/useToastBildirim.js', () => ({
  useToastBildirim: () => toastMocks
}))
vi.mock('vue-router', () => ({
  useRoute: () => routeMocks,
  useRouter: () => routerMocks,
  RouterLink: { props: ['to'], template: '<a><slot /></a>' }
}))

import IstisnaMerkezi from '../IstisnaMerkezi.vue'

const bilesenStub = {
  IstisnaKuyrugu: {
    props: ['kullanicilar', 'roller'],
    emits: ['vaka-ac'],
    methods: { yenile: kuyrukYenile },
    template:
      '<div data-test="kuyruk-stub"><button type="button" data-test="stub-vaka-ac" @click="$emit(\'vaka-ac\', { id: 42 })">open</button></div>'
  },
  IstisnaKurallari: {
    props: ['roller'],
    emits: ['erisim-yok'],
    methods: { yenile: vi.fn() },
    template:
      '<div data-test="kurallar-stub"><button type="button" data-test="stub-kural-403" @click="$emit(\'erisim-yok\')">403</button></div>'
  },
  IstisnaEskalasyon: {
    props: ['kullanicilar', 'roller'],
    methods: { yenile: vi.fn() },
    template: '<div data-test="eskalasyon-stub" />'
  },
  IstisnaDetayi: {
    props: ['vakaId'],
    emits: ['geri', 'guncellendi'],
    template:
      '<div data-test="detay-stub"><span>{{ vakaId }}</span><button type="button" data-test="stub-geri" @click="$emit(\'geri\')">back</button></div>'
  },
  ManuelIstisnaDialog: {
    props: ['visible', 'kullanicilar', 'roller'],
    emits: ['update:visible', 'olusturuldu'],
    template:
      '<div v-if="visible" data-test="manuel-dialog-stub"><button type="button" data-test="stub-manuel-olustur" @click="$emit(\'olusturuldu\', { id: 77 })">create</button></div>'
  }
}

const ortakStub = {
  Button: {
    props: ['label', 'disabled', 'loading'],
    emits: ['click'],
    template: '<button type="button" :disabled="disabled" @click="$emit(\'click\')">{{ label }}</button>'
  }
}

const kur = (yetki = { role: 'ADMIN' }, props = {}) => {
  authKur(yetki)
  return mount(IstisnaMerkezi, {
    props,
    global: { plugins: [i18n], stubs: { ...ortakStub, ...bilesenStub } }
  })
}

describe('IstisnaMerkezi gorunumu', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    routeMocks.query = {}
    api.istisnaAPI.kullanicilar.mockResolvedValue({ data: [{ id: 5, username: 'ayse', displayName: 'Ayse' }] })
    api.istisnaAPI.roller.mockResolvedValue({ data: ['ADMIN', 'USER'] })
    api.istisnaAPI.tara.mockResolvedValue({
      data: { tarananKural: 9, tespitEdilenAday: 3, kaynakDuzelen: 1, acikVaka: 2, hataliKural: 0 }
    })
  })

  it('ADMIN tum sekmeleri ve aksiyonlari gorur, varsayilan sekme vakalardir', async () => {
    const w = kur()
    await flushPromises()
    expect(w.text()).toContain('İstisna Yönetim Merkezi')
    expect(w.find('[data-test="istisna-tab-vakalar"]').attributes('aria-selected')).toBe('true')
    expect(w.find('[data-test="istisna-tab-kurallar"]').exists()).toBe(true)
    expect(w.find('[data-test="istisna-tab-eskalasyon"]').exists()).toBe(true)
    expect(w.find('[data-test="istisna-manuel-ac"]').exists()).toBe(true)
    expect(w.find('[data-test="istisna-tara"]').exists()).toBe(true)
    expect(w.find('[data-test="kuyruk-stub"]').exists()).toBe(true)
    expect(api.istisnaAPI.kullanicilar).toHaveBeenCalledWith({ meta: { sessiz: true } })
    expect(api.istisnaAPI.roller).toHaveBeenCalledWith({ meta: { sessiz: true } })
  })

  it('sekme degistirir, query gunceller ve panel icerigini degistirir', async () => {
    const w = kur()
    await flushPromises()
    await w.find('[data-test="istisna-tab-kurallar"]').trigger('click')
    expect(w.find('[data-test="kurallar-stub"]').exists()).toBe(true)
    expect(routerMocks.replace).toHaveBeenCalledWith({ query: { sekme: 'kurallar' } })
    await w.find('[data-test="istisna-tab-eskalasyon"]').trigger('click')
    expect(w.find('[data-test="eskalasyon-stub"]').exists()).toBe(true)
    expect(w.find('#istisna-panel-eskalasyon').attributes('role')).toBe('tabpanel')
  })

  it('klavye oklari ile sekmeler arasinda gezinir', async () => {
    const w = kur()
    await flushPromises()
    await w.find('[data-test="istisna-tab-vakalar"]').trigger('keydown', { key: 'ArrowRight' })
    expect(w.find('[data-test="istisna-tab-kurallar"]').attributes('aria-selected')).toBe('true')
    await w.find('[data-test="istisna-tab-kurallar"]').trigger('keydown', { key: 'ArrowLeft' })
    expect(w.find('[data-test="istisna-tab-vakalar"]').attributes('aria-selected')).toBe('true')
  })

  it('salt okunur kullanici aksiyonlari ve eskalasyon sekmesini gormez', async () => {
    const w = kur({ role: 'USER', yetkiler: ['ISTISNA_READ'] })
    await flushPromises()
    expect(w.find('[data-test="istisna-manuel-ac"]').exists()).toBe(false)
    expect(w.find('[data-test="istisna-tara"]').exists()).toBe(false)
    expect(w.find('[data-test="istisna-tab-eskalasyon"]').exists()).toBe(false)
    expect(w.find('[data-test="istisna-tab-kurallar"]').exists()).toBe(true)
  })

  it('ISTISNA_WRITE manuel istisnayi acar, ISTISNA_ADMIN tarama ve eskalasyonu gosterir', async () => {
    const w = kur({ role: 'USER', yetkiler: ['ISTISNA_READ', 'ISTISNA_WRITE'] })
    await flushPromises()
    expect(w.find('[data-test="istisna-manuel-ac"]').exists()).toBe(true)
    expect(w.find('[data-test="istisna-tara"]').exists()).toBe(false)
    expect(w.find('[data-test="istisna-tab-eskalasyon"]').exists()).toBe(false)

    const w2 = kur({ role: 'USER', yetkiler: ['ISTISNA_READ', 'ISTISNA_ADMIN'] })
    await flushPromises()
    expect(w2.find('[data-test="istisna-manuel-ac"]').exists()).toBe(false)
    expect(w2.find('[data-test="istisna-tara"]').exists()).toBe(true)
    expect(w2.find('[data-test="istisna-tab-eskalasyon"]').exists()).toBe(true)
  })

  it('kurallar 403 verirse sekmeyi gizler ve vakalara doner', async () => {
    const w = kur()
    await flushPromises()
    await w.find('[data-test="istisna-tab-kurallar"]').trigger('click')
    await w.find('[data-test="stub-kural-403"]').trigger('click')
    await flushPromises()
    expect(w.find('[data-test="istisna-tab-kurallar"]').exists()).toBe(false)
    expect(w.find('[data-test="istisna-tab-vakalar"]').attributes('aria-selected')).toBe('true')
    expect(w.find('[data-test="kuyruk-stub"]').exists()).toBe(true)
  })

  it('query sekme parametresi ile acilir, yetkisiz sekme varsayilana duser', async () => {
    routeMocks.query = { sekme: 'kurallar' }
    const w = kur()
    await flushPromises()
    expect(w.find('[data-test="kurallar-stub"]').exists()).toBe(true)

    routeMocks.query = { sekme: 'eskalasyon' }
    const w2 = kur({ role: 'USER', yetkiler: ['ISTISNA_READ'] })
    await flushPromises()
    expect(w2.find('[data-test="istisna-tab-vakalar"]').attributes('aria-selected')).toBe('true')
  })

  it('vaka-ac olayi detay rotasina yonlendirir', async () => {
    const w = kur()
    await flushPromises()
    await w.find('[data-test="stub-vaka-ac"]').trigger('click')
    expect(routerMocks.push).toHaveBeenCalledWith({ name: 'IstisnaDetay', params: { id: 42 } })
  })

  it('tara butonu API cagirir, ozet toast gosterir ve kuyrugu yeniler', async () => {
    const w = kur()
    await flushPromises()
    await w.find('[data-test="istisna-tara"]').trigger('click')
    await flushPromises()
    expect(api.istisnaAPI.tara).toHaveBeenCalledTimes(1)
    expect(toastMocks.basarili).toHaveBeenCalledWith(
      '9 kural tarandı, 3 aday bulundu, 2 açık vaka güncellendi.'
    )
    expect(kuyrukYenile).toHaveBeenCalled()
  })

  it('tara hatasi toast ile gosterilir', async () => {
    api.istisnaAPI.tara.mockRejectedValueOnce({ response: { data: { message: 'Tarama kapali' } } })
    const w = kur()
    await flushPromises()
    await w.find('[data-test="istisna-tara"]').trigger('click')
    await flushPromises()
    expect(toastMocks.hata).toHaveBeenCalledWith('Tarama kapali')
  })

  it('manuel istisna olusturulunca detay rotasina gider', async () => {
    const w = kur()
    await flushPromises()
    await w.find('[data-test="istisna-manuel-ac"]').trigger('click')
    expect(w.find('[data-test="manuel-dialog-stub"]').exists()).toBe(true)
    await w.find('[data-test="stub-manuel-olustur"]').trigger('click')
    expect(routerMocks.push).toHaveBeenCalledWith({ name: 'IstisnaDetay', params: { id: 77 } })
  })

  it('vakaId propu verilince detay bilesenini gosterir, geri donuste listeye gider', async () => {
    const w = kur({ role: 'USER', yetkiler: ['ISTISNA_READ'] }, { vakaId: '42' })
    await flushPromises()
    expect(w.find('[data-test="detay-stub"]').exists()).toBe(true)
    expect(w.find('[data-test="detay-stub"]').text()).toContain('42')
    expect(w.find('[data-test="istisna-tab-vakalar"]').exists()).toBe(false)
    await w.find('[data-test="stub-geri"]').trigger('click')
    expect(routerMocks.push).toHaveBeenCalledWith({ name: 'IstisnaMerkezi' })
  })
})
