import { createPinia, setActivePinia } from 'pinia'
import { useAuthStore } from '../../../stores/authStore.js'

export const stubs = {
  AppDialog: {
    props: ['visible', 'header'],
    emits: ['update:visible'],
    template:
      '<div v-if="visible" class="dialog-stub" role="dialog" :aria-label="header"><strong>{{ header }}</strong><slot /><slot name="footer" /></div>'
  },
  Button: {
    props: ['label', 'disabled', 'loading'],
    emits: ['click'],
    template:
      '<button class="btn-stub" type="button" :disabled="disabled" @click="$emit(\'click\')">{{ label }}<slot /></button>'
  },
  Select: {
    props: ['modelValue', 'options', 'optionLabel', 'optionValue', 'disabled'],
    emits: ['update:modelValue'],
    methods: {
      secimDegisti(olay) {
        const ham = olay.target.value
        const degerAlani = this.optionValue || 'value'
        const bulunan = (this.options || []).find(
          (o) => String(typeof o === 'object' && o !== null ? o[degerAlani] : o) === ham
        )
        this.$emit(
          'update:modelValue',
          bulunan !== undefined && typeof bulunan === 'object' && bulunan !== null
            ? bulunan[degerAlani]
            : ham
        )
      }
    },
    template:
      '<select class="select-stub" :value="String(modelValue ?? \'\')" :disabled="disabled" @change="secimDegisti"><option v-for="(o, i) in options" :key="i" :value="String(typeof o === \'object\' && o !== null ? o[optionValue || \'value\'] : o)">{{ typeof o === \'object\' && o !== null ? o[optionLabel || \'label\'] : o }}</option></select>'
  },
  InputText: {
    props: ['modelValue'],
    emits: ['update:modelValue'],
    template:
      '<input class="input-stub" :value="modelValue ?? \'\'" @input="$emit(\'update:modelValue\', $event.target.value)" />'
  },
  InputNumber: {
    props: ['modelValue'],
    emits: ['update:modelValue'],
    template:
      '<input class="number-stub" type="number" :value="modelValue ?? \'\'" @input="$emit(\'update:modelValue\', $event.target.value === \'\' ? null : Number($event.target.value))" />'
  },
  Textarea: {
    props: ['modelValue'],
    emits: ['update:modelValue'],
    template:
      '<textarea class="textarea-stub" :value="modelValue ?? \'\'" @input="$emit(\'update:modelValue\', $event.target.value)" />'
  },
  Checkbox: {
    props: ['modelValue', 'disabled', 'inputId', 'binary'],
    emits: ['update:modelValue'],
    template:
      '<input class="checkbox-stub" type="checkbox" :id="inputId" :checked="modelValue === true" :disabled="disabled" @change="$emit(\'update:modelValue\', $event.target.checked)" />'
  },
  ToggleSwitch: {
    props: ['modelValue', 'disabled', 'inputId'],
    emits: ['update:modelValue'],
    template:
      '<button class="toggle-stub" type="button" :disabled="disabled" @click="$emit(\'update:modelValue\', !modelValue)" />'
  },
  DatePicker: {
    props: ['modelValue'],
    emits: ['update:modelValue'],
    template:
      '<input class="date-stub" type="date" :value="modelValue || \'\'" @input="$emit(\'update:modelValue\', $event.target.value || null)" />'
  },
  RouterLink: {
    props: ['to'],
    template: '<a class="router-link-stub" href="#"><slot /></a>'
  }
}

export const authKur = ({ role = 'ADMIN', yetkiler = [] } = {}) => {
  setActivePinia(createPinia())
  const auth = useAuthStore()
  auth.kullanici = { id: 1, username: 'test', displayName: 'Test Kullanici', role }
  auth.yetkiler = yetkiler
  auth.yetkiYuklendi = true
  return auth
}

export const kullanicilar = [
  { id: 5, username: 'ayse', displayName: 'Ayşe Yönetici', role: 'ADMIN', departman: 'IT' },
  { id: 6, username: 'mehmet', displayName: 'Mehmet Uzman', role: 'USER', departman: 'Finans' }
]

export const roller = ['ADMIN', 'USER', 'FINANS']

export const ornekVaka = (ek = {}) => ({
  id: 42,
  vakaNo: 'IST-2026-0042',
  kuralKodu: 'NEGATIF_STOK',
  kategori: 'STOK',
  baslik: 'Negatif stok tespiti',
  aciklama: 'Depoda eksi bakiye oluştu.',
  onem: 'YUKSEK',
  durum: 'ACIK',
  kaynak: 'OTOMATIK',
  kaynakTuru: 'STOK',
  kaynakId: 7,
  kaynakNo: 'STK-7',
  correlationId: 'corr-42',
  sorumluKullaniciId: null,
  sorumluKullaniciAd: null,
  sorumluRol: 'FINANS',
  slaDakika: 240,
  sonTarih: '2026-12-26T10:00:00',
  slaUyariTarihi: '2026-12-26T06:00:00',
  slaDurumu: 'NORMAL',
  tekrarSayisi: 3,
  kaynakDuzeldi: false,
  ilkTespit: '2026-12-24T08:00:00',
  sonTespit: '2026-12-25T08:00:00',
  olusturmaTarihi: '2026-12-24T08:00:00',
  adimlar: [
    {
      id: 101,
      sira: 1,
      baslik: 'Gerekli düzeltmeyi yap ve doğrula',
      aciklama: 'Stok düzeltmesi gir.',
      zorunlu: true,
      tamamlandi: false,
      not: ''
    },
    {
      id: 102,
      sira: 2,
      baslik: 'Bilgilendirme',
      aciklama: '',
      zorunlu: false,
      tamamlandi: true,
      not: 'Not mevcut'
    }
  ],
  kanit: { esik: 0, mevcut: -5 },
  gecmis: [
    {
      id: 201,
      islem: 'OLUSTURULDU',
      aciklama: 'Vaka oluşturuldu',
      kullaniciAd: 'sistem',
      olusturmaTarihi: '2026-12-24T08:00:00'
    },
    {
      id: 202,
      islem: 'DURUM_DEGISTI',
      aciklama: 'Durum güncellendi',
      kullaniciAd: 'ayse',
      eskiDeger: { durum: 'ACIK' },
      yeniDeger: { durum: 'ATANDI' },
      olusturmaTarihi: '2026-12-25T09:00:00'
    }
  ],
  ...ek
})

export const ornekKural = (ek = {}) => ({
  id: 1,
  kod: 'SIPARIS_HAZIRLIK_GECIKMESI',
  ad: 'Sipariş hazırlık gecikmesi',
  aciklama: 'Hazırlık süresi geçen siparişler',
  kategori: 'SIPARIS',
  aktif: true,
  varsayilanOnem: 'YUKSEK',
  tespitTipi: 'PERIYODIK',
  slaDakika: 240,
  ilkSorumluRol: 'USER',
  eskalasyonPolitikasiId: 10,
  otomatikKapat: true,
  tekrarBirlestir: false,
  kosul: { hazirlikSaat: 24, kapsamTur: 'SATIS', ozelAlan: 'koru' },
  adimlar: [
    { id: 301, sira: 1, baslik: 'Siparişi hazırla', aciklama: 'Kontrol et', zorunlu: true }
  ],
  olusturmaTarihi: '2026-12-01T10:00:00',
  guncellemeTarihi: '2026-12-01T10:00:00',
  ...ek
})

export const ornekPolitika = (ek = {}) => ({
  id: 10,
  ad: 'Standart',
  aciklama: 'Varsayılan politika',
  varsayilan: true,
  aktif: true,
  seviyeler: [
    {
      id: 501,
      seviye: 1,
      tetikTipi: 'SURE_YUZDE',
      tetikDeger: 50,
      hedefTip: 'SORUMLU',
      hedefKullaniciId: null,
      hedefRol: null,
      onemYukselt: false,
      bildirimKanali: 'UYGULAMA',
      aciklama: 'İlk seviye'
    }
  ],
  ...ek
})
