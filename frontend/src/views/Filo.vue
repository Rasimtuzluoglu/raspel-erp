<template>
  <div class="fl-sayfa">
    <PageHeader
      :title="t('filo.title')"
      :description="t('filo.subtitle')"
      icon="pi pi-car"
    >
      <template #actions>
        <Button
          v-if="yazabilir && ustAksiyon"
          :label="t(ustAksiyon.labelKey)"
          :icon="ustAksiyon.icon"
          :data-test="ustAksiyon.test"
          @click="ustAksiyon.calistir()"
        />
      </template>
    </PageHeader>

    <!-- Sekmeler -->
    <div
      class="fl-sekmeler"
      role="tablist"
      :aria-label="t('filo.title')"
    >
      <button
        v-for="sekme in sekmeler"
        :id="`filo-tab-${sekme.id}`"
        :key="sekme.id"
        type="button"
        role="tab"
        class="fl-sekme"
        :class="{ 'fl-sekme--aktif': aktifSekme === sekme.id }"
        :aria-selected="aktifSekme === sekme.id ? 'true' : 'false'"
        :aria-controls="`filo-panel-${sekme.id}`"
        :tabindex="aktifSekme === sekme.id ? 0 : -1"
        :data-test="`filo-tab-${sekme.id}`"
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
      class="fl-hata"
      role="alert"
      data-test="filo-ozet-hata"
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
      class="fl-kpi-grid"
      aria-hidden="true"
      data-test="filo-kpi-iskelet"
    >
      <div
        v-for="i in 10"
        :key="i"
      >
        <SkeletonLoader height="86px" />
      </div>
    </div>
    <div
      v-else
      class="fl-kpi-grid"
      data-test="filo-kpi"
    >
      <KpiKart
        :baslik="t('filo.kpiArac')"
        :deger="ozet?.aracSayisi ?? 0"
        icon="pi pi-car"
        ton="vurgu"
        :para-birimi="false"
        data-test="kpi-arac"
      />
      <KpiKart
        :baslik="t('filo.kpiAktifArac')"
        :deger="ozet?.aktifArac ?? 0"
        icon="pi pi-check-circle"
        ton="basari"
        :para-birimi="false"
        data-test="kpi-aktif-arac"
      />
      <KpiKart
        :baslik="t('filo.kpiBakimdaArac')"
        :deger="ozet?.bakimdaArac ?? 0"
        icon="pi pi-wrench"
        ton="uyari"
        :para-birimi="false"
        data-test="kpi-bakimda-arac"
      />
      <KpiKart
        :baslik="t('filo.kpiArizaliArac')"
        :deger="ozet?.arizaliArac ?? 0"
        icon="pi pi-exclamation-triangle"
        ton="tehlike"
        :para-birimi="false"
        data-test="kpi-arizali-arac"
      />
      <KpiKart
        :baslik="t('filo.kpiSurucu')"
        :deger="ozet?.surucuSayisi ?? 0"
        icon="pi pi-users"
        ton="bilgi"
        :para-birimi="false"
        data-test="kpi-surucu"
      />
      <KpiKart
        :baslik="t('filo.kpiYakit')"
        :deger="ozet?.yakitTutari ?? 0"
        icon="pi pi-filter"
        ton="bilgi"
        data-test="kpi-yakit"
      />
      <KpiKart
        :baslik="t('filo.kpiBakim')"
        :deger="ozet?.bakimTutari ?? 0"
        icon="pi pi-wrench"
        ton="uyari"
        data-test="kpi-bakim"
      />
      <KpiKart
        :baslik="t('filo.kpiMasraf')"
        :deger="ozet?.masrafTutari ?? 0"
        icon="pi pi-receipt"
        ton="bilgi"
        data-test="kpi-masraf"
      />
      <KpiKart
        :baslik="t('filo.kpiToplamGider')"
        :deger="ozet?.toplamGider ?? 0"
        icon="pi pi-money-bill"
        ton="tehlike"
        data-test="kpi-toplam-gider"
      />
      <KpiKart
        :baslik="t('filo.kpiBuAyGider')"
        :deger="ozet?.buAyGider ?? 0"
        icon="pi pi-calendar"
        ton="vurgu"
        data-test="kpi-bu-ay-gider"
      />
    </div>

    <!-- ================= ARACLAR ================= -->
    <section
      v-if="aktifSekme === 'araclar'"
      id="filo-panel-araclar"
      class="fl-panel"
      role="tabpanel"
      aria-labelledby="filo-tab-araclar"
    >
      <div class="fl-filtreler fl-filtreler--uc">
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="arac-filtre-arama"
          >{{ t('filo.filtreAra') }}</label>
          <span class="filtre-girdi">
            <i
              class="pi pi-search"
              aria-hidden="true"
            />
            <InputText
              id="arac-filtre-arama"
              v-model="aracFiltre.q"
              class="w-full"
              :placeholder="t('filo.aracAraPlaceholder')"
              data-test="arac-filtre-arama"
            />
          </span>
        </div>
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="arac-filtre-tur"
          >{{ t('filo.tur') }}</label>
          <Select
            v-model="aracFiltre.tur"
            input-id="arac-filtre-tur"
            :aria-label="t('filo.tur')"
            :options="aracTurFiltreSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            data-test="arac-filtre-tur"
            @change="aracFiltreDegisti"
          />
        </div>
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="arac-filtre-durum"
          >{{ t('filo.durum') }}</label>
          <Select
            v-model="aracFiltre.durum"
            input-id="arac-filtre-durum"
            :aria-label="t('filo.durum')"
            :options="aracDurumFiltreSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            data-test="arac-filtre-durum"
            @change="aracFiltreDegisti"
          />
        </div>
        <div class="filtre-alan filtre-alan--temizle">
          <Button
            :label="t('filo.filtreTemizle')"
            icon="pi pi-filter-slash"
            text
            size="small"
            data-test="arac-filtre-temizle"
            @click="aracFiltreTemizle"
          />
        </div>
      </div>

      <div
        v-if="aracHata"
        class="fl-hata"
        role="alert"
        data-test="arac-list-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ aracHata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="araclarYukle"
        />
      </div>
      <div
        v-else-if="aracYukleniyor && !araclar.length"
        class="fl-iskelet"
        aria-hidden="true"
      >
        <SkeletonLoader
          v-for="i in 3"
          :key="i"
          :count="1"
          height="88px"
        />
      </div>
      <EmptyState
        v-else-if="!araclar.length"
        yuzey
        icon="pi pi-car"
        :message="t('filo.aracListeBos')"
        :sub-message="t('filo.aracListeBosAlt')"
        data-test="arac-liste-bos"
      />
      <template v-else>
        <div class="fl-tablo-alan">
          <table
            class="fl-tablo"
            data-test="arac-listesi"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('filo.plaka') }}
                </th>
                <th scope="col">
                  {{ t('filo.tur') }}
                </th>
                <th
                  scope="col"
                  class="fl-sayi"
                >
                  {{ t('filo.guncelKm') }}
                </th>
                <th scope="col">
                  {{ t('filo.surucu') }}
                </th>
                <th scope="col">
                  {{ t('filo.belgeBitisleri') }}
                </th>
                <th scope="col">
                  {{ t('filo.durum') }}
                </th>
                <th scope="col">
                  {{ t('common.actions') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="arac in araclar"
                :key="arac.id"
                :data-test="`arac-satir-${arac.id}`"
              >
                <td>
                  <span class="fl-plaka">{{ arac.plaka || '-' }}</span>
                  <span class="fl-hucre-alt">{{ [arac.marka, arac.model, arac.yil].filter(Boolean).join(' ') }}</span>
                </td>
                <td>
                  <span class="fl-hucre-ana">{{ aracTurEtiketi(arac.tur) }}</span>
                  <span class="fl-hucre-alt">{{ yakitTipiEtiketi(arac.yakitTipi) }}</span>
                </td>
                <td class="fl-sayi">
                  {{ arac.guncelKm != null ? formatSayi(arac.guncelKm, { maximumFractionDigits: 0 }) : '-' }}
                </td>
                <td>{{ arac.surucuAd || '-' }}</td>
                <td>
                  <div class="fl-bitisler">
                    <Tag
                      v-if="arac.sigortaBitis"
                      :value="`${t('filo.sigorta')}: ${formatTarih(arac.sigortaBitis)}`"
                      :severity="bitisDurumSeverity(arac.sigortaBitis) || 'secondary'"
                    />
                    <Tag
                      v-if="arac.kaskoBitis"
                      :value="`${t('filo.kasko')}: ${formatTarih(arac.kaskoBitis)}`"
                      :severity="bitisDurumSeverity(arac.kaskoBitis) || 'secondary'"
                    />
                    <Tag
                      v-if="arac.muayeneBitis"
                      :value="`${t('filo.muayene')}: ${formatTarih(arac.muayeneBitis)}`"
                      :severity="bitisDurumSeverity(arac.muayeneBitis) || 'secondary'"
                    />
                    <span
                      v-if="!arac.sigortaBitis && !arac.kaskoBitis && !arac.muayeneBitis"
                      class="fl-hucre-alt"
                    >-</span>
                  </div>
                </td>
                <td>
                  <div class="fl-durum-hucre">
                    <Tag
                      :value="aracDurumEtiketi(arac.durum)"
                      :severity="aracDurumSeverity(arac.durum)"
                    />
                    <Select
                      v-if="yazabilir"
                      :model-value="arac.durum"
                      :options="aracDurumSecenekleri"
                      option-label="label"
                      option-value="value"
                      :aria-label="t('filo.durumDegistir')"
                      class="fl-durum-secim"
                      :data-test="`arac-durum-${arac.id}`"
                      @change="(olay) => aracDurumDegistir(arac, olayDegeri(olay))"
                    />
                  </div>
                </td>
                <td>
                  <div class="fl-satir-aksiyon">
                    <Button
                      :label="t('filo.detay')"
                      icon="pi pi-eye"
                      size="small"
                      outlined
                      :data-test="`arac-detay-${arac.id}`"
                      @click="aracDetayAc(arac.id)"
                    />
                    <Button
                      v-if="yazabilir"
                      :label="t('common.edit')"
                      icon="pi pi-pencil"
                      size="small"
                      outlined
                      :data-test="`arac-duzenle-${arac.id}`"
                      @click="aracDuzenleAc(arac)"
                    />
                    <Button
                      v-if="yazabilir"
                      :label="t('common.delete')"
                      icon="pi pi-trash"
                      size="small"
                      text
                      severity="danger"
                      :data-test="`arac-sil-${arac.id}`"
                      @click="aracSilOnayAc(arac)"
                    />
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
        <div
          v-if="aracToplamSayfa > 1"
          class="fl-sayfalama"
          data-test="arac-sayfalama"
        >
          <Button
            icon="pi pi-chevron-left"
            :aria-label="t('filo.sayfaOnceki')"
            outlined
            size="small"
            :disabled="aracSayfa <= 0"
            data-test="arac-sayfa-onceki"
            @click="aracSayfaDegistir(aracSayfa - 1)"
          />
          <span class="sayfa-bilgi">
            {{ t('filo.sayfaBilgi', { sayfa: aracSayfa + 1, toplam: aracToplamSayfa }) }}
          </span>
          <Button
            icon="pi pi-chevron-right"
            :aria-label="t('filo.sayfaSonraki')"
            outlined
            size="small"
            :disabled="aracSayfa + 1 >= aracToplamSayfa"
            data-test="arac-sayfa-sonraki"
            @click="aracSayfaDegistir(aracSayfa + 1)"
          />
        </div>
      </template>
    </section>

    <!-- ================= SURUCULER ================= -->
    <section
      v-else-if="aktifSekme === 'suruculer'"
      id="filo-panel-suruculer"
      class="fl-panel"
      role="tabpanel"
      aria-labelledby="filo-tab-suruculer"
    >
      <div class="fl-filtreler fl-filtreler--iki">
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="surucu-filtre-arama"
          >{{ t('filo.filtreAra') }}</label>
          <span class="filtre-girdi">
            <i
              class="pi pi-search"
              aria-hidden="true"
            />
            <InputText
              id="surucu-filtre-arama"
              v-model="surucuFiltre.q"
              class="w-full"
              :placeholder="t('filo.surucuAraPlaceholder')"
              data-test="surucu-filtre-arama"
            />
          </span>
        </div>
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="surucu-filtre-aktif"
          >{{ t('filo.aktiflik') }}</label>
          <Select
            v-model="surucuFiltre.aktif"
            input-id="surucu-filtre-aktif"
            :aria-label="t('filo.aktiflik')"
            :options="aktiflikSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            data-test="surucu-filtre-aktif"
            @change="suruculerYukle"
          />
        </div>
        <div class="filtre-alan filtre-alan--temizle">
          <Button
            :label="t('filo.filtreTemizle')"
            icon="pi pi-filter-slash"
            text
            size="small"
            data-test="surucu-filtre-temizle"
            @click="surucuFiltreTemizle"
          />
        </div>
      </div>

      <div
        v-if="surucuHata"
        class="fl-hata"
        role="alert"
        data-test="surucu-list-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ surucuHata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="suruculerYukle"
        />
      </div>
      <div
        v-else-if="surucuYukleniyor && !suruculer.length"
        class="fl-iskelet"
        aria-hidden="true"
      >
        <SkeletonLoader
          v-for="i in 3"
          :key="i"
          :count="1"
          height="72px"
        />
      </div>
      <EmptyState
        v-else-if="!suruculer.length"
        yuzey
        icon="pi pi-id-card"
        :message="t('filo.surucuListeBos')"
        :sub-message="t('filo.surucuListeBosAlt')"
        data-test="surucu-liste-bos"
      />
      <div
        v-else
        class="fl-tablo-alan"
      >
        <table
          class="fl-tablo"
          data-test="surucu-listesi"
        >
          <thead>
            <tr>
              <th scope="col">
                {{ t('filo.adSoyad') }}
              </th>
              <th scope="col">
                {{ t('filo.telefon') }}
              </th>
              <th scope="col">
                {{ t('filo.ehliyet') }}
              </th>
              <th scope="col">
                {{ t('filo.arac') }}
              </th>
              <th scope="col">
                {{ t('filo.durum') }}
              </th>
              <th scope="col">
                {{ t('common.actions') }}
              </th>
            </tr>
          </thead>
          <tbody>
            <tr
              v-for="surucu in suruculer"
              :key="surucu.id"
              :data-test="`surucu-satir-${surucu.id}`"
            >
              <td>
                <span class="fl-hucre-ana">{{ surucu.adSoyad || [surucu.ad, surucu.soyad].filter(Boolean).join(' ') || '-' }}</span>
                <span
                  v-if="surucu.tcKimlik"
                  class="fl-hucre-alt"
                >{{ surucu.tcKimlik }}</span>
              </td>
              <td>{{ surucu.telefon || '-' }}</td>
              <td>
                <span class="fl-hucre-ana">{{ [surucu.ehliyetSinifi, surucu.ehliyetNo].filter(Boolean).join(' ') || '-' }}</span>
                <span
                  v-if="surucu.ehliyetBitis"
                  class="fl-hucre-alt"
                >{{ t('filo.ehliyetBitis') }}: {{ formatTarih(surucu.ehliyetBitis) }}</span>
              </td>
              <td>{{ surucu.aracPlaka || '-' }}</td>
              <td>
                <Tag
                  :value="surucu.aktif ? t('filo.aktif') : t('filo.pasif')"
                  :severity="surucu.aktif ? 'success' : 'secondary'"
                />
              </td>
              <td>
                <div
                  v-if="yazabilir"
                  class="fl-satir-aksiyon"
                >
                  <Button
                    :label="t('common.edit')"
                    icon="pi pi-pencil"
                    size="small"
                    outlined
                    :data-test="`surucu-duzenle-${surucu.id}`"
                    @click="surucuDuzenleAc(surucu)"
                  />
                  <Button
                    :label="t('common.delete')"
                    icon="pi pi-trash"
                    size="small"
                    text
                    severity="danger"
                    :data-test="`surucu-sil-${surucu.id}`"
                    @click="surucuSilOnayAc(surucu)"
                  />
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>

    <!-- ================= BAKIM ================= -->
    <section
      v-else-if="aktifSekme === 'bakim'"
      id="filo-panel-bakim"
      class="fl-panel"
      role="tabpanel"
      aria-labelledby="filo-tab-bakim"
    >
      <div class="fl-filtreler fl-filtreler--tek">
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="bakim-filtre-arac"
          >{{ t('filo.arac') }}</label>
          <Select
            v-model="bakimFiltre.aracId"
            input-id="bakim-filtre-arac"
            :aria-label="t('filo.arac')"
            :options="aracSecenekListesi"
            option-label="label"
            option-value="value"
            class="w-full"
            data-test="bakim-filtre-arac"
            @change="bakimFiltreDegisti"
          />
        </div>
        <div class="filtre-alan filtre-alan--temizle">
          <Button
            :label="t('filo.filtreTemizle')"
            icon="pi pi-filter-slash"
            text
            size="small"
            data-test="bakim-filtre-temizle"
            @click="bakimFiltreTemizle"
          />
        </div>
      </div>

      <div
        v-if="bakimHata"
        class="fl-hata"
        role="alert"
        data-test="bakim-list-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ bakimHata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="bakimlarYukle"
        />
      </div>
      <div
        v-else-if="bakimYukleniyor && !bakimlar.length"
        class="fl-iskelet"
        aria-hidden="true"
      >
        <SkeletonLoader
          v-for="i in 3"
          :key="i"
          :count="1"
          height="72px"
        />
      </div>
      <EmptyState
        v-else-if="!bakimlar.length"
        yuzey
        icon="pi pi-wrench"
        :message="t('filo.bakimListeBos')"
        :sub-message="t('filo.bakimListeBosAlt')"
        data-test="bakim-liste-bos"
      />
      <template v-else>
        <div class="fl-tablo-alan">
          <table
            class="fl-tablo"
            data-test="bakim-listesi"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('filo.arac') }}
                </th>
                <th scope="col">
                  {{ t('filo.tur') }}
                </th>
                <th scope="col">
                  {{ t('filo.tarih') }}
                </th>
                <th
                  scope="col"
                  class="fl-sayi"
                >
                  {{ t('filo.km') }}
                </th>
                <th
                  scope="col"
                  class="fl-sayi"
                >
                  {{ t('filo.tutar') }}
                </th>
                <th scope="col">
                  {{ t('filo.servis') }}
                </th>
                <th scope="col">
                  {{ t('filo.sonrakiBakim') }}
                </th>
                <th scope="col">
                  {{ t('filo.durum') }}
                </th>
                <th scope="col">
                  {{ t('common.actions') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="bakim in bakimlar"
                :key="bakim.id"
                :data-test="`bakim-satir-${bakim.id}`"
              >
                <td>{{ bakim.aracPlaka || bakim.plaka || '-' }}</td>
                <td>{{ bakimTuruEtiketi(bakim.tur) }}</td>
                <td>{{ formatTarih(bakim.tarih) }}</td>
                <td class="fl-sayi">
                  {{ bakim.km != null ? formatSayi(bakim.km, { maximumFractionDigits: 0 }) : '-' }}
                </td>
                <td class="fl-sayi">
                  {{ formatPara(bakim.tutar) }}
                </td>
                <td>
                  <span class="fl-hucre-ana">{{ bakim.servis || '-' }}</span>
                  <span
                    v-if="bakim.aciklama"
                    class="fl-hucre-alt"
                  >{{ bakim.aciklama }}</span>
                </td>
                <td>
                  <span
                    v-if="bakim.sonrakiBakimKm != null || bakim.sonrakiBakimTarihi"
                    class="fl-hucre-alt"
                  >{{ [bakim.sonrakiBakimKm != null ? `${formatSayi(bakim.sonrakiBakimKm, { maximumFractionDigits: 0 })} km` : '', bakim.sonrakiBakimTarihi ? formatTarih(bakim.sonrakiBakimTarihi) : ''].filter(Boolean).join(' · ') }}</span>
                  <span
                    v-else
                    class="fl-hucre-alt"
                  >-</span>
                </td>
                <td>
                  <Tag
                    :value="bakimDurumEtiketi(bakim.durum)"
                    :severity="bakimDurumSeverity(bakim.durum)"
                  />
                </td>
                <td>
                  <div
                    v-if="yazabilir"
                    class="fl-satir-aksiyon"
                  >
                    <Button
                      :label="t('common.edit')"
                      icon="pi pi-pencil"
                      size="small"
                      outlined
                      :data-test="`bakim-duzenle-${bakim.id}`"
                      @click="bakimDuzenleAc(bakim)"
                    />
                    <Button
                      :label="t('common.delete')"
                      icon="pi pi-trash"
                      size="small"
                      text
                      severity="danger"
                      :data-test="`bakim-sil-${bakim.id}`"
                      @click="bakimSilOnayAc(bakim)"
                    />
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
        <div
          v-if="bakimToplamSayfa > 1"
          class="fl-sayfalama"
          data-test="bakim-sayfalama"
        >
          <Button
            icon="pi pi-chevron-left"
            :aria-label="t('filo.sayfaOnceki')"
            outlined
            size="small"
            :disabled="bakimSayfa <= 0"
            data-test="bakim-sayfa-onceki"
            @click="bakimSayfaDegistir(bakimSayfa - 1)"
          />
          <span class="sayfa-bilgi">
            {{ t('filo.sayfaBilgi', { sayfa: bakimSayfa + 1, toplam: bakimToplamSayfa }) }}
          </span>
          <Button
            icon="pi pi-chevron-right"
            :aria-label="t('filo.sayfaSonraki')"
            outlined
            size="small"
            :disabled="bakimSayfa + 1 >= bakimToplamSayfa"
            data-test="bakim-sayfa-sonraki"
            @click="bakimSayfaDegistir(bakimSayfa + 1)"
          />
        </div>
      </template>
    </section>

    <!-- ================= YAKIT ================= -->
    <section
      v-else-if="aktifSekme === 'yakit'"
      id="filo-panel-yakit"
      class="fl-panel"
      role="tabpanel"
      aria-labelledby="filo-tab-yakit"
    >
      <div class="fl-filtreler fl-filtreler--tek">
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="yakit-filtre-arac"
          >{{ t('filo.arac') }}</label>
          <Select
            v-model="yakitFiltre.aracId"
            input-id="yakit-filtre-arac"
            :aria-label="t('filo.arac')"
            :options="aracSecenekListesi"
            option-label="label"
            option-value="value"
            class="w-full"
            data-test="yakit-filtre-arac"
            @change="yakitFiltreDegisti"
          />
        </div>
        <div class="filtre-alan filtre-alan--temizle">
          <Button
            :label="t('filo.filtreTemizle')"
            icon="pi pi-filter-slash"
            text
            size="small"
            data-test="yakit-filtre-temizle"
            @click="yakitFiltreTemizle"
          />
        </div>
      </div>

      <div
        v-if="yakitHata"
        class="fl-hata"
        role="alert"
        data-test="yakit-list-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ yakitHata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="yakitlarYukle"
        />
      </div>
      <div
        v-else-if="yakitYukleniyor && !yakitlar.length"
        class="fl-iskelet"
        aria-hidden="true"
      >
        <SkeletonLoader
          v-for="i in 3"
          :key="i"
          :count="1"
          height="72px"
        />
      </div>
      <EmptyState
        v-else-if="!yakitlar.length"
        yuzey
        icon="pi pi-filter"
        :message="t('filo.yakitListeBos')"
        :sub-message="t('filo.yakitListeBosAlt')"
        data-test="yakit-liste-bos"
      />
      <template v-else>
        <div class="fl-tablo-alan">
          <table
            class="fl-tablo"
            data-test="yakit-listesi"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('filo.arac') }}
                </th>
                <th scope="col">
                  {{ t('filo.tarih') }}
                </th>
                <th
                  scope="col"
                  class="fl-sayi"
                >
                  {{ t('filo.km') }}
                </th>
                <th
                  scope="col"
                  class="fl-sayi"
                >
                  {{ t('filo.litre') }}
                </th>
                <th
                  scope="col"
                  class="fl-sayi"
                >
                  {{ t('filo.birimFiyat') }}
                </th>
                <th
                  scope="col"
                  class="fl-sayi"
                >
                  {{ t('filo.tutar') }}
                </th>
                <th scope="col">
                  {{ t('filo.istasyon') }}
                </th>
                <th scope="col">
                  {{ t('filo.fisNo') }}
                </th>
                <th scope="col">
                  {{ t('common.actions') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="yakit in yakitlar"
                :key="yakit.id"
                :data-test="`yakit-satir-${yakit.id}`"
              >
                <td>
                  <span class="fl-hucre-ana">{{ yakit.aracPlaka || yakit.plaka || '-' }}</span>
                  <span
                    v-if="yakit.yakitTipi"
                    class="fl-hucre-alt"
                  >{{ yakitTipiEtiketi(yakit.yakitTipi) }}</span>
                </td>
                <td>{{ formatTarih(yakit.tarih) }}</td>
                <td class="fl-sayi">
                  {{ yakit.km != null ? formatSayi(yakit.km, { maximumFractionDigits: 0 }) : '-' }}
                </td>
                <td class="fl-sayi">
                  {{ yakit.litre != null ? formatSayi(yakit.litre, { maximumFractionDigits: 2 }) : '-' }}
                </td>
                <td class="fl-sayi">
                  {{ yakit.birimFiyat != null ? formatPara(yakit.birimFiyat) : '-' }}
                </td>
                <td class="fl-sayi">
                  {{ formatPara(yakit.tutar) }}
                </td>
                <td>
                  <span class="fl-hucre-ana">{{ yakit.istasyon || '-' }}</span>
                  <span
                    v-if="yakit.aciklama"
                    class="fl-hucre-alt"
                  >{{ yakit.aciklama }}</span>
                </td>
                <td>{{ yakit.fisNo || '-' }}</td>
                <td>
                  <div
                    v-if="yazabilir"
                    class="fl-satir-aksiyon"
                  >
                    <Button
                      :label="t('common.edit')"
                      icon="pi pi-pencil"
                      size="small"
                      outlined
                      :data-test="`yakit-duzenle-${yakit.id}`"
                      @click="yakitDuzenleAc(yakit)"
                    />
                    <Button
                      :label="t('common.delete')"
                      icon="pi pi-trash"
                      size="small"
                      text
                      severity="danger"
                      :data-test="`yakit-sil-${yakit.id}`"
                      @click="yakitSilOnayAc(yakit)"
                    />
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
        <div
          v-if="yakitToplamSayfa > 1"
          class="fl-sayfalama"
          data-test="yakit-sayfalama"
        >
          <Button
            icon="pi pi-chevron-left"
            :aria-label="t('filo.sayfaOnceki')"
            outlined
            size="small"
            :disabled="yakitSayfa <= 0"
            data-test="yakit-sayfa-onceki"
            @click="yakitSayfaDegistir(yakitSayfa - 1)"
          />
          <span class="sayfa-bilgi">
            {{ t('filo.sayfaBilgi', { sayfa: yakitSayfa + 1, toplam: yakitToplamSayfa }) }}
          </span>
          <Button
            icon="pi pi-chevron-right"
            :aria-label="t('filo.sayfaSonraki')"
            outlined
            size="small"
            :disabled="yakitSayfa + 1 >= yakitToplamSayfa"
            data-test="yakit-sayfa-sonraki"
            @click="yakitSayfaDegistir(yakitSayfa + 1)"
          />
        </div>
      </template>
    </section>

    <!-- ================= MASRAFLAR ================= -->
    <section
      v-else-if="aktifSekme === 'masraflar'"
      id="filo-panel-masraflar"
      class="fl-panel"
      role="tabpanel"
      aria-labelledby="filo-tab-masraflar"
    >
      <div class="fl-filtreler fl-filtreler--iki">
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="masraf-filtre-arac"
          >{{ t('filo.arac') }}</label>
          <Select
            v-model="masrafFiltre.aracId"
            input-id="masraf-filtre-arac"
            :aria-label="t('filo.arac')"
            :options="aracSecenekListesi"
            option-label="label"
            option-value="value"
            class="w-full"
            data-test="masraf-filtre-arac"
            @change="masrafFiltreDegisti"
          />
        </div>
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="masraf-filtre-tur"
          >{{ t('filo.tur') }}</label>
          <Select
            v-model="masrafFiltre.tur"
            input-id="masraf-filtre-tur"
            :aria-label="t('filo.tur')"
            :options="masrafTurFiltreSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            data-test="masraf-filtre-tur"
            @change="masrafFiltreDegisti"
          />
        </div>
        <div class="filtre-alan filtre-alan--temizle">
          <Button
            :label="t('filo.filtreTemizle')"
            icon="pi pi-filter-slash"
            text
            size="small"
            data-test="masraf-filtre-temizle"
            @click="masrafFiltreTemizle"
          />
        </div>
      </div>

      <div
        v-if="masrafHata"
        class="fl-hata"
        role="alert"
        data-test="masraf-list-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ masrafHata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="masraflarYukle"
        />
      </div>
      <div
        v-else-if="masrafYukleniyor && !masraflar.length"
        class="fl-iskelet"
        aria-hidden="true"
      >
        <SkeletonLoader
          v-for="i in 3"
          :key="i"
          :count="1"
          height="72px"
        />
      </div>
      <EmptyState
        v-else-if="!masraflar.length"
        yuzey
        icon="pi pi-receipt"
        :message="t('filo.masrafListeBos')"
        :sub-message="t('filo.masrafListeBosAlt')"
        data-test="masraf-liste-bos"
      />
      <template v-else>
        <div class="fl-tablo-alan">
          <table
            class="fl-tablo"
            data-test="masraf-listesi"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('filo.arac') }}
                </th>
                <th scope="col">
                  {{ t('filo.tarih') }}
                </th>
                <th scope="col">
                  {{ t('filo.tur') }}
                </th>
                <th scope="col">
                  {{ t('filo.aciklama') }}
                </th>
                <th
                  scope="col"
                  class="fl-sayi"
                >
                  {{ t('filo.tutar') }}
                </th>
                <th scope="col">
                  {{ t('filo.belgeNo') }}
                </th>
                <th scope="col">
                  {{ t('common.actions') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="masraf in masraflar"
                :key="masraf.id"
                :data-test="`masraf-satir-${masraf.id}`"
              >
                <td>{{ masraf.aracPlaka || masraf.plaka || '-' }}</td>
                <td>{{ formatTarih(masraf.tarih) }}</td>
                <td>{{ masrafTuruEtiketi(masraf.tur) }}</td>
                <td>{{ masraf.aciklama || '-' }}</td>
                <td class="fl-sayi">
                  {{ formatPara(masraf.tutar) }}
                </td>
                <td>{{ masraf.belgeNo || '-' }}</td>
                <td>
                  <div
                    v-if="yazabilir"
                    class="fl-satir-aksiyon"
                  >
                    <Button
                      :label="t('common.edit')"
                      icon="pi pi-pencil"
                      size="small"
                      outlined
                      :data-test="`masraf-duzenle-${masraf.id}`"
                      @click="masrafDuzenleAc(masraf)"
                    />
                    <Button
                      :label="t('common.delete')"
                      icon="pi pi-trash"
                      size="small"
                      text
                      severity="danger"
                      :data-test="`masraf-sil-${masraf.id}`"
                      @click="masrafSilOnayAc(masraf)"
                    />
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
        <div
          v-if="masrafToplamSayfa > 1"
          class="fl-sayfalama"
          data-test="masraf-sayfalama"
        >
          <Button
            icon="pi pi-chevron-left"
            :aria-label="t('filo.sayfaOnceki')"
            outlined
            size="small"
            :disabled="masrafSayfa <= 0"
            data-test="masraf-sayfa-onceki"
            @click="masrafSayfaDegistir(masrafSayfa - 1)"
          />
          <span class="sayfa-bilgi">
            {{ t('filo.sayfaBilgi', { sayfa: masrafSayfa + 1, toplam: masrafToplamSayfa }) }}
          </span>
          <Button
            icon="pi pi-chevron-right"
            :aria-label="t('filo.sayfaSonraki')"
            outlined
            size="small"
            :disabled="masrafSayfa + 1 >= masrafToplamSayfa"
            data-test="masraf-sayfa-sonraki"
            @click="masrafSayfaDegistir(masrafSayfa + 1)"
          />
        </div>
      </template>
    </section>

    <!-- ================= SIGORTALAR ================= -->
    <section
      v-else-if="aktifSekme === 'sigortalar'"
      id="filo-panel-sigortalar"
      class="fl-panel"
      role="tabpanel"
      aria-labelledby="filo-tab-sigortalar"
    >
      <div class="fl-filtreler fl-filtreler--tek">
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="sigorta-filtre-arac"
          >{{ t('filo.arac') }}</label>
          <Select
            v-model="sigortaFiltre.aracId"
            input-id="sigorta-filtre-arac"
            :aria-label="t('filo.arac')"
            :options="aracSecenekListesi"
            option-label="label"
            option-value="value"
            class="w-full"
            data-test="sigorta-filtre-arac"
            @change="sigortaFiltreDegisti"
          />
        </div>
        <div class="filtre-alan filtre-alan--temizle">
          <Button
            :label="t('filo.filtreTemizle')"
            icon="pi pi-filter-slash"
            text
            size="small"
            data-test="sigorta-filtre-temizle"
            @click="sigortaFiltreTemizle"
          />
        </div>
      </div>

      <div
        v-if="sigortaHata"
        class="fl-hata"
        role="alert"
        data-test="sigorta-list-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ sigortaHata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="sigortalarYukle"
        />
      </div>
      <div
        v-else-if="sigortaYukleniyor && !sigortalar.length"
        class="fl-iskelet"
        aria-hidden="true"
      >
        <SkeletonLoader
          v-for="i in 3"
          :key="i"
          :count="1"
          height="72px"
        />
      </div>
      <EmptyState
        v-else-if="!sigortalar.length"
        yuzey
        icon="pi pi-shield"
        :message="t('filo.sigortaListeBos')"
        :sub-message="t('filo.sigortaListeBosAlt')"
        data-test="sigorta-liste-bos"
      />
      <template v-else>
        <div class="fl-tablo-alan">
          <table
            class="fl-tablo"
            data-test="sigorta-listesi"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('filo.arac') }}
                </th>
                <th scope="col">
                  {{ t('filo.tur') }}
                </th>
                <th scope="col">
                  {{ t('filo.sirketAdi') }}
                </th>
                <th scope="col">
                  {{ t('filo.policeNo') }}
                </th>
                <th scope="col">
                  {{ t('filo.baslangicTarihi') }}
                </th>
                <th scope="col">
                  {{ t('filo.bitisTarihi') }}
                </th>
                <th
                  scope="col"
                  class="fl-sayi"
                >
                  {{ t('filo.tutar') }}
                </th>
                <th scope="col">
                  {{ t('common.actions') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="sigorta in sigortalar"
                :key="sigorta.id"
                :data-test="`sigorta-satir-${sigorta.id}`"
              >
                <td>{{ sigorta.aracPlaka || sigorta.plaka || '-' }}</td>
                <td>{{ sigortaTuruEtiketi(sigorta.tur) }}</td>
                <td>{{ sigorta.sirketAdi || '-' }}</td>
                <td>{{ sigorta.policeNo || '-' }}</td>
                <td>{{ formatTarih(sigorta.baslangicTarihi) }}</td>
                <td>{{ formatTarih(sigorta.bitisTarihi) }}</td>
                <td class="fl-sayi">
                  {{ formatPara(sigorta.tutar) }}
                </td>
                <td>
                  <div
                    v-if="yazabilir"
                    class="fl-satir-aksiyon"
                  >
                    <Button
                      :label="t('common.edit')"
                      icon="pi pi-pencil"
                      size="small"
                      outlined
                      :data-test="`sigorta-duzenle-${sigorta.id}`"
                      @click="sigortaDuzenleAc(sigorta)"
                    />
                    <Button
                      :label="t('common.delete')"
                      icon="pi pi-trash"
                      size="small"
                      text
                      severity="danger"
                      :data-test="`sigorta-sil-${sigorta.id}`"
                      @click="sigortaSilOnayAc(sigorta)"
                    />
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
        <div
          v-if="sigortaToplamSayfa > 1"
          class="fl-sayfalama"
          data-test="sigorta-sayfalama"
        >
          <Button
            icon="pi pi-chevron-left"
            :aria-label="t('filo.sayfaOnceki')"
            outlined
            size="small"
            :disabled="sigortaSayfa <= 0"
            data-test="sigorta-sayfa-onceki"
            @click="sigortaSayfaDegistir(sigortaSayfa - 1)"
          />
          <span class="sayfa-bilgi">
            {{ t('filo.sayfaBilgi', { sayfa: sigortaSayfa + 1, toplam: sigortaToplamSayfa }) }}
          </span>
          <Button
            icon="pi pi-chevron-right"
            :aria-label="t('filo.sayfaSonraki')"
            outlined
            size="small"
            :disabled="sigortaSayfa + 1 >= sigortaToplamSayfa"
            data-test="sigorta-sayfa-sonraki"
            @click="sigortaSayfaDegistir(sigortaSayfa + 1)"
          />
        </div>
      </template>
    </section>

    <!-- ================= RAPORLAR ================= -->
    <section
      v-else
      id="filo-panel-raporlar"
      class="fl-panel"
      role="tabpanel"
      aria-labelledby="filo-tab-raporlar"
    >
      <div class="fl-filtreler fl-filtreler--iki">
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="rapor-baslangic"
          >{{ t('filo.baslangicTarihi') }}</label>
          <DatePicker
            v-model="raporFiltre.baslangic"
            input-id="rapor-baslangic"
            date-format="dd.mm.yy"
            :aria-label="t('filo.baslangicTarihi')"
            class="w-full"
            data-test="rapor-baslangic"
          />
        </div>
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="rapor-bitis"
          >{{ t('filo.bitisTarihi') }}</label>
          <DatePicker
            v-model="raporFiltre.bitis"
            input-id="rapor-bitis"
            date-format="dd.mm.yy"
            :aria-label="t('filo.bitisTarihi')"
            class="w-full"
            data-test="rapor-bitis"
          />
        </div>
        <div class="filtre-alan filtre-alan--temizle">
          <Button
            :label="t('filo.raporla')"
            icon="pi pi-chart-bar"
            size="small"
            :loading="raporYukleniyor"
            data-test="rapor-uygula"
            @click="raporYukle"
          />
        </div>
      </div>

      <div
        v-if="raporHata"
        class="fl-hata"
        role="alert"
        data-test="rapor-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ raporHata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="raporYukle"
        />
      </div>
      <div
        v-else-if="raporYukleniyor && !rapor"
        class="fl-iskelet"
        aria-hidden="true"
      >
        <SkeletonLoader
          v-for="i in 2"
          :key="i"
          :count="1"
          height="120px"
        />
      </div>
      <EmptyState
        v-else-if="!rapor"
        yuzey
        icon="pi pi-chart-bar"
        :message="t('filo.raporBos')"
        :sub-message="t('filo.raporBosAlt')"
        data-test="rapor-bos"
      />
      <template v-else>
        <div
          class="fl-rapor-ozet"
          data-test="rapor-ozet"
        >
          <div class="fl-rapor-kart">
            <span class="fl-rapor-etiket">{{ t('filo.kpiArac') }}</span>
            <strong class="fl-rapor-deger">{{ rapor.ozet?.aracSayisi ?? 0 }}</strong>
          </div>
          <div class="fl-rapor-kart">
            <span class="fl-rapor-etiket">{{ t('filo.kpiYakit') }}</span>
            <strong class="fl-rapor-deger">{{ formatPara(rapor.ozet?.yakitTutari ?? 0) }}</strong>
          </div>
          <div class="fl-rapor-kart">
            <span class="fl-rapor-etiket">{{ t('filo.kpiBakim') }}</span>
            <strong class="fl-rapor-deger">{{ formatPara(rapor.ozet?.bakimTutari ?? 0) }}</strong>
          </div>
          <div class="fl-rapor-kart">
            <span class="fl-rapor-etiket">{{ t('filo.kpiMasraf') }}</span>
            <strong class="fl-rapor-deger">{{ formatPara(rapor.ozet?.masrafTutari ?? 0) }}</strong>
          </div>
          <div class="fl-rapor-kart">
            <span class="fl-rapor-etiket">{{ t('filo.kpiToplamGider') }}</span>
            <strong class="fl-rapor-deger">{{ formatPara(rapor.ozet?.toplamGider ?? 0) }}</strong>
          </div>
          <div class="fl-rapor-kart">
            <span class="fl-rapor-etiket">{{ t('filo.toplamKm') }}</span>
            <strong class="fl-rapor-deger">{{ formatSayi(rapor.ozet?.toplamKm ?? 0, { maximumFractionDigits: 0 }) }}</strong>
          </div>
          <div class="fl-rapor-kart">
            <span class="fl-rapor-etiket">{{ t('filo.ortalamaTuketim') }}</span>
            <strong class="fl-rapor-deger">{{ rapor.ozet?.ortalamaTuketim != null ? formatSayi(rapor.ozet.ortalamaTuketim, { maximumFractionDigits: 2 }) : '-' }}</strong>
          </div>
        </div>

        <h3 class="fl-bolum-baslik">
          {{ t('filo.raporAracBazli') }}
        </h3>
        <div class="fl-tablo-alan">
          <table
            class="fl-tablo"
            data-test="rapor-arac-tablo"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('filo.arac') }}
                </th>
                <th
                  scope="col"
                  class="fl-sayi"
                >
                  {{ t('filo.yakit') }}
                </th>
                <th
                  scope="col"
                  class="fl-sayi"
                >
                  {{ t('filo.bakim') }}
                </th>
                <th
                  scope="col"
                  class="fl-sayi"
                >
                  {{ t('filo.masraf') }}
                </th>
                <th
                  scope="col"
                  class="fl-sayi"
                >
                  {{ t('filo.toplam') }}
                </th>
                <th
                  scope="col"
                  class="fl-sayi"
                >
                  {{ t('filo.km') }}
                </th>
                <th
                  scope="col"
                  class="fl-sayi"
                >
                  {{ t('filo.ortalamaTuketim') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="satir in rapor.aracBazli || []"
                :key="satir.aracId"
              >
                <td>
                  <span class="fl-hucre-ana">{{ satir.plaka || '-' }}</span>
                  <span class="fl-hucre-alt">{{ [satir.marka, satir.model].filter(Boolean).join(' ') }}</span>
                </td>
                <td class="fl-sayi">
                  {{ formatPara(satir.yakitTutari ?? 0) }}
                </td>
                <td class="fl-sayi">
                  {{ formatPara(satir.bakimTutari ?? 0) }}
                </td>
                <td class="fl-sayi">
                  {{ formatPara(satir.masrafTutari ?? 0) }}
                </td>
                <td class="fl-sayi">
                  {{ formatPara(satir.toplamGider ?? 0) }}
                </td>
                <td class="fl-sayi">
                  {{ formatSayi(satir.toplamKm ?? 0, { maximumFractionDigits: 0 }) }}
                </td>
                <td class="fl-sayi">
                  {{ satir.ortalamaTuketim != null ? formatSayi(satir.ortalamaTuketim, { maximumFractionDigits: 2 }) : '-' }}
                </td>
              </tr>
              <tr v-if="!(rapor.aracBazli || []).length">
                <td colspan="7">
                  {{ t('filo.raporKayitYok') }}
                </td>
              </tr>
            </tbody>
          </table>
        </div>

        <h3 class="fl-bolum-baslik">
          {{ t('filo.raporAylik') }}
        </h3>
        <div class="fl-tablo-alan">
          <table
            class="fl-tablo"
            data-test="rapor-aylik-tablo"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('filo.ay') }}
                </th>
                <th
                  scope="col"
                  class="fl-sayi"
                >
                  {{ t('filo.yakit') }}
                </th>
                <th
                  scope="col"
                  class="fl-sayi"
                >
                  {{ t('filo.bakim') }}
                </th>
                <th
                  scope="col"
                  class="fl-sayi"
                >
                  {{ t('filo.masraf') }}
                </th>
                <th
                  scope="col"
                  class="fl-sayi"
                >
                  {{ t('filo.toplam') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="satir in rapor.aylik || []"
                :key="satir.ay"
              >
                <td>{{ ayEtiketi(satir.ay) }}</td>
                <td class="fl-sayi">
                  {{ formatPara(satir.yakitTutari ?? 0) }}
                </td>
                <td class="fl-sayi">
                  {{ formatPara(satir.bakimTutari ?? 0) }}
                </td>
                <td class="fl-sayi">
                  {{ formatPara(satir.masrafTutari ?? 0) }}
                </td>
                <td class="fl-sayi">
                  {{ formatPara(satir.toplam ?? 0) }}
                </td>
              </tr>
              <tr v-if="!(rapor.aylik || []).length">
                <td colspan="5">
                  {{ t('filo.raporKayitYok') }}
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </template>
    </section>

    <!-- ================= ARAC DETAY ================= -->
    <AppDialog
      v-model:visible="aracDetay.gorunur"
      :header="t('filo.aracDetayBaslik')"
      size="xl"
      data-test="arac-detay-dialog"
    >
      <div
        v-if="aracDetay.yukleniyor"
        class="fl-durum"
        role="status"
        aria-live="polite"
      >
        <i
          class="pi pi-spin pi-spinner"
          aria-hidden="true"
        />
        <span>{{ t('filo.aracDetayYukleniyor') }}</span>
      </div>
      <div
        v-else-if="aracDetay.hata"
        class="fl-hata"
        role="alert"
        data-test="arac-detay-hata"
      >
        <span>{{ aracDetay.hata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="aracDetayYenile"
        />
      </div>
      <template v-else-if="aracDetay.arac">
        <div class="fl-detay-ust">
          <div class="fl-etiketler">
            <span class="fl-plaka">{{ aracDetay.arac.plaka || '-' }}</span>
            <strong class="fl-ad">{{ [aracDetay.arac.marka, aracDetay.arac.model, aracDetay.arac.yil].filter(Boolean).join(' ') || '-' }}</strong>
            <Tag
              :value="aracDurumEtiketi(aracDetay.arac.durum)"
              :severity="aracDurumSeverity(aracDetay.arac.durum)"
            />
          </div>
        </div>
        <div
          class="fl-rapor-ozet"
          data-test="arac-detay-ozet"
        >
          <div class="fl-rapor-kart">
            <span class="fl-rapor-etiket">{{ t('filo.kpiYakit') }}</span>
            <strong class="fl-rapor-deger">{{ formatPara(aracDetay.ozet?.yakitTutari ?? 0) }}</strong>
          </div>
          <div class="fl-rapor-kart">
            <span class="fl-rapor-etiket">{{ t('filo.kpiBakim') }}</span>
            <strong class="fl-rapor-deger">{{ formatPara(aracDetay.ozet?.bakimTutari ?? 0) }}</strong>
          </div>
          <div class="fl-rapor-kart">
            <span class="fl-rapor-etiket">{{ t('filo.kpiMasraf') }}</span>
            <strong class="fl-rapor-deger">{{ formatPara(aracDetay.ozet?.masrafTutari ?? 0) }}</strong>
          </div>
          <div class="fl-rapor-kart">
            <span class="fl-rapor-etiket">{{ t('filo.kpiToplamGider') }}</span>
            <strong class="fl-rapor-deger">{{ formatPara(aracDetay.ozet?.toplamGider ?? 0) }}</strong>
          </div>
          <div class="fl-rapor-kart">
            <span class="fl-rapor-etiket">{{ t('filo.ortalamaTuketim') }}</span>
            <strong class="fl-rapor-deger">{{ aracDetay.ozet?.ortalamaTuketim != null ? formatSayi(aracDetay.ozet.ortalamaTuketim, { maximumFractionDigits: 2 }) : '-' }}</strong>
          </div>
        </div>

        <dl class="fl-detay-grid">
          <div class="fl-detay-alan">
            <dt>{{ t('filo.tur') }}</dt>
            <dd>{{ aracTurEtiketi(aracDetay.arac.tur) }}</dd>
          </div>
          <div class="fl-detay-alan">
            <dt>{{ t('filo.yakitTipi') }}</dt>
            <dd>{{ yakitTipiEtiketi(aracDetay.arac.yakitTipi) }}</dd>
          </div>
          <div class="fl-detay-alan">
            <dt>{{ t('filo.guncelKm') }}</dt>
            <dd>{{ aracDetay.arac.guncelKm != null ? formatSayi(aracDetay.arac.guncelKm, { maximumFractionDigits: 0 }) : '-' }}</dd>
          </div>
          <div class="fl-detay-alan">
            <dt>{{ t('filo.surucu') }}</dt>
            <dd>{{ aracDetay.arac.surucuAd || '-' }}</dd>
          </div>
          <div class="fl-detay-alan">
            <dt>{{ t('filo.sigortaBitis') }}</dt>
            <dd>{{ formatTarih(aracDetay.arac.sigortaBitis) }}</dd>
          </div>
          <div class="fl-detay-alan">
            <dt>{{ t('filo.kaskoBitis') }}</dt>
            <dd>{{ formatTarih(aracDetay.arac.kaskoBitis) }}</dd>
          </div>
          <div class="fl-detay-alan">
            <dt>{{ t('filo.muayeneBitis') }}</dt>
            <dd>{{ formatTarih(aracDetay.arac.muayeneBitis) }}</dd>
          </div>
          <div class="fl-detay-alan">
            <dt>{{ t('filo.alisTarihi') }}</dt>
            <dd>{{ formatTarih(aracDetay.arac.alisTarihi) }}</dd>
          </div>
          <div
            v-if="aracDetay.arac.aciklama"
            class="fl-detay-alan fl-detay-alan--genis"
          >
            <dt>{{ t('filo.aciklama') }}</dt>
            <dd class="fl-detay-icerik">
              {{ aracDetay.arac.aciklama }}
            </dd>
          </div>
        </dl>

        <div class="fl-bolum-ust">
          <h3 class="fl-bolum-baslik">
            {{ t('filo.suruculer') }}
          </h3>
          <Button
            v-if="yazabilir"
            :label="t('filo.ekle')"
            icon="pi pi-plus"
            size="small"
            outlined
            data-test="arac-surucu-ekle"
            @click="surucuYeniAc(aracDetay.arac.id)"
          />
        </div>
        <div class="fl-tablo-alan">
          <table
            class="fl-tablo"
            data-test="arac-suruculer"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('filo.adSoyad') }}
                </th>
                <th scope="col">
                  {{ t('filo.telefon') }}
                </th>
                <th scope="col">
                  {{ t('filo.ehliyet') }}
                </th>
                <th scope="col">
                  {{ t('filo.durum') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="surucu in aracDetay.suruculer"
                :key="surucu.id"
              >
                <td>{{ surucu.adSoyad || [surucu.ad, surucu.soyad].filter(Boolean).join(' ') || '-' }}</td>
                <td>{{ surucu.telefon || '-' }}</td>
                <td>{{ [surucu.ehliyetSinifi, surucu.ehliyetNo].filter(Boolean).join(' ') || '-' }}</td>
                <td>
                  <Tag
                    :value="surucu.aktif ? t('filo.aktif') : t('filo.pasif')"
                    :severity="surucu.aktif ? 'success' : 'secondary'"
                  />
                </td>
              </tr>
              <tr v-if="!aracDetay.suruculer.length">
                <td colspan="4">
                  {{ t('filo.surucuYok') }}
                </td>
              </tr>
            </tbody>
          </table>
        </div>

        <div class="fl-bolum-ust">
          <h3 class="fl-bolum-baslik">
            {{ t('filo.bakimlar') }}
          </h3>
          <Button
            v-if="yazabilir"
            :label="t('filo.ekle')"
            icon="pi pi-plus"
            size="small"
            outlined
            data-test="arac-bakim-ekle"
            @click="bakimYeniAc(aracDetay.arac.id)"
          />
        </div>
        <div class="fl-tablo-alan">
          <table
            class="fl-tablo"
            data-test="arac-bakimlar"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('filo.tur') }}
                </th>
                <th scope="col">
                  {{ t('filo.tarih') }}
                </th>
                <th
                  scope="col"
                  class="fl-sayi"
                >
                  {{ t('filo.tutar') }}
                </th>
                <th scope="col">
                  {{ t('filo.durum') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="bakim in aracDetay.bakimlar"
                :key="bakim.id"
              >
                <td>{{ bakimTuruEtiketi(bakim.tur) }}</td>
                <td>{{ formatTarih(bakim.tarih) }}</td>
                <td class="fl-sayi">
                  {{ formatPara(bakim.tutar) }}
                </td>
                <td>
                  <Tag
                    :value="bakimDurumEtiketi(bakim.durum)"
                    :severity="bakimDurumSeverity(bakim.durum)"
                  />
                </td>
              </tr>
              <tr v-if="!aracDetay.bakimlar.length">
                <td colspan="4">
                  {{ t('filo.bakimYok') }}
                </td>
              </tr>
            </tbody>
          </table>
        </div>

        <div class="fl-bolum-ust">
          <h3 class="fl-bolum-baslik">
            {{ t('filo.yakitKayitlari') }}
          </h3>
          <Button
            v-if="yazabilir"
            :label="t('filo.ekle')"
            icon="pi pi-plus"
            size="small"
            outlined
            data-test="arac-yakit-ekle"
            @click="yakitYeniAc(aracDetay.arac.id)"
          />
        </div>
        <div class="fl-tablo-alan">
          <table
            class="fl-tablo"
            data-test="arac-yakitlar"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('filo.tarih') }}
                </th>
                <th
                  scope="col"
                  class="fl-sayi"
                >
                  {{ t('filo.km') }}
                </th>
                <th
                  scope="col"
                  class="fl-sayi"
                >
                  {{ t('filo.litre') }}
                </th>
                <th
                  scope="col"
                  class="fl-sayi"
                >
                  {{ t('filo.tutar') }}
                </th>
                <th scope="col">
                  {{ t('filo.istasyon') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="yakit in aracDetay.yakitlar"
                :key="yakit.id"
              >
                <td>{{ formatTarih(yakit.tarih) }}</td>
                <td class="fl-sayi">
                  {{ yakit.km != null ? formatSayi(yakit.km, { maximumFractionDigits: 0 }) : '-' }}
                </td>
                <td class="fl-sayi">
                  {{ yakit.litre != null ? formatSayi(yakit.litre, { maximumFractionDigits: 2 }) : '-' }}
                </td>
                <td class="fl-sayi">
                  {{ formatPara(yakit.tutar) }}
                </td>
                <td>{{ yakit.istasyon || '-' }}</td>
              </tr>
              <tr v-if="!aracDetay.yakitlar.length">
                <td colspan="5">
                  {{ t('filo.yakitKaydiYok') }}
                </td>
              </tr>
            </tbody>
          </table>
        </div>

        <div class="fl-bolum-ust">
          <h3 class="fl-bolum-baslik">
            {{ t('filo.masrafKayitlari') }}
          </h3>
          <Button
            v-if="yazabilir"
            :label="t('filo.ekle')"
            icon="pi pi-plus"
            size="small"
            outlined
            data-test="arac-masraf-ekle"
            @click="masrafYeniAc(aracDetay.arac.id)"
          />
        </div>
        <div class="fl-tablo-alan">
          <table
            class="fl-tablo"
            data-test="arac-masraflar"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('filo.tarih') }}
                </th>
                <th scope="col">
                  {{ t('filo.tur') }}
                </th>
                <th scope="col">
                  {{ t('filo.aciklama') }}
                </th>
                <th
                  scope="col"
                  class="fl-sayi"
                >
                  {{ t('filo.tutar') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="masraf in aracDetay.masraflar"
                :key="masraf.id"
              >
                <td>{{ formatTarih(masraf.tarih) }}</td>
                <td>{{ masrafTuruEtiketi(masraf.tur) }}</td>
                <td>{{ masraf.aciklama || '-' }}</td>
                <td class="fl-sayi">
                  {{ formatPara(masraf.tutar) }}
                </td>
              </tr>
              <tr v-if="!aracDetay.masraflar.length">
                <td colspan="4">
                  {{ t('filo.masrafKaydiYok') }}
                </td>
              </tr>
            </tbody>
          </table>
        </div>

        <div class="fl-bolum-ust">
          <h3 class="fl-bolum-baslik">
            {{ t('filo.sigortalar') }}
          </h3>
          <Button
            v-if="yazabilir"
            :label="t('filo.ekle')"
            icon="pi pi-plus"
            size="small"
            outlined
            data-test="arac-sigorta-ekle"
            @click="sigortaYeniAc(aracDetay.arac.id)"
          />
        </div>
        <div class="fl-tablo-alan">
          <table
            class="fl-tablo"
            data-test="arac-sigortalar"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('filo.tur') }}
                </th>
                <th scope="col">
                  {{ t('filo.sirketAdi') }}
                </th>
                <th scope="col">
                  {{ t('filo.policeNo') }}
                </th>
                <th scope="col">
                  {{ t('filo.bitisTarihi') }}
                </th>
                <th
                  scope="col"
                  class="fl-sayi"
                >
                  {{ t('filo.tutar') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="sigorta in aracDetay.sigortalar"
                :key="sigorta.id"
              >
                <td>{{ sigortaTuruEtiketi(sigorta.tur) }}</td>
                <td>{{ sigorta.sirketAdi || '-' }}</td>
                <td>{{ sigorta.policeNo || '-' }}</td>
                <td>{{ formatTarih(sigorta.bitisTarihi) }}</td>
                <td class="fl-sayi">
                  {{ formatPara(sigorta.tutar) }}
                </td>
              </tr>
              <tr v-if="!aracDetay.sigortalar.length">
                <td colspan="5">
                  {{ t('filo.sigortaYok') }}
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </template>
      <template #footer>
        <Button
          :label="t('common.close')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="arac-detay-kapat"
          @click="aracDetay.gorunur = false"
        />
      </template>
    </AppDialog>

    <!-- ================= ARAC FORM ================= -->
    <AppDialog
      v-model:visible="aracFormGorunur"
      :header="aracForm.id ? t('filo.aracDuzenle') : t('filo.yeniArac')"
      size="lg"
      data-test="arac-form-dialog"
    >
      <form
        class="form-grid"
        novalidate
        data-test="arac-form"
        @submit.prevent="aracKaydet"
      >
        <div class="form-iki-kolon">
          <FormField
            :label="t('filo.plaka')"
            :required="true"
            :error="aracFormHata.plaka"
          >
            <template #default="{ id, hataId, hatali }">
              <InputText
                :id="id"
                v-model="aracForm.plaka"
                class="w-full"
                :invalid="hatali"
                :aria-describedby="hatali ? hataId : undefined"
                data-test="arac-plaka"
              />
            </template>
          </FormField>
          <FormField :label="t('filo.renk')">
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="aracForm.renk"
                class="w-full"
                data-test="arac-renk"
              />
            </template>
          </FormField>
        </div>
        <div class="form-iki-kolon">
          <FormField :label="t('filo.marka')">
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="aracForm.marka"
                class="w-full"
                data-test="arac-marka"
              />
            </template>
          </FormField>
          <FormField :label="t('filo.model')">
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="aracForm.model"
                class="w-full"
                data-test="arac-model"
              />
            </template>
          </FormField>
        </div>
        <div class="form-iki-kolon">
          <FormField :label="t('filo.yil')">
            <template #default="{ id }">
              <InputNumber
                v-model="aracForm.yil"
                :input-id="id"
                :aria-label="t('filo.yil')"
                :min="1900"
                :max="2100"
                :min-fraction-digits="0"
                :max-fraction-digits="0"
                class="w-full"
                data-test="arac-yil"
              />
            </template>
          </FormField>
          <FormField :label="t('filo.guncelKm')">
            <template #default="{ id }">
              <InputNumber
                v-model="aracForm.guncelKm"
                :input-id="id"
                :aria-label="t('filo.guncelKm')"
                :min="0"
                :max-fraction-digits="0"
                class="w-full"
                data-test="arac-guncel-km"
              />
            </template>
          </FormField>
        </div>
        <div class="form-iki-kolon">
          <FormField :label="t('filo.tur')">
            <template #default="{ id, etiketId }">
              <Select
                v-model="aracForm.tur"
                :input-id="id"
                :options="aracTurSecenekleri"
                option-label="label"
                option-value="value"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="arac-tur"
              />
            </template>
          </FormField>
          <FormField :label="t('filo.yakitTipi')">
            <template #default="{ id, etiketId }">
              <Select
                v-model="aracForm.yakitTipi"
                :input-id="id"
                :options="yakitTipiSecenekleri"
                option-label="label"
                option-value="value"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="arac-yakit-tipi"
              />
            </template>
          </FormField>
        </div>
        <div class="form-iki-kolon">
          <FormField :label="t('filo.sasiNo')">
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="aracForm.sasiNo"
                class="w-full"
                data-test="arac-sasi"
              />
            </template>
          </FormField>
          <FormField :label="t('filo.motorNo')">
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="aracForm.motorNo"
                class="w-full"
                data-test="arac-motor"
              />
            </template>
          </FormField>
        </div>
        <div class="form-iki-kolon">
          <FormField :label="t('filo.alisTarihi')">
            <template #default="{ id }">
              <DatePicker
                v-model="aracForm.alisTarihi"
                :input-id="id"
                date-format="dd.mm.yy"
                :aria-label="t('filo.alisTarihi')"
                class="w-full"
                data-test="arac-alis-tarihi"
              />
            </template>
          </FormField>
          <FormField :label="t('filo.alisFiyati')">
            <template #default="{ id }">
              <InputNumber
                v-model="aracForm.alisFiyati"
                :input-id="id"
                :aria-label="t('filo.alisFiyati')"
                :min="0"
                :max-fraction-digits="2"
                class="w-full"
                data-test="arac-alis-fiyati"
              />
            </template>
          </FormField>
        </div>
        <FormField :label="t('filo.surucu')">
          <template #default="{ id, etiketId }">
            <Select
              v-model="aracForm.surucuPersonelId"
              :input-id="id"
              :options="personelSecenekListesi"
              option-label="label"
              option-value="value"
              filter
              show-clear
              :aria-labelledby="etiketId"
              class="w-full"
              data-test="arac-surucu"
              @filter="personelAra"
            />
          </template>
        </FormField>
        <div class="form-iki-kolon">
          <FormField :label="t('filo.sigortaBitis')">
            <template #default="{ id }">
              <DatePicker
                v-model="aracForm.sigortaBitis"
                :input-id="id"
                date-format="dd.mm.yy"
                :aria-label="t('filo.sigortaBitis')"
                class="w-full"
                data-test="arac-sigorta"
              />
            </template>
          </FormField>
          <FormField :label="t('filo.kaskoBitis')">
            <template #default="{ id }">
              <DatePicker
                v-model="aracForm.kaskoBitis"
                :input-id="id"
                date-format="dd.mm.yy"
                :aria-label="t('filo.kaskoBitis')"
                class="w-full"
                data-test="arac-kasko"
              />
            </template>
          </FormField>
        </div>
        <FormField :label="t('filo.muayeneBitis')">
          <template #default="{ id }">
            <DatePicker
              v-model="aracForm.muayeneBitis"
              :input-id="id"
              date-format="dd.mm.yy"
              :aria-label="t('filo.muayeneBitis')"
              class="w-full"
              data-test="arac-muayene"
            />
          </template>
        </FormField>
        <FormField :label="t('filo.aciklama')">
          <template #default="{ id }">
            <Textarea
              :id="id"
              v-model="aracForm.aciklama"
              rows="2"
              class="w-full"
              data-test="arac-aciklama"
            />
          </template>
        </FormField>
        <p
          v-if="aracFormHata.genel"
          class="alan-hata"
          role="alert"
          data-test="arac-form-hata"
        >
          {{ aracFormHata.genel }}
        </p>
      </form>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="arac-form-vazgec"
          @click="aracFormGorunur = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="aracKaydediliyor"
          data-test="arac-kaydet"
          @click="aracKaydet"
        />
      </template>
    </AppDialog>

    <!-- ================= SURUCU FORM ================= -->
    <AppDialog
      v-model:visible="surucuFormGorunur"
      :header="surucuForm.id ? t('filo.surucuDuzenle') : t('filo.yeniSurucu')"
      size="md"
      data-test="surucu-form-dialog"
    >
      <form
        class="form-grid"
        novalidate
        data-test="surucu-form"
        @submit.prevent="surucuKaydet"
      >
        <div class="form-iki-kolon">
          <FormField
            :label="t('filo.ad')"
            :required="true"
            :error="surucuFormHata.ad"
          >
            <template #default="{ id, hataId, hatali }">
              <InputText
                :id="id"
                v-model="surucuForm.ad"
                class="w-full"
                :invalid="hatali"
                :aria-describedby="hatali ? hataId : undefined"
                data-test="surucu-ad"
              />
            </template>
          </FormField>
          <FormField :label="t('filo.soyad')">
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="surucuForm.soyad"
                class="w-full"
                data-test="surucu-soyad"
              />
            </template>
          </FormField>
        </div>
        <div class="form-iki-kolon">
          <FormField :label="t('filo.personel')">
            <template #default="{ id, etiketId }">
              <Select
                v-model="surucuForm.personelId"
                :input-id="id"
                :options="personelSecenekListesi"
                option-label="label"
                option-value="value"
                filter
                show-clear
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="surucu-personel"
                @filter="personelAra"
              />
            </template>
          </FormField>
          <FormField :label="t('filo.tcKimlik')">
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="surucuForm.tcKimlik"
                class="w-full"
                data-test="surucu-tc"
              />
            </template>
          </FormField>
        </div>
        <div class="form-iki-kolon">
          <FormField :label="t('filo.telefon')">
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="surucuForm.telefon"
                class="w-full"
                data-test="surucu-telefon"
              />
            </template>
          </FormField>
          <FormField :label="t('filo.arac')">
            <template #default="{ id, etiketId }">
              <Select
                v-model="surucuForm.aracId"
                :input-id="id"
                :options="aracSecenekListesi"
                option-label="label"
                option-value="value"
                show-clear
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="surucu-arac"
              />
            </template>
          </FormField>
        </div>
        <div class="form-iki-kolon">
          <FormField :label="t('filo.ehliyetSinifi')">
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="surucuForm.ehliyetSinifi"
                class="w-full"
                data-test="surucu-ehliyet-sinifi"
              />
            </template>
          </FormField>
          <FormField :label="t('filo.ehliyetNo')">
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="surucuForm.ehliyetNo"
                class="w-full"
                data-test="surucu-ehliyet-no"
              />
            </template>
          </FormField>
        </div>
        <FormField :label="t('filo.ehliyetBitis')">
          <template #default="{ id }">
            <DatePicker
              v-model="surucuForm.ehliyetBitis"
              :input-id="id"
              date-format="dd.mm.yy"
              :aria-label="t('filo.ehliyetBitis')"
              class="w-full"
              data-test="surucu-ehliyet-bitis"
            />
          </template>
        </FormField>
        <div class="fl-switch-alan">
          <ToggleSwitch
            v-model="surucuForm.aktif"
            input-id="surucu-aktif"
            :aria-label="t('filo.aktif')"
            data-test="surucu-aktif"
          />
          <label
            class="filtre-etiket"
            for="surucu-aktif"
          >{{ t('filo.aktif') }}</label>
        </div>
        <p
          v-if="surucuFormHata.genel"
          class="alan-hata"
          role="alert"
          data-test="surucu-form-hata"
        >
          {{ surucuFormHata.genel }}
        </p>
      </form>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="surucu-form-vazgec"
          @click="surucuFormGorunur = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="surucuKaydediliyor"
          data-test="surucu-kaydet"
          @click="surucuKaydet"
        />
      </template>
    </AppDialog>

    <!-- ================= BAKIM FORM ================= -->
    <AppDialog
      v-model:visible="bakimFormGorunur"
      :header="bakimForm.id ? t('filo.bakimDuzenle') : t('filo.yeniBakim')"
      size="md"
      data-test="bakim-form-dialog"
    >
      <form
        class="form-grid"
        novalidate
        data-test="bakim-form"
        @submit.prevent="bakimKaydet"
      >
        <div class="form-iki-kolon">
          <FormField
            :label="t('filo.arac')"
            :required="true"
            :error="bakimFormHata.aracId"
          >
            <template #default="{ id, etiketId }">
              <Select
                v-model="bakimForm.aracId"
                :input-id="id"
                :options="aracSecenekListesi"
                option-label="label"
                option-value="value"
                :placeholder="t('filo.aracSec')"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="bakim-arac"
              />
            </template>
          </FormField>
          <FormField :label="t('filo.tur')">
            <template #default="{ id, etiketId }">
              <Select
                v-model="bakimForm.tur"
                :input-id="id"
                :options="bakimTuruSecenekleri"
                option-label="label"
                option-value="value"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="bakim-tur"
              />
            </template>
          </FormField>
        </div>
        <div class="form-iki-kolon">
          <FormField :label="t('filo.tarih')">
            <template #default="{ id }">
              <DatePicker
                v-model="bakimForm.tarih"
                :input-id="id"
                date-format="dd.mm.yy"
                :aria-label="t('filo.tarih')"
                class="w-full"
                data-test="bakim-tarih"
              />
            </template>
          </FormField>
          <FormField :label="t('filo.km')">
            <template #default="{ id }">
              <InputNumber
                v-model="bakimForm.km"
                :input-id="id"
                :aria-label="t('filo.km')"
                :min="0"
                :max-fraction-digits="0"
                class="w-full"
                data-test="bakim-km"
              />
            </template>
          </FormField>
        </div>
        <div class="form-iki-kolon">
          <FormField :label="t('filo.tutar')">
            <template #default="{ id }">
              <InputNumber
                v-model="bakimForm.tutar"
                :input-id="id"
                :aria-label="t('filo.tutar')"
                :min="0"
                :max-fraction-digits="2"
                class="w-full"
                data-test="bakim-tutar"
              />
            </template>
          </FormField>
          <FormField :label="t('filo.servis')">
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="bakimForm.servis"
                class="w-full"
                data-test="bakim-servis"
              />
            </template>
          </FormField>
        </div>
        <FormField :label="t('filo.aciklama')">
          <template #default="{ id }">
            <Textarea
              :id="id"
              v-model="bakimForm.aciklama"
              rows="2"
              class="w-full"
              data-test="bakim-aciklama"
            />
          </template>
        </FormField>
        <div class="form-iki-kolon">
          <FormField :label="t('filo.sonrakiBakimKm')">
            <template #default="{ id }">
              <InputNumber
                v-model="bakimForm.sonrakiBakimKm"
                :input-id="id"
                :aria-label="t('filo.sonrakiBakimKm')"
                :min="0"
                :max-fraction-digits="0"
                class="w-full"
                data-test="bakim-sonraki-km"
              />
            </template>
          </FormField>
          <FormField :label="t('filo.sonrakiBakimTarihi')">
            <template #default="{ id }">
              <DatePicker
                v-model="bakimForm.sonrakiBakimTarihi"
                :input-id="id"
                date-format="dd.mm.yy"
                :aria-label="t('filo.sonrakiBakimTarihi')"
                class="w-full"
                data-test="bakim-sonraki-tarih"
              />
            </template>
          </FormField>
        </div>
        <FormField :label="t('filo.durum')">
          <template #default="{ id, etiketId }">
            <Select
              v-model="bakimForm.durum"
              :input-id="id"
              :options="bakimDurumSecenekleri"
              option-label="label"
              option-value="value"
              :aria-labelledby="etiketId"
              class="w-full"
              data-test="bakim-durum"
            />
          </template>
        </FormField>
        <p
          v-if="bakimFormHata.genel"
          class="alan-hata"
          role="alert"
          data-test="bakim-form-hata"
        >
          {{ bakimFormHata.genel }}
        </p>
      </form>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="bakim-form-vazgec"
          @click="bakimFormGorunur = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="bakimKaydediliyor"
          data-test="bakim-kaydet"
          @click="bakimKaydet"
        />
      </template>
    </AppDialog>

    <!-- ================= YAKIT FORM ================= -->
    <AppDialog
      v-model:visible="yakitFormGorunur"
      :header="yakitForm.id ? t('filo.yakitDuzenle') : t('filo.yeniYakit')"
      size="md"
      data-test="yakit-form-dialog"
    >
      <form
        class="form-grid"
        novalidate
        data-test="yakit-form"
        @submit.prevent="yakitKaydet"
      >
        <div class="form-iki-kolon">
          <FormField
            :label="t('filo.arac')"
            :required="true"
            :error="yakitFormHata.aracId"
          >
            <template #default="{ id, etiketId }">
              <Select
                v-model="yakitForm.aracId"
                :input-id="id"
                :options="aracSecenekListesi"
                option-label="label"
                option-value="value"
                :placeholder="t('filo.aracSec')"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="yakit-arac"
              />
            </template>
          </FormField>
          <FormField :label="t('filo.tarih')">
            <template #default="{ id }">
              <DatePicker
                v-model="yakitForm.tarih"
                :input-id="id"
                date-format="dd.mm.yy"
                :aria-label="t('filo.tarih')"
                class="w-full"
                data-test="yakit-tarih"
              />
            </template>
          </FormField>
        </div>
        <div class="form-iki-kolon">
          <FormField
            :label="t('filo.km')"
            :required="true"
            :error="yakitFormHata.km"
          >
            <template #default="{ id }">
              <InputNumber
                v-model="yakitForm.km"
                :input-id="id"
                :aria-label="t('filo.km')"
                :min="0"
                :max-fraction-digits="0"
                class="w-full"
                data-test="yakit-km"
              />
            </template>
          </FormField>
          <FormField
            :label="t('filo.litre')"
            :required="true"
            :error="yakitFormHata.litre"
          >
            <template #default="{ id }">
              <InputNumber
                v-model="yakitForm.litre"
                :input-id="id"
                :aria-label="t('filo.litre')"
                :min="0"
                :max-fraction-digits="2"
                class="w-full"
                data-test="yakit-litre"
              />
            </template>
          </FormField>
        </div>
        <div class="form-iki-kolon">
          <FormField :label="t('filo.birimFiyat')">
            <template #default="{ id }">
              <InputNumber
                v-model="yakitForm.birimFiyat"
                :input-id="id"
                :aria-label="t('filo.birimFiyat')"
                :min="0"
                :max-fraction-digits="4"
                class="w-full"
                data-test="yakit-birim-fiyat"
              />
            </template>
          </FormField>
          <FormField
            :label="t('filo.tutar')"
            :hint="t('filo.yakitTutarIpucu')"
          >
            <template #default="{ id }">
              <InputNumber
                v-model="yakitForm.tutar"
                :input-id="id"
                :aria-label="t('filo.tutar')"
                :min="0"
                :max-fraction-digits="2"
                class="w-full"
                data-test="yakit-tutar"
              />
            </template>
          </FormField>
        </div>
        <div class="form-iki-kolon">
          <FormField :label="t('filo.istasyon')">
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="yakitForm.istasyon"
                class="w-full"
                data-test="yakit-istasyon"
              />
            </template>
          </FormField>
          <FormField :label="t('filo.yakitTipi')">
            <template #default="{ id, etiketId }">
              <Select
                v-model="yakitForm.yakitTipi"
                :input-id="id"
                :options="yakitTipiSecenekleri"
                option-label="label"
                option-value="value"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="yakit-tipi"
              />
            </template>
          </FormField>
        </div>
        <div class="form-iki-kolon">
          <FormField :label="t('filo.fisNo')">
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="yakitForm.fisNo"
                class="w-full"
                data-test="yakit-fis-no"
              />
            </template>
          </FormField>
          <FormField :label="t('filo.aciklama')">
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="yakitForm.aciklama"
                class="w-full"
                data-test="yakit-aciklama"
              />
            </template>
          </FormField>
        </div>
        <p
          v-if="yakitFormHata.genel"
          class="alan-hata"
          role="alert"
          data-test="yakit-form-hata"
        >
          {{ yakitFormHata.genel }}
        </p>
      </form>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="yakit-form-vazgec"
          @click="yakitFormGorunur = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="yakitKaydediliyor"
          data-test="yakit-kaydet"
          @click="yakitKaydet"
        />
      </template>
    </AppDialog>

    <!-- ================= MASRAF FORM ================= -->
    <AppDialog
      v-model:visible="masrafFormGorunur"
      :header="masrafForm.id ? t('filo.masrafDuzenle') : t('filo.yeniMasraf')"
      size="md"
      data-test="masraf-form-dialog"
    >
      <form
        class="form-grid"
        novalidate
        data-test="masraf-form"
        @submit.prevent="masrafKaydet"
      >
        <div class="form-iki-kolon">
          <FormField
            :label="t('filo.arac')"
            :required="true"
            :error="masrafFormHata.aracId"
          >
            <template #default="{ id, etiketId }">
              <Select
                v-model="masrafForm.aracId"
                :input-id="id"
                :options="aracSecenekListesi"
                option-label="label"
                option-value="value"
                :placeholder="t('filo.aracSec')"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="masraf-arac"
              />
            </template>
          </FormField>
          <FormField :label="t('filo.tarih')">
            <template #default="{ id }">
              <DatePicker
                v-model="masrafForm.tarih"
                :input-id="id"
                date-format="dd.mm.yy"
                :aria-label="t('filo.tarih')"
                class="w-full"
                data-test="masraf-tarih"
              />
            </template>
          </FormField>
        </div>
        <div class="form-iki-kolon">
          <FormField :label="t('filo.tur')">
            <template #default="{ id, etiketId }">
              <Select
                v-model="masrafForm.tur"
                :input-id="id"
                :options="masrafTuruSecenekleri"
                option-label="label"
                option-value="value"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="masraf-tur"
              />
            </template>
          </FormField>
          <FormField
            :label="t('filo.tutar')"
            :required="true"
            :error="masrafFormHata.tutar"
          >
            <template #default="{ id }">
              <InputNumber
                v-model="masrafForm.tutar"
                :input-id="id"
                :aria-label="t('filo.tutar')"
                :min="0"
                :max-fraction-digits="2"
                class="w-full"
                data-test="masraf-tutar"
              />
            </template>
          </FormField>
        </div>
        <FormField :label="t('filo.aciklama')">
          <template #default="{ id }">
            <Textarea
              :id="id"
              v-model="masrafForm.aciklama"
              rows="2"
              class="w-full"
              data-test="masraf-aciklama"
            />
          </template>
        </FormField>
        <FormField :label="t('filo.belgeNo')">
          <template #default="{ id }">
            <InputText
              :id="id"
              v-model="masrafForm.belgeNo"
              class="w-full"
              data-test="masraf-belge-no"
            />
          </template>
        </FormField>
        <p
          v-if="masrafFormHata.genel"
          class="alan-hata"
          role="alert"
          data-test="masraf-form-hata"
        >
          {{ masrafFormHata.genel }}
        </p>
      </form>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="masraf-form-vazgec"
          @click="masrafFormGorunur = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="masrafKaydediliyor"
          data-test="masraf-kaydet"
          @click="masrafKaydet"
        />
      </template>
    </AppDialog>

    <!-- ================= SIGORTA FORM ================= -->
    <AppDialog
      v-model:visible="sigortaFormGorunur"
      :header="sigortaForm.id ? t('filo.sigortaDuzenle') : t('filo.yeniSigorta')"
      size="md"
      data-test="sigorta-form-dialog"
    >
      <form
        class="form-grid"
        novalidate
        data-test="sigorta-form"
        @submit.prevent="sigortaKaydet"
      >
        <div class="form-iki-kolon">
          <FormField
            :label="t('filo.arac')"
            :required="true"
            :error="sigortaFormHata.aracId"
          >
            <template #default="{ id, etiketId }">
              <Select
                v-model="sigortaForm.aracId"
                :input-id="id"
                :options="aracSecenekListesi"
                option-label="label"
                option-value="value"
                :placeholder="t('filo.aracSec')"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="sigorta-arac"
              />
            </template>
          </FormField>
          <FormField :label="t('filo.tur')">
            <template #default="{ id, etiketId }">
              <Select
                v-model="sigortaForm.tur"
                :input-id="id"
                :options="sigortaTuruSecenekleri"
                option-label="label"
                option-value="value"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="sigorta-tur"
              />
            </template>
          </FormField>
        </div>
        <div class="form-iki-kolon">
          <FormField :label="t('filo.sirketAdi')">
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="sigortaForm.sirketAdi"
                class="w-full"
                data-test="sigorta-sirket"
              />
            </template>
          </FormField>
          <FormField :label="t('filo.policeNo')">
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="sigortaForm.policeNo"
                class="w-full"
                data-test="sigorta-police"
              />
            </template>
          </FormField>
        </div>
        <div class="form-iki-kolon">
          <FormField :label="t('filo.baslangicTarihi')">
            <template #default="{ id }">
              <DatePicker
                v-model="sigortaForm.baslangicTarihi"
                :input-id="id"
                date-format="dd.mm.yy"
                :aria-label="t('filo.baslangicTarihi')"
                class="w-full"
                data-test="sigorta-baslangic"
              />
            </template>
          </FormField>
          <FormField :label="t('filo.bitisTarihi')">
            <template #default="{ id }">
              <DatePicker
                v-model="sigortaForm.bitisTarihi"
                :input-id="id"
                date-format="dd.mm.yy"
                :aria-label="t('filo.bitisTarihi')"
                class="w-full"
                data-test="sigorta-bitis"
              />
            </template>
          </FormField>
        </div>
        <div class="form-iki-kolon">
          <FormField :label="t('filo.tutar')">
            <template #default="{ id }">
              <InputNumber
                v-model="sigortaForm.tutar"
                :input-id="id"
                :aria-label="t('filo.tutar')"
                :min="0"
                :max-fraction-digits="2"
                class="w-full"
                data-test="sigorta-tutar"
              />
            </template>
          </FormField>
          <FormField :label="t('filo.aciklama')">
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="sigortaForm.aciklama"
                class="w-full"
                data-test="sigorta-aciklama"
              />
            </template>
          </FormField>
        </div>
        <p
          v-if="sigortaFormHata.genel"
          class="alan-hata"
          role="alert"
          data-test="sigorta-form-hata"
        >
          {{ sigortaFormHata.genel }}
        </p>
      </form>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="sigorta-form-vazgec"
          @click="sigortaFormGorunur = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="sigortaKaydediliyor"
          data-test="sigorta-kaydet"
          @click="sigortaKaydet"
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
import ToggleSwitch from 'primevue/toggleswitch'
import { filoAPI } from '../api/index.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { useAuthStore } from '../stores/authStore.js'
import { formatTarih, formatPara, formatSayi, getLocalDateString } from '../utils/format.js'

const { t } = useI18n()
const toastBildirim = useToastBildirim()
const authStore = useAuthStore()

const yazabilir = computed(() => {
  try {
    return Boolean(authStore.isAdmin || authStore.hasPermission?.('FILO_WRITE'))
  } catch {
    return false
  }
})

const ARAC_TURLERI = ['OTOMOBIL', 'KAMYONET', 'KAMYON', 'OTOBUS', 'MOTOSIKLET', 'IS_MAKINESI', 'DIGER']
const YAKIT_TIPLERI = ['BENZIN', 'DIZEL', 'LPG', 'ELEKTRIK', 'HIBRIT']
const ARAC_DURUMLARI = ['AKTIF', 'BAKIMDA', 'ARIZALI', 'HURDA', 'KIRADA']
const BAKIM_TURLERI = ['PERIYODIK', 'ARIZA', 'LASTIK', 'YAG', 'FREN', 'DIGER']
const BAKIM_DURUMLARI = ['PLANLANDI', 'TAMAMLANDI', 'IPTAL']
const MASRAF_TURLERI = ['OTOPARK', 'KOPRU_OTOYOL', 'SIGORTA', 'VERGI', 'CEZA', 'YIKAMA', 'KIRALAMA', 'DIGER']
const SIGORTA_TURLERI = ['TRAFIK', 'KASKO', 'DIGER']

const hataMetni = (hata, varsayilan) =>
  hata?.response?.data?.message || hata?.response?.data?.error || varsayilan
const sayiVeyaNull = (deger) => {
  if (deger === '' || deger === null || deger === undefined) return null
  const sayi = Number(deger)
  return Number.isFinite(sayi) ? sayi : null
}
const bosMetin = (deger) => String(deger ?? '').trim()
const tariheCevir = (deger) => {
  if (!deger) return null
  const d = deger instanceof Date ? deger : new Date(deger)
  return isNaN(d.getTime()) ? null : d
}
const tarihParam = (deger) => getLocalDateString(deger) || null
const olayDegeri = (olay) => (olay && typeof olay === 'object' && 'value' in olay ? olay.value : olay)

const bugunBaslangic = () => {
  const d = new Date()
  d.setHours(0, 0, 0, 0)
  return d
}
const bitisGunFarki = (tarih) => {
  const d = tariheCevir(tarih)
  if (!d) return null
  d.setHours(0, 0, 0, 0)
  return Math.round((d.getTime() - bugunBaslangic().getTime()) / 86400000)
}
const bitisDurumSeverity = (tarih) => {
  const gun = bitisGunFarki(tarih)
  if (gun == null) return null
  if (gun < 0) return 'danger'
  if (gun <= 30) return 'warn'
  return 'secondary'
}
const ayEtiketi = (ay) => {
  const metin = String(ay ?? '')
  if (/^\d{4}-\d{2}$/.test(metin)) return `${metin.slice(5, 7)}.${metin.slice(0, 4)}`
  return metin || '-'
}

/* ------------------------- Sekmeler ------------------------- */
const sekmeler = [
  { id: 'araclar', labelKey: 'filo.tabAraclar', icon: 'pi pi-car' },
  { id: 'suruculer', labelKey: 'filo.tabSuruculer', icon: 'pi pi-id-card' },
  { id: 'bakim', labelKey: 'filo.tabBakim', icon: 'pi pi-wrench' },
  { id: 'yakit', labelKey: 'filo.tabYakit', icon: 'pi pi-filter' },
  { id: 'masraflar', labelKey: 'filo.tabMasraflar', icon: 'pi pi-receipt' },
  { id: 'sigortalar', labelKey: 'filo.tabSigortalar', icon: 'pi pi-shield' },
  { id: 'raporlar', labelKey: 'filo.tabRaporlar', icon: 'pi pi-chart-bar' }
]
const aktifSekme = ref('araclar')

const sekmeSec = (id) => {
  aktifSekme.value = id
  if (id === 'araclar') araclarYukle()
  if (id === 'suruculer') suruculerYukle()
  if (id === 'bakim') {
    bakimlarYukle()
    tumAraclariYukle()
  }
  if (id === 'yakit') {
    yakitlarYukle()
    tumAraclariYukle()
  }
  if (id === 'masraflar') {
    masraflarYukle()
    tumAraclariYukle()
  }
  if (id === 'sigortalar') {
    sigortalarYukle()
    tumAraclariYukle()
  }
  if (id === 'raporlar') raporYukle()
  if (['bakim', 'yakit', 'masraflar', 'sigortalar', 'suruculer'].includes(id)) tumAraclariYukle()
}
const sekmeKaydir = (yon) => {
  const i = sekmeler.findIndex((s) => s.id === aktifSekme.value)
  const yeni = (i + yon + sekmeler.length) % sekmeler.length
  sekmeSec(sekmeler[yeni].id)
  requestAnimationFrame(() => {
    document.getElementById(`filo-tab-${sekmeler[yeni].id}`)?.focus?.()
  })
}
const ustAksiyon = computed(() => {
  if (!yazabilir.value) return null
  if (aktifSekme.value === 'araclar') return { labelKey: 'filo.yeniArac', icon: 'pi pi-plus', test: 'filo-yeni-arac', calistir: aracYeniAc }
  if (aktifSekme.value === 'suruculer') return { labelKey: 'filo.yeniSurucu', icon: 'pi pi-plus', test: 'filo-yeni-surucu', calistir: surucuYeniAc }
  if (aktifSekme.value === 'bakim') return { labelKey: 'filo.yeniBakim', icon: 'pi pi-plus', test: 'filo-yeni-bakim', calistir: bakimYeniAc }
  if (aktifSekme.value === 'yakit') return { labelKey: 'filo.yeniYakit', icon: 'pi pi-plus', test: 'filo-yeni-yakit', calistir: yakitYeniAc }
  if (aktifSekme.value === 'masraflar') return { labelKey: 'filo.yeniMasraf', icon: 'pi pi-plus', test: 'filo-yeni-masraf', calistir: masrafYeniAc }
  if (aktifSekme.value === 'sigortalar') return { labelKey: 'filo.yeniSigorta', icon: 'pi pi-plus', test: 'filo-yeni-sigorta', calistir: sigortaYeniAc }
  return null
})

/* ------------------------- Etiketler ------------------------- */
const aracTurEtiketi = (tur) =>
  ({
    OTOMOBIL: t('filo.aracTurOTOMOBIL'),
    KAMYONET: t('filo.aracTurKAMYONET'),
    KAMYON: t('filo.aracTurKAMYON'),
    OTOBUS: t('filo.aracTurOTOBUS'),
    MOTOSIKLET: t('filo.aracTurMOTOSIKLET'),
    IS_MAKINESI: t('filo.aracTurIS_MAKINESI'),
    DIGER: t('filo.aracTurDIGER')
  })[tur] || tur || '-'
const aracTurSecenekleri = computed(() => ARAC_TURLERI.map((a) => ({ value: a, label: aracTurEtiketi(a) })))
const aracTurFiltreSecenekleri = computed(() => [
  { value: '', label: t('filo.tumTurlar') },
  ...aracTurSecenekleri.value
])

const yakitTipiEtiketi = (tip) =>
  ({
    BENZIN: t('filo.yakitBENZIN'),
    DIZEL: t('filo.yakitDIZEL'),
    LPG: t('filo.yakitLPG'),
    ELEKTRIK: t('filo.yakitELEKTRIK'),
    HIBRIT: t('filo.yakitHIBRIT')
  })[tip] || tip || '-'
const yakitTipiSecenekleri = computed(() => YAKIT_TIPLERI.map((y) => ({ value: y, label: yakitTipiEtiketi(y) })))

const aracDurumEtiketi = (durum) =>
  ({
    AKTIF: t('filo.aracDurumAKTIF'),
    BAKIMDA: t('filo.aracDurumBAKIMDA'),
    ARIZALI: t('filo.aracDurumARIZALI'),
    HURDA: t('filo.aracDurumHURDA'),
    KIRADA: t('filo.aracDurumKIRADA')
  })[durum] || durum || '-'
const aracDurumSeverity = (durum) =>
  ({ AKTIF: 'success', BAKIMDA: 'warn', ARIZALI: 'danger', HURDA: 'secondary', KIRADA: 'info' })[durum] || 'secondary'
const aracDurumSecenekleri = computed(() => ARAC_DURUMLARI.map((d) => ({ value: d, label: aracDurumEtiketi(d) })))
const aracDurumFiltreSecenekleri = computed(() => [
  { value: '', label: t('filo.tumDurumlar') },
  ...aracDurumSecenekleri.value
])

const bakimTuruEtiketi = (tur) =>
  ({
    PERIYODIK: t('filo.bakimTurPERIYODIK'),
    ARIZA: t('filo.bakimTurARIZA'),
    LASTIK: t('filo.bakimTurLASTIK'),
    YAG: t('filo.bakimTurYAG'),
    FREN: t('filo.bakimTurFREN'),
    DIGER: t('filo.bakimTurDIGER')
  })[tur] || tur || '-'
const bakimTuruSecenekleri = computed(() => BAKIM_TURLERI.map((b) => ({ value: b, label: bakimTuruEtiketi(b) })))
const bakimDurumEtiketi = (durum) =>
  ({
    PLANLANDI: t('filo.bakimDurumPLANLANDI'),
    TAMAMLANDI: t('filo.bakimDurumTAMAMLANDI'),
    IPTAL: t('filo.bakimDurumIPTAL')
  })[durum] || durum || '-'
const bakimDurumSeverity = (durum) =>
  ({ PLANLANDI: 'info', TAMAMLANDI: 'success', IPTAL: 'secondary' })[durum] || 'secondary'
const bakimDurumSecenekleri = computed(() => BAKIM_DURUMLARI.map((d) => ({ value: d, label: bakimDurumEtiketi(d) })))

const masrafTuruEtiketi = (tur) =>
  ({
    OTOPARK: t('filo.masrafTurOTOPARK'),
    KOPRU_OTOYOL: t('filo.masrafTurKOPRU_OTOYOL'),
    SIGORTA: t('filo.masrafTurSIGORTA'),
    VERGI: t('filo.masrafTurVERGI'),
    CEZA: t('filo.masrafTurCEZA'),
    YIKAMA: t('filo.masrafTurYIKAMA'),
    KIRALAMA: t('filo.masrafTurKIRALAMA'),
    DIGER: t('filo.masrafTurDIGER')
  })[tur] || tur || '-'
const masrafTuruSecenekleri = computed(() => MASRAF_TURLERI.map((m) => ({ value: m, label: masrafTuruEtiketi(m) })))
const masrafTurFiltreSecenekleri = computed(() => [
  { value: '', label: t('filo.tumTurlar') },
  ...masrafTuruSecenekleri.value
])

const sigortaTuruEtiketi = (tur) =>
  ({
    TRAFIK: t('filo.sigortaTurTRAFIK'),
    KASKO: t('filo.sigortaTurKASKO'),
    DIGER: t('filo.sigortaTurDIGER')
  })[tur] || tur || '-'
const sigortaTuruSecenekleri = computed(() => SIGORTA_TURLERI.map((s) => ({ value: s, label: sigortaTuruEtiketi(s) })))

const aktiflikSecenekleri = computed(() => [
  { value: '', label: t('filo.tumu') },
  { value: true, label: t('filo.aktif') },
  { value: false, label: t('filo.pasif') }
])

/* ------------------------- Ozet ------------------------- */
const ozet = ref(null)
const ozetYukleniyor = ref(false)
const ozetHata = ref('')
const ozetYukle = async () => {
  ozetYukleniyor.value = true
  ozetHata.value = ''
  try {
    const res = await filoAPI.ozet()
    ozet.value = res?.data || {}
  } catch (e) {
    ozetHata.value = hataMetni(e, t('filo.ozetHata'))
  } finally {
    ozetYukleniyor.value = false
  }
}

/* ------------------------- Secim listeleri ------------------------- */
const tumAraclar = ref([])
let tumAraclarYuklendi = false
const tumAraclariYukle = async (zorla = false) => {
  if (tumAraclarYuklendi && !zorla) return
  try {
    const res = await filoAPI.araclar({ sayfa: 0, boyut: 100 })
    const veri = res?.data || {}
    tumAraclar.value = Array.isArray(veri.content) ? veri.content : []
    tumAraclarYuklendi = true
  } catch {
    // Select secenekleri bos kalir; liste kendi hatasini gosterir.
  }
}
const aracSecenekListesi = computed(() => [
  { value: '', label: t('filo.tumAraclar') },
  ...tumAraclar.value.map((a) => ({
    value: a.id,
    label: `${a.plaka || ''}${a.marka || a.model ? ` · ${[a.marka, a.model].filter(Boolean).join(' ')}` : ''}`
  }))
])

const personeller = ref([])
let personelAramaZamanlayici = null
const personelleriYukle = async (q = '') => {
  try {
    const res = await filoAPI.personeller(q ? { q } : {})
    personeller.value = Array.isArray(res?.data) ? res.data : []
  } catch (e) {
    toastBildirim.hata(hataMetni(e, t('filo.personellerHata')))
  }
}
const personelAra = (olay) => {
  const q = typeof olay === 'string' ? olay : olay?.value || ''
  if (personelAramaZamanlayici) clearTimeout(personelAramaZamanlayici)
  personelAramaZamanlayici = setTimeout(() => personelleriYukle(q), 300)
}
const personelSecenekListesi = computed(() =>
  personeller.value.map((p) => ({
    value: p.id,
    label: p.adSoyad || [p.ad, p.soyad].filter(Boolean).join(' ') || String(p.id)
  }))
)

/* ------------------------- Onay dialogu ------------------------- */
const onay = reactive({ gorunur: false, baslik: '', mesaj: '', onayLabel: '', tehlikeli: false, islem: null })
const onayYukleniyor = ref(false)
const onayAc = ({ baslik, mesaj, onayLabel, tehlikeli = false, islem }) => {
  onay.baslik = baslik || t('filo.onayBaslik')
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
    const mesaj = e?.response ? hataMetni(e, t('filo.islemHatasi')) : e?.message || t('filo.islemHatasi')
    toastBildirim.hata(mesaj)
    onay.gorunur = false
  } finally {
    onayYukleniyor.value = false
  }
}

/* ------------------------- Araclar listesi ------------------------- */
const araclar = ref([])
const aracYukleniyor = ref(false)
const aracHata = ref('')
const aracFiltre = reactive({ q: '', tur: '', durum: '' })
const aracSayfa = ref(0)
const aracToplamSayfa = ref(0)
let aracAramaZamanlayici = null

const araclarYukle = async () => {
  aracYukleniyor.value = true
  aracHata.value = ''
  try {
    const params = { sayfa: aracSayfa.value, boyut: 20 }
    if (aracFiltre.q?.trim()) params.q = aracFiltre.q.trim()
    if (aracFiltre.tur) params.tur = aracFiltre.tur
    if (aracFiltre.durum) params.durum = aracFiltre.durum
    const res = await filoAPI.araclar(params)
    const veri = res?.data || {}
    araclar.value = Array.isArray(veri.content) ? veri.content : []
    aracToplamSayfa.value = Number(veri.totalPages) || 0
  } catch (e) {
    aracHata.value = hataMetni(e, t('filo.aracListHata'))
    araclar.value = []
    aracToplamSayfa.value = 0
  } finally {
    aracYukleniyor.value = false
  }
}
const aracFiltreDegisti = () => {
  aracSayfa.value = 0
  araclarYukle()
}
const aracFiltreTemizle = () => {
  aracFiltre.q = ''
  aracFiltre.tur = ''
  aracFiltre.durum = ''
  aracSayfa.value = 0
  araclarYukle()
}
const aracSayfaDegistir = (yeni) => {
  if (yeni < 0 || (aracToplamSayfa.value && yeni >= aracToplamSayfa.value)) return
  aracSayfa.value = yeni
  araclarYukle()
}
watch(
  () => aracFiltre.q,
  () => {
    if (aracAramaZamanlayici) clearTimeout(aracAramaZamanlayici)
    aracAramaZamanlayici = setTimeout(() => {
      aracSayfa.value = 0
      araclarYukle()
    }, 350)
  }
)

const aracDurumDegistir = async (arac, durum) => {
  if (!durum || durum === arac.durum) return
  try {
    await filoAPI.aracDurumGuncelle(arac.id, { durum })
    toastBildirim.basarili(t('filo.aracDurumGuncellendi'))
    await Promise.allSettled([araclarYukle(), tumAraclariYukle(true), ozetYukle()])
    if (aracDetay.gorunur && aracDetay.arac?.id === arac.id) aracDetayYenile()
  } catch (e) {
    toastBildirim.hata(hataMetni(e, t('filo.aracDurumHata')))
  }
}

/* ------------------------- Arac formu ------------------------- */
const aracFormGorunur = ref(false)
const aracKaydediliyor = ref(false)
const aracFormHata = reactive({ plaka: '', genel: '' })
const bosAracForm = () => ({
  id: null,
  plaka: '',
  marka: '',
  model: '',
  yil: null,
  tur: 'OTOMOBIL',
  yakitTipi: 'DIZEL',
  renk: '',
  sasiNo: '',
  motorNo: '',
  alisTarihi: null,
  alisFiyati: null,
  guncelKm: null,
  surucuPersonelId: null,
  sigortaBitis: null,
  kaskoBitis: null,
  muayeneBitis: null,
  aciklama: ''
})
const aracForm = reactive(bosAracForm())

const aracYeniAc = async () => {
  Object.assign(aracForm, bosAracForm())
  aracFormHata.plaka = ''
  aracFormHata.genel = ''
  await personelleriYukle()
  aracFormGorunur.value = true
}
const aracDuzenleAc = async (arac) => {
  Object.assign(aracForm, bosAracForm(), {
    id: arac.id,
    plaka: arac.plaka || '',
    marka: arac.marka || '',
    model: arac.model || '',
    yil: arac.yil ?? null,
    tur: arac.tur || 'OTOMOBIL',
    yakitTipi: arac.yakitTipi || 'DIZEL',
    renk: arac.renk || '',
    sasiNo: arac.sasiNo || '',
    motorNo: arac.motorNo || '',
    alisTarihi: tariheCevir(arac.alisTarihi),
    alisFiyati: arac.alisFiyati ?? null,
    guncelKm: arac.guncelKm ?? null,
    surucuPersonelId: arac.surucuPersonelId ?? null,
    sigortaBitis: tariheCevir(arac.sigortaBitis),
    kaskoBitis: tariheCevir(arac.kaskoBitis),
    muayeneBitis: tariheCevir(arac.muayeneBitis),
    aciklama: arac.aciklama || ''
  })
  aracFormHata.plaka = ''
  aracFormHata.genel = ''
  await personelleriYukle()
  aracFormGorunur.value = true
}
const aracKaydet = async () => {
  if (aracKaydediliyor.value) return
  aracFormHata.plaka = bosMetin(aracForm.plaka) ? '' : t('filo.plakaZorunlu')
  aracFormHata.genel = ''
  if (aracFormHata.plaka) return
  const govde = {
    plaka: bosMetin(aracForm.plaka),
    marka: bosMetin(aracForm.marka) || null,
    model: bosMetin(aracForm.model) || null,
    yil: sayiVeyaNull(aracForm.yil),
    tur: aracForm.tur || null,
    yakitTipi: aracForm.yakitTipi || null,
    renk: bosMetin(aracForm.renk) || null,
    sasiNo: bosMetin(aracForm.sasiNo) || null,
    motorNo: bosMetin(aracForm.motorNo) || null,
    alisTarihi: tarihParam(aracForm.alisTarihi),
    alisFiyati: sayiVeyaNull(aracForm.alisFiyati),
    guncelKm: sayiVeyaNull(aracForm.guncelKm),
    surucuPersonelId: aracForm.surucuPersonelId ?? null,
    sigortaBitis: tarihParam(aracForm.sigortaBitis),
    kaskoBitis: tarihParam(aracForm.kaskoBitis),
    muayeneBitis: tarihParam(aracForm.muayeneBitis),
    aciklama: bosMetin(aracForm.aciklama) || null
  }
  aracKaydediliyor.value = true
  try {
    const duzenleme = Boolean(aracForm.id)
    if (duzenleme) await filoAPI.aracGuncelle(aracForm.id, govde)
    else await filoAPI.aracOlustur(govde)
    aracFormGorunur.value = false
    toastBildirim.basarili(t(duzenleme ? 'filo.aracGuncellendi' : 'filo.aracOlusturuldu'))
    await Promise.allSettled([araclarYukle(), tumAraclariYukle(true), ozetYukle()])
    if (aracDetay.gorunur && aracDetay.arac?.id === aracForm.id) aracDetayYenile()
  } catch (e) {
    aracFormHata.genel = hataMetni(e, t('filo.aracKaydetHata'))
  } finally {
    aracKaydediliyor.value = false
  }
}
const aracSilOnayAc = (arac) => {
  onayAc({
    baslik: t('filo.aracSil'),
    mesaj: t('filo.aracSilOnay', { ad: arac.plaka || '' }),
    onayLabel: t('common.delete'),
    tehlikeli: true,
    islem: async () => {
      try {
        await filoAPI.aracSil(arac.id)
      } catch (e) {
        throw new Error(hataMetni(e, t('filo.aracSilHata')))
      }
      toastBildirim.basarili(t('filo.aracSilindi'))
      await Promise.allSettled([araclarYukle(), tumAraclariYukle(true), ozetYukle()])
      if (aracDetay.gorunur && aracDetay.arac?.id === arac.id) aracDetay.gorunur = false
    }
  })
}

/* ------------------------- Arac detay ------------------------- */
const aracDetay = reactive({
  gorunur: false,
  yukleniyor: false,
  hata: '',
  arac: null,
  suruculer: [],
  bakimlar: [],
  yakitlar: [],
  masraflar: [],
  sigortalar: [],
  ozet: null
})
const seciliAracId = ref(null)
const aracVerisiniUygula = (veri) => {
  if (!veri?.arac) return false
  aracDetay.arac = veri.arac
  aracDetay.suruculer = Array.isArray(veri.suruculer) ? veri.suruculer : []
  aracDetay.bakimlar = Array.isArray(veri.bakimlar) ? veri.bakimlar : []
  aracDetay.yakitlar = Array.isArray(veri.yakitlar) ? veri.yakitlar : []
  aracDetay.masraflar = Array.isArray(veri.masraflar) ? veri.masraflar : []
  aracDetay.sigortalar = Array.isArray(veri.sigortalar) ? veri.sigortalar : []
  aracDetay.ozet = veri.ozet || { yakitTutari: 0, bakimTutari: 0, masrafTutari: 0, toplamGider: 0, ortalamaTuketim: null }
  return true
}
const aracYukle = async (id) => {
  aracDetay.yukleniyor = true
  aracDetay.hata = ''
  try {
    const res = await filoAPI.arac(id)
    if (!aracVerisiniUygula(res?.data || {})) aracDetay.hata = t('filo.aracDetayHata')
  } catch (e) {
    aracDetay.hata = hataMetni(e, t('filo.aracDetayHata'))
  } finally {
    aracDetay.yukleniyor = false
  }
}
const aracDetayAc = async (id) => {
  seciliAracId.value = id
  aracDetay.gorunur = true
  aracDetay.yukleniyor = true
  aracDetay.hata = ''
  aracDetay.arac = null
  aracDetay.suruculer = []
  aracDetay.bakimlar = []
  aracDetay.yakitlar = []
  aracDetay.masraflar = []
  aracDetay.sigortalar = []
  aracDetay.ozet = null
  await aracYukle(id)
}
const aracDetayYenile = () => {
  if (seciliAracId.value != null) aracYukle(seciliAracId.value)
}

/* ------------------------- Suruculer ------------------------- */
const suruculer = ref([])
const surucuYukleniyor = ref(false)
const surucuHata = ref('')
const surucuFiltre = reactive({ q: '', aktif: '' })
let surucuAramaZamanlayici = null

const suruculerYukle = async () => {
  surucuYukleniyor.value = true
  surucuHata.value = ''
  try {
    const params = {}
    if (surucuFiltre.q?.trim()) params.q = surucuFiltre.q.trim()
    if (surucuFiltre.aktif !== '' && surucuFiltre.aktif != null) params.aktif = surucuFiltre.aktif
    const res = await filoAPI.suruculer(params)
    suruculer.value = Array.isArray(res?.data) ? res.data : []
  } catch (e) {
    surucuHata.value = hataMetni(e, t('filo.surucuListHata'))
    suruculer.value = []
  } finally {
    surucuYukleniyor.value = false
  }
}
const surucuFiltreTemizle = () => {
  surucuFiltre.q = ''
  surucuFiltre.aktif = ''
  suruculerYukle()
}
watch(
  () => surucuFiltre.q,
  () => {
    if (surucuAramaZamanlayici) clearTimeout(surucuAramaZamanlayici)
    surucuAramaZamanlayici = setTimeout(() => suruculerYukle(), 350)
  }
)

const surucuFormGorunur = ref(false)
const surucuKaydediliyor = ref(false)
const surucuFormHata = reactive({ ad: '', genel: '' })
const bosSurucuForm = () => ({
  id: null,
  ad: '',
  soyad: '',
  personelId: null,
  tcKimlik: '',
  telefon: '',
  ehliyetSinifi: '',
  ehliyetNo: '',
  ehliyetBitis: null,
  aracId: null,
  aktif: true
})
const surucuForm = reactive(bosSurucuForm())

const surucuYeniAc = async (aracId = '') => {
  Object.assign(surucuForm, bosSurucuForm())
  if (aracId) surucuForm.aracId = aracId
  surucuFormHata.ad = ''
  surucuFormHata.genel = ''
  await Promise.all([personelleriYukle(), tumAraclariYukle()])
  surucuFormGorunur.value = true
}
const surucuDuzenleAc = async (surucu) => {
  Object.assign(surucuForm, bosSurucuForm(), {
    id: surucu.id,
    ad: surucu.ad || '',
    soyad: surucu.soyad || '',
    personelId: surucu.personelId ?? null,
    tcKimlik: surucu.tcKimlik || '',
    telefon: surucu.telefon || '',
    ehliyetSinifi: surucu.ehliyetSinifi || '',
    ehliyetNo: surucu.ehliyetNo || '',
    ehliyetBitis: tariheCevir(surucu.ehliyetBitis),
    aracId: surucu.aracId ?? null,
    aktif: surucu.aktif !== false
  })
  surucuFormHata.ad = ''
  surucuFormHata.genel = ''
  await Promise.all([personelleriYukle(), tumAraclariYukle()])
  surucuFormGorunur.value = true
}
const surucuKaydet = async () => {
  if (surucuKaydediliyor.value) return
  surucuFormHata.ad = bosMetin(surucuForm.ad) ? '' : t('filo.adZorunlu')
  surucuFormHata.genel = ''
  if (surucuFormHata.ad) return
  const govde = {
    ad: bosMetin(surucuForm.ad),
    soyad: bosMetin(surucuForm.soyad) || null,
    personelId: surucuForm.personelId ?? null,
    tcKimlik: bosMetin(surucuForm.tcKimlik) || null,
    telefon: bosMetin(surucuForm.telefon) || null,
    ehliyetSinifi: bosMetin(surucuForm.ehliyetSinifi) || null,
    ehliyetNo: bosMetin(surucuForm.ehliyetNo) || null,
    ehliyetBitis: tarihParam(surucuForm.ehliyetBitis),
    aracId: surucuForm.aracId || null,
    aktif: surucuForm.aktif === true
  }
  surucuKaydediliyor.value = true
  try {
    const duzenleme = Boolean(surucuForm.id)
    if (duzenleme) await filoAPI.surucuGuncelle(surucuForm.id, govde)
    else await filoAPI.surucuOlustur(govde)
    surucuFormGorunur.value = false
    toastBildirim.basarili(t(duzenleme ? 'filo.surucuGuncellendi' : 'filo.surucuOlusturuldu'))
    const yenilemeler = [suruculerYukle(), ozetYukle()]
    if (aracDetay.gorunur && seciliAracId.value != null) yenilemeler.push(aracYukle(seciliAracId.value))
    await Promise.allSettled(yenilemeler)
  } catch (e) {
    surucuFormHata.genel = hataMetni(e, t('filo.surucuKaydetHata'))
  } finally {
    surucuKaydediliyor.value = false
  }
}
const surucuSilOnayAc = (surucu) => {
  onayAc({
    baslik: t('filo.surucuSil'),
    mesaj: t('filo.surucuSilOnay', { ad: surucu.adSoyad || surucu.ad || '' }),
    onayLabel: t('common.delete'),
    tehlikeli: true,
    islem: async () => {
      try {
        await filoAPI.surucuSil(surucu.id)
      } catch (e) {
        throw new Error(hataMetni(e, t('filo.surucuSilHata')))
      }
      toastBildirim.basarili(t('filo.surucuSilindi'))
      const yenilemeler = [suruculerYukle(), ozetYukle()]
      if (aracDetay.gorunur && seciliAracId.value != null) yenilemeler.push(aracYukle(seciliAracId.value))
      await Promise.allSettled(yenilemeler)
    }
  })
}

/* ------------------------- Bakimlar ------------------------- */
const bakimlar = ref([])
const bakimYukleniyor = ref(false)
const bakimHata = ref('')
const bakimFiltre = reactive({ aracId: '' })
const bakimSayfa = ref(0)
const bakimToplamSayfa = ref(0)

const bakimlarYukle = async () => {
  bakimYukleniyor.value = true
  bakimHata.value = ''
  try {
    const params = { sayfa: bakimSayfa.value, boyut: 20 }
    if (bakimFiltre.aracId !== '' && bakimFiltre.aracId != null) params.aracId = bakimFiltre.aracId
    const res = await filoAPI.bakimlar(params)
    const veri = res?.data || {}
    bakimlar.value = Array.isArray(veri.content) ? veri.content : []
    bakimToplamSayfa.value = Number(veri.totalPages) || 0
  } catch (e) {
    bakimHata.value = hataMetni(e, t('filo.bakimListHata'))
    bakimlar.value = []
    bakimToplamSayfa.value = 0
  } finally {
    bakimYukleniyor.value = false
  }
}
const bakimFiltreDegisti = () => {
  bakimSayfa.value = 0
  bakimlarYukle()
}
const bakimFiltreTemizle = () => {
  bakimFiltre.aracId = ''
  bakimSayfa.value = 0
  bakimlarYukle()
}
const bakimSayfaDegistir = (yeni) => {
  if (yeni < 0 || (bakimToplamSayfa.value && yeni >= bakimToplamSayfa.value)) return
  bakimSayfa.value = yeni
  bakimlarYukle()
}

const bakimFormGorunur = ref(false)
const bakimKaydediliyor = ref(false)
const bakimFormHata = reactive({ aracId: '', genel: '' })
const bosBakimForm = () => ({
  id: null,
  aracId: '',
  tur: 'PERIYODIK',
  tarih: null,
  km: null,
  aciklama: '',
  tutar: null,
  servis: '',
  sonrakiBakimKm: null,
  sonrakiBakimTarihi: null,
  durum: 'TAMAMLANDI'
})
const bakimForm = reactive(bosBakimForm())

const bakimYeniAc = async (aracId = '') => {
  Object.assign(bakimForm, bosBakimForm())
  if (aracId) bakimForm.aracId = aracId
  bakimFormHata.aracId = ''
  bakimFormHata.genel = ''
  await tumAraclariYukle()
  bakimFormGorunur.value = true
}
const bakimDuzenleAc = async (bakim) => {
  Object.assign(bakimForm, bosBakimForm(), {
    id: bakim.id,
    aracId: bakim.aracId ?? '',
    tur: bakim.tur || 'PERIYODIK',
    tarih: tariheCevir(bakim.tarih),
    km: bakim.km ?? null,
    aciklama: bakim.aciklama || '',
    tutar: bakim.tutar ?? null,
    servis: bakim.servis || '',
    sonrakiBakimKm: bakim.sonrakiBakimKm ?? null,
    sonrakiBakimTarihi: tariheCevir(bakim.sonrakiBakimTarihi),
    durum: bakim.durum || 'TAMAMLANDI'
  })
  bakimFormHata.aracId = ''
  bakimFormHata.genel = ''
  await tumAraclariYukle()
  bakimFormGorunur.value = true
}
const bakimKaydet = async () => {
  if (bakimKaydediliyor.value) return
  bakimFormHata.aracId = bakimForm.aracId ? '' : t('filo.aracZorunlu')
  bakimFormHata.genel = ''
  if (bakimFormHata.aracId) return
  const govde = {
    aracId: bakimForm.aracId,
    tur: bakimForm.tur || null,
    tarih: tarihParam(bakimForm.tarih),
    km: sayiVeyaNull(bakimForm.km),
    aciklama: bosMetin(bakimForm.aciklama) || null,
    tutar: sayiVeyaNull(bakimForm.tutar),
    servis: bosMetin(bakimForm.servis) || null,
    sonrakiBakimKm: sayiVeyaNull(bakimForm.sonrakiBakimKm),
    sonrakiBakimTarihi: tarihParam(bakimForm.sonrakiBakimTarihi),
    durum: bakimForm.durum || null
  }
  bakimKaydediliyor.value = true
  try {
    const duzenleme = Boolean(bakimForm.id)
    if (duzenleme) await filoAPI.bakimGuncelle(bakimForm.id, govde)
    else await filoAPI.bakimOlustur(govde)
    bakimFormGorunur.value = false
    toastBildirim.basarili(t(duzenleme ? 'filo.bakimGuncellendi' : 'filo.bakimOlusturuldu'))
    const yenilemeler = [bakimlarYukle(), ozetYukle()]
    if (aracDetay.gorunur && seciliAracId.value != null) yenilemeler.push(aracYukle(seciliAracId.value))
    await Promise.allSettled(yenilemeler)
  } catch (e) {
    bakimFormHata.genel = hataMetni(e, t('filo.bakimKaydetHata'))
  } finally {
    bakimKaydediliyor.value = false
  }
}
const bakimSilOnayAc = (bakim) => {
  onayAc({
    baslik: t('filo.bakimSil'),
    mesaj: t('filo.bakimSilOnay'),
    onayLabel: t('common.delete'),
    tehlikeli: true,
    islem: async () => {
      try {
        await filoAPI.bakimSil(bakim.id)
      } catch (e) {
        throw new Error(hataMetni(e, t('filo.bakimSilHata')))
      }
      toastBildirim.basarili(t('filo.bakimSilindi'))
      const yenilemeler = [bakimlarYukle(), ozetYukle()]
      if (aracDetay.gorunur && seciliAracId.value != null) yenilemeler.push(aracYukle(seciliAracId.value))
      await Promise.allSettled(yenilemeler)
    }
  })
}

/* ------------------------- Yakit ------------------------- */
const yakitlar = ref([])
const yakitYukleniyor = ref(false)
const yakitHata = ref('')
const yakitFiltre = reactive({ aracId: '' })
const yakitSayfa = ref(0)
const yakitToplamSayfa = ref(0)

const yakitlarYukle = async () => {
  yakitYukleniyor.value = true
  yakitHata.value = ''
  try {
    const params = { sayfa: yakitSayfa.value, boyut: 20 }
    if (yakitFiltre.aracId !== '' && yakitFiltre.aracId != null) params.aracId = yakitFiltre.aracId
    const res = await filoAPI.yakitlar(params)
    const veri = res?.data || {}
    yakitlar.value = Array.isArray(veri.content) ? veri.content : []
    yakitToplamSayfa.value = Number(veri.totalPages) || 0
  } catch (e) {
    yakitHata.value = hataMetni(e, t('filo.yakitListHata'))
    yakitlar.value = []
    yakitToplamSayfa.value = 0
  } finally {
    yakitYukleniyor.value = false
  }
}
const yakitFiltreDegisti = () => {
  yakitSayfa.value = 0
  yakitlarYukle()
}
const yakitFiltreTemizle = () => {
  yakitFiltre.aracId = ''
  yakitSayfa.value = 0
  yakitlarYukle()
}
const yakitSayfaDegistir = (yeni) => {
  if (yeni < 0 || (yakitToplamSayfa.value && yeni >= yakitToplamSayfa.value)) return
  yakitSayfa.value = yeni
  yakitlarYukle()
}

const yakitFormGorunur = ref(false)
const yakitKaydediliyor = ref(false)
const yakitFormHata = reactive({ aracId: '', km: '', litre: '', genel: '' })
const bosYakitForm = () => ({
  id: null,
  aracId: '',
  tarih: null,
  km: null,
  litre: null,
  birimFiyat: null,
  tutar: null,
  istasyon: '',
  yakitTipi: 'DIZEL',
  fisNo: '',
  aciklama: ''
})
const yakitForm = reactive(bosYakitForm())

const yakitYeniAc = async (aracId = '') => {
  Object.assign(yakitForm, bosYakitForm())
  if (aracId) yakitForm.aracId = aracId
  yakitFormHata.aracId = ''
  yakitFormHata.km = ''
  yakitFormHata.litre = ''
  yakitFormHata.genel = ''
  await tumAraclariYukle()
  yakitFormGorunur.value = true
}
const yakitDuzenleAc = async (yakit) => {
  Object.assign(yakitForm, bosYakitForm(), {
    id: yakit.id,
    aracId: yakit.aracId ?? '',
    tarih: tariheCevir(yakit.tarih),
    km: yakit.km ?? null,
    litre: yakit.litre ?? null,
    birimFiyat: yakit.birimFiyat ?? null,
    tutar: yakit.tutar ?? null,
    istasyon: yakit.istasyon || '',
    yakitTipi: yakit.yakitTipi || 'DIZEL',
    fisNo: yakit.fisNo || '',
    aciklama: yakit.aciklama || ''
  })
  yakitFormHata.aracId = ''
  yakitFormHata.km = ''
  yakitFormHata.litre = ''
  yakitFormHata.genel = ''
  await tumAraclariYukle()
  yakitFormGorunur.value = true
}
const yakitKaydet = async () => {
  if (yakitKaydediliyor.value) return
  yakitFormHata.aracId = yakitForm.aracId ? '' : t('filo.aracZorunlu')
  yakitFormHata.km = sayiVeyaNull(yakitForm.km) != null ? '' : t('filo.kmZorunlu')
  yakitFormHata.litre = sayiVeyaNull(yakitForm.litre) != null ? '' : t('filo.litreZorunlu')
  yakitFormHata.genel = ''
  if (yakitFormHata.aracId || yakitFormHata.km || yakitFormHata.litre) return
  if (sayiVeyaNull(yakitForm.birimFiyat) == null && sayiVeyaNull(yakitForm.tutar) == null) {
    yakitFormHata.genel = t('filo.yakitFiyatZorunlu')
    return
  }
  const govde = {
    aracId: yakitForm.aracId,
    tarih: tarihParam(yakitForm.tarih),
    km: sayiVeyaNull(yakitForm.km),
    litre: sayiVeyaNull(yakitForm.litre),
    birimFiyat: sayiVeyaNull(yakitForm.birimFiyat),
    tutar: sayiVeyaNull(yakitForm.tutar),
    istasyon: bosMetin(yakitForm.istasyon) || null,
    yakitTipi: yakitForm.yakitTipi || null,
    fisNo: bosMetin(yakitForm.fisNo) || null,
    aciklama: bosMetin(yakitForm.aciklama) || null
  }
  yakitKaydediliyor.value = true
  try {
    const duzenleme = Boolean(yakitForm.id)
    if (duzenleme) await filoAPI.yakitGuncelle(yakitForm.id, govde)
    else await filoAPI.yakitOlustur(govde)
    yakitFormGorunur.value = false
    toastBildirim.basarili(t(duzenleme ? 'filo.yakitGuncellendi' : 'filo.yakitOlusturuldu'))
    const yenilemeler = [yakitlarYukle(), ozetYukle()]
    if (aracDetay.gorunur && seciliAracId.value != null) yenilemeler.push(aracYukle(seciliAracId.value))
    await Promise.allSettled(yenilemeler)
  } catch (e) {
    yakitFormHata.genel = hataMetni(e, t('filo.yakitKaydetHata'))
  } finally {
    yakitKaydediliyor.value = false
  }
}
const yakitSilOnayAc = (yakit) => {
  onayAc({
    baslik: t('filo.yakitSil'),
    mesaj: t('filo.yakitSilOnay'),
    onayLabel: t('common.delete'),
    tehlikeli: true,
    islem: async () => {
      try {
        await filoAPI.yakitSil(yakit.id)
      } catch (e) {
        throw new Error(hataMetni(e, t('filo.yakitSilHata')))
      }
      toastBildirim.basarili(t('filo.yakitSilindi'))
      const yenilemeler = [yakitlarYukle(), ozetYukle()]
      if (aracDetay.gorunur && seciliAracId.value != null) yenilemeler.push(aracYukle(seciliAracId.value))
      await Promise.allSettled(yenilemeler)
    }
  })
}

/* ------------------------- Masraflar ------------------------- */
const masraflar = ref([])
const masrafYukleniyor = ref(false)
const masrafHata = ref('')
const masrafFiltre = reactive({ aracId: '', tur: '' })
const masrafSayfa = ref(0)
const masrafToplamSayfa = ref(0)

const masraflarYukle = async () => {
  masrafYukleniyor.value = true
  masrafHata.value = ''
  try {
    const params = { sayfa: masrafSayfa.value, boyut: 20 }
    if (masrafFiltre.aracId !== '' && masrafFiltre.aracId != null) params.aracId = masrafFiltre.aracId
    if (masrafFiltre.tur) params.tur = masrafFiltre.tur
    const res = await filoAPI.masraflar(params)
    const veri = res?.data || {}
    masraflar.value = Array.isArray(veri.content) ? veri.content : []
    masrafToplamSayfa.value = Number(veri.totalPages) || 0
  } catch (e) {
    masrafHata.value = hataMetni(e, t('filo.masrafListHata'))
    masraflar.value = []
    masrafToplamSayfa.value = 0
  } finally {
    masrafYukleniyor.value = false
  }
}
const masrafFiltreDegisti = () => {
  masrafSayfa.value = 0
  masraflarYukle()
}
const masrafFiltreTemizle = () => {
  masrafFiltre.aracId = ''
  masrafFiltre.tur = ''
  masrafSayfa.value = 0
  masraflarYukle()
}
const masrafSayfaDegistir = (yeni) => {
  if (yeni < 0 || (masrafToplamSayfa.value && yeni >= masrafToplamSayfa.value)) return
  masrafSayfa.value = yeni
  masraflarYukle()
}

const masrafFormGorunur = ref(false)
const masrafKaydediliyor = ref(false)
const masrafFormHata = reactive({ aracId: '', tutar: '', genel: '' })
const bosMasrafForm = () => ({
  id: null,
  aracId: '',
  tarih: null,
  tur: 'DIGER',
  aciklama: '',
  tutar: null,
  belgeNo: ''
})
const masrafForm = reactive(bosMasrafForm())

const masrafYeniAc = async (aracId = '') => {
  Object.assign(masrafForm, bosMasrafForm())
  if (aracId) masrafForm.aracId = aracId
  masrafFormHata.aracId = ''
  masrafFormHata.tutar = ''
  masrafFormHata.genel = ''
  await tumAraclariYukle()
  masrafFormGorunur.value = true
}
const masrafDuzenleAc = async (masraf) => {
  Object.assign(masrafForm, bosMasrafForm(), {
    id: masraf.id,
    aracId: masraf.aracId ?? '',
    tarih: tariheCevir(masraf.tarih),
    tur: masraf.tur || 'DIGER',
    aciklama: masraf.aciklama || '',
    tutar: masraf.tutar ?? null,
    belgeNo: masraf.belgeNo || ''
  })
  masrafFormHata.aracId = ''
  masrafFormHata.tutar = ''
  masrafFormHata.genel = ''
  await tumAraclariYukle()
  masrafFormGorunur.value = true
}
const masrafKaydet = async () => {
  if (masrafKaydediliyor.value) return
  masrafFormHata.aracId = masrafForm.aracId ? '' : t('filo.aracZorunlu')
  masrafFormHata.tutar = sayiVeyaNull(masrafForm.tutar) != null ? '' : t('filo.tutarZorunlu')
  masrafFormHata.genel = ''
  if (masrafFormHata.aracId || masrafFormHata.tutar) return
  const govde = {
    aracId: masrafForm.aracId,
    tarih: tarihParam(masrafForm.tarih),
    tur: masrafForm.tur || null,
    aciklama: bosMetin(masrafForm.aciklama) || null,
    tutar: sayiVeyaNull(masrafForm.tutar),
    belgeNo: bosMetin(masrafForm.belgeNo) || null
  }
  masrafKaydediliyor.value = true
  try {
    const duzenleme = Boolean(masrafForm.id)
    if (duzenleme) await filoAPI.masrafGuncelle(masrafForm.id, govde)
    else await filoAPI.masrafOlustur(govde)
    masrafFormGorunur.value = false
    toastBildirim.basarili(t(duzenleme ? 'filo.masrafGuncellendi' : 'filo.masrafOlusturuldu'))
    const yenilemeler = [masraflarYukle(), ozetYukle()]
    if (aracDetay.gorunur && seciliAracId.value != null) yenilemeler.push(aracYukle(seciliAracId.value))
    await Promise.allSettled(yenilemeler)
  } catch (e) {
    masrafFormHata.genel = hataMetni(e, t('filo.masrafKaydetHata'))
  } finally {
    masrafKaydediliyor.value = false
  }
}
const masrafSilOnayAc = (masraf) => {
  onayAc({
    baslik: t('filo.masrafSil'),
    mesaj: t('filo.masrafSilOnay'),
    onayLabel: t('common.delete'),
    tehlikeli: true,
    islem: async () => {
      try {
        await filoAPI.masrafSil(masraf.id)
      } catch (e) {
        throw new Error(hataMetni(e, t('filo.masrafSilHata')))
      }
      toastBildirim.basarili(t('filo.masrafSilindi'))
      const yenilemeler = [masraflarYukle(), ozetYukle()]
      if (aracDetay.gorunur && seciliAracId.value != null) yenilemeler.push(aracYukle(seciliAracId.value))
      await Promise.allSettled(yenilemeler)
    }
  })
}

/* ------------------------- Sigortalar ------------------------- */
const sigortalar = ref([])
const sigortaYukleniyor = ref(false)
const sigortaHata = ref('')
const sigortaFiltre = reactive({ aracId: '' })
const sigortaSayfa = ref(0)
const sigortaToplamSayfa = ref(0)

const sigortalarYukle = async () => {
  sigortaYukleniyor.value = true
  sigortaHata.value = ''
  try {
    const params = { sayfa: sigortaSayfa.value, boyut: 20 }
    if (sigortaFiltre.aracId !== '' && sigortaFiltre.aracId != null) params.aracId = sigortaFiltre.aracId
    const res = await filoAPI.sigortalar(params)
    const veri = res?.data || {}
    sigortalar.value = Array.isArray(veri.content) ? veri.content : []
    sigortaToplamSayfa.value = Number(veri.totalPages) || 0
  } catch (e) {
    sigortaHata.value = hataMetni(e, t('filo.sigortaListHata'))
    sigortalar.value = []
    sigortaToplamSayfa.value = 0
  } finally {
    sigortaYukleniyor.value = false
  }
}
const sigortaFiltreDegisti = () => {
  sigortaSayfa.value = 0
  sigortalarYukle()
}
const sigortaFiltreTemizle = () => {
  sigortaFiltre.aracId = ''
  sigortaSayfa.value = 0
  sigortalarYukle()
}
const sigortaSayfaDegistir = (yeni) => {
  if (yeni < 0 || (sigortaToplamSayfa.value && yeni >= sigortaToplamSayfa.value)) return
  sigortaSayfa.value = yeni
  sigortalarYukle()
}

const sigortaFormGorunur = ref(false)
const sigortaKaydediliyor = ref(false)
const sigortaFormHata = reactive({ aracId: '', genel: '' })
const bosSigortaForm = () => ({
  id: null,
  aracId: '',
  tur: 'TRAFIK',
  sirketAdi: '',
  policeNo: '',
  baslangicTarihi: null,
  bitisTarihi: null,
  tutar: null,
  aciklama: ''
})
const sigortaForm = reactive(bosSigortaForm())

const sigortaYeniAc = async (aracId = '') => {
  Object.assign(sigortaForm, bosSigortaForm())
  if (aracId) sigortaForm.aracId = aracId
  sigortaFormHata.aracId = ''
  sigortaFormHata.genel = ''
  await tumAraclariYukle()
  sigortaFormGorunur.value = true
}
const sigortaDuzenleAc = async (sigorta) => {
  Object.assign(sigortaForm, bosSigortaForm(), {
    id: sigorta.id,
    aracId: sigorta.aracId ?? '',
    tur: sigorta.tur || 'TRAFIK',
    sirketAdi: sigorta.sirketAdi || '',
    policeNo: sigorta.policeNo || '',
    baslangicTarihi: tariheCevir(sigorta.baslangicTarihi),
    bitisTarihi: tariheCevir(sigorta.bitisTarihi),
    tutar: sigorta.tutar ?? null,
    aciklama: sigorta.aciklama || ''
  })
  sigortaFormHata.aracId = ''
  sigortaFormHata.genel = ''
  await tumAraclariYukle()
  sigortaFormGorunur.value = true
}
const sigortaKaydet = async () => {
  if (sigortaKaydediliyor.value) return
  sigortaFormHata.aracId = sigortaForm.aracId ? '' : t('filo.aracZorunlu')
  sigortaFormHata.genel = ''
  if (sigortaFormHata.aracId) return
  const govde = {
    aracId: sigortaForm.aracId,
    tur: sigortaForm.tur || null,
    sirketAdi: bosMetin(sigortaForm.sirketAdi) || null,
    policeNo: bosMetin(sigortaForm.policeNo) || null,
    baslangicTarihi: tarihParam(sigortaForm.baslangicTarihi),
    bitisTarihi: tarihParam(sigortaForm.bitisTarihi),
    tutar: sayiVeyaNull(sigortaForm.tutar),
    aciklama: bosMetin(sigortaForm.aciklama) || null
  }
  sigortaKaydediliyor.value = true
  try {
    const duzenleme = Boolean(sigortaForm.id)
    if (duzenleme) await filoAPI.sigortaGuncelle(sigortaForm.id, govde)
    else await filoAPI.sigortaOlustur(govde)
    sigortaFormGorunur.value = false
    toastBildirim.basarili(t(duzenleme ? 'filo.sigortaGuncellendi' : 'filo.sigortaOlusturuldu'))
    const yenilemeler = [sigortalarYukle(), ozetYukle()]
    if (aracDetay.gorunur && seciliAracId.value != null) yenilemeler.push(aracYukle(seciliAracId.value))
    await Promise.allSettled(yenilemeler)
  } catch (e) {
    sigortaFormHata.genel = hataMetni(e, t('filo.sigortaKaydetHata'))
  } finally {
    sigortaKaydediliyor.value = false
  }
}
const sigortaSilOnayAc = (sigorta) => {
  onayAc({
    baslik: t('filo.sigortaSil'),
    mesaj: t('filo.sigortaSilOnay'),
    onayLabel: t('common.delete'),
    tehlikeli: true,
    islem: async () => {
      try {
        await filoAPI.sigortaSil(sigorta.id)
      } catch (e) {
        throw new Error(hataMetni(e, t('filo.sigortaSilHata')))
      }
      toastBildirim.basarili(t('filo.sigortaSilindi'))
      const yenilemeler = [sigortalarYukle(), ozetYukle()]
      if (aracDetay.gorunur && seciliAracId.value != null) yenilemeler.push(aracYukle(seciliAracId.value))
      await Promise.allSettled(yenilemeler)
    }
  })
}

/* ------------------------- Raporlar ------------------------- */
const rapor = ref(null)
const raporYukleniyor = ref(false)
const raporHata = ref('')
const raporFiltre = reactive({ baslangic: null, bitis: null })

const raporYukle = async () => {
  raporYukleniyor.value = true
  raporHata.value = ''
  try {
    const params = {}
    if (raporFiltre.baslangic) params.baslangic = tarihParam(raporFiltre.baslangic)
    if (raporFiltre.bitis) params.bitis = tarihParam(raporFiltre.bitis)
    const res = await filoAPI.raporlar(params)
    rapor.value = res?.data || {}
  } catch (e) {
    raporHata.value = hataMetni(e, t('filo.raporHata'))
    rapor.value = null
  } finally {
    raporYukleniyor.value = false
  }
}

/* ------------------------- Yasam dongusu ------------------------- */
onMounted(() => {
  ozetYukle()
  araclarYukle()
  tumAraclariYukle()
})
onUnmounted(() => {
  if (aracAramaZamanlayici) clearTimeout(aracAramaZamanlayici)
  if (surucuAramaZamanlayici) clearTimeout(surucuAramaZamanlayici)
  if (personelAramaZamanlayici) clearTimeout(personelAramaZamanlayici)
})
</script>

<style scoped>
.fl-sayfa {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
  min-width: 0;
}
.fl-sekmeler {
  display: flex;
  gap: var(--space-1);
  border-bottom: 1px solid var(--border);
  overflow-x: auto;
}
.fl-sekme {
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
.fl-sekme:hover {
  color: var(--text-primary);
}
.fl-sekme--aktif {
  color: var(--accent-text);
  border-bottom-color: var(--accent);
  font-weight: var(--weight-semibold);
}
.fl-sekme:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.fl-panel {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  min-width: 0;
}
.fl-kpi-grid {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: var(--space-3);
}
.fl-filtreler {
  display: grid;
  grid-template-columns: minmax(200px, 1fr) auto;
  gap: var(--space-3);
  align-items: end;
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
}
.fl-filtreler--tek {
  grid-template-columns: minmax(200px, 1fr) auto;
}
.fl-filtreler--iki {
  grid-template-columns: minmax(200px, 1fr) minmax(160px, 220px) auto;
}
.fl-filtreler--uc {
  grid-template-columns: minmax(180px, 1fr) minmax(150px, 190px) minmax(150px, 190px) auto;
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
.fl-hata {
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
.fl-hata span {
  flex: 1 1 200px;
  min-width: 0;
  overflow-wrap: anywhere;
}
.fl-iskelet {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.fl-tablo-alan {
  overflow-x: auto;
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
}
.fl-tablo {
  width: 100%;
  border-collapse: collapse;
  font-size: var(--font-sm);
}
.fl-tablo th,
.fl-tablo td {
  padding: var(--space-2) var(--space-3);
  border-bottom: 1px solid var(--border);
  text-align: left;
  vertical-align: middle;
}
.fl-tablo tbody tr:last-child > td {
  border-bottom: 0;
}
.fl-tablo thead th {
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  color: var(--text-muted);
  white-space: nowrap;
}
.fl-sayi {
  text-align: right;
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}
.fl-plaka {
  display: inline-block;
  padding: var(--space-1) var(--space-2);
  border: 1px solid var(--border-strong);
  border-radius: var(--radius-xs);
  background: var(--bg-muted);
  font-size: var(--font-sm);
  font-weight: var(--weight-bold);
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
  letter-spacing: var(--tracking-overline);
}
.fl-ad {
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.fl-hucre-ana {
  display: block;
  color: var(--text-primary);
  font-weight: var(--weight-medium);
  overflow-wrap: anywhere;
}
.fl-hucre-alt {
  display: block;
  margin-top: var(--space-1);
  font-size: var(--font-xs);
  color: var(--text-muted);
  overflow-wrap: anywhere;
}
.fl-bitisler {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-1);
}
.fl-durum-hucre {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 132px;
}
.fl-durum-secim {
  min-height: var(--space-6);
}
.fl-satir-aksiyon {
  display: flex;
  align-items: center;
  gap: var(--space-1);
  flex-wrap: wrap;
}
.fl-sayfalama {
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
.fl-durum {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-4);
  color: var(--text-secondary);
  font-size: var(--font-sm);
}
.fl-detay-ust {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.fl-etiketler {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
}
.fl-bolum-ust {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
  margin-top: var(--space-3);
}
.fl-bolum-baslik {
  margin: var(--space-3) 0 0;
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.fl-bolum-ust .fl-bolum-baslik {
  margin-top: 0;
}
.fl-detay-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-3);
  margin: var(--space-3) 0 0;
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
}
.fl-detay-alan {
  min-width: 0;
}
.fl-detay-alan--genis {
  grid-column: 1 / -1;
}
.fl-detay-alan dt {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.fl-detay-alan dd {
  margin: var(--space-1) 0 0;
  font-size: var(--font-sm);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.fl-detay-icerik {
  margin: var(--space-1) 0 0;
  white-space: pre-wrap;
  line-height: 1.5;
  font-size: var(--font-sm);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.fl-rapor-ozet {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(150px, 1fr));
  gap: var(--space-3);
  margin-top: var(--space-3);
}
.fl-rapor-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
}
.fl-rapor-etiket {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.fl-rapor-deger {
  font-size: var(--font-xl);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
  overflow-wrap: anywhere;
}
.fl-switch-alan {
  display: flex;
  align-items: center;
  gap: var(--space-2);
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
  .fl-kpi-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}
@media (max-width: 900px) {
  .fl-filtreler,
  .fl-filtreler--tek,
  .fl-filtreler--iki,
  .fl-filtreler--uc {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
@media (max-width: 640px) {
  .fl-kpi-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .fl-filtreler,
  .fl-filtreler--tek,
  .fl-filtreler--iki,
  .fl-filtreler--uc {
    grid-template-columns: 1fr;
  }
  .fl-filtreler .filtre-alan--temizle {
    justify-self: start;
  }
  .form-iki-kolon,
  .fl-detay-grid {
    grid-template-columns: 1fr;
  }
  .fl-satir-aksiyon :deep(.p-button) {
    min-height: var(--dokunma-hedef);
  }
}
@media (prefers-reduced-motion: reduce) {
  .fl-sekme {
    transition: none;
  }
}
</style>
