import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import ToastService from 'primevue/toastservice'
import ConfirmationService from 'primevue/confirmationservice'
import i18n from '../../i18n.js'
import { useAuthStore } from '../../stores/authStore.js'
import { AppDialogStub, SelectStub, ToggleSwitchStub } from '../../__tests__/crmZekaStubs.js'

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
    kullaniciAPI: { getAll: fn() },
    calismaAPI: {
      departmanlar: fn(),
      sohbettenGorev: fn()
    }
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
  mesaj: `Siparis ${id} icin teklif hazirla`,
  olusturmaTarihi: '2026-12-23T10:00:00',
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
  ToggleSwitch: ToggleSwitchStub,
  Select: SelectStub,
  Textarea: true,
  Tag: {
    props: ['value'],
    template: '<span class="tag-stub">{{ value }}</span>'
  },
  Dialog: true,
  AppDialog: AppDialogStub,
  SkeletonLoader: true,
  EmptyState: {
    props: ['message'],
    template: '<div class="empty-state-stub">{{ message }}</div>'
  },
  AppSegment: true,
  RouterLink: {
    props: ['to'],
    template: '<a class="router-link-stub" :data-to="JSON.stringify(to)"><slot /></a>'
  }
}

const varsayilanMocklar = () => {
  mocks.sohbetAPI.sonMesajlar.mockResolvedValue({ data: [mesaj(101)] })
  mocks.sohbetAPI.okunmamis.mockResolvedValue({ data: { okunmamis: 0 } })
  mocks.sohbetAPI.okunduGenel.mockResolvedValue({ data: {} })
  mocks.sohbetOdaAPI.odalar.mockResolvedValue({ data: [] })
  mocks.sohbetEkAPI.okuyanSayilari.mockResolvedValue({ data: {} })
  mocks.sohbetEkAPI.baglantilar.mockResolvedValue({ data: { gorevler: [], hatirlaticilar: [] } })
  mocks.aiConfigAPI.getConfig.mockResolvedValue({ data: { durum: 'KAPALI' } })
  mocks.kullaniciAPI.getAll.mockResolvedValue({
    data: {
      content: [
        { id: 1, username: 'test', displayName: 'Test Kullanici' },
        { id: 2, username: 'ali', displayName: 'Ali Veli' }
      ]
    }
  })
  mocks.calismaAPI.departmanlar.mockResolvedValue({
    data: [{ id: 1, ad: 'Satis', kod: 'SATIS' }]
  })
  mocks.calismaAPI.sohbettenGorev.mockImplementation((mesajId, data) =>
    Promise.resolve({ data: { id: 77, mesajId, baslik: data.baslik } })
  )
}

const kur = async () => {
  const pinia = createPinia()
  setActivePinia(pinia)
  const auth = useAuthStore()
  auth.kullanici = { id: 1, role: 'ADMIN', displayName: 'Test Kullanici' }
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

describe('Sohbet -> Calisma gorevi entegrasyonu', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    window.history.replaceState({}, '', '/')
    varsayilanMocklar()
  })

  it('mesaj aksiyonundan calisma gorevi acilir ve sohbet ucuna kaydedilir', async () => {
    const wrapper = await kur()
    wrapper.vm.$.setupState.aktifMod = 'ekip'
    await flushPromises()

    const hedef = mesaj(101)
    await wrapper.vm.$.setupState.calismaGorevDialogAc(hedef)
    await flushPromises()
    expect(wrapper.vm.$.setupState.calismaGorevDialogGorunur).toBe(true)
    expect(mocks.calismaAPI.departmanlar).toHaveBeenCalled()

    await wrapper.vm.$.setupState.calismaGorevKaydet({
      baslik: 'Siparis 101 icin teklif hazirla',
      aciklama: 'Siparis 101 icin teklif hazirla',
      sorumluKullaniciId: 2,
      departmanId: 1,
      oncelik: 'YUKSEK',
      sonTeslimTarihi: '2026-12-30',
      onayGerekli: true,
      toplu: false,
      atananKullaniciIdleri: [3]
    })
    await flushPromises()

    expect(mocks.calismaAPI.sohbettenGorev).toHaveBeenCalledWith(101, {
      baslik: 'Siparis 101 icin teklif hazirla',
      aciklama: 'Siparis 101 icin teklif hazirla',
      sorumluKullaniciId: 2,
      departmanId: 1,
      oncelik: 'YUKSEK',
      sonTeslimTarihi: '2026-12-30',
      onayGerekli: true
    })
    expect(wrapper.vm.$.setupState.calismaGorevDialogGorunur).toBe(false)
    expect(wrapper.vm.$.setupState.mesajCalismaGorevleri(hedef)).toHaveLength(1)
    expect(wrapper.find('[data-test="sohbet-calisma-gorev-link"]').exists()).toBe(true)
  })
})
