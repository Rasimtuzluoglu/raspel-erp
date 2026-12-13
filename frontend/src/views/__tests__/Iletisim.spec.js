import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import ToastService from 'primevue/toastservice'
import i18n from '../../i18n.js'
import { iletisimAPI } from '../../api/index.js'
import Iletisim from '../Iletisim.vue'

vi.mock('../../api/index.js', () => ({
  iletisimAPI: {
    whatsapp: vi.fn(() =>
      Promise.resolve({ data: { telefon: '05551112233', link: 'https://wa.me/905551112233' } })
    ),
    mailGonder: vi.fn(() => Promise.resolve({ data: { durum: 'GONDERILDI' } }))
  }
}))

const stubs = {
  PageHeader: true,
  Card: { template: '<div class="card-stub"><slot name="content" /></div>' },
  AutoComplete: {
    props: ['modelValue', 'suggestions'],
    emits: ['update:modelValue', 'complete'],
    template: '<div class="ac-stub" />'
  },
  InputText: {
    props: ['modelValue'],
    emits: ['update:modelValue'],
    template: '<input :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value)" />'
  },
  Textarea: {
    props: ['modelValue'],
    emits: ['update:modelValue'],
    template: '<textarea :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value)" />'
  },
  Button: {
    props: ['label', 'icon', 'disabled', 'loading'],
    emits: ['click'],
    template:
      '<button class="btn-stub" :disabled="disabled" v-bind="$attrs" @click="$emit(\'click\')">{{ label }}</button>'
  },
  EmptyState: {
    props: ['message', 'subMessage', 'icon', 'kompakt'],
    template: '<div class="empty-stub">{{ message }}</div>'
  }
}

const cari = { id: 5, ad: 'Test Cari', telefon: '05551112233', email: 'test@ornek.com' }

const kur = () => {
  const wrapper = mount(Iletisim, { global: { stubs, plugins: [ToastService, i18n] } })
  wrapper.vm.$nextTick()
  return wrapper
}

const cariSec = async (wrapper, deger = cari) => {
  wrapper.vm.seciliCari = deger
  await wrapper.vm.$nextTick()
}

const whatsappMetni = async (wrapper, k, m) => {
  wrapper.vm.konu = k
  wrapper.vm.mesaj = m
  await wrapper.vm.$nextTick()
}

/** Eylem satirindaki butonlar: 0 = e-posta, 1 = WhatsApp. */
const mailButon = (wrapper) => wrapper.findAll('.btn-stub')[0]
const waButon = (wrapper) => wrapper.findAll('.btn-stub')[1]

describe('Iletisim.vue — WhatsApp mesajı', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })
  afterEach(() => {
    vi.restoreAllMocks()
  })

  it('konu + mesajı wa.me bağlantısına ?text= olarak ekler', async () => {
    const openSpy = vi.spyOn(window, 'open').mockImplementation(() => ({}))
    const wrapper = kur()
    await cariSec(wrapper)
    await whatsappMetni(wrapper, 'Bilgilendirme', 'Merhaba, fatura hazır.')
    await waButon(wrapper).trigger('click')
    await flushPromises()

    expect(iletisimAPI.whatsapp).toHaveBeenCalledWith(5)
    const cagri = openSpy.mock.calls[0]
    expect(cagri[0]).toContain('https://wa.me/905551112233?text=')
    const cozulen = decodeURIComponent(cagri[0])
    expect(cozulen).toContain('Merhaba, fatura hazır.')
    expect(cozulen).toContain('Bilgilendirme')
    openSpy.mockRestore()
  })

  it('mesaj yoksa WhatsApp butonu pasiftir (boş mesaj kutusu açılmaz)', async () => {
    const wrapper = kur()
    await cariSec(wrapper)
    expect(waButon(wrapper).attributes('disabled')).toBeDefined()
  })

  it('telefon yoksa WhatsApp butonu pasiftir', async () => {
    const wrapper = kur()
    await cariSec(wrapper, { id: 6, ad: 'Telefonsuz', email: 'x@y.com' })
    await whatsappMetni(wrapper, 'K', 'M')
    expect(waButon(wrapper).attributes('disabled')).toBeDefined()
  })

  it('hazır şablon tıklanınca konu ve mesajı doldurur', async () => {
    const wrapper = kur()
    await cariSec(wrapper)
    await wrapper.find('.sablon-cip').trigger('click')
    await wrapper.vm.$nextTick()
    expect(wrapper.find('#iletisim-konu').element.value.length).toBeGreaterThan(0)
    expect(wrapper.find('#iletisim-mesaj').element.value.length).toBeGreaterThan(0)
  })
})

describe('Iletisim.vue — canlı önizleme', () => {
  it('mesaj yazıldıkça önizleme canlı güncellenir', async () => {
    const wrapper = kur()
    await cariSec(wrapper)
    await whatsappMetni(wrapper, 'Fatura', 'İlk mesaj gövdesi')

    expect(wrapper.find('.mail-govde').text()).toBe('İlk mesaj gövdesi')
    expect(wrapper.find('.mail-konu').text()).toBe('Fatura')

    await whatsappMetni(wrapper, 'Fatura', 'Güncellenmiş gövde')
    expect(wrapper.find('.mail-govde').text()).toBe('Güncellenmiş gövde')
    expect(wrapper.find('.mail-govde').text()).not.toContain('İlk mesaj')
  })

  it('cari seçilmeden önizleme boş durum gösterir', async () => {
    const wrapper = kur()
    expect(wrapper.find('.onizleme-yuzey .empty-stub').exists()).toBe(true)
    expect(wrapper.find('.mail-onizleme').exists()).toBe(false)

    await cariSec(wrapper)
    expect(wrapper.find('.mail-onizleme').exists()).toBe(false)

    await whatsappMetni(wrapper, 'K', 'M')
    expect(wrapper.find('.mail-onizleme').exists()).toBe(true)
  })

  it('WhatsApp sekmesi balon görünümünü, konu kalın olarak gösterir', async () => {
    const wrapper = kur()
    await cariSec(wrapper)
    await whatsappMetni(wrapper, 'Bilgilendirme', 'Merhaba')

    await wrapper.find('#onizleme-sekme-whatsapp').trigger('click')
    expect(wrapper.find('.wa-balon').exists()).toBe(true)
    expect(wrapper.find('.wa-balon-konu').text()).toBe('Bilgilendirme')
    expect(wrapper.find('.wa-balon-govde').text()).toBe('Merhaba')
  })
})

describe('Iletisim.vue — pasif buton nedenleri', () => {
  it('e-posta yoksa mail butonu pasif, nedeni yazılıdır', async () => {
    const wrapper = kur()
    await cariSec(wrapper, { id: 7, ad: 'Epostasiz', telefon: '05551112233' })
    await whatsappMetni(wrapper, 'K', 'M')

    expect(mailButon(wrapper).attributes('disabled')).toBeDefined()
    expect(wrapper.find('.engel-liste').text()).toContain('Cariye kayıtlı e-posta yok')
  })

  it('telefon yoksa WhatsApp butonu pasif, nedeni yazılıdır', async () => {
    const wrapper = kur()
    await cariSec(wrapper, { id: 8, ad: 'Telefonsuz', email: 'a@b.com' })
    await whatsappMetni(wrapper, 'K', 'M')

    expect(waButon(wrapper).attributes('disabled')).toBeDefined()
    expect(wrapper.find('.engel-liste').text()).toContain('Cariye kayıtlı telefon yok')
  })

  it('mesaj boşken iki buton da pasiftir ve nedeni yazılıdır', async () => {
    const wrapper = kur()
    await cariSec(wrapper)
    await whatsappMetni(wrapper, '', '   ')

    expect(mailButon(wrapper).attributes('disabled')).toBeDefined()
    expect(waButon(wrapper).attributes('disabled')).toBeDefined()
    expect(wrapper.find('.engel-liste').text()).toContain('Mesaj boş')
  })
})

describe('Iletisim.vue — gönderim geri bildirimi', () => {
  it('mail gönderimi sonrası satır içi şerit ve son gönderim güncellenir', async () => {
    const wrapper = kur()
    expect(wrapper.find('.son-gonderim-bos').exists()).toBe(true)

    await cariSec(wrapper)
    await whatsappMetni(wrapper, 'Konu', 'Gövde')
    await mailButon(wrapper).trigger('click')
    await flushPromises()

    expect(iletisimAPI.mailGonder).toHaveBeenCalledWith({ cariHesapId: 5, konu: 'Konu', mesaj: 'Gövde' })
    const serit = wrapper.find('[role="status"]')
    expect(serit.text()).toContain('E-posta gönderildi')
    expect(wrapper.find('.son-gonderim-kanal').text()).toBe('E-posta')
    expect(wrapper.find('.son-gonderim-bos').exists()).toBe(false)
  })
})
