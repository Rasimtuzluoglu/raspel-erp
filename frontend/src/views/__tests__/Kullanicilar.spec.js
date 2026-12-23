import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { nextTick } from 'vue'
import ToastService from 'primevue/toastservice'
import ConfirmationService from 'primevue/confirmationservice'
import i18n from '../../i18n.js'
import { kullaniciAPI } from '../../api/index.js'
import Kullanicilar from '../Kullanicilar.vue'

const kullanicilar = [
  { id: 1, username: 'admin', displayName: 'Yönetici', role: 'ADMIN', active: true, companyName: 'RasPel' },
  { id: 2, username: 'ali', displayName: 'Ali Veli', role: 'USER', active: true, companyName: 'RasPel' }
]

const sirketler = [
  { id: 1, ad: 'RasPel' },
  { id: 2, ad: 'Acme' }
]

vi.mock('../../api/index.js', () => ({
  kullaniciAPI: {
    getAll: vi.fn(() => Promise.resolve({ data: { content: kullanicilar, totalElements: kullanicilar.length } })),
    create: vi.fn(() => Promise.resolve({ data: {} })),
    update: vi.fn(() => Promise.resolve({ data: {} })),
    delete: vi.fn(() => Promise.resolve({ data: {} })),
    subeAta: vi.fn(() => Promise.resolve({ data: {} }))
  },
  sirketAPI: {
    getAktif: vi.fn(() => Promise.resolve({ data: sirketler }))
  },
  subeAPI: {
    getAktif: vi.fn(() => Promise.resolve({ data: [{ id: 2, ad: 'Merkez' }, { id: 3, ad: 'Depo' }] }))
  },
  apiClient: { post: vi.fn(() => Promise.resolve({ data: { url: '' } })) }
}))

vi.mock('../../stores/authStore.js', () => ({
  useAuthStore: () => ({ kullanici: { id: 1, role: 'ADMIN' }, kullaniciGuncelle: vi.fn() })
}))

const stubs = {
  Toolbar: { template: '<div><slot name="start" /></div>' },
  Button: { template: '<button class="btn" />' },
  EmptyState: true,
  InputText: true,
  Dropdown: true,
  MultiSelect: {
    props: ['modelValue', 'options', 'invalid'],
    template: '<div class="multiselect" :data-invalid="String(!!invalid)" />'
  },
  ToggleSwitch: true,
  Password: true,
  AppDialog: {
    props: ['visible', 'header'],
    template: '<div class="dialog"><span class="dialog-baslik">{{ header }}</span><slot /><slot name="footer" /></div>'
  }
}

const kur = () =>
  mount(Kullanicilar, {
    global: { plugins: [ToastService, ConfirmationService, i18n], stubs }
  })

const formDoldur = (w) => {
  w.vm.openDialog()
  w.vm.form.displayName = 'Yeni Kullanıcı'
  w.vm.form.username = 'yeni'
  w.vm.form.password = 'Parola123'
}

describe('Kullanicilar.vue', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  // Sayfali uc: `size: 500` sunucuda 200'e kirpiliyordu; 200'den sonraki
  // kullanicilar listede gorunmuyordu.
  it('kullanici listesini tum sayfalari cekerek yukler', async () => {
    kullaniciAPI.getAll.mockImplementation(({ page = 0, size = 200 } = {}) => {
      const hepsi = Array.from({ length: 250 }, (_, i) => ({ id: i + 1, username: `u${i + 1}`, displayName: `U${i + 1}` }))
      const bas = page * size
      return Promise.resolve({
        data: { content: hepsi.slice(bas, bas + size), totalElements: hepsi.length, size }
      })
    })

    const w = kur()
    await flushPromises()

    expect(w.vm.kullanicilar).toHaveLength(250)
    expect(kullaniciAPI.getAll).toHaveBeenCalledTimes(2)
  })

  // Sirket secilmeden olusturulan kullanici hicbir sirkete bagli kalmiyor ve
  // tum ekranlari bos geliyordu; form artik gonderimi engelliyor.
  it('sirket secilmeden kullanici olusturmaz, alan altinda hata gosterir', async () => {
    const w = kur()
    await flushPromises()

    formDoldur(w)
    w.vm.form.sirketIds = []

    await w.vm.save()

    expect(kullaniciAPI.create).not.toHaveBeenCalled()
    expect(w.vm.alanHatalari.sirketIds).toBeTruthy()
    expect(w.find('#kullanici-sirketler-hata').exists()).toBe(true)
    expect(w.find('#kullanici-sirketler-hata').text()).toContain('yetkili firma')
    expect(w.find('.multiselect').attributes('data-invalid')).toBe('true')
  })

  it('sirket secilince hata temizlenir ve kayit gonderilir', async () => {
    const w = kur()
    await flushPromises()

    formDoldur(w)
    w.vm.form.sirketIds = []
    await w.vm.save()
    expect(kullaniciAPI.create).not.toHaveBeenCalled()

    w.vm.form.sirketIds = [1]
    w.vm.sirketHatasiTemizle()
    expect(w.vm.alanHatalari.sirketIds).toBe('')

    await w.vm.save()
    expect(kullaniciAPI.create).toHaveBeenCalledTimes(1)
    expect(kullaniciAPI.create.mock.calls[0][0]).toMatchObject({ sirketIds: [1], username: 'yeni' })
  })

  it('admin kullanici duzenlemede sube atamasini ve varsayilan subeyi kaydeder', async () => {
    const w = kur()
    await flushPromises()

    w.vm.editKullanici({
      id: 2, username: 'ali', displayName: 'Ali Veli', email: '', role: 'USER',
      active: true, companyName: 'RasPel', sirketIds: [1], subeIds: [2], varsayilanSubeId: 2
    })
    expect(w.vm.form.subeIds).toEqual([2])
    expect(w.vm.form.varsayilanSubeId).toBe(2)
    expect(w.vm.subeSecenekleri.map((s) => s.id)).toEqual([2, 3])

    w.vm.form.subeIds = [2, 3]
    w.vm.form.varsayilanSubeId = 3
    await w.vm.save()

    expect(kullaniciAPI.update).toHaveBeenCalledWith(2, expect.objectContaining({
      subeIds: [2, 3], varsayilanSubeId: 3
    }))
    expect(kullaniciAPI.subeAta).toHaveBeenCalledWith(2, { subeIds: [2, 3], varsayilanSubeId: 3 })
  })

  it('departman alanini forma alir, kaydeder ve listede rozet gosterir', async () => {
    const w = kur()
    await flushPromises()

    w.vm.editKullanici({
      id: 2, username: 'ali', displayName: 'Ali Veli', email: '', role: 'USER',
      active: true, companyName: 'RasPel', sirketIds: [1], subeIds: [], departman: 'MUHASEBE'
    })
    expect(w.vm.form.departman).toBe('MUHASEBE')
    expect(w.vm.departmanSecenekleri.map((s) => s.value)).toContain('SATIS')

    w.vm.form.sirketIds = [1]
    await w.vm.save()
    expect(kullaniciAPI.update).toHaveBeenCalledWith(2, expect.objectContaining({ departman: 'MUHASEBE' }))

    w.vm.kullanicilar = [
      { id: 3, username: 'ayse', displayName: 'Ayşe', role: 'USER', active: true, departman: 'SATIS' }
    ]
    await nextTick()
    expect(w.find('.departman-rozet').text()).toBe('Satış')
  })
})
