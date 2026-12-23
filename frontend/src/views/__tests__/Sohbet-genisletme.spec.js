import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import ToastService from 'primevue/toastservice'
import ConfirmationService from 'primevue/confirmationservice'
import i18n from '../../i18n.js'
import { useAuthStore } from '../../stores/authStore.js'

const mocks = vi.hoisted(() => {
  const fn = () => vi.fn()
  return {
    sohbetAPI: {
      sonMesajlar: fn(),
      okunmamis: fn(),
      okunduGenel: fn(),
      gonder: fn(),
      mesajSil: fn(),
      aiSorgu: fn(),
      aiOcr: fn(),
      aiDashboardOzet: fn(),
      dosya: fn()
    },
    sohbetOdaAPI: {
      odalar: fn(),
      olustur: fn(),
      guncelle: fn(),
      sil: fn(),
      katil: fn(),
      ayril: fn(),
      uyeEkle: fn(),
      uyeCikar: fn(),
      mesajlar: fn(),
      mesajGonder: fn(),
      mesajSil: fn(),
      okundu: fn(),
      dosyaYukle: fn()
    },
    sohbetEkAPI: {
      baglamOdasi: fn(),
      sabitler: fn(),
      sabitle: fn(),
      sabitleKaldir: fn(),
      okuyanlar: fn(),
      okuyanSayilari: fn(),
      ara: fn(),
      gorevOlustur: fn(),
      hatirlaticiOlustur: fn(),
      baglantilar: fn(),
      gorevTamamla: fn(),
      dosyalar: fn(),
      dosyaArsivle: fn()
    },
    aiConfigAPI: { getConfig: fn() },
    kullaniciAPI: { getAll: fn() }
  }
})

vi.mock('../../api/index.js', () => ({
  ...mocks,
  apiClient: { get: vi.fn(), post: vi.fn(), put: vi.fn(), delete: vi.fn(), patch: vi.fn() },
  sirketAPI: { getAktif: vi.fn(() => Promise.resolve({ data: [] })) }
}))

const mesaj = (id, ek = {}) => ({
  id,
  kullaniciId: 2,
  kullaniciAd: 'Ali Veli',
  mesaj: `Mesaj ${id}`,
  olusturmaTarihi: '2026-12-23T10:00:00',
  ...ek
})

const oda = (ek = {}) => ({
  id: 5,
  ad: 'Satış Ekibi',
  tur: 'DEPARTMAN',
  departmanKodu: 'SATIS',
  ozel: false,
  duyuruModu: false,
  uyeMi: true,
  uyeSayisi: 2,
  olusturanKullaniciId: 99,
  okunmamisSayisi: 0,
  uyeler: [
    { kullaniciId: 1, kullaniciAd: 'Test', rol: 'UYE' },
    { kullaniciId: 2, kullaniciAd: 'Ali Veli', rol: 'UYE' }
  ],
  ...ek
})

const stubs = {
  Button: {
    props: ['label', 'icon', 'disabled', 'loading'],
    template:
      '<button type="button" v-bind="$attrs" :disabled="disabled"><slot />{{ label }}</button>'
  },
  InputText: {
    props: ['modelValue', 'disabled'],
    emits: ['update:modelValue', 'keyup', 'input'],
    template:
      '<input v-bind="$attrs" :value="modelValue" :disabled="disabled" @input="$emit(\'update:modelValue\', $event.target.value)" @keyup="$emit(\'keyup\', $event)" />'
  },
  SelectButton: true,
  Dropdown: true,
  MultiSelect: true,
  InputSwitch: true,
  ToggleSwitch: true,
  Tag: {
    props: ['value'],
    template: '<span class="tag-stub">{{ value }}</span>'
  },
  Dialog: true,
  Textarea: true,
  SkeletonLoader: true,
  EmptyState: {
    props: ['message'],
    template: '<div class="empty-state-stub">{{ message }}</div>'
  },
  AppSegment: true
}

const kur = async (rol = 'ADMIN') => {
  const pinia = createPinia()
  setActivePinia(pinia)
  const auth = useAuthStore()
  auth.kullanici = { id: 1, role: rol, displayName: 'Test Kullanıcı' }
  auth.sirketId = 1
  const Sohbet = (await import('../Sohbet.vue')).default
  const wrapper = mount(Sohbet, {
    global: {
      stubs,
      plugins: [pinia, ToastService, ConfirmationService, i18n],
      mocks: { $router: undefined }
    }
  })
  await flushPromises()
  return wrapper
}

const ekipModunaGec = async (wrapper) => {
  wrapper.vm.$.setupState.aktifMod = 'ekip'
  await flushPromises()
}

const odayiSec = async (wrapper, ad = 'Satış Ekibi') => {
  const btn = wrapper.findAll('.oda-ogesi').find((b) => b.text().includes(ad))
  expect(btn, `oda butonu ${ad}`).toBeTruthy()
  await btn.trigger('click')
  await flushPromises()
}

const varsayilanMocklar = (odaVerisi = oda()) => {
  mocks.sohbetAPI.sonMesajlar.mockResolvedValue({ data: [] })
  mocks.sohbetAPI.okunmamis.mockResolvedValue({ data: { okunmamis: 0 } })
  mocks.sohbetAPI.okunduGenel.mockResolvedValue({ data: {} })
  mocks.sohbetAPI.gonder.mockImplementation((govde) =>
    Promise.resolve({ data: mesaj(900, { kullaniciId: 1, ...govde }) })
  )
  mocks.sohbetAPI.dosya.mockResolvedValue({ data: { url: '/api/uploads/sohbet/ses.webm' } })
  mocks.sohbetOdaAPI.odalar.mockResolvedValue({ data: [odaVerisi] })
  mocks.sohbetOdaAPI.mesajlar.mockResolvedValue({ data: [mesaj(101), mesaj(102)] })
  mocks.sohbetOdaAPI.mesajGonder.mockImplementation((odaId, govde) =>
    Promise.resolve({
      data: mesaj(700, { kullaniciId: 1, odaId, ...govde })
    })
  )
  mocks.sohbetOdaAPI.okundu.mockResolvedValue({ data: {} })
  mocks.sohbetOdaAPI.dosyaYukle.mockResolvedValue({
    data: { url: '/api/uploads/sohbet/ses-1.webm' }
  })
  mocks.sohbetEkAPI.sabitler.mockResolvedValue({
    data: [
      {
        id: 1,
        odaId: 5,
        mesajId: 101,
        mesaj: 'Önemli duyuru',
        dosyaUrl: null,
        sabitleyenAd: 'Test'
      }
    ]
  })
  mocks.sohbetEkAPI.sabitle.mockImplementation((odaId, mesajId) =>
    Promise.resolve({ data: { id: 2, odaId, mesajId, mesaj: 'Yeni sabit' } })
  )
  mocks.sohbetEkAPI.sabitleKaldir.mockResolvedValue({ data: {} })
  mocks.sohbetEkAPI.okuyanSayilari.mockResolvedValue({ data: { 101: 2, 102: 0 } })
  mocks.sohbetEkAPI.okuyanlar.mockResolvedValue({
    data: [{ kullaniciId: 2, kullaniciAd: 'Ali Veli', avatarUrl: null, okumaTarihi: '2026-12-23T10:05:00' }]
  })
  mocks.sohbetEkAPI.baglantilar.mockResolvedValue({ data: { gorevler: [], hatirlaticilar: [] } })
  mocks.sohbetEkAPI.gorevOlustur.mockImplementation((mesajId, data) =>
    Promise.resolve({
      data: {
        baglantiId: 11,
        mesajId,
        odaId: 5,
        gorevId: 55,
        baslik: data.baslik,
        aciklama: data.aciklama,
        bitisTarihi: data.bitisTarihi,
        oncelik: data.oncelik,
        durum: 'BEKLIYOR',
        atananKullaniciId: data.kullaniciId,
        atananKullaniciAd: 'Ali Veli',
        olusturanKullaniciId: 1,
        olusturmaTarihi: '2026-12-23T10:10:00'
      }
    })
  )
  mocks.sohbetEkAPI.hatirlaticiOlustur.mockImplementation((mesajId, data) =>
    Promise.resolve({
      data: {
        baglantiId: 12,
        mesajId,
        odaId: 5,
        hatirlaticiId: 66,
        baslik: data.baslik,
        hatirlatmaZamani: data.hatirlatmaZamani,
        bildirildi: false,
        olusturanKullaniciId: 1,
        olusturmaTarihi: '2026-12-23T10:10:00'
      }
    })
  )
  mocks.aiConfigAPI.getConfig.mockResolvedValue({ data: { durum: 'KAPALI' } })
  mocks.kullaniciAPI.getAll.mockResolvedValue({
    data: { content: [{ id: 1, displayName: 'Test Kullanıcı' }, { id: 2, displayName: 'Ali Veli' }] }
  })
}

describe('Sohbet genisletme', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    window.history.replaceState({}, '', '/')
    varsayilanMocklar()
  })

  it('oda secilince sabit mesajlar cubugu ve okundu sayisi gorunur; okuyanlar listelenir', async () => {
    const wrapper = await kur('ADMIN')
    await ekipModunaGec(wrapper)
    await odayiSec(wrapper)

    expect(mocks.sohbetEkAPI.sabitler).toHaveBeenCalledWith(5)
    expect(wrapper.find('.sabit-bar').exists()).toBe(true)
    expect(wrapper.find('.sabit-bar').text()).toContain('Önemli duyuru')

    const goruldu = wrapper.findAll('.goruldu-btn')
    expect(goruldu.length).toBe(1)
    expect(goruldu[0].text()).toContain('Görüldü · 2')

    await goruldu[0].trigger('click')
    await flushPromises()
    expect(mocks.sohbetEkAPI.okuyanlar).toHaveBeenCalledWith(101)
    expect(wrapper.vm.$.setupState.okuyanlarListe[0].kullaniciAd).toBe('Ali Veli')
    expect(wrapper.vm.$.setupState.okuyanlarDialogAc).toBe(true)
    wrapper.unmount()
  })

  it('?oda= query parametresi odayi secer ve adresten temizlenir', async () => {
    window.history.replaceState({}, '', '/sohbet?oda=5')
    const wrapper = await kur('USER')
    await flushPromises()
    expect(mocks.sohbetOdaAPI.mesajlar).toHaveBeenCalledWith(5, expect.any(Object))
    expect(wrapper.vm.$.setupState.seciliOdaId).toBe(5)
    expect(window.location.search).not.toContain('oda=')
    wrapper.unmount()
  })

  it('duyuru kanalinda yetkisiz kullanicida besteci kilitlenir ve bilgi bandi gorunur', async () => {
    varsayilanMocklar(oda({ duyuruModu: true }))
    const wrapper = await kur('USER')
    await ekipModunaGec(wrapper)
    await odayiSec(wrapper)

    expect(wrapper.find('.duyuru-bilgi').text()).toContain('yalnızca yetkililer')
    expect(wrapper.find('.mesaj-giris').classes()).toContain('duyuru-kilitli')
    const input = wrapper.find('.mesaj-input')
    expect(input.attributes('disabled')).toBeDefined()

    wrapper.vm.$.setupState.yeniMesaj = 'yazilmamali'
    await wrapper.vm.$.setupState.gonder()
    await flushPromises()
    expect(mocks.sohbetOdaAPI.mesajGonder).not.toHaveBeenCalled()
    wrapper.unmount()
  })

  it('duyuru kanalinda yonetici yazabilir', async () => {
    varsayilanMocklar(oda({ duyuruModu: true, olusturanKullaniciId: 1 }))
    const wrapper = await kur('ADMIN')
    await ekipModunaGec(wrapper)
    await odayiSec(wrapper)
    expect(wrapper.find('.duyuru-bilgi').exists()).toBe(false)
    expect(wrapper.find('.mesaj-giris').classes()).not.toContain('duyuru-kilitli')
    wrapper.unmount()
  })

  it('ic not secilince icNot alani gonderilir ve balon farkli isaretlenir', async () => {
    const wrapper = await kur('ADMIN')
    await ekipModunaGec(wrapper)
    await odayiSec(wrapper)

    wrapper.vm.$.setupState.yeniMesaj = 'Musteriye gitmesin'
    wrapper.vm.$.setupState.icNot = true
    await wrapper.vm.$.setupState.gonder()
    await flushPromises()

    expect(mocks.sohbetOdaAPI.mesajGonder).toHaveBeenCalledWith(5, {
      mesaj: 'Musteriye gitmesin',
      icNot: true
    })
    const balon = wrapper.findAll('.mesaj').find((m) => m.text().includes('Musteriye gitmesin'))
    expect(balon.classes()).toContain('ic-not')
    expect(balon.find('.mesaj-ic-not').text()).toContain('müşteriye gösterilmez')
    wrapper.unmount()
  })

  it('sesli mesaj kaydeder, yukler ve SESLI mesaj olarak gonderir', async () => {
    const track = { stop: vi.fn() }
    Object.defineProperty(navigator, 'mediaDevices', {
      configurable: true,
      value: { getUserMedia: vi.fn(() => Promise.resolve({ getTracks: () => [track] })) }
    })
    class FakeMediaRecorder {
      constructor(stream) {
        this.stream = stream
        this.state = 'inactive'
        this.mimeType = 'audio/webm'
      }
      start() {
        this.state = 'recording'
      }
      stop() {
        this.state = 'inactive'
        if (this.ondataavailable) this.ondataavailable({ data: new Blob(['ses'], { type: 'audio/webm' }) })
        if (this.onstop) this.onstop()
      }
    }
    window.MediaRecorder = FakeMediaRecorder

    const wrapper = await kur('ADMIN')
    await ekipModunaGec(wrapper)
    await odayiSec(wrapper)

    await wrapper.vm.$.setupState.sesKaydiniBaslat()
    await flushPromises()
    expect(wrapper.vm.$.setupState.sesKaydediyor).toBe(true)
    expect(wrapper.find('.ses-kayit-cubugu').exists()).toBe(true)

    await wrapper.vm.$.setupState.sesKaydiniBitirVeGonder()
    await flushPromises()

    expect(mocks.sohbetOdaAPI.dosyaYukle).toHaveBeenCalledWith(5, expect.any(File))
    expect(mocks.sohbetOdaAPI.mesajGonder).toHaveBeenCalledWith(
      5,
      expect.objectContaining({
        tur: 'SESLI',
        mesaj: '',
        dosyaUrl: '/api/uploads/sohbet/ses-1.webm',
        sesSuresiMs: expect.any(Number)
      })
    )
    expect(track.stop).toHaveBeenCalled()
    expect(wrapper.vm.$.setupState.sesKaydediyor).toBe(false)
    expect(wrapper.vm.$.setupState.sesGonderiliyor).toBe(false)
    wrapper.unmount()
  })

  it('mesajdan gorev ve hatirlatici olusturur, cipler mesajda gorunur', async () => {
    const wrapper = await kur('ADMIN')
    await ekipModunaGec(wrapper)
    await odayiSec(wrapper)

    const hedef = wrapper.vm.$.setupState.odaMesajlar[0]
    await wrapper.vm.$.setupState.gorevKaydet({
      baslik: 'Teklifi takip et',
      aciklama: 'Musteriyi ara',
      bitisTarihi: '2026-12-30',
      oncelik: 'YUKSEK',
      kullaniciId: 2
    })
    await flushPromises()

    // gorevKaydet mesaj secili olmadan calismaz; once mesaji sec
    expect(mocks.sohbetEkAPI.gorevOlustur).not.toHaveBeenCalled()

    await wrapper.vm.$.setupState.gorevDialogAc(hedef)
    await flushPromises()
    await wrapper.vm.$.setupState.gorevKaydet({
      baslik: 'Teklifi takip et',
      aciklama: 'Musteriyi ara',
      bitisTarihi: '2026-12-30',
      oncelik: 'YUKSEK',
      kullaniciId: 2
    })
    await flushPromises()
    expect(mocks.sohbetEkAPI.gorevOlustur).toHaveBeenCalledWith(
      101,
      expect.objectContaining({ baslik: 'Teklifi takip et', oncelik: 'YUKSEK', kullaniciId: 2 })
    )
    const mesajEl = wrapper.find('[data-mesaj-id="101"]')
    expect(mesajEl.text()).toContain('Teklifi takip et')

    const gelecek = new Date(Date.now() + 3600 * 1000)
    const iki = (n) => String(n).padStart(2, '0')
    const zaman = `${gelecek.getFullYear()}-${iki(gelecek.getMonth() + 1)}-${iki(gelecek.getDate())}T${iki(gelecek.getHours())}:${iki(gelecek.getMinutes())}:00`
    wrapper.vm.$.setupState.hatirlaticiDialogAc(hedef)
    await flushPromises()
    await wrapper.vm.$.setupState.hatirlaticiKaydet({
      baslik: 'Geri ara',
      hatirlatmaZamani: zaman,
      kullaniciId: 1
    })
    await flushPromises()
    expect(mocks.sohbetEkAPI.hatirlaticiOlustur).toHaveBeenCalledWith(
      101,
      expect.objectContaining({ baslik: 'Geri ara', hatirlatmaZamani: zaman })
    )
    expect(wrapper.find('[data-mesaj-id="101"]').text()).toContain('Geri ara')
    wrapper.unmount()
  })

  it('sabitleme islemi ve WS sabitleme olayi listeyi gunceller', async () => {
    const wrapper = await kur('ADMIN')
    await ekipModunaGec(wrapper)
    await odayiSec(wrapper)
    const st = wrapper.vm.$.setupState

    const hedef = st.odaMesajlar[1]
    await st.sabitDegistir(hedef)
    await flushPromises()
    expect(mocks.sohbetEkAPI.sabitle).toHaveBeenCalledWith(5, 102)
    expect(st.sabitler.some((s) => s.mesajId === 102)).toBe(true)

    // WS olayi: ekleme ve cikarma
    st.sabitlemeOlayiIsle({ body: JSON.stringify({ eylem: 'EKLE', sabitleme: { id: 9, mesajId: 103, mesaj: 'Canli' } }) })
    expect(st.sabitler.some((s) => s.mesajId === 103)).toBe(true)
    st.sabitlemeOlayiIsle({ body: JSON.stringify({ eylem: 'CIKAR', mesajId: 103 }) })
    expect(st.sabitler.some((s) => s.mesajId === 103)).toBe(false)
    wrapper.unmount()
  })

  it('genel sohbette okundu sayilari ve baglantilar odaId null ile yuklenir', async () => {
    mocks.sohbetAPI.sonMesajlar.mockResolvedValue({ data: [mesaj(1)] })
    mocks.sohbetEkAPI.okuyanSayilari.mockResolvedValue({ data: { 1: 3 } })
    const wrapper = await kur('ADMIN')
    await ekipModunaGec(wrapper)

    expect(mocks.sohbetEkAPI.okuyanSayilari).toHaveBeenCalledWith(null, [1])
    expect(mocks.sohbetEkAPI.baglantilar).toHaveBeenCalledWith(null)
    expect(wrapper.find('.goruldu-btn').text()).toContain('Görüldü · 3')
    wrapper.unmount()
  })

  it('arama sonucuna tiklaninca ilgili kanal acilir ve mesaj vurgulanir', async () => {
    const wrapper = await kur('ADMIN')
    await ekipModunaGec(wrapper)
    await wrapper.vm.$.setupState.aramaSonucunaGit({ id: 102, odaId: 5 })
    await flushPromises()
    expect(wrapper.vm.$.setupState.seciliOdaId).toBe(5)
    expect(mocks.sohbetOdaAPI.mesajlar).toHaveBeenCalledWith(5, expect.any(Object))
    expect(wrapper.vm.$.setupState.vurguluMesajId).toBe(102)
    expect(wrapper.find('[data-mesaj-id="102"]').classes()).toContain('vurgulu')
    wrapper.unmount()
  })
})
