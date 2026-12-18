import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import PosIadeFisiDialog from '../PosIadeFisiDialog.vue'
import i18n from '../../i18n.js'

const AppDialogStub = {
  name: 'AppDialog',
  props: ['visible', 'header', 'modal', 'size'],
  emits: ['update:visible'],
  template:
    '<div v-if="visible" class="dlg"><div class="dlg-header">{{ header }}</div><slot /><slot name="footer" /></div>'
}
const ButtonStub = {
  name: 'Button',
  props: ['label', 'icon', 'severity', 'text'],
  emits: ['click'],
  template: '<button type="button" @click="$emit(\'click\')">{{ label }}</button>'
}
const TagStub = {
  name: 'Tag',
  props: ['value', 'severity'],
  template: '<span class="tag" :data-severity="severity">{{ value }}</span>'
}

const kur = (props = {}) =>
  mount(PosIadeFisiDialog, {
    props: {
      visible: true,
      iade: {
        id: 3,
        iadeFisNo: 'IAD-000003',
        tarih: '2026-12-18',
        cariHesapAd: 'ABC Ltd',
        nedenKodu: 'DIGER',
        nedenAciklama: 'Müşteri vazgeçti',
        tutar: 150,
        kalemler: [
          {
            id: 1,
            stokAd: 'Vida M8',
            miktar: 1,
            birimFiyat: 100,
            tutar: 100,
            stokDurumu: 'HASARLI',
            hasarAciklama: 'Çizik'
          },
          {
            id: 2,
            stokAd: 'Somun M8',
            miktar: 1,
            birimFiyat: 50,
            tutar: 50,
            stokDurumu: 'SATILABILIR'
          }
        ],
        yoneticiOnaylayanId: 4,
        yoneticiOnayTarihi: '2026-12-18T11:00:00'
      },
      nedenEtiketi: i18n.global.t('iadeler.nedenDiger'),
      sirketAdi: 'Raspel Ltd',
      ...props
    },
    global: {
      plugins: [i18n],
      stubs: { AppDialog: AppDialogStub, Button: ButtonStub, Tag: TagStub }
    }
  })

describe('PosIadeFisiDialog', () => {
  it('gizliyken render edilmez', () => {
    const w = kur({ visible: false })
    expect(w.find('.dlg').exists()).toBe(false)
  })

  it('fis no, cari, neden, kalemler, durum etiketleri, toplam ve onay bilgisi gosterilir', () => {
    const w = kur()
    const metin = w.text()
    expect(metin).toContain('IAD-000003')
    expect(metin).toContain('ABC Ltd')
    expect(metin).toContain(i18n.global.t('iadeler.nedenDiger'))
    expect(metin).toContain('Müşteri vazgeçti')
    expect(metin).toContain('Vida M8')
    expect(metin).toContain('Çizik')
    expect(metin).toContain('150,00')
    expect(metin).toContain(i18n.global.t('iadeler.yoneticiOnaylayan'))
  })

  it('hasarli ve satilabilir etiketleri ayri gosterilir', () => {
    const w = kur()
    const etiketler = w.findAll('.tag')
    expect(etiketler.some((x) => x.text() === i18n.global.t('iadeler.hasarli'))).toBe(true)
    expect(etiketler.some((x) => x.text() === i18n.global.t('iadeler.satilabilir'))).toBe(true)
  })

  it('yazdir dugmesi yazdir olayini yayar; kapat false yayar', async () => {
    const w = kur()
    await w.find('[data-test="iade-fis-yazdir"]').trigger('click')
    expect(w.emitted('yazdir')).toBeTruthy()
    const kapat = w.findAll('button').find((b) => b.text() === i18n.global.t('common.close'))
    await kapat.trigger('click')
    expect(w.emitted('update:visible')).toEqual([[false]])
  })
})
