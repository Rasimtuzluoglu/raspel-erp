<template>
  <div class="ot-sayfa">
    <PageHeader
      :title="t('otomasyon.title')"
      :description="t('otomasyon.subtitle')"
      icon="pi pi-play-circle"
    >
      <template #actions>
        <Button
          v-if="yazabilir"
          :label="t('otomasyon.kuyruguIsle')"
          icon="pi pi-play"
          outlined
          :loading="kuyrukIsleniyor"
          data-test="otomasyon-kuyruk-isle"
          @click="kuyruguIsle"
        />
        <Button
          v-if="yazabilir"
          :label="t('otomasyon.yeniKural')"
          icon="pi pi-plus"
          data-test="otomasyon-yeni-kural"
          @click="kuralYeniAc"
        />
      </template>
    </PageHeader>

    <!-- Sekmeler -->
    <div
      class="ot-sekmeler"
      role="tablist"
      :aria-label="t('otomasyon.title')"
    >
      <button
        v-for="sekme in sekmeler"
        :id="`otomasyon-tab-${sekme.id}`"
        :key="sekme.id"
        type="button"
        role="tab"
        class="ot-sekme"
        :class="{ 'ot-sekme--aktif': aktifSekme === sekme.id }"
        :aria-selected="aktifSekme === sekme.id ? 'true' : 'false'"
        :aria-controls="`otomasyon-panel-${sekme.id}`"
        :tabindex="aktifSekme === sekme.id ? 0 : -1"
        :data-test="`otomasyon-tab-${sekme.id}`"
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
      class="ot-hata"
      role="alert"
      data-test="otomasyon-ozet-hata"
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
      class="ot-kpi-grid"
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
      class="ot-kpi-grid"
      data-test="otomasyon-kpi"
    >
      <KpiKart
        :baslik="t('otomasyon.kpiToplamKural')"
        :deger="ozet?.toplamKural ?? 0"
        icon="pi pi-sliders-h"
        ton="vurgu"
        :para-birimi="false"
        data-test="kpi-toplam-kural"
      >
        <template #alt>
          {{ t('otomasyon.kpiPasifAlt', { sayi: ozet?.pasifKural ?? 0 }) }}
        </template>
      </KpiKart>
      <KpiKart
        :baslik="t('otomasyon.kpiAktifKural')"
        :deger="ozet?.aktifKural ?? 0"
        icon="pi pi-check-circle"
        ton="basari"
        :para-birimi="false"
        data-test="kpi-aktif-kural"
      />
      <KpiKart
        :baslik="t('otomasyon.kpiBekleyenOlay')"
        :deger="ozet?.bekleyenOlay ?? 0"
        icon="pi pi-clock"
        ton="uyari"
        :para-birimi="false"
        data-test="kpi-bekleyen-olay"
      />
      <KpiKart
        :baslik="t('otomasyon.kpiIslenenOlay')"
        :deger="ozet?.islenenOlay ?? 0"
        icon="pi pi-check"
        ton="bilgi"
        :para-birimi="false"
        data-test="kpi-islenen-olay"
      />
      <KpiKart
        :baslik="t('otomasyon.kpiHataOlay')"
        :deger="ozet?.hataOlay ?? 0"
        icon="pi pi-exclamation-triangle"
        ton="tehlike"
        :para-birimi="false"
        data-test="kpi-hata-olay"
      />
      <KpiKart
        :baslik="t('otomasyon.kpiToplamCalisma')"
        :deger="ozet?.toplamCalisma ?? 0"
        icon="pi pi-history"
        ton="bilgi"
        :para-birimi="false"
        data-test="kpi-toplam-calisma"
      />
      <KpiKart
        :baslik="t('otomasyon.kpiBasariliCalisma')"
        :deger="ozet?.basariliCalisma ?? 0"
        icon="pi pi-check-circle"
        ton="basari"
        :para-birimi="false"
        data-test="kpi-basarili-calisma"
      />
      <KpiKart
        :baslik="t('otomasyon.kpiHataliCalisma')"
        :deger="ozet?.hataliCalisma ?? 0"
        icon="pi pi-times-circle"
        ton="tehlike"
        :para-birimi="false"
        data-test="kpi-hatali-calisma"
      />
      <KpiKart
        :baslik="t('otomasyon.kpiSon24Saat')"
        :deger="ozet?.son24SaatCalisma ?? 0"
        icon="pi pi-chart-line"
        ton="vurgu"
        :para-birimi="false"
        data-test="kpi-son-24-saat"
      />
    </div>

    <!-- ================= KURALLAR ================= -->
    <section
      v-if="aktifSekme === 'kurallar'"
      id="otomasyon-panel-kurallar"
      class="ot-panel"
      role="tabpanel"
      aria-labelledby="otomasyon-tab-kurallar"
    >
      <div class="ot-filtreler ot-filtreler--uc">
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="kural-filtre-arama"
          >{{ t('otomasyon.filtreAra') }}</label>
          <span class="filtre-girdi">
            <i
              class="pi pi-search"
              aria-hidden="true"
            />
            <InputText
              id="kural-filtre-arama"
              v-model="kuralFiltre.q"
              class="w-full"
              :placeholder="t('otomasyon.kuralAraPlaceholder')"
              data-test="kural-filtre-arama"
            />
          </span>
        </div>
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="kural-filtre-durum"
          >{{ t('otomasyon.durum') }}</label>
          <Select
            v-model="kuralFiltre.durum"
            input-id="kural-filtre-durum"
            :options="kuralDurumFiltreSecenekleri"
            option-label="label"
            option-value="value"
            :aria-label="t('otomasyon.durum')"
            class="w-full"
            data-test="kural-filtre-durum"
            @change="kuralFiltreDegisti"
          />
        </div>
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="kural-filtre-varlik"
          >{{ t('otomasyon.varlikTuru') }}</label>
          <Select
            v-model="kuralFiltre.varlikTuru"
            input-id="kural-filtre-varlik"
            :options="varlikFiltreSecenekleri"
            option-label="label"
            option-value="value"
            :aria-label="t('otomasyon.varlikTuru')"
            class="w-full"
            data-test="kural-filtre-varlik"
            @change="kuralFiltreDegisti"
          />
        </div>
        <div class="filtre-alan filtre-alan--temizle">
          <Button
            :label="t('otomasyon.filtreTemizle')"
            icon="pi pi-filter-slash"
            text
            size="small"
            data-test="kural-filtre-temizle"
            @click="kuralFiltreTemizle"
          />
        </div>
      </div>

      <div
        v-if="kuralHata"
        class="ot-hata"
        role="alert"
        data-test="kural-list-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ kuralHata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="kurallariYukle"
        />
      </div>
      <div
        v-else-if="kuralYukleniyor && !kurallar.length"
        class="ot-iskelet"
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
        v-else-if="!kurallar.length"
        yuzey
        icon="pi pi-play-circle"
        :message="t('otomasyon.kuralListeBos')"
        :sub-message="t('otomasyon.kuralListeBosAlt')"
        data-test="kural-liste-bos"
      />
      <template v-else>
        <ul
          class="ot-liste"
          data-test="kural-listesi"
        >
          <li
            v-for="kural in kurallar"
            :key="kural.id"
            class="ot-kart"
            :data-test="`kural-satir-${kural.id}`"
          >
            <div class="ot-kart-ust">
              <div class="ot-kart-baslik">
                <code class="ot-no">{{ kural.kuralNo || '-' }}</code>
                <strong class="ot-ad">{{ kural.ad || '-' }}</strong>
              </div>
              <div class="ot-etiketler">
                <Tag
                  :value="varlikTurEtiketi(kural.varlikTuru)"
                  severity="info"
                />
                <Tag
                  :value="olayEtiketi(kural.olay)"
                  severity="secondary"
                />
                <Tag
                  :value="kuralDurumEtiketi(kural.durum)"
                  :severity="kural.durum === 'AKTIF' ? 'success' : 'secondary'"
                />
              </div>
            </div>
            <p
              v-if="kural.aciklama"
              class="ot-aciklama"
            >
              {{ kural.aciklama }}
            </p>
            <div class="ot-kart-meta">
              <span class="ot-meta">
                <i
                  class="pi pi-sitemap"
                  aria-hidden="true"
                />
                {{ t('otomasyon.kuralKosulSayisi', { sayi: kural.kosulSayisi ?? 0 }) }}
              </span>
              <span class="ot-meta">
                <i
                  class="pi pi-bolt"
                  aria-hidden="true"
                />
                {{ t('otomasyon.kuralAksiyonSayisi', { sayi: kural.aksiyonSayisi ?? 0 }) }}
              </span>
              <span class="ot-meta">
                <i
                  class="pi pi-flag"
                  aria-hidden="true"
                />
                {{ t('otomasyon.kuralOncelik', { deger: kural.oncelik ?? 0 }) }}
              </span>
            </div>
            <div class="ot-kart-aksiyonlar">
              <Button
                v-if="yazabilir"
                :label="t('common.edit')"
                icon="pi pi-pencil"
                size="small"
                outlined
                :data-test="`kural-duzenle-${kural.id}`"
                @click="kuralDuzenleAc(kural)"
              />
              <Button
                v-if="yazabilir"
                :label="kural.durum === 'AKTIF' ? t('otomasyon.kuralPasiflestir') : t('otomasyon.kuralAktiflestir')"
                :icon="kural.durum === 'AKTIF' ? 'pi pi-pause' : 'pi pi-play'"
                size="small"
                outlined
                :loading="kuralDurumIsleniyor === kural.id"
                :data-test="`kural-durum-${kural.id}`"
                @click="kuralDurumDegistir(kural)"
              />
              <Button
                v-if="yazabilir"
                :label="t('otomasyon.dene')"
                icon="pi pi-play-circle"
                size="small"
                outlined
                :data-test="`kural-dene-${kural.id}`"
                @click="deneAc(kural)"
              />
              <Button
                :label="t('otomasyon.gecmis')"
                icon="pi pi-history"
                size="small"
                outlined
                :data-test="`kural-gecmis-${kural.id}`"
                @click="kuralGecmisAc(kural)"
              />
              <Button
                v-if="yazabilir"
                :label="t('common.delete')"
                icon="pi pi-trash"
                size="small"
                text
                severity="danger"
                :data-test="`kural-sil-${kural.id}`"
                @click="kuralSilOnayAc(kural)"
              />
            </div>
          </li>
        </ul>
        <div
          v-if="kuralToplamSayfa > 1"
          class="ot-sayfalama"
          data-test="kural-sayfalama"
        >
          <Button
            icon="pi pi-chevron-left"
            :aria-label="t('otomasyon.sayfaOnceki')"
            outlined
            size="small"
            :disabled="kuralSayfa <= 0"
            data-test="kural-sayfa-onceki"
            @click="kuralSayfaDegistir(kuralSayfa - 1)"
          />
          <span class="sayfa-bilgi">
            {{ t('otomasyon.sayfaBilgi', { sayfa: kuralSayfa + 1, toplam: kuralToplamSayfa }) }}
          </span>
          <Button
            icon="pi pi-chevron-right"
            :aria-label="t('otomasyon.sayfaSonraki')"
            outlined
            size="small"
            :disabled="kuralSayfa + 1 >= kuralToplamSayfa"
            data-test="kural-sayfa-sonraki"
            @click="kuralSayfaDegistir(kuralSayfa + 1)"
          />
        </div>
      </template>
    </section>

    <!-- ================= OLAY KUYRUGU ================= -->
    <section
      v-else-if="aktifSekme === 'olaylar'"
      id="otomasyon-panel-olaylar"
      class="ot-panel"
      role="tabpanel"
      aria-labelledby="otomasyon-tab-olaylar"
    >
      <div class="ot-filtreler ot-filtreler--olay">
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="olay-filtre-arama"
          >{{ t('otomasyon.filtreAra') }}</label>
          <span class="filtre-girdi">
            <i
              class="pi pi-search"
              aria-hidden="true"
            />
            <InputText
              id="olay-filtre-arama"
              v-model="olayFiltre.q"
              class="w-full"
              :placeholder="t('otomasyon.olayAraPlaceholder')"
              data-test="olay-filtre-arama"
            />
          </span>
        </div>
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="olay-filtre-durum"
          >{{ t('otomasyon.durum') }}</label>
          <Select
            v-model="olayFiltre.durum"
            input-id="olay-filtre-durum"
            :options="olayDurumFiltreSecenekleri"
            option-label="label"
            option-value="value"
            :aria-label="t('otomasyon.durum')"
            class="w-full"
            data-test="olay-filtre-durum"
            @change="olayFiltreDegisti"
          />
        </div>
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="olay-filtre-varlik"
          >{{ t('otomasyon.varlikTuru') }}</label>
          <Select
            v-model="olayFiltre.varlikTuru"
            input-id="olay-filtre-varlik"
            :options="varlikFiltreSecenekleri"
            option-label="label"
            option-value="value"
            :aria-label="t('otomasyon.varlikTuru')"
            class="w-full"
            data-test="olay-filtre-varlik"
            @change="olayFiltreDegisti"
          />
        </div>
        <div class="filtre-alan filtre-alan--temizle">
          <Button
            v-if="yazabilir"
            :label="t('otomasyon.olayYayinla')"
            icon="pi pi-send"
            data-test="olay-yayinla-ac"
            @click="olayYayinlaAc"
          />
        </div>
      </div>

      <div
        v-if="olayHata"
        class="ot-hata"
        role="alert"
        data-test="olay-list-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ olayHata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="olaylarYukle"
        />
      </div>
      <div
        v-else-if="olayYukleniyor && !olaylar.length"
        class="ot-iskelet"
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
        v-else-if="!olaylar.length"
        yuzey
        icon="pi pi-inbox"
        :message="t('otomasyon.olayListeBos')"
        :sub-message="t('otomasyon.olayListeBosAlt')"
        data-test="olay-liste-bos"
      />
      <template v-else>
        <div class="ot-tablo-alan">
          <table
            class="ot-tablo"
            data-test="olay-listesi"
          >
            <thead>
              <tr>
                <th scope="col">
                  ID
                </th>
                <th scope="col">
                  {{ t('otomasyon.olayTuru') }}
                </th>
                <th scope="col">
                  {{ t('otomasyon.kayit') }}
                </th>
                <th scope="col">
                  {{ t('otomasyon.olay') }}
                </th>
                <th scope="col">
                  {{ t('otomasyon.durum') }}
                </th>
                <th
                  scope="col"
                  class="ot-sayi"
                >
                  {{ t('otomasyon.derinlik') }}
                </th>
                <th
                  scope="col"
                  class="ot-sayi"
                >
                  {{ t('otomasyon.deneme') }}
                </th>
                <th scope="col">
                  {{ t('otomasyon.idempotency') }}
                </th>
                <th scope="col">
                  {{ t('otomasyon.olusturma') }}
                </th>
                <th scope="col">
                  {{ t('otomasyon.isleme') }}
                </th>
                <th scope="col">
                  {{ t('otomasyon.hataMesaji') }}
                </th>
                <th scope="col">
                  {{ t('common.actions') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="olay in olaylar"
                :key="olay.id"
                class="ot-satir-tiklanabilir"
                tabindex="0"
                :data-test="`olay-satir-${olay.id}`"
                @click="olayDetayAc(olay)"
                @keydown.enter.prevent="olayDetayAc(olay)"
                @keydown.space.prevent="olayDetayAc(olay)"
              >
                <td>{{ olay.id }}</td>
                <td>{{ olayTuruEtiketi(olay.olayTuru) }}</td>
                <td>{{ varlikTurEtiketi(olay.varlikTuru) }} · {{ olay.kayitId }}</td>
                <td>{{ olayEtiketi(olay.olay) }}</td>
                <td>
                  <Tag
                    :value="olayDurumEtiketi(olay.durum)"
                    :severity="olayDurumSeverity(olay.durum)"
                  />
                </td>
                <td class="ot-sayi">
                  {{ olay.derinlik ?? 0 }}
                </td>
                <td class="ot-sayi">
                  {{ olay.denemeSayisi ?? 0 }}
                </td>
                <td>
                  <code
                    v-if="olay.idempotencyKey"
                    class="ot-kisalt"
                  >{{ kisaltMetin(olay.idempotencyKey, 12) }}</code>
                  <span v-else>-</span>
                </td>
                <td>{{ formatTarihSaat(olay.olusturmaTarihi) }}</td>
                <td>{{ formatTarihSaat(olay.islemeTarihi) }}</td>
                <td class="ot-hucre-hata">
                  {{ olay.hataMesaji || '-' }}
                </td>
                <td>
                  <Button
                    :label="t('otomasyon.detay')"
                    icon="pi pi-eye"
                    size="small"
                    outlined
                    :data-test="`olay-detay-${olay.id}`"
                    @click.stop="olayDetayAc(olay)"
                  />
                </td>
              </tr>
            </tbody>
          </table>
        </div>
        <div
          v-if="olayToplamSayfa > 1"
          class="ot-sayfalama"
          data-test="olay-sayfalama"
        >
          <Button
            icon="pi pi-chevron-left"
            :aria-label="t('otomasyon.sayfaOnceki')"
            outlined
            size="small"
            :disabled="olaySayfa <= 0"
            data-test="olay-sayfa-onceki"
            @click="olaySayfaDegistir(olaySayfa - 1)"
          />
          <span class="sayfa-bilgi">
            {{ t('otomasyon.sayfaBilgi', { sayfa: olaySayfa + 1, toplam: olayToplamSayfa }) }}
          </span>
          <Button
            icon="pi pi-chevron-right"
            :aria-label="t('otomasyon.sayfaSonraki')"
            outlined
            size="small"
            :disabled="olaySayfa + 1 >= olayToplamSayfa"
            data-test="olay-sayfa-sonraki"
            @click="olaySayfaDegistir(olaySayfa + 1)"
          />
        </div>
      </template>
    </section>

    <!-- ================= CALISMA GECMISI ================= -->
    <section
      v-else
      id="otomasyon-panel-calismalar"
      class="ot-panel"
      role="tabpanel"
      aria-labelledby="otomasyon-tab-calismalar"
    >
      <div class="ot-filtreler ot-filtreler--calisma">
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="calisma-filtre-kural"
          >{{ t('otomasyon.kural') }}</label>
          <Select
            v-model="calismaFiltre.kuralId"
            input-id="calisma-filtre-kural"
            :options="kuralFiltreSecenekleri"
            option-label="label"
            option-value="value"
            :aria-label="t('otomasyon.kural')"
            class="w-full"
            data-test="calisma-filtre-kural"
            @change="calismaFiltreDegisti"
          />
        </div>
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="calisma-filtre-durum"
          >{{ t('otomasyon.durum') }}</label>
          <Select
            v-model="calismaFiltre.durum"
            input-id="calisma-filtre-durum"
            :options="calismaDurumFiltreSecenekleri"
            option-label="label"
            option-value="value"
            :aria-label="t('otomasyon.durum')"
            class="w-full"
            data-test="calisma-filtre-durum"
            @change="calismaFiltreDegisti"
          />
        </div>
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="calisma-filtre-mod"
          >{{ t('otomasyon.calismaMod') }}</label>
          <Select
            v-model="calismaFiltre.mod"
            input-id="calisma-filtre-mod"
            :options="calismaModFiltreSecenekleri"
            option-label="label"
            option-value="value"
            :aria-label="t('otomasyon.calismaMod')"
            class="w-full"
            data-test="calisma-filtre-mod"
            @change="calismaFiltreDegisti"
          />
        </div>
        <div class="filtre-alan filtre-alan--temizle">
          <Button
            :label="t('otomasyon.filtreTemizle')"
            icon="pi pi-filter-slash"
            text
            size="small"
            data-test="calisma-filtre-temizle"
            @click="calismaFiltreTemizle"
          />
        </div>
      </div>

      <div
        v-if="calismaHata"
        class="ot-hata"
        role="alert"
        data-test="calisma-list-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ calismaHata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="calismalarYukle"
        />
      </div>
      <div
        v-else-if="calismalarYukleniyor && !calismalar.length"
        class="ot-iskelet"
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
        v-else-if="!calismalar.length"
        yuzey
        icon="pi pi-history"
        :message="t('otomasyon.calismaListeBos')"
        :sub-message="t('otomasyon.calismaListeBosAlt')"
        data-test="calisma-liste-bos"
      />
      <template v-else>
        <div class="ot-tablo-alan">
          <table
            class="ot-tablo"
            data-test="calisma-listesi"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('otomasyon.kural') }}
                </th>
                <th scope="col">
                  {{ t('otomasyon.tetikleyici') }}
                </th>
                <th scope="col">
                  {{ t('otomasyon.olay') }}
                </th>
                <th scope="col">
                  {{ t('otomasyon.calismaMod') }}
                </th>
                <th scope="col">
                  {{ t('otomasyon.durum') }}
                </th>
                <th
                  scope="col"
                  class="ot-sayi"
                >
                  {{ t('otomasyon.derinlik') }}
                </th>
                <th
                  scope="col"
                  class="ot-sayi"
                >
                  {{ t('otomasyon.sure') }}
                </th>
                <th scope="col">
                  {{ t('otomasyon.olusturma') }}
                </th>
                <th scope="col">
                  {{ t('otomasyon.hataMesaji') }}
                </th>
                <th scope="col">
                  {{ t('common.actions') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="calisma in calismalar"
                :key="calisma.id"
                class="ot-satir-tiklanabilir"
                tabindex="0"
                :data-test="`calisma-satir-${calisma.id}`"
                @click="calismaDetayAc(calisma.id)"
                @keydown.enter.prevent="calismaDetayAc(calisma.id)"
                @keydown.space.prevent="calismaDetayAc(calisma.id)"
              >
                <td>{{ calisma.kuralAd || '-' }}</td>
                <td>{{ varlikTurEtiketi(calisma.tetikleyiciVarlik) }} · {{ calisma.kayitId }}</td>
                <td>{{ olayEtiketi(calisma.olay) }}</td>
                <td>
                  <Tag
                    :value="modEtiketi(calisma.mod)"
                    :severity="calisma.mod === 'DRY_RUN' ? 'warn' : 'info'"
                  />
                </td>
                <td>
                  <Tag
                    :value="calismaDurumEtiketi(calisma.durum)"
                    :severity="calismaDurumSeverity(calisma.durum)"
                  />
                </td>
                <td class="ot-sayi">
                  {{ calisma.derinlik ?? 0 }}
                </td>
                <td class="ot-sayi">
                  {{ sureHesapla(calisma) }}
                </td>
                <td>{{ formatTarihSaat(calisma.olusturmaTarihi) }}</td>
                <td class="ot-hucre-hata">
                  {{ calisma.hataMesaji || '-' }}
                </td>
                <td>
                  <Button
                    :label="t('otomasyon.detay')"
                    icon="pi pi-eye"
                    size="small"
                    outlined
                    :data-test="`calisma-detay-${calisma.id}`"
                    @click.stop="calismaDetayAc(calisma.id)"
                  />
                </td>
              </tr>
            </tbody>
          </table>
        </div>
        <div
          v-if="calismaToplamSayfa > 1"
          class="ot-sayfalama"
          data-test="calisma-sayfalama"
        >
          <Button
            icon="pi pi-chevron-left"
            :aria-label="t('otomasyon.sayfaOnceki')"
            outlined
            size="small"
            :disabled="calismaSayfa <= 0"
            data-test="calisma-sayfa-onceki"
            @click="calismaSayfaDegistir(calismaSayfa - 1)"
          />
          <span class="sayfa-bilgi">
            {{ t('otomasyon.sayfaBilgi', { sayfa: calismaSayfa + 1, toplam: calismaToplamSayfa }) }}
          </span>
          <Button
            icon="pi pi-chevron-right"
            :aria-label="t('otomasyon.sayfaSonraki')"
            outlined
            size="small"
            :disabled="calismaSayfa + 1 >= calismaToplamSayfa"
            data-test="calisma-sayfa-sonraki"
            @click="calismaSayfaDegistir(calismaSayfa + 1)"
          />
        </div>
      </template>
    </section>

    <!-- ================= KURAL FORM DIALOG ================= -->
    <AppDialog
      v-model:visible="kuralFormGorunur"
      :header="kuralForm.id ? t('otomasyon.kuralDuzenleBaslik') : t('otomasyon.yeniKuralBaslik')"
      size="xl"
      data-test="kural-form-dialog"
    >
      <div
        v-if="kuralFormYukleniyor"
        class="ot-durum"
        role="status"
        aria-live="polite"
      >
        <i
          class="pi pi-spin pi-spinner"
          aria-hidden="true"
        />
        <span>{{ t('otomasyon.kuralYukleniyor') }}</span>
      </div>
      <form
        v-else
        class="form-grid"
        novalidate
        data-test="kural-form"
        @submit.prevent="kuralKaydet"
      >
        <FormField
          :label="t('otomasyon.kuralAd')"
          :required="true"
          :error="kuralFormHata.ad"
        >
          <template #default="{ id, hataId, hatali }">
            <InputText
              :id="id"
              v-model="kuralForm.ad"
              class="w-full"
              :invalid="hatali"
              :aria-describedby="hatali ? hataId : undefined"
              data-test="kural-ad"
            />
          </template>
        </FormField>
        <FormField :label="t('otomasyon.aciklama')">
          <template #default="{ id }">
            <Textarea
              :id="id"
              v-model="kuralForm.aciklama"
              rows="2"
              class="w-full"
              data-test="kural-aciklama"
            />
          </template>
        </FormField>
        <div class="form-iki-kolon">
          <FormField
            :label="t('otomasyon.varlikTuru')"
            :required="true"
          >
            <template #default="{ id, etiketId }">
              <Select
                v-model="kuralForm.varlikTuru"
                :input-id="id"
                :options="varlikSecenekleri"
                option-label="label"
                option-value="value"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="kural-varlik-turu"
              />
            </template>
          </FormField>
          <FormField
            :label="t('otomasyon.olay')"
            :required="true"
          >
            <template #default="{ id, etiketId }">
              <Select
                v-model="kuralForm.olay"
                :input-id="id"
                :options="olaySecenekleri"
                option-label="label"
                option-value="value"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="kural-olay"
              />
            </template>
          </FormField>
        </div>
        <div class="form-iki-kolon">
          <FormField :label="t('otomasyon.oncelik')">
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="kuralForm.oncelik"
                type="number"
                class="w-full"
                data-test="kural-oncelik"
              />
            </template>
          </FormField>
          <FormField :label="t('otomasyon.durum')">
            <template #default="{ id, etiketId }">
              <Select
                v-model="kuralForm.durum"
                :input-id="id"
                :options="kuralDurumSecenekleri"
                option-label="label"
                option-value="value"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="kural-durum-secim"
              />
            </template>
          </FormField>
        </div>

        <!-- Kosullar -->
        <div class="ot-bolum">
          <div class="ot-bolum-ust">
            <h3 class="ot-bolum-baslik">
              {{ t('otomasyon.kosullar') }}
            </h3>
            <Button
              :label="t('otomasyon.kosulEkle')"
              icon="pi pi-plus"
              size="small"
              outlined
              data-test="kosul-ekle"
              @click="kosulEkle"
            />
          </div>
          <p
            v-if="!kuralForm.kosullar.length"
            class="ot-not"
            data-test="kosul-yok"
          >
            {{ t('otomasyon.kosulYok') }}
          </p>
          <div
            v-for="(kosul, index) in kuralForm.kosullar"
            :key="index"
            class="ot-kosul-satir"
            :data-test="`kosul-satir-${index}`"
          >
            <InputText
              v-model="kosul.alan"
              class="w-full"
              :placeholder="t('otomasyon.kosulAlanPlaceholder')"
              :aria-label="t('otomasyon.kosulAlan')"
              :data-test="`kosul-alan-${index}`"
            />
            <Select
              v-model="kosul.operator"
              :input-id="`kosul-operator-${index}`"
              :options="operatorSecenekleri"
              option-label="label"
              option-value="value"
              :aria-label="t('otomasyon.kosulOperator')"
              class="w-full"
              :data-test="`kosul-operator-${index}`"
            />
            <InputText
              v-model="kosul.deger"
              class="w-full"
              :disabled="operatorDegerGerektirmez(kosul.operator)"
              :placeholder="t('otomasyon.kosulDeger')"
              :aria-label="t('otomasyon.kosulDeger')"
              :data-test="`kosul-deger-${index}`"
            />
            <Button
              icon="pi pi-times"
              size="small"
              text
              severity="danger"
              :aria-label="t('otomasyon.kosulSil')"
              :data-test="`kosul-sil-${index}`"
              @click="kosulSil(index)"
            />
          </div>
        </div>

        <!-- Aksiyonlar -->
        <div class="ot-bolum">
          <div class="ot-bolum-ust">
            <h3 class="ot-bolum-baslik">
              {{ t('otomasyon.aksiyonlar') }}
            </h3>
            <Button
              :label="t('otomasyon.aksiyonEkle')"
              icon="pi pi-plus"
              size="small"
              outlined
              data-test="aksiyon-ekle"
              @click="aksiyonEkle"
            />
          </div>
          <p
            v-if="!kuralForm.aksiyonlar.length"
            class="ot-not"
            data-test="aksiyon-yok"
          >
            {{ t('otomasyon.aksiyonGerekli') }}
          </p>
          <article
            v-for="(aksiyon, index) in kuralForm.aksiyonlar"
            :key="index"
            class="ot-aksiyon-kart"
            :data-test="`aksiyon-kart-${index}`"
          >
            <div class="ot-aksiyon-ust">
              <FormField :label="t('otomasyon.aksiyonTipi')">
                <template #default="{ id, etiketId }">
                  <Select
                    v-model="aksiyon.tip"
                    :input-id="id"
                    :options="aksiyonTipiSecenekleri"
                    option-label="label"
                    option-value="value"
                    :aria-labelledby="etiketId"
                    class="w-full"
                    :data-test="`aksiyon-tip-${index}`"
                  />
                </template>
              </FormField>
              <Button
                icon="pi pi-trash"
                size="small"
                text
                severity="danger"
                :aria-label="t('otomasyon.aksiyonSil')"
                :data-test="`aksiyon-sil-${index}`"
                @click="aksiyonSil(index)"
              />
            </div>

            <!-- BILDIRIM_OLUSTUR -->
            <div
              v-if="aksiyon.tip === 'BILDIRIM_OLUSTUR'"
              class="ot-aksiyon-alanlar"
            >
              <FormField
                :label="t('otomasyon.aksiyonKullanici')"
                :required="true"
              >
                <template #default="{ id, etiketId }">
                  <Select
                    v-model="aksiyon.kullaniciId"
                    :input-id="id"
                    :options="kullaniciSecenekleri"
                    option-label="label"
                    option-value="value"
                    :placeholder="t('otomasyon.aksiyonKullaniciSec')"
                    :aria-labelledby="etiketId"
                    class="w-full"
                    :data-test="`aksiyon-kullanici-${index}`"
                  />
                </template>
              </FormField>
              <FormField
                :label="t('otomasyon.aksiyonBaslik')"
                :required="true"
              >
                <template #default="{ id }">
                  <InputText
                    :id="id"
                    v-model="aksiyon.baslik"
                    class="w-full"
                    :data-test="`aksiyon-baslik-${index}`"
                  />
                </template>
              </FormField>
              <FormField
                :label="t('otomasyon.aksiyonMesaj')"
                :required="true"
              >
                <template #default="{ id }">
                  <Textarea
                    :id="id"
                    v-model="aksiyon.mesaj"
                    rows="2"
                    class="w-full"
                    :data-test="`aksiyon-mesaj-${index}`"
                  />
                </template>
              </FormField>
            </div>

            <!-- GOREV_OLUSTUR -->
            <div
              v-else-if="aksiyon.tip === 'GOREV_OLUSTUR'"
              class="ot-aksiyon-alanlar"
            >
              <FormField
                :label="t('otomasyon.aksiyonBaslik')"
                :required="true"
              >
                <template #default="{ id }">
                  <InputText
                    :id="id"
                    v-model="aksiyon.baslik"
                    class="w-full"
                    :data-test="`aksiyon-baslik-${index}`"
                  />
                </template>
              </FormField>
              <FormField :label="t('otomasyon.aksiyonAciklama')">
                <template #default="{ id }">
                  <Textarea
                    :id="id"
                    v-model="aksiyon.aciklama"
                    rows="2"
                    class="w-full"
                    :data-test="`aksiyon-aciklama-${index}`"
                  />
                </template>
              </FormField>
              <div class="form-iki-kolon">
                <FormField :label="t('otomasyon.aksiyonAtanan')">
                  <template #default="{ id, etiketId }">
                    <Select
                      v-model="aksiyon.atananKullaniciId"
                      :input-id="id"
                      :options="kullaniciSecenekleri"
                      option-label="label"
                      option-value="value"
                      :placeholder="t('otomasyon.aksiyonKullaniciSec')"
                      :aria-labelledby="etiketId"
                      class="w-full"
                      :data-test="`aksiyon-atanan-${index}`"
                    />
                  </template>
                </FormField>
                <FormField :label="t('otomasyon.aksiyonBitis')">
                  <template #default="{ id }">
                    <InputText
                      :id="id"
                      v-model="aksiyon.bitis"
                      type="date"
                      class="w-full"
                      :data-test="`aksiyon-bitis-${index}`"
                    />
                  </template>
                </FormField>
              </div>
            </div>

            <!-- OZEL_ALAN_GUNCELLE -->
            <div
              v-else-if="aksiyon.tip === 'OZEL_ALAN_GUNCELLE'"
              class="ot-aksiyon-alanlar"
            >
              <div class="form-iki-kolon">
                <FormField
                  :label="t('otomasyon.aksiyonAlanKodu')"
                  :required="true"
                >
                  <template #default="{ id }">
                    <InputText
                      :id="id"
                      v-model="aksiyon.alanKodu"
                      class="w-full"
                      :data-test="`aksiyon-alan-kodu-${index}`"
                    />
                  </template>
                </FormField>
                <FormField :label="t('otomasyon.aksiyonDeger')">
                  <template #default="{ id }">
                    <InputText
                      :id="id"
                      v-model="aksiyon.deger"
                      class="w-full"
                      :data-test="`aksiyon-deger-${index}`"
                    />
                  </template>
                </FormField>
              </div>
            </div>

            <!-- EPOSTA_GONDER -->
            <div
              v-else-if="aksiyon.tip === 'EPOSTA_GONDER'"
              class="ot-aksiyon-alanlar"
            >
              <div class="form-iki-kolon">
                <FormField
                  :label="t('otomasyon.aksiyonAlici')"
                  :required="true"
                >
                  <template #default="{ id }">
                    <InputText
                      :id="id"
                      v-model="aksiyon.alici"
                      type="email"
                      class="w-full"
                      :data-test="`aksiyon-alici-${index}`"
                    />
                  </template>
                </FormField>
                <FormField
                  :label="t('otomasyon.aksiyonKonu')"
                  :required="true"
                >
                  <template #default="{ id }">
                    <InputText
                      :id="id"
                      v-model="aksiyon.konu"
                      class="w-full"
                      :data-test="`aksiyon-konu-${index}`"
                    />
                  </template>
                </FormField>
              </div>
              <FormField
                :label="t('otomasyon.aksiyonIcerik')"
                :required="true"
                :hint="t('otomasyon.aksiyonEpostaIpuclari')"
              >
                <template #default="{ id }">
                  <Textarea
                    :id="id"
                    v-model="aksiyon.icerik"
                    rows="2"
                    class="w-full"
                    :data-test="`aksiyon-icerik-${index}`"
                  />
                </template>
              </FormField>
            </div>

            <!-- OLAY_YAYINLA -->
            <div
              v-else-if="aksiyon.tip === 'OLAY_YAYINLA'"
              class="ot-aksiyon-alanlar"
            >
              <div class="form-iki-kolon">
                <FormField
                  :label="t('otomasyon.aksiyonYayinVarlik')"
                  :required="true"
                >
                  <template #default="{ id, etiketId }">
                    <Select
                      v-model="aksiyon.yayinVarlikTuru"
                      :input-id="id"
                      :options="varlikSecenekleri"
                      option-label="label"
                      option-value="value"
                      :aria-labelledby="etiketId"
                      class="w-full"
                      :data-test="`aksiyon-yayin-varlik-${index}`"
                    />
                  </template>
                </FormField>
                <FormField
                  :label="t('otomasyon.aksiyonYayinKayitId')"
                  :required="true"
                >
                  <template #default="{ id }">
                    <InputText
                      :id="id"
                      v-model="aksiyon.yayinKayitId"
                      class="w-full"
                      :data-test="`aksiyon-yayin-kayit-${index}`"
                    />
                  </template>
                </FormField>
              </div>
              <FormField
                :label="t('otomasyon.aksiyonYayinOlay')"
                :required="true"
              >
                <template #default="{ id, etiketId }">
                  <Select
                    v-model="aksiyon.yayinOlay"
                    :input-id="id"
                    :options="olaySecenekleri"
                    option-label="label"
                    option-value="value"
                    :aria-labelledby="etiketId"
                    class="w-full"
                    :data-test="`aksiyon-yayin-olay-${index}`"
                  />
                </template>
              </FormField>
              <FormField :label="t('otomasyon.aksiyonYayinVeri')">
                <template #default="{ id }">
                  <Textarea
                    :id="id"
                    v-model="aksiyon.yayinVeri"
                    rows="2"
                    class="w-full"
                    placeholder="{&quot;tutar&quot;: 5000}"
                    :data-test="`aksiyon-yayin-veri-${index}`"
                  />
                </template>
              </FormField>
            </div>
          </article>
        </div>

        <p
          v-if="kuralFormHata.genel"
          class="alan-hata"
          role="alert"
          data-test="kural-form-hata"
        >
          {{ kuralFormHata.genel }}
        </p>
      </form>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="kural-form-vazgec"
          @click="kuralFormGorunur = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="kuralKaydediliyor"
          :disabled="kuralFormYukleniyor"
          data-test="kural-kaydet"
          @click="kuralKaydet"
        />
      </template>
    </AppDialog>

    <!-- ================= DENE (DRY-RUN) DIALOG ================= -->
    <AppDialog
      v-model:visible="dene.gorunur"
      :header="t('otomasyon.deneBaslik')"
      size="lg"
      data-test="dene-dialog"
    >
      <form
        class="form-grid"
        novalidate
        data-test="dene-form"
        @submit.prevent="deneCalistir"
      >
        <p
          v-if="dene.kural"
          class="ot-dene-kural"
        >
          <strong>{{ dene.kural.kuralNo || '-' }}</strong> · {{ dene.kural.ad }}
        </p>
        <FormField
          :label="t('otomasyon.deneKayitId')"
          :required="true"
        >
          <template #default="{ id }">
            <InputText
              :id="id"
              v-model="dene.kayitId"
              class="w-full"
              data-test="dene-kayit-id"
            />
          </template>
        </FormField>
        <FormField :label="t('otomasyon.deneOlay')">
          <template #default="{ id, etiketId }">
            <Select
              v-model="dene.olay"
              :input-id="id"
              :options="deneOlaySecenekleri"
              option-label="label"
              option-value="value"
              :aria-labelledby="etiketId"
              class="w-full"
              data-test="dene-olay"
            />
          </template>
        </FormField>
        <FormField
          :label="t('otomasyon.deneVeri')"
          :hint="t('otomasyon.deneVeriIpuclari')"
        >
          <template #default="{ id }">
            <Textarea
              :id="id"
              v-model="dene.veri"
              rows="3"
              class="w-full"
              placeholder="{&quot;tutar&quot;: 5000, &quot;durum&quot;: &quot;ACIK&quot;}"
              data-test="dene-veri"
            />
          </template>
        </FormField>
        <p
          v-if="dene.hata"
          class="alan-hata"
          role="alert"
          data-test="dene-hata"
        >
          {{ dene.hata }}
        </p>

        <div
          v-if="dene.sonuc"
          class="ot-sonuc"
          data-test="dene-sonuc"
        >
          <div class="ot-sonuc-ust">
            <h3 class="ot-bolum-baslik">
              {{ t('otomasyon.deneSonuc') }}
            </h3>
            <div class="ot-etiketler">
              <Tag
                :value="dene.sonuc.kosulSonucu ? t('otomasyon.kosulUygun') : t('otomasyon.kosulDegil')"
                :severity="dene.sonuc.kosulSonucu ? 'success' : 'danger'"
              />
              <span class="ot-sonuc-metin">
                {{ dene.sonuc.kosulSonucu ? t('otomasyon.kuralTetiklenir') : t('otomasyon.kuralTetiklenmez') }}
              </span>
            </div>
          </div>

          <h4 class="ot-alt-baslik">
            {{ t('otomasyon.deneKosulDetaylari') }}
          </h4>
          <div
            v-if="(dene.sonuc.kosulDetaylari || []).length"
            class="ot-tablo-alan"
          >
            <table
              class="ot-tablo"
              data-test="dene-kosul-tablo"
            >
              <thead>
                <tr>
                  <th scope="col">
                    {{ t('otomasyon.tabloAlan') }}
                  </th>
                  <th scope="col">
                    {{ t('otomasyon.tabloOperator') }}
                  </th>
                  <th scope="col">
                    {{ t('otomasyon.tabloBeklenen') }}
                  </th>
                  <th scope="col">
                    {{ t('otomasyon.tabloGercek') }}
                  </th>
                  <th scope="col">
                    {{ t('otomasyon.tabloSonuc') }}
                  </th>
                </tr>
              </thead>
              <tbody>
                <tr
                  v-for="(detay, dIndex) in dene.sonuc.kosulDetaylari"
                  :key="dIndex"
                >
                  <td>{{ detay.alan }}</td>
                  <td>{{ operatorEtiketi(detay.operator) }}</td>
                  <td>{{ degerMetni(detay.beklenen) }}</td>
                  <td>{{ degerMetni(detay.gercek) }}</td>
                  <td>
                    <Tag
                      :value="detay.sonuc ? t('otomasyon.kosulUygun') : t('otomasyon.kosulDegil')"
                      :severity="detay.sonuc ? 'success' : 'danger'"
                    />
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
          <p
            v-else
            class="ot-not"
          >
            {{ t('otomasyon.deneKosulDetayYok') }}
          </p>

          <h4 class="ot-alt-baslik">
            {{ t('otomasyon.deneSimuleAksiyonlar') }}
          </h4>
          <ul
            v-if="(dene.sonuc.simuleAksiyonlar || []).length"
            class="ot-simulasyon-liste"
            data-test="dene-aksiyonlar"
          >
            <li
              v-for="(aksiyon, aIndex) in dene.sonuc.simuleAksiyonlar"
              :key="aIndex"
              class="ot-simulasyon-oge"
            >
              <div class="ot-simulasyon-ust">
                <strong>{{ aksiyonTipiEtiketi(aksiyon.tip) }}</strong>
                <Tag
                  :value="t('otomasyon.simulasyon')"
                  severity="info"
                />
              </div>
              <span
                v-if="aksiyon.hedef"
                class="ot-meta"
              >{{ t('otomasyon.hedef') }}: {{ aksiyon.hedef }}</span>
              <span
                v-if="aksiyon.mesaj"
                class="ot-simulasyon-mesaj"
              >{{ aksiyon.mesaj }}</span>
            </li>
          </ul>
          <p
            v-else
            class="ot-not"
          >
            {{ t('otomasyon.deneAksiyonYok') }}
          </p>

          <Button
            v-if="dene.sonuc.calismaId"
            :label="t('otomasyon.calismaDetayi')"
            icon="pi pi-eye"
            size="small"
            outlined
            data-test="dene-calisma-detay"
            @click="calismaDetayAc(dene.sonuc.calismaId)"
          />
        </div>
      </form>
      <template #footer>
        <Button
          :label="t('common.close')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="dene-kapat"
          @click="dene.gorunur = false"
        />
        <Button
          :label="t('otomasyon.deneCalistir')"
          icon="pi pi-play"
          :loading="dene.calistiriliyor"
          data-test="dene-calistir"
          @click="deneCalistir"
        />
      </template>
    </AppDialog>

    <!-- ================= OLAY YAYINLA DIALOG ================= -->
    <AppDialog
      v-model:visible="olayYayinGorunur"
      :header="t('otomasyon.olayYayinlaBaslik')"
      size="md"
      data-test="olay-yayinla-dialog"
    >
      <form
        class="form-grid"
        novalidate
        data-test="olay-yayinla-form"
        @submit.prevent="olayYayinlaGonder"
      >
        <div class="form-iki-kolon">
          <FormField
            :label="t('otomasyon.varlikTuru')"
            :required="true"
          >
            <template #default="{ id, etiketId }">
              <Select
                v-model="olayYayinForm.varlikTuru"
                :input-id="id"
                :options="varlikSecenekleri"
                option-label="label"
                option-value="value"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="olay-yayin-varlik"
              />
            </template>
          </FormField>
          <FormField
            :label="t('otomasyon.olayKayitId')"
            :required="true"
          >
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="olayYayinForm.kayitId"
                class="w-full"
                data-test="olay-yayin-kayit"
              />
            </template>
          </FormField>
        </div>
        <div class="form-iki-kolon">
          <FormField
            :label="t('otomasyon.olay')"
            :required="true"
          >
            <template #default="{ id, etiketId }">
              <Select
                v-model="olayYayinForm.olay"
                :input-id="id"
                :options="olaySecenekleri"
                option-label="label"
                option-value="value"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="olay-yayin-olay"
              />
            </template>
          </FormField>
          <FormField :label="t('otomasyon.olayDerinlik')">
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="olayYayinForm.derinlik"
                type="number"
                class="w-full"
                data-test="olay-yayin-derinlik"
              />
            </template>
          </FormField>
        </div>
        <FormField
          :label="t('otomasyon.olayIdempotency')"
          :hint="t('otomasyon.olayIdempotencyIpuclari')"
        >
          <template #default="{ id }">
            <InputText
              :id="id"
              v-model="olayYayinForm.idempotencyKey"
              class="w-full"
              data-test="olay-yayin-idempotency"
            />
          </template>
        </FormField>
        <FormField :label="t('otomasyon.olayOrnekVeri')">
          <template #default="{ id }">
            <Textarea
              :id="id"
              v-model="olayYayinForm.veri"
              rows="3"
              class="w-full"
              placeholder="{&quot;tutar&quot;: 5000}"
              data-test="olay-yayin-veri"
            />
          </template>
        </FormField>
        <p
          v-if="olayYayinHata"
          class="alan-hata"
          role="alert"
          data-test="olay-yayinla-hata"
        >
          {{ olayYayinHata }}
        </p>
      </form>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="olay-yayinla-vazgec"
          @click="olayYayinGorunur = false"
        />
        <Button
          :label="t('otomasyon.olayGonder')"
          icon="pi pi-send"
          :loading="olayYayinlaniyor"
          data-test="olay-yayinla-gonder"
          @click="olayYayinlaGonder"
        />
      </template>
    </AppDialog>

    <!-- ================= OLAY DETAY DIALOG ================= -->
    <AppDialog
      v-model:visible="olayDetay.gorunur"
      :header="t('otomasyon.olayDetayBaslik')"
      size="lg"
      data-test="olay-detay-dialog"
    >
      <div
        v-if="olayDetay.yukleniyor"
        class="ot-durum"
        role="status"
        aria-live="polite"
      >
        <i
          class="pi pi-spin pi-spinner"
          aria-hidden="true"
        />
        <span>{{ t('otomasyon.olayDetayYukleniyor') }}</span>
      </div>
      <div
        v-else-if="olayDetay.hata"
        class="ot-hata"
        role="alert"
        data-test="olay-detay-hata"
      >
        <span>{{ olayDetay.hata }}</span>
      </div>
      <template v-else-if="olayDetay.olay">
        <dl class="ot-detay-grid">
          <div class="ot-detay-alan">
            <dt>ID</dt>
            <dd>{{ olayDetay.olay.id ?? '-' }}</dd>
          </div>
          <div class="ot-detay-alan">
            <dt>{{ t('otomasyon.durum') }}</dt>
            <dd>
              <Tag
                :value="olayDurumEtiketi(olayDetay.olay.durum)"
                :severity="olayDurumSeverity(olayDetay.olay.durum)"
              />
            </dd>
          </div>
          <div class="ot-detay-alan">
            <dt>{{ t('otomasyon.olayTuru') }}</dt>
            <dd>{{ olayTuruEtiketi(olayDetay.olay.olayTuru) }}</dd>
          </div>
          <div class="ot-detay-alan">
            <dt>{{ t('otomasyon.varlikTuru') }}</dt>
            <dd>{{ varlikTurEtiketi(olayDetay.olay.varlikTuru) }}</dd>
          </div>
          <div class="ot-detay-alan">
            <dt>{{ t('otomasyon.kayit') }}</dt>
            <dd>{{ olayDetay.olay.kayitId ?? '-' }}</dd>
          </div>
          <div class="ot-detay-alan">
            <dt>{{ t('otomasyon.olay') }}</dt>
            <dd>{{ olayEtiketi(olayDetay.olay.olay) }}</dd>
          </div>
          <div class="ot-detay-alan">
            <dt>{{ t('otomasyon.derinlik') }}</dt>
            <dd>{{ olayDetay.olay.derinlik ?? 0 }}</dd>
          </div>
          <div class="ot-detay-alan">
            <dt>{{ t('otomasyon.deneme') }}</dt>
            <dd>{{ olayDetay.olay.denemeSayisi ?? 0 }}</dd>
          </div>
          <div class="ot-detay-alan">
            <dt>{{ t('otomasyon.idempotency') }}</dt>
            <dd>{{ olayDetay.olay.idempotencyKey || '-' }}</dd>
          </div>
          <div class="ot-detay-alan">
            <dt>{{ t('otomasyon.olusturma') }}</dt>
            <dd>{{ formatTarihSaat(olayDetay.olay.olusturmaTarihi) }}</dd>
          </div>
          <div class="ot-detay-alan">
            <dt>{{ t('otomasyon.isleme') }}</dt>
            <dd>{{ formatTarihSaat(olayDetay.olay.islemeTarihi) }}</dd>
          </div>
          <div class="ot-detay-alan ot-detay-alan--genis">
            <dt>{{ t('otomasyon.hataMesaji') }}</dt>
            <dd>{{ olayDetay.olay.hataMesaji || '-' }}</dd>
          </div>
        </dl>

        <h3 class="ot-bolum-baslik ot-bolum-baslik--ust">
          {{ t('otomasyon.olayVeri') }}
        </h3>
        <pre
          class="ot-json"
          data-test="olay-veri-json"
        >{{ prettyJson(olayDetay.olay.veri) }}</pre>

        <h3 class="ot-bolum-baslik ot-bolum-baslik--ust">
          {{ t('otomasyon.ilgiliCalismalar') }}
        </h3>
        <p
          v-if="!olayDetay.calismalar.length"
          class="ot-not"
          data-test="olay-calisma-yok"
        >
          {{ t('otomasyon.ilgiliCalismaYok') }}
        </p>
        <div
          v-else
          class="ot-tablo-alan"
        >
          <table
            class="ot-tablo"
            data-test="olay-calismalar"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('otomasyon.kural') }}
                </th>
                <th scope="col">
                  {{ t('otomasyon.calismaMod') }}
                </th>
                <th scope="col">
                  {{ t('otomasyon.durum') }}
                </th>
                <th
                  scope="col"
                  class="ot-sayi"
                >
                  {{ t('otomasyon.derinlik') }}
                </th>
                <th scope="col">
                  {{ t('otomasyon.hataMesaji') }}
                </th>
                <th scope="col">
                  {{ t('otomasyon.olusturma') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="calisma in olayDetay.calismalar"
                :key="calisma.id"
                class="ot-satir-tiklanabilir"
                tabindex="0"
                :data-test="`olay-calisma-${calisma.id}`"
                @click="calismaDetayAc(calisma.id)"
                @keydown.enter.prevent="calismaDetayAc(calisma.id)"
              >
                <td>{{ calisma.kuralAd || '-' }}</td>
                <td>
                  <Tag
                    :value="modEtiketi(calisma.mod)"
                    :severity="calisma.mod === 'DRY_RUN' ? 'warn' : 'info'"
                  />
                </td>
                <td>
                  <Tag
                    :value="calismaDurumEtiketi(calisma.durum)"
                    :severity="calismaDurumSeverity(calisma.durum)"
                  />
                </td>
                <td class="ot-sayi">
                  {{ calisma.derinlik ?? 0 }}
                </td>
                <td class="ot-hucre-hata">
                  {{ calisma.hataMesaji || '-' }}
                </td>
                <td>{{ formatTarihSaat(calisma.olusturmaTarihi) }}</td>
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
          data-test="olay-detay-kapat"
          @click="olayDetay.gorunur = false"
        />
      </template>
    </AppDialog>

    <!-- ================= KURAL GECMIS DIALOG ================= -->
    <AppDialog
      v-model:visible="kuralGecmis.gorunur"
      :header="kuralGecmis.kural ? t('otomasyon.kuralGecmisiBaslik', { ad: kuralGecmis.kural.ad || kuralGecmis.kural.kuralNo || '' }) : t('otomasyon.gecmis')"
      size="lg"
      data-test="kural-gecmis-dialog"
    >
      <div
        v-if="kuralGecmis.yukleniyor"
        class="ot-durum"
        role="status"
        aria-live="polite"
      >
        <i
          class="pi pi-spin pi-spinner"
          aria-hidden="true"
        />
        <span>{{ t('otomasyon.gecmisYukleniyor') }}</span>
      </div>
      <div
        v-else-if="kuralGecmis.hata"
        class="ot-hata"
        role="alert"
      >
        <span>{{ kuralGecmis.hata }}</span>
      </div>
      <p
        v-else-if="!kuralGecmis.liste.length"
        class="ot-not"
        data-test="kural-gecmis-bos"
      >
        {{ t('otomasyon.kuralGecmisBos') }}
      </p>
      <template v-else>
        <div class="ot-tablo-alan">
          <table
            class="ot-tablo"
            data-test="kural-gecmis-liste"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('otomasyon.tetikleyici') }}
                </th>
                <th scope="col">
                  {{ t('otomasyon.olay') }}
                </th>
                <th scope="col">
                  {{ t('otomasyon.calismaMod') }}
                </th>
                <th scope="col">
                  {{ t('otomasyon.durum') }}
                </th>
                <th
                  scope="col"
                  class="ot-sayi"
                >
                  {{ t('otomasyon.derinlik') }}
                </th>
                <th scope="col">
                  {{ t('otomasyon.hataMesaji') }}
                </th>
                <th scope="col">
                  {{ t('otomasyon.olusturma') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="calisma in kuralGecmis.liste"
                :key="calisma.id"
                class="ot-satir-tiklanabilir"
                tabindex="0"
                :data-test="`gecmis-satir-${calisma.id}`"
                @click="calismaDetayAc(calisma.id)"
                @keydown.enter.prevent="calismaDetayAc(calisma.id)"
              >
                <td>{{ varlikTurEtiketi(calisma.tetikleyiciVarlik) }} · {{ calisma.kayitId }}</td>
                <td>{{ olayEtiketi(calisma.olay) }}</td>
                <td>
                  <Tag
                    :value="modEtiketi(calisma.mod)"
                    :severity="calisma.mod === 'DRY_RUN' ? 'warn' : 'info'"
                  />
                </td>
                <td>
                  <Tag
                    :value="calismaDurumEtiketi(calisma.durum)"
                    :severity="calismaDurumSeverity(calisma.durum)"
                  />
                </td>
                <td class="ot-sayi">
                  {{ calisma.derinlik ?? 0 }}
                </td>
                <td class="ot-hucre-hata">
                  {{ calisma.hataMesaji || '-' }}
                </td>
                <td>{{ formatTarihSaat(calisma.olusturmaTarihi) }}</td>
              </tr>
            </tbody>
          </table>
        </div>
        <div
          v-if="kuralGecmis.toplamSayfa > 1"
          class="ot-sayfalama"
          data-test="gecmis-sayfalama"
        >
          <Button
            icon="pi pi-chevron-left"
            :aria-label="t('otomasyon.sayfaOnceki')"
            outlined
            size="small"
            :disabled="kuralGecmis.sayfa <= 0"
            data-test="gecmis-sayfa-onceki"
            @click="kuralGecmisSayfaDegistir(kuralGecmis.sayfa - 1)"
          />
          <span class="sayfa-bilgi">
            {{ t('otomasyon.sayfaBilgi', { sayfa: kuralGecmis.sayfa + 1, toplam: kuralGecmis.toplamSayfa }) }}
          </span>
          <Button
            icon="pi pi-chevron-right"
            :aria-label="t('otomasyon.sayfaSonraki')"
            outlined
            size="small"
            :disabled="kuralGecmis.sayfa + 1 >= kuralGecmis.toplamSayfa"
            data-test="gecmis-sayfa-sonraki"
            @click="kuralGecmisSayfaDegistir(kuralGecmis.sayfa + 1)"
          />
        </div>
      </template>
      <template #footer>
        <Button
          :label="t('common.close')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="kural-gecmis-kapat"
          @click="kuralGecmis.gorunur = false"
        />
      </template>
    </AppDialog>

    <!-- ================= CALISMA DETAY DIALOG ================= -->
    <AppDialog
      v-model:visible="calismaDetay.gorunur"
      :header="t('otomasyon.calismaDetayBaslik')"
      size="xl"
      data-test="calisma-detay-dialog"
    >
      <div
        v-if="calismaDetay.yukleniyor"
        class="ot-durum"
        role="status"
        aria-live="polite"
      >
        <i
          class="pi pi-spin pi-spinner"
          aria-hidden="true"
        />
        <span>{{ t('otomasyon.calismaDetayYukleniyor') }}</span>
      </div>
      <div
        v-else-if="calismaDetay.hata"
        class="ot-hata"
        role="alert"
        data-test="calisma-detay-hata"
      >
        <span>{{ calismaDetay.hata }}</span>
      </div>
      <template v-else-if="calismaDetay.calisma">
        <dl class="ot-detay-grid">
          <div class="ot-detay-alan ot-detay-alan--genis">
            <dt>{{ t('otomasyon.kural') }}</dt>
            <dd>{{ calismaDetay.calisma.kuralAd || '-' }}</dd>
          </div>
          <div class="ot-detay-alan">
            <dt>{{ t('otomasyon.durum') }}</dt>
            <dd>
              <Tag
                :value="calismaDurumEtiketi(calismaDetay.calisma.durum)"
                :severity="calismaDurumSeverity(calismaDetay.calisma.durum)"
              />
            </dd>
          </div>
          <div class="ot-detay-alan">
            <dt>{{ t('otomasyon.calismaMod') }}</dt>
            <dd>
              <Tag
                :value="modEtiketi(calismaDetay.calisma.mod)"
                :severity="calismaDetay.calisma.mod === 'DRY_RUN' ? 'warn' : 'info'"
              />
            </dd>
          </div>
          <div class="ot-detay-alan">
            <dt>{{ t('otomasyon.tetikleyici') }}</dt>
            <dd>{{ varlikTurEtiketi(calismaDetay.calisma.tetikleyiciVarlik) }} · {{ calismaDetay.calisma.kayitId }}</dd>
          </div>
          <div class="ot-detay-alan">
            <dt>{{ t('otomasyon.olay') }}</dt>
            <dd>{{ olayEtiketi(calismaDetay.calisma.olay) }}</dd>
          </div>
          <div class="ot-detay-alan">
            <dt>{{ t('otomasyon.derinlik') }}</dt>
            <dd>{{ calismaDetay.calisma.derinlik ?? 0 }}</dd>
          </div>
          <div class="ot-detay-alan">
            <dt>{{ t('otomasyon.sure') }}</dt>
            <dd>{{ sureHesapla(calismaDetay.calisma) }}</dd>
          </div>
          <div class="ot-detay-alan">
            <dt>{{ t('otomasyon.idempotency') }}</dt>
            <dd>{{ calismaDetay.calisma.idempotencyKey || '-' }}</dd>
          </div>
          <div class="ot-detay-alan">
            <dt>{{ t('otomasyon.baslangic') }}</dt>
            <dd>{{ formatTarihSaat(calismaDetay.calisma.baslangicTarihi) }}</dd>
          </div>
          <div class="ot-detay-alan">
            <dt>{{ t('otomasyon.bitis') }}</dt>
            <dd>{{ formatTarihSaat(calismaDetay.calisma.bitisTarihi) }}</dd>
          </div>
          <div class="ot-detay-alan ot-detay-alan--genis">
            <dt>{{ t('otomasyon.hataMesaji') }}</dt>
            <dd>{{ calismaDetay.calisma.hataMesaji || '-' }}</dd>
          </div>
        </dl>

        <h3 class="ot-bolum-baslik ot-bolum-baslik--ust">
          {{ t('otomasyon.tetikleyiciVeri') }}
        </h3>
        <pre
          class="ot-json"
          data-test="calisma-tetikleyici-veri"
        >{{ prettyJson(calismaDetay.calisma.tetikleyiciVeri) }}</pre>

        <h3 class="ot-bolum-baslik ot-bolum-baslik--ust">
          {{ t('otomasyon.sonuc') }}
        </h3>
        <div
          v-if="calismaDetay.calisma.sonuc != null"
          class="ot-sonuc"
          data-test="calisma-sonuc"
        >
          <template v-if="sonucNesnesi">
            <div
              v-if="sonucKosulSonucu != null"
              class="ot-etiketler"
            >
              <Tag
                :value="sonucKosulSonucu ? t('otomasyon.kosulUygun') : t('otomasyon.kosulDegil')"
                :severity="sonucKosulSonucu ? 'success' : 'danger'"
              />
              <span class="ot-sonuc-metin">
                {{ sonucKosulSonucu ? t('otomasyon.kuralTetiklenir') : t('otomasyon.kuralTetiklenmez') }}
              </span>
            </div>
            <div
              v-if="sonucKosulDetaylari.length"
              class="ot-tablo-alan"
            >
              <table
                class="ot-tablo"
                data-test="calisma-kosul-tablo"
              >
                <thead>
                  <tr>
                    <th scope="col">
                      {{ t('otomasyon.tabloAlan') }}
                    </th>
                    <th scope="col">
                      {{ t('otomasyon.tabloOperator') }}
                    </th>
                    <th scope="col">
                      {{ t('otomasyon.tabloBeklenen') }}
                    </th>
                    <th scope="col">
                      {{ t('otomasyon.tabloGercek') }}
                    </th>
                    <th scope="col">
                      {{ t('otomasyon.tabloSonuc') }}
                    </th>
                  </tr>
                </thead>
                <tbody>
                  <tr
                    v-for="(detay, dIndex) in sonucKosulDetaylari"
                    :key="dIndex"
                  >
                    <td>{{ detay.alan }}</td>
                    <td>{{ operatorEtiketi(detay.operator) }}</td>
                    <td>{{ degerMetni(detay.beklenen) }}</td>
                    <td>{{ degerMetni(detay.gercek) }}</td>
                    <td>
                      <Tag
                        :value="detay.sonuc ? t('otomasyon.kosulUygun') : t('otomasyon.kosulDegil')"
                        :severity="detay.sonuc ? 'success' : 'danger'"
                      />
                    </td>
                  </tr>
                </tbody>
              </table>
            </div>
            <template v-if="sonucAksiyonSonuclari.length">
              <h4 class="ot-alt-baslik">
                {{ t('otomasyon.aksiyonSonuclari') }}
              </h4>
              <ul
                class="ot-simulasyon-liste"
                data-test="calisma-aksiyon-sonuclari"
              >
                <li
                  v-for="(aksiyon, aIndex) in sonucAksiyonSonuclari"
                  :key="aIndex"
                  class="ot-simulasyon-oge"
                >
                  <div class="ot-simulasyon-ust">
                    <strong>{{ aksiyonTipiEtiketi(aksiyon.tip) }}</strong>
                    <Tag
                      :value="aksiyon.basarili ? t('otomasyon.basarili') : t('otomasyon.basarisiz')"
                      :severity="aksiyon.basarili ? 'success' : 'danger'"
                    />
                  </div>
                  <span
                    v-if="aksiyon.hedef"
                    class="ot-meta"
                  >{{ t('otomasyon.hedef') }}: {{ aksiyon.hedef }}</span>
                  <span
                    v-if="aksiyon.referansId != null"
                    class="ot-meta"
                  >{{ t('otomasyon.referansId') }}: {{ aksiyon.referansId }}</span>
                  <span
                    v-if="aksiyon.mesaj"
                    class="ot-simulasyon-mesaj"
                  >{{ aksiyon.mesaj }}</span>
                </li>
              </ul>
            </template>
            <template v-if="sonucKosulSonucu == null && !sonucKosulDetaylari.length && !sonucAksiyonSonuclari.length">
              <pre class="ot-json">{{ prettyJson(calismaDetay.calisma.sonuc) }}</pre>
            </template>
          </template>
          <pre
            v-else
            class="ot-json"
          >{{ prettyJson(calismaDetay.calisma.sonuc) }}</pre>
        </div>
        <p
          v-else
          class="ot-not"
          data-test="calisma-sonuc-yok"
        >
          {{ t('otomasyon.sonucYok') }}
        </p>

        <h3 class="ot-bolum-baslik ot-bolum-baslik--ust">
          {{ t('otomasyon.loglar') }}
        </h3>
        <p
          v-if="!calismaDetay.loglar.length"
          class="ot-not"
          data-test="calisma-log-yok"
        >
          {{ t('otomasyon.logYok') }}
        </p>
        <div
          v-else
          class="ot-tablo-alan"
        >
          <table
            class="ot-tablo"
            data-test="calisma-loglar"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('otomasyon.aksiyonTipi') }}
                </th>
                <th scope="col">
                  {{ t('otomasyon.hedef') }}
                </th>
                <th scope="col">
                  {{ t('otomasyon.basarili') }}
                </th>
                <th scope="col">
                  {{ t('otomasyon.aksiyonMesaj') }}
                </th>
                <th scope="col">
                  {{ t('otomasyon.tarih') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="log in calismaDetay.loglar"
                :key="log.id"
              >
                <td>{{ aksiyonTipiEtiketi(log.aksiyonTip) }}</td>
                <td>{{ log.hedef || '-' }}</td>
                <td>
                  <Tag
                    :value="log.basarili ? t('otomasyon.basarili') : t('otomasyon.basarisiz')"
                    :severity="log.basarili ? 'success' : 'danger'"
                  />
                </td>
                <td>{{ log.mesaj || '-' }}</td>
                <td>{{ formatTarihSaat(log.olusturmaTarihi) }}</td>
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
          data-test="calisma-detay-kapat"
          @click="calismaDetay.gorunur = false"
        />
      </template>
    </AppDialog>

    <!-- ================= ONAY DIALOG ================= -->
    <AppDialog
      v-model:visible="onay.gorunur"
      :header="onay.baslik"
      size="sm"
      data-test="otomasyon-onay-dialog"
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
import { otomasyonAPI } from '../api/index.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { useAuthStore } from '../stores/authStore.js'
import { formatTarihSaat } from '../utils/format.js'

const { t } = useI18n()
const toastBildirim = useToastBildirim()
const authStore = useAuthStore()

const yazabilir = computed(() => {
  try {
    return Boolean(authStore.isAdmin || authStore.hasPermission?.('OTOMASYON_WRITE'))
  } catch {
    return false
  }
})

const VARLIK_TURLERI = ['CARI', 'STOK', 'FATURA', 'PERSONEL', 'PROJE', 'SIPARIS', 'GOREV']
const OLAYLAR = ['OLUSTURULDU', 'GUNCELLENDI', 'SILINDI', 'DURUM_DEGISTI']
const OPERATORLER = [
  'ESITTIR',
  'ESIT_DEGIL',
  'ICERIR',
  'ICERMEZ',
  'BUYUK',
  'KUCUK',
  'BUYUK_ESIT',
  'KUCUK_ESIT',
  'BOS',
  'DOLU',
  'ICINDE'
]
const AKSIYON_TIPLERI = [
  'BILDIRIM_OLUSTUR',
  'GOREV_OLUSTUR',
  'OZEL_ALAN_GUNCELLE',
  'EPOSTA_GONDER',
  'OLAY_YAYINLA'
]
const KURAL_DURUMLARI = ['AKTIF', 'PASIF']
const OLAY_DURUMLARI = ['BEKLIYOR', 'ISLENDI', 'HATA', 'ATLANDI']
const CALISMA_DURUMLARI = ['BEKLIYOR', 'ISLENIYOR', 'TAMAMLANDI', 'HATA', 'ATLANDI']
const CALISMA_MODLARI = ['CANLI', 'DRY_RUN']
const DEGER_GEREKTIRMEYEN_OPERATORLER = ['BOS', 'DOLU']

const hataMetni = (hata, varsayilan) =>
  hata?.response?.data?.message || hata?.response?.data?.error || varsayilan
const bosMetin = (deger) => String(deger ?? '').trim()
const sayiVeyaNull = (deger) => {
  if (deger === '' || deger === null || deger === undefined) return null
  const sayi = Number(deger)
  return Number.isFinite(sayi) ? sayi : null
}

/* ------------------------- Etiketler ------------------------- */
const varlikTurEtiketi = (kod) =>
  ({
    CARI: t('otomasyon.varlikCARI'),
    STOK: t('otomasyon.varlikSTOK'),
    FATURA: t('otomasyon.varlikFATURA'),
    PERSONEL: t('otomasyon.varlikPERSONEL'),
    PROJE: t('otomasyon.varlikPROJE'),
    SIPARIS: t('otomasyon.varlikSIPARIS'),
    GOREV: t('otomasyon.varlikGOREV')
  })[kod] || kod || '-'

const olayEtiketi = (olay) =>
  ({
    OLUSTURULDU: t('otomasyon.olayOLUSTURULDU'),
    GUNCELLENDI: t('otomasyon.olayGUNCELLENDI'),
    SILINDI: t('otomasyon.olaySILINDI'),
    DURUM_DEGISTI: t('otomasyon.olayDURUM_DEGISTI')
  })[olay] || olay || '-'

const olayTuruEtiketi = (tur) => {
  if (!tur) return '-'
  if (VARLIK_TURLERI.includes(tur)) return varlikTurEtiketi(tur)
  return olayEtiketi(tur)
}

const operatorEtiketi = (operator) =>
  ({
    ESITTIR: t('otomasyon.opESITTIR'),
    ESIT_DEGIL: t('otomasyon.opESIT_DEGIL'),
    ICERIR: t('otomasyon.opICERIR'),
    ICERMEZ: t('otomasyon.opICERMEZ'),
    BUYUK: t('otomasyon.opBUYUK'),
    KUCUK: t('otomasyon.opKUCUK'),
    BUYUK_ESIT: t('otomasyon.opBUYUK_ESIT'),
    KUCUK_ESIT: t('otomasyon.opKUCUK_ESIT'),
    BOS: t('otomasyon.opBOS'),
    DOLU: t('otomasyon.opDOLU'),
    ICINDE: t('otomasyon.opICINDE')
  })[operator] || operator || '-'

const aksiyonTipiEtiketi = (tip) =>
  ({
    BILDIRIM_OLUSTUR: t('otomasyon.aksiyonBILDIRIM_OLUSTUR'),
    GOREV_OLUSTUR: t('otomasyon.aksiyonGOREV_OLUSTUR'),
    OZEL_ALAN_GUNCELLE: t('otomasyon.aksiyonOZEL_ALAN_GUNCELLE'),
    EPOSTA_GONDER: t('otomasyon.aksiyonEPOSTA_GONDER'),
    OLAY_YAYINLA: t('otomasyon.aksiyonOLAY_YAYINLA')
  })[tip] || tip || '-'

const kuralDurumEtiketi = (durum) =>
  ({
    AKTIF: t('otomasyon.durumAKTIF'),
    PASIF: t('otomasyon.durumPASIF')
  })[durum] || durum || '-'

const olayDurumEtiketi = (durum) =>
  ({
    BEKLIYOR: t('otomasyon.durumBEKLIYOR'),
    ISLENDI: t('otomasyon.durumISLENDI'),
    HATA: t('otomasyon.durumHATA'),
    ATLANDI: t('otomasyon.durumATLANDI')
  })[durum] || durum || '-'
const olayDurumSeverity = (durum) =>
  ({
    BEKLIYOR: 'warn',
    ISLENDI: 'success',
    HATA: 'danger',
    ATLANDI: 'secondary'
  })[durum] || 'secondary'

const calismaDurumEtiketi = (durum) =>
  ({
    BEKLIYOR: t('otomasyon.durumBEKLIYOR'),
    ISLENIYOR: t('otomasyon.durumISLENIYOR'),
    TAMAMLANDI: t('otomasyon.durumTAMAMLANDI'),
    HATA: t('otomasyon.durumHATA'),
    ATLANDI: t('otomasyon.durumATLANDI')
  })[durum] || durum || '-'
const calismaDurumSeverity = (durum) =>
  ({
    BEKLIYOR: 'warn',
    ISLENIYOR: 'info',
    TAMAMLANDI: 'success',
    HATA: 'danger',
    ATLANDI: 'secondary'
  })[durum] || 'secondary'

const modEtiketi = (mod) =>
  ({
    CANLI: t('otomasyon.modCANLI'),
    DRY_RUN: t('otomasyon.modDRY_RUN')
  })[mod] || mod || '-'

const varlikSecenekleri = computed(() =>
  VARLIK_TURLERI.map((kod) => ({ value: kod, label: varlikTurEtiketi(kod) }))
)
const varlikFiltreSecenekleri = computed(() => [
  { value: '', label: t('otomasyon.tumVarlikTurleri') },
  ...varlikSecenekleri.value
])
const olaySecenekleri = computed(() =>
  OLAYLAR.map((olay) => ({ value: olay, label: olayEtiketi(olay) }))
)
const operatorSecenekleri = computed(() =>
  OPERATORLER.map((op) => ({ value: op, label: operatorEtiketi(op) }))
)
const aksiyonTipiSecenekleri = computed(() =>
  AKSIYON_TIPLERI.map((tip) => ({ value: tip, label: aksiyonTipiEtiketi(tip) }))
)
const kuralDurumSecenekleri = computed(() =>
  KURAL_DURUMLARI.map((durum) => ({ value: durum, label: kuralDurumEtiketi(durum) }))
)
const kuralDurumFiltreSecenekleri = computed(() => [
  { value: '', label: t('otomasyon.tumDurumlar') },
  ...kuralDurumSecenekleri.value
])
const olayDurumFiltreSecenekleri = computed(() => [
  { value: '', label: t('otomasyon.tumDurumlar') },
  ...OLAY_DURUMLARI.map((durum) => ({ value: durum, label: olayDurumEtiketi(durum) }))
])
const calismaDurumFiltreSecenekleri = computed(() => [
  { value: '', label: t('otomasyon.tumDurumlar') },
  ...CALISMA_DURUMLARI.map((durum) => ({ value: durum, label: calismaDurumEtiketi(durum) }))
])
const calismaModFiltreSecenekleri = computed(() => [
  { value: '', label: t('otomasyon.tumModlar') },
  ...CALISMA_MODLARI.map((mod) => ({ value: mod, label: modEtiketi(mod) }))
])

const operatorDegerGerektirmez = (operator) =>
  DEGER_GEREKTIRMEYEN_OPERATORLER.includes(operator)

const degerMetni = (deger) => {
  if (deger == null) return '-'
  if (typeof deger === 'object') return JSON.stringify(deger)
  return String(deger)
}

const kisaltMetin = (metin, uzunluk = 12) => {
  if (!metin) return '-'
  const s = String(metin)
  return s.length > uzunluk ? `${s.slice(0, uzunluk)}…` : s
}

const prettyJson = (deger) => {
  if (deger == null) return '-'
  if (typeof deger === 'string') {
    try {
      return JSON.stringify(JSON.parse(deger), null, 2)
    } catch {
      return deger
    }
  }
  try {
    return JSON.stringify(deger, null, 2)
  } catch {
    return String(deger)
  }
}

const tariheCevir = (deger) => {
  if (!deger) return null
  const d = deger instanceof Date ? deger : new Date(deger)
  return isNaN(d.getTime()) ? null : d
}
const sureHesapla = (calisma) => {
  const bas = tariheCevir(calisma?.baslangicTarihi)
  const bit = tariheCevir(calisma?.bitisTarihi)
  if (!bas || !bit) return '-'
  const ms = Math.max(0, bit.getTime() - bas.getTime())
  if (ms >= 1000) return t('otomasyon.sureSn', { deger: (ms / 1000).toFixed(1) })
  return t('otomasyon.sureMs', { deger: ms })
}

/* ------------------------- Sekmeler ------------------------- */
const sekmeler = [
  { id: 'kurallar', labelKey: 'otomasyon.tabKurallar', icon: 'pi pi-sliders-h' },
  { id: 'olaylar', labelKey: 'otomasyon.tabOlaylar', icon: 'pi pi-inbox' },
  { id: 'calismalar', labelKey: 'otomasyon.tabCalismalar', icon: 'pi pi-history' }
]
const aktifSekme = ref('kurallar')

const sekmeSec = (id) => {
  aktifSekme.value = id
  if (id === 'kurallar') kurallariYukle()
  if (id === 'olaylar') olaylarYukle()
  if (id === 'calismalar') {
    tumKurallariYukle()
    calismalarYukle()
  }
}
const sekmeKaydir = (yon) => {
  const i = sekmeler.findIndex((s) => s.id === aktifSekme.value)
  const yeni = (i + yon + sekmeler.length) % sekmeler.length
  sekmeSec(sekmeler[yeni].id)
  requestAnimationFrame(() => {
    document.getElementById(`otomasyon-tab-${sekmeler[yeni].id}`)?.focus?.()
  })
}

/* ------------------------- Ozet ------------------------- */
const ozet = ref(null)
const ozetYukleniyor = ref(false)
const ozetHata = ref('')
const ozetYukle = async () => {
  ozetYukleniyor.value = true
  ozetHata.value = ''
  try {
    const res = await otomasyonAPI.ozet()
    ozet.value = res?.data || {}
  } catch (e) {
    ozetHata.value = hataMetni(e, t('otomasyon.ozetHata'))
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
    const res = await otomasyonAPI.kullanicilar()
    kullanicilar.value = Array.isArray(res?.data) ? res.data : []
    kullanicilarYuklendi = true
  } catch (e) {
    toastBildirim.hata(hataMetni(e, t('otomasyon.kullaniciYukleHata')))
  }
}
const kullaniciSecenekleri = computed(() =>
  kullanicilar.value.map((k) => ({ value: k.id, label: k.ad || String(k.id) }))
)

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
  onay.baslik = baslik || t('otomasyon.onayBaslik')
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
      ? hataMetni(e, onay.hataYedek || t('otomasyon.islemHatasi'))
      : e?.message || onay.hataYedek || t('otomasyon.islemHatasi')
    toastBildirim.hata(mesaj)
    onay.gorunur = false
  } finally {
    onayYukleniyor.value = false
  }
}

/* ------------------------- Kuyruk isle ------------------------- */
const kuyrukIsleniyor = ref(false)
const kuyruguIsle = async () => {
  if (kuyrukIsleniyor.value) return
  kuyrukIsleniyor.value = true
  try {
    const res = await otomasyonAPI.olaylariIsle({})
    const veri = res?.data || {}
    const mesaj = t('otomasyon.kuyrukIslendiSonuc', {
      islenen: veri.islenen ?? 0,
      basarili: veri.basarili ?? 0,
      hatali: veri.hatali ?? 0,
      atlanan: veri.atlanan ?? 0
    })
    if ((veri.hatali ?? 0) > 0) toastBildirim.uyari(mesaj)
    else toastBildirim.basarili(mesaj)
    ozetYukle()
    if (aktifSekme.value === 'olaylar') olaylarYukle()
    if (aktifSekme.value === 'calismalar') calismalarYukle()
    if (aktifSekme.value === 'kurallar') kurallariYukle()
  } catch (e) {
    toastBildirim.hata(hataMetni(e, t('otomasyon.kuyrukIsleHata')))
  } finally {
    kuyrukIsleniyor.value = false
  }
}

/* ------------------------- Kurallar ------------------------- */
const kurallar = ref([])
const kuralYukleniyor = ref(false)
const kuralHata = ref('')
const kuralFiltre = reactive({ q: '', durum: '', varlikTuru: '' })
const kuralSayfa = ref(0)
const kuralToplamSayfa = ref(0)
const kuralDurumIsleniyor = ref(null)
let kuralAramaZamanlayici = null

const kurallariYukle = async () => {
  kuralYukleniyor.value = true
  kuralHata.value = ''
  try {
    const params = { sayfa: kuralSayfa.value, boyut: 20 }
    if (bosMetin(kuralFiltre.q)) params.q = bosMetin(kuralFiltre.q)
    if (kuralFiltre.durum) params.durum = kuralFiltre.durum
    if (kuralFiltre.varlikTuru) params.varlikTuru = kuralFiltre.varlikTuru
    const res = await otomasyonAPI.kurallar(params)
    const veri = res?.data || {}
    kurallar.value = Array.isArray(veri.content) ? veri.content : []
    kuralToplamSayfa.value = Number(veri.totalPages) || 0
  } catch (e) {
    kuralHata.value = hataMetni(e, t('otomasyon.kuralListHata'))
    kurallar.value = []
    kuralToplamSayfa.value = 0
  } finally {
    kuralYukleniyor.value = false
  }
}
const kuralFiltreDegisti = () => {
  kuralSayfa.value = 0
  kurallariYukle()
}
const kuralFiltreTemizle = () => {
  kuralFiltre.q = ''
  kuralFiltre.durum = ''
  kuralFiltre.varlikTuru = ''
  kuralSayfa.value = 0
  kurallariYukle()
}
const kuralSayfaDegistir = (yeni) => {
  if (yeni < 0 || (kuralToplamSayfa.value && yeni >= kuralToplamSayfa.value)) return
  kuralSayfa.value = yeni
  kurallariYukle()
}
watch(
  () => kuralFiltre.q,
  () => {
    if (kuralAramaZamanlayici) clearTimeout(kuralAramaZamanlayici)
    kuralAramaZamanlayici = setTimeout(() => {
      kuralSayfa.value = 0
      kurallariYukle()
    }, 350)
  }
)
onUnmounted(() => {
  if (kuralAramaZamanlayici) clearTimeout(kuralAramaZamanlayici)
  if (olayAramaZamanlayici) clearTimeout(olayAramaZamanlayici)
})

const kuralDurumDegistir = async (kural) => {
  if (kuralDurumIsleniyor.value != null) return
  const yeniDurum = kural.durum === 'AKTIF' ? 'PASIF' : 'AKTIF'
  kuralDurumIsleniyor.value = kural.id
  try {
    await otomasyonAPI.kuralDurumGuncelle(kural.id, { durum: yeniDurum })
    toastBildirim.basarili(t('otomasyon.kuralDurumGuncellendi'))
    await Promise.all([kurallariYukle(), ozetYukle()])
  } catch (e) {
    toastBildirim.hata(hataMetni(e, t('otomasyon.kuralDurumHata')))
  } finally {
    kuralDurumIsleniyor.value = null
  }
}

const kuralSilOnayAc = (kural) => {
  onayAc({
    baslik: t('otomasyon.onayBaslik'),
    mesaj: t('otomasyon.kuralSilOnay', { ad: kural.ad || kural.kuralNo || '' }),
    onayLabel: t('common.delete'),
    tehlikeli: true,
    hataYedek: t('otomasyon.kuralSilHata'),
    islem: async () => {
      await otomasyonAPI.kuralSil(kural.id)
      toastBildirim.basarili(t('otomasyon.kuralSilindi'))
      await Promise.all([kurallariYukle(), ozetYukle()])
    }
  })
}

/* ------------------------- Kural form ------------------------- */
const kuralFormGorunur = ref(false)
const kuralFormYukleniyor = ref(false)
const kuralKaydediliyor = ref(false)
const kuralFormHata = reactive({ ad: '', genel: '' })

const bosAksiyon = (tip = 'BILDIRIM_OLUSTUR') => ({
  tip,
  kullaniciId: null,
  baslik: '',
  mesaj: '',
  aciklama: '',
  atananKullaniciId: null,
  bitis: '',
  alanKodu: '',
  deger: '',
  alici: '',
  konu: '',
  icerik: '',
  yayinVarlikTuru: 'CARI',
  yayinKayitId: '',
  yayinOlay: 'OLUSTURULDU',
  yayinVeri: ''
})
const bosKuralForm = () => ({
  id: null,
  ad: '',
  aciklama: '',
  varlikTuru: 'CARI',
  olay: 'OLUSTURULDU',
  oncelik: '100',
  durum: 'AKTIF',
  kosullar: [],
  aksiyonlar: []
})
const kuralForm = reactive(bosKuralForm())

const kosulEkle = () => {
  kuralForm.kosullar.push({ alan: '', operator: 'ESITTIR', deger: '' })
}
const kosulSil = (index) => {
  kuralForm.kosullar.splice(index, 1)
}
const aksiyonEkle = () => {
  kuralForm.aksiyonlar.push(bosAksiyon('BILDIRIM_OLUSTUR'))
}
const aksiyonSil = (index) => {
  kuralForm.aksiyonlar.splice(index, 1)
}

const aksiyonModelineCevir = (ham) => {
  const a = bosAksiyon(ham?.tip || 'BILDIRIM_OLUSTUR')
  if (!ham || typeof ham !== 'object') return a
  a.tip = ham.tip || a.tip
  a.kullaniciId = ham.kullaniciId ?? a.kullaniciId
  a.baslik = ham.baslik ?? ''
  a.mesaj = ham.mesaj ?? ''
  a.aciklama = ham.aciklama ?? ''
  a.atananKullaniciId = ham.atananKullaniciId ?? ham.atanan ?? null
  a.bitis = ham.bitis ? String(ham.bitis).slice(0, 10) : ''
  a.alanKodu = ham.alanKodu ?? ''
  a.deger = ham.deger != null ? String(ham.deger) : ''
  a.alici = ham.alici ?? ''
  a.konu = ham.konu ?? ''
  a.icerik = ham.icerik ?? ''
  a.yayinVarlikTuru = ham.varlikTuru ?? 'CARI'
  a.yayinKayitId = ham.kayitId != null ? String(ham.kayitId) : ''
  a.yayinOlay = ham.olay ?? 'OLUSTURULDU'
  a.yayinVeri = ham.veri != null ? JSON.stringify(ham.veri, null, 2) : ''
  return a
}

const kuralYeniAc = async () => {
  Object.assign(kuralForm, bosKuralForm())
  kuralForm.aksiyonlar = [bosAksiyon('BILDIRIM_OLUSTUR')]
  kuralFormHata.ad = ''
  kuralFormHata.genel = ''
  kuralFormYukleniyor.value = false
  kuralFormGorunur.value = true
  await kullanicilariYukle()
}

const kuralDuzenleAc = async (kural) => {
  Object.assign(kuralForm, bosKuralForm())
  kuralForm.id = kural.id
  kuralFormHata.ad = ''
  kuralFormHata.genel = ''
  kuralFormGorunur.value = true
  kuralFormYukleniyor.value = true
  kullanicilariYukle()
  try {
    const res = await otomasyonAPI.kural(kural.id)
    const detay = res?.data || {}
    kuralForm.ad = detay.ad ?? kural.ad ?? ''
    kuralForm.aciklama = detay.aciklama ?? kural.aciklama ?? ''
    kuralForm.varlikTuru = detay.varlikTuru ?? kural.varlikTuru ?? 'CARI'
    kuralForm.olay = detay.olay ?? kural.olay ?? 'OLUSTURULDU'
    kuralForm.oncelik = detay.oncelik != null ? String(detay.oncelik) : String(kural.oncelik ?? 100)
    kuralForm.durum = detay.durum ?? kural.durum ?? 'AKTIF'
    kuralForm.kosullar = Array.isArray(detay.kosullar)
      ? detay.kosullar.map((k) => ({
          alan: k?.alan ?? '',
          operator: k?.operator ?? 'ESITTIR',
          deger: k?.deger != null ? String(k.deger) : ''
        }))
      : []
    kuralForm.aksiyonlar = Array.isArray(detay.aksiyonlar)
      ? detay.aksiyonlar.map((a) => aksiyonModelineCevir(a))
      : []
  } catch (e) {
    toastBildirim.hata(hataMetni(e, t('otomasyon.kuralDetayHata')))
    kuralFormGorunur.value = false
  } finally {
    kuralFormYukleniyor.value = false
  }
}

const kuralDogrula = () => {
  for (const kosul of kuralForm.kosullar) {
    if (!bosMetin(kosul.alan)) return t('otomasyon.kosulAlanGerekli')
    if (!operatorDegerGerektirmez(kosul.operator) && !bosMetin(kosul.deger)) {
      return t('otomasyon.kosulDegerGerekli')
    }
  }
  if (!kuralForm.aksiyonlar.length) return t('otomasyon.aksiyonGerekli')
  for (const aksiyon of kuralForm.aksiyonlar) {
    if (aksiyon.tip === 'BILDIRIM_OLUSTUR') {
      if (aksiyon.kullaniciId == null || aksiyon.kullaniciId === '') {
        return t('otomasyon.aksiyonAlanlariGerekli')
      }
      if (!bosMetin(aksiyon.baslik) || !bosMetin(aksiyon.mesaj)) {
        return t('otomasyon.aksiyonAlanlariGerekli')
      }
    } else if (aksiyon.tip === 'GOREV_OLUSTUR') {
      if (!bosMetin(aksiyon.baslik)) return t('otomasyon.aksiyonAlanlariGerekli')
    } else if (aksiyon.tip === 'OZEL_ALAN_GUNCELLE') {
      if (!bosMetin(aksiyon.alanKodu)) return t('otomasyon.aksiyonAlanlariGerekli')
    } else if (aksiyon.tip === 'EPOSTA_GONDER') {
      if (!bosMetin(aksiyon.alici) || !bosMetin(aksiyon.konu) || !bosMetin(aksiyon.icerik)) {
        return t('otomasyon.aksiyonAlanlariGerekli')
      }
    } else if (aksiyon.tip === 'OLAY_YAYINLA') {
      if (
        !bosMetin(aksiyon.yayinVarlikTuru) ||
        !bosMetin(aksiyon.yayinKayitId) ||
        !bosMetin(aksiyon.yayinOlay)
      ) {
        return t('otomasyon.aksiyonAlanlariGerekli')
      }
      if (bosMetin(aksiyon.yayinVeri)) {
        try {
          JSON.parse(aksiyon.yayinVeri)
        } catch {
          return t('otomasyon.gecersizJson')
        }
      }
    }
  }
  return ''
}

const aksiyonPayload = (aksiyon) => {
  if (aksiyon.tip === 'BILDIRIM_OLUSTUR') {
    return {
      tip: aksiyon.tip,
      kullaniciId: aksiyon.kullaniciId,
      baslik: bosMetin(aksiyon.baslik),
      mesaj: bosMetin(aksiyon.mesaj)
    }
  }
  if (aksiyon.tip === 'GOREV_OLUSTUR') {
    const payload = { tip: aksiyon.tip, baslik: bosMetin(aksiyon.baslik) }
    if (bosMetin(aksiyon.aciklama)) payload.aciklama = bosMetin(aksiyon.aciklama)
    if (aksiyon.atananKullaniciId != null && aksiyon.atananKullaniciId !== '') {
      payload.atananKullaniciId = aksiyon.atananKullaniciId
    }
    if (bosMetin(aksiyon.bitis)) payload.bitis = bosMetin(aksiyon.bitis)
    return payload
  }
  if (aksiyon.tip === 'OZEL_ALAN_GUNCELLE') {
    return {
      tip: aksiyon.tip,
      alanKodu: bosMetin(aksiyon.alanKodu),
      deger: bosMetin(aksiyon.deger)
    }
  }
  if (aksiyon.tip === 'EPOSTA_GONDER') {
    return {
      tip: aksiyon.tip,
      alici: bosMetin(aksiyon.alici),
      konu: bosMetin(aksiyon.konu),
      icerik: bosMetin(aksiyon.icerik)
    }
  }
  if (aksiyon.tip === 'OLAY_YAYINLA') {
    const payload = {
      tip: aksiyon.tip,
      varlikTuru: aksiyon.yayinVarlikTuru,
      kayitId: bosMetin(aksiyon.yayinKayitId),
      olay: aksiyon.yayinOlay
    }
    if (bosMetin(aksiyon.yayinVeri)) payload.veri = JSON.parse(aksiyon.yayinVeri)
    return payload
  }
  return { tip: aksiyon.tip }
}

const kuralKaydet = async () => {
  if (kuralKaydediliyor.value) return
  kuralFormHata.ad = ''
  kuralFormHata.genel = ''
  const ad = bosMetin(kuralForm.ad)
  if (!ad) {
    kuralFormHata.ad = t('otomasyon.kuralAdGerekli')
    return
  }
  const dogrulamaHatasi = kuralDogrula()
  if (dogrulamaHatasi) {
    kuralFormHata.genel = dogrulamaHatasi
    return
  }
  const kosullar = kuralForm.kosullar.map((k) => {
    const kosul = { alan: bosMetin(k.alan), operator: k.operator }
    if (!operatorDegerGerektirmez(k.operator)) kosul.deger = bosMetin(k.deger)
    return kosul
  })
  const payload = {
    ad,
    aciklama: bosMetin(kuralForm.aciklama) || null,
    varlikTuru: kuralForm.varlikTuru,
    olay: kuralForm.olay,
    kosullar,
    aksiyonlar: kuralForm.aksiyonlar.map((a) => aksiyonPayload(a)),
    oncelik: sayiVeyaNull(kuralForm.oncelik) ?? 0,
    durum: kuralForm.durum
  }
  kuralKaydediliyor.value = true
  try {
    if (kuralForm.id) {
      await otomasyonAPI.kuralGuncelle(kuralForm.id, payload)
      toastBildirim.basarili(t('otomasyon.kuralGuncellendi'))
    } else {
      await otomasyonAPI.kuralOlustur(payload)
      toastBildirim.basarili(t('otomasyon.kuralOlusturuldu'))
    }
    kuralFormGorunur.value = false
    await Promise.all([kurallariYukle(), ozetYukle()])
  } catch (e) {
    toastBildirim.hata(hataMetni(e, t('otomasyon.kuralKaydetHata')))
  } finally {
    kuralKaydediliyor.value = false
  }
}

/* ------------------------- Dry-run ------------------------- */
const dene = reactive({
  gorunur: false,
  kural: null,
  kayitId: '',
  olay: '',
  veri: '',
  hata: '',
  sonuc: null,
  calistiriliyor: false
})
const deneOlaySecenekleri = computed(() => [
  { value: '', label: t('otomasyon.deneKuralOlayi') },
  ...olaySecenekleri.value
])

const deneAc = (kural) => {
  dene.kural = kural
  dene.kayitId = ''
  dene.olay = ''
  dene.veri = ''
  dene.hata = ''
  dene.sonuc = null
  dene.calistiriliyor = false
  dene.gorunur = true
}

const deneCalistir = async () => {
  if (dene.calistiriliyor || !dene.kural) return
  dene.hata = ''
  const kayitId = bosMetin(dene.kayitId)
  if (!kayitId) {
    dene.hata = t('otomasyon.deneKayitIdGerekli')
    return
  }
  const payload = { kayitId }
  if (dene.olay) payload.olay = dene.olay
  if (bosMetin(dene.veri)) {
    try {
      payload.veri = JSON.parse(dene.veri)
    } catch {
      dene.hata = t('otomasyon.gecersizJson')
      return
    }
  }
  dene.calistiriliyor = true
  try {
    const res = await otomasyonAPI.kuralDene(dene.kural.id, payload)
    dene.sonuc = res?.data || null
    ozetYukle()
  } catch (e) {
    const mesaj = hataMetni(e, t('otomasyon.deneHata'))
    dene.hata = mesaj
    toastBildirim.hata(mesaj)
  } finally {
    dene.calistiriliyor = false
  }
}

/* ------------------------- Olay kuyrugu ------------------------- */
const olaylar = ref([])
const olayYukleniyor = ref(false)
const olayHata = ref('')
const olayFiltre = reactive({ q: '', durum: '', varlikTuru: '' })
const olaySayfa = ref(0)
const olayToplamSayfa = ref(0)
let olayAramaZamanlayici = null

const olaylarYukle = async () => {
  olayYukleniyor.value = true
  olayHata.value = ''
  try {
    const params = { sayfa: olaySayfa.value, boyut: 20 }
    if (bosMetin(olayFiltre.q)) params.q = bosMetin(olayFiltre.q)
    if (olayFiltre.durum) params.durum = olayFiltre.durum
    if (olayFiltre.varlikTuru) params.varlikTuru = olayFiltre.varlikTuru
    const res = await otomasyonAPI.olaylar(params)
    const veri = res?.data || {}
    olaylar.value = Array.isArray(veri.content) ? veri.content : []
    olayToplamSayfa.value = Number(veri.totalPages) || 0
  } catch (e) {
    olayHata.value = hataMetni(e, t('otomasyon.olayListHata'))
    olaylar.value = []
    olayToplamSayfa.value = 0
  } finally {
    olayYukleniyor.value = false
  }
}
const olayFiltreDegisti = () => {
  olaySayfa.value = 0
  olaylarYukle()
}
const olaySayfaDegistir = (yeni) => {
  if (yeni < 0 || (olayToplamSayfa.value && yeni >= olayToplamSayfa.value)) return
  olaySayfa.value = yeni
  olaylarYukle()
}
watch(
  () => olayFiltre.q,
  () => {
    if (olayAramaZamanlayici) clearTimeout(olayAramaZamanlayici)
    olayAramaZamanlayici = setTimeout(() => {
      olaySayfa.value = 0
      olaylarYukle()
    }, 350)
  }
)

/* ------------------------- Olay yayinla ------------------------- */
const olayYayinGorunur = ref(false)
const olayYayinlaniyor = ref(false)
const olayYayinHata = ref('')
const olayYayinForm = reactive({
  varlikTuru: 'CARI',
  kayitId: '',
  olay: 'OLUSTURULDU',
  idempotencyKey: '',
  derinlik: '0',
  veri: ''
})

const olayYayinlaAc = () => {
  olayYayinForm.varlikTuru = 'CARI'
  olayYayinForm.kayitId = ''
  olayYayinForm.olay = 'OLUSTURULDU'
  olayYayinForm.idempotencyKey = ''
  olayYayinForm.derinlik = '0'
  olayYayinForm.veri = ''
  olayYayinHata.value = ''
  olayYayinGorunur.value = true
}

const olayYayinlaGonder = async () => {
  if (olayYayinlaniyor.value) return
  olayYayinHata.value = ''
  const kayitId = bosMetin(olayYayinForm.kayitId)
  if (!kayitId) {
    olayYayinHata.value = t('otomasyon.olayKayitGerekli')
    return
  }
  if (!olayYayinForm.olay) {
    olayYayinHata.value = t('otomasyon.olaySecGerekli')
    return
  }
  const payload = {
    varlikTuru: olayYayinForm.varlikTuru,
    kayitId,
    olay: olayYayinForm.olay,
    derinlik: sayiVeyaNull(olayYayinForm.derinlik) ?? 0
  }
  if (bosMetin(olayYayinForm.idempotencyKey)) {
    payload.idempotencyKey = bosMetin(olayYayinForm.idempotencyKey)
  }
  if (bosMetin(olayYayinForm.veri)) {
    try {
      payload.veri = JSON.parse(olayYayinForm.veri)
    } catch {
      olayYayinHata.value = t('otomasyon.gecersizJson')
      return
    }
  }
  olayYayinlaniyor.value = true
  try {
    const res = await otomasyonAPI.olayYayinla(payload)
    const veri = res?.data || {}
    if (veri.mevcutMu) {
      toastBildirim.bilgi(t('otomasyon.olayMevcut'))
    } else {
      toastBildirim.basarili(t('otomasyon.olayYayinlandi'))
    }
    olayYayinGorunur.value = false
    ozetYukle()
    if (aktifSekme.value === 'olaylar') olaylarYukle()
  } catch (e) {
    toastBildirim.hata(hataMetni(e, t('otomasyon.olayYayinlaHata')))
  } finally {
    olayYayinlaniyor.value = false
  }
}

/* ------------------------- Olay detay ------------------------- */
const olayDetay = reactive({
  gorunur: false,
  yukleniyor: false,
  hata: '',
  olay: null,
  calismalar: []
})

const olayDetayAc = async (olay) => {
  if (!olay?.id) return
  olayDetay.olay = null
  olayDetay.calismalar = []
  olayDetay.hata = ''
  olayDetay.gorunur = true
  olayDetay.yukleniyor = true
  try {
    const res = await otomasyonAPI.olay(olay.id)
    const veri = res?.data || {}
    olayDetay.olay = veri.olay || null
    olayDetay.calismalar = Array.isArray(veri.calismalar) ? veri.calismalar : []
  } catch (e) {
    olayDetay.hata = hataMetni(e, t('otomasyon.olayDetayHata'))
  } finally {
    olayDetay.yukleniyor = false
  }
}

/* ------------------------- Kural gecmisi ------------------------- */
const kuralGecmis = reactive({
  gorunur: false,
  kural: null,
  yukleniyor: false,
  hata: '',
  liste: [],
  sayfa: 0,
  toplamSayfa: 0
})

const kuralGecmisYukle = async () => {
  if (!kuralGecmis.kural) return
  kuralGecmis.yukleniyor = true
  kuralGecmis.hata = ''
  try {
    const res = await otomasyonAPI.calismalar({
      kuralId: kuralGecmis.kural.id,
      sayfa: kuralGecmis.sayfa,
      boyut: 10
    })
    const veri = res?.data || {}
    kuralGecmis.liste = Array.isArray(veri.content) ? veri.content : []
    kuralGecmis.toplamSayfa = Number(veri.totalPages) || 0
  } catch (e) {
    kuralGecmis.hata = hataMetni(e, t('otomasyon.gecmisHata'))
    kuralGecmis.liste = []
    kuralGecmis.toplamSayfa = 0
  } finally {
    kuralGecmis.yukleniyor = false
  }
}
const kuralGecmisAc = (kural) => {
  kuralGecmis.kural = kural
  kuralGecmis.liste = []
  kuralGecmis.sayfa = 0
  kuralGecmis.toplamSayfa = 0
  kuralGecmis.hata = ''
  kuralGecmis.gorunur = true
  kuralGecmisYukle()
}
const kuralGecmisSayfaDegistir = (yeni) => {
  if (yeni < 0 || (kuralGecmis.toplamSayfa && yeni >= kuralGecmis.toplamSayfa)) return
  kuralGecmis.sayfa = yeni
  kuralGecmisYukle()
}

/* ------------------------- Calisma gecmisi ------------------------- */
const calismalar = ref([])
const calismalarYukleniyor = ref(false)
const calismaHata = ref('')
const calismaFiltre = reactive({ kuralId: '', durum: '', mod: '' })
const calismaSayfa = ref(0)
const calismaToplamSayfa = ref(0)
const tumKurallar = ref([])
let tumKurallarYuklendi = false

const tumKurallariYukle = async () => {
  if (tumKurallarYuklendi) return
  try {
    const res = await otomasyonAPI.kurallar({ sayfa: 0, boyut: 100 })
    const veri = res?.data || {}
    tumKurallar.value = Array.isArray(veri.content)
      ? veri.content
      : Array.isArray(res?.data)
        ? res.data
        : []
    tumKurallarYuklendi = true
  } catch {
    tumKurallar.value = []
  }
}
const kuralFiltreSecenekleri = computed(() => [
  { value: '', label: t('otomasyon.tumKurallar') },
  ...tumKurallar.value.map((k) => ({
    value: k.id,
    label: `${k.kuralNo ? `${k.kuralNo} · ` : ''}${k.ad || ''}`
  }))
])

const calismalarYukle = async () => {
  calismalarYukleniyor.value = true
  calismaHata.value = ''
  try {
    const params = { sayfa: calismaSayfa.value, boyut: 20 }
    if (calismaFiltre.kuralId !== '' && calismaFiltre.kuralId != null) {
      params.kuralId = calismaFiltre.kuralId
    }
    if (calismaFiltre.durum) params.durum = calismaFiltre.durum
    if (calismaFiltre.mod) params.mod = calismaFiltre.mod
    const res = await otomasyonAPI.calismalar(params)
    const veri = res?.data || {}
    calismalar.value = Array.isArray(veri.content) ? veri.content : []
    calismaToplamSayfa.value = Number(veri.totalPages) || 0
  } catch (e) {
    calismaHata.value = hataMetni(e, t('otomasyon.calismaListHata'))
    calismalar.value = []
    calismaToplamSayfa.value = 0
  } finally {
    calismalarYukleniyor.value = false
  }
}
const calismaFiltreDegisti = () => {
  calismaSayfa.value = 0
  calismalarYukle()
}
const calismaFiltreTemizle = () => {
  calismaFiltre.kuralId = ''
  calismaFiltre.durum = ''
  calismaFiltre.mod = ''
  calismaSayfa.value = 0
  calismalarYukle()
}
const calismaSayfaDegistir = (yeni) => {
  if (yeni < 0 || (calismaToplamSayfa.value && yeni >= calismaToplamSayfa.value)) return
  calismaSayfa.value = yeni
  calismalarYukle()
}

/* ------------------------- Calisma detay ------------------------- */
const calismaDetay = reactive({
  gorunur: false,
  yukleniyor: false,
  hata: '',
  calisma: null,
  loglar: []
})

const calismaDetayAc = async (id) => {
  if (id == null) return
  calismaDetay.calisma = null
  calismaDetay.loglar = []
  calismaDetay.hata = ''
  calismaDetay.gorunur = true
  calismaDetay.yukleniyor = true
  try {
    const res = await otomasyonAPI.calisma(id)
    const veri = res?.data || {}
    calismaDetay.calisma = veri.calisma || null
    calismaDetay.loglar = Array.isArray(veri.loglar) ? veri.loglar : []
  } catch (e) {
    calismaDetay.hata = hataMetni(e, t('otomasyon.calismaDetayHata'))
  } finally {
    calismaDetay.yukleniyor = false
  }
}

const sonucNesnesi = computed(() => {
  const sonuc = calismaDetay.calisma?.sonuc
  return sonuc && typeof sonuc === 'object' && !Array.isArray(sonuc) ? sonuc : null
})
const sonucKosulSonucu = computed(() =>
  sonucNesnesi.value?.kosulSonucu != null ? sonucNesnesi.value.kosulSonucu : null
)
const sonucKosulDetaylari = computed(() =>
  Array.isArray(sonucNesnesi.value?.kosulDetaylari) ? sonucNesnesi.value.kosulDetaylari : []
)
const sonucAksiyonSonuclari = computed(() =>
  Array.isArray(sonucNesnesi.value?.aksiyonSonuclari) ? sonucNesnesi.value.aksiyonSonuclari : []
)

onMounted(() => {
  ozetYukle()
  kurallariYukle()
  kullanicilariYukle()
})
</script>

<style scoped>
.ot-sayfa {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
  min-width: 0;
}
.ot-sekmeler {
  display: flex;
  gap: var(--space-1);
  border-bottom: 1px solid var(--border);
  overflow-x: auto;
}
.ot-sekme {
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
.ot-sekme:hover {
  color: var(--text-primary);
}
.ot-sekme--aktif {
  color: var(--accent-text);
  border-bottom-color: var(--accent);
  font-weight: var(--weight-semibold);
}
.ot-sekme:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.ot-panel {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  min-width: 0;
}
.ot-kpi-grid {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: var(--space-3);
}
.ot-filtreler {
  display: grid;
  gap: var(--space-3);
  align-items: end;
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
}
.ot-filtreler--uc {
  grid-template-columns: minmax(180px, 1fr) minmax(140px, 170px) minmax(160px, 200px) auto;
}
.ot-filtreler--olay {
  grid-template-columns: minmax(180px, 1fr) minmax(140px, 170px) minmax(160px, 200px) auto;
}
.ot-filtreler--calisma {
  grid-template-columns: minmax(180px, 1fr) minmax(140px, 170px) minmax(140px, 160px) auto;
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
.ot-hata {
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
.ot-hata span {
  flex: 1 1 200px;
  min-width: 0;
  overflow-wrap: anywhere;
}
.ot-not {
  margin: 0;
  padding: var(--space-3) var(--space-4);
  border: 1px dashed var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
  color: var(--text-secondary);
  font-size: var(--font-sm);
}
.ot-iskelet {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.ot-liste {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
}
.ot-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
}
.ot-kart-ust {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.ot-kart-baslik {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
  min-width: 0;
}
.ot-no {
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
.ot-ad {
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.ot-aciklama {
  margin: 0;
  font-size: var(--font-sm);
  color: var(--text-secondary);
  line-height: 1.5;
  overflow-wrap: anywhere;
}
.ot-etiketler {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
}
.ot-kart-meta {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-3);
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.ot-meta {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  min-width: 0;
  font-size: var(--font-xs);
  color: var(--text-muted);
  overflow-wrap: anywhere;
}
.ot-kart-aksiyonlar {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
}
.ot-tablo-alan {
  overflow-x: auto;
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
}
.ot-tablo {
  width: 100%;
  border-collapse: collapse;
  font-size: var(--font-sm);
}
.ot-tablo th,
.ot-tablo td {
  padding: var(--space-2) var(--space-3);
  border-bottom: 1px solid var(--border);
  text-align: left;
  vertical-align: middle;
}
.ot-tablo tbody tr:last-child > td {
  border-bottom: 0;
}
.ot-tablo thead th {
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  color: var(--text-muted);
  white-space: nowrap;
}
.ot-sayi {
  text-align: right;
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}
.ot-satir-tiklanabilir {
  cursor: pointer;
  transition: background var(--dur-fast) ease;
}
.ot-satir-tiklanabilir:hover {
  background: var(--surface-row-hover);
}
.ot-satir-tiklanabilir:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: -2px;
}
.ot-hucre-hata {
  max-width: 240px;
  overflow-wrap: anywhere;
  color: var(--danger-text);
}
.ot-kisalt {
  display: inline-block;
  padding: var(--space-1) var(--space-2);
  border: 1px solid var(--border);
  border-radius: var(--radius-xs);
  background: var(--bg-muted);
  font-size: var(--font-xs);
  color: var(--text-secondary);
  max-width: 140px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.ot-sayfalama {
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
.ot-durum {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-4);
  color: var(--text-secondary);
  font-size: var(--font-sm);
}
.ot-bolum {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  padding: var(--space-3) var(--space-3) var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
}
.ot-bolum-ust {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.ot-bolum-baslik {
  margin: 0;
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.ot-bolum-baslik--ust {
  margin-top: var(--space-3);
}
.ot-alt-baslik {
  margin: var(--space-2) 0 0;
  font-size: var(--font-sm);
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
}
.ot-kosul-satir {
  display: grid;
  grid-template-columns: minmax(120px, 1.2fr) minmax(140px, 1fr) minmax(120px, 1.2fr) auto;
  gap: var(--space-2);
  align-items: center;
}
.ot-aksiyon-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  padding: var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
}
.ot-aksiyon-ust {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  gap: var(--space-2);
  align-items: end;
}
.ot-aksiyon-alanlar {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.ot-dene-kural {
  margin: 0;
  font-size: var(--font-sm);
  color: var(--text-secondary);
  overflow-wrap: anywhere;
}
.ot-sonuc {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
}
.ot-sonuc-ust {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.ot-sonuc-metin {
  font-size: var(--font-sm);
  color: var(--text-primary);
  font-weight: var(--weight-medium);
}
.ot-simulasyon-liste {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.ot-simulasyon-oge {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  padding: var(--space-2) var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: var(--bg-card);
  min-width: 0;
}
.ot-simulasyon-ust {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-2);
  flex-wrap: wrap;
  font-size: var(--font-sm);
  color: var(--text-primary);
}
.ot-simulasyon-mesaj {
  font-size: var(--font-sm);
  color: var(--text-secondary);
  overflow-wrap: anywhere;
}
.ot-json {
  margin: 0;
  padding: var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-muted);
  color: var(--text-secondary);
  font-size: var(--font-xs);
  line-height: 1.5;
  overflow-x: auto;
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}
.ot-detay-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-3);
  margin: 0;
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
}
.ot-detay-alan {
  min-width: 0;
}
.ot-detay-alan--genis {
  grid-column: 1 / -1;
}
.ot-detay-alan dt {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.ot-detay-alan dd {
  margin: var(--space-1) 0 0;
  font-size: var(--font-sm);
  color: var(--text-primary);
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
  .ot-kpi-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
  .ot-filtreler--uc,
  .ot-filtreler--olay,
  .ot-filtreler--calisma {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .ot-kosul-satir {
    grid-template-columns: 1fr 1fr;
  }
}
@media (max-width: 640px) {
  .ot-kpi-grid,
  .ot-filtreler--uc,
  .ot-filtreler--olay,
  .ot-filtreler--calisma {
    grid-template-columns: 1fr;
  }
  .ot-filtreler .filtre-alan--temizle {
    justify-self: start;
  }
  .form-iki-kolon,
  .ot-detay-grid,
  .ot-kosul-satir,
  .ot-aksiyon-ust {
    grid-template-columns: 1fr;
  }
  .ot-kart-aksiyonlar :deep(.p-button) {
    min-height: var(--dokunma-hedef);
  }
}
@media (prefers-reduced-motion: reduce) {
  .ot-sekme,
  .ot-satir-tiklanabilir {
    transition: none;
  }
}
</style>
