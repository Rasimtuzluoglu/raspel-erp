import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import AppDialog from '../AppDialog.vue'

/**
 * AppDialog — paylasilan diyalog sarmalayicisi.
 *
 * 3 ekran (`Satis`, `Faturalar`, `Teklifler`) bunu kullanir. Degisiklikler
 * varsayilanlari BOZMADAN yapilmalidir; bu testler sozlesmeyi sabitler:
 *   - `visible` / `update:visible` iki yonlu kullanim
 *   - baslik, genislik ve icerik yuksekligi prop'lari
 *   - footer slotu
 *   - Esc ile kapanma kontrolu (`closeOnEscape`)
 *   - ICERIK KAYDIRMASI: once `max-height` veriliyor ama `overflow` yoktu;
 *     icerik kirpiliyordu. Stil kaynaginda `overflow-y: auto` olmali.
 */

import { readFileSync } from 'node:fs'
import { join } from 'node:path'

const DialogStub = {
  name: 'Dialog',
  props: ['visible', 'header', 'modal', 'closable', 'closeOnEscape', 'breakpoints'],
  emits: ['update:visible'],
  template:
    '<div class="p-dialog" :data-visible="String(visible)" :data-closable="String(closable)" :data-esc="String(closeOnEscape)"><div class="p-dialog-header"><slot name="header">{{ header }}</slot></div><div class="p-dialog-content"><slot /></div><div class="p-dialog-footer"><slot name="footer" /></div></div>'
}

const kur = (props = {}, slots = {}) =>
  mount(AppDialog, {
    props: { visible: true, header: 'Başlık', ...props },
    slots,
    global: { stubs: { Dialog: DialogStub, teleport: true } }
  })

describe('AppDialog', () => {
  it('basligi vevarsayilan slotu gosterir', () => {
    const w = kur({}, { default: '<p class="icerik">Merhaba</p>' })
    expect(w.find('.p-dialog-header').text()).toBe('Başlık')
    expect(w.find('.icerik').text()).toBe('Merhaba')
  })

  it('footer slotu yalnizca verilirse render edilir', () => {
    const bos = kur()
    expect(bos.find('.p-dialog-footer button').exists()).toBe(false)

    const dolu = kur({}, { footer: '<button class="kaydet">Kaydet</button>' })
    expect(dolu.find('.p-dialog-footer .kaydet').exists()).toBe(true)
  })

  it('header slotu verilirse prop yerine render edilir', () => {
    const w = kur({ header: 'Prop Baslik' }, { header: '<span class="ozel-baslik">Ozel</span>' })
    expect(w.find('.p-dialog-header .ozel-baslik').text()).toBe('Ozel')
  })

  it('app-dialog class`i ve fallthrough data-test korunur', () => {
    const w = mount(AppDialog, {
      props: { visible: true },
      attrs: { 'data-test': 'test-dialog' },
      global: { stubs: { Dialog: DialogStub, teleport: true } }
    })
    expect(w.find('.p-dialog').classes()).toContain('app-dialog')
    expect(w.find('.p-dialog').attributes('data-test')).toBe('test-dialog')
  })

  it('gorunurluk Dialog bilesenine iletilir', () => {
    expect(kur({ visible: true }).find('.p-dialog').attributes('data-visible')).toBe('true')
    expect(kur({ visible: false }).find('.p-dialog').attributes('data-visible')).toBe('false')
  })

  it('closable ve closeOnEscape prop`lari Dialog`a iletilir', () => {
    const w = kur({ closable: false, closeOnEscape: false })
    expect(w.find('.p-dialog').attributes('data-closable')).toBe('false')
    expect(w.find('.p-dialog').attributes('data-esc')).toBe('false')
  })

  it('varsayilanlar korunur (closable true, Esc true)', () => {
    const w = kur()
    expect(w.find('.p-dialog').attributes('data-closable')).toBe('true')
    expect(w.find('.p-dialog').attributes('data-esc')).toBe('true')
  })

  it('genislik ve icerik yuksekligi stil degiskenine yazilir', () => {
    const w = kur({ width: '1280px', contentMaxHeight: 'min(84vh, 900px)' })
    const stil = w.find('.p-dialog').attributes('style') || ''
    expect(stil).toContain('1280px')
    expect(stil).toContain('--app-dialog-ch')
  })

  it('size -> standart genislik eslemesi (md varsayilan)', () => {
    const boyutlar = { xs: '420px', sm: '520px', md: '680px', lg: '820px', xl: '1040px', full: '96vw' }
    for (const [size, px] of Object.entries(boyutlar)) {
      const stil = kur({ size }).find('.p-dialog').attributes('style') || ''
      expect(stil, size).toContain(px)
    }
    const varsayilan = kur().find('.p-dialog').attributes('style') || ''
    expect(varsayilan).toContain('680px')
  })

  it('width verilirse size`i ezer (geriye uyumluluk)', () => {
    const stil = kur({ size: 'sm', width: '1280px' }).find('.p-dialog').attributes('style') || ''
    expect(stil).toContain('1280px')
    expect(stil).not.toContain('520px')
  })

  it('mobil kirilma noktasi ve maxWidth Dialog`a iletilir', () => {
    const w = kur()
    expect(w.findComponent(DialogStub).props('breakpoints')).toEqual({ '640px': '94vw' })
    const stil = w.find('.p-dialog').attributes('style') || ''
    expect(stil).toContain('96vw')
  })
  it('KRITIK: icerik alani kaydirilabilir (overflow-y: auto)', () => {
    // Once `max-height` verilip `overflow` verilmedigi icin icerik KIRPILIYORDU.
    const kaynak = readFileSync(join(process.cwd(), 'src/components/AppDialog.vue'), 'utf8')
    expect(kaynak).toMatch(/\.p-dialog-content[\s\S]*?overflow-y:\s*auto/)
  })

  it('contentMaxHeight varsayilani `none`; kural teleport nedeniyle GLOBAL yazilir', () => {
    // PrimeVue govdeyi teleport eder ve scope kimligi tasimaz; `:deep()` ile
    // derlenen secici eslesmiyordu (max-height: none). Kural `:global(...)`,
    // varsayilan `none` olmali; boylece mevcut gorunum degismez, prop verilince uygulanir.
    const stil = kur().find('.p-dialog').attributes('style') || ''
    expect(stil).toContain('--app-dialog-ch: none')
    const kaynak = readFileSync(join(process.cwd(), 'src/components/AppDialog.vue'), 'utf8')
    expect(kaynak).toMatch(/:global\(\.app-dialog \.p-dialog-content\)/)
    expect(kaynak).toMatch(/max-height:\s*var\(--app-dialog-ch,\s*none\)/)
    expect(kaynak).not.toMatch(/:deep\(\.p-dialog-content\)/)
  })

  it('contentMaxHeight verilirse stil degiskenine yazilir', () => {
    const stil = kur({ contentMaxHeight: '60vh' }).find('.p-dialog').attributes('style') || ''
    expect(stil).toContain('--app-dialog-ch: 60vh')
  })

  it('update:visible olayi disari aktarilir', async () => {
    const w = kur()
    w.findComponent(DialogStub).vm.$emit('update:visible', false)
    await w.vm.$nextTick()
    expect(w.emitted('update:visible')).toEqual([[false]])
  })
})
