import { describe, it, expect, afterEach } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import { mount } from '@vue/test-utils'
import DatePicker from 'primevue/datepicker'
import AppDatePicker from '../AppDatePicker.vue'

const SRC = join(process.cwd(), 'src')
const oku = (...parca) => readFileSync(join(SRC, ...parca), 'utf8')

const aciklar = []
const kur = (props = {}) => {
  const w = mount(AppDatePicker, { attachTo: document.body, props: { ...props } })
  aciklar.push(w)
  return w
}

afterEach(() => {
  aciklar.splice(0).forEach((w) => w.unmount())
  document.body.innerHTML = ''
})

describe('AppDatePicker.vue', () => {
  it('yyyy-MM-dd model degerini yerel saat diliminde Date e cevirir (UTC kaymasi yok)', () => {
    const w = kur({ modelValue: '2026-03-09' })
    const tarih = w.findComponent(DatePicker).props('modelValue')
    expect(tarih).toBeInstanceOf(Date)
    expect(tarih.getFullYear()).toBe(2026)
    expect(tarih.getMonth()).toBe(2)
    expect(tarih.getDate()).toBe(9)
    expect(tarih.getHours()).toBe(0)
  })

  it('Date secilince Date degil ISO string yayar', async () => {
    const w = kur({ modelValue: '2026-03-09' })
    w.findComponent(DatePicker).vm.$emit('update:modelValue', new Date(2026, 2, 9))
    await w.vm.$nextTick()
    expect(w.emitted('update:modelValue')).toEqual([['2026-03-09']])
    expect(w.emitted('change')).toEqual([['2026-03-09']])
  })

  it('mode=datetime saat/dakikayi korur ve yyyy-MM-ddTHH:mm yayar', async () => {
    const w = kur({ modelValue: '2026-03-09T14:05', mode: 'datetime' })
    const dp = w.findComponent(DatePicker)
    expect(dp.props('showTime')).toBe(true)
    expect(dp.props('hourFormat')).toBe('24')
    const tarih = dp.props('modelValue')
    expect(tarih.getHours()).toBe(14)
    expect(tarih.getMinutes()).toBe(5)

    dp.vm.$emit('update:modelValue', new Date(2026, 2, 9, 14, 5))
    await w.vm.$nextTick()
    expect(w.emitted('update:modelValue')).toEqual([['2026-03-09T14:05']])
  })

  it('showTime propu tek basina da datetime modunu acar', async () => {
    const w = kur({ modelValue: '2026-03-09T08:30', showTime: true })
    expect(w.findComponent(DatePicker).props('showTime')).toBe(true)
    w.findComponent(DatePicker).vm.$emit('update:modelValue', new Date(2026, 2, 9, 8, 30))
    await w.vm.$nextTick()
    expect(w.emitted('update:modelValue')).toEqual([['2026-03-09T08:30']])
  })

  it('datetime modelinde saniyeli giris dakikaya indirgenir', async () => {
    const w = kur({ modelValue: '2026-03-09T14:05:30', mode: 'datetime' })
    const tarih = w.findComponent(DatePicker).props('modelValue')
    expect(tarih.getHours()).toBe(14)
    expect(tarih.getMinutes()).toBe(5)
  })

  it('bos deger null olarak DatePicker a gider, temizlenince "" yayilir', async () => {
    const w = kur({ modelValue: '' })
    const dp = w.findComponent(DatePicker)
    expect(dp.props('modelValue')).toBeNull()

    dp.vm.$emit('update:modelValue', null)
    await w.vm.$nextTick()
    expect(w.emitted('update:modelValue')).toEqual([['']])
  })

  it('gecersiz/model bos string DatePicker a null gider', () => {
    expect(kur({ modelValue: null }).findComponent(DatePicker).props('modelValue')).toBeNull()
    expect(kur({ modelValue: 'gecersiz' }).findComponent(DatePicker).props('modelValue')).toBeNull()
  })

  it('v-model dongusu: secilen tarih ISO string olarak geri yazilir, bosaltilinca ""', async () => {
    const w = kur({ modelValue: '2026-05-04' })
    const dp = w.findComponent(DatePicker)
    dp.vm.$emit('update:modelValue', new Date(2026, 4, 6))
    await w.vm.$nextTick()
    await w.setProps({ modelValue: '2026-05-04' })
    dp.vm.$emit('update:modelValue', null)
    await w.vm.$nextTick()
    expect(w.emitted('update:modelValue')).toEqual([['2026-05-06'], ['']])
  })

  it('datetime modunda saat/dakika korunur ve bos deger "" olur', async () => {
    const w = kur({ modelValue: '2026-03-09T23:45', mode: 'datetime' })
    const dp = w.findComponent(DatePicker)
    dp.vm.$emit('update:modelValue', new Date(2026, 2, 9, 23, 45))
    await w.vm.$nextTick()
    dp.vm.$emit('update:modelValue', null)
    await w.vm.$nextTick()
    expect(w.emitted('update:modelValue')).toEqual([['2026-03-09T23:45'], ['']])
  })

  it('min/max ISO stringlerini yerel Date e cevirip aktarir', () => {
    const w = kur({ min: '2026-01-01', max: '2026-12-31' })
    const dp = w.findComponent(DatePicker)
    expect(dp.props('minDate')).toBeInstanceOf(Date)
    expect(dp.props('minDate').getFullYear()).toBe(2026)
    expect(dp.props('minDate').getMonth()).toBe(0)
    expect(dp.props('minDate').getDate()).toBe(1)
    expect(dp.props('maxDate').getMonth()).toBe(11)
    expect(dp.props('maxDate').getDate()).toBe(31)
  })

  it('tarih bicimi varsayilan dd.mm.yy ve diger prop lar aktarilir', () => {
    const w = kur({
      id: 'dogum-tarihi',
      ariaLabel: 'DoÄŸum tarihi',
      placeholder: 'gg.aa.yyyy',
      disabled: true,
      invalid: true,
      showClear: true
    })
    const dp = w.findComponent(DatePicker)
    expect(dp.props('dateFormat')).toBe('dd.mm.yy')
    expect(dp.props('inputId')).toBe('dogum-tarihi')
    expect(dp.props('ariaLabel')).toBe('DoÄŸum tarihi')
    expect(dp.props('placeholder')).toBe('gg.aa.yyyy')
    expect(dp.props('disabled')).toBe(true)
    expect(dp.props('invalid')).toBe(true)
    expect(dp.props('showClear')).toBe(true)
    expect(dp.props('showIcon')).toBe(true)
  })

  it('panel app-datepicker-panel sinifini alir ve body ye eklenir', async () => {
    const w = kur({ modelValue: '2026-03-09', panelClass: 'ozel-panel' })
    const dp = w.findComponent(DatePicker)
    const panelClass = dp.props('panelClass')
    expect(panelClass).toContain('app-datepicker-panel')
    expect(panelClass).toContain('ozel-panel')
    expect(dp.props('appendTo')).toBe('body')
  })

  it('kaynak sozlesmesi: append-to body, panel-class ve tokenli stil (ham deger yok)', () => {
    const kaynak = oku('components/form/AppDatePicker.vue')
    expect(kaynak).toContain('append-to')
    expect(kaynak).toContain('panel-class')
    expect(kaynak).toContain('app-datepicker-panel')
    expect(kaynak).toContain('hour-format="24"')
    expect(kaynak).not.toMatch(/#[0-9a-fA-F]{3,8}\b/)
    expect(kaynak).not.toMatch(/rgba?\(/)
    expect(kaynak).not.toMatch(/font-size:\s*[0-9]/)
    expect(kaynak).not.toMatch(/border-radius:\s*[0-9]+px/)

    const css = oku('assets/app.css')
    expect(css).toMatch(/\.app-datepicker-panel[\s\S]*?var\(--bg-card\)/)
  })

  it('app.css DatePicker tek yuzey sozlesmesi: dis cerceve kok, ic input seffaf', () => {
    const css = oku('assets/app.css')
    const bas = css.indexOf('/* --- DatePicker tetikleyicisi (tek yuzey)')
    const son = css.indexOf('/* --- DatePicker paneli --- */')
    expect(bas).toBeGreaterThan(-1)
    expect(son).toBeGreaterThan(bas)
    const blok = css.slice(bas, son)

    // Dis kok: .app-datepicker sinifina bagimli olmadan tum DatePicker'lar icin tek cerceve.
    expect(blok).toMatch(
      /\.p-datepicker:not\(\.p-datepicker-panel\)\s*\{[^}]*background:\s*var\(--bg-card\)\s*!important/
    )
    expect(blok).toMatch(
      /\.p-datepicker:not\(\.p-datepicker-panel\)\s*\{[^}]*border:\s*1px solid var\(--border\)\s*!important/
    )
    expect(blok).toMatch(
      /\.p-datepicker:not\(\.p-datepicker-panel\)\s*\{[^}]*border-radius:\s*var\(--radius-md\)\s*!important/
    )
    expect(blok).toMatch(
      /\.p-datepicker:not\(\.p-datepicker-panel\)\s*\{[^}]*min-height:\s*var\(--dokunma-hedef\)\s*!important/
    )
    expect(blok).toMatch(
      /\.p-datepicker:not\(\.p-datepicker-panel\):focus-within\s*\{[^}]*border-color:\s*var\(--accent\)/
    )

    // Ic input: ayri beyaz kutu/cerceve/golge yok.
    const inputBlok = blok.slice(
      blok.indexOf('.p-datepicker-input'),
      blok.indexOf('.p-datepicker-input::placeholder')
    )
    expect(inputBlok).toMatch(/background:\s*transparent\s*!important/)
    expect(inputBlok).toMatch(/border:\s*0\s*!important/)
    expect(inputBlok).toMatch(/border-radius:\s*0\s*!important/)
    expect(inputBlok).toMatch(/box-shadow:\s*none\s*!important/)
    expect(inputBlok).toMatch(/padding:\s*0 var\(--space-5\)\s*!important/)
    expect(inputBlok).toMatch(/text-align:\s*left\s*!important/)

    // Sag tetikleyici kendi ayirici alaninda; ikinci cerceve yok.
    expect(blok).toMatch(
      /\.p-datepicker-dropdown\s*\{[^}]*border:\s*0\s*!important[^}]*border-left:\s*1px solid var\(--border\)\s*!important/
    )

    // Kural blogu ham renk icermez (yalnizca tokenlar).
    expect(blok).not.toMatch(/#[0-9a-fA-F]{3,8}\b/)
    expect(blok).not.toMatch(/rgba?\(/)
  })

  it('FaturaFormEkrani tarih alanlari AppDatePicker kullanir (dogrudan DatePicker yok)', () => {
    const kaynak = oku('views/FaturaFormEkrani.vue')
    expect(kaynak).not.toMatch(/<DatePicker[\s>]/)
    expect(kaynak).toContain('id="faturaTarih"')
    expect(kaynak).toContain('id="faturaBeklenenTeslim"')
    expect(kaynak).toContain('data-test="fatura-tarih"')
    expect(kaynak).toContain("import AppDatePicker from '../components/form/AppDatePicker.vue'")
  })
})

