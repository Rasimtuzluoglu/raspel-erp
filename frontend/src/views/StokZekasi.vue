<template>
  <div class="sz-sayfa">
    <PageHeader
      :title="t('stokZekasi.title')"
      :subtitle="t('stokZekasi.subtitle')"
      icon="pi pi-lightbulb"
    >
      <template #actions>
        <Button
          :label="t('stokZekasi.yenile')"
          icon="pi pi-refresh"
          outlined
          :loading="yenileniyor"
          data-test="sz-yenile"
          @click="yenile"
        />
      </template>
    </PageHeader>

    <div
      v-if="ozetHata"
      class="sz-hata-serit"
      role="alert"
      data-test="sz-genel-hata"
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
      class="sz-iskelet"
      aria-hidden="true"
    >
      <SkeletonLoader
        :count="2"
        height="72px"
      />
    </div>
    <div
      v-else
      class="sz-kpi-grid"
      data-test="sz-kpi"
    >
      <KpiKart
        :baslik="t('stokZekasi.kpiStokKalem')"
        :deger="ozet?.stokKalemSayisi ?? 0"
        icon="pi pi-box"
        :para-birimi="false"
        ton="notr"
      />
      <KpiKart
        :baslik="t('stokZekasi.kpiStokDegeri')"
        :deger="ozet?.toplamStokDegeri ?? 0"
        icon="pi pi-chart-line"
        ton="basari"
      />
      <KpiKart
        :baslik="t('stokZekasi.kpiKritik')"
        :deger="ozet?.kritikStokSayisi ?? 0"
        icon="pi pi-exclamation-triangle"
        :para-birimi="false"
        ton="tehlike"
      />
      <KpiKart
        :baslik="t('stokZekasi.kpiAktifRulo')"
        :deger="ozet?.aktifRuloSayisi ?? 0"
        icon="pi pi-sync"
        :para-birimi="false"
        ton="vurgu"
      />
      <KpiKart
        :baslik="t('stokZekasi.kpiRuloKalan')"
        :deger="ozet?.ruloKalanMiktar ?? 0"
        icon="pi pi-percentage"
        :para-birimi="false"
        ton="vurgu"
      />
      <KpiKart
        :baslik="t('stokZekasi.kpiRezerve')"
        :deger="ozet?.rezerveMiktar ?? 0"
        icon="pi pi-lock"
        :para-birimi="false"
        ton="uyari"
      />
      <KpiKart
        :baslik="t('stokZekasi.kpiAcikToplama')"
        :deger="ozet?.acikToplamaSayisi ?? 0"
        icon="pi pi-list-check"
        :para-birimi="false"
        ton="bilgi"
      />
      <KpiKart
        :baslik="t('stokZekasi.kpiAcikSayim')"
        :deger="ozet?.acikSayimOturumuSayisi ?? 0"
        icon="pi pi-list"
        :para-birimi="false"
        ton="bilgi"
      />
      <KpiKart
        :baslik="t('stokZekasi.kpiIliski')"
        :deger="ozet?.tanimliIliskiSayisi ?? 0"
        icon="pi pi-link"
        :para-birimi="false"
        ton="notr"
      />
      <KpiKart
        :baslik="t('stokZekasi.kpiLokasyon')"
        :deger="ozet?.lokasyonSayisi ?? 0"
        icon="pi pi-map-marker"
        :para-birimi="false"
        ton="notr"
      />
    </div>

    <div
      class="sz-sekmeler"
      role="tablist"
      :aria-label="t('stokZekasi.title')"
    >
      <button
        v-for="s in sekmeler"
        :id="`sz-tab-${s.id}`"
        :key="s.id"
        type="button"
        role="tab"
        class="sz-sekme"
        :class="{ 'sz-sekme--aktif': aktifSekme === s.id }"
        :aria-selected="aktifSekme === s.id ? 'true' : 'false'"
        :aria-controls="`sz-panel-${s.id}`"
        :tabindex="aktifSekme === s.id ? 0 : -1"
        :data-test="`sz-tab-${s.id}`"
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
      :id="`sz-panel-${aktifSekme}`"
      class="sz-panel"
      role="tabpanel"
      :aria-labelledby="`sz-tab-${aktifSekme}`"
    >
      <!-- GENEL -->
      <div
        v-if="aktifSekme === 'genel'"
        class="sz-icerik"
        data-test="sz-panel-genel"
      >
        <section class="sz-bolum">
          <div class="sz-bolum-ust">
            <div>
              <h2 class="sz-bolum-baslik">
                {{ t('stokZekasi.yaslandirmaBaslik') }}
              </h2>
              <p class="sz-bolum-aciklama">
                {{ t('stokZekasi.yaslandirmaAciklama') }}
              </p>
            </div>
          </div>

          <div
            v-if="yasYukleniyor"
            class="sz-bolum-iskelet"
          >
            <SkeletonLoader
              :count="3"
              height="52px"
            />
          </div>
          <template v-else>
            <div
              class="sz-aralik-grid"
              data-test="sz-yas-araliklari"
            >
              <div
                v-for="aralik in yasAralikListesi"
                :key="aralik"
                class="sz-aralik-kart"
              >
                <span class="sz-aralik-etiket">{{ aralikEtiketi(aralik) }}</span>
                <strong class="sz-aralik-deger">{{ para(yasAralikDegeri(aralik)) }}</strong>
              </div>
              <div class="sz-aralik-kart sz-aralik-kart--toplam">
                <span class="sz-aralik-etiket">{{ t('stokZekasi.yasToplamDeger') }}</span>
                <strong class="sz-aralik-deger">{{ para(yas.toplamDeger) }}</strong>
                <small class="sz-aralik-alt">
                  {{ t('stokZekasi.yasKalemSayisi') }}: {{ yas.kalemSayisi ?? 0 }}
                </small>
              </div>
            </div>

            <EmptyState
              v-if="!yas.satirlar.length"
              kompakt
              icon="pi pi-box"
              :message="t('stokZekasi.yasBos')"
            />
            <div
              v-else
              class="sz-tablo-kapsam"
            >
              <table
                class="sz-tablo"
                data-test="sz-yas-tablo"
              >
                <caption class="sr-only">
                  {{ t('stokZekasi.yaslandirmaBaslik') }}
                </caption>
                <thead>
                  <tr>
                    <th scope="col">
                      {{ t('stokZekasi.yasTabloUrun') }}
                    </th>
                    <th
                      scope="col"
                      class="sz-sayi"
                    >
                      {{ t('stokZekasi.yasTabloMiktar') }}
                    </th>
                    <th
                      scope="col"
                      class="sz-sayi"
                    >
                      {{ t('stokZekasi.yasTabloDeger') }}
                    </th>
                    <th
                      scope="col"
                      class="sz-sayi"
                    >
                      {{ t('stokZekasi.yasTabloYas') }}
                    </th>
                    <th
                      scope="col"
                      class="sz-sayi"
                    >
                      {{ t('stokZekasi.yasTabloHareketsiz') }}
                    </th>
                    <th scope="col">
                      {{ t('stokZekasi.yasTabloAralik') }}
                    </th>
                    <th scope="col">
                      {{ t('stokZekasi.yasTabloIslem') }}
                    </th>
                  </tr>
                </thead>
                <tbody>
                  <tr
                    v-for="satir in yas.satirlar"
                    :key="satir.stokId"
                  >
                    <td>
                      <strong>{{ satir.ad || '-' }}</strong>
                      <small
                        v-if="satir.stokKodu"
                        class="sz-alt-metin"
                      >{{ satir.stokKodu }}</small>
                    </td>
                    <td class="sz-sayi">
                      {{ sayiBicim(satir.miktar, 2) }} {{ satir.birim || '' }}
                    </td>
                    <td class="sz-sayi">
                      {{ para(satir.deger) }}
                    </td>
                    <td class="sz-sayi">
                      {{ satir.yasGun != null ? t('stokZekasi.gunMetni', { n: satir.yasGun }) : '-' }}
                    </td>
                    <td class="sz-sayi">
                      {{ satir.hareketsizGun != null ? t('stokZekasi.gunMetni', { n: satir.hareketsizGun }) : '-' }}
                    </td>
                    <td>
                      <Tag
                        :value="aralikEtiketi(satir.yasAraligi)"
                        :severity="aralikSeverity(satir.yasAraligi)"
                      />
                    </td>
                    <td>
                      <Button
                        :label="t('stokZekasi.hareketAc')"
                        icon="pi pi-chart-line"
                        size="small"
                        outlined
                        @click="hareketAc(satir.stokId)"
                      />
                    </td>
                  </tr>
                </tbody>
              </table>
            </div>
          </template>
        </section>
      </div>

      <!-- UYUMLULUK -->
      <div
        v-if="aktifSekme === 'uyumluluk'"
        class="sz-icerik"
        data-test="sz-panel-uyumluluk"
      >
        <section class="sz-bolum">
          <div class="sz-bolum-ust">
            <div>
              <h2 class="sz-bolum-baslik">
                {{ t('stokZekasi.iliskiBaslik') }}
              </h2>
              <p class="sz-bolum-aciklama">
                {{ t('stokZekasi.iliskiAciklama') }}
              </p>
            </div>
            <Button
              :label="t('stokZekasi.iliskiYeni')"
              icon="pi pi-plus"
              data-test="sz-iliski-yeni"
              @click="iliskiDialogAc"
            />
          </div>

          <div class="sz-arac">
            <div class="sz-alan">
              <label for="sz-iliski-tur-filtre">{{ t('stokZekasi.iliskiTur') }}</label>
              <Select
                v-model="iliskiTurFiltre"
                input-id="sz-iliski-tur-filtre"
                :options="iliskiTurFiltreSecenekleri"
                option-label="label"
                option-value="value"
                class="sz-secim"
                @change="iliskileriYukle"
              />
            </div>
          </div>

          <div
            v-if="iliskiYukleniyor"
            class="sz-bolum-iskelet"
          >
            <SkeletonLoader
              :count="3"
              height="36px"
            />
          </div>
          <EmptyState
            v-else-if="!iliskiler.length"
            kompakt
            icon="pi pi-link"
            :message="t('stokZekasi.iliskiBos')"
          />
          <div
            v-else
            class="sz-tablo-kapsam"
          >
            <table
              class="sz-tablo"
              data-test="sz-iliski-tablo"
            >
              <caption class="sr-only">
                {{ t('stokZekasi.iliskiBaslik') }}
              </caption>
              <thead>
                <tr>
                  <th scope="col">
                    {{ t('stokZekasi.iliskiTabloKaynak') }}
                  </th>
                  <th scope="col">
                    {{ t('stokZekasi.iliskiTur') }}
                  </th>
                  <th scope="col">
                    {{ t('stokZekasi.iliskiTabloHedef') }}
                  </th>
                  <th
                    scope="col"
                    class="sz-sayi"
                  >
                    {{ t('stokZekasi.iliskiTabloOncelik') }}
                  </th>
                  <th scope="col">
                    {{ t('stokZekasi.iliskiTabloAciklama') }}
                  </th>
                  <th scope="col">
                    {{ t('common.actions') }}
                  </th>
                </tr>
              </thead>
              <tbody>
                <tr
                  v-for="i in iliskiler"
                  :key="i.id"
                  data-test="sz-iliski-satiri"
                >
                  <td>
                    <strong>{{ i.kaynakAd || '-' }}</strong>
                    <small
                      v-if="i.kaynakKod"
                      class="sz-alt-metin"
                    >{{ i.kaynakKod }}</small>
                  </td>
                  <td>
                    <Tag
                      :value="iliskiTurEtiketi(i.tur)"
                      :severity="i.tur === 'ALTERNATIF' ? 'warn' : 'info'"
                    />
                  </td>
                  <td>
                    <strong>{{ i.hedefAd || '-' }}</strong>
                    <small
                      v-if="i.hedefKod"
                      class="sz-alt-metin"
                    >{{ i.hedefKod }}</small>
                    <small class="sz-alt-metin sz-blok">
                      {{ t('stokZekasi.iliskiHedefMiktar', { miktar: sayiBicim(i.hedefMiktar, 2), birim: i.hedefBirim || '' }) }}
                    </small>
                  </td>
                  <td class="sz-sayi">
                    {{ i.oncelik ?? 1 }}
                  </td>
                  <td>
                    {{ i.aciklama || '-' }}
                  </td>
                  <td>
                    <Button
                      icon="pi pi-trash"
                      class="p-button-text p-button-danger"
                      :aria-label="t('common.delete')"
                      :title="t('common.delete')"
                      data-test="sz-iliski-sil"
                      @click="iliskiSilIste(i)"
                    />
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </section>
      </div>

      <!-- RULO -->
      <div
        v-if="aktifSekme === 'rulo'"
        class="sz-icerik"
        data-test="sz-panel-rulo"
      >
        <section class="sz-bolum">
          <div class="sz-bolum-ust">
            <div>
              <h2 class="sz-bolum-baslik">
                {{ t('stokZekasi.ruloBaslik') }}
              </h2>
              <p class="sz-bolum-aciklama">
                {{ t('stokZekasi.ruloAciklama') }}
              </p>
            </div>
            <Button
              :label="t('stokZekasi.ruloYeni')"
              icon="pi pi-plus"
              data-test="sz-rulo-yeni"
              @click="ruloGirisAc"
            />
          </div>

          <div class="sz-arac">
            <div class="sz-alan">
              <label for="sz-rulo-depo">{{ t('stokZekasi.ruloFiltreDepo') }}</label>
              <Select
                v-model="ruloFiltreDepo"
                input-id="sz-rulo-depo"
                :options="depoFiltreSecenekleri"
                option-label="label"
                option-value="value"
                class="sz-secim"
                @change="rulolariYukle"
              />
            </div>
            <div class="sz-alan">
              <label for="sz-rulo-stok">{{ t('stokZekasi.ruloFiltreStok') }}</label>
              <Select
                v-model="ruloFiltreStok"
                input-id="sz-rulo-stok"
                :options="stokFiltreSecenekleri"
                option-label="label"
                option-value="value"
                filter
                class="sz-secim"
                @change="rulolariYukle"
              />
            </div>
          </div>

          <div
            v-if="ruloYukleniyor"
            class="sz-bolum-iskelet"
          >
            <SkeletonLoader
              :count="3"
              height="36px"
            />
          </div>
          <EmptyState
            v-else-if="!rulolar.length"
            kompakt
            icon="pi pi-sync"
            :message="t('stokZekasi.ruloBos')"
          />
          <div
            v-else
            class="sz-tablo-kapsam"
          >
            <table
              class="sz-tablo"
              data-test="sz-rulo-tablo"
            >
              <caption class="sr-only">
                {{ t('stokZekasi.ruloBaslik') }}
              </caption>
              <thead>
                <tr>
                  <th scope="col">
                    {{ t('stokZekasi.ruloUrun') }}
                  </th>
                  <th scope="col">
                    {{ t('stokZekasi.ruloSeriNo') }}
                  </th>
                  <th scope="col">
                    {{ t('stokZekasi.ruloDepo') }}
                  </th>
                  <th scope="col">
                    {{ t('stokZekasi.ruloLokasyon') }}
                  </th>
                  <th
                    scope="col"
                    class="sz-sayi"
                  >
                    {{ t('stokZekasi.ruloKalan') }}
                  </th>
                  <th scope="col">
                    {{ t('stokZekasi.ruloDurum') }}
                  </th>
                  <th scope="col">
                    {{ t('stokZekasi.ruloGirisTarihi') }}
                  </th>
                  <th scope="col">
                    {{ t('stokZekasi.ruloIslem') }}
                  </th>
                </tr>
              </thead>
              <tbody>
                <tr
                  v-for="r in rulolar"
                  :key="r.id"
                  data-test="sz-rulo-satiri"
                >
                  <td>
                    <strong>{{ r.stokAdi || '-' }}</strong>
                  </td>
                  <td>
                    {{ r.seriNo || '-' }}
                  </td>
                  <td>
                    {{ depoAdi(r.depoId) }}
                  </td>
                  <td>
                    {{ lokasyonKodu(r.lokasyonId) }}
                  </td>
                  <td class="sz-sayi">
                    <div class="sz-rulo-kalan-hucre">
                      <strong class="sz-rulo-kalan-metin">{{ sayiBicim(r.kalanMiktar, 2) }} m</strong>
                      <div
                        class="sz-rulo-bar"
                        role="presentation"
                      >
                        <span
                          class="sz-rulo-bar-dolgu"
                          :style="{ width: ruloYuzde(r) + '%' }"
                        />
                      </div>
                      <small class="sz-alt-metin">{{ t('stokZekasi.ruloKalanVurgu', { miktar: sayiBicim(r.kalanMiktar, 2) }) }}</small>
                    </div>
                  </td>
                  <td>
                    <Tag
                      :value="durumEtiketi(r.durum)"
                      :severity="durumSeverity(r.durum)"
                    />
                  </td>
                  <td>
                    {{ tarih(r.girisTarihi) }}
                  </td>
                  <td>
                    <Button
                      :label="t('stokZekasi.ruloCikis')"
                      icon="pi pi-minus-circle"
                      size="small"
                      outlined
                      data-test="sz-rulo-cikis-btn"
                      @click="ruloCikisAc(r)"
                    />
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </section>
      </div>

      <!-- LOKASYON -->
      <div
        v-if="aktifSekme === 'lokasyon'"
        class="sz-icerik"
        data-test="sz-panel-lokasyon"
      >
        <section class="sz-bolum">
          <div class="sz-bolum-ust">
            <div>
              <h2 class="sz-bolum-baslik">
                {{ t('stokZekasi.lokasyonBaslik') }}
              </h2>
              <p class="sz-bolum-aciklama">
                {{ t('stokZekasi.lokasyonAciklama') }}
              </p>
            </div>
            <Button
              :label="t('stokZekasi.lokasyonYeni')"
              icon="pi pi-plus"
              data-test="sz-lokasyon-yeni"
              @click="lokasyonDialogAc()"
            />
          </div>

          <div class="sz-arac">
            <div class="sz-alan">
              <label for="sz-lokasyon-depo">{{ t('stokZekasi.lokasyonFiltreDepo') }}</label>
              <Select
                v-model="lokasyonFiltreDepo"
                input-id="sz-lokasyon-depo"
                :options="depoFiltreSecenekleri"
                option-label="label"
                option-value="value"
                class="sz-secim"
              />
            </div>
          </div>

          <div
            v-if="lokasyonYukleniyor"
            class="sz-bolum-iskelet"
          >
            <SkeletonLoader
              :count="3"
              height="72px"
            />
          </div>
          <EmptyState
            v-else-if="!filtreliLokasyonlar.length"
            kompakt
            icon="pi pi-map-marker"
            :message="t('stokZekasi.lokasyonBos')"
          />
          <div
            v-else
            class="sz-lokasyon-grid"
            data-test="sz-lokasyon-kartlari"
          >
            <article
              v-for="l in filtreliLokasyonlar"
              :key="l.id"
              class="sz-lokasyon-kart"
              data-test="sz-lokasyon-karti"
            >
              <header class="sz-lokasyon-ust">
                <div>
                  <strong class="sz-lokasyon-kod">{{ l.kod }}</strong>
                  <span
                    v-if="l.ad"
                    class="sz-lokasyon-ad"
                  >{{ l.ad }}</span>
                  <small class="sz-alt-metin sz-blok">{{ l.depoAd || depoAdi(l.depoId) }}</small>
                </div>
                <Tag
                  :value="l.aktif ? t('stokZekasi.lokasyonAktif') : t('stokZekasi.lokasyonPasif')"
                  :severity="l.aktif ? 'success' : 'secondary'"
                />
              </header>

              <div
                v-if="l.koridor || l.raf || l.bolum || l.barkod"
                class="sz-lokasyon-meta"
              >
                <span v-if="l.koridor">{{ t('stokZekasi.lokasyonKoridor') }}: {{ l.koridor }}</span>
                <span v-if="l.raf">{{ t('stokZekasi.lokasyonRaf') }}: {{ l.raf }}</span>
                <span v-if="l.bolum">{{ t('stokZekasi.lokasyonBolum') }}: {{ l.bolum }}</span>
                <span v-if="l.barkod">{{ t('stokZekasi.lokasyonBarkod') }}: {{ l.barkod }}</span>
              </div>

              <div class="sz-lokasyon-stok">
                <div class="sz-lokasyon-stok-ust">
                  <span>{{ t('stokZekasi.lokasyonToplam') }}</span>
                  <strong>{{ sayiBicim(l.toplamMiktar, 2) }}</strong>
                </div>
                <p
                  v-if="!l.stoklar || !l.stoklar.length"
                  class="sz-alt-metin"
                >
                  {{ t('stokZekasi.lokasyonStokYok') }}
                </p>
                <ul
                  v-else
                  class="sz-lokasyon-stok-liste"
                >
                  <li
                    v-for="sk in l.stoklar"
                    :key="sk.stokId"
                  >
                    <span>{{ sk.stokKodu ? `${sk.stokKodu} - ` : '' }}{{ sk.stokAd || '-' }}</span>
                    <strong>{{ sayiBicim(sk.miktar, 2) }} {{ sk.birim || '' }}</strong>
                  </li>
                </ul>
              </div>

              <footer class="sz-lokasyon-islem">
                <Button
                  :label="t('stokZekasi.lokasyonStokAta')"
                  icon="pi pi-plus-circle"
                  size="small"
                  outlined
                  data-test="sz-lokasyon-stok-ata"
                  @click="lokasyonStokAtaAc(l)"
                />
                <Button
                  :label="t('stokZekasi.lokasyonDuzenle')"
                  icon="pi pi-pencil"
                  size="small"
                  outlined
                  @click="lokasyonDialogAc(l)"
                />
                <Button
                  :label="t('common.delete')"
                  icon="pi pi-trash"
                  size="small"
                  text
                  severity="danger"
                  data-test="sz-lokasyon-sil"
                  @click="lokasyonSilIste(l)"
                />
              </footer>
            </article>
          </div>
        </section>
      </div>

      <!-- TOPLAMA -->
      <div
        v-if="aktifSekme === 'toplama'"
        class="sz-icerik"
        data-test="sz-panel-toplama"
      >
        <section class="sz-bolum">
          <div class="sz-bolum-ust">
            <div>
              <h2 class="sz-bolum-baslik">
                {{ t('stokZekasi.toplamaBaslik') }}
              </h2>
              <p class="sz-bolum-aciklama">
                {{ t('stokZekasi.toplamaAciklama') }}
              </p>
            </div>
            <Button
              :label="t('stokZekasi.toplamaYeni')"
              icon="pi pi-plus"
              data-test="sz-toplama-yeni"
              @click="toplamaOlusturAc"
            />
          </div>

          <div class="sz-arac">
            <div class="sz-alan">
              <label for="sz-toplama-durum">{{ t('stokZekasi.toplamaFiltreDurum') }}</label>
              <Select
                v-model="toplamaDurumFiltre"
                input-id="sz-toplama-durum"
                :options="toplamaDurumFiltreSecenekleri"
                option-label="label"
                option-value="value"
                class="sz-secim"
                @change="toplamalariYukle"
              />
            </div>
          </div>

          <div
            v-if="toplamaYukleniyor"
            class="sz-bolum-iskelet"
          >
            <SkeletonLoader
              :count="3"
              height="36px"
            />
          </div>
          <EmptyState
            v-else-if="!toplamalar.length"
            kompakt
            icon="pi pi-list-check"
            :message="t('stokZekasi.toplamaBos')"
          />
          <div
            v-else
            class="sz-tablo-kapsam"
          >
            <table
              class="sz-tablo"
              data-test="sz-toplama-tablo"
            >
              <caption class="sr-only">
                {{ t('stokZekasi.toplamaBaslik') }}
              </caption>
              <thead>
                <tr>
                  <th scope="col">
                    {{ t('stokZekasi.toplamaNo') }}
                  </th>
                  <th scope="col">
                    {{ t('stokZekasi.toplamaSiparis') }}
                  </th>
                  <th scope="col">
                    {{ t('stokZekasi.toplamaDepo') }}
                  </th>
                  <th scope="col">
                    {{ t('stokZekasi.toplamaDurum') }}
                  </th>
                  <th scope="col">
                    {{ t('stokZekasi.toplamaTarih') }}
                  </th>
                  <th scope="col">
                    {{ t('stokZekasi.toplamaDetay') }}
                  </th>
                </tr>
              </thead>
              <tbody>
                <tr
                  v-for="tp in toplamalar"
                  :key="tp.id"
                  data-test="sz-toplama-satiri"
                >
                  <td>
                    <strong>{{ tp.toplamaNo || `#${tp.id}` }}</strong>
                  </td>
                  <td>
                    {{ tp.siparisNo || `#${tp.siparisId}` }}
                  </td>
                  <td>
                    {{ depoAdi(tp.depoId) }}
                  </td>
                  <td>
                    <Tag
                      :value="durumEtiketi(tp.durum)"
                      :severity="durumSeverity(tp.durum)"
                    />
                  </td>
                  <td>
                    {{ tarihSaat(tp.olusturmaTarihi) }}
                  </td>
                  <td>
                    <Button
                      :label="t('stokZekasi.toplamaDetay')"
                      icon="pi pi-search"
                      size="small"
                      outlined
                      data-test="sz-toplama-detay-btn"
                      @click="toplamaDetayAc(tp.id)"
                    />
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </section>
      </div>

      <!-- SAYIM -->
      <div
        v-if="aktifSekme === 'sayim'"
        class="sz-icerik"
        data-test="sz-panel-sayim"
      >
        <section class="sz-bolum">
          <div class="sz-bolum-ust">
            <div>
              <h2 class="sz-bolum-baslik">
                {{ t('stokZekasi.sayimBaslik') }}
              </h2>
              <p class="sz-bolum-aciklama">
                {{ t('stokZekasi.sayimAciklama') }}
              </p>
            </div>
            <Button
              :label="t('stokZekasi.sayimYeni')"
              icon="pi pi-plus"
              data-test="sz-sayim-yeni"
              @click="sayimOlusturAc"
            />
          </div>

          <div
            v-if="sayimYukleniyor"
            class="sz-bolum-iskelet"
          >
            <SkeletonLoader
              :count="3"
              height="36px"
            />
          </div>
          <EmptyState
            v-else-if="!sayimOturumlari.length"
            kompakt
            icon="pi pi-list"
            :message="t('stokZekasi.sayimBos')"
          />
          <div
            v-else
            class="sz-tablo-kapsam"
          >
            <table
              class="sz-tablo"
              data-test="sz-sayim-tablo"
            >
              <caption class="sr-only">
                {{ t('stokZekasi.sayimBaslik') }}
              </caption>
              <thead>
                <tr>
                  <th scope="col">
                    {{ t('stokZekasi.sayimBaslikAlani') }}
                  </th>
                  <th scope="col">
                    {{ t('stokZekasi.sayimDepo') }}
                  </th>
                  <th scope="col">
                    {{ t('stokZekasi.sayimDurum') }}
                  </th>
                  <th scope="col">
                    {{ t('stokZekasi.sayimBaslangic') }}
                  </th>
                  <th
                    scope="col"
                    class="sz-sayi"
                  >
                    {{ t('stokZekasi.sayimKalemSayisi') }}
                  </th>
                  <th
                    scope="col"
                    class="sz-sayi"
                  >
                    {{ t('stokZekasi.sayimFarkliKalem') }}
                  </th>
                  <th
                    scope="col"
                    class="sz-sayi"
                  >
                    {{ t('stokZekasi.sayimToplamFark') }}
                  </th>
                  <th scope="col">
                    {{ t('stokZekasi.sayimDetay') }}
                  </th>
                </tr>
              </thead>
              <tbody>
                <tr
                  v-for="o in sayimOturumlari"
                  :key="o.id"
                  data-test="sz-sayim-satiri"
                >
                  <td>
                    <strong>{{ o.baslik || `#${o.id}` }}</strong>
                  </td>
                  <td>
                    {{ o.depoAd || depoAdi(o.depoId) }}
                  </td>
                  <td>
                    <Tag
                      :value="durumEtiketi(o.durum)"
                      :severity="durumSeverity(o.durum)"
                    />
                  </td>
                  <td>
                    {{ tarihSaat(o.baslangicTarihi) }}
                  </td>
                  <td class="sz-sayi">
                    {{ o.kalemSayisi ?? 0 }}
                  </td>
                  <td class="sz-sayi">
                    {{ o.farkliKalemSayisi ?? 0 }}
                  </td>
                  <td
                    class="sz-sayi"
                    :class="farkSinifi(o.toplamFark)"
                  >
                    <strong>{{ farkMetni(o.toplamFark) }}</strong>
                  </td>
                  <td>
                    <Button
                      :label="t('stokZekasi.sayimDetay')"
                      icon="pi pi-search"
                      size="small"
                      outlined
                      data-test="sz-sayim-detay-btn"
                      @click="sayimDetayAc(o.id)"
                    />
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </section>
      </div>

      <!-- ANALITIK -->
      <div
        v-if="aktifSekme === 'analitik'"
        class="sz-icerik"
        data-test="sz-panel-analitik"
      >
        <section class="sz-bolum">
          <div class="sz-bolum-ust">
            <div>
              <h2 class="sz-bolum-baslik">
                {{ t('stokZekasi.analitikBaslik') }}
              </h2>
              <p class="sz-bolum-aciklama">
                {{ t('stokZekasi.analitikAciklama') }}
              </p>
            </div>
          </div>

          <div class="sz-arac">
            <div class="sz-alan sz-alan--genis">
              <label for="sz-analitik-stok">{{ t('stokZekasi.analitikUrun') }}</label>
              <Select
                v-model="analitikStokId"
                input-id="sz-analitik-stok"
                :options="stokSecenekleri"
                option-label="label"
                option-value="value"
                :placeholder="t('stokZekasi.analitikUrunSec')"
                filter
                class="sz-secim"
                data-test="sz-analitik-urun"
                @change="analitikUrunDegisti"
              />
            </div>
            <div class="sz-alan">
              <label for="sz-analitik-baslangic">{{ t('stokZekasi.analitikBaslangic') }}</label>
              <DatePicker
                v-model="analitikBaslangic"
                input-id="sz-analitik-baslangic"
                date-format="dd.mm.yy"
                show-icon
                class="sz-secim"
              />
            </div>
            <div class="sz-alan">
              <label for="sz-analitik-bitis">{{ t('stokZekasi.analitikBitis') }}</label>
              <DatePicker
                v-model="analitikBitis"
                input-id="sz-analitik-bitis"
                date-format="dd.mm.yy"
                show-icon
                class="sz-secim"
              />
            </div>
            <div class="sz-alan sz-alan--dugme">
              <Button
                :label="t('stokZekasi.analitikGetir')"
                icon="pi pi-search"
                outlined
                :disabled="!analitikStokId"
                data-test="sz-analitik-getir"
                @click="hareketGecmisiYukle"
              />
            </div>
          </div>

          <div
            v-if="!analitikStokId"
            class="sz-bos-kutu"
          >
            <EmptyState
              kompakt
              icon="pi pi-chart-line"
              :message="t('stokZekasi.analitikUrunYok')"
            />
          </div>
          <template v-else>
            <div
              v-if="analitikUrunBilgi"
              class="sz-urun-ozet"
            >
              <strong>{{ analitikUrunBilgi.ad }}</strong>
              <span class="sz-alt-metin">{{ analitikUrunBilgi.stokKodu || '-' }}</span>
              <Tag
                :value="izlemeEtiketi(analitikUrunBilgi.izlemeTipi)"
                severity="info"
              />
              <span class="sz-urun-ozet-miktar">
                {{ t('stokZekasi.miktar') }}: <strong>{{ sayiBicim(analitikUrunBilgi.miktar, 2) }} {{ analitikUrunBilgi.birim || '' }}</strong>
              </span>
              <span
                v-if="analitikYasSatiri"
                class="sz-alt-metin"
              >{{ aralikEtiketi(analitikYasSatiri.yasAraligi) }}</span>
            </div>

            <div
              v-if="hareketYukleniyor"
              class="sz-bolum-iskelet"
            >
              <SkeletonLoader
                :count="4"
                height="32px"
              />
            </div>
            <div
              v-else-if="hareketHata"
              class="sz-hata-serit"
              role="alert"
            >
              <i
                class="pi pi-exclamation-triangle"
                aria-hidden="true"
              />
              <span>{{ hareketHata }}</span>
            </div>
            <EmptyState
              v-else-if="!hareketler.length"
              kompakt
              icon="pi pi-chart-line"
              :message="t('stokZekasi.analitikHareketBos')"
            />
            <div
              v-else
              class="sz-tablo-kapsam sz-tablo-kapsam--uzun"
            >
              <table
                class="sz-tablo"
                data-test="sz-hareket-tablo"
              >
                <caption class="sr-only">
                  {{ t('stokZekasi.analitikHareketBaslik') }}
                </caption>
                <thead>
                  <tr>
                    <th scope="col">
                      {{ t('stokZekasi.analitikTarih') }}
                    </th>
                    <th scope="col">
                      {{ t('stokZekasi.analitikTur') }}
                    </th>
                    <th
                      scope="col"
                      class="sz-sayi"
                    >
                      {{ t('stokZekasi.analitikMiktar') }}
                    </th>
                    <th scope="col">
                      {{ t('stokZekasi.analitikBelge') }}
                    </th>
                    <th scope="col">
                      {{ t('stokZekasi.analitikCari') }}
                    </th>
                    <th scope="col">
                      {{ t('stokZekasi.analitikAciklamaKolon') }}
                    </th>
                    <th
                      scope="col"
                      class="sz-sayi"
                    >
                      {{ t('stokZekasi.analitikTutar') }}
                    </th>
                  </tr>
                </thead>
                <tbody>
                  <tr
                    v-for="(h, indeks) in hareketler"
                    :key="`${h.kaynak || 'H'}-${h.kaynakId || h.kaynakTip || indeks}-${indeks}`"
                    data-test="sz-hareket-satiri"
                  >
                    <td>
                      {{ tarih(h.tarih) }}
                    </td>
                    <td>
                      <Tag
                        :value="turEtiketi(h.tur)"
                        :severity="h.tur === 'CIKIS' ? 'danger' : 'success'"
                      />
                    </td>
                    <td class="sz-sayi">
                      <strong>{{ sayiBicim(h.miktar, 2) }} {{ h.birim || '' }}</strong>
                    </td>
                    <td>
                      <span>{{ h.belgeNo || h.kaynakTip || '-' }}</span>
                      <small class="sz-alt-metin sz-blok">
                        {{ h.kaynak === 'BELGE' ? t('stokZekasi.kaynakBelge') : t('stokZekasi.kaynakStokHareket') }}
                      </small>
                    </td>
                    <td>
                      {{ h.cariHesapAd || h.depoAd || '-' }}
                    </td>
                    <td>
                      {{ h.aciklama || '-' }}
                    </td>
                    <td class="sz-sayi">
                      {{ h.tutar != null ? para(h.tutar) : (h.birimFiyat != null ? para(h.birimFiyat) : '-') }}
                    </td>
                  </tr>
                </tbody>
              </table>
            </div>
          </template>
        </section>

        <section
          v-if="analitikYasSatiri"
          class="sz-bolum"
        >
          <h2 class="sz-bolum-baslik">
            {{ t('stokZekasi.analitikAgingBaslik') }}
          </h2>
          <div class="sz-aralik-grid">
            <div class="sz-aralik-kart">
              <span class="sz-aralik-etiket">{{ t('stokZekasi.yasTabloYas') }}</span>
              <strong class="sz-aralik-deger">{{ analitikYasSatiri.yasGun != null ? t('stokZekasi.gunMetni', { n: analitikYasSatiri.yasGun }) : '-' }}</strong>
            </div>
            <div class="sz-aralik-kart">
              <span class="sz-aralik-etiket">{{ t('stokZekasi.yasTabloHareketsiz') }}</span>
              <strong class="sz-aralik-deger">{{ analitikYasSatiri.hareketsizGun != null ? t('stokZekasi.gunMetni', { n: analitikYasSatiri.hareketsizGun }) : '-' }}</strong>
            </div>
            <div class="sz-aralik-kart">
              <span class="sz-aralik-etiket">{{ t('stokZekasi.yasTabloAralik') }}</span>
              <strong class="sz-aralik-deger">{{ aralikEtiketi(analitikYasSatiri.yasAraligi) }}</strong>
            </div>
            <div class="sz-aralik-kart">
              <span class="sz-aralik-etiket">{{ t('stokZekasi.yasTabloDeger') }}</span>
              <strong class="sz-aralik-deger">{{ para(analitikYasSatiri.deger) }}</strong>
            </div>
          </div>
        </section>

        <section class="sz-bolum">
          <h2 class="sz-bolum-baslik">
            {{ t('stokZekasi.analitikDevirBaslik') }}
          </h2>
          <p class="sz-bolum-aciklama">
            {{ t('stokZekasi.analitikDevirAciklama') }}
          </p>
          <div
            v-if="disOzetYukleniyor"
            class="sz-bolum-iskelet"
          >
            <SkeletonLoader
              :count="2"
              height="40px"
            />
          </div>
          <div
            v-else-if="devirOzet"
            class="sz-mini-kpi-grid"
            data-test="sz-devir-ozet"
          >
            <div class="sz-mini-kpi">
              <span>{{ t('stokZekasi.analitikDevirUrun') }}</span>
              <strong>{{ devirOzet.urunSayisi }}</strong>
            </div>
            <div class="sz-mini-kpi">
              <span>{{ t('stokZekasi.analitikDevirYavas') }}</span>
              <strong>{{ devirOzet.yavas }}</strong>
            </div>
            <div class="sz-mini-kpi">
              <span>{{ t('stokZekasi.analitikDevirHareketsiz') }}</span>
              <strong>{{ devirOzet.hareketsiz }}</strong>
            </div>
          </div>
          <p
            v-else
            class="sz-alt-metin"
          >
            {{ t('stokZekasi.veriAlinamadi') }}
          </p>
          <div>
            <router-link
              class="sz-baglanti"
              to="/perakende-raporlari"
            >
              <i
                class="pi pi-arrow-right"
                aria-hidden="true"
              />
              {{ t('stokZekasi.analitikGit') }}
            </router-link>
          </div>
        </section>

        <section class="sz-bolum">
          <h2 class="sz-bolum-baslik">
            {{ t('stokZekasi.analitikTedarikBaslik') }}
          </h2>
          <p class="sz-bolum-aciklama">
            {{ t('stokZekasi.analitikTedarikAciklama') }}
          </p>
          <div
            v-if="disOzetYukleniyor"
            class="sz-bolum-iskelet"
          >
            <SkeletonLoader
              :count="2"
              height="40px"
            />
          </div>
          <div
            v-else-if="tedarikOzet"
            class="sz-mini-kpi-grid"
            data-test="sz-tedarik-ozet"
          >
            <div class="sz-mini-kpi">
              <span>{{ t('stokZekasi.analitikTedarikTutar') }}</span>
              <strong>{{ para(tedarikOzet.tutar) }}</strong>
            </div>
            <div class="sz-mini-kpi">
              <span>{{ t('stokZekasi.analitikTedarikUrun') }}</span>
              <strong>{{ tedarikOzet.urunSayisi }}</strong>
            </div>
            <div class="sz-mini-kpi">
              <span>{{ t('stokZekasi.analitikTedarikGrup') }}</span>
              <strong>{{ tedarikOzet.grupSayisi }}</strong>
            </div>
          </div>
          <p
            v-else
            class="sz-alt-metin"
          >
            {{ t('stokZekasi.veriAlinamadi') }}
          </p>
          <div>
            <router-link
              class="sz-baglanti"
              to="/satinalma"
            >
              <i
                class="pi pi-arrow-right"
                aria-hidden="true"
              />
              {{ t('stokZekasi.analitikTedarikGit') }}
            </router-link>
          </div>
        </section>
      </div>
    </section>

    <!-- UYUMLULUK EKLEME -->
    <AppDialog
      v-model:visible="iliskiDialog"
      :header="t('stokZekasi.iliskiYeni')"
      size="md"
    >
      <div class="sz-form">
        <div class="sz-form-satir">
          <div class="sz-alan">
            <label for="sz-iliski-kaynak">{{ t('stokZekasi.iliskiKaynak') }} *</label>
            <Select
              v-model="iliskiForm.kaynakStokId"
              input-id="sz-iliski-kaynak"
              :options="stokSecenekleri"
              option-label="label"
              option-value="value"
              :placeholder="t('stokZekasi.seciniz')"
              filter
              class="sz-secim"
            />
          </div>
          <div class="sz-alan">
            <label for="sz-iliski-hedef">{{ t('stokZekasi.iliskiHedef') }} *</label>
            <Select
              v-model="iliskiForm.hedefStokId"
              input-id="sz-iliski-hedef"
              :options="stokSecenekleri"
              option-label="label"
              option-value="value"
              :placeholder="t('stokZekasi.seciniz')"
              filter
              class="sz-secim"
            />
          </div>
        </div>
        <div class="sz-form-satir">
          <div class="sz-alan">
            <label for="sz-iliski-tur">{{ t('stokZekasi.iliskiTur') }}</label>
            <Select
              v-model="iliskiForm.tur"
              input-id="sz-iliski-tur"
              :options="iliskiTurSecenekleri"
              option-label="label"
              option-value="value"
              class="sz-secim"
            />
          </div>
          <div class="sz-alan">
            <label for="sz-iliski-oncelik">{{ t('stokZekasi.iliskiOncelik') }}</label>
            <InputNumber
              id="sz-iliski-oncelik"
              v-model="iliskiForm.oncelik"
              :min="1"
              :use-grouping="false"
              class="sz-secim"
            />
          </div>
        </div>
        <div class="sz-alan">
          <label for="sz-iliski-aciklama">{{ t('stokZekasi.iliskiAciklamaAlani') }}</label>
          <InputText
            id="sz-iliski-aciklama"
            v-model="iliskiForm.aciklama"
            class="sz-secim"
            :maxlength="300"
          />
        </div>
      </div>
      <template #footer>
        <Button
          :label="t('stokZekasi.onayVazgec')"
          icon="pi pi-times"
          text
          @click="iliskiDialog = false"
        />
        <Button
          :label="t('stokZekasi.iliskiKaydet')"
          icon="pi pi-check"
          :loading="iliskiKaydediliyor"
          data-test="sz-iliski-kaydet"
          @click="iliskiKaydet"
        />
      </template>
    </AppDialog>

    <!-- RULO GIRIS -->
    <AppDialog
      v-model:visible="ruloGirisDialog"
      :header="t('stokZekasi.ruloGirisBaslik')"
      size="md"
    >
      <div class="sz-form">
        <p class="sz-form-aciklama">
          {{ t('stokZekasi.ruloGirisAciklama') }}
        </p>
        <div class="sz-form-satir">
          <div class="sz-alan">
            <label for="sz-rulo-giris-stok">{{ t('stokZekasi.ruloUrun') }} *</label>
            <Select
              v-model="ruloGirisForm.stokId"
              input-id="sz-rulo-giris-stok"
              :options="stokSecenekleri"
              option-label="label"
              option-value="value"
              :placeholder="t('stokZekasi.seciniz')"
              filter
              class="sz-secim"
            />
          </div>
          <div class="sz-alan">
            <label for="sz-rulo-giris-depo">{{ t('stokZekasi.ruloDepo') }} *</label>
            <Select
              v-model="ruloGirisForm.depoId"
              input-id="sz-rulo-giris-depo"
              :options="depoSecenekleri"
              option-label="label"
              option-value="value"
              :placeholder="t('stokZekasi.seciniz')"
              class="sz-secim"
              @change="ruloGirisForm.lokasyonId = null"
            />
          </div>
        </div>
        <div class="sz-form-satir">
          <div class="sz-alan">
            <label for="sz-rulo-giris-lokasyon">{{ t('stokZekasi.ruloLokasyon') }}</label>
            <Select
              v-model="ruloGirisForm.lokasyonId"
              input-id="sz-rulo-giris-lokasyon"
              :options="ruloGirisLokasyonSecenekleri"
              option-label="label"
              option-value="value"
              :placeholder="t('stokZekasi.ruloLokasyonSec')"
              class="sz-secim"
            />
          </div>
          <div class="sz-alan">
            <label for="sz-rulo-giris-seri">{{ t('stokZekasi.ruloSeriNo') }}</label>
            <InputText
              id="sz-rulo-giris-seri"
              v-model="ruloGirisForm.seriNo"
              :placeholder="t('stokZekasi.ruloSeriNoPlaceholder')"
              class="sz-secim"
              :maxlength="100"
            />
          </div>
        </div>
        <div class="sz-form-satir">
          <div class="sz-alan">
            <label for="sz-rulo-giris-uzunluk">{{ t('stokZekasi.ruloUzunluk') }} *</label>
            <InputNumber
              id="sz-rulo-giris-uzunluk"
              v-model="ruloGirisForm.uzunluk"
              :min="0"
              :max-fraction-digits="4"
              :placeholder="t('stokZekasi.ruloUzunlukPlaceholder')"
              class="sz-secim"
            />
          </div>
          <div class="sz-alan">
            <label for="sz-rulo-giris-maliyet">{{ t('stokZekasi.ruloMaliyet') }}</label>
            <InputNumber
              id="sz-rulo-giris-maliyet"
              v-model="ruloGirisForm.birimMaliyet"
              :min="0"
              :max-fraction-digits="2"
              :placeholder="t('stokZekasi.ruloMaliyetPlaceholder')"
              class="sz-secim"
            />
          </div>
        </div>
        <div class="sz-alan">
          <label for="sz-rulo-giris-aciklama">{{ t('stokZekasi.ruloAciklamaAlani') }}</label>
          <InputText
            id="sz-rulo-giris-aciklama"
            v-model="ruloGirisForm.aciklama"
            class="sz-secim"
            :maxlength="300"
          />
        </div>
      </div>
      <template #footer>
        <Button
          :label="t('stokZekasi.onayVazgec')"
          icon="pi pi-times"
          text
          @click="ruloGirisDialog = false"
        />
        <Button
          :label="t('stokZekasi.ruloGirisYap')"
          icon="pi pi-check"
          :loading="ruloGirisKaydediliyor"
          data-test="sz-rulo-giris-kaydet"
          @click="ruloGirisKaydet"
        />
      </template>
    </AppDialog>

    <!-- RULO CIKIS -->
    <AppDialog
      v-model:visible="ruloCikisDialog"
      :header="t('stokZekasi.ruloCikisBaslik')"
      size="sm"
    >
      <div
        v-if="ruloCikisHedef"
        class="sz-form"
      >
        <p class="sz-form-aciklama">
          {{ t('stokZekasi.ruloCikisAciklama') }}
        </p>
        <div class="sz-urun-ozet">
          <strong>{{ ruloCikisHedef.ad || '-' }}</strong>
          <span class="sz-alt-metin">{{ t('stokZekasi.ruloMevcutKalan', { miktar: sayiBicim(ruloCikisKalan, 2) }) }}</span>
        </div>
        <div class="sz-alan">
          <label for="sz-rulo-cikis-miktar">{{ t('stokZekasi.ruloCikisMiktar') }} *</label>
          <InputNumber
            id="sz-rulo-cikis-miktar"
            v-model="ruloCikisForm.miktar"
            :min="0"
            :max="ruloCikisKalan > 0 ? ruloCikisKalan : undefined"
            :max-fraction-digits="4"
            class="sz-secim"
          />
        </div>
        <div class="sz-alan">
          <label for="sz-rulo-cikis-aciklama">{{ t('stokZekasi.ruloCikisAciklamaAlani') }}</label>
          <InputText
            id="sz-rulo-cikis-aciklama"
            v-model="ruloCikisForm.aciklama"
            class="sz-secim"
            :maxlength="300"
          />
        </div>
      </div>
      <template #footer>
        <Button
          :label="t('stokZekasi.onayVazgec')"
          icon="pi pi-times"
          text
          @click="ruloCikisDialog = false"
        />
        <Button
          :label="t('stokZekasi.ruloCikisYap')"
          icon="pi pi-check"
          :loading="ruloCikisKaydediliyor"
          data-test="sz-rulo-cikis-kaydet"
          @click="ruloCikisKaydet"
        />
      </template>
    </AppDialog>

    <!-- LOKASYON FORM -->
    <AppDialog
      v-model:visible="lokasyonDialog"
      :header="lokasyonForm.id ? t('stokZekasi.lokasyonDuzenleBaslik') : t('stokZekasi.lokasyonYeni')"
      size="md"
    >
      <div class="sz-form">
        <div class="sz-form-satir">
          <div class="sz-alan">
            <label for="sz-lokasyon-form-depo">{{ t('stokZekasi.lokasyonFiltreDepo') }} *</label>
            <Select
              v-model="lokasyonForm.depoId"
              input-id="sz-lokasyon-form-depo"
              :options="depoSecenekleri"
              option-label="label"
              option-value="value"
              :placeholder="t('stokZekasi.seciniz')"
              :disabled="!!lokasyonForm.id"
              class="sz-secim"
            />
          </div>
          <div class="sz-alan">
            <label for="sz-lokasyon-form-kod">{{ t('stokZekasi.lokasyonKod') }} *</label>
            <InputText
              id="sz-lokasyon-form-kod"
              v-model="lokasyonForm.kod"
              class="sz-secim"
              :disabled="!!lokasyonForm.id"
              :maxlength="60"
            />
            <small class="sz-alt-metin">{{ t('stokZekasi.lokasyonKodIpucu') }}</small>
          </div>
        </div>
        <div class="sz-alan">
          <label for="sz-lokasyon-form-ad">{{ t('stokZekasi.lokasyonAd') }}</label>
          <InputText
            id="sz-lokasyon-form-ad"
            v-model="lokasyonForm.ad"
            class="sz-secim"
            :maxlength="150"
          />
        </div>
        <div class="sz-form-satir">
          <div class="sz-alan">
            <label for="sz-lokasyon-form-koridor">{{ t('stokZekasi.lokasyonKoridor') }}</label>
            <InputText
              id="sz-lokasyon-form-koridor"
              v-model="lokasyonForm.koridor"
              class="sz-secim"
              :maxlength="30"
            />
          </div>
          <div class="sz-alan">
            <label for="sz-lokasyon-form-raf">{{ t('stokZekasi.lokasyonRaf') }}</label>
            <InputText
              id="sz-lokasyon-form-raf"
              v-model="lokasyonForm.raf"
              class="sz-secim"
              :maxlength="30"
            />
          </div>
        </div>
        <div class="sz-form-satir">
          <div class="sz-alan">
            <label for="sz-lokasyon-form-bolum">{{ t('stokZekasi.lokasyonBolum') }}</label>
            <InputText
              id="sz-lokasyon-form-bolum"
              v-model="lokasyonForm.bolum"
              class="sz-secim"
              :maxlength="30"
            />
          </div>
          <div class="sz-alan">
            <label for="sz-lokasyon-form-barkod">{{ t('stokZekasi.lokasyonBarkod') }}</label>
            <InputText
              id="sz-lokasyon-form-barkod"
              v-model="lokasyonForm.barkod"
              class="sz-secim"
              :maxlength="100"
            />
          </div>
        </div>
        <div class="sz-alan sz-alan--yatay">
          <ToggleSwitch
            v-model="lokasyonForm.aktif"
            input-id="sz-lokasyon-form-aktif"
          />
          <label for="sz-lokasyon-form-aktif">{{ t('stokZekasi.lokasyonAktif') }}</label>
        </div>
      </div>
      <template #footer>
        <Button
          :label="t('stokZekasi.onayVazgec')"
          icon="pi pi-times"
          text
          @click="lokasyonDialog = false"
        />
        <Button
          :label="t('stokZekasi.lokasyonKaydet')"
          icon="pi pi-check"
          :loading="lokasyonKaydediliyor"
          data-test="sz-lokasyon-kaydet"
          @click="lokasyonKaydet"
        />
      </template>
    </AppDialog>

    <!-- LOKASYON STOK ATA -->
    <AppDialog
      v-model:visible="lokasyonStokDialog"
      :header="t('stokZekasi.lokasyonStokAtaBaslik')"
      size="sm"
    >
      <div
        v-if="lokasyonStokHedef"
        class="sz-form"
      >
        <p class="sz-form-aciklama">
          {{ t('stokZekasi.lokasyonStokAtaAciklama') }}
        </p>
        <div class="sz-urun-ozet">
          <strong>{{ lokasyonStokHedef.kod }}</strong>
          <span
            v-if="lokasyonStokHedef.ad"
            class="sz-alt-metin"
          >{{ lokasyonStokHedef.ad }}</span>
        </div>
        <div class="sz-alan">
          <label for="sz-lokasyon-stok-urun">{{ t('stokZekasi.lokasyonStokSec') }} *</label>
          <Select
            v-model="lokasyonStokForm.stokId"
            input-id="sz-lokasyon-stok-urun"
            :options="stokSecenekleri"
            option-label="label"
            option-value="value"
            :placeholder="t('stokZekasi.seciniz')"
            filter
            class="sz-secim"
          />
        </div>
        <div class="sz-alan">
          <label for="sz-lokasyon-stok-miktar">{{ t('stokZekasi.lokasyonMiktar') }} *</label>
          <InputNumber
            id="sz-lokasyon-stok-miktar"
            v-model="lokasyonStokForm.miktar"
            :min="0"
            :max-fraction-digits="2"
            class="sz-secim"
          />
        </div>
      </div>
      <template #footer>
        <Button
          :label="t('stokZekasi.onayVazgec')"
          icon="pi pi-times"
          text
          @click="lokasyonStokDialog = false"
        />
        <Button
          :label="t('stokZekasi.lokasyonStokAtaKaydet')"
          icon="pi pi-check"
          :loading="lokasyonStokKaydediliyor"
          data-test="sz-lokasyon-stok-kaydet"
          @click="lokasyonStokAtaKaydet"
        />
      </template>
    </AppDialog>

    <!-- TOPLAMA OLUSTUR -->
    <AppDialog
      v-model:visible="toplamaOlusturDialog"
      :header="t('stokZekasi.toplamaOlusturBaslik')"
      size="md"
    >
      <div class="sz-form">
        <p class="sz-form-aciklama">
          {{ t('stokZekasi.toplamaOlusturAciklama') }}
        </p>
        <div class="sz-alan">
          <label for="sz-toplama-siparis">{{ t('stokZekasi.toplamaSiparis') }} *</label>
          <Select
            v-model="toplamaOlusturForm.siparisId"
            input-id="sz-toplama-siparis"
            :options="siparisSecenekleri"
            option-label="label"
            option-value="value"
            :placeholder="t('stokZekasi.toplamaSiparisSec')"
            filter
            class="sz-secim"
          />
        </div>
        <div class="sz-alan">
          <label for="sz-toplama-depo">{{ t('stokZekasi.toplamaDepo') }} *</label>
          <Select
            v-model="toplamaOlusturForm.depoId"
            input-id="sz-toplama-depo"
            :options="depoSecenekleri"
            option-label="label"
            option-value="value"
            :placeholder="t('stokZekasi.toplamaDepoSec')"
            class="sz-secim"
          />
        </div>
      </div>
      <template #footer>
        <Button
          :label="t('stokZekasi.onayVazgec')"
          icon="pi pi-times"
          text
          @click="toplamaOlusturDialog = false"
        />
        <Button
          :label="t('stokZekasi.toplamaOlustur')"
          icon="pi pi-check"
          :loading="toplamaOlusturuluyor"
          data-test="sz-toplama-olustur-kaydet"
          @click="toplamaOlusturKaydet"
        />
      </template>
    </AppDialog>

    <!-- TOPLAMA DETAY -->
    <AppDialog
      v-model:visible="toplamaDetayDialog"
      :header="toplamaDetay?.toplamaNo || t('stokZekasi.toplamaDetay')"
      size="xl"
    >
      <div
        v-if="toplamaDetayYukleniyor && !toplamaDetay"
        class="sz-bolum-iskelet"
      >
        <SkeletonLoader
          :count="4"
          height="36px"
        />
      </div>
      <div
        v-else-if="toplamaDetay"
        class="sz-form sz-detay"
        data-test="sz-toplama-detay"
      >
        <div class="sz-detay-ozet">
          <span>{{ t('stokZekasi.toplamaSiparis') }}: <strong>{{ toplamaDetay.siparisNo || `#${toplamaDetay.siparisId}` }}</strong></span>
          <span>{{ t('stokZekasi.toplamaDepo') }}: <strong>{{ depoAdi(toplamaDetay.depoId) }}</strong></span>
          <Tag
            :value="durumEtiketi(toplamaDetay.durum)"
            :severity="durumSeverity(toplamaDetay.durum)"
          />
        </div>

        <div
          v-if="toplamaAktifMi"
          class="sz-tarama"
        >
          <div>
            <h3 class="sz-alt-baslik">
              {{ t('stokZekasi.toplamaTaraBaslik') }}
            </h3>
            <p class="sz-alt-metin">
              {{ t('stokZekasi.toplamaTaraAciklama') }}
            </p>
          </div>
          <div class="sz-tarama-satir">
            <InputText
              v-model="toplamaTarama"
              :placeholder="t('stokZekasi.toplamaTaraPlaceholder')"
              :aria-label="t('stokZekasi.toplamaTaraPlaceholder')"
              class="sz-tarama-girdi"
              autocomplete="off"
              data-test="sz-toplama-tarama"
              @keyup.enter="toplamaTara"
            />
            <Button
              :label="t('stokZekasi.toplamaTaraBtn')"
              icon="pi pi-search"
              :loading="toplamaIslemde"
              data-test="sz-toplama-tara-btn"
              @click="toplamaTara"
            />
          </div>
        </div>
        <p
          v-else
          class="sz-alt-metin"
        >
          {{ t('stokZekasi.toplamaAktifDegil') }}
        </p>

        <h3 class="sz-alt-baslik">
          {{ t('stokZekasi.toplamaKalemler') }}
        </h3>
        <EmptyState
          v-if="!toplamaDetay.kalemler || !toplamaDetay.kalemler.length"
          kompakt
          icon="pi pi-list"
          :message="t('stokZekasi.toplamaKalemBos')"
        />
        <div
          v-else
          class="sz-tablo-kapsam sz-tablo-kapsam--uzun"
        >
          <table
            class="sz-tablo"
            data-test="sz-toplama-kalem-tablo"
          >
            <caption class="sr-only">
              {{ t('stokZekasi.toplamaKalemler') }}
            </caption>
            <thead>
              <tr>
                <th scope="col">
                  {{ t('stokZekasi.toplamaUrun') }}
                </th>
                <th scope="col">
                  {{ t('stokZekasi.toplamaIzleme') }}
                </th>
                <th
                  scope="col"
                  class="sz-sayi"
                >
                  {{ t('stokZekasi.toplamaIstenen') }}
                </th>
                <th
                  scope="col"
                  class="sz-sayi"
                >
                  {{ t('stokZekasi.toplamaToplanan') }}
                </th>
                <th
                  scope="col"
                  class="sz-sayi"
                >
                  {{ t('stokZekasi.toplamaKalan') }}
                </th>
                <th scope="col">
                  {{ t('stokZekasi.toplamaSeri') }}
                </th>
                <th scope="col">
                  {{ t('stokZekasi.toplamaLokasyon') }}
                </th>
                <th scope="col">
                  {{ t('stokZekasi.toplamaDurum') }}
                </th>
                <th
                  v-if="toplamaAktifMi"
                  scope="col"
                >
                  {{ t('stokZekasi.toplamaTopla') }}
                </th>
                <th scope="col">
                  {{ t('stokZekasi.toplamaFarkNedeni') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="k in toplamaDetay.kalemler"
                :key="k.id"
                data-test="sz-toplama-kalem-satiri"
              >
                <td>
                  <strong>{{ k.stokAd || '-' }}</strong>
                  <small
                    v-if="k.stokKodu"
                    class="sz-alt-metin sz-blok"
                  >{{ k.stokKodu }}</small>
                </td>
                <td>
                  <Tag
                    :value="izlemeEtiketi(k.izlemeTipi)"
                    severity="secondary"
                  />
                </td>
                <td class="sz-sayi">
                  {{ sayiBicim(k.istenenMiktar, 2) }} {{ k.birim || '' }}
                </td>
                <td class="sz-sayi">
                  {{ sayiBicim(k.toplananMiktar, 2) }} {{ k.birim || '' }}
                </td>
                <td class="sz-sayi">
                  <strong :class="{ 'sz-kalan-var': Number(k.kalanMiktar || 0) > 0 }">
                    {{ sayiBicim(k.kalanMiktar, 2) }} {{ k.birim || '' }}
                  </strong>
                </td>
                <td>
                  {{ k.seriNo || '-' }}
                </td>
                <td>
                  {{ k.lokasyonKod || lokasyonKodu(k.lokasyonId) }}
                </td>
                <td>
                  <Tag
                    :value="durumEtiketi(k.durum)"
                    :severity="durumSeverity(k.durum)"
                  />
                </td>
                <td v-if="toplamaAktifMi">
                  <div
                    v-if="Number(k.kalanMiktar || 0) > 0"
                    class="sz-mini-islem"
                  >
                    <InputNumber
                      v-model="toplamaMiktarlar[k.id]"
                      :min="0"
                      :max="Number(k.kalanMiktar || 0)"
                      :max-fraction-digits="4"
                      :aria-label="t('stokZekasi.miktar')"
                      class="sz-mini-girdi"
                    />
                    <Button
                      :label="t('stokZekasi.toplamaTopla')"
                      icon="pi pi-check"
                      size="small"
                      outlined
                      :disabled="toplamaIslemde"
                      data-test="sz-kalem-topla"
                      @click="toplamaKalemTopla(k)"
                    />
                  </div>
                  <span
                    v-else
                    class="sz-alt-metin"
                  >-</span>
                </td>
                <td>
                  <div
                    v-if="Number(k.kalanMiktar || 0) > 0"
                    class="sz-mini-islem"
                  >
                    <InputText
                      v-model="farkNedenleri[k.id]"
                      :placeholder="t('stokZekasi.toplamaFarkNedeniPlaceholder')"
                      :aria-label="t('stokZekasi.toplamaFarkNedeni')"
                      class="sz-mini-girdi"
                      :maxlength="300"
                      data-test="sz-fark-nedeni"
                    />
                    <Button
                      icon="pi pi-save"
                      size="small"
                      outlined
                      :aria-label="t('stokZekasi.toplamaFarkKaydet')"
                      :title="t('stokZekasi.toplamaFarkKaydet')"
                      data-test="sz-fark-kaydet"
                      @click="toplamaFarkKaydet(k)"
                    />
                  </div>
                  <span v-else>{{ k.farkNedeni || '-' }}</span>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
      <template #footer>
        <Button
          :label="t('stokZekasi.kapat')"
          icon="pi pi-times"
          text
          @click="toplamaDetayDialog = false"
        />
        <template v-if="toplamaDetay && toplamaAktifMi">
          <Button
            :label="t('stokZekasi.toplamaIptal')"
            icon="pi pi-ban"
            severity="danger"
            outlined
            data-test="sz-toplama-iptal"
            @click="toplamaIptalIste"
          />
          <Button
            :label="t('stokZekasi.toplamaTamamla')"
            icon="pi pi-check-circle"
            data-test="sz-toplama-tamamla"
            @click="toplamaTamamlaIste"
          />
        </template>
      </template>
    </AppDialog>

    <!-- SAYIM OLUSTUR -->
    <AppDialog
      v-model:visible="sayimOlusturDialog"
      :header="t('stokZekasi.sayimYeni')"
      size="sm"
    >
      <div class="sz-form">
        <div class="sz-alan">
          <label for="sz-sayim-depo">{{ t('stokZekasi.sayimDepo') }}</label>
          <Select
            v-model="sayimOlusturForm.depoId"
            input-id="sz-sayim-depo"
            :options="depoFiltreSecenekleri"
            option-label="label"
            option-value="value"
            :placeholder="t('stokZekasi.sayimDepoOpsiyonel')"
            class="sz-secim"
          />
        </div>
        <div class="sz-alan">
          <label for="sz-sayim-baslik">{{ t('stokZekasi.sayimBaslikAlani') }}</label>
          <InputText
            id="sz-sayim-baslik"
            v-model="sayimOlusturForm.baslik"
            :placeholder="t('stokZekasi.sayimBaslikPlaceholder')"
            class="sz-secim"
            :maxlength="150"
          />
        </div>
      </div>
      <template #footer>
        <Button
          :label="t('stokZekasi.onayVazgec')"
          icon="pi pi-times"
          text
          @click="sayimOlusturDialog = false"
        />
        <Button
          :label="t('stokZekasi.sayimOturumOlustur')"
          icon="pi pi-check"
          :loading="sayimOlusturuluyor"
          data-test="sz-sayim-olustur-kaydet"
          @click="sayimOlustur"
        />
      </template>
    </AppDialog>

    <!-- SAYIM DETAY -->
    <AppDialog
      v-model:visible="sayimDetayDialog"
      :header="sayimDetay?.baslik || t('stokZekasi.sayimDetay')"
      size="xl"
    >
      <div
        v-if="sayimDetayYukleniyor && !sayimDetay"
        class="sz-bolum-iskelet"
      >
        <SkeletonLoader
          :count="4"
          height="36px"
        />
      </div>
      <div
        v-else-if="sayimDetay"
        class="sz-form sz-detay"
        data-test="sz-sayim-detay"
      >
        <div class="sz-detay-ozet">
          <span>{{ t('stokZekasi.sayimDepo') }}: <strong>{{ sayimDetay.depoAd || depoAdi(sayimDetay.depoId) }}</strong></span>
          <Tag
            :value="durumEtiketi(sayimDetay.durum)"
            :severity="durumSeverity(sayimDetay.durum)"
          />
          <span>{{ t('stokZekasi.sayimKalemSayisi') }}: <strong>{{ sayimDetay.kalemSayisi ?? 0 }}</strong></span>
          <span>{{ t('stokZekasi.sayimFarkliKalem') }}: <strong>{{ sayimDetay.farkliKalemSayisi ?? 0 }}</strong></span>
          <span :class="farkSinifi(sayimDetay.toplamFark)">
            {{ t('stokZekasi.sayimToplamFark') }}: <strong>{{ farkMetni(sayimDetay.toplamFark) }}</strong>
          </span>
        </div>

        <div
          v-if="sayimAktifMi"
          class="sz-tarama"
        >
          <div class="sz-tarama-satir">
            <InputText
              v-model="sayimTarama"
              :placeholder="t('stokZekasi.sayimTaramaPlaceholder')"
              :aria-label="t('stokZekasi.sayimTaramaPlaceholder')"
              class="sz-tarama-girdi"
              autocomplete="off"
              data-test="sz-sayim-tarama"
              @keyup.enter="sayimTara"
            />
            <InputNumber
              v-model="sayimTaramaAdet"
              :min="0"
              :max-fraction-digits="4"
              :aria-label="t('stokZekasi.sayimTaramaAdet')"
              class="sz-sayim-adet"
            />
            <Button
              :label="t('stokZekasi.sayimTaraBtn')"
              icon="pi pi-search"
              :loading="sayimIslemde"
              data-test="sz-sayim-tara-btn"
              @click="sayimTara"
            />
          </div>
        </div>
        <p
          v-else
          class="sz-alt-metin"
        >
          {{ t('stokZekasi.sayimKapali') }}
        </p>

        <div class="sz-sayim-arac">
          <h3 class="sz-alt-baslik">
            {{ t('stokZekasi.sayimSatirlar') }}
          </h3>
          <div class="sz-alan sz-alan--yatay">
            <ToggleSwitch
              v-model="sayimSadeceFarkli"
              input-id="sz-sayim-farkli"
            />
            <label for="sz-sayim-farkli">{{ t('stokZekasi.sayimSadeceFarkli') }}</label>
          </div>
        </div>
        <EmptyState
          v-if="!sayimSatirlari.length"
          kompakt
          icon="pi pi-list"
          :message="t('stokZekasi.veriYok')"
        />
        <div
          v-else
          class="sz-tablo-kapsam sz-tablo-kapsam--uzun"
        >
          <table
            class="sz-tablo"
            data-test="sz-sayim-satir-tablo"
          >
            <caption class="sr-only">
              {{ t('stokZekasi.sayimSatirlar') }}
            </caption>
            <thead>
              <tr>
                <th scope="col">
                  {{ t('stokZekasi.sayimUrun') }}
                </th>
                <th
                  scope="col"
                  class="sz-sayi"
                >
                  {{ t('stokZekasi.sayimBeklenen') }}
                </th>
                <th
                  scope="col"
                  class="sz-sayi"
                >
                  {{ t('stokZekasi.sayimSayilan') }}
                </th>
                <th
                  scope="col"
                  class="sz-sayi"
                >
                  {{ t('stokZekasi.sayimFark') }}
                </th>
                <th scope="col">
                  {{ t('stokZekasi.sayimDurum') }}
                </th>
                <th
                  v-if="sayimAktifMi"
                  scope="col"
                >
                  {{ t('stokZekasi.sayimKaydet') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="s in sayimSatirlari"
                :key="s.id"
                data-test="sz-sayim-satir-satiri"
              >
                <td>
                  <strong>{{ s.stokAdi || '-' }}</strong>
                </td>
                <td class="sz-sayi">
                  {{ sayiBicim(s.beklenenMiktar, 2) }}
                </td>
                <td class="sz-sayi">
                  <InputNumber
                    v-if="sayimAktifMi"
                    v-model="sayimDegerler[s.id]"
                    :min="0"
                    :max-fraction-digits="4"
                    :aria-label="t('stokZekasi.sayimSayilan')"
                    class="sz-mini-girdi"
                    data-test="sz-sayim-sayilan-girdi"
                  />
                  <span v-else>{{ sayiBicim(s.sayilanMiktar, 2) }}</span>
                </td>
                <td
                  class="sz-sayi"
                  :class="farkSinifi(s.fark)"
                >
                  <strong>{{ farkMetni(s.fark) }}</strong>
                </td>
                <td>
                  <Tag
                    :value="s.sayildi ? t('stokZekasi.sayimSatirSayildi') : t('stokZekasi.sayimSatirBekliyor')"
                    :severity="s.sayildi ? 'success' : 'secondary'"
                  />
                </td>
                <td v-if="sayimAktifMi">
                  <Button
                    :label="t('stokZekasi.sayimKaydet')"
                    icon="pi pi-check"
                    size="small"
                    outlined
                    :disabled="sayimIslemde"
                    data-test="sz-sayim-satir-kaydet"
                    @click="sayimSatirKaydet(s)"
                  />
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
      <template #footer>
        <Button
          :label="t('stokZekasi.kapat')"
          icon="pi pi-times"
          text
          @click="sayimDetayDialog = false"
        />
        <template v-if="sayimDetay && sayimAktifMi">
          <Button
            :label="t('stokZekasi.sayimIptal')"
            icon="pi pi-ban"
            severity="danger"
            outlined
            data-test="sz-sayim-iptal"
            @click="sayimIptalIste"
          />
          <Button
            :label="t('stokZekasi.sayimTamamla')"
            icon="pi pi-check-circle"
            data-test="sz-sayim-tamamla"
            @click="sayimTamamlaIste"
          />
        </template>
      </template>
    </AppDialog>

    <!-- ONAY -->
    <AppDialog
      v-model:visible="onay.acik"
      :header="onay.baslik"
      size="xs"
    >
      <p class="sz-onay-metin">
        {{ onay.mesaj }}
      </p>
      <template #footer>
        <Button
          :label="onay.onayIptal"
          icon="pi pi-times"
          text
          @click="onay.acik = false"
        />
        <Button
          :label="onay.onayLabel"
          icon="pi pi-check"
          :severity="onay.tehlikeli ? 'danger' : undefined"
          :loading="onay.calisiyor"
          data-test="sz-onay-evet"
          @click="onayCalistir"
        />
      </template>
    </AppDialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import { useI18n } from 'vue-i18n'
import PageHeader from '../components/PageHeader.vue'
import KpiKart from '../components/KpiKart.vue'
import AppDialog from '../components/AppDialog.vue'
import EmptyState from '../components/EmptyState.vue'
import SkeletonLoader from '../components/SkeletonLoader.vue'
import Button from 'primevue/button'
import Tag from 'primevue/tag'
import InputText from 'primevue/inputtext'
import InputNumber from 'primevue/inputnumber'
import Select from 'primevue/select'
import DatePicker from 'primevue/datepicker'
import ToggleSwitch from 'primevue/toggleswitch'
import {
  stokZekasiAPI,
  stokAPI,
  depoAPI,
  siparisAPI,
  perakendeRaporAPI,
  tedarikSiparisOneriAPI
} from '../api/index.js'
import { unwrapList } from '../api/utils/unwrap.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { formatCurrency, formatDate, formatDateTime, getLocalDateString } from '../utils/format.js'

const route = useRoute()
const { t, locale } = useI18n()
const toastBildirim = useToastBildirim()

/* ---------- Yardimcilar ---------- */
const hataMesaji = (err, anahtar) => err?.response?.data?.message || t(anahtar)

const sayiBicim = (deger, basamak = 2) => {
  if (deger === null || deger === undefined || deger === '') return '-'
  const sayi = Number(deger)
  if (!Number.isFinite(sayi)) return String(deger)
  return sayi.toLocaleString(locale.value === 'en' ? 'en-GB' : 'tr-TR', {
    minimumFractionDigits: basamak >= 2 ? 2 : 0,
    maximumFractionDigits: basamak
  })
}
const para = (deger) => formatCurrency(deger)
const tarih = (deger) => formatDate(deger) || '-'
const tarihSaat = (deger) => formatDateTime(deger) || '-'

const farkSinifi = (fark) => {
  const n = Number(fark || 0)
  if (n > 0) return 'sz-fark--poz'
  if (n < 0) return 'sz-fark--neg'
  return 'sz-fark--sifir'
}
const farkMetni = (fark) => {
  if (fark === null || fark === undefined || fark === '') return '-'
  const n = Number(fark)
  if (!Number.isFinite(n)) return String(fark)
  const metin = n.toLocaleString(locale.value === 'en' ? 'en-GB' : 'tr-TR', {
    maximumFractionDigits: 3
  })
  return n > 0 ? `+${metin}` : metin
}

const izlemeEtiketi = (tip) => {
  const harita = {
    ADET: 'stokZekasi.izlemeADET',
    SERI: 'stokZekasi.izlemeSERI',
    LOT: 'stokZekasi.izlemeLOT',
    RULO: 'stokZekasi.izlemeRULO'
  }
  return harita[tip] ? t(harita[tip]) : tip || '-'
}
const durumEtiketi = (durum) => {
  if (!durum) return '-'
  const bilinen = [
    'BEKLIYOR',
    'TOPLANIYOR',
    'TAMAMLANDI',
    'TOPLANDI',
    'KISMI_TOPLANDI',
    'KISMEN_TOPLANDI',
    'IPTAL',
    'ACIK',
    'TASLAK',
    'STOKTA',
    'KISMI',
    'TUKETILDI'
  ]
  return bilinen.includes(durum) ? t(`stokZekasi.durum${durum}`) : durum
}
const durumSeverity = (durum) => {
  if (['TAMAMLANDI', 'TOPLANDI', 'STOKTA'].includes(durum)) return 'success'
  if (['IPTAL', 'TUKETILDI'].includes(durum)) return 'danger'
  if (['BEKLIYOR', 'TOPLANIYOR', 'ACIK', 'TASLAK', 'KISMI', 'KISMI_TOPLANDI', 'KISMEN_TOPLANDI'].includes(durum)) {
    return 'warn'
  }
  return 'secondary'
}
const turEtiketi = (tur) => {
  if (tur === 'GIRIS') return t('stokZekasi.turGIRIS')
  if (tur === 'CIKIS') return t('stokZekasi.turCIKIS')
  return tur || '-'
}
const aralikEtiketi = (aralik) => {
  const harita = {
    '0-30': 'stokZekasi.aralik0_30',
    '31-60': 'stokZekasi.aralik31_60',
    '61-90': 'stokZekasi.aralik61_90',
    '90+': 'stokZekasi.aralik90Plus'
  }
  return harita[aralik] ? t(harita[aralik]) : t('stokZekasi.aralikBilinmiyor')
}
const aralikSeverity = (aralik) => {
  if (aralik === '0-30') return 'success'
  if (aralik === '31-60') return 'info'
  if (aralik === '61-90') return 'warn'
  if (aralik === '90+') return 'danger'
  return 'secondary'
}
const iliskiTurEtiketi = (tur) => {
  if (tur === 'UYUMLULUK') return t('stokZekasi.iliskiTurUyumluluk')
  if (tur === 'ALTERNATIF') return t('stokZekasi.iliskiTurAlternatif')
  return tur || '-'
}

/* ---------- Ortak referanslar ---------- */
const depolar = ref([])
const stoklar = ref([])

const depolarYukle = async () => {
  try {
    const r = await depoAPI.getAll({ size: 200 })
    depolar.value = unwrapList(r)
  } catch {
    depolar.value = []
  }
}
const stoklariYukle = async () => {
  try {
    const r = await stokAPI.getAll({ size: 500 })
    stoklar.value = unwrapList(r)
  } catch {
    stoklar.value = []
  }
}
const depoAdi = (id) => {
  if (id == null) return '-'
  const d = depolar.value.find((x) => x.id === id)
  return d?.ad || `#${id}`
}
const depoSecenekleri = computed(() =>
  depolar.value.map((d) => ({ value: d.id, label: d.ad || `#${d.id}` }))
)
const depoFiltreSecenekleri = computed(() => [
  { value: null, label: t('stokZekasi.tumu') },
  ...depoSecenekleri.value
])
const stokSecenekleri = computed(() =>
  stoklar.value.map((s) => ({
    value: s.id,
    label: `${s.stokKodu ? `${s.stokKodu} - ` : ''}${s.ad || `#${s.id}`}`
  }))
)
const stokFiltreSecenekleri = computed(() => [
  { value: null, label: t('stokZekasi.tumu') },
  ...stokSecenekleri.value
])

/* ---------- Ozet + yaslandirma ---------- */
const ozet = ref(null)
const ozetYukleniyor = ref(false)
const ozetHata = ref('')
const yasBos = () => ({ satirlar: [], aralikDegerleri: {}, toplamDeger: 0, kalemSayisi: 0 })
const yas = ref(yasBos())
const yasYukleniyor = ref(false)

const genelYukle = async () => {
  ozetYukleniyor.value = true
  yasYukleniyor.value = true
  ozetHata.value = ''
  const [o, y] = await Promise.allSettled([stokZekasiAPI.ozet(), stokZekasiAPI.yaslandirma()])
  if (o.status === 'fulfilled') {
    ozet.value = o.value?.data || null
  } else {
    ozetHata.value = hataMesaji(o.reason, 'stokZekasi.hataYukleme')
  }
  if (y.status === 'fulfilled') {
    const d = y.value?.data || {}
    yas.value = {
      satirlar: Array.isArray(d.satirlar) ? d.satirlar : [],
      aralikDegerleri: d.aralikDegerleri || {},
      toplamDeger: d.toplamDeger ?? 0,
      kalemSayisi: d.kalemSayisi ?? 0
    }
  }
  yasYukleniyor.value = false
  ozetYukleniyor.value = false
}
const yasAralikListesi = computed(() => {
  const liste = ['0-30', '31-60', '61-90', '90+']
  if (yas.value.aralikDegerleri?.BILINMIYOR != null) liste.push('BILINMIYOR')
  return liste
})
const yasAralikDegeri = (aralik) => yas.value.aralikDegerleri?.[aralik] ?? 0

/* ---------- Sekmeler ---------- */
const aktifSekme = ref('genel')
const sekmeler = computed(() => [
  { id: 'genel', label: t('stokZekasi.sekmeGenel'), icon: 'pi pi-chart-pie' },
  { id: 'uyumluluk', label: t('stokZekasi.sekmeUyumluluk'), icon: 'pi pi-link' },
  { id: 'rulo', label: t('stokZekasi.sekmeRulo'), icon: 'pi pi-sync' },
  { id: 'lokasyon', label: t('stokZekasi.sekmeLokasyon'), icon: 'pi pi-map-marker' },
  { id: 'toplama', label: t('stokZekasi.sekmeToplama'), icon: 'pi pi-list-check' },
  { id: 'sayim', label: t('stokZekasi.sekmeSayim'), icon: 'pi pi-list' },
  { id: 'analitik', label: t('stokZekasi.sekmeAnalitik'), icon: 'pi pi-chart-line' }
])
const sekmeSec = (id) => {
  if (aktifSekme.value === id) return
  aktifSekme.value = id
  sekmeYukle(id)
}
const sekmeKaydir = (yon) => {
  const idler = sekmeler.value.map((s) => s.id)
  const indeks = idler.indexOf(aktifSekme.value)
  const yeni = idler[(indeks + yon + idler.length) % idler.length]
  sekmeSec(yeni)
}
const sekmeYukle = (id) => {
  if (id === 'uyumluluk') iliskileriYukle()
  else if (id === 'rulo') {
    lokasyonlariYukle()
    rulolariYukle()
  } else if (id === 'lokasyon') lokasyonlariYukle()
  else if (id === 'toplama') {
    toplamalariYukle()
    siparisleriYukle()
  } else if (id === 'sayim') sayimlariYukle()
  else if (id === 'analitik') {
    disOzetleriYukle()
    if (analitikStokId.value && !hareketler.value.length) hareketGecmisiYukle()
    if (!yas.value.satirlar.length) genelYukle()
  }
}

const yenileniyor = ref(false)
const yenile = async () => {
  yenileniyor.value = true
  try {
    await genelYukle()
    sekmeYukle(aktifSekme.value)
  } finally {
    yenileniyor.value = false
  }
}

/* ---------- Onay diyalogu ---------- */
const onay = ref({
  acik: false,
  baslik: '',
  mesaj: '',
  onayLabel: '',
  onayIptal: '',
  tehlikeli: true,
  calisiyor: false,
  islem: null
})
const onayAc = ({ baslik, mesaj, onayLabel, tehlikeli = true, islem }) => {
  onay.value = {
    acik: true,
    baslik,
    mesaj,
    onayLabel: onayLabel || t('stokZekasi.onayEvet'),
    onayIptal: t('stokZekasi.onayVazgec'),
    tehlikeli,
    calisiyor: false,
    islem
  }
}
const onayCalistir = async () => {
  if (!onay.value.islem) {
    onay.value.acik = false
    return
  }
  onay.value.calisiyor = true
  try {
    await onay.value.islem()
  } finally {
    onay.value.calisiyor = false
    onay.value.acik = false
  }
}

/* ---------- Uyumluluk / alternatif ---------- */
const iliskiler = ref([])
const iliskiYukleniyor = ref(false)
const iliskiTurFiltre = ref(null)
const iliskiTurFiltreSecenekleri = computed(() => [
  { value: null, label: t('stokZekasi.tumu') },
  { value: 'UYUMLULUK', label: t('stokZekasi.iliskiTurUyumluluk') },
  { value: 'ALTERNATIF', label: t('stokZekasi.iliskiTurAlternatif') }
])
const iliskiTurSecenekleri = computed(() => [
  { value: 'UYUMLULUK', label: t('stokZekasi.iliskiTurUyumluluk') },
  { value: 'ALTERNATIF', label: t('stokZekasi.iliskiTurAlternatif') }
])

const iliskileriYukle = async () => {
  iliskiYukleniyor.value = true
  try {
    const params = {}
    if (iliskiTurFiltre.value) params.tur = iliskiTurFiltre.value
    const r = await stokZekasiAPI.iliskiler(params)
    iliskiler.value = Array.isArray(r?.data) ? r.data : unwrapList(r)
  } catch (err) {
    iliskiler.value = []
    toastBildirim.hata(hataMesaji(err, 'stokZekasi.hataYukleme'))
  } finally {
    iliskiYukleniyor.value = false
  }
}

const iliskiDialog = ref(false)
const iliskiKaydediliyor = ref(false)
const iliskiForm = ref({ kaynakStokId: null, hedefStokId: null, tur: 'UYUMLULUK', oncelik: 1, aciklama: '' })
const iliskiDialogAc = () => {
  iliskiForm.value = { kaynakStokId: null, hedefStokId: null, tur: 'UYUMLULUK', oncelik: 1, aciklama: '' }
  iliskiDialog.value = true
}
const iliskiKaydet = async () => {
  if (!iliskiForm.value.kaynakStokId || !iliskiForm.value.hedefStokId) {
    toastBildirim.uyari(t('stokZekasi.iliskiKaynakHedefZorunlu'))
    return
  }
  iliskiKaydediliyor.value = true
  try {
    await stokZekasiAPI.iliskiKaydet({
      kaynakStokId: iliskiForm.value.kaynakStokId,
      hedefStokId: iliskiForm.value.hedefStokId,
      tur: iliskiForm.value.tur || 'UYUMLULUK',
      oncelik: Number(iliskiForm.value.oncelik) || 1,
      aciklama: String(iliskiForm.value.aciklama || '').trim() || null
    })
    iliskiDialog.value = false
    toastBildirim.basarili(t('stokZekasi.iliskiKaydedildi'))
    await Promise.allSettled([iliskileriYukle(), genelYukle()])
  } catch (err) {
    toastBildirim.hata(hataMesaji(err, 'stokZekasi.islemBasarisiz'))
  } finally {
    iliskiKaydediliyor.value = false
  }
}
const iliskiSilIste = (i) => {
  onayAc({
    baslik: t('stokZekasi.silmeBaslik'),
    mesaj: t('stokZekasi.iliskiSilOnay', { ad: i.hedefAd || i.kaynakAd || '-' }),
    onayLabel: t('common.delete'),
    islem: async () => {
      try {
        await stokZekasiAPI.iliskiSil(i.id)
        toastBildirim.basarili(t('stokZekasi.iliskiSilindi'))
        await Promise.allSettled([iliskileriYukle(), genelYukle()])
      } catch (err) {
        toastBildirim.hata(hataMesaji(err, 'stokZekasi.islemBasarisiz'))
      }
    }
  })
}

/* ---------- Lokasyonlar ---------- */
const lokasyonlar = ref([])
const lokasyonYukleniyor = ref(false)
const lokasyonFiltreDepo = ref(null)

const lokasyonlariYukle = async () => {
  lokasyonYukleniyor.value = true
  try {
    const r = await stokZekasiAPI.lokasyonlar()
    lokasyonlar.value = Array.isArray(r?.data) ? r.data : unwrapList(r)
  } catch (err) {
    lokasyonlar.value = []
    toastBildirim.hata(hataMesaji(err, 'stokZekasi.hataYukleme'))
  } finally {
    lokasyonYukleniyor.value = false
  }
}
const filtreliLokasyonlar = computed(() =>
  lokasyonlar.value.filter((l) => lokasyonFiltreDepo.value == null || l.depoId === lokasyonFiltreDepo.value)
)
const lokasyonKodu = (id) => {
  if (id == null) return '-'
  const l = lokasyonlar.value.find((x) => x.id === id)
  return l?.kod || `#${id}`
}

const lokasyonDialog = ref(false)
const lokasyonKaydediliyor = ref(false)
const lokasyonBosForm = () => ({
  id: null,
  depoId: null,
  kod: '',
  ad: '',
  koridor: '',
  raf: '',
  bolum: '',
  barkod: '',
  aktif: true
})
const lokasyonForm = ref(lokasyonBosForm())
const lokasyonDialogAc = (l = null) => {
  if (l) {
    lokasyonForm.value = {
      id: l.id,
      depoId: l.depoId,
      kod: l.kod || '',
      ad: l.ad || '',
      koridor: l.koridor || '',
      raf: l.raf || '',
      bolum: l.bolum || '',
      barkod: l.barkod || '',
      aktif: l.aktif !== false
    }
  } else {
    lokasyonForm.value = lokasyonBosForm()
    if (lokasyonFiltreDepo.value != null) lokasyonForm.value.depoId = lokasyonFiltreDepo.value
  }
  lokasyonDialog.value = true
}
const lokasyonKaydet = async () => {
  const f = lokasyonForm.value
  if (f.depoId == null) {
    toastBildirim.uyari(t('stokZekasi.lokasyonDepoZorunlu'))
    return
  }
  if (!String(f.kod || '').trim()) {
    toastBildirim.uyari(t('stokZekasi.lokasyonKodZorunlu'))
    return
  }
  lokasyonKaydediliyor.value = true
  try {
    await stokZekasiAPI.lokasyonKaydet({
      depoId: f.depoId,
      kod: String(f.kod).trim(),
      ad: String(f.ad || '').trim() || null,
      koridor: String(f.koridor || '').trim() || null,
      raf: String(f.raf || '').trim() || null,
      bolum: String(f.bolum || '').trim() || null,
      barkod: String(f.barkod || '').trim() || null,
      aktif: !!f.aktif
    })
    lokasyonDialog.value = false
    toastBildirim.basarili(t('stokZekasi.lokasyonKaydedildi'))
    await Promise.allSettled([lokasyonlariYukle(), genelYukle()])
  } catch (err) {
    toastBildirim.hata(hataMesaji(err, 'stokZekasi.islemBasarisiz'))
  } finally {
    lokasyonKaydediliyor.value = false
  }
}
const lokasyonSilIste = (l) => {
  onayAc({
    baslik: t('stokZekasi.silmeBaslik'),
    mesaj: t('stokZekasi.lokasyonSilOnay', { kod: l.kod || `#${l.id}` }),
    onayLabel: t('common.delete'),
    islem: async () => {
      try {
        await stokZekasiAPI.lokasyonSil(l.id)
        toastBildirim.basarili(t('stokZekasi.lokasyonSilindi'))
        await Promise.allSettled([lokasyonlariYukle(), genelYukle()])
      } catch (err) {
        toastBildirim.hata(hataMesaji(err, 'stokZekasi.islemBasarisiz'))
      }
    }
  })
}

const lokasyonStokDialog = ref(false)
const lokasyonStokKaydediliyor = ref(false)
const lokasyonStokHedef = ref(null)
const lokasyonStokForm = ref({ stokId: null, miktar: null })
const lokasyonStokAtaAc = (l) => {
  lokasyonStokHedef.value = l
  lokasyonStokForm.value = { stokId: null, miktar: null }
  lokasyonStokDialog.value = true
}
const lokasyonStokAtaKaydet = async () => {
  if (!lokasyonStokHedef.value) return
  const f = lokasyonStokForm.value
  if (f.stokId == null || f.miktar == null || f.miktar === '') {
    toastBildirim.uyari(t('stokZekasi.lokasyonStokZorunlu'))
    return
  }
  const miktar = Number(f.miktar)
  if (!Number.isFinite(miktar) || miktar < 0) {
    toastBildirim.uyari(t('stokZekasi.lokasyonStokZorunlu'))
    return
  }
  lokasyonStokKaydediliyor.value = true
  try {
    await stokZekasiAPI.lokasyonStokAyarla(lokasyonStokHedef.value.id, { stokId: f.stokId, miktar })
    lokasyonStokDialog.value = false
    toastBildirim.basarili(t('stokZekasi.lokasyonStokKaydedildi'))
    await Promise.allSettled([lokasyonlariYukle(), genelYukle()])
  } catch (err) {
    toastBildirim.hata(hataMesaji(err, 'stokZekasi.islemBasarisiz'))
  } finally {
    lokasyonStokKaydediliyor.value = false
  }
}

/* ---------- Rulo ---------- */
const rulolar = ref([])
const ruloYukleniyor = ref(false)
const ruloFiltreDepo = ref(null)
const ruloFiltreStok = ref(null)

const rulolariYukle = async () => {
  ruloYukleniyor.value = true
  try {
    const params = {}
    if (ruloFiltreDepo.value != null) params.depoId = ruloFiltreDepo.value
    if (ruloFiltreStok.value != null) params.stokId = ruloFiltreStok.value
    const r = await stokZekasiAPI.rulolar(params)
    rulolar.value = Array.isArray(r?.data) ? r.data : unwrapList(r)
  } catch (err) {
    rulolar.value = []
    toastBildirim.hata(hataMesaji(err, 'stokZekasi.hataYukleme'))
  } finally {
    ruloYukleniyor.value = false
  }
}
const ruloYuzde = (r) => {
  const toplam = Number(r?.miktar || 0)
  const kalan = Number(r?.kalanMiktar || 0)
  if (!Number.isFinite(toplam) || toplam <= 0 || !Number.isFinite(kalan)) return 0
  return Math.max(0, Math.min(100, Math.round((kalan / toplam) * 100)))
}

const ruloGirisDialog = ref(false)
const ruloGirisKaydediliyor = ref(false)
const ruloGirisBosForm = () => ({
  stokId: null,
  depoId: null,
  lokasyonId: null,
  seriNo: '',
  uzunluk: null,
  birimMaliyet: null,
  aciklama: ''
})
const ruloGirisForm = ref(ruloGirisBosForm())
const ruloGirisLokasyonSecenekleri = computed(() =>
  lokasyonlar.value
    .filter((l) => l.aktif !== false && (ruloGirisForm.value.depoId == null || l.depoId === ruloGirisForm.value.depoId))
    .map((l) => ({ value: l.id, label: `${l.kod}${l.ad ? ` - ${l.ad}` : ''}` }))
)
const ruloGirisAc = () => {
  ruloGirisForm.value = ruloGirisBosForm()
  if (ruloFiltreDepo.value != null) ruloGirisForm.value.depoId = ruloFiltreDepo.value
  if (ruloFiltreStok.value != null) ruloGirisForm.value.stokId = ruloFiltreStok.value
  ruloGirisDialog.value = true
}
const ruloGirisKaydet = async () => {
  const f = ruloGirisForm.value
  if (f.stokId == null) {
    toastBildirim.uyari(t('stokZekasi.ruloStokZorunlu'))
    return
  }
  if (f.depoId == null) {
    toastBildirim.uyari(t('stokZekasi.ruloDepoZorunlu'))
    return
  }
  const uzunluk = Number(f.uzunluk)
  if (!Number.isFinite(uzunluk) || uzunluk <= 0) {
    toastBildirim.uyari(t('stokZekasi.ruloUzunlukGecersiz'))
    return
  }
  ruloGirisKaydediliyor.value = true
  try {
    await stokZekasiAPI.ruloGiris({
      stokId: f.stokId,
      depoId: f.depoId,
      lokasyonId: f.lokasyonId ?? null,
      seriNo: String(f.seriNo || '').trim() || null,
      uzunluk,
      birimMaliyet: f.birimMaliyet == null || f.birimMaliyet === '' ? null : Number(f.birimMaliyet),
      aciklama: String(f.aciklama || '').trim() || null
    })
    ruloGirisDialog.value = false
    toastBildirim.basarili(t('stokZekasi.ruloGirisKaydedildi'))
    await Promise.allSettled([rulolariYukle(), lokasyonlariYukle(), genelYukle()])
  } catch (err) {
    toastBildirim.hata(hataMesaji(err, 'stokZekasi.islemBasarisiz'))
  } finally {
    ruloGirisKaydediliyor.value = false
  }
}

const ruloCikisDialog = ref(false)
const ruloCikisKaydediliyor = ref(false)
const ruloCikisHedef = ref(null)
const ruloCikisForm = ref({ miktar: null, aciklama: '' })
const ruloCikisKalan = computed(() => {
  if (!ruloCikisHedef.value) return 0
  return rulolar.value
    .filter((r) => r.stokId === ruloCikisHedef.value.stokId && (ruloCikisHedef.value.depoId == null || r.depoId === ruloCikisHedef.value.depoId))
    .reduce((toplam, r) => toplam + (Number(r.kalanMiktar || 0) || 0), 0)
})
const ruloCikisAc = (r) => {
  ruloCikisHedef.value = {
    stokId: r.stokId,
    depoId: r.depoId ?? null,
    ad: r.stokAdi || r.seriNo || '-'
  }
  ruloCikisForm.value = { miktar: null, aciklama: '' }
  ruloCikisDialog.value = true
}
const ruloCikisKaydet = async () => {
  if (!ruloCikisHedef.value) return
  const miktar = Number(ruloCikisForm.value.miktar)
  if (!Number.isFinite(miktar) || miktar <= 0) {
    toastBildirim.uyari(t('stokZekasi.ruloCikisMiktarGecersiz'))
    return
  }
  ruloCikisKaydediliyor.value = true
  try {
    await stokZekasiAPI.ruloCikis({
      stokId: ruloCikisHedef.value.stokId,
      depoId: ruloCikisHedef.value.depoId,
      miktar,
      aciklama: String(ruloCikisForm.value.aciklama || '').trim() || null
    })
    ruloCikisDialog.value = false
    toastBildirim.basarili(t('stokZekasi.ruloCikisKaydedildi'))
    await Promise.allSettled([rulolariYukle(), lokasyonlariYukle(), genelYukle()])
  } catch (err) {
    toastBildirim.hata(hataMesaji(err, 'stokZekasi.islemBasarisiz'))
  } finally {
    ruloCikisKaydediliyor.value = false
  }
}

/* ---------- Toplama ---------- */
const toplamalar = ref([])
const toplamaYukleniyor = ref(false)
const toplamaDurumFiltre = ref(null)
const toplamaDurumFiltreSecenekleri = computed(() => [
  { value: null, label: t('stokZekasi.tumu') },
  { value: 'BEKLIYOR', label: durumEtiketi('BEKLIYOR') },
  { value: 'TOPLANIYOR', label: durumEtiketi('TOPLANIYOR') },
  { value: 'TAMAMLANDI', label: durumEtiketi('TAMAMLANDI') },
  { value: 'KISMI_TOPLANDI', label: durumEtiketi('KISMI_TOPLANDI') },
  { value: 'IPTAL', label: durumEtiketi('IPTAL') }
])

const toplamalariYukle = async () => {
  toplamaYukleniyor.value = true
  try {
    const params = {}
    if (toplamaDurumFiltre.value) params.durum = toplamaDurumFiltre.value
    const r = await stokZekasiAPI.toplamalar(params)
    toplamalar.value = Array.isArray(r?.data) ? r.data : unwrapList(r)
  } catch (err) {
    toplamalar.value = []
    toastBildirim.hata(hataMesaji(err, 'stokZekasi.hataYukleme'))
  } finally {
    toplamaYukleniyor.value = false
  }
}

const siparisler = ref([])
const siparisYukleniyor = ref(false)
const siparisleriYukle = async () => {
  if (siparisYukleniyor.value) return
  siparisYukleniyor.value = true
  try {
    const r = await siparisAPI.getAll({ size: 200 })
    siparisler.value = unwrapList(r)
  } catch {
    siparisler.value = []
  } finally {
    siparisYukleniyor.value = false
  }
}
const siparisSecenekleri = computed(() =>
  siparisler.value.map((s) => {
    const cari = s.cariHesapAd || s.cariAd || ''
    return {
      value: s.id,
      label: `${s.siparisNo || `#${s.id}`}${cari ? ` - ${cari}` : ''}`
    }
  })
)

const toplamaOlusturDialog = ref(false)
const toplamaOlusturuluyor = ref(false)
const toplamaOlusturForm = ref({ siparisId: null, depoId: null })
const toplamaOlusturAc = () => {
  toplamaOlusturForm.value = { siparisId: null, depoId: null }
  toplamaOlusturDialog.value = true
}
const toplamaOlusturKaydet = async () => {
  const f = toplamaOlusturForm.value
  if (f.siparisId == null) {
    toastBildirim.uyari(t('stokZekasi.toplamaSiparisZorunlu'))
    return
  }
  if (f.depoId == null) {
    toastBildirim.uyari(t('stokZekasi.toplamaDepoZorunlu'))
    return
  }
  toplamaOlusturuluyor.value = true
  try {
    const r = await stokZekasiAPI.toplamaOlustur({ siparisId: f.siparisId, depoId: f.depoId })
    toplamaOlusturDialog.value = false
    toastBildirim.basarili(t('stokZekasi.toplamaOlusturuldu'))
    await Promise.allSettled([toplamalariYukle(), genelYukle()])
    if (r?.data?.id) await toplamaDetayAc(r.data.id)
  } catch (err) {
    toastBildirim.hata(hataMesaji(err, 'stokZekasi.islemBasarisiz'))
  } finally {
    toplamaOlusturuluyor.value = false
  }
}

const toplamaDetayDialog = ref(false)
const toplamaDetay = ref(null)
const toplamaDetayYukleniyor = ref(false)
const toplamaTarama = ref('')
const toplamaIslemde = ref(false)
const toplamaMiktarlar = ref({})
const farkNedenleri = ref({})
const toplamaAktifMi = computed(() => ['BEKLIYOR', 'TOPLANIYOR'].includes(toplamaDetay.value?.durum))

const toplamaDetayYukle = async (id) => {
  if (!id) return
  toplamaDetayYukleniyor.value = true
  try {
    const r = await stokZekasiAPI.toplama(id)
    const dto = r?.data || null
    toplamaDetay.value = dto
    const miktarlar = {}
    const nedenler = {}
    for (const k of dto?.kalemler || []) {
      const kalan = Number(k.kalanMiktar ?? Number(k.istenenMiktar || 0) - Number(k.toplananMiktar || 0))
      miktarlar[k.id] = kalan > 0 ? kalan : 0
      nedenler[k.id] = farkNedenleri.value[k.id] || k.farkNedeni || ''
    }
    toplamaMiktarlar.value = miktarlar
    farkNedenleri.value = nedenler
  } catch (err) {
    toastBildirim.hata(hataMesaji(err, 'stokZekasi.hataYukleme'))
  } finally {
    toplamaDetayYukleniyor.value = false
  }
}
const toplamaDetayAc = async (id) => {
  toplamaDetayDialog.value = true
  toplamaTarama.value = ''
  toplamaDetay.value = null
  await toplamaDetayYukle(id)
}
const toplamaYenile = async (id) => {
  await Promise.allSettled([toplamaDetayYukle(id), toplamalariYukle(), genelYukle()])
}
const toplamaTara = async () => {
  if (!toplamaDetay.value) return
  const barkod = String(toplamaTarama.value || '').trim()
  if (!barkod) {
    toastBildirim.uyari(t('stokZekasi.toplamaBarkodBos'))
    return
  }
  if (!toplamaAktifMi.value) {
    toastBildirim.uyari(t('stokZekasi.toplamaAktifDegil'))
    return
  }
  toplamaIslemde.value = true
  try {
    const r = await stokZekasiAPI.toplamaTara(toplamaDetay.value.id, barkod)
    const sonuc = r?.data || {}
    const kalan = Number(sonuc.kalanMiktar ?? 0)
    if (!sonuc.kalemId || kalan <= 0) {
      toastBildirim.uyari(t('stokZekasi.toplamaAktifDegil'))
      return
    }
    await stokZekasiAPI.kalemTopla(toplamaDetay.value.id, sonuc.kalemId, {
      miktar: kalan,
      seriId: sonuc.seriId ?? null,
      lokasyonId: sonuc.lokasyonId ?? null,
      notlar: null
    })
    toplamaTarama.value = ''
    toastBildirim.basarili(
      t('stokZekasi.toplamaTaramaBasarili', {
        ad: sonuc.stokAd || barkod,
        miktar: sayiBicim(kalan, 2)
      })
    )
    await toplamaYenile(toplamaDetay.value.id)
  } catch (err) {
    toastBildirim.hata(hataMesaji(err, 'stokZekasi.islemBasarisiz'))
  } finally {
    toplamaIslemde.value = false
  }
}
const toplamaKalemTopla = async (kalem) => {
  if (!toplamaDetay.value) return
  const miktar = Number(toplamaMiktarlar.value[kalem.id])
  if (!Number.isFinite(miktar) || miktar <= 0) {
    toastBildirim.uyari(t('stokZekasi.toplamaMiktarGecersiz'))
    return
  }
  toplamaIslemde.value = true
  try {
    await stokZekasiAPI.kalemTopla(toplamaDetay.value.id, kalem.id, {
      miktar,
      seriId: kalem.seriId ?? null,
      lokasyonId: kalem.lokasyonId ?? null,
      notlar: kalem.notlar ?? null
    })
    toastBildirim.basarili(t('stokZekasi.toplamaToplandi'))
    await toplamaYenile(toplamaDetay.value.id)
  } catch (err) {
    toastBildirim.hata(hataMesaji(err, 'stokZekasi.islemBasarisiz'))
  } finally {
    toplamaIslemde.value = false
  }
}
const toplamaFarkKaydet = async (kalem) => {
  if (!toplamaDetay.value) return
  const neden = String(farkNedenleri.value[kalem.id] || '').trim()
  if (!neden) {
    toastBildirim.uyari(t('stokZekasi.toplamaFarkNedeniZorunlu'))
    return
  }
  try {
    await stokZekasiAPI.kalemFarkNedeni(toplamaDetay.value.id, kalem.id, neden)
    toastBildirim.basarili(t('stokZekasi.toplamaFarkKaydedildi'))
    await toplamaYenile(toplamaDetay.value.id)
  } catch (err) {
    toastBildirim.hata(hataMesaji(err, 'stokZekasi.islemBasarisiz'))
  }
}
const toplamaTamamlaIste = () => {
  if (!toplamaDetay.value) return
  if (!toplamaAktifMi.value) {
    toastBildirim.uyari(t('stokZekasi.toplamaAktifDegil'))
    return
  }
  const kalemler = Array.isArray(toplamaDetay.value.kalemler) ? toplamaDetay.value.kalemler : []
  const eksikler = kalemler.filter((k) => Number(k.toplananMiktar || 0) < Number(k.istenenMiktar || 0))
  const nedensiz = eksikler.filter((k) => !String(k.farkNedeni || farkNedenleri.value[k.id] || '').trim())
  if (nedensiz.length) {
    toastBildirim.uyari(t('stokZekasi.toplamaFarkNedeniZorunlu'))
    return
  }
  const id = toplamaDetay.value.id
  onayAc({
    baslik: t('stokZekasi.onayBaslik'),
    mesaj: t('stokZekasi.toplamaTamamlaOnay'),
    onayLabel: t('stokZekasi.toplamaTamamla'),
    tehlikeli: false,
    islem: async () => {
      try {
        await stokZekasiAPI.toplamaTamamla(id)
        toastBildirim.basarili(t('stokZekasi.toplamaTamamlandi'))
        await toplamaYenile(id)
      } catch (err) {
        toastBildirim.hata(hataMesaji(err, 'stokZekasi.islemBasarisiz'))
      }
    }
  })
}
const toplamaIptalIste = () => {
  if (!toplamaDetay.value) return
  const id = toplamaDetay.value.id
  onayAc({
    baslik: t('stokZekasi.onayBaslik'),
    mesaj: t('stokZekasi.toplamaIptalOnay'),
    onayLabel: t('stokZekasi.toplamaIptal'),
    islem: async () => {
      try {
        await stokZekasiAPI.toplamaIptal(id)
        toastBildirim.basarili(t('stokZekasi.toplamaIptalEdildi'))
        await toplamaYenile(id)
      } catch (err) {
        toastBildirim.hata(hataMesaji(err, 'stokZekasi.islemBasarisiz'))
      }
    }
  })
}

/* ---------- Sayim oturumlari ---------- */
const sayimOturumlari = ref([])
const sayimYukleniyor = ref(false)
const sayimlariYukle = async () => {
  sayimYukleniyor.value = true
  try {
    const r = await stokZekasiAPI.sayimOturumlari()
    sayimOturumlari.value = Array.isArray(r?.data) ? r.data : unwrapList(r)
  } catch (err) {
    sayimOturumlari.value = []
    toastBildirim.hata(hataMesaji(err, 'stokZekasi.hataYukleme'))
  } finally {
    sayimYukleniyor.value = false
  }
}
const sayimOlusturDialog = ref(false)
const sayimOlusturuluyor = ref(false)
const sayimOlusturForm = ref({ depoId: null, baslik: '' })
const sayimOlusturAc = () => {
  sayimOlusturForm.value = { depoId: null, baslik: '' }
  sayimOlusturDialog.value = true
}
const sayimOlustur = async () => {
  const f = sayimOlusturForm.value
  sayimOlusturuluyor.value = true
  try {
    const r = await stokZekasiAPI.sayimOturumuOlustur({
      depoId: f.depoId ?? null,
      baslik: String(f.baslik || '').trim() || null
    })
    sayimOlusturDialog.value = false
    toastBildirim.basarili(t('stokZekasi.sayimOlusturuldu'))
    await Promise.allSettled([sayimlariYukle(), genelYukle()])
    if (r?.data?.id) await sayimDetayAc(r.data.id)
  } catch (err) {
    toastBildirim.hata(hataMesaji(err, 'stokZekasi.islemBasarisiz'))
  } finally {
    sayimOlusturuluyor.value = false
  }
}

const sayimDetayDialog = ref(false)
const sayimDetay = ref(null)
const sayimDetayYukleniyor = ref(false)
const sayimTarama = ref('')
const sayimTaramaAdet = ref(1)
const sayimIslemde = ref(false)
const sayimDegerler = ref({})
const sayimSadeceFarkli = ref(false)
const sayimAktifMi = computed(() => sayimDetay.value?.durum === 'ACIK')
const sayimSatirlari = computed(() => {
  const satirlar = Array.isArray(sayimDetay.value?.satirlar) ? sayimDetay.value.satirlar : []
  if (!sayimSadeceFarkli.value) return satirlar
  return satirlar.filter((s) => s.sayildi && Number(s.fark || 0) !== 0)
})

const sayimDetayYukle = async (id) => {
  if (!id) return
  sayimDetayYukleniyor.value = true
  try {
    const r = await stokZekasiAPI.sayimOturumu(id)
    const dto = r?.data || null
    sayimDetay.value = dto
    const degerler = {}
    for (const s of dto?.satirlar || []) {
      degerler[s.id] = Number(s.sayilanMiktar ?? 0)
    }
    sayimDegerler.value = degerler
  } catch (err) {
    toastBildirim.hata(hataMesaji(err, 'stokZekasi.hataYukleme'))
  } finally {
    sayimDetayYukleniyor.value = false
  }
}
const sayimDetayAc = async (id) => {
  sayimDetayDialog.value = true
  sayimDetay.value = null
  sayimTarama.value = ''
  sayimTaramaAdet.value = 1
  sayimSadeceFarkli.value = false
  await sayimDetayYukle(id)
}
const sayimYenile = async (id) => {
  await Promise.allSettled([sayimDetayYukle(id), sayimlariYukle(), genelYukle()])
}
const sayimTara = async () => {
  if (!sayimDetay.value) return
  const barkod = String(sayimTarama.value || '').trim()
  if (!barkod) {
    toastBildirim.uyari(t('stokZekasi.sayimKodZorunlu'))
    return
  }
  if (!sayimAktifMi.value) {
    toastBildirim.uyari(t('stokZekasi.sayimKapali'))
    return
  }
  const hamAdet = sayimTaramaAdet.value
  const adet = hamAdet == null || hamAdet === '' ? null : Number(hamAdet)
  if (adet != null && (!Number.isFinite(adet) || adet <= 0)) {
    toastBildirim.uyari(t('stokZekasi.toplamaMiktarGecersiz'))
    return
  }
  sayimIslemde.value = true
  try {
    const r = await stokZekasiAPI.sayimTara(sayimDetay.value.id, barkod, adet ?? 1)
    const satir = r?.data || {}
    sayimTarama.value = ''
    toastBildirim.basarili(
      t('stokZekasi.sayimTaramaBasarili', {
        ad: satir.stokAdi || barkod,
        miktar: sayiBicim(satir.sayilanMiktar, 2)
      })
    )
    await sayimYenile(sayimDetay.value.id)
  } catch (err) {
    toastBildirim.hata(hataMesaji(err, 'stokZekasi.islemBasarisiz'))
  } finally {
    sayimIslemde.value = false
  }
}
const sayimSatirKaydet = async (satir) => {
  if (!sayimDetay.value) return
  const ham = sayimDegerler.value[satir.id]
  if (ham == null || ham === '') {
    toastBildirim.uyari(t('stokZekasi.sayimSayilanGecersiz'))
    return
  }
  const sayilan = Number(ham)
  if (!Number.isFinite(sayilan) || sayilan < 0) {
    toastBildirim.uyari(t('stokZekasi.sayimSayilanGecersiz'))
    return
  }
  sayimIslemde.value = true
  try {
    await stokZekasiAPI.sayimSatirGuncelle(sayimDetay.value.id, satir.id, sayilan)
    toastBildirim.basarili(t('stokZekasi.sayimSatirGuncellendi'))
    await sayimYenile(sayimDetay.value.id)
  } catch (err) {
    toastBildirim.hata(hataMesaji(err, 'stokZekasi.islemBasarisiz'))
  } finally {
    sayimIslemde.value = false
  }
}
const sayimTamamlaIste = () => {
  if (!sayimDetay.value) return
  if (!sayimAktifMi.value) {
    toastBildirim.uyari(t('stokZekasi.sayimKapali'))
    return
  }
  const id = sayimDetay.value.id
  onayAc({
    baslik: t('stokZekasi.onayBaslik'),
    mesaj: t('stokZekasi.sayimTamamlaOnay'),
    onayLabel: t('stokZekasi.sayimTamamla'),
    tehlikeli: false,
    islem: async () => {
      try {
        await stokZekasiAPI.sayimTamamla(id)
        toastBildirim.basarili(t('stokZekasi.sayimTamamlandi'))
        await sayimYenile(id)
      } catch (err) {
        toastBildirim.hata(hataMesaji(err, 'stokZekasi.islemBasarisiz'))
      }
    }
  })
}
const sayimIptalIste = () => {
  if (!sayimDetay.value) return
  const id = sayimDetay.value.id
  onayAc({
    baslik: t('stokZekasi.onayBaslik'),
    mesaj: t('stokZekasi.sayimIptalOnay'),
    onayLabel: t('stokZekasi.sayimIptal'),
    islem: async () => {
      try {
        await stokZekasiAPI.sayimIptal(id)
        toastBildirim.basarili(t('stokZekasi.sayimIptalEdildi'))
        await sayimYenile(id)
      } catch (err) {
        toastBildirim.hata(hataMesaji(err, 'stokZekasi.islemBasarisiz'))
      }
    }
  })
}

/* ---------- Analitik ---------- */
const analitikStokId = ref(null)
const analitikBaslangic = ref(null)
const analitikBitis = ref(null)
const hareketler = ref([])
const hareketYukleniyor = ref(false)
const hareketHata = ref('')
const devirOzet = ref(null)
const tedarikOzet = ref(null)
const disOzetYukleniyor = ref(false)

const analitikUrunBilgi = computed(
  () => stoklar.value.find((s) => s.id === analitikStokId.value) || null
)
const analitikYasSatiri = computed(
  () => (yas.value.satirlar || []).find((s) => s.stokId === analitikStokId.value) || null
)

const hareketGecmisiYukle = async () => {
  if (!analitikStokId.value) {
    hareketler.value = []
    return
  }
  hareketYukleniyor.value = true
  hareketHata.value = ''
  try {
    const params = {}
    const bas = getLocalDateString(analitikBaslangic.value)
    const bit = getLocalDateString(analitikBitis.value)
    if (bas) params.baslangic = bas
    if (bit) params.bitis = bit
    const r = await stokZekasiAPI.hareketGecmisi(analitikStokId.value, params)
    hareketler.value = Array.isArray(r?.data) ? r.data : []
  } catch (err) {
    hareketler.value = []
    hareketHata.value = hataMesaji(err, 'stokZekasi.hataYukleme')
  } finally {
    hareketYukleniyor.value = false
  }
}
const disOzetleriYukle = async () => {
  disOzetYukleniyor.value = true
  const [devirR, tedarikR] = await Promise.allSettled([
    perakendeRaporAPI.stokDevir({ gun: 30 }),
    tedarikSiparisOneriAPI.oneriler({})
  ])
  if (devirR.status === 'fulfilled') {
    const liste = Array.isArray(devirR.value?.data) ? devirR.value.data : []
    devirOzet.value = {
      urunSayisi: liste.length,
      yavas: liste.filter((x) => x.devirGun != null && Number(x.devirGun) > 90).length,
      hareketsiz: liste.filter((x) => x.devirGun == null).length
    }
  } else {
    devirOzet.value = null
  }
  if (tedarikR.status === 'fulfilled') {
    const d = tedarikR.value?.data || {}
    const gruplar = Array.isArray(d.gruplar) ? d.gruplar : []
    tedarikOzet.value = {
      tutar: Number(d.toplamTahminiTutar ?? 0),
      urunSayisi: gruplar.reduce(
        (toplam, g) => toplam + (Number(g.urunSayisi ?? (Array.isArray(g.kalemler) ? g.kalemler.length : 0)) || 0),
        0
      ),
      grupSayisi: gruplar.length
    }
  } else {
    tedarikOzet.value = null
  }
  disOzetYukleniyor.value = false
}
const analitikUrunDegisti = () => {
  hareketler.value = []
  if (analitikStokId.value) hareketGecmisiYukle()
}
const hareketAc = async (stokId) => {
  analitikStokId.value = stokId
  aktifSekme.value = 'analitik'
  hareketler.value = []
  await Promise.allSettled([hareketGecmisiYukle(), disOzetleriYukle()])
}

const stokIdAc = async (ham) => {
  const sayi = Number(ham)
  if (!Number.isFinite(sayi) || sayi <= 0) return
  if (!stoklar.value.some((s) => s.id === sayi)) {
    try {
      const r = await stokAPI.getById(sayi)
      if (r?.data?.id) stoklar.value = [r.data, ...stoklar.value]
    } catch {
      /* urun bilgisi alinamazsa yine de hareket gecmisi denenir */
    }
  }
  analitikStokId.value = sayi
  aktifSekme.value = 'analitik'
  hareketler.value = []
  await Promise.allSettled([hareketGecmisiYukle(), disOzetleriYukle()])
  if (!yas.value.satirlar.length) await genelYukle()
}

watch(
  () => route?.query?.stokId,
  (yeni, eski) => {
    if (yeni != null && yeni !== '' && yeni !== eski) stokIdAc(yeni)
  }
)

onMounted(async () => {
  await Promise.allSettled([genelYukle(), stoklariYukle(), depolarYukle()])
  const q = route?.query?.stokId
  if (q != null && q !== '') await stokIdAc(q)
})
</script>

<style scoped>
.sz-sayfa {
  display: flex;
  flex-direction: column;
  gap: var(--space-5);
  min-width: 0;
}
.sz-kpi-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(160px, 1fr));
  gap: var(--space-4);
  min-width: 0;
}
.sz-iskelet,
.sz-bolum-iskelet {
  display: grid;
  grid-template-columns: 1fr;
  gap: var(--space-3);
}
.sz-hata-serit {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-wrap: wrap;
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--danger-border);
  border-radius: var(--radius-md);
  background: var(--danger-soft);
  color: var(--danger-text);
  font-size: var(--font-sm);
}
.sz-sekmeler {
  display: flex;
  align-items: stretch;
  gap: var(--space-1);
  border-bottom: 1px solid var(--border);
  overflow-x: auto;
  scrollbar-width: thin;
  -webkit-overflow-scrolling: touch;
}
.sz-sekme {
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
.sz-sekme:hover {
  color: var(--text-primary);
  background: var(--bg-muted);
}
.sz-sekme--aktif {
  color: var(--accent-text);
  border-bottom-color: var(--accent);
}
.sz-sekme:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: -2px;
}
.sz-panel {
  min-width: 0;
}
.sz-icerik {
  display: flex;
  flex-direction: column;
  gap: var(--space-5);
  min-width: 0;
}
.sz-bolum {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
  min-width: 0;
  padding: var(--space-6);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-card);
}
.sz-bolum-ust {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-4);
  flex-wrap: wrap;
}
.sz-bolum-baslik {
  margin: 0;
  font-size: var(--font-lg);
  font-weight: 700;
  color: var(--text-primary);
  letter-spacing: -0.01em;
}
.sz-bolum-aciklama {
  margin: var(--space-1) 0 0;
  font-size: var(--font-sm);
  color: var(--text-muted);
  max-width: 70ch;
  line-height: 1.5;
}
.sz-alt-baslik {
  margin: 0 0 var(--space-2);
  font-size: var(--font-md);
  font-weight: 700;
  color: var(--text-primary);
}
.sz-alt-metin {
  color: var(--text-muted);
  font-size: var(--font-xs);
  line-height: 1.4;
}
.sz-blok {
  display: block;
}
.sz-arac {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  gap: var(--space-4);
}
.sz-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  min-width: 0;
}
.sz-alan label {
  font-size: var(--font-xs);
  font-weight: 600;
  color: var(--text-secondary);
}
.sz-alan--genis {
  flex: 1 1 240px;
}
.sz-alan--dugme {
  justify-content: flex-end;
}
.sz-alan--yatay {
  flex-direction: row;
  align-items: center;
  gap: var(--space-3);
}
.sz-secim {
  width: 100%;
  min-width: 180px;
}
.sz-tablo-kapsam {
  overflow-x: auto;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  -webkit-overflow-scrolling: touch;
}
.sz-tablo-kapsam--uzun {
  max-height: 440px;
  overflow-y: auto;
}
.sz-tablo {
  width: 100%;
  border-collapse: collapse;
  font-size: var(--font-sm);
}
.sz-tablo th {
  text-align: left;
  padding: var(--space-3) var(--space-4);
  background: var(--bg-muted);
  color: var(--text-secondary);
  font-weight: 600;
  white-space: nowrap;
  border-bottom: 1px solid var(--border);
}
.sz-tablo td {
  padding: var(--space-3) var(--space-4);
  border-bottom: 1px solid var(--border);
  color: var(--text-primary);
  vertical-align: middle;
}
.sz-tablo tbody tr:hover {
  background: var(--surface-row-hover);
}
.sz-tablo tbody tr:last-child td {
  border-bottom: 0;
}
.sz-sayi {
  text-align: right;
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}
.sz-aralik-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(150px, 1fr));
  gap: var(--space-4);
}
.sz-aralik-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  padding: var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-muted);
}
.sz-aralik-kart--toplam {
  border-color: var(--accent-border);
  background: var(--accent-soft);
}
.sz-aralik-etiket {
  font-size: var(--font-xs);
  color: var(--text-secondary);
}
.sz-aralik-deger {
  font-size: var(--font-xl);
  font-weight: 700;
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
}
.sz-aralik-alt {
  color: var(--text-secondary);
  font-size: var(--font-xs);
}
.sz-rulo-kalan-hucre {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 120px;
}
.sz-rulo-kalan-metin {
  color: var(--accent-text);
  font-variant-numeric: tabular-nums;
}
.sz-rulo-bar {
  height: 6px;
  border-radius: var(--radius-pill);
  background: var(--bg-muted);
  overflow: hidden;
}
.sz-rulo-bar-dolgu {
  display: block;
  height: 100%;
  background: var(--accent);
  border-radius: var(--radius-pill);
  transition: width var(--dur-base) ease-out;
}
.sz-lokasyon-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: var(--space-4);
}
.sz-lokasyon-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  padding: var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-muted);
  min-width: 0;
}
.sz-lokasyon-ust {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-3);
}
.sz-lokasyon-kod {
  display: block;
  font-size: var(--font-lg);
  font-weight: 700;
  color: var(--text-primary);
}
.sz-lokasyon-ad {
  display: block;
  font-size: var(--font-sm);
  color: var(--text-secondary);
}
.sz-lokasyon-meta {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2) var(--space-4);
  font-size: var(--font-xs);
  color: var(--text-secondary);
}
.sz-lokasyon-stok {
  padding: var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: var(--bg-card);
}
.sz-lokasyon-stok-ust {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  font-size: var(--font-sm);
  color: var(--text-secondary);
}
.sz-lokasyon-stok-liste {
  list-style: none;
  margin: var(--space-2) 0 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  font-size: var(--font-xs);
  color: var(--text-secondary);
}
.sz-lokasyon-stok-liste li {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
}
.sz-lokasyon-islem {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
}
.sz-fark--poz {
  color: var(--success-text);
}
.sz-fark--neg {
  color: var(--danger-text);
}
.sz-fark--sifir {
  color: var(--text-muted);
}
.sz-form {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}
.sz-form-satir {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-4);
}
.sz-form-aciklama {
  margin: 0;
  font-size: var(--font-sm);
  color: var(--text-muted);
  line-height: 1.5;
}
.sz-urun-ozet {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-muted);
  font-size: var(--font-sm);
  color: var(--text-primary);
}
.sz-urun-ozet-miktar {
  color: var(--text-secondary);
}
.sz-detay {
  gap: var(--space-5);
}
.sz-detay-ozet {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-3) var(--space-5);
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-muted);
  font-size: var(--font-sm);
  color: var(--text-secondary);
}
.sz-detay-ozet strong {
  color: var(--text-primary);
}
.sz-tarama {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  padding: var(--space-4);
  border: 1px solid var(--accent-border);
  border-radius: var(--radius-md);
  background: var(--accent-soft);
}
.sz-tarama-satir {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-3);
}
.sz-tarama-girdi {
  flex: 1 1 220px;
  min-width: 0;
}
.sz-sayim-adet {
  width: 100px;
}
.sz-mini-islem {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
}
.sz-mini-girdi {
  width: 100px;
  min-width: 0;
}
.sz-kalan-var {
  color: var(--warning-text);
}
.sz-sayim-arac {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-4);
  flex-wrap: wrap;
}
.sz-mini-kpi-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(150px, 1fr));
  gap: var(--space-4);
}
.sz-mini-kpi {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  padding: var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-muted);
}
.sz-mini-kpi span {
  font-size: var(--font-xs);
  color: var(--text-secondary);
}
.sz-mini-kpi strong {
  font-size: var(--font-xl);
  font-weight: 700;
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
}
.sz-baglanti {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  min-height: var(--dokunma-hedef);
  color: var(--accent-text);
  font-size: var(--font-sm);
  font-weight: 600;
  text-decoration: none;
}
.sz-baglanti:hover {
  text-decoration: underline;
}
.sz-baglanti:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
  border-radius: var(--radius-xs);
}
.sz-onay-metin {
  margin: 0;
  font-size: var(--font-sm);
  color: var(--text-secondary);
  line-height: 1.6;
}
.sz-bos-kutu {
  padding: var(--space-4);
  border: 1px dashed var(--border-strong);
  border-radius: var(--radius-md);
}
.sz-sayfa :deep(.p-button) {
  min-height: var(--dokunma-hedef);
}
@media (max-width: 768px) {
  .sz-bolum {
    padding: var(--space-4);
  }
  .sz-form-satir {
    grid-template-columns: 1fr;
  }
  .sz-kpi-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .sz-sayfa :deep(.p-inputtext),
  .sz-sayfa :deep(.p-inputnumber-input),
  .sz-sayfa :deep(.p-select-label) {
    font-size: var(--font-16);
  }
  .sz-sayim-adet {
    width: 100%;
  }
}
@media (prefers-reduced-motion: reduce) {
  .sz-sekme,
  .sz-rulo-bar-dolgu {
    transition: none;
  }
}
</style>
