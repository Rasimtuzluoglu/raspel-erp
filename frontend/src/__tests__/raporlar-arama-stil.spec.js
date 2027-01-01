import { describe, it, expect, vi, beforeEach } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import ToastService from 'primevue/toastservice'
import i18n from '../i18n.js'
import EmptyState from '../components/EmptyState.vue'
import SkeletonLoader from '../components/SkeletonLoader.vue'
import Raporlar from '../views/Raporlar.vue'

/**
 * Rapor Merkezi aramasi: buyutec ikonu metnin uzerine biniyordu.
 *
 * Kok neden: `app.css` main.css'te `layer(app)` icinde yuklenir. CSS'te
 * `!important` bildirimleri icin katman sirasi tersine isler; katmanli
 * `!important`, katmansiz (scoped bilesen) `!important` bildirimini ezer.
 * Raporlar.vue'daki `.rapor-arama-girdi { padding-left: 38px !important }`
 * bu yuzden `.p-inputtext { padding: 6px 10px !important }` karsisinda
 * kaybediyor, ikon (left:10px) placeholder metninin uzerine biniyordu.
 *
 * Sozlesme: arama kutusu ortak "pill" dilini (app.css) kullanir; scoped
 * blogunda dolgu/kopya override yoktur; temizleme dugmesi akista durur ve
 * native `::-webkit-search-cancel-button` gizlenir (cift ikon olmasin).
 */

const appCss = readFileSync(join(process.cwd(), 'src', 'assets', 'app.css'), 'utf8')
const ARAMA_BLOGU = appCss.slice(appCss.indexOf('Arama kutulari - tek gorsel dil'))
const raporlarKaynak = readFileSync(
  join(process.cwd(), 'src', 'views', 'Raporlar.vue'),
  'utf8'
)

const push = vi.fn()

vi.mock('vue-router', () => ({
  useRouter: () => ({ push })
}))

vi.mock('../api/index.js', () => ({
  raporAPI: {
    cariEkstre: vi.fn().mockResolvedValue({ data: null }),
    gelirGider: vi.fn().mockResolvedValue({ data: null }),
    kdv: vi.fn().mockResolvedValue({ data: { toplamKdvCikis: 0, toplamKdvGiris: 0, kdvFarki: 0 } }),
    yaslandirma: vi.fn().mockResolvedValue({ data: { satirlar: [] } }),
    cariKarlilik: vi.fn().mockResolvedValue({ data: { satirlar: [] } }),
    epostaGonderPdf: vi.fn().mockResolvedValue({ data: {} })
  },
  cariHesapAPI: {
    filtreli: vi.fn().mockResolvedValue({ data: [] }),
    getById: vi.fn().mockResolvedValue({ data: null })
  },
  dovizAPI: {
    getKurlar: vi.fn().mockResolvedValue({ data: [] }),
    guncelle: vi.fn().mockResolvedValue({ data: [] })
  }
}))

vi.mock('vue-chartjs', () => ({
  Bar: { name: 'Bar', template: '<div />' },
  Doughnut: { name: 'Doughnut', template: '<div />' }
}))

const ButtonStub = {
  name: 'Button',
  props: ['label', 'icon'],
  emits: ['click'],
  template: '<button type="button" @click="$emit(\'click\')">{{ label }}</button>'
}

const InputTextStub = {
  name: 'InputText',
  props: ['modelValue', 'placeholder'],
  emits: ['update:modelValue'],
  template: '<input :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value)" />'
}

const bosBilesen = { template: '<div><slot /></div>' }

const STUBLAR = {
  Button: ButtonStub,
  InputText: InputTextStub,
  Dropdown: true,
  Select: true,
  DatePicker: true,
  DataTable: bosBilesen,
  Column: true,
  Message: true,
  TabView: bosBilesen,
  TabPanel: bosBilesen,
  RaporAraclari: true,
  PivotRaporTab: true,
  RaporTedarikciUrunler: true,
  RaporUrunKarlilik: true,
  RaporNakitAkisi: true,
  RaporTemsilci: true,
  AppDialog: true
}

const mountEt = () =>
  mount(Raporlar, {
    global: {
      plugins: [createPinia(), i18n, ToastService],
      components: { EmptyState, SkeletonLoader, Button: ButtonStub },
      stubs: STUBLAR
    }
  })

describe('Rapor Merkezi arama kutusu (DOM sozlesmesi)', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    localStorage.clear()
    push.mockClear()
    i18n.global.locale.value = 'tr'
  })

  it('iki arama alani da ayni yapiyi kullanir: ikon + .arama-input + type=search', async () => {
    const w = mountEt()
    await flushPromises()

    const kutular = w.findAll('.rapor-arama')
    // Sol menu + genel bakis merkez.
    expect(kutular).toHaveLength(2)
    for (const kutu of kutular) {
      // Ikon kutunun ilk cocugu ve dekoratif (aria-hidden).
      const ikon = kutu.element.firstElementChild
      expect(ikon.tagName).toBe('I')
      expect(ikon.classList.contains('pi')).toBe(true)
      expect(ikon.classList.contains('pi-search')).toBe(true)
      expect(ikon.getAttribute('aria-hidden')).toBe('true')

      const input = kutu.find('input')
      expect(input.exists()).toBe(true)
      // Ortak pill input sozlesmesi: `.arama-input` app.css'te dolguyu sifirlar.
      expect(input.classes()).toContain('arama-input')
      expect(input.classes()).toContain('rapor-arama-girdi')
      expect(input.attributes('type')).toBe('search')
    }
    w.unmount()
  })

  it('temizleme dugmesi yalniz deger varken cikar, input kardesidir ve temizler', async () => {
    const w = mountEt()
    await flushPromises()

    expect(w.find('.rapor-arama-temizle').exists()).toBe(false)

    const arama = w.findAll('.rapor-arama-girdi')[0]
    await arama.setValue('kdv')

    const kutu = w.findAll('.rapor-arama')[0]
    const dugme = kutu.find('.rapor-arama-temizle')
    expect(dugme.exists()).toBe(true)
    expect(dugme.attributes('type')).toBe('button')
    expect(dugme.attributes('aria-label')).toBeTruthy()
    // Akista input'tan hemen sonra gelir (absolute konumla metnin uzerine binmez).
    expect(kutu.find('input').element.nextElementSibling).toBe(dugme.element)

    await dugme.trigger('click')
    expect(w.findAll('.rapor-arama-girdi')[0].element.value).toBe('')
    w.unmount()
  })
})

describe('Arama kutusu ortak stili (CSS sozlesmesi)', () => {
  it('Rapor Merkezi aramasini ortak pill listesine dahil eder', () => {
    expect(ARAMA_BLOGU).toMatch(
      /:where\(\.arama-kutu, \.arac-arama, \.tablo-arama, \.surucu-arama, \.rapor-arama\) \{/
    )
    expect(ARAMA_BLOGU).toMatch(
      /:where\(\.arama-kutu, \.arac-arama, \.tablo-arama, \.surucu-arama, \.rapor-arama\):focus-within/
    )
    expect(ARAMA_BLOGU).toMatch(
      /:where\(\.arama-kutu, \.arac-arama, \.tablo-arama, \.surucu-arama, \.rapor-arama\) > i\.pi-search/
    )
    expect(ARAMA_BLOGU).toMatch(
      /:where\(\.arama-kutu, \.arac-arama, \.tablo-arama, \.surucu-arama, \.rapor-arama\) \.arama-input \{[\s\S]*padding-left: 0 !important/
    )
  })

  it('native arama temizleme ikonu ozel temizleme dugmesiyle cakismaz', () => {
    expect(ARAMA_BLOGU).toMatch(
      /:where\(\.rapor-arama, \.tablo-arama\) input\[type='search'\]::-webkit-search-cancel-button/
    )
    expect(ARAMA_BLOGU).toMatch(/::-webkit-search-cancel-button[\s\S]*display: none/)
  })

  it('masaustu kompakt dolgusu pill input sol dolgusunu ezmez', () => {
    // `.p-inputtext { padding: 6px 10px !important }` ayni katmanda; pill icin
    // daha yuksek ozgullukle (ve IconField haric) sifirlanmali.
    const kompaktIdx = ARAMA_BLOGU.indexOf('@media (min-width: 901px) and (pointer: fine)')
    expect(kompaktIdx).toBeGreaterThan(-1)
    const kompakt = ARAMA_BLOGU.slice(kompaktIdx)
    expect(kompakt).toMatch(
      /:where\(\.arama-kutu, \.arac-arama, \.tablo-arama, \.surucu-arama, \.rapor-arama\):not\(\.p-iconfield\) \.arama-input \{[\s\S]*padding-left: 0 !important/
    )
  })

  it('Raporlar.vue scoped blogunda dolguyu ezen !important kopyasi kalmaz', () => {
    const stilBaslangic = raporlarKaynak.indexOf('<style')
    const stil = raporlarKaynak.slice(stilBaslangic)
    // Katmanli .p-inputtext !important'ini scoped !important ezemez; kopya olu kuraldir.
    expect(stil).not.toMatch(/\.rapor-arama-girdi\s*\{/)
    expect(stil).not.toMatch(/\.rapor-arama-girdi\s*\{[^}]*!important/)
    // Ikon absolute konumlandirilmaz (ortak blokta akista, ayri oge).
    expect(stil).not.toMatch(/\.rapor-arama\s*>\s*i\s*\{/)
    expect(stil).not.toMatch(/\.rapor-arama\s*\{[^}]*position:\s*absolute/)
    // Temizleme dugmesi akista kalir.
    expect(stil).toMatch(/\.rapor-arama-temizle\s*\{[^}]*flex:\s*0 0 auto/)
    expect(stil).not.toMatch(/\.rapor-arama-temizle\s*\{[^}]*position:\s*absolute/)
  })
})
