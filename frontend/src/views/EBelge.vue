<template>
  <div class="eb-sayfa">
    <PageHeader
      :title="t('eBelge.title')"
      :description="t('eBelge.subtitle')"
      icon="pi pi-file-arrow-up"
    >
      <template #actions>
        <Button
          v-if="yazabilir && aktifSekme === 'edefter'"
          :label="t('eBelge.yeniEdefter')"
          icon="pi pi-plus"
          data-test="eBelge-yeni-edefter"
          @click="edefterYeniAc"
        />
        <Button
          v-if="yazabilir && aktifSekme === 'esmm'"
          :label="t('eBelge.yeniEsmm')"
          icon="pi pi-plus"
          data-test="eBelge-yeni-esmm"
          @click="esmmYeniAc"
        />
      </template>
    </PageHeader>

    <!-- Sekmeler -->
    <div
      class="eb-sekmeler"
      role="tablist"
      :aria-label="t('eBelge.title')"
    >
      <button
        v-for="sekme in sekmeler"
        :id="`eBelge-tab-${sekme.id}`"
        :key="sekme.id"
        type="button"
        role="tab"
        class="eb-sekme"
        :class="{ 'eb-sekme--aktif': aktifSekme === sekme.id }"
        :aria-selected="aktifSekme === sekme.id ? 'true' : 'false'"
        :aria-controls="`eBelge-panel-${sekme.id}`"
        :tabindex="aktifSekme === sekme.id ? 0 : -1"
        :data-test="`eBelge-tab-${sekme.id}`"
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
      class="eb-hata"
      role="alert"
      data-test="eBelge-ozet-hata"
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
      class="eb-kpi-grid"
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
      class="eb-kpi-grid"
      data-test="eBelge-kpi"
    >
      <KpiKart
        :baslik="t('eBelge.kpiEdefter')"
        :deger="ozet?.edefterSayisi ?? 0"
        icon="pi pi-book"
        ton="vurgu"
        :para-birimi="false"
        data-test="kpi-edefter"
      />
      <KpiKart
        :baslik="t('eBelge.kpiEdefterTaslak')"
        :deger="ozet?.taslakEdefter ?? 0"
        icon="pi pi-file-edit"
        ton="uyari"
        :para-birimi="false"
        data-test="kpi-edefter-taslak"
      />
      <KpiKart
        :baslik="t('eBelge.kpiEdefterGonderilen')"
        :deger="ozet?.gonderilenEdefter ?? 0"
        icon="pi pi-check-circle"
        ton="basari"
        :para-birimi="false"
        data-test="kpi-edefter-gonderilen"
      />
      <KpiKart
        :baslik="t('eBelge.kpiEsmm')"
        :deger="ozet?.esmmSayisi ?? 0"
        icon="pi pi-receipt"
        ton="bilgi"
        :para-birimi="false"
        data-test="kpi-esmm"
      />
      <KpiKart
        :baslik="t('eBelge.kpiEsmmTaslak')"
        :deger="ozet?.taslakEsmm ?? 0"
        icon="pi pi-file"
        ton="uyari"
        :para-birimi="false"
        data-test="kpi-esmm-taslak"
      />
      <KpiKart
        :baslik="t('eBelge.kpiEsmmGonderilen')"
        :deger="ozet?.gonderilenEsmm ?? 0"
        icon="pi pi-send"
        ton="basari"
        :para-birimi="false"
        data-test="kpi-esmm-gonderilen"
      />
      <KpiKart
        :baslik="t('eBelge.kpiTahsilEdilecek')"
        :deger="ozet?.toplamTahsilEdilecek ?? 0"
        icon="pi pi-wallet"
        ton="vurgu"
        data-test="kpi-tahsil-edilecek"
      />
      <KpiKart
        :baslik="t('eBelge.kpiBasariliGonderim')"
        :deger="ozet?.basariliGonderim ?? 0"
        icon="pi pi-check"
        ton="basari"
        :para-birimi="false"
        data-test="kpi-basarili-gonderim"
      />
      <KpiKart
        :baslik="t('eBelge.kpiHataliGonderim')"
        :deger="ozet?.hataliGonderim ?? 0"
        icon="pi pi-times-circle"
        ton="tehlike"
        :para-birimi="false"
        data-test="kpi-hatali-gonderim"
      />
    </div>

    <!-- Entegrator uyarisi -->
    <div
      v-if="ozet && ozet.saglayiciTanimli === false"
      class="eb-uyari"
      role="status"
      data-test="eBelge-saglayici-uyari"
    >
      <i
        class="pi pi-info-circle"
        aria-hidden="true"
      />
      <span>{{ t('eBelge.saglayiciUyari') }}</span>
      <Button
        :label="t('eBelge.saglayiciUyariButon')"
        icon="pi pi-cog"
        size="small"
        outlined
        data-test="eBelge-saglayici-ayar-git"
        @click="sekmeSec('ayarlar')"
      />
    </div>

    <!-- ================= E-DEFTER ================= -->
    <section
      v-if="aktifSekme === 'edefter'"
      id="eBelge-panel-edefter"
      class="eb-panel"
      role="tabpanel"
      aria-labelledby="eBelge-tab-edefter"
    >
      <div class="eb-filtreler eb-filtreler--edefter">
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="edefter-filtre-arama"
          >{{ t('eBelge.filtreAra') }}</label>
          <span class="filtre-girdi">
            <i
              class="pi pi-search"
              aria-hidden="true"
            />
            <InputText
              id="edefter-filtre-arama"
              v-model="edefterFiltre.q"
              class="w-full"
              :placeholder="t('eBelge.edefterAraPlaceholder')"
              data-test="edefter-filtre-arama"
            />
          </span>
        </div>
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="edefter-filtre-durum"
          >{{ t('eBelge.filtreDurum') }}</label>
          <Select
            v-model="edefterFiltre.durum"
            input-id="edefter-filtre-durum"
            :aria-label="t('eBelge.filtreDurum')"
            :options="edefterDurumFiltreSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            data-test="edefter-filtre-durum"
            @change="edefterFiltreDegisti"
          />
        </div>
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="edefter-filtre-yil"
          >{{ t('eBelge.filtreYil') }}</label>
          <Select
            v-model="edefterFiltre.donemYil"
            input-id="edefter-filtre-yil"
            :aria-label="t('eBelge.filtreYil')"
            :options="yilFiltreSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            data-test="edefter-filtre-yil"
            @change="edefterFiltreDegisti"
          />
        </div>
        <div class="filtre-alan filtre-alan--temizle">
          <Button
            :label="t('eBelge.filtreTemizle')"
            icon="pi pi-filter-slash"
            text
            size="small"
            data-test="edefter-filtre-temizle"
            @click="edefterFiltreTemizle"
          />
        </div>
      </div>

      <div
        v-if="edefterHata"
        class="eb-hata"
        role="alert"
        data-test="edefter-list-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ edefterHata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="edefterlerYukle"
        />
      </div>
      <div
        v-else-if="edefterYukleniyor && !edefterler.length"
        class="eb-iskelet"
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
        v-else-if="!edefterler.length"
        yuzey
        icon="pi pi-book"
        :message="t('eBelge.edefterListeBos')"
        :sub-message="t('eBelge.edefterListeBosAlt')"
        data-test="edefter-liste-bos"
      />
      <template v-else>
        <div class="eb-tablo-alan">
          <table
            class="eb-tablo"
            data-test="edefter-listesi"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('eBelge.defterNo') }}
                </th>
                <th scope="col">
                  {{ t('eBelge.donem') }}
                </th>
                <th scope="col">
                  {{ t('eBelge.tur') }}
                </th>
                <th
                  scope="col"
                  class="eb-sayi"
                >
                  {{ t('eBelge.kayitSayisi') }}
                </th>
                <th
                  scope="col"
                  class="eb-sayi"
                >
                  {{ t('eBelge.toplamBorc') }}
                </th>
                <th
                  scope="col"
                  class="eb-sayi"
                >
                  {{ t('eBelge.toplamAlacak') }}
                </th>
                <th scope="col">
                  {{ t('common.status') }}
                </th>
                <th scope="col">
                  {{ t('eBelge.gonderimTarihi') }}
                </th>
                <th scope="col">
                  {{ t('common.actions') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="defter in edefterler"
                :key="defter.id"
                :data-test="`edefter-satir-${defter.id}`"
              >
                <td>
                  <code class="eb-no">{{ defter.defterNo || '-' }}</code>
                </td>
                <td>{{ donemEtiketi(defter.donemYil, defter.donemAy) }}</td>
                <td>
                  <Tag
                    :value="defterTurEtiketi(defter.defterTuru)"
                    severity="info"
                  />
                </td>
                <td class="eb-sayi">
                  {{ formatSayi(defter.kayitSayisi ?? 0, { maximumFractionDigits: 0 }) }}
                </td>
                <td class="eb-sayi">
                  {{ formatPara(defter.toplamBorc) }}
                </td>
                <td class="eb-sayi">
                  {{ formatPara(defter.toplamAlacak) }}
                </td>
                <td>
                  <Tag
                    :value="defterDurumEtiketi(defter.durum)"
                    :severity="defterDurumSeverity(defter.durum)"
                  />
                </td>
                <td>{{ formatTarihSaat(defter.gonderimTarihi) }}</td>
                <td>
                  <div class="eb-satir-aksiyon">
                    <Button
                      :label="t('eBelge.detay')"
                      icon="pi pi-eye"
                      size="small"
                      outlined
                      :data-test="`edefter-detay-${defter.id}`"
                      @click="edefterDetayAc(defter.id)"
                    />
                    <Button
                      v-if="yazabilir && defter.durum === 'TASLAK'"
                      :label="t('common.delete')"
                      icon="pi pi-trash"
                      size="small"
                      text
                      severity="danger"
                      :data-test="`edefter-sil-${defter.id}`"
                      @click="edefterSilOnayAc(defter)"
                    />
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
        <div
          v-if="edefterToplamSayfa > 1"
          class="eb-sayfalama"
          data-test="edefter-sayfalama"
        >
          <Button
            icon="pi pi-chevron-left"
            :aria-label="t('eBelge.sayfaOnceki')"
            outlined
            size="small"
            :disabled="edefterSayfa <= 0"
            data-test="edefter-sayfa-onceki"
            @click="edefterSayfaDegistir(edefterSayfa - 1)"
          />
          <span class="sayfa-bilgi">
            {{ t('eBelge.sayfaBilgi', { sayfa: edefterSayfa + 1, toplam: edefterToplamSayfa }) }}
          </span>
          <Button
            icon="pi pi-chevron-right"
            :aria-label="t('eBelge.sayfaSonraki')"
            outlined
            size="small"
            :disabled="edefterSayfa + 1 >= edefterToplamSayfa"
            data-test="edefter-sayfa-sonraki"
            @click="edefterSayfaDegistir(edefterSayfa + 1)"
          />
        </div>
      </template>
    </section>

    <!-- ================= E-SMM ================= -->
    <section
      v-else-if="aktifSekme === 'esmm'"
      id="eBelge-panel-esmm"
      class="eb-panel"
      role="tabpanel"
      aria-labelledby="eBelge-tab-esmm"
    >
      <div class="eb-filtreler eb-filtreler--esmm">
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="esmm-filtre-arama"
          >{{ t('eBelge.filtreAra') }}</label>
          <span class="filtre-girdi">
            <i
              class="pi pi-search"
              aria-hidden="true"
            />
            <InputText
              id="esmm-filtre-arama"
              v-model="esmmFiltre.q"
              class="w-full"
              :placeholder="t('eBelge.esmmAraPlaceholder')"
              data-test="esmm-filtre-arama"
            />
          </span>
        </div>
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="esmm-filtre-durum"
          >{{ t('eBelge.filtreDurum') }}</label>
          <Select
            v-model="esmmFiltre.durum"
            input-id="esmm-filtre-durum"
            :aria-label="t('eBelge.filtreDurum')"
            :options="esmmDurumFiltreSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            data-test="esmm-filtre-durum"
            @change="esmmFiltreDegisti"
          />
        </div>
        <div class="filtre-alan filtre-alan--temizle">
          <Button
            :label="t('eBelge.filtreTemizle')"
            icon="pi pi-filter-slash"
            text
            size="small"
            data-test="esmm-filtre-temizle"
            @click="esmmFiltreTemizle"
          />
        </div>
      </div>

      <div
        v-if="esmmHata"
        class="eb-hata"
        role="alert"
        data-test="esmm-list-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ esmmHata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="esmmlerYukle"
        />
      </div>
      <div
        v-else-if="esmmYukleniyor && !esmmler.length"
        class="eb-iskelet"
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
        v-else-if="!esmmler.length"
        yuzey
        icon="pi pi-receipt"
        :message="t('eBelge.esmmListeBos')"
        :sub-message="t('eBelge.esmmListeBosAlt')"
        data-test="esmm-liste-bos"
      />
      <template v-else>
        <div class="eb-tablo-alan">
          <table
            class="eb-tablo"
            data-test="esmm-listesi"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('eBelge.smmNo') }}
                </th>
                <th scope="col">
                  {{ t('eBelge.musteri') }}
                </th>
                <th scope="col">
                  {{ t('eBelge.tarih') }}
                </th>
                <th
                  scope="col"
                  class="eb-sayi"
                >
                  {{ t('eBelge.brutTutar') }}
                </th>
                <th
                  scope="col"
                  class="eb-sayi"
                >
                  {{ t('eBelge.kdvTutari') }}
                </th>
                <th
                  scope="col"
                  class="eb-sayi"
                >
                  {{ t('eBelge.stopajTutar') }}
                </th>
                <th
                  scope="col"
                  class="eb-sayi"
                >
                  {{ t('eBelge.tahsilEdilecek') }}
                </th>
                <th scope="col">
                  {{ t('common.status') }}
                </th>
                <th scope="col">
                  {{ t('eBelge.gonderimTarihi') }}
                </th>
                <th scope="col">
                  {{ t('common.actions') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="smm in esmmler"
                :key="smm.id"
                :data-test="`esmm-satir-${smm.id}`"
              >
                <td>
                  <code class="eb-no">{{ smm.smmNo || '-' }}</code>
                </td>
                <td>{{ smm.musteriAd || '-' }}</td>
                <td>{{ formatTarih(smm.tarih) }}</td>
                <td class="eb-sayi">
                  {{ formatPara(smm.brutTutar) }}
                </td>
                <td class="eb-sayi">
                  {{ formatPara(smm.kdvTutar) }}
                </td>
                <td class="eb-sayi">
                  {{ formatPara(smm.stopajTutar) }}
                </td>
                <td class="eb-sayi">
                  {{ formatPara(smm.tahsilEdilecek) }}
                </td>
                <td>
                  <Tag
                    :value="esmmDurumEtiketi(smm.durum)"
                    :severity="esmmDurumSeverity(smm.durum)"
                  />
                </td>
                <td>{{ formatTarihSaat(smm.gonderimTarihi) }}</td>
                <td>
                  <div class="eb-satir-aksiyon">
                    <Button
                      :label="t('eBelge.detay')"
                      icon="pi pi-eye"
                      size="small"
                      outlined
                      :data-test="`esmm-detay-${smm.id}`"
                      @click="esmmDetayAc(smm.id)"
                    />
                    <Button
                      v-if="yazabilir && smm.durum === 'TASLAK'"
                      :label="t('common.edit')"
                      icon="pi pi-pencil"
                      size="small"
                      outlined
                      :data-test="`esmm-duzenle-${smm.id}`"
                      @click="esmmDuzenleAc(smm)"
                    />
                    <Button
                      v-if="yazabilir && smm.durum === 'TASLAK'"
                      :label="t('common.delete')"
                      icon="pi pi-trash"
                      size="small"
                      text
                      severity="danger"
                      :data-test="`esmm-sil-${smm.id}`"
                      @click="esmmSilOnayAc(smm)"
                    />
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
        <div
          v-if="esmmToplamSayfa > 1"
          class="eb-sayfalama"
          data-test="esmm-sayfalama"
        >
          <Button
            icon="pi pi-chevron-left"
            :aria-label="t('eBelge.sayfaOnceki')"
            outlined
            size="small"
            :disabled="esmmSayfa <= 0"
            data-test="esmm-sayfa-onceki"
            @click="esmmSayfaDegistir(esmmSayfa - 1)"
          />
          <span class="sayfa-bilgi">
            {{ t('eBelge.sayfaBilgi', { sayfa: esmmSayfa + 1, toplam: esmmToplamSayfa }) }}
          </span>
          <Button
            icon="pi pi-chevron-right"
            :aria-label="t('eBelge.sayfaSonraki')"
            outlined
            size="small"
            :disabled="esmmSayfa + 1 >= esmmToplamSayfa"
            data-test="esmm-sayfa-sonraki"
            @click="esmmSayfaDegistir(esmmSayfa + 1)"
          />
        </div>
      </template>
    </section>

    <!-- ================= ENTEGRATOR AYARLARI ================= -->
    <section
      v-else-if="aktifSekme === 'ayarlar'"
      id="eBelge-panel-ayarlar"
      class="eb-panel"
      role="tabpanel"
      aria-labelledby="eBelge-tab-ayarlar"
    >
      <div class="eb-ayar-grid">
        <div
          class="eb-kart"
          data-test="eBelge-ayar-form"
        >
          <h2 class="eb-kart-baslik">
            {{ t('eBelge.ayarFormBaslik') }}
          </h2>
          <div
            v-if="ayarHata"
            class="eb-hata"
            role="alert"
            data-test="eBelge-ayar-hata"
          >
            <i
              class="pi pi-exclamation-triangle"
              aria-hidden="true"
            />
            <span>{{ ayarHata }}</span>
            <Button
              :label="t('common.tekrarDene')"
              icon="pi pi-refresh"
              size="small"
              outlined
              @click="ayarYukle"
            />
          </div>
          <div class="form-iki-kolon">
            <FormField
              :label="t('eBelge.entegratorAdi')"
              input-id="eb-entegrator-adi"
            >
              <template #default="{ id }">
                <InputText
                  :id="id"
                  v-model="ayarForm.entegratorAdi"
                  class="w-full"
                  :disabled="!yazabilir"
                  data-test="eBelge-ayar-entegrator"
                />
              </template>
            </FormField>
            <FormField
              :label="t('eBelge.apiUrl')"
              input-id="eb-api-url"
            >
              <template #default="{ id }">
                <InputText
                  :id="id"
                  v-model="ayarForm.apiUrl"
                  class="w-full"
                  :disabled="!yazabilir"
                  data-test="eBelge-ayar-api-url"
                />
              </template>
            </FormField>
          </div>
          <FormField
            :label="t('eBelge.apiAnahtar')"
            input-id="eb-api-anahtar"
          >
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="ayarForm.apiAnahtar"
                type="password"
                class="w-full"
                autocomplete="new-password"
                :placeholder="ayarAnahtarPlaceholder"
                :disabled="!yazabilir"
                data-test="eBelge-ayar-api-anahtar"
              />
            </template>
          </FormField>
          <div class="eb-switch-alan">
            <ToggleSwitch
              v-model="ayarForm.apiAnahtarTemizle"
              input-id="eb-anahtar-temizle"
              :aria-label="t('eBelge.anahtariTemizle')"
              :disabled="!yazabilir"
              data-test="eBelge-anahtar-temizle"
            />
            <label for="eb-anahtar-temizle">{{ t('eBelge.anahtariTemizle') }}</label>
          </div>
          <div class="form-iki-kolon">
            <FormField
              :label="t('eBelge.ortam')"
              input-id="eb-ortam"
            >
              <template #default="{ id }">
                <Select
                  v-model="ayarForm.ortam"
                  :input-id="id"
                  :aria-label="t('eBelge.ortam')"
                  :options="ortamSecenekleri"
                  option-label="label"
                  option-value="value"
                  :disabled="!yazabilir"
                  class="w-full"
                  data-test="eBelge-ayar-ortam"
                />
              </template>
            </FormField>
            <div class="eb-switch-alan eb-switch-alan--alt">
              <ToggleSwitch
                v-model="ayarForm.aktif"
                input-id="eb-aktif"
                :aria-label="t('eBelge.aktif')"
                :disabled="!yazabilir"
                data-test="eBelge-ayar-aktif"
              />
              <label for="eb-aktif">{{ t('eBelge.aktif') }}</label>
            </div>
          </div>
          <div class="eb-kart-aksiyon">
            <Button
              :label="t('eBelge.ayarKaydet')"
              icon="pi pi-save"
              :loading="ayarKaydediliyor"
              :disabled="!yazabilir"
              data-test="eBelge-ayar-kaydet"
              @click="ayarKaydet"
            />
          </div>
        </div>

        <div
          class="eb-kart"
          data-test="eBelge-ayar-durum"
        >
          <h2 class="eb-kart-baslik">
            {{ t('eBelge.durumKarti') }}
          </h2>
          <dl class="eb-detay-grid">
            <div class="eb-detay-alan">
              <dt>{{ t('eBelge.saglayiciDurumu') }}</dt>
              <dd>
                <Tag
                  :value="ayar?.saglayiciTanimli ? t('eBelge.tanimli') : t('eBelge.tanimsiz')"
                  :severity="ayar?.saglayiciTanimli ? 'success' : 'warn'"
                  data-test="eBelge-saglayici-durum-tag"
                />
              </dd>
            </div>
            <div class="eb-detay-alan">
              <dt>{{ t('eBelge.uygulamaAyari') }}</dt>
              <dd>
                <Tag
                  :value="ayar?.uygulamaUrlTanimli ? t('eBelge.tanimli') : t('eBelge.tanimsiz')"
                  :severity="ayar?.uygulamaUrlTanimli ? 'success' : 'warn'"
                  data-test="eBelge-uygulama-url-tag"
                />
              </dd>
            </div>
            <div class="eb-detay-alan eb-detay-alan--genis">
              <dt>{{ t('eBelge.sonGuncelleme') }}</dt>
              <dd>{{ formatTarihSaat(ayar?.guncellemeTarihi) }}</dd>
            </div>
          </dl>
          <p class="eb-not">
            {{ t('eBelge.ayarBilgiNotu') }}
          </p>
        </div>
      </div>
    </section>

    <!-- ================= GONDERIM GECMISI ================= -->
    <section
      v-else-if="aktifSekme === 'gonderimler'"
      id="eBelge-panel-gonderimler"
      class="eb-panel"
      role="tabpanel"
      aria-labelledby="eBelge-tab-gonderimler"
    >
      <div class="eb-filtreler eb-filtreler--gonderim">
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="gonderim-filtre-belge"
          >{{ t('eBelge.belgeTuru') }}</label>
          <Select
            v-model="gonderimFiltre.belgeTuru"
            input-id="gonderim-filtre-belge"
            :aria-label="t('eBelge.belgeTuru')"
            :options="belgeTuruFiltreSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            data-test="gonderim-filtre-belge"
            @change="gonderimFiltreDegisti"
          />
        </div>
      </div>

      <div
        v-if="gonderimHata"
        class="eb-hata"
        role="alert"
        data-test="gonderim-list-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ gonderimHata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="gonderimlerYukle"
        />
      </div>
      <div
        v-else-if="gonderimYukleniyor && !gonderimler.length"
        class="eb-iskelet"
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
        v-else-if="!gonderimler.length"
        yuzey
        icon="pi pi-history"
        :message="t('eBelge.gonderimListeBos')"
        :sub-message="t('eBelge.gonderimListeBosAlt')"
        data-test="gonderim-liste-bos"
      />
      <template v-else>
        <div class="eb-tablo-alan">
          <table
            class="eb-tablo"
            data-test="gonderim-listesi"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('eBelge.istekNo') }}
                </th>
                <th scope="col">
                  {{ t('eBelge.belgeTuru') }}
                </th>
                <th scope="col">
                  {{ t('eBelge.belgeId') }}
                </th>
                <th scope="col">
                  {{ t('eBelge.gonderimDurumu') }}
                </th>
                <th scope="col">
                  {{ t('eBelge.entegrator') }}
                </th>
                <th scope="col">
                  {{ t('eBelge.mesaj') }}
                </th>
                <th scope="col">
                  {{ t('eBelge.tarih') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="gonderim in gonderimler"
                :key="gonderim.id"
                :data-test="`gonderim-satir-${gonderim.id}`"
              >
                <td>
                  <code class="eb-no">{{ gonderim.istekNo || '-' }}</code>
                </td>
                <td>
                  <Tag
                    :value="belgeTuruEtiketi(gonderim.belgeTuru)"
                    severity="info"
                  />
                </td>
                <td>{{ gonderim.belgeId ?? '-' }}</td>
                <td>
                  <Tag
                    :value="gonderimDurumEtiketi(gonderim.durum)"
                    :severity="gonderim.durum === 'BASARILI' ? 'success' : 'danger'"
                  />
                </td>
                <td>{{ gonderim.entegratorAdi || '-' }}</td>
                <td class="eb-hucre-mesaj">
                  {{ gonderim.mesaj || '-' }}
                </td>
                <td>{{ formatTarihSaat(gonderim.olusturmaTarihi) }}</td>
              </tr>
            </tbody>
          </table>
        </div>
        <div
          v-if="gonderimToplamSayfa > 1"
          class="eb-sayfalama"
          data-test="gonderim-sayfalama"
        >
          <Button
            icon="pi pi-chevron-left"
            :aria-label="t('eBelge.sayfaOnceki')"
            outlined
            size="small"
            :disabled="gonderimSayfa <= 0"
            data-test="gonderim-sayfa-onceki"
            @click="gonderimSayfaDegistir(gonderimSayfa - 1)"
          />
          <span class="sayfa-bilgi">
            {{ t('eBelge.sayfaBilgi', { sayfa: gonderimSayfa + 1, toplam: gonderimToplamSayfa }) }}
          </span>
          <Button
            icon="pi pi-chevron-right"
            :aria-label="t('eBelge.sayfaSonraki')"
            outlined
            size="small"
            :disabled="gonderimSayfa + 1 >= gonderimToplamSayfa"
            data-test="gonderim-sayfa-sonraki"
            @click="gonderimSayfaDegistir(gonderimSayfa + 1)"
          />
        </div>
      </template>
    </section>

    <!-- ================= YENI E-DEFTER ================= -->
    <AppDialog
      v-model:visible="edefterFormGorunur"
      :header="t('eBelge.yeniEdefterBaslik')"
      size="sm"
      data-test="edefter-form-dialog"
    >
      <div class="form-iki-kolon">
        <FormField
          :label="t('eBelge.donemYili')"
          :required="true"
          :error="edefterFormHata.donemYil"
          input-id="edefter-yeni-yil"
        >
          <template #default="{ id, hataId, hatali }">
            <InputNumber
              :id="id"
              v-model="edefterForm.donemYil"
              :min="1990"
              :max="2100"
              :use-grouping="false"
              class="w-full"
              :invalid="hatali"
              :aria-describedby="hatali ? hataId : undefined"
              data-test="edefter-yeni-yil"
            />
          </template>
        </FormField>
        <FormField
          :label="t('eBelge.donemAyi')"
          :required="true"
          :error="edefterFormHata.donemAy"
          input-id="edefter-yeni-ay"
        >
          <template #default="{ id, hataId, hatali }">
            <Select
              v-model="edefterForm.donemAy"
              :input-id="id"
              :aria-label="t('eBelge.donemAyi')"
              :options="aySecenekleri"
              option-label="label"
              option-value="value"
              class="w-full"
              :invalid="hatali"
              :aria-describedby="hatali ? hataId : undefined"
              data-test="edefter-yeni-ay"
            />
          </template>
        </FormField>
      </div>
      <FormField
        :label="t('eBelge.defterTuru')"
        input-id="edefter-yeni-tur"
      >
        <template #default="{ id }">
          <Select
            v-model="edefterForm.defterTuru"
            :input-id="id"
            :aria-label="t('eBelge.defterTuru')"
            :options="defterTurSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            data-test="edefter-yeni-tur"
          />
        </template>
      </FormField>
      <FormField
        :label="t('eBelge.aciklama')"
        input-id="edefter-yeni-aciklama"
      >
        <template #default="{ id }">
          <Textarea
            :id="id"
            v-model="edefterForm.aciklama"
            rows="3"
            auto-resize
            class="w-full"
            :placeholder="t('eBelge.aciklamaPlaceholder')"
            data-test="edefter-yeni-aciklama"
          />
        </template>
      </FormField>
      <p
        v-if="edefterFormHata.genel"
        class="alan-hata"
        role="alert"
      >
        {{ edefterFormHata.genel }}
      </p>
      <p class="eb-not">
        <i
          class="pi pi-info-circle"
          aria-hidden="true"
        />
        {{ t('eBelge.edefterBilgiNotu') }}
      </p>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          text
          data-test="edefter-form-vazgec"
          @click="edefterFormGorunur = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="edefterKaydediliyor"
          data-test="edefter-form-kaydet"
          @click="edefterKaydet"
        />
      </template>
    </AppDialog>

    <!-- ================= E-DEFTER DETAY ================= -->
    <AppDialog
      v-model:visible="edefterDetay.gorunur"
      :header="t('eBelge.edefterDetayBaslik')"
      size="lg"
      data-test="edefter-detay-dialog"
    >
      <div
        v-if="edefterDetay.yukleniyor"
        class="eb-durum"
      >
        <i
          class="pi pi-spin pi-spinner"
          aria-hidden="true"
        />
        <span>{{ t('common.loading') }}</span>
      </div>
      <div
        v-else-if="edefterDetay.hata"
        class="eb-hata"
        role="alert"
        data-test="edefter-detay-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ edefterDetay.hata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="edefterDetayAc(edefterDetay.edefter?.id)"
        />
      </div>
      <template v-else-if="edefterDetay.edefter">
        <div class="eb-detay-ust">
          <div class="eb-etiketler">
            <code class="eb-no">{{ edefterDetay.edefter.defterNo || '-' }}</code>
            <Tag
              :value="defterDurumEtiketi(edefterDetay.edefter.durum)"
              :severity="defterDurumSeverity(edefterDetay.edefter.durum)"
            />
          </div>
          <Button
            v-if="yazabilir && edefterDetay.edefter.durum === 'TASLAK'"
            :label="t('eBelge.aciklamayiDuzenle')"
            icon="pi pi-pencil"
            size="small"
            outlined
            data-test="edefter-aciklama-duzenle"
            @click="aciklamaDuzenleAc"
          />
        </div>
        <dl class="eb-detay-grid">
          <div class="eb-detay-alan">
            <dt>{{ t('eBelge.donem') }}</dt>
            <dd>{{ donemEtiketi(edefterDetay.edefter.donemYil, edefterDetay.edefter.donemAy) }}</dd>
          </div>
          <div class="eb-detay-alan">
            <dt>{{ t('eBelge.tur') }}</dt>
            <dd>{{ defterTurEtiketi(edefterDetay.edefter.defterTuru) }}</dd>
          </div>
          <div class="eb-detay-alan">
            <dt>{{ t('eBelge.kayitSayisi') }}</dt>
            <dd>{{ formatSayi(edefterDetay.edefter.kayitSayisi ?? 0, { maximumFractionDigits: 0 }) }}</dd>
          </div>
          <div class="eb-detay-alan">
            <dt>{{ t('eBelge.toplamBorc') }}</dt>
            <dd>{{ formatPara(edefterDetay.edefter.toplamBorc) }}</dd>
          </div>
          <div class="eb-detay-alan">
            <dt>{{ t('eBelge.toplamAlacak') }}</dt>
            <dd>{{ formatPara(edefterDetay.edefter.toplamAlacak) }}</dd>
          </div>
          <div class="eb-detay-alan">
            <dt>{{ t('eBelge.gonderimTarihi') }}</dt>
            <dd>{{ formatTarihSaat(edefterDetay.edefter.gonderimTarihi) }}</dd>
          </div>
          <div class="eb-detay-alan eb-detay-alan--genis">
            <dt>{{ t('eBelge.aciklama') }}</dt>
            <dd>{{ edefterDetay.edefter.aciklama || '-' }}</dd>
          </div>
        </dl>

        <div
          v-if="edefterSonGonderim && edefterSonGonderim.durum === 'HATA'"
          class="eb-hata"
          role="alert"
          data-test="edefter-detay-hata-mesaji"
        >
          <i
            class="pi pi-exclamation-triangle"
            aria-hidden="true"
          />
          <span>{{ t('eBelge.hataMesaji') }}: {{ edefterSonGonderim.mesaj || '-' }}</span>
        </div>
        <div
          v-if="edefterSonGonderim && edefterSonGonderim.mesaj"
          class="eb-yanit"
        >
          <h3 class="eb-alt-baslik">
            {{ t('eBelge.entegratorYaniti') }}
          </h3>
          <pre
            class="eb-json"
            data-test="edefter-entegrator-yaniti"
          >{{ edefterSonGonderim.mesaj }}</pre>
        </div>

        <h3 class="eb-alt-baslik">
          {{ t('eBelge.gonderimGecmisi') }}
        </h3>
        <p
          v-if="!edefterDetay.gonderimler.length"
          class="eb-not"
        >
          {{ t('eBelge.gonderimYok') }}
        </p>
        <div
          v-else
          class="eb-tablo-alan"
        >
          <table
            class="eb-tablo"
            data-test="edefter-gonderim-tablosu"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('eBelge.istekNo') }}
                </th>
                <th scope="col">
                  {{ t('eBelge.gonderimDurumu') }}
                </th>
                <th scope="col">
                  {{ t('eBelge.entegrator') }}
                </th>
                <th scope="col">
                  {{ t('eBelge.mesaj') }}
                </th>
                <th scope="col">
                  {{ t('eBelge.tarih') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="gonderim in edefterDetay.gonderimler"
                :key="gonderim.id || gonderim.istekNo"
              >
                <td>
                  <code class="eb-no">{{ gonderim.istekNo || '-' }}</code>
                </td>
                <td>
                  <Tag
                    :value="gonderimDurumEtiketi(gonderim.durum)"
                    :severity="gonderim.durum === 'BASARILI' ? 'success' : 'danger'"
                  />
                </td>
                <td>{{ gonderim.entegratorAdi || '-' }}</td>
                <td class="eb-hucre-mesaj">
                  {{ gonderim.mesaj || '-' }}
                </td>
                <td>{{ formatTarihSaat(gonderim.olusturmaTarihi) }}</td>
              </tr>
            </tbody>
          </table>
        </div>
      </template>
      <template #footer>
        <Button
          :label="t('common.close')"
          icon="pi pi-times"
          text
          data-test="edefter-detay-kapat"
          @click="edefterDetay.gorunur = false"
        />
        <template v-if="yazabilir && edefterDetay.edefter">
          <Button
            v-if="edefterDetay.edefter.durum === 'TASLAK'"
            :label="t('common.delete')"
            icon="pi pi-trash"
            severity="danger"
            outlined
            data-test="edefter-detay-sil"
            @click="edefterSilOnayAc(edefterDetay.edefter)"
          />
          <Button
            v-if="edefterDetay.edefter.durum === 'TASLAK'"
            :label="edefterGonderiliyor ? t('eBelge.gonderiliyor') : t('eBelge.gonder')"
            icon="pi pi-send"
            :loading="edefterGonderiliyor"
            data-test="edefter-gonder"
            @click="edefterGonderOnayAc(edefterDetay.edefter)"
          />
        </template>
      </template>
    </AppDialog>

    <!-- ================= ACIKLAMA DUZENLE ================= -->
    <AppDialog
      v-model:visible="aciklamaForm.gorunur"
      :header="t('eBelge.aciklamaDuzenleBaslik')"
      size="sm"
      data-test="aciklama-duzenle-dialog"
    >
      <FormField
        :label="t('eBelge.aciklama')"
        input-id="edefter-aciklama-girdi"
      >
        <template #default="{ id }">
          <Textarea
            :id="id"
            v-model="aciklamaForm.aciklama"
            rows="3"
            auto-resize
            class="w-full"
            :placeholder="t('eBelge.aciklamaPlaceholder')"
            data-test="aciklama-duzenle-girdi"
          />
        </template>
      </FormField>
      <p
        v-if="aciklamaForm.hata"
        class="alan-hata"
        role="alert"
      >
        {{ aciklamaForm.hata }}
      </p>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          text
          data-test="aciklama-duzenle-vazgec"
          @click="aciklamaForm.gorunur = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="aciklamaForm.kaydediliyor"
          data-test="aciklama-duzenle-kaydet"
          @click="aciklamaKaydet"
        />
      </template>
    </AppDialog>

    <!-- ================= E-SMM FORM ================= -->
    <AppDialog
      v-model:visible="esmmFormGorunur"
      :header="esmmForm.id ? t('eBelge.esmmDuzenleBaslik') : t('eBelge.yeniEsmmBaslik')"
      size="lg"
      data-test="esmm-form-dialog"
    >
      <div class="form-iki-kolon">
        <FormField
          :label="t('eBelge.musteri')"
          input-id="esmm-musteri-sec"
        >
          <template #default="{ id }">
            <Select
              v-model="esmmForm.musteriCariId"
              :input-id="id"
              :aria-label="t('eBelge.musteri')"
              :options="cariSecenekleri"
              option-label="label"
              option-value="value"
              filter
              :filter-placeholder="t('eBelge.musteriAra')"
              :placeholder="t('eBelge.musteriSec')"
              class="w-full"
              data-test="esmm-musteri-sec"
              @change="esmmMusteriSecildi"
              @filter="esmmCariFiltrele"
            />
          </template>
        </FormField>
        <FormField
          :label="t('eBelge.musteriAdi')"
          :required="true"
          :error="esmmFormHata.musteriAdi"
          input-id="esmm-musteri-ad"
        >
          <template #default="{ id, hataId, hatali }">
            <InputText
              :id="id"
              v-model="esmmForm.musteriAd"
              class="w-full"
              :invalid="hatali"
              :aria-describedby="hatali ? hataId : undefined"
              data-test="esmm-musteri-ad"
            />
          </template>
        </FormField>
      </div>
      <div class="form-iki-kolon">
        <FormField
          :label="t('eBelge.musteriVergiNo')"
          input-id="esmm-musteri-vergi"
        >
          <template #default="{ id }">
            <InputText
              :id="id"
              v-model="esmmForm.musteriVergiNo"
              class="w-full"
              data-test="esmm-musteri-vergi"
            />
          </template>
        </FormField>
        <FormField
          :label="t('eBelge.tarih')"
          input-id="esmm-tarih"
        >
          <template #default="{ id }">
            <DatePicker
              :id="id"
              v-model="esmmForm.tarih"
              date-format="dd.mm.yy"
              show-icon
              class="w-full"
              data-test="esmm-tarih"
            />
          </template>
        </FormField>
      </div>
      <FormField
        :label="t('eBelge.musteriAdres')"
        input-id="esmm-musteri-adres"
      >
        <template #default="{ id }">
          <InputText
            :id="id"
            v-model="esmmForm.musteriAdres"
            class="w-full"
            data-test="esmm-musteri-adres"
          />
        </template>
      </FormField>

      <div class="eb-kalem-ust">
        <h3 class="eb-alt-baslik">
          {{ t('eBelge.kalemler') }}
        </h3>
        <Button
          :label="t('eBelge.kalemEkle')"
          icon="pi pi-plus"
          size="small"
          outlined
          data-test="esmm-kalem-ekle"
          @click="kalemEkle"
        />
      </div>
      <p
        v-if="!esmmForm.kalemler.length"
        class="eb-not"
      >
        {{ t('eBelge.kalemYok') }}
      </p>
      <div
        v-for="(kalem, indeks) in esmmForm.kalemler"
        :key="indeks"
        class="eb-kalem"
        :data-test="`esmm-kalem-${indeks}`"
      >
        <FormField
          :label="t('eBelge.kalemAciklama')"
          :input-id="`esmm-kalem-aciklama-${indeks}`"
        >
          <template #default="{ id }">
            <InputText
              :id="id"
              v-model="kalem.aciklama"
              class="w-full"
              :data-test="`esmm-kalem-aciklama-${indeks}`"
            />
          </template>
        </FormField>
        <FormField
          :label="t('eBelge.miktar')"
          :input-id="`esmm-kalem-miktar-${indeks}`"
        >
          <template #default="{ id }">
            <InputNumber
              :id="id"
              v-model="kalem.miktar"
              :min="0"
              :min-fraction-digits="0"
              :max-fraction-digits="4"
              class="w-full"
              :data-test="`esmm-kalem-miktar-${indeks}`"
            />
          </template>
        </FormField>
        <FormField
          :label="t('eBelge.birimFiyat')"
          :input-id="`esmm-kalem-fiyat-${indeks}`"
        >
          <template #default="{ id }">
            <InputNumber
              :id="id"
              v-model="kalem.birimFiyat"
              mode="decimal"
              :min="0"
              :min-fraction-digits="0"
              :max-fraction-digits="2"
              class="w-full"
              :data-test="`esmm-kalem-fiyat-${indeks}`"
            />
          </template>
        </FormField>
        <div class="eb-kalem-tutar">
          <span class="eb-kalem-etiket">{{ t('eBelge.satirTutari') }}</span>
          <strong :data-test="`esmm-kalem-tutar-${indeks}`">{{ formatPara(satirTutari(kalem)) }}</strong>
        </div>
        <Button
          icon="pi pi-trash"
          :aria-label="t('eBelge.kalemKaldir')"
          severity="danger"
          text
          size="small"
          :data-test="`esmm-kalem-kaldir-${indeks}`"
          @click="kalemKaldir(indeks)"
        />
      </div>
      <p
        v-if="esmmFormHata.kalemler"
        class="alan-hata"
        role="alert"
        data-test="esmm-kalem-hata"
      >
        {{ esmmFormHata.kalemler }}
      </p>

      <div class="form-iki-kolon">
        <FormField
          :label="t('eBelge.kdvOrani')"
          input-id="esmm-kdv-orani"
        >
          <template #default="{ id }">
            <Select
              v-model="esmmForm.kdvOrani"
              :input-id="id"
              :aria-label="t('eBelge.kdvOrani')"
              :options="kdvOraniSecenekleri"
              option-label="label"
              option-value="value"
              class="w-full"
              data-test="esmm-kdv-orani"
            />
          </template>
        </FormField>
        <FormField
          :label="t('eBelge.stopajOrani')"
          input-id="esmm-stopaj-orani"
        >
          <template #default="{ id }">
            <InputNumber
              :id="id"
              v-model="esmmForm.stopajOrani"
              :min="0"
              :max="100"
              :step="1"
              :use-grouping="false"
              class="w-full"
              data-test="esmm-stopaj-orani"
            />
          </template>
        </FormField>
      </div>

      <div
        class="eb-onizleme"
        data-test="esmm-onizleme"
      >
        <h3 class="eb-alt-baslik">
          {{ t('eBelge.onizleme') }}
        </h3>
        <dl class="eb-onizleme-grid">
          <div>
            <dt>{{ t('eBelge.brutTutar') }}</dt>
            <dd data-test="esmm-onizleme-brut">
              {{ formatPara(esmmOnizleme.brut) }}
            </dd>
          </div>
          <div>
            <dt>{{ t('eBelge.kdvTutari') }}</dt>
            <dd data-test="esmm-onizleme-kdv">
              {{ formatPara(esmmOnizleme.kdv) }}
            </dd>
          </div>
          <div>
            <dt>{{ t('eBelge.netTutar') }}</dt>
            <dd>{{ formatPara(esmmOnizleme.net) }}</dd>
          </div>
          <div>
            <dt>{{ t('eBelge.stopajTutar') }}</dt>
            <dd data-test="esmm-onizleme-stopaj">
              {{ formatPara(esmmOnizleme.stopaj) }}
            </dd>
          </div>
          <div>
            <dt>{{ t('eBelge.tahsilEdilecek') }}</dt>
            <dd data-test="esmm-onizleme-tahsil">
              {{ formatPara(esmmOnizleme.tahsil) }}
            </dd>
          </div>
        </dl>
      </div>

      <FormField
        :label="t('eBelge.aciklama')"
        input-id="esmm-aciklama"
      >
        <template #default="{ id }">
          <Textarea
            :id="id"
            v-model="esmmForm.aciklama"
            rows="2"
            auto-resize
            class="w-full"
            :placeholder="t('eBelge.aciklamaPlaceholder')"
            data-test="esmm-aciklama"
          />
        </template>
      </FormField>
      <p
        v-if="esmmFormHata.genel"
        class="alan-hata"
        role="alert"
        data-test="esmm-form-hata"
      >
        {{ esmmFormHata.genel }}
      </p>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          text
          data-test="esmm-form-vazgec"
          @click="esmmFormGorunur = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="esmmKaydediliyor"
          data-test="esmm-form-kaydet"
          @click="esmmKaydet"
        />
      </template>
    </AppDialog>

    <!-- ================= E-SMM DETAY ================= -->
    <AppDialog
      v-model:visible="esmmDetay.gorunur"
      :header="t('eBelge.esmmDetayBaslik')"
      size="lg"
      data-test="esmm-detay-dialog"
    >
      <div
        v-if="esmmDetay.yukleniyor"
        class="eb-durum"
      >
        <i
          class="pi pi-spin pi-spinner"
          aria-hidden="true"
        />
        <span>{{ t('common.loading') }}</span>
      </div>
      <div
        v-else-if="esmmDetay.hata"
        class="eb-hata"
        role="alert"
        data-test="esmm-detay-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ esmmDetay.hata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="esmmDetayAc(esmmDetay.esmm?.id)"
        />
      </div>
      <template v-else-if="esmmDetay.esmm">
        <div class="eb-detay-ust">
          <div class="eb-etiketler">
            <code class="eb-no">{{ esmmDetay.esmm.smmNo || '-' }}</code>
            <Tag
              :value="esmmDurumEtiketi(esmmDetay.esmm.durum)"
              :severity="esmmDurumSeverity(esmmDetay.esmm.durum)"
            />
          </div>
          <Button
            v-if="yazabilir && esmmDetay.esmm.durum === 'TASLAK'"
            :label="t('common.edit')"
            icon="pi pi-pencil"
            size="small"
            outlined
            data-test="esmm-detay-duzenle"
            @click="esmmDetayDuzenle"
          />
        </div>
        <h3 class="eb-alt-baslik">
          {{ t('eBelge.bilgiler') }}
        </h3>
        <dl class="eb-detay-grid">
          <div class="eb-detay-alan">
            <dt>{{ t('eBelge.musteri') }}</dt>
            <dd>{{ esmmDetay.esmm.musteriAd || '-' }}</dd>
          </div>
          <div class="eb-detay-alan">
            <dt>{{ t('eBelge.musteriVergiNo') }}</dt>
            <dd>{{ esmmDetay.esmm.musteriVergiNo || '-' }}</dd>
          </div>
          <div class="eb-detay-alan">
            <dt>{{ t('eBelge.tarih') }}</dt>
            <dd>{{ formatTarih(esmmDetay.esmm.tarih) }}</dd>
          </div>
          <div class="eb-detay-alan">
            <dt>{{ t('eBelge.gonderimTarihi') }}</dt>
            <dd>{{ formatTarihSaat(esmmDetay.esmm.gonderimTarihi) }}</dd>
          </div>
          <div
            v-if="esmmDetay.esmm.musteriAdres"
            class="eb-detay-alan eb-detay-alan--genis"
          >
            <dt>{{ t('eBelge.musteriAdres') }}</dt>
            <dd>{{ esmmDetay.esmm.musteriAdres }}</dd>
          </div>
          <div
            v-if="esmmDetay.esmm.aciklama"
            class="eb-detay-alan eb-detay-alan--genis"
          >
            <dt>{{ t('eBelge.aciklama') }}</dt>
            <dd>{{ esmmDetay.esmm.aciklama }}</dd>
          </div>
        </dl>

        <h3 class="eb-alt-baslik">
          {{ t('eBelge.kalemler') }}
        </h3>
        <div class="eb-tablo-alan">
          <table
            class="eb-tablo"
            data-test="esmm-kalem-tablosu"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('eBelge.kalemAciklama') }}
                </th>
                <th
                  scope="col"
                  class="eb-sayi"
                >
                  {{ t('eBelge.miktar') }}
                </th>
                <th
                  scope="col"
                  class="eb-sayi"
                >
                  {{ t('eBelge.birimFiyat') }}
                </th>
                <th
                  scope="col"
                  class="eb-sayi"
                >
                  {{ t('eBelge.satirTutari') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="(kalem, indeks) in esmmDetay.esmm.kalemler || []"
                :key="indeks"
              >
                <td>{{ kalem.aciklama || '-' }}</td>
                <td class="eb-sayi">
                  {{ formatSayi(kalem.miktar) }}
                </td>
                <td class="eb-sayi">
                  {{ formatPara(kalem.birimFiyat) }}
                </td>
                <td class="eb-sayi">
                  {{ formatPara(satirTutari(kalem)) }}
                </td>
              </tr>
            </tbody>
          </table>
        </div>

        <h3 class="eb-alt-baslik">
          {{ t('eBelge.hesaplar') }}
        </h3>
        <dl class="eb-onizleme-grid eb-onizleme-grid--detay">
          <div>
            <dt>{{ t('eBelge.brutTutar') }}</dt>
            <dd>{{ formatPara(esmmDetay.esmm.brutTutar) }}</dd>
          </div>
          <div>
            <dt>{{ t('eBelge.kdvTutari') }}</dt>
            <dd>{{ formatPara(esmmDetay.esmm.kdvTutar) }}</dd>
          </div>
          <div>
            <dt>{{ t('eBelge.netTutar') }}</dt>
            <dd>{{ formatPara(esmmDetay.esmm.netTutar) }}</dd>
          </div>
          <div>
            <dt>{{ t('eBelge.stopajTutar') }}</dt>
            <dd>{{ formatPara(esmmDetay.esmm.stopajTutar) }}</dd>
          </div>
          <div>
            <dt>{{ t('eBelge.tahsilEdilecek') }}</dt>
            <dd>{{ formatPara(esmmDetay.esmm.tahsilEdilecek) }}</dd>
          </div>
        </dl>

        <div
          v-if="esmmSonGonderim && esmmSonGonderim.durum === 'HATA'"
          class="eb-hata"
          role="alert"
          data-test="esmm-detay-hata-mesaji"
        >
          <i
            class="pi pi-exclamation-triangle"
            aria-hidden="true"
          />
          <span>{{ t('eBelge.hataMesaji') }}: {{ esmmSonGonderim.mesaj || '-' }}</span>
        </div>

        <h3 class="eb-alt-baslik">
          {{ t('eBelge.gonderimGecmisi') }}
        </h3>
        <p
          v-if="!esmmDetay.gonderimler.length"
          class="eb-not"
        >
          {{ t('eBelge.gonderimYok') }}
        </p>
        <div
          v-else
          class="eb-tablo-alan"
        >
          <table
            class="eb-tablo"
            data-test="esmm-gonderim-tablosu"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('eBelge.istekNo') }}
                </th>
                <th scope="col">
                  {{ t('eBelge.gonderimDurumu') }}
                </th>
                <th scope="col">
                  {{ t('eBelge.entegrator') }}
                </th>
                <th scope="col">
                  {{ t('eBelge.mesaj') }}
                </th>
                <th scope="col">
                  {{ t('eBelge.tarih') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="gonderim in esmmDetay.gonderimler"
                :key="gonderim.id || gonderim.istekNo"
              >
                <td>
                  <code class="eb-no">{{ gonderim.istekNo || '-' }}</code>
                </td>
                <td>
                  <Tag
                    :value="gonderimDurumEtiketi(gonderim.durum)"
                    :severity="gonderim.durum === 'BASARILI' ? 'success' : 'danger'"
                  />
                </td>
                <td>{{ gonderim.entegratorAdi || '-' }}</td>
                <td class="eb-hucre-mesaj">
                  {{ gonderim.mesaj || '-' }}
                </td>
                <td>{{ formatTarihSaat(gonderim.olusturmaTarihi) }}</td>
              </tr>
            </tbody>
          </table>
        </div>
      </template>
      <template #footer>
        <Button
          :label="t('common.close')"
          icon="pi pi-times"
          text
          data-test="esmm-detay-kapat"
          @click="esmmDetay.gorunur = false"
        />
        <template v-if="yazabilir && esmmDetay.esmm">
          <Button
            v-if="esmmDetay.esmm.durum === 'TASLAK'"
            :label="t('common.delete')"
            icon="pi pi-trash"
            severity="danger"
            outlined
            data-test="esmm-detay-sil"
            @click="esmmSilOnayAc(esmmDetay.esmm)"
          />
          <Button
            v-if="esmmDetay.esmm.durum === 'TASLAK'"
            :label="t('eBelge.iptalEt')"
            icon="pi pi-ban"
            severity="danger"
            text
            data-test="esmm-detay-iptal"
            @click="esmmIptalOnayAc(esmmDetay.esmm)"
          />
          <Button
            v-if="esmmDetay.esmm.durum === 'TASLAK'"
            :label="esmmGonderiliyor ? t('eBelge.gonderiliyor') : t('eBelge.gonder')"
            icon="pi pi-send"
            :loading="esmmGonderiliyor"
            data-test="esmm-gonder"
            @click="esmmGonderOnayAc(esmmDetay.esmm)"
          />
        </template>
      </template>
    </AppDialog>

    <!-- ================= ONAY DIALOG ================= -->
    <AppDialog
      v-model:visible="onay.gorunur"
      :header="onay.baslik"
      size="sm"
      data-test="eBelge-onay-dialog"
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
import ToggleSwitch from 'primevue/toggleswitch'
import { eBelgeAPI } from '../api/index.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { useAuthStore } from '../stores/authStore.js'
import { formatTarih, formatTarihSaat, formatPara, formatSayi, getLocalDateString } from '../utils/format.js'

const { t } = useI18n()
const toastBildirim = useToastBildirim()
const authStore = useAuthStore()

const yazabilir = computed(() => {
  try {
    return Boolean(authStore.isAdmin || authStore.hasPermission?.('EBELGE_WRITE'))
  } catch {
    return false
  }
})

const hataMetni = (hata, varsayilan) =>
  hata?.response?.data?.message || hata?.response?.data?.error || varsayilan
const sayiVeyaNull = (deger) => {
  if (deger === '' || deger === null || deger === undefined) return null
  const sayi = Number(deger)
  return Number.isFinite(sayi) ? sayi : null
}
const bosMetin = (deger) => String(deger ?? '').trim()
const olayDegeri = (olay) => (olay && typeof olay === 'object' && 'value' in olay ? olay.value : olay)
const tariheCevir = (deger) => {
  if (!deger) return null
  const d = deger instanceof Date ? deger : new Date(deger)
  return isNaN(d.getTime()) ? null : d
}

/* ------------------------- Sekmeler ------------------------- */
const sekmeler = [
  { id: 'edefter', labelKey: 'eBelge.tabEdefter', icon: 'pi pi-book' },
  { id: 'esmm', labelKey: 'eBelge.tabEsmm', icon: 'pi pi-receipt' },
  { id: 'ayarlar', labelKey: 'eBelge.tabAyarlar', icon: 'pi pi-cog' },
  { id: 'gonderimler', labelKey: 'eBelge.tabGonderimler', icon: 'pi pi-history' }
]
const aktifSekme = ref('edefter')

const sekmeSec = (id) => {
  aktifSekme.value = id
  if (id === 'edefter') edefterlerYukle()
  if (id === 'esmm') esmmlerYukle()
  if (id === 'ayarlar') ayarYukle()
  if (id === 'gonderimler') gonderimlerYukle()
}
const sekmeKaydir = (yon) => {
  const i = sekmeler.findIndex((s) => s.id === aktifSekme.value)
  const yeni = (i + yon + sekmeler.length) % sekmeler.length
  sekmeSec(sekmeler[yeni].id)
  requestAnimationFrame(() => {
    document.getElementById(`eBelge-tab-${sekmeler[yeni].id}`)?.focus?.()
  })
}

/* ------------------------- Ozet / KPI ------------------------- */
const ozet = ref(null)
const ozetYukleniyor = ref(false)
const ozetHata = ref('')

const ozetYukle = async () => {
  ozetYukleniyor.value = true
  ozetHata.value = ''
  try {
    const res = await eBelgeAPI.ozet()
    const veri = res?.data
    ozet.value = veri && typeof veri === 'object' && !Array.isArray(veri) ? veri : {}
  } catch (e) {
    ozetHata.value = hataMetni(e, t('eBelge.ozetHata'))
  } finally {
    ozetYukleniyor.value = false
  }
}

/* ------------------------- Etiketler ------------------------- */
const ayEtiketi = (ay) => {
  const sayi = Number(ay)
  if (!Number.isInteger(sayi) || sayi < 1 || sayi > 12) return '-'
  return t(`eBelge.ay${sayi}`)
}
const aySecenekleri = computed(() =>
  Array.from({ length: 12 }, (_, i) => ({ value: i + 1, label: ayEtiketi(i + 1) }))
)
const donemEtiketi = (yil, ay) => `${ayEtiketi(ay)} ${yil ?? '-'}`

const DEFTER_TURLERI = ['YEVMIYE', 'KEBIR', 'ENVANTER']
const defterTurEtiketi = (tur) =>
  ({
    YEVMIYE: t('eBelge.turYEVMIYE'),
    KEBIR: t('eBelge.turKEBIR'),
    ENVANTER: t('eBelge.turENVANTER')
  })[tur] || tur || '-'
const defterTurSecenekleri = computed(() =>
  DEFTER_TURLERI.map((tur) => ({ value: tur, label: defterTurEtiketi(tur) }))
)

const defterDurumEtiketi = (durum) =>
  ({
    TASLAK: t('eBelge.durumTASLAK'),
    GONDERILDI: t('eBelge.durumGONDERILDI'),
    IPTAL: t('eBelge.durumIPTAL')
  })[durum] || durum || '-'
const defterDurumSeverity = (durum) =>
  ({ TASLAK: 'warn', GONDERILDI: 'success', IPTAL: 'danger' })[durum] || 'secondary'
const edefterDurumFiltreSecenekleri = computed(() => [
  { value: '', label: t('eBelge.tumDurumlar') },
  { value: 'TASLAK', label: t('eBelge.durumTASLAK') },
  { value: 'GONDERILDI', label: t('eBelge.durumGONDERILDI') },
  { value: 'IPTAL', label: t('eBelge.durumIPTAL') }
])

const esmmDurumEtiketi = defterDurumEtiketi
const esmmDurumSeverity = (durum) =>
  ({ TASLAK: 'warn', GONDERILDI: 'success', IPTAL: 'danger' })[durum] || 'secondary'
const esmmDurumFiltreSecenekleri = computed(() => edefterDurumFiltreSecenekleri.value)

const gonderimDurumEtiketi = (durum) =>
  ({
    BASARILI: t('eBelge.gonderimBASARILI'),
    HATA: t('eBelge.gonderimHATA')
  })[durum] || durum || '-'
const belgeTuruEtiketi = (tur) =>
  ({
    EDEFTER: t('eBelge.belgeTuruEDEFTER'),
    ESMM: t('eBelge.belgeTuruESMM')
  })[tur] || tur || '-'
const belgeTuruFiltreSecenekleri = computed(() => [
  { value: '', label: t('eBelge.tumBelgeler') },
  { value: 'EDEFTER', label: t('eBelge.belgeTuruEDEFTER') },
  { value: 'ESMM', label: t('eBelge.belgeTuruESMM') }
])

/* ------------------------- e-Defter listesi ------------------------- */
const edefterler = ref([])
const edefterYukleniyor = ref(false)
const edefterHata = ref('')
const edefterFiltre = reactive({ durum: '', donemYil: '', q: '' })
const edefterSayfa = ref(0)
const edefterToplamSayfa = ref(0)
let edefterAramaZamanlayici = null

const mevcutYil = new Date().getFullYear()
const yilFiltreSecenekleri = computed(() => {
  const yillar = []
  for (let y = mevcutYil - 2; y <= mevcutYil + 2; y += 1) {
    yillar.push({ value: y, label: String(y) })
  }
  return [{ value: '', label: t('eBelge.tumYillar') }, ...yillar]
})

const edefterlerYukle = async () => {
  edefterYukleniyor.value = true
  edefterHata.value = ''
  try {
    const params = { sayfa: edefterSayfa.value, boyut: 20 }
    if (edefterFiltre.durum) params.durum = edefterFiltre.durum
    if (edefterFiltre.donemYil !== '' && edefterFiltre.donemYil != null) {
      params.donemYil = edefterFiltre.donemYil
    }
    if (bosMetin(edefterFiltre.q)) params.q = bosMetin(edefterFiltre.q)
    const res = await eBelgeAPI.edefterler(params)
    const veri = res?.data || {}
    edefterler.value = Array.isArray(veri.content) ? veri.content : []
    edefterToplamSayfa.value = Number(veri.totalPages) || 0
  } catch (e) {
    edefterHata.value = hataMetni(e, t('eBelge.edefterListHata'))
    edefterler.value = []
    edefterToplamSayfa.value = 0
  } finally {
    edefterYukleniyor.value = false
  }
}
const edefterFiltreDegisti = () => {
  edefterSayfa.value = 0
  edefterlerYukle()
}
const edefterFiltreTemizle = () => {
  edefterFiltre.durum = ''
  edefterFiltre.donemYil = ''
  edefterFiltre.q = ''
  edefterSayfa.value = 0
  edefterlerYukle()
}
const edefterSayfaDegistir = (yeni) => {
  if (yeni < 0 || (edefterToplamSayfa.value && yeni >= edefterToplamSayfa.value)) return
  edefterSayfa.value = yeni
  edefterlerYukle()
}
watch(
  () => edefterFiltre.q,
  () => {
    if (edefterAramaZamanlayici) clearTimeout(edefterAramaZamanlayici)
    edefterAramaZamanlayici = setTimeout(() => {
      edefterSayfa.value = 0
      edefterlerYukle()
    }, 350)
  }
)

/* ------------------------- Yeni e-Defter ------------------------- */
const edefterFormGorunur = ref(false)
const edefterKaydediliyor = ref(false)
const edefterFormHata = reactive({ donemYil: '', donemAy: '', genel: '' })
const bosEdefterForm = () => ({
  donemYil: new Date().getFullYear(),
  donemAy: new Date().getMonth() + 1,
  defterTuru: 'YEVMIYE',
  aciklama: ''
})
const edefterForm = reactive(bosEdefterForm())

const edefterYeniAc = () => {
  Object.assign(edefterForm, bosEdefterForm())
  edefterFormHata.donemYil = ''
  edefterFormHata.donemAy = ''
  edefterFormHata.genel = ''
  edefterFormGorunur.value = true
}
const edefterKaydet = async () => {
  if (edefterKaydediliyor.value) return
  edefterFormHata.donemYil = sayiVeyaNull(edefterForm.donemYil) != null ? '' : t('eBelge.donemYili')
  edefterFormHata.donemAy = sayiVeyaNull(edefterForm.donemAy) != null ? '' : t('eBelge.donemAyi')
  edefterFormHata.genel = ''
  if (edefterFormHata.donemYil || edefterFormHata.donemAy) return
  const govde = {
    donemYil: Number(edefterForm.donemYil),
    donemAy: Number(edefterForm.donemAy),
    defterTuru: edefterForm.defterTuru || 'YEVMIYE',
    aciklama: bosMetin(edefterForm.aciklama) || null
  }
  edefterKaydediliyor.value = true
  try {
    const res = await eBelgeAPI.edefterOlustur(govde)
    const veri = res?.data || {}
    edefterFormGorunur.value = false
    toastBildirim.basarili(t('eBelge.edefterOlusturuldu'))
    await Promise.allSettled([edefterlerYukle(), ozetYukle()])
    if (veri.edefter) {
      edefterDetayVerisiAyarla(veri)
      edefterDetay.gorunur = true
    }
  } catch (e) {
    const mesaj = hataMetni(e, t('eBelge.edefterOlusturmaHata'))
    edefterFormHata.genel = mesaj
    toastBildirim.hata(mesaj)
  } finally {
    edefterKaydediliyor.value = false
  }
}

/* ------------------------- e-Defter detay ------------------------- */
const edefterDetay = reactive({
  gorunur: false,
  yukleniyor: false,
  hata: '',
  edefter: null,
  gonderimler: []
})
const edefterGonderiliyor = ref(false)

const edefterDetayVerisiAyarla = (veri) => {
  edefterDetay.edefter = veri?.edefter || null
  edefterDetay.gonderimler = Array.isArray(veri?.gonderimler) ? veri.gonderimler : []
}
const edefterDetayAc = async (id) => {
  if (id == null) return
  edefterDetay.gorunur = true
  edefterDetay.yukleniyor = true
  edefterDetay.hata = ''
  try {
    const res = await eBelgeAPI.edefter(id)
    edefterDetayVerisiAyarla(res?.data || {})
  } catch (e) {
    edefterDetay.edefter = null
    edefterDetay.gonderimler = []
    edefterDetay.hata = hataMetni(e, t('eBelge.edefterDetayHata'))
  } finally {
    edefterDetay.yukleniyor = false
  }
}
const edefterSonGonderim = computed(() => {
  const liste = edefterDetay.gonderimler
  return liste.length ? liste[liste.length - 1] : null
})

/* ------------------------- Aciklama duzenle ------------------------- */
const aciklamaForm = reactive({ gorunur: false, aciklama: '', kaydediliyor: false, hata: '' })

const aciklamaDuzenleAc = () => {
  if (!edefterDetay.edefter?.id) return
  aciklamaForm.aciklama = edefterDetay.edefter.aciklama || ''
  aciklamaForm.hata = ''
  aciklamaForm.kaydediliyor = false
  aciklamaForm.gorunur = true
}
const aciklamaKaydet = async () => {
  if (aciklamaForm.kaydediliyor || !edefterDetay.edefter?.id) return
  aciklamaForm.kaydediliyor = true
  aciklamaForm.hata = ''
  try {
    const id = edefterDetay.edefter.id
    const res = await eBelgeAPI.edefterGuncelle(id, { aciklama: bosMetin(aciklamaForm.aciklama) || null })
    const veri = res?.data
    if (veri?.edefter) edefterDetay.edefter = veri.edefter
    else edefterDetay.edefter.aciklama = bosMetin(aciklamaForm.aciklama) || null
    aciklamaForm.gorunur = false
    toastBildirim.basarili(t('eBelge.edefterGuncellendi'))
    await Promise.allSettled([edefterDetayAc(id), edefterlerYukle()])
  } catch (e) {
    aciklamaForm.hata = hataMetni(e, t('eBelge.edefterGuncellemeHata'))
  } finally {
    aciklamaForm.kaydediliyor = false
  }
}

/* ------------------------- Onay dialogu ------------------------- */
const onay = reactive({ gorunur: false, baslik: '', mesaj: '', onayLabel: '', tehlikeli: false, islem: null })
const onayYukleniyor = ref(false)
const onayAc = ({ baslik, mesaj, onayLabel, tehlikeli = false, islem }) => {
  onay.baslik = baslik || t('common.onayla')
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
    const mesaj = e?.response ? hataMetni(e, t('eBelge.islemHatasi')) : e?.message || t('eBelge.islemHatasi')
    toastBildirim.hata(mesaj)
    onay.gorunur = false
  } finally {
    onayYukleniyor.value = false
  }
}

/* ------------------------- e-Defter aksiyonlar ------------------------- */
const edefterSilOnayAc = (defter) => {
  if (!defter?.id) return
  onayAc({
    baslik: t('eBelge.edefterSilBaslik'),
    mesaj: t('eBelge.edefterSilOnay'),
    onayLabel: t('common.delete'),
    tehlikeli: true,
    islem: async () => {
      try {
        await eBelgeAPI.edefterSil(defter.id)
      } catch (e) {
        throw new Error(hataMetni(e, t('eBelge.edefterSilmeHata')))
      }
      toastBildirim.basarili(t('eBelge.edefterSilindi'))
      if (edefterDetay.edefter?.id === defter.id) edefterDetay.gorunur = false
      await Promise.allSettled([edefterlerYukle(), ozetYukle()])
    }
  })
}
const edefterGonderOnayAc = (defter) => {
  if (!defter?.id) return
  onayAc({
    baslik: t('eBelge.edefterGonderBaslik'),
    mesaj: t('eBelge.edefterGonderOnay'),
    onayLabel: t('eBelge.gonder'),
    islem: async () => {
      edefterGonderiliyor.value = true
      try {
        await eBelgeAPI.edefterGonder(defter.id)
        toastBildirim.basarili(t('eBelge.edefterGonderildi'))
        await Promise.allSettled([edefterDetayAc(defter.id), edefterlerYukle(), ozetYukle()])
      } catch (e) {
        const mesaj = hataMetni(e, t('eBelge.edefterGondermeHata'))
        await Promise.allSettled([edefterDetayAc(defter.id), edefterlerYukle(), ozetYukle()])
        throw new Error(mesaj)
      } finally {
        edefterGonderiliyor.value = false
      }
    }
  })
}

/* ------------------------- e-SMM listesi ------------------------- */
const esmmler = ref([])
const esmmYukleniyor = ref(false)
const esmmHata = ref('')
const esmmFiltre = reactive({ durum: '', q: '' })
const esmmSayfa = ref(0)
const esmmToplamSayfa = ref(0)
let esmmAramaZamanlayici = null

const esmmlerYukle = async () => {
  esmmYukleniyor.value = true
  esmmHata.value = ''
  try {
    const params = { sayfa: esmmSayfa.value, boyut: 20 }
    if (esmmFiltre.durum) params.durum = esmmFiltre.durum
    if (bosMetin(esmmFiltre.q)) params.q = bosMetin(esmmFiltre.q)
    const res = await eBelgeAPI.esmmler(params)
    const veri = res?.data || {}
    esmmler.value = Array.isArray(veri.content) ? veri.content : []
    esmmToplamSayfa.value = Number(veri.totalPages) || 0
  } catch (e) {
    esmmHata.value = hataMetni(e, t('eBelge.esmmListHata'))
    esmmler.value = []
    esmmToplamSayfa.value = 0
  } finally {
    esmmYukleniyor.value = false
  }
}
const esmmFiltreDegisti = () => {
  esmmSayfa.value = 0
  esmmlerYukle()
}
const esmmFiltreTemizle = () => {
  esmmFiltre.durum = ''
  esmmFiltre.q = ''
  esmmSayfa.value = 0
  esmmlerYukle()
}
const esmmSayfaDegistir = (yeni) => {
  if (yeni < 0 || (esmmToplamSayfa.value && yeni >= esmmToplamSayfa.value)) return
  esmmSayfa.value = yeni
  esmmlerYukle()
}
watch(
  () => esmmFiltre.q,
  () => {
    if (esmmAramaZamanlayici) clearTimeout(esmmAramaZamanlayici)
    esmmAramaZamanlayici = setTimeout(() => {
      esmmSayfa.value = 0
      esmmlerYukle()
    }, 350)
  }
)

/* ------------------------- Cariler ------------------------- */
const cariler = ref([])
let cariAramaZamanlayici = null

const carileriYukle = async (q = '') => {
  try {
    const params = {}
    if (bosMetin(q)) params.q = bosMetin(q)
    const res = await eBelgeAPI.cariler(params)
    cariler.value = Array.isArray(res?.data) ? res.data : []
  } catch {
    cariler.value = []
  }
}
const cariSecenekleri = computed(() =>
  cariler.value.map((c) => ({ value: c.id, label: c.ad || String(c.id) }))
)
const esmmCariFiltrele = (olay) => {
  const q = typeof olay === 'string' ? olay : olay?.value ?? ''
  if (cariAramaZamanlayici) clearTimeout(cariAramaZamanlayici)
  cariAramaZamanlayici = setTimeout(() => carileriYukle(q), 300)
}
const esmmMusteriSecildi = (olay) => {
  const deger = olayDegeri(olay)
  const cari = cariler.value.find((c) => c.id === deger)
  if (!cari) return
  esmmForm.musteriAd = cari.ad || ''
  esmmForm.musteriVergiNo = cari.vergiNo || ''
}

/* ------------------------- e-SMM form ------------------------- */
const esmmFormGorunur = ref(false)
const esmmKaydediliyor = ref(false)
const esmmFormHata = reactive({ musteriAdi: '', kalemler: '', genel: '' })
const bosKalem = () => ({ aciklama: '', miktar: 1, birimFiyat: null })
const bosEsmmForm = () => ({
  id: null,
  musteriCariId: null,
  musteriAd: '',
  musteriVergiNo: '',
  musteriAdres: '',
  tarih: new Date(),
  kdvOrani: 20,
  stopajOrani: 0,
  aciklama: '',
  kalemler: [bosKalem()]
})
const esmmForm = reactive(bosEsmmForm())

const kdvOraniSecenekleri = computed(() => [
  { value: 0, label: '0' },
  { value: 1, label: '1' },
  { value: 10, label: '10' },
  { value: 20, label: '20' }
])

const satirTutari = (kalem) => {
  const miktar = Number(kalem?.miktar) || 0
  const fiyat = Number(kalem?.birimFiyat) || 0
  return miktar * fiyat
}
const esmmOnizleme = computed(() => {
  const brut = esmmForm.kalemler.reduce((toplam, kalem) => toplam + satirTutari(kalem), 0)
  const kdv = (brut * (Number(esmmForm.kdvOrani) || 0)) / 100
  const net = brut + kdv
  const stopaj = (brut * (Number(esmmForm.stopajOrani) || 0)) / 100
  const tahsil = net - stopaj
  return { brut, kdv, net, stopaj, tahsil }
})

const kalemEkle = () => {
  esmmForm.kalemler.push(bosKalem())
}
const kalemKaldir = (indeks) => {
  if (esmmForm.kalemler.length <= 1) {
    esmmForm.kalemler.splice(0, 1, bosKalem())
    return
  }
  esmmForm.kalemler.splice(indeks, 1)
}

const esmmYeniAc = async () => {
  Object.assign(esmmForm, bosEsmmForm())
  esmmFormHata.musteriAdi = ''
  esmmFormHata.kalemler = ''
  esmmFormHata.genel = ''
  esmmFormGorunur.value = true
  if (!cariler.value.length) await carileriYukle()
}
const esmmDuzenleAc = async (smm) => {
  if (!smm?.id) return
  esmmFormHata.musteriAdi = ''
  esmmFormHata.kalemler = ''
  esmmFormHata.genel = ''
  let kaynak = smm
  try {
    const res = await eBelgeAPI.esmm(smm.id)
    if (res?.data?.esmm) kaynak = res.data.esmm
  } catch {
    kaynak = smm
  }
  const kalemler = Array.isArray(kaynak.kalemler) && kaynak.kalemler.length
    ? kaynak.kalemler.map((k) => ({
        aciklama: k.aciklama || '',
        miktar: k.miktar ?? 1,
        birimFiyat: k.birimFiyat ?? null
      }))
    : [bosKalem()]
  Object.assign(esmmForm, {
    id: kaynak.id,
    musteriCariId: kaynak.musteriCariId ?? null,
    musteriAd: kaynak.musteriAd || '',
    musteriVergiNo: kaynak.musteriVergiNo || '',
    musteriAdres: kaynak.musteriAdres || '',
    tarih: tariheCevir(kaynak.tarih) || new Date(),
    kdvOrani: kaynak.kdvOrani != null ? Number(kaynak.kdvOrani) : 20,
    stopajOrani: kaynak.stopajOrani != null ? Number(kaynak.stopajOrani) : 0,
    aciklama: kaynak.aciklama || '',
    kalemler
  })
  esmmFormGorunur.value = true
  if (!cariler.value.length) await carileriYukle()
}

const esmmKaydet = async () => {
  if (esmmKaydediliyor.value) return
  esmmFormHata.musteriAdi = bosMetin(esmmForm.musteriAd) ? '' : t('eBelge.musteriAdiZorunlu')
  const gecerliKalemler = esmmForm.kalemler
    .filter((k) => bosMetin(k.aciklama) && Number(k.miktar) > 0 && sayiVeyaNull(k.birimFiyat) != null)
    .map((k) => ({
      aciklama: bosMetin(k.aciklama),
      miktar: Number(k.miktar),
      birimFiyat: Number(k.birimFiyat)
    }))
  esmmFormHata.kalemler = gecerliKalemler.length ? '' : t('eBelge.kalemZorunlu')
  esmmFormHata.genel = ''
  if (esmmFormHata.musteriAdi || esmmFormHata.kalemler) return
  const govde = {
    musteriCariId: esmmForm.musteriCariId ?? null,
    musteriAd: bosMetin(esmmForm.musteriAd),
    musteriVergiNo: bosMetin(esmmForm.musteriVergiNo) || null,
    musteriAdres: bosMetin(esmmForm.musteriAdres) || null,
    tarih: getLocalDateString(esmmForm.tarih) || null,
    kalemler: gecerliKalemler,
    kdvOrani: Number(esmmForm.kdvOrani) || 0,
    stopajOrani: Number(esmmForm.stopajOrani) || 0,
    aciklama: bosMetin(esmmForm.aciklama) || null
  }
  esmmKaydediliyor.value = true
  try {
    const duzenleme = Boolean(esmmForm.id)
    const res = duzenleme
      ? await eBelgeAPI.esmmGuncelle(esmmForm.id, govde)
      : await eBelgeAPI.esmmOlustur(govde)
    const veri = res?.data || {}
    esmmFormGorunur.value = false
    toastBildirim.basarili(t(duzenleme ? 'eBelge.esmmGuncellendi' : 'eBelge.esmmOlusturuldu'))
    await Promise.allSettled([esmmlerYukle(), ozetYukle()])
    if (veri.esmm) {
      esmmDetayVerisiAyarla(veri)
      esmmDetay.gorunur = true
    }
  } catch (e) {
    const mesaj = hataMetni(e, t(esmmForm.id ? 'eBelge.esmmGuncellemeHata' : 'eBelge.esmmOlusturmaHata'))
    esmmFormHata.genel = mesaj
    toastBildirim.hata(mesaj)
  } finally {
    esmmKaydediliyor.value = false
  }
}

/* ------------------------- e-SMM detay ------------------------- */
const esmmDetay = reactive({
  gorunur: false,
  yukleniyor: false,
  hata: '',
  esmm: null,
  gonderimler: []
})
const esmmGonderiliyor = ref(false)

const esmmDetayVerisiAyarla = (veri) => {
  esmmDetay.esmm = veri?.esmm || null
  esmmDetay.gonderimler = Array.isArray(veri?.gonderimler) ? veri.gonderimler : []
}
const esmmDetayAc = async (id) => {
  if (id == null) return
  esmmDetay.gorunur = true
  esmmDetay.yukleniyor = true
  esmmDetay.hata = ''
  try {
    const res = await eBelgeAPI.esmm(id)
    esmmDetayVerisiAyarla(res?.data || {})
  } catch (e) {
    esmmDetay.esmm = null
    esmmDetay.gonderimler = []
    esmmDetay.hata = hataMetni(e, t('eBelge.esmmDetayHata'))
  } finally {
    esmmDetay.yukleniyor = false
  }
}
const esmmSonGonderim = computed(() => {
  const liste = esmmDetay.gonderimler
  return liste.length ? liste[liste.length - 1] : null
})
const esmmDetayDuzenle = () => {
  const smm = esmmDetay.esmm
  if (!smm) return
  esmmDetay.gorunur = false
  esmmDuzenleAc(smm)
}
const esmmSilOnayAc = (smm) => {
  if (!smm?.id) return
  onayAc({
    baslik: t('eBelge.esmmSilBaslik'),
    mesaj: t('eBelge.esmmSilOnay'),
    onayLabel: t('common.delete'),
    tehlikeli: true,
    islem: async () => {
      try {
        await eBelgeAPI.esmmSil(smm.id)
      } catch (e) {
        throw new Error(hataMetni(e, t('eBelge.esmmSilmeHata')))
      }
      toastBildirim.basarili(t('eBelge.esmmSilindi'))
      if (esmmDetay.esmm?.id === smm.id) esmmDetay.gorunur = false
      await Promise.allSettled([esmmlerYukle(), ozetYukle()])
    }
  })
}
const esmmGonderOnayAc = (smm) => {
  if (!smm?.id) return
  onayAc({
    baslik: t('eBelge.esmmGonderBaslik'),
    mesaj: t('eBelge.esmmGonderOnay'),
    onayLabel: t('eBelge.gonder'),
    islem: async () => {
      esmmGonderiliyor.value = true
      try {
        await eBelgeAPI.esmmGonder(smm.id)
        toastBildirim.basarili(t('eBelge.esmmGonderildi'))
        await Promise.allSettled([esmmDetayAc(smm.id), esmmlerYukle(), ozetYukle()])
      } catch (e) {
        const mesaj = hataMetni(e, t('eBelge.esmmGondermeHata'))
        await Promise.allSettled([esmmDetayAc(smm.id), esmmlerYukle(), ozetYukle()])
        throw new Error(mesaj)
      } finally {
        esmmGonderiliyor.value = false
      }
    }
  })
}
const esmmIptalOnayAc = (smm) => {
  if (!smm?.id) return
  onayAc({
    baslik: t('eBelge.esmmIptalBaslik'),
    mesaj: t('eBelge.esmmIptalOnay'),
    onayLabel: t('eBelge.iptalEt'),
    tehlikeli: true,
    islem: async () => {
      try {
        const res = await eBelgeAPI.esmmDurumGuncelle(smm.id, { durum: 'IPTAL' })
        if (res?.data?.esmm) esmmDetayVerisiAyarla(res.data)
      } catch (e) {
        const mesaj = hataMetni(e, t('eBelge.esmmIptalHata'))
        await Promise.allSettled([esmmDetayAc(smm.id), esmmlerYukle(), ozetYukle()])
        throw new Error(mesaj)
      }
      toastBildirim.basarili(t('eBelge.esmmIptalEdildi'))
      await Promise.allSettled([esmmDetayAc(smm.id), esmmlerYukle(), ozetYukle()])
    }
  })
}

/* ------------------------- Entegrator ayarlari ------------------------- */
const ayar = ref(null)
const ayarHata = ref('')
const ayarKaydediliyor = ref(false)
const ayarForm = reactive({
  entegratorAdi: '',
  apiUrl: '',
  apiAnahtar: '',
  apiAnahtarTemizle: false,
  ortam: 'TEST',
  aktif: true
})
const ortamSecenekleri = computed(() => [
  { value: 'TEST', label: t('eBelge.ortamTEST') },
  { value: 'CANLI', label: t('eBelge.ortamCANLI') }
])
const ayarAnahtarPlaceholder = computed(() =>
  ayar.value?.apiAnahtarTanimli
    ? t('eBelge.apiAnahtarMevcut', { maske: ayar.value.apiAnahtarMaskeli || '••••' })
    : t('eBelge.apiAnahtarPlaceholder')
)
const ayarUygula = (veri) => {
  const kayit = veri && typeof veri === 'object' && !Array.isArray(veri) ? veri : {}
  ayar.value = kayit
  ayarForm.entegratorAdi = kayit.entegratorAdi || ''
  ayarForm.apiUrl = kayit.apiUrl || ''
  ayarForm.apiAnahtar = ''
  ayarForm.apiAnahtarTemizle = false
  ayarForm.ortam = kayit.ortam || 'TEST'
  ayarForm.aktif = kayit.aktif !== false
}
const ayarYukle = async () => {
  ayarHata.value = ''
  try {
    const res = await eBelgeAPI.ayar()
    ayarUygula(res?.data)
  } catch (e) {
    ayarHata.value = hataMetni(e, t('eBelge.ayarYuklemeHata'))
  }
}
const ayarKaydet = async () => {
  if (ayarKaydediliyor.value) return
  ayarKaydediliyor.value = true
  ayarHata.value = ''
  const govde = {
    entegratorAdi: bosMetin(ayarForm.entegratorAdi) || null,
    apiUrl: bosMetin(ayarForm.apiUrl) || null,
    ortam: ayarForm.ortam || 'TEST',
    aktif: Boolean(ayarForm.aktif)
  }
  const anahtar = bosMetin(ayarForm.apiAnahtar)
  if (anahtar) govde.apiAnahtar = anahtar
  if (ayarForm.apiAnahtarTemizle) govde.apiAnahtarTemizle = true
  try {
    const res = await eBelgeAPI.ayarGuncelle(govde)
    ayarUygula(res?.data)
    toastBildirim.basarili(t('eBelge.ayarKaydedildi'))
    await ozetYukle()
  } catch (e) {
    const mesaj = hataMetni(e, t('eBelge.ayarKaydetmeHata'))
    ayarHata.value = mesaj
    toastBildirim.hata(mesaj)
  } finally {
    ayarKaydediliyor.value = false
  }
}

/* ------------------------- Gonderim gecmisi ------------------------- */
const gonderimler = ref([])
const gonderimYukleniyor = ref(false)
const gonderimHata = ref('')
const gonderimFiltre = reactive({ belgeTuru: '' })
const gonderimSayfa = ref(0)
const gonderimToplamSayfa = ref(0)

const gonderimlerYukle = async () => {
  gonderimYukleniyor.value = true
  gonderimHata.value = ''
  try {
    const params = { sayfa: gonderimSayfa.value, boyut: 20 }
    if (gonderimFiltre.belgeTuru) params.belgeTuru = gonderimFiltre.belgeTuru
    const res = await eBelgeAPI.gonderimler(params)
    const veri = res?.data || {}
    gonderimler.value = Array.isArray(veri.content) ? veri.content : []
    gonderimToplamSayfa.value = Number(veri.totalPages) || 0
  } catch (e) {
    gonderimHata.value = hataMetni(e, t('eBelge.gonderimListHata'))
    gonderimler.value = []
    gonderimToplamSayfa.value = 0
  } finally {
    gonderimYukleniyor.value = false
  }
}
const gonderimFiltreDegisti = () => {
  gonderimSayfa.value = 0
  gonderimlerYukle()
}
const gonderimSayfaDegistir = (yeni) => {
  if (yeni < 0 || (gonderimToplamSayfa.value && yeni >= gonderimToplamSayfa.value)) return
  gonderimSayfa.value = yeni
  gonderimlerYukle()
}

/* ------------------------- Yasam dongusu ------------------------- */
onMounted(() => {
  ozetYukle()
  edefterlerYukle()
  ayarYukle()
})
onUnmounted(() => {
  if (edefterAramaZamanlayici) clearTimeout(edefterAramaZamanlayici)
  if (esmmAramaZamanlayici) clearTimeout(esmmAramaZamanlayici)
  if (cariAramaZamanlayici) clearTimeout(cariAramaZamanlayici)
})
</script>

<style scoped>
.eb-sayfa {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
  min-width: 0;
}
.eb-sekmeler {
  display: flex;
  gap: var(--space-1);
  border-bottom: 1px solid var(--border);
  overflow-x: auto;
}
.eb-sekme {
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
.eb-sekme:hover {
  color: var(--text-primary);
}
.eb-sekme--aktif {
  color: var(--accent-text);
  border-bottom-color: var(--accent);
  font-weight: var(--weight-semibold);
}
.eb-sekme:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.eb-panel {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  min-width: 0;
}
.eb-kpi-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: var(--space-3);
}
.eb-filtreler {
  display: grid;
  gap: var(--space-3);
  align-items: end;
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
}
.eb-filtreler--edefter {
  grid-template-columns: minmax(180px, 1fr) minmax(140px, 180px) minmax(120px, 150px) auto;
}
.eb-filtreler--esmm {
  grid-template-columns: minmax(180px, 1fr) minmax(140px, 180px) auto;
}
.eb-filtreler--gonderim {
  grid-template-columns: minmax(160px, 220px) auto;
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
.eb-hata {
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
.eb-hata span {
  flex: 1 1 200px;
  min-width: 0;
  overflow-wrap: anywhere;
}
.eb-uyari {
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
.eb-uyari span {
  flex: 1 1 220px;
  min-width: 0;
  overflow-wrap: anywhere;
}
.eb-not {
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
.eb-iskelet {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.eb-tablo-alan {
  overflow-x: auto;
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
}
.eb-tablo {
  width: 100%;
  border-collapse: collapse;
  font-size: var(--font-sm);
}
.eb-tablo th,
.eb-tablo td {
  padding: var(--space-2) var(--space-3);
  border-bottom: 1px solid var(--border);
  text-align: left;
  vertical-align: middle;
}
.eb-tablo tbody tr:last-child > td {
  border-bottom: 0;
}
.eb-tablo thead th {
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  color: var(--text-muted);
  white-space: nowrap;
}
.eb-sayi {
  text-align: right;
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}
.eb-no {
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
.eb-satir-aksiyon {
  display: flex;
  align-items: center;
  gap: var(--space-1);
  flex-wrap: wrap;
}
.eb-hucre-mesaj {
  max-width: 260px;
  overflow-wrap: anywhere;
  color: var(--text-secondary);
}
.eb-sayfalama {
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
.eb-durum {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-4);
  color: var(--text-secondary);
  font-size: var(--font-sm);
}
.eb-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  padding: var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
  min-width: 0;
}
.eb-kart-baslik {
  margin: 0;
  font-size: var(--font-lg);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
}
.eb-kart-aksiyon {
  display: flex;
  justify-content: flex-end;
  gap: var(--space-2);
}
.eb-ayar-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.4fr) minmax(0, 1fr);
  gap: var(--space-4);
  align-items: start;
}
.eb-switch-alan {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  min-height: var(--dokunma-hedef);
  font-size: var(--font-sm);
  color: var(--text-secondary);
}
.eb-switch-alan--alt {
  align-self: end;
}
.eb-detay-ust {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.eb-etiketler {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
}
.eb-detay-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-3);
  margin: 0;
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
}
.eb-detay-alan {
  min-width: 0;
}
.eb-detay-alan--genis {
  grid-column: 1 / -1;
}
.eb-detay-alan dt {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.eb-detay-alan dd {
  margin: var(--space-1) 0 0;
  font-size: var(--font-sm);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.eb-alt-baslik {
  margin: var(--space-2) 0 0;
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
}
.eb-yanit {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
}
.eb-json {
  margin: 0;
  max-height: 180px;
  overflow: auto;
  padding: var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-muted);
  color: var(--text-secondary);
  font-size: var(--font-xs);
  line-height: 1.5;
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}
.eb-kalem-ust {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.eb-kalem-ust .eb-alt-baslik {
  margin-top: 0;
}
.eb-kalem {
  display: grid;
  grid-template-columns: minmax(140px, 1.4fr) minmax(80px, 0.7fr) minmax(100px, 0.8fr) minmax(110px, 0.9fr) auto;
  gap: var(--space-2);
  align-items: end;
  padding: var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
}
.eb-kalem :deep(.form-field) {
  margin-bottom: 0;
}
.eb-kalem-tutar {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-height: var(--dokunma-hedef);
  justify-content: center;
}
.eb-kalem-etiket {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.eb-onizleme {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
}
.eb-onizleme .eb-alt-baslik {
  margin-top: 0;
}
.eb-onizleme-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(120px, 1fr));
  gap: var(--space-3);
  margin: 0;
}
.eb-onizleme-grid--detay {
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
}
.eb-onizleme-grid dt {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.eb-onizleme-grid dd {
  margin: var(--space-1) 0 0;
  font-size: var(--font-sm);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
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
  .eb-filtreler--edefter {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .eb-ayar-grid {
    grid-template-columns: 1fr;
  }
  .eb-kalem {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
@media (max-width: 640px) {
  .eb-kpi-grid,
  .eb-filtreler--edefter,
  .eb-filtreler--esmm,
  .eb-filtreler--gonderim,
  .eb-kalem,
  .form-iki-kolon,
  .eb-detay-grid {
    grid-template-columns: 1fr;
  }
  .eb-filtreler .filtre-alan--temizle {
    justify-self: start;
  }
  .eb-satir-aksiyon :deep(.p-button) {
    min-height: var(--dokunma-hedef);
  }
}
@media (prefers-reduced-motion: reduce) {
  .eb-sekme {
    transition: none;
  }
}
</style>
