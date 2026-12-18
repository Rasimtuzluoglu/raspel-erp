import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import PosYoneticiOnayDialog from '../PosYoneticiOnayDialog.vue'
import i18n from '../../i18n.js'

const DialogStub = {
  name: 'AppDialog',
  props: ['visible', 'header', 'modal', 'size', 'closable', 'closeOnEscape', 'dismissableMask'],
  emits: ['update:visible'],
  template:
    '<div v-if="visible" class="dlg"><div class="hd">{{ header }}</div><slot /><div class="ftr"><slot name="footer" /></div></div>'
}

const InputTextStub = {
  name: 'InputText',
  props: ['modelValue', 'type', 'id', 'disabled'],
  emits: ['update:modelValue'],
  template:
    '<input :id="id" :type="type || \'text\'" :value="modelValue" :disabled="disabled" @input="$emit(\'update:modelValue\', $event.target.value)" />'
}

const ButtonStub = {
  name: 'Button',
  props: ['label', 'icon', 'loading', 'disabled'],
  emits: ['click'],
  template:
    '<button type="button" :disabled="disabled || loading" @click="$emit(\'click\')">{{ label }}</button>'
}

const kur = (props = {}) =>
  mount(PosYoneticiOnayDialog, {
    props: {
      visible: true,
      yukleniyor: false,
      hata: '',
      esikTutar: 100,
      esikYuzde: 20,
      manuelIndirim: 150,
      manuelIndirimOrani: 15,
      ...props
    },
    global: {
      plugins: [i18n],
      stubs: {
        AppDialog: DialogStub,
        InputText: InputTextStub,
        Button: ButtonStub
      }
    }
  })

describe('PosYoneticiOnayDialog — gorunum', () => {
  it('baslik, aciklama, esik ve indirim bilgisi gosterilir', () => {
    const w = kur()
    expect(w.find('.hd').text()).toBe(i18n.global.t('hizliSatis.yoneticiOnayBaslik'))
    expect(w.find('.yonetici-aciklama').text()).toBe(
      i18n.global.t('hizliSatis.yoneticiOnayAciklama')
    )
    const bilgiler = w.findAll('.yonetici-bilgi').map((x) => x.text())
    expect(bilgiler.join(' ')).toContain('100,00')
    expect(bilgiler.join(' ')).toContain('%20')
    expect(bilgiler.join(' ')).toContain('150,00')
  })

  it('kullanici adi ve sifre alanlari etiketleriyle baglidir; sifre maskedir', () => {
    const w = kur()
    const girdiler = w.findAll('input')
    expect(girdiler).toHaveLength(2)
    for (const g of girdiler) {
      expect(w.find(`label[for="${g.attributes('id')}"]`).exists()).toBe(true)
    }
    expect(girdiler[0].attributes('type')).toBe('text')
    expect(girdiler[1].attributes('type')).toBe('password')
    expect(girdiler[0].attributes('autocomplete')).toBe('off')
    expect(girdiler[1].attributes('autocomplete')).toBe('off')
  })

  it('baslik/aciklama/bilgiMetni verilirse varsayilan metinler yerine kullanilir (iade ekrani)', () => {
    const w = kur({
      baslik: 'Yönetici Onayı Gerekli',
      aciklama: 'Bu iadeyi tamamlamak için onay gerekir.',
      bilgiMetni: 'İade tutarı: 1.250,00 ₺'
    })
    expect(w.find('.hd').text()).toBe('Yönetici Onayı Gerekli')
    expect(w.find('.yonetici-aciklama').text()).toBe('Bu iadeyi tamamlamak için onay gerekir.')
    expect(w.findAll('.yonetici-bilgi').map((x) => x.text()).join(' ')).toContain('İade tutarı')
  })

  it('visible false iken dialog icerigi render edilmez', () => {
    const w = kur({ visible: false })
    expect(w.find('.dlg').exists()).toBe(false)
  })
})

describe('PosYoneticiOnayDialog — dogrulama ve olaylar', () => {
  it('bos alanlarla onayla hata gosterir ve olay yaymaz', async () => {
    const w = kur()
    await w.find('[data-test="pos-yonetici-onayla"]').trigger('click')
    expect(w.emitted('onayla')).toBeFalsy()
    expect(w.find('.yonetici-hata').exists()).toBe(true)
    expect(w.find('.yonetici-hata').text()).toContain(
      i18n.global.t('hizliSatis.kullaniciAdiSifreZorunlu')
    )
    expect(w.find('.yonetici-hata').attributes('role')).toBe('alert')
  })

  it('doldurulunca onayla olayi bir kez iletilir ve sifre hemen temizlenir', async () => {
    const w = kur()
    const girdiler = w.findAll('input')
    await girdiler[0].setValue('mudur')
    await girdiler[1].setValue('gizli-sifre')
    await w.find('[data-test="pos-yonetici-onayla"]').trigger('click')
    expect(w.emitted('onayla')).toEqual([[{ kullaniciAdi: 'mudur', sifre: 'gizli-sifre' }]])
    // Bilesen sifreyi kendi state'inde tutmaz.
    expect(w.findAll('input')[1].element.value).toBe('')
  })

  it('yukleniyorken ikinci kez olay yayilmaz', async () => {
    const w = kur({ yukleniyor: true })
    const girdiler = w.findAll('input')
    await girdiler[0].setValue('mudur')
    await girdiler[1].setValue('gizli')
    await w.find('[data-test="pos-yonetici-onayla"]').trigger('click')
    expect(w.emitted('onayla')).toBeFalsy()
  })

  it('sifre alaninda Enter ile onaylanir', async () => {
    const w = kur()
    const girdiler = w.findAll('input')
    await girdiler[0].setValue('mudur')
    await girdiler[1].setValue('gizli')
    await girdiler[1].trigger('keydown.enter')
    expect(w.emitted('onayla')).toEqual([[{ kullaniciAdi: 'mudur', sifre: 'gizli' }]])
  })

  it('bos kullanici adi ile Enter olay yaymaz', async () => {
    const w = kur()
    const girdiler = w.findAll('input')
    await girdiler[1].setValue('gizli')
    await girdiler[1].trigger('keydown.enter')
    expect(w.emitted('onayla')).toBeFalsy()
    expect(w.find('.yonetici-hata').exists()).toBe(true)
  })

  it('hata prop sunucu hatasini gosterir', () => {
    const w = kur({ hata: i18n.global.t('hizliSatis.yoneticiOnayHatali') })
    expect(w.find('.yonetici-hata').text()).toContain(
      i18n.global.t('hizliSatis.yoneticiOnayHatali')
    )
  })

  it('iptal dugmesi update:visible false yayar; yukleniyorken yaymaz', async () => {
    const w = kur()
    const iptal = w.findAll('button').find((b) => b.text() === i18n.global.t('common.cancel'))
    await iptal.trigger('click')
    expect(w.emitted('update:visible')).toEqual([[false]])

    const yukleniyor = kur({ yukleniyor: true })
    const iptal2 = yukleniyor
      .findAll('button')
      .find((b) => b.text() === i18n.global.t('common.cancel'))
    await iptal2.trigger('click')
    expect(yukleniyor.emitted('update:visible')).toBeFalsy()
  })

  it('kapaninca alanlar temizlenir (sifre yeniden acilista kalmaz)', async () => {
    const w = kur()
    const girdiler = w.findAll('input')
    await girdiler[0].setValue('mudur')
    await girdiler[1].setValue('gizli')
    await w.setProps({ visible: false })
    await w.setProps({ visible: true })
    const yeniGirdiler = w.findAll('input')
    expect(yeniGirdiler[0].element.value).toBe('')
    expect(yeniGirdiler[1].element.value).toBe('')
  })
})
