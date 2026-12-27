<template>
  <div class="ia-sayfa">
    <PageHeader
      :title="t('iseAlim.title')"
      :description="t('iseAlim.subtitle')"
      icon="pi pi-user-plus"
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
      class="ia-sekmeler"
      role="tablist"
      :aria-label="t('iseAlim.title')"
    >
      <button
        v-for="sekme in sekmeler"
        :id="`ise-alim-tab-${sekme.id}`"
        :key="sekme.id"
        type="button"
        role="tab"
        class="ia-sekme"
        :class="{ 'ia-sekme--aktif': aktifSekme === sekme.id }"
        :aria-selected="aktifSekme === sekme.id ? 'true' : 'false'"
        :aria-controls="`ise-alim-panel-${sekme.id}`"
        :tabindex="aktifSekme === sekme.id ? 0 : -1"
        :data-test="`ise-alim-tab-${sekme.id}`"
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
      class="ia-hata"
      role="alert"
      data-test="ise-alim-ozet-hata"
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
      class="ia-kpi-grid"
      aria-hidden="true"
      data-test="ise-alim-kpi-iskelet"
    >
      <div
        v-for="i in 8"
        :key="i"
      >
        <SkeletonLoader height="86px" />
      </div>
    </div>
    <div
      v-else
      class="ia-kpi-grid"
      data-test="ise-alim-kpi"
    >
      <KpiKart
        :baslik="t('iseAlim.kpiIlan')"
        :deger="ozet?.ilanSayisi ?? 0"
        icon="pi pi-briefcase"
        ton="vurgu"
        :para-birimi="false"
        data-test="kpi-ilan"
      />
      <KpiKart
        :baslik="t('iseAlim.kpiAcikIlan')"
        :deger="ozet?.acikIlan ?? 0"
        icon="pi pi-megaphone"
        ton="bilgi"
        :para-birimi="false"
        data-test="kpi-acik-ilan"
      >
        <template #alt>
          {{ t('iseAlim.kpiYayinda', { sayi: ozet?.yayindaIlan ?? 0 }) }}
        </template>
      </KpiKart>
      <KpiKart
        :baslik="t('iseAlim.kpiBasvuru')"
        :deger="ozet?.basvuruSayisi ?? 0"
        icon="pi pi-users"
        ton="bilgi"
        :para-birimi="false"
        data-test="kpi-basvuru"
      />
      <KpiKart
        :baslik="t('iseAlim.kpiYeniBasvuru')"
        :deger="ozet?.yeniBasvuru ?? 0"
        icon="pi pi-user-plus"
        ton="vurgu"
        :para-birimi="false"
        data-test="kpi-yeni-basvuru"
      />
      <KpiKart
        :baslik="t('iseAlim.kpiMulakat')"
        :deger="ozet?.mulakatSayisi ?? 0"
        icon="pi pi-comments"
        ton="bilgi"
        :para-birimi="false"
        data-test="kpi-mulakat"
      />
      <KpiKart
        :baslik="t('iseAlim.kpiTeklif')"
        :deger="ozet?.teklifSayisi ?? 0"
        icon="pi pi-file-edit"
        ton="uyari"
        :para-birimi="false"
        data-test="kpi-teklif"
      />
      <KpiKart
        :baslik="t('iseAlim.kpiIseAlinan')"
        :deger="ozet?.iseAlinan ?? 0"
        icon="pi pi-check-circle"
        ton="basari"
        :para-birimi="false"
        data-test="kpi-ise-alinan"
      />
      <KpiKart
        :baslik="t('iseAlim.kpiDonusum')"
        :deger="ozet?.donusumOrani ?? 0"
        icon="pi pi-percentage"
        ton="vurgu"
        :para-birimi="false"
        data-test="kpi-donusum"
      >
        <template #deger>
          {{ ozet?.donusumOrani == null ? '—' : formatYuzde(ozet.donusumOrani) }}
        </template>
      </KpiKart>
    </div>

    <!-- ================= ILANLAR ================= -->
    <section
      v-if="aktifSekme === 'ilanlar'"
      id="ise-alim-panel-ilanlar"
      class="ia-panel"
      role="tabpanel"
      aria-labelledby="ise-alim-tab-ilanlar"
    >
      <div class="ia-filtreler ia-filtreler--iki">
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="ilan-filtre-arama"
          >{{ t('iseAlim.filtreAra') }}</label>
          <span class="filtre-girdi">
            <i
              class="pi pi-search"
              aria-hidden="true"
            />
            <InputText
              id="ilan-filtre-arama"
              v-model="ilanFiltre.q"
              class="w-full"
              :placeholder="t('iseAlim.ilanAraPlaceholder')"
              data-test="ilan-filtre-arama"
            />
          </span>
        </div>
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="ilan-filtre-durum"
          >{{ t('iseAlim.durum') }}</label>
          <Select
            v-model="ilanFiltre.durum"
            input-id="ilan-filtre-durum"
            :aria-label="t('iseAlim.durum')"
            :options="ilanDurumFiltreSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            data-test="ilan-filtre-durum"
            @change="ilanFiltreDegisti"
          />
        </div>
        <div class="filtre-alan filtre-alan--temizle">
          <Button
            :label="t('iseAlim.filtreTemizle')"
            icon="pi pi-filter-slash"
            text
            size="small"
            data-test="ilan-filtre-temizle"
            @click="ilanFiltreTemizle"
          />
        </div>
      </div>

      <div
        v-if="ilanHata"
        class="ia-hata"
        role="alert"
        data-test="ilan-list-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ ilanHata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="ilanlarYukle"
        />
      </div>
      <div
        v-else-if="ilanYukleniyor && !ilanlar.length"
        class="ia-iskelet"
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
        v-else-if="!ilanlar.length"
        yuzey
        icon="pi pi-briefcase"
        :message="t('iseAlim.ilanListeBos')"
        :sub-message="t('iseAlim.ilanListeBosAlt')"
        data-test="ilan-liste-bos"
      />
      <template v-else>
        <ul
          class="ia-liste"
          data-test="ilan-listesi"
        >
          <li
            v-for="ilan in ilanlar"
            :key="ilan.id"
            class="ia-kart"
            :data-test="`ilan-satir-${ilan.id}`"
          >
            <div class="ia-kart-ust">
              <div class="ia-kart-baslik">
                <span class="ia-no">{{ ilan.ilanNo || '-' }}</span>
                <strong class="ia-ad">{{ ilan.baslik || '-' }}</strong>
              </div>
              <div class="ia-etiketler">
                <Tag
                  :value="ilanDurumEtiketi(ilan.durum)"
                  :severity="ilanDurumSeverity(ilan.durum)"
                />
                <Tag
                  v-if="ilan.calismaSekli"
                  :value="calismaSekliEtiketi(ilan.calismaSekli)"
                  severity="secondary"
                />
              </div>
            </div>
            <div class="ia-kart-meta">
              <span
                v-if="ilan.departman || ilan.pozisyon"
                class="ia-meta"
              >
                <i
                  class="pi pi-sitemap"
                  aria-hidden="true"
                />
                {{ [ilan.departman, ilan.pozisyon].filter(Boolean).join(' · ') }}
              </span>
              <span
                v-if="ilan.konum"
                class="ia-meta"
              >
                <i
                  class="pi pi-map-marker"
                  aria-hidden="true"
                />
                {{ ilan.konum }}
              </span>
              <span
                v-if="ilan.maasAlt != null || ilan.maasUst != null"
                class="ia-meta"
              >
                <i
                  class="pi pi-wallet"
                  aria-hidden="true"
                />
                {{ maasAraligiMetni(ilan) }}
              </span>
              <span
                v-if="ilan.deneyimSeviyesi"
                class="ia-meta"
              >
                <i
                  class="pi pi-chart-line"
                  aria-hidden="true"
                />
                {{ deneyimEtiketi(ilan.deneyimSeviyesi) }}
              </span>
              <span class="ia-meta">
                <i
                  class="pi pi-users"
                  aria-hidden="true"
                />
                {{ t('iseAlim.ilanBasvuruSayisi', { sayi: ilan.basvuruSayisi ?? 0 }) }}
              </span>
              <span
                v-if="ilan.acilisTarihi"
                class="ia-meta"
              >
                <i
                  class="pi pi-calendar"
                  aria-hidden="true"
                />
                {{ formatTarih(ilan.acilisTarihi) }}
              </span>
            </div>
            <div class="ia-kart-aksiyonlar">
              <Button
                :label="t('iseAlim.detay')"
                icon="pi pi-eye"
                size="small"
                outlined
                :data-test="`ilan-detay-${ilan.id}`"
                @click="ilanDetayAc(ilan.id)"
              />
              <Button
                v-if="yazabilir && ilanDuzenlenebilir(ilan.durum)"
                :label="t('common.edit')"
                icon="pi pi-pencil"
                size="small"
                outlined
                :data-test="`ilan-duzenle-${ilan.id}`"
                @click="ilanDuzenleAc(ilan)"
              />
              <Button
                v-if="yazabilir && ilan.durum === 'TASLAK'"
                :label="t('iseAlim.yayinla')"
                icon="pi pi-send"
                size="small"
                outlined
                :data-test="`ilan-yayinla-${ilan.id}`"
                @click="ilanDurumAksiyon(ilan, 'YAYINDA')"
              />
              <Button
                v-if="yazabilir && ilan.durum === 'YAYINDA'"
                :label="t('iseAlim.kapat')"
                icon="pi pi-lock"
                size="small"
                outlined
                :data-test="`ilan-kapat-${ilan.id}`"
                @click="ilanDurumOnayla(ilan, 'KAPALI')"
              />
              <Button
                v-if="yazabilir && (ilan.durum === 'TASLAK' || ilan.durum === 'YAYINDA')"
                :label="t('iseAlim.iptalEt')"
                icon="pi pi-ban"
                size="small"
                text
                severity="danger"
                :data-test="`ilan-iptal-${ilan.id}`"
                @click="ilanDurumOnayla(ilan, 'IPTAL')"
              />
              <Button
                v-if="yazabilir"
                :label="t('common.delete')"
                icon="pi pi-trash"
                size="small"
                text
                severity="danger"
                :data-test="`ilan-sil-${ilan.id}`"
                @click="ilanSilOnayAc(ilan)"
              />
            </div>
          </li>
        </ul>
        <div
          v-if="ilanToplamSayfa > 1"
          class="ia-sayfalama"
          data-test="ilan-sayfalama"
        >
          <Button
            icon="pi pi-chevron-left"
            :aria-label="t('iseAlim.sayfaOnceki')"
            outlined
            size="small"
            :disabled="ilanSayfa <= 0"
            data-test="ilan-sayfa-onceki"
            @click="ilanSayfaDegistir(ilanSayfa - 1)"
          />
          <span class="sayfa-bilgi">
            {{ t('iseAlim.sayfaBilgi', { sayfa: ilanSayfa + 1, toplam: ilanToplamSayfa }) }}
          </span>
          <Button
            icon="pi pi-chevron-right"
            :aria-label="t('iseAlim.sayfaSonraki')"
            outlined
            size="small"
            :disabled="ilanSayfa + 1 >= ilanToplamSayfa"
            data-test="ilan-sayfa-sonraki"
            @click="ilanSayfaDegistir(ilanSayfa + 1)"
          />
        </div>
      </template>
    </section>

    <!-- ================= BASVURULAR ================= -->
    <section
      v-else
      id="ise-alim-panel-basvurular"
      class="ia-panel"
      role="tabpanel"
      aria-labelledby="ise-alim-tab-basvurular"
    >
      <div class="ia-filtreler ia-filtreler--uc">
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="basvuru-filtre-arama"
          >{{ t('iseAlim.filtreAra') }}</label>
          <span class="filtre-girdi">
            <i
              class="pi pi-search"
              aria-hidden="true"
            />
            <InputText
              id="basvuru-filtre-arama"
              v-model="basvuruFiltre.q"
              class="w-full"
              :placeholder="t('iseAlim.basvuruAraPlaceholder')"
              data-test="basvuru-filtre-arama"
            />
          </span>
        </div>
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="basvuru-filtre-ilan"
          >{{ t('iseAlim.ilan') }}</label>
          <Select
            v-model="basvuruFiltre.ilanId"
            input-id="basvuru-filtre-ilan"
            :aria-label="t('iseAlim.ilan')"
            :options="ilanSecenekListesi"
            option-label="label"
            option-value="value"
            class="w-full"
            data-test="basvuru-filtre-ilan"
            @change="basvuruFiltreDegisti"
          />
        </div>
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="basvuru-filtre-durum"
          >{{ t('iseAlim.durum') }}</label>
          <Select
            v-model="basvuruFiltre.durum"
            input-id="basvuru-filtre-durum"
            :aria-label="t('iseAlim.durum')"
            :options="basvuruDurumFiltreSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            data-test="basvuru-filtre-durum"
            @change="basvuruFiltreDegisti"
          />
        </div>
        <div class="filtre-alan filtre-alan--temizle">
          <Button
            :label="t('iseAlim.filtreTemizle')"
            icon="pi pi-filter-slash"
            text
            size="small"
            data-test="basvuru-filtre-temizle"
            @click="basvuruFiltreTemizle"
          />
        </div>
      </div>

      <div
        v-if="basvuruHata"
        class="ia-hata"
        role="alert"
        data-test="basvuru-list-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ basvuruHata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="basvurularYukle"
        />
      </div>
      <div
        v-else-if="basvuruYukleniyor && !basvurular.length"
        class="ia-iskelet"
        aria-hidden="true"
      >
        <SkeletonLoader
          v-for="i in 3"
          :key="i"
          :count="1"
          height="84px"
        />
      </div>
      <EmptyState
        v-else-if="!basvurular.length"
        yuzey
        icon="pi pi-users"
        :message="t('iseAlim.basvuruListeBos')"
        :sub-message="t('iseAlim.basvuruListeBosAlt')"
        data-test="basvuru-liste-bos"
      />
      <template v-else>
        <ul
          class="ia-liste"
          data-test="basvuru-listesi"
        >
          <li
            v-for="basvuru in basvurular"
            :key="basvuru.id"
            class="ia-kart"
            :data-test="`basvuru-satir-${basvuru.id}`"
          >
            <div class="ia-kart-ust">
              <div class="ia-kart-baslik">
                <strong class="ia-ad">{{ basvuru.adSoyad || `${basvuru.adayAd || ''} ${basvuru.adaySoyad || ''}`.trim() || '-' }}</strong>
                <span class="ia-no">{{ basvuru.ilanBaslik || '-' }}</span>
              </div>
              <div class="ia-etiketler">
                <Tag
                  :value="basvuruDurumEtiketi(basvuru.durum)"
                  :severity="basvuruDurumSeverity(basvuru.durum)"
                />
                <Tag
                  v-if="basvuru.kaynak"
                  :value="kaynakEtiketi(basvuru.kaynak)"
                  severity="secondary"
                />
              </div>
            </div>
            <div class="ia-kart-meta">
              <span
                v-if="basvuru.email"
                class="ia-meta"
              >
                <i
                  class="pi pi-envelope"
                  aria-hidden="true"
                />
                {{ basvuru.email }}
              </span>
              <span
                v-if="basvuru.telefon"
                class="ia-meta"
              >
                <i
                  class="pi pi-phone"
                  aria-hidden="true"
                />
                {{ basvuru.telefon }}
              </span>
              <span
                v-if="basvuru.puan != null"
                class="ia-meta"
              >
                <i
                  class="pi pi-star-fill"
                  aria-hidden="true"
                />
                {{ t('iseAlim.puanDegeri', { puan: basvuru.puan }) }}
              </span>
              <span class="ia-meta">
                <i
                  class="pi pi-comments"
                  aria-hidden="true"
                />
                {{ t('iseAlim.mulakatSayisi', { sayi: basvuru.mulakatSayisi ?? 0 }) }}
              </span>
              <span
                v-if="basvuru.teklifVar || basvuru.teklifDurumu"
                class="ia-meta"
              >
                <i
                  class="pi pi-file-edit"
                  aria-hidden="true"
                />
                {{ basvuru.teklifDurumu ? teklifDurumEtiketi(basvuru.teklifDurumu) : t('iseAlim.teklifVar') }}
              </span>
              <span
                v-if="basvuru.olusturmaTarihi"
                class="ia-meta"
              >
                <i
                  class="pi pi-clock"
                  aria-hidden="true"
                />
                {{ formatTarih(basvuru.olusturmaTarihi) }}
              </span>
            </div>
            <div class="ia-kart-aksiyonlar">
              <Button
                :label="t('iseAlim.detay')"
                icon="pi pi-eye"
                size="small"
                outlined
                :data-test="`basvuru-detay-${basvuru.id}`"
                @click="basvuruDetayAc(basvuru.id)"
              />
              <Button
                v-if="yazabilir"
                :label="t('common.edit')"
                icon="pi pi-pencil"
                size="small"
                outlined
                :data-test="`basvuru-duzenle-${basvuru.id}`"
                @click="basvuruDuzenleAc(basvuru)"
              />
            </div>
          </li>
        </ul>
        <div
          v-if="basvuruToplamSayfa > 1"
          class="ia-sayfalama"
          data-test="basvuru-sayfalama"
        >
          <Button
            icon="pi pi-chevron-left"
            :aria-label="t('iseAlim.sayfaOnceki')"
            outlined
            size="small"
            :disabled="basvuruSayfa <= 0"
            data-test="basvuru-sayfa-onceki"
            @click="basvuruSayfaDegistir(basvuruSayfa - 1)"
          />
          <span class="sayfa-bilgi">
            {{ t('iseAlim.sayfaBilgi', { sayfa: basvuruSayfa + 1, toplam: basvuruToplamSayfa }) }}
          </span>
          <Button
            icon="pi pi-chevron-right"
            :aria-label="t('iseAlim.sayfaSonraki')"
            outlined
            size="small"
            :disabled="basvuruSayfa + 1 >= basvuruToplamSayfa"
            data-test="basvuru-sayfa-sonraki"
            @click="basvuruSayfaDegistir(basvuruSayfa + 1)"
          />
        </div>
      </template>
    </section>

    <!-- ================= ILAN DETAY ================= -->
    <AppDialog
      v-model:visible="ilanDetay.gorunur"
      :header="t('iseAlim.ilanDetayBaslik')"
      size="xl"
      data-test="ilan-detay-dialog"
    >
      <div
        v-if="ilanDetay.yukleniyor"
        class="ia-durum"
        role="status"
        aria-live="polite"
      >
        <i
          class="pi pi-spin pi-spinner"
          aria-hidden="true"
        />
        <span>{{ t('iseAlim.ilanDetayYukleniyor') }}</span>
      </div>
      <div
        v-else-if="ilanDetay.hata"
        class="ia-hata"
        role="alert"
        data-test="ilan-detay-hata"
      >
        <span>{{ ilanDetay.hata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="ilanDetayYenile"
        />
      </div>
      <template v-else-if="ilanDetay.ilan">
        <div class="ia-detay-ust">
          <div class="ia-etiketler">
            <span class="ia-no">{{ ilanDetay.ilan.ilanNo || '-' }}</span>
            <Tag
              :value="ilanDurumEtiketi(ilanDetay.ilan.durum)"
              :severity="ilanDurumSeverity(ilanDetay.ilan.durum)"
            />
          </div>
          <Button
            v-if="yazabilir"
            :label="t('iseAlim.basvuruEkle')"
            icon="pi pi-plus"
            size="small"
            data-test="ilan-basvuru-ekle"
            @click="basvuruYeniAc(ilanDetay.ilan.id)"
          />
        </div>
        <h3 class="ia-bolum-baslik">
          {{ ilanDetay.ilan.baslik || '-' }}
        </h3>
        <dl class="ia-detay-grid">
          <div class="ia-detay-alan">
            <dt>{{ t('iseAlim.departman') }}</dt>
            <dd>{{ ilanDetay.ilan.departman || '-' }}</dd>
          </div>
          <div class="ia-detay-alan">
            <dt>{{ t('iseAlim.pozisyon') }}</dt>
            <dd>{{ ilanDetay.ilan.pozisyon || '-' }}</dd>
          </div>
          <div class="ia-detay-alan">
            <dt>{{ t('iseAlim.konum') }}</dt>
            <dd>{{ ilanDetay.ilan.konum || '-' }}</dd>
          </div>
          <div class="ia-detay-alan">
            <dt>{{ t('iseAlim.calismaSekli') }}</dt>
            <dd>{{ calismaSekliEtiketi(ilanDetay.ilan.calismaSekli) }}</dd>
          </div>
          <div class="ia-detay-alan">
            <dt>{{ t('iseAlim.deneyimSeviyesi') }}</dt>
            <dd>{{ deneyimEtiketi(ilanDetay.ilan.deneyimSeviyesi) }}</dd>
          </div>
          <div class="ia-detay-alan">
            <dt>{{ t('iseAlim.maasAraligi') }}</dt>
            <dd>{{ maasAraligiMetni(ilanDetay.ilan) }}</dd>
          </div>
          <div class="ia-detay-alan">
            <dt>{{ t('iseAlim.acilisTarihi') }}</dt>
            <dd>{{ formatTarih(ilanDetay.ilan.acilisTarihi) }}</dd>
          </div>
          <div class="ia-detay-alan">
            <dt>{{ t('iseAlim.kapanisTarihi') }}</dt>
            <dd>{{ formatTarih(ilanDetay.ilan.kapanisTarihi) }}</dd>
          </div>
          <div
            v-if="ilanDetay.ilan.aciklama"
            class="ia-detay-alan ia-detay-alan--genis"
          >
            <dt>{{ t('common.description') }}</dt>
            <dd class="ia-detay-icerik">
              {{ ilanDetay.ilan.aciklama }}
            </dd>
          </div>
        </dl>

        <h3 class="ia-bolum-baslik">
          {{ t('iseAlim.ilanIstatistik') }}
        </h3>
        <div
          class="ia-mini-istatistik"
          data-test="ilan-istatistik"
        >
          <span>{{ t('iseAlim.istatistikBasvuru') }}: <strong>{{ ilanDetay.istatistik?.basvuru ?? 0 }}</strong></span>
          <span>{{ t('iseAlim.istatistikMulakat') }}: <strong>{{ ilanDetay.istatistik?.mulakat ?? 0 }}</strong></span>
          <span>{{ t('iseAlim.istatistikTeklif') }}: <strong>{{ ilanDetay.istatistik?.teklif ?? 0 }}</strong></span>
          <span>{{ t('iseAlim.istatistikIseAlinan') }}: <strong>{{ ilanDetay.istatistik?.iseAlinan ?? 0 }}</strong></span>
        </div>

        <h3 class="ia-bolum-baslik">
          {{ t('iseAlim.ilanBasvurulari') }}
        </h3>
        <div class="ia-tablo-alan">
          <table
            class="ia-tablo"
            data-test="ilan-basvurulari"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('iseAlim.aday') }}
                </th>
                <th scope="col">
                  {{ t('iseAlim.eposta') }}
                </th>
                <th scope="col">
                  {{ t('iseAlim.durum') }}
                </th>
                <th scope="col">
                  {{ t('common.actions') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="basvuru in ilanDetay.basvurular"
                :key="basvuru.id"
              >
                <td>{{ basvuru.adSoyad || `${basvuru.adayAd || ''} ${basvuru.adaySoyad || ''}`.trim() || '-' }}</td>
                <td>{{ basvuru.email || '-' }}</td>
                <td>
                  <Tag
                    :value="basvuruDurumEtiketi(basvuru.durum)"
                    :severity="basvuruDurumSeverity(basvuru.durum)"
                  />
                </td>
                <td>
                  <Button
                    :label="t('iseAlim.detay')"
                    icon="pi pi-eye"
                    size="small"
                    outlined
                    :data-test="`ilan-basvuru-detay-${basvuru.id}`"
                    @click="basvuruDetayAc(basvuru.id)"
                  />
                </td>
              </tr>
              <tr v-if="!ilanDetay.basvurular.length">
                <td colspan="4">
                  {{ t('iseAlim.ilanBasvuruYok') }}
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
          data-test="ilan-detay-kapat"
          @click="ilanDetay.gorunur = false"
        />
      </template>
    </AppDialog>

    <!-- ================= ILAN FORM ================= -->
    <AppDialog
      v-model:visible="ilanFormGorunur"
      :header="ilanForm.id ? t('iseAlim.ilanDuzenle') : t('iseAlim.yeniIlan')"
      size="lg"
      data-test="ilan-form-dialog"
    >
      <form
        class="form-grid"
        novalidate
        data-test="ilan-form"
        @submit.prevent="ilanKaydet"
      >
        <FormField
          :label="t('iseAlim.baslik')"
          :required="true"
          :error="ilanFormHata.baslik"
        >
          <template #default="{ id, hataId, hatali }">
            <InputText
              :id="id"
              v-model="ilanForm.baslik"
              class="w-full"
              :invalid="hatali"
              :aria-describedby="hatali ? hataId : undefined"
              data-test="ilan-baslik"
            />
          </template>
        </FormField>
        <div class="form-iki-kolon">
          <FormField :label="t('iseAlim.departman')">
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="ilanForm.departman"
                class="w-full"
                data-test="ilan-departman"
              />
            </template>
          </FormField>
          <FormField :label="t('iseAlim.pozisyon')">
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="ilanForm.pozisyon"
                class="w-full"
                data-test="ilan-pozisyon"
              />
            </template>
          </FormField>
        </div>
        <FormField :label="t('common.description')">
          <template #default="{ id }">
            <Textarea
              :id="id"
              v-model="ilanForm.aciklama"
              rows="2"
              class="w-full"
              data-test="ilan-aciklama"
            />
          </template>
        </FormField>
        <div class="form-iki-kolon">
          <FormField :label="t('iseAlim.konum')">
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="ilanForm.konum"
                class="w-full"
                data-test="ilan-konum"
              />
            </template>
          </FormField>
          <FormField :label="t('iseAlim.calismaSekli')">
            <template #default="{ id, etiketId }">
              <Select
                v-model="ilanForm.calismaSekli"
                :input-id="id"
                :options="calismaSekliSecenekleri"
                option-label="label"
                option-value="value"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="ilan-calisma-sekli"
              />
            </template>
          </FormField>
        </div>
        <div class="form-iki-kolon">
          <FormField :label="t('iseAlim.deneyimSeviyesi')">
            <template #default="{ id, etiketId }">
              <Select
                v-model="ilanForm.deneyimSeviyesi"
                :input-id="id"
                :options="deneyimSecenekleri"
                option-label="label"
                option-value="value"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="ilan-deneyim"
              />
            </template>
          </FormField>
          <div class="form-iki-kolon">
            <FormField :label="t('iseAlim.maasAlt')">
              <template #default="{ id }">
                <InputNumber
                  v-model="ilanForm.maasAlt"
                  :input-id="id"
                  :aria-label="t('iseAlim.maasAlt')"
                  :min="0"
                  :max-fraction-digits="2"
                  class="w-full"
                  data-test="ilan-maas-alt"
                />
              </template>
            </FormField>
            <FormField :label="t('iseAlim.maasUst')">
              <template #default="{ id }">
                <InputNumber
                  v-model="ilanForm.maasUst"
                  :input-id="id"
                  :aria-label="t('iseAlim.maasUst')"
                  :min="0"
                  :max-fraction-digits="2"
                  class="w-full"
                  data-test="ilan-maas-ust"
                />
              </template>
            </FormField>
          </div>
        </div>
        <div class="form-iki-kolon">
          <FormField :label="t('iseAlim.acilisTarihi')">
            <template #default="{ id }">
              <DatePicker
                v-model="ilanForm.acilisTarihi"
                :input-id="id"
                date-format="dd.mm.yy"
                :aria-label="t('iseAlim.acilisTarihi')"
                class="w-full"
                data-test="ilan-acilis"
              />
            </template>
          </FormField>
          <FormField :label="t('iseAlim.kapanisTarihi')">
            <template #default="{ id }">
              <DatePicker
                v-model="ilanForm.kapanisTarihi"
                :input-id="id"
                date-format="dd.mm.yy"
                :aria-label="t('iseAlim.kapanisTarihi')"
                class="w-full"
                data-test="ilan-kapanis"
              />
            </template>
          </FormField>
        </div>
        <p
          v-if="ilanFormHata.genel"
          class="alan-hata"
          role="alert"
          data-test="ilan-form-hata"
        >
          {{ ilanFormHata.genel }}
        </p>
      </form>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="ilan-form-vazgec"
          @click="ilanFormGorunur = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="ilanKaydediliyor"
          data-test="ilan-kaydet"
          @click="ilanKaydet"
        />
      </template>
    </AppDialog>

    <!-- ================= BASVURU FORM ================= -->
    <AppDialog
      v-model:visible="basvuruFormGorunur"
      :header="basvuruForm.id ? t('iseAlim.basvuruDuzenle') : t('iseAlim.yeniBasvuru')"
      size="lg"
      data-test="basvuru-form-dialog"
    >
      <form
        class="form-grid"
        novalidate
        data-test="basvuru-form"
        @submit.prevent="basvuruKaydet"
      >
        <FormField
          :label="t('iseAlim.ilan')"
          :required="true"
          :error="basvuruFormHata.ilanId"
        >
          <template #default="{ id, etiketId }">
            <Select
              v-model="basvuruForm.ilanId"
              :input-id="id"
              :options="ilanSecenekListesi"
              option-label="label"
              option-value="value"
              :disabled="Boolean(basvuruForm.id)"
              :aria-labelledby="etiketId"
              class="w-full"
              data-test="basvuru-ilan"
            />
          </template>
        </FormField>
        <div class="form-iki-kolon">
          <FormField
            :label="t('iseAlim.ad')"
            :required="true"
            :error="basvuruFormHata.adayAd"
          >
            <template #default="{ id, hataId, hatali }">
              <InputText
                :id="id"
                v-model="basvuruForm.adayAd"
                class="w-full"
                :invalid="hatali"
                :aria-describedby="hatali ? hataId : undefined"
                data-test="basvuru-ad"
              />
            </template>
          </FormField>
          <FormField
            :label="t('iseAlim.soyad')"
            :required="true"
            :error="basvuruFormHata.adaySoyad"
          >
            <template #default="{ id, hataId, hatali }">
              <InputText
                :id="id"
                v-model="basvuruForm.adaySoyad"
                class="w-full"
                :invalid="hatali"
                :aria-describedby="hatali ? hataId : undefined"
                data-test="basvuru-soyad"
              />
            </template>
          </FormField>
        </div>
        <div class="form-iki-kolon">
          <FormField
            :label="t('iseAlim.eposta')"
            :required="true"
            :error="basvuruFormHata.email"
          >
            <template #default="{ id, hataId, hatali }">
              <InputText
                :id="id"
                v-model="basvuruForm.email"
                type="email"
                class="w-full"
                :invalid="hatali"
                :aria-describedby="hatali ? hataId : undefined"
                data-test="basvuru-email"
              />
            </template>
          </FormField>
          <FormField :label="t('iseAlim.telefon')">
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="basvuruForm.telefon"
                class="w-full"
                data-test="basvuru-telefon"
              />
            </template>
          </FormField>
        </div>
        <div class="form-iki-kolon">
          <FormField :label="t('iseAlim.tcKimlik')">
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="basvuruForm.tcKimlik"
                class="w-full"
                data-test="basvuru-tc"
              />
            </template>
          </FormField>
          <FormField :label="t('iseAlim.dogumTarihi')">
            <template #default="{ id }">
              <DatePicker
                v-model="basvuruForm.dogumTarihi"
                :input-id="id"
                date-format="dd.mm.yy"
                :aria-label="t('iseAlim.dogumTarihi')"
                class="w-full"
                data-test="basvuru-dogum"
              />
            </template>
          </FormField>
        </div>
        <div class="form-iki-kolon">
          <FormField :label="t('iseAlim.kaynak')">
            <template #default="{ id, etiketId }">
              <Select
                v-model="basvuruForm.kaynak"
                :input-id="id"
                :options="kaynakSecenekleri"
                option-label="label"
                option-value="value"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="basvuru-kaynak"
              />
            </template>
          </FormField>
          <FormField :label="t('iseAlim.puan')">
            <template #default="{ id }">
              <InputNumber
                v-model="basvuruForm.puan"
                :input-id="id"
                :aria-label="t('iseAlim.puan')"
                :min="1"
                :max="5"
                :min-fraction-digits="0"
                :max-fraction-digits="0"
                class="w-full"
                data-test="basvuru-puan"
              />
            </template>
          </FormField>
        </div>
        <FormField :label="t('iseAlim.ozgecmis')">
          <template #default="{ id }">
            <Textarea
              :id="id"
              v-model="basvuruForm.ozgecmis"
              rows="2"
              class="w-full"
              data-test="basvuru-ozgecmis"
            />
          </template>
        </FormField>
        <FormField :label="t('iseAlim.notlar')">
          <template #default="{ id }">
            <Textarea
              :id="id"
              v-model="basvuruForm.notlar"
              rows="2"
              class="w-full"
              data-test="basvuru-notlar"
            />
          </template>
        </FormField>
        <p
          v-if="basvuruFormHata.genel"
          class="alan-hata"
          role="alert"
          data-test="basvuru-form-hata"
        >
          {{ basvuruFormHata.genel }}
        </p>
      </form>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="basvuru-form-vazgec"
          @click="basvuruFormGorunur = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="basvuruKaydediliyor"
          data-test="basvuru-kaydet"
          @click="basvuruKaydet"
        />
      </template>
    </AppDialog>

    <!-- ================= BASVURU DETAY ================= -->
    <AppDialog
      v-model:visible="basvuruDetay.gorunur"
      :header="t('iseAlim.basvuruDetayBaslik')"
      size="xl"
      data-test="basvuru-detay-dialog"
    >
      <div
        v-if="basvuruDetay.yukleniyor"
        class="ia-durum"
        role="status"
        aria-live="polite"
      >
        <i
          class="pi pi-spin pi-spinner"
          aria-hidden="true"
        />
        <span>{{ t('iseAlim.basvuruDetayYukleniyor') }}</span>
      </div>
      <div
        v-else-if="basvuruDetay.hata"
        class="ia-hata"
        role="alert"
        data-test="basvuru-detay-hata"
      >
        <span>{{ basvuruDetay.hata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="basvuruDetayYenile"
        />
      </div>
      <template v-else-if="basvuruDetay.basvuru">
        <div class="ia-detay-ust">
          <div class="ia-etiketler">
            <Tag
              :value="basvuruDurumEtiketi(basvuruDetay.basvuru.durum)"
              :severity="basvuruDurumSeverity(basvuruDetay.basvuru.durum)"
            />
            <Tag
              v-if="basvuruDetay.basvuru.kaynak"
              :value="kaynakEtiketi(basvuruDetay.basvuru.kaynak)"
              severity="secondary"
            />
          </div>
          <div
            v-if="yazabilir"
            class="ia-durum-aksiyonlar"
          >
            <Button
              v-for="gecis in basvuruGecisleri(basvuruDetay.basvuru.durum)"
              :key="gecis.durum"
              :label="t(gecis.labelKey)"
              :icon="gecis.icon"
              size="small"
              :severity="gecis.tehlikeli ? 'danger' : undefined"
              :outlined="gecis.tehlikeli"
              :data-test="`basvuru-durum-${gecis.durum}`"
              @click="gecis.islem()"
            />
          </div>
        </div>

        <h3 class="ia-bolum-baslik">
          {{ basvuruDetay.basvuru.adSoyad || `${basvuruDetay.basvuru.adayAd || ''} ${basvuruDetay.basvuru.adaySoyad || ''}`.trim() || '-' }}
        </h3>

        <dl class="ia-detay-grid">
          <div class="ia-detay-alan">
            <dt>{{ t('iseAlim.ilan') }}</dt>
            <dd>{{ basvuruDetay.basvuru.ilanBaslik || '-' }}</dd>
          </div>
          <div class="ia-detay-alan">
            <dt>{{ t('iseAlim.eposta') }}</dt>
            <dd>{{ basvuruDetay.basvuru.email || '-' }}</dd>
          </div>
          <div class="ia-detay-alan">
            <dt>{{ t('iseAlim.telefon') }}</dt>
            <dd>{{ basvuruDetay.basvuru.telefon || '-' }}</dd>
          </div>
          <div class="ia-detay-alan">
            <dt>{{ t('iseAlim.tcKimlik') }}</dt>
            <dd>{{ basvuruDetay.basvuru.tcKimlik || '-' }}</dd>
          </div>
          <div class="ia-detay-alan">
            <dt>{{ t('iseAlim.dogumTarihi') }}</dt>
            <dd>{{ formatTarih(basvuruDetay.basvuru.dogumTarihi) }}</dd>
          </div>
          <div class="ia-detay-alan">
            <dt>{{ t('iseAlim.puan') }}</dt>
            <dd>{{ basvuruDetay.basvuru.puan != null ? basvuruDetay.basvuru.puan : '-' }}</dd>
          </div>
          <div
            v-if="basvuruDetay.basvuru.ozgecmis"
            class="ia-detay-alan ia-detay-alan--genis"
          >
            <dt>{{ t('iseAlim.ozgecmis') }}</dt>
            <dd class="ia-detay-icerik">
              {{ basvuruDetay.basvuru.ozgecmis }}
            </dd>
          </div>
          <div
            v-if="basvuruDetay.basvuru.notlar"
            class="ia-detay-alan ia-detay-alan--genis"
          >
            <dt>{{ t('iseAlim.notlar') }}</dt>
            <dd class="ia-detay-icerik">
              {{ basvuruDetay.basvuru.notlar }}
            </dd>
          </div>
        </dl>

        <!-- Mulakatlar -->
        <div class="ia-bolum-ust">
          <h3 class="ia-bolum-baslik">
            {{ t('iseAlim.mulakatlar') }}
          </h3>
          <Button
            v-if="yazabilir && basvuruDetay.basvuru.durum !== 'REDDEDILDI' && basvuruDetay.basvuru.durum !== 'GERI_CEKILDI'"
            :label="t('iseAlim.mulakatPlanla')"
            icon="pi pi-plus"
            size="small"
            outlined
            data-test="mulakat-ekle"
            @click="mulakatYeniAc"
          />
        </div>
        <div
          v-if="!basvuruDetay.mulakatlar.length"
          class="ia-not"
          data-test="mulakat-yok"
        >
          {{ t('iseAlim.mulakatYok') }}
        </div>
        <ul
          v-else
          class="ia-alt-liste"
          data-test="basvuru-mulakatlar"
        >
          <li
            v-for="mulakat in basvuruDetay.mulakatlar"
            :key="mulakat.id"
            class="ia-alt-kart"
            :data-test="`mulakat-satir-${mulakat.id}`"
          >
            <div class="ia-kart-ust">
              <div class="ia-kart-baslik">
                <strong class="ia-ad">{{ mulakatTuruEtiketi(mulakat.tur) }}</strong>
                <span class="ia-meta">{{ formatTarihSaat(mulakat.planlananTarih) }}</span>
              </div>
              <div class="ia-etiketler">
                <Tag
                  :value="mulakatDurumEtiketi(mulakat.durum)"
                  :severity="mulakatDurumSeverity(mulakat.durum)"
                />
                <Tag
                  v-if="mulakat.puan != null"
                  :value="t('iseAlim.puanDegeri', { puan: mulakat.puan })"
                  severity="secondary"
                />
              </div>
            </div>
            <div class="ia-kart-meta">
              <span
                v-if="mulakat.sureDk != null"
                class="ia-meta"
              >
                <i
                  class="pi pi-clock"
                  aria-hidden="true"
                />
                {{ t('iseAlim.dakika', { sayi: mulakat.sureDk }) }}
              </span>
              <span
                v-if="mulakat.konum"
                class="ia-meta"
              >
                <i
                  class="pi pi-map-marker"
                  aria-hidden="true"
                />
                {{ mulakat.konum }}
              </span>
              <span
                v-if="mulakat.mulakatciAd"
                class="ia-meta"
              >
                <i
                  class="pi pi-user"
                  aria-hidden="true"
                />
                {{ mulakat.mulakatciAd }}
              </span>
            </div>
            <p
              v-if="mulakat.notlar"
              class="ia-not-metin"
            >
              {{ mulakat.notlar }}
            </p>
            <p
              v-if="mulakat.degerlendirme"
              class="ia-not-metin"
            >
              <strong>{{ t('iseAlim.degerlendirme') }}:</strong> {{ mulakat.degerlendirme }}
            </p>
            <div
              v-if="yazabilir"
              class="ia-kart-aksiyonlar"
            >
              <Button
                :label="t('common.edit')"
                icon="pi pi-pencil"
                size="small"
                outlined
                :data-test="`mulakat-duzenle-${mulakat.id}`"
                @click="mulakatDuzenleAc(mulakat)"
              />
              <Button
                v-if="mulakat.durum === 'PLANLANDI'"
                :label="t('iseAlim.iptalEt')"
                icon="pi pi-ban"
                size="small"
                text
                severity="danger"
                :data-test="`mulakat-iptal-${mulakat.id}`"
                @click="mulakatDurumAksiyon(mulakat, 'IPTAL')"
              />
              <Button
                :label="t('common.delete')"
                icon="pi pi-trash"
                size="small"
                text
                severity="danger"
                :data-test="`mulakat-sil-${mulakat.id}`"
                @click="mulakatSilOnayAc(mulakat)"
              />
            </div>
          </li>
        </ul>

        <!-- Teklif -->
        <div class="ia-bolum-ust">
          <h3 class="ia-bolum-baslik">
            {{ t('iseAlim.teklif') }}
          </h3>
          <Button
            v-if="yazabilir && !basvuruDetay.teklif"
            :label="t('iseAlim.teklifOlustur')"
            icon="pi pi-plus"
            size="small"
            outlined
            data-test="teklif-olustur"
            @click="teklifYeniAc"
          />
        </div>
        <div
          v-if="!basvuruDetay.teklif"
          class="ia-not"
          data-test="teklif-yok"
        >
          {{ t('iseAlim.teklifYok') }}
        </div>
        <div
          v-else
          class="ia-teklif-kart"
          data-test="basvuru-teklif"
        >
          <div class="ia-kart-ust">
            <div class="ia-kart-baslik">
              <strong class="ia-ad">{{ basvuruDetay.teklif.pozisyon || t('iseAlim.teklif') }}</strong>
              <span class="ia-meta">{{ t('iseAlim.teklifMaas') }}: {{ formatPara(basvuruDetay.teklif.maas, basvuruDetay.teklif.paraBirimi || 'TRY') }}</span>
            </div>
            <div class="ia-etiketler">
              <Tag
                :value="teklifDurumEtiketi(basvuruDetay.teklif.durum)"
                :severity="teklifDurumSeverity(basvuruDetay.teklif.durum)"
              />
            </div>
          </div>
          <div class="ia-kart-meta">
            <span
              v-if="basvuruDetay.teklif.baslangicTarihi"
              class="ia-meta"
            >
              <i
                class="pi pi-calendar"
                aria-hidden="true"
              />
              {{ t('iseAlim.baslangicTarihi') }}: {{ formatTarih(basvuruDetay.teklif.baslangicTarihi) }}
            </span>
            <span
              v-if="basvuruDetay.teklif.sonGecerlilik"
              class="ia-meta"
            >
              <i
                class="pi pi-calendar-times"
                aria-hidden="true"
              />
              {{ t('iseAlim.sonGecerlilik') }}: {{ formatTarih(basvuruDetay.teklif.sonGecerlilik) }}
            </span>
          </div>
          <p
            v-if="basvuruDetay.teklif.notlar"
            class="ia-not-metin"
          >
            {{ basvuruDetay.teklif.notlar }}
          </p>
          <div
            v-if="yazabilir"
            class="ia-kart-aksiyonlar"
          >
            <Button
              :label="t('common.edit')"
              icon="pi pi-pencil"
              size="small"
              outlined
              data-test="teklif-duzenle"
              @click="teklifDuzenleAc"
            />
            <Button
              v-for="gecis in teklifGecisleri(basvuruDetay.teklif.durum)"
              :key="gecis.durum"
              :label="t(gecis.labelKey)"
              :icon="gecis.icon"
              size="small"
              :severity="gecis.tehlikeli ? 'danger' : undefined"
              :outlined="gecis.tehlikeli"
              :data-test="`teklif-durum-${gecis.durum}`"
              @click="teklifDurumAksiyon(gecis.durum, gecis.tehlikeli)"
            />
          </div>
        </div>
      </template>
      <template #footer>
        <Button
          :label="t('common.close')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="basvuru-detay-kapat"
          @click="basvuruDetay.gorunur = false"
        />
      </template>
    </AppDialog>

    <!-- ================= MULAKAT FORM ================= -->
    <AppDialog
      v-model:visible="mulakatFormGorunur"
      :header="mulakatForm.id ? t('iseAlim.mulakatDuzenle') : t('iseAlim.mulakatPlanla')"
      size="md"
      data-test="mulakat-form-dialog"
    >
      <form
        class="form-grid"
        novalidate
        @submit.prevent="mulakatKaydet"
      >
        <div class="form-iki-kolon">
          <FormField
            :label="t('iseAlim.mulakatTuru')"
            :required="true"
          >
            <template #default="{ id, etiketId }">
              <Select
                v-model="mulakatForm.tur"
                :input-id="id"
                :options="mulakatTuruSecenekleri"
                option-label="label"
                option-value="value"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="mulakat-tur"
              />
            </template>
          </FormField>
          <FormField
            :label="t('iseAlim.planlananTarih')"
            :required="true"
          >
            <template #default="{ id }">
              <DatePicker
                v-model="mulakatForm.planlananTarih"
                :input-id="id"
                date-format="dd.mm.yy"
                show-time
                hour-format="24"
                :aria-label="t('iseAlim.planlananTarih')"
                class="w-full"
                data-test="mulakat-tarih"
              />
            </template>
          </FormField>
        </div>
        <div class="form-iki-kolon">
          <FormField :label="t('iseAlim.sureDk')">
            <template #default="{ id }">
              <InputNumber
                v-model="mulakatForm.sureDk"
                :input-id="id"
                :aria-label="t('iseAlim.sureDk')"
                :min="1"
                :max-fraction-digits="0"
                class="w-full"
                data-test="mulakat-sure"
              />
            </template>
          </FormField>
          <FormField :label="t('iseAlim.konum')">
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="mulakatForm.konum"
                class="w-full"
                data-test="mulakat-konum"
              />
            </template>
          </FormField>
        </div>
        <FormField :label="t('iseAlim.mulakatci')">
          <template #default="{ id, etiketId }">
            <Select
              v-model="mulakatForm.mulakatciKullaniciId"
              :input-id="id"
              :options="kullanicilar"
              option-label="ad"
              option-value="id"
              show-clear
              :aria-labelledby="etiketId"
              class="w-full"
              data-test="mulakat-mulakatci"
            />
          </template>
        </FormField>
        <FormField :label="t('iseAlim.notlar')">
          <template #default="{ id }">
            <Textarea
              :id="id"
              v-model="mulakatForm.notlar"
              rows="2"
              class="w-full"
              data-test="mulakat-notlar"
            />
          </template>
        </FormField>
        <template v-if="mulakatForm.id">
          <div class="form-iki-kolon">
            <FormField :label="t('iseAlim.mulakatDurumu')">
              <template #default="{ id, etiketId }">
                <Select
                  v-model="mulakatForm.durum"
                  :input-id="id"
                  :options="mulakatDurumSecenekleri"
                  option-label="label"
                  option-value="value"
                  :aria-labelledby="etiketId"
                  class="w-full"
                  data-test="mulakat-durum"
                />
              </template>
            </FormField>
            <FormField :label="t('iseAlim.puan')">
              <template #default="{ id }">
                <InputNumber
                  v-model="mulakatForm.puan"
                  :input-id="id"
                  :aria-label="t('iseAlim.puan')"
                  :min="1"
                  :max="5"
                  :min-fraction-digits="0"
                  :max-fraction-digits="0"
                  class="w-full"
                  data-test="mulakat-puan"
                />
              </template>
            </FormField>
          </div>
          <FormField :label="t('iseAlim.degerlendirme')">
            <template #default="{ id }">
              <Textarea
                :id="id"
                v-model="mulakatForm.degerlendirme"
                rows="2"
                class="w-full"
                data-test="mulakat-degerlendirme"
              />
            </template>
          </FormField>
        </template>
        <p
          v-if="mulakatFormHata"
          class="alan-hata"
          role="alert"
          data-test="mulakat-form-hata"
        >
          {{ mulakatFormHata }}
        </p>
      </form>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="mulakat-form-vazgec"
          @click="mulakatFormGorunur = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="mulakatKaydediliyor"
          data-test="mulakat-kaydet"
          @click="mulakatKaydet"
        />
      </template>
    </AppDialog>

    <!-- ================= TEKLIF FORM ================= -->
    <AppDialog
      v-model:visible="teklifFormGorunur"
      :header="teklifForm.id ? t('iseAlim.teklifDuzenle') : t('iseAlim.teklifOlustur')"
      size="md"
      data-test="teklif-form-dialog"
    >
      <form
        class="form-grid"
        novalidate
        @submit.prevent="teklifKaydet"
      >
        <FormField :label="t('iseAlim.pozisyon')">
          <template #default="{ id }">
            <InputText
              :id="id"
              v-model="teklifForm.pozisyon"
              class="w-full"
              data-test="teklif-pozisyon"
            />
          </template>
        </FormField>
        <div class="form-iki-kolon">
          <FormField :label="t('iseAlim.maas')">
            <template #default="{ id }">
              <InputNumber
                v-model="teklifForm.maas"
                :input-id="id"
                :aria-label="t('iseAlim.maas')"
                :min="0"
                :max-fraction-digits="2"
                class="w-full"
                data-test="teklif-maas"
              />
            </template>
          </FormField>
          <FormField :label="t('iseAlim.paraBirimi')">
            <template #default="{ id, etiketId }">
              <Select
                v-model="teklifForm.paraBirimi"
                :input-id="id"
                :options="paraBirimiSecenekleri"
                option-label="label"
                option-value="value"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="teklif-para"
              />
            </template>
          </FormField>
        </div>
        <div class="form-iki-kolon">
          <FormField :label="t('iseAlim.baslangicTarihi')">
            <template #default="{ id }">
              <DatePicker
                v-model="teklifForm.baslangicTarihi"
                :input-id="id"
                date-format="dd.mm.yy"
                :aria-label="t('iseAlim.baslangicTarihi')"
                class="w-full"
                data-test="teklif-baslangic"
              />
            </template>
          </FormField>
          <FormField :label="t('iseAlim.sonGecerlilik')">
            <template #default="{ id }">
              <DatePicker
                v-model="teklifForm.sonGecerlilik"
                :input-id="id"
                date-format="dd.mm.yy"
                :aria-label="t('iseAlim.sonGecerlilik')"
                class="w-full"
                data-test="teklif-gecerlilik"
              />
            </template>
          </FormField>
        </div>
        <FormField :label="t('iseAlim.notlar')">
          <template #default="{ id }">
            <Textarea
              :id="id"
              v-model="teklifForm.notlar"
              rows="2"
              class="w-full"
              data-test="teklif-notlar"
            />
          </template>
        </FormField>
        <p
          v-if="teklifFormHata"
          class="alan-hata"
          role="alert"
          data-test="teklif-form-hata"
        >
          {{ teklifFormHata }}
        </p>
      </form>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="teklif-form-vazgec"
          @click="teklifFormGorunur = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="teklifKaydediliyor"
          data-test="teklif-kaydet"
          @click="teklifKaydet"
        />
      </template>
    </AppDialog>

    <!-- ================= ISE AL FORM ================= -->
    <AppDialog
      v-model:visible="iseAlFormGorunur"
      :header="t('iseAlim.iseAlBaslik')"
      size="lg"
      data-test="ise-al-dialog"
    >
      <form
        class="form-grid"
        novalidate
        data-test="ise-al-form"
        @submit.prevent="iseAlKaydet"
      >
        <div class="form-iki-kolon">
          <FormField :label="t('iseAlim.iseGirisTarihi')">
            <template #default="{ id }">
              <DatePicker
                v-model="iseAlForm.iseGirisTarihi"
                :input-id="id"
                date-format="dd.mm.yy"
                :aria-label="t('iseAlim.iseGirisTarihi')"
                class="w-full"
                data-test="ise-al-tarih"
              />
            </template>
          </FormField>
          <FormField :label="t('iseAlim.rol')">
            <template #default="{ id, etiketId }">
              <Select
                v-model="iseAlForm.rol"
                :input-id="id"
                :options="rolSecenekleri"
                option-label="label"
                option-value="value"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="ise-al-rol"
              />
            </template>
          </FormField>
        </div>
        <div class="form-iki-kolon">
          <FormField :label="t('iseAlim.departman')">
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="iseAlForm.departman"
                class="w-full"
                data-test="ise-al-departman"
              />
            </template>
          </FormField>
          <FormField :label="t('iseAlim.pozisyon')">
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="iseAlForm.pozisyon"
                class="w-full"
                data-test="ise-al-pozisyon"
              />
            </template>
          </FormField>
        </div>
        <div class="form-iki-kolon">
          <FormField :label="t('iseAlim.maas')">
            <template #default="{ id }">
              <InputNumber
                v-model="iseAlForm.maas"
                :input-id="id"
                :aria-label="t('iseAlim.maas')"
                :min="0"
                :max-fraction-digits="2"
                class="w-full"
                data-test="ise-al-maas"
              />
            </template>
          </FormField>
          <FormField :label="t('iseAlim.telefon')">
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="iseAlForm.telefon"
                class="w-full"
                data-test="ise-al-telefon"
              />
            </template>
          </FormField>
        </div>
        <div class="form-iki-kolon">
          <FormField :label="t('iseAlim.eposta')">
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="iseAlForm.email"
                type="email"
                class="w-full"
                data-test="ise-al-email"
              />
            </template>
          </FormField>
          <FormField
            :label="t('iseAlim.kullaniciHesabi')"
            :hint="t('iseAlim.kullaniciHesabiIpucu')"
          >
            <template #default="{ id, etiketId }">
              <Select
                v-model="iseAlForm.kullaniciId"
                :input-id="id"
                :options="kullanicilar"
                option-label="ad"
                option-value="id"
                show-clear
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="ise-al-kullanici"
              />
            </template>
          </FormField>
        </div>
        <FormField :label="t('iseAlim.adres')">
          <template #default="{ id }">
            <Textarea
              :id="id"
              v-model="iseAlForm.adres"
              rows="2"
              class="w-full"
              data-test="ise-al-adres"
            />
          </template>
        </FormField>
        <p
          v-if="iseAlFormHata"
          class="alan-hata"
          role="alert"
          data-test="ise-al-hata"
        >
          {{ iseAlFormHata }}
        </p>
      </form>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="ise-al-vazgec"
          @click="iseAlFormGorunur = false"
        />
        <Button
          :label="t('iseAlim.iseAlOnayla')"
          icon="pi pi-check"
          :loading="iseAlKaydediliyor"
          data-test="ise-al-kaydet"
          @click="iseAlKaydet"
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
import { iseAlimAPI } from '../api/index.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { useAuthStore } from '../stores/authStore.js'
import { formatTarih, formatTarihSaat, formatPara, formatYuzde, getLocalDateString } from '../utils/format.js'

const { t } = useI18n()
const toastBildirim = useToastBildirim()
const authStore = useAuthStore()

const yazabilir = computed(() => {
  try {
    return Boolean(authStore.isAdmin || authStore.hasPermission?.('ISEALIM_WRITE'))
  } catch {
    return false
  }
})

const ILAN_DURUMLARI = ['TASLAK', 'YAYINDA', 'KAPALI', 'IPTAL']
const CALISMA_SEKILLERI = ['TAM_ZAMANLI', 'YARI_ZAMANLI', 'SOZLESMELI', 'STAJ']
const DENEYIM_SEVIYELERI = ['JUNIOR', 'ORTA', 'UZMAN', 'YONETICI']
const BASVURU_DURUMLARI = ['YENI', 'ELEME', 'MULAKAT', 'TEKLIF', 'ISE_ALINDI', 'REDDEDILDI', 'GERI_CEKILDI']
const KAYNAKLAR = ['WEB', 'REFERANS', 'LINKEDIN', 'AJANS', 'FUAR', 'DIGER']
const MULAKAT_TURLERI = ['TELEFON', 'ONLINE', 'YUZYUZE', 'TEKNIK']
const MULAKAT_DURUMLARI = ['PLANLANDI', 'TAMAMLANDI', 'IPTAL']
const ROL_SECENEKLERI = ['USER', 'ADMIN', 'MUHASEBE', 'DRIVER', 'SOFOR', 'DEPOCU', 'DIGER']
const PARA_BIRIMLERI = ['TRY', 'USD', 'EUR']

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
const tarihSaatParam = (deger) => {
  if (!deger) return null
  const d = deger instanceof Date ? deger : new Date(deger)
  if (isNaN(d.getTime())) return null
  const p = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}T${p(d.getHours())}:${p(d.getMinutes())}:00`
}

/* ------------------------- Sekmeler ------------------------- */
const sekmeler = [
  { id: 'ilanlar', labelKey: 'iseAlim.tabIlanlar', icon: 'pi pi-briefcase' },
  { id: 'basvurular', labelKey: 'iseAlim.tabBasvurular', icon: 'pi pi-users' }
]
const aktifSekme = ref('ilanlar')

const sekmeSec = (id) => {
  aktifSekme.value = id
  if (id === 'basvurular') {
    basvurularYukle()
    tumIlanlariYukle()
  }
}
const sekmeKaydir = (yon) => {
  const i = sekmeler.findIndex((s) => s.id === aktifSekme.value)
  const yeni = (i + yon + sekmeler.length) % sekmeler.length
  sekmeSec(sekmeler[yeni].id)
  requestAnimationFrame(() => {
    document.getElementById(`ise-alim-tab-${sekmeler[yeni].id}`)?.focus?.()
  })
}
const ustAksiyon = computed(() => {
  if (!yazabilir.value) return null
  if (aktifSekme.value === 'ilanlar') {
    return { labelKey: 'iseAlim.yeniIlan', icon: 'pi pi-plus', test: 'ise-alim-yeni-ilan', calistir: ilanYeniAc }
  }
  return { labelKey: 'iseAlim.yeniBasvuru', icon: 'pi pi-plus', test: 'ise-alim-yeni-basvuru', calistir: () => basvuruYeniAc() }
})

/* ------------------------- Etiketler ------------------------- */
const ilanDurumEtiketi = (durum) =>
  ({
    TASLAK: t('iseAlim.ilanDurumTASLAK'),
    YAYINDA: t('iseAlim.ilanDurumYAYINDA'),
    KAPALI: t('iseAlim.ilanDurumKAPALI'),
    IPTAL: t('iseAlim.ilanDurumIPTAL')
  })[durum] || durum || '-'
const ilanDurumSeverity = (durum) =>
  ({ TASLAK: 'info', YAYINDA: 'success', KAPALI: 'secondary', IPTAL: 'danger' })[durum] || 'secondary'
const ilanDurumFiltreSecenekleri = computed(() => [
  { value: '', label: t('iseAlim.tumDurumlar') },
  ...ILAN_DURUMLARI.map((d) => ({ value: d, label: ilanDurumEtiketi(d) }))
])
const ilanDuzenlenebilir = (durum) => ['TASLAK', 'YAYINDA'].includes(durum)

const calismaSekliEtiketi = (deger) =>
  ({
    TAM_ZAMANLI: t('iseAlim.calismaTAM_ZAMANLI'),
    YARI_ZAMANLI: t('iseAlim.calismaYARI_ZAMANLI'),
    SOZLESMELI: t('iseAlim.calismaSOZLESMELI'),
    STAJ: t('iseAlim.calismaSTAJ')
  })[deger] || deger || '-'
const calismaSekliSecenekleri = computed(() =>
  CALISMA_SEKILLERI.map((c) => ({ value: c, label: calismaSekliEtiketi(c) }))
)
const deneyimEtiketi = (deger) =>
  ({
    JUNIOR: t('iseAlim.deneyimJUNIOR'),
    ORTA: t('iseAlim.deneyimORTA'),
    UZMAN: t('iseAlim.deneyimUZMAN'),
    YONETICI: t('iseAlim.deneyimYONETICI')
  })[deger] || deger || '-'
const deneyimSecenekleri = computed(() =>
  DENEYIM_SEVIYELERI.map((d) => ({ value: d, label: deneyimEtiketi(d) }))
)
const maasAraligiMetni = (ilan) => {
  if (ilan?.maasAlt == null && ilan?.maasUst == null) return '-'
  return `${ilan.maasAlt != null ? formatPara(ilan.maasAlt) : '…'} – ${ilan.maasUst != null ? formatPara(ilan.maasUst) : '…'}`
}

const basvuruDurumEtiketi = (durum) =>
  ({
    YENI: t('iseAlim.basvuruDurumYENI'),
    ELEME: t('iseAlim.basvuruDurumELEME'),
    MULAKAT: t('iseAlim.basvuruDurumMULAKAT'),
    TEKLIF: t('iseAlim.basvuruDurumTEKLIF'),
    ISE_ALINDI: t('iseAlim.basvuruDurumISE_ALINDI'),
    REDDEDILDI: t('iseAlim.basvuruDurumREDDEDILDI'),
    GERI_CEKILDI: t('iseAlim.basvuruDurumGERI_CEKILDI')
  })[durum] || durum || '-'
const basvuruDurumSeverity = (durum) =>
  ({
    YENI: 'info',
    ELEME: 'secondary',
    MULAKAT: 'info',
    TEKLIF: 'warn',
    ISE_ALINDI: 'success',
    REDDEDILDI: 'danger',
    GERI_CEKILDI: 'secondary'
  })[durum] || 'secondary'
const basvuruDurumFiltreSecenekleri = computed(() => [
  { value: '', label: t('iseAlim.tumDurumlar') },
  ...BASVURU_DURUMLARI.map((d) => ({ value: d, label: basvuruDurumEtiketi(d) }))
])
const kaynakEtiketi = (kaynak) =>
  ({
    WEB: t('iseAlim.kaynakWEB'),
    REFERANS: t('iseAlim.kaynakREFERANS'),
    LINKEDIN: t('iseAlim.kaynakLINKEDIN'),
    AJANS: t('iseAlim.kaynakAJANS'),
    FUAR: t('iseAlim.kaynakFUAR'),
    DIGER: t('iseAlim.kaynakDIGER')
  })[kaynak] || kaynak || '-'
const kaynakSecenekleri = computed(() => KAYNAKLAR.map((k) => ({ value: k, label: kaynakEtiketi(k) })))

const mulakatTuruEtiketi = (tur) =>
  ({
    TELEFON: t('iseAlim.mulakatTurTELEFON'),
    ONLINE: t('iseAlim.mulakatTurONLINE'),
    YUZYUZE: t('iseAlim.mulakatTurYUZYUZE'),
    TEKNIK: t('iseAlim.mulakatTurTEKNIK')
  })[tur] || tur || '-'
const mulakatTuruSecenekleri = computed(() =>
  MULAKAT_TURLERI.map((m) => ({ value: m, label: mulakatTuruEtiketi(m) }))
)
const mulakatDurumEtiketi = (durum) =>
  ({
    PLANLANDI: t('iseAlim.mulakatDurumPLANLANDI'),
    TAMAMLANDI: t('iseAlim.mulakatDurumTAMAMLANDI'),
    IPTAL: t('iseAlim.mulakatDurumIPTAL')
  })[durum] || durum || '-'
const mulakatDurumSeverity = (durum) =>
  ({ PLANLANDI: 'info', TAMAMLANDI: 'success', IPTAL: 'secondary' })[durum] || 'secondary'
const mulakatDurumSecenekleri = computed(() =>
  MULAKAT_DURUMLARI.map((d) => ({ value: d, label: mulakatDurumEtiketi(d) }))
)

const teklifDurumEtiketi = (durum) =>
  ({
    HAZIRLANDI: t('iseAlim.teklifDurumHAZIRLANDI'),
    GONDERILDI: t('iseAlim.teklifDurumGONDERILDI'),
    KABUL_EDILDI: t('iseAlim.teklifDurumKABUL_EDILDI'),
    REDDEDILDI: t('iseAlim.teklifDurumREDDEDILDI'),
    IPTAL: t('iseAlim.teklifDurumIPTAL')
  })[durum] || durum || '-'
const teklifDurumSeverity = (durum) =>
  ({
    HAZIRLANDI: 'info',
    GONDERILDI: 'warn',
    KABUL_EDILDI: 'success',
    REDDEDILDI: 'danger',
    IPTAL: 'secondary'
  })[durum] || 'secondary'
const paraBirimiSecenekleri = computed(() => PARA_BIRIMLERI.map((p) => ({ value: p, label: p })))

const rolEtiketi = (rol) =>
  ({
    USER: t('iseAlim.rolUSER'),
    ADMIN: t('iseAlim.rolADMIN'),
    MUHASEBE: t('iseAlim.rolMUHASEBE'),
    DRIVER: t('iseAlim.rolDRIVER'),
    SOFOR: t('iseAlim.rolSOFOR'),
    DEPOCU: t('iseAlim.rolDEPOCU'),
    DIGER: t('iseAlim.rolDIGER')
  })[rol] || rol || '-'
const rolSecenekleri = computed(() => ROL_SECENEKLERI.map((r) => ({ value: r, label: rolEtiketi(r) })))

/* ------------------------- Ozet ------------------------- */
const ozet = ref(null)
const ozetYukleniyor = ref(false)
const ozetHata = ref('')
const ozetYukle = async () => {
  ozetYukleniyor.value = true
  ozetHata.value = ''
  try {
    const res = await iseAlimAPI.ozet()
    ozet.value = res?.data || {}
  } catch (e) {
    ozetHata.value = hataMetni(e, t('iseAlim.ozetHata'))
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
    const res = await iseAlimAPI.kullanicilar()
    kullanicilar.value = Array.isArray(res?.data) ? res.data : []
    kullanicilarYuklendi = true
  } catch (e) {
    toastBildirim.hata(hataMetni(e, t('iseAlim.kullanicilarHata')))
  }
}

/* ------------------------- Onay dialogu ------------------------- */
const onay = reactive({ gorunur: false, baslik: '', mesaj: '', onayLabel: '', tehlikeli: false, islem: null })
const onayYukleniyor = ref(false)
const onayAc = ({ baslik, mesaj, onayLabel, tehlikeli = false, islem }) => {
  onay.baslik = baslik || t('iseAlim.onayBaslik')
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
    const mesaj = e?.response ? hataMetni(e, t('iseAlim.islemHatasi')) : e?.message || t('iseAlim.islemHatasi')
    toastBildirim.hata(mesaj)
    onay.gorunur = false
  } finally {
    onayYukleniyor.value = false
  }
}

/* ------------------------- Tum ilanlar (Select secenekleri) ------------------------- */
const tumIlanlar = ref([])
let tumIlanlarYuklendi = false
const tumIlanlariYukle = async (zorla = false) => {
  if (tumIlanlarYuklendi && !zorla) return
  try {
    const res = await iseAlimAPI.ilanlar({ sayfa: 0, boyut: 100 })
    const veri = res?.data || {}
    tumIlanlar.value = Array.isArray(veri.content) ? veri.content : []
    tumIlanlarYuklendi = true
  } catch {
    // Select secenekleri bos kalir; liste kendi hatasini gosterir.
  }
}
const ilanSecenekListesi = computed(() => [
  { value: '', label: t('iseAlim.tumIlanlar') },
  ...tumIlanlar.value.map((i) => ({
    value: i.id,
    label: `${i.ilanNo ? `${i.ilanNo} · ` : ''}${i.baslik || ''}`
  }))
])

/* ------------------------- Ilan listesi ------------------------- */
const ilanlar = ref([])
const ilanYukleniyor = ref(false)
const ilanHata = ref('')
const ilanFiltre = reactive({ q: '', durum: '' })
const ilanSayfa = ref(0)
const ilanToplamSayfa = ref(0)
let ilanAramaZamanlayici = null

const ilanlarYukle = async () => {
  ilanYukleniyor.value = true
  ilanHata.value = ''
  try {
    const params = { sayfa: ilanSayfa.value, boyut: 20 }
    if (ilanFiltre.q?.trim()) params.q = ilanFiltre.q.trim()
    if (ilanFiltre.durum) params.durum = ilanFiltre.durum
    const res = await iseAlimAPI.ilanlar(params)
    const veri = res?.data || {}
    ilanlar.value = Array.isArray(veri.content) ? veri.content : []
    ilanToplamSayfa.value = Number(veri.totalPages) || 0
  } catch (e) {
    ilanHata.value = hataMetni(e, t('iseAlim.ilanListHata'))
    ilanlar.value = []
    ilanToplamSayfa.value = 0
  } finally {
    ilanYukleniyor.value = false
  }
}
const ilanFiltreDegisti = () => {
  ilanSayfa.value = 0
  ilanlarYukle()
}
const ilanFiltreTemizle = () => {
  ilanFiltre.q = ''
  ilanFiltre.durum = ''
  ilanSayfa.value = 0
  ilanlarYukle()
}
const ilanSayfaDegistir = (yeni) => {
  if (yeni < 0 || (ilanToplamSayfa.value && yeni >= ilanToplamSayfa.value)) return
  ilanSayfa.value = yeni
  ilanlarYukle()
}
watch(
  () => ilanFiltre.q,
  () => {
    if (ilanAramaZamanlayici) clearTimeout(ilanAramaZamanlayici)
    ilanAramaZamanlayici = setTimeout(() => {
      ilanSayfa.value = 0
      ilanlarYukle()
    }, 350)
  }
)

/* ------------------------- Ilan form ------------------------- */
const ilanFormGorunur = ref(false)
const ilanKaydediliyor = ref(false)
const ilanFormHata = reactive({ baslik: '', genel: '' })
const bosIlanForm = () => ({
  id: null,
  baslik: '',
  departman: '',
  pozisyon: '',
  aciklama: '',
  konum: '',
  calismaSekli: 'TAM_ZAMANLI',
  deneyimSeviyesi: 'ORTA',
  maasAlt: null,
  maasUst: null,
  acilisTarihi: null,
  kapanisTarihi: null
})
const ilanForm = reactive(bosIlanForm())

const ilanYeniAc = () => {
  Object.assign(ilanForm, bosIlanForm())
  ilanFormHata.baslik = ''
  ilanFormHata.genel = ''
  ilanFormGorunur.value = true
}
const ilanDuzenleAc = async (ilan) => {
  if (!ilan?.id) return
  try {
    const res = await iseAlimAPI.ilan(ilan.id)
    const veri = res?.data || {}
    const kaynak = veri.ilan || veri
    Object.assign(ilanForm, bosIlanForm(), {
      id: kaynak.id ?? ilan.id,
      baslik: kaynak.baslik || '',
      departman: kaynak.departman || '',
      pozisyon: kaynak.pozisyon || '',
      aciklama: kaynak.aciklama || '',
      konum: kaynak.konum || '',
      calismaSekli: kaynak.calismaSekli || 'TAM_ZAMANLI',
      deneyimSeviyesi: kaynak.deneyimSeviyesi || 'ORTA',
      maasAlt: kaynak.maasAlt ?? null,
      maasUst: kaynak.maasUst ?? null,
      acilisTarihi: tariheCevir(kaynak.acilisTarihi),
      kapanisTarihi: tariheCevir(kaynak.kapanisTarihi)
    })
    ilanFormHata.baslik = ''
    ilanFormHata.genel = ''
    ilanFormGorunur.value = true
  } catch (e) {
    toastBildirim.hata(hataMetni(e, t('iseAlim.ilanDetayHata')))
  }
}
const ilanKaydet = async () => {
  if (ilanKaydediliyor.value) return
  ilanFormHata.baslik = bosMetin(ilanForm.baslik) ? '' : t('iseAlim.baslikZorunlu')
  ilanFormHata.genel = ''
  if (ilanFormHata.baslik) return
  if (ilanForm.maasAlt != null && ilanForm.maasUst != null && Number(ilanForm.maasAlt) > Number(ilanForm.maasUst)) {
    ilanFormHata.genel = t('iseAlim.maasAralikHatasi')
    return
  }
  const govde = {
    baslik: bosMetin(ilanForm.baslik),
    departman: bosMetin(ilanForm.departman) || null,
    pozisyon: bosMetin(ilanForm.pozisyon) || null,
    aciklama: bosMetin(ilanForm.aciklama) || null,
    konum: bosMetin(ilanForm.konum) || null,
    calismaSekli: ilanForm.calismaSekli || null,
    deneyimSeviyesi: ilanForm.deneyimSeviyesi || null,
    maasAlt: sayiVeyaNull(ilanForm.maasAlt),
    maasUst: sayiVeyaNull(ilanForm.maasUst),
    acilisTarihi: tarihParam(ilanForm.acilisTarihi),
    kapanisTarihi: tarihParam(ilanForm.kapanisTarihi)
  }
  ilanKaydediliyor.value = true
  try {
    const duzenleme = Boolean(ilanForm.id)
    if (duzenleme) await iseAlimAPI.ilanGuncelle(ilanForm.id, govde)
    else await iseAlimAPI.ilanOlustur(govde)
    ilanFormGorunur.value = false
    toastBildirim.basarili(t(duzenleme ? 'iseAlim.ilanGuncellendi' : 'iseAlim.ilanOlusturuldu'))
    await Promise.allSettled([ilanlarYukle(), tumIlanlariYukle(true), ozetYukle()])
  } catch (e) {
    ilanFormHata.genel = hataMetni(e, t('iseAlim.ilanKaydetHata'))
  } finally {
    ilanKaydediliyor.value = false
  }
}
const ilanDurumAksiyon = async (ilan, durum) => {
  try {
    await iseAlimAPI.ilanDurumGuncelle(ilan.id, { durum })
    toastBildirim.basarili(t('iseAlim.ilanDurumGuncellendi'))
    await Promise.allSettled([ilanlarYukle(), tumIlanlariYukle(true), ozetYukle()])
    if (ilanDetay.gorunur && ilanDetay.ilan?.id === ilan.id) ilanDetayYenile()
  } catch (e) {
    toastBildirim.hata(hataMetni(e, t('iseAlim.ilanDurumHata')))
  }
}
const ilanDurumOnayla = (ilan, durum) => {
  onayAc({
    baslik: t('iseAlim.ilanDurumOnayBaslik'),
    mesaj: t('iseAlim.ilanDurumOnayMesaj', { ad: ilan.baslik || ilan.ilanNo || '' }),
    onayLabel: t('common.onayla'),
    tehlikeli: durum === 'IPTAL',
    islem: async () => {
      try {
        await iseAlimAPI.ilanDurumGuncelle(ilan.id, { durum })
      } catch (e) {
        throw new Error(hataMetni(e, t('iseAlim.ilanDurumHata')))
      }
      toastBildirim.basarili(t('iseAlim.ilanDurumGuncellendi'))
      await Promise.allSettled([ilanlarYukle(), tumIlanlariYukle(true), ozetYukle()])
      if (ilanDetay.gorunur && ilanDetay.ilan?.id === ilan.id) ilanDetayYenile()
    }
  })
}
const ilanSilOnayAc = (ilan) => {
  onayAc({
    baslik: t('iseAlim.ilanSil'),
    mesaj: t('iseAlim.ilanSilOnay', { ad: ilan.baslik || ilan.ilanNo || '' }),
    onayLabel: t('common.delete'),
    tehlikeli: true,
    islem: async () => {
      try {
        await iseAlimAPI.ilanSil(ilan.id)
      } catch (e) {
        throw new Error(hataMetni(e, t('iseAlim.ilanSilHata')))
      }
      toastBildirim.basarili(t('iseAlim.ilanSilindi'))
      await Promise.allSettled([ilanlarYukle(), tumIlanlariYukle(true), ozetYukle()])
      if (ilanDetay.gorunur && ilanDetay.ilan?.id === ilan.id) ilanDetay.gorunur = false
    }
  })
}

/* ------------------------- Ilan detay ------------------------- */
const ilanDetay = reactive({ gorunur: false, yukleniyor: false, hata: '', ilan: null, basvurular: [], istatistik: null })
const seciliIlanId = ref(null)
const ilanDetayAc = async (id) => {
  seciliIlanId.value = id
  ilanDetay.gorunur = true
  ilanDetay.yukleniyor = true
  ilanDetay.hata = ''
  ilanDetay.ilan = null
  ilanDetay.basvurular = []
  ilanDetay.istatistik = null
  try {
    const res = await iseAlimAPI.ilan(id)
    const veri = res?.data || {}
    ilanDetay.ilan = veri.ilan || veri
    ilanDetay.basvurular = Array.isArray(veri.basvurular) ? veri.basvurular : []
    ilanDetay.istatistik = veri.istatistik || { basvuru: 0, mulakat: 0, teklif: 0, iseAlinan: 0 }
  } catch (e) {
    ilanDetay.hata = hataMetni(e, t('iseAlim.ilanDetayHata'))
  } finally {
    ilanDetay.yukleniyor = false
  }
}
const ilanDetayYenile = () => {
  if (seciliIlanId.value != null) ilanDetayAc(seciliIlanId.value)
}

/* ------------------------- Basvuru listesi ------------------------- */
const basvurular = ref([])
const basvuruYukleniyor = ref(false)
const basvuruHata = ref('')
const basvuruFiltre = reactive({ q: '', ilanId: '', durum: '' })
const basvuruSayfa = ref(0)
const basvuruToplamSayfa = ref(0)
let basvuruAramaZamanlayici = null

const basvurularYukle = async () => {
  basvuruYukleniyor.value = true
  basvuruHata.value = ''
  try {
    const params = { sayfa: basvuruSayfa.value, boyut: 20 }
    if (basvuruFiltre.q?.trim()) params.q = basvuruFiltre.q.trim()
    if (basvuruFiltre.ilanId !== '' && basvuruFiltre.ilanId != null) params.ilanId = basvuruFiltre.ilanId
    if (basvuruFiltre.durum) params.durum = basvuruFiltre.durum
    const res = await iseAlimAPI.basvurular(params)
    const veri = res?.data || {}
    basvurular.value = Array.isArray(veri.content) ? veri.content : []
    basvuruToplamSayfa.value = Number(veri.totalPages) || 0
  } catch (e) {
    basvuruHata.value = hataMetni(e, t('iseAlim.basvuruListHata'))
    basvurular.value = []
    basvuruToplamSayfa.value = 0
  } finally {
    basvuruYukleniyor.value = false
  }
}
const basvuruFiltreDegisti = () => {
  basvuruSayfa.value = 0
  basvurularYukle()
}
const basvuruFiltreTemizle = () => {
  basvuruFiltre.q = ''
  basvuruFiltre.ilanId = ''
  basvuruFiltre.durum = ''
  basvuruSayfa.value = 0
  basvurularYukle()
}
const basvuruSayfaDegistir = (yeni) => {
  if (yeni < 0 || (basvuruToplamSayfa.value && yeni >= basvuruToplamSayfa.value)) return
  basvuruSayfa.value = yeni
  basvurularYukle()
}
watch(
  () => basvuruFiltre.q,
  () => {
    if (basvuruAramaZamanlayici) clearTimeout(basvuruAramaZamanlayici)
    basvuruAramaZamanlayici = setTimeout(() => {
      basvuruSayfa.value = 0
      basvurularYukle()
    }, 350)
  }
)

/* ------------------------- Basvuru form ------------------------- */
const basvuruFormGorunur = ref(false)
const basvuruKaydediliyor = ref(false)
const basvuruFormHata = reactive({ ilanId: '', adayAd: '', adaySoyad: '', email: '', genel: '' })
const bosBasvuruForm = () => ({
  id: null,
  ilanId: '',
  adayAd: '',
  adaySoyad: '',
  email: '',
  telefon: '',
  tcKimlik: '',
  dogumTarihi: null,
  ozgecmis: '',
  kaynak: 'WEB',
  notlar: '',
  puan: null
})
const basvuruForm = reactive(bosBasvuruForm())

const basvuruYeniAc = async (ilanId = '') => {
  Object.assign(basvuruForm, bosBasvuruForm())
  if (ilanId) basvuruForm.ilanId = ilanId
  basvuruFormHata.ilanId = ''
  basvuruFormHata.adayAd = ''
  basvuruFormHata.adaySoyad = ''
  basvuruFormHata.email = ''
  basvuruFormHata.genel = ''
  await tumIlanlariYukle()
  basvuruFormGorunur.value = true
}
const basvuruDuzenleAc = async (basvuru) => {
  if (!basvuru?.id) return
  try {
    const res = await iseAlimAPI.basvuru(basvuru.id)
    const veri = res?.data || {}
    const kaynak = veri.basvuru || basvuru
    await tumIlanlariYukle()
    Object.assign(basvuruForm, bosBasvuruForm(), {
      id: kaynak.id ?? basvuru.id,
      ilanId: kaynak.ilanId ?? basvuru.ilanId ?? '',
      adayAd: kaynak.adayAd || '',
      adaySoyad: kaynak.adaySoyad || '',
      email: kaynak.email || '',
      telefon: kaynak.telefon || '',
      tcKimlik: kaynak.tcKimlik || '',
      dogumTarihi: tariheCevir(kaynak.dogumTarihi),
      ozgecmis: kaynak.ozgecmis || '',
      kaynak: kaynak.kaynak || 'WEB',
      notlar: kaynak.notlar || '',
      puan: kaynak.puan ?? basvuru.puan ?? null
    })
    basvuruFormHata.ilanId = ''
    basvuruFormHata.adayAd = ''
    basvuruFormHata.adaySoyad = ''
    basvuruFormHata.email = ''
    basvuruFormHata.genel = ''
    basvuruFormGorunur.value = true
  } catch (e) {
    toastBildirim.hata(hataMetni(e, t('iseAlim.basvuruDetayHata')))
  }
}
const basvuruKaydet = async () => {
  if (basvuruKaydediliyor.value) return
  basvuruFormHata.ilanId = basvuruForm.ilanId ? '' : t('iseAlim.ilanZorunlu')
  basvuruFormHata.adayAd = bosMetin(basvuruForm.adayAd) ? '' : t('iseAlim.adZorunlu')
  basvuruFormHata.adaySoyad = bosMetin(basvuruForm.adaySoyad) ? '' : t('iseAlim.soyadZorunlu')
  basvuruFormHata.email = bosMetin(basvuruForm.email) && basvuruForm.email.includes('@') ? '' : t('iseAlim.emailZorunlu')
  basvuruFormHata.genel = ''
  if (basvuruFormHata.ilanId || basvuruFormHata.adayAd || basvuruFormHata.adaySoyad || basvuruFormHata.email) return
  const ortak = {
    adayAd: bosMetin(basvuruForm.adayAd),
    adaySoyad: bosMetin(basvuruForm.adaySoyad),
    email: bosMetin(basvuruForm.email),
    telefon: bosMetin(basvuruForm.telefon) || null,
    tcKimlik: bosMetin(basvuruForm.tcKimlik) || null,
    dogumTarihi: tarihParam(basvuruForm.dogumTarihi),
    ozgecmis: bosMetin(basvuruForm.ozgecmis) || null,
    kaynak: basvuruForm.kaynak || null,
    notlar: bosMetin(basvuruForm.notlar) || null,
    puan: sayiVeyaNull(basvuruForm.puan)
  }
  const govde = basvuruForm.id ? ortak : { ...ortak, ilanId: basvuruForm.ilanId }
  basvuruKaydediliyor.value = true
  try {
    const duzenleme = Boolean(basvuruForm.id)
    let res
    if (duzenleme) res = await iseAlimAPI.basvuruGuncelle(basvuruForm.id, govde)
    else res = await iseAlimAPI.basvuruOlustur(govde)
    basvuruFormGorunur.value = false
    toastBildirim.basarili(t(duzenleme ? 'iseAlim.basvuruGuncellendi' : 'iseAlim.basvuruOlusturuldu'))
    const yeniId = res?.data?.basvuru?.id
    await Promise.allSettled([
      basvurularYukle(),
      ozetYukle(),
      ilanDetay.gorunur && seciliIlanId.value != null ? ilanDetayAc(seciliIlanId.value) : Promise.resolve()
    ])
    if (!duzenleme && yeniId != null) await basvuruDetayAc(yeniId)
  } catch (e) {
    basvuruFormHata.genel = hataMetni(e, t('iseAlim.basvuruKaydetHata'))
  } finally {
    basvuruKaydediliyor.value = false
  }
}

/* ------------------------- Basvuru detay ------------------------- */
const basvuruDetay = reactive({ gorunur: false, yukleniyor: false, hata: '', basvuru: null, mulakatlar: [], teklif: null })
const seciliBasvuruId = ref(null)

const basvuruVerisiniUygula = (veri) => {
  if (!veri?.basvuru) return false
  basvuruDetay.basvuru = veri.basvuru
  basvuruDetay.mulakatlar = Array.isArray(veri.mulakatlar) ? veri.mulakatlar : []
  basvuruDetay.teklif = veri.teklif ?? null
  return true
}
const basvuruYukle = async (id) => {
  basvuruDetay.yukleniyor = true
  basvuruDetay.hata = ''
  try {
    const res = await iseAlimAPI.basvuru(id)
    if (!basvuruVerisiniUygula(res?.data || {})) {
      basvuruDetay.basvuru = res?.data?.basvuru || null
    }
  } catch (e) {
    basvuruDetay.hata = hataMetni(e, t('iseAlim.basvuruDetayHata'))
  } finally {
    basvuruDetay.yukleniyor = false
  }
}
const basvuruDetayAc = async (id) => {
  seciliBasvuruId.value = id
  basvuruDetay.gorunur = true
  basvuruDetay.yukleniyor = true
  basvuruDetay.hata = ''
  basvuruDetay.basvuru = null
  basvuruDetay.mulakatlar = []
  basvuruDetay.teklif = null
  if (!kullanicilarYuklendi) kullanicilariYukle()
  await basvuruYukle(id)
}
const basvuruDetayYenile = () => {
  if (seciliBasvuruId.value != null) basvuruDetayAc(seciliBasvuruId.value)
}
const basvuruYenile = async () => {
  if (seciliBasvuruId.value == null) return
  await Promise.allSettled([
    basvuruYukle(seciliBasvuruId.value),
    basvurularYukle(),
    ozetYukle(),
    ilanDetay.gorunur && seciliIlanId.value != null ? ilanDetayAc(seciliIlanId.value) : Promise.resolve()
  ])
}

const basvuruDurumGuncelle = async (durum) => {
  if (seciliBasvuruId.value == null) return
  try {
    const res = await iseAlimAPI.basvuruDurumGuncelle(seciliBasvuruId.value, { durum })
    if (!basvuruVerisiniUygula(res?.data)) await basvuruYukle(seciliBasvuruId.value)
    toastBildirim.basarili(t('iseAlim.basvuruDurumGuncellendi'))
    await Promise.allSettled([basvurularYukle(), ozetYukle()])
  } catch (e) {
    toastBildirim.hata(hataMetni(e, t('iseAlim.basvuruDurumHata')))
  }
}
const basvuruDurumOnayli = (durum, baslikKey, mesajKey) => {
  onayAc({
    baslik: t(baslikKey),
    mesaj: t(mesajKey),
    onayLabel: t('common.onayla'),
    tehlikeli: durum === 'REDDEDILDI' || durum === 'GERI_CEKILDI',
    islem: async () => {
      try {
        const res = await iseAlimAPI.basvuruDurumGuncelle(seciliBasvuruId.value, { durum })
        if (!basvuruVerisiniUygula(res?.data)) await basvuruYukle(seciliBasvuruId.value)
      } catch (e) {
        throw new Error(hataMetni(e, t('iseAlim.basvuruDurumHata')))
      }
      toastBildirim.basarili(t('iseAlim.basvuruDurumGuncellendi'))
      await Promise.allSettled([basvurularYukle(), ozetYukle()])
    }
  })
}

const basvuruGecisleri = (durum) => {
  const gecisler = []
  if (durum === 'YENI') {
    gecisler.push({ durum: 'ELEME', labelKey: 'iseAlim.ele', icon: 'pi pi-user-minus', islem: () => basvuruDurumGuncelle('ELEME') })
  }
  if (durum === 'YENI' || durum === 'ELEME') {
    gecisler.push({ durum: 'MULAKAT', labelKey: 'iseAlim.mulakataAl', icon: 'pi pi-comments', islem: () => basvuruDurumGuncelle('MULAKAT') })
  }
  if (durum === 'MULAKAT') {
    gecisler.push({ durum: 'TEKLIF', labelKey: 'iseAlim.teklifeGec', icon: 'pi pi-file-edit', islem: () => basvuruDurumGuncelle('TEKLIF') })
  }
  if (durum === 'TEKLIF') {
    gecisler.push({ durum: 'ISE_ALINDI', labelKey: 'iseAlim.iseAl', icon: 'pi pi-check-circle', islem: iseAlAc })
  }
  if (durum === 'YENI' || durum === 'ELEME' || durum === 'MULAKAT' || durum === 'TEKLIF') {
    gecisler.push({
      durum: 'REDDEDILDI',
      labelKey: 'iseAlim.reddet',
      icon: 'pi pi-times-circle',
      tehlikeli: true,
      islem: () => basvuruDurumOnayli('REDDEDILDI', 'iseAlim.reddet', 'iseAlim.reddetOnay')
    })
  }
  if (durum === 'YENI') {
    gecisler.push({
      durum: 'GERI_CEKILDI',
      labelKey: 'iseAlim.geriCekildi',
      icon: 'pi pi-undo',
      tehlikeli: true,
      islem: () => basvuruDurumOnayli('GERI_CEKILDI', 'iseAlim.geriCekildi', 'iseAlim.geriCekildiOnay')
    })
  }
  return gecisler
}

/* ------------------------- Mulakatlar ------------------------- */
const mulakatFormGorunur = ref(false)
const mulakatKaydediliyor = ref(false)
const mulakatFormHata = ref('')
const bosMulakatForm = () => ({
  id: null,
  tur: 'YUZYUZE',
  planlananTarih: null,
  sureDk: 45,
  konum: '',
  mulakatciKullaniciId: null,
  notlar: '',
  durum: 'PLANLANDI',
  degerlendirme: '',
  puan: null
})
const mulakatForm = reactive(bosMulakatForm())

const mulakatYeniAc = async () => {
  Object.assign(mulakatForm, bosMulakatForm())
  mulakatFormHata.value = ''
  await kullanicilariYukle()
  mulakatFormGorunur.value = true
}
const mulakatDuzenleAc = async (mulakat) => {
  Object.assign(mulakatForm, bosMulakatForm(), {
    id: mulakat.id,
    tur: mulakat.tur || 'YUZYUZE',
    planlananTarih: tariheCevir(mulakat.planlananTarih),
    sureDk: mulakat.sureDk ?? 45,
    konum: mulakat.konum || '',
    mulakatciKullaniciId: mulakat.mulakatciKullaniciId ?? null,
    notlar: mulakat.notlar || '',
    durum: mulakat.durum || 'PLANLANDI',
    degerlendirme: mulakat.degerlendirme || '',
    puan: mulakat.puan ?? null
  })
  mulakatFormHata.value = ''
  await kullanicilariYukle()
  mulakatFormGorunur.value = true
}
const mulakatKaydet = async () => {
  if (mulakatKaydediliyor.value) return
  mulakatFormHata.value = ''
  if (!mulakatForm.tur) mulakatFormHata.value = t('iseAlim.mulakatTuruZorunlu')
  else if (!mulakatForm.planlananTarih) mulakatFormHata.value = t('iseAlim.planlananTarihZorunlu')
  if (mulakatFormHata.value) return
  const govde = {
    tur: mulakatForm.tur || null,
    planlananTarih: tarihSaatParam(mulakatForm.planlananTarih),
    sureDk: sayiVeyaNull(mulakatForm.sureDk),
    konum: bosMetin(mulakatForm.konum) || null,
    mulakatciKullaniciId: mulakatForm.mulakatciKullaniciId ?? null,
    notlar: bosMetin(mulakatForm.notlar) || null
  }
  if (mulakatForm.id) {
    govde.durum = mulakatForm.durum || null
    govde.degerlendirme = bosMetin(mulakatForm.degerlendirme) || null
    govde.puan = sayiVeyaNull(mulakatForm.puan)
  }
  mulakatKaydediliyor.value = true
  try {
    const duzenleme = Boolean(mulakatForm.id)
    let res
    if (duzenleme) res = await iseAlimAPI.mulakatGuncelle(mulakatForm.id, govde)
    else res = await iseAlimAPI.mulakatOlustur(seciliBasvuruId.value, govde)
    if (!basvuruVerisiniUygula(res?.data)) await basvuruYukle(seciliBasvuruId.value)
    mulakatFormGorunur.value = false
    toastBildirim.basarili(t('iseAlim.mulakatKaydedildi'))
    await Promise.allSettled([basvurularYukle(), ozetYukle()])
  } catch (e) {
    mulakatFormHata.value = hataMetni(e, t('iseAlim.mulakatKaydetHata'))
  } finally {
    mulakatKaydediliyor.value = false
  }
}
const mulakatDurumAksiyon = async (mulakat, durum) => {
  try {
    const res = await iseAlimAPI.mulakatGuncelle(mulakat.id, { durum })
    if (!basvuruVerisiniUygula(res?.data)) await basvuruYukle(seciliBasvuruId.value)
    toastBildirim.basarili(t('iseAlim.mulakatGuncellendi'))
  } catch (e) {
    toastBildirim.hata(hataMetni(e, t('iseAlim.mulakatGuncelleHata')))
  }
}
const mulakatSilOnayAc = (mulakat) => {
  onayAc({
    baslik: t('iseAlim.mulakatSil'),
    mesaj: t('iseAlim.mulakatSilOnay'),
    onayLabel: t('common.delete'),
    tehlikeli: true,
    islem: async () => {
      try {
        const res = await iseAlimAPI.mulakatSil(mulakat.id)
        if (!basvuruVerisiniUygula(res?.data)) await basvuruYukle(seciliBasvuruId.value)
      } catch (e) {
        throw new Error(hataMetni(e, t('iseAlim.mulakatSilHata')))
      }
      toastBildirim.basarili(t('iseAlim.mulakatSilindi'))
    }
  })
}

/* ------------------------- Teklif ------------------------- */
const teklifFormGorunur = ref(false)
const teklifKaydediliyor = ref(false)
const teklifFormHata = ref('')
const bosTeklifForm = () => ({
  id: null,
  pozisyon: '',
  maas: null,
  paraBirimi: 'TRY',
  baslangicTarihi: null,
  sonGecerlilik: null,
  notlar: ''
})
const teklifForm = reactive(bosTeklifForm())

const teklifYeniAc = () => {
  Object.assign(teklifForm, bosTeklifForm())
  teklifFormHata.value = ''
  teklifFormGorunur.value = true
}
const teklifDuzenleAc = () => {
  const teklif = basvuruDetay.teklif
  if (!teklif) return
  Object.assign(teklifForm, bosTeklifForm(), {
    id: teklif.id,
    pozisyon: teklif.pozisyon || '',
    maas: teklif.maas ?? null,
    paraBirimi: teklif.paraBirimi || 'TRY',
    baslangicTarihi: tariheCevir(teklif.baslangicTarihi),
    sonGecerlilik: tariheCevir(teklif.sonGecerlilik),
    notlar: teklif.notlar || ''
  })
  teklifFormHata.value = ''
  teklifFormGorunur.value = true
}
const teklifKaydet = async () => {
  if (teklifKaydediliyor.value) return
  teklifFormHata.value = ''
  const govde = {
    pozisyon: bosMetin(teklifForm.pozisyon) || null,
    maas: sayiVeyaNull(teklifForm.maas),
    paraBirimi: teklifForm.paraBirimi || 'TRY',
    baslangicTarihi: tarihParam(teklifForm.baslangicTarihi),
    sonGecerlilik: tarihParam(teklifForm.sonGecerlilik),
    notlar: bosMetin(teklifForm.notlar) || null
  }
  teklifKaydediliyor.value = true
  try {
    const duzenleme = Boolean(teklifForm.id)
    let res
    if (duzenleme) res = await iseAlimAPI.teklifGuncelle(teklifForm.id, govde)
    else res = await iseAlimAPI.teklifOlustur(seciliBasvuruId.value, govde)
    if (!basvuruVerisiniUygula(res?.data)) await basvuruYukle(seciliBasvuruId.value)
    teklifFormGorunur.value = false
    toastBildirim.basarili(t(duzenleme ? 'iseAlim.teklifGuncellendi' : 'iseAlim.teklifOlusturuldu'))
    await Promise.allSettled([basvurularYukle(), ozetYukle()])
  } catch (e) {
    teklifFormHata.value = hataMetni(e, t('iseAlim.teklifKaydetHata'))
  } finally {
    teklifKaydediliyor.value = false
  }
}
const teklifGecisleri = (durum) => {
  if (durum === 'HAZIRLANDI') {
    return [
      { durum: 'GONDERILDI', labelKey: 'iseAlim.teklifGonder', icon: 'pi pi-send' },
      { durum: 'IPTAL', labelKey: 'iseAlim.iptalEt', icon: 'pi pi-ban', tehlikeli: true }
    ]
  }
  if (durum === 'GONDERILDI') {
    return [
      { durum: 'KABUL_EDILDI', labelKey: 'iseAlim.teklifKabul', icon: 'pi pi-check-circle' },
      { durum: 'REDDEDILDI', labelKey: 'iseAlim.teklifRed', icon: 'pi pi-times-circle', tehlikeli: true },
      { durum: 'IPTAL', labelKey: 'iseAlim.iptalEt', icon: 'pi pi-ban', tehlikeli: true }
    ]
  }
  return []
}
const teklifDurumAksiyon = async (durum, tehlikeli) => {
  const teklif = basvuruDetay.teklif
  if (!teklif?.id) return
  const uygula = async () => {
    try {
      const res = await iseAlimAPI.teklifDurumGuncelle(teklif.id, { durum })
      if (!basvuruVerisiniUygula(res?.data)) await basvuruYukle(seciliBasvuruId.value)
    } catch (e) {
      throw new Error(hataMetni(e, t('iseAlim.teklifDurumHata')))
    }
    toastBildirim.basarili(t('iseAlim.teklifDurumGuncellendi'))
  }
  if (tehlikeli) {
    onayAc({
      baslik: t('iseAlim.teklifDurumOnayBaslik'),
      mesaj: t('iseAlim.teklifDurumOnayMesaj', { durum: teklifDurumEtiketi(durum) }),
      onayLabel: t('common.onayla'),
      tehlikeli: true,
      islem: uygula
    })
  } else {
    try {
      await uygula()
    } catch (e) {
      toastBildirim.hata(e?.message || t('iseAlim.teklifDurumHata'))
    }
  }
}

/* ------------------------- Ise al ------------------------- */
const iseAlFormGorunur = ref(false)
const iseAlKaydediliyor = ref(false)
const iseAlFormHata = ref('')
const bosIseAlForm = () => ({
  iseGirisTarihi: null,
  rol: 'USER',
  maas: null,
  departman: '',
  pozisyon: '',
  telefon: '',
  email: '',
  adres: '',
  kullaniciId: null
})
const iseAlForm = reactive(bosIseAlForm())
const iseAlAc = async () => {
  const b = basvuruDetay.basvuru || {}
  Object.assign(iseAlForm, bosIseAlForm(), {
    departman: b.departman || '',
    pozisyon: b.pozisyon || '',
    telefon: b.telefon || '',
    email: b.email || ''
  })
  iseAlFormHata.value = ''
  await kullanicilariYukle()
  iseAlFormGorunur.value = true
}
const iseAlKaydet = async () => {
  if (iseAlKaydediliyor.value) return
  iseAlFormHata.value = ''
  const govde = {
    iseGirisTarihi: tarihParam(iseAlForm.iseGirisTarihi),
    rol: iseAlForm.rol || 'USER',
    maas: sayiVeyaNull(iseAlForm.maas),
    departman: bosMetin(iseAlForm.departman) || null,
    pozisyon: bosMetin(iseAlForm.pozisyon) || null,
    telefon: bosMetin(iseAlForm.telefon) || null,
    email: bosMetin(iseAlForm.email) || null,
    adres: bosMetin(iseAlForm.adres) || null,
    kullaniciId: iseAlForm.kullaniciId ?? null
  }
  iseAlKaydediliyor.value = true
  try {
    const res = await iseAlimAPI.iseAl(seciliBasvuruId.value, govde)
    const veri = res?.data || {}
    iseAlFormGorunur.value = false
    toastBildirim.basarili(t('iseAlim.iseAlindi', { ad: veri.personelAd || '' }))
    await basvuruYenile()
  } catch (e) {
    const mesaj = hataMetni(e, t('iseAlim.iseAlHata'))
    iseAlFormHata.value = mesaj
    toastBildirim.hata(mesaj)
  } finally {
    iseAlKaydediliyor.value = false
  }
}

/* ------------------------- Yasam dongusu ------------------------- */
onMounted(() => {
  ozetYukle()
  ilanlarYukle()
})
onUnmounted(() => {
  if (ilanAramaZamanlayici) clearTimeout(ilanAramaZamanlayici)
  if (basvuruAramaZamanlayici) clearTimeout(basvuruAramaZamanlayici)
})
</script>

<style scoped>
.ia-sayfa {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
  min-width: 0;
}
.ia-sekmeler {
  display: flex;
  gap: var(--space-1);
  border-bottom: 1px solid var(--border);
  overflow-x: auto;
}
.ia-sekme {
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
.ia-sekme:hover {
  color: var(--text-primary);
}
.ia-sekme--aktif {
  color: var(--accent-text);
  border-bottom-color: var(--accent);
  font-weight: var(--weight-semibold);
}
.ia-sekme:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.ia-panel {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  min-width: 0;
}
.ia-kpi-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: var(--space-3);
}
.ia-filtreler {
  display: grid;
  grid-template-columns: minmax(200px, 1fr) minmax(160px, 220px) auto;
  gap: var(--space-3);
  align-items: end;
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
}
.ia-filtreler--iki {
  grid-template-columns: minmax(200px, 1fr) minmax(160px, 220px) auto;
}
.ia-filtreler--uc {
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
.ia-hata {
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
.ia-hata span {
  flex: 1 1 200px;
  min-width: 0;
  overflow-wrap: anywhere;
}
.ia-iskelet {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.ia-liste {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.ia-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
  min-width: 0;
}
.ia-kart-ust {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.ia-kart-baslik {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
}
.ia-no {
  font-size: var(--font-xs);
  font-weight: var(--weight-bold);
  color: var(--accent-text);
  font-variant-numeric: tabular-nums;
}
.ia-ad {
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.ia-etiketler {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  flex-wrap: wrap;
}
.ia-kart-meta {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-wrap: wrap;
  font-size: var(--font-xs);
  color: var(--text-secondary);
}
.ia-meta {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  min-width: 0;
  overflow-wrap: anywhere;
}
.ia-meta i {
  color: var(--text-muted);
}
.ia-kart-aksiyonlar {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
  padding-top: var(--space-2);
  border-top: 1px solid var(--border);
}
.ia-sayfalama {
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
.ia-tablo-alan {
  overflow-x: auto;
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
}
.ia-tablo {
  width: 100%;
  border-collapse: collapse;
  font-size: var(--font-sm);
}
.ia-tablo th,
.ia-tablo td {
  padding: var(--space-2) var(--space-3);
  border-bottom: 1px solid var(--border);
  text-align: left;
  vertical-align: middle;
}
.ia-tablo tbody tr:last-child > td {
  border-bottom: 0;
}
.ia-tablo thead th {
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  color: var(--text-muted);
  white-space: nowrap;
}
.ia-durum {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-4);
  color: var(--text-secondary);
  font-size: var(--font-sm);
}
.ia-detay-ust {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.ia-durum-aksiyonlar {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
}
.ia-bolum-ust {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
  margin-top: var(--space-3);
}
.ia-bolum-baslik {
  margin: var(--space-3) 0 0;
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.ia-bolum-ust .ia-bolum-baslik {
  margin-top: 0;
}
.ia-detay-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-3);
  margin: 0;
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
}
.ia-detay-alan {
  min-width: 0;
}
.ia-detay-alan--genis {
  grid-column: 1 / -1;
}
.ia-detay-alan dt {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.ia-detay-alan dd {
  margin: var(--space-1) 0 0;
  font-size: var(--font-sm);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.ia-detay-icerik {
  margin: var(--space-1) 0 0;
  white-space: pre-wrap;
  line-height: 1.5;
  font-size: var(--font-sm);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.ia-mini-istatistik {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-4);
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
  font-size: var(--font-sm);
  color: var(--text-secondary);
}
.ia-mini-istatistik strong {
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
}
.ia-alt-liste {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.ia-alt-kart,
.ia-teklif-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
  min-width: 0;
}
.ia-not {
  padding: var(--space-3) var(--space-4);
  border: 1px dashed var(--border);
  border-radius: var(--radius-md);
  font-size: var(--font-sm);
  color: var(--text-muted);
}
.ia-not-metin {
  margin: 0;
  font-size: var(--font-sm);
  line-height: 1.5;
  color: var(--text-secondary);
  overflow-wrap: anywhere;
  white-space: pre-wrap;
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
  .ia-kpi-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}
@media (max-width: 900px) {
  .ia-filtreler,
  .ia-filtreler--iki,
  .ia-filtreler--uc {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
@media (max-width: 640px) {
  .ia-kpi-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .ia-filtreler,
  .ia-filtreler--iki,
  .ia-filtreler--uc {
    grid-template-columns: 1fr;
  }
  .ia-filtreler .filtre-alan--temizle {
    justify-self: start;
  }
  .form-iki-kolon,
  .ia-detay-grid {
    grid-template-columns: 1fr;
  }
  .ia-kart-aksiyonlar :deep(.p-button),
  .ia-durum-aksiyonlar :deep(.p-button) {
    min-height: var(--dokunma-hedef);
  }
}
@media (prefers-reduced-motion: reduce) {
  .ia-sekme {
    transition: none;
  }
}
</style>
