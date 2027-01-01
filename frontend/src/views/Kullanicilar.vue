<template>
  <div class="kullanicilar-container">
    <PageHeader
      :title="t('kullanicilar.title')"
      icon="pi pi-users"
    />

    <Toolbar class="toolbar">
      <template #start>
        <Button
          :label="t('kullanicilar.yeniKullanici')"
          icon="pi pi-plus"
          @click="openDialog"
        />
      </template>
    </Toolbar>

    <div
      v-if="loading"
      class="loading"
    >
      <p><i class="pi pi-spin pi-spinner" /> {{ t('common.loading') }}</p>
    </div>

    <div
      v-if="!loading"
      class="kullanici-grid"
    >
      <div
        v-for="u in kullanicilar"
        :key="u.id"
        class="kullanici-kart"
      >
        <div class="kart-ust">
          <div class="avatar">
            <img
              v-if="u.avatarUrl"
              :src="u.avatarUrl"
              :alt="u.displayName"
              loading="lazy"
            >
            <span
              v-else
              class="avatar-yedek"
            >{{ u.displayName?.charAt(0) }}</span>
          </div>
          <div class="kart-bilgi">
            <h2>{{ u.displayName }}</h2>
            <span class="kullanici-ad">@{{ u.username }}</span>
          </div>
          <span :class="['rol-badge', u.role?.toLowerCase()]">{{ u.role }}</span>
        </div>
        <div class="kart-alt">
          <span
            v-if="u.companyName"
            class="sirket"
          ><i class="pi pi-building" /> {{ u.companyName }}</span>
          <span
            v-if="u.departman"
            class="departman-rozet"
          >{{ departmanEtiketi(u.departman) }}</span>
          <span
            class="durum"
            :class="u.active ? 'aktif' : 'pasif'"
          >
            {{ u.active ? t('kullanicilar.aktif') : t('kullanicilar.pasif') }}
          </span>
        </div>
        <div class="kart-islem">
          <!-- Ikon-only butonlarda v-tooltip ekran okuyucuya AD tasimaz
               (tooltip yalnizca gorunur). aria-label zorunlu. -->
          <Button
            v-tooltip.top="t('kullanicilar.sifreSifirlaBaslik')"
            :aria-label="t('kullanicilar.sifreSifirlaBaslik')"
            icon="pi pi-key"
            class="p-button-rounded p-button-sm islem-btn sifirla"
            @click="sifreSifirlaAc(u)"
          />
          <Button
            v-tooltip.top="t('common.edit')"
            :aria-label="t('common.edit')"
            icon="pi pi-pencil"
            class="p-button-rounded p-button-sm islem-btn duzenle"
            @click="editKullanici(u)"
          />
          <Button
            v-tooltip.top="t('common.delete')"
            :aria-label="t('common.delete')"
            icon="pi pi-trash"
            class="p-button-rounded p-button-sm islem-btn sil"
            :disabled="u.id === authStore?.kullanici?.id"
            @click="confirmDel(u.id)"
          />
        </div>
      </div>
      <EmptyState
        v-if="kullanicilar && kullanicilar.length === 0"
        :message="t('kullanicilar.bosDurum')"
        :sub-message="t('kullanicilar.bosDurumIpucu')"
        icon="pi pi-user-plus"
        :action-label="t('kullanicilar.yeniKullanici')"
        action-icon="pi pi-plus"
        class="full-width"
        @action="openDialog"
      />
    </div>

    <AppDialog
      v-model:visible="showDialog"
      :header="editingId ? t('kullanicilar.duzenle') : t('kullanicilar.yeniKullanici')"
      :modal="true"
      size="md"
    >
      <div class="form-grup">
        <label>{{ t('kullanicilar.kullaniciAdi') }}</label>
        <InputText
          v-model="form.username"
          :placeholder="t('kullanicilar.kullaniciAdiPlaceholder')"
          class="w-full"
        />
        <small
          v-if="editingId"
          class="form-hint"
        >{{ t('kullanicilar.kullaniciAdiDegistirmeUyari') }}</small>
      </div>
      <div class="form-grup">
        <label>{{ t('kullanicilar.gorunenAd') }}</label>
        <InputText
          v-model="form.displayName"
          :placeholder="t('kullanicilar.gorunenAdPlaceholder')"
          class="w-full"
        />
      </div>
      <div class="form-grup">
        <label>{{ t('kullanicilar.email') }}</label>
        <InputText
          v-model="form.email"
          type="email"
          :placeholder="t('kullanicilar.emailPlaceholder')"
          class="w-full"
        />
      </div>
      <div class="form-grup">
        <label>{{ editingId ? t('kullanicilar.yeniSifre') : t('kullanicilar.sifre') }}</label>
        <InputText
          v-model="form.password"
          type="password"
          autocomplete="new-password"
          placeholder="••••••"
          class="w-full"
        />
        <small
          v-if="editingId"
          class="alan-aciklama"
        >{{ t('kullanicilar.sifreBosIseDegismez') }}</small>
      </div>
      <div class="form-grup">
        <label>{{ t('kullanicilar.avatar') }}</label>
        <div class="avatar-upload">
          <div class="avatar-upload-preview">
            <img
              v-if="avatarPreview"
              :src="avatarPreview"
              class="avatar-preview-img"
              loading="lazy"
            >
            <span
              v-else
              class="avatar-preview-yedek"
            >{{ (form.displayName || '?').charAt(0) }}</span>
          </div>
          <div class="avatar-upload-inputs">
            <input
              ref="avatarInput"
              type="file"
              accept="image/*"
              style="display: none"
              @change="avatarDosyaSec"
            >
            <Button
              :label="t('kullanicilar.dosyaSec')"
              icon="pi pi-upload"
              size="small"
              class="p-button-outlined"
              @click="$refs.avatarInput.click()"
            />
            <span
              v-if="avatarDosyaAdi"
              class="avatar-dosya-adi"
            >{{ avatarDosyaAdi }}</span>
            <span
              v-else
              class="avatar-veya"
            >{{ t('kullanicilar.veyaUrlGirin') }}</span>
            <InputText
              v-model="form.avatarUrl"
              placeholder="https://..."
              class="w-full"
            />
          </div>
        </div>
      </div>
      <div class="form-grup">
        <label>{{ t('kullanicilar.sirketAdi') }}</label>
        <Dropdown
          v-model="form.companyName"
          :options="sirketListesi"
          option-label="ad"
          option-value="ad"
          :placeholder="t('kullanicilar.sirketAdi')"
          editable
          class="w-full"
        />
      </div>
      <div class="form-grup">
        <label for="kullanici-sirketler">{{ t('kullanicilar.yetkiliFirmalar') }}</label>
        <MultiSelect
          id="kullanici-sirketler"
          v-model="form.sirketIds"
          :options="sirketListesi"
          option-label="ad"
          option-value="id"
          :placeholder="t('kullanicilar.firmaSeciniz')"
          class="w-full"
          display="chip"
          :invalid="!!alanHatalari.sirketIds"
          :aria-invalid="!!alanHatalari.sirketIds"
          aria-describedby="kullanici-sirketler-hata"
          @update:model-value="sirketHatasiTemizle"
        />
        <small
          v-if="alanHatalari.sirketIds"
          id="kullanici-sirketler-hata"
          class="form-error"
          role="alert"
        >{{ alanHatalari.sirketIds }}</small>
      </div>
      <div
        v-if="adminMi"
        class="form-grup sube-atama-grup"
      >
        <label for="kullanici-subeler">{{ t('kullanicilar.subeAtamasi') }}</label>
        <p class="form-hint">
          {{ t('kullanicilar.subeAtamasiAciklama') }}
        </p>
        <div
          v-if="subeSecenekleri.length"
          id="kullanici-subeler"
          class="sube-atama-liste"
          role="group"
          :aria-label="t('kullanicilar.subeAtamasi')"
        >
          <label
            v-for="s in subeSecenekleri"
            :key="s.id"
            class="sube-atama-secim"
          >
            <input
              v-model="form.subeIds"
              type="checkbox"
              :value="s.id"
              :disabled="kaydediliyor"
              @change="subeSecimDegisti"
            >
            <span>{{ s.ad }}</span>
          </label>
        </div>
        <p
          v-else
          class="form-hint"
        >
          {{ t('kullanicilar.subeBulunamadi') }}
        </p>
        <div
          v-if="form.subeIds.length"
          class="form-grup varsayilan-sube-grup"
        >
          <label for="kullanici-varsayilan-sube">{{ t('kullanicilar.varsayilanSube') }}</label>
          <AppSelect
            id="kullanici-varsayilan-sube"
            v-model="form.varsayilanSubeId"
            class="sube-atama-select"
            :options="varsayilanSubeSecenekleri"
            :aria-label="t('kullanicilar.varsayilanSube')"
            :disabled="kaydediliyor"
          />
        </div>
        <small class="form-hint">{{ t('kullanicilar.subeAtamasiBosAciklama') }}</small>
      </div>
      <div class="form-row">
        <div class="form-grup">
          <label>{{ t('kullanicilar.rol') }}</label>
          <Dropdown
            v-model="form.role"
            :options="[
              { label: t('kullanicilar.rolAdmin'), value: 'ADMIN' },
              { label: t('kullanicilar.rolKullanici'), value: 'USER' },
              { label: t('kullanicilar.rolMuhasebe'), value: 'MUHASEBE' },
              { label: t('kullanicilar.rolSofor'), value: 'DRIVER' }
            ]"
            option-label="label"
            option-value="value"
            class="w-full"
          />
        </div>
        <div
          v-if="editingId"
          class="form-grup"
        >
          <label>{{ t('common.status') }}</label>
          <Dropdown
            v-model="form.active"
            :options="[
              { label: t('kullanicilar.aktif'), value: true },
              { label: t('kullanicilar.pasif'), value: false }
            ]"
            option-label="label"
            option-value="value"
            class="w-full"
          />
        </div>
        <div class="form-grup">
          <label for="kullanici-departman">{{ t('kullanicilar.departman') }}</label>
          <Dropdown
            id="kullanici-departman"
            v-model="form.departman"
            :options="departmanSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            :aria-label="t('kullanicilar.departman')"
          />
        </div>
        <div class="form-grup saha-grup">
          <label>{{ t('kullanicilar.sahaKullanicisi') }}</label>
          <ToggleSwitch v-model="form.sahaKullanici" />
          <small class="saha-ipucu">{{ t('kullanicilar.sahaIpucu') }}</small>
        </div>
      </div>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          @click="closeDialog"
        />
        <Button
          :label="editingId ? t('kullanicilar.guncelle') : t('common.save')"
          icon="pi pi-check"
          :loading="saving"
          @click="save"
        />
      </template>
    </AppDialog>

    <AppDialog
      v-model:visible="showSifirlaDialog"
      :header="t('kullanicilar.sifreSifirlaBaslik')"
      :modal="true"
      size="xs"
    >
      <p class="sifirla-aciklama">
        <strong>{{ sifirlaKullanici?.displayName }}</strong> (@{{ sifirlaKullanici?.username }})
      </p>
      <div class="form-grup">
        <label>{{ t('kullanicilar.yeniSifre') }}</label>
        <Password
          v-model="sifirlaForm.yeniSifre"
          :feedback="true"
          toggle-mask
          class="w-full"
          :disabled="sifirlaSaving"
        />
      </div>
      <div class="form-grup">
        <label>{{ t('kullanicilar.yeniSifreTekrar') }}</label>
        <Password
          v-model="sifirlaForm.tekrar"
          :feedback="false"
          toggle-mask
          class="w-full"
          :disabled="sifirlaSaving"
        />
      </div>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          @click="showSifirlaDialog = false"
        />
        <Button
          :label="t('kullanicilar.sifreSifirlaBaslik')"
          icon="pi pi-key"
          :loading="sifirlaSaving"
          @click="sifreSifirlaKaydet"
        />
      </template>
    </AppDialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { sayfaliGetir } from '../api/utils/sayfaliGetir.js'
import { resimDogrula } from '../utils/dosyaDogrula.js'
import { useI18n } from 'vue-i18n'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { useConfirm } from 'primevue/useconfirm'
import { useAuthStore } from '../stores/authStore.js'
import apiClient, { kullaniciAPI, sirketAPI, subeAPI } from '../api/index.js'
import EmptyState from '../components/EmptyState.vue'
import AppDialog from '../components/AppDialog.vue'
import AppSelect from '../components/form/AppSelect.vue'

const { t } = useI18n()
const toastBildirim = useToastBildirim()
const confirm = useConfirm()
const authStore = useAuthStore()

const kullanicilar = ref([])
const sirketListesi = ref([])
const subeSecenekleri = ref([])
const adminMi = computed(() => authStore?.kullanici?.role === 'ADMIN')
const seciliSubeSecenekleri = computed(() =>
  subeSecenekleri.value.filter((s) => form.value.subeIds.includes(s.id))
)
const varsayilanSubeSecenekleri = computed(() => [
  { label: t('kullanicilar.varsayilanSubeYok'), value: null },
  ...seciliSubeSecenekleri.value.map((s) => ({ label: s.ad, value: s.id }))
])
const loading = ref(false)
const saving = ref(false)
const kaydediliyor = computed(() => saving.value)
const showDialog = ref(false)
const editingId = ref(null)

const departmanSecenekleri = computed(() => [
  { label: t('kullanicilar.departmanYok'), value: '' },
  { label: t('kullanicilar.departmanSatis'), value: 'SATIS' },
  { label: t('kullanicilar.departmanMuhasebe'), value: 'MUHASEBE' },
  { label: t('kullanicilar.departmanDepo'), value: 'DEPO' },
  { label: t('kullanicilar.departmanYonetim'), value: 'YONETIM' }
])

const departmanEtiketi = (deger) => {
  const secenek = departmanSecenekleri.value.find((s) => s.value === String(deger || '').toUpperCase())
  return secenek ? secenek.label : String(deger || '')
}

const form = ref({
  username: '',
  displayName: '',
  email: '',
  password: '',
  avatarUrl: '',
  companyName: '',
  sirketIds: [],
  subeIds: [],
  varsayilanSubeId: null,
  role: 'USER',
  active: true,
  sahaKullanici: false,
  departman: ''
})

const subeSecimDegisti = () => {
  if (form.value.varsayilanSubeId != null && !form.value.subeIds.includes(form.value.varsayilanSubeId)) {
    form.value.varsayilanSubeId = null
  }
}

// Alan altı doğrulama mesajları (şu an yalnız şirket zorunluluğu).
const alanHatalari = ref({})

const sirketHatasiTemizle = () => {
  if (!alanHatalari.value.sirketIds) return
  if (form.value.sirketIds?.length) alanHatalari.value = { ...alanHatalari.value, sirketIds: '' }
}

const avatarInput = ref(null)
const avatarDosyaAdi = ref('')
const avatarDosya = ref(null)
const avatarYukleniyor = ref(false)

const avatarPreview = computed(() => {
  if (avatarDosya.value) return URL.createObjectURL(avatarDosya.value)
  return form.value.avatarUrl || null
})

const avatarDosyaSec = (e) => {
  const file = e.target.files?.[0]
  if (!file) return
  const hata = resimDogrula(file)
  if (hata) { toastBildirim.hata(t(hata.key, hata.params)); e.target.value = ''; return }
  avatarDosya.value = file
  avatarDosyaAdi.value = file.name
}

onMounted(async () => {
  loading.value = true
  try {
    // Sayfalı uç: `size: 500` sunucuda 200'e kırpılıyordu ve 200'den sonraki
    // kullanıcılar listede hiç görünmüyordu. Tüm sayfalar çekilir.
    const [kullanicilarListesi, sR, subeR] = await Promise.all([
      sayfaliGetir(kullaniciAPI.getAll, { uyari: 'kullanici listesi' }),
      sirketAPI.getAktif(),
      adminMi.value && subeAPI?.getAktif
        ? subeAPI.getAktif({ meta: { sessiz: true } }).catch(() => ({ data: [] }))
        : Promise.resolve({ data: [] })
    ])
    kullanicilar.value = kullanicilarListesi
    sirketListesi.value = sR.data || []
    subeSecenekleri.value = Array.isArray(subeR?.data) ? subeR.data : []
  } catch {
    toastBildirim.hata(t('kullanicilar.yuklemeHatasi'))
  } finally {
    loading.value = false
  }
})

const openDialog = () => {
  editingId.value = null
  form.value = {
    username: '',
    displayName: '',
    email: '',
    password: '',
    avatarUrl: '',
    companyName: '',
    sirketIds: [],
    subeIds: [],
    varsayilanSubeId: null,
    role: 'USER',
    active: true,
    sahaKullanici: false,
    departman: ''
  }
  showDialog.value = true
}

const editKullanici = (u) => {
  editingId.value = u.id
  const subeIds = Array.isArray(u.subeIds) ? [...u.subeIds] : []
  form.value = {
    username: u.username,
    displayName: u.displayName,
    email: u.email || '',
    password: '',
    avatarUrl: u.avatarUrl || '',
    companyName: u.companyName || '',
    sirketIds: u.sirketIds || (u.sirketId ? [u.sirketId] : []),
    subeIds,
    varsayilanSubeId: subeIds.includes(u.varsayilanSubeId) ? u.varsayilanSubeId : null,
    role: u.role || 'USER',
    active: u.active !== false,
    sahaKullanici: u.sahaKullanici === true,
    departman: u.departman || ''
  }
  showDialog.value = true
}

const closeDialog = () => {
  showDialog.value = false
}

const avatarYukle = async () => {
  if (!avatarDosya.value) return
  avatarYukleniyor.value = true
  try {
    const fd = new FormData()
    fd.append('file', avatarDosya.value)
    const r = await apiClient.post('/upload/avatar', fd, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
    form.value.avatarUrl = r.data.url
    avatarDosya.value = null
    avatarDosyaAdi.value = ''
  } catch (e) {
    toastBildirim.hata(t('kullanicilar.avatarYuklemeHatasi'))
    throw e
  } finally {
    avatarYukleniyor.value = false
  }
}

/**
 * Form doğrulaması. Şirket seçilmeden kullanıcı oluşturulabiliyordu; sonuçta
 * hiçbir şirkete bağlı olmayan, her ekranı boş gelen kullanıcı kalıyordu.
 * Backend boş listede aktif şirkete düşürse de istemci tarafında engellenir.
 */
const formDogrula = () => {
  const hatalar = {}
  if (!form.value.sirketIds?.length) hatalar.sirketIds = t('kullanicilar.sirketZorunlu')
  alanHatalari.value = hatalar
  return !Object.keys(hatalar).length
}

const save = async () => {
  if (!form.value.displayName.trim()) {
    toastBildirim.uyari(t('kullanicilar.gorunenAdGiriniz'))
    return
  }
  if (!editingId.value && !form.value.username.trim()) {
    toastBildirim.uyari(t('kullanicilar.kullaniciAdiGiriniz'))
    return
  }
  if (!formDogrula()) return
  saving.value = true
  try {
    if (avatarDosya.value) await avatarYukle()
    if (editingId.value) {
      await kullaniciAPI.update(editingId.value, form.value)
      if (adminMi.value && kullaniciAPI.subeAta) {
        await kullaniciAPI.subeAta(editingId.value, {
          subeIds: form.value.subeIds,
          varsayilanSubeId: form.value.varsayilanSubeId
        })
      }
      if (editingId.value === authStore?.kullanici?.id) await authStore?.kullaniciGuncelle()
      toastBildirim.basarili(t('kullanicilar.guncellendi'))
    } else {
      if (!form.value.password) {
        toastBildirim.uyari(t('kullanicilar.sifreGiriniz'))
        return
      }
      const yeni = await kullaniciAPI.create(form.value)
      const yeniId = yeni?.data?.id
      if (adminMi.value && yeniId != null && kullaniciAPI.subeAta) {
        await kullaniciAPI.subeAta(yeniId, {
          subeIds: form.value.subeIds,
          varsayilanSubeId: form.value.varsayilanSubeId
        })
      }
      toastBildirim.basarili(t('kullanicilar.olusturuldu'))
    }
    closeDialog()
    kullanicilar.value = await sayfaliGetir(kullaniciAPI.getAll, { uyari: 'kullanici listesi' })
  } catch (err) {
    const alanHatalari = err?.response?.data?.errors
    const mesaj = alanHatalari
      ? Object.values(alanHatalari).join(' ')
      : err?.response?.data?.message || t('kullanicilar.islemBasarisiz')
    toastBildirim.hata(mesaj)
  } finally {
    saving.value = false
  }
}

const showSifirlaDialog = ref(false)
const sifirlaKullanici = ref(null)
const sifirlaSaving = ref(false)
const sifirlaForm = ref({ yeniSifre: '', tekrar: '' })

const sifreSifirlaAc = (u) => {
  sifirlaKullanici.value = u
  sifirlaForm.value = { yeniSifre: '', tekrar: '' }
  showSifirlaDialog.value = true
}

const sifreSifirlaKaydet = async () => {
  if (!sifirlaForm.value.yeniSifre || sifirlaForm.value.yeniSifre.length < 8) {
    toastBildirim.uyari(t('kullanicilar.sifreEnAz8'))
    return
  }
  if (sifirlaForm.value.yeniSifre !== sifirlaForm.value.tekrar) {
    toastBildirim.uyari(t('kullanicilar.sifrelerEslesmiyor'))
    return
  }
  sifirlaSaving.value = true
  try {
    await kullaniciAPI.update(sifirlaKullanici.value.id, {
      username: sifirlaKullanici.value.username,
      displayName: sifirlaKullanici.value.displayName,
      password: sifirlaForm.value.yeniSifre
    })
    toastBildirim.basarili(t('kullanicilar.sifreSifirlandi'))
    showSifirlaDialog.value = false
  } catch (err) {
    toastBildirim.hata(err.response?.data?.message || t('kullanicilar.islemBasarisiz'))
  } finally {
    sifirlaSaving.value = false
  }
}

const confirmDel = (id) => {
  confirm.require({
    message: t('kullanicilar.silmeOnayMesaji'),
    header: t('common.silmeOnayi'),
    icon: 'pi pi-exclamation-triangle',
    rejectProps: { label: t('common.vazgec'), severity: 'secondary', outlined: true, size: 'small' },
    acceptProps: { label: t('common.evetSil'), severity: 'danger', size: 'small' },
    accept: async () => {
      try {
        await kullaniciAPI.delete(id)
        kullanicilar.value = kullanicilar.value.filter((u) => u.id !== id)
        toastBildirim.basarili(t('kullanicilar.silindi'))
      } catch {
        toastBildirim.hata(t('kullanicilar.silmeBasarisiz'))
      }
    }
  })
}
</script>

<style scoped>
.sube-atama-grup {
  padding: var(--space-3, 0.75rem);
  border: 1px solid var(--border);
  border-radius: var(--radius-md, 0.5rem);
  background: var(--bg-secondary);
}

.sube-atama-liste {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(12rem, 1fr));
  gap: var(--space-2, 0.5rem);
  margin: var(--space-2, 0.5rem) 0;
}

.sube-atama-secim {
  display: flex;
  align-items: center;
  gap: var(--space-2, 0.5rem);
  min-height: var(--dokunma-hedef, 2.75rem);
  padding: 0 var(--space-2, 0.5rem);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm, 0.375rem);
  color: var(--text-primary);
  font-size: var(--font-sm, 0.875rem);
  cursor: pointer;
}

.sube-atama-secim input {
  accent-color: var(--accent);
}

.varsayilan-sube-grup {
  margin-top: var(--space-3, 0.75rem);
}

.sube-atama-select {
  width: 100%;
  min-height: var(--dokunma-hedef, 2.75rem);
  padding: 0 var(--space-2, 0.5rem);
  border: 1px solid var(--border);
  border-radius: var(--radius-md, 0.5rem);
  background: var(--bg-primary, var(--bg));
  color: var(--text-primary);
  font-size: var(--font-sm, 0.875rem);
}

.sube-atama-select:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 1px;
}
.kullanicilar-container {
  padding: 0;
  max-width: 100%;
}
h1 {
  color: var(--text-primary);
  margin-bottom: 20px;
  font-size: var(--font-3xl);
}
.toolbar {
  margin-bottom: 20px;
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-xl);
  padding: 15px;
}
.loading {
  text-align: center;
  padding: 40px;
  color: var(--slate-400);
}
.kullanici-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(min(340px, 100%), 1fr));
  gap: 16px;
}
.kullanici-kart {
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-14);
  padding: 20px;
  display: flex;
  flex-direction: column;
  transition: all 0.3s ease;
}
.kullanici-kart:hover {
  transform: translateY(-2px);
  box-shadow: 0 8px 30px color-mix(in srgb, var(--black) 30%, transparent);
  border-color: var(--accent-border);
}
.kart-ust {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-bottom: 14px;
}
.avatar {
  width: 48px;
  height: 48px;
  border-radius: 50%;
  overflow: hidden;
  flex-shrink: 0;
  border: 2px solid var(--accent-border);
}
.avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.avatar-yedek {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, var(--accent), var(--accent-hover));
  color: white;
  font-weight: 700;
  font-size: var(--font-18);
}
.kart-bilgi {
  flex: 1;
  min-width: 0;
}
.kart-bilgi h2 {
  margin: 0;
  font-size: var(--font-16);
  color: var(--text-primary);
}
.kullanici-ad {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.rol-badge {
  padding: 3px 10px;
  border-radius: var(--radius-20);
  font-size: var(--font-xs);
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: 0.5px;
  flex-shrink: 0;
}
.rol-badge.admin {
  background: var(--accent-soft-strong);
  color: var(--accent-text);
}
.rol-badge.user {
  background: var(--success-soft);
  color: var(--success-on-soft);
}
.rol-badge.driver {
  background: var(--warning-soft);
  color: var(--warning-on-soft);
}
.rol-badge.muhasebe {
  background: var(--purple-soft);
  color: var(--purple-on-soft);
}
.kart-alt {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-2);
  justify-content: space-between;
  margin-bottom: 14px;
  font-size: var(--font-md);
  flex-shrink: 0;
}
.sirket {
  color: var(--text-muted);
  display: flex;
  align-items: center;
  gap: 5px;
}
.departman-rozet {
  padding: var(--space-1) var(--space-3);
  border: 1px solid var(--info-border);
  border-radius: var(--radius-pill);
  background: var(--info-soft);
  color: var(--info-on-soft);
  font-size: var(--font-2xs);
  font-weight: var(--weight-semibold);
  white-space: nowrap;
}
.durum {
  padding: 2px 8px;
  border-radius: var(--radius-lg);
  font-size: var(--font-xs);
}
.durum.aktif {
  background: var(--success-soft);
  color: var(--success-on-soft);
}
.durum.pasif {
  background: var(--danger-soft);
  color: var(--danger-on-soft);
}
.kart-islem {
  display: flex;
  gap: 8px;
  justify-content: flex-end;
  padding-top: 14px;
  margin-top: auto;
  border-top: 1px solid color-mix(in srgb, var(--slate-400) 10%, transparent);
  flex-shrink: 0;
}
.islem-btn {
  width: 32px !important;
  height: 32px !important;
  border-radius: var(--radius-md) !important;
  border: none !important;
}
.islem-btn.duzenle {
  background: var(--accent-soft) !important;
  color: var(--accent-text) !important;
}
.islem-btn.duzenle:hover {
  background: var(--accent-soft-strong) !important;
}
.islem-btn.sil {
  background: color-mix(in srgb, var(--red-500) 12%, transparent) !important;
  color: var(--red-400) !important;
}
.islem-btn.sil:hover {
  background: color-mix(in srgb, var(--red-500) 25%, transparent) !important;
}
.islem-btn.sifirla {
  background: color-mix(in srgb, var(--amber-500) 12%, transparent) !important;
  color: var(--amber-400) !important;
}
.islem-btn.sifirla:hover {
  background: color-mix(in srgb, var(--amber-500) 25%, transparent) !important;
}
.sifirla-aciklama {
  margin-bottom: 16px;
  color: var(--text-muted);
  font-size: var(--font-lg);
}
.form-grup {
  margin-bottom: 18px;
}
/* Saha kullanıcısı: etiket ve anahtar aynı hizada, ipucu alt satırda tam genişlik. */
.saha-grup {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
}
.saha-grup label {
  margin-bottom: 0;
}
.saha-grup .saha-ipucu {
  flex-basis: 100%;
  margin: 0;
  font-size: var(--font-xs);
  line-height: 1.45;
  color: var(--text-muted, var(--slate-400));
}
.form-grup label {
  display: block;
  margin-bottom: 6px;
  font-weight: 600;
  color: var(--slate-400);
  font-size: var(--font-xs);
  text-transform: uppercase;
  letter-spacing: 0.5px;
}
.form-row {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 15px;
}
.w-full {
  width: 100% !important;
}
.full-width {
  grid-column: 1/-1;
}
.avatar-upload {
  display: flex;
  gap: 12px;
  align-items: flex-start;
}
.avatar-upload-preview {
  width: 64px;
  height: 64px;
  border-radius: 50%;
  overflow: hidden;
  flex-shrink: 0;
  border: 2px solid var(--accent-border);
}
.avatar-preview-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.avatar-preview-yedek {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, var(--accent), var(--accent-hover));
  color: white;
  font-weight: 700;
  font-size: var(--font-2xl);
}
.avatar-upload-inputs {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.avatar-dosya-adi {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.avatar-veya {
  font-size: var(--font-xs);
  color: var(--text-muted);
  text-align: center;
}
.alan-aciklama {
  display: block;
  margin-top: 4px;
  font-size: var(--font-xs);
  color: var(--text-muted);
}
</style>
