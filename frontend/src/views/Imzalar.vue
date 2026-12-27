<template>
  <div class="imza-sayfa">
    <PageHeader
      :title="t('imza.title')"
      :description="t('imza.subtitle')"
      icon="pi pi-signature"
    >
      <template #actions>
        <Button
          :label="t('imza.yeniZarf')"
          icon="pi pi-plus"
          data-test="imza-yeni"
          @click="yeniZarfAc"
        />
      </template>
    </PageHeader>

    <!-- Ozet / KPI seridi -->
    <div
      v-if="ozetHata"
      class="imza-hata"
      role="alert"
      data-test="imza-ozet-hata"
    >
      <i
        class="pi pi-exclamation-triangle"
        aria-hidden="true"
      />
      <span>{{ ozetHata }}</span>
      <Button
        :label="t('common.tekrarDene')"
        icon="pi pi-refresh"
        size="small"
        outlined
        @click="ozetYukle"
      />
    </div>
    <div
      v-else-if="ozetYukleniyor && !ozet"
      class="imza-kpi-grid"
      aria-hidden="true"
      data-test="imza-kpi-iskelet"
    >
      <SkeletonLoader
        v-for="i in 4"
        :key="i"
        height="86px"
      />
    </div>
    <div
      v-else
      class="imza-kpi-grid"
      data-test="imza-kpi"
    >
      <KpiKart
        :baslik="t('imza.kpiTaslak')"
        :deger="ozet?.taslak ?? 0"
        icon="pi pi-file-edit"
        ton="notr"
        :para-birimi="false"
        data-test="kpi-taslak"
      />
      <KpiKart
        :baslik="t('imza.kpiGonderilen')"
        :deger="ozet?.gonderilen ?? 0"
        icon="pi pi-send"
        ton="bilgi"
        :para-birimi="false"
        data-test="kpi-gonderilen"
      />
      <KpiKart
        :baslik="t('imza.kpiTamamlanan')"
        :deger="ozet?.tamamlanan ?? 0"
        icon="pi pi-check-circle"
        ton="basari"
        :para-birimi="false"
        data-test="kpi-tamamlanan"
      />
      <KpiKart
        :baslik="t('imza.kpiIptalRed')"
        :deger="iptalRedSayisi"
        icon="pi pi-ban"
        ton="tehlike"
        :para-birimi="false"
        data-test="kpi-iptal-red"
      />
    </div>

    <!-- Filtreler -->
    <div class="imza-filtreler">
      <div class="filtre-alan filtre-alan--ara">
        <label
          class="filtre-etiket"
          for="imza-arama"
        >{{ t('imza.filtreAra') }}</label>
        <span class="filtre-girdi">
          <i
            class="pi pi-search"
            aria-hidden="true"
          />
          <InputText
            id="imza-arama"
            v-model="filtre.q"
            class="w-full"
            :placeholder="t('imza.filtreAraPlaceholder')"
            data-test="imza-filtre-arama"
          />
        </span>
      </div>
      <div class="filtre-alan">
        <label
          class="filtre-etiket"
          for="imza-filtre-durum"
        >{{ t('imza.filtreDurum') }}</label>
        <Select
          v-model="filtre.durum"
          input-id="imza-filtre-durum"
          :aria-label="t('imza.filtreDurum')"
          :options="durumFiltreSecenekleri"
          option-label="label"
          option-value="value"
          class="w-full"
          data-test="imza-filtre-durum"
          @change="filtreDegisti"
        />
      </div>
      <div class="filtre-alan filtre-alan--temizle">
        <Button
          :label="t('imza.filtreTemizle')"
          icon="pi pi-filter-slash"
          text
          size="small"
          data-test="imza-filtre-temizle"
          @click="filtreTemizle"
        />
      </div>
    </div>

    <!-- Liste -->
    <div
      v-if="listeHata"
      class="imza-hata"
      role="alert"
      data-test="imza-liste-hata"
    >
      <i
        class="pi pi-exclamation-triangle"
        aria-hidden="true"
      />
      <span>{{ listeHata }}</span>
      <Button
        :label="t('common.tekrarDene')"
        icon="pi pi-refresh"
        size="small"
        outlined
        @click="zarflariYukle"
      />
    </div>

    <div
      v-else-if="listeYukleniyor && !zarflar.length"
      class="imza-iskelet"
      aria-hidden="true"
      data-test="imza-liste-iskelet"
    >
      <SkeletonLoader
        v-for="i in 3"
        :key="i"
        :count="1"
        height="96px"
      />
    </div>

    <EmptyState
      v-else-if="!zarflar.length"
      yuzey
      icon="pi pi-signature"
      :message="t('imza.listeBos')"
      :sub-message="t('imza.listeBosAlt')"
      data-test="imza-liste-bos"
    />

    <template v-else>
      <ul
        class="imza-listesi"
        data-test="imza-listesi"
      >
        <li
          v-for="z in zarflar"
          :key="z.id"
          class="imza-kart"
          :data-test="`imza-satir-${z.id}`"
        >
          <div class="imza-kart-ust">
            <div class="imza-kart-baslik">
              <strong class="imza-baslik">{{ z.baslik || '-' }}</strong>
              <span class="imza-belge">
                <i
                  class="pi pi-file"
                  aria-hidden="true"
                />
                {{ z.belgeAd || t('imza.belgeYok') }}
                <template v-if="z.belgeArsivNo">
                  · {{ z.belgeArsivNo }}
                </template>
              </span>
            </div>
            <Tag
              :value="durumEtiketi(z.durum)"
              :severity="durumSeverity(z.durum)"
            />
          </div>
          <div class="imza-kart-meta">
            <span class="imza-meta">
              <i
                class="pi pi-users"
                aria-hidden="true"
              />
              {{ t('imza.ilerleme') }}: {{ ilerlemeMetni(z) }}
            </span>
            <span class="imza-meta">
              <i
                class="pi pi-calendar-clock"
                aria-hidden="true"
              />
              {{ t('imza.sonTarih') }}: {{ z.sonTarih ? formatTarihSaat(z.sonTarih) : '-' }}
            </span>
            <span
              v-if="z.olusturanAd"
              class="imza-meta"
            >
              <i
                class="pi pi-user"
                aria-hidden="true"
              />
              {{ t('imza.olusturan') }}: {{ z.olusturanAd }}
            </span>
          </div>
          <div class="imza-kart-aksiyonlar">
            <Button
              :label="t('imza.detay')"
              icon="pi pi-eye"
              size="small"
              outlined
              :data-test="`imza-detay-${z.id}`"
              @click="detayAc(z.id)"
            />
            <template v-if="z.durum === 'TASLAK'">
              <Button
                :label="t('imza.duzenle')"
                icon="pi pi-pencil"
                size="small"
                outlined
                :data-test="`imza-duzenle-${z.id}`"
                @click="duzenleAc(z)"
              />
              <Button
                :label="t('imza.gonder')"
                icon="pi pi-send"
                size="small"
                :data-test="`imza-gonder-${z.id}`"
                @click="gonderOnayAc(z)"
              />
              <Button
                :label="t('imza.sil')"
                icon="pi pi-trash"
                size="small"
                severity="danger"
                outlined
                :data-test="`imza-sil-${z.id}`"
                @click="silOnayAc(z)"
              />
            </template>
            <Button
              v-if="['TASLAK', 'GONDERILDI'].includes(z.durum)"
              :label="t('imza.iptal')"
              icon="pi pi-ban"
              size="small"
              severity="danger"
              outlined
              :data-test="`imza-iptal-${z.id}`"
              @click="iptalOnayAc(z)"
            />
          </div>
        </li>
      </ul>

      <div
        v-if="toplamSayfa > 1"
        class="imza-sayfalama"
        data-test="imza-sayfalama"
      >
        <Button
          icon="pi pi-chevron-left"
          :aria-label="t('imza.sayfaOnceki')"
          outlined
          size="small"
          :disabled="sayfa <= 0"
          data-test="imza-sayfa-onceki"
          @click="sayfaDegistir(sayfa - 1)"
        />
        <span class="sayfa-bilgi">
          {{ t('imza.sayfaBilgi', { sayfa: sayfa + 1, toplam: toplamSayfa }) }}
        </span>
        <Button
          icon="pi pi-chevron-right"
          :aria-label="t('imza.sayfaSonraki')"
          outlined
          size="small"
          :disabled="sayfa + 1 >= toplamSayfa"
          data-test="imza-sayfa-sonraki"
          @click="sayfaDegistir(sayfa + 1)"
        />
      </div>
    </template>

    <!-- DETAY DIALOG -->
    <AppDialog
      v-model:visible="detayGorunur"
      :header="t('imza.detayBaslik')"
      size="lg"
      data-test="imza-detay-dialog"
    >
      <div
        v-if="detayYukleniyor && !detay"
        class="detay-durum"
        role="status"
        data-test="imza-detay-yukleniyor"
      >
        <i
          class="pi pi-spin pi-spinner"
          aria-hidden="true"
        />
        {{ t('imza.detayYukleniyor') }}
      </div>
      <div
        v-else-if="detayHata && !detay"
        class="imza-hata"
        role="alert"
        data-test="imza-detay-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ detayHata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="detayYenile"
        />
      </div>
      <div
        v-else-if="detay"
        class="imza-detay"
        data-test="imza-detay"
      >
        <div class="detay-ust">
          <div class="detay-ust-metin">
            <h3 class="detay-baslik">
              {{ detay.zarf?.baslik || '-' }}
            </h3>
            <p
              v-if="detay.zarf?.aciklama"
              class="detay-aciklama"
            >
              {{ detay.zarf.aciklama }}
            </p>
          </div>
          <Tag
            :value="durumEtiketi(detay.zarf?.durum)"
            :severity="durumSeverity(detay.zarf?.durum)"
          />
        </div>

        <dl class="detay-grid">
          <div class="detay-alan">
            <dt>{{ t('imza.sonTarih') }}</dt>
            <dd>{{ detay.zarf?.sonTarih ? formatTarihSaat(detay.zarf.sonTarih) : '-' }}</dd>
          </div>
          <div class="detay-alan">
            <dt>{{ t('imza.olusturan') }}</dt>
            <dd>{{ detay.zarf?.olusturanAd || '-' }}</dd>
          </div>
          <div class="detay-alan">
            <dt>{{ t('imza.olusturma') }}</dt>
            <dd>{{ detay.zarf?.olusturmaTarihi ? formatTarihSaat(detay.zarf.olusturmaTarihi) : '-' }}</dd>
          </div>
          <div class="detay-alan">
            <dt>{{ t('imza.tamamlanma') }}</dt>
            <dd>{{ detay.zarf?.tamamlanmaTarihi ? formatTarihSaat(detay.zarf.tamamlanmaTarihi) : '-' }}</dd>
          </div>
        </dl>

        <h4 class="detay-bolum-baslik">
          {{ t('imza.detayBelge') }}
        </h4>
        <div
          v-if="detay.belge"
          class="detay-belge"
          data-test="imza-detay-belge"
        >
          <i
            class="pi pi-file detay-belge-ikon"
            aria-hidden="true"
          />
          <div class="detay-belge-metin">
            <strong>{{ detay.belge.ad || '-' }}</strong>
            <span>
              {{ detay.belge.arsivNo || '-' }}
              <template v-if="detay.belge.boyut != null">
                · {{ formatBoyut(detay.belge.boyut) }}
              </template>
              <template v-if="detay.belge.sha256">
                · {{ t('imza.belgeSha') }}: <code :title="detay.belge.sha256">{{ shaKisalt(detay.belge.sha256) }}</code>
              </template>
            </span>
          </div>
        </div>
        <p
          v-else
          class="detay-bos"
        >
          {{ t('imza.belgeYok') }}
        </p>

        <h4 class="detay-bolum-baslik">
          {{ t('imza.detayKatilimcilar') }}
        </h4>
        <p
          v-if="!(detay.katilimcilar || []).length"
          class="detay-bos"
        >
          {{ t('imza.detayKatilimciYok') }}
        </p>
        <div
          v-else
          class="tablo-alan"
        >
          <table
            class="veri-tablo"
            data-test="imza-katilimcilar"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('imza.sira') }}
                </th>
                <th scope="col">
                  {{ t('imza.ad') }}
                </th>
                <th scope="col">
                  {{ t('imza.eposta') }}
                </th>
                <th scope="col">
                  {{ t('imza.kDurum') }}
                </th>
                <th scope="col">
                  {{ t('imza.gonderim') }}
                </th>
                <th scope="col">
                  {{ t('imza.imzaZamani') }}
                </th>
                <th scope="col">
                  {{ t('imza.imzaHash') }}
                </th>
                <th scope="col">
                  {{ t('common.actions') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="k in detay.katilimcilar"
                :key="k.id"
              >
                <td>{{ k.sira }}</td>
                <td>{{ k.ad || '-' }}</td>
                <td>{{ k.eposta || '-' }}</td>
                <td>
                  <Tag
                    :value="katilimciDurumEtiketi(k.durum)"
                    :severity="katilimciSeverity(k.durum)"
                  />
                </td>
                <td>{{ k.gonderimTarihi ? formatTarihSaat(k.gonderimTarihi) : '-' }}</td>
                <td>{{ k.imzaZamani ? formatTarihSaat(k.imzaZamani) : '-' }}</td>
                <td>
                  <code
                    v-if="k.imzaHash"
                    :title="k.imzaHash"
                  >{{ shaKisalt(k.imzaHash) }}</code>
                  <span v-else>-</span>
                </td>
                <td>
                  <Button
                    v-if="k.imzaLinki && detay.zarf?.durum === 'GONDERILDI'"
                    :label="t('imza.imzaLinkiKopyala')"
                    icon="pi pi-copy"
                    size="small"
                    outlined
                    :data-test="`imza-link-kopyala-${k.id}`"
                    @click="imzaLinkiKopyala(k)"
                  />
                </td>
              </tr>
            </tbody>
          </table>
        </div>

        <h4 class="detay-bolum-baslik">
          {{ t('imza.detayOlaylar') }}
        </h4>
        <p
          v-if="!(detay.olaylar || []).length"
          class="detay-bos"
        >
          {{ t('imza.detayOlayYok') }}
        </p>
        <ul
          v-else
          class="olay-listesi"
          data-test="imza-olaylar"
        >
          <li
            v-for="o in detay.olaylar"
            :key="o.id"
            class="olay-satir"
          >
            <span class="olay-tur">{{ o.tur }}</span>
            <span class="olay-aciklama">{{ o.aciklama }}</span>
            <span
              v-if="o.katilimciAd"
              class="olay-kisi"
            >{{ o.katilimciAd }}</span>
            <span
              v-if="o.kullaniciAd"
              class="olay-kisi"
            >{{ o.kullaniciAd }}</span>
            <span class="olay-tarih">{{ formatTarihSaat(o.olusturmaTarihi) }}</span>
          </li>
        </ul>
      </div>
      <template #footer>
        <Button
          :label="t('imza.kapat')"
          icon="pi pi-times"
          size="small"
          @click="detayGorunur = false"
        />
      </template>
    </AppDialog>

    <!-- YENI / DUZENLE DIALOG -->
    <AppDialog
      v-model:visible="zarfFormGorunur"
      :header="zarfForm.id ? t('imza.duzenleBaslik') : t('imza.yeniBaslik')"
      size="lg"
      data-test="zarf-form-dialog"
    >
      <form
        class="zarf-form"
        novalidate
        data-test="zarf-form"
        @submit.prevent="zarfKaydet(false)"
      >
        <div class="form-alan">
          <label for="zarf-baslik">{{ t('imza.formBaslik') }} *</label>
          <InputText
            id="zarf-baslik"
            v-model="zarfForm.baslik"
            class="w-full"
            :placeholder="t('imza.formBaslikPlaceholder')"
            :invalid="!!zarfFormHata.baslik"
            data-test="zarf-baslik"
          />
          <p
            v-if="zarfFormHata.baslik"
            class="alan-hata"
            role="alert"
            data-test="zarf-baslik-hata"
          >
            {{ zarfFormHata.baslik }}
          </p>
        </div>

        <div class="form-alan">
          <label for="zarf-aciklama">{{ t('imza.formAciklama') }}</label>
          <Textarea
            id="zarf-aciklama"
            v-model="zarfForm.aciklama"
            rows="2"
            auto-resize
            class="w-full"
            :placeholder="t('imza.formAciklamaPlaceholder')"
            data-test="zarf-aciklama"
          />
        </div>

        <div class="form-alan">
          <label for="zarf-belge-arama">{{ t('imza.formBelge') }} *</label>
          <InputText
            id="zarf-belge-arama"
            v-model="belgeArama"
            class="w-full"
            :placeholder="t('imza.formBelgeAra')"
            data-test="zarf-belge-arama"
          />
          <Select
            v-model="zarfForm.belgeId"
            input-id="zarf-belge-sec"
            :aria-label="t('imza.formBelge')"
            :options="belgeSecenekleri"
            option-label="label"
            option-value="value"
            :placeholder="t('imza.formBelgeSec')"
            :loading="belgeAraniyor"
            :disabled="!!zarfForm.id"
            filter
            class="w-full"
            data-test="zarf-belge-sec"
          />
          <p
            v-if="!belgeAraniyor && !belgeSecenekleri.length"
            class="alan-ipucu"
            data-test="zarf-belge-yok"
          >
            {{ t('imza.formBelgeYok') }}
          </p>
          <p
            v-if="zarfFormHata.belge"
            class="alan-hata"
            role="alert"
            data-test="zarf-belge-hata"
          >
            {{ zarfFormHata.belge }}
          </p>
        </div>

        <div class="form-alan">
          <label for="zarf-son-tarih">{{ t('imza.formSonTarih') }}</label>
          <input
            id="zarf-son-tarih"
            v-model="zarfForm.sonTarih"
            type="datetime-local"
            class="tarih-girdi"
            data-test="zarf-son-tarih"
          >
          <small class="alan-ipucu">{{ t('imza.formSonTarihYardim') }}</small>
          <p
            v-if="zarfFormHata.sonTarih"
            class="alan-hata"
            role="alert"
            data-test="zarf-son-tarih-hata"
          >
            {{ zarfFormHata.sonTarih }}
          </p>
        </div>

        <fieldset class="katilimcilar-alani">
          <legend>{{ t('imza.formKatilimcilar') }}</legend>
          <ol
            class="katilimci-liste"
            data-test="zarf-katilimcilar"
          >
            <li
              v-for="(k, i) in zarfForm.katilimcilar"
              :key="i"
              class="katilimci-satir"
            >
              <span
                class="katilimci-sira"
                aria-hidden="true"
              >{{ i + 1 }}</span>
              <InputText
                v-model="k.ad"
                class="katilimci-ad"
                :placeholder="t('imza.formKatilimciAdiPlaceholder')"
                :aria-label="t('imza.formKatilimciAd')"
                :data-test="`zarf-katilimci-ad-${i}`"
              />
              <InputText
                v-model="k.eposta"
                type="email"
                class="katilimci-eposta"
                :placeholder="t('imza.formKatilimciEpostaPlaceholder')"
                :aria-label="t('imza.formKatilimciEposta')"
                :data-test="`zarf-katilimci-eposta-${i}`"
              />
              <InputText
                v-model="k.telefon"
                class="katilimci-telefon"
                :placeholder="t('imza.formKatilimciTelefonPlaceholder')"
                :aria-label="t('imza.formKatilimciTelefon')"
                :data-test="`zarf-katilimci-telefon-${i}`"
              />
              <div class="katilimci-arac">
                <Button
                  type="button"
                  icon="pi pi-arrow-up"
                  size="small"
                  text
                  :aria-label="t('imza.formKatilimciYukari')"
                  :title="t('imza.formKatilimciYukari')"
                  :disabled="i === 0"
                  :data-test="`zarf-katilimci-yukari-${i}`"
                  @click="katilimciTasi(i, -1)"
                />
                <Button
                  type="button"
                  icon="pi pi-arrow-down"
                  size="small"
                  text
                  :aria-label="t('imza.formKatilimciAsagi')"
                  :title="t('imza.formKatilimciAsagi')"
                  :disabled="i === zarfForm.katilimcilar.length - 1"
                  :data-test="`zarf-katilimci-asagi-${i}`"
                  @click="katilimciTasi(i, 1)"
                />
                <Button
                  type="button"
                  icon="pi pi-trash"
                  severity="danger"
                  size="small"
                  text
                  :aria-label="t('imza.formKatilimciKaldir')"
                  :title="t('imza.formKatilimciKaldir')"
                  :data-test="`zarf-katilimci-sil-${i}`"
                  @click="katilimciSil(i)"
                />
              </div>
            </li>
          </ol>
          <Button
            type="button"
            :label="t('imza.formKatilimciEkle')"
            icon="pi pi-plus"
            size="small"
            outlined
            data-test="zarf-katilimci-ekle"
            @click="katilimciEkle"
          />
          <p
            v-if="zarfFormHata.katilimci"
            class="alan-hata"
            role="alert"
            data-test="zarf-katilimci-hata"
          >
            {{ zarfFormHata.katilimci }}
          </p>
        </fieldset>

        <p
          v-if="zarfFormHata.genel"
          class="imza-hata-metin"
          role="alert"
          data-test="zarf-form-hata"
        >
          {{ zarfFormHata.genel }}
        </p>
      </form>
      <template #footer>
        <Button
          :label="t('imza.formVazgec')"
          icon="pi pi-times"
          text
          data-test="zarf-vazgec"
          @click="zarfFormGorunur = false"
        />
        <Button
          :label="t('imza.formKaydet')"
          icon="pi pi-check"
          :loading="zarfKaydediliyor"
          data-test="zarf-kaydet"
          @click="zarfKaydet(false)"
        />
        <Button
          :label="t('imza.formKaydetGonder')"
          icon="pi pi-send"
          :loading="zarfKaydediliyor"
          data-test="zarf-kaydet-gonder"
          @click="zarfKaydet(true)"
        />
      </template>
    </AppDialog>

    <!-- ONAY DIALOG -->
    <AppDialog
      v-model:visible="onay.gorunur"
      :header="onay.baslik"
      size="sm"
      data-test="onay-dialog"
    >
      <p class="onay-mesaj">
        {{ onay.mesaj }}
      </p>
      <template #footer>
        <Button
          :label="t('imza.formVazgec')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="onay-vazgec"
          @click="onay.gorunur = false"
        />
        <Button
          :label="onay.onayLabel"
          :icon="onay.tehlikeli ? 'pi pi-exclamation-triangle' : 'pi pi-check'"
          :severity="onay.tehlikeli ? 'danger' : undefined"
          :loading="onayYukleniyor"
          data-test="onay-onayla"
          @click="onayla"
        />
      </template>
    </AppDialog>
  </div>
</template>

<script setup>
import { computed, onMounted, onUnmounted, reactive, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { useI18n } from 'vue-i18n'
import PageHeader from '../components/PageHeader.vue'
import KpiKart from '../components/KpiKart.vue'
import AppDialog from '../components/AppDialog.vue'
import EmptyState from '../components/EmptyState.vue'
import SkeletonLoader from '../components/SkeletonLoader.vue'
import Button from 'primevue/button'
import Tag from 'primevue/tag'
import InputText from 'primevue/inputtext'
import Textarea from 'primevue/textarea'
import Select from 'primevue/select'
import { arsivAPI, imzaAPI } from '../api/index.js'
import { unwrapList } from '../api/utils/unwrap.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { formatTarihSaat, getLocalDateString } from '../utils/format.js'
import { formatBoyut, shaKisalt } from '../components/arsiv/arsivYardimci.js'

const { t } = useI18n()
const route = useRoute()
const toastBildirim = useToastBildirim()

const DURUMLAR = ['TASLAK', 'GONDERILDI', 'TAMAMLANDI', 'IPTAL', 'REDDEDILDI']
const EPOSTA_RE = /^[^\s@]+@[^\s@]+\.[^\s@]+$/

const hataMetni = (hata, varsayilan) =>
  hata?.response?.data?.message || hata?.response?.data?.error || varsayilan

const durumEtiketi = (durum) => (durum ? t(`imza.durum_${durum}`) : '-')
const durumSeverity = (durum) =>
  ({
    TASLAK: 'secondary',
    GONDERILDI: 'info',
    TAMAMLANDI: 'success',
    IPTAL: 'contrast',
    REDDEDILDI: 'danger'
  })[durum] || 'secondary'

const katilimciDurumEtiketi = (durum) => (durum ? t(`imza.katilimciDurum_${durum}`) : '-')
const katilimciSeverity = (durum) =>
  ({
    BEKLIYOR: 'secondary',
    GONDERILDI: 'info',
    IMZALADI: 'success',
    REDDETTI: 'danger'
  })[durum] || 'secondary'

/* ------------------------- Ozet / KPI ------------------------- */
const ozet = ref(null)
const ozetYukleniyor = ref(false)
const ozetHata = ref('')

const iptalRedSayisi = computed(() => (Number(ozet.value?.iptal) || 0) + (Number(ozet.value?.reddedilen) || 0))

const ozetYukle = async () => {
  ozetYukleniyor.value = true
  ozetHata.value = ''
  try {
    const res = await imzaAPI.ozet()
    ozet.value = res?.data || {}
  } catch (e) {
    ozetHata.value = hataMetni(e, t('imza.ozetHata'))
  } finally {
    ozetYukleniyor.value = false
  }
}

/* ------------------------- Liste ------------------------- */
const filtre = reactive({ q: '', durum: '' })
const sayfa = ref(0)
const toplamSayfa = ref(0)
const zarflar = ref([])
const listeYukleniyor = ref(false)
const listeHata = ref('')
let aramaZamanlayici = null

const durumFiltreSecenekleri = computed(() => [
  { value: '', label: t('imza.tumDurumlar') },
  ...DURUMLAR.map((d) => ({ value: d, label: durumEtiketi(d) }))
])

const ilerlemeMetni = (z) =>
  t('imza.ilerlemeDeger', {
    imzalanan: Number(z?.imzalananSayisi) || 0,
    toplam: Number(z?.katilimciSayisi) || 0
  })

const filtreDegisti = () => {
  sayfa.value = 0
  zarflariYukle()
}

const filtreTemizle = () => {
  filtre.q = ''
  filtre.durum = ''
  sayfa.value = 0
  zarflariYukle()
}

const sayfaDegistir = (yeni) => {
  if (yeni < 0 || (toplamSayfa.value && yeni >= toplamSayfa.value)) return
  sayfa.value = yeni
  zarflariYukle()
}

const zarflariYukle = async () => {
  listeYukleniyor.value = true
  listeHata.value = ''
  try {
    const params = { sayfa: sayfa.value, boyut: 20 }
    if (filtre.q?.trim()) params.q = filtre.q.trim()
    if (filtre.durum) params.durum = filtre.durum
    const res = await imzaAPI.zarflar(params)
    const veri = res?.data || {}
    zarflar.value = Array.isArray(veri.content) ? veri.content : []
    toplamSayfa.value = Number(veri.totalPages) || 0
  } catch (e) {
    listeHata.value = hataMetni(e, t('imza.listeHata'))
    zarflar.value = []
    toplamSayfa.value = 0
  } finally {
    listeYukleniyor.value = false
  }
}

watch(
  () => filtre.q,
  () => {
    if (aramaZamanlayici) clearTimeout(aramaZamanlayici)
    aramaZamanlayici = setTimeout(() => {
      sayfa.value = 0
      zarflariYukle()
    }, 350)
  }
)

const listeleriTazele = async () => {
  await Promise.allSettled([zarflariYukle(), ozetYukle()])
}

/* ------------------------- Detay ------------------------- */
const detayGorunur = ref(false)
const detayYukleniyor = ref(false)
const detayHata = ref('')
const detay = ref(null)
const seciliZarfId = ref(null)

const detayAc = async (id) => {
  seciliZarfId.value = id
  detayGorunur.value = true
  detayYukleniyor.value = true
  detayHata.value = ''
  detay.value = null
  try {
    const res = await imzaAPI.zarf(id)
    detay.value = res?.data || null
  } catch (e) {
    detayHata.value = hataMetni(e, t('imza.detayHata'))
  } finally {
    detayYukleniyor.value = false
  }
}

const detayYenile = () => {
  if (seciliZarfId.value != null) detayAc(seciliZarfId.value)
}

const imzaLinkiTam = (link) => {
  if (!link) return ''
  const metin = String(link)
  if (/^https?:\/\//i.test(metin)) return metin
  const origin = typeof window !== 'undefined' && window.location ? window.location.origin : ''
  return `${origin}${metin.startsWith('/') ? '' : '/'}${metin}`
}

const imzaLinkiKopyala = async (katilimci) => {
  const url = imzaLinkiTam(katilimci?.imzaLinki)
  if (!url) return
  try {
    await navigator.clipboard.writeText(url)
    toastBildirim.basarili(t('imza.linkKopyalandi'))
  } catch {
    toastBildirim.hata(t('imza.linkKopyalanamadi'))
  }
}

/* ------------------------- Onay dialogu ------------------------- */
const onay = reactive({
  gorunur: false,
  baslik: '',
  mesaj: '',
  onayLabel: '',
  tehlikeli: false,
  islem: null
})
const onayYukleniyor = ref(false)

const onayAc = ({ baslik, mesaj, onayLabel, tehlikeli = false, islem }) => {
  onay.baslik = baslik || t('imza.onayBaslik')
  onay.mesaj = mesaj
  onay.onayLabel = onayLabel || t('imza.onayla')
  onay.tehlikeli = tehlikeli
  onay.islem = islem
  onay.gorunur = true
}

const onayla = async () => {
  if (!onay.islem || onayYukleniyor.value) return
  onayYukleniyor.value = true
  try {
    await onay.islem()
    onay.gorunur = false
  } catch (e) {
    const mesaj = e?.response ? hataMetni(e, t('imza.islemHatasi')) : e?.message || t('imza.islemHatasi')
    toastBildirim.hata(mesaj)
    onay.gorunur = false
  } finally {
    onayYukleniyor.value = false
  }
}

const gonderOnayAc = (zarf) => {
  onayAc({
    baslik: t('imza.gonderOnayBaslik'),
    mesaj: t('imza.gonderOnay'),
    onayLabel: t('imza.gonder'),
    islem: async () => {
      try {
        await imzaAPI.gonder(zarf.id)
        toastBildirim.basarili(t('imza.zarfGonderildi'))
        await listeleriTazele()
        if (detayGorunur.value && seciliZarfId.value === zarf.id) detayYenile()
      } catch (e) {
        throw new Error(hataMetni(e, t('imza.zarfGonderilemedi')))
      }
    }
  })
}

const iptalOnayAc = (zarf) => {
  onayAc({
    baslik: t('imza.iptalOnayBaslik'),
    mesaj: t('imza.iptalOnay'),
    onayLabel: t('imza.iptal'),
    tehlikeli: true,
    islem: async () => {
      try {
        await imzaAPI.iptal(zarf.id)
        toastBildirim.basarili(t('imza.zarfIptalEdildi'))
        await listeleriTazele()
        if (detayGorunur.value && seciliZarfId.value === zarf.id) detayYenile()
      } catch (e) {
        throw new Error(hataMetni(e, t('imza.zarfIptalEdilemedi')))
      }
    }
  })
}

const silOnayAc = (zarf) => {
  onayAc({
    baslik: t('imza.silOnayBaslik'),
    mesaj: t('imza.silOnay'),
    onayLabel: t('imza.evetSil'),
    tehlikeli: true,
    islem: async () => {
      try {
        await imzaAPI.zarfSil(zarf.id)
        toastBildirim.basarili(t('imza.zarfSilindi'))
        if (detayGorunur.value && seciliZarfId.value === zarf.id) detayGorunur.value = false
        await listeleriTazele()
      } catch (e) {
        throw new Error(hataMetni(e, t('imza.zarfSilinemedi')))
      }
    }
  })
}

/* ------------------------- Yeni / Duzenle formu ------------------------- */
const zarfFormGorunur = ref(false)
const zarfKaydediliyor = ref(false)
const zarfFormHata = reactive({ baslik: '', belge: '', sonTarih: '', katilimci: '', genel: '' })

const bosKatilimci = () => ({ ad: '', eposta: '', telefon: '' })

const varsayilanSonTarih = () => {
  const tarih = new Date(Date.now() + 7 * 24 * 60 * 60 * 1000)
  const saat = String(tarih.getHours()).padStart(2, '0')
  const dakika = String(tarih.getMinutes()).padStart(2, '0')
  return `${getLocalDateString(tarih)}T${saat}:${dakika}`
}

const bosZarfForm = () => ({
  id: null,
  baslik: '',
  aciklama: '',
  belgeId: null,
  sonTarih: varsayilanSonTarih(),
  katilimcilar: [bosKatilimci()]
})

const zarfForm = reactive(bosZarfForm())
const seciliBelge = ref(null)

const tarihSaatGirdi = (deger) => {
  if (!deger) return ''
  const metin = String(deger)
  if (/^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}/.test(metin)) return metin.slice(0, 16)
  const tarih = new Date(deger)
  if (Number.isNaN(tarih.getTime())) return ''
  const saat = String(tarih.getHours()).padStart(2, '0')
  const dakika = String(tarih.getMinutes()).padStart(2, '0')
  return `${getLocalDateString(tarih)}T${saat}:${dakika}`
}

const sonTarihGonder = (deger) => {
  const metin = String(deger || '').trim()
  if (!metin) return null
  return metin.length === 16 ? `${metin}:00` : metin
}

const belgeEtiketi = (belge) => {
  const ad = belge?.dosyaAdi || belge?.ad || `#${belge?.id}`
  return belge?.arsivNo ? `${ad} · ${belge.arsivNo}` : ad
}

const belgeListesi = ref([])
const belgeArama = ref('')
const belgeAraniyor = ref(false)
let belgeZamanlayici = null

const belgeSecenekleri = computed(() => {
  const harita = new Map()
  for (const belge of belgeListesi.value) {
    if (belge?.id == null) continue
    harita.set(Number(belge.id), { value: belge.id, label: belgeEtiketi(belge) })
  }
  if (seciliBelge.value?.id != null && !harita.has(Number(seciliBelge.value.id))) {
    harita.set(Number(seciliBelge.value.id), {
      value: seciliBelge.value.id,
      label: belgeEtiketi(seciliBelge.value)
    })
  }
  return [...harita.values()]
})

const belgeleriYukle = async (q = belgeArama.value) => {
  belgeAraniyor.value = true
  try {
    const metin = String(q || '').trim()
    const params = { limit: 50 }
    if (metin) params.q = metin
    const res = await arsivAPI.belgeler(params)
    belgeListesi.value = unwrapList(res)
  } catch {
    belgeListesi.value = []
  } finally {
    belgeAraniyor.value = false
  }
}

watch(belgeArama, (deger) => {
  if (!zarfFormGorunur.value) return
  if (belgeZamanlayici) clearTimeout(belgeZamanlayici)
  belgeZamanlayici = setTimeout(() => belgeleriYukle(deger), 350)
})

const formHatalariTemizle = () => {
  zarfFormHata.baslik = ''
  zarfFormHata.belge = ''
  zarfFormHata.sonTarih = ''
  zarfFormHata.katilimci = ''
  zarfFormHata.genel = ''
}

const yeniZarfAc = () => {
  Object.assign(zarfForm, bosZarfForm())
  seciliBelge.value = null
  belgeArama.value = ''
  formHatalariTemizle()
  zarfFormGorunur.value = true
  if (!belgeListesi.value.length && !belgeAraniyor.value) belgeleriYukle('')
}

const duzenleAc = async (zarf) => {
  try {
    const res = await imzaAPI.zarf(zarf.id)
    const veri = res?.data || {}
    const z = veri.zarf || zarf
    const katilimcilar =
      Array.isArray(veri.katilimcilar) && veri.katilimcilar.length
        ? veri.katilimcilar.map((k) => ({ ad: k.ad || '', eposta: k.eposta || '', telefon: k.telefon || '' }))
        : [bosKatilimci()]
    Object.assign(zarfForm, {
      id: z.id,
      baslik: z.baslik || '',
      aciklama: z.aciklama || '',
      belgeId: z.belgeId ?? null,
      sonTarih: tarihSaatGirdi(z.sonTarih) || varsayilanSonTarih(),
      katilimcilar
    })
    seciliBelge.value = z.belgeId != null
      ? {
          id: z.belgeId,
          dosyaAdi: veri.belge?.ad || z.belgeAd || '',
          arsivNo: veri.belge?.arsivNo || z.belgeArsivNo || ''
        }
      : null
    belgeArama.value = ''
    formHatalariTemizle()
    zarfFormGorunur.value = true
    if (!belgeListesi.value.length) belgeleriYukle('')
  } catch (e) {
    toastBildirim.hata(hataMetni(e, t('imza.detayHata')))
  }
}

const katilimciEkle = () => {
  zarfForm.katilimcilar.push(bosKatilimci())
}

const katilimciSil = (index) => {
  if (zarfForm.katilimcilar.length <= 1) {
    zarfForm.katilimcilar.splice(0, 1, bosKatilimci())
    return
  }
  zarfForm.katilimcilar.splice(index, 1)
}

const katilimciTasi = (index, yon) => {
  const hedef = index + yon
  const liste = zarfForm.katilimcilar
  if (hedef < 0 || hedef >= liste.length) return
  const [oge] = liste.splice(index, 1)
  liste.splice(hedef, 0, oge)
}

const zarfKaydet = async (gonder = false) => {
  if (zarfKaydediliyor.value) return
  zarfFormHata.baslik = zarfForm.baslik.trim() ? '' : t('imza.baslikZorunlu')
  zarfFormHata.belge = zarfForm.id || zarfForm.belgeId != null ? '' : t('imza.formBelgeZorunlu')
  const katilimcilar = zarfForm.katilimcilar.map((k) => ({
    ad: String(k.ad || '').trim(),
    eposta: String(k.eposta || '').trim(),
    telefon: String(k.telefon || '').trim() || null
  }))
  if (!katilimcilar.length || katilimcilar.every((k) => !k.ad && !k.eposta)) {
    zarfFormHata.katilimci = t('imza.katilimciZorunlu')
  } else if (katilimcilar.some((k) => !k.ad || !k.eposta)) {
    zarfFormHata.katilimci = t('imza.katilimciAlanZorunlu')
  } else if (katilimcilar.some((k) => !EPOSTA_RE.test(k.eposta))) {
    zarfFormHata.katilimci = t('imza.epostaGecersiz')
  } else {
    zarfFormHata.katilimci = ''
  }
  const sonTarih = sonTarihGonder(zarfForm.sonTarih)
  const gecmisTarih = sonTarih && !zarfForm.id && new Date(sonTarih).getTime() < Date.now()
  zarfFormHata.sonTarih = gecmisTarih ? t('imza.sonTarihGecmis') : ''
  zarfFormHata.genel = ''
  if (zarfFormHata.baslik || zarfFormHata.belge || zarfFormHata.sonTarih || zarfFormHata.katilimci) return

  const govde = {
    baslik: zarfForm.baslik.trim(),
    aciklama: zarfForm.aciklama.trim() || null,
    sonTarih
  }
  if (zarfForm.id) {
    govde.katilimcilar = katilimcilar
  } else {
    govde.belgeId = zarfForm.belgeId
    govde.katilimcilar = katilimcilar
  }

  zarfKaydediliyor.value = true
  try {
    let zarfId = zarfForm.id
    if (zarfId) {
      await imzaAPI.zarfGuncelle(zarfId, govde)
      toastBildirim.basarili(t('imza.zarfGuncellendi'))
    } else {
      const res = await imzaAPI.zarfOlustur(govde)
      const olusan = res?.data?.zarf || res?.data || {}
      zarfId = olusan.id ?? null
      toastBildirim.basarili(t('imza.zarfOlusturuldu'))
    }
    zarfFormGorunur.value = false
    if (gonder && zarfId != null) {
      try {
        await imzaAPI.gonder(zarfId)
        toastBildirim.basarili(t('imza.zarfGonderildi'))
      } catch (e) {
        toastBildirim.hata(hataMetni(e, t('imza.zarfGonderilemedi')))
      }
    }
    await listeleriTazele()
  } catch (e) {
    zarfFormHata.genel = hataMetni(e, t('imza.islemHatasi'))
  } finally {
    zarfKaydediliyor.value = false
  }
}

/* ------------------------- Query: belgeId ile yeni zarf ------------------------- */
const belgeIdCoz = async (ham) => {
  const sayi = Number(Array.isArray(ham) ? ham[0] : ham)
  if (!Number.isFinite(sayi) || sayi <= 0) return null
  await belgeleriYukle('')
  const bulunan = belgeListesi.value.find((b) => Number(b?.id) === sayi)
  if (bulunan) return bulunan
  try {
    const res = await arsivAPI.belge(sayi)
    return res?.data || null
  } catch {
    return null
  }
}

onMounted(async () => {
  ozetYukle()
  zarflariYukle()
  const belgeId = route?.query?.belgeId
  if (belgeId == null || !String(Array.isArray(belgeId) ? belgeId[0] : belgeId).trim()) return
  const belge = await belgeIdCoz(belgeId)
  if (!belge) return
  Object.assign(zarfForm, bosZarfForm())
  zarfForm.belgeId = Number(belge.id)
  seciliBelge.value = belge
  formHatalariTemizle()
  zarfFormGorunur.value = true
})

onUnmounted(() => {
  if (aramaZamanlayici) clearTimeout(aramaZamanlayici)
  if (belgeZamanlayici) clearTimeout(belgeZamanlayici)
})

defineExpose({
  ozet,
  ozetYukle,
  zarflar,
  filtre,
  sayfa,
  toplamSayfa,
  zarflariYukle,
  detayAc,
  detay,
  detayGorunur,
  imzaLinkiTam,
  imzaLinkiKopyala,
  gonderOnayAc,
  iptalOnayAc,
  silOnayAc,
  onay,
  onayla,
  yeniZarfAc,
  duzenleAc,
  zarfForm,
  zarfFormGorunur,
  zarfFormHata,
  belgeListesi,
  belgeSecenekleri,
  belgeArama,
  belgeleriYukle,
  katilimciEkle,
  katilimciSil,
  katilimciTasi,
  zarfKaydet
})
</script>

<style scoped>
.imza-sayfa {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
  min-width: 0;
}
.imza-kpi-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: var(--space-3);
}
.imza-hata {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: var(--space-3);
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--danger-border, var(--border-strong));
  border-radius: var(--radius-md);
  background: var(--danger-soft, var(--bg-muted));
  color: var(--danger-on-soft, var(--danger-text));
  font-size: var(--font-sm);
}
.imza-hata span {
  flex: 1 1 200px;
  min-width: 0;
  overflow-wrap: anywhere;
}
.imza-hata-metin {
  margin: 0;
  font-size: var(--font-sm);
  color: var(--danger-text);
}
.imza-filtreler {
  display: grid;
  grid-template-columns: minmax(220px, 2fr) minmax(160px, 1fr) auto;
  gap: var(--space-3);
  align-items: end;
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
}
.filtre-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
}
.filtre-alan--temizle {
  align-self: end;
}
.filtre-etiket {
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
}
.filtre-girdi {
  position: relative;
  display: flex;
  align-items: center;
}
.filtre-girdi > i {
  position: absolute;
  left: var(--space-3);
  color: var(--text-muted);
  pointer-events: none;
}
.filtre-girdi :deep(input) {
  padding-left: calc(var(--space-6) + var(--space-1));
}
.imza-iskelet {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.imza-listesi {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.imza-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
  min-width: 0;
}
.imza-kart-ust {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.imza-kart-baslik {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
}
.imza-baslik {
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.imza-belge {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  font-size: var(--font-xs);
  color: var(--text-secondary);
  min-width: 0;
  overflow-wrap: anywhere;
}
.imza-belge i {
  color: var(--text-muted);
}
.imza-kart-meta {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-wrap: wrap;
  font-size: var(--font-xs);
  color: var(--text-secondary);
}
.imza-meta {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  min-width: 0;
}
.imza-meta i {
  color: var(--text-muted);
}
.imza-kart-aksiyonlar {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
  padding-top: var(--space-2);
  border-top: 1px solid var(--border);
}
.imza-sayfalama {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: var(--space-3);
}
.sayfa-bilgi {
  font-size: var(--font-sm);
  color: var(--text-secondary);
  font-variant-numeric: tabular-nums;
}
.detay-durum {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-4);
  color: var(--text-secondary);
  font-size: var(--font-sm);
}
.imza-detay {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  min-width: 0;
}
.detay-ust {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.detay-ust-metin {
  min-width: 0;
  flex: 1 1 220px;
}
.detay-baslik {
  margin: 0;
  font-size: var(--font-lg);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.detay-aciklama {
  margin: var(--space-1) 0 0;
  font-size: var(--font-sm);
  color: var(--text-secondary);
  line-height: 1.5;
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}
.detay-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-3);
  margin: 0;
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
}
.detay-alan {
  min-width: 0;
}
.detay-alan dt {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.detay-alan dd {
  margin: var(--space-1) 0 0;
  font-size: var(--font-sm);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.detay-bolum-baslik {
  margin: var(--space-2) 0 0;
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
}
.detay-belge {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
  min-width: 0;
}
.detay-belge-ikon {
  font-size: var(--font-xl);
  color: var(--accent-text);
}
.detay-belge-metin {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
  font-size: var(--font-xs);
  color: var(--text-secondary);
}
.detay-belge-metin strong {
  font-size: var(--font-sm);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.detay-belge-metin code,
.veri-tablo code {
  font-family: var(--font-mono, monospace);
  font-size: var(--font-xs);
}
.detay-bos {
  margin: 0;
  padding: var(--space-3);
  font-size: var(--font-sm);
  color: var(--text-muted);
}
.tablo-alan {
  overflow-x: auto;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
}
.veri-tablo {
  width: 100%;
  border-collapse: collapse;
  font-size: var(--font-sm);
}
.veri-tablo th,
.veri-tablo td {
  padding: var(--space-2);
  border-bottom: 1px solid var(--border);
  text-align: left;
  vertical-align: middle;
  white-space: nowrap;
}
.veri-tablo tbody tr:last-child td {
  border-bottom: none;
}
.veri-tablo thead th {
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  color: var(--text-muted);
}
.olay-listesi {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.olay-satir {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-wrap: wrap;
  padding: var(--space-2) var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
  font-size: var(--font-xs);
}
.olay-tur {
  font-weight: var(--weight-bold);
  color: var(--accent-text);
}
.olay-aciklama {
  flex: 1 1 200px;
  min-width: 0;
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.olay-kisi {
  color: var(--text-secondary);
}
.olay-tarih {
  color: var(--text-muted);
  font-variant-numeric: tabular-nums;
}
.zarf-form {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}
.form-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
}
.form-alan > label {
  font-size: var(--font-sm);
  font-weight: var(--weight-medium);
  color: var(--text-secondary);
}
.w-full {
  width: 100%;
}
.alan-ipucu {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.alan-hata {
  margin: 0;
  font-size: var(--font-xs);
  color: var(--danger-text);
}
.tarih-girdi {
  width: 100%;
  min-height: 38px;
  padding: 0 var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-primary);
  color: var(--text-primary);
  font-size: var(--font-md);
}
.tarih-girdi:focus-visible {
  outline: none;
  border-color: var(--accent);
  box-shadow: var(--focus-ring);
}
.katilimcilar-alani {
  margin: 0;
  padding: var(--space-3) var(--space-4) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  min-width: 0;
}
.katilimcilar-alani legend {
  padding: 0 var(--space-2);
  font-size: var(--font-sm);
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
}
.katilimci-liste {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.katilimci-satir {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
  min-width: 0;
}
.katilimci-sira {
  width: var(--space-6);
  text-align: center;
  font-size: var(--font-xs);
  font-weight: var(--weight-bold);
  color: var(--text-muted);
  font-variant-numeric: tabular-nums;
  flex-shrink: 0;
}
.katilimci-ad {
  flex: 1 1 140px;
  min-width: 0;
}
.katilimci-eposta {
  flex: 1 1 180px;
  min-width: 0;
}
.katilimci-telefon {
  flex: 1 1 130px;
  min-width: 0;
}
.katilimci-arac {
  display: flex;
  align-items: center;
  gap: var(--space-1);
  flex-shrink: 0;
}
.onay-mesaj {
  margin: 0;
  font-size: var(--font-sm);
  line-height: 1.5;
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
@media (max-width: 1024px) {
  .imza-kpi-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
@media (max-width: 768px) {
  .imza-filtreler {
    grid-template-columns: 1fr;
  }
  .imza-filtreler .filtre-alan--temizle {
    justify-self: start;
  }
}
@media (max-width: 560px) {
  .imza-kpi-grid,
  .detay-grid {
    grid-template-columns: 1fr;
  }
  .imza-kart-aksiyonlar :deep(.p-button) {
    min-height: var(--dokunma-hedef);
  }
  .katilimci-satir :deep(.p-button) {
    min-height: var(--dokunma-hedef);
  }
}
</style>
