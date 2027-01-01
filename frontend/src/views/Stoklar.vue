<template>
  <div class="stoklar-container">
    <PageHeader
      :title="t('stoklar.title')"
      icon="pi pi-box"
    >
      <template #actions>
        <Button
          :label="t('stoklar.yeniUrun')"
          icon="pi pi-plus"
          @click="openDialog"
        />
        <Button
          icon="pi pi-ellipsis-v"
          class="p-button-outlined stok-islem-tetik"
          :aria-label="t('common.actions')"
          :title="t('common.actions')"
          @click="islemMenu?.toggle($event)"
        />
        <Menu
          ref="islemMenu"
          :model="islemMenusu"
          popup
        />
        <IlkZiyaretIpuclari
          anahtar="stoklar"
          :baslik="t('stoklar.ipucuBaslik')"
          :metin="t('stoklar.ipucuMetin')"
        />
      </template>
    </PageHeader>

    <div
      v-if="!stokStore.error"
      class="stok-kpi"
    >
      <KpiKart
        :baslik="t('stoklar.toplamUrun')"
        :deger="stokOzet.toplamUrun ?? stokStore.toplamKayit ?? 0"
        :para-birimi="false"
        ikon="pi pi-box"
        ton="vurgu"
        :compact="mobil"
      />
      <KpiKart
        :baslik="t('stoklar.kritikStok')"
        :deger="stokOzet.kritikSayi ?? 0"
        :para-birimi="false"
        ikon="pi pi-exclamation-triangle"
        ton="tehlike"
        :compact="mobil"
      />
      <KpiKart
        :baslik="t('stoklar.stokDegeri')"
        :deger="stokOzet.toplamDeger ?? 0"
        ikon="pi pi-chart-line"
        ton="basari"
        :compact="mobil"
      />
      <KpiKart
        :baslik="t('stoklar.kategoriSayisi')"
        :deger="stokOzet.kategoriSayisi ?? 0"
        :para-birimi="false"
        ikon="pi pi-tags"
        ton="bilgi"
        :compact="mobil"
      />
    </div>
    <!-- Tek arac satiri: kayit ozeti + gorunum kontrolleri. Toplu islemler
         secim yapilinca AppDataTable'in kendi cubugunda gorunur. -->
    <div class="stok-arac">
      <div class="stok-arac-ozet">
        <span class="toplam-bilgi">{{ stokStore.toplamKayit }} {{ t('stoklar.urun') }}</span>
        <span
          v-if="kritikAdet > 0"
          class="kritik-bilgi"
        ><i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        /> {{ kritikAdet }} {{ t('stoklar.kritik') }}</span>
      </div>
      <div class="stok-arac-sag">
        <Button
          icon="pi pi-filter"
          class="p-button-text p-button-sm filtre-toggle"
          :class="{ 'filtre-aktif': aktifFiltreSayisi > 0 }"
          :title="t('stoklar.filtreler')"
          :aria-label="t('stoklar.filtreler')"
          :aria-expanded="filtreAcik ? 'true' : 'false'"
          aria-controls="stok-filtre-karti"
          @click="filtreAcik = !filtreAcik"
        >
          <span
            v-if="aktifFiltreSayisi > 0"
            class="filtre-rozet"
          >{{ aktifFiltreSayisi }}</span>
        </Button>
        <Button
          v-if="gosterim === 'tablo'"
          :icon="'pi pi-sitemap'"
          class="p-button-text p-button-sm"
          :class="{ 'grupla-aktif': grupla }"
          :title="t('stoklar.grupla')"
          :aria-label="t('stoklar.grupla')"
          :aria-pressed="grupla ? 'true' : 'false'"
          :severity="grupla ? 'primary' : undefined"
          @click="grupla = !grupla"
        />
        <Button
          :icon="gosterim === 'tablo' ? 'pi pi-th-large' : 'pi pi-list'"
          class="p-button-text p-button-sm"
          :title="gosterim === 'tablo' ? t('stoklar.kartGorunumu') : t('stoklar.tabloGorunumu')"
          :aria-label="gosterim === 'tablo' ? t('stoklar.kartGorunumu') : t('stoklar.tabloGorunumu')"
          @click="gosterim = gosterim === 'tablo' ? 'kart' : 'tablo'"
        />
      </div>
    </div>

    <div
      id="stok-filtre-karti"
      class="filter-bar filtre-kart"
      :class="{ 'filtre-gizli': !filtreAcik }"
    >
      <!-- REDTEAM/Faz3.3: `p-input-icon-left` PrimeVue 4'te kaldirildi; asagidaki
           `.filter-bar > .p-input-icon-left` CSS kurali da bu yuzden oluydu. -->
      <IconField>
        <InputIcon class="pi pi-search" />
        <InputText
          v-model="filtreArama"
          :placeholder="t('stoklar.filtreArama')"
          :aria-label="t('stoklar.filtreArama')"
          @input="filtreDegisti"
        />
      </IconField>
      <InputText
        v-model="filtreKategori"
        :placeholder="t('stoklar.filtreKategori')"
        :aria-label="t('stoklar.filtreKategori')"
        class="filter-input"
        @input="filtreDegisti"
      />
      <InputText
        v-model="filtreMarka"
        :placeholder="t('stoklar.filtreMarka')"
        :aria-label="t('stoklar.filtreMarka')"
        class="filter-input"
        @input="filtreDegisti"
      />
      <Dropdown
        v-model="filtreStokGrubu"
        :options="stokGruplari"
        :placeholder="t('stoklar.filtreStokGrubu')"
        :aria-label="t('stoklar.filtreStokGrubu')"
        class="filter-dropdown"
        filter
        show-clear
        @change="filtreDegisti"
      />
      <Dropdown
        v-model="filtreDepo"
        :options="depolar"
        option-label="ad"
        option-value="id"
        :placeholder="t('stoklar.filtreDepo')"
        :aria-label="t('stoklar.filtreDepo')"
        :show-clear="true"
        class="filter-dropdown"
        @change="filtreDegisti"
      />
      <!-- Fiyat filtreleri bilerek InputText: InputNumber paste'i engelliyordu
           (Lighthouse paste-preventing-inputs). Deger yine sayisal temizlenir. -->
      <InputText
        :model-value="filtreMinFiyat ?? ''"
        inputmode="decimal"
        :placeholder="t('stoklar.minFiyat')"
        :aria-label="t('stoklar.minFiyat')"
        class="filter-input-sm"
        @input="fiyatFiltresiGuncelle('min', $event)"
      />
      <InputText
        :model-value="filtreMaxFiyat ?? ''"
        inputmode="decimal"
        :placeholder="t('stoklar.maxFiyat')"
        :aria-label="t('stoklar.maxFiyat')"
        class="filter-input-sm"
        @input="fiyatFiltresiGuncelle('max', $event)"
      />
      <Button
        icon="pi pi-times"
        class="p-button-text p-button-sm"
        :title="t('stoklar.temizle')"
        :aria-label="t('stoklar.temizle')"
        @click="filtreTemizle"
      />
      <!-- Stok grubu hızlı filtre çipleri filtrin parçası: ayrı bir satır/kart yok. -->
      <div
        v-if="gosterim === 'tablo' && stokGruplari.length > 1"
        class="grup-cipler"
        role="group"
        :aria-label="t('stoklar.grup')"
      >
        <span class="grup-cip-etiket">{{ t('stoklar.grup') }}:</span>
        <button
          type="button"
          class="grup-cip"
          :class="{ aktif: !filtreStokGrubu }"
          :aria-pressed="!filtreStokGrubu ? 'true' : 'false'"
          @click="grubaFiltrele('')"
        >
          {{ t('stoklar.tumGruplar') }}
        </button>
        <button
          v-for="g in stokGruplari"
          :key="g"
          type="button"
          class="grup-cip"
          :class="{ aktif: filtreStokGrubu === g }"
          :aria-pressed="filtreStokGrubu === g ? 'true' : 'false'"
          @click="grubaFiltrele(g)"
        >
          {{ g }}
        </button>
      </div>
    </div>

    <!-- Ortak ust uc durum bileseni: iskelet / hata / bos liste.
         DataTable'i gizlemeden ONCESI bu blok basilir; boylece veri
         gelmeden "kayit yok" gorunmez ve yukleme sirasinda tablo
         yerlesimi ziplamaz. -->
    <ListeDurumu
      v-if="gosterim === 'tablo' && (stokStore.loading || stokStore.error)"
      :yukleniyor="stokStore.loading"
      :hata="stokStore.error"
      :yeniden-dene="stoklariYukle"
    />

    <template v-if="!stokStore.loading && !stokStore.error && gosterim === 'tablo'">
      <AppDataTable
        v-model:selection="seciliStoklar"
        v-model:expanded-rows="expandedRows"
        :value="stokStore.stoklar"
        :paginator="true"
        :rows="25"
        :rows-per-page-options="[15, 25, 50, 100]"
        :lazy="true"
        :total-records="stokStore.toplamKayit"
        v-bind="grupla ? { rowGroupMode: 'subheader', groupRowsBy: 'stokGrubu' } : {}"
        paginator-template="FirstPageLink PrevPageLink PageLinks NextPageLink LastPageLink RowsPerPageDropdown CurrentPageReport"
        :current-page-report-template="'{totalRecords} ' + $t('common.recordsWord') + ' · {first}-{last}'"
        data-key="id"
        striped-rows
        sort-field="stokGrubu"
        :sort-order="1"
        class="p-datatable-sm"
        :global-filter-fields="['ad', 'stokKodu', 'birim']"
        gorunum-anahtari="stoklar"
        @page="stokSayfaDegisti"
        @row-toggle="fiyatlariYukle($event.data)"
        @row-click="stokSec($event.data)"
      >
        <template #groupheader="slotProps">
          <span class="grup-baslik">
            <i class="pi pi-sitemap" />
            {{ slotProps.data.stokGrubu || t('stoklar.grupsuz') }}
            <span class="grup-adet">{{ grupAdetleri[slotProps.data.stokGrubu || ''] ?? '' }}</span>
          </span>
        </template>
        <template #batch-actions>
          <Button
            v-permission="'STOK_DELETE'"
            :label="t('stoklar.topluSil')"
            icon="pi pi-trash"
            class="p-button-sm p-button-danger"
            @click="batchSil"
          />
          <Button
            :label="t('stoklar.csvAktar')"
            icon="pi pi-download"
            class="p-button-sm p-button-outlined"
            @click="batchCsvExport"
          />
          <Button
            :label="t('stoklar.topluEtiket')"
            icon="pi pi-tags"
            class="p-button-sm p-button-outlined"
            @click="topluEtiketDialog = true"
          />
          <Button
            :label="t('stoklar.barkodUretToplu')"
            icon="pi pi-sparkles"
            class="p-button-sm p-button-outlined"
            @click="barkodUretToplu"
          />
        </template>
        <template #empty>
          <EmptyState
            :message="filtreAktifMi() ? t('stoklar.eslesenYok') : t('stoklar.empty')"
            :sub-message="filtreAktifMi() ? '' : t('stoklar.emptyHint')"
            illustrasyon="depo"
            icon="pi pi-box"
            :action-label="filtreAktifMi() ? '' : t('stoklar.emptyAction')"
            action-icon="pi pi-plus"
            @action="openDialog"
          />
        </template>
        <template #expansion="slotProps">
          <div class="sira-detay">
            <div class="sira-detay-bolum">
              <strong>{{ t('stoklar.fiyatOzeti') }}</strong>
              <div class="fiyat-ozet-grid">
                <span>{{ t('stoklar.alisFiyati') }}: <b>{{ formatCurrency(slotProps.data.fiyat) }}</b></span>
                <span>{{ t('stoklar.satisFiyati') }}: <b>{{ formatCurrency(slotProps.data.satisFiyati) }}</b></span>
                <span>
                  {{ t('stoklar.karMarji') }}:
                  <b :class="marjHesapla(slotProps.data) < 0 ? 'negatif' : 'pozitif'">
                    {{ marjHesapla(slotProps.data) == null ? '-' : '%' + marjHesapla(slotProps.data) }}
                  </b>
                </span>
                <span v-if="slotProps.data.tedarikciFiyat">
                  {{ t('stoklar.tedarikciFiyati') }}: <b>{{ formatCurrency(slotProps.data.tedarikciFiyat) }}</b>
                </span>
                <span>
                  {{ t('stoklar.colStokDegeri') }}:
                  <b>{{ formatCurrency((slotProps.data.miktar || 0) * (slotProps.data.fiyat || 0)) }}</b>
                </span>
              </div>
            </div>
            <div class="sira-detay-bolum">
              <strong>{{ t('stoklar.depoDagilimi') }}</strong>
              <div
                v-if="depoDagilim[slotProps.data.id] && depoDagilim[slotProps.data.id].length"
                class="depo-dagilim-liste"
              >
                <span
                  v-for="d in depoDagilim[slotProps.data.id]"
                  :key="d.depoId"
                  class="depo-chip"
                >
                  {{ d.depoAdi || '-' }}: <b>{{ d.miktar }} {{ slotProps.data.birim || '' }}</b>
                </span>
              </div>
              <span
                v-else
                class="metin-ikincil"
              >{{ t('stoklar.depoYok') }}</span>
            </div>
            <div class="sira-detay-bolum">
              <strong>{{ t('stoklar.fiyatlar') }}</strong>
              <div
                v-if="fiyatListeleri[slotProps.data.id] && fiyatListeleri[slotProps.data.id].length"
                class="depo-dagilim-liste"
              >
                <span
                  v-for="f in fiyatListeleri[slotProps.data.id]"
                  :key="f.id || f.ad"
                  class="depo-chip"
                >
                  {{ f.ad }}: <b>{{ formatCurrency(f.fiyat) }}</b>
                </span>
              </div>
              <span
                v-else
                class="metin-ikincil"
              >{{ t('stoklar.ozelFiyatYok') }}</span>
            </div>
          </div>
        </template>
        <!-- Satira tiklamak detay dialogunu acar. Bileşenlerin (genişletme oku,
             secim kutusu) kendi tiklamaları bu akışı tetiklememeli; aksi
             halde "⋮" menusunu acmak istemek detayi da acardi. -->
        <Column
          expander
          style="width: 2.5rem"
          @click.stop
        >
          <!-- Basliksiz th, td-has-header denetimini dusuruyordu; gorsel
               degisikligi yok, yalnizca ekran okuyucu etiketi. -->
          <template #header>
            <span class="sr-only">{{ t('stoklar.colDetay') }}</span>
          </template>
        </Column>
        <Column
          selection-mode="multiple"
          header-style="width: 2.5rem"
          @click.stop
        >
          <!-- Select-all checkbox'i korunur; yalnizca th'ye gorunmez ad eklenir. -->
          <template #header>
            <span class="sr-only">{{ t('stoklar.colSecim') }}</span>
          </template>
        </Column>
        <Column style="width: 52px">
          <template #header>
            <span class="sr-only">{{ t('stoklar.colGorsel') }}</span>
          </template>
          <template #body="s">
            <img
              v-if="s.data.fotoThumbUrl || s.data.fotoUrl"
              :src="s.data.fotoThumbUrl || s.data.fotoUrl"
              class="satir-thumb"
              alt=""
              loading="lazy"
              decoding="async"
            >
            <span
              v-else
              class="satir-thumb-yok satir-thumb-harf"
              aria-hidden="true"
            >{{ stokBasHarf(s.data.ad) }}</span>
          </template>
        </Column>
        <Column
          field="stokKodu"
          :header="t('stoklar.colStokKodu')"
          sortable
          style="width: 96px"
        />
        <Column
          field="ad"
          :header="t('stoklar.colUrunAdi')"
          sortable
          style="min-width: 150px"
        >
          <template #body="s">
            <div class="stok-ad-hucre">
              <span
                class="stok-ad-metin"
                :title="s.data.ad"
              >{{ s.data.ad }}</span>
              <span
                v-if="s.data.tedarikciAd"
                class="stok-tedarikci-alt"
              ><i
                class="pi pi-building"
                aria-hidden="true"
              /> {{ s.data.tedarikciAd }}</span>
            </div>
          </template>
        </Column>
        <Column
          v-if="!grupla"
          field="stokGrubu"
          :header="t('stoklar.stokGrubu')"
          sortable
          style="width: 96px"
        >
          <template #body="s">
            <span
              v-if="s.data.stokGrubu"
              class="grup-chip"
            >{{ s.data.stokGrubu }}</span>
            <span
              v-else
              class="metin-soluk"
            >-</span>
          </template>
        </Column>
        <Column
          field="birim"
          :header="t('stoklar.colBirim')"
          sortable
          style="width: 70px"
        />
        <Column
          field="miktar"
          :header="t('stoklar.colMiktar')"
          sortable
          class="sayisal"
          style="width: 88px"
        >
          <template #body="s">
            <span :class="s.data.minMiktar && s.data.miktar <= s.data.minMiktar ? 'kritik' : 'normal'">
              {{ s.data.miktar }} {{ s.data.birim || '' }}
            </span>
          </template>
        </Column>
        <Column
          :header="t('stoklar.colDepo')"
          header-class="stok-col-depo"
          body-class="stok-col-depo"
          style="min-width: 100px"
        >
          <template #body="s">
            <div
              v-if="depoDagilim[s.data.id] && depoDagilim[s.data.id].length"
              class="depo-dagilim-mini"
            >
              <span
                v-for="d in depoDagilim[s.data.id]"
                :key="d.depoId"
                class="depo-chip-mini"
              >{{ d.depoAdi || '-' }}: {{ d.miktar }}</span>
            </div>
            <span
              v-else
              class="metin-soluk"
            >-</span>
          </template>
        </Column>
        <Column
          field="fiyat"
          :header="t('stoklar.alisFiyati')"
          sortable
          class="sayisal"
          style="width: 96px"
        >
          <template #body="s">
            <span class="gizli-veri">{{ formatCurrency(s.data.fiyat) }}</span>
          </template>
        </Column>
        <Column
          field="satisFiyati"
          :header="t('stoklar.satisFiyati')"
          sortable
          class="sayisal"
          style="width: 96px"
        >
          <template #body="s">
            <span class="gizli-veri">{{ s.data.satisFiyati ? formatCurrency(s.data.satisFiyati) : '-' }}</span>
          </template>
        </Column>
        <Column
          :header="t('stoklar.karMarji')"
          class="sayisal"
          style="width: 90px"
        >
          <template #body="s">
            <span
              v-if="marjHesapla(s.data) != null"
              :class="marjHesapla(s.data) < 0 ? 'negatif' : 'pozitif'"
            >%{{ marjHesapla(s.data) }}</span>
            <span
              v-else
              class="metin-soluk"
            >-</span>
          </template>
        </Column>
        <Column style="width: 48px">
          <template #header>
            <span class="sr-only">{{ t('stoklar.colKritik') }}</span>
          </template>
          <template #body="s">
            <i
              v-if="s.data.minMiktar && s.data.miktar <= s.data.minMiktar"
              class="pi pi-exclamation-triangle kritik-ikon"
              :title="t('stoklar.colKritik')"
              role="img"
              :aria-label="t('stoklar.colKritik')"
            />
          </template>
        </Column>
        <Column
          :header="t('common.actions')"
          class="stok-islem-kolon"
          style="width: 82px"
        >
          <template #body="s">
            <div class="satir-islemler">
              <Button
                icon="pi pi-pencil"
                class="p-button-rounded p-button-sm p-button-text stok-duzenle-btn"
                :title="t('common.edit')"
                :aria-label="t('common.edit')"
                @click.stop="editStok(s.data)"
              />
              <SatirEylemleri
                :gorunur="{ duzenle: false, cogalt: false, sil: false }"
                :items="stokEylemleri(s.data)"
                :baslik="s.data.ad"
              />
            </div>
          </template>
        </Column>
      </AppDataTable>
    </template>

    <!-- Kart gorunumunde de yukleme/hata/bos durumlari tablo ile ayni dilde goster. -->
    <ListeDurumu
      v-if="gosterim === 'kart' && (stokStore.loading || stokStore.error)"
      yuzey
      :yukleniyor="stokStore.loading"
      :hata="stokStore.error"
      :yeniden-dene="stoklariYukle"
      class="stok-kart-durum"
      data-test="stok-kart-durum"
    />
    <div
      v-if="!stokStore.loading && !stokStore.error && gosterim === 'kart'"
      class="stok-kartlar"
    >
      <StokKart
        v-for="s in stokStore.stoklar"
        :key="s.id"
        :stok="s"
        @sec="stokSec"
        @duzenle="editStok"
        @sil="confirmDel"
      />
      <EmptyState
        v-if="stokStore.stoklar.length === 0"
        yuzey
        :message="filtreAktifMi() ? t('stoklar.eslesenYok') : t('stoklar.empty')"
        :sub-message="filtreAktifMi() ? '' : t('stoklar.emptyHint')"
        illustrasyon="depo"
        icon="pi pi-box"
        :action-label="filtreAktifMi() ? '' : t('stoklar.emptyAction')"
        action-icon="pi pi-plus"
        class="full-width"
        @action="openDialog"
      />
    </div>

    <AppDialog
      v-model:visible="showDialog"
      :header="editingId ? t('stoklar.urunDuzenle') : t('stoklar.yeniUrunDialog')"
      :modal="true"
      size="lg"
      class="stok-form-dialog"
    >
      <!-- Hata ozeti sekmelerin ustunde sabit kalir: kullanici hangi sekmede
           olursa olsun formun neden kaydedilmedigini gorur. -->
      <p
        v-if="formHatalariVar"
        class="form-hata-ozet"
        role="alert"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        {{ t('stoklar.formHatalariVar') }}
      </p>

      <!-- Dort sekmeli duzen: urun alanlari mantiksal gruplara ayrilir.
           Panel alani sabit yuksekliktedir ve kendi icinde kayar; sekmeler
           arasi geciste dialog yuksekligi ziplamaz (Cari Hesap formuyla ayni
           usul). -->
      <div class="dialog-form">
        <TabView
          v-model:active-index="aktifSekme"
          class="form-sekmeler"
          :pt="{ root: { role: 'group' }, nav: { role: 'tablist' } }"
          scrollable
        >
          <TabPanel>
            <template #header>
              <span class="sekme-baslik">
                <i
                  class="pi pi-id-card"
                  aria-hidden="true"
                />
                <span>{{ t('stoklar.sekmeTemel') }}</span>
              </span>
            </template>
            <div class="form-sekme-icerik">
              <div class="form-row">
                <div class="form-grup form-grup--tam">
                  <label for="stok-urun-adi">{{ t('stoklar.urunAdi') }}</label>
                  <InputText
                    id="stok-urun-adi"
                    v-model="form.ad"
                    :placeholder="t('stoklar.urunAdiPlaceholder')"
                    :class="{ 'p-invalid': formHatalar.ad }"
                    class="w-full"
                    required
                    :aria-invalid="formHatalar.ad ? 'true' : 'false'"
                    :aria-describedby="formHatalar.ad ? 'stok-urun-adi-hata' : undefined"
                    @input="formHatalar.ad = ''"
                  />
                  <small
                    v-if="formHatalar.ad"
                    id="stok-urun-adi-hata"
                    class="alan-hata"
                  >{{ formHatalar.ad }}</small>
                </div>
              </div>
              <div class="form-row">
                <div class="form-grup">
                  <label
                    id="stok-birim-etiket"
                    for="stok-birim"
                  >{{ t('stoklar.birim') }}</label>
                  <Dropdown
                    v-model="form.birim"
                    input-id="stok-birim"
                    aria-labelledby="stok-birim-etiket"
                    :options="['Adet', 'Koli', 'Kg', 'Metre', 'Litre', 'Paket']"
                    :placeholder="t('stoklar.seciniz')"
                    class="w-full"
                  />
                </div>
                <div class="form-grup">
                  <label for="stok-stok-kodu">{{ t('stoklar.stokKodu') }}</label>
                  <InputText
                    id="stok-stok-kodu"
                    v-model="form.stokKodu"
                    :placeholder="t('stoklar.stokKoduPlaceholder')"
                    class="w-full"
                  />
                </div>
              </div>
              <div class="form-row">
                <div class="form-grup form-grup--tam">
                  <label for="stok-barkod">{{ t('stoklar.barkod') }}</label>
                  <div class="barkod-alan">
                    <InputText
                      id="stok-barkod"
                      v-model="form.barkod"
                      :placeholder="t('stoklar.barkodPlaceholder')"
                      class="w-full"
                    />
                    <Button
                      :label="t('stoklar.uret')"
                      icon="pi pi-sparkles"
                      class="p-button-sm p-button-outlined"
                      :loading="barkodOneriYukleniyor"
                      :title="t('stoklar.barkodUret')"
                      @click="barkodOnerForma"
                    />
                  </div>
                  <small class="alan-ipucu">{{ t('stoklar.barkodIpucu') }}</small>
                </div>
              </div>
              <div class="form-row">
                <div class="form-grup">
                  <label for="stok-marka">{{ t('stoklar.marka') }}</label>
                  <InputText
                    id="stok-marka"
                    v-model="form.marka"
                    :placeholder="t('stoklar.markaPlaceholder')"
                    class="w-full"
                  />
                </div>
                <div class="form-grup">
                  <label for="stok-kategori">{{ t('stoklar.kategori') }}</label>
                  <AutoComplete
                    v-model="form.kategori"
                    input-id="stok-kategori"
                    :suggestions="kategoriOnerileri"
                    :placeholder="t('stoklar.kategoriPlaceholder')"
                    class="w-full"
                    :force-selection="false"
                    dropdown
                    :pt="{ dropdown: { 'aria-label': t('stoklar.kategori') } }"
                  />
                  <small class="alan-ipucu">{{ t('stoklar.kategoriIpucu') }}</small>
                </div>
              </div>
              <div class="form-row">
                <div class="form-grup">
                  <label for="stok-grubu">{{ t('stoklar.stokGrubu') }}</label>
                  <AutoComplete
                    v-model="form.stokGrubu"
                    input-id="stok-grubu"
                    :suggestions="stokGruplari"
                    :placeholder="t('stoklar.stokGrubuPlaceholder')"
                    class="w-full"
                    :force-selection="false"
                    dropdown
                    :pt="{ dropdown: { 'aria-label': t('stoklar.stokGrubu') } }"
                  />
                  <small class="alan-ipucu">{{ t('stoklar.stokGrubuIpucu') }}</small>
                </div>
                <div class="form-grup">
                  <label for="stok-raf-no">{{ t('stoklar.rafNo') }}</label>
                  <InputText
                    id="stok-raf-no"
                    v-model="form.rafNo"
                    :placeholder="t('stoklar.rafNoPlaceholder')"
                    class="w-full"
                  />
                </div>
              </div>
              <div class="form-row">
                <div class="form-grup form-grup--tam">
                  <label for="stok-foto-input">{{ t('stoklar.urunFotografi') }}</label>
                  <div class="foto-satir">
                    <img
                      v-if="form.fotoUrl || form.fotoThumbUrl"
                      :src="form.fotoThumbUrl || form.fotoUrl"
                      class="foto-onizle"
                      :alt="t('stoklar.urunFotografi')"
                      loading="lazy"
                      decoding="async"
                    >
                    <input
                      id="stok-foto-input"
                      ref="fotoInput"
                      type="file"
                      accept="image/*"
                      hidden
                      @change="fotoSec"
                    >
                    <Button
                      :label="t('stoklar.fotografYukle')"
                      icon="pi pi-image"
                      class="p-button-outlined"
                      @click="$refs.fotoInput.click()"
                    />
                    <Button
                      v-if="form.fotoUrl || form.fotoThumbUrl"
                      :label="t('stoklar.kaldir')"
                      icon="pi pi-times"
                      class="p-button-text p-button-danger"
                      @click="form.fotoUrl = ''; form.fotoThumbUrl = ''"
                    />
                  </div>
                </div>
              </div>
              <div class="form-row">
                <div class="form-grup form-grup--tam">
                  <label for="stok-aciklama">{{ t('common.description') }}</label>
                  <Textarea
                    id="stok-aciklama"
                    v-model="form.aciklama"
                    rows="2"
                    class="w-full"
                  />
                </div>
              </div>
            </div>
          </TabPanel>

          <TabPanel>
            <template #header>
              <span class="sekme-baslik">
                <i
                  class="pi pi-wallet"
                  aria-hidden="true"
                />
                <span>{{ t('stoklar.sekmeFiyatStok') }}</span>
              </span>
            </template>
            <div class="form-sekme-icerik">
              <div class="form-row">
                <div class="form-grup">
                  <label for="stok-alis-fiyati">{{ t('stoklar.alisFiyati') }}</label>
                  <InputNumber
                    v-model="form.fiyat"
                    input-id="stok-alis-fiyati"
                    :min="0"
                    :min-fraction-digits="2"
                    class="w-full"
                  />
                </div>
                <div class="form-grup">
                  <label for="stok-satis-fiyati">{{ t('stoklar.satisFiyati') }}</label>
                  <InputNumber
                    v-model="form.satisFiyati"
                    input-id="stok-satis-fiyati"
                    :min="0"
                    :min-fraction-digits="2"
                    class="w-full"
                  />
                </div>
              </div>
              <div class="form-row">
                <div class="form-grup">
                  <label for="stok-kdv-orani">{{ t('stoklar.kdvOrani') }}</label>
                  <InputNumber
                    v-model="form.kdvOrani"
                    input-id="stok-kdv-orani"
                    :min="0"
                    :max="100"
                    class="w-full"
                    placeholder="%"
                  />
                </div>
                <div class="form-grup">
                  <label for="stok-agirlik">{{ t('stoklar.agirlik') }}</label>
                  <InputNumber
                    v-model="form.agirlik"
                    input-id="stok-agirlik"
                    :min="0"
                    :min-fraction-digits="2"
                    class="w-full"
                  />
                </div>
              </div>
              <div class="form-row">
                <div class="form-grup">
                  <label for="stok-mevcut-miktar">{{ t('stoklar.mevcutMiktar') }}</label>
                  <InputNumber
                    v-model="form.miktar"
                    input-id="stok-mevcut-miktar"
                    :min="0"
                    :min-fraction-digits="0"
                    class="w-full"
                  />
                </div>
                <div class="form-grup">
                  <label for="stok-min-miktar">{{ t('stoklar.minStok') }}</label>
                  <InputNumber
                    v-model="form.minMiktar"
                    input-id="stok-min-miktar"
                    :min="0"
                    :min-fraction-digits="0"
                    class="w-full"
                  />
                </div>
              </div>
              <div class="form-row">
                <div class="form-grup">
                  <label
                    id="stok-maliyet-yontemi-etiket"
                    for="stok-maliyet-yontemi"
                  >{{ t('stoklar.maliyetYontemi') }}</label>
                  <Dropdown
                    v-model="form.maliyetYontemi"
                    input-id="stok-maliyet-yontemi"
                    aria-labelledby="stok-maliyet-yontemi-etiket"
                    :options="maliyetYontemiSecenekleri"
                    option-label="label"
                    option-value="value"
                    :placeholder="t('stoklar.seciniz')"
                    class="w-full"
                  />
                </div>
                <div class="form-grup">
                  <label
                    id="stok-varsayilan-depo-etiket"
                    for="stok-varsayilan-depo"
                  >{{ t('stoklar.varsayilanDepo') }}</label>
                  <Dropdown
                    v-model="form.varsayilanDepoId"
                    input-id="stok-varsayilan-depo"
                    aria-labelledby="stok-varsayilan-depo-etiket"
                    :options="depolar"
                    option-label="ad"
                    option-value="id"
                    show-clear
                    :placeholder="t('stoklar.varsayilanDepoSecin')"
                    class="w-full"
                  />
                </div>
              </div>
              <div class="form-row">
                <div class="form-grup form-grup--tam coklu-fiyat-bolumu">
                  <div class="coklu-fiyat-baslik">
                    <label for="stok-fiyat-ad-0">{{ t('stoklar.fiyatlar') }}</label>
                    <span class="coklu-fiyat-ipucu">{{ t('stoklar.fiyatIpuclari') }}</span>
                  </div>
                  <div
                    v-for="(f, fiyatIdx) in form.fiyatlar"
                    :key="f.id || f.ad"
                    class="coklu-fiyat-satir"
                  >
                    <InputText
                      :id="'stok-fiyat-ad-' + fiyatIdx"
                      v-model="f.ad"
                      :placeholder="t('stoklar.fiyatAdiPlaceholder')"
                      :aria-label="t('stoklar.fiyatAdi')"
                      class="fiyat-ad-input"
                    />
                    <InputNumber
                      v-model="f.fiyat"
                      :input-id="'stok-fiyat-tutar-' + fiyatIdx"
                      mode="currency"
                      currency="TRY"
                      locale="tr-TR"
                      :min-fraction-digits="2"
                      :aria-label="t('common.amount')"
                      class="fiyat-tutar-input"
                    />
                    <Button
                      icon="pi pi-trash"
                      :aria-label="$t('common.delete')"
                      class="p-button-rounded p-button-text p-button-danger"
                      @click="fiyatSil(f)"
                    />
                  </div>
                  <Button
                    :label="t('stoklar.fiyatEkle')"
                    icon="pi pi-plus"
                    size="small"
                    class="p-button-outlined"
                    @click="fiyatEkle"
                  />
                </div>
              </div>
            </div>
          </TabPanel>

          <TabPanel>
            <template #header>
              <span class="sekme-baslik">
                <i
                  class="pi pi-truck"
                  aria-hidden="true"
                />
                <span>{{ t('stoklar.sekmeTedarikci') }}</span>
              </span>
            </template>
            <div class="form-sekme-icerik">
              <div class="form-row">
                <div class="form-grup form-grup--tam">
                  <label
                    id="stok-tedarikci-etiket"
                    for="stok-tedarikci"
                  >{{ t('stoklar.tedarikci') }}</label>
                  <Dropdown
                    v-model="form.tedarikciId"
                    input-id="stok-tedarikci"
                    aria-labelledby="stok-tedarikci-etiket"
                    :options="tedarikciOnerileri"
                    option-label="ad"
                    option-value="id"
                    :placeholder="t('stoklar.tedarikciSecin')"
                    class="w-full"
                    show-clear
                    filter
                    filter-by="ad,vergiNumarasi,telefon"
                    :loading="tedarikciOnerileriYukleniyor"
                    @filter="tedarikciAra"
                  />
                </div>
              </div>
              <div class="form-row">
                <div class="form-grup">
                  <label for="stok-tedarikci-stok-kodu">{{ t('stoklar.tedarikciStokKodu') }}</label>
                  <InputText
                    id="stok-tedarikci-stok-kodu"
                    v-model="form.tedarikciStokKodu"
                    :placeholder="t('stoklar.tedarikciStokKoduPlaceholder')"
                    class="w-full"
                  />
                </div>
                <div class="form-grup">
                  <label for="stok-tedarikci-fiyati">{{ t('stoklar.tedarikciFiyati') }}</label>
                  <InputNumber
                    v-model="form.tedarikciFiyat"
                    input-id="stok-tedarikci-fiyati"
                    :min="0"
                    :min-fraction-digits="2"
                    class="w-full"
                  />
                </div>
              </div>
              <div class="form-row">
                <div class="form-grup">
                  <label for="stok-birim2">{{ t('stoklar.birim2') }}</label>
                  <InputText
                    id="stok-birim2"
                    v-model="form.birim2"
                    :placeholder="t('stoklar.birim2Placeholder')"
                    class="w-full"
                  />
                </div>
                <div class="form-grup">
                  <label for="stok-cevrim-katsayisi">{{ t('stoklar.cevrimKatsayisi') }}</label>
                  <InputNumber
                    v-model="form.cevrimKatsayisi"
                    input-id="stok-cevrim-katsayisi"
                    :min="0"
                    :min-fraction-digits="4"
                    class="w-full"
                    placeholder="1.0000"
                  />
                </div>
              </div>
            </div>
          </TabPanel>

          <TabPanel>
            <template #header>
              <span class="sekme-baslik">
                <i
                  class="pi pi-sliders-h"
                  aria-hidden="true"
                />
                <span>{{ t('stoklar.sekmeEk') }}</span>
              </span>
            </template>
            <div class="form-sekme-icerik">
              <div class="form-row">
                <div class="form-grup">
                  <label for="stok-plu-kodu">{{ t('stoklar.pluKodu') }}</label>
                  <InputText
                    id="stok-plu-kodu"
                    v-model="form.pluKodu"
                    :placeholder="t('stoklar.pluPlaceholder')"
                    inputmode="numeric"
                    maxlength="5"
                    class="w-full"
                    :class="{ 'p-invalid': formHatalar.plu }"
                    autocomplete="off"
                    :aria-invalid="formHatalar.plu ? 'true' : 'false'"
                    :aria-describedby="formHatalar.plu ? 'stok-plu-kodu-hata' : 'stok-plu-kodu-ipucu'"
                    @input="formHatalar.plu = ''"
                  />
                  <small
                    v-if="formHatalar.plu"
                    id="stok-plu-kodu-hata"
                    class="alan-hata"
                  >{{ formHatalar.plu }}</small>
                  <small
                    v-else
                    id="stok-plu-kodu-ipucu"
                    class="alan-ipucu"
                  >{{ t('stoklar.pluIpucu') }}</small>
                </div>
                <div class="form-grup">
                  <label
                    id="stok-terazi-tipi-etiket"
                    for="stok-terazi-tipi"
                  >{{ t('stoklar.teraziTipi') }}</label>
                  <Select
                    v-model="form.teraziTipi"
                    input-id="stok-terazi-tipi"
                    aria-labelledby="stok-terazi-tipi-etiket"
                    :options="teraziTipiSecenekleri"
                    option-label="label"
                    option-value="value"
                    class="w-full"
                  />
                </div>
              </div>
              <div class="form-row">
                <div class="form-grup">
                  <label for="stok-dekor-kodu">{{ t('stoklar.dekorKodu') }}</label>
                  <InputText
                    id="stok-dekor-kodu"
                    v-model="form.dekorKodu"
                    :placeholder="t('stoklar.dekorKoduPlaceholder')"
                    class="w-full"
                    autocomplete="off"
                  />
                </div>
                <div class="form-grup">
                  <label
                    id="stok-izleme-tipi-etiket"
                    for="stok-izleme-tipi"
                  >{{ t('stoklar.izlemeTipi') }}</label>
                  <Select
                    v-model="form.izlemeTipi"
                    input-id="stok-izleme-tipi"
                    aria-labelledby="stok-izleme-tipi-etiket"
                    :options="izlemeTipiSecenekleri"
                    option-label="label"
                    option-value="value"
                    class="w-full"
                  />
                </div>
              </div>
              <div class="form-row">
                <div class="form-grup">
                  <label for="stok-olcum-hassasiyeti">{{ t('stoklar.olcumHassasiyeti') }}</label>
                  <InputNumber
                    v-model="form.olcumHassasiyeti"
                    input-id="stok-olcum-hassasiyeti"
                    :min="0"
                    :max="4"
                    :use-grouping="false"
                    class="w-full"
                  />
                  <small class="alan-ipucu">{{ t('stoklar.olcumHassasiyetiIpucu') }}</small>
                </div>
                <div class="form-grup">
                  <label for="stok-bolunebilir">{{ t('stoklar.bolunebilir') }}</label>
                  <div class="toggle-alan">
                    <ToggleSwitch
                      v-model="form.bolunebilir"
                      input-id="stok-bolunebilir"
                    />
                    <small class="alan-ipucu">{{ t('stoklar.bolunebilirIpucu') }}</small>
                  </div>
                </div>
              </div>
              <div
                v-if="form.ustStokId"
                class="form-row"
              >
                <div class="form-grup form-grup--tam">
                  <label for="stok-varyant-ozellikleri">{{ t('stoklar.varyantOzellikleri') }}</label>
                  <InputText
                    id="stok-varyant-ozellikleri"
                    v-model="form.varyantOzellikleri"
                    :placeholder="t('stoklar.varyantOzellikOrnek')"
                    class="w-full"
                    autocomplete="off"
                  />
                  <small class="alan-ipucu">{{ t('stoklar.ustUrun') }} #{{ form.ustStokId }}</small>
                </div>
              </div>
            </div>
          </TabPanel>
        </TabView>
      </div>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          @click="showDialog = false"
        />
        <Button
          :label="editingId ? t('stoklar.guncelle') : t('common.save')"
          icon="pi pi-check"
          :loading="saving"
          @click="saveStok"
        />
      </template>
    </AppDialog>

    <StokHareketDialog
      v-model:visible="showHareketDialog"
      v-model:miktar="hareketForm.miktar"
      v-model:hareket-tarihi="hareketForm.hareketTarihi"
      v-model:cari-hesap-id="hareketForm.cariHesapId"
      v-model:depo-id="hareketForm.depoId"
      v-model:aciklama="hareketForm.aciklama"
      :baslik="hareketBaslik"
      :tur="hareketTur"
      :depolar="depolar"
      :loading="saving"
      @kaydet="saveHareket"
    />

    <StokTopluFiyatDialog
      v-model:visible="batchFiyatDialog"
      v-model:yon="batchFiyatForm.yon"
      v-model:oran="batchFiyatForm.oran"
      v-model:kategori="batchFiyatForm.kategori"
      v-model:stok-grubu="batchFiyatForm.stokGrubu"
      :gruplar="stokGruplari"
      :loading="batchLoading"
      @uygula="batchFiyatUygula"
    />

    <StokDetayDialog
      v-model:visible="showDetailDialog"
      :stok="detailStok"
      :hareketler="hareketler"
      :hareketler-yukleniyor="hareketlerYukleniyor"
      :depo-dagilim="detailStok ? (depoDagilim[detailStok.id] || []) : []"
      :depolar="depolar"
      @giris="openHareketDialog('GIRIS')"
      @cikis="openHareketDialog('CIKIS')"
      @hareket-sil="delHareket"
      @transfer-tamam="transferSonrasiYenile"
      @etiket="detailStok && barkodEtiket(detailStok)"
      @ek-barkod="detailStok && openBarkodYonetim(detailStok)"
      @varyant="detailStok && openVaryantYonetim(detailStok)"
    />

    <BarkodEtiketDialog
      v-model:visible="etiketDialog"
      :stok="etiketStok"
    />

    <StokBarkodYonetimi
      v-model:visible="barkodYonetimDialog"
      :stok="barkodYonetimStok"
    />

    <StokVaryantDialog
      v-model:visible="varyantDialog"
      :stok="varyantStok"
      @degisti="varyantSonrasiYenile"
      @duzenle="editStok"
    />

    <AppDialog
      v-model:visible="topluEtiketDialog"
      :modal="true"
      size="xs"
    >
      <template #header>
        <div class="dialog-baslik">
          <i class="pi pi-tags" />
          <span>{{ t('stoklar.topluEtiketBaslik') }}</span>
        </div>
      </template>
      <p style="font-size: var(--font-md); color: var(--text-secondary); margin-top: 0">
        {{ t('stoklar.topluEtiketAciklama') }}
      </p>
      <div class="form-grup">
        <label for="toplu-etiket-tip">{{ t('stoklar.etiketTipi') }}</label>
        <AppSegment
          id="toplu-etiket-tip"
          v-model="topluEtiketTip"
          :options="etiketTipSecenekleri"
          boyut="md"
          tam-genislik
          :allow-empty="false"
          :aria-etiketi="t('stoklar.etiketTipi')"
        />
      </div>
      <div class="form-grup">
        <label for="toplu-etiket-adet">{{ t('stoklar.adetEtiket') }}</label>
        <InputNumber
          v-model="topluEtiketAdet"
          input-id="toplu-etiket-adet"
          :min="1"
          :max="100"
          class="w-full"
        />
      </div>
      <div
        v-if="topluEtiketTekUrun"
        class="form-grup"
      >
        <label for="toplu-etiket-barkod">{{ t('stoklar.etiketBarkodSec') }}</label>
        <Select
          v-if="topluEtiketEkBarkodlar.length"
          v-model="topluEtiketBarkod"
          input-id="toplu-etiket-barkod"
          :options="topluEtiketBarkodSecenekleri"
          option-label="label"
          option-value="value"
          class="w-full"
        />
        <small
          v-else
          class="alan-ipucu"
        >{{ topluEtiketBarkodYukleniyor ? '…' : t('stoklar.ekBarkodYok') }}</small>
      </div>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          @click="topluEtiketDialog = false"
        />
        <Button
          :label="t('stoklar.etiketIndir')"
          icon="pi pi-file-pdf"
          :loading="topluEtiketYukleniyor"
          @click="topluEtiketIndir"
        />
      </template>
    </AppDialog>

    <StokRaporDialoglari
      v-model:degerleme-visible="degerlemeDialog"
      v-model:oneri-visible="oneriDialog"
      :degerleme-verisi="degerlemeVerisi"
      :oneri-verisi="oneriVerisi"
    />
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useToast } from 'primevue/usetoast'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { useConfirm } from 'primevue/useconfirm'
import { useI18n } from 'vue-i18n'
import { useStokStore } from '../stores/stokStore.js'
import { useCariOnerileri } from '../composables/useCariOnerileri.js'
import { stokAPI, excelAPI, uploadAPI, depoAPI, raporAPI } from '../api/index.js'
import { unwrapList } from '../api/utils/unwrap.js'
import EmptyState from '../components/EmptyState.vue'
import AppSegment from '../components/AppSegment.vue'
import AppDialog from '../components/AppDialog.vue'
import ListeDurumu from '../components/ListeDurumu.vue'
import IlkZiyaretIpuclari from '../components/IlkZiyaretIpuclari.vue'
import StokHareketDialog from '../components/StokHareketDialog.vue'
import StokTopluFiyatDialog from '../components/StokTopluFiyatDialog.vue'
import StokDetayDialog from '../components/StokDetayDialog.vue'
import StokKart from '../components/StokKart.vue'
import BarkodEtiketDialog from '../components/BarkodEtiketDialog.vue'
import StokBarkodYonetimi from '../components/StokBarkodYonetimi.vue'
import StokVaryantDialog from '../components/StokVaryantDialog.vue'
import StokRaporDialoglari from '../components/StokRaporDialoglari.vue'
import { useKisayollar } from '../composables/useKisayollar.js'
import { useMobilEkran } from '../composables/useMobilEkran.js'
import { useFormKorumasi } from '../composables/useFormKorumasi.js'
import { useGeriAl } from '../composables/useGeriAl.js'
import { resimDogrula } from '../utils/dosyaDogrula.js'
import { resimSikistir } from '../utils/resimSikistir.js'
import { topluEtiketKalemleri } from '../utils/etiketKalemleri.js'
import { formatCurrency, getLocalDateString } from '../utils/format.js'

const toast = useToast()
const toastBildirim = useToastBildirim()
const confirm = useConfirm()
const { t } = useI18n()
const stokStore = useStokStore()
const route = useRoute()
const router = useRouter()
const mobil = useMobilEkran('(max-width: 768px)')

useKisayollar({
  yeni: () => openDialog(),
  iptal: () => {
    showDialog.value = false
  },
  kaydet: () => saveStok()
})

const filtreArama = ref('')
const filtreKategori = ref('')
const filtreMarka = ref('')
const filtreStokGrubu = ref('')
const filtreDepo = ref(null)
const filtreMinFiyat = ref(null)
const filtreMaxFiyat = ref(null)

// Ust arac cubugu "Islemler" menusu + KPI ozeti.
const islemMenu = ref(null)
const stokOzet = ref({})

const ozetYukle = async () => {
  try {
    const r = await stokAPI.ozet()
    stokOzet.value = r.data || {}
  } catch {
    stokOzet.value = {}
  }
}

const stokSayfa = ref(0)
const stokSayfaBoyutu = ref(25)
let stokAramaZaman = null

const seciliStokId = ref(null)
const seciliStoklar = ref([])
const stokHareketler = ref([])
// Stok değerleme (ortalama + FIFO) ve sipariş önerisi raporları.
const degerlemeDialog = ref(false)
const degerlemeVerisi = ref(null)
const oneriDialog = ref(false)
const oneriVerisi = ref([])

const degerlemeAc = async () => {
  degerlemeDialog.value = true
  try {
    const r = await raporAPI.stokDegerleme()
    degerlemeVerisi.value = r.data || null
  } catch {
    degerlemeVerisi.value = null
  }
}

const oneriAc = async () => {
  oneriDialog.value = true
  try {
    const r = await raporAPI.siparisOnerisi()
    oneriVerisi.value = Array.isArray(r.data) ? r.data : []
  } catch {
    oneriVerisi.value = []
  }
}

const showDetailDialog = ref(false)
const detailStok = ref(null)
const hareketler = ref([])
const hareketlerYukleniyor = ref(false)
const saving = ref(false)
// Gorunum tercihi ilk render'dan once belirlenir: mobilde tablo render edilip
// sonra karta gecilirse filtre cubugu/toolbar kaybolurken CLS olusur.
const gosterim = ref(
  typeof window !== 'undefined' && typeof window.matchMedia === 'function'
    && window.matchMedia('(max-width: 768px)').matches
    ? 'kart'
    : 'tablo'
)

// Mobil/PWA: filtre paneli varsayilan kapali, masaustunde her zaman acik (CSS ile).
const filtreAcik = ref(true)
const aktifFiltreSayisi = computed(() => {
  let n = 0
  if (filtreArama.value) n++
  if (filtreKategori.value) n++
  if (filtreMarka.value) n++
  if (filtreStokGrubu.value) n++
  if (filtreDepo.value) n++
  if (filtreMinFiyat.value != null && filtreMinFiyat.value !== '') n++
  if (filtreMaxFiyat.value != null && filtreMaxFiyat.value !== '') n++
  return n
})

const etiketDialog = ref(false)
const etiketStok = ref(null)

const barkodEtiket = (stok) => {
  etiketStok.value = stok
  etiketDialog.value = true
}

const barkodYonetimDialog = ref(false)
const barkodYonetimStok = ref(null)
const openBarkodYonetim = (s) => {
  barkodYonetimStok.value = s
  barkodYonetimDialog.value = true
}

const varyantDialog = ref(false)
const varyantStok = ref(null)
const openVaryantYonetim = (s) => {
  varyantStok.value = s
  varyantDialog.value = true
}
const varyantSonrasiYenile = async () => {
  await Promise.allSettled([stoklariYukle(), ozetYukle()])
}

// Otomatik barkod: barkodu bos urunlere sirket ici EAN-13 uretir/kaydeder.
const barkodUretTek = async (stok) => {
  try {
    const { data } = await stokAPI.barkodUret([stok.id])
    const adet = data?.uretildi || 0
    if (adet > 0) {
      toastBildirim.basarili(t('stoklar.barkodUretildi', { n: adet }))
      await stoklariYukle()
    } else {
      toastBildirim.uyari(t('stoklar.barkodZatenVar'))
    }
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('stoklar.islemBasarisiz'))
  }
}

const barkodUretToplu = async () => {
  const secili = seciliStoklar.value || []
  if (!secili.length) return
  try {
    const { data } = await stokAPI.barkodUret(secili.map((s) => s.id))
    const adet = data?.uretildi || 0
    if (adet > 0) {
      toastBildirim.basarili(t('stoklar.barkodUretildi', { n: adet }))
      await stoklariYukle()
      seciliStoklar.value = []
    } else {
      toastBildirim.uyari(t('stoklar.barkodZatenVar'))
    }
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('stoklar.islemBasarisiz'))
  }
}

// Faz 5: toplu etiket (seçili ürünler, adetli, tip seçimli)
const topluEtiketDialog = ref(false)
const topluEtiketTip = ref('BARKOD')
const topluEtiketAdet = ref(1)
const topluEtiketYukleniyor = ref(false)
const etiketTipSecenekleri = computed(() => [
  { label: t('stoklar.etiketBarkod'), value: 'BARKOD' },
  { label: t('stoklar.etiketQr'), value: 'QR' }
])

// Toplu etikette ek barkod secimi yalnizca TEK urun seciliyken sunulur; coklu
// secimde birincil barkod kullanilir (istek sayisini ve karmasikligi sinirlar).
const topluEtiketTekUrun = computed(() => (seciliStoklar.value || []).length === 1)
const topluEtiketBarkod = ref('')
const topluEtiketEkBarkodlar = ref([])
const topluEtiketBarkodYukleniyor = ref(false)
const topluEtiketBarkodSecenekleri = computed(() => [
  { label: t('stoklar.etiketBarkodBirincil'), value: '' },
  ...topluEtiketEkBarkodlar.value.map((b) => ({ label: b.barkod, value: b.barkod }))
])

const topluEtiketBarkodlariYukle = async () => {
  topluEtiketBarkod.value = ''
  topluEtiketEkBarkodlar.value = []
  if (!topluEtiketTekUrun.value) return
  const stok = seciliStoklar.value[0]
  if (!stok?.id || typeof stokAPI.barkodlar !== 'function') return
  topluEtiketBarkodYukleniyor.value = true
  try {
    const r = await stokAPI.barkodlar(stok.id)
    topluEtiketEkBarkodlar.value = unwrapList(r).filter(
      (b) => b?.barkod && b.barkod !== stok.barkod
    )
  } catch {
    topluEtiketEkBarkodlar.value = []
  } finally {
    topluEtiketBarkodYukleniyor.value = false
  }
}

watch(
  () => [topluEtiketDialog.value, (seciliStoklar.value || []).map((s) => s.id).join(',')],
  ([acik]) => {
    if (acik) topluEtiketBarkodlariYukle()
  }
)

const topluEtiketIndir = async () => {
  const secili = seciliStoklar.value || []
  if (!secili.length) return
  topluEtiketYukleniyor.value = true
  try {
    const payload = {
      tip: topluEtiketTip.value,
      kalemler: topluEtiketKalemleri(
        secili,
        topluEtiketAdet.value,
        topluEtiketBarkod.value
      )
    }
    const { data } = await stokAPI.topluEtiket(payload)
    const url = URL.createObjectURL(data)
    const a = document.createElement('a')
    a.href = url
    a.download = `etiketler-${Date.now()}.pdf`
    a.click()
    setTimeout(() => URL.revokeObjectURL(url), 60000)
    topluEtiketDialog.value = false
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('stoklar.islemBasarisiz'))
  } finally {
    topluEtiketYukleniyor.value = false
  }
}

const showDialog = ref(false)
const editingId = ref(null)
const maliyetYontemiSecenekleri = computed(() => [
  { label: t('stoklar.ortalamaMaliyet'), value: 'ORTALAMA' },
  { label: t('stoklar.fifo'), value: 'FIFO' },
  { label: t('stoklar.lifo'), value: 'LIFO' }
])
const teraziTipiSecenekleri = computed(() => [
  { label: t('stoklar.teraziYok'), value: '' },
  { label: t('stoklar.teraziFiyat'), value: 'FIYAT' },
  { label: t('stoklar.teraziAgirlik'), value: 'AGIRLIK' }
])
const izlemeTipiSecenekleri = computed(() => [
  { label: t('stoklar.izlemeAdet'), value: 'ADET' },
  { label: t('stoklar.izlemeSeri'), value: 'SERI' },
  { label: t('stoklar.izlemeLot'), value: 'LOT' },
  { label: t('stoklar.izlemeRulo'), value: 'RULO' }
])
const form = ref({
  stokKodu: '',
  barkod: '',
  ad: '',
  birim: '',
  birim2: '',
  cevrimKatsayisi: null,
  marka: '',
  stokGrubu: '',
  kategori: '',
  rafNo: '',
  fiyat: 0,
  satisFiyati: null,
  kdvOrani: null,
  agirlik: null,
  miktar: 0,
  minMiktar: null,
  tedarikciId: null,
  tedarikciStokKodu: '',
  tedarikciFiyat: null,
  maliyetYontemi: 'ORTALAMA',
  varsayilanDepoId: null,
  aciklama: '',
  fotoUrl: '',
  fotoThumbUrl: '',
  pluKodu: '',
  teraziTipi: '',
  dekorKodu: '',
  izlemeTipi: 'ADET',
  olcumHassasiyeti: null,
  bolunebilir: false,
  ustStokId: null,
  varyantOzellikleri: '',
  fiyatlar: []
})

const formHatalar = ref({ ad: '', plu: '' })
const formHatalariVar = computed(() => Boolean(formHatalar.value.ad || formHatalar.value.plu))

/**
 * Sekme indeksleri (TabView `activeIndex`):
 * 0 Temel Bilgiler, 1 Fiyat & Stok, 2 Tedarikci, 3 Ek / Perakende.
 * Dogrulama hatasi uretebilen alanlarin sekmeleri adlandirilir; digerleri
 * yalnizca sira bilgisi olarak yorumda durur.
 */
const SEKME_TEMEL = 0
const SEKME_EK = 3

/**
 * Alan -> sekme eslemesi. Kaydet sirasinda dogrulama hatasi hangi sekmede
 * ciktiysa kullanici otomatik o sekmeye tasinir; aksi halde hata baska
 * sekmede kalir ve kullanici neden kaydedilmedigini anlamaz.
 */
const ALAN_SEKMESI = {
  ad: SEKME_TEMEL,
  plu: SEKME_EK
}

const aktifSekme = ref(SEKME_TEMEL)

/** Ilk hata alaninin sekmesi; eslesme yoksa null (mevcut sekmede kalinir). */
const hataSekmesi = (hatalar) => {
  for (const alan of Object.keys(hatalar || {})) {
    if (hatalar[alan] && ALAN_SEKMESI[alan] !== undefined) return ALAN_SEKMESI[alan]
  }
  return null
}

/** Doldurulan hata alanina gore ilgili sekmeye gecer; hata yoksa sekmeyi degistirmez. */
const hataSekmesineGec = (hatalar) => {
  const hedef = hataSekmesi(hatalar)
  if (hedef !== null) aktifSekme.value = hedef
}

const { temizle: formTemizle } = useFormKorumasi(form)
const { silVeGeriAl } = useGeriAl()

const showHareketDialog = ref(false)
const hareketTur = ref('GIRIS')
const hareketForm = ref({ miktar: null, hareketTarihi: new Date(), cariHesapId: null, depoId: null, aciklama: '' })
const depolar = ref([])
const expandedRows = ref({})
const depoDagilim = ref({})
// Gruplama ve özel fiyat listesi görünümü
const grupla = ref(localStorage.getItem('raspel_stok_grupla') === 'true')
watch(grupla, (v) => {
  try { localStorage.setItem('raspel_stok_grupla', String(v)) } catch { /* yoksay */ }
})
const fiyatListeleri = ref({})

// Gruba göre gruplama / toplu fiyat hedefleri için kullanılan değerler.
// ÖNCE `stokStore.stoklar` üzerinden hesaplanıyordu; liste sunucu tarafında
// sayfalanıyor (25 satır), dolayısıyla çipler sayfa değişince kayboluyor,
// grup başlığındaki sayaç yanlış oluyor ve 7. sayfadaki gruba ulaşılamıyordu.
// Artık sunucudan TÜM katalog dağılımı gelir.
const gruplamaDagilimi = ref({ kategoriler: [], stokGruplari: [] })

const gruplamaDagilimiYukle = async () => {
  try {
    const r = await stokAPI.gruplamaDagilimi()
    gruplamaDagilimi.value = {
      kategoriler: r.data?.kategoriler || [],
      stokGruplari: r.data?.stokGruplari || []
    }
  } catch {
    /* dağılım alınamadı: çipler boş kalır, liste etkilenmez */
  }
}

const stokGruplari = computed(() =>
  (gruplamaDagilimi.value.stokGruplari || []).map((g) => g.deger).filter(Boolean)
)
const kategoriOnerileri = computed(() =>
  (gruplamaDagilimi.value.kategoriler || []).map((g) => g.deger).filter(Boolean)
)

const grupAdetleri = computed(() => {
  const harita = {}
  for (const g of gruplamaDagilimi.value.stokGruplari || []) {
    if (g?.deger) harita[g.deger] = g.adet
  }
  return harita
})

const grubaFiltrele = (g) => {
  filtreStokGrubu.value = g || ''
  filtreDegisti()
}

// Görseli olmayan ürünlerde boş kutu yerine tutarlı baş harf fallback'i.
const stokBasHarf = (ad) => {
  const temiz = String(ad || '').trim()
  if (!temiz) return '?'
  const kelimeler = temiz.split(/\s+/).filter(Boolean)
  if (kelimeler.length > 1) {
    return (kelimeler[0][0] + kelimeler[1][0]).toLocaleUpperCase('tr-TR')
  }
  return temiz.slice(0, 2).toLocaleUpperCase('tr-TR')
}

// Satış - alış üzerinden kâr marjı (%)
const marjHesapla = (s) => {
  const alis = Number(s?.fiyat || 0)
  const satis = Number(s?.satisFiyati || 0)
  if (!alis || !satis) return null
  return Math.round(((satis - alis) / alis) * 1000) / 10
}

const fiyatlariYukle = async (s) => {
  if (!s?.id || fiyatListeleri.value[s.id]) return
  try {
    const r = await stokAPI.getFiyatlar(s.id)
    fiyatListeleri.value = { ...fiyatListeleri.value, [s.id]: r.data || [] }
  } catch {
    fiyatListeleri.value = { ...fiyatListeleri.value, [s.id]: [] }
  }
}

const depoDagilimYukle = async () => {
  try {
    const r = await depoAPI.stokDagilimi()
    const harita = {}
    for (const d of (r.data || [])) {
      if (!harita[d.stokId]) harita[d.stokId] = []
      harita[d.stokId].push(d)
    }
    depoDagilim.value = harita
  } catch {
    // Dağılım opsiyonel bir görünümdür; hata listeyi engellemez.
  }
}

const hareketBaslik = computed(() => (hareketTur.value === 'GIRIS' ? t('stoklar.hareketGiris') : t('stoklar.hareketCikis')))

// Toplu fiyat diyaloğundaki üretim tipi seçenekleri de tüm katalogdan gelir.
// NOT: `stokGrubuOnerileri` kaldırıldı. Filtre artık Dropdown (yalnızca mevcut
// değerler) ve toplu fiyat diyaloğu da filtresiz `stokGruplari` listesini alır;
// önce ikisi aynı (filtreyle daraltılmış) listeyi paylaşıyordu.

// Not: `filtrelenmisStoklar` kaldırıldı. Liste sunucu tarafında sayfalanıyor ve
// filtreler `stoklariYukle()` ile sunucuya gönderiliyor; aynı filtreleri client'da
// tekrar uygulamak yalnızca o SAYFA satırlarını etkiliyordu (kategori/üretim tipi
// karşılaştırması ayrıca büyük/küçük harfe duyarlıydı). Boş sonuç kontrolü artık
// doğrudan gelen satır sayısına bakıyor.

// Fiyat filtresi: InputNumber paste'i engelledigi icin InputText kullanilir.
// Girdi yalnizca rakam ve tek ondalik ayirici tasir; bos deger null kalir.
const fiyatGirdisiTemizle = (ham) => {
  let metin = String(ham ?? '').trim().replace(/\s/g, '')
  // Turkce yapiskan deger: "1.234,56" -> 1234.56. Virgul yoksa tek nokta
  // ondalik kabul edilir; coklu nokta binlik ayirici sayilir.
  if (metin.includes(',')) {
    metin = metin.replace(/\./g, '').replace(',', '.')
  } else {
    const parcalar = metin.split('.')
    if (parcalar.length > 2) {
      metin = parcalar.slice(0, -1).join('') + '.' + parcalar[parcalar.length - 1]
    }
  }
  metin = metin.replace(/[^\d.]/g, '')
  const ayirici = metin.indexOf('.')
  if (ayirici !== -1) {
    metin = metin.slice(0, ayirici + 1) + metin.slice(ayirici + 1).replace(/\./g, '')
  }
  return metin === '.' ? '' : metin
}

const fiyatSayisi = (deger) => {
  if (deger == null || deger === '') return null
  const sayi = Number(deger)
  return Number.isFinite(sayi) ? sayi : null
}

const fiyatFiltresiGuncelle = (hedef, event) => {
  const temiz = fiyatGirdisiTemizle(event.target.value)
  if (event.target.value !== temiz) event.target.value = temiz
  if (hedef === 'min') filtreMinFiyat.value = temiz === '' ? null : temiz
  else filtreMaxFiyat.value = temiz === '' ? null : temiz
  filtreDegisti()
}

const stoklariYukle = async () => {
  const params = { page: stokSayfa.value, size: stokSayfaBoyutu.value }
  if (filtreArama.value.trim()) params.q = filtreArama.value.trim()
  if (filtreKategori.value) params.kategori = filtreKategori.value
  if (filtreMarka.value) params.marka = filtreMarka.value
  if (filtreStokGrubu.value) params.stokGrubu = filtreStokGrubu.value
  const minFiyat = fiyatSayisi(filtreMinFiyat.value)
  const maxFiyat = fiyatSayisi(filtreMaxFiyat.value)
  if (minFiyat != null) params.minFiyat = minFiyat
  if (maxFiyat != null) params.maxFiyat = maxFiyat
  if (filtreDepo.value != null) params.depoId = filtreDepo.value
  await stokStore.filtreli(params)
}

const stokSayfaDegisti = (event) => {
  stokSayfa.value = event.page
  stokSayfaBoyutu.value = event.rows
  stoklariYukle()
}

// Filtre değişince debounce ile yeniden yükle
const filtreDegisti = () => {
  if (stokAramaZaman) clearTimeout(stokAramaZaman)
  stokAramaZaman = setTimeout(() => {
    stokSayfa.value = 0
    stoklariYukle()
  }, 300)
}

const kritikAdet = computed(() => stokStore.stoklar.filter((s) => s.minMiktar && s.miktar <= s.minMiktar).length)

// Tedarikci secici sunucu aramali ve yalnizca tedarikci/"her ikisi" turune
// filtreli. Once `getAllCariHesaplar()` ile ilk 50 kayit cekiliyordu; 50.
// kayittan sonraki bir tedarikci stoga atanamadan sessizce kayboluyordu.
// Backend `tur` filtresi "Her Ikisi" kayitlarini da dahil eder.
const {
  oneriler: tedarikciOnerileri,
  ara: tedarikciAra,
  hemenAra: tedarikciOnerileriYukle,
  yukleniyor: tedarikciOnerileriYukleniyor
} = useCariOnerileri({ ekParams: { tur: 'Tedarikci' } })

onMounted(async () => {
  // 360° görünümlerden çapraz gezinme: arama terimini uygula.
  const q = route?.query?.q
  if (typeof q === 'string' && q.trim()) filtreArama.value = q.trim()
  // Bir yukleme hatasi digerini engellemesin (store'lar hata firlatir).
  await Promise.allSettled([
    stoklariYukle(),
    ozetYukle(),
    tedarikciOnerileriYukle(),
    depoAPI.getAll({ size: 500 }).then((r) => { depolar.value = unwrapList(r) }),
    depoDagilimYukle(),
    gruplamaDagilimiYukle()
  ])
})

// Herhangi bir filtre acik mi? Bos durum mesaji "sonuc bulunamadi"
// ile "kayit hic yok" arasinda ayrim yapabilsin diye.
const filtreAktifMi = () =>
  Boolean(
    filtreArama.value ||
    filtreKategori.value ||
    filtreMarka.value ||
    filtreStokGrubu.value ||
    filtreDepo.value ||
    filtreMinFiyat.value ||
    filtreMaxFiyat.value
  )

const filtreTemizle = () => {
  filtreArama.value = ''
  filtreKategori.value = ''
  filtreMarka.value = ''
  filtreStokGrubu.value = ''
  filtreDepo.value = null
  filtreMinFiyat.value = null
  filtreMaxFiyat.value = null
  stokSayfa.value = 0
  stoklariYukle()
}

const stokSec = async (s) => {
  seciliStokId.value = s.id
  detailStok.value = s
  showDetailDialog.value = true
  // Tek istek: hem yan panel (`StokHareketBolum`) hem detay dialogu aynı listeyi
  // gösteriyor. Önceden burada `getHareketler` çağrılıp ardından
  // `stokHareketleriYukle` ile aynı uç ikinci kez isteniyordu.
  await stokHareketleriYukle(s.id)
}

const openDialog = () => {
  editingId.value = null
  form.value = {
    stokKodu: '',
    barkod: '',
    ad: '',
    birim: '',
    birim2: '',
    cevrimKatsayisi: null,
    marka: '',
    stokGrubu: '',
    kategori: '',
    rafNo: '',
    fiyat: 0,
    satisFiyati: null,
    kdvOrani: null,
    agirlik: null,
    miktar: 0,
    minMiktar: null,
    tedarikciId: null,
    tedarikciStokKodu: '',
    tedarikciFiyat: null,
    maliyetYontemi: 'ORTALAMA',
    varsayilanDepoId: null,
    aciklama: '',
    fotoUrl: '',
    fotoThumbUrl: '',
    pluKodu: '',
    teraziTipi: '',
    dekorKodu: '',
    izlemeTipi: 'ADET',
    olcumHassasiyeti: null,
    bolunebilir: false,
    ustStokId: null,
    varyantOzellikleri: '',
    fiyatlar: [
      { ad: 'Perakende', fiyat: 0 },
      { ad: 'Toptan', fiyat: 0 },
      { ad: 'Kurumsal', fiyat: 0 }
    ]
  }
  formTemizle()
  formHatalar.value = { ad: '', plu: '' }
  // Her acilista ilk sekmeden baslanir; onceki oturumun sekmesi tasinmaz.
  aktifSekme.value = SEKME_TEMEL
  showDialog.value = true
}

const stokEylemleri = (s) => {
  const eylemler = [
    {
      etiket: t('stoklar.zeka'),
      ikon: 'pi pi-lightbulb',
      islem: () => router.push({ name: 'StokZekasi', query: { stokId: s.id } })
    },
    { etiket: t('stoklar.barkodEtiket'), ikon: 'pi pi-barcode', islem: () => barkodEtiket(s) },
    { etiket: t('stoklar.ekBarkodlar'), ikon: 'pi pi-list', islem: () => openBarkodYonetim(s) }
  ]
  if (!s.ustStokId) {
    eylemler.push({ etiket: t('stoklar.varyantlar'), ikon: 'pi pi-sitemap', islem: () => openVaryantYonetim(s) })
  }
  if (!s.barkod) {
    eylemler.push({ etiket: t('stoklar.barkodUret'), ikon: 'pi pi-sparkles', islem: () => barkodUretTek(s) })
  }
  eylemler.push({ etiket: t('common.delete'), ikon: 'pi pi-trash', sinif: 'eylem-sil', islem: () => confirmDel(s.id) })
  return eylemler
}

const editStok = (s) => {
  editingId.value = s.id
  form.value = {
    stokKodu: s.stokKodu || '',
    barkod: s.barkod || '',
    ad: s.ad,
    birim: s.birim || '',
    birim2: s.birim2 || '',
    cevrimKatsayisi: s.cevrimKatsayisi || null,
    marka: s.marka || '',
    stokGrubu: s.stokGrubu || '',
    kategori: s.kategori || '',
    rafNo: s.rafNo || '',
    fiyat: s.fiyat,
    satisFiyati: s.satisFiyati,
    kdvOrani: s.kdvOrani,
    agirlik: s.agirlik,
    miktar: s.miktar,
    minMiktar: s.minMiktar,
    tedarikciId: s.tedarikciId || null,
    tedarikciStokKodu: s.tedarikciStokKodu || '',
    tedarikciFiyat: s.tedarikciFiyat || null,
    maliyetYontemi: s.maliyetYontemi || 'ORTALAMA',
    varsayilanDepoId: s.varsayilanDepoId || null,
    aciklama: s.aciklama || '',
    fotoUrl: s.fotoUrl || '',
    fotoThumbUrl: s.fotoThumbUrl || '',
    pluKodu: s.pluKodu || '',
    teraziTipi: s.teraziTipi || '',
    dekorKodu: s.dekorKodu || '',
    izlemeTipi: s.izlemeTipi || 'ADET',
    olcumHassasiyeti: s.olcumHassasiyeti ?? null,
    bolunebilir: s.bolunebilir === true,
    ustStokId: s.ustStokId || null,
    varyantOzellikleri: s.varyantOzellikleri || '',
    fiyatlar: (s.fiyatlar || []).map((f) => ({ ...f }))
  }
  formTemizle()
  formHatalar.value = { ad: '', plu: '' }
  // Duzenleme de ilk sekmeden baslar; kayitli veri tum sekmelerde hazirdir.
  aktifSekme.value = SEKME_TEMEL
  showDialog.value = true
}

const fiyatEkle = () => {
  form.value.fiyatlar.push({ ad: '', fiyat: 0 })
}

const fiyatSil = async (f) => {
  if (f.id) {
    try {
      await stokAPI.fiyatSil(f.id)
      toastBildirim.basarili(t('stoklar.fiyatSilindi'))
    } catch (err) {
      toastBildirim.hata(err?.response?.data?.message || t('stoklar.fiyatSilinemedi'))
      return
    }
  }
  form.value.fiyatlar = form.value.fiyatlar.filter((x) => x !== f)
}

const barkodOneriYukleniyor = ref(false)

// Formda barkod alanini sunucunun onerdigi yeni EAN-13 ile doldurur.
const barkodOnerForma = async () => {
  barkodOneriYukleniyor.value = true
  try {
    const { data } = await stokAPI.barkodOnerisi()
    if (data?.barkod) form.value.barkod = data.barkod
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('stoklar.islemBasarisiz'))
  } finally {
    barkodOneriYukleniyor.value = false
  }
}

const saveStok = async () => {
  formHatalar.value = { ad: '', plu: '' }
  if (!form.value.ad.trim()) {
    formHatalar.value.ad = t('stoklar.urunAdiGiriniz')
    // Hata Temel Bilgiler sekmesinde: kullanici kacinci sekmedeyse oraya tasinir.
    hataSekmesineGec(formHatalar.value)
    return
  }
  const plu = String(form.value.pluKodu ?? '').trim()
  if (plu && !/^\d{1,5}$/.test(plu)) {
    formHatalar.value.plu = t('stoklar.pluGecersiz')
    // PLU alani Ek / Perakende sekmesinde.
    hataSekmesineGec(formHatalar.value)
    return
  }
  if (form.value.teraziTipi && !plu) {
    formHatalar.value.plu = t('stoklar.teraziPluZorunlu')
    hataSekmesineGec(formHatalar.value)
    return
  }
  const payload = {
    ...form.value,
    pluKodu: plu || null,
    teraziTipi: form.value.teraziTipi || null,
    dekorKodu: String(form.value.dekorKodu ?? '').trim() || null,
    izlemeTipi: form.value.izlemeTipi || 'ADET',
    olcumHassasiyeti: form.value.olcumHassasiyeti ?? null,
    bolunebilir: !!form.value.bolunebilir,
    varyantOzellikleri: String(form.value.varyantOzellikleri ?? '').trim() || null
  }
  saving.value = true
  try {
    if (editingId.value) {
      await stokStore.updateStok(editingId.value, payload)
      await fiyatlariKaydet(editingId.value)
      toastBildirim.basarili(t('stoklar.urunGuncellendi'))
    } else {
      const yeniStok = await stokStore.addStok(payload)
      // Yeni stokun ID'siyle fiyatları kaydet
      if (yeniStok?.id) {
        await fiyatlariKaydet(yeniStok.id)
      }
      toastBildirim.basarili(t('stoklar.urunEklendi'))
    }
    formTemizle()
    showDialog.value = false
    await Promise.allSettled([stoklariYukle(), ozetYukle()])
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || err?.message || t('stoklar.islemBasarisiz'))
  } finally {
    saving.value = false
  }
}

const fiyatlariKaydet = async (stokId) => {
  for (const f of form.value.fiyatlar) {
    if (!f.ad || !f.ad.trim() || f.fiyat == null || f.fiyat <= 0) continue
    if (f.id) {
      await stokAPI.fiyatGuncelle(f.id, { ad: f.ad, fiyat: f.fiyat })
    } else {
      await stokAPI.fiyatEkle(stokId, { ad: f.ad, fiyat: f.fiyat })
    }
  }
}

const fotoSec = async (e) => {
  const file = e.target.files[0]
  if (!file) return
  const hata = resimDogrula(file)
  if (hata) { toastBildirim.hata(t(hata.key, hata.params)); e.target.value = ''; return }
  try {
    // Yükleme öncesi tarayıcıda sıkıştır (telefon fotoğrafları 10MB'a kadar kabul edilir).
    const kucuk = await resimSikistir(file)
    const r = await uploadAPI.foto(kucuk)
    form.value.fotoUrl = r.data?.url || ''
    form.value.fotoThumbUrl = r.data?.thumbUrl || ''
    toastBildirim.basarili(t('stoklar.fotografYuklendi'))
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.error || err?.response?.data?.message || t('stoklar.fotografYuklenemedi'))
  } finally {
    e.target.value = ''
  }
}

const confirmDel = (id) => {
  const silinecek = stokStore.stoklar.find((s) => s.id === id)
  confirm.require({
    message: t('stoklar.silOnayMesaj'),
    header: t('common.silmeOnayi'),
    icon: 'pi pi-exclamation-triangle',
    accept: async () => {
      try {
        await stokStore.deleteStok(id)
        if (seciliStokId.value === id) {
          detailStok.value = null
          seciliStokId.value = null
          stokHareketler.value = []
        }
        toastBildirim.basarili(t('stoklar.urunSilindi'))
        if (silinecek)
          silVeGeriAl({ veri: silinecek, metin: `${silinecek.ad} silindi`, geriYukle: (v) => stokStore.addStok(v) })
        ozetYukle()
      } catch (err) {
        toastBildirim.hata(err?.response?.data?.message || err?.message || t('stoklar.silmeBasarisiz'))
      }
    }
  })
}

const openHareketDialog = (tur) => {
  hareketTur.value = tur
  hareketForm.value = { miktar: null, hareketTarihi: new Date(), cariHesapId: null, depoId: null, aciklama: '' }
  showHareketDialog.value = true
}

const batchSil = () => {
  if (!seciliStoklar.value.length) return
  confirm.require({
    message: t('stoklar.topluSilOnayMesaj', { n: seciliStoklar.value.length }),
    header: t('common.topluSilmeOnayi'),
    icon: 'pi pi-exclamation-triangle',
    accept: async () => {
      let basarili = 0,
        hatali = 0
      for (const s of [...seciliStoklar.value]) {
        try {
          await stokStore.deleteStok(s.id)
          basarili++
        } catch {
          hatali++
        }
      }
      seciliStoklar.value = []
      toast.add({
        severity: hatali ? 'warn' : 'success',
        summary: t('stoklar.tamamlandi'),
        detail: `${basarili} ${t('stoklar.silindi')}${hatali ? ', ' + hatali + ' ' + t('stoklar.hata') : ''}`,
        life: 5000
      })
    }
  })
}

const batchCsvExport = () => {
  if (!seciliStoklar.value.length) return
  const kolonlar = ['ad', 'stokKodu', 'barkod', 'birim', 'fiyat', 'miktar', 'minMiktar']
  const baslik = kolonlar.join(';')
  const satirlar = seciliStoklar.value.map((s) => kolonlar.map((k) => s[k] ?? '').join(';'))
  const csv = '\uFEFF' + [baslik, ...satirlar].join('\n')
  const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' })
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.setAttribute('download', `stoklar-${getLocalDateString()}.csv`)
  document.body.appendChild(link)
  link.click()
  link.remove()
  URL.revokeObjectURL(url)
}

// Hareket sonrası tekrar yükleme: tablo sunucu sayfalı (`filtreli`), seçili
// stok da tekil. Önceden `getAll({ size: 1000 })` çağrılıyordu; `getAll` ve
// `filtreli` aynı store dizisini yazdığı için tablo 1000 satıra düşüyor, aktif
// kategori/marka/depo/arama filtreleri ve paginator kayboluyordu.
const hareketSonrasiYenile = async () => {
  const sr = await stokAPI.getById(seciliStokId.value)
  detailStok.value = sr.data
  await stokHareketleriYukle(seciliStokId.value)
  await stoklariYukle()
}

const saveHareket = async () => {
  if (!hareketForm.value.miktar || hareketForm.value.miktar <= 0) {
    toastBildirim.uyari(t('stoklar.gecerliMiktar'))
    return
  }
  saving.value = true
  try {
    await stokAPI.addHareket(seciliStokId.value, {
      tur: hareketTur.value,
      miktar: hareketForm.value.miktar,
      hareketTarihi: getLocalDateString(hareketForm.value.hareketTarihi),
      cariHesapId: hareketForm.value.cariHesapId,
      depoId: hareketForm.value.depoId,
      aciklama: hareketForm.value.aciklama
    })
    await hareketSonrasiYenile()
    depoDagilimYukle()
    showHareketDialog.value = false
    toastBildirim.basarili(t('stoklar.hareketEklendi'))
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || err?.message || t('stoklar.islemBasarisiz'))
  } finally {
    saving.value = false
  }
}

const delHareket = (id) => {
  confirm.require({
    message: t('common.silmeOnayMesaji'),
    header: t('common.silmeOnayi'),
    icon: 'pi pi-exclamation-triangle',
    rejectProps: { label: t('common.vazgec'), severity: 'secondary', outlined: true, size: 'small' },
    acceptProps: { label: t('common.evetSil'), severity: 'danger', size: 'small' },
    accept: async () => {
      try {
        await stokAPI.deleteHareket(id)
        await hareketSonrasiYenile()
        toastBildirim.basarili(t('stoklar.hareketSilindi'))
      } catch (err) {
        toastBildirim.hata(err?.response?.data?.message || err?.message || t('stoklar.silmeBasarisiz'))
      }
    }
  })
}

const batchFiyatDialog = ref(false)
const batchLoading = ref(false)
const batchFiyatForm = ref({ oran: 0, yon: 'ARTIR', kategori: '', stokGrubu: '' })

const batchFiyatUygula = async () => {
  if (!batchFiyatForm.value.oran || batchFiyatForm.value.oran <= 0) {
    toastBildirim.uyari(t('stoklar.gecerliOran'))
    return
  }
  batchLoading.value = true
  try {
    const r = await stokAPI.topluFiyatGuncelle({
      kategori: batchFiyatForm.value.kategori || null,
      stokGrubu: batchFiyatForm.value.stokGrubu || null,
      marka: null,
      yon: batchFiyatForm.value.yon,
      oran: batchFiyatForm.value.oran
    })
    const guncellenen = r.data?.etkilenenStokSayisi || r.data?.guncellenen || 0
    await stoklariYukle()
    batchFiyatDialog.value = false
    toastBildirim.basarili(t('stoklar.fiyatGuncellendi', { n: guncellenen }))
  } catch (e) {
    toastBildirim.hata(e.response?.data?.message || t('stoklar.topluFiyatBasarisiz'))
  } finally {
    batchLoading.value = false
  }
}

const excelIndir = async () => {
  try {
    const res = await excelAPI.stoklar()
    const url = window.URL.createObjectURL(new Blob([res.data]))
    const link = document.createElement('a')
    link.href = url
    link.setAttribute('download', 'Stoklar.xlsx')
    document.body.appendChild(link)
    link.click()
    link.remove()
    window.URL.revokeObjectURL(url)
  } catch {
    /* silent */
  }
}

// Ikincil arac cubugu eylemleri tek "Islemler" menusunde toplanir.
const islemMenusu = computed(() => [
  { label: t('stoklar.topluFiyatGuncelle'), icon: 'pi pi-dollar', command: () => { batchFiyatDialog.value = true } },
  { label: t('stoklar.degerleme'), icon: 'pi pi-chart-line', command: () => degerlemeAc() },
  { label: t('stoklar.siparisOnerisi'), icon: 'pi pi-shopping-cart', command: () => oneriAc() },
  { separator: true },
  { label: 'Excel', icon: 'pi pi-file-excel', command: () => excelIndir() }
])

// Hareket listesi hem yan panelde (`StokHareketBolum`) hem detay dialogunda
// (`StokDetayDialog`) gösteriliyor; ikisi de aynı veriyi okuyor.
const stokHareketleriYukle = async (stokId) => {
  hareketlerYukleniyor.value = true
  hareketler.value = []
  stokHareketler.value = []
  try {
    const r = await stokAPI.getHareketler(stokId)
    hareketler.value = r.data
    stokHareketler.value = r.data
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || err?.message || t('stoklar.hareketYuklenemedi'))
  } finally {
    hareketlerYukleniyor.value = false
  }
}

// Depolar arasi transfer sonrasi: hareketler + depo dagilimi + liste tazelenir.
const transferSonrasiYenile = async () => {
  if (detailStok.value) await stokHareketleriYukle(detailStok.value.id)
  await Promise.allSettled([depoDagilimYukle(), stoklariYukle()])
}

// Test/otomasyon: sekme durumu ve hata->sekme eslemesi disari acilir
// (Cari Hesap formundaki desenle ayni).
defineExpose({ aktifSekme, hataSekmesi, saveStok, openDialog, editStok })
</script>

<style scoped>
@import '../assets/stoklar.css';

.stok-kpi {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(210px, 1fr));
  gap: var(--space-5);
  margin-bottom: var(--space-6);
}
/* Mobil/tablet: 4 KPI 2x2 kompakt kart; masaustu 4 sutun korunur. */
@media (max-width: 768px) {
  .stok-kpi {
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: var(--space-3);
    margin-bottom: var(--space-5);
  }
}
.stok-islem-tetik {
  min-width: 44px;
}
.dialog-baslik {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 700;
  font-size: var(--font-lg);
}
.dialog-baslik i {
  color: var(--accent-text);
}
.toggle-alan {
  display: flex;
  align-items: center;
  gap: var(--space-5);
  flex-wrap: wrap;
  min-height: var(--dokunma-hedef);
}
/* 1440 px ve alti: ikincil depo dagilimi kolonu gizlenir (detayda mevcut);
   fiyat, kar marji ve islemler kolonlari kirpilmadan sigar. */
@media (max-width: 1500px) {
  .stoklar-container :deep(.stok-col-depo) {
    display: none;
  }
}

/* ------------------------------------------------ URUN FORMU (4 SEKME) ---
   Urun formu mantiksal dort sekmeye ayrilir (Temel Bilgiler / Fiyat & Stok /
   Tedarikci / Ek & Perakende). Sekme basliklari ikonludur; erisilebilir ad
   metinden gelir. Cari Hesap formuyla ayni usul: panel alani sabit
   yukseklikte kalir, yalnizca aktif sekme icerigi kendi icinde kayar. */
.dialog-form {
  display: block;
  min-width: 0;
}
.sekme-baslik {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
}
.sekme-baslik .pi {
  font-size: var(--font-md);
}
/* Sekme etiketleri tek satirda kalir; dar ekranda basliklar TabView'in
   `scrollable` seridine tasinir (ok tuslariyla gezilir). */
.form-sekmeler :deep(.p-tabview-tablist-item) {
  flex: 0 0 auto;
}
.form-sekmeler :deep(.p-tabview-tab-header) {
  white-space: nowrap;
}
/* Sekmeler arasi geciste dialog yuksekligi ziplamasin: panel alani her
   sekmede sabit yukseklikte kalir, yalnizca aktif sekme icerigi kendi icinde
   kayar. Ust sinir viewport'a gore hesaplanir; boylece dis dialog kendi
   icinde ikinci bir kaydirma uretmez. PrimeVue TabView ic DOM'u bu bilesenin
   scope kimligini tasimadigi icin :deep() gerekir. */
.form-sekmeler :deep(.p-tabview-panels) {
  height: clamp(260px, calc(100vh - 430px), 380px);
  height: clamp(260px, calc(100dvh - 430px), 380px);
  overflow-y: auto;
  overscroll-behavior: contain;
  scrollbar-gutter: stable;
}
.form-sekme-icerik {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
  min-width: 0;
}
.form-sekme-icerik .form-row {
  gap: var(--space-4) var(--space-5);
  align-items: start;
}
.form-sekme-icerik .form-grup {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  min-width: 0;
  margin-bottom: 0;
}
.form-sekme-icerik .form-grup label {
  margin-bottom: 0;
}
/* Tek alan satir boyunca yayilir (urun adi, barkod, fotografi, aciklama,
   coklu fiyat listeleri, varyant ozellikleri). */
.form-sekme-icerik .form-grup--tam {
  grid-column: 1 / -1;
}
.alan-hata {
  display: block;
  font-size: var(--font-xs);
  line-height: 1.4;
  color: var(--danger-text);
}
/* Hata ozeti sekmelerin uzerinde sabit kalir; formun neden kaydedilmedigini
   her sekmede gorunur tutar. */
.form-hata-ozet {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  margin: 0 0 var(--space-4);
  padding: var(--space-2) var(--space-3);
  border: 1px solid var(--danger-border);
  border-radius: var(--radius-lg);
  background: var(--danger-soft);
  color: var(--danger-text);
  font-size: var(--font-12-5);
}
.form-sekme-icerik :deep(.p-inputtext[aria-invalid='true']),
.form-sekme-icerik :deep(.p-textarea[aria-invalid='true']) {
  border-color: var(--danger-text) !important;
  box-shadow: 0 0 0 3px var(--danger-soft) !important;
}
/* Dar ekran: sekme ici alanlar tek kolona iner; panel yuksekligi viewport'un
   yarisiyla sinirlanir ki klavye acildiginda form gorunur kalsin. */
@media (max-width: 700px) {
  .form-sekmeler :deep(.p-tabview-panels) {
    height: clamp(240px, 52vh, 430px);
  }
  .form-sekmeler :deep(.p-tabview-tab-header) {
    padding: var(--space-3) var(--space-4);
    font-size: var(--font-md);
  }
  .sekme-baslik {
    gap: var(--space-1);
  }
  .sekme-baslik .pi {
    display: none;
  }
}
@media (max-width: 600px) {
  .form-sekme-icerik .form-row {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
