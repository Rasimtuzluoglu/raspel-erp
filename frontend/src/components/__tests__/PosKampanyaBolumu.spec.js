import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import PosKampanyaBolumu from '../PosKampanyaBolumu.vue'
import i18n from '../../i18n.js'

const kur = (props = {}) =>
  mount(PosKampanyaBolumu, {
    props: {
      gorunur: true,
      kuponKodu: '',
      hediyeCekiKodu: '',
      kampanyalar: [],
      kuponSonuc: null,
      hediyeCekiSonuc: null,
      onizlemeDurumu: 'bos',
      ...props
    },
    global: { plugins: [i18n] }
  })

describe('PosKampanyaBolumu — girisler', () => {
  it('kupon ve hediye ceki girdileri etiketleriyle baglidir', () => {
    const w = kur()
    const girdiler = w.findAll('.kampanya-girdi')
    expect(girdiler).toHaveLength(2)
    for (const girdi of girdiler) {
      const id = girdi.attributes('id')
      expect(id).toBeTruthy()
      expect(w.find(`label[for="${id}"]`).exists()).toBe(true)
      expect(girdi.attributes('autocomplete')).toBe('off')
      expect(girdi.attributes('maxlength')).toBe('50')
    }
  })

  it('girdi degisimleri ve uygula/temizle olaylarini yayar', async () => {
    const w = kur({ kuponKodu: 'A1', hediyeCekiKodu: 'C1' })
    const girdiler = w.findAll('.kampanya-girdi')
    await girdiler[0].setValue('YENI')
    expect(w.emitted('update:kuponKodu')).toEqual([['YENI']])
    await girdiler[1].setValue('CEK9')
    expect(w.emitted('update:hediyeCekiKodu')).toEqual([['CEK9']])

    await w.findAll('.kampanya-uygula-btn')[0].trigger('click')
    expect(w.emitted('kupon-uygula')).toBeTruthy()
    await w.findAll('.kampanya-uygula-btn')[1].trigger('click')
    expect(w.emitted('hediye-ceki-uygula')).toBeTruthy()

    const temizle = w.findAll('.kampanya-temizle-btn')
    expect(temizle).toHaveLength(2)
    await temizle[0].trigger('click')
    await temizle[1].trigger('click')
    expect(w.emitted('kupon-temizle')).toBeTruthy()
    expect(w.emitted('hediye-ceki-temizle')).toBeTruthy()
  })

  it('Enter tusu uygulama olaylarini tetikler', async () => {
    const w = kur()
    const girdiler = w.findAll('.kampanya-girdi')
    await girdiler[0].trigger('keydown.enter')
    await girdiler[1].trigger('keydown.enter')
    expect(w.emitted('kupon-uygula')).toBeTruthy()
    expect(w.emitted('hediye-ceki-uygula')).toBeTruthy()
  })

  it('kod bosken temizle dugmesi gorunmez', () => {
    const w = kur()
    expect(w.findAll('.kampanya-temizle-btn')).toHaveLength(0)
  })

  it('gorunur false iken render edilmez', () => {
    const w = kur({ gorunur: false })
    expect(w.find('.kampanya-bolumu').exists()).toBe(false)
  })
})

describe('PosKampanyaBolumu — durum mesajlari', () => {
  const mesaj = (w) => w.find('.kampanya-durum').text()

  it('gecerli ve uygulanmis kupon basari mesaji verir', () => {
    const w = kur({
      kuponKodu: 'K1',
      onizlemeDurumu: 'hazir',
      kuponSonuc: { kod: 'K1', gecerli: true, uygulandi: true }
    })
    expect(w.find('.kampanya-durum').classes()).toContain('durum-basari')
    expect(mesaj(w)).toBe(i18n.global.t('hizliSatis.kuponUygulandi'))
  })

  it('gecersiz kupon hata, uygulanamayan kupon uyari verir', () => {
    const gecersiz = kur({
      kuponKodu: 'K1',
      onizlemeDurumu: 'hazir',
      kuponSonuc: { kod: 'K1', gecerli: false, uygulandi: false }
    })
    expect(gecersiz.find('.kampanya-durum').classes()).toContain('durum-hata')
    expect(mesaj(gecersiz)).toBe(i18n.global.t('hizliSatis.kuponGecersiz'))

    const uygulanamadi = kur({
      kuponKodu: 'K1',
      onizlemeDurumu: 'hazir',
      kuponSonuc: { kod: 'K1', gecerli: true, uygulandi: false }
    })
    expect(uygulanamadi.find('.kampanya-durum').classes()).toContain('durum-uyari')
    expect(mesaj(uygulanamadi)).toBe(i18n.global.t('hizliSatis.kuponUygulanamadi'))
  })

  it('eski onizlemenin kupon sonucu yeni girilen koda gosterilmez', () => {
    const w = kur({
      kuponKodu: 'YENI',
      onizlemeDurumu: 'hazir',
      kuponSonuc: { kod: 'ESKI', gecerli: false, uygulandi: false }
    })
    expect(w.find('.kampanya-durum').exists()).toBe(false)
  })

  it('hediye cekinde kullanilacak tutar ve kalan bakiye gosterilir', () => {
    const w = kur({
      hediyeCekiKodu: 'C1',
      onizlemeDurumu: 'hazir',
      hediyeCekiSonuc: {
        kod: 'C1',
        gecerli: true,
        kullanilacakTutar: 25,
        kalanBakiye: 75
      }
    })
    const metinler = w.findAll('.kampanya-durum').map((x) => x.text())
    const kullanilacak = i18n.global.t('hizliSatis.hediyeCekiKullanilacak', { tutar: '25,00 ₺' })
    const kalan = i18n.global.t('hizliSatis.hediyeCekiKalanBakiye', { tutar: '75,00 ₺' })
    expect(metinler.some((m) => m.includes(kullanilacak.replace(/\s/g, '')) || m.includes('25,00'))).toBe(true)
    expect(metinler.some((m) => m.includes('75,00'))).toBe(true)
    expect(w.findAll('.kampanya-durum')[0].classes()).toContain('durum-basari')
    void kalan
  })

  it('cevrimdisi onizlemede uyari gosterilir', () => {
    const w = kur({ onizlemeDurumu: 'cevrimdisi', kuponKodu: 'K1' })
    expect(w.find('.kampanya-genel-uyari').exists()).toBe(false)
    expect(w.find('.kampanya-durum').text()).toContain(
      i18n.global.t('hizliSatis.cevrimdisiKampanyaYok')
    )

    const kodsuz = kur({ onizlemeDurumu: 'cevrimdisi' })
    expect(kodsuz.find('.kampanya-genel-uyari').exists()).toBe(true)
    expect(kodsuz.find('.kampanya-genel-uyari').text()).toContain(
      i18n.global.t('hizliSatis.cevrimdisiKampanyaYok')
    )
  })

  it('onizleme hatasi kod girildiyse alanda, girilmediyse genel uyarida gosterilir', () => {
    const kodsuz = kur({ onizlemeDurumu: 'hata' })
    expect(kodsuz.find('.kampanya-genel-uyari').text()).toContain(
      i18n.global.t('hizliSatis.onizlemeHatasi')
    )
    const kodlu = kur({ onizlemeDurumu: 'hata', kuponKodu: 'K1' })
    expect(kodlu.find('.kampanya-genel-uyari').exists()).toBe(false)
    expect(kodlu.find('.kampanya-durum').text()).toContain(
      i18n.global.t('hizliSatis.onizlemeHatasi')
    )
  })
})

describe('PosKampanyaBolumu — kampanya etiketleri', () => {
  it('uygulanan kampanyalar ad ve tutarla listelenir', () => {
    const w = kur({
      kampanyalar: [
        { id: 1, ad: '3 Al 2 Ode', indirimTutari: 10 },
        { id: 2, ad: 'Sepette Yuzde 5', indirimTutari: 2.5 }
      ]
    })
    const satirlar = w.findAll('.kampanya-satir')
    expect(satirlar).toHaveLength(2)
    expect(satirlar[0].text()).toContain('3 Al 2 Ode')
    expect(satirlar[0].text()).toContain('10,00')
    expect(w.find('.kampanya-liste').attributes('aria-label')).toBe(
      i18n.global.t('hizliSatis.kampanyalar')
    )
  })

  it('kampanya yokken yukleniyor durumu gosterilir', () => {
    const w = kur({ onizlemeDurumu: 'yukleniyor' })
    expect(w.find('.kampanya-durum').exists()).toBe(true)
    expect(w.find('.kampanya-durum').attributes('role')).toBe('status')
  })
})
