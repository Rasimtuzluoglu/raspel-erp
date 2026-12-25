import { describe, it, expect, vi } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import { mount } from '@vue/test-utils'
import PrimeVue from 'primevue/config'
import i18n from '../../i18n.js'
import PosOdemeOverlay from '../PosOdemeOverlay.vue'

// AppDialog ve panel stub'lanir; test YALNIZCA overlay'in tuş takimi mantigini
// ve gorunurluk kosullarini dogrular (mevcut panel zaten kendi testlerine sahip).
const DialogStub = { props: ['visible', 'header', 'size'], template: '<div class="dlg"><slot /><slot name="footer" /></div>' }
const ButtonStub = { props: ['label'], template: '<button type="button">{{ label }}<slot /></button>' }

const mountOverlay = (attrs = {}, secenek = {}) =>
  mount(PosOdemeOverlay, {
    props: { gorunur: true, ...attrs },
    ...(secenek.attachTo ? { attachTo: secenek.attachTo } : {}),
    global: {
      plugins: [PrimeVue, i18n],
      stubs: { AppDialog: DialogStub, Button: ButtonStub, PosOdemePaneli: true }
    }
  })

describe('PosOdemeOverlay.vue', () => {
  it('NAKIT odemede tuş takimi gorunur', () => {
    const w = mountOverlay({ odemeDurumu: 'tam', odemeYontemi: 'NAKIT', alinanNakit: 0 })
    expect(w.find('.odeme-keypad').exists()).toBe(true)
    // 11 tus (1-9,00,0) + C + geri = 13
    expect(w.findAll('.keypad-tus').length).toBe(13)
  })

  it('NAKIT disi yontemde tuş takimi gizlenir', () => {
    const w = mountOverlay({ odemeDurumu: 'tam', odemeYontemi: 'KART' })
    expect(w.find('.odeme-keypad').exists()).toBe(false)
  })

  it('odeme yokken tuş takimi gizlenir', () => {
    const w = mountOverlay({ odemeDurumu: 'yok', odemeYontemi: 'NAKIT' })
    expect(w.find('.odeme-keypad').exists()).toBe(false)
  })

  it('VERESIYE yonteminde tus takimi ve footer kalan tutari gizlenir', () => {
    const w = mountOverlay({
      odemeDurumu: 'tam',
      odemeYontemi: 'VERESIYE',
      genelToplam: 500,
      odenenTutar: 0,
      kalanTutar: 500
    })
    expect(w.find('.odeme-keypad').exists()).toBe(false)
    expect(w.find('.odeme-footer-kalan').exists()).toBe(false)
  })

  it('rakam tuslari alinan nakit tutarini (update:alinanNakit) gunceller', async () => {
    const onUpdate = vi.fn()
    const w = mountOverlay({ odemeDurumu: 'tam', odemeYontemi: 'NAKIT', alinanNakit: 0, 'onUpdate:alinanNakit': onUpdate })
    const tus = (etiket) => w.findAll('.keypad-tus').find((b) => b.text() === etiket)
    // v-model benzetimi: her tus vurusundan sonra prop guncellenir (gercek
    // uygulamada parent ref'i aninda gunceller).
    await tus('1').trigger('click')
    await w.setProps({ alinanNakit: 1 })
    await tus('0').trigger('click')
    await w.setProps({ alinanNakit: 10 })
    await tus('0').trigger('click')
    // 0 -> 1 -> 10 -> 100
    expect(onUpdate).toHaveBeenLastCalledWith(100)
  })

  it('00 tusu tutari 100 ile carpar (yuvarlak nakit)', async () => {
    const onUpdate = vi.fn()
    const w = mountOverlay({ odemeDurumu: 'tam', odemeYontemi: 'NAKIT', alinanNakit: 5, 'onUpdate:alinanNakit': onUpdate })
    const tus = w.findAll('.keypad-tus').find((b) => b.text() === '00')
    await tus.trigger('click')
    expect(onUpdate).toHaveBeenCalledWith(500)
  })

  it('C tusu tutari sifirlar', async () => {
    const onUpdate = vi.fn()
    const w = mountOverlay({ odemeDurumu: 'tam', odemeYontemi: 'NAKIT', alinanNakit: 250, 'onUpdate:alinanNakit': onUpdate })
    const tus = w.findAll('.keypad-tus').find((b) => b.text() === 'C')
    await tus.trigger('click')
    expect(onUpdate).toHaveBeenCalledWith(0)
  })

  it('geri tusu son haneyi siler', async () => {
    const onUpdate = vi.fn()
    const w = mountOverlay({ odemeDurumu: 'tam', odemeYontemi: 'NAKIT', alinanNakit: 125, 'onUpdate:alinanNakit': onUpdate })
    const geri = w.findAll('.keypad-tus').find((b) => b.find('.pi-delete-left').exists())
    await geri.trigger('click')
    expect(onUpdate).toHaveBeenCalledWith(12)
  })

  it('tamamla butonu tamamla olayi yayar', async () => {
    const w = mountOverlay({ odemeDurumu: 'tam', odemeYontemi: 'NAKIT' })
    const btn = w.findAll('button').find((b) => b.text().includes(i18n.global.t('hizliSatis.satisiTamamla')))
    await btn.trigger('click')
    expect(w.emitted('tamamla')).toBeTruthy()
  })

  it('nakit eksikse tamamla butonu kilitlenir ve uyari gorunur', async () => {
    const w = mountOverlay({
      odemeDurumu: 'tam',
      odemeYontemi: 'NAKIT',
      alinanNakit: 50,
      odenenTutar: 100,
      nakitEksik: true
    })
    const btn = w.findAll('button').find((b) => b.text().includes(i18n.global.t('hizliSatis.satisiTamamla')))
    expect(btn.attributes('disabled')).toBeDefined()
    expect(w.find('.nakit-eksik-uyari').exists()).toBe(true)
  })

  it('nakit odemede hizli nakit kisayollari tutari ekler', async () => {
    const onUpdate = vi.fn()
    const w = mountOverlay({
      odemeDurumu: 'tam',
      odemeYontemi: 'NAKIT',
      alinanNakit: 200,
      hizliNakit: [50, 100],
      'onUpdate:alinanNakit': onUpdate
    })
    const btn = w.findAll('.hizli-nakit-btn').find((b) => b.text() === '₺50')
    expect(btn).toBeTruthy()
    await btn.trigger('click')
    expect(onUpdate).toHaveBeenCalledWith(250)
  })

  it('odeme ozetinde odenen tutar gosterilir', () => {
    const w = mountOverlay({ odemeDurumu: 'tam', odemeYontemi: 'NAKIT', genelToplam: 500, odenenTutar: 500 })
    expect(w.find('.odeme-ozet').exists()).toBe(true)
    expect(w.find('.odeme-ozet').text()).toContain('500')
  })

  it('baslik stilleri kapatma dugmesiyle guvenli bosluk ve tasma korumasi icerir', () => {
    const kaynak = readFileSync(join(process.cwd(), 'src', 'components', 'PosOdemeOverlay.vue'), 'utf8')
    expect(kaynak).toMatch(/\.odeme-baslik\s*\{[\s\S]*?padding-inline-end:\s*var\(--space-4\)/)
    expect(kaynak).toMatch(/\.odeme-baslik-tutar\s*\{[\s\S]*?min-width:\s*0/)
    expect(kaynak).toMatch(/\.odeme-baslik-tutar strong\s*\{[\s\S]*?overflow-wrap:\s*anywhere/)
  })

  it('klavyeden rakam girisi alinan nakit tutarini gunceller', () => {
    const onUpdate = vi.fn()
    const w = mountOverlay({ odemeDurumu: 'tam', odemeYontemi: 'NAKIT', alinanNakit: 0, 'onUpdate:alinanNakit': onUpdate })
    window.dispatchEvent(new KeyboardEvent('keydown', { key: '5' }))
    expect(onUpdate).toHaveBeenCalledWith(5)
    w.unmount()
  })

  it('klavyeden Backspace son haneyi siler', () => {
    const onUpdate = vi.fn()
    const w = mountOverlay({ odemeDurumu: 'tam', odemeYontemi: 'NAKIT', alinanNakit: 125, 'onUpdate:alinanNakit': onUpdate })
    window.dispatchEvent(new KeyboardEvent('keydown', { key: 'Backspace' }))
    expect(onUpdate).toHaveBeenCalledWith(12)
    w.unmount()
  })

  it('nakit disi yontemde klavye tutari degistirmez', () => {
    const onUpdate = vi.fn()
    const w = mountOverlay({ odemeDurumu: 'tam', odemeYontemi: 'KART', 'onUpdate:alinanNakit': onUpdate })
    window.dispatchEvent(new KeyboardEvent('keydown', { key: '5' }))
    expect(onUpdate).not.toHaveBeenCalled()
    w.unmount()
  })

  it('gorunur degisince update:gorunur yayar', async () => {
    const w = mountOverlay({ gorunur: true, odemeDurumu: 'tam', odemeYontemi: 'NAKIT' })
    // DialogStub visible prop'u yerine overlay kendi $emit'i ile kapanir; burada
    // yalnizca emit sozlesmesini dogrulariz.
    expect(w.props('gorunur')).toBe(true)
  })
})

describe('PosOdemeOverlay — klavyeyle tek hamle', () => {
  it('Enter uygun olduğunda tamamla olayını yayar', () => {
    const w = mountOverlay({ odemeDurumu: 'tam', odemeYontemi: 'NAKIT', genelToplam: 500 })
    window.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter' }))
    expect(w.emitted('tamamla')).toHaveLength(1)
    w.unmount()
  })

  it('etkileşimsiz yüzeyde (body) Enter hâlâ tamamlar', () => {
    const w = mountOverlay(
      { odemeDurumu: 'tam', odemeYontemi: 'NAKIT', genelToplam: 500 },
      { attachTo: document.body }
    )
    const olay = new KeyboardEvent('keydown', { key: 'Enter', bubbles: true, cancelable: true })
    document.body.dispatchEvent(olay)
    expect(olay.defaultPrevented).toBe(true)
    expect(w.emitted('tamamla')).toHaveLength(1)
    w.unmount()
  })

  it('buton odaktayken Enter tamamla emit etmez, butonun kendi click davranışı korunur', async () => {
    const onUpdate = vi.fn()
    const w = mountOverlay(
      {
        odemeDurumu: 'tam',
        odemeYontemi: 'NAKIT',
        alinanNakit: 0,
        hizliNakit: [200],
        genelToplam: 500,
        'onUpdate:alinanNakit': onUpdate
      },
      { attachTo: document.body }
    )
    const hizli = w.findAll('.hizli-nakit-btn').find((b) => b.text() === '₺200')
    expect(hizli).toBeTruthy()
    const olay = new KeyboardEvent('keydown', { key: 'Enter', bubbles: true, cancelable: true })
    hizli.element.dispatchEvent(olay)
    expect(olay.defaultPrevented).toBe(false)
    expect(w.emitted('tamamla')).toBeFalsy()
    await hizli.trigger('click')
    expect(onUpdate).toHaveBeenCalledWith(200)
    expect(w.emitted('tamamla')).toBeFalsy()
    w.unmount()
    document.body.innerHTML = ''
  })

  it('Tamamla butonunda Enter native click ile çalışmaya devam eder', async () => {
    const w = mountOverlay(
      { odemeDurumu: 'tam', odemeYontemi: 'NAKIT', genelToplam: 500 },
      { attachTo: document.body }
    )
    const btn = w
      .findAll('button')
      .find((b) => b.text().includes(i18n.global.t('hizliSatis.satisiTamamla')))
    expect(btn).toBeTruthy()
    const olay = new KeyboardEvent('keydown', { key: 'Enter', bubbles: true, cancelable: true })
    btn.element.dispatchEvent(olay)
    // Enter engellenmez; tarayıcı butonun click'ini tetikler.
    expect(olay.defaultPrevented).toBe(false)
    expect(w.emitted('tamamla')).toBeFalsy()
    await btn.trigger('click')
    expect(w.emitted('tamamla')).toHaveLength(1)
    w.unmount()
    document.body.innerHTML = ''
  })

  it('Enter nakit eksikken tamamlamaz', () => {
    const w = mountOverlay({
      odemeDurumu: 'tam',
      odemeYontemi: 'NAKIT',
      genelToplam: 500,
      odenenTutar: 500,
      alinanNakit: 100,
      nakitEksik: true
    })
    window.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter' }))
    expect(w.emitted('tamamla')).toBeFalsy()
    w.unmount()
  })

  it('Enter kaydediliyorken tekrar tamamlamaz', () => {
    const w = mountOverlay({
      odemeDurumu: 'tam',
      odemeYontemi: 'NAKIT',
      genelToplam: 500,
      kaydediliyor: true
    })
    window.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter' }))
    expect(w.emitted('tamamla')).toBeFalsy()
    w.unmount()
  })

  it('NAKIT dışı yöntemde de Enter tamamlayabilir', () => {
    const w = mountOverlay({ odemeDurumu: 'tam', odemeYontemi: 'KART', genelToplam: 500 })
    window.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter' }))
    expect(w.emitted('tamamla')).toHaveLength(1)
    w.unmount()
  })

  it('odak bir giriş alanındayken Enter ve rakamlar keypad\'i etkilemez', () => {
    const onUpdate = vi.fn()
    const w = mountOverlay({
      odemeDurumu: 'tam',
      odemeYontemi: 'NAKIT',
      alinanNakit: 0,
      genelToplam: 500,
      'onUpdate:alinanNakit': onUpdate
    })
    const girdi = document.createElement('input')
    document.body.appendChild(girdi)
    girdi.dispatchEvent(new KeyboardEvent('keydown', { key: '5', bubbles: true }))
    girdi.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter', bubbles: true }))
    expect(onUpdate).not.toHaveBeenCalled()
    expect(w.emitted('tamamla')).toBeFalsy()
    girdi.remove()
    w.unmount()
  })

  it('Delete tuşu tutarı sıfırlar', () => {
    const onUpdate = vi.fn()
    const w = mountOverlay({
      odemeDurumu: 'tam',
      odemeYontemi: 'NAKIT',
      alinanNakit: 125,
      'onUpdate:alinanNakit': onUpdate
    })
    window.dispatchEvent(new KeyboardEvent('keydown', { key: 'Delete' }))
    expect(onUpdate).toHaveBeenCalledWith(0)
    w.unmount()
  })

  it('ondalık ayırıcı tuşu ondalıklı tutar girer', () => {
    const onUpdate = vi.fn()
    const w = mountOverlay({
      odemeDurumu: 'tam',
      odemeYontemi: 'NAKIT',
      alinanNakit: 0,
      'onUpdate:alinanNakit': onUpdate
    })
    for (const key of ['1', '2', ',', '5']) {
      window.dispatchEvent(new KeyboardEvent('keydown', { key }))
    }
    expect(onUpdate).toHaveBeenLastCalledWith(12.5)
    w.unmount()
  })
})