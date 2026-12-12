import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import { h } from 'vue'
import FormField from '../FormField.vue'

/**
 * Slot'a kontrol id'lerini veren basit input. FormField'in urettigi id'yi
 * `id` slot prop'u ile alir; hata durumunda aria-describedby/aria-invalid
 * ayni kaynaktan baglanir (gercek kullanimla ayni desen).
 */
const inputSlot = (props) =>
  h('input', {
    id: props.id,
    'aria-invalid': props.hatali ? 'true' : undefined,
    'aria-describedby': props.hatali ? props.hataId : undefined
  })

const mountField = (props = {}, slot = inputSlot) =>
  mount(FormField, { props: { label: 'Tutar', ...props }, slots: { default: slot } })

describe('FormField.vue', () => {
  it('etiket, uretilen id ile kontrolu isaret eder (for="" degil)', () => {
    const w = mountField()
    const etiket = w.get('label.form-label')
    const hedefId = etiket.attributes('for')
    expect(hedefId).toBeTruthy()
    expect(w.get('input').attributes('id')).toBe(hedefId)
    // label[for] hedefi gercekten DOM'da var
    expect(w.find(`#${hedefId}`).exists()).toBe(true)
  })

  it('verilen input-id otomatik id yerine kullanilir', () => {
    const w = mountField({ inputId: 'tahsilat-tutar' })
    expect(w.get('label').attributes('for')).toBe('tahsilat-tutar')
    expect(w.get('input').attributes('id')).toBe('tahsilat-tutar')
  })

  it('ayni render icindeki iki alan farkli id uretir', () => {
    const w = mount({
      components: { FormField },
      template: '<div><FormField label="Birinci" /><FormField label="Ikinci" /></div>'
    })
    const idler = w.findAll('label.form-label').map((l) => l.attributes('for'))
    expect(idler).toHaveLength(2)
    expect(idler[0]).toBeTruthy()
    expect(idler[0]).not.toBe(idler[1])
  })

  it('hata metni role="alert" ile duyurulur ve kontrole baglanir', () => {
    const w = mountField({ error: 'Tutar zorunlu' })
    const hata = w.get('.form-error')
    expect(hata.attributes('role')).toBe('alert')
    const hataId = hata.attributes('id')
    expect(hataId).toBeTruthy()
    expect(w.get('input').attributes('aria-describedby')).toBe(hataId)
    expect(w.get('input').attributes('aria-invalid')).toBe('true')
    expect(w.get('.form-field').classes()).toContain('has-error')
  })

  it('hata yokken aria-invalid/aria-describedby basilmaz, ipucu gosterilir', () => {
    const w = mountField({ hint: 'KDV dahil' })
    expect(w.get('input').attributes('aria-invalid')).toBeUndefined()
    expect(w.get('input').attributes('aria-describedby')).toBeUndefined()
    expect(w.get('.form-hint').text()).toBe('KDV dahil')
    expect(w.find('.form-error').exists()).toBe(false)
  })

  it('zorunlu alan etiketinde yildiz aria-hidden ile isaretlenir', () => {
    const w = mountField({ required: true })
    const yildiz = w.get('.required-star')
    expect(yildiz.text()).toBe('*')
    expect(yildiz.attributes('aria-hidden')).toBe('true')
  })

  it('grup alaninda etiket span olur ve aria-labelledby ile baglanir', () => {
    const w = mount(FormField, {
      props: { label: 'Renk', group: true },
      slots: {
        default: (props) =>
          h('div', { role: 'group', 'aria-labelledby': props.etiketId }, [h('button', { type: 'button' }, 'Mavi')])
      }
    })
    expect(w.find('label').exists()).toBe(false)
    const etiket = w.get('span.form-label')
    expect(etiket.attributes('id')).toBeTruthy()
    expect(w.get('[role="group"]').attributes('aria-labelledby')).toBe(etiket.attributes('id'))
  })
})
