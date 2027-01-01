import { describe, it, expect, afterEach } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import { mount } from '@vue/test-utils'
import { nextTick } from 'vue'
import Select from 'primevue/select'
import AppSelect from '../AppSelect.vue'

const SRC = join(process.cwd(), 'src')
const oku = (...parca) => readFileSync(join(SRC, ...parca), 'utf8')

const secenekler = [
  { label: 'Ä°stanbul', value: 'istanbul' },
  { label: 'Ankara', value: 'ankara' },
  { label: 'Ä°zmir', value: 'izmir' }
]

const aciklar = []
const kur = (props = {}, ek = {}) => {
  const w = mount(AppSelect, {
    attachTo: document.body,
    props: { options: secenekler, modelValue: 'istanbul', ...props },
    ...ek
  })
  aciklar.push(w)
  return w
}

/** Paneli acar ve body'ye teleport edilmis secenek elemanlarini dondurur. */
const paneliAc = async (w) => {
  w.findComponent(Select).vm.show()
  await nextTick()
  await nextTick()
  return [...document.body.querySelectorAll('.p-select-option')]
}

const secenekSec = async (eleman) => {
  eleman.dispatchEvent(new MouseEvent('mousedown', { bubbles: true, cancelable: true }))
  await nextTick()
  await nextTick()
}

afterEach(() => {
  aciklar.splice(0).forEach((w) => w.unmount())
  document.body.innerHTML = ''
})

describe('AppSelect.vue', () => {
  it('temel render: secili etiketi gosterir ve app-select sinifini tasir', () => {
    const w = kur()
    expect(w.find('.p-select').classes()).toContain('app-select')
    expect(w.text()).toContain('Ä°stanbul')
  })

  it('secenek secimi update:modelValue ve change olaylarini yayar', async () => {
    const w = kur()
    const seceneklerDom = await paneliAc(w)
    expect(seceneklerDom.length).toBe(3)

    await secenekSec(seceneklerDom[1])

    expect(w.emitted('update:modelValue')).toEqual([['ankara']])
    const change = w.emitted('change')
    expect(change).toBeTruthy()
    expect(change[0][0]).toBe('ankara')
    expect(change[0][1]).toBeInstanceOf(Event)
  })

  it('string/primitive secenek dizisiyle calisir', async () => {
    const w = kur({ options: ['A', 'B', 'C'], modelValue: 'A' })
    expect(w.text()).toContain('A')
    const liste = await paneliAc(w)
    await secenekSec(liste[2])
    expect(w.emitted('update:modelValue')).toEqual([['C']])
  })

  it('optionLabel/optionValue ile farkli alan adlarini destekler', async () => {
    const kullanicilar = [
      { id: 5, ad: 'AyÅŸe YÃ¶netici' },
      { id: 6, ad: 'Mehmet Muhasebe' }
    ]
    const w = kur({
      options: kullanicilar,
      modelValue: 5,
      optionLabel: 'ad',
      optionValue: 'id'
    })
    expect(w.text()).toContain('AyÅŸe YÃ¶netici')

    const liste = await paneliAc(w)
    await secenekSec(liste[1])
    expect(w.emitted('update:modelValue')).toEqual([[6]])
  })

  it('null degerli secenek secilebilir ve model null olarak yayilir', async () => {
    const w = kur({
      options: [
        { label: 'VarsayÄ±lan ÅŸube yok', value: null },
        { label: 'Merkez', value: 2 }
      ],
      modelValue: null
    })
    // Null secenek placeholder'a dusmeden etiketiyle gorunur.
    expect(w.text()).toContain('VarsayÄ±lan ÅŸube yok')

    let liste = await paneliAc(w)
    await secenekSec(liste[1])
    expect(w.emitted('update:modelValue')[0]).toEqual([2])

    await w.setProps({ modelValue: 2 })
    liste = await paneliAc(w)
    await secenekSec(liste[0])
    expect(w.emitted('update:modelValue')[1]).toEqual([null])
  })

  it('placeholder model bosken ve null secenek yokken gorunur', () => {
    const w = kur({ modelValue: null, placeholder: 'SeÃ§iniz' })
    const etiket = w.find('.p-select-label')
    expect(etiket.text()).toContain('SeÃ§iniz')
    expect(etiket.classes()).toContain('p-placeholder')
  })

  it('disabled durumunda kok p-disabled sinifini alir', () => {
    const w = kur({ disabled: true })
    expect(w.find('.p-select').classes()).toContain('p-disabled')
    expect(w.find('.p-select-label').attributes('aria-disabled')).toBe('true')
  })

  it('id ve ariaLabel degerlerini erisilebilir kontrole baglar', () => {
    const w = kur({ id: 'sehir-sec', ariaLabel: 'Åehir' })
    const kontrol = w.find('.p-select-label')
    expect(kontrol.attributes('id')).toBe('sehir-sec')
    expect(kontrol.attributes('aria-label')).toBe('Åehir')
  })

  it('labelId verilirse id yerine o kullanilir', () => {
    const w = kur({ id: 'sehir-sec', labelId: 'sehir-etiket' })
    expect(w.find('.p-select-label').attributes('id')).toBe('sehir-etiket')
  })

  it('invalid durumunda p-invalid sinifi eklenir', () => {
    const w = kur({ invalid: true })
    expect(w.find('.p-select').classes()).toContain('p-invalid')
    expect(w.find('.p-select-label').attributes('aria-invalid')).toBe('true')
  })

  it('showClear ile temizleme null yayar', async () => {
    const w = kur({ showClear: true })
    const temizle = w.find('.p-select-clear-icon')
    expect(temizle.exists()).toBe(true)
    await temizle.trigger('click')
    await nextTick()
    expect(w.emitted('update:modelValue')).toEqual([[null]])
  })

  it('filter acilinca panelde arama kutusu gosterir', async () => {
    const w = kur({ filter: true })
    w.findComponent(Select).vm.show()
    await nextTick()
    await nextTick()
    expect(document.body.querySelector('.p-select-header input')).toBeTruthy()
  })

  it('panel body ye teleport edilir, app-select-panel ve ozel panelClass alir', async () => {
    const w = kur({ panelClass: 'ozel-panel' })
    await paneliAc(w)
    const panel = document.body.querySelector('.p-select-overlay')
    expect(panel).toBeTruthy()
    expect(panel.classList.contains('app-select-panel')).toBe(true)
    expect(panel.classList.contains('ozel-panel')).toBe(true)
    expect(panel.closest('body')).toBe(document.body)
    expect(panel.parentElement.closest('body')).toBe(document.body)
  })

  it('kompakt prop kok elemana app-select--kompakt sinifi ekler', () => {
    const w = kur({ compact: true })
    expect(w.find('.p-select').classes()).toContain('app-select--kompakt')
  })

  it('kaynak sozlesmesi: append-to varsayilani body, panel-class ve tokenli stil', () => {
    const kaynak = oku('components/form/AppSelect.vue')
    expect(kaynak).toContain('append-to')
    expect(kaynak).toMatch(/appendTo:\s*\{\s*type:\s*\[String,\s*Object\],\s*default:\s*'body'/)
    expect(kaynak).toContain('app-select-panel')
    expect(kaynak).toContain('panel-class')
    // Ham renk / ham px font / ham radius yok (design:check kapsami).
    expect(kaynak).not.toMatch(/#[0-9a-fA-F]{3,8}\b/)
    expect(kaynak).not.toMatch(/rgba?\(/)
    expect(kaynak).not.toMatch(/font-size:\s*[0-9]/)
    expect(kaynak).not.toMatch(/border-radius:\s*[0-9]+px/)

    const css = oku('assets/app.css')
    expect(css).toMatch(/\.app-select-panel\.p-select-overlay[\s\S]*?var\(--bg-card\)/)
    expect(css).toMatch(/\.app-select-panel \.p-select-option\.p-select-option-selected[\s\S]*?var\(--accent-soft\)/)
    expect(css).toMatch(/\.app-select\.p-select[\s\S]*?min-height:\s*var\(--dokunma-hedef\)/)
  })
})

