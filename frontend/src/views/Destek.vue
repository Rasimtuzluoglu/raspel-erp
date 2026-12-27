<template>
  <div class="destek-sayfa">
    <PageHeader
      :title="t('destek.title')"
      :description="t('destek.subtitle')"
      icon="pi pi-headphones"
    >
      <template #actions>
        <Button
          :label="t('destek.yeniTalep')"
          icon="pi pi-plus"
          data-test="destek-yeni-talep"
          @click="yeniTalepAc"
        />
        <Button
          v-if="yazabilir"
          :label="t('destek.slaAyarlari')"
          icon="pi pi-clock"
          outlined
          data-test="destek-sla-ac"
          @click="slaAc"
        />
        <Button
          v-if="yazabilir"
          :label="t('destek.hazirYanitlar')"
          icon="pi pi-comments"
          outlined
          data-test="destek-hazir-ac"
          @click="hazirAc"
        />
      </template>
    </PageHeader>

    <!-- Ozet / KPI seridi -->
    <div
      v-if="ozetHata"
      class="destek-hata"
      role="alert"
      data-test="destek-ozet-hata"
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
        data-test="destek-ozet-tekrar"
        @click="ozetYukle"
      />
    </div>
    <div
      v-else-if="ozetYukleniyor && !ozet"
      class="destek-kpi-grid"
      aria-hidden="true"
      data-test="destek-kpi-iskelet"
    >
      <div
        v-for="i in 5"
        :key="i"
        class="kpi-iskelet"
      >
        <SkeletonLoader height="86px" />
      </div>
    </div>
    <div
      v-else
      class="destek-kpi-grid"
      data-test="destek-kpi"
    >
      <KpiKart
        :baslik="t('destek.kpiAcik')"
        :deger="ozet?.acik ?? 0"
        icon="pi pi-folder-open"
        ton="bilgi"
        :para-birimi="false"
        data-test="kpi-acik"
      />
      <KpiKart
        :baslik="t('destek.kpiYeni')"
        :deger="ozet?.yeni ?? 0"
        icon="pi pi-plus-circle"
        ton="vurgu"
        :para-birimi="false"
        data-test="kpi-yeni"
      />
      <KpiKart
        :baslik="t('destek.kpiBeklemede')"
        :deger="ozet?.beklemede ?? 0"
        icon="pi pi-clock"
        ton="uyari"
        :para-birimi="false"
        data-test="kpi-beklemede"
      />
      <KpiKart
        :baslik="t('destek.kpiGecikmis')"
        :deger="ozet?.gecikmis ?? 0"
        icon="pi pi-exclamation-triangle"
        ton="tehlike"
        :para-birimi="false"
        data-test="kpi-gecikmis"
      />
      <KpiKart
        :baslik="t('destek.kpiBanaAtanan')"
        :deger="ozet?.banaAtanan ?? 0"
        icon="pi pi-user"
        ton="notr"
        :para-birimi="false"
        data-test="kpi-bana"
      />
    </div>

    <!-- Sekmeler -->
    <div
      class="destek-sekmeler"
      role="tablist"
      :aria-label="t('destek.title')"
    >
      <button
        id="destek-tab-talepler"
        type="button"
        role="tab"
        class="destek-sekme"
        :class="{ 'destek-sekme--aktif': aktifSekme === 'talepler' }"
        :aria-selected="aktifSekme === 'talepler' ? 'true' : 'false'"
        aria-controls="destek-panel-talepler"
        :tabindex="aktifSekme === 'talepler' ? 0 : -1"
        data-test="destek-tab-talepler"
        @click="sekmeSec('talepler')"
        @keydown.right.prevent="sekmeKaydir(1)"
        @keydown.left.prevent="sekmeKaydir(-1)"
      >
        <i
          class="pi pi-ticket"
          aria-hidden="true"
        />
        <span>{{ t('destek.sekmeTalepler') }}</span>
      </button>
      <button
        id="destek-tab-canli"
        type="button"
        role="tab"
        class="destek-sekme"
        :class="{ 'destek-sekme--aktif': aktifSekme === 'canli' }"
        :aria-selected="aktifSekme === 'canli' ? 'true' : 'false'"
        aria-controls="destek-panel-canli"
        :tabindex="aktifSekme === 'canli' ? 0 : -1"
        data-test="destek-tab-canli"
        @click="sekmeSec('canli')"
        @keydown.right.prevent="sekmeKaydir(1)"
        @keydown.left.prevent="sekmeKaydir(-1)"
      >
        <i
          class="pi pi-comment"
          aria-hidden="true"
        />
        <span>{{ t('destek.sekmeCanliDestek') }}</span>
      </button>
    </div>

    <!-- TALEPLER -->
    <section
      v-if="aktifSekme === 'talepler'"
      id="destek-panel-talepler"
      class="destek-panel"
      role="tabpanel"
      aria-labelledby="destek-tab-talepler"
    >
      <div class="talep-filtreler">
        <div class="filtre-alan filtre-alan--ara">
          <label
            class="filtre-etiket"
            for="destek-arama"
          >{{ t('destek.filtreAra') }}</label>
          <span class="filtre-girdi">
            <i
              class="pi pi-search"
              aria-hidden="true"
            />
            <InputText
              id="destek-arama"
              v-model="filtre.q"
              class="w-full"
              :placeholder="t('destek.filtreAraPlaceholder')"
              data-test="destek-filtre-arama"
            />
          </span>
        </div>
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="destek-filtre-durum"
          >{{ t('destek.filtreDurum') }}</label>
          <Select
            v-model="filtre.durum"
            input-id="destek-filtre-durum"
            :aria-label="t('destek.filtreDurum')"
            :options="durumFiltreSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            data-test="destek-filtre-durum"
            @change="filtreDegisti"
          />
        </div>
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="destek-filtre-oncelik"
          >{{ t('destek.filtreOncelik') }}</label>
          <Select
            v-model="filtre.oncelik"
            input-id="destek-filtre-oncelik"
            :aria-label="t('destek.filtreOncelik')"
            :options="oncelikFiltreSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            data-test="destek-filtre-oncelik"
            @change="filtreDegisti"
          />
        </div>
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="destek-filtre-atanan"
          >{{ t('destek.filtreAtanan') }}</label>
          <Select
            v-model="filtre.atananId"
            input-id="destek-filtre-atanan"
            :aria-label="t('destek.filtreAtanan')"
            :options="atananFiltreSecenekleri"
            option-label="ad"
            option-value="id"
            class="w-full"
            data-test="destek-filtre-atanan"
            @change="filtreDegisti"
          />
        </div>
        <div class="filtre-alan filtre-alan--temizle">
          <Button
            :label="t('destek.filtreTemizle')"
            icon="pi pi-filter-slash"
            text
            size="small"
            data-test="destek-filtre-temizle"
            @click="filtreTemizle"
          />
        </div>
      </div>

      <div
        v-if="listeHata"
        class="destek-hata"
        role="alert"
        data-test="destek-liste-hata"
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
          data-test="destek-liste-tekrar"
          @click="talepleriYukle"
        />
      </div>

      <div
        v-else-if="listeYukleniyor"
        class="destek-iskelet"
        aria-hidden="true"
        data-test="destek-liste-iskelet"
      >
        <SkeletonLoader
          v-for="i in 4"
          :key="i"
          :count="1"
          height="62px"
        />
      </div>

      <EmptyState
        v-else-if="!talepler.length"
        yuzey
        icon="pi pi-ticket"
        :message="t('destek.listeBos')"
        :sub-message="t('destek.listeBosAlt')"
        data-test="destek-liste-bos"
      />

      <template v-else>
        <ul
          class="talep-listesi"
          data-test="talep-listesi"
        >
          <li
            v-for="talep in talepler"
            :key="talep.id"
          >
            <button
              type="button"
              class="talep-satir"
              :data-test="`talep-satir-${talep.id}`"
              @click="talepAc(talep.id)"
            >
              <span class="talep-satir-ust">
                <span class="talep-no">{{ talep.talepNo }}</span>
                <span class="talep-konu">{{ talep.konu }}</span>
                <span class="talep-etiket-grup">
                  <Tag
                    :value="durumEtiketi(talep.durum)"
                    :severity="durumSeverity(talep.durum)"
                  />
                  <Tag
                    :value="oncelikEtiketi(talep.oncelik)"
                    :severity="oncelikSeverity(talep.oncelik)"
                  />
                  <Tag
                    v-if="talep.ilkYanitGecikti || talep.cozumGecikti"
                    :value="t('destek.gecikme')"
                    severity="danger"
                  />
                </span>
              </span>
              <span class="talep-satir-alt">
                <span
                  v-if="talep.kisiAd"
                  class="talep-meta"
                >
                  <i
                    class="pi pi-user"
                    aria-hidden="true"
                  />
                  {{ talep.kisiAd }}
                </span>
                <span
                  v-if="talep.kategori"
                  class="talep-meta"
                >
                  <i
                    class="pi pi-tag"
                    aria-hidden="true"
                  />
                  {{ talep.kategori }}
                </span>
                <span
                  v-if="talep.atananAd"
                  class="talep-meta"
                >
                  <i
                    class="pi pi-user-edit"
                    aria-hidden="true"
                  />
                  {{ talep.atananAd }}
                </span>
                <span
                  v-if="talep.sonMesajTarihi"
                  class="talep-meta talep-meta--tarih"
                >
                  <i
                    class="pi pi-clock"
                    aria-hidden="true"
                  />
                  {{ formatTarihSaat(talep.sonMesajTarihi) }}
                </span>
              </span>
            </button>
          </li>
        </ul>

        <div
          v-if="toplamSayfa > 1"
          class="destek-sayfalama"
          data-test="destek-sayfalama"
        >
          <Button
            icon="pi pi-chevron-left"
            :aria-label="t('destek.sayfaOnceki')"
            outlined
            size="small"
            :disabled="sayfa <= 0"
            data-test="destek-sayfa-onceki"
            @click="sayfaDegistir(sayfa - 1)"
          />
          <span class="sayfa-bilgi">
            {{ t('destek.sayfaBilgi', { sayfa: sayfa + 1, toplam: toplamSayfa }) }}
          </span>
          <Button
            icon="pi pi-chevron-right"
            :aria-label="t('destek.sayfaSonraki')"
            outlined
            size="small"
            :disabled="sayfa + 1 >= toplamSayfa"
            data-test="destek-sayfa-sonraki"
            @click="sayfaDegistir(sayfa + 1)"
          />
        </div>
      </template>
    </section>

    <!-- CANLI DESTEK -->
    <section
      v-else
      id="destek-panel-canli"
      class="destek-panel"
      role="tabpanel"
      aria-labelledby="destek-tab-canli"
    >
      <div class="canli-yerlesim">
        <aside class="canli-liste-alani">
          <div class="canli-liste-ust">
            <label
              class="filtre-etiket"
              for="canli-filtre"
            >{{ t('destek.canli.oturumlar') }}</label>
            <div class="canli-liste-arac">
              <Select
                v-model="canliFiltre"
                input-id="canli-filtre"
                :options="canliFiltreSecenekleri"
                option-label="label"
                option-value="value"
                class="canli-filtre-sec"
                data-test="canli-filtre"
                @change="canliOturumlariYukle()"
              />
              <Button
                icon="pi pi-refresh"
                :aria-label="t('common.refresh')"
                outlined
                size="small"
                data-test="canli-yenile"
                @click="canliYenile"
              />
            </div>
          </div>

          <div
            v-if="canliListeHata"
            class="destek-hata"
            role="alert"
            data-test="canli-liste-hata"
          >
            <span>{{ canliListeHata }}</span>
            <Button
              :label="t('common.tekrarDene')"
              icon="pi pi-refresh"
              size="small"
              outlined
              @click="canliOturumlariYukle()"
            />
          </div>
          <div
            v-else-if="canliListeYukleniyor && !canliOturumlar.length"
            aria-hidden="true"
          >
            <SkeletonLoader
              v-for="i in 3"
              :key="i"
              :count="1"
              height="58px"
            />
          </div>
          <p
            v-else-if="!canliOturumlar.length"
            class="canli-bos"
            data-test="canli-liste-bos"
          >
            {{ t('destek.canli.oturumYok') }}
          </p>
          <ul
            v-else
            class="canli-oturumlar"
            data-test="canli-oturumlar"
          >
            <li
              v-for="oturum in canliOturumlar"
              :key="oturum.id"
            >
              <button
                type="button"
                class="canli-oturum"
                :class="{ 'canli-oturum--secili': seciliOturumId === oturum.id }"
                :data-test="`canli-oturum-${oturum.id}`"
                @click="oturumSec(oturum.id)"
              >
                <span class="canli-oturum-ust">
                  <span class="canli-oturum-ad">{{ oturum.ziyaretciAd || oturum.ziyaretciEposta || t('destek.canli.ziyaretci') }}</span>
                  <Tag
                    :value="canliDurumEtiketi(oturum.durum)"
                    :severity="canliDurumSeverity(oturum.durum)"
                  />
                </span>
                <span class="canli-oturum-son">{{ oturum.sonMesaj || t('destek.canli.sonMesajYok') }}</span>
                <span class="canli-oturum-tarih">{{ formatTarihSaat(oturum.sonMesajTarihi) }}</span>
              </button>
            </li>
          </ul>
        </aside>

        <div class="canli-sohbet">
          <template v-if="seciliOturumId">
            <header class="canli-sohbet-ust">
              <div class="canli-sohbet-bilgi">
                <h2 class="canli-sohbet-baslik">
                  {{ seciliOturum?.oturum?.ziyaretciAd || t('destek.canli.ziyaretci') }}
                </h2>
                <p class="canli-sohbet-alt">
                  <span v-if="seciliOturum?.oturum?.ziyaretciEposta">{{ seciliOturum.oturum.ziyaretciEposta }}</span>
                  <Tag
                    v-if="seciliOturum?.oturum?.durum"
                    :value="canliDurumEtiketi(seciliOturum.oturum.durum)"
                    :severity="canliDurumSeverity(seciliOturum.oturum.durum)"
                  />
                </p>
              </div>
              <Button
                v-if="seciliOturum?.oturum?.durum && seciliOturum.oturum.durum !== 'KAPALI'"
                :label="t('destek.canli.sohbetKapat')"
                icon="pi pi-power-off"
                severity="danger"
                outlined
                size="small"
                :loading="canliKapatiliyor"
                data-test="canli-kapat"
                @click="sohbetiKapat"
              />
            </header>

            <div
              v-if="sohbetHata"
              class="destek-hata"
              role="alert"
              data-test="canli-sohbet-hata"
            >
              <span>{{ sohbetHata }}</span>
              <Button
                :label="t('common.tekrarDene')"
                icon="pi pi-refresh"
                size="small"
                outlined
                @click="seciliOturumYukle()"
              />
            </div>
            <div
              v-else-if="seciliYukleniyor && !seciliOturum"
              class="canli-mesajlar"
              aria-hidden="true"
            >
              <SkeletonLoader
                :count="3"
                height="42px"
              />
            </div>
            <div
              v-else
              class="canli-mesajlar"
              role="log"
              aria-live="polite"
              data-test="canli-mesajlar"
            >
              <p
                v-if="!seciliMesajlar.length"
                class="canli-bos"
              >
                {{ t('destek.canli.sohbetMesajYok') }}
              </p>
              <div
                v-for="mesaj in seciliMesajlar"
                :key="mesaj.id"
                class="sohbet-mesaj"
                :class="`sohbet-mesaj--${(mesaj.gonderen || 'sistem').toLowerCase()}`"
              >
                <div class="sohbet-mesaj-ust">
                  <span class="sohbet-mesaj-ad">{{ mesaj.gonderenAd || canliGonderenEtiketi(mesaj.gonderen) }}</span>
                  <time class="sohbet-mesaj-saat">{{ formatTarihSaat(mesaj.olusturmaTarihi) }}</time>
                </div>
                <p class="sohbet-mesaj-icerik">
                  {{ mesaj.icerik }}
                </p>
              </div>
            </div>

            <form
              v-if="seciliOturum?.oturum?.durum !== 'KAPALI'"
              class="canli-gonder"
              data-test="canli-gonder-form"
              @submit.prevent="canliMesajGonder"
            >
              <InputText
                v-model="canliYanit"
                class="w-full"
                :placeholder="t('destek.canli.sohbetYanitPlaceholder')"
                :aria-label="t('destek.canli.sohbetYanitPlaceholder')"
                :disabled="canliGonderiliyor"
                data-test="canli-yanit"
              />
              <Button
                type="submit"
                icon="pi pi-send"
                :label="t('destek.canli.gonder')"
                :loading="canliGonderiliyor"
                :disabled="!canliYanit.trim()"
                data-test="canli-gonder"
              />
            </form>
            <p
              v-else
              class="canli-kapali"
              role="status"
              data-test="canli-kapali"
            >
              {{ t('destek.canli.sohbetKapatildi') }}
            </p>
          </template>
          <div
            v-else
            class="canli-sec-bos"
            data-test="canli-sec-bos"
          >
            <i
              class="pi pi-comments"
              aria-hidden="true"
            />
            <p>{{ t('destek.canli.oturumSec') }}</p>
            <p class="canli-sec-alt">
              {{ t('destek.canli.oturumSecAlt') }}
            </p>
          </div>
        </div>
      </div>

      <!-- Widget ayarlari -->
      <section
        class="widget-kart"
        data-test="canli-widget"
      >
        <div class="widget-baslik-alan">
          <h2 class="widget-baslik">
            <i
              class="pi pi-code"
              aria-hidden="true"
            />
            {{ t('destek.canli.widgetBaslik') }}
          </h2>
          <p class="widget-aciklama">
            {{ t('destek.canli.widgetAciklama') }}
          </p>
        </div>

        <div
          v-if="ayarYukleniyor && !ayar"
          aria-hidden="true"
        >
          <SkeletonLoader
            :count="2"
            height="44px"
          />
        </div>
        <div
          v-else-if="ayarHata"
          class="destek-hata"
          role="alert"
          data-test="widget-hata"
        >
          <span>{{ ayarHata }}</span>
          <Button
            :label="t('common.tekrarDene')"
            icon="pi pi-refresh"
            size="small"
            outlined
            data-test="widget-tekrar"
            @click="widgetYukle"
          />
        </div>
        <template v-else-if="ayar">
          <div class="widget-satir">
            <span class="widget-etiket">{{ t('destek.canli.widgetAnahtar') }}</span>
            <div class="widget-kopya">
              <code
                class="widget-kod"
                data-test="widget-anahtar"
              >{{ ayar.widgetAnahtari }}</code>
              <Button
                icon="pi pi-copy"
                :label="t('destek.canli.widgetKopyala')"
                size="small"
                outlined
                data-test="widget-anahtar-kopyala"
                @click="kopyala(ayar.widgetAnahtari, t('destek.canli.widgetKopyalandi'))"
              />
            </div>
          </div>
          <div class="widget-satir widget-satir--dikey">
            <span class="widget-etiket">{{ t('destek.canli.widgetKod') }}</span>
            <div class="widget-kopya widget-kopya--kod">
              <pre
                class="widget-embed"
                data-test="widget-embed"
              ><code>{{ embedKodu }}</code></pre>
              <Button
                icon="pi pi-copy"
                :label="t('destek.canli.widgetKopyala')"
                size="small"
                outlined
                data-test="widget-kod-kopyala"
                @click="kopyala(embedKodu, t('destek.canli.widgetKopyalandi'))"
              />
            </div>
          </div>
          <div class="widget-satir">
            <label
              class="widget-etiket"
              for="widget-aktif"
            >{{ t('destek.canli.widgetAktif') }}</label>
            <ToggleSwitch
              v-model="ayarForm.aktif"
              input-id="widget-aktif"
              :disabled="!yazabilir || ayarKaydediliyor"
              data-test="widget-aktif"
            />
          </div>
          <div class="widget-satir widget-satir--dikey">
            <label
              class="widget-etiket"
              for="widget-karsilama"
            >{{ t('destek.canli.widgetKarsilama') }}</label>
            <Textarea
              id="widget-karsilama"
              v-model="ayarForm.karsilamaMesaji"
              rows="2"
              class="w-full"
              :disabled="!yazabilir || ayarKaydediliyor"
              data-test="widget-karsilama"
            />
          </div>
          <div class="widget-aksiyonlar">
            <Button
              :label="t('destek.canli.widgetKaydet')"
              icon="pi pi-save"
              :loading="ayarKaydediliyor"
              :disabled="!yazabilir"
              data-test="widget-kaydet"
              @click="widgetKaydet"
            />
            <Button
              :label="t('destek.canli.widgetYenile')"
              icon="pi pi-refresh"
              outlined
              :loading="anahtarYenileniyor"
              :disabled="!yazabilir"
              data-test="widget-yenile"
              @click="widgetAnahtarYenile"
            />
          </div>
        </template>
      </section>
    </section>

    <!-- TALEP DETAY -->
    <AppDialog
      v-model:visible="detayGorunur"
      :header="detayBasligi"
      size="xl"
      data-test="talep-detay-dialog"
    >
      <div
        v-if="detayYukleniyor"
        class="detay-durum"
        role="status"
        aria-live="polite"
        data-test="talep-detay-yukleniyor"
      >
        <i
          class="pi pi-spin pi-spinner"
          aria-hidden="true"
        />
        <span>{{ t('destek.detayYukleniyor') }}</span>
      </div>
      <div
        v-else-if="detayHata"
        class="destek-hata"
        role="alert"
        data-test="talep-detay-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ detayHata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="seciliTalepYenile"
        />
      </div>
      <template v-else-if="detay">
        <div class="detay-ust">
          <div class="detay-ust-bilgi">
            <p class="detay-no">
              {{ detay.talep.talepNo }}
            </p>
            <h2 class="detay-konu">
              {{ detay.talep.konu }}
            </h2>
            <div class="detay-etiketler">
              <Tag
                :value="durumEtiketi(detay.talep.durum)"
                :severity="durumSeverity(detay.talep.durum)"
              />
              <Tag
                :value="oncelikEtiketi(detay.talep.oncelik)"
                :severity="oncelikSeverity(detay.talep.oncelik)"
              />
              <Tag
                v-if="detay.talep.kategori"
                :value="detay.talep.kategori"
                severity="secondary"
              />
              <Tag
                v-if="detay.talep.kanal"
                :value="kanalEtiketi(detay.talep.kanal)"
                severity="secondary"
              />
              <Tag
                v-if="detay.talep.ilkYanitGecikti"
                :value="t('destek.ilkYanitGecikti')"
                severity="danger"
              />
              <Tag
                v-if="detay.talep.cozumGecikti"
                :value="t('destek.cozumGecikti')"
                severity="danger"
              />
            </div>
          </div>
          <div class="detay-aksiyonlar">
            <template v-if="yazabilir">
              <Button
                v-if="!['COZULDU', 'KAPALI'].includes(detay.talep.durum)"
                :label="t('destek.durumCozuldu')"
                icon="pi pi-check"
                severity="success"
                size="small"
                :loading="durumGuncelleniyor"
                data-test="talep-cozuldu"
                @click="durumDegistir('COZULDU')"
              />
              <Button
                v-if="detay.talep.durum !== 'KAPALI'"
                :label="t('destek.durumKapat')"
                icon="pi pi-power-off"
                severity="danger"
                outlined
                size="small"
                :loading="durumGuncelleniyor"
                data-test="talep-kapat"
                @click="durumDegistir('KAPALI')"
              />
              <Button
                v-if="['COZULDU', 'KAPALI'].includes(detay.talep.durum)"
                :label="t('destek.durumYenidenAc')"
                icon="pi pi-replay"
                outlined
                size="small"
                :loading="durumGuncelleniyor"
                data-test="talep-yeniden-ac"
                @click="durumDegistir('ACIK')"
              />
            </template>
            <Button
              v-if="detay.talep.portalToken"
              icon="pi pi-link"
              :label="t('destek.portalLinkiKopyala')"
              outlined
              size="small"
              data-test="talep-portal-kopyala"
              @click="portalLinkiKopyala"
            />
          </div>
        </div>

        <dl class="detay-grid">
          <div class="detay-alan">
            <dt>{{ t('destek.kisi') }}</dt>
            <dd>
              <span>{{ detay.talep.kisiAd || '-' }}</span>
              <span v-if="detay.talep.kisiEposta"> · {{ detay.talep.kisiEposta }}</span>
              <span v-if="detay.talep.kisiTelefon"> · {{ detay.talep.kisiTelefon }}</span>
            </dd>
          </div>
          <div class="detay-alan">
            <dt>{{ t('destek.atanan') }}</dt>
            <dd>{{ detay.talep.atananAd || t('destek.atanmadi') }}</dd>
          </div>
          <div class="detay-alan">
            <dt>{{ t('destek.olusturma') }}</dt>
            <dd>{{ formatTarihSaat(detay.talep.olusturmaTarihi) || '-' }}</dd>
          </div>
          <div class="detay-alan">
            <dt>{{ t('destek.ilkYanit') }}</dt>
            <dd>
              {{ t('destek.hedef') }}: {{ formatTarihSaat(detay.talep.ilkYanitHedef) || '-' }}
              <span v-if="detay.talep.ilkYanitGecikti"> · {{ t('destek.gecikti') }}</span>
            </dd>
          </div>
          <div class="detay-alan">
            <dt>{{ t('destek.cozum') }}</dt>
            <dd>
              {{ t('destek.hedef') }}: {{ formatTarihSaat(detay.talep.cozumHedef) || '-' }}
              <span v-if="detay.talep.cozumGecikti"> · {{ t('destek.gecikti') }}</span>
            </dd>
          </div>
          <div class="detay-alan">
            <dt>{{ t('destek.etiketler') }}</dt>
            <dd>
              <span
                v-for="etiket in detayEtiketleri"
                :key="etiket"
                class="detay-etiket"
              >{{ etiket }}</span>
              <span v-if="!detayEtiketleri.length">{{ t('destek.etiketYok') }}</span>
            </dd>
          </div>
        </dl>

        <p
          v-if="detay.talep.aciklama"
          class="detay-aciklama"
        >
          {{ detay.talep.aciklama }}
        </p>

        <div
          v-if="yazabilir"
          class="detay-guncelle"
        >
          <div class="guncelle-alan">
            <label
              class="filtre-etiket"
              for="detay-atanan"
            >{{ t('destek.atanan') }}</label>
            <Select
              v-model="detayForm.atananKullaniciId"
              input-id="detay-atanan"
              :options="kullanicilar"
              option-label="ad"
              option-value="id"
              :placeholder="t('destek.atanmadi')"
              show-clear
              class="w-full"
              data-test="detay-atanan"
            />
          </div>
          <div class="guncelle-alan">
            <label
              class="filtre-etiket"
              for="detay-kategori"
            >{{ t('destek.kategori') }}</label>
            <InputText
              id="detay-kategori"
              v-model="detayForm.kategori"
              class="w-full"
              data-test="detay-kategori"
            />
          </div>
          <div class="guncelle-alan">
            <label
              class="filtre-etiket"
              for="detay-etiket"
            >{{ t('destek.etiketler') }}</label>
            <InputText
              id="detay-etiket"
              v-model="detayForm.etiketler"
              class="w-full"
              :placeholder="t('destek.talepEtiketIpucu')"
              data-test="detay-etiket"
            />
          </div>
          <div class="guncelle-alan guncelle-alan--buton">
            <Button
              :label="t('destek.bilgiGuncelle')"
              icon="pi pi-check"
              size="small"
              :loading="detayGuncelleniyor"
              data-test="detay-guncelle"
              @click="detayBilgiGuncelle"
            />
          </div>
        </div>

        <h3 class="detay-bolum-baslik">
          {{ t('destek.mesajlar') }}
        </h3>
        <div
          class="mesaj-listesi"
          role="log"
          aria-live="polite"
          data-test="talep-mesajlari"
        >
          <p
            v-if="!detay.mesajlar.length"
            class="mesaj-bos"
          >
            {{ t('destek.mesajYok') }}
          </p>
          <article
            v-for="mesaj in detay.mesajlar"
            :key="mesaj.id"
            class="mesaj"
            :class="`mesaj--${mesajSinifi(mesaj.yon)}`"
          >
            <header class="mesaj-ust">
              <span class="mesaj-yon">{{ yonEtiketi(mesaj.yon) }}</span>
              <span
                v-if="mesaj.gonderenAd"
                class="mesaj-gonderen"
              >{{ mesaj.gonderenAd }}</span>
              <time class="mesaj-tarih">{{ formatTarihSaat(mesaj.olusturmaTarihi) }}</time>
            </header>
            <p class="mesaj-icerik">
              {{ mesaj.icerik }}
            </p>
          </article>
        </div>

        <div
          v-if="yazabilir"
          class="yanit-alani"
        >
          <div class="yanit-ust">
            <label
              class="filtre-etiket"
              for="detay-yanit"
            >{{ t('destek.yanitBaslik') }}</label>
            <Select
              v-model="seciliHazirYanit"
              :options="hazirYanitlar"
              option-label="baslik"
              option-value="id"
              :placeholder="t('destek.hazirYanitSec')"
              class="hazir-sec"
              data-test="detay-hazir-sec"
              @change="hazirYanitUygula"
            />
          </div>
          <Textarea
            id="detay-yanit"
            v-model="yanitMetni"
            rows="3"
            class="w-full"
            :placeholder="t('destek.yanitPlaceholder')"
            data-test="detay-yanit"
          />
          <p
            v-if="yanitHata"
            class="alan-hata"
            role="alert"
            data-test="detay-yanit-hata"
          >
            {{ yanitHata }}
          </p>
          <div class="yanit-butonlar">
            <Button
              :label="t('destek.yanitGonder')"
              icon="pi pi-send"
              :loading="yanitGonderiliyor"
              data-test="detay-yanit-gonder"
              @click="yanitGonder('AJAN')"
            />
            <Button
              :label="t('destek.icNotGonder')"
              icon="pi pi-lock"
              outlined
              :loading="yanitGonderiliyor"
              data-test="detay-ic-not-gonder"
              @click="yanitGonder('IC_NOT')"
            />
          </div>
        </div>
        <p
          v-else
          class="yanit-okunur"
        >
          {{ t('destek.yanitYetkisiYok') }}
        </p>
      </template>
    </AppDialog>

    <!-- YENI TALEP -->
    <AppDialog
      v-model:visible="yeniGorunur"
      :header="t('destek.yeniTalepBaslik')"
      size="lg"
      data-test="yeni-talep-dialog"
    >
      <form
        class="form-grid"
        novalidate
        data-test="yeni-talep-form"
        @submit.prevent="talepOlustur"
      >
        <FormField
          :label="t('destek.talepKonu')"
          :required="true"
          :error="yeniHata.konu"
        >
          <template #default="{ id, hataId, hatali }">
            <InputText
              :id="id"
              v-model="yeniForm.konu"
              class="w-full"
              :placeholder="t('destek.talepKonuPlaceholder')"
              :invalid="hatali"
              :aria-invalid="hatali ? 'true' : undefined"
              :aria-describedby="hatali ? hataId : undefined"
              data-test="yeni-talep-konu"
            />
          </template>
        </FormField>

        <FormField
          :label="t('destek.talepAciklama')"
          :required="true"
          :error="yeniHata.aciklama"
        >
          <template #default="{ id, hataId, hatali }">
            <Textarea
              :id="id"
              v-model="yeniForm.aciklama"
              rows="4"
              class="w-full"
              :placeholder="t('destek.talepAciklamaPlaceholder')"
              :invalid="hatali"
              :aria-invalid="hatali ? 'true' : undefined"
              :aria-describedby="hatali ? hataId : undefined"
              data-test="yeni-talep-aciklama"
            />
          </template>
        </FormField>

        <div class="form-iki-kolon">
          <FormField :label="t('destek.talepOncelik')">
            <template #default="{ id, etiketId }">
              <Select
                v-model="yeniForm.oncelik"
                :input-id="id"
                :options="oncelikSecenekleri"
                option-label="label"
                option-value="value"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="yeni-talep-oncelik"
              />
            </template>
          </FormField>
          <FormField :label="t('destek.talepKanal')">
            <template #default="{ id, etiketId }">
              <Select
                v-model="yeniForm.kanal"
                :input-id="id"
                :options="kanalSecenekleri"
                option-label="label"
                option-value="value"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="yeni-talep-kanal"
              />
            </template>
          </FormField>
          <FormField :label="t('destek.talepKategori')">
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="yeniForm.kategori"
                class="w-full"
                data-test="yeni-talep-kategori"
              />
            </template>
          </FormField>
          <FormField :label="t('destek.talepAtanan')">
            <template #default="{ id, etiketId }">
              <Select
                v-model="yeniForm.atananKullaniciId"
                :input-id="id"
                :options="kullanicilar"
                option-label="ad"
                option-value="id"
                :placeholder="t('destek.atanmadi')"
                show-clear
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="yeni-talep-atanan"
              />
            </template>
          </FormField>
          <FormField :label="t('destek.talepKisiAd')">
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="yeniForm.kisiAd"
                class="w-full"
                data-test="yeni-talep-kisi-ad"
              />
            </template>
          </FormField>
          <FormField :label="t('destek.talepKisiEposta')">
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="yeniForm.kisiEposta"
                type="email"
                class="w-full"
                data-test="yeni-talep-kisi-eposta"
              />
            </template>
          </FormField>
          <FormField :label="t('destek.talepKisiTelefon')">
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="yeniForm.kisiTelefon"
                type="tel"
                class="w-full"
                data-test="yeni-talep-kisi-telefon"
              />
            </template>
          </FormField>
          <FormField :label="t('destek.talepEkip')">
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="yeniForm.ekip"
                class="w-full"
                data-test="yeni-talep-ekip"
              />
            </template>
          </FormField>
          <FormField
            :label="t('destek.talepEtiketler')"
            :hint="t('destek.talepEtiketIpucu')"
          >
            <template #default="{ id, ipucuId }">
              <InputText
                :id="id"
                v-model="yeniForm.etiketler"
                class="w-full"
                :aria-describedby="ipucuId"
                data-test="yeni-talep-etiketler"
              />
            </template>
          </FormField>
        </div>
        <p
          v-if="yeniGenelHata"
          class="alan-hata"
          role="alert"
          data-test="yeni-talep-hata"
        >
          {{ yeniGenelHata }}
        </p>
      </form>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="yeni-talep-vazgec"
          @click="yeniGorunur = false"
        />
        <Button
          :label="t('destek.olustur')"
          icon="pi pi-check"
          :loading="yeniGonderiliyor"
          data-test="yeni-talep-gonder"
          @click="talepOlustur"
        />
      </template>
    </AppDialog>

    <!-- SLA AYARLARI -->
    <AppDialog
      v-model:visible="slaGorunur"
      :header="t('destek.slaBaslik')"
      size="md"
      data-test="sla-dialog"
    >
      <p class="dialog-aciklama">
        {{ t('destek.slaAciklama') }}
      </p>
      <div
        v-if="slaYukleniyor"
        class="detay-durum"
        role="status"
        aria-live="polite"
      >
        <i
          class="pi pi-spin pi-spinner"
          aria-hidden="true"
        />
        <span>{{ t('destek.slaYukleniyor') }}</span>
      </div>
      <div
        v-else-if="slaHata"
        class="destek-hata"
        role="alert"
        data-test="sla-hata"
      >
        <span>{{ slaHata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="slaYukle"
        />
      </div>
      <div
        v-else
        class="sla-tablo-alan"
      >
        <table class="sla-tablo">
          <thead>
            <tr>
              <th scope="col">
                {{ t('destek.talepOncelik') }}
              </th>
              <th scope="col">
                {{ t('destek.slaIlkYanit') }}
              </th>
              <th scope="col">
                {{ t('destek.slaCozum') }}
              </th>
            </tr>
          </thead>
          <tbody>
            <tr
              v-for="satir in slaListe"
              :key="satir.oncelik"
            >
              <th scope="row">
                {{ oncelikEtiketi(satir.oncelik) }}
              </th>
              <td>
                <InputNumber
                  v-model="satir.ilkYanitDakika"
                  :min="0"
                  :aria-label="`${oncelikEtiketi(satir.oncelik)} ${t('destek.slaIlkYanit')}`"
                  :data-test="`sla-ilk-${satir.oncelik}`"
                />
              </td>
              <td>
                <InputNumber
                  v-model="satir.cozumDakika"
                  :min="0"
                  :aria-label="`${oncelikEtiketi(satir.oncelik)} ${t('destek.slaCozum')}`"
                  :data-test="`sla-cozum-${satir.oncelik}`"
                />
              </td>
            </tr>
          </tbody>
        </table>
        <p class="sla-birim">
          {{ t('destek.slaDakika') }}
        </p>
      </div>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          @click="slaGorunur = false"
        />
        <Button
          :label="t('destek.slaKaydet')"
          icon="pi pi-check"
          :loading="slaKaydediliyor"
          :disabled="slaYukleniyor || !!slaHata"
          data-test="sla-kaydet"
          @click="slaKaydet"
        />
      </template>
    </AppDialog>

    <!-- HAZIR YANITLAR -->
    <AppDialog
      v-model:visible="hazirGorunur"
      :header="t('destek.hazirBaslik')"
      size="lg"
      data-test="hazir-dialog"
    >
      <div class="hazir-form">
        <div class="form-grid">
          <FormField
            :label="t('destek.hzBaslik')"
            :required="true"
          >
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="hazirForm.baslik"
                class="w-full"
                data-test="hazir-baslik"
              />
            </template>
          </FormField>
          <FormField :label="t('destek.hzKategori')">
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="hazirForm.kategori"
                class="w-full"
                data-test="hazir-kategori"
              />
            </template>
          </FormField>
          <FormField
            :label="t('destek.hzIcerik')"
            :required="true"
          >
            <template #default="{ id }">
              <Textarea
                :id="id"
                v-model="hazirForm.icerik"
                rows="3"
                class="w-full"
                data-test="hazir-icerik"
              />
            </template>
          </FormField>
        </div>
        <p
          v-if="hazirHata"
          class="alan-hata"
          role="alert"
          data-test="hazir-hata"
        >
          {{ hazirHata }}
        </p>
        <Button
          :label="t('destek.hzEkle')"
          icon="pi pi-plus"
          :loading="hazirEkleniyor"
          data-test="hazir-ekle"
          @click="hazirEkle"
        />
      </div>

      <h3 class="detay-bolum-baslik">
        {{ t('destek.hazirYanitlar') }}
      </h3>
      <div
        v-if="hazirYukleniyor"
        aria-hidden="true"
      >
        <SkeletonLoader
          :count="2"
          height="42px"
        />
      </div>
      <p
        v-else-if="!hazirYanitlar.length"
        class="mesaj-bos"
        data-test="hazir-liste-bos"
      >
        {{ t('destek.hzListeBos') }}
      </p>
      <ul
        v-else
        class="hazir-liste"
        data-test="hazir-liste"
      >
        <li
          v-for="yanit in hazirYanitlar"
          :key="yanit.id"
          class="hazir-satir"
        >
          <div class="hazir-satir-bilgi">
            <strong>{{ yanit.baslik }}</strong>
            <span
              v-if="yanit.kategori"
              class="detay-etiket"
            >{{ yanit.kategori }}</span>
            <p class="hazir-satir-icerik">
              {{ yanit.icerik }}
            </p>
          </div>
          <Button
            icon="pi pi-trash"
            :aria-label="t('destek.hzSil')"
            severity="danger"
            text
            size="small"
            :loading="hazirSilinenId === yanit.id"
            :data-test="`hazir-sil-${yanit.id}`"
            @click="hazirSil(yanit.id)"
          />
        </li>
      </ul>
      <template #footer>
        <Button
          :label="t('common.close')"
          icon="pi pi-times"
          class="p-button-text"
          @click="hazirGorunur = false"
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
import ToggleSwitch from 'primevue/toggleswitch'
import { destekAPI, canliDestekAPI } from '../api/index.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { useAuthStore } from '../stores/authStore.js'
import { formatTarihSaat } from '../utils/format.js'
import { panoyaKopyala, tamUrlYap } from '../utils/crmZekaFormat.js'

const { t } = useI18n()
const toastBildirim = useToastBildirim()
const authStore = useAuthStore()

const yazabilir = computed(() => {
  try {
    return Boolean(authStore.isAdmin || authStore.hasPermission?.('DESTEK_WRITE'))
  } catch {
    return false
  }
})

const ONCELIKLER = ['DUSUK', 'NORMAL', 'YUKSEK', 'ACIL']
const KANALLAR = ['WEB', 'EPOSTA', 'TELEFON', 'CANLI_DESTEK', 'SAHA', 'DIGER']
const SLA_VARSAYILAN = {
  DUSUK: { ilkYanitDakika: 480, cozumDakika: 2880 },
  NORMAL: { ilkYanitDakika: 240, cozumDakika: 1440 },
  YUKSEK: { ilkYanitDakika: 120, cozumDakika: 480 },
  ACIL: { ilkYanitDakika: 30, cozumDakika: 120 }
}

const hataMetni = (hata, varsayilan) =>
  hata?.response?.data?.message || hata?.response?.data?.error || varsayilan

const etiketListesi = (deger) => {
  if (Array.isArray(deger)) return deger.map((x) => String(x).trim()).filter(Boolean)
  return String(deger || '')
    .split(',')
    .map((x) => x.trim())
    .filter(Boolean)
}

const etiketMetni = (deger) => etiketListesi(deger).join(', ')

/* ------------------------- Ozet + kullanicilar ------------------------- */
const ozet = ref(null)
const ozetYukleniyor = ref(false)
const ozetHata = ref('')

const ozetYukle = async () => {
  ozetYukleniyor.value = true
  ozetHata.value = ''
  try {
    const res = await destekAPI.ozet()
    ozet.value = res?.data || {}
  } catch (e) {
    ozetHata.value = hataMetni(e, t('destek.ozetHata'))
  } finally {
    ozetYukleniyor.value = false
  }
}

const kullanicilar = ref([])
const kullanicilariYukle = async () => {
  try {
    const res = await destekAPI.kullanicilar()
    kullanicilar.value = Array.isArray(res?.data) ? res.data : []
  } catch {
    kullanicilar.value = []
  }
}

/* ------------------------- Sekmeler ------------------------- */
const aktifSekme = ref('talepler')
const sekmeler = ['talepler', 'canli']

const sekmeSec = (id) => {
  if (aktifSekme.value === id) return
  aktifSekme.value = id
  if (id === 'canli') canliSekmeAc()
  else canliPollingDurdur()
}

const sekmeKaydir = (yon) => {
  const sira = sekmeler.indexOf(aktifSekme.value)
  const hedef = sekmeler[(sira + yon + sekmeler.length) % sekmeler.length]
  sekmeSec(hedef)
}

/* ------------------------- Talepler ------------------------- */
const filtre = reactive({ q: '', durum: '', oncelik: '', atananId: '' })
const sayfa = ref(0)
const toplamSayfa = ref(0)
const talepler = ref([])
const listeYukleniyor = ref(false)
const listeHata = ref('')
let aramaZamanlayici = null

const durumFiltreSecenekleri = computed(() => [
  { value: '', label: t('destek.tumDurumlar') },
  { value: 'YENI', label: t('destek.durumYENI') },
  { value: 'ACIK', label: t('destek.durumACIK') },
  { value: 'BEKLEMEDE', label: t('destek.durumBEKLEMEDE') },
  { value: 'COZULDU', label: t('destek.durumCOZULDU') },
  { value: 'KAPALI', label: t('destek.durumKAPALI') }
])

const oncelikFiltreSecenekleri = computed(() => [
  { value: '', label: t('destek.tumOncelikler') },
  ...ONCELIKLER.map((o) => ({ value: o, label: oncelikEtiketi(o) }))
])

const atananFiltreSecenekleri = computed(() => [
  { id: '', ad: t('destek.tumKullanicilar') },
  ...kullanicilar.value
])

const filtreDegisti = () => {
  sayfa.value = 0
  talepleriYukle()
}

const filtreTemizle = () => {
  filtre.q = ''
  filtre.durum = ''
  filtre.oncelik = ''
  filtre.atananId = ''
  sayfa.value = 0
  talepleriYukle()
}

const sayfaDegistir = (yeni) => {
  if (yeni < 0 || (toplamSayfa.value && yeni >= toplamSayfa.value)) return
  sayfa.value = yeni
  talepleriYukle()
}

const talepleriYukle = async () => {
  listeYukleniyor.value = true
  listeHata.value = ''
  try {
    const params = { sayfa: sayfa.value, boyut: 20 }
    if (filtre.q?.trim()) params.q = filtre.q.trim()
    if (filtre.durum) params.durum = filtre.durum
    if (filtre.oncelik) params.oncelik = filtre.oncelik
    if (filtre.atananId !== '' && filtre.atananId != null) params.atananId = filtre.atananId
    const res = await destekAPI.talepler(params)
    const veri = res?.data || {}
    talepler.value = Array.isArray(veri.content) ? veri.content : []
    toplamSayfa.value = Number(veri.totalPages) || 0
  } catch (e) {
    listeHata.value = hataMetni(e, t('destek.listeHata'))
    talepler.value = []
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
      talepleriYukle()
    }, 350)
  }
)

/* ------------------------- Etiket / renk yardimcilari ------------------------- */
const durumEtiketi = (durum) =>
  ({
    YENI: t('destek.durumYENI'),
    ACIK: t('destek.durumACIK'),
    BEKLEMEDE: t('destek.durumBEKLEMEDE'),
    COZULDU: t('destek.durumCOZULDU'),
    KAPALI: t('destek.durumKAPALI')
  })[durum] || durum || '-'

const durumSeverity = (durum) =>
  ({
    YENI: 'info',
    ACIK: 'warn',
    BEKLEMEDE: 'secondary',
    COZULDU: 'success',
    KAPALI: 'contrast'
  })[durum] || 'secondary'

const oncelikEtiketi = (oncelik) =>
  ({
    DUSUK: t('destek.oncelikDUSUK'),
    NORMAL: t('destek.oncelikNORMAL'),
    YUKSEK: t('destek.oncelikYUKSEK'),
    ACIL: t('destek.oncelikACIL')
  })[oncelik] || oncelik || '-'

const oncelikSeverity = (oncelik) =>
  ({
    DUSUK: 'secondary',
    NORMAL: 'info',
    YUKSEK: 'warn',
    ACIL: 'danger'
  })[oncelik] || 'secondary'

const oncelikSecenekleri = computed(() =>
  ONCELIKLER.map((o) => ({ value: o, label: oncelikEtiketi(o) }))
)

const kanalEtiketi = (kanal) =>
  ({
    WEB: t('destek.kanalWEB'),
    EPOSTA: t('destek.kanalEPOSTA'),
    TELEFON: t('destek.kanalTELEFON'),
    CANLI_DESTEK: t('destek.kanalCANLI_DESTEK'),
    SAHA: t('destek.kanalSAHA'),
    DIGER: t('destek.kanalDIGER')
  })[kanal] || kanal || '-'

const kanalSecenekleri = computed(() =>
  KANALLAR.map((k) => ({ value: k, label: kanalEtiketi(k) }))
)

const yonEtiketi = (yon) =>
  ({
    MUSTERI: t('destek.yonMusteri'),
    AJAN: t('destek.yonAjan'),
    IC_NOT: t('destek.yonIcNot'),
    SISTEM: t('destek.yonSistem')
  })[yon] || yon || '-'

const mesajSinifi = (yon) =>
  ({ MUSTERI: 'musteri', AJAN: 'ajan', IC_NOT: 'icnot', SISTEM: 'sistem' })[yon] || 'sistem'

/* ------------------------- Talep detay ------------------------- */
const detayGorunur = ref(false)
const detayYukleniyor = ref(false)
const detayHata = ref('')
const detay = ref(null)
const seciliTalepId = ref(null)
const detayGuncelleniyor = ref(false)
const durumGuncelleniyor = ref(false)
const yanitMetni = ref('')
const yanitHata = ref('')
const yanitGonderiliyor = ref(false)
const seciliHazirYanit = ref(null)
const hazirYanitlar = ref([])
const detayForm = reactive({ atananKullaniciId: null, kategori: '', etiketler: '' })

const detayBasligi = computed(() =>
  detay.value?.talep?.talepNo
    ? `${t('destek.detayBaslik')} · ${detay.value.talep.talepNo}`
    : t('destek.detayBaslik')
)

const detayEtiketleri = computed(() => etiketListesi(detay.value?.talep?.etiketler))

const detayFormDoldur = (talep) => {
  detayForm.atananKullaniciId = talep?.atananKullaniciId ?? null
  detayForm.kategori = talep?.kategori || ''
  detayForm.etiketler = etiketMetni(talep?.etiketler)
}

const detayUygula = (veri) => {
  if (!veri) return
  const talep = veri.talep || veri
  const mesajlar = Array.isArray(veri.mesajlar) ? veri.mesajlar : (detay.value?.mesajlar || [])
  detay.value = { talep, mesajlar }
  seciliTalepId.value = talep.id ?? seciliTalepId.value
  detayFormDoldur(talep)
}

const talepAc = async (id) => {
  seciliTalepId.value = id
  detayGorunur.value = true
  detayYukleniyor.value = true
  detayHata.value = ''
  detay.value = null
  yanitMetni.value = ''
  yanitHata.value = ''
  seciliHazirYanit.value = null
  try {
    const res = await destekAPI.talep(id)
    detayUygula(res?.data)
  } catch (e) {
    detayHata.value = hataMetni(e, t('destek.detayHata'))
  } finally {
    detayYukleniyor.value = false
  }
}

const seciliTalepYenile = () => {
  if (seciliTalepId.value != null) talepAc(seciliTalepId.value)
}

const listeleriTazele = async () => {
  await Promise.allSettled([talepleriYukle(), ozetYukle()])
}

const talepGuncelle = async (veri, basariMesaji) => {
  if (!seciliTalepId.value) return
  const res = await destekAPI.talepGuncelle(seciliTalepId.value, veri)
  detayUygula(res?.data)
  if (basariMesaji) toastBildirim.basarili(basariMesaji)
  listeleriTazele()
}

const durumDegistir = async (durum) => {
  durumGuncelleniyor.value = true
  try {
    await talepGuncelle({ durum }, t('destek.talepGuncellendi'))
  } catch (e) {
    toastBildirim.hata(hataMetni(e, t('destek.islemHatasi')))
  } finally {
    durumGuncelleniyor.value = false
  }
}

const detayBilgiGuncelle = async () => {
  detayGuncelleniyor.value = true
  try {
    await talepGuncelle(
      {
        atananKullaniciId: detayForm.atananKullaniciId ?? null,
        kategori: detayForm.kategori?.trim() || null,
        etiketler: etiketListesi(detayForm.etiketler)
      },
      t('destek.talepGuncellendi')
    )
  } catch (e) {
    toastBildirim.hata(hataMetni(e, t('destek.islemHatasi')))
  } finally {
    detayGuncelleniyor.value = false
  }
}

const yanitGonder = async (yon) => {
  const icerik = yanitMetni.value.trim()
  if (!icerik) {
    yanitHata.value = t('destek.yanitBos')
    return
  }
  if (!seciliTalepId.value) return
  yanitHata.value = ''
  yanitGonderiliyor.value = true
  try {
    const res = await destekAPI.mesajGonder(seciliTalepId.value, { icerik, yon })
    detayUygula(res?.data)
    yanitMetni.value = ''
    seciliHazirYanit.value = null
    toastBildirim.basarili(t('destek.mesajGonderildi'))
    listeleriTazele()
  } catch (e) {
    yanitHata.value = hataMetni(e, t('destek.islemHatasi'))
  } finally {
    yanitGonderiliyor.value = false
  }
}

const hazirYanitUygula = () => {
  const secili = hazirYanitlar.value.find((y) => y.id === seciliHazirYanit.value)
  if (!secili) return
  const mevcut = yanitMetni.value.trim()
  yanitMetni.value = mevcut ? `${mevcut}\n${secili.icerik}` : secili.icerik
}

const kopyala = async (metin, mesaj) => {
  const basarili = await panoyaKopyala(metin)
  if (basarili) toastBildirim.basarili(mesaj)
  else toastBildirim.hata(t('destek.kopyalanamadi'))
}

const portalLinkiKopyala = () => {
  const token = detay.value?.talep?.portalToken
  if (!token) {
    toastBildirim.uyari(t('destek.portalLinkiYok'))
    return
  }
  const url = tamUrlYap(`/destek/talep/${encodeURIComponent(token)}`)
  kopyala(url, t('destek.portalLinkiKopyalandi'))
}

/* ------------------------- Hazir yanitlar ------------------------- */
const hazirYukleniyor = ref(false)
const hazirYuklu = ref(false)

const hazirYanitlariYukle = async (sessiz = false) => {
  if (!sessiz) hazirYukleniyor.value = true
  try {
    const res = await destekAPI.hazirYanitlar()
    hazirYanitlar.value = Array.isArray(res?.data) ? res.data : []
    hazirYuklu.value = true
  } catch (e) {
    if (!sessiz) toastBildirim.hata(hataMetni(e, t('destek.hazirYuklenemedi')))
  } finally {
    hazirYukleniyor.value = false
  }
}

/* ------------------------- Yeni talep ------------------------- */
const yeniGorunur = ref(false)
const yeniGonderiliyor = ref(false)
const yeniGenelHata = ref('')
const yeniHata = reactive({ konu: '', aciklama: '' })
const yeniForm = reactive({
  konu: '',
  aciklama: '',
  oncelik: 'NORMAL',
  kanal: 'WEB',
  kategori: '',
  kisiAd: '',
  kisiEposta: '',
  kisiTelefon: '',
  atananKullaniciId: null,
  ekip: '',
  etiketler: ''
})

const yeniTalepAc = () => {
  Object.assign(yeniForm, {
    konu: '',
    aciklama: '',
    oncelik: 'NORMAL',
    kanal: 'WEB',
    kategori: '',
    kisiAd: '',
    kisiEposta: '',
    kisiTelefon: '',
    atananKullaniciId: null,
    ekip: '',
    etiketler: ''
  })
  yeniHata.konu = ''
  yeniHata.aciklama = ''
  yeniGenelHata.value = ''
  yeniGorunur.value = true
}

const talepOlustur = async () => {
  if (yeniGonderiliyor.value) return
  yeniHata.konu = yeniForm.konu.trim() ? '' : t('destek.konuZorunlu')
  yeniHata.aciklama = yeniForm.aciklama.trim() ? '' : t('destek.aciklamaZorunlu')
  yeniGenelHata.value = ''
  if (yeniHata.konu || yeniHata.aciklama) return

  const govde = {
    konu: yeniForm.konu.trim(),
    aciklama: yeniForm.aciklama.trim(),
    oncelik: yeniForm.oncelik || 'NORMAL',
    kanal: yeniForm.kanal || 'WEB',
    kategori: yeniForm.kategori.trim() || null,
    kisiAd: yeniForm.kisiAd.trim() || null,
    kisiEposta: yeniForm.kisiEposta.trim() || null,
    kisiTelefon: yeniForm.kisiTelefon.trim() || null,
    atananKullaniciId: yeniForm.atananKullaniciId ?? null,
    ekip: yeniForm.ekip.trim() || null,
    etiketler: etiketListesi(yeniForm.etiketler),
    cariId: null
  }

  yeniGonderiliyor.value = true
  try {
    const res = await destekAPI.talepOlustur(govde)
    const veri = res?.data || {}
    yeniGorunur.value = false
    toastBildirim.basarili(t('destek.talepOlusturuldu'))
    if (veri.talep) {
      detay.value = { talep: veri.talep, mesajlar: Array.isArray(veri.mesajlar) ? veri.mesajlar : [] }
      seciliTalepId.value = veri.talep.id ?? null
      detayFormDoldur(veri.talep)
      detayGorunur.value = true
      detayYukleniyor.value = false
      detayHata.value = ''
    }
    listeleriTazele()
  } catch (e) {
    yeniGenelHata.value = hataMetni(e, t('destek.islemHatasi'))
  } finally {
    yeniGonderiliyor.value = false
  }
}

/* ------------------------- SLA ------------------------- */
const slaGorunur = ref(false)
const slaYukleniyor = ref(false)
const slaKaydediliyor = ref(false)
const slaHata = ref('')
const slaListe = ref([])

const slaListesiOlustur = (gelen) => {
  const dizi = Array.isArray(gelen) ? gelen : []
  return ONCELIKLER.map((oncelik) => {
    const kayit = dizi.find((s) => s.oncelik === oncelik)
    const varsayilan = SLA_VARSAYILAN[oncelik]
    return {
      oncelik,
      ilkYanitDakika: Number(kayit?.ilkYanitDakika ?? varsayilan.ilkYanitDakika),
      cozumDakika: Number(kayit?.cozumDakika ?? varsayilan.cozumDakika)
    }
  })
}

const slaYukle = async () => {
  slaYukleniyor.value = true
  slaHata.value = ''
  try {
    const res = await destekAPI.slaAyarlari()
    slaListe.value = slaListesiOlustur(res?.data)
  } catch (e) {
    slaHata.value = hataMetni(e, t('destek.slaYuklenemedi'))
  } finally {
    slaYukleniyor.value = false
  }
}

const slaAc = () => {
  slaGorunur.value = true
  slaListe.value = slaListesiOlustur([])
  slaYukle()
}

const slaKaydet = async () => {
  const govde = slaListe.value.map((s) => ({
    oncelik: s.oncelik,
    ilkYanitDakika: Math.max(0, Number(s.ilkYanitDakika) || 0),
    cozumDakika: Math.max(0, Number(s.cozumDakika) || 0)
  }))
  slaKaydediliyor.value = true
  slaHata.value = ''
  try {
    const res = await destekAPI.slaGuncelle(govde)
    slaListe.value = slaListesiOlustur(res?.data || govde)
    toastBildirim.basarili(t('destek.slaKaydedildi'))
    slaGorunur.value = false
  } catch (e) {
    slaHata.value = hataMetni(e, t('destek.islemHatasi'))
  } finally {
    slaKaydediliyor.value = false
  }
}

/* ------------------------- Hazir yanit yonetimi ------------------------- */
const hazirGorunur = ref(false)
const hazirEkleniyor = ref(false)
const hazirHata = ref('')
const hazirSilinenId = ref(null)
const hazirForm = reactive({ baslik: '', icerik: '', kategori: '' })

const hazirAc = () => {
  hazirGorunur.value = true
  hazirHata.value = ''
  hazirForm.baslik = ''
  hazirForm.icerik = ''
  hazirForm.kategori = ''
  hazirYanitlariYukle()
}

const hazirEkle = async () => {
  if (!hazirForm.baslik.trim() || !hazirForm.icerik.trim()) {
    hazirHata.value = t('destek.hzZorunlu')
    return
  }
  hazirHata.value = ''
  hazirEkleniyor.value = true
  try {
    await destekAPI.hazirYanitOlustur({
      baslik: hazirForm.baslik.trim(),
      icerik: hazirForm.icerik.trim(),
      kategori: hazirForm.kategori.trim() || null
    })
    hazirForm.baslik = ''
    hazirForm.icerik = ''
    hazirForm.kategori = ''
    toastBildirim.basarili(t('destek.hzEklendi'))
    await hazirYanitlariYukle(true)
  } catch (e) {
    hazirHata.value = hataMetni(e, t('destek.islemHatasi'))
  } finally {
    hazirEkleniyor.value = false
  }
}

const hazirSil = async (id) => {
  hazirSilinenId.value = id
  try {
    await destekAPI.hazirYanitSil(id)
    toastBildirim.basarili(t('destek.hzSilindi'))
    await hazirYanitlariYukle(true)
  } catch (e) {
    toastBildirim.hata(hataMetni(e, t('destek.islemHatasi')))
  } finally {
    hazirSilinenId.value = null
  }
}

/* ------------------------- Canli destek (ajan) ------------------------- */
const CANLI_POLL_MS = 4500
const canliFiltre = ref('')
const canliOturumlar = ref([])
const canliListeYukleniyor = ref(false)
const canliListeHata = ref('')
const canliListeYuklu = ref(false)
const seciliOturumId = ref(null)
const seciliOturum = ref(null)
const seciliYukleniyor = ref(false)
const sohbetHata = ref('')
const canliYanit = ref('')
const canliGonderiliyor = ref(false)
const canliKapatiliyor = ref(false)
let canliZamanlayici = null

const canliFiltreSecenekleri = computed(() => [
  { value: '', label: t('destek.canli.filtreTumu') },
  { value: 'BEKLIYOR', label: t('destek.canli.oturumBEKLIYOR') },
  { value: 'AKTIF', label: t('destek.canli.oturumAKTIF') },
  { value: 'KAPALI', label: t('destek.canli.oturumKAPALI') }
])

const canliDurumEtiketi = (durum) =>
  ({
    BEKLIYOR: t('destek.canli.oturumBEKLIYOR'),
    AKTIF: t('destek.canli.oturumAKTIF'),
    KAPALI: t('destek.canli.oturumKAPALI')
  })[durum] || durum || '-'

const canliDurumSeverity = (durum) =>
  ({ BEKLIYOR: 'warn', AKTIF: 'success', KAPALI: 'secondary' })[durum] || 'secondary'

const canliGonderenEtiketi = (gonderen) =>
  ({
    ZIYARETCI: t('destek.canli.gonderenZIYARETCI'),
    AJAN: t('destek.canli.gonderenAJAN'),
    SISTEM: t('destek.canli.gonderenSISTEM')
  })[gonderen] || gonderen || '-'

const seciliMesajlar = computed(() =>
  Array.isArray(seciliOturum.value?.mesajlar) ? seciliOturum.value.mesajlar : []
)

const canliOturumlariYukle = async (sessiz = false) => {
  if (!sessiz) canliListeYukleniyor.value = true
  if (!sessiz) canliListeHata.value = ''
  try {
    const params = { sayfa: 0, boyut: 20 }
    if (canliFiltre.value) params.durum = canliFiltre.value
    const res = await canliDestekAPI.oturumlar(params)
    const veri = res?.data || {}
    canliOturumlar.value = Array.isArray(veri.content) ? veri.content : []
    canliListeYuklu.value = true
  } catch (e) {
    if (!sessiz) canliListeHata.value = hataMetni(e, t('destek.canli.oturumListeHata'))
  } finally {
    if (!sessiz) canliListeYukleniyor.value = false
  }
}

const canliYenile = () => {
  canliOturumlariYukle()
  if (seciliOturumId.value != null) seciliOturumYukle(true)
}

const seciliOturumYukle = async (sessiz = false) => {
  if (seciliOturumId.value == null) return
  if (!sessiz) {
    seciliYukleniyor.value = true
    sohbetHata.value = ''
  }
  try {
    const res = await canliDestekAPI.oturum(seciliOturumId.value)
    const veri = res?.data || {}
    seciliOturum.value = {
      oturum: veri.oturum || seciliOturum.value?.oturum || null,
      mesajlar: Array.isArray(veri.mesajlar) ? veri.mesajlar : []
    }
  } catch (e) {
    if (!sessiz) sohbetHata.value = hataMetni(e, t('destek.canli.sohbetHata'))
  } finally {
    if (!sessiz) seciliYukleniyor.value = false
  }
}

const oturumSec = (id) => {
  seciliOturumId.value = id
  seciliOturum.value = null
  canliYanit.value = ''
  seciliOturumYukle()
}

const canliMesajGonder = async () => {
  const icerik = canliYanit.value.trim()
  if (!icerik || seciliOturumId.value == null) return
  canliGonderiliyor.value = true
  sohbetHata.value = ''
  try {
    const res = await canliDestekAPI.mesajGonder(seciliOturumId.value, icerik)
    const veri = res?.data || {}
    seciliOturum.value = {
      oturum: veri.oturum || seciliOturum.value?.oturum || null,
      mesajlar: Array.isArray(veri.mesajlar) ? veri.mesajlar : seciliMesajlar.value
    }
    canliYanit.value = ''
    canliOturumlariYukle(true)
  } catch (e) {
    sohbetHata.value = hataMetni(e, t('destek.canli.gonderilemedi'))
  } finally {
    canliGonderiliyor.value = false
  }
}

const sohbetiKapat = async () => {
  if (seciliOturumId.value == null) return
  canliKapatiliyor.value = true
  sohbetHata.value = ''
  try {
    const res = await canliDestekAPI.kapat(seciliOturumId.value)
    const veri = res?.data || {}
    seciliOturum.value = {
      oturum: veri.oturum || { ...(seciliOturum.value?.oturum || {}), durum: 'KAPALI' },
      mesajlar: Array.isArray(veri.mesajlar) ? veri.mesajlar : seciliMesajlar.value
    }
    toastBildirim.basarili(t('destek.canli.sohbetKapatildiBilgi'))
    canliOturumlariYukle(true)
  } catch (e) {
    sohbetHata.value = hataMetni(e, t('destek.canli.kapatilamadi'))
  } finally {
    canliKapatiliyor.value = false
  }
}

/* ------------------------- Widget ayari ------------------------- */
const ayar = ref(null)
const ayarYukleniyor = ref(false)
const ayarHata = ref('')
const ayarKaydediliyor = ref(false)
const anahtarYenileniyor = ref(false)
const ayarForm = reactive({ aktif: false, karsilamaMesaji: '' })

const ayarUygula = (veri) => {
  if (!veri) return
  ayar.value = veri
  ayarForm.aktif = veri.aktif === true
  ayarForm.karsilamaMesaji = veri.karsilamaMesaji || ''
}

const widgetYukle = async () => {
  ayarYukleniyor.value = true
  ayarHata.value = ''
  try {
    const res = await canliDestekAPI.ayar()
    ayarUygula(res?.data)
  } catch (e) {
    ayarHata.value = hataMetni(e, t('destek.canli.widgetHata'))
  } finally {
    ayarYukleniyor.value = false
  }
}

const widgetKaydet = async () => {
  ayarKaydediliyor.value = true
  ayarHata.value = ''
  try {
    const res = await canliDestekAPI.ayarGuncelle({
      aktif: ayarForm.aktif === true,
      karsilamaMesaji: ayarForm.karsilamaMesaji
    })
    ayarUygula(res?.data || { ...(ayar.value || {}), ...ayarForm })
    toastBildirim.basarili(t('destek.canli.widgetKaydedildi'))
  } catch (e) {
    ayarHata.value = hataMetni(e, t('destek.islemHatasi'))
  } finally {
    ayarKaydediliyor.value = false
  }
}

const widgetAnahtarYenile = async () => {
  anahtarYenileniyor.value = true
  ayarHata.value = ''
  try {
    const res = await canliDestekAPI.anahtarYenile()
    ayarUygula(res?.data)
    toastBildirim.basarili(t('destek.canli.widgetYenilendi'))
  } catch (e) {
    ayarHata.value = hataMetni(e, t('destek.islemHatasi'))
  } finally {
    anahtarYenileniyor.value = false
  }
}

const origin = computed(() =>
  typeof window !== 'undefined' && window.location ? window.location.origin : ''
)

// Etiket adlari SFC ayristiricisiyla cakismasin diye parcali birlestirilir.
const SCRIPT_ACILIS = '<' + 'script'
const SCRIPT_KAPANIS = '</' + 'script>'
const embedKodu = computed(() => {
  const anahtar = ayar.value?.widgetAnahtari || ''
  return `${SCRIPT_ACILIS} src="${origin.value}/canli-destek-widget.js" data-key="${anahtar}">${SCRIPT_KAPANIS}`
})

/* ------------------------- Canli destek yasam dongusu ------------------------- */
const canliPollingBaslat = () => {
  if (canliZamanlayici) clearInterval(canliZamanlayici)
  canliZamanlayici = setInterval(() => {
    if (aktifSekme.value !== 'canli') return
    if (typeof document !== 'undefined' && document.visibilityState === 'hidden') return
    canliOturumlariYukle(true)
    if (seciliOturumId.value != null) seciliOturumYukle(true)
  }, CANLI_POLL_MS)
}

const canliPollingDurdur = () => {
  if (canliZamanlayici) {
    clearInterval(canliZamanlayici)
    canliZamanlayici = null
  }
}

const canliSekmeAc = () => {
  if (!canliListeYuklu.value) canliOturumlariYukle()
  if (!ayar.value && !ayarYukleniyor.value) widgetYukle()
  canliPollingBaslat()
}

onMounted(() => {
  ozetYukle()
  kullanicilariYukle()
  talepleriYukle()
  hazirYanitlariYukle(true)
})

onUnmounted(() => {
  if (aramaZamanlayici) clearTimeout(aramaZamanlayici)
  canliPollingDurdur()
})
</script>

<style scoped>
.destek-sayfa {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
  min-width: 0;
}
.destek-kpi-grid {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: var(--space-3);
}
.destek-hata {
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
.destek-hata span {
  flex: 1 1 200px;
  min-width: 0;
  overflow-wrap: anywhere;
}
.destek-sekmeler {
  display: flex;
  gap: var(--space-1);
  border-bottom: 1px solid var(--border);
  overflow-x: auto;
}
.destek-sekme {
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
.destek-sekme:hover {
  color: var(--text-primary);
}
.destek-sekme--aktif {
  color: var(--accent-text);
  border-bottom-color: var(--accent);
  font-weight: var(--weight-semibold);
}
.destek-sekme:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.destek-panel {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  min-width: 0;
}
.destek-iskelet {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.talep-filtreler {
  display: grid;
  grid-template-columns: minmax(220px, 2fr) repeat(3, minmax(140px, 1fr)) auto;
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
.talep-listesi,
.canli-oturumlar,
.hazir-liste {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.talep-satir {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  width: 100%;
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
  color: var(--text-primary);
  text-align: left;
  cursor: pointer;
  transition:
    border-color var(--dur-fast) ease,
    background-color var(--dur-fast) ease;
}
.talep-satir:hover {
  border-color: var(--accent-border);
  background: var(--bg-secondary);
}
.talep-satir:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.talep-satir-ust {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
  min-width: 0;
}
.talep-no {
  font-size: var(--font-xs);
  font-weight: var(--weight-bold);
  color: var(--accent-text);
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}
.talep-konu {
  flex: 1 1 220px;
  min-width: 0;
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.talep-etiket-grup {
  display: inline-flex;
  gap: var(--space-1);
  flex-wrap: wrap;
}
.talep-satir-alt {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-wrap: wrap;
  font-size: var(--font-xs);
  color: var(--text-secondary);
}
.talep-meta {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  min-width: 0;
}
.talep-meta i {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.talep-meta--tarih {
  margin-left: auto;
}
.destek-sayfalama {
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
.detay-durum {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: var(--space-2);
  padding: var(--space-6);
  color: var(--text-secondary);
  font-size: var(--font-md);
}
.detay-ust {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-4);
  flex-wrap: wrap;
  margin-bottom: var(--space-4);
}
.detay-ust-bilgi {
  flex: 1 1 260px;
  min-width: 0;
}
.detay-no {
  margin: 0;
  font-size: var(--font-xs);
  font-weight: var(--weight-bold);
  color: var(--accent-text);
  font-variant-numeric: tabular-nums;
}
.detay-konu {
  margin: var(--space-1) 0 var(--space-2);
  font-size: var(--font-xl);
  font-weight: var(--weight-semibold);
  letter-spacing: -0.01em;
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.detay-etiketler {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
}
.detay-aksiyonlar {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
  align-items: center;
}
.detay-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: var(--space-3);
  margin: 0 0 var(--space-4);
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
  font-weight: var(--weight-semibold);
  color: var(--text-muted);
  margin-bottom: 2px;
}
.detay-alan dd {
  margin: 0;
  font-size: var(--font-sm);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.detay-etiket {
  display: inline-flex;
  align-items: center;
  margin: 0 var(--space-1) var(--space-1) 0;
  padding: 1px var(--space-2);
  border-radius: var(--radius-pill);
  background: var(--bg-muted);
  color: var(--text-secondary);
  font-size: var(--font-2xs);
  font-weight: var(--weight-medium);
}
.detay-aciklama {
  margin: 0 0 var(--space-4);
  padding: var(--space-3) var(--space-4);
  border-left: 3px solid var(--accent-border);
  border-radius: var(--radius-sm);
  background: var(--bg-secondary);
  color: var(--text-primary);
  font-size: var(--font-md);
  line-height: 1.6;
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}
.detay-guncelle {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr)) auto;
  gap: var(--space-3);
  align-items: end;
  margin-bottom: var(--space-4);
}
.guncelle-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
}
.detay-bolum-baslik {
  margin: var(--space-4) 0 var(--space-2);
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
}
.mesaj-listesi {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  max-height: 320px;
  overflow-y: auto;
  padding: var(--space-1);
  margin-bottom: var(--space-4);
}
.mesaj-bos {
  margin: 0;
  padding: var(--space-4);
  text-align: center;
  font-size: var(--font-sm);
  color: var(--text-muted);
}
.mesaj {
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
  min-width: 0;
}
.mesaj--musteri {
  border-left: 3px solid var(--info-border);
  background: var(--bg-secondary);
}
.mesaj--ajan {
  border-left: 3px solid var(--accent-border);
}
.mesaj--icnot {
  border: 1px dashed var(--warning-border);
  background: var(--warning-soft);
}
.mesaj--sistem {
  border-style: dashed;
  background: var(--bg-muted);
}
.mesaj-ust {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
  margin-bottom: var(--space-1);
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.mesaj-yon {
  font-weight: var(--weight-bold);
  color: var(--text-secondary);
}
.mesaj-tarih {
  margin-left: auto;
  font-variant-numeric: tabular-nums;
}
.mesaj-icerik {
  margin: 0;
  font-size: var(--font-md);
  line-height: 1.55;
  color: var(--text-primary);
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}
.mesaj--icnot .mesaj-yon,
.mesaj--icnot .mesaj-icerik {
  color: var(--warning-on-soft);
}
.yanit-alani {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
}
.yanit-ust {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-wrap: wrap;
  justify-content: space-between;
}
.hazir-sec {
  max-width: 260px;
  width: 100%;
}
.yanit-butonlar {
  display: flex;
  gap: var(--space-2);
  flex-wrap: wrap;
  justify-content: flex-end;
}
.yanit-okunur {
  margin: 0;
  font-size: var(--font-sm);
  color: var(--text-muted);
}
.alan-hata {
  margin: 0;
  font-size: var(--font-xs);
  color: var(--danger-text);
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
.dialog-aciklama {
  margin: 0 0 var(--space-4);
  font-size: var(--font-sm);
  color: var(--text-secondary);
  line-height: 1.5;
}
.sla-tablo-alan {
  overflow-x: auto;
}
.sla-tablo {
  width: 100%;
  border-collapse: collapse;
  font-size: var(--font-sm);
}
.sla-tablo th,
.sla-tablo td {
  padding: var(--space-2);
  border-bottom: 1px solid var(--border);
  text-align: left;
  vertical-align: middle;
}
.sla-tablo thead th {
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  color: var(--text-muted);
}
.sla-birim {
  margin: var(--space-2) 0 0;
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.hazir-form {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  margin-bottom: var(--space-2);
}
.hazir-satir {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-3);
  padding: var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
}
.hazir-satir-bilgi {
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  font-size: var(--font-sm);
}
.hazir-satir-icerik {
  margin: 0;
  font-size: var(--font-sm);
  color: var(--text-secondary);
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}
/* Canli destek */
.canli-yerlesim {
  display: grid;
  grid-template-columns: minmax(240px, 320px) minmax(0, 1fr);
  gap: var(--space-4);
  min-width: 0;
}
.canli-liste-alani {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  padding: var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
  min-width: 0;
}
.canli-liste-ust {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.canli-liste-arac {
  display: flex;
  gap: var(--space-2);
  align-items: center;
}
.canli-filtre-sec {
  flex: 1;
  min-width: 0;
}
.canli-oturumlar {
  max-height: 420px;
  overflow-y: auto;
}
.canli-oturum {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  width: 100%;
  padding: var(--space-2) var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
  color: var(--text-primary);
  text-align: left;
  cursor: pointer;
  min-width: 0;
}
.canli-oturum:hover {
  border-color: var(--accent-border);
}
.canli-oturum--secili {
  border-color: var(--accent);
  background: var(--accent-soft);
}
.canli-oturum:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.canli-oturum-ust {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-2);
}
.canli-oturum-ad {
  font-size: var(--font-sm);
  font-weight: var(--weight-semibold);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.canli-oturum-son {
  font-size: var(--font-xs);
  color: var(--text-secondary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.canli-oturum-tarih {
  font-size: var(--font-2xs);
  color: var(--text-muted);
  font-variant-numeric: tabular-nums;
}
.canli-bos {
  margin: 0;
  padding: var(--space-4);
  text-align: center;
  font-size: var(--font-sm);
  color: var(--text-muted);
}
.canli-sohbet {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  min-height: 420px;
  padding: var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
  min-width: 0;
}
.canli-sohbet-ust {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.canli-sohbet-bilgi {
  min-width: 0;
}
.canli-sohbet-baslik {
  margin: 0;
  font-size: var(--font-lg);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.canli-sohbet-alt {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
  margin: var(--space-1) 0 0;
  font-size: var(--font-xs);
  color: var(--text-secondary);
}
.canli-mesajlar {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  min-height: 220px;
  max-height: 360px;
  overflow-y: auto;
  padding: var(--space-1);
}
.sohbet-mesaj {
  max-width: 85%;
  padding: var(--space-2) var(--space-3);
  border-radius: var(--radius-md);
  border: 1px solid var(--border);
  background: var(--bg-secondary);
  min-width: 0;
}
.sohbet-mesaj--ajan {
  align-self: flex-end;
  background: var(--accent-soft);
  border-color: var(--accent-border);
}
.sohbet-mesaj--ziyaretci {
  align-self: flex-start;
}
.sohbet-mesaj--sistem {
  align-self: center;
  max-width: 100%;
  background: var(--bg-muted);
  font-size: var(--font-xs);
}
.sohbet-mesaj-ust {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  font-size: var(--font-2xs);
  color: var(--text-muted);
  margin-bottom: 2px;
}
.sohbet-mesaj-ad {
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
}
.sohbet-mesaj-saat {
  margin-left: auto;
  font-variant-numeric: tabular-nums;
}
.sohbet-mesaj-icerik {
  margin: 0;
  font-size: var(--font-sm);
  line-height: 1.5;
  color: var(--text-primary);
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}
.canli-gonder {
  display: flex;
  align-items: center;
  gap: var(--space-2);
}
.canli-kapali {
  margin: 0;
  padding: var(--space-3);
  border-radius: var(--radius-md);
  background: var(--bg-muted);
  color: var(--text-secondary);
  font-size: var(--font-sm);
  text-align: center;
}
.canli-sec-bos {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: var(--space-2);
  padding: var(--space-6);
  text-align: center;
  color: var(--text-muted);
}
.canli-sec-bos i {
  font-size: var(--font-30);
}
.canli-sec-bos p {
  margin: 0;
  font-size: var(--font-md);
  color: var(--text-secondary);
}
.canli-sec-alt {
  font-size: var(--font-xs) !important;
  color: var(--text-muted) !important;
}
/* Widget */
.widget-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  padding: var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
  min-width: 0;
}
.widget-baslik {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  margin: 0 0 var(--space-1);
  font-size: var(--font-lg);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
}
.widget-aciklama {
  margin: 0;
  font-size: var(--font-sm);
  color: var(--text-secondary);
}
.widget-satir {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.widget-satir--dikey {
  flex-direction: column;
  align-items: stretch;
  gap: var(--space-1);
}
.widget-etiket {
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
  min-width: 140px;
}
.widget-kopya {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex: 1;
  flex-wrap: wrap;
  min-width: 0;
}
.widget-kopya--kod {
  align-items: flex-start;
}
.widget-kod {
  padding: var(--space-1) var(--space-2);
  border-radius: var(--radius-sm);
  background: var(--bg-muted);
  color: var(--text-primary);
  font-size: var(--font-sm);
  overflow-wrap: anywhere;
}
.widget-embed {
  flex: 1;
  margin: 0;
  padding: var(--space-2) var(--space-3);
  border-radius: var(--radius-sm);
  background: var(--bg-muted);
  color: var(--text-primary);
  font-size: var(--font-xs);
  white-space: pre-wrap;
  overflow-wrap: anywhere;
  min-width: 0;
}
.widget-aksiyonlar {
  display: flex;
  gap: var(--space-2);
  flex-wrap: wrap;
}
@media (max-width: 1024px) {
  .destek-kpi-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
  .talep-filtreler {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .filtre-alan--ara {
    grid-column: 1 / -1;
  }
  .detay-guncelle {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .detay-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
@media (max-width: 760px) {
  .destek-kpi-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .canli-yerlesim {
    grid-template-columns: minmax(0, 1fr);
  }
  .canli-oturumlar {
    max-height: 220px;
  }
  .talep-filtreler {
    grid-template-columns: minmax(0, 1fr);
  }
  .form-iki-kolon {
    grid-template-columns: minmax(0, 1fr);
  }
  .detay-guncelle,
  .detay-grid {
    grid-template-columns: minmax(0, 1fr);
  }
  .talep-meta--tarih {
    margin-left: 0;
  }
  .canli-gonder {
    flex-direction: column;
    align-items: stretch;
  }
  .hazir-sec {
    max-width: none;
  }
}
@media (prefers-reduced-motion: reduce) {
  .destek-sekme,
  .talep-satir {
    transition: none;
  }
}
</style>
