import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { nextTick } from 'vue'
import { createPinia, setActivePinia } from 'pinia'
import { createRouter, createMemoryHistory } from 'vue-router'
import i18n from '../../i18n.js'
import { useAuthStore } from '../../stores/authStore.js'
import { cariHesapAPI, stokAPI, faturaAPI } from '../../api/index.js'
import QuickSearch from '../QuickSearch.vue'

vi.mock('../../api/index.js', () => {
  const bos = () => vi.fn(() => Promise.resolve({ data: [] }))
  return {
    apiClient: {},
    sirketAPI: {},
    kullaniciAPI: {},
    cariHesapAPI: { search: bos() },
    stokAPI: { ara: bos() },
    faturaAPI: { getAll: bos() },
    personelAPI: { getAll: bos() },
    projeAPI: { getAll: bos() },
    siparisAPI: { getAll: bos() },
    notAPI: { getAll: bos() },
    bankaAPI: { getAll: bos() },
    kasaAPI: { getAll: bos() },
    depoAPI: { getAll: bos() },
    subeAPI: { getAll: bos() },
    belgeAPI: { tumBelgeler: bos() }
  }
})

const BosSayfa = { template: '<div />' }
let wrapper
let router

const kur = async (rol = 'USER', yetkiler = ['SISTEM_READ'], secenekler = {}) => {
  const pinia = createPinia()
  setActivePinia(pinia)
  const auth = useAuthStore()
  auth.kullanici = { id: 1, username: 'kullanici', role: rol, displayName: 'Test' }
  auth.yetkiler = yetkiler
  auth.yetkiYuklendi = true
  router = createRouter({
    history: createMemoryHistory(),
    routes: [{ path: '/:pathMatch(.*)*', component: BosSayfa }]
  })
  await router.push('/')
  await router.isReady()
  wrapper = mount(QuickSearch, {
    props: { visible: true },
    ...(secenekler.attachTo ? { attachTo: secenekler.attachTo } : {}),
    global: {
      stubs: { Tag: true },
      plugins: [pinia, router, i18n]
    }
  })
  await flushPromises()
}

const ara = async (q) => {
  await wrapper.find('.qs-input').setValue(q)
  await vi.advanceTimersByTimeAsync(300)
  await flushPromises()
  await wrapper.vm.$nextTick()
}

const sonucBasliklari = () => wrapper.findAll('.qs-item-title').map((el) => el.text())

describe('QuickSearch — Ayarlar ve yönetim keşfi', () => {
  beforeEach(() => {
    vi.useFakeTimers()
    i18n.global.locale.value = 'tr'
    localStorage.clear()
  })

  afterEach(() => {
    wrapper?.unmount()
    wrapper = undefined
    vi.useRealTimers()
  })

  it('Ayarlar alt bölümleri aranabilir; tıklayınca ?bolum= query’siyle gider', async () => {
    await kur('USER', ['SISTEM_READ'])

    // Açılış ipuçlarında Ayarlar hızlı komutu var.
    expect(wrapper.text()).toContain(i18n.global.t('nav.hesapAyarlari'))

    await ara('bildirim')
    expect(sonucBasliklari()).toContain(
      `${i18n.global.t('nav.hesapAyarlari')}: ${i18n.global.t('hesapAyarlari.bildirimler')}`
    )
    await wrapper.find('.qs-item').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.path).toBe('/hesap-ayarlari')
    expect(router.currentRoute.value.query.bolum).toBe('bildirimler')
  })

  it('admin olmayan kullanıcıya Entegrasyonlar alt bölümü sonuçlarda gösterilmez', async () => {
    await kur('USER', ['SISTEM_READ'])
    await ara('entegrasyon')
    expect(sonucBasliklari()).not.toContain(
      `${i18n.global.t('nav.hesapAyarlari')}: ${i18n.global.t('hesapAyarlari.entegrasyonlar')}`
    )
    expect(wrapper.find('.qs-empty').exists()).toBe(true)

    wrapper.unmount()
    await kur('ADMIN', [])
    await ara('entegrasyon')
    expect(sonucBasliklari()).toContain(
      `${i18n.global.t('nav.hesapAyarlari')}: ${i18n.global.t('hesapAyarlari.entegrasyonlar')}`
    )
  })

  it('taşınan yönetim sayfaları admin ve izin kurallarına göre aranır', async () => {
    await kur('USER', ['SISTEM_READ'])
    await ara('yetki')
    expect(sonucBasliklari()).not.toContain(i18n.global.t('nav.yetkiler'))

    await ara('anomali')
    expect(sonucBasliklari()).not.toContain(i18n.global.t('nav.anomaliler'))
    expect(wrapper.find('.qs-empty').exists()).toBe(true)

    wrapper.unmount()
    // RAPOR_READ eklenince Anomaliler sayfası tek kayıt olarak görünür ve tıklanabilir.
    await kur('USER', ['SISTEM_READ', 'RAPOR_READ'])
    await ara('anomali')
    expect(sonucBasliklari()).toContain(i18n.global.t('nav.anomaliler'))
    expect(sonucBasliklari().filter((t) => t === i18n.global.t('nav.anomaliler'))).toHaveLength(1)
    const anomaliItem = wrapper
      .findAll('.qs-item')
      .find((item) => item.text().includes(i18n.global.t('nav.anomaliler')))
    await anomaliItem.trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.path).toBe('/anomaliler')

    wrapper.unmount()
    await kur('ADMIN', [])
    await ara('yetki')
    expect(sonucBasliklari()).toContain(i18n.global.t('nav.yetkiler'))
    await ara('sistem durumu')
    expect(sonucBasliklari()).toContain(i18n.global.t('nav.sistemMerkezi'))
  })

  it('Ayarlar > Yönetim’e taşınan tüm sayfalar ADMIN için bulunur', async () => {
    await kur('ADMIN', [])
    const beklenen = [
      ['şirket', 'nav.sirket'],
      ['şube', 'nav.sube'],
      ['dönem', 'nav.donem'],
      ['yeni yıl', 'nav.yeniYil'],
      ['kullanıcı', 'nav.kullanici'],
      ['yetki', 'nav.yetkiler'],
      ['veri aktar', 'nav.veriAktar'],
      ['sistem durumu', 'nav.sistemMerkezi'],
      ['onay ayar', 'nav.onayAyarlari'],
      ['kategori', 'nav.kategori'],
      ['yasal', 'nav.yasal']
    ]
    for (const [sorgu, anahtar] of beklenen) {
      await ara(sorgu)
      expect(sonucBasliklari(), `${sorgu} -> ${anahtar}`).toContain(i18n.global.t(anahtar))
    }
    await ara('yedek')
    expect(sonucBasliklari()).toContain(i18n.global.t('nav.sistemMerkezi'))
    expect(sonucBasliklari().filter((t) => t === i18n.global.t('nav.sistemMerkezi'))).toHaveLength(1)
    expect(sonucBasliklari()).not.toContain(i18n.global.t('nav.yedek'))
    expect(sonucBasliklari()).not.toContain(i18n.global.t('nav.sistemDurum'))
    await ara('sistem merkezi')
    const sistemItem = wrapper
      .findAll('.qs-item')
      .find((el) => el.text().includes(i18n.global.t('nav.sistemMerkezi')))
    await sistemItem.trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.path).toBe('/sistem')
    await ara('kategori')
    const item = wrapper
      .findAll('.qs-item')
      .find((el) => el.text().includes(i18n.global.t('nav.kategori')))
    await item.trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.path).toBe('/kategoriler')
  })

  it('taşınan sayfalar yetkisiz kullanıcıya gösterilmez; izinli sayfalar görünür', async () => {
    await kur('USER', ['SISTEM_READ'])
    for (const [sorgu, anahtar] of [
      ['şirket', 'nav.sirket'],
      ['kullanıcı', 'nav.kullanici'],
      ['yetki', 'nav.yetkiler'],
      ['yeni yıl', 'nav.yeniYil'],
      ['kategori', 'nav.kategori']
    ]) {
      await ara(sorgu)
      expect(sonucBasliklari(), `${sorgu} gizli olmalı`).not.toContain(i18n.global.t(anahtar))
    }
    for (const [sorgu, anahtar] of [
      ['şube', 'nav.sube'],
      ['dönem', 'nav.donem'],
      ['veri aktar', 'nav.veriAktar'],
      ['sistem', 'nav.sistemMerkezi'],
      ['onay ayar', 'nav.onayAyarlari'],
      ['yasal', 'nav.yasal']
    ]) {
      await ara(sorgu)
      expect(sonucBasliklari(), `${sorgu} görünmeli`).toContain(i18n.global.t(anahtar))
    }
  })

  it('son ziyaret edilen sayfalari kaydeder, bos sorguda listeler ve tiklayinca gider', async () => {
    await kur('ADMIN', [])
    await router.push('/faturalar')
    await flushPromises()
    await router.push('/stoklar')
    await flushPromises()
    // Giris/kok rota ve tekrar eden yol kaydedilmez; en yeni basta.
    await router.push('/')
    await flushPromises()
    await router.push('/faturalar')
    await flushPromises()
    await router.push('/giris')
    await flushPromises()

    const kayit = JSON.parse(localStorage.getItem('raspel_erp_son_sayfalar'))
    expect(kayit[0]).toBe('/faturalar')
    expect(kayit).toContain('/stoklar')
    expect(kayit).not.toContain('/')
    expect(kayit).not.toContain('/giris')
    expect(new Set(kayit).size).toBe(kayit.length)
    expect(kayit.length).toBeLessThanOrEqual(5)

    const liste = wrapper.find('[data-test="qs-son-sayfalar"]')
    expect(liste.exists()).toBe(true)
    expect(liste.text()).toContain(i18n.global.t('quickSearch.sonSayfalar'))
    const cipler = wrapper.findAll('[data-test="qs-son-sayfa"]')
    expect(cipler[0].text()).toContain(i18n.global.t('nav.faturalar'))
    await cipler[1].trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.path).toBe('/stoklar')
  })

  it('bilinmeyen yol icin son sayfalarda path gosterilir; en fazla 5 kayit tutulur', async () => {
    await kur('ADMIN', [])
    for (const p of ['/a', '/b', '/c', '/d', '/e', '/f']) {
      await router.push('/bilinmeyen' + p)
      await flushPromises()
    }
    const kayit = JSON.parse(localStorage.getItem('raspel_erp_son_sayfalar'))
    expect(kayit).toHaveLength(5)
    expect(kayit[0]).toBe('/bilinmeyen/f')
    expect(wrapper.find('[data-test="qs-son-sayfa"]').text()).toContain('/bilinmeyen/f')
  })

  it('dialog/combobox/listbox erisilebilirlik semantigi ve klavye secimi korunur', async () => {
    await kur('ADMIN', [])
    const modal = wrapper.find('.qs-modal')
    expect(modal.attributes('role')).toBe('dialog')
    expect(modal.attributes('aria-modal')).toBe('true')
    expect(modal.attributes('aria-label')).toBe(i18n.global.t('quickSearch.dialogLabel'))

    const input = wrapper.find('.qs-input')
    expect(input.attributes('role')).toBe('combobox')
    expect(input.attributes('aria-label')).toBe(i18n.global.t('quickSearch.placeholder'))
    expect(input.attributes('aria-expanded')).toBe('false')

    await ara('ayar')
    const sonuclar = wrapper.find('.qs-results')
    expect(sonuclar.attributes('role')).toBe('listbox')
    expect(sonuclar.attributes('aria-label')).toBe(i18n.global.t('quickSearch.sonuclarLabel'))

    const ilk = wrapper.findAll('.qs-item')
    expect(ilk.length).toBeGreaterThan(1)
    expect(ilk[0].element.tagName).toBe('BUTTON')
    expect(ilk[0].attributes('role')).toBe('option')
    expect(ilk[0].attributes('aria-selected')).toBe('true')
    expect(input.attributes('aria-expanded')).toBe('true')
    expect(input.attributes('aria-activedescendant')).toBe(ilk[0].attributes('id'))

    await input.trigger('keydown', { key: 'ArrowDown' })
    const ikinci = wrapper.findAll('.qs-item')
    expect(ikinci[1].attributes('aria-selected')).toBe('true')
    expect(ilk[0].attributes('aria-selected')).toBe('false')
    expect(input.attributes('aria-activedescendant')).toBe(ikinci[1].attributes('id'))

    await input.trigger('keydown', { key: 'Escape' })
    expect(wrapper.emitted('update:visible')?.at(-1)).toEqual([false])
  })

  it('Tab ve Shift+Tab odagi modal icindeki odaklanabilir ogeler arasinda dongusel tutar', async () => {
    await kur('ADMIN', [], { attachTo: document.body })
    const input = wrapper.find('.qs-input').element
    const modal = wrapper.find('.qs-modal')
    input.focus()
    await nextTick()
    expect(document.activeElement).toBe(input)

    // Ilk ogeden Shift+Tab: son odaklanabilir ogeye sarar (modal disina cikmaz).
    const odaklanabilirler = Array.from(
      modal.element.querySelectorAll('input:not([disabled]), textarea:not([disabled]), select:not([disabled]), button:not([disabled]), a[href], [tabindex]:not([tabindex="-1"])')
    )
    const son = odaklanabilirler[odaklanabilirler.length - 1]
    expect(son).toBeTruthy()
    await modal.trigger('keydown', { key: 'Tab', shiftKey: true })
    expect(document.activeElement).toBe(son)
    expect(modal.element.contains(document.activeElement)).toBe(true)

    // Son ogeden Tab: ilk ogeye (input) doner.
    await modal.trigger('keydown', { key: 'Tab' })
    expect(document.activeElement).toBe(input)

    // Modal disinda (odak body'de) Tab: yine ilk ogeye girer.
    input.blur()
    expect(document.activeElement).toBe(document.body)
    await modal.trigger('keydown', { key: 'Tab' })
    expect(document.activeElement).toBe(input)
  })

  it('Araçlar grubu sayfaları (Notlar, Şifre Kasası, Kitaplık) aranabilir ve açılabilir', async () => {
    await kur('USER', [])
    for (const [sorgu, anahtar] of [
      ['notlar', 'nav.notlar'],
      ['şifre kasası', 'nav.sifreKasasi'],
      ['kitaplık', 'nav.kitaplik']
    ]) {
      await ara(sorgu)
      expect(sonucBasliklari(), `${sorgu} -> ${anahtar}`).toContain(i18n.global.t(anahtar))
    }
    await ara('kitaplık')
    const item = wrapper
      .findAll('.qs-item')
      .find((el) => el.text().includes(i18n.global.t('nav.kitaplik')))
    await item.trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.path).toBe('/kitaplik')
  })

  it('yeni arama sirasinda sorgu temizlenince takili yukleniyor durumu kalmaz', async () => {
    await kur('ADMIN', [])
    let coz
    cariHesapAPI.search.mockImplementationOnce(() => new Promise((resolve) => { coz = resolve }))

    await wrapper.find('.qs-input').setValue('a')
    vi.advanceTimersByTime(300)
    await nextTick()
    expect(wrapper.find('.qs-loading').exists()).toBe(true)

    // Uçuş sırasında giriş temizlenir: spinner hemen kaybolmalı.
    await wrapper.find('.qs-input').setValue('')
    await nextTick()
    expect(wrapper.find('.qs-loading').exists()).toBe(false)

    coz({ data: [] })
    await flushPromises()
    expect(wrapper.find('.qs-loading').exists()).toBe(false)
  })

  it('kapatma eski hatayi ve yukleniyor durumunu sifirlar', async () => {
    await kur('ADMIN', [])
    cariHesapAPI.search.mockRejectedValueOnce(new Error('500'))
    stokAPI.ara.mockRejectedValueOnce(new Error('500'))
    faturaAPI.getAll.mockRejectedValueOnce(new Error('500'))
    await ara('zzzz-yok')
    expect(wrapper.find('.qs-error').exists()).toBe(true)

    await wrapper.find('.qs-input').trigger('keydown', { key: 'Escape' })
    await wrapper.setProps({ visible: false })
    await wrapper.setProps({ visible: true })
    await nextTick()
    expect(wrapper.find('.qs-error').exists()).toBe(false)
    expect(wrapper.find('.qs-loading').exists()).toBe(false)
  })

  it('Ctrl+K acikken kapatir, kapaliyken acar', async () => {
    await kur('ADMIN', [])
    const bas = () => {
      document.dispatchEvent(new KeyboardEvent('keydown', { key: 'k', ctrlKey: true, bubbles: true }))
    }

    bas()
    expect(wrapper.emitted('update:visible')?.at(-1)).toEqual([false])

    await wrapper.setProps({ visible: false })
    bas()
    expect(wrapper.emitted('update:visible')?.at(-1)).toEqual([true])
  })

  it('yetkisiz moduller sorgulanmaz; yetkili aramalar sessiz meta gonderir', async () => {
    vi.clearAllMocks()
    await kur('USER', ['SISTEM_READ'])
    await ara('vida')
    expect(cariHesapAPI.search).not.toHaveBeenCalled()
    expect(stokAPI.ara).not.toHaveBeenCalled()
    expect(faturaAPI.getAll).not.toHaveBeenCalled()

    wrapper.unmount()
    cariHesapAPI.search.mockClear()
    stokAPI.ara.mockClear()
    faturaAPI.getAll.mockClear()
    await kur('ADMIN', [])
    await ara('vida')
    expect(cariHesapAPI.search).toHaveBeenCalledWith('vida', { meta: { sessiz: true } })
    expect(stokAPI.ara).toHaveBeenCalledWith('vida', { meta: { sessiz: true } })
    expect(faturaAPI.getAll).toHaveBeenCalledWith(
      { search: 'vida', size: 10 },
      { meta: { sessiz: true } }
    )
  })

  it('komut listesi yalniz erisilebilir rotalari gosterir', async () => {
    vi.clearAllMocks()
    await kur('USER', [])
    const komutlar = wrapper.findAll('.qs-komut').map((el) => el.text())
    expect(komutlar).toContain(i18n.global.t('nav.hesapAyarlari'))
    expect(komutlar).not.toContain(i18n.global.t('quickSearch.yeniFatura'))
    expect(komutlar).not.toContain(i18n.global.t('nav.hizliSatis'))
    await ara('cari')
    expect(wrapper.find('.qs-empty').exists()).toBe(true)

    wrapper.unmount()
    await kur('ADMIN', [])
    const adminKomutlar = wrapper.findAll('.qs-komut').map((el) => el.text())
    expect(adminKomutlar).toContain(i18n.global.t('quickSearch.yeniFatura'))
    expect(adminKomutlar).toContain(i18n.global.t('nav.hizliSatis'))
  })

  it('son aramalar ogeleri klavyeyle erisilebilir gercek butonlardir', async () => {
    localStorage.setItem('raspel_son_aramalar', JSON.stringify(['stok']))
    await kur('ADMIN', [])

    const satir = wrapper.find('.qs-son-arama')
    expect(satir.exists()).toBe(true)
    const sec = satir.find('.qs-son-arama-sec')
    const sil = satir.find('.qs-son-sil')
    expect(sec.element.tagName).toBe('BUTTON')
    expect(sec.attributes('type')).toBe('button')
    expect(sil.element.tagName).toBe('BUTTON')
    expect(sil.attributes('type')).toBe('button')
    expect(sil.attributes('aria-label')).toContain('stok')

    await sec.trigger('click')
    await nextTick()
    expect(wrapper.find('.qs-input').element.value).toBe('stok')

    await sil.trigger('click')
    await nextTick()
    expect(wrapper.find('.qs-son-arama').exists()).toBe(false)
    expect(JSON.parse(localStorage.getItem('raspel_son_aramalar') || '[]')).not.toContain('stok')
  })
})
