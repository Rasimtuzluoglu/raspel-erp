import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import i18n from '../../../i18n.js'
import { stubs, kullanicilar, roller } from './testYardimci.js'

const api = vi.hoisted(() => ({
  istisnaAPI: { olustur: vi.fn() }
}))
const toastMocks = vi.hoisted(() => ({
  basarili: vi.fn(),
  hata: vi.fn(),
  uyari: vi.fn(),
  bilgi: vi.fn()
}))

vi.mock('../../../api/index.js', () => api)
vi.mock('../../../composables/useToastBildirim.js', () => ({
  useToastBildirim: () => toastMocks
}))

import ManuelIstisnaDialog from '../ManuelIstisnaDialog.vue'

const kur = (props = {}) =>
  mount(ManuelIstisnaDialog, {
    props: { visible: true, kullanicilar, roller, ...props },
    global: { plugins: [i18n], stubs }
  })

describe('ManuelIstisnaDialog', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    api.istisnaAPI.olustur.mockResolvedValue({ data: { id: 77 } })
  })

  it('baslik zorunludur', async () => {
    const w = kur()
    await w.find('[data-test="istisna-manuel-kaydet"]').trigger('click')
    expect(toastMocks.uyari).toHaveBeenCalledWith('Başlık zorunludur.')
    expect(api.istisnaAPI.olustur).not.toHaveBeenCalled()
  })

  it('tum alanlari payload olarak gonderir ve olusturuldu olayini yayar', async () => {
    const w = kur()
    await w.find('#istisna-manuel-baslik').setValue('Manuel vaka')
    await w.find('#istisna-manuel-aciklama').setValue('Aciklama metni')
    await w.find('#istisna-manuel-kategori').setValue('STOK')
    await w.find('#istisna-manuel-onem').setValue('YUKSEK')
    await w.find('#istisna-manuel-son-tarih').setValue('2026-12-31')
    await w.find('#istisna-manuel-sorumlu-kullanici').setValue('5')
    await w.find('#istisna-manuel-kaynak-turu').setValue(' STOK ')
    await w.find('#istisna-manuel-kaynak-id').setValue('123')
    await w.find('#istisna-manuel-kaynak-no').setValue('STK-1')
    await w.find('[data-test="istisna-manuel-adim-ekle"]').trigger('click')
    const satir = w.find('.ist-adim-satiri')
    await satir.findAll('input.input-stub')[0].setValue('Adim 1')
    await satir.findAll('input.input-stub')[1].setValue('Adim aciklama')
    await satir.find('input[type="checkbox"]').setValue(true)
    await w.find('[data-test="istisna-manuel-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.istisnaAPI.olustur).toHaveBeenCalledWith({
      baslik: 'Manuel vaka',
      aciklama: 'Aciklama metni',
      kategori: 'STOK',
      onem: 'YUKSEK',
      sonTarih: '2026-12-31',
      sorumluKullaniciId: 5,
      sorumluRol: undefined,
      kaynakTuru: 'STOK',
      kaynakId: 123,
      kaynakNo: 'STK-1',
      adimlar: [{ baslik: 'Adim 1', aciklama: 'Adim aciklama', zorunlu: true }]
    })
    expect(w.emitted('update:visible').at(-1)).toEqual([false])
    expect(w.emitted('olusturuldu').at(-1)).toEqual([{ id: 77 }])
    expect(toastMocks.basarili).toHaveBeenCalledWith('İstisna oluşturuldu.')
  })

  it('rol secimi kullaniciyi temizler ve son tarih bos ise gonderilmez', async () => {
    const w = kur()
    await w.find('#istisna-manuel-baslik').setValue('Rol kuyrugu')
    await w.find('#istisna-manuel-sorumlu-kullanici').setValue('6')
    await w.find('#istisna-manuel-sorumlu-rol').setValue('FINANS')
    await w.find('[data-test="istisna-manuel-kaydet"]').trigger('click')
    await flushPromises()
    const govde = api.istisnaAPI.olustur.mock.calls[0][0]
    expect(govde.sorumluKullaniciId).toBeUndefined()
    expect(govde.sorumluRol).toBe('FINANS')
    expect(govde.sonTarih).toBeUndefined()
    expect(govde.adimlar).toBeUndefined()
  })

  it('kullanici secimi rolu temizler', async () => {
    const w = kur()
    await w.find('#istisna-manuel-baslik').setValue('Kullanici')
    await w.find('#istisna-manuel-sorumlu-rol').setValue('FINANS')
    await w.find('#istisna-manuel-sorumlu-kullanici').setValue('5')
    await w.find('[data-test="istisna-manuel-kaydet"]').trigger('click')
    await flushPromises()
    const govde = api.istisnaAPI.olustur.mock.calls[0][0]
    expect(govde.sorumluKullaniciId).toBe(5)
    expect(govde.sorumluRol).toBeUndefined()
  })

  it('bos baslikli adim varsa engeller', async () => {
    const w = kur()
    await w.find('#istisna-manuel-baslik').setValue('Adimli')
    await w.find('[data-test="istisna-manuel-adim-ekle"]').trigger('click')
    const satir = w.find('.ist-adim-satiri')
    await satir.findAll('input.input-stub')[0].setValue('')
    await satir.findAll('input.input-stub')[1].setValue('Aciklama var')
    await w.find('[data-test="istisna-manuel-kaydet"]').trigger('click')
    expect(toastMocks.uyari).toHaveBeenCalledWith('Her adımın başlığı zorunludur.')
    expect(api.istisnaAPI.olustur).not.toHaveBeenCalled()
  })

  it('API hatasini toast ile gosterir', async () => {
    api.istisnaAPI.olustur.mockRejectedValueOnce({ response: { status: 403 } })
    const w = kur()
    await w.find('#istisna-manuel-baslik').setValue('Hata')
    await w.find('[data-test="istisna-manuel-kaydet"]').trigger('click')
    await flushPromises()
    expect(toastMocks.hata).toHaveBeenCalledWith('Bu işlem için yetkiniz yok.')
  })

  it('yeniden acildiginda formu sifirlar', async () => {
    const w = kur({ visible: false })
    await w.setProps({ visible: true })
    await w.find('#istisna-manuel-baslik').setValue('Eski')
    await w.setProps({ visible: false })
    await w.setProps({ visible: true })
    expect(w.find('#istisna-manuel-baslik').element.value).toBe('')
  })
})
