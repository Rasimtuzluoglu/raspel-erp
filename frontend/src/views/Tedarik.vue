<template>
  <div class="td-sayfa">
    <PageHeader
      :title="t('tedarik.title')"
      :description="t('tedarik.subtitle')"
      icon="pi pi-cart-plus"
    />

    <!-- Sekmeler -->
    <div
      class="td-sekmeler"
      role="tablist"
      :aria-label="t('tedarik.title')"
    >
      <button
        v-for="sekme in sekmeler"
        :id="`tedarik-tab-${sekme.id}`"
        :key="sekme.id"
        type="button"
        role="tab"
        class="td-sekme"
        :class="{ 'td-sekme--aktif': aktifSekme === sekme.id }"
        :aria-selected="aktifSekme === sekme.id ? 'true' : 'false'"
        :aria-controls="`tedarik-panel-${sekme.id}`"
        :tabindex="aktifSekme === sekme.id ? 0 : -1"
        :data-test="`tedarik-tab-${sekme.id}`"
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

    <!-- ================= RFQ ================= -->
    <section
      v-if="aktifSekme === 'rfq'"
      id="tedarik-panel-rfq"
      class="td-panel"
      role="tabpanel"
      aria-labelledby="tedarik-tab-rfq"
    >
      <div
        v-if="rfqOzetHata"
        class="td-hata"
        role="alert"
        data-test="rfq-ozet-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ rfqOzetHata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="rfqOzetYukle"
        />
      </div>
      <div
        v-else-if="rfqOzetYukleniyor && !rfqOzet"
        class="td-kpi-grid"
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
        class="td-kpi-grid"
        data-test="rfq-kpi"
      >
        <KpiKart
          :baslik="t('tedarik.rfqKpiTaslak')"
          :deger="rfqOzet?.taslak ?? 0"
          icon="pi pi-file-edit"
          ton="notr"
          :para-birimi="false"
          data-test="kpi-rfq-taslak"
        />
        <KpiKart
          :baslik="t('tedarik.rfqKpiTeklifToplaniyor')"
          :deger="rfqOzet?.teklifToplaniyor ?? 0"
          icon="pi pi-send"
          ton="bilgi"
          :para-birimi="false"
          data-test="kpi-rfq-teklif"
        />
        <KpiKart
          :baslik="t('tedarik.rfqKpiDegerlendirme')"
          :deger="rfqOzet?.degerlendirme ?? 0"
          icon="pi pi-list-check"
          ton="uyari"
          :para-birimi="false"
          data-test="kpi-rfq-degerlendirme"
        />
        <KpiKart
          :baslik="t('tedarik.rfqKpiSipariseDonustu')"
          :deger="rfqOzet?.sipariseDonustu ?? 0"
          icon="pi pi-shopping-cart"
          ton="basari"
          :para-birimi="false"
          data-test="kpi-rfq-siparis"
        />
      </div>

      <div class="td-arac-cubugu">
        <Button
          v-if="yazabilir"
          :label="t('tedarik.rfqYeni')"
          icon="pi pi-plus"
          data-test="rfq-yeni"
          @click="rfqYeniAc"
        />
      </div>

      <div class="td-filtreler">
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="rfq-filtre-arama"
          >{{ t('tedarik.filtreAra') }}</label>
          <span class="filtre-girdi">
            <i
              class="pi pi-search"
              aria-hidden="true"
            />
            <InputText
              id="rfq-filtre-arama"
              v-model="rfqFiltre.q"
              class="w-full"
              :placeholder="t('tedarik.rfqKalemAciklama')"
              data-test="rfq-filtre-arama"
            />
          </span>
        </div>
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="rfq-filtre-durum"
          >{{ t('tedarik.filtreDurum') }}</label>
          <Select
            v-model="rfqFiltre.durum"
            input-id="rfq-filtre-durum"
            :aria-label="t('tedarik.filtreDurum')"
            :options="rfqDurumFiltreSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            data-test="rfq-filtre-durum"
            @change="rfqFiltreDegisti"
          />
        </div>
        <div class="filtre-alan filtre-alan--temizle">
          <Button
            :label="t('tedarik.filtreTemizle')"
            icon="pi pi-filter-slash"
            text
            size="small"
            data-test="rfq-filtre-temizle"
            @click="rfqFiltreTemizle"
          />
        </div>
      </div>

      <div
        v-if="rfqHata"
        class="td-hata"
        role="alert"
        data-test="rfq-liste-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ rfqHata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="rfqListeYukle"
        />
      </div>

      <div
        v-else-if="rfqYukleniyor && !rfqListe.length"
        class="td-iskelet"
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
        v-else-if="!rfqListe.length"
        yuzey
        icon="pi pi-send"
        :message="t('tedarik.rfqListeBos')"
        :sub-message="t('tedarik.rfqListeBosAlt')"
        data-test="rfq-liste-bos"
      />

      <template v-else>
        <ul
          class="td-liste"
          data-test="rfq-listesi"
        >
          <li
            v-for="rfq in rfqListe"
            :key="rfq.id"
            class="td-kart"
            :data-test="`rfq-satir-${rfq.id}`"
          >
            <div class="td-kart-ust">
              <div class="td-kart-baslik">
                <span class="td-no">{{ rfq.rfqNo }}</span>
                <strong class="td-ad">{{ rfq.baslik }}</strong>
                <div class="td-etiketler">
                  <Tag
                    :value="rfqDurumEtiketi(rfq.durum)"
                    :severity="rfqDurumSeverity(rfq.durum)"
                  />
                </div>
              </div>
              <span
                v-if="rfq.enIyiToplam != null"
                class="td-tutar"
              >{{ formatPara(rfq.enIyiToplam, 'TRY') }}</span>
            </div>

            <div class="td-kart-meta">
              <span
                v-if="rfq.sonTeklifTarihi"
                class="td-meta"
              >
                <i
                  class="pi pi-calendar"
                  aria-hidden="true"
                />
                {{ t('tedarik.rfqSonTeklif') }}: {{ formatTarihSaat(rfq.sonTeklifTarihi) }}
              </span>
              <span class="td-meta">
                <i
                  class="pi pi-users"
                  aria-hidden="true"
                />
                {{ t('tedarik.rfqTedarikciSayisi') }}: {{ rfq.tedarikciSayisi ?? 0 }}
              </span>
              <span class="td-meta">
                <i
                  class="pi pi-file-edit"
                  aria-hidden="true"
                />
                {{ t('tedarik.rfqTeklifSayisi') }}: {{ rfq.teklifSayisi ?? 0 }}
              </span>
            </div>

            <div class="td-kart-aksiyonlar">
              <Button
                :label="t('tedarik.rfqAksiyonDetay')"
                icon="pi pi-eye"
                size="small"
                outlined
                :data-test="`rfq-detay-${rfq.id}`"
                @click="rfqDetayAc(rfq.id)"
              />
              <Button
                v-if="yazabilir && rfq.durum === 'TASLAK'"
                :label="t('tedarik.rfqAksiyonDuzenle')"
                icon="pi pi-pencil"
                size="small"
                outlined
                :data-test="`rfq-duzenle-${rfq.id}`"
                @click="rfqDuzenleAc(rfq)"
              />
              <Button
                v-if="yazabilir && rfqGonderilebilir(rfq)"
                :label="t('tedarik.rfqAksiyonGonder')"
                icon="pi pi-send"
                size="small"
                :data-test="`rfq-gonder-${rfq.id}`"
                @click="rfqGonderOnayAc(rfq)"
              />
              <Button
                v-if="yazabilir && rfqIptalEdilebilir(rfq)"
                :label="t('tedarik.rfqAksiyonIptal')"
                icon="pi pi-ban"
                size="small"
                severity="warn"
                outlined
                :data-test="`rfq-iptal-${rfq.id}`"
                @click="rfqIptalOnayAc(rfq)"
              />
              <Button
                v-if="yazabilir && rfq.durum === 'TASLAK'"
                :label="t('tedarik.rfqAksiyonSil')"
                icon="pi pi-trash"
                size="small"
                severity="danger"
                outlined
                :data-test="`rfq-sil-${rfq.id}`"
                @click="rfqSilOnayAc(rfq)"
              />
            </div>
          </li>
        </ul>

        <div
          v-if="rfqToplamSayfa > 1"
          class="td-sayfalama"
          data-test="rfq-sayfalama"
        >
          <Button
            icon="pi pi-chevron-left"
            :aria-label="t('tedarik.sayfaOnceki')"
            outlined
            size="small"
            :disabled="rfqSayfa <= 0"
            data-test="rfq-sayfa-onceki"
            @click="rfqSayfaDegistir(rfqSayfa - 1)"
          />
          <span class="sayfa-bilgi">
            {{ t('tedarik.sayfaBilgi', { sayfa: rfqSayfa + 1, toplam: rfqToplamSayfa }) }}
          </span>
          <Button
            icon="pi pi-chevron-right"
            :aria-label="t('tedarik.sayfaSonraki')"
            outlined
            size="small"
            :disabled="rfqSayfa + 1 >= rfqToplamSayfa"
            data-test="rfq-sayfa-sonraki"
            @click="rfqSayfaDegistir(rfqSayfa + 1)"
          />
        </div>
      </template>
    </section>

    <!-- ================= CERCEVE ANLASMALAR ================= -->
    <section
      v-else-if="aktifSekme === 'cerceve'"
      id="tedarik-panel-cerceve"
      class="td-panel"
      role="tabpanel"
      aria-labelledby="tedarik-tab-cerceve"
    >
      <div class="td-arac-cubugu">
        <Button
          v-if="yazabilir"
          :label="t('tedarik.cerceveYeni')"
          icon="pi pi-plus"
          data-test="cerceve-yeni"
          @click="cerceveYeniAc"
        />
      </div>

      <div class="td-filtreler">
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="cerceve-filtre-arama"
          >{{ t('tedarik.filtreAra') }}</label>
          <span class="filtre-girdi">
            <i
              class="pi pi-search"
              aria-hidden="true"
            />
            <InputText
              id="cerceve-filtre-arama"
              v-model="cerceveFiltre.q"
              class="w-full"
              :placeholder="t('tedarik.cerceveBaslik')"
              data-test="cerceve-filtre-arama"
            />
          </span>
        </div>
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="cerceve-filtre-durum"
          >{{ t('tedarik.filtreDurum') }}</label>
          <Select
            v-model="cerceveFiltre.durum"
            input-id="cerceve-filtre-durum"
            :aria-label="t('tedarik.filtreDurum')"
            :options="cerceveDurumFiltreSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            data-test="cerceve-filtre-durum"
            @change="cerceveFiltreDegisti"
          />
        </div>
        <div class="filtre-alan filtre-alan--temizle">
          <Button
            :label="t('tedarik.filtreTemizle')"
            icon="pi pi-filter-slash"
            text
            size="small"
            data-test="cerceve-filtre-temizle"
            @click="cerceveFiltreTemizle"
          />
        </div>
      </div>

      <div
        v-if="cerceveHata"
        class="td-hata"
        role="alert"
        data-test="cerceve-liste-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ cerceveHata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="cerceveListeYukle"
        />
      </div>

      <div
        v-else-if="cerceveYukleniyor && !cerceveListe.length"
        class="td-iskelet"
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
        v-else-if="!cerceveListe.length"
        yuzey
        icon="pi pi-file-edit"
        :message="t('tedarik.cerceveListeBos')"
        :sub-message="t('tedarik.cerceveListeBosAlt')"
        data-test="cerceve-liste-bos"
      />

      <template v-else>
        <ul
          class="td-liste"
          data-test="cerceve-listesi"
        >
          <li
            v-for="anlasma in cerceveListe"
            :key="anlasma.id"
            class="td-kart"
            :data-test="`cerceve-satir-${anlasma.id}`"
          >
            <div class="td-kart-ust">
              <div class="td-kart-baslik">
                <span class="td-no">{{ anlasma.anlasmaNo }}</span>
                <strong class="td-ad">{{ anlasma.baslik }}</strong>
                <div class="td-etiketler">
                  <Tag
                    :value="cerceveDurumEtiketi(anlasma.durum)"
                    :severity="cerceveDurumSeverity(anlasma.durum)"
                  />
                </div>
              </div>
              <div class="td-tutar-grup">
                <span class="td-tutar">{{ formatPara(anlasma.limitTutar, anlasma.paraBirimi || 'TRY') }}</span>
                <span class="td-tutar-alt">
                  {{ t('tedarik.cerceveKullanilanTutar') }}: {{ formatPara(anlasma.kullanilanTutar ?? 0, anlasma.paraBirimi || 'TRY') }}
                </span>
              </div>
            </div>

            <div class="td-kart-meta">
              <span class="td-meta">
                <i
                  class="pi pi-users"
                  aria-hidden="true"
                />
                {{ anlasma.cariAd || '-' }}
              </span>
              <span class="td-meta">
                <i
                  class="pi pi-calendar"
                  aria-hidden="true"
                />
                {{ t('tedarik.cerceveTarihAraligi', { baslangic: formatTarih(anlasma.baslangicTarihi), bitis: formatTarih(anlasma.bitisTarihi) }) }}
              </span>
              <span class="td-meta">
                <i
                  class="pi pi-box"
                  aria-hidden="true"
                />
                {{ t('tedarik.cerceveKalemSayisi', { sayi: anlasma.kalemSayisi ?? 0 }) }}
              </span>
            </div>

            <div class="td-kart-aksiyonlar">
              <Button
                :label="t('tedarik.cerceveAksiyonDetay')"
                icon="pi pi-eye"
                size="small"
                outlined
                :data-test="`cerceve-detay-${anlasma.id}`"
                @click="cerceveDetayAc(anlasma.id)"
              />
              <Button
                v-if="yazabilir && anlasma.durum !== 'IPTAL'"
                :label="t('tedarik.cerceveAksiyonDuzenle')"
                icon="pi pi-pencil"
                size="small"
                outlined
                :data-test="`cerceve-duzenle-${anlasma.id}`"
                @click="cerceveDuzenleAc(anlasma)"
              />
              <Button
                v-if="yazabilir && anlasma.durum === 'AKTIF'"
                :label="t('tedarik.cerceveAksiyonIptal')"
                icon="pi pi-ban"
                size="small"
                severity="warn"
                outlined
                :data-test="`cerceve-iptal-${anlasma.id}`"
                @click="cerceveIptalOnayAc(anlasma)"
              />
              <Button
                v-if="yazabilir"
                :label="t('tedarik.cerceveAksiyonSil')"
                icon="pi pi-trash"
                size="small"
                severity="danger"
                outlined
                :data-test="`cerceve-sil-${anlasma.id}`"
                @click="cerceveSilOnayAc(anlasma)"
              />
            </div>
          </li>
        </ul>

        <div
          v-if="cerceveToplamSayfa > 1"
          class="td-sayfalama"
          data-test="cerceve-sayfalama"
        >
          <Button
            icon="pi pi-chevron-left"
            :aria-label="t('tedarik.sayfaOnceki')"
            outlined
            size="small"
            :disabled="cerceveSayfa <= 0"
            data-test="cerceve-sayfa-onceki"
            @click="cerceveSayfaDegistir(cerceveSayfa - 1)"
          />
          <span class="sayfa-bilgi">
            {{ t('tedarik.sayfaBilgi', { sayfa: cerceveSayfa + 1, toplam: cerceveToplamSayfa }) }}
          </span>
          <Button
            icon="pi pi-chevron-right"
            :aria-label="t('tedarik.sayfaSonraki')"
            outlined
            size="small"
            :disabled="cerceveSayfa + 1 >= cerceveToplamSayfa"
            data-test="cerceve-sayfa-sonraki"
            @click="cerceveSayfaDegistir(cerceveSayfa + 1)"
          />
        </div>
      </template>
    </section>

    <!-- ================= 3'LU ESLESTIRME ================= -->
    <section
      v-else-if="aktifSekme === 'eslesme'"
      id="tedarik-panel-eslesme"
      class="td-panel"
      role="tabpanel"
      aria-labelledby="tedarik-tab-eslesme"
    >
      <div
        v-if="eslesmeOzetHata"
        class="td-hata"
        role="alert"
        data-test="eslesme-ozet-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ eslesmeOzetHata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="eslesmeOzetYukle"
        />
      </div>
      <div
        v-else-if="eslesmeOzetYukleniyor && !eslesmeOzet"
        class="td-kpi-grid"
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
        class="td-kpi-grid"
        data-test="eslesme-kpi"
      >
        <KpiKart
          :baslik="t('tedarik.eslesmeKpiBekliyor')"
          :deger="eslesmeOzet?.bekliyor ?? 0"
          icon="pi pi-clock"
          ton="bilgi"
          :para-birimi="false"
          data-test="kpi-eslesme-bekliyor"
        />
        <KpiKart
          :baslik="t('tedarik.eslesmeKpiKismi')"
          :deger="eslesmeOzet?.kismi ?? 0"
          icon="pi pi-hourglass"
          ton="uyari"
          :para-birimi="false"
          data-test="kpi-eslesme-kismi"
        />
        <KpiKart
          :baslik="t('tedarik.eslesmeKpiEslesti')"
          :deger="eslesmeOzet?.eslesti ?? 0"
          icon="pi pi-check-circle"
          ton="basari"
          :para-birimi="false"
          data-test="kpi-eslesme-eslesti"
        />
        <KpiKart
          :baslik="t('tedarik.eslesmeKpiFarkli')"
          :deger="eslesmeOzet?.farkli ?? 0"
          icon="pi pi-exclamation-triangle"
          ton="tehlike"
          :para-birimi="false"
          data-test="kpi-eslesme-farkli"
        />
      </div>

      <div class="td-filtreler">
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="eslesme-filtre-arama"
          >{{ t('tedarik.filtreAra') }}</label>
          <span class="filtre-girdi">
            <i
              class="pi pi-search"
              aria-hidden="true"
            />
            <InputText
              id="eslesme-filtre-arama"
              v-model="eslesmeFiltre.q"
              class="w-full"
              :placeholder="t('tedarik.eslesmeSiparisNo')"
              data-test="eslesme-filtre-arama"
            />
          </span>
        </div>
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="eslesme-filtre-durum"
          >{{ t('tedarik.filtreDurum') }}</label>
          <Select
            v-model="eslesmeFiltre.durum"
            input-id="eslesme-filtre-durum"
            :aria-label="t('tedarik.filtreDurum')"
            :options="eslesmeDurumFiltreSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            data-test="eslesme-filtre-durum"
            @change="eslesmeFiltreDegisti"
          />
        </div>
        <div class="filtre-alan filtre-alan--temizle">
          <Button
            :label="t('tedarik.filtreTemizle')"
            icon="pi pi-filter-slash"
            text
            size="small"
            data-test="eslesme-filtre-temizle"
            @click="eslesmeFiltreTemizle"
          />
        </div>
      </div>

      <div
        v-if="eslesmeHata"
        class="td-hata"
        role="alert"
        data-test="eslesme-liste-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ eslesmeHata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="eslesmeListeYukle"
        />
      </div>

      <div
        v-else-if="eslesmeYukleniyor && !eslesmeListe.length"
        class="td-iskelet"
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
        v-else-if="!eslesmeListe.length"
        yuzey
        icon="pi pi-list-check"
        :message="t('tedarik.eslesmeListeBos')"
        :sub-message="t('tedarik.eslesmeListeBosAlt')"
        data-test="eslesme-liste-bos"
      />

      <template v-else>
        <div class="td-tablo-alan">
          <table
            class="td-tablo"
            data-test="eslesme-liste"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('tedarik.eslesmeSiparisNo') }}
                </th>
                <th scope="col">
                  {{ t('tedarik.eslesmeTedarikci') }}
                </th>
                <th scope="col">
                  {{ t('tedarik.eslesmeSiparisTutar') }}
                </th>
                <th scope="col">
                  {{ t('tedarik.eslesmeTeslimTutar') }}
                </th>
                <th scope="col">
                  {{ t('tedarik.eslesmeFaturaTutar') }}
                </th>
                <th scope="col">
                  {{ t('tedarik.eslesmeFark') }}
                </th>
                <th scope="col">
                  {{ t('tedarik.eslesmeDurum') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <template
                v-for="satir in eslesmeListe"
                :key="satir.siparisId"
              >
                <tr :data-test="`eslesme-satir-${satir.siparisId}`">
                  <td>
                    <strong>{{ satir.siparisNo }}</strong>
                    <span
                      v-if="satir.siparisTarihi"
                      class="td-hucre-alt"
                    >{{ formatTarih(satir.siparisTarihi) }}</span>
                  </td>
                  <td>{{ satir.cariAd || '-' }}</td>
                  <td class="td-sayi">
                    {{ formatPara(satir.siparisTutar, 'TRY') }}
                  </td>
                  <td class="td-sayi">
                    {{ formatPara(satir.teslimTutar ?? 0, 'TRY') }}
                    <span
                      v-if="satir.teslimDurumu"
                      class="td-hucre-alt"
                    >{{ teslimDurumuEtiketi(satir.teslimDurumu) }}</span>
                  </td>
                  <td class="td-sayi">
                    {{ formatPara(satir.faturaTutar ?? 0, 'TRY') }}
                    <span class="td-hucre-alt">
                      {{ t('tedarik.eslesmeFaturaSayisi') }}: {{ satir.faturaSayisi ?? 0 }}
                    </span>
                    <Button
                      v-if="(satir.faturalar || []).length"
                      :label="acikFaturaId === satir.siparisId ? t('tedarik.eslesmeFaturaGizle') : t('tedarik.eslesmeFaturaGoster')"
                      icon="pi pi-file"
                      size="small"
                      text
                      :aria-expanded="acikFaturaId === satir.siparisId ? 'true' : 'false'"
                      :data-test="`eslesme-fatura-${satir.siparisId}`"
                      @click="faturaGoster(satir.siparisId)"
                    />
                  </td>
                  <td
                    class="td-sayi"
                    :class="farkSinifi(satir.fark)"
                    :data-test="`eslesme-fark-${satir.siparisId}`"
                  >
                    {{ formatPara(satir.fark ?? 0, 'TRY') }}
                  </td>
                  <td>
                    <Tag
                      :value="eslesmeDurumEtiketi(satir.durum)"
                      :severity="eslesmeDurumSeverity(satir.durum)"
                    />
                  </td>
                </tr>
                <tr
                  v-if="acikFaturaId === satir.siparisId"
                  class="td-fatura-satir"
                  :data-test="`eslesme-fatura-detay-${satir.siparisId}`"
                >
                  <td colspan="7">
                    <table class="td-tablo td-tablo--ic">
                      <thead>
                        <tr>
                          <th scope="col">
                            {{ t('tedarik.eslesmeFaturaNo') }}
                          </th>
                          <th scope="col">
                            {{ t('tedarik.tarih') }}
                          </th>
                          <th scope="col">
                            {{ t('tedarik.eslesmeTutar') }}
                          </th>
                        </tr>
                      </thead>
                      <tbody>
                        <tr
                          v-for="fatura in satir.faturalar || []"
                          :key="fatura.id"
                        >
                          <td>{{ fatura.faturaNumarasi || '-' }}</td>
                          <td>{{ formatTarih(fatura.tarih) }}</td>
                          <td class="td-sayi">
                            {{ formatPara(fatura.genelToplam, 'TRY') }}
                          </td>
                        </tr>
                        <tr v-if="!(satir.faturalar || []).length">
                          <td colspan="3">
                            {{ t('tedarik.eslesmeFaturaYok') }}
                          </td>
                        </tr>
                      </tbody>
                    </table>
                  </td>
                </tr>
              </template>
            </tbody>
          </table>
        </div>

        <div
          v-if="eslesmeToplamSayfa > 1"
          class="td-sayfalama"
          data-test="eslesme-sayfalama"
        >
          <Button
            icon="pi pi-chevron-left"
            :aria-label="t('tedarik.sayfaOnceki')"
            outlined
            size="small"
            :disabled="eslesmeSayfa <= 0"
            data-test="eslesme-sayfa-onceki"
            @click="eslesmeSayfaDegistir(eslesmeSayfa - 1)"
          />
          <span class="sayfa-bilgi">
            {{ t('tedarik.sayfaBilgi', { sayfa: eslesmeSayfa + 1, toplam: eslesmeToplamSayfa }) }}
          </span>
          <Button
            icon="pi pi-chevron-right"
            :aria-label="t('tedarik.sayfaSonraki')"
            outlined
            size="small"
            :disabled="eslesmeSayfa + 1 >= eslesmeToplamSayfa"
            data-test="eslesme-sayfa-sonraki"
            @click="eslesmeSayfaDegistir(eslesmeSayfa + 1)"
          />
        </div>
      </template>
    </section>

    <!-- ================= TEDARIKCI PUANLARI ================= -->
    <section
      v-else
      id="tedarik-panel-puanlar"
      class="td-panel"
      role="tabpanel"
      aria-labelledby="tedarik-tab-puanlar"
    >
      <div class="td-filtreler td-filtreler--tek">
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="puan-arama"
          >{{ t('tedarik.puanAra') }}</label>
          <span class="filtre-girdi">
            <i
              class="pi pi-search"
              aria-hidden="true"
            />
            <InputText
              id="puan-arama"
              v-model="puanArama"
              class="w-full"
              :placeholder="t('tedarik.puanAraPlaceholder')"
              data-test="puan-arama"
            />
          </span>
        </div>
      </div>

      <div
        v-if="tedarikciHata"
        class="td-hata"
        role="alert"
        data-test="puan-liste-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ tedarikciHata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="tedarikcileriYukle"
        />
      </div>

      <div
        v-else-if="tedarikciYukleniyor && !tedarikciListe.length"
        class="td-iskelet"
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
        v-else-if="!tedarikciListe.length"
        yuzey
        icon="pi pi-star"
        :message="t('tedarik.puanListeBos')"
        :sub-message="t('tedarik.puanListeBosAlt')"
        data-test="puan-liste-bos"
      />

      <ul
        v-else
        class="td-liste"
        data-test="puan-liste"
      >
        <li
          v-for="tedarikci in tedarikciListe"
          :key="tedarikci.cariId"
          class="td-kart"
          :data-test="`puan-satir-${tedarikci.cariId}`"
        >
          <div class="td-kart-ust">
            <div class="td-kart-baslik">
              <strong class="td-ad">{{ tedarikci.ad || '-' }}</strong>
              <div
                class="td-yildizlar"
                :aria-label="t('tedarik.puanYildiz', { puan: puanMetni(tedarikci.ortalamaPuan) })"
                role="img"
              >
                <i
                  v-for="n in 5"
                  :key="n"
                  :class="n <= yuvarlakPuan(tedarikci.ortalamaPuan) ? 'pi pi-star-fill' : 'pi pi-star'"
                  aria-hidden="true"
                />
                <span class="td-puan-deger">{{ puanMetni(tedarikci.ortalamaPuan) }} / 5</span>
              </div>
            </div>
            <Tag
              :value="`${t('tedarik.puanSayisi')}: ${tedarikci.puanSayisi ?? 0}`"
              severity="secondary"
            />
          </div>

          <div class="td-kart-meta">
            <span class="td-meta">
              <i
                class="pi pi-send"
                aria-hidden="true"
              />
              {{ t('tedarik.puanRfqSayisi') }}: {{ tedarikci.rfqSayisi ?? 0 }}
            </span>
            <span class="td-meta">
              <i
                class="pi pi-check-circle"
                aria-hidden="true"
              />
              {{ t('tedarik.puanKazanilan') }}: {{ tedarikci.kazanilanRfq ?? 0 }}
            </span>
            <span class="td-meta">
              <i
                class="pi pi-shopping-cart"
                aria-hidden="true"
              />
              {{ t('tedarik.puanSiparisSayisi') }}: {{ tedarikci.siparisSayisi ?? 0 }}
            </span>
          </div>

          <div class="td-kart-aksiyonlar">
            <Button
              v-if="yazabilir"
              :label="t('tedarik.puanVer')"
              icon="pi pi-star-fill"
              size="small"
              :data-test="`puan-ver-${tedarikci.cariId}`"
              @click="puanVerAc(tedarikci)"
            />
            <Button
              :label="t('tedarik.puanGecmis')"
              icon="pi pi-history"
              size="small"
              outlined
              :data-test="`puan-gecmis-${tedarikci.cariId}`"
              @click="puanGecmisAc(tedarikci)"
            />
          </div>
        </li>
      </ul>
    </section>

    <!-- ================= RFQ FORM DIALOG ================= -->
    <AppDialog
      v-model:visible="rfqFormGorunur"
      :header="rfqForm.id ? t('tedarik.rfqDuzenle') : t('tedarik.rfqYeni')"
      size="xl"
      data-test="rfq-form-dialog"
    >
      <form
        class="form-grid"
        novalidate
        data-test="rfq-form"
        @submit.prevent="rfqKaydet"
      >
        <FormField
          :label="t('tedarik.rfqBaslik')"
          :required="true"
          :error="rfqFormHata.baslik"
        >
          <template #default="{ id, hataId, hatali }">
            <InputText
              :id="id"
              v-model="rfqForm.baslik"
              class="w-full"
              :invalid="hatali"
              :aria-describedby="hatali ? hataId : undefined"
              data-test="rfq-baslik"
            />
          </template>
        </FormField>

        <FormField :label="t('tedarik.rfqAciklama')">
          <template #default="{ id }">
            <Textarea
              :id="id"
              v-model="rfqForm.aciklama"
              rows="2"
              class="w-full"
              data-test="rfq-aciklama"
            />
          </template>
        </FormField>

        <FormField
          :label="t('tedarik.rfqSonTeklifTarihi')"
          :required="true"
          :error="rfqFormHata.sonTeklifTarihi"
        >
          <template #default="{ id, hataId, hatali }">
            <DatePicker
              v-model="rfqForm.sonTeklifTarihi"
              :input-id="id"
              date-format="dd.mm.yy"
              show-time
              hour-format="24"
              :invalid="hatali"
              :aria-describedby="hatali ? hataId : undefined"
              :aria-label="t('tedarik.rfqSonTeklifTarihi')"
              class="w-full"
              data-test="rfq-son-teklif"
            />
          </template>
        </FormField>

        <fieldset class="td-fieldset">
          <legend class="td-legend">
            {{ t('tedarik.rfqKalemler') }}
          </legend>
          <div
            v-for="(kalem, i) in rfqForm.kalemler"
            :key="i"
            class="td-kalem-satir"
          >
            <InputText
              v-model="kalem.aciklama"
              class="w-full"
              :aria-label="t('tedarik.rfqKalemAciklama')"
              :placeholder="t('tedarik.rfqKalemAciklama')"
              :data-test="`rfq-kalem-aciklama-${i}`"
            />
            <InputNumber
              v-model="kalem.miktar"
              :aria-label="t('tedarik.rfqKalemMiktar')"
              :placeholder="t('tedarik.rfqKalemMiktar')"
              :min="0"
              :max-fraction-digits="3"
              :data-test="`rfq-kalem-miktar-${i}`"
            />
            <InputText
              v-model="kalem.birim"
              :aria-label="t('tedarik.rfqKalemBirim')"
              :placeholder="t('tedarik.rfqKalemBirim')"
              :data-test="`rfq-kalem-birim-${i}`"
            />
            <InputNumber
              v-model="kalem.hedefFiyat"
              :aria-label="t('tedarik.rfqKalemHedefFiyat')"
              :placeholder="t('tedarik.rfqKalemHedefFiyat')"
              :min="0"
              :max-fraction-digits="2"
              :data-test="`rfq-kalem-hedef-${i}`"
            />
            <Button
              type="button"
              icon="pi pi-trash"
              :aria-label="t('tedarik.rfqKalemSil')"
              size="small"
              text
              severity="danger"
              :disabled="rfqForm.kalemler.length <= 1"
              :data-test="`rfq-kalem-sil-${i}`"
              @click="rfqKalemSil(i)"
            />
          </div>
          <p
            v-if="rfqFormHata.kalemler"
            class="alan-hata"
            role="alert"
            data-test="rfq-kalem-hata"
          >
            {{ rfqFormHata.kalemler }}
          </p>
          <Button
            type="button"
            :label="t('tedarik.rfqKalemEkle')"
            icon="pi pi-plus"
            size="small"
            outlined
            data-test="rfq-kalem-ekle"
            @click="rfqKalemEkle"
          />
        </fieldset>

        <fieldset class="td-fieldset">
          <legend class="td-legend">
            {{ t('tedarik.rfqTedarikciler') }}
          </legend>
          <div class="td-cari-arama">
            <InputText
              v-model="cariArama"
              class="w-full"
              :placeholder="t('tedarik.rfqTedarikciAraPlaceholder')"
              :aria-label="t('tedarik.rfqTedarikciAra')"
              data-test="rfq-cari-arama"
              @keydown.enter.prevent="carileriAra()"
            />
            <Button
              type="button"
              :label="t('tedarik.rfqTedarikciAra')"
              icon="pi pi-search"
              size="small"
              outlined
              :loading="cariAraniyor"
              data-test="rfq-cari-ara"
              @click="carileriAra()"
            />
          </div>
          <ul
            v-if="cariSonuclari.length"
            class="td-cari-sonuc"
            data-test="rfq-cari-sonuclari"
          >
            <li
              v-for="cari in cariSonuclari"
              :key="cari.id"
              class="td-cari-satir"
            >
              <span class="td-cari-ad">{{ cari.ad || '-' }}</span>
              <Button
                type="button"
                :label="t('tedarik.rfqTedarikciEkle')"
                icon="pi pi-plus"
                size="small"
                text
                :disabled="rfqTedarikciSeciliMi(cari.id)"
                :data-test="`rfq-cari-ekle-${cari.id}`"
                @click="rfqTedarikciEkle(cari)"
              />
            </li>
          </ul>
          <p
            v-else-if="!cariAraniyor"
            class="td-bos-metin"
          >
            {{ t('tedarik.aramaSonucYok') }}
          </p>
          <div
            class="td-secili-listesi"
            data-test="rfq-secili-tedarikciler"
          >
            <span
              v-if="!rfqForm.tedarikciler.length"
              class="td-bos-metin"
            >{{ t('tedarik.rfqTedarikciSecilmedi') }}</span>
            <span
              v-for="secili in rfqForm.tedarikciler"
              :key="secili.cariId"
              class="td-cip"
            >
              <span>{{ secili.ad || '-' }}</span>
              <button
                type="button"
                class="td-cip-kaldir"
                :aria-label="t('tedarik.rfqTedarikciKaldir')"
                :data-test="`rfq-cari-kaldir-${secili.cariId}`"
                @click="rfqTedarikciKaldir(secili.cariId)"
              >
                <i
                  class="pi pi-times"
                  aria-hidden="true"
                />
              </button>
            </span>
          </div>
          <p
            v-if="rfqFormHata.tedarikciler"
            class="alan-hata"
            role="alert"
            data-test="rfq-tedarikci-hata"
          >
            {{ rfqFormHata.tedarikciler }}
          </p>
        </fieldset>

        <p
          v-if="rfqFormHata.genel"
          class="alan-hata"
          role="alert"
          data-test="rfq-form-hata"
        >
          {{ rfqFormHata.genel }}
        </p>
      </form>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="rfq-form-vazgec"
          @click="rfqFormGorunur = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="rfqKaydediliyor"
          data-test="rfq-kaydet"
          @click="rfqKaydet"
        />
      </template>
    </AppDialog>

    <!-- ================= RFQ DETAY DIALOG ================= -->
    <AppDialog
      v-model:visible="rfqDetay.gorunur"
      :header="rfqDetay.rfq?.baslik || t('tedarik.rfqDetayBaslik')"
      size="xl"
      data-test="rfq-detay-dialog"
    >
      <div
        v-if="rfqDetay.yukleniyor"
        class="td-durum"
        role="status"
        aria-live="polite"
      >
        <i
          class="pi pi-spin pi-spinner"
          aria-hidden="true"
        />
        <span>{{ t('tedarik.rfqDetayYukleniyor') }}</span>
      </div>
      <div
        v-else-if="rfqDetay.hata"
        class="td-hata"
        role="alert"
        data-test="rfq-detay-hata"
      >
        <span>{{ rfqDetay.hata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="rfqDetayYenile"
        />
      </div>
      <template v-else-if="rfqDetay.rfq">
        <div class="td-detay-ust">
          <div class="td-etiketler">
            <span class="td-no">{{ rfqDetay.rfq.rfqNo }}</span>
            <Tag
              :value="rfqDurumEtiketi(rfqDetay.rfq.durum)"
              :severity="rfqDurumSeverity(rfqDetay.rfq.durum)"
            />
          </div>
          <span
            v-if="rfqDetay.rfq.sonTeklifTarihi"
            class="td-meta"
          >
            <i
              class="pi pi-calendar"
              aria-hidden="true"
            />
            {{ t('tedarik.rfqSonTeklif') }}: {{ formatTarihSaat(rfqDetay.rfq.sonTeklifTarihi) }}
          </span>
        </div>

        <p
          v-if="rfqDetay.rfq.aciklama"
          class="td-detay-aciklama"
        >
          {{ rfqDetay.rfq.aciklama }}
        </p>

        <div
          v-if="rfqDetay.siparis"
          class="td-basari"
          role="status"
          data-test="rfq-siparis-basarili"
        >
          <i
            class="pi pi-check-circle"
            aria-hidden="true"
          />
          <span>{{ t('tedarik.rfqSipariseDonustuMesaj', { no: rfqDetay.siparis.siparisNo || '-' }) }}</span>
          <RouterLink
            to="/satinalma"
            class="td-link"
            data-test="rfq-satinalma-link"
          >
            {{ t('tedarik.rfqSatinalmaGit') }}
          </RouterLink>
        </div>

        <div class="td-detay-aksiyonlar">
          <Button
            v-if="yazabilir && sipariseDonusturulebilir"
            :label="t('tedarik.rfqSipariseDonustur')"
            icon="pi pi-shopping-cart"
            data-test="rfq-siparise-donustur"
            @click="rfqSipariseDonusturOnayAc"
          />
        </div>

        <!-- Kalemler -->
        <h3 class="td-bolum-baslik">
          {{ t('tedarik.rfqKalemTablosu') }}
        </h3>
        <div class="td-tablo-alan">
          <table
            class="td-tablo"
            data-test="rfq-kalem-tablosu"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('tedarik.rfqKalemAciklama') }}
                </th>
                <th scope="col">
                  {{ t('tedarik.rfqKalemMiktar') }}
                </th>
                <th scope="col">
                  {{ t('tedarik.rfqKalemBirim') }}
                </th>
                <th scope="col">
                  {{ t('tedarik.rfqKalemHedefFiyat') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="kalem in rfqDetay.kalemler"
                :key="kalem.id"
              >
                <td>{{ kalem.aciklama || '-' }}</td>
                <td>{{ formatSayi(kalem.miktar) }}</td>
                <td>{{ kalem.birim || '-' }}</td>
                <td class="td-sayi">
                  {{ kalem.hedefFiyat != null ? formatPara(kalem.hedefFiyat, 'TRY') : '-' }}
                </td>
              </tr>
              <tr v-if="!rfqDetay.kalemler.length">
                <td colspan="4">
                  {{ t('tedarik.cerceveKalemYok') }}
                </td>
              </tr>
            </tbody>
          </table>
        </div>

        <!-- Tedarikci linkleri -->
        <h3 class="td-bolum-baslik">
          {{ t('tedarik.rfqTedarikciLinkleri') }}
        </h3>
        <ul
          v-if="rfqDetay.tedarikciler.length"
          class="td-link-listesi"
          data-test="rfq-linkler"
        >
          <li
            v-for="td in rfqDetay.tedarikciler"
            :key="td.id"
            class="td-link-satir"
          >
            <div class="td-link-ust">
              <strong>{{ td.cariAd || '-' }}</strong>
              <Tag
                :value="tedarikciDurumEtiketi(td.durum)"
                :severity="tedarikciDurumSeverity(td.durum)"
              />
            </div>
            <div
              v-if="linkGosterilebilir(td) && teklifLinkUrl(td)"
              class="td-link-kutu"
            >
              <code class="td-link-url">{{ teklifLinkUrl(td) }}</code>
              <Button
                :label="t('tedarik.rfqKopyala')"
                icon="pi pi-copy"
                size="small"
                outlined
                :data-test="`rfq-link-kopyala-${td.id}`"
                @click="linkKopyala(td)"
              />
              <a
                :href="teklifLinkUrl(td)"
                target="_blank"
                rel="noopener noreferrer"
                class="td-link-ac"
                :data-test="`rfq-link-ac-${td.id}`"
              >
                <i
                  class="pi pi-external-link"
                  aria-hidden="true"
                />
                {{ t('tedarik.rfqLinkAc') }}
              </a>
            </div>
          </li>
        </ul>
        <p
          v-else
          class="td-bos-metin"
        >
          {{ t('tedarik.rfqTedarikciSecilmedi') }}
        </p>

        <!-- Teklif karsilastirma matrisi -->
        <h3 class="td-bolum-baslik">
          {{ t('tedarik.rfqKarsilastirma') }}
        </h3>
        <p
          v-if="!rfqDetay.teklifler.length"
          class="td-bos-metin"
          data-test="rfq-teklif-yok"
        >
          {{ t('tedarik.rfqTeklifYok') }}
        </p>
        <div
          v-else
          class="td-tablo-alan"
        >
          <table
            class="td-tablo td-matris"
            data-test="rfq-matris"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('tedarik.rfqKalemKolonu') }}
                </th>
                <th
                  v-for="teklif in rfqDetay.teklifler"
                  :key="teklif.id"
                  scope="col"
                  class="td-matris-teklif"
                >
                  <span class="td-matris-cari">{{ teklif.cariAd || '-' }}</span>
                  <span class="td-matris-para">{{ teklif.paraBirimi || 'TRY' }}</span>
                  <div class="td-etiketler">
                    <Tag
                      :value="teklifDurumEtiketi(teklif.durum)"
                      :severity="teklifDurumSeverity(teklif.durum)"
                    />
                  </div>
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="kalem in rfqDetay.kalemler"
                :key="kalem.id"
              >
                <th
                  scope="row"
                  class="td-matris-kalem"
                >
                  <span>{{ kalem.aciklama || '-' }}</span>
                  <span class="td-matris-miktar">{{ formatSayi(kalem.miktar) }} {{ kalem.birim || '' }}</span>
                </th>
                <td
                  v-for="teklif in rfqDetay.teklifler"
                  :key="teklif.id"
                  class="td-sayi td-matris-hucre"
                  :class="{ 'td-matris-en-iyi': enIyiMi(teklifKalemi(teklif, kalem.id), kalem.id) }"
                >
                  <template v-if="teklifKalemi(teklif, kalem.id)">
                    <span class="td-matris-fiyat">
                      {{ formatPara(teklifKalemi(teklif, kalem.id).birimFiyat, teklif.paraBirimi || 'TRY') }}
                    </span>
                    <span class="td-matris-toplam">
                      {{ formatPara(teklifKalemi(teklif, kalem.id).toplam, teklif.paraBirimi || 'TRY') }}
                    </span>
                    <span
                      v-if="enIyiMi(teklifKalemi(teklif, kalem.id), kalem.id)"
                      class="td-en-iyi-rozet"
                    >{{ t('tedarik.rfqEnIyiFiyat') }}</span>
                  </template>
                  <span v-else>-</span>
                </td>
              </tr>
            </tbody>
            <tfoot>
              <tr>
                <th scope="row">
                  {{ t('tedarik.rfqGenelToplam') }}
                </th>
                <td
                  v-for="teklif in rfqDetay.teklifler"
                  :key="teklif.id"
                  class="td-sayi"
                >
                  <strong>{{ formatPara(teklif.genelToplam, teklif.paraBirimi || 'TRY') }}</strong>
                </td>
              </tr>
              <tr>
                <th scope="row">
                  {{ t('tedarik.rfqTeslim') }}
                </th>
                <td
                  v-for="teklif in rfqDetay.teklifler"
                  :key="teklif.id"
                >
                  {{ teklif.teslimSuresiGun != null ? t('tedarik.rfqTeslimGun', { gun: teklif.teslimSuresiGun }) : '-' }}
                </td>
              </tr>
              <tr>
                <th scope="row">
                  {{ t('tedarik.rfqGecerlilik') }}
                </th>
                <td
                  v-for="teklif in rfqDetay.teklifler"
                  :key="teklif.id"
                >
                  {{ teklif.gecerlilikTarihi ? formatTarih(teklif.gecerlilikTarihi) : '-' }}
                </td>
              </tr>
              <tr>
                <th scope="row">
                  {{ t('common.actions') }}
                </th>
                <td
                  v-for="teklif in rfqDetay.teklifler"
                  :key="teklif.id"
                >
                  <Button
                    v-if="yazabilir && teklif.durum === 'VERILDI' && teklifSecilebilir"
                    :label="t('tedarik.rfqKazananYap')"
                    icon="pi pi-star-fill"
                    size="small"
                    :data-test="`rfq-teklif-sec-${teklif.id}`"
                    @click="rfqTeklifSecOnayAc(teklif)"
                  />
                  <Tag
                    v-else-if="teklif.durum === 'KAZANDI'"
                    :value="t('tedarik.rfqKazanan')"
                    severity="success"
                  />
                  <span v-else>-</span>
                </td>
              </tr>
            </tfoot>
          </table>
        </div>
      </template>
      <template #footer>
        <Button
          :label="t('common.close')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="rfq-detay-kapat"
          @click="rfqDetay.gorunur = false"
        />
      </template>
    </AppDialog>

    <!-- ================= CERCEVE FORM DIALOG ================= -->
    <AppDialog
      v-model:visible="cerceveFormGorunur"
      :header="cerceveForm.id ? t('tedarik.cerceveDuzenle') : t('tedarik.cerceveYeni')"
      size="xl"
      data-test="cerceve-form-dialog"
    >
      <form
        class="form-grid"
        novalidate
        data-test="cerceve-form"
        @submit.prevent="cerceveKaydet"
      >
        <FormField
          :label="t('tedarik.cerceveTedarikci')"
          :required="true"
          :error="cerceveFormHata.cariId"
        >
          <template #default="{ id, etiketId, hataId, hatali }">
            <div class="td-cari-secim">
              <InputText
                v-model="cariArama"
                class="w-full"
                :placeholder="t('tedarik.cerceveCariAraPlaceholder')"
                :aria-label="t('tedarik.cerceveCariAra')"
                data-test="cerceve-cari-arama"
                @keydown.enter.prevent="carileriAra()"
              />
              <Button
                type="button"
                :label="t('tedarik.cerceveCariAra')"
                icon="pi pi-search"
                size="small"
                outlined
                :loading="cariAraniyor"
                data-test="cerceve-cari-ara"
                @click="carileriAra()"
              />
              <Select
                v-model="cerceveForm.cariId"
                :input-id="id"
                :options="cerceveCariSecenekleri"
                option-label="ad"
                option-value="id"
                :placeholder="t('tedarik.cerceveTedarikci')"
                :invalid="hatali"
                :aria-labelledby="etiketId"
                :aria-describedby="hatali ? hataId : undefined"
                class="w-full td-cari-select"
                data-test="cerceve-cari"
                @change="cerceveCariSecildi"
              />
            </div>
          </template>
        </FormField>

        <div class="form-iki-kolon">
          <FormField
            :label="t('tedarik.cerceveBaslik')"
            :required="true"
            :error="cerceveFormHata.baslik"
          >
            <template #default="{ id, hataId, hatali }">
              <InputText
                :id="id"
                v-model="cerceveForm.baslik"
                class="w-full"
                :invalid="hatali"
                :aria-describedby="hatali ? hataId : undefined"
                data-test="cerceve-baslik"
              />
            </template>
          </FormField>
          <FormField :label="t('tedarik.paraBirimi')">
            <template #default="{ id, etiketId }">
              <Select
                v-model="cerceveForm.paraBirimi"
                :input-id="id"
                :options="paraBirimiSecenekleri"
                option-label="label"
                option-value="value"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="cerceve-para-birimi"
              />
            </template>
          </FormField>
        </div>

        <FormField :label="t('tedarik.cerceveAciklama')">
          <template #default="{ id }">
            <Textarea
              :id="id"
              v-model="cerceveForm.aciklama"
              rows="2"
              class="w-full"
              data-test="cerceve-aciklama"
            />
          </template>
        </FormField>

        <div class="form-iki-kolon">
          <FormField
            :label="t('tedarik.cerceveBaslangic')"
            :required="true"
            :error="cerceveFormHata.tarih"
          >
            <template #default="{ id, hataId, hatali }">
              <DatePicker
                v-model="cerceveForm.baslangicTarihi"
                :input-id="id"
                date-format="dd.mm.yy"
                :invalid="hatali"
                :aria-describedby="hatali ? hataId : undefined"
                :aria-label="t('tedarik.cerceveBaslangic')"
                class="w-full"
                data-test="cerceve-baslangic"
              />
            </template>
          </FormField>
          <FormField :label="t('tedarik.cerceveBitis')">
            <template #default="{ id }">
              <DatePicker
                v-model="cerceveForm.bitisTarihi"
                :input-id="id"
                date-format="dd.mm.yy"
                :aria-label="t('tedarik.cerceveBitis')"
                class="w-full"
                data-test="cerceve-bitis"
              />
            </template>
          </FormField>
        </div>

        <FormField :label="t('tedarik.cerceveLimitTutar')">
          <template #default="{ id }">
            <InputNumber
              v-model="cerceveForm.limitTutar"
              :input-id="id"
              :aria-label="t('tedarik.cerceveLimitTutar')"
              :min="0"
              :max-fraction-digits="2"
              class="w-full"
              data-test="cerceve-limit"
            />
          </template>
        </FormField>

        <fieldset class="td-fieldset">
          <legend class="td-legend">
            {{ t('tedarik.cerceveKalemler') }}
          </legend>
          <div
            v-for="(kalem, i) in cerceveForm.kalemler"
            :key="i"
            class="td-kalem-satir td-kalem-satir--5"
          >
            <InputText
              v-model="kalem.aciklama"
              class="w-full"
              :aria-label="t('tedarik.cerceveKalemAciklama')"
              :placeholder="t('tedarik.cerceveKalemAciklama')"
              :data-test="`cerceve-kalem-aciklama-${i}`"
            />
            <InputText
              v-model="kalem.birim"
              :aria-label="t('tedarik.cerceveKalemBirim')"
              :placeholder="t('tedarik.cerceveKalemBirim')"
              :data-test="`cerceve-kalem-birim-${i}`"
            />
            <InputNumber
              v-model="kalem.birimFiyat"
              :aria-label="t('tedarik.cerceveKalemBirimFiyat')"
              :placeholder="t('tedarik.cerceveKalemBirimFiyat')"
              :min="0"
              :max-fraction-digits="2"
              :data-test="`cerceve-kalem-fiyat-${i}`"
            />
            <Select
              v-model="kalem.kdvOrani"
              :aria-label="t('tedarik.cerceveKalemKdv')"
              :options="kdvSecenekleri"
              option-label="label"
              option-value="value"
              :data-test="`cerceve-kalem-kdv-${i}`"
            />
            <InputNumber
              v-model="kalem.miktarLimiti"
              :aria-label="t('tedarik.cerceveKalemMiktarLimiti')"
              :placeholder="t('tedarik.cerceveKalemMiktarLimiti')"
              :min="0"
              :max-fraction-digits="3"
              :data-test="`cerceve-kalem-limit-${i}`"
            />
            <Button
              type="button"
              icon="pi pi-trash"
              :aria-label="t('tedarik.cerceveKalemSil')"
              size="small"
              text
              severity="danger"
              :disabled="cerceveForm.kalemler.length <= 1"
              :data-test="`cerceve-kalem-sil-${i}`"
              @click="cerceveKalemSil(i)"
            />
          </div>
          <p
            v-if="cerceveFormHata.kalemler"
            class="alan-hata"
            role="alert"
            data-test="cerceve-kalem-hata"
          >
            {{ cerceveFormHata.kalemler }}
          </p>
          <Button
            type="button"
            :label="t('tedarik.cerceveKalemEkle')"
            icon="pi pi-plus"
            size="small"
            outlined
            data-test="cerceve-kalem-ekle"
            @click="cerceveKalemEkle"
          />
        </fieldset>

        <p
          v-if="cerceveFormHata.genel"
          class="alan-hata"
          role="alert"
          data-test="cerceve-form-hata"
        >
          {{ cerceveFormHata.genel }}
        </p>
      </form>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="cerceve-form-vazgec"
          @click="cerceveFormGorunur = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="cerceveKaydediliyor"
          data-test="cerceve-kaydet"
          @click="cerceveKaydet"
        />
      </template>
    </AppDialog>

    <!-- ================= CERCEVE DETAY DIALOG ================= -->
    <AppDialog
      v-model:visible="cerceveDetay.gorunur"
      :header="cerceveDetay.anlasma?.baslik || t('tedarik.cerceveDetayBaslik')"
      size="xl"
      data-test="cerceve-detay-dialog"
    >
      <div
        v-if="cerceveDetay.yukleniyor"
        class="td-durum"
        role="status"
        aria-live="polite"
      >
        <i
          class="pi pi-spin pi-spinner"
          aria-hidden="true"
        />
        <span>{{ t('tedarik.cerceveDetayYukleniyor') }}</span>
      </div>
      <div
        v-else-if="cerceveDetay.hata"
        class="td-hata"
        role="alert"
        data-test="cerceve-detay-hata"
      >
        <span>{{ cerceveDetay.hata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="cerceveDetayYenile"
        />
      </div>
      <template v-else-if="cerceveDetay.anlasma">
        <div class="td-detay-ust">
          <div class="td-etiketler">
            <span class="td-no">{{ cerceveDetay.anlasma.anlasmaNo }}</span>
            <Tag
              :value="cerceveDurumEtiketi(cerceveDetay.anlasma.durum)"
              :severity="cerceveDurumSeverity(cerceveDetay.anlasma.durum)"
            />
          </div>
          <span class="td-meta">{{ cerceveDetay.anlasma.cariAd || '-' }}</span>
        </div>

        <dl class="detay-grid">
          <div class="detay-alan">
            <dt>{{ t('tedarik.cerceveTedarikci') }}</dt>
            <dd>{{ cerceveDetay.anlasma.cariAd || '-' }}</dd>
          </div>
          <div class="detay-alan">
            <dt>{{ t('tedarik.cerceveLimitTutar') }}</dt>
            <dd>{{ formatPara(cerceveDetay.anlasma.limitTutar, cerceveDetay.anlasma.paraBirimi || 'TRY') }}</dd>
          </div>
          <div class="detay-alan">
            <dt>{{ t('tedarik.cerceveBaslangic') }}</dt>
            <dd>{{ formatTarih(cerceveDetay.anlasma.baslangicTarihi) }}</dd>
          </div>
          <div class="detay-alan">
            <dt>{{ t('tedarik.cerceveBitis') }}</dt>
            <dd>{{ formatTarih(cerceveDetay.anlasma.bitisTarihi) }}</dd>
          </div>
          <div
            v-if="cerceveDetay.anlasma.aciklama"
            class="detay-alan detay-alan--genis"
          >
            <dt>{{ t('tedarik.cerceveAciklama') }}</dt>
            <dd class="detay-icerik">
              {{ cerceveDetay.anlasma.aciklama }}
            </dd>
          </div>
        </dl>

        <p
          v-if="cerceveDetay.kullanimHata"
          class="td-hata"
          role="alert"
          data-test="cerceve-kullanim-hata"
        >
          <i
            class="pi pi-exclamation-triangle"
            aria-hidden="true"
          />
          <span>{{ cerceveDetay.kullanimHata }}</span>
        </p>

        <h3 class="td-bolum-baslik">
          {{ t('tedarik.cerceveKalemler') }}
        </h3>
        <div class="td-tablo-alan">
          <table
            class="td-tablo"
            data-test="cerceve-kalemler"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('tedarik.cerceveKalemAciklama') }}
                </th>
                <th scope="col">
                  {{ t('tedarik.cerceveKalemBirimFiyat') }}
                </th>
                <th scope="col">
                  {{ t('tedarik.cerceveKalemKdv') }}
                </th>
                <th scope="col">
                  {{ t('tedarik.cerceveKalemMiktarLimiti') }}
                </th>
                <th scope="col">
                  {{ t('tedarik.cerceveKullanilan') }}
                </th>
                <th
                  v-if="yazabilir"
                  scope="col"
                >
                  {{ t('tedarik.cerceveKullanimEkle') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="kalem in cerceveDetay.kalemler"
                :key="kalem.id"
              >
                <td>
                  {{ kalem.aciklama || '-' }}
                  <span
                    v-if="kalem.aktif === false"
                    class="td-hucre-alt"
                  >{{ t('tedarik.cerceveDurumPASIF') }}</span>
                </td>
                <td class="td-sayi">
                  {{ formatPara(kalem.birimFiyat, cerceveDetay.anlasma.paraBirimi || 'TRY') }}
                </td>
                <td>{{ `%${kalem.kdvOrani ?? 0}` }}</td>
                <td class="td-sayi">
                  {{ kalem.miktarLimiti != null ? formatSayi(kalem.miktarLimiti) : '-' }}
                </td>
                <td class="td-sayi">
                  {{ formatSayi(kalem.kullanilanMiktar ?? 0) }}
                </td>
                <td v-if="yazabilir">
                  <div class="td-kullanim-form">
                    <InputNumber
                      v-model="cerceveDetay.kullanimMiktar[kalem.id]"
                      :aria-label="t('tedarik.cerceveKullanimMiktar')"
                      :placeholder="t('tedarik.cerceveKullanimMiktar')"
                      :min="0"
                      :max-fraction-digits="3"
                      :disabled="kalem.aktif === false || cerceveDetay.kullanimiKapali(kalem)"
                      :data-test="`cerceve-kullanim-miktar-${kalem.id}`"
                    />
                    <Button
                      :label="t('tedarik.cerceveKullanimEkle')"
                      icon="pi pi-plus"
                      size="small"
                      outlined
                      :loading="cerceveDetay.kullanimYukleniyor"
                      :disabled="kalem.aktif === false || cerceveDetay.kullanimiKapali(kalem)"
                      :data-test="`cerceve-kullanim-ekle-${kalem.id}`"
                      @click="cerceveKullanimEkle(kalem)"
                    />
                  </div>
                </td>
              </tr>
              <tr v-if="!cerceveDetay.kalemler.length">
                <td :colspan="yazabilir ? 6 : 5">
                  {{ t('tedarik.cerceveKalemYok') }}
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
          data-test="cerceve-detay-kapat"
          @click="cerceveDetay.gorunur = false"
        />
      </template>
    </AppDialog>

    <!-- ================= PUAN VER DIALOG ================= -->
    <AppDialog
      v-model:visible="puanFormGorunur"
      :header="t('tedarik.puanVerBaslik', { ad: puanForm.ad || '-' })"
      size="sm"
      data-test="puan-form-dialog"
    >
      <form
        class="form-grid"
        novalidate
        data-test="puan-form"
        @submit.prevent="puanKaydet"
      >
        <FormField
          :label="t('tedarik.puanDeger')"
          :required="true"
          :error="puanFormHata"
        >
          <template #default="{ id, etiketId, hataId, hatali }">
            <Select
              v-model="puanForm.puan"
              :input-id="id"
              :options="puanSecenekleri"
              option-label="label"
              option-value="value"
              :placeholder="t('tedarik.puanDeger')"
              :invalid="hatali"
              :aria-labelledby="etiketId"
              :aria-describedby="hatali ? hataId : undefined"
              class="w-full"
              data-test="puan-deger"
            />
          </template>
        </FormField>

        <FormField :label="t('tedarik.puanRfq')">
          <template #default="{ id, etiketId }">
            <Select
              v-model="puanForm.rfqId"
              :input-id="id"
              :options="puanRfqSecenekleri"
              option-label="etiket"
              option-value="id"
              :placeholder="t('tedarik.puanRfqSec')"
              show-clear
              :loading="puanRfqYukleniyor"
              :aria-labelledby="etiketId"
              class="w-full"
              data-test="puan-rfq"
            />
          </template>
        </FormField>

        <FormField :label="t('tedarik.puanNot')">
          <template #default="{ id }">
            <Textarea
              :id="id"
              v-model="puanForm.not"
              rows="3"
              class="w-full"
              data-test="puan-not"
            />
          </template>
        </FormField>
      </form>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="puan-form-vazgec"
          @click="puanFormGorunur = false"
        />
        <Button
          :label="t('tedarik.puanKaydet')"
          icon="pi pi-check"
          :loading="puanKaydediliyor"
          data-test="puan-kaydet"
          @click="puanKaydet"
        />
      </template>
    </AppDialog>

    <!-- ================= PUAN GECMISI DIALOG ================= -->
    <AppDialog
      v-model:visible="puanGecmis.gorunur"
      :header="t('tedarik.puanGecmisBaslik', { ad: puanGecmis.ad || '-' })"
      size="md"
      data-test="puan-gecmis-dialog"
    >
      <div
        v-if="puanGecmis.yukleniyor"
        class="td-durum"
        role="status"
        aria-live="polite"
      >
        <i
          class="pi pi-spin pi-spinner"
          aria-hidden="true"
        />
        <span>{{ t('tedarik.puanGecmisYukleniyor') }}</span>
      </div>
      <div
        v-else-if="puanGecmis.hata"
        class="td-hata"
        role="alert"
        data-test="puan-gecmis-hata"
      >
        <span>{{ puanGecmis.hata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="puanGecmisiYukle"
        />
      </div>
      <template v-else>
        <ul
          v-if="puanGecmis.liste.length"
          class="td-puan-gecmis"
          data-test="puan-gecmis-liste"
        >
          <li
            v-for="puan in puanGecmis.liste"
            :key="puan.id"
            class="td-puan-satir"
          >
            <div class="td-puan-ust">
              <span
                class="td-yildizlar"
                :aria-label="t('tedarik.puanYildiz', { puan: puan.puan ?? 0 })"
                role="img"
              >
                <i
                  v-for="n in 5"
                  :key="n"
                  :class="n <= (Number(puan.puan) || 0) ? 'pi pi-star-fill' : 'pi pi-star'"
                  aria-hidden="true"
                />
              </span>
              <strong>{{ puan.puan ?? '-' }} / 5</strong>
              <Tag
                v-if="puan.rfqNo"
                :value="puan.rfqNo"
                severity="info"
              />
            </div>
            <p
              v-if="puan.not"
              class="td-puan-not"
            >
              {{ puan.not }}
            </p>
            <span class="td-puan-meta">
              {{ puan.olusturanAd || '-' }} · {{ formatTarihSaat(puan.olusturmaTarihi) }}
            </span>
          </li>
        </ul>
        <p
          v-else
          class="td-bos-metin"
          data-test="puan-gecmis-bos"
        >
          {{ t('tedarik.puanGecmisBos') }}
        </p>
        <div
          v-if="puanGecmis.toplamSayfa > 1"
          class="td-sayfalama"
        >
          <Button
            icon="pi pi-chevron-left"
            :aria-label="t('tedarik.sayfaOnceki')"
            outlined
            size="small"
            :disabled="puanGecmis.sayfa <= 0"
            data-test="puan-gecmis-onceki"
            @click="puanGecmisSayfaDegistir(puanGecmis.sayfa - 1)"
          />
          <span class="sayfa-bilgi">
            {{ t('tedarik.sayfaBilgi', { sayfa: puanGecmis.sayfa + 1, toplam: puanGecmis.toplamSayfa }) }}
          </span>
          <Button
            icon="pi pi-chevron-right"
            :aria-label="t('tedarik.sayfaSonraki')"
            outlined
            size="small"
            :disabled="puanGecmis.sayfa + 1 >= puanGecmis.toplamSayfa"
            data-test="puan-gecmis-sonraki"
            @click="puanGecmisSayfaDegistir(puanGecmis.sayfa + 1)"
          />
        </div>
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
import { RouterLink } from 'vue-router'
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
import { tedarikAPI } from '../api/index.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { useAuthStore } from '../stores/authStore.js'
import { formatPara, formatSayi, formatTarih, formatTarihSaat, getLocalDateString } from '../utils/format.js'

const { t } = useI18n()
const toastBildirim = useToastBildirim()
const authStore = useAuthStore()

const yazabilir = computed(() => {
  try {
    return Boolean(authStore.isAdmin || authStore.hasPermission?.('SATINALMA_WRITE'))
  } catch {
    return false
  }
})

const PARA_BIRIMLERI = ['TRY', 'USD', 'EUR']
const KDV_ORANLARI = [0, 1, 10, 20]
const RFQ_DURUMLARI = ['TASLAK', 'TEKLIF_TOPLANIYOR', 'DEGERLENDIRME', 'SIPARISE_DONUSTU', 'IPTAL']
const CERCEVE_DURUMLARI = ['AKTIF', 'PASIF', 'IPTAL']
const ESLESME_DURUMLARI = ['BEKLIYOR', 'KISMI', 'ESLESTI', 'FARKLI']

const hataMetni = (hata, varsayilan) =>
  hata?.response?.data?.message || hata?.response?.data?.error || varsayilan

const tariheCevir = (deger) => {
  if (!deger) return null
  const d = deger instanceof Date ? deger : new Date(deger)
  return isNaN(d.getTime()) ? null : d
}

const tarihSaatParam = (deger) => {
  if (!deger) return null
  const d = deger instanceof Date ? deger : new Date(deger)
  if (isNaN(d.getTime())) return null
  const iki = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${iki(d.getMonth() + 1)}-${iki(d.getDate())}T${iki(d.getHours())}:${iki(d.getMinutes())}:00`
}

const sayiVeyaNull = (deger) => {
  if (deger === '' || deger === null || deger === undefined) return null
  const sayi = Number(deger)
  return Number.isFinite(sayi) ? sayi : null
}

/* ------------------------- Etiket yardimcilari ------------------------- */
const rfqDurumEtiketi = (durum) =>
  ({
    TASLAK: t('tedarik.rfqDurumTASLAK'),
    TEKLIF_TOPLANIYOR: t('tedarik.rfqDurumTEKLIF_TOPLANIYOR'),
    DEGERLENDIRME: t('tedarik.rfqDurumDEGERLENDIRME'),
    SIPARISE_DONUSTU: t('tedarik.rfqDurumSIPARISE_DONUSTU'),
    IPTAL: t('tedarik.rfqDurumIPTAL')
  })[durum] || durum || '-'

const rfqDurumSeverity = (durum) =>
  ({
    TASLAK: 'secondary',
    TEKLIF_TOPLANIYOR: 'info',
    DEGERLENDIRME: 'warn',
    SIPARISE_DONUSTU: 'success',
    IPTAL: 'danger'
  })[durum] || 'secondary'

const tedarikciDurumEtiketi = (durum) =>
  ({
    DAVET_EDILDI: t('tedarik.rfqTedarikciDurumDAVET_EDILDI'),
    TEKLIF_VERILDI: t('tedarik.rfqTedarikciDurumTEKLIF_VERILDI'),
    KAZANDI: t('tedarik.rfqTedarikciDurumKAZANDI'),
    KAYBETTI: t('tedarik.rfqTedarikciDurumKAYBETTI'),
    REDDETTI: t('tedarik.rfqTedarikciDurumREDDETTI')
  })[durum] || durum || '-'

const tedarikciDurumSeverity = (durum) =>
  ({
    DAVET_EDILDI: 'secondary',
    TEKLIF_VERILDI: 'info',
    KAZANDI: 'success',
    KAYBETTI: 'danger',
    REDDETTI: 'warn'
  })[durum] || 'secondary'

const teklifDurumEtiketi = (durum) =>
  ({
    VERILDI: t('tedarik.rfqTeklifDurumVERILDI'),
    KAZANDI: t('tedarik.rfqTeklifDurumKAZANDI'),
    KAYBETTI: t('tedarik.rfqTeklifDurumKAYBETTI')
  })[durum] || durum || '-'

const teklifDurumSeverity = (durum) =>
  ({
    VERILDI: 'info',
    KAZANDI: 'success',
    KAYBETTI: 'danger'
  })[durum] || 'secondary'

const cerceveDurumEtiketi = (durum) =>
  ({
    AKTIF: t('tedarik.cerceveDurumAKTIF'),
    PASIF: t('tedarik.cerceveDurumPASIF'),
    IPTAL: t('tedarik.cerceveDurumIPTAL')
  })[durum] || durum || '-'

const cerceveDurumSeverity = (durum) =>
  ({
    AKTIF: 'success',
    PASIF: 'secondary',
    IPTAL: 'danger'
  })[durum] || 'secondary'

const eslesmeDurumEtiketi = (durum) =>
  ({
    BEKLIYOR: t('tedarik.eslesmeDurumBEKLIYOR'),
    KISMI: t('tedarik.eslesmeDurumKISMI'),
    ESLESTI: t('tedarik.eslesmeDurumESLESTI'),
    FARKLI: t('tedarik.eslesmeDurumFARKLI')
  })[durum] || durum || '-'

const eslesmeDurumSeverity = (durum) =>
  ({
    BEKLIYOR: 'secondary',
    KISMI: 'warn',
    ESLESTI: 'success',
    FARKLI: 'danger'
  })[durum] || 'secondary'

const teslimDurumuEtiketi = (durum) =>
  ({
    YOK: t('tedarik.eslesmeTeslimDurumuYOK'),
    KISMI: t('tedarik.eslesmeTeslimDurumuKISMI'),
    TAM: t('tedarik.eslesmeTeslimDurumuTAM')
  })[durum] || durum || '-'

const farkSinifi = (fark) => {
  const sayi = Number(fark) || 0
  if (Math.abs(sayi) < 0.005) return 'td-fark--sifir'
  return 'td-fark--farkli'
}

const paraBirimiSecenekleri = PARA_BIRIMLERI.map((p) => ({ value: p, label: p }))
const kdvSecenekleri = KDV_ORANLARI.map((k) => ({ value: k, label: `%${k}` }))

/* ------------------------- Sekmeler ------------------------- */
const sekmeler = [
  { id: 'rfq', labelKey: 'tedarik.sekmeRfq', icon: 'pi pi-send' },
  { id: 'cerceve', labelKey: 'tedarik.sekmeCerceve', icon: 'pi pi-file-edit' },
  { id: 'eslesme', labelKey: 'tedarik.sekmeEslesme', icon: 'pi pi-list-check' },
  { id: 'puanlar', labelKey: 'tedarik.sekmePuanlar', icon: 'pi pi-star' }
]
const aktifSekme = ref('rfq')
const sekmeIdleri = sekmeler.map((s) => s.id)
let cerceveYuklendi = false
let eslesmeYuklendi = false
let puanYuklendi = false

const sekmeSec = (id) => {
  if (aktifSekme.value === id) return
  aktifSekme.value = id
  if (id === 'cerceve' && !cerceveYuklendi) cerceveListeYukle()
  if (id === 'eslesme' && !eslesmeYuklendi) {
    eslesmeOzetYukle()
    eslesmeListeYukle()
  }
  if (id === 'puanlar' && !puanYuklendi) {
    tedarikcileriYukle()
    puanRfqListesiniYukle()
  }
}

const sekmeKaydir = (yon) => {
  const sira = sekmeIdleri.indexOf(aktifSekme.value)
  const hedef = sekmeIdleri[(sira + yon + sekmeIdleri.length) % sekmeIdleri.length]
  sekmeSec(hedef)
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
  onay.baslik = baslik || t('tedarik.onayBaslik')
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
    const mesaj = e?.response ? hataMetni(e, t('tedarik.islemHatasi')) : e?.message || t('tedarik.islemHatasi')
    toastBildirim.hata(mesaj)
    onay.gorunur = false
  } finally {
    onayYukleniyor.value = false
  }
}

/* ------------------------- Cari arama (paylasilan) ------------------------- */
const cariArama = ref('')
const cariSonuclari = ref([])
const cariAraniyor = ref(false)
let cariZamanlayici = null

const carileriAra = async (q) => {
  if (cariAraniyor.value) return
  cariAraniyor.value = true
  try {
    const metin = String(q !== undefined ? q : cariArama.value || '').trim()
    const params = metin ? { q: metin } : {}
    const res = await tedarikAPI.cariler(params)
    const liste = Array.isArray(res?.data) ? res.data : []
    cariSonuclari.value = liste.slice(0, 50)
  } catch (e) {
    cariSonuclari.value = []
    toastBildirim.hata(hataMetni(e, t('tedarik.islemHatasi')))
  } finally {
    cariAraniyor.value = false
  }
}

watch(cariArama, (deger) => {
  if (cariZamanlayici) clearTimeout(cariZamanlayici)
  const metin = String(deger || '').trim()
  if (metin.length < 2) return
  cariZamanlayici = setTimeout(() => carileriAra(metin), 350)
})

/* ------------------------- RFQ ozet + liste ------------------------- */
const rfqOzet = ref(null)
const rfqOzetYukleniyor = ref(false)
const rfqOzetHata = ref('')

const rfqOzetYukle = async () => {
  rfqOzetYukleniyor.value = true
  rfqOzetHata.value = ''
  try {
    const res = await tedarikAPI.rfqOzet()
    rfqOzet.value = res?.data || {}
  } catch (e) {
    rfqOzetHata.value = hataMetni(e, t('tedarik.rfqOzetHata'))
  } finally {
    rfqOzetYukleniyor.value = false
  }
}

const rfqListe = ref([])
const rfqYukleniyor = ref(false)
const rfqHata = ref('')
const rfqFiltre = reactive({ q: '', durum: '' })
const rfqSayfa = ref(0)
const rfqToplamSayfa = ref(0)
let rfqZamanlayici = null

const rfqDurumFiltreSecenekleri = computed(() => [
  { value: '', label: t('tedarik.tumDurumlar') },
  ...RFQ_DURUMLARI.map((d) => ({ value: d, label: rfqDurumEtiketi(d) }))
])

const rfqListeYukle = async () => {
  rfqYukleniyor.value = true
  rfqHata.value = ''
  try {
    const params = { sayfa: rfqSayfa.value, boyut: 20 }
    if (rfqFiltre.q?.trim()) params.q = rfqFiltre.q.trim()
    if (rfqFiltre.durum) params.durum = rfqFiltre.durum
    const res = await tedarikAPI.rfqListe(params)
    const veri = res?.data || {}
    rfqListe.value = Array.isArray(veri.content) ? veri.content : []
    rfqToplamSayfa.value = Number(veri.totalPages) || 0
  } catch (e) {
    rfqHata.value = hataMetni(e, t('tedarik.rfqListeHata'))
    rfqListe.value = []
    rfqToplamSayfa.value = 0
  } finally {
    rfqYukleniyor.value = false
  }
}

const rfqFiltreDegisti = () => {
  rfqSayfa.value = 0
  rfqListeYukle()
}

const rfqFiltreTemizle = () => {
  rfqFiltre.q = ''
  rfqFiltre.durum = ''
  rfqSayfa.value = 0
  rfqListeYukle()
}

const rfqSayfaDegistir = (yeni) => {
  if (yeni < 0 || (rfqToplamSayfa.value && yeni >= rfqToplamSayfa.value)) return
  rfqSayfa.value = yeni
  rfqListeYukle()
}

watch(
  () => rfqFiltre.q,
  () => {
    if (rfqZamanlayici) clearTimeout(rfqZamanlayici)
    rfqZamanlayici = setTimeout(() => {
      rfqSayfa.value = 0
      rfqListeYukle()
    }, 350)
  }
)

const rfqGonderilebilir = (rfq) => ['TASLAK', 'TEKLIF_TOPLANIYOR'].includes(rfq?.durum)
const rfqIptalEdilebilir = (rfq) => ['TASLAK', 'TEKLIF_TOPLANIYOR', 'DEGERLENDIRME'].includes(rfq?.durum)

const rfqYenile = async () => {
  await Promise.allSettled([rfqListeYukle(), rfqOzetYukle()])
}

/* ------------------------- RFQ form ------------------------- */
const rfqFormGorunur = ref(false)
const rfqKaydediliyor = ref(false)
const rfqFormHata = reactive({ baslik: '', sonTeklifTarihi: '', kalemler: '', tedarikciler: '', genel: '' })
const bosRfqKalem = () => ({ aciklama: '', miktar: 1, birim: 'Adet', hedefFiyat: null })
const bosRfqForm = () => ({
  id: null,
  baslik: '',
  aciklama: '',
  sonTeklifTarihi: null,
  kalemler: [bosRfqKalem()],
  tedarikciler: []
})
const rfqForm = reactive(bosRfqForm())

const rfqHatalariTemizle = () => {
  rfqFormHata.baslik = ''
  rfqFormHata.sonTeklifTarihi = ''
  rfqFormHata.kalemler = ''
  rfqFormHata.tedarikciler = ''
  rfqFormHata.genel = ''
}

const rfqKalemEkle = () => {
  rfqForm.kalemler.push(bosRfqKalem())
}

const rfqKalemSil = (i) => {
  if (rfqForm.kalemler.length <= 1) return
  rfqForm.kalemler.splice(i, 1)
}

const rfqTedarikciSeciliMi = (cariId) =>
  rfqForm.tedarikciler.some((td) => td.cariId === cariId)

const rfqTedarikciEkle = (cari) => {
  if (!cari?.id || rfqTedarikciSeciliMi(cari.id)) return
  rfqForm.tedarikciler.push({ cariId: cari.id, ad: cari.ad || '' })
}

const rfqTedarikciKaldir = (cariId) => {
  rfqForm.tedarikciler = rfqForm.tedarikciler.filter((td) => td.cariId !== cariId)
}

const rfqYeniAc = () => {
  Object.assign(rfqForm, bosRfqForm())
  rfqHatalariTemizle()
  cariArama.value = ''
  cariSonuclari.value = []
  rfqFormGorunur.value = true
  carileriAra('')
}

const rfqDuzenleAc = async (rfq) => {
  if (!rfq?.id) return
  rfqHatalariTemizle()
  try {
    const res = await tedarikAPI.rfqDetay(rfq.id)
    const veri = res?.data || {}
    const kaynak = veri.rfq || rfq
    const kalemler = (veri.kalemler || []).map((k) => ({
      aciklama: k.aciklama || '',
      miktar: k.miktar ?? 1,
      birim: k.birim || 'Adet',
      hedefFiyat: k.hedefFiyat ?? null
    }))
    Object.assign(rfqForm, {
      id: kaynak.id,
      baslik: kaynak.baslik || '',
      aciklama: kaynak.aciklama || '',
      sonTeklifTarihi: tariheCevir(kaynak.sonTeklifTarihi),
      kalemler: kalemler.length ? kalemler : [bosRfqKalem()],
      tedarikciler: (veri.tedarikciler || []).map((td) => ({ cariId: td.cariId, ad: td.cariAd || '' }))
    })
    cariArama.value = ''
    cariSonuclari.value = []
    rfqFormGorunur.value = true
    carileriAra('')
  } catch (e) {
    toastBildirim.hata(hataMetni(e, t('tedarik.rfqDetayHata')))
  }
}

const rfqKaydet = async () => {
  if (rfqKaydediliyor.value) return
  rfqFormHata.baslik = String(rfqForm.baslik || '').trim() ? '' : t('tedarik.rfqZorunluBaslik')
  rfqFormHata.sonTeklifTarihi = rfqForm.sonTeklifTarihi ? '' : t('tedarik.rfqZorunluSonTarih')
  rfqFormHata.kalemler = ''
  rfqFormHata.tedarikciler = ''
  rfqFormHata.genel = ''

  const kalemler = []
  for (const kalem of rfqForm.kalemler) {
    const aciklama = String(kalem.aciklama || '').trim()
    const miktar = Number(kalem.miktar)
    if (!aciklama || !Number.isFinite(miktar) || miktar <= 0) {
      rfqFormHata.kalemler = t('tedarik.rfqZorunluKalem')
      break
    }
    kalemler.push({
      stokId: null,
      aciklama,
      miktar,
      birim: String(kalem.birim || '').trim() || null,
      hedefFiyat: sayiVeyaNull(kalem.hedefFiyat)
    })
  }
  if (!rfqForm.tedarikciler.length) rfqFormHata.tedarikciler = t('tedarik.rfqZorunluTedarikci')
  if (rfqFormHata.baslik || rfqFormHata.sonTeklifTarihi || rfqFormHata.kalemler || rfqFormHata.tedarikciler) return

  const govde = {
    baslik: String(rfqForm.baslik).trim(),
    aciklama: String(rfqForm.aciklama || '').trim() || null,
    talepId: null,
    sonTeklifTarihi: tarihSaatParam(rfqForm.sonTeklifTarihi),
    kalemler,
    tedarikciler: rfqForm.tedarikciler.map((td) => td.cariId)
  }

  rfqKaydediliyor.value = true
  try {
    if (rfqForm.id) {
      await tedarikAPI.rfqGuncelle(rfqForm.id, govde)
      toastBildirim.basarili(t('tedarik.rfqGuncellendi'))
    } else {
      await tedarikAPI.rfqOlustur(govde)
      toastBildirim.basarili(t('tedarik.rfqOlusturuldu'))
    }
    rfqFormGorunur.value = false
    await rfqYenile()
  } catch (e) {
    rfqFormHata.genel = hataMetni(e, t('tedarik.islemHatasi'))
  } finally {
    rfqKaydediliyor.value = false
  }
}

const rfqGonderOnayAc = (rfq) => {
  onayAc({
    baslik: t('tedarik.rfqAksiyonGonder'),
    mesaj: t('tedarik.rfqGonderOnay'),
    onayLabel: t('tedarik.rfqAksiyonGonder'),
    islem: async () => {
      try {
        await tedarikAPI.rfqGonder(rfq.id)
      } catch (e) {
        throw new Error(hataMetni(e, t('tedarik.islemHatasi')))
      }
      toastBildirim.basarili(t('tedarik.rfqGonderildi'))
      await rfqYenile()
    }
  })
}

const rfqIptalOnayAc = (rfq) => {
  onayAc({
    baslik: t('tedarik.rfqAksiyonIptal'),
    mesaj: t('tedarik.rfqIptalOnay'),
    onayLabel: t('tedarik.rfqAksiyonIptal'),
    tehlikeli: true,
    islem: async () => {
      try {
        await tedarikAPI.rfqIptal(rfq.id)
      } catch (e) {
        throw new Error(hataMetni(e, t('tedarik.islemHatasi')))
      }
      toastBildirim.basarili(t('tedarik.rfqIptalEdildi'))
      await rfqYenile()
    }
  })
}

const rfqSilOnayAc = (rfq) => {
  onayAc({
    baslik: t('tedarik.rfqAksiyonSil'),
    mesaj: t('tedarik.rfqSilOnay'),
    onayLabel: t('tedarik.rfqAksiyonSil'),
    tehlikeli: true,
    islem: async () => {
      try {
        await tedarikAPI.rfqSil(rfq.id)
      } catch (e) {
        throw new Error(hataMetni(e, t('tedarik.islemHatasi')))
      }
      toastBildirim.basarili(t('tedarik.rfqSilindi'))
      await rfqYenile()
    }
  })
}

/* ------------------------- RFQ detay ------------------------- */
const rfqDetay = reactive({
  gorunur: false,
  id: null,
  yukleniyor: false,
  hata: '',
  rfq: null,
  kalemler: [],
  tedarikciler: [],
  teklifler: [],
  siparis: null
})

const rfqDetayaUygula = (res) => {
  const veri = res?.data
  if (!veri) return
  if (veri.rfq) rfqDetay.rfq = veri.rfq
  if (Array.isArray(veri.kalemler)) rfqDetay.kalemler = veri.kalemler
  if (Array.isArray(veri.tedarikciler)) rfqDetay.tedarikciler = veri.tedarikciler
  if (Array.isArray(veri.teklifler)) rfqDetay.teklifler = veri.teklifler
}

const rfqDetayAc = async (id) => {
  rfqDetay.id = id
  rfqDetay.gorunur = true
  rfqDetay.yukleniyor = true
  rfqDetay.hata = ''
  rfqDetay.rfq = null
  rfqDetay.kalemler = []
  rfqDetay.tedarikciler = []
  rfqDetay.teklifler = []
  rfqDetay.siparis = null
  try {
    const res = await tedarikAPI.rfqDetay(id)
    rfqDetayaUygula(res)
    if (!rfqDetay.rfq) rfqDetay.hata = t('tedarik.rfqDetayHata')
  } catch (e) {
    rfqDetay.hata = hataMetni(e, t('tedarik.rfqDetayHata'))
  } finally {
    rfqDetay.yukleniyor = false
  }
}

const rfqDetayYenile = () => {
  if (rfqDetay.id != null) rfqDetayAc(rfqDetay.id)
}

const linkGosterilebilir = (tedarikci) =>
  ['DAVET_EDILDI', 'TEKLIF_VERILDI'].includes(tedarikci?.durum)

const teklifLinkUrl = (tedarikci) => {
  if (!tedarikci?.teklifLinki) return ''
  const yol = String(tedarikci.teklifLinki)
  if (/^https?:\/\//i.test(yol)) return yol
  const origin = typeof window !== 'undefined' && window.location ? window.location.origin : ''
  return `${origin}${yol.startsWith('/') ? '' : '/'}${yol}`
}

const linkKopyala = async (tedarikci) => {
  const url = teklifLinkUrl(tedarikci)
  if (!url) return
  try {
    await navigator.clipboard.writeText(url)
    toastBildirim.basarili(t('tedarik.rfqKopyalandi'))
  } catch (e) {
    toastBildirim.hata(t('tedarik.rfqKopyalamaHata'))
  }
}

const teklifKalemi = (teklif, rfqKalemId) =>
  (teklif?.kalemler || []).find((k) => k.rfqKalemId === rfqKalemId) || null

const enIyiBirimFiyat = (rfqKalemId) => {
  const degerler = rfqDetay.teklifler
    .map((teklif) => teklifKalemi(teklif, rfqKalemId))
    .filter((k) => k && k.birimFiyat != null && Number.isFinite(Number(k.birimFiyat)))
    .map((k) => Number(k.birimFiyat))
  return degerler.length ? Math.min(...degerler) : null
}

const enIyiMi = (kalem, rfqKalemId) => {
  if (!kalem || kalem.birimFiyat == null) return false
  const en = enIyiBirimFiyat(rfqKalemId)
  return en != null && Number(kalem.birimFiyat) === en
}

const teklifSecilebilir = computed(() => {
  const durum = rfqDetay.rfq?.durum
  return !['SIPARISE_DONUSTU', 'IPTAL'].includes(durum)
})

const kazananTeklif = computed(() =>
  rfqDetay.teklifler.find((teklif) => teklif.durum === 'KAZANDI') || null
)

const sipariseDonusturulebilir = computed(
  () => !!kazananTeklif.value && !['SIPARISE_DONUSTU', 'IPTAL'].includes(rfqDetay.rfq?.durum)
)

const rfqTeklifSecOnayAc = (teklif) => {
  const rfqId = rfqDetay.id
  onayAc({
    baslik: t('tedarik.rfqKazananYap'),
    mesaj: t('tedarik.rfqTeklifSecOnay', { cari: teklif.cariAd || '-' }),
    onayLabel: t('tedarik.rfqKazananYap'),
    islem: async () => {
      let res
      try {
        res = await tedarikAPI.rfqTeklifSec(rfqId, { teklifId: teklif.id })
      } catch (e) {
        throw new Error(hataMetni(e, t('tedarik.rfqTeklifSecHata')))
      }
      rfqDetayaUygula(res)
      toastBildirim.basarili(t('tedarik.rfqTeklifSecildi'))
      await rfqYenile()
    }
  })
}

const rfqSipariseDonusturOnayAc = () => {
  const rfqId = rfqDetay.id
  const teklifId = kazananTeklif.value?.id
  onayAc({
    baslik: t('tedarik.rfqSipariseDonustur'),
    mesaj: t('tedarik.rfqSipariseDonusturOnay'),
    onayLabel: t('tedarik.rfqSipariseDonustur'),
    islem: async () => {
      let res
      try {
        res = await tedarikAPI.rfqSipariseDonustur(rfqId, { teklifId })
      } catch (e) {
        throw new Error(hataMetni(e, t('tedarik.rfqSipariseDonusturHata')))
      }
      const veri = res?.data || {}
      rfqDetay.siparis = { siparisId: veri.siparisId, siparisNo: veri.siparisNo }
      if (rfqDetay.rfq) rfqDetay.rfq = { ...rfqDetay.rfq, durum: 'SIPARISE_DONUSTU' }
      toastBildirim.basarili(t('tedarik.rfqSipariseDonustuMesaj', { no: veri.siparisNo || '-' }))
      await rfqYenile()
    }
  })
}

/* ------------------------- Cerceve anlasmalar ------------------------- */
const cerceveListe = ref([])
const cerceveYukleniyor = ref(false)
const cerceveHata = ref('')
const cerceveFiltre = reactive({ q: '', durum: '' })
const cerceveSayfa = ref(0)
const cerceveToplamSayfa = ref(0)
let cerceveZamanlayici = null

const cerceveDurumFiltreSecenekleri = computed(() => [
  { value: '', label: t('tedarik.tumDurumlar') },
  ...CERCEVE_DURUMLARI.map((d) => ({ value: d, label: cerceveDurumEtiketi(d) }))
])

const cerceveListeYukle = async () => {
  cerceveYukleniyor.value = true
  cerceveHata.value = ''
  try {
    const params = { sayfa: cerceveSayfa.value, boyut: 20 }
    if (cerceveFiltre.q?.trim()) params.q = cerceveFiltre.q.trim()
    if (cerceveFiltre.durum) params.durum = cerceveFiltre.durum
    const res = await tedarikAPI.cerceveAnlasmalar(params)
    const veri = res?.data || {}
    cerceveListe.value = Array.isArray(veri.content) ? veri.content : []
    cerceveToplamSayfa.value = Number(veri.totalPages) || 0
    cerceveYuklendi = true
  } catch (e) {
    cerceveHata.value = hataMetni(e, t('tedarik.cerceveListeHata'))
    cerceveListe.value = []
    cerceveToplamSayfa.value = 0
  } finally {
    cerceveYukleniyor.value = false
  }
}

const cerceveFiltreDegisti = () => {
  cerceveSayfa.value = 0
  cerceveListeYukle()
}

const cerceveFiltreTemizle = () => {
  cerceveFiltre.q = ''
  cerceveFiltre.durum = ''
  cerceveSayfa.value = 0
  cerceveListeYukle()
}

const cerceveSayfaDegistir = (yeni) => {
  if (yeni < 0 || (cerceveToplamSayfa.value && yeni >= cerceveToplamSayfa.value)) return
  cerceveSayfa.value = yeni
  cerceveListeYukle()
}

watch(
  () => cerceveFiltre.q,
  () => {
    if (cerceveZamanlayici) clearTimeout(cerceveZamanlayici)
    cerceveZamanlayici = setTimeout(() => {
      cerceveSayfa.value = 0
      cerceveListeYukle()
    }, 350)
  }
)

/* Cerceve form */
const cerceveFormGorunur = ref(false)
const cerceveKaydediliyor = ref(false)
const cerceveFormHata = reactive({ cariId: '', baslik: '', tarih: '', kalemler: '', genel: '' })
const bosCerceveKalem = () => ({ aciklama: '', birim: 'Adet', birimFiyat: 0, kdvOrani: 20, miktarLimiti: null })
const bosCerceveForm = () => ({
  id: null,
  cariId: null,
  cariAd: '',
  baslik: '',
  aciklama: '',
  baslangicTarihi: null,
  bitisTarihi: null,
  paraBirimi: 'TRY',
  limitTutar: null,
  kalemler: [bosCerceveKalem()]
})
const cerceveForm = reactive(bosCerceveForm())

const cerceveCariSecenekleri = computed(() => {
  const liste = cariSonuclari.value.map((c) => ({ id: c.id, ad: c.ad }))
  if (cerceveForm.cariId != null && !liste.some((c) => c.id === cerceveForm.cariId)) {
    liste.unshift({ id: cerceveForm.cariId, ad: cerceveForm.cariAd || String(cerceveForm.cariId) })
  }
  return liste
})

const cerceveCariSecildi = (deger) => {
  const secili = cerceveCariSecenekleri.value.find((c) => c.id === deger)
  cerceveForm.cariAd = secili?.ad || ''
  cerceveFormHata.cariId = ''
}

const cerceveHatalariTemizle = () => {
  cerceveFormHata.cariId = ''
  cerceveFormHata.baslik = ''
  cerceveFormHata.tarih = ''
  cerceveFormHata.kalemler = ''
  cerceveFormHata.genel = ''
}

const cerceveKalemEkle = () => {
  cerceveForm.kalemler.push(bosCerceveKalem())
}

const cerceveKalemSil = (i) => {
  if (cerceveForm.kalemler.length <= 1) return
  cerceveForm.kalemler.splice(i, 1)
}

const cerceveYeniAc = () => {
  Object.assign(cerceveForm, bosCerceveForm())
  cerceveHatalariTemizle()
  cariArama.value = ''
  cariSonuclari.value = []
  cerceveFormGorunur.value = true
  carileriAra('')
}

const cerceveDuzenleAc = async (anlasma) => {
  if (!anlasma?.id) return
  cerceveHatalariTemizle()
  try {
    const res = await tedarikAPI.cerceveAnlasma(anlasma.id)
    const veri = res?.data || {}
    const kaynak = veri.anlasma || anlasma
    const kalemler = (veri.kalemler || []).map((k) => ({
      aciklama: k.aciklama || '',
      birim: k.birim || 'Adet',
      birimFiyat: Number(k.birimFiyat) || 0,
      kdvOrani: Number(k.kdvOrani ?? 0),
      miktarLimiti: k.miktarLimiti ?? null
    }))
    Object.assign(cerceveForm, {
      id: kaynak.id,
      cariId: kaynak.cariId ?? null,
      cariAd: kaynak.cariAd || '',
      baslik: kaynak.baslik || '',
      aciklama: kaynak.aciklama || '',
      baslangicTarihi: tariheCevir(kaynak.baslangicTarihi),
      bitisTarihi: tariheCevir(kaynak.bitisTarihi),
      paraBirimi: kaynak.paraBirimi || 'TRY',
      limitTutar: kaynak.limitTutar ?? null,
      kalemler: kalemler.length ? kalemler : [bosCerceveKalem()]
    })
    cariArama.value = ''
    cariSonuclari.value = []
    cerceveFormGorunur.value = true
    carileriAra('')
  } catch (e) {
    toastBildirim.hata(hataMetni(e, t('tedarik.cerceveDetayHata')))
  }
}

const cerceveKaydet = async () => {
  if (cerceveKaydediliyor.value) return
  cerceveFormHata.cariId = cerceveForm.cariId != null ? '' : t('tedarik.cerceveZorunluTedarikci')
  cerceveFormHata.baslik = String(cerceveForm.baslik || '').trim() ? '' : t('tedarik.cerceveZorunluBaslik')
  cerceveFormHata.tarih = ''
  cerceveFormHata.kalemler = ''
  cerceveFormHata.genel = ''
  if (!cerceveForm.baslangicTarihi || !cerceveForm.bitisTarihi) {
    cerceveFormHata.tarih = t('tedarik.cerceveZorunluTarih')
  } else {
    const bas = new Date(cerceveForm.baslangicTarihi).getTime()
    const bit = new Date(cerceveForm.bitisTarihi).getTime()
    if (Number.isFinite(bas) && Number.isFinite(bit) && bit < bas) {
      cerceveFormHata.tarih = t('tedarik.cerceveTarihHatasi')
    }
  }

  const kalemler = []
  for (const kalem of cerceveForm.kalemler) {
    const aciklama = String(kalem.aciklama || '').trim()
    const birimFiyat = Number(kalem.birimFiyat)
    if (!aciklama || !Number.isFinite(birimFiyat) || birimFiyat < 0) {
      cerceveFormHata.kalemler = t('tedarik.cerceveZorunluKalem')
      break
    }
    kalemler.push({
      stokId: null,
      aciklama,
      birim: String(kalem.birim || '').trim() || null,
      birimFiyat,
      kdvOrani: Number(kalem.kdvOrani ?? 0),
      miktarLimiti: sayiVeyaNull(kalem.miktarLimiti)
    })
  }
  if (cerceveFormHata.cariId || cerceveFormHata.baslik || cerceveFormHata.tarih || cerceveFormHata.kalemler) return

  const govde = {
    cariId: cerceveForm.cariId,
    baslik: String(cerceveForm.baslik).trim(),
    aciklama: String(cerceveForm.aciklama || '').trim() || null,
    baslangicTarihi: getLocalDateString(cerceveForm.baslangicTarihi) || null,
    bitisTarihi: getLocalDateString(cerceveForm.bitisTarihi) || null,
    paraBirimi: cerceveForm.paraBirimi || 'TRY',
    limitTutar: sayiVeyaNull(cerceveForm.limitTutar),
    kalemler
  }

  cerceveKaydediliyor.value = true
  try {
    if (cerceveForm.id) {
      await tedarikAPI.cerceveAnlasmaGuncelle(cerceveForm.id, govde)
      toastBildirim.basarili(t('tedarik.cerceveGuncellendi'))
    } else {
      await tedarikAPI.cerceveAnlasmaOlustur(govde)
      toastBildirim.basarili(t('tedarik.cerceveOlusturuldu'))
    }
    cerceveFormGorunur.value = false
    await cerceveListeYukle()
  } catch (e) {
    cerceveFormHata.genel = hataMetni(e, t('tedarik.islemHatasi'))
  } finally {
    cerceveKaydediliyor.value = false
  }
}

/* Cerceve detay */
const cerceveDetay = reactive({
  gorunur: false,
  id: null,
  yukleniyor: false,
  hata: '',
  anlasma: null,
  kalemler: [],
  kullanimMiktar: {},
  kullanimYukleniyor: false,
  kullanimHata: '',
  kullanimiKapali: (kalem) => {
    if (!kalem) return true
    if (kalem.miktarLimiti == null) return false
    return Number(kalem.kullanilanMiktar || 0) >= Number(kalem.miktarLimiti)
  }
})

const cerceveDetayaUygula = (res) => {
  const veri = res?.data
  if (!veri) return
  if (veri.anlasma) cerceveDetay.anlasma = veri.anlasma
  if (Array.isArray(veri.kalemler)) {
    cerceveDetay.kalemler = veri.kalemler
    const harita = {}
    for (const kalem of veri.kalemler) {
      harita[kalem.id] = cerceveDetay.kullanimMiktar[kalem.id] ?? null
    }
    cerceveDetay.kullanimMiktar = harita
  }
}

const cerceveDetayAc = async (id) => {
  cerceveDetay.id = id
  cerceveDetay.gorunur = true
  cerceveDetay.yukleniyor = true
  cerceveDetay.hata = ''
  cerceveDetay.anlasma = null
  cerceveDetay.kalemler = []
  cerceveDetay.kullanimMiktar = {}
  cerceveDetay.kullanimHata = ''
  try {
    const res = await tedarikAPI.cerceveAnlasma(id)
    cerceveDetayaUygula(res)
    if (!cerceveDetay.anlasma) cerceveDetay.hata = t('tedarik.cerceveDetayHata')
  } catch (e) {
    cerceveDetay.hata = hataMetni(e, t('tedarik.cerceveDetayHata'))
  } finally {
    cerceveDetay.yukleniyor = false
  }
}

const cerceveDetayYenile = () => {
  if (cerceveDetay.id != null) cerceveDetayAc(cerceveDetay.id)
}

const cerceveKullanimEkle = async (kalem) => {
  if (cerceveDetay.kullanimYukleniyor || cerceveDetay.id == null || !kalem?.id) return
  const miktar = Number(cerceveDetay.kullanimMiktar[kalem.id])
  cerceveDetay.kullanimHata = ''
  if (!Number.isFinite(miktar) || miktar <= 0) {
    cerceveDetay.kullanimHata = t('tedarik.cerceveKullanimMiktarZorunlu')
    return
  }
  cerceveDetay.kullanimYukleniyor = true
  try {
    const res = await tedarikAPI.cerceveKullanimEkle(cerceveDetay.id, kalem.id, { miktar })
    cerceveDetayaUygula(res)
    cerceveDetay.kullanimMiktar[kalem.id] = null
    toastBildirim.basarili(t('tedarik.cerceveKullanimEklendi'))
    await cerceveListeYukle()
  } catch (e) {
    const mesaj = hataMetni(e, t('tedarik.cerceveKullanimHata'))
    cerceveDetay.kullanimHata = mesaj
    toastBildirim.hata(mesaj)
  } finally {
    cerceveDetay.kullanimYukleniyor = false
  }
}

const cerceveSilOnayAc = (anlasma) => {
  onayAc({
    baslik: t('tedarik.cerceveAksiyonSil'),
    mesaj: t('tedarik.cerceveSilOnay'),
    onayLabel: t('tedarik.cerceveAksiyonSil'),
    tehlikeli: true,
    islem: async () => {
      try {
        await tedarikAPI.cerceveAnlasmaSil(anlasma.id)
      } catch (e) {
        throw new Error(hataMetni(e, t('tedarik.islemHatasi')))
      }
      toastBildirim.basarili(t('tedarik.cerceveSilindi'))
      await cerceveListeYukle()
    }
  })
}

const cerceveIptalOnayAc = (anlasma) => {
  onayAc({
    baslik: t('tedarik.cerceveAksiyonIptal'),
    mesaj: t('tedarik.cerceveIptalOnay'),
    onayLabel: t('tedarik.cerceveAksiyonIptal'),
    tehlikeli: true,
    islem: async () => {
      try {
        const detayRes = await tedarikAPI.cerceveAnlasma(anlasma.id)
        const veri = detayRes?.data || {}
        const kaynak = veri.anlasma || anlasma
        const kalemler = (veri.kalemler || []).map((k) => ({
          stokId: k.stokId ?? null,
          aciklama: k.aciklama,
          birim: k.birim,
          birimFiyat: k.birimFiyat,
          kdvOrani: k.kdvOrani,
          miktarLimiti: k.miktarLimiti ?? null
        }))
        await tedarikAPI.cerceveAnlasmaGuncelle(anlasma.id, {
          cariId: kaynak.cariId,
          baslik: kaynak.baslik,
          aciklama: kaynak.aciklama ?? null,
          baslangicTarihi: kaynak.baslangicTarihi,
          bitisTarihi: kaynak.bitisTarihi,
          paraBirimi: kaynak.paraBirimi || 'TRY',
          limitTutar: kaynak.limitTutar ?? null,
          kalemler,
          durum: 'IPTAL'
        })
      } catch (e) {
        throw new Error(hataMetni(e, t('tedarik.islemHatasi')))
      }
      toastBildirim.basarili(t('tedarik.cerceveIptalEdildi'))
      await cerceveListeYukle()
    }
  })
}

/* ------------------------- 3'lu eslestirme ------------------------- */
const eslesmeOzet = ref(null)
const eslesmeOzetYukleniyor = ref(false)
const eslesmeOzetHata = ref('')

const eslesmeOzetYukle = async () => {
  eslesmeOzetYukleniyor.value = true
  eslesmeOzetHata.value = ''
  try {
    const res = await tedarikAPI.eslesmeOzet()
    eslesmeOzet.value = res?.data || {}
  } catch (e) {
    eslesmeOzetHata.value = hataMetni(e, t('tedarik.eslesmeOzetHata'))
  } finally {
    eslesmeOzetYukleniyor.value = false
  }
}

const eslesmeListe = ref([])
const eslesmeYukleniyor = ref(false)
const eslesmeHata = ref('')
const eslesmeFiltre = reactive({ q: '', durum: '' })
const eslesmeSayfa = ref(0)
const eslesmeToplamSayfa = ref(0)
const acikFaturaId = ref(null)
let eslesmeZamanlayici = null

const eslesmeDurumFiltreSecenekleri = computed(() => [
  { value: '', label: t('tedarik.tumDurumlar') },
  ...ESLESME_DURUMLARI.map((d) => ({ value: d, label: eslesmeDurumEtiketi(d) }))
])

const eslesmeListeYukle = async () => {
  eslesmeYukleniyor.value = true
  eslesmeHata.value = ''
  try {
    const params = { sayfa: eslesmeSayfa.value, boyut: 20 }
    if (eslesmeFiltre.q?.trim()) params.q = eslesmeFiltre.q.trim()
    if (eslesmeFiltre.durum) params.durum = eslesmeFiltre.durum
    const res = await tedarikAPI.eslesmeler(params)
    const veri = res?.data || {}
    eslesmeListe.value = Array.isArray(veri.content) ? veri.content : []
    eslesmeToplamSayfa.value = Number(veri.totalPages) || 0
    eslesmeYuklendi = true
  } catch (e) {
    eslesmeHata.value = hataMetni(e, t('tedarik.eslesmeListeHata'))
    eslesmeListe.value = []
    eslesmeToplamSayfa.value = 0
  } finally {
    eslesmeYukleniyor.value = false
  }
}

const eslesmeFiltreDegisti = () => {
  eslesmeSayfa.value = 0
  acikFaturaId.value = null
  eslesmeListeYukle()
}

const eslesmeFiltreTemizle = () => {
  eslesmeFiltre.q = ''
  eslesmeFiltre.durum = ''
  eslesmeSayfa.value = 0
  acikFaturaId.value = null
  eslesmeListeYukle()
}

const eslesmeSayfaDegistir = (yeni) => {
  if (yeni < 0 || (eslesmeToplamSayfa.value && yeni >= eslesmeToplamSayfa.value)) return
  eslesmeSayfa.value = yeni
  acikFaturaId.value = null
  eslesmeListeYukle()
}

const faturaGoster = (siparisId) => {
  acikFaturaId.value = acikFaturaId.value === siparisId ? null : siparisId
}

watch(
  () => eslesmeFiltre.q,
  () => {
    if (eslesmeZamanlayici) clearTimeout(eslesmeZamanlayici)
    eslesmeZamanlayici = setTimeout(() => {
      eslesmeSayfa.value = 0
      eslesmeListeYukle()
    }, 350)
  }
)

/* ------------------------- Tedarikci puanlari ------------------------- */
const tedarikciListe = ref([])
const tedarikciYukleniyor = ref(false)
const tedarikciHata = ref('')
const puanArama = ref('')
let puanZamanlayici = null

const tedarikcileriYukle = async () => {
  tedarikciYukleniyor.value = true
  tedarikciHata.value = ''
  try {
    const params = {}
    if (puanArama.value?.trim()) params.q = puanArama.value.trim()
    const res = await tedarikAPI.tedarikciler(params)
    tedarikciListe.value = Array.isArray(res?.data) ? res.data : []
    puanYuklendi = true
  } catch (e) {
    tedarikciHata.value = hataMetni(e, t('tedarik.puanListeHata'))
    tedarikciListe.value = []
  } finally {
    tedarikciYukleniyor.value = false
  }
}

watch(puanArama, () => {
  if (puanZamanlayici) clearTimeout(puanZamanlayici)
  puanZamanlayici = setTimeout(() => {
    tedarikcileriYukle()
  }, 350)
})

const puanMetni = (puan) =>
  formatSayi(Number(puan) || 0, { minimumFractionDigits: 1, maximumFractionDigits: 1 })

const yuvarlakPuan = (puan) => Math.round(Number(puan) || 0)

const puanSecenekleri = [1, 2, 3, 4, 5].map((n) => ({ value: n, label: String(n) }))

const puanRfqListe = ref([])
const puanRfqYukleniyor = ref(false)
let puanRfqYuklendi = false

const puanRfqListesiniYukle = async () => {
  if (puanRfqYuklendi || puanRfqYukleniyor.value) return
  puanRfqYukleniyor.value = true
  try {
    const res = await tedarikAPI.rfqListe({ sayfa: 0, boyut: 100 })
    const veri = res?.data || {}
    puanRfqListe.value = Array.isArray(veri.content) ? veri.content : []
    puanRfqYuklendi = true
  } catch (e) {
    puanRfqListe.value = []
  } finally {
    puanRfqYukleniyor.value = false
  }
}

const puanRfqSecenekleri = computed(() =>
  puanRfqListe.value.map((rfq) => ({
    id: rfq.id,
    etiket: `${rfq.rfqNo || ''} - ${rfq.baslik || ''}`
  }))
)

/* Puan ver */
const puanFormGorunur = ref(false)
const puanKaydediliyor = ref(false)
const puanFormHata = ref('')
const puanForm = reactive({ cariId: null, ad: '', puan: null, not: '', rfqId: null })

const puanVerAc = (tedarikci) => {
  puanForm.cariId = tedarikci.cariId ?? null
  puanForm.ad = tedarikci.ad || ''
  puanForm.puan = null
  puanForm.not = ''
  puanForm.rfqId = null
  puanFormHata.value = ''
  puanFormGorunur.value = true
  puanRfqListesiniYukle()
}

const puanKaydet = async () => {
  if (puanKaydediliyor.value) return
  const puan = Number(puanForm.puan)
  puanFormHata.value = ''
  if (!Number.isFinite(puan) || puan < 1 || puan > 5) {
    puanFormHata.value = t('tedarik.puanDegerZorunlu')
    return
  }
  puanKaydediliyor.value = true
  try {
    await tedarikAPI.tedarikciPuanOlustur({
      cariId: puanForm.cariId,
      rfqId: puanForm.rfqId ?? null,
      puan,
      not: String(puanForm.not || '').trim() || null
    })
    puanFormGorunur.value = false
    toastBildirim.basarili(t('tedarik.puanKaydedildi'))
    await tedarikcileriYukle()
  } catch (e) {
    puanFormHata.value = hataMetni(e, t('tedarik.puanKaydetHata'))
  } finally {
    puanKaydediliyor.value = false
  }
}

/* Puan gecmisi */
const puanGecmis = reactive({
  gorunur: false,
  cariId: null,
  ad: '',
  sayfa: 0,
  toplamSayfa: 0,
  liste: [],
  yukleniyor: false,
  hata: ''
})

const puanGecmisiYukle = async () => {
  if (puanGecmis.cariId == null) return
  puanGecmis.yukleniyor = true
  puanGecmis.hata = ''
  try {
    const res = await tedarikAPI.tedarikciPuanlari({
      cariId: puanGecmis.cariId,
      sayfa: puanGecmis.sayfa,
      boyut: 20
    })
    const veri = res?.data || {}
    puanGecmis.liste = Array.isArray(veri.content) ? veri.content : []
    puanGecmis.toplamSayfa = Number(veri.totalPages) || 0
  } catch (e) {
    puanGecmis.hata = hataMetni(e, t('tedarik.puanGecmisHata'))
    puanGecmis.liste = []
    puanGecmis.toplamSayfa = 0
  } finally {
    puanGecmis.yukleniyor = false
  }
}

const puanGecmisAc = (tedarikci) => {
  puanGecmis.cariId = tedarikci.cariId ?? null
  puanGecmis.ad = tedarikci.ad || ''
  puanGecmis.sayfa = 0
  puanGecmis.liste = []
  puanGecmis.toplamSayfa = 0
  puanGecmis.hata = ''
  puanGecmis.gorunur = true
  puanGecmisiYukle()
}

const puanGecmisSayfaDegistir = (yeni) => {
  if (yeni < 0 || (puanGecmis.toplamSayfa && yeni >= puanGecmis.toplamSayfa)) return
  puanGecmis.sayfa = yeni
  puanGecmisiYukle()
}

onMounted(() => {
  rfqOzetYukle()
  rfqListeYukle()
})

onUnmounted(() => {
  if (cariZamanlayici) clearTimeout(cariZamanlayici)
  if (rfqZamanlayici) clearTimeout(rfqZamanlayici)
  if (cerceveZamanlayici) clearTimeout(cerceveZamanlayici)
  if (eslesmeZamanlayici) clearTimeout(eslesmeZamanlayici)
  if (puanZamanlayici) clearTimeout(puanZamanlayici)
})
</script>

<style scoped>
.td-sayfa {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
  min-width: 0;
}
.td-sekmeler {
  display: flex;
  gap: var(--space-1);
  border-bottom: 1px solid var(--border);
  overflow-x: auto;
}
.td-sekme {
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
.td-sekme:hover {
  color: var(--text-primary);
}
.td-sekme--aktif {
  color: var(--accent-text);
  border-bottom-color: var(--accent);
  font-weight: var(--weight-semibold);
}
.td-sekme:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.td-panel {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  min-width: 0;
}
.td-kpi-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: var(--space-3);
}
.td-arac-cubugu {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: var(--space-2);
  flex-wrap: wrap;
}
.td-filtreler {
  display: grid;
  grid-template-columns: minmax(200px, 1fr) minmax(160px, 220px) auto;
  gap: var(--space-3);
  align-items: end;
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
}
.td-filtreler--tek {
  grid-template-columns: minmax(220px, 420px);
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
.td-hata {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-wrap: wrap;
  margin: 0;
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--danger-border);
  border-radius: var(--radius-md);
  background: var(--danger-soft);
  color: var(--danger-on-soft);
  font-size: var(--font-sm);
}
.td-hata span {
  flex: 1 1 200px;
  min-width: 0;
  overflow-wrap: anywhere;
}
.td-iskelet {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.td-liste {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.td-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
  min-width: 0;
}
.td-kart-ust {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.td-kart-baslik {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
}
.td-no {
  font-size: var(--font-xs);
  font-weight: var(--weight-bold);
  color: var(--accent-text);
  font-variant-numeric: tabular-nums;
}
.td-ad {
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.td-tutar {
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}
.td-tutar-grup {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: var(--space-1);
  min-width: 0;
}
.td-tutar-alt {
  font-size: var(--font-xs);
  color: var(--text-secondary);
  font-variant-numeric: tabular-nums;
}
.td-etiketler {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  flex-wrap: wrap;
}
.td-kart-meta {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-wrap: wrap;
  font-size: var(--font-xs);
  color: var(--text-secondary);
}
.td-meta {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  min-width: 0;
  overflow-wrap: anywhere;
}
.td-meta i {
  color: var(--text-muted);
}
.td-kart-aksiyonlar {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
  padding-top: var(--space-2);
  border-top: 1px solid var(--border);
}
.td-sayfalama {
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
.td-tablo-alan {
  overflow-x: auto;
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
}
.td-tablo {
  width: 100%;
  border-collapse: collapse;
  font-size: var(--font-sm);
}
.td-tablo th,
.td-tablo td {
  padding: var(--space-2) var(--space-3);
  border-bottom: 1px solid var(--border);
  text-align: left;
  vertical-align: top;
}
.td-tablo tbody tr:last-child > td {
  border-bottom: 0;
}
.td-tablo thead th {
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  color: var(--text-muted);
  white-space: nowrap;
}
.td-tablo--ic {
  margin: 0;
}
.td-hucre-alt {
  display: block;
  font-size: var(--font-xs);
  color: var(--text-muted);
  font-variant-numeric: tabular-nums;
}
.td-sayi {
  text-align: right;
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}
.td-fark--farkli {
  color: var(--danger-text);
  font-weight: var(--weight-semibold);
}
.td-fark--sifir {
  color: var(--success-text);
  font-weight: var(--weight-semibold);
}
.td-fatura-satir > td {
  background: var(--bg-secondary);
  padding: var(--space-3);
}
.td-durum {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-4);
  color: var(--text-secondary);
  font-size: var(--font-sm);
}
.td-detay-ust {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.td-detay-aciklama {
  margin: 0;
  font-size: var(--font-sm);
  line-height: 1.55;
  color: var(--text-secondary);
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}
.td-detay-aksiyonlar {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
}
.td-bolum-baslik {
  margin: var(--space-3) 0 0;
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
}
.td-basari {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--success-border);
  border-radius: var(--radius-md);
  background: var(--success-soft);
  color: var(--success-on-soft);
  font-size: var(--font-sm);
}
.td-link {
  color: var(--accent-text);
  font-weight: var(--weight-semibold);
  text-decoration: underline;
  min-height: var(--dokunma-hedef);
  display: inline-flex;
  align-items: center;
}
.td-bos-metin {
  margin: 0;
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.td-link-listesi {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.td-link-satir {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  padding: var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
}
.td-link-ust {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-2);
  flex-wrap: wrap;
  font-size: var(--font-sm);
  color: var(--text-primary);
}
.td-link-kutu {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
}
.td-link-url {
  flex: 1 1 240px;
  min-width: 0;
  padding: var(--space-2) var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: var(--bg-card);
  font-size: var(--font-xs);
  color: var(--text-secondary);
  overflow-wrap: anywhere;
}
.td-link-ac {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  min-height: var(--dokunma-hedef);
  padding: 0 var(--space-2);
  font-size: var(--font-sm);
  color: var(--accent-text);
  text-decoration: none;
}
.td-link-ac:hover {
  text-decoration: underline;
}
.td-matris-teklif {
  min-width: 150px;
}
.td-matris-cari {
  display: block;
  font-size: var(--font-sm);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
}
.td-matris-para {
  display: block;
  font-size: var(--font-xs);
  color: var(--text-muted);
  font-weight: var(--weight-medium);
}
.td-matris-kalem {
  text-align: left;
  font-weight: var(--weight-medium);
  color: var(--text-primary);
  min-width: 180px;
}
.td-matris-miktar {
  display: block;
  font-size: var(--font-xs);
  font-weight: var(--weight-medium);
  color: var(--text-muted);
}
.td-matris-hucre {
  white-space: normal;
}
.td-matris-fiyat {
  display: block;
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
}
.td-matris-toplam {
  display: block;
  font-size: var(--font-xs);
  color: var(--text-secondary);
}
.td-matris-en-iyi {
  background: var(--success-soft);
  box-shadow: inset 0 0 0 1px var(--success-border);
}
.td-en-iyi-rozet {
  display: inline-block;
  margin-top: var(--space-1);
  padding: 1px var(--space-2);
  border-radius: var(--radius-pill);
  background: var(--success-soft);
  color: var(--success-on-soft);
  font-size: var(--font-2xs);
  font-weight: var(--weight-bold);
}
.td-fieldset {
  margin: 0;
  padding: var(--space-3) var(--space-4) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  min-width: 0;
}
.td-legend {
  padding: 0 var(--space-2);
  font-size: var(--font-sm);
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
}
.td-kalem-satir {
  display: grid;
  grid-template-columns: minmax(160px, 2fr) repeat(3, minmax(90px, 1fr)) auto;
  gap: var(--space-2);
  align-items: center;
}
.td-kalem-satir--5 {
  grid-template-columns: minmax(150px, 2fr) minmax(80px, 1fr) minmax(90px, 1fr) minmax(80px, 1fr) minmax(90px, 1fr) auto;
}
.td-cari-arama,
.td-cari-secim {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
}
.td-cari-secim {
  width: 100%;
}
.td-cari-select {
  flex: 1 1 100%;
}
.td-cari-sonuc {
  list-style: none;
  margin: 0;
  padding: 0;
  max-height: 200px;
  overflow-y: auto;
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: var(--bg-card);
}
.td-cari-satir {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-2);
  padding: var(--space-1) var(--space-3);
  border-bottom: 1px solid var(--border);
  font-size: var(--font-sm);
  color: var(--text-primary);
}
.td-cari-satir:last-child {
  border-bottom: 0;
}
.td-cari-ad {
  min-width: 0;
  overflow-wrap: anywhere;
}
.td-secili-listesi {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
  align-items: center;
}
.td-cip {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  min-height: var(--dokunma-hedef);
  padding: 0 var(--space-1) 0 var(--space-3);
  border: 1px solid var(--accent-border);
  border-radius: var(--radius-pill);
  background: var(--accent-soft);
  color: var(--text-primary);
  font-size: var(--font-xs);
}
.td-cip-kaldir {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: var(--dokunma-hedef);
  min-height: var(--dokunma-hedef);
  border: 0;
  background: transparent;
  color: var(--text-secondary);
  cursor: pointer;
}
.td-cip-kaldir:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.td-kullanim-form {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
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
.detay-alan--genis {
  grid-column: 1 / -1;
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
.detay-icerik {
  white-space: pre-wrap;
  line-height: 1.5;
}
.td-yildizlar {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  font-size: var(--font-sm);
  color: var(--warning);
}
.td-puan-deger {
  margin-left: var(--space-1);
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
  font-variant-numeric: tabular-nums;
}
.td-puan-gecmis {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.td-puan-satir {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  padding: var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
}
.td-puan-ust {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
  font-size: var(--font-sm);
  color: var(--text-primary);
}
.td-puan-not {
  margin: 0;
  font-size: var(--font-sm);
  line-height: 1.5;
  color: var(--text-secondary);
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}
.td-puan-meta {
  font-size: var(--font-xs);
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
@media (max-width: 900px) {
  .td-kpi-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .td-filtreler {
    grid-template-columns: 1fr;
  }
  .td-filtreler .filtre-alan--temizle {
    justify-self: start;
  }
  .td-kalem-satir,
  .td-kalem-satir--5 {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
@media (max-width: 640px) {
  .form-iki-kolon,
  .detay-grid {
    grid-template-columns: 1fr;
  }
  .td-kart-aksiyonlar :deep(.p-button),
  .td-detay-aksiyonlar :deep(.p-button) {
    min-height: var(--dokunma-hedef);
  }
}
@media (prefers-reduced-motion: reduce) {
  .td-sekme {
    transition: none;
  }
}
</style>
