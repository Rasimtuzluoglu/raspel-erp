import { describe, it, expect, vi } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import { mount } from '@vue/test-utils'
import PosSepetPaneli from '../PosSepetPaneli.vue'
import AppSelect from '../form/AppSelect.vue'
import i18n from '../../i18n.js'

/**
 * POS SEPET PANELI — sozlesme testleri (karakterizasyon).
 *
 * Bu panel bir fazdaki "sepet ekrani ayristirildi" isinin gorunur yuzu. Satir
 * verisi, toplam hesabi, indirim ve ozet mantigi view'da (HizliSatis.vue)
 * duruyor; panel yalnizca OLAY YAYAR. Dolayisiyla burada sabitlenmesi gereken
 * sey props/emits SOZLESMESIDIR: refactor sirasinda bu olaylarin adi veya
 * baglanma bicimi degisirse test kirilir.
 *
 * Neden mount testi (kaynak kod taramasi degil)? Cunku Faz1'de bu view'dan
 * mantik composable'lara tasinacak. Kaynak metnine bakan testler tasima ile
 * kirilir; mount ederek davranisan testler tasimadan etkilenmez.
 */

const stubs = {
  // PrimeVue `Button` metni `label` prop'undan alir; stub slot'a birakirsa
  // dugmelerin etiketi kaybolur ve "Temizle" gibi butonlar bulunamaz.
  Button: { name: 'Button', props: ['label', 'icon'], template: '<button><i v-if="icon" :class="icon" /><slot />{{ label }}</button>' },
  InputNumber: {
    name: 'InputNumber',
    props: ['modelValue', 'inputId'],
    emits: ['update:modelValue'],
    template:
      '<input class="inputnumber" :id="inputId" :value="modelValue" @input="$emit(\'update:modelValue\', Number($event.target.value))" />'
  },
  SelectButton: { template: '<div class="selectbutton"><slot /></div>' },
  AutoComplete: { template: '<div class="autocomplete"><slot /></div>' },
  // REDTEAM/Faz2: Adet kontrolu `PosAdetGirisi`ye tasindi. Bu test panelin
  // OLAY YAYMA sozlesmesini dogrular; girdinin kendi davranisi
  // PosAdetGirisi.spec.js'de test edilir.
  PosAdetGirisi: {
    name: 'PosAdetGirisi',
    props: ['miktar', 'stokMiktari', 'birim'],
    emits: ['azalt', 'artir', 'commit'],
    template:
      '<div class="adet-grup"><button class="adet-azalt" @click="$emit(\'azalt\')">-</button>' +
      '<input class="adet-girdi" :value="miktar" @change="$emit(\'commit\', $event.target.value)" />' +
      '<button class="adet-artir" @click="$emit(\'artir\')">+</button></div>'
  }
}

const kur = (props = {}) =>
  mount(PosSepetPaneli, {
    props: {
      sepet: [],
      indirimTipleri: [
        { label: 'Tutar', value: 'tutar' },
        { label: 'Yüzde', value: 'yuzde' }
      ],
      ...props
    },
    // `teleport: true` SART: satir eylem menusu `body`'ye teleport edilir
    // (tablo scroll konteynerinde kirpilmayi onlemek icin). Teleport
    // stub'lanmazsa menu wrapper agacinin disinda kalir ve `.eylem-menu`
    // sorgusu bos doner.
    global: { plugins: [i18n], stubs: { ...stubs, teleport: true } }
  })

const urun = (ek = {}) => ({
  id: 1,
  ad: 'Vida M8',
  stokKodu: 'V-001',
  barkod: '8690000000001',
  miktar: 2,
  fiyat: 10,
  fiyatlar: [
    { ad: 'Perakende', fiyat: 10 },
    { ad: 'Toptan', fiyat: 9 }
  ],
  fiyatTipi: 'Perakende',
  birim: 'adet',
  kdvOrani: 20,
  birimHacim: 0.01,
  agirlik: 0.05,
  ...ek
})

describe('PosSepetPaneli — baslik ve bos durum', () => {
  it('bos sepette ekleme yonlendirmesi gosterir', () => {
    const w = kur({ sepet: [] })
    expect(w.find('.sepet-bos').exists()).toBe(true)
  })

  it('basliktaki satir sayisini gosterir', () => {
    const w = kur({ sepet: [urun(), urun({ id: 2, ad: 'Somun' })] })
    expect(w.text()).toContain('2')
  })

  it('baslik dugmesi toggle yayar', async () => {
    const w = kur({ sepet: [urun()] })
    await w.find('.sepet-baslik-toggle').trigger('click')
    expect(w.emitted('toggle')).toBeTruthy()
  })

  it('kapaliyken icerik gizlenir (v-show ile, DOMda kalir)', async () => {
    const w = kur({ sepet: [urun()], acik: false })
    const icerik = w.find('.sepet-icerik')
    expect(icerik.exists()).toBe(true)
    expect(icerik.attributes('style')).toContain('display: none')
  })
})

describe('PosSepetPaneli — satir olaylari', () => {
  it('satira tiklamak satir-sec yayar', async () => {
    const w = kur({ sepet: [urun()] })
    await w.find('.sepet-item').trigger('click')
    expect(w.emitted('satir-sec')).toEqual([[0]])
  })

  it('sil dugmesi sil olayini satır indeksiyle yayar', async () => {
    const w = kur({ sepet: [urun()] })
    await w.find('.sepet-sil').trigger('click')
    expect(w.emitted('sil')).toEqual([[0]])
  })

  it('urun adina tiklamak urun-degistir-ac yayar (silmeden degistirme)', async () => {
    const w = kur({ sepet: [urun()] })
    await w.find('.sepet-ad').trigger('click')
    expect(w.emitted('urun-degistir-ac')).toEqual([[0]])
  })
  // Adet azalt/artir ve girdi olaylari icin bkz. asagidaki
  // "adet ve fiyat girdileri" bolumu (PosAdetGirisi ile birlikte test edilir).
})

describe('PosSepetPaneli — geri al barlari', () => {
  it('sepet geri al barinda geri-al yayar', async () => {
    const w = kur({ sepet: [urun()], geriAlSepet: true })
    const bar = w.findAll('.geri-al-bar')[0]
    expect(bar.exists()).toBe(true)
    await bar.find('button').trigger('click')
    expect(w.emitted('geri-al')).toBeTruthy()
  })

  it('satir geri al barinda satir-geri-al yayar', async () => {
    const w = kur({ sepet: [urun()], geriAlSatir: true })
    const bar = w.find('.geri-al-bar')
    expect(bar.exists()).toBe(true)
    expect(bar.text()).toContain('Satır kaldırıldı')
    await bar.find('button').trigger('click')
    expect(w.emitted('satir-geri-al')).toBeTruthy()
  })

  it('adet duzenlemesi geri al barinda "Adet güncellendi" gosterir', () => {
    const w = kur({ sepet: [urun()], geriAlSatir: true, geriAlSatirMod: 'miktar' })
    const bar = w.find('.geri-al-bar')
    expect(bar.exists()).toBe(true)
    expect(bar.text()).toContain('Adet güncellendi')
    expect(bar.text()).not.toContain('Satır kaldırıldı')
    expect(bar.find('i').classes()).toContain('pi-pencil')
  })

  it('cogaltma geri al barinda "Satır çoğaltıldı" gosterir', () => {
    const w = kur({ sepet: [urun()], geriAlSatir: true, geriAlSatirMod: 'cogalt' })
    const bar = w.find('.geri-al-bar')
    expect(bar.exists()).toBe(true)
    expect(bar.text()).toContain('Satır çoğaltıldı')
    expect(bar.find('i').classes()).toContain('pi-copy')
  })

  it('iki geri al bari birlikte de ayirt edilebilir', () => {
    const w = kur({ sepet: [urun()], geriAlSepet: true, geriAlSatir: true })
    expect(w.findAll('.geri-al-bar')).toHaveLength(2)
  })

  it('geri al barlari kapaliyken render edilmez', () => {
    const w = kur({ sepet: [urun()], geriAlSepet: false, geriAlSatir: false })
    expect(w.findAll('.geri-al-bar')).toHaveLength(0)
  })
})

describe('PosSepetPaneli — satir vurgulama', () => {
  it('aktifSatir satirina aktif-satir sinifi uygular', () => {
    const w = kur({ sepet: [urun(), urun({ id: 2 })], aktifSatir: 1 })
    const satirlar = w.findAll('.sepet-item')
    expect(satirlar[0].classes()).not.toContain('aktif-satir')
    expect(satirlar[1].classes()).toContain('aktif-satir')
  })

  it('vurguluId satirina yeni-satir sinifi uygular (yeni ekleme animasyonu)', () => {
    const w = kur({ sepet: [urun({ id: 7 })], vurguluId: 7 })
    expect(w.find('.sepet-item').classes()).toContain('yeni-satir')
  })

  it('vurguluId baska bir satiri gosteriyorsa o satir isaretlenmez', () => {
    const w = kur({ sepet: [urun({ id: 7 })], vurguluId: 99 })
    expect(w.find('.sepet-item').classes()).not.toContain('yeni-satir')
  })
})

describe('PosSepetPaneli — adet ve fiyat girdileri', () => {
  // REDTEAM/Faz2: Adet artik `PosAdetGirisi` bileseninde; panel yalnizca
  // OLAY YAYAR ve stok miktarisini/`birim`i one devretir.
  it('adet kontrolu icin stok ve birimi one devreder', () => {
    const w = kur({ sepet: [urun({ stokMiktari: 12, birim: 'Kg' })] })
    const adet = w.findComponent({ name: 'PosAdetGirisi' })
    expect(adet.props('miktar')).toBe(2)
    expect(adet.props('stokMiktari')).toBe(12)
    expect(adet.props('birim')).toBe('Kg')
  })

  it('azalt/artir olaylari satir indeksiyle yayar', async () => {
    const w = kur({ sepet: [urun()] })
    await w.find('.adet-azalt').trigger('click')
    expect(w.emitted('miktar-azalt')).toEqual([[0]])
    await w.find('.adet-artir').trigger('click')
    expect(w.emitted('miktar-artir')).toEqual([[0]])
  })

  it('girdiden deger gelince miktar-degistir yayar (indeks + ham deger)', async () => {
    const w = kur({ sepet: [urun()] })
    await w.find('.adet-girdi').setValue('7')
    expect(w.emitted('miktar-degistir')).toEqual([[{ idx: 0, miktar: '7' }]])
  })

  it('urun degistirme acikken adet kontrolu gizlenir (yerine arama gelir)', () => {
    const w = kur({ sepet: [urun()], urunDegistirSatir: 0 })
    expect(w.findComponent({ name: 'PosAdetGirisi' }).exists()).toBe(false)
    expect(w.find('.sepet-urun-degistir').exists()).toBe(true)
  })

  it('fiyat tipi secilince fiyat-tipi-degisti yayar', async () => {
    const w = kur({ sepet: [urun()] })
    const select = w.find('.fiyat-tip-select')
    expect(select.exists()).toBe(true)
    const appSelect = w.findComponent(AppSelect)
    expect(appSelect.props('options').map((o) => o.ad)).toEqual(['Perakende', 'Toptan'])
    appSelect.vm.$emit('update:modelValue', 'Toptan')
    appSelect.vm.$emit('change', 'Toptan')
    await w.vm.$nextTick()
    expect(w.emitted('fiyat-tipi-degisti')).toBeTruthy()
  })

  it('son alis fiyati varsa gosterilir', () => {
    const w = kur({
      sepet: [urun({ sonAldigiFiyat: 8, sonAldigiTarih: '2026-01-15' })]
    })
    expect(w.find('.sepet-son-alis').exists()).toBe(true)
  })

  it('birim fiyat girisi Turkce virgul kabul eder ve commit ile fiyat-degisti yayar', async () => {
    const w = kur({ sepet: [urun()] })
    const girdi = w.find('.fiyat-giris-input')
    expect(girdi.attributes('type')).toBe('text')
    expect(girdi.attributes('inputmode')).toBe('decimal')
    expect(girdi.attributes('aria-label')).toBe(i18n.global.t('hizliSatis.birimFiyati'))
    girdi.element.value = '12,5'
    await girdi.trigger('input')
    expect(w.emitted('fiyat-degisti')).toBeFalsy()
    await girdi.trigger('change')
    expect(w.emitted('fiyat-degisti')).toEqual([[{ idx: 0, fiyat: '12,5' }]])
  })

  it('Enter tusu commit eder ve ayni deger blurda ikinci kez yayilmaz', async () => {
    const w = kur({ sepet: [urun()] })
    const girdi = w.find('.fiyat-giris-input')
    girdi.element.value = '150'
    await girdi.trigger('input')
    expect(w.emitted('fiyat-degisti')).toBeFalsy()
    await girdi.trigger('keydown', { key: 'Enter' })
    await girdi.trigger('blur')
    expect(w.emitted('fiyat-degisti')).toHaveLength(1)
    expect(w.emitted('fiyat-degisti')[0][0]).toEqual({ idx: 0, fiyat: '150' })
  })

  it('manuel fiyatli satirda Manuel rozeti gorunur ve input vurgulanir', () => {
    const w = kur({
      sepet: [urun({ fiyat: 120, fiyatManuel: true, fiyatTipi: 'Manuel Fiyat', fiyatlar: [{ ad: 'Manuel Fiyat', fiyat: 120 }] })]
    })
    const rozet = w.find('[data-test="sepet-manuel-rozet"]')
    expect(rozet.exists()).toBe(true)
    expect(rozet.text()).toContain(i18n.global.t('hizliSatis.manuelRozet'))
    expect(w.find('.fiyat-giris-input').classes()).toContain('fiyat-giris-input--manuel')
  })

  it('manuel olmayan satirda Manuel rozeti gorunmez', () => {
    const w = kur({ sepet: [urun()] })
    expect(w.find('[data-test="sepet-manuel-rozet"]').exists()).toBe(false)
  })

  it('terazi satirinda fiyat girdisi kilitli kalir', () => {
    const w = kur({
      sepet: [urun({ terazi: { plu: '123', fiyatKilitli: true, miktarKilitli: false } })]
    })
    const girdi = w.find('.fiyat-giris-input')
    expect(girdi.attributes('disabled')).toBeDefined()
    expect(girdi.attributes('readonly')).toBeDefined()
    expect(girdi.attributes('title')).toBe(i18n.global.t('hizliSatis.teraziKilidi'))
  })

  it('fiyat girisi genisligi 90-100px araliginda ve dokunma hedefi 44px tanimlidir', () => {
    const kaynak = readFileSync(join(process.cwd(), 'src/components/PosSepetPaneli.vue'), 'utf8')
    expect(kaynak).toMatch(/\.sepet-kontroller \.fiyat-giris-input\s*\{[^}]*width:\s*96px/)
    expect(kaynak).toMatch(/\.sepet-kontroller \.fiyat-giris-input\s*\{[^}]*min-width:\s*96px/)
    expect(kaynak).toMatch(/\.sepet-kontroller \.fiyat-giris-input\s*\{\s*min-height:\s*44px/)
  })

  it('fiyat tipi secimi "Perakende" etiketini kirpmayacak genislikte tanimlidir', () => {
    // 92px'te etiket alani "Perakende" icin yetmiyordu ("Perak..." diye
    // kirpiliyordu). 112px + 8px dolgu + 24px ok genisligi tam etiketi gosterir.
    const kaynak = readFileSync(join(process.cwd(), 'src/components/PosSepetPaneli.vue'), 'utf8')
    expect(kaynak).toMatch(/\.sepet-kontroller \.fiyat-tip-select\s*\{[^}]*flex:\s*0 0 112px/)
    expect(kaynak).toMatch(/\.sepet-kontroller \.fiyat-tip-select\s*\{[^}]*min-width:\s*112px/)
    expect(kaynak).toMatch(/\.sepet-kontroller \.fiyat-tip-select\.p-select\s*\{[^}]*min-width:\s*112px/)
    expect(kaynak).toMatch(
      /\.sepet-kontroller \.fiyat-tip-select :deep\(\.p-select-label\)\s*\{[^}]*padding:\s*0 var\(--space-3\)/
    )
    expect(kaynak).toMatch(
      /\.sepet-kontroller \.fiyat-tip-select :deep\(\.p-select-dropdown\)\s*\{[^}]*width:\s*24px/
    )
  })

  it('fiyat tipi secimi tam degeri title ve erisilebilir ad olarak sunar', () => {
    const w = kur({ sepet: [urun({ fiyatTipi: 'Perakende' })] })
    const select = w.find('.fiyat-tip-select')
    expect(select.attributes('title')).toBe('Perakende')
    expect(w.find('.p-select-label').attributes('aria-label')).toBe(
      i18n.global.t('hizliSatis.fiyatTipi')
    )
  })

  it('esc taslagi temizler ve commit yaymaz', async () => {
    const w = kur({ sepet: [urun()] })
    const girdi = w.find('.fiyat-giris-input')
    girdi.element.value = '99'
    await girdi.trigger('input')
    await girdi.trigger('keydown', { key: 'Escape' })
    await girdi.trigger('change')
    expect(w.emitted('fiyat-degisti')).toBeFalsy()
  })
})

describe('PosSepetPaneli — surukle-birak', () => {
  it('tutamak suruklemeyi baslatir ve hedef satir uzerine birakilabilir', async () => {
    const w = kur({ sepet: [urun(), urun({ id: 2 })] })
    await w.findAll('.sepet-tutamac')[0].trigger('dragstart')
    expect(w.emitted('surukleme-basla')).toEqual([[0]])

    await w.findAll('.sepet-item')[1].trigger('drop')
    expect(w.emitted('surukleme-birak')).toEqual([[1]])

    await w.findAll('.sepet-tutamac')[0].trigger('dragend')
    expect(w.emitted('surukleme-bitir')).toBeTruthy()
  })
})

describe('PosSepetPaneli — ozet', () => {
  it('genel toplami TEKRAR gostermez (toplam yalniz alt blokta)', () => {
    // Toplam tekillestirildi: sepet ozeti indirim + detay gosterir; genel
    // toplam HizliSatis'teki sticky alt blokta (her zaman gorunur) kalir.
    const w = kur({ sepet: [urun({ miktar: 3, fiyat: 25 })] })
    expect(w.find('.genel-toplam-deger').exists()).toBe(false)
    expect(w.find('.ozet-genel').exists()).toBe(false)
  })

  it('detay acma dugmesi detay-toggle yayar', async () => {
    const w = kur({ sepet: [urun()], detayAcik: false })
    await w.find('.ozet-detay-btn').trigger('click')
    expect(w.emitted('detay-toggle')).toBeTruthy()
  })

  it('temizle dugmesi temizle yayar', async () => {
    const w = kur({ sepet: [urun()] })
    const btn = w.findAll('button').find((b) => b.text().includes('Temizle'))
    expect(btn).toBeTruthy()
    await btn.trigger('click')
    expect(w.emitted('temizle')).toBeTruthy()
  })
})

describe('PosSepetPaneli — kampanya / kupon / hediye ceki', () => {
  it('sepette urun varken kampanya bolumu gorunur, bosken gorunmez', () => {
    expect(kur({ sepet: [] }).find('.kampanya-bolumu').exists()).toBe(false)
    expect(kur({ sepet: [urun()] }).find('.kampanya-bolumu').exists()).toBe(true)
  })

  it('kupon girisi update:kuponKodu yayar', async () => {
    const w = kur({ sepet: [urun()] })
    const girdiler = w.findAll('.kampanya-girdi')
    expect(girdiler).toHaveLength(2)
    await girdiler[0].setValue('INDIRIM10')
    expect(w.emitted('update:kuponKodu')).toEqual([['INDIRIM10']])
  })

  it('hediye ceki girisi update:hediyeCekiKodu yayar', async () => {
    const w = kur({ sepet: [urun()] })
    const girdiler = w.findAll('.kampanya-girdi')
    await girdiler[1].setValue('CEK5')
    expect(w.emitted('update:hediyeCekiKodu')).toEqual([['CEK5']])
  })

  it('uygula ve temizle dugmeleri olaylari yayar', async () => {
    const w = kur({ sepet: [urun()], kuponKodu: 'A1', hediyeCekiKodu: 'C1' })
    const uygula = w.findAll('.kampanya-uygula-btn')
    expect(uygula).toHaveLength(2)
    await uygula[0].trigger('click')
    await uygula[1].trigger('click')
    expect(w.emitted('kupon-uygula')).toBeTruthy()
    expect(w.emitted('hediye-ceki-uygula')).toBeTruthy()

    const temizle = w.findAll('.kampanya-temizle-btn')
    expect(temizle).toHaveLength(2)
    await temizle[0].trigger('click')
    await temizle[1].trigger('click')
    expect(w.emitted('kupon-temizle')).toBeTruthy()
    expect(w.emitted('hediye-ceki-temizle')).toBeTruthy()
  })

  it('Enter kupon ve hediye ceki uygulama olaylarini yayar', async () => {
    const w = kur({ sepet: [urun()] })
    const girdiler = w.findAll('.kampanya-girdi')
    await girdiler[0].trigger('keydown.enter')
    await girdiler[1].trigger('keydown.enter')
    expect(w.emitted('kupon-uygula')).toBeTruthy()
    expect(w.emitted('hediye-ceki-uygula')).toBeTruthy()
  })

  it('uygulanan kampanyalar etiket olarak listelenir', () => {
    const w = kur({
      sepet: [urun()],
      kampanyalar: [
        { id: 1, ad: '3 Al 2 Öde', indirimTutari: 10 },
        { id: 2, ad: 'Sepette %5', indirimTutari: 2.5 }
      ],
      kampanyaIndirimi: 12.5
    })
    expect(w.findAll('.kampanya-satir')).toHaveLength(2)
    expect(w.find('.kampanya-liste').text()).toContain('3 Al 2 Öde')
    expect(w.find('.ozet-kampanya-satir').text()).toContain('-12,50')
  })

  it('kampanya indirimi 0 ve kampanya yoksa ozet satiri gizlenir', () => {
    const w = kur({ sepet: [urun()] })
    expect(w.find('.ozet-kampanya-satir').exists()).toBe(false)
    expect(w.find('.ozet-hediye-satir').exists()).toBe(false)
  })

  it('hediye ceki satiri tutar ve kodu gosterir', () => {
    const w = kur({
      sepet: [urun()],
      hediyeCekiKodu: 'CEK5',
      hediyeCekiTutari: 7.5
    })
    const satir = w.find('.ozet-hediye-satir')
    expect(satir.exists()).toBe(true)
    expect(satir.text()).toContain('CEK5')
    expect(satir.text()).toContain('-7,50')
  })

  it('mevcut manuel indirim alani korunur', () => {
    const w = kur({ sepet: [urun()] })
    expect(w.find('.ozet-indirim-satir').exists()).toBe(true)
    expect(w.find('.indirim-input').exists()).toBe(true)
  })

  it('maksimum puan varsa puan kullan satiri gorunur ve degisim yayar', async () => {
    const w = kur({ sepet: [urun()], maksimumPuan: 120, sadakatKullanPuan: 20 })
    const satir = w.find('.ozet-puan-satir')
    expect(satir.exists()).toBe(true)
    expect(satir.text()).toContain('120')
    expect(satir.text()).toContain('20,00')
    await satir.find('input').setValue('35')
    expect(w.emitted('update:sadakatKullanPuan')).toEqual([[35]])
  })

  it('maksimum puan 0 ise puan satiri gizlenir', () => {
    const w = kur({ sepet: [urun()], maksimumPuan: 0 })
    expect(w.find('.ozet-puan-satir').exists()).toBe(false)
  })
})

describe('PosSepetPaneli — satir eylem menusu', () => {
  it('menudeki "adedi sifirla" adedi-sifirla yayar', async () => {
    const w = kur({ sepet: [urun()] })
    const menuDugmesi = w.findComponent({ name: 'SatirEylemleri' })
    // Menuyu ac
    await menuDugmesi.find('button').trigger('click')
    const sifirla = w.findAll('.eylem-menu button').find((b) =>
      b.text().includes('Adedi 1 yap')
    )
    expect(sifirla).toBeTruthy()
    await sifirla.trigger('click')
    expect(w.emitted('adedi-sifirla')).toEqual([[0]])
  })
})

describe('PosSepetPaneli — kalici satir anahtari (uid)', () => {
  it('aynı ürünün iki manuel satırı uid ile benzersiz anahtarlanır (duplicate key yok)', () => {
    const warn = vi.spyOn(console, 'warn').mockImplementation(() => {})
    const w = kur({
      sepet: [
        urun({ uid: 'uid-1', fiyatTipi: 'Manuel Fiyat', fiyatManuel: true }),
        urun({ uid: 'uid-2', fiyatTipi: 'Manuel Fiyat', fiyatManuel: true })
      ]
    })
    expect(w.findAll('.sepet-item')).toHaveLength(2)
    const uyarilar = warn.mock.calls.flat().join(' ')
    warn.mockRestore()
    expect(uyarilar).not.toMatch(/Duplicate keys/i)
  })

  it('fiyat tipi degisince satir DOM elemani yeniden olusturulmaz (odak korunur)', async () => {
    const satir = urun({ uid: 'uid-1', fiyatTipi: 'Perakende' })
    const w = kur({ sepet: [satir] })
    const ilkEleman = w.find('.sepet-item').element
    await w.setProps({
      sepet: [{ ...satir, fiyatTipi: 'Manuel Fiyat', fiyatManuel: true, fiyat: 12 }]
    })
    const sonrakiEleman = w.find('.sepet-item').element
    expect(sonrakiEleman).toBe(ilkEleman)
    expect(w.find('.sepet-manuel-rozet').exists()).toBe(true)
  })

  it('uid yoksa bile satir anahtari karsilastirma icinde fiyat tipine bagimli degildir', async () => {
    const satir = urun({ fiyatTipi: 'Perakende' })
    const w = kur({ sepet: [satir] })
    const ilkEleman = w.find('.sepet-item').element
    await w.setProps({ sepet: [{ ...satir, fiyatTipi: 'Toptan' }] })
    expect(w.find('.sepet-item').element).toBe(ilkEleman)
  })
})