<template>
  <div class="anomaliler-page">
    <PageHeader
      :title="t('anomaliler.title')"
      :subtitle="t('anomaliler.subtitle')"
      icon="pi pi-inbox"
    >
      <template #actions>
        <Button
          :label="t('anomaliler.yenidenTara')"
          icon="pi pi-refresh"
          size="small"
          class="anomali-yeniden-tara"
          :loading="yukleniyor"
          data-test="anomali-yeniden-tara"
          @click="verileriYenile"
        />
        <Button
          :label="t('anomaliler.excel')"
          icon="pi pi-file-excel"
          outlined
          size="small"
          class="anomali-ikon-buton"
          :aria-label="t('anomaliler.excel')"
          :title="t('anomaliler.excel')"
          :loading="excelYukleniyor"
          data-test="anomali-excel"
          @click="excelIndir"
        />
        <Button
          :label="t('anomaliler.istisnaMerkezi')"
          icon="pi pi-exclamation-triangle"
          outlined
          size="small"
          :aria-label="t('anomaliler.istisnaMerkezi')"
          :title="t('anomaliler.istisnaMerkezi')"
          data-test="anomali-istisna-merkezi"
          @click="router.push('/istisnalar')"
        />
        <Button
          v-if="isAdmin"
          :label="t('anomaliler.kuralAyarlari')"
          icon="pi pi-cog"
          text
          size="small"
          class="anomali-ikon-buton"
          :aria-label="t('anomaliler.kuralAyarlari')"
          :title="t('anomaliler.kuralAyarlari')"
          data-test="anomali-kural-ayarlari"
          @click="kuralDialogAcik = true"
        />
      </template>
    </PageHeader>

    <p
      id="anomali-ozet-ipucu"
      class="sr-only"
    >
      {{ t('anomaliler.ozetGenelIpucu') }}
    </p>

    <section
      v-if="ozetVerisi.toplam > 0"
      class="anomali-ozet"
      :aria-label="t('anomaliler.ozetBaslik')"
    >
      <button
        v-for="c in ozetCipleri"
        :key="c.deger"
        type="button"
        class="anomali-ozet-cip"
        :class="[`anomali-ozet-cip--${c.sinif}`, { 'anomali-ozet-cip--aktif': cipAktif(c.deger) }]"
        :aria-pressed="cipAktif(c.deger) ? 'true' : 'false'"
        aria-describedby="anomali-ozet-ipucu"
        :title="t('anomaliler.ozetGenelIpucu')"
        :data-test="`anomali-cip-${c.deger}`"
        @click="cipTikla(c.deger)"
      >
        <i
          :class="c.ikon"
          aria-hidden="true"
        />
        <span class="anomali-ozet-etiket">{{ c.ad }}</span>
        <strong class="anomali-ozet-deger">{{ c.sayi }}</strong>
      </button>
    </section>

    <div
      v-if="!ilkHata"
      class="anomali-filtreler"
    >
      <IconField class="anomali-arama">
        <InputIcon class="pi pi-search" />
        <InputText
          v-model="filtreQ"
          :placeholder="t('anomaliler.aramaPlaceholder')"
          :aria-label="t('anomaliler.aramaPlaceholder')"
          data-test="anomali-arama"
        />
      </IconField>
      <label class="anomali-filtre-grup">
        <span class="anomali-filtre-etiket">{{ t('anomaliler.filtreDurum') }}</span>
        <Dropdown
          v-model="filtreDurum"
          :options="durumSecenekleri"
          option-label="ad"
          option-value="deger"
          class="anomali-filtre-secim"
          :aria-label="t('anomaliler.filtreDurum')"
          data-test="anomali-filtre-durum"
        />
      </label>
      <label class="anomali-filtre-grup">
        <span class="anomali-filtre-etiket">{{ t('anomaliler.filtreSeviye') }}</span>
        <Dropdown
          v-model="filtreSeviye"
          :options="seviyeSecenekleri"
          option-label="ad"
          option-value="deger"
          class="anomali-filtre-secim"
          :aria-label="t('anomaliler.filtreSeviye')"
          data-test="anomali-filtre-seviye"
        />
      </label>
      <label class="anomali-filtre-grup anomali-filtre-grup--tur">
        <span class="anomali-filtre-etiket">{{ t('anomaliler.filtreTur') }}</span>
        <Dropdown
          v-model="filtreTur"
          :options="turSecenekleri"
          option-label="ad"
          option-value="deger"
          class="anomali-filtre-secim"
          :aria-label="t('anomaliler.filtreTur')"
          data-test="anomali-filtre-tur"
        />
      </label>
      <label class="anomali-filtre-grup anomali-filtre-grup--sorumlu">
        <span class="anomali-filtre-etiket">{{ t('anomaliler.filtreSorumlu') }}</span>
        <Dropdown
          v-model="filtreSorumlu"
          :options="sorumluSecenekleri"
          option-label="ad"
          option-value="deger"
          class="anomali-filtre-secim"
          :aria-label="t('anomaliler.filtreSorumlu')"
          data-test="anomali-filtre-sorumlu"
        />
      </label>
      <label class="anomali-gizle">
        <Checkbox
          v-model="gizlenenleriGoster"
          binary
          input-id="anomali-gizlenenleri-goster"
        />
        <span>{{ t('anomaliler.yokSayilanlariGoster') }}</span>
      </label>
      <Button
        v-if="filtreAktif"
        :label="t('anomaliler.temizle')"
        icon="pi pi-filter-slash"
        text
        size="small"
        class="anomali-filtre-temizle"
        data-test="anomali-filtre-temizle"
        @click="filtreTemizle"
      />
    </div>

    <div
      v-if="ilkHata"
      class="anomali-hata"
      role="alert"
      data-test="anomali-hata"
    >
      <i
        class="pi pi-exclamation-triangle anomali-hata-ikon"
        aria-hidden="true"
      />
      <div class="anomali-hata-metin">
        <h2 class="anomali-hata-baslik">
          {{ hataTipi === 'yetki' ? t('anomaliler.yetkiBaslik') : t('anomaliler.hataBaslik') }}
        </h2>
        <p>{{ hata }}</p>
      </div>
      <Button
        v-if="hataTipi !== 'yetki'"
        :label="t('common.tekrarDene')"
        icon="pi pi-refresh"
        outlined
        size="small"
        @click="verileriYenile"
      />
    </div>

    <template v-else>
      <div
        v-if="hata"
        class="anomali-hata anomali-hata--satir"
        role="alert"
        data-test="anomali-hata-satir"
      >
        <i
          class="pi pi-exclamation-triangle anomali-hata-ikon"
          aria-hidden="true"
        />
        <p>{{ hata }}</p>
        <Button
          :label="t('common.tekrarDene')"
          text
          size="small"
          @click="verileriYenile"
        />
      </div>

      <div
        v-if="secimSayisi > 0 && gorunum === 'tekil'"
        class="anomali-toplu-bar"
        role="region"
        :aria-label="t('anomaliler.topluAksiyonlar')"
        data-test="anomali-toplu-bar"
      >
        <span
          class="anomali-toplu-sayi"
          aria-live="polite"
        >{{ t('anomaliler.seciliSayisi', { n: secimSayisi }) }}<span class="anomali-toplu-kapsam"> · {{ t('anomaliler.buSayfa') }}</span></span>
        <Button
          :label="t('anomaliler.secimiTemizle')"
          icon="pi pi-times"
          text
          size="small"
          class="anomali-toplu-temizle"
          data-test="anomali-toplu-temizle"
          @click="secimiTemizle"
        />
        <div class="anomali-toplu-aksiyonlar">
          <Button
            :label="t('anomaliler.incelendi')"
            icon="pi pi-eye"
            outlined
            size="small"
            :loading="topluIslemde"
            data-test="anomali-toplu-incelendi"
            @click="topluDurumUygula('INCELENDI')"
          />
          <Button
            :label="t('anomaliler.yokSay')"
            icon="pi pi-eye-slash"
            severity="danger"
            outlined
            size="small"
            :disabled="topluIslemde"
            data-test="anomali-toplu-yoksay"
            @click="topluYokSayAc"
          />
          <Button
            :label="t('anomaliler.ata')"
            icon="pi pi-user-plus"
            outlined
            size="small"
            :disabled="topluIslemde"
            data-test="anomali-toplu-ata"
            @click="ataDialogAc"
          />
          <Button
            :label="t('anomaliler.ertele')"
            icon="pi pi-clock"
            outlined
            size="small"
            :disabled="topluIslemde"
            data-test="anomali-toplu-ertele"
            @click="topluErteleAc"
          />
          <Button
            :label="t('anomaliler.geriAl')"
            icon="pi pi-undo"
            text
            size="small"
            :disabled="topluIslemde"
            data-test="anomali-toplu-geri-al"
            @click="topluDurumUygula('ACIK')"
          />
        </div>
      </div>

      <div
        v-if="yukleniyor && anomaliler.length === 0"
        class="anomali-iskelet"
        role="status"
        :aria-label="t('common.loading')"
        data-test="anomali-yukleniyor"
      >
        <SkeletonLoader
          :count="6"
          height="52px"
        />
      </div>

      <EmptyState
        v-else-if="anomaliler.length === 0 && filtreAktif"
        icon="pi pi-filter-slash"
        :message="t('anomaliler.filtreBos')"
        :action-label="t('anomaliler.temizle')"
        action-icon="pi pi-filter-slash"
        data-test="anomali-filtre-bos"
        @action="filtreTemizle"
      />

      <EmptyState
        v-else-if="anomaliler.length === 0"
        icon="pi pi-check-circle"
        illustrasyon="liste"
        :message="t('anomaliler.bosBaslik')"
        :sub-message="bosAltMetin"
        data-test="anomali-bos"
      />

      <section
        v-else
        class="anomali-liste"
        :aria-busy="yukleniyor ? 'true' : 'false'"
      >
        <header class="anomali-liste-ust">
          <div class="anomali-liste-sol">
            <h2 class="anomali-liste-adi">
              {{ t('anomaliler.listeBaslik') }}
            </h2>
            <div
              class="anomali-gorunum"
              role="group"
              :aria-label="t('anomaliler.gorunum')"
            >
              <button
                type="button"
                class="anomali-gorunum-sec"
                :class="{ 'anomali-gorunum-sec--aktif': gorunum === 'tekil' }"
                :aria-pressed="gorunum === 'tekil' ? 'true' : 'false'"
                data-test="anomali-gorunum-tekil"
                @click="gorunumSec('tekil')"
              >
                {{ t('anomaliler.gorunumTekil') }}
              </button>
              <button
                type="button"
                class="anomali-gorunum-sec"
                :class="{ 'anomali-gorunum-sec--aktif': gorunum === 'vaka' }"
                :aria-pressed="gorunum === 'vaka' ? 'true' : 'false'"
                data-test="anomali-gorunum-vaka"
                @click="gorunumSec('vaka')"
              >
                {{ t('anomaliler.gorunumVaka') }}
              </button>
            </div>
            <label
              v-if="gorunum === 'tekil'"
              class="anomali-tumunu"
            >
              <Checkbox
                :model-value="tumuSecili"
                :indeterminate="kismiSecili"
                binary
                input-id="anomali-tumunu-sec"
                :aria-label="t('anomaliler.tumunuSec')"
                data-test="anomali-tumunu-sec"
                @update:model-value="tumunuSec"
              />
              <span :title="t('anomaliler.tumunuSecIpucu')">{{ t('anomaliler.tumunuSec') }}</span>
            </label>
          </div>
          <p class="anomali-liste-meta">
            <span
              v-if="sonTarama"
              class="anomali-son-tarama"
            >
              <i
                class="pi pi-clock"
                aria-hidden="true"
              />
              {{ t('anomaliler.sonTarama') }}: {{ formatTarihSaat(sonTarama) }}
            </span>
            <span
              v-if="gorunum === 'vaka'"
              class="anomali-vaka-sayisi"
              role="status"
              aria-live="polite"
            >{{ t('anomaliler.vakaSayisiSayfa', { vaka: vakaSayisi, kayit: anomaliler.length }) }}</span>
            <span
              v-else
              class="anomali-kayit-sayisi"
              role="status"
              aria-live="polite"
            >{{ t('anomaliler.kayitSayisi', { n: toplamKayit }) }}</span>
          </p>
        </header>

        <div
          v-if="gorunum === 'tekil'"
          class="anomali-tablo-sarmal"
        >
          <table class="anomali-tablo">
            <caption class="sr-only">
              {{ t('anomaliler.listeBaslik') }}
            </caption>
            <thead>
              <tr>
                <th
                  scope="col"
                  class="anomali-col-sec"
                >
                  <span class="sr-only">{{ t('anomaliler.secim') }}</span>
                </th>
                <th scope="col">
                  {{ t('anomaliler.sutunBulgu') }}
                </th>
                <th
                  scope="col"
                  class="anomali-col-kaynak"
                >
                  {{ t('anomaliler.sutunKaynak') }}
                </th>
                <th
                  scope="col"
                  class="anomali-col-sorumlu"
                >
                  {{ t('anomaliler.sutunSorumlu') }}
                </th>
                <th
                  scope="col"
                  class="anomali-col-tarih"
                >
                  {{ t('anomaliler.sutunTarih') }}
                </th>
                <th scope="col">
                  {{ t('anomaliler.sutunDurum') }}
                </th>
                <th
                  scope="col"
                  class="anomali-col-islem"
                >
                  <span class="sr-only">{{ t('anomaliler.sutunIslem') }}</span>
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="a in anomaliler"
                :key="a.id"
                class="anomali-satir"
                :class="{
                  'anomali-satir--gizlendi': a.durum === 'YOK_SAYILDI',
                  'anomali-satir--secili': seciliMi(a.id)
                }"
                data-test="anomali-satir"
                tabindex="0"
                @click="detayAc(a)"
                @keydown.enter.prevent="detayAc(a)"
                @keydown.space.prevent="detayAc(a)"
              >
                <td class="anomali-col-sec">
                  <label
                    class="anomali-sec-kutu"
                    @click.stop
                    @keydown.stop
                  >
                    <Checkbox
                      :model-value="seciliMi(a.id)"
                      binary
                      :input-id="`anomali-sec-${a.id}`"
                      :aria-label="t('anomaliler.secSatir', { baslik: a.baslik })"
                      data-test="anomali-sec"
                      @update:model-value="(secili) => secimDegistir(a.id, secili)"
                    />
                    <span class="sr-only">{{ t('anomaliler.secSatir', { baslik: a.baslik }) }}</span>
                  </label>
                </td>
                <td class="anomali-hucre-bulgu">
                  <span
                    class="anomali-rozet"
                    :class="`anomali-rozet--${seviyeSinifi(a.seviye)}`"
                  >
                    <span
                      class="anomali-rozet-nokta"
                      aria-hidden="true"
                    />
                    {{ seviyeEtiketi(a.seviye) }}
                  </span>
                  <span class="anomali-baslik-grup">
                    <span class="anomali-baslik">{{ a.baslik }}</span>
                    <span class="anomali-alt">
                      {{ turEtiketi(a.tur) }}
                      <span class="anomali-mobil-sorumlu"> · {{ sorumluAdi(a) || t('anomaliler.atanmamis') }}</span>
                      <span class="anomali-mobil-kaynak"> · {{ a.ilgiliKayitNo || t('anomaliler.kaynakYokKisa') }}</span>
                    </span>
                  </span>
                </td>
                <td class="anomali-col-kaynak">
                  {{ a.ilgiliKayitNo || '—' }}
                </td>
                <td
                  class="anomali-col-sorumlu"
                  data-test="anomali-sorumlu"
                >
                  <span
                    v-if="sorumluAdi(a)"
                    class="anomali-sorumlu"
                  >
                    <span
                      class="anomali-avatar"
                      aria-hidden="true"
                    >{{ basHarfler(sorumluAdi(a)) }}</span>
                    <span class="anomali-sorumlu-ad">{{ sorumluAdi(a) }}</span>
                  </span>
                  <span
                    v-else
                    class="anomali-sorumlu-bos"
                  >{{ t('anomaliler.atanmamis') }}</span>
                </td>
                <td class="anomali-col-tarih">
                  {{ formatTarih(a.tespitTarihi) }}
                </td>
                <td class="anomali-col-durum">
                  <span class="anomali-durum-grup">
                    <span
                      class="anomali-durum"
                      :class="`anomali-durum--${durumSinifi(a.durum)}`"
                      data-test="anomali-durum"
                    >
                      {{ durumEtiketi(a.durum) }}
                    </span>
                    <span
                      v-if="snoozeAktifMi(a, simdi)"
                      class="anomali-durum anomali-durum--ertelendi"
                      data-test="anomali-ertelendi-rozet"
                      :title="formatTarihSaat(a.snoozeUntil)"
                    >
                      {{ t('anomaliler.durumErtelendi') }}
                    </span>
                  </span>
                </td>
                <td class="anomali-col-islem">
                  <button
                    type="button"
                    class="anomali-ac"
                    :aria-label="`${t('anomaliler.ac')}: ${a.baslik}`"
                    tabindex="-1"
                    @click.stop="detayAc(a)"
                  >
                    <span>{{ t('anomaliler.ac') }}</span>
                    <i
                      class="pi pi-arrow-right"
                      aria-hidden="true"
                    />
                  </button>
                </td>
              </tr>
            </tbody>
          </table>
        </div>

        <div
          v-else
          class="anomali-vaka-liste"
        >
          <div
            v-for="v in vakaGruplari"
            :key="v.anahtar"
            class="anomali-vaka"
          >
            <button
              type="button"
              class="anomali-vaka-ust"
              :aria-expanded="vakaAcikMi(v.anahtar) ? 'true' : 'false'"
              :aria-controls="`vaka-${v.anahtar}`"
              data-test="anomali-vaka-satir"
              @click="vakaAc(v)"
            >
              <i
                class="pi anomali-vaka-ok"
                :class="vakaAcikMi(v.anahtar) ? 'pi-chevron-down' : 'pi-chevron-right'"
                aria-hidden="true"
              />
              <span class="anomali-vaka-baslik-grup">
                <span class="anomali-vaka-cari">{{ vakaBasligi(v) }}</span>
                <span class="anomali-vaka-alt">{{ vakaAltMetni(v) }}</span>
              </span>
              <span class="anomali-vaka-tutar">{{ vakaTutarMetni(v) }}</span>
              <span
                class="anomali-rozet"
                :class="`anomali-rozet--${seviyeSinifi(v.enYuksekSeviye)}`"
              >
                <span
                  class="anomali-rozet-nokta"
                  aria-hidden="true"
                />
                {{ seviyeEtiketi(v.enYuksekSeviye || 'DUSUK') }}
              </span>
              <span class="anomali-vaka-durumlar">
                <span
                  v-for="d in vakaDurumlari(v)"
                  :key="d.anahtar"
                  class="anomali-vaka-durum"
                  :class="`anomali-vaka-durum--${d.sinif}`"
                >{{ d.ad }} {{ d.adet }}</span>
              </span>
              <span class="anomali-vaka-sorumlular">
                <template v-if="v.sorumlular.length">
                  <span
                    v-for="s in v.sorumlular.slice(0, 2)"
                    :key="s.id ?? s.ad"
                    class="anomali-vaka-sorumlu"
                  >{{ s.ad || t('anomaliler.sorumlu') }}</span>
                  <span
                    v-if="v.sorumlular.length > 2"
                    class="anomali-vaka-sorumlu"
                  >+{{ v.sorumlular.length - 2 }}</span>
                </template>
                <span
                  v-else
                  class="anomali-vaka-sorumlu anomali-vaka-sorumlu--bos"
                >{{ t('anomaliler.atanmamis') }}</span>
              </span>
            </button>

            <div
              v-if="vakaAcikMi(v.anahtar)"
              :id="`vaka-${v.anahtar}`"
              class="anomali-vaka-uyeler"
              role="group"
              :aria-label="t('anomaliler.vakaUyeleri', { n: vakaToplamAdet(v) })"
              data-test="anomali-vaka-uyeler"
            >
              <p
                v-if="vakaSayfaDisiAdet(v) > 0"
                class="anomali-vaka-tam-bilgi"
                data-test="anomali-vaka-tam-bilgi"
              >
                {{ t('anomaliler.vakaTumUyeler', { sayfa: v.adet, toplam: vakaToplamAdet(v) }) }}
              </p>
              <p
                v-if="vakaYukleniyorMu(v.anahtar)"
                class="anomali-vaka-yukleniyor"
                role="status"
              >
                {{ t('common.loading') }}
              </p>
              <button
                v-for="u in vakaUyeleri(v)"
                :key="u.id"
                type="button"
                class="anomali-vaka-uye"
                data-test="anomali-vaka-uye"
                @click="detayAc(u)"
              >
                <span class="anomali-vaka-uye-baslik">{{ u.baslik }}</span>
                <span class="anomali-vaka-uye-meta">
                  {{ u.ilgiliKayitNo || '—' }} · {{ formatTarih(u.tespitTarihi) }}
                </span>
                <span class="anomali-durum-grup">
                  <span
                    class="anomali-durum"
                    :class="`anomali-durum--${durumSinifi(u.durum)}`"
                  >{{ durumEtiketi(u.durum) }}</span>
                  <span
                    v-if="snoozeAktifMi(u, simdi)"
                    class="anomali-durum anomali-durum--ertelendi"
                  >{{ t('anomaliler.durumErtelendi') }}</span>
                </span>
                <span class="anomali-vaka-uye-sorumlu">{{ sorumluAdi(u) || t('anomaliler.atanmamis') }}</span>
              </button>
            </div>
          </div>
        </div>

        <footer
          class="anomali-sayfalama"
          :aria-label="t('anomaliler.sayfalama')"
        >
          <p
            class="anomali-sayfa-bilgi"
            data-test="anomali-sayfa-bilgi"
            role="status"
            aria-live="polite"
          >
            {{ t('anomaliler.sayfaBilgi', {
              sayfa: aktifSayfa + 1,
              toplam: Math.max(toplamSayfa, 1),
              kayit: toplamKayit
            }) }}
          </p>
          <div class="anomali-sayfa-kontroller">
            <label class="anomali-sayfa-boyut">
              <span>{{ t('anomaliler.sayfaBoyut') }}</span>
              <AppSelect
                v-model.number="sayfaBoyut"
                :options="[20, 50]"
                :aria-label="t('anomaliler.sayfaBoyut')"
                :disabled="yukleniyor"
                data-test="anomali-sayfa-boyut"
              />
            </label>
            <Button
              :label="t('anomaliler.oncekiSayfa')"
              icon="pi pi-angle-left"
              outlined
              size="small"
              :disabled="yukleniyor || aktifSayfa <= 0"
              data-test="anomali-sayfa-onceki"
              @click="sayfaDegistir(aktifSayfa - 1)"
            />
            <Button
              :label="t('anomaliler.sonrakiSayfa')"
              icon="pi pi-angle-right"
              icon-pos="right"
              outlined
              size="small"
              :disabled="yukleniyor || aktifSayfa >= toplamSayfa - 1"
              data-test="anomali-sayfa-sonraki"
              @click="sayfaDegistir(aktifSayfa + 1)"
            />
          </div>
        </footer>
      </section>
    </template>

    <AnomalieDetayCekmecesi
      v-model:visible="detayAcik"
      :anomalie="seciliKayit"
      :sorumlular="sorumlular"
      :islemde="durumIslemde"
      :atama-islemde="atamaIslemde"
      @kaynak-git="kaynakGit"
      @incelendi="incelendiYap"
      @yoksay="yokSayAc"
      @geri-al="geriAl"
      @sorumlu-sec="sorumluSec"
      @ertele="erteleAc"
    />

    <AppDialog
      v-model:visible="yokSayDialogAcik"
      :header="yokSayModu === 'toplu' ? t('anomaliler.topluYokSayBaslik') : t('anomaliler.yokSayBaslik')"
      :modal="true"
      size="xs"
      data-test="anomali-sebep-dialog"
    >
      <div class="anomali-sebep-icerik">
        <p class="anomali-sebep-aciklama">
          {{ yokSayModu === 'toplu'
            ? t('anomaliler.topluYokSayAciklama', { n: yokSayTopluIdler.length })
            : t('anomaliler.yokSayAciklama') }}
        </p>
        <p
          v-if="yokSayModu === 'toplu'"
          class="anomali-sebep-bulgu"
        >
          <i
            class="pi pi-exclamation-circle"
            aria-hidden="true"
          />
          {{ t('anomaliler.topluYokSayBulgu', { n: yokSayTopluIdler.length }) }}
        </p>
        <p
          v-else-if="yokSayHedefi"
          class="anomali-sebep-bulgu"
        >
          <i
            class="pi pi-exclamation-circle"
            aria-hidden="true"
          />
          {{ yokSayHedefi.baslik }}
          <span v-if="yokSayHedefi.ilgiliKayitNo"> · {{ yokSayHedefi.ilgiliKayitNo }}</span>
        </p>
        <label
          class="anomali-sebep-etiket"
          for="anomali-sebep"
        >
          {{ t('anomaliler.durumSebebi') }} <span aria-hidden="true">*</span>
        </label>
        <Textarea
          id="anomali-sebep"
          v-model="yokSaySebep"
          rows="3"
          maxlength="500"
          :placeholder="t('anomaliler.sebepPlaceholder')"
          :invalid="!!yokSayHata"
          data-test="anomali-sebep"
        />
        <p
          v-if="yokSayHata"
          class="anomali-sebep-hata"
          role="alert"
        >
          {{ yokSayHata }}
        </p>
      </div>
      <template #footer>
        <Button
          :label="t('common.vazgec')"
          text
          size="small"
          class="anomali-sebep-aksiyon"
          @click="yokSayDialogAcik = false"
        />
        <Button
          :label="t('anomaliler.yokSay')"
          icon="pi pi-eye-slash"
          severity="danger"
          size="small"
          class="anomali-sebep-aksiyon"
          :loading="yokSayIslemde"
          :disabled="!yokSaySebep.trim()"
          data-test="anomali-sebep-onay"
          @click="yokSayOnayla"
        />
      </template>
    </AppDialog>

    <AppDialog
      v-model:visible="ataDialogAcik"
      :header="t('anomaliler.ataBaslik')"
      :modal="true"
      size="xs"
      data-test="anomali-ata-dialog"
    >
      <div class="anomali-ata-icerik">
        <p class="anomali-sebep-aciklama">
          {{ t('anomaliler.ataAciklama', { n: ataHedefIdler.length }) }}
        </p>
        <label
          class="anomali-sebep-etiket"
          for="anomali-ata-sec"
        >
          {{ t('anomaliler.sorumlu') }}
        </label>
        <AppSelect
          id="anomali-ata-sec"
          class="anomali-sorumlu-sec"
          :model-value="ataSorumluId ?? ''"
          :options="ataSorumluSecenekleri"
          :aria-label="t('anomaliler.sorumlu')"
          :disabled="sorumlularYukleniyor"
          data-test="anomali-ata-sec"
          @change="ataSorumluSec"
        />
        <p
          v-if="sorumlularHata"
          class="anomali-sebep-hata"
          role="alert"
        >
          {{ sorumlularHata }}
        </p>
        <p
          v-else-if="!sorumlularYukleniyor && !sorumlular.length"
          class="anomali-ata-bos"
        >
          {{ t('anomaliler.sorumluYok') }}
        </p>
      </div>
      <template #footer>
        <Button
          :label="t('common.vazgec')"
          text
          size="small"
          class="anomali-sebep-aksiyon"
          @click="ataDialogAcik = false"
        />
        <Button
          :label="ataSorumluId ? t('anomaliler.ata') : t('anomaliler.atamaKaldir')"
          icon="pi pi-user-plus"
          size="small"
          class="anomali-sebep-aksiyon"
          :loading="topluIslemde"
          :disabled="sorumlularYukleniyor || !!sorumlularHata"
          data-test="anomali-toplu-ata-onay"
          @click="topluAtaOnayla"
        />
      </template>
    </AppDialog>

    <AppDialog
      v-model:visible="erteleDialogAcik"
      :header="erteleModu === 'toplu' ? t('anomaliler.topluErteleBaslik', { n: erteleTopluIdler.length }) : t('anomaliler.erteleBaslik')"
      :modal="true"
      size="xs"
      data-test="anomali-ertele-dialog"
    >
      <div class="anomali-ertele-icerik">
        <p class="anomali-sebep-aciklama">
          {{ erteleModu === 'toplu'
            ? t('anomaliler.topluErteleAciklama', { n: erteleTopluIdler.length })
            : t('anomaliler.erteleAciklama') }}
        </p>
        <p
          v-if="erteleModu === 'tekil' && erteleHedefi"
          class="anomali-sebep-bulgu"
        >
          <i
            class="pi pi-clock"
            aria-hidden="true"
          />
          {{ erteleHedefi.baslik }}
        </p>
        <p
          v-if="erteleModu === 'tekil' && snoozeAktifMi(erteleHedefi, simdi)"
          class="anomali-ertele-mevcut"
        >
          {{ t('anomaliler.erteleMevcut', { tarih: formatTarihSaat(erteleHedefi.snoozeUntil) }) }}
        </p>
        <div class="anomali-ertele-secenekler">
          <Button
            v-for="gun in [1, 3, 7, 14]"
            :key="gun"
            :label="t('anomaliler.erteleGun', { n: gun })"
            icon="pi pi-clock"
            outlined
            size="small"
            :disabled="erteleIslemde"
            :data-test="`anomali-ertele-${gun}`"
            @click="erteleUygula(gun)"
          />
        </div>
        <Button
          :label="t('anomaliler.ertelemeyiKaldir')"
          icon="pi pi-times"
          text
          size="small"
          severity="secondary"
          :disabled="erteleIslemde"
          data-test="anomali-ertelemeyi-kaldir"
          @click="erteleUygula(0)"
        />
      </div>
      <template #footer>
        <Button
          :label="t('common.vazgec')"
          text
          size="small"
          class="anomali-sebep-aksiyon"
          @click="erteleDialogAcik = false"
        />
      </template>
    </AppDialog>

    <AnomalieKuralAyarlariDialog
      v-if="isAdmin"
      v-model:visible="kuralDialogAcik"
      @kaydedildi="kuralAyarlariKaydedildi"
    />
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRoute, useRouter } from 'vue-router'
import { anomaliAPI, excelAPI } from '../api/index.js'
import { useAuthStore } from '../stores/authStore.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import PageHeader from '../components/PageHeader.vue'
import AppDialog from '../components/AppDialog.vue'
import SkeletonLoader from '../components/SkeletonLoader.vue'
import EmptyState from '../components/EmptyState.vue'
import AnomalieDetayCekmecesi from '../components/anomali/AnomalieDetayCekmecesi.vue'
import AnomalieKuralAyarlariDialog from '../components/anomali/AnomalieKuralAyarlariDialog.vue'
import AppSelect from '../components/form/AppSelect.vue'
import { formatPara, formatTarih, formatTarihSaat } from '../utils/format.js'
import {
  apiSayfaParametreleri,
  kismiSeciliMi,
  secimIdleri,
  snoozeAktifMi,
  tumuSeciliMi,
  urlFiltreParametreleri,
  urlFiltreleriniOku,
  vakaGrupla
} from '../utils/anomaliGelenKutusu.js'

const { t } = useI18n()
const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const toast = useToastBildirim()

const isAdmin = computed(() => authStore?.kullanici?.role === 'ADMIN')

const bosOzet = () => ({
  toplam: 0,
  acik: 0,
  yuksek: 0,
  incelendi: 0,
  gizlenen: 0,
  ertelenen: 0,
  atanmamis: 0
})

const baslangic = urlFiltreleriniOku(route?.query || {})

const anomaliler = ref([])
const toplamKayit = ref(0)
const toplamSayfa = ref(0)
const aktifSayfa = ref(baslangic.sayfa)
const sayfaBoyut = ref(baslangic.size)
const ozetVerisi = ref(bosOzet())
const yukleniyor = ref(true)
const hata = ref('')
const hataTipi = ref('genel')
const sonTarama = ref(null)

const filtreDurum = ref(baslangic.durum)
const filtreSeviye = ref(baslangic.seviye)
const filtreTur = ref(baslangic.tur)
const filtreSorumlu = ref(baslangic.sorumlu)
const filtreQ = ref(baslangic.q)

/**
 * "Yok sayılanları göster" onay kutusu, durum filtresinin kısa yoludur:
 * TUMU hem yok sayılan hem ertelenen kayıtları getirir.
 */
const gizlenenleriGoster = computed({
  get: () => filtreDurum.value === 'TUMU',
  set: (deger) => {
    filtreDurum.value = deger ? 'TUMU' : 'AKTIF'
  }
})

const sorumlular = ref([])
const sorumlularYukleniyor = ref(false)
const sorumlularHata = ref('')

const seciliIdSet = ref(new Set())
const topluIslemde = ref(false)
const atamaIslemde = ref(false)

const gorunum = ref('tekil')
const acikVakalar = ref(new Set())
const vakaTam = ref(new Map())
const vakaYukleniyor = ref(new Set())
const simdi = ref(Date.now())

const excelYukleniyor = ref(false)
const kuralDialogAcik = ref(false)

const detayAcik = ref(false)
const seciliKayit = ref(null)
const durumIslemde = ref(false)
const yokSayDialogAcik = ref(false)
const yokSayHedefi = ref(null)
const yokSaySebep = ref('')
const yokSayHata = ref('')
const yokSayModu = ref('tekil')
const yokSayTopluIdler = ref([])

const ataDialogAcik = ref(false)
const ataHedefIdler = ref([])
const ataSorumluId = ref(null)

const erteleDialogAcik = ref(false)
const erteleModu = ref('tekil')
const erteleHedefi = ref(null)
const erteleTopluIdler = ref([])
const erteleIslemde = ref(false)

const seviyeAnahtarlari = {
  KRITIK: 'anomaliler.seviyeKritik',
  YUKSEK: 'anomaliler.seviyeYuksek',
  ORTA: 'anomaliler.seviyeOrta',
  DUSUK: 'anomaliler.seviyeDusuk'
}

const turAnahtarlari = {
  MUKERRER_FATURA: 'anomaliler.turMukerrerFatura',
  MUKERRER_ODEME: 'anomaliler.turMukerrerOdeme',
  YUKSEK_TUTAR: 'anomaliler.turYuksekTutar'
}

const seviyeEtiketi = (seviye) => {
  const anahtar = seviyeAnahtarlari[seviye]
  return anahtar ? t(anahtar) : (seviye || '—')
}
const turEtiketi = (tur) => {
  const anahtar = turAnahtarlari[tur]
  return anahtar ? t(anahtar) : (tur || '—')
}
const durumEtiketi = (durum) => {
  if (durum === 'INCELENDI') return t('anomaliler.durumIncelendi')
  if (durum === 'YOK_SAYILDI') return t('anomaliler.durumYokSayildi')
  return t('anomaliler.durumAcik')
}
const seviyeSinifi = (seviye) => (seviye || 'DUSUK').toLocaleLowerCase('tr-TR')
const durumSinifi = (durum) => {
  if (durum === 'INCELENDI') return 'incelendi'
  if (durum === 'YOK_SAYILDI') return 'gizlendi'
  return 'acik'
}

const sorumluAdi = (a) => {
  if (a?.sorumluAd) return a.sorumluAd
  if (a?.sorumluId == null) return null
  return sorumlular.value.find((s) => String(s.id) === String(a.sorumluId))?.ad || null
}

const basHarfler = (ad) => {
  const parcalar = String(ad || '').trim().split(/\s+/).filter(Boolean)
  return parcalar.slice(0, 2).map((p) => p[0]).join('').toLocaleUpperCase('tr-TR') || '?'
}

const durumSecenekleri = computed(() => [
  { deger: 'AKTIF', ad: t('anomaliler.durumAktif') },
  { deger: 'ACIK', ad: t('anomaliler.durumAcik') },
  { deger: 'INCELENDI', ad: t('anomaliler.durumIncelendi') },
  { deger: 'ERTELENEN', ad: t('anomaliler.ozetErtelenen') },
  { deger: 'YOK_SAYILDI', ad: t('anomaliler.durumYokSayildi') },
  { deger: 'TUMU', ad: t('anomaliler.cipTumu') }
])

const seviyeSecenekleri = computed(() => [
  { deger: 'TUMU', ad: t('anomaliler.cipTumu') },
  { deger: 'YUKSEK', ad: t('anomaliler.seviyeYuksek') },
  { deger: 'ORTA', ad: t('anomaliler.seviyeOrta') },
  { deger: 'DUSUK', ad: t('anomaliler.seviyeDusuk') }
])

const turSecenekleri = computed(() => [
  { deger: 'TUMU', ad: t('anomaliler.cipTumu') },
  { deger: 'MUKERRER_FATURA', ad: t('anomaliler.turMukerrerFatura') },
  { deger: 'MUKERRER_ODEME', ad: t('anomaliler.turMukerrerOdeme') },
  { deger: 'YUKSEK_TUTAR', ad: t('anomaliler.turYuksekTutar') }
])

const sorumluSecenekleri = computed(() => [
  { deger: 'TUMU', ad: t('anomaliler.cipTumu') },
  { deger: 'ATANMAMIS', ad: t('anomaliler.atanmamis') },
  ...sorumlular.value.map((s) => ({ deger: s.id, ad: s.ad }))
])

/** Özet sayaçları globaldir; liste filtrelerinden etkilenmez. */
const ozetCipleri = computed(() => {
  const o = ozetVerisi.value
  return [
    { deger: 'ACIK', ad: t('anomaliler.ozetAcik'), ikon: 'pi pi-inbox', sayi: o.acik, sinif: 'acik' },
    { deger: 'YUKSEK', ad: t('anomaliler.ozetYuksek'), ikon: 'pi pi-exclamation-triangle', sayi: o.yuksek, sinif: 'yuksek' },
    { deger: 'INCELENDI', ad: t('anomaliler.ozetIncelendi'), ikon: 'pi pi-eye', sayi: o.incelendi, sinif: 'incelendi' },
    { deger: 'YOK_SAYILDI', ad: t('anomaliler.ozetGizlenen'), ikon: 'pi pi-eye-slash', sayi: o.gizlenen, sinif: 'gizlendi' },
    { deger: 'ERTELENEN', ad: t('anomaliler.ozetErtelenen'), ikon: 'pi pi-clock', sayi: o.ertelenen, sinif: 'ertelendi' }
  ]
})

const vakaGruplari = computed(() => vakaGrupla(anomaliler.value, simdi.value))
const vakaSayisi = computed(() => vakaGruplari.value.length)

const seciliIdler = computed(() => secimIdleri(seciliIdSet.value, anomaliler.value))
const secimSayisi = computed(() => seciliIdler.value.length)
const tumuSecili = computed(() => tumuSeciliMi(seciliIdSet.value, anomaliler.value))
const kismiSecili = computed(() => kismiSeciliMi(seciliIdSet.value, anomaliler.value))
const yokSayIslemde = computed(() => (
  yokSayModu.value === 'toplu' ? topluIslemde.value : durumIslemde.value
))

const filtreAktif = computed(() => (
  filtreDurum.value !== 'AKTIF'
  || filtreSeviye.value !== 'TUMU'
  || filtreTur.value !== 'TUMU'
  || filtreSorumlu.value !== 'TUMU'
  || !!filtreQ.value.trim()
))

const ilkHata = computed(() => !!hata.value && anomaliler.value.length === 0)

const seciliMi = (id) => seciliIdSet.value.has(id)

const secimDegistir = (id, secili) => {
  if (secili) seciliIdSet.value.add(id)
  else seciliIdSet.value.delete(id)
}

const tumunuSec = (secili) => {
  for (const a of anomaliler.value) {
    if (secili) seciliIdSet.value.add(a.id)
    else seciliIdSet.value.delete(a.id)
  }
}

const secimiTemizle = () => {
  seciliIdSet.value.clear()
}

const gorunumSec = (yeni) => {
  if (yeni === gorunum.value) return
  gorunum.value = yeni
  if (yeni === 'vaka') secimiTemizle()
}

const vakaAcikMi = (anahtar) => acikVakalar.value.has(anahtar)

const vakaYukleniyorMu = (anahtar) => vakaYukleniyor.value.has(anahtar)
const vakaUyeleri = (vaka) => vakaTam.value.get(vaka.anahtar)?.uyeler || vaka.uyeler
const vakaToplamAdet = (vaka) => vakaTam.value.get(vaka.anahtar)?.adet ?? vaka.adet
const vakaSayfaDisiAdet = (vaka) => Math.max(0, vakaToplamAdet(vaka) - vaka.adet)

/**
 * Vaka açıldığında sayfa dışındaki üyeleri tam uçtan yükler. İstek başarısız
 * olursa sayfadaki üyeler gösterilmeye devam eder.
 */
const vakaYukle = async (vaka) => {
  const anahtar = vaka.anahtar
  if (vakaTam.value.has(anahtar) || vakaYukleniyor.value.has(anahtar)) return
  vakaYukleniyor.value.add(anahtar)
  try {
    const res = await anomaliAPI.vaka(vaka.tur, vaka.cariId)
    if (res?.data && typeof res.data === 'object') {
      vakaTam.value.set(anahtar, res.data)
    }
  } catch {
    /* Tam vaka ikincil veridir; sayfa üyeleri yeterlidir. */
  } finally {
    vakaYukleniyor.value.delete(anahtar)
  }
}

const vakaAc = (vaka) => {
  const anahtar = vaka.anahtar
  if (acikVakalar.value.has(anahtar)) {
    acikVakalar.value.delete(anahtar)
  } else {
    acikVakalar.value.add(anahtar)
    vakaYukle(vaka)
  }
}

const vakaTamTemizle = () => {
  vakaTam.value.clear()
  vakaYukleniyor.value.clear()
}

const vakaDurumlari = (vaka) => [
  { anahtar: 'acik', ad: t('anomaliler.durumAcik'), adet: vaka.durumOzeti.acik, sinif: 'acik' },
  { anahtar: 'incelendi', ad: t('anomaliler.durumIncelendi'), adet: vaka.durumOzeti.incelendi, sinif: 'incelendi' },
  { anahtar: 'ertelenen', ad: t('anomaliler.durumErtelendi'), adet: vaka.durumOzeti.ertelenen, sinif: 'ertelendi' },
  { anahtar: 'gizlenen', ad: t('anomaliler.durumYokSayildi'), adet: vaka.durumOzeti.gizlenen, sinif: 'gizlendi' }
].filter((d) => d.adet > 0)

const vakaTutarMetni = (vaka) => (vaka.tutarVar ? formatPara(vaka.toplamTutar) : '—')
const vakaBasligi = (vaka) => vaka.cariAd || turEtiketi(vaka.tur)
const vakaAltMetni = (vaka) => `${turEtiketi(vaka.tur)} · ${t('anomaliler.kayitSayisi', { n: vaka.adet })}`

watch(anomaliler, (liste) => {
  const gorunen = new Set(liste.map((a) => a.id))
  for (const id of [...seciliIdSet.value]) {
    if (!gorunen.has(id)) seciliIdSet.value.delete(id)
  }
})

watch(vakaGruplari, (gruplar) => {
  const anahtarlar = new Set(gruplar.map((v) => v.anahtar))
  for (const anahtar of [...acikVakalar.value]) {
    if (!anahtarlar.has(anahtar)) acikVakalar.value.delete(anahtar)
  }
})

const bosAltMetin = computed(() => (
  sonTarama.value
    ? `${t('anomaliler.sonTarama')}: ${formatTarihSaat(sonTarama.value)}`
    : t('anomaliler.bosAciklama')
))

const cipAktif = (deger) => {
  if (deger === 'ACIK') return filtreDurum.value === 'ACIK'
  if (deger === 'INCELENDI') return filtreDurum.value === 'INCELENDI'
  if (deger === 'ERTELENEN') return filtreDurum.value === 'ERTELENEN'
  if (deger === 'YOK_SAYILDI') return filtreDurum.value === 'YOK_SAYILDI'
  if (deger === 'YUKSEK') return filtreSeviye.value === 'YUKSEK'
  return false
}

const cipTikla = (deger) => {
  if (deger === 'YUKSEK') {
    filtreSeviye.value = filtreSeviye.value === 'YUKSEK' ? 'TUMU' : 'YUKSEK'
    return
  }
  if (deger === 'ACIK' || deger === 'INCELENDI' || deger === 'ERTELENEN' || deger === 'YOK_SAYILDI') {
    filtreDurum.value = filtreDurum.value === deger ? 'AKTIF' : deger
  }
}

const filtreTemizle = () => {
  filtreDurum.value = 'AKTIF'
  filtreSeviye.value = 'TUMU'
  filtreTur.value = 'TUMU'
  filtreSorumlu.value = 'TUMU'
  filtreQ.value = ''
  aktifSayfa.value = 0
}

let istekSayaci = 0
let sonImza = ''
let aramaZamanlayici = null

const istekParametreleri = () => apiSayfaParametreleri({
  durum: filtreDurum.value,
  seviye: filtreSeviye.value,
  tur: filtreTur.value,
  q: filtreQ.value,
  sorumlu: filtreSorumlu.value,
  page: aktifSayfa.value,
  size: sayfaBoyut.value
})

const urlGuncelle = () => {
  const query = urlFiltreParametreleri({
    durum: filtreDurum.value,
    seviye: filtreSeviye.value,
    tur: filtreTur.value,
    q: filtreQ.value,
    sorumlu: filtreSorumlu.value,
    sayfa: aktifSayfa.value,
    size: sayfaBoyut.value
  })
  router.replace({ query }).catch(() => {})
}

const ozetYukle = async () => {
  try {
    const res = await anomaliAPI.ozet()
    if (res?.data && typeof res.data === 'object') {
      ozetVerisi.value = { ...bosOzet(), ...res.data }
    }
  } catch {
    /* Özet ikincil veridir; liste yüklemesini engellemez. */
  }
}

const anomalileriYukle = async ({ zorla = false } = {}) => {
  const params = istekParametreleri()
  const imza = JSON.stringify(params)
  if (!zorla && imza === sonImza) return
  sonImza = imza
  const istek = ++istekSayaci
  yukleniyor.value = true
  hata.value = ''
  hataTipi.value = 'genel'
  try {
    const res = await anomaliAPI.sayfa(params)
    if (istek !== istekSayaci) return
    const veri = res?.data && typeof res.data === 'object' ? res.data : {}
    const icerik = Array.isArray(veri.content) ? veri.content : []
    const toplam = Number(veri.totalElements) || 0
    const sayfa = Number(veri.page) || 0
    const boyut = Number(veri.size) || params.size

    // Filtre sonrası geçersiz sayfada kalındıysa son geçerli sayfaya dön.
    if (icerik.length === 0 && toplam > 0 && sayfa > 0) {
      aktifSayfa.value = Math.max(0, Math.ceil(toplam / boyut) - 1)
      urlGuncelle()
      await anomalileriYukle({ zorla: true })
      return
    }

    anomaliler.value = icerik
    toplamKayit.value = toplam
    toplamSayfa.value = Number(veri.totalPages) || 0
    aktifSayfa.value = sayfa
    if (veri.ozet && typeof veri.ozet === 'object') {
      ozetVerisi.value = { ...bosOzet(), ...veri.ozet }
    } else {
      await ozetYukle()
    }
    sonTarama.value = new Date()
    simdi.value = Date.now()
    if (seciliKayit.value) {
      const guncel = icerik.find((a) => a.id === seciliKayit.value.id)
      if (guncel) seciliKayit.value = guncel
    }
  } catch (err) {
    if (istek !== istekSayaci) return
    hataTipi.value = err?.response?.status === 403 ? 'yetki' : 'genel'
    hata.value = hataTipi.value === 'yetki'
      ? t('anomaliler.yetkiAciklama')
      : (err?.response?.data?.message || t('anomaliler.hataAciklama'))
  } finally {
    if (istek === istekSayaci) yukleniyor.value = false
  }
}

const verileriYenile = () => {
  vakaTamTemizle()
  return anomalileriYukle({ zorla: true })
}

const kuralAyarlariKaydedildi = () => {
  kuralDialogAcik.value = false
  verileriYenile()
  toast.basarili(t('anomaliler.kuralKaydedildi'))
}

const sayfaDegistir = (yeni) => {
  const sonSayfa = Math.max(toplamSayfa.value - 1, 0)
  const hedef = Math.max(0, Math.min(Number(yeni) || 0, sonSayfa))
  if (hedef === aktifSayfa.value) return
  aktifSayfa.value = hedef
  secimiTemizle()
  urlGuncelle()
  anomalileriYukle()
}

const filtreDegisti = () => {
  aktifSayfa.value = 0
  secimiTemizle()
  urlGuncelle()
  anomalileriYukle()
}

watch([filtreDurum, filtreSeviye, filtreTur, filtreSorumlu], filtreDegisti)

watch(filtreQ, () => {
  if (aramaZamanlayici) clearTimeout(aramaZamanlayici)
  aramaZamanlayici = setTimeout(filtreDegisti, 280)
})

watch(sayfaBoyut, () => {
  aktifSayfa.value = 0
  secimiTemizle()
  urlGuncelle()
  anomalileriYukle()
})

onBeforeUnmount(() => {
  if (aramaZamanlayici) clearTimeout(aramaZamanlayici)
})

const sorumlulariYukle = async () => {
  sorumlularYukleniyor.value = true
  sorumlularHata.value = ''
  try {
    const res = await anomaliAPI.sorumlular()
    sorumlular.value = Array.isArray(res.data) ? res.data : []
  } catch (err) {
    sorumlular.value = []
    sorumlularHata.value = err?.response?.data?.message || t('anomaliler.sorumlularYuklenemedi')
  } finally {
    sorumlularYukleniyor.value = false
  }
}

const atamaGuncelle = async (item, sorumluId) => {
  if (!item?.id) return false
  atamaIslemde.value = true
  try {
    await anomaliAPI.ata(item.id, sorumluId)
    const sorumlu = sorumlular.value.find((s) => String(s.id) === String(sorumluId))
    if (seciliKayit.value?.id === item.id) {
      seciliKayit.value = {
        ...seciliKayit.value,
        sorumluId: sorumluId ?? null,
        sorumluAd: sorumluId == null ? null : (sorumlu?.ad || item.sorumluAd || null)
      }
    }
    toast.basarili(sorumluId == null
      ? t('anomaliler.atamaKaldirildi')
      : t('anomaliler.atamaGuncellendi'))
    await anomalileriYukle({ zorla: true })
    return true
  } catch (err) {
    toast.hata(err?.response?.data?.message || t('anomaliler.atamaHata'))
    return false
  } finally {
    atamaIslemde.value = false
  }
}

const sorumluSec = ({ anomalie, sorumluId } = {}) => {
  if (anomalie) atamaGuncelle(anomalie, sorumluId)
}

const topluDurumUygula = async (durum, sebep = null) => {
  const idler = [...seciliIdler.value]
  if (!idler.length) return false
  topluIslemde.value = true
  try {
    await anomaliAPI.topluDurum(idler, durum, sebep)
    secimiTemizle()
    await anomalileriYukle({ zorla: true })
    toast.basarili(t('anomaliler.topluGuncellendi', { n: idler.length }))
    return true
  } catch (err) {
    toast.hata(err?.response?.data?.message || t('anomaliler.topluHata'))
    return false
  } finally {
    topluIslemde.value = false
  }
}

const topluYokSayAc = () => {
  yokSayModu.value = 'toplu'
  yokSayTopluIdler.value = [...seciliIdler.value]
  yokSayHedefi.value = null
  yokSaySebep.value = ''
  yokSayHata.value = ''
  yokSayDialogAcik.value = true
}

const ataDialogAc = () => {
  if (!seciliIdler.value.length) return
  ataHedefIdler.value = [...seciliIdler.value]
  ataSorumluId.value = null
  ataDialogAcik.value = true
}

const ataSorumluSecenekleri = computed(() => [
  { label: t('anomaliler.atanmamis'), value: '' },
  ...sorumlular.value.map((s) => ({ label: s.ad, value: s.id }))
])

const ataSorumluSec = (deger) => {
  const ham = deger
  ataSorumluId.value = ham === '' || ham == null ? null : Number(ham)
}

const topluAtaOnayla = async () => {
  const idler = [...ataHedefIdler.value]
  if (!idler.length) {
    ataDialogAcik.value = false
    return
  }
  topluIslemde.value = true
  try {
    await anomaliAPI.topluAta(idler, ataSorumluId.value)
    ataDialogAcik.value = false
    secimiTemizle()
    await anomalileriYukle({ zorla: true })
    toast.basarili(ataSorumluId.value == null
      ? t('anomaliler.topluAtamaKaldirildi', { n: idler.length })
      : t('anomaliler.topluAtandi', { n: idler.length }))
  } catch (err) {
    toast.hata(err?.response?.data?.message || t('anomaliler.topluHata'))
  } finally {
    topluIslemde.value = false
  }
}

const erteleAc = (item) => {
  erteleModu.value = 'tekil'
  erteleHedefi.value = item
  erteleTopluIdler.value = []
  erteleDialogAcik.value = true
}

const topluErteleAc = () => {
  const idler = [...seciliIdler.value]
  if (!idler.length) return
  erteleModu.value = 'toplu'
  erteleHedefi.value = null
  erteleTopluIdler.value = idler
  erteleDialogAcik.value = true
}

const erteleUygula = async (gun) => {
  const idler = erteleModu.value === 'toplu'
    ? [...erteleTopluIdler.value]
    : (erteleHedefi.value?.id ? [erteleHedefi.value.id] : [])
  if (!idler.length) {
    erteleDialogAcik.value = false
    return
  }
  const tekilHedef = erteleModu.value === 'tekil' ? erteleHedefi.value : null
  erteleIslemde.value = true
  try {
    if (erteleModu.value === 'toplu') {
      await anomaliAPI.topluErtele(idler, gun)
      secimiTemizle()
    } else {
      await anomaliAPI.ertele(idler[0], gun)
    }
    erteleDialogAcik.value = false
    erteleHedefi.value = null
    erteleTopluIdler.value = []
    if (tekilHedef?.id && seciliKayit.value?.id === tekilHedef.id) {
      seciliKayit.value = {
        ...seciliKayit.value,
        snoozeUntil: gun > 0 ? new Date(Date.now() + gun * 86400000).toISOString() : null
      }
    }
    await anomalileriYukle({ zorla: true })
    if (gun > 0) {
      toast.basarili(t('anomaliler.erteleUygulandi', { n: idler.length, gun }))
    } else {
      toast.basarili(t('anomaliler.ertelemeKaldirildi', { n: idler.length }))
    }
  } catch (err) {
    toast.hata(err?.response?.data?.message || t('anomaliler.erteleHata'))
  } finally {
    erteleIslemde.value = false
  }
}

const detayAc = (item) => {
  seciliKayit.value = item
  detayAcik.value = true
}

const kaynakGit = (item) => {
  if (!item?.ilgiliKayitNo) return
  detayAcik.value = false
  router.push({ name: 'Faturalar', query: { no: item.ilgiliKayitNo } })
}

const durumGuncelle = async (item, durum, sebep = null) => {
  if (!item?.id) return false
  durumIslemde.value = true
  try {
    await anomaliAPI.durumGuncelle(item.id, durum, sebep)
    const yeniDurum = durum === 'ACIK' ? null : durum
    const yeniSebep = durum === 'ACIK' ? null : (sebep || null)
    if (seciliKayit.value?.id === item.id) {
      seciliKayit.value = { ...seciliKayit.value, durum: yeniDurum, durumSebebi: yeniSebep }
    }
    toast.basarili(t('anomaliler.durumGuncellendi'))
    await anomalileriYukle({ zorla: true })
    return true
  } catch (err) {
    toast.hata(err?.response?.data?.message || t('anomaliler.durumHata'))
    return false
  } finally {
    durumIslemde.value = false
  }
}

const incelendiYap = async (item) => {
  await durumGuncelle(item, 'INCELENDI')
}

const geriAl = async (item) => {
  await durumGuncelle(item, 'ACIK')
}

const yokSayAc = (item) => {
  yokSayModu.value = 'tekil'
  yokSayTopluIdler.value = []
  yokSayHedefi.value = item
  yokSaySebep.value = ''
  yokSayHata.value = ''
  yokSayDialogAcik.value = true
}

const yokSayOnayla = async () => {
  const sebep = yokSaySebep.value.trim()
  if (!sebep) {
    yokSayHata.value = t('anomaliler.sebepZorunlu')
    return
  }
  const ok = yokSayModu.value === 'toplu'
    ? await topluDurumUygula('YOK_SAYILDI', sebep)
    : await durumGuncelle(yokSayHedefi.value, 'YOK_SAYILDI', sebep)
  if (ok) {
    yokSayDialogAcik.value = false
    yokSayHedefi.value = null
    yokSayTopluIdler.value = []
    yokSaySebep.value = ''
  }
}

const excelParams = () => {
  const params = apiSayfaParametreleri({
    durum: filtreDurum.value,
    seviye: filtreSeviye.value,
    tur: filtreTur.value,
    q: filtreQ.value,
    sorumlu: filtreSorumlu.value
  })
  delete params.page
  delete params.size
  return params
}

const excelIndir = async () => {
  excelYukleniyor.value = true
  try {
    const res = await excelAPI.anomaliler(excelParams())
    const url = window.URL.createObjectURL(
      new Blob([res.data], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' })
    )
    const link = document.createElement('a')
    link.href = url
    link.setAttribute('download', `anomaliler-${new Date().toISOString().slice(0, 10)}.xlsx`)
    document.body.appendChild(link)
    link.click()
    link.remove()
    window.URL.revokeObjectURL(url)
    toast.basarili(t('anomaliler.excelIndirildi'))
  } catch {
    toast.hata(t('anomaliler.excelHata'))
  } finally {
    excelYukleniyor.value = false
  }
}

onMounted(() => {
  anomalileriYukle()
  sorumlulariYukle()
})
</script>

<style scoped>
.anomaliler-page {
  --anomali-dokunma: 44px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.anomaliler-page :deep(.page-header-actions .p-button) {
  min-height: var(--anomali-dokunma);
}
/* Beyaz metin acik teal uzerinde 2.48:1 kaliyordu; koyu marka tonu AA saglar. */
.anomaliler-page :deep(.anomali-yeniden-tara) {
  background: var(--teal-800) !important;
  border-color: var(--teal-800) !important;
  color: var(--white) !important;
}
.anomaliler-page :deep(.anomali-yeniden-tara:hover) {
  background: var(--teal-850) !important;
  border-color: var(--teal-850) !important;
}
.anomali-ozet {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 8px;
}
.anomali-ozet-cip {
  display: flex;
  align-items: center;
  gap: 7px;
  min-height: var(--anomali-dokunma);
  padding: 7px 11px;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
  color: var(--text-secondary);
  font: inherit;
  font-size: var(--font-md);
  cursor: pointer;
  text-align: left;
  transition: border-color var(--dur-fast) var(--ease-standard), background var(--dur-fast) var(--ease-standard);
}
.anomali-ozet-cip:hover {
  border-color: var(--accent-border);
  color: var(--text-primary);
}
.anomali-ozet-cip:focus-visible {
  outline: 2px solid var(--accent-border);
  outline-offset: -2px;
}
.anomali-ozet-cip i {
  font-size: var(--font-md);
  color: var(--text-muted);
}
.anomali-ozet-etiket {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.anomali-ozet-deger {
  margin-left: auto;
  font-size: var(--font-xl);
  font-weight: var(--weight-bold);
  color: var(--text-primary);
  line-height: 1;
}
.anomali-ozet-cip--yuksek i {
  color: var(--danger-on-soft);
}
.anomali-ozet-cip--incelendi i {
  color: var(--info-on-soft);
}
.anomali-ozet-cip--gizlendi i {
  color: var(--text-muted);
}
.anomali-ozet-cip--ertelendi i {
  color: var(--info-on-soft);
}
.anomali-ozet-cip--aktif {
  background: var(--accent-soft);
  border-color: var(--accent-border);
  color: var(--text-primary);
}
.anomali-ozet-cip--aktif i {
  color: var(--accent-text);
}
.anomali-filtreler {
  display: flex;
  align-items: flex-end;
  gap: 8px;
  flex-wrap: wrap;
}
.anomali-arama {
  flex: 1 1 240px;
  min-width: 180px;
  max-width: 380px;
}
.anomali-filtreler :deep(.p-inputtext) {
  min-height: var(--anomali-dokunma);
}
.anomali-filtre-grup {
  display: flex;
  flex-direction: column;
  gap: 3px;
  width: 140px;
  min-width: 0;
}
.anomali-filtre-grup--tur {
  width: 190px;
}
.anomali-filtre-grup--sorumlu {
  width: 160px;
}
.anomali-filtre-etiket {
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  color: var(--text-muted);
  letter-spacing: 0.02em;
}
.anomali-filtre-secim {
  width: 100%;
}
.anomali-filtreler :deep(.p-select) {
  width: 100%;
  min-height: var(--anomali-dokunma);
}
.anomali-filtreler :deep(.p-select-label) {
  padding: 7px 2px 7px 10px;
  font-size: var(--font-lg);
}
.anomali-filtreler :deep(.p-select-dropdown) {
  width: 1.75rem;
}
.anomali-gizle {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  min-height: var(--anomali-dokunma);
  font-size: var(--font-md);
  color: var(--text-secondary);
  cursor: pointer;
}
.anomali-filtre-temizle {
  min-height: var(--anomali-dokunma);
}
.anomali-liste-baslik {
  margin: 0;
}
.anomali-liste {
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-card);
  overflow: hidden;
}
.anomali-liste-ust {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  padding: 11px 14px;
  border-bottom: 1px solid var(--border);
}
.anomali-liste-adi {
  margin: 0;
  font-size: var(--font-lg);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
}
.anomali-liste-sol {
  display: flex;
  align-items: center;
  gap: 14px;
  flex-wrap: wrap;
  min-width: 0;
}
.anomali-gorunum {
  display: inline-flex;
  align-items: center;
  padding: 2px;
  border: 1px solid var(--border);
  border-radius: var(--radius-pill);
  background: var(--bg-muted);
}
.anomali-gorunum-sec {
  min-height: var(--anomali-dokunma);
  padding: 4px 12px;
  border: 0;
  border-radius: var(--radius-pill);
  background: transparent;
  color: var(--text-secondary);
  font: inherit;
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  cursor: pointer;
}
.anomali-gorunum-sec:hover {
  color: var(--text-primary);
}
.anomali-gorunum-sec--aktif {
  background: var(--bg-card);
  color: var(--text-primary);
  box-shadow: var(--shadow-kart);
}
.anomali-gorunum-sec:focus-visible {
  outline: 2px solid var(--accent-border);
  outline-offset: -2px;
}
.anomali-tumunu {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  min-height: var(--anomali-dokunma);
  font-size: var(--font-md);
  color: var(--text-secondary);
  cursor: pointer;
}
.anomali-liste-meta {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  margin: 0;
  font-size: var(--font-sm);
  color: var(--text-muted);
}
.anomali-son-tarama {
  display: inline-flex;
  align-items: center;
  gap: 5px;
}
.anomali-kayit-sayisi {
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
}
.anomali-sayfalama {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  padding: 10px 14px;
  border-top: 1px solid var(--border);
  background: var(--bg-muted);
}
.anomali-sayfa-bilgi {
  margin: 0;
  font-size: var(--font-sm);
  color: var(--text-muted);
}
.anomali-sayfa-kontroller {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}
.anomali-sayfa-boyut {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: var(--font-sm);
  color: var(--text-muted);
}
@layer app {
  .anomali-sayfa-boyut :deep(.app-select.p-select) {
    min-height: var(--anomali-dokunma) !important;
    font-size: var(--font-sm) !important;
  }
  .anomali-sayfa-boyut :deep(.app-select .p-select-label) {
    min-height: calc(var(--anomali-dokunma) - 2px);
    padding: 0 var(--space-3) !important;
    font-size: var(--font-sm) !important;
  }
  .anomali-sayfa-boyut :deep(.app-select .p-select-dropdown) {
    width: 32px !important;
    min-width: 32px !important;
  }
}
.anomali-sayfa-kontroller :deep(.p-button) {
  min-height: var(--anomali-dokunma);
}
.anomali-toplu-kapsam {
  color: var(--text-muted);
  font-weight: 400;
}
.anomali-tablo-sarmal {
  overflow-x: auto;
}
.anomali-tablo {
  width: 100%;
  border-collapse: collapse;
  table-layout: fixed;
}
.anomali-tablo th {
  padding: 9px 14px;
  text-align: left;
  font-size: var(--font-sm);
  font-weight: var(--weight-semibold);
  letter-spacing: 0.02em;
  color: var(--text-muted);
  background: var(--bg-muted);
  border-bottom: 1px solid var(--border);
}
.anomali-tablo td {
  padding: 11px 14px;
  font-size: var(--font-lg);
  color: var(--text-secondary);
  border-bottom: 1px solid var(--border);
  vertical-align: middle;
}
.anomali-tablo tbody tr:last-child td {
  border-bottom: 0;
}
.anomali-satir {
  cursor: pointer;
}
.anomali-satir:hover td,
.anomali-satir:focus-visible td {
  background: var(--bg-muted);
}
.anomali-satir:focus-visible {
  outline: 2px solid var(--accent-border);
  outline-offset: -2px;
}
.anomali-satir--gizlendi td {
  color: var(--text-muted);
}
.anomali-satir--secili td {
  background: var(--accent-soft);
}
.anomali-satir--secili:hover td {
  background: var(--accent-soft-strong);
}
.anomali-col-sec {
  width: 48px;
  text-align: center;
}
.anomali-sec-kutu {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: var(--anomali-dokunma);
  min-height: var(--anomali-dokunma);
  cursor: pointer;
}
.anomali-sorumlu {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  min-width: 0;
  max-width: 100%;
}
.anomali-avatar {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 24px;
  height: 24px;
  flex-shrink: 0;
  border-radius: 50%;
  background: var(--accent-soft);
  color: var(--accent-text);
  font-size: var(--font-2xs);
  font-weight: var(--weight-bold);
  letter-spacing: 0.02em;
}
.anomali-sorumlu-ad {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: var(--text-primary);
}
.anomali-sorumlu-bos {
  color: var(--text-muted);
  font-size: var(--font-md);
}
.anomali-hucre-bulgu {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}
.anomali-baslik-grup {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}
.anomali-baslik {
  color: var(--text-primary);
  font-weight: var(--weight-semibold);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.anomali-alt {
  display: block;
  font-size: var(--font-sm);
  color: var(--text-muted);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.anomali-mobil-kaynak {
  display: none;
}
.anomali-mobil-sorumlu {
  display: none;
}
.anomali-rozet,
.anomali-durum {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  flex-shrink: 0;
  min-height: 24px;
  padding: 3px 8px;
  border: 1px solid var(--border);
  border-radius: var(--radius-pill);
  font-size: var(--font-sm);
  font-weight: var(--weight-semibold);
  line-height: 1.2;
  white-space: nowrap;
}
.anomali-rozet-nokta {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: currentColor;
}
.anomali-rozet--yuksek {
  color: var(--danger-on-soft);
  background: var(--danger-soft);
  border-color: var(--danger-border);
}
.anomali-rozet--orta {
  color: var(--warning-on-soft);
  background: var(--warning-soft);
  border-color: var(--warning-border);
}
.anomali-rozet--dusuk {
  color: var(--info-on-soft);
  background: var(--info-soft);
  border-color: var(--info-border);
}
.anomali-durum--acik {
  color: var(--warning-on-soft);
  background: var(--warning-soft);
  border-color: var(--warning-border);
}
.anomali-durum--incelendi {
  color: var(--info-on-soft);
  background: var(--info-soft);
  border-color: var(--info-border);
}
.anomali-durum--gizlendi {
  color: var(--text-secondary);
  background: var(--bg-muted);
}
.anomali-durum--ertelendi {
  color: var(--accent-text);
  background: var(--accent-soft);
  border-color: var(--accent-border);
}
.anomali-durum-grup {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 4px;
}
.anomali-col-kaynak {
  width: 14%;
}
.anomali-col-sorumlu {
  width: 16%;
}
.anomali-col-tarih {
  width: 11%;
  white-space: nowrap;
}
.anomali-col-islem {
  width: 74px;
  text-align: right;
}
.anomali-vaka-sayisi {
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
}
.anomali-vaka-liste {
  display: flex;
  flex-direction: column;
}
.anomali-vaka {
  border-bottom: 1px solid var(--border);
}
.anomali-vaka:last-child {
  border-bottom: 0;
}
.anomali-vaka-ust {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  width: 100%;
  min-height: 64px;
  padding: 12px 14px;
  border: 0;
  background: transparent;
  color: inherit;
  text-align: left;
  cursor: pointer;
}
.anomali-vaka-ust:hover {
  background: var(--bg-muted);
}
.anomali-vaka-ust:focus-visible {
  outline: 2px solid var(--accent-border);
  outline-offset: -2px;
}
.anomali-vaka-ok {
  color: var(--text-muted);
  font-size: var(--font-xs);
}
.anomali-vaka-baslik-grup {
  display: flex;
  flex-direction: column;
  gap: 2px;
  flex: 1 1 220px;
  min-width: 0;
}
.anomali-vaka-cari {
  color: var(--text-primary);
  font-weight: var(--weight-semibold);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.anomali-vaka-alt {
  color: var(--text-muted);
  font-size: var(--font-sm);
}
.anomali-vaka-tutar {
  color: var(--text-primary);
  font-weight: var(--weight-semibold);
  white-space: nowrap;
}
.anomali-vaka-durumlar {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
}
.anomali-vaka-durum {
  padding: 2px 7px;
  border: 1px solid var(--border);
  border-radius: var(--radius-pill);
  font-size: var(--font-sm);
  font-weight: var(--weight-semibold);
  white-space: nowrap;
}
.anomali-vaka-durum--acik {
  color: var(--warning-on-soft);
  background: var(--warning-soft);
  border-color: var(--warning-border);
}
.anomali-vaka-durum--incelendi {
  color: var(--info-on-soft);
  background: var(--info-soft);
  border-color: var(--info-border);
}
.anomali-vaka-durum--ertelendi {
  color: var(--accent-text);
  background: var(--accent-soft);
  border-color: var(--accent-border);
}
.anomali-vaka-durum--gizlendi {
  color: var(--text-secondary);
  background: var(--bg-muted);
}
.anomali-vaka-sorumlular {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 4px;
  min-width: 0;
}
.anomali-vaka-sorumlu {
  padding: 2px 7px;
  border-radius: var(--radius-pill);
  background: var(--bg-muted);
  color: var(--text-secondary);
  font-size: var(--font-sm);
  white-space: nowrap;
}
.anomali-vaka-sorumlu--bos {
  color: var(--text-muted);
}
.anomali-vaka-uyeler {
  padding: 2px 14px 10px 38px;
  background: var(--bg-muted);
}
.anomali-vaka-tam-bilgi,
.anomali-vaka-yukleniyor {
  margin: 0;
  padding: 8px 0 4px;
  color: var(--text-muted);
  font-size: var(--font-sm);
}
.anomali-vaka-tam-bilgi {
  font-weight: var(--weight-semibold);
}
.anomali-vaka-uye {
  display: grid;
  grid-template-columns: minmax(0, 1.5fr) minmax(0, 1fr) auto auto auto;
  gap: 8px;
  align-items: center;
  width: 100%;
  min-height: var(--anomali-dokunma);
  padding: 8px 0;
  border: 0;
  border-top: 1px solid var(--border);
  background: transparent;
  color: inherit;
  text-align: left;
  cursor: pointer;
}
.anomali-vaka-uye:hover {
  background: var(--bg-card);
}
.anomali-vaka-uye:focus-visible {
  outline: 2px solid var(--accent-border);
  outline-offset: -2px;
}
.anomali-vaka-uye-baslik {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: var(--text-primary);
  font-weight: var(--weight-semibold);
}
.anomali-vaka-uye-meta {
  color: var(--text-muted);
  font-size: var(--font-sm);
  white-space: nowrap;
}
.anomali-vaka-uye-sorumlu {
  color: var(--text-secondary);
  font-size: var(--font-sm);
  white-space: nowrap;
}
.anomali-ac {
  display: inline-flex;
  align-items: center;
  justify-content: flex-end;
  gap: 5px;
  min-height: var(--anomali-dokunma);
  min-width: var(--anomali-dokunma);
  padding: 0 4px;
  border: 0;
  border-radius: var(--radius-sm);
  background: transparent;
  color: var(--accent-text);
  font: inherit;
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  cursor: pointer;
}
.anomali-ac:hover {
  background: var(--accent-soft);
}
.anomali-ac:focus-visible {
  outline: 2px solid var(--accent-border);
  outline-offset: -2px;
}
.anomali-iskelet {
  padding: 14px;
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-card);
}
.anomali-hata {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  padding: 14px 16px;
  border: 1px solid var(--danger-border);
  border-radius: var(--radius-lg);
  background: var(--danger-soft);
}
.anomali-hata-ikon {
  font-size: var(--font-2xl);
  color: var(--danger-on-soft);
}
.anomali-hata-metin {
  flex: 1 1 240px;
  min-width: 0;
}
.anomali-hata-baslik {
  margin: 0 0 2px;
  font-size: var(--font-lg);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
}
.anomali-hata p {
  margin: 0;
  color: var(--text-secondary);
  font-size: var(--font-md);
  line-height: 1.5;
}
.anomali-hata--satir {
  padding: 10px 14px;
}
.anomali-toplu-bar {
  display: grid;
  grid-template-columns: 1fr auto;
  align-items: center;
  gap: 8px 12px;
  padding: 10px 14px;
  border: 1px solid var(--accent-border);
  border-radius: var(--radius-lg);
  background: var(--accent-soft);
}
.anomali-toplu-sayi {
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  white-space: nowrap;
}
.anomali-toplu-temizle {
  justify-self: end;
  min-height: var(--anomali-dokunma);
}
.anomali-toplu-aksiyonlar {
  grid-column: 1 / -1;
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  min-width: 0;
}
.anomali-toplu-aksiyonlar :deep(.p-button) {
  min-height: var(--anomali-dokunma);
}
.anomali-ata-icerik {
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.anomali-ata-bos {
  margin: 0;
  color: var(--text-muted);
  font-size: var(--font-md);
}
.anomali-sorumlu-sec {
  width: 100%;
  min-height: 44px;
  padding: 8px 10px;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
  color: var(--text-primary);
  font: inherit;
  font-size: var(--font-lg);
}
.anomali-sorumlu-sec:focus-visible {
  outline: 2px solid var(--accent-border);
  outline-offset: -2px;
}
.anomali-sebep-icerik {
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.anomali-sebep-aciklama {
  margin: 0;
  color: var(--text-secondary);
  font-size: var(--font-lg);
  line-height: 1.5;
}
.anomali-sebep-bulgu {
  display: flex;
  align-items: center;
  gap: 6px;
  margin: 0;
  padding: 8px 10px;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-muted);
  color: var(--text-primary);
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
}
.anomali-sebep-bulgu i {
  color: var(--warning-on-soft);
}
.anomali-sebep-etiket {
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
}
.anomali-sebep-hata {
  margin: 0;
  color: var(--danger-on-soft);
  font-size: var(--font-md);
}
.anomali-sebep-aksiyon {
  min-height: 44px;
}
.anomali-sebep-aksiyon:disabled {
  opacity: 0.55;
}
.anomali-ertele-icerik {
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.anomali-ertele-mevcut {
  margin: 0;
  color: var(--text-muted);
  font-size: var(--font-md);
}
.anomali-ertele-secenekler {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px;
}
.anomali-ertele-secenekler :deep(.p-button) {
  min-height: 44px;
  justify-content: center;
}
.sr-only {
  position: absolute;
  width: 1px;
  height: 1px;
  padding: 0;
  margin: -1px;
  overflow: hidden;
  clip: rect(0, 0, 0, 0);
  white-space: nowrap;
  border: 0;
}
@media (max-width: 900px) {
  .anomali-tablo .anomali-col-kaynak {
    display: none;
  }
  .anomali-col-tarih {
    width: 96px;
  }
}
@media (max-width: 768px) {
  .anomaliler-page {
    gap: 8px;
  }
  .anomaliler-page :deep(.page-header) {
    margin-bottom: 10px;
  }
  .anomaliler-page :deep(.page-header-actions) {
    gap: 6px;
  }
  .anomaliler-page :deep(.anomali-ikon-buton) {
    width: var(--anomali-dokunma);
    min-width: var(--anomali-dokunma);
    padding: 0;
    justify-content: center;
  }
  .anomaliler-page :deep(.anomali-ikon-buton .p-button-label) {
    display: none;
  }
  .anomaliler-page :deep(.anomali-ikon-buton .p-button-icon) {
    margin: 0;
  }
  .anomali-ozet {
    display: grid;
    grid-template-columns: repeat(6, minmax(0, 1fr));
    gap: 4px;
  }
  .anomali-ozet-cip {
    grid-column: span 2;
    min-width: 0;
    gap: 4px;
    padding: 6px 8px;
    font-size: var(--font-sm);
  }
  .anomali-ozet-cip:nth-child(4),
  .anomali-ozet-cip:nth-child(5) {
    grid-column: span 3;
  }
  .anomali-ozet-cip i {
    display: none;
  }
  .anomali-ozet-deger {
    font-size: var(--font-lg);
  }
  .anomali-filtreler {
    gap: 6px;
  }
  .anomali-arama {
    flex: 1 1 100%;
    max-width: none;
  }
  .anomali-filtre-grup {
    flex: 1 1 22%;
    width: auto;
    min-width: 0;
  }
  .anomali-filtre-grup--tur {
    width: auto;
  }
  .anomali-filtre-grup--sorumlu {
    width: auto;
  }
  .anomali-filtre-secim {
    width: 100%;
  }
  .anomali-filtre-secim :deep(.p-select-label) {
    padding: 7px 4px;
    font-size: var(--font-sm);
  }
  .anomali-filtre-secim :deep(.p-select-dropdown) {
    width: 1.5rem;
  }
  .anomali-gizle {
    flex: 1 1 100%;
  }
  .anomali-filtre-temizle {
    flex: 0 0 auto;
  }
  .anomali-liste-ust {
    padding: 9px 12px;
  }
  .anomali-liste-sol {
    gap: 8px;
  }
  .anomali-sayfalama {
    padding: 9px 12px;
  }
  .anomali-sayfa-bilgi {
    flex: 1 1 100%;
  }
  .anomali-sayfa-kontroller {
    width: 100%;
    justify-content: space-between;
  }
  .anomali-tumunu {
    font-size: var(--font-sm);
  }
  .anomali-gorunum-sec {
    padding: 4px 9px;
    font-size: var(--font-sm);
  }
  .anomali-vaka-ust {
    display: grid;
    grid-template-columns: 18px 1fr auto;
    gap: 6px 8px;
    padding: 10px 12px;
  }
  .anomali-vaka-ok {
    grid-column: 1;
    grid-row: 1;
  }
  .anomali-vaka-baslik-grup {
    grid-column: 2;
    grid-row: 1;
    flex: none;
  }
  .anomali-vaka-tutar {
    grid-column: 3;
    grid-row: 1;
    justify-self: end;
    font-size: var(--font-md);
  }
  .anomali-vaka-ust > .anomali-rozet {
    grid-column: 2;
    grid-row: 2;
    justify-self: start;
  }
  .anomali-vaka-durumlar {
    grid-column: 2 / -1;
    grid-row: 3;
  }
  .anomali-vaka-sorumlular {
    grid-column: 2 / -1;
    grid-row: 4;
  }
  .anomali-vaka-uyeler {
    padding: 0 10px 8px 28px;
  }
  .anomali-vaka-uye {
    grid-template-columns: 1fr auto;
    gap: 4px 8px;
  }
  .anomali-vaka-uye-baslik {
    grid-column: 1;
    grid-row: 1;
  }
  .anomali-vaka-uye-meta {
    grid-column: 1;
    grid-row: 2;
    white-space: normal;
  }
  .anomali-vaka-uye .anomali-durum-grup {
    grid-column: 2;
    grid-row: 1;
    justify-self: end;
  }
  .anomali-vaka-uye-sorumlu {
    grid-column: 2;
    grid-row: 2;
    justify-self: end;
  }
  .anomali-toplu-bar {
    align-items: stretch;
    gap: 6px;
    padding: 9px 12px;
  }
  .anomali-toplu-aksiyonlar {
    display: flex;
    flex-wrap: nowrap;
    overflow-x: auto;
    gap: 6px;
    padding-bottom: 2px;
  }
  .anomali-toplu-aksiyonlar :deep(.p-button) {
    flex: 0 0 auto;
    width: auto;
  }
  .anomali-tablo,
  .anomali-tablo tbody,
  .anomali-tablo tr,
  .anomali-tablo td {
    display: block;
    width: 100%;
  }
  .anomali-tablo thead {
    display: none;
  }
  .anomali-tablo tr {
    position: relative;
    padding: 10px 12px 10px 14px;
    border-bottom: 1px solid var(--border);
  }
  .anomali-tablo tbody tr:last-child {
    border-bottom: 0;
  }
  .anomali-tablo td {
    padding: 0;
    border: 0;
  }
  .anomali-tablo .anomali-col-sec {
    position: absolute;
    top: 4px;
    left: 2px;
    width: auto;
    padding: 0;
    text-align: left;
  }
  .anomali-tablo .anomali-hucre-bulgu {
    display: flex;
    align-items: flex-start;
    gap: 8px;
    padding-right: 54px;
    padding-left: 38px;
  }
  .anomali-baslik-grup {
    flex: 1;
    min-width: 0;
  }
  .anomali-rozet {
    margin-top: 1px;
  }
  .anomali-baslik {
    white-space: normal;
  }
  .anomali-alt {
    white-space: normal;
  }
  .anomali-mobil-kaynak,
  .anomali-mobil-sorumlu {
    display: inline;
  }
  .anomali-tablo .anomali-col-tarih,
  .anomali-tablo .anomali-col-sorumlu {
    display: none;
  }
  .anomali-tablo .anomali-col-durum {
    margin-top: 7px;
    padding-left: 38px;
  }
  .anomali-tablo .anomali-col-durum .anomali-durum {
    min-height: 22px;
  }
  .anomali-tablo .anomali-ac {
    position: absolute;
    top: 50%;
    right: 4px;
    transform: translateY(-50%);
    min-width: var(--anomali-dokunma);
  }
  .anomali-tablo .anomali-ac span {
    display: none;
  }
}
@media (prefers-reduced-motion: reduce) {
  .anomali-ozet-cip {
    transition: none;
  }
}
</style>
