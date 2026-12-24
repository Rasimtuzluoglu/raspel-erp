<template>
  <div class="fz-sayfa">
    <PageHeader
      :title="t('finansZekasi.title')"
      :subtitle="t('finansZekasi.subtitle')"
      icon="pi pi-sparkles"
    >
      <template #actions>
        <Button
          :label="t('finansZekasi.yenile')"
          icon="pi pi-refresh"
          outlined
          :loading="genelYukleniyor"
          data-test="fz-yenile"
          @click="tumunuYenile"
        />
      </template>
    </PageHeader>

    <div
      class="fz-kpi-grid"
      data-test="fz-kpi-grid"
    >
      <KpiKart
        :baslik="t('finansZekasi.kpiToplamNakit')"
        :deger="pozisyon?.toplamBakiye ?? 0"
        icon="pi pi-wallet"
        ton="vurgu"
      />
      <KpiKart
        :baslik="t('finansZekasi.kpiKasa')"
        :deger="pozisyon?.kasaToplam ?? 0"
        icon="pi pi-money-bill"
        ton="bilgi"
      />
      <KpiKart
        :baslik="t('finansZekasi.kpiBanka')"
        :deger="pozisyon?.bankaToplam ?? 0"
        icon="pi pi-building-columns"
        ton="bilgi"
      />
      <KpiKart
        :baslik="t('finansZekasi.kpiTahminiBakiye')"
        :deger="ozetProjeksiyon?.tahminiBitisBakiyesi ?? 0"
        icon="pi pi-chart-line"
        ton="basari"
      />
      <KpiKart
        :baslik="t('finansZekasi.kpiEnDusukBakiye')"
        :deger="ozetProjeksiyon?.enDusukBakiye ?? 0"
        icon="pi pi-arrow-down-right"
        ton="uyari"
      />
      <KpiKart
        :baslik="t('finansZekasi.kpiRiskliAlacak')"
        :deger="riskOzeti?.toplamVadesiGecmis ?? 0"
        icon="pi pi-exclamation-triangle"
        ton="tehlike"
      />
    </div>
    <p
      v-if="ozetProjeksiyon?.enDusukTarih"
      class="fz-alt-not"
    >
      {{ t('finansZekasi.kpiEnDusukTarih', { tarih: tarih(ozetProjeksiyon.enDusukTarih) }) }}
    </p>

    <div
      class="fz-sekmeler"
      role="tablist"
      :aria-label="t('finansZekasi.sekmelerAria')"
    >
      <button
        v-for="s in sekmeler"
        :id="`fz-tab-${s.id}`"
        :key="s.id"
        type="button"
        role="tab"
        class="fz-sekme"
        :class="{ 'fz-sekme--aktif': aktifSekme === s.id }"
        :aria-selected="aktifSekme === s.id ? 'true' : 'false'"
        :aria-controls="`fz-panel-${s.id}`"
        :tabindex="aktifSekme === s.id ? 0 : -1"
        :data-test="`fz-tab-${s.id}`"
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
      :id="`fz-panel-${aktifSekme}`"
      class="fz-panel"
      role="tabpanel"
      :aria-labelledby="`fz-tab-${aktifSekme}`"
    >
      <!-- NAKIT POZISYONU -->
      <div
        v-if="aktifSekme === 'ozet'"
        class="fz-icerik"
        data-test="fz-panel-ozet"
      >
        <div class="fz-bolum-ust">
          <div>
            <h2 class="fz-bolum-baslik">
              {{ t('finansZekasi.pozisyonBaslik') }}
            </h2>
            <p class="fz-bolum-aciklama">
              {{ t('finansZekasi.pozisyonAciklama') }}
            </p>
          </div>
          <div
            class="fz-btn-grup"
            role="group"
            :aria-label="t('finansZekasi.pozisyonGun')"
          >
            <Button
              v-for="g in gunSecenekleri"
              :key="`poz-${g}`"
              :label="t('finansZekasi.gunEtiket', { gun: g })"
              size="small"
              :outlined="pozisyonGun !== g"
              :data-test="`fz-poz-gun-${g}`"
              @click="pozisyonGunDegistir(g)"
            />
          </div>
        </div>

        <div
          v-if="pozisyonHata"
          class="fz-hata-serit"
          role="alert"
        >
          <i
            class="pi pi-exclamation-triangle"
            aria-hidden="true"
          />
          <span>{{ pozisyonHata }}</span>
          <Button
            :label="t('finansZekasi.tekrarDene')"
            icon="pi pi-refresh"
            size="small"
            outlined
            @click="pozisyonYukle"
          />
        </div>
        <div
          v-if="pozisyonYukleniyor && !pozisyon"
          class="fz-iskelet"
          aria-hidden="true"
        >
          <SkeletonLoader
            :count="4"
            height="42px"
          />
        </div>
        <template v-else-if="pozisyon">
          <h3 class="fz-alt-baslik">
            {{ t('finansZekasi.hesaplarBaslik') }}
          </h3>
          <EmptyState
            v-if="!pozisyon.hesaplar?.length"
            icon="pi pi-wallet"
            :message="t('finansZekasi.pozisyonHesapBos')"
          />
          <div
            v-else
            class="fz-tablo-kapsam"
          >
            <table
              class="fz-tablo"
              data-test="fz-hesap-tablo"
            >
              <caption class="sr-only">
                {{ t('finansZekasi.hesaplarBaslik') }}
              </caption>
              <thead>
                <tr>
                  <th scope="col">
                    {{ t('finansZekasi.hesapTuru') }}
                  </th>
                  <th scope="col">
                    {{ t('finansZekasi.hesapAdi') }}
                  </th>
                  <th
                    scope="col"
                    class="fz-sayi"
                  >
                    {{ t('finansZekasi.hesapBakiye') }}
                  </th>
                </tr>
              </thead>
              <tbody>
                <tr
                  v-for="h in pozisyon.hesaplar"
                  :key="`${h.tur}-${h.id}`"
                >
                  <td>
                    <Tag
                      :value="hesapTurEtiketi(h.tur)"
                      :severity="h.tur === 'KASA' ? 'info' : 'secondary'"
                    />
                  </td>
                  <td>{{ h.ad || '-' }}</td>
                  <td class="fz-sayi">
                    {{ para(h.bakiye) }}
                  </td>
                </tr>
              </tbody>
            </table>
          </div>

          <h3 class="fz-alt-baslik">
            {{ t('finansZekasi.gunlukBaslik') }}
          </h3>
          <EmptyState
            v-if="!pozisyon.gunluk?.length"
            icon="pi pi-chart-bar"
            :message="t('finansZekasi.pozisyonBos')"
          />
          <template v-else>
            <div
              class="fz-grafik"
              role="img"
              :aria-label="t('finansZekasi.gunlukGrafikAria', { gun: pozisyon.gunluk.length })"
            >
              <div
                v-for="g in gunlukGrafik"
                :key="g.tarih"
                class="fz-grafik-satir"
              >
                <span class="fz-grafik-tarih">{{ gunAy(g.tarih) }}</span>
                <span class="fz-grafik-ray">
                  <span
                    class="fz-grafik-cubuk"
                    :class="g.net >= 0 ? 'fz-grafik-cubuk--poz' : 'fz-grafik-cubuk--neg'"
                    :style="{ width: `${g.oran}%` }"
                  />
                </span>
                <span
                  class="fz-grafik-deger fz-sayi"
                  :class="g.net >= 0 ? 'fz-pos' : 'fz-neg'"
                >{{ para(g.net) }}</span>
              </div>
            </div>
            <div class="fz-tablo-kapsam">
              <table
                class="fz-tablo"
                data-test="fz-gunluk-tablo"
              >
                <caption class="sr-only">
                  {{ t('finansZekasi.gunlukBaslik') }}
                </caption>
                <thead>
                  <tr>
                    <th scope="col">
                      {{ t('finansZekasi.gunlukTarih') }}
                    </th>
                    <th
                      scope="col"
                      class="fz-sayi"
                    >
                      {{ t('finansZekasi.gunlukGiris') }}
                    </th>
                    <th
                      scope="col"
                      class="fz-sayi"
                    >
                      {{ t('finansZekasi.gunlukCikis') }}
                    </th>
                    <th
                      scope="col"
                      class="fz-sayi"
                    >
                      {{ t('finansZekasi.gunlukNet') }}
                    </th>
                    <th
                      scope="col"
                      class="fz-sayi"
                    >
                      {{ t('finansZekasi.gunlukKapanis') }}
                    </th>
                  </tr>
                </thead>
                <tbody>
                  <tr
                    v-for="g in pozisyon.gunluk"
                    :key="g.tarih"
                  >
                    <td>{{ tarih(g.tarih) }}</td>
                    <td class="fz-sayi">
                      {{ para(g.giris) }}
                    </td>
                    <td class="fz-sayi">
                      {{ para(g.cikis) }}
                    </td>
                    <td
                      class="fz-sayi"
                      :class="Number(g.net) >= 0 ? 'fz-pos' : 'fz-neg'"
                    >
                      {{ para(g.net) }}
                    </td>
                    <td class="fz-sayi">
                      {{ para(g.kapanis) }}
                    </td>
                  </tr>
                </tbody>
              </table>
            </div>
          </template>
        </template>
        <EmptyState
          v-else
          icon="pi pi-chart-bar"
          :message="t('finansZekasi.pozisyonBos')"
        />
      </div>

      <!-- PROJEKSIYON -->
      <div
        v-else-if="aktifSekme === 'projeksiyon'"
        class="fz-icerik"
        data-test="fz-panel-projeksiyon"
      >
        <div class="fz-bolum-ust">
          <div>
            <h2 class="fz-bolum-baslik">
              {{ t('finansZekasi.projeksiyonBaslik') }}
            </h2>
            <p class="fz-bolum-aciklama">
              {{ t('finansZekasi.projeksiyonAciklama') }}
            </p>
          </div>
          <div class="fz-arac-satir">
            <div
              class="fz-btn-grup"
              role="group"
              :aria-label="t('finansZekasi.projeksiyonGun')"
            >
              <Button
                v-for="g in gunSecenekleri"
                :key="`proj-${g}`"
                :label="t('finansZekasi.gunEtiket', { gun: g })"
                size="small"
                :outlined="projeksiyonGun !== g"
                :data-test="`fz-proj-gun-${g}`"
                @click="projeksiyonGunDegistir(g)"
              />
            </div>
            <div class="fz-alan fz-alan--dar">
              <label for="fz-proj-senaryo">{{ t('finansZekasi.projeksiyonSenaryo') }}</label>
              <Select
                id="fz-proj-senaryo"
                v-model="projeksiyonSenaryo"
                :options="senaryoSecenekleri"
                option-label="label"
                option-value="value"
                data-test="fz-proj-senaryo"
                @change="projeksiyonYukle"
              />
            </div>
          </div>
        </div>

        <div
          v-if="projeksiyonHata"
          class="fz-hata-serit"
          role="alert"
        >
          <i
            class="pi pi-exclamation-triangle"
            aria-hidden="true"
          />
          <span>{{ projeksiyonHata }}</span>
          <Button
            :label="t('finansZekasi.tekrarDene')"
            icon="pi pi-refresh"
            size="small"
            outlined
            @click="projeksiyonYukle"
          />
        </div>
        <div
          v-if="projeksiyonYukleniyor && !projeksiyon"
          class="fz-iskelet"
          aria-hidden="true"
        >
          <SkeletonLoader
            :count="4"
            height="42px"
          />
        </div>
        <template v-else-if="projeksiyon">
          <p
            v-if="projeksiyon.baslangicTarihi && projeksiyon.bitisTarihi"
            class="fz-alt-not"
          >
            {{ t('finansZekasi.projTarihAraligi', { baslangic: tarih(projeksiyon.baslangicTarihi), bitis: tarih(projeksiyon.bitisTarihi) }) }}
          </p>
          <div class="fz-kpi-grid fz-kpi-grid--alt">
            <KpiKart
              :baslik="t('finansZekasi.projBaslangicBakiye')"
              :deger="projeksiyon.baslangicBakiyesi ?? 0"
              icon="pi pi-wallet"
              ton="notr"
            />
            <KpiKart
              :baslik="t('finansZekasi.projBeklenenGiris')"
              :deger="projeksiyon.toplamBeklenenGiris ?? 0"
              icon="pi pi-arrow-up-right"
              ton="basari"
            />
            <KpiKart
              :baslik="t('finansZekasi.projBeklenenCikis')"
              :deger="projeksiyon.toplamBeklenenCikis ?? 0"
              icon="pi pi-arrow-down-right"
              ton="tehlike"
            />
            <KpiKart
              :baslik="t('finansZekasi.projTahminiBitis')"
              :deger="projeksiyon.tahminiBitisBakiyesi ?? 0"
              icon="pi pi-chart-line"
              ton="vurgu"
            />
            <KpiKart
              :baslik="t('finansZekasi.projEnDusuk')"
              :deger="projeksiyon.enDusukBakiye ?? 0"
              icon="pi pi-arrow-down"
              ton="uyari"
            />
            <KpiKart
              :baslik="t('finansZekasi.projAcikGun')"
              :deger="projeksiyon.acikGunSayisi ?? 0"
              icon="pi pi-calendar-times"
              :para-birimi="false"
              ton="notr"
            />
          </div>

          <h3 class="fz-alt-baslik">
            {{ t('finansZekasi.projGunlukBaslik') }}
          </h3>
          <EmptyState
            v-if="!projeksiyon.gunluk?.length"
            icon="pi pi-chart-bar"
            :message="t('finansZekasi.projBos')"
          />
          <div
            v-else
            class="fz-tablo-kapsam fz-tablo-kaydir"
          >
            <table
              class="fz-tablo"
              data-test="fz-proj-gunluk"
            >
              <caption class="sr-only">
                {{ t('finansZekasi.projGunlukBaslik') }}
              </caption>
              <thead>
                <tr>
                  <th scope="col">
                    {{ t('finansZekasi.projGunlukTarih') }}
                  </th>
                  <th
                    scope="col"
                    class="fz-sayi"
                  >
                    {{ t('finansZekasi.projGunlukGiris') }}
                  </th>
                  <th
                    scope="col"
                    class="fz-sayi"
                  >
                    {{ t('finansZekasi.projGunlukCikis') }}
                  </th>
                  <th
                    scope="col"
                    class="fz-sayi"
                  >
                    {{ t('finansZekasi.projGunlukNet') }}
                  </th>
                  <th
                    scope="col"
                    class="fz-sayi"
                  >
                    {{ t('finansZekasi.projGunlukKumulatif') }}
                  </th>
                  <th
                    scope="col"
                    class="fz-sayi"
                  >
                    {{ t('finansZekasi.projGunlukOlay') }}
                  </th>
                </tr>
              </thead>
              <tbody>
                <tr
                  v-for="g in projeksiyon.gunluk"
                  :key="g.tarih"
                >
                  <td>{{ tarih(g.tarih) }}</td>
                  <td class="fz-sayi">
                    {{ para(g.giris) }}
                  </td>
                  <td class="fz-sayi">
                    {{ para(g.cikis) }}
                  </td>
                  <td
                    class="fz-sayi"
                    :class="Number(g.net) >= 0 ? 'fz-pos' : 'fz-neg'"
                  >
                    {{ para(g.net) }}
                  </td>
                  <td
                    class="fz-sayi"
                    :class="Number(g.kumulatif) >= 0 ? 'fz-pos' : 'fz-neg'"
                  >
                    {{ para(g.kumulatif) }}
                  </td>
                  <td class="fz-sayi">
                    {{ g.olaySayisi ?? 0 }}
                  </td>
                </tr>
              </tbody>
            </table>
          </div>

          <h3 class="fz-alt-baslik">
            {{ t('finansZekasi.projKaynakBaslik') }}
          </h3>
          <EmptyState
            v-if="!projeksiyon.kaynaklar?.length"
            icon="pi pi-list"
            :message="t('finansZekasi.projKaynakBos')"
          />
          <div
            v-else
            class="fz-tablo-kapsam fz-tablo-kaydir"
          >
            <table
              class="fz-tablo"
              data-test="fz-proj-kaynak"
            >
              <caption class="sr-only">
                {{ t('finansZekasi.projKaynakBaslik') }}
              </caption>
              <thead>
                <tr>
                  <th scope="col">
                    {{ t('finansZekasi.projKaynakTarih') }}
                  </th>
                  <th scope="col">
                    {{ t('finansZekasi.projKaynakYon') }}
                  </th>
                  <th scope="col">
                    {{ t('finansZekasi.projKaynakTip') }}
                  </th>
                  <th scope="col">
                    {{ t('finansZekasi.projKaynakAciklamaMetin') }}
                  </th>
                  <th
                    scope="col"
                    class="fz-sayi"
                  >
                    {{ t('finansZekasi.projKaynakTutar') }}
                  </th>
                  <th
                    scope="col"
                    class="fz-sayi"
                  >
                    {{ t('finansZekasi.projKaynakOlasilik') }}
                  </th>
                  <th
                    scope="col"
                    class="fz-sayi"
                  >
                    {{ t('finansZekasi.projKaynakBeklenen') }}
                  </th>
                  <th scope="col">
                    {{ t('finansZekasi.projKaynakKesinlik') }}
                  </th>
                </tr>
              </thead>
              <tbody>
                <tr
                  v-for="(k, idx) in projeksiyon.kaynaklar"
                  :key="`${k.kaynakTip}-${k.kaynakId}-${idx}`"
                >
                  <td>{{ tarih(k.tarih) }}</td>
                  <td>
                    <Tag
                      :value="yonEtiketi(k.yon)"
                      :severity="k.yon === 'GIRIS' ? 'success' : 'danger'"
                    />
                  </td>
                  <td>{{ kaynakTipEtiketi(k.kaynakTip) }}</td>
                  <td>{{ k.aciklama || '-' }}</td>
                  <td class="fz-sayi">
                    {{ para(k.tutar) }}
                  </td>
                  <td class="fz-sayi">
                    {{ yuzdeOran(k.olasilik) }}
                  </td>
                  <td class="fz-sayi">
                    {{ para(k.beklenenTutar) }}
                  </td>
                  <td>
                    <Tag
                      :value="kesinlikEtiketi(k.kesinlik)"
                      :severity="k.kesinlik === 'KESIN' ? 'success' : k.kesinlik === 'PLAN' ? 'info' : 'warning'"
                    />
                  </td>
                </tr>
              </tbody>
            </table>
          </div>

          <template v-if="kategoriToplamListesi.length">
            <h3 class="fz-alt-baslik">
              {{ t('finansZekasi.projKategoriBaslik') }}
            </h3>
            <div class="fz-metrik-grid">
              <div
                v-for="k in kategoriToplamListesi"
                :key="k.ad"
                class="fz-metrik-kart"
              >
                <span class="fz-metrik-etiket">{{ kaynakTipEtiketi(k.ad) }}</span>
                <strong class="fz-metrik-deger fz-sayi">{{ para(k.tutar) }}</strong>
              </div>
            </div>
          </template>
        </template>
        <EmptyState
          v-else
          icon="pi pi-chart-line"
          :message="t('finansZekasi.projBos')"
        />
      </div>

      <!-- TAHSILAT & RISK -->
      <div
        v-else-if="aktifSekme === 'tahsilat'"
        class="fz-icerik"
        data-test="fz-panel-tahsilat"
      >
        <div class="fz-bolum-ust">
          <div>
            <h2 class="fz-bolum-baslik">
              {{ t('finansZekasi.tahsilatBaslik') }}
            </h2>
            <p class="fz-bolum-aciklama">
              {{ t('finansZekasi.tahsilatAciklama') }}
            </p>
          </div>
        </div>

        <div
          v-if="riskHata && !riskOzeti"
          class="fz-hata-serit"
          role="alert"
        >
          <i
            class="pi pi-exclamation-triangle"
            aria-hidden="true"
          />
          <span>{{ riskHata }}</span>
          <Button
            :label="t('finansZekasi.tekrarDene')"
            icon="pi pi-refresh"
            size="small"
            outlined
            @click="riskOzetiYukle"
          />
        </div>

        <div
          v-if="riskOzeti"
          class="fz-iki-kolon"
        >
          <section class="fz-kart">
            <h3 class="fz-kart-baslik">
              {{ t('finansZekasi.yaslandirmaBaslik') }}
            </h3>
            <ul class="fz-dagilim-liste">
              <li
                v-for="b in yaslandirmaSatirlari"
                :key="b.kod"
                class="fz-dagilim-satir"
              >
                <div class="fz-dagilim-ust">
                  <span>{{ b.etiket }}</span>
                  <span class="fz-sayi">{{ para(b.tutar) }}</span>
                </div>
                <div class="fz-dagilim-ray">
                  <span
                    class="fz-dagilim-cubuk"
                    :style="{ width: `${b.oran}%` }"
                  />
                </div>
                <span class="fz-hucre-alt">{{ t('finansZekasi.adetKayit', { adet: b.adet }) }}</span>
              </li>
            </ul>
          </section>
          <section class="fz-kart">
            <h3 class="fz-kart-baslik">
              {{ t('finansZekasi.riskDagilimiBaslik') }}
            </h3>
            <ul class="fz-dagilim-liste">
              <li
                v-for="r in riskDagilimiSatirlari"
                :key="r.kod"
                class="fz-dagilim-satir"
              >
                <div class="fz-dagilim-ust">
                  <Tag
                    :value="riskEtiketi(r.kod)"
                    :severity="riskSeverity(r.kod)"
                  />
                  <span class="fz-sayi">{{ r.adet }}</span>
                </div>
                <div class="fz-dagilim-ray">
                  <span
                    class="fz-dagilim-cubuk"
                    :style="{ width: `${r.oran}%` }"
                  />
                </div>
              </li>
            </ul>
          </section>
        </div>

        <div class="fz-bolum-ust fz-bolum-ust--alt">
          <div>
            <h3 class="fz-kart-baslik">
              {{ t('finansZekasi.skorlarBaslik') }}
            </h3>
            <p class="fz-bolum-aciklama">
              {{ t('finansZekasi.skorlarAciklama') }}
            </p>
          </div>
        </div>

        <div
          v-if="skorlarHata"
          class="fz-hata-serit"
          role="alert"
        >
          <i
            class="pi pi-exclamation-triangle"
            aria-hidden="true"
          />
          <span>{{ skorlarHata }}</span>
          <Button
            :label="t('finansZekasi.tekrarDene')"
            icon="pi pi-refresh"
            size="small"
            outlined
            @click="tahsilatSkorlariYukle"
          />
        </div>
        <div
          v-if="skorlarYukleniyor && !tahsilatSkorlari.length"
          class="fz-iskelet"
          aria-hidden="true"
        >
          <SkeletonLoader
            :count="4"
            height="36px"
          />
        </div>
        <EmptyState
          v-else-if="!tahsilatSkorlari.length"
          icon="pi pi-users"
          :message="t('finansZekasi.skorBos')"
        />
        <div
          v-else
          class="fz-tablo-kapsam"
        >
          <table
            class="fz-tablo"
            data-test="fz-skor-tablo"
          >
            <caption class="sr-only">
              {{ t('finansZekasi.skorlarBaslik') }}
            </caption>
            <thead>
              <tr>
                <th scope="col">
                  {{ t('finansZekasi.skorCari') }}
                </th>
                <th
                  scope="col"
                  class="fz-sayi"
                >
                  {{ t('finansZekasi.skorPuan') }}
                </th>
                <th scope="col">
                  {{ t('finansZekasi.skorRiskSinifi') }}
                </th>
                <th
                  scope="col"
                  class="fz-sayi"
                >
                  {{ t('finansZekasi.skorTahsilatOlasiligi') }}
                </th>
                <th
                  scope="col"
                  class="fz-sayi"
                >
                  {{ t('finansZekasi.skorAcikAlacak') }}
                </th>
                <th
                  scope="col"
                  class="fz-sayi"
                >
                  {{ t('finansZekasi.skorVadesiGecmis') }}
                </th>
                <th
                  scope="col"
                  class="fz-sayi"
                >
                  {{ t('finansZekasi.skorOrtalamaGecikme') }}
                </th>
                <th
                  scope="col"
                  class="fz-sayi"
                >
                  {{ t('finansZekasi.skorFaturaSayisi') }}
                </th>
                <th
                  scope="col"
                  class="fz-sayi"
                >
                  {{ t('finansZekasi.skorOdemeliFatura') }}
                </th>
                <th
                  scope="col"
                  class="fz-sayi"
                >
                  {{ t('finansZekasi.skorKrediLimiti') }}
                </th>
                <th
                  scope="col"
                  class="fz-sayi"
                >
                  {{ t('finansZekasi.skorBakiye') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="s in tahsilatSkorlari"
                :key="s.id ?? s.cariId"
                data-test="fz-skor-satiri"
              >
                <td>
                  <button
                    type="button"
                    class="fz-link"
                    :aria-label="t('finansZekasi.performansAc', { ad: s.cariAd || `#${s.cariId}` })"
                    data-test="fz-performans-ac"
                    @click="performansYukle(s.cariId)"
                  >
                    {{ s.cariAd || `#${s.cariId}` }}
                  </button>
                </td>
                <td class="fz-sayi">
                  <strong>{{ s.skor }}</strong>
                </td>
                <td>
                  <Tag
                    :value="riskEtiketi(s.riskSinifi)"
                    :severity="riskSeverity(s.riskSinifi)"
                  />
                </td>
                <td class="fz-sayi">
                  {{ yuzdeOran(s.tahsilatOlasiligi) }}
                </td>
                <td class="fz-sayi">
                  {{ para(s.acikAlacak) }}
                </td>
                <td class="fz-sayi fz-neg">
                  {{ para(s.vadesiGecmisAlacak) }}
                </td>
                <td class="fz-sayi">
                  {{ s.ortalamaGecikmeGun != null ? sayiBicim(s.ortalamaGecikmeGun, 1) : '-' }}
                </td>
                <td class="fz-sayi">
                  {{ s.faturaSayisi ?? 0 }}
                </td>
                <td class="fz-sayi">
                  {{ s.odemeliFaturaSayisi ?? 0 }}
                </td>
                <td class="fz-sayi">
                  {{ s.krediLimiti != null ? para(s.krediLimiti) : '-' }}
                </td>
                <td class="fz-sayi">
                  {{ s.bakiye != null ? para(s.bakiye) : '-' }}
                </td>
              </tr>
            </tbody>
          </table>
        </div>

        <section
          v-if="performansYukleniyor || seciliPerformans || performansHata"
          class="fz-kart fz-performans"
          data-test="fz-performans"
        >
          <div class="fz-bolum-ust">
            <div>
              <h3 class="fz-kart-baslik">
                {{ seciliPerformans ? t('finansZekasi.performansBaslik', { ad: seciliPerformans.cariAd || `#${seciliPerformans.cariId}` }) : t('finansZekasi.performansYukleniyor') }}
              </h3>
              <p
                v-if="seciliPerformans?.hesaplamaTarihi"
                class="fz-alt-not"
              >
                {{ t('finansZekasi.skorTarih', { tarih: tarihSaat(seciliPerformans.hesaplamaTarihi) }) }}
              </p>
            </div>
            <Button
              :label="t('finansZekasi.kapat')"
              icon="pi pi-times"
              size="small"
              text
              data-test="fz-performans-kapat"
              @click="performansKapat"
            />
          </div>
          <p
            v-if="performansHata"
            class="fz-form-hata"
            role="alert"
          >
            {{ performansHata }}
          </p>
          <div
            v-if="performansYukleniyor && !seciliPerformans"
            class="fz-iskelet"
            aria-hidden="true"
          >
            <SkeletonLoader
              :count="2"
              height="32px"
            />
          </div>
          <div
            v-else-if="seciliPerformans"
            class="fz-metrik-grid"
          >
            <div class="fz-metrik-kart">
              <span class="fz-metrik-etiket">{{ t('finansZekasi.dsoGun') }}</span>
              <strong class="fz-metrik-deger fz-sayi">{{ seciliPerformans.dsoGun != null ? sayiBicim(seciliPerformans.dsoGun, 1) : '-' }}</strong>
            </div>
            <div class="fz-metrik-kart">
              <span class="fz-metrik-etiket">{{ t('finansZekasi.son90Satis') }}</span>
              <strong class="fz-metrik-deger fz-sayi">{{ para(seciliPerformans.son90Satis) }}</strong>
            </div>
            <div class="fz-metrik-kart">
              <span class="fz-metrik-etiket">{{ t('finansZekasi.skorPuan') }}</span>
              <strong class="fz-metrik-deger fz-sayi">{{ seciliPerformans.skor }}</strong>
            </div>
            <div class="fz-metrik-kart">
              <span class="fz-metrik-etiket">{{ t('finansZekasi.skorRiskSinifi') }}</span>
              <strong class="fz-metrik-deger">{{ riskEtiketi(seciliPerformans.riskSinifi) }}</strong>
            </div>
            <div class="fz-metrik-kart">
              <span class="fz-metrik-etiket">{{ t('finansZekasi.skorTahsilatOlasiligi') }}</span>
              <strong class="fz-metrik-deger fz-sayi">{{ yuzdeOran(seciliPerformans.tahsilatOlasiligi) }}</strong>
            </div>
            <div class="fz-metrik-kart">
              <span class="fz-metrik-etiket">{{ t('finansZekasi.skorAcikAlacak') }}</span>
              <strong class="fz-metrik-deger fz-sayi">{{ para(seciliPerformans.acikAlacak) }}</strong>
            </div>
            <div class="fz-metrik-kart">
              <span class="fz-metrik-etiket">{{ t('finansZekasi.skorVadesiGecmis') }}</span>
              <strong class="fz-metrik-deger fz-sayi">{{ para(seciliPerformans.vadesiGecmisAlacak) }}</strong>
            </div>
            <div class="fz-metrik-kart">
              <span class="fz-metrik-etiket">{{ t('finansZekasi.skorOrtalamaGecikme') }}</span>
              <strong class="fz-metrik-deger fz-sayi">{{ seciliPerformans.ortalamaGecikmeGun != null ? sayiBicim(seciliPerformans.ortalamaGecikmeGun, 1) : '-' }}</strong>
            </div>
          </div>
        </section>
      </div>

      <!-- BANKA TRANSFERLERI -->
      <div
        v-else-if="aktifSekme === 'transferler'"
        class="fz-icerik"
        data-test="fz-panel-transferler"
      >
        <div class="fz-bolum-ust">
          <div>
            <h2 class="fz-bolum-baslik">
              {{ t('finansZekasi.transferBaslik') }}
            </h2>
            <p class="fz-bolum-aciklama">
              {{ t('finansZekasi.transferAciklama') }}
            </p>
          </div>
          <Button
            :label="t('finansZekasi.transferYeni')"
            icon="pi pi-plus"
            data-test="fz-transfer-yeni"
            @click="transferDialogAc"
          />
        </div>

        <div class="fz-arac-satir">
          <div class="fz-alan fz-alan--dar">
            <label for="fz-transfer-filtre">{{ t('finansZekasi.transferDurumFiltre') }}</label>
            <Select
              id="fz-transfer-filtre"
              v-model="transferDurumFiltre"
              :options="transferDurumFiltreSecenekleri"
              option-label="label"
              option-value="value"
              data-test="fz-transfer-filtre"
              @change="transferleriYukle"
            />
          </div>
        </div>

        <div
          v-if="transferHata"
          class="fz-hata-serit"
          role="alert"
        >
          <i
            class="pi pi-exclamation-triangle"
            aria-hidden="true"
          />
          <span>{{ transferHata }}</span>
          <Button
            :label="t('finansZekasi.tekrarDene')"
            icon="pi pi-refresh"
            size="small"
            outlined
            @click="transferleriYukle"
          />
        </div>
        <div
          v-if="transferYukleniyor && !transferlerListe.length"
          class="fz-iskelet"
          aria-hidden="true"
        >
          <SkeletonLoader
            :count="4"
            height="36px"
          />
        </div>
        <EmptyState
          v-else-if="!transferlerListe.length"
          icon="pi pi-arrows-h"
          :message="t('finansZekasi.transferBos')"
        />
        <div
          v-else
          class="fz-tablo-kapsam"
        >
          <table
            class="fz-tablo"
            data-test="fz-transfer-tablo"
          >
            <caption class="sr-only">
              {{ t('finansZekasi.transferBaslik') }}
            </caption>
            <thead>
              <tr>
                <th scope="col">
                  {{ t('finansZekasi.transferKaynakBanka') }}
                </th>
                <th scope="col">
                  {{ t('finansZekasi.transferHedefBanka') }}
                </th>
                <th
                  scope="col"
                  class="fz-sayi"
                >
                  {{ t('finansZekasi.alanTutar') }}
                </th>
                <th scope="col">
                  {{ t('finansZekasi.transferTarihi') }}
                </th>
                <th scope="col">
                  {{ t('finansZekasi.transferValorTarihi') }}
                </th>
                <th scope="col">
                  {{ t('finansZekasi.aciklama') }}
                </th>
                <th scope="col">
                  {{ t('finansZekasi.durum') }}
                </th>
                <th scope="col">
                  {{ t('finansZekasi.islemler') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="tr in transferlerListe"
                :key="tr.id"
                data-test="fz-transfer-satiri"
              >
                <td>{{ tr.kaynakBankaAd || bankaAdi(tr.kaynakBankaId) }}</td>
                <td>{{ tr.hedefBankaAd || bankaAdi(tr.hedefBankaId) }}</td>
                <td class="fz-sayi">
                  {{ para(tr.tutar) }}
                </td>
                <td>{{ tarih(tr.transferTarihi) }}</td>
                <td>{{ tarih(tr.valorTarihi) }}</td>
                <td>{{ tr.aciklama || '-' }}</td>
                <td>
                  <Tag
                    :value="transferDurumEtiketi(tr.durum)"
                    :severity="transferDurumSeverity(tr.durum)"
                  />
                  <span
                    v-if="tr.redGerekcesi"
                    class="fz-hucre-alt"
                  >{{ tr.redGerekcesi }}</span>
                </td>
                <td class="fz-islem-hucre">
                  <Button
                    v-if="tr.durum === 'ONAY_BEKLIYOR'"
                    :label="t('finansZekasi.transferOnayla')"
                    icon="pi pi-check"
                    size="small"
                    :loading="transferIslemId === tr.id"
                    data-test="fz-transfer-onayla"
                    @click="transferOnayla(tr)"
                  />
                  <Button
                    v-if="tr.durum === 'ONAY_BEKLIYOR'"
                    :label="t('finansZekasi.transferReddet')"
                    icon="pi pi-times"
                    size="small"
                    severity="danger"
                    outlined
                    data-test="fz-transfer-reddet"
                    @click="redDialogAc('transfer', tr.id)"
                  />
                  <Button
                    v-if="tr.durum === 'ONAY_BEKLIYOR' || tr.durum === 'REDDEDILDI'"
                    :label="t('finansZekasi.transferIptal')"
                    icon="pi pi-ban"
                    size="small"
                    text
                    data-test="fz-transfer-iptal"
                    @click="transferIptalEt(tr)"
                  />
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <!-- POS KOMISYON -->
      <div
        v-else-if="aktifSekme === 'pos'"
        class="fz-icerik"
        data-test="fz-panel-pos"
      >
        <div class="fz-bolum-ust">
          <div>
            <h2 class="fz-bolum-baslik">
              {{ t('finansZekasi.posBaslik') }}
            </h2>
            <p class="fz-bolum-aciklama">
              {{ t('finansZekasi.posAciklama') }}
            </p>
          </div>
          <Button
            :label="t('finansZekasi.posKuralYeni')"
            icon="pi pi-plus"
            data-test="fz-pos-kural-yeni"
            @click="posKuralDialogAc"
          />
        </div>

        <section class="fz-kart">
          <h3 class="fz-kart-baslik">
            {{ t('finansZekasi.komisyonBaslik') }}
          </h3>
          <p class="fz-bolum-aciklama">
            {{ t('finansZekasi.komisyonAciklama') }}
          </p>
          <form
            class="fz-form-grid"
            data-test="fz-komisyon-form"
            @submit.prevent="komisyonHesapla"
          >
            <div class="fz-form-alan">
              <label for="fz-komisyon-tutar">{{ t('finansZekasi.alanTutar') }}</label>
              <InputNumber
                id="fz-komisyon-tutar"
                v-model="komisyonForm.tutar"
                mode="decimal"
                :min="0"
                :min-fraction-digits="2"
                :max-fraction-digits="2"
                :placeholder="t('finansZekasi.tutarGirin')"
                data-test="fz-komisyon-tutar"
              />
            </div>
            <div class="fz-form-alan">
              <label for="fz-komisyon-pos">{{ t('finansZekasi.alanPos') }}</label>
              <Select
                id="fz-komisyon-pos"
                v-model="komisyonForm.posId"
                :options="posSecenekleri"
                option-label="label"
                option-value="value"
                :placeholder="t('finansZekasi.seciniz')"
                show-clear
                data-test="fz-komisyon-pos"
              />
            </div>
            <div class="fz-form-alan">
              <label for="fz-komisyon-banka">{{ t('finansZekasi.alanBanka') }}</label>
              <Select
                id="fz-komisyon-banka"
                v-model="komisyonForm.bankaId"
                :options="bankaSecenekleri"
                option-label="label"
                option-value="value"
                :placeholder="t('finansZekasi.seciniz')"
                show-clear
                data-test="fz-komisyon-banka"
              />
            </div>
            <div class="fz-form-alan">
              <label for="fz-komisyon-marka">{{ t('finansZekasi.alanKartMarka') }}</label>
              <InputText
                id="fz-komisyon-marka"
                v-model="komisyonForm.kartMarka"
                :placeholder="t('finansZekasi.kartMarkaOrnek')"
                data-test="fz-komisyon-marka"
              />
            </div>
            <div class="fz-form-alan">
              <label for="fz-komisyon-taksit">{{ t('finansZekasi.alanTaksitSayisi') }}</label>
              <InputNumber
                id="fz-komisyon-taksit"
                v-model="komisyonForm.taksitSayisi"
                :min="1"
                :max="36"
                data-test="fz-komisyon-taksit"
              />
            </div>
            <div class="fz-form-alan fz-form-alan--aksiyon">
              <Button
                type="submit"
                :label="t('finansZekasi.hesapla')"
                icon="pi pi-calculator"
                :loading="komisyonHesaplaniyor"
                data-test="fz-komisyon-hesapla"
              />
            </div>
          </form>
          <p
            v-if="komisyonFormHata"
            class="fz-form-hata"
            role="alert"
          >
            {{ komisyonFormHata }}
          </p>
          <div
            v-if="komisyonSonuc"
            class="fz-komisyon-sonuc"
            aria-live="polite"
            data-test="fz-komisyon-sonuc"
          >
            <p
              v-if="!komisyonSonuc.bulundu"
              class="fz-uyari-metin"
            >
              {{ t('finansZekasi.komisyonBulunamadi') }}
            </p>
            <div class="fz-metrik-grid">
              <div
                v-if="komisyonSonuc.kuralId != null"
                class="fz-metrik-kart"
              >
                <span class="fz-metrik-etiket">{{ t('finansZekasi.kuralId') }}</span>
                <strong class="fz-metrik-deger fz-sayi">{{ komisyonSonuc.kuralId }}</strong>
              </div>
              <div class="fz-metrik-kart">
                <span class="fz-metrik-etiket">{{ t('finansZekasi.komisyonOrani') }}</span>
                <strong class="fz-metrik-deger fz-sayi">{{ yuzdeDeger(komisyonSonuc.komisyonOrani) }}</strong>
              </div>
              <div class="fz-metrik-kart">
                <span class="fz-metrik-etiket">{{ t('finansZekasi.sabitUcret') }}</span>
                <strong class="fz-metrik-deger fz-sayi">{{ para(komisyonSonuc.sabitUcret) }}</strong>
              </div>
              <div class="fz-metrik-kart">
                <span class="fz-metrik-etiket">{{ t('finansZekasi.komisyon') }}</span>
                <strong class="fz-metrik-deger fz-sayi">{{ para(komisyonSonuc.komisyon) }}</strong>
              </div>
              <div class="fz-metrik-kart">
                <span class="fz-metrik-etiket">{{ t('finansZekasi.netTutar') }}</span>
                <strong class="fz-metrik-deger fz-sayi">{{ para(komisyonSonuc.netTutar) }}</strong>
              </div>
              <div class="fz-metrik-kart">
                <span class="fz-metrik-etiket">{{ t('finansZekasi.valorGunu') }}</span>
                <strong class="fz-metrik-deger fz-sayi">{{ komisyonSonuc.valorGunu ?? '-' }}</strong>
              </div>
              <div class="fz-metrik-kart">
                <span class="fz-metrik-etiket">{{ t('finansZekasi.valorTarihi') }}</span>
                <strong class="fz-metrik-deger">{{ tarih(komisyonSonuc.valorTarihi) }}</strong>
              </div>
            </div>
          </div>
        </section>

        <div class="fz-bolum-ust fz-bolum-ust--alt">
          <h3 class="fz-kart-baslik">
            {{ t('finansZekasi.posKurallariBaslik') }}
          </h3>
        </div>
        <div
          v-if="posKurallariHata"
          class="fz-hata-serit"
          role="alert"
        >
          <i
            class="pi pi-exclamation-triangle"
            aria-hidden="true"
          />
          <span>{{ posKurallariHata }}</span>
          <Button
            :label="t('finansZekasi.tekrarDene')"
            icon="pi pi-refresh"
            size="small"
            outlined
            @click="posKurallariYukle"
          />
        </div>
        <div
          v-if="posKurallariYukleniyor && !posKurallariListe.length"
          class="fz-iskelet"
          aria-hidden="true"
        >
          <SkeletonLoader
            :count="4"
            height="36px"
          />
        </div>
        <EmptyState
          v-else-if="!posKurallariListe.length"
          icon="pi pi-credit-card"
          :message="t('finansZekasi.posKuralBos')"
        />
        <div
          v-else
          class="fz-tablo-kapsam"
        >
          <table
            class="fz-tablo"
            data-test="fz-pos-kural-tablo"
          >
            <caption class="sr-only">
              {{ t('finansZekasi.posKurallariBaslik') }}
            </caption>
            <thead>
              <tr>
                <th scope="col">
                  {{ t('finansZekasi.alanPos') }}
                </th>
                <th scope="col">
                  {{ t('finansZekasi.alanBanka') }}
                </th>
                <th scope="col">
                  {{ t('finansZekasi.alanKartMarka') }}
                </th>
                <th
                  scope="col"
                  class="fz-sayi"
                >
                  {{ t('finansZekasi.alanTaksitSayisi') }}
                </th>
                <th
                  scope="col"
                  class="fz-sayi"
                >
                  {{ t('finansZekasi.komisyonOrani') }}
                </th>
                <th
                  scope="col"
                  class="fz-sayi"
                >
                  {{ t('finansZekasi.sabitUcret') }}
                </th>
                <th
                  scope="col"
                  class="fz-sayi"
                >
                  {{ t('finansZekasi.valorGunu') }}
                </th>
                <th
                  scope="col"
                  class="fz-sayi"
                >
                  {{ t('finansZekasi.oncelik') }}
                </th>
                <th scope="col">
                  {{ t('finansZekasi.aktif') }}
                </th>
                <th scope="col">
                  {{ t('finansZekasi.aciklama') }}
                </th>
                <th scope="col">
                  {{ t('finansZekasi.islemler') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="k in posKurallariListe"
                :key="k.id"
                data-test="fz-pos-kural-satiri"
              >
                <td>{{ posAdi(k.posId) }}</td>
                <td>{{ k.bankaId ? bankaAdi(k.bankaId) : '-' }}</td>
                <td>{{ k.kartMarka || '-' }}</td>
                <td class="fz-sayi">
                  {{ k.taksitSayisi ?? '-' }}
                </td>
                <td class="fz-sayi">
                  {{ yuzdeDeger(k.komisyonOrani) }}
                </td>
                <td class="fz-sayi">
                  {{ para(k.sabitUcret) }}
                </td>
                <td class="fz-sayi">
                  {{ k.valorGunu ?? '-' }}
                </td>
                <td class="fz-sayi">
                  {{ k.oncelik ?? '-' }}
                </td>
                <td>
                  <Tag
                    :value="k.aktif ? t('finansZekasi.evet') : t('finansZekasi.hayir')"
                    :severity="k.aktif ? 'success' : 'secondary'"
                  />
                </td>
                <td>{{ k.aciklama || '-' }}</td>
                <td>
                  <Button
                    icon="pi pi-trash"
                    severity="danger"
                    text
                    size="small"
                    :aria-label="t('finansZekasi.posKuralSil')"
                    data-test="fz-pos-kural-sil"
                    @click="posKuraliSil(k)"
                  />
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <!-- NAKIT PLAN KALEMLERI -->
      <div
        v-else-if="aktifSekme === 'plan'"
        class="fz-icerik"
        data-test="fz-panel-plan"
      >
        <div class="fz-bolum-ust">
          <div>
            <h2 class="fz-bolum-baslik">
              {{ t('finansZekasi.planBaslik') }}
            </h2>
            <p class="fz-bolum-aciklama">
              {{ t('finansZekasi.planAciklama') }}
            </p>
          </div>
        </div>

        <section class="fz-kart">
          <h3 class="fz-kart-baslik">
            {{ t('finansZekasi.planYeniBaslik') }}
          </h3>
          <form
            class="fz-form-grid"
            data-test="fz-plan-form"
            @submit.prevent="planKaydet"
          >
            <div class="fz-form-alan">
              <label for="fz-plan-tur">{{ t('finansZekasi.alanTur') }}</label>
              <Select
                id="fz-plan-tur"
                v-model="planForm.tur"
                :options="planTurSecenekleri"
                option-label="label"
                option-value="value"
                data-test="fz-plan-tur"
              />
            </div>
            <div class="fz-form-alan">
              <label for="fz-plan-kategori">{{ t('finansZekasi.alanKategori') }}</label>
              <InputText
                id="fz-plan-kategori"
                v-model="planForm.kategori"
                :placeholder="t('finansZekasi.kategoriOrnek')"
                data-test="fz-plan-kategori"
              />
            </div>
            <div class="fz-form-alan fz-form-alan--genis">
              <label for="fz-plan-aciklama">{{ t('finansZekasi.alanAciklama') }}</label>
              <InputText
                id="fz-plan-aciklama"
                v-model="planForm.aciklama"
                :placeholder="t('finansZekasi.aciklamaGirin')"
                data-test="fz-plan-aciklama"
              />
            </div>
            <div class="fz-form-alan">
              <label for="fz-plan-tutar">{{ t('finansZekasi.alanTutar') }}</label>
              <InputNumber
                id="fz-plan-tutar"
                v-model="planForm.tutar"
                mode="decimal"
                :min="0"
                :min-fraction-digits="2"
                :max-fraction-digits="2"
                :placeholder="t('finansZekasi.tutarGirin')"
                data-test="fz-plan-tutar"
              />
            </div>
            <div class="fz-form-alan">
              <label for="fz-plan-tarih">{{ t('finansZekasi.alanTarih') }}</label>
              <DatePicker
                id="fz-plan-tarih"
                v-model="planForm.tarih"
                date-format="dd.mm.yy"
                :placeholder="t('finansZekasi.tarihSec')"
                data-test="fz-plan-tarih"
              />
            </div>
            <div class="fz-form-alan">
              <label for="fz-plan-tekrar">{{ t('finansZekasi.alanTekrar') }}</label>
              <Select
                id="fz-plan-tekrar"
                v-model="planForm.tekrar"
                :options="planTekrarSecenekleri"
                option-label="label"
                option-value="value"
                data-test="fz-plan-tekrar"
              />
            </div>
            <div class="fz-form-alan fz-form-alan--onay">
              <label for="fz-plan-aktif">{{ t('finansZekasi.aktif') }}</label>
              <ToggleSwitch
                v-model="planForm.aktif"
                input-id="fz-plan-aktif"
                data-test="fz-plan-aktif"
              />
            </div>
            <div class="fz-form-alan fz-form-alan--aksiyon">
              <Button
                type="submit"
                :label="t('finansZekasi.ekle')"
                icon="pi pi-plus"
                :loading="planKaydediliyor"
                data-test="fz-plan-ekle"
              />
            </div>
          </form>
          <p
            v-if="planFormHata"
            class="fz-form-hata"
            role="alert"
          >
            {{ planFormHata }}
          </p>
        </section>

        <div class="fz-bolum-ust fz-bolum-ust--alt">
          <h3 class="fz-kart-baslik">
            {{ t('finansZekasi.planListeBaslik') }}
          </h3>
        </div>
        <div
          v-if="planHata"
          class="fz-hata-serit"
          role="alert"
        >
          <i
            class="pi pi-exclamation-triangle"
            aria-hidden="true"
          />
          <span>{{ planHata }}</span>
          <Button
            :label="t('finansZekasi.tekrarDene')"
            icon="pi pi-refresh"
            size="small"
            outlined
            @click="planKalemleriYukle"
          />
        </div>
        <div
          v-if="planYukleniyor && !planKalemleriListe.length"
          class="fz-iskelet"
          aria-hidden="true"
        >
          <SkeletonLoader
            :count="4"
            height="36px"
          />
        </div>
        <EmptyState
          v-else-if="!planKalemleriListe.length"
          icon="pi pi-list-check"
          :message="t('finansZekasi.planBos')"
        />
        <div
          v-else
          class="fz-tablo-kapsam"
        >
          <table
            class="fz-tablo"
            data-test="fz-plan-tablo"
          >
            <caption class="sr-only">
              {{ t('finansZekasi.planListeBaslik') }}
            </caption>
            <thead>
              <tr>
                <th scope="col">
                  {{ t('finansZekasi.alanTur') }}
                </th>
                <th scope="col">
                  {{ t('finansZekasi.alanKategori') }}
                </th>
                <th scope="col">
                  {{ t('finansZekasi.alanAciklama') }}
                </th>
                <th
                  scope="col"
                  class="fz-sayi"
                >
                  {{ t('finansZekasi.alanTutar') }}
                </th>
                <th scope="col">
                  {{ t('finansZekasi.alanTarih') }}
                </th>
                <th scope="col">
                  {{ t('finansZekasi.alanTekrar') }}
                </th>
                <th scope="col">
                  {{ t('finansZekasi.aktif') }}
                </th>
                <th scope="col">
                  {{ t('finansZekasi.islemler') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="k in planKalemleriListe"
                :key="k.id"
                data-test="fz-plan-satiri"
              >
                <td>
                  <Tag
                    :value="planTurEtiketi(k.tur)"
                    :severity="k.tur === 'GELIR' ? 'success' : 'danger'"
                  />
                </td>
                <td>{{ k.kategori || '-' }}</td>
                <td>{{ k.aciklama || '-' }}</td>
                <td class="fz-sayi">
                  {{ para(k.tutar) }}
                </td>
                <td>{{ tarih(k.tarih) }}</td>
                <td>{{ planTekrarEtiketi(k.tekrar) }}</td>
                <td>
                  <Tag
                    :value="k.aktif ? t('finansZekasi.evet') : t('finansZekasi.hayir')"
                    :severity="k.aktif ? 'success' : 'secondary'"
                  />
                </td>
                <td>
                  <Button
                    icon="pi pi-trash"
                    severity="danger"
                    text
                    size="small"
                    :aria-label="t('finansZekasi.planSil')"
                    data-test="fz-plan-sil"
                    @click="planKalemiSil(k)"
                  />
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <!-- BUTCE KARSILASTIRMA -->
      <div
        v-else-if="aktifSekme === 'butce'"
        class="fz-icerik"
        data-test="fz-panel-butce"
      >
        <div class="fz-bolum-ust">
          <div>
            <h2 class="fz-bolum-baslik">
              {{ t('finansZekasi.butceBaslik') }}
            </h2>
            <p class="fz-bolum-aciklama">
              {{ t('finansZekasi.butceAciklama') }}
            </p>
          </div>
        </div>

        <form
          class="fz-arac-satir"
          data-test="fz-butce-form"
          @submit.prevent="butceYukle"
        >
          <div class="fz-alan fz-alan--dar">
            <label for="fz-butce-yil">{{ t('finansZekasi.butceYil') }}</label>
            <Select
              id="fz-butce-yil"
              v-model="butceYil"
              :options="yilSecenekleri"
              option-label="label"
              option-value="value"
              data-test="fz-butce-yil"
            />
          </div>
          <div class="fz-alan fz-alan--dar">
            <label for="fz-butce-ay">{{ t('finansZekasi.butceAy') }}</label>
            <Select
              id="fz-butce-ay"
              v-model="butceAy"
              :options="aySecenekleri"
              option-label="label"
              option-value="value"
              data-test="fz-butce-ay"
            />
          </div>
          <div class="fz-alan fz-alan--aksiyon">
            <Button
              type="submit"
              :label="t('finansZekasi.butceYukle')"
              icon="pi pi-filter"
              :loading="butceYukleniyor"
              data-test="fz-butce-getir"
            />
          </div>
        </form>

        <div
          v-if="butceHata"
          class="fz-hata-serit"
          role="alert"
        >
          <i
            class="pi pi-exclamation-triangle"
            aria-hidden="true"
          />
          <span>{{ butceHata }}</span>
          <Button
            :label="t('finansZekasi.tekrarDene')"
            icon="pi pi-refresh"
            size="small"
            outlined
            @click="butceYukle"
          />
        </div>
        <div
          v-if="butceYukleniyor && !butce"
          class="fz-iskelet"
          aria-hidden="true"
        >
          <SkeletonLoader
            :count="4"
            height="42px"
          />
        </div>
        <template v-else-if="butce">
          <div class="fz-kpi-grid fz-kpi-grid--alt">
            <KpiKart
              :baslik="t('finansZekasi.butceButceGelir')"
              :deger="butce.butceGelir ?? 0"
              icon="pi pi-file-edit"
              ton="bilgi"
            />
            <KpiKart
              :baslik="t('finansZekasi.butceGercekGelir')"
              :deger="butce.gerceklesenNakitGelir ?? 0"
              icon="pi pi-arrow-up-right"
              ton="basari"
            />
            <KpiKart
              :baslik="t('finansZekasi.butceGelirSapma')"
              :deger="butce.gelirSapma ?? 0"
              icon="pi pi-arrows-h"
              ton="vurgu"
            />
            <KpiKart
              :baslik="t('finansZekasi.butceGelirGerceklesme')"
              :deger="0"
              icon="pi pi-percentage"
              :para-birimi="false"
              ton="bilgi"
            >
              <template #deger>
                <span class="fz-kpi-metin">{{ yuzdeDeger(butceYuzde(butce, 'gelir')) }}</span>
              </template>
            </KpiKart>
            <KpiKart
              :baslik="t('finansZekasi.butceButceGider')"
              :deger="butce.butceGider ?? 0"
              icon="pi pi-file-edit"
              ton="bilgi"
            />
            <KpiKart
              :baslik="t('finansZekasi.butceGercekGider')"
              :deger="butce.gerceklesenNakitGider ?? 0"
              icon="pi pi-arrow-down-right"
              ton="tehlike"
            />
            <KpiKart
              :baslik="t('finansZekasi.butceGiderSapma')"
              :deger="butce.giderSapma ?? 0"
              icon="pi pi-arrows-h"
              ton="uyari"
            />
            <KpiKart
              :baslik="t('finansZekasi.butceGiderGerceklesme')"
              :deger="0"
              icon="pi pi-percentage"
              :para-birimi="false"
              ton="bilgi"
            >
              <template #deger>
                <span class="fz-kpi-metin">{{ yuzdeDeger(butceYuzde(butce, 'gider')) }}</span>
              </template>
            </KpiKart>
          </div>

          <h3 class="fz-alt-baslik">
            {{ t('finansZekasi.butceKalemlerBaslik') }}
          </h3>
          <EmptyState
            v-if="!butce.kalemler?.length"
            icon="pi pi-list-check"
            :message="t('finansZekasi.butceBos')"
          />
          <div
            v-else
            class="fz-tablo-kapsam"
          >
            <table
              class="fz-tablo"
              data-test="fz-butce-tablo"
            >
              <caption class="sr-only">
                {{ t('finansZekasi.butceKalemlerBaslik') }}
              </caption>
              <thead>
                <tr>
                  <th scope="col">
                    {{ t('finansZekasi.alanTur') }}
                  </th>
                  <th scope="col">
                    {{ t('finansZekasi.butceKalemKategori') }}
                  </th>
                  <th scope="col">
                    {{ t('finansZekasi.butceKalemAd') }}
                  </th>
                  <th
                    scope="col"
                    class="fz-sayi"
                  >
                    {{ t('finansZekasi.butceKalemButce') }}
                  </th>
                  <th
                    scope="col"
                    class="fz-sayi"
                  >
                    {{ t('finansZekasi.butceKalemYayilimGunu') }}
                  </th>
                </tr>
              </thead>
              <tbody>
                <tr
                  v-for="k in butce.kalemler"
                  :key="k.id"
                >
                  <td>
                    <Tag
                      :value="planTurEtiketi(k.tur)"
                      :severity="k.tur === 'GELIR' ? 'success' : 'danger'"
                    />
                  </td>
                  <td>{{ k.kategori || '-' }}</td>
                  <td>{{ k.ad || '-' }}</td>
                  <td class="fz-sayi">
                    {{ para(k.butce) }}
                  </td>
                  <td class="fz-sayi">
                    {{ k.nakitYayilimGunu ?? '-' }}
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </template>
        <EmptyState
          v-else
          icon="pi pi-chart-bar"
          :message="t('finansZekasi.butceBos')"
        />
      </div>

      <!-- KREDI LIMITI -->
      <div
        v-else-if="aktifSekme === 'kredi'"
        class="fz-icerik"
        data-test="fz-panel-kredi"
      >
        <div class="fz-bolum-ust">
          <div>
            <h2 class="fz-bolum-baslik">
              {{ t('finansZekasi.krediBaslik') }}
            </h2>
            <p class="fz-bolum-aciklama">
              {{ t('finansZekasi.krediAciklama') }}
            </p>
          </div>
        </div>

        <section class="fz-kart">
          <h3 class="fz-kart-baslik">
            {{ t('finansZekasi.krediDurumBaslik') }}
          </h3>
          <form
            class="fz-arac-satir"
            data-test="fz-kredi-durum-form"
            @submit.prevent="krediDurumuYukle"
          >
            <div class="fz-alan fz-alan--genis">
              <label for="fz-kredi-cari-secim">{{ t('finansZekasi.alanCari') }}</label>
              <Select
                id="fz-kredi-cari-secim"
                v-model="krediCariId"
                :options="cariSecenekleri"
                option-label="label"
                option-value="value"
                :placeholder="t('finansZekasi.seciniz')"
                filter
                show-clear
                data-test="fz-kredi-cari-secim"
              />
            </div>
            <div class="fz-alan fz-alan--aksiyon">
              <Button
                type="submit"
                :label="t('finansZekasi.krediDurumuGoruntule')"
                icon="pi pi-search"
                :loading="krediDurumYukleniyor"
                data-test="fz-kredi-durum-getir"
              />
            </div>
          </form>
          <p
            v-if="krediDurumHata"
            class="fz-form-hata"
            role="alert"
          >
            {{ krediDurumHata }}
          </p>
          <div
            v-if="krediDurum"
            class="fz-metrik-grid"
            data-test="fz-kredi-durum"
          >
            <div class="fz-metrik-kart">
              <span class="fz-metrik-etiket">{{ t('finansZekasi.alanCari') }}</span>
              <strong class="fz-metrik-deger">{{ krediDurum.cariAd || `#${krediDurum.cariId}` }}</strong>
            </div>
            <div class="fz-metrik-kart">
              <span class="fz-metrik-etiket">{{ t('finansZekasi.krediLimit') }}</span>
              <strong class="fz-metrik-deger fz-sayi">{{ krediDurum.krediLimiti != null ? para(krediDurum.krediLimiti) : '-' }}</strong>
            </div>
            <div class="fz-metrik-kart">
              <span class="fz-metrik-etiket">{{ t('finansZekasi.krediMevcutBorc') }}</span>
              <strong class="fz-metrik-deger fz-sayi">{{ para(krediDurum.mevcutBorc) }}</strong>
            </div>
            <div class="fz-metrik-kart">
              <span class="fz-metrik-etiket">{{ t('finansZekasi.krediKullanilabilir') }}</span>
              <strong class="fz-metrik-deger fz-sayi">{{ krediDurum.kullanilabilirLimit != null ? para(krediDurum.kullanilabilirLimit) : '-' }}</strong>
            </div>
            <div class="fz-metrik-kart">
              <span class="fz-metrik-etiket">{{ t('finansZekasi.krediLimitAsildi') }}</span>
              <Tag
                :value="krediDurum.limitAsildi ? t('finansZekasi.krediLimitAsimVar') : t('finansZekasi.krediLimitAsimYok')"
                :severity="krediDurum.limitAsildi ? 'danger' : 'success'"
              />
            </div>
            <div class="fz-metrik-kart">
              <span class="fz-metrik-etiket">{{ t('finansZekasi.krediRiskSkoru') }}</span>
              <strong class="fz-metrik-deger fz-sayi">{{ krediDurum.riskSkoru ?? '-' }}</strong>
            </div>
            <div class="fz-metrik-kart">
              <span class="fz-metrik-etiket">{{ t('finansZekasi.krediRiskSinifi') }}</span>
              <Tag
                :value="riskEtiketi(krediDurum.riskSinifi)"
                :severity="riskSeverity(krediDurum.riskSinifi)"
              />
            </div>
            <div class="fz-metrik-kart">
              <span class="fz-metrik-etiket">{{ t('finansZekasi.krediTahsilatOlasiligi') }}</span>
              <strong class="fz-metrik-deger fz-sayi">{{ yuzdeOran(krediDurum.tahsilatOlasiligi) }}</strong>
            </div>
          </div>
        </section>

        <div class="fz-bolum-ust fz-bolum-ust--alt">
          <div>
            <h3 class="fz-kart-baslik">
              {{ t('finansZekasi.krediTalepBaslik') }}
            </h3>
            <p class="fz-bolum-aciklama">
              {{ t('finansZekasi.krediTalepAciklama') }}
            </p>
          </div>
          <Button
            :label="t('finansZekasi.krediTalepYeni')"
            icon="pi pi-plus"
            data-test="fz-kredi-talep-yeni"
            @click="krediTalepDialogAc"
          />
        </div>

        <div class="fz-arac-satir">
          <div class="fz-alan fz-alan--dar">
            <label for="fz-kredi-filtre">{{ t('finansZekasi.durum') }}</label>
            <Select
              id="fz-kredi-filtre"
              v-model="krediDurumFiltre"
              :options="krediDurumSecenekleri"
              option-label="label"
              option-value="value"
              data-test="fz-kredi-filtre"
              @change="krediIstekleriYukle"
            />
          </div>
        </div>

        <div
          v-if="krediIstekleriHata"
          class="fz-hata-serit"
          role="alert"
        >
          <i
            class="pi pi-exclamation-triangle"
            aria-hidden="true"
          />
          <span>{{ krediIstekleriHata }}</span>
          <Button
            :label="t('finansZekasi.tekrarDene')"
            icon="pi pi-refresh"
            size="small"
            outlined
            @click="krediIstekleriYukle"
          />
        </div>
        <div
          v-if="krediIstekleriYukleniyor && !krediIstekleriListe.length"
          class="fz-iskelet"
          aria-hidden="true"
        >
          <SkeletonLoader
            :count="4"
            height="36px"
          />
        </div>
        <EmptyState
          v-else-if="!krediIstekleriListe.length"
          icon="pi pi-credit-card"
          :message="t('finansZekasi.krediTalepBos')"
        />
        <div
          v-else
          class="fz-tablo-kapsam"
        >
          <table
            class="fz-tablo"
            data-test="fz-kredi-talep-tablo"
          >
            <caption class="sr-only">
              {{ t('finansZekasi.krediTalepBaslik') }}
            </caption>
            <thead>
              <tr>
                <th scope="col">
                  {{ t('finansZekasi.alanCari') }}
                </th>
                <th scope="col">
                  {{ t('finansZekasi.alanIslemTur') }}
                </th>
                <th
                  scope="col"
                  class="fz-sayi"
                >
                  {{ t('finansZekasi.alanTutar') }}
                </th>
                <th
                  scope="col"
                  class="fz-sayi"
                >
                  {{ t('finansZekasi.krediTalepMevcutBorc') }}
                </th>
                <th
                  scope="col"
                  class="fz-sayi"
                >
                  {{ t('finansZekasi.krediTalepKrediLimiti') }}
                </th>
                <th
                  scope="col"
                  class="fz-sayi"
                >
                  {{ t('finansZekasi.krediTalepAsimTutar') }}
                </th>
                <th scope="col">
                  {{ t('finansZekasi.alanGerekce') }}
                </th>
                <th scope="col">
                  {{ t('finansZekasi.durum') }}
                </th>
                <th scope="col">
                  {{ t('finansZekasi.islemler') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="k in krediIstekleriListe"
                :key="k.id"
                data-test="fz-kredi-talep-satiri"
              >
                <td>{{ k.cariAd || `#${k.cariId}` }}</td>
                <td>{{ k.islemTur || '-' }}</td>
                <td class="fz-sayi">
                  {{ para(k.tutar) }}
                </td>
                <td class="fz-sayi">
                  {{ para(k.mevcutBorc) }}
                </td>
                <td class="fz-sayi">
                  {{ k.krediLimiti != null ? para(k.krediLimiti) : '-' }}
                </td>
                <td class="fz-sayi">
                  {{ para(k.asimTutar) }}
                </td>
                <td>{{ k.gerekce || '-' }}</td>
                <td>
                  <Tag
                    :value="krediDurumEtiketi(k.durum)"
                    :severity="krediDurumSeverity(k.durum)"
                  />
                  <span
                    v-if="k.kararGerekcesi"
                    class="fz-hucre-alt"
                  >{{ k.kararGerekcesi }}</span>
                </td>
                <td class="fz-islem-hucre">
                  <template v-if="k.durum === 'BEKLIYOR'">
                    <Button
                      :label="t('finansZekasi.transferOnayla')"
                      icon="pi pi-check"
                      size="small"
                      :loading="krediIslemId === k.id"
                      data-test="fz-kredi-onayla"
                      @click="krediOnayla(k)"
                    />
                    <Button
                      :label="t('finansZekasi.transferReddet')"
                      icon="pi pi-times"
                      size="small"
                      severity="danger"
                      outlined
                      data-test="fz-kredi-reddet"
                      @click="redDialogAc('kredi', k.id)"
                    />
                  </template>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <!-- MUTABAKAT OZETI -->
      <div
        v-else-if="aktifSekme === 'mutabakat'"
        class="fz-icerik"
        data-test="fz-panel-mutabakat"
      >
        <div class="fz-bolum-ust">
          <div>
            <h2 class="fz-bolum-baslik">
              {{ t('finansZekasi.mutabakatBaslik') }}
            </h2>
            <p class="fz-bolum-aciklama">
              {{ t('finansZekasi.mutabakatAciklama') }}
            </p>
          </div>
        </div>

        <div class="fz-arac-satir">
          <div class="fz-alan fz-alan--genis">
            <label for="fz-mutabakat-banka">{{ t('finansZekasi.mutabakatBanka') }}</label>
            <Select
              id="fz-mutabakat-banka"
              v-model="mutabakatBankaId"
              :options="bankaSecenekleri"
              option-label="label"
              option-value="value"
              :placeholder="t('finansZekasi.seciniz')"
              filter
              show-clear
              data-test="fz-mutabakat-banka"
              @change="mutabakatBankaDegisti"
            />
          </div>
        </div>

        <div
          v-if="mutabakatHata"
          class="fz-hata-serit"
          role="alert"
        >
          <i
            class="pi pi-exclamation-triangle"
            aria-hidden="true"
          />
          <span>{{ mutabakatHata }}</span>
          <Button
            :label="t('finansZekasi.tekrarDene')"
            icon="pi pi-refresh"
            size="small"
            outlined
            @click="mutabakatYukle"
          />
        </div>

        <div
          v-if="!mutabakatBankaId"
          class="fz-bilgi-kutu"
        >
          <i
            class="pi pi-info-circle"
            aria-hidden="true"
          />
          <span>{{ t('finansZekasi.mutabakatSecPrompt') }}</span>
        </div>
        <div
          v-else-if="mutabakatYukleniyor && !mutabakat"
          class="fz-iskelet"
          aria-hidden="true"
        >
          <SkeletonLoader
            :count="4"
            height="42px"
          />
        </div>
        <template v-else-if="mutabakat">
          <h3 class="fz-alt-baslik">
            {{ mutabakat.bankaAd || bankaAdi(mutabakat.bankaId) }}
          </h3>
          <div
            class="fz-metrik-grid"
            data-test="fz-mutabakat-ozet"
          >
            <div class="fz-metrik-kart">
              <span class="fz-metrik-etiket">{{ t('finansZekasi.mutabakatBankaBakiye') }}</span>
              <strong class="fz-metrik-deger fz-sayi">{{ para(mutabakat.bankaBakiye) }}</strong>
            </div>
            <div class="fz-metrik-kart">
              <span class="fz-metrik-etiket">{{ t('finansZekasi.mutabakatEkstreSatir') }}</span>
              <strong class="fz-metrik-deger fz-sayi">{{ mutabakat.ekstreSatirSayisi ?? 0 }}</strong>
            </div>
            <div class="fz-metrik-kart">
              <span class="fz-metrik-etiket">{{ t('finansZekasi.mutabakatEslesen') }}</span>
              <strong class="fz-metrik-deger fz-sayi fz-pos">{{ mutabakat.eslesenSayisi ?? 0 }}</strong>
            </div>
            <div class="fz-metrik-kart">
              <span class="fz-metrik-etiket">{{ t('finansZekasi.mutabakatEslesmeyen') }}</span>
              <strong class="fz-metrik-deger fz-sayi fz-neg">{{ mutabakat.eslesmeyenSayisi ?? 0 }}</strong>
            </div>
            <div class="fz-metrik-kart">
              <span class="fz-metrik-etiket">{{ t('finansZekasi.mutabakatEslesmeyenTutar') }}</span>
              <strong class="fz-metrik-deger fz-sayi">{{ para(mutabakat.eslesmeyenTutar) }}</strong>
            </div>
            <div class="fz-metrik-kart">
              <span class="fz-metrik-etiket">{{ t('finansZekasi.mutabakatSonEkstre') }}</span>
              <strong class="fz-metrik-deger">{{ tarih(mutabakat.sonEkstreTarihi) }}</strong>
            </div>
          </div>
        </template>
      </div>
    </section>

    <!-- YENI TRANSFER DIALOG -->
    <AppDialog
      :visible="transferDialog"
      :header="t('finansZekasi.transferDialogBaslik')"
      size="md"
      @update:visible="transferDialog = $event"
    >
      <form
        class="fz-form"
        data-test="fz-transfer-form"
        @submit.prevent="transferKaydet"
      >
        <div class="fz-form-grid">
          <div class="fz-form-alan">
            <label for="fz-transfer-kaynak">{{ t('finansZekasi.alanKaynakBanka') }}</label>
            <Select
              id="fz-transfer-kaynak"
              v-model="transferForm.kaynakBankaId"
              :options="bankaSecenekleri"
              option-label="label"
              option-value="value"
              :placeholder="t('finansZekasi.seciniz')"
              data-test="fz-transfer-kaynak"
            />
          </div>
          <div class="fz-form-alan">
            <label for="fz-transfer-hedef">{{ t('finansZekasi.alanHedefBanka') }}</label>
            <Select
              id="fz-transfer-hedef"
              v-model="transferForm.hedefBankaId"
              :options="bankaSecenekleri"
              option-label="label"
              option-value="value"
              :placeholder="t('finansZekasi.seciniz')"
              data-test="fz-transfer-hedef"
            />
          </div>
          <div class="fz-form-alan">
            <label for="fz-transfer-tutar">{{ t('finansZekasi.alanTutar') }}</label>
            <InputNumber
              id="fz-transfer-tutar"
              v-model="transferForm.tutar"
              mode="decimal"
              :min="0"
              :min-fraction-digits="2"
              :max-fraction-digits="2"
              :placeholder="t('finansZekasi.tutarGirin')"
              data-test="fz-transfer-tutar"
            />
          </div>
          <div class="fz-form-alan">
            <label for="fz-transfer-tarih">{{ t('finansZekasi.transferTarihi') }}</label>
            <DatePicker
              id="fz-transfer-tarih"
              v-model="transferForm.transferTarihi"
              date-format="dd.mm.yy"
              :placeholder="t('finansZekasi.tarihSec')"
              data-test="fz-transfer-tarih"
            />
          </div>
          <div class="fz-form-alan">
            <label for="fz-transfer-valor">{{ t('finansZekasi.transferValorTarihi') }}</label>
            <DatePicker
              id="fz-transfer-valor"
              v-model="transferForm.valorTarihi"
              date-format="dd.mm.yy"
              :placeholder="t('finansZekasi.tarihSec')"
              data-test="fz-transfer-valor"
            />
          </div>
          <div class="fz-form-alan fz-form-alan--genis">
            <label for="fz-transfer-aciklama">{{ t('finansZekasi.alanAciklama') }}</label>
            <InputText
              id="fz-transfer-aciklama"
              v-model="transferForm.aciklama"
              :placeholder="t('finansZekasi.aciklamaGirin')"
              data-test="fz-transfer-aciklama"
            />
          </div>
        </div>
        <p
          v-if="transferFormHata"
          class="fz-form-hata"
          role="alert"
        >
          {{ transferFormHata }}
        </p>
        <div class="fz-form-aksiyon">
          <Button
            type="button"
            :label="t('finansZekasi.vazgec')"
            outlined
            @click="transferDialog = false"
          />
          <Button
            type="submit"
            :label="t('finansZekasi.kaydet')"
            icon="pi pi-check"
            :loading="transferKaydediliyor"
            data-test="fz-transfer-kaydet"
          />
        </div>
      </form>
    </AppDialog>

    <!-- POS KURAL DIALOG -->
    <AppDialog
      :visible="posKuralDialog"
      :header="t('finansZekasi.posKuralDialogBaslik')"
      size="md"
      @update:visible="posKuralDialog = $event"
    >
      <form
        class="fz-form"
        data-test="fz-pos-kural-form"
        @submit.prevent="posKuraliKaydet"
      >
        <div class="fz-form-grid">
          <div class="fz-form-alan">
            <label for="fz-kural-pos">{{ t('finansZekasi.alanPos') }}</label>
            <Select
              id="fz-kural-pos"
              v-model="posKuralForm.posId"
              :options="posSecenekleri"
              option-label="label"
              option-value="value"
              :placeholder="t('finansZekasi.seciniz')"
              show-clear
              data-test="fz-kural-pos"
            />
          </div>
          <div class="fz-form-alan">
            <label for="fz-kural-banka">{{ t('finansZekasi.alanBanka') }}</label>
            <Select
              id="fz-kural-banka"
              v-model="posKuralForm.bankaId"
              :options="bankaSecenekleri"
              option-label="label"
              option-value="value"
              :placeholder="t('finansZekasi.seciniz')"
              show-clear
              data-test="fz-kural-banka"
            />
          </div>
          <div class="fz-form-alan">
            <label for="fz-kural-marka">{{ t('finansZekasi.alanKartMarka') }}</label>
            <InputText
              id="fz-kural-marka"
              v-model="posKuralForm.kartMarka"
              :placeholder="t('finansZekasi.kartMarkaOrnek')"
              data-test="fz-kural-marka"
            />
          </div>
          <div class="fz-form-alan">
            <label for="fz-kural-taksit">{{ t('finansZekasi.alanTaksitSayisi') }}</label>
            <InputNumber
              id="fz-kural-taksit"
              v-model="posKuralForm.taksitSayisi"
              :min="1"
              :max="36"
              data-test="fz-kural-taksit"
            />
          </div>
          <div class="fz-form-alan">
            <label for="fz-kural-oran">{{ t('finansZekasi.komisyonOrani') }}</label>
            <InputNumber
              id="fz-kural-oran"
              v-model="posKuralForm.komisyonOrani"
              mode="decimal"
              :min="0"
              :max="100"
              :min-fraction-digits="0"
              :max-fraction-digits="4"
              data-test="fz-kural-oran"
            />
          </div>
          <div class="fz-form-alan">
            <label for="fz-kural-sabit">{{ t('finansZekasi.sabitUcret') }}</label>
            <InputNumber
              id="fz-kural-sabit"
              v-model="posKuralForm.sabitUcret"
              mode="decimal"
              :min="0"
              :min-fraction-digits="2"
              :max-fraction-digits="2"
              data-test="fz-kural-sabit"
            />
          </div>
          <div class="fz-form-alan">
            <label for="fz-kural-valor">{{ t('finansZekasi.valorGunu') }}</label>
            <InputNumber
              id="fz-kural-valor"
              v-model="posKuralForm.valorGunu"
              :min="0"
              :max="30"
              data-test="fz-kural-valor"
            />
          </div>
          <div class="fz-form-alan">
            <label for="fz-kural-oncelik">{{ t('finansZekasi.oncelik') }}</label>
            <InputNumber
              id="fz-kural-oncelik"
              v-model="posKuralForm.oncelik"
              :min="1"
              data-test="fz-kural-oncelik"
            />
          </div>
          <div class="fz-form-alan fz-form-alan--onay">
            <label for="fz-kural-aktif">{{ t('finansZekasi.aktif') }}</label>
            <ToggleSwitch
              v-model="posKuralForm.aktif"
              input-id="fz-kural-aktif"
              data-test="fz-kural-aktif"
            />
          </div>
          <div class="fz-form-alan fz-form-alan--genis">
            <label for="fz-kural-aciklama">{{ t('finansZekasi.alanAciklama') }}</label>
            <InputText
              id="fz-kural-aciklama"
              v-model="posKuralForm.aciklama"
              :placeholder="t('finansZekasi.aciklamaGirin')"
              data-test="fz-kural-aciklama"
            />
          </div>
        </div>
        <p
          v-if="posKuralFormHata"
          class="fz-form-hata"
          role="alert"
        >
          {{ posKuralFormHata }}
        </p>
        <div class="fz-form-aksiyon">
          <Button
            type="button"
            :label="t('finansZekasi.vazgec')"
            outlined
            @click="posKuralDialog = false"
          />
          <Button
            type="submit"
            :label="t('finansZekasi.kaydet')"
            icon="pi pi-check"
            :loading="posKuralKaydediliyor"
            data-test="fz-pos-kural-kaydet"
          />
        </div>
      </form>
    </AppDialog>

    <!-- KREDI TALEP DIALOG -->
    <AppDialog
      :visible="krediTalepDialog"
      :header="t('finansZekasi.krediTalepDialogBaslik')"
      size="md"
      @update:visible="krediTalepDialog = $event"
    >
      <form
        class="fz-form"
        data-test="fz-kredi-talep-form"
        @submit.prevent="krediTalepOlustur"
      >
        <div class="fz-form-grid">
          <div class="fz-form-alan">
            <label for="fz-talep-cari">{{ t('finansZekasi.alanCari') }}</label>
            <Select
              id="fz-talep-cari"
              v-model="krediTalepForm.cariId"
              :options="cariSecenekleri"
              option-label="label"
              option-value="value"
              :placeholder="t('finansZekasi.seciniz')"
              filter
              show-clear
              data-test="fz-talep-cari"
            />
          </div>
          <div class="fz-form-alan">
            <label for="fz-talep-tutar">{{ t('finansZekasi.alanTutar') }}</label>
            <InputNumber
              id="fz-talep-tutar"
              v-model="krediTalepForm.tutar"
              mode="decimal"
              :min="0"
              :min-fraction-digits="2"
              :max-fraction-digits="2"
              :placeholder="t('finansZekasi.tutarGirin')"
              data-test="fz-talep-tutar"
            />
          </div>
          <div class="fz-form-alan">
            <label for="fz-talep-tur">{{ t('finansZekasi.alanIslemTur') }}</label>
            <InputText
              id="fz-talep-tur"
              v-model="krediTalepForm.islemTur"
              :placeholder="t('finansZekasi.islemTurOrnek')"
              data-test="fz-talep-tur"
            />
          </div>
          <div class="fz-form-alan fz-form-alan--genis">
            <label for="fz-talep-gerekce">{{ t('finansZekasi.alanGerekce') }}</label>
            <Textarea
              id="fz-talep-gerekce"
              v-model="krediTalepForm.gerekce"
              rows="3"
              :placeholder="t('finansZekasi.gerekceGirin')"
              data-test="fz-talep-gerekce"
            />
          </div>
        </div>
        <p
          v-if="krediTalepFormHata"
          class="fz-form-hata"
          role="alert"
        >
          {{ krediTalepFormHata }}
        </p>
        <div class="fz-form-aksiyon">
          <Button
            type="button"
            :label="t('finansZekasi.vazgec')"
            outlined
            @click="krediTalepDialog = false"
          />
          <Button
            type="submit"
            :label="t('finansZekasi.kaydet')"
            icon="pi pi-check"
            :loading="krediTalepKaydediliyor"
            data-test="fz-kredi-talep-kaydet"
          />
        </div>
      </form>
    </AppDialog>

    <!-- RED GEREKCE DIALOG -->
    <AppDialog
      :visible="redDialog.visible"
      :header="t('finansZekasi.redDialogBaslik')"
      size="sm"
      @update:visible="redDialog.visible = $event"
    >
      <form
        class="fz-form"
        data-test="fz-red-form"
        @submit.prevent="redOnayla"
      >
        <div class="fz-form-alan">
          <label for="fz-red-gerekce">{{ t('finansZekasi.redGerekce') }}</label>
          <Textarea
            id="fz-red-gerekce"
            v-model="redDialog.gerekce"
            rows="3"
            :placeholder="t('finansZekasi.redGerekcePlaceholder')"
            data-test="fz-red-gerekce"
          />
        </div>
        <p
          v-if="redDialog.hata"
          class="fz-form-hata"
          role="alert"
        >
          {{ redDialog.hata }}
        </p>
        <div class="fz-form-aksiyon">
          <Button
            type="button"
            :label="t('finansZekasi.vazgec')"
            outlined
            @click="redDialog.visible = false"
          />
          <Button
            type="submit"
            :label="t('finansZekasi.redOnayla')"
            icon="pi pi-times"
            severity="danger"
            :loading="redDialog.gonderiliyor"
            data-test="fz-red-gonder"
          />
        </div>
      </form>
    </AppDialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, watch } from 'vue'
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
import Textarea from 'primevue/textarea'
import ToggleSwitch from 'primevue/toggleswitch'
import { finansZekasiAPI, bankaAPI, cariHesapAPI, posAPI } from '../api/index.js'
import { unwrap, unwrapList } from '../api/utils/unwrap.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { formatCurrency, formatDate, formatDateTime, getLocalDateString } from '../utils/format.js'

const { t, locale } = useI18n()
const toastBildirim = useToastBildirim()

/* ---------- Yardimcilar ---------- */
const yerelKod = () => (locale.value === 'en' ? 'en-GB' : 'tr-TR')
const hataMesaji = (err, anahtar) => err?.response?.data?.message || t(anahtar)
const para = (deger) => formatCurrency(deger)
const tarih = (deger) => formatDate(deger) || '-'
const tarihSaat = (deger) => formatDateTime(deger) || '-'
const sayiBicim = (deger, basamak = 0) => {
  if (deger === null || deger === undefined || deger === '') return '-'
  const sayi = Number(deger)
  if (!Number.isFinite(sayi)) return String(deger)
  return sayi.toLocaleString(yerelKod(), {
    minimumFractionDigits: basamak,
    maximumFractionDigits: basamak
  })
}
// 0..1 araligindaki oranlari yuzdeye cevirir (tahsilatOlasiligi, olasilik).
const yuzdeOran = (deger) => {
  if (deger === null || deger === undefined || deger === '') return '-'
  const sayi = Number(deger)
  if (!Number.isFinite(sayi)) return String(deger)
  return `${(sayi * 100).toLocaleString(yerelKod(), { maximumFractionDigits: 1 })}%`
}
// Backend'in 0..100 olarak dondurdugu yuzdeleri bicimler.
const yuzdeDeger = (deger) => {
  if (deger === null || deger === undefined || deger === '') return '-'
  const sayi = Number(deger)
  if (!Number.isFinite(sayi)) return String(deger)
  return `${sayi.toLocaleString(yerelKod(), { maximumFractionDigits: 1 })}%`
}
const tarihMetni = (deger) => {
  if (!deger) return null
  if (deger instanceof Date) return getLocalDateString(deger)
  return String(deger).slice(0, 10)
}
const gunAy = (deger) => {
  if (!deger) return '-'
  let d
  if (typeof deger === 'string' && /^\d{4}-\d{2}-\d{2}/.test(deger)) {
    d = new Date(Number(deger.slice(0, 4)), Number(deger.slice(5, 7)) - 1, Number(deger.slice(8, 10)))
  } else {
    d = new Date(deger)
  }
  if (Number.isNaN(d.getTime())) return String(deger)
  return new Intl.DateTimeFormat(yerelKod(), { day: '2-digit', month: '2-digit' }).format(d)
}

/* ---------- Etiket eslemeleri ---------- */
const riskHaritasi = {
  DUSUK: 'finansZekasi.riskDUSUK',
  ORTA: 'finansZekasi.riskORTA',
  YUKSEK: 'finansZekasi.riskYUKSEK',
  KRITIK: 'finansZekasi.riskKRITIK'
}
const riskEtiketi = (deger) => (deger && riskHaritasi[deger] ? t(riskHaritasi[deger]) : deger || '-')
const riskSeverity = (deger) => ({ DUSUK: 'success', ORTA: 'warning', YUKSEK: 'danger', KRITIK: 'danger' })[deger] || 'secondary'

const hesapTurEtiketi = (tur) => (tur === 'KASA' ? t('finansZekasi.turKASA') : tur === 'BANKA' ? t('finansZekasi.turBANKA') : tur || '-')

const yonEtiketi = (yon) => (yon === 'GIRIS' ? t('finansZekasi.yonGIRIS') : yon === 'CIKIS' ? t('finansZekasi.yonCIKIS') : yon || '-')
const kesinlikEtiketi = (k) => {
  const harita = { KESIN: 'finansZekasi.kesinlikKESIN', TAHMINI: 'finansZekasi.kesinlikTAHMINI', PLAN: 'finansZekasi.kesinlikPLAN' }
  return harita[k] ? t(harita[k]) : k || '-'
}
const kaynakTipEtiketi = (tip) => {
  const harita = {
    SATIS_FATURA: 'finansZekasi.kaynakSATIS_FATURA',
    ALIS_FATURA: 'finansZekasi.kaynakALIS_FATURA',
    TAKSIT: 'finansZekasi.kaynakTAKSIT',
    CEK_SENET: 'finansZekasi.kaynakCEK_SENET',
    POS_VALOR: 'finansZekasi.kaynakPOS_VALOR',
    BUTCE: 'finansZekasi.kaynakBUTCE',
    NAKIT_PLAN: 'finansZekasi.kaynakNAKIT_PLAN'
  }
  return harita[tip] ? t(harita[tip]) : tip || '-'
}

const transferDurumEtiketi = (durum) => {
  const harita = {
    ONAY_BEKLIYOR: 'finansZekasi.transferDurumONAY_BEKLIYOR',
    ONAYLANDI: 'finansZekasi.transferDurumONAYLANDI',
    REDDEDILDI: 'finansZekasi.transferDurumREDDEDILDI',
    IPTAL: 'finansZekasi.transferDurumIPTAL'
  }
  return harita[durum] ? t(harita[durum]) : durum || '-'
}
const transferDurumSeverity = (durum) => ({ ONAY_BEKLIYOR: 'warning', ONAYLANDI: 'success', REDDEDILDI: 'danger', IPTAL: 'secondary' })[durum] || 'secondary'

const krediDurumEtiketi = (durum) => {
  const harita = {
    BEKLIYOR: 'finansZekasi.krediDurumBEKLIYOR',
    ONAYLANDI: 'finansZekasi.krediDurumONAYLANDI',
    REDDEDILDI: 'finansZekasi.krediDurumREDDEDILDI',
    LIMIT_YETERLI: 'finansZekasi.krediDurumLIMIT_YETERLI'
  }
  return harita[durum] ? t(harita[durum]) : durum || '-'
}
const krediDurumSeverity = (durum) => ({ BEKLIYOR: 'warning', ONAYLANDI: 'success', REDDEDILDI: 'danger', LIMIT_YETERLI: 'info' })[durum] || 'secondary'

const planTurEtiketi = (tur) => (tur === 'GELIR' ? t('finansZekasi.planTurGELIR') : tur === 'GIDER' ? t('finansZekasi.planTurGIDER') : tur || '-')
const planTekrarEtiketi = (tekrar) => {
  const harita = { TEK: 'finansZekasi.planTekrarTEK', AYLIK: 'finansZekasi.planTekrarAYLIK', HAFTALIK: 'finansZekasi.planTekrarHAFTALIK' }
  return harita[tekrar] ? t(harita[tekrar]) : tekrar || '-'
}

/* ---------- Sekmeler ---------- */
const aktifSekme = ref('ozet')
const sekmeler = computed(() => [
  { id: 'ozet', label: t('finansZekasi.sekmeOzet'), icon: 'pi pi-wallet' },
  { id: 'projeksiyon', label: t('finansZekasi.sekmeProjeksiyon'), icon: 'pi pi-chart-line' },
  { id: 'tahsilat', label: t('finansZekasi.sekmeTahsilat'), icon: 'pi pi-shield' },
  { id: 'transferler', label: t('finansZekasi.sekmeTransfer'), icon: 'pi pi-arrows-h' },
  { id: 'pos', label: t('finansZekasi.sekmePos'), icon: 'pi pi-credit-card' },
  { id: 'plan', label: t('finansZekasi.sekmePlan'), icon: 'pi pi-list-check' },
  { id: 'butce', label: t('finansZekasi.sekmeButce'), icon: 'pi pi-percentage' },
  { id: 'kredi', label: t('finansZekasi.sekmeKredi'), icon: 'pi pi-dollar' },
  { id: 'mutabakat', label: t('finansZekasi.sekmeMutabakat'), icon: 'pi pi-link' }
])
const sekmeSec = (id) => {
  aktifSekme.value = id
}
const sekmeKaydir = (yon) => {
  const liste = sekmeler.value
  const mevcut = liste.findIndex((s) => s.id === aktifSekme.value)
  const sonraki = (mevcut + yon + liste.length) % liste.length
  aktifSekme.value = liste[sonraki].id
  requestAnimationFrame(() => {
    document.getElementById(`fz-tab-${liste[sonraki].id}`)?.focus()
  })
}

/* ---------- Referans veriler ---------- */
const bankalar = ref([])
const cariler = ref([])
const posTerminalleri = ref([])
const bankaSecenekleri = computed(() => bankalar.value.map((b) => ({ label: b.ad || `#${b.id}`, value: b.id })))
const cariSecenekleri = computed(() => cariler.value.map((c) => ({ label: c.ad || c.cariAd || c.unvan || `#${c.id}`, value: c.id })))
const posSecenekleri = computed(() => posTerminalleri.value.map((p) => ({ label: p.ad || p.kod || `#${p.id}`, value: p.id })))
const bankaAdi = (id) => {
  if (!id) return '-'
  const bulunan = bankalar.value.find((b) => b.id === id)
  return bulunan?.ad || `#${id}`
}
const posAdi = (id) => {
  if (!id) return '-'
  const bulunan = posTerminalleri.value.find((p) => p.id === id)
  return bulunan?.ad || `#${id}`
}
const referanslariYukle = async () => {
  const [bankaR, cariR, posR] = await Promise.allSettled([
    bankaAPI.getAll({ size: 500 }),
    cariHesapAPI.getAll({ size: 500 }),
    posAPI.liste()
  ])
  if (bankaR.status === 'fulfilled') bankalar.value = unwrapList(bankaR.value)
  if (cariR.status === 'fulfilled') cariler.value = unwrapList(cariR.value)
  if (posR.status === 'fulfilled') posTerminalleri.value = unwrapList(posR.value)
}

/* ---------- Nakit pozisyon ---------- */
const pozisyon = ref(null)
const pozisyonYukleniyor = ref(false)
const pozisyonHata = ref('')
const pozisyonGun = ref(30)
const gunSecenekleri = [7, 30, 90]

const pozisyonYukle = async () => {
  pozisyonYukleniyor.value = true
  pozisyonHata.value = ''
  try {
    const r = await finansZekasiAPI.pozisyon({ gun: pozisyonGun.value })
    pozisyon.value = unwrap(r)
  } catch (err) {
    pozisyonHata.value = hataMesaji(err, 'finansZekasi.hataYukleme')
  } finally {
    pozisyonYukleniyor.value = false
  }
}
const pozisyonGunDegistir = (gun) => {
  if (pozisyonGun.value === gun) return
  pozisyonGun.value = gun
  pozisyonYukle()
}
const gunlukGrafik = computed(() => {
  const liste = pozisyon.value?.gunluk || []
  let enBuyuk = 0
  for (const g of liste) {
    const deger = Math.abs(Number(g.net) || 0)
    if (deger > enBuyuk) enBuyuk = deger
  }
  return liste.map((g) => {
    const net = Number(g.net) || 0
    const oran = enBuyuk > 0 ? Math.max(net === 0 ? 0 : 2, Math.round((Math.abs(net) / enBuyuk) * 100)) : 0
    return { tarih: g.tarih, net, oran }
  })
})

/* ---------- Projeksiyon ---------- */
const ozetProjeksiyon = ref(null)
const projeksiyon = ref(null)
const projeksiyonYukleniyor = ref(false)
const projeksiyonHata = ref('')
const projeksiyonGun = ref(30)
const projeksiyonSenaryo = ref('BAZ')
const senaryoSecenekleri = computed(() => [
  { label: t('finansZekasi.senaryoBAZ'), value: 'BAZ' },
  { label: t('finansZekasi.senaryoIYIMSER'), value: 'IYIMSER' },
  { label: t('finansZekasi.senaryoKOTUMSER'), value: 'KOTUMSER' }
])
const ozetProjeksiyonYukle = async () => {
  try {
    const r = await finansZekasiAPI.projeksiyon({ gun: 30, senaryo: 'BAZ' })
    ozetProjeksiyon.value = unwrap(r)
  } catch {
    ozetProjeksiyon.value = null
  }
}
const projeksiyonYukle = async () => {
  projeksiyonYukleniyor.value = true
  projeksiyonHata.value = ''
  try {
    const r = await finansZekasiAPI.projeksiyon({ gun: projeksiyonGun.value, senaryo: projeksiyonSenaryo.value })
    projeksiyon.value = unwrap(r)
  } catch (err) {
    projeksiyonHata.value = hataMesaji(err, 'finansZekasi.hataYukleme')
  } finally {
    projeksiyonYukleniyor.value = false
  }
}
const projeksiyonGunDegistir = (gun) => {
  if (projeksiyonGun.value === gun) return
  projeksiyonGun.value = gun
  projeksiyonYukle()
}
const kategoriToplamListesi = computed(() => {
  const ham = projeksiyon.value?.kategoriToplamlari
  if (!ham) return []
  if (Array.isArray(ham)) {
    return ham.map((k, i) => ({
      ad: k.kaynakTip || k.kategori || k.ad || `#${i + 1}`,
      tutar: k.tutar ?? k.toplam ?? 0
    }))
  }
  if (typeof ham === 'object') {
    return Object.entries(ham).map(([ad, tutar]) => ({ ad, tutar }))
  }
  return []
})

/* ---------- Risk ozeti & tahsilat skorlari ---------- */
const riskOzeti = ref(null)
const riskHata = ref('')
const riskOzetiYukle = async () => {
  riskHata.value = ''
  try {
    const r = await finansZekasiAPI.riskOzeti()
    riskOzeti.value = unwrap(r)
  } catch (err) {
    riskHata.value = hataMesaji(err, 'finansZekasi.hataYukleme')
  }
}
const yaslandirmaKovalari = ['VADESI_GECMEMIS', '1-30_GUN', '31-60_GUN', '61-90_GUN', '90+_GUN']
const yaslandirmaEtiketleri = {
  VADESI_GECMEMIS: 'finansZekasi.bantVADESI_GECMEMIS',
  '1-30_GUN': 'finansZekasi.bant1_30_GUN',
  '31-60_GUN': 'finansZekasi.bant31_60_GUN',
  '61-90_GUN': 'finansZekasi.bant61_90_GUN',
  '90+_GUN': 'finansZekasi.bant90_PLUS_GUN'
}
const yaslandirmaSatirlari = computed(() => {
  const tutarlar = riskOzeti.value?.yaslandirma || {}
  const adetler = riskOzeti.value?.yaslandirmaAdet || {}
  let enBuyuk = 0
  for (const kod of yaslandirmaKovalari) {
    const tutar = Math.abs(Number(tutarlar[kod]) || 0)
    if (tutar > enBuyuk) enBuyuk = tutar
  }
  return yaslandirmaKovalari.map((kod) => {
    const tutar = Number(tutarlar[kod]) || 0
    return {
      kod,
      etiket: t(yaslandirmaEtiketleri[kod]),
      tutar,
      adet: adetler[kod] ?? 0,
      oran: enBuyuk > 0 ? Math.max(tutar === 0 ? 0 : 2, Math.round((Math.abs(tutar) / enBuyuk) * 100)) : 0
    }
  })
})
const riskDagilimiSatirlari = computed(() => {
  const dagilim = riskOzeti.value?.riskDagilimi || {}
  const kodlar = ['DUSUK', 'ORTA', 'YUKSEK', 'KRITIK']
  let enBuyuk = 0
  for (const kod of kodlar) {
    const adet = Number(dagilim[kod]) || 0
    if (adet > enBuyuk) enBuyuk = adet
  }
  return kodlar.map((kod) => {
    const adet = Number(dagilim[kod]) || 0
    return {
      kod,
      adet,
      oran: enBuyuk > 0 ? Math.max(adet === 0 ? 0 : 2, Math.round((adet / enBuyuk) * 100)) : 0
    }
  })
})

const tahsilatSkorlari = ref([])
const skorlarYukleniyor = ref(false)
const skorlarHata = ref('')
const tahsilatSkorlariYukle = async () => {
  skorlarYukleniyor.value = true
  skorlarHata.value = ''
  try {
    const r = await finansZekasiAPI.tahsilatSkorlari()
    tahsilatSkorlari.value = unwrapList(r)
  } catch (err) {
    skorlarHata.value = hataMesaji(err, 'finansZekasi.hataYukleme')
  } finally {
    skorlarYukleniyor.value = false
  }
}
const seciliPerformans = ref(null)
const performansYukleniyor = ref(false)
const performansHata = ref('')
const performansYukle = async (cariId) => {
  if (!cariId) return
  performansYukleniyor.value = true
  performansHata.value = ''
  try {
    const r = await finansZekasiAPI.musteriPerformansi(cariId)
    seciliPerformans.value = unwrap(r)
  } catch (err) {
    performansHata.value = hataMesaji(err, 'finansZekasi.hataYukleme')
  } finally {
    performansYukleniyor.value = false
  }
}
const performansKapat = () => {
  seciliPerformans.value = null
  performansHata.value = ''
}

/* ---------- Banka transferleri ---------- */
const transferlerListe = ref([])
const transferYukleniyor = ref(false)
const transferHata = ref('')
const transferDurumFiltre = ref('')
const transferIslemId = ref(null)
const transferDurumFiltreSecenekleri = computed(() => [
  { label: t('finansZekasi.tumu'), value: '' },
  { label: t('finansZekasi.transferDurumONAY_BEKLIYOR'), value: 'ONAY_BEKLIYOR' },
  { label: t('finansZekasi.transferDurumONAYLANDI'), value: 'ONAYLANDI' },
  { label: t('finansZekasi.transferDurumREDDEDILDI'), value: 'REDDEDILDI' },
  { label: t('finansZekasi.transferDurumIPTAL'), value: 'IPTAL' }
])
const transferleriYukle = async () => {
  transferYukleniyor.value = true
  transferHata.value = ''
  try {
    const r = await finansZekasiAPI.transferler(transferDurumFiltre.value || undefined)
    transferlerListe.value = unwrapList(r)
  } catch (err) {
    transferHata.value = hataMesaji(err, 'finansZekasi.hataYukleme')
  } finally {
    transferYukleniyor.value = false
  }
}
const transferDialog = ref(false)
const transferKaydediliyor = ref(false)
const transferFormHata = ref('')
const bosTransferForm = () => ({
  kaynakBankaId: null,
  hedefBankaId: null,
  tutar: null,
  transferTarihi: new Date(),
  valorTarihi: new Date(),
  aciklama: ''
})
const transferForm = reactive(bosTransferForm())
const transferDialogAc = () => {
  Object.assign(transferForm, bosTransferForm())
  transferFormHata.value = ''
  transferDialog.value = true
}
const transferKaydet = async () => {
  transferFormHata.value = ''
  if (!transferForm.kaynakBankaId || !transferForm.hedefBankaId) {
    transferFormHata.value = t('finansZekasi.transferDogrulaBanka')
    return
  }
  if (transferForm.kaynakBankaId === transferForm.hedefBankaId) {
    transferFormHata.value = t('finansZekasi.transferDogrulaKaynakHedef')
    return
  }
  if (!(Number(transferForm.tutar) > 0)) {
    transferFormHata.value = t('finansZekasi.transferDogrulaTutar')
    return
  }
  transferKaydediliyor.value = true
  try {
    await finansZekasiAPI.transferOlustur({
      kaynakBankaId: transferForm.kaynakBankaId,
      hedefBankaId: transferForm.hedefBankaId,
      tutar: Number(transferForm.tutar),
      transferTarihi: tarihMetni(transferForm.transferTarihi),
      valorTarihi: tarihMetni(transferForm.valorTarihi),
      aciklama: transferForm.aciklama?.trim() || null
    })
    toastBildirim.basarili(t('finansZekasi.transferOlusturuldu'))
    transferDialog.value = false
    await transferleriYukle()
  } catch (err) {
    const mesaj = hataMesaji(err, 'finansZekasi.islemBasarisiz')
    transferFormHata.value = mesaj
    toastBildirim.hata(mesaj)
  } finally {
    transferKaydediliyor.value = false
  }
}
const transferOnayla = async (tr) => {
  if (!tr?.id) return
  transferIslemId.value = tr.id
  try {
    await finansZekasiAPI.transferKarar(tr.id, { onay: true, gerekce: '' })
    toastBildirim.basarili(t('finansZekasi.transferOnaylandi'))
    await transferleriYukle()
  } catch (err) {
    toastBildirim.hata(hataMesaji(err, 'finansZekasi.islemBasarisiz'))
  } finally {
    transferIslemId.value = null
  }
}
const transferIptalEt = async (tr) => {
  if (!tr?.id) return
  transferIslemId.value = tr.id
  try {
    await finansZekasiAPI.transferIptal(tr.id)
    toastBildirim.basarili(t('finansZekasi.transferIptalEdildi'))
    await transferleriYukle()
  } catch (err) {
    toastBildirim.hata(hataMesaji(err, 'finansZekasi.islemBasarisiz'))
  } finally {
    transferIslemId.value = null
  }
}

/* ---------- Ortak red dialogu (transfer + kredi) ---------- */
const redDialog = reactive({ visible: false, tur: null, id: null, gerekce: '', hata: '', gonderiliyor: false })
const redDialogAc = (tur, id) => {
  redDialog.tur = tur
  redDialog.id = id
  redDialog.gerekce = ''
  redDialog.hata = ''
  redDialog.gonderiliyor = false
  redDialog.visible = true
}
const redOnayla = async () => {
  if (!redDialog.gerekce.trim()) {
    redDialog.hata = t('finansZekasi.redGerekceZorunlu')
    return
  }
  redDialog.gonderiliyor = true
  redDialog.hata = ''
  try {
    if (redDialog.tur === 'transfer') {
      await finansZekasiAPI.transferKarar(redDialog.id, { onay: false, gerekce: redDialog.gerekce.trim() })
      toastBildirim.basarili(t('finansZekasi.transferReddedildi'))
      await transferleriYukle()
    } else if (redDialog.tur === 'kredi') {
      await finansZekasiAPI.krediIstegiKarar(redDialog.id, { onay: false, gerekce: redDialog.gerekce.trim() })
      toastBildirim.basarili(t('finansZekasi.krediTalepReddedildi'))
      await krediIstekleriYukle()
    }
    redDialog.visible = false
  } catch (err) {
    const mesaj = hataMesaji(err, 'finansZekasi.islemBasarisiz')
    redDialog.hata = mesaj
    toastBildirim.hata(mesaj)
  } finally {
    redDialog.gonderiliyor = false
  }
}

/* ---------- POS komisyon kurallari ---------- */
const posKurallariListe = ref([])
const posKurallariYukleniyor = ref(false)
const posKurallariHata = ref('')
const posKurallariYukle = async () => {
  posKurallariYukleniyor.value = true
  posKurallariHata.value = ''
  try {
    const r = await finansZekasiAPI.posKurallari()
    posKurallariListe.value = unwrapList(r)
  } catch (err) {
    posKurallariHata.value = hataMesaji(err, 'finansZekasi.hataYukleme')
  } finally {
    posKurallariYukleniyor.value = false
  }
}
const posKuralDialog = ref(false)
const posKuralKaydediliyor = ref(false)
const posKuralFormHata = ref('')
const bosPosKuralForm = () => ({
  posId: null,
  bankaId: null,
  kartMarka: '',
  taksitSayisi: 1,
  komisyonOrani: 0,
  sabitUcret: 0,
  valorGunu: 1,
  oncelik: 1,
  aktif: true,
  aciklama: ''
})
const posKuralForm = reactive(bosPosKuralForm())
const posKuralDialogAc = () => {
  Object.assign(posKuralForm, bosPosKuralForm())
  posKuralFormHata.value = ''
  posKuralDialog.value = true
}
const posKuraliKaydet = async () => {
  posKuralFormHata.value = ''
  if (!posKuralForm.kartMarka?.trim() && !posKuralForm.posId && !posKuralForm.bankaId) {
    posKuralFormHata.value = t('finansZekasi.posKuralDogrula')
    return
  }
  posKuralKaydediliyor.value = true
  try {
    await finansZekasiAPI.posKuraliKaydet({
      posId: posKuralForm.posId || null,
      bankaId: posKuralForm.bankaId || null,
      kartMarka: posKuralForm.kartMarka?.trim() || null,
      taksitSayisi: Number(posKuralForm.taksitSayisi) || 1,
      komisyonOrani: Number(posKuralForm.komisyonOrani) || 0,
      sabitUcret: Number(posKuralForm.sabitUcret) || 0,
      valorGunu: Number(posKuralForm.valorGunu) || 0,
      oncelik: Number(posKuralForm.oncelik) || 1,
      aktif: !!posKuralForm.aktif,
      aciklama: posKuralForm.aciklama?.trim() || null
    })
    toastBildirim.basarili(t('finansZekasi.posKuralKaydedildi'))
    posKuralDialog.value = false
    await posKurallariYukle()
  } catch (err) {
    const mesaj = hataMesaji(err, 'finansZekasi.kaydetHatasi')
    posKuralFormHata.value = mesaj
    toastBildirim.hata(mesaj)
  } finally {
    posKuralKaydediliyor.value = false
  }
}
const posKuraliSil = async (k) => {
  if (!k?.id) return
  try {
    await finansZekasiAPI.posKuraliSil(k.id)
    toastBildirim.basarili(t('finansZekasi.posKuralSilindi'))
    await posKurallariYukle()
  } catch (err) {
    toastBildirim.hata(hataMesaji(err, 'finansZekasi.silmeHatasi'))
  }
}

const komisyonForm = reactive({ tutar: null, posId: null, bankaId: null, kartMarka: '', taksitSayisi: 1 })
const komisyonSonuc = ref(null)
const komisyonHesaplaniyor = ref(false)
const komisyonFormHata = ref('')
const komisyonHesapla = async () => {
  komisyonFormHata.value = ''
  if (!(Number(komisyonForm.tutar) > 0)) {
    komisyonFormHata.value = t('finansZekasi.komisyonDogrulaTutar')
    return
  }
  komisyonHesaplaniyor.value = true
  try {
    const r = await finansZekasiAPI.posKomisyonHesapla({
      tutar: Number(komisyonForm.tutar),
      posId: komisyonForm.posId || null,
      bankaId: komisyonForm.bankaId || null,
      kartMarka: komisyonForm.kartMarka?.trim() || null,
      taksitSayisi: Number(komisyonForm.taksitSayisi) || 1
    })
    komisyonSonuc.value = unwrap(r)
  } catch (err) {
    toastBildirim.hata(hataMesaji(err, 'finansZekasi.islemBasarisiz'))
    komisyonFormHata.value = hataMesaji(err, 'finansZekasi.islemBasarisiz')
  } finally {
    komisyonHesaplaniyor.value = false
  }
}

/* ---------- Nakit plan kalemleri ---------- */
const planKalemleriListe = ref([])
const planYukleniyor = ref(false)
const planHata = ref('')
const planKaydediliyor = ref(false)
const planFormHata = ref('')
const bosPlanForm = () => ({
  tur: 'GIDER',
  kategori: '',
  aciklama: '',
  tutar: null,
  tarih: new Date(),
  tekrar: 'TEK',
  aktif: true
})
const planForm = reactive(bosPlanForm())
const planTurSecenekleri = computed(() => [
  { label: t('finansZekasi.planTurGELIR'), value: 'GELIR' },
  { label: t('finansZekasi.planTurGIDER'), value: 'GIDER' }
])
const planTekrarSecenekleri = computed(() => [
  { label: t('finansZekasi.planTekrarTEK'), value: 'TEK' },
  { label: t('finansZekasi.planTekrarAYLIK'), value: 'AYLIK' },
  { label: t('finansZekasi.planTekrarHAFTALIK'), value: 'HAFTALIK' }
])
const planKalemleriYukle = async () => {
  planYukleniyor.value = true
  planHata.value = ''
  try {
    const r = await finansZekasiAPI.planKalemleri()
    planKalemleriListe.value = unwrapList(r)
  } catch (err) {
    planHata.value = hataMesaji(err, 'finansZekasi.hataYukleme')
  } finally {
    planYukleniyor.value = false
  }
}
const planKaydet = async () => {
  planFormHata.value = ''
  if (!planForm.tur || !(Number(planForm.tutar) > 0) || !planForm.aciklama?.trim()) {
    planFormHata.value = t('finansZekasi.planDogrula')
    return
  }
  planKaydediliyor.value = true
  try {
    await finansZekasiAPI.planKalemiKaydet({
      tur: planForm.tur,
      kategori: planForm.kategori?.trim() || null,
      aciklama: planForm.aciklama.trim(),
      tutar: Number(planForm.tutar),
      tarih: tarihMetni(planForm.tarih),
      tekrar: planForm.tekrar,
      aktif: !!planForm.aktif
    })
    toastBildirim.basarili(t('finansZekasi.planKaydedildi'))
    Object.assign(planForm, bosPlanForm())
    await planKalemleriYukle()
  } catch (err) {
    const mesaj = hataMesaji(err, 'finansZekasi.kaydetHatasi')
    planFormHata.value = mesaj
    toastBildirim.hata(mesaj)
  } finally {
    planKaydediliyor.value = false
  }
}
const planKalemiSil = async (k) => {
  if (!k?.id) return
  try {
    await finansZekasiAPI.planKalemiSil(k.id)
    toastBildirim.basarili(t('finansZekasi.planSilindi'))
    await planKalemleriYukle()
  } catch (err) {
    toastBildirim.hata(hataMesaji(err, 'finansZekasi.silmeHatasi'))
  }
}

/* ---------- Butce karsilastirma ---------- */
const bugunYil = new Date().getFullYear()
const butceYil = ref(bugunYil)
const butceAy = ref(new Date().getMonth() + 1)
const butce = ref(null)
const butceYukleniyor = ref(false)
const butceHata = ref('')
const yilSecenekleri = computed(() => {
  const yillar = []
  for (let y = bugunYil - 2; y <= bugunYil + 1; y += 1) yillar.push({ label: String(y), value: y })
  return yillar
})
const aySecenekleri = computed(() => {
  const bicim = new Intl.DateTimeFormat(yerelKod(), { month: 'long' })
  return Array.from({ length: 12 }, (_, i) => ({
    label: bicim.format(new Date(2024, i, 1)),
    value: i + 1
  }))
})
// Backend sozlesmesindeki Turkce karakterli yuzde anahtarlari (kaynak kodda
// literal Turkce karakter kullanmamak icin unicode kacisi ile kurulur).
const BUTCE_GELIR_YUZDE_ANAHTARI = 'gelirGer\u00e7ekle\u015fmeYuzde'
const BUTCE_GIDER_YUZDE_ANAHTARI = 'giderGer\u00e7ekle\u015fmeYuzde'
const butceYuzde = (kayit, yon) => {
  if (!kayit) return null
  if (yon === 'gelir') return kayit[BUTCE_GELIR_YUZDE_ANAHTARI] ?? kayit.gelirGerceklesmeYuzde ?? null
  return kayit[BUTCE_GIDER_YUZDE_ANAHTARI] ?? kayit.giderGerceklesmeYuzde ?? null
}
const butceYukle = async () => {
  butceYukleniyor.value = true
  butceHata.value = ''
  try {
    const r = await finansZekasiAPI.butceKarsilastirma({ yil: butceYil.value, ay: butceAy.value })
    butce.value = unwrap(r)
  } catch (err) {
    butceHata.value = hataMesaji(err, 'finansZekasi.hataYukleme')
  } finally {
    butceYukleniyor.value = false
  }
}

/* ---------- Kredi limiti ---------- */
const krediCariId = ref(null)
const krediDurum = ref(null)
const krediDurumYukleniyor = ref(false)
const krediDurumHata = ref('')
const krediDurumuYukle = async () => {
  krediDurumHata.value = ''
  if (!krediCariId.value) {
    krediDurumHata.value = t('finansZekasi.krediSecCari')
    return
  }
  krediDurumYukleniyor.value = true
  try {
    const r = await finansZekasiAPI.krediDurumu(krediCariId.value)
    krediDurum.value = unwrap(r)
  } catch (err) {
    krediDurumHata.value = hataMesaji(err, 'finansZekasi.hataYukleme')
  } finally {
    krediDurumYukleniyor.value = false
  }
}
const krediIstekleriListe = ref([])
const krediIstekleriYukleniyor = ref(false)
const krediIstekleriHata = ref('')
const krediDurumFiltre = ref('BEKLIYOR')
const krediIslemId = ref(null)
const krediDurumSecenekleri = computed(() => [
  { label: t('finansZekasi.krediDurumBEKLIYOR'), value: 'BEKLIYOR' },
  { label: t('finansZekasi.krediDurumONAYLANDI'), value: 'ONAYLANDI' },
  { label: t('finansZekasi.krediDurumREDDEDILDI'), value: 'REDDEDILDI' },
  { label: t('finansZekasi.krediDurumLIMIT_YETERLI'), value: 'LIMIT_YETERLI' }
])
const krediIstekleriYukle = async () => {
  krediIstekleriYukleniyor.value = true
  krediIstekleriHata.value = ''
  try {
    const r = await finansZekasiAPI.krediIstekleri(krediDurumFiltre.value || undefined)
    krediIstekleriListe.value = unwrapList(r)
  } catch (err) {
    krediIstekleriHata.value = hataMesaji(err, 'finansZekasi.hataYukleme')
  } finally {
    krediIstekleriYukleniyor.value = false
  }
}
const krediOnayla = async (k) => {
  if (!k?.id) return
  krediIslemId.value = k.id
  try {
    await finansZekasiAPI.krediIstegiKarar(k.id, { onay: true, gerekce: '' })
    toastBildirim.basarili(t('finansZekasi.krediTalepOnaylandi'))
    await krediIstekleriYukle()
    if (krediCariId.value === k.cariId) await krediDurumuYukle()
  } catch (err) {
    toastBildirim.hata(hataMesaji(err, 'finansZekasi.islemBasarisiz'))
  } finally {
    krediIslemId.value = null
  }
}
const krediTalepDialog = ref(false)
const krediTalepKaydediliyor = ref(false)
const krediTalepFormHata = ref('')
const bosKrediTalepForm = () => ({ cariId: null, tutar: null, islemTur: 'FATURA', gerekce: '' })
const krediTalepForm = reactive(bosKrediTalepForm())
const krediTalepDialogAc = () => {
  Object.assign(krediTalepForm, bosKrediTalepForm())
  krediTalepFormHata.value = ''
  krediTalepDialog.value = true
}
const krediTalepOlustur = async () => {
  krediTalepFormHata.value = ''
  if (!krediTalepForm.cariId || !(Number(krediTalepForm.tutar) > 0)) {
    krediTalepFormHata.value = t('finansZekasi.krediTalepDogrula')
    return
  }
  krediTalepKaydediliyor.value = true
  try {
    const r = await finansZekasiAPI.krediIstegiOlustur({
      cariId: krediTalepForm.cariId,
      tutar: Number(krediTalepForm.tutar),
      islemTur: krediTalepForm.islemTur?.trim() || 'FATURA',
      gerekce: krediTalepForm.gerekce?.trim() || null
    })
    const sonuc = unwrap(r)
    if (sonuc?.durum === 'LIMIT_YETERLI') {
      toastBildirim.bilgi(t('finansZekasi.krediLimitYeterli'))
    } else {
      toastBildirim.basarili(t('finansZekasi.krediTalepOlusturuldu'))
    }
    krediTalepDialog.value = false
    await krediIstekleriYukle()
  } catch (err) {
    const mesaj = hataMesaji(err, 'finansZekasi.kaydetHatasi')
    krediTalepFormHata.value = mesaj
    toastBildirim.hata(mesaj)
  } finally {
    krediTalepKaydediliyor.value = false
  }
}

/* ---------- Mutabakat ozeti ---------- */
const mutabakatBankaId = ref(null)
const mutabakat = ref(null)
const mutabakatYukleniyor = ref(false)
const mutabakatHata = ref('')
const mutabakatYukle = async () => {
  mutabakatHata.value = ''
  if (!mutabakatBankaId.value) return
  mutabakatYukleniyor.value = true
  try {
    const r = await finansZekasiAPI.mutabakatOzeti(mutabakatBankaId.value)
    mutabakat.value = unwrap(r)
  } catch (err) {
    mutabakatHata.value = hataMesaji(err, 'finansZekasi.hataYukleme')
  } finally {
    mutabakatYukleniyor.value = false
  }
}
const mutabakatBankaDegisti = () => {
  mutabakat.value = null
  mutabakatYukle()
}

/* ---------- Sekme yukleme & genel yenileme ---------- */
const sekmeVerisiYukle = (id) => {
  switch (id) {
    case 'projeksiyon':
      projeksiyonYukle()
      break
    case 'tahsilat':
      riskOzetiYukle()
      tahsilatSkorlariYukle()
      break
    case 'transferler':
      transferleriYukle()
      break
    case 'pos':
      posKurallariYukle()
      break
    case 'plan':
      planKalemleriYukle()
      break
    case 'butce':
      butceYukle()
      break
    case 'kredi':
      krediIstekleriYukle()
      break
    case 'mutabakat':
      if (mutabakatBankaId.value) mutabakatYukle()
      break
    default:
      if (!pozisyon.value) pozisyonYukle()
  }
}
watch(aktifSekme, (yeni) => {
  sekmeVerisiYukle(yeni)
})

const genelYukleniyor = ref(false)
const tumunuYenile = async () => {
  genelYukleniyor.value = true
  try {
    await Promise.allSettled([
      pozisyonYukle(),
      ozetProjeksiyonYukle(),
      riskOzetiYukle(),
      referanslariYukle(),
      Promise.resolve(sekmeVerisiYukle(aktifSekme.value))
    ])
  } finally {
    genelYukleniyor.value = false
  }
}

onMounted(() => {
  pozisyonYukle()
  ozetProjeksiyonYukle()
  riskOzetiYukle()
  referanslariYukle()
})
</script>

<style scoped>
.fz-sayfa {
  display: flex;
  flex-direction: column;
  gap: var(--space-6);
  min-width: 0;
  max-width: 100%;
  padding: 0;
}
.fz-kpi-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(170px, 1fr));
  gap: var(--space-4);
  min-width: 0;
}
.fz-kpi-grid--alt {
  grid-template-columns: repeat(auto-fit, minmax(160px, 1fr));
}
.fz-kpi-metin {
  font-size: var(--font-xl);
  font-weight: var(--weight-bold);
  font-variant-numeric: tabular-nums;
  overflow-wrap: anywhere;
}
.fz-alt-not {
  margin: 0;
  font-size: var(--font-sm);
  color: var(--text-muted);
  line-height: 1.5;
}
.fz-sekmeler {
  display: flex;
  align-items: stretch;
  gap: var(--space-1);
  border-bottom: 1px solid var(--border);
  overflow-x: auto;
  scrollbar-width: thin;
  -webkit-overflow-scrolling: touch;
  min-width: 0;
}
.fz-sekme {
  appearance: none;
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  min-height: var(--dokunma-hedef);
  padding: var(--space-2) var(--space-4);
  border: 0;
  border-bottom: 2px solid transparent;
  background: transparent;
  color: var(--text-secondary);
  font-family: inherit;
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  white-space: nowrap;
  cursor: pointer;
  transition: color var(--dur-fast) var(--ease-out), border-color var(--dur-fast) var(--ease-out);
}
.fz-sekme:hover {
  color: var(--text-primary);
}
.fz-sekme:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: -2px;
}
.fz-sekme--aktif {
  color: var(--accent-text);
  border-bottom-color: var(--accent);
}
.fz-panel {
  min-width: 0;
}
.fz-icerik {
  display: flex;
  flex-direction: column;
  gap: var(--space-5);
  min-width: 0;
}
.fz-bolum-ust {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: var(--space-4);
  flex-wrap: wrap;
  min-width: 0;
}
.fz-bolum-ust--alt {
  margin-top: var(--space-4);
  align-items: center;
}
.fz-bolum-baslik {
  margin: 0;
  font-size: var(--font-xl);
  font-weight: var(--weight-bold);
  letter-spacing: -0.02em;
  color: var(--text-primary);
}
.fz-bolum-aciklama {
  margin: var(--space-1) 0 0;
  font-size: var(--font-sm);
  color: var(--text-muted);
  line-height: 1.5;
  max-width: 70ch;
}
.fz-alt-baslik {
  margin: var(--space-2) 0 0;
  font-size: var(--font-lg);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
}
.fz-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
  padding: var(--space-5);
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
  min-width: 0;
}
.fz-kart-baslik {
  margin: 0;
  font-size: var(--font-lg);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
}
.fz-arac-satir {
  display: flex;
  align-items: flex-end;
  gap: var(--space-3);
  flex-wrap: wrap;
  min-width: 0;
}
.fz-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  min-width: 0;
  flex: 1 1 220px;
}
.fz-alan--dar {
  flex: 0 1 190px;
  min-width: 150px;
}
.fz-alan--genis {
  flex: 1 1 280px;
}
.fz-alan--aksiyon {
  flex: 0 0 auto;
  justify-content: flex-end;
}
.fz-alan label,
.fz-form-alan label {
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
  letter-spacing: 0.02em;
}
.fz-btn-grup {
  display: inline-flex;
  gap: var(--space-2);
  flex-wrap: wrap;
}
.fz-iki-kolon {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(280px, 1fr));
  gap: var(--space-5);
  min-width: 0;
}
.fz-dagilim-liste {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}
.fz-dagilim-satir {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  min-width: 0;
}
.fz-dagilim-ust {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-2);
  flex-wrap: wrap;
  font-size: var(--font-md);
  color: var(--text-primary);
}
.fz-dagilim-ray {
  height: var(--space-3);
  border-radius: var(--radius-pill);
  background: var(--bg-muted);
  overflow: hidden;
}
.fz-dagilim-cubuk {
  display: block;
  height: 100%;
  border-radius: var(--radius-pill);
  background: var(--accent);
  transition: width var(--dur-slow) var(--ease-out);
}
.fz-tablo-kapsam {
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-card);
  overflow-x: auto;
  min-width: 0;
  max-width: 100%;
  -webkit-overflow-scrolling: touch;
}
.fz-tablo-kaydir {
  max-height: 440px;
  overflow-y: auto;
}
.fz-tablo {
  width: 100%;
  min-width: 640px;
  border-collapse: collapse;
  font-size: var(--font-md);
  color: var(--text-primary);
}
.fz-tablo th,
.fz-tablo td {
  padding: var(--space-3) var(--space-4);
  border-bottom: 1px solid var(--border);
  text-align: left;
  vertical-align: middle;
  white-space: nowrap;
}
.fz-tablo th {
  position: sticky;
  top: 0;
  z-index: 1;
  background: var(--bg-muted);
  color: var(--text-secondary);
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  letter-spacing: 0.02em;
}
.fz-tablo tbody tr:last-child td {
  border-bottom: 0;
}
.fz-tablo tbody tr:hover {
  background: var(--surface-row-hover);
}
.fz-sayi {
  text-align: right;
  font-variant-numeric: tabular-nums;
}
.fz-pos {
  color: var(--success-text);
}
.fz-neg {
  color: var(--danger-text);
}
.fz-hucre-alt {
  display: block;
  margin-top: var(--space-1);
  font-size: var(--font-xs);
  color: var(--text-muted);
  white-space: normal;
  overflow-wrap: anywhere;
}
.fz-islem-hucre {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
}
.fz-link {
  appearance: none;
  border: 0;
  padding: 0;
  background: transparent;
  color: var(--accent-text);
  font-family: inherit;
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  text-align: left;
  cursor: pointer;
  text-decoration: underline;
  text-decoration-color: transparent;
  overflow-wrap: anywhere;
}
.fz-link:hover {
  text-decoration-color: currentColor;
}
.fz-link:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
  border-radius: var(--radius-xs);
}
.fz-grafik {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  padding: var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-card);
  max-height: 320px;
  overflow-y: auto;
}
.fz-grafik-satir {
  display: grid;
  grid-template-columns: 56px minmax(0, 1fr) 120px;
  align-items: center;
  gap: var(--space-3);
  min-width: 0;
}
.fz-grafik-tarih {
  font-size: var(--font-xs);
  color: var(--text-muted);
  font-variant-numeric: tabular-nums;
}
.fz-grafik-ray {
  display: block;
  height: var(--space-3);
  border-radius: var(--radius-pill);
  background: var(--bg-muted);
  overflow: hidden;
}
.fz-grafik-cubuk {
  display: block;
  height: 100%;
  border-radius: var(--radius-pill);
  transition: width var(--dur-slow) var(--ease-out);
}
.fz-grafik-cubuk--poz {
  background: var(--success);
}
.fz-grafik-cubuk--neg {
  background: var(--danger);
}
.fz-grafik-deger {
  font-size: var(--font-xs);
  text-align: right;
  overflow-wrap: anywhere;
}
.fz-metrik-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(160px, 1fr));
  gap: var(--space-4);
  min-width: 0;
}
.fz-metrik-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  padding: var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-muted);
  min-width: 0;
}
.fz-metrik-etiket {
  font-size: var(--font-xs);
  color: var(--text-muted);
  overflow-wrap: anywhere;
}
.fz-metrik-deger {
  font-size: var(--font-lg);
  font-weight: var(--weight-bold);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.fz-hata-serit,
.fz-bilgi-kutu {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-wrap: wrap;
  margin: 0;
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-muted);
  color: var(--text-secondary);
  font-size: var(--font-sm);
}
.fz-hata-serit {
  border-color: var(--danger-border);
  background: var(--danger-soft);
  color: var(--danger-text);
}
.fz-uyari-metin {
  margin: 0;
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--warning-border);
  border-radius: var(--radius-md);
  background: var(--warning-soft);
  color: var(--warning-on-soft);
  font-size: var(--font-sm);
}
.fz-iskelet {
  display: grid;
  grid-template-columns: 1fr;
  gap: var(--space-3);
}
.fz-form {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}
.fz-form-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
  gap: var(--space-4);
  align-items: end;
}
.fz-form-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  min-width: 0;
}
.fz-form-alan--genis {
  grid-column: 1 / -1;
}
.fz-form-alan--onay {
  align-items: flex-start;
}
.fz-form-alan--aksiyon {
  justify-content: flex-end;
}
.fz-form-aksiyon {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.fz-form-hata {
  margin: 0;
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--danger-border);
  border-radius: var(--radius-md);
  background: var(--danger-soft);
  color: var(--danger-text);
  font-size: var(--font-sm);
  line-height: 1.5;
}
.fz-komisyon-sonuc {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
  padding-top: var(--space-4);
  border-top: 1px solid var(--border);
}
.fz-performans {
  margin-top: var(--space-2);
}
@media (max-width: 600px) {
  .fz-grafik-satir {
    grid-template-columns: 48px minmax(0, 1fr) 92px;
    gap: var(--space-2);
  }
  .fz-bolum-ust {
    align-items: flex-start;
  }
  .fz-btn-grup {
    width: 100%;
  }
  .fz-btn-grup :deep(button) {
    flex: 1 1 auto;
    justify-content: center;
  }
  .fz-form-aksiyon {
    flex-direction: column-reverse;
    align-items: stretch;
  }
  .fz-form-aksiyon :deep(button) {
    width: 100%;
  }
}
@media (prefers-reduced-motion: reduce) {
  .fz-sekme,
  .fz-dagilim-cubuk,
  .fz-grafik-cubuk {
    transition: none;
  }
}
</style>
