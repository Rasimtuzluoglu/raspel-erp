import { describe, it, expect } from 'vitest'
import fs from 'node:fs'
import path from 'node:path'
import { mount } from '@vue/test-utils'
import i18n from '../i18n.js'
import LoginPreview from '../components/LoginPreview.vue'

describe('LoginPreview', () => {
  it('sekme etiketleri icerik genisliginin altina sikismaz (tasmasiz yerlesim)', () => {
    const kaynak = fs.readFileSync(
      path.join(process.cwd(), 'src/components/LoginPreview.vue'),
      'utf8'
    )
    const kural = kaynak.match(/\.preview-tab\s*\{[^}]*\}/)
    expect(kural, '.preview-tab kurali bulunamadi').toBeTruthy()
    const govde = kural[0]
    expect(govde).toMatch(/flex:\s*1\s+1\s+auto/)
    expect(govde).toMatch(/min-width:\s*max-content/)
    expect(govde).not.toMatch(/min-width:\s*0\s*;/)
    // Uzun etiket ("AI Asistan") kirpilmamali; satir sonu bolunmesi icin kapsayici sarar.
    expect(govde).toMatch(/white-space:\s*nowrap/)
    expect(kaynak).toMatch(/\.preview-tabs\s*\{[^}]*flex-wrap:\s*wrap/s)
  })

  it('alti sekme ile render edilir ve sekme degistirilebilir', async () => {
    const wrapper = mount(LoginPreview, { global: { plugins: [i18n] } })

    const sekmeler = wrapper.findAll('.preview-tab')
    expect(sekmeler.length).toBe(6)
    expect(sekmeler[5].text()).toContain('AI Asistan')
    expect(wrapper.find('.preview-tab.aktif').text()).toContain('Panel')

    await sekmeler[1].trigger('click')
    expect(wrapper.find('.preview-tab.aktif').text()).toContain('e-Fatura')
    expect(wrapper.find('.preview-caption').text().length).toBeGreaterThan(0)

    await sekmeler[3].trigger('click')
    expect(wrapper.find('.preview-tab.aktif').text()).toContain('Üretim')

    wrapper.unmount()
  })
})
