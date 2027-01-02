<template>
  <div
    class="ip-ayarlari"
    data-test="ip-whitelist-ayarlari"
  >
    <Card class="ayar-kart ip-kart">
      <template #title>
        <h3 class="baslik-satir">
          <span><i
            class="pi pi-lock"
            aria-hidden="true"
          />{{ t('hesapAyarlari.ipListesi') }}</span>
          <Tag
            v-if="ipListesi.length"
            :value="String(ipListesi.length)"
            severity="secondary"
          />
        </h3>
      </template>
      <template #content>
        <p class="kart-aciklama">
          {{ t('hesapAyarlari.ipListesiAciklama') }}
        </p>
        <div
          v-if="anomaliKurallariGidebilir"
          class="ip-anomali-notu"
          data-test="ip-anomali-notu"
        >
          <span>{{ t('hesapAyarlari.ipListesiAnomaliNotu') }}</span>
          <Button
            :label="t('hesapAyarlari.anomaliKurallari')"
            icon="pi pi-exclamation-triangle"
            size="small"
            text
            data-test="ip-anomali-kurallari"
            @click="anomaliKurallarinaGit"
          />
        </div>

        <div class="ip-dialog-arac">
          <Button
            :label="t('anomaliler.excel')"
            icon="pi pi-file-excel"
            outlined
            size="small"
            :loading="excelYukleniyor"
            @click="excelIndir"
          />
          <Button
            :label="t('anomaliler.yeniIpEkle')"
            icon="pi pi-plus"
            size="small"
            severity="secondary"
            outlined
            data-test="ip-yeni"
            @click="formAc()"
          />
        </div>

        <div
          v-if="hata"
          class="ip-hata"
          role="alert"
        >
          <i
            class="pi pi-exclamation-triangle"
            aria-hidden="true"
          />
          <span>{{ hata }}</span>
          <Button
            :label="t('common.tekrarDene')"
            text
            size="small"
            @click="yukle"
          />
        </div>

        <form
          v-if="formAcik"
          class="ip-form"
          data-test="ip-form"
          @submit.prevent="kaydet"
        >
          <div class="ip-form-alan">
            <label for="ip-adresi">{{ t('anomaliler.ipAdresi') }}</label>
            <InputText
              id="ip-adresi"
              v-model="form.ipAdresi"
              :placeholder="t('anomaliler.ipAdresiPlaceholder')"
              autocomplete="off"
              required
            />
          </div>
          <div class="ip-form-alan">
            <label for="ip-aciklama">{{ t('anomaliler.aciklamaOfis') }}</label>
            <InputText
              id="ip-aciklama"
              v-model="form.aciklama"
              :placeholder="t('anomaliler.ipAciklamaPlaceholder')"
              autocomplete="off"
            />
          </div>
          <label class="ip-form-aktif">
            <Checkbox
              v-model="formAktif"
              binary
            />
            <span>{{ formAktif ? t('anomaliler.ipAktif') : t('anomaliler.ipPasif') }}</span>
          </label>
          <div class="ip-form-aksiyon">
            <Button
              :label="t('common.cancel')"
              text
              size="small"
              type="button"
              @click="formKapat"
            />
            <Button
              :label="t('common.save')"
              icon="pi pi-check"
              size="small"
              type="submit"
              :loading="kaydediliyor"
              data-test="ip-kaydet"
            />
          </div>
        </form>

        <div class="ip-tablo-sarmal">
          <table class="ip-tablo">
            <thead>
              <tr>
                <th scope="col">
                  {{ t('anomaliler.izinVerilenIp') }}
                </th>
                <th scope="col">
                  {{ t('anomaliler.aciklamaLokasyon') }}
                </th>
                <th scope="col">
                  {{ t('common.status') }}
                </th>
                <th
                  scope="col"
                  class="ip-tablo-islem"
                >
                  {{ t('anomaliler.islem') }}
                </th>
              </tr>
            </thead>
            <tbody v-if="!yukleniyor && ipListesi.length">
              <tr
                v-for="k in ipListesi"
                :key="k.id"
              >
                <td><code>{{ k.ipAdresi }}</code></td>
                <td>{{ k.aciklama || '—' }}</td>
                <td>
                  <span
                    class="ip-durum"
                    :class="{ 'ip-durum--pasif': k.durum === 'PASIF' }"
                  >
                    {{ k.durum === 'PASIF' ? t('anomaliler.ipPasif') : t('anomaliler.ipAktif') }}
                  </span>
                </td>
                <td class="ip-tablo-islem">
                  <Button
                    icon="pi pi-pencil"
                    text
                    rounded
                    size="small"
                    :aria-label="t('common.edit')"
                    @click="formAc(k)"
                  />
                  <Button
                    :icon="k.durum === 'PASIF' ? 'pi pi-play' : 'pi pi-pause'"
                    text
                    rounded
                    size="small"
                    :aria-label="k.durum === 'PASIF' ? t('anomaliler.ipAktifYap') : t('anomaliler.ipPasifYap')"
                    @click="durumDegistir(k)"
                  />
                  <Button
                    icon="pi pi-trash"
                    text
                    rounded
                    size="small"
                    severity="danger"
                    :aria-label="t('anomaliler.ipSil')"
                    @click="sil(k)"
                  />
                </td>
              </tr>
            </tbody>
          </table>
          <div
            v-if="yukleniyor"
            class="ip-yukleniyor"
            role="status"
            :aria-label="t('common.loading')"
          >
            <SkeletonLoader
              :count="3"
              height="38px"
            />
          </div>
          <p
            v-else-if="!ipListesi.length && !hata"
            class="ip-bos"
          >
            <i
              class="pi pi-lock"
              aria-hidden="true"
            />
            {{ t('anomaliler.ipYok') }}
          </p>
        </div>
      </template>
    </Card>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRouter } from 'vue-router'
import { useConfirm } from 'primevue/useconfirm'
import { anomaliAPI, excelAPI } from '../../api/index.js'
import { useToastBildirim } from '../../composables/useToastBildirim.js'
import { useAuthStore } from '../../stores/authStore.js'

const { t } = useI18n()
const router = useRouter()
const authStore = useAuthStore()
const toast = useToastBildirim()
const confirm = useConfirm()

const anomaliKurallariGidebilir = computed(() => authStore.hasPermission('RAPOR_READ'))
const anomaliKurallarinaGit = () => {
  router?.push('/anomaliler')
}

const IPV4_CIDR =
  /^(25[0-5]|2[0-4]\d|1\d\d|[1-9]?\d)(\.(25[0-5]|2[0-4]\d|1\d\d|[1-9]?\d)){3}(\/(3[0-2]|[12]?\d))?$/

const ipListesi = ref([])
const yukleniyor = ref(false)
const excelYukleniyor = ref(false)
const kaydediliyor = ref(false)
const hata = ref('')
const formAcik = ref(false)
const seciliId = ref(null)
const form = ref({ ipAdresi: '', aciklama: '', durum: 'AKTIF' })

const formAktif = computed({
  get: () => form.value.durum !== 'PASIF',
  set: (v) => {
    form.value.durum = v ? 'AKTIF' : 'PASIF'
  }
})

const yukle = async () => {
  yukleniyor.value = true
  hata.value = ''
  try {
    const res = await anomaliAPI.getIpWhitelist()
    ipListesi.value = res.data || []
  } catch (err) {
    hata.value = err?.response?.data?.message || t('anomaliler.ipYuklenemedi')
  } finally {
    yukleniyor.value = false
  }
}

const formAc = (kayit = null) => {
  seciliId.value = kayit?.id || null
  form.value = kayit
    ? { ipAdresi: kayit.ipAdresi || '', aciklama: kayit.aciklama || '', durum: kayit.durum || 'AKTIF' }
    : { ipAdresi: '', aciklama: '', durum: 'AKTIF' }
  formAcik.value = true
}

const formKapat = () => {
  formAcik.value = false
  seciliId.value = null
}

const kaydet = async () => {
  const ip = form.value.ipAdresi.trim()
  if (!ip) {
    toast.uyari(t('anomaliler.ipGiriniz'))
    return
  }
  if (!IPV4_CIDR.test(ip)) {
    toast.uyari(t('anomaliler.ipGecersiz'))
    return
  }
  kaydediliyor.value = true
  try {
    const payload = {
      ipAdresi: ip,
      aciklama: form.value.aciklama,
      durum: form.value.durum || 'AKTIF'
    }
    const res = seciliId.value
      ? await anomaliAPI.updateIpWhitelist(seciliId.value, payload)
      : await anomaliAPI.addIpWhitelist(payload)
    ipListesi.value = res.data || []
    toast.basarili(seciliId.value ? t('anomaliler.ipGuncellendi') : t('anomaliler.ipTanimlandi'))
    formKapat()
  } catch (err) {
    toast.hata(err?.response?.data?.message || t('anomaliler.ipEklenemedi'))
  } finally {
    kaydediliyor.value = false
  }
}

const durumDegistir = async (kayit) => {
  try {
    const res = await anomaliAPI.updateIpWhitelist(kayit.id, {
      ipAdresi: kayit.ipAdresi,
      aciklama: kayit.aciklama,
      durum: kayit.durum === 'PASIF' ? 'AKTIF' : 'PASIF'
    })
    ipListesi.value = res.data || []
    toast.basarili(t('anomaliler.ipGuncellendi'))
  } catch (err) {
    toast.hata(err?.response?.data?.message || t('anomaliler.ipEklenemedi'))
  }
}

const sil = (kayit) => {
  confirm.require({
    message: t('anomaliler.ipSilOnay', { ip: kayit.ipAdresi }),
    header: t('anomaliler.ipSil'),
    icon: 'pi pi-exclamation-triangle',
    acceptLabel: t('common.evetSil'),
    rejectLabel: t('common.vazgec'),
    accept: async () => {
      try {
        const res = await anomaliAPI.deleteIpWhitelist(kayit.id)
        ipListesi.value = res.data || []
        toast.basarili(t('anomaliler.ipKaldirildi'))
      } catch (err) {
        toast.hata(err?.response?.data?.message || t('anomaliler.ipSilinemedi'))
      }
    }
  })
}

const excelIndir = async () => {
  excelYukleniyor.value = true
  try {
    const res = await excelAPI.ipWhitelist()
    const url = window.URL.createObjectURL(
      new Blob([res.data], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' })
    )
    const link = document.createElement('a')
    link.href = url
    link.setAttribute(
      'download',
      `ip-whitelist-${new Date().toISOString().slice(0, 10)}.xlsx`
    )
    document.body.appendChild(link)
    link.click()
    link.remove()
    window.URL.revokeObjectURL(url)
    toast.basarili(t('anomaliler.excelIndirildi'))
  } catch {
    toast.hata(t('anomaliler.excelHata'))
  } finally {
    excelYukleniyor.value = false
  }
}

onMounted(yukle)
</script>

<style scoped>
.ip-anomali-notu {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: var(--space-2);
  margin-bottom: var(--space-4);
  color: var(--text-muted);
  font-size: var(--font-sm);
}
.ip-ayarlari {
  min-width: 0;
  height: 100%;
}
.ip-kart {
  height: 100%;
}
.ip-kart :deep(.p-card-title) {
  display: flex;
  align-items: center;
  gap: var(--space-2);
}
.baslik-satir {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-4);
  width: 100%;
  margin: 0;
  color: inherit;
  font: inherit;
}
.baslik-satir > span {
  display: inline-flex;
  align-items: center;
  min-width: 0;
}
.baslik-satir > span i {
  margin-right: var(--space-3);
}
.kart-aciklama {
  color: var(--text-secondary);
  margin: 0 0 var(--space-3);
  max-width: 68ch;
  font-size: var(--font-md);
  line-height: 1.5;
}
/* Koyu temada PrimeVue birincil buton etiketi beyaz kaliyor; kart icinde
   teal zemin uzerinde okunabilir koyu metin kullanilir. */
.ip-kart :deep(.p-button:not(.p-button-outlined):not(.p-button-text) .p-button-label) {
  color: var(--accent-contrast);
}
/* Masaustunde kompakt hedef (36px); dokunmatikte 44px hedef korunur. */
.ip-ayarlari :deep(.p-button),
.ip-ayarlari :deep(.p-button.p-button-icon-only),
.ip-ayarlari :deep(.p-button.p-button-rounded) {
  min-width: calc(var(--dokunma-hedef) - var(--space-3));
  min-height: calc(var(--dokunma-hedef) - var(--space-3));
}
@media (pointer: coarse) {
  .ip-ayarlari :deep(.p-button),
  .ip-ayarlari :deep(.p-button.p-button-icon-only),
  .ip-ayarlari :deep(.p-button.p-button-rounded) {
    min-width: var(--dokunma-hedef);
    min-height: var(--dokunma-hedef);
  }
}
.ip-ayarlari :deep(.p-inputtext) {
  min-height: var(--dokunma-hedef);
}
.ip-dialog-arac {
  display: flex;
  gap: var(--space-3);
  flex-wrap: wrap;
  margin-bottom: var(--space-5);
}
.ip-hata {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  margin-bottom: var(--space-5);
  padding: var(--space-4) var(--space-5);
  border: 1px solid var(--danger-border);
  border-radius: var(--radius-md);
  background: var(--danger-soft);
  color: var(--text-primary);
  font-size: var(--font-lg);
}
.ip-hata i {
  color: var(--danger-on-soft);
}
.ip-form {
  display: grid;
  grid-template-columns: 1fr 1.4fr auto;
  gap: var(--space-4);
  align-items: end;
  margin-bottom: var(--space-5);
  padding: var(--space-5);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-muted);
}
.ip-form-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  min-width: 0;
}
.ip-form-alan label {
  font-size: var(--font-sm);
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
}
.ip-form-aktif {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  min-height: var(--dokunma-hedef);
  font-size: var(--font-md);
  color: var(--text-secondary);
}
.ip-form-aksiyon {
  display: flex;
  gap: var(--space-2);
  grid-column: 1 / -1;
  justify-content: flex-end;
}
.ip-tablo-sarmal {
  max-width: 100%;
  overflow-x: auto;
  overscroll-behavior-x: contain;
}
/* Masaustunde iki sutunlu kart genisligine sigar; sabit min-width yatay
   kaydirma cubugu uretiyordu. Yalniz dar ekranda ve dolu listede kaydirma
   gerekir (asagidaki medya kurali). */
.ip-tablo {
  width: 100%;
  min-width: 0;
  border-collapse: collapse;
  font-size: var(--font-md);
}
.ip-tablo th {
  padding: var(--space-3) var(--space-4);
  text-align: left;
  font-size: var(--font-sm);
  font-weight: var(--weight-semibold);
  color: var(--text-muted);
  border-bottom: 1px solid var(--border);
}
.ip-tablo td {
  padding: var(--space-3) var(--space-4);
  color: var(--text-secondary);
  border-bottom: 1px solid var(--border);
  overflow-wrap: anywhere;
}
.ip-tablo code {
  color: var(--text-primary);
  font-size: var(--font-md);
}
.ip-tablo-islem {
  text-align: right;
  white-space: nowrap;
}
.ip-durum {
  display: inline-flex;
  padding: var(--space-1) var(--space-3);
  border-radius: var(--radius-pill);
  background: var(--success-soft);
  color: var(--success-text);
  font-size: var(--font-sm);
  font-weight: var(--weight-semibold);
}
.ip-durum--pasif {
  background: var(--bg-muted);
  color: var(--text-muted);
}
.ip-yukleniyor {
  padding: var(--space-3) 0;
}
.ip-bos {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: var(--space-2);
  margin: 0;
  padding: var(--space-6) var(--space-4);
  color: var(--text-muted);
  font-size: var(--font-md);
  text-align: center;
}
.ip-bos i {
  font-size: var(--font-xl);
  opacity: 0.65;
}
@media (max-width: 620px) {
  .ip-form {
    grid-template-columns: 1fr;
  }
  .ip-form-aksiyon {
    grid-column: 1;
  }
  /* Kaydirma yalniz gercek satir varsa gerekir; bos durumda cubuk cikmaz. */
  .ip-tablo-sarmal:has(tbody tr) .ip-tablo {
    min-width: 480px;
  }
}
</style>
