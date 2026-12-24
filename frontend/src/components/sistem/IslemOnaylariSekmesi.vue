<template>
  <div class="sm-icerik">
    <div
      class="sm-alt-sekmeler"
      role="tablist"
      :aria-label="t('sistem.onay.altPolitikalar')"
    >
      <button
        v-for="alt in altSekmeler"
        :key="alt.id"
        type="button"
        role="tab"
        class="sm-alt-sekme"
        :class="{ 'sm-alt-sekme--aktif': aktifAlt === alt.id }"
        :aria-selected="aktifAlt === alt.id ? 'true' : 'false'"
        :data-test="`onay-alt-${alt.id}`"
        @click="altSec(alt.id)"
      >
        <i
          :class="alt.icon"
          aria-hidden="true"
        />
        {{ alt.label }}
      </button>
    </div>

    <!-- POLITIKALAR -->
    <div
      v-if="aktifAlt === 'politikalar'"
      class="sm-kart"
    >
      <div class="sm-kart-ust">
        <div>
          <h2 class="sm-kart-baslik">
            {{ t('sistem.onay.politika.politika__baslik') }}
          </h2>
          <p class="sm-alt-not">
            {{ t('sistem.onay.politika.politika__aciklama') }}
          </p>
        </div>
        <Button
          :label="t('sistem.onay.politika.politika__yeni')"
          icon="pi pi-plus"
          size="small"
          @click="politikaYeniAc"
        />
      </div>

      <div
        v-if="yukleniyor"
        class="sm-yukleniyor"
      >
        <i
          class="pi pi-spin pi-spinner"
          aria-hidden="true"
        />
        {{ t('sistem.yukleniyor') }}
      </div>
      <div
        v-else-if="!politikalar.length"
        class="sm-bos"
      >
        <span>{{ t('sistem.onay.politika.politika__bos') }}</span>
      </div>
      <div
        v-else
        class="sm-kart-grid"
      >
        <div
          v-for="politika in politikalar"
          :key="politika.id || politika.islemKodu"
          class="sm-kart"
        >
          <div class="sm-zaman-ust">
            <div class="sm-satir-grup">
              <span class="sm-rozet sm-rozet--bilgi">{{ politika.islemKodu }}</span>
              <span
                class="sm-rozet"
                :class="politika.aktif ? 'sm-rozet--iyi' : 'sm-rozet--notr'"
              >{{ politika.aktif ? t('sistem.onay.politika.politika__aktif') : t('sistem.sistem__oturumlar.pasifDurum') }}</span>
            </div>
            <ToggleSwitch
              :model-value="!!politika.aktif"
              :aria-label="t('sistem.onay.politika.politika__aktif')"
              @update:model-value="politikaAktifDegistir(politika)"
            />
          </div>
          <strong>{{ politika.ad || politika.islemKodu }}</strong>
          <p
            v-if="politika.aciklama"
            class="sm-alt-not"
          >
            {{ politika.aciklama }}
          </p>
          <div class="sm-chip-liste">
            <span class="sm-rozet">{{ t('sistem.onay.politika.gerekenOnay') }}: {{ politika.gerekenOnay ?? 1 }}</span>
            <span class="sm-rozet">{{ t('sistem.onay.politika.gecerlilik') }}: {{ politika.gecerlilikDakika ?? 120 }}</span>
            <span class="sm-rozet">{{ t('sistem.onay.politika.uygulamaModu') }}: {{ politika.uygulamaModu || 'BLOK' }}</span>
          </div>
          <div
            v-if="politika.onaylayiciRoller"
            class="sm-satir-grup"
          >
            <span class="sm-meta-etiket">{{ t('sistem.onay.politika.roller') }}:</span>
            <span>{{ politika.onaylayiciRoller }}</span>
          </div>
          <div class="sm-satir-grup">
            <Button
              :label="t('sistem.duzenle')"
              icon="pi pi-pencil"
              size="small"
              outlined
              @click="politikaDuzenleAc(politika)"
            />
            <Button
              :label="t('sistem.sil')"
              icon="pi pi-trash"
              size="small"
              severity="danger"
              text
              @click="politikaSilSor(politika)"
            />
          </div>
        </div>
      </div>
    </div>

    <!-- TALEPLER -->
    <div
      v-else-if="aktifAlt === 'talepler'"
      class="sm-kart"
    >
      <div class="sm-kart-ust">
        <h2 class="sm-kart-baslik">
          {{ t('sistem.onay.talep.talep__baslik') }}
        </h2>
        <div class="sm-satir-grup">
          <Select
            v-model="talepDurum"
            :options="durumSecenekleri"
            option-label="label"
            option-value="value"
            :aria-label="t('sistem.onay.talep.talep__durum')"
            @change="talepleriYukle"
          />
          <Button
            :label="t('sistem.onay.talep.talep__yeni')"
            icon="pi pi-plus"
            size="small"
            @click="talepYeniAc"
          />
        </div>
      </div>

      <div
        v-if="yukleniyor"
        class="sm-yukleniyor"
      >
        <i
          class="pi pi-spin pi-spinner"
          aria-hidden="true"
        />
        {{ t('sistem.yukleniyor') }}
      </div>
      <div
        v-else-if="!talepler.length"
        class="sm-bos"
      >
        <span>{{ t('sistem.onay.talep.talep__bos') }}</span>
      </div>
      <div
        v-else
        class="sm-tablo-sarici"
      >
        <table class="sm-tablo">
          <thead>
            <tr>
              <th scope="col">
                {{ t('sistem.baslik') }}
              </th>
              <th scope="col">
                {{ t('sistem.onay.talep.talep__politika') }}
              </th>
              <th scope="col">
                {{ t('sistem.durum') }}
              </th>
              <th scope="col">
                {{ t('sistem.onay.talep.olusturma') }}
              </th>
              <th scope="col">
                {{ t('sistem.detay') }}
              </th>
            </tr>
          </thead>
          <tbody>
            <tr
              v-for="talep in talepler"
              :id="`talep-${talep.id}`"
              :key="talep.id"
              class="sm-tablo-satir-tikla"
              @click="talepAc(talep)"
            >
              <td>
                <div>{{ talep.baslik || '-' }}</div>
                <span
                  v-if="talep.aciklama"
                  class="sm-meta-etiket"
                >{{ talep.aciklama }}</span>
              </td>
              <td>{{ talep.islemKodu || '-' }}</td>
              <td>
                <span
                  class="sm-rozet"
                  :class="talepDurumSinifi(talep.durum)"
                >{{ talepDurumEtiketi(talep.durum) }}</span>
              </td>
              <td class="sm-hucre-dar">
                {{ formatTarihSaat(talep.olusturmaTarihi) }}
              </td>
              <td>
                <Button
                  :label="t('sistem.detay')"
                  size="small"
                  text
                  @click.stop="talepAc(talep)"
                />
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- BANA BEKLEYEN -->
    <div
      v-else
      class="sm-kart"
    >
      <h2 class="sm-kart-baslik">
        {{ t('sistem.onay.talep.bekleyenBaslik') }}
      </h2>
      <div
        v-if="yukleniyor"
        class="sm-yukleniyor"
      >
        <i
          class="pi pi-spin pi-spinner"
          aria-hidden="true"
        />
        {{ t('sistem.yukleniyor') }}
      </div>
      <div
        v-else-if="!bekleyenler.length"
        class="sm-bos"
      >
        <i
          class="pi pi-check-circle"
          aria-hidden="true"
        />
        <span>{{ t('sistem.onay.talep.bekleyenBos') }}</span>
      </div>
      <div
        v-else
        class="sm-kart-grid"
      >
        <div
          v-for="talep in bekleyenler"
          :key="talep.id"
          class="sm-kart"
        >
          <div class="sm-zaman-ust">
            <strong>{{ talep.baslik || talep.islemKodu }}</strong>
            <span class="sm-rozet sm-rozet--uyari">{{ talepDurumEtiketi(talep.durum) }}</span>
          </div>
          <p
            v-if="talep.aciklama"
            class="sm-alt-not"
          >
            {{ talep.aciklama }}
          </p>
          <span class="sm-meta-etiket">{{ formatTarihSaat(talep.olusturmaTarihi) }}</span>
          <div class="sm-satir-grup">
            <Button
              :label="t('sistem.onay.talep.onayla')"
              icon="pi pi-check"
              size="small"
              severity="success"
              :loading="islemde"
              @click="hizliOnayla(talep)"
            />
            <Button
              :label="t('sistem.onay.talep.reddet')"
              icon="pi pi-times"
              size="small"
              severity="danger"
              outlined
              @click="redSor(talep)"
            />
            <Button
              :label="t('sistem.detay')"
              size="small"
              text
              @click="talepAc(talep)"
            />
          </div>
        </div>
      </div>
    </div>

    <!-- POLITIKA DIYALOGU -->
    <AppDialog
      v-model:visible="politikaDialog"
      :header="politikaForm.id ? t('sistem.onay.politika.politika__duzenle') : t('sistem.onay.politika.politika__yeni')"
      size="md"
    >
      <div class="sm-form-grid">
        <div class="sm-alan">
          <label for="pol-kod">{{ t('sistem.onay.politika.kod') }}</label>
          <InputText
            id="pol-kod"
            v-model="politikaForm.islemKodu"
            :disabled="!!politikaForm.id"
            :aria-label="t('sistem.onay.politika.kod')"
          />
        </div>
        <div class="sm-alan">
          <label for="pol-ad">{{ t('sistem.onay.politika.ad') }}</label>
          <InputText
            id="pol-ad"
            v-model="politikaForm.ad"
            :aria-label="t('sistem.onay.politika.ad')"
          />
        </div>
        <div class="sm-alan">
          <label for="pol-modul">{{ t('sistem.onay.politika.politika__modul') }}</label>
          <InputText
            id="pol-modul"
            v-model="politikaForm.modul"
            :aria-label="t('sistem.onay.politika.politika__modul')"
          />
        </div>
        <div class="sm-alan">
          <label for="pol-onay">{{ t('sistem.onay.politika.gerekenOnay') }}</label>
          <InputNumber
            id="pol-onay"
            v-model="politikaForm.gerekenOnay"
            :min="1"
            :max="10"
            class="w-full"
            :aria-label="t('sistem.onay.politika.gerekenOnay')"
          />
        </div>
        <div class="sm-alan">
          <label for="pol-gecerlilik">{{ t('sistem.onay.politika.gecerlilik') }}</label>
          <InputNumber
            id="pol-gecerlilik"
            v-model="politikaForm.gecerlilikDakika"
            :min="5"
            class="w-full"
            :aria-label="t('sistem.onay.politika.gecerlilik')"
          />
        </div>
        <div class="sm-alan">
          <label for="pol-mod">{{ t('sistem.onay.politika.uygulamaModu') }}</label>
          <Select
            id="pol-mod"
            v-model="politikaForm.uygulamaModu"
            :options="uygulamaModlari"
            option-label="label"
            option-value="value"
            class="w-full"
            :aria-label="t('sistem.onay.politika.uygulamaModu')"
          />
        </div>
        <div class="sm-alan sm-alan-genis">
          <label for="pol-roller">{{ t('sistem.onay.politika.roller') }}</label>
          <InputText
            id="pol-roller"
            v-model="politikaForm.onaylayiciRoller"
            :placeholder="t('sistem.onay.politika.rollerIpucu')"
            :aria-label="t('sistem.onay.politika.roller')"
          />
        </div>
        <div class="sm-alan sm-alan-genis">
          <label for="pol-aciklama">{{ t('sistem.onay.politika.aciklamaAlani') }}</label>
          <Textarea
            id="pol-aciklama"
            v-model="politikaForm.aciklama"
            rows="2"
            auto-resize
            :aria-label="t('sistem.onay.politika.aciklamaAlani')"
          />
        </div>
      </div>
      <div class="sm-satir-grup">
        <Checkbox
          v-model="politikaForm.aktif"
          :binary="true"
          input-id="pol-aktif"
          :aria-label="t('sistem.onay.politika.politika__aktif')"
        />
        <label for="pol-aktif">{{ t('sistem.onay.politika.politika__aktif') }}</label>
      </div>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          size="small"
          text
          @click="politikaDialog = false"
        />
        <Button
          :label="t('sistem.kaydet')"
          size="small"
          :loading="islemde"
          @click="politikaKaydet"
        />
      </template>
    </AppDialog>

    <AppDialog
      v-model:visible="politikaSilAcik"
      :header="t('sistem.onay.politika.silBaslik')"
      size="sm"
    >
      <p class="sm-alt-not">
        {{ t('sistem.onay.politika.silOnay') }}
      </p>
      <div
        v-if="seciliPolitika"
        class="sm-bilgi-kutu"
      >
        {{ seciliPolitika.islemKodu }} - {{ seciliPolitika.ad }}
      </div>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          size="small"
          text
          @click="politikaSilAcik = false"
        />
        <Button
          :label="t('sistem.sil')"
          size="small"
          severity="danger"
          :loading="islemde"
          @click="politikaSil"
        />
      </template>
    </AppDialog>

    <!-- YENI TALEP DIYALOGU -->
    <AppDialog
      v-model:visible="talepDialog"
      :header="t('sistem.onay.talep.talep__yeni')"
      size="lg"
    >
      <div class="sm-form-grid">
        <div class="sm-alan">
          <label for="talep-politika">{{ t('sistem.onay.talep.talep__politika') }}</label>
          <Select
            id="talep-politika"
            v-model="talepForm.politikaId"
            :options="aktifPolitikaSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            :aria-label="t('sistem.onay.talep.talep__politika')"
          />
        </div>
        <div class="sm-alan">
          <label for="talep-baslik">{{ t('sistem.onay.talep.baslikAlani') }}</label>
          <InputText
            id="talep-baslik"
            v-model="talepForm.baslik"
            :aria-label="t('sistem.onay.talep.baslikAlani')"
          />
        </div>
        <div class="sm-alan sm-alan-genis">
          <label for="talep-aciklama">{{ t('sistem.onay.talep.talep__aciklamaAlani') }}</label>
          <Textarea
            id="talep-aciklama"
            v-model="talepForm.aciklama"
            rows="2"
            auto-resize
            :aria-label="t('sistem.onay.talep.talep__aciklamaAlani')"
          />
        </div>
        <div class="sm-alan sm-alan-genis">
          <label for="talep-payload">{{ t('sistem.onay.talep.payload') }}</label>
          <Textarea
            id="talep-payload"
            v-model="talepForm.payload"
            rows="4"
            auto-resize
            :aria-label="t('sistem.onay.talep.payload')"
          />
        </div>
        <div class="sm-alan sm-alan-genis">
          <label for="talep-onaylayici">{{ t('sistem.onay.talep.onaylayicilar') }}</label>
          <div class="sm-satir-grup">
            <Select
              id="talep-onaylayici"
              v-model="onaylayiciSecim"
              :options="kullaniciSecenekleri"
              option-label="label"
              option-value="value"
              class="w-full"
              :placeholder="t('sistem.onay.talep.onaylayiciSec')"
              :aria-label="t('sistem.onay.talep.onaylayicilar')"
            />
            <Button
              :label="t('sistem.onay.talep.onaylayiciEkle')"
              icon="pi pi-plus"
              size="small"
              outlined
              @click="onaylayiciEkle"
            />
          </div>
          <ol
            v-if="talepForm.onaylayicilar.length"
            class="sm-adim-liste"
          >
            <li
              v-for="(uid, idx) in talepForm.onaylayicilar"
              :key="`${uid}-${idx}`"
            >
              {{ kullaniciAdi(uid) }}
              <Button
                :label="t('sistem.onay.talep.kaldir')"
                size="small"
                text
                severity="danger"
                @click="onaylayiciKaldir(idx)"
              />
            </li>
          </ol>
        </div>
      </div>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          size="small"
          text
          @click="talepDialog = false"
        />
        <Button
          :label="t('sistem.onay.talep.olustur')"
          size="small"
          :loading="islemde"
          @click="talepOlustur"
        />
      </template>
    </AppDialog>

    <!-- TALEP DETAY -->
    <AppDialog
      v-model:visible="talepDetayAcik"
      :header="t('sistem.onay.talep.talep__detayBaslik')"
      size="lg"
    >
      <div
        v-if="seciliTalep"
        class="sm-icerik"
      >
        <div class="sm-zaman-ust">
          <div>
            <h3 class="sm-kart-baslik">
              {{ seciliTalep.baslik || seciliTalep.islemKodu }}
            </h3>
            <span class="sm-meta-etiket">{{ formatTarihSaat(seciliTalep.olusturmaTarihi) }}</span>
          </div>
          <span
            class="sm-rozet"
            :class="talepDurumSinifi(seciliTalep.durum)"
          >{{ talepDurumEtiketi(seciliTalep.durum) }}</span>
        </div>
        <p
          v-if="seciliTalep.aciklama"
          class="sm-alt-not"
        >
          {{ seciliTalep.aciklama }}
        </p>
        <div class="sm-detay-grid">
          <div class="sm-meta-alan">
            <span class="sm-meta-etiket">{{ t('sistem.onay.talep.talep__politika') }}</span>
            <span class="sm-meta-deger">{{ seciliTalep.islemKodu || '-' }}</span>
          </div>
          <div class="sm-meta-alan">
            <span class="sm-meta-etiket">{{ t('sistem.onay.politika.gecerlilik') }}</span>
            <span class="sm-meta-deger">{{ formatTarihSaat(seciliTalep.sonGecerlilik) }}</span>
          </div>
          <div class="sm-meta-alan">
            <span class="sm-meta-etiket">{{ t('sistem.onay.talep.payload') }}</span>
            <span class="sm-meta-deger">{{ seciliTalep.payloadHash || '-' }}</span>
          </div>
        </div>
        <pre
          v-if="seciliTalep.payload"
          class="sm-pre"
        >{{ seciliTalep.payload }}</pre>

        <div>
          <h3 class="sm-kart-baslik">
            {{ t('sistem.onay.talep.adimlar') }}
          </h3>
          <ol class="sm-adim-liste">
            <li
              v-for="adim in seciliTalep.adimlar || []"
              :key="adim.id || adim.adimNo"
            >
              <div class="sm-satir-grup">
                <strong>{{ t('sistem.onay.talep.adim', { n: adim.adimNo }) }}</strong>
                <span>{{ kullaniciAdi(adim.onaylayiciKullaniciId) }}</span>
                <span
                  class="sm-rozet"
                  :class="adimDurumSinifi(adim.durum)"
                >{{ adim.durum || '-' }}</span>
                <span
                  v-if="adim.onaylayiciRol"
                  class="sm-meta-etiket"
                >{{ adim.onaylayiciRol }}</span>
              </div>
              <div
                v-if="adim.gerekce"
                class="sm-alt-not"
              >
                {{ t('sistem.onay.talep.gerekce') }}: {{ adim.gerekce }}
              </div>
              <span
                v-if="adim.kararTarihi"
                class="sm-meta-etiket"
              >{{ formatTarihSaat(adim.kararTarihi) }}</span>
            </li>
          </ol>
        </div>

        <template v-if="seciliTalep.durum === 'BEKLIYOR'">
          <div class="sm-alan">
            <label for="talep-gerekce">{{ t('sistem.onay.talep.gerekceOpsiyonel') }}</label>
            <InputText
              id="talep-gerekce"
              v-model="onayGerekce"
              :aria-label="t('sistem.onay.talep.gerekceOpsiyonel')"
            />
          </div>
          <div class="sm-satir-grup">
            <Button
              :label="t('sistem.onay.talep.onayla')"
              icon="pi pi-check"
              severity="success"
              :loading="islemde"
              @click="talepOnayla(seciliTalep)"
            />
            <Button
              :label="t('sistem.onay.talep.reddet')"
              icon="pi pi-times"
              severity="danger"
              outlined
              @click="redSor(seciliTalep)"
            />
            <Button
              :label="t('sistem.onay.talep.iptalEt')"
              icon="pi pi-ban"
              severity="secondary"
              text
              :loading="islemde"
              @click="talepIptal(seciliTalep)"
            />
          </div>
        </template>
      </div>
    </AppDialog>

    <AppDialog
      v-model:visible="redAcik"
      :header="t('sistem.onay.talep.redBaslik')"
      size="sm"
    >
      <p class="sm-alt-not">
        {{ t('sistem.onay.talep.redAciklama') }}
      </p>
      <div class="sm-alan">
        <label for="red-gerekce">{{ t('sistem.onay.talep.gerekce') }}</label>
        <Textarea
          id="red-gerekce"
          v-model="redGerekce"
          rows="3"
          auto-resize
          :aria-label="t('sistem.onay.talep.gerekce')"
        />
      </div>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          size="small"
          text
          @click="redAcik = false"
        />
        <Button
          :label="t('sistem.onay.talep.reddet')"
          size="small"
          severity="danger"
          :loading="islemde"
          @click="talepReddet"
        />
      </template>
    </AppDialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import AppDialog from '../AppDialog.vue'
import { islemOnayAPI, sistemAuditAPI } from '../../api/index.js'
import { useToastBildirim } from '../../composables/useToastBildirim.js'
import { formatTarihSaat } from '../../utils/format.js'
import { hataMesajiAl } from './sistemYardimci.js'

const { t } = useI18n()
const toastBildirim = useToastBildirim()

const altSekmeler = computed(() => [
  { id: 'politikalar', label: t('sistem.onay.altPolitikalar'), icon: 'pi pi-sliders-h' },
  { id: 'talepler', label: t('sistem.onay.altTalepler'), icon: 'pi pi-list' },
  { id: 'bekleyen', label: t('sistem.onay.altBekleyen'), icon: 'pi pi-inbox' }
])
const aktifAlt = ref('politikalar')

const politikalar = ref([])
const talepler = ref([])
const bekleyenler = ref([])
const kullanicilar = ref([])
const yukleniyor = ref(false)
const islemde = ref(false)
const talepDurum = ref('')

const durumSecenekleri = computed(() => [
  { value: '', label: t('sistem.tumu') },
  { value: 'BEKLIYOR', label: t('sistem.onay.talep.durumlar.BEKLIYOR') },
  { value: 'ONAYLANDI', label: t('sistem.onay.talep.durumlar.ONAYLANDI') },
  { value: 'REDDEDILDI', label: t('sistem.onay.talep.durumlar.REDDEDILDI') },
  { value: 'IPTAL', label: t('sistem.onay.talep.durumlar.IPTAL') },
  { value: 'SURESI_DOLDU', label: t('sistem.onay.talep.durumlar.SURESI_DOLDU') }
])

const uygulamaModlari = computed(() => [
  { value: 'BLOK', label: t('sistem.onay.politika.uygulamaBlok') },
  { value: 'UYARI', label: t('sistem.onay.politika.uygulamaUyari') }
])

const kullaniciSecenekleri = computed(() =>
  kullanicilar.value.map((k) => ({
    value: k.id,
    label: `${k.displayName || k.username || k.id} (${k.role || ''})`
  }))
)
const kullaniciAdi = (id) => {
  const k = kullanicilar.value.find((x) => x.id === id)
  return k ? `${k.displayName || k.username} (${k.role || id})` : String(id ?? '-')
}

const aktifPolitikaSecenekleri = computed(() =>
  politikalar.value
    .filter((p) => p.aktif !== false)
    .map((p) => ({ value: p.islemKodu, label: `${p.ad || p.islemKodu} (${p.islemKodu})` }))
)

const talepDurumSinifi = (durum) => {
  if (durum === 'ONAYLANDI') return 'sm-rozet--iyi'
  if (durum === 'REDDEDILDI') return 'sm-rozet--kotu'
  if (durum === 'BEKLIYOR') return 'sm-rozet--uyari'
  return ''
}
const talepDurumEtiketi = (durum) => {
  const anahtar = `sistem.onay.talep.durumlar.${durum}`
  return t(anahtar) || durum || '-'
}
const adimDurumSinifi = (durum) => {
  if (durum === 'ONAYLANDI') return 'sm-rozet--iyi'
  if (durum === 'REDDEDILDI') return 'sm-rozet--kotu'
  return 'sm-rozet--uyari'
}

const durumlariYukle = async () => {
  yukleniyor.value = true
  try {
    const promises = [islemOnayAPI.politikalar()]
    promises.push(islemOnayAPI.talepler(talepDurum.value ? { durum: talepDurum.value } : {}))
    promises.push(islemOnayAPI.benimBekleyenler())
    if (!kullanicilar.value.length) promises.push(sistemAuditAPI.kullanicilar())
    const sonuclar = await Promise.allSettled(promises)
    if (sonuclar[0].status === 'fulfilled') {
      politikalar.value = Array.isArray(sonuclar[0].value.data) ? sonuclar[0].value.data : []
    }
    if (sonuclar[1].status === 'fulfilled') {
      talepler.value = Array.isArray(sonuclar[1].value.data) ? sonuclar[1].value.data : []
    }
    if (sonuclar[2].status === 'fulfilled') {
      bekleyenler.value = Array.isArray(sonuclar[2].value.data) ? sonuclar[2].value.data : []
    }
    if (sonuclar[3]?.status === 'fulfilled' && Array.isArray(sonuclar[3].value.data)) {
      kullanicilar.value = sonuclar[3].value.data
    }
    const hata = sonuclar.find((s) => s.status === 'rejected')
    if (hata && sonuclar.every((s) => s.status === 'rejected')) {
      toastBildirim.hata(hataMesajiAl(hata.reason, t('sistem.hataYukleme')))
    }
  } finally {
    yukleniyor.value = false
  }
}

const politikalarYukle = async () => {
  try {
    const res = await islemOnayAPI.politikalar()
    politikalar.value = Array.isArray(res.data) ? res.data : []
  } catch (err) {
    toastBildirim.hata(hataMesajiAl(err, t('sistem.hataYukleme')))
  }
}
const talepleriYukle = async () => {
  yukleniyor.value = true
  try {
    const res = await islemOnayAPI.talepler(talepDurum.value ? { durum: talepDurum.value } : {})
    talepler.value = Array.isArray(res.data) ? res.data : []
  } catch (err) {
    talepler.value = []
    toastBildirim.hata(hataMesajiAl(err, t('sistem.hataYukleme')))
  } finally {
    yukleniyor.value = false
  }
}
const bekleyenleriYukle = async () => {
  try {
    const res = await islemOnayAPI.benimBekleyenler()
    bekleyenler.value = Array.isArray(res.data) ? res.data : []
  } catch {
    /* opsiyonel */
  }
}

const altSec = (id) => {
  aktifAlt.value = id
  if (id === 'politikalar') politikalarYukle()
  else if (id === 'talepler') talepleriYukle()
  else bekleyenleriYukle()
}

// Politikalar
const politikaDialog = ref(false)
const politikaSilAcik = ref(false)
const seciliPolitika = ref(null)
const politikaForm = reactive({
  id: null,
  islemKodu: '',
  ad: '',
  aciklama: '',
  modul: '',
  aktif: true,
  gerekenOnay: 1,
  onaylayiciRoller: '',
  gecerlilikDakika: 120,
  uygulamaModu: 'BLOK'
})

const politikaFormuDoldur = (p = null) => {
  politikaForm.id = p?.id ?? null
  politikaForm.islemKodu = p?.islemKodu || ''
  politikaForm.ad = p?.ad || ''
  politikaForm.aciklama = p?.aciklama || ''
  politikaForm.modul = p?.modul || ''
  politikaForm.aktif = p?.aktif !== false
  politikaForm.gerekenOnay = p?.gerekenOnay ?? 1
  politikaForm.onaylayiciRoller = p?.onaylayiciRoller || ''
  politikaForm.gecerlilikDakika = p?.gecerlilikDakika ?? 120
  politikaForm.uygulamaModu = p?.uygulamaModu || 'BLOK'
}

const politikaYeniAc = () => {
  politikaFormuDoldur(null)
  politikaDialog.value = true
}
const politikaDuzenleAc = (p) => {
  politikaFormuDoldur(p)
  politikaDialog.value = true
}

const politikaKaydet = async () => {
  if (!String(politikaForm.islemKodu || '').trim()) {
    toastBildirim.uyari(t('sistem.onay.politika.kodZorunlu'))
    return
  }
  islemde.value = true
  try {
    await islemOnayAPI.politikaKaydet({ ...politikaForm })
    toastBildirim.basarili(t('sistem.kaydedildi'))
    politikaDialog.value = false
    await politikalarYukle()
  } catch (err) {
    toastBildirim.hata(hataMesajiAl(err, t('sistem.islemBasarisiz')))
  } finally {
    islemde.value = false
  }
}

const politikaAktifDegistir = async (p) => {
  try {
    await islemOnayAPI.politikaKaydet({
      islemKodu: p.islemKodu,
      ad: p.ad,
      aciklama: p.aciklama,
      modul: p.modul,
      aktif: !p.aktif,
      gerekenOnay: p.gerekenOnay,
      onaylayiciRoller: p.onaylayiciRoller || '',
      gecerlilikDakika: p.gecerlilikDakika,
      uygulamaModu: p.uygulamaModu
    })
    toastBildirim.basarili(t('sistem.kaydedildi'))
    await politikalarYukle()
  } catch (err) {
    toastBildirim.hata(hataMesajiAl(err, t('sistem.islemBasarisiz')))
  }
}

const politikaSilSor = (p) => {
  seciliPolitika.value = p
  politikaSilAcik.value = true
}
const politikaSil = async () => {
  if (!seciliPolitika.value?.id) return
  islemde.value = true
  try {
    await islemOnayAPI.politikaSil(seciliPolitika.value.id)
    toastBildirim.basarili(t('sistem.silindi'))
    politikaSilAcik.value = false
    await politikalarYukle()
  } catch (err) {
    toastBildirim.hata(hataMesajiAl(err, t('sistem.islemBasarisiz')))
  } finally {
    islemde.value = false
  }
}

// Talepler
const talepDialog = ref(false)
const talepDetayAcik = ref(false)
const seciliTalep = ref(null)
const onaylayiciSecim = ref('')
const onayGerekce = ref('')
const talepForm = reactive({
  politikaId: '',
  baslik: '',
  aciklama: '',
  payload: '',
  onaylayicilar: []
})

const talepYeniAc = async () => {
  if (!politikalar.value.length) await politikalarYukle()
  talepForm.politikaId = aktifPolitikaSecenekleri.value[0]?.value || ''
  talepForm.baslik = ''
  talepForm.aciklama = ''
  talepForm.payload = ''
  talepForm.onaylayicilar = []
  onaylayiciSecim.value = ''
  talepDialog.value = true
}

const onaylayiciEkle = () => {
  if (onaylayiciSecim.value === '' || onaylayiciSecim.value == null) return
  if (!talepForm.onaylayicilar.includes(onaylayiciSecim.value)) {
    talepForm.onaylayicilar.push(onaylayiciSecim.value)
  }
}
const onaylayiciKaldir = (idx) => {
  talepForm.onaylayicilar.splice(idx, 1)
}

const talepOlustur = async () => {
  if (!String(talepForm.baslik || '').trim()) {
    toastBildirim.uyari(t('sistem.onay.talep.baslikZorunlu'))
    return
  }
  if (!talepForm.onaylayicilar.length) {
    toastBildirim.uyari(t('sistem.onay.talep.onaylayiciZorunlu'))
    return
  }
  if (talepForm.payload) {
    try {
      JSON.parse(talepForm.payload)
    } catch {
      toastBildirim.uyari(t('sistem.onay.talep.payloadGecersiz'))
      return
    }
  }
  islemde.value = true
  try {
    await islemOnayAPI.talepOlustur({
      islemKodu: talepForm.politikaId,
      baslik: talepForm.baslik,
      aciklama: talepForm.aciklama || undefined,
      payload: talepForm.payload || undefined,
      onaylayicilar: [...talepForm.onaylayicilar]
    })
    toastBildirim.basarili(t('sistem.onay.talep.olusturuldu'))
    talepDialog.value = false
    await Promise.all([talepleriYukle(), bekleyenleriYukle()])
  } catch (err) {
    toastBildirim.hata(hataMesajiAl(err, t('sistem.islemBasarisiz')))
  } finally {
    islemde.value = false
  }
}

const talepAc = async (talep) => {
  seciliTalep.value = { ...talep }
  onayGerekce.value = ''
  talepDetayAcik.value = true
}

const talebiYenile = async () => {
  await Promise.all([talepleriYukle(), bekleyenleriYukle()])
  if (seciliTalep.value?.id) {
    const guncel = talepler.value.find((x) => x.id === seciliTalep.value.id)
    if (guncel) seciliTalep.value = { ...guncel }
  }
}

const talepOnayla = async (talep) => {
  if (!talep?.id) return
  islemde.value = true
  try {
    if (onayGerekce.value) await islemOnayAPI.onayla(talep.id, { gerekce: onayGerekce.value })
    else await islemOnayAPI.onayla(talep.id, {})
    toastBildirim.basarili(t('sistem.onay.talep.onaylandi'))
    onayGerekce.value = ''
    await talebiYenile()
  } catch (err) {
    toastBildirim.hata(hataMesajiAl(err, t('sistem.islemBasarisiz')))
  } finally {
    islemde.value = false
  }
}

const hizliOnayla = (talep) => talepOnayla(talep)

const talepIptal = async (talep) => {
  if (!talep?.id) return
  islemde.value = true
  try {
    await islemOnayAPI.iptal(talep.id)
    toastBildirim.basarili(t('sistem.onay.talep.iptalEdildi'))
    await talebiYenile()
  } catch (err) {
    toastBildirim.hata(hataMesajiAl(err, t('sistem.islemBasarisiz')))
  } finally {
    islemde.value = false
  }
}

const redAcik = ref(false)
const redGerekce = ref('')
const redTalep = ref(null)

const redSor = (talep) => {
  redTalep.value = talep
  redGerekce.value = ''
  redAcik.value = true
}

const talepReddet = async () => {
  if (!redTalep.value?.id) return
  if (!String(redGerekce.value || '').trim()) {
    toastBildirim.uyari(t('sistem.onay.talep.redGerekceZorunlu'))
    return
  }
  islemde.value = true
  try {
    await islemOnayAPI.reddet(redTalep.value.id, { gerekce: redGerekce.value })
    toastBildirim.basarili(t('sistem.onay.talep.reddedildi'))
    redAcik.value = false
    await talebiYenile()
  } catch (err) {
    toastBildirim.hata(hataMesajiAl(err, t('sistem.islemBasarisiz')))
  } finally {
    islemde.value = false
  }
}

onMounted(durumlariYukle)
</script>
