<template>
  <div class="pz-sayfa">
    <PageHeader
      :title="t('pazarlama.title')"
      :description="t('pazarlama.subtitle')"
      icon="pi pi-megaphone"
    />

    <!-- Sekmeler -->
    <div
      class="pz-sekmeler"
      role="tablist"
      :aria-label="t('pazarlama.title')"
    >
      <button
        v-for="sekme in sekmeler"
        :id="`pazarlama-tab-${sekme.id}`"
        :key="sekme.id"
        type="button"
        role="tab"
        class="pz-sekme"
        :class="{ 'pz-sekme--aktif': aktifSekme === sekme.id }"
        :aria-selected="aktifSekme === sekme.id ? 'true' : 'false'"
        :aria-controls="`pazarlama-panel-${sekme.id}`"
        :tabindex="aktifSekme === sekme.id ? 0 : -1"
        :data-test="`pazarlama-tab-${sekme.id}`"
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

    <!-- ================= KAMPANYALAR ================= -->
    <section
      v-if="aktifSekme === 'kampanyalar'"
      id="pazarlama-panel-kampanyalar"
      class="pz-panel"
      role="tabpanel"
      aria-labelledby="pazarlama-tab-kampanyalar"
    >
      <div class="pz-arac-cubugu">
        <Button
          v-if="yazabilir"
          :label="t('pazarlama.kampanyaYeni')"
          icon="pi pi-plus"
          data-test="kampanya-yeni"
          @click="yeniKampanyaAc"
        />
      </div>

      <div
        v-if="gonderimHata"
        class="pz-hata-kutu"
        role="alert"
        data-test="kampanya-hata-kutu"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <div class="pz-hata-kutu-metin">
          <strong>{{ t('pazarlama.kampanyaHataKutuBaslik') }}</strong>
          <p>{{ gonderimHata }}</p>
        </div>
        <Button
          icon="pi pi-times"
          :aria-label="t('pazarlama.kampanyaHataKutuKapat')"
          text
          size="small"
          @click="gonderimHata = ''"
        />
      </div>

      <div class="pz-filtreler">
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="kampanya-filtre-durum"
          >{{ t('pazarlama.filtreDurum') }}</label>
          <Select
            v-model="kampanyaFiltre.durum"
            input-id="kampanya-filtre-durum"
            :aria-label="t('pazarlama.filtreDurum')"
            :options="kampanyaDurumFiltreSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            data-test="kampanya-filtre-durum"
            @change="kampanyaFiltreDegisti"
          />
        </div>
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="kampanya-filtre-tur"
          >{{ t('pazarlama.filtreTur') }}</label>
          <Select
            v-model="kampanyaFiltre.tur"
            input-id="kampanya-filtre-tur"
            :aria-label="t('pazarlama.filtreTur')"
            :options="turFiltreSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            data-test="kampanya-filtre-tur"
            @change="kampanyaFiltreDegisti"
          />
        </div>
        <div class="filtre-alan filtre-alan--temizle">
          <Button
            :label="t('pazarlama.filtreTemizle')"
            icon="pi pi-filter-slash"
            text
            size="small"
            data-test="kampanya-filtre-temizle"
            @click="kampanyaFiltreTemizle"
          />
        </div>
      </div>

      <div
        v-if="kampanyaHata"
        class="pz-hata"
        role="alert"
        data-test="kampanya-liste-hata"
      >
        <span>{{ kampanyaHata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="kampanyalariYukle"
        />
      </div>

      <div
        v-else-if="kampanyaYukleniyor && !kampanyalar.length"
        class="pz-iskelet"
        aria-hidden="true"
      >
        <SkeletonLoader
          v-for="i in 3"
          :key="i"
          :count="1"
          height="86px"
        />
      </div>

      <EmptyState
        v-else-if="!kampanyalar.length"
        yuzey
        icon="pi pi-send"
        :message="t('pazarlama.kampanyaListeBos')"
        :sub-message="t('pazarlama.kampanyaListeBosAlt')"
        data-test="kampanya-liste-bos"
      />

      <template v-else>
        <ul
          class="pz-liste"
          data-test="kampanya-listesi"
        >
          <li
            v-for="kampanya in kampanyalar"
            :key="kampanya.id"
            class="pz-kart"
            :data-test="`kampanya-kart-${kampanya.id}`"
          >
            <div class="pz-kart-ust">
              <div class="pz-kart-baslik">
                <strong class="pz-kart-ad">{{ kampanya.ad }}</strong>
                <div class="pz-etiketler">
                  <Tag
                    :value="turEtiketi(kampanya.tur)"
                    severity="info"
                  />
                  <Tag
                    :value="kampanyaDurumEtiketi(kampanya.durum)"
                    :severity="kampanyaDurumSeverity(kampanya.durum)"
                  />
                </div>
              </div>
              <div
                v-if="kampanya.planlananTarih"
                class="pz-planlanan"
              >
                <i
                  class="pi pi-calendar"
                  aria-hidden="true"
                />
                {{ t('pazarlama.kampanyaPlanlanan') }}: {{ formatTarihSaat(kampanya.planlananTarih) }}
              </div>
            </div>

            <div class="pz-kart-meta">
              <span class="pz-meta">
                <i
                  class="pi pi-filter"
                  aria-hidden="true"
                />
                {{ kampanya.segmentAd || '-' }}
              </span>
              <span class="pz-meta">
                <i
                  class="pi pi-send"
                  aria-hidden="true"
                />
                {{ t('pazarlama.kampanyaGonderilen') }}: {{ kampanya.gonderilen ?? 0 }} / {{ kampanya.toplamAlici ?? 0 }}
              </span>
              <span
                v-if="kampanya.hataSayisi"
                class="pz-meta pz-meta--hata"
              >
                <i
                  class="pi pi-exclamation-triangle"
                  aria-hidden="true"
                />
                {{ t('pazarlama.kampanyaHata') }}: {{ kampanya.hataSayisi }}
              </span>
            </div>

            <p
              v-if="kampanya.hataMesaji"
              class="pz-kart-hata"
            >
              {{ kampanya.hataMesaji }}
            </p>

            <div class="pz-kart-aksiyonlar">
              <Button
                :label="t('pazarlama.kampanyaAksiyonDetay')"
                icon="pi pi-eye"
                size="small"
                outlined
                :data-test="`kampanya-detay-${kampanya.id}`"
                @click="kampanyaDetayAc(kampanya.id)"
              />
              <Button
                v-if="yazabilir && duzenlenebilirKampanya(kampanya)"
                :label="t('pazarlama.kampanyaAksiyonDuzenle')"
                icon="pi pi-pencil"
                size="small"
                outlined
                :data-test="`kampanya-duzenle-${kampanya.id}`"
                @click="kampanyaDuzenleAc(kampanya)"
              />
              <Button
                v-if="yazabilir && gonderilebilirKampanya(kampanya)"
                :label="t('pazarlama.kampanyaAksiyonGonder')"
                icon="pi pi-send"
                size="small"
                :data-test="`kampanya-gonder-${kampanya.id}`"
                @click="kampanyaGonderOnayAc(kampanya)"
              />
              <Button
                v-if="yazabilir && gonderilebilirKampanya(kampanya)"
                :label="t('pazarlama.kampanyaAksiyonIptal')"
                icon="pi pi-ban"
                size="small"
                severity="warn"
                outlined
                :data-test="`kampanya-iptal-${kampanya.id}`"
                @click="kampanyaIptalOnayAc(kampanya)"
              />
              <Button
                v-if="yazabilir && silinebilirKampanya(kampanya)"
                :label="t('pazarlama.kampanyaAksiyonSil')"
                icon="pi pi-trash"
                size="small"
                severity="danger"
                outlined
                :data-test="`kampanya-sil-${kampanya.id}`"
                @click="kampanyaSilOnayAc(kampanya)"
              />
            </div>
          </li>
        </ul>

        <div
          v-if="kampanyaToplamSayfa > 1"
          class="pz-sayfalama"
          data-test="kampanya-sayfalama"
        >
          <Button
            icon="pi pi-chevron-left"
            :aria-label="t('pazarlama.sayfaOnceki')"
            outlined
            size="small"
            :disabled="kampanyaSayfa <= 0"
            data-test="kampanya-sayfa-onceki"
            @click="kampanyaSayfaDegistir(kampanyaSayfa - 1)"
          />
          <span class="sayfa-bilgi">
            {{ t('pazarlama.sayfaBilgi', { sayfa: kampanyaSayfa + 1, toplam: kampanyaToplamSayfa }) }}
          </span>
          <Button
            icon="pi pi-chevron-right"
            :aria-label="t('pazarlama.sayfaSonraki')"
            outlined
            size="small"
            :disabled="kampanyaSayfa + 1 >= kampanyaToplamSayfa"
            data-test="kampanya-sayfa-sonraki"
            @click="kampanyaSayfaDegistir(kampanyaSayfa + 1)"
          />
        </div>
      </template>
    </section>

    <!-- ================= SABLONLAR ================= -->
    <section
      v-else-if="aktifSekme === 'sablonlar'"
      id="pazarlama-panel-sablonlar"
      class="pz-panel"
      role="tabpanel"
      aria-labelledby="pazarlama-tab-sablonlar"
    >
      <div class="pz-arac-cubugu">
        <Button
          v-if="yazabilir"
          :label="t('pazarlama.sablonYeni')"
          icon="pi pi-plus"
          data-test="sablon-yeni"
          @click="yeniSablonAc"
        />
      </div>

      <div
        v-if="sablonHata"
        class="pz-hata"
        role="alert"
        data-test="sablon-liste-hata"
      >
        <span>{{ sablonHata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="sablonlariYukle"
        />
      </div>

      <div
        v-else-if="sablonYukleniyor && !sablonlar.length"
        class="pz-iskelet"
        aria-hidden="true"
      >
        <SkeletonLoader
          v-for="i in 3"
          :key="i"
          :count="1"
          height="76px"
        />
      </div>

      <EmptyState
        v-else-if="!sablonlar.length"
        yuzey
        icon="pi pi-file-edit"
        :message="t('pazarlama.sablonListeBos')"
        :sub-message="t('pazarlama.sablonListeBosAlt')"
        data-test="sablon-liste-bos"
      />

      <ul
        v-else
        class="pz-liste"
        data-test="sablon-listesi"
      >
        <li
          v-for="sablon in sablonlar"
          :key="sablon.id"
          class="pz-kart"
          :data-test="`sablon-kart-${sablon.id}`"
        >
          <div class="pz-kart-ust">
            <div class="pz-kart-baslik">
              <strong class="pz-kart-ad">{{ sablon.ad }}</strong>
              <div class="pz-etiketler">
                <Tag
                  :value="turEtiketi(sablon.tur)"
                  severity="info"
                />
                <Tag
                  :value="sablon.aktif ? t('pazarlama.aktif') : t('pazarlama.pasif')"
                  :severity="sablon.aktif ? 'success' : 'secondary'"
                />
              </div>
            </div>
            <span
              v-if="sablon.guncellemeTarihi"
              class="pz-tarih"
            >
              {{ t('pazarlama.sablonGuncellemeTarihi') }}: {{ formatTarihSaat(sablon.guncellemeTarihi) }}
            </span>
          </div>
          <p
            v-if="sablon.konu"
            class="pz-kart-satir"
          >
            <strong>{{ t('pazarlama.sablonKonu') }}:</strong> {{ sablon.konu }}
          </p>
          <p class="pz-kart-metin">
            {{ sablon.icerik }}
          </p>
          <div
            v-if="yazabilir"
            class="pz-kart-aksiyonlar"
          >
            <Button
              :label="t('pazarlama.kampanyaAksiyonDuzenle')"
              icon="pi pi-pencil"
              size="small"
              outlined
              :data-test="`sablon-duzenle-${sablon.id}`"
              @click="sablonDuzenleAc(sablon)"
            />
            <Button
              :label="t('pazarlama.kampanyaAksiyonSil')"
              icon="pi pi-trash"
              size="small"
              severity="danger"
              outlined
              :data-test="`sablon-sil-${sablon.id}`"
              @click="sablonSilOnayAc(sablon)"
            />
          </div>
        </li>
      </ul>
    </section>

    <!-- ================= SEGMENTLER ================= -->
    <section
      v-else-if="aktifSekme === 'segmentler'"
      id="pazarlama-panel-segmentler"
      class="pz-panel"
      role="tabpanel"
      aria-labelledby="pazarlama-tab-segmentler"
    >
      <div class="pz-arac-cubugu">
        <Button
          v-if="yazabilir"
          :label="t('pazarlama.segmentYeni')"
          icon="pi pi-plus"
          data-test="segment-yeni"
          @click="yeniSegmentAc"
        />
      </div>

      <div
        v-if="segmentHata"
        class="pz-hata"
        role="alert"
        data-test="segment-liste-hata"
      >
        <span>{{ segmentHata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="segmentleriYukle"
        />
      </div>

      <div
        v-else-if="segmentYukleniyor && !segmentler.length"
        class="pz-iskelet"
        aria-hidden="true"
      >
        <SkeletonLoader
          v-for="i in 3"
          :key="i"
          :count="1"
          height="76px"
        />
      </div>

      <EmptyState
        v-else-if="!segmentler.length"
        yuzey
        icon="pi pi-users"
        :message="t('pazarlama.segmentListeBos')"
        :sub-message="t('pazarlama.segmentListeBosAlt')"
        data-test="segment-liste-bos"
      />

      <ul
        v-else
        class="pz-liste"
        data-test="segment-listesi"
      >
        <li
          v-for="segment in segmentler"
          :key="segment.id"
          class="pz-kart"
          :data-test="`segment-kart-${segment.id}`"
        >
          <div class="pz-kart-ust">
            <div class="pz-kart-baslik">
              <strong class="pz-kart-ad">{{ segment.ad }}</strong>
              <p
                v-if="segment.aciklama"
                class="pz-kart-satir"
              >
                {{ segment.aciklama }}
              </p>
            </div>
          </div>
          <div class="pz-kart-meta">
            <span class="pz-meta">
              <i
                class="pi pi-filter"
                aria-hidden="true"
              />
              {{ segmentFiltreOzeti(segment) }}
            </span>
            <span class="pz-meta">
              <i
                class="pi pi-envelope"
                aria-hidden="true"
              />
              {{ t('pazarlama.segmentEpostaAlici') }}: {{ aliciDegeri(segment.epostaAlici) }}
            </span>
            <span class="pz-meta">
              <i
                class="pi pi-comment"
                aria-hidden="true"
              />
              {{ t('pazarlama.segmentSmsAlici') }}: {{ aliciDegeri(segment.smsAlici) }}
            </span>
          </div>
          <div class="pz-kart-aksiyonlar">
            <Button
              :label="t('pazarlama.segmentAlicilariGor')"
              icon="pi pi-users"
              size="small"
              outlined
              :data-test="`segment-alicilar-${segment.id}`"
              @click="alicilarDialogAc(segment)"
            />
            <template v-if="yazabilir">
              <Button
                :label="t('pazarlama.kampanyaAksiyonDuzenle')"
                icon="pi pi-pencil"
                size="small"
                outlined
                :data-test="`segment-duzenle-${segment.id}`"
                @click="segmentDuzenleAc(segment)"
              />
              <Button
                :label="t('pazarlama.kampanyaAksiyonSil')"
                icon="pi pi-trash"
                size="small"
                severity="danger"
                outlined
                :data-test="`segment-sil-${segment.id}`"
                @click="segmentSilOnayAc(segment)"
              />
            </template>
          </div>
        </li>
      </ul>
    </section>

    <!-- ================= OTOMASYONLAR ================= -->
    <section
      v-else-if="aktifSekme === 'otomasyonlar'"
      id="pazarlama-panel-otomasyonlar"
      class="pz-panel"
      role="tabpanel"
      aria-labelledby="pazarlama-tab-otomasyonlar"
    >
      <div class="pz-arac-cubugu">
        <Button
          v-if="yazabilir"
          :label="t('pazarlama.otomasyonYeni')"
          icon="pi pi-plus"
          data-test="otomasyon-yeni"
          @click="yeniOtomasyonAc"
        />
      </div>

      <div
        v-if="otomasyonHata"
        class="pz-hata"
        role="alert"
        data-test="otomasyon-liste-hata"
      >
        <span>{{ otomasyonHata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="otomasyonlariYukle"
        />
      </div>

      <div
        v-else-if="otomasyonYukleniyor && !otomasyonlar.length"
        class="pz-iskelet"
        aria-hidden="true"
      >
        <SkeletonLoader
          v-for="i in 3"
          :key="i"
          :count="1"
          height="86px"
        />
      </div>

      <EmptyState
        v-else-if="!otomasyonlar.length"
        yuzey
        icon="pi pi-sync"
        :message="t('pazarlama.otomasyonListeBos')"
        :sub-message="t('pazarlama.otomasyonListeBosAlt')"
        data-test="otomasyon-liste-bos"
      />

      <ul
        v-else
        class="pz-liste"
        data-test="otomasyon-listesi"
      >
        <li
          v-for="otomasyon in otomasyonlar"
          :key="otomasyon.id"
          class="pz-kart"
          :data-test="`otomasyon-kart-${otomasyon.id}`"
        >
          <div class="pz-kart-ust">
            <div class="pz-kart-baslik">
              <strong class="pz-kart-ad">{{ otomasyon.ad }}</strong>
              <div class="pz-etiketler">
                <Tag
                  :value="otomasyonTetikleyiciEtiketi(otomasyon.tetikleyici)"
                  severity="info"
                />
                <Tag
                  :value="kanalEtiketi(otomasyon.kanal)"
                  severity="secondary"
                />
                <Tag
                  :value="otomasyon.aktif ? t('pazarlama.aktif') : t('pazarlama.pasif')"
                  :severity="otomasyon.aktif ? 'success' : 'secondary'"
                />
              </div>
            </div>
          </div>
          <div class="pz-kart-meta">
            <span class="pz-meta">
              <i
                class="pi pi-file-edit"
                aria-hidden="true"
              />
              {{ otomasyon.sablonAd || '-' }}
            </span>
            <span class="pz-meta">
              <i
                class="pi pi-clock"
                aria-hidden="true"
              />
              {{ t('pazarlama.otomasyonGecikmeSaat') }}: {{ otomasyon.gecikmeSaat ?? 0 }} {{ t('pazarlama.otomasyonSaatBirim') }}
            </span>
            <span class="pz-meta">
              <i
                class="pi pi-replay"
                aria-hidden="true"
              />
              {{ t('pazarlama.otomasyonCalismaSayisi') }}: {{ otomasyon.calismaSayisi ?? 0 }}
            </span>
            <span class="pz-meta">
              <i
                class="pi pi-calendar"
                aria-hidden="true"
              />
              {{ t('pazarlama.otomasyonSonCalisma') }}: {{ formatTarihSaat(otomasyon.sonCalisma) }}
            </span>
          </div>
          <div class="pz-kart-aksiyonlar">
            <Button
              v-if="yazabilir"
              :label="t('pazarlama.otomasyonCalistir')"
              icon="pi pi-play"
              size="small"
              :loading="calistirilanId === otomasyon.id"
              :data-test="`otomasyon-calistir-${otomasyon.id}`"
              @click="otomasyonCalistir(otomasyon)"
            />
            <Button
              :label="t('pazarlama.otomasyonGecmis')"
              icon="pi pi-history"
              size="small"
              outlined
              :data-test="`otomasyon-gecmis-${otomasyon.id}`"
              @click="gecmisDialogAc(otomasyon)"
            />
            <template v-if="yazabilir">
              <Button
                :label="t('pazarlama.kampanyaAksiyonDuzenle')"
                icon="pi pi-pencil"
                size="small"
                outlined
                :data-test="`otomasyon-duzenle-${otomasyon.id}`"
                @click="otomasyonDuzenleAc(otomasyon)"
              />
              <Button
                :label="t('pazarlama.kampanyaAksiyonSil')"
                icon="pi pi-trash"
                size="small"
                severity="danger"
                outlined
                :data-test="`otomasyon-sil-${otomasyon.id}`"
                @click="otomasyonSilOnayAc(otomasyon)"
              />
            </template>
          </div>
        </li>
      </ul>
    </section>

    <!-- ================= IZINLER ================= -->
    <section
      v-else
      id="pazarlama-panel-izinler"
      class="pz-panel"
      role="tabpanel"
      aria-labelledby="pazarlama-tab-izinler"
    >
      <div
        class="pz-not"
        role="note"
        data-test="izin-aciklama"
      >
        <i
          class="pi pi-info-circle"
          aria-hidden="true"
        />
        <div>
          <p>{{ t('pazarlama.izinAciklama') }}</p>
          <p class="pz-not-alt">
            {{ t('pazarlama.izinAciklamaKvkk') }}
          </p>
        </div>
      </div>

      <div class="pz-filtreler pz-filtreler--tek">
        <div class="filtre-alan filtre-alan--ara">
          <label
            class="filtre-etiket"
            for="izin-arama"
          >{{ t('pazarlama.izinAra') }}</label>
          <span class="filtre-girdi">
            <i
              class="pi pi-search"
              aria-hidden="true"
            />
            <InputText
              id="izin-arama"
              v-model="izinFiltre.q"
              class="w-full"
              :placeholder="t('pazarlama.izinAraPlaceholder')"
              data-test="izin-arama"
            />
          </span>
        </div>
      </div>

      <div
        v-if="izinHata"
        class="pz-hata"
        role="alert"
        data-test="izin-liste-hata"
      >
        <span>{{ izinHata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="izinleriYukle"
        />
      </div>

      <div
        v-else-if="izinYukleniyor && !izinler.length"
        class="pz-iskelet"
        aria-hidden="true"
      >
        <SkeletonLoader
          v-for="i in 3"
          :key="i"
          :count="1"
          height="64px"
        />
      </div>

      <EmptyState
        v-else-if="!izinler.length"
        yuzey
        icon="pi pi-shield"
        :message="t('pazarlama.izinListeBos')"
        :sub-message="t('pazarlama.izinListeBosAlt')"
        data-test="izin-liste-bos"
      />

      <template v-else>
        <div class="pz-tablo-alan">
          <table
            class="pz-tablo"
            data-test="izin-liste"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('pazarlama.izinAd') }}
                </th>
                <th scope="col">
                  {{ t('pazarlama.izinEposta') }}
                </th>
                <th scope="col">
                  {{ t('pazarlama.izinTelefon') }}
                </th>
                <th scope="col">
                  {{ t('pazarlama.izinTicariOnay') }}
                </th>
                <th scope="col">
                  {{ t('pazarlama.izinIysOnayi') }}
                </th>
                <th scope="col">
                  {{ t('pazarlama.izinAboneliktenCikti') }}
                </th>
                <th scope="col">
                  {{ t('common.actions') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="satir in izinler"
                :key="satir.cariId"
                :data-test="`izin-satir-${satir.cariId}`"
              >
                <td>{{ satir.ad || '-' }}</td>
                <td>{{ satir.email || '-' }}</td>
                <td>{{ satir.telefon || '-' }}</td>
                <td>
                  <label
                    class="sr-only"
                    :for="`izin-onay-${satir.cariId}`"
                  >{{ t('pazarlama.izinTicariOnay') }} · {{ satir.ad || '' }}</label>
                  <Checkbox
                    :model-value="satir.taslakOnay"
                    binary
                    :input-id="`izin-onay-${satir.cariId}`"
                    :disabled="!yazabilir || satir.kaydediliyor"
                    :data-test="`izin-onay-${satir.cariId}`"
                    @update:model-value="(deger) => izinOnayDegisti(satir, deger)"
                  />
                </td>
                <td>
                  <label
                    class="sr-only"
                    :for="`izin-iys-${satir.cariId}`"
                  >{{ t('pazarlama.izinIysOnayi') }} · {{ satir.ad || '' }}</label>
                  <Checkbox
                    :model-value="satir.taslakIys"
                    binary
                    :input-id="`izin-iys-${satir.cariId}`"
                    :disabled="!yazabilir || satir.kaydediliyor"
                    :data-test="`izin-iys-${satir.cariId}`"
                    @update:model-value="(deger) => izinIysDegisti(satir, deger)"
                  />
                </td>
                <td>
                  <Tag
                    v-if="satir.aboneliktenCikti"
                    :value="t('pazarlama.izinAboneliktenCikti')"
                    severity="danger"
                  />
                  <span v-else>-</span>
                </td>
                <td>
                  <Button
                    v-if="yazabilir"
                    :label="t('pazarlama.izinKaydet')"
                    icon="pi pi-check"
                    size="small"
                    outlined
                    :disabled="!satir.kirli"
                    :loading="satir.kaydediliyor"
                    :data-test="`izin-kaydet-${satir.cariId}`"
                    @click="izinKaydet(satir)"
                  />
                </td>
              </tr>
            </tbody>
          </table>
        </div>

        <div
          v-if="izinToplamSayfa > 1"
          class="pz-sayfalama"
          data-test="izin-sayfalama"
        >
          <Button
            icon="pi pi-chevron-left"
            :aria-label="t('pazarlama.sayfaOnceki')"
            outlined
            size="small"
            :disabled="izinSayfa <= 0"
            data-test="izin-sayfa-onceki"
            @click="izinSayfaDegistir(izinSayfa - 1)"
          />
          <span class="sayfa-bilgi">
            {{ t('pazarlama.sayfaBilgi', { sayfa: izinSayfa + 1, toplam: izinToplamSayfa }) }}
          </span>
          <Button
            icon="pi pi-chevron-right"
            :aria-label="t('pazarlama.sayfaSonraki')"
            outlined
            size="small"
            :disabled="izinSayfa + 1 >= izinToplamSayfa"
            data-test="izin-sayfa-sonraki"
            @click="izinSayfaDegistir(izinSayfa + 1)"
          />
        </div>
      </template>
    </section>

    <!-- ================= KAMPANYA DIALOG ================= -->
    <AppDialog
      v-model:visible="kampanyaGorunur"
      :header="kampanyaForm.id ? t('pazarlama.kampanyaDuzenle') : t('pazarlama.kampanyaYeni')"
      size="lg"
      data-test="kampanya-dialog"
    >
      <form
        class="form-grid"
        novalidate
        data-test="kampanya-form"
        @submit.prevent="kampanyaKaydet"
      >
        <FormField
          :label="t('pazarlama.kampanyaAd')"
          :required="true"
          :error="kampanyaAlanHata.ad"
        >
          <template #default="{ id, hataId, hatali }">
            <InputText
              :id="id"
              v-model="kampanyaForm.ad"
              class="w-full"
              :invalid="hatali"
              :aria-describedby="hatali ? hataId : undefined"
              data-test="kampanya-ad"
            />
          </template>
        </FormField>

        <div class="form-iki-kolon">
          <FormField :label="t('pazarlama.kampanyaTur')">
            <template #default="{ id, etiketId }">
              <Select
                v-model="kampanyaForm.tur"
                :input-id="id"
                :options="turSecenekleri"
                option-label="label"
                option-value="value"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="kampanya-tur"
                @change="kampanyaTurDegisti"
              />
            </template>
          </FormField>
          <FormField
            :label="t('pazarlama.kampanyaSegment')"
            :required="true"
            :error="kampanyaAlanHata.segment"
          >
            <template #default="{ id, etiketId, hataId, hatali }">
              <Select
                v-model="kampanyaForm.segmentId"
                :input-id="id"
                :options="segmentler"
                option-label="ad"
                option-value="id"
                :placeholder="t('pazarlama.kampanyaSegmentSec')"
                :invalid="hatali"
                :aria-labelledby="etiketId"
                :aria-describedby="hatali ? hataId : undefined"
                class="w-full"
                data-test="kampanya-segment"
              />
            </template>
          </FormField>
        </div>

        <FormField :label="t('pazarlama.kampanyaSablon')">
          <template #default="{ id, etiketId }">
            <Select
              v-model="kampanyaForm.sablonId"
              :input-id="id"
              :options="kampanyaSablonSecenekleri"
              option-label="ad"
              option-value="id"
              :placeholder="kampanyaSablonSecenekleri.length ? t('pazarlama.kampanyaSablonSec') : t('pazarlama.kampanyaSablonYok')"
              show-clear
              :aria-labelledby="etiketId"
              class="w-full"
              data-test="kampanya-sablon"
              @change="kampanyaSablonDegisti"
            />
          </template>
        </FormField>

        <FormField
          v-if="kampanyaForm.tur === 'EPOSTA'"
          :label="t('pazarlama.kampanyaKonu')"
          :required="true"
          :error="kampanyaAlanHata.konu"
        >
          <template #default="{ id, hataId, hatali }">
            <InputText
              :id="id"
              v-model="kampanyaForm.konu"
              class="w-full"
              :invalid="hatali"
              :aria-describedby="hatali ? hataId : undefined"
              data-test="kampanya-konu"
            />
          </template>
        </FormField>
        <p
          v-else
          class="form-not"
        >
          {{ t('pazarlama.kampanyaSmsKonuNot') }}
        </p>

        <FormField
          :label="t('pazarlama.kampanyaIcerik')"
          :required="true"
          :error="kampanyaAlanHata.icerik"
        >
          <template #default="{ id, hataId, hatali }">
            <Textarea
              :id="id"
              v-model="kampanyaForm.icerik"
              rows="5"
              class="w-full"
              :invalid="hatali"
              :aria-describedby="hatali ? hataId : undefined"
              data-test="kampanya-icerik"
            />
          </template>
        </FormField>

        <div class="degisken-alani">
          <span class="degisken-etiket">{{ t('pazarlama.kampanyaDegiskenIpucu') }}</span>
          <div class="degisken-liste">
            <button
              v-for="degisken in kampanyaDegiskenleri"
              :key="degisken.ad"
              type="button"
              class="degisken-cihaz"
              :data-test="`kampanya-degisken-${degisken.ad}`"
              @click="degiskenEkle(degisken.ad)"
            >
              <code>{{ degisken.token }}</code>
              <span>{{ degisken.etiket }}</span>
            </button>
          </div>
        </div>

        <FormField
          :label="t('pazarlama.kampanyaPlanlananTarih')"
          :hint="t('pazarlama.kampanyaPlanlananIpucu')"
        >
          <template #default="{ id, etiketId, ipucuId }">
            <DatePicker
              v-model="kampanyaForm.planlananTarih"
              :input-id="id"
              date-format="dd.mm.yy"
              show-time
              hour-format="24"
              :aria-labelledby="etiketId"
              :aria-describedby="ipucuId"
              class="w-full"
              data-test="kampanya-planlanan"
            />
          </template>
        </FormField>

        <p
          v-if="kampanyaFormHata"
          class="alan-hata"
          role="alert"
          data-test="kampanya-form-hata"
        >
          {{ kampanyaFormHata }}
        </p>
      </form>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="kampanya-vazgec"
          @click="kampanyaGorunur = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="kampanyaKaydediliyor"
          data-test="kampanya-kaydet"
          @click="kampanyaKaydet"
        />
      </template>
    </AppDialog>

    <!-- ================= KAMPANYA DETAY ================= -->
    <AppDialog
      v-model:visible="kampanyaDetay.gorunur"
      :header="kampanyaDetay.kampanya?.ad || t('pazarlama.kampanyaDetayBaslik')"
      size="xl"
      data-test="kampanya-detay-dialog"
    >
      <div
        v-if="kampanyaDetay.yukleniyor"
        class="detay-durum"
        role="status"
        aria-live="polite"
      >
        <i
          class="pi pi-spin pi-spinner"
          aria-hidden="true"
        />
        <span>{{ t('pazarlama.kampanyaDetayYukleniyor') }}</span>
      </div>
      <div
        v-else-if="kampanyaDetay.hata"
        class="pz-hata"
        role="alert"
        data-test="kampanya-detay-hata"
      >
        <span>{{ kampanyaDetay.hata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="kampanyaDetayYenile"
        />
      </div>
      <template v-else-if="kampanyaDetay.kampanya">
        <div class="detay-ust">
          <div class="pz-etiketler">
            <Tag
              :value="turEtiketi(kampanyaDetay.kampanya.tur)"
              severity="info"
            />
            <Tag
              :value="kampanyaDurumEtiketi(kampanyaDetay.kampanya.durum)"
              :severity="kampanyaDurumSeverity(kampanyaDetay.kampanya.durum)"
            />
          </div>
          <span
            v-if="kampanyaDetay.kampanya.planlananTarih"
            class="pz-tarih"
          >
            {{ t('pazarlama.kampanyaPlanlanan') }}: {{ formatTarihSaat(kampanyaDetay.kampanya.planlananTarih) }}
          </span>
        </div>

        <dl class="detay-grid">
          <div class="detay-alan">
            <dt>{{ t('pazarlama.kampanyaSegment') }}</dt>
            <dd>{{ kampanyaDetay.kampanya.segmentAd || '-' }}</dd>
          </div>
          <div class="detay-alan">
            <dt>{{ t('pazarlama.kampanyaToplamAlici') }}</dt>
            <dd>{{ kampanyaDetay.kampanya.toplamAlici ?? 0 }}</dd>
          </div>
          <div class="detay-alan">
            <dt>{{ t('pazarlama.kampanyaGonderilen') }}</dt>
            <dd>{{ kampanyaDetay.kampanya.gonderilen ?? 0 }}</dd>
          </div>
          <div class="detay-alan">
            <dt>{{ t('pazarlama.kampanyaHata') }}</dt>
            <dd>{{ kampanyaDetay.kampanya.hataSayisi ?? 0 }}</dd>
          </div>
          <div
            v-if="kampanyaDetay.kampanya.konu"
            class="detay-alan"
          >
            <dt>{{ t('pazarlama.kampanyaKonu') }}</dt>
            <dd>{{ kampanyaDetay.kampanya.konu }}</dd>
          </div>
          <div
            v-if="kampanyaDetay.kampanya.icerik"
            class="detay-alan detay-alan--genis"
          >
            <dt>{{ t('pazarlama.kampanyaIcerik') }}</dt>
            <dd class="detay-icerik">
              {{ kampanyaDetay.kampanya.icerik }}
            </dd>
          </div>
        </dl>

        <p
          v-if="kampanyaDetay.kampanya.hataMesaji"
          class="pz-hata-kutu"
          role="alert"
        >
          <i
            class="pi pi-exclamation-triangle"
            aria-hidden="true"
          />
          <span>{{ kampanyaDetay.kampanya.hataMesaji }}</span>
        </p>

        <h3 class="detay-bolum-baslik">
          {{ t('pazarlama.kampanyaAlicilar') }}
        </h3>
        <div class="pz-tablo-alan">
          <table
            class="pz-tablo"
            data-test="kampanya-detay-alicilar"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('pazarlama.kampanyaAliciAd') }}
                </th>
                <th scope="col">
                  {{ t('pazarlama.kampanyaAliciIletisim') }}
                </th>
                <th scope="col">
                  {{ t('pazarlama.kampanyaAliciDurum') }}
                </th>
                <th scope="col">
                  {{ t('pazarlama.kampanyaAliciHata') }}
                </th>
                <th scope="col">
                  {{ t('pazarlama.kampanyaAliciGonderim') }}
                </th>
                <th scope="col">
                  {{ t('pazarlama.kampanyaAliciAcilma') }}
                </th>
                <th scope="col">
                  {{ t('pazarlama.kampanyaAliciTiklama') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="alici in kampanyaDetay.alicilar"
                :key="alici.id"
              >
                <td>{{ alici.ad || '-' }}</td>
                <td>
                  {{ [alici.eposta, alici.telefon].filter(Boolean).join(' · ') || '-' }}
                </td>
                <td>
                  <Tag
                    :value="aliciDurumEtiketi(alici.durum)"
                    :severity="aliciDurumSeverity(alici.durum)"
                  />
                </td>
                <td class="tablo-hata">
                  {{ alici.hataMesaji || '-' }}
                </td>
                <td>{{ formatTarihSaat(alici.gonderimTarihi) }}</td>
                <td>{{ formatTarihSaat(alici.acilmaTarihi) }}</td>
                <td>{{ formatTarihSaat(alici.tiklamaTarihi) }}</td>
              </tr>
              <tr v-if="!kampanyaDetay.alicilar.length">
                <td colspan="7">
                  {{ t('pazarlama.kampanyaAliciYok') }}
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </template>
    </AppDialog>

    <!-- ================= SABLON DIALOG ================= -->
    <AppDialog
      v-model:visible="sablonGorunur"
      :header="sablonForm.id ? t('pazarlama.sablonDuzenle') : t('pazarlama.sablonYeni')"
      size="lg"
      data-test="sablon-dialog"
    >
      <form
        class="form-grid"
        novalidate
        data-test="sablon-form"
        @submit.prevent="sablonKaydet"
      >
        <FormField
          :label="t('pazarlama.sablonAd')"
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
          <FormField :label="t('pazarlama.sablonTur')">
            <template #default="{ id, etiketId }">
              <Select
                v-model="sablonForm.tur"
                :input-id="id"
                :options="turSecenekleri"
                option-label="label"
                option-value="value"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="sablon-tur"
              />
            </template>
          </FormField>
          <FormField
            v-if="sablonForm.tur === 'EPOSTA'"
            :label="t('pazarlama.sablonKonu')"
          >
            <template #default="{ id, etiketId }">
              <InputText
                :id="id"
                v-model="sablonForm.konu"
                class="w-full"
                :aria-labelledby="etiketId"
                data-test="sablon-konu"
              />
            </template>
          </FormField>
        </div>
        <p
          v-if="sablonForm.tur === 'SMS'"
          class="form-not"
        >
          {{ t('pazarlama.sablonSmsNotu') }}
        </p>

        <FormField
          :label="t('pazarlama.sablonIcerik')"
          :required="true"
          :error="sablonFormHata.icerik"
        >
          <template #default="{ id, hataId, hatali }">
            <Textarea
              :id="id"
              v-model="sablonForm.icerik"
              rows="5"
              class="w-full"
              :invalid="hatali"
              :aria-describedby="hatali ? hataId : undefined"
              data-test="sablon-icerik"
            />
          </template>
        </FormField>

        <div class="onay-alani">
          <Checkbox
            v-model="sablonForm.aktif"
            binary
            input-id="sablon-aktif"
            data-test="sablon-aktif"
          />
          <label
            class="onay-etiket"
            for="sablon-aktif"
          >{{ t('pazarlama.sablonAktif') }}</label>
        </div>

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
          data-test="sablon-vazgec"
          @click="sablonGorunur = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="sablonKaydediliyor"
          data-test="sablon-kaydet"
          @click="sablonKaydet"
        />
      </template>
    </AppDialog>

    <!-- ================= SEGMENT DIALOG ================= -->
    <AppDialog
      v-model:visible="segmentGorunur"
      :header="segmentForm.id ? t('pazarlama.segmentDuzenle') : t('pazarlama.segmentYeni')"
      size="lg"
      data-test="segment-dialog"
    >
      <form
        class="form-grid"
        novalidate
        data-test="segment-form"
        @submit.prevent="segmentKaydet"
      >
        <FormField
          :label="t('pazarlama.segmentAd')"
          :required="true"
          :error="segmentFormHata.ad"
        >
          <template #default="{ id, hataId, hatali }">
            <InputText
              :id="id"
              v-model="segmentForm.ad"
              class="w-full"
              :invalid="hatali"
              :aria-describedby="hatali ? hataId : undefined"
              data-test="segment-ad"
            />
          </template>
        </FormField>

        <FormField :label="t('pazarlama.segmentAciklama')">
          <template #default="{ id, etiketId }">
            <Textarea
              :id="id"
              v-model="segmentForm.aciklama"
              rows="2"
              class="w-full"
              :aria-labelledby="etiketId"
              data-test="segment-aciklama"
            />
          </template>
        </FormField>

        <div class="form-iki-kolon">
          <FormField :label="t('pazarlama.segmentMinBakiye')">
            <template #default="{ id, etiketId }">
              <InputNumber
                v-model="segmentForm.minBakiye"
                :input-id="id"
                :max-fraction-digits="2"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="segment-min-bakiye"
              />
            </template>
          </FormField>
          <FormField :label="t('pazarlama.segmentMaxBakiye')">
            <template #default="{ id, etiketId }">
              <InputNumber
                v-model="segmentForm.maxBakiye"
                :input-id="id"
                :max-fraction-digits="2"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="segment-max-bakiye"
              />
            </template>
          </FormField>
        </div>

        <div class="form-iki-kolon">
          <FormField :label="t('pazarlama.segmentIl')">
            <template #default="{ id, etiketId }">
              <InputText
                :id="id"
                v-model="segmentForm.il"
                class="w-full"
                :aria-labelledby="etiketId"
                data-test="segment-il"
              />
            </template>
          </FormField>
          <FormField :label="t('pazarlama.segmentEtiket')">
            <template #default="{ id, etiketId }">
              <InputText
                :id="id"
                v-model="segmentForm.etiket"
                class="w-full"
                :aria-labelledby="etiketId"
                data-test="segment-etiket"
              />
            </template>
          </FormField>
        </div>

        <p
          v-if="segmentFormHata.genel"
          class="alan-hata"
          role="alert"
          data-test="segment-form-hata"
        >
          {{ segmentFormHata.genel }}
        </p>
      </form>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="segment-vazgec"
          @click="segmentGorunur = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="segmentKaydediliyor"
          data-test="segment-kaydet"
          @click="segmentKaydet"
        />
      </template>
    </AppDialog>

    <!-- ================= SEGMENT ALICILARI ================= -->
    <AppDialog
      v-model:visible="alicilarDialog.gorunur"
      :header="alicilarDialog.segmentAd ? `${t('pazarlama.segmentAlicilariBaslik')} · ${alicilarDialog.segmentAd}` : t('pazarlama.segmentAlicilariBaslik')"
      size="lg"
      data-test="segment-alicilar-dialog"
    >
      <div class="alicilar-ust">
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="segment-alici-tur"
          >{{ t('pazarlama.segmentAliciSec') }}</label>
          <Select
            v-model="alicilarDialog.tur"
            input-id="segment-alici-tur"
            :aria-label="t('pazarlama.segmentAliciSec')"
            :options="turSecenekleri"
            option-label="label"
            option-value="value"
            class="alici-tur-sec"
            data-test="segment-alici-tur"
            @change="alicilarDialogTurDegisti"
          />
        </div>
      </div>

      <div
        v-if="alicilarDialog.hata"
        class="pz-hata"
        role="alert"
        data-test="segment-alici-hata"
      >
        <span>{{ alicilarDialog.hata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="alicilariYukle"
        />
      </div>
      <div
        v-else-if="alicilarDialog.yukleniyor && !alicilarDialog.liste.length"
        aria-hidden="true"
      >
        <SkeletonLoader
          :count="3"
          height="42px"
        />
      </div>
      <p
        v-else-if="!alicilarDialog.liste.length"
        class="detay-bos"
        data-test="segment-alici-bos"
      >
        {{ t('pazarlama.segmentAliciListeBos') }}
      </p>
      <template v-else>
        <div class="pz-tablo-alan">
          <table
            class="pz-tablo"
            data-test="segment-alici-liste"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('pazarlama.segmentAliciAd') }}
                </th>
                <th scope="col">
                  {{ t('pazarlama.segmentAliciEposta') }}
                </th>
                <th scope="col">
                  {{ t('pazarlama.segmentAliciTelefon') }}
                </th>
                <th scope="col">
                  {{ t('pazarlama.segmentAliciBakiye') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="alici in alicilarDialog.liste"
                :key="alici.cariId"
              >
                <td>{{ alici.ad || '-' }}</td>
                <td>{{ alici.email || '-' }}</td>
                <td>{{ alici.telefon || '-' }}</td>
                <td>{{ formatPara(alici.bakiye, 'TRY') }}</td>
              </tr>
            </tbody>
          </table>
        </div>
        <div
          v-if="alicilarDialog.toplamSayfa > 1"
          class="pz-sayfalama"
        >
          <Button
            icon="pi pi-chevron-left"
            :aria-label="t('pazarlama.sayfaOnceki')"
            outlined
            size="small"
            :disabled="alicilarDialog.sayfa <= 0"
            @click="alicilarSayfaDegistir(alicilarDialog.sayfa - 1)"
          />
          <span class="sayfa-bilgi">
            {{ t('pazarlama.sayfaBilgi', { sayfa: alicilarDialog.sayfa + 1, toplam: alicilarDialog.toplamSayfa }) }}
          </span>
          <Button
            icon="pi pi-chevron-right"
            :aria-label="t('pazarlama.sayfaSonraki')"
            outlined
            size="small"
            :disabled="alicilarDialog.sayfa + 1 >= alicilarDialog.toplamSayfa"
            @click="alicilarSayfaDegistir(alicilarDialog.sayfa + 1)"
          />
        </div>
      </template>
    </AppDialog>

    <!-- ================= OTOMASYON DIALOG ================= -->
    <AppDialog
      v-model:visible="otomasyonGorunur"
      :header="otomasyonForm.id ? t('pazarlama.otomasyonDuzenle') : t('pazarlama.otomasyonYeni')"
      size="lg"
      data-test="otomasyon-dialog"
    >
      <form
        class="form-grid"
        novalidate
        data-test="otomasyon-form"
        @submit.prevent="otomasyonKaydet"
      >
        <FormField
          :label="t('pazarlama.otomasyonAd')"
          :required="true"
          :error="otomasyonFormHata.ad"
        >
          <template #default="{ id, hataId, hatali }">
            <InputText
              :id="id"
              v-model="otomasyonForm.ad"
              class="w-full"
              :invalid="hatali"
              :aria-describedby="hatali ? hataId : undefined"
              data-test="otomasyon-ad"
            />
          </template>
        </FormField>

        <div class="form-iki-kolon">
          <FormField :label="t('pazarlama.otomasyonTetikleyici')">
            <template #default="{ id, etiketId }">
              <Select
                v-model="otomasyonForm.tetikleyici"
                :input-id="id"
                :options="tetikleyiciSecenekleri"
                option-label="label"
                option-value="value"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="otomasyon-tetikleyici"
              />
            </template>
          </FormField>
          <FormField :label="t('pazarlama.otomasyonKanal')">
            <template #default="{ id, etiketId }">
              <Select
                v-model="otomasyonForm.kanal"
                :input-id="id"
                :options="kanalSecenekleri"
                option-label="label"
                option-value="value"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="otomasyon-kanal"
                @change="otomasyonKanalDegisti"
              />
            </template>
          </FormField>
        </div>

        <FormField
          :label="t('pazarlama.otomasyonSablon')"
          :required="true"
          :error="otomasyonFormHata.sablon"
          :hint="t('pazarlama.otomasyonKanalSablonUyari')"
        >
          <template #default="{ id, etiketId, hataId, hatali, ipucuId }">
            <Select
              v-model="otomasyonForm.sablonId"
              :input-id="id"
              :options="otomasyonSablonSecenekleri"
              option-label="ad"
              option-value="id"
              :placeholder="otomasyonSablonSecenekleri.length ? t('pazarlama.kampanyaSablonSec') : t('pazarlama.otomasyonSablonYok')"
              :invalid="hatali"
              :aria-labelledby="etiketId"
              :aria-describedby="hatali ? hataId : ipucuId"
              class="w-full"
              data-test="otomasyon-sablon"
            />
          </template>
        </FormField>

        <div class="form-iki-kolon">
          <FormField :label="t('pazarlama.otomasyonGecikmeSaat')">
            <template #default="{ id, etiketId }">
              <InputNumber
                v-model="otomasyonForm.gecikmeSaat"
                :input-id="id"
                :min="0"
                :max="8760"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="otomasyon-gecikme"
              />
            </template>
          </FormField>
          <div class="onay-alani onay-alani--orta">
            <Checkbox
              v-model="otomasyonForm.aktif"
              binary
              input-id="otomasyon-aktif"
              data-test="otomasyon-aktif"
            />
            <label
              class="onay-etiket"
              for="otomasyon-aktif"
            >{{ t('pazarlama.otomasyonAktif') }}</label>
          </div>
        </div>

        <p
          v-if="otomasyonFormHata.genel"
          class="alan-hata"
          role="alert"
          data-test="otomasyon-form-hata"
        >
          {{ otomasyonFormHata.genel }}
        </p>
      </form>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="otomasyon-vazgec"
          @click="otomasyonGorunur = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="otomasyonKaydediliyor"
          data-test="otomasyon-kaydet"
          @click="otomasyonKaydet"
        />
      </template>
    </AppDialog>

    <!-- ================= OTOMASYON GECMISI ================= -->
    <AppDialog
      v-model:visible="gecmis.gorunur"
      :header="gecmis.baslik ? `${t('pazarlama.otomasyonGecmisBaslik')} · ${gecmis.baslik}` : t('pazarlama.otomasyonGecmisBaslik')"
      size="lg"
      data-test="otomasyon-gecmis-dialog"
    >
      <div
        v-if="gecmis.hata"
        class="pz-hata"
        role="alert"
        data-test="otomasyon-gecmis-hata"
      >
        <span>{{ gecmis.hata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="gecmisiYukle"
        />
      </div>
      <div
        v-else-if="gecmis.yukleniyor && !gecmis.liste.length"
        aria-hidden="true"
      >
        <SkeletonLoader
          :count="3"
          height="42px"
        />
      </div>
      <p
        v-else-if="!gecmis.liste.length"
        class="detay-bos"
        data-test="otomasyon-gecmis-bos"
      >
        {{ t('pazarlama.otomasyonGecmisBos') }}
      </p>
      <template v-else>
        <div class="pz-tablo-alan">
          <table
            class="pz-tablo"
            data-test="otomasyon-gecmis-liste"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('pazarlama.otomasyonGecmisCari') }}
                </th>
                <th scope="col">
                  {{ t('pazarlama.otomasyonGecmisKayit') }}
                </th>
                <th scope="col">
                  {{ t('pazarlama.otomasyonGecmisDurum') }}
                </th>
                <th scope="col">
                  {{ t('pazarlama.otomasyonGecmisHataMesaji') }}
                </th>
                <th scope="col">
                  {{ t('pazarlama.otomasyonGecmisTarih') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="kayit in gecmis.liste"
                :key="kayit.id"
              >
                <td>{{ kayit.cariAd || '-' }}</td>
                <td>
                  {{ kayit.kayitTuru || '-' }}
                  <span v-if="kayit.kayitId != null">#{{ kayit.kayitId }}</span>
                </td>
                <td>
                  <Tag
                    :value="kayit.durum || '-'"
                    :severity="gecmisDurumSeverity(kayit.durum)"
                  />
                </td>
                <td class="tablo-hata">
                  {{ kayit.hataMesaji || '-' }}
                </td>
                <td>{{ formatTarihSaat(kayit.olusturmaTarihi) }}</td>
              </tr>
            </tbody>
          </table>
        </div>
        <div
          v-if="gecmis.toplamSayfa > 1"
          class="pz-sayfalama"
        >
          <Button
            icon="pi pi-chevron-left"
            :aria-label="t('pazarlama.sayfaOnceki')"
            outlined
            size="small"
            :disabled="gecmis.sayfa <= 0"
            @click="gecmisSayfaDegistir(gecmis.sayfa - 1)"
          />
          <span class="sayfa-bilgi">
            {{ t('pazarlama.sayfaBilgi', { sayfa: gecmis.sayfa + 1, toplam: gecmis.toplamSayfa }) }}
          </span>
          <Button
            icon="pi pi-chevron-right"
            :aria-label="t('pazarlama.sayfaSonraki')"
            outlined
            size="small"
            :disabled="gecmis.sayfa + 1 >= gecmis.toplamSayfa"
            @click="gecmisSayfaDegistir(gecmis.sayfa + 1)"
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
import { useI18n } from 'vue-i18n'
import PageHeader from '../components/PageHeader.vue'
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
import { pazarlamaAPI } from '../api/index.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { useAuthStore } from '../stores/authStore.js'
import { formatPara, formatSayi, formatTarihSaat } from '../utils/format.js'

const { t } = useI18n()
const toastBildirim = useToastBildirim()
const authStore = useAuthStore()

const yazabilir = computed(() => {
  try {
    return Boolean(authStore.isAdmin || authStore.hasPermission?.('PAZARLAMA_WRITE'))
  } catch {
    return false
  }
})

const hataMetni = (hata, varsayilan) =>
  hata?.response?.data?.message || hata?.response?.data?.error || varsayilan

const TURLAR = ['EPOSTA', 'SMS']
const KANALLAR = ['EPOSTA', 'SMS']
const KAMPANYA_DURUMLARI = ['TASLAK', 'PLANLANDI', 'GONDERILIYOR', 'TAMAMLANDI', 'HATA', 'IPTAL']
const TETIKLEYICILER = ['YENI_CARI', 'VADESI_GECEN_FATURA']

/* ------------------------- Genel etiketler ------------------------- */
const turEtiketi = (tur) =>
  ({
    EPOSTA: t('pazarlama.turEPOSTA'),
    SMS: t('pazarlama.turSMS')
  })[tur] || tur || '-'

const kanalEtiketi = (kanal) =>
  ({
    EPOSTA: t('pazarlama.kanalEPOSTA'),
    SMS: t('pazarlama.kanalSMS')
  })[kanal] || kanal || '-'

const turSecenekleri = computed(() =>
  TURLAR.map((tur) => ({ value: tur, label: turEtiketi(tur) }))
)

const turFiltreSecenekleri = computed(() => [
  { value: '', label: t('pazarlama.tumTurler') },
  ...turSecenekleri.value
])

const kanalSecenekleri = computed(() =>
  KANALLAR.map((kanal) => ({ value: kanal, label: kanalEtiketi(kanal) }))
)

/* ------------------------- Sekmeler ------------------------- */
const sekmeler = [
  { id: 'kampanyalar', labelKey: 'pazarlama.sekmeKampanyalar', icon: 'pi pi-send' },
  { id: 'sablonlar', labelKey: 'pazarlama.sekmeSablonlar', icon: 'pi pi-file-edit' },
  { id: 'segmentler', labelKey: 'pazarlama.sekmeSegmentler', icon: 'pi pi-users' },
  { id: 'otomasyonlar', labelKey: 'pazarlama.sekmeOtomasyonlar', icon: 'pi pi-sync' },
  { id: 'izinler', labelKey: 'pazarlama.sekmeIzinler', icon: 'pi pi-shield' }
]
const aktifSekme = ref('kampanyalar')
const sekmeIdleri = sekmeler.map((s) => s.id)
let sablonlarYuklendi = false
let segmentlerYuklendi = false
let otomasyonlarYuklendi = false
let izinlerYuklendi = false

const sekmeSec = (id) => {
  if (aktifSekme.value === id) return
  aktifSekme.value = id
  if (id === 'sablonlar' && !sablonlarYuklendi) sablonlariYukle()
  if (id === 'segmentler' && !segmentlerYuklendi) segmentleriYukle()
  if (id === 'otomasyonlar') {
    if (!sablonlarYuklendi) sablonlariYukle()
    if (!otomasyonlarYuklendi || !otomasyonlar.value.length) otomasyonlariYukle()
  }
  if (id === 'izinler' && !izinlerYuklendi) izinleriYukle()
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
  onay.baslik = baslik || t('pazarlama.onayBaslik')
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
    const mesaj = e?.response ? hataMetni(e, t('pazarlama.genelIslemHatasi')) : e?.message || t('pazarlama.genelIslemHatasi')
    toastBildirim.hata(mesaj)
    onay.gorunur = false
  } finally {
    onayYukleniyor.value = false
  }
}

/* ------------------------- Yardimcilar ------------------------- */
const sayiVeyaNull = (deger) => {
  if (deger === '' || deger === null || deger === undefined) return null
  const sayi = Number(deger)
  return Number.isFinite(sayi) ? sayi : null
}

const tarihSaatParam = (deger) => {
  if (!deger) return null
  const d = deger instanceof Date ? deger : new Date(deger)
  if (isNaN(d.getTime())) return null
  const iki = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${iki(d.getMonth() + 1)}-${iki(d.getDate())}T${iki(d.getHours())}:${iki(d.getMinutes())}:00`
}

const tariheCevir = (deger) => {
  if (!deger) return null
  const d = new Date(deger)
  return isNaN(d.getTime()) ? null : d
}

/* ------------------------- Sablonlar ------------------------- */
const sablonlar = ref([])
const sablonYukleniyor = ref(false)
const sablonHata = ref('')

const sablonlariYukle = async () => {
  sablonYukleniyor.value = true
  sablonHata.value = ''
  try {
    const res = await pazarlamaAPI.sablonlar()
    sablonlar.value = Array.isArray(res?.data) ? res.data : []
    sablonlarYuklendi = true
  } catch (e) {
    sablonHata.value = hataMetni(e, t('pazarlama.sablonListeHata'))
    sablonlar.value = []
  } finally {
    sablonYukleniyor.value = false
  }
}

/* ------------------------- Segmentler ------------------------- */
const segmentler = ref([])
const segmentYukleniyor = ref(false)
const segmentHata = ref('')

const segmentleriYukle = async () => {
  segmentYukleniyor.value = true
  segmentHata.value = ''
  try {
    const res = await pazarlamaAPI.segmentler()
    segmentler.value = Array.isArray(res?.data) ? res.data : []
    segmentlerYuklendi = true
  } catch (e) {
    segmentHata.value = hataMetni(e, t('pazarlama.segmentListeHata'))
    segmentler.value = []
  } finally {
    segmentYukleniyor.value = false
  }
}

const aliciDegeri = (deger) => {
  if (typeof deger === 'number' && Number.isFinite(deger)) return formatSayi(deger)
  if (deger === true) return t('pazarlama.evet')
  if (deger === false) return t('pazarlama.hayir')
  return '-'
}

const segmentFiltreOzeti = (segment) => {
  const parcalar = []
  if (segment.minBakiye != null) {
    parcalar.push(`${t('pazarlama.segmentMinBakiye')}: ${formatSayi(segment.minBakiye)}`)
  }
  if (segment.maxBakiye != null) {
    parcalar.push(`${t('pazarlama.segmentMaxBakiye')}: ${formatSayi(segment.maxBakiye)}`)
  }
  if (segment.il) parcalar.push(`${t('pazarlama.segmentIl')}: ${segment.il}`)
  if (segment.etiket) parcalar.push(`${t('pazarlama.segmentEtiket')}: ${segment.etiket}`)
  return parcalar.length ? parcalar.join(' · ') : t('pazarlama.segmentFiltreYok')
}

const alicilarDialog = reactive({
  gorunur: false,
  segmentId: null,
  segmentAd: '',
  tur: 'EPOSTA',
  sayfa: 0,
  toplamSayfa: 0,
  liste: [],
  yukleniyor: false,
  hata: ''
})

const alicilariYukle = async () => {
  if (alicilarDialog.segmentId == null) return
  alicilarDialog.yukleniyor = true
  alicilarDialog.hata = ''
  try {
    const res = await pazarlamaAPI.segmentAlicilar(alicilarDialog.segmentId, {
      tur: alicilarDialog.tur,
      sayfa: alicilarDialog.sayfa,
      boyut: 20
    })
    const veri = res?.data || {}
    alicilarDialog.liste = Array.isArray(veri.content) ? veri.content : []
    alicilarDialog.toplamSayfa = Number(veri.totalPages) || 0
  } catch (e) {
    alicilarDialog.hata = hataMetni(e, t('pazarlama.segmentAliciListeHata'))
    alicilarDialog.liste = []
    alicilarDialog.toplamSayfa = 0
  } finally {
    alicilarDialog.yukleniyor = false
  }
}

const alicilarDialogAc = (segment) => {
  alicilarDialog.segmentId = segment.id
  alicilarDialog.segmentAd = segment.ad || ''
  alicilarDialog.tur = 'EPOSTA'
  alicilarDialog.sayfa = 0
  alicilarDialog.liste = []
  alicilarDialog.toplamSayfa = 0
  alicilarDialog.hata = ''
  alicilarDialog.gorunur = true
  alicilariYukle()
}

const alicilarDialogTurDegisti = () => {
  alicilarDialog.sayfa = 0
  alicilariYukle()
}

const alicilarSayfaDegistir = (yeni) => {
  if (yeni < 0 || (alicilarDialog.toplamSayfa && yeni >= alicilarDialog.toplamSayfa)) return
  alicilarDialog.sayfa = yeni
  alicilariYukle()
}

/* ------------------------- Kampanyalar ------------------------- */
const kampanyalar = ref([])
const kampanyaYukleniyor = ref(false)
const kampanyaHata = ref('')
const kampanyaFiltre = reactive({ durum: '', tur: '' })
const kampanyaSayfa = ref(0)
const kampanyaToplamSayfa = ref(0)
const gonderimHata = ref('')

const kampanyaDurumEtiketi = (durum) =>
  ({
    TASLAK: t('pazarlama.kampanyaDurumTASLAK'),
    PLANLANDI: t('pazarlama.kampanyaDurumPLANLANDI'),
    GONDERILIYOR: t('pazarlama.kampanyaDurumGONDERILIYOR'),
    TAMAMLANDI: t('pazarlama.kampanyaDurumTAMAMLANDI'),
    HATA: t('pazarlama.kampanyaDurumHATA'),
    IPTAL: t('pazarlama.kampanyaDurumIPTAL')
  })[durum] || durum || '-'

const kampanyaDurumSeverity = (durum) =>
  ({
    TASLAK: 'secondary',
    PLANLANDI: 'info',
    GONDERILIYOR: 'warn',
    TAMAMLANDI: 'success',
    HATA: 'danger',
    IPTAL: 'contrast'
  })[durum] || 'secondary'

const aliciDurumEtiketi = (durum) =>
  ({
    BEKLIYOR: t('pazarlama.kampanyaAliciDurumBEKLIYOR'),
    GONDERILDI: t('pazarlama.kampanyaAliciDurumGONDERILDI'),
    HATA: t('pazarlama.kampanyaAliciDurumHATA')
  })[durum] || durum || '-'

const aliciDurumSeverity = (durum) =>
  ({
    BEKLIYOR: 'warn',
    GONDERILDI: 'success',
    HATA: 'danger'
  })[durum] || 'secondary'

const kampanyaDurumFiltreSecenekleri = computed(() => [
  { value: '', label: t('pazarlama.tumDurumlar') },
  ...KAMPANYA_DURUMLARI.map((d) => ({ value: d, label: kampanyaDurumEtiketi(d) }))
])

const duzenlenebilirKampanya = (k) => ['TASLAK', 'PLANLANDI'].includes(k?.durum)
const gonderilebilirKampanya = (k) => ['TASLAK', 'PLANLANDI'].includes(k?.durum)
const silinebilirKampanya = (k) => ['TASLAK', 'IPTAL', 'HATA'].includes(k?.durum)

const kampanyalariYukle = async () => {
  kampanyaYukleniyor.value = true
  kampanyaHata.value = ''
  try {
    const params = { sayfa: kampanyaSayfa.value, boyut: 20 }
    if (kampanyaFiltre.durum) params.durum = kampanyaFiltre.durum
    if (kampanyaFiltre.tur) params.tur = kampanyaFiltre.tur
    const res = await pazarlamaAPI.kampanyalar(params)
    const veri = res?.data || {}
    kampanyalar.value = Array.isArray(veri.content) ? veri.content : []
    kampanyaToplamSayfa.value = Number(veri.totalPages) || 0
  } catch (e) {
    kampanyaHata.value = hataMetni(e, t('pazarlama.kampanyaListeHata'))
    kampanyalar.value = []
    kampanyaToplamSayfa.value = 0
  } finally {
    kampanyaYukleniyor.value = false
  }
}

const kampanyaFiltreDegisti = () => {
  kampanyaSayfa.value = 0
  kampanyalariYukle()
}

const kampanyaFiltreTemizle = () => {
  kampanyaFiltre.durum = ''
  kampanyaFiltre.tur = ''
  kampanyaSayfa.value = 0
  kampanyalariYukle()
}

const kampanyaSayfaDegistir = (yeni) => {
  if (yeni < 0 || (kampanyaToplamSayfa.value && yeni >= kampanyaToplamSayfa.value)) return
  kampanyaSayfa.value = yeni
  kampanyalariYukle()
}

/* Kampanya form */
const kampanyaGorunur = ref(false)
const kampanyaKaydediliyor = ref(false)
const kampanyaFormHata = ref('')
const kampanyaAlanHata = reactive({ ad: '', konu: '', icerik: '', segment: '' })
const bosKampanyaForm = () => ({
  id: null,
  ad: '',
  tur: 'EPOSTA',
  sablonId: null,
  segmentId: null,
  konu: '',
  icerik: '',
  planlananTarih: null
})
const kampanyaForm = reactive(bosKampanyaForm())

const kampanyaSablonSecenekleri = computed(() =>
  sablonlar.value.filter((s) => s.tur === kampanyaForm.tur)
)

const kampanyaDegiskenleri = computed(() => [
  { ad: 'ad', etiket: t('pazarlama.kampanyaDegiskenAd') },
  { ad: 'eposta', etiket: t('pazarlama.kampanyaDegiskenEposta') },
  { ad: 'telefon', etiket: t('pazarlama.kampanyaDegiskenTelefon') }
].map((d) => ({ ...d, token: `{${'{'}${d.ad}${'}'}}` })))

const degiskenEkle = (ad) => {
  const token = `{${'{'}${ad}${'}'}}`
  const mevcut = kampanyaForm.icerik || ''
  kampanyaForm.icerik = mevcut ? `${mevcut}${/\s$/.test(mevcut) ? '' : ' '}${token}` : token
}

const kampanyaAlanHatalariTemizle = () => {
  kampanyaAlanHata.ad = ''
  kampanyaAlanHata.konu = ''
  kampanyaAlanHata.icerik = ''
  kampanyaAlanHata.segment = ''
  kampanyaFormHata.value = ''
}

const yeniKampanyaAc = () => {
  Object.assign(kampanyaForm, bosKampanyaForm())
  kampanyaAlanHatalariTemizle()
  kampanyaGorunur.value = true
  if (!sablonlarYuklendi) sablonlariYukle()
  if (!segmentlerYuklendi) segmentleriYukle()
}

const kampanyaDuzenleAc = (kampanya) => {
  Object.assign(kampanyaForm, bosKampanyaForm(), {
    id: kampanya.id,
    ad: kampanya.ad || '',
    tur: kampanya.tur || 'EPOSTA',
    sablonId: kampanya.sablonId ?? null,
    segmentId: kampanya.segmentId ?? null,
    konu: kampanya.konu || '',
    icerik: kampanya.icerik || '',
    planlananTarih: tariheCevir(kampanya.planlananTarih)
  })
  kampanyaAlanHatalariTemizle()
  kampanyaGorunur.value = true
  if (!sablonlarYuklendi) sablonlariYukle()
  if (!segmentlerYuklendi) segmentleriYukle()
}

const kampanyaTurDegisti = () => {
  if (kampanyaForm.sablonId != null) {
    const secili = sablonlar.value.find((s) => s.id === kampanyaForm.sablonId)
    if (!secili || secili.tur !== kampanyaForm.tur) kampanyaForm.sablonId = null
  }
}

const kampanyaSablonDegisti = () => {
  const secili = sablonlar.value.find((s) => s.id === kampanyaForm.sablonId)
  if (!secili) return
  if (kampanyaForm.tur === 'EPOSTA') kampanyaForm.konu = secili.konu || ''
  kampanyaForm.icerik = secili.icerik || ''
}

const kampanyaKaydet = async () => {
  if (kampanyaKaydediliyor.value) return
  kampanyaAlanHata.ad = kampanyaForm.ad.trim() ? '' : t('pazarlama.kampanyaZorunluAd')
  kampanyaAlanHata.segment = kampanyaForm.segmentId != null ? '' : t('pazarlama.kampanyaZorunluSegment')
  kampanyaAlanHata.konu = kampanyaForm.tur === 'EPOSTA' && !kampanyaForm.konu.trim()
    ? t('pazarlama.kampanyaZorunluKonu')
    : ''
  kampanyaAlanHata.icerik = kampanyaForm.icerik.trim() ? '' : t('pazarlama.kampanyaZorunluIcerik')
  kampanyaFormHata.value = ''
  if (kampanyaAlanHata.ad || kampanyaAlanHata.segment || kampanyaAlanHata.konu || kampanyaAlanHata.icerik) return

  const govde = {
    ad: kampanyaForm.ad.trim(),
    tur: kampanyaForm.tur,
    sablonId: kampanyaForm.sablonId ?? null,
    segmentId: kampanyaForm.segmentId,
    konu: kampanyaForm.tur === 'EPOSTA' ? kampanyaForm.konu.trim() : null,
    icerik: kampanyaForm.icerik.trim(),
    planlananTarih: tarihSaatParam(kampanyaForm.planlananTarih)
  }

  kampanyaKaydediliyor.value = true
  try {
    if (kampanyaForm.id) {
      await pazarlamaAPI.kampanyaGuncelle(kampanyaForm.id, govde)
      toastBildirim.basarili(t('pazarlama.kampanyaGuncellendi'))
    } else {
      await pazarlamaAPI.kampanyaOlustur(govde)
      toastBildirim.basarili(t('pazarlama.kampanyaOlusturuldu'))
    }
    kampanyaGorunur.value = false
    await kampanyalariYukle()
  } catch (e) {
    kampanyaFormHata.value = hataMetni(e, t('pazarlama.genelIslemHatasi'))
  } finally {
    kampanyaKaydediliyor.value = false
  }
}

const kampanyaGonderOnayAc = (kampanya) => {
  onayAc({
    baslik: t('pazarlama.kampanyaAksiyonGonder'),
    mesaj: t('pazarlama.kampanyaGonderOnay'),
    onayLabel: t('pazarlama.kampanyaAksiyonGonder'),
    islem: async () => {
      let res
      try {
        res = await pazarlamaAPI.kampanyaGonder(kampanya.id)
      } catch (e) {
        const mesaj = hataMetni(e, t('pazarlama.kampanyaGonderHata'))
        gonderimHata.value = mesaj
        throw new Error(mesaj)
      }
      const veri = res?.data || {}
      if (veri.durum === 'HATA' || veri.hataMesaji) {
        gonderimHata.value = veri.hataMesaji || t('pazarlama.kampanyaGonderHata')
        toastBildirim.hata(gonderimHata.value)
      } else {
        gonderimHata.value = ''
        toastBildirim.basarili(t('pazarlama.kampanyaGonderildi'))
      }
      await kampanyalariYukle()
    }
  })
}

const kampanyaIptalOnayAc = (kampanya) => {
  onayAc({
    baslik: t('pazarlama.kampanyaAksiyonIptal'),
    mesaj: t('pazarlama.kampanyaIptalOnay'),
    onayLabel: t('pazarlama.kampanyaAksiyonIptal'),
    tehlikeli: true,
    islem: async () => {
      try {
        await pazarlamaAPI.kampanyaIptal(kampanya.id)
      } catch (e) {
        const mesaj = hataMetni(e, t('pazarlama.kampanyaIptalHata'))
        throw new Error(mesaj)
      }
      toastBildirim.basarili(t('pazarlama.kampanyaIptalEdildi'))
      await kampanyalariYukle()
    }
  })
}

const kampanyaSilOnayAc = (kampanya) => {
  onayAc({
    baslik: t('pazarlama.kampanyaAksiyonSil'),
    mesaj: t('pazarlama.kampanyaSilOnay'),
    onayLabel: t('pazarlama.kampanyaAksiyonSil'),
    tehlikeli: true,
    islem: async () => {
      try {
        await pazarlamaAPI.kampanyaSil(kampanya.id)
      } catch (e) {
        throw new Error(hataMetni(e, t('pazarlama.kampanyaSilHata')))
      }
      toastBildirim.basarili(t('pazarlama.kampanyaSilindi'))
      await kampanyalariYukle()
    }
  })
}

/* Kampanya detay */
const kampanyaDetay = reactive({
  gorunur: false,
  yukleniyor: false,
  hata: '',
  kampanya: null,
  alicilar: [],
  id: null
})

const kampanyaDetayAc = async (id) => {
  kampanyaDetay.id = id
  kampanyaDetay.gorunur = true
  kampanyaDetay.yukleniyor = true
  kampanyaDetay.hata = ''
  kampanyaDetay.kampanya = null
  kampanyaDetay.alicilar = []
  try {
    const res = await pazarlamaAPI.kampanya(id)
    const veri = res?.data || {}
    kampanyaDetay.kampanya = veri.kampanya || null
    kampanyaDetay.alicilar = Array.isArray(veri.alicilar) ? veri.alicilar : []
  } catch (e) {
    kampanyaDetay.hata = hataMetni(e, t('pazarlama.kampanyaDetayHata'))
  } finally {
    kampanyaDetay.yukleniyor = false
  }
}

const kampanyaDetayYenile = () => {
  if (kampanyaDetay.id != null) kampanyaDetayAc(kampanyaDetay.id)
}

/* Sablon form */
const sablonGorunur = ref(false)
const sablonKaydediliyor = ref(false)
const sablonFormHata = reactive({ ad: '', icerik: '', genel: '' })
const bosSablonForm = () => ({ id: null, ad: '', tur: 'EPOSTA', konu: '', icerik: '', aktif: true })
const sablonForm = reactive(bosSablonForm())

const sablonFormHatalariTemizle = () => {
  sablonFormHata.ad = ''
  sablonFormHata.icerik = ''
  sablonFormHata.genel = ''
}

const yeniSablonAc = () => {
  Object.assign(sablonForm, bosSablonForm())
  sablonFormHatalariTemizle()
  sablonGorunur.value = true
}

const sablonDuzenleAc = (sablon) => {
  Object.assign(sablonForm, bosSablonForm(), {
    id: sablon.id,
    ad: sablon.ad || '',
    tur: sablon.tur || 'EPOSTA',
    konu: sablon.konu || '',
    icerik: sablon.icerik || '',
    aktif: sablon.aktif !== false
  })
  sablonFormHatalariTemizle()
  sablonGorunur.value = true
}

const sablonKaydet = async () => {
  if (sablonKaydediliyor.value) return
  sablonFormHata.ad = sablonForm.ad.trim() ? '' : t('pazarlama.sablonZorunluAd')
  sablonFormHata.icerik = sablonForm.icerik.trim() ? '' : t('pazarlama.sablonZorunluIcerik')
  sablonFormHata.genel = ''
  if (sablonFormHata.ad || sablonFormHata.icerik) return

  const govde = {
    ad: sablonForm.ad.trim(),
    tur: sablonForm.tur,
    konu: sablonForm.konu.trim() || null,
    icerik: sablonForm.icerik.trim(),
    aktif: sablonForm.aktif === true
  }

  sablonKaydediliyor.value = true
  try {
    if (sablonForm.id) {
      await pazarlamaAPI.sablonGuncelle(sablonForm.id, govde)
      toastBildirim.basarili(t('pazarlama.sablonGuncellendi'))
    } else {
      await pazarlamaAPI.sablonOlustur(govde)
      toastBildirim.basarili(t('pazarlama.sablonOlusturuldu'))
    }
    sablonGorunur.value = false
    await sablonlariYukle()
  } catch (e) {
    sablonFormHata.genel = hataMetni(e, t('pazarlama.genelIslemHatasi'))
  } finally {
    sablonKaydediliyor.value = false
  }
}

const sablonSilOnayAc = (sablon) => {
  onayAc({
    baslik: t('pazarlama.kampanyaAksiyonSil'),
    mesaj: t('pazarlama.sablonSilOnay'),
    onayLabel: t('pazarlama.kampanyaAksiyonSil'),
    tehlikeli: true,
    islem: async () => {
      try {
        await pazarlamaAPI.sablonSil(sablon.id)
      } catch (e) {
        throw new Error(hataMetni(e, t('pazarlama.sablonSilHata')))
      }
      toastBildirim.basarili(t('pazarlama.sablonSilindi'))
      await sablonlariYukle()
    }
  })
}

/* Segment form */
const segmentGorunur = ref(false)
const segmentKaydediliyor = ref(false)
const segmentFormHata = reactive({ ad: '', genel: '' })
const bosSegmentForm = () => ({
  id: null,
  ad: '',
  aciklama: '',
  minBakiye: null,
  maxBakiye: null,
  il: '',
  etiket: ''
})
const segmentForm = reactive(bosSegmentForm())

const segmentFormHatalariTemizle = () => {
  segmentFormHata.ad = ''
  segmentFormHata.genel = ''
}

const yeniSegmentAc = () => {
  Object.assign(segmentForm, bosSegmentForm())
  segmentFormHatalariTemizle()
  segmentGorunur.value = true
}

const segmentDuzenleAc = (segment) => {
  Object.assign(segmentForm, bosSegmentForm(), {
    id: segment.id,
    ad: segment.ad || '',
    aciklama: segment.aciklama || '',
    minBakiye: segment.minBakiye ?? null,
    maxBakiye: segment.maxBakiye ?? null,
    il: segment.il || '',
    etiket: segment.etiket || ''
  })
  segmentFormHatalariTemizle()
  segmentGorunur.value = true
}

const segmentKaydet = async () => {
  if (segmentKaydediliyor.value) return
  segmentFormHata.ad = segmentForm.ad.trim() ? '' : t('pazarlama.segmentZorunluAd')
  segmentFormHata.genel = ''
  if (segmentFormHata.ad) return

  const govde = {
    ad: segmentForm.ad.trim(),
    aciklama: segmentForm.aciklama.trim() || null,
    minBakiye: sayiVeyaNull(segmentForm.minBakiye),
    maxBakiye: sayiVeyaNull(segmentForm.maxBakiye),
    il: segmentForm.il.trim() || null,
    etiket: segmentForm.etiket.trim() || null
  }

  segmentKaydediliyor.value = true
  try {
    if (segmentForm.id) {
      await pazarlamaAPI.segmentGuncelle(segmentForm.id, govde)
      toastBildirim.basarili(t('pazarlama.segmentGuncellendi'))
    } else {
      await pazarlamaAPI.segmentOlustur(govde)
      toastBildirim.basarili(t('pazarlama.segmentOlusturuldu'))
    }
    segmentGorunur.value = false
    await segmentleriYukle()
  } catch (e) {
    segmentFormHata.genel = hataMetni(e, t('pazarlama.genelIslemHatasi'))
  } finally {
    segmentKaydediliyor.value = false
  }
}

const segmentSilOnayAc = (segment) => {
  onayAc({
    baslik: t('pazarlama.kampanyaAksiyonSil'),
    mesaj: t('pazarlama.segmentSilOnay'),
    onayLabel: t('pazarlama.kampanyaAksiyonSil'),
    tehlikeli: true,
    islem: async () => {
      try {
        await pazarlamaAPI.segmentSil(segment.id)
      } catch (e) {
        throw new Error(hataMetni(e, t('pazarlama.segmentSilHata')))
      }
      toastBildirim.basarili(t('pazarlama.segmentSilindi'))
      await segmentleriYukle()
    }
  })
}

/* ------------------------- Otomasyonlar ------------------------- */
const otomasyonlar = ref([])
const otomasyonYukleniyor = ref(false)
const otomasyonHata = ref('')
const calistirilanId = ref(null)

const otomasyonTetikleyiciEtiketi = (tetikleyici) =>
  ({
    YENI_CARI: t('pazarlama.otomasyonTetikYENI_CARI'),
    VADESI_GECEN_FATURA: t('pazarlama.otomasyonTetikVADESI_GECEN_FATURA')
  })[tetikleyici] || tetikleyici || '-'

const tetikleyiciSecenekleri = computed(() =>
  TETIKLEYICILER.map((tetik) => ({ value: tetik, label: otomasyonTetikleyiciEtiketi(tetik) }))
)

const gecmisDurumSeverity = (durum) => {
  const kod = String(durum || '').toUpperCase()
  if (['BASARILI', 'GONDERILDI', 'TAMAMLANDI'].includes(kod)) return 'success'
  if (['HATA', 'BASARISIZ'].includes(kod)) return 'danger'
  if (['ATLANDI', 'BEKLIYOR'].includes(kod)) return 'warn'
  return 'secondary'
}

const otomasyonlariYukle = async () => {
  otomasyonYukleniyor.value = true
  otomasyonHata.value = ''
  try {
    const res = await pazarlamaAPI.otomasyonlar()
    otomasyonlar.value = Array.isArray(res?.data) ? res.data : []
    otomasyonlarYuklendi = true
  } catch (e) {
    otomasyonHata.value = hataMetni(e, t('pazarlama.otomasyonListeHata'))
    otomasyonlar.value = []
  } finally {
    otomasyonYukleniyor.value = false
  }
}

const otomasyonGorunur = ref(false)
const otomasyonKaydediliyor = ref(false)
const otomasyonFormHata = reactive({ ad: '', sablon: '', genel: '' })
const bosOtomasyonForm = () => ({
  id: null,
  ad: '',
  aktif: true,
  tetikleyici: 'YENI_CARI',
  kanal: 'EPOSTA',
  sablonId: null,
  gecikmeSaat: 0
})
const otomasyonForm = reactive(bosOtomasyonForm())

const otomasyonSablonSecenekleri = computed(() =>
  sablonlar.value.filter((s) => s.tur === otomasyonForm.kanal)
)

const otomasyonFormHatalariTemizle = () => {
  otomasyonFormHata.ad = ''
  otomasyonFormHata.sablon = ''
  otomasyonFormHata.genel = ''
}

const yeniOtomasyonAc = () => {
  Object.assign(otomasyonForm, bosOtomasyonForm())
  otomasyonFormHatalariTemizle()
  otomasyonGorunur.value = true
  if (!sablonlarYuklendi) sablonlariYukle()
}

const otomasyonDuzenleAc = (otomasyon) => {
  Object.assign(otomasyonForm, bosOtomasyonForm(), {
    id: otomasyon.id,
    ad: otomasyon.ad || '',
    aktif: otomasyon.aktif !== false,
    tetikleyici: otomasyon.tetikleyici || 'YENI_CARI',
    kanal: otomasyon.kanal || 'EPOSTA',
    sablonId: otomasyon.sablonId ?? null,
    gecikmeSaat: Number(otomasyon.gecikmeSaat) || 0
  })
  otomasyonFormHatalariTemizle()
  otomasyonGorunur.value = true
  if (!sablonlarYuklendi) sablonlariYukle()
}

const otomasyonKanalDegisti = () => {
  if (otomasyonForm.sablonId != null) {
    const secili = sablonlar.value.find((s) => s.id === otomasyonForm.sablonId)
    if (!secili || secili.tur !== otomasyonForm.kanal) otomasyonForm.sablonId = null
  }
}

const otomasyonKaydet = async () => {
  if (otomasyonKaydediliyor.value) return
  otomasyonFormHata.ad = otomasyonForm.ad.trim() ? '' : t('pazarlama.otomasyonZorunluAd')
  otomasyonFormHata.sablon = otomasyonForm.sablonId != null ? '' : t('pazarlama.otomasyonZorunluSablon')
  otomasyonFormHata.genel = ''
  if (otomasyonFormHata.ad || otomasyonFormHata.sablon) return

  const govde = {
    ad: otomasyonForm.ad.trim(),
    aktif: otomasyonForm.aktif === true,
    tetikleyici: otomasyonForm.tetikleyici,
    kanal: otomasyonForm.kanal,
    sablonId: otomasyonForm.sablonId,
    gecikmeSaat: Math.max(0, Number(otomasyonForm.gecikmeSaat) || 0)
  }

  otomasyonKaydediliyor.value = true
  try {
    if (otomasyonForm.id) {
      await pazarlamaAPI.otomasyonGuncelle(otomasyonForm.id, govde)
      toastBildirim.basarili(t('pazarlama.otomasyonGuncellendi'))
    } else {
      await pazarlamaAPI.otomasyonOlustur(govde)
      toastBildirim.basarili(t('pazarlama.otomasyonOlusturuldu'))
    }
    otomasyonGorunur.value = false
    await otomasyonlariYukle()
  } catch (e) {
    otomasyonFormHata.genel = hataMetni(e, t('pazarlama.genelIslemHatasi'))
  } finally {
    otomasyonKaydediliyor.value = false
  }
}

const otomasyonSilOnayAc = (otomasyon) => {
  onayAc({
    baslik: t('pazarlama.kampanyaAksiyonSil'),
    mesaj: t('pazarlama.otomasyonSilOnay'),
    onayLabel: t('pazarlama.kampanyaAksiyonSil'),
    tehlikeli: true,
    islem: async () => {
      try {
        await pazarlamaAPI.otomasyonSil(otomasyon.id)
      } catch (e) {
        throw new Error(hataMetni(e, t('pazarlama.otomasyonSilHata')))
      }
      toastBildirim.basarili(t('pazarlama.otomasyonSilindi'))
      await otomasyonlariYukle()
    }
  })
}

const otomasyonCalistir = async (otomasyon) => {
  if (calistirilanId.value != null) return
  calistirilanId.value = otomasyon.id
  try {
    const res = await pazarlamaAPI.otomasyonCalistir(otomasyon.id)
    const sonuc = res?.data || {}
    const sayilar = {
      tetiklendi: sonuc.tetiklendi ?? 0,
      gonderildi: sonuc.gonderildi ?? 0,
      atlandi: sonuc.atlandi ?? 0,
      hata: sonuc.hata ?? 0
    }
    const ozet = t('pazarlama.otomasyonCalistirSonuc', sayilar)
    const mesaj = sonuc.mesaj
      ? `${ozet} · ${t('pazarlama.otomasyonCalistirMesaj', { mesaj: sonuc.mesaj })}`
      : ozet
    if (sayilar.hata > 0 || sayilar.atlandi > 0) toastBildirim.uyari(mesaj)
    else toastBildirim.basarili(mesaj)
    await otomasyonlariYukle()
  } catch (e) {
    toastBildirim.hata(hataMetni(e, t('pazarlama.otomasyonCalistirHata')))
  } finally {
    calistirilanId.value = null
  }
}

/* Otomasyon gecmisi */
const gecmis = reactive({
  gorunur: false,
  otomasyonId: null,
  baslik: '',
  sayfa: 0,
  toplamSayfa: 0,
  liste: [],
  yukleniyor: false,
  hata: ''
})

const gecmisiYukle = async () => {
  if (gecmis.otomasyonId == null) return
  gecmis.yukleniyor = true
  gecmis.hata = ''
  try {
    const res = await pazarlamaAPI.otomasyonGecmis(gecmis.otomasyonId, {
      sayfa: gecmis.sayfa,
      boyut: 20
    })
    const veri = res?.data || {}
    gecmis.liste = Array.isArray(veri.content) ? veri.content : []
    gecmis.toplamSayfa = Number(veri.totalPages) || 0
  } catch (e) {
    gecmis.hata = hataMetni(e, t('pazarlama.otomasyonGecmisHata'))
    gecmis.liste = []
    gecmis.toplamSayfa = 0
  } finally {
    gecmis.yukleniyor = false
  }
}

const gecmisDialogAc = (otomasyon) => {
  gecmis.otomasyonId = otomasyon.id
  gecmis.baslik = otomasyon.ad || ''
  gecmis.sayfa = 0
  gecmis.liste = []
  gecmis.toplamSayfa = 0
  gecmis.hata = ''
  gecmis.gorunur = true
  gecmisiYukle()
}

const gecmisSayfaDegistir = (yeni) => {
  if (yeni < 0 || (gecmis.toplamSayfa && yeni >= gecmis.toplamSayfa)) return
  gecmis.sayfa = yeni
  gecmisiYukle()
}

/* ------------------------- Izinler ------------------------- */
const izinler = ref([])
const izinYukleniyor = ref(false)
const izinHata = ref('')
const izinFiltre = reactive({ q: '' })
const izinSayfa = ref(0)
const izinToplamSayfa = ref(0)
let izinZamanlayici = null

const izinKirliGuncelle = (satir) => {
  satir.kirli = satir.taslakOnay !== (satir.onay === true) || satir.taslakIys !== (satir.iysOnayi === true)
}

const izinOnayDegisti = (satir, deger) => {
  satir.taslakOnay = deger === true
  izinKirliGuncelle(satir)
}

const izinIysDegisti = (satir, deger) => {
  satir.taslakIys = deger === true
  izinKirliGuncelle(satir)
}

const izinleriYukle = async () => {
  izinYukleniyor.value = true
  izinHata.value = ''
  try {
    const params = { sayfa: izinSayfa.value, boyut: 20 }
    if (izinFiltre.q?.trim()) params.q = izinFiltre.q.trim()
    const res = await pazarlamaAPI.izinler(params)
    const veri = res?.data || {}
    const liste = Array.isArray(veri.content) ? veri.content : []
    izinler.value = liste.map((satir) => ({
      ...satir,
      taslakOnay: satir.onay === true,
      taslakIys: satir.iysOnayi === true,
      kirli: false,
      kaydediliyor: false
    }))
    izinToplamSayfa.value = Number(veri.totalPages) || 0
    izinlerYuklendi = true
  } catch (e) {
    izinHata.value = hataMetni(e, t('pazarlama.izinListeHata'))
    izinler.value = []
    izinToplamSayfa.value = 0
  } finally {
    izinYukleniyor.value = false
  }
}

const izinSayfaDegistir = (yeni) => {
  if (yeni < 0 || (izinToplamSayfa.value && yeni >= izinToplamSayfa.value)) return
  izinSayfa.value = yeni
  izinleriYukle()
}

watch(
  () => izinFiltre.q,
  () => {
    if (izinZamanlayici) clearTimeout(izinZamanlayici)
    izinZamanlayici = setTimeout(() => {
      izinSayfa.value = 0
      izinleriYukle()
    }, 350)
  }
)

const izinKaydet = async (satir) => {
  if (!yazabilir.value || satir.kaydediliyor) return
  satir.kaydediliyor = true
  try {
    const res = await pazarlamaAPI.izinGuncelle(satir.cariId, {
      onay: satir.taslakOnay === true,
      iysOnayi: satir.taslakIys === true
    })
    const veri = res?.data || {}
    satir.onay = veri.onay ?? satir.taslakOnay
    satir.iysOnayi = veri.iysOnayi ?? satir.taslakIys
    if (veri.aboneliktenCikti !== undefined) satir.aboneliktenCikti = veri.aboneliktenCikti
    satir.taslakOnay = satir.onay === true
    satir.taslakIys = satir.iysOnayi === true
    satir.kirli = false
    toastBildirim.basarili(t('pazarlama.izinKaydedildi'))
  } catch (e) {
    toastBildirim.hata(hataMetni(e, t('pazarlama.izinKaydetHata')))
  } finally {
    satir.kaydediliyor = false
  }
}

onMounted(() => {
  kampanyalariYukle()
  sablonlariYukle()
  segmentleriYukle()
})

onUnmounted(() => {
  if (izinZamanlayici) clearTimeout(izinZamanlayici)
})
</script>

<style scoped>
.pz-sayfa {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
  min-width: 0;
}
.pz-sekmeler {
  display: flex;
  gap: var(--space-1);
  border-bottom: 1px solid var(--border);
  overflow-x: auto;
}
.pz-sekme {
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
.pz-sekme:hover {
  color: var(--text-primary);
}
.pz-sekme--aktif {
  color: var(--accent-text);
  border-bottom-color: var(--accent);
  font-weight: var(--weight-semibold);
}
.pz-sekme:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.pz-panel {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  min-width: 0;
}
.pz-arac-cubugu {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: var(--space-2);
  flex-wrap: wrap;
}
.pz-hata {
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
.pz-hata span {
  flex: 1 1 200px;
  min-width: 0;
  overflow-wrap: anywhere;
}
.pz-hata-kutu {
  display: flex;
  align-items: flex-start;
  gap: var(--space-3);
  width: 100%;
  margin: 0;
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--danger-border);
  border-radius: var(--radius-md);
  background: var(--danger-soft);
  color: var(--danger-on-soft);
  font-size: var(--font-sm);
}
.pz-hata-kutu-metin {
  flex: 1;
  min-width: 0;
}
.pz-hata-kutu-metin p {
  margin: var(--space-1) 0 0;
  overflow-wrap: anywhere;
}
.pz-iskelet {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.pz-filtreler {
  display: grid;
  grid-template-columns: repeat(2, minmax(160px, 1fr)) auto;
  gap: var(--space-3);
  align-items: end;
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
}
.pz-filtreler--tek {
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
.pz-liste {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.pz-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
  min-width: 0;
}
.pz-kart-ust {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.pz-kart-baslik {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
}
.pz-kart-ad {
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.pz-etiketler {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  flex-wrap: wrap;
}
.pz-planlanan,
.pz-tarih {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  font-size: var(--font-xs);
  color: var(--text-secondary);
  font-variant-numeric: tabular-nums;
}
.pz-kart-meta {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-wrap: wrap;
  font-size: var(--font-xs);
  color: var(--text-secondary);
}
.pz-meta {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  min-width: 0;
  overflow-wrap: anywhere;
}
.pz-meta i {
  color: var(--text-muted);
}
.pz-meta--hata {
  color: var(--danger-text);
  font-weight: var(--weight-semibold);
}
.pz-kart-hata {
  margin: 0;
  padding: var(--space-2) var(--space-3);
  border: 1px solid var(--danger-border);
  border-radius: var(--radius-sm);
  background: var(--danger-soft);
  color: var(--danger-on-soft);
  font-size: var(--font-xs);
  overflow-wrap: anywhere;
}
.pz-kart-satir {
  margin: 0;
  font-size: var(--font-sm);
  color: var(--text-secondary);
  overflow-wrap: anywhere;
}
.pz-kart-metin {
  margin: 0;
  font-size: var(--font-sm);
  line-height: 1.5;
  color: var(--text-primary);
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}
.pz-kart-aksiyonlar {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
  padding-top: var(--space-2);
  border-top: 1px solid var(--border);
}
.pz-sayfalama {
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
.pz-not {
  display: flex;
  align-items: flex-start;
  gap: var(--space-3);
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--info-border);
  border-radius: var(--radius-md);
  background: var(--info-soft);
  color: var(--info-on-soft);
  font-size: var(--font-sm);
  line-height: 1.5;
}
.pz-not p {
  margin: 0;
}
.pz-not-alt {
  margin-top: var(--space-1);
  opacity: 0.9;
}
.pz-tablo-alan {
  overflow-x: auto;
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
}
.pz-tablo {
  width: 100%;
  border-collapse: collapse;
  font-size: var(--font-sm);
}
.pz-tablo th,
.pz-tablo td {
  padding: var(--space-2) var(--space-3);
  border-bottom: 1px solid var(--border);
  text-align: left;
  vertical-align: middle;
}
.pz-tablo tbody tr:last-child td {
  border-bottom: 0;
}
.pz-tablo thead th {
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  color: var(--text-muted);
  white-space: nowrap;
}
.tablo-hata {
  color: var(--danger-text);
  overflow-wrap: anywhere;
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
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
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
.detay-bolum-baslik {
  margin: var(--space-3) 0 0;
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
}
.detay-bos {
  margin: 0;
  padding: var(--space-3);
  font-size: var(--font-sm);
  color: var(--text-muted);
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
.form-not {
  margin: 0 0 var(--space-3);
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.degisken-alani {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  margin-bottom: var(--space-4);
}
.degisken-etiket {
  font-size: var(--font-xs);
  color: var(--text-secondary);
}
.degisken-liste {
  display: flex;
  gap: var(--space-2);
  flex-wrap: wrap;
}
.degisken-cihaz {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  min-height: var(--dokunma-hedef);
  padding: var(--space-1) var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: var(--bg-secondary);
  color: var(--text-primary);
  font-size: var(--font-xs);
  cursor: pointer;
  transition: border-color var(--dur-fast) ease, background-color var(--dur-fast) ease;
}
.degisken-cihaz:hover {
  border-color: var(--accent-border);
  background: var(--accent-soft);
}
.degisken-cihaz:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.degisken-cihaz code {
  font-weight: var(--weight-semibold);
  color: var(--accent-text);
}
.onay-alani {
  display: flex;
  align-items: flex-start;
  gap: var(--space-2);
  margin-bottom: var(--space-4);
}
.onay-alani--orta {
  align-items: center;
  margin-bottom: 0;
  min-height: var(--dokunma-hedef);
}
.onay-etiket {
  font-size: var(--font-sm);
  font-weight: var(--weight-medium);
  color: var(--text-primary);
  line-height: 1.4;
  cursor: pointer;
}
.alan-hata {
  margin: 0;
  font-size: var(--font-xs);
  color: var(--danger-text);
}
.alicilar-ust {
  display: flex;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.alici-tur-sec {
  min-width: 180px;
}
.onay-mesaj {
  margin: 0;
  font-size: var(--font-sm);
  line-height: 1.5;
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
@media (max-width: 768px) {
  .pz-filtreler {
    grid-template-columns: 1fr;
  }
  .pz-filtreler .filtre-alan--temizle {
    justify-self: start;
  }
}
@media (max-width: 560px) {
  .form-iki-kolon,
  .detay-grid {
    grid-template-columns: 1fr;
  }
  .pz-kart-aksiyonlar :deep(.p-button) {
    min-height: var(--dokunma-hedef);
  }
}
@media (prefers-reduced-motion: reduce) {
  .pz-sekme,
  .degisken-cihaz {
    transition: none;
  }
}
</style>
