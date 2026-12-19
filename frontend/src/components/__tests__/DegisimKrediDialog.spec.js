import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import i18n from '../../i18n.js'

const liste = vi.hoisted(() => vi.fn())
vi.mock('../../api/index.js', () => ({ degisimKrediAPI: { liste } }))

import DegisimKrediDialog from '../DegisimKrediDialog.vue'

const AppDialogStub = {
  props: ['visible', 'header'],
  template: '<div v-if="visible" class="dialog"><h2>{{ header }}</h2><slot /></div>'
}

describe('DegisimKrediDialog', () => {
  beforeEach(() => {
    liste.mockReset()
  })

  it('cari icin degisim kredilerini ozet ve tabloyla gosterir', async () => {
    liste.mockResolvedValue({
      data: [
        { id: 1, iadeId: 10, tutar: 500, kullanilanTutar: 200, kalanTutar: 300, durum: 'ACIK', olusturmaTarihi: '2026-12-19T10:00:00' },
        { id: 2, iadeId: 11, tutar: 100, kullanilanTutar: 100, kalanTutar: 0, durum: 'KAPALI', olusturmaTarihi: '2026-12-18T10:00:00' },
        { id: 3, iadeId: 12, tutar: 50, kullanilanTutar: 0, kalanTutar: 50, durum: 'IPTAL', olusturmaTarihi: '2026-12-17T10:00:00' }
      ]
    })
    const w = mount(DegisimKrediDialog, {
      props: { visible: true, cariHesapId: 5, cariHesapAd: 'Ayşe Market' },
      global: { plugins: [i18n], stubs: { AppDialog: AppDialogStub } }
    })
    await flushPromises()

    expect(liste).toHaveBeenCalledWith(5)
    expect(w.find('[data-test="dk-acik-kalan"]').text()).toContain('300,00')
    expect(w.text()).toContain('Ayşe Market')
    expect(w.findAll('tbody tr')).toHaveLength(3)
    expect(w.text()).toContain('#10')
    expect(w.text()).toContain(i18n.global.t('degisimKredi.durumAcik'))
    expect(w.text()).toContain(i18n.global.t('degisimKredi.durumIptal'))
  })

  it('kayit yoksa bos durum gosterir', async () => {
    liste.mockResolvedValue({ data: [] })
    const w = mount(DegisimKrediDialog, {
      props: { visible: true, cariHesapId: 5, cariHesapAd: '' },
      global: { plugins: [i18n], stubs: { AppDialog: AppDialogStub } }
    })
    await flushPromises()

    expect(w.text()).toContain(i18n.global.t('degisimKredi.bos'))
    expect(w.findAll('tbody tr')).toHaveLength(0)
  })
})
