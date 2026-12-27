<template>
  <div class="pl-sayfa">
    <PageHeader
      :title="t('plm.title')"
      :description="t('plm.subtitle')"
      icon="pi pi-code-branch"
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
      class="pl-sekmeler"
      role="tablist"
      :aria-label="t('plm.title')"
    >
      <button
        v-for="sekme in sekmeler"
        :id="`plm-tab-${sekme.id}`"
        :key="sekme.id"
        type="button"
        role="tab"
        class="pl-sekme"
        :class="{ 'pl-sekme--aktif': aktifSekme === sekme.id }"
        :aria-selected="aktifSekme === sekme.id ? 'true' : 'false'"
        :aria-controls="`plm-panel-${sekme.id}`"
        :tabindex="aktifSekme === sekme.id ? 0 : -1"
        :data-test="`plm-tab-${sekme.id}`"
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
      class="pl-hata"
      role="alert"
      data-test="plm-ozet-hata"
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
      class="pl-kpi-grid"
      aria-hidden="true"
      data-test="plm-kpi-iskelet"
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
      class="pl-kpi-grid"
      data-test="plm-kpi"
    >
      <KpiKart
        :baslik="t('plm.kpiRevizyon')"
        :deger="ozet?.revizyonSayisi ?? 0"
        icon="pi pi-code-branch"
        ton="vurgu"
        :para-birimi="false"
        data-test="kpi-revizyon"
      />
      <KpiKart
        :baslik="t('plm.kpiAktifRevizyon')"
        :deger="ozet?.aktifRevizyon ?? 0"
        icon="pi pi-check-circle"
        ton="basari"
        :para-birimi="false"
        data-test="kpi-aktif-revizyon"
      />
      <KpiKart
        :baslik="t('plm.kpiTalepAcik')"
        :deger="ozet?.talepAcik ?? 0"
        icon="pi pi-inbox"
        ton="bilgi"
        :para-birimi="false"
        data-test="kpi-talep-acik"
      >
        <template #alt>
          {{ t('plm.kpiTalepToplam', { sayi: ozet?.talepToplam ?? 0 }) }}
        </template>
      </KpiKart>
      <KpiKart
        :baslik="t('plm.kpiTalepOnayda')"
        :deger="ozet?.talepOnayda ?? 0"
        icon="pi pi-hourglass"
        ton="uyari"
        :para-birimi="false"
        data-test="kpi-talep-onayda"
      />
      <KpiKart
        :baslik="t('plm.kpiDokuman')"
        :deger="ozet?.dokumanSayisi ?? 0"
        icon="pi pi-file"
        ton="bilgi"
        :para-birimi="false"
        data-test="kpi-dokuman"
      />
      <KpiKart
        :baslik="t('plm.kpiYayindaDokuman')"
        :deger="ozet?.yayindaDokuman ?? 0"
        icon="pi pi-file-check"
        ton="basari"
        :para-birimi="false"
        data-test="kpi-yayinda"
      />
    </div>

    <!-- ================= REVIZYONLAR ================= -->
    <section
      v-if="aktifSekme === 'revizyonlar'"
      id="plm-panel-revizyonlar"
      class="pl-panel"
      role="tabpanel"
      aria-labelledby="plm-tab-revizyonlar"
    >
      <div class="pl-filtreler">
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="revizyon-filtre-arama"
          >{{ t('plm.filtreAra') }}</label>
          <span class="filtre-girdi">
            <i
              class="pi pi-search"
              aria-hidden="true"
            />
            <InputText
              id="revizyon-filtre-arama"
              v-model="revizyonFiltre.q"
              class="w-full"
              :placeholder="t('plm.revizyonAraPlaceholder')"
              data-test="revizyon-filtre-arama"
            />
          </span>
        </div>
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="revizyon-filtre-urun"
          >{{ t('plm.urun') }}</label>
          <Select
            v-model="revizyonFiltre.urunId"
            input-id="revizyon-filtre-urun"
            :aria-label="t('plm.urun')"
            :options="urunSecenekleri"
            option-label="label"
            option-value="value"
            filter
            show-clear
            :filter-placeholder="t('plm.urunAra')"
            class="w-full"
            data-test="revizyon-filtre-urun"
            @filter="urunAra"
            @change="revizyonFiltreDegisti"
          />
        </div>
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="revizyon-filtre-durum"
          >{{ t('plm.durum') }}</label>
          <Select
            v-model="revizyonFiltre.durum"
            input-id="revizyon-filtre-durum"
            :aria-label="t('plm.durum')"
            :options="revizyonDurumFiltreSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            data-test="revizyon-filtre-durum"
            @change="revizyonFiltreDegisti"
          />
        </div>
        <div class="filtre-alan filtre-alan--temizle">
          <Button
            :label="t('plm.filtreTemizle')"
            icon="pi pi-filter-slash"
            text
            size="small"
            data-test="revizyon-filtre-temizle"
            @click="revizyonFiltreTemizle"
          />
        </div>
      </div>

      <div
        v-if="revizyonHata"
        class="pl-hata"
        role="alert"
        data-test="revizyon-list-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ revizyonHata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="revizyonlarYukle"
        />
      </div>
      <div
        v-else-if="revizyonYukleniyor && !revizyonlar.length"
        class="pl-iskelet"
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
        v-else-if="!revizyonlar.length"
        yuzey
        icon="pi pi-code-branch"
        :message="t('plm.revizyonListeBos')"
        :sub-message="t('plm.revizyonListeBosAlt')"
        data-test="revizyon-liste-bos"
      />
      <template v-else>
        <ul
          class="pl-liste"
          data-test="revizyon-listesi"
        >
          <li
            v-for="revizyon in revizyonlar"
            :key="revizyon.id"
            class="pl-kart"
            :data-test="`revizyon-satir-${revizyon.id}`"
          >
            <div class="pl-kart-ust">
              <div class="pl-kart-baslik">
                <span class="pl-no">{{ revizyon.revizyonKodu || '-' }}</span>
                <strong class="pl-ad">{{ revizyon.ad || '-' }}</strong>
              </div>
              <div class="pl-etiketler">
                <Tag
                  :value="revizyonDurumEtiketi(revizyon.durum)"
                  :severity="revizyonDurumSeverity(revizyon.durum)"
                />
              </div>
            </div>
            <div class="pl-kart-meta">
              <span class="pl-meta">
                <i
                  class="pi pi-box"
                  aria-hidden="true"
                />
                {{ revizyon.urunAd || '-' }}
              </span>
              <span
                v-if="revizyon.gecerlilikTarihi"
                class="pl-meta"
              >
                <i
                  class="pi pi-calendar"
                  aria-hidden="true"
                />
                {{ t('plm.gecerlilikTarihi') }}: {{ formatTarih(revizyon.gecerlilikTarihi) }}
              </span>
              <span class="pl-meta">
                <i
                  class="pi pi-list"
                  aria-hidden="true"
                />
                {{ t('plm.kalemSayisi', { sayi: revizyon.kalemSayisi ?? 0 }) }}
              </span>
              <span
                v-if="revizyon.olusturmaTarihi"
                class="pl-meta"
              >
                <i
                  class="pi pi-clock"
                  aria-hidden="true"
                />
                {{ formatTarih(revizyon.olusturmaTarihi) }}
              </span>
            </div>
            <div class="pl-kart-aksiyonlar">
              <Button
                :label="t('plm.detay')"
                icon="pi pi-eye"
                size="small"
                outlined
                :data-test="`revizyon-detay-${revizyon.id}`"
                @click="revizyonDetayAc(revizyon.id)"
              />
              <Button
                v-if="yazabilir && revizyonDuzenlenebilir(revizyon.durum)"
                :label="t('common.edit')"
                icon="pi pi-pencil"
                size="small"
                outlined
                :data-test="`revizyon-duzenle-${revizyon.id}`"
                @click="revizyonDuzenleAc(revizyon)"
              />
            </div>
          </li>
        </ul>
        <div
          v-if="revizyonToplamSayfa > 1"
          class="pl-sayfalama"
          data-test="revizyon-sayfalama"
        >
          <Button
            icon="pi pi-chevron-left"
            :aria-label="t('plm.sayfaOnceki')"
            outlined
            size="small"
            :disabled="revizyonSayfa <= 0"
            data-test="revizyon-sayfa-onceki"
            @click="revizyonSayfaDegistir(revizyonSayfa - 1)"
          />
          <span class="sayfa-bilgi">
            {{ t('plm.sayfaBilgi', { sayfa: revizyonSayfa + 1, toplam: revizyonToplamSayfa }) }}
          </span>
          <Button
            icon="pi pi-chevron-right"
            :aria-label="t('plm.sayfaSonraki')"
            outlined
            size="small"
            :disabled="revizyonSayfa + 1 >= revizyonToplamSayfa"
            data-test="revizyon-sayfa-sonraki"
            @click="revizyonSayfaDegistir(revizyonSayfa + 1)"
          />
        </div>
      </template>
    </section>

    <!-- ================= DEGISIKLIK TALEPLERI ================= -->
    <section
      v-else-if="aktifSekme === 'talepler'"
      id="plm-panel-talepler"
      class="pl-panel"
      role="tabpanel"
      aria-labelledby="plm-tab-talepler"
    >
      <div class="pl-filtreler pl-filtreler--iki">
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="talep-filtre-arama"
          >{{ t('plm.filtreAra') }}</label>
          <span class="filtre-girdi">
            <i
              class="pi pi-search"
              aria-hidden="true"
            />
            <InputText
              id="talep-filtre-arama"
              v-model="talepFiltre.q"
              class="w-full"
              :placeholder="t('plm.talepAraPlaceholder')"
              data-test="talep-filtre-arama"
            />
          </span>
        </div>
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="talep-filtre-durum"
          >{{ t('plm.durum') }}</label>
          <Select
            v-model="talepFiltre.durum"
            input-id="talep-filtre-durum"
            :aria-label="t('plm.durum')"
            :options="talepDurumFiltreSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            data-test="talep-filtre-durum"
            @change="talepFiltreDegisti"
          />
        </div>
        <div class="filtre-alan filtre-alan--temizle">
          <Button
            :label="t('plm.filtreTemizle')"
            icon="pi pi-filter-slash"
            text
            size="small"
            data-test="talep-filtre-temizle"
            @click="talepFiltreTemizle"
          />
        </div>
      </div>

      <div
        v-if="talepHata"
        class="pl-hata"
        role="alert"
        data-test="talep-list-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ talepHata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="taleplerYukle"
        />
      </div>
      <div
        v-else-if="talepYukleniyor && !talepler.length"
        class="pl-iskelet"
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
        v-else-if="!talepler.length"
        yuzey
        icon="pi pi-inbox"
        :message="t('plm.talepListeBos')"
        :sub-message="t('plm.talepListeBosAlt')"
        data-test="talep-liste-bos"
      />
      <template v-else>
        <ul
          class="pl-liste"
          data-test="talep-listesi"
        >
          <li
            v-for="talep in talepler"
            :key="talep.id"
            class="pl-kart"
            :data-test="`talep-satir-${talep.id}`"
          >
            <div class="pl-kart-ust">
              <div class="pl-kart-baslik">
                <span class="pl-no">{{ talep.talepNo || '-' }}</span>
                <strong class="pl-ad">{{ talep.baslik || '-' }}</strong>
              </div>
              <div class="pl-etiketler">
                <Tag
                  :value="talepDurumEtiketi(talep.durum)"
                  :severity="talepDurumSeverity(talep.durum)"
                />
                <Tag
                  :value="oncelikEtiketi(talep.oncelik)"
                  :severity="oncelikSeverity(talep.oncelik)"
                />
                <Tag
                  v-if="talep.kaynak"
                  :value="talepKaynakEtiketi(talep.kaynak)"
                  severity="secondary"
                />
              </div>
            </div>
            <div class="pl-kart-meta">
              <span
                v-if="talep.urunAd"
                class="pl-meta"
              >
                <i
                  class="pi pi-box"
                  aria-hidden="true"
                />
                {{ talep.urunAd }}
              </span>
              <span
                v-if="talep.hedefTarih"
                class="pl-meta"
              >
                <i
                  class="pi pi-calendar"
                  aria-hidden="true"
                />
                {{ t('plm.hedefTarih') }}: {{ formatTarih(talep.hedefTarih) }}
              </span>
              <span
                v-if="talep.olusturmaTarihi"
                class="pl-meta"
              >
                <i
                  class="pi pi-clock"
                  aria-hidden="true"
                />
                {{ formatTarih(talep.olusturmaTarihi) }}
              </span>
            </div>
            <div class="pl-kart-aksiyonlar">
              <Button
                :label="t('plm.detay')"
                icon="pi pi-eye"
                size="small"
                outlined
                :data-test="`talep-detay-${talep.id}`"
                @click="talepDetayAc(talep.id)"
              />
              <Button
                v-if="yazabilir && talepDuzenlenebilir(talep.durum)"
                :label="t('common.edit')"
                icon="pi pi-pencil"
                size="small"
                outlined
                :data-test="`talep-duzenle-${talep.id}`"
                @click="talepDuzenleAc(talep)"
              />
            </div>
          </li>
        </ul>
        <div
          v-if="talepToplamSayfa > 1"
          class="pl-sayfalama"
          data-test="talep-sayfalama"
        >
          <Button
            icon="pi pi-chevron-left"
            :aria-label="t('plm.sayfaOnceki')"
            outlined
            size="small"
            :disabled="talepSayfa <= 0"
            data-test="talep-sayfa-onceki"
            @click="talepSayfaDegistir(talepSayfa - 1)"
          />
          <span class="sayfa-bilgi">
            {{ t('plm.sayfaBilgi', { sayfa: talepSayfa + 1, toplam: talepToplamSayfa }) }}
          </span>
          <Button
            icon="pi pi-chevron-right"
            :aria-label="t('plm.sayfaSonraki')"
            outlined
            size="small"
            :disabled="talepSayfa + 1 >= talepToplamSayfa"
            data-test="talep-sayfa-sonraki"
            @click="talepSayfaDegistir(talepSayfa + 1)"
          />
        </div>
      </template>
    </section>

    <!-- ================= TEKNIK DOKUMANLAR ================= -->
    <section
      v-else-if="aktifSekme === 'dokumanlar'"
      id="plm-panel-dokumanlar"
      class="pl-panel"
      role="tabpanel"
      aria-labelledby="plm-tab-dokumanlar"
    >
      <div class="pl-filtreler pl-filtreler--dort">
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="dokuman-filtre-arama"
          >{{ t('plm.filtreAra') }}</label>
          <span class="filtre-girdi">
            <i
              class="pi pi-search"
              aria-hidden="true"
            />
            <InputText
              id="dokuman-filtre-arama"
              v-model="dokumanFiltre.q"
              class="w-full"
              :placeholder="t('plm.dokumanAraPlaceholder')"
              data-test="dokuman-filtre-arama"
            />
          </span>
        </div>
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="dokuman-filtre-urun"
          >{{ t('plm.urun') }}</label>
          <Select
            v-model="dokumanFiltre.urunId"
            input-id="dokuman-filtre-urun"
            :aria-label="t('plm.urun')"
            :options="urunSecenekleri"
            option-label="label"
            option-value="value"
            filter
            show-clear
            :filter-placeholder="t('plm.urunAra')"
            class="w-full"
            data-test="dokuman-filtre-urun"
            @filter="urunAra"
            @change="dokumanFiltreDegisti"
          />
        </div>
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="dokuman-filtre-tip"
          >{{ t('plm.tip') }}</label>
          <Select
            v-model="dokumanFiltre.tip"
            input-id="dokuman-filtre-tip"
            :aria-label="t('plm.tip')"
            :options="dokumanTipFiltreSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            data-test="dokuman-filtre-tip"
            @change="dokumanFiltreDegisti"
          />
        </div>
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="dokuman-filtre-durum"
          >{{ t('plm.durum') }}</label>
          <Select
            v-model="dokumanFiltre.durum"
            input-id="dokuman-filtre-durum"
            :aria-label="t('plm.durum')"
            :options="dokumanDurumFiltreSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            data-test="dokuman-filtre-durum"
            @change="dokumanFiltreDegisti"
          />
        </div>
        <div class="filtre-alan filtre-alan--temizle">
          <Button
            :label="t('plm.filtreTemizle')"
            icon="pi pi-filter-slash"
            text
            size="small"
            data-test="dokuman-filtre-temizle"
            @click="dokumanFiltreTemizle"
          />
        </div>
      </div>

      <div
        v-if="dokumanHata"
        class="pl-hata"
        role="alert"
        data-test="dokuman-list-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ dokumanHata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="dokumanlarYukle"
        />
      </div>
      <div
        v-else-if="dokumanYukleniyor && !dokumanlar.length"
        class="pl-iskelet"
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
        v-else-if="!dokumanlar.length"
        yuzey
        icon="pi pi-file"
        :message="t('plm.dokumanListeBos')"
        :sub-message="t('plm.dokumanListeBosAlt')"
        data-test="dokuman-liste-bos"
      />
      <template v-else>
        <div class="pl-tablo-alan">
          <table
            class="pl-tablo"
            data-test="dokuman-tablosu"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('plm.kod') }}
                </th>
                <th scope="col">
                  {{ t('plm.ad') }}
                </th>
                <th scope="col">
                  {{ t('plm.urun') }}
                </th>
                <th scope="col">
                  {{ t('plm.tip') }}
                </th>
                <th scope="col">
                  {{ t('plm.versiyon') }}
                </th>
                <th scope="col">
                  {{ t('plm.durum') }}
                </th>
                <th scope="col">
                  {{ t('common.actions') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="dokuman in dokumanlar"
                :key="dokuman.id"
                :data-test="`dokuman-satir-${dokuman.id}`"
              >
                <td>
                  <span class="pl-hucre-ana">{{ dokuman.kod || '-' }}</span>
                </td>
                <td>{{ dokuman.ad || '-' }}</td>
                <td>{{ dokuman.urunAd || '-' }}</td>
                <td>{{ dokumanTipEtiketi(dokuman.tip) }}</td>
                <td>{{ dokuman.versiyon || '-' }}</td>
                <td>
                  <Tag
                    :value="dokumanDurumEtiketi(dokuman.durum)"
                    :severity="dokumanDurumSeverity(dokuman.durum)"
                  />
                </td>
                <td>
                  <Button
                    :label="t('plm.detay')"
                    icon="pi pi-eye"
                    size="small"
                    outlined
                    :data-test="`dokuman-detay-${dokuman.id}`"
                    @click="dokumanDetayAc(dokuman.id)"
                  />
                </td>
              </tr>
            </tbody>
          </table>
        </div>
        <div
          v-if="dokumanToplamSayfa > 1"
          class="pl-sayfalama"
          data-test="dokuman-sayfalama"
        >
          <Button
            icon="pi pi-chevron-left"
            :aria-label="t('plm.sayfaOnceki')"
            outlined
            size="small"
            :disabled="dokumanSayfa <= 0"
            data-test="dokuman-sayfa-onceki"
            @click="dokumanSayfaDegistir(dokumanSayfa - 1)"
          />
          <span class="sayfa-bilgi">
            {{ t('plm.sayfaBilgi', { sayfa: dokumanSayfa + 1, toplam: dokumanToplamSayfa }) }}
          </span>
          <Button
            icon="pi pi-chevron-right"
            :aria-label="t('plm.sayfaSonraki')"
            outlined
            size="small"
            :disabled="dokumanSayfa + 1 >= dokumanToplamSayfa"
            data-test="dokuman-sayfa-sonraki"
            @click="dokumanSayfaDegistir(dokumanSayfa + 1)"
          />
        </div>
      </template>
    </section>

    <!-- ================= REVIZYON FORM DIALOG ================= -->
    <AppDialog
      v-model:visible="revizyonFormGorunur"
      :header="revizyonForm.id ? t('plm.revizyonDuzenle') : t('plm.yeniRevizyon')"
      size="xl"
      data-test="revizyon-form-dialog"
    >
      <form
        class="form-grid"
        novalidate
        data-test="revizyon-form"
        @submit.prevent="revizyonKaydet"
      >
        <div class="form-iki-kolon">
          <FormField
            :label="t('plm.urun')"
            :required="true"
            :error="revizyonFormHata.urunId"
          >
            <template #default="{ id, etiketId }">
              <Select
                v-model="revizyonForm.urunId"
                :input-id="id"
                :options="urunSecenekleri"
                option-label="label"
                option-value="value"
                filter
                :filter-placeholder="t('plm.urunAra')"
                :placeholder="t('plm.urunSec')"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="revizyon-urun"
                @filter="urunAra"
              />
            </template>
          </FormField>
          <FormField
            :label="t('plm.revizyonKodu')"
            :required="true"
            :error="revizyonFormHata.revizyonKodu"
          >
            <template #default="{ id, hataId, hatali }">
              <InputText
                :id="id"
                v-model="revizyonForm.revizyonKodu"
                class="w-full"
                :invalid="hatali"
                :aria-describedby="hatali ? hataId : undefined"
                data-test="revizyon-kod"
              />
            </template>
          </FormField>
        </div>

        <FormField
          :label="t('plm.ad')"
          :required="true"
          :error="revizyonFormHata.ad"
        >
          <template #default="{ id, hataId, hatali }">
            <InputText
              :id="id"
              v-model="revizyonForm.ad"
              class="w-full"
              :invalid="hatali"
              :aria-describedby="hatali ? hataId : undefined"
              data-test="revizyon-ad"
            />
          </template>
        </FormField>

        <div class="form-iki-kolon">
          <FormField :label="t('plm.gecerlilikTarihi')">
            <template #default="{ id }">
              <DatePicker
                v-model="revizyonForm.gecerlilikTarihi"
                :input-id="id"
                date-format="dd.mm.yy"
                :aria-label="t('plm.gecerlilikTarihi')"
                class="w-full"
                data-test="revizyon-gecerlilik"
              />
            </template>
          </FormField>
        </div>

        <FormField :label="t('common.description')">
          <template #default="{ id }">
            <Textarea
              :id="id"
              v-model="revizyonForm.aciklama"
              rows="2"
              class="w-full"
              data-test="revizyon-aciklama"
            />
          </template>
        </FormField>

        <fieldset class="pl-fieldset">
          <legend class="pl-legend">
            {{ t('plm.bomKalemleri') }}
          </legend>
          <div
            v-for="(kalem, i) in revizyonForm.kalemler"
            :key="kalem._anahtar"
            class="pl-kalem-kart"
          >
            <div class="pl-kalem-ust">
              <strong class="pl-kalem-baslik">
                {{ t('plm.kalemBaslik', { sira: i + 1 }) }}
              </strong>
              <Button
                type="button"
                icon="pi pi-trash"
                :aria-label="t('plm.kalemSil')"
                size="small"
                text
                severity="danger"
                :disabled="revizyonForm.kalemler.length <= 1"
                :data-test="`revizyon-kalem-sil-${i}`"
                @click="revizyonKalemSil(i)"
              />
            </div>
            <div class="pl-kalem-grid">
              <div class="pl-kalem-alan">
                <label
                  class="filtre-etiket"
                  :for="`revizyon-kalem-hammadde-${i}`"
                >{{ t('plm.hammaddeId') }}</label>
                <InputNumber
                  v-model="kalem.hammaddeId"
                  :input-id="`revizyon-kalem-hammadde-${i}`"
                  :aria-label="t('plm.hammaddeId')"
                  :min="1"
                  :min-fraction-digits="0"
                  class="w-full"
                  :data-test="`revizyon-kalem-hammadde-${i}`"
                />
              </div>
              <div class="pl-kalem-alan pl-kalem-alan--genis">
                <label
                  class="filtre-etiket"
                  :for="`revizyon-kalem-aciklama-${i}`"
                >{{ t('plm.kalemAciklama') }}</label>
                <InputText
                  :id="`revizyon-kalem-aciklama-${i}`"
                  v-model="kalem.aciklama"
                  class="w-full"
                  :aria-label="t('plm.kalemAciklama')"
                  :data-test="`revizyon-kalem-aciklama-${i}`"
                />
              </div>
              <div class="pl-kalem-alan">
                <label
                  class="filtre-etiket"
                  :for="`revizyon-kalem-miktar-${i}`"
                >{{ t('plm.miktar') }} *</label>
                <InputNumber
                  v-model="kalem.miktar"
                  :input-id="`revizyon-kalem-miktar-${i}`"
                  :aria-label="t('plm.miktar')"
                  :min="0"
                  :max-fraction-digits="4"
                  class="w-full"
                  :data-test="`revizyon-kalem-miktar-${i}`"
                />
              </div>
              <div class="pl-kalem-alan">
                <label
                  class="filtre-etiket"
                  :for="`revizyon-kalem-birim-${i}`"
                >{{ t('plm.birim') }}</label>
                <InputText
                  :id="`revizyon-kalem-birim-${i}`"
                  v-model="kalem.birim"
                  class="w-full"
                  :aria-label="t('plm.birim')"
                  :data-test="`revizyon-kalem-birim-${i}`"
                />
              </div>
              <div class="pl-kalem-alan">
                <label
                  class="filtre-etiket"
                  :for="`revizyon-kalem-fire-${i}`"
                >{{ t('plm.fireOrani') }}</label>
                <InputNumber
                  v-model="kalem.fireOrani"
                  :input-id="`revizyon-kalem-fire-${i}`"
                  :aria-label="t('plm.fireOrani')"
                  :min="0"
                  :max="100"
                  :max-fraction-digits="2"
                  class="w-full"
                  :data-test="`revizyon-kalem-fire-${i}`"
                />
              </div>
              <div class="pl-kalem-alan">
                <label
                  class="filtre-etiket"
                  :for="`revizyon-kalem-sira-${i}`"
                >{{ t('plm.sira') }}</label>
                <InputNumber
                  v-model="kalem.sira"
                  :input-id="`revizyon-kalem-sira-${i}`"
                  :aria-label="t('plm.sira')"
                  :min="0"
                  :min-fraction-digits="0"
                  class="w-full"
                  :data-test="`revizyon-kalem-sira-${i}`"
                />
              </div>
            </div>
          </div>
          <Button
            type="button"
            :label="t('plm.kalemEkle')"
            icon="pi pi-plus"
            size="small"
            outlined
            data-test="revizyon-kalem-ekle"
            @click="revizyonKalemEkle"
          />
        </fieldset>

        <p
          v-if="revizyonFormHata.genel"
          class="alan-hata"
          role="alert"
          data-test="revizyon-form-hata"
        >
          {{ revizyonFormHata.genel }}
        </p>
      </form>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="revizyon-form-vazgec"
          @click="revizyonFormGorunur = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="revizyonKaydediliyor"
          data-test="revizyon-kaydet"
          @click="revizyonKaydet"
        />
      </template>
    </AppDialog>

    <!-- ================= REVIZYON DETAY DIALOG ================= -->
    <AppDialog
      v-model:visible="revizyonDetay.gorunur"
      :header="t('plm.revizyonDetayBaslik')"
      size="xl"
      data-test="revizyon-detay-dialog"
    >
      <div
        v-if="revizyonDetay.yukleniyor"
        class="pl-durum"
        role="status"
        aria-live="polite"
      >
        <i
          class="pi pi-spin pi-spinner"
          aria-hidden="true"
        />
        <span>{{ t('plm.detayYukleniyor') }}</span>
      </div>
      <div
        v-else-if="revizyonDetay.hata"
        class="pl-hata"
        role="alert"
        data-test="revizyon-detay-hata"
      >
        <span>{{ revizyonDetay.hata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="revizyonDetayYenile"
        />
      </div>
      <template v-else-if="revizyonDetay.revizyon">
        <div class="pl-detay-ust">
          <div class="pl-etiketler">
            <span class="pl-no">{{ revizyonDetay.revizyon.revizyonKodu || '-' }}</span>
            <Tag
              :value="revizyonDurumEtiketi(revizyonDetay.revizyon.durum)"
              :severity="revizyonDurumSeverity(revizyonDetay.revizyon.durum)"
            />
          </div>
          <div
            v-if="yazabilir"
            class="pl-durum-aksiyonlar"
          >
            <Button
              v-for="gecis in revizyonGecisleri(revizyonDetay.revizyon.durum)"
              :key="gecis.durum"
              :label="t(gecis.labelKey)"
              :icon="gecis.icon"
              size="small"
              :severity="gecis.tehlikeli ? 'danger' : undefined"
              :outlined="gecis.tehlikeli"
              :data-test="`revizyon-durum-${gecis.durum}`"
              @click="revizyonDurumAksiyon(revizyonDetay.revizyon, gecis)"
            />
          </div>
        </div>

        <h3 class="pl-bolum-baslik">
          {{ revizyonDetay.revizyon.ad || '-' }}
        </h3>

        <dl class="pl-detay-grid">
          <div class="pl-detay-alan">
            <dt>{{ t('plm.urun') }}</dt>
            <dd>{{ revizyonDetay.revizyon.urunAd || revizyonDetay.revizyon.urunId || '-' }}</dd>
          </div>
          <div class="pl-detay-alan">
            <dt>{{ t('plm.gecerlilikTarihi') }}</dt>
            <dd>{{ formatTarih(revizyonDetay.revizyon.gecerlilikTarihi) || '-' }}</dd>
          </div>
          <div class="pl-detay-alan">
            <dt>{{ t('plm.olusturmaTarihi') }}</dt>
            <dd>{{ formatTarihSaat(revizyonDetay.revizyon.olusturmaTarihi) || '-' }}</dd>
          </div>
          <div class="pl-detay-alan">
            <dt>{{ t('plm.guncellemeTarihi') }}</dt>
            <dd>{{ formatTarihSaat(revizyonDetay.revizyon.guncellemeTarihi) || '-' }}</dd>
          </div>
          <div
            v-if="revizyonDetay.revizyon.aciklama"
            class="pl-detay-alan pl-detay-alan--genis"
          >
            <dt>{{ t('common.description') }}</dt>
            <dd class="pl-detay-icerik">
              {{ revizyonDetay.revizyon.aciklama }}
            </dd>
          </div>
        </dl>

        <h3 class="pl-bolum-baslik">
          {{ t('plm.bomKalemleri') }}
        </h3>
        <div class="pl-tablo-alan">
          <table
            class="pl-tablo"
            data-test="revizyon-bom"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('plm.sira') }}
                </th>
                <th scope="col">
                  {{ t('plm.hammaddeId') }}
                </th>
                <th scope="col">
                  {{ t('plm.kalemAciklama') }}
                </th>
                <th
                  scope="col"
                  class="pl-sayi"
                >
                  {{ t('plm.miktar') }}
                </th>
                <th scope="col">
                  {{ t('plm.birim') }}
                </th>
                <th
                  scope="col"
                  class="pl-sayi"
                >
                  {{ t('plm.fireYuzde') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="(kalem, i) in revizyonDetayKalemler"
                :key="kalem.id ?? i"
              >
                <td>{{ kalem.sira ?? i + 1 }}</td>
                <td>{{ kalem.hammaddeId ?? '-' }}</td>
                <td>
                  <span class="pl-hucre-ana">{{ kalem.hammaddeAd || kalem.aciklama || '-' }}</span>
                  <span
                    v-if="kalem.hammaddeAd && kalem.aciklama"
                    class="pl-hucre-alt"
                  >{{ kalem.aciklama }}</span>
                </td>
                <td class="pl-sayi">
                  {{ kalem.miktar ?? '-' }}
                </td>
                <td>{{ kalem.birim || '-' }}</td>
                <td class="pl-sayi">
                  {{ kalem.fireOrani != null ? `%${formatSayi(kalem.fireOrani)}` : '-' }}
                </td>
              </tr>
              <tr v-if="!revizyonDetayKalemler.length">
                <td colspan="6">
                  {{ t('plm.kalemYok') }}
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
          data-test="revizyon-detay-kapat"
          @click="revizyonDetay.gorunur = false"
        />
      </template>
    </AppDialog>

    <!-- ================= TALEP FORM DIALOG ================= -->
    <AppDialog
      v-model:visible="talepFormGorunur"
      :header="talepForm.id ? t('plm.talepDuzenle') : t('plm.yeniTalep')"
      size="xl"
      data-test="talep-form-dialog"
    >
      <form
        class="form-grid"
        novalidate
        data-test="talep-form"
        @submit.prevent="talepKaydet"
      >
        <FormField
          :label="t('plm.baslik')"
          :required="true"
          :error="talepFormHata.baslik"
        >
          <template #default="{ id, hataId, hatali }">
            <InputText
              :id="id"
              v-model="talepForm.baslik"
              class="w-full"
              :invalid="hatali"
              :aria-describedby="hatali ? hataId : undefined"
              data-test="talep-baslik"
            />
          </template>
        </FormField>

        <FormField :label="t('common.description')">
          <template #default="{ id }">
            <Textarea
              :id="id"
              v-model="talepForm.aciklama"
              rows="2"
              class="w-full"
              data-test="talep-aciklama"
            />
          </template>
        </FormField>

        <div class="form-iki-kolon">
          <FormField :label="t('plm.kaynak')">
            <template #default="{ id, etiketId }">
              <Select
                v-model="talepForm.kaynak"
                :input-id="id"
                :options="talepKaynakSecenekleri"
                option-label="label"
                option-value="value"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="talep-kaynak"
              />
            </template>
          </FormField>
          <FormField :label="t('plm.oncelik')">
            <template #default="{ id, etiketId }">
              <Select
                v-model="talepForm.oncelik"
                :input-id="id"
                :options="oncelikSecenekleri"
                option-label="label"
                option-value="value"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="talep-oncelik"
              />
            </template>
          </FormField>
        </div>

        <div class="form-iki-kolon">
          <FormField :label="t('plm.urun')">
            <template #default="{ id, etiketId }">
              <Select
                v-model="talepForm.urunId"
                :input-id="id"
                :options="urunSecenekleri"
                option-label="label"
                option-value="value"
                filter
                show-clear
                :filter-placeholder="t('plm.urunAra')"
                :placeholder="t('plm.urunSec')"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="talep-urun"
                @filter="urunAra"
                @change="talepUrunDegisti"
              />
            </template>
          </FormField>
          <FormField :label="t('plm.sorumlu')">
            <template #default="{ id, etiketId }">
              <Select
                v-model="talepForm.sorumluKullaniciId"
                :input-id="id"
                :options="kullanicilar"
                option-label="ad"
                option-value="id"
                :placeholder="t('plm.sorumluSec')"
                show-clear
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="talep-sorumlu"
              />
            </template>
          </FormField>
        </div>

        <div class="form-iki-kolon">
          <FormField :label="t('plm.mevcutRevizyon')">
            <template #default="{ id, etiketId }">
              <Select
                v-model="talepForm.mevcutRevizyonId"
                :input-id="id"
                :options="talepRevizyonSecenekleri"
                option-label="label"
                option-value="value"
                show-clear
                :placeholder="t('plm.revizyonSec')"
                :disabled="!talepForm.urunId"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="talep-mevcut-revizyon"
              />
            </template>
          </FormField>
          <FormField
            :label="t('plm.hedefRevizyon')"
            :hint="t('plm.hedefRevizyonIpucu')"
          >
            <template #default="{ id, etiketId }">
              <Select
                v-model="talepForm.hedefRevizyonId"
                :input-id="id"
                :options="talepRevizyonSecenekleri"
                option-label="label"
                option-value="value"
                show-clear
                :placeholder="t('plm.revizyonSec')"
                :disabled="!talepForm.urunId"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="talep-hedef-revizyon"
              />
            </template>
          </FormField>
        </div>

        <FormField :label="t('plm.gerekce')">
          <template #default="{ id }">
            <Textarea
              :id="id"
              v-model="talepForm.gerekce"
              rows="2"
              class="w-full"
              data-test="talep-gerekce"
            />
          </template>
        </FormField>

        <FormField :label="t('plm.etkiAnalizi')">
          <template #default="{ id }">
            <Textarea
              :id="id"
              v-model="talepForm.etkiAnalizi"
              rows="2"
              class="w-full"
              data-test="talep-etki"
            />
          </template>
        </FormField>

        <div class="form-iki-kolon">
          <FormField :label="t('plm.hedefTarih')">
            <template #default="{ id }">
              <DatePicker
                v-model="talepForm.hedefTarih"
                :input-id="id"
                date-format="dd.mm.yy"
                :aria-label="t('plm.hedefTarih')"
                class="w-full"
                data-test="talep-hedef-tarih"
              />
            </template>
          </FormField>
        </div>

        <p
          v-if="talepFormHata.genel"
          class="alan-hata"
          role="alert"
          data-test="talep-form-hata"
        >
          {{ talepFormHata.genel }}
        </p>
      </form>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="talep-form-vazgec"
          @click="talepFormGorunur = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="talepKaydediliyor"
          data-test="talep-kaydet"
          @click="talepKaydet"
        />
      </template>
    </AppDialog>

    <!-- ================= TALEP DETAY DIALOG ================= -->
    <AppDialog
      v-model:visible="talepDetay.gorunur"
      :header="t('plm.talepDetayBaslik')"
      size="lg"
      data-test="talep-detay-dialog"
    >
      <div
        v-if="talepDetay.yukleniyor"
        class="pl-durum"
        role="status"
        aria-live="polite"
      >
        <i
          class="pi pi-spin pi-spinner"
          aria-hidden="true"
        />
        <span>{{ t('plm.detayYukleniyor') }}</span>
      </div>
      <div
        v-else-if="talepDetay.hata"
        class="pl-hata"
        role="alert"
        data-test="talep-detay-hata"
      >
        <span>{{ talepDetay.hata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="talepDetayYenile"
        />
      </div>
      <template v-else-if="talepDetay.talep">
        <div class="pl-detay-ust">
          <div class="pl-etiketler">
            <span class="pl-no">{{ talepDetay.talep.talepNo || '-' }}</span>
            <Tag
              :value="talepDurumEtiketi(talepDetay.talep.durum)"
              :severity="talepDurumSeverity(talepDetay.talep.durum)"
            />
            <Tag
              :value="oncelikEtiketi(talepDetay.talep.oncelik)"
              :severity="oncelikSeverity(talepDetay.talep.oncelik)"
            />
            <Tag
              v-if="talepDetay.talep.kaynak"
              :value="talepKaynakEtiketi(talepDetay.talep.kaynak)"
              severity="secondary"
            />
          </div>
          <div
            v-if="yazabilir"
            class="pl-durum-aksiyonlar"
          >
            <Button
              v-for="gecis in talepGecisleri(talepDetay.talep.durum)"
              :key="gecis.durum"
              :label="t(gecis.labelKey)"
              :icon="gecis.icon"
              size="small"
              :severity="gecis.tehlikeli ? 'danger' : undefined"
              :outlined="gecis.tehlikeli"
              :data-test="`talep-durum-${gecis.durum}`"
              @click="talepDurumAksiyon(talepDetay.talep, gecis)"
            />
          </div>
        </div>

        <h3 class="pl-bolum-baslik">
          {{ talepDetay.talep.baslik || '-' }}
        </h3>

        <dl class="pl-detay-grid">
          <div class="pl-detay-alan">
            <dt>{{ t('plm.urun') }}</dt>
            <dd>{{ talepDetay.talep.urunAd || talepDetay.talep.urunId || '-' }}</dd>
          </div>
          <div class="pl-detay-alan">
            <dt>{{ t('plm.kaynak') }}</dt>
            <dd>{{ talepKaynakEtiketi(talepDetay.talep.kaynak) }}</dd>
          </div>
          <div class="pl-detay-alan">
            <dt>{{ t('plm.mevcutRevizyon') }}</dt>
            <dd>{{ revizyonKoduMetni(talepDetay.talep.mevcutRevizyonId) }}</dd>
          </div>
          <div class="pl-detay-alan">
            <dt>{{ t('plm.hedefRevizyon') }}</dt>
            <dd>{{ revizyonKoduMetni(talepDetay.talep.hedefRevizyonId) }}</dd>
          </div>
          <div class="pl-detay-alan">
            <dt>{{ t('plm.sorumlu') }}</dt>
            <dd>{{ talepDetay.talep.sorumluAd || kullaniciAdi(talepDetay.talep.sorumluKullaniciId) }}</dd>
          </div>
          <div class="pl-detay-alan">
            <dt>{{ t('plm.hedefTarih') }}</dt>
            <dd>{{ formatTarih(talepDetay.talep.hedefTarih) || '-' }}</dd>
          </div>
          <div
            v-if="talepDetay.talep.aciklama"
            class="pl-detay-alan pl-detay-alan--genis"
          >
            <dt>{{ t('common.description') }}</dt>
            <dd class="pl-detay-icerik">
              {{ talepDetay.talep.aciklama }}
            </dd>
          </div>
          <div
            v-if="talepDetay.talep.gerekce"
            class="pl-detay-alan pl-detay-alan--genis"
          >
            <dt>{{ t('plm.gerekce') }}</dt>
            <dd class="pl-detay-icerik">
              {{ talepDetay.talep.gerekce }}
            </dd>
          </div>
          <div
            v-if="talepDetay.talep.etkiAnalizi"
            class="pl-detay-alan pl-detay-alan--genis"
          >
            <dt>{{ t('plm.etkiAnalizi') }}</dt>
            <dd class="pl-detay-icerik">
              {{ talepDetay.talep.etkiAnalizi }}
            </dd>
          </div>
        </dl>
        <p
          v-if="talepDetay.talep.durum === 'ONAYLANDI' && !talepDetay.talep.hedefRevizyonId"
          class="pl-not"
        >
          {{ t('plm.hedefRevizyonYokUyari') }}
        </p>
      </template>
      <template #footer>
        <Button
          :label="t('common.close')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="talep-detay-kapat"
          @click="talepDetay.gorunur = false"
        />
      </template>
    </AppDialog>

    <!-- ================= DOKUMAN FORM DIALOG ================= -->
    <AppDialog
      v-model:visible="dokumanFormGorunur"
      :header="t('plm.yeniDokuman')"
      size="lg"
      data-test="dokuman-form-dialog"
    >
      <form
        class="form-grid"
        novalidate
        data-test="dokuman-form"
        @submit.prevent="dokumanKaydet"
      >
        <FormField
          :label="t('plm.urun')"
          :required="true"
          :error="dokumanFormHata.urunId"
        >
          <template #default="{ id, etiketId }">
            <Select
              v-model="dokumanForm.urunId"
              :input-id="id"
              :options="urunSecenekleri"
              option-label="label"
              option-value="value"
              filter
              :filter-placeholder="t('plm.urunAra')"
              :placeholder="t('plm.urunSec')"
              :aria-labelledby="etiketId"
              class="w-full"
              data-test="dokuman-urun"
              @filter="urunAra"
              @change="dokumanUrunDegisti"
            />
          </template>
        </FormField>

        <div class="form-iki-kolon">
          <FormField
            :label="t('plm.kod')"
            :required="true"
            :error="dokumanFormHata.kod"
          >
            <template #default="{ id, hataId, hatali }">
              <InputText
                :id="id"
                v-model="dokumanForm.kod"
                class="w-full"
                :invalid="hatali"
                :aria-describedby="hatali ? hataId : undefined"
                data-test="dokuman-kod"
              />
            </template>
          </FormField>
          <FormField :label="t('plm.tip')">
            <template #default="{ id, etiketId }">
              <Select
                v-model="dokumanForm.tip"
                :input-id="id"
                :options="dokumanTipSecenekleri"
                option-label="label"
                option-value="value"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="dokuman-tip"
              />
            </template>
          </FormField>
        </div>

        <FormField
          :label="t('plm.ad')"
          :required="true"
          :error="dokumanFormHata.ad"
        >
          <template #default="{ id, hataId, hatali }">
            <InputText
              :id="id"
              v-model="dokumanForm.ad"
              class="w-full"
              :invalid="hatali"
              :aria-describedby="hatali ? hataId : undefined"
              data-test="dokuman-ad"
            />
          </template>
        </FormField>

        <div class="form-iki-kolon">
          <FormField :label="t('plm.revizyon')">
            <template #default="{ id, etiketId }">
              <Select
                v-model="dokumanForm.revizyonId"
                :input-id="id"
                :options="dokumanRevizyonSecenekleri"
                option-label="label"
                option-value="value"
                show-clear
                :placeholder="t('plm.revizyonSec')"
                :disabled="!dokumanForm.urunId"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="dokuman-revizyon"
              />
            </template>
          </FormField>
          <FormField :label="t('plm.belgeId')">
            <template #default="{ id }">
              <InputNumber
                v-model="dokumanForm.belgeId"
                :input-id="id"
                :aria-label="t('plm.belgeId')"
                :min="1"
                :min-fraction-digits="0"
                class="w-full"
                data-test="dokuman-belge"
              />
            </template>
          </FormField>
        </div>

        <FormField :label="t('common.description')">
          <template #default="{ id }">
            <Textarea
              :id="id"
              v-model="dokumanForm.aciklama"
              rows="2"
              class="w-full"
              data-test="dokuman-aciklama"
            />
          </template>
        </FormField>

        <p
          v-if="dokumanFormHata.genel"
          class="alan-hata"
          role="alert"
          data-test="dokuman-form-hata"
        >
          {{ dokumanFormHata.genel }}
        </p>
      </form>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="dokuman-form-vazgec"
          @click="dokumanFormGorunur = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="dokumanKaydediliyor"
          data-test="dokuman-kaydet"
          @click="dokumanKaydet"
        />
      </template>
    </AppDialog>

    <!-- ================= DOKUMAN DETAY DIALOG ================= -->
    <AppDialog
      v-model:visible="dokumanDetay.gorunur"
      :header="t('plm.dokumanDetayBaslik')"
      size="xl"
      data-test="dokuman-detay-dialog"
    >
      <div
        v-if="dokumanDetay.yukleniyor"
        class="pl-durum"
        role="status"
        aria-live="polite"
      >
        <i
          class="pi pi-spin pi-spinner"
          aria-hidden="true"
        />
        <span>{{ t('plm.detayYukleniyor') }}</span>
      </div>
      <div
        v-else-if="dokumanDetay.hata"
        class="pl-hata"
        role="alert"
        data-test="dokuman-detay-hata"
      >
        <span>{{ dokumanDetay.hata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="dokumanDetayYenile"
        />
      </div>
      <template v-else-if="dokumanDetay.dokuman">
        <div class="pl-detay-ust">
          <div class="pl-etiketler">
            <span class="pl-no">{{ dokumanDetay.dokuman.kod || '-' }}</span>
            <Tag
              :value="dokumanDurumEtiketi(dokumanDetay.dokuman.durum)"
              :severity="dokumanDurumSeverity(dokumanDetay.dokuman.durum)"
            />
            <Tag
              v-if="dokumanDetay.dokuman.versiyon"
              :value="t('plm.versiyonDeger', { versiyon: dokumanDetay.dokuman.versiyon })"
              severity="secondary"
            />
          </div>
          <div
            v-if="yazabilir"
            class="pl-durum-aksiyonlar"
          >
            <Button
              v-for="gecis in dokumanGecisleri(dokumanDetay.dokuman.durum)"
              :key="gecis.durum"
              :label="t(gecis.labelKey)"
              :icon="gecis.icon"
              size="small"
              :severity="gecis.tehlikeli ? 'danger' : undefined"
              :outlined="gecis.tehlikeli"
              :data-test="gecis.test"
              @click="dokumanDurumAksiyon(dokumanDetay.dokuman, gecis)"
            />
            <Button
              v-if="dokumanDetay.dokuman.durum !== 'ARSIV'"
              :label="t('plm.yeniVersiyon')"
              icon="pi pi-plus"
              size="small"
              outlined
              data-test="dokuman-yeni-versiyon"
              @click="versiyonDialogAc"
            />
            <Button
              v-if="dokumanDetay.dokuman.durum === 'TASLAK'"
              :label="t('plm.dokumanSil')"
              icon="pi pi-trash"
              size="small"
              text
              severity="danger"
              data-test="dokuman-sil"
              @click="dokumanSilOnayAc(dokumanDetay.dokuman)"
            />
          </div>
        </div>

        <h3 class="pl-bolum-baslik">
          {{ dokumanDetay.dokuman.ad || '-' }}
        </h3>

        <dl class="pl-detay-grid">
          <div class="pl-detay-alan">
            <dt>{{ t('plm.urun') }}</dt>
            <dd>{{ dokumanDetay.dokuman.urunAd || dokumanDetay.dokuman.urunId || '-' }}</dd>
          </div>
          <div class="pl-detay-alan">
            <dt>{{ t('plm.tip') }}</dt>
            <dd>{{ dokumanTipEtiketi(dokumanDetay.dokuman.tip) }}</dd>
          </div>
          <div class="pl-detay-alan">
            <dt>{{ t('plm.versiyon') }}</dt>
            <dd>{{ dokumanDetay.dokuman.versiyon || '-' }}</dd>
          </div>
          <div class="pl-detay-alan">
            <dt>{{ t('plm.belgeId') }}</dt>
            <dd>{{ dokumanDetay.dokuman.belgeId ?? '-' }}</dd>
          </div>
          <div class="pl-detay-alan">
            <dt>{{ t('plm.revizyon') }}</dt>
            <dd>{{ revizyonKoduMetni(dokumanDetay.dokuman.revizyonId) }}</dd>
          </div>
          <div class="pl-detay-alan">
            <dt>{{ t('plm.olusturmaTarihi') }}</dt>
            <dd>{{ formatTarihSaat(dokumanDetay.dokuman.olusturmaTarihi) || '-' }}</dd>
          </div>
          <div
            v-if="dokumanDetay.dokuman.aciklama"
            class="pl-detay-alan pl-detay-alan--genis"
          >
            <dt>{{ t('common.description') }}</dt>
            <dd class="pl-detay-icerik">
              {{ dokumanDetay.dokuman.aciklama }}
            </dd>
          </div>
        </dl>

        <h3 class="pl-bolum-baslik">
          {{ t('plm.versiyonGecmisi') }}
        </h3>
        <div class="pl-tablo-alan">
          <table
            class="pl-tablo"
            data-test="dokuman-gecmis"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('plm.versiyon') }}
                </th>
                <th scope="col">
                  {{ t('plm.kod') }}
                </th>
                <th scope="col">
                  {{ t('plm.ad') }}
                </th>
                <th scope="col">
                  {{ t('plm.durum') }}
                </th>
                <th scope="col">
                  {{ t('plm.olusturmaTarihi') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="(surum, i) in dokumanDetay.gecmis"
                :key="surum.id ?? i"
              >
                <td>{{ surum.versiyon || '-' }}</td>
                <td>{{ surum.kod || '-' }}</td>
                <td>{{ surum.ad || '-' }}</td>
                <td>
                  <Tag
                    :value="dokumanDurumEtiketi(surum.durum)"
                    :severity="dokumanDurumSeverity(surum.durum)"
                  />
                </td>
                <td>{{ formatTarihSaat(surum.olusturmaTarihi) || '-' }}</td>
              </tr>
              <tr v-if="!dokumanDetay.gecmis.length">
                <td colspan="5">
                  {{ t('plm.gecmisYok') }}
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
          data-test="dokuman-detay-kapat"
          @click="dokumanDetay.gorunur = false"
        />
      </template>
    </AppDialog>

    <!-- ================= YENI VERSIYON DIALOG ================= -->
    <AppDialog
      v-model:visible="versiyonDialog.gorunur"
      :header="t('plm.yeniVersiyon')"
      size="md"
      data-test="versiyon-dialog"
    >
      <form
        class="form-grid"
        novalidate
        data-test="versiyon-form"
        @submit.prevent="versiyonKaydet"
      >
        <FormField
          :label="t('plm.ad')"
          :required="true"
          :error="versiyonHata.ad"
        >
          <template #default="{ id, hataId, hatali }">
            <InputText
              :id="id"
              v-model="versiyonForm.ad"
              class="w-full"
              :invalid="hatali"
              :aria-describedby="hatali ? hataId : undefined"
              data-test="versiyon-ad"
            />
          </template>
        </FormField>
        <div class="form-iki-kolon">
          <FormField :label="t('plm.tip')">
            <template #default="{ id, etiketId }">
              <Select
                v-model="versiyonForm.tip"
                :input-id="id"
                :options="dokumanTipSecenekleri"
                option-label="label"
                option-value="value"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="versiyon-tip"
              />
            </template>
          </FormField>
          <FormField :label="t('plm.belgeId')">
            <template #default="{ id }">
              <InputNumber
                v-model="versiyonForm.belgeId"
                :input-id="id"
                :aria-label="t('plm.belgeId')"
                :min="1"
                :min-fraction-digits="0"
                class="w-full"
                data-test="versiyon-belge"
              />
            </template>
          </FormField>
        </div>
        <FormField :label="t('common.description')">
          <template #default="{ id }">
            <Textarea
              :id="id"
              v-model="versiyonForm.aciklama"
              rows="2"
              class="w-full"
              data-test="versiyon-aciklama"
            />
          </template>
        </FormField>
        <p
          v-if="versiyonHata.genel"
          class="alan-hata"
          role="alert"
          data-test="versiyon-form-hata"
        >
          {{ versiyonHata.genel }}
        </p>
      </form>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="versiyon-form-vazgec"
          @click="versiyonDialog.gorunur = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="versiyonKaydediliyor"
          data-test="versiyon-kaydet"
          @click="versiyonKaydet"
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
import { plmAPI } from '../api/index.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { useAuthStore } from '../stores/authStore.js'
import { formatSayi, formatTarih, formatTarihSaat, getLocalDateString } from '../utils/format.js'

const { t } = useI18n()
const toastBildirim = useToastBildirim()
const authStore = useAuthStore()

const yazabilir = computed(() => {
  try {
    return Boolean(authStore.isAdmin || authStore.hasPermission?.('PLM_WRITE'))
  } catch {
    return false
  }
})

const REVIZYON_DURUMLAR = ['TASLAK', 'ONAYDA', 'AKTIF', 'ARSIV', 'IPTAL']
const TALEP_DURUMLAR = ['ACIK', 'INCELEME', 'ONAYDA', 'ONAYLANDI', 'REDDEDILDI', 'UYGULANDI', 'IPTAL']
const TALEP_KAYNAKLAR = ['MUHENDISLIK', 'KALITE', 'URETIM', 'MUSTERI', 'DIGER']
const ONCELIKLER = ['DUSUK', 'NORMAL', 'YUKSEK', 'ACIL']
const DOKUMAN_TIPLERI = ['TEKNIK_RESIM', 'SEME', 'KULLANMA_KILAVUZU', 'TEST_RAPORU', 'DIGER']
const DOKUMAN_DURUMLAR = ['TASLAK', 'YAYINDA', 'ARSIV']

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
  { id: 'revizyonlar', labelKey: 'plm.tabRevizyonlar', icon: 'pi pi-code-branch' },
  { id: 'talepler', labelKey: 'plm.tabTalepler', icon: 'pi pi-inbox' },
  { id: 'dokumanlar', labelKey: 'plm.tabDokumanlar', icon: 'pi pi-file' }
]
const aktifSekme = ref('revizyonlar')

const sekmeSec = (id) => {
  aktifSekme.value = id
  if (id === 'talepler') taleplerYukle()
  if (id === 'dokumanlar') dokumanlarYukle()
}

const sekmeKaydir = (yon) => {
  const i = sekmeler.findIndex((s) => s.id === aktifSekme.value)
  const yeni = (i + yon + sekmeler.length) % sekmeler.length
  sekmeSec(sekmeler[yeni].id)
  requestAnimationFrame(() => {
    const el = document.getElementById(`plm-tab-${sekmeler[yeni].id}`)
    el?.focus?.()
  })
}

const ustAksiyon = computed(() => {
  if (aktifSekme.value === 'revizyonlar') {
    return { labelKey: 'plm.yeniRevizyon', icon: 'pi pi-plus', test: 'plm-yeni-revizyon', calistir: revizyonYeniAc }
  }
  if (aktifSekme.value === 'talepler') {
    return { labelKey: 'plm.yeniTalep', icon: 'pi pi-plus', test: 'plm-yeni-talep', calistir: talepYeniAc }
  }
  if (aktifSekme.value === 'dokumanlar') {
    return { labelKey: 'plm.yeniDokuman', icon: 'pi pi-plus', test: 'plm-yeni-dokuman', calistir: dokumanYeniAc }
  }
  return null
})

/* ------------------------- Etiket yardimcilari ------------------------- */
const revizyonDurumEtiketi = (durum) =>
  ({
    TASLAK: t('plm.revizyonDurumTASLAK'),
    ONAYDA: t('plm.revizyonDurumONAYDA'),
    AKTIF: t('plm.revizyonDurumAKTIF'),
    ARSIV: t('plm.revizyonDurumARSIV'),
    IPTAL: t('plm.revizyonDurumIPTAL')
  })[durum] || durum || '-'

const revizyonDurumSeverity = (durum) =>
  ({
    TASLAK: 'info',
    ONAYDA: 'warn',
    AKTIF: 'success',
    ARSIV: 'secondary',
    IPTAL: 'danger'
  })[durum] || 'secondary'

const talepDurumEtiketi = (durum) =>
  ({
    ACIK: t('plm.talepDurumACIK'),
    INCELEME: t('plm.talepDurumINCELEME'),
    ONAYDA: t('plm.talepDurumONAYDA'),
    ONAYLANDI: t('plm.talepDurumONAYLANDI'),
    REDDEDILDI: t('plm.talepDurumREDDEDILDI'),
    UYGULANDI: t('plm.talepDurumUYGULANDI'),
    IPTAL: t('plm.talepDurumIPTAL')
  })[durum] || durum || '-'

const talepDurumSeverity = (durum) =>
  ({
    ACIK: 'info',
    INCELEME: 'warn',
    ONAYDA: 'warn',
    ONAYLANDI: 'success',
    REDDEDILDI: 'danger',
    UYGULANDI: 'success',
    IPTAL: 'secondary'
  })[durum] || 'secondary'

const talepKaynakEtiketi = (kaynak) =>
  ({
    MUHENDISLIK: t('plm.kaynakMUHENDISLIK'),
    KALITE: t('plm.kaynakKALITE'),
    URETIM: t('plm.kaynakURETIM'),
    MUSTERI: t('plm.kaynakMUSTERI'),
    DIGER: t('plm.kaynakDIGER')
  })[kaynak] || kaynak || '-'

const oncelikEtiketi = (oncelik) =>
  ({
    DUSUK: t('plm.oncelikDUSUK'),
    NORMAL: t('plm.oncelikNORMAL'),
    YUKSEK: t('plm.oncelikYUKSEK'),
    ACIL: t('plm.oncelikACIL')
  })[oncelik] || oncelik || '-'

const oncelikSeverity = (oncelik) =>
  ({ DUSUK: 'secondary', NORMAL: 'info', YUKSEK: 'warn', ACIL: 'danger' })[oncelik] || 'secondary'

const dokumanTipEtiketi = (tip) =>
  ({
    TEKNIK_RESIM: t('plm.tipTEKNIK_RESIM'),
    SEME: t('plm.tipSEME'),
    KULLANMA_KILAVUZU: t('plm.tipKULLANMA_KILAVUZU'),
    TEST_RAPORU: t('plm.tipTEST_RAPORU'),
    DIGER: t('plm.tipDIGER')
  })[tip] || tip || '-'

const dokumanDurumEtiketi = (durum) =>
  ({
    TASLAK: t('plm.dokumanDurumTASLAK'),
    YAYINDA: t('plm.dokumanDurumYAYINDA'),
    ARSIV: t('plm.dokumanDurumARSIV')
  })[durum] || durum || '-'

const dokumanDurumSeverity = (durum) =>
  ({ TASLAK: 'info', YAYINDA: 'success', ARSIV: 'secondary' })[durum] || 'secondary'

const revizyonDurumFiltreSecenekleri = computed(() => [
  { value: '', label: t('plm.tumDurumlar') },
  ...REVIZYON_DURUMLAR.map((d) => ({ value: d, label: revizyonDurumEtiketi(d) }))
])
const talepDurumFiltreSecenekleri = computed(() => [
  { value: '', label: t('plm.tumDurumlar') },
  ...TALEP_DURUMLAR.map((d) => ({ value: d, label: talepDurumEtiketi(d) }))
])
const talepKaynakSecenekleri = computed(() =>
  TALEP_KAYNAKLAR.map((k) => ({ value: k, label: talepKaynakEtiketi(k) }))
)
const oncelikSecenekleri = computed(() =>
  ONCELIKLER.map((o) => ({ value: o, label: oncelikEtiketi(o) }))
)
const dokumanTipFiltreSecenekleri = computed(() => [
  { value: '', label: t('plm.tumTipler') },
  ...DOKUMAN_TIPLERI.map((x) => ({ value: x, label: dokumanTipEtiketi(x) }))
])
const dokumanTipSecenekleri = computed(() =>
  DOKUMAN_TIPLERI.map((x) => ({ value: x, label: dokumanTipEtiketi(x) }))
)
const dokumanDurumFiltreSecenekleri = computed(() => [
  { value: '', label: t('plm.tumDurumlar') },
  ...DOKUMAN_DURUMLAR.map((d) => ({ value: d, label: dokumanDurumEtiketi(d) }))
])

const revizyonDuzenlenebilir = (durum) => ['TASLAK', 'ONAYDA'].includes(durum)
const talepDuzenlenebilir = (durum) => ['ACIK', 'INCELEME', 'ONAYDA'].includes(durum)

/* ------------------------- Ozet / KPI ------------------------- */
const ozet = ref(null)
const ozetYukleniyor = ref(false)
const ozetHata = ref('')

const ozetYukle = async () => {
  ozetYukleniyor.value = true
  ozetHata.value = ''
  try {
    const res = await plmAPI.ozet()
    ozet.value = res?.data || {}
  } catch (e) {
    ozetHata.value = hataMetni(e, t('plm.ozetHata'))
  } finally {
    ozetYukleniyor.value = false
  }
}

/* ------------------------- Urunler + kullanicilar ------------------------- */
const urunler = ref([])

const urunSecenekleri = computed(() =>
  urunler.value.map((u) => ({
    value: u.id,
    label: `${u.kod ? `${u.kod} · ` : ''}${u.ad || ''}`
  }))
)

const urunleriYukle = async (q = '') => {
  try {
    const res = await plmAPI.urunler(q ? { q } : {})
    urunler.value = Array.isArray(res?.data) ? res.data : []
  } catch {
    // Select secenekleri bos kalir.
  }
}

const urunAra = (olay) => {
  const q = typeof olay === 'string' ? olay : olay?.value || ''
  urunleriYukle(String(q || '').trim())
}

const kullanicilar = ref([])
let kullanicilarYuklendi = false

const kullanicilariYukle = async () => {
  if (kullanicilarYuklendi) return
  try {
    const res = await plmAPI.kullanicilar()
    kullanicilar.value = Array.isArray(res?.data) ? res.data : []
    kullanicilarYuklendi = true
  } catch (e) {
    toastBildirim.hata(hataMetni(e, t('plm.kullanicilarHata')))
  }
}

const kullaniciAdi = (id) => {
  if (id == null) return '-'
  const k = kullanicilar.value.find((x) => x.id === id)
  return k?.ad || `#${id}`
}

const revizyonKoduMetni = (id) => {
  if (id == null) return '-'
  const bulunan = [
    ...talepRevizyonlari.value,
    ...dokumanRevizyonlari.value
  ].find((r) => r.id === id)
  return bulunan?.revizyonKodu || `#${id}`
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
  onay.baslik = baslik || t('plm.onayBaslik')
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
    const mesaj = e?.response ? hataMetni(e, t('plm.islemHatasi')) : e?.message || t('plm.islemHatasi')
    toastBildirim.hata(mesaj)
    onay.gorunur = false
  } finally {
    onayYukleniyor.value = false
  }
}

/* ------------------------- Revizyon listesi ------------------------- */
const revizyonlar = ref([])
const revizyonYukleniyor = ref(false)
const revizyonHata = ref('')
const revizyonFiltre = reactive({ q: '', urunId: '', durum: '' })
const revizyonSayfa = ref(0)
const revizyonToplamSayfa = ref(0)
let revizyonAramaZamanlayici = null

const revizyonlarYukle = async () => {
  revizyonYukleniyor.value = true
  revizyonHata.value = ''
  try {
    const params = { sayfa: revizyonSayfa.value, boyut: 20 }
    if (revizyonFiltre.q?.trim()) params.q = revizyonFiltre.q.trim()
    if (revizyonFiltre.urunId !== '' && revizyonFiltre.urunId != null) params.urunId = revizyonFiltre.urunId
    if (revizyonFiltre.durum) params.durum = revizyonFiltre.durum
    const res = await plmAPI.revizyonlar(params)
    const veri = res?.data || {}
    revizyonlar.value = Array.isArray(veri.content) ? veri.content : []
    revizyonToplamSayfa.value = Number(veri.totalPages) || 0
  } catch (e) {
    revizyonHata.value = hataMetni(e, t('plm.revizyonListHata'))
    revizyonlar.value = []
    revizyonToplamSayfa.value = 0
  } finally {
    revizyonYukleniyor.value = false
  }
}

const revizyonFiltreDegisti = () => {
  revizyonSayfa.value = 0
  revizyonlarYukle()
}

const revizyonFiltreTemizle = () => {
  revizyonFiltre.q = ''
  revizyonFiltre.urunId = ''
  revizyonFiltre.durum = ''
  revizyonSayfa.value = 0
  revizyonlarYukle()
}

const revizyonSayfaDegistir = (yeni) => {
  if (yeni < 0 || (revizyonToplamSayfa.value && yeni >= revizyonToplamSayfa.value)) return
  revizyonSayfa.value = yeni
  revizyonlarYukle()
}

watch(
  () => revizyonFiltre.q,
  () => {
    if (revizyonAramaZamanlayici) clearTimeout(revizyonAramaZamanlayici)
    revizyonAramaZamanlayici = setTimeout(() => {
      revizyonSayfa.value = 0
      revizyonlarYukle()
    }, 350)
  }
)

/* ------------------------- Revizyon detay ------------------------- */
const revizyonDetay = reactive({ gorunur: false, yukleniyor: false, hata: '', revizyon: null, kalemler: [] })
const seciliRevizyonId = ref(null)

const revizyonDetayKalemler = computed(() =>
  Array.isArray(revizyonDetay.kalemler) ? revizyonDetay.kalemler : []
)

const revizyonDetayAc = async (id) => {
  seciliRevizyonId.value = id
  revizyonDetay.gorunur = true
  revizyonDetay.yukleniyor = true
  revizyonDetay.hata = ''
  revizyonDetay.revizyon = null
  revizyonDetay.kalemler = []
  try {
    const res = await plmAPI.revizyon(id)
    const veri = res?.data || {}
    revizyonDetay.revizyon = veri.revizyon || veri
    revizyonDetay.kalemler = Array.isArray(veri.kalemler) ? veri.kalemler : Array.isArray(veri.revizyon?.kalemler) ? veri.revizyon.kalemler : []
  } catch (e) {
    revizyonDetay.hata = hataMetni(e, t('plm.revizyonDetayHata'))
  } finally {
    revizyonDetay.yukleniyor = false
  }
}

const revizyonDetayYenile = () => {
  if (seciliRevizyonId.value != null) revizyonDetayAc(seciliRevizyonId.value)
}

/* ------------------------- Revizyon form ------------------------- */
const revizyonFormGorunur = ref(false)
const revizyonKaydediliyor = ref(false)
const revizyonFormHata = reactive({ urunId: '', revizyonKodu: '', ad: '', genel: '' })
let revizyonKalemAnahtar = 0

const yeniBomKalemi = () => ({
  _anahtar: ++revizyonKalemAnahtar,
  hammaddeId: null,
  aciklama: '',
  miktar: 1,
  birim: '',
  fireOrani: 0,
  sira: null
})

const bosRevizyonForm = () => ({
  id: null,
  urunId: '',
  revizyonKodu: '',
  ad: '',
  aciklama: '',
  gecerlilikTarihi: null,
  kalemler: [yeniBomKalemi()]
})
const revizyonForm = reactive(bosRevizyonForm())

const revizyonHatalariTemizle = () => {
  revizyonFormHata.urunId = ''
  revizyonFormHata.revizyonKodu = ''
  revizyonFormHata.ad = ''
  revizyonFormHata.genel = ''
}

const revizyonYeniAc = () => {
  Object.assign(revizyonForm, bosRevizyonForm())
  revizyonHatalariTemizle()
  revizyonFormGorunur.value = true
}

const revizyonKalemEkle = () => {
  revizyonForm.kalemler.push(yeniBomKalemi())
}

const revizyonKalemSil = (i) => {
  if (revizyonForm.kalemler.length <= 1) return
  revizyonForm.kalemler.splice(i, 1)
}

const revizyonDuzenleAc = async (revizyon) => {
  if (!revizyon?.id) return
  try {
    const res = await plmAPI.revizyon(revizyon.id)
    const veri = res?.data || {}
    const kaynak = veri.revizyon || veri
    const kalemler = Array.isArray(veri.kalemler) ? veri.kalemler : Array.isArray(kaynak?.kalemler) ? kaynak.kalemler : []
    Object.assign(revizyonForm, {
      id: kaynak.id ?? revizyon.id,
      urunId: kaynak.urunId ?? '',
      revizyonKodu: kaynak.revizyonKodu || '',
      ad: kaynak.ad || '',
      aciklama: kaynak.aciklama || '',
      gecerlilikTarihi: tariheCevir(kaynak.gecerlilikTarihi),
      kalemler: kalemler.length
        ? kalemler.map((k) => ({
            _anahtar: ++revizyonKalemAnahtar,
            hammaddeId: k.hammaddeId ?? null,
            aciklama: k.aciklama || '',
            miktar: k.miktar ?? 1,
            birim: k.birim || '',
            fireOrani: k.fireOrani ?? 0,
            sira: k.sira ?? null
          }))
        : [yeniBomKalemi()]
    })
    revizyonHatalariTemizle()
    revizyonFormGorunur.value = true
  } catch (e) {
    toastBildirim.hata(hataMetni(e, t('plm.revizyonDetayHata')))
  }
}

const revizyonKaydet = async () => {
  if (revizyonKaydediliyor.value) return
  revizyonFormHata.urunId = revizyonForm.urunId ? '' : t('plm.urunZorunlu')
  revizyonFormHata.revizyonKodu = bosMetin(revizyonForm.revizyonKodu) ? '' : t('plm.revizyonKoduZorunlu')
  revizyonFormHata.ad = bosMetin(revizyonForm.ad) ? '' : t('plm.adZorunlu')
  revizyonFormHata.genel = ''
  for (const kalem of revizyonForm.kalemler) {
    const miktar = Number(kalem.miktar)
    if (!Number.isFinite(miktar) || miktar <= 0) {
      revizyonFormHata.genel = t('plm.kalemMiktarZorunlu')
      break
    }
  }
  if (revizyonFormHata.urunId || revizyonFormHata.revizyonKodu || revizyonFormHata.ad || revizyonFormHata.genel) return

  const govde = {
    urunId: revizyonForm.urunId,
    revizyonKodu: bosMetin(revizyonForm.revizyonKodu),
    ad: bosMetin(revizyonForm.ad),
    aciklama: bosMetin(revizyonForm.aciklama) || null,
    gecerlilikTarihi: tarihParam(revizyonForm.gecerlilikTarihi),
    kalemler: revizyonForm.kalemler.map((k, i) => ({
      hammaddeId: sayiVeyaNull(k.hammaddeId),
      aciklama: bosMetin(k.aciklama) || null,
      miktar: Number(k.miktar),
      birim: bosMetin(k.birim) || null,
      fireOrani: sayiVeyaNull(k.fireOrani),
      sira: k.sira == null || k.sira === '' ? i + 1 : Number(k.sira)
    }))
  }

  revizyonKaydediliyor.value = true
  try {
    const duzenleme = Boolean(revizyonForm.id)
    if (duzenleme) {
      await plmAPI.revizyonGuncelle(revizyonForm.id, govde)
    } else {
      await plmAPI.revizyonOlustur(govde)
    }
    revizyonFormGorunur.value = false
    toastBildirim.basarili(t(duzenleme ? 'plm.revizyonGuncellendi' : 'plm.revizyonOlusturuldu'))
    await Promise.allSettled([revizyonlarYukle(), ozetYukle()])
  } catch (e) {
    revizyonFormHata.genel = hataMetni(e, t('plm.revizyonKaydetHata'))
  } finally {
    revizyonKaydediliyor.value = false
  }
}

const revizyonGecisleri = (durum) => {
  const iptal = {
    durum: 'IPTAL',
    labelKey: 'plm.aksiyonIptal',
    icon: 'pi pi-ban',
    tehlikeli: true,
    onay: true,
    onayKey: 'plm.revizyonIptalOnay'
  }
  const sozluk = {
    TASLAK: [
      { durum: 'ONAYDA', labelKey: 'plm.aksiyonOnayaGonder', icon: 'pi pi-send', onay: false },
      iptal
    ],
    ONAYDA: [
      {
        durum: 'AKTIF',
        labelKey: 'plm.aksiyonAktiflestir',
        icon: 'pi pi-check-circle',
        onay: true,
        onayKey: 'plm.revizyonAktifOnay'
      },
      iptal
    ],
    AKTIF: [
      { durum: 'ARSIV', labelKey: 'plm.aksiyonArsivle', icon: 'pi pi-folder', onay: false }
    ]
  }
  return sozluk[durum] || []
}

const revizyonDurumAksiyon = (revizyon, gecis) => {
  const uygula = async () => {
    let res
    try {
      res = await plmAPI.revizyonDurumGuncelle(revizyon.id, { durum: gecis.durum })
    } catch (e) {
      throw new Error(hataMetni(e, t('plm.revizyonDurumAksiyonHata')))
    }
    const veri = res?.data
    if (veri) {
      const yeni = veri.revizyon || veri
      if (revizyonDetay.revizyon) {
        revizyonDetay.revizyon = { ...revizyonDetay.revizyon, ...yeni }
      }
    } else if (revizyonDetay.revizyon) {
      revizyonDetay.revizyon = { ...revizyonDetay.revizyon, durum: gecis.durum }
    }
    toastBildirim.basarili(t('plm.revizyonDurumGuncellendi'))
    await Promise.allSettled([revizyonlarYukle(), ozetYukle()])
  }
  if (gecis.onay) {
    onayAc({
      baslik: t('plm.onayBaslik'),
      mesaj: t(gecis.onayKey),
      onayLabel: t(gecis.labelKey),
      tehlikeli: gecis.tehlikeli === true,
      islem: uygula
    })
    return
  }
  uygula().catch((e) => toastBildirim.hata(e?.message || t('plm.revizyonDurumAksiyonHata')))
}

/* ------------------------- Talep listesi ------------------------- */
const talepler = ref([])
const talepYukleniyor = ref(false)
const talepHata = ref('')
const talepFiltre = reactive({ q: '', durum: '' })
const talepSayfa = ref(0)
const talepToplamSayfa = ref(0)
let talepAramaZamanlayici = null

const taleplerYukle = async () => {
  talepYukleniyor.value = true
  talepHata.value = ''
  try {
    const params = { sayfa: talepSayfa.value, boyut: 20 }
    if (talepFiltre.q?.trim()) params.q = talepFiltre.q.trim()
    if (talepFiltre.durum) params.durum = talepFiltre.durum
    const res = await plmAPI.talepler(params)
    const veri = res?.data || {}
    talepler.value = Array.isArray(veri.content) ? veri.content : []
    talepToplamSayfa.value = Number(veri.totalPages) || 0
  } catch (e) {
    talepHata.value = hataMetni(e, t('plm.talepListHata'))
    talepler.value = []
    talepToplamSayfa.value = 0
  } finally {
    talepYukleniyor.value = false
  }
}

const talepFiltreDegisti = () => {
  talepSayfa.value = 0
  taleplerYukle()
}

const talepFiltreTemizle = () => {
  talepFiltre.q = ''
  talepFiltre.durum = ''
  talepSayfa.value = 0
  taleplerYukle()
}

const talepSayfaDegistir = (yeni) => {
  if (yeni < 0 || (talepToplamSayfa.value && yeni >= talepToplamSayfa.value)) return
  talepSayfa.value = yeni
  taleplerYukle()
}

watch(
  () => talepFiltre.q,
  () => {
    if (talepAramaZamanlayici) clearTimeout(talepAramaZamanlayici)
    talepAramaZamanlayici = setTimeout(() => {
      talepSayfa.value = 0
      taleplerYukle()
    }, 350)
  }
)

/* ------------------------- Talep form ------------------------- */
const talepFormGorunur = ref(false)
const talepKaydediliyor = ref(false)
const talepFormHata = reactive({ baslik: '', genel: '' })
const talepRevizyonlari = ref([])

const talepRevizyonSecenekleri = computed(() =>
  talepRevizyonlari.value.map((r) => ({
    value: r.id,
    label: `${r.revizyonKodu || ''}${r.ad ? ` · ${r.ad}` : ''}`
  }))
)

const talepRevizyonlariniYukle = async (urunId) => {
  talepRevizyonlari.value = []
  if (!urunId) return
  try {
    const res = await plmAPI.revizyonlar({ urunId, sayfa: 0, boyut: 100 })
    const veri = res?.data || {}
    talepRevizyonlari.value = Array.isArray(veri.content) ? veri.content : []
  } catch {
    // Secenekler bos kalir.
  }
}

const bosTalepForm = () => ({
  id: null,
  baslik: '',
  aciklama: '',
  kaynak: 'MUHENDISLIK',
  urunId: '',
  mevcutRevizyonId: null,
  hedefRevizyonId: null,
  gerekce: '',
  etkiAnalizi: '',
  oncelik: 'NORMAL',
  sorumluKullaniciId: null,
  hedefTarih: null
})
const talepForm = reactive(bosTalepForm())

const talepHatalariTemizle = () => {
  talepFormHata.baslik = ''
  talepFormHata.genel = ''
}

const talepYeniAc = () => {
  Object.assign(talepForm, bosTalepForm())
  talepHatalariTemizle()
  talepRevizyonlari.value = []
  talepFormGorunur.value = true
  kullanicilariYukle()
}

const talepUrunDegisti = () => {
  talepForm.mevcutRevizyonId = null
  talepForm.hedefRevizyonId = null
  talepRevizyonlariniYukle(talepForm.urunId)
}

const talepDuzenleAc = async (talep) => {
  if (!talep?.id) return
  talepFormGorunur.value = true
  kullanicilariYukle()
  try {
    const res = await plmAPI.talep(talep.id)
    const veri = res?.data || {}
    const kaynak = veri.talep || veri
    Object.assign(talepForm, bosTalepForm(), {
      id: kaynak.id ?? talep.id,
      baslik: kaynak.baslik || '',
      aciklama: kaynak.aciklama || '',
      kaynak: kaynak.kaynak || 'MUHENDISLIK',
      urunId: kaynak.urunId ?? '',
      mevcutRevizyonId: kaynak.mevcutRevizyonId ?? null,
      hedefRevizyonId: kaynak.hedefRevizyonId ?? null,
      gerekce: kaynak.gerekce || '',
      etkiAnalizi: kaynak.etkiAnalizi || '',
      oncelik: kaynak.oncelik || 'NORMAL',
      sorumluKullaniciId: kaynak.sorumluKullaniciId ?? null,
      hedefTarih: tariheCevir(kaynak.hedefTarih)
    })
    talepHatalariTemizle()
    await talepRevizyonlariniYukle(talepForm.urunId)
  } catch (e) {
    talepFormGorunur.value = false
    toastBildirim.hata(hataMetni(e, t('plm.talepDetayHata')))
  }
}

const talepKaydet = async () => {
  if (talepKaydediliyor.value) return
  talepFormHata.baslik = bosMetin(talepForm.baslik) ? '' : t('plm.baslikZorunlu')
  talepFormHata.genel = ''
  if (talepFormHata.baslik) return
  const govde = {
    baslik: bosMetin(talepForm.baslik),
    aciklama: bosMetin(talepForm.aciklama) || null,
    kaynak: talepForm.kaynak || 'MUHENDISLIK',
    urunId: sayiVeyaNull(talepForm.urunId),
    mevcutRevizyonId: sayiVeyaNull(talepForm.mevcutRevizyonId),
    hedefRevizyonId: sayiVeyaNull(talepForm.hedefRevizyonId),
    gerekce: bosMetin(talepForm.gerekce) || null,
    etkiAnalizi: bosMetin(talepForm.etkiAnalizi) || null,
    oncelik: talepForm.oncelik || 'NORMAL',
    sorumluKullaniciId: sayiVeyaNull(talepForm.sorumluKullaniciId),
    hedefTarih: tarihParam(talepForm.hedefTarih)
  }
  talepKaydediliyor.value = true
  try {
    const duzenleme = Boolean(talepForm.id)
    if (duzenleme) {
      await plmAPI.talepGuncelle(talepForm.id, govde)
    } else {
      await plmAPI.talepOlustur(govde)
    }
    talepFormGorunur.value = false
    toastBildirim.basarili(t(duzenleme ? 'plm.talepGuncellendi' : 'plm.talepOlusturuldu'))
    await Promise.allSettled([taleplerYukle(), ozetYukle()])
    if (duzenleme && talepDetay.gorunur && talepDetay.talep?.id === talepForm.id) talepDetayAc(talepForm.id)
  } catch (e) {
    talepFormHata.genel = hataMetni(e, t('plm.talepKaydetHata'))
  } finally {
    talepKaydediliyor.value = false
  }
}

/* ------------------------- Talep detay + durum ------------------------- */
const talepDetay = reactive({ gorunur: false, yukleniyor: false, hata: '', talep: null })
const seciliTalepId = ref(null)

const talepDetayAc = async (id) => {
  seciliTalepId.value = id
  talepDetay.gorunur = true
  talepDetay.yukleniyor = true
  talepDetay.hata = ''
  talepDetay.talep = null
  try {
    const res = await plmAPI.talep(id)
    const veri = res?.data || {}
    talepDetay.talep = veri.talep || veri
  } catch (e) {
    talepDetay.hata = hataMetni(e, t('plm.talepDetayHata'))
  } finally {
    talepDetay.yukleniyor = false
  }
}

const talepDetayYenile = () => {
  if (seciliTalepId.value != null) talepDetayAc(seciliTalepId.value)
}

const talepGecisleri = (durum) => {
  const iptal = {
    durum: 'IPTAL',
    labelKey: 'plm.aksiyonIptal',
    icon: 'pi pi-ban',
    tehlikeli: true,
    onay: true,
    onayKey: 'plm.talepIptalOnay'
  }
  const sozluk = {
    ACIK: [
      { durum: 'INCELEME', labelKey: 'plm.aksiyonIncelemeyeAl', icon: 'pi pi-search', onay: false },
      iptal
    ],
    INCELEME: [
      { durum: 'ONAYDA', labelKey: 'plm.aksiyonOnayaGonder', icon: 'pi pi-send', onay: false },
      iptal
    ],
    ONAYDA: [
      { durum: 'ONAYLANDI', labelKey: 'plm.aksiyonOnayla', icon: 'pi pi-check', onay: false },
      {
        durum: 'REDDEDILDI',
        labelKey: 'plm.aksiyonReddet',
        icon: 'pi pi-times-circle',
        tehlikeli: true,
        outlined: true,
        onay: false
      }
    ],
    ONAYLANDI: [
      {
        durum: 'UYGULANDI',
        labelKey: 'plm.aksiyonUygula',
        icon: 'pi pi-check-circle',
        onay: true,
        onayKey: 'plm.talepUygulaOnay'
      }
    ]
  }
  return sozluk[durum] || []
}

const talepDurumAksiyon = (talep, gecis) => {
  const uygula = async () => {
    let res
    try {
      res = await plmAPI.talepDurumGuncelle(talep.id, { durum: gecis.durum })
    } catch (e) {
      throw new Error(hataMetni(e, t('plm.talepDurumAksiyonHata')))
    }
    const veri = res?.data
    if (veri) {
      const yeni = veri.talep || veri
      if (talepDetay.talep) talepDetay.talep = { ...talepDetay.talep, ...yeni }
    } else if (talepDetay.talep) {
      talepDetay.talep = { ...talepDetay.talep, durum: gecis.durum }
    }
    toastBildirim.basarili(t('plm.talepDurumGuncellendi'))
    await Promise.allSettled([taleplerYukle(), ozetYukle()])
  }
  if (gecis.onay) {
    onayAc({
      baslik: t('plm.onayBaslik'),
      mesaj: t(gecis.onayKey),
      onayLabel: t(gecis.labelKey),
      tehlikeli: gecis.tehlikeli === true,
      islem: uygula
    })
    return
  }
  uygula().catch((e) => toastBildirim.hata(e?.message || t('plm.talepDurumAksiyonHata')))
}

/* ------------------------- Dokuman listesi ------------------------- */
const dokumanlar = ref([])
const dokumanYukleniyor = ref(false)
const dokumanHata = ref('')
const dokumanFiltre = reactive({ q: '', urunId: '', tip: '', durum: '' })
const dokumanSayfa = ref(0)
const dokumanToplamSayfa = ref(0)
let dokumanAramaZamanlayici = null

const dokumanlarYukle = async () => {
  dokumanYukleniyor.value = true
  dokumanHata.value = ''
  try {
    const params = { sayfa: dokumanSayfa.value, boyut: 20 }
    if (dokumanFiltre.q?.trim()) params.q = dokumanFiltre.q.trim()
    if (dokumanFiltre.urunId !== '' && dokumanFiltre.urunId != null) params.urunId = dokumanFiltre.urunId
    if (dokumanFiltre.tip) params.tip = dokumanFiltre.tip
    if (dokumanFiltre.durum) params.durum = dokumanFiltre.durum
    const res = await plmAPI.dokumanlar(params)
    const veri = res?.data || {}
    dokumanlar.value = Array.isArray(veri.content) ? veri.content : []
    dokumanToplamSayfa.value = Number(veri.totalPages) || 0
  } catch (e) {
    dokumanHata.value = hataMetni(e, t('plm.dokumanListHata'))
    dokumanlar.value = []
    dokumanToplamSayfa.value = 0
  } finally {
    dokumanYukleniyor.value = false
  }
}

const dokumanFiltreDegisti = () => {
  dokumanSayfa.value = 0
  dokumanlarYukle()
}

const dokumanFiltreTemizle = () => {
  dokumanFiltre.q = ''
  dokumanFiltre.urunId = ''
  dokumanFiltre.tip = ''
  dokumanFiltre.durum = ''
  dokumanSayfa.value = 0
  dokumanlarYukle()
}

const dokumanSayfaDegistir = (yeni) => {
  if (yeni < 0 || (dokumanToplamSayfa.value && yeni >= dokumanToplamSayfa.value)) return
  dokumanSayfa.value = yeni
  dokumanlarYukle()
}

watch(
  () => dokumanFiltre.q,
  () => {
    if (dokumanAramaZamanlayici) clearTimeout(dokumanAramaZamanlayici)
    dokumanAramaZamanlayici = setTimeout(() => {
      dokumanSayfa.value = 0
      dokumanlarYukle()
    }, 350)
  }
)

/* ------------------------- Dokuman form ------------------------- */
const dokumanFormGorunur = ref(false)
const dokumanKaydediliyor = ref(false)
const dokumanFormHata = reactive({ urunId: '', kod: '', ad: '', genel: '' })
const dokumanRevizyonlari = ref([])

const dokumanRevizyonSecenekleri = computed(() =>
  dokumanRevizyonlari.value.map((r) => ({
    value: r.id,
    label: `${r.revizyonKodu || ''}${r.ad ? ` · ${r.ad}` : ''}`
  }))
)

const dokumanRevizyonlariniYukle = async (urunId) => {
  dokumanRevizyonlari.value = []
  if (!urunId) return
  try {
    const res = await plmAPI.revizyonlar({ urunId, sayfa: 0, boyut: 100 })
    const veri = res?.data || {}
    dokumanRevizyonlari.value = Array.isArray(veri.content) ? veri.content : []
  } catch {
    // Secenekler bos kalir.
  }
}

const bosDokumanForm = () => ({
  urunId: '',
  kod: '',
  ad: '',
  tip: 'TEKNIK_RESIM',
  revizyonId: null,
  belgeId: null,
  aciklama: ''
})
const dokumanForm = reactive(bosDokumanForm())

const dokumanYeniAc = () => {
  Object.assign(dokumanForm, bosDokumanForm())
  dokumanFormHata.urunId = ''
  dokumanFormHata.kod = ''
  dokumanFormHata.ad = ''
  dokumanFormHata.genel = ''
  dokumanRevizyonlari.value = []
  dokumanFormGorunur.value = true
}

const dokumanUrunDegisti = () => {
  dokumanForm.revizyonId = null
  dokumanRevizyonlariniYukle(dokumanForm.urunId)
}

const dokumanKaydet = async () => {
  if (dokumanKaydediliyor.value) return
  dokumanFormHata.urunId = dokumanForm.urunId ? '' : t('plm.urunZorunlu')
  dokumanFormHata.kod = bosMetin(dokumanForm.kod) ? '' : t('plm.kodZorunlu')
  dokumanFormHata.ad = bosMetin(dokumanForm.ad) ? '' : t('plm.adZorunlu')
  dokumanFormHata.genel = ''
  if (dokumanFormHata.urunId || dokumanFormHata.kod || dokumanFormHata.ad) return
  const govde = {
    urunId: dokumanForm.urunId,
    kod: bosMetin(dokumanForm.kod),
    ad: bosMetin(dokumanForm.ad),
    tip: dokumanForm.tip || 'TEKNIK_RESIM',
    revizyonId: sayiVeyaNull(dokumanForm.revizyonId),
    belgeId: sayiVeyaNull(dokumanForm.belgeId),
    aciklama: bosMetin(dokumanForm.aciklama) || null
  }
  dokumanKaydediliyor.value = true
  try {
    await plmAPI.dokumanOlustur(govde)
    dokumanFormGorunur.value = false
    toastBildirim.basarili(t('plm.dokumanOlusturuldu'))
    await Promise.allSettled([dokumanlarYukle(), ozetYukle()])
  } catch (e) {
    dokumanFormHata.genel = hataMetni(e, t('plm.dokumanKaydetHata'))
  } finally {
    dokumanKaydediliyor.value = false
  }
}

/* ------------------------- Dokuman detay + durum + gecmis ------------------------- */
const dokumanDetay = reactive({ gorunur: false, yukleniyor: false, hata: '', dokuman: null, gecmis: [] })
const seciliDokumanId = ref(null)

const dokumanGecmisiYukle = async (id) => {
  try {
    const res = await plmAPI.dokumanGecmis(id)
    const veri = res?.data
    dokumanDetay.gecmis = Array.isArray(veri) ? veri : Array.isArray(veri?.content) ? veri.content : []
  } catch {
    dokumanDetay.gecmis = []
  }
}

const dokumanDetayAc = async (id) => {
  seciliDokumanId.value = id
  dokumanDetay.gorunur = true
  dokumanDetay.yukleniyor = true
  dokumanDetay.hata = ''
  dokumanDetay.dokuman = null
  dokumanDetay.gecmis = []
  try {
    const [detayRes] = await Promise.allSettled([plmAPI.dokuman(id), dokumanGecmisiYukle(id)])
    if (detayRes.status === 'rejected') throw detayRes.reason
    const veri = detayRes.value?.data || {}
    dokumanDetay.dokuman = veri.dokuman || veri
  } catch (e) {
    dokumanDetay.hata = hataMetni(e, t('plm.dokumanDetayHata'))
  } finally {
    dokumanDetay.yukleniyor = false
  }
}

const dokumanDetayYenile = () => {
  if (seciliDokumanId.value != null) dokumanDetayAc(seciliDokumanId.value)
}

const dokumanGecisleri = (durum) => {
  const sozluk = {
    TASLAK: [
      {
        durum: 'YAYINDA',
        labelKey: 'plm.aksiyonYayinla',
        icon: 'pi pi-send',
        test: 'dokuman-yayinla',
        onay: true,
        onayKey: 'plm.dokumanYayinOnay'
      },
      {
        durum: 'ARSIV',
        labelKey: 'plm.aksiyonArsivle',
        icon: 'pi pi-folder',
        test: 'dokuman-arsivle',
        onay: true,
        onayKey: 'plm.dokumanArsivOnay'
      }
    ],
    YAYINDA: [
      {
        durum: 'ARSIV',
        labelKey: 'plm.aksiyonArsivle',
        icon: 'pi pi-folder',
        test: 'dokuman-arsivle',
        onay: true,
        onayKey: 'plm.dokumanArsivOnay'
      }
    ]
  }
  return sozluk[durum] || []
}

const dokumanDurumAksiyon = (dokuman, gecis) => {
  const uygula = async () => {
    let res
    try {
      res = await plmAPI.dokumanDurumGuncelle(dokuman.id, { durum: gecis.durum })
    } catch (e) {
      throw new Error(hataMetni(e, t('plm.dokumanDurumAksiyonHata')))
    }
    const veri = res?.data
    if (veri) {
      const yeni = veri.dokuman || veri
      if (dokumanDetay.dokuman) dokumanDetay.dokuman = { ...dokumanDetay.dokuman, ...yeni }
    } else if (dokumanDetay.dokuman) {
      dokumanDetay.dokuman = { ...dokumanDetay.dokuman, durum: gecis.durum }
    }
    toastBildirim.basarili(t('plm.dokumanDurumGuncellendi'))
    await Promise.allSettled([dokumanlarYukle(), ozetYukle()])
  }
  if (gecis.onay) {
    onayAc({
      baslik: t('plm.onayBaslik'),
      mesaj: t(gecis.onayKey),
      onayLabel: t(gecis.labelKey),
      tehlikeli: gecis.durum === 'ARSIV',
      islem: uygula
    })
    return
  }
  uygula().catch((e) => toastBildirim.hata(e?.message || t('plm.dokumanDurumAksiyonHata')))
}

const dokumanSilOnayAc = (dokuman) => {
  onayAc({
    baslik: t('plm.dokumanSil'),
    mesaj: t('plm.dokumanSilOnay'),
    onayLabel: t('common.delete'),
    tehlikeli: true,
    islem: async () => {
      try {
        await plmAPI.dokumanSil(dokuman.id)
      } catch (e) {
        throw new Error(hataMetni(e, t('plm.dokumanSilHata')))
      }
      dokumanDetay.gorunur = false
      toastBildirim.basarili(t('plm.dokumanSilindi'))
      await Promise.allSettled([dokumanlarYukle(), ozetYukle()])
    }
  })
}

/* ------------------------- Yeni versiyon ------------------------- */
const versiyonDialog = reactive({ gorunur: false, dokumanId: null })
const versiyonKaydediliyor = ref(false)
const versiyonHata = reactive({ ad: '', genel: '' })
const versiyonForm = reactive({ ad: '', tip: 'TEKNIK_RESIM', belgeId: null, aciklama: '' })

const versiyonDialogAc = () => {
  if (!dokumanDetay.dokuman) return
  versiyonHata.ad = ''
  versiyonHata.genel = ''
  Object.assign(versiyonForm, {
    ad: dokumanDetay.dokuman.ad || '',
    tip: dokumanDetay.dokuman.tip || 'TEKNIK_RESIM',
    belgeId: dokumanDetay.dokuman.belgeId ?? null,
    aciklama: ''
  })
  versiyonDialog.dokumanId = dokumanDetay.dokuman.id
  versiyonDialog.gorunur = true
}

const versiyonKaydet = async () => {
  if (versiyonKaydediliyor.value) return
  versiyonHata.ad = bosMetin(versiyonForm.ad) ? '' : t('plm.adZorunlu')
  versiyonHata.genel = ''
  if (versiyonHata.ad) return
  const govde = {
    ad: bosMetin(versiyonForm.ad),
    tip: versiyonForm.tip || 'TEKNIK_RESIM',
    belgeId: sayiVeyaNull(versiyonForm.belgeId),
    aciklama: bosMetin(versiyonForm.aciklama) || null
  }
  versiyonKaydediliyor.value = true
  try {
    const res = await plmAPI.dokumanYeniVersiyon(versiyonDialog.dokumanId, govde)
    const veri = res?.data || {}
    const yeni = veri.dokuman || veri
    versiyonDialog.gorunur = false
    toastBildirim.basarili(t('plm.yeniVersiyonOlusturuldu'))
    await Promise.allSettled([dokumanlarYukle(), ozetYukle()])
    const yeniId = yeni?.id ?? versiyonDialog.dokumanId
    if (yeni?.id) {
      dokumanDetay.dokuman = { ...dokumanDetay.dokuman, ...yeni }
    }
    await dokumanGecmisiYukle(yeniId)
  } catch (e) {
    versiyonHata.genel = hataMetni(e, t('plm.yeniVersiyonHata'))
  } finally {
    versiyonKaydediliyor.value = false
  }
}

onMounted(() => {
  ozetYukle()
  revizyonlarYukle()
  urunleriYukle()
})

onUnmounted(() => {
  if (revizyonAramaZamanlayici) clearTimeout(revizyonAramaZamanlayici)
  if (talepAramaZamanlayici) clearTimeout(talepAramaZamanlayici)
  if (dokumanAramaZamanlayici) clearTimeout(dokumanAramaZamanlayici)
})
</script>

<style scoped>
.pl-sayfa {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
  min-width: 0;
}
.pl-sekmeler {
  display: flex;
  gap: var(--space-1);
  border-bottom: 1px solid var(--border);
  overflow-x: auto;
}
.pl-sekme {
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
.pl-sekme:hover {
  color: var(--text-primary);
}
.pl-sekme--aktif {
  color: var(--accent-text);
  border-bottom-color: var(--accent);
  font-weight: var(--weight-semibold);
}
.pl-sekme:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.pl-panel {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  min-width: 0;
}
.pl-kpi-grid {
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  gap: var(--space-3);
}
.pl-filtreler {
  display: grid;
  gap: var(--space-3);
  align-items: end;
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
}
.pl-filtreler--iki {
  grid-template-columns: minmax(180px, 1fr) minmax(160px, 220px) auto;
}
.pl-filtreler--dort {
  grid-template-columns: minmax(180px, 1fr) repeat(3, minmax(140px, 190px)) auto;
}
.pl-filtreler:not(.pl-filtreler--iki):not(.pl-filtreler--dort) {
  grid-template-columns: minmax(180px, 1fr) minmax(160px, 220px) minmax(160px, 220px) auto;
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
.pl-hata {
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
.pl-hata span {
  flex: 1 1 200px;
  min-width: 0;
  overflow-wrap: anywhere;
}
.pl-iskelet {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.pl-liste {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.pl-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
  min-width: 0;
}
.pl-kart-ust {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.pl-kart-baslik {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
}
.pl-no {
  font-size: var(--font-xs);
  font-weight: var(--weight-bold);
  color: var(--accent-text);
  font-variant-numeric: tabular-nums;
}
.pl-ad {
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.pl-etiketler {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  flex-wrap: wrap;
}
.pl-kart-meta {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-wrap: wrap;
  font-size: var(--font-xs);
  color: var(--text-secondary);
}
.pl-meta {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  min-width: 0;
  overflow-wrap: anywhere;
}
.pl-meta i {
  color: var(--text-muted);
}
.pl-kart-aksiyonlar {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
  padding-top: var(--space-2);
  border-top: 1px solid var(--border);
}
.pl-sayfalama {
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
.pl-tablo-alan {
  overflow-x: auto;
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
}
.pl-tablo {
  width: 100%;
  border-collapse: collapse;
  font-size: var(--font-sm);
}
.pl-tablo th,
.pl-tablo td {
  padding: var(--space-2) var(--space-3);
  border-bottom: 1px solid var(--border);
  text-align: left;
  vertical-align: top;
}
.pl-tablo tbody tr:last-child > td {
  border-bottom: 0;
}
.pl-tablo thead th {
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  color: var(--text-muted);
  white-space: nowrap;
}
.pl-hucre-ana {
  display: block;
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.pl-hucre-alt {
  display: block;
  font-size: var(--font-xs);
  color: var(--text-muted);
  overflow-wrap: anywhere;
}
.pl-sayi {
  text-align: right;
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}
.pl-durum {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-4);
  color: var(--text-secondary);
  font-size: var(--font-sm);
}
.pl-detay-ust {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.pl-durum-aksiyonlar {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
}
.pl-bolum-baslik {
  margin: var(--space-3) 0 0;
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.pl-detay-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-3);
  margin: 0;
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
}
.pl-detay-alan {
  min-width: 0;
}
.pl-detay-alan--genis {
  grid-column: 1 / -1;
}
.pl-detay-alan dt {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.pl-detay-alan dd {
  margin: var(--space-1) 0 0;
  font-size: var(--font-sm);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.pl-detay-icerik {
  white-space: pre-wrap;
  line-height: 1.5;
}
.pl-not {
  margin: 0;
  padding: var(--space-2) var(--space-3);
  border: 1px solid var(--warning-border);
  border-radius: var(--radius-sm);
  background: var(--warning-soft);
  color: var(--warning-on-soft);
  font-size: var(--font-xs);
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
.pl-fieldset {
  margin: 0;
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  min-width: 0;
}
.pl-legend {
  padding: 0 var(--space-1);
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
}
.pl-kalem-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  padding: var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: var(--bg-card);
  min-width: 0;
}
.pl-kalem-ust {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-2);
}
.pl-kalem-baslik {
  font-size: var(--font-sm);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
}
.pl-kalem-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: var(--space-2) var(--space-3);
}
.pl-kalem-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
}
.pl-kalem-alan--genis {
  grid-column: span 2;
}
@media (max-width: 1200px) {
  .pl-kpi-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}
@media (max-width: 900px) {
  .pl-kalem-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .pl-filtreler--iki,
  .pl-filtreler--dort,
  .pl-filtreler:not(.pl-filtreler--iki):not(.pl-filtreler--dort) {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
@media (max-width: 640px) {
  .pl-kpi-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .pl-filtreler--iki,
  .pl-filtreler--dort,
  .pl-filtreler:not(.pl-filtreler--iki):not(.pl-filtreler--dort) {
    grid-template-columns: 1fr;
  }
  .pl-filtreler .filtre-alan--temizle {
    justify-self: start;
  }
  .form-iki-kolon,
  .pl-detay-grid,
  .pl-kalem-grid {
    grid-template-columns: 1fr;
  }
  .pl-kalem-alan--genis {
    grid-column: auto;
  }
  .pl-kart-aksiyonlar :deep(.p-button),
  .pl-durum-aksiyonlar :deep(.p-button) {
    min-height: var(--dokunma-hedef);
  }
}
@media (prefers-reduced-motion: reduce) {
  .pl-sekme {
    transition: none;
  }
}
</style>
