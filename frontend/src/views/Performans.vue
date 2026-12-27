<template>
  <div class="pf-sayfa">
    <PageHeader
      :title="t('performans.title')"
      :description="t('performans.subtitle')"
      icon="pi pi-trophy"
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
      class="pf-sekmeler"
      role="tablist"
      :aria-label="t('performans.title')"
    >
      <button
        v-for="sekme in sekmeler"
        :id="`performans-tab-${sekme.id}`"
        :key="sekme.id"
        type="button"
        role="tab"
        class="pf-sekme"
        :class="{ 'pf-sekme--aktif': aktifSekme === sekme.id }"
        :aria-selected="aktifSekme === sekme.id ? 'true' : 'false'"
        :aria-controls="`performans-panel-${sekme.id}`"
        :tabindex="aktifSekme === sekme.id ? 0 : -1"
        :data-test="`performans-tab-${sekme.id}`"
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
      class="pf-hata"
      role="alert"
      data-test="performans-ozet-hata"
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
      class="pf-kpi-grid"
      aria-hidden="true"
      data-test="performans-kpi-iskelet"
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
      class="pf-kpi-grid"
      data-test="performans-kpi"
    >
      <KpiKart
        :baslik="t('performans.kpiSablon')"
        :deger="ozet?.sablonSayisi ?? 0"
        icon="pi pi-list-check"
        ton="vurgu"
        :para-birimi="false"
        data-test="kpi-sablon"
      />
      <KpiKart
        :baslik="t('performans.kpiDonem')"
        :deger="ozet?.donemSayisi ?? 0"
        icon="pi pi-calendar"
        ton="bilgi"
        :para-birimi="false"
        data-test="kpi-donem"
      />
      <KpiKart
        :baslik="t('performans.kpiAcikDonem')"
        :deger="ozet?.acikDonem ?? 0"
        icon="pi pi-calendar-plus"
        ton="uyari"
        :para-birimi="false"
        data-test="kpi-acik-donem"
      />
      <KpiKart
        :baslik="t('performans.kpiDegerlendirme')"
        :deger="ozet?.degerlendirmeSayisi ?? 0"
        icon="pi pi-clipboard"
        ton="bilgi"
        :para-birimi="false"
        data-test="kpi-degerlendirme"
      />
      <KpiKart
        :baslik="t('performans.kpiTamamlanan')"
        :deger="ozet?.tamamlananDegerlendirme ?? 0"
        icon="pi pi-check-circle"
        ton="basari"
        :para-birimi="false"
        data-test="kpi-tamamlanan"
      />
      <KpiKart
        :baslik="t('performans.kpiOrtalamaPuan')"
        :deger="ozet?.ortalamaPuan ?? 0"
        icon="pi pi-star-fill"
        ton="vurgu"
        :para-birimi="false"
        data-test="kpi-ortalama-puan"
      >
        <template #deger>
          {{ ozet?.ortalamaPuan == null ? '—' : formatSayi(ozet.ortalamaPuan, { minimumFractionDigits: 1, maximumFractionDigits: 2 }) }}
        </template>
      </KpiKart>
    </div>

    <!-- ================= SABLONLAR ================= -->
    <section
      v-if="aktifSekme === 'sablonlar'"
      id="performans-panel-sablonlar"
      class="pf-panel"
      role="tabpanel"
      aria-labelledby="performans-tab-sablonlar"
    >
      <div class="pf-filtreler pf-filtreler--tek">
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="sablon-filtre-arama"
          >{{ t('performans.filtreAra') }}</label>
          <span class="filtre-girdi">
            <i
              class="pi pi-search"
              aria-hidden="true"
            />
            <InputText
              id="sablon-filtre-arama"
              v-model="sablonFiltre.q"
              class="w-full"
              :placeholder="t('performans.sablonAraPlaceholder')"
              data-test="sablon-filtre-arama"
            />
          </span>
        </div>
        <div class="filtre-alan filtre-alan--temizle">
          <Button
            :label="t('performans.filtreTemizle')"
            icon="pi pi-filter-slash"
            text
            size="small"
            data-test="sablon-filtre-temizle"
            @click="sablonFiltreTemizle"
          />
        </div>
      </div>

      <div
        v-if="sablonHata"
        class="pf-hata"
        role="alert"
        data-test="sablon-list-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ sablonHata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="sablonlarYukle"
        />
      </div>
      <div
        v-else-if="sablonYukleniyor && !sablonlar.length"
        class="pf-iskelet"
        aria-hidden="true"
      >
        <SkeletonLoader
          v-for="i in 3"
          :key="i"
          :count="1"
          height="92px"
        />
      </div>
      <EmptyState
        v-else-if="!sablonlar.length"
        yuzey
        icon="pi pi-list-check"
        :message="t('performans.sablonListeBos')"
        :sub-message="t('performans.sablonListeBosAlt')"
        data-test="sablon-liste-bos"
      />
      <template v-else>
        <ul
          class="pf-liste"
          data-test="sablon-listesi"
        >
          <li
            v-for="sablon in sablonlar"
            :key="sablon.id"
            class="pf-kart"
            :data-test="`sablon-satir-${sablon.id}`"
          >
            <div class="pf-kart-ust">
              <div class="pf-kart-baslik">
                <strong class="pf-ad">{{ sablon.ad || '-' }}</strong>
                <span
                  v-if="sablon.aciklama"
                  class="pf-aciklama"
                >{{ sablon.aciklama }}</span>
              </div>
              <div class="pf-etiketler">
                <Tag
                  v-if="sablon.donemTipi"
                  :value="donemTipiEtiketi(sablon.donemTipi)"
                  severity="info"
                />
                <Tag
                  v-if="sablon.durum"
                  :value="sablonDurumEtiketi(sablon.durum)"
                  :severity="sablonDurumSeverity(sablon.durum)"
                />
              </div>
            </div>
            <div class="pf-kart-meta">
              <span class="pf-meta">
                <i
                  class="pi pi-list"
                  aria-hidden="true"
                />
                {{ t('performans.kriterSayisi', { sayi: sablon.kriterSayisi ?? 0 }) }}
              </span>
              <span
                v-if="sablon.olusturmaTarihi"
                class="pf-meta"
              >
                <i
                  class="pi pi-calendar"
                  aria-hidden="true"
                />
                {{ formatTarih(sablon.olusturmaTarihi) }}
              </span>
            </div>
            <div class="pf-kart-aksiyonlar">
              <Button
                :label="t('performans.detay')"
                icon="pi pi-eye"
                size="small"
                outlined
                :data-test="`sablon-detay-${sablon.id}`"
                @click="sablonDetayAc(sablon.id)"
              />
              <Button
                v-if="yazabilir"
                :label="t('common.edit')"
                icon="pi pi-pencil"
                size="small"
                outlined
                :data-test="`sablon-duzenle-${sablon.id}`"
                @click="sablonDuzenleAc(sablon)"
              />
              <Button
                v-if="yazabilir"
                :label="t('common.delete')"
                icon="pi pi-trash"
                size="small"
                text
                severity="danger"
                :data-test="`sablon-sil-${sablon.id}`"
                @click="sablonSilOnayAc(sablon)"
              />
            </div>
          </li>
        </ul>
        <div
          v-if="sablonToplamSayfa > 1"
          class="pf-sayfalama"
          data-test="sablon-sayfalama"
        >
          <Button
            icon="pi pi-chevron-left"
            :aria-label="t('performans.sayfaOnceki')"
            outlined
            size="small"
            :disabled="sablonSayfa <= 0"
            data-test="sablon-sayfa-onceki"
            @click="sablonSayfaDegistir(sablonSayfa - 1)"
          />
          <span class="sayfa-bilgi">
            {{ t('performans.sayfaBilgi', { sayfa: sablonSayfa + 1, toplam: sablonToplamSayfa }) }}
          </span>
          <Button
            icon="pi pi-chevron-right"
            :aria-label="t('performans.sayfaSonraki')"
            outlined
            size="small"
            :disabled="sablonSayfa + 1 >= sablonToplamSayfa"
            data-test="sablon-sayfa-sonraki"
            @click="sablonSayfaDegistir(sablonSayfa + 1)"
          />
        </div>
      </template>
    </section>

    <!-- ================= DONEMLER ================= -->
    <section
      v-else-if="aktifSekme === 'donemler'"
      id="performans-panel-donemler"
      class="pf-panel"
      role="tabpanel"
      aria-labelledby="performans-tab-donemler"
    >
      <div class="pf-filtreler pf-filtreler--iki">
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="donem-filtre-arama"
          >{{ t('performans.filtreAra') }}</label>
          <span class="filtre-girdi">
            <i
              class="pi pi-search"
              aria-hidden="true"
            />
            <InputText
              id="donem-filtre-arama"
              v-model="donemFiltre.q"
              class="w-full"
              :placeholder="t('performans.donemAraPlaceholder')"
              data-test="donem-filtre-arama"
            />
          </span>
        </div>
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="donem-filtre-durum"
          >{{ t('performans.durum') }}</label>
          <Select
            v-model="donemFiltre.durum"
            input-id="donem-filtre-durum"
            :aria-label="t('performans.durum')"
            :options="donemDurumFiltreSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            data-test="donem-filtre-durum"
            @change="donemFiltreDegisti"
          />
        </div>
        <div class="filtre-alan filtre-alan--temizle">
          <Button
            :label="t('performans.filtreTemizle')"
            icon="pi pi-filter-slash"
            text
            size="small"
            data-test="donem-filtre-temizle"
            @click="donemFiltreTemizle"
          />
        </div>
      </div>

      <div
        v-if="donemHata"
        class="pf-hata"
        role="alert"
        data-test="donem-list-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ donemHata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="donemlerYukle"
        />
      </div>
      <div
        v-else-if="donemYukleniyor && !donemler.length"
        class="pf-iskelet"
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
        v-else-if="!donemler.length"
        yuzey
        icon="pi pi-calendar"
        :message="t('performans.donemListeBos')"
        :sub-message="t('performans.donemListeBosAlt')"
        data-test="donem-liste-bos"
      />
      <template v-else>
        <ul
          class="pf-liste"
          data-test="donem-listesi"
        >
          <li
            v-for="donem in donemler"
            :key="donem.id"
            class="pf-kart"
            :data-test="`donem-satir-${donem.id}`"
          >
            <div class="pf-kart-ust">
              <div class="pf-kart-baslik">
                <span class="pf-no">{{ donem.donemNo || '-' }}</span>
                <strong class="pf-ad">{{ donem.ad || '-' }}</strong>
              </div>
              <div class="pf-etiketler">
                <Tag
                  :value="donemDurumEtiketi(donem.durum)"
                  :severity="donemDurumSeverity(donem.durum)"
                />
              </div>
            </div>
            <div class="pf-kart-meta">
              <span
                v-if="donem.sablonAd"
                class="pf-meta"
              >
                <i
                  class="pi pi-list-check"
                  aria-hidden="true"
                />
                {{ donem.sablonAd }}
              </span>
              <span class="pf-meta">
                <i
                  class="pi pi-calendar"
                  aria-hidden="true"
                />
                {{ formatTarih(donem.baslangicTarihi) }} – {{ formatTarih(donem.bitisTarihi) }}
              </span>
              <span class="pf-meta">
                <i
                  class="pi pi-clipboard"
                  aria-hidden="true"
                />
                {{ t('performans.donemDegerlendirmeSayisi', {
                  tamamlanan: donem.tamamlananSayisi ?? 0,
                  toplam: donem.degerlendirmeSayisi ?? 0
                }) }}
              </span>
            </div>
            <div class="pf-kart-aksiyonlar">
              <Button
                :label="t('performans.detay')"
                icon="pi pi-eye"
                size="small"
                outlined
                :data-test="`donem-detay-${donem.id}`"
                @click="donemDetayAc(donem.id)"
              />
              <Button
                v-if="yazabilir && donem.durum === 'TASLAK'"
                :label="t('common.edit')"
                icon="pi pi-pencil"
                size="small"
                outlined
                :data-test="`donem-duzenle-${donem.id}`"
                @click="donemDuzenleAc(donem)"
              />
              <Button
                v-if="yazabilir && donem.durum === 'TASLAK'"
                :label="t('performans.ac')"
                icon="pi pi-lock-open"
                size="small"
                outlined
                :data-test="`donem-ac-${donem.id}`"
                @click="donemDurumAksiyon(donem, 'ACIK')"
              />
              <Button
                v-if="yazabilir && donem.durum === 'ACIK'"
                :label="t('performans.kapat')"
                icon="pi pi-lock"
                size="small"
                outlined
                :data-test="`donem-kapat-${donem.id}`"
                @click="donemDurumOnayla(donem, 'KAPALI')"
              />
              <Button
                v-if="yazabilir && donem.durum === 'TASLAK'"
                :label="t('performans.iptalEt')"
                icon="pi pi-ban"
                size="small"
                text
                severity="danger"
                :data-test="`donem-iptal-${donem.id}`"
                @click="donemDurumOnayla(donem, 'IPTAL')"
              />
              <Button
                v-if="yazabilir"
                :label="t('common.delete')"
                icon="pi pi-trash"
                size="small"
                text
                severity="danger"
                :data-test="`donem-sil-${donem.id}`"
                @click="donemSilOnayAc(donem)"
              />
            </div>
          </li>
        </ul>
        <div
          v-if="donemToplamSayfa > 1"
          class="pf-sayfalama"
          data-test="donem-sayfalama"
        >
          <Button
            icon="pi pi-chevron-left"
            :aria-label="t('performans.sayfaOnceki')"
            outlined
            size="small"
            :disabled="donemSayfa <= 0"
            data-test="donem-sayfa-onceki"
            @click="donemSayfaDegistir(donemSayfa - 1)"
          />
          <span class="sayfa-bilgi">
            {{ t('performans.sayfaBilgi', { sayfa: donemSayfa + 1, toplam: donemToplamSayfa }) }}
          </span>
          <Button
            icon="pi pi-chevron-right"
            :aria-label="t('performans.sayfaSonraki')"
            outlined
            size="small"
            :disabled="donemSayfa + 1 >= donemToplamSayfa"
            data-test="donem-sayfa-sonraki"
            @click="donemSayfaDegistir(donemSayfa + 1)"
          />
        </div>
      </template>
    </section>

    <!-- ================= HEDEFLER ================= -->
    <section
      v-else
      id="performans-panel-hedefler"
      class="pf-panel"
      role="tabpanel"
      aria-labelledby="performans-tab-hedefler"
    >
      <div class="pf-filtreler pf-filtreler--dort">
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="hedef-filtre-arama"
          >{{ t('performans.filtreAra') }}</label>
          <span class="filtre-girdi">
            <i
              class="pi pi-search"
              aria-hidden="true"
            />
            <InputText
              id="hedef-filtre-arama"
              v-model="hedefFiltre.q"
              class="w-full"
              :placeholder="t('performans.hedefAraPlaceholder')"
              data-test="hedef-filtre-arama"
            />
          </span>
        </div>
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="hedef-filtre-personel"
          >{{ t('performans.personel') }}</label>
          <Select
            v-model="hedefFiltre.personelId"
            input-id="hedef-filtre-personel"
            :aria-label="t('performans.personel')"
            :options="personelFiltreSecenekleri"
            option-label="label"
            option-value="value"
            filter
            class="w-full"
            data-test="hedef-filtre-personel"
            @filter="personelAra"
            @change="hedefFiltreDegisti"
          />
        </div>
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="hedef-filtre-donem"
          >{{ t('performans.donem') }}</label>
          <Select
            v-model="hedefFiltre.donemId"
            input-id="hedef-filtre-donem"
            :aria-label="t('performans.donem')"
            :options="donemFiltreSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            data-test="hedef-filtre-donem"
            @change="hedefFiltreDegisti"
          />
        </div>
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="hedef-filtre-durum"
          >{{ t('performans.durum') }}</label>
          <Select
            v-model="hedefFiltre.durum"
            input-id="hedef-filtre-durum"
            :aria-label="t('performans.durum')"
            :options="hedefDurumFiltreSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            data-test="hedef-filtre-durum"
            @change="hedefFiltreDegisti"
          />
        </div>
        <div class="filtre-alan filtre-alan--temizle">
          <Button
            :label="t('performans.filtreTemizle')"
            icon="pi pi-filter-slash"
            text
            size="small"
            data-test="hedef-filtre-temizle"
            @click="hedefFiltreTemizle"
          />
        </div>
      </div>

      <div
        v-if="hedefHata"
        class="pf-hata"
        role="alert"
        data-test="hedef-list-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ hedefHata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="hedeflerYukle"
        />
      </div>
      <div
        v-else-if="hedefYukleniyor && !hedefler.length"
        class="pf-iskelet"
        aria-hidden="true"
      >
        <SkeletonLoader
          v-for="i in 3"
          :key="i"
          :count="1"
          height="80px"
        />
      </div>
      <EmptyState
        v-else-if="!hedefler.length"
        yuzey
        icon="pi pi-flag"
        :message="t('performans.hedefListeBos')"
        :sub-message="t('performans.hedefListeBosAlt')"
        data-test="hedef-liste-bos"
      />
      <template v-else>
        <div class="pf-tablo-alan">
          <table
            class="pf-tablo"
            data-test="hedef-listesi"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('performans.personel') }}
                </th>
                <th scope="col">
                  {{ t('performans.baslik') }}
                </th>
                <th scope="col">
                  {{ t('performans.hedefDeger') }}
                </th>
                <th scope="col">
                  {{ t('performans.ilerleme') }}
                </th>
                <th scope="col">
                  {{ t('performans.donem') }}
                </th>
                <th scope="col">
                  {{ t('performans.durum') }}
                </th>
                <th scope="col">
                  {{ t('common.actions') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="hedef in hedefler"
                :key="hedef.id"
                :data-test="`hedef-satir-${hedef.id}`"
              >
                <td>{{ hedef.personelAd || '-' }}</td>
                <td>
                  <span class="pf-hucre-ana">{{ hedef.baslik || '-' }}</span>
                  <span
                    v-if="hedef.baslangicTarihi || hedef.bitisTarihi"
                    class="pf-hucre-alt"
                  >{{ formatTarih(hedef.baslangicTarihi) }} – {{ formatTarih(hedef.bitisTarihi) }}</span>
                </td>
                <td class="pf-sayi">
                  {{ hedefDegeriMetni(hedef) }}
                </td>
                <td>
                  <div
                    class="pf-ilerleme"
                    :data-test="`hedef-ilerleme-${hedef.id}`"
                  >
                    <div
                      class="pf-ilerleme-bar"
                      role="progressbar"
                      :aria-valuenow="Math.round(Math.min(100, Math.max(0, Number(hedef.ilerlemeYuzde) || 0)))"
                      aria-valuemin="0"
                      aria-valuemax="100"
                      :aria-label="t('performans.ilerleme')"
                    >
                      <span
                        class="pf-ilerleme-dolgu"
                        :style="{ width: `${Math.min(100, Math.max(0, Number(hedef.ilerlemeYuzde) || 0))}%` }"
                      />
                    </div>
                    <span class="pf-ilerleme-yuzde">{{ formatYuzde(hedef.ilerlemeYuzde ?? 0) }}</span>
                  </div>
                </td>
                <td>{{ hedef.donemAd || '-' }}</td>
                <td>
                  <Tag
                    :value="hedefDurumEtiketi(hedef.durum)"
                    :severity="hedefDurumSeverity(hedef.durum)"
                  />
                </td>
                <td>
                  <div class="pf-satir-aksiyon">
                    <Button
                      v-if="yazabilir"
                      :label="t('common.edit')"
                      icon="pi pi-pencil"
                      size="small"
                      outlined
                      :data-test="`hedef-duzenle-${hedef.id}`"
                      @click="hedefDuzenleAc(hedef)"
                    />
                    <Button
                      v-if="yazabilir && hedef.durum === 'ACIK'"
                      :label="t('performans.tamamla')"
                      icon="pi pi-check"
                      size="small"
                      outlined
                      :data-test="`hedef-tamamla-${hedef.id}`"
                      @click="hedefDurumAksiyon(hedef, 'TAMAMLANDI')"
                    />
                    <Button
                      v-if="yazabilir && hedef.durum === 'ACIK'"
                      :label="t('performans.iptalEt')"
                      icon="pi pi-ban"
                      size="small"
                      text
                      severity="danger"
                      :data-test="`hedef-iptal-${hedef.id}`"
                      @click="hedefDurumOnayla(hedef, 'IPTAL')"
                    />
                    <Button
                      v-if="yazabilir && hedef.durum !== 'ACIK'"
                      :label="t('performans.yenidenAc')"
                      icon="pi pi-undo"
                      size="small"
                      outlined
                      :data-test="`hedef-yeniden-ac-${hedef.id}`"
                      @click="hedefDurumAksiyon(hedef, 'ACIK')"
                    />
                    <Button
                      v-if="yazabilir"
                      :label="t('common.delete')"
                      icon="pi pi-trash"
                      size="small"
                      text
                      severity="danger"
                      :data-test="`hedef-sil-${hedef.id}`"
                      @click="hedefSilOnayAc(hedef)"
                    />
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
        <div
          v-if="hedefToplamSayfa > 1"
          class="pf-sayfalama"
          data-test="hedef-sayfalama"
        >
          <Button
            icon="pi pi-chevron-left"
            :aria-label="t('performans.sayfaOnceki')"
            outlined
            size="small"
            :disabled="hedefSayfa <= 0"
            data-test="hedef-sayfa-onceki"
            @click="hedefSayfaDegistir(hedefSayfa - 1)"
          />
          <span class="sayfa-bilgi">
            {{ t('performans.sayfaBilgi', { sayfa: hedefSayfa + 1, toplam: hedefToplamSayfa }) }}
          </span>
          <Button
            icon="pi pi-chevron-right"
            :aria-label="t('performans.sayfaSonraki')"
            outlined
            size="small"
            :disabled="hedefSayfa + 1 >= hedefToplamSayfa"
            data-test="hedef-sayfa-sonraki"
            @click="hedefSayfaDegistir(hedefSayfa + 1)"
          />
        </div>
      </template>
    </section>

    <!-- ================= SABLON DETAY ================= -->
    <AppDialog
      v-model:visible="sablonDetay.gorunur"
      :header="t('performans.sablonDetayBaslik')"
      size="lg"
      data-test="sablon-detay-dialog"
    >
      <div
        v-if="sablonDetay.yukleniyor"
        class="pf-durum"
        role="status"
        aria-live="polite"
      >
        <i
          class="pi pi-spin pi-spinner"
          aria-hidden="true"
        />
        <span>{{ t('performans.sablonDetayYukleniyor') }}</span>
      </div>
      <div
        v-else-if="sablonDetay.hata"
        class="pf-hata"
        role="alert"
        data-test="sablon-detay-hata"
      >
        <span>{{ sablonDetay.hata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="sablonDetayYenile"
        />
      </div>
      <template v-else-if="sablonDetay.sablon">
        <h3 class="pf-bolum-baslik">
          {{ sablonDetay.sablon.ad || '-' }}
        </h3>
        <dl class="pf-detay-grid">
          <div class="pf-detay-alan">
            <dt>{{ t('performans.donemTipi') }}</dt>
            <dd>{{ donemTipiEtiketi(sablonDetay.sablon.donemTipi) }}</dd>
          </div>
          <div class="pf-detay-alan">
            <dt>{{ t('performans.durum') }}</dt>
            <dd>{{ sablonDurumEtiketi(sablonDetay.sablon.durum) }}</dd>
          </div>
          <div
            v-if="sablonDetay.sablon.aciklama"
            class="pf-detay-alan pf-detay-alan--genis"
          >
            <dt>{{ t('common.description') }}</dt>
            <dd class="pf-detay-icerik">
              {{ sablonDetay.sablon.aciklama }}
            </dd>
          </div>
        </dl>
        <h3 class="pf-bolum-baslik">
          {{ t('performans.kriterler') }}
        </h3>
        <div class="pf-tablo-alan">
          <table
            class="pf-tablo"
            data-test="sablon-kriterler"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('performans.sira') }}
                </th>
                <th scope="col">
                  {{ t('performans.kriterAd') }}
                </th>
                <th
                  scope="col"
                  class="pf-sayi"
                >
                  {{ t('performans.agirlik') }}
                </th>
                <th scope="col">
                  {{ t('performans.hedefAciklama') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="(kriter, i) in sablonDetay.kriterler"
                :key="kriter.id ?? i"
              >
                <td>{{ kriter.sira ?? i + 1 }}</td>
                <td>
                  <span class="pf-hucre-ana">{{ kriter.ad || '-' }}</span>
                  <span
                    v-if="kriter.aciklama"
                    class="pf-hucre-alt"
                  >{{ kriter.aciklama }}</span>
                </td>
                <td class="pf-sayi">
                  {{ formatYuzde(kriter.agirlik ?? 0) }}
                </td>
                <td>{{ kriter.hedefAciklama || '-' }}</td>
              </tr>
              <tr v-if="!sablonDetay.kriterler.length">
                <td colspan="4">
                  {{ t('performans.kriterYok') }}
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
          data-test="sablon-detay-kapat"
          @click="sablonDetay.gorunur = false"
        />
      </template>
    </AppDialog>

    <!-- ================= SABLON FORM ================= -->
    <AppDialog
      v-model:visible="sablonFormGorunur"
      :header="sablonForm.id ? t('performans.sablonDuzenle') : t('performans.yeniSablon')"
      size="xl"
      data-test="sablon-form-dialog"
    >
      <form
        class="form-grid"
        novalidate
        data-test="sablon-form"
        @submit.prevent="sablonKaydet"
      >
        <FormField
          :label="t('performans.ad')"
          :required="true"
          :error="sablonFormHata.ad"
        >
          <template #default="{ id, hataId, hatali }">
            <InputText
              :id="id"
              v-model="sablonForm.ad"
              class="w-full"
              :invalid="hatali"
              :aria-describedby="hatali ? hataId : undefined"
              data-test="sablon-ad"
            />
          </template>
        </FormField>
        <div class="form-iki-kolon">
          <FormField :label="t('performans.donemTipi')">
            <template #default="{ id, etiketId }">
              <Select
                v-model="sablonForm.donemTipi"
                :input-id="id"
                :options="donemTipiSecenekleri"
                option-label="label"
                option-value="value"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="sablon-donem-tipi"
              />
            </template>
          </FormField>
          <FormField :label="t('common.description')">
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="sablonForm.aciklama"
                class="w-full"
                data-test="sablon-aciklama"
              />
            </template>
          </FormField>
        </div>

        <fieldset class="pf-fieldset">
          <legend class="pf-legend">
            {{ t('performans.kriterler') }}
          </legend>
          <div
            v-for="(kriter, i) in sablonForm.kriterler"
            :key="kriter._anahtar"
            class="pf-kriter-kart"
          >
            <div class="pf-kriter-ust">
              <strong class="pf-kriter-baslik">
                {{ t('performans.kriterBaslik', { sira: i + 1 }) }}
              </strong>
              <Button
                type="button"
                icon="pi pi-trash"
                :aria-label="t('performans.kriterSil')"
                size="small"
                text
                severity="danger"
                :disabled="sablonForm.kriterler.length <= 1"
                :data-test="`kriter-sil-${i}`"
                @click="sablonKriterSil(i)"
              />
            </div>
            <div class="pf-kriter-grid">
              <div class="pf-kriter-alan pf-kriter-alan--genis">
                <label
                  class="filtre-etiket"
                  :for="`kriter-ad-${i}`"
                >{{ t('performans.kriterAd') }} *</label>
                <InputText
                  :id="`kriter-ad-${i}`"
                  v-model="kriter.ad"
                  class="w-full"
                  :aria-label="t('performans.kriterAd')"
                  :data-test="`kriter-ad-${i}`"
                />
              </div>
              <div class="pf-kriter-alan pf-kriter-alan--kisa">
                <label
                  class="filtre-etiket"
                  :for="`kriter-agirlik-${i}`"
                >{{ t('performans.agirlik') }} %</label>
                <InputNumber
                  v-model="kriter.agirlik"
                  :input-id="`kriter-agirlik-${i}`"
                  :aria-label="t('performans.agirlik')"
                  :min="0"
                  :max="100"
                  :max-fraction-digits="2"
                  class="w-full"
                  :data-test="`kriter-agirlik-${i}`"
                />
              </div>
              <div class="pf-kriter-alan pf-kriter-alan--genis">
                <label
                  class="filtre-etiket"
                  :for="`kriter-aciklama-${i}`"
                >{{ t('common.description') }}</label>
                <InputText
                  :id="`kriter-aciklama-${i}`"
                  v-model="kriter.aciklama"
                  class="w-full"
                  :aria-label="t('common.description')"
                  :data-test="`kriter-aciklama-${i}`"
                />
              </div>
              <div class="pf-kriter-alan pf-kriter-alan--genis">
                <label
                  class="filtre-etiket"
                  :for="`kriter-hedef-${i}`"
                >{{ t('performans.hedefAciklama') }}</label>
                <InputText
                  :id="`kriter-hedef-${i}`"
                  v-model="kriter.hedefAciklama"
                  class="w-full"
                  :aria-label="t('performans.hedefAciklama')"
                  :data-test="`kriter-hedef-${i}`"
                />
              </div>
            </div>
          </div>
          <div class="pf-agirlik-satir">
            <Button
              type="button"
              :label="t('performans.kriterEkle')"
              icon="pi pi-plus"
              size="small"
              outlined
              data-test="kriter-ekle"
              @click="sablonKriterEkle"
            />
            <span
              class="pf-agirlik-toplam"
              :class="{ 'pf-agirlik-toplam--gecersiz': !agirlikGecerli }"
              data-test="sablon-agirlik-toplam"
            >
              {{ t('performans.toplamAgirlik', { toplam: formatSayi(agirlikToplami, { maximumFractionDigits: 2 }) }) }}
            </span>
          </div>
          <p
            v-if="!agirlikGecerli"
            class="alan-hata"
            role="alert"
            data-test="sablon-agirlik-uyari"
          >
            {{ t('performans.agirlikUyari') }}
          </p>
        </fieldset>

        <p
          v-if="sablonFormHata.genel"
          class="alan-hata"
          role="alert"
          data-test="sablon-form-hata"
        >
          {{ sablonFormHata.genel }}
        </p>
      </form>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="sablon-form-vazgec"
          @click="sablonFormGorunur = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="sablonKaydediliyor"
          :disabled="!agirlikGecerli"
          data-test="sablon-kaydet"
          @click="sablonKaydet"
        />
      </template>
    </AppDialog>

    <!-- ================= DONEM FORM ================= -->
    <AppDialog
      v-model:visible="donemFormGorunur"
      :header="donemForm.id ? t('performans.donemDuzenle') : t('performans.yeniDonem')"
      size="lg"
      data-test="donem-form-dialog"
    >
      <form
        class="form-grid"
        novalidate
        data-test="donem-form"
        @submit.prevent="donemKaydet"
      >
        <FormField
          :label="t('performans.ad')"
          :required="true"
          :error="donemFormHata.ad"
        >
          <template #default="{ id, hataId, hatali }">
            <InputText
              :id="id"
              v-model="donemForm.ad"
              class="w-full"
              :invalid="hatali"
              :aria-describedby="hatali ? hataId : undefined"
              data-test="donem-ad"
            />
          </template>
        </FormField>
        <FormField
          :label="t('performans.sablon')"
          :required="true"
          :error="donemFormHata.sablonId"
        >
          <template #default="{ id, etiketId }">
            <Select
              v-model="donemForm.sablonId"
              :input-id="id"
              :options="sablonSecenekListesi"
              option-label="label"
              option-value="value"
              :placeholder="t('performans.sablonSec')"
              :aria-labelledby="etiketId"
              class="w-full"
              data-test="donem-sablon"
            />
          </template>
        </FormField>
        <div class="form-iki-kolon">
          <FormField
            :label="t('performans.baslangicTarihi')"
            :required="true"
          >
            <template #default="{ id }">
              <DatePicker
                v-model="donemForm.baslangicTarihi"
                :input-id="id"
                date-format="dd.mm.yy"
                :aria-label="t('performans.baslangicTarihi')"
                class="w-full"
                data-test="donem-baslangic"
              />
            </template>
          </FormField>
          <FormField
            :label="t('performans.bitisTarihi')"
            :required="true"
          >
            <template #default="{ id }">
              <DatePicker
                v-model="donemForm.bitisTarihi"
                :input-id="id"
                date-format="dd.mm.yy"
                :aria-label="t('performans.bitisTarihi')"
                class="w-full"
                data-test="donem-bitis"
              />
            </template>
          </FormField>
        </div>
        <p
          v-if="donemFormHata.genel"
          class="alan-hata"
          role="alert"
          data-test="donem-form-hata"
        >
          {{ donemFormHata.genel }}
        </p>
      </form>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="donem-form-vazgec"
          @click="donemFormGorunur = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="donemKaydediliyor"
          data-test="donem-kaydet"
          @click="donemKaydet"
        />
      </template>
    </AppDialog>

    <!-- ================= DONEM DETAY ================= -->
    <AppDialog
      v-model:visible="donemDetay.gorunur"
      :header="t('performans.donemDetayBaslik')"
      size="xl"
      data-test="donem-detay-dialog"
    >
      <div
        v-if="donemDetay.yukleniyor"
        class="pf-durum"
        role="status"
        aria-live="polite"
      >
        <i
          class="pi pi-spin pi-spinner"
          aria-hidden="true"
        />
        <span>{{ t('performans.donemDetayYukleniyor') }}</span>
      </div>
      <div
        v-else-if="donemDetay.hata"
        class="pf-hata"
        role="alert"
        data-test="donem-detay-hata"
      >
        <span>{{ donemDetay.hata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="donemDetayYenile"
        />
      </div>
      <template v-else-if="donemDetay.donem">
        <div class="pf-detay-ust">
          <div class="pf-etiketler">
            <span class="pf-no">{{ donemDetay.donem.donemNo || '-' }}</span>
            <Tag
              :value="donemDurumEtiketi(donemDetay.donem.durum)"
              :severity="donemDurumSeverity(donemDetay.donem.durum)"
            />
          </div>
          <Button
            v-if="yazabilir && donemDetay.donem.durum === 'ACIK'"
            :label="t('performans.degerlendirmeBaslat')"
            icon="pi pi-plus"
            size="small"
            data-test="degerlendirme-baslat"
            @click="degerlendirmeBaslatAc"
          />
        </div>
        <h3 class="pf-bolum-baslik">
          {{ donemDetay.donem.ad || '-' }}
        </h3>
        <dl class="pf-detay-grid">
          <div class="pf-detay-alan">
            <dt>{{ t('performans.sablon') }}</dt>
            <dd>{{ donemDetay.donem.sablonAd || '-' }}</dd>
          </div>
          <div class="pf-detay-alan">
            <dt>{{ t('performans.tarihAraligi') }}</dt>
            <dd>{{ formatTarih(donemDetay.donem.baslangicTarihi) }} – {{ formatTarih(donemDetay.donem.bitisTarihi) }}</dd>
          </div>
        </dl>
        <h3 class="pf-bolum-baslik">
          {{ t('performans.degerlendirmeler') }}
        </h3>
        <div class="pf-tablo-alan">
          <table
            class="pf-tablo"
            data-test="donem-degerlendirmeler"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('performans.personel') }}
                </th>
                <th scope="col">
                  {{ t('performans.degerlendiren') }}
                </th>
                <th scope="col">
                  {{ t('performans.durum') }}
                </th>
                <th
                  scope="col"
                  class="pf-sayi"
                >
                  {{ t('performans.genelPuan') }}
                </th>
                <th scope="col">
                  {{ t('common.actions') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="degerlendirme in donemDetay.degerlendirmeler"
                :key="degerlendirme.id"
              >
                <td>{{ degerlendirme.personelAd || '-' }}</td>
                <td>{{ degerlendirme.degerlendirenAd || '-' }}</td>
                <td>
                  <Tag
                    :value="degerlendirmeDurumEtiketi(degerlendirme.durum)"
                    :severity="degerlendirmeDurumSeverity(degerlendirme.durum)"
                  />
                </td>
                <td class="pf-sayi">
                  {{ degerlendirme.genelPuan != null ? formatSayi(degerlendirme.genelPuan, { minimumFractionDigits: 1, maximumFractionDigits: 2 }) : '-' }}
                </td>
                <td>
                  <Button
                    :label="t('performans.degerlendirmeyiAc')"
                    icon="pi pi-pencil"
                    size="small"
                    outlined
                    :data-test="`degerlendirme-ac-${degerlendirme.id}`"
                    @click="degerlendirmeAc(degerlendirme.id)"
                  />
                </td>
              </tr>
              <tr v-if="!donemDetay.degerlendirmeler.length">
                <td colspan="5">
                  {{ t('performans.degerlendirmeYok') }}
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
          data-test="donem-detay-kapat"
          @click="donemDetay.gorunur = false"
        />
      </template>
    </AppDialog>

    <!-- ================= DEGERLENDIRME BASLAT ================= -->
    <AppDialog
      v-model:visible="baslatFormGorunur"
      :header="t('performans.degerlendirmeBaslat')"
      size="sm"
      data-test="degerlendirme-baslat-dialog"
    >
      <form
        class="form-grid"
        novalidate
        @submit.prevent="degerlendirmeBaslatKaydet"
      >
        <FormField
          :label="t('performans.personel')"
          :required="true"
          :error="baslatFormHata"
        >
          <template #default="{ id, etiketId }">
            <Select
              v-model="baslatForm.personelId"
              :input-id="id"
              :options="personelFormSecenekleri"
              option-label="label"
              option-value="value"
              filter
              :placeholder="t('performans.personelSec')"
              :aria-labelledby="etiketId"
              class="w-full"
              data-test="baslat-personel"
              @filter="personelAra"
            />
          </template>
        </FormField>
      </form>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="baslat-vazgec"
          @click="baslatFormGorunur = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="baslatKaydediliyor"
          data-test="baslat-kaydet"
          @click="degerlendirmeBaslatKaydet"
        />
      </template>
    </AppDialog>

    <!-- ================= DEGERLENDIRME DETAY ================= -->
    <AppDialog
      v-model:visible="degerlendirmeDetay.gorunur"
      :header="t('performans.degerlendirmeBaslik')"
      size="xl"
      data-test="degerlendirme-dialog"
    >
      <div
        v-if="degerlendirmeDetay.yukleniyor"
        class="pf-durum"
        role="status"
        aria-live="polite"
      >
        <i
          class="pi pi-spin pi-spinner"
          aria-hidden="true"
        />
        <span>{{ t('performans.degerlendirmeYukleniyor') }}</span>
      </div>
      <div
        v-else-if="degerlendirmeDetay.hata"
        class="pf-hata"
        role="alert"
        data-test="degerlendirme-hata"
      >
        <span>{{ degerlendirmeDetay.hata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="degerlendirmeYenile"
        />
      </div>
      <template v-else-if="degerlendirmeDetay.degerlendirme">
        <div class="pf-detay-ust">
          <div class="pf-etiketler">
            <strong class="pf-ad">{{ degerlendirmeDetay.degerlendirme.personelAd || '-' }}</strong>
            <Tag
              :value="degerlendirmeDurumEtiketi(degerlendirmeDetay.degerlendirme.durum)"
              :severity="degerlendirmeDurumSeverity(degerlendirmeDetay.degerlendirme.durum)"
            />
          </div>
          <div
            v-if="yazabilir"
            class="pf-durum-aksiyonlar"
          >
            <Button
              v-if="degerlendirmeDetay.degerlendirme.durum === 'TASLAK'"
              :label="t('performans.tamamla')"
              icon="pi pi-check-circle"
              size="small"
              data-test="degerlendirme-tamamla"
              @click="degerlendirmeTamamlaOnayAc"
            />
            <Button
              v-if="degerlendirmeDetay.degerlendirme.durum === 'TAMAMLANDI'"
              :label="t('performans.yenidenAc')"
              icon="pi pi-undo"
              size="small"
              outlined
              data-test="degerlendirme-yeniden-ac"
              @click="degerlendirmeYenidenAcOnayAc"
            />
            <Button
              :label="t('common.delete')"
              icon="pi pi-trash"
              size="small"
              text
              severity="danger"
              data-test="degerlendirme-sil"
              @click="degerlendirmeSilOnayAc"
            />
          </div>
        </div>

        <dl class="pf-detay-grid">
          <div class="pf-detay-alan">
            <dt>{{ t('performans.donem') }}</dt>
            <dd>{{ degerlendirmeDetay.degerlendirme.donemAd || '-' }}</dd>
          </div>
          <div class="pf-detay-alan">
            <dt>{{ t('performans.degerlendiren') }}</dt>
            <dd>{{ degerlendirmeDetay.degerlendirme.degerlendirenAd || '-' }}</dd>
          </div>
          <div class="pf-detay-alan">
            <dt>{{ t('performans.genelPuan') }}</dt>
            <dd data-test="degerlendirme-genel-puan">
              {{ genelPuanGosterimi }}
            </dd>
          </div>
        </dl>

        <h3 class="pf-bolum-baslik">
          {{ t('performans.kriterler') }}
        </h3>
        <div class="pf-kriter-liste">
          <div
            v-for="(kriter, i) in degerlendirmeDetay.kriterler"
            :key="kriter.kriterId ?? i"
            class="pf-kriter-satir"
          >
            <div class="pf-kriter-bilgi">
              <strong class="pf-hucre-ana">{{ kriter.kriterAd || '-' }}</strong>
              <span class="pf-hucre-alt">
                {{ t('performans.agirlik') }}: {{ formatYuzde(kriter.agirlik ?? 0) }}
                <template v-if="kriter.hedefAciklama">
                  · {{ t('performans.hedefAciklama') }}: {{ kriter.hedefAciklama }}
                </template>
              </span>
              <span
                v-if="kriter.aciklama"
                class="pf-hucre-alt"
              >{{ kriter.aciklama }}</span>
            </div>
            <div class="pf-kriter-girdi">
              <label
                class="filtre-etiket"
                :for="`degerlendirme-puan-${i}`"
              >{{ t('performans.puan') }}</label>
              <InputNumber
                v-model="kriter.puan"
                :input-id="`degerlendirme-puan-${i}`"
                :aria-label="t('performans.puan')"
                :min="1"
                :max="5"
                :min-fraction-digits="0"
                :max-fraction-digits="0"
                :disabled="degerlendirmeKilitli"
                class="w-full"
                :data-test="`degerlendirme-puan-${i}`"
              />
            </div>
            <div class="pf-kriter-girdi pf-kriter-girdi--genis">
              <label
                class="filtre-etiket"
                :for="`degerlendirme-yorum-${i}`"
              >{{ t('performans.yorum') }}</label>
              <InputText
                :id="`degerlendirme-yorum-${i}`"
                v-model="kriter.yorum"
                class="w-full"
                :aria-label="t('performans.yorum')"
                :disabled="degerlendirmeKilitli"
                :data-test="`degerlendirme-yorum-${i}`"
              />
            </div>
          </div>
        </div>

        <FormField :label="t('performans.genelYorum')">
          <template #default="{ id }">
            <Textarea
              :id="id"
              v-model="degerlendirmeDetay.genelYorum"
              rows="2"
              class="w-full"
              :disabled="degerlendirmeKilitli"
              data-test="degerlendirme-genel-yorum"
            />
          </template>
        </FormField>
        <p
          v-if="degerlendirmeDetay.hataMesaj"
          class="alan-hata"
          role="alert"
          data-test="degerlendirme-form-hata"
        >
          {{ degerlendirmeDetay.hataMesaj }}
        </p>
      </template>
      <template #footer>
        <Button
          :label="t('common.close')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="degerlendirme-kapat"
          @click="degerlendirmeDetay.gorunur = false"
        />
        <Button
          v-if="yazabilir && !degerlendirmeKilitli"
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="degerlendirmeKaydediliyor"
          data-test="degerlendirme-kaydet"
          @click="degerlendirmeKaydet"
        />
      </template>
    </AppDialog>

    <!-- ================= HEDEF FORM ================= -->
    <AppDialog
      v-model:visible="hedefFormGorunur"
      :header="hedefForm.id ? t('performans.hedefDuzenle') : t('performans.yeniHedef')"
      size="lg"
      data-test="hedef-form-dialog"
    >
      <form
        class="form-grid"
        novalidate
        data-test="hedef-form"
        @submit.prevent="hedefKaydet"
      >
        <div class="form-iki-kolon">
          <FormField
            :label="t('performans.personel')"
            :required="true"
            :error="hedefFormHata.personelId"
          >
            <template #default="{ id, etiketId }">
              <Select
                v-model="hedefForm.personelId"
                :input-id="id"
                :options="personelFormSecenekleri"
                option-label="label"
                option-value="value"
                filter
                :placeholder="t('performans.personelSec')"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="hedef-personel"
                @filter="personelAra"
              />
            </template>
          </FormField>
          <FormField :label="t('performans.donem')">
            <template #default="{ id, etiketId }">
              <Select
                v-model="hedefForm.donemId"
                :input-id="id"
                :options="donemFormSecenekleri"
                option-label="label"
                option-value="value"
                show-clear
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="hedef-donem"
              />
            </template>
          </FormField>
        </div>
        <FormField
          :label="t('performans.baslik')"
          :required="true"
          :error="hedefFormHata.baslik"
        >
          <template #default="{ id, hataId, hatali }">
            <InputText
              :id="id"
              v-model="hedefForm.baslik"
              class="w-full"
              :invalid="hatali"
              :aria-describedby="hatali ? hataId : undefined"
              data-test="hedef-baslik"
            />
          </template>
        </FormField>
        <FormField :label="t('common.description')">
          <template #default="{ id }">
            <Textarea
              :id="id"
              v-model="hedefForm.aciklama"
              rows="2"
              class="w-full"
              data-test="hedef-aciklama"
            />
          </template>
        </FormField>
        <div class="form-iki-kolon">
          <FormField
            :label="t('performans.hedefDeger')"
            :required="true"
            :error="hedefFormHata.hedefDeger"
          >
            <template #default="{ id }">
              <InputNumber
                v-model="hedefForm.hedefDeger"
                :input-id="id"
                :aria-label="t('performans.hedefDeger')"
                :max-fraction-digits="2"
                class="w-full"
                data-test="hedef-hedef-deger"
              />
            </template>
          </FormField>
          <FormField :label="t('performans.gerceklesenDeger')">
            <template #default="{ id }">
              <InputNumber
                v-model="hedefForm.gerceklesenDeger"
                :input-id="id"
                :aria-label="t('performans.gerceklesenDeger')"
                :max-fraction-digits="2"
                class="w-full"
                data-test="hedef-gerceklesen"
              />
            </template>
          </FormField>
        </div>
        <div class="form-iki-kolon">
          <FormField :label="t('performans.birim')">
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="hedefForm.birim"
                class="w-full"
                data-test="hedef-birim"
              />
            </template>
          </FormField>
          <div class="form-iki-kolon">
            <FormField :label="t('performans.baslangicTarihi')">
              <template #default="{ id }">
                <DatePicker
                  v-model="hedefForm.baslangicTarihi"
                  :input-id="id"
                  date-format="dd.mm.yy"
                  :aria-label="t('performans.baslangicTarihi')"
                  class="w-full"
                  data-test="hedef-baslangic"
                />
              </template>
            </FormField>
            <FormField :label="t('performans.bitisTarihi')">
              <template #default="{ id }">
                <DatePicker
                  v-model="hedefForm.bitisTarihi"
                  :input-id="id"
                  date-format="dd.mm.yy"
                  :aria-label="t('performans.bitisTarihi')"
                  class="w-full"
                  data-test="hedef-bitis"
                />
              </template>
            </FormField>
          </div>
        </div>
        <p
          v-if="hedefFormHata.genel"
          class="alan-hata"
          role="alert"
          data-test="hedef-form-hata"
        >
          {{ hedefFormHata.genel }}
        </p>
      </form>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="hedef-form-vazgec"
          @click="hedefFormGorunur = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="hedefKaydediliyor"
          data-test="hedef-kaydet"
          @click="hedefKaydet"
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
import { performansAPI } from '../api/index.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { useAuthStore } from '../stores/authStore.js'
import { formatTarih, formatYuzde, formatSayi, getLocalDateString } from '../utils/format.js'

const { t } = useI18n()
const toastBildirim = useToastBildirim()
const authStore = useAuthStore()

const yazabilir = computed(() => {
  try {
    return Boolean(authStore.isAdmin || authStore.hasPermission?.('PERFORMANS_WRITE'))
  } catch {
    return false
  }
})

const DONEM_TIPLERI = ['AYLIK', 'CEYREK', 'YILLIK', 'OZEL']
const DONEM_DURUMLARI = ['TASLAK', 'ACIK', 'KAPALI', 'IPTAL']
const HEDEF_DURUMLARI = ['ACIK', 'TAMAMLANDI', 'IPTAL']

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
  { id: 'sablonlar', labelKey: 'performans.tabSablonlar', icon: 'pi pi-list-check' },
  { id: 'donemler', labelKey: 'performans.tabDonemler', icon: 'pi pi-calendar' },
  { id: 'hedefler', labelKey: 'performans.tabHedefler', icon: 'pi pi-flag' }
]
const aktifSekme = ref('sablonlar')

const sekmeSec = (id) => {
  aktifSekme.value = id
  if (id === 'donemler') {
    donemlerYukle()
    tumSablonlariYukle()
  }
  if (id === 'hedefler') {
    hedeflerYukle()
    tumDonemleriYukle()
    personelleriYukle()
  }
}
const sekmeKaydir = (yon) => {
  const i = sekmeler.findIndex((s) => s.id === aktifSekme.value)
  const yeni = (i + yon + sekmeler.length) % sekmeler.length
  sekmeSec(sekmeler[yeni].id)
  requestAnimationFrame(() => {
    document.getElementById(`performans-tab-${sekmeler[yeni].id}`)?.focus?.()
  })
}
const ustAksiyon = computed(() => {
  if (!yazabilir.value) return null
  if (aktifSekme.value === 'sablonlar') {
    return { labelKey: 'performans.yeniSablon', icon: 'pi pi-plus', test: 'performans-yeni-sablon', calistir: sablonYeniAc }
  }
  if (aktifSekme.value === 'donemler') {
    return { labelKey: 'performans.yeniDonem', icon: 'pi pi-plus', test: 'performans-yeni-donem', calistir: donemYeniAc }
  }
  return { labelKey: 'performans.yeniHedef', icon: 'pi pi-plus', test: 'performans-yeni-hedef', calistir: hedefYeniAc }
})

/* ------------------------- Etiketler ------------------------- */
const donemTipiEtiketi = (tip) =>
  ({
    AYLIK: t('performans.donemTipiAYLIK'),
    CEYREK: t('performans.donemTipiCEYREK'),
    YILLIK: t('performans.donemTipiYILLIK'),
    OZEL: t('performans.donemTipiOZEL')
  })[tip] || tip || '-'
const donemTipiSecenekleri = computed(() =>
  DONEM_TIPLERI.map((d) => ({ value: d, label: donemTipiEtiketi(d) }))
)
const sablonDurumEtiketi = (durum) =>
  ({
    AKTIF: t('performans.sablonDurumAKTIF'),
    PASIF: t('performans.sablonDurumPASIF'),
    TASLAK: t('performans.sablonDurumTASLAK'),
    ARSIV: t('performans.sablonDurumARSIV')
  })[durum] || durum || '-'
const sablonDurumSeverity = (durum) =>
  ({ AKTIF: 'success', PASIF: 'secondary', TASLAK: 'info', ARSIV: 'secondary' })[durum] || 'secondary'

const donemDurumEtiketi = (durum) =>
  ({
    TASLAK: t('performans.donemDurumTASLAK'),
    ACIK: t('performans.donemDurumACIK'),
    KAPALI: t('performans.donemDurumKAPALI'),
    IPTAL: t('performans.donemDurumIPTAL')
  })[durum] || durum || '-'
const donemDurumSeverity = (durum) =>
  ({ TASLAK: 'info', ACIK: 'success', KAPALI: 'secondary', IPTAL: 'danger' })[durum] || 'secondary'
const donemDurumFiltreSecenekleri = computed(() => [
  { value: '', label: t('performans.tumDurumlar') },
  ...DONEM_DURUMLARI.map((d) => ({ value: d, label: donemDurumEtiketi(d) }))
])

const degerlendirmeDurumEtiketi = (durum) =>
  ({
    TASLAK: t('performans.degerlendirmeDurumTASLAK'),
    TAMAMLANDI: t('performans.degerlendirmeDurumTAMAMLANDI')
  })[durum] || durum || '-'
const degerlendirmeDurumSeverity = (durum) =>
  ({ TASLAK: 'info', TAMAMLANDI: 'success' })[durum] || 'secondary'

const hedefDurumEtiketi = (durum) =>
  ({
    ACIK: t('performans.hedefDurumACIK'),
    TAMAMLANDI: t('performans.hedefDurumTAMAMLANDI'),
    IPTAL: t('performans.hedefDurumIPTAL')
  })[durum] || durum || '-'
const hedefDurumSeverity = (durum) =>
  ({ ACIK: 'info', TAMAMLANDI: 'success', IPTAL: 'secondary' })[durum] || 'secondary'
const hedefDurumFiltreSecenekleri = computed(() => [
  { value: '', label: t('performans.tumDurumlar') },
  ...HEDEF_DURUMLARI.map((d) => ({ value: d, label: hedefDurumEtiketi(d) }))
])
const hedefDegeriMetni = (hedef) => {
  const hedefDeger = hedef?.hedefDeger
  const gerceklesen = hedef?.gerceklesenDeger
  if (hedefDeger == null && gerceklesen == null) return '-'
  const birim = hedef?.birim ? ` ${hedef.birim}` : ''
  const h = hedefDeger != null ? `${formatSayi(hedefDeger, { maximumFractionDigits: 2 })}${birim}` : '…'
  const g = gerceklesen != null ? `${formatSayi(gerceklesen, { maximumFractionDigits: 2 })}${birim}` : '…'
  return `${g} / ${h}`
}

/* ------------------------- Ozet ------------------------- */
const ozet = ref(null)
const ozetYukleniyor = ref(false)
const ozetHata = ref('')
const ozetYukle = async () => {
  ozetYukleniyor.value = true
  ozetHata.value = ''
  try {
    const res = await performansAPI.ozet()
    ozet.value = res?.data || {}
  } catch (e) {
    ozetHata.value = hataMetni(e, t('performans.ozetHata'))
  } finally {
    ozetYukleniyor.value = false
  }
}

/* ------------------------- Secim listeleri ------------------------- */
const personeller = ref([])
const personelYukleniyor = ref(false)
let personelAramaZamanlayici = null
const personelleriYukle = async (q = '') => {
  personelYukleniyor.value = true
  try {
    const res = await performansAPI.personeller(q ? { q } : {})
    personeller.value = Array.isArray(res?.data) ? res.data : []
  } catch (e) {
    toastBildirim.hata(hataMetni(e, t('performans.personellerHata')))
  } finally {
    personelYukleniyor.value = false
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
    label: p.adSoyad || `${p.ad || ''} ${p.soyad || ''}`.trim() || String(p.id)
  }))
)
const personelFiltreSecenekleri = computed(() => [
  { value: '', label: t('performans.tumPersoneller') },
  ...personelSecenekListesi.value
])
const personelFormSecenekleri = computed(() => personelSecenekListesi.value)

const tumSablonlar = ref([])
let tumSablonlarYuklendi = false
const tumSablonlariYukle = async (zorla = false) => {
  if (tumSablonlarYuklendi && !zorla) return
  try {
    const res = await performansAPI.sablonlar({ sayfa: 0, boyut: 100 })
    const veri = res?.data || {}
    tumSablonlar.value = Array.isArray(veri.content) ? veri.content : []
    tumSablonlarYuklendi = true
  } catch {
    // Select secenekleri bos kalir; liste kendi hatasini gosterir.
  }
}
const sablonSecenekListesi = computed(() =>
  tumSablonlar.value.map((s) => ({ value: s.id, label: s.ad || String(s.id) }))
)

const tumDonemler = ref([])
let tumDonemlerYuklendi = false
const tumDonemleriYukle = async (zorla = false) => {
  if (tumDonemlerYuklendi && !zorla) return
  try {
    const res = await performansAPI.donemler({ sayfa: 0, boyut: 100 })
    const veri = res?.data || {}
    tumDonemler.value = Array.isArray(veri.content) ? veri.content : []
    tumDonemlerYuklendi = true
  } catch {
    // Select secenekleri bos kalir.
  }
}
const donemSecenekListesi = computed(() =>
  tumDonemler.value.map((d) => ({
    value: d.id,
    label: `${d.donemNo ? `${d.donemNo} · ` : ''}${d.ad || ''}`
  }))
)
const donemFiltreSecenekleri = computed(() => [
  { value: '', label: t('performans.tumDonemler') },
  ...donemSecenekListesi.value
])
const donemFormSecenekleri = computed(() => donemSecenekListesi.value)

/* ------------------------- Onay dialogu ------------------------- */
const onay = reactive({ gorunur: false, baslik: '', mesaj: '', onayLabel: '', tehlikeli: false, islem: null })
const onayYukleniyor = ref(false)
const onayAc = ({ baslik, mesaj, onayLabel, tehlikeli = false, islem }) => {
  onay.baslik = baslik || t('performans.onayBaslik')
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
    const mesaj = e?.response ? hataMetni(e, t('performans.islemHatasi')) : e?.message || t('performans.islemHatasi')
    toastBildirim.hata(mesaj)
    onay.gorunur = false
  } finally {
    onayYukleniyor.value = false
  }
}

/* ------------------------- Sablon listesi ------------------------- */
const sablonlar = ref([])
const sablonYukleniyor = ref(false)
const sablonHata = ref('')
const sablonFiltre = reactive({ q: '' })
const sablonSayfa = ref(0)
const sablonToplamSayfa = ref(0)
let sablonAramaZamanlayici = null

const sablonlarYukle = async () => {
  sablonYukleniyor.value = true
  sablonHata.value = ''
  try {
    const params = { sayfa: sablonSayfa.value, boyut: 20 }
    if (sablonFiltre.q?.trim()) params.q = sablonFiltre.q.trim()
    const res = await performansAPI.sablonlar(params)
    const veri = res?.data || {}
    sablonlar.value = Array.isArray(veri.content) ? veri.content : []
    sablonToplamSayfa.value = Number(veri.totalPages) || 0
  } catch (e) {
    sablonHata.value = hataMetni(e, t('performans.sablonListHata'))
    sablonlar.value = []
    sablonToplamSayfa.value = 0
  } finally {
    sablonYukleniyor.value = false
  }
}
const sablonFiltreTemizle = () => {
  sablonFiltre.q = ''
  sablonSayfa.value = 0
  sablonlarYukle()
}
const sablonSayfaDegistir = (yeni) => {
  if (yeni < 0 || (sablonToplamSayfa.value && yeni >= sablonToplamSayfa.value)) return
  sablonSayfa.value = yeni
  sablonlarYukle()
}
watch(
  () => sablonFiltre.q,
  () => {
    if (sablonAramaZamanlayici) clearTimeout(sablonAramaZamanlayici)
    sablonAramaZamanlayici = setTimeout(() => {
      sablonSayfa.value = 0
      sablonlarYukle()
    }, 350)
  }
)

/* ------------------------- Sablon detay ------------------------- */
const sablonDetay = reactive({ gorunur: false, yukleniyor: false, hata: '', sablon: null, kriterler: [] })
const seciliSablonId = ref(null)
const sablonVerisiniUygula = (veri) => {
  const kaynak = veri?.sablon || veri
  if (!kaynak) return
  sablonDetay.sablon = kaynak
  const kriterler = Array.isArray(veri?.kriterler) ? veri.kriterler : Array.isArray(kaynak.kriterler) ? kaynak.kriterler : []
  sablonDetay.kriterler = kriterler
}
const sablonDetayAc = async (id) => {
  seciliSablonId.value = id
  sablonDetay.gorunur = true
  sablonDetay.yukleniyor = true
  sablonDetay.hata = ''
  sablonDetay.sablon = null
  sablonDetay.kriterler = []
  try {
    const res = await performansAPI.sablon(id)
    sablonVerisiniUygula(res?.data || {})
  } catch (e) {
    sablonDetay.hata = hataMetni(e, t('performans.sablonDetayHata'))
  } finally {
    sablonDetay.yukleniyor = false
  }
}
const sablonDetayYenile = () => {
  if (seciliSablonId.value != null) sablonDetayAc(seciliSablonId.value)
}

/* ------------------------- Sablon form ------------------------- */
const sablonFormGorunur = ref(false)
const sablonKaydediliyor = ref(false)
const sablonFormHata = reactive({ ad: '', genel: '' })
let kriterAnahtar = 0
const yeniKriter = () => ({
  _anahtar: ++kriterAnahtar,
  id: null,
  ad: '',
  aciklama: '',
  agirlik: null,
  hedefAciklama: ''
})
const bosSablonForm = () => ({
  id: null,
  ad: '',
  aciklama: '',
  donemTipi: 'YILLIK',
  kriterler: [yeniKriter()]
})
const sablonForm = reactive(bosSablonForm())

const agirlikToplami = computed(() =>
  sablonForm.kriterler.reduce((toplam, k) => toplam + (Number(k.agirlik) || 0), 0)
)
const agirlikGecerli = computed(() => Math.abs(agirlikToplami.value - 100) < 0.01)

const sablonYeniAc = () => {
  Object.assign(sablonForm, bosSablonForm())
  sablonFormHata.ad = ''
  sablonFormHata.genel = ''
  sablonFormGorunur.value = true
}
const sablonKriterEkle = () => {
  sablonForm.kriterler.push(yeniKriter())
}
const sablonKriterSil = (i) => {
  if (sablonForm.kriterler.length <= 1) return
  sablonForm.kriterler.splice(i, 1)
}
const sablonDuzenleAc = async (sablon) => {
  if (!sablon?.id) return
  try {
    const res = await performansAPI.sablon(sablon.id)
    const veri = res?.data || {}
    const kaynak = veri.sablon || veri
    const kriterler = Array.isArray(veri.kriterler) ? veri.kriterler : []
    Object.assign(sablonForm, {
      id: kaynak.id ?? sablon.id,
      ad: kaynak.ad || '',
      aciklama: kaynak.aciklama || '',
      donemTipi: kaynak.donemTipi || 'YILLIK',
      kriterler: kriterler.length
        ? kriterler.map((k) => ({
            _anahtar: ++kriterAnahtar,
            id: k.id ?? null,
            ad: k.ad || '',
            aciklama: k.aciklama || '',
            agirlik: k.agirlik ?? null,
            hedefAciklama: k.hedefAciklama || ''
          }))
        : [yeniKriter()]
    })
    sablonFormHata.ad = ''
    sablonFormHata.genel = ''
    sablonFormGorunur.value = true
  } catch (e) {
    toastBildirim.hata(hataMetni(e, t('performans.sablonDetayHata')))
  }
}
const sablonKaydet = async () => {
  if (sablonKaydediliyor.value) return
  sablonFormHata.ad = bosMetin(sablonForm.ad) ? '' : t('performans.adZorunlu')
  sablonFormHata.genel = ''
  if (!sablonForm.kriterler.length) {
    sablonFormHata.genel = t('performans.enAzBirKriter')
  } else if (!agirlikGecerli.value) {
    sablonFormHata.genel = t('performans.agirlikUyari')
  } else {
    for (const kriter of sablonForm.kriterler) {
      if (!bosMetin(kriter.ad)) {
        sablonFormHata.genel = t('performans.kriterAdZorunlu')
        break
      }
      if (kriter.agirlik != null && Number(kriter.agirlik) < 0) {
        sablonFormHata.genel = t('performans.agirlikNegatifOlamaz')
        break
      }
    }
  }
  if (sablonFormHata.ad || sablonFormHata.genel) return
  const govde = {
    ad: bosMetin(sablonForm.ad),
    aciklama: bosMetin(sablonForm.aciklama) || null,
    donemTipi: sablonForm.donemTipi || null,
    kriterler: sablonForm.kriterler.map((k) => {
      const satir = {
        ad: bosMetin(k.ad),
        aciklama: bosMetin(k.aciklama) || null,
        agirlik: sayiVeyaNull(k.agirlik),
        hedefAciklama: bosMetin(k.hedefAciklama) || null
      }
      if (k.id != null) satir.id = k.id
      return satir
    })
  }
  sablonKaydediliyor.value = true
  try {
    const duzenleme = Boolean(sablonForm.id)
    if (duzenleme) await performansAPI.sablonGuncelle(sablonForm.id, govde)
    else await performansAPI.sablonOlustur(govde)
    sablonFormGorunur.value = false
    toastBildirim.basarili(t(duzenleme ? 'performans.sablonGuncellendi' : 'performans.sablonOlusturuldu'))
    await Promise.allSettled([sablonlarYukle(), tumSablonlariYukle(true), ozetYukle()])
  } catch (e) {
    sablonFormHata.genel = hataMetni(e, t('performans.sablonKaydetHata'))
  } finally {
    sablonKaydediliyor.value = false
  }
}
const sablonSilOnayAc = (sablon) => {
  onayAc({
    baslik: t('performans.sablonSil'),
    mesaj: t('performans.sablonSilOnay', { ad: sablon.ad || '' }),
    onayLabel: t('common.delete'),
    tehlikeli: true,
    islem: async () => {
      try {
        await performansAPI.sablonSil(sablon.id)
      } catch (e) {
        throw new Error(hataMetni(e, t('performans.sablonSilHata')))
      }
      toastBildirim.basarili(t('performans.sablonSilindi'))
      await Promise.allSettled([sablonlarYukle(), tumSablonlariYukle(true), ozetYukle()])
    }
  })
}

/* ------------------------- Donem listesi ------------------------- */
const donemler = ref([])
const donemYukleniyor = ref(false)
const donemHata = ref('')
const donemFiltre = reactive({ q: '', durum: '' })
const donemSayfa = ref(0)
const donemToplamSayfa = ref(0)
let donemAramaZamanlayici = null

const donemlerYukle = async () => {
  donemYukleniyor.value = true
  donemHata.value = ''
  try {
    const params = { sayfa: donemSayfa.value, boyut: 20 }
    if (donemFiltre.q?.trim()) params.q = donemFiltre.q.trim()
    if (donemFiltre.durum) params.durum = donemFiltre.durum
    const res = await performansAPI.donemler(params)
    const veri = res?.data || {}
    donemler.value = Array.isArray(veri.content) ? veri.content : []
    donemToplamSayfa.value = Number(veri.totalPages) || 0
  } catch (e) {
    donemHata.value = hataMetni(e, t('performans.donemListHata'))
    donemler.value = []
    donemToplamSayfa.value = 0
  } finally {
    donemYukleniyor.value = false
  }
}
const donemFiltreDegisti = () => {
  donemSayfa.value = 0
  donemlerYukle()
}
const donemFiltreTemizle = () => {
  donemFiltre.q = ''
  donemFiltre.durum = ''
  donemSayfa.value = 0
  donemlerYukle()
}
const donemSayfaDegistir = (yeni) => {
  if (yeni < 0 || (donemToplamSayfa.value && yeni >= donemToplamSayfa.value)) return
  donemSayfa.value = yeni
  donemlerYukle()
}
watch(
  () => donemFiltre.q,
  () => {
    if (donemAramaZamanlayici) clearTimeout(donemAramaZamanlayici)
    donemAramaZamanlayici = setTimeout(() => {
      donemSayfa.value = 0
      donemlerYukle()
    }, 350)
  }
)

/* ------------------------- Donem form ------------------------- */
const donemFormGorunur = ref(false)
const donemKaydediliyor = ref(false)
const donemFormHata = reactive({ ad: '', sablonId: '', genel: '' })
const bosDonemForm = () => ({ id: null, ad: '', sablonId: '', baslangicTarihi: null, bitisTarihi: null })
const donemForm = reactive(bosDonemForm())

const donemYeniAc = async () => {
  Object.assign(donemForm, bosDonemForm())
  donemFormHata.ad = ''
  donemFormHata.sablonId = ''
  donemFormHata.genel = ''
  await tumSablonlariYukle()
  donemFormGorunur.value = true
}
const donemDuzenleAc = async (donem) => {
  await tumSablonlariYukle()
  Object.assign(donemForm, bosDonemForm(), {
    id: donem.id,
    ad: donem.ad || '',
    sablonId: donem.sablonId ?? '',
    baslangicTarihi: tariheCevir(donem.baslangicTarihi),
    bitisTarihi: tariheCevir(donem.bitisTarihi)
  })
  donemFormHata.ad = ''
  donemFormHata.sablonId = ''
  donemFormHata.genel = ''
  donemFormGorunur.value = true
}
const donemKaydet = async () => {
  if (donemKaydediliyor.value) return
  donemFormHata.ad = bosMetin(donemForm.ad) ? '' : t('performans.adZorunlu')
  donemFormHata.sablonId = donemForm.sablonId ? '' : t('performans.sablonZorunlu')
  donemFormHata.genel = ''
  if (!donemForm.baslangicTarihi || !donemForm.bitisTarihi) {
    donemFormHata.genel = t('performans.tarihZorunlu')
  } else if (
    new Date(donemForm.baslangicTarihi).getTime() > new Date(donemForm.bitisTarihi).getTime()
  ) {
    donemFormHata.genel = t('performans.tarihAraligiGecersiz')
  }
  if (donemFormHata.ad || donemFormHata.sablonId || donemFormHata.genel) return
  const govde = {
    ad: bosMetin(donemForm.ad),
    sablonId: donemForm.sablonId,
    baslangicTarihi: tarihParam(donemForm.baslangicTarihi),
    bitisTarihi: tarihParam(donemForm.bitisTarihi)
  }
  donemKaydediliyor.value = true
  try {
    const duzenleme = Boolean(donemForm.id)
    if (duzenleme) await performansAPI.donemGuncelle(donemForm.id, govde)
    else await performansAPI.donemOlustur(govde)
    donemFormGorunur.value = false
    toastBildirim.basarili(t(duzenleme ? 'performans.donemGuncellendi' : 'performans.donemOlusturuldu'))
    await Promise.allSettled([donemlerYukle(), tumDonemleriYukle(true), ozetYukle()])
  } catch (e) {
    donemFormHata.genel = hataMetni(e, t('performans.donemKaydetHata'))
  } finally {
    donemKaydediliyor.value = false
  }
}
const donemDurumAksiyon = async (donem, durum) => {
  try {
    await performansAPI.donemDurumGuncelle(donem.id, { durum })
    toastBildirim.basarili(t('performans.donemDurumGuncellendi'))
    await Promise.allSettled([donemlerYukle(), tumDonemleriYukle(true), ozetYukle()])
    if (donemDetay.gorunur && donemDetay.donem?.id === donem.id) donemDetayYenile()
  } catch (e) {
    toastBildirim.hata(hataMetni(e, t('performans.donemDurumHata')))
  }
}
const donemDurumOnayla = (donem, durum) => {
  onayAc({
    baslik: t('performans.donemDurumOnayBaslik'),
    mesaj: t('performans.donemDurumOnayMesaj', { ad: donem.ad || donem.donemNo || '' }),
    onayLabel: t('common.onayla'),
    tehlikeli: durum === 'IPTAL',
    islem: async () => {
      try {
        await performansAPI.donemDurumGuncelle(donem.id, { durum })
      } catch (e) {
        throw new Error(hataMetni(e, t('performans.donemDurumHata')))
      }
      toastBildirim.basarili(t('performans.donemDurumGuncellendi'))
      await Promise.allSettled([donemlerYukle(), tumDonemleriYukle(true), ozetYukle()])
      if (donemDetay.gorunur && donemDetay.donem?.id === donem.id) donemDetayYenile()
    }
  })
}
const donemSilOnayAc = (donem) => {
  onayAc({
    baslik: t('performans.donemSil'),
    mesaj: t('performans.donemSilOnay', { ad: donem.ad || donem.donemNo || '' }),
    onayLabel: t('common.delete'),
    tehlikeli: true,
    islem: async () => {
      try {
        await performansAPI.donemSil(donem.id)
      } catch (e) {
        throw new Error(hataMetni(e, t('performans.donemSilHata')))
      }
      toastBildirim.basarili(t('performans.donemSilindi'))
      await Promise.allSettled([donemlerYukle(), tumDonemleriYukle(true), ozetYukle()])
      if (donemDetay.gorunur && donemDetay.donem?.id === donem.id) donemDetay.gorunur = false
    }
  })
}

/* ------------------------- Donem detay ------------------------- */
const donemDetay = reactive({ gorunur: false, yukleniyor: false, hata: '', donem: null, degerlendirmeler: [] })
const seciliDonemId = ref(null)
const donemDetayAc = async (id) => {
  seciliDonemId.value = id
  donemDetay.gorunur = true
  donemDetay.yukleniyor = true
  donemDetay.hata = ''
  donemDetay.donem = null
  donemDetay.degerlendirmeler = []
  try {
    const res = await performansAPI.donem(id)
    const veri = res?.data || {}
    donemDetay.donem = veri.donem || veri
    donemDetay.degerlendirmeler = Array.isArray(veri.degerlendirmeler) ? veri.degerlendirmeler : []
  } catch (e) {
    donemDetay.hata = hataMetni(e, t('performans.donemDetayHata'))
  } finally {
    donemDetay.yukleniyor = false
  }
}
const donemDetayYenile = () => {
  if (seciliDonemId.value != null) donemDetayAc(seciliDonemId.value)
}

/* ------------------------- Degerlendirme baslat ------------------------- */
const baslatFormGorunur = ref(false)
const baslatFormHata = ref('')
const baslatKaydediliyor = ref(false)
const baslatForm = reactive({ personelId: '' })

const degerlendirmeBaslatAc = async () => {
  baslatForm.personelId = ''
  baslatFormHata.value = ''
  await personelleriYukle()
  baslatFormGorunur.value = true
}
const degerlendirmeBaslatKaydet = async () => {
  if (baslatKaydediliyor.value) return
  baslatFormHata.value = baslatForm.personelId ? '' : t('performans.personelZorunlu')
  if (baslatFormHata.value) return
  baslatKaydediliyor.value = true
  try {
    const res = await performansAPI.degerlendirmeOlustur(seciliDonemId.value, { personelId: baslatForm.personelId })
    baslatFormGorunur.value = false
    toastBildirim.basarili(t('performans.degerlendirmeOlusturuldu'))
    await Promise.allSettled([donemDetayAc(seciliDonemId.value), donemlerYukle(), ozetYukle()])
    const veri = res?.data || {}
    if (veri.degerlendirme) degerlendirmeAc(veri.degerlendirme.id, veri)
  } catch (e) {
    baslatFormHata.value = hataMetni(e, t('performans.degerlendirmeOlusturHata'))
  } finally {
    baslatKaydediliyor.value = false
  }
}

/* ------------------------- Degerlendirme detay ------------------------- */
const degerlendirmeDetay = reactive({
  gorunur: false,
  yukleniyor: false,
  hata: '',
  hataMesaj: '',
  degerlendirme: null,
  kriterler: [],
  genelYorum: ''
})
const seciliDegerlendirmeId = ref(null)
const degerlendirmeKaydediliyor = ref(false)
const degerlendirmeKilitli = computed(() => degerlendirmeDetay.degerlendirme?.durum === 'TAMAMLANDI')

const degerlendirmeVerisiniUygula = (veri) => {
  if (!veri?.degerlendirme) return false
  degerlendirmeDetay.degerlendirme = veri.degerlendirme
  degerlendirmeDetay.genelYorum = veri.degerlendirme.genelYorum || ''
  const kriterler = Array.isArray(veri.kriterler) ? veri.kriterler : []
  degerlendirmeDetay.kriterler = kriterler.map((k) => ({
    kriterId: k.kriterId,
    kriterAd: k.kriterAd,
    aciklama: k.aciklama,
    agirlik: k.agirlik,
    hedefAciklama: k.hedefAciklama,
    puan: k.puan ?? null,
    yorum: k.yorum || ''
  }))
  return true
}
const degerlendirmeYukle = async (id) => {
  degerlendirmeDetay.yukleniyor = true
  degerlendirmeDetay.hata = ''
  degerlendirmeDetay.hataMesaj = ''
  try {
    const res = await performansAPI.degerlendirme(id)
    if (!degerlendirmeVerisiniUygula(res?.data || {})) {
      degerlendirmeDetay.hata = t('performans.degerlendirmeDetayHata')
    }
  } catch (e) {
    degerlendirmeDetay.hata = hataMetni(e, t('performans.degerlendirmeDetayHata'))
  } finally {
    degerlendirmeDetay.yukleniyor = false
  }
}
const degerlendirmeAc = async (id, onVeri = null) => {
  seciliDegerlendirmeId.value = id
  degerlendirmeDetay.gorunur = true
  degerlendirmeDetay.yukleniyor = true
  degerlendirmeDetay.hata = ''
  degerlendirmeDetay.hataMesaj = ''
  degerlendirmeDetay.degerlendirme = null
  degerlendirmeDetay.kriterler = []
  degerlendirmeDetay.genelYorum = ''
  if (onVeri && degerlendirmeVerisiniUygula(onVeri)) {
    degerlendirmeDetay.yukleniyor = false
    return
  }
  await degerlendirmeYukle(id)
}
const degerlendirmeYenile = () => {
  if (seciliDegerlendirmeId.value != null) degerlendirmeYukle(seciliDegerlendirmeId.value)
}
const genelPuanOnizleme = computed(() => {
  const puanli = degerlendirmeDetay.kriterler.filter((k) => k.puan != null && k.puan !== '')
  if (!puanli.length) return null
  const agirlikToplam = puanli.reduce((toplam, k) => toplam + (Number(k.agirlik) || 0), 0)
  if (agirlikToplam > 0) {
    const toplam = puanli.reduce((acc, k) => acc + Number(k.puan) * (Number(k.agirlik) || 0), 0)
    return toplam / agirlikToplam
  }
  const toplam = puanli.reduce((acc, k) => acc + Number(k.puan), 0)
  return toplam / puanli.length
})
const genelPuanGosterimi = computed(() => {
  const puan = genelPuanOnizleme.value ?? degerlendirmeDetay.degerlendirme?.genelPuan
  if (puan == null || puan === '') return '-'
  return formatSayi(puan, { minimumFractionDigits: 1, maximumFractionDigits: 2 })
})
const degerlendirmeKaydet = async () => {
  if (degerlendirmeKaydediliyor.value || seciliDegerlendirmeId.value == null) return
  degerlendirmeDetay.hataMesaj = ''
  const puanlar = degerlendirmeDetay.kriterler
    .filter((k) => k.puan != null && k.puan !== '')
    .map((k) => {
      const satir = { kriterId: k.kriterId, puan: Number(k.puan) }
      const yorum = bosMetin(k.yorum)
      if (yorum) satir.yorum = yorum
      return satir
    })
  if (!puanlar.length) {
    degerlendirmeDetay.hataMesaj = t('performans.enAzBirPuan')
    return
  }
  const govde = {
    genelYorum: bosMetin(degerlendirmeDetay.genelYorum) || null,
    puanlar
  }
  degerlendirmeKaydediliyor.value = true
  try {
    const res = await performansAPI.degerlendirmeGuncelle(seciliDegerlendirmeId.value, govde)
    if (!degerlendirmeVerisiniUygula(res?.data)) await degerlendirmeYukle(seciliDegerlendirmeId.value)
    toastBildirim.basarili(t('performans.degerlendirmeKaydedildi'))
    await Promise.allSettled([
      seciliDonemId.value != null && donemDetay.gorunur ? donemDetayAc(seciliDonemId.value) : Promise.resolve(),
      donemlerYukle(),
      ozetYukle()
    ])
  } catch (e) {
    degerlendirmeDetay.hataMesaj = hataMetni(e, t('performans.degerlendirmeKaydetHata'))
  } finally {
    degerlendirmeKaydediliyor.value = false
  }
}
const degerlendirmeDurumAksiyon = async (durum) => {
  if (seciliDegerlendirmeId.value == null) return
  const res = await performansAPI.degerlendirmeDurumGuncelle(seciliDegerlendirmeId.value, { durum })
  if (!degerlendirmeVerisiniUygula(res?.data)) await degerlendirmeYukle(seciliDegerlendirmeId.value)
  toastBildirim.basarili(t('performans.degerlendirmeDurumGuncellendi'))
  await Promise.allSettled([
    seciliDonemId.value != null && donemDetay.gorunur ? donemDetayAc(seciliDonemId.value) : Promise.resolve(),
    donemlerYukle(),
    ozetYukle()
  ])
}
const degerlendirmeTamamlaOnayAc = () => {
  onayAc({
    baslik: t('performans.tamamla'),
    mesaj: t('performans.tamamlaOnay'),
    onayLabel: t('performans.tamamla'),
    islem: async () => {
      try {
        await degerlendirmeDurumAksiyon('TAMAMLANDI')
      } catch (e) {
        throw new Error(hataMetni(e, t('performans.tamamlaHata')))
      }
    }
  })
}
const degerlendirmeYenidenAcOnayAc = () => {
  onayAc({
    baslik: t('performans.yenidenAc'),
    mesaj: t('performans.yenidenAcOnay'),
    onayLabel: t('performans.yenidenAc'),
    islem: async () => {
      try {
        await degerlendirmeDurumAksiyon('TASLAK')
      } catch (e) {
        throw new Error(hataMetni(e, t('performans.yenidenAcHata')))
      }
    }
  })
}
const degerlendirmeSilOnayAc = () => {
  onayAc({
    baslik: t('performans.degerlendirmeSil'),
    mesaj: t('performans.degerlendirmeSilOnay'),
    onayLabel: t('common.delete'),
    tehlikeli: true,
    islem: async () => {
      try {
        await performansAPI.degerlendirmeSil(seciliDegerlendirmeId.value)
      } catch (e) {
        throw new Error(hataMetni(e, t('performans.degerlendirmeSilHata')))
      }
      toastBildirim.basarili(t('performans.degerlendirmeSilindi'))
      degerlendirmeDetay.gorunur = false
      await Promise.allSettled([
        seciliDonemId.value != null && donemDetay.gorunur ? donemDetayAc(seciliDonemId.value) : Promise.resolve(),
        donemlerYukle(),
        ozetYukle()
      ])
    }
  })
}

/* ------------------------- Hedef listesi ------------------------- */
const hedefler = ref([])
const hedefYukleniyor = ref(false)
const hedefHata = ref('')
const hedefFiltre = reactive({ q: '', personelId: '', donemId: '', durum: '' })
const hedefSayfa = ref(0)
const hedefToplamSayfa = ref(0)
let hedefAramaZamanlayici = null

const hedeflerYukle = async () => {
  hedefYukleniyor.value = true
  hedefHata.value = ''
  try {
    const params = { sayfa: hedefSayfa.value, boyut: 20 }
    if (hedefFiltre.q?.trim()) params.q = hedefFiltre.q.trim()
    if (hedefFiltre.personelId !== '' && hedefFiltre.personelId != null) params.personelId = hedefFiltre.personelId
    if (hedefFiltre.donemId !== '' && hedefFiltre.donemId != null) params.donemId = hedefFiltre.donemId
    if (hedefFiltre.durum) params.durum = hedefFiltre.durum
    const res = await performansAPI.hedefler(params)
    const veri = res?.data || {}
    hedefler.value = Array.isArray(veri.content) ? veri.content : []
    hedefToplamSayfa.value = Number(veri.totalPages) || 0
  } catch (e) {
    hedefHata.value = hataMetni(e, t('performans.hedefListHata'))
    hedefler.value = []
    hedefToplamSayfa.value = 0
  } finally {
    hedefYukleniyor.value = false
  }
}
const hedefFiltreDegisti = () => {
  hedefSayfa.value = 0
  hedeflerYukle()
}
const hedefFiltreTemizle = () => {
  hedefFiltre.q = ''
  hedefFiltre.personelId = ''
  hedefFiltre.donemId = ''
  hedefFiltre.durum = ''
  hedefSayfa.value = 0
  hedeflerYukle()
}
const hedefSayfaDegistir = (yeni) => {
  if (yeni < 0 || (hedefToplamSayfa.value && yeni >= hedefToplamSayfa.value)) return
  hedefSayfa.value = yeni
  hedeflerYukle()
}
watch(
  () => hedefFiltre.q,
  () => {
    if (hedefAramaZamanlayici) clearTimeout(hedefAramaZamanlayici)
    hedefAramaZamanlayici = setTimeout(() => {
      hedefSayfa.value = 0
      hedeflerYukle()
    }, 350)
  }
)

/* ------------------------- Hedef form ------------------------- */
const hedefFormGorunur = ref(false)
const hedefKaydediliyor = ref(false)
const hedefFormHata = reactive({ personelId: '', baslik: '', hedefDeger: '', genel: '' })
const bosHedefForm = () => ({
  id: null,
  personelId: '',
  donemId: '',
  baslik: '',
  aciklama: '',
  hedefDeger: null,
  gerceklesenDeger: null,
  birim: '',
  baslangicTarihi: null,
  bitisTarihi: null
})
const hedefForm = reactive(bosHedefForm())

const hedefYeniAc = async () => {
  Object.assign(hedefForm, bosHedefForm())
  hedefFormHata.personelId = ''
  hedefFormHata.baslik = ''
  hedefFormHata.hedefDeger = ''
  hedefFormHata.genel = ''
  await Promise.all([personelleriYukle(), tumDonemleriYukle()])
  hedefFormGorunur.value = true
}
const hedefDuzenleAc = async (hedef) => {
  await Promise.all([personelleriYukle(), tumDonemleriYukle()])
  let kaynak = hedef
  try {
    const res = await performansAPI.hedef(hedef.id)
    kaynak = res?.data?.hedef || res?.data || hedef
  } catch {
    kaynak = hedef
  }
  Object.assign(hedefForm, bosHedefForm(), {
    id: kaynak.id ?? hedef.id,
    personelId: kaynak.personelId ?? hedef.personelId ?? '',
    donemId: kaynak.donemId ?? hedef.donemId ?? '',
    baslik: kaynak.baslik || '',
    aciklama: kaynak.aciklama || '',
    hedefDeger: kaynak.hedefDeger ?? null,
    gerceklesenDeger: kaynak.gerceklesenDeger ?? null,
    birim: kaynak.birim || '',
    baslangicTarihi: tariheCevir(kaynak.baslangicTarihi),
    bitisTarihi: tariheCevir(kaynak.bitisTarihi)
  })
  hedefFormHata.personelId = ''
  hedefFormHata.baslik = ''
  hedefFormHata.hedefDeger = ''
  hedefFormHata.genel = ''
  hedefFormGorunur.value = true
}
const hedefKaydet = async () => {
  if (hedefKaydediliyor.value) return
  hedefFormHata.personelId = hedefForm.personelId ? '' : t('performans.personelZorunlu')
  hedefFormHata.baslik = bosMetin(hedefForm.baslik) ? '' : t('performans.baslikZorunlu')
  hedefFormHata.hedefDeger = sayiVeyaNull(hedefForm.hedefDeger) != null ? '' : t('performans.hedefDegerZorunlu')
  hedefFormHata.genel = ''
  if (
    hedefForm.baslangicTarihi &&
    hedefForm.bitisTarihi &&
    new Date(hedefForm.baslangicTarihi).getTime() > new Date(hedefForm.bitisTarihi).getTime()
  ) {
    hedefFormHata.genel = t('performans.tarihAraligiGecersiz')
  }
  if (hedefFormHata.personelId || hedefFormHata.baslik || hedefFormHata.hedefDeger || hedefFormHata.genel) return
  const govde = {
    personelId: hedefForm.personelId,
    donemId: hedefForm.donemId || null,
    baslik: bosMetin(hedefForm.baslik),
    aciklama: bosMetin(hedefForm.aciklama) || null,
    hedefDeger: sayiVeyaNull(hedefForm.hedefDeger),
    gerceklesenDeger: sayiVeyaNull(hedefForm.gerceklesenDeger),
    birim: bosMetin(hedefForm.birim) || null,
    baslangicTarihi: tarihParam(hedefForm.baslangicTarihi),
    bitisTarihi: tarihParam(hedefForm.bitisTarihi)
  }
  hedefKaydediliyor.value = true
  try {
    const duzenleme = Boolean(hedefForm.id)
    if (duzenleme) await performansAPI.hedefGuncelle(hedefForm.id, govde)
    else await performansAPI.hedefOlustur(govde)
    hedefFormGorunur.value = false
    toastBildirim.basarili(t(duzenleme ? 'performans.hedefGuncellendi' : 'performans.hedefOlusturuldu'))
    await Promise.allSettled([hedeflerYukle(), ozetYukle()])
  } catch (e) {
    hedefFormHata.genel = hataMetni(e, t('performans.hedefKaydetHata'))
  } finally {
    hedefKaydediliyor.value = false
  }
}
const hedefDurumAksiyon = async (hedef, durum) => {
  try {
    await performansAPI.hedefDurumGuncelle(hedef.id, { durum })
    toastBildirim.basarili(t('performans.hedefDurumGuncellendi'))
    await Promise.allSettled([hedeflerYukle(), ozetYukle()])
  } catch (e) {
    toastBildirim.hata(hataMetni(e, t('performans.hedefDurumHata')))
  }
}
const hedefDurumOnayla = (hedef, durum) => {
  onayAc({
    baslik: t('performans.hedefDurumOnayBaslik'),
    mesaj: t('performans.hedefDurumOnayMesaj', { ad: hedef.baslik || '' }),
    onayLabel: t('common.onayla'),
    tehlikeli: durum === 'IPTAL',
    islem: async () => {
      try {
        await performansAPI.hedefDurumGuncelle(hedef.id, { durum })
      } catch (e) {
        throw new Error(hataMetni(e, t('performans.hedefDurumHata')))
      }
      toastBildirim.basarili(t('performans.hedefDurumGuncellendi'))
      await Promise.allSettled([hedeflerYukle(), ozetYukle()])
    }
  })
}
const hedefSilOnayAc = (hedef) => {
  onayAc({
    baslik: t('performans.hedefSil'),
    mesaj: t('performans.hedefSilOnay', { ad: hedef.baslik || '' }),
    onayLabel: t('common.delete'),
    tehlikeli: true,
    islem: async () => {
      try {
        await performansAPI.hedefSil(hedef.id)
      } catch (e) {
        throw new Error(hataMetni(e, t('performans.hedefSilHata')))
      }
      toastBildirim.basarili(t('performans.hedefSilindi'))
      await Promise.allSettled([hedeflerYukle(), ozetYukle()])
    }
  })
}

/* ------------------------- Yasam dongusu ------------------------- */
onMounted(() => {
  ozetYukle()
  sablonlarYukle()
})
onUnmounted(() => {
  if (sablonAramaZamanlayici) clearTimeout(sablonAramaZamanlayici)
  if (donemAramaZamanlayici) clearTimeout(donemAramaZamanlayici)
  if (hedefAramaZamanlayici) clearTimeout(hedefAramaZamanlayici)
  if (personelAramaZamanlayici) clearTimeout(personelAramaZamanlayici)
})
</script>

<style scoped>
.pf-sayfa {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
  min-width: 0;
}
.pf-sekmeler {
  display: flex;
  gap: var(--space-1);
  border-bottom: 1px solid var(--border);
  overflow-x: auto;
}
.pf-sekme {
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
.pf-sekme:hover {
  color: var(--text-primary);
}
.pf-sekme--aktif {
  color: var(--accent-text);
  border-bottom-color: var(--accent);
  font-weight: var(--weight-semibold);
}
.pf-sekme:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.pf-panel {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  min-width: 0;
}
.pf-kpi-grid {
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  gap: var(--space-3);
}
.pf-filtreler {
  display: grid;
  grid-template-columns: minmax(200px, 1fr) minmax(160px, 220px) auto;
  gap: var(--space-3);
  align-items: end;
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
}
.pf-filtreler--tek {
  grid-template-columns: minmax(200px, 1fr) auto;
}
.pf-filtreler--iki {
  grid-template-columns: minmax(200px, 1fr) minmax(160px, 220px) auto;
}
.pf-filtreler--dort {
  grid-template-columns: minmax(160px, 1fr) repeat(3, minmax(140px, 180px)) auto;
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
.pf-hata {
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
.pf-hata span {
  flex: 1 1 200px;
  min-width: 0;
  overflow-wrap: anywhere;
}
.pf-iskelet {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.pf-liste {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.pf-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
  min-width: 0;
}
.pf-kart-ust {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.pf-kart-baslik {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
}
.pf-no {
  font-size: var(--font-xs);
  font-weight: var(--weight-bold);
  color: var(--accent-text);
  font-variant-numeric: tabular-nums;
}
.pf-ad {
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.pf-aciklama {
  font-size: var(--font-xs);
  color: var(--text-secondary);
  overflow-wrap: anywhere;
}
.pf-etiketler {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  flex-wrap: wrap;
}
.pf-kart-meta {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-wrap: wrap;
  font-size: var(--font-xs);
  color: var(--text-secondary);
}
.pf-meta {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  min-width: 0;
  overflow-wrap: anywhere;
}
.pf-meta i {
  color: var(--text-muted);
}
.pf-kart-aksiyonlar {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
  padding-top: var(--space-2);
  border-top: 1px solid var(--border);
}
.pf-sayfalama {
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
.pf-tablo-alan {
  overflow-x: auto;
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
}
.pf-tablo {
  width: 100%;
  border-collapse: collapse;
  font-size: var(--font-sm);
}
.pf-tablo th,
.pf-tablo td {
  padding: var(--space-2) var(--space-3);
  border-bottom: 1px solid var(--border);
  text-align: left;
  vertical-align: middle;
}
.pf-tablo tbody tr:last-child > td {
  border-bottom: 0;
}
.pf-tablo thead th {
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  color: var(--text-muted);
  white-space: nowrap;
}
.pf-sayi {
  text-align: right;
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}
.pf-hucre-ana {
  display: block;
  color: var(--text-primary);
  font-weight: var(--weight-medium);
  overflow-wrap: anywhere;
}
.pf-hucre-alt {
  display: block;
  margin-top: var(--space-1);
  font-size: var(--font-xs);
  color: var(--text-muted);
  overflow-wrap: anywhere;
}
.pf-ilerleme {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  min-width: 96px;
}
.pf-ilerleme-bar {
  flex: 1 1 auto;
  height: var(--space-2);
  border-radius: var(--radius-pill);
  background: var(--bg-muted);
  overflow: hidden;
}
.pf-ilerleme-dolgu {
  display: block;
  height: 100%;
  border-radius: var(--radius-pill);
  background: var(--accent);
  transition: width var(--dur-base) var(--ease-out);
}
.pf-ilerleme-yuzde {
  font-size: var(--font-xs);
  color: var(--text-secondary);
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}
.pf-satir-aksiyon {
  display: flex;
  align-items: center;
  gap: var(--space-1);
  flex-wrap: wrap;
}
.pf-durum {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-4);
  color: var(--text-secondary);
  font-size: var(--font-sm);
}
.pf-detay-ust {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.pf-durum-aksiyonlar {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
}
.pf-bolum-baslik {
  margin: var(--space-3) 0 0;
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.pf-detay-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-3);
  margin: 0;
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
}
.pf-detay-alan {
  min-width: 0;
}
.pf-detay-alan--genis {
  grid-column: 1 / -1;
}
.pf-detay-alan dt {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.pf-detay-alan dd {
  margin: var(--space-1) 0 0;
  font-size: var(--font-sm);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.pf-detay-icerik {
  margin: var(--space-1) 0 0;
  white-space: pre-wrap;
  line-height: 1.5;
  font-size: var(--font-sm);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.pf-fieldset {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  margin: 0;
  padding: var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
}
.pf-legend {
  padding: 0 var(--space-1);
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
}
.pf-kriter-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  padding: var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
}
.pf-kriter-ust {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-2);
}
.pf-kriter-baslik {
  font-size: var(--font-sm);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
}
.pf-kriter-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: var(--space-2);
}
.pf-kriter-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
}
.pf-kriter-alan--genis {
  grid-column: span 3;
}
.pf-kriter-alan--kisa {
  grid-column: span 1;
}
.pf-agirlik-satir {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.pf-agirlik-toplam {
  font-size: var(--font-sm);
  font-weight: var(--weight-semibold);
  color: var(--success-text);
  font-variant-numeric: tabular-nums;
}
.pf-agirlik-toplam--gecersiz {
  color: var(--danger-text);
}
.pf-kriter-liste {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.pf-kriter-satir {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(110px, 140px);
  gap: var(--space-3);
  padding: var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
}
.pf-kriter-bilgi {
  grid-column: 1 / -1;
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
}
.pf-kriter-girdi {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
}
.pf-kriter-girdi--genis {
  grid-column: 1;
  grid-row: 3;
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
  .pf-kpi-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
  .pf-filtreler--dort {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
@media (max-width: 900px) {
  .pf-filtreler,
  .pf-filtreler--tek,
  .pf-filtreler--iki {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .pf-kriter-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .pf-kriter-alan--genis,
  .pf-kriter-alan--kisa {
    grid-column: span 2;
  }
}
@media (max-width: 640px) {
  .pf-kpi-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .pf-filtreler,
  .pf-filtreler--tek,
  .pf-filtreler--iki,
  .pf-filtreler--dort {
    grid-template-columns: 1fr;
  }
  .pf-filtreler .filtre-alan--temizle {
    justify-self: start;
  }
  .form-iki-kolon,
  .pf-detay-grid,
  .pf-kriter-grid,
  .pf-kriter-satir {
    grid-template-columns: 1fr;
  }
  .pf-kriter-alan--genis,
  .pf-kriter-alan--kisa {
    grid-column: auto;
  }
  .pf-kriter-girdi--genis {
    grid-column: auto;
    grid-row: auto;
  }
  .pf-kart-aksiyonlar :deep(.p-button),
  .pf-durum-aksiyonlar :deep(.p-button),
  .pf-satir-aksiyon :deep(.p-button) {
    min-height: var(--dokunma-hedef);
  }
}
@media (prefers-reduced-motion: reduce) {
  .pf-sekme,
  .pf-ilerleme-dolgu {
    transition: none;
  }
}
</style>
