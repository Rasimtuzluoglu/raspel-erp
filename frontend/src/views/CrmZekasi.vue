<template>
  <div class="zeka-sayfa">
    <PageHeader
      :title="t('crmZeka.title')"
      :subtitle="t('crmZeka.subtitle')"
      icon="pi pi-sparkles"
    >
      <template #actions>
        <Button
          v-if="isAdmin"
          :label="t('crmZeka.yenile')"
          icon="pi pi-refresh"
          outlined
          :loading="yenileniyor"
          data-test="zeka-yenile"
          @click="yenileVeri"
        />
        <Button
          :label="t('crmZeka.sekmeMusteriler')"
          icon="pi pi-users"
          outlined
          data-test="zeka-musterilere-git"
          @click="sekmeSec('musteriler')"
        />
      </template>
    </PageHeader>

    <!-- Hata/iskelet + KPI bandi -->
    <div
      v-if="ozetHata"
      class="zeka-hata-serit"
      role="alert"
      data-test="zeka-genel-hata"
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
        @click="genelYukle"
      />
    </div>

    <div
      v-if="ozetYukleniyor && !ozet"
      class="zeka-iskelet"
      aria-hidden="true"
    >
      <SkeletonLoader
        :count="1"
        height="72px"
      />
      <SkeletonLoader
        :count="1"
        height="72px"
      />
    </div>
    <div
      v-else
      class="kpi-grid"
      data-test="zeka-kpi"
    >
      <KpiKart
        :baslik="t('crmZeka.kpiMusteri')"
        :deger="ozet?.musteriSayisi ?? 0"
        icon="pi pi-users"
        :para-birimi="false"
        ton="vurgu"
      />
      <KpiKart
        :baslik="t('crmZeka.kpiRiskliYuksek')"
        :deger="ozet?.riskliYuksekSayisi ?? 0"
        icon="pi pi-exclamation-triangle"
        :para-birimi="false"
        ton="tehlike"
      />
      <KpiKart
        :baslik="t('crmZeka.kpiRiskliOrta')"
        :deger="ozet?.riskliOrtaSayisi ?? 0"
        icon="pi pi-exclamation-circle"
        :para-birimi="false"
        ton="uyari"
      />
      <KpiKart
        :baslik="t('crmZeka.kpiAcikRiskGorevi')"
        :deger="ozet?.acikRiskGoreviSayisi ?? 0"
        icon="pi pi-flag"
        :para-birimi="false"
        ton="uyari"
      />
      <KpiKart
        :baslik="t('crmZeka.kpiAcikSikayet')"
        :deger="ozet?.acikSikayetSayisi ?? 0"
        icon="pi pi-exclamation-circle"
        :para-birimi="false"
        ton="tehlike"
      />
      <KpiKart
        :baslik="t('crmZeka.kpiNpsCsat')"
        :deger="0"
        icon="pi pi-smile"
        :para-birimi="false"
        ton="bilgi"
      >
        <template #deger>
          <span class="kpi-metin-metin">{{ npsCsatMetni }}</span>
        </template>
      </KpiKart>
      <KpiKart
        :baslik="t('crmZeka.kpiTeklifDonusum')"
        :deger="ozet?.teklifDonusumOrani ?? 0"
        icon="pi pi-percentage"
        :bicim="'yuzde'"
        ton="bilgi"
      />
      <KpiKart
        :baslik="t('crmZeka.kpiToplamCiro')"
        :deger="ozet?.toplamCiro ?? 0"
        icon="pi pi-chart-line"
        ton="basari"
      />
      <KpiKart
        :baslik="t('crmZeka.kpiBrutKar')"
        :deger="ozet?.brutKar ?? 0"
        icon="pi pi-wallet"
        ton="basari"
      />
      <KpiKart
        :baslik="t('crmZeka.kpiOrtalamaSepet')"
        :deger="ozet?.ortalamaSiparisTutari ?? 0"
        icon="pi pi-shopping-cart"
        ton="vurgu"
      />
    </div>
    <p
      v-if="ozet?.hesaplamaTarihi"
      class="zeka-hesaplama"
    >
      {{ t('crmZeka.hesaplamaTarihi', { tarih: formatTarihSaat(ozet.hesaplamaTarihi) }) }}
    </p>

    <!-- Sekmeler -->
    <div
      class="zeka-sekmeler"
      role="tablist"
      :aria-label="t('crmZeka.title')"
    >
      <button
        v-for="s in sekmeler"
        :id="`zeka-tab-${s.id}`"
        :key="s.id"
        type="button"
        role="tab"
        class="zeka-sekme"
        :class="{ 'zeka-sekme--aktif': aktifSekme === s.id }"
        :aria-selected="aktifSekme === s.id ? 'true' : 'false'"
        :aria-controls="`zeka-panel-${s.id}`"
        :tabindex="aktifSekme === s.id ? 0 : -1"
        :data-test="`zeka-tab-${s.id}`"
        @click="sekmeSec(s.id)"
        @keydown.right.prevent="sekmeKaydir(1)"
        @keydown.left.prevent="sekmeKaydir(-1)"
      >
        <i
          :class="s.icon"
          aria-hidden="true"
        />
        {{ s.label }}
      </button>
    </div>

    <section
      :id="`zeka-panel-${aktifSekme}`"
      class="zeka-panel"
      role="tabpanel"
      :aria-labelledby="`zeka-tab-${aktifSekme}`"
    >
      <!-- GENEL BAKIS -->
      <div
        v-if="aktifSekme === 'genel'"
        class="zeka-icerik"
      >
        <section class="zeka-bolum">
          <div class="bolum-ust">
            <h2 class="bolum-baslik">
              {{ t('crmZeka.riskBaslik') }}
            </h2>
          </div>
          <p
            class="uyari-serit"
            role="note"
            data-test="zeka-risk-uyari"
          >
            <i
              class="pi pi-info-circle"
              aria-hidden="true"
            />
            <span>{{ t('crmZeka.riskUyari') }}</span>
          </p>
          <div
            v-if="riskYukleniyor"
            class="bolum-iskelet"
          >
            <SkeletonLoader
              :count="4"
              height="22px"
            />
          </div>
          <EmptyState
            v-else-if="!riskSinyalleri.length"
            kompakt
            icon="pi pi-shield"
            :message="t('crmZeka.riskBos')"
          />
          <div
            v-else
            class="tablo-kaydir"
          >
            <table
              class="zeka-tablo"
              data-test="zeka-risk-tablosu"
            >
              <thead>
                <tr>
                  <th scope="col">
                    {{ t('crmZeka.sutunMusteri') }}
                  </th>
                  <th scope="col">
                    {{ t('crmZeka.sutunSeviye') }}
                  </th>
                  <th scope="col">
                    {{ t('crmZeka.sutunSkor') }}
                  </th>
                  <th scope="col">
                    {{ t('crmZeka.sutunGecikme') }}
                  </th>
                  <th scope="col">
                    {{ t('crmZeka.sutunGerekce') }}
                  </th>
                  <th scope="col">
                    {{ t('crmZeka.sutunDurum') }}
                  </th>
                  <th scope="col">
                    {{ t('crmZeka.sutunGorev') }}
                  </th>
                  <th scope="col">
                    {{ t('common.actions') }}
                  </th>
                </tr>
              </thead>
              <tbody>
                <tr
                  v-for="sinyal in riskSinyalleri"
                  :key="sinyal.id"
                  data-test="zeka-risk-satiri"
                >
                  <td>
                    <button
                      type="button"
                      class="musteri-link"
                      :aria-label="t('crmZeka.musteriDetayAc', { ad: sinyal.cariAd || `#${sinyal.cariHesapId}` })"
                      @click="musteriAc(sinyal.cariHesapId)"
                    >
                      {{ sinyal.cariAd || `#${sinyal.cariHesapId}` }}
                    </button>
                    <span
                      v-if="sinyal.temsilciAd"
                      class="hucre-alt"
                    >{{ sinyal.temsilciAd }}</span>
                  </td>
                  <td>
                    <Tag
                      :value="seviyeEtiketi(sinyal.seviye)"
                      :severity="seviyeSeverity(sinyal.seviye)"
                    />
                  </td>
                  <td>{{ sinyal.skor ?? '-' }}</td>
                  <td>{{ carpan(sinyal.gecikmeOrani) }}</td>
                  <td class="hucre-gerekce">
                    {{ sinyal.gerekceler?.length ? sinyal.gerekceler.join(' · ') : '-' }}
                  </td>
                  <td>
                    {{ riskDurumEtiketi(sinyal.durum) }}
                  </td>
                  <td>
                    <span
                      v-if="sinyal.gorevId"
                      class="gorev-etiket"
                    >
                      <i
                        class="pi pi-flag"
                        aria-hidden="true"
                      />
                      {{ t('crmZeka.gorevVar', { baslik: sinyal.gorevBaslik || `#${sinyal.gorevId}` }) }}
                    </span>
                    <span
                      v-else
                      class="hucre-alt"
                    >{{ t('crmZeka.gorevYok') }}</span>
                  </td>
                  <td>
                    <Button
                      v-if="sinyal.durum === 'ACIK' || sinyal.durum === 'GOREVLENDIRILDI'"
                      :label="t('crmZeka.yoksay')"
                      icon="pi pi-ban"
                      size="small"
                      outlined
                      severity="secondary"
                      data-test="zeka-risk-yoksay"
                      @click="yoksayAc(sinyal)"
                    />
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </section>

        <div class="genel-grid">
          <section class="zeka-bolum">
            <div class="bolum-ust">
              <h2 class="bolum-baslik">
                {{ t('crmZeka.bugunAranacaklar') }}
              </h2>
            </div>
            <EmptyState
              v-if="!bugunAranacaklar.length"
              kompakt
              icon="pi pi-phone"
              :message="t('crmZeka.bugunAranacaklarBos')"
            />
            <ul
              v-else
              class="kart-liste"
              data-test="zeka-bugun-liste"
            >
              <li
                v-for="(m, i) in bugunAranacaklar"
                :key="m.cariHesapId ?? i"
                class="liste-kart"
              >
                <button
                  type="button"
                  class="musteri-link"
                  :aria-label="t('crmZeka.musteriDetayAc', { ad: m.cariAd || `#${m.cariHesapId}` })"
                  @click="musteriAc(m.cariHesapId)"
                >
                  {{ m.cariAd || `#${m.cariHesapId}` }}
                </button>
                <div class="liste-kart-alt">
                  <Tag
                    v-if="m.riskSeviyesi"
                    :value="seviyeEtiketi(m.riskSeviyesi)"
                    :severity="seviyeSeverity(m.riskSeviyesi)"
                  />
                  <span class="hucre-alt">{{ t('crmZeka.gecikmeGun', { gun: gun(m.gecenGun) }) }}</span>
                </div>
              </li>
            </ul>
          </section>

          <section class="zeka-bolum">
            <div class="bolum-ust">
              <h2 class="bolum-baslik">
                {{ t('crmZeka.yaklasanOzelGunler') }}
              </h2>
            </div>
            <EmptyState
              v-if="!yaklasanOzelGunler.length"
              kompakt
              icon="pi pi-gift"
              :message="t('crmZeka.ozelGunBos')"
            />
            <ul
              v-else
              class="kart-liste"
              data-test="zeka-ozelgun-liste"
            >
              <li
                v-for="(o, i) in yaklasanOzelGunler"
                :key="`${o.cariHesapId}-${o.tur}-${i}`"
                class="liste-kart"
              >
                <button
                  type="button"
                  class="musteri-link"
                  :aria-label="t('crmZeka.musteriDetayAc', { ad: o.cariAd || `#${o.cariHesapId}` })"
                  @click="musteriAc(o.cariHesapId)"
                >
                  {{ o.cariAd || `#${o.cariHesapId}` }}
                </button>
                <div class="liste-kart-alt">
                  <Tag
                    :value="o.tur === 'DOGUM_GUNU' ? t('crmZeka.dogumGunu') : t('crmZeka.ozelGun')"
                    :severity="o.tur === 'DOGUM_GUNU' ? 'info' : 'warning'"
                  />
                  <span class="hucre-alt">{{ o.ad || '' }} · {{ formatTarih(o.tarih) }}</span>
                  <span class="hucre-vurgu">
                    {{ Number(o.kalanGun) <= 0 ? t('crmZeka.bugun') : t('crmZeka.kalanGun', { gun: gun(o.kalanGun) }) }}
                  </span>
                </div>
              </li>
            </ul>
          </section>
        </div>

        <section class="zeka-bolum">
          <div class="bolum-ust">
            <h2 class="bolum-baslik">
              {{ t('crmZeka.segmentOzet') }}
            </h2>
            <Button
              :label="t('crmZeka.tumSegmentler')"
              icon="pi pi-arrow-right"
              icon-pos="right"
              size="small"
              text
              @click="sekmeSec('segmentler')"
            />
          </div>
          <EmptyState
            v-if="!segmentOzetleri.length"
            kompakt
            icon="pi pi-chart-pie"
            :message="t('crmZeka.segmentBos')"
          />
          <div
            v-else
            class="segment-grid"
          >
            <div
              v-for="seg in segmentOzetleri"
              :key="seg.segment"
              class="segment-kart"
            >
              <div class="segment-kart-ust">
                <strong>{{ segmentEtiketi(seg.segment) }}</strong>
                <span class="hucre-alt">{{ t('crmZeka.segmentAdet', { n: seg.adet ?? 0 }) }}</span>
              </div>
              <dl class="segment-metrikler">
                <div>
                  <dt>{{ t('crmZeka.toplamCiro') }}</dt>
                  <dd>{{ formatCurrency(seg.toplamCiro) }}</dd>
                </div>
                <div>
                  <dt>{{ t('crmZeka.brutKar') }}</dt>
                  <dd>{{ formatCurrency(seg.brutKar) }}</dd>
                </div>
                <div>
                  <dt>{{ t('crmZeka.ortalamaLtv') }}</dt>
                  <dd>{{ formatCurrency(seg.ortalamaLtv) }}</dd>
                </div>
                <div>
                  <dt>{{ t('crmZeka.riskliMusteri') }}</dt>
                  <dd>{{ seg.riskliSayisi ?? 0 }}</dd>
                </div>
              </dl>
            </div>
          </div>
        </section>
      </div>

      <!-- MUSTERILER -->
      <div
        v-else-if="aktifSekme === 'musteriler'"
        class="zeka-icerik"
      >
        <form
          class="filtre-serit"
          @submit.prevent="musteriFiltreUygula"
        >
          <div class="filtre-alan filtre-alan--genis">
            <label for="zeka-musteri-q">{{ t('crmZeka.arama') }}</label>
            <InputText
              id="zeka-musteri-q"
              v-model="musteriFiltre.q"
              :placeholder="t('crmZeka.aramaPlaceholder')"
              class="w-full"
              data-test="musteri-arama"
            />
          </div>
          <div class="filtre-alan">
            <label for="zeka-musteri-segment">{{ t('crmZeka.filtreSegment') }}</label>
            <Select
              id="zeka-musteri-segment"
              v-model="musteriFiltre.segment"
              :options="segmentFiltreSecenekleri"
              option-label="label"
              option-value="value"
              data-test="musteri-filtre-segment"
            />
          </div>
          <div class="filtre-alan">
            <label for="zeka-musteri-risk">{{ t('crmZeka.filtreRisk') }}</label>
            <Select
              id="zeka-musteri-risk"
              v-model="musteriFiltre.risk"
              :options="riskSecenekleri"
              option-label="label"
              option-value="value"
              data-test="musteri-filtre-risk"
            />
          </div>
          <div class="filtre-alan">
            <label for="zeka-musteri-temsilci">{{ t('crmZeka.filtreTemsilci') }}</label>
            <Select
              id="zeka-musteri-temsilci"
              v-model="musteriFiltre.temsilciId"
              :options="kullaniciSecenekleri"
              option-label="label"
              option-value="value"
              filter
              show-clear
              :placeholder="t('crmZeka.tumu')"
              data-test="musteri-filtre-temsilci"
            />
          </div>
          <div class="filtre-aksiyon">
            <Button
              type="submit"
              :label="t('crmZeka.arama')"
              icon="pi pi-search"
              data-test="musteri-ara"
            />
          </div>
        </form>

        <div
          v-if="musteriHata"
          class="zeka-hata-serit"
          role="alert"
        >
          <i
            class="pi pi-exclamation-triangle"
            aria-hidden="true"
          />
          <span>{{ musteriHata }}</span>
        </div>

        <div
          v-if="musteriYukleniyor"
          class="bolum-iskelet"
        >
          <SkeletonLoader
            :count="5"
            height="26px"
          />
        </div>
        <EmptyState
          v-else-if="!musteriListe.icerik.length"
          icon="pi pi-users"
          :message="t('crmZeka.musteriBos')"
        />
        <div
          v-else
          class="tablo-kaydir"
        >
          <table
            class="zeka-tablo"
            data-test="musteri-tablosu"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('crmZeka.sutunMusteri') }}
                </th>
                <th scope="col">
                  {{ t('crmZeka.segmentEtiket') }}
                </th>
                <th scope="col">
                  {{ t('crmZeka.riskEtiket') }}
                </th>
                <th scope="col">
                  {{ t('crmZeka.sonAlisveris') }}
                </th>
                <th scope="col">
                  {{ t('crmZeka.siklik') }}
                </th>
                <th scope="col">
                  {{ t('crmZeka.ortalamaSepet') }}
                </th>
                <th scope="col">
                  {{ t('crmZeka.ltv') }}
                </th>
                <th scope="col">
                  {{ t('crmZeka.karMarji') }}
                </th>
                <th scope="col">
                  {{ t('crmZeka.temsilci') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="m in musteriListe.icerik"
                :key="m.cariHesapId"
                class="satir-tiklanabilir"
                data-test="musteri-satiri"
                @click="musteriAc(m.cariHesapId)"
              >
                <td>
                  <button
                    type="button"
                    class="musteri-link"
                    :aria-label="t('crmZeka.musteriDetayAc', { ad: m.cariAd || `#${m.cariHesapId}` })"
                    @click.stop="musteriAc(m.cariHesapId)"
                  >
                    {{ m.cariAd || `#${m.cariHesapId}` }}
                  </button>
                </td>
                <td>
                  <span>{{ segmentEtiketi(m.segment) }}</span>
                  <span
                    v-if="m.segmentGerekce"
                    class="hucre-alt"
                  >{{ m.segmentGerekce }}</span>
                </td>
                <td>
                  <Tag
                    v-if="m.riskSeviyesi"
                    :value="seviyeEtiketi(m.riskSeviyesi)"
                    :severity="seviyeSeverity(m.riskSeviyesi)"
                    :title="m.riskGerekceleri?.join(' · ') || t('crmZeka.riskGerekce')"
                  />
                  <span class="hucre-alt">{{ m.riskSkoru ?? '-' }}</span>
                </td>
                <td>
                  <span>{{ formatTarih(m.sonAlisverisTarihi) }}</span>
                  <span class="hucre-alt">
                    {{ m.sonAlisverisTarihi ? t('crmZeka.gecenGun', { gun: gun(m.gecenGun) }) : t('crmZeka.hicAlisverisYok') }}
                  </span>
                </td>
                <td>{{ gun(m.ortalamaAlisverisAraligiGun) }}</td>
                <td>{{ formatCurrency(m.ortalamaSiparisTutari) }}</td>
                <td>
                  <span>{{ formatCurrency(m.ltvGerceklesen) }}</span>
                  <span class="hucre-alt">{{ t('crmZeka.ltvTahmini', { tutar: formatCurrency(m.ltvTahmini12Ay) }) }}</span>
                </td>
                <td>{{ yuzde(m.karMarjiYuzde) }}</td>
                <td>{{ m.temsilciAd || t('crmZeka.atanmamis') }}</td>
              </tr>
            </tbody>
          </table>
        </div>

        <div
          v-if="musteriListe.toplam > 0"
          class="sayfalama"
          data-test="musteri-sayfalama"
        >
          <span class="hucre-alt">
            {{ t('crmZeka.sayfaBilgi', { sayfa: musteriListe.sayfa + 1, toplamSayfa: musteriToplamSayfa, toplam: musteriListe.toplam }) }}
          </span>
          <div class="sayfalama-butonlar">
            <Button
              :label="t('crmZeka.oncekiSayfa')"
              icon="pi pi-angle-left"
              size="small"
              outlined
              :disabled="musteriListe.sayfa <= 0 || musteriYukleniyor"
              data-test="musteri-onceki"
              @click="musteriSayfaDegistir(-1)"
            />
            <Button
              :label="t('crmZeka.sonrakiSayfa')"
              icon="pi pi-angle-right"
              icon-pos="right"
              size="small"
              outlined
              :disabled="musteriListe.sayfa + 1 >= musteriToplamSayfa || musteriYukleniyor"
              data-test="musteri-sonraki"
              @click="musteriSayfaDegistir(1)"
            />
          </div>
        </div>
      </div>

      <!-- SEGMENTLER -->
      <div
        v-else-if="aktifSekme === 'segmentler'"
        class="zeka-icerik"
      >
        <div class="bolum-ust">
          <h2 class="bolum-baslik">
            {{ t('crmZeka.segmentBaslik') }}
          </h2>
        </div>
        <div
          v-if="segmentYukleniyor"
          class="bolum-iskelet"
        >
          <SkeletonLoader
            :count="4"
            height="24px"
          />
        </div>
        <EmptyState
          v-else-if="!segmentListesi.length"
          icon="pi pi-chart-pie"
          :message="t('crmZeka.segmentBos')"
        />
        <div
          v-else
          class="tablo-kaydir"
        >
          <table
            class="zeka-tablo"
            data-test="segment-tablosu"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('crmZeka.metrikSegment') }}
                </th>
                <th scope="col">
                  {{ t('crmZeka.musteriSayisi') }}
                </th>
                <th scope="col">
                  {{ t('crmZeka.toplamCiro') }}
                </th>
                <th scope="col">
                  {{ t('crmZeka.brutKar') }}
                </th>
                <th scope="col">
                  {{ t('crmZeka.ortalamaLtv') }}
                </th>
                <th scope="col">
                  {{ t('crmZeka.riskliMusteri') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="seg in segmentListesi"
                :key="seg.segment"
              >
                <td>{{ segmentEtiketi(seg.segment) }}</td>
                <td>{{ seg.adet ?? 0 }}</td>
                <td>{{ formatCurrency(seg.toplamCiro) }}</td>
                <td>{{ formatCurrency(seg.brutKar) }}</td>
                <td>{{ formatCurrency(seg.ortalamaLtv) }}</td>
                <td>{{ seg.riskliSayisi ?? 0 }}</td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <!-- KARLILIK -->
      <div
        v-else-if="aktifSekme === 'karlilik'"
        class="zeka-icerik"
      >
        <div class="bolum-ust">
          <div>
            <h2 class="bolum-baslik">
              {{ t('crmZeka.karlilikBaslik') }}
            </h2>
            <p class="bolum-aciklama">
              {{ t('crmZeka.karlilikAciklama') }}
            </p>
          </div>
        </div>
        <div class="filtre-serit">
          <div class="filtre-alan">
            <label for="zeka-karlilik-bas">{{ t('crmZeka.baslangic') }}</label>
            <DatePicker
              id="zeka-karlilik-bas"
              v-model="karlilikBaslangic"
              date-format="dd.mm.yy"
              :placeholder="t('crmZeka.baslangic')"
              data-test="karlilik-baslangic"
            />
          </div>
          <div class="filtre-alan">
            <label for="zeka-karlilik-bit">{{ t('crmZeka.bitis') }}</label>
            <DatePicker
              id="zeka-karlilik-bit"
              v-model="karlilikBitis"
              date-format="dd.mm.yy"
              :placeholder="t('crmZeka.bitis')"
              data-test="karlilik-bitis"
            />
          </div>
          <div class="filtre-aksiyon">
            <Button
              :label="t('crmZeka.uygula')"
              icon="pi pi-filter"
              :loading="karlilikYukleniyor"
              data-test="karlilik-uygula"
              @click="karlilikYukle"
            />
          </div>
        </div>
        <TarihAraligiUyarisi
          :baslangic="karlilikBaslangic"
          :bitis="karlilikBitis"
        />
        <p
          v-if="maliyetEksikVar"
          class="uyari-serit"
          role="status"
          data-test="karlilik-maliyet-uyari"
        >
          <i
            class="pi pi-exclamation-triangle"
            aria-hidden="true"
          />
          <span>{{ t('crmZeka.maliyetEksikUyari') }}</span>
        </p>
        <div
          v-if="karlilikYukleniyor"
          class="bolum-iskelet"
        >
          <SkeletonLoader
            :count="5"
            height="24px"
          />
        </div>
        <EmptyState
          v-else-if="!karlilikListe.length"
          icon="pi pi-chart-line"
          :message="t('crmZeka.karlilikBos')"
        />
        <div
          v-else
          class="tablo-kaydir"
        >
          <table
            class="zeka-tablo"
            data-test="karlilik-tablosu"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('crmZeka.sutunMusteri') }}
                </th>
                <th scope="col">
                  {{ t('crmZeka.temsilci') }}
                </th>
                <th scope="col">
                  {{ t('crmZeka.faturaSayisi') }}
                </th>
                <th scope="col">
                  {{ t('crmZeka.toplamCiro') }}
                </th>
                <th scope="col">
                  {{ t('crmZeka.maliyet') }}
                </th>
                <th scope="col">
                  {{ t('crmZeka.brutKar') }}
                </th>
                <th scope="col">
                  {{ t('crmZeka.karMarji') }}
                </th>
                <th scope="col">
                  {{ t('crmZeka.ortalamaSiparis') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="k in karlilikListe"
                :key="k.cariHesapId"
              >
                <td>
                  <button
                    type="button"
                    class="musteri-link"
                    :aria-label="t('crmZeka.musteriDetayAc', { ad: k.cariAd || `#${k.cariHesapId}` })"
                    @click="musteriAc(k.cariHesapId)"
                  >
                    {{ k.cariAd || `#${k.cariHesapId}` }}
                  </button>
                  <Tag
                    v-if="k.maliyetVerisiTam === false"
                    class="etiket-satir-ici"
                    :value="t('crmZeka.maliyetEksik')"
                    severity="warning"
                  />
                </td>
                <td>{{ k.temsilciAd || t('crmZeka.atanmamis') }}</td>
                <td>{{ k.faturaSayisi ?? 0 }}</td>
                <td>{{ formatCurrency(k.toplamCiro) }}</td>
                <td>{{ formatCurrency(k.toplamMaliyet) }}</td>
                <td>{{ formatCurrency(k.brutKar) }}</td>
                <td>{{ yuzde(k.karMarjiYuzde) }}</td>
                <td>{{ formatCurrency(k.ortalamaSiparisTutari) }}</td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <!-- TEMSILCI PERFORMANSI -->
      <div
        v-else-if="aktifSekme === 'temsilciler'"
        class="zeka-icerik"
      >
        <div class="bolum-ust">
          <h2 class="bolum-baslik">
            {{ t('crmZeka.temsilciBaslik') }}
          </h2>
        </div>
        <div class="filtre-serit">
          <div class="filtre-alan">
            <label for="zeka-temsilci-bas">{{ t('crmZeka.baslangic') }}</label>
            <DatePicker
              id="zeka-temsilci-bas"
              v-model="temsilciBaslangic"
              date-format="dd.mm.yy"
              :placeholder="t('crmZeka.baslangic')"
              data-test="temsilci-baslangic"
            />
          </div>
          <div class="filtre-alan">
            <label for="zeka-temsilci-bit">{{ t('crmZeka.bitis') }}</label>
            <DatePicker
              id="zeka-temsilci-bit"
              v-model="temsilciBitis"
              date-format="dd.mm.yy"
              :placeholder="t('crmZeka.bitis')"
              data-test="temsilci-bitis"
            />
          </div>
          <div class="filtre-aksiyon">
            <Button
              :label="t('crmZeka.uygula')"
              icon="pi pi-filter"
              :loading="temsilciRaporYukleniyor"
              data-test="temsilci-uygula"
              @click="temsilciYukle"
            />
          </div>
        </div>
        <TarihAraligiUyarisi
          :baslangic="temsilciBaslangic"
          :bitis="temsilciBitis"
        />
        <div
          v-if="temsilciRaporYukleniyor"
          class="bolum-iskelet"
        >
          <SkeletonLoader
            :count="5"
            height="24px"
          />
        </div>
        <EmptyState
          v-else-if="!temsilciRaporu.length"
          icon="pi pi-user-edit"
          :message="t('crmZeka.temsilciBos')"
        />
        <div
          v-else
          class="tablo-kaydir"
        >
          <table
            class="zeka-tablo"
            data-test="temsilci-tablosu"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('crmZeka.temsilci') }}
                </th>
                <th scope="col">
                  {{ t('crmZeka.musteriSayisi') }}
                </th>
                <th scope="col">
                  {{ t('crmZeka.riskliMusteriSayisi') }}
                </th>
                <th scope="col">
                  {{ t('crmZeka.toplamCiro') }}
                </th>
                <th scope="col">
                  {{ t('crmZeka.brutKar') }}
                </th>
                <th scope="col">
                  {{ t('crmZeka.riskGoreviTamamlama') }}
                </th>
                <th scope="col">
                  {{ t('crmZeka.ziyaretPlanlananSayi') }}
                </th>
                <th scope="col">
                  {{ t('crmZeka.ziyaretTamamlananSayi') }}
                </th>
                <th scope="col">
                  {{ t('crmZeka.teklifDonusum') }}
                </th>
                <th scope="col">
                  {{ t('crmZeka.acikSikayet') }}
                </th>
                <th scope="col">
                  {{ t('crmZeka.ortalamaNps') }}
                </th>
                <th scope="col">
                  {{ t('crmZeka.ortalamaCsat') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="tp in temsilciRaporu"
                :key="tp.temsilciId"
              >
                <td>{{ tp.temsilciAd || `#${tp.temsilciId}` }}</td>
                <td>{{ tp.musteriSayisi ?? 0 }}</td>
                <td>{{ tp.riskliMusteriSayisi ?? 0 }}</td>
                <td>{{ formatCurrency(tp.toplamCiro) }}</td>
                <td>
                  <span>{{ formatCurrency(tp.brutKar) }}</span>
                  <span class="hucre-alt">{{ yuzde(tp.karMarjiYuzde) }}</span>
                </td>
                <td>
                  <span>{{ yuzde(tp.riskGorevTamamlamaOrani) }}</span>
                  <span class="hucre-alt">{{ t('crmZeka.gorevTamamOran', { tamam: tp.tamamlananRiskGoreviSayisi ?? 0, toplam: tp.riskGoreviSayisi ?? 0 }) }}</span>
                </td>
                <td>{{ tp.planlananZiyaretSayisi ?? 0 }}</td>
                <td>{{ tp.tamamlananZiyaretSayisi ?? 0 }}</td>
                <td>
                  <span>{{ yuzde(tp.teklifDonusumOrani) }}</span>
                  <span class="hucre-alt">{{ t('crmZeka.gorevTamamOran', { tamam: tp.donusanTeklifSayisi ?? 0, toplam: tp.teklifSayisi ?? 0 }) }}</span>
                </td>
                <td>{{ tp.acikSikayetSayisi ?? 0 }}</td>
                <td>{{ sayiBicim(tp.ortalamaNps) }}</td>
                <td>{{ sayiBicim(tp.ortalamaCsat) }}</td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <!-- TEKLIF DONUSUMU -->
      <div
        v-else-if="aktifSekme === 'teklif'"
        class="zeka-icerik"
      >
        <div class="bolum-ust">
          <h2 class="bolum-baslik">
            {{ t('crmZeka.teklifBaslik') }}
          </h2>
        </div>
        <div class="filtre-serit">
          <div class="filtre-alan">
            <label for="zeka-teklif-bas">{{ t('crmZeka.baslangic') }}</label>
            <DatePicker
              id="zeka-teklif-bas"
              v-model="teklifBaslangic"
              date-format="dd.mm.yy"
              :placeholder="t('crmZeka.baslangic')"
              data-test="teklif-baslangic"
            />
          </div>
          <div class="filtre-alan">
            <label for="zeka-teklif-bit">{{ t('crmZeka.bitis') }}</label>
            <DatePicker
              id="zeka-teklif-bit"
              v-model="teklifBitis"
              date-format="dd.mm.yy"
              :placeholder="t('crmZeka.bitis')"
              data-test="teklif-bitis"
            />
          </div>
          <div class="filtre-aksiyon">
            <Button
              :label="t('crmZeka.uygula')"
              icon="pi pi-filter"
              :loading="teklifYukleniyor"
              data-test="teklif-uygula"
              @click="teklifYukle"
            />
          </div>
        </div>
        <TarihAraligiUyarisi
          :baslangic="teklifBaslangic"
          :bitis="teklifBitis"
        />
        <div
          v-if="teklifYukleniyor"
          class="bolum-iskelet"
        >
          <SkeletonLoader
            :count="4"
            height="22px"
          />
        </div>
        <template v-else>
          <div class="kpi-grid kpi-grid--teklif">
            <KpiKart
              :baslik="t('crmZeka.gonderilenTeklif')"
              :deger="teklifOzet?.toplamTeklifSayisi ?? teklifOzet?.gonderilenTeklifSayisi ?? 0"
              icon="pi pi-send"
              :para-birimi="false"
            />
            <KpiKart
              :baslik="t('crmZeka.donusanTeklif')"
              :deger="teklifOzet?.donusanTeklifSayisi ?? 0"
              icon="pi pi-check-circle"
              :para-birimi="false"
              ton="basari"
            />
            <KpiKart
              :baslik="t('crmZeka.donusumOrani')"
              :deger="teklifOzet?.donusumOrani ?? 0"
              icon="pi pi-percentage"
              :bicim="'yuzde'"
              ton="bilgi"
            />
            <KpiKart
              :baslik="t('crmZeka.tutarDonusumOrani')"
              :deger="teklifOzet?.tutarBazliDonusumOrani ?? 0"
              icon="pi pi-chart-line"
              :bicim="'yuzde'"
              ton="vurgu"
            />
            <KpiKart
              :baslik="t('crmZeka.ortalamaDonusumGun')"
              :deger="0"
              icon="pi pi-clock"
              :para-birimi="false"
            >
              <template #deger>
                <span class="kpi-metin-metin">{{ teklifOzet?.ortalamaDonusumGun != null ? t('crmZeka.donusumGunKisa', { gun: gun(teklifOzet.ortalamaDonusumGun) }) : '-' }}</span>
              </template>
            </KpiKart>
          </div>
          <EmptyState
            v-if="!teklifTemsilciler.length"
            icon="pi pi-file-edit"
            :message="t('crmZeka.teklifBos')"
          />
          <div
            v-else
            class="tablo-kaydir"
          >
            <table
              class="zeka-tablo"
              data-test="teklif-tablosu"
            >
              <thead>
                <tr>
                  <th scope="col">
                    {{ t('crmZeka.temsilci') }}
                  </th>
                  <th scope="col">
                    {{ t('crmZeka.gonderilenTeklif') }}
                  </th>
                  <th scope="col">
                    {{ t('crmZeka.donusanTeklif') }}
                  </th>
                  <th scope="col">
                    {{ t('crmZeka.donusumOrani') }}
                  </th>
                  <th scope="col">
                    {{ t('crmZeka.ortalamaDonusumGun') }}
                  </th>
                </tr>
              </thead>
              <tbody>
                <tr
                  v-for="temsilci in teklifTemsilciler"
                  :key="temsilci.temsilciId"
                >
                  <td>{{ temsilci.temsilciAd || `#${temsilci.temsilciId}` }}</td>
                  <td>{{ temsilci.gonderilen ?? 0 }}</td>
                  <td>{{ temsilci.donusan ?? 0 }}</td>
                  <td>{{ yuzde(temsilci.donusumOrani) }}</td>
                  <td>{{ temsilci.ortalamaDonusumGun != null ? t('crmZeka.donusumGunKisa', { gun: gun(temsilci.ortalamaDonusumGun) }) : '-' }}</td>
                </tr>
              </tbody>
            </table>
          </div>
        </template>
      </div>

      <!-- ZIYARET TAKVIMI -->
      <div
        v-else-if="aktifSekme === 'ziyaretler'"
        class="zeka-icerik"
      >
        <div class="bolum-ust">
          <h2 class="bolum-baslik">
            {{ t('crmZeka.ziyaretBaslik') }}
          </h2>
          <Button
            :label="t('crmZeka.yeniZiyaret')"
            icon="pi pi-plus"
            data-test="ziyaret-yeni"
            @click="ziyaretDialogAc()"
          />
        </div>
        <div class="filtre-serit">
          <div class="filtre-alan">
            <label for="zeka-ziyaret-bas">{{ t('crmZeka.baslangic') }}</label>
            <DatePicker
              id="zeka-ziyaret-bas"
              v-model="ziyaretBaslangic"
              date-format="dd.mm.yy"
              :placeholder="t('crmZeka.baslangic')"
              data-test="ziyaret-baslangic"
            />
          </div>
          <div class="filtre-alan">
            <label for="zeka-ziyaret-bit">{{ t('crmZeka.bitis') }}</label>
            <DatePicker
              id="zeka-ziyaret-bit"
              v-model="ziyaretBitis"
              date-format="dd.mm.yy"
              :placeholder="t('crmZeka.bitis')"
              data-test="ziyaret-bitis"
            />
          </div>
          <div class="filtre-alan">
            <label for="zeka-ziyaret-temsilci">{{ t('crmZeka.filtreTemsilci') }}</label>
            <Select
              id="zeka-ziyaret-temsilci"
              v-model="ziyaretFiltre.temsilciId"
              :options="kullaniciSecenekleri"
              option-label="label"
              option-value="value"
              filter
              show-clear
              :placeholder="t('crmZeka.tumu')"
              data-test="ziyaret-filtre-temsilci"
            />
          </div>
          <div class="filtre-alan">
            <label for="zeka-ziyaret-durum">{{ t('crmZeka.ziyaretDurum') }}</label>
            <Select
              id="zeka-ziyaret-durum"
              v-model="ziyaretFiltre.durum"
              :options="ziyaretDurumSecenekleri"
              option-label="label"
              option-value="value"
              data-test="ziyaret-filtre-durum"
            />
          </div>
          <div class="filtre-aksiyon">
            <Button
              :label="t('crmZeka.uygula')"
              icon="pi pi-filter"
              :loading="ziyaretYukleniyor"
              data-test="ziyaret-uygula"
              @click="ziyaretYukle"
            />
          </div>
        </div>
        <div
          v-if="ziyaretYukleniyor"
          class="bolum-iskelet"
        >
          <SkeletonLoader
            :count="5"
            height="26px"
          />
        </div>
        <EmptyState
          v-else-if="!ziyaretlerSirali.length"
          icon="pi pi-calendar"
          :message="t('crmZeka.ziyaretBos')"
        />
        <div
          v-else
          class="tablo-kaydir"
        >
          <table
            class="zeka-tablo"
            data-test="ziyaret-tablosu"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('crmZeka.ziyaretTarih') }}
                </th>
                <th scope="col">
                  {{ t('crmZeka.sutunMusteri') }}
                </th>
                <th scope="col">
                  {{ t('crmZeka.temsilci') }}
                </th>
                <th scope="col">
                  {{ t('crmZeka.ziyaretTur') }}
                </th>
                <th scope="col">
                  {{ t('crmZeka.ziyaretDurum') }}
                </th>
                <th scope="col">
                  {{ t('crmZeka.ziyaretNot') }}
                </th>
                <th scope="col">
                  {{ t('common.actions') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="z in ziyaretlerSirali"
                :key="z.id"
                :class="{ 'satir-gecikmis': gecikmisMi(z) }"
                data-test="ziyaret-satiri"
              >
                <td>
                  <span>{{ formatTarihSaat(z.planlananTarih) }}</span>
                  <span
                    v-if="z.gerceklesenTarih"
                    class="hucre-alt"
                  >{{ t('crmZeka.ziyaretGerceklesen') }}: {{ formatTarihSaat(z.gerceklesenTarih) }}</span>
                </td>
                <td>{{ z.cariHesapAd || `#${z.cariHesapId}` }}</td>
                <td>{{ z.temsilciAd || t('crmZeka.atanmamis') }}</td>
                <td>{{ turEtiketi(z.tur) }}</td>
                <td>
                  <Tag
                    :value="ziyaretDurumEtiketi(z.durum)"
                    :severity="ziyaretDurumSeverity(z)"
                  />
                  <Tag
                    v-if="gecikmisMi(z)"
                    class="etiket-satir-ici"
                    :value="t('crmZeka.gecikmis')"
                    severity="danger"
                  />
                </td>
                <td>{{ z.notlar || '-' }}</td>
                <td>
                  <div class="satir-aksiyonlar">
                    <Button
                      v-if="z.durum === 'PLANLANDI'"
                      :label="t('crmZeka.tamamla')"
                      icon="pi pi-check"
                      size="small"
                      data-test="ziyaret-tamamla"
                      @click="ziyaretTamamla(z)"
                    />
                    <Button
                      v-if="z.durum === 'PLANLANDI'"
                      :label="t('crmZeka.iptalEt')"
                      icon="pi pi-times"
                      size="small"
                      outlined
                      severity="secondary"
                      data-test="ziyaret-iptal"
                      @click="ziyaretIptalEt(z)"
                    />
                    <Button
                      :label="t('crmZeka.duzenle')"
                      icon="pi pi-pencil"
                      size="small"
                      text
                      data-test="ziyaret-duzenle"
                      @click="ziyaretDuzenleAc(z)"
                    />
                    <Button
                      :label="t('crmZeka.sil')"
                      icon="pi pi-trash"
                      size="small"
                      text
                      severity="danger"
                      data-test="ziyaret-sil"
                      @click="ziyaretSilOnay(z)"
                    />
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <!-- SIKAYETLER -->
      <div
        v-else-if="aktifSekme === 'sikayetler'"
        class="zeka-icerik"
      >
        <div class="bolum-ust">
          <h2 class="bolum-baslik">
            {{ t('crmZeka.sikayetBaslik') }}
          </h2>
          <Button
            :label="t('crmZeka.yeniSikayet')"
            icon="pi pi-plus"
            data-test="sikayet-yeni"
            @click="sikayetDialogAc()"
          />
        </div>
        <form
          class="filtre-serit"
          @submit.prevent="sikayetYukle"
        >
          <div class="filtre-alan filtre-alan--genis">
            <label for="zeka-sikayet-q">{{ t('crmZeka.arama') }}</label>
            <InputText
              id="zeka-sikayet-q"
              v-model="sikayetFiltre.q"
              :placeholder="t('crmZeka.sikayetAra')"
              class="w-full"
              data-test="sikayet-arama"
            />
          </div>
          <div class="filtre-alan">
            <label for="zeka-sikayet-durum">{{ t('crmZeka.sikayetDurumFiltre') }}</label>
            <Select
              id="zeka-sikayet-durum"
              v-model="sikayetFiltre.durum"
              :options="sikayetDurumSecenekleri"
              option-label="label"
              option-value="value"
              data-test="sikayet-filtre-durum"
            />
          </div>
          <div class="filtre-aksiyon">
            <Button
              type="submit"
              :label="t('crmZeka.arama')"
              icon="pi pi-search"
              data-test="sikayet-ara"
            />
          </div>
        </form>
        <div
          v-if="sikayetYukleniyor"
          class="bolum-iskelet"
        >
          <SkeletonLoader
            :count="5"
            height="26px"
          />
        </div>
        <EmptyState
          v-else-if="!sikayetler.length"
          icon="pi pi-exclamation-circle"
          :message="t('crmZeka.sikayetBos')"
        />
        <div
          v-else
          class="tablo-kaydir"
        >
          <table
            class="zeka-tablo"
            data-test="sikayet-tablosu"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('crmZeka.musteri') }}
                </th>
                <th scope="col">
                  {{ t('crmZeka.baslik') }}
                </th>
                <th scope="col">
                  {{ t('crmZeka.kategori') }}
                </th>
                <th scope="col">
                  {{ t('crmZeka.oncelik') }}
                </th>
                <th scope="col">
                  {{ t('crmZeka.sikayetDurumFiltre') }}
                </th>
                <th scope="col">
                  {{ t('crmZeka.atanan') }}
                </th>
                <th scope="col">
                  {{ t('crmZeka.sla') }}
                </th>
                <th scope="col">
                  {{ t('crmZeka.acilis') }}
                </th>
                <th scope="col">
                  {{ t('common.actions') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="s in sikayetler"
                :key="s.id"
                data-test="sikayet-satiri"
              >
                <td>{{ s.cariHesapAd || `#${s.cariHesapId}` }}</td>
                <td>
                  <span>{{ s.baslik }}</span>
                  <span
                    v-if="s.aciklama"
                    class="hucre-alt"
                  >{{ s.aciklama }}</span>
                </td>
                <td>{{ s.kategori || '-' }}</td>
                <td>
                  <Tag
                    :value="oncelikEtiketi(s.oncelik)"
                    :severity="oncelikSeverity(s.oncelik)"
                  />
                </td>
                <td>
                  <Tag
                    :value="sikayetDurumEtiketi(s.durum)"
                    :severity="sikayetDurumSeverity(s.durum)"
                  />
                </td>
                <td>{{ s.atananKullaniciAd || t('crmZeka.atanmamis') }}</td>
                <td>{{ slaEtiketi(s.slaDurumu) }}</td>
                <td>{{ formatTarih(s.acilisTarihi) }}</td>
                <td>
                  <div class="satir-aksiyonlar">
                    <Button
                      v-if="s.durum === 'ACIK'"
                      :label="t('crmZeka.incelemeyeAl')"
                      icon="pi pi-eye"
                      size="small"
                      outlined
                      data-test="sikayet-incele"
                      @click="incelemeyeAl(s)"
                    />
                    <Button
                      v-if="s.durum === 'ACIK' || s.durum === 'INCELENIYOR'"
                      :label="t('crmZeka.cozuldu')"
                      icon="pi pi-check-circle"
                      size="small"
                      data-test="sikayet-coz"
                      @click="cozumDialogAc(s)"
                    />
                    <Button
                      v-if="s.durum === 'COZULDU'"
                      :label="t('crmZeka.kapat')"
                      icon="pi pi-lock"
                      size="small"
                      outlined
                      severity="secondary"
                      data-test="sikayet-kapat"
                      @click="sikayetiKapat(s)"
                    />
                    <Button
                      :label="t('crmZeka.duzenle')"
                      icon="pi pi-pencil"
                      size="small"
                      text
                      data-test="sikayet-duzenle"
                      @click="sikayetDialogAc(s)"
                    />
                    <Button
                      v-if="isAdmin"
                      :label="t('crmZeka.sil')"
                      icon="pi pi-trash"
                      size="small"
                      text
                      severity="danger"
                      data-test="sikayet-sil"
                      @click="sikayetSilOnay(s)"
                    />
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <!-- MEMNUNIYET -->
      <div
        v-else-if="aktifSekme === 'memnuniyet'"
        class="zeka-icerik"
      >
        <section class="zeka-bolum">
          <div class="bolum-ust">
            <h2 class="bolum-baslik">
              {{ t('crmZeka.memnuniyetBaslik') }}
            </h2>
          </div>
          <div class="filtre-serit">
            <div class="filtre-alan">
              <label for="zeka-cevap-cari">{{ t('crmZeka.cevapFiltreMusteri') }}</label>
              <Select
                id="zeka-cevap-cari"
                v-model="cevapCariId"
                :options="cariSecenekleri"
                option-label="label"
                option-value="value"
                filter
                show-clear
                :placeholder="t('crmZeka.tumMusteriler')"
                data-test="memnuniyet-cari-filtre"
              />
            </div>
          </div>
          <div class="kpi-grid kpi-grid--teklif">
            <KpiKart
              :baslik="t('crmZeka.ortalamaNps')"
              :deger="0"
              icon="pi pi-thumbs-up"
              :para-birimi="false"
              ton="bilgi"
            >
              <template #deger>
                <span class="kpi-metin-metin">{{ sayiBicim(memnuniyet?.nps) }}</span>
              </template>
            </KpiKart>
            <KpiKart
              :baslik="t('crmZeka.ortalamaCsat')"
              :deger="0"
              icon="pi pi-star"
              :para-birimi="false"
              ton="notr"
            >
              <template #deger>
                <span class="kpi-metin-metin">{{ sayiBicim(memnuniyet?.csat) }}</span>
              </template>
            </KpiKart>
            <KpiKart
              :baslik="t('crmZeka.cevapSayisi')"
              :deger="memnuniyet?.cevapSayisi ?? 0"
              icon="pi pi-comments"
              :para-birimi="false"
              ton="vurgu"
            />
          </div>
        </section>

        <section class="zeka-bolum">
          <div class="bolum-ust">
            <h2 class="bolum-baslik">
              {{ t('crmZeka.davetBaslik') }}
            </h2>
          </div>
          <p class="bolum-aciklama">
            {{ t('crmZeka.davetAciklama') }}
          </p>
          <div class="filtre-serit">
            <div class="filtre-alan">
              <label for="zeka-davet-anket">{{ t('crmZeka.davetAnket') }}</label>
              <Select
                id="zeka-davet-anket"
                v-model="davetAnketId"
                :options="anketler"
                option-label="baslik"
                option-value="id"
                :placeholder="t('crmZeka.anket')"
                data-test="davet-anket"
              />
            </div>
            <div class="filtre-alan">
              <label for="zeka-davet-cari">{{ t('crmZeka.davetMusteri') }}</label>
              <Select
                id="zeka-davet-cari"
                v-model="davetCariId"
                :options="cariSecenekleri"
                option-label="label"
                option-value="value"
                filter
                :placeholder="t('crmZeka.musteriSec')"
                data-test="davet-cari"
              />
            </div>
            <div class="filtre-aksiyon">
              <Button
                :label="t('crmZeka.davetOlustur')"
                icon="pi pi-link"
                :loading="davetOlusturuluyor"
                data-test="davet-olustur"
                @click="davetOlustur"
              />
            </div>
          </div>

          <div
            v-if="davetSonuc"
            class="davet-sonuc"
            data-test="davet-sonuc"
          >
            <label
              class="davet-sonuc-etiket"
              for="zeka-davet-url"
            >{{ t('crmZeka.baglantiKopyala') }}</label>
            <div class="davet-url-satir">
              <InputText
                id="zeka-davet-url"
                :model-value="tamDavetUrl"
                readonly
                class="w-full"
                data-test="davet-url"
                @focus="$event.target?.select?.()"
              />
              <Button
                :label="kopyalandi ? t('crmZeka.baglantiKopyalandi') : t('crmZeka.baglantiKopyala')"
                :icon="kopyalandi ? 'pi pi-check' : 'pi pi-copy'"
                outlined
                data-test="davet-kopyala"
                @click="baglantiKopyala"
              />
            </div>
            <span
              v-if="davetSonuc.sonGecerlilikTarihi"
              class="hucre-alt"
            >{{ t('crmZeka.davetSonGecerlilik', { tarih: formatTarihSaat(davetSonuc.sonGecerlilikTarihi) }) }}</span>
          </div>
        </section>

        <section class="zeka-bolum">
          <div class="bolum-ust">
            <h2 class="bolum-baslik">
              {{ t('crmZeka.anketSablonlari') }}
            </h2>
            <Button
              :label="t('crmZeka.yeniAnket')"
              icon="pi pi-plus"
              data-test="anket-yeni"
              @click="anketDialogAc()"
            />
          </div>
          <div
            v-if="anketYukleniyor"
            class="bolum-iskelet"
          >
            <SkeletonLoader
              :count="3"
              height="24px"
            />
          </div>
          <EmptyState
            v-else-if="!anketler.length"
            kompakt
            icon="pi pi-clipboard"
            :message="t('crmZeka.anketBos')"
          />
          <div
            v-else
            class="tablo-kaydir"
          >
            <table
              class="zeka-tablo"
              data-test="anket-tablosu"
            >
              <thead>
                <tr>
                  <th scope="col">
                    {{ t('crmZeka.anketBaslik') }}
                  </th>
                  <th scope="col">
                    {{ t('crmZeka.anketTur') }}
                  </th>
                  <th scope="col">
                    {{ t('common.status') }}
                  </th>
                  <th scope="col">
                    {{ t('common.actions') }}
                  </th>
                </tr>
              </thead>
              <tbody>
                <tr
                  v-for="a in anketler"
                  :key="a.id"
                  data-test="anket-satiri"
                >
                  <td>
                    <span>{{ a.baslik }}</span>
                    <span
                      v-if="a.aciklama"
                      class="hucre-alt"
                    >{{ a.aciklama }}</span>
                  </td>
                  <td>
                    <Tag
                      :value="anketTurEtiketi(a.tur)"
                      :severity="a.tur === 'NPS' ? 'info' : 'warning'"
                    />
                  </td>
                  <td>
                    <Tag
                      :value="a.aktif ? t('crmZeka.anketAktif') : t('crmZeka.anketPasif')"
                      :severity="a.aktif ? 'success' : 'secondary'"
                    />
                  </td>
                  <td>
                    <div class="satir-aksiyonlar">
                      <Button
                        :label="t('crmZeka.davet')"
                        icon="pi pi-link"
                        size="small"
                        outlined
                        data-test="anket-davet"
                        @click="davetAnketSec(a)"
                      />
                      <Button
                        :label="t('crmZeka.duzenle')"
                        icon="pi pi-pencil"
                        size="small"
                        text
                        data-test="anket-duzenle"
                        @click="anketDialogAc(a)"
                      />
                      <Button
                        :label="a.aktif ? t('crmZeka.anketPasifYap') : t('crmZeka.anketAktifYap')"
                        icon="pi pi-power-off"
                        size="small"
                        text
                        data-test="anket-aktif-degistir"
                        @click="anketAktifDegistir(a)"
                      />
                      <Button
                        :label="t('crmZeka.sil')"
                        icon="pi pi-trash"
                        size="small"
                        text
                        severity="danger"
                        data-test="anket-sil"
                        @click="anketSilOnay(a)"
                      />
                    </div>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </section>

        <section class="zeka-bolum">
          <div class="bolum-ust">
            <h2 class="bolum-baslik">
              {{ t('crmZeka.cevaplar') }}
            </h2>
          </div>
          <EmptyState
            v-if="!cevaplar.length"
            kompakt
            icon="pi pi-comments"
            :message="t('crmZeka.cevapBos')"
          />
          <div
            v-else
            class="tablo-kaydir"
          >
            <table
              class="zeka-tablo"
              data-test="cevap-tablosu"
            >
              <thead>
                <tr>
                  <th scope="col">
                    {{ t('crmZeka.tarih') }}
                  </th>
                  <th scope="col">
                    {{ t('crmZeka.musteri') }}
                  </th>
                  <th scope="col">
                    {{ t('crmZeka.anket') }}
                  </th>
                  <th scope="col">
                    {{ t('crmZeka.puan') }}
                  </th>
                  <th scope="col">
                    {{ t('crmZeka.yorum') }}
                  </th>
                </tr>
              </thead>
              <tbody>
                <tr
                  v-for="c in cevaplar"
                  :key="c.id"
                >
                  <td>{{ formatTarih(c.olusturmaTarihi) }}</td>
                  <td>{{ c.cariHesapAd || `#${c.cariHesapId}` }}</td>
                  <td>{{ c.anketBaslik || anketturEtiketi(c.anketTur) }}</td>
                  <td>{{ c.puan }}</td>
                  <td>{{ c.yorum || '-' }}</td>
                </tr>
              </tbody>
            </table>
          </div>
        </section>
      </div>
    </section>

    <!-- 360 DRAWER -->
    <CrmMusteriZekasiDrawer
      v-model:visible="drawerAcik"
      :cari-id="drawerCariId"
    />

    <!-- YOKSAY DIALOG -->
    <AppDialog
      v-model:visible="yoksayDialog"
      :header="t('crmZeka.yoksayBaslik')"
      size="sm"
      modal
    >
      <div class="form-alan">
        <label for="zeka-yoksay-neden">{{ t('crmZeka.yoksayNeden') }}</label>
        <Textarea
          id="zeka-yoksay-neden"
          v-model="yoksayNeden"
          rows="3"
          class="w-full"
          :placeholder="t('crmZeka.yoksayNedenPlaceholder')"
          data-test="yoksay-neden"
        />
      </div>
      <template #footer>
        <Button
          :label="t('common.vazgec')"
          icon="pi pi-times"
          text
          @click="yoksayDialog = false"
        />
        <Button
          :label="t('crmZeka.yoksay')"
          icon="pi pi-ban"
          severity="secondary"
          :loading="yoksayKaydediliyor"
          data-test="yoksay-kaydet"
          @click="yoksayKaydet"
        />
      </template>
    </AppDialog>

    <!-- GENEL ONAY DIALOG -->
    <AppDialog
      v-model:visible="onay.acik"
      :header="onay.baslik"
      size="xs"
      modal
    >
      <p class="onay-metin">
        {{ onay.mesaj }}
      </p>
      <template #footer>
        <Button
          :label="t('common.vazgec')"
          icon="pi pi-times"
          text
          data-test="onay-vazgec"
          @click="onay.acik = false"
        />
        <Button
          :label="t('common.onayla')"
          icon="pi pi-check"
          severity="danger"
          data-test="onay-kabul"
          @click="onayOnayla"
        />
      </template>
    </AppDialog>

    <!-- ZIYARET DIALOG -->
    <AppDialog
      v-model:visible="ziyaretDialog"
      :header="ziyaretDuzenleme ? t('crmZeka.ziyaretDuzenle') : t('crmZeka.yeniZiyaret')"
      size="sm"
      modal
    >
      <div class="form-grid form-grid--tek">
        <div class="form-alan">
          <label for="zeka-ziyaret-cari">{{ t('crmZeka.musteri') }}</label>
          <Select
            id="zeka-ziyaret-cari"
            v-model="ziyaretForm.cariHesapId"
            :options="cariSecenekleri"
            option-label="label"
            option-value="value"
            filter
            :placeholder="t('crmZeka.musteriSec')"
            data-test="ziyaret-form-musteri"
          />
        </div>
        <div class="form-alan">
          <label for="zeka-ziyaret-form-temsilci">{{ t('crmZeka.temsilci') }}</label>
          <Select
            id="zeka-ziyaret-form-temsilci"
            v-model="ziyaretForm.temsilciId"
            :options="kullaniciSecenekleri"
            option-label="label"
            option-value="value"
            filter
            show-clear
            :placeholder="t('crmZeka.temsilciSec')"
            data-test="ziyaret-form-temsilci"
          />
        </div>
        <div class="form-alan">
          <label for="zeka-ziyaret-form-tur">{{ t('crmZeka.ziyaretTur') }}</label>
          <Select
            id="zeka-ziyaret-form-tur"
            v-model="ziyaretForm.tur"
            :options="ziyaretTurSecenekleri"
            option-label="label"
            option-value="value"
            data-test="ziyaret-form-tur"
          />
        </div>
        <div class="form-alan">
          <label for="zeka-ziyaret-form-tarih">{{ t('crmZeka.ziyaretPlanlanan') }}</label>
          <DatePicker
            id="zeka-ziyaret-form-tarih"
            v-model="ziyaretForm.planlananTarih"
            show-time
            hour-format="24"
            date-format="dd.mm.yy"
            class="w-full"
            data-test="ziyaret-form-tarih"
          />
        </div>
        <div class="form-alan">
          <label for="zeka-ziyaret-form-not">{{ t('crmZeka.ziyaretNot') }}</label>
          <Textarea
            id="zeka-ziyaret-form-not"
            v-model="ziyaretForm.notlar"
            rows="3"
            class="w-full"
            data-test="ziyaret-form-not"
          />
        </div>
      </div>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          text
          @click="ziyaretDialog = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="ziyaretKaydediliyor"
          data-test="ziyaret-form-kaydet"
          @click="ziyaretKaydet"
        />
      </template>
    </AppDialog>

    <!-- SIKAYET DIALOG -->
    <AppDialog
      v-model:visible="sikayetDialog"
      :header="sikayetDuzenleme ? t('crmZeka.sikayetDuzenle') : t('crmZeka.yeniSikayet')"
      size="md"
      modal
    >
      <div class="form-grid">
        <div class="form-alan">
          <label for="zeka-sikayet-cari">{{ t('crmZeka.musteri') }}</label>
          <Select
            id="zeka-sikayet-cari"
            v-model="sikayetForm.cariHesapId"
            :options="cariSecenekleri"
            option-label="label"
            option-value="value"
            filter
            :placeholder="t('crmZeka.musteriSec')"
            data-test="sikayet-form-musteri"
          />
        </div>
        <div class="form-alan">
          <label for="zeka-sikayet-kategori">{{ t('crmZeka.kategori') }}</label>
          <InputText
            id="zeka-sikayet-kategori"
            v-model="sikayetForm.kategori"
            class="w-full"
            data-test="sikayet-form-kategori"
          />
        </div>
        <div class="form-alan form-alan--genis">
          <label for="zeka-sikayet-baslik">{{ t('crmZeka.baslik') }}</label>
          <InputText
            id="zeka-sikayet-baslik"
            v-model="sikayetForm.baslik"
            class="w-full"
            data-test="sikayet-form-baslik"
          />
        </div>
        <div class="form-alan form-alan--genis">
          <label for="zeka-sikayet-aciklama">{{ t('crmZeka.aciklama') }}</label>
          <Textarea
            id="zeka-sikayet-aciklama"
            v-model="sikayetForm.aciklama"
            rows="3"
            class="w-full"
            data-test="sikayet-form-aciklama"
          />
        </div>
        <div class="form-alan">
          <label for="zeka-sikayet-oncelik">{{ t('crmZeka.oncelik') }}</label>
          <Select
            id="zeka-sikayet-oncelik"
            v-model="sikayetForm.oncelik"
            :options="oncelikSecenekleri"
            option-label="label"
            option-value="value"
            data-test="sikayet-form-oncelik"
          />
        </div>
        <div class="form-alan">
          <label for="zeka-sikayet-durum-form">{{ t('crmZeka.sikayetDurumFiltre') }}</label>
          <Select
            id="zeka-sikayet-durum-form"
            v-model="sikayetForm.durum"
            :options="sikayetDurumSecenekleri"
            option-label="label"
            option-value="value"
            data-test="sikayet-form-durum"
          />
        </div>
        <div class="form-alan">
          <label for="zeka-sikayet-kaynak">{{ t('crmZeka.kaynak') }}</label>
          <InputText
            id="zeka-sikayet-kaynak"
            v-model="sikayetForm.kaynak"
            class="w-full"
            data-test="sikayet-form-kaynak"
          />
        </div>
        <div class="form-alan">
          <label for="zeka-sikayet-atanan">{{ t('crmZeka.atanan') }}</label>
          <Select
            id="zeka-sikayet-atanan"
            v-model="sikayetForm.atananKullaniciId"
            :options="kullaniciSecenekleri"
            option-label="label"
            option-value="value"
            filter
            show-clear
            :placeholder="t('crmZeka.atanmamis')"
            data-test="sikayet-form-atanan"
          />
        </div>
      </div>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          text
          @click="sikayetDialog = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="sikayetKaydediliyor"
          data-test="sikayet-form-kaydet"
          @click="sikayetKaydet"
        />
      </template>
    </AppDialog>

    <!-- COZUM DIALOG -->
    <AppDialog
      v-model:visible="cozumDialog"
      :header="t('crmZeka.cozumBaslik')"
      size="sm"
      modal
    >
      <p
        v-if="cozumHedef"
        class="cozum-baslik"
      >
        {{ cozumHedef.baslik }}
      </p>
      <div class="form-alan">
        <label for="zeka-cozum-notu">{{ t('crmZeka.cozumNotu') }}</label>
        <Textarea
          id="zeka-cozum-notu"
          v-model="cozumNotu"
          rows="3"
          class="w-full"
          :placeholder="t('crmZeka.cozumNotuPlaceholder')"
          data-test="cozum-notu"
        />
        <small
          v-if="cozumHata"
          class="hata-metin"
          role="alert"
        >{{ cozumHata }}</small>
      </div>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          text
          @click="cozumDialog = false"
        />
        <Button
          :label="t('crmZeka.cozuldu')"
          icon="pi pi-check"
          :loading="cozumKaydediliyor"
          data-test="cozum-kaydet"
          @click="cozumuKaydet"
        />
      </template>
    </AppDialog>

    <!-- ANKET DIALOG -->
    <AppDialog
      v-model:visible="anketDialog"
      :header="anketDuzenleme ? t('crmZeka.anketDuzenle') : t('crmZeka.yeniAnket')"
      size="sm"
      modal
    >
      <div class="form-grid form-grid--tek">
        <div class="form-alan">
          <label for="zeka-anket-baslik">{{ t('crmZeka.anketBaslik') }}</label>
          <InputText
            id="zeka-anket-baslik"
            v-model="anketForm.baslik"
            class="w-full"
            data-test="anket-form-baslik"
          />
        </div>
        <div class="form-alan">
          <label for="zeka-anket-aciklama">{{ t('crmZeka.anketAciklama') }}</label>
          <Textarea
            id="zeka-anket-aciklama"
            v-model="anketForm.aciklama"
            rows="2"
            class="w-full"
            data-test="anket-form-aciklama"
          />
        </div>
        <div class="form-alan">
          <label for="zeka-anket-tur">{{ t('crmZeka.anketTur') }}</label>
          <Select
            id="zeka-anket-tur"
            v-model="anketForm.tur"
            :options="anketTurSecenekleri"
            option-label="label"
            option-value="value"
            data-test="anket-form-tur"
          />
        </div>
        <div class="form-alan form-alan--yatay">
          <span class="form-alan-etiket">{{ t('crmZeka.anketAktif') }}</span>
          <ToggleSwitch
            v-model="anketForm.aktif"
            :aria-label="t('crmZeka.anketAktif')"
            data-test="anket-form-aktif"
          />
        </div>
      </div>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          text
          @click="anketDialog = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="anketKaydediliyor"
          data-test="anket-form-kaydet"
          @click="anketKaydet"
        />
      </template>
    </AppDialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import { useI18n } from 'vue-i18n'
import PageHeader from '../components/PageHeader.vue'
import KpiKart from '../components/KpiKart.vue'
import AppDialog from '../components/AppDialog.vue'
import EmptyState from '../components/EmptyState.vue'
import SkeletonLoader from '../components/SkeletonLoader.vue'
import TarihAraligiUyarisi from '../components/TarihAraligiUyarisi.vue'
import CrmMusteriZekasiDrawer from '../components/crm/CrmMusteriZekasiDrawer.vue'
import Button from 'primevue/button'
import Tag from 'primevue/tag'
import InputText from 'primevue/inputtext'
import Select from 'primevue/select'
import DatePicker from 'primevue/datepicker'
import Textarea from 'primevue/textarea'
import ToggleSwitch from 'primevue/toggleswitch'
import { crmZekaAPI, cariHesapAPI, kullaniciAPI } from '../api/index.js'
import { unwrapList } from '../api/utils/unwrap.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { useAuthStore } from '../stores/authStore.js'
import { formatCurrency, formatTarih, formatTarihSaat, getLocalDateString } from '../utils/format.js'
import {
  carpanMetni,
  gecmisTarihMi,
  gunMetni,
  panoyaKopyala,
  tamUrlYap,
  tarihGecerli,
  yerelKod,
  yerelTarihSaatIso,
  yuzdeMetni
} from '../utils/crmZekaFormat.js'

const route = useRoute()
const { t, locale } = useI18n()
const toastBildirim = useToastBildirim()
const authStore = useAuthStore()

const isAdmin = computed(() => authStore.isAdmin)

const yilBasi = () => new Date(new Date().getFullYear(), 0, 1)
const bugun = () => new Date()

const aktifSekme = ref('genel')
const sekmeler = computed(() => [
  { id: 'genel', label: t('crmZeka.sekmeGenel'), icon: 'pi pi-chart-pie' },
  { id: 'musteriler', label: t('crmZeka.sekmeMusteriler'), icon: 'pi pi-users' },
  { id: 'segmentler', label: t('crmZeka.sekmeSegmentler'), icon: 'pi pi-sitemap' },
  { id: 'karlilik', label: t('crmZeka.sekmeKarlilik'), icon: 'pi pi-chart-line' },
  { id: 'temsilciler', label: t('crmZeka.sekmeTemsilciler'), icon: 'pi pi-user-edit' },
  { id: 'teklif', label: t('crmZeka.sekmeTeklif'), icon: 'pi pi-file-edit' },
  { id: 'ziyaretler', label: t('crmZeka.sekmeZiyaretler'), icon: 'pi pi-calendar' },
  { id: 'sikayetler', label: t('crmZeka.sekmeSikayetler'), icon: 'pi pi-exclamation-circle' },
  { id: 'memnuniyet', label: t('crmZeka.sekmeMemnuniyet'), icon: 'pi pi-smile' }
])

/* ---------- Ortak yardimcilar ---------- */
const veriCikar = (r) => r?.data ?? null
const listeCikar = (r) => {
  const d = r?.data
  if (Array.isArray(d)) return d
  if (Array.isArray(d?.content)) return d.content
  if (Array.isArray(d?.icerik)) return d.icerik
  if (Array.isArray(d?.liste)) return d.liste
  return []
}
const sayiBicim = (deger) => {
  if (deger === null || deger === undefined || deger === '') return '-'
  const sayi = Number(deger)
  if (!Number.isFinite(sayi)) return String(deger)
  return sayi.toLocaleString(yerelKod(locale.value), { maximumFractionDigits: 1 })
}
const yuzde = (deger) => yuzdeMetni(deger, locale.value)
const carpan = (deger) => carpanMetni(deger, locale.value)
const gun = (deger) => gunMetni(deger)

const segmentEtiketi = (segment) => {
  if (!segment) return '-'
  const harita = {
    SADIK: 'crmZeka.segSadik',
    RISKLI: 'crmZeka.segRiskli',
    YENI: 'crmZeka.segYeni',
    POTANSIYEL: 'crmZeka.segPotansiyel',
    UYKUDA: 'crmZeka.segUykuda',
    SAMPION: 'crmZeka.segSampion',
    VIP_KARLI: 'crmZeka.segVipKarli',
    SESSIZ_RISKLI: 'crmZeka.segSessizRiskli',
    BORCLU_RISKLI: 'crmZeka.segBorcluRiskli',
    PASIF: 'crmZeka.segPasif',
    UYUYAN: 'crmZeka.segUyuyan',
    AKTIF: 'crmZeka.segAktif',
    GELISMEDE: 'crmZeka.segGelismede'
  }
  const anahtar = harita[segment]
  return anahtar ? t(anahtar) : String(segment).replace(/_/g, ' ')
}
const slaEtiketi = (sla) => {
  if (!sla) return '-'
  const harita = {
    GECIKMIS: 'crmZeka.slaGECIKMIS',
    YAKLASAN: 'crmZeka.slaYAKLASAN',
    ZAMANINDA: 'crmZeka.slaZAMANINDA',
    NORMAL: 'crmZeka.slaNORMAL',
    TAMAM: 'crmZeka.slaTAMAM'
  }
  const anahtar = harita[sla]
  return anahtar ? t(anahtar) : sla
}
const seviyeEtiketi = (seviye) => {
  const harita = {
    DUSUK: t('crmZeka.seviyeDUSUK'),
    ORTA: t('crmZeka.seviyeORTA'),
    YUKSEK: t('crmZeka.seviyeYUKSEK')
  }
  return harita[seviye] || seviye || '-'
}
const seviyeSeverity = (seviye) => ({ YUKSEK: 'danger', ORTA: 'warning', DUSUK: 'success' })[seviye] || 'secondary'
const riskDurumEtiketi = (durum) => {
  const harita = {
    ACIK: t('crmZeka.riskDurumACIK'),
    GOREVLENDIRILDI: t('crmZeka.riskDurumGOREVLENDIRILDI'),
    KAPANDI_ALISVERIS: t('crmZeka.riskDurumKAPANDI_ALISVERIS'),
    YOKSAYILDI: t('crmZeka.riskDurumYOKSAYILDI')
  }
  return harita[durum] || durum || '-'
}
const oncelikEtiketi = (oncelik) => {
  const harita = {
    DUSUK: t('crmZeka.oncelikDUSUK'),
    ORTA: t('crmZeka.oncelikORTA'),
    YUKSEK: t('crmZeka.oncelikYUKSEK'),
    KRITIK: t('crmZeka.oncelikKRITIK')
  }
  return harita[oncelik] || oncelik || '-'
}
const oncelikSeverity = (oncelik) => ({ KRITIK: 'danger', YUKSEK: 'danger', ORTA: 'warning', DUSUK: 'info' })[oncelik] || 'secondary'
const turEtiketi = (tur) => {
  const harita = {
    SAHA: t('crmZeka.turSAHA'),
    TELEFON: t('crmZeka.turTELEFON'),
    OFIS: t('crmZeka.turOFIS'),
    ONLINE: t('crmZeka.turONLINE')
  }
  return harita[tur] || tur || '-'
}
const ziyaretDurumEtiketi = (durum) => {
  const harita = {
    PLANLANDI: t('crmZeka.durumPLANLANDI'),
    TAMAMLANDI: t('crmZeka.durumTAMAMLANDI'),
    IPTAL: t('crmZeka.durumIPTAL')
  }
  return harita[durum] || durum || '-'
}
const ziyaretDurumSeverity = (z) => {
  if (z.durum === 'TAMAMLANDI') return 'success'
  if (z.durum === 'IPTAL') return 'secondary'
  return gecmisTarihMi(z.planlananTarih) ? 'danger' : 'info'
}
const sikayetDurumEtiketi = (durum) => {
  const harita = {
    ACIK: t('crmZeka.sikayetDurumACIK'),
    INCELENIYOR: t('crmZeka.sikayetDurumINCELENIYOR'),
    COZULDU: t('crmZeka.sikayetDurumCOZULDU'),
    KAPANDI: t('crmZeka.sikayetDurumKAPANDI')
  }
  return harita[durum] || durum || '-'
}
const sikayetDurumSeverity = (durum) => ({
  ACIK: 'info',
  INCELENIYOR: 'warning',
  COZULDU: 'success',
  KAPANDI: 'secondary'
})[durum] || 'info'
const anketturEtiketi = (tur) => (tur === 'NPS' ? t('crmZeka.anketSecenekNPS') : tur === 'CSAT' ? t('crmZeka.anketSecenekCSAT') : tur || '-')
const anketTurEtiketi = (tur) => anketturEtiketi(tur)

/* ---------- Referans veriler ---------- */
const cariler = ref([])
const kullanicilar = ref([])
const cariSecenekleri = computed(() => cariler.value.map((c) => ({ value: c.id, label: c.ad })))
const kullaniciSecenekleri = computed(() => kullanicilar.value.map((u) => ({ value: u.id, label: u.ad })))
const riskSecenekleri = computed(() => [
  { label: t('crmZeka.tumu'), value: '' },
  { label: t('crmZeka.seviyeYUKSEK'), value: 'YUKSEK' },
  { label: t('crmZeka.seviyeORTA'), value: 'ORTA' },
  { label: t('crmZeka.seviyeDUSUK'), value: 'DUSUK' }
])
const ziyaretTurSecenekleri = computed(() => [
  { label: t('crmZeka.turSAHA'), value: 'SAHA' },
  { label: t('crmZeka.turTELEFON'), value: 'TELEFON' },
  { label: t('crmZeka.turOFIS'), value: 'OFIS' },
  { label: t('crmZeka.turONLINE'), value: 'ONLINE' }
])
const ziyaretDurumSecenekleri = computed(() => [
  { label: t('crmZeka.tumu'), value: '' },
  { label: t('crmZeka.durumPLANLANDI'), value: 'PLANLANDI' },
  { label: t('crmZeka.durumTAMAMLANDI'), value: 'TAMAMLANDI' },
  { label: t('crmZeka.durumIPTAL'), value: 'IPTAL' }
])
const sikayetDurumSecenekleri = computed(() => [
  { label: t('crmZeka.tumu'), value: '' },
  { label: t('crmZeka.sikayetDurumACIK'), value: 'ACIK' },
  { label: t('crmZeka.sikayetDurumINCELENIYOR'), value: 'INCELENIYOR' },
  { label: t('crmZeka.sikayetDurumCOZULDU'), value: 'COZULDU' },
  { label: t('crmZeka.sikayetDurumKAPANDI'), value: 'KAPANDI' }
])
const oncelikSecenekleri = computed(() => [
  { label: t('crmZeka.oncelikDUSUK'), value: 'DUSUK' },
  { label: t('crmZeka.oncelikORTA'), value: 'ORTA' },
  { label: t('crmZeka.oncelikYUKSEK'), value: 'YUKSEK' },
  { label: t('crmZeka.oncelikKRITIK'), value: 'KRITIK' }
])
const anketTurSecenekleri = computed(() => [
  { label: t('crmZeka.anketSecenekNPS'), value: 'NPS' },
  { label: t('crmZeka.anketSecenekCSAT'), value: 'CSAT' }
])

const referanslariYukle = async () => {
  const [cariR, kullaniciR] = await Promise.allSettled([
    cariHesapAPI.getAll({ size: 500 }),
    kullaniciAPI.getAll({ size: 500 })
  ])
  if (cariR.status === 'fulfilled') {
    cariler.value = unwrapList(cariR.value).map((c) => ({
      id: c.id,
      ad: c.ad || c.cariAd || c.unvan || `#${c.id}`
    }))
  }
  if (kullaniciR.status === 'fulfilled') {
    kullanicilar.value = unwrapList(kullaniciR.value).map((u) => ({
      id: u.id,
      ad: u.displayName || u.username || [u.ad, u.soyad].filter(Boolean).join(' ') || u.email || `#${u.id}`
    }))
  }
}

/* ---------- Genel Bakis ---------- */
const ozet = ref(null)
const ozetYukleniyor = ref(false)
const ozetHata = ref('')
const riskSinyalleri = ref([])
const riskYukleniyor = ref(false)
const yenileniyor = ref(false)

const npsCsatMetni = computed(() => t('crmZeka.kpiNpsCsatDeger', {
  nps: sayiBicim(ozet.value?.nps),
  csat: sayiBicim(ozet.value?.csat)
}))

const bugunAranacaklar = computed(() => {
  const liste = Array.isArray(ozet.value?.bugunAranacaklar) ? [...ozet.value.bugunAranacaklar] : []
  const puan = { YUKSEK: 3, ORTA: 2, DUSUK: 1 }
  return liste.sort((a, b) => {
    const fark = (puan[b.riskSeviyesi] || 0) - (puan[a.riskSeviyesi] || 0)
    if (fark !== 0) return fark
    return (Number(b.riskSkoru) || 0) - (Number(a.riskSkoru) || 0)
  })
})
const yaklasanOzelGunler = computed(() => (Array.isArray(ozet.value?.yaklasanOzelGunler) ? ozet.value.yaklasanOzelGunler : []))
const segmentOzetleri = computed(() => (Array.isArray(ozet.value?.segmentOzetleri) ? ozet.value.segmentOzetleri : []))

const genelYukle = async () => {
  ozetYukleniyor.value = true
  riskYukleniyor.value = true
  ozetHata.value = ''
  const [o, r] = await Promise.allSettled([
    crmZekaAPI.ozet(),
    crmZekaAPI.riskSinyalleri({ limit: 100 })
  ])
  if (o.status === 'fulfilled') {
    ozet.value = veriCikar(o.value)
    if (r.status === 'fulfilled') {
      const liste = listeCikar(r.value)
      riskSinyalleri.value = liste.length ? liste : (Array.isArray(ozet.value?.riskSinyalleri) ? ozet.value.riskSinyalleri : [])
    } else {
      riskSinyalleri.value = Array.isArray(ozet.value?.riskSinyalleri) ? ozet.value.riskSinyalleri : []
    }
  } else {
    ozetHata.value = o.reason?.response?.data?.message || t('crmZeka.hataYukleme')
    if (r.status === 'fulfilled') riskSinyalleri.value = listeCikar(r.value)
  }
  ozetYukleniyor.value = false
  riskYukleniyor.value = false
}

const yenileVeri = async () => {
  if (!isAdmin.value) {
    toastBildirim.uyari(t('crmZeka.yenileYetkiYok'))
    return
  }
  yenileniyor.value = true
  try {
    await crmZekaAPI.yenile()
    toastBildirim.basarili(t('crmZeka.yenilendi'))
    if (aktifSekme.value === 'genel') {
      await genelYukle()
    } else {
      await Promise.all([genelYukle(), sekmeVerisiYukle(aktifSekme.value)])
    }
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('crmZeka.yenileHata'))
  } finally {
    yenileniyor.value = false
  }
}

/* ---------- Yok say ---------- */
const yoksayDialog = ref(false)
const yoksayHedef = ref(null)
const yoksayNeden = ref('')
const yoksayKaydediliyor = ref(false)

const yoksayAc = (sinyal) => {
  yoksayHedef.value = sinyal
  yoksayNeden.value = ''
  yoksayDialog.value = true
}
const yoksayKaydet = async () => {
  if (!yoksayHedef.value) return
  const neden = String(yoksayNeden.value || '').trim()
  if (!neden) {
    toastBildirim.uyari(t('crmZeka.yoksayNedenZorunlu'))
    return
  }
  yoksayKaydediliyor.value = true
  try {
    await crmZekaAPI.riskYoksay(yoksayHedef.value.id, neden)
    yoksayDialog.value = false
    toastBildirim.basarili(t('crmZeka.yoksayildi'))
    await genelYukle()
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('crmZeka.islemBasarisiz'))
  } finally {
    yoksayKaydediliyor.value = false
  }
}

/* ---------- 360 Drawer ---------- */
const drawerAcik = ref(false)
const drawerCariId = ref(null)
const musteriAc = (cariId) => {
  if (cariId == null) return
  drawerCariId.value = cariId
  drawerAcik.value = true
}

/* ---------- Musteriler ---------- */
const musteriListe = ref({ icerik: [], toplam: 0, sayfa: 0, boyut: 20 })
const musteriYukleniyor = ref(false)
const musteriHata = ref('')
const musteriFiltre = reactive({ q: '', segment: '', risk: '', temsilciId: null, sayfa: 0, boyut: 20 })
const segmentKodlari = computed(() => {
  const set = new Set([
    'SAMPION', 'VIP_KARLI', 'SESSIZ_RISKLI', 'BORCLU_RISKLI', 'GELISMEDE',
    'SADIK', 'AKTIF', 'POTANSIYEL', 'YENI', 'UYUYAN', 'PASIF', 'RISKLI', 'UYKUDA'
  ])
  for (const s of segmentOzetleri.value) if (s.segment) set.add(s.segment)
  for (const s of segmentListesi.value) if (s.segment) set.add(s.segment)
  return [...set]
})
const segmentFiltreSecenekleri = computed(() => [
  { label: t('crmZeka.tumu'), value: '' },
  ...segmentKodlari.value.map((kod) => ({ label: segmentEtiketi(kod), value: kod }))
])
const musteriToplamSayfa = computed(() => {
  const toplam = Number(musteriListe.value.toplam) || 0
  const boyut = Number(musteriListe.value.boyut) || musteriFiltre.boyut || 20
  return Math.max(1, Math.ceil(toplam / boyut))
})

const musterileriYukle = async () => {
  musteriYukleniyor.value = true
  musteriHata.value = ''
  try {
    const params = {
      q: musteriFiltre.q?.trim() || undefined,
      segment: musteriFiltre.segment || undefined,
      risk: musteriFiltre.risk || undefined,
      temsilciId: musteriFiltre.temsilciId != null && musteriFiltre.temsilciId !== '' ? musteriFiltre.temsilciId : undefined,
      sayfa: musteriFiltre.sayfa,
      boyut: musteriFiltre.boyut
    }
    const r = await crmZekaAPI.musteriler(params)
    const d = r?.data || {}
    const icerik = Array.isArray(d.icerik) ? d.icerik : Array.isArray(d.content) ? d.content : []
    musteriListe.value = {
      icerik,
      toplam: Number(d.toplam ?? d.totalElements ?? icerik.length) || 0,
      sayfa: Number(d.sayfa ?? musteriFiltre.sayfa) || 0,
      boyut: Number(d.boyut ?? musteriFiltre.boyut) || musteriFiltre.boyut
    }
  } catch (err) {
    musteriHata.value = err?.response?.data?.message || t('crmZeka.hataYukleme')
    musteriListe.value = { ...musteriListe.value, icerik: [], toplam: 0 }
  } finally {
    musteriYukleniyor.value = false
  }
}
const musteriFiltreUygula = () => {
  musteriFiltre.sayfa = 0
  musterileriYukle()
}
const musteriSayfaDegistir = (yon) => {
  const yeni = musteriFiltre.sayfa + yon
  if (yeni < 0 || yeni >= musteriToplamSayfa.value) return
  musteriFiltre.sayfa = yeni
  musterileriYukle()
}

/* ---------- Segmentler ---------- */
const segmentListesi = ref([])
const segmentYukleniyor = ref(false)
const segmentYuklendi = ref(false)

const segmentleriYukle = async () => {
  segmentYukleniyor.value = true
  try {
    const r = await crmZekaAPI.segmentler()
    const d = r?.data
    let liste = []
    if (Array.isArray(d)) liste = d
    else if (Array.isArray(d?.segmentOzetleri)) liste = d.segmentOzetleri
    else if (Array.isArray(d?.content)) liste = d.content
    segmentListesi.value = liste.length ? liste : segmentOzetleri.value
    segmentYuklendi.value = true
  } catch {
    segmentListesi.value = segmentOzetleri.value
  } finally {
    segmentYukleniyor.value = false
  }
}

/* ---------- Karlilik ---------- */
const karlilikBaslangic = ref(yilBasi())
const karlilikBitis = ref(bugun())
const karlilikListe = ref([])
const karlilikYukleniyor = ref(false)
const karlilikYuklendi = ref(false)
const maliyetEksikVar = computed(() => karlilikListe.value.some((k) => k.maliyetVerisiTam === false))

const karlilikYukle = async () => {
  karlilikYukleniyor.value = true
  try {
    const r = await crmZekaAPI.karlilik({
      baslangic: getLocalDateString(karlilikBaslangic.value) || undefined,
      bitis: getLocalDateString(karlilikBitis.value) || undefined,
      limit: 200
    })
    karlilikListe.value = listeCikar(r)
    karlilikYuklendi.value = true
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('crmZeka.hataYukleme'))
    karlilikListe.value = []
  } finally {
    karlilikYukleniyor.value = false
  }
}

/* ---------- Temsilci Performansi ---------- */
const temsilciBaslangic = ref(yilBasi())
const temsilciBitis = ref(bugun())
const temsilciRaporu = ref([])
const temsilciRaporYukleniyor = ref(false)
const temsilciRaporYuklendi = ref(false)

const temsilciYukle = async () => {
  temsilciRaporYukleniyor.value = true
  try {
    const r = await crmZekaAPI.temsilciler({
      baslangic: getLocalDateString(temsilciBaslangic.value) || undefined,
      bitis: getLocalDateString(temsilciBitis.value) || undefined
    })
    temsilciRaporu.value = listeCikar(r)
    temsilciRaporYuklendi.value = true
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('crmZeka.hataYukleme'))
    temsilciRaporu.value = []
  } finally {
    temsilciRaporYukleniyor.value = false
  }
}

/* ---------- Teklif Donusumu ---------- */
const teklifBaslangic = ref(yilBasi())
const teklifBitis = ref(bugun())
const teklifOzet = ref(null)
const teklifYukleniyor = ref(false)
const teklifYuklendi = ref(false)
const teklifTemsilciler = computed(() => (Array.isArray(teklifOzet.value?.temsilciler) ? teklifOzet.value.temsilciler : []))

const teklifYukle = async () => {
  teklifYukleniyor.value = true
  try {
    const r = await crmZekaAPI.teklifDonusum({
      baslangic: getLocalDateString(teklifBaslangic.value) || undefined,
      bitis: getLocalDateString(teklifBitis.value) || undefined
    })
    teklifOzet.value = veriCikar(r) || {}
    teklifYuklendi.value = true
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('crmZeka.hataYukleme'))
    teklifOzet.value = null
  } finally {
    teklifYukleniyor.value = false
  }
}

/* ---------- Ziyaretler ---------- */
const ziyaretFiltre = reactive({ temsilciId: null, durum: '' })
const ziyaretBaslangic = ref(null)
const ziyaretBitis = ref(null)
const ziyaretler = ref([])
const ziyaretYukleniyor = ref(false)
const ziyaretYuklendi = ref(false)
const ziyaretDialog = ref(false)
const ziyaretDuzenleme = ref(false)
const ziyaretKaydediliyor = ref(false)
const ziyaretForm = ref({ id: null, cariHesapId: null, temsilciId: null, tur: 'SAHA', planlananTarih: new Date(), notlar: '' })

const ziyaretlerSirali = computed(() => {
  const liste = [...ziyaretler.value]
  return liste.sort((a, b) => {
    const da = a.planlananTarih ? new Date(a.planlananTarih).getTime() : 0
    const db = b.planlananTarih ? new Date(b.planlananTarih).getTime() : 0
    return da - db
  })
})
const gecikmisMi = (z) => z?.durum === 'PLANLANDI' && gecmisTarihMi(z.planlananTarih)

const ziyaretYukle = async () => {
  ziyaretYukleniyor.value = true
  try {
    const params = {
      baslangic: ziyaretBaslangic.value ? getLocalDateString(ziyaretBaslangic.value) : undefined,
      bitis: ziyaretBitis.value ? getLocalDateString(ziyaretBitis.value) : undefined,
      temsilciId: ziyaretFiltre.temsilciId != null && ziyaretFiltre.temsilciId !== '' ? ziyaretFiltre.temsilciId : undefined,
      durum: ziyaretFiltre.durum || undefined
    }
    const r = await crmZekaAPI.ziyaretler(params)
    ziyaretler.value = listeCikar(r)
    ziyaretYuklendi.value = true
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('crmZeka.hataYukleme'))
    ziyaretler.value = []
  } finally {
    ziyaretYukleniyor.value = false
  }
}

const ziyaretDialogAc = (z = null) => {
  ziyaretDuzenleme.value = !!z
  if (z) {
    const tarihDegeri = z.planlananTarih ? new Date(z.planlananTarih) : new Date()
    ziyaretForm.value = {
      id: z.id,
      cariHesapId: z.cariHesapId ?? null,
      temsilciId: z.temsilciId ?? null,
      tur: z.tur || 'SAHA',
      planlananTarih: isNaN(tarihDegeri.getTime()) ? new Date() : tarihDegeri,
      notlar: z.notlar || ''
    }
  } else {
    ziyaretForm.value = {
      id: null,
      cariHesapId: null,
      temsilciId: null,
      tur: 'SAHA',
      planlananTarih: new Date(),
      notlar: ''
    }
  }
  ziyaretDialog.value = true
}
const ziyaretDuzenleAc = (z) => ziyaretDialogAc(z)

const ziyaretKaydet = async () => {
  if (ziyaretForm.value.cariHesapId == null || ziyaretForm.value.cariHesapId === '') {
    toastBildirim.uyari(t('crmZeka.musteriGerekli'))
    return
  }
  if (!tarihGecerli(ziyaretForm.value.planlananTarih)) {
    toastBildirim.uyari(t('crmZeka.planlananGerekli'))
    return
  }
  ziyaretKaydediliyor.value = true
  try {
    const payload = {
      cariHesapId: ziyaretForm.value.cariHesapId,
      temsilciId: ziyaretForm.value.temsilciId ?? null,
      tur: ziyaretForm.value.tur || 'SAHA',
      planlananTarih: yerelTarihSaatIso(ziyaretForm.value.planlananTarih),
      notlar: ziyaretForm.value.notlar || ''
    }
    if (ziyaretDuzenleme.value) await crmZekaAPI.ziyaretGuncelle(ziyaretForm.value.id, payload)
    else await crmZekaAPI.ziyaretOlustur(payload)
    ziyaretDialog.value = false
    toastBildirim.basarili(t('crmZeka.kaydedildi'))
    await ziyaretYukle()
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('crmZeka.kaydetHatasi'))
  } finally {
    ziyaretKaydediliyor.value = false
  }
}

const ziyaretTamamla = async (z) => {
  try {
    await crmZekaAPI.ziyaretDurum(z.id, 'TAMAMLANDI')
    toastBildirim.basarili(t('crmZeka.tamamlandiMesaj'))
    await ziyaretYukle()
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('crmZeka.islemBasarisiz'))
  }
}
const ziyaretIptalEt = (z) => {
  onayAc(t('crmZeka.iptalEt'), t('crmZeka.iptalOnay'), async () => {
    try {
      await crmZekaAPI.ziyaretDurum(z.id, 'IPTAL')
      toastBildirim.basarili(t('crmZeka.iptalEdildiMesaj'))
      await ziyaretYukle()
    } catch (err) {
      toastBildirim.hata(err?.response?.data?.message || t('crmZeka.islemBasarisiz'))
    }
  })
}
const ziyaretSilOnay = (z) => {
  onayAc(t('crmZeka.sil'), t('crmZeka.ziyaretSilOnay'), async () => {
    try {
      await crmZekaAPI.ziyaretSil(z.id)
      toastBildirim.basarili(t('crmZeka.ziyaretSilindi'))
      await ziyaretYukle()
    } catch (err) {
      toastBildirim.hata(err?.response?.data?.message || t('crmZeka.silmeHatasi'))
    }
  })
}

/* ---------- Sikayetler ---------- */
const sikayetFiltre = reactive({ durum: '', q: '' })
const sikayetler = ref([])
const sikayetYukleniyor = ref(false)
const sikayetYuklendi = ref(false)
const sikayetDialog = ref(false)
const sikayetDuzenleme = ref(false)
const sikayetKaydediliyor = ref(false)

const bosSikayetForm = () => ({
  id: null,
  cariHesapId: null,
  baslik: '',
  aciklama: '',
  kategori: '',
  oncelik: 'ORTA',
  durum: 'ACIK',
  kaynak: '',
  atananKullaniciId: null
})
const sikayetForm = ref(bosSikayetForm())

const cozumDialog = ref(false)
const cozumHedef = ref(null)
const cozumNotu = ref('')
const cozumHata = ref('')
const cozumKaydediliyor = ref(false)

const sikayetYukle = async () => {
  sikayetYukleniyor.value = true
  try {
    const params = {
      durum: sikayetFiltre.durum || undefined,
      q: sikayetFiltre.q?.trim() || undefined
    }
    const r = await crmZekaAPI.sikayetler(params)
    sikayetler.value = listeCikar(r)
    sikayetYuklendi.value = true
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('crmZeka.hataYukleme'))
    sikayetler.value = []
  } finally {
    sikayetYukleniyor.value = false
  }
}

const sikayetDialogAc = (s = null) => {
  sikayetDuzenleme.value = !!s
  if (s) {
    sikayetForm.value = {
      ...bosSikayetForm(),
      ...s,
      atananKullaniciId: s.atananKullaniciId ?? null
    }
  } else {
    sikayetForm.value = bosSikayetForm()
  }
  sikayetDialog.value = true
}

const sikayetKaydet = async () => {
  const f = sikayetForm.value
  if (f.cariHesapId == null || f.cariHesapId === '') {
    toastBildirim.uyari(t('crmZeka.musteriGerekli'))
    return
  }
  if (!String(f.baslik || '').trim()) {
    toastBildirim.uyari(t('crmZeka.baslikZorunlu'))
    return
  }
  sikayetKaydediliyor.value = true
  try {
    const payload = {
      cariHesapId: f.cariHesapId,
      baslik: f.baslik.trim(),
      aciklama: f.aciklama || '',
      kategori: f.kategori || '',
      oncelik: f.oncelik || 'ORTA',
      durum: f.durum || 'ACIK',
      kaynak: f.kaynak || '',
      atananKullaniciId: f.atananKullaniciId ?? null
    }
    if (sikayetDuzenleme.value) await crmZekaAPI.sikayetGuncelle(f.id, payload)
    else await crmZekaAPI.sikayetOlustur(payload)
    sikayetDialog.value = false
    toastBildirim.basarili(t('crmZeka.kaydedildi'))
    await sikayetYukle()
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('crmZeka.kaydetHatasi'))
  } finally {
    sikayetKaydediliyor.value = false
  }
}

const incelemeyeAl = async (s) => {
  try {
    await crmZekaAPI.sikayetDurum(s.id, 'INCELENIYOR')
    toastBildirim.basarili(t('crmZeka.incelemeyeAlindi'))
    await sikayetYukle()
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('crmZeka.islemBasarisiz'))
  }
}

const cozumDialogAc = (s) => {
  cozumHedef.value = s
  cozumNotu.value = ''
  cozumHata.value = ''
  cozumDialog.value = true
}
const cozumuKaydet = async () => {
  if (!cozumHedef.value) return
  if (!String(cozumNotu.value || '').trim()) {
    cozumHata.value = t('crmZeka.cozumNotuZorunlu')
    return
  }
  cozumHata.value = ''
  cozumKaydediliyor.value = true
  try {
    await crmZekaAPI.sikayetDurum(cozumHedef.value.id, 'COZULDU', cozumNotu.value.trim())
    cozumDialog.value = false
    toastBildirim.basarili(t('crmZeka.cozulduMesaj'))
    await sikayetYukle()
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('crmZeka.islemBasarisiz'))
  } finally {
    cozumKaydediliyor.value = false
  }
}
const sikayetiKapat = async (s) => {
  try {
    await crmZekaAPI.sikayetDurum(s.id, 'KAPANDI', s.cozumNotu || undefined)
    toastBildirim.basarili(t('crmZeka.kapatildiMesaj'))
    await sikayetYukle()
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('crmZeka.islemBasarisiz'))
  }
}
const sikayetSilOnay = (s) => {
  onayAc(t('crmZeka.sil'), t('crmZeka.sikayetSilOnay', { ad: s.baslik || `#${s.id}` }), async () => {
    try {
      await crmZekaAPI.sikayetSil(s.id)
      toastBildirim.basarili(t('crmZeka.sikayetSilindi'))
      await sikayetYukle()
    } catch (err) {
      toastBildirim.hata(err?.response?.data?.message || t('crmZeka.silmeHatasi'))
    }
  })
}

/* ---------- Memnuniyet ---------- */
const anketler = ref([])
const anketYukleniyor = ref(false)
const anketYuklendi = ref(false)
const anketDialog = ref(false)
const anketDuzenleme = ref(false)
const anketKaydediliyor = ref(false)
const anketForm = ref({ id: null, baslik: '', aciklama: '', tur: 'NPS', aktif: true })

const memnuniyet = ref(null)
const cevaplar = ref([])
const cevapCariId = ref(null)
const memnuniyetYukleniyor = ref(false)
const memnuniyetYuklendi = ref(false)

const davetAnketId = ref(null)
const davetCariId = ref(null)
const davetSonuc = ref(null)
const davetOlusturuluyor = ref(false)
const kopyalandi = ref(false)
const tamDavetUrl = computed(() => tamUrlYap(davetSonuc.value?.url || ''))

const anketleriYukle = async () => {
  anketYukleniyor.value = true
  try {
    const r = await crmZekaAPI.anketler()
    anketler.value = listeCikar(r)
    anketYuklendi.value = true
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('crmZeka.hataYukleme'))
    anketler.value = []
  } finally {
    anketYukleniyor.value = false
  }
}

const memnuniyetiYukle = async () => {
  memnuniyetYukleniyor.value = true
  const params = { cariId: cevapCariId.value != null && cevapCariId.value !== '' ? cevapCariId.value : undefined }
  const [m, c] = await Promise.allSettled([
    crmZekaAPI.memnuniyet(params),
    crmZekaAPI.anketCevaplari({ ...params, limit: 100 })
  ])
  if (m.status === 'fulfilled') memnuniyet.value = veriCikar(m.value)
  if (c.status === 'fulfilled') cevaplar.value = listeCikar(c.value)
  memnuniyetYuklendi.value = true
  memnuniyetYukleniyor.value = false
}

const anketDialogAc = (a = null) => {
  anketDuzenleme.value = !!a
  anketForm.value = a
    ? { id: a.id, baslik: a.baslik || '', aciklama: a.aciklama || '', tur: a.tur || 'NPS', aktif: !!a.aktif }
    : { id: null, baslik: '', aciklama: '', tur: 'NPS', aktif: true }
  anketDialog.value = true
}
const anketKaydet = async () => {
  if (!String(anketForm.value.baslik || '').trim()) {
    toastBildirim.uyari(t('crmZeka.anketBaslikZorunlu'))
    return
  }
  anketKaydediliyor.value = true
  try {
    const payload = {
      baslik: anketForm.value.baslik.trim(),
      aciklama: anketForm.value.aciklama || '',
      tur: anketForm.value.tur || 'NPS',
      aktif: !!anketForm.value.aktif
    }
    if (anketDuzenleme.value) await crmZekaAPI.anketGuncelle(anketForm.value.id, payload)
    else await crmZekaAPI.anketOlustur(payload)
    anketDialog.value = false
    toastBildirim.basarili(t('crmZeka.kaydedildi'))
    await anketleriYukle()
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('crmZeka.kaydetHatasi'))
  } finally {
    anketKaydediliyor.value = false
  }
}
const anketAktifDegistir = async (a) => {
  try {
    await crmZekaAPI.anketGuncelle(a.id, {
      baslik: a.baslik,
      aciklama: a.aciklama || '',
      tur: a.tur,
      aktif: !a.aktif
    })
    toastBildirim.basarili(t('crmZeka.anketGuncellendi'))
    await anketleriYukle()
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('crmZeka.kaydetHatasi'))
  }
}
const anketSilOnay = (a) => {
  onayAc(t('crmZeka.sil'), t('crmZeka.anketSilOnay', { ad: a.baslik || `#${a.id}` }), async () => {
    try {
      await crmZekaAPI.anketSil(a.id)
      toastBildirim.basarili(t('crmZeka.anketSilindi'))
      await anketleriYukle()
    } catch (err) {
      toastBildirim.hata(err?.response?.data?.message || t('crmZeka.silmeHatasi'))
    }
  })
}
const davetAnketSec = (a) => {
  davetAnketId.value = a.id
  davetSonuc.value = null
  kopyalandi.value = false
}

const davetOlustur = async () => {
  if (davetAnketId.value == null || davetCariId.value == null) {
    toastBildirim.uyari(t('crmZeka.davetSecimGerekli'))
    return
  }
  davetOlusturuluyor.value = true
  kopyalandi.value = false
  try {
    const r = await crmZekaAPI.anketDavetOlustur(davetAnketId.value, davetCariId.value)
    davetSonuc.value = veriCikar(r)
    toastBildirim.basarili(t('crmZeka.davetOlusturuldu'))
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('crmZeka.davetOlusturulamadi'))
  } finally {
    davetOlusturuluyor.value = false
  }
}
const baglantiKopyala = async () => {
  const ok = await panoyaKopyala(tamDavetUrl.value)
  kopyalandi.value = ok
  if (ok) toastBildirim.basarili(t('crmZeka.baglantiKopyalandi'))
  else toastBildirim.hata(t('crmZeka.baglantiKopyalanamadi'))
}

/* ---------- Onay dialogu ---------- */
const onay = reactive({ acik: false, baslik: '', mesaj: '', islem: null })
const onayAc = (baslik, mesaj, islem) => {
  onay.baslik = baslik
  onay.mesaj = mesaj
  onay.islem = islem
  onay.acik = true
}
const onayOnayla = async () => {
  const islem = onay.islem
  onay.acik = false
  if (typeof islem === 'function') await islem()
}

/* ---------- Sekme yonetimi ---------- */
function sekmeVerisiYukle(sekme) {
  if (sekme === 'genel') return genelYukle()
  if (sekme === 'musteriler') return musterileriYukle()
  if (sekme === 'segmentler') return segmentleriYukle()
  if (sekme === 'karlilik') return karlilikYukle()
  if (sekme === 'temsilciler') return temsilciYukle()
  if (sekme === 'teklif') return teklifYukle()
  if (sekme === 'ziyaretler') return ziyaretYukle()
  if (sekme === 'sikayetler') return sikayetYukle()
  if (sekme === 'memnuniyet') return Promise.all([anketleriYukle(), memnuniyetiYukle()])
  return Promise.resolve()
}

const sekmeSec = (id) => {
  if (aktifSekme.value === id) return
  aktifSekme.value = id
}
const sekmeKaydir = (yon) => {
  const sira = sekmeler.value.findIndex((s) => s.id === aktifSekme.value)
  const yeni = sekmeler.value[(sira + yon + sekmeler.value.length) % sekmeler.value.length]
  if (!yeni) return
  aktifSekme.value = yeni.id
  try {
    document.getElementById(`zeka-tab-${yeni.id}`)?.focus()
  } catch {
    /* odak opsiyonel */
  }
}

watch(aktifSekme, (sekme) => {
  sekmeVerisiYukle(sekme)
})

watch(cevapCariId, () => {
  if (aktifSekme.value === 'memnuniyet') memnuniyetiYukle()
})

onMounted(async () => {
  const queryCari = route?.query?.cariId
  if (queryCari != null && queryCari !== '') {
    const sayi = Number(queryCari)
    if (Number.isFinite(sayi)) musteriAc(sayi)
  }
  await Promise.all([genelYukle(), referanslariYukle()])
})
</script>

<style scoped>
.zeka-sayfa {
  display: flex;
  flex-direction: column;
  gap: var(--space-5);
  min-width: 0;
  padding: 0;
}
.kpi-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(170px, 1fr));
  gap: var(--space-4);
  min-width: 0;
}
.kpi-grid--teklif {
  grid-template-columns: repeat(auto-fit, minmax(160px, 1fr));
}
.kpi-metin-metin {
  display: inline-block;
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: var(--font-lg);
  font-weight: 700;
  font-variant-numeric: tabular-nums;
}
.zeka-iskelet,
.bolum-iskelet {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-3);
}
.bolum-iskelet {
  grid-template-columns: 1fr;
}
.zeka-hesaplama {
  margin: 0;
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.zeka-hata-serit,
.uyari-serit {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-wrap: wrap;
  margin: 0;
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--warning-border);
  border-radius: var(--radius-md);
  background: var(--warning-soft);
  color: var(--warning-on-soft);
  font-size: var(--font-sm);
}
.zeka-hata-serit {
  border-color: var(--danger-border);
  background: var(--danger-soft);
  color: var(--danger-text);
}
.uyari-serit i,
.zeka-hata-serit i {
  flex-shrink: 0;
}
.zeka-sekmeler {
  display: flex;
  align-items: stretch;
  gap: var(--space-1);
  border-bottom: 1px solid var(--border);
  overflow-x: auto;
  scrollbar-width: thin;
  -webkit-overflow-scrolling: touch;
}
.zeka-sekme {
  appearance: none;
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  border: 0;
  border-bottom: 2px solid transparent;
  background: transparent;
  color: var(--text-secondary);
  font-family: inherit;
  font-size: var(--font-md);
  font-weight: 600;
  padding: var(--space-3) var(--space-4);
  min-height: var(--dokunma-hedef);
  white-space: nowrap;
  cursor: pointer;
  transition: color var(--dur-fast) ease, border-color var(--dur-fast) ease, background-color var(--dur-fast) ease;
}
.zeka-sekme:hover {
  color: var(--text-primary);
  background: var(--bg-muted);
}
.zeka-sekme--aktif {
  color: var(--accent-text);
  border-bottom-color: var(--accent);
}
.zeka-sekme:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: -2px;
}
.zeka-panel {
  min-width: 0;
}
.zeka-icerik {
  display: flex;
  flex-direction: column;
  gap: var(--space-5);
  min-width: 0;
}
.zeka-bolum {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  min-width: 0;
  padding: var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-card);
}
.bolum-ust {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.bolum-baslik {
  margin: 0;
  font-size: var(--font-lg);
  font-weight: 700;
  color: var(--text-primary);
}
.bolum-aciklama {
  margin: var(--space-1) 0 0;
  font-size: var(--font-sm);
  color: var(--text-muted);
  max-width: 70ch;
  line-height: 1.5;
}
.genel-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(280px, 1fr));
  gap: var(--space-5);
  align-items: start;
}
.kart-liste {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.liste-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  padding: var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-muted);
  min-width: 0;
}
.liste-kart-alt {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
}
.musteri-link {
  appearance: none;
  border: 0;
  padding: 0;
  background: transparent;
  color: var(--accent-text);
  font-family: inherit;
  font-size: var(--font-md);
  font-weight: 600;
  text-align: left;
  cursor: pointer;
  text-decoration: underline;
  text-decoration-color: transparent;
  overflow-wrap: anywhere;
  min-height: var(--dokunma-hedef);
  display: inline-flex;
  align-items: center;
}
.liste-kart .musteri-link,
.zeka-tablo .musteri-link {
  min-height: auto;
}
.musteri-link:hover {
  text-decoration-color: currentColor;
}
.musteri-link:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
  border-radius: var(--radius-xs);
}
.hucre-alt {
  display: block;
  font-size: var(--font-xs);
  color: var(--text-muted);
  overflow-wrap: anywhere;
}
.hucre-vurgu {
  font-size: var(--font-xs);
  font-weight: 700;
  color: var(--accent-text);
}
.hucre-gerekce {
  max-width: 280px;
  overflow-wrap: anywhere;
}
.gorev-etiket {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  font-size: var(--font-xs);
  color: var(--text-secondary);
  overflow-wrap: anywhere;
}
.segment-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
  gap: var(--space-4);
}
.segment-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  padding: var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-muted);
  min-width: 0;
}
.segment-kart-ust {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: var(--space-2);
  flex-wrap: wrap;
  font-size: var(--font-md);
  color: var(--text-primary);
}
.segment-metrikler {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-3);
  margin: 0;
}
.segment-metrikler dt {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.segment-metrikler dd {
  margin: 0;
  font-size: var(--font-md);
  font-weight: 600;
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
  overflow-wrap: anywhere;
}
.filtre-serit {
  display: flex;
  align-items: flex-end;
  gap: var(--space-3);
  flex-wrap: wrap;
  padding: var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-card);
  min-width: 0;
}
.filtre-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  min-width: 150px;
  flex: 0 1 190px;
}
.filtre-alan--genis {
  flex: 1 1 240px;
}
.filtre-alan label {
  font-size: var(--font-xs);
  font-weight: 600;
  color: var(--text-secondary);
  text-transform: uppercase;
  letter-spacing: 0.3px;
}
.filtre-aksiyon {
  display: flex;
  align-items: center;
  padding-bottom: 2px;
}
.w-full {
  width: 100%;
}
.tablo-kaydir {
  width: 100%;
  overflow-x: auto;
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-card);
}
.zeka-tablo {
  width: 100%;
  border-collapse: collapse;
  font-size: var(--font-sm);
}
.zeka-tablo th,
.zeka-tablo td {
  padding: var(--space-3) var(--space-4);
  text-align: left;
  border-bottom: 1px solid var(--border);
  color: var(--text-primary);
  vertical-align: top;
}
.zeka-tablo th {
  font-size: var(--font-xs);
  font-weight: 700;
  color: var(--text-muted);
  text-transform: uppercase;
  letter-spacing: 0.3px;
  white-space: nowrap;
  background: var(--bg-muted);
}
.zeka-tablo tbody tr:last-child td {
  border-bottom: 0;
}
.satir-tiklanabilir {
  cursor: pointer;
}
.satir-tiklanabilir:hover {
  background: var(--surface-row-hover, var(--bg-muted));
}
.satir-gecikmis {
  background: var(--danger-soft);
}
.satir-gecikmis td:first-child {
  border-left: 3px solid var(--danger);
}
.etiket-satir-ici {
  margin-left: var(--space-2);
  vertical-align: middle;
}
.satir-aksiyonlar {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
}
.sayfalama {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.sayfalama-butonlar {
  display: flex;
  gap: var(--space-2);
}
.davet-sonuc {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  padding: var(--space-4);
  border: 1px solid var(--accent-border);
  border-radius: var(--radius-md);
  background: var(--accent-soft);
}
.davet-sonuc-etiket {
  font-size: var(--font-xs);
  font-weight: 700;
  color: var(--accent-text);
  text-transform: uppercase;
  letter-spacing: 0.3px;
}
.davet-url-satir {
  display: flex;
  gap: var(--space-2);
  align-items: center;
  flex-wrap: wrap;
}
.davet-url-satir > :first-child {
  flex: 1 1 240px;
  min-width: 0;
}
.onay-metin {
  margin: 0;
  font-size: var(--font-md);
  color: var(--text-secondary);
  line-height: 1.5;
}
.cozum-baslik {
  margin: 0;
  font-size: var(--font-md);
  font-weight: 600;
  color: var(--text-primary);
}
.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-4);
}
.form-grid--tek {
  grid-template-columns: 1fr;
}
.form-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  min-width: 0;
}
.form-alan label,
.form-alan-etiket {
  font-size: var(--font-xs);
  font-weight: 600;
  color: var(--text-secondary);
  text-transform: uppercase;
  letter-spacing: 0.3px;
}
.form-alan--genis {
  grid-column: 1 / -1;
}
.form-alan--yatay {
  flex-direction: row;
  align-items: center;
  justify-content: space-between;
}
.hata-metin {
  margin: 0;
  font-size: var(--font-xs);
  color: var(--danger-text);
}
.kpi-empty {
  display: none;
}
@media (max-width: 900px) {
  .kpi-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .filtre-alan,
  .filtre-alan--genis {
    flex: 1 1 160px;
  }
}
@media (max-width: 640px) {
  .zeka-sayfa {
    gap: var(--space-4);
  }
  .kpi-grid,
  .kpi-grid--teklif {
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: var(--space-3);
  }
  .form-grid {
    grid-template-columns: 1fr;
  }
  .form-alan--genis {
    grid-column: auto;
  }
  .bolum-ust {
    align-items: stretch;
    flex-direction: column;
  }
  .filtre-serit {
    align-items: stretch;
    padding: var(--space-3);
  }
  .filtre-alan,
  .filtre-alan--genis {
    flex: 1 1 100%;
    min-width: 0;
  }
  .filtre-aksiyon {
    width: 100%;
  }
  .filtre-aksiyon > * {
    width: 100%;
  }
  .davet-url-satir {
    align-items: stretch;
  }
  .davet-url-satir > * {
    width: 100%;
  }
}
@media (max-width: 359px) {
  .kpi-metin-metin {
    font-size: var(--font-md);
  }
}
@media (prefers-reduced-motion: reduce) {
  .zeka-sekme {
    transition: none;
  }
}
</style>
