import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { h } from 'vue'
import ToastService from 'primevue/toastservice'
import i18n from '../../i18n.js'

/**
 * Raporlar > Tedarikçi Ürünleri — gerçek mount testi.
 *
 * Regresyon: DataTable `row-group-mode="subheader"` için `groupheader` slotu
 * PrimeVue tarafından `{ data, index }` ile beslenir; slotProps yerine
 * `{ group }` destructure edilince `group.value` render sırasında patlıyor ve
 * ErrorBoundary "Ana Sayfaya Dön" ekranı gösteriyordu.
 */

const api = vi.hoisted(() => ({ tedarikciUrunler: vi.fn() }))
vi.mock('../../api/index.js', () => ({ raporAPI: api }))

vi.mock('vue-router', () => ({ useRouter: () => ({ push: vi.fn() }) }))

import RaporTedarikciUrunler from '../RaporTedarikciUrunler.vue'
import ErrorBoundary from '../ErrorBoundary.vue'

const SATIRLAR = [
  {
    cariHesapAd: 'Alfa Metal A.Ş.',
    stokKodu: 'STK-001',
    stokAd: 'Sac Levha 2mm',
    toplamMiktar: 120,
    sonBirimFiyat: 45.5,
    sonTarih: '2026-01-10'
  },
  {
    cariHesapAd: 'Alfa Metal A.Ş.',
    stokKodu: 'STK-002',
    stokAd: 'Profil 40x40',
    toplamMiktar: 30,
    sonBirimFiyat: 88,
    sonTarih: '2026-01-12'
  },
  {
    cariHesapAd: 'Beta Kimya Ltd.',
    stokKodu: 'STK-010',
    stokAd: 'Solvent 5L',
    toplamMiktar: 5,
    sonBirimFiyat: 210,
    sonTarih: '2025-12-01'
  }
]

const ColumnStub = {
  name: 'Column',
  props: ['field', 'header'],
  template: '<div class="col" />'
}

/**
 * PrimeVue DataTable stub'ı: `rowGroupMode="subheader"` davranışını taklit eder —
 * her grup için `groupheader` slotunu `{ data }` ile çağırır, satırları ise
 * Column `#body` slotlarıyla (yoksa `field` ile) render eder.
 */
const DataTableStub = {
  name: 'DataTable',
  props: [
    'value',
    'rowGroupMode',
    'groupRowsBy',
    'loading',
    'paginator',
    'rows',
    'rowsPerPageOptions',
    'size',
    'stripedRows'
  ],
  setup(props, { slots }) {
    return () => {
      const rows = props.value || []
      const kolonlar = (slots.default ? slots.default() : []).filter(
        (v) => v.type && v.type.name === 'Column'
      )
      const cocuklar = []
      let oncekiGrup
      rows.forEach((row, i) => {
        if (props.rowGroupMode === 'subheader') {
          const grupDegeri = props.groupRowsBy ? row[props.groupRowsBy] : undefined
          if (i === 0 || grupDegeri !== oncekiGrup) {
            cocuklar.push(
              h('div', { class: 'dt-grup' }, slots.groupheader ? slots.groupheader({ data: row, index: i }) : [])
            )
          }
          oncekiGrup = grupDegeri
        }
        const hucreler = kolonlar.map((k) => {
          const body = k.children && k.children.body
          const icerik =
            typeof body === 'function' ? body({ data: row }) : [String(row[k.props && k.props.field] ?? '')]
          return h('div', { class: 'dt-hucre' }, icerik)
        })
        cocuklar.push(h('div', { class: 'dt-satir' }, hucreler))
      })
      if (!rows.length && slots.empty) cocuklar.push(h('div', { class: 'dt-bos' }, slots.empty()))
      return h('div', { class: 'dt' }, cocuklar)
    }
  }
}

const DropdownStub = {
  name: 'Dropdown',
  props: ['modelValue', 'options', 'placeholder', 'showClear'],
  emits: ['update:modelValue'],
  template: `<select class="dd" :value="modelValue" @change="$emit('update:modelValue', $event.target.value || null)">
    <option value="">{{ placeholder }}</option>
    <option v-for="o in options" :key="o" :value="o">{{ o }}</option>
  </select>`
}

const ButtonStub = {
  name: 'Button',
  props: ['label', 'icon', 'size', 'loading'],
  emits: ['click'],
  template: '<button type="button" class="btn" @click="$emit(\'click\')">{{ label }}</button>'
}

const MessageStub = {
  name: 'Message',
  props: ['severity'],
  template: '<div class="msg"><slot /></div>'
}

const EmptyStateStub = {
  name: 'EmptyState',
  props: ['illustrasyon', 'subMessage'],
  template: '<div class="bos-durum">{{ subMessage }}</div>'
}

const BILESENLER = {
  DataTable: DataTableStub,
  Column: ColumnStub,
  Dropdown: DropdownStub,
  Button: ButtonStub,
  Message: MessageStub,
  EmptyState: EmptyStateStub
}

const mountEt = () =>
  mount(RaporTedarikciUrunler, {
    global: {
      plugins: [i18n, ToastService],
      components: BILESENLER
    }
  })

describe('RaporTedarikciUrunler', () => {
  let consoleError

  beforeEach(() => {
    api.tedarikciUrunler.mockReset()
    api.tedarikciUrunler.mockResolvedValue({ data: SATIRLAR })
    i18n.global.locale.value = 'tr'
    consoleError = vi.spyOn(console, 'error').mockImplementation(() => {})
  })

  afterEach(() => {
    consoleError.mockRestore()
  })

  it('tedarikçi ürünlerini yükler, grup başlıklarını ve ürün satırlarını hatasız render eder', async () => {
    const w = mountEt()
    await flushPromises()

    expect(api.tedarikciUrunler).toHaveBeenCalledTimes(1)
    expect(consoleError).not.toHaveBeenCalled()

    const gruplar = w.findAll('.dt-grup').map((g) => g.text())
    expect(gruplar).toHaveLength(2)
    expect(gruplar[0]).toContain('Alfa Metal A.Ş.')
    expect(gruplar[0]).toContain('(Tedarikçi)')
    expect(gruplar[1]).toContain('Beta Kimya Ltd.')
    expect(gruplar[1]).toContain('(Tedarikçi)')

    expect(w.findAll('.dt-satir')).toHaveLength(3)
    const metin = w.text()
    expect(metin).toContain('STK-001')
    expect(metin).toContain('Sac Levha 2mm')
    expect(metin).toContain('STK-010')
    expect(metin).toContain('Solvent 5L')
    w.unmount()
  })

  it('data.cariHesapAd boş olan satırlar için güvenli başlık gösterir', async () => {
    api.tedarikciUrunler.mockResolvedValue({
      data: [{ stokKodu: 'STK-999', stokAd: 'Kimliksiz Ürün', toplamMiktar: 1, sonBirimFiyat: 10, sonTarih: '-' }]
    })
    const w = mountEt()
    await flushPromises()

    expect(consoleError).not.toHaveBeenCalled()
    const grup = w.find('.dt-grup').text()
    expect(grup).toContain('-')
    expect(grup).toContain('(Tedarikçi)')
    w.unmount()
  })

  it('tedarikçi filtresi seçilince yalnız o tedarikçinin satırları kalır', async () => {
    const w = mountEt()
    await flushPromises()

    const dd = w.find('select.dd')
    const secenekler = dd.findAll('option').map((o) => o.text())
    expect(secenekler).toContain('Alfa Metal A.Ş.')
    expect(secenekler).toContain('Beta Kimya Ltd.')

    await dd.setValue('Beta Kimya Ltd.')
    await flushPromises()

    const gruplar = w.findAll('.dt-grup').map((g) => g.text())
    expect(gruplar).toHaveLength(1)
    expect(gruplar[0]).toContain('Beta Kimya Ltd.')

    const satirlar = w.findAll('.dt-satir').map((s) => s.text())
    expect(satirlar).toHaveLength(1)
    expect(satirlar[0]).toContain('STK-010')
    expect(w.text()).not.toContain('STK-001')

    // Filtre temizlenince tüm satırlar geri gelir.
    await dd.setValue('')
    await flushPromises()
    expect(w.findAll('.dt-satir')).toHaveLength(3)
    w.unmount()
  })

  it('veri yokken boş durum gösterir', async () => {
    api.tedarikciUrunler.mockResolvedValue({ data: [] })
    const w = mountEt()
    await flushPromises()

    expect(w.findAll('.dt-satir')).toHaveLength(0)
    expect(w.find('.dt-bos').exists()).toBe(true)
    expect(w.find('.msg').text()).toContain(i18n.global.t('raporlar.henuzAlisFaturasiYok'))
    w.unmount()
  })

  it('API hatasında çökmeden toast bildirimi yapar', async () => {
    api.tedarikciUrunler.mockRejectedValue({ response: { data: { message: 'Sunucu hatası' } } })
    const w = mountEt()
    await flushPromises()

    expect(w.find('.dt-bos').exists()).toBe(true)
    expect(consoleError).not.toHaveBeenCalled()
    w.unmount()
  })

  it('ErrorBoundary içinde render edildiğinde hata ekranı göstermez', async () => {
    const Host = {
      components: { ErrorBoundary, RaporTedarikciUrunler },
      template: '<ErrorBoundary><RaporTedarikciUrunler /></ErrorBoundary>'
    }
    const w = mount(Host, {
      global: { plugins: [i18n, ToastService], components: BILESENLER }
    })
    await flushPromises()

    expect(w.find('.error-boundary').exists()).toBe(false)
    expect(w.find('.tedarikci-grup').exists()).toBe(true)
    expect(w.text()).toContain('Alfa Metal A.Ş.')
    w.unmount()
  })
})
