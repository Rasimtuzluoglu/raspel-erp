<template>
  <div class="sv-sayfa">
    <PageHeader
      :title="t('servis.title')"
      :description="t('servis.subtitle')"
      icon="pi pi-hammer"
    >
      <template #actions>
        <Button
          v-if="yazabilir"
          :label="t('servis.yeniIsEmri')"
          icon="pi pi-plus"
          data-test="servis-yeni"
          @click="yeniAc"
        />
      </template>
    </PageHeader>

    <!-- Ozet / KPI seridi -->
    <div
      v-if="ozetHata"
      class="sv-hata"
      role="alert"
      data-test="servis-ozet-hata"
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
      class="sv-kpi-grid"
      aria-hidden="true"
      data-test="servis-kpi-iskelet"
    >
      <div
        v-for="i in 6"
        :key="i"
      >
        <SkeletonLoader height="86px" />
      </div>
    </div>
    <div
      v-else
      class="sv-kpi-grid"
      data-test="servis-kpi"
    >
      <KpiKart
        :baslik="t('servis.kpiAcik')"
        :deger="ozet?.acik ?? 0"
        icon="pi pi-inbox"
        ton="bilgi"
        :para-birimi="false"
        data-test="kpi-acik"
      />
      <KpiKart
        :baslik="t('servis.kpiPlanlanan')"
        :deger="ozet?.planlanan ?? 0"
        icon="pi pi-calendar"
        ton="vurgu"
        :para-birimi="false"
        data-test="kpi-planlanan"
      />
      <KpiKart
        :baslik="t('servis.kpiYolda')"
        :deger="ozet?.yolda ?? 0"
        icon="pi pi-truck"
        ton="uyari"
        :para-birimi="false"
        data-test="kpi-yolda"
      />
      <KpiKart
        :baslik="t('servis.kpiSahada')"
        :deger="ozet?.sahada ?? 0"
        icon="pi pi-map-marker"
        ton="bilgi"
        :para-birimi="false"
        data-test="kpi-sahada"
      />
      <KpiKart
        :baslik="t('servis.kpiGecikmis')"
        :deger="ozet?.gecikmis ?? 0"
        icon="pi pi-exclamation-triangle"
        ton="tehlike"
        :para-birimi="false"
        data-test="kpi-gecikmis"
      />
      <KpiKart
        :baslik="t('servis.kpiBugun')"
        :deger="ozet?.bugun ?? 0"
        icon="pi pi-clock"
        ton="basari"
        :para-birimi="false"
        data-test="kpi-bugun"
      />
    </div>

    <!-- Filtreler -->
    <div class="sv-filtreler">
      <div class="filtre-alan">
        <label
          class="filtre-etiket"
          for="servis-arama"
        >{{ t('servis.filtreAra') }}</label>
        <span class="filtre-girdi">
          <i
            class="pi pi-search"
            aria-hidden="true"
          />
          <InputText
            id="servis-arama"
            v-model="filtre.q"
            class="w-full"
            :placeholder="t('servis.filtreAraPlaceholder')"
            data-test="servis-filtre-arama"
          />
        </span>
      </div>
      <div class="filtre-alan">
        <label
          class="filtre-etiket"
          for="servis-filtre-durum"
        >{{ t('servis.filtreDurum') }}</label>
        <Select
          v-model="filtre.durum"
          input-id="servis-filtre-durum"
          :aria-label="t('servis.filtreDurum')"
          :options="durumFiltreSecenekleri"
          option-label="label"
          option-value="value"
          class="w-full"
          data-test="servis-filtre-durum"
          @change="filtreDegisti"
        />
      </div>
      <div class="filtre-alan">
        <label
          class="filtre-etiket"
          for="servis-filtre-oncelik"
        >{{ t('servis.filtreOncelik') }}</label>
        <Select
          v-model="filtre.oncelik"
          input-id="servis-filtre-oncelik"
          :aria-label="t('servis.filtreOncelik')"
          :options="oncelikFiltreSecenekleri"
          option-label="label"
          option-value="value"
          class="w-full"
          data-test="servis-filtre-oncelik"
          @change="filtreDegisti"
        />
      </div>
      <div class="filtre-alan">
        <label
          class="filtre-etiket"
          for="servis-filtre-atanan"
        >{{ t('servis.filtreAtanan') }}</label>
        <Select
          v-model="filtre.atananId"
          input-id="servis-filtre-atanan"
          :aria-label="t('servis.filtreAtanan')"
          :options="atananFiltreSecenekleri"
          option-label="label"
          option-value="value"
          class="w-full"
          data-test="servis-filtre-atanan"
          @change="filtreDegisti"
        />
      </div>
      <div class="filtre-alan filtre-alan--temizle">
        <Button
          :label="t('servis.filtreTemizle')"
          icon="pi pi-filter-slash"
          text
          size="small"
          data-test="servis-filtre-temizle"
          @click="filtreTemizle"
        />
      </div>
    </div>

    <!-- Liste -->
    <div
      v-if="listeHata"
      class="sv-hata"
      role="alert"
      data-test="servis-liste-hata"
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
        @click="isEmirleriYukle"
      />
    </div>

    <div
      v-else-if="listeYukleniyor && !isEmirleri.length"
      class="sv-iskelet"
      aria-hidden="true"
      data-test="servis-liste-iskelet"
    >
      <SkeletonLoader
        v-for="i in 3"
        :key="i"
        :count="1"
        height="96px"
      />
    </div>

    <EmptyState
      v-else-if="!isEmirleri.length"
      yuzey
      icon="pi pi-hammer"
      :message="t('servis.listeBos')"
      :sub-message="t('servis.listeBosAlt')"
      data-test="servis-liste-bos"
    />

    <template v-else>
      <ul
        class="sv-liste"
        data-test="servis-listesi"
      >
        <li
          v-for="isEmri in isEmirleri"
          :key="isEmri.id"
          class="sv-kart"
          :data-test="`servis-satir-${isEmri.id}`"
        >
          <div class="sv-kart-ust">
            <div class="sv-kart-baslik">
              <span class="sv-no">{{ isEmri.isEmriNo }}</span>
              <strong class="sv-ad">{{ isEmri.baslik }}</strong>
              <div class="sv-etiketler">
                <Tag
                  :value="durumEtiketi(isEmri.durum)"
                  :severity="durumSeverity(isEmri.durum)"
                />
                <Tag
                  :value="oncelikEtiketi(isEmri.oncelik)"
                  :severity="oncelikSeverity(isEmri.oncelik)"
                />
                <Tag
                  v-if="slaGecti(isEmri)"
                  :value="t('servis.gecikmis')"
                  severity="danger"
                />
              </div>
            </div>
            <span
              v-if="isEmri.ucret != null"
              class="sv-ucret"
            >{{ formatPara(isEmri.ucret, 'TRY') }}</span>
          </div>

          <div class="sv-kart-meta">
            <span class="sv-meta">
              <i
                class="pi pi-user"
                aria-hidden="true"
              />
              {{ isEmri.musteriAd || '-' }}
            </span>
            <span class="sv-meta">
              <i
                class="pi pi-box"
                aria-hidden="true"
              />
              {{ isEmri.cihazAdi || '-' }}
            </span>
            <span class="sv-meta">
              <i
                class="pi pi-id-card"
                aria-hidden="true"
              />
              {{ isEmri.atananAd || t('servis.tumKullanicilarSec') }}
            </span>
            <span
              v-if="isEmri.randevuBaslangic"
              class="sv-meta"
            >
              <i
                class="pi pi-calendar"
                aria-hidden="true"
              />
              {{ formatTarihSaat(isEmri.randevuBaslangic) }}
            </span>
            <span
              v-if="isEmri.slaHedef"
              class="sv-meta"
              :class="{ 'sv-meta--gecikmis': slaGecti(isEmri) }"
            >
              <i
                class="pi pi-clock"
                aria-hidden="true"
              />
              {{ t('servis.slaHedef') }}: {{ formatTarihSaat(isEmri.slaHedef) }}
            </span>
          </div>

          <div class="sv-kart-aksiyonlar">
            <Button
              :label="t('servis.detay')"
              icon="pi pi-eye"
              size="small"
              outlined
              :data-test="`servis-detay-${isEmri.id}`"
              @click="detayAc(isEmri.id)"
            />
            <Button
              v-if="yazabilir && duzenlenebilir(isEmri.durum)"
              :label="t('servis.duzenle')"
              icon="pi pi-pencil"
              size="small"
              outlined
              :data-test="`servis-duzenle-${isEmri.id}`"
              @click="duzenleAc(isEmri)"
            />
          </div>
        </li>
      </ul>

      <div
        v-if="toplamSayfa > 1"
        class="sv-sayfalama"
        data-test="servis-sayfalama"
      >
        <Button
          icon="pi pi-chevron-left"
          :aria-label="t('servis.sayfaOnceki')"
          outlined
          size="small"
          :disabled="sayfa <= 0"
          data-test="servis-sayfa-onceki"
          @click="sayfaDegistir(sayfa - 1)"
        />
        <span class="sayfa-bilgi">
          {{ t('servis.sayfaBilgi', { sayfa: sayfa + 1, toplam: toplamSayfa }) }}
        </span>
        <Button
          icon="pi pi-chevron-right"
          :aria-label="t('servis.sayfaSonraki')"
          outlined
          size="small"
          :disabled="sayfa + 1 >= toplamSayfa"
          data-test="servis-sayfa-sonraki"
          @click="sayfaDegistir(sayfa + 1)"
        />
      </div>
    </template>

    <!-- ================= DETAY DIALOG ================= -->
    <AppDialog
      v-model:visible="detayGorunur"
      :header="t('servis.detayBaslik')"
      size="xl"
      data-test="servis-detay-dialog"
    >
      <div
        v-if="detayYukleniyor"
        class="detay-durum"
        role="status"
        aria-live="polite"
      >
        <i
          class="pi pi-spin pi-spinner"
          aria-hidden="true"
        />
        <span>{{ t('servis.detayYukleniyor') }}</span>
      </div>
      <div
        v-else-if="detayHata"
        class="sv-hata"
        role="alert"
        data-test="servis-detay-hata"
      >
        <span>{{ detayHata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="detayYenile"
        />
      </div>
      <template v-else-if="detay?.isEmri">
        <div class="detay-ust">
          <div class="sv-etiketler">
            <span class="sv-no">{{ detay.isEmri.isEmriNo }}</span>
            <Tag
              :value="durumEtiketi(detay.isEmri.durum)"
              :severity="durumSeverity(detay.isEmri.durum)"
            />
            <Tag
              :value="oncelikEtiketi(detay.isEmri.oncelik)"
              :severity="oncelikSeverity(detay.isEmri.oncelik)"
            />
            <Tag
              v-if="slaGecti(detay.isEmri)"
              :value="t('servis.gecikmis')"
              severity="danger"
            />
          </div>
          <div
            v-if="yazabilir"
            class="sv-durum-aksiyonlar"
          >
            <Button
              v-for="gecis in gecerliGecisler(detay.isEmri.durum)"
              :key="gecis.durum"
              :label="t(gecis.labelKey)"
              :icon="gecis.icon"
              size="small"
              :severity="gecis.tehlikeli ? 'danger' : undefined"
              :outlined="gecis.tehlikeli"
              :data-test="`servis-durum-${gecis.durum}`"
              @click="durumAksiyon(detay.isEmri, gecis)"
            />
            <Button
              v-if="duzenlenebilir(detay.isEmri.durum)"
              :label="t('servis.duzenle')"
              icon="pi pi-pencil"
              size="small"
              outlined
              data-test="servis-detay-duzenle"
              @click="duzenleAc(detay.isEmri)"
            />
          </div>
        </div>

        <h3 class="detay-bolum-baslik">
          {{ detay.isEmri.baslik }}
        </h3>

        <dl class="detay-grid">
          <div class="detay-alan">
            <dt>{{ t('servis.musteri') }}</dt>
            <dd>{{ detay.isEmri.musteriAd || '-' }}</dd>
          </div>
          <div class="detay-alan">
            <dt>{{ t('servis.telefon') }}</dt>
            <dd>{{ detay.isEmri.iletisimTelefon || '-' }}</dd>
          </div>
          <div class="detay-alan">
            <dt>{{ t('servis.cihaz') }}</dt>
            <dd>{{ detay.isEmri.cihazAdi || '-' }}</dd>
          </div>
          <div class="detay-alan">
            <dt>{{ t('servis.cihazSeriNo') }}</dt>
            <dd>{{ detay.isEmri.cihazSeriNo || '-' }}</dd>
          </div>
          <div class="detay-alan">
            <dt>{{ t('servis.atanan') }}</dt>
            <dd>{{ detay.isEmri.atananAd || t('servis.tumKullanicilarSec') }}</dd>
          </div>
          <div class="detay-alan">
            <dt>{{ t('servis.ucret') }}</dt>
            <dd>{{ formatPara(detay.isEmri.ucret, 'TRY') }}</dd>
          </div>
          <div class="detay-alan">
            <dt>{{ t('servis.randevuBaslangic') }}</dt>
            <dd>{{ formatTarihSaat(detay.isEmri.randevuBaslangic) }}</dd>
          </div>
          <div class="detay-alan">
            <dt>{{ t('servis.randevuBitis') }}</dt>
            <dd>{{ formatTarihSaat(detay.isEmri.randevuBitis) }}</dd>
          </div>
          <div class="detay-alan">
            <dt>{{ t('servis.slaHedef') }}</dt>
            <dd>{{ formatTarihSaat(detay.isEmri.slaHedef) }}</dd>
          </div>
          <div class="detay-alan">
            <dt>{{ t('servis.slaDakika') }}</dt>
            <dd>{{ detay.isEmri.slaDakika ?? '-' }}</dd>
          </div>
          <div class="detay-alan">
            <dt>{{ t('servis.garantiBitis') }}</dt>
            <dd>{{ formatTarih(detay.isEmri.garantiBitis) }}</dd>
          </div>
          <div class="detay-alan">
            <dt>{{ t('servis.olusturan') }}</dt>
            <dd>{{ detay.isEmri.olusturanAd || '-' }}</dd>
          </div>
          <div
            v-if="detay.isEmri.adres"
            class="detay-alan detay-alan--genis"
          >
            <dt>{{ t('servis.adres') }}</dt>
            <dd>{{ detay.isEmri.adres }}</dd>
          </div>
          <div
            v-if="detay.isEmri.aciklama"
            class="detay-alan detay-alan--genis"
          >
            <dt>{{ t('servis.aciklama') }}</dt>
            <dd class="detay-icerik">
              {{ detay.isEmri.aciklama }}
            </dd>
          </div>
          <div
            v-if="detay.isEmri.notlar"
            class="detay-alan detay-alan--genis"
          >
            <dt>{{ t('servis.notlar') }}</dt>
            <dd class="detay-icerik">
              {{ detay.isEmri.notlar }}
            </dd>
          </div>
        </dl>

        <!-- Kalemler -->
        <h3 class="detay-bolum-baslik">
          {{ t('servis.kalemler') }}
        </h3>
        <div class="sv-tablo-alan">
          <table
            class="sv-tablo"
            data-test="servis-kalemler"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('servis.kalemTuru') }}
                </th>
                <th scope="col">
                  {{ t('servis.kalemAciklama') }}
                </th>
                <th scope="col">
                  {{ t('servis.kalemAdet') }}
                </th>
                <th scope="col">
                  {{ t('servis.kalemBirimFiyat') }}
                </th>
                <th scope="col">
                  {{ t('servis.kalemKdv') }}
                </th>
                <th scope="col">
                  {{ t('servis.kalemToplam') }}
                </th>
                <th
                  v-if="yazabilir"
                  scope="col"
                >
                  {{ t('common.actions') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="kalem in detayKalemler"
                :key="kalem.id"
              >
                <td>{{ kalemTurEtiketi(kalem.tur) }}</td>
                <td>{{ kalem.aciklama || '-' }}</td>
                <td>{{ formatSayi(kalem.adet) }}</td>
                <td>{{ formatPara(kalem.birimFiyat, 'TRY') }}</td>
                <td>{{ `%${kalem.kdvOrani ?? 0}` }}</td>
                <td>{{ formatPara(kalemToplamHesapla(kalem), 'TRY') }}</td>
                <td v-if="yazabilir">
                  <Button
                    icon="pi pi-trash"
                    :aria-label="t('servis.kalemSil')"
                    size="small"
                    text
                    severity="danger"
                    :data-test="`servis-kalem-sil-${kalem.id}`"
                    @click="kalemSilOnayAc(kalem)"
                  />
                </td>
              </tr>
              <tr v-if="!detayKalemler.length">
                <td :colspan="yazabilir ? 7 : 6">
                  {{ t('servis.kalemYok') }}
                </td>
              </tr>
            </tbody>
            <tfoot>
              <tr>
                <td colspan="5">
                  <strong>{{ t('servis.genelToplam') }}</strong>
                </td>
                <td :colspan="yazabilir ? 2 : 1">
                  <strong data-test="servis-genel-toplam">{{ formatPara(detayToplam, 'TRY') }}</strong>
                </td>
              </tr>
            </tfoot>
          </table>
        </div>

        <form
          v-if="yazabilir"
          class="sv-kalem-form"
          novalidate
          data-test="servis-kalem-form"
          @submit.prevent="kalemEkle"
        >
          <div class="sv-kalem-alan">
            <label
              class="filtre-etiket"
              for="servis-kalem-tur"
            >{{ t('servis.kalemTuru') }}</label>
            <Select
              v-model="kalemForm.tur"
              input-id="servis-kalem-tur"
              :aria-label="t('servis.kalemTuru')"
              :options="kalemTurSecenekleri"
              option-label="label"
              option-value="value"
              class="w-full"
              data-test="servis-kalem-tur"
            />
          </div>
          <div class="sv-kalem-alan sv-kalem-alan--genis">
            <label
              class="filtre-etiket"
              for="servis-kalem-aciklama"
            >{{ t('servis.kalemAciklama') }}</label>
            <InputText
              id="servis-kalem-aciklama"
              v-model="kalemForm.aciklama"
              class="w-full"
              :aria-label="t('servis.kalemAciklama')"
              data-test="servis-kalem-aciklama"
            />
          </div>
          <div class="sv-kalem-alan">
            <label
              class="filtre-etiket"
              for="servis-kalem-adet"
            >{{ t('servis.kalemAdet') }}</label>
            <InputNumber
              v-model="kalemForm.adet"
              input-id="servis-kalem-adet"
              :aria-label="t('servis.kalemAdet')"
              :min="0"
              :min-fraction-digits="0"
              :max-fraction-digits="2"
              class="w-full"
              data-test="servis-kalem-adet"
            />
          </div>
          <div class="sv-kalem-alan">
            <label
              class="filtre-etiket"
              for="servis-kalem-fiyat"
            >{{ t('servis.kalemBirimFiyat') }}</label>
            <InputNumber
              v-model="kalemForm.birimFiyat"
              input-id="servis-kalem-fiyat"
              :aria-label="t('servis.kalemBirimFiyat')"
              :min="0"
              :min-fraction-digits="0"
              :max-fraction-digits="2"
              class="w-full"
              data-test="servis-kalem-fiyat"
            />
          </div>
          <div class="sv-kalem-alan">
            <label
              class="filtre-etiket"
              for="servis-kalem-kdv"
            >{{ t('servis.kalemKdv') }}</label>
            <Select
              v-model="kalemForm.kdvOrani"
              input-id="servis-kalem-kdv"
              :aria-label="t('servis.kalemKdv')"
              :options="kdvSecenekleri"
              option-label="label"
              option-value="value"
              class="w-full"
              data-test="servis-kalem-kdv"
            />
          </div>
          <div class="sv-kalem-alan sv-kalem-alan--buton">
            <Button
              type="submit"
              :label="t('servis.kalemEkle')"
              icon="pi pi-plus"
              size="small"
              :loading="kalemKaydediliyor"
              data-test="servis-kalem-ekle"
            />
          </div>
          <p
            v-if="kalemHata"
            class="alan-hata sv-kalem-hata"
            role="alert"
            data-test="servis-kalem-hata"
          >
            {{ kalemHata }}
          </p>
        </form>

        <!-- Olay gecmisi -->
        <h3 class="detay-bolum-baslik">
          {{ t('servis.olaylar') }}
        </h3>
        <ul
          class="sv-olaylar"
          data-test="servis-olaylar"
        >
          <li
            v-for="olay in detayOlaylar"
            :key="olay.id"
            class="sv-olay"
          >
            <strong>{{ olay.tur || '-' }}</strong>
            <span class="sv-olay-aciklama">{{ olay.aciklama || '-' }}</span>
            <span class="sv-olay-meta">
              {{ olay.kullaniciAd || '-' }} · {{ formatTarihSaat(olay.olusturmaTarihi) }}
            </span>
          </li>
          <li
            v-if="!detayOlaylar.length"
            class="sv-olay sv-olay--bos"
          >
            {{ t('servis.olayYok') }}
          </li>
        </ul>
      </template>
      <template #footer>
        <Button
          :label="t('servis.kapat')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="servis-detay-kapat"
          @click="detayGorunur = false"
        />
      </template>
    </AppDialog>

    <!-- ================= YENI / DUZENLE DIALOG ================= -->
    <AppDialog
      v-model:visible="formGorunur"
      :header="form.id ? t('servis.duzenleIsEmri') : t('servis.yeniIsEmri')"
      size="lg"
      data-test="servis-form-dialog"
    >
      <form
        class="form-grid"
        novalidate
        data-test="servis-form"
        @submit.prevent="kaydet"
      >
        <FormField
          :label="t('servis.baslik')"
          :required="true"
          :error="formHata.baslik"
        >
          <template #default="{ id, hataId, hatali }">
            <InputText
              :id="id"
              v-model="form.baslik"
              class="w-full"
              :invalid="hatali"
              :aria-describedby="hatali ? hataId : undefined"
              data-test="servis-baslik"
            />
          </template>
        </FormField>

        <FormField :label="t('servis.aciklama')">
          <template #default="{ id }">
            <Textarea
              :id="id"
              v-model="form.aciklama"
              rows="3"
              class="w-full"
              data-test="servis-aciklama"
            />
          </template>
        </FormField>

        <div class="form-iki-kolon">
          <FormField :label="t('servis.oncelik')">
            <template #default="{ id, etiketId }">
              <Select
                v-model="form.oncelik"
                :input-id="id"
                :options="oncelikSecenekleri"
                option-label="label"
                option-value="value"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="servis-oncelik"
              />
            </template>
          </FormField>
          <FormField
            :label="t('servis.musteriAd')"
            :required="true"
            :error="formHata.musteriAd"
          >
            <template #default="{ id, hataId, hatali }">
              <InputText
                :id="id"
                v-model="form.musteriAd"
                class="w-full"
                :invalid="hatali"
                :aria-describedby="hatali ? hataId : undefined"
                data-test="servis-musteri"
              />
            </template>
          </FormField>
        </div>

        <div class="form-iki-kolon">
          <FormField :label="t('servis.telefon')">
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="form.iletisimTelefon"
                class="w-full"
                data-test="servis-telefon"
              />
            </template>
          </FormField>
          <FormField :label="t('servis.adres')">
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="form.adres"
                class="w-full"
                data-test="servis-adres"
              />
            </template>
          </FormField>
        </div>

        <div class="form-iki-kolon">
          <FormField :label="t('servis.cihazAdi')">
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="form.cihazAdi"
                class="w-full"
                data-test="servis-cihaz"
              />
            </template>
          </FormField>
          <FormField :label="t('servis.cihazSeriNo')">
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="form.cihazSeriNo"
                class="w-full"
                data-test="servis-seri"
              />
            </template>
          </FormField>
        </div>

        <div class="form-iki-kolon">
          <FormField :label="t('servis.garantiBitis')">
            <template #default="{ id }">
              <DatePicker
                v-model="form.garantiBitis"
                :input-id="id"
                date-format="dd.mm.yy"
                :aria-label="t('servis.garantiBitis')"
                class="w-full"
                data-test="servis-garanti"
              />
            </template>
          </FormField>
          <FormField :label="t('servis.atanan')">
            <template #default="{ id, etiketId }">
              <Select
                v-model="form.atananKullaniciId"
                :input-id="id"
                :options="kullanicilar"
                option-label="ad"
                option-value="id"
                :placeholder="t('servis.atananSec')"
                show-clear
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="servis-atanan"
              />
            </template>
          </FormField>
        </div>

        <div class="form-iki-kolon">
          <FormField
            :label="t('servis.randevuBaslangic')"
            :error="formHata.randevu"
          >
            <template #default="{ id }">
              <DatePicker
                v-model="form.randevuBaslangic"
                :input-id="id"
                date-format="dd.mm.yy"
                show-time
                hour-format="24"
                :aria-label="t('servis.randevuBaslangic')"
                class="w-full"
                data-test="servis-randevu-baslangic"
              />
            </template>
          </FormField>
          <FormField :label="t('servis.randevuBitis')">
            <template #default="{ id }">
              <DatePicker
                v-model="form.randevuBitis"
                :input-id="id"
                date-format="dd.mm.yy"
                show-time
                hour-format="24"
                :aria-label="t('servis.randevuBitis')"
                class="w-full"
                data-test="servis-randevu-bitis"
              />
            </template>
          </FormField>
        </div>

        <div class="form-iki-kolon">
          <FormField :label="t('servis.slaDakika')">
            <template #default="{ id }">
              <InputNumber
                v-model="form.slaDakika"
                :input-id="id"
                :aria-label="t('servis.slaDakika')"
                :min="0"
                :min-fraction-digits="0"
                class="w-full"
                data-test="servis-sla"
              />
            </template>
          </FormField>
        </div>

        <FormField :label="t('servis.notlar')">
          <template #default="{ id }">
            <Textarea
              :id="id"
              v-model="form.notlar"
              rows="3"
              class="w-full"
              data-test="servis-notlar"
            />
          </template>
        </FormField>

        <p
          v-if="formHata.genel"
          class="alan-hata"
          role="alert"
          data-test="servis-form-hata"
        >
          {{ formHata.genel }}
        </p>
      </form>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="servis-form-vazgec"
          @click="formGorunur = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="kaydediliyor"
          data-test="servis-kaydet"
          @click="kaydet"
        />
      </template>
    </AppDialog>

    <!-- ================= ONAY DIALOG ================= -->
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
          :label="t('common.cancel')"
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
import { ref, reactive, computed, onMounted, onUnmounted, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import PageHeader from '../components/PageHeader.vue'
import KpiKart from '../components/KpiKart.vue'
import AppDialog from '../components/AppDialog.vue'
import EmptyState from '../components/EmptyState.vue'
import SkeletonLoader from '../components/SkeletonLoader.vue'
import FormField from '../components/FormField.vue'
import Button from 'primevue/button'
import Tag from 'primevue/tag'
import InputText from 'primevue/inputtext'
import Textarea from 'primevue/textarea'
import Select from 'primevue/select'
import InputNumber from 'primevue/inputnumber'
import DatePicker from 'primevue/datepicker'
import { servisAPI } from '../api/index.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { useAuthStore } from '../stores/authStore.js'
import { formatPara, formatSayi, formatTarih, formatTarihSaat, getLocalDateString } from '../utils/format.js'

const { t } = useI18n()
const toastBildirim = useToastBildirim()
const authStore = useAuthStore()

const yazabilir = computed(() => {
  try {
    return Boolean(authStore.isAdmin || authStore.hasPermission?.('SERVIS_WRITE'))
  } catch {
    return false
  }
})

const DURUMLAR = ['YENI', 'PLANLANDI', 'YOLDA', 'SAHADA', 'TAMAMLANDI', 'IPTAL']
const ONCELIKLER = ['DUSUK', 'NORMAL', 'YUKSEK', 'ACIL']
const KALEM_TURLERI = ['HIZMET', 'PARCA']
const KDV_ORANLARI = [0, 1, 10, 20]

const hataMetni = (hata, varsayilan) =>
  hata?.response?.data?.message || hata?.response?.data?.error || varsayilan

/* ------------------------- Etiket yardimcilari ------------------------- */
const durumEtiketi = (durum) =>
  ({
    YENI: t('servis.durumYENI'),
    PLANLANDI: t('servis.durumPLANLANDI'),
    YOLDA: t('servis.durumYOLDA'),
    SAHADA: t('servis.durumSAHADA'),
    TAMAMLANDI: t('servis.durumTAMAMLANDI'),
    IPTAL: t('servis.durumIPTAL')
  })[durum] || durum || '-'

const durumSeverity = (durum) =>
  ({
    YENI: 'info',
    PLANLANDI: 'secondary',
    YOLDA: 'warn',
    SAHADA: 'info',
    TAMAMLANDI: 'success',
    IPTAL: 'danger'
  })[durum] || 'secondary'

const oncelikEtiketi = (oncelik) =>
  ({
    DUSUK: t('servis.oncelikDUSUK'),
    NORMAL: t('servis.oncelikNORMAL'),
    YUKSEK: t('servis.oncelikYUKSEK'),
    ACIL: t('servis.oncelikACIL')
  })[oncelik] || oncelik || '-'

const oncelikSeverity = (oncelik) =>
  ({
    DUSUK: 'secondary',
    NORMAL: 'info',
    YUKSEK: 'warn',
    ACIL: 'danger'
  })[oncelik] || 'secondary'

const kalemTurEtiketi = (tur) =>
  ({
    HIZMET: t('servis.kalemHIZMET'),
    PARCA: t('servis.kalemPARCA')
  })[tur] || tur || '-'

const durumFiltreSecenekleri = computed(() => [
  { value: '', label: t('servis.tumDurumlar') },
  ...DURUMLAR.map((d) => ({ value: d, label: durumEtiketi(d) }))
])
const oncelikFiltreSecenekleri = computed(() => [
  { value: '', label: t('servis.tumOncelikler') },
  ...ONCELIKLER.map((o) => ({ value: o, label: oncelikEtiketi(o) }))
])
const oncelikSecenekleri = computed(() =>
  ONCELIKLER.map((o) => ({ value: o, label: oncelikEtiketi(o) }))
)
const kalemTurSecenekleri = computed(() =>
  KALEM_TURLERI.map((k) => ({ value: k, label: kalemTurEtiketi(k) }))
)
const kdvSecenekleri = computed(() =>
  KDV_ORANLARI.map((k) => ({ value: k, label: `%${k}` }))
)

const slaGecti = (isEmri) => {
  if (!isEmri) return false
  if (isEmri.gecikmis === true) return true
  if (['TAMAMLANDI', 'IPTAL'].includes(isEmri.durum)) return false
  if (!isEmri.slaHedef) return false
  const hedef = new Date(isEmri.slaHedef).getTime()
  return Number.isFinite(hedef) && hedef < Date.now()
}

const duzenlenebilir = (durum) => !['TAMAMLANDI', 'IPTAL'].includes(durum)

const tariheCevir = (deger) => {
  if (!deger) return null
  const d = deger instanceof Date ? deger : new Date(deger)
  return isNaN(d.getTime()) ? null : d
}

const tarihSaatParam = (deger) => {
  if (!deger) return null
  const d = deger instanceof Date ? deger : new Date(deger)
  if (isNaN(d.getTime())) return null
  const iki = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${iki(d.getMonth() + 1)}-${iki(d.getDate())}T${iki(d.getHours())}:${iki(d.getMinutes())}:00`
}

/* ------------------------- Ozet / KPI ------------------------- */
const ozet = ref(null)
const ozetYukleniyor = ref(false)
const ozetHata = ref('')

const ozetYukle = async () => {
  ozetYukleniyor.value = true
  ozetHata.value = ''
  try {
    const res = await servisAPI.ozet()
    ozet.value = res?.data || {}
  } catch (e) {
    ozetHata.value = hataMetni(e, t('servis.ozetHata'))
  } finally {
    ozetYukleniyor.value = false
  }
}

/* ------------------------- Kullanicilar ------------------------- */
const kullanicilar = ref([])
let kullanicilarYuklendi = false

const kullanicilariYukle = async () => {
  if (kullanicilarYuklendi) return
  try {
    const res = await servisAPI.kullanicilar()
    kullanicilar.value = Array.isArray(res?.data) ? res.data : []
    kullanicilarYuklendi = true
  } catch (e) {
    toastBildirim.hata(hataMetni(e, t('servis.kullanicilarHata')))
  }
}

const atananFiltreSecenekleri = computed(() => [
  { value: '', label: t('servis.tumKullanicilar') },
  ...kullanicilar.value.map((k) => ({ value: k.id, label: k.ad }))
])

/* ------------------------- Liste ------------------------- */
const isEmirleri = ref([])
const listeYukleniyor = ref(false)
const listeHata = ref('')
const filtre = reactive({ q: '', durum: '', oncelik: '', atananId: '' })
const sayfa = ref(0)
const toplamSayfa = ref(0)
let aramaZamanlayici = null

const isEmirleriYukle = async () => {
  listeYukleniyor.value = true
  listeHata.value = ''
  try {
    const params = { sayfa: sayfa.value, boyut: 20 }
    if (filtre.q?.trim()) params.q = filtre.q.trim()
    if (filtre.durum) params.durum = filtre.durum
    if (filtre.oncelik) params.oncelik = filtre.oncelik
    if (filtre.atananId !== '' && filtre.atananId != null) params.atananId = filtre.atananId
    const res = await servisAPI.isEmirleri(params)
    const veri = res?.data || {}
    isEmirleri.value = Array.isArray(veri.content) ? veri.content : []
    toplamSayfa.value = Number(veri.totalPages) || 0
  } catch (e) {
    listeHata.value = hataMetni(e, t('servis.listHata'))
    isEmirleri.value = []
    toplamSayfa.value = 0
  } finally {
    listeYukleniyor.value = false
  }
}

const filtreDegisti = () => {
  sayfa.value = 0
  isEmirleriYukle()
}

const filtreTemizle = () => {
  filtre.q = ''
  filtre.durum = ''
  filtre.oncelik = ''
  filtre.atananId = ''
  sayfa.value = 0
  isEmirleriYukle()
}

const sayfaDegistir = (yeni) => {
  if (yeni < 0 || (toplamSayfa.value && yeni >= toplamSayfa.value)) return
  sayfa.value = yeni
  isEmirleriYukle()
}

watch(
  () => filtre.q,
  () => {
    if (aramaZamanlayici) clearTimeout(aramaZamanlayici)
    aramaZamanlayici = setTimeout(() => {
      sayfa.value = 0
      isEmirleriYukle()
    }, 350)
  }
)

const listeleriTazele = async () => {
  await Promise.allSettled([isEmirleriYukle(), ozetYukle()])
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
  onay.baslik = baslik || t('servis.onayBaslik')
  onay.mesaj = mesaj
  onay.onayLabel = onayLabel || t('common.onayla')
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
    const mesaj = e?.response ? hataMetni(e, t('servis.islemHatasi')) : e?.message || t('servis.islemHatasi')
    toastBildirim.hata(mesaj)
    onay.gorunur = false
  } finally {
    onayYukleniyor.value = false
  }
}

/* ------------------------- Detay ------------------------- */
const detayGorunur = ref(false)
const detayYukleniyor = ref(false)
const detayHata = ref('')
const detay = ref(null)
const seciliId = ref(null)

const detayKalemler = computed(() =>
  Array.isArray(detay.value?.kalemler) ? detay.value.kalemler : []
)
const detayOlaylar = computed(() =>
  Array.isArray(detay.value?.olaylar) ? detay.value.olaylar : []
)

const kalemToplamHesapla = (kalem) => {
  if (kalem?.toplam != null && Number.isFinite(Number(kalem.toplam))) return Number(kalem.toplam)
  const adet = Number(kalem?.adet) || 0
  const fiyat = Number(kalem?.birimFiyat) || 0
  const kdv = Number(kalem?.kdvOrani) || 0
  return adet * fiyat * (1 + kdv / 100)
}

const detayToplam = computed(() =>
  detayKalemler.value.reduce((toplam, kalem) => toplam + kalemToplamHesapla(kalem), 0)
)

const detayAc = async (id) => {
  seciliId.value = id
  detayGorunur.value = true
  detayYukleniyor.value = true
  detayHata.value = ''
  detay.value = null
  kalemHata.value = ''
  try {
    const res = await servisAPI.isEmri(id)
    detay.value = res?.data || null
  } catch (e) {
    detayHata.value = hataMetni(e, t('servis.detayHata'))
  } finally {
    detayYukleniyor.value = false
  }
}

const detayYenile = () => {
  if (seciliId.value != null) detayAc(seciliId.value)
}

const detaySonucuUygula = (res) => {
  if (res?.data?.isEmri) detay.value = res.data
}

/* ------------------------- Durum aksiyonlari ------------------------- */
const gecerliGecisler = (durum) => {
  const iptal = {
    durum: 'IPTAL',
    labelKey: 'servis.durumIptal',
    icon: 'pi pi-ban',
    tehlikeli: true,
    onay: true,
    onayKey: 'servis.iptalOnay'
  }
  const sozluk = {
    YENI: [
      { durum: 'PLANLANDI', labelKey: 'servis.durumPlanla', icon: 'pi pi-calendar', onay: false },
      iptal
    ],
    PLANLANDI: [
      { durum: 'YOLDA', labelKey: 'servis.durumYolaCikti', icon: 'pi pi-truck', onay: false },
      iptal
    ],
    YOLDA: [
      { durum: 'SAHADA', labelKey: 'servis.durumSahadaBasla', icon: 'pi pi-map-marker', onay: false },
      iptal
    ],
    SAHADA: [
      {
        durum: 'TAMAMLANDI',
        labelKey: 'servis.durumTamamla',
        icon: 'pi pi-check-circle',
        onay: true,
        onayKey: 'servis.tamamlaOnay'
      }
    ]
  }
  return sozluk[durum] || []
}

const durumAksiyon = (isEmri, gecis) => {
  const uygula = async () => {
    let res
    try {
      res = await servisAPI.durumGuncelle(isEmri.id, { durum: gecis.durum })
    } catch (e) {
      throw new Error(hataMetni(e, t('servis.durumAksiyonHata')))
    }
    if (detayGorunur.value && seciliId.value === isEmri.id) detaySonucuUygula(res)
    toastBildirim.basarili(t('servis.durumGuncellendi'))
    await listeleriTazele()
  }
  if (gecis.onay) {
    onayAc({
      baslik: t('servis.onayBaslik'),
      mesaj: t(gecis.onayKey),
      onayLabel: t(gecis.labelKey),
      tehlikeli: gecis.tehlikeli === true,
      islem: uygula
    })
    return
  }
  uygula().catch((e) => toastBildirim.hata(e?.message || t('servis.durumAksiyonHata')))
}

/* ------------------------- Kalemler ------------------------- */
const kalemForm = reactive({ tur: 'HIZMET', aciklama: '', adet: 1, birimFiyat: 0, kdvOrani: 20 })
const kalemKaydediliyor = ref(false)
const kalemHata = ref('')

const kalemEkle = async () => {
  if (kalemKaydediliyor.value || seciliId.value == null) return
  kalemHata.value = ''
  const aciklama = String(kalemForm.aciklama || '').trim()
  const adet = Number(kalemForm.adet)
  const birimFiyat = Number(kalemForm.birimFiyat)
  if (!aciklama) {
    kalemHata.value = t('servis.kalemAciklamaZorunlu')
    return
  }
  if (!Number.isFinite(adet) || adet <= 0) {
    kalemHata.value = t('servis.kalemAdetZorunlu')
    return
  }
  if (!Number.isFinite(birimFiyat) || birimFiyat < 0 || kalemForm.birimFiyat === '' || kalemForm.birimFiyat === null) {
    kalemHata.value = t('servis.kalemFiyatZorunlu')
    return
  }
  kalemKaydediliyor.value = true
  try {
    const res = await servisAPI.kalemEkle(seciliId.value, {
      tur: kalemForm.tur || 'HIZMET',
      stokId: null,
      aciklama,
      adet,
      birimFiyat,
      kdvOrani: Number(kalemForm.kdvOrani ?? 0)
    })
    detaySonucuUygula(res)
    kalemForm.aciklama = ''
    kalemForm.adet = 1
    kalemForm.birimFiyat = 0
    toastBildirim.basarili(t('servis.kalemEklendi'))
    await listeleriTazele()
  } catch (e) {
    kalemHata.value = hataMetni(e, t('servis.kalemEkleHata'))
  } finally {
    kalemKaydediliyor.value = false
  }
}

const kalemSilOnayAc = (kalem) => {
  const isEmriId = seciliId.value
  onayAc({
    baslik: t('servis.kalemSil'),
    mesaj: t('servis.kalemSilOnay'),
    onayLabel: t('common.delete'),
    tehlikeli: true,
    islem: async () => {
      let res
      try {
        res = await servisAPI.kalemSil(isEmriId, kalem.id)
      } catch (e) {
        throw new Error(hataMetni(e, t('servis.kalemSilHata')))
      }
      detaySonucuUygula(res)
      toastBildirim.basarili(t('servis.kalemSilindi'))
      await listeleriTazele()
    }
  })
}

/* ------------------------- Yeni / Duzenle ------------------------- */
const formGorunur = ref(false)
const kaydediliyor = ref(false)
const formHata = reactive({ baslik: '', musteriAd: '', randevu: '', genel: '' })
const bosForm = () => ({
  id: null,
  baslik: '',
  aciklama: '',
  oncelik: 'NORMAL',
  musteriAd: '',
  iletisimTelefon: '',
  adres: '',
  cihazAdi: '',
  cihazSeriNo: '',
  garantiBitis: null,
  atananKullaniciId: null,
  randevuBaslangic: null,
  randevuBitis: null,
  slaDakika: null,
  notlar: '',
  cariId: null
})
const form = reactive(bosForm())

const formHatalariTemizle = () => {
  formHata.baslik = ''
  formHata.musteriAd = ''
  formHata.randevu = ''
  formHata.genel = ''
}

const yeniAc = () => {
  Object.assign(form, bosForm())
  formHatalariTemizle()
  formGorunur.value = true
  kullanicilariYukle()
}

const formuDoldur = (kaynak) => {
  Object.assign(form, bosForm(), {
    id: kaynak.id,
    baslik: kaynak.baslik || '',
    aciklama: kaynak.aciklama || '',
    oncelik: kaynak.oncelik || 'NORMAL',
    musteriAd: kaynak.musteriAd || '',
    iletisimTelefon: kaynak.iletisimTelefon || '',
    adres: kaynak.adres || '',
    cihazAdi: kaynak.cihazAdi || '',
    cihazSeriNo: kaynak.cihazSeriNo || '',
    garantiBitis: tariheCevir(kaynak.garantiBitis),
    atananKullaniciId: kaynak.atananKullaniciId ?? null,
    randevuBaslangic: tariheCevir(kaynak.randevuBaslangic),
    randevuBitis: tariheCevir(kaynak.randevuBitis),
    slaDakika: kaynak.slaDakika ?? null,
    notlar: kaynak.notlar || '',
    cariId: kaynak.cariId ?? null
  })
  formHatalariTemizle()
  formGorunur.value = true
  kullanicilariYukle()
}

const duzenleAc = async (isEmri) => {
  if (!isEmri?.id) return
  kullanicilariYukle()
  if (isEmri.aciklama !== undefined || isEmri.iletisimTelefon !== undefined) {
    formuDoldur(isEmri)
    return
  }
  try {
    const res = await servisAPI.isEmri(isEmri.id)
    const kaynak = res?.data?.isEmri
    if (!kaynak) {
      toastBildirim.hata(t('servis.detayHata'))
      return
    }
    formuDoldur(kaynak)
  } catch (e) {
    toastBildirim.hata(hataMetni(e, t('servis.detayHata')))
  }
}

const kaydet = async () => {
  if (kaydediliyor.value) return
  formHata.baslik = String(form.baslik || '').trim() ? '' : t('servis.baslikZorunlu')
  formHata.musteriAd = String(form.musteriAd || '').trim() ? '' : t('servis.musteriZorunlu')
  formHata.randevu = ''
  if (form.randevuBaslangic && form.randevuBitis) {
    const bas = new Date(form.randevuBaslangic).getTime()
    const bit = new Date(form.randevuBitis).getTime()
    if (Number.isFinite(bas) && Number.isFinite(bit) && bit < bas) {
      formHata.randevu = t('servis.randevuHatasi')
    }
  }
  formHata.genel = ''
  if (formHata.baslik || formHata.musteriAd || formHata.randevu) return

  const govde = {
    baslik: String(form.baslik).trim(),
    aciklama: String(form.aciklama || '').trim() || null,
    oncelik: form.oncelik || 'NORMAL',
    musteriAd: String(form.musteriAd).trim(),
    iletisimTelefon: String(form.iletisimTelefon || '').trim() || null,
    adres: String(form.adres || '').trim() || null,
    cihazAdi: String(form.cihazAdi || '').trim() || null,
    cihazSeriNo: String(form.cihazSeriNo || '').trim() || null,
    garantiBitis: form.garantiBitis ? getLocalDateString(form.garantiBitis) || null : null,
    atananKullaniciId: form.atananKullaniciId ?? null,
    randevuBaslangic: tarihSaatParam(form.randevuBaslangic),
    randevuBitis: tarihSaatParam(form.randevuBitis),
    slaDakika: form.slaDakika == null || form.slaDakika === '' ? null : Number(form.slaDakika),
    notlar: String(form.notlar || '').trim() || null,
    cariId: form.cariId ?? null
  }

  kaydediliyor.value = true
  try {
    const res = form.id
      ? await servisAPI.isEmriGuncelle(form.id, govde)
      : await servisAPI.isEmriOlustur(govde)
    if (form.id && detayGorunur.value && seciliId.value === form.id) detaySonucuUygula(res)
    formGorunur.value = false
    toastBildirim.basarili(t(form.id ? 'servis.guncellendi' : 'servis.olusturuldu'))
    await listeleriTazele()
  } catch (e) {
    formHata.genel = hataMetni(e, t('servis.kaydetHata'))
  } finally {
    kaydediliyor.value = false
  }
}

onMounted(() => {
  ozetYukle()
  isEmirleriYukle()
  kullanicilariYukle()
})

onUnmounted(() => {
  if (aramaZamanlayici) clearTimeout(aramaZamanlayici)
})
</script>

<style scoped>
.sv-sayfa {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
  min-width: 0;
}
.sv-kpi-grid {
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  gap: var(--space-3);
}
.sv-filtreler {
  display: grid;
  grid-template-columns: repeat(4, minmax(140px, 1fr)) auto;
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
.sv-hata {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-wrap: wrap;
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--danger-border);
  border-radius: var(--radius-md);
  background: var(--danger-soft);
  color: var(--danger-on-soft);
  font-size: var(--font-sm);
}
.sv-hata span {
  flex: 1 1 200px;
  min-width: 0;
  overflow-wrap: anywhere;
}
.sv-iskelet {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.sv-liste {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.sv-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
  min-width: 0;
}
.sv-kart-ust {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.sv-kart-baslik {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
}
.sv-no {
  font-size: var(--font-xs);
  font-weight: var(--weight-bold);
  color: var(--accent-text);
  font-variant-numeric: tabular-nums;
}
.sv-ad {
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.sv-ucret {
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}
.sv-etiketler {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  flex-wrap: wrap;
}
.sv-kart-meta {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-wrap: wrap;
  font-size: var(--font-xs);
  color: var(--text-secondary);
}
.sv-meta {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  min-width: 0;
  overflow-wrap: anywhere;
}
.sv-meta i {
  color: var(--text-muted);
}
.sv-meta--gecikmis {
  color: var(--danger-text);
  font-weight: var(--weight-semibold);
}
.sv-kart-aksiyonlar {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
  padding-top: var(--space-2);
  border-top: 1px solid var(--border);
}
.sv-sayfalama {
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
.detay-ust {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.sv-durum-aksiyonlar {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
}
.detay-bolum-baslik {
  margin: var(--space-3) 0 0;
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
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
.detay-alan--genis {
  grid-column: 1 / -1;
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
.detay-icerik {
  white-space: pre-wrap;
  line-height: 1.5;
}
.sv-tablo-alan {
  overflow-x: auto;
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
}
.sv-tablo {
  width: 100%;
  border-collapse: collapse;
  font-size: var(--font-sm);
}
.sv-tablo th,
.sv-tablo td {
  padding: var(--space-2) var(--space-3);
  border-bottom: 1px solid var(--border);
  text-align: left;
  vertical-align: middle;
}
.sv-tablo tbody tr:last-child td {
  border-bottom: 0;
}
.sv-tablo thead th {
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  color: var(--text-muted);
  white-space: nowrap;
}
.sv-tablo tfoot td {
  border-bottom: 0;
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
}
.sv-kalem-form {
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  gap: var(--space-3);
  align-items: end;
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
}
.sv-kalem-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
}
.sv-kalem-alan--genis {
  grid-column: span 2;
}
.sv-kalem-alan--buton {
  align-self: end;
}
.sv-kalem-hata {
  grid-column: 1 / -1;
}
.sv-olaylar {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
}
.sv-olay {
  display: flex;
  align-items: baseline;
  gap: var(--space-2);
  flex-wrap: wrap;
  padding: var(--space-2) var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: var(--bg-secondary);
  font-size: var(--font-xs);
  color: var(--text-secondary);
}
.sv-olay strong {
  color: var(--text-primary);
  font-weight: var(--weight-semibold);
}
.sv-olay-aciklama {
  flex: 1 1 160px;
  min-width: 0;
  overflow-wrap: anywhere;
}
.sv-olay-meta {
  color: var(--text-muted);
  font-variant-numeric: tabular-nums;
}
.sv-olay--bos {
  justify-content: center;
  color: var(--text-muted);
}
.form-grid {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
}
.form-iki-kolon {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  column-gap: var(--space-4);
}
.alan-hata {
  margin: 0;
  font-size: var(--font-xs);
  color: var(--danger-text);
}
.onay-mesaj {
  margin: 0;
  font-size: var(--font-sm);
  line-height: 1.5;
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
@media (max-width: 1200px) {
  .sv-kpi-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
  .sv-kalem-form {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}
@media (max-width: 900px) {
  .sv-filtreler {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
@media (max-width: 640px) {
  .sv-kpi-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .sv-filtreler {
    grid-template-columns: 1fr;
  }
  .sv-filtreler .filtre-alan--temizle {
    justify-self: start;
  }
  .form-iki-kolon,
  .detay-grid {
    grid-template-columns: 1fr;
  }
  .sv-kalem-form {
    grid-template-columns: 1fr;
  }
  .sv-kalem-alan--genis {
    grid-column: auto;
  }
  .sv-kart-aksiyonlar :deep(.p-button),
  .sv-durum-aksiyonlar :deep(.p-button) {
    min-height: var(--dokunma-hedef);
  }
}
@media (prefers-reduced-motion: reduce) {
  .sv-kart {
    transition: none;
  }
}
</style>
