import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { nextTick } from 'vue'
import { mount, flushPromises } from '@vue/test-utils'
import i18n from '../../../i18n.js'

const api = vi.hoisted(() => ({
  dosyaYedekAPI: {
    durum: vi.fn(),
    kaydet: vi.fn(),
    testEt: vi.fn(),
    calistir: vi.fn()
  }
}))
vi.mock('../../../api/index.js', () => api)

const toast = vi.hoisted(() => ({
  basarili: vi.fn(),
  hata: vi.fn(),
  uyari: vi.fn(),
  bilgi: vi.fn()
}))
vi.mock('../../../composables/useToastBildirim.js', () => ({
  useToastBildirim: () => toast
}))

import DosyaYedekBolumu from '../DosyaYedekBolumu.vue'

const ceviri = (key) => i18n.global.t(`sistem.sistem__yedekleme.bulut.${key}`)

const stubs = {
  Button: {
    props: ['label', 'loading', 'disabled', 'type'],
    emits: ['click'],
    template:
      '<button :type="type || \'button\'" :disabled="disabled" @click="$emit(\'click\')">{{ label }}</button>'
  },
  Select: {
    props: ['modelValue', 'options'],
    emits: ['update:modelValue'],
    template:
      '<input class="select-stub" :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value)" />'
  },
  InputText: {
    props: ['modelValue'],
    emits: ['update:modelValue'],
    template:
      '<input class="input-stub" :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value)" />'
  },
  ToggleSwitch: {
    props: ['modelValue'],
    emits: ['update:modelValue'],
    template:
      '<input type="checkbox" class="toggle-stub" :checked="modelValue" @change="$emit(\'update:modelValue\', $event.target.checked)" />'
  }
}

const kur = () =>
  mount(DosyaYedekBolumu, {
    global: { plugins: [i18n], stubs }
  })

const temelConfig = (ek = {}) => ({
  aktif: true,
  remote: 'gdrive:',
  hedefKlasor: 'RasPel/Yedek',
  gunlukSaat: '03:10',
  sonDurum: 'BASARILI',
  calisiyor: false,
  sonBaslama: '2026-12-31 03:10:00',
  sonBitis: '2026-12-31 03:12:00',
  sonBasari: '2026-12-31 03:12:00',
  sonHata: null,
  sonNesneSayisi: 42,
  sonBoyut: 2048,
  surumSaklamaGun: 30,
  remotes: ['gdrive:', 'b2:'],
  rcloneHata: null,
  rcloneSurum: 'rclone v1.68.1',
  sonOtomatikTarih: '2026-12-31',
  ...ek
})

describe('DosyaYedekBolumu', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    api.dosyaYedekAPI.durum.mockResolvedValue({ data: temelConfig() })
    api.dosyaYedekAPI.kaydet.mockResolvedValue({ data: temelConfig() })
    api.dosyaYedekAPI.testEt.mockResolvedValue({ data: { basarili: true, mesaj: 'Tamam' } })
    api.dosyaYedekAPI.calistir.mockResolvedValue({ data: { baslatildi: true, mesaj: 'Basladi' } })
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it('ayarlari yukler, formu doldurur ve durum ozetini gosterir', async () => {
    const w = kur()
    await flushPromises()

    expect(api.dosyaYedekAPI.durum).toHaveBeenCalledTimes(1)
    expect(w.vm.form).toMatchObject({
      aktif: true,
      remote: 'gdrive:',
      hedefKlasor: 'RasPel/Yedek',
      gunlukSaat: '03:10'
    })

    const rozet = w.find('[data-test="dosya-yedek-rozet"]')
    expect(rozet.classes()).toContain('sm-rozet--iyi')
    expect(rozet.text()).toContain(ceviri('durumBasarili'))
    expect(w.find('[data-test="dosya-yedek-nesne-sayisi"]').text()).toBe('42')
    expect(w.find('[data-test="dosya-yedek-boyut"]').text()).toBe('2 KB')
    expect(w.find('[data-test="dosya-yedek-rclone-surum"]').text()).toContain('rclone v1.68.1')
    expect(w.find('[data-test="dosya-yedek-plan"]').text()).toContain('03:10')
    expect(w.find('[data-test="dosya-yedek-plan"]').text()).toContain('2026-12-31')
    expect(w.find('[data-test="dosya-yedek-kaydedilmedi"]').exists()).toBe(false)
    expect(w.find('[data-test="dosya-yedek-rclone-uyari"]').exists()).toBe(false)
  })

  it('kaydeder, formdaki degerleri gonderir ve durumu gunceller', async () => {
    api.dosyaYedekAPI.durum.mockResolvedValue({
      data: temelConfig({
        aktif: false,
        remote: '',
        sonDurum: 'HIC',
        sonBasari: null,
        sonNesneSayisi: 0,
        sonBoyut: 0,
        sonOtomatikTarih: null,
        remotes: ['gdrive:']
      })
    })
    const w = kur()
    await flushPromises()

    w.vm.form.aktif = true
    w.vm.form.remote = ' gdrive: '
    w.vm.form.gunlukSaat = '04:15'
    await nextTick()
    expect(w.find('[data-test="dosya-yedek-kaydedilmedi"]').exists()).toBe(true)

    api.dosyaYedekAPI.kaydet.mockResolvedValue({
      data: temelConfig({ aktif: true, remote: 'gdrive:', gunlukSaat: '04:15' })
    })
    await w.vm.kaydet()
    await flushPromises()

    expect(api.dosyaYedekAPI.kaydet).toHaveBeenCalledWith({
      aktif: true,
      remote: 'gdrive:',
      hedefKlasor: 'RasPel/Yedek',
      gunlukSaat: '04:15'
    })
    expect(toast.basarili).toHaveBeenCalledWith(ceviri('bulutKaydedildi'))
    expect(w.find('[data-test="dosya-yedek-kaydedilmedi"]').exists()).toBe(false)
  })

  it('aktif yedekte remote bos veya saat hataliysa kaydetmez', async () => {
    api.dosyaYedekAPI.durum.mockResolvedValue({
      data: temelConfig({ aktif: false, remote: '', sonDurum: 'HIC' })
    })
    const w = kur()
    await flushPromises()

    w.vm.form.aktif = true
    await w.vm.kaydet()
    expect(api.dosyaYedekAPI.kaydet).not.toHaveBeenCalled()
    expect(toast.uyari).toHaveBeenCalledWith(ceviri('remoteZorunlu'))

    toast.uyari.mockClear()
    w.vm.form.remote = 'gdrive:'
    w.vm.form.gunlukSaat = '25:99'
    await w.vm.kaydet()
    expect(api.dosyaYedekAPI.kaydet).not.toHaveBeenCalled()
    expect(toast.uyari).toHaveBeenCalledWith(ceviri('saatGecersiz'))
  })

  it('baglanti testi formdaki remote ve klasoru gonderir, hata mesajini gosterir', async () => {
    const w = kur()
    await flushPromises()

    w.vm.form.remote = 'b2:'
    w.vm.form.hedefKlasor = 'Deneme'
    api.dosyaYedekAPI.testEt.mockResolvedValueOnce({ data: { basarili: true, mesaj: 'Tamam' } })
    await w.vm.baglantiTest()
    expect(api.dosyaYedekAPI.testEt).toHaveBeenCalledWith({ remote: 'b2:', hedefKlasor: 'Deneme' })
    expect(toast.basarili).toHaveBeenCalledWith('Tamam')

    api.dosyaYedekAPI.testEt.mockRejectedValueOnce({ response: { data: { message: 'yetki yok' } } })
    await w.vm.baglantiTest()
    expect(toast.hata).toHaveBeenCalledWith('yetki yok')
  })

  it('kaydedilmemis degisiklik varken manuel yedegi baslatmaz', async () => {
    const w = kur()
    await flushPromises()

    w.vm.form.gunlukSaat = '05:00'
    await w.vm.simdiYedekle()
    expect(api.dosyaYedekAPI.calistir).not.toHaveBeenCalled()
    expect(toast.uyari).toHaveBeenCalledWith(ceviri('onceKaydet'))
  })

  it('manuel yedegi baslatir, 5 saniyede bir poll eder ve tamamlaninca durur', async () => {
    vi.useFakeTimers({ toFake: ['setInterval', 'clearInterval'] })
    const w = kur()
    await flushPromises()
    expect(w.vm.calisiyorMu).toBe(false)

    api.dosyaYedekAPI.durum.mockReset()
    api.dosyaYedekAPI.calistir.mockResolvedValue({ data: { baslatildi: true, mesaj: 'Basladi' } })
    api.dosyaYedekAPI.durum
      .mockResolvedValueOnce({
        data: temelConfig({ calisiyor: true, sonDurum: 'CALISIYOR' })
      })
      .mockResolvedValueOnce({
        data: temelConfig({ calisiyor: true, sonDurum: 'CALISIYOR' })
      })
      .mockResolvedValueOnce({ data: temelConfig({ calisiyor: false, sonDurum: 'BASARILI' }) })

    await w.vm.simdiYedekle()
    await flushPromises()

    expect(api.dosyaYedekAPI.calistir).toHaveBeenCalledTimes(1)
    expect(toast.bilgi).toHaveBeenCalledWith('Basladi')
    expect(w.vm.calisiyorMu).toBe(true)
    expect(api.dosyaYedekAPI.durum).toHaveBeenCalledTimes(1)

    vi.advanceTimersByTime(5000)
    await flushPromises()
    expect(api.dosyaYedekAPI.durum).toHaveBeenCalledTimes(2)
    expect(w.vm.calisiyorMu).toBe(true)

    vi.advanceTimersByTime(5000)
    await flushPromises()
    expect(api.dosyaYedekAPI.durum).toHaveBeenCalledTimes(3)
    expect(w.vm.calisiyorMu).toBe(false)
    expect(toast.basarili).toHaveBeenCalledWith(ceviri('calismaTamam'))

    vi.advanceTimersByTime(15000)
    await flushPromises()
    expect(api.dosyaYedekAPI.durum).toHaveBeenCalledTimes(3)
    w.unmount()
  })

  it('bilesen kaldirilinca polling zamanlayicisini temizler', async () => {
    vi.useFakeTimers({ toFake: ['setInterval', 'clearInterval'] })
    api.dosyaYedekAPI.durum.mockResolvedValue({
      data: temelConfig({ calisiyor: true, sonDurum: 'CALISIYOR' })
    })
    const w = kur()
    await flushPromises()
    expect(api.dosyaYedekAPI.durum).toHaveBeenCalledTimes(1)

    w.unmount()
    vi.advanceTimersByTime(15000)
    await flushPromises()
    expect(api.dosyaYedekAPI.durum).toHaveBeenCalledTimes(1)
  })

  it('403 dondugunde aciklayici yetkisiz mesaji gosterir ve aksiyonlari gizler', async () => {
    api.dosyaYedekAPI.durum.mockRejectedValue({ response: { status: 403 } })
    const w = kur()
    await flushPromises()

    expect(w.vm.yetkisiz).toBe(true)
    const kutu = w.find('[data-test="dosya-yedek-yetkisiz"]')
    expect(kutu.exists()).toBe(true)
    expect(kutu.text()).toContain(ceviri('bulutYetkisiz'))
    expect(w.find('[data-test="dosya-yedek-kaydet"]').exists()).toBe(false)
    expect(w.find('[data-test="dosya-yedek-test"]').exists()).toBe(false)
    expect(toast.hata).not.toHaveBeenCalled()
  })

  it('aksiyon sirasinda 403 gelirse bölüm cökmeden yetkisiz durumuna gecer', async () => {
    const w = kur()
    await flushPromises()

    api.dosyaYedekAPI.kaydet.mockRejectedValue({ response: { status: 403 } })
    await w.vm.kaydet()
    await flushPromises()

    expect(w.vm.yetkisiz).toBe(true)
    expect(w.find('[data-test="dosya-yedek-yetkisiz"]').exists()).toBe(true)
    expect(toast.hata).not.toHaveBeenCalled()
  })

  it('rclone hatasi veya bos remote listesinde kurulum uyarisi ve son hatayi gosterir', async () => {
    api.dosyaYedekAPI.durum.mockResolvedValue({
      data: temelConfig({
        sonDurum: 'BASARISIZ',
        sonHata: 'disk dolu',
        rcloneHata: 'rclone bulunamadi',
        remotes: [],
        rcloneSurum: null
      })
    })
    const w = kur()
    await flushPromises()

    const uyari = w.find('[data-test="dosya-yedek-rclone-uyari"]')
    expect(uyari.exists()).toBe(true)
    expect(uyari.text()).toContain('docker compose exec backend rclone config')
    expect(uyari.text()).toContain(ceviri('rcloneKimlikNotu'))
    expect(uyari.text()).toContain('rclone bulunamadi')
    expect(w.find('[data-test="dosya-yedek-rclone-surum"]').exists()).toBe(false)

    expect(w.find('[data-test="dosya-yedek-son-hata"]').text()).toContain('disk dolu')
    expect(w.find('[data-test="dosya-yedek-rozet"]').classes()).toContain('sm-rozet--kotu')
  })

  it('rcloneHata olmasa da remote listesi bossa uyari gosterir', async () => {
    api.dosyaYedekAPI.durum.mockResolvedValue({
      data: temelConfig({ remotes: [], rcloneHata: null })
    })
    const w = kur()
    await flushPromises()

    expect(w.find('[data-test="dosya-yedek-rclone-uyari"]').exists()).toBe(true)
  })
})
