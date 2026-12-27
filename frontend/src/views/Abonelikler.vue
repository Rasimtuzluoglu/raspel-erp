<template>
  <div class="abonelik-sayfa">
    <PageHeader
      :title="t('abonelik.title')"
      :description="t('abonelik.subtitle')"
      icon="pi pi-calendar-plus"
    >
      <template #actions>
        <Button
          v-if="yazabilir"
          :label="t('abonelik.yeniAbonelik')"
          icon="pi pi-plus"
          data-test="abonelik-yeni"
          @click="yeniAbonelikAc"
        />
        <Button
          v-if="yazabilir"
          :label="t('abonelik.yeniPlan')"
          icon="pi pi-plus"
          outlined
          data-test="abonelik-yeni-plan"
          @click="yeniPlanAc"
        />
      </template>
    </PageHeader>

    <!-- Ozet / KPI seridi -->
    <div
      v-if="ozetHata"
      class="abonelik-hata"
      role="alert"
      data-test="abonelik-ozet-hata"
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
      class="abonelik-kpi-grid"
      aria-hidden="true"
      data-test="abonelik-kpi-iskelet"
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
      class="abonelik-kpi-grid"
      data-test="abonelik-kpi"
    >
      <KpiKart
        :baslik="t('abonelik.kpiAktif')"
        :deger="ozet?.aktif ?? 0"
        icon="pi pi-users"
        ton="bilgi"
        :para-birimi="false"
        data-test="kpi-aktif"
      />
      <KpiKart
        :baslik="t('abonelik.kpiMrr')"
        :deger="ozet?.mrr ?? 0"
        icon="pi pi-chart-line"
        ton="vurgu"
        para-birimi="TRY"
        data-test="kpi-mrr"
      />
      <KpiKart
        :baslik="t('abonelik.kpiYaklasan30')"
        :deger="ozet?.yaklasan30 ?? 0"
        icon="pi pi-calendar-clock"
        ton="uyari"
        :para-birimi="false"
        data-test="kpi-yaklasan"
      />
      <KpiKart
        :baslik="t('abonelik.kpiBuAyTutar')"
        :deger="ozet?.buAyTutar ?? 0"
        icon="pi pi-file"
        ton="basari"
        para-birimi="TRY"
        data-test="kpi-tutar"
      />
    </div>

    <!-- Sekmeler -->
    <div
      class="abonelik-sekmeler"
      role="tablist"
      :aria-label="t('abonelik.title')"
    >
      <button
        id="abonelik-tab-abonelikler"
        type="button"
        role="tab"
        class="abonelik-sekme"
        :class="{ 'abonelik-sekme--aktif': aktifSekme === 'abonelikler' }"
        :aria-selected="aktifSekme === 'abonelikler' ? 'true' : 'false'"
        aria-controls="abonelik-panel-abonelikler"
        :tabindex="aktifSekme === 'abonelikler' ? 0 : -1"
        data-test="abonelik-tab-abonelikler"
        @click="sekmeSec('abonelikler')"
        @keydown.right.prevent="sekmeKaydir(1)"
        @keydown.left.prevent="sekmeKaydir(-1)"
      >
        <i
          class="pi pi-list"
          aria-hidden="true"
        />
        <span>{{ t('abonelik.sekmeAbonelikler') }}</span>
      </button>
      <button
        id="abonelik-tab-planlar"
        type="button"
        role="tab"
        class="abonelik-sekme"
        :class="{ 'abonelik-sekme--aktif': aktifSekme === 'planlar' }"
        :aria-selected="aktifSekme === 'planlar' ? 'true' : 'false'"
        aria-controls="abonelik-panel-planlar"
        :tabindex="aktifSekme === 'planlar' ? 0 : -1"
        data-test="abonelik-tab-planlar"
        @click="sekmeSec('planlar')"
        @keydown.right.prevent="sekmeKaydir(1)"
        @keydown.left.prevent="sekmeKaydir(-1)"
      >
        <i
          class="pi pi-tag"
          aria-hidden="true"
        />
        <span>{{ t('abonelik.sekmePlanlar') }}</span>
      </button>
    </div>

    <!-- ABONELIKLER -->
    <section
      v-if="aktifSekme === 'abonelikler'"
      id="abonelik-panel-abonelikler"
      class="abonelik-panel"
      role="tabpanel"
      aria-labelledby="abonelik-tab-abonelikler"
    >
      <div class="abonelik-filtreler">
        <div class="filtre-alan filtre-alan--ara">
          <label
            class="filtre-etiket"
            for="abonelik-arama"
          >{{ t('abonelik.filtreAra') }}</label>
          <span class="filtre-girdi">
            <i
              class="pi pi-search"
              aria-hidden="true"
            />
            <InputText
              id="abonelik-arama"
              v-model="filtre.q"
              class="w-full"
              :placeholder="t('abonelik.filtreAraPlaceholder')"
              data-test="abonelik-filtre-arama"
            />
          </span>
        </div>
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="abonelik-filtre-durum"
          >{{ t('abonelik.filtreDurum') }}</label>
          <Select
            v-model="filtre.durum"
            input-id="abonelik-filtre-durum"
            :aria-label="t('abonelik.filtreDurum')"
            :options="durumFiltreSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            data-test="abonelik-filtre-durum"
            @change="filtreDegisti"
          />
        </div>
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="abonelik-filtre-plan"
          >{{ t('abonelik.filtrePlan') }}</label>
          <Select
            v-model="filtre.planId"
            input-id="abonelik-filtre-plan"
            :aria-label="t('abonelik.filtrePlan')"
            :options="planFiltreSecenekleri"
            option-label="ad"
            option-value="id"
            class="w-full"
            data-test="abonelik-filtre-plan"
            @change="filtreDegisti"
          />
        </div>
        <div class="filtre-alan filtre-alan--temizle">
          <Button
            :label="t('abonelik.filtreTemizle')"
            icon="pi pi-filter-slash"
            text
            size="small"
            data-test="abonelik-filtre-temizle"
            @click="filtreTemizle"
          />
        </div>
      </div>

      <div
        v-if="listeHata"
        class="abonelik-hata"
        role="alert"
        data-test="abonelik-liste-hata"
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
          @click="abonelikleriYukle"
        />
      </div>

      <div
        v-else-if="listeYukleniyor && !abonelikler.length"
        class="abonelik-iskelet"
        aria-hidden="true"
        data-test="abonelik-liste-iskelet"
      >
        <SkeletonLoader
          v-for="i in 3"
          :key="i"
          :count="1"
          height="96px"
        />
      </div>

      <EmptyState
        v-else-if="!abonelikler.length"
        yuzey
        icon="pi pi-calendar-plus"
        :message="t('abonelik.listeBos')"
        :sub-message="t('abonelik.listeBosAlt')"
        data-test="abonelik-liste-bos"
      />

      <template v-else>
        <ul
          class="abonelik-listesi"
          data-test="abonelik-listesi"
        >
          <li
            v-for="abonelik in abonelikler"
            :key="abonelik.id"
            class="abonelik-kart"
            :data-test="`abonelik-satir-${abonelik.id}`"
          >
            <div class="abonelik-kart-ust">
              <div class="abonelik-kart-baslik">
                <span class="abonelik-no">{{ abonelik.aboneNo }}</span>
                <strong class="abonelik-cari">{{ abonelik.cariAd || '-' }}</strong>
              </div>
              <Tag
                :value="durumEtiketi(abonelik.durum)"
                :severity="durumSeverity(abonelik.durum)"
              />
            </div>
            <div class="abonelik-kart-meta">
              <span class="abonelik-meta">
                <i
                  class="pi pi-tag"
                  aria-hidden="true"
                />
                {{ abonelik.planAd || '-' }}
              </span>
              <span class="abonelik-meta abonelik-meta--fiyat">
                {{ formatPara(abonelik.fiyat, abonelik.paraBirimi || 'TRY') }}
                <span class="abonelik-periyot">/ {{ periyotEtiketi(abonelik.periyot) }}</span>
              </span>
              <span class="abonelik-meta">
                <i
                  class="pi pi-calendar"
                  aria-hidden="true"
                />
                {{ t('abonelik.sonrakiFatura') }}: {{ formatTarih(abonelik.sonrakiFaturaTarihi) }}
              </span>
              <span class="abonelik-meta">
                <i
                  class="pi pi-sync"
                  aria-hidden="true"
                />
                {{ t('abonelik.otomatikYenile') }}: {{ abonelik.otomatikYenile ? t('abonelik.evet') : t('abonelik.hayir') }}
              </span>
            </div>
            <div class="abonelik-kart-aksiyonlar">
              <Button
                :label="t('abonelik.detay')"
                icon="pi pi-eye"
                size="small"
                outlined
                :data-test="`abonelik-detay-${abonelik.id}`"
                @click="abonelikAc(abonelik.id)"
              />
              <Button
                v-if="yazabilir && abonelik.durum === 'AKTIF'"
                :label="t('abonelik.duraklat')"
                icon="pi pi-pause"
                size="small"
                outlined
                :data-test="`abonelik-duraklat-${abonelik.id}`"
                @click="duraklatOnayAc(abonelik)"
              />
              <Button
                v-if="yazabilir && abonelik.durum === 'DURAKLATILDI'"
                :label="t('abonelik.devamEt')"
                icon="pi pi-play"
                size="small"
                outlined
                :data-test="`abonelik-devam-${abonelik.id}`"
                @click="devamOnayAc(abonelik)"
              />
              <Button
                v-if="yazabilir && ['AKTIF', 'DURAKLATILDI'].includes(abonelik.durum)"
                :label="t('abonelik.iptalEt')"
                icon="pi pi-ban"
                size="small"
                severity="danger"
                outlined
                :data-test="`abonelik-iptal-${abonelik.id}`"
                @click="iptalOnayAc(abonelik)"
              />
              <Button
                v-if="yazabilir && abonelik.durum === 'AKTIF'"
                :label="t('abonelik.faturaUret')"
                icon="pi pi-file"
                size="small"
                outlined
                :data-test="`abonelik-fatura-uret-${abonelik.id}`"
                @click="faturaUretOnayAc(abonelik)"
              />
            </div>
          </li>
        </ul>

        <div
          v-if="toplamSayfa > 1"
          class="abonelik-sayfalama"
          data-test="abonelik-sayfalama"
        >
          <Button
            icon="pi pi-chevron-left"
            :aria-label="t('abonelik.sayfaOnceki')"
            outlined
            size="small"
            :disabled="sayfa <= 0"
            data-test="abonelik-sayfa-onceki"
            @click="sayfaDegistir(sayfa - 1)"
          />
          <span class="sayfa-bilgi">
            {{ t('abonelik.sayfaBilgi', { sayfa: sayfa + 1, toplam: toplamSayfa }) }}
          </span>
          <Button
            icon="pi pi-chevron-right"
            :aria-label="t('abonelik.sayfaSonraki')"
            outlined
            size="small"
            :disabled="sayfa + 1 >= toplamSayfa"
            data-test="abonelik-sayfa-sonraki"
            @click="sayfaDegistir(sayfa + 1)"
          />
        </div>
      </template>
    </section>

    <!-- PLANLAR -->
    <section
      v-else
      id="abonelik-panel-planlar"
      class="abonelik-panel"
      role="tabpanel"
      aria-labelledby="abonelik-tab-planlar"
    >
      <div
        v-if="planHata"
        class="abonelik-hata"
        role="alert"
        data-test="plan-liste-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ planHata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="planlariYukle"
        />
      </div>

      <div
        v-else-if="planYukleniyor && !planlar.length"
        class="plan-grid"
        aria-hidden="true"
      >
        <SkeletonLoader
          v-for="i in 3"
          :key="i"
          :count="1"
          height="140px"
        />
      </div>

      <EmptyState
        v-else-if="!planlar.length"
        yuzey
        icon="pi pi-tag"
        :message="t('abonelik.planlarBos')"
        :sub-message="t('abonelik.planlarBosAlt')"
        data-test="plan-liste-bos"
      />

      <div
        v-else
        class="plan-grid"
        data-test="plan-listesi"
      >
        <article
          v-for="plan in planlar"
          :key="plan.id"
          class="plan-kart"
          :data-test="`plan-kart-${plan.id}`"
        >
          <header class="plan-kart-ust">
            <h3 class="plan-ad">
              {{ plan.ad }}
            </h3>
            <Tag
              :value="plan.aktif ? t('abonelik.aktif') : t('abonelik.pasif')"
              :severity="plan.aktif ? 'success' : 'secondary'"
            />
          </header>
          <p
            v-if="plan.aciklama"
            class="plan-aciklama"
          >
            {{ plan.aciklama }}
          </p>
          <p class="plan-fiyat">
            {{ formatPara(plan.tutar, plan.paraBirimi || 'TRY') }}
            <span class="plan-periyot">/ {{ periyotEtiketi(plan.periyot) }}</span>
          </p>
          <dl class="plan-meta">
            <div>
              <dt>{{ t('abonelik.kdvOrani') }}</dt>
              <dd>%{{ plan.kdvOrani ?? 0 }}</dd>
            </div>
            <div>
              <dt>{{ t('abonelik.aboneSayisi') }}</dt>
              <dd>{{ plan.aboneSayisi ?? 0 }}</dd>
            </div>
          </dl>
          <div
            v-if="yazabilir"
            class="plan-aksiyonlar"
          >
            <Button
              :label="t('abonelik.duzenle')"
              icon="pi pi-pencil"
              size="small"
              outlined
              :data-test="`plan-duzenle-${plan.id}`"
              @click="planDuzenleAc(plan)"
            />
            <Button
              :label="t('abonelik.sil')"
              icon="pi pi-trash"
              size="small"
              severity="danger"
              outlined
              :data-test="`plan-sil-${plan.id}`"
              @click="planSilOnayAc(plan)"
            />
          </div>
        </article>
      </div>
    </section>

    <!-- ABONELIK DETAY -->
    <AppDialog
      v-model:visible="detayGorunur"
      :header="t('abonelik.detayBaslik')"
      size="xl"
      data-test="abonelik-detay-dialog"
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
        <span>{{ t('abonelik.detayYukleniyor') }}</span>
      </div>
      <div
        v-else-if="detayHata"
        class="abonelik-hata"
        role="alert"
        data-test="abonelik-detay-hata"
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
      <template v-else-if="detay">
        <div class="detay-ust">
          <div>
            <p class="detay-no">
              {{ detay.abonelik?.aboneNo }}
            </p>
            <h2 class="detay-cari">
              {{ detay.abonelik?.cariAd || '-' }}
            </h2>
          </div>
          <Tag
            :value="durumEtiketi(detay.abonelik?.durum)"
            :severity="durumSeverity(detay.abonelik?.durum)"
          />
        </div>

        <h3 class="detay-bolum-baslik">
          {{ t('abonelik.detayOzet') }}
        </h3>
        <dl class="detay-grid">
          <div class="detay-alan">
            <dt>{{ t('abonelik.plan') }}</dt>
            <dd>{{ detay.abonelik?.planAd || '-' }}</dd>
          </div>
          <div class="detay-alan">
            <dt>{{ t('abonelik.fiyat') }}</dt>
            <dd>
              {{ formatPara(detay.abonelik?.fiyat, detay.abonelik?.paraBirimi || 'TRY') }}
              / {{ periyotEtiketi(detay.abonelik?.periyot) }}
            </dd>
          </div>
          <div class="detay-alan">
            <dt>{{ t('abonelik.kdvOrani') }}</dt>
            <dd>%{{ detay.abonelik?.kdvOrani ?? 0 }}</dd>
          </div>
          <div class="detay-alan">
            <dt>{{ t('abonelik.baslangicTarihi') }}</dt>
            <dd>{{ formatTarih(detay.abonelik?.baslangicTarihi) }}</dd>
          </div>
          <div class="detay-alan">
            <dt>{{ t('abonelik.bitisTarihi') }}</dt>
            <dd>{{ formatTarih(detay.abonelik?.bitisTarihi) }}</dd>
          </div>
          <div class="detay-alan">
            <dt>{{ t('abonelik.sonrakiFatura') }}</dt>
            <dd>{{ formatTarih(detay.abonelik?.sonrakiFaturaTarihi) }}</dd>
          </div>
          <div class="detay-alan">
            <dt>{{ t('abonelik.otomatikYenile') }}</dt>
            <dd>{{ detay.abonelik?.otomatikYenile ? t('abonelik.evet') : t('abonelik.hayir') }}</dd>
          </div>
          <div class="detay-alan">
            <dt>{{ t('abonelik.notlar') }}</dt>
            <dd>{{ detay.abonelik?.notlar || '-' }}</dd>
          </div>
        </dl>

        <h3 class="detay-bolum-baslik">
          {{ t('abonelik.faturalar') }}
        </h3>
        <div class="tablo-alan">
          <table
            class="veri-tablo"
            data-test="abonelik-detay-faturalar"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('abonelik.faturaNo') }}
                </th>
                <th scope="col">
                  {{ t('abonelik.donem') }}
                </th>
                <th scope="col">
                  {{ t('abonelik.tutar') }}
                </th>
                <th scope="col">
                  {{ t('abonelik.durum') }}
                </th>
                <th scope="col">
                  {{ t('abonelik.hataMesaji') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="fatura in detayFaturalar"
                :key="fatura.id"
              >
                <td>{{ fatura.faturaNumarasi || '-' }}</td>
                <td>
                  {{ formatTarih(fatura.donemBaslangic) }} - {{ formatTarih(fatura.donemBitis) }}
                </td>
                <td>{{ formatPara(fatura.tutar, detay.abonelik?.paraBirimi || 'TRY') }}</td>
                <td>
                  <Tag
                    :value="fatura.durum || '-'"
                    :severity="faturaDurumSeverity(fatura.durum)"
                  />
                </td>
                <td class="detay-hata-metni">
                  {{ fatura.hataMesaji || '-' }}
                </td>
              </tr>
              <tr v-if="!detayFaturalar.length">
                <td colspan="5">
                  {{ t('abonelik.faturaYok') }}
                </td>
              </tr>
            </tbody>
          </table>
        </div>

        <h3 class="detay-bolum-baslik">
          {{ t('abonelik.olaylar') }}
        </h3>
        <p
          v-if="!detayOlaylar.length"
          class="detay-bos"
        >
          {{ t('abonelik.olayYok') }}
        </p>
        <ul
          v-else
          class="olay-listesi"
          data-test="abonelik-detay-olaylar"
        >
          <li
            v-for="olay in detayOlaylar"
            :key="olay.id"
            class="olay-satir"
          >
            <span class="olay-tur">{{ olay.tur || '-' }}</span>
            <span class="olay-aciklama">{{ olay.aciklama || '-' }}</span>
            <time class="olay-tarih">{{ formatTarihSaat(olay.olusturmaTarihi) }}</time>
          </li>
        </ul>
      </template>
    </AppDialog>

    <!-- YENI ABONELIK -->
    <AppDialog
      v-model:visible="yeniGorunur"
      :header="t('abonelik.yeniAbonelikBaslik')"
      size="lg"
      data-test="abonelik-yeni-dialog"
    >
      <form
        class="form-grid"
        novalidate
        data-test="abonelik-yeni-form"
        @submit.prevent="abonelikOlustur"
      >
        <FormField
          :label="t('abonelik.cariAra')"
          :required="true"
          :error="yeniHata.cari"
        >
          <template #default="{ id, hataId, hatali }">
            <div class="cari-arama">
              <InputText
                :id="id"
                v-model="cariArama"
                class="w-full"
                :placeholder="t('abonelik.cariAraPlaceholder')"
                :invalid="hatali"
                :aria-describedby="hatali ? hataId : undefined"
                data-test="abonelik-cari-arama"
                @focus="cariOdaklandi"
              />
              <Button
                type="button"
                :label="t('abonelik.ara')"
                icon="pi pi-search"
                outlined
                :loading="cariAraniyor"
                data-test="abonelik-cari-ara"
                @click="carileriAra()"
              />
            </div>
          </template>
        </FormField>

        <FormField
          :label="t('abonelik.cariSec')"
          :required="true"
          :error="yeniHata.cari"
        >
          <template #default="{ id, etiketId, hataId, hatali }">
            <Select
              v-model="yeniForm.cariId"
              :input-id="id"
              :options="cariSonuclari"
              option-label="ad"
              option-value="id"
              :placeholder="cariSonuclari.length ? t('abonelik.cariSec') : t('abonelik.cariBulunamadi')"
              :loading="cariAraniyor"
              :invalid="hatali"
              :aria-labelledby="etiketId"
              :aria-describedby="hatali ? hataId : undefined"
              class="w-full"
              data-test="abonelik-cari-sec"
            />
            <p
              v-if="seciliCari"
              class="secim-bilgi"
            >
              {{ [seciliCari.email, seciliCari.telefon].filter(Boolean).join(' · ') }}
            </p>
          </template>
        </FormField>

        <FormField
          :label="t('abonelik.planSec')"
          :required="true"
          :error="yeniHata.plan"
        >
          <template #default="{ id, etiketId, hataId, hatali }">
            <Select
              v-model="yeniForm.planId"
              :input-id="id"
              :options="planlar"
              option-label="ad"
              option-value="id"
              :placeholder="t('abonelik.planSec')"
              :invalid="hatali"
              :aria-labelledby="etiketId"
              :aria-describedby="hatali ? hataId : undefined"
              class="w-full"
              data-test="abonelik-plan-sec"
              @change="planSecildi"
            />
            <p
              v-if="seciliPlan"
              class="secim-bilgi"
            >
              {{ t('abonelik.planBilgi', { periyot: periyotEtiketi(seciliPlan.periyot), kdv: seciliPlan.kdvOrani ?? 0 }) }}
              · {{ formatPara(seciliPlan.tutar, seciliPlan.paraBirimi || 'TRY') }}
            </p>
          </template>
        </FormField>

        <div class="form-iki-kolon">
          <FormField :label="t('abonelik.baslangicTarihi')">
            <template #default="{ id, etiketId }">
              <DatePicker
                v-model="yeniForm.baslangicTarihi"
                :input-id="id"
                date-format="dd.mm.yy"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="abonelik-baslangic"
              />
            </template>
          </FormField>
          <FormField :label="t('abonelik.bitisTarihi')">
            <template #default="{ id, etiketId }">
              <DatePicker
                v-model="yeniForm.bitisTarihi"
                :input-id="id"
                date-format="dd.mm.yy"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="abonelik-bitis"
              />
            </template>
          </FormField>
        </div>

        <FormField
          :label="t('abonelik.fiyat')"
          :required="true"
          :error="yeniHata.fiyat"
        >
          <template #default="{ id, etiketId, hataId, hatali }">
            <InputNumber
              v-model="yeniForm.fiyat"
              :input-id="id"
              :min="0"
              :max-fraction-digits="2"
              :invalid="hatali"
              :aria-labelledby="etiketId"
              :aria-describedby="hatali ? hataId : undefined"
              class="w-full"
              data-test="abonelik-fiyat"
            />
          </template>
        </FormField>

        <div class="onay-alani">
          <Checkbox
            v-model="yeniForm.otomatikYenile"
            binary
            input-id="abonelik-otomatik-yenile"
            data-test="abonelik-otomatik-yenile"
          />
          <label
            class="onay-etiket"
            for="abonelik-otomatik-yenile"
          >
            {{ t('abonelik.otomatikYenile') }}
            <span class="onay-aciklama">{{ t('abonelik.otomatikYenileAciklama') }}</span>
          </label>
        </div>

        <FormField :label="t('abonelik.notlar')">
          <template #default="{ id, etiketId }">
            <Textarea
              :id="id"
              v-model="yeniForm.notlar"
              rows="3"
              class="w-full"
              :placeholder="t('abonelik.notlarPlaceholder')"
              :aria-labelledby="etiketId"
              data-test="abonelik-notlar"
            />
          </template>
        </FormField>

        <p
          v-if="yeniGenelHata"
          class="alan-hata"
          role="alert"
          data-test="abonelik-yeni-hata"
        >
          {{ yeniGenelHata }}
        </p>
      </form>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="abonelik-yeni-vazgec"
          @click="yeniGorunur = false"
        />
        <Button
          :label="t('abonelik.olustur')"
          icon="pi pi-check"
          :loading="yeniGonderiliyor"
          data-test="abonelik-yeni-kaydet"
          @click="abonelikOlustur"
        />
      </template>
    </AppDialog>

    <!-- PLAN DIALOG -->
    <AppDialog
      v-model:visible="planGorunur"
      :header="planForm.id ? t('abonelik.planDuzenleBaslik') : t('abonelik.yeniPlanBaslik')"
      size="md"
      data-test="plan-dialog"
    >
      <form
        class="form-grid"
        novalidate
        data-test="plan-form"
        @submit.prevent="planKaydet"
      >
        <FormField
          :label="t('abonelik.planAd')"
          :required="true"
          :error="planFormHata.ad"
        >
          <template #default="{ id, hataId, hatali }">
            <InputText
              :id="id"
              v-model="planForm.ad"
              class="w-full"
              :invalid="hatali"
              :aria-describedby="hatali ? hataId : undefined"
              data-test="plan-ad"
            />
          </template>
        </FormField>

        <FormField :label="t('abonelik.planAciklama')">
          <template #default="{ id, etiketId }">
            <Textarea
              :id="id"
              v-model="planForm.aciklama"
              rows="2"
              class="w-full"
              :aria-labelledby="etiketId"
              data-test="plan-aciklama"
            />
          </template>
        </FormField>

        <div class="form-iki-kolon">
          <FormField
            :label="t('abonelik.planTutar')"
            :required="true"
            :error="planFormHata.tutar"
          >
            <template #default="{ id, etiketId, hataId, hatali }">
              <InputNumber
                v-model="planForm.tutar"
                :input-id="id"
                :min="0"
                :max-fraction-digits="2"
                :invalid="hatali"
                :aria-labelledby="etiketId"
                :aria-describedby="hatali ? hataId : undefined"
                class="w-full"
                data-test="plan-tutar"
              />
            </template>
          </FormField>
          <FormField :label="t('abonelik.paraBirimi')">
            <template #default="{ id, etiketId }">
              <Select
                v-model="planForm.paraBirimi"
                :input-id="id"
                :options="paraBirimiSecenekleri"
                option-label="label"
                option-value="value"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="plan-para"
              />
            </template>
          </FormField>
        </div>

        <div class="form-iki-kolon">
          <FormField :label="t('abonelik.periyot')">
            <template #default="{ id, etiketId }">
              <Select
                v-model="planForm.periyot"
                :input-id="id"
                :options="periyotSecenekleri"
                option-label="label"
                option-value="value"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="plan-periyot"
              />
            </template>
          </FormField>
          <FormField :label="t('abonelik.kdvOrani')">
            <template #default="{ id, etiketId }">
              <Select
                v-model="planForm.kdvOrani"
                :input-id="id"
                :options="kdvSecenekleri"
                option-label="label"
                option-value="value"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="plan-kdv"
              />
            </template>
          </FormField>
        </div>

        <div class="onay-alani">
          <Checkbox
            v-model="planForm.aktif"
            binary
            input-id="plan-aktif"
            data-test="plan-aktif"
          />
          <label
            class="onay-etiket"
            for="plan-aktif"
          >{{ t('abonelik.aktif') }}</label>
        </div>

        <p
          v-if="planFormHata.genel"
          class="alan-hata"
          role="alert"
          data-test="plan-hata"
        >
          {{ planFormHata.genel }}
        </p>
      </form>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="plan-vazgec"
          @click="planGorunur = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="planKaydediliyor"
          data-test="plan-kaydet"
          @click="planKaydet"
        />
      </template>
    </AppDialog>

    <!-- ONAY DIALOG -->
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
import Checkbox from 'primevue/checkbox'
import DatePicker from 'primevue/datepicker'
import { abonelikAPI } from '../api/index.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { useAuthStore } from '../stores/authStore.js'
import { formatPara, formatTarih, formatTarihSaat, getLocalDateString } from '../utils/format.js'

const { t } = useI18n()
const toastBildirim = useToastBildirim()
const authStore = useAuthStore()

const yazabilir = computed(() => {
  try {
    return Boolean(authStore.isAdmin || authStore.hasPermission?.('ABONELIK_WRITE'))
  } catch {
    return false
  }
})

const DURUMLAR = ['AKTIF', 'DURAKLATILDI', 'IPTAL', 'BITTI']
const PERIYOTLAR = ['HAFTALIK', 'AYLIK', 'CEYREKLIK', 'YILLIK']
const PARA_BIRIMLERI = ['TRY', 'USD', 'EUR']
const KDV_ORANLARI = [0, 10, 20]

const hataMetni = (hata, varsayilan) =>
  hata?.response?.data?.message || hata?.response?.data?.error || varsayilan

/* ------------------------- Etiket yardimcilari ------------------------- */
const durumEtiketi = (durum) =>
  ({
    AKTIF: t('abonelik.durumAKTIF'),
    DURAKLATILDI: t('abonelik.durumDURAKLATILDI'),
    IPTAL: t('abonelik.durumIPTAL'),
    BITTI: t('abonelik.durumBITTI')
  })[durum] || durum || '-'

const durumSeverity = (durum) =>
  ({
    AKTIF: 'success',
    DURAKLATILDI: 'warn',
    IPTAL: 'danger',
    BITTI: 'secondary'
  })[durum] || 'secondary'

const periyotEtiketi = (periyot) =>
  ({
    HAFTALIK: t('abonelik.periyotHAFTALIK'),
    AYLIK: t('abonelik.periyotAYLIK'),
    CEYREKLIK: t('abonelik.periyotCEYREKLIK'),
    YILLIK: t('abonelik.periyotYILLIK')
  })[periyot] || periyot || '-'

const faturaDurumSeverity = (durum) => {
  const kod = String(durum || '').toUpperCase()
  if (['BASARILI', 'OLUSTURULDU', 'TAMAMLANDI', 'GONDERILDI'].includes(kod)) return 'success'
  if (['HATA', 'BASARISIZ', 'IPTAL'].includes(kod)) return 'danger'
  if (['BEKLIYOR', 'TASLAK'].includes(kod)) return 'warn'
  return 'secondary'
}

/* ------------------------- Ozet / KPI ------------------------- */
const ozet = ref(null)
const ozetYukleniyor = ref(false)
const ozetHata = ref('')

const ozetYukle = async () => {
  ozetYukleniyor.value = true
  ozetHata.value = ''
  try {
    const res = await abonelikAPI.ozet()
    ozet.value = res?.data || {}
  } catch (e) {
    ozetHata.value = hataMetni(e, t('abonelik.ozetHata'))
  } finally {
    ozetYukleniyor.value = false
  }
}

/* ------------------------- Sekmeler ------------------------- */
const aktifSekme = ref('abonelikler')
const sekmeler = ['abonelikler', 'planlar']

const sekmeSec = (id) => {
  if (aktifSekme.value === id) return
  aktifSekme.value = id
  if (id === 'planlar' && !planlar.value.length && !planYukleniyor.value) planlariYukle()
}

const sekmeKaydir = (yon) => {
  const sira = sekmeler.indexOf(aktifSekme.value)
  const hedef = sekmeler[(sira + yon + sekmeler.length) % sekmeler.length]
  sekmeSec(hedef)
}

/* ------------------------- Planlar ------------------------- */
const planlar = ref([])
const planYukleniyor = ref(false)
const planHata = ref('')

const planlariYukle = async () => {
  planYukleniyor.value = true
  planHata.value = ''
  try {
    const res = await abonelikAPI.planlar()
    planlar.value = Array.isArray(res?.data) ? res.data : []
  } catch (e) {
    planHata.value = hataMetni(e, t('abonelik.planlarHata'))
    planlar.value = []
  } finally {
    planYukleniyor.value = false
  }
}

/* ------------------------- Abonelik listesi ------------------------- */
const filtre = reactive({ q: '', durum: '', planId: '' })
const sayfa = ref(0)
const toplamSayfa = ref(0)
const abonelikler = ref([])
const listeYukleniyor = ref(false)
const listeHata = ref('')
let aramaZamanlayici = null

const durumFiltreSecenekleri = computed(() => [
  { value: '', label: t('abonelik.tumDurumlar') },
  ...DURUMLAR.map((d) => ({ value: d, label: durumEtiketi(d) }))
])

const planFiltreSecenekleri = computed(() => [
  { id: '', ad: t('abonelik.tumPlanlar') },
  ...planlar.value
])

const filtreDegisti = () => {
  sayfa.value = 0
  abonelikleriYukle()
}

const filtreTemizle = () => {
  filtre.q = ''
  filtre.durum = ''
  filtre.planId = ''
  sayfa.value = 0
  abonelikleriYukle()
}

const sayfaDegistir = (yeni) => {
  if (yeni < 0 || (toplamSayfa.value && yeni >= toplamSayfa.value)) return
  sayfa.value = yeni
  abonelikleriYukle()
}

const abonelikleriYukle = async () => {
  listeYukleniyor.value = true
  listeHata.value = ''
  try {
    const params = { sayfa: sayfa.value, boyut: 20 }
    if (filtre.q?.trim()) params.q = filtre.q.trim()
    if (filtre.durum) params.durum = filtre.durum
    if (filtre.planId !== '' && filtre.planId != null) params.planId = filtre.planId
    const res = await abonelikAPI.liste(params)
    const veri = res?.data || {}
    abonelikler.value = Array.isArray(veri.content) ? veri.content : []
    toplamSayfa.value = Number(veri.totalPages) || 0
  } catch (e) {
    listeHata.value = hataMetni(e, t('abonelik.listeHata'))
    abonelikler.value = []
    toplamSayfa.value = 0
  } finally {
    listeYukleniyor.value = false
  }
}

watch(
  () => filtre.q,
  () => {
    if (aramaZamanlayici) clearTimeout(aramaZamanlayici)
    aramaZamanlayici = setTimeout(() => {
      sayfa.value = 0
      abonelikleriYukle()
    }, 350)
  }
)

const listeleriTazele = async () => {
  await Promise.allSettled([abonelikleriYukle(), ozetYukle(), planlariYukle()])
}

/* ------------------------- Detay ------------------------- */
const detayGorunur = ref(false)
const detayYukleniyor = ref(false)
const detayHata = ref('')
const detay = ref(null)
const seciliAbonelikId = ref(null)

const detayFaturalar = computed(() =>
  Array.isArray(detay.value?.faturalar) ? detay.value.faturalar : []
)
const detayOlaylar = computed(() =>
  Array.isArray(detay.value?.olaylar) ? detay.value.olaylar : []
)

const abonelikAc = async (id) => {
  seciliAbonelikId.value = id
  detayGorunur.value = true
  detayYukleniyor.value = true
  detayHata.value = ''
  detay.value = null
  try {
    const res = await abonelikAPI.detay(id)
    detay.value = res?.data || null
  } catch (e) {
    detayHata.value = hataMetni(e, t('abonelik.detayHata'))
  } finally {
    detayYukleniyor.value = false
  }
}

const detayYenile = () => {
  if (seciliAbonelikId.value != null) abonelikAc(seciliAbonelikId.value)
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
  onay.baslik = baslik || t('abonelik.onayBaslik')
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
    const mesaj = e?.response ? hataMetni(e, t('abonelik.islemHatasi')) : e?.message || t('abonelik.islemHatasi')
    toastBildirim.hata(mesaj)
    onay.gorunur = false
  } finally {
    onayYukleniyor.value = false
  }
}

const durumIslemiAc = (abonelik, tur) => {
  const sozluk = {
    duraklat: {
      baslik: t('abonelik.duraklat'),
      mesaj: t('abonelik.duraklatOnay'),
      onayLabel: t('abonelik.duraklat'),
      tehlikeli: false,
      calistir: () => abonelikAPI.duraklat(abonelik.id),
      basari: t('abonelik.duraklatildi')
    },
    devam: {
      baslik: t('abonelik.devamEt'),
      mesaj: t('abonelik.devamOnay'),
      onayLabel: t('abonelik.devamEt'),
      tehlikeli: false,
      calistir: () => abonelikAPI.devam(abonelik.id),
      basari: t('abonelik.devamEttirildi')
    },
    iptal: {
      baslik: t('abonelik.iptalEt'),
      mesaj: t('abonelik.iptalOnay'),
      onayLabel: t('abonelik.iptalEt'),
      tehlikeli: true,
      calistir: () => abonelikAPI.iptal(abonelik.id),
      basari: t('abonelik.iptalEdildi')
    }
  }
  const tanim = sozluk[tur]
  if (!tanim) return
  onayAc({
    baslik: tanim.baslik,
    mesaj: tanim.mesaj,
    onayLabel: tanim.onayLabel,
    tehlikeli: tanim.tehlikeli,
    islem: async () => {
      await tanim.calistir()
      toastBildirim.basarili(tanim.basari)
      await listeleriTazele()
      if (detayGorunur.value && seciliAbonelikId.value === abonelik.id) detayYenile()
    }
  })
}

const duraklatOnayAc = (abonelik) => durumIslemiAc(abonelik, 'duraklat')
const devamOnayAc = (abonelik) => durumIslemiAc(abonelik, 'devam')
const iptalOnayAc = (abonelik) => durumIslemiAc(abonelik, 'iptal')

const faturaUretOnayAc = (abonelik) => {
  onayAc({
    baslik: t('abonelik.faturaUret'),
    mesaj: t('abonelik.faturaUretOnay'),
    onayLabel: t('abonelik.faturaUret'),
    islem: async () => {
      try {
        const res = await abonelikAPI.faturaUret(abonelik.id)
        const no = res?.data?.faturaNumarasi || ''
        toastBildirim.basarili(t('abonelik.faturaUretildi', { no }))
        await listeleriTazele()
        if (detayGorunur.value && seciliAbonelikId.value === abonelik.id) detayYenile()
      } catch (e) {
        throw new Error(hataMetni(e, t('abonelik.faturaUretilemedi')))
      }
    }
  })
}

/* ------------------------- Yeni abonelik ------------------------- */
const yeniGorunur = ref(false)
const yeniGonderiliyor = ref(false)
const yeniGenelHata = ref('')
const yeniHata = reactive({ cari: '', plan: '', fiyat: '' })
const bosAbonelikForm = () => ({
  cariId: null,
  planId: null,
  baslangicTarihi: new Date(),
  bitisTarihi: null,
  otomatikYenile: true,
  fiyat: 0,
  notlar: ''
})
const yeniForm = reactive(bosAbonelikForm())

const cariArama = ref('')
const cariSonuclari = ref([])
const cariAraniyor = ref(false)
let cariZamanlayici = null

const seciliCari = computed(() =>
  cariSonuclari.value.find((c) => c.id === yeniForm.cariId) || null
)
const seciliPlan = computed(() =>
  planlar.value.find((p) => p.id === yeniForm.planId) || null
)

const carileriAra = async (q = cariArama.value) => {
  if (cariAraniyor.value) return
  cariAraniyor.value = true
  yeniHata.cari = ''
  try {
    const metin = String(q || '').trim()
    const params = metin ? { q: metin } : {}
    const res = await abonelikAPI.cariler(params)
    const liste = Array.isArray(res?.data) ? res.data : []
    cariSonuclari.value = liste.slice(0, 50)
    if (yeniForm.cariId != null && !cariSonuclari.value.some((c) => c.id === yeniForm.cariId)) {
      yeniForm.cariId = null
    }
  } catch (e) {
    yeniHata.cari = hataMetni(e, t('abonelik.cariAramaHata'))
    cariSonuclari.value = []
  } finally {
    cariAraniyor.value = false
  }
}

const cariOdaklandi = () => {
  if (cariArama.value.trim().length < 2 && !cariSonuclari.value.length && !cariAraniyor.value) {
    carileriAra('')
  }
}

watch(cariArama, (deger) => {
  if (cariZamanlayici) clearTimeout(cariZamanlayici)
  const metin = String(deger || '').trim()
  if (metin.length < 2) return
  cariZamanlayici = setTimeout(() => carileriAra(metin), 350)
})

const planSecildi = () => {
  if (seciliPlan.value) {
    yeniForm.fiyat = Number(seciliPlan.value.tutar) || 0
  }
}

const yeniAbonelikAc = () => {
  Object.assign(yeniForm, bosAbonelikForm())
  cariArama.value = ''
  cariSonuclari.value = []
  yeniHata.cari = ''
  yeniHata.plan = ''
  yeniHata.fiyat = ''
  yeniGenelHata.value = ''
  yeniGorunur.value = true
  if (!planlar.value.length && !planYukleniyor.value) planlariYukle()
}

const abonelikOlustur = async () => {
  if (yeniGonderiliyor.value) return
  yeniHata.cari = yeniForm.cariId != null ? '' : t('abonelik.cariZorunlu')
  yeniHata.plan = yeniForm.planId != null ? '' : t('abonelik.planZorunlu')
  const fiyat = Number(yeniForm.fiyat)
  yeniHata.fiyat = Number.isFinite(fiyat) && fiyat >= 0 && yeniForm.fiyat !== '' && yeniForm.fiyat !== null
    ? ''
    : t('abonelik.fiyatZorunlu')
  yeniGenelHata.value = ''
  if (yeniHata.cari || yeniHata.plan || yeniHata.fiyat) return

  const govde = {
    cariId: yeniForm.cariId,
    planId: yeniForm.planId,
    baslangicTarihi: getLocalDateString(yeniForm.baslangicTarihi) || null,
    bitisTarihi: yeniForm.bitisTarihi ? getLocalDateString(yeniForm.bitisTarihi) : null,
    otomatikYenile: yeniForm.otomatikYenile === true,
    fiyat,
    notlar: yeniForm.notlar.trim() || null
  }

  yeniGonderiliyor.value = true
  try {
    await abonelikAPI.olustur(govde)
    yeniGorunur.value = false
    toastBildirim.basarili(t('abonelik.olusturuldu'))
    await listeleriTazele()
  } catch (e) {
    yeniGenelHata.value = hataMetni(e, t('abonelik.islemHatasi'))
  } finally {
    yeniGonderiliyor.value = false
  }
}

/* ------------------------- Plan form ------------------------- */
const planGorunur = ref(false)
const planKaydediliyor = ref(false)
const planFormHata = reactive({ ad: '', tutar: '', genel: '' })
const bosPlanForm = () => ({
  id: null,
  ad: '',
  aciklama: '',
  tutar: 0,
  paraBirimi: 'TRY',
  periyot: 'AYLIK',
  kdvOrani: 20,
  aktif: true
})
const planForm = reactive(bosPlanForm())

const paraBirimiSecenekleri = computed(() =>
  PARA_BIRIMLERI.map((p) => ({ value: p, label: p }))
)
const periyotSecenekleri = computed(() =>
  PERIYOTLAR.map((p) => ({ value: p, label: periyotEtiketi(p) }))
)
const kdvSecenekleri = computed(() =>
  KDV_ORANLARI.map((k) => ({ value: k, label: `%${k}` }))
)

const planFormHatalariTemizle = () => {
  planFormHata.ad = ''
  planFormHata.tutar = ''
  planFormHata.genel = ''
}

const yeniPlanAc = () => {
  Object.assign(planForm, bosPlanForm())
  planFormHatalariTemizle()
  planGorunur.value = true
}

const planDuzenleAc = (plan) => {
  Object.assign(planForm, bosPlanForm(), {
    id: plan.id,
    ad: plan.ad || '',
    aciklama: plan.aciklama || '',
    tutar: Number(plan.tutar) || 0,
    paraBirimi: plan.paraBirimi || 'TRY',
    periyot: plan.periyot || 'AYLIK',
    kdvOrani: Number(plan.kdvOrani ?? 20),
    aktif: plan.aktif !== false
  })
  planFormHatalariTemizle()
  planGorunur.value = true
}

const planKaydet = async () => {
  if (planKaydediliyor.value) return
  planFormHata.ad = planForm.ad.trim() ? '' : t('abonelik.planAdZorunlu')
  const tutar = Number(planForm.tutar)
  planFormHata.tutar = Number.isFinite(tutar) && tutar >= 0 && planForm.tutar !== '' && planForm.tutar !== null
    ? ''
    : t('abonelik.planTutarZorunlu')
  planFormHata.genel = ''
  if (planFormHata.ad || planFormHata.tutar) return

  const govde = {
    ad: planForm.ad.trim(),
    aciklama: planForm.aciklama.trim() || null,
    tutar,
    paraBirimi: planForm.paraBirimi || 'TRY',
    periyot: planForm.periyot || 'AYLIK',
    kdvOrani: Number(planForm.kdvOrani ?? 0),
    aktif: planForm.aktif === true
  }

  planKaydediliyor.value = true
  try {
    if (planForm.id) {
      await abonelikAPI.planGuncelle(planForm.id, govde)
    } else {
      await abonelikAPI.planOlustur(govde)
    }
    planGorunur.value = false
    toastBildirim.basarili(t('abonelik.planKaydedildi'))
    await Promise.allSettled([planlariYukle(), ozetYukle()])
  } catch (e) {
    planFormHata.genel = hataMetni(e, t('abonelik.islemHatasi'))
  } finally {
    planKaydediliyor.value = false
  }
}

const planSilOnayAc = (plan) => {
  onayAc({
    baslik: t('abonelik.sil'),
    mesaj: t('abonelik.planSilOnay'),
    onayLabel: t('abonelik.sil'),
    tehlikeli: true,
    islem: async () => {
      try {
        await abonelikAPI.planSil(plan.id)
        toastBildirim.basarili(t('abonelik.planSilindi'))
        await Promise.allSettled([planlariYukle(), ozetYukle()])
      } catch (e) {
        throw new Error(hataMetni(e, t('abonelik.planSilHata')))
      }
    }
  })
}

onMounted(() => {
  ozetYukle()
  planlariYukle()
  abonelikleriYukle()
})

onUnmounted(() => {
  if (aramaZamanlayici) clearTimeout(aramaZamanlayici)
  if (cariZamanlayici) clearTimeout(cariZamanlayici)
})
</script>

<style scoped>
.abonelik-sayfa {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
  min-width: 0;
}
.abonelik-kpi-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: var(--space-3);
}
.abonelik-hata {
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
.abonelik-hata span {
  flex: 1 1 200px;
  min-width: 0;
  overflow-wrap: anywhere;
}
.abonelik-sekmeler {
  display: flex;
  gap: var(--space-1);
  border-bottom: 1px solid var(--border);
  overflow-x: auto;
}
.abonelik-sekme {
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
  transition:
    color var(--dur-fast) ease,
    border-color var(--dur-fast) ease;
}
.abonelik-sekme:hover {
  color: var(--text-primary);
}
.abonelik-sekme--aktif {
  color: var(--accent-text);
  border-bottom-color: var(--accent);
  font-weight: var(--weight-semibold);
}
.abonelik-sekme:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.abonelik-panel {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  min-width: 0;
}
.abonelik-iskelet {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.abonelik-filtreler {
  display: grid;
  grid-template-columns: minmax(220px, 2fr) repeat(2, minmax(150px, 1fr)) auto;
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
.abonelik-listesi {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.abonelik-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
  min-width: 0;
}
.abonelik-kart-ust {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.abonelik-kart-baslik {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
}
.abonelik-no {
  font-size: var(--font-xs);
  font-weight: var(--weight-bold);
  color: var(--accent-text);
  font-variant-numeric: tabular-nums;
}
.abonelik-cari {
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.abonelik-kart-meta {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-wrap: wrap;
  font-size: var(--font-xs);
  color: var(--text-secondary);
}
.abonelik-meta {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  min-width: 0;
}
.abonelik-meta i {
  color: var(--text-muted);
}
.abonelik-meta--fiyat {
  font-size: var(--font-sm);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
}
.abonelik-periyot {
  font-weight: var(--weight-medium);
  color: var(--text-secondary);
}
.abonelik-kart-aksiyonlar {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
  padding-top: var(--space-2);
  border-top: 1px solid var(--border);
}
.abonelik-sayfalama {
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
.plan-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: var(--space-3);
}
.plan-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  padding: var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
  min-width: 0;
}
.plan-kart-ust {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-2);
}
.plan-ad {
  margin: 0;
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.plan-aciklama {
  margin: 0;
  font-size: var(--font-sm);
  color: var(--text-secondary);
  line-height: 1.5;
  overflow-wrap: anywhere;
}
.plan-fiyat {
  margin: var(--space-1) 0 0;
  font-size: var(--font-xl);
  font-weight: var(--weight-bold);
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
}
.plan-periyot {
  font-size: var(--font-sm);
  font-weight: var(--weight-medium);
  color: var(--text-secondary);
}
.plan-meta {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-2);
  margin: 0;
}
.plan-meta dt {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.plan-meta dd {
  margin: 0;
  font-size: var(--font-sm);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
}
.plan-aksiyonlar {
  display: flex;
  gap: var(--space-2);
  flex-wrap: wrap;
  margin-top: var(--space-2);
  padding-top: var(--space-2);
  border-top: 1px solid var(--border);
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
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.detay-no {
  margin: 0;
  font-size: var(--font-xs);
  font-weight: var(--weight-bold);
  color: var(--accent-text);
}
.detay-cari {
  margin: var(--space-1) 0 0;
  font-size: var(--font-lg);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
}
.detay-bolum-baslik {
  margin: var(--space-3) 0 0;
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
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
.tablo-alan {
  overflow-x: auto;
}
.veri-tablo {
  width: 100%;
  border-collapse: collapse;
  font-size: var(--font-sm);
}
.veri-tablo th,
.veri-tablo td {
  padding: var(--space-2);
  border-bottom: 1px solid var(--border);
  text-align: left;
  vertical-align: middle;
}
.veri-tablo thead th {
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  color: var(--text-muted);
  white-space: nowrap;
}
.detay-hata-metni {
  color: var(--danger-text);
  overflow-wrap: anywhere;
}
.detay-bos {
  margin: 0;
  padding: var(--space-3);
  font-size: var(--font-sm);
  color: var(--text-muted);
}
.olay-listesi {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.olay-satir {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-wrap: wrap;
  padding: var(--space-2) var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
  font-size: var(--font-xs);
}
.olay-tur {
  font-weight: var(--weight-bold);
  color: var(--accent-text);
}
.olay-aciklama {
  flex: 1 1 200px;
  min-width: 0;
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.olay-tarih {
  color: var(--text-muted);
  font-variant-numeric: tabular-nums;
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
.cari-arama {
  display: flex;
  align-items: center;
  gap: var(--space-2);
}
.cari-arama :deep(input) {
  flex: 1;
  min-width: 0;
}
.secim-bilgi {
  margin: var(--space-1) 0 0;
  font-size: var(--font-xs);
  color: var(--text-secondary);
  overflow-wrap: anywhere;
}
.onay-alani {
  display: flex;
  align-items: flex-start;
  gap: var(--space-2);
  margin-bottom: var(--space-4);
}
.onay-etiket {
  font-size: var(--font-sm);
  font-weight: var(--weight-medium);
  color: var(--text-primary);
  line-height: 1.4;
  cursor: pointer;
}
.onay-aciklama {
  display: block;
  margin-top: var(--space-1);
  font-size: var(--font-xs);
  font-weight: 400;
  color: var(--text-muted);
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
@media (max-width: 1024px) {
  .abonelik-kpi-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
@media (max-width: 768px) {
  .abonelik-filtreler {
    grid-template-columns: 1fr;
  }
  .abonelik-filtreler .filtre-alan--temizle {
    justify-self: start;
  }
}
@media (max-width: 560px) {
  .abonelik-kpi-grid,
  .detay-grid,
  .form-iki-kolon {
    grid-template-columns: 1fr;
  }
  .abonelik-kart-aksiyonlar :deep(.p-button) {
    min-height: var(--dokunma-hedef);
  }
}
@media (prefers-reduced-motion: reduce) {
  .abonelik-sekme {
    transition: none;
  }
}
</style>
