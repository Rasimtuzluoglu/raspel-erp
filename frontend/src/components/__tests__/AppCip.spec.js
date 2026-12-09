import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import AppCip from '../AppCip.vue'

const mountCip = (props = {}, slot = 'Filtre') =>
  mount(AppCip, { props, slots: { default: slot } })

describe('AppCip.vue', () => {
  it('varsayilan olarak durum ciperi render eder ve secili degildir', () => {
    const w = mountCip()
    const btn = w.get('button.app-cip')
    expect(btn.attributes('type')).toBe('button')
    expect(btn.classes()).toContain('app-cip--tur-durum')
    expect(btn.attributes('aria-pressed')).toBe('false')
    expect(w.text()).toContain('Filtre')
  })

  it('secili durumu aria-pressed ile bildirir ve tonu uygular', async () => {
    const w = mountCip({ secili: true, ton: 'vurgu' })
    expect(w.get('button').attributes('aria-pressed')).toBe('true')
    expect(w.get('button').classes()).toContain('app-cip--ton-vurgu')
  })

  it('secili olmayan durum cipi tonu ne olursa olsun notr kalir', () => {
    const w = mountCip({ secili: false, ton: 'tehlike' })
    expect(w.get('button').classes()).toContain('app-cip--ton-notr')
    expect(w.get('button').classes()).not.toContain('app-cip--ton-tehlike')
  })

  it('filtre cipi tonunu her zaman tasir ve aria-pressed alir', () => {
    const w = mountCip({ tur: 'filtre', ton: 'vurgu', secili: true })
    expect(w.get('button').classes()).toContain('app-cip--tur-filtre')
    expect(w.get('button').classes()).toContain('app-cip--ton-vurgu')
    expect(w.get('button').attributes('aria-pressed')).toBe('true')
  })

  it('aksiyon cipi aria-pressed tasimaz ve tikla olayi yayar', async () => {
    const w = mountCip({ tur: 'aksiyon', ton: 'vurgu' }, 'Ekle')
    const btn = w.get('button')
    expect(btn.attributes('aria-pressed')).toBeUndefined()
    await btn.trigger('click')
    expect(w.emitted('tikla')).toHaveLength(1)
  })

  it('kaldirilabilir cip kaldir olayi yayar ve aria-label kullanir', async () => {
    const w = mountCip(
      { tur: 'filtre', ton: 'vurgu', secili: true, kaldirilabilir: true, kaldirEtiketi: 'Müşteri — filtreyi kaldır' },
      'Müşteri'
    )
    const btn = w.get('button')
    expect(btn.classes()).toContain('app-cip--kaldirilabilir')
    expect(btn.attributes('aria-label')).toBe('Müşteri — filtreyi kaldır')
    expect(btn.find('.pi-times').exists()).toBe(true)
    await btn.trigger('click')
    expect(w.emitted('kaldir')).toHaveLength(1)
    expect(w.emitted('tikla')).toBeUndefined()
  })

  it('ikon prop verilirse PrimeIcons sinifi ile render edilir', () => {
    const w = mountCip({ ikon: 'pi pi-check-circle' })
    const ikon = w.get('.app-cip-ikon')
    expect(ikon.classes()).toEqual(expect.arrayContaining(['pi', 'pi-check-circle']))
    expect(ikon.attributes('aria-hidden')).toBe('true')
  })

  it('boyut sinifi uygulanir', () => {
    expect(mountCip({ boyut: 'md' }).get('button').classes()).toContain('app-cip--boyut-md')
    expect(mountCip({ boyut: 'sm' }).get('button').classes()).toContain('app-cip--boyut-sm')
  })

  it('ayni anda hem aksiyon hem kaldirilabilir olursa kaldirma onceliklidir', async () => {
    const w = mountCip({ tur: 'aksiyon', kaldirilabilir: true }, 'Sil')
    await w.get('button').trigger('click')
    expect(w.emitted('kaldir')).toHaveLength(1)
    expect(w.emitted('tikla')).toBeUndefined()
  })
})
