import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import i18n from '../../i18n.js'
import AnomalieDetayCekmecesi from '../anomali/AnomalieDetayCekmecesi.vue'
import AppSelect from '../form/AppSelect.vue'

const t = (anahtar) => i18n.global.t(anahtar)

const DrawerStub = {
  props: ['visible'],
  emits: ['update:visible'],
  template: '<div v-if="visible" data-test="drawer"><slot name="header" /><slot /><slot name="footer" /></div>'
}

const ButtonStub = {
  props: ['label', 'disabled', 'loading'],
  emits: ['click'],
  template: '<button type="button" :disabled="disabled || loading" @click="$emit(\'click\')">{{ label }}<slot /></button>'
}

const anomalie = (ek = {}) => ({
  id: 'a1',
  baslik: 'Mükerrer fatura şüphesi',
  aciklama: 'Aynı gün ve aynı tutarda iki fatura kesilmiş.',
  oneri: 'Fatura numaralarını karşılaştırın.',
  seviye: 'YUKSEK',
  tur: 'MUKERRER_FATURA',
  durum: null,
  durumSebebi: null,
  sorumluId: 5,
  sorumluAd: 'Ayşe Yönetici',
  ilgiliKayitNo: 'FTR-2026-000001',
  tespitTarihi: '2026-11-28T10:00:00',
  ...ek
})

const sorumlular = [
  { id: 5, ad: 'Ayşe Yönetici', rol: 'ADMIN' },
  { id: 6, ad: 'Mehmet Muhasebe', rol: 'MUHASEBE' }
]

const kur = (props = {}) => mount(AnomalieDetayCekmecesi, {
  global: {
    plugins: [i18n],
    stubs: { Drawer: DrawerStub, Button: ButtonStub }
  },
  props: {
    visible: true,
    anomalie: anomalie(),
    sorumlular,
    islemde: false,
    atamaIslemde: false,
    ...props
  }
})

describe('AnomalieDetayCekmecesi', () => {
  it('başlık, tür, seviye, açıklama, öneri ve kaynağı gösterir', () => {
    const wrapper = kur()
    const metin = wrapper.text()

    expect(wrapper.find('[data-test="anomali-detay"]').exists()).toBe(true)
    expect(metin).toContain('Mükerrer fatura şüphesi')
    expect(metin).toContain(t('anomaliler.turMukerrerFatura'))
    expect(metin).toContain(t('anomaliler.seviyeYuksek'))
    expect(metin).toContain('Aynı gün ve aynı tutarda iki fatura kesilmiş.')
    expect(metin).toContain('Fatura numaralarını karşılaştırın.')
    expect(wrapper.get('[data-test="anomali-kaynak"]').attributes('href')).toBeUndefined()
  })

  it('kaynak varsa fatura açma olayı yayar', async () => {
    const wrapper = kur()

    await wrapper.get('[data-test="anomali-kaynak"]').trigger('click')

    expect(wrapper.emitted('kaynak-git')[0][0].ilgiliKayitNo).toBe('FTR-2026-000001')
  })

  it('kaynak yoksa açıklayıcı metin gösterir', () => {
    const wrapper = kur({ anomalie: anomalie({ ilgiliKayitNo: null }) })

    expect(wrapper.find('[data-test="anomali-kaynak"]').exists()).toBe(false)
    expect(wrapper.get('[data-test="anomali-kaynak-yok"]').text()).toBe(t('anomaliler.kaynakYok'))
  })

  it('açık bulguda incelendi ve yok say aksiyonları vardır', async () => {
    const wrapper = kur()

    expect(wrapper.find('[data-test="anomali-geri-al"]').exists()).toBe(false)

    await wrapper.get('[data-test="anomali-incelendi"]').trigger('click')
    await wrapper.get('[data-test="anomali-yoksay"]').trigger('click')

    expect(wrapper.emitted('incelendi')).toHaveLength(1)
    expect(wrapper.emitted('yoksay')).toHaveLength(1)
  })

  it('ertele aksiyonunu yayar', async () => {
    const wrapper = kur()

    await wrapper.get('[data-test="anomali-ertele"]').trigger('click')

    expect(wrapper.emitted('ertele')[0][0].id).toBe('a1')
  })

  it('gelecekteki snoozeUntil için Ertelendi rozeti ve tarihi gösterir', () => {
    const wrapper = kur({
      anomalie: anomalie({ snoozeUntil: '2099-01-01T12:00:00' })
    })

    expect(wrapper.get('[data-test="anomali-detay-ertelendi"]').text())
      .toBe(t('anomaliler.durumErtelendi'))
    expect(wrapper.text()).toContain(t('anomaliler.erteleme'))
  })

  it('incelendi durumunda geri al gösterir, incelendi gizlenir', () => {
    const wrapper = kur({ anomalie: anomalie({ durum: 'INCELENDI' }) })

    expect(wrapper.find('[data-test="anomali-incelendi"]').exists()).toBe(false)
    expect(wrapper.find('[data-test="anomali-geri-al"]').exists()).toBe(true)
  })

  it('yok sayıldı durumunda sebebi ve geri alı gösterir', () => {
    const wrapper = kur({
      anomalie: anomalie({ durum: 'YOK_SAYILDI', durumSebebi: 'Mükerrer değil' })
    })

    expect(wrapper.find('[data-test="anomali-yoksay"]').exists()).toBe(false)
    expect(wrapper.get('[data-test="anomali-durum-sebebi"]').text()).toBe('Mükerrer değil')
    expect(wrapper.get('[data-test="anomali-detay-durum"]').text()).toBe(t('anomaliler.durumYokSayildi'))
    expect(wrapper.find('[data-test="anomali-geri-al"]').exists()).toBe(true)
  })

  it('sorumlu seçimini gösterir ve değişimi yayar', async () => {
    const wrapper = kur()
    const secim = wrapper.get('[data-test="anomali-sorumlu-sec"]')

    expect(secim.text()).toContain('Ayşe Yönetici')
    const appSelect = wrapper.findComponent(AppSelect)
    expect(appSelect.props('modelValue')).toBe(5)

    appSelect.vm.$emit('change', 6)
    await wrapper.vm.$nextTick()
    expect(wrapper.emitted('sorumlu-sec')[0][0]).toMatchObject({
      anomalie: expect.objectContaining({ id: 'a1' }),
      sorumluId: 6
    })

    appSelect.vm.$emit('change', '')
    await wrapper.vm.$nextTick()
    expect(wrapper.emitted('sorumlu-sec')[1][0].sorumluId).toBeNull()
  })

  it('kapatma isteğini update:visible olarak yayar', async () => {
    const wrapper = kur()
    const kapat = wrapper.findAll('button').find((b) => b.text() === t('common.close'))

    await kapat.trigger('click')

    expect(wrapper.emitted('update:visible')[0]).toEqual([false])
  })
})
