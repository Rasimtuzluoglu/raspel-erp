<template>
  <div class="oa-sayfa">
    <PageHeader
      :title="t('ozelAlanlar.title')"
      :description="t('ozelAlanlar.subtitle')"
      icon="pi pi-list"
    >
      <template #actions>
        <div class="oa-varlik-secim">
          <label
            class="filtre-etiket"
            for="ozel-alan-varlik-turu"
          >{{ t('ozelAlanlar.varlikTuru') }}</label>
          <Select
            v-model="seciliVarlikTuru"
            input-id="ozel-alan-varlik-turu"
            :options="varlikSecenekleri"
            option-label="label"
            option-value="value"
            :aria-label="t('ozelAlanlar.varlikTuru')"
            :loading="varlikTurleriYukleniyor"
            class="oa-varlik-select"
            data-test="ozel-alan-varlik-turu"
            @change="varlikTuruDegisti"
          />
        </div>
      </template>
    </PageHeader>

    <!-- Sekmeler -->
    <div
      class="oa-sekmeler"
      role="tablist"
      :aria-label="t('ozelAlanlar.title')"
    >
      <button
        v-for="sekme in sekmeler"
        :id="`ozel-alan-tab-${sekme.id}`"
        :key="sekme.id"
        type="button"
        role="tab"
        class="oa-sekme"
        :class="{ 'oa-sekme--aktif': aktifSekme === sekme.id }"
        :aria-selected="aktifSekme === sekme.id ? 'true' : 'false'"
        :aria-controls="`ozel-alan-panel-${sekme.id}`"
        :tabindex="aktifSekme === sekme.id ? 0 : -1"
        :data-test="`ozel-alan-tab-${sekme.id}`"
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
      class="oa-hata"
      role="alert"
      data-test="ozel-alan-ozet-hata"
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
      class="oa-kpi-grid"
      aria-hidden="true"
    >
      <div
        v-for="i in 4"
        :key="i"
      >
        <SkeletonLoader height="86px" />
      </div>
    </div>
    <div
      v-else
      class="oa-kpi-grid"
      data-test="ozel-alan-kpi"
    >
      <KpiKart
        :baslik="t('ozelAlanlar.kpiAlan')"
        :deger="ozet?.alanSayisi ?? 0"
        icon="pi pi-list"
        ton="vurgu"
        :para-birimi="false"
        data-test="kpi-alan"
      >
        <template #alt>
          {{ t('ozelAlanlar.kpiVarlikTuruAlt', { sayi: ozet?.varlikTuruSayisi ?? 0 }) }}
        </template>
      </KpiKart>
      <KpiKart
        :baslik="t('ozelAlanlar.kpiAktifAlan')"
        :deger="ozet?.aktifAlan ?? 0"
        icon="pi pi-check-circle"
        ton="basari"
        :para-birimi="false"
        data-test="kpi-aktif-alan"
      />
      <KpiKart
        :baslik="t('ozelAlanlar.kpiDeger')"
        :deger="ozet?.degerSayisi ?? 0"
        icon="pi pi-database"
        ton="bilgi"
        :para-birimi="false"
        data-test="kpi-deger"
      />
      <KpiKart
        :baslik="t('ozelAlanlar.kpiFormDuzeni')"
        :deger="ozet?.formDuzeniSayisi ?? 0"
        icon="pi pi-table"
        ton="bilgi"
        :para-birimi="false"
        data-test="kpi-form-duzeni"
      />
    </div>

    <!-- ================= ALANLAR ================= -->
    <section
      v-if="aktifSekme === 'alanlar'"
      id="ozel-alan-panel-alanlar"
      class="oa-panel"
      role="tabpanel"
      aria-labelledby="ozel-alan-tab-alanlar"
    >
      <div class="oa-filtreler oa-filtreler--iki">
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="alan-filtre-arama"
          >{{ t('ozelAlanlar.filtreAra') }}</label>
          <span class="filtre-girdi">
            <i
              class="pi pi-search"
              aria-hidden="true"
            />
            <InputText
              id="alan-filtre-arama"
              v-model="alanFiltre.q"
              class="w-full"
              :placeholder="t('ozelAlanlar.alanAraPlaceholder')"
              data-test="alan-filtre-arama"
            />
          </span>
        </div>
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="alan-filtre-aktif"
          >{{ t('ozelAlanlar.alanDurumFiltre') }}</label>
          <Select
            v-model="alanFiltre.aktif"
            input-id="alan-filtre-aktif"
            :options="alanDurumSecenekleri"
            option-label="label"
            option-value="value"
            :aria-label="t('ozelAlanlar.alanDurumFiltre')"
            class="w-full"
            data-test="alan-filtre-aktif"
            @change="alanlariYukle"
          />
        </div>
        <div class="filtre-alan filtre-alan--temizle">
          <Button
            v-if="yazabilir"
            :label="t('ozelAlanlar.yeniAlan')"
            icon="pi pi-plus"
            data-test="ozel-alan-yeni"
            @click="alanYeniAc"
          />
        </div>
      </div>

      <div
        v-if="alanHata"
        class="oa-hata"
        role="alert"
        data-test="alan-list-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ alanHata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="alanlariYukle"
        />
      </div>
      <div
        v-else-if="alanYukleniyor && !alanlar.length"
        class="oa-iskelet"
        aria-hidden="true"
      >
        <SkeletonLoader
          v-for="i in 3"
          :key="i"
          :count="1"
          height="96px"
        />
      </div>
      <EmptyState
        v-else-if="!alanlar.length"
        yuzey
        icon="pi pi-list"
        :message="t('ozelAlanlar.alanListeBos')"
        :sub-message="t('ozelAlanlar.alanListeBosAlt')"
        data-test="ozel-alan-liste-bos"
      />
      <ul
        v-else
        class="oa-liste"
        data-test="ozel-alan-listesi"
      >
        <li
          v-for="alan in alanlar"
          :key="alan.id"
          class="oa-kart"
          :data-test="`ozel-alan-satir-${alan.id}`"
        >
          <div class="oa-kart-ust">
            <div class="oa-kart-baslik">
              <strong class="oa-ad">{{ alan.etiket || '-' }}</strong>
              <code class="oa-kod">{{ alan.alanKodu }}</code>
            </div>
            <div class="oa-etiketler">
              <Tag
                :value="alanTipiEtiketi(alan.alanTipi)"
                severity="info"
              />
              <Tag
                v-if="alan.zorunlu"
                :value="t('ozelAlanlar.zorunlu')"
                severity="warn"
              />
              <Tag
                :value="alan.aktif ? t('ozelAlanlar.filtreAktif') : t('ozelAlanlar.filtrePasif')"
                :severity="alan.aktif ? 'success' : 'secondary'"
              />
            </div>
          </div>
          <div class="oa-kart-meta">
            <span class="oa-meta">
              <i
                class="pi pi-sort-numeric-up-alt"
                aria-hidden="true"
              />
              {{ t('ozelAlanlar.siraDegeri', { sira: alan.sira ?? 0 }) }}
            </span>
            <span
              v-if="alan.secenekler?.length"
              class="oa-meta"
            >
              <i
                class="pi pi-list"
                aria-hidden="true"
              />
              {{ t('ozelAlanlar.secenekSayisi', { sayi: alan.secenekler.length }) }}:
              {{ alan.secenekler.slice(0, 3).join(', ') }}<template v-if="alan.secenekler.length > 3">…</template>
            </span>
            <span
              v-if="alan.varsayilanDeger"
              class="oa-meta"
            >
              <i
                class="pi pi-check-circle"
                aria-hidden="true"
              />
              {{ t('ozelAlanlar.varsayilanDeger') }}: {{ alan.varsayilanDeger }}
            </span>
          </div>
          <div
            v-if="yazabilir"
            class="oa-kart-aksiyonlar"
          >
            <Button
              :label="t('common.edit')"
              icon="pi pi-pencil"
              size="small"
              outlined
              :data-test="`ozel-alan-duzenle-${alan.id}`"
              @click="alanDuzenleAc(alan)"
            />
            <Button
              :label="t('common.delete')"
              icon="pi pi-trash"
              size="small"
              text
              severity="danger"
              :data-test="`ozel-alan-sil-${alan.id}`"
              @click="alanSilOnayAc(alan)"
            />
          </div>
        </li>
      </ul>
    </section>

    <!-- ================= FORM DUZENI ================= -->
    <section
      v-else-if="aktifSekme === 'formDuzeni'"
      id="ozel-alan-panel-formDuzeni"
      class="oa-panel"
      role="tabpanel"
      aria-labelledby="ozel-alan-tab-formDuzeni"
    >
      <div
        v-if="formDuzeniYuklemeHata"
        class="oa-hata"
        role="alert"
        data-test="form-duzeni-yukleme-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ formDuzeniYuklemeHata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="formDuzeniYukle"
        />
      </div>
      <div
        v-else-if="formDuzeniYukleniyor"
        class="oa-iskelet"
        aria-hidden="true"
      >
        <SkeletonLoader
          :count="1"
          height="120px"
        />
        <SkeletonLoader
          :count="1"
          height="180px"
        />
      </div>
      <template v-else>
        <div
          v-if="formDuzeni.varsayilan"
          class="oa-bilgi"
          role="status"
          data-test="form-duzeni-varsayilan-not"
        >
          <i
            class="pi pi-info-circle"
            aria-hidden="true"
          />
          <span>{{ t('ozelAlanlar.formDuzeniVarsayilanNot') }}</span>
        </div>

        <div class="oa-form-arac">
          <Button
            v-if="yazabilir"
            :label="t('ozelAlanlar.formDuzeniKaydet')"
            icon="pi pi-check"
            :loading="formDuzeniKaydediliyor"
            data-test="form-duzeni-kaydet"
            @click="formDuzeniKaydet"
          />
          <Button
            v-if="yazabilir"
            :label="t('ozelAlanlar.formDuzeniVarsayilanaDon')"
            icon="pi pi-replay"
            outlined
            data-test="form-duzeni-sifirla"
            @click="formDuzeniSifirlaOnayAc"
          />
        </div>

        <div
          v-if="formDuzeniDogrulama"
          class="oa-hata"
          role="alert"
          data-test="form-duzeni-dogrulama-hata"
        >
          <i
            class="pi pi-exclamation-triangle"
            aria-hidden="true"
          />
          <span>{{ formDuzeniDogrulama }}</span>
        </div>

        <div class="oa-form-yerlesim">
          <aside class="oa-kullanilabilir">
            <h2 class="oa-bolum-baslik">
              {{ t('ozelAlanlar.kullanilabilirAlanlar') }}
            </h2>
            <div
              v-if="!aktifFormAlanlari.length"
              class="oa-not"
              data-test="form-kullanilabilir-bos"
            >
              {{ t('ozelAlanlar.kullanilabilirAlanYok') }}
            </div>
            <ul
              v-else
              class="oa-kullanilabilir-liste"
              data-test="kullanilabilir-alanlar"
            >
              <li
                v-for="alan in aktifFormAlanlari"
                :key="alan.alanKodu"
                class="oa-kullanilabilir-oge"
              >
                <span class="oa-kullanilabilir-metin">
                  <strong>{{ alan.etiket || alan.alanKodu }}</strong>
                  <code class="oa-kod">{{ alan.alanKodu }}</code>
                </span>
                <Button
                  v-if="yazabilir"
                  icon="pi pi-plus"
                  size="small"
                  outlined
                  :aria-label="t('ozelAlanlar.kullanilabilirAlanaEkle', { ad: alan.etiket || alan.alanKodu })"
                  :disabled="alanKullaniliyor(alan.alanKodu)"
                  :data-test="`kullanilabilir-alan-ekle-${alan.alanKodu}`"
                  @click="alanHizliEkle(alan.alanKodu)"
                />
              </li>
            </ul>
          </aside>

          <div class="oa-bolumler">
            <div class="oa-bolumler-ust">
              <h2 class="oa-bolum-baslik">
                {{ t('ozelAlanlar.formDuzeniBolumler') }}
              </h2>
              <Button
                v-if="yazabilir"
                :label="t('ozelAlanlar.bolumEkle')"
                icon="pi pi-plus"
                size="small"
                outlined
                data-test="form-bolum-ekle"
                @click="bolumEkle"
              />
            </div>
            <div
              v-if="!formBolumler.length"
              class="oa-not"
              data-test="form-bolum-yok"
            >
              {{ t('ozelAlanlar.formDuzeniHataBolumYok') }}
            </div>
            <article
              v-for="(bolum, bIndex) in formBolumler"
              :key="bIndex"
              class="oa-bolum-kart"
              :data-test="`form-bolum-${bIndex}`"
            >
              <div class="oa-bolum-kart-ust">
                <FormField :label="t('ozelAlanlar.bolumBaslik')">
                  <template #default="{ id }">
                    <InputText
                      :id="id"
                      v-model="bolum.baslik"
                      class="w-full"
                      :placeholder="t('ozelAlanlar.bolumBaslikPlaceholder')"
                      :data-test="`form-bolum-baslik-${bIndex}`"
                    />
                  </template>
                </FormField>
                <Button
                  v-if="yazabilir"
                  :label="t('ozelAlanlar.bolumSil')"
                  icon="pi pi-trash"
                  severity="danger"
                  text
                  size="small"
                  :data-test="`form-bolum-sil-${bIndex}`"
                  @click="bolumSil(bIndex)"
                />
              </div>

              <ul
                v-if="bolum.alanKodlari.length"
                class="oa-bolum-alanlar"
              >
                <li
                  v-for="(kod, aIndex) in bolum.alanKodlari"
                  :key="kod"
                  class="oa-bolum-alan"
                  :data-test="`form-bolum-alan-${bIndex}-${kod}`"
                >
                  <span class="oa-bolum-alan-metin">
                    <strong>{{ alanEtiketiBul(kod) }}</strong>
                    <code class="oa-kod">{{ kod }}</code>
                  </span>
                  <div
                    v-if="yazabilir"
                    class="oa-bolum-alan-aksiyon"
                  >
                    <Button
                      icon="pi pi-arrow-up"
                      size="small"
                      text
                      :aria-label="t('ozelAlanlar.alaniYukariTasi')"
                      :disabled="aIndex === 0"
                      :data-test="`form-alan-yukari-${bIndex}-${aIndex}`"
                      @click="alanTasi(bIndex, aIndex, -1)"
                    />
                    <Button
                      icon="pi pi-arrow-down"
                      size="small"
                      text
                      :aria-label="t('ozelAlanlar.alaniAsagiTasi')"
                      :disabled="aIndex === bolum.alanKodlari.length - 1"
                      :data-test="`form-alan-asagi-${bIndex}-${aIndex}`"
                      @click="alanTasi(bIndex, aIndex, 1)"
                    />
                    <Button
                      icon="pi pi-times"
                      size="small"
                      text
                      severity="danger"
                      :aria-label="t('ozelAlanlar.alaniKaldir')"
                      :data-test="`form-alan-kaldir-${bIndex}-${aIndex}`"
                      @click="bolumdenAlanKaldir(bIndex, aIndex)"
                    />
                  </div>
                </li>
              </ul>
              <div
                v-else
                class="oa-not"
              >
                {{ t('ozelAlanlar.formDuzeniHataAlanYok') }}
              </div>

              <div
                v-if="yazabilir"
                class="oa-bolum-ekle-satir"
              >
                <Select
                  v-model="bolum.yeni"
                  :options="bolumeEklenebilirAlanlar()"
                  option-label="label"
                  option-value="value"
                  :placeholder="t('ozelAlanlar.bolumeAlanEkle')"
                  :aria-label="t('ozelAlanlar.bolumeAlanEkle')"
                  :disabled="!bolumeEklenebilirAlanlar().length"
                  class="w-full"
                  :data-test="`form-bolum-secim-${bIndex}`"
                />
                <Button
                  :label="t('ozelAlanlar.alanEkle')"
                  icon="pi pi-plus"
                  size="small"
                  outlined
                  :disabled="!bolum.yeni"
                  :data-test="`form-bolum-alan-ekle-${bIndex}`"
                  @click="bolumeAlanEkle(bIndex)"
                />
              </div>
            </article>
          </div>
        </div>
      </template>
    </section>

    <!-- ================= DEGERLER ================= -->
    <section
      v-else
      id="ozel-alan-panel-degerler"
      class="oa-panel"
      role="tabpanel"
      aria-labelledby="ozel-alan-tab-degerler"
    >
      <div class="oa-filtreler oa-filtreler--deger">
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="deger-kayit-id"
          >{{ t('ozelAlanlar.degerKayitId') }}</label>
          <InputText
            id="deger-kayit-id"
            v-model="degerKayitId"
            class="w-full"
            :placeholder="t('ozelAlanlar.degerKayitIdPlaceholder')"
            data-test="deger-kayit-id"
            @keydown.enter.prevent="degerleriGetir"
          />
        </div>
        <div class="filtre-alan filtre-alan--temizle">
          <Button
            :label="t('ozelAlanlar.degerGetir')"
            icon="pi pi-search"
            :disabled="!degerKayitIdGecerli"
            :loading="degerlerYukleniyor"
            data-test="deger-getir"
            @click="degerleriGetir"
          />
        </div>
      </div>

      <div
        v-if="degerHata"
        class="oa-hata"
        role="alert"
        data-test="deger-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ degerHata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="degerleriGetir"
        />
      </div>
      <div
        v-else-if="degerYuklendi && !degerAlanlari.length"
        class="oa-not"
        role="status"
        data-test="deger-alan-yok"
      >
        {{ t('ozelAlanlar.degerAlanYok') }}
      </div>
      <form
        v-else-if="degerAlanlari.length"
        class="oa-deger-form"
        novalidate
        data-test="deger-form"
        @submit.prevent="degerleriKaydet"
      >
        <h2 class="oa-bolum-baslik">
          {{ t('ozelAlanlar.degerKayitId') }}: {{ degerKayitId }}
        </h2>
        <div class="form-grid">
          <FormField
            v-for="alan in degerAlanlari"
            :key="alan.alanId || alan.alanKodu"
            :label="alan.etiket || alan.alanKodu"
            :required="Boolean(alan.zorunlu)"
            :hint="dogrulamaIpucu(alan)"
          >
            <template #default="{ id, etiketId }">
              <InputText
                v-if="metinInputTipleri.includes(alan.alanTipi)"
                :id="id"
                v-model="degerModel[alan.alanKodu]"
                class="w-full"
                :type="inputTipi(alan.alanTipi)"
                :step="alan.alanTipi === 'SAYI' ? 'any' : undefined"
                :aria-labelledby="etiketId"
                :data-test="`deger-${alan.alanKodu}`"
              />
              <Textarea
                v-else-if="alan.alanTipi === 'METIN_UZUN'"
                :id="id"
                v-model="degerModel[alan.alanKodu]"
                rows="3"
                class="w-full"
                :aria-labelledby="etiketId"
                :data-test="`deger-${alan.alanKodu}`"
              />
              <ToggleSwitch
                v-else-if="alan.alanTipi === 'BOOLEAN'"
                v-model="degerModel[alan.alanKodu]"
                :input-id="id"
                :aria-labelledby="etiketId"
                :data-test="`deger-${alan.alanKodu}`"
              />
              <Select
                v-else-if="alan.alanTipi === 'SECIM'"
                v-model="degerModel[alan.alanKodu]"
                :input-id="id"
                :options="alan.secenekler || []"
                :placeholder="t('ozelAlanlar.seciniz')"
                :aria-labelledby="etiketId"
                class="w-full"
                :data-test="`deger-${alan.alanKodu}`"
              />
              <div
                v-else-if="alan.alanTipi === 'COKLU_SECIM'"
                class="oa-checkbox-grup"
                role="group"
                :aria-labelledby="etiketId"
              >
                <label
                  v-for="secenek in (alan.secenekler || [])"
                  :key="secenek"
                  class="oa-checkbox-oge"
                >
                  <input
                    v-model="degerModel[alan.alanKodu]"
                    type="checkbox"
                    :value="secenek"
                    :data-test="`deger-${alan.alanKodu}-${secenek}`"
                  >
                  <span>{{ secenek }}</span>
                </label>
                <span
                  v-if="!(alan.secenekler || []).length"
                  class="oa-not"
                >-</span>
              </div>
              <InputText
                v-else
                :id="id"
                v-model="degerModel[alan.alanKodu]"
                class="w-full"
                :aria-labelledby="etiketId"
                :data-test="`deger-${alan.alanKodu}`"
              />
            </template>
          </FormField>
        </div>
        <div class="oa-deger-aksiyonlar">
          <Button
            type="submit"
            :label="t('ozelAlanlar.degerKaydet')"
            icon="pi pi-check"
            :loading="degerlerKaydediliyor"
            data-test="deger-kaydet"
            @click="degerleriKaydet"
          />
        </div>
      </form>
    </section>

    <!-- ================= ALAN FORM DIALOG ================= -->
    <AppDialog
      v-model:visible="alanFormGorunur"
      :header="alanForm.id ? t('ozelAlanlar.alanDuzenleBaslik') : t('ozelAlanlar.yeniAlanBaslik')"
      size="lg"
      data-test="ozel-alan-form-dialog"
    >
      <form
        class="form-grid"
        novalidate
        data-test="ozel-alan-form"
        @submit.prevent="alanKaydet"
      >
        <FormField
          :label="t('ozelAlanlar.etiket')"
          :required="true"
          :error="alanFormHata.etiket"
        >
          <template #default="{ id, hataId, hatali }">
            <InputText
              :id="id"
              v-model="alanForm.etiket"
              class="w-full"
              :invalid="hatali"
              :aria-describedby="hatali ? hataId : undefined"
              data-test="alan-etiket"
            />
          </template>
        </FormField>
        <FormField
          :label="t('ozelAlanlar.alanKodu')"
          :required="true"
          :hint="t('ozelAlanlar.alanKoduIpuclari')"
          :error="alanFormHata.alanKodu"
        >
          <template #default="{ id, hataId, hatali }">
            <InputText
              :id="id"
              v-model="alanForm.alanKodu"
              class="w-full"
              :disabled="Boolean(alanForm.id)"
              :invalid="hatali"
              :aria-describedby="hatali ? hataId : undefined"
              data-test="alan-kodu"
              @input="alanKoduElleDegisti = true"
            />
          </template>
        </FormField>
        <div class="form-iki-kolon">
          <FormField
            :label="t('ozelAlanlar.alanTipi')"
            :required="true"
          >
            <template #default="{ id, etiketId }">
              <Select
                v-model="alanForm.alanTipi"
                :input-id="id"
                :options="alanTipiSecenekleri"
                option-label="label"
                option-value="value"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="alan-tipi"
              />
            </template>
          </FormField>
          <FormField :label="t('ozelAlanlar.sira')">
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="alanForm.sira"
                type="number"
                class="w-full"
                data-test="alan-sira"
              />
            </template>
          </FormField>
        </div>
        <div class="oa-switch-satir">
          <ToggleSwitch
            v-model="alanForm.zorunlu"
            input-id="alan-zorunlu"
            data-test="alan-zorunlu"
          />
          <label for="alan-zorunlu">{{ t('ozelAlanlar.zorunlu') }}</label>
        </div>
        <FormField
          :label="t('ozelAlanlar.varsayilanDeger')"
          :hint="t('ozelAlanlar.varsayilanDegerIpuclari')"
        >
          <template #default="{ id }">
            <InputText
              :id="id"
              v-model="alanForm.varsayilanDeger"
              class="w-full"
              data-test="alan-varsayilan-deger"
            />
          </template>
        </FormField>

        <div
          v-if="secimTipiMi"
          class="oa-secenek-alani"
        >
          <div class="oa-secenek-ust">
            <span class="filtre-etiket">{{ t('ozelAlanlar.secenekler') }}</span>
            <Button
              :label="t('ozelAlanlar.secenekEkle')"
              icon="pi pi-plus"
              size="small"
              outlined
              data-test="alan-secenek-ekle"
              @click="secenekEkle"
            />
          </div>
          <div
            v-for="(_, sIndex) in alanForm.secenekler"
            :key="sIndex"
            class="oa-secenek-satir"
          >
            <InputText
              v-model="alanForm.secenekler[sIndex]"
              class="w-full"
              :placeholder="t('ozelAlanlar.secenekPlaceholder')"
              :aria-label="t('ozelAlanlar.secenekPlaceholder')"
              :data-test="`alan-secenek-${sIndex}`"
            />
            <Button
              icon="pi pi-times"
              size="small"
              text
              severity="danger"
              :aria-label="t('ozelAlanlar.secenekSil')"
              :data-test="`alan-secenek-sil-${sIndex}`"
              @click="secenekSil(sIndex)"
            />
          </div>
          <p
            v-if="alanFormHata.secenekler"
            class="alan-hata"
            role="alert"
            data-test="alan-secenek-hata"
          >
            {{ alanFormHata.secenekler }}
          </p>
        </div>

        <fieldset class="oa-dogrulama-alani">
          <legend class="filtre-etiket">
            {{ t('ozelAlanlar.dogrulama') }}
          </legend>
          <p class="oa-ipucu">
            {{ t('ozelAlanlar.dogrulamaIpuclari') }}
          </p>
          <div class="form-iki-kolon">
            <FormField :label="t('ozelAlanlar.dogrulamaMin')">
              <template #default="{ id }">
                <InputText
                  :id="id"
                  v-model="alanForm.dogrulamaMin"
                  type="number"
                  class="w-full"
                  data-test="alan-dogrulama-min"
                />
              </template>
            </FormField>
            <FormField :label="t('ozelAlanlar.dogrulamaMax')">
              <template #default="{ id }">
                <InputText
                  :id="id"
                  v-model="alanForm.dogrulamaMax"
                  type="number"
                  class="w-full"
                  data-test="alan-dogrulama-max"
                />
              </template>
            </FormField>
          </div>
          <FormField :label="t('ozelAlanlar.dogrulamaRegex')">
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="alanForm.dogrulamaRegex"
                class="w-full"
                data-test="alan-dogrulama-regex"
              />
            </template>
          </FormField>
        </fieldset>

        <div class="oa-switch-satir">
          <ToggleSwitch
            v-model="alanForm.aktif"
            input-id="alan-aktif"
            data-test="alan-aktif"
          />
          <label for="alan-aktif">{{ t('ozelAlanlar.aktif') }}</label>
        </div>

        <p
          v-if="alanFormHata.genel"
          class="alan-hata"
          role="alert"
          data-test="alan-form-hata"
        >
          {{ alanFormHata.genel }}
        </p>
      </form>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="ozel-alan-form-vazgec"
          @click="alanFormGorunur = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="alanKaydediliyor"
          data-test="ozel-alan-kaydet"
          @click="alanKaydet"
        />
      </template>
    </AppDialog>

    <!-- ================= ONAY DIALOG ================= -->
    <AppDialog
      v-model:visible="onay.gorunur"
      :header="onay.baslik"
      size="sm"
      data-test="ozel-alan-onay-dialog"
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
import ToggleSwitch from 'primevue/toggleswitch'
import { ozelAlanlarAPI } from '../api/index.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { useAuthStore } from '../stores/authStore.js'

const { t } = useI18n()
const toastBildirim = useToastBildirim()
const authStore = useAuthStore()

const yazabilir = computed(() => {
  try {
    return Boolean(authStore.isAdmin || authStore.hasPermission?.('OZEL_ALAN_WRITE'))
  } catch {
    return false
  }
})

const VARLIK_TURLERI = ['CARI', 'STOK', 'FATURA', 'PERSONEL', 'PROJE', 'SIPARIS', 'GOREV']
const ALAN_TIPLERI = [
  'METIN',
  'METIN_UZUN',
  'SAYI',
  'TARIH',
  'TARIH_SAAT',
  'BOOLEAN',
  'SECIM',
  'COKLU_SECIM',
  'EPOSTA',
  'TELEFON',
  'URL'
]
const SECIM_TIPLERI = ['SECIM', 'COKLU_SECIM']
const metinInputTipleri = ['METIN', 'SAYI', 'TARIH', 'TARIH_SAAT', 'EPOSTA', 'TELEFON', 'URL']

const hataMetni = (hata, varsayilan) =>
  hata?.response?.data?.message || hata?.response?.data?.error || varsayilan
const bosMetin = (deger) => String(deger ?? '').trim()
const sayiVeyaNull = (deger) => {
  if (deger === '' || deger === null || deger === undefined) return null
  const sayi = Number(deger)
  return Number.isFinite(sayi) ? sayi : null
}

const TR_SLUG_MAP = {
  '\u00e7': 'c',
  '\u00c7': 'c',
  '\u011f': 'g',
  '\u011e': 'g',
  '\u0131': 'i',
  I: 'i',
  '\u0130': 'i',
  '\u00f6': 'o',
  '\u00d6': 'o',
  '\u015f': 's',
  '\u015e': 's',
  '\u00fc': 'u',
  '\u00dc': 'u',
  '\u00e2': 'a',
  '\u00ee': 'i',
  '\u00fb': 'u'
}
const slugUret = (metin) =>
  String(metin ?? '')
    .split('')
    .map((ch) => TR_SLUG_MAP[ch] ?? ch)
    .join('')
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, '_')
    .replace(/^_+/, '')
    .replace(/^[^a-z]+/, '')
    .replace(/_+$/, '')

/* ------------------------- Etiketler ------------------------- */
const varlikTurEtiketi = (kod, yedek) =>
  ({
    CARI: t('ozelAlanlar.varlikCARI'),
    STOK: t('ozelAlanlar.varlikSTOK'),
    FATURA: t('ozelAlanlar.varlikFATURA'),
    PERSONEL: t('ozelAlanlar.varlikPERSONEL'),
    PROJE: t('ozelAlanlar.varlikPROJE'),
    SIPARIS: t('ozelAlanlar.varlikSIPARIS'),
    GOREV: t('ozelAlanlar.varlikGOREV')
  })[kod] || yedek || kod || '-'

const alanTipiEtiketi = (tip) =>
  ({
    METIN: t('ozelAlanlar.tipMETIN'),
    METIN_UZUN: t('ozelAlanlar.tipMETIN_UZUN'),
    SAYI: t('ozelAlanlar.tipSAYI'),
    TARIH: t('ozelAlanlar.tipTARIH'),
    TARIH_SAAT: t('ozelAlanlar.tipTARIH_SAAT'),
    BOOLEAN: t('ozelAlanlar.tipBOOLEAN'),
    SECIM: t('ozelAlanlar.tipSECIM'),
    COKLU_SECIM: t('ozelAlanlar.tipCOKLU_SECIM'),
    EPOSTA: t('ozelAlanlar.tipEPOSTA'),
    TELEFON: t('ozelAlanlar.tipTELEFON'),
    URL: t('ozelAlanlar.tipURL')
  })[tip] || tip || '-'

const alanTipiSecenekleri = computed(() =>
  ALAN_TIPLERI.map((tip) => ({ value: tip, label: alanTipiEtiketi(tip) }))
)

const alanDurumSecenekleri = computed(() => [
  { value: '', label: t('ozelAlanlar.filtreTumu') },
  { value: 'true', label: t('ozelAlanlar.filtreAktif') },
  { value: 'false', label: t('ozelAlanlar.filtrePasif') }
])

/* ------------------------- Varlik turu + KPI ------------------------- */
const varlikTurleri = ref([])
const varlikTurleriYukleniyor = ref(false)
const seciliVarlikTuru = ref('CARI')
const varlikSecenekleri = computed(() => {
  const kaynak = varlikTurleri.value.length
    ? varlikTurleri.value
    : VARLIK_TURLERI.map((kod) => ({ kod, ad: kod }))
  return kaynak.map((v) => ({ value: v.kod, label: varlikTurEtiketi(v.kod, v.ad) }))
})

const varlikTurleriniYukle = async () => {
  varlikTurleriYukleniyor.value = true
  try {
    const res = await ozelAlanlarAPI.varlikTurleri()
    const liste = Array.isArray(res?.data) ? res.data : []
    if (liste.length) {
      varlikTurleri.value = liste
      if (!liste.some((v) => v.kod === seciliVarlikTuru.value)) {
        seciliVarlikTuru.value = liste[0].kod
        if (aktifSekme.value === 'alanlar') alanlariYukle()
      }
    }
  } catch (e) {
    toastBildirim.hata(hataMetni(e, t('ozelAlanlar.varlikTurleriHata')))
  } finally {
    varlikTurleriYukleniyor.value = false
  }
}

const ozet = ref(null)
const ozetYukleniyor = ref(false)
const ozetHata = ref('')
const ozetYukle = async () => {
  ozetYukleniyor.value = true
  ozetHata.value = ''
  try {
    const res = await ozelAlanlarAPI.ozet()
    ozet.value = res?.data || {}
  } catch (e) {
    ozetHata.value = hataMetni(e, t('ozelAlanlar.ozetHata'))
  } finally {
    ozetYukleniyor.value = false
  }
}

/* ------------------------- Sekmeler ------------------------- */
const sekmeler = [
  { id: 'alanlar', labelKey: 'ozelAlanlar.tabAlanlar', icon: 'pi pi-list' },
  { id: 'formDuzeni', labelKey: 'ozelAlanlar.tabFormDuzeni', icon: 'pi pi-table' },
  { id: 'degerler', labelKey: 'ozelAlanlar.tabDegerler', icon: 'pi pi-database' }
]
const aktifSekme = ref('alanlar')

const sekmeSec = (id) => {
  aktifSekme.value = id
  if (id === 'alanlar') alanlariYukle()
  if (id === 'formDuzeni') {
    formAlanlariniYukle()
    formDuzeniYukle()
  }
}
const sekmeKaydir = (yon) => {
  const i = sekmeler.findIndex((s) => s.id === aktifSekme.value)
  const yeni = (i + yon + sekmeler.length) % sekmeler.length
  sekmeSec(sekmeler[yeni].id)
  requestAnimationFrame(() => {
    document.getElementById(`ozel-alan-tab-${sekmeler[yeni].id}`)?.focus?.()
  })
}

const varlikTuruDegisti = () => {
  alanFiltre.q = ''
  alanFiltre.aktif = ''
  sifirlaDegerler()
  if (aktifSekme.value === 'formDuzeni') {
    formAlanlariniYukle()
    formDuzeniYukle()
  } else if (aktifSekme.value === 'alanlar') {
    alanlariYukle()
  }
}

/* ------------------------- Onay dialogu ------------------------- */
const onay = reactive({
  gorunur: false,
  baslik: '',
  mesaj: '',
  onayLabel: '',
  tehlikeli: false,
  hataYedek: '',
  islem: null
})
const onayYukleniyor = ref(false)
const onayAc = ({ baslik, mesaj, onayLabel, tehlikeli = false, hataYedek = '', islem }) => {
  onay.baslik = baslik || t('ozelAlanlar.onayBaslik')
  onay.mesaj = mesaj
  onay.onayLabel = onayLabel || t('common.onayla')
  onay.tehlikeli = tehlikeli
  onay.hataYedek = hataYedek || ''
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
    const mesaj = e?.response
      ? hataMetni(e, onay.hataYedek || t('ozelAlanlar.islemHatasi'))
      : e?.message || onay.hataYedek || t('ozelAlanlar.islemHatasi')
    toastBildirim.hata(mesaj)
    onay.gorunur = false
  } finally {
    onayYukleniyor.value = false
  }
}

/* ------------------------- Alan listesi ------------------------- */
const alanlar = ref([])
const alanYukleniyor = ref(false)
const alanHata = ref('')
const alanFiltre = reactive({ q: '', aktif: '' })
let aramaZamanlayici = null

const alanlariYukle = async () => {
  alanYukleniyor.value = true
  alanHata.value = ''
  try {
    const params = { varlikTuru: seciliVarlikTuru.value }
    if (bosMetin(alanFiltre.q)) params.q = bosMetin(alanFiltre.q)
    if (alanFiltre.aktif !== '') params.aktif = alanFiltre.aktif
    const res = await ozelAlanlarAPI.alanlar(params)
    alanlar.value = Array.isArray(res?.data) ? res.data : []
  } catch (e) {
    alanHata.value = hataMetni(e, t('ozelAlanlar.alanListHata'))
    alanlar.value = []
  } finally {
    alanYukleniyor.value = false
  }
}
watch(
  () => alanFiltre.q,
  () => {
    if (aramaZamanlayici) clearTimeout(aramaZamanlayici)
    aramaZamanlayici = setTimeout(() => alanlariYukle(), 350)
  }
)
onUnmounted(() => {
  if (aramaZamanlayici) clearTimeout(aramaZamanlayici)
})

/* ------------------------- Alan form ------------------------- */
const alanFormGorunur = ref(false)
const alanKaydediliyor = ref(false)
const alanFormHata = reactive({ etiket: '', alanKodu: '', secenekler: '', genel: '' })
const bosAlanForm = () => ({
  id: null,
  etiket: '',
  alanKodu: '',
  alanTipi: 'METIN',
  zorunlu: false,
  varsayilanDeger: '',
  secenekler: [''],
  dogrulamaMin: '',
  dogrulamaMax: '',
  dogrulamaRegex: '',
  sira: '0',
  aktif: true
})
const alanForm = reactive(bosAlanForm())
let alanKoduElleDegisti = false

const secimTipiMi = computed(() => SECIM_TIPLERI.includes(alanForm.alanTipi))

watch(
  () => alanForm.etiket,
  (yeni) => {
    if (alanForm.id || alanKoduElleDegisti) return
    alanForm.alanKodu = slugUret(yeni)
  }
)

const alanFormHatalariTemizle = () => {
  alanFormHata.etiket = ''
  alanFormHata.alanKodu = ''
  alanFormHata.secenekler = ''
  alanFormHata.genel = ''
}

const alanYeniAc = () => {
  Object.assign(alanForm, bosAlanForm())
  alanKoduElleDegisti = false
  alanFormHatalariTemizle()
  alanFormGorunur.value = true
}

const alanDuzenleAc = (alan) => {
  Object.assign(alanForm, bosAlanForm())
  alanForm.id = alan.id
  alanForm.etiket = alan.etiket || ''
  alanForm.alanKodu = alan.alanKodu || ''
  alanForm.alanTipi = alan.alanTipi || 'METIN'
  alanForm.zorunlu = Boolean(alan.zorunlu)
  alanForm.varsayilanDeger = alan.varsayilanDeger ?? ''
  alanForm.secenekler = Array.isArray(alan.secenekler) && alan.secenekler.length
    ? alan.secenekler.map((s) => String(s))
    : ['']
  const dogrulama = alan.dogrulama || {}
  alanForm.dogrulamaMin = dogrulama.min != null ? String(dogrulama.min) : ''
  alanForm.dogrulamaMax = dogrulama.max != null ? String(dogrulama.max) : ''
  alanForm.dogrulamaRegex = dogrulama.regex || ''
  alanForm.sira = alan.sira != null ? String(alan.sira) : '0'
  alanForm.aktif = alan.aktif !== false
  alanKoduElleDegisti = true
  alanFormHatalariTemizle()
  alanFormGorunur.value = true
}

const secenekEkle = () => {
  alanForm.secenekler.push('')
}
const secenekSil = (index) => {
  alanForm.secenekler.splice(index, 1)
}

const alanKaydet = async () => {
  if (alanKaydediliyor.value) return
  alanFormHatalariTemizle()
  const etiket = bosMetin(alanForm.etiket)
  const alanKodu = bosMetin(alanForm.alanKodu)
  let gecerli = true
  if (!etiket) {
    alanFormHata.etiket = t('ozelAlanlar.etiketGerekli')
    gecerli = false
  }
  if (!alanKodu) {
    alanFormHata.alanKodu = t('ozelAlanlar.alanKoduGerekli')
    gecerli = false
  } else if (!/^[a-z][a-z0-9_]*$/.test(alanKodu)) {
    alanFormHata.alanKodu = t('ozelAlanlar.alanKoduGecersiz')
    gecerli = false
  }
  const temizSecenekler = alanForm.secenekler
    .map((s) => String(s ?? '').trim())
    .filter(Boolean)
  if (secimTipiMi.value && !temizSecenekler.length) {
    alanFormHata.secenekler = t('ozelAlanlar.secenekGerekli')
    gecerli = false
  }
  if (!gecerli) return

  const dogrulama = {}
  const min = sayiVeyaNull(alanForm.dogrulamaMin)
  const max = sayiVeyaNull(alanForm.dogrulamaMax)
  if (min !== null) dogrulama.min = min
  if (max !== null) dogrulama.max = max
  if (bosMetin(alanForm.dogrulamaRegex)) dogrulama.regex = bosMetin(alanForm.dogrulamaRegex)

  const payload = {
    varlikTuru: seciliVarlikTuru.value,
    alanKodu,
    etiket,
    alanTipi: alanForm.alanTipi,
    zorunlu: Boolean(alanForm.zorunlu),
    varsayilanDeger: bosMetin(alanForm.varsayilanDeger) || null,
    secenekler: secimTipiMi.value ? temizSecenekler : null,
    dogrulama: Object.keys(dogrulama).length ? dogrulama : null,
    sira: sayiVeyaNull(alanForm.sira) ?? 0,
    aktif: Boolean(alanForm.aktif)
  }

  alanKaydediliyor.value = true
  try {
    if (alanForm.id) {
      await ozelAlanlarAPI.alanGuncelle(alanForm.id, payload)
      toastBildirim.basarili(t('ozelAlanlar.alanGuncellendi'))
    } else {
      await ozelAlanlarAPI.alanOlustur(payload)
      toastBildirim.basarili(t('ozelAlanlar.alanOlusturuldu'))
    }
    alanFormGorunur.value = false
    await Promise.all([alanlariYukle(), ozetYukle()])
  } catch (e) {
    const mesaj = hataMetni(e, t('ozelAlanlar.alanKaydetHata'))
    alanFormHata.genel = mesaj
    toastBildirim.hata(mesaj)
  } finally {
    alanKaydediliyor.value = false
  }
}

const alanSilOnayAc = (alan) => {
  onayAc({
    baslik: t('ozelAlanlar.onayBaslik'),
    mesaj: t('ozelAlanlar.alanSilOnay', { ad: alan.etiket || alan.alanKodu }),
    onayLabel: t('common.delete'),
    tehlikeli: true,
    hataYedek: t('ozelAlanlar.alanSilHata'),
    islem: async () => {
      await ozelAlanlarAPI.alanSil(alan.id)
      toastBildirim.basarili(t('ozelAlanlar.alanSilindi'))
      await Promise.all([alanlariYukle(), ozetYukle()])
    }
  })
}

/* ------------------------- Form duzeni ------------------------- */
const formDuzeni = reactive({ varlikTuru: '', bolumler: [], varsayilan: true })
const formBolumler = ref([])
const formAlanlari = ref([])
const formDuzeniYukleniyor = ref(false)
const formDuzeniYuklemeHata = ref('')
const formDuzeniKaydediliyor = ref(false)
const formDuzeniDogrulama = ref('')

const aktifFormAlanlari = computed(() => formAlanlari.value)

const formDuzeniUygula = (veri) => {
  formDuzeni.varlikTuru = veri?.varlikTuru || seciliVarlikTuru.value
  formDuzeni.varsayilan = veri?.varsayilan !== false
  const bolumler = Array.isArray(veri?.bolumler) ? veri.bolumler : []
  formBolumler.value = bolumler.map((b) => ({
    baslik: b?.baslik || '',
    alanKodlari: Array.isArray(b?.alanKodlari) ? b.alanKodlari.map((k) => String(k)) : [],
    yeni: ''
  }))
}

const formDuzeniYukle = async () => {
  formDuzeniYukleniyor.value = true
  formDuzeniYuklemeHata.value = ''
  formDuzeniDogrulama.value = ''
  try {
    const res = await ozelAlanlarAPI.formDuzeni({ varlikTuru: seciliVarlikTuru.value })
    formDuzeniUygula(res?.data || {})
  } catch (e) {
    formDuzeniYuklemeHata.value = hataMetni(e, t('ozelAlanlar.formDuzeniHata'))
  } finally {
    formDuzeniYukleniyor.value = false
  }
}

const formAlanlariniYukle = async () => {
  try {
    const res = await ozelAlanlarAPI.alanlar({ varlikTuru: seciliVarlikTuru.value })
    const liste = Array.isArray(res?.data) ? res.data : []
    formAlanlari.value = liste.filter((a) => a.aktif !== false)
  } catch {
    formAlanlari.value = []
  }
}

const alanEtiketiBul = (kod) => {
  const alan = formAlanlari.value.find((a) => a.alanKodu === kod)
  return alan?.etiket || kod
}

const kullanilanKodlar = computed(
  () => new Set(formBolumler.value.flatMap((b) => b.alanKodlari))
)
const alanKullaniliyor = (kod) => kullanilanKodlar.value.has(kod)

const bolumeEklenebilirAlanlar = () =>
  aktifFormAlanlari.value
    .filter((a) => !kullanilanKodlar.value.has(a.alanKodu))
    .map((a) => ({ value: a.alanKodu, label: `${a.etiket || a.alanKodu} · ${a.alanKodu}` }))

const bolumEkle = () => {
  formBolumler.value.push({ baslik: '', alanKodlari: [], yeni: '' })
}
const bolumSil = (index) => {
  formBolumler.value.splice(index, 1)
}
const alanHizliEkle = (kod) => {
  if (!kod || kullanilanKodlar.value.has(kod)) return
  if (!formBolumler.value.length) {
    formBolumler.value.push({
      baslik: t('ozelAlanlar.varsayilanBolumBaslik'),
      alanKodlari: [kod],
      yeni: ''
    })
    return
  }
  formBolumler.value[0].alanKodlari.push(kod)
}
const bolumeAlanEkle = (bIndex) => {
  const bolum = formBolumler.value[bIndex]
  const kod = bolum?.yeni
  if (!kod || kullanilanKodlar.value.has(kod)) return
  bolum.alanKodlari.push(kod)
  bolum.yeni = ''
}
const alanTasi = (bIndex, aIndex, yon) => {
  const liste = formBolumler.value[bIndex]?.alanKodlari
  if (!liste) return
  const hedef = aIndex + yon
  if (hedef < 0 || hedef >= liste.length) return
  const [oge] = liste.splice(aIndex, 1)
  liste.splice(hedef, 0, oge)
}
const bolumdenAlanKaldir = (bIndex, aIndex) => {
  formBolumler.value[bIndex]?.alanKodlari.splice(aIndex, 1)
}

const formDuzeniKaydet = async () => {
  if (formDuzeniKaydediliyor.value) return
  formDuzeniDogrulama.value = ''
  const bolumler = formBolumler.value
  if (!bolumler.length) {
    formDuzeniDogrulama.value = t('ozelAlanlar.formDuzeniHataBolumYok')
    return
  }
  if (bolumler.some((b) => !bosMetin(b.baslik))) {
    formDuzeniDogrulama.value = t('ozelAlanlar.formDuzeniHataBaslikBos')
    return
  }
  if (bolumler.some((b) => !b.alanKodlari.length)) {
    formDuzeniDogrulama.value = t('ozelAlanlar.formDuzeniHataAlanYok')
    return
  }
  const hepsi = bolumler.flatMap((b) => b.alanKodlari)
  if (new Set(hepsi).size !== hepsi.length) {
    formDuzeniDogrulama.value = t('ozelAlanlar.formDuzeniHataTekrar')
    return
  }
  formDuzeniKaydediliyor.value = true
  try {
    const payload = {
      varlikTuru: seciliVarlikTuru.value,
      bolumler: bolumler.map((b) => ({
        baslik: bosMetin(b.baslik),
        alanKodlari: [...b.alanKodlari]
      }))
    }
    const res = await ozelAlanlarAPI.formDuzeniKaydet(payload)
    formDuzeniUygula(res?.data || { ...payload, varsayilan: false })
    toastBildirim.basarili(t('ozelAlanlar.formDuzeniKaydedildi'))
    ozetYukle()
  } catch (e) {
    toastBildirim.hata(hataMetni(e, t('ozelAlanlar.formDuzeniKaydetHata')))
  } finally {
    formDuzeniKaydediliyor.value = false
  }
}

const formDuzeniSifirlaOnayAc = () => {
  onayAc({
    baslik: t('ozelAlanlar.formDuzeniSifirlaBaslik'),
    mesaj: t('ozelAlanlar.formDuzeniSifirlaOnay'),
    onayLabel: t('common.onayla'),
    tehlikeli: true,
    hataYedek: t('ozelAlanlar.formDuzeniSifirlamaHata'),
    islem: async () => {
      const res = await ozelAlanlarAPI.formDuzeniSifirla(seciliVarlikTuru.value)
      formDuzeniUygula(
        res?.data || { varlikTuru: seciliVarlikTuru.value, bolumler: [], varsayilan: true }
      )
      toastBildirim.basarili(t('ozelAlanlar.formDuzeniVarsayilanDonuldu'))
      ozetYukle()
    }
  })
}

/* ------------------------- Degerler ------------------------- */
const degerKayitId = ref('')
const degerlerYukleniyor = ref(false)
const degerlerKaydediliyor = ref(false)
const degerHata = ref('')
const degerYuklendi = ref(false)
const degerAlanlari = ref([])
const degerModel = reactive({})

const degerKayitIdGecerli = computed(() => bosMetin(degerKayitId.value).length > 0)

const inputTipi = (tip) =>
  ({
    SAYI: 'number',
    TARIH: 'date',
    TARIH_SAAT: 'datetime-local',
    EPOSTA: 'email',
    TELEFON: 'tel',
    URL: 'url'
  })[tip] || 'text'

const dogrulamaIpucu = (alan) => {
  const dogrulama = alan?.dogrulama || {}
  const parcalar = []
  if (dogrulama.min != null && dogrulama.min !== '') {
    parcalar.push(t('ozelAlanlar.dogrulamaMinIpucu', { min: dogrulama.min }))
  }
  if (dogrulama.max != null && dogrulama.max !== '') {
    parcalar.push(t('ozelAlanlar.dogrulamaMaxIpucu', { max: dogrulama.max }))
  }
  if (dogrulama.regex) {
    parcalar.push(t('ozelAlanlar.dogrulamaRegexIpucu', { desen: dogrulama.regex }))
  }
  return parcalar.join(' · ')
}

const degerModelDegeri = (alan) => {
  const tip = alan.alanTipi
  const ham = alan.deger
  if (tip === 'BOOLEAN') return ham === true || ham === 'true' || ham === 1
  if (tip === 'COKLU_SECIM') {
    if (Array.isArray(ham)) return ham.map(String)
    if (typeof ham === 'string' && ham.trim()) {
      try {
        const parsed = JSON.parse(ham)
        if (Array.isArray(parsed)) return parsed.map(String)
      } catch {
        return ham.split(',').map((s) => s.trim()).filter(Boolean)
      }
    }
    return []
  }
  if (ham == null) return ''
  if (tip === 'TARIH_SAAT') {
    const metin = String(ham)
    return /^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}/.test(metin) ? metin.slice(0, 16) : metin
  }
  if (tip === 'TARIH') {
    const metin = String(ham)
    return metin.length >= 10 ? metin.slice(0, 10) : metin
  }
  return String(ham)
}

const degerAlanlariniUygula = (yanit) => {
  degerAlanlari.value = Array.isArray(yanit?.alanlar) ? yanit.alanlar : []
  for (const anahtar of Object.keys(degerModel)) delete degerModel[anahtar]
  for (const alan of degerAlanlari.value) {
    degerModel[alan.alanKodu] = degerModelDegeri(alan)
  }
  degerYuklendi.value = true
}

const sifirlaDegerler = () => {
  degerKayitId.value = ''
  degerAlanlari.value = []
  degerYuklendi.value = false
  degerHata.value = ''
  for (const anahtar of Object.keys(degerModel)) delete degerModel[anahtar]
}

const degerleriGetir = async () => {
  const kayitId = bosMetin(degerKayitId.value)
  if (!kayitId) {
    toastBildirim.hata(t('ozelAlanlar.degerKayitIdGerekli'))
    return
  }
  degerlerYukleniyor.value = true
  degerHata.value = ''
  try {
    const res = await ozelAlanlarAPI.degerler({
      varlikTuru: seciliVarlikTuru.value,
      kayitId
    })
    degerAlanlariniUygula(res?.data || {})
  } catch (e) {
    const mesaj = hataMetni(e, t('ozelAlanlar.degerGetirHata'))
    degerHata.value = mesaj
    degerYuklendi.value = false
    degerAlanlari.value = []
    toastBildirim.hata(mesaj)
  } finally {
    degerlerYukleniyor.value = false
  }
}

const degerleriKaydet = async () => {
  if (degerlerKaydediliyor.value) return
  const degerler = {}
  for (const alan of degerAlanlari.value) {
    const tip = alan.alanTipi
    if (tip === 'BOOLEAN') {
      degerler[alan.alanKodu] = Boolean(degerModel[alan.alanKodu])
      continue
    }
    if (tip === 'COKLU_SECIM') {
      const dizi = Array.isArray(degerModel[alan.alanKodu])
        ? degerModel[alan.alanKodu].map(String)
        : []
      degerler[alan.alanKodu] = dizi.length ? dizi : null
      continue
    }
    const ham = degerModel[alan.alanKodu]
    const metin = ham == null ? '' : String(ham).trim()
    degerler[alan.alanKodu] = metin === '' ? null : metin
  }
  degerlerKaydediliyor.value = true
  try {
    const res = await ozelAlanlarAPI.degerlerKaydet({
      varlikTuru: seciliVarlikTuru.value,
      kayitId: bosMetin(degerKayitId.value),
      degerler
    })
    const veri = res?.data
    if (veri && Array.isArray(veri.alanlar)) {
      degerAlanlariniUygula(veri)
    }
    toastBildirim.basarili(t('ozelAlanlar.degerlerKaydedildi'))
  } catch (e) {
    toastBildirim.hata(hataMetni(e, t('ozelAlanlar.degerlerKaydetHata')))
  } finally {
    degerlerKaydediliyor.value = false
  }
}

onMounted(() => {
  varlikTurleriniYukle()
  ozetYukle()
  alanlariYukle()
})
</script>

<style scoped>
.oa-sayfa {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
  min-width: 0;
}
.oa-varlik-secim {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  min-width: 0;
}
.oa-varlik-select {
  min-width: 200px;
}
.oa-sekmeler {
  display: flex;
  gap: var(--space-1);
  border-bottom: 1px solid var(--border);
  overflow-x: auto;
}
.oa-sekme {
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
.oa-sekme:hover {
  color: var(--text-primary);
}
.oa-sekme--aktif {
  color: var(--accent-text);
  border-bottom-color: var(--accent);
  font-weight: var(--weight-semibold);
}
.oa-sekme:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.oa-panel {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  min-width: 0;
}
.oa-kpi-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: var(--space-3);
}
.oa-filtreler {
  display: grid;
  gap: var(--space-3);
  align-items: end;
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
}
.oa-filtreler--iki {
  grid-template-columns: minmax(200px, 1fr) minmax(160px, 220px) auto;
}
.oa-filtreler--deger {
  grid-template-columns: minmax(200px, 320px) auto;
  justify-content: start;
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
.oa-hata {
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
.oa-hata span {
  flex: 1 1 200px;
  min-width: 0;
  overflow-wrap: anywhere;
}
.oa-bilgi {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--info-border);
  border-radius: var(--radius-md);
  background: var(--info-soft);
  color: var(--info-on-soft);
  font-size: var(--font-sm);
}
.oa-not {
  padding: var(--space-3) var(--space-4);
  border: 1px dashed var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
  color: var(--text-secondary);
  font-size: var(--font-sm);
}
.oa-iskelet {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.oa-liste {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
}
.oa-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
}
.oa-kart-ust {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.oa-kart-baslik {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
  min-width: 0;
}
.oa-ad {
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.oa-kod {
  display: inline-block;
  padding: var(--space-1) var(--space-2);
  border: 1px solid var(--border-strong);
  border-radius: var(--radius-xs);
  background: var(--bg-muted);
  font-size: var(--font-xs);
  color: var(--text-secondary);
  overflow-wrap: anywhere;
}
.oa-etiketler {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
}
.oa-kart-meta {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-3);
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.oa-meta {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  min-width: 0;
  overflow-wrap: anywhere;
}
.oa-kart-aksiyonlar {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
}
.oa-form-arac {
  display: flex;
  gap: var(--space-2);
  flex-wrap: wrap;
}
.oa-form-yerlesim {
  display: grid;
  grid-template-columns: minmax(220px, 0.8fr) minmax(0, 2fr);
  gap: var(--space-4);
  align-items: start;
}
.oa-kullanilabilir {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
  min-width: 0;
}
.oa-bolum-baslik {
  margin: 0;
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.oa-kullanilabilir-liste {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.oa-kullanilabilir-oge {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-2);
  padding: var(--space-2);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: var(--bg-secondary);
  min-width: 0;
}
.oa-kullanilabilir-metin {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
  font-size: var(--font-sm);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.oa-bolumler {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  min-width: 0;
}
.oa-bolumler-ust {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.oa-bolum-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
  min-width: 0;
}
.oa-bolum-kart-ust {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  gap: var(--space-2);
  align-items: end;
}
.oa-bolum-alanlar {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.oa-bolum-alan {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-2);
  padding: var(--space-2) var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: var(--bg-secondary);
  min-width: 0;
}
.oa-bolum-alan-metin {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
  min-width: 0;
  font-size: var(--font-sm);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.oa-bolum-alan-aksiyon {
  display: flex;
  align-items: center;
  gap: var(--space-1);
  flex-shrink: 0;
}
.oa-bolum-ekle-satir {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  gap: var(--space-2);
  align-items: center;
}
.oa-deger-form {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  padding: var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
}
.oa-deger-aksiyonlar {
  display: flex;
  justify-content: flex-end;
  gap: var(--space-2);
}
.oa-checkbox-grup {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2) var(--space-4);
  padding: var(--space-1) 0;
}
.oa-checkbox-oge {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  min-height: var(--dokunma-hedef);
  font-size: var(--font-sm);
  color: var(--text-primary);
  cursor: pointer;
}
.oa-checkbox-oge input {
  width: var(--space-5);
  height: var(--space-5);
  accent-color: var(--accent);
}
.oa-switch-satir {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  font-size: var(--font-sm);
  color: var(--text-primary);
}
.oa-secenek-alani {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.oa-secenek-ust {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-2);
  flex-wrap: wrap;
}
.oa-secenek-satir {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  gap: var(--space-2);
  align-items: center;
}
.oa-dogrulama-alani {
  margin: 0;
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.oa-dogrulama-alani legend {
  padding: 0 var(--space-1);
}
.oa-ipucu {
  margin: 0;
  font-size: var(--font-xs);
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
  .oa-kpi-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
@media (max-width: 900px) {
  .oa-filtreler--iki {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .oa-form-yerlesim {
    grid-template-columns: 1fr;
  }
}
@media (max-width: 640px) {
  .oa-kpi-grid,
  .oa-filtreler--iki,
  .oa-filtreler--deger {
    grid-template-columns: 1fr;
  }
  .oa-filtreler .filtre-alan--temizle {
    justify-self: start;
  }
  .oa-varlik-secim {
    flex-direction: column;
    align-items: stretch;
  }
  .oa-varlik-select {
    min-width: 0;
    width: 100%;
  }
  .form-iki-kolon,
  .oa-bolum-kart-ust,
  .oa-bolum-ekle-satir {
    grid-template-columns: 1fr;
  }
  .oa-kart-aksiyonlar :deep(.p-button),
  .oa-bolum-alan-aksiyon :deep(.p-button) {
    min-height: var(--dokunma-hedef);
  }
}
@media (prefers-reduced-motion: reduce) {
  .oa-sekme {
    transition: none;
  }
}
</style>
