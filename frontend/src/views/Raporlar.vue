<template>
  <div class="raporlar-container">
    <PageHeader
      :title="genelBakis ? t('raporlar.raporMerkezi') : t('raporlar.title')"
      icon="pi pi-chart-bar"
    >
      <template #actions>
        <TarihHizliSecim v-model="tarihAraligi" />
        <div class="rapor-doviz-secim">
          <label for="rapor-doviz"><i
            class="pi pi-dollar"
            aria-hidden="true"
          /> {{ t('raporlar.raporParaBirimi') }}</label>
          <Dropdown
            v-model="dovizStore.aktifParaBirimi"
            input-id="rapor-doviz"
            :options="['TRY', 'USD', 'EUR', 'GBP', 'SAR', 'GAU']"
            class="rapor-doviz-dropdown"
          />
          <!-- Ekrandaki değerler seçilen para birimine çevrilir; indirilen PDF/Excel
               ise sunucudan TRY üretilir. Farkı kullanıcıya açıkça bildir. -->
          <small
            v-if="dovizStore.aktifParaBirimi && dovizStore.aktifParaBirimi !== 'TRY'"
            class="doviz-notu"
          >{{ t('raporlar.exportParaBirimiNotu') }}</small>
        </div>
      </template>
    </PageHeader>

    <div
      v-if="subeKapsamBilgisi"
      class="rapor-sube-kapsam"
      role="status"
      data-test="raporlar-sube-kapsam"
    >
      <i
        class="pi pi-shop"
        aria-hidden="true"
      />
      <span>{{ subeKapsamBilgisi }}</span>
    </div>

    <TarihAraligiUyarisi
      :baslangic="tarihAraligi?.[0]"
      :bitis="tarihAraligi?.[1]"
    />

    <!-- Favori çipleri yalnız rapor açıkken: genel bakışta aynı raporlar
         kart + yıldız olarak zaten var, çift etiket olmasın. -->
    <div
      v-if="!genelBakis && favoriRaporlar && favoriRaporlar.length"
      class="favori-raporlar"
    >
      <span class="favori-baslik"><i
        class="pi pi-star-fill"
        aria-hidden="true"
      /> {{ t('raporlar.sikKullanilanlar') }}</span>
      <Button
        v-for="r in favoriRaporlar"
        :key="r.key"
        :label="favoriAd(r)"
        size="small"
        class="p-button-sm p-button-outlined"
        @click="favoriAc(r)"
      />
    </div>

    <div class="raporlar-duzen">
      <div class="raporlar-kenar">
        <nav
          class="raporlar-nav"
          role="navigation"
          :aria-label="t('raporlar.raporKatalogu')"
        >
          <div class="rapor-arama">
            <i
              class="pi pi-search"
              aria-hidden="true"
            />
            <InputText
              v-model="raporArama"
              type="search"
              class="arama-input rapor-arama-girdi"
              :placeholder="t('raporlar.raporAra')"
              :aria-label="t('raporlar.raporAra')"
            />
            <button
              v-if="raporArama"
              type="button"
              class="rapor-arama-temizle"
              :aria-label="t('raporlar.aramayiTemizle')"
              @click="raporArama = ''"
            >
              <i
                class="pi pi-times"
                aria-hidden="true"
              />
            </button>
          </div>
          <button
            type="button"
            class="raporlar-nav-oge raporlar-nav-oge--merkez"
            :class="{ aktif: genelBakis }"
            :aria-current="genelBakis ? 'true' : undefined"
            @click="genelBakisaDon"
          >
            <i
              class="pi pi-th-large"
              aria-hidden="true"
            />
            <span>{{ t('raporlar.genelBakis') }}</span>
          </button>
          <template
            v-for="g in filtreliNavGruplari"
            :key="g.key"
          >
            <div class="raporlar-nav-grup">
              {{ g.baslik }}
            </div>
            <button
              v-for="b in g.bolumler"
              :key="b.key"
              type="button"
              class="raporlar-nav-oge"
              :class="{ aktif: !genelBakis && aktifSekme === b.index }"
              :aria-current="!genelBakis && aktifSekme === b.index ? 'true' : undefined"
              @click="raporAc(b)"
            >
              <i
                :class="b.ikon"
                aria-hidden="true"
              />
              <span>{{ b.ad }}</span>
            </button>
          </template>
          <p
            v-if="filtreliNavGruplari.length === 0 && !genelBakis"
            class="raporlar-nav-bos"
          >
            {{ t('raporlar.raporBulunamadi') }}
          </p>
        </nav>

        <div class="rapor-mobil-secim">
          <label for="rapor-sec">{{ t('raporlar.raporSec') }}</label>
          <Select
            v-model="mobilSecim"
            input-id="rapor-sec"
            :options="MOBIL_SECENEKLER"
            option-label="ad"
            option-value="index"
          />
        </div>
      </div>

      <section
        class="rapor-icerik-sarmal"
        :aria-label="genelBakis ? t('raporlar.raporMerkezi') : t('raporlar.title')"
      >
        <!-- Genel Bakış: katalog, favoriler ve son kullanılanlar tek ekranda.
             Rapor seçilince bu katman kapanır, içerik başlığı + araç çubuğu açılır. -->
        <div
          v-if="genelBakis"
          class="merkez"
        >
          <header class="merkez-giris">
            <h2
              ref="merkezEl"
              class="merkez-baslik"
              tabindex="-1"
            >
              <i
                class="pi pi-th-large"
                aria-hidden="true"
              />{{ t('raporlar.genelBakis') }}
            </h2>
            <p class="merkez-aciklama">
              {{ t('raporlar.merkezAciklama', { n: RAPOR_SEKMELERI.length }) }}
            </p>
          </header>

          <div class="merkez-duzen">
            <div class="merkez-durumlar">
              <div
                v-for="d in durumKartlari"
                :key="d.key"
                class="merkez-durum"
              >
                <span class="merkez-durum-ust">
                  <span class="merkez-durum-ikon">
                    <i
                      :class="d.ikon"
                      aria-hidden="true"
                    />
                  </span>
                  <span class="merkez-durum-etiket">{{ d.etiket }}</span>
                </span>
                <strong class="merkez-durum-deger">{{ d.deger }}</strong>
              </div>
            </div>

            <div class="rapor-arama rapor-arama--merkez">
              <i
                class="pi pi-search"
                aria-hidden="true"
              />
              <InputText
                v-model="raporArama"
                type="search"
                class="arama-input rapor-arama-girdi"
                :placeholder="t('raporlar.raporAra')"
                :aria-label="t('raporlar.raporAra')"
              />
              <button
                v-if="raporArama"
                type="button"
                class="rapor-arama-temizle"
                :aria-label="t('raporlar.aramayiTemizle')"
                @click="raporArama = ''"
              >
                <i
                  class="pi pi-times"
                  aria-hidden="true"
                />
              </button>
            </div>
          </div>

          <section
            class="merkez-son-bolum"
            :aria-label="t('raporlar.sonKullanilanlar')"
          >
            <h3 class="merkez-bolum-baslik">
              <i
                class="pi pi-history"
                aria-hidden="true"
              />{{ t('raporlar.sonKullanilanlar') }}
            </h3>
            <div
              v-if="sonRaporKartlari.length"
              class="merkez-son"
            >
              <button
                v-for="r in sonRaporKartlari"
                :key="r.key"
                type="button"
                class="merkez-son-oge"
                @click="raporAc(r)"
              >
                <i
                  :class="r.ikon"
                  aria-hidden="true"
                />
                <span>{{ r.ad }}</span>
              </button>
            </div>
            <p
              v-else
              class="merkez-bos"
            >
              {{ t('raporlar.sonKullanilanYok') }}
            </p>
          </section>

          <div
            v-for="g in merkezGruplari"
            :key="g.key"
            class="merkez-kategori"
          >
            <div class="merkez-kategori-ust">
              <h3 class="merkez-kategori-ad">
                {{ g.baslik }}
              </h3>
              <span class="merkez-kategori-sayi">{{
                t('raporlar.kategoriRaporSayisi', { n: g.raporlar.length })
              }}</span>
            </div>
            <p class="merkez-kategori-aciklama">
              {{ g.aciklama }}
            </p>
            <div class="merkez-kartlar">
              <article
                v-for="r in g.raporlar"
                :key="r.key"
                class="merkez-kart"
              >
                <button
                  type="button"
                  class="merkez-kart-govde"
                  @click="raporAc(r)"
                >
                  <span class="merkez-kart-ikon">
                    <i
                      :class="r.ikon"
                      aria-hidden="true"
                    />
                  </span>
                  <span class="merkez-kart-ad">{{ r.ad }}</span>
                  <span class="merkez-kart-aciklama">{{ t(`raporlar.raporAciklama.${r.key}Metni`) }}</span>
                  <span class="merkez-kart-cagri">
                    {{ t('raporlar.raporuAc') }}
                    <i
                      class="pi pi-arrow-right"
                      aria-hidden="true"
                    />
                  </span>
                </button>
                <button
                  type="button"
                  class="merkez-kart-favori"
                  :class="{ favori: raporFavori(r.key) }"
                  :aria-pressed="raporFavori(r.key) ? 'true' : 'false'"
                  :aria-label="raporFavori(r.key) ? t('raporlar.favoriyeCikarAd', { ad: r.ad }) : t('raporlar.favoriyeEkleAd', { ad: r.ad })"
                  @click="kartFavoriDegistir(r)"
                >
                  <i
                    class="pi"
                    :class="raporFavori(r.key) ? 'pi-star-fill' : 'pi-star'"
                    aria-hidden="true"
                  />
                </button>
              </article>
            </div>
          </div>

          <p
            v-if="merkezGruplari.length === 0"
            class="merkez-bos merkez-bos--orta"
          >
            {{ t('raporlar.raporBulunamadi') }}
          </p>
        </div>

        <header
          v-if="!genelBakis"
          class="rapor-baslik"
        >
          <p class="rapor-baslik-grup">
            {{ aktifRapor.grup }}
          </p>
          <div class="rapor-baslik-satir">
            <h2
              ref="baslikEl"
              class="rapor-baslik-ad"
              tabindex="-1"
            >
              <i
                :class="aktifRapor.ikon"
                aria-hidden="true"
              />{{ aktifRapor.ad }}
            </h2>
            <button
              type="button"
              class="rapor-favori"
              :class="{ favori: raporFavori(aktifRapor.key) }"
              :aria-pressed="raporFavori(aktifRapor.key) ? 'true' : 'false'"
              :aria-label="raporFavori(aktifRapor.key) ? t('raporlar.favoridenCikar') : t('raporlar.favorilereEkle')"
              @click="raporFavoriDegistir(aktifRapor.key, aktifSekme, aktifRapor.ad)"
            >
              <i
                class="pi"
                :class="raporFavori(aktifRapor.key) ? 'pi-star-fill' : 'pi-star'"
                aria-hidden="true"
              />
            </button>
          </div>
          <p class="rapor-baslik-aciklama">
            {{ t(`raporlar.raporAciklama.${aktifRapor.key}Metni`) }}
          </p>
        </header>

        <TabView
          v-if="!genelBakis"
          v-model:active-index="aktifSekme"
          :lazy="true"
          class="rapor-icerik"
        >
          <TabPanel :header="t('raporlar.cariEkstre')">
            <RaporAraclari
              :pdf="ekstreData ? ekstrePdfIndir : null"
              :excel="ekstreData ? ekstreCsvIndir : null"
              :eposta="ekstreData ? () => epostaGonder(ekstreData.cariAd, t('raporlar.cariEkstreRaporu'), ekstrePdfIstek) : null"
            />
            <div class="rapor-filtre">
              <div class="form-group">
                <label for="rapor-ekstre-cari">{{ t('raporlar.cariHesap') }}</label>
                <Dropdown
                  v-model="ekstreCariId"
                  input-id="rapor-ekstre-cari"
                  :options="cariOnerileri"
                  option-label="ad"
                  option-value="id"
                  :placeholder="t('faturalar.seciniz')"
                  class="w-full"
                  filter
                  filter-by="ad,vergiNumarasi,telefon"
                  :loading="cariOnerileriYukleniyor"
                  @filter="cariAra"
                />
              </div>
              <div class="form-group">
                <label for="rapor-ekstre-bas">{{ t('raporlar.baslangic') }}</label>
                <DatePicker
                  v-model="ekstreBas"
                  input-id="rapor-ekstre-bas"
                  date-format="dd.mm.yy"
                  class="w-full"
                />
              </div>
              <div class="form-group">
                <label for="rapor-ekstre-bitis">{{ t('raporlar.bitis') }}</label>
                <DatePicker
                  v-model="ekstreBit"
                  input-id="rapor-ekstre-bitis"
                  date-format="dd.mm.yy"
                  class="w-full"
                />
              </div>
              <div class="filtre-eylemler">
                <Button
                  :label="t('raporlar.raporGetir')"
                  icon="pi pi-search"
                  :loading="ekstreLoading"
                  @click="getCariEkstre"
                />
                <Button
                  :label="t('raporlar.filtreleriTemizle')"
                  icon="pi pi-times"
                  severity="secondary"
                  outlined
                  @click="ekstreFiltreleriTemizle"
                />
              </div>
              <TarihAraligiUyarisi
                :baslangic="ekstreBas"
                :bitis="ekstreBit"
              />
            </div>

            <div
              v-if="ekstreLoading"
              class="rapor-sonuc"
            >
              <SkeletonLoader
                :count="5"
                height="26px"
              />
            </div>

            <EmptyState
              v-else-if="!ekstreData"
              illustrasyon="rapor"
              :message="t('raporlar.ekstreSecin')"
              :sub-message="t('raporlar.ekstreSecimIpucu')"
            />

            <div
              v-if="ekstreData"
              ref="ekstreKart"
              class="rapor-sonuc"
            >
              <div class="rapor-bilgi">
                <h2>{{ ekstreData.cariAd }}</h2>
                <p
                  v-if="ekstreData.cariVergiNo"
                  class="ekstre-meta"
                >
                  {{ t('raporlar.vergiNo') }}: {{ ekstreData.cariVergiNo }}
                  <span v-if="ekstreData.cariTelefon"> · {{ ekstreData.cariTelefon }}</span>
                  <span v-if="ekstreData.cariEmail"> · {{ ekstreData.cariEmail }}</span>
                </p>
                <p
                  v-if="ekstreData.cariAdres"
                  class="ekstre-meta"
                >
                  {{ ekstreData.cariAdres }}
                </p>
                <div class="ekstre-ozet">
                  <span>{{ t('raporlar.donemBasBakiye') }}:
                    <strong :class="ekstreData.donemBasBakiye >= 0 ? 'positive' : 'negative'">{{ formatCurrency(ekstreData.donemBasBakiye) }}</strong>
                  </span>
                  <span>{{ t('raporlar.toplamBorc') }}:
                    <strong class="negative">{{ formatCurrency(ekstreData.toplamBorc) }}</strong>
                  </span>
                  <span>{{ t('raporlar.toplamAlacak') }}:
                    <strong class="positive">{{ formatCurrency(ekstreData.toplamAlacak) }}</strong>
                  </span>
                  <span>{{ t('raporlar.donemSonBakiye') }}:
                    <strong :class="ekstreData.donemSonBakiye >= 0 ? 'positive' : 'negative'">{{ formatCurrency(ekstreData.donemSonBakiye) }}</strong>
                  </span>
                </div>
              </div>
              <DataTable
                v-if="ekstreSatirlari.length"
                :value="ekstreSatirlari"
                striped-rows
                :rows="15"
                :paginator="true"
                paginator-template="FirstPageLink PrevPageLink PageLinks NextPageLink LastPageLink CurrentPageReport"
              >
                <Column
                  field="tarih"
                  :header="t('common.date')"
                  style="width: 110px"
                >
                  <template #body="s">
                    {{ s.data.tarih ? formatDate(s.data.tarih) : '-' }}
                  </template>
                </Column>
                <Column
                  field="tur"
                  :header="t('raporlar.tur')"
                  style="width: 150px"
                >
                  <template #body="s">
                    <span :class="['badge', ekstreTurSinif(s.data.tur)]">
                      {{ ekstreTurLabel(s.data.tur) }}
                    </span>
                  </template>
                </Column>
                <Column
                  field="aciklama"
                  :header="t('common.description')"
                  style="min-width: 140px"
                />
                <!-- Fatura no ve vade, ekstredeki satiri kaynagina baglar. DTO'da
               mevcuttu ama gosterilmiyordu; vade kolonu olmadan tahsilat
               planlamasi yapilamiyor. -->
                <Column
                  field="faturaNumarasi"
                  :header="t('raporlar.faturaNo')"
                  style="width: 130px"
                >
                  <template #body="s">
                    <span v-if="s.data.faturaNumarasi">{{ s.data.faturaNumarasi }}</span>
                    <span v-else>-</span>
                  </template>
                </Column>
                <Column
                  field="vadeTarihi"
                  :header="t('raporlar.vadeTarihi')"
                  style="width: 110px"
                >
                  <template #body="s">
                    <span v-if="s.data.vadeTarihi">{{ formatDate(s.data.vadeTarihi) }}</span>
                    <span v-else>-</span>
                  </template>
                </Column>
                <Column
                  field="borc"
                  :header="t('raporlar.borc')"
                  style="width: 120px"
                >
                  <template #body="s">
                    <span
                      v-if="s.data.borc"
                      class="negative"
                    >{{ formatCurrency(s.data.borc) }}</span>
                  </template>
                </Column>
                <Column
                  field="alacak"
                  :header="t('raporlar.alacak')"
                  style="width: 120px"
                >
                  <template #body="s">
                    <span
                      v-if="s.data.alacak"
                      class="positive"
                    >{{ formatCurrency(s.data.alacak) }}</span>
                  </template>
                </Column>
                <Column
                  field="yuruyenBakiye"
                  :header="t('raporlar.bakiye')"
                  style="width: 140px"
                >
                  <template #body="s">
                    <strong :class="(s.data.yuruyenBakiye || 0) >= 0 ? 'positive' : 'negative'">{{ formatCurrency(s.data.yuruyenBakiye) }}</strong>
                  </template>
                </Column>
              </DataTable>
              <EmptyState
                v-else
                illustrasyon="rapor"
                :message="t('raporlar.hareketYok')"
                :sub-message="t('raporlar.tarihAraligiIpucu')"
              >
                <template #action>
                  <div class="bos-durum-eylemler">
                    <Button
                      :label="t('raporlar.filtreleriTemizle')"
                      icon="pi pi-times"
                      class="p-button-sm p-button-outlined"
                      @click="ekstreFiltreleriTemizle"
                    />
                    <Button
                      :label="t('raporlar.cariHesaplaraGit')"
                      icon="pi pi-users"
                      class="p-button-sm p-button-outlined"
                      @click="git('/cari-hesaplar')"
                    />
                  </div>
                </template>
              </EmptyState>
            </div>
          </TabPanel>

          <TabPanel :header="t('raporlar.gelirGiderOzeti')">
            <RaporAraclari
              :pdf="ggData ? ggPdfIndir : null"
              :eposta="ggData ? () => epostaGonder(t('raporlar.gelirGiderOzeti'), t('raporlar.gelirGiderRaporu'), ggPdfIstek) : null"
            />
            <div class="rapor-filtre">
              <div class="form-group">
                <label for="rapor-gg-bas">{{ t('raporlar.baslangic') }}</label>
                <DatePicker
                  v-model="ggBas"
                  input-id="rapor-gg-bas"
                  date-format="dd.mm.yy"
                  class="w-full"
                />
              </div>
              <div class="form-group">
                <label for="rapor-gg-bitis">{{ t('raporlar.bitis') }}</label>
                <DatePicker
                  v-model="ggBit"
                  input-id="rapor-gg-bitis"
                  date-format="dd.mm.yy"
                  class="w-full"
                />
              </div>
              <div class="filtre-eylemler">
                <Button
                  :label="t('raporlar.raporGetir')"
                  icon="pi pi-search"
                  :loading="ggLoading"
                  @click="getGelirGider"
                />
                <Button
                  :label="t('raporlar.filtreleriTemizle')"
                  icon="pi pi-times"
                  severity="secondary"
                  outlined
                  @click="ggFiltreleriTemizle"
                />
              </div>
              <TarihAraligiUyarisi
                :baslangic="ggBas"
                :bitis="ggBit"
              />
            </div>

            <div
              v-if="ggLoading"
              class="rapor-sonuc"
            >
              <SkeletonLoader
                :count="4"
                height="26px"
              />
            </div>

            <div
              v-else-if="ggData && !ggVeriVar"
              class="rapor-sonuc"
            >
              <EmptyState
                illustrasyon="rapor"
                :message="t('raporlar.gelirGiderKaydiYok')"
                :sub-message="t('raporlar.tarihAraligiIpucu')"
              >
                <template #action>
                  <div class="bos-durum-eylemler">
                    <Button
                      :label="t('raporlar.filtreleriTemizle')"
                      icon="pi pi-times"
                      class="p-button-sm p-button-outlined"
                      @click="ggFiltreleriTemizle"
                    />
                    <Button
                      :label="t('raporlar.kasaHareketi')"
                      icon="pi pi-wallet"
                      class="p-button-sm p-button-outlined"
                      @click="git('/kasa')"
                    />
                    <Button
                      :label="t('raporlar.faturaOlustur')"
                      icon="pi pi-file-plus"
                      class="p-button-sm p-button-outlined"
                      @click="git('/faturalar/yeni')"
                    />
                  </div>
                </template>
              </EmptyState>
            </div>

            <div
              v-else-if="ggData"
              ref="ggKart"
              class="rapor-sonuc"
            >
              <div class="ozet-kartlar">
                <div class="ozet-kart gelir">
                  <span>{{ $t('raporlar.toplamGelir') }}</span><strong>{{ formatCurrency(ggData.toplamGelir) }}</strong>
                </div>
                <div class="ozet-kart gider">
                  <span>{{ $t('raporlar.toplamGider') }}</span><strong>{{ formatCurrency(ggData.toplamGider) }}</strong>
                </div>
                <div
                  class="ozet-kart"
                  :class="ggData.netKarZarar >= 0 ? 'kar' : 'zarar'"
                >
                  <span>{{ $t('raporlar.netKarZarar') }}</span><strong>{{ formatCurrency(ggData.netKarZarar) }}</strong>
                </div>
              </div>

              <div
                v-if="ggGrafikVar"
                class="rapor-grafik"
              >
                <Bar
                  :data="ggChartData"
                  :options="barOpt"
                />
              </div>

              <h3 style="margin-top: 25px">
                {{ $t('raporlar.aylikDagilim') }}
              </h3>
              <DataTable
                :value="ggData.aylikDagilim"
                striped-rows
              >
                <template #empty>
                  <EmptyState />
                </template>
                <Column
                  field="ay"
                  :header="$t('raporlar.ay')"
                />
                <Column
                  field="net"
                  :header="$t('raporlar.netTutar')"
                >
                  <template #body="s">
                    <span :class="s.data.net >= 0 ? 'positive' : 'negative'">{{ formatCurrency(s.data.net) }}</span>
                  </template>
                </Column>
              </DataTable>
            </div>
          </TabPanel>

          <TabPanel :header="t('raporlar.kdvRaporu')">
            <RaporAraclari />
            <div class="rapor-filtre">
              <div class="form-group">
                <label for="rapor-kdv-bas">{{ t('raporlar.baslangic') }}</label>
                <DatePicker
                  v-model="kdvBas"
                  input-id="rapor-kdv-bas"
                  date-format="dd.mm.yy"
                  class="w-full"
                />
              </div>
              <div class="form-group">
                <label for="rapor-kdv-bitis">{{ t('raporlar.bitis') }}</label>
                <DatePicker
                  v-model="kdvBit"
                  input-id="rapor-kdv-bitis"
                  date-format="dd.mm.yy"
                  class="w-full"
                />
              </div>
              <div class="filtre-eylemler">
                <Button
                  :label="t('raporlar.raporGetir')"
                  icon="pi pi-search"
                  :loading="kdvLoading"
                  @click="getKdv"
                />
                <Button
                  :label="t('raporlar.filtreleriTemizle')"
                  icon="pi pi-times"
                  severity="secondary"
                  outlined
                  @click="kdvFiltreleriTemizle"
                />
              </div>
              <TarihAraligiUyarisi
                :baslangic="kdvBas"
                :bitis="kdvBit"
              />
            </div>

            <div
              v-if="kdvLoading"
              class="rapor-sonuc"
            >
              <SkeletonLoader
                :count="3"
                height="26px"
              />
            </div>

            <div
              v-else-if="kdvData && !kdvVeriVar"
              class="rapor-sonuc"
            >
              <EmptyState
                illustrasyon="rapor"
                :message="t('raporlar.kdvKaydiYok')"
                :sub-message="t('raporlar.tarihAraligiIpucu')"
              >
                <template #action>
                  <div class="bos-durum-eylemler">
                    <Button
                      :label="t('raporlar.filtreleriTemizle')"
                      icon="pi pi-times"
                      class="p-button-sm p-button-outlined"
                      @click="kdvFiltreleriTemizle"
                    />
                    <Button
                      :label="t('raporlar.faturaOlustur')"
                      icon="pi pi-file-plus"
                      class="p-button-sm p-button-outlined"
                      @click="git('/faturalar/yeni')"
                    />
                  </div>
                </template>
              </EmptyState>
            </div>

            <div
              v-else-if="kdvData"
              class="rapor-sonuc"
            >
              <div class="ozet-kartlar">
                <div class="ozet-kart gelir">
                  <span>{{ $t('raporlar.cikisKdvSatis') }}</span><strong>{{ formatCurrency(kdvData.toplamKdvCikis) }}</strong>
                </div>
                <div class="ozet-kart gider">
                  <span>{{ $t('raporlar.girisKdvAlis') }}</span><strong>{{ formatCurrency(kdvData.toplamKdvGiris) }}</strong>
                </div>
                <div
                  class="ozet-kart"
                  :class="kdvData.kdvFarki >= 0 ? 'kar' : 'zarar'"
                >
                  <span>{{ $t('raporlar.kdvFarki') }}</span><strong>{{ formatCurrency(kdvData.kdvFarki) }}</strong>
                </div>
              </div>
              <div class="rapor-grafik rapor-grafik-daire">
                <Doughnut
                  :data="kdvChartData"
                  :options="doughnutOpt"
                />
              </div>
            </div>
          </TabPanel>

          <TabPanel :header="t('raporlar.yaslandirma')">
            <RaporAraclari
              :pdf="yasData?.satirlar?.length ? yaslandirmaPdfIndir : null"
            />
            <div class="rapor-filtre">
              <div class="form-group">
                <label for="rapor-yas-referans">{{ t('raporlar.referansTarih') }}</label>
                <DatePicker
                  v-model="yasReferansTarih"
                  input-id="rapor-yas-referans"
                  date-format="dd.mm.yy"
                  show-icon
                  :max-date="new Date()"
                  class="w-full"
                />
              </div>
              <div class="filtre-eylemler">
                <Button
                  :label="t('raporlar.raporGetir')"
                  icon="pi pi-search"
                  :loading="yasLoading"
                  @click="getYaslandirma"
                />
                <Button
                  :label="t('raporlar.filtreleriTemizle')"
                  icon="pi pi-times"
                  severity="secondary"
                  outlined
                  @click="yasFiltreleriTemizle"
                />
              </div>
            </div>
            <div
              v-if="yasLoading"
              class="rapor-sonuc"
            >
              <SkeletonLoader
                :count="4"
                height="26px"
              />
            </div>
            <div
              v-else-if="yasData && !yasData.satirlar?.length"
              class="rapor-sonuc"
            >
              <EmptyState
                illustrasyon="rapor"
                :message="t('raporlar.alacakliCariYok')"
                :sub-message="t('raporlar.tarihAraligiIpucu')"
              >
                <template #action>
                  <div class="bos-durum-eylemler">
                    <Button
                      :label="t('raporlar.filtreleriTemizle')"
                      icon="pi pi-times"
                      class="p-button-sm p-button-outlined"
                      @click="yasFiltreleriTemizle"
                    />
                    <Button
                      :label="t('raporlar.cariHesaplaraGit')"
                      icon="pi pi-users"
                      class="p-button-sm p-button-outlined"
                      @click="git('/cari-hesaplar')"
                    />
                  </div>
                </template>
              </EmptyState>
            </div>
            <div
              v-else-if="yasData"
              class="rapor-sonuc"
            >
              <!-- Kova toplamlari: raporun asil okunmasi gereken kisim. Satir toplamlari
             tek tek cari bazlidir; burada tum carilerin toplami gosterilir ki
             "toplam alacak ne kadar, ne kadari gecmis" sorusu cevaplanabilsin. -->
              <div class="yas-kova-ozet">
                <div
                  v-for="k in yasKovalar"
                  :key="k"
                  class="yas-kova-kart"
                >
                  <span class="yas-kova-ad">{{ $t(`raporlar.kova_${k.toLowerCase()}`) }}</span>
                  <span class="yas-kova-tutar">{{ formatCurrency(yasData.ozet?.kovalar?.[k] ?? 0) }}</span>
                  <span
                    v-if="yasOzetPay(k)"
                    class="yas-kova-pay"
                  >{{ yasOzetPay(k) }}</span>
                </div>
                <div class="yas-kova-kart toplam">
                  <span class="yas-kova-ad">{{ t('raporlar.toplamAlacak') }}</span>
                  <span class="yas-kova-tutar">{{ formatCurrency(yasData.ozet?.toplam ?? 0) }}</span>
                  <span class="yas-kova-pay">{{ t('raporlar.cariSayisi', { n: yasData.ozet?.cariSayisi ?? 0 }) }}</span>
                </div>
              </div>
              <Message
                v-if="yasData.ozet && yasData.ozet.gecikmisTutar > 0"
                severity="warn"
                :text="$t('raporlar.gecikmisTutarUyarisi', { tutar: formatCurrency(yasData.ozet.gecikmisTutar) })"
              />
              <DataTable
                :value="yasData.satirlar"
                :sort-field="enFazlaGecikmeGun"
                :sort-order="-1"
                striped-rows
                :rows="10"
                :paginator="true"
                paginator-template="FirstPageLink PrevPageLink PageLinks NextPageLink LastPageLink CurrentPageReport"
              >
                <template #empty>
                  <EmptyState />
                </template>
                <Column
                  field="cariAd"
                  :header="$t('raporlar.cariHesap')"
                />
                <Column
                  v-for="k in yasKovalar"
                  :key="k"
                  :header="$t(`raporlar.kova_${k.toLowerCase()}`)"
                  style="width: 120px"
                >
                  <template #body="s">
                    <span :class="kovaDegerSinif(k, s.data)">{{ formatCurrency(s.data.kovalar?.[k] ?? 0) }}</span>
                  </template>
                </Column>
                <Column
                  field="toplam"
                  :header="$t('raporlar.toplam')"
                  style="width: 130px"
                >
                  <template #body="s">
                    <span class="positive">{{ formatCurrency(s.data.toplam) }}</span>
                  </template>
                </Column>
                <Column
                  field="enFazlaGecikmeGun"
                  :header="$t('raporlar.enFazlaGecikme')"
                  style="width: 110px"
                >
                  <template #body="s">
                    <span :class="['vade-badge', vadeRiskSinifi(s.data.enFazlaGecikmeGun)]">
                      {{ s.data.enFazlaGecikmeGun }} {{ $t('raporlar.gun') }}
                    </span>
                  </template>
                </Column>
                <Column
                  field="ortalamaGecikmeGun"
                  :header="$t('raporlar.ortalamaGecikme')"
                  style="width: 110px"
                />
              </DataTable>
            </div>
          </TabPanel>

          <TabPanel :header="t('raporlar.cariKarlilik')">
            <RaporAraclari
              :pdf="ckData ? ckPdfIndir : null"
            />
            <div class="rapor-filtre">
              <div class="form-group">
                <label for="rapor-ck-bas">{{ t('raporlar.baslangic') }}</label>
                <DatePicker
                  v-model="ckBas"
                  input-id="rapor-ck-bas"
                  date-format="dd.mm.yy"
                  class="w-full"
                />
              </div>
              <div class="form-group">
                <label for="rapor-ck-bitis">{{ t('raporlar.bitis') }}</label>
                <DatePicker
                  v-model="ckBit"
                  input-id="rapor-ck-bitis"
                  date-format="dd.mm.yy"
                  class="w-full"
                />
              </div>
              <div class="filtre-eylemler">
                <Button
                  :label="t('raporlar.raporGetir')"
                  icon="pi pi-search"
                  :loading="ckLoading"
                  @click="getCariKarlilik"
                />
                <Button
                  :label="t('raporlar.filtreleriTemizle')"
                  icon="pi pi-times"
                  severity="secondary"
                  outlined
                  @click="ckFiltreleriTemizle"
                />
              </div>
              <TarihAraligiUyarisi
                :baslangic="ckBas"
                :bitis="ckBit"
              />
            </div>

            <div
              v-if="ckLoading"
              class="rapor-sonuc"
            >
              <SkeletonLoader
                :count="4"
                height="26px"
              />
            </div>

            <div
              v-else-if="ckData && !ckVeriVar"
              class="rapor-sonuc"
            >
              <EmptyState
                illustrasyon="rapor"
                :message="$t('raporlar.donemdeSatisYok')"
                :sub-message="$t('raporlar.tarihAraligiIpucu')"
                :action-label="$t('raporlar.filtreleriTemizle')"
                action-icon="pi pi-times"
                @action="ckFiltreleriTemizle"
              />
            </div>

            <div
              v-else-if="ckData"
              ref="ckKart"
              class="rapor-sonuc"
            >
              <div class="ozet-kartlar">
                <div class="ozet-kart gelir">
                  <span>{{ $t('raporlar.toplamSatis') }}</span><strong>{{ formatCurrency(ckData.toplamSatis) }}</strong>
                </div>
                <div class="ozet-kart gider">
                  <span>{{ $t('raporlar.toplamMaliyet') }}</span><strong>{{ formatCurrency(ckData.toplamMaliyet) }}</strong>
                </div>
                <div
                  class="ozet-kart"
                  :class="ckData.toplamKar >= 0 ? 'kar' : 'zarar'"
                >
                  <span>{{ $t('raporlar.toplamKar') }}</span><strong>{{ formatCurrency(ckData.toplamKar) }}</strong>
                </div>
              </div>

              <div
                v-if="(ckData.maliyetsizKalem || 0) > 0"
                class="maliyet-veri-uyari"
                role="status"
                data-test="raporlar-maliyet-uyari"
              >
                <i
                  class="pi pi-exclamation-triangle"
                  aria-hidden="true"
                />
                <span>{{ $t('raporlar.maliyetVerisiUyarisi', { n: ckData.maliyetsizKalem }) }}</span>
              </div>

              <div
                v-if="ckGrafikVar"
                class="rapor-grafik"
              >
                <Bar
                  :data="ckChartData"
                  :options="barOpt"
                />
              </div>

              <DataTable
                :value="ckData.satirlar"
                striped-rows
                :rows="10"
                :paginator="true"
                paginator-template="FirstPageLink PrevPageLink PageLinks NextPageLink LastPageLink CurrentPageReport"
              >
                <template #empty>
                  <EmptyState />
                </template>
                <Column
                  field="cariAd"
                  :header="$t('raporlar.cariHesap')"
                />
                <Column
                  field="faturaSayisi"
                  :header="$t('raporlar.fatura')"
                  style="width: 90px"
                />
                <Column
                  field="toplamSatis"
                  :header="$t('raporlar.satis')"
                  style="width: 140px"
                >
                  <template #body="s">
                    {{ formatCurrency(s.data.toplamSatis) }}
                  </template>
                </Column>
                <Column
                  field="toplamMaliyet"
                  :header="$t('raporlar.maliyet')"
                  style="width: 140px"
                >
                  <template #body="s">
                    <span class="gizli-veri">{{ formatCurrency(s.data.toplamMaliyet) }}</span>
                  </template>
                </Column>
                <Column
                  field="kar"
                  :header="$t('raporlar.kar')"
                  style="width: 140px"
                >
                  <template #body="s">
                    <span
                      class="gizli-veri"
                      :class="s.data.kar >= 0 ? 'positive' : 'negative'"
                    >{{ formatCurrency(s.data.kar) }}</span>
                  </template>
                </Column>
                <Column
                  field="karMarji"
                  :header="$t('raporlar.karMarji')"
                  style="width: 110px"
                >
                  <template #body="s">
                    <span
                      class="gizli-veri"
                      :class="s.data.karMarji >= 0 ? 'positive' : 'negative'"
                    >%{{ s.data.karMarji }}</span>
                  </template>
                </Column>
              </DataTable>
            </div>
          </TabPanel>

          <TabPanel :header="t('raporlar.tedarikciUrunleri')">
            <RaporAraclari />
            <RaporTedarikciUrunler v-if="aktifSekme === 5" />
          </TabPanel>

          <TabPanel :header="t('raporlar.urunKarliligi')">
            <RaporAraclari />
            <RaporUrunKarlilik v-if="aktifSekme === 6" />
          </TabPanel>

          <!-- 8. Nakit Akışı Projeksiyonu -->
          <TabPanel :header="t('raporlar.nakitAkisiProjeksiyonu')">
            <RaporAraclari />
            <RaporNakitAkisi v-if="aktifSekme === 7" />
          </TabPanel>

          <TabPanel :header="$t('raporlar.pivotTablo')">
            <RaporAraclari />
            <PivotRaporTab
              :format-currency="formatCurrency"
              :format-date-for-api="formatDateForApi"
            />
          </TabPanel>

          <!-- Temsilci sekmesi bilincli olarak SONDUR: favori sekme indeksleri
         localStorage'da sayisal index ile saklaniyor (raporFavoriDegistir),
         araya eklemek kayitli favorileri kaydirirdi. -->
          <TabPanel :header="t('raporlar.temsilciPerformans')">
            <RaporAraclari />
            <RaporTemsilci
              v-if="aktifSekme === 9"
              :tarih-araligi="tarihAraligi || []"
            />
          </TabPanel>
        </TabView>
      </section>
    </div>

    <AppDialog
      v-model:visible="epostaDialog"
      :header="t('raporlar.epostaGonder')"
      modal
      size="xs"
    >
      <div class="form-group">
        <label>{{ t('raporlar.aliciEposta') }}</label>
        <InputText
          v-model="epostaAlici"
          type="email"
          class="w-full"
          :placeholder="t('raporlar.epostaYerTutucu')"
        />
      </div>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          class="p-button-text"
          @click="epostaDialog = false"
        />
        <Button
          :label="t('raporlar.epostaGonder')"
          icon="pi pi-send"
          :loading="epostaGonderiliyor"
          @click="epostaGonderOnayla"
        />
      </template>
    </AppDialog>
  </div>
</template>

<script setup>
import { ref, onMounted, watch, computed, nextTick } from 'vue'
import { useToast } from 'primevue/usetoast'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { useCariOnerileri } from '../composables/useCariOnerileri.js'
import { useChartTema } from '../composables/useChartTema.js'
import { useDovizStore } from '../stores/dovizStore.js'
import { useAuthStore } from '../stores/authStore.js'
import { useSubeStore } from '../stores/subeStore.js'
import { raporAPI } from '../api/index.js'
import TarihHizliSecim from '../components/TarihHizliSecim.vue'
import RaporAraclari from '../components/RaporAraclari.vue'
import PivotRaporTab from '../components/PivotRaporTab.vue'
import RaporTedarikciUrunler from '../components/RaporTedarikciUrunler.vue'
import RaporUrunKarlilik from '../components/RaporUrunKarlilik.vue'
import RaporNakitAkisi from '../components/RaporNakitAkisi.vue'
import RaporTemsilci from '../components/RaporTemsilci.vue'
import AppDialog from '../components/AppDialog.vue'
import { useI18n } from 'vue-i18n'
import { useRouter } from 'vue-router'
import { Bar, Doughnut } from 'vue-chartjs'
import { Chart as ChartJS, Title, Tooltip, Legend, BarElement, CategoryScale, LinearScale, ArcElement } from 'chart.js'

ChartJS.register(Title, Tooltip, Legend, BarElement, CategoryScale, LinearScale, ArcElement)

const dovizStore = useDovizStore()
const authStore = useAuthStore()
const subeStore = useSubeStore()
const subeKapsamBilgisi = computed(() => {
  const k = authStore.kullanici || {}
  if (authStore.isAdmin) return ''
  const kisitli = k.tumSubeler === false || (Array.isArray(k.subeIds) && k.subeIds.length > 0)
  if (!kisitli) return ''
  return t('raporlar.subeKapsamiBilgi', { sube: subeStore.aktifSube?.ad || '-' })
})
const { palet, lejant, renkler } = useChartTema()
import { safeGet, safeSet } from '../utils/safeStorage.js'
import { raporlariFiltrele } from '../utils/raporKatalog.js'
import { CARI_TUR_ANAHTARLARI, cariRozetSinifi, cariTurKodu } from '../utils/cariDefter.js'
const toast = useToast()
const toastBildirim = useToastBildirim()
const { t } = useI18n()

const router = useRouter()

const RAPOR_GRUPLARI = computed(() => [
  { key: 'finans', ad: t('raporlar.grupFinans') },
  { key: 'stok', ad: t('raporlar.grupStok') },
  { key: 'genel', ad: t('raporlar.grupGenel') }
])

// Tek kaynak: rapor kataloğu. Nav grupları, mobil seçim ve içerik başlığı
// buradan türetilir; aynı rapor adı üç ayrı listede tekrarlanmaz.
const RAPOR_SEKMELERI = computed(() => {
  const grupAdi = Object.fromEntries(RAPOR_GRUPLARI.value.map((g) => [g.key, g.ad]))
  return [
    { key: 'cariEkstre', index: 0, ad: t('raporlar.cariEkstre'), ikon: 'pi pi-file', grupKey: 'finans', grup: grupAdi.finans },
    { key: 'gelirGider', index: 1, ad: t('raporlar.gelirGiderOzeti'), ikon: 'pi pi-chart-line', grupKey: 'finans', grup: grupAdi.finans },
    { key: 'kdv', index: 2, ad: t('raporlar.kdvRaporu'), ikon: 'pi pi-percentage', grupKey: 'finans', grup: grupAdi.finans },
    { key: 'yaslandirma', index: 3, ad: t('raporlar.yaslandirma'), ikon: 'pi pi-clock', grupKey: 'finans', grup: grupAdi.finans },
    { key: 'cariKarlilik', index: 4, ad: t('raporlar.cariKarlilik'), ikon: 'pi pi-chart-bar', grupKey: 'finans', grup: grupAdi.finans },
    { key: 'tedarikciUrunler', index: 5, ad: t('raporlar.tedarikciUrunleri'), ikon: 'pi pi-truck', grupKey: 'stok', grup: grupAdi.stok },
    { key: 'urunKarlilik', index: 6, ad: t('raporlar.urunKarliligi'), ikon: 'pi pi-box', grupKey: 'stok', grup: grupAdi.stok },
    { key: 'nakitAkisi', index: 7, ad: t('raporlar.nakitAkisi'), ikon: 'pi pi-wallet', grupKey: 'genel', grup: grupAdi.genel },
    { key: 'pivot', index: 8, ad: t('raporlar.pivotTablo'), ikon: 'pi pi-table', grupKey: 'genel', grup: grupAdi.genel },
    { key: 'temsilci', index: 9, ad: t('raporlar.temsilciPerformans'), ikon: 'pi pi-user', grupKey: 'genel', grup: grupAdi.genel }
  ]
})

// Sol dikey rapor menüsü katalogdan türetilir. (Sekme indeksleri TabView ile birebir.)
const RAPOR_NAV_GRUPLARI = computed(() => RAPOR_GRUPLARI.value.map((g) => ({
  key: g.key,
  baslik: g.ad,
  bolumler: RAPOR_SEKMELERI.value.filter((s) => s.grupKey === g.key)
})))

const FAVORI_ANAHTAR = 'raspel_favori_raporlar'
// Son kullanılanlar: yalnız anahtar listesi (en fazla 4). Ad/ikon her açılışta
// katalogdan tazelenir; dil değişince etiket eski dilde kalmaz.
const SON_RAPORLAR_ANAHTAR = 'raspel_son_raporlar'
const SON_RAPOR_SAYISI = 4

const genelBakis = ref(true)
const aktifSekme = ref(0)
const favoriRaporlar = ref(safeGet(FAVORI_ANAHTAR, []))
const sonRaporlar = ref(
  (Array.isArray(safeGet(SON_RAPORLAR_ANAHTAR, [])) ? safeGet(SON_RAPORLAR_ANAHTAR, []) : [])
    .filter((k) => typeof k === 'string')
)
const tarihAraligi = ref(null)
const raporArama = ref('')
const baslikEl = ref(null)
const merkezEl = ref(null)

const aktifRapor = computed(() => RAPOR_SEKMELERI.value[aktifSekme.value] || RAPOR_SEKMELERI.value[0])
const filtreliNavGruplari = computed(() => raporlariFiltrele(RAPOR_NAV_GRUPLARI.value, raporArama.value))

const raporFavori = (key) => favoriRaporlar.value.some((r) => r.key === key)

// Dil değişince çip etiketi eski dilde kalmasın: ad katalogdan tazelenir.
const favoriAd = (kayit) => RAPOR_SEKMELERI.value.find((s) => s.key === kayit.key)?.ad || kayit.ad

// Favoriler key tabanlı (sekme eklenince/sırası değişince kırılmaz).
// `index` parametresi geriye uyum için alınır ama kaydedilmez.
const raporFavoriDegistir = (key, _index, ad) => {
  const mevcut = favoriRaporlar.value.findIndex((r) => r.key === key)
  if (mevcut > -1) {
    favoriRaporlar.value.splice(mevcut, 1)
  } else {
    favoriRaporlar.value.push({ key, ad, tarih: tarihAraligi.value ? [...tarihAraligi.value] : null })
  }
  safeSet(FAVORI_ANAHTAR, favoriRaporlar.value)
}

// Genel bakış kartındaki yıldız: aynı tek değiştirme noktasını kullanır.
// (İçerik başlığındaki yıldızla aynı anda görünmez; katmanlar birbirini dışlar.)
const kartFavoriDegistir = (r) => raporFavoriDegistir(r.key, r.index, r.ad)

const sonRaporlariGuncelle = (key) => {
  if (!key) return
  sonRaporlar.value = [key, ...sonRaporlar.value.filter((k) => k !== key)].slice(0, SON_RAPOR_SAYISI)
  safeSet(SON_RAPORLAR_ANAHTAR, sonRaporlar.value)
}

const sonRaporKartlari = computed(() =>
  sonRaporlar.value
    .map((k) => RAPOR_SEKMELERI.value.find((s) => s.key === k))
    .filter(Boolean)
)

const icerikBasliginaOdaklan = async () => {
  await nextTick()
  const el = baslikEl.value
  if (!el) return
  el.focus?.({ preventScroll: true })
  const azalt = typeof window !== 'undefined' && window.matchMedia?.('(prefers-reduced-motion: reduce)')?.matches
  el.scrollIntoView?.({ behavior: azalt ? 'auto' : 'smooth', block: 'start' })
}

// Rapor açmanın tek kapısı: nav, kart, son kullanılan çipi ve mobil Select
// buradan geçer; son kullanılan listesi tek yerde güncellenir.
const raporAc = (r) => {
  const hedef = RAPOR_SEKMELERI.value.find((s) => s.key === r?.key) || r
  if (!hedef) return
  if (hedef.path) {
    router.push(hedef.path)
    return
  }
  const ayniSekme = !genelBakis.value && hedef.index === aktifSekme.value
  if (hedef.index != null) {
    genelBakis.value = false
    aktifSekme.value = hedef.index
  }
  sonRaporlariGuncelle(hedef.key)
  // Aynı rapora geri dönüldüğünde sekme izleyicisi çalışmaz; odağı elle ver.
  if (ayniSekme) icerikBasliginaOdaklan()
}

const genelBakisaDon = async () => {
  genelBakis.value = true
  await nextTick()
  const el = merkezEl.value
  if (!el) return
  el.focus?.({ preventScroll: true })
  el.scrollIntoView?.({ behavior: 'auto', block: 'start' })
}

const git = (yol) => router.push(yol)

// Mobil Select "Genel Bakış" + 10 raporu tek listede sunar; değer olarak
// sekme indeksi, genel bakış için 'genelBakis' sentinel'i kullanılır.
const MOBIL_SECENEKLER = computed(() => [
  { key: 'genelBakis', index: 'genelBakis', ad: t('raporlar.genelBakis') },
  ...RAPOR_SEKMELERI.value
])

const mobilSecim = computed({
  get: () => (genelBakis.value ? 'genelBakis' : aktifSekme.value),
  set: (deger) => {
    if (deger === 'genelBakis') {
      genelBakisaDon()
      return
    }
    const hedef = RAPOR_SEKMELERI.value.find((s) => s.index === deger)
    if (hedef) raporAc(hedef)
    else aktifSekme.value = deger
  }
})

const MERKEZ_GRUP_ACIKLAMALARI = computed(() => ({
  finans: t('raporlar.grupFinansAciklama'),
  stok: t('raporlar.grupStokAciklama'),
  genel: t('raporlar.grupGenelAciklama')
}))

// Genel bakış kartları nav ile AYNI filtreyi kullanır: arama tek yerde.
const merkezGruplari = computed(() =>
  filtreliNavGruplari.value.map((g) => ({
    key: g.key,
    baslik: g.baslik,
    aciklama: MERKEZ_GRUP_ACIKLAMALARI.value[g.key] || '',
    raporlar: g.bolumler
  }))
)

const durumTarih = computed(() => {
  const v = tarihAraligi.value
  if (Array.isArray(v) && v.length === 2 && v[0] && v[1]) {
    return `${formatDate(v[0])} – ${formatDate(v[1])}`
  }
  return t('raporlar.tumDonemler')
})

// KpiKart'ın hafif karşılığı: sayaç/sparkline yok, tek satır etiket + değer.
const durumKartlari = computed(() => [
  { key: 'favori', ikon: 'pi pi-star', etiket: t('raporlar.durumFavori'), deger: favoriRaporlar.value.length },
  { key: 'son', ikon: 'pi pi-history', etiket: t('raporlar.durumSonKullanilan'), deger: sonRaporlar.value.length },
  { key: 'tarih', ikon: 'pi pi-calendar', etiket: t('raporlar.durumTarih'), deger: durumTarih.value },
  { key: 'doviz', ikon: 'pi pi-dollar', etiket: t('raporlar.durumParaBirimi'), deger: dovizStore.aktifParaBirimi || 'TRY' }
])

const favoriAc = (r) => {
  const hedef = RAPOR_SEKMELERI.value.find((s) => s.key === r.key)
  if (hedef?.path) {
    router.push(hedef.path)
    return
  }
  // key -> güncel sekme index'i; eski (index'li) kayıtlar için fallback.
  genelBakis.value = false
  if (hedef && hedef.index != null) aktifSekme.value = hedef.index
  else if (r.index != null) aktifSekme.value = r.index
  if (r.tarih) tarihAraligi.value = [...r.tarih]
  sonRaporlariGuncelle(r.key)
}

const ekstreKart = ref(null)
const ggKart = ref(null)

const epostaDialog = ref(false)
const epostaAlici = ref('')
const epostaGonderiliyor = ref(false)
const epostaBekleyen = ref(null)

const epostaGonder = (baslik, raporAdi, pdfIstek) => {
  if (!pdfIstek) {
    toast.add({ severity: 'info', summary: t('raporlar.paylasim'), detail: t('raporlar.epostaPaylasilacak', { rapor: raporAdi }), life: 4000 })
    return
  }
  epostaBekleyen.value = { baslik, raporAdi, pdfIstek }
  epostaAlici.value = ''
  epostaDialog.value = true
}

const epostaGonderOnayla = async () => {
  const alici = (epostaAlici.value || '').trim()
  if (!alici || !alici.includes('@')) {
    toastBildirim.hata(t('raporlar.gecersizEposta'))
    return
  }
  const bekleyen = epostaBekleyen.value
  if (!bekleyen?.pdfIstek) return
  epostaGonderiliyor.value = true
  try {
    const res = await bekleyen.pdfIstek()
    await raporAPI.epostaGonderPdf(res.data, alici, bekleyen.raporAdi || bekleyen.baslik, `${bekleyen.raporAdi || 'rapor'}.pdf`)
    toastBildirim.basarili(t('raporlar.epostaGonderildi'))
    epostaDialog.value = false
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('raporlar.epostaHata'))
  } finally {
    epostaGonderiliyor.value = false
  }
}

const ekstreCariId = ref(null)
const ekstreBas = ref(new Date(new Date().getFullYear(), 0, 1))
const ekstreBit = ref(new Date())
const ekstreData = ref(null)
const ekstreLoading = ref(false)

const ggBas = ref(new Date(new Date().getFullYear(), 0, 1))
const ggBit = ref(new Date())
const ggData = ref(null)
const ggLoading = ref(false)

const kdvBas = ref(new Date(new Date().getFullYear(), 0, 1))
const kdvBit = ref(new Date())
const kdvData = ref(null)
const kdvLoading = ref(false)

// Yaşlandırma referans tarihi (gecikme günleri buna göre hesaplanır).
const yasReferansTarih = ref(new Date())
const yasData = ref(null)
const yasLoading = ref(false)

// Kova anahtarları backend ile aynı sırada ve aynı adlarla. Backend kova
// etiketlerini Türkçe sabit metin olarak döndürüyordu; EN kullanıcısı "0-30 Gün"
// görüyordu. Artık anahtar gönderiliyor, etiket burada çevriliyor.
const YAS_KOVALARI = ['VADEDI_GELMEMIS', 'GUN_0_30', 'GUN_31_60', 'GUN_61_90', 'GUN_90_PLUS']
// Sunucu kova sırasını da gönderiyor; bilinmeyen bir kova eklendiyse rapor boş
// görünmesin diye varsayılan sıraya düşülür.
const yasKovalar = computed(() => {
  const sirali = yasData.value?.ozet?.kovaSirasi
  return Array.isArray(sirali) && sirali.length ? sirali : YAS_KOVALARI
})

/** Kovanın toplam içindeki payı; küçük kovalarda sütunu doldurmaz. */
const yasOzetPay = (kova) => {
  const toplam = Number(yasData.value?.ozet?.toplam ?? 0)
  if (!toplam) return ''
  const pay = (Number(yasData.value?.ozet?.kovalar?.[kova] ?? 0) / toplam) * 100
  return pay < 0.1 ? '' : `%${pay.toFixed(1)}`
}

/** Kova hücresi: boşsa sessiz, gecikmişse risk rengi. */
const kovaDegerSinif = (kova, satir) => {
  const tutar = Number(satir?.kovalar?.[kova] ?? 0)
  if (!tutar) return 'kova-bos'
  if (kova === 'VADEDI_GELMEMIS') return ''
  if (kova === 'GUN_90_PLUS') return 'risk-yuksek'
  if (kova === 'GUN_61_90') return 'risk-orta'
  return 'risk-az'
}

// Temsilci performansı (sekme 9) `RaporTemsilci.vue` bileşenine taşındı.

const ckBas = ref(new Date(new Date().getFullYear(), 0, 1))
const ckBit = ref(new Date())
const ckData = ref(null)
const ckLoading = ref(false)
const ckKart = ref(null)

// Tedarikçi (5), ürün kârlılığı (6) ve nakit akışı (7) sekmeleri ayrı
// bileşenlere (RaporTedarikciUrunler / RaporUrunKarlilik / RaporNakitAkisi)
// taşındı; her biri kendi verisini kendi yükler.

// Boş durum eşikleri: veri geldi ama içinde kayıt yoksa tablo/grafik yerine
// tek tip EmptyState gösterilir.
const ggVeriVar = computed(() => {
  const d = ggData.value
  if (!d) return false
  if (Array.isArray(d.aylikDagilim) && d.aylikDagilim.length > 0) return true
  return [d.toplamGelir, d.toplamGider, d.netKarZarar].some((deger) => Number(deger) !== 0)
})
const kdvVeriVar = computed(() => {
  const d = kdvData.value
  if (!d) return false
  return [d.toplamKdvCikis, d.toplamKdvGiris, d.kdvFarki].some((deger) => Number(deger) !== 0)
})
const ckVeriVar = computed(() => (ckData.value?.satirlar?.length || 0) > 0)

const yilBasi = () => new Date(new Date().getFullYear(), 0, 1)
const bugun = () => new Date()

/** Chart.js tooltip'i tema yuzeyi/metni ile iki temada okunur kalir. */
const tooltipAyarlari = (paletDeger, labelCallback) => ({
  backgroundColor: paletDeger.yuzey,
  titleColor: paletDeger.metinBirincil,
  bodyColor: paletDeger.metin,
  borderColor: paletDeger.izgara,
  borderWidth: 1,
  padding: 10,
  callbacks: { label: labelCallback }
})

const paraBirimi = computed(() => dovizStore.aktifParaBirimi || 'TRY')
const dovizCevir = (v) => {
  const deger = Number(v) || 0
  const birim = paraBirimi.value
  return birim !== 'TRY' ? dovizStore.convert(deger, 'TRY', birim) : deger
}

/** Eksen tiklerinde tam tutar yerine kisa sayi ("1,4 Mn"). */
const eksenEtiketi = (deger) => formatCompactPara(dovizCevir(deger), paraBirimi.value, { sembol: false })

const barOpt = computed(() => {
  const paletDeger = palet.value
  return {
    responsive: true,
    maintainAspectRatio: false,
    plugins: {
      legend: { display: false },
      tooltip: tooltipAyarlari(paletDeger, (ctx) => {
        const tutar = formatCurrency(ctx.raw)
        return ctx.dataset?.label ? `${ctx.dataset.label}: ${tutar}` : tutar
      })
    },
    scales: {
      y: {
        beginAtZero: true,
        grid: { color: paletDeger.izgara },
        ticks: {
          color: paletDeger.metin,
          callback: (v) => eksenEtiketi(v)
        }
      },
      x: {
        grid: { display: false },
        ticks: { color: paletDeger.metin, autoSkip: true, maxRotation: 45 }
      }
    }
  }
})

const doughnutOpt = computed(() => ({
  responsive: true,
  maintainAspectRatio: false,
  plugins: {
    legend: lejant(),
    tooltip: tooltipAyarlari(palet.value, (ctx) => `${ctx.label}: ${formatCurrency(ctx.raw)}`)
  }
}))

/** Aylik seride birden fazla yil varsa etikete yili ekler. */
const aylikEtiketler = (liste) => {
  const yillar = new Set(
    liste
      .map((x) => String(x?.ay || '').slice(0, 4))
      .filter((y) => /^\d{4}$/.test(y))
  )
  const yilGerekli = yillar.size > 1
  return liste.map((x) => formatAyKisa(x?.ay, { yil: yilGerekli }))
}

const ggChartData = computed(() => {
  const liste = ggData.value?.aylikDagilim || []
  return {
    labels: aylikEtiketler(liste),
    datasets: [{
      label: t('raporlar.netTutar'),
      data: liste.map((x) => Number(x.net) || 0),
      backgroundColor: liste.map((x) => ((Number(x.net) || 0) < 0 ? renkler.value.kirmizi : renkler.value.yesil)),
      borderRadius: 4
    }]
  }
})

const ggGrafikVar = computed(() => ggChartData.value.labels.length > 0)

const kdvChartData = computed(() => {
  const d = kdvData.value
  return {
    labels: [t('raporlar.cikisKdvSatis'), t('raporlar.girisKdvAlis')],
    datasets: [{
      data: [Number(d?.toplamKdvCikis) || 0, Number(d?.toplamKdvGiris) || 0],
      backgroundColor: [renkler.value.mavi, renkler.value.amber],
      borderWidth: 0
    }]
  }
})

const ckChartData = computed(() => {
  const liste = (ckData.value?.satirlar || []).slice(0, 10)
  return {
    labels: liste.map((x) => x.cariAd),
    datasets: [{
      label: t('raporlar.kar'),
      data: liste.map((x) => Number(x.kar) || 0),
      backgroundColor: liste.map((x) => ((Number(x.kar) || 0) < 0 ? renkler.value.kirmizi : renkler.value.yesil)),
      borderRadius: 4
    }]
  }
})

const ckGrafikVar = computed(() => ckChartData.value.labels.length > 0)

// ÜST tarih aralığını sekmenin kendi filtresine uygular (tek yetkili kaynak).
// 0 cari ekstre, 1 gelir/gider, 2 kdv, 4 cari kârlılık çift tarih;
// 3 yaşlandırma tek referans tarihi kullanır (bitiş tarihi).
// 9 temsilci artık kendi bileşeninde `tarihAraligi` prop'u ile uygular.
const tarihAraliginiUygula = (idx) => {
  const v = tarihAraligi.value
  if (!v || v.length !== 2 || !v[0]) return
  const [bas, bit] = v
  if (idx === 0) { ekstreBas.value = bas; ekstreBit.value = bit }
  else if (idx === 1) { ggBas.value = bas; ggBit.value = bit }
  else if (idx === 2) { kdvBas.value = bas; kdvBit.value = bit }
  else if (idx === 3) { yasReferansTarih.value = bit }
  else if (idx === 4) { ckBas.value = bas; ckBit.value = bit }
}

watch(tarihAraligi, () => {
  // Tarih değişince aktif sekmenin filtresini güncelle ve yeniden yükle.
  tarihAraliginiUygula(aktifSekme.value)
  sekmeYukle(aktifSekme.value)
})

const formatDateForApi = (d) => {
  if (!d) return ''
  return getLocalDateString(d)
}

// Cari ekstre filtresi sunucu aramali. Once `getAllCariHesaplar()` ile ilk 50
// kayit cekiliyordu; 50. kayittan sonraki bir cari icin ekstre raporu hic
// uretilemiyordu (secim zorunlu, dropdown filtresizdi).
const { oneriler: cariOnerileri, ara: cariAra, hemenAra: cariOnerileriYukle, yukleniyor: cariOnerileriYukleniyor } =
  useCariOnerileri()

onMounted(async () => {
  try {
    await cariOnerileriYukle()
  } catch {
    /* cari listesi yuklenemezse rapor sekmeleri yine de acilir */
  }
  sekmeYukle(aktifSekme.value)
})

// Raporları yalnızca ilgili sekme açıldığında yükle (ilk açılışta donmayı önler).
// 5/6/7/9 sekmeleri kendi bileşenlerinde (v-if ile) açılışta yükler.
const sekmeYukle = (idx) => {
  // Sekmeye girerken üst tarih aralığı seçiliyse onu uygula (tek yetkili kaynak).
  tarihAraliginiUygula(idx)
  if (idx === 1) getGelirGider()
  else if (idx === 2) getKdv()
  else if (idx === 3) getYaslandirma()
  else if (idx === 4) getCariKarlilik()
}

watch(aktifSekme, (idx) => {
  sekmeYukle(idx)
  // Bölüm değişince içerik başlığına odaklan ve yumuşak kaydır: ekran okuyucu
  // yeni bölümün adını duyar, görsel kullanıcı listenin başına döner.
  icerikBasliginaOdaklan()
})

const getCariEkstre = async () => {
  if (!ekstreCariId.value) {
    toastBildirim.uyari(t('raporlar.cariHesapSeciniz'))
    return
  }
  ekstreLoading.value = true
  try {
    const r = await raporAPI.cariEkstre({
      cariHesapId: ekstreCariId.value,
      baslangic: formatDateForApi(ekstreBas.value),
      bitis: formatDateForApi(ekstreBit.value)
    })
    ekstreData.value = r.data
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || err?.message || t('raporlar.cariEkstreHata'))
    ekstreData.value = null
  } finally {
    ekstreLoading.value = false
  }
}

const getGelirGider = async () => {
  ggLoading.value = true
  try {
    const r = await raporAPI.gelirGider({
      baslangic: formatDateForApi(ggBas.value),
      bitis: formatDateForApi(ggBit.value)
    })
    ggData.value = r.data
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || err?.message || t('raporlar.gelirGiderHata'))
    ggData.value = null
  } finally {
    ggLoading.value = false
  }
}

const getKdv = async () => {
  kdvLoading.value = true
  try {
    const r = await raporAPI.kdv({
      baslangic: formatDateForApi(kdvBas.value),
      bitis: formatDateForApi(kdvBit.value)
    })
    kdvData.value = r.data
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || err?.message || t('raporlar.kdvHata'))
    kdvData.value = null
  } finally {
    kdvLoading.value = false
  }
}

const getYaslandirma = async () => {
  yasLoading.value = true
  try {
    const params = {}
    if (yasReferansTarih.value) params.referansTarih = formatDateForApi(yasReferansTarih.value)
    const r = await raporAPI.yaslandirma(params)
    yasData.value = r.data
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || err?.message || t('raporlar.yaslandirmaHata'))
    yasData.value = null
  } finally {
    yasLoading.value = false
  }
}

// Dışa aktarılan PDF/Excel, ekrandaki para birimiyle aynı olmalı: seçili birim
// TRY değilse `doviz` parametresi backend'e gönderilir ve tutarlar çevrilir.
const dovizParam = () => {
  const k = dovizStore.aktifParaBirimi
  return k && k !== 'TRY' ? { doviz: k } : {}
}

const yaslandirmaPdfIndir = () => {
  const params = { ...dovizParam() }
  if (yasReferansTarih.value) params.referansTarih = formatDateForApi(yasReferansTarih.value)
  pdfIndir(raporAPI.yaslandirmaPdf(params), `yaslandirma-${formatDateForApi(yasReferansTarih.value)}.pdf`)
}

const getCariKarlilik = async () => {
  ckLoading.value = true
  try {
    const r = await raporAPI.cariKarlilik({
      baslangic: formatDateForApi(ckBas.value),
      bitis: formatDateForApi(ckBit.value)
    })
    ckData.value = r.data
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || err?.message || t('raporlar.cariKarlilikHata'))
    ckData.value = null
  } finally {
    ckLoading.value = false
  }
}

// "Filtreleri temizle" varsayılan döneme döner. Cari ekstrede seçili hesap
// korunur (kullanıcı bağlamı kaybolmasın), dönem genişletilip rapor yenilenir.
const ekstreFiltreleriTemizle = () => {
  ekstreBas.value = yilBasi()
  ekstreBit.value = bugun()
  if (ekstreCariId.value) getCariEkstre()
  else ekstreData.value = null
}

const ggFiltreleriTemizle = () => {
  ggBas.value = yilBasi()
  ggBit.value = bugun()
  getGelirGider()
}

const kdvFiltreleriTemizle = () => {
  kdvBas.value = yilBasi()
  kdvBit.value = bugun()
  getKdv()
}

const yasFiltreleriTemizle = () => {
  yasReferansTarih.value = bugun()
  getYaslandirma()
}

const ckFiltreleriTemizle = () => {
  ckBas.value = yilBasi()
  ckBit.value = bugun()
  getCariKarlilik()
}

const pdfIndir = async (istek, dosyaAdi) => {
  try {
    const res = await istek
    const url = window.URL.createObjectURL(new Blob([res.data], { type: 'application/pdf' }))
    const link = document.createElement('a')
    link.href = url
    link.download = dosyaAdi
    document.body.appendChild(link)
    link.click()
    link.remove()
    setTimeout(() => window.URL.revokeObjectURL(url), 60000)
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('raporlar.pdfIndirilemedi'))
  }
}

const ekstrePdfIstek = () =>
  raporAPI.cariEkstrePdf({
    cariHesapId: ekstreCariId.value,
    baslangic: formatDateForApi(ekstreBas.value),
    bitis: formatDateForApi(ekstreBit.value),
    ...dovizParam()
  })

const ggPdfIstek = () =>
  raporAPI.gelirGiderPdf({
    baslangic: formatDateForApi(ggBas.value),
    bitis: formatDateForApi(ggBit.value),
    ...dovizParam()
  })

const ekstrePdfIndir = () => pdfIndir(ekstrePdfIstek(), 'cari-ekstre.pdf')

const ggPdfIndir = () => pdfIndir(ggPdfIstek(), 'gelir-gider.pdf')

const ckPdfIndir = () =>
  pdfIndir(
    raporAPI.cariKarlilikPdf({
      baslangic: formatDateForApi(ckBas.value),
      bitis: formatDateForApi(ckBit.value),
      ...dovizParam()
    }),
    'cari-karlilik.pdf'
  )

// Vade riski renklendirmesi makine-okunur gun alanindan hesaplanir. Yaşlandirma
// sekmesi artık kova anahtarlariyla çalisiyor (`GUN_0_30` ... `GUN_90_PLUS`),
// hücre rengi kova üzerinden seçiliyor; `vadeRiskSinifi` yalnızca maksimum
// gecikme günü rozeti içinde kullanılır.

const formatCurrency = (v) => formatPara(dovizCevir(v), paraBirimi.value)

// Ekstre türü etiketi. Defter artık fatura/iade kaynaklı satırları ayrı türlerle
// taşıyor (SATIS_FATURA, ALIS_FATURA, SATIS_IADE, ALIS_IADE) ve elle alacak
// kaydı ALACAK olarak geliyor; eşleme ortak yardımcıdan alınır. `alimFatura`
// anahtarı geriye dönük uyumluluk için korunur.
const EKSTRE_TUR_ANAHTARLARI = { ...CARI_TUR_ANAHTARLARI, ALIS_FATURA: 'alimFatura' }
const ekstreTurLabel = (tur) => {
  const kod = cariTurKodu(tur)
  const anahtar = EKSTRE_TUR_ANAHTARLARI[kod]
  return anahtar ? t(`raporlar.${anahtar}`) : kod || '-'
}

// Rozet rengi satırın yönünü gösterir: alacak yönü (TAHSILAT, ALACAK,
// ALIS_FATURA, SATIS_IADE) yeşil, borç yönü (ODEME, BORC, SATIS_FATURA,
// ALIS_IADE) kırmızı.
const ekstreTurSinif = (tur) => cariRozetSinifi(tur)

// Tabloya devir (ilk) ve kapanis (son) satirlari eklenir.
const ekstreSatirlari = computed(() => {
  const d = ekstreData.value
  if (!d) return []
  // Hareket yoksa devir/kapanis satirlari eklenmez: aksi halde tablo hic bos
  // gorunmedigi icin "hareket yok" mesaji asla tetiklenmiyordu.
  if (!d.hareketler || d.hareketler.length === 0) return []
  const rows = [{ tur: 'DEVIR', tarih: null, aciklama: t('raporlar.devir'), borc: null, alacak: null, yuruyenBakiye: d.donemBasBakiye }]
  for (const h of d.hareketler) rows.push(h)
  rows.push({ tur: 'KAPANIS', tarih: null, aciklama: t('raporlar.kapanis'), borc: d.toplamBorc, alacak: d.toplamAlacak, yuruyenBakiye: d.donemSonBakiye })
  return rows
})

const ekstreCsvIndir = () => {
  const d = ekstreData.value
  if (!d) return
  // Tablo ile CSV ayni sutunlari icermeli; aksi halde indirilen dosya ekrandaki
  // rapordan farkli olur (fatura no ve vade tabloya eklendi).
  const basliklar = ['Tarih', 'Tur', 'Aciklama', 'Fatura No', 'Vade', 'Borc', 'Alacak', 'Bakiye']
  // CSV de ekrandaki para birimiyle aynı olsun.
  const csvDoviz = (v) => {
    if (v == null || v === '') return ''
    const birim = dovizStore.aktifParaBirimi
    if (birim === 'TRY') return v
    return dovizStore.convert(Number(v), 'TRY', birim).toFixed(2)
  }
  const satirlar = ekstreSatirlari.value.map((s) => [
    s.tarih ? formatDate(s.tarih) : '',
    ekstreTurLabel(s.tur),
    (s.aciklama || '').replace(/;/g, ','),
    s.faturaNumarasi || '',
    s.vadeTarihi ? formatDate(s.vadeTarihi) : '',
    csvDoviz(s.borc),
    csvDoviz(s.alacak),
    csvDoviz(s.yuruyenBakiye)
  ])
  const csv = [basliklar, ...satirlar].map((r) => r.join(';')).join('\n')
  const blob = new Blob(['﻿' + csv], { type: 'text/csv;charset=utf-8;' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = `cari-ekstre-${d.cariAd || ''}.csv`
  a.click()
  URL.revokeObjectURL(url)
}

import { formatTarih as formatDate, formatAyKisa, formatCompactPara, formatPara, getLocalDateString, vadeRiskSinifi } from '../utils/format.js'
</script>

<style scoped>
.raporlar-container {
  padding: 0;
  max-width: 100%;
}
/* Sol dikey rapor menusu + icerik */
.raporlar-duzen {
  display: grid;
  grid-template-columns: 260px minmax(0, 1fr);
  gap: var(--space-7);
  align-items: start;
}
.raporlar-kenar {
  min-width: 0;
  position: sticky;
  top: var(--space-4);
}
.raporlar-nav {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  padding: var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-card);
  max-height: calc(100dvh - 2 * var(--space-7));
  overflow-y: auto;
  overscroll-behavior: contain;
}
/* Arama kutusu: buyuteci/gecis cizgisi/odak halkasi/temizleme dugmesi
   app.css'teki "Arama kutulari - tek gorsel dil" blogunda ortak `.arama-kutu`
   diliyle tanimli (ikon solda ayri oge, input cercevesiz). Dolgu kurallari
   `layer(app)` icindeki `.p-inputtext { padding ... !important }` karsisinda
   yalniz orada gecerli; burada `!important` tekrar etmek calismaz. */
.rapor-arama {
  margin-bottom: var(--space-3);
}
/* Temizleme dugmesi akista durur (absolute degil): input metninin uzerine
   binmez ve native arama `x`'i app.css'te gizlendigi icin tek ikon kalir. */
.rapor-arama-temizle {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex: 0 0 auto;
  width: 32px;
  height: 32px;
  border: none;
  border-radius: var(--radius-sm);
  background: transparent;
  color: var(--text-muted);
  cursor: pointer;
}
.rapor-arama-temizle:hover {
  background: var(--accent-soft);
  color: var(--accent-text);
}
.raporlar-nav-grup {
  padding: var(--space-3) var(--space-4) var(--space-1);
  font-size: var(--font-2xs);
  font-weight: 700;
  letter-spacing: 0.06em;
  text-transform: uppercase;
  color: var(--text-muted);
}
.raporlar-nav-oge {
  display: flex;
  align-items: center;
  gap: var(--space-4);
  width: 100%;
  min-height: 44px;
  padding: var(--space-3) var(--space-4);
  border: none;
  border-radius: var(--radius-md);
  background: transparent;
  color: var(--text-secondary);
  font-size: var(--font-md);
  font-weight: 500;
  cursor: pointer;
  text-align: left;
  transition: background 0.15s ease, color 0.15s ease;
}
.raporlar-nav-oge > i:first-child {
  font-size: var(--font-lg);
  color: var(--text-muted);
  flex-shrink: 0;
}
.raporlar-nav-oge > span {
  flex: 1;
  min-width: 0;
}
.raporlar-nav-oge:hover {
  background: var(--accent-soft);
  color: var(--accent-text);
}
.raporlar-nav-oge:hover > i:first-child {
  color: var(--accent-text);
}
.raporlar-nav-oge.aktif {
  background: var(--accent-soft);
  color: var(--accent-text);
  font-weight: 700;
  box-shadow: inset 3px 0 0 var(--accent);
}
.raporlar-nav-oge.aktif > i:first-child {
  color: var(--accent-text);
}
.raporlar-nav-bos {
  margin: var(--space-4);
  font-size: var(--font-md);
  color: var(--text-muted);
}
/* Genel Bakış girişi: katalogdan önce, tek satır, diğer öğelerle aynı ritim. */
.raporlar-nav-oge--merkez {
  margin-bottom: var(--space-2);
  color: var(--text-primary);
  font-weight: 600;
}
/* ---------- Genel Bakış / Rapor Merkezi ---------- */
.merkez {
  display: flex;
  flex-direction: column;
  gap: var(--space-7);
}
.merkez-giris {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.merkez-baslik {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  margin: 0;
  font-size: var(--font-2xl);
  font-weight: 600;
  letter-spacing: -0.02em;
  color: var(--text-primary);
}
.merkez-baslik:focus {
  outline: none;
}
.merkez-baslik:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: var(--space-1);
  border-radius: var(--radius-sm);
}
.merkez-baslik i {
  color: var(--accent-text);
  font-size: var(--font-xl);
}
.merkez-aciklama {
  margin: 0;
  max-width: 72ch;
  font-size: var(--font-md);
  line-height: 1.55;
  color: var(--text-secondary);
}
.merkez-duzen {
  display: flex;
  flex-direction: column;
  gap: var(--space-5);
}
.merkez-durumlar {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(min(200px, 100%), 1fr));
  gap: var(--space-5);
}
/* KpiKart'ın hafif karşılığı: animasyon yok, tek etiket + tek değer. */
.merkez-durum {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  padding: var(--space-5);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-card);
}
.merkez-durum-ust {
  display: inline-flex;
  align-items: center;
  gap: var(--space-3);
  min-width: 0;
}
.merkez-durum-ikon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex: 0 0 auto;
  width: calc(var(--space-8) + var(--space-1));
  height: calc(var(--space-8) + var(--space-1));
  border-radius: var(--radius-md);
  background: var(--accent-soft);
  color: var(--accent-text);
  font-size: var(--font-md);
}
.merkez-durum-etiket {
  font-size: var(--font-2xs);
  font-weight: var(--weight-bold);
  letter-spacing: 0.06em;
  text-transform: uppercase;
  color: var(--text-muted);
  min-width: 0;
}
.merkez-durum-deger {
  font-size: var(--font-xl);
  font-weight: var(--weight-bold);
  letter-spacing: -0.01em;
  line-height: 1.25;
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
  overflow-wrap: anywhere;
}
.merkez-son-bolum {
  padding: var(--space-5);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-card);
}
.rapor-sube-kapsam {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  align-self: flex-start;
  margin-bottom: var(--space-3);
  padding: var(--space-1) var(--space-3);
  border: 1px solid var(--info-border, var(--border));
  border-radius: var(--radius-sm);
  background: var(--info-soft, var(--bg-secondary));
  color: var(--info-text, var(--text-secondary));
  font-size: var(--font-sm);
}
.maliyet-veri-uyari {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-2);
  margin-bottom: var(--space-3);
  padding: var(--space-2) var(--space-3);
  border: 1px solid var(--warning-border, var(--border));
  border-radius: var(--radius-sm);
  background: var(--warning-soft);
  color: var(--warning-text);
  font-size: var(--font-sm);
}
.merkez-bolum-baslik {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  margin: 0 0 var(--space-4);
  font-size: var(--font-lg);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
}
.merkez-bolum-baslik i {
  color: var(--accent-text);
  font-size: var(--font-md);
}
.merkez-son {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-3);
}
.merkez-son-oge {
  display: inline-flex;
  align-items: center;
  gap: var(--space-3);
  min-height: 44px;
  padding: var(--space-3) var(--space-5);
  border: 1px solid var(--border);
  border-radius: var(--radius-pill);
  background: transparent;
  color: var(--text-secondary);
  font-size: var(--font-md);
  font-weight: var(--weight-medium);
  cursor: pointer;
  transition: border-color var(--dur-fast) var(--ease-standard),
    background var(--dur-fast) var(--ease-standard), color var(--dur-fast) var(--ease-standard);
}
.merkez-son-oge i {
  color: var(--accent-text);
  font-size: var(--font-md);
}
.merkez-son-oge:hover {
  border-color: var(--accent-border);
  background: var(--accent-soft);
  color: var(--accent-text);
}
.merkez-son-oge:focus-visible,
.merkez-kart-govde:focus-visible,
.merkez-kart-favori:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.merkez-bos {
  margin: var(--space-2) 0 0;
  font-size: var(--font-md);
  line-height: 1.55;
  color: var(--text-muted);
}
.merkez-bos--orta {
  margin: 0;
  padding: var(--space-8);
  text-align: center;
}
.merkez-kategori {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.merkez-kategori-ust {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.merkez-kategori-ad {
  margin: 0;
  font-size: var(--font-xl);
  font-weight: var(--weight-semibold);
  letter-spacing: -0.01em;
  color: var(--text-primary);
}
.merkez-kategori-sayi {
  padding: var(--space-1) var(--space-3);
  border-radius: var(--radius-pill);
  background: var(--accent-soft);
  color: var(--accent-text);
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  white-space: nowrap;
}
.merkez-kategori-aciklama {
  margin: 0;
  max-width: 70ch;
  font-size: var(--font-md);
  line-height: 1.5;
  color: var(--text-secondary);
}
.merkez-kartlar {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(min(240px, 100%), 1fr));
  gap: var(--space-5);
  margin-top: var(--space-4);
}
.merkez-kart {
  position: relative;
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-card);
  transition: border-color var(--dur-fast) var(--ease-standard),
    box-shadow var(--dur-fast) var(--ease-standard);
}
.merkez-kart:hover {
  border-color: var(--accent-border);
  box-shadow: var(--elev-1);
}
.merkez-kart-govde {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: var(--space-2);
  width: 100%;
  padding: var(--space-5);
  /* Yıldız alanı: kart metni yıldızın altına akmaz. */
  padding-right: calc(var(--space-8) + var(--space-6));
  border: none;
  border-radius: var(--radius-lg);
  background: transparent;
  color: inherit;
  text-align: left;
  cursor: pointer;
}
.merkez-kart-ikon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: calc(var(--space-8) + var(--space-3));
  height: calc(var(--space-8) + var(--space-3));
  border-radius: var(--radius-md);
  background: var(--accent-soft);
  color: var(--accent-text);
  font-size: var(--font-lg);
}
.merkez-kart-ad {
  font-size: var(--font-lg);
  font-weight: var(--weight-semibold);
  line-height: 1.35;
  color: var(--text-primary);
}
.merkez-kart-aciklama {
  font-size: var(--font-xs);
  line-height: 1.5;
  color: var(--text-secondary);
}
.merkez-kart-cagri {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  margin-top: var(--space-1);
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  color: var(--accent-text);
}
.merkez-kart-cagri i {
  font-size: var(--font-2xs);
  transition: transform var(--dur-fast) var(--ease-standard);
}
.merkez-kart-govde:hover .merkez-kart-cagri i {
  transform: translateX(2px);
}
.merkez-kart-favori {
  position: absolute;
  top: var(--space-2);
  right: var(--space-2);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 44px;
  height: 44px;
  border: 1px solid transparent;
  border-radius: var(--radius-md);
  background: transparent;
  color: var(--text-muted);
  cursor: pointer;
  transition: background var(--dur-fast) var(--ease-standard), color var(--dur-fast) var(--ease-standard);
}
.merkez-kart-favori i {
  font-size: var(--font-lg);
}
.merkez-kart-favori:hover {
  background: var(--accent-soft);
  color: var(--warning-text);
}
.merkez-kart-favori.favori {
  color: var(--warning-text);
}
/* Boş durum CTA grubu: birincil temizleme + modüle geçiş. */
.bos-durum-eylemler {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: center;
  gap: var(--space-3);
}
/* Genel bakış araması: nav mobilde gizlendiği için arama kartların üstünde. */
.rapor-arama--merkez {
  display: none;
}
.rapor-mobil-secim {
  display: none;
}
/* Native sekme seridi gizli: gezinme sol menude / mobilde Select'te. */
.rapor-icerik {
  min-width: 0;
}
.rapor-icerik :deep(.p-tabview-tablist-container) {
  display: none;
}
.rapor-icerik :deep(.p-tabview-panels) {
  padding: 0;
}
.rapor-icerik-sarmal {
  min-width: 0;
}

/* Aktif rapor basligi: tek yerde baslik + aciklama + favori. */
.rapor-baslik {
  margin-bottom: var(--space-4);
  padding-bottom: var(--space-3);
  border-bottom: 1px solid var(--border);
}
.rapor-baslik-grup {
  margin: 0 0 var(--space-1);
  font-size: var(--font-2xs);
  font-weight: 700;
  letter-spacing: 0.06em;
  text-transform: uppercase;
  color: var(--text-muted);
}
.rapor-baslik-satir {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-4);
}
.rapor-baslik-ad {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  margin: 0;
  font-size: var(--font-2xl);
  font-weight: 600;
  letter-spacing: -0.02em;
  color: var(--text-primary);
}
.rapor-baslik-ad:focus {
  outline: none;
}
.rapor-baslik-ad:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: var(--space-1);
  border-radius: var(--radius-sm);
}
.rapor-baslik-ad i {
  color: var(--accent-text);
  font-size: var(--font-xl);
}
.rapor-baslik-aciklama {
  margin: var(--space-1) 0 0;
  max-width: 72ch;
  font-size: var(--font-md);
  line-height: 1.55;
  color: var(--text-secondary);
}
.rapor-favori {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex: 0 0 auto;
  width: 44px;
  height: 44px;
  border: 1px solid transparent;
  border-radius: var(--radius-md);
  background: transparent;
  color: var(--text-muted);
  cursor: pointer;
  transition: background 0.15s ease, color 0.15s ease;
}
.rapor-favori i {
  font-size: var(--font-xl);
}
.rapor-favori:hover {
  background: var(--accent-soft);
  color: var(--warning-text);
}
.rapor-favori.favori {
  color: var(--warning-text);
}
@media (max-width: 1023px) {
  .raporlar-duzen {
    grid-template-columns: minmax(0, 1fr);
    gap: var(--space-5);
  }
  .raporlar-nav {
    display: none;
  }
  .raporlar-kenar {
    position: static;
  }
  .rapor-mobil-secim {
    display: block;
  }
  .rapor-mobil-secim label {
    display: block;
    margin-bottom: var(--space-2);
    font-size: var(--font-md);
    font-weight: 600;
    color: var(--text-secondary);
  }
  .rapor-mobil-secim :deep(.p-select) {
    width: 100%;
    min-height: 44px;
  }
  /* Genel bakış araması: nav gizlendiği için arama kartların üstünde görünür. */
  .rapor-arama--merkez {
    display: flex;
    margin-bottom: 0;
  }
  /* Üst global filtreler ve Select dokunma hedefi >= 44px. */
  .raporlar-container :deep(.tarih-hizli .p-button),
  .rapor-doviz-secim :deep(.p-select) {
    min-height: 44px;
  }
}
.rapor-doviz-secim {
  display: flex;
  align-items: center;
  gap: var(--space-4);
  background: var(--bg-card);
  border: 1px solid var(--border);
  padding: var(--space-2) var(--space-5);
  border-radius: var(--radius-md);
  font-size: var(--font-md);
  font-weight: 600;
}
.rapor-doviz-dropdown {
  width: 110px;
}
.doviz-notu {
  font-size: var(--font-xs);
  color: var(--text-muted);
  max-width: 150px;
  line-height: 1.25;
}
/* Global (üst) filtreler sayfa başlığında; bu kart rapora özel filtreler.
   Geniş ekranda 2 kolon, mobilde tek kolon. */
.rapor-filtre {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-4) var(--space-6);
  align-items: end;
  margin-bottom: var(--space-6);
  background: var(--bg-card);
  border: 1px solid var(--border);
  padding: var(--space-6);
  border-radius: var(--radius-md);
}
.form-group {
  min-width: 0;
}
.form-group label {
  display: block;
  margin-bottom: var(--space-2);
  font-weight: 600;
  color: var(--text-secondary);
  font-size: var(--font-md);
}
.filtre-eylemler {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.rapor-filtre :deep(.tarih-araligi-uyari) {
  grid-column: 1 / -1;
}
.rapor-sonuc {
  margin-top: var(--space-6);
}
.favori-raporlar {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-wrap: wrap;
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  padding: var(--space-4) var(--space-5);
  margin-bottom: var(--space-5);
}
.favori-baslik {
  font-size: var(--font-md);
  font-weight: 600;
  color: var(--text-secondary);
  display: flex;
  align-items: center;
  gap: var(--space-2);
}
.favori-baslik .pi {
  color: var(--warning);
}
.rapor-bilgi {
  background: var(--bg-secondary);
  padding: 15px;
  border-radius: var(--radius-md);
  margin-bottom: 15px;
}
.rapor-bilgi h2 {
  margin: 0 0 10px 0;
  color: var(--accent-text);
}
.rapor-bilgi p {
  margin: 5px 0;
}
.ekstre-meta {
  color: var(--text-secondary);
  font-size: var(--font-md);
}
.ekstre-ozet {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 22px;
  margin: 8px 0 10px;
  font-size: var(--font-md);
  color: var(--text-secondary);
}
.ozet-kartlar {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(min(200px, 100%), 1fr));
  gap: 15px;
}
.ozet-kart {
  background: var(--bg-card);
  padding: 20px;
  border-radius: var(--radius-14);
  border: 1px solid var(--border);
  text-align: center;
}
.ozet-kart span {
  display: block;
  font-size: var(--font-md);
  color: var(--text-muted);
  margin-bottom: 8px;
}
.ozet-kart strong {
  font-size: var(--font-22);
}
.ozet-kart.gelir strong {
  color: var(--success-text);
}
.ozet-kart.gider strong {
  color: var(--danger-text);
}
.ozet-kart.kar strong {
  color: var(--success-text);
}
.ozet-kart.zarar strong {
  color: var(--danger-text);
}
.badge {
  padding: 4px 12px;
  border-radius: var(--radius-20);
  font-size: var(--font-xs);
  font-weight: bold;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  white-space: nowrap;
  line-height: 1.4;
}
.badge.tahsilat {
  background: var(--success-soft);
  color: var(--success-text);
}
.badge.odeme {
  background: var(--danger-soft);
  color: var(--danger-text);
}
.positive {
  color: var(--success-text);
  font-weight: bold;
}
.negative {
  color: var(--danger-text);
  font-weight: bold;
}
.vade-badge {
  padding: 4px 12px;
  border-radius: var(--radius-20);
  font-size: var(--font-xs);
  font-weight: bold;
}
.risk-yok {
  background: var(--success-soft);
  color: var(--success-text);
}
.risk-az {
  background: var(--warning-soft);
  color: var(--warning-text);
}
.risk-orta {
  background: var(--danger-soft);
  color: var(--danger-text);
}
.risk-yuksek {
  background: var(--danger-soft);
  color: var(--danger-text);
}
/* Yaşlandırma kova özeti: her kova bir kart, altında payı. Kartlar yatayda
   kaydırılabilir; 5 kova dar ekranda sığmaz. */
.yas-kova-ozet {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  margin-bottom: 16px;
}
.yas-kova-kart {
  flex: 1 1 150px;
  min-width: 140px;
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 12px 14px;
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-card);
}
.yas-kova-kart.toplam {
  border-color: var(--accent-text);
  background: var(--accent-soft, color-mix(in srgb, var(--blue-500) 8%, transparent));
}
.yas-kova-ad {
  font-size: var(--font-xs);
  font-weight: 600;
  color: var(--text-secondary);
  text-transform: uppercase;
  letter-spacing: 0.03em;
}
.yas-kova-tutar {
  font-size: var(--font-16);
  font-weight: 700;
  color: var(--text-primary);
}
.yas-kova-pay {
  font-size: var(--font-xs);
  color: var(--text-muted, var(--text-secondary));
}
/* Kova hücresi risk renklerini kullanır; boş hücre gürültü yaratmasın diye
   saydam bırakılır (0,00 yazmak yerine). */
.kova-bos {
  color: var(--text-muted, var(--text-secondary));
  opacity: 0.45;
}
.w-full {
  width: 100% !important;
}
.tedarikci-grup {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 700;
  color: var(--text-primary);
}
.tedarikci-grup .pi {
  color: var(--accent-text);
}
.rapor-grafik {
  position: relative;
  height: 260px;
  margin-top: 20px;
}
.rapor-grafik-daire {
  height: 240px;
  max-width: 360px;
}

/* Mobil: filtreler tek kolona iner, tablolar yatay kaydirilir, grafik kisalir. */
@media (max-width: 900px) {
  /* Sabit alt menü son içeriği kapatmasın. */
  .raporlar-container {
    padding-bottom: calc(var(--space-8) * 2 + var(--space-3));
  }
}
@media (max-width: 1150px) {
  .rapor-filtre {
    grid-template-columns: minmax(0, 1fr);
  }
}
@media (max-width: 640px) {
  .rapor-filtre {
    padding: var(--space-5);
  }
  .rapor-filtre .form-group {
    width: 100%;
  }
  /* Dokunma hedefi >= 44px. */
  .rapor-filtre :deep(.p-button),
  .rapor-filtre :deep(.p-inputtext),
  .rapor-filtre :deep(.p-select) {
    min-height: 44px;
  }
  .rapor-grafik {
    height: 220px;
  }
  .rapor-grafik-daire {
    height: 260px;
    max-width: 100%;
  }
  /* Genel bakış: durum kartları 2x2, rapor kartları tek kolon. */
  .merkez-durumlar {
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: var(--space-4);
  }
  .merkez-durum {
    padding: var(--space-4);
  }
  .merkez-durum-deger {
    font-size: var(--font-lg);
  }
  .merkez-kartlar {
    grid-template-columns: minmax(0, 1fr);
  }
  .merkez-son-bolum,
  .merkez-kart-govde {
    padding: var(--space-4);
  }
  .merkez-kart-govde {
    padding-right: calc(var(--space-8) + var(--space-4));
  }
  .bos-durum-eylemler {
    width: 100%;
  }
  .bos-durum-eylemler :deep(.p-button) {
    min-height: 44px;
    flex: 1 1 auto;
  }
}
/* Hareket azaltma: kart çağrısı oku yer değiştirmez. */
@media (prefers-reduced-motion: reduce) {
  .merkez-kart-govde:hover .merkez-kart-cagri i {
    transform: none;
  }
  .merkez-kart,
  .merkez-son-oge,
  .merkez-kart-favori {
    transition: none;
  }
}
.rapor-sonuc :deep(.p-datatable-table-container) {
  overflow-x: auto;
}
</style>
