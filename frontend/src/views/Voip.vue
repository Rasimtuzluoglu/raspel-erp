<template>
  <div class="vp-sayfa">
    <PageHeader
      :title="t('voip.title')"
      :description="t('voip.subtitle')"
      icon="pi pi-phone"
    />

    <!-- Gelen arama banner (dialog kapatildiysa) -->
    <div
      v-if="gelenAktif && !gelenDialogGorunur"
      class="vp-gelen-banner"
      role="status"
      data-test="voip-gelen-banner"
    >
      <i
        class="pi pi-phone"
        aria-hidden="true"
      />
      <span>{{ t('voip.gelenAramaBanner', { numara: gelenAktif.karsiTaraf || gelenAktif.cagriNo || '-' }) }}</span>
      <Button
        v-if="gelenAktif.durum === 'CALIYOR'"
        :label="t('voip.cevapla')"
        icon="pi pi-check"
        size="small"
        data-test="voip-gelen-banner-cevapla"
        @click="gelenCevapla"
      />
      <Button
        :label="t('voip.goruntule')"
        icon="pi pi-eye"
        size="small"
        outlined
        data-test="voip-gelen-banner-goruntule"
        @click="gelenDialogGorunur = true"
      />
    </div>

    <!-- Sekmeler -->
    <div
      class="vp-sekmeler"
      role="tablist"
      :aria-label="t('voip.title')"
    >
      <button
        v-for="sekme in sekmeler"
        :id="`voip-tab-${sekme.id}`"
        :key="sekme.id"
        type="button"
        role="tab"
        class="vp-sekme"
        :class="{ 'vp-sekme--aktif': aktifSekme === sekme.id }"
        :aria-selected="aktifSekme === sekme.id ? 'true' : 'false'"
        :aria-controls="`voip-panel-${sekme.id}`"
        :tabindex="aktifSekme === sekme.id ? 0 : -1"
        :data-test="`voip-tab-${sekme.id}`"
        @click="sekmeSec(sekme.id)"
        @keydown.right.prevent="sekmeKaydir(1)"
        @keydown.left.prevent="sekmeKaydir(-1)"
      >
        <i
          :class="sekme.icon"
          aria-hidden="true"
        />
        <span>{{ t(sekme.labelKey) }}</span>
      </button>
    </div>

    <!-- KPI -->
    <div
      v-if="ozetHata"
      class="vp-hata"
      role="alert"
      data-test="voip-ozet-hata"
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
      class="vp-kpi-grid"
      aria-hidden="true"
    >
      <div
        v-for="i in 9"
        :key="i"
      >
        <SkeletonLoader height="86px" />
      </div>
    </div>
    <div
      v-else
      class="vp-kpi-grid"
      data-test="voip-kpi"
    >
      <KpiKart
        :baslik="t('voip.kpiToplam')"
        :deger="ozet?.toplamCagri ?? 0"
        icon="pi pi-phone"
        ton="vurgu"
        :para-birimi="false"
        data-test="kpi-toplam-cagri"
      />
      <KpiKart
        :baslik="t('voip.kpiGelen')"
        :deger="ozet?.gelenCagri ?? 0"
        icon="pi pi-arrow-down-left"
        ton="bilgi"
        :para-birimi="false"
        data-test="kpi-gelen-cagri"
      />
      <KpiKart
        :baslik="t('voip.kpiGiden')"
        :deger="ozet?.gidenCagri ?? 0"
        icon="pi pi-arrow-up-right"
        ton="bilgi"
        :para-birimi="false"
        data-test="kpi-giden-cagri"
      />
      <KpiKart
        :baslik="t('voip.kpiCevaplanan')"
        :deger="ozet?.cevaplanan ?? 0"
        icon="pi pi-check-circle"
        ton="basari"
        :para-birimi="false"
        data-test="kpi-cevaplanan"
      />
      <KpiKart
        :baslik="t('voip.kpiCevapsiz')"
        :deger="ozet?.cevapsiz ?? 0"
        icon="pi pi-phone"
        ton="tehlike"
        :para-birimi="false"
        data-test="kpi-cevapsiz"
      />
      <KpiKart
        :baslik="t('voip.kpiMesgul')"
        :deger="ozet?.mesgul ?? 0"
        icon="pi pi-ban"
        ton="uyari"
        :para-birimi="false"
        data-test="kpi-mesgul"
      />
      <KpiKart
        :baslik="t('voip.kpiBasarisiz')"
        :deger="ozet?.basarisiz ?? 0"
        icon="pi pi-times-circle"
        ton="tehlike"
        :para-birimi="false"
        data-test="kpi-basarisiz"
      />
      <KpiKart
        :baslik="t('voip.kpiOrtalamaSure')"
        :deger="ozet?.ortalamaSureSn ?? 0"
        icon="pi pi-clock"
        ton="vurgu"
        :para-birimi="false"
        data-test="kpi-ortalama-sure"
      >
        <template #deger>
          {{ formatSure(ozet?.ortalamaSureSn) }}
        </template>
      </KpiKart>
      <KpiKart
        :baslik="t('voip.kpiBugun')"
        :deger="ozet?.bugunCagri ?? 0"
        icon="pi pi-calendar"
        ton="basari"
        :para-birimi="false"
        data-test="kpi-bugun"
      />
    </div>

    <!-- Saglayici uyarisi -->
    <div
      v-if="ozet && ozet.saglayiciTanimli === false"
      class="vp-uyari"
      role="status"
      data-test="voip-saglayici-uyari"
    >
      <i
        class="pi pi-info-circle"
        aria-hidden="true"
      />
      <span>{{ t('voip.saglayiciUyari') }}</span>
      <Button
        :label="t('voip.saglayiciUyariButon')"
        icon="pi pi-cog"
        size="small"
        outlined
        data-test="voip-saglayici-ayar-git"
        @click="sekmeSec('ayarlar')"
      />
    </div>

    <!-- ================= ARAMALAR ================= -->
    <section
      v-if="aktifSekme === 'aramalar'"
      id="voip-panel-aramalar"
      class="vp-panel"
      role="tabpanel"
      aria-labelledby="voip-tab-aramalar"
    >
      <div class="vp-filtreler">
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="arama-filtre-q"
          >{{ t('voip.filtreAra') }}</label>
          <span class="filtre-girdi">
            <i
              class="pi pi-search"
              aria-hidden="true"
            />
            <InputText
              id="arama-filtre-q"
              v-model="aramaFiltre.q"
              class="w-full"
              :placeholder="t('voip.aramaPlaceholder')"
              data-test="arama-filtre-arama"
            />
          </span>
        </div>
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="arama-filtre-yon"
          >{{ t('voip.filtreYon') }}</label>
          <Select
            v-model="aramaFiltre.yon"
            input-id="arama-filtre-yon"
            :aria-label="t('voip.filtreYon')"
            :options="yonFiltreSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            data-test="arama-filtre-yon"
            @change="aramaFiltreDegisti"
          />
        </div>
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="arama-filtre-durum"
          >{{ t('voip.filtreDurum') }}</label>
          <Select
            v-model="aramaFiltre.durum"
            input-id="arama-filtre-durum"
            :aria-label="t('voip.filtreDurum')"
            :options="durumFiltreSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            data-test="arama-filtre-durum"
            @change="aramaFiltreDegisti"
          />
        </div>
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="arama-filtre-bas"
          >{{ t('voip.tarihBaslangic') }}</label>
          <DatePicker
            v-model="aramaFiltre.tarihBaslangic"
            input-id="arama-filtre-bas"
            date-format="dd.mm.yy"
            show-icon
            class="w-full"
            data-test="arama-filtre-baslangic"
            @date-select="aramaFiltreDegisti"
          />
        </div>
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="arama-filtre-bit"
          >{{ t('voip.tarihBitis') }}</label>
          <DatePicker
            v-model="aramaFiltre.tarihBitis"
            input-id="arama-filtre-bit"
            date-format="dd.mm.yy"
            show-icon
            class="w-full"
            data-test="arama-filtre-bitis"
            @date-select="aramaFiltreDegisti"
          />
        </div>
        <div class="filtre-alan filtre-alan--temizle">
          <Button
            :label="t('voip.filtreTemizle')"
            icon="pi pi-filter-slash"
            text
            size="small"
            data-test="arama-filtre-temizle"
            @click="aramaFiltreTemizle"
          />
        </div>
      </div>

      <div
        v-if="aramaHata"
        class="vp-hata"
        role="alert"
        data-test="arama-list-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ aramaHata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="aramalarYukle"
        />
      </div>
      <div
        v-else-if="aramaYukleniyor && !aramalar.length"
        class="vp-iskelet"
        aria-hidden="true"
      >
        <SkeletonLoader
          v-for="i in 3"
          :key="i"
          :count="1"
          height="64px"
        />
      </div>
      <EmptyState
        v-else-if="!aramalar.length"
        yuzey
        icon="pi pi-phone"
        :message="t('voip.listeBos')"
        :sub-message="t('voip.listeBosAlt')"
        data-test="arama-liste-bos"
      />
      <template v-else>
        <div class="vp-tablo-alan">
          <table
            class="vp-tablo"
            data-test="arama-listesi"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('voip.cagriNo') }}
                </th>
                <th scope="col">
                  {{ t('voip.yon') }}
                </th>
                <th scope="col">
                  {{ t('voip.karsiTaraf') }}
                </th>
                <th scope="col">
                  {{ t('voip.musteri') }}
                </th>
                <th scope="col">
                  {{ t('voip.kullanici') }}
                </th>
                <th scope="col">
                  {{ t('voip.dahili') }}
                </th>
                <th scope="col">
                  {{ t('common.status') }}
                </th>
                <th scope="col">
                  {{ t('voip.baslangic') }}
                </th>
                <th
                  scope="col"
                  class="vp-sayi"
                >
                  {{ t('voip.sure') }}
                </th>
                <th scope="col">
                  {{ t('voip.kayit') }}
                </th>
                <th scope="col">
                  {{ t('common.actions') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="arama in aramalar"
                :key="arama.id"
                :data-test="`arama-satir-${arama.id}`"
              >
                <td>
                  <code class="vp-no">{{ arama.cagriNo || '-' }}</code>
                </td>
                <td>
                  <Tag
                    :value="yonEtiketi(arama.yon)"
                    :severity="arama.yon === 'GELEN' ? 'info' : 'secondary'"
                  />
                </td>
                <td>
                  <span class="vp-hucre-ana">{{ arama.karsiTaraf || '-' }}</span>
                  <span
                    v-if="arama.karsiAd"
                    class="vp-hucre-alt"
                  >{{ arama.karsiAd }}</span>
                </td>
                <td>{{ arama.musteriAd || '-' }}</td>
                <td>{{ arama.kullaniciAd || '-' }}</td>
                <td>{{ arama.dahiliNo || '-' }}</td>
                <td>
                  <Tag
                    :value="aramaDurumEtiketi(arama.durum)"
                    :severity="aramaDurumSeverity(arama.durum)"
                  />
                </td>
                <td>{{ formatTarihSaat(arama.baslangicTarihi) }}</td>
                <td class="vp-sayi">
                  {{ formatSure(arama.sureSn) }}
                </td>
                <td>
                  <a
                    v-if="arama.kayitUrl"
                    :href="arama.kayitUrl"
                    target="_blank"
                    rel="noopener noreferrer"
                    class="vp-kayit-link"
                    :aria-label="t('voip.kayitAc')"
                    :data-test="`arama-kayit-${arama.id}`"
                  >
                    <i
                      class="pi pi-volume-up"
                      aria-hidden="true"
                    />
                  </a>
                  <span v-else>-</span>
                </td>
                <td>
                  <Button
                    :label="t('voip.detay')"
                    icon="pi pi-eye"
                    size="small"
                    outlined
                    :data-test="`arama-detay-${arama.id}`"
                    @click="aramaDetayAc(arama.id)"
                  />
                </td>
              </tr>
            </tbody>
          </table>
        </div>
        <div
          v-if="aramaToplamSayfa > 1"
          class="vp-sayfalama"
          data-test="arama-sayfalama"
        >
          <Button
            icon="pi pi-chevron-left"
            :aria-label="t('voip.sayfaOnceki')"
            outlined
            size="small"
            :disabled="aramaSayfa <= 0"
            data-test="arama-sayfa-onceki"
            @click="aramaSayfaDegistir(aramaSayfa - 1)"
          />
          <span class="sayfa-bilgi">
            {{ t('voip.sayfaBilgi', { sayfa: aramaSayfa + 1, toplam: aramaToplamSayfa }) }}
          </span>
          <Button
            icon="pi pi-chevron-right"
            :aria-label="t('voip.sayfaSonraki')"
            outlined
            size="small"
            :disabled="aramaSayfa + 1 >= aramaToplamSayfa"
            data-test="arama-sayfa-sonraki"
            @click="aramaSayfaDegistir(aramaSayfa + 1)"
          />
        </div>
      </template>
    </section>

    <!-- ================= TIKLA-ARA ================= -->
    <section
      v-else-if="aktifSekme === 'tiklama'"
      id="voip-panel-tiklama"
      class="vp-panel"
      role="tabpanel"
      aria-labelledby="voip-tab-tiklama"
    >
      <div class="vp-kart vp-tiklama-kart">
        <h2 class="vp-kart-baslik">
          {{ t('voip.tabTiklaAra') }}
        </h2>
        <p class="vp-aciklama">
          {{ t('voip.tiklamaAciklama') }}
        </p>
        <div
          v-if="ozet && ozet.saglayiciTanimli === false"
          class="vp-not"
          data-test="voip-tiklama-saglayici-notu"
        >
          <i
            class="pi pi-info-circle"
            aria-hidden="true"
          />
          <span>{{ t('voip.tiklamaSaglayiciNotu') }}</span>
        </div>
        <div class="form-iki-kolon">
          <FormField
            :label="t('voip.tiklamaMusteri')"
            input-id="tiklama-musteri"
          >
            <template #default="{ id }">
              <Select
                v-model="tiklamaForm.musteriCariId"
                :input-id="id"
                :aria-label="t('voip.tiklamaMusteri')"
                :options="voipCariSecenekleri"
                option-label="label"
                option-value="value"
                filter
                :filter-placeholder="t('voip.musteriAra')"
                :placeholder="t('voip.musteriAra')"
                class="w-full"
                data-test="tiklama-musteri"
                @change="tiklamaMusteriSecildi"
                @filter="tiklamaCariFiltrele"
              />
            </template>
          </FormField>
          <FormField
            :label="t('voip.kullaniciSec')"
            input-id="tiklama-kullanici"
          >
            <template #default="{ id }">
              <Select
                v-model="tiklamaForm.kullaniciId"
                :input-id="id"
                :aria-label="t('voip.kullaniciSec')"
                :options="voipKullaniciSecenekleri"
                option-label="label"
                option-value="value"
                class="w-full"
                data-test="tiklama-kullanici"
              />
            </template>
          </FormField>
        </div>
        <div class="form-iki-kolon">
          <FormField
            :label="t('voip.telefon')"
            :required="true"
            :error="tiklamaHata.telefon"
            input-id="tiklama-telefon"
          >
            <template #default="{ id, hataId, hatali }">
              <InputText
                :id="id"
                v-model="tiklamaForm.telefon"
                class="w-full"
                :placeholder="t('voip.telefonPlaceholder')"
                :invalid="hatali"
                :aria-describedby="hatali ? hataId : undefined"
                data-test="tiklama-telefon"
              />
            </template>
          </FormField>
          <FormField
            :label="t('voip.karsiAd')"
            input-id="tiklama-karsi-ad"
          >
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="tiklamaForm.karsiAd"
                class="w-full"
                data-test="tiklama-karsi-ad"
              />
            </template>
          </FormField>
        </div>
        <div class="vp-kart-aksiyon">
          <Button
            :label="t('voip.temizle')"
            icon="pi pi-times"
            text
            data-test="tiklama-temizle"
            @click="tiklamaTemizle"
          />
          <Button
            :label="tiklamaForm.yukleniyor ? t('voip.araniyor') : t('voip.ara')"
            icon="pi pi-phone"
            :loading="tiklamaForm.yukleniyor"
            data-test="tiklama-ara"
            @click="tiklamaAra"
          />
        </div>

        <div
          v-if="tiklamaForm.sonuc"
          class="vp-sonuc vp-sonuc--basari"
          role="status"
          data-test="tiklama-sonuc-basarili"
        >
          <div class="vp-sonuc-ust">
            <strong>{{ t('voip.sonucBaslik') }}</strong>
            <Tag
              :value="aramaDurumEtiketi(tiklamaForm.sonuc.durum)"
              :severity="aramaDurumSeverity(tiklamaForm.sonuc.durum)"
            />
          </div>
          <dl class="vp-sonuc-grid">
            <div>
              <dt>{{ t('voip.cagriId') }}</dt>
              <dd>{{ tiklamaForm.sonuc.cagriId ?? '-' }}</dd>
            </div>
            <div>
              <dt>{{ t('voip.cagriNo') }}</dt>
              <dd>{{ tiklamaForm.sonuc.cagriNo || '-' }}</dd>
            </div>
            <div>
              <dt>{{ t('voip.saglayiciCagriId') }}</dt>
              <dd>{{ tiklamaForm.sonuc.saglayiciCagriId || '-' }}</dd>
            </div>
          </dl>
          <p
            v-if="tiklamaForm.sonuc.mesaj"
            class="vp-sonuc-mesaj"
          >
            {{ tiklamaForm.sonuc.mesaj }}
          </p>
          <div
            v-if="tiklamaForm.sonuc.cagriId"
            class="vp-kart-aksiyon"
          >
            <Button
              :label="t('voip.cagriyiGoruntule')"
              icon="pi pi-eye"
              size="small"
              outlined
              data-test="tiklama-sonuc-goruntule"
              @click="aramaDetayAc(tiklamaForm.sonuc.cagriId)"
            />
          </div>
        </div>
        <div
          v-if="tiklamaForm.sonucHata"
          class="vp-hata"
          role="alert"
          data-test="tiklama-sonuc-hata"
        >
          <i
            class="pi pi-exclamation-triangle"
            aria-hidden="true"
          />
          <span>{{ tiklamaForm.sonucHata }}</span>
        </div>
      </div>
    </section>

    <!-- ================= AYARLAR ================= -->
    <section
      v-else-if="aktifSekme === 'ayarlar'"
      id="voip-panel-ayarlar"
      class="vp-panel"
      role="tabpanel"
      aria-labelledby="voip-tab-ayarlar"
    >
      <div class="vp-ayar-grid">
        <div
          class="vp-kart"
          data-test="voip-ayar-form"
        >
          <h2 class="vp-kart-baslik">
            {{ t('voip.ayarFormBaslik') }}
          </h2>
          <div
            v-if="voipAyarHata"
            class="vp-hata"
            role="alert"
            data-test="voip-ayar-hata"
          >
            <i
              class="pi pi-exclamation-triangle"
              aria-hidden="true"
            />
            <span>{{ voipAyarHata }}</span>
            <Button
              :label="t('common.tekrarDene')"
              icon="pi pi-refresh"
              size="small"
              outlined
              @click="voipAyarYukle"
            />
          </div>
          <div class="form-iki-kolon">
            <FormField
              :label="t('voip.saglayici')"
              input-id="voip-saglayici"
            >
              <template #default="{ id }">
                <Select
                  v-model="voipAyarForm.saglayici"
                  :input-id="id"
                  :aria-label="t('voip.saglayici')"
                  :options="saglayiciSecenekleri"
                  option-label="label"
                  option-value="value"
                  :placeholder="t('voip.saglayiciSecin')"
                  :disabled="!yazabilir"
                  class="w-full"
                  data-test="voip-ayar-saglayici"
                />
              </template>
            </FormField>
            <FormField
              :label="t('voip.dahiliNo')"
              input-id="voip-dahili"
            >
              <template #default="{ id }">
                <InputText
                  :id="id"
                  v-model="voipAyarForm.dahiliNo"
                  class="w-full"
                  :disabled="!yazabilir"
                  data-test="voip-ayar-dahili"
                />
              </template>
            </FormField>
          </div>
          <FormField
            :label="t('voip.apiUrl')"
            input-id="voip-api-url"
          >
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="voipAyarForm.apiUrl"
                class="w-full"
                :disabled="!yazabilir"
                data-test="voip-ayar-api-url"
              />
            </template>
          </FormField>
          <FormField
            :label="t('voip.apiAnahtar')"
            input-id="voip-api-anahtar"
          >
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="voipAyarForm.apiAnahtar"
                type="password"
                class="w-full"
                autocomplete="new-password"
                :placeholder="voipAnahtarPlaceholder"
                :disabled="!yazabilir"
                data-test="voip-ayar-api-anahtar"
              />
            </template>
          </FormField>
          <div class="vp-switch-alan">
            <ToggleSwitch
              v-model="voipAyarForm.apiAnahtarTemizle"
              input-id="voip-anahtar-temizle"
              :aria-label="t('voip.anahtariTemizle')"
              :disabled="!yazabilir"
              data-test="voip-anahtar-temizle"
            />
            <label for="voip-anahtar-temizle">{{ t('voip.anahtariTemizle') }}</label>
          </div>
          <div class="form-iki-kolon">
            <div class="vp-switch-alan">
              <ToggleSwitch
                v-model="voipAyarForm.aramaYetkisi"
                input-id="voip-arama-yetkisi"
                :aria-label="t('voip.aramaYetkisi')"
                :disabled="!yazabilir"
                data-test="voip-ayar-arama-yetkisi"
              />
              <label for="voip-arama-yetkisi">{{ t('voip.aramaYetkisi') }}</label>
            </div>
            <div class="vp-switch-alan">
              <ToggleSwitch
                v-model="voipAyarForm.aktif"
                input-id="voip-aktif"
                :aria-label="t('voip.aktif')"
                :disabled="!yazabilir"
                data-test="voip-ayar-aktif"
              />
              <label for="voip-aktif">{{ t('voip.aktif') }}</label>
            </div>
          </div>
          <div class="vp-kart-aksiyon">
            <Button
              :label="t('voip.kaydet')"
              icon="pi pi-save"
              :loading="voipAyarKaydediliyor"
              :disabled="!yazabilir"
              data-test="voip-ayar-kaydet"
              @click="voipAyarKaydet"
            />
          </div>
        </div>

        <div class="vp-yan-kolon">
          <div
            class="vp-kart"
            data-test="voip-ayar-durum"
          >
            <h2 class="vp-kart-baslik">
              {{ t('voip.durumKarti') }}
            </h2>
            <dl class="vp-detay-grid">
              <div class="vp-detay-alan">
                <dt>{{ t('voip.saglayiciDurumu') }}</dt>
                <dd>
                  <Tag
                    :value="voipAyar?.saglayiciTanimli ? t('voip.tanimli') : t('voip.tanimsiz')"
                    :severity="voipAyar?.saglayiciTanimli ? 'success' : 'warn'"
                    data-test="voip-saglayici-durum-tag"
                  />
                </dd>
              </div>
              <div class="vp-detay-alan">
                <dt>{{ t('voip.uygulamaAyari') }}</dt>
                <dd>
                  <Tag
                    :value="voipAyar?.uygulamaUrlTanimli ? t('voip.tanimli') : t('voip.tanimsiz')"
                    :severity="voipAyar?.uygulamaUrlTanimli ? 'success' : 'warn'"
                    data-test="voip-uygulama-url-tag"
                  />
                </dd>
              </div>
              <div class="vp-detay-alan vp-detay-alan--genis">
                <dt>{{ t('voip.sonGuncelleme') }}</dt>
                <dd>{{ formatTarihSaat(voipAyar?.guncellemeTarihi) }}</dd>
              </div>
            </dl>
          </div>

          <div
            class="vp-kart"
            data-test="voip-webhook-kart"
          >
            <h2 class="vp-kart-baslik">
              {{ t('voip.webhookKarti') }}
            </h2>
            <dl class="vp-detay-grid">
              <div class="vp-detay-alan vp-detay-alan--genis">
                <dt>{{ t('voip.webhookAnahtari') }}</dt>
                <dd>
                  <code
                    v-if="voipAyar?.gelenWebhookAnahtari"
                    class="vp-kod"
                    data-test="voip-webhook-anahtar"
                  >{{ voipAyar.gelenWebhookAnahtari }}</code>
                  <span v-else>{{ t('voip.webhookYok') }}</span>
                </dd>
              </div>
              <div class="vp-detay-alan vp-detay-alan--genis">
                <dt>{{ t('voip.webhookAdresi') }}</dt>
                <dd>
                  <code
                    v-if="webhookAdresi"
                    class="vp-kod vp-kod--adres"
                    data-test="voip-webhook-adres"
                  >{{ webhookAdresi }}</code>
                  <span
                    v-else
                    data-test="voip-webhook-hazir-degil"
                  >{{ t('voip.webhookHazirDegil') }}</span>
                </dd>
              </div>
            </dl>
            <div class="vp-kart-aksiyon">
              <Button
                :label="t('voip.kopyala')"
                icon="pi pi-copy"
                size="small"
                outlined
                :disabled="!webhookAdresi"
                data-test="voip-webhook-kopyala"
                @click="webhookKopyala"
              />
            </div>
            <p class="vp-not">
              <i
                class="pi pi-info-circle"
                aria-hidden="true"
              />
              <span>{{ t('voip.webhookNotu') }}</span>
            </p>
          </div>
        </div>
      </div>
    </section>

    <!-- ================= GELEN ARAMA DIALOG ================= -->
    <AppDialog
      v-model:visible="gelenDialogGorunur"
      :header="t('voip.gelenArama')"
      size="sm"
      data-test="voip-gelen-dialog"
    >
      <template v-if="gelenAktif">
        <div class="vp-gelen-ust">
          <span class="vp-gelen-ikon">
            <i
              class="pi pi-phone"
              aria-hidden="true"
            />
          </span>
          <div class="vp-gelen-numara-alan">
            <strong
              class="vp-gelen-numara"
              data-test="voip-gelen-numara"
            >{{ gelenAktif.karsiTaraf || gelenAktif.cagriNo || '-' }}</strong>
            <span
              v-if="gelenAktif.karsiAd"
              class="vp-gelen-ad"
            >{{ gelenAktif.karsiAd }}</span>
          </div>
          <Tag
            v-if="gelenGosterge"
            :value="gelenGosterge"
            severity="info"
          />
          <Tag
            :value="aramaDurumEtiketi(gelenAktif.durum)"
            :severity="aramaDurumSeverity(gelenAktif.durum)"
            data-test="voip-gelen-durum"
          />
        </div>
        <dl class="vp-detay-grid">
          <div class="vp-detay-alan">
            <dt>{{ t('voip.dahili') }}</dt>
            <dd>{{ gelenAktif.dahiliNo || '-' }}</dd>
          </div>
          <div class="vp-detay-alan">
            <dt>{{ t('voip.baslangic') }}</dt>
            <dd>{{ formatTarihSaat(gelenAktif.baslangicTarihi) }}</dd>
          </div>
          <div class="vp-detay-alan">
            <dt>{{ t('voip.gecenSure') }}</dt>
            <dd
              class="vp-gelen-sure"
              data-test="voip-gelen-gecen-sure"
            >
              {{ gelenGecenSure }}
            </dd>
          </div>
          <div class="vp-detay-alan">
            <dt>{{ t('voip.cagriNo') }}</dt>
            <dd>{{ gelenAktif.cagriNo || '-' }}</dd>
          </div>
        </dl>
      </template>
      <template #footer>
        <Button
          :label="t('common.close')"
          icon="pi pi-times"
          text
          data-test="voip-gelen-kapat"
          @click="gelenDialogGorunur = false"
        />
        <template v-if="gelenAktif">
          <Button
            v-if="gelenAktif.durum === 'CALIYOR' || gelenAktif.durum === 'CEVAPLANDI'"
            :label="t('voip.reddet')"
            icon="pi pi-times"
            severity="danger"
            outlined
            data-test="voip-gelen-reddet"
            @click="gelenReddetOnayla"
          />
          <Button
            v-if="gelenAktif.durum === 'CALIYOR'"
            :label="t('voip.cevapla')"
            icon="pi pi-phone"
            data-test="voip-gelen-cevapla"
            @click="gelenCevapla"
          />
          <Button
            v-if="gelenAktif.durum === 'CEVAPLANDI'"
            :label="t('voip.tamamla')"
            icon="pi pi-check"
            data-test="voip-gelen-tamamla"
            @click="gelenTamamlaOnayla"
          />
        </template>
      </template>
    </AppDialog>

    <!-- ================= ARAMA DETAY DIALOG ================= -->
    <AppDialog
      v-model:visible="aramaDetay.gorunur"
      :header="t('voip.detayBaslik')"
      size="lg"
      data-test="arama-detay-dialog"
    >
      <div
        v-if="aramaDetay.yukleniyor"
        class="vp-durum"
      >
        <i
          class="pi pi-spin pi-spinner"
          aria-hidden="true"
        />
        <span>{{ t('common.loading') }}</span>
      </div>
      <div
        v-else-if="aramaDetay.hata"
        class="vp-hata"
        role="alert"
        data-test="arama-detay-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ aramaDetay.hata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="aramaDetayAc(aramaDetay.cagri?.id)"
        />
      </div>
      <template v-else-if="aramaDetay.cagri">
        <div class="vp-detay-ust">
          <div class="vp-etiketler">
            <code class="vp-no">{{ aramaDetay.cagri.cagriNo || '-' }}</code>
            <Tag
              :value="yonEtiketi(aramaDetay.cagri.yon)"
              :severity="aramaDetay.cagri.yon === 'GELEN' ? 'info' : 'secondary'"
            />
            <Tag
              :value="aramaDurumEtiketi(aramaDetay.cagri.durum)"
              :severity="aramaDurumSeverity(aramaDetay.cagri.durum)"
              data-test="arama-detay-durum-tag"
            />
          </div>
        </div>
        <h3 class="vp-alt-baslik">
          {{ t('voip.bilgiler') }}
        </h3>
        <dl class="vp-detay-grid">
          <div class="vp-detay-alan">
            <dt>{{ t('voip.karsiTaraf') }}</dt>
            <dd>{{ aramaDetay.cagri.karsiTaraf || '-' }}</dd>
          </div>
          <div class="vp-detay-alan">
            <dt>{{ t('voip.karsiAd') }}</dt>
            <dd>{{ aramaDetay.cagri.karsiAd || '-' }}</dd>
          </div>
          <div class="vp-detay-alan">
            <dt>{{ t('voip.musteri') }}</dt>
            <dd>{{ aramaDetay.cagri.musteriAd || '-' }}</dd>
          </div>
          <div class="vp-detay-alan">
            <dt>{{ t('voip.kullanici') }}</dt>
            <dd>{{ aramaDetay.cagri.kullaniciAd || '-' }}</dd>
          </div>
          <div class="vp-detay-alan">
            <dt>{{ t('voip.dahili') }}</dt>
            <dd>{{ aramaDetay.cagri.dahiliNo || '-' }}</dd>
          </div>
          <div class="vp-detay-alan">
            <dt>{{ t('voip.baslangic') }}</dt>
            <dd>{{ formatTarihSaat(aramaDetay.cagri.baslangicTarihi) }}</dd>
          </div>
          <div class="vp-detay-alan">
            <dt>{{ t('voip.cevaplanmaTarihi') }}</dt>
            <dd>{{ formatTarihSaat(aramaDetay.cagri.cevaplanmaTarihi) }}</dd>
          </div>
          <div class="vp-detay-alan">
            <dt>{{ t('voip.bitisTarihi') }}</dt>
            <dd>{{ formatTarihSaat(aramaDetay.cagri.bitisTarihi) }}</dd>
          </div>
          <div class="vp-detay-alan">
            <dt>{{ t('voip.sure') }}</dt>
            <dd>{{ formatSure(aramaDetay.cagri.sureSn) }}</dd>
          </div>
          <div class="vp-detay-alan">
            <dt>{{ t('voip.saglayici') }}</dt>
            <dd>{{ aramaDetay.cagri.saglayici || '-' }}</dd>
          </div>
          <div class="vp-detay-alan">
            <dt>{{ t('voip.saglayiciCagriId') }}</dt>
            <dd>{{ aramaDetay.cagri.saglayiciCagriId || '-' }}</dd>
          </div>
          <div class="vp-detay-alan">
            <dt>{{ t('voip.kayitUrl') }}</dt>
            <dd>
              <a
                v-if="aramaDetay.cagri.kayitUrl"
                :href="aramaDetay.cagri.kayitUrl"
                target="_blank"
                rel="noopener noreferrer"
                class="vp-kayit-link"
                data-test="arama-detay-kayit-link"
              >{{ t('voip.kayitAc') }}</a>
              <span v-else>-</span>
            </dd>
          </div>
        </dl>

        <div class="vp-notlar-ust">
          <h3 class="vp-alt-baslik">
            {{ t('voip.notlar') }}
          </h3>
          <Button
            v-if="!aramaDetay.notDuzenle && yazabilir"
            :label="t('voip.notlariDuzenle')"
            icon="pi pi-pencil"
            size="small"
            outlined
            data-test="arama-not-duzenle"
            @click="notDuzenleBaslat"
          />
        </div>
        <template v-if="aramaDetay.notDuzenle">
          <Textarea
            v-model="aramaDetay.notTaslak"
            :aria-label="t('voip.notlar')"
            rows="3"
            auto-resize
            class="w-full"
            data-test="arama-not-textarea"
          />
          <div class="vp-kart-aksiyon">
            <Button
              :label="t('common.cancel')"
              icon="pi pi-times"
              text
              size="small"
              data-test="arama-not-vazgec"
              @click="aramaDetay.notDuzenle = false"
            />
            <Button
              :label="t('voip.notlariKaydet')"
              icon="pi pi-check"
              size="small"
              :loading="aramaDetay.notKaydediliyor"
              data-test="arama-not-kaydet"
              @click="notKaydet"
            />
          </div>
        </template>
        <p
          v-else
          class="vp-notlar-metin"
          data-test="arama-not-metni"
        >
          {{ aramaDetay.cagri.notlar || t('voip.notlarBos') }}
        </p>

        <h3 class="vp-alt-baslik">
          {{ t('voip.olaylar') }}
        </h3>
        <p
          v-if="!aramaDetay.olaylar.length"
          class="vp-not"
        >
          {{ t('voip.olayYok') }}
        </p>
        <ol
          v-else
          class="vp-olaylar"
          data-test="arama-olaylar"
        >
          <li
            v-for="olay in aramaDetay.olaylar"
            :key="olay.id || `${olay.olay}-${olay.olusturmaTarihi}`"
            class="vp-olay"
          >
            <span class="vp-olay-nokta" />
            <div class="vp-olay-icerik">
              <div class="vp-olay-ust">
                <Tag
                  :value="olayEtiketi(olay.olay)"
                  severity="info"
                />
                <span class="vp-olay-tarih">{{ formatTarihSaat(olay.olusturmaTarihi) }}</span>
              </div>
              <p
                v-if="olay.aciklama"
                class="vp-olay-aciklama"
              >
                {{ olay.aciklama }}
              </p>
            </div>
          </li>
        </ol>
      </template>
      <template #footer>
        <Button
          :label="t('common.close')"
          icon="pi pi-times"
          text
          data-test="arama-detay-kapat"
          @click="aramaDetay.gorunur = false"
        />
        <template v-if="yazabilir && aramaDetay.cagri">
          <Button
            v-if="['BASLATILDI', 'CALIYOR'].includes(aramaDetay.cagri.durum)"
            :label="t('voip.cevapla')"
            icon="pi pi-phone"
            data-test="arama-durum-cevapla"
            @click="aramaDurumUygula('CEVAPLANDI')"
          />
          <Button
            v-if="aramaDetay.cagri.durum === 'CEVAPLANDI'"
            :label="t('voip.tamamla')"
            icon="pi pi-check"
            data-test="arama-durum-tamamla"
            @click="aramaDurumOnayla('TAMAMLANDI', 'voip.tamamlaOnay', 'voip.tamamla')"
          />
          <Button
            v-if="aramaDetay.cagri.durum === 'CALIYOR'"
            :label="t('voip.cevapsiz')"
            icon="pi pi-phone"
            severity="danger"
            outlined
            data-test="arama-durum-cevapsiz"
            @click="aramaDurumOnayla('CEVAPSIZ', 'voip.cevapsizOnay', 'voip.cevapsiz')"
          />
          <Button
            v-if="aramaDetay.cagri.durum === 'CALIYOR'"
            :label="t('voip.mesgul')"
            icon="pi pi-ban"
            severity="danger"
            outlined
            data-test="arama-durum-mesgul"
            @click="aramaDurumOnayla('MESGUL', 'voip.mesgulOnay', 'voip.mesgul')"
          />
          <Button
            v-if="['BASLATILDI', 'CALIYOR'].includes(aramaDetay.cagri.durum)"
            :label="t('voip.basarisiz')"
            icon="pi pi-times-circle"
            severity="danger"
            outlined
            data-test="arama-durum-basarisiz"
            @click="aramaDurumOnayla('BASARISIZ', 'voip.basarisizOnay', 'voip.basarisiz')"
          />
          <Button
            v-if="['BASLATILDI', 'CALIYOR', 'CEVAPLANDI'].includes(aramaDetay.cagri.durum)"
            :label="t('voip.iptal')"
            icon="pi pi-ban"
            severity="danger"
            text
            data-test="arama-durum-iptal"
            @click="aramaDurumOnayla('IPTAL', 'voip.iptalOnay', 'voip.iptal')"
          />
        </template>
      </template>
    </AppDialog>

    <!-- ================= ONAY DIALOG ================= -->
    <AppDialog
      v-model:visible="onay.gorunur"
      :header="onay.baslik"
      size="sm"
      data-test="voip-onay-dialog"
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
import DatePicker from 'primevue/datepicker'
import ToggleSwitch from 'primevue/toggleswitch'
import { voipAPI } from '../api/index.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { useAuthStore } from '../stores/authStore.js'
import { formatTarihSaat, getLocalDateString } from '../utils/format.js'

const { t } = useI18n()
const toastBildirim = useToastBildirim()
const authStore = useAuthStore()

const yazabilir = computed(() => {
  try {
    return Boolean(authStore.isAdmin || authStore.hasPermission?.('VOIP_WRITE'))
  } catch {
    return false
  }
})

const hataMetni = (hata, varsayilan) =>
  hata?.response?.data?.message || hata?.response?.data?.error || varsayilan
const bosMetin = (deger) => String(deger ?? '').trim()
const olayDegeri = (olay) => (olay && typeof olay === 'object' && 'value' in olay ? olay.value : olay)
const tariheCevir = (deger) => {
  if (!deger) return null
  const d = deger instanceof Date ? deger : new Date(deger)
  return isNaN(d.getTime()) ? null : d
}
const tarihParam = (deger) => getLocalDateString(deger) || null
const formatSure = (saniye) => {
  const sn = Math.max(0, Math.floor(Number(saniye) || 0))
  const dk = Math.floor(sn / 60)
  const kalan = sn % 60
  return `${dk}:${String(kalan).padStart(2, '0')}`
}

/* ------------------------- Sekmeler ------------------------- */
const sekmeler = [
  { id: 'aramalar', labelKey: 'voip.tabAramalar', icon: 'pi pi-list' },
  { id: 'tiklama', labelKey: 'voip.tabTiklaAra', icon: 'pi pi-phone' },
  { id: 'ayarlar', labelKey: 'voip.tabAyarlar', icon: 'pi pi-cog' }
]
const aktifSekme = ref('aramalar')

const sekmeSec = (id) => {
  aktifSekme.value = id
  if (id === 'aramalar') aramalarYukle()
  if (id === 'tiklama') {
    if (!voipCariler.value.length) voipCarileriYukle('')
    if (!voipKullanicilar.value.length) voipKullanicilariYukle()
  }
  if (id === 'ayarlar') voipAyarYukle()
}
const sekmeKaydir = (yon) => {
  const i = sekmeler.findIndex((s) => s.id === aktifSekme.value)
  const yeni = (i + yon + sekmeler.length) % sekmeler.length
  sekmeSec(sekmeler[yeni].id)
  requestAnimationFrame(() => {
    document.getElementById(`voip-tab-${sekmeler[yeni].id}`)?.focus?.()
  })
}

/* ------------------------- Etiketler ------------------------- */
const AYAR_DURUMLARI = ['BASLATILDI', 'CALIYOR', 'CEVAPLANDI', 'TAMAMLANDI', 'CEVAPSIZ', 'MESGUL', 'BASARISIZ', 'IPTAL']
const aramaDurumEtiketi = (durum) =>
  ({
    BASLATILDI: t('voip.durumBASLATILDI'),
    CALIYOR: t('voip.durumCALIYOR'),
    CEVAPLANDI: t('voip.durumCEVAPLANDI'),
    TAMAMLANDI: t('voip.durumTAMAMLANDI'),
    CEVAPSIZ: t('voip.durumCEVAPSIZ'),
    MESGUL: t('voip.durumMESGUL'),
    BASARISIZ: t('voip.durumBASARISIZ'),
    IPTAL: t('voip.durumIPTAL')
  })[durum] || durum || '-'
const aramaDurumSeverity = (durum) =>
  ({
    BASLATILDI: 'info',
    CALIYOR: 'warn',
    CEVAPLANDI: 'info',
    TAMAMLANDI: 'success',
    CEVAPSIZ: 'danger',
    MESGUL: 'danger',
    BASARISIZ: 'danger',
    IPTAL: 'secondary'
  })[durum] || 'secondary'
const yonEtiketi = (yon) =>
  ({ GELEN: t('voip.yonGELEN'), GIDEN: t('voip.yonGIDEN') })[yon] || yon || '-'
const olayEtiketi = (olay) => {
  const anahtar = String(olay || '').toUpperCase()
  if (AYAR_DURUMLARI.includes(anahtar)) return aramaDurumEtiketi(anahtar)
  return olay || '-'
}

const yonFiltreSecenekleri = computed(() => [
  { value: '', label: t('voip.tumYonler') },
  { value: 'GELEN', label: t('voip.yonGELEN') },
  { value: 'GIDEN', label: t('voip.yonGIDEN') }
])
const durumFiltreSecenekleri = computed(() => [
  { value: '', label: t('voip.tumDurumlar') },
  ...AYAR_DURUMLARI.map((durum) => ({ value: durum, label: aramaDurumEtiketi(durum) }))
])

/* ------------------------- Ozet / KPI ------------------------- */
const ozet = ref(null)
const ozetYukleniyor = ref(false)
const ozetHata = ref('')

const ozetYukle = async () => {
  ozetYukleniyor.value = true
  ozetHata.value = ''
  try {
    const res = await voipAPI.ozet()
    const veri = res?.data
    ozet.value = veri && typeof veri === 'object' && !Array.isArray(veri) ? veri : {}
  } catch (e) {
    ozetHata.value = hataMetni(e, t('voip.ozetHata'))
  } finally {
    ozetYukleniyor.value = false
  }
}

/* ------------------------- Onay dialogu ------------------------- */
const onay = reactive({ gorunur: false, baslik: '', mesaj: '', onayLabel: '', tehlikeli: false, islem: null })
const onayYukleniyor = ref(false)
const onayAc = ({ baslik, mesaj, onayLabel, tehlikeli = false, islem }) => {
  onay.baslik = baslik || t('voip.onayBaslik')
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
    const mesaj = e?.response ? hataMetni(e, t('voip.islemHatasi')) : e?.message || t('voip.islemHatasi')
    toastBildirim.hata(mesaj)
    onay.gorunur = false
  } finally {
    onayYukleniyor.value = false
  }
}

/* ------------------------- Gelen bekleyen aramalar ------------------------- */
const gelenBekleyen = ref([])
const gelenDialogGorunur = ref(false)
const simdi = ref(Date.now())
let gelenZamanlayici = null
let sureZamanlayici = null
let sonGelenId = null

const GELEN_AKTIF_DURUMLAR = ['CALIYOR', 'CEVAPLANDI']
const gelenBekleyenYukle = async () => {
  try {
    const res = await voipAPI.gelenBekleyen()
    const veri = res?.data
    const liste = Array.isArray(veri) ? veri : []
    gelenBekleyen.value = liste.filter((cagri) => cagri && GELEN_AKTIF_DURUMLAR.includes(cagri.durum))
    const ilk = gelenBekleyen.value[0] || null
    if (ilk && ilk.id !== sonGelenId) {
      sonGelenId = ilk.id
      gelenDialogGorunur.value = true
    }
    if (!ilk) {
      sonGelenId = null
      gelenDialogGorunur.value = false
    }
  } catch {
    // Polling hatalari sessizce yutulur; ana ekran akisi bozulmaz.
  }
}
const gelenAktif = computed(() => gelenBekleyen.value[0] || null)
const gelenGosterge = computed(() =>
  gelenBekleyen.value.length > 1
    ? t('voip.gosterge', { sirali: 1, toplam: gelenBekleyen.value.length })
    : ''
)
const gelenGecenSure = computed(() => {
  const cagri = gelenAktif.value
  if (!cagri) return '0:00'
  const baslangic = tariheCevir(cagri.baslangicTarihi)
  if (!baslangic) return formatSure(cagri.sureSn)
  return formatSure(Math.max(0, Math.floor((simdi.value - baslangic.getTime()) / 1000)))
})

const gelenCevapla = async () => {
  const cagri = gelenAktif.value
  if (!cagri?.id) return
  try {
    await voipAPI.aramaDurumGuncelle(cagri.id, { durum: 'CEVAPLANDI' })
    toastBildirim.basarili(t('voip.durumGuncellendi'))
    await Promise.allSettled([gelenBekleyenYukle(), aramalarYukle(), ozetYukle()])
  } catch (e) {
    toastBildirim.hata(hataMetni(e, t('voip.durumGuncellemeHata')))
  }
}
const gelenReddetOnayla = () => {
  const cagri = gelenAktif.value
  if (!cagri?.id) return
  onayAc({
    baslik: t('voip.gelenArama'),
    mesaj: t('voip.reddetOnay'),
    onayLabel: t('voip.reddet'),
    tehlikeli: true,
    islem: async () => {
      try {
        await voipAPI.aramaDurumGuncelle(cagri.id, { durum: 'IPTAL' })
      } catch (e) {
        throw new Error(hataMetni(e, t('voip.durumGuncellemeHata')))
      }
      toastBildirim.basarili(t('voip.durumGuncellendi'))
      await Promise.allSettled([gelenBekleyenYukle(), aramalarYukle(), ozetYukle()])
    }
  })
}
const gelenTamamlaOnayla = () => {
  const cagri = gelenAktif.value
  if (!cagri?.id) return
  onayAc({
    baslik: t('voip.gelenArama'),
    mesaj: t('voip.tamamlaOnay'),
    onayLabel: t('voip.tamamla'),
    islem: async () => {
      try {
        await voipAPI.aramaDurumGuncelle(cagri.id, { durum: 'TAMAMLANDI' })
      } catch (e) {
        throw new Error(hataMetni(e, t('voip.durumGuncellemeHata')))
      }
      toastBildirim.basarili(t('voip.durumGuncellendi'))
      await Promise.allSettled([gelenBekleyenYukle(), aramalarYukle(), ozetYukle()])
    }
  })
}

/* ------------------------- Cagri kayitlari ------------------------- */
const aramalar = ref([])
const aramaYukleniyor = ref(false)
const aramaHata = ref('')
const aramaFiltre = reactive({
  yon: '',
  durum: '',
  q: '',
  tarihBaslangic: null,
  tarihBitis: null
})
const aramaSayfa = ref(0)
const aramaToplamSayfa = ref(0)
let aramaZamanlayici = null

const aramalarYukle = async () => {
  aramaYukleniyor.value = true
  aramaHata.value = ''
  try {
    const params = { sayfa: aramaSayfa.value, boyut: 20 }
    if (aramaFiltre.yon) params.yon = aramaFiltre.yon
    if (aramaFiltre.durum) params.durum = aramaFiltre.durum
    if (bosMetin(aramaFiltre.q)) params.q = bosMetin(aramaFiltre.q)
    const bas = tarihParam(aramaFiltre.tarihBaslangic)
    const bit = tarihParam(aramaFiltre.tarihBitis)
    if (bas) params.tarihBaslangic = bas
    if (bit) params.tarihBitis = bit
    const res = await voipAPI.aramalar(params)
    const veri = res?.data || {}
    aramalar.value = Array.isArray(veri.content) ? veri.content : []
    aramaToplamSayfa.value = Number(veri.totalPages) || 0
  } catch (e) {
    aramaHata.value = hataMetni(e, t('voip.listHata'))
    aramalar.value = []
    aramaToplamSayfa.value = 0
  } finally {
    aramaYukleniyor.value = false
  }
}
const aramaFiltreDegisti = () => {
  aramaSayfa.value = 0
  aramalarYukle()
}
const aramaFiltreTemizle = () => {
  aramaFiltre.yon = ''
  aramaFiltre.durum = ''
  aramaFiltre.q = ''
  aramaFiltre.tarihBaslangic = null
  aramaFiltre.tarihBitis = null
  aramaSayfa.value = 0
  aramalarYukle()
}
const aramaSayfaDegistir = (yeni) => {
  if (yeni < 0 || (aramaToplamSayfa.value && yeni >= aramaToplamSayfa.value)) return
  aramaSayfa.value = yeni
  aramalarYukle()
}
watch(
  () => aramaFiltre.q,
  () => {
    if (aramaZamanlayici) clearTimeout(aramaZamanlayici)
    aramaZamanlayici = setTimeout(() => {
      aramaSayfa.value = 0
      aramalarYukle()
    }, 350)
  }
)

/* ------------------------- Arama detay ------------------------- */
const aramaDetay = reactive({
  gorunur: false,
  yukleniyor: false,
  hata: '',
  cagri: null,
  olaylar: [],
  notDuzenle: false,
  notTaslak: '',
  notKaydediliyor: false
})
const aramaDetayVerisiAyarla = (veri) => {
  aramaDetay.cagri = veri?.cagri || null
  aramaDetay.olaylar = Array.isArray(veri?.olaylar) ? veri.olaylar : []
  aramaDetay.notTaslak = aramaDetay.cagri?.notlar || ''
}
const aramaDetayAc = async (id) => {
  if (id == null) return
  aramaDetay.gorunur = true
  aramaDetay.yukleniyor = true
  aramaDetay.hata = ''
  aramaDetay.notDuzenle = false
  try {
    const res = await voipAPI.arama(id)
    aramaDetayVerisiAyarla(res?.data || {})
  } catch (e) {
    aramaDetay.cagri = null
    aramaDetay.olaylar = []
    aramaDetay.hata = hataMetni(e, t('voip.detayHata'))
  } finally {
    aramaDetay.yukleniyor = false
  }
}
const notDuzenleBaslat = () => {
  aramaDetay.notTaslak = aramaDetay.cagri?.notlar || ''
  aramaDetay.notDuzenle = true
}
const notKaydet = async () => {
  if (aramaDetay.notKaydediliyor || !aramaDetay.cagri?.id) return
  aramaDetay.notKaydediliyor = true
  try {
    const id = aramaDetay.cagri.id
    const res = await voipAPI.aramaNotGuncelle(id, { notlar: bosMetin(aramaDetay.notTaslak) || null })
    if (res?.data?.cagri) aramaDetayVerisiAyarla(res.data)
    else {
      aramaDetay.cagri = { ...aramaDetay.cagri, notlar: bosMetin(aramaDetay.notTaslak) || null }
    }
    aramaDetay.notDuzenle = false
    toastBildirim.basarili(t('voip.notKaydedildi'))
    await Promise.allSettled([aramalarYukle()])
  } catch (e) {
    toastBildirim.hata(hataMetni(e, t('voip.notKaydetmeHata')))
  } finally {
    aramaDetay.notKaydediliyor = false
  }
}
const aramaDurumUygula = async (yeniDurum) => {
  const cagri = aramaDetay.cagri
  if (!cagri?.id) return
  try {
    const res = await voipAPI.aramaDurumGuncelle(cagri.id, { durum: yeniDurum })
    if (res?.data?.cagri) aramaDetayVerisiAyarla(res.data)
    else await aramaDetayAc(cagri.id)
    toastBildirim.basarili(t('voip.durumGuncellendi'))
    await Promise.allSettled([aramalarYukle(), ozetYukle()])
  } catch (e) {
    toastBildirim.hata(hataMetni(e, t('voip.durumGuncellemeHata')))
  }
}
const aramaDurumOnayla = (yeniDurum, onayMesajKey, onayLabelKey) => {
  const cagri = aramaDetay.cagri
  if (!cagri?.id) return
  onayAc({
    baslik: t('voip.onayBaslik'),
    mesaj: t(onayMesajKey),
    onayLabel: t(onayLabelKey),
    tehlikeli: true,
    islem: async () => {
      try {
        const res = await voipAPI.aramaDurumGuncelle(cagri.id, { durum: yeniDurum })
        if (res?.data?.cagri) aramaDetayVerisiAyarla(res.data)
        else await aramaDetayAc(cagri.id)
      } catch (e) {
        throw new Error(hataMetni(e, t('voip.durumGuncellemeHata')))
      }
      toastBildirim.basarili(t('voip.durumGuncellendi'))
      await Promise.allSettled([aramalarYukle(), ozetYukle()])
    }
  })
}

/* ------------------------- Tikla-Ara ------------------------- */
const voipCariler = ref([])
const voipKullanicilar = ref([])
let voipCariZamanlayici = null

const voipCarileriYukle = async (q = '') => {
  try {
    const params = {}
    if (bosMetin(q)) params.q = bosMetin(q)
    const res = await voipAPI.cariler(params)
    voipCariler.value = Array.isArray(res?.data) ? res.data : []
  } catch {
    voipCariler.value = []
  }
}
const voipKullanicilariYukle = async () => {
  try {
    const res = await voipAPI.kullanicilar()
    voipKullanicilar.value = Array.isArray(res?.data) ? res.data : []
  } catch {
    voipKullanicilar.value = []
  }
}
const voipCariSecenekleri = computed(() =>
  voipCariler.value.map((c) => ({ value: c.id, label: c.ad || String(c.id) }))
)
const voipKullaniciSecenekleri = computed(() =>
  voipKullanicilar.value.map((k) => ({ value: k.id, label: k.ad || String(k.id) }))
)

const tiklamaForm = reactive({
  musteriCariId: null,
  telefon: '',
  karsiAd: '',
  kullaniciId: null,
  yukleniyor: false,
  sonuc: null,
  sonucHata: ''
})
const tiklamaHata = reactive({ telefon: '' })

const tiklamaCariFiltrele = (olay) => {
  const q = typeof olay === 'string' ? olay : olay?.value ?? ''
  if (voipCariZamanlayici) clearTimeout(voipCariZamanlayici)
  voipCariZamanlayici = setTimeout(() => voipCarileriYukle(q), 300)
}
const tiklamaMusteriSecildi = (olay) => {
  const deger = olayDegeri(olay)
  const cari = voipCariler.value.find((c) => c.id === deger)
  if (!cari) return
  tiklamaForm.telefon = cari.telefon || ''
  if (!bosMetin(tiklamaForm.karsiAd) && cari.ad) tiklamaForm.karsiAd = cari.ad
}
const tiklamaTemizle = () => {
  tiklamaForm.musteriCariId = null
  tiklamaForm.telefon = ''
  tiklamaForm.karsiAd = ''
  tiklamaForm.kullaniciId = null
  tiklamaForm.sonuc = null
  tiklamaForm.sonucHata = ''
  tiklamaHata.telefon = ''
}
const tiklamaAra = async () => {
  if (tiklamaForm.yukleniyor) return
  tiklamaHata.telefon = bosMetin(tiklamaForm.telefon) ? '' : t('voip.telefonZorunlu')
  if (tiklamaHata.telefon) return
  tiklamaForm.sonuc = null
  tiklamaForm.sonucHata = ''
  const govde = { telefon: bosMetin(tiklamaForm.telefon) }
  if (bosMetin(tiklamaForm.karsiAd)) govde.karsiAd = bosMetin(tiklamaForm.karsiAd)
  if (tiklamaForm.musteriCariId != null && tiklamaForm.musteriCariId !== '') {
    govde.musteriCariId = tiklamaForm.musteriCariId
  }
  if (tiklamaForm.kullaniciId != null && tiklamaForm.kullaniciId !== '') {
    govde.kullaniciId = tiklamaForm.kullaniciId
  }
  tiklamaForm.yukleniyor = true
  try {
    const res = await voipAPI.aramaOlustur(govde)
    tiklamaForm.sonuc = res?.data || null
    toastBildirim.basarili(t('voip.tiklamaBasarili'))
    await Promise.allSettled([aramalarYukle(), ozetYukle()])
  } catch (e) {
    const mesaj = hataMetni(e, t('voip.tiklamaHata'))
    tiklamaForm.sonucHata = mesaj
    toastBildirim.hata(mesaj)
  } finally {
    tiklamaForm.yukleniyor = false
  }
}

/* ------------------------- Ayarlar ------------------------- */
const voipAyar = ref(null)
const voipAyarHata = ref('')
const voipAyarKaydediliyor = ref(false)
const voipAyarForm = reactive({
  saglayici: '',
  apiUrl: '',
  apiAnahtar: '',
  apiAnahtarTemizle: false,
  dahiliNo: '',
  aramaYetkisi: false,
  aktif: true
})
const SAGLAYICILAR = ['OZEL', 'TWILIO', 'VONAGE', 'NETGSM', 'BULUT_SANTRAL']
const saglayiciEtiketi = (kod) =>
  ({
    OZEL: t('voip.saglayiciOZEL'),
    TWILIO: t('voip.saglayiciTWILIO'),
    VONAGE: t('voip.saglayiciVONAGE'),
    NETGSM: t('voip.saglayiciNETGSM'),
    BULUT_SANTRAL: t('voip.saglayiciBULUT_SANTRAL')
  })[kod] || kod || ''
const saglayiciSecenekleri = computed(() =>
  SAGLAYICILAR.map((kod) => ({ value: kod, label: saglayiciEtiketi(kod) }))
)
const voipAnahtarPlaceholder = computed(() =>
  voipAyar.value?.apiAnahtarTanimli
    ? t('voip.apiAnahtarMevcut', { maske: voipAyar.value.apiAnahtarMaskeli || '••••' })
    : t('voip.apiAnahtarPlaceholder')
)
const voipAyarUygula = (veri) => {
  const kayit = veri && typeof veri === 'object' && !Array.isArray(veri) ? veri : {}
  voipAyar.value = kayit
  voipAyarForm.saglayici = kayit.saglayici || ''
  voipAyarForm.apiUrl = kayit.apiUrl || ''
  voipAyarForm.apiAnahtar = ''
  voipAyarForm.apiAnahtarTemizle = false
  voipAyarForm.dahiliNo = kayit.dahiliNo || ''
  voipAyarForm.aramaYetkisi = Boolean(kayit.aramaYetkisi)
  voipAyarForm.aktif = kayit.aktif !== false
}
const voipAyarYukle = async () => {
  voipAyarHata.value = ''
  try {
    const res = await voipAPI.ayar()
    voipAyarUygula(res?.data)
  } catch (e) {
    voipAyarHata.value = hataMetni(e, t('voip.yuklemeHata'))
  }
}
const voipAyarKaydet = async () => {
  if (voipAyarKaydediliyor.value) return
  voipAyarKaydediliyor.value = true
  voipAyarHata.value = ''
  const govde = {
    saglayici: voipAyarForm.saglayici || null,
    apiUrl: bosMetin(voipAyarForm.apiUrl) || null,
    dahiliNo: bosMetin(voipAyarForm.dahiliNo) || null,
    aramaYetkisi: Boolean(voipAyarForm.aramaYetkisi),
    aktif: Boolean(voipAyarForm.aktif)
  }
  const anahtar = bosMetin(voipAyarForm.apiAnahtar)
  if (anahtar) govde.apiAnahtar = anahtar
  if (voipAyarForm.apiAnahtarTemizle) govde.apiAnahtarTemizle = true
  try {
    const res = await voipAPI.ayarGuncelle(govde)
    voipAyarUygula(res?.data)
    toastBildirim.basarili(t('voip.kaydedildi'))
    await Promise.allSettled([ozetYukle(), aramalarYukle(), gelenBekleyenYukle()])
  } catch (e) {
    const mesaj = hataMetni(e, t('voip.kaydetmeHata'))
    voipAyarHata.value = mesaj
    toastBildirim.hata(mesaj)
  } finally {
    voipAyarKaydediliyor.value = false
  }
}
const webhookAdresi = computed(() => {
  const yol = voipAyar.value?.webhookYolu
  const anahtar = voipAyar.value?.gelenWebhookAnahtari
  if (!yol || !anahtar) return ''
  const origin = typeof window !== 'undefined' ? window.location.origin : ''
  return `${origin}${yol}`
})
const webhookKopyala = async () => {
  if (!webhookAdresi.value) return
  try {
    await navigator.clipboard.writeText(webhookAdresi.value)
    toastBildirim.basarili(t('voip.kopyalandi'))
  } catch {
    toastBildirim.hata(t('voip.kopyalamaHatasi'))
  }
}

/* ------------------------- Yasam dongusu ------------------------- */
onMounted(() => {
  ozetYukle()
  aramalarYukle()
  voipAyarYukle()
  voipKullanicilariYukle()
  voipCarileriYukle('')
  gelenBekleyenYukle()
  gelenZamanlayici = setInterval(gelenBekleyenYukle, 4000)
  sureZamanlayici = setInterval(() => {
    simdi.value = Date.now()
  }, 1000)
})
onUnmounted(() => {
  if (gelenZamanlayici) clearInterval(gelenZamanlayici)
  if (sureZamanlayici) clearInterval(sureZamanlayici)
  if (aramaZamanlayici) clearTimeout(aramaZamanlayici)
  if (voipCariZamanlayici) clearTimeout(voipCariZamanlayici)
})
</script>

<style scoped>
.vp-sayfa {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
  min-width: 0;
}
.vp-sekmeler {
  display: flex;
  gap: var(--space-1);
  border-bottom: 1px solid var(--border);
  overflow-x: auto;
}
.vp-sekme {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  min-height: var(--dokunma-hedef);
  padding: var(--space-2) var(--space-4);
  border: 0;
  border-bottom: 2px solid transparent;
  background: transparent;
  color: var(--text-secondary);
  font-size: var(--font-md);
  font-weight: var(--weight-medium);
  white-space: nowrap;
  cursor: pointer;
  transition: color var(--dur-fast) ease, border-color var(--dur-fast) ease;
}
.vp-sekme:hover {
  color: var(--text-primary);
}
.vp-sekme--aktif {
  color: var(--accent-text);
  border-bottom-color: var(--accent);
  font-weight: var(--weight-semibold);
}
.vp-sekme:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.vp-panel {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  min-width: 0;
}
.vp-kpi-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: var(--space-3);
}
.vp-filtreler {
  display: grid;
  grid-template-columns: minmax(180px, 1fr) minmax(120px, 150px) minmax(130px, 170px) minmax(130px, 160px) minmax(130px, 160px) auto;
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
.vp-hata {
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
.vp-hata span {
  flex: 1 1 200px;
  min-width: 0;
  overflow-wrap: anywhere;
}
.vp-uyari {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-wrap: wrap;
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--warning-border);
  border-radius: var(--radius-md);
  background: var(--warning-soft);
  color: var(--warning-on-soft);
  font-size: var(--font-sm);
}
.vp-uyari span {
  flex: 1 1 220px;
  min-width: 0;
  overflow-wrap: anywhere;
}
.vp-gelen-banner {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-wrap: wrap;
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--info-border);
  border-radius: var(--radius-md);
  background: var(--info-soft);
  color: var(--info-on-soft);
  font-size: var(--font-sm);
  font-weight: var(--weight-medium);
}
.vp-gelen-banner span {
  flex: 1 1 200px;
  min-width: 0;
  overflow-wrap: anywhere;
}
.vp-not {
  display: flex;
  align-items: flex-start;
  gap: var(--space-2);
  margin: 0;
  padding: var(--space-3) var(--space-4);
  border: 1px dashed var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
  color: var(--text-secondary);
  font-size: var(--font-sm);
  line-height: 1.5;
}
.vp-iskelet {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.vp-tablo-alan {
  overflow-x: auto;
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
}
.vp-tablo {
  width: 100%;
  border-collapse: collapse;
  font-size: var(--font-sm);
}
.vp-tablo th,
.vp-tablo td {
  padding: var(--space-2) var(--space-3);
  border-bottom: 1px solid var(--border);
  text-align: left;
  vertical-align: middle;
}
.vp-tablo tbody tr:last-child > td {
  border-bottom: 0;
}
.vp-tablo thead th {
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  color: var(--text-muted);
  white-space: nowrap;
}
.vp-sayi {
  text-align: right;
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}
.vp-no {
  display: inline-block;
  padding: var(--space-1) var(--space-2);
  border: 1px solid var(--border-strong);
  border-radius: var(--radius-xs);
  background: var(--bg-muted);
  font-size: var(--font-xs);
  font-weight: var(--weight-bold);
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
}
.vp-hucre-ana {
  display: block;
  color: var(--text-primary);
  font-weight: var(--weight-medium);
  overflow-wrap: anywhere;
}
.vp-hucre-alt {
  display: block;
  margin-top: var(--space-1);
  font-size: var(--font-xs);
  color: var(--text-muted);
  overflow-wrap: anywhere;
}
.vp-kayit-link {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: var(--space-8);
  min-height: var(--space-8);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  color: var(--accent-text);
  text-decoration: none;
}
.vp-kayit-link:hover {
  border-color: var(--accent-border);
  background: var(--accent-soft);
}
.vp-sayfalama {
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
.vp-durum {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-4);
  color: var(--text-secondary);
  font-size: var(--font-sm);
}
.vp-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  padding: var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
  min-width: 0;
}
.vp-tiklama-kart {
  max-width: 720px;
}
.vp-kart-baslik {
  margin: 0;
  font-size: var(--font-lg);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
}
.vp-aciklama {
  margin: 0;
  font-size: var(--font-sm);
  line-height: 1.5;
  color: var(--text-secondary);
}
.vp-kart-aksiyon {
  display: flex;
  justify-content: flex-end;
  gap: var(--space-2);
  flex-wrap: wrap;
}
.vp-ayar-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.3fr) minmax(0, 1fr);
  gap: var(--space-4);
  align-items: start;
}
.vp-yan-kolon {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  min-width: 0;
}
.vp-switch-alan {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  min-height: var(--dokunma-hedef);
  font-size: var(--font-sm);
  color: var(--text-secondary);
}
.vp-detay-ust {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.vp-etiketler {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
}
.vp-detay-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-3);
  margin: 0;
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
}
.vp-detay-alan {
  min-width: 0;
}
.vp-detay-alan--genis {
  grid-column: 1 / -1;
}
.vp-detay-alan dt {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.vp-detay-alan dd {
  margin: var(--space-1) 0 0;
  font-size: var(--font-sm);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.vp-alt-baslik {
  margin: var(--space-2) 0 0;
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
}
.vp-sonuc {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
}
.vp-sonuc--basari {
  border-color: var(--success-border);
  background: var(--success-soft);
}
.vp-sonuc-ust {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-2);
  flex-wrap: wrap;
  color: var(--text-primary);
  font-size: var(--font-sm);
}
.vp-sonuc-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(130px, 1fr));
  gap: var(--space-3);
  margin: 0;
}
.vp-sonuc-grid dt {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.vp-sonuc-grid dd {
  margin: var(--space-1) 0 0;
  font-size: var(--font-sm);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.vp-sonuc-mesaj {
  margin: 0;
  font-size: var(--font-sm);
  color: var(--text-secondary);
  overflow-wrap: anywhere;
}
.vp-kod {
  display: inline-block;
  padding: var(--space-1) var(--space-2);
  border: 1px solid var(--border);
  border-radius: var(--radius-xs);
  background: var(--bg-muted);
  font-family: var(--font-mono, monospace);
  font-size: var(--font-xs);
  color: var(--text-primary);
  overflow-wrap: anywhere;
  word-break: break-all;
}
.vp-kod--adres {
  max-width: 100%;
}
.vp-gelen-ust {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-wrap: wrap;
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--info-border);
  border-radius: var(--radius-md);
  background: var(--info-soft);
}
.vp-gelen-ikon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: var(--space-8);
  height: var(--space-8);
  border-radius: var(--radius-pill);
  background: var(--accent);
  color: var(--accent-contrast);
  font-size: var(--font-lg);
}
.vp-gelen-numara-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
  flex: 1 1 140px;
}
.vp-gelen-numara {
  font-size: var(--font-xl);
  font-weight: var(--weight-bold);
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
  overflow-wrap: anywhere;
}
.vp-gelen-ad {
  font-size: var(--font-sm);
  color: var(--text-secondary);
  overflow-wrap: anywhere;
}
.vp-gelen-sure {
  font-variant-numeric: tabular-nums;
  font-weight: var(--weight-semibold);
  font-size: var(--font-lg);
}
.vp-notlar-ust {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.vp-notlar-ust .vp-alt-baslik {
  margin-top: 0;
}
.vp-notlar-metin {
  margin: 0;
  font-size: var(--font-sm);
  line-height: 1.5;
  color: var(--text-primary);
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}
.vp-olaylar {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
}
.vp-olay {
  display: flex;
  align-items: flex-start;
  gap: var(--space-2);
  min-width: 0;
}
.vp-olay-nokta {
  flex: 0 0 auto;
  width: var(--space-2);
  height: var(--space-2);
  margin-top: var(--space-2);
  border-radius: var(--radius-pill);
  background: var(--accent);
}
.vp-olay-icerik {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  flex: 1 1 auto;
  min-width: 0;
  padding: var(--space-2) var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
}
.vp-olay-ust {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-2);
  flex-wrap: wrap;
}
.vp-olay-tarih {
  font-size: var(--font-xs);
  color: var(--text-muted);
  font-variant-numeric: tabular-nums;
}
.vp-olay-aciklama {
  margin: 0;
  font-size: var(--font-sm);
  line-height: 1.5;
  color: var(--text-secondary);
  overflow-wrap: anywhere;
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
  .vp-filtreler {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
  .vp-ayar-grid {
    grid-template-columns: 1fr;
  }
}
@media (max-width: 640px) {
  .vp-kpi-grid,
  .vp-filtreler,
  .form-iki-kolon,
  .vp-detay-grid {
    grid-template-columns: 1fr;
  }
  .vp-filtreler .filtre-alan--temizle {
    justify-self: start;
  }
  .vp-tablo :deep(.p-button) {
    min-height: var(--dokunma-hedef);
  }
}
@media (prefers-reduced-motion: reduce) {
  .vp-sekme {
    transition: none;
  }
}
</style>
