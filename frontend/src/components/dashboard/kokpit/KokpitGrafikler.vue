<template>
  <section
    class="kokpit-grafikler"
    data-test="kokpit-grafikler"
    :aria-busy="yukleniyor && !veriVar ? 'true' : undefined"
  >
    <!-- Satış Kategorileri (4) + Aylık Gelir/Gider (8) -->
    <PanelKart
      class="grafik-kart grafik-kart--4"
      :baslik="donemliBaslik('dashboard.kokpitSatisKategorileri')"
      ikon="pi pi-chart-pie"
      :heading-level="3"
      baslik-cok-satir
      data-test="grafik-kategori-karti"
    >
      <template #ust>
        <span
          v-if="kategoriDilimleri.length > 0"
          class="grafik-ust-ozet"
          :title="enBuyukKategori?.etiket"
        >
          {{ enBuyukKategori?.etiket }} · {{ bicimPay(enBuyukKategori?.pay) }}
        </span>
      </template>
      <Skeleton
        v-if="yukleniyor && !veriVar"
        class="grafik-iskelet"
        aria-hidden="true"
      />
      <p
        v-else-if="hata && !veriVar"
        class="grafik-mesaj grafik-mesaj--hata"
        role="alert"
        data-test="grafik-kategori-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ t('dashboard.kokpitGrafikHata') }}</span>
        <Button
          type="button"
          variant="outline"
          size="sm"
          class="grafik-yenile no-print"
          @click="emit('yenile')"
        >
          {{ t('dashboard.kokpitGrafikYenile') }}
        </Button>
      </p>
      <p
        v-else-if="kategoriDilimleri.length === 0"
        class="grafik-mesaj"
        data-test="grafik-kategori-bos"
      >
        <i
          class="pi pi-chart-pie"
          aria-hidden="true"
        />
        <span>{{ t('dashboard.kokpitGrafikBos') }}</span>
      </p>
      <div
        v-else
        class="kategori-donut"
      >
        <DonutHalka
          :dilimler="kategoriDilimleri"
          deger-bicimi="para"
          :para-birimi="paraBirimi"
          :merkez-etiket="t('dashboard.kokpitSatisKategorileriToplam')"
          :bos-metin="t('dashboard.kokpitGrafikBos')"
          data-test="satis-kategorileri-donut"
        />
      </div>
    </PanelKart>

    <PanelKart
      class="grafik-kart grafik-kart--8"
      :baslik="gelirGiderBaslik"
      ikon="pi pi-chart-bar"
      :heading-level="3"
      baslik-cok-satir
      data-test="grafik-gelir-gider-karti"
    >
      <template #ust>
        <span
          v-if="gelirGiderVar"
          class="grafik-ust-ozet"
        >
          {{ t('dashboard.kokpitNakitNet') }}:
          <strong class="gizli-veri">{{ formatPara(toplamGelir - toplamGider, paraBirimi) }}</strong>
        </span>
      </template>
      <Skeleton
        v-if="yukleniyor && !veriVar"
        class="grafik-iskelet"
        aria-hidden="true"
      />
      <p
        v-else-if="hata && !veriVar"
        class="grafik-mesaj grafik-mesaj--hata"
        role="alert"
        data-test="grafik-gelir-gider-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ t('dashboard.kokpitGrafikHata') }}</span>
        <Button
          type="button"
          variant="outline"
          size="sm"
          class="grafik-yenile no-print"
          @click="emit('yenile')"
        >
          {{ t('dashboard.kokpitGrafikYenile') }}
        </Button>
      </p>
      <p
        v-else-if="!gelirGiderVar"
        class="grafik-mesaj"
        data-test="grafik-gelir-gider-bos"
      >
        <i
          class="pi pi-chart-bar"
          aria-hidden="true"
        />
        <span>{{ t('dashboard.kokpitGrafikBos') }}</span>
      </p>
      <div
        v-else
        class="gelir-gider-grafik"
      >
        <BuyukGrafik
          tip="bar"
          :etiketler="ayEtiketleri"
          :seriler="gelirGiderSerileri"
          :yukseklik="grafikYukseklik"
          :y-tik-sayisi="4"
          :para-birimi="paraBirimi"
          :aria-label="t('dashboard.kokpitAylikGelirGider')"
          data-test="gelir-gider-grafik"
        />
        <div class="grafik-toplam">
          <span>
            {{ t('dashboard.kokpitGelirTahsilat') }}:
            <strong class="gizli-veri">{{ formatPara(toplamGelir, paraBirimi) }}</strong>
          </span>
          <span>
            {{ t('dashboard.kokpitGiderOdeme') }}:
            <strong class="gizli-veri">{{ formatPara(toplamGider, paraBirimi) }}</strong>
          </span>
        </div>
      </div>
    </PanelKart>

    <!-- Son 30 Gün Satış Trendi (8) + Ödeme Yöntemi Dağılımı (4) -->
    <PanelKart
      class="grafik-kart grafik-kart--8"
      :baslik="t('dashboard.kokpitGunlukSatisTrendi')"
      ikon="pi pi-chart-line"
      :heading-level="3"
      baslik-cok-satir
      data-test="grafik-trend-karti"
    >
      <Skeleton
        v-if="yukleniyor && !veriVar"
        class="grafik-iskelet"
        aria-hidden="true"
      />
      <p
        v-else-if="hata && !veriVar"
        class="grafik-mesaj grafik-mesaj--hata"
        role="alert"
        data-test="grafik-trend-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ t('dashboard.kokpitGrafikHata') }}</span>
        <Button
          type="button"
          variant="outline"
          size="sm"
          class="grafik-yenile no-print"
          @click="emit('yenile')"
        >
          {{ t('dashboard.kokpitGrafikYenile') }}
        </Button>
      </p>
      <p
        v-else-if="!trendVar"
        class="grafik-mesaj"
        data-test="grafik-trend-bos"
      >
        <i
          class="pi pi-chart-line"
          aria-hidden="true"
        />
        <span>{{ t('dashboard.kokpitGrafikBos') }}</span>
      </p>
      <div
        v-else
        class="trend-grafik"
      >
        <BuyukGrafik
          tip="bar"
          :etiketler="trendEtiketleri"
          :tam-etiketler="trendTamEtiketleri"
          :aciklamalar="trendAciklamalari"
          :seriler="trendSerileri"
          :yukseklik="grafikYukseklik"
          :y-tik-sayisi="4"
          :y-etiket-genisligi="56"
          :para-birimi="paraBirimi"
          :etiket-adimi="mobil ? 10 : 0"
          :aria-label="trendAriaOzeti"
          data-test="gunluk-satis-trendi-grafik"
        />
        <div class="grafik-toplam">
          <span>
            {{ t('dashboard.kokpitTrendToplam') }}:
            <strong class="gizli-veri">{{ formatPara(trendToplam, paraBirimi) }}</strong>
          </span>
          <span>
            {{ t('dashboard.kokpitTrendGunlukOrtalama') }}:
            <strong class="gizli-veri">{{ formatPara(trendOrtalama, paraBirimi) }}</strong>
          </span>
          <span>
            {{ t('dashboard.kokpitTrendSatisGun') }}:
            <strong class="gizli-veri">{{ trendSatisGunSayisi }}/{{ trendGunSayisi }}</strong>
          </span>
          <span v-if="trendEnYuksekGun">
            {{ t('dashboard.kokpitTrendEnYuksekGun') }}:
            <strong class="gizli-veri">{{ trendEnYuksekGun.etiket }} · {{ formatPara(trendEnYuksekGun.tutar, paraBirimi) }}</strong>
          </span>
        </div>
      </div>
    </PanelKart>

    <!-- Kategori Kârlılığı (4 kolon: 6 kategoriye kadar ciro/kâr karşılaştırması) -->
    <PanelKart
      class="grafik-kart grafik-kart--4 grafik-kart--karlilik"
      :baslik="donemliBaslik('dashboard.kokpitKategoriKarliligi')"
      ikon="pi pi-percentage"
      :heading-level="3"
      baslik-cok-satir
      data-test="grafik-kategori-karlilik-karti"
    >
      <template #ust>
        <span
          v-if="karGorebilir && karlilikKalemleri.length > 0"
          class="grafik-ust-ozet"
        >
          {{ t('dashboard.kokpitKarlilikToplamCiro') }}:
          <strong class="gizli-veri">{{ formatPara(karlilikToplamCiro, paraBirimi) }}</strong>
        </span>
      </template>
      <Skeleton
        v-if="yukleniyor && !veriVar"
        class="grafik-iskelet"
        aria-hidden="true"
      />
      <p
        v-else-if="hata && !veriVar"
        class="grafik-mesaj grafik-mesaj--hata"
        role="alert"
        data-test="grafik-kategori-karlilik-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ t('dashboard.kokpitGrafikHata') }}</span>
        <Button
          type="button"
          variant="outline"
          size="sm"
          class="grafik-yenile no-print"
          @click="emit('yenile')"
        >
          {{ t('dashboard.kokpitGrafikYenile') }}
        </Button>
      </p>
      <p
        v-else-if="!karGorebilir || karlilikKalemleri.length === 0"
        class="grafik-mesaj"
        data-test="grafik-kategori-karlilik-bos"
      >
        <i
          class="pi pi-percentage"
          aria-hidden="true"
        />
        <span>{{ karGorebilir ? t('dashboard.kokpitGrafikBos') : t('dashboard.kokpitKarMarjYetkisiz') }}</span>
      </p>
      <div
        v-else
        class="karlilik-liste"
        data-test="kategori-karliligi-liste"
      >
        <div
          class="karlilik-lejant"
          aria-hidden="true"
        >
          <span>
            <i class="karlilik-nokta karlilik-nokta--ciro" />
            {{ t('dashboard.kokpitKarMarjCiro') }}
          </span>
          <span>
            <i class="karlilik-nokta karlilik-nokta--kar" />
            {{ t('dashboard.kokpitKarMarjKar') }}
          </span>
        </div>
        <ol
          class="karlilik-satirlar"
          role="list"
          :aria-label="t('dashboard.kokpitKategoriKarliligiAria')"
        >
          <li
            v-for="kalem in karlilikKalemleri"
            :key="kalem.anahtar"
            class="karlilik-satir"
          >
            <router-link
              class="karlilik-satir-link"
              :to="karlilikHedefi(kalem)"
              data-test="kategori-karliligi-satir"
            >
              <div class="karlilik-ust">
                <span class="karlilik-kategori">{{ kalem.kategori }}</span>
                <Badge
                  variant="secondary"
                  class="karlilik-marj"
                  :class="{ 'karlilik-marj--negatif': kalem.kar < 0 }"
                >
                  {{ kalem.marjMetni }}
                </Badge>
              </div>
              <div
                class="karlilik-barlar"
                aria-hidden="true"
              >
                <span class="karlilik-iz">
                  <span
                    class="karlilik-dolgu karlilik-dolgu--ciro"
                    :style="{ '--bar-oran': kalem.ciroOrani }"
                  />
                </span>
                <span
                  class="karlilik-iz karlilik-iz--kar"
                  :class="{ 'karlilik-iz--negatif': kalem.kar < 0 }"
                >
                  <span
                    class="karlilik-dolgu"
                    :class="kalem.kar < 0 ? 'karlilik-dolgu--negatif' : 'karlilik-dolgu--kar'"
                    :style="{ '--bar-oran': kalem.karOrani }"
                  />
                </span>
              </div>
              <div class="karlilik-alt">
                <span>
                  {{ t('dashboard.kokpitKarMarjCiro') }}:
                  <strong class="gizli-veri">{{ formatPara(kalem.ciro, paraBirimi) }}</strong>
                </span>
                <span>
                  {{ t('dashboard.kokpitKarMarjKar') }}:
                  <strong
                    class="gizli-veri"
                    :class="{ 'karlilik-negatif': kalem.kar < 0 }"
                  >{{ formatPara(kalem.kar, paraBirimi) }}</strong>
                </span>
              </div>
            </router-link>
          </li>
        </ol>
      </div>
    </PanelKart>

    <!-- İkincil kartlar: varsayılan gizli; "Tüm grafikler" düğmesiyle açılır. -->
    <template v-if="tumGrafiklerAcik">
      <PanelKart
        class="grafik-kart grafik-kart--4"
        :baslik="donemliBaslik('dashboard.kokpitOdemeYontemiDagilimi')"
        ikon="pi pi-credit-card"
        :heading-level="3"
        baslik-cok-satir
        data-test="grafik-odeme-karti"
      >
        <template #ust>
          <span
            v-if="odemeDilimleri.length > 0"
            class="grafik-ust-ozet"
            :title="enBuyukYontem?.etiket"
          >
            {{ enBuyukYontem?.etiket }} · {{ bicimPay(enBuyukYontem?.pay) }}
          </span>
        </template>
        <Skeleton
          v-if="yukleniyor && !veriVar"
          class="grafik-iskelet"
          aria-hidden="true"
        />
        <p
          v-else-if="hata && !veriVar"
          class="grafik-mesaj grafik-mesaj--hata"
          role="alert"
          data-test="grafik-odeme-hata"
        >
          <i
            class="pi pi-exclamation-triangle"
            aria-hidden="true"
          />
          <span>{{ t('dashboard.kokpitGrafikHata') }}</span>
          <Button
            type="button"
            variant="outline"
            size="sm"
            class="grafik-yenile no-print"
            @click="emit('yenile')"
          >
            {{ t('dashboard.kokpitGrafikYenile') }}
          </Button>
        </p>
        <p
          v-else-if="odemeDilimleri.length === 0"
          class="grafik-mesaj"
          data-test="grafik-odeme-bos"
        >
          <i
            class="pi pi-credit-card"
            aria-hidden="true"
          />
          <span>{{ t('dashboard.kokpitGrafikBos') }}</span>
        </p>
        <div
          v-else
          class="kategori-donut"
        >
          <DonutHalka
            :dilimler="odemeDilimleri"
            deger-bicimi="para"
            :para-birimi="paraBirimi"
            :merkez-etiket="t('dashboard.kokpitOdemeYontemiToplam')"
            :bos-metin="t('dashboard.kokpitGrafikBos')"
            data-test="odeme-yontemi-donut"
          />
        </div>
      </PanelKart>

      <!-- En Çok Satan Ürünler (8) + Kasa/Banka (4) -->
      <PanelKart
        class="grafik-kart grafik-kart--8"
        :baslik="donemliBaslik('dashboard.kokpitEnCokSatanlar')"
        ikon="pi pi-trophy"
        :heading-level="3"
        baslik-cok-satir
        data-test="grafik-en-cok-satan-karti"
      >
        <template #ust>
          <span
            v-if="enCokSatanlar.length > 0"
            class="grafik-ust-ozet"
          >
            <strong>{{ toplamSatisMiktari }}</strong> {{ t('dashboard.kokpitAdet') }}
          </span>
        </template>
        <Skeleton
          v-if="yukleniyor && !veriVar"
          class="grafik-iskelet"
          aria-hidden="true"
        />
        <p
          v-else-if="hata && !veriVar"
          class="grafik-mesaj grafik-mesaj--hata"
          role="alert"
          data-test="grafik-en-cok-satan-hata"
        >
          <i
            class="pi pi-exclamation-triangle"
            aria-hidden="true"
          />
          <span>{{ t('dashboard.kokpitGrafikHata') }}</span>
          <Button
            type="button"
            variant="outline"
            size="sm"
            class="grafik-yenile no-print"
            @click="emit('yenile')"
          >
            {{ t('dashboard.kokpitGrafikYenile') }}
          </Button>
        </p>
        <p
          v-else-if="enCokSatanlar.length === 0"
          class="grafik-mesaj"
          data-test="grafik-en-cok-satan-bos"
        >
          <i
            class="pi pi-trophy"
            aria-hidden="true"
          />
          <span>{{ t('dashboard.kokpitGrafikBos') }}</span>
        </p>
        <YatayBarGrafik
          v-else
          :ogeler="enCokSatanlar"
          :birim-etiketi="t('dashboard.kokpitAdet')"
          :limit="6"
          :bos-metin="t('dashboard.kokpitGrafikBos')"
          :aria-label="t('dashboard.kokpitEnCokSatanlar')"
          data-test="en-cok-satanlar-grafik"
        />
      </PanelKart>

      <PanelKart
        class="grafik-kart grafik-kart--4"
        :baslik="guncelBaslik('dashboard.kokpitKasaBanka')"
        ikon="pi pi-wallet"
        :heading-level="3"
        baslik-cok-satir
        data-test="grafik-kasa-banka-karti"
      >
        <template #ust>
          <span
            v-if="kasaBankaOzet"
            class="grafik-ust-ozet"
          >
            {{ kasaBankaOzet }}
          </span>
        </template>
        <Skeleton
          v-if="yukleniyor && !veriVar"
          class="grafik-iskelet"
          aria-hidden="true"
        />
        <p
          v-else-if="hata && !veriVar"
          class="grafik-mesaj grafik-mesaj--hata"
          role="alert"
          data-test="grafik-kasa-banka-hata"
        >
          <i
            class="pi pi-exclamation-triangle"
            aria-hidden="true"
          />
          <span>{{ t('dashboard.kokpitGrafikHata') }}</span>
          <Button
            type="button"
            variant="outline"
            size="sm"
            class="grafik-yenile no-print"
            @click="emit('yenile')"
          >
            {{ t('dashboard.kokpitGrafikYenile') }}
          </Button>
        </p>
        <p
          v-else-if="kasaBankaDilimleri.length === 0"
          class="grafik-mesaj"
          data-test="grafik-kasa-banka-bos"
        >
          <i
            class="pi pi-wallet"
            aria-hidden="true"
          />
          <span>{{ t('dashboard.kokpitGrafikBos') }}</span>
        </p>
        <div
          v-else
          class="kategori-donut"
        >
          <DonutHalka
            :dilimler="kasaBankaDilimleri"
            deger-bicimi="para"
            :para-birimi="paraBirimi"
            :merkez-etiket="t('dashboard.kokpitSatisKategorileriToplam')"
            :bos-metin="t('dashboard.kokpitGrafikBos')"
            data-test="kasa-banka-donut"
          />
        </div>
      </PanelKart>
    </template>

    <template v-if="tumGrafiklerAcik">
      <!-- Son satır: Stok Değeri + (varsa) Hedef Gerçekleşme + (varsa) Bütçe/Gerçekleşen -->
      <PanelKart
        class="grafik-kart grafik-kart--8"
        :baslik="guncelBaslik('dashboard.kokpitStokDegeri')"
        ikon="pi pi-box"
        :heading-level="3"
        baslik-cok-satir
        data-test="grafik-stok-karti"
      >
        <template #ust>
          <span
            v-if="stokToplam > 0"
            class="grafik-ust-ozet"
          >
            <strong class="gizli-veri">{{ formatPara(stokToplam, paraBirimi) }}</strong>
          </span>
          <Badge
            v-if="stokKritikAdet > 0"
            variant="outline"
            class="grafik-rozet grafik-rozet--uyari"
          >
            {{ t('dashboard.kokpitKritikKalem', { n: stokKritikAdet }) }}
          </Badge>
        </template>
        <Skeleton
          v-if="yukleniyor && !veriVar"
          class="grafik-iskelet"
          aria-hidden="true"
        />
        <p
          v-else-if="hata && !veriVar"
          class="grafik-mesaj grafik-mesaj--hata"
          role="alert"
          data-test="grafik-stok-hata"
        >
          <i
            class="pi pi-exclamation-triangle"
            aria-hidden="true"
          />
          <span>{{ t('dashboard.kokpitGrafikHata') }}</span>
          <Button
            type="button"
            variant="outline"
            size="sm"
            class="grafik-yenile no-print"
            @click="emit('yenile')"
          >
            {{ t('dashboard.kokpitGrafikYenile') }}
          </Button>
        </p>
        <p
          v-else-if="stokKategorileri.length === 0"
          class="grafik-mesaj"
          data-test="grafik-stok-bos"
        >
          <i
            class="pi pi-box"
            aria-hidden="true"
          />
          <span>{{ t('dashboard.kokpitGrafikBos') }}</span>
        </p>
        <YatayBarGrafik
          v-else
          :ogeler="stokKategorileri"
          deger-bicimi="para"
          :para-birimi="paraBirimi"
          :limit="6"
          :bos-metin="t('dashboard.kokpitGrafikBos')"
          :aria-label="t('dashboard.kokpitStokDegeri')"
          data-test="stok-deger-grafik"
        />
      </PanelKart>

      <PanelKart
        v-if="hedefVar"
        :class="['grafik-kart', `grafik-kart--${hedefButceSpan}`]"
        :baslik="buAyBaslik('dashboard.kokpitHedefGerceklesme')"
        ikon="pi pi-percentage"
        :heading-level="3"
        baslik-cok-satir
        data-test="grafik-hedef-karti"
      >
        <Skeleton
          v-if="yukleniyor && !veriVar"
          class="grafik-iskelet"
          aria-hidden="true"
        />
        <div
          v-else
          class="hedef-gaugeler"
        >
          <GaugeHalka
            v-if="hedefCiro > 0"
            :yuzde="ciroYuzde"
            :etiket="t('dashboard.kokpitKarMarjCiro')"
            :deger-metni="formatPara(hedef?.gerceklesen, paraBirimi)"
            :hedef-metni="`/ ${formatPara(hedef?.ciro, paraBirimi)}`"
            ton="vurgu"
            data-test="hedef-ciro-gauge"
          />
          <GaugeHalka
            v-if="hedefKar > 0"
            :yuzde="karYuzde"
            :etiket="t('dashboard.kokpitKarMarjKar')"
            :deger-metni="formatPara(hedef?.kar, paraBirimi)"
            :hedef-metni="`/ ${formatPara(hedef?.hedefKar, paraBirimi)}`"
            ton="bilgi"
            data-test="hedef-kar-gauge"
          />
        </div>
      </PanelKart>

      <PanelKart
        v-if="butceVar"
        :class="['grafik-kart', `grafik-kart--${hedefButceSpan}`]"
        :baslik="guncelBaslik('dashboard.kokpitButceGerceklesen')"
        ikon="pi pi-chart-bar"
        :heading-level="3"
        baslik-cok-satir
        data-test="grafik-butce-karti"
      >
        <Skeleton
          v-if="yukleniyor && !veriVar"
          class="grafik-iskelet"
          aria-hidden="true"
        />
        <div
          v-else
          class="butce-liste"
        >
          <div
            v-for="kalem in butceKalemleri"
            :key="kalem.anahtar"
            class="butce-satir"
          >
            <div class="butce-ust">
              <span class="butce-kategori">{{ kalem.kategori }}</span>
              <span class="butce-deger gizli-veri">{{ formatPara(kalem.gerceklesen, paraBirimi) }} / {{ formatPara(kalem.butce, paraBirimi) }}</span>
            </div>
            <Progress
              :model-value="Math.min(100, Math.max(0, kalem.oran))"
              :max="100"
              class="butce-iz"
              :class="{ 'butce-iz--asiri': kalem.oran > 100 }"
              :aria-label="`${kalem.kategori}: ${kalem.oranMetni}`"
            />
          </div>
        </div>
      </PanelKart>
    </template>

    <Button
      type="button"
      variant="outline"
      size="sm"
      class="grafik-tumu no-print"
      data-test="kokpit-tum-grafikler"
      :aria-expanded="tumGrafiklerAcik"
      @click="tumGrafiklerAcik = !tumGrafiklerAcik"
    >
      <template v-if="tumGrafiklerAcik">
        {{ t('dashboard.kokpitDahaAzGrafik') }}
      </template>
      <template v-else>
        {{ t('dashboard.kokpitTumGrafikler', { n: ekstraKartSayisi }) }}
      </template>
      <i
        class="pi"
        :class="tumGrafiklerAcik ? 'pi-angle-up' : 'pi-angle-down'"
        aria-hidden="true"
      />
    </Button>
  </section>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Progress } from '@/components/ui/progress'
import { Skeleton } from '@/components/ui/skeleton'
import PanelKart from '../../PanelKart.vue'
import DonutHalka from './DonutHalka.vue'
import BuyukGrafik from './BuyukGrafik.vue'
import YatayBarGrafik from './YatayBarGrafik.vue'
import GaugeHalka from './GaugeHalka.vue'
import { formatPara, formatGunAy } from '../../../utils/format.js'
import { useMobilEkran } from '../../../composables/useMobilEkran.js'

const props = defineProps({
  grafikler: { type: Object, default: null },
  yukleniyor: { type: Boolean, default: false },
  hata: { type: String, default: null },
  paraBirimi: { type: String, default: 'TRY' },
  /** Kâr/marj içeren grafikler yalnız yetkili rollerde (ADMIN/MUHASEBE) gösterilir. */
  karGorebilir: { type: Boolean, default: true },
  /** Seçili dönem kodu (ör. BU_AY) — döneme bağlı kartların etiketi için. */
  donemKodu: { type: String, default: 'BU_AY' },
  /** Seçili dönemin yerelleştirilmiş etiketi (ör. "Bu Ay"); boşsa başlığa eklenmez. */
  donemEtiketi: { type: String, default: '' }
})

const emit = defineEmits(['yenile'])

const { t, te, locale } = useI18n()
const mobil = useMobilEkran('(max-width: 900px)')

// "Tüm grafikler" arkasındaki ikincil kartlar varsayılan kapalıdır.
const tumGrafiklerAcik = ref(false)

/** Döneme bağlı kart başlığı: "Kategori Kârlılığı · Geçen Ay". */
const donemliBaslik = (anahtar) => {
  const temel = t(anahtar)
  return props.donemEtiketi ? `${temel} · ${props.donemEtiketi}` : temel
}
/** Rolling/snapshot kartlar: dönemden bağımsız sabit etiket ("Güncel"). */
const guncelBaslik = (anahtar) => `${t(anahtar)} · ${t('dashboard.kokpitGrafikGuncel')}`
/** Bu ay hedefine bağlı kart. */
const buAyBaslik = (anahtar) => `${t(anahtar)} · ${t('dashboard.donemBuAy')}`
const gelirGiderBaslik = computed(() => `${t('dashboard.kokpitAylikGelirGider')} · ${t('dashboard.kokpitGrafikSon12Ay')}`)

const KATEGORI_TONLARI = ['ana', 'bilgi', 'mor', 'uyari', 'olumlu', 'notr']
const EN_FAZLA_KATEGORI = 6

const veriVar = computed(() => !!props.grafikler)
const veri = computed(() => props.grafikler || {})

const sayi = (deger) => {
  const n = Number(deger)
  return Number.isFinite(n) && n > 0 ? n : 0
}

/** Negatif değerleri (ör. zarar) koruyan sayı çözümleme. */
const sayiHam = (deger) => {
  if (deger === null || deger === undefined || deger === '') return 0
  const n = Number(deger)
  return Number.isFinite(n) ? n : 0
}

const bicimPay = (pay) => {
  const sayisal = Number(pay)
  if (!Number.isFinite(sayisal)) return '%0'
  return `%${sayisal.toLocaleString('tr-TR', { maximumFractionDigits: 1 })}`
}

// --- Satış kategorileri -------------------------------------------------------
const kategoriler = computed(() => {
  const liste = Array.isArray(veri.value.kategoriSatislari) ? veri.value.kategoriSatislari : []
  return liste
    .map((kalem, index) => ({
      etiket: kalem?.kategori || `#${index + 1}`,
      deger: sayi(kalem?.tutar)
    }))
    .filter((kalem) => kalem.deger > 0)
    .sort((a, b) => b.deger - a.deger)
})

const kategoriToplami = computed(() => kategoriler.value.reduce((acc, kalem) => acc + kalem.deger, 0))

const kategoriDilimleri = computed(() => {
  const liste = kategoriler.value
  if (liste.length === 0) return []
  if (liste.length <= EN_FAZLA_KATEGORI) {
    return liste.map((kalem, index) => ({
      anahtar: `kategori-${index}`,
      etiket: kalem.etiket,
      deger: kalem.deger,
      ton: KATEGORI_TONLARI[index % KATEGORI_TONLARI.length]
    }))
  }
  const ilk = liste.slice(0, EN_FAZLA_KATEGORI - 1).map((kalem, index) => ({
    anahtar: `kategori-${index}`,
    etiket: kalem.etiket,
    deger: kalem.deger,
    ton: KATEGORI_TONLARI[index % KATEGORI_TONLARI.length]
  }))
  const diger = liste.slice(EN_FAZLA_KATEGORI - 1).reduce((acc, kalem) => acc + kalem.deger, 0)
  return [
    ...ilk,
    {
      anahtar: 'diger',
      etiket: t('dashboard.kokpitDiger'),
      deger: diger,
      ton: KATEGORI_TONLARI[KATEGORI_TONLARI.length - 1]
    }
  ]
})

const enBuyukKategori = computed(() => {
  const ilk = kategoriDilimleri.value[0]
  if (!ilk || kategoriToplami.value <= 0) return null
  return { etiket: ilk.etiket, pay: (ilk.deger / kategoriToplami.value) * 100 }
})

// --- Aylık gelir / gider ------------------------------------------------------
const ayEtiketi = (ay) => {
  const [yil, ayNo] = String(ay || '').split('-').map(Number)
  if (!yil || !ayNo) return ay || ''
  return new Date(yil, ayNo - 1, 1).toLocaleDateString(locale.value || 'tr-TR', { month: 'short' })
}

const aylik = computed(() => {
  const liste = Array.isArray(veri.value.aylikGelirGider) ? veri.value.aylikGelirGider : []
  return [...liste].sort((a, b) => String(a?.ay || '').localeCompare(String(b?.ay || '')))
})

const ayEtiketleri = computed(() => aylik.value.map((satir) => ayEtiketi(satir?.ay)))
const gelirSerisi = computed(() => aylik.value.map((satir) => Number(satir?.gelir) || 0))
const giderSerisi = computed(() => aylik.value.map((satir) => Number(satir?.gider) || 0))
const gelirGiderVar = computed(() =>
  aylik.value.length > 0 &&
  (gelirSerisi.value.some((deger) => deger > 0) || giderSerisi.value.some((deger) => deger > 0))
)
// Gelir = tahsilat, Gider = odeme; ciro (fatura) ile karismamasi icin seri adlari acik.
const gelirGiderSerileri = computed(() => [
  { ad: t('dashboard.kokpitGelirTahsilat'), degerler: gelirSerisi.value, renk: 'var(--accent)' },
  { ad: t('dashboard.kokpitGiderOdeme'), degerler: giderSerisi.value, renk: 'var(--danger)' }
])
const toplamGelir = computed(() => gelirSerisi.value.reduce((acc, deger) => acc + deger, 0))
const toplamGider = computed(() => giderSerisi.value.reduce((acc, deger) => acc + deger, 0))

// --- En çok satan ürünler -----------------------------------------------------
const enCokSatanlar = computed(() => {
  const liste = Array.isArray(veri.value.enCokSatanlar) ? veri.value.enCokSatanlar : []
  return liste
    .map((urun, index) => ({
      anahtar: urun?.stokKodu || `urun-${index}`,
      etiket: urun?.stokAd || `#${index + 1}`,
      altEtiket: urun?.stokKodu || '',
      deger: sayi(urun?.satisMiktari)
    }))
    .filter((urun) => urun.deger > 0)
})
const toplamSatisMiktari = computed(() => enCokSatanlar.value.reduce((acc, urun) => acc + urun.deger, 0))

// --- Kasa / Banka -------------------------------------------------------------
const kasaBanka = computed(() => veri.value.kasaBanka || null)
const kasaBankaDilimleri = computed(() => {
  const kb = kasaBanka.value
  if (!kb) return []
  return [
    { anahtar: 'kasa', etiket: t('dashboard.kokpitNakitKasa'), deger: sayi(kb.kasa), ton: 'ana' },
    // Banka notr tondur; gelir/gider semantiginden (accent/danger) ayrisir.
    { anahtar: 'banka', etiket: t('dashboard.kokpitNakitBanka'), deger: sayi(kb.banka), ton: 'notr' }
  ].filter((dilim) => dilim.deger > 0)
})
const kasaBankaToplam = computed(() => kasaBankaDilimleri.value.reduce((acc, dilim) => acc + dilim.deger, 0))
const kasaBankaOzet = computed(() => {
  if (kasaBankaToplam.value <= 0) return ''
  const kasa = kasaBankaDilimleri.value.find((dilim) => dilim.anahtar === 'kasa')
  if (!kasa) return ''
  return `${t('dashboard.kokpitNakitKasa')} ${bicimPay((kasa.deger / kasaBankaToplam.value) * 100)}`
})

// --- Son 30 gün satış trendi --------------------------------------------------
const trendGunleri = computed(() => {
  const liste = Array.isArray(veri.value.gunlukSatisTrendi) ? veri.value.gunlukSatisTrendi : []
  return liste
    .map((gun, index) => ({
      tarih: String(gun?.tarih || ''),
      tutar: sayiHam(gun?.tutar),
      adet: sayiHam(gun?.adet),
      sira: index
    }))
    .sort((a, b) => {
      if (a.tarih && b.tarih) return a.tarih.localeCompare(b.tarih)
      return a.sira - b.sira
    })
})
const trendVar = computed(() => (
  trendGunleri.value.length > 0 && trendGunleri.value.some((gun) => gun.tutar > 0)
))
const trendEtiketleri = computed(() => trendGunleri.value.map((gun) => formatGunAy(gun.tarih) || gun.tarih))
/** Tooltip icin uzun tarih ("1 Kasim 2026"); YYYY-MM-DD yerel olarak ayristirilir. */
const trendTamTarih = (tarih) => {
  const metin = String(tarih || '')
  const parca = /^(\d{4})-(\d{2})-(\d{2})/.exec(metin)
  const zaman = parca
    ? new Date(Number(parca[1]), Number(parca[2]) - 1, Number(parca[3]))
    : new Date(metin)
  if (Number.isNaN(zaman.getTime())) return metin
  const yerelKod = locale.value === 'en' ? 'en-GB' : 'tr-TR'
  return zaman.toLocaleDateString(yerelKod, { day: 'numeric', month: 'long', year: 'numeric' })
}
const trendTamEtiketleri = computed(() => trendGunleri.value.map((gun) => trendTamTarih(gun.tarih)))
const trendAciklamalari = computed(() => trendGunleri.value.map((gun) => (
  t('dashboard.kokpitTrendFaturaAdet', { n: gun.adet })
)))
const trendSerileri = computed(() => [{
  ad: t('dashboard.kokpitSatisTrendiSeri'),
  degerler: trendGunleri.value.map((gun) => gun.tutar),
  renk: 'var(--accent)'
}])
const trendToplam = computed(() => trendGunleri.value.reduce((acc, gun) => acc + gun.tutar, 0))
const trendOrtalama = computed(() => (
  trendGunleri.value.length > 0 ? trendToplam.value / trendGunleri.value.length : 0
))
const trendGunSayisi = computed(() => trendGunleri.value.length)
const trendSatisGunSayisi = computed(() => trendGunleri.value.filter((gun) => gun.tutar > 0).length)
const trendEnYuksekGun = computed(() => {
  let enYuksek = null
  for (const gun of trendGunleri.value) {
    if (gun.tutar > 0 && (!enYuksek || gun.tutar > enYuksek.tutar)) {
      enYuksek = {
        etiket: formatGunAy(gun.tarih) || gun.tarih,
        tutar: gun.tutar
      }
    }
  }
  return enYuksek
})
const trendAriaOzeti = computed(() => {
  const parcalar = [
    t('dashboard.kokpitGunlukSatisTrendiAria'),
    `${t('dashboard.kokpitTrendToplam')}: ${formatPara(trendToplam.value, props.paraBirimi)}`,
    `${t('dashboard.kokpitTrendGunlukOrtalama')}: ${formatPara(trendOrtalama.value, props.paraBirimi)}`,
    `${t('dashboard.kokpitTrendSatisGun')}: ${trendSatisGunSayisi.value}/${trendGunSayisi.value}`
  ]
  if (trendEnYuksekGun.value) {
    parcalar.push(`${t('dashboard.kokpitTrendEnYuksekGun')}: ${trendEnYuksekGun.value.etiket} · ${formatPara(trendEnYuksekGun.value.tutar, props.paraBirimi)}`)
  }
  return parcalar.join(', ')
})

// --- Kategori kârlılığı (en fazla 6 kategori; ciro azalan) --------------------
const karlilikKalemleri = computed(() => {
  const liste = Array.isArray(veri.value.kategoriKarliligi) ? veri.value.kategoriKarliligi : []
  const temiz = liste
    .map((kalem, index) => {
      const ciro = sayiHam(kalem?.ciro)
      const maliyet = sayiHam(kalem?.maliyet)
      const kar = kalem?.kar !== null && kalem?.kar !== undefined
        ? sayiHam(kalem.kar)
        : ciro - maliyet
      const marj = kalem?.marj !== null && kalem?.marj !== undefined
        ? sayiHam(kalem.marj)
        : (ciro > 0 ? (kar / ciro) * 100 : 0)
      return {
        anahtar: `${kalem?.kategori || 'kategori'}-${index}`,
        kategori: kalem?.kategori || `#${index + 1}`,
        ciro,
        maliyet,
        kar,
        marj,
        adet: sayiHam(kalem?.adet)
      }
    })
    .filter((kalem) => kalem.ciro > 0 || kalem.kar !== 0 || kalem.maliyet !== 0)
    .sort((a, b) => b.ciro - a.ciro)
    .slice(0, EN_FAZLA_KATEGORI)
  const enBuyukCiro = temiz.reduce((maks, kalem) => Math.max(maks, kalem.ciro), 0)
  // Erişilebilir ad, bağlantının görünür metninden gelir (Gıda · %40 · Ciro: … ₺ · Kâr: … ₺).
  return temiz.map((kalem) => ({
    ...kalem,
    ciroOrani: enBuyukCiro > 0 ? Number(Math.min(1, Math.max(0, kalem.ciro / enBuyukCiro)).toFixed(4)) : 0,
    karOrani: enBuyukCiro > 0 ? Number(Math.min(1, Math.max(0, kalem.kar) / enBuyukCiro).toFixed(4)) : 0,
    marjMetni: bicimPay(kalem.marj)
  }))
})
const karlilikToplamCiro = computed(() => (
  karlilikKalemleri.value.reduce((acc, kalem) => acc + Math.max(0, kalem.ciro), 0)
))

// --- Ödeme yöntemi dağılımı (son 30 gün, tutar azalan) ------------------------
const ODEME_YONTEMI_ANAHTARLARI = {
  NAKIT: 'dashboard.kokpitOdemeNakit',
  KART: 'dashboard.kokpitOdemeKart',
  HAVALE: 'dashboard.kokpitOdemeHavale',
  TAKSIT: 'dashboard.kokpitOdemeTaksit',
  VERESIYE: 'dashboard.kokpitOdemeVeresiye',
  BELIRTILMEMIS: 'dashboard.kokpitOdemeBelirtilmemis'
}

const odemeYontemiEtiketi = (yontem) => {
  const kod = String(yontem || '').trim().toUpperCase()
  const anahtar = ODEME_YONTEMI_ANAHTARLARI[kod]
  if (anahtar && te(anahtar)) return t(anahtar)
  // Bilinmeyen kodlar ham gösterilir; boş kod "Belirtilmemiş" sayılır.
  return kod || t('dashboard.kokpitOdemeBelirtilmemis')
}

const odemeDilimleri = computed(() => {
  const liste = Array.isArray(veri.value.odemeYontemiDagilimi) ? veri.value.odemeYontemiDagilimi : []
  return liste
    .map((kalem, index) => ({
      anahtar: `${kalem?.yontem || 'yontem'}-${index}`,
      etiket: odemeYontemiEtiketi(kalem?.yontem),
      deger: sayiHam(kalem?.tutar),
      adet: sayiHam(kalem?.adet)
    }))
    .filter((kalem) => kalem.deger > 0)
    .sort((a, b) => b.deger - a.deger)
    .map((kalem, index) => ({
      anahtar: kalem.anahtar,
      etiket: kalem.etiket,
      deger: kalem.deger,
      ton: KATEGORI_TONLARI[index % KATEGORI_TONLARI.length],
      altMetin: `${kalem.adet} ${t('dashboard.kokpitAdet')}`
    }))
})
const odemeToplam = computed(() => odemeDilimleri.value.reduce((acc, dilim) => acc + dilim.deger, 0))
const enBuyukYontem = computed(() => {
  const ilk = odemeDilimleri.value[0]
  if (!ilk || odemeToplam.value <= 0) return null
  return { etiket: ilk.etiket, pay: (ilk.deger / odemeToplam.value) * 100 }
})

// --- Stok değeri --------------------------------------------------------------
const stokDegeri = computed(() => veri.value.stokDegeri || null)
const stokKategorileri = computed(() => {
  const liste = Array.isArray(stokDegeri.value?.kategoriler) ? stokDegeri.value.kategoriler : []
  return liste
    .map((kalem, index) => ({
      anahtar: `stok-${index}`,
      etiket: kalem?.kategori || `#${index + 1}`,
      deger: sayi(kalem?.deger),
      ikinciEtiket: kalem?.adet !== null && kalem?.adet !== undefined
        ? `${kalem.adet} ${t('dashboard.kokpitAdet')}`
        : ''
    }))
    .filter((kalem) => kalem.deger > 0)
})
const stokToplam = computed(() => {
  const ham = Number(stokDegeri.value?.toplamDeger)
  if (Number.isFinite(ham) && ham > 0) return ham
  return stokKategorileri.value.reduce((acc, kalem) => acc + kalem.deger, 0)
})
const stokKritikAdet = computed(() => Number(stokDegeri.value?.kritikAdet) || 0)

// --- Hedef gerçekleşme (yalnız hedef tanımlıysa) -------------------------------
const hedef = computed(() => veri.value.hedef || null)
const hedefCiro = computed(() => sayi(hedef.value?.ciro))
const hedefKar = computed(() => sayi(hedef.value?.hedefKar))
const hedefVar = computed(() => hedefCiro.value > 0 || hedefKar.value > 0)
const ciroYuzde = computed(() => (
  hedefCiro.value > 0 ? (Number(hedef.value?.gerceklesen) || 0) / hedefCiro.value * 100 : 0
))
const karYuzde = computed(() => (
  hedefKar.value > 0 ? (Number(hedef.value?.kar) || 0) / hedefKar.value * 100 : 0
))

// --- Bütçe / gerçekleşen (doluysa) --------------------------------------------
const butceKalemleri = computed(() => {
  const liste = Array.isArray(veri.value.butceGerceklesen) ? veri.value.butceGerceklesen : []
  return liste
    .map((kalem, index) => {
      const butce = Number(kalem?.butce) || 0
      const gerceklesen = Number(kalem?.gerceklesen) || 0
      const oran = butce > 0 ? (gerceklesen / butce) * 100 : (gerceklesen > 0 ? 100 : 0)
      return {
        anahtar: `butce-${index}`,
        kategori: kalem?.kategori || `#${index + 1}`,
        butce,
        gerceklesen,
        oran,
        oranOrani: Math.min(1, Math.max(0, oran / 100)),
        oranMetni: `%${oran.toLocaleString('tr-TR', { maximumFractionDigits: 1 })}`
      }
    })
    .filter((kalem) => kalem.butce > 0 || kalem.gerceklesen > 0)
})
const butceVar = computed(() => butceKalemleri.value.length > 0)

// "Tüm grafikler" arkasındaki kart sayısı: ödeme, en çok satanlar, kasa/banka, stok
// + varsa hedef ve bütçe.
const ekstraKartSayisi = computed(
  () => 4 + (hedefVar.value ? 1 : 0) + (butceVar.value ? 1 : 0)
)

// Hedef ve bütçe kartları birlikteyse yarımşar (6+6), tek kaldıysa tam satır (12).
const hedefButceSpan = computed(() => (hedefVar.value && butceVar.value ? 6 : 12))

// Kategori kârlılığı satırı kategori detayına götürür.
const karlilikHedefi = (kalem) => ({
  path: '/raporlar/karlilik-analizi',
  query: { kategori: kalem.kategori }
})

const grafikYukseklik = computed(() => (mobil.value ? 172 : 176))
</script>

<style scoped>
.kokpit-grafikler {
  display: grid;
  grid-template-columns: repeat(12, minmax(0, 1fr));
  align-items: stretch;
  gap: var(--space-5);
  min-width: 0;
}
.kokpit-grafikler > * {
  min-width: 0;
}
.grafik-kart--4 {
  grid-column: span 4;
}
.grafik-kart--4 .grafik-ust-ozet {
  max-width: 132px;
}
/* Kategori Karliligi (4 kolon): baslik ve toplam ozet ayni satira sigmaz.
   Ozeti baslik altina alip tam metin olarak goster; baslik tek satira doner. */
.grafik-kart--karlilik :deep(.panel-kart-ust) {
  flex-wrap: wrap;
  row-gap: var(--space-1);
}
.grafik-kart--karlilik :deep(.panel-kart-sag) {
  flex: 1 1 100%;
  margin-left: 0;
  padding-left: 34px;
  min-width: 0;
}
.grafik-kart--karlilik .grafik-ust-ozet {
  max-width: 100%;
  overflow: visible;
  text-overflow: clip;
  white-space: normal;
  line-height: 1.35;
}
.grafik-kart--6 {
  grid-column: span 6;
}
.grafik-kart--8 {
  grid-column: span 8;
}
.grafik-kart--12 {
  grid-column: span 12;
}
.grafik-ust-ozet {
  overflow: hidden;
  max-width: 220px;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: var(--kokpit-metin-veri, var(--font-xs));
  color: var(--text-muted);
}
.grafik-ust-ozet strong {
  font-weight: 700;
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
}
.grafik-rozet {
  flex-shrink: 0;
  padding: 1px var(--space-2);
  border-radius: var(--radius-pill);
  font-size: var(--font-2xs);
  font-weight: 700;
  white-space: nowrap;
}
.grafik-rozet--uyari {
  border: 1px solid var(--warning-border);
  background: var(--warning-soft);
  color: var(--warning-on-soft);
}
.kategori-donut {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  flex: 1 1 auto;
  min-height: 160px;
  min-width: 0;
}
.trend-grafik {
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: var(--space-4);
  flex: 1 1 auto;
  min-height: 160px;
  min-width: 0;
}
.karlilik-liste {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  flex: 1 1 auto;
  min-height: 160px;
  min-width: 0;
}
.karlilik-lejant {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2) var(--space-5);
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.karlilik-lejant span {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
}
.karlilik-nokta {
  display: inline-block;
  width: 8px;
  height: 8px;
  border-radius: var(--radius-pill);
}
.karlilik-nokta--ciro {
  background: var(--accent);
}
.karlilik-nokta--kar {
  background: var(--success);
}
.karlilik-satirlar {
  display: grid;
  grid-template-columns: minmax(0, 1fr);
  gap: var(--space-2) var(--space-8);
  margin: 0;
  padding: 0;
  list-style: none;
}
.karlilik-satir {
  display: flex;
  min-width: 0;
}
.karlilik-satir-link {
  display: flex;
  flex-direction: column;
  gap: 0;
  width: 100%;
  min-width: 0;
  padding: 0 var(--space-2);
  border-radius: var(--radius-sm);
  color: inherit;
  text-decoration: none;
  outline: none;
  transition: background var(--dur-fast) var(--ease-standard);
}
.karlilik-satir-link:hover,
.karlilik-satir-link:focus-visible {
  background: var(--surface-row-hover, var(--bg-muted));
}
.karlilik-satir-link:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 1px;
}
.karlilik-ust {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: var(--space-3);
  min-width: 0;
}
.karlilik-kategori {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: var(--kokpit-metin-veri, var(--font-xs));
  font-weight: 600;
  color: var(--text-primary);
}
.karlilik-marj {
  flex-shrink: 0;
  padding: 1px var(--space-2);
  border-radius: var(--radius-pill);
  background: var(--bg-muted);
  color: var(--text-secondary);
  font-size: var(--font-2xs);
  font-weight: 700;
  font-variant-numeric: tabular-nums;
}
.karlilik-marj--negatif {
  background: var(--danger-soft);
  color: var(--danger-on-soft);
}
.karlilik-barlar {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
}
.karlilik-iz {
  display: block;
  height: 6px;
  overflow: hidden;
  border-radius: var(--radius-pill);
  background: var(--bg-muted);
}
.karlilik-iz--kar {
  height: 4px;
}
.karlilik-iz--negatif {
  background: var(--danger-soft);
}
.karlilik-dolgu {
  display: block;
  width: 100%;
  height: 100%;
  border-radius: inherit;
  transform: scaleX(var(--bar-oran, 0));
  transform-origin: left center;
  animation: karlilik-buyu 520ms var(--ease-emphasized) both;
}
.karlilik-dolgu--ciro {
  background: var(--accent);
}
.karlilik-dolgu--kar {
  background: var(--success);
}
.karlilik-dolgu--negatif {
  background: var(--danger);
}
.karlilik-alt {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-1) var(--space-4);
  font-size: var(--kokpit-metin-veri, var(--font-xs));
  color: var(--text-muted);
}
.karlilik-alt strong {
  font-weight: 600;
  color: var(--text-secondary);
  font-variant-numeric: tabular-nums;
}
.karlilik-alt strong.karlilik-negatif {
  color: var(--danger-text);
}
.gelir-gider-grafik {
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: var(--space-4);
  flex: 1 1 auto;
  min-height: 160px;
  min-width: 0;
}
.hedef-gaugeler {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-around;
  gap: var(--space-5);
  flex: 1 1 auto;
  min-height: 160px;
}
.butce-liste {
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: var(--space-3);
  flex: 1 1 auto;
  min-height: 160px;
}
.butce-satir {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
}
.butce-ust {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: var(--space-3);
  font-size: var(--kokpit-metin-veri, var(--font-xs));
  color: var(--text-muted);
}
.butce-kategori {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-weight: 600;
  color: var(--text-secondary);
}
.butce-deger {
  flex-shrink: 0;
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}
/* Bütçe çubuğu shadcn Progress ile çizilir; iz zemini ve gösterge rengi token'dan gelir. */
.butce-iz {
  display: block;
  height: 8px;
  overflow: hidden;
  border-radius: var(--radius-pill);
  background: var(--bg-muted);
}
.butce-iz :deep(div) {
  background: var(--accent);
}
.butce-iz--asiri :deep(div) {
  background: var(--danger);
}
.grafik-iskelet {
  width: 100%;
  min-height: 160px;
  border-radius: var(--radius-md);
  background: var(--bg-muted);
  animation: grafik-nabiz 1.4s ease-in-out infinite;
}
.grafik-mesaj {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: center;
  gap: var(--space-3);
  margin: 0;
  min-height: 160px;
  padding: var(--space-5);
  border: 0;
  border-radius: 0;
  font-size: var(--font-md);
  color: var(--text-muted);
  text-align: center;
}
.grafik-mesaj--hata {
  background: var(--danger-soft);
  border-radius: var(--radius-md);
  color: var(--danger-on-soft);
}
.grafik-yenile {
  padding: var(--space-1) var(--space-3);
  border: 1px solid currentColor;
  border-radius: var(--radius-sm);
  background: transparent;
  color: inherit;
  font-family: inherit;
  font-size: var(--font-xs);
  font-weight: 600;
  cursor: pointer;
  transition: opacity var(--dur-fast) var(--ease-standard);
}
.grafik-yenile:hover {
  opacity: 0.8;
}
.grafik-yenile:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.grafik-toplam {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2) var(--space-5);
  font-size: var(--kokpit-metin-veri, var(--font-xs));
  line-height: 1.4;
  color: var(--text-muted);
}
.grafik-toplam > span {
  min-width: 0;
  overflow-wrap: anywhere;
}
.grafik-toplam strong {
  font-weight: 600;
  color: var(--text-secondary);
  font-variant-numeric: tabular-nums;
}
@keyframes grafik-nabiz {
  0%,
  100% {
    opacity: 0.45;
  }
  50% {
    opacity: 0.9;
  }
}
@keyframes karlilik-buyu {
  from {
    transform: scaleX(0);
  }
  to {
    transform: scaleX(var(--bar-oran, 0));
  }
}
/* "Tüm grafikler" aç/kapa düğmesi: sade metin düğmesi, ızgarada ortalanır. */
.grafik-tumu {
  grid-column: 1 / -1;
  justify-self: center;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: var(--space-2);
  width: auto;
  min-height: 36px;
  padding: var(--space-2) var(--space-4);
  border: 0;
  border-radius: var(--radius-md);
  background: transparent;
  box-shadow: none;
  color: var(--text-secondary);
  font-family: inherit;
  font-size: var(--font-md);
  font-weight: 500;
  cursor: pointer;
  transition:
    color var(--dur-fast) var(--ease-out),
    background var(--dur-fast) var(--ease-out);
}
.grafik-tumu:hover,
.grafik-tumu:focus-visible {
  background: transparent;
  color: var(--accent-text);
}
.grafik-tumu:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
/* Dokunmatik isaretci: kategori satirlari ve "Tüm grafikler" 44px hedefe cikar. */
@media (pointer: coarse) {
  .karlilik-satir {
    min-height: 44px;
  }
  .karlilik-satir-link {
    min-height: 44px;
    justify-content: center;
  }
  .grafik-tumu {
    min-height: 44px;
  }
}
@media (max-width: 1100px) {
  .kokpit-grafikler {
    grid-template-columns: minmax(0, 1fr);
  }
  .grafik-kart--4,
  .grafik-kart--6,
  .grafik-kart--8,
  .grafik-kart--12 {
    grid-column: auto;
  }
}
@media (prefers-reduced-motion: reduce) {
  .grafik-iskelet {
    animation: none;
  }
  .grafik-yenile {
    transition: none;
  }
  .karlilik-dolgu {
    animation: none;
    transform: scaleX(var(--bar-oran, 0));
  }
  .butce-iz :deep(div) {
    transition: none;
  }
  .karlilik-satir,
  .karlilik-satir-link {
    transition: none;
  }
  .grafik-tumu {
    transition: none;
  }
}
</style>
