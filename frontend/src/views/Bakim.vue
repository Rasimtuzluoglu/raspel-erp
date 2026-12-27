<template>
  <div class="bk-sayfa">
    <PageHeader
      :title="t('bakim.title')"
      :description="t('bakim.subtitle')"
      icon="pi pi-refresh"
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
      class="bk-sekmeler"
      role="tablist"
      :aria-label="t('bakim.title')"
    >
      <button
        v-for="sekme in sekmeler"
        :id="`bakim-tab-${sekme.id}`"
        :key="sekme.id"
        type="button"
        role="tab"
        class="bk-sekme"
        :class="{ 'bk-sekme--aktif': aktifSekme === sekme.id }"
        :aria-selected="aktifSekme === sekme.id ? 'true' : 'false'"
        :aria-controls="`bakim-panel-${sekme.id}`"
        :tabindex="aktifSekme === sekme.id ? 0 : -1"
        :data-test="`bakim-tab-${sekme.id}`"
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

    <!-- Ozet / KPI seridi -->
    <div
      v-if="ozetHata"
      class="bk-hata"
      role="alert"
      data-test="bakim-ozet-hata"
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
      class="bk-kpi-grid"
      aria-hidden="true"
      data-test="bakim-kpi-iskelet"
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
      class="bk-kpi-grid"
      data-test="bakim-kpi"
    >
      <KpiKart
        :baslik="t('bakim.kpiEkipman')"
        :deger="ozet?.ekipmanSayisi ?? 0"
        icon="pi pi-server"
        ton="vurgu"
        :para-birimi="false"
        data-test="kpi-ekipman"
      >
        <template #alt>
          {{ t('bakim.kpiAktifEkipman', { sayi: ozet?.aktifEkipman ?? 0 }) }}
        </template>
      </KpiKart>
      <KpiKart
        :baslik="t('bakim.kpiAcikEmir')"
        :deger="ozet?.acikEmir ?? 0"
        icon="pi pi-clipboard"
        ton="bilgi"
        :para-birimi="false"
        data-test="kpi-acik-emir"
      />
      <KpiKart
        :baslik="t('bakim.kpiGecikmisEmir')"
        :deger="ozet?.gecikmisEmir ?? 0"
        icon="pi pi-clock"
        ton="tehlike"
        :para-birimi="false"
        data-test="kpi-gecikmis-emir"
      />
      <KpiKart
        :baslik="t('bakim.kpiArizaliEkipman')"
        :deger="ozet?.arizaliEkipman ?? 0"
        icon="pi pi-exclamation-triangle"
        ton="uyari"
        :para-birimi="false"
        data-test="kpi-arizali"
      />
      <KpiKart
        :baslik="t('bakim.kpiBuHafta')"
        :deger="ozet?.buHaftaBakim ?? 0"
        icon="pi pi-calendar"
        ton="basari"
        :para-birimi="false"
        data-test="kpi-hafta"
      />
      <KpiKart
        :baslik="t('bakim.kpiToplamMaliyet')"
        :deger="ozet?.toplamMaliyet ?? 0"
        icon="pi pi-money-bill"
        ton="notr"
        data-test="kpi-maliyet"
      />
    </div>

    <!-- ================= EKIPMANLAR ================= -->
    <section
      v-if="aktifSekme === 'ekipmanlar'"
      id="bakim-panel-ekipmanlar"
      class="bk-panel"
      role="tabpanel"
      aria-labelledby="bakim-tab-ekipmanlar"
    >
      <div class="bk-filtreler">
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="bakim-ekipman-arama"
          >{{ t('bakim.filtreAra') }}</label>
          <span class="filtre-girdi">
            <i
              class="pi pi-search"
              aria-hidden="true"
            />
            <InputText
              id="bakim-ekipman-arama"
              v-model="ekipmanFiltre.q"
              class="w-full"
              :placeholder="t('bakim.ekipmanAraPlaceholder')"
              data-test="ekipman-filtre-arama"
            />
          </span>
        </div>
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="bakim-ekipman-durum"
          >{{ t('bakim.durum') }}</label>
          <Select
            v-model="ekipmanFiltre.durum"
            input-id="bakim-ekipman-durum"
            :aria-label="t('bakim.durum')"
            :options="ekipmanDurumFiltreSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            data-test="ekipman-filtre-durum"
            @change="ekipmanFiltreDegisti"
          />
        </div>
        <div class="filtre-alan filtre-alan--temizle">
          <Button
            :label="t('bakim.filtreTemizle')"
            icon="pi pi-filter-slash"
            text
            size="small"
            data-test="ekipman-filtre-temizle"
            @click="ekipmanFiltreTemizle"
          />
        </div>
      </div>

      <div
        v-if="ekipmanHata"
        class="bk-hata"
        role="alert"
        data-test="ekipman-list-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ ekipmanHata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="ekipmanlarYukle"
        />
      </div>
      <div
        v-else-if="ekipmanYukleniyor && !ekipmanlar.length"
        class="bk-iskelet"
        aria-hidden="true"
      >
        <SkeletonLoader
          v-for="i in 3"
          :key="i"
          :count="1"
          height="110px"
        />
      </div>
      <EmptyState
        v-else-if="!ekipmanlar.length"
        yuzey
        icon="pi pi-server"
        :message="t('bakim.ekipmanListeBos')"
        :sub-message="t('bakim.ekipmanListeBosAlt')"
        data-test="ekipman-liste-bos"
      />
      <template v-else>
        <ul
          class="bk-liste"
          data-test="ekipman-listesi"
        >
          <li
            v-for="ekipman in ekipmanlar"
            :key="ekipman.id"
            class="bk-kart"
            :data-test="`ekipman-satir-${ekipman.id}`"
          >
            <div class="bk-kart-ust">
              <div class="bk-kart-baslik">
                <span class="bk-no">{{ ekipman.ekipmanKodu || '-' }}</span>
                <strong class="bk-ad">{{ ekipman.ad || '-' }}</strong>
              </div>
              <div class="bk-etiketler">
                <Tag
                  :value="ekipmanDurumEtiketi(ekipman.durum)"
                  :severity="ekipmanDurumSeverity(ekipman.durum)"
                />
                <Tag
                  v-if="ekipman.bakimGecikti"
                  :value="t('bakim.gecikmis')"
                  severity="danger"
                />
              </div>
            </div>
            <div class="bk-kart-meta">
              <span
                v-if="ekipman.kategori"
                class="bk-meta"
              >
                <i
                  class="pi pi-tag"
                  aria-hidden="true"
                />
                {{ ekipman.kategori }}
              </span>
              <span
                v-if="ekipman.marka || ekipman.model"
                class="bk-meta"
              >
                <i
                  class="pi pi-cog"
                  aria-hidden="true"
                />
                {{ [ekipman.marka, ekipman.model].filter(Boolean).join(' ') }}
              </span>
              <span
                v-if="ekipman.lokasyon"
                class="bk-meta"
              >
                <i
                  class="pi pi-map-marker"
                  aria-hidden="true"
                />
                {{ ekipman.lokasyon }}
              </span>
              <span
                v-if="ekipman.periyodikGun != null"
                class="bk-meta"
              >
                <i
                  class="pi pi-history"
                  aria-hidden="true"
                />
                {{ t('bakim.periyodikGunDeger', { sayi: ekipman.periyodikGun }) }}
              </span>
              <span
                v-if="ekipman.sonBakimTarihi"
                class="bk-meta"
              >
                <i
                  class="pi pi-check-circle"
                  aria-hidden="true"
                />
                {{ t('bakim.sonBakim') }}: {{ formatTarih(ekipman.sonBakimTarihi) }}
              </span>
              <span
                v-if="ekipman.sonrakiBakimTarihi"
                class="bk-meta"
                :class="{ 'bk-meta--gecikmis': ekipman.bakimGecikti }"
              >
                <i
                  class="pi pi-calendar"
                  aria-hidden="true"
                />
                {{ t('bakim.sonrakiBakim') }}: {{ formatTarih(ekipman.sonrakiBakimTarihi) }}
              </span>
              <span
                v-if="ekipman.sorumluKullaniciId"
                class="bk-meta"
              >
                <i
                  class="pi pi-user"
                  aria-hidden="true"
                />
                {{ kullaniciAdi(ekipman.sorumluKullaniciId) }}
              </span>
            </div>
            <div class="bk-kart-aksiyonlar">
              <Button
                :label="t('bakim.detay')"
                icon="pi pi-eye"
                size="small"
                outlined
                :data-test="`ekipman-detay-${ekipman.id}`"
                @click="ekipmanDetayAc(ekipman.id)"
              />
              <Button
                v-if="yazabilir"
                :label="t('common.edit')"
                icon="pi pi-pencil"
                size="small"
                outlined
                :data-test="`ekipman-duzenle-${ekipman.id}`"
                @click="ekipmanDuzenleAc(ekipman)"
              />
              <Button
                v-if="yazabilir && ekipman.durum !== 'HURDA'"
                :label="t('bakim.hurdayaAyir')"
                icon="pi pi-trash"
                size="small"
                text
                severity="danger"
                :data-test="`ekipman-sil-${ekipman.id}`"
                @click="ekipmanSilOnayAc(ekipman)"
              />
            </div>
          </li>
        </ul>
        <div
          v-if="ekipmanToplamSayfa > 1"
          class="bk-sayfalama"
          data-test="ekipman-sayfalama"
        >
          <Button
            icon="pi pi-chevron-left"
            :aria-label="t('bakim.sayfaOnceki')"
            outlined
            size="small"
            :disabled="ekipmanSayfa <= 0"
            data-test="ekipman-sayfa-onceki"
            @click="ekipmanSayfaDegistir(ekipmanSayfa - 1)"
          />
          <span class="sayfa-bilgi">
            {{ t('bakim.sayfaBilgi', { sayfa: ekipmanSayfa + 1, toplam: ekipmanToplamSayfa }) }}
          </span>
          <Button
            icon="pi pi-chevron-right"
            :aria-label="t('bakim.sayfaSonraki')"
            outlined
            size="small"
            :disabled="ekipmanSayfa + 1 >= ekipmanToplamSayfa"
            data-test="ekipman-sayfa-sonraki"
            @click="ekipmanSayfaDegistir(ekipmanSayfa + 1)"
          />
        </div>
      </template>
    </section>

    <!-- ================= EMIRLER ================= -->
    <section
      v-else-if="aktifSekme === 'emirler'"
      id="bakim-panel-emirler"
      class="bk-panel"
      role="tabpanel"
      aria-labelledby="bakim-tab-emirler"
    >
      <div class="bk-filtreler bk-filtreler--uc">
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="bakim-emir-arama"
          >{{ t('bakim.filtreAra') }}</label>
          <span class="filtre-girdi">
            <i
              class="pi pi-search"
              aria-hidden="true"
            />
            <InputText
              id="bakim-emir-arama"
              v-model="emirFiltre.q"
              class="w-full"
              :placeholder="t('bakim.emirAraPlaceholder')"
              data-test="emir-filtre-arama"
            />
          </span>
        </div>
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="bakim-emir-durum"
          >{{ t('bakim.durum') }}</label>
          <Select
            v-model="emirFiltre.durum"
            input-id="bakim-emir-durum"
            :aria-label="t('bakim.durum')"
            :options="emirDurumFiltreSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            data-test="emir-filtre-durum"
            @change="emirFiltreDegisti"
          />
        </div>
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="bakim-emir-tur"
          >{{ t('bakim.tur') }}</label>
          <Select
            v-model="emirFiltre.tur"
            input-id="bakim-emir-tur"
            :aria-label="t('bakim.tur')"
            :options="emirTurFiltreSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            data-test="emir-filtre-tur"
            @change="emirFiltreDegisti"
          />
        </div>
        <div class="filtre-alan filtre-alan--temizle">
          <Button
            :label="t('bakim.filtreTemizle')"
            icon="pi pi-filter-slash"
            text
            size="small"
            data-test="emir-filtre-temizle"
            @click="emirFiltreTemizle"
          />
        </div>
      </div>

      <div
        v-if="emirHata"
        class="bk-hata"
        role="alert"
        data-test="emir-list-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ emirHata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="emirlerYukle"
        />
      </div>
      <div
        v-else-if="emirYukleniyor && !emirler.length"
        class="bk-iskelet"
        aria-hidden="true"
      >
        <SkeletonLoader
          v-for="i in 3"
          :key="i"
          :count="1"
          height="104px"
        />
      </div>
      <EmptyState
        v-else-if="!emirler.length"
        yuzey
        icon="pi pi-clipboard"
        :message="t('bakim.emirListeBos')"
        :sub-message="t('bakim.emirListeBosAlt')"
        data-test="emir-liste-bos"
      />
      <template v-else>
        <ul
          class="bk-liste"
          data-test="emir-listesi"
        >
          <li
            v-for="emir in emirler"
            :key="emir.id"
            class="bk-kart"
            :data-test="`emir-satir-${emir.id}`"
          >
            <div class="bk-kart-ust">
              <div class="bk-kart-baslik">
                <span class="bk-no">{{ emir.emirNo || '-' }}</span>
                <strong class="bk-ad">{{ emir.baslik || '-' }}</strong>
              </div>
              <div class="bk-etiketler">
                <Tag
                  :value="emirDurumEtiketi(emir.durum)"
                  :severity="emirDurumSeverity(emir.durum)"
                />
                <Tag
                  :value="emirTurEtiketi(emir.tur)"
                  severity="secondary"
                />
                <Tag
                  :value="oncelikEtiketi(emir.oncelik)"
                  :severity="oncelikSeverity(emir.oncelik)"
                />
              </div>
            </div>
            <div class="bk-kart-meta">
              <span class="bk-meta">
                <i
                  class="pi pi-server"
                  aria-hidden="true"
                />
                {{ emir.ekipmanAd || '-' }}
              </span>
              <span
                v-if="emir.atananAd"
                class="bk-meta"
              >
                <i
                  class="pi pi-user"
                  aria-hidden="true"
                />
                {{ emir.atananAd }}
              </span>
              <span
                v-if="emir.planlananTarih"
                class="bk-meta"
              >
                <i
                  class="pi pi-calendar"
                  aria-hidden="true"
                />
                {{ formatTarih(emir.planlananTarih) }}
              </span>
              <span
                v-if="emir.maliyet != null"
                class="bk-meta"
              >
                <i
                  class="pi pi-money-bill"
                  aria-hidden="true"
                />
                {{ formatPara(emir.maliyet, 'TRY') }}
              </span>
            </div>
            <div class="bk-kart-aksiyonlar">
              <Button
                :label="t('bakim.detay')"
                icon="pi pi-eye"
                size="small"
                outlined
                :data-test="`emir-detay-${emir.id}`"
                @click="emirDetayAc(emir.id)"
              />
            </div>
          </li>
        </ul>
        <div
          v-if="emirToplamSayfa > 1"
          class="bk-sayfalama"
          data-test="emir-sayfalama"
        >
          <Button
            icon="pi pi-chevron-left"
            :aria-label="t('bakim.sayfaOnceki')"
            outlined
            size="small"
            :disabled="emirSayfa <= 0"
            data-test="emir-sayfa-onceki"
            @click="emirSayfaDegistir(emirSayfa - 1)"
          />
          <span class="sayfa-bilgi">
            {{ t('bakim.sayfaBilgi', { sayfa: emirSayfa + 1, toplam: emirToplamSayfa }) }}
          </span>
          <Button
            icon="pi pi-chevron-right"
            :aria-label="t('bakim.sayfaSonraki')"
            outlined
            size="small"
            :disabled="emirSayfa + 1 >= emirToplamSayfa"
            data-test="emir-sayfa-sonraki"
            @click="emirSayfaDegistir(emirSayfa + 1)"
          />
        </div>
      </template>
    </section>

    <!-- ================= ARIZALAR ================= -->
    <section
      v-else-if="aktifSekme === 'arizalar'"
      id="bakim-panel-arizalar"
      class="bk-panel"
      role="tabpanel"
      aria-labelledby="bakim-tab-arizalar"
    >
      <div class="bk-filtreler">
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="bakim-ariza-arama"
          >{{ t('bakim.filtreAra') }}</label>
          <span class="filtre-girdi">
            <i
              class="pi pi-search"
              aria-hidden="true"
            />
            <InputText
              id="bakim-ariza-arama"
              v-model="arizaFiltre.q"
              class="w-full"
              :placeholder="t('bakim.arizaAraPlaceholder')"
              data-test="ariza-filtre-arama"
            />
          </span>
        </div>
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="bakim-ariza-durum"
          >{{ t('bakim.durum') }}</label>
          <Select
            v-model="arizaFiltre.durum"
            input-id="bakim-ariza-durum"
            :aria-label="t('bakim.durum')"
            :options="arizaDurumFiltreSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            data-test="ariza-filtre-durum"
            @change="arizaFiltreDegisti"
          />
        </div>
        <div class="filtre-alan filtre-alan--temizle">
          <Button
            :label="t('bakim.filtreTemizle')"
            icon="pi pi-filter-slash"
            text
            size="small"
            data-test="ariza-filtre-temizle"
            @click="arizaFiltreTemizle"
          />
        </div>
      </div>

      <div
        v-if="arizaHata"
        class="bk-hata"
        role="alert"
        data-test="ariza-list-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ arizaHata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="arizalarYukle"
        />
      </div>
      <div
        v-else-if="arizaYukleniyor && !arizalar.length"
        class="bk-iskelet"
        aria-hidden="true"
      >
        <SkeletonLoader
          v-for="i in 3"
          :key="i"
          :count="1"
          height="104px"
        />
      </div>
      <EmptyState
        v-else-if="!arizalar.length"
        yuzey
        icon="pi pi-exclamation-triangle"
        :message="t('bakim.arizaListeBos')"
        :sub-message="t('bakim.arizaListeBosAlt')"
        data-test="ariza-liste-bos"
      />
      <template v-else>
        <ul
          class="bk-liste"
          data-test="ariza-listesi"
        >
          <li
            v-for="ariza in arizalar"
            :key="ariza.id"
            class="bk-kart"
            :data-test="`ariza-satir-${ariza.id}`"
          >
            <div class="bk-kart-ust">
              <div class="bk-kart-baslik">
                <span class="bk-no">{{ ariza.ekipmanAd || '-' }}</span>
                <strong class="bk-ad">{{ ariza.baslik || '-' }}</strong>
              </div>
              <div class="bk-etiketler">
                <Tag
                  :value="arizaDurumEtiketi(ariza.durum)"
                  :severity="arizaDurumSeverity(ariza.durum)"
                />
                <Tag
                  :value="oncelikEtiketi(ariza.oncelik)"
                  :severity="oncelikSeverity(ariza.oncelik)"
                />
              </div>
            </div>
            <div class="bk-kart-meta">
              <span
                v-if="ariza.baslangicTarihi"
                class="bk-meta"
              >
                <i
                  class="pi pi-calendar"
                  aria-hidden="true"
                />
                {{ t('bakim.baslangic') }}: {{ formatTarihSaat(ariza.baslangicTarihi) }}
              </span>
              <span
                v-if="ariza.cozumTarihi"
                class="bk-meta"
              >
                <i
                  class="pi pi-check-circle"
                  aria-hidden="true"
                />
                {{ t('bakim.cozumTarihi') }}: {{ formatTarihSaat(ariza.cozumTarihi) }}
              </span>
              <span
                v-if="ariza.bakimEmriId"
                class="bk-meta"
              >
                <i
                  class="pi pi-clipboard"
                  aria-hidden="true"
                />
                {{ t('bakim.bakimEmri') }} #{{ ariza.bakimEmriId }}
              </span>
              <span
                v-if="ariza.atananAd"
                class="bk-meta"
              >
                <i
                  class="pi pi-user"
                  aria-hidden="true"
                />
                {{ ariza.atananAd }}
              </span>
            </div>
            <div class="bk-kart-aksiyonlar">
              <Button
                :label="t('bakim.detay')"
                icon="pi pi-eye"
                size="small"
                outlined
                :data-test="`ariza-detay-${ariza.id}`"
                @click="arizaDetayAc(ariza.id)"
              />
            </div>
          </li>
        </ul>
        <div
          v-if="arizaToplamSayfa > 1"
          class="bk-sayfalama"
          data-test="ariza-sayfalama"
        >
          <Button
            icon="pi pi-chevron-left"
            :aria-label="t('bakim.sayfaOnceki')"
            outlined
            size="small"
            :disabled="arizaSayfa <= 0"
            data-test="ariza-sayfa-onceki"
            @click="arizaSayfaDegistir(arizaSayfa - 1)"
          />
          <span class="sayfa-bilgi">
            {{ t('bakim.sayfaBilgi', { sayfa: arizaSayfa + 1, toplam: arizaToplamSayfa }) }}
          </span>
          <Button
            icon="pi pi-chevron-right"
            :aria-label="t('bakim.sayfaSonraki')"
            outlined
            size="small"
            :disabled="arizaSayfa + 1 >= arizaToplamSayfa"
            data-test="ariza-sayfa-sonraki"
            @click="arizaSayfaDegistir(arizaSayfa + 1)"
          />
        </div>
      </template>
    </section>

    <!-- ================= EKIPMAN DETAY DIALOG ================= -->
    <AppDialog
      v-model:visible="ekipmanDetay.gorunur"
      :header="t('bakim.ekipmanDetayBaslik')"
      size="xl"
      data-test="ekipman-detay-dialog"
    >
      <div
        v-if="ekipmanDetay.yukleniyor"
        class="bk-durum"
        role="status"
        aria-live="polite"
      >
        <i
          class="pi pi-spin pi-spinner"
          aria-hidden="true"
        />
        <span>{{ t('bakim.detayYukleniyor') }}</span>
      </div>
      <div
        v-else-if="ekipmanDetay.hata"
        class="bk-hata"
        role="alert"
        data-test="ekipman-detay-hata"
      >
        <span>{{ ekipmanDetay.hata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="ekipmanDetayYenile"
        />
      </div>
      <template v-else-if="ekipmanDetay.ekipman">
        <div class="bk-detay-ust">
          <div class="bk-etiketler">
            <span class="bk-no">{{ ekipmanDetay.ekipman.ekipmanKodu || '-' }}</span>
            <Tag
              :value="ekipmanDurumEtiketi(ekipmanDetay.ekipman.durum)"
              :severity="ekipmanDurumSeverity(ekipmanDetay.ekipman.durum)"
            />
            <Tag
              v-if="ekipmanDetay.ekipman.bakimGecikti"
              :value="t('bakim.gecikmis')"
              severity="danger"
            />
          </div>
        </div>
        <h3 class="bk-bolum-baslik">
          {{ ekipmanDetay.ekipman.ad || '-' }}
        </h3>
        <dl class="bk-detay-grid">
          <div class="bk-detay-alan">
            <dt>{{ t('bakim.kategori') }}</dt>
            <dd>{{ ekipmanDetay.ekipman.kategori || '-' }}</dd>
          </div>
          <div class="bk-detay-alan">
            <dt>{{ t('bakim.markaModel') }}</dt>
            <dd>{{ [ekipmanDetay.ekipman.marka, ekipmanDetay.ekipman.model].filter(Boolean).join(' ') || '-' }}</dd>
          </div>
          <div class="bk-detay-alan">
            <dt>{{ t('bakim.seriNo') }}</dt>
            <dd>{{ ekipmanDetay.ekipman.seriNo || '-' }}</dd>
          </div>
          <div class="bk-detay-alan">
            <dt>{{ t('bakim.lokasyon') }}</dt>
            <dd>{{ ekipmanDetay.ekipman.lokasyon || '-' }}</dd>
          </div>
          <div class="bk-detay-alan">
            <dt>{{ t('bakim.sorumlu') }}</dt>
            <dd>{{ kullaniciAdi(ekipmanDetay.ekipman.sorumluKullaniciId) }}</dd>
          </div>
          <div class="bk-detay-alan">
            <dt>{{ t('bakim.periyodikGun') }}</dt>
            <dd>{{ ekipmanDetay.ekipman.periyodikGun ?? '-' }}</dd>
          </div>
          <div class="bk-detay-alan">
            <dt>{{ t('bakim.sonBakim') }}</dt>
            <dd>{{ formatTarih(ekipmanDetay.ekipman.sonBakimTarihi) || '-' }}</dd>
          </div>
          <div class="bk-detay-alan">
            <dt>{{ t('bakim.sonrakiBakim') }}</dt>
            <dd>{{ formatTarih(ekipmanDetay.ekipman.sonrakiBakimTarihi) || '-' }}</dd>
          </div>
          <div class="bk-detay-alan">
            <dt>{{ t('bakim.alisTarihi') }}</dt>
            <dd>{{ formatTarih(ekipmanDetay.ekipman.alisTarihi) || '-' }}</dd>
          </div>
          <div class="bk-detay-alan">
            <dt>{{ t('bakim.garantiBitis') }}</dt>
            <dd>{{ formatTarih(ekipmanDetay.ekipman.garantiBitis) || '-' }}</dd>
          </div>
          <div
            v-if="ekipmanDetay.ekipman.aciklama"
            class="bk-detay-alan bk-detay-alan--genis"
          >
            <dt>{{ t('common.description') }}</dt>
            <dd class="bk-detay-icerik">
              {{ ekipmanDetay.ekipman.aciklama }}
            </dd>
          </div>
        </dl>

        <h3 class="bk-bolum-baslik">
          {{ t('bakim.emirler') }}
        </h3>
        <div class="bk-tablo-alan">
          <table
            class="bk-tablo"
            data-test="ekipman-emirler"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('bakim.emirNo') }}
                </th>
                <th scope="col">
                  {{ t('bakim.baslik') }}
                </th>
                <th scope="col">
                  {{ t('bakim.tur') }}
                </th>
                <th scope="col">
                  {{ t('bakim.durum') }}
                </th>
                <th scope="col">
                  {{ t('bakim.planlananTarih') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="emir in ekipmanDetay.emirler"
                :key="emir.id"
              >
                <td>{{ emir.emirNo || '-' }}</td>
                <td>{{ emir.baslik || '-' }}</td>
                <td>{{ emirTurEtiketi(emir.tur) }}</td>
                <td>
                  <Tag
                    :value="emirDurumEtiketi(emir.durum)"
                    :severity="emirDurumSeverity(emir.durum)"
                  />
                </td>
                <td>{{ formatTarih(emir.planlananTarih) || '-' }}</td>
              </tr>
              <tr v-if="!ekipmanDetay.emirler.length">
                <td colspan="5">
                  {{ t('bakim.emirYok') }}
                </td>
              </tr>
            </tbody>
          </table>
        </div>

        <h3 class="bk-bolum-baslik">
          {{ t('bakim.arizalar') }}
        </h3>
        <div class="bk-tablo-alan">
          <table
            class="bk-tablo"
            data-test="ekipman-arizalar"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('bakim.baslik') }}
                </th>
                <th scope="col">
                  {{ t('bakim.oncelik') }}
                </th>
                <th scope="col">
                  {{ t('bakim.durum') }}
                </th>
                <th scope="col">
                  {{ t('bakim.baslangic') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="ariza in ekipmanDetay.arizalar"
                :key="ariza.id"
              >
                <td>{{ ariza.baslik || '-' }}</td>
                <td>
                  <Tag
                    :value="oncelikEtiketi(ariza.oncelik)"
                    :severity="oncelikSeverity(ariza.oncelik)"
                  />
                </td>
                <td>
                  <Tag
                    :value="arizaDurumEtiketi(ariza.durum)"
                    :severity="arizaDurumSeverity(ariza.durum)"
                  />
                </td>
                <td>{{ formatTarihSaat(ariza.baslangicTarihi) || '-' }}</td>
              </tr>
              <tr v-if="!ekipmanDetay.arizalar.length">
                <td colspan="4">
                  {{ t('bakim.arizaYok') }}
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
          data-test="ekipman-detay-kapat"
          @click="ekipmanDetay.gorunur = false"
        />
      </template>
    </AppDialog>

    <!-- ================= EKIPMAN FORM DIALOG ================= -->
    <AppDialog
      v-model:visible="ekipmanFormGorunur"
      :header="ekipmanForm.id ? t('bakim.ekipmanDuzenle') : t('bakim.yeniEkipman')"
      size="lg"
      data-test="ekipman-form-dialog"
    >
      <form
        class="form-grid"
        novalidate
        data-test="ekipman-form"
        @submit.prevent="ekipmanKaydet"
      >
        <FormField
          :label="t('bakim.ad')"
          :required="true"
          :error="ekipmanFormHata.ad"
        >
          <template #default="{ id, hataId, hatali }">
            <InputText
              :id="id"
              v-model="ekipmanForm.ad"
              class="w-full"
              :invalid="hatali"
              :aria-describedby="hatali ? hataId : undefined"
              data-test="ekipman-ad"
            />
          </template>
        </FormField>

        <div class="form-iki-kolon">
          <FormField :label="t('bakim.kategori')">
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="ekipmanForm.kategori"
                class="w-full"
                data-test="ekipman-kategori"
              />
            </template>
          </FormField>
          <FormField :label="t('bakim.lokasyon')">
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="ekipmanForm.lokasyon"
                class="w-full"
                data-test="ekipman-lokasyon"
              />
            </template>
          </FormField>
        </div>

        <div class="form-iki-kolon">
          <FormField :label="t('bakim.marka')">
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="ekipmanForm.marka"
                class="w-full"
                data-test="ekipman-marka"
              />
            </template>
          </FormField>
          <FormField :label="t('bakim.model')">
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="ekipmanForm.model"
                class="w-full"
                data-test="ekipman-model"
              />
            </template>
          </FormField>
        </div>

        <div class="form-iki-kolon">
          <FormField :label="t('bakim.seriNo')">
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="ekipmanForm.seriNo"
                class="w-full"
                data-test="ekipman-seri"
              />
            </template>
          </FormField>
          <FormField :label="t('bakim.sorumlu')">
            <template #default="{ id, etiketId }">
              <Select
                v-model="ekipmanForm.sorumluKullaniciId"
                :input-id="id"
                :options="kullanicilar"
                option-label="ad"
                option-value="id"
                :placeholder="t('bakim.sorumluSec')"
                show-clear
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="ekipman-sorumlu"
              />
            </template>
          </FormField>
        </div>

        <div class="form-iki-kolon">
          <FormField :label="t('bakim.alisTarihi')">
            <template #default="{ id }">
              <DatePicker
                v-model="ekipmanForm.alisTarihi"
                :input-id="id"
                date-format="dd.mm.yy"
                :aria-label="t('bakim.alisTarihi')"
                class="w-full"
                data-test="ekipman-alis"
              />
            </template>
          </FormField>
          <FormField :label="t('bakim.garantiBitis')">
            <template #default="{ id }">
              <DatePicker
                v-model="ekipmanForm.garantiBitis"
                :input-id="id"
                date-format="dd.mm.yy"
                :aria-label="t('bakim.garantiBitis')"
                class="w-full"
                data-test="ekipman-garanti"
              />
            </template>
          </FormField>
        </div>

        <FormField :label="t('bakim.periyodikGun')">
          <template #default="{ id }">
            <InputNumber
              v-model="ekipmanForm.periyodikGun"
              :input-id="id"
              :aria-label="t('bakim.periyodikGun')"
              :min="0"
              :min-fraction-digits="0"
              class="w-full"
              data-test="ekipman-periyodik"
            />
          </template>
        </FormField>

        <FormField :label="t('common.description')">
          <template #default="{ id }">
            <Textarea
              :id="id"
              v-model="ekipmanForm.aciklama"
              rows="2"
              class="w-full"
              data-test="ekipman-aciklama"
            />
          </template>
        </FormField>

        <p
          v-if="ekipmanFormHata.genel"
          class="alan-hata"
          role="alert"
          data-test="ekipman-form-hata"
        >
          {{ ekipmanFormHata.genel }}
        </p>
      </form>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="ekipman-form-vazgec"
          @click="ekipmanFormGorunur = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="ekipmanKaydediliyor"
          data-test="ekipman-kaydet"
          @click="ekipmanKaydet"
        />
      </template>
    </AppDialog>

    <!-- ================= EMIR FORM DIALOG ================= -->
    <AppDialog
      v-model:visible="emirFormGorunur"
      :header="t('bakim.yeniEmir')"
      size="lg"
      data-test="emir-form-dialog"
    >
      <form
        class="form-grid"
        novalidate
        data-test="emir-form"
        @submit.prevent="emirKaydet"
      >
        <FormField
          :label="t('bakim.ekipman')"
          :required="true"
          :error="emirFormHata.ekipmanId"
        >
          <template #default="{ id, etiketId }">
            <Select
              v-model="emirForm.ekipmanId"
              :input-id="id"
              :options="ekipmanSecenekleri"
              option-label="label"
              option-value="value"
              :placeholder="t('bakim.ekipmanSec')"
              :aria-labelledby="etiketId"
              class="w-full"
              data-test="emir-ekipman"
            />
          </template>
        </FormField>

        <div class="form-iki-kolon">
          <FormField :label="t('bakim.tur')">
            <template #default="{ id, etiketId }">
              <Select
                v-model="emirForm.tur"
                :input-id="id"
                :options="emirTurSecenekleri"
                option-label="label"
                option-value="value"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="emir-tur"
              />
            </template>
          </FormField>
          <FormField :label="t('bakim.oncelik')">
            <template #default="{ id, etiketId }">
              <Select
                v-model="emirForm.oncelik"
                :input-id="id"
                :options="oncelikSecenekleri"
                option-label="label"
                option-value="value"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="emir-oncelik"
              />
            </template>
          </FormField>
        </div>

        <FormField
          :label="t('bakim.baslik')"
          :required="true"
          :error="emirFormHata.baslik"
        >
          <template #default="{ id, hataId, hatali }">
            <InputText
              :id="id"
              v-model="emirForm.baslik"
              class="w-full"
              :invalid="hatali"
              :aria-describedby="hatali ? hataId : undefined"
              data-test="emir-baslik"
            />
          </template>
        </FormField>

        <FormField :label="t('common.description')">
          <template #default="{ id }">
            <Textarea
              :id="id"
              v-model="emirForm.aciklama"
              rows="2"
              class="w-full"
              data-test="emir-aciklama"
            />
          </template>
        </FormField>

        <div class="form-iki-kolon">
          <FormField :label="t('bakim.planlananTarih')">
            <template #default="{ id }">
              <DatePicker
                v-model="emirForm.planlananTarih"
                :input-id="id"
                date-format="dd.mm.yy"
                :aria-label="t('bakim.planlananTarih')"
                class="w-full"
                data-test="emir-planlanan"
              />
            </template>
          </FormField>
          <FormField :label="t('bakim.atanan')">
            <template #default="{ id, etiketId }">
              <Select
                v-model="emirForm.atananKullaniciId"
                :input-id="id"
                :options="kullanicilar"
                option-label="ad"
                option-value="id"
                :placeholder="t('bakim.atananSec')"
                show-clear
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="emir-atanan"
              />
            </template>
          </FormField>
        </div>

        <p
          v-if="emirFormHata.genel"
          class="alan-hata"
          role="alert"
          data-test="emir-form-hata"
        >
          {{ emirFormHata.genel }}
        </p>
      </form>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="emir-form-vazgec"
          @click="emirFormGorunur = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="emirKaydediliyor"
          data-test="emir-kaydet"
          @click="emirKaydet"
        />
      </template>
    </AppDialog>

    <!-- ================= EMIR DETAY DIALOG ================= -->
    <AppDialog
      v-model:visible="emirDetay.gorunur"
      :header="t('bakim.emirDetayBaslik')"
      size="xl"
      data-test="emir-detay-dialog"
    >
      <div
        v-if="emirDetay.yukleniyor"
        class="bk-durum"
        role="status"
        aria-live="polite"
      >
        <i
          class="pi pi-spin pi-spinner"
          aria-hidden="true"
        />
        <span>{{ t('bakim.detayYukleniyor') }}</span>
      </div>
      <div
        v-else-if="emirDetay.hata"
        class="bk-hata"
        role="alert"
        data-test="emir-detay-hata"
      >
        <span>{{ emirDetay.hata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="emirDetayYenile"
        />
      </div>
      <template v-else-if="emirDetay.emir">
        <div class="bk-detay-ust">
          <div class="bk-etiketler">
            <span class="bk-no">{{ emirDetay.emir.emirNo || '-' }}</span>
            <Tag
              :value="emirDurumEtiketi(emirDetay.emir.durum)"
              :severity="emirDurumSeverity(emirDetay.emir.durum)"
            />
            <Tag
              :value="emirTurEtiketi(emirDetay.emir.tur)"
              severity="secondary"
            />
            <Tag
              :value="oncelikEtiketi(emirDetay.emir.oncelik)"
              :severity="oncelikSeverity(emirDetay.emir.oncelik)"
            />
          </div>
          <div
            v-if="yazabilir"
            class="bk-durum-aksiyonlar"
          >
            <Button
              v-for="gecis in emirGecisleri(emirDetay.emir.durum)"
              :key="gecis.durum"
              :label="t(gecis.labelKey)"
              :icon="gecis.icon"
              size="small"
              :severity="gecis.tehlikeli ? 'danger' : undefined"
              :outlined="gecis.tehlikeli"
              :data-test="`emir-durum-${gecis.durum}`"
              @click="emirDurumAksiyon(emirDetay.emir, gecis)"
            />
          </div>
        </div>

        <h3 class="bk-bolum-baslik">
          {{ emirDetay.emir.baslik || '-' }}
        </h3>

        <dl class="bk-detay-grid">
          <div class="bk-detay-alan">
            <dt>{{ t('bakim.ekipman') }}</dt>
            <dd>{{ emirDetay.ekipman?.ekipmanKodu || '-' }} · {{ emirDetay.ekipman?.ad || emirDetay.emir.ekipmanAd || '-' }}</dd>
          </div>
          <div class="bk-detay-alan">
            <dt>{{ t('bakim.lokasyon') }}</dt>
            <dd>{{ emirDetay.ekipman?.lokasyon || '-' }}</dd>
          </div>
          <div class="bk-detay-alan">
            <dt>{{ t('bakim.atanan') }}</dt>
            <dd>{{ emirDetay.emir.atananAd || kullaniciAdi(emirDetay.emir.atananKullaniciId) }}</dd>
          </div>
          <div class="bk-detay-alan">
            <dt>{{ t('bakim.planlananTarih') }}</dt>
            <dd>{{ formatTarih(emirDetay.emir.planlananTarih) || '-' }}</dd>
          </div>
          <div class="bk-detay-alan">
            <dt>{{ t('bakim.periyodikGun') }}</dt>
            <dd>{{ emirDetay.ekipman?.periyodikGun ?? '-' }}</dd>
          </div>
          <div class="bk-detay-alan">
            <dt>{{ t('bakim.sonrakiBakim') }}</dt>
            <dd>{{ formatTarih(emirDetay.ekipman?.sonrakiBakimTarihi) || '-' }}</dd>
          </div>
          <div
            v-if="emirDetay.emir.aciklama"
            class="bk-detay-alan bk-detay-alan--genis"
          >
            <dt>{{ t('common.description') }}</dt>
            <dd class="bk-detay-icerik">
              {{ emirDetay.emir.aciklama }}
            </dd>
          </div>
        </dl>

        <h3 class="bk-bolum-baslik">
          {{ t('bakim.kalemler') }}
        </h3>
        <div class="bk-tablo-alan">
          <table
            class="bk-tablo"
            data-test="emir-kalemler"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('bakim.kalemTuru') }}
                </th>
                <th scope="col">
                  {{ t('bakim.kalemAciklama') }}
                </th>
                <th
                  scope="col"
                  class="bk-sayi"
                >
                  {{ t('bakim.kalemMiktar') }}
                </th>
                <th
                  scope="col"
                  class="bk-sayi"
                >
                  {{ t('bakim.kalemBirimFiyat') }}
                </th>
                <th
                  scope="col"
                  class="bk-sayi"
                >
                  {{ t('bakim.kalemToplam') }}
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
                v-for="kalem in emirDetayKalemler"
                :key="kalem.id"
              >
                <td>{{ kalemTurEtiketi(kalem.tur) }}</td>
                <td>{{ kalem.aciklama || '-' }}</td>
                <td class="bk-sayi">
                  {{ formatSayi(kalem.miktar) }}
                </td>
                <td class="bk-sayi">
                  {{ formatPara(kalem.birimFiyat, 'TRY') }}
                </td>
                <td class="bk-sayi">
                  {{ formatPara(kalemToplamHesapla(kalem), 'TRY') }}
                </td>
                <td v-if="yazabilir">
                  <Button
                    icon="pi pi-trash"
                    :aria-label="t('bakim.kalemSil')"
                    size="small"
                    text
                    severity="danger"
                    :data-test="`emir-kalem-sil-${kalem.id}`"
                    @click="emirKalemSilOnayAc(kalem)"
                  />
                </td>
              </tr>
              <tr v-if="!emirDetayKalemler.length">
                <td :colspan="yazabilir ? 6 : 5">
                  {{ t('bakim.kalemYok') }}
                </td>
              </tr>
            </tbody>
            <tfoot>
              <tr>
                <td colspan="4">
                  <strong>{{ t('bakim.toplamMaliyet') }}</strong>
                </td>
                <td
                  :colspan="yazabilir ? 2 : 1"
                  class="bk-sayi"
                >
                  <strong data-test="emir-toplam">{{ formatPara(emirDetayToplam, 'TRY') }}</strong>
                </td>
              </tr>
            </tfoot>
          </table>
        </div>

        <form
          v-if="yazabilir"
          class="bk-kalem-form"
          novalidate
          data-test="emir-kalem-form"
          @submit.prevent="emirKalemEkle"
        >
          <div class="bk-kalem-alan">
            <label
              class="filtre-etiket"
              for="emir-kalem-tur"
            >{{ t('bakim.kalemTuru') }}</label>
            <Select
              v-model="kalemForm.tur"
              input-id="emir-kalem-tur"
              :aria-label="t('bakim.kalemTuru')"
              :options="kalemTurSecenekleri"
              option-label="label"
              option-value="value"
              class="w-full"
              data-test="emir-kalem-tur"
            />
          </div>
          <div class="bk-kalem-alan bk-kalem-alan--genis">
            <label
              class="filtre-etiket"
              for="emir-kalem-aciklama"
            >{{ t('bakim.kalemAciklama') }}</label>
            <InputText
              id="emir-kalem-aciklama"
              v-model="kalemForm.aciklama"
              class="w-full"
              :aria-label="t('bakim.kalemAciklama')"
              data-test="emir-kalem-aciklama"
            />
          </div>
          <div class="bk-kalem-alan">
            <label
              class="filtre-etiket"
              for="emir-kalem-miktar"
            >{{ t('bakim.kalemMiktar') }}</label>
            <InputNumber
              v-model="kalemForm.miktar"
              input-id="emir-kalem-miktar"
              :aria-label="t('bakim.kalemMiktar')"
              :min="0"
              :max-fraction-digits="2"
              class="w-full"
              data-test="emir-kalem-miktar"
            />
          </div>
          <div class="bk-kalem-alan">
            <label
              class="filtre-etiket"
              for="emir-kalem-fiyat"
            >{{ t('bakim.kalemBirimFiyat') }}</label>
            <InputNumber
              v-model="kalemForm.birimFiyat"
              input-id="emir-kalem-fiyat"
              :aria-label="t('bakim.kalemBirimFiyat')"
              :min="0"
              :max-fraction-digits="2"
              class="w-full"
              data-test="emir-kalem-fiyat"
            />
          </div>
          <div class="bk-kalem-alan bk-kalem-alan--buton">
            <Button
              type="submit"
              :label="t('bakim.kalemEkle')"
              icon="pi pi-plus"
              size="small"
              :loading="kalemKaydediliyor"
              data-test="emir-kalem-ekle"
            />
          </div>
          <p
            v-if="kalemHata"
            class="alan-hata bk-kalem-hata"
            role="alert"
            data-test="emir-kalem-hata"
          >
            {{ kalemHata }}
          </p>
        </form>
      </template>
      <template #footer>
        <Button
          :label="t('common.close')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="emir-detay-kapat"
          @click="emirDetay.gorunur = false"
        />
      </template>
    </AppDialog>

    <!-- ================= ARIZA FORM DIALOG ================= -->
    <AppDialog
      v-model:visible="arizaFormGorunur"
      :header="t('bakim.arizaBildir')"
      size="lg"
      data-test="ariza-form-dialog"
    >
      <form
        class="form-grid"
        novalidate
        data-test="ariza-form"
        @submit.prevent="arizaKaydet"
      >
        <FormField
          :label="t('bakim.ekipman')"
          :required="true"
          :error="arizaFormHata.ekipmanId"
        >
          <template #default="{ id, etiketId }">
            <Select
              v-model="arizaForm.ekipmanId"
              :input-id="id"
              :options="ekipmanSecenekleri"
              option-label="label"
              option-value="value"
              :placeholder="t('bakim.ekipmanSec')"
              :aria-labelledby="etiketId"
              class="w-full"
              data-test="ariza-ekipman"
            />
          </template>
        </FormField>

        <FormField
          :label="t('bakim.baslik')"
          :required="true"
          :error="arizaFormHata.baslik"
        >
          <template #default="{ id, hataId, hatali }">
            <InputText
              :id="id"
              v-model="arizaForm.baslik"
              class="w-full"
              :invalid="hatali"
              :aria-describedby="hatali ? hataId : undefined"
              data-test="ariza-baslik"
            />
          </template>
        </FormField>

        <FormField :label="t('common.description')">
          <template #default="{ id }">
            <Textarea
              :id="id"
              v-model="arizaForm.aciklama"
              rows="2"
              class="w-full"
              data-test="ariza-aciklama"
            />
          </template>
        </FormField>

        <div class="form-iki-kolon">
          <FormField :label="t('bakim.oncelik')">
            <template #default="{ id, etiketId }">
              <Select
                v-model="arizaForm.oncelik"
                :input-id="id"
                :options="oncelikSecenekleri"
                option-label="label"
                option-value="value"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="ariza-oncelik"
              />
            </template>
          </FormField>
          <FormField :label="t('bakim.bildiren')">
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="arizaForm.bildiren"
                class="w-full"
                data-test="ariza-bildiren"
              />
            </template>
          </FormField>
        </div>

        <FormField :label="t('bakim.atanan')">
          <template #default="{ id, etiketId }">
            <Select
              v-model="arizaForm.atananKullaniciId"
              :input-id="id"
              :options="kullanicilar"
              option-label="ad"
              option-value="id"
              :placeholder="t('bakim.atananSec')"
              show-clear
              :aria-labelledby="etiketId"
              class="w-full"
              data-test="ariza-atanan"
            />
          </template>
        </FormField>

        <p
          v-if="arizaFormHata.genel"
          class="alan-hata"
          role="alert"
          data-test="ariza-form-hata"
        >
          {{ arizaFormHata.genel }}
        </p>
      </form>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="ariza-form-vazgec"
          @click="arizaFormGorunur = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="arizaKaydediliyor"
          data-test="ariza-kaydet"
          @click="arizaKaydet"
        />
      </template>
    </AppDialog>

    <!-- ================= ARIZA DETAY DIALOG ================= -->
    <AppDialog
      v-model:visible="arizaDetay.gorunur"
      :header="t('bakim.arizaDetayBaslik')"
      size="lg"
      data-test="ariza-detay-dialog"
    >
      <div
        v-if="arizaDetay.yukleniyor"
        class="bk-durum"
        role="status"
        aria-live="polite"
      >
        <i
          class="pi pi-spin pi-spinner"
          aria-hidden="true"
        />
        <span>{{ t('bakim.detayYukleniyor') }}</span>
      </div>
      <div
        v-else-if="arizaDetay.hata"
        class="bk-hata"
        role="alert"
        data-test="ariza-detay-hata"
      >
        <span>{{ arizaDetay.hata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="arizaDetayYenile"
        />
      </div>
      <template v-else-if="arizaDetay.ariza">
        <div class="bk-detay-ust">
          <div class="bk-etiketler">
            <span class="bk-no">{{ arizaDetay.ariza.baslik || '-' }}</span>
            <Tag
              :value="arizaDurumEtiketi(arizaDetay.ariza.durum)"
              :severity="arizaDurumSeverity(arizaDetay.ariza.durum)"
            />
            <Tag
              :value="oncelikEtiketi(arizaDetay.ariza.oncelik)"
              :severity="oncelikSeverity(arizaDetay.ariza.oncelik)"
            />
          </div>
          <div
            v-if="yazabilir"
            class="bk-durum-aksiyonlar"
          >
            <Button
              v-for="gecis in arizaGecisleri(arizaDetay.ariza.durum)"
              :key="gecis.durum"
              :label="t(gecis.labelKey)"
              :icon="gecis.icon"
              size="small"
              :severity="gecis.tehlikeli ? 'danger' : undefined"
              :outlined="gecis.tehlikeli"
              :data-test="`ariza-durum-${gecis.durum}`"
              @click="arizaDurumAksiyon(arizaDetay.ariza, gecis)"
            />
            <Button
              v-if="!arizaDetay.bakimEmri && !arizaDetay.ariza.bakimEmriId"
              :label="t('bakim.bakimEmriOlustur')"
              icon="pi pi-plus"
              size="small"
              outlined
              :loading="arizaEmirOlusturuluyor"
              data-test="ariza-bakim-emri"
              @click="arizaBakimEmriOlustur"
            />
          </div>
        </div>

        <dl class="bk-detay-grid">
          <div class="bk-detay-alan">
            <dt>{{ t('bakim.ekipman') }}</dt>
            <dd>
              {{ arizaDetay.ekipman?.ekipmanKodu || '-' }} · {{ arizaDetay.ekipman?.ad || arizaDetay.ariza.ekipmanAd || '-' }}
            </dd>
          </div>
          <div class="bk-detay-alan">
            <dt>{{ t('bakim.lokasyon') }}</dt>
            <dd>{{ arizaDetay.ekipman?.lokasyon || '-' }}</dd>
          </div>
          <div class="bk-detay-alan">
            <dt>{{ t('bakim.ekipmanDurum') }}</dt>
            <dd>{{ ekipmanDurumEtiketi(arizaDetay.ekipman?.durum) }}</dd>
          </div>
          <div class="bk-detay-alan">
            <dt>{{ t('bakim.atanan') }}</dt>
            <dd>{{ arizaDetay.ariza.atananAd || kullaniciAdi(arizaDetay.ariza.atananKullaniciId) }}</dd>
          </div>
          <div class="bk-detay-alan">
            <dt>{{ t('bakim.bildiren') }}</dt>
            <dd>{{ arizaDetay.ariza.bildiren || '-' }}</dd>
          </div>
          <div class="bk-detay-alan">
            <dt>{{ t('bakim.baslangic') }}</dt>
            <dd>{{ formatTarihSaat(arizaDetay.ariza.baslangicTarihi) || '-' }}</dd>
          </div>
          <div class="bk-detay-alan">
            <dt>{{ t('bakim.cozumTarihi') }}</dt>
            <dd>{{ formatTarihSaat(arizaDetay.ariza.cozumTarihi) || '-' }}</dd>
          </div>
          <div class="bk-detay-alan">
            <dt>{{ t('bakim.bakimEmri') }}</dt>
            <dd data-test="ariza-bakim-emri-bilgi">
              {{ arizaDetay.bakimEmri?.emirNo || '-' }}
            </dd>
          </div>
          <div
            v-if="arizaDetay.ariza.aciklama"
            class="bk-detay-alan bk-detay-alan--genis"
          >
            <dt>{{ t('common.description') }}</dt>
            <dd class="bk-detay-icerik">
              {{ arizaDetay.ariza.aciklama }}
            </dd>
          </div>
        </dl>

        <FormField
          v-if="yazabilir && arizaGecisleri(arizaDetay.ariza.durum).length"
          :label="t('bakim.cozum')"
          :error="arizaCozumHata"
        >
          <template #default="{ id, hataId, hatali }">
            <Textarea
              :id="id"
              v-model="arizaCozum"
              rows="2"
              class="w-full"
              :invalid="hatali"
              :aria-describedby="hatali ? hataId : undefined"
              data-test="ariza-cozum"
            />
          </template>
        </FormField>
        <div
          v-else-if="arizaDetay.ariza.cozum"
          class="bk-detay-alan"
        >
          <span class="filtre-etiket">{{ t('bakim.cozum') }}</span>
          <p class="bk-detay-icerik">
            {{ arizaDetay.ariza.cozum }}
          </p>
        </div>
      </template>
      <template #footer>
        <Button
          :label="t('common.close')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="ariza-detay-kapat"
          @click="arizaDetay.gorunur = false"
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
import { bakimAPI } from '../api/index.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { useAuthStore } from '../stores/authStore.js'
import { formatPara, formatSayi, formatTarih, formatTarihSaat, getLocalDateString } from '../utils/format.js'

const { t } = useI18n()
const toastBildirim = useToastBildirim()
const authStore = useAuthStore()

const yazabilir = computed(() => {
  try {
    return Boolean(authStore.isAdmin || authStore.hasPermission?.('BAKIM_WRITE'))
  } catch {
    return false
  }
})

const EKIPMAN_DURUMLAR = ['AKTIF', 'BAKIMDA', 'ARIZALI', 'HURDA']
const EMIR_DURUMLAR = ['ACIK', 'PLANLANDI', 'DEVAM_EDEN', 'TAMAMLANDI', 'IPTAL']
const EMIR_TURLER = ['PERIYODIK', 'ARIZA', 'ONLEYICI']
const ONCELIKLER = ['DUSUK', 'NORMAL', 'YUKSEK', 'ACIL']
const KALEM_TURLER = ['ISGUCU', 'PARCA', 'DIS_HIZMET']
const ARIZA_DURUMLAR = ['ACIK', 'BAKIMDA', 'COZULDU', 'IPTAL']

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

/* ------------------------- Sekmeler ------------------------- */
const sekmeler = [
  { id: 'ekipmanlar', labelKey: 'bakim.tabEkipmanlar', icon: 'pi pi-server' },
  { id: 'emirler', labelKey: 'bakim.tabEmirler', icon: 'pi pi-clipboard' },
  { id: 'arizalar', labelKey: 'bakim.tabArizalar', icon: 'pi pi-exclamation-triangle' }
]
const aktifSekme = ref('ekipmanlar')

const sekmeSec = (id) => {
  aktifSekme.value = id
  if (id === 'emirler') emirlerYukle()
  if (id === 'arizalar') arizalarYukle()
}

const sekmeKaydir = (yon) => {
  const i = sekmeler.findIndex((s) => s.id === aktifSekme.value)
  const yeni = (i + yon + sekmeler.length) % sekmeler.length
  sekmeSec(sekmeler[yeni].id)
  requestAnimationFrame(() => {
    const el = document.getElementById(`bakim-tab-${sekmeler[yeni].id}`)
    el?.focus?.()
  })
}

const ustAksiyon = computed(() => {
  if (aktifSekme.value === 'ekipmanlar') {
    return { labelKey: 'bakim.yeniEkipman', icon: 'pi pi-plus', test: 'bakim-yeni-ekipman', calistir: ekipmanYeniAc }
  }
  if (aktifSekme.value === 'emirler') {
    return { labelKey: 'bakim.yeniEmir', icon: 'pi pi-plus', test: 'bakim-yeni-emir', calistir: emirYeniAc }
  }
  if (aktifSekme.value === 'arizalar') {
    return { labelKey: 'bakim.arizaBildir', icon: 'pi pi-plus', test: 'bakim-yeni-ariza', calistir: arizaYeniAc }
  }
  return null
})

/* ------------------------- Etiket yardimcilari ------------------------- */
const ekipmanDurumEtiketi = (durum) =>
  ({
    AKTIF: t('bakim.ekipmanDurumAKTIF'),
    BAKIMDA: t('bakim.ekipmanDurumBAKIMDA'),
    ARIZALI: t('bakim.ekipmanDurumARIZALI'),
    HURDA: t('bakim.ekipmanDurumHURDA')
  })[durum] || durum || '-'

const ekipmanDurumSeverity = (durum) =>
  ({ AKTIF: 'success', BAKIMDA: 'info', ARIZALI: 'warn', HURDA: 'secondary' })[durum] || 'secondary'

const emirDurumEtiketi = (durum) =>
  ({
    ACIK: t('bakim.emirDurumACIK'),
    PLANLANDI: t('bakim.emirDurumPLANLANDI'),
    DEVAM_EDEN: t('bakim.emirDurumDEVAM_EDEN'),
    TAMAMLANDI: t('bakim.emirDurumTAMAMLANDI'),
    IPTAL: t('bakim.emirDurumIPTAL')
  })[durum] || durum || '-'

const emirDurumSeverity = (durum) =>
  ({
    ACIK: 'info',
    PLANLANDI: 'secondary',
    DEVAM_EDEN: 'warn',
    TAMAMLANDI: 'success',
    IPTAL: 'danger'
  })[durum] || 'secondary'

const emirTurEtiketi = (tur) =>
  ({
    PERIYODIK: t('bakim.turPERIYODIK'),
    ARIZA: t('bakim.turARIZA'),
    ONLEYICI: t('bakim.turONLEYICI')
  })[tur] || tur || '-'

const oncelikEtiketi = (oncelik) =>
  ({
    DUSUK: t('bakim.oncelikDUSUK'),
    NORMAL: t('bakim.oncelikNORMAL'),
    YUKSEK: t('bakim.oncelikYUKSEK'),
    ACIL: t('bakim.oncelikACIL')
  })[oncelik] || oncelik || '-'

const oncelikSeverity = (oncelik) =>
  ({ DUSUK: 'secondary', NORMAL: 'info', YUKSEK: 'warn', ACIL: 'danger' })[oncelik] || 'secondary'

const kalemTurEtiketi = (tur) =>
  ({
    ISGUCU: t('bakim.kalemISGUCU'),
    PARCA: t('bakim.kalemPARCA'),
    DIS_HIZMET: t('bakim.kalemDIS_HIZMET')
  })[tur] || tur || '-'

const arizaDurumEtiketi = (durum) =>
  ({
    ACIK: t('bakim.arizaDurumACIK'),
    BAKIMDA: t('bakim.arizaDurumBAKIMDA'),
    COZULDU: t('bakim.arizaDurumCOZULDU'),
    IPTAL: t('bakim.arizaDurumIPTAL')
  })[durum] || durum || '-'

const arizaDurumSeverity = (durum) =>
  ({ ACIK: 'danger', BAKIMDA: 'warn', COZULDU: 'success', IPTAL: 'secondary' })[durum] || 'secondary'

const ekipmanDurumFiltreSecenekleri = computed(() => [
  { value: '', label: t('bakim.tumDurumlar') },
  ...EKIPMAN_DURUMLAR.map((d) => ({ value: d, label: ekipmanDurumEtiketi(d) }))
])
const emirDurumFiltreSecenekleri = computed(() => [
  { value: '', label: t('bakim.tumDurumlar') },
  ...EMIR_DURUMLAR.map((d) => ({ value: d, label: emirDurumEtiketi(d) }))
])
const emirTurFiltreSecenekleri = computed(() => [
  { value: '', label: t('bakim.tumTurler') },
  ...EMIR_TURLER.map((u) => ({ value: u, label: emirTurEtiketi(u) }))
])
const emirTurSecenekleri = computed(() =>
  EMIR_TURLER.map((u) => ({ value: u, label: emirTurEtiketi(u) }))
)
const oncelikSecenekleri = computed(() =>
  ONCELIKLER.map((o) => ({ value: o, label: oncelikEtiketi(o) }))
)
const kalemTurSecenekleri = computed(() =>
  KALEM_TURLER.map((k) => ({ value: k, label: kalemTurEtiketi(k) }))
)
const arizaDurumFiltreSecenekleri = computed(() => [
  { value: '', label: t('bakim.tumDurumlar') },
  ...ARIZA_DURUMLAR.map((d) => ({ value: d, label: arizaDurumEtiketi(d) }))
])

/* ------------------------- Ozet / KPI ------------------------- */
const ozet = ref(null)
const ozetYukleniyor = ref(false)
const ozetHata = ref('')

const ozetYukle = async () => {
  ozetYukleniyor.value = true
  ozetHata.value = ''
  try {
    const res = await bakimAPI.ozet()
    ozet.value = res?.data || {}
  } catch (e) {
    ozetHata.value = hataMetni(e, t('bakim.ozetHata'))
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
    const res = await bakimAPI.kullanicilar()
    kullanicilar.value = Array.isArray(res?.data) ? res.data : []
    kullanicilarYuklendi = true
  } catch (e) {
    toastBildirim.hata(hataMetni(e, t('bakim.kullanicilarHata')))
  }
}

const kullaniciAdi = (id) => {
  if (id == null) return '-'
  const k = kullanicilar.value.find((x) => x.id === id)
  return k?.ad || `#${id}`
}

/* ------------------------- Tum ekipmanlar (Select secenekleri) ------------------------- */
const tumEkipmanlar = ref([])

const tumEkipmanlariYukle = async () => {
  try {
    const res = await bakimAPI.ekipmanlar({ sayfa: 0, boyut: 100 })
    const veri = res?.data || {}
    tumEkipmanlar.value = Array.isArray(veri.content) ? veri.content : Array.isArray(res?.data) ? res.data : []
  } catch {
    // Select secenekleri bos kalir.
  }
}

const ekipmanSecenekleri = computed(() =>
  tumEkipmanlar.value.map((e) => ({
    value: e.id,
    label: `${e.ekipmanKodu ? `${e.ekipmanKodu} · ` : ''}${e.ad || ''}`
  }))
)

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
  onay.baslik = baslik || t('bakim.onayBaslik')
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
    const mesaj = e?.response ? hataMetni(e, t('bakim.islemHatasi')) : e?.message || t('bakim.islemHatasi')
    toastBildirim.hata(mesaj)
    onay.gorunur = false
  } finally {
    onayYukleniyor.value = false
  }
}

/* ------------------------- Ekipman listesi ------------------------- */
const ekipmanlar = ref([])
const ekipmanYukleniyor = ref(false)
const ekipmanHata = ref('')
const ekipmanFiltre = reactive({ q: '', durum: '' })
const ekipmanSayfa = ref(0)
const ekipmanToplamSayfa = ref(0)
let ekipmanAramaZamanlayici = null

const ekipmanlarYukle = async () => {
  ekipmanYukleniyor.value = true
  ekipmanHata.value = ''
  try {
    const params = { sayfa: ekipmanSayfa.value, boyut: 20 }
    if (ekipmanFiltre.q?.trim()) params.q = ekipmanFiltre.q.trim()
    if (ekipmanFiltre.durum) params.durum = ekipmanFiltre.durum
    const res = await bakimAPI.ekipmanlar(params)
    const veri = res?.data || {}
    ekipmanlar.value = Array.isArray(veri.content) ? veri.content : []
    ekipmanToplamSayfa.value = Number(veri.totalPages) || 0
  } catch (e) {
    ekipmanHata.value = hataMetni(e, t('bakim.ekipmanListHata'))
    ekipmanlar.value = []
    ekipmanToplamSayfa.value = 0
  } finally {
    ekipmanYukleniyor.value = false
  }
}

const ekipmanFiltreDegisti = () => {
  ekipmanSayfa.value = 0
  ekipmanlarYukle()
}

const ekipmanFiltreTemizle = () => {
  ekipmanFiltre.q = ''
  ekipmanFiltre.durum = ''
  ekipmanSayfa.value = 0
  ekipmanlarYukle()
}

const ekipmanSayfaDegistir = (yeni) => {
  if (yeni < 0 || (ekipmanToplamSayfa.value && yeni >= ekipmanToplamSayfa.value)) return
  ekipmanSayfa.value = yeni
  ekipmanlarYukle()
}

watch(
  () => ekipmanFiltre.q,
  () => {
    if (ekipmanAramaZamanlayici) clearTimeout(ekipmanAramaZamanlayici)
    ekipmanAramaZamanlayici = setTimeout(() => {
      ekipmanSayfa.value = 0
      ekipmanlarYukle()
    }, 350)
  }
)

/* ------------------------- Ekipman detay ------------------------- */
const ekipmanDetay = reactive({ gorunur: false, yukleniyor: false, hata: '', ekipman: null, emirler: [], arizalar: [] })
const seciliEkipmanId = ref(null)

const ekipmanDetayAc = async (id) => {
  seciliEkipmanId.value = id
  ekipmanDetay.gorunur = true
  ekipmanDetay.yukleniyor = true
  ekipmanDetay.hata = ''
  ekipmanDetay.ekipman = null
  ekipmanDetay.emirler = []
  ekipmanDetay.arizalar = []
  try {
    const res = await bakimAPI.ekipman(id)
    const veri = res?.data || {}
    ekipmanDetay.ekipman = veri.ekipman || veri
    ekipmanDetay.emirler = Array.isArray(veri.emirler) ? veri.emirler : []
    ekipmanDetay.arizalar = Array.isArray(veri.arizalar) ? veri.arizalar : []
  } catch (e) {
    ekipmanDetay.hata = hataMetni(e, t('bakim.ekipmanDetayHata'))
  } finally {
    ekipmanDetay.yukleniyor = false
  }
}

const ekipmanDetayYenile = () => {
  if (seciliEkipmanId.value != null) ekipmanDetayAc(seciliEkipmanId.value)
}

/* ------------------------- Ekipman form ------------------------- */
const ekipmanFormGorunur = ref(false)
const ekipmanKaydediliyor = ref(false)
const ekipmanFormHata = reactive({ ad: '', genel: '' })

const bosEkipmanForm = () => ({
  id: null,
  ad: '',
  kategori: '',
  marka: '',
  model: '',
  seriNo: '',
  lokasyon: '',
  sorumluKullaniciId: null,
  alisTarihi: null,
  garantiBitis: null,
  periyodikGun: null,
  aciklama: ''
})
const ekipmanForm = reactive(bosEkipmanForm())

const ekipmanHatalariTemizle = () => {
  ekipmanFormHata.ad = ''
  ekipmanFormHata.genel = ''
}

const ekipmanYeniAc = () => {
  Object.assign(ekipmanForm, bosEkipmanForm())
  ekipmanHatalariTemizle()
  ekipmanFormGorunur.value = true
  kullanicilariYukle()
}

const ekipmanDuzenleAc = (ekipman) => {
  if (!ekipman?.id) return
  Object.assign(ekipmanForm, bosEkipmanForm(), {
    id: ekipman.id,
    ad: ekipman.ad || '',
    kategori: ekipman.kategori || '',
    marka: ekipman.marka || '',
    model: ekipman.model || '',
    seriNo: ekipman.seriNo || '',
    lokasyon: ekipman.lokasyon || '',
    sorumluKullaniciId: ekipman.sorumluKullaniciId ?? null,
    alisTarihi: tariheCevir(ekipman.alisTarihi),
    garantiBitis: tariheCevir(ekipman.garantiBitis),
    periyodikGun: ekipman.periyodikGun ?? null,
    aciklama: ekipman.aciklama || ''
  })
  ekipmanHatalariTemizle()
  ekipmanFormGorunur.value = true
  kullanicilariYukle()
}

const ekipmanKaydet = async () => {
  if (ekipmanKaydediliyor.value) return
  ekipmanFormHata.ad = bosMetin(ekipmanForm.ad) ? '' : t('bakim.adZorunlu')
  ekipmanFormHata.genel = ''
  if (ekipmanFormHata.ad) return
  const govde = {
    ad: bosMetin(ekipmanForm.ad),
    kategori: bosMetin(ekipmanForm.kategori) || null,
    marka: bosMetin(ekipmanForm.marka) || null,
    model: bosMetin(ekipmanForm.model) || null,
    seriNo: bosMetin(ekipmanForm.seriNo) || null,
    lokasyon: bosMetin(ekipmanForm.lokasyon) || null,
    sorumluKullaniciId: sayiVeyaNull(ekipmanForm.sorumluKullaniciId),
    alisTarihi: tarihParam(ekipmanForm.alisTarihi),
    garantiBitis: tarihParam(ekipmanForm.garantiBitis),
    periyodikGun: sayiVeyaNull(ekipmanForm.periyodikGun),
    aciklama: bosMetin(ekipmanForm.aciklama) || null
  }
  ekipmanKaydediliyor.value = true
  try {
    const duzenleme = Boolean(ekipmanForm.id)
    if (duzenleme) {
      await bakimAPI.ekipmanGuncelle(ekipmanForm.id, govde)
    } else {
      await bakimAPI.ekipmanOlustur(govde)
    }
    ekipmanFormGorunur.value = false
    toastBildirim.basarili(t(duzenleme ? 'bakim.ekipmanGuncellendi' : 'bakim.ekipmanOlusturuldu'))
    await Promise.allSettled([ekipmanlarYukle(), tumEkipmanlariYukle(), ozetYukle()])
  } catch (e) {
    ekipmanFormHata.genel = hataMetni(e, t('bakim.ekipmanKaydetHata'))
  } finally {
    ekipmanKaydediliyor.value = false
  }
}

const ekipmanSilOnayAc = (ekipman) => {
  onayAc({
    baslik: t('bakim.hurdayaAyir'),
    mesaj: t('bakim.hurdaOnay', { ad: ekipman.ad || ekipman.ekipmanKodu || '' }),
    onayLabel: t('bakim.hurdayaAyir'),
    tehlikeli: true,
    islem: async () => {
      try {
        await bakimAPI.ekipmanSil(ekipman.id)
      } catch (e) {
        throw new Error(hataMetni(e, t('bakim.hurdaHata')))
      }
      toastBildirim.basarili(t('bakim.hurdaYapildi'))
      await Promise.allSettled([ekipmanlarYukle(), tumEkipmanlariYukle(), ozetYukle()])
    }
  })
}

/* ------------------------- Emir listesi ------------------------- */
const emirler = ref([])
const emirYukleniyor = ref(false)
const emirHata = ref('')
const emirFiltre = reactive({ q: '', durum: '', tur: '' })
const emirSayfa = ref(0)
const emirToplamSayfa = ref(0)
let emirAramaZamanlayici = null

const emirlerYukle = async () => {
  emirYukleniyor.value = true
  emirHata.value = ''
  try {
    const params = { sayfa: emirSayfa.value, boyut: 20 }
    if (emirFiltre.q?.trim()) params.q = emirFiltre.q.trim()
    if (emirFiltre.durum) params.durum = emirFiltre.durum
    if (emirFiltre.tur) params.tur = emirFiltre.tur
    const res = await bakimAPI.emirler(params)
    const veri = res?.data || {}
    emirler.value = Array.isArray(veri.content) ? veri.content : []
    emirToplamSayfa.value = Number(veri.totalPages) || 0
  } catch (e) {
    emirHata.value = hataMetni(e, t('bakim.emirListHata'))
    emirler.value = []
    emirToplamSayfa.value = 0
  } finally {
    emirYukleniyor.value = false
  }
}

const emirFiltreDegisti = () => {
  emirSayfa.value = 0
  emirlerYukle()
}

const emirFiltreTemizle = () => {
  emirFiltre.q = ''
  emirFiltre.durum = ''
  emirFiltre.tur = ''
  emirSayfa.value = 0
  emirlerYukle()
}

const emirSayfaDegistir = (yeni) => {
  if (yeni < 0 || (emirToplamSayfa.value && yeni >= emirToplamSayfa.value)) return
  emirSayfa.value = yeni
  emirlerYukle()
}

watch(
  () => emirFiltre.q,
  () => {
    if (emirAramaZamanlayici) clearTimeout(emirAramaZamanlayici)
    emirAramaZamanlayici = setTimeout(() => {
      emirSayfa.value = 0
      emirlerYukle()
    }, 350)
  }
)

/* ------------------------- Emir form ------------------------- */
const emirFormGorunur = ref(false)
const emirKaydediliyor = ref(false)
const emirFormHata = reactive({ ekipmanId: '', baslik: '', genel: '' })

const bosEmirForm = () => ({
  ekipmanId: '',
  tur: 'PERIYODIK',
  baslik: '',
  aciklama: '',
  oncelik: 'NORMAL',
  planlananTarih: null,
  atananKullaniciId: null
})
const emirForm = reactive(bosEmirForm())

const emirYeniAc = async () => {
  Object.assign(emirForm, bosEmirForm())
  emirFormHata.ekipmanId = ''
  emirFormHata.baslik = ''
  emirFormHata.genel = ''
  emirFormGorunur.value = true
  kullanicilariYukle()
  if (!tumEkipmanlar.value.length) await tumEkipmanlariYukle()
}

const emirKaydet = async () => {
  if (emirKaydediliyor.value) return
  emirFormHata.ekipmanId = emirForm.ekipmanId ? '' : t('bakim.ekipmanZorunlu')
  emirFormHata.baslik = bosMetin(emirForm.baslik) ? '' : t('bakim.baslikZorunlu')
  emirFormHata.genel = ''
  if (emirFormHata.ekipmanId || emirFormHata.baslik) return
  const govde = {
    ekipmanId: emirForm.ekipmanId,
    tur: emirForm.tur || 'PERIYODIK',
    baslik: bosMetin(emirForm.baslik),
    aciklama: bosMetin(emirForm.aciklama) || null,
    oncelik: emirForm.oncelik || 'NORMAL',
    planlananTarih: tarihParam(emirForm.planlananTarih),
    atananKullaniciId: sayiVeyaNull(emirForm.atananKullaniciId)
  }
  emirKaydediliyor.value = true
  try {
    await bakimAPI.emirOlustur(govde)
    emirFormGorunur.value = false
    toastBildirim.basarili(t('bakim.emirOlusturuldu'))
    await Promise.allSettled([emirlerYukle(), ozetYukle()])
  } catch (e) {
    emirFormHata.genel = hataMetni(e, t('bakim.emirKaydetHata'))
  } finally {
    emirKaydediliyor.value = false
  }
}

/* ------------------------- Emir detay + durum + kalemler ------------------------- */
const emirDetay = reactive({ gorunur: false, yukleniyor: false, hata: '', emir: null, kalemler: [], ekipman: null })
const seciliEmirId = ref(null)

const emirDetayKalemler = computed(() =>
  Array.isArray(emirDetay.kalemler) ? emirDetay.kalemler : []
)

const kalemToplamHesapla = (kalem) => {
  if (kalem?.toplam != null && Number.isFinite(Number(kalem.toplam))) return Number(kalem.toplam)
  return (Number(kalem?.miktar) || 0) * (Number(kalem?.birimFiyat) || 0)
}

const emirDetayToplam = computed(() =>
  emirDetayKalemler.value.reduce((toplam, kalem) => toplam + kalemToplamHesapla(kalem), 0) ||
  (Number(emirDetay.emir?.maliyet) || 0)
)

const emirDetayUygula = (veri) => {
  if (!veri || typeof veri !== 'object') return
  if (veri.emir) emirDetay.emir = veri.emir
  if (Array.isArray(veri.kalemler)) emirDetay.kalemler = veri.kalemler
  if (veri.ekipman) emirDetay.ekipman = veri.ekipman
}

const emirDetayAc = async (id) => {
  seciliEmirId.value = id
  emirDetay.gorunur = true
  emirDetay.yukleniyor = true
  emirDetay.hata = ''
  emirDetay.emir = null
  emirDetay.kalemler = []
  emirDetay.ekipman = null
  kalemHata.value = ''
  try {
    const res = await bakimAPI.emir(id)
    emirDetayUygula(res?.data)
  } catch (e) {
    emirDetay.hata = hataMetni(e, t('bakim.emirDetayHata'))
  } finally {
    emirDetay.yukleniyor = false
  }
}

const emirDetayYenile = () => {
  if (seciliEmirId.value != null) emirDetayAc(seciliEmirId.value)
}

const emirGecisleri = (durum) => {
  const iptal = {
    durum: 'IPTAL',
    labelKey: 'bakim.aksiyonIptal',
    icon: 'pi pi-ban',
    tehlikeli: true,
    onay: true,
    onayKey: 'bakim.aksiyonIptalOnay'
  }
  const sozluk = {
    ACIK: [
      { durum: 'PLANLANDI', labelKey: 'bakim.aksiyonPlanla', icon: 'pi pi-calendar', onay: false },
      iptal
    ],
    PLANLANDI: [
      { durum: 'DEVAM_EDEN', labelKey: 'bakim.aksiyonBasla', icon: 'pi pi-play', onay: false },
      iptal
    ],
    DEVAM_EDEN: [
      {
        durum: 'TAMAMLANDI',
        labelKey: 'bakim.aksiyonTamamla',
        icon: 'pi pi-check-circle',
        onay: true,
        onayKey: 'bakim.aksiyonTamamlaOnay'
      }
    ]
  }
  return sozluk[durum] || []
}

const emirDurumAksiyon = (emir, gecis) => {
  const uygula = async () => {
    let res
    try {
      res = await bakimAPI.emirDurumGuncelle(emir.id, { durum: gecis.durum })
    } catch (e) {
      throw new Error(hataMetni(e, t('bakim.emirDurumAksiyonHata')))
    }
    if (res?.data?.emir) {
      emirDetayUygula(res.data)
    } else if (emirDetay.emir) {
      emirDetay.emir = { ...emirDetay.emir, durum: gecis.durum }
    }
    toastBildirim.basarili(t('bakim.emirDurumGuncellendi'))
    await Promise.allSettled([emirlerYukle(), ozetYukle()])
  }
  if (gecis.onay) {
    onayAc({
      baslik: t('bakim.onayBaslik'),
      mesaj: t(gecis.onayKey),
      onayLabel: t(gecis.labelKey),
      tehlikeli: gecis.tehlikeli === true,
      islem: uygula
    })
    return
  }
  uygula().catch((e) => toastBildirim.hata(e?.message || t('bakim.emirDurumAksiyonHata')))
}

const kalemForm = reactive({ tur: 'ISGUCU', aciklama: '', miktar: 1, birimFiyat: 0 })
const kalemKaydediliyor = ref(false)
const kalemHata = ref('')

const emirKalemEkle = async () => {
  if (kalemKaydediliyor.value || seciliEmirId.value == null) return
  kalemHata.value = ''
  const aciklama = bosMetin(kalemForm.aciklama)
  const miktar = Number(kalemForm.miktar)
  const birimFiyat = Number(kalemForm.birimFiyat)
  if (!aciklama) {
    kalemHata.value = t('bakim.kalemAciklamaZorunlu')
    return
  }
  if (!Number.isFinite(miktar) || miktar <= 0) {
    kalemHata.value = t('bakim.kalemMiktarZorunlu')
    return
  }
  if (!Number.isFinite(birimFiyat) || birimFiyat < 0 || kalemForm.birimFiyat === '' || kalemForm.birimFiyat === null) {
    kalemHata.value = t('bakim.kalemFiyatZorunlu')
    return
  }
  kalemKaydediliyor.value = true
  try {
    const res = await bakimAPI.emirKalemEkle(seciliEmirId.value, {
      tur: kalemForm.tur || 'ISGUCU',
      aciklama,
      miktar,
      birimFiyat
    })
    emirDetayUygula(res?.data)
    kalemForm.aciklama = ''
    kalemForm.miktar = 1
    kalemForm.birimFiyat = 0
    toastBildirim.basarili(t('bakim.kalemEklendi'))
    await Promise.allSettled([emirlerYukle(), ozetYukle()])
  } catch (e) {
    kalemHata.value = hataMetni(e, t('bakim.kalemEkleHata'))
  } finally {
    kalemKaydediliyor.value = false
  }
}

const emirKalemSilOnayAc = (kalem) => {
  const emirId = seciliEmirId.value
  onayAc({
    baslik: t('bakim.kalemSil'),
    mesaj: t('bakim.kalemSilOnay'),
    onayLabel: t('common.delete'),
    tehlikeli: true,
    islem: async () => {
      let res
      try {
        res = await bakimAPI.emirKalemSil(emirId, kalem.id)
      } catch (e) {
        throw new Error(hataMetni(e, t('bakim.kalemSilHata')))
      }
      emirDetayUygula(res?.data)
      toastBildirim.basarili(t('bakim.kalemSilindi'))
      await Promise.allSettled([emirlerYukle(), ozetYukle()])
    }
  })
}

/* ------------------------- Ariza listesi ------------------------- */
const arizalar = ref([])
const arizaYukleniyor = ref(false)
const arizaHata = ref('')
const arizaFiltre = reactive({ q: '', durum: '' })
const arizaSayfa = ref(0)
const arizaToplamSayfa = ref(0)
let arizaAramaZamanlayici = null

const arizalarYukle = async () => {
  arizaYukleniyor.value = true
  arizaHata.value = ''
  try {
    const params = { sayfa: arizaSayfa.value, boyut: 20 }
    if (arizaFiltre.q?.trim()) params.q = arizaFiltre.q.trim()
    if (arizaFiltre.durum) params.durum = arizaFiltre.durum
    const res = await bakimAPI.arizalar(params)
    const veri = res?.data || {}
    arizalar.value = Array.isArray(veri.content) ? veri.content : []
    arizaToplamSayfa.value = Number(veri.totalPages) || 0
  } catch (e) {
    arizaHata.value = hataMetni(e, t('bakim.arizaListHata'))
    arizalar.value = []
    arizaToplamSayfa.value = 0
  } finally {
    arizaYukleniyor.value = false
  }
}

const arizaFiltreDegisti = () => {
  arizaSayfa.value = 0
  arizalarYukle()
}

const arizaFiltreTemizle = () => {
  arizaFiltre.q = ''
  arizaFiltre.durum = ''
  arizaSayfa.value = 0
  arizalarYukle()
}

const arizaSayfaDegistir = (yeni) => {
  if (yeni < 0 || (arizaToplamSayfa.value && yeni >= arizaToplamSayfa.value)) return
  arizaSayfa.value = yeni
  arizalarYukle()
}

watch(
  () => arizaFiltre.q,
  () => {
    if (arizaAramaZamanlayici) clearTimeout(arizaAramaZamanlayici)
    arizaAramaZamanlayici = setTimeout(() => {
      arizaSayfa.value = 0
      arizalarYukle()
    }, 350)
  }
)

/* ------------------------- Ariza form ------------------------- */
const arizaFormGorunur = ref(false)
const arizaKaydediliyor = ref(false)
const arizaFormHata = reactive({ ekipmanId: '', baslik: '', genel: '' })

const bosArizaForm = () => ({
  ekipmanId: '',
  baslik: '',
  aciklama: '',
  oncelik: 'NORMAL',
  bildiren: '',
  atananKullaniciId: null
})
const arizaForm = reactive(bosArizaForm())

const arizaYeniAc = async () => {
  Object.assign(arizaForm, bosArizaForm())
  arizaFormHata.ekipmanId = ''
  arizaFormHata.baslik = ''
  arizaFormHata.genel = ''
  arizaFormGorunur.value = true
  kullanicilariYukle()
  if (!tumEkipmanlar.value.length) await tumEkipmanlariYukle()
}

const arizaKaydet = async () => {
  if (arizaKaydediliyor.value) return
  arizaFormHata.ekipmanId = arizaForm.ekipmanId ? '' : t('bakim.ekipmanZorunlu')
  arizaFormHata.baslik = bosMetin(arizaForm.baslik) ? '' : t('bakim.baslikZorunlu')
  arizaFormHata.genel = ''
  if (arizaFormHata.ekipmanId || arizaFormHata.baslik) return
  const govde = {
    ekipmanId: arizaForm.ekipmanId,
    baslik: bosMetin(arizaForm.baslik),
    aciklama: bosMetin(arizaForm.aciklama) || null,
    oncelik: arizaForm.oncelik || 'NORMAL',
    bildiren: bosMetin(arizaForm.bildiren) || null,
    atananKullaniciId: sayiVeyaNull(arizaForm.atananKullaniciId)
  }
  arizaKaydediliyor.value = true
  try {
    await bakimAPI.arizaOlustur(govde)
    arizaFormGorunur.value = false
    toastBildirim.basarili(t('bakim.arizaOlusturuldu'))
    await Promise.allSettled([arizalarYukle(), ozetYukle()])
  } catch (e) {
    arizaFormHata.genel = hataMetni(e, t('bakim.arizaKaydetHata'))
  } finally {
    arizaKaydediliyor.value = false
  }
}

/* ------------------------- Ariza detay + durum ------------------------- */
const arizaDetay = reactive({ gorunur: false, yukleniyor: false, hata: '', ariza: null, ekipman: null, bakimEmri: null })
const seciliArizaId = ref(null)
const arizaCozum = ref('')
const arizaCozumHata = ref('')
const arizaEmirOlusturuluyor = ref(false)

const arizaDetayAc = async (id) => {
  seciliArizaId.value = id
  arizaDetay.gorunur = true
  arizaDetay.yukleniyor = true
  arizaDetay.hata = ''
  arizaDetay.ariza = null
  arizaDetay.ekipman = null
  arizaDetay.bakimEmri = null
  arizaCozum.value = ''
  arizaCozumHata.value = ''
  try {
    const res = await bakimAPI.ariza(id)
    const veri = res?.data || {}
    arizaDetay.ariza = veri.ariza || veri
    arizaDetay.ekipman = veri.ekipman || null
    arizaDetay.bakimEmri = veri.bakimEmri || null
    arizaCozum.value = arizaDetay.ariza?.cozum || ''
  } catch (e) {
    arizaDetay.hata = hataMetni(e, t('bakim.arizaDetayHata'))
  } finally {
    arizaDetay.yukleniyor = false
  }
}

const arizaDetayYenile = () => {
  if (seciliArizaId.value != null) arizaDetayAc(seciliArizaId.value)
}

const arizaGecisleri = (durum) => {
  const iptal = {
    durum: 'IPTAL',
    labelKey: 'bakim.aksiyonIptal',
    icon: 'pi pi-ban',
    tehlikeli: true,
    onay: true,
    onayKey: 'bakim.aksiyonIptalOnay'
  }
  const cozuldu = {
    durum: 'COZULDU',
    labelKey: 'bakim.aksiyonCozuldu',
    icon: 'pi pi-check-circle',
    cozumGerekli: true,
    onay: false
  }
  const sozluk = {
    ACIK: [
      { durum: 'BAKIMDA', labelKey: 'bakim.aksiyonBakimaAl', icon: 'pi pi-wrench', onay: false },
      cozuldu,
      iptal
    ],
    BAKIMDA: [cozuldu, iptal]
  }
  return sozluk[durum] || []
}

const arizaDurumAksiyon = (ariza, gecis) => {
  if (gecis.cozumGerekli && !bosMetin(arizaCozum.value)) {
    arizaCozumHata.value = t('bakim.cozumZorunlu')
    toastBildirim.uyari(t('bakim.cozumZorunlu'))
    return
  }
  arizaCozumHata.value = ''
  const uygula = async () => {
    const govde = { durum: gecis.durum }
    if (gecis.cozumGerekli) govde.cozum = bosMetin(arizaCozum.value)
    let res
    try {
      res = await bakimAPI.arizaDurumGuncelle(ariza.id, govde)
    } catch (e) {
      throw new Error(hataMetni(e, t('bakim.arizaDurumAksiyonHata')))
    }
    const veri = res?.data
    if (veri?.ariza) {
      arizaDetay.ariza = veri.ariza
      if (veri.ekipman) arizaDetay.ekipman = veri.ekipman
      if (veri.bakimEmri !== undefined) arizaDetay.bakimEmri = veri.bakimEmri
    } else if (arizaDetay.ariza) {
      arizaDetay.ariza = {
        ...arizaDetay.ariza,
        durum: gecis.durum,
        ...(govde.cozum ? { cozum: govde.cozum } : {})
      }
    }
    toastBildirim.basarili(t('bakim.arizaDurumGuncellendi'))
    await Promise.allSettled([arizalarYukle(), ozetYukle()])
  }
  if (gecis.onay) {
    onayAc({
      baslik: t('bakim.onayBaslik'),
      mesaj: t(gecis.onayKey),
      onayLabel: t(gecis.labelKey),
      tehlikeli: gecis.tehlikeli === true,
      islem: uygula
    })
    return
  }
  uygula().catch((e) => toastBildirim.hata(e?.message || t('bakim.arizaDurumAksiyonHata')))
}

const arizaBakimEmriOlustur = async () => {
  if (arizaEmirOlusturuluyor.value || seciliArizaId.value == null) return
  arizaEmirOlusturuluyor.value = true
  try {
    const res = await bakimAPI.arizaBakimEmriOlustur(seciliArizaId.value)
    const veri = res?.data || {}
    const emirId = veri.emirId ?? null
    const emirNo = veri.emirNo || '-'
    arizaDetay.bakimEmri = { id: emirId, emirNo }
    if (arizaDetay.ariza) arizaDetay.ariza = { ...arizaDetay.ariza, bakimEmriId: emirId }
    toastBildirim.basarili(t('bakim.bakimEmriOlusturuldu', { emirNo }))
    await Promise.allSettled([arizalarYukle(), emirlerYukle(), ozetYukle()])
  } catch (e) {
    toastBildirim.hata(hataMetni(e, t('bakim.bakimEmriOlusturmaHata')))
  } finally {
    arizaEmirOlusturuluyor.value = false
  }
}

onMounted(() => {
  ozetYukle()
  ekipmanlarYukle()
  kullanicilariYukle()
  tumEkipmanlariYukle()
})

onUnmounted(() => {
  if (ekipmanAramaZamanlayici) clearTimeout(ekipmanAramaZamanlayici)
  if (emirAramaZamanlayici) clearTimeout(emirAramaZamanlayici)
  if (arizaAramaZamanlayici) clearTimeout(arizaAramaZamanlayici)
})
</script>

<style scoped>
.bk-sayfa {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
  min-width: 0;
}
.bk-sekmeler {
  display: flex;
  gap: var(--space-1);
  border-bottom: 1px solid var(--border);
  overflow-x: auto;
}
.bk-sekme {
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
.bk-sekme:hover {
  color: var(--text-primary);
}
.bk-sekme--aktif {
  color: var(--accent-text);
  border-bottom-color: var(--accent);
  font-weight: var(--weight-semibold);
}
.bk-sekme:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.bk-panel {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  min-width: 0;
}
.bk-kpi-grid {
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  gap: var(--space-3);
}
.bk-filtreler {
  display: grid;
  grid-template-columns: minmax(200px, 1fr) minmax(160px, 220px) auto;
  gap: var(--space-3);
  align-items: end;
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
}
.bk-filtreler--uc {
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
.bk-hata {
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
.bk-hata span {
  flex: 1 1 200px;
  min-width: 0;
  overflow-wrap: anywhere;
}
.bk-iskelet {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.bk-liste {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.bk-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
  min-width: 0;
}
.bk-kart-ust {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.bk-kart-baslik {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
}
.bk-no {
  font-size: var(--font-xs);
  font-weight: var(--weight-bold);
  color: var(--accent-text);
  font-variant-numeric: tabular-nums;
}
.bk-ad {
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.bk-etiketler {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  flex-wrap: wrap;
}
.bk-kart-meta {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-wrap: wrap;
  font-size: var(--font-xs);
  color: var(--text-secondary);
}
.bk-meta {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  min-width: 0;
  overflow-wrap: anywhere;
}
.bk-meta i {
  color: var(--text-muted);
}
.bk-meta--gecikmis {
  color: var(--danger-text);
  font-weight: var(--weight-semibold);
}
.bk-kart-aksiyonlar {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
  padding-top: var(--space-2);
  border-top: 1px solid var(--border);
}
.bk-sayfalama {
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
.bk-tablo-alan {
  overflow-x: auto;
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
}
.bk-tablo {
  width: 100%;
  border-collapse: collapse;
  font-size: var(--font-sm);
}
.bk-tablo th,
.bk-tablo td {
  padding: var(--space-2) var(--space-3);
  border-bottom: 1px solid var(--border);
  text-align: left;
  vertical-align: middle;
}
.bk-tablo tbody tr:last-child > td {
  border-bottom: 0;
}
.bk-tablo thead th {
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  color: var(--text-muted);
  white-space: nowrap;
}
.bk-tablo tfoot td {
  border-bottom: 0;
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
}
.bk-sayi {
  text-align: right;
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}
.bk-durum {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-4);
  color: var(--text-secondary);
  font-size: var(--font-sm);
}
.bk-detay-ust {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.bk-durum-aksiyonlar {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
}
.bk-bolum-baslik {
  margin: var(--space-3) 0 0;
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.bk-detay-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-3);
  margin: 0;
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
}
.bk-detay-alan {
  min-width: 0;
}
.bk-detay-alan--genis {
  grid-column: 1 / -1;
}
.bk-detay-alan dt {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.bk-detay-alan dd {
  margin: var(--space-1) 0 0;
  font-size: var(--font-sm);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.bk-detay-icerik {
  margin: var(--space-1) 0 0;
  white-space: pre-wrap;
  line-height: 1.5;
  font-size: var(--font-sm);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.bk-kalem-form {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: var(--space-3);
  align-items: end;
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
}
.bk-kalem-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
}
.bk-kalem-alan--genis {
  grid-column: span 2;
}
.bk-kalem-alan--buton {
  align-self: end;
}
.bk-kalem-hata {
  grid-column: 1 / -1;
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
  .bk-kpi-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
  .bk-kalem-form {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}
@media (max-width: 900px) {
  .bk-filtreler,
  .bk-filtreler--uc {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
@media (max-width: 640px) {
  .bk-kpi-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .bk-filtreler,
  .bk-filtreler--uc {
    grid-template-columns: 1fr;
  }
  .bk-filtreler .filtre-alan--temizle {
    justify-self: start;
  }
  .form-iki-kolon,
  .bk-detay-grid {
    grid-template-columns: 1fr;
  }
  .bk-kalem-form {
    grid-template-columns: 1fr;
  }
  .bk-kalem-alan--genis {
    grid-column: auto;
  }
  .bk-kart-aksiyonlar :deep(.p-button),
  .bk-durum-aksiyonlar :deep(.p-button) {
    min-height: var(--dokunma-hedef);
  }
}
@media (prefers-reduced-motion: reduce) {
  .bk-sekme {
    transition: none;
  }
}
</style>
