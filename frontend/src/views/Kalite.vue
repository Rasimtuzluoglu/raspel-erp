<template>
  <div class="kl-sayfa">
    <PageHeader
      :title="t('kalite.title')"
      :description="t('kalite.subtitle')"
      icon="pi pi-verified"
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
      class="kl-sekmeler"
      role="tablist"
      :aria-label="t('kalite.title')"
    >
      <button
        v-for="sekme in sekmeler"
        :id="`kalite-tab-${sekme.id}`"
        :key="sekme.id"
        type="button"
        role="tab"
        class="kl-sekme"
        :class="{ 'kl-sekme--aktif': aktifSekme === sekme.id }"
        :aria-selected="aktifSekme === sekme.id ? 'true' : 'false'"
        :aria-controls="`kalite-panel-${sekme.id}`"
        :tabindex="aktifSekme === sekme.id ? 0 : -1"
        :data-test="`kalite-tab-${sekme.id}`"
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
      class="kl-hata"
      role="alert"
      data-test="kalite-ozet-hata"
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
      class="kl-kpi-grid"
      aria-hidden="true"
      data-test="kalite-kpi-iskelet"
    >
      <div
        v-for="i in 5"
        :key="i"
      >
        <SkeletonLoader height="86px" />
      </div>
    </div>
    <div
      v-else
      class="kl-kpi-grid"
      data-test="kalite-kpi"
    >
      <KpiKart
        :baslik="t('kalite.kpiPlan')"
        :deger="ozet?.planSayisi ?? 0"
        icon="pi pi-list-check"
        ton="vurgu"
        :para-birimi="false"
        data-test="kpi-plan"
      >
        <template #alt>
          {{ t('kalite.kpiAktifPlan', { sayi: ozet?.aktifPlan ?? 0 }) }}
        </template>
      </KpiKart>
      <KpiKart
        :baslik="t('kalite.kpiKayit')"
        :deger="ozet?.kayitSayisi ?? 0"
        icon="pi pi-clipboard"
        ton="bilgi"
        :para-birimi="false"
        data-test="kpi-kayit"
      />
      <KpiKart
        :baslik="t('kalite.kpiUygunsuz')"
        :deger="ozet?.uygunsuzKayit ?? 0"
        icon="pi pi-exclamation-circle"
        ton="tehlike"
        :para-birimi="false"
        data-test="kpi-uygunsuz"
      />
      <KpiKart
        :baslik="t('kalite.kpiUygunOran')"
        :deger="ozet?.uygunOran ?? 0"
        icon="pi pi-percentage"
        ton="basari"
        :para-birimi="false"
        data-test="kpi-uygun-oran"
      >
        <template #deger>
          {{ ozet?.uygunOran == null ? '—' : formatYuzde(ozet.uygunOran) }}
        </template>
      </KpiKart>
      <KpiKart
        :baslik="t('kalite.kpiAcilNcr')"
        :deger="ozet?.ncrAcik ?? 0"
        icon="pi pi-flag"
        ton="uyari"
        :para-birimi="false"
        data-test="kpi-acik-ncr"
      />
    </div>

    <!-- ================= PLANLAR ================= -->
    <section
      v-if="aktifSekme === 'planlar'"
      id="kalite-panel-planlar"
      class="kl-panel"
      role="tabpanel"
      aria-labelledby="kalite-tab-planlar"
    >
      <div class="kl-filtreler kl-filtreler--tek">
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="kalite-plan-arama"
          >{{ t('kalite.filtreAra') }}</label>
          <span class="filtre-girdi">
            <i
              class="pi pi-search"
              aria-hidden="true"
            />
            <InputText
              id="kalite-plan-arama"
              v-model="planFiltre.q"
              class="w-full"
              :placeholder="t('kalite.planAraPlaceholder')"
              data-test="plan-filtre-arama"
            />
          </span>
        </div>
        <div class="filtre-alan filtre-alan--temizle">
          <Button
            :label="t('kalite.filtreTemizle')"
            icon="pi pi-filter-slash"
            text
            size="small"
            data-test="plan-filtre-temizle"
            @click="planFiltreTemizle"
          />
        </div>
      </div>

      <div
        v-if="planHata"
        class="kl-hata"
        role="alert"
        data-test="plan-list-hata"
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
          @click="planlarYukle"
        />
      </div>
      <div
        v-else-if="planYukleniyor && !planlar.length"
        class="kl-iskelet"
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
        v-else-if="!planlar.length"
        yuzey
        icon="pi pi-verified"
        :message="t('kalite.planListeBos')"
        :sub-message="t('kalite.planListeBosAlt')"
        data-test="plan-liste-bos"
      />
      <template v-else>
        <ul
          class="kl-liste"
          data-test="plan-listesi"
        >
          <li
            v-for="plan in planlar"
            :key="plan.id"
            class="kl-kart"
            :data-test="`plan-satir-${plan.id}`"
          >
            <div class="kl-kart-ust">
              <div class="kl-kart-baslik">
                <span class="kl-no">{{ plan.planNo || '-' }}</span>
                <strong class="kl-ad">{{ plan.ad || '-' }}</strong>
              </div>
              <div class="kl-etiketler">
                <Tag
                  :value="planDurumEtiketi(plan.durum)"
                  :severity="planDurumSeverity(plan.durum)"
                />
              </div>
            </div>
            <p
              v-if="plan.aciklama"
              class="kl-aciklama"
            >
              {{ plan.aciklama }}
            </p>
            <div class="kl-kart-meta">
              <span class="kl-meta">
                <i
                  class="pi pi-list"
                  aria-hidden="true"
                />
                {{ t('kalite.planNoktaSayisi', { sayi: plan.noktaSayisi ?? 0 }) }}
              </span>
              <span class="kl-meta">
                <i
                  class="pi pi-clipboard"
                  aria-hidden="true"
                />
                {{ t('kalite.planKayitSayisi', { sayi: plan.kayitSayisi ?? 0 }) }}
              </span>
              <span
                v-if="plan.olusturmaTarihi"
                class="kl-meta"
              >
                <i
                  class="pi pi-calendar"
                  aria-hidden="true"
                />
                {{ formatTarih(plan.olusturmaTarihi) }}
              </span>
            </div>
            <div class="kl-kart-aksiyonlar">
              <Button
                :label="t('kalite.detay')"
                icon="pi pi-eye"
                size="small"
                outlined
                :data-test="`plan-detay-${plan.id}`"
                @click="planDetayAc(plan.id)"
              />
              <Button
                v-if="yazabilir"
                :label="t('common.edit')"
                icon="pi pi-pencil"
                size="small"
                outlined
                :data-test="`plan-duzenle-${plan.id}`"
                @click="planDuzenleAc(plan)"
              />
              <Button
                v-if="yazabilir"
                :label="t('common.delete')"
                icon="pi pi-trash"
                size="small"
                text
                severity="danger"
                :data-test="`plan-sil-${plan.id}`"
                @click="planSilOnayAc(plan)"
              />
            </div>
          </li>
        </ul>
        <div
          v-if="planToplamSayfa > 1"
          class="kl-sayfalama"
          data-test="plan-sayfalama"
        >
          <Button
            icon="pi pi-chevron-left"
            :aria-label="t('kalite.sayfaOnceki')"
            outlined
            size="small"
            :disabled="planSayfa <= 0"
            data-test="plan-sayfa-onceki"
            @click="planSayfaDegistir(planSayfa - 1)"
          />
          <span class="sayfa-bilgi">
            {{ t('kalite.sayfaBilgi', { sayfa: planSayfa + 1, toplam: planToplamSayfa }) }}
          </span>
          <Button
            icon="pi pi-chevron-right"
            :aria-label="t('kalite.sayfaSonraki')"
            outlined
            size="small"
            :disabled="planSayfa + 1 >= planToplamSayfa"
            data-test="plan-sayfa-sonraki"
            @click="planSayfaDegistir(planSayfa + 1)"
          />
        </div>
      </template>
    </section>

    <!-- ================= KAYITLAR ================= -->
    <section
      v-else-if="aktifSekme === 'kayitlar'"
      id="kalite-panel-kayitlar"
      class="kl-panel"
      role="tabpanel"
      aria-labelledby="kalite-tab-kayitlar"
    >
      <div class="kl-filtreler kl-filtreler--iki">
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="kalite-kayit-plan"
          >{{ t('kalite.kayitPlan') }}</label>
          <Select
            v-model="kayitFiltre.planId"
            input-id="kalite-kayit-plan"
            :aria-label="t('kalite.kayitPlan')"
            :options="planSecenekListesi"
            option-label="label"
            option-value="value"
            class="w-full"
            data-test="kayit-filtre-plan"
            @change="kayitFiltreDegisti"
          />
        </div>
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="kalite-kayit-sonuc"
          >{{ t('kalite.kayitSonuc') }}</label>
          <Select
            v-model="kayitFiltre.sonuc"
            input-id="kalite-kayit-sonuc"
            :aria-label="t('kalite.kayitSonuc')"
            :options="sonucFiltreSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            data-test="kayit-filtre-sonuc"
            @change="kayitFiltreDegisti"
          />
        </div>
        <div class="filtre-alan filtre-alan--temizle">
          <Button
            :label="t('kalite.filtreTemizle')"
            icon="pi pi-filter-slash"
            text
            size="small"
            data-test="kayit-filtre-temizle"
            @click="kayitFiltreTemizle"
          />
        </div>
      </div>

      <div
        v-if="kayitHata"
        class="kl-hata"
        role="alert"
        data-test="kayit-list-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ kayitHata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="kayitlarYukle"
        />
      </div>
      <div
        v-else-if="kayitYukleniyor && !kayitlar.length"
        class="kl-iskelet"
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
        v-else-if="!kayitlar.length"
        yuzey
        icon="pi pi-clipboard"
        :message="t('kalite.kayitListeBos')"
        :sub-message="t('kalite.kayitListeBosAlt')"
        data-test="kayit-liste-bos"
      />
      <template v-else>
        <div class="kl-tablo-alan">
          <table
            class="kl-tablo"
            data-test="kayit-tablosu"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('kalite.kayitPlan') }}
                </th>
                <th scope="col">
                  {{ t('kalite.kayitNokta') }}
                </th>
                <th scope="col">
                  {{ t('kalite.kayitLot') }}
                </th>
                <th
                  scope="col"
                  class="kl-sayi"
                >
                  {{ t('kalite.kayitOrnek') }}
                </th>
                <th
                  scope="col"
                  class="kl-sayi"
                >
                  {{ t('kalite.kayitOlcum') }}
                </th>
                <th scope="col">
                  {{ t('kalite.kayitSonuc') }}
                </th>
                <th scope="col">
                  {{ t('kalite.kayitKaydeden') }}
                </th>
                <th scope="col">
                  {{ t('kalite.kayitTarih') }}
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
                v-for="kayit in kayitlar"
                :key="kayit.id"
                :data-test="`kayit-satir-${kayit.id}`"
              >
                <td>
                  <span class="kl-hucre-ana">{{ kayit.planAd || '-' }}</span>
                </td>
                <td>{{ kayit.noktaAd || '-' }}</td>
                <td>{{ kayit.lotNo || '-' }}</td>
                <td class="kl-sayi">
                  {{ kayit.ornekAdet ?? '-' }}
                </td>
                <td class="kl-sayi">
                  {{ kayit.olcumDeger ?? '-' }}
                </td>
                <td>
                  <Tag
                    :value="sonucEtiketi(kayit.sonuc)"
                    :severity="sonucSeverity(kayit.sonuc)"
                  />
                </td>
                <td>{{ kayit.kaydedenAd || '-' }}</td>
                <td>{{ formatTarihSaat(kayit.olusturmaTarihi) }}</td>
                <td v-if="yazabilir">
                  <Button
                    icon="pi pi-trash"
                    :aria-label="t('common.delete')"
                    size="small"
                    text
                    severity="danger"
                    :data-test="`kayit-sil-${kayit.id}`"
                    @click="kayitSilOnayAc(kayit)"
                  />
                </td>
              </tr>
            </tbody>
          </table>
        </div>
        <div
          v-if="kayitToplamSayfa > 1"
          class="kl-sayfalama"
          data-test="kayit-sayfalama"
        >
          <Button
            icon="pi pi-chevron-left"
            :aria-label="t('kalite.sayfaOnceki')"
            outlined
            size="small"
            :disabled="kayitSayfa <= 0"
            data-test="kayit-sayfa-onceki"
            @click="kayitSayfaDegistir(kayitSayfa - 1)"
          />
          <span class="sayfa-bilgi">
            {{ t('kalite.sayfaBilgi', { sayfa: kayitSayfa + 1, toplam: kayitToplamSayfa }) }}
          </span>
          <Button
            icon="pi pi-chevron-right"
            :aria-label="t('kalite.sayfaSonraki')"
            outlined
            size="small"
            :disabled="kayitSayfa + 1 >= kayitToplamSayfa"
            data-test="kayit-sayfa-sonraki"
            @click="kayitSayfaDegistir(kayitSayfa + 1)"
          />
        </div>
      </template>
    </section>

    <!-- ================= NCR ================= -->
    <section
      v-else-if="aktifSekme === 'ncr'"
      id="kalite-panel-ncr"
      class="kl-panel"
      role="tabpanel"
      aria-labelledby="kalite-tab-ncr"
    >
      <div class="kl-filtreler kl-filtreler--iki">
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="ncr-filtre-arama"
          >{{ t('kalite.filtreAra') }}</label>
          <span class="filtre-girdi">
            <i
              class="pi pi-search"
              aria-hidden="true"
            />
            <InputText
              id="ncr-filtre-arama"
              v-model="ncrFiltre.q"
              class="w-full"
              :placeholder="t('kalite.ncrAraPlaceholder')"
              data-test="ncr-filtre-arama"
            />
          </span>
        </div>
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="ncr-filtre-durum"
          >{{ t('kalite.ncrDurum') }}</label>
          <Select
            v-model="ncrFiltre.durum"
            input-id="ncr-filtre-durum"
            :aria-label="t('kalite.ncrDurum')"
            :options="ncrDurumFiltreSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            data-test="ncr-filtre-durum"
            @change="ncrFiltreDegisti"
          />
        </div>
        <div class="filtre-alan filtre-alan--temizle">
          <Button
            :label="t('kalite.filtreTemizle')"
            icon="pi pi-filter-slash"
            text
            size="small"
            data-test="ncr-filtre-temizle"
            @click="ncrFiltreTemizle"
          />
        </div>
      </div>

      <div
        v-if="ncrHata"
        class="kl-hata"
        role="alert"
        data-test="ncr-list-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ ncrHata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="ncrlarYukle"
        />
      </div>
      <div
        v-else-if="ncrYukleniyor && !ncrlar.length"
        class="kl-iskelet"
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
        v-else-if="!ncrlar.length"
        yuzey
        icon="pi pi-flag"
        :message="t('kalite.ncrListeBos')"
        :sub-message="t('kalite.ncrListeBosAlt')"
        data-test="ncr-liste-bos"
      />
      <template v-else>
        <ul
          class="kl-liste"
          data-test="ncr-listesi"
        >
          <li
            v-for="ncr in ncrlar"
            :key="ncr.id"
            class="kl-kart"
            :data-test="`ncr-satir-${ncr.id}`"
          >
            <div class="kl-kart-ust">
              <div class="kl-kart-baslik">
                <span class="kl-no">{{ ncr.ncrNo || '-' }}</span>
                <strong class="kl-ad">{{ ncr.baslik || '-' }}</strong>
              </div>
              <div class="kl-etiketler">
                <Tag
                  :value="ncrDurumEtiketi(ncr.durum)"
                  :severity="ncrDurumSeverity(ncr.durum)"
                />
                <Tag
                  v-if="ncr.kaynak"
                  :value="ncrKaynakEtiketi(ncr.kaynak)"
                  severity="secondary"
                />
              </div>
            </div>
            <div class="kl-kart-meta">
              <span class="kl-meta">
                <i
                  class="pi pi-user"
                  aria-hidden="true"
                />
                {{ ncr.sorumluAd || '-' }}
              </span>
              <span
                v-if="ncr.hedefTarih"
                class="kl-meta"
              >
                <i
                  class="pi pi-calendar"
                  aria-hidden="true"
                />
                {{ t('kalite.ncrHedefTarih') }}: {{ formatTarih(ncr.hedefTarih) }}
              </span>
              <span
                v-if="ncr.kapanmaTarihi"
                class="kl-meta"
              >
                <i
                  class="pi pi-check-circle"
                  aria-hidden="true"
                />
                {{ t('kalite.ncrKapanmaTarih') }}: {{ formatTarih(ncr.kapanmaTarihi) }}
              </span>
              <span
                v-if="ncr.olusturmaTarihi"
                class="kl-meta"
              >
                <i
                  class="pi pi-clock"
                  aria-hidden="true"
                />
                {{ formatTarih(ncr.olusturmaTarihi) }}
              </span>
            </div>
            <div class="kl-kart-aksiyonlar">
              <Button
                :label="t('kalite.detay')"
                icon="pi pi-eye"
                size="small"
                outlined
                :data-test="`ncr-detay-${ncr.id}`"
                @click="ncrDetayAc(ncr.id)"
              />
              <Button
                v-if="yazabilir && ncrDuzenlenebilir(ncr.durum)"
                :label="t('common.edit')"
                icon="pi pi-pencil"
                size="small"
                outlined
                :data-test="`ncr-duzenle-${ncr.id}`"
                @click="ncrDuzenleAc(ncr)"
              />
            </div>
          </li>
        </ul>
        <div
          v-if="ncrToplamSayfa > 1"
          class="kl-sayfalama"
          data-test="ncr-sayfalama"
        >
          <Button
            icon="pi pi-chevron-left"
            :aria-label="t('kalite.sayfaOnceki')"
            outlined
            size="small"
            :disabled="ncrSayfa <= 0"
            data-test="ncr-sayfa-onceki"
            @click="ncrSayfaDegistir(ncrSayfa - 1)"
          />
          <span class="sayfa-bilgi">
            {{ t('kalite.sayfaBilgi', { sayfa: ncrSayfa + 1, toplam: ncrToplamSayfa }) }}
          </span>
          <Button
            icon="pi pi-chevron-right"
            :aria-label="t('kalite.sayfaSonraki')"
            outlined
            size="small"
            :disabled="ncrSayfa + 1 >= ncrToplamSayfa"
            data-test="ncr-sayfa-sonraki"
            @click="ncrSayfaDegistir(ncrSayfa + 1)"
          />
        </div>
      </template>
    </section>

    <!-- ================= PLAN DETAY DIALOG ================= -->
    <AppDialog
      v-model:visible="planDetay.gorunur"
      :header="t('kalite.planDetayBaslik')"
      size="xl"
      data-test="plan-detay-dialog"
    >
      <div
        v-if="planDetay.yukleniyor"
        class="kl-durum"
        role="status"
        aria-live="polite"
      >
        <i
          class="pi pi-spin pi-spinner"
          aria-hidden="true"
        />
        <span>{{ t('kalite.planDetayYukleniyor') }}</span>
      </div>
      <div
        v-else-if="planDetay.hata"
        class="kl-hata"
        role="alert"
        data-test="plan-detay-hata"
      >
        <span>{{ planDetay.hata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="planDetayYenile"
        />
      </div>
      <template v-else-if="planDetay.plan">
        <div class="kl-detay-ust">
          <div class="kl-etiketler">
            <span class="kl-no">{{ planDetay.plan.planNo || '-' }}</span>
            <Tag
              :value="planDurumEtiketi(planDetay.plan.durum)"
              :severity="planDurumSeverity(planDetay.plan.durum)"
            />
          </div>
        </div>
        <h3 class="kl-bolum-baslik">
          {{ planDetay.plan.ad || '-' }}
        </h3>
        <dl class="kl-detay-grid">
          <div class="kl-detay-alan">
            <dt>{{ t('kalite.formUrunId') }}</dt>
            <dd>{{ planDetay.plan.urunId ?? '-' }}</dd>
          </div>
          <div class="kl-detay-alan">
            <dt>{{ t('kalite.formReceteId') }}</dt>
            <dd>{{ planDetay.plan.receteId ?? '-' }}</dd>
          </div>
          <div class="kl-detay-alan">
            <dt>{{ t('kalite.planOlusturma') }}</dt>
            <dd>{{ formatTarih(planDetay.plan.olusturmaTarihi) }}</dd>
          </div>
          <div
            v-if="planDetay.plan.aciklama"
            class="kl-detay-alan kl-detay-alan--genis"
          >
            <dt>{{ t('common.description') }}</dt>
            <dd class="kl-detay-icerik">
              {{ planDetay.plan.aciklama }}
            </dd>
          </div>
        </dl>

        <h3 class="kl-bolum-baslik">
          {{ t('kalite.planNoktalar') }}
        </h3>
        <div class="kl-tablo-alan">
          <table
            class="kl-tablo"
            data-test="plan-noktalar"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('kalite.noktaSira') }}
                </th>
                <th scope="col">
                  {{ t('kalite.noktaAd') }}
                </th>
                <th scope="col">
                  {{ t('kalite.noktaTuru') }}
                </th>
                <th scope="col">
                  {{ t('kalite.noktaHedef') }}
                </th>
                <th scope="col">
                  {{ t('kalite.noktaTolerans') }}
                </th>
                <th scope="col">
                  {{ t('kalite.noktaBirim') }}
                </th>
                <th scope="col">
                  {{ t('kalite.noktaZorunlu') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="(nokta, i) in planDetayNoktalar"
                :key="nokta.id ?? i"
              >
                <td>{{ nokta.sira ?? i + 1 }}</td>
                <td>
                  <span class="kl-hucre-ana">{{ nokta.ad || '-' }}</span>
                  <span
                    v-if="nokta.aciklama"
                    class="kl-hucre-alt"
                  >{{ nokta.aciklama }}</span>
                </td>
                <td>
                  <Tag
                    :value="kontrolTuruEtiketi(nokta.kontrolTuru)"
                    :severity="kontrolTuruSeverity(nokta.kontrolTuru)"
                  />
                </td>
                <td>{{ nokta.hedefDeger ?? '-' }}</td>
                <td>{{ toleransMetni(nokta) }}</td>
                <td>{{ nokta.birim || '-' }}</td>
                <td>{{ nokta.zorunlu ? t('kalite.evet') : t('kalite.hayir') }}</td>
              </tr>
              <tr v-if="!planDetayNoktalar.length">
                <td colspan="7">
                  {{ t('kalite.planNoktaYok') }}
                </td>
              </tr>
            </tbody>
          </table>
        </div>

        <h3 class="kl-bolum-baslik">
          {{ t('kalite.planKayitlar') }}
        </h3>
        <div class="kl-tablo-alan">
          <table
            class="kl-tablo"
            data-test="plan-kayitlar"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('kalite.kayitNokta') }}
                </th>
                <th scope="col">
                  {{ t('kalite.kayitLot') }}
                </th>
                <th
                  scope="col"
                  class="kl-sayi"
                >
                  {{ t('kalite.kayitOrnek') }}
                </th>
                <th
                  scope="col"
                  class="kl-sayi"
                >
                  {{ t('kalite.kayitOlcum') }}
                </th>
                <th scope="col">
                  {{ t('kalite.kayitSonuc') }}
                </th>
                <th scope="col">
                  {{ t('kalite.kayitTarih') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="kayit in planDetay.kayitlar"
                :key="kayit.id"
              >
                <td>{{ kayit.noktaAd || '-' }}</td>
                <td>{{ kayit.lotNo || '-' }}</td>
                <td class="kl-sayi">
                  {{ kayit.ornekAdet ?? '-' }}
                </td>
                <td class="kl-sayi">
                  {{ kayit.olcumDeger ?? '-' }}
                </td>
                <td>
                  <Tag
                    :value="sonucEtiketi(kayit.sonuc)"
                    :severity="sonucSeverity(kayit.sonuc)"
                  />
                </td>
                <td>{{ formatTarihSaat(kayit.olusturmaTarihi) }}</td>
              </tr>
              <tr v-if="!planDetay.kayitlar.length">
                <td colspan="6">
                  {{ t('kalite.planKayitYok') }}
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
          data-test="plan-detay-kapat"
          @click="planDetay.gorunur = false"
        />
      </template>
    </AppDialog>

    <!-- ================= PLAN FORM DIALOG ================= -->
    <AppDialog
      v-model:visible="planFormGorunur"
      :header="planForm.id ? t('kalite.planDuzenle') : t('kalite.yeniPlan')"
      size="xl"
      data-test="plan-form-dialog"
    >
      <form
        class="form-grid"
        novalidate
        data-test="plan-form"
        @submit.prevent="planKaydet"
      >
        <FormField
          :label="t('kalite.formAd')"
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

        <FormField :label="t('common.description')">
          <template #default="{ id }">
            <Textarea
              :id="id"
              v-model="planForm.aciklama"
              rows="2"
              class="w-full"
              data-test="plan-aciklama"
            />
          </template>
        </FormField>

        <div class="form-iki-kolon">
          <FormField :label="t('kalite.formUrunId')">
            <template #default="{ id }">
              <InputNumber
                v-model="planForm.urunId"
                :input-id="id"
                :aria-label="t('kalite.formUrunId')"
                :min="1"
                :min-fraction-digits="0"
                class="w-full"
                data-test="plan-urun"
              />
            </template>
          </FormField>
          <FormField :label="t('kalite.formReceteId')">
            <template #default="{ id }">
              <InputNumber
                v-model="planForm.receteId"
                :input-id="id"
                :aria-label="t('kalite.formReceteId')"
                :min="1"
                :min-fraction-digits="0"
                class="w-full"
                data-test="plan-recete"
              />
            </template>
          </FormField>
        </div>

        <fieldset class="kl-fieldset">
          <legend class="kl-legend">
            {{ t('kalite.formNoktalar') }}
          </legend>
          <div
            v-for="(nokta, i) in planForm.noktalar"
            :key="nokta._anahtar"
            class="kl-nokta-kart"
          >
            <div class="kl-nokta-ust">
              <strong class="kl-nokta-baslik">
                {{ t('kalite.formNoktaBaslik', { sira: i + 1 }) }}
              </strong>
              <Button
                type="button"
                icon="pi pi-trash"
                :aria-label="t('kalite.formNoktaSil')"
                size="small"
                text
                severity="danger"
                :disabled="planForm.noktalar.length <= 1"
                :data-test="`nokta-sil-${i}`"
                @click="planNoktaSil(i)"
              />
            </div>
            <div class="kl-nokta-grid">
              <div class="kl-nokta-alan kl-nokta-alan--genis">
                <label
                  class="filtre-etiket"
                  :for="`nokta-ad-${i}`"
                >{{ t('kalite.formNoktaAd') }} *</label>
                <InputText
                  :id="`nokta-ad-${i}`"
                  v-model="nokta.ad"
                  class="w-full"
                  :aria-label="t('kalite.formNoktaAd')"
                  :data-test="`nokta-ad-${i}`"
                />
              </div>
              <div class="kl-nokta-alan">
                <label
                  class="filtre-etiket"
                  :for="`nokta-tur-${i}`"
                >{{ t('kalite.formKontrolTuru') }}</label>
                <Select
                  v-model="nokta.kontrolTuru"
                  :input-id="`nokta-tur-${i}`"
                  :aria-label="t('kalite.formKontrolTuru')"
                  :options="kontrolTuruSecenekleri"
                  option-label="label"
                  option-value="value"
                  class="w-full"
                  :data-test="`nokta-tur-${i}`"
                />
              </div>
              <div class="kl-nokta-alan kl-nokta-alan--genis">
                <label
                  class="filtre-etiket"
                  :for="`nokta-aciklama-${i}`"
                >{{ t('kalite.formNoktaAciklama') }}</label>
                <InputText
                  :id="`nokta-aciklama-${i}`"
                  v-model="nokta.aciklama"
                  class="w-full"
                  :aria-label="t('kalite.formNoktaAciklama')"
                  :data-test="`nokta-aciklama-${i}`"
                />
              </div>
              <div class="kl-nokta-alan">
                <label
                  class="filtre-etiket"
                  :for="`nokta-hedef-${i}`"
                >{{ t('kalite.formHedefDeger') }}</label>
                <InputText
                  :id="`nokta-hedef-${i}`"
                  v-model="nokta.hedefDeger"
                  class="w-full"
                  :aria-label="t('kalite.formHedefDeger')"
                  :data-test="`nokta-hedef-${i}`"
                />
              </div>
              <div class="kl-nokta-alan">
                <label
                  class="filtre-etiket"
                  :for="`nokta-birim-${i}`"
                >{{ t('kalite.formBirim') }}</label>
                <InputText
                  :id="`nokta-birim-${i}`"
                  v-model="nokta.birim"
                  class="w-full"
                  :aria-label="t('kalite.formBirim')"
                  :data-test="`nokta-birim-${i}`"
                />
              </div>
              <div class="kl-nokta-alan">
                <label
                  class="filtre-etiket"
                  :for="`nokta-min-${i}`"
                >{{ t('kalite.formToleransMin') }}</label>
                <InputNumber
                  v-model="nokta.toleransMin"
                  :input-id="`nokta-min-${i}`"
                  :aria-label="t('kalite.formToleransMin')"
                  :max-fraction-digits="4"
                  class="w-full"
                  :data-test="`nokta-min-${i}`"
                />
              </div>
              <div class="kl-nokta-alan">
                <label
                  class="filtre-etiket"
                  :for="`nokta-maks-${i}`"
                >{{ t('kalite.formToleransMax') }}</label>
                <InputNumber
                  v-model="nokta.toleransMax"
                  :input-id="`nokta-maks-${i}`"
                  :aria-label="t('kalite.formToleransMax')"
                  :max-fraction-digits="4"
                  class="w-full"
                  :data-test="`nokta-maks-${i}`"
                />
              </div>
              <div class="kl-nokta-alan kl-nokta-alan--zorunlu">
                <label
                  class="filtre-etiket"
                  :for="`nokta-zorunlu-${i}`"
                >{{ t('kalite.formZorunlu') }}</label>
                <ToggleSwitch
                  v-model="nokta.zorunlu"
                  :input-id="`nokta-zorunlu-${i}`"
                  :aria-label="t('kalite.formZorunlu')"
                  :data-test="`nokta-zorunlu-${i}`"
                />
              </div>
            </div>
          </div>
          <Button
            type="button"
            :label="t('kalite.formNoktaEkle')"
            icon="pi pi-plus"
            size="small"
            outlined
            data-test="nokta-ekle"
            @click="planNoktaEkle"
          />
        </fieldset>

        <p
          v-if="planFormHata.genel"
          class="alan-hata"
          role="alert"
          data-test="plan-form-hata"
        >
          {{ planFormHata.genel }}
        </p>
      </form>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="plan-form-vazgec"
          @click="planFormGorunur = false"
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

    <!-- ================= KAYIT FORM DIALOG ================= -->
    <AppDialog
      v-model:visible="kayitFormGorunur"
      :header="t('kalite.kayitEkle')"
      size="lg"
      data-test="kayit-form-dialog"
    >
      <form
        class="form-grid"
        novalidate
        data-test="kayit-form"
        @submit.prevent="kayitKaydet"
      >
        <FormField
          :label="t('kalite.kayitFormPlan')"
          :required="true"
          :error="kayitFormHata.planId"
        >
          <template #default="{ id, etiketId }">
            <Select
              v-model="kayitForm.planId"
              :input-id="id"
              :options="planSecenekListesi"
              option-label="label"
              option-value="value"
              :placeholder="t('kalite.kayitFormPlanSec')"
              :aria-labelledby="etiketId"
              class="w-full"
              data-test="kayit-plan"
              @change="kayitPlanDegisti"
            />
          </template>
        </FormField>

        <FormField
          :label="t('kalite.kayitFormNokta')"
          :required="true"
          :error="kayitFormHata.noktaId"
          :hint="kayitNoktaIpucu"
        >
          <template #default="{ id, etiketId }">
            <Select
              v-model="kayitForm.noktaId"
              :input-id="id"
              :options="kayitNoktaSecenekleri"
              option-label="label"
              option-value="value"
              :placeholder="kayitForm.planId ? t('kalite.kayitFormNoktaSec') : t('kalite.kayitFormNoktaOncePlan')"
              :disabled="!kayitForm.planId || kayitNoktaYukleniyor"
              :aria-labelledby="etiketId"
              class="w-full"
              data-test="kayit-nokta"
            />
          </template>
        </FormField>

        <div class="form-iki-kolon">
          <FormField :label="t('kalite.kayitFormLot')">
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="kayitForm.lotNo"
                class="w-full"
                data-test="kayit-lot"
              />
            </template>
          </FormField>
          <FormField :label="t('kalite.kayitFormUretimEmri')">
            <template #default="{ id }">
              <InputNumber
                v-model="kayitForm.uretimEmriId"
                :input-id="id"
                :aria-label="t('kalite.kayitFormUretimEmri')"
                :min="1"
                :min-fraction-digits="0"
                class="w-full"
                data-test="kayit-uretim-emri"
              />
            </template>
          </FormField>
        </div>

        <div class="form-iki-kolon">
          <FormField :label="t('kalite.kayitFormOrnek')">
            <template #default="{ id }">
              <InputNumber
                v-model="kayitForm.ornekAdet"
                :input-id="id"
                :aria-label="t('kalite.kayitFormOrnek')"
                :min="1"
                :min-fraction-digits="0"
                class="w-full"
                data-test="kayit-ornek"
              />
            </template>
          </FormField>
          <FormField :label="t('kalite.kayitFormOlcum')">
            <template #default="{ id }">
              <InputNumber
                v-model="kayitForm.olcumDeger"
                :input-id="id"
                :aria-label="t('kalite.kayitFormOlcum')"
                :max-fraction-digits="4"
                class="w-full"
                data-test="kayit-olcum"
              />
            </template>
          </FormField>
        </div>

        <FormField
          :label="t('kalite.kayitFormSonuc')"
          :hint="t('kalite.kayitFormOtomatikIpucu')"
        >
          <template #default="{ id, etiketId }">
            <Select
              v-model="kayitForm.sonuc"
              :input-id="id"
              :options="sonucFormSecenekleri"
              option-label="label"
              option-value="value"
              :aria-labelledby="etiketId"
              class="w-full"
              data-test="kayit-sonuc"
            />
          </template>
        </FormField>

        <FormField :label="t('common.description')">
          <template #default="{ id }">
            <Textarea
              :id="id"
              v-model="kayitForm.aciklama"
              rows="2"
              class="w-full"
              data-test="kayit-aciklama"
            />
          </template>
        </FormField>

        <p
          v-if="kayitFormHata.genel"
          class="alan-hata"
          role="alert"
          data-test="kayit-form-hata"
        >
          {{ kayitFormHata.genel }}
        </p>
      </form>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="kayit-form-vazgec"
          @click="kayitFormGorunur = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="kayitKaydediliyor"
          data-test="kayit-kaydet"
          @click="kayitKaydet"
        />
      </template>
    </AppDialog>

    <!-- ================= NCR FORM DIALOG ================= -->
    <AppDialog
      v-model:visible="ncrFormGorunur"
      :header="ncrForm.id ? t('kalite.ncrDuzenle') : t('kalite.yeniNcr')"
      size="lg"
      data-test="ncr-form-dialog"
    >
      <form
        class="form-grid"
        novalidate
        data-test="ncr-form"
        @submit.prevent="ncrKaydet"
      >
        <FormField
          :label="t('kalite.ncrBaslik')"
          :required="true"
          :error="ncrFormHata.baslik"
        >
          <template #default="{ id, hataId, hatali }">
            <InputText
              :id="id"
              v-model="ncrForm.baslik"
              class="w-full"
              :invalid="hatali"
              :aria-describedby="hatali ? hataId : undefined"
              data-test="ncr-baslik"
            />
          </template>
        </FormField>

        <FormField :label="t('common.description')">
          <template #default="{ id }">
            <Textarea
              :id="id"
              v-model="ncrForm.aciklama"
              rows="2"
              class="w-full"
              data-test="ncr-aciklama"
            />
          </template>
        </FormField>

        <div class="form-iki-kolon">
          <FormField :label="t('kalite.ncrFormKaynak')">
            <template #default="{ id, etiketId }">
              <Select
                v-model="ncrForm.kaynak"
                :input-id="id"
                :options="ncrKaynakSecenekleri"
                option-label="label"
                option-value="value"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="ncr-kaynak"
              />
            </template>
          </FormField>
          <FormField :label="t('kalite.ncrFormSorumlu')">
            <template #default="{ id, etiketId }">
              <Select
                v-model="ncrForm.sorumluKullaniciId"
                :input-id="id"
                :options="kullanicilar"
                option-label="ad"
                option-value="id"
                :placeholder="t('kalite.ncrFormSorumluSec')"
                show-clear
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="ncr-sorumlu"
              />
            </template>
          </FormField>
        </div>

        <div class="form-iki-kolon">
          <FormField :label="t('kalite.ncrFormHedefTarih')">
            <template #default="{ id }">
              <DatePicker
                v-model="ncrForm.hedefTarih"
                :input-id="id"
                date-format="dd.mm.yy"
                :aria-label="t('kalite.ncrFormHedefTarih')"
                class="w-full"
                data-test="ncr-hedef-tarih"
              />
            </template>
          </FormField>
          <FormField :label="t('kalite.ncrFormUretimEmri')">
            <template #default="{ id }">
              <InputNumber
                v-model="ncrForm.uretimEmriId"
                :input-id="id"
                :aria-label="t('kalite.ncrFormUretimEmri')"
                :min="1"
                :min-fraction-digits="0"
                class="w-full"
                data-test="ncr-uretim-emri"
              />
            </template>
          </FormField>
        </div>

        <div class="form-iki-kolon">
          <FormField :label="t('kalite.ncrFormUrun')">
            <template #default="{ id }">
              <InputNumber
                v-model="ncrForm.urunId"
                :input-id="id"
                :aria-label="t('kalite.ncrFormUrun')"
                :min="1"
                :min-fraction-digits="0"
                class="w-full"
                data-test="ncr-urun"
              />
            </template>
          </FormField>
          <FormField :label="t('kalite.ncrFormCari')">
            <template #default="{ id }">
              <InputNumber
                v-model="ncrForm.cariId"
                :input-id="id"
                :aria-label="t('kalite.ncrFormCari')"
                :min="1"
                :min-fraction-digits="0"
                class="w-full"
                data-test="ncr-cari"
              />
            </template>
          </FormField>
        </div>

        <FormField :label="t('kalite.ncrFormKokNeden')">
          <template #default="{ id }">
            <Textarea
              :id="id"
              v-model="ncrForm.kokNeden"
              rows="2"
              class="w-full"
              data-test="ncr-kok-neden"
            />
          </template>
        </FormField>

        <FormField :label="t('kalite.ncrFormDuzenleyiciFaaliyet')">
          <template #default="{ id }">
            <Textarea
              :id="id"
              v-model="ncrForm.duzelticiFaaliyet"
              rows="2"
              class="w-full"
              data-test="ncr-duzeltici"
            />
          </template>
        </FormField>

        <FormField :label="t('kalite.ncrFormOnleyiciFaaliyet')">
          <template #default="{ id }">
            <Textarea
              :id="id"
              v-model="ncrForm.onleyiciFaaliyet"
              rows="2"
              class="w-full"
              data-test="ncr-onleyici"
            />
          </template>
        </FormField>

        <p
          v-if="ncrFormHata.genel"
          class="alan-hata"
          role="alert"
          data-test="ncr-form-hata"
        >
          {{ ncrFormHata.genel }}
        </p>
      </form>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="ncr-form-vazgec"
          @click="ncrFormGorunur = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="ncrKaydediliyor"
          data-test="ncr-kaydet"
          @click="ncrKaydet"
        />
      </template>
    </AppDialog>

    <!-- ================= NCR DETAY DIALOG ================= -->
    <AppDialog
      v-model:visible="ncrDetay.gorunur"
      :header="t('kalite.ncrDetayBaslik')"
      size="lg"
      data-test="ncr-detay-dialog"
    >
      <div
        v-if="ncrDetay.yukleniyor"
        class="kl-durum"
        role="status"
        aria-live="polite"
      >
        <i
          class="pi pi-spin pi-spinner"
          aria-hidden="true"
        />
        <span>{{ t('kalite.ncrDetayYukleniyor') }}</span>
      </div>
      <div
        v-else-if="ncrDetay.hata"
        class="kl-hata"
        role="alert"
        data-test="ncr-detay-hata"
      >
        <span>{{ ncrDetay.hata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="ncrDetayYenile"
        />
      </div>
      <template v-else-if="ncrDetay.ncr">
        <div class="kl-detay-ust">
          <div class="kl-etiketler">
            <span class="kl-no">{{ ncrDetay.ncr.ncrNo || '-' }}</span>
            <Tag
              :value="ncrDurumEtiketi(ncrDetay.ncr.durum)"
              :severity="ncrDurumSeverity(ncrDetay.ncr.durum)"
            />
            <Tag
              v-if="ncrDetay.ncr.kaynak"
              :value="ncrKaynakEtiketi(ncrDetay.ncr.kaynak)"
              severity="secondary"
            />
          </div>
          <div
            v-if="yazabilir"
            class="kl-durum-aksiyonlar"
          >
            <Button
              v-for="gecis in ncrGecisleri(ncrDetay.ncr.durum)"
              :key="gecis.durum"
              :label="t(gecis.labelKey)"
              :icon="gecis.icon"
              size="small"
              :severity="gecis.tehlikeli ? 'danger' : undefined"
              :outlined="gecis.tehlikeli"
              :data-test="`ncr-durum-${gecis.durum}`"
              @click="ncrDurumAksiyon(ncrDetay.ncr, gecis)"
            />
          </div>
        </div>

        <h3 class="kl-bolum-baslik">
          {{ ncrDetay.ncr.baslik || '-' }}
        </h3>

        <dl class="kl-detay-grid">
          <div class="kl-detay-alan">
            <dt>{{ t('kalite.ncrKaynak') }}</dt>
            <dd>{{ ncrKaynakEtiketi(ncrDetay.ncr.kaynak) }}</dd>
          </div>
          <div class="kl-detay-alan">
            <dt>{{ t('kalite.ncrSorumlu') }}</dt>
            <dd>{{ ncrDetay.ncr.sorumluAd || '-' }}</dd>
          </div>
          <div class="kl-detay-alan">
            <dt>{{ t('kalite.ncrHedefTarih') }}</dt>
            <dd>{{ formatTarih(ncrDetay.ncr.hedefTarih) || '-' }}</dd>
          </div>
          <div class="kl-detay-alan">
            <dt>{{ t('kalite.ncrKapanmaTarih') }}</dt>
            <dd>{{ formatTarih(ncrDetay.ncr.kapanmaTarihi) || '-' }}</dd>
          </div>
          <div class="kl-detay-alan">
            <dt>{{ t('kalite.ncrFormUretimEmri') }}</dt>
            <dd>{{ ncrDetay.ncr.uretimEmriId ?? '-' }}</dd>
          </div>
          <div class="kl-detay-alan">
            <dt>{{ t('kalite.ncrFormUrun') }}</dt>
            <dd>{{ ncrDetay.ncr.urunId ?? '-' }}</dd>
          </div>
          <div class="kl-detay-alan">
            <dt>{{ t('kalite.ncrFormCari') }}</dt>
            <dd>{{ ncrDetay.ncr.cariId ?? '-' }}</dd>
          </div>
          <div class="kl-detay-alan">
            <dt>{{ t('kalite.ncrOlusturma') }}</dt>
            <dd>{{ formatTarihSaat(ncrDetay.ncr.olusturmaTarihi) || '-' }}</dd>
          </div>
          <div
            v-if="ncrDetay.ncr.aciklama"
            class="kl-detay-alan kl-detay-alan--genis"
          >
            <dt>{{ t('common.description') }}</dt>
            <dd class="kl-detay-icerik">
              {{ ncrDetay.ncr.aciklama }}
            </dd>
          </div>
          <div
            v-if="ncrDetay.ncr.kokNeden"
            class="kl-detay-alan kl-detay-alan--genis"
          >
            <dt>{{ t('kalite.ncrFormKokNeden') }}</dt>
            <dd class="kl-detay-icerik">
              {{ ncrDetay.ncr.kokNeden }}
            </dd>
          </div>
          <div
            v-if="ncrDetay.ncr.duzelticiFaaliyet"
            class="kl-detay-alan kl-detay-alan--genis"
          >
            <dt>{{ t('kalite.ncrFormDuzenleyiciFaaliyet') }}</dt>
            <dd class="kl-detay-icerik">
              {{ ncrDetay.ncr.duzelticiFaaliyet }}
            </dd>
          </div>
          <div
            v-if="ncrDetay.ncr.onleyiciFaaliyet"
            class="kl-detay-alan kl-detay-alan--genis"
          >
            <dt>{{ t('kalite.ncrFormOnleyiciFaaliyet') }}</dt>
            <dd class="kl-detay-icerik">
              {{ ncrDetay.ncr.onleyiciFaaliyet }}
            </dd>
          </div>
        </dl>
        <p
          v-if="!ncrDuzenlenebilir(ncrDetay.ncr.durum)"
          class="kl-not"
        >
          {{ t('kalite.ncrDuzenlenemez') }}
        </p>
      </template>
      <template #footer>
        <Button
          :label="t('common.close')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="ncr-detay-kapat"
          @click="ncrDetay.gorunur = false"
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
import { kaliteAPI } from '../api/index.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { useAuthStore } from '../stores/authStore.js'
import { formatTarih, formatTarihSaat, formatYuzde, getLocalDateString } from '../utils/format.js'

const { t } = useI18n()
const toastBildirim = useToastBildirim()
const authStore = useAuthStore()

const yazabilir = computed(() => {
  try {
    return Boolean(authStore.isAdmin || authStore.hasPermission?.('KALITE_WRITE'))
  } catch {
    return false
  }
})

const KONTROL_TURLERI = ['GORSEL', 'OLCUM', 'TEST', 'BELGE']
const SONUCLAR = ['UYGUN', 'UYGUNSUZ', 'BEKLIYOR']
const NCR_DURUMLAR = ['ACIK', 'INCELEME', 'DUZELTME', 'KAPALI', 'IPTAL']
const NCR_KAYNAKLAR = ['URETIM', 'KALITE', 'SATINALMA', 'MUSTERI', 'DIGER']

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
  { id: 'planlar', labelKey: 'kalite.tabPlanlar', icon: 'pi pi-list-check' },
  { id: 'kayitlar', labelKey: 'kalite.tabKayitlar', icon: 'pi pi-clipboard' },
  { id: 'ncr', labelKey: 'kalite.tabNcr', icon: 'pi pi-flag' }
]
const aktifSekme = ref('planlar')

const sekmeSec = (id) => {
  aktifSekme.value = id
  if (id === 'kayitlar') kayitlarYukle()
  if (id === 'ncr') ncrlarYukle()
}

const sekmeKaydir = (yon) => {
  const i = sekmeler.findIndex((s) => s.id === aktifSekme.value)
  const yeni = (i + yon + sekmeler.length) % sekmeler.length
  sekmeSec(sekmeler[yeni].id)
  requestAnimationFrame(() => {
    const el = document.getElementById(`kalite-tab-${sekmeler[yeni].id}`)
    el?.focus?.()
  })
}

const ustAksiyon = computed(() => {
  if (aktifSekme.value === 'planlar') {
    return { labelKey: 'kalite.yeniPlan', icon: 'pi pi-plus', test: 'kalite-yeni-plan', calistir: planYeniAc }
  }
  if (aktifSekme.value === 'kayitlar') {
    return { labelKey: 'kalite.kayitEkle', icon: 'pi pi-plus', test: 'kalite-yeni-kayit', calistir: kayitYeniAc }
  }
  if (aktifSekme.value === 'ncr') {
    return { labelKey: 'kalite.yeniNcr', icon: 'pi pi-plus', test: 'kalite-yeni-ncr', calistir: ncrYeniAc }
  }
  return null
})

/* ------------------------- Etiket yardimcilari ------------------------- */
const kontrolTuruEtiketi = (tur) =>
  ({
    GORSEL: t('kalite.kontrolGORSEL'),
    OLCUM: t('kalite.kontrolOLCUM'),
    TEST: t('kalite.kontrolTEST'),
    BELGE: t('kalite.kontrolBELGE')
  })[tur] || tur || '-'

const kontrolTuruSeverity = (tur) =>
  ({ GORSEL: 'secondary', OLCUM: 'info', TEST: 'warn', BELGE: 'secondary' })[tur] || 'secondary'

const kontrolTuruSecenekleri = computed(() =>
  KONTROL_TURLERI.map((k) => ({ value: k, label: kontrolTuruEtiketi(k) }))
)

const planDurumEtiketi = (durum) =>
  ({
    AKTIF: t('kalite.planDurumAKTIF'),
    PASIF: t('kalite.planDurumPASIF'),
    TASLAK: t('kalite.planDurumTASLAK'),
    ARSIV: t('kalite.planDurumARSIV')
  })[durum] || durum || '-'

const planDurumSeverity = (durum) =>
  ({ AKTIF: 'success', PASIF: 'secondary', TASLAK: 'info', ARSIV: 'secondary' })[durum] || 'secondary'

const sonucEtiketi = (sonuc) =>
  ({
    UYGUN: t('kalite.sonucUYGUN'),
    UYGUNSUZ: t('kalite.sonucUYGUNSUZ'),
    BEKLIYOR: t('kalite.sonucBEKLIYOR')
  })[sonuc] || sonuc || '-'

const sonucSeverity = (sonuc) =>
  ({ UYGUN: 'success', UYGUNSUZ: 'danger', BEKLIYOR: 'warn' })[sonuc] || 'secondary'

const sonucFiltreSecenekleri = computed(() => [
  { value: '', label: t('kalite.tumSonuclar') },
  ...SONUCLAR.map((s) => ({ value: s, label: sonucEtiketi(s) }))
])

const sonucFormSecenekleri = computed(() => [
  { value: '', label: t('kalite.sonucOtomatik') },
  ...SONUCLAR.map((s) => ({ value: s, label: sonucEtiketi(s) }))
])

const ncrDurumEtiketi = (durum) =>
  ({
    ACIK: t('kalite.durumACIK'),
    INCELEME: t('kalite.durumINCELEME'),
    DUZELTME: t('kalite.durumDUZELTME'),
    KAPALI: t('kalite.durumKAPALI'),
    IPTAL: t('kalite.durumIPTAL')
  })[durum] || durum || '-'

const ncrDurumSeverity = (durum) =>
  ({
    ACIK: 'danger',
    INCELEME: 'info',
    DUZELTME: 'warn',
    KAPALI: 'success',
    IPTAL: 'secondary'
  })[durum] || 'secondary'

const ncrKaynakEtiketi = (kaynak) =>
  ({
    URETIM: t('kalite.kaynakURETIM'),
    KALITE: t('kalite.kaynakKALITE'),
    SATINALMA: t('kalite.kaynakSATINALMA'),
    MUSTERI: t('kalite.kaynakMUSTERI'),
    DIGER: t('kalite.kaynakDIGER')
  })[kaynak] || kaynak || '-'

const ncrKaynakSecenekleri = computed(() =>
  NCR_KAYNAKLAR.map((k) => ({ value: k, label: ncrKaynakEtiketi(k) }))
)

const ncrDurumFiltreSecenekleri = computed(() => [
  { value: '', label: t('kalite.tumDurumlar') },
  ...NCR_DURUMLAR.map((d) => ({ value: d, label: ncrDurumEtiketi(d) }))
])

const ncrDuzenlenebilir = (durum) => !['KAPALI', 'IPTAL'].includes(durum)

const toleransMetni = (nokta) => {
  const min = nokta?.toleransMin
  const max = nokta?.toleransMax
  if ((min === null || min === undefined) && (max === null || max === undefined)) return '-'
  return `${min ?? '…'} – ${max ?? '…'}`
}

/* ------------------------- Ozet / KPI ------------------------- */
const ozet = ref(null)
const ozetYukleniyor = ref(false)
const ozetHata = ref('')

const ozetYukle = async () => {
  ozetYukleniyor.value = true
  ozetHata.value = ''
  try {
    const res = await kaliteAPI.ozet()
    ozet.value = res?.data || {}
  } catch (e) {
    ozetHata.value = hataMetni(e, t('kalite.ozetHata'))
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
    const res = await kaliteAPI.kullanicilar()
    kullanicilar.value = Array.isArray(res?.data) ? res.data : []
    kullanicilarYuklendi = true
  } catch (e) {
    toastBildirim.hata(hataMetni(e, t('kalite.kullanicilarHata')))
  }
}

/* ------------------------- Tum planlar (Select secenekleri) ------------------------- */
const tumPlanlar = ref([])

const tumPlanlariYukle = async () => {
  try {
    const res = await kaliteAPI.planlar({ sayfa: 0, boyut: 100 })
    const veri = res?.data || {}
    tumPlanlar.value = Array.isArray(veri.content) ? veri.content : Array.isArray(res?.data) ? res.data : []
  } catch {
    // Select secenekleri bos kalir; liste kendi hatasini gosterir.
  }
}

const planSecenekListesi = computed(() => [
  { value: '', label: t('kalite.kayitTumPlanlar') },
  ...tumPlanlar.value.map((p) => ({
    value: p.id,
    label: `${p.planNo ? `${p.planNo} · ` : ''}${p.ad || ''}`
  }))
])

/* ------------------------- Plan listesi ------------------------- */
const planlar = ref([])
const planYukleniyor = ref(false)
const planHata = ref('')
const planFiltre = reactive({ q: '' })
const planSayfa = ref(0)
const planToplamSayfa = ref(0)
let planAramaZamanlayici = null

const planlarYukle = async () => {
  planYukleniyor.value = true
  planHata.value = ''
  try {
    const params = { sayfa: planSayfa.value, boyut: 20 }
    if (planFiltre.q?.trim()) params.q = planFiltre.q.trim()
    const res = await kaliteAPI.planlar(params)
    const veri = res?.data || {}
    planlar.value = Array.isArray(veri.content) ? veri.content : []
    planToplamSayfa.value = Number(veri.totalPages) || 0
  } catch (e) {
    planHata.value = hataMetni(e, t('kalite.planListHata'))
    planlar.value = []
    planToplamSayfa.value = 0
  } finally {
    planYukleniyor.value = false
  }
}

const planFiltreTemizle = () => {
  planFiltre.q = ''
  planSayfa.value = 0
  planlarYukle()
}

const planSayfaDegistir = (yeni) => {
  if (yeni < 0 || (planToplamSayfa.value && yeni >= planToplamSayfa.value)) return
  planSayfa.value = yeni
  planlarYukle()
}

watch(
  () => planFiltre.q,
  () => {
    if (planAramaZamanlayici) clearTimeout(planAramaZamanlayici)
    planAramaZamanlayici = setTimeout(() => {
      planSayfa.value = 0
      planlarYukle()
    }, 350)
  }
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
  onay.baslik = baslik || t('kalite.onayBaslik')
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
    const mesaj = e?.response ? hataMetni(e, t('kalite.islemHatasi')) : e?.message || t('kalite.islemHatasi')
    toastBildirim.hata(mesaj)
    onay.gorunur = false
  } finally {
    onayYukleniyor.value = false
  }
}

/* ------------------------- Plan detay ------------------------- */
const planDetay = reactive({ gorunur: false, yukleniyor: false, hata: '', plan: null, kayitlar: [] })
const seciliPlanId = ref(null)

const planDetayNoktalar = computed(() =>
  Array.isArray(planDetay.plan?.noktalar) ? planDetay.plan.noktalar : []
)

const planDetayAc = async (id) => {
  seciliPlanId.value = id
  planDetay.gorunur = true
  planDetay.yukleniyor = true
  planDetay.hata = ''
  planDetay.plan = null
  planDetay.kayitlar = []
  try {
    const [detayRes, kayitRes] = await Promise.allSettled([
      kaliteAPI.plan(id),
      kaliteAPI.kayitlar({ planId: id, sayfa: 0, boyut: 20 })
    ])
    if (detayRes.status === 'rejected') {
      throw detayRes.reason
    }
    const veri = detayRes.value?.data || {}
    const plan = veri.plan || veri
    const noktalar = Array.isArray(veri.noktalar) ? veri.noktalar : Array.isArray(plan?.noktalar) ? plan.noktalar : []
    planDetay.plan = { ...plan, noktalar }
    if (kayitRes.status === 'fulfilled') {
      const kv = kayitRes.value?.data || {}
      planDetay.kayitlar = Array.isArray(kv.content) ? kv.content : Array.isArray(kv) ? kv : []
    }
  } catch (e) {
    planDetay.hata = hataMetni(e, t('kalite.planDetayHata'))
  } finally {
    planDetay.yukleniyor = false
  }
}

const planDetayYenile = () => {
  if (seciliPlanId.value != null) planDetayAc(seciliPlanId.value)
}

/* ------------------------- Plan form ------------------------- */
const planFormGorunur = ref(false)
const planKaydediliyor = ref(false)
const planFormHata = reactive({ ad: '', genel: '' })
let noktaAnahtar = 0
const yeniNokta = () => ({
  _anahtar: ++noktaAnahtar,
  id: null,
  ad: '',
  aciklama: '',
  kontrolTuru: 'GORSEL',
  hedefDeger: '',
  toleransMin: null,
  toleransMax: null,
  birim: '',
  zorunlu: false
})

const bosPlanForm = () => ({
  id: null,
  ad: '',
  aciklama: '',
  urunId: null,
  receteId: null,
  noktalar: [yeniNokta()]
})
const planForm = reactive(bosPlanForm())

const planHatalariTemizle = () => {
  planFormHata.ad = ''
  planFormHata.genel = ''
}

const planYeniAc = () => {
  Object.assign(planForm, bosPlanForm())
  planHatalariTemizle()
  planFormGorunur.value = true
}

const planNoktaEkle = () => {
  planForm.noktalar.push(yeniNokta())
}

const planNoktaSil = (i) => {
  if (planForm.noktalar.length <= 1) return
  planForm.noktalar.splice(i, 1)
}

const planDuzenleAc = async (plan) => {
  if (!plan?.id) return
  try {
    const res = await kaliteAPI.plan(plan.id)
    const veri = res?.data || {}
    const kaynak = veri.plan || veri
    const noktalar = Array.isArray(veri.noktalar) ? veri.noktalar : Array.isArray(kaynak?.noktalar) ? kaynak.noktalar : []
    Object.assign(planForm, {
      id: kaynak.id ?? plan.id,
      ad: kaynak.ad || '',
      aciklama: kaynak.aciklama || '',
      urunId: kaynak.urunId ?? null,
      receteId: kaynak.receteId ?? null,
      noktalar: noktalar.length
        ? noktalar.map((n) => ({
            _anahtar: ++noktaAnahtar,
            id: n.id ?? null,
            ad: n.ad || '',
            aciklama: n.aciklama || '',
            kontrolTuru: n.kontrolTuru || 'GORSEL',
            hedefDeger: n.hedefDeger ?? '',
            toleransMin: n.toleransMin ?? null,
            toleransMax: n.toleransMax ?? null,
            birim: n.birim || '',
            zorunlu: n.zorunlu === true
          }))
        : [yeniNokta()]
    })
    planHatalariTemizle()
    planFormGorunur.value = true
  } catch (e) {
    toastBildirim.hata(hataMetni(e, t('kalite.planDetayHata')))
  }
}

const planKaydet = async () => {
  if (planKaydediliyor.value) return
  planFormHata.ad = bosMetin(planForm.ad) ? '' : t('kalite.formAdZorunlu')
  planFormHata.genel = ''
  if (!planForm.noktalar.length) {
    planFormHata.genel = t('kalite.formEnAzBirNokta')
  }
  for (const nokta of planForm.noktalar) {
    if (!bosMetin(nokta.ad)) {
      planFormHata.genel = t('kalite.formNoktaAdZorunlu')
      break
    }
    const min = nokta.toleransMin
    const max = nokta.toleransMax
    if (min !== null && min !== '' && max !== null && max !== '' && Number(min) > Number(max)) {
      planFormHata.genel = t('kalite.formToleransHatasi')
      break
    }
  }
  if (planFormHata.ad || planFormHata.genel) return

  const govde = {
    ad: bosMetin(planForm.ad),
    aciklama: bosMetin(planForm.aciklama) || null,
    urunId: sayiVeyaNull(planForm.urunId),
    receteId: sayiVeyaNull(planForm.receteId),
    noktalar: planForm.noktalar.map((n) => {
      const kayit = {
        ad: bosMetin(n.ad),
        aciklama: bosMetin(n.aciklama) || null,
        kontrolTuru: n.kontrolTuru || 'GORSEL',
        hedefDeger: bosMetin(n.hedefDeger) || null,
        toleransMin: sayiVeyaNull(n.toleransMin),
        toleransMax: sayiVeyaNull(n.toleransMax),
        birim: bosMetin(n.birim) || null,
        zorunlu: n.zorunlu === true
      }
      if (n.id != null) kayit.id = n.id
      return kayit
    })
  }

  planKaydediliyor.value = true
  try {
    const duzenleme = Boolean(planForm.id)
    if (duzenleme) {
      await kaliteAPI.planGuncelle(planForm.id, govde)
    } else {
      await kaliteAPI.planOlustur(govde)
    }
    planFormGorunur.value = false
    toastBildirim.basarili(t(duzenleme ? 'kalite.planGuncellendi' : 'kalite.planOlusturuldu'))
    await Promise.allSettled([planlarYukle(), tumPlanlariYukle(), ozetYukle()])
  } catch (e) {
    planFormHata.genel = hataMetni(e, t('kalite.planKaydetHata'))
  } finally {
    planKaydediliyor.value = false
  }
}

const planSilOnayAc = (plan) => {
  onayAc({
    baslik: t('kalite.planSil'),
    mesaj: t('kalite.planSilOnay', { ad: plan.ad || plan.planNo || '' }),
    onayLabel: t('common.delete'),
    tehlikeli: true,
    islem: async () => {
      try {
        await kaliteAPI.planSil(plan.id)
      } catch (e) {
        throw new Error(hataMetni(e, t('kalite.planSilHata')))
      }
      toastBildirim.basarili(t('kalite.planSilindi'))
      await Promise.allSettled([planlarYukle(), tumPlanlariYukle(), ozetYukle()])
    }
  })
}

/* ------------------------- Kayit listesi ------------------------- */
const kayitlar = ref([])
const kayitYukleniyor = ref(false)
const kayitHata = ref('')
const kayitFiltre = reactive({ planId: '', sonuc: '' })
const kayitSayfa = ref(0)
const kayitToplamSayfa = ref(0)

const kayitlarYukle = async () => {
  kayitYukleniyor.value = true
  kayitHata.value = ''
  try {
    const params = { sayfa: kayitSayfa.value, boyut: 20 }
    if (kayitFiltre.planId !== '' && kayitFiltre.planId != null) params.planId = kayitFiltre.planId
    if (kayitFiltre.sonuc) params.sonuc = kayitFiltre.sonuc
    const res = await kaliteAPI.kayitlar(params)
    const veri = res?.data || {}
    kayitlar.value = Array.isArray(veri.content) ? veri.content : []
    kayitToplamSayfa.value = Number(veri.totalPages) || 0
  } catch (e) {
    kayitHata.value = hataMetni(e, t('kalite.kayitListHata'))
    kayitlar.value = []
    kayitToplamSayfa.value = 0
  } finally {
    kayitYukleniyor.value = false
  }
}

const kayitFiltreDegisti = () => {
  kayitSayfa.value = 0
  kayitlarYukle()
}

const kayitFiltreTemizle = () => {
  kayitFiltre.planId = ''
  kayitFiltre.sonuc = ''
  kayitSayfa.value = 0
  kayitlarYukle()
}

const kayitSayfaDegistir = (yeni) => {
  if (yeni < 0 || (kayitToplamSayfa.value && yeni >= kayitToplamSayfa.value)) return
  kayitSayfa.value = yeni
  kayitlarYukle()
}

const kayitSilOnayAc = (kayit) => {
  onayAc({
    baslik: t('kalite.kayitSil'),
    mesaj: t('kalite.kayitSilOnay'),
    onayLabel: t('common.delete'),
    tehlikeli: true,
    islem: async () => {
      try {
        await kaliteAPI.kayitSil(kayit.id)
      } catch (e) {
        throw new Error(hataMetni(e, t('kalite.kayitSilHata')))
      }
      toastBildirim.basarili(t('kalite.kayitSilindi'))
      await Promise.allSettled([kayitlarYukle(), ozetYukle()])
    }
  })
}

/* ------------------------- Kayit form ------------------------- */
const kayitFormGorunur = ref(false)
const kayitKaydediliyor = ref(false)
const kayitFormHata = reactive({ planId: '', noktaId: '', genel: '' })
const kayitPlanNoktalari = ref([])
const kayitNoktaYukleniyor = ref(false)

const bosKayitForm = () => ({
  planId: '',
  noktaId: '',
  uretimEmriId: null,
  lotNo: '',
  ornekAdet: 1,
  olcumDeger: null,
  sonuc: '',
  aciklama: ''
})
const kayitForm = reactive(bosKayitForm())

const kayitNoktaSecenekleri = computed(() =>
  kayitPlanNoktalari.value.map((n, i) => ({
    value: n.id,
    label: `${n.sira ?? i + 1}. ${n.ad || ''}`
  }))
)

const seciliNokta = computed(
  () => kayitPlanNoktalari.value.find((n) => n.id === kayitForm.noktaId) || null
)

const kayitNoktaIpucu = computed(() => {
  const n = seciliNokta.value
  if (!n) return ''
  const parcalar = []
  if (n.hedefDeger !== null && n.hedefDeger !== undefined && n.hedefDeger !== '') {
    parcalar.push(`${t('kalite.noktaHedef')}: ${n.hedefDeger}${n.birim ? ` ${n.birim}` : ''}`)
  }
  if ((n.toleransMin ?? null) !== null || (n.toleransMax ?? null) !== null) {
    parcalar.push(`${t('kalite.noktaTolerans')}: ${n.toleransMin ?? '…'} – ${n.toleransMax ?? '…'}`)
  }
  return parcalar.join(' · ')
})

const kayitNoktalariniYukle = async (planId) => {
  kayitPlanNoktalari.value = []
  if (!planId) return
  kayitNoktaYukleniyor.value = true
  try {
    const res = await kaliteAPI.plan(planId)
    const veri = res?.data || {}
    const noktalar = Array.isArray(veri.noktalar) ? veri.noktalar : Array.isArray(veri.plan?.noktalar) ? veri.plan.noktalar : []
    kayitPlanNoktalari.value = noktalar
  } catch (e) {
    toastBildirim.hata(hataMetni(e, t('kalite.planDetayHata')))
  } finally {
    kayitNoktaYukleniyor.value = false
  }
}

const kayitYeniAc = async () => {
  Object.assign(kayitForm, bosKayitForm())
  kayitPlanNoktalari.value = []
  kayitFormHata.planId = ''
  kayitFormHata.noktaId = ''
  kayitFormHata.genel = ''
  if (!tumPlanlar.value.length) await tumPlanlariYukle()
  kayitFormGorunur.value = true
}

const kayitPlanDegisti = () => {
  kayitForm.noktaId = ''
  kayitFormHata.noktaId = ''
  kayitNoktalariniYukle(kayitForm.planId)
}

const kayitKaydet = async () => {
  if (kayitKaydediliyor.value) return
  kayitFormHata.planId = kayitForm.planId ? '' : t('kalite.kayitFormPlanZorunlu')
  kayitFormHata.noktaId = kayitForm.noktaId ? '' : t('kalite.kayitFormNoktaZorunlu')
  kayitFormHata.genel = ''
  if (kayitFormHata.planId || kayitFormHata.noktaId) return

  const govde = {
    planId: kayitForm.planId,
    noktaId: kayitForm.noktaId,
    uretimEmriId: sayiVeyaNull(kayitForm.uretimEmriId),
    lotNo: bosMetin(kayitForm.lotNo) || null,
    ornekAdet: sayiVeyaNull(kayitForm.ornekAdet),
    olcumDeger: sayiVeyaNull(kayitForm.olcumDeger),
    sonuc: kayitForm.sonuc || null,
    aciklama: bosMetin(kayitForm.aciklama) || null
  }

  kayitKaydediliyor.value = true
  try {
    await kaliteAPI.kayitOlustur(govde)
    kayitFormGorunur.value = false
    toastBildirim.basarili(t('kalite.kayitOlusturuldu'))
    await Promise.allSettled([kayitlarYukle(), ozetYukle(), planlarYukle()])
  } catch (e) {
    kayitFormHata.genel = hataMetni(e, t('kalite.kayitKaydetHata'))
  } finally {
    kayitKaydediliyor.value = false
  }
}

/* ------------------------- NCR listesi ------------------------- */
const ncrlar = ref([])
const ncrYukleniyor = ref(false)
const ncrHata = ref('')
const ncrFiltre = reactive({ q: '', durum: '' })
const ncrSayfa = ref(0)
const ncrToplamSayfa = ref(0)
let ncrAramaZamanlayici = null

const ncrlarYukle = async () => {
  ncrYukleniyor.value = true
  ncrHata.value = ''
  try {
    const params = { sayfa: ncrSayfa.value, boyut: 20 }
    if (ncrFiltre.q?.trim()) params.q = ncrFiltre.q.trim()
    if (ncrFiltre.durum) params.durum = ncrFiltre.durum
    const res = await kaliteAPI.ncrListe(params)
    const veri = res?.data || {}
    ncrlar.value = Array.isArray(veri.content) ? veri.content : []
    ncrToplamSayfa.value = Number(veri.totalPages) || 0
  } catch (e) {
    ncrHata.value = hataMetni(e, t('kalite.ncrListHata'))
    ncrlar.value = []
    ncrToplamSayfa.value = 0
  } finally {
    ncrYukleniyor.value = false
  }
}

const ncrFiltreDegisti = () => {
  ncrSayfa.value = 0
  ncrlarYukle()
}

const ncrFiltreTemizle = () => {
  ncrFiltre.q = ''
  ncrFiltre.durum = ''
  ncrSayfa.value = 0
  ncrlarYukle()
}

const ncrSayfaDegistir = (yeni) => {
  if (yeni < 0 || (ncrToplamSayfa.value && yeni >= ncrToplamSayfa.value)) return
  ncrSayfa.value = yeni
  ncrlarYukle()
}

watch(
  () => ncrFiltre.q,
  () => {
    if (ncrAramaZamanlayici) clearTimeout(ncrAramaZamanlayici)
    ncrAramaZamanlayici = setTimeout(() => {
      ncrSayfa.value = 0
      ncrlarYukle()
    }, 350)
  }
)

/* ------------------------- NCR form ------------------------- */
const ncrFormGorunur = ref(false)
const ncrKaydediliyor = ref(false)
const ncrFormHata = reactive({ baslik: '', genel: '' })

const bosNcrForm = () => ({
  id: null,
  baslik: '',
  aciklama: '',
  kaynak: 'URETIM',
  uretimEmriId: null,
  urunId: null,
  cariId: null,
  kokNeden: '',
  duzelticiFaaliyet: '',
  onleyiciFaaliyet: '',
  sorumluKullaniciId: null,
  hedefTarih: null
})
const ncrForm = reactive(bosNcrForm())

const ncrHatalariTemizle = () => {
  ncrFormHata.baslik = ''
  ncrFormHata.genel = ''
}

const ncrYeniAc = () => {
  Object.assign(ncrForm, bosNcrForm())
  ncrHatalariTemizle()
  ncrFormGorunur.value = true
  kullanicilariYukle()
}

const ncrFormuDoldur = (kaynak) => {
  Object.assign(ncrForm, bosNcrForm(), {
    id: kaynak.id,
    baslik: kaynak.baslik || '',
    aciklama: kaynak.aciklama || '',
    kaynak: kaynak.kaynak || 'URETIM',
    uretimEmriId: kaynak.uretimEmriId ?? null,
    urunId: kaynak.urunId ?? null,
    cariId: kaynak.cariId ?? null,
    kokNeden: kaynak.kokNeden || '',
    duzelticiFaaliyet: kaynak.duzelticiFaaliyet || '',
    onleyiciFaaliyet: kaynak.onleyiciFaaliyet || '',
    sorumluKullaniciId: kaynak.sorumluKullaniciId ?? null,
    hedefTarih: tariheCevir(kaynak.hedefTarih)
  })
  ncrHatalariTemizle()
  ncrFormGorunur.value = true
  kullanicilariYukle()
}

const ncrDuzenleAc = async (ncr) => {
  if (!ncr?.id) return
  try {
    const res = await kaliteAPI.ncr(ncr.id)
    const veri = res?.data || {}
    const kaynak = veri.ncr || veri
    ncrFormuDoldur(kaynak)
  } catch (e) {
    toastBildirim.hata(hataMetni(e, t('kalite.ncrDetayHata')))
  }
}

const ncrKaydet = async () => {
  if (ncrKaydediliyor.value) return
  ncrFormHata.baslik = bosMetin(ncrForm.baslik) ? '' : t('kalite.ncrBaslikZorunlu')
  ncrFormHata.genel = ''
  if (ncrFormHata.baslik) return

  const govde = {
    baslik: bosMetin(ncrForm.baslik),
    aciklama: bosMetin(ncrForm.aciklama) || null,
    kaynak: ncrForm.kaynak || 'URETIM',
    uretimEmriId: sayiVeyaNull(ncrForm.uretimEmriId),
    urunId: sayiVeyaNull(ncrForm.urunId),
    cariId: sayiVeyaNull(ncrForm.cariId),
    kokNeden: bosMetin(ncrForm.kokNeden) || null,
    duzelticiFaaliyet: bosMetin(ncrForm.duzelticiFaaliyet) || null,
    onleyiciFaaliyet: bosMetin(ncrForm.onleyiciFaaliyet) || null,
    sorumluKullaniciId: sayiVeyaNull(ncrForm.sorumluKullaniciId),
    hedefTarih: tarihParam(ncrForm.hedefTarih)
  }

  ncrKaydediliyor.value = true
  try {
    const duzenleme = Boolean(ncrForm.id)
    if (duzenleme) {
      await kaliteAPI.ncrGuncelle(ncrForm.id, govde)
    } else {
      await kaliteAPI.ncrOlustur(govde)
    }
    ncrFormGorunur.value = false
    toastBildirim.basarili(t(duzenleme ? 'kalite.ncrGuncellendi' : 'kalite.ncrOlusturuldu'))
    await Promise.allSettled([ncrlarYukle(), ozetYukle()])
    if (duzenleme && ncrDetay.gorunur && ncrDetay.ncr?.id === ncrForm.id) ncrDetayAc(ncrForm.id)
  } catch (e) {
    ncrFormHata.genel = hataMetni(e, t('kalite.ncrKaydetHata'))
  } finally {
    ncrKaydediliyor.value = false
  }
}

/* ------------------------- NCR detay + durum ------------------------- */
const ncrDetay = reactive({ gorunur: false, yukleniyor: false, hata: '', ncr: null })
const seciliNcrId = ref(null)

const ncrDetayAc = async (id) => {
  seciliNcrId.value = id
  ncrDetay.gorunur = true
  ncrDetay.yukleniyor = true
  ncrDetay.hata = ''
  ncrDetay.ncr = null
  try {
    const res = await kaliteAPI.ncr(id)
    const veri = res?.data || {}
    ncrDetay.ncr = veri.ncr || veri
  } catch (e) {
    ncrDetay.hata = hataMetni(e, t('kalite.ncrDetayHata'))
  } finally {
    ncrDetay.yukleniyor = false
  }
}

const ncrDetayYenile = () => {
  if (seciliNcrId.value != null) ncrDetayAc(seciliNcrId.value)
}

const ncrGecisleri = (durum) => {
  const iptal = {
    durum: 'IPTAL',
    labelKey: 'kalite.aksiyonIptal',
    icon: 'pi pi-ban',
    tehlikeli: true,
    onay: true,
    onayKey: 'kalite.aksiyonIptalOnay'
  }
  const sozluk = {
    ACIK: [
      { durum: 'INCELEME', labelKey: 'kalite.aksiyonIncelemeyeAl', icon: 'pi pi-search', onay: false },
      iptal
    ],
    INCELEME: [
      { durum: 'DUZELTME', labelKey: 'kalite.aksiyonDuzeltmeyeAl', icon: 'pi pi-wrench', onay: false },
      iptal
    ],
    DUZELTME: [
      {
        durum: 'KAPALI',
        labelKey: 'kalite.aksiyonKapat',
        icon: 'pi pi-check-circle',
        onay: true,
        onayKey: 'kalite.aksiyonKapatOnay'
      },
      iptal
    ]
  }
  return sozluk[durum] || []
}

const ncrDurumAksiyon = (ncr, gecis) => {
  const uygula = async () => {
    let res
    try {
      res = await kaliteAPI.ncrDurumGuncelle(ncr.id, { durum: gecis.durum })
    } catch (e) {
      throw new Error(hataMetni(e, t('kalite.ncrDurumAksiyonHata')))
    }
    const veri = res?.data
    if (veri && typeof veri === 'object') {
      ncrDetay.ncr = veri.ncr || veri
    } else if (ncrDetay.ncr) {
      ncrDetay.ncr = { ...ncrDetay.ncr, durum: gecis.durum }
    }
    toastBildirim.basarili(t('kalite.ncrDurumGuncellendi'))
    await Promise.allSettled([ncrlarYukle(), ozetYukle()])
  }
  if (gecis.onay) {
    onayAc({
      baslik: t('kalite.onayBaslik'),
      mesaj: t(gecis.onayKey),
      onayLabel: t(gecis.labelKey),
      tehlikeli: gecis.tehlikeli === true,
      islem: uygula
    })
    return
  }
  uygula().catch((e) => toastBildirim.hata(e?.message || t('kalite.ncrDurumAksiyonHata')))
}

onMounted(() => {
  ozetYukle()
  planlarYukle()
  tumPlanlariYukle()
})

onUnmounted(() => {
  if (planAramaZamanlayici) clearTimeout(planAramaZamanlayici)
  if (ncrAramaZamanlayici) clearTimeout(ncrAramaZamanlayici)
})
</script>

<style scoped>
.kl-sayfa {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
  min-width: 0;
}
.kl-sekmeler {
  display: flex;
  gap: var(--space-1);
  border-bottom: 1px solid var(--border);
  overflow-x: auto;
}
.kl-sekme {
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
.kl-sekme:hover {
  color: var(--text-primary);
}
.kl-sekme--aktif {
  color: var(--accent-text);
  border-bottom-color: var(--accent);
  font-weight: var(--weight-semibold);
}
.kl-sekme:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.kl-panel {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  min-width: 0;
}
.kl-kpi-grid {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: var(--space-3);
}
.kl-filtreler {
  display: grid;
  gap: var(--space-3);
  align-items: end;
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
}
.kl-filtreler--tek {
  grid-template-columns: minmax(220px, 420px) auto;
}
.kl-filtreler--iki {
  grid-template-columns: minmax(180px, 1fr) minmax(160px, 220px) auto;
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
.kl-hata {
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
.kl-hata span {
  flex: 1 1 200px;
  min-width: 0;
  overflow-wrap: anywhere;
}
.kl-iskelet {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.kl-liste {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.kl-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
  min-width: 0;
}
.kl-kart-ust {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.kl-kart-baslik {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
}
.kl-no {
  font-size: var(--font-xs);
  font-weight: var(--weight-bold);
  color: var(--accent-text);
  font-variant-numeric: tabular-nums;
}
.kl-ad {
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.kl-aciklama {
  margin: 0;
  font-size: var(--font-sm);
  line-height: 1.5;
  color: var(--text-secondary);
  overflow-wrap: anywhere;
}
.kl-etiketler {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  flex-wrap: wrap;
}
.kl-kart-meta {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-wrap: wrap;
  font-size: var(--font-xs);
  color: var(--text-secondary);
}
.kl-meta {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  min-width: 0;
  overflow-wrap: anywhere;
}
.kl-meta i {
  color: var(--text-muted);
}
.kl-kart-aksiyonlar {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
  padding-top: var(--space-2);
  border-top: 1px solid var(--border);
}
.kl-sayfalama {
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
.kl-tablo-alan {
  overflow-x: auto;
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
}
.kl-tablo {
  width: 100%;
  border-collapse: collapse;
  font-size: var(--font-sm);
}
.kl-tablo th,
.kl-tablo td {
  padding: var(--space-2) var(--space-3);
  border-bottom: 1px solid var(--border);
  text-align: left;
  vertical-align: top;
}
.kl-tablo tbody tr:last-child > td {
  border-bottom: 0;
}
.kl-tablo thead th {
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  color: var(--text-muted);
  white-space: nowrap;
}
.kl-hucre-ana {
  display: block;
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.kl-hucre-alt {
  display: block;
  font-size: var(--font-xs);
  color: var(--text-muted);
  overflow-wrap: anywhere;
}
.kl-sayi {
  text-align: right;
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}
.kl-durum {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-4);
  color: var(--text-secondary);
  font-size: var(--font-sm);
}
.kl-detay-ust {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.kl-durum-aksiyonlar {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
}
.kl-bolum-baslik {
  margin: var(--space-3) 0 0;
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.kl-detay-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-3);
  margin: 0;
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
}
.kl-detay-alan {
  min-width: 0;
}
.kl-detay-alan--genis {
  grid-column: 1 / -1;
}
.kl-detay-alan dt {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.kl-detay-alan dd {
  margin: var(--space-1) 0 0;
  font-size: var(--font-sm);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.kl-detay-icerik {
  white-space: pre-wrap;
  line-height: 1.5;
}
.kl-not {
  margin: 0;
  padding: var(--space-2) var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: var(--bg-secondary);
  color: var(--text-muted);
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
.kl-fieldset {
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
.kl-legend {
  padding: 0 var(--space-1);
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
}
.kl-nokta-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  padding: var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: var(--bg-card);
  min-width: 0;
}
.kl-nokta-ust {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-2);
}
.kl-nokta-baslik {
  font-size: var(--font-sm);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
}
.kl-nokta-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: var(--space-2) var(--space-3);
}
.kl-nokta-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
}
.kl-nokta-alan--genis {
  grid-column: span 2;
}
.kl-nokta-alan--zorunlu {
  align-items: flex-start;
}
@media (max-width: 1200px) {
  .kl-kpi-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}
@media (max-width: 900px) {
  .kl-nokta-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .kl-filtreler--iki {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
@media (max-width: 640px) {
  .kl-kpi-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .kl-filtreler--tek,
  .kl-filtreler--iki {
    grid-template-columns: 1fr;
  }
  .kl-filtreler .filtre-alan--temizle {
    justify-self: start;
  }
  .form-iki-kolon,
  .kl-detay-grid,
  .kl-nokta-grid {
    grid-template-columns: 1fr;
  }
  .kl-nokta-alan--genis {
    grid-column: auto;
  }
  .kl-kart-aksiyonlar :deep(.p-button),
  .kl-durum-aksiyonlar :deep(.p-button) {
    min-height: var(--dokunma-hedef);
  }
}
@media (prefers-reduced-motion: reduce) {
  .kl-sekme {
    transition: none;
  }
}
</style>
