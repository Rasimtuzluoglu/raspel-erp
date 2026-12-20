import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import PosFavoriGrid from '../PosFavoriGrid.vue'
import i18n from '../../i18n.js'

const kur = (favoriler = [{ id: 1, ad: 'Kahve', satisFiyati: 120 }]) =>
  mount(PosFavoriGrid, {
    props: { favoriler },
    global: { plugins: [i18n] }
  })

describe('PosFavoriGrid', () => {
  it('favori yoksa render edilmez', () => {
    const w = kur([])
    expect(w.find('[data-test="favori-section"]').exists()).toBe(false)
  })

  it('favori urunleri fiyat ve kisayol etiketiyle gosterir', () => {
    const w = kur()
    expect(w.findAll('[data-test="favori-chip"]')).toHaveLength(1)
    expect(w.text()).toContain('Kahve')
    expect(w.text()).toContain('Alt+1')
  })

  it('secilince urunle birlikte sec olayini yayar', async () => {
    const w = kur()
    await w.find('.favori-sec').trigger('click')
    expect(w.emitted('sec')[0][0].id).toBe(1)
  })

  it('cikar dugmesi cikar olayini id ile yayar', async () => {
    const w = kur()
    await w.find('[data-test="favori-cikar"]').trigger('click')
    expect(w.emitted('cikar')[0]).toEqual([1])
  })
})
