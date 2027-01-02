import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import ToastService from 'primevue/toastservice'
import ConfirmationService from 'primevue/confirmationservice'
import i18n from '../../i18n.js'
import { personelAPI, personelIzinAPI } from '../../api/index.js'
import Personel from '../Personel.vue'

vi.mock('vue-router', async (importOriginal) => {
  const actual = await importOriginal()
  return {
    ...actual,
    useRouter: () => ({ push: vi.fn(), replace: vi.fn() }),
    useRoute: () => ({ query: {} })
  }
})

vi.mock('../../api/index.js', () => ({
  personelAPI: {
    getAll: vi.fn(() =>
      Promise.resolve({
        data: {
          content: [
            { id: 1, ad: 'Ahmet', soyad: 'Yılmaz', departman: 'IT', aktif: true },
            { id: 2, ad: 'Ayşe', soyad: 'Kaya', departman: 'Muhasebe', aktif: false }
          ]
        }
      })
    ),
    filtreli: vi.fn(() =>
      Promise.resolve({
        data: {
          content: [
            { id: 1, ad: 'Ahmet', soyad: 'Yılmaz', departman: 'IT', aktif: true },
            { id: 2, ad: 'Ayşe', soyad: 'Kaya', departman: 'Muhasebe', aktif: false }
          ],
          totalElements: 2
        }
      })
    ),
    departmanlar: vi.fn(() => Promise.resolve({ data: ['IT', 'Muhasebe'] })),
    detay: vi.fn(() =>
      Promise.resolve({
        data: {
          personel: { id: 1, ad: 'Ahmet', soyad: 'Yılmaz', departman: 'IT', aktif: true },
          sonIzinler: [],
          bugunIzinli: false,
          bekleyenIzin: 0,
          puantajKayitSayisi: 0,
          geldi: 0,
          gelmedi: 0,
          izinli: 0,
          mazeretli: 0
        }
      })
    ),
    ozet: vi.fn(() => Promise.resolve({ data: { toplam: 2, aktif: 1, pasif: 1, bekleyenIzin: 3 } })),
    create: vi.fn(),
    update: vi.fn(),
    delete: vi.fn()
  },
  personelIzinAPI: {
    getAll: vi.fn(() => Promise.resolve({ data: { content: [] } })),
    create: vi.fn(),
    hakOzet: vi.fn(() =>
      Promise.resolve({
        data: {
          personelId: 1,
          yil: new Date().getFullYear(),
          hakGun: 14,
          devirGun: 3,
          kullanilanGun: 12,
          bekleyenGun: 2,
          kalanGun: 5,
          varsayilanMi: false,
          aciklama: null
        }
      })
    ),
    hakGuncelle: vi.fn((id, data) =>
      Promise.resolve({
        data: {
          ...data,
          personelId: id,
          kullanilanGun: 12,
          bekleyenGun: 2,
          kalanGun: Number(data.hakGun) + Number(data.devirGun) - 12,
          varsayilanMi: false
        }
      })
    )
  },
  kullaniciAPI: {
    getAll: vi.fn(() => Promise.resolve({ data: { content: [] } }))
  },
  excelAPI: {
    personel: vi.fn(() => Promise.resolve({ data: new Blob([]) }))
  }
}))

const stubs = {
  PageHeader: {
    props: ['title', 'subtitle', 'icon'],
    template: '<div class="ph">{{ title }}<slot name="actions" /></div>'
  },
  IlkZiyaretIpuclari: true,
  KpiKart: {
    props: ['baslik', 'deger'],
    template: '<div class="kpi">{{ baslik }}:{{ deger }}</div>'
  },
  AppDataTable: { props: ['value'], template: '<div class="tbl"><slot /></div>' },
  Column: true,
  EmptyState: true,
  SatirEylemleri: true,
  PersonelDetayDrawer: true,
  SkeletonLoader: true,
  Toolbar: { template: '<div><slot name="start" /><slot name="end" /></div>' },
  TabView: { template: '<div><slot /></div>' },
  TabPanel: { template: '<div><slot /></div>' },
  Button: { template: '<button><slot /></button>' },
  Dialog: { template: '<div><slot /><slot name="footer" /></div>' },
  AppDialog: {
    props: ['visible', 'header', 'size'],
    template: '<div v-if="visible" class="app-dialog-stub"><slot /><slot name="footer" /></div>'
  },
  InputText: true,
  InputNumber: true,
  Textarea: true,
  InputSwitch: true,
  DatePicker: true,
  Dropdown: true,
  Tag: { props: ['value'], template: '<span class="tag">{{ value }}</span>' }
}

const kur = () =>
  mount(Personel, {
    global: {
      plugins: [createPinia(), ToastService, ConfirmationService, i18n],
      stubs
    }
  })

describe('Personel.vue', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.clearAllMocks()
  })

  it('listeyi, departmanları ve KPI özetini yükler', async () => {
    const w = kur()
    await flushPromises()
    expect(personelAPI.filtreli).toHaveBeenCalledTimes(1)
    expect(personelAPI.departmanlar).toHaveBeenCalledTimes(1)
    expect(personelAPI.ozet).toHaveBeenCalledTimes(1)
    expect(w.text()).toContain('Toplam Personel')
    expect(w.text()).toContain('Toplam Personel:2')
    expect(w.text()).toContain('Bekleyen İzin:3')
    expect(w.text()).toContain('Personel')
  })

  it('YILLIK izinde bakiyeyi gösterir, yetersizse satır içi uyarır', async () => {
    const w = kur()
    await flushPromises()
    w.vm.izinDialogAc({ id: 1, ad: 'Ahmet', soyad: 'Yılmaz' })
    await flushPromises()
    // Tür seçilmeden bakiye istenmez.
    expect(personelIzinAPI.hakOzet).not.toHaveBeenCalled()

    w.vm.izinForm.izinTuru = 'YILLIK_IZIN'
    await flushPromises()
    expect(personelIzinAPI.hakOzet).toHaveBeenCalledWith(1, new Date().getFullYear())
    expect(w.text()).toContain('Kalan yıllık izin: 5 gün')
    expect(w.text()).toContain('Hak 14 + Devir 3 − Kullanılan 12')
    expect(w.text()).toContain('+ 2 bekleyen')

    // 6 günlük talep > 5 gün bakiye: uyarı görünür ama gönderim engellenmez.
    const yil = new Date().getFullYear()
    w.vm.izinForm.baslangic = new Date(yil, 0, 5)
    w.vm.izinForm.bitis = new Date(yil, 0, 10)
    await flushPromises()
    expect(w.text()).toContain('Yıllık izin bakiyesi yetersiz')
    expect(w.text()).toContain('talep: 6 gün')
  })

  it('SOFOR personeli kullanıcı hesabı seçmeden kaydedilir (kullaniciId null gider)', async () => {
    const w = kur()
    await flushPromises()
    w.vm.personelDialogAc()
    w.vm.personelForm.ad = 'Ali'
    w.vm.personelForm.soyad = 'Veli'
    w.vm.personelForm.rol = 'SOFOR'
    expect(w.vm.personelForm.kullaniciId).toBeNull()
    await w.vm.personelKaydet()
    expect(personelAPI.create).toHaveBeenCalledWith(
      expect.objectContaining({ rol: 'SOFOR', kullaniciId: null })
    )
  })

  it('izin hakkı düzenlemesini hakGuncelle ile kaydeder ve bakiyeyi tazeler', async () => {
    const w = kur()
    await flushPromises()
    w.vm.izinDialogAc({ id: 1, ad: 'Ahmet', soyad: 'Yılmaz' })
    w.vm.izinForm.izinTuru = 'YILLIK_IZIN'
    await flushPromises()

    w.vm.hakDialogAc()
    expect(w.vm.hakForm.hakGun).toBe(14)
    expect(w.vm.hakForm.devirGun).toBe(3)

    w.vm.hakForm.hakGun = 20
    await w.vm.hakKaydet()
    expect(personelIzinAPI.hakGuncelle).toHaveBeenCalledWith(1, {
      yil: new Date().getFullYear(),
      hakGun: 20,
      devirGun: 3,
      aciklama: null
    })
    expect(w.vm.izinHak.kalanGun).toBe(11)
    expect(w.vm.hakDialog).toBe(false)
  })
})
