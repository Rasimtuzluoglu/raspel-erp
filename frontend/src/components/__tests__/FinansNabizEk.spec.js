import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import i18n from '../../i18n.js'
import { formatPara } from '../../utils/format.js'
import FinansNabizEk from '../dashboard/kokpit/FinansNabizEk.vue'

const mountEk = (props = {}) => mount(FinansNabizEk, {
  global: { plugins: [i18n] },
  props: {
    nakit: { kasa: 20000, banka: 80000, toplam: 100000 },
    alacakVerecek: { net: 40000, tahsilatOrani: 70, alacakToplam: 60000, verecekToplam: 20000 },
    paraBirimi: 'TRY',
    ...props
  }
})

const t = (anahtar) => i18n.global.t(anahtar)

describe('FinansNabizEk', () => {
  it('veri yokken hicbir sey render etmez', () => {
    expect(mountEk({ nakit: null, alacakVerecek: null }).find('[data-test="finans-nabiz-ek"]').exists()).toBe(false)
    // Bos nesneler de anlamli veri tasimaz; kart bos serit gostermez.
    expect(mountEk({ nakit: {}, alacakVerecek: {} }).find('[data-test="finans-nabiz-ek"]').exists()).toBe(false)
  })

  it('kasa/banka dagilimini orana gore yigar ve tutarlari yazar', () => {
    const wrapper = mountEk()
    const hucre = wrapper.find('[data-test="finans-ek-dagilim"]')
    expect(hucre.exists()).toBe(true)
    expect(hucre.text()).toContain(t('dashboard.kokpitKasaBanka'))

    const kasa = hucre.find('.finans-ek-bar-kasa')
    const banka = hucre.find('.finans-ek-bar-banka')
    expect(kasa.attributes('style')).toContain('width: 20%')
    expect(banka.attributes('style')).toContain('width: 80%')

    const metin = hucre.text()
    expect(metin).toContain(t('dashboard.kokpitNakitKasa'))
    expect(metin).toContain(t('dashboard.kokpitNakitBanka'))
    expect(metin).toContain(formatPara(20000, 'TRY'))
    expect(metin).toContain(formatPara(80000, 'TRY'))

    // Cubuk gorsel; erisilebilir ozet aria-label ile verilir.
    const bar = hucre.find('.finans-ek-bar')
    expect(bar.attributes('role')).toBe('img')
    expect(bar.attributes('aria-label')).toContain(formatPara(20000, 'TRY'))
    expect(bar.attributes('aria-label')).toContain('20%')
    expect(bar.attributes('aria-label')).toContain('80%')
  })

  it('toplam sifirken bolme yapmaz ve gecerli genislik uretir', () => {
    const wrapper = mountEk({ nakit: { kasa: 0, banka: 0, toplam: 0 } })
    const hucre = wrapper.find('[data-test="finans-ek-dagilim"]')
    expect(hucre.exists()).toBe(true)
    const kasa = hucre.find('.finans-ek-bar-kasa').attributes('style')
    const banka = hucre.find('.finans-ek-bar-banka').attributes('style')
    expect(kasa).toContain('width: 0%')
    expect(banka).toContain('width: 0%')
    expect(kasa).not.toContain('NaN')
    expect(banka).not.toContain('NaN')
    expect(hucre.text()).toContain(formatPara(0, 'TRY'))
  })

  it('negatif bakiye cubugu bozmaz; negatif pay sifir kabul edilir', () => {
    const wrapper = mountEk({ nakit: { kasa: -5000, banka: 10000 } })
    const hucre = wrapper.find('[data-test="finans-ek-dagilim"]')
    expect(hucre.find('.finans-ek-bar-kasa').attributes('style')).toContain('width: 0%')
    expect(hucre.find('.finans-ek-bar-banka').attributes('style')).toContain('width: 100%')
    expect(hucre.text()).toContain(formatPara(-5000, 'TRY'))
  })

  it('tahsilat oranini yuzde olarak gosterir ve 0-100 araligina kisitlar', () => {
    const wrapper = mountEk({ alacakVerecek: { net: 0, tahsilatOrani: 70 } })
    const hucre = wrapper.find('[data-test="finans-ek-tahsilat"]')
    expect(hucre.exists()).toBe(true)
    expect(hucre.text()).toContain(t('dashboard.kokpitAlacakVerecekTahsilatOrani'))
    expect(hucre.find('[data-test="finans-ek-tahsilat-deger"]').text()).toBe('70%')

    const ilerleme = hucre.find('.finans-ek-ilerleme')
    expect(ilerleme.attributes('role')).toBe('progressbar')
    expect(ilerleme.attributes('aria-valuemin')).toBe('0')
    expect(ilerleme.attributes('aria-valuemax')).toBe('100')
    expect(ilerleme.attributes('aria-valuenow')).toBe('70')
    expect(hucre.find('.finans-ek-ilerleme-dolgu').attributes('style')).toContain('width: 70%')

    const ust = mountEk({ alacakVerecek: { net: 0, tahsilatOrani: 150 } })
    const ustHucre = ust.find('[data-test="finans-ek-tahsilat"]')
    expect(ustHucre.find('[data-test="finans-ek-tahsilat-deger"]').text()).toBe('100%')
    expect(ustHucre.find('.finans-ek-ilerleme-dolgu').attributes('style')).toContain('width: 100%')
    expect(ustHucre.find('.finans-ek-ilerleme').attributes('aria-valuenow')).toBe('100')

    const alt = mountEk({ alacakVerecek: { net: 0, tahsilatOrani: -20 } })
    expect(alt.find('[data-test="finans-ek-tahsilat-deger"]').text()).toBe('0%')
  })

  it('tahsilat orani yoksa hucrede tire gosterir ve cubugu bos tutar', () => {
    for (const oran of [null, undefined]) {
      const wrapper = mountEk({ alacakVerecek: { net: 1000, tahsilatOrani: oran } })
      const hucre = wrapper.find('[data-test="finans-ek-tahsilat"]')
      expect(hucre.exists()).toBe(true)
      expect(hucre.find('[data-test="finans-ek-tahsilat-deger"]').text()).toBe('—')
      expect(hucre.find('.finans-ek-ilerleme-dolgu').attributes('style')).toContain('width: 0%')
      expect(hucre.find('.finans-ek-ilerleme').attributes('aria-valuenow')).toBeUndefined()
    }
  })

  it('cari net bakiyeyi para birimiyle yazar, isareti tone yansitir', () => {
    const pozitif = mountEk({ alacakVerecek: { net: 40000, tahsilatOrani: 70 } })
    const pozitifDeger = pozitif.find('[data-test="finans-ek-net-deger"]')
    expect(pozitifDeger.text()).toBe(formatPara(40000, 'TRY'))
    expect(pozitifDeger.classes()).toContain('finans-ek-deger--pozitif')

    const negatif = mountEk({ alacakVerecek: { net: -12500, tahsilatOrani: 70 } })
    const negatifDeger = negatif.find('[data-test="finans-ek-net-deger"]')
    expect(negatifDeger.text()).toBe(formatPara(-12500, 'TRY'))
    expect(negatifDeger.classes()).toContain('finans-ek-deger--negatif')

    const notr = mountEk({ alacakVerecek: { net: 0, tahsilatOrani: 70 } })
    const notrDeger = notr.find('[data-test="finans-ek-net-deger"]')
    expect(notrDeger.classes()).not.toContain('finans-ek-deger--negatif')
    expect(notrDeger.classes()).not.toContain('finans-ek-deger--pozitif')
  })

  it('net alani yoksa alacak - verecek farkini kullanir', () => {
    const wrapper = mountEk({ alacakVerecek: { alacakToplam: 60000, verecekToplam: 20000, tahsilatOrani: 70 } })
    expect(wrapper.find('[data-test="finans-ek-net-deger"]').text()).toBe(formatPara(40000, 'TRY'))

    const eksik = mountEk({ alacakVerecek: { alacakToplam: 60000, tahsilatOrani: 70 } })
    expect(eksik.find('[data-test="finans-ek-net"]').exists()).toBe(false)
    expect(eksik.find('[data-test="finans-ek-tahsilat"]').exists()).toBe(true)
  })

  it('para birimini tutarlara yansitir', () => {
    const wrapper = mountEk({ paraBirimi: 'USD' })
    expect(wrapper.find('[data-test="finans-ek-dagilim"]').text()).toContain('$')
    expect(wrapper.find('[data-test="finans-ek-net-deger"]').text()).toContain('$')
  })

  it('yalniz nakit veya yalniz cari verisi varsa yalniz ilgili hucreleri gosterir', () => {
    const sadeceNakit = mountEk({ alacakVerecek: null })
    expect(sadeceNakit.find('[data-test="finans-ek-dagilim"]').exists()).toBe(true)
    expect(sadeceNakit.find('[data-test="finans-ek-tahsilat"]').exists()).toBe(false)
    expect(sadeceNakit.find('[data-test="finans-ek-net"]').exists()).toBe(false)

    const sadeceCari = mountEk({ nakit: null })
    expect(sadeceCari.find('[data-test="finans-ek-dagilim"]').exists()).toBe(false)
    expect(sadeceCari.find('[data-test="finans-ek-tahsilat"]').exists()).toBe(true)
    expect(sadeceCari.find('[data-test="finans-ek-net"]').exists()).toBe(true)
  })

  it('serit bolumu ust cizgiyle ayrilir, kalan yuksekligi doldurur ve token-only stillenir', () => {
    const wrapper = mountEk()
    const section = wrapper.find('[data-test="finans-nabiz-ek"]')
    expect(section.exists()).toBe(true)
    expect(section.attributes('aria-label')).toBe(t('dashboard.kokpitFinansOzetEk'))

    const kaynak = readFileSync(
      join(process.cwd(), 'src/components/dashboard/kokpit/FinansNabizEk.vue'),
      'utf8'
    )
    const stil = kaynak.slice(kaynak.indexOf('<style'))
    expect(stil).toMatch(/\.finans-ek\s*\{[^}]*flex:\s*1 1 auto/)
    expect(stil).toMatch(/\.finans-ek\s*\{[^}]*border-top:\s*1px solid var\(--line-hairline, var\(--border\)\)/)
    expect(stil).not.toMatch(/#[0-9a-fA-F]{3,8}\b/)
    expect(stil).not.toMatch(/rgba?\(/)
    expect(stil).not.toMatch(/font-size:\s*\d/)
    expect(stil).not.toMatch(/border-radius:\s*\d+px/)
  })
})
