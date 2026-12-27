<template>
  <div class="irsaliye-sayfasi">
    <PageHeader
      :title="t('irsaliyeler.title')"
      :description="t('irsaliyeler.altBaslik')"
      icon="pi pi-truck"
    >
      <template #actions>
        <Button
          :label="t('irsaliyeler.yeniIrsaliye')"
          icon="pi pi-plus"
          @click="dialogAc()"
        />
        <Button
          :label="t('irsaliyeler.excel')"
          icon="pi pi-file-excel"
          class="p-button-outlined p-button-sm"
          :loading="listeExcelYukleniyor"
          @click="listeExcelIndir"
        />
      </template>
    </PageHeader>

    <!-- Ozet seridi: bilgi verir, tiklaninca ayni listeyi filtreler. -->
    <div
      class="kpi-serit"
      role="group"
      :aria-label="t('irsaliyeler.kpiOzet')"
    >
      <template v-if="ozetIskelet">
        <div
          v-for="i in 4"
          :key="i"
          class="kpi-iskelet"
        >
          <SkeletonLoader height="72px" />
        </div>
      </template>
      <template v-else>
        <KpiKart
          :baslik="t('irsaliyeler.kpiHazirlanan')"
          :deger="ozet.hazirlanan"
          ikon="pi pi-box"
          ton="uyari"
          :para-birimi="false"
          :compact="mobil"
          class="kpi-tiklanabilir"
          :class="{ 'kpi-secili': aktifSekme === 1 }"
          role="button"
          tabindex="0"
          :aria-pressed="aktifSekme === 1"
          :title="t('irsaliyeler.kpiFiltreIpucu')"
          @click="sekmeSec(1)"
          @keydown.enter="sekmeSec(1)"
          @keydown.space.prevent="sekmeSec(1)"
        />
        <KpiKart
          :baslik="t('irsaliyeler.kpiSevkEdilen')"
          :deger="ozet.sevkEdilen"
          ikon="pi pi-send"
          ton="bilgi"
          :para-birimi="false"
          :compact="mobil"
          class="kpi-tiklanabilir"
          :class="{ 'kpi-secili': aktifSekme === 2 }"
          role="button"
          tabindex="0"
          :aria-pressed="aktifSekme === 2"
          :title="t('irsaliyeler.kpiFiltreIpucu')"
          @click="sekmeSec(2)"
          @keydown.enter="sekmeSec(2)"
          @keydown.space.prevent="sekmeSec(2)"
        />
        <KpiKart
          :baslik="t('irsaliyeler.kpiTeslimEdilen')"
          :deger="ozet.teslimEdilenBuAy"
          ikon="pi pi-check-circle"
          ton="basari"
          :para-birimi="false"
          :compact="mobil"
          class="kpi-tiklanabilir"
          :class="{ 'kpi-secili': aktifSekme === 3 }"
          role="button"
          tabindex="0"
          :aria-pressed="aktifSekme === 3"
          :title="t('irsaliyeler.kpiFiltreIpucu')"
          @click="sekmeSec(3)"
          @keydown.enter="sekmeSec(3)"
          @keydown.space.prevent="sekmeSec(3)"
        />
        <KpiKart
          :baslik="t('irsaliyeler.kpiFaturasiz')"
          :deger="ozet.faturasiz"
          ikon="pi pi-file-excel"
          ton="tehlike"
          :para-birimi="false"
          :compact="mobil"
          class="kpi-tiklanabilir"
          :class="{ 'kpi-secili': faturasiz }"
          role="button"
          tabindex="0"
          :aria-pressed="faturasiz"
          :title="t('irsaliyeler.kpiFiltreIpucu')"
          @click="faturasizSec(true)"
          @keydown.enter="faturasizSec(true)"
          @keydown.space.prevent="faturasizSec(true)"
        />
      </template>
    </div>

    <!-- Durum segmenti: durum sekmeleri artik ince bir filtre cubugu. -->
    <div class="durum-cubugu">
      <div
        class="durum-segment"
        role="group"
        :aria-label="t('irsaliyeler.durumFiltresi')"
      >
        <button
          v-for="sekme in sekmeler"
          :key="sekme.index"
          type="button"
          class="segment-btn"
          :class="{ 'segment-btn--aktif': aktifSekme === sekme.index }"
          :aria-pressed="aktifSekme === sekme.index"
          @click="sekmeSec(sekme.index)"
        >
          {{ sekme.label }}
        </button>
      </div>
      <button
        type="button"
        class="faturasiz-cip"
        :aria-pressed="faturasiz"
        :title="t('irsaliyeler.faturasizFiltre')"
        @click="faturasizSec(!faturasiz)"
      >
        <i
          class="pi pi-file-excel"
          aria-hidden="true"
        />
        {{ t('irsaliyeler.faturasiz') }}
      </button>
    </div>

    <!-- Aktif filtreler: tek satirda okunur, tek tek kaldirilabilir. -->
    <div
      v-if="aktifFiltreler.length"
      class="aktif-filtreler"
    >
      <span class="af-etiket">{{ t('irsaliyeler.aktifFiltreler') }}</span>
      <button
        v-for="f in aktifFiltreler"
        :key="f.anahtar"
        type="button"
        class="af-cip"
        @click="filtreKaldir(f.anahtar)"
      >
        <span class="af-metin">{{ f.metin }}</span>
        <i
          class="pi pi-times"
          aria-hidden="true"
        />
        <span class="sr-only">{{ t('irsaliyeler.filtreKaldir') }}</span>
      </button>
    </div>

    <!-- Yapiskan arac cubugu: arama + filtre + toplu islem tek satirda. -->
    <div
      class="irsaliye-arac filtre-kart"
      :class="{ 'irsaliye-arac--acik': mobilFiltreAcik }"
    >
      <div class="arac-ust">
        <IconField class="filtre-arama">
          <InputIcon class="pi pi-search" />
          <InputText
            v-model="q"
            :placeholder="t('irsaliyeler.aramaPlaceholder')"
            :aria-label="t('irsaliyeler.aramaPlaceholder')"
            @input="aramaDegisti"
          />
        </IconField>
        <Button
          class="mobil-filtre-ac"
          :class="{ 'mobil-filtre-ac--aktif': mobilFiltreAcik }"
          :label="t('irsaliyeler.filtreler')"
          icon="pi pi-filter"
          outlined
          size="small"
          aria-controls="irsaliye-filtreler"
          :aria-expanded="mobilFiltreAcik"
          @click="mobilFiltreAcik = !mobilFiltreAcik"
        />
        <span class="arac-bosluk" />
        <span
          v-if="secili.length"
          class="toplu-sayi"
        >
          <i
            class="pi pi-check-square"
            aria-hidden="true"
          />
          {{ t('irsaliyeler.seciliAdet', { n: secili.length }) }}
          <button
            type="button"
            class="toplu-temizle"
            @click="secimDegisti([])"
          >
            {{ t('common.clearSelection') }}
          </button>
        </span>
        <Button
          :label="t('irsaliyeler.topluFatura')"
          icon="pi pi-file"
          size="small"
          class="toplu-btn"
          :disabled="!topluUygun"
          :aria-describedby="topluUygun ? undefined : 'toplu-fatura-neden'"
          @click="topluFaturaAc"
        />
        <span
          v-if="farkliCari"
          id="toplu-fatura-neden"
          class="toplu-uyari"
          role="alert"
        >
          <i
            class="pi pi-exclamation-triangle"
            aria-hidden="true"
          />
          {{ t('irsaliyeler.topluFarkliCari') }}
        </span>
        <span
          v-else-if="!secili.length"
          id="toplu-fatura-neden"
          class="toplu-neden"
        >
          {{ t('irsaliyeler.topluSecimYok') }}
        </span>
        <Button
          icon="pi pi-refresh"
          :aria-label="t('common.refresh')"
          class="p-button-text p-button-sm"
          :loading="yukleniyor"
          @click="yenidenYukle"
        />
      </div>
      <div
        id="irsaliye-filtreler"
        class="arac-filtreler"
      >
        <Dropdown
          v-model="cariId"
          :options="cariler"
          option-label="ad"
          option-value="id"
          filter
          show-clear
          class="arac-secim"
          :placeholder="t('irsaliyeler.cariHesap')"
          :aria-label="t('irsaliyeler.cariHesap')"
          @change="filtreDegisti"
        />
        <Dropdown
          v-model="tur"
          :options="turSecenekleri"
          option-label="label"
          option-value="value"
          show-clear
          class="arac-secim"
          :placeholder="t('irsaliyeler.tur')"
          :aria-label="t('irsaliyeler.tur')"
          @change="filtreDegisti"
        />
        <Dropdown
          v-model="durumFiltre"
          :options="durumSecenekleri"
          option-label="label"
          option-value="value"
          show-clear
          class="arac-secim"
          :placeholder="t('common.status')"
          :aria-label="t('common.status')"
          @change="durumDegisti"
        />
        <DatePicker
          v-model="baslangic"
          date-format="dd.mm.yy"
          show-clear
          class="arac-tarih"
          :placeholder="t('irsaliyeler.baslangic')"
          :aria-label="t('irsaliyeler.baslangic')"
          @date-select="filtreDegisti"
          @clear-click="filtreDegisti"
        />
        <DatePicker
          v-model="bitis"
          date-format="dd.mm.yy"
          show-clear
          class="arac-tarih"
          :placeholder="t('irsaliyeler.bitis')"
          :aria-label="t('irsaliyeler.bitis')"
          @date-select="filtreDegisti"
          @clear-click="filtreDegisti"
        />
        <Button
          v-if="filtreVar"
          :label="t('irsaliyeler.filtreTemizle')"
          icon="pi pi-filter-slash"
          class="p-button-text p-button-sm"
          @click="filtreTemizle"
        />
      </div>
    </div>

    <p
      class="sr-only"
      aria-live="polite"
    >
      {{ listeDuyuru }}
    </p>

    <ListeDurumu
      v-if="listeHata"
      yuzey
      :hata="listeHata"
      :yeniden-dene="listeYukle"
    />

    <div
      v-if="listeIskelet"
      class="tablo-iskelet"
      role="status"
      :aria-label="t('common.loading')"
    >
      <div class="iskelet-baslik" />
      <SkeletonLoader
        :count="6"
        height="44px"
      />
    </div>

    <div
      v-if="!listeIskelet && !(listeHata && !list.length)"
      class="irsaliye-masa"
    >
      <AppDataTable
        :value="list"
        lazy
        data-key="id"
        selection-mode="multiple"
        :selection="secili"
        :total-records="toplam"
        :rows="boyut"
        :loading="yukleniyor"
        :secim-cubugu="false"
        striped-rows
        gorunum-anahtari="irsaliye-listesi"
        :empty-message="bosDurum.baslik"
        @page="sayfaDegisti"
        @sort="siralaDegisti"
        @update:selection="secimDegisti"
      >
        <template #empty>
          <EmptyState
            v-if="!yukleniyor"
            :message="bosDurum.baslik"
            :sub-message="bosDurum.ipucu"
            illustrasyon="liste"
            icon="pi pi-truck"
          >
            <template #action>
              <div class="bos-eylemler">
                <Button
                  :label="t('irsaliyeler.yeniIrsaliye')"
                  icon="pi pi-plus"
                  class="bos-eylem"
                  @click="dialogAc()"
                />
                <Button
                  v-if="filtreVar"
                  :label="t('irsaliyeler.filtreTemizle')"
                  icon="pi pi-filter-slash"
                  class="p-button-text p-button-sm"
                  @click="filtreTemizle"
                />
              </div>
            </template>
          </EmptyState>
        </template>

        <Column
          selection-mode="multiple"
          style="width: 3rem"
        />
        <Column
          field="irsaliyeNo"
          :header="t('irsaliyeler.irsaliyeNo')"
          sortable
          style="min-width: 124px"
        >
          <template #body="{ data }">
            <div class="irs-no">
              <span class="irs-no-deger">{{ data.irsaliyeNo }}</span>
              <span
                class="irs-tur"
                :class="data.tur === 'ALIS' ? 'irs-tur--alis' : 'irs-tur--satis'"
              >
                {{ data.tur === 'ALIS' ? t('irsaliyeler.turAlis') : t('irsaliyeler.turSatis') }}
              </span>
            </div>
          </template>
        </Column>
        <Column
          field="tarih"
          :header="t('common.date')"
          sortable
          class="kolon-tarih"
          style="width: 96px"
        >
          <template #body="{ data }">
            {{ tarih(data.tarih) }}
          </template>
        </Column>
        <Column
          field="cariHesapAdi"
          :header="t('irsaliyeler.cariHesap')"
          style="min-width: 128px"
        >
          <template #body="{ data }">
            <div class="cari-hucre">
              <span class="cari-ad">{{ data.cariHesapAdi || '-' }}</span>
              <span
                v-if="aracBilgisi(data)"
                class="cari-detay"
              >{{ aracBilgisi(data) }}</span>
            </div>
          </template>
        </Column>
        <Column
          :header="t('irsaliyeler.asama')"
          style="width: 128px"
        >
          <template #body="{ data }">
            <AsamaIlerleme
              :adimlar="asamaAdimlari(data)"
              :iptal="data.durum === 'IPTAL'"
            />
          </template>
        </Column>
        <Column
          field="durum"
          :header="t('common.status')"
          sortable
          style="width: 106px"
        >
          <template #body="{ data }">
            <Tag
              :value="durumAdi(data.durum)"
              :severity="durumSeverity(data.durum)"
            />
          </template>
        </Column>
        <Column
          :header="t('irsaliyeler.fatura')"
          style="width: 100px"
        >
          <template #body="{ data }">
            <router-link
              v-if="data.faturaId"
              class="fatura-baglanti"
              :to="`/faturalar/${data.faturaId}`"
            >
              {{ data.faturaNumarasi || `#${data.faturaId}` }}
            </router-link>
            <Tag
              v-else
              :value="t('irsaliyeler.faturasiz')"
              severity="danger"
            />
          </template>
        </Column>
        <Column
          :header="t('irsaliyeler.islem')"
          style="width: 148px"
        >
          <template #body="{ data }">
            <div class="satir-islemler">
              <Button
                v-if="siradakiAdim(data)"
                :label="siradakiAdim(data).etiket"
                :aria-label="`${t('irsaliyeler.siradakiAdim')}: ${siradakiAdim(data).etiket}`"
                :icon="siradakiAdim(data).ikon"
                class="p-button-sm p-button-outlined satir-adim"
                :title="`${t('irsaliyeler.siradakiAdim')}: ${siradakiAdim(data).etiket}`"
                @click.stop="siradakiAdim(data).islem()"
              />
              <SatirEylemleri
                :baslik="data.irsaliyeNo"
                :gorunur="{ duzenle: false, cogalt: false, sil: false }"
                :items="satirEylemleri(data, { siradakiHaric: true })"
              />
            </div>
          </template>
        </Column>
      </AppDataTable>
    </div>

    <!-- Mobil kart gorunumu: kimlik + asama + birincil aksiyon. -->
    <div class="irsaliye-mobil">
      <div
        v-if="listeIskelet"
        class="mobil-iskelet"
        role="status"
        :aria-label="t('common.loading')"
      >
        <SkeletonLoader
          :count="4"
          height="104px"
        />
      </div>
      <div
        v-else-if="!list.length"
        class="liste-bos-kart"
      >
        <EmptyState
          icon="pi pi-truck"
          illustrasyon="liste"
          :message="bosDurum.baslik"
          :sub-message="bosDurum.ipucu"
        >
          <template #action>
            <div class="bos-eylemler">
              <Button
                :label="t('irsaliyeler.yeniIrsaliye')"
                icon="pi pi-plus"
                class="bos-eylem"
                @click="dialogAc()"
              />
              <Button
                v-if="filtreVar"
                :label="t('irsaliyeler.filtreTemizle')"
                icon="pi pi-filter-slash"
                class="p-button-text p-button-sm"
                @click="filtreTemizle"
              />
            </div>
          </template>
        </EmptyState>
      </div>
      <div
        v-for="kayit in list"
        :key="kayit.id"
        class="irs-mobil-kart"
        @click="detayAc(kayit)"
      >
        <div class="im-ust">
          <div class="im-kimlik">
            <button
              type="button"
              class="im-no"
              :aria-label="`${t('irsaliyeler.detay')}: ${kayit.irsaliyeNo}`"
              @click.stop="detayAc(kayit)"
            >
              {{ kayit.irsaliyeNo }}
            </button>
            <span class="im-cari">{{ kayit.cariHesapAdi || '-' }}</span>
          </div>
          <Tag
            :value="durumAdi(kayit.durum)"
            :severity="durumSeverity(kayit.durum)"
          />
        </div>
        <AsamaIlerleme
          :adimlar="asamaAdimlari(kayit)"
          :iptal="kayit.durum === 'IPTAL'"
          :bos-etiket="t('irsaliyeler.durumTaslak')"
          etiketli
        />
        <div class="im-satir">
          <span>
            <i
              class="pi pi-calendar"
              aria-hidden="true"
            />
            {{ tarih(kayit.tarih) }}
          </span>
          <span v-if="aracBilgisi(kayit)">
            <i
              class="pi pi-car"
              aria-hidden="true"
            />
            {{ aracBilgisi(kayit) }}
          </span>
        </div>
        <div class="im-satir">
          <router-link
            v-if="kayit.faturaId"
            class="fatura-baglanti"
            :to="`/faturalar/${kayit.faturaId}`"
            @click.stop
          >
            {{ kayit.faturaNumarasi || `#${kayit.faturaId}` }}
          </router-link>
          <Tag
            v-else
            :value="t('irsaliyeler.faturasiz')"
            severity="danger"
          />
        </div>
        <div class="im-eylemler">
          <Button
            v-if="siradakiAdim(kayit)"
            :label="siradakiAdim(kayit).etiket"
            :icon="siradakiAdim(kayit).ikon"
            class="im-birincil"
            @click.stop="siradakiAdim(kayit).islem()"
          />
          <SatirEylemleri
            :baslik="kayit.irsaliyeNo"
            :gorunur="{ duzenle: false, cogalt: false, sil: false }"
            :items="satirEylemleri(kayit, { siradakiHaric: true })"
            @click.stop
          />
        </div>
      </div>
    </div>

    <IrsaliyeDetayDrawer
      v-model:visible="detayDrawer"
      :kayit="detayKayit"
      :gecmis="detayKayit?.gecmis || []"
      :gecmis-yukleniyor="detayYukleniyor"
      @duzenle="drawerDuzenle"
      @hazirla="hazirlaAc"
      @sevk="drawerSevk"
      @teslim="drawerTeslim"
      @sevki-geri-al="sevkiGeriAlAc"
      @iptal="iptalAc"
      @faturaya-donustur="faturayaDonusturAc"
    />

    <AppDialog
      v-model:visible="dialog"
      :header="dialogHeader"
      modal
      size="md"
    >
      <div class="form-grid">
        <h4>{{ t('irsaliyeler.temelBilgiler') }}</h4>
        <div class="field-row">
          <div class="field">
            <label>{{ t('irsaliyeler.irsaliyeNoZorunlu') }}</label>
            <InputText
              v-model="form.irsaliyeNo"
              class="w-full"
            />
          </div>
          <div class="field">
            <label>{{ t('common.date') }}</label>
            <DatePicker
              v-model="form.tarih"
              date-format="dd.mm.yy"
              class="w-full"
            />
          </div>
        </div>
        <div class="field-row">
          <div class="field">
            <label>{{ t('irsaliyeler.cariHesapZorunlu') }}</label>
            <Dropdown
              v-model="form.cariHesapId"
              :options="cariler"
              option-label="ad"
              option-value="id"
              filter
              :placeholder="t('irsaliyeler.cariSecin')"
              class="w-full"
            />
          </div>
          <div class="field">
            <label>{{ t('irsaliyeler.tur') }}</label>
            <Dropdown
              v-model="form.tur"
              :options="turSecenekleri"
              option-label="label"
              option-value="value"
              class="w-full"
            />
          </div>
        </div>
        <div class="field-row">
          <div class="field">
            <label>{{ t('irsaliyeler.depo') }}</label>
            <Dropdown
              v-model="form.depoId"
              :options="depolar"
              option-label="ad"
              option-value="id"
              filter
              show-clear
              :placeholder="t('irsaliyeler.depoSecin')"
              class="w-full"
            />
          </div>
          <div class="field">
            <label>{{ t('irsaliyeler.siparisOpsiyonel') }}</label>
            <Dropdown
              v-model="form.siparisId"
              :options="siparisler"
              option-label="siparisNo"
              option-value="id"
              filter
              show-clear
              :placeholder="t('irsaliyeler.siparisBagla')"
              class="w-full"
            />
          </div>
        </div>
        <div class="field">
          <label>{{ t('common.description') }}</label>
          <Textarea
            v-model="form.aciklama"
            rows="2"
            class="w-full"
          />
        </div>

        <h4>{{ t('irsaliyeler.sevkAlanlari') }}</h4>
        <small class="muted">{{ t('irsaliyeler.sevkAlanlariIpucu') }}</small>
        <div class="field-row">
          <div class="field">
            <label>{{ t('irsaliyeler.plaka') }}</label>
            <InputText
              v-model="form.plaka"
              class="w-full"
            />
          </div>
          <div class="field">
            <label>{{ t('irsaliyeler.sofor') }}</label>
            <Dropdown
              v-model="form.soforId"
              :options="soforler"
              option-label="ad"
              option-value="id"
              filter
              show-clear
              :placeholder="t('irsaliyeler.soforSecin')"
              class="w-full"
            />
          </div>
        </div>
        <div class="field-row">
          <div class="field">
            <label>{{ t('irsaliyeler.tasiyiciFirma') }}</label>
            <InputText
              v-model="form.tasiyiciFirma"
              class="w-full"
            />
          </div>
          <div class="field">
            <label>{{ t('irsaliyeler.teslimatAdresi') }}</label>
            <InputText
              v-model="form.teslimatAdresi"
              class="w-full"
              :placeholder="t('irsaliyeler.teslimatAdresiIpucu')"
            />
          </div>
        </div>
        <div class="field-row">
          <div class="field">
            <label>{{ t('irsaliyeler.koliAdedi') }}</label>
            <InputNumber
              v-model="form.koliAdedi"
              :min="0"
              class="w-full"
            />
          </div>
          <div class="field">
            <label>{{ t('irsaliyeler.desi') }}</label>
            <InputNumber
              v-model="form.desi"
              :min="0"
              :min-fraction-digits="0"
              :max-fraction-digits="2"
              class="w-full"
            />
          </div>
          <div class="field">
            <label>{{ t('irsaliyeler.brutKg') }}</label>
            <InputNumber
              v-model="form.brutKg"
              :min="0"
              :min-fraction-digits="0"
              :max-fraction-digits="2"
              class="w-full"
            />
          </div>
        </div>

        <div class="kalem-baslik">
          <h4>{{ t('irsaliyeler.kalemler') }}</h4>
          <Button
            icon="pi pi-camera"
            :label="t('irsaliyeler.barkod')"
            class="p-button-sm p-button-outlined"
            @click="barkodAcik = true"
          />
        </div>
        <small class="kalem-ipucu">{{ t('irsaliyeler.fiyatIpucu') }}</small>
        <div
          v-for="(k, i) in form.kalemler"
          :key="i"
          class="kalem-kart"
        >
          <div class="kalem-kart-ust">
            <div class="kalem-alan kalem-alan-urun">
              <label :for="`irsaliye-kalem-urun-${i}`">{{ t('irsaliyeler.urun') }}</label>
              <Dropdown
                v-model="k.stokId"
                :input-id="`irsaliye-kalem-urun-${i}`"
                :options="stoklar"
                option-label="ad"
                option-value="id"
                filter
                class="w-full"
                :placeholder="t('irsaliyeler.urunSecin')"
                @change="stokSecildi(k)"
              />
            </div>
            <Button
              icon="pi pi-trash"
              :aria-label="t('common.delete')"
              class="p-button-text p-button-danger p-button-sm kalem-sil"
              @click="form.kalemler.splice(i, 1)"
            />
          </div>
          <div class="kalem-alanlar">
            <div class="kalem-alan">
              <label :for="`irsaliye-kalem-miktar-${i}`">{{ t('irsaliyeler.miktar') }}</label>
              <InputNumber
                v-model="k.miktar"
                :input-id="`irsaliye-kalem-miktar-${i}`"
                :min="0"
                class="w-full"
              />
            </div>
            <div class="kalem-alan">
              <label :for="`irsaliye-kalem-birim-${i}`">{{ t('irsaliyeler.birim') }}</label>
              <InputText
                :id="`irsaliye-kalem-birim-${i}`"
                v-model="k.birim"
                class="w-full"
                :placeholder="t('irsaliyeler.birim')"
              />
            </div>
            <div class="kalem-alan">
              <label :for="`irsaliye-kalem-fiyat-${i}`">{{ t('irsaliyeler.birimFiyat') }}</label>
              <!-- Bos/0 birakilirsa gonderimde null olur ve backend stok kartindaki
                   fiyati anlik goruntu olarak yazar (0 gonderilirse 0 yazilir). -->
              <InputNumber
                v-model="k.birimFiyat"
                :input-id="`irsaliye-kalem-fiyat-${i}`"
                :min="0"
                :min-fraction-digits="2"
                :max-fraction-digits="2"
                :placeholder="fiyatIpucu(k)"
                class="w-full kalem-sayi"
              />
            </div>
            <div class="kalem-alan">
              <label :for="`irsaliye-kalem-kdv-${i}`">{{ t('irsaliyeler.kdvOrani') }}</label>
              <InputNumber
                v-model="k.kdvOrani"
                :input-id="`irsaliye-kalem-kdv-${i}`"
                :min="0"
                :max="100"
                :min-fraction-digits="0"
                :max-fraction-digits="2"
                suffix=" %"
                :placeholder="kdvIpucu(k)"
                class="w-full kalem-sayi"
              />
            </div>
          </div>
        </div>
        <Button
          :label="t('irsaliyeler.kalemEkle')"
          icon="pi pi-plus"
          class="p-button-sm p-button-text kalem-ekle"
          @click="kalemEkle"
        />

        <div
          v-if="onizlemeKalemler.length"
          class="kalem-toplam"
          role="group"
          :aria-label="t('irsaliyeler.toplamOnizleme')"
        >
          <div class="kalem-toplam-baslik">
            {{ t('irsaliyeler.toplamOnizleme') }}
          </div>
          <div class="kalem-toplam-satir">
            <span>{{ t('irsaliyeler.araToplam') }}</span>
            <span class="kalem-toplam-deger">{{ formatCurrency(onizleme.araToplam) }}</span>
          </div>
          <div class="kalem-toplam-satir">
            <span>{{ t('irsaliyeler.kdvTutari') }}</span>
            <span class="kalem-toplam-deger">{{ formatCurrency(onizleme.kdv) }}</span>
          </div>
          <div class="kalem-toplam-satir kalem-toplam-genel">
            <span>{{ t('irsaliyeler.genelToplam') }}</span>
            <span class="kalem-toplam-deger">{{ formatCurrency(onizleme.genelToplam) }}</span>
          </div>
        </div>
      </div>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          @click="dialog = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="kaydediliyor"
          @click="kaydet"
        />
      </template>
    </AppDialog>

    <AppDialog
      v-model:visible="sevkDialog"
      :header="t('irsaliyeler.sevkBaslik')"
      modal
      size="sm"
    >
      <p
        v-if="sevkHedef"
        class="dialog-ozet"
      >
        {{ sevkHedef.irsaliyeNo }} · {{ sevkHedef.cariHesapAdi }}
      </p>
      <div class="form-grid">
        <div class="field-row">
          <div class="field">
            <label>{{ t('irsaliyeler.plaka') }}</label>
            <InputText
              v-model="sevkForm.plaka"
              class="w-full"
            />
          </div>
          <div class="field">
            <label>{{ t('irsaliyeler.sofor') }} *</label>
            <Dropdown
              v-model="sevkForm.soforId"
              :options="soforler"
              option-label="ad"
              option-value="id"
              filter
              class="w-full"
              :placeholder="t('irsaliyeler.soforSecin')"
            />
          </div>
        </div>
        <div class="field">
          <label>{{ t('irsaliyeler.tasiyiciFirma') }}</label>
          <InputText
            v-model="sevkForm.tasiyiciFirma"
            class="w-full"
          />
        </div>
        <div class="field">
          <label>{{ t('irsaliyeler.teslimatAdresi') }}</label>
          <Textarea
            v-model="sevkForm.teslimatAdresi"
            rows="2"
            class="w-full"
            :placeholder="t('irsaliyeler.teslimatAdresiIpucu')"
          />
        </div>
        <div class="field-row">
          <div class="field">
            <label>{{ t('irsaliyeler.koliAdedi') }}</label>
            <InputNumber
              v-model="sevkForm.koliAdedi"
              :min="0"
              class="w-full"
            />
          </div>
          <div class="field">
            <label>{{ t('irsaliyeler.desi') }}</label>
            <InputNumber
              v-model="sevkForm.desi"
              :min="0"
              :min-fraction-digits="0"
              :max-fraction-digits="2"
              class="w-full"
            />
          </div>
          <div class="field">
            <label>{{ t('irsaliyeler.brutKg') }}</label>
            <InputNumber
              v-model="sevkForm.brutKg"
              :min="0"
              :min-fraction-digits="0"
              :max-fraction-digits="2"
              class="w-full"
            />
          </div>
        </div>
        <small
          v-if="sevkHata"
          class="alan-hatasi"
          role="alert"
        >{{ sevkHata }}</small>
      </div>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          @click="sevkDialog = false"
        />
        <Button
          :label="t('irsaliyeler.sevkEt')"
          icon="pi pi-send"
          :loading="islemde"
          @click="sevkKaydet"
        />
      </template>
    </AppDialog>

    <AppDialog
      v-model:visible="teslimDialog"
      :header="t('irsaliyeler.teslimBaslik')"
      modal
      size="xs"
    >
      <p
        v-if="teslimHedef"
        class="dialog-ozet"
      >
        {{ teslimHedef.irsaliyeNo }} · {{ teslimHedef.cariHesapAdi }}
      </p>
      <div class="form-grid">
        <div class="field">
          <label>{{ t('irsaliyeler.teslimAlan') }} *</label>
          <InputText
            v-model="teslimForm.teslimAlan"
            class="w-full"
          />
        </div>
        <div class="field">
          <label>{{ t('irsaliyeler.teslimTarihi') }}</label>
          <DatePicker
            v-model="teslimForm.teslimTarihi"
            show-time
            hour-format="24"
            date-format="dd.mm.yy"
            class="w-full"
          />
        </div>
        <small
          v-if="teslimHata"
          class="alan-hatasi"
          role="alert"
        >{{ teslimHata }}</small>
      </div>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          @click="teslimDialog = false"
        />
        <Button
          :label="t('irsaliyeler.teslimEt')"
          icon="pi pi-check"
          severity="success"
          :loading="islemde"
          @click="teslimKaydet"
        />
      </template>
    </AppDialog>

    <AppDialog
      v-model:visible="iptalDialog"
      :header="t('irsaliyeler.iptalBaslik')"
      modal
      size="xs"
    >
      <p
        v-if="iptalHedef"
        class="dialog-ozet"
      >
        {{ iptalHedef.irsaliyeNo }} · {{ iptalHedef.cariHesapAdi }}
      </p>
      <p class="iptal-uyari">
        <i class="pi pi-exclamation-triangle" /> {{ t('irsaliyeler.iptalUyari') }}
      </p>
      <Textarea
        v-model="iptalAciklama"
        rows="3"
        class="w-full"
        :placeholder="t('irsaliyeler.iptalAciklamaPlaceholder')"
      />
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          @click="iptalDialog = false"
        />
        <Button
          :label="t('irsaliyeler.iptalEt')"
          icon="pi pi-times"
          severity="danger"
          :loading="islemde"
          @click="iptalKaydet"
        />
      </template>
    </AppDialog>

    <AppDialog
      v-model:visible="sonucDialog"
      :header="t('irsaliyeler.topluSonucBaslik')"
      modal
      size="sm"
    >
      <p class="dialog-ozet">
        {{ t('irsaliyeler.topluSonucOzet', { basarili: sonuc.basarili?.length || 0, atlanan: sonuc.atlanan?.length || 0 }) }}
      </p>
      <h4>{{ t('irsaliyeler.topluBasarili') }}</h4>
      <ul
        v-if="sonuc.basarili?.length"
        class="sonuc-liste"
      >
        <li
          v-for="(b, i) in sonuc.basarili"
          :key="`b-${i}`"
        >
          <span>{{ b.irsaliyeNo || `#${b.irsaliyeId}` }}</span>
          <span class="sonuc-etiket">{{ b.faturaNo || `#${b.faturaId}` }}</span>
        </li>
      </ul>
      <p
        v-else
        class="muted"
      >
        {{ t('common.noData') }}
      </p>
      <h4>{{ t('irsaliyeler.topluAtlanan') }}</h4>
      <ul
        v-if="sonuc.atlanan?.length"
        class="sonuc-liste"
      >
        <li
          v-for="(a, i) in sonuc.atlanan"
          :key="`a-${i}`"
        >
          <span>{{ a.irsaliyeNo || `#${a.irsaliyeId}` }}</span>
          <span class="sonuc-etiket">{{ a.sebep || '-' }}</span>
        </li>
      </ul>
      <p
        v-else
        class="muted"
      >
        {{ t('common.noData') }}
      </p>
      <template #footer>
        <Button
          :label="t('common.close')"
          icon="pi pi-check"
          @click="sonucDialog = false"
        />
      </template>
    </AppDialog>

    <BarcodeScannerModal
      v-model:visible="barkodAcik"
      @scan="barkodOkundu"
    />
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import { useConfirm } from 'primevue/useconfirm'
import { useI18n } from 'vue-i18n'
import {
  irsaliyeAPI,
  cariHesapAPI,
  stokAPI,
  siparisAPI,
  depoAPI,
  siparisTakipAPI,
  pdfAPI,
  excelAPI,
  sohbetEkAPI
} from '../api/index.js'
import { unwrapList } from '../api/utils/unwrap.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { useMobilEkran } from '../composables/useMobilEkran.js'
import KpiKart from '../components/KpiKart.vue'
import AppDialog from '../components/AppDialog.vue'
import EmptyState from '../components/EmptyState.vue'
import ListeDurumu from '../components/ListeDurumu.vue'
import SatirEylemleri from '../components/SatirEylemleri.vue'
import AsamaIlerleme from '../components/AsamaIlerleme.vue'
import IrsaliyeDetayDrawer from '../components/IrsaliyeDetayDrawer.vue'
import BarcodeScannerModal from '../components/BarcodeScannerModal.vue'
import { formatDate as tarih, formatCurrency, getLocalDateString } from '../utils/format.js'
import { kdvDahilToplamlari, VARSAYILAN_KDV_ORANI } from '../utils/faturaHesapla.js'

const toastBildirim = useToastBildirim()
const confirm = useConfirm()
const { t } = useI18n()
const router = useRouter()
const mobil = useMobilEkran('(max-width: 768px)')

/** Konuya bagli irsaliye sohbetini acar. */
const sohbetAc = async (kayit) => {
  if (kayit?.id == null) return
  try {
    const r = await sohbetEkAPI.baglamOdasi('IRSALIYE', kayit.id)
    const odaId = r?.data?.id ?? r?.data?.odaId
    if (odaId == null) throw new Error('oda')
    router?.push({ path: '/sohbet', query: { oda: odaId } })
  } catch {
    toastBildirim.hata(t('common.islemBasarisiz'))
  }
}

// ---- Hafıza ----
const TAB_ANAHTAR = 'raspel_irsaliye_tab'
const FILTRE_ANAHTAR = 'raspel_irsaliye_filtre'
const gecerliSekmeler = [0, 1, 2, 3, 4]

const kayitliFiltre = (() => {
  try {
    return JSON.parse(localStorage.getItem(FILTRE_ANAHTAR) || '{}') || {}
  } catch {
    return {}
  }
})()

const kayitliSekme = (() => {
  const ham = localStorage.getItem(TAB_ANAHTAR)
  if (ham == null) return 1
  const deger = Number(ham)
  return gecerliSekmeler.includes(deger) ? deger : 1
})()

const aktifSekme = ref(kayitliFiltre.faturasiz ? 0 : kayitliSekme)
const durum = ref(sekmeDurum(aktifSekme.value))

function sekmeDurum(index) {
  return [null, 'HAZIRLANDI', 'SEVK_EDILDI', 'TESLIM_EDILDI', null][index] || null
}

// ---- Filtreler ----
const q = ref(kayitliFiltre.q || '')
const cariId = ref(kayitliFiltre.cariId || null)
const tur = ref(kayitliFiltre.tur || null)
const baslangic = ref(tarihNesnesi(kayitliFiltre.baslangic, null))
const bitis = ref(tarihNesnesi(kayitliFiltre.bitis, null))
const faturasiz = ref(!!kayitliFiltre.faturasiz)
if (faturasiz.value) durum.value = null
/** Mobilde ek filtreler katlanir; masaustunde her zaman aciktir. */
const mobilFiltreAcik = ref(false)

const sayfa = ref(0)
const boyut = ref(25)
const sirala = ref('tarih,desc')

// ---- Liste / özet ----
const list = ref([])
const toplam = ref(0)
const yukleniyor = ref(false)
const listeHata = ref(null)
const ozet = ref({})
const ozetYuklendi = ref(false)
const listeExcelYukleniyor = ref(false)
let aramaZaman = null

// ---- Referanslar ----
const cariler = ref([])
const stoklar = ref([])
const siparisler = ref([])
const depolar = ref([])
const soforler = ref([])

// ---- Dialoglar ----
const dialog = ref(false)
const duzenleme = ref(false)
const kaydediliyor = ref(false)
const barkodAcik = ref(false)
const form = ref(bosForm())

const sevkDialog = ref(false)
const sevkHedef = ref(null)
const sevkForm = ref(bosSevkForm())
const sevkHata = ref('')

const teslimDialog = ref(false)
const teslimHedef = ref(null)
const teslimForm = ref({ teslimAlan: '', teslimTarihi: new Date() })
const teslimHata = ref('')

const iptalDialog = ref(false)
const iptalHedef = ref(null)
const iptalAciklama = ref('')

const detayDrawer = ref(false)
const detayKayit = ref(null)
const detayYukleniyor = ref(false)

const secili = ref([])
const sonucDialog = ref(false)
const sonuc = ref({ basarili: [], atlanan: [] })
const islemde = ref(false)

const sekmeler = computed(() => [
  { index: 0, label: t('irsaliyeler.tumu') },
  { index: 1, label: t('irsaliyeler.tabHazirlanan') },
  { index: 2, label: t('irsaliyeler.tabSevkEdilen') },
  { index: 3, label: t('irsaliyeler.tabTeslimEdilen') },
  { index: 4, label: t('irsaliyeler.tabFaturalanan') }
])

const turSecenekleri = computed(() => [
  { value: 'SATIS', label: t('irsaliyeler.turSatis') },
  { value: 'ALIS', label: t('irsaliyeler.turAlis') }
])

const durumSecenekleri = computed(() => [
  { value: 'TASLAK', label: t('irsaliyeler.durumTaslak') },
  { value: 'HAZIRLANDI', label: t('irsaliyeler.durumHazirlandi') },
  { value: 'SEVK_EDILDI', label: t('irsaliyeler.durumSevkEdildi') },
  { value: 'TESLIM_EDILDI', label: t('irsaliyeler.durumTeslimEdildi') },
  { value: 'IPTAL', label: t('irsaliyeler.durumIptal') }
])

/**
 * Durum filtresi ile segment ayni durumu iki kez gostermesin: segmentin
 * temsil ettigi degerlerde (Hazirlanan/Sevk/Teslim) dropdown bos kalir.
 * Taslak ve Iptal yalnizca buradan secilebildigi icin deger korunur.
 */
const SEGMENT_DURUMLARI = ['HAZIRLANDI', 'SEVK_EDILDI', 'TESLIM_EDILDI']
const durumFiltre = computed({
  get: () => (SEGMENT_DURUMLARI.includes(durum.value) ? null : durum.value),
  set: (deger) => {
    durum.value = deger
  }
})

const filtreVar = computed(
  () =>
    !!q.value?.trim() ||
    !!cariId.value ||
    !!tur.value ||
    !!durum.value ||
    !!baslangic.value ||
    !!bitis.value ||
    faturasiz.value
)

const ozetIskelet = computed(() => !ozetYuklendi.value)
const listeIskelet = computed(() => yukleniyor.value && !list.value.length)
const listeDuyuru = computed(() =>
  yukleniyor.value
    ? ''
    : t('irsaliyeler.kayitDuyuru', { gorunen: list.value.length, toplam: toplam.value })
)

const farkliCari = computed(() => {
  const kimlikler = new Set(secili.value.map((s) => s.cariHesapId).filter((x) => x != null))
  return kimlikler.size > 1
})
const topluUygun = computed(() => secili.value.length > 0 && !farkliCari.value)

const dialogHeader = computed(() =>
  duzenleme.value ? t('irsaliyeler.irsaliyeDuzenle') : t('irsaliyeler.yeniIrsaliye')
)

// ---- Aşama (stepper) ----
/** Durumun 4 adimli akista kac adimi tamamladigini gosterir. */
const ASAMA_TAMAMLANAN = {
  TASLAK: 0,
  HAZIRLANDI: 1,
  SEVK_EDILDI: 2,
  KESILDI: 2,
  TESLIM_EDILDI: 3
}

/**
 * Hazırlandı → Sevk → Teslim → Fatura akisinin adimlari.
 * Durum: 'tamam' | 'aktif' (siradaki adim) | 'bekliyor'.
 */
const asamaAdimlari = (kayit) => {
  const tamamlanan = ASAMA_TAMAMLANAN[kayit?.durum] ?? 0
  const iptal = kayit?.durum === 'IPTAL'
  const tanimlar = [
    { anahtar: 'hazirlandi', etiket: t('irsaliyeler.asamaHazirlandi'), ikon: 'pi pi-box' },
    { anahtar: 'sevk', etiket: t('irsaliyeler.asamaSevk'), ikon: 'pi pi-send' },
    { anahtar: 'teslim', etiket: t('irsaliyeler.asamaTeslim'), ikon: 'pi pi-check-circle' },
    { anahtar: 'fatura', etiket: t('irsaliyeler.asamaFatura'), ikon: 'pi pi-file' }
  ]
  return tanimlar.map((adim, i) => {
    let adimDurumu = 'bekliyor'
    if (!iptal) {
      if (i < tamamlanan) adimDurumu = 'tamam'
      else if (i === tamamlanan) adimDurumu = 'aktif'
    }
    // Fatura adimi yalnizca belgeye bagli canli fatura varsa tamamlanir.
    if (adim.anahtar === 'fatura' && kayit?.faturaId && !iptal) adimDurumu = 'tamam'
    return { ...adim, durum: adimDurumu }
  })
}

/** Siradaki is adimi: hazirla / sevk et / teslim et / faturaya donustur. */
const siradakiAdim = (kayit) => {
  if (!kayit || kayit.durum === 'IPTAL') return null
  const aktif = asamaAdimlari(kayit).find((a) => a.durum === 'aktif')
  if (!aktif) return null
  if (aktif.anahtar === 'hazirlandi') {
    return { etiket: t('irsaliyeler.hazirla'), ikon: 'pi pi-box', islem: () => hazirlaAc(kayit) }
  }
  if (aktif.anahtar === 'sevk') {
    return { etiket: t('irsaliyeler.sevkEt'), ikon: 'pi pi-send', islem: () => sevkAc(kayit) }
  }
  if (aktif.anahtar === 'teslim') {
    return { etiket: t('irsaliyeler.teslimEt'), ikon: 'pi pi-check', islem: () => teslimAc(kayit) }
  }
  return {
    etiket: t('irsaliyeler.faturayaDonustur'),
    ikon: 'pi pi-file',
    islem: () => faturayaDonusturAc(kayit)
  }
}

// ---- Aktif filtre ozeti / bos durum ----
const cariAdi = (id) => cariler.value.find((c) => c.id === id)?.ad || `#${id}`

/** Plaka/sofor ikilisini tek satirda birlestirir; ikisi de bossa satir gizlenir. */
const aracBilgisi = (kayit) => [kayit?.plaka, kayit?.soforAd].filter(Boolean).join(' · ')

const ekFiltreVar = computed(
  () =>
    !!q.value?.trim() ||
    !!cariId.value ||
    !!tur.value ||
    !!baslangic.value ||
    !!bitis.value
)

/** Aktif ek filtreler (sekme/faturasiz ayri gosterilir) tek satirda. */
const aktifFiltreler = computed(() => {
  const liste = []
  if (q.value?.trim()) liste.push({ anahtar: 'q', metin: q.value.trim() })
  if (cariId.value) liste.push({ anahtar: 'cariId', metin: cariAdi(cariId.value) })
  if (tur.value) {
    const secenek = turSecenekleri.value.find((s) => s.value === tur.value)
    liste.push({ anahtar: 'tur', metin: secenek?.label || tur.value })
  }
  if (baslangic.value) {
    liste.push({ anahtar: 'baslangic', metin: `${t('irsaliyeler.baslangic')}: ${tarih(baslangic.value)}` })
  }
  if (bitis.value) {
    liste.push({ anahtar: 'bitis', metin: `${t('irsaliyeler.bitis')}: ${tarih(bitis.value)}` })
  }
  return liste
})

const filtreKaldir = (anahtar) => {
  if (anahtar === 'q') q.value = ''
  else if (anahtar === 'cariId') cariId.value = null
  else if (anahtar === 'tur') tur.value = null
  else if (anahtar === 'baslangic') baslangic.value = null
  else if (anahtar === 'bitis') bitis.value = null
  filtreDegisti()
}

/** Bos liste mesaji: sebep (faturasiz / filtre / durum / hic kayit) ayirt edilir. */
const bosDurum = computed(() => {
  if (faturasiz.value) {
    return { baslik: t('irsaliyeler.bosFaturasiz'), ipucu: t('irsaliyeler.bosFaturasizIpucu') }
  }
  if (ekFiltreVar.value) {
    return { baslik: t('irsaliyeler.filtreYok'), ipucu: t('irsaliyeler.bosFiltreIpucu') }
  }
  if (aktifSekme.value !== 0) {
    return {
      baslik: t('irsaliyeler.bosDurum', { durum: sekmeler.value[aktifSekme.value]?.label || '' }),
      ipucu: t('irsaliyeler.bosDurumIpucu')
    }
  }
  return { baslik: t('irsaliyeler.empty'), ipucu: t('irsaliyeler.emptyHint') }
})

// ---- Yardımcılar ----
function tarihNesnesi(value, varsayilan = new Date()) {
  if (!value) return varsayilan
  if (value instanceof Date) return value
  if (typeof value === 'string' && /^\d{4}-\d{2}-\d{2}$/.test(value)) {
    const [y, m, d] = value.split('-').map(Number)
    return new Date(y, m - 1, d)
  }
  const d = new Date(value)
  return isNaN(d.getTime()) ? varsayilan : d
}

function yerelDateTimeString(value) {
  const d = value ? new Date(value) : new Date()
  if (isNaN(d.getTime())) return null
  const p = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}T${p(d.getHours())}:${p(d.getMinutes())}:${p(d.getSeconds())}`
}

function bosForm() {
  return {
    id: null,
    irsaliyeNo: '',
    tarih: new Date(),
    cariHesapId: null,
    tur: 'SATIS',
    depoId: null,
    aciklama: '',
    siparisId: null,
    plaka: '',
    soforId: null,
    tasiyiciFirma: '',
    teslimatAdresi: '',
    koliAdedi: null,
    desi: null,
    brutKg: null,
    kalemler: []
  }
}

function bosSevkForm() {
  return {
    plaka: '',
    soforId: null,
    tasiyiciFirma: '',
    teslimatAdresi: '',
    koliAdedi: null,
    desi: null,
    brutKg: null
  }
}

const kalemEkle = () => {
  form.value.kalemler.push(bosKalem())
}

function bosKalem() {
  // birimFiyat/kdvOrani null: backend null gorunce stok kartindaki degeri
  // belge aninda sabitler. Stok secilince alanlar ondan doldurulur.
  return {
    id: null,
    stokId: null,
    miktar: 1,
    aciklama: '',
    birim: 'Adet',
    birimFiyat: null,
    kdvOrani: null
  }
}

const stokBul = (stokId) => stoklar.value.find((s) => s.id === stokId) || null

/** Stok kartinin KDV DAHIL satis fiyati (backend `satisFiyati` -> `fiyat` sirasini izler). */
const stokFiyati = (stok) => {
  const deger = stok?.satisFiyati ?? stok?.fiyat
  return deger === null || deger === undefined ? null : Number(deger)
}

const stokKdvOrani = (stok) => {
  const deger = stok?.kdvOrani
  return deger === null || deger === undefined ? null : Number(deger)
}

/** Stok secilince fiyat/KDV varsayilanlari doldurulur; kullanici ustune yazabilir. */
const stokSecildi = (kalem) => {
  const stok = stokBul(kalem?.stokId)
  if (!stok) return
  kalem.birimFiyat = stokFiyati(stok)
  kalem.kdvOrani = stokKdvOrani(stok)
}

/** Satirda gecerli (kaydedilecek) bir fiyat var mi? */
const girilenFiyat = (kalem) => {
  const deger = Number(kalem?.birimFiyat)
  return Number.isFinite(deger) && deger > 0 ? deger : null
}

/**
 * Satirda gonderilecek birim fiyat. Bos/0 -> null: backend null gorunce stok
 * kartindaki fiyati anlik goruntu olarak alir (0 gonderilirse 0 yazilir).
 */
const fiyatPayload = (kalem) => girilenFiyat(kalem)

/**
 * Satirda gonderilecek KDV orani. `%0` gecerli bir orandir, bu yuzden yalnizca
 * bos deger null'a cevrilir.
 */
const kdvPayload = (kalem) => {
  const deger = kalem?.kdvOrani
  if (deger === null || deger === undefined || deger === '') return null
  const sayi = Number(deger)
  return Number.isFinite(sayi) ? sayi : null
}

/** Onizleme icin satirin gercekte kullanilacak fiyati (bos alanda stok fiyati). */
const etkinFiyat = (kalem) => girilenFiyat(kalem) ?? stokFiyati(stokBul(kalem?.stokId)) ?? 0

/** Onizleme icin satirin gercekte kullanilacak KDV orani (bos alanda stok KDV'si). */
const etkinKdv = (kalem) => kdvPayload(kalem) ?? stokKdvOrani(stokBul(kalem?.stokId)) ?? VARSAYILAN_KDV_ORANI

const fiyatIpucu = (kalem) => {
  const fiyat = stokFiyati(stokBul(kalem?.stokId))
  return fiyat === null ? t('irsaliyeler.fiyatIpucuKisa') : formatCurrency(fiyat)
}

const kdvIpucu = (kalem) => {
  const oran = stokKdvOrani(stokBul(kalem?.stokId))
  return oran === null ? t('irsaliyeler.kdvIpucuKisa') : `${oran} %`
}

/** Kaydedilecek satirlar (payload ile ayni filtre) uzerinden toplam onizlemesi. */
const onizlemeKalemler = computed(() =>
  form.value.kalemler
    .filter((k) => k.stokId && Number(k.miktar) > 0)
    .map((k) => ({ miktar: Number(k.miktar), birimFiyat: etkinFiyat(k), kdvOrani: etkinKdv(k) }))
)

const onizleme = computed(() => kdvDahilToplamlari(onizlemeKalemler.value))

const durumAdi = (d) =>
  ({
    TASLAK: t('irsaliyeler.durumTaslak'),
    HAZIRLANDI: t('irsaliyeler.durumHazirlandi'),
    SEVK_EDILDI: t('irsaliyeler.durumSevkEdildi'),
    KESILDI: t('irsaliyeler.durumSevkEdildi'),
    TESLIM_EDILDI: t('irsaliyeler.durumTeslimEdildi'),
    IPTAL: t('irsaliyeler.durumIptal')
  })[d] || d || '-'

const durumSeverity = (d) =>
  ({
    TASLAK: 'secondary',
    HAZIRLANDI: 'warn',
    SEVK_EDILDI: 'info',
    KESILDI: 'info',
    TESLIM_EDILDI: 'success',
    IPTAL: 'danger'
  })[d] || 'secondary'

const cariAdresi = (id) => cariler.value.find((c) => c.id === id)?.adres || ''

// ---- Veri yükleme ----
const filtreParams = () => {
  const params = {}
  if (q.value?.trim()) params.q = q.value.trim()
  if (durum.value) params.durum = durum.value
  if (tur.value) params.tur = tur.value
  if (cariId.value) params.cariId = cariId.value
  if (baslangic.value) params.baslangic = getLocalDateString(baslangic.value)
  if (bitis.value) params.bitis = getLocalDateString(bitis.value)
  if (faturasiz.value) params.faturali = false
  else if (aktifSekme.value === 4) params.faturali = true
  return params
}

const listeYukle = async () => {
  yukleniyor.value = true
  listeHata.value = null
  try {
    const r = await irsaliyeAPI.filtreli({
      ...filtreParams(),
      page: sayfa.value,
      size: boyut.value,
      sort: sirala.value
    })
    list.value = r.data?.content || []
    toplam.value = r.data?.totalElements ?? list.value.length
  } catch (err) {
    list.value = []
    toplam.value = 0
    listeHata.value = err?.response?.data?.message || t('irsaliyeler.hataYukleme')
    toastBildirim.hata(listeHata.value)
  } finally {
    yukleniyor.value = false
  }
}

const ozetYukle = async () => {
  try {
    const r = await irsaliyeAPI.ozet()
    ozet.value = r.data || {}
  } catch {
    ozet.value = {}
  } finally {
    ozetYuklendi.value = true
  }
}

const yenidenYukle = () => {
  listeYukle()
  ozetYukle()
  if (detayDrawer.value && detayKayit.value) detayYenile()
}

const referanslariYukle = async () => {
  const [c, s, sp, d, sf] = await Promise.allSettled([
    cariHesapAPI.getAll(),
    stokAPI.getAll({ size: 500 }),
    siparisAPI.getAll({ size: 500 }),
    depoAPI.getAll(),
    siparisTakipAPI.soforler()
  ])
  const al = (r) => (r.status === 'fulfilled' ? unwrapList(r.value) : [])
  cariler.value = al(c)
  stoklar.value = al(s)
  siparisler.value = al(sp)
  depolar.value = al(d)
  soforler.value = al(sf).map((x) =>
    typeof x === 'string' ? { id: x, ad: x } : { ...x, ad: x.ad || x.soforAd || x.adSoyad || `#${x.id}` }
  )
}

// ---- Sekme / filtre ----
const sekmeSec = (index) => {
  if (!gecerliSekmeler.includes(index) || aktifSekme.value === index) return
  aktifSekme.value = index
}

const faturasizSec = (deger) => {
  faturasiz.value = !!deger
  durum.value = null
  if (aktifSekme.value !== 0) {
    aktifSekme.value = 0
  } else {
    sayfa.value = 0
    listeYukle()
  }
}

const durumDegisti = () => {
  faturasiz.value = false
  const eslesen = { HAZIRLANDI: 1, SEVK_EDILDI: 2, TESLIM_EDILDI: 3 }[durum.value] ?? 0
  if (aktifSekme.value !== eslesen) {
    aktifSekme.value = eslesen
  } else {
    sayfa.value = 0
    listeYukle()
  }
}

const filtreDegisti = () => {
  sayfa.value = 0
  listeYukle()
}

const aramaDegisti = () => {
  if (aramaZaman) clearTimeout(aramaZaman)
  aramaZaman = setTimeout(filtreDegisti, 300)
}

const filtreTemizle = () => {
  q.value = ''
  cariId.value = null
  tur.value = null
  durum.value = null
  baslangic.value = null
  bitis.value = null
  faturasiz.value = false
  sayfa.value = 0
  if (aktifSekme.value !== 0) aktifSekme.value = 0
  else listeYukle()
}

const sayfaDegisti = (e) => {
  sayfa.value = e.page
  boyut.value = e.rows
  listeYukle()
}

const siralaDegisti = (e) => {
  if (!e.sortField || !e.sortOrder) {
    sirala.value = 'tarih,desc'
  } else {
    sirala.value = `${e.sortField},${e.sortOrder === 1 ? 'asc' : 'desc'}`
  }
  sayfa.value = 0
  listeYukle()
}

const secimDegisti = (val) => {
  secili.value = Array.isArray(val) ? val : []
}

// ---- Excel / PDF ----
const indir = (data, dosyaAdi) => {
  const blob = new Blob([data])
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = dosyaAdi
  document.body.appendChild(a)
  a.click()
  a.remove()
  setTimeout(() => URL.revokeObjectURL(url), 60000)
}

const listeExcelIndir = async () => {
  listeExcelYukleniyor.value = true
  try {
    const res = await excelAPI.irsaliyeler(filtreParams())
    indir(res.data, 'irsaliyeler.xlsx')
    toastBildirim.basarili(t('irsaliyeler.excelIndirildi'))
  } catch {
    toastBildirim.hata(t('irsaliyeler.excelHata'))
  } finally {
    listeExcelYukleniyor.value = false
  }
}

const pdfIndir = async (kayit) => {
  try {
    const res = await pdfAPI.irsaliye(kayit.id)
    indir(res.data, `irsaliye_${kayit.irsaliyeNo || kayit.id}.pdf`)
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || err?.message || t('irsaliyeler.pdfIndirilemedi'))
  }
}

// ---- Detay drawer ----
const detayAc = async (kayit) => {
  detayKayit.value = kayit
  detayDrawer.value = true
  detayYenile()
}

const detayYenile = async () => {
  if (!detayKayit.value) return
  detayYukleniyor.value = true
  try {
    const r = await irsaliyeAPI.getById(detayKayit.value.id)
    if (r?.data) detayKayit.value = r.data
  } catch {
    /* liste verisiyle devam et */
  } finally {
    detayYukleniyor.value = false
  }
}

const drawerDuzenle = (kayit) => {
  detayDrawer.value = false
  dialogAc(kayit)
}

const drawerSevk = (kayit) => sevkAc(kayit)
const drawerTeslim = (kayit) => teslimAc(kayit)

// ---- Yeni / düzenle ----
const dialogAc = async (kayit) => {
  duzenleme.value = !!kayit
  if (!kayit) {
    form.value = bosForm()
    form.value.irsaliyeNo = 'IRS-' + Date.now()
    dialog.value = true
    return
  }
  let detay = kayit
  try {
    const r = await irsaliyeAPI.getById(kayit.id)
    if (r?.data) detay = r.data
  } catch {
    /* liste verisiyle devam et */
  }
  form.value = {
    ...bosForm(),
    ...detay,
    tarih: tarihNesnesi(detay.tarih),
    kalemler: (detay.kalemler || []).map((k) => ({
      id: k.id ?? null,
      stokId: k.stokId,
      miktar: Number(k.miktar) || 0,
      aciklama: k.aciklama || '',
      birim: k.birim || 'Adet',
      // Belgede saklanan anlik goruntu yuklenir; yoksa bos kalir ve backend
      // duzenlemede ayni satirin onceki degerini/stok fiyatini kullanir.
      birimFiyat: k.birimFiyat !== null && k.birimFiyat !== undefined ? Number(k.birimFiyat) : null,
      kdvOrani: k.kdvOrani !== null && k.kdvOrani !== undefined ? Number(k.kdvOrani) : null
    }))
  }
  dialog.value = true
}

const formPayload = () => ({
  irsaliyeNo: form.value.irsaliyeNo,
  tarih: getLocalDateString(form.value.tarih),
  cariHesapId: form.value.cariHesapId,
  tur: form.value.tur,
  depoId: form.value.depoId,
  aciklama: form.value.aciklama,
  siparisId: form.value.siparisId,
  plaka: form.value.plaka,
  soforId: form.value.soforId,
  tasiyiciFirma: form.value.tasiyiciFirma,
  teslimatAdresi: form.value.teslimatAdresi,
  koliAdedi: form.value.koliAdedi,
  desi: form.value.desi,
  brutKg: form.value.brutKg,
  kalemler: form.value.kalemler
    .filter((k) => k.stokId && Number(k.miktar) > 0)
    .map((k) => ({
      // `id`, duzenlemede ayni satirin onceki fiyat snapshot'inin bulunmasini saglar.
      id: k.id ?? null,
      stokId: k.stokId,
      miktar: Number(k.miktar),
      aciklama: k.aciklama || '',
      birim: k.birim || null,
      birimFiyat: fiyatPayload(k),
      kdvOrani: kdvPayload(k)
    }))
})

const kaydet = async () => {
  if (kaydediliyor.value) return
  if (!form.value.irsaliyeNo?.trim()) {
    toastBildirim.uyari(t('irsaliyeler.irsaliyeNoGerekli'))
    return
  }
  if (!form.value.cariHesapId) {
    toastBildirim.uyari(t('irsaliyeler.cariSecin'))
    return
  }
  kaydediliyor.value = true
  try {
    if (duzenleme.value) {
      await irsaliyeAPI.update(form.value.id, formPayload())
      toastBildirim.basarili(t('irsaliyeler.guncellendi'))
    } else {
      await irsaliyeAPI.create(formPayload())
      toastBildirim.basarili(t('irsaliyeler.olusturuldu'))
    }
    dialog.value = false
    yenidenYukle()
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || err?.message || t('irsaliyeler.hataKaydet'))
  } finally {
    kaydediliyor.value = false
  }
}

const barkodOkundu = (kod) => {
  const stok = stoklar.value.find((s) => s.barkod === kod || s.stokKodu === kod)
  if (!stok) {
    toastBildirim.uyari(t('irsaliyeler.barkodBulunamadi') + ' ' + kod)
    return
  }
  const kalem = bosKalem()
  kalem.stokId = stok.id
  kalem.aciklama = stok.ad
  kalem.birim = stok.birim || 'Adet'
  kalem.birimFiyat = stokFiyati(stok)
  kalem.kdvOrani = stokKdvOrani(stok)
  form.value.kalemler.push(kalem)
  toastBildirim.basarili(t('irsaliyeler.eklendi', { ad: stok.ad }))
}

// ---- Geçiş aksiyonları ----
const hataMesaji = (err, varsayilan) =>
  err?.response?.data?.message || err?.message || varsayilan

const hazirlaAc = (kayit) => {
  confirm.require({
    message: t('irsaliyeler.hazirlaOnay', { no: kayit.irsaliyeNo }),
    header: t('irsaliyeler.hazirla'),
    icon: 'pi pi-box',
    acceptLabel: t('irsaliyeler.hazirla'),
    rejectLabel: t('common.vazgec'),
    accept: () => hazirlaKaydet(kayit)
  })
}

const hazirlaKaydet = async (kayit) => {
  islemde.value = true
  try {
    await irsaliyeAPI.hazirla(kayit.id)
    toastBildirim.basarili(t('irsaliyeler.hazirlandi'))
    yenidenYukle()
  } catch (err) {
    toastBildirim.hata(hataMesaji(err, t('irsaliyeler.hataHazirla')))
  } finally {
    islemde.value = false
  }
}

const sevkAc = (kayit) => {
  sevkHedef.value = kayit
  sevkHata.value = ''
  sevkForm.value = {
    plaka: kayit.plaka || '',
    soforId: kayit.soforId || null,
    tasiyiciFirma: kayit.tasiyiciFirma || '',
    teslimatAdresi: kayit.teslimatAdresi || cariAdresi(kayit.cariHesapId),
    koliAdedi: kayit.koliAdedi ?? null,
    desi: kayit.desi ?? null,
    brutKg: kayit.brutKg ?? null
  }
  sevkDialog.value = true
}

const sevkKaydet = async () => {
  if (!sevkHedef.value) return
  if (!sevkForm.value.soforId) {
    sevkHata.value = t('irsaliyeler.soforZorunlu')
    return
  }
  sevkHata.value = ''
  islemde.value = true
  try {
    await irsaliyeAPI.sevk(sevkHedef.value.id, {
      plaka: sevkForm.value.plaka || null,
      soforId: sevkForm.value.soforId,
      teslimatAdresi: sevkForm.value.teslimatAdresi || null,
      tasiyiciFirma: sevkForm.value.tasiyiciFirma || null,
      koliAdedi: sevkForm.value.koliAdedi,
      desi: sevkForm.value.desi,
      brutKg: sevkForm.value.brutKg
    })
    toastBildirim.basarili(t('irsaliyeler.sevkEdildi'))
    sevkDialog.value = false
    yenidenYukle()
  } catch (err) {
    const mesaj = hataMesaji(err, t('irsaliyeler.hataSevk'))
    sevkHata.value = mesaj
    toastBildirim.hata(mesaj)
  } finally {
    islemde.value = false
  }
}

const teslimAc = (kayit) => {
  teslimHedef.value = kayit
  teslimHata.value = ''
  teslimForm.value = { teslimAlan: kayit.teslimAlan || '', teslimTarihi: new Date() }
  teslimDialog.value = true
}

const teslimKaydet = async () => {
  if (!teslimHedef.value) return
  if (!teslimForm.value.teslimAlan?.trim()) {
    teslimHata.value = t('irsaliyeler.teslimAlanZorunlu')
    return
  }
  teslimHata.value = ''
  islemde.value = true
  try {
    await irsaliyeAPI.teslim(teslimHedef.value.id, {
      teslimAlan: teslimForm.value.teslimAlan.trim(),
      teslimTarihi: yerelDateTimeString(teslimForm.value.teslimTarihi)
    })
    toastBildirim.basarili(t('irsaliyeler.teslimEdildi'))
    teslimDialog.value = false
    yenidenYukle()
  } catch (err) {
    const mesaj = hataMesaji(err, t('irsaliyeler.hataTeslim'))
    teslimHata.value = mesaj
    toastBildirim.hata(mesaj)
  } finally {
    islemde.value = false
  }
}

const sevkiGeriAlAc = (kayit) => {
  confirm.require({
    message: t('irsaliyeler.sevkiGeriAlOnay', { no: kayit.irsaliyeNo }),
    header: t('irsaliyeler.sevkiGeriAl'),
    icon: 'pi pi-exclamation-triangle',
    acceptLabel: t('irsaliyeler.sevkiGeriAl'),
    rejectLabel: t('common.vazgec'),
    accept: () => sevkiGeriAlKaydet(kayit)
  })
}

const sevkiGeriAlKaydet = async (kayit) => {
  islemde.value = true
  try {
    await irsaliyeAPI.sevkiGeriAl(kayit.id)
    toastBildirim.basarili(t('irsaliyeler.sevkiGeriAlindi'))
    yenidenYukle()
  } catch (err) {
    toastBildirim.hata(hataMesaji(err, t('irsaliyeler.hataSevkiGeriAl')))
  } finally {
    islemde.value = false
  }
}

const iptalAc = (kayit) => {
  iptalHedef.value = kayit
  iptalAciklama.value = ''
  iptalDialog.value = true
}

const iptalKaydet = async () => {
  if (!iptalHedef.value) return
  islemde.value = true
  try {
    await irsaliyeAPI.iptal(iptalHedef.value.id, iptalAciklama.value || null)
    toastBildirim.basarili(t('irsaliyeler.iptalEdildi'))
    iptalDialog.value = false
    yenidenYukle()
  } catch (err) {
    toastBildirim.hata(hataMesaji(err, t('irsaliyeler.hataIptal')))
  } finally {
    islemde.value = false
  }
}

const faturayaDonusturAc = (kayit) => {
  confirm.require({
    message: t('irsaliyeler.faturayaDonusturOnay', { no: kayit.irsaliyeNo }),
    header: t('irsaliyeler.faturayaDonustur'),
    icon: 'pi pi-file',
    acceptLabel: t('common.onayla'),
    rejectLabel: t('common.vazgec'),
    accept: () => faturayaDonusturKaydet(kayit)
  })
}

const faturayaDonusturKaydet = async (kayit) => {
  islemde.value = true
  try {
    await irsaliyeAPI.faturayaDonustur(kayit.id)
    toastBildirim.basarili(t('irsaliyeler.faturayaDonusturuldu'))
    yenidenYukle()
  } catch (err) {
    toastBildirim.hata(hataMesaji(err, t('irsaliyeler.hataDurum')))
  } finally {
    islemde.value = false
  }
}

const sil = (kayit) => {
  confirm.require({
    message: t('irsaliyeler.silOnay', { no: kayit.irsaliyeNo }),
    header: t('common.silmeOnayi'),
    icon: 'pi pi-exclamation-triangle',
    acceptLabel: t('common.evetSil'),
    rejectLabel: t('common.vazgec'),
    accept: async () => {
      try {
        await irsaliyeAPI.delete(kayit.id)
        toastBildirim.basarili(t('irsaliyeler.silindi'))
        secili.value = secili.value.filter((s) => s.id !== kayit.id)
        yenidenYukle()
      } catch (err) {
        toastBildirim.hata(hataMesaji(err, t('irsaliyeler.hataSil')))
      }
    }
  })
}

// ---- Toplu fatura ----
const topluFaturaAc = () => {
  if (!topluUygun.value) return
  confirm.require({
    message: t('irsaliyeler.topluFaturaOnay', { n: secili.value.length }),
    header: t('irsaliyeler.topluFatura'),
    icon: 'pi pi-file',
    acceptLabel: t('common.onayla'),
    rejectLabel: t('common.vazgec'),
    accept: topluFaturaKaydet
  })
}

const topluFaturaKaydet = async () => {
  if (!topluUygun.value) return
  islemde.value = true
  try {
    const r = await irsaliyeAPI.topluFatura(secili.value.map((s) => s.id))
    sonuc.value = r?.data || { basarili: [], atlanan: [] }
    sonucDialog.value = true
    secili.value = []
    yenidenYukle()
  } catch (err) {
    toastBildirim.hata(hataMesaji(err, t('irsaliyeler.topluFaturaBasarisiz')))
  } finally {
    islemde.value = false
  }
}

// ---- Satır eylemleri ----
/**
 * Satir menu ogeleri. `secenekler.siradakiHaric` true ise siradaki adim
 * (satirda birincil buton olarak gosterilen aksiyon) menuden cikarilir.
 */
const satirEylemleri = (kayit, secenekler = {}) => {
  const items = [
    { etiket: t('irsaliyeler.detay'), ikon: 'pi pi-search', islem: () => detayAc(kayit) },
    { etiket: t('irsaliyeler.sohbetiAc'), ikon: 'pi pi-comments', islem: () => sohbetAc(kayit) }
  ]
  if (['TASLAK', 'HAZIRLANDI'].includes(kayit.durum)) {
    items.push({ etiket: t('common.edit'), ikon: 'pi pi-pencil', islem: () => dialogAc(kayit) })
  }
  if (kayit.durum === 'TASLAK') {
    items.push({ etiket: t('irsaliyeler.hazirla'), ikon: 'pi pi-box', islem: () => hazirlaAc(kayit) })
  }
  if (kayit.durum === 'HAZIRLANDI') {
    items.push({ etiket: t('irsaliyeler.sevkEt'), ikon: 'pi pi-send', islem: () => sevkAc(kayit) })
  }
  if (kayit.durum === 'SEVK_EDILDI') {
    items.push({
      etiket: t('irsaliyeler.teslimEt'),
      ikon: 'pi pi-check',
      sinif: 'eylem-pozitif',
      islem: () => teslimAc(kayit)
    })
    items.push({
      etiket: t('irsaliyeler.sevkiGeriAl'),
      ikon: 'pi pi-undo',
      sinif: 'eylem-uyari',
      islem: () => sevkiGeriAlAc(kayit)
    })
  }
  if (kayit.durum !== 'IPTAL' && !kayit.faturaId) {
    items.push({
      etiket: t('irsaliyeler.faturayaDonustur'),
      ikon: 'pi pi-file',
      sinif: 'eylem-uyari',
      islem: () => faturayaDonusturAc(kayit)
    })
  }
  items.push({ ayrac: true })
  items.push({ etiket: t('irsaliyeler.pdf'), ikon: 'pi pi-file-pdf', islem: () => pdfIndir(kayit) })
  if (kayit.durum !== 'IPTAL') {
    items.push({
      etiket: t('irsaliyeler.iptalEt'),
      ikon: 'pi pi-times',
      islem: () => iptalAc(kayit)
    })
  }
  items.push({
    etiket: t('common.delete'),
    ikon: 'pi pi-trash',
    sinif: 'eylem-sil',
    islem: () => sil(kayit)
  })
  if (!secenekler.siradakiHaric) return items
  const siradaki = siradakiAdim(kayit)
  if (!siradaki) return items
  return items.filter((it) => it.ayrac || it.etiket !== siradaki.etiket)
}

// ---- İzleme / başlangıç ----
watch([q, cariId, tur, baslangic, bitis, faturasiz], () => {
  try {
    localStorage.setItem(
      FILTRE_ANAHTAR,
      JSON.stringify({
        q: q.value || '',
        cariId: cariId.value || null,
        tur: tur.value || null,
        baslangic: baslangic.value ? getLocalDateString(baslangic.value) : null,
        bitis: bitis.value ? getLocalDateString(bitis.value) : null,
        faturasiz: !!faturasiz.value
      })
    )
  } catch {
    /* depolama kapalı olabilir */
  }
})

watch(aktifSekme, (index) => {
  try {
    localStorage.setItem(TAB_ANAHTAR, String(index))
  } catch {
    /* depolama kapalı olabilir */
  }
  // Faturasız filtresi yalnızca "Tümü" sekmesinde geçerlidir; başka bir
  // sekmeye geçildiğinde durum filtresi sekmeyi izler.
  if (index !== 0) faturasiz.value = false
  durum.value = index === 0 ? (faturasiz.value ? null : durum.value) : sekmeDurum(index)
  sayfa.value = 0
  listeYukle()
})

onMounted(async () => {
  await referanslariYukle()
  ozetYukle()
  listeYukle()
})
</script>

<style scoped>
.irsaliye-sayfasi {
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-5);
}
/* PageHeader kendi alt boslugunu tasiyor; dikey ritim tek yerden yonetilir. */
.irsaliye-sayfasi :deep(.page-header) {
  margin-bottom: 0;
}
.sr-only {
  position: absolute;
  width: 1px;
  height: 1px;
  padding: 0;
  margin: -1px;
  overflow: hidden;
  clip: rect(0 0 0 0);
  white-space: nowrap;
  border: 0;
}
/* Ozet seridi: paylasilan KpiKart stili; grid disinda kart override'i yok. */
.kpi-serit {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(164px, 1fr));
  gap: var(--space-3);
  min-width: 0;
}
/* Mobil/tablet: 4 KPI 2x2 kompakt kart; masaustu 4 sutun korunur. */
@media (max-width: 768px) {
  .kpi-serit {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
.kpi-iskelet {
  min-width: 0;
}
.kpi-tiklanabilir {
  cursor: pointer;
}
.kpi-tiklanabilir:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.kpi-secili {
  border-color: var(--accent-border);
  box-shadow: 0 0 0 1px var(--accent-border) inset;
}
.kpi-secili :deep(.kpi-baslik) {
  color: var(--text-primary);
}
/* Tek filtre dili: durum sekmeleri segmentli kontrol. */
.durum-cubugu {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-wrap: wrap;
  min-width: 0;
}
.durum-segment {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  padding: 3px;
  max-width: 100%;
  overflow-x: auto;
  scrollbar-width: none;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-muted);
}
.durum-segment::-webkit-scrollbar {
  display: none;
}
.segment-btn {
  appearance: none;
  border: 1px solid transparent;
  background: transparent;
  color: var(--text-secondary);
  font-family: inherit;
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  padding: var(--space-2) var(--space-4);
  border-radius: var(--radius-sm);
  min-height: var(--cip-yukseklik-sm);
  white-space: nowrap;
  cursor: pointer;
  transition:
    background var(--dur-fast) var(--ease-standard),
    color var(--dur-fast) var(--ease-standard);
}
.segment-btn:hover {
  background: var(--bg-card);
  color: var(--text-primary);
}
.segment-btn--aktif {
  background: var(--bg-card);
  border-color: var(--border);
  color: var(--accent-text);
  box-shadow: var(--elev-1);
}
.segment-btn:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 1px;
}
.faturasiz-cip {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-2) var(--space-4);
  min-height: var(--cip-yukseklik-sm);
  border: 1px solid var(--border);
  border-radius: var(--radius-pill);
  background: var(--bg-card);
  color: var(--text-secondary);
  font-family: inherit;
  font-size: var(--font-sm);
  font-weight: var(--weight-semibold);
  cursor: pointer;
}
.faturasiz-cip[aria-pressed='true'] {
  background: var(--danger-soft);
  border-color: var(--danger-border);
  color: var(--danger-text);
}
.faturasiz-cip:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
/* Aktif filtreler: tek satir, tek tek kaldirilabilir cipler. */
.aktif-filtreler {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  min-width: 0;
  overflow-x: auto;
  scrollbar-width: none;
}
.aktif-filtreler::-webkit-scrollbar {
  display: none;
}
.af-etiket {
  flex-shrink: 0;
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  letter-spacing: 0.04em;
  text-transform: uppercase;
  color: var(--text-muted);
}
.af-cip {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  flex-shrink: 0;
  padding: var(--space-1) var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-pill);
  background: var(--bg-card);
  color: var(--text-primary);
  font-family: inherit;
  font-size: var(--font-xs);
  font-weight: var(--weight-medium);
  white-space: nowrap;
  cursor: pointer;
  transition:
    background var(--dur-fast) var(--ease-standard),
    border-color var(--dur-fast) var(--ease-standard),
    color var(--dur-fast) var(--ease-standard);
}
.af-cip:hover {
  background: var(--danger-soft);
  border-color: var(--danger-border);
  color: var(--danger-text);
}
.af-cip:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.af-metin {
  max-width: 180px;
  overflow: hidden;
  text-overflow: ellipsis;
}
/* Yapiskan arac cubugu: arama + filtre + toplu islem tek yuzeyde. */
.irsaliye-arac {
  position: sticky;
  top: 0;
  z-index: var(--z-sticky);
  display: flex;
  flex-direction: column;
  align-items: stretch;
  gap: var(--space-3);
  margin: 0;
  padding: var(--space-3) var(--space-4);
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  box-shadow: var(--elev-1);
}
.arac-ust {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-wrap: wrap;
  min-width: 0;
}
.arac-filtreler {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-wrap: wrap;
  padding-top: var(--space-3);
  border-top: 1px solid var(--border);
  min-width: 0;
}
.irsaliye-arac .arac-secim {
  min-width: 128px;
}
.irsaliye-arac .arac-tarih {
  min-width: 136px;
  max-width: 160px;
}
.filtre-arama {
  min-width: 200px;
  max-width: 320px;
  flex: 1 1 200px;
}
.arac-bosluk {
  flex: 1 1 auto;
}
.mobil-filtre-ac {
  display: none;
}
.mobil-filtre-ac--aktif {
  background: var(--accent-soft);
  border-color: var(--accent-border);
  color: var(--accent-text);
}
.toplu-sayi {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-1) var(--space-3);
  border-radius: var(--radius-pill);
  background: var(--accent-soft);
  color: var(--accent-text);
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
}
.toplu-temizle {
  border: 0;
  background: transparent;
  color: inherit;
  font: inherit;
  cursor: pointer;
  text-decoration: underline;
}
/* Secim yokken toplu aksiyon notr gorunur: rengi degil, pasif oldugu okunur. */
.toplu-btn:disabled {
  background: var(--bg-muted);
  border-color: var(--border);
  color: var(--text-muted);
  opacity: 1;
}
.toplu-temizle:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.toplu-neden {
  font-size: var(--font-xs);
  color: var(--text-muted);
  max-width: 280px;
}
.toplu-uyari {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  font-size: var(--font-xs);
  color: var(--danger-text);
  max-width: 320px;
}
/* Tablo hucresi yardimcilari. */
.irs-no {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 2px;
  min-width: 0;
}
.irs-no-deger {
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-weight: var(--weight-semibold);
}
.irs-tur {
  display: inline-flex;
  padding: 0 var(--space-2);
  border: 1px solid transparent;
  border-radius: var(--radius-xs);
  font-size: var(--font-2xs);
  font-weight: var(--weight-semibold);
  letter-spacing: 0.04em;
  text-transform: uppercase;
}
.irs-tur--satis {
  background: var(--info-soft);
  border-color: var(--info-border);
  color: var(--info-on-soft);
}
.irs-tur--alis {
  background: var(--warning-soft);
  border-color: var(--warning-border);
  color: var(--warning-on-soft);
}
.cari-hucre {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}
.cari-ad,
.cari-detay {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.cari-detay {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.satir-islemler {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: var(--space-1);
}
.satir-adim {
  white-space: nowrap;
}
.irsaliye-masa :deep(.p-datatable-tbody > tr:hover) {
  background: var(--accent-soft) !important;
}
.irsaliye-masa :deep(.p-datatable-tbody > tr:focus-within) {
  background: var(--accent-soft) !important;
}
.fatura-baglanti {
  color: var(--accent-text);
  font-weight: var(--weight-semibold);
  text-decoration: none;
}
.fatura-baglanti:hover {
  text-decoration: underline;
}
.muted {
  color: var(--text-muted);
  font-size: var(--font-xs);
}
.irsaliye-mobil {
  display: none;
}
/* Masaüstü liste kartı: diğer liste ekranlarıyla aynı yüzey. */
.irsaliye-masa {
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  padding: var(--space-4);
  box-shadow: var(--elev-1);
}
.tablo-iskelet {
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  padding: var(--space-4);
  box-shadow: var(--elev-1);
}
.iskelet-baslik {
  height: var(--space-6);
  margin-bottom: var(--space-3);
  border-radius: var(--radius-sm);
  background: var(--bg-muted);
}
/* Mobil boş liste: masaüstü tablo boş durumuyla aynı kart yüzeyi. */
.liste-bos-kart {
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  box-shadow: var(--elev-1);
}
.mobil-iskelet {
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  box-shadow: var(--elev-1);
  padding: var(--space-4);
}
/* Bos durum aksiyonlari: birincil CTA + filtre temizleme. */
.bos-eylemler {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--space-3);
}
.bos-eylem {
  min-height: var(--cip-yukseklik-dokunma);
}
.irs-mobil-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  padding: var(--space-5);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-card);
  box-shadow: var(--elev-1);
  margin-bottom: var(--space-3);
  cursor: pointer;
}
.irs-mobil-kart:hover {
  border-color: var(--accent-border);
}
.irs-mobil-kart:focus-within {
  border-color: var(--accent-border);
  box-shadow: var(--elev-2);
}
.im-ust {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-2);
  min-width: 0;
}
.im-kimlik {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}
.im-no {
  appearance: none;
  border: 0;
  background: transparent;
  padding: 0;
  text-align: left;
  font-family: inherit;
  font-size: var(--font-lg);
  font-weight: var(--weight-bold);
  color: var(--text-primary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  cursor: pointer;
}
.im-no:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
  border-radius: var(--radius-xs);
}
.im-cari {
  font-size: var(--font-xs);
  color: var(--text-secondary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.im-satir {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  font-size: var(--font-xs);
  color: var(--text-secondary);
}
.im-satir i {
  margin-right: var(--space-1);
  color: var(--text-muted);
}
.im-eylemler {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  margin-top: var(--space-1);
}
.im-birincil {
  flex: 1 1 auto;
  min-height: var(--cip-yukseklik-dokunma);
  justify-content: center;
}
.form-grid {
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.field-row {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}
.field-row .field {
  flex: 1 1 180px;
}
.field {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.field label {
  font-size: var(--font-md);
  font-weight: 600;
  color: var(--text-secondary);
}
.w-full {
  width: 100%;
}
h4 {
  margin: 0;
  font-size: var(--font-lg);
  font-weight: var(--weight-semibold);
}
.kalem-baslik {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}
.kalem-ipucu {
  color: var(--text-muted);
  font-size: var(--font-xs);
  line-height: 1.4;
}
/* Kalem satiri: tek satira sikistirmak yerine kart. 4 alan + urun secimi
   680px diyalogda ve 390px mobilde tasmadan sigar. */
.kalem-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  padding: var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-primary);
}
.kalem-kart-ust {
  display: flex;
  align-items: flex-end;
  gap: var(--space-2);
}
.kalem-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
}
.kalem-alan > label {
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
}
.kalem-alan-urun {
  flex: 1 1 auto;
}
.kalem-alanlar {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: var(--space-2) var(--space-3);
}
.kalem-sil {
  flex-shrink: 0;
}
/* "Kalem Ekle" satir listesinin solunda kalir; form-grid butonu esnetiyordu. */
.kalem-ekle {
  align-self: flex-start;
}
:deep(.kalem-sayi input) {
  text-align: right;
  font-variant-numeric: tabular-nums;
}
/* Toplam onizlemesi: kaydedilecek degerlerden (bos fiyatta stok fiyati). */
.kalem-toplam {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  margin-left: auto;
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-muted);
  min-width: min(320px, 100%);
  max-width: 100%;
}
.kalem-toplam-baslik {
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  letter-spacing: 0.03em;
  text-transform: uppercase;
  color: var(--text-muted);
}
.kalem-toplam-satir {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: var(--space-4);
  font-size: var(--font-md);
  color: var(--text-secondary);
}
.kalem-toplam-deger {
  font-variant-numeric: tabular-nums;
}
.kalem-toplam-genel {
  margin-top: var(--space-1);
  padding-top: var(--space-2);
  border-top: 1px solid var(--border);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
}
.dialog-ozet {
  margin: 0 0 12px;
  font-size: var(--font-md);
  font-weight: 600;
}
.iptal-uyari {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  padding: 10px 12px;
  margin: 0 0 12px;
  border-radius: var(--radius-lg);
  border: 1px solid color-mix(in srgb, var(--red-500) 30%, transparent);
  background: color-mix(in srgb, var(--red-500) 10%, transparent);
  color: var(--danger, var(--red-500));
  font-size: var(--font-12-5);
}
.alan-hatasi {
  color: var(--danger, var(--red-500));
  font-size: var(--font-xs);
  font-weight: 600;
}
.sonuc-liste {
  list-style: none;
  margin: 0 0 12px;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.sonuc-liste li {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 8px 10px;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
  font-size: var(--font-12-5);
}
.sonuc-etiket {
  color: var(--text-muted);
  font-size: var(--font-xs);
}
/* Dar masaustu (1024-1200): tarih kolonu ve aksiyon etiketi yer acar.
   Tarih detay cekmecesinde ve mobil kartta gorunmeye devam eder. */
@media (max-width: 1200px) {
  .irsaliye-masa :deep(.kolon-tarih) {
    display: none;
  }
  .irsaliye-masa :deep(.p-datatable-thead > tr > th),
  .irsaliye-masa :deep(.p-datatable-tbody > tr > td) {
    padding-left: var(--space-3) !important;
    padding-right: var(--space-3) !important;
  }
  .satir-adim :deep(.p-button-label) {
    display: none;
  }
  .satir-adim {
    padding-left: var(--space-2);
    padding-right: var(--space-2);
  }
}
@media (max-width: 768px) {
  .irsaliye-masa {
    display: none;
  }
  .irsaliye-mobil {
    display: block;
  }
  /* Mobil: arama + filtre butonu; ek filtreler istenince acilir. */
  .mobil-filtre-ac {
    display: inline-flex;
  }
  .arac-filtreler {
    display: none;
  }
  .irsaliye-arac--acik .arac-filtreler {
    display: flex;
  }
  .irsaliye-arac {
    padding: var(--space-3);
  }
  .arac-ust {
    gap: var(--space-2);
  }
  .filtre-arama {
    flex: 1 1 140px;
    max-width: none;
  }
  /* Mobilde ara bosluga gerek yok: arama kalan genisligi kullanir. */
  .arac-bosluk {
    display: none;
  }
  .arac-filtreler .arac-secim,
  .arac-filtreler .arac-tarih {
    flex: 1 1 128px;
    max-width: none;
  }
  .toplu-btn {
    flex: 1 1 100%;
    justify-content: center;
  }
  .toplu-neden,
  .toplu-uyari {
    max-width: none;
  }
  .kalem-alanlar {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
/* Mobil dokunma hedefi: kalem alanlari en az 44px yukseklige cikar.
   Kursun/klavye icin masaustu yogunlugu korunur. */
@media (max-width: 640px) {
  .kalem-kart :deep(.p-inputtext),
  .kalem-kart :deep(.p-select),
  .kalem-kart :deep(.p-dropdown),
  .kalem-kart :deep(.p-button) {
    min-height: 44px;
  }
}
@media (prefers-reduced-motion: reduce) {
  .kpi-tiklanabilir,
  .irs-mobil-kart,
  .segment-btn,
  .af-cip {
    transition: none;
  }
}
</style>
