import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import i18n from '../../i18n.js'
import TeslimatBoardKarti from '../teslimat/TeslimatBoardKarti.vue'

const t = (anahtar) => i18n.global.t(anahtar)

const teslimat = (ek = {}) => ({
  id: 5,
  faturaId: 99,
  faturaNumarasi: 'FTR-2026-0005',
  musteriAdi: 'Yılmaz Ticaret',
  teslimatAdresi: 'Atatürk Cad. No:5 Kadıköy / İstanbul',
  beklenenTeslimTarihi: '2026-11-28',
  driverId: 101,
  driverAd: 'Ali Şoför',
  durum: 'BEKLEMEDE',
  gecikti: false,
  ...ek
})

const kur = (props = {}) => mount(TeslimatBoardKarti, {
  global: { plugins: [i18n] },
  props: { teslimat: teslimat(), ...props }
})

describe('TeslimatBoardKarti', () => {
  it('musteri, fatura, adres, tarih ve soforu gosterir', () => {
    const wrapper = kur()
    const metin = wrapper.text()

    expect(metin).toContain('Yılmaz Ticaret')
    expect(metin).toContain('FTR-2026-0005')
    expect(metin).toContain('Atatürk Cad. No:5')
    expect(metin).toContain('28.11.2026')
    expect(metin).toContain('Ali Şoför')
  })

  it('tarihsiz ve atanmamis teslimatta aciklayici metin gosterir', () => {
    const wrapper = kur({
      teslimat: teslimat({ beklenenTeslimTarihi: null, driverId: null, driverAd: null })
    })

    expect(wrapper.text()).toContain(t('teslimatlar.boardTarihYok'))
    expect(wrapper.text()).toContain(t('teslimatlar.boardSoforYok'))
  })

  it('geciken teslimatta gecikti rozetini gosterir', () => {
    const wrapper = kur({ teslimat: teslimat({ gecikti: true }) })

    expect(wrapper.find('[data-test="teslimat-board-gecikti"]').exists()).toBe(true)
    expect(wrapper.classes()).toContain('board-kart--gecikti')
  })

  it('iptal edilen teslimati sorunlu olarak isaretler', () => {
    const wrapper = kur({ teslimat: teslimat({ durum: 'IPTAL' }) })

    expect(wrapper.find('[data-test="teslimat-board-sorunlu"]').text())
      .toBe(t('teslimatlar.boardSorunlu'))
    expect(wrapper.classes()).toContain('board-kart--iptal')
  })

  it('durum icin dogru sol renk sinifini uygular', () => {
    expect(kur({ teslimat: teslimat({ durum: 'YOLDA' }) }).classes()).toContain('board-kart--yolda')
    expect(kur({ teslimat: teslimat({ durum: 'TESLIM_EDILDI' }) }).classes()).toContain('board-kart--teslim')
    expect(kur().classes()).toContain('board-kart--beklemede')
  })

  it('tiklaninca sec olayini teslimatla yayar', async () => {
    const veri = teslimat()
    const wrapper = kur({ teslimat: veri })

    await wrapper.find('.board-kart-tikla').trigger('click')

    expect(wrapper.emitted('sec')[0]).toEqual([veri])
  })

  it('klavyeyle (Enter) de acilir', async () => {
    const veri = teslimat()
    const wrapper = kur({ teslimat: veri })

    // Gercek <button> Enter'i native olarak click'e cevirir; VTU'da karsiligi click.
    const buton = wrapper.find('button.board-kart-tikla')
    expect(buton.attributes('type')).toBe('button')
    await buton.trigger('click')

    expect(wrapper.emitted('sec')[0]).toEqual([veri])
  })

  it('kart kokunde role=button yok; tiklanabilir alan gercek buton', () => {
    const wrapper = kur()

    expect(wrapper.attributes('role')).toBeUndefined()
    expect(wrapper.attributes('tabindex')).toBeUndefined()
    const butonlar = wrapper.findAll('button')
    expect(butonlar).toHaveLength(1)
    expect(butonlar[0].classes()).toContain('board-kart-tikla')
  })

  it('butonun erisilebilir adi gorunen kritik alanlari kapsar', () => {
    const wrapper = kur()

    const ad = wrapper.find('button.board-kart-tikla').attributes('aria-label')
    expect(ad).toContain('Yılmaz Ticaret')
    expect(ad).toContain('FTR-2026-0005')
    expect(ad).toContain('Atatürk Cad. No:5')
    expect(ad).toContain('Ali Şoför')
    expect(ad).toContain(t('teslimatlar.durumBeklemede'))
  })
})
