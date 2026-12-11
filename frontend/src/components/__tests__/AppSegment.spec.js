import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import PrimeVue from 'primevue/config'
import ToggleButton from 'primevue/togglebutton'
import AppSegment from '../AppSegment.vue'

const secenekler = [
  { value: 'ai', label: 'AI Asistan', kisa: 'AI' },
  { value: 'ekip', label: 'Ekip Sohbeti', kisa: 'Ekip' }
]

const kur = (props = {}) =>
  mount(AppSegment, {
    props: { options: secenekler, modelValue: 'ai', ...props },
    global: { plugins: [PrimeVue] }
  })

describe('AppSegment.vue', () => {
  it('her secenek icin bir toggle butonu render eder', () => {
    const w = kur()
    const butonlar = w.findAll('button')
    expect(butonlar).toHaveLength(2)
    expect(w.get('.app-segment').attributes('role')).toBe('group')
  })

  it('secili segmente aria-pressed=true verir', () => {
    const w = kur()
    const butonlar = w.findAll('button')
    expect(butonlar[0].attributes('aria-pressed')).toBe('true')
    expect(butonlar[1].attributes('aria-pressed')).toBe('false')
  })

  it('tiklama update:modelValue yayar', async () => {
    const w = kur()
    await w.findAll('button')[1].trigger('click')
    expect(w.emitted('update:modelValue')).toEqual([['ekip']])
  })

  it('varsayilan olarak aktif segmente tiklamak secimi bozmaz (allowEmpty=false)', async () => {
    const w = kur()
    await w.findAll('button')[0].trigger('click')
    expect(w.emitted('update:modelValue')).toBeUndefined()
  })

  it('allowEmpty=true iken aktif segmente tiklamak secimi temizler', async () => {
    const w = kur({ allowEmpty: true })
    await w.findAll('button')[0].trigger('click')
    expect(w.emitted('update:modelValue')).toEqual([[null]])
  })

  it('PrimeVue change olayini oldugu gibi iletir', async () => {
    const w = kur()
    await w.findAll('button')[1].trigger('click')
    const olaylar = w.emitted('change')
    expect(olaylar).toHaveLength(1)
    expect(olaylar[0][0]).toMatchObject({ value: 'ekip' })
  })

  it('sm varsayilan olcek, md icin olcek propu gonderilmez', () => {
    expect(kur().findComponent(ToggleButton).props('size')).toBe('small')
    expect(kur({ boyut: 'md' }).findComponent(ToggleButton).props('size')).toBeNull()
  })

  it('ariaEtiketi kok elemana (role=group) yazilir', () => {
    const w = kur({ ariaEtiketi: 'Sohbet modu' })
    expect(w.get('[role="group"]').attributes('aria-label')).toBe('Sohbet modu')
  })

  it('ariaEtiketi verilmezse aria-label yazilmaz', () => {
    expect(kur().get('[role="group"]').attributes('aria-label')).toBeUndefined()
  })

  it('kisa etiketi DOM da tutar ve gizli isaretler', () => {
    const w = kur()
    const kisa = w.findAll('.segment-etiket--kisa')
    expect(kisa).toHaveLength(2)
    expect(kisa[0].text()).toBe('AI')
    expect(kisa[0].attributes('aria-hidden')).toBe('true')
    // Uzun ad erisilebilir ad olarak agacta kalir.
    expect(w.findAll('.segment-etiket--uzun')[0].text()).toBe('AI Asistan')
  })

  it('kisa etiket yoksa dar ekran sinifi ve kisa etiket uretilmez', () => {
    const w = kur({ options: [{ value: 'kanban', label: 'Kanban' }, { value: 'tablo', label: 'Tablo' }] })
    expect(w.get('.app-segment').classes()).not.toContain('app-segment--kisa-var')
    expect(w.find('.segment-etiket--kisa').exists()).toBe(false)
  })

  it('kisa etiket varsa dar ekran sinifi eklenir', () => {
    expect(kur().get('.app-segment').classes()).toContain('app-segment--kisa-var')
  })

  it('tamGenislik sinifi eklenir', () => {
    expect(kur().get('.app-segment').classes()).not.toContain('app-segment--tam')
    expect(kur({ tamGenislik: true }).get('.app-segment').classes()).toContain('app-segment--tam')
  })

  it('opsiyonel ikonu PrimeIcons sinifiyla ve aria-hidden ile render eder', () => {
    const w = kur({
      options: [{ value: 'a', label: 'Bir', icon: 'pi pi-chart-bar' }]
    })
    const ikon = w.get('.segment-etiket--uzun .pi')
    expect(ikon.classes()).toEqual(expect.arrayContaining(['pi', 'pi-chart-bar']))
    expect(ikon.attributes('aria-hidden')).toBe('true')
  })

  it('boolean degerli secenekleri de dogru eslestirir', () => {
    const w = kur({
      options: [
        { value: true, label: 'Fiyatli' },
        { value: false, label: 'Fiyatsiz' }
      ],
      modelValue: false
    })
    const butonlar = w.findAll('button')
    expect(butonlar[0].attributes('aria-pressed')).toBe('false')
    expect(butonlar[1].attributes('aria-pressed')).toBe('true')
  })
})
