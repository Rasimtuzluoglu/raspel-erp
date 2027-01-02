<template>
  <Card
    class="ayar-kart"
    data-test="passkey-kart"
  >
    <template #title>
      <h3>
        <i
          class="pi pi-key"
          aria-hidden="true"
        />{{ t('passkey.baslik') }}
      </h3>
    </template>
    <template #content>
      <p class="passkey-aciklama">
        {{ t('passkey.aciklama') }}
      </p>

      <p
        v-if="!destek"
        class="passkey-uyari"
        role="status"
      >
        <i class="pi pi-info-circle" />
        {{ t('passkey.desteklenmiyor') }}
      </p>

      <template v-else>
        <DataTable
          class="passkey-tablo"
          :value="liste"
          :loading="yukleniyor"
          size="small"
          data-test="passkey-liste"
        >
          <Column
            field="etiket"
            :header="t('passkey.etiket')"
          />
          <Column
            field="olusturmaTarihi"
            :header="t('passkey.olusturma')"
          >
            <template #body="{ data }">
              {{ tarih(data.olusturmaTarihi) }}
            </template>
          </Column>
          <Column
            field="sonKullanmaTarihi"
            :header="t('passkey.sonKullanma')"
          >
            <template #body="{ data }">
              {{ data.sonKullanmaTarihi ? tarih(data.sonKullanmaTarihi) : '—' }}
            </template>
          </Column>
          <Column style="width: 64px">
            <template #body="{ data }">
              <Button
                icon="pi pi-trash"
                severity="danger"
                text
                rounded
                :aria-label="t('passkey.sil')"
                :data-test="`passkey-sil-${data.id}`"
                @click="sil(data)"
              />
            </template>
          </Column>
          <template #empty>
            <div
              class="tablo-bos"
              data-test="passkey-bos"
            >
              <i
                class="pi pi-key"
                aria-hidden="true"
              />
              <span>{{ t('passkey.yok') }}</span>
            </div>
          </template>
        </DataTable>
      </template>

      <AppDialog
        v-model:visible="dialog"
        :header="t('passkey.ekleBaslik')"
        modal
        size="xs"
      >
        <div class="field">
          <label for="passkey-parola">{{ t('passkey.parola') }}</label>
          <InputText
            id="passkey-parola"
            v-model="parola"
            type="password"
            autocomplete="current-password"
            class="w-full"
            data-test="passkey-parola"
          />
          <small>{{ t('passkey.parolaIpucu') }}</small>
        </div>
        <div class="field">
          <label for="passkey-etiket">{{ t('passkey.etiket') }}</label>
          <InputText
            id="passkey-etiket"
            v-model="etiket"
            class="w-full"
            :placeholder="t('passkey.etiketIpucu')"
            data-test="passkey-etiket"
          />
        </div>

        <p
          v-if="hata"
          class="passkey-hata"
          role="alert"
        >
          {{ hata }}
        </p>

        <template #footer>
          <Button
            :label="t('passkey.iptal')"
            text
            @click="dialog = false"
          />
          <Button
            :label="t('passkey.kaydet')"
            icon="pi pi-check"
            :loading="kaydediliyor"
            data-test="passkey-kaydet"
            @click="ekle"
          />
        </template>
      </AppDialog>
    </template>
    <template #footer>
      <div
        v-if="destek"
        class="passkey-footer"
      >
        <Button
          :label="t('passkey.ekle')"
          icon="pi pi-plus"
          severity="secondary"
          outlined
          data-test="passkey-ekle"
          @click="dialogAc"
        />
      </div>
    </template>
  </Card>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import AppDialog from './AppDialog.vue'
import { passkeyAPI } from '../api/index.js'
import { passkeyDestekleniyor, passkeyOlustur } from '../utils/webauthn.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { formatDate } from '../utils/format.js'

const { t } = useI18n()
const toastBildirim = useToastBildirim()

const destek = passkeyDestekleniyor()
const liste = ref([])
const yukleniyor = ref(false)
const dialog = ref(false)
const parola = ref('')
const etiket = ref('')
const kaydediliyor = ref(false)
const hata = ref('')

const tarih = (deger) => (deger ? formatDate(deger) : '—')

const yukle = async () => {
  if (!destek) return
  yukleniyor.value = true
  try {
    const cevap = await passkeyAPI.listele()
    liste.value = Array.isArray(cevap.data) ? cevap.data : []
  } catch (err) {
    toastBildirim.hata(err.response?.data?.message || t('passkey.hata'))
  } finally {
    yukleniyor.value = false
  }
}

const dialogAc = () => {
  parola.value = ''
  etiket.value = ''
  hata.value = ''
  dialog.value = true
}

const ekle = async () => {
  hata.value = ''
  if (!parola.value.trim()) {
    hata.value = t('passkey.parolaZorunlu')
    return
  }
  kaydediliyor.value = true
  try {
    const secenek = await passkeyAPI.kayitSecenekleri(parola.value)
    const credential = await passkeyOlustur(secenek.data?.publicKey)
    if (!credential) return
    await passkeyAPI.kaydet({
      challengeId: secenek.data.challengeId,
      etiket: etiket.value.trim() || t('passkey.baslik'),
      credential
    })
    dialog.value = false
    toastBildirim.basarili(t('passkey.eklendi'))
    await yukle()
  } catch (err) {
    if (err?.name === 'NotAllowedError' || err?.name === 'AbortError') return
    hata.value = err.response?.data?.message || t('passkey.hata')
  } finally {
    kaydediliyor.value = false
  }
}

const sil = async (kayit) => {
  if (typeof window !== 'undefined' && typeof window.confirm === 'function'
      && !window.confirm(t('passkey.silOnay'))) {
    return
  }
  try {
    await passkeyAPI.sil(kayit.id)
    toastBildirim.basarili(t('passkey.silindi'))
    await yukle()
  } catch (err) {
    toastBildirim.hata(err.response?.data?.message || t('passkey.hata'))
  }
}

onMounted(yukle)
</script>

<style scoped>
.passkey-aciklama {
  margin: 0 0 var(--space-5);
  font-size: var(--font-md);
  color: var(--text-secondary);
}

.passkey-uyari {
  display: flex;
  align-items: flex-start;
  gap: var(--space-3);
  margin: 0;
  padding: var(--space-4) var(--space-5);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-muted);
  font-size: var(--font-sm);
  color: var(--text-secondary);
}

/* Kart icindeki tablo IP listesiyle ayni sade dili paylasir: seffaf baslik
   zemini, hairline alt cizgiler, muted baslik metni. app.css `@layer(app)`
   icinde `!important` kullandigi icin ayni katmanda ezilir. */
@layer app {
.passkey-tablo.p-datatable :deep(.p-datatable-thead > tr > th),
.passkey-tablo.p-datatable :deep(.p-datatable-header-cell) {
  background: transparent !important;
  padding: var(--space-3) var(--space-4) !important;
  border: none !important;
  border-bottom: 1px solid var(--border) !important;
  color: var(--text-muted) !important;
  font-size: var(--font-sm) !important;
  font-weight: var(--weight-semibold) !important;
  letter-spacing: normal !important;
  text-transform: none !important;
  text-align: left;
}
.passkey-tablo.p-datatable :deep(.p-datatable-tbody > tr > td) {
  padding: var(--space-3) var(--space-4) !important;
  border: none !important;
  border-bottom: 1px solid var(--border) !important;
  background: transparent !important;
  color: var(--text-secondary) !important;
  font-size: var(--font-md) !important;
}
.passkey-tablo.p-datatable :deep(.p-datatable-tbody > tr:nth-child(even)) {
  background: transparent !important;
}
.passkey-tablo.p-datatable :deep(.p-datatable-tbody > tr:last-child > td) {
  border-bottom: none !important;
}
.passkey-tablo.p-datatable :deep(.p-datatable-tbody > tr > td:has(> .tablo-bos)),
.passkey-tablo.p-datatable :deep(.p-datatable-empty-message > td) {
  padding: 0 !important;
  border-bottom: none !important;
}
}
.tablo-bos {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: var(--space-2);
  padding: var(--space-6) var(--space-4);
  color: var(--text-muted);
  font-size: var(--font-md);
  text-align: center;
}
.tablo-bos i {
  font-size: var(--font-xl);
  opacity: 0.65;
}

.passkey-footer {
  display: flex;
  justify-content: flex-end;
}

.passkey-hata {
  margin: var(--space-3) 0 0;
  font-size: var(--font-sm);
  color: var(--danger-text);
}
</style>

