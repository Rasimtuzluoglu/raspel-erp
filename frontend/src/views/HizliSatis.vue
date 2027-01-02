<template>
  <div
    class="pos-container"
    :class="{ 'pos-buyuk': buyukYazi, 'pos-kart-yogun': kartModu === 'yogun' }"
  >
    <div class="pos-header">
      <div class="pos-marka">
        <span class="pos-marka-ikon"><i class="pi pi-bolt" /></span>
        <div class="pos-marka-metin">
          <strong>{{ t('hizliSatis.breadcrumb') }}</strong>
          <small>{{ authStore?.sirketAdi || 'RasPel ERP' }}</small>
        </div>
      </div>
      <div class="pos-header-sag">
        <PosVardiyaRozet
          :aktif="aktifVardiya"
          :yukleniyor="vardiyaYukleniyor"
          @ac="vardiyaPanelAcik = true"
        />
        <div
          v-if="authStore?.kullanici"
          class="user-info"
        >
          <i class="pi pi-user" /> {{ authStore?.kullanici?.displayName || authStore?.kullanici?.username }}
        </div>
        <button
          type="button"
          class="pos-ikon-btn bugunku-btn"
          :title="t('hizliSatis.bugunkuSatislar', { n: gunlukSatislar.length })"
          @click="bugunkuDialog = true"
        >
          <i
            class="pi pi-clock"
            aria-hidden="true"
          />
          <!-- Erişilebilir ad görünür içeriği (rozet sayısı) kapsamalı;
               aria-label ile ezildiğinde label-content-name uyuşmuyordu. -->
          <span class="sr-only">{{ t('hizliSatis.bugunkuSatislar', { n: gunlukSatislar.length }) }}</span>
          <span
            v-if="gunlukSatislar.length > 0"
            class="bugunku-rozet"
          >{{ gunlukSatislar.length }}</span>
        </button>
        <button
          type="button"
          class="pos-tercih-btn"
          :class="{ aktif: buyukYazi || onayIste }"
          :title="t('hizliSatis.tercihler')"
          :aria-label="t('hizliSatis.tercihler')"
          @click="tercihPopover.toggle($event)"
        >
          <i class="pi pi-cog" />
        </button>
        <Popover ref="tercihPopover">
          <div class="tercih-panel">
            <div class="tercih-baslik">
              {{ t('hizliSatis.tercihler') }}
            </div>
            <!-- Tercih anahtarlari: v-model ile baglanir; kalicilik `usePosTercih`
     icindeki `watch` tarafindan otomatik yapildigi icin ayri @change gerekmez. -->
            <label class="tercih-satir">
              <span class="tercih-metin">{{ t('hizliSatis.buyukYazi') }}</span>
              <ToggleSwitch v-model="buyukYazi" />
            </label>
            <label class="tercih-satir">
              <span class="tercih-metin">{{ t('hizliSatis.onayIste') }}</span>
              <ToggleSwitch v-model="onayIste" />
            </label>
            <label class="tercih-satir">
              <span class="tercih-metin">{{ t('hizliSatis.otomatikYazdir') }}</span>
              <ToggleSwitch v-model="otomatikYazdir" />
            </label>
            <label class="tercih-satir">
              <span class="tercih-metin">{{ t('hizliSatis.kisayolIpucu') }}</span>
              <ToggleSwitch v-model="ipucuAcik" />
            </label>
          </div>
        </Popover>
        <button
          type="button"
          class="pos-ipucu-btn"
          :title="t('hizliSatis.kisayolIpucu')"
          :aria-label="t('hizliSatis.kisayolIpucu')"
          :aria-pressed="ipucuAcik"
          @click="ipucuToggle"
        >
          <i class="pi pi-question-circle" />
        </button>
      </div>
    </div>

    <div
      v-if="ipucuAcik"
      class="pos-ipucu"
    >
      <span><kbd>F1</kbd> {{ $t('hizliSatis.barkod') }}</span>
      <span><kbd>F2</kbd> {{ $t('hizliSatis.temizle') }}</span>
      <span><kbd>F3</kbd> {{ $t('hizliSatis.ipucuUrunAra') }}</span>
      <span><kbd>↓</kbd> {{ $t('hizliSatis.ipucuIzgara') }}</span>
      <span><kbd>F4</kbd> {{ $t('hizliSatis.musteri') }}</span>
      <span><kbd>F5</kbd> {{ $t('hizliSatis.ipucuYeniMusteri') }}</span>
      <span><kbd>F6</kbd> {{ $t('hizliSatis.ipucuKamera') }}</span>
      <span><kbd>F7</kbd> {{ $t('hizliSatis.ipucuBugunkuSatis') }}</span>
      <span><kbd>F8</kbd> {{ $t('hizliSatis.ipucuYazdir') }}</span>
      <span><kbd>F11</kbd> {{ $t('hizliSatis.ipucuTermal') }}</span>
      <span><kbd>F9</kbd>/<kbd>F10</kbd> {{ $t('hizliSatis.odeme') }}</span>
      <span><kbd>N</kbd>/<kbd>K</kbd>/<kbd>H</kbd>/<kbd>T</kbd> {{ $t('hizliSatis.ipucuYontem') }}</span>
      <span><kbd>G</kbd>/<kbd>Ctrl+Z</kbd> {{ $t('hizliSatis.ipucuGeriAl') }}</span>
      <span><kbd>D</kbd> {{ $t('hizliSatis.ipucuSatirCogalt') }}</span>
      <span><kbd>P</kbd> {{ $t('hizliSatis.ipucuFisModu') }}</span>
      <span><kbd>↑</kbd>/<kbd>↓</kbd> {{ $t('hizliSatis.ipucuSatir') }}</span>
      <span><kbd>Alt+↑/↓</kbd> {{ $t('hizliSatis.miktar') }}</span>
      <span><kbd>Del</kbd> {{ $t('hizliSatis.ipucuSil') }}</span>
      <button
        type="button"
        class="pos-ipucu-kapat"
        :aria-label="$t('common.close')"
        @click="ipucuKapat"
      >
        <i class="pi pi-times" />
      </button>
    </div>

    <div class="pos-body">
      <div class="pos-left">
        <div class="pos-arac-cubugu">
          <!-- REDTEAM/Faz3.3: `p-input-icon-left` PrimeVue 4'te kaldirildi; Faz 2'de
           ayrica `:deep()` eksikligi duzeltildi. Simdi dogrustru API. -->
          <!-- TEK komut kutusu: barkod + urun arama + @musteri + N* miktar.
               Yazarken canli oneri listesi; Enter'da komutCoz uygulanir. -->
          <div class="komut-kutu">
            <i
              class="pi komut-kutu-ikon"
              :class="komutIkonu"
            />
            <input
              ref="barkodInputRef"
              v-model="globalBarkod"
              type="text"
              class="komut-kutu-girdi"
              role="combobox"
              aria-autocomplete="list"
              :aria-expanded="komutOnerileriGorunur ? 'true' : 'false'"
              :aria-controls="komutOnerileriGorunur ? komutListeId : undefined"
              :aria-activedescendant="komutAktifOneri ? komutOneriDomId(komutAktifIndeks) : undefined"
              :placeholder="t('hizliSatis.komutPlaceholder')"
              :aria-label="t('hizliSatis.barkod')"
              autocomplete="off"
              autofocus
              @input="komutAraGecikmeli"
              @keydown.enter.prevent="komutEnter"
              @keydown.down.prevent="komutGezin(1)"
              @keydown.up.prevent="komutGezin(-1)"
              @keydown.esc="komutKapat"
              @focus="komutOdak"
              @blur="komutBlur"
            >
            <button
              v-if="globalBarkod"
              type="button"
              class="komut-kutu-temizle"
              :aria-label="t('common.close')"
              @mousedown.prevent="komutKutuyuTemizle"
            >
              <i class="pi pi-times" />
            </button>
            <button
              type="button"
              class="komut-kutu-kamera"
              :title="t('hizliSatis.barkodKamera')"
              :aria-label="t('hizliSatis.barkodKamera')"
              @click="scannerAcik = true"
            >
              <i class="pi pi-camera" />
            </button>
            <ul
              v-if="komutOnerileriAcik && komutOnerileri.length"
              :id="komutListeId"
              class="komut-oneriler"
              role="listbox"
              :aria-label="t('hizliSatis.musteri')"
            >
              <li
                v-for="(o, i) in komutOnerileri"
                :id="komutOneriDomId(i)"
                :key="o.id"
                role="option"
                :aria-selected="i === komutAktifIndeks ? 'true' : 'false'"
                :class="{ 'komut-oneri-aktif': i === komutAktifIndeks }"
                @mousemove="komutOneriHover(i)"
                @mousedown.prevent="komutSec(o)"
              >
                <span class="komut-oneri-ad">{{ o.ad }}</span>
                <small v-if="o.stokKodu || o.barkod">{{ o.stokKodu || o.barkod }}</small>
                <span
                  v-if="o.satisFiyati != null"
                  class="komut-oneri-fiyat"
                >{{ formatCurrency(satisFiyati(o)) }}</span>
              </li>
            </ul>
          </div>
          <button
            type="button"
            class="filtre-btn"
            :class="{ 'filtre-aktif': aktifFiltreSayisiPos > 0 }"
            :title="t('hizliSatis.filtreler')"
            :aria-label="t('hizliSatis.filtreler')"
            @click="filtrePopover.toggle($event)"
          >
            <i class="pi pi-filter" />
            <span class="filtre-btn-metin">{{ t('hizliSatis.filtreler') }}</span>
            <span
              v-if="aktifFiltreSayisiPos > 0"
              class="filtre-rozet"
            >{{ aktifFiltreSayisiPos }}</span>
          </button>
          <Popover ref="filtrePopover">
            <div class="filtre-panel">
              <div class="filtre-panel-baslik">
                {{ t('hizliSatis.filtreler') }}
              </div>
              <!-- Secenekler urun kartlarindaki degerlerden turetilir; ayrica
                   kategori/stok grubu tanimi yapmak gerekmez. -->
              <div class="filtre-alan">
                <label for="pos-filtre-kategori">{{ t('hizliSatis.kategori') }}</label>
                <Dropdown
                  v-model="filtreKategori"
                  input-id="pos-filtre-kategori"
                  :options="kategoriler"
                  :placeholder="t('hizliSatis.tumu')"
                  class="w-full"
                  show-clear
                />
              </div>
              <div class="filtre-alan">
                <label for="pos-filtre-marka">{{ t('hizliSatis.marka') }}</label>
                <Dropdown
                  v-model="filtreMarka"
                  input-id="pos-filtre-marka"
                  :options="markalar"
                  :placeholder="t('hizliSatis.tumu')"
                  class="w-full"
                  show-clear
                />
              </div>
              <div class="filtre-alan">
                <label for="pos-filtre-stok-grubu">{{ t('hizliSatis.stokGrubu') }}</label>
                <Dropdown
                  v-model="filtreStokGrubu"
                  input-id="pos-filtre-stok-grubu"
                  :options="stokGruplari"
                  :placeholder="t('hizliSatis.tumu')"
                  class="w-full"
                  show-clear
                />
              </div>
              <label class="filtre-alan filtre-alan-toggle">
                <span>{{ t('hizliSatis.sadeceStokta') }}</span>
                <ToggleSwitch v-model="sadeceStokta" />
              </label>
            </div>
          </Popover>
        </div>

        <!-- Aktif filtreler: tek tıkla temizlenebilir çipler -->
        <div
          v-if="aktifFiltreSayisiPos > 0"
          class="aktif-filtreler"
        >
          <span
            v-if="filtreKategori"
            class="aktif-filtre-cip"
          >
            <i class="pi pi-tag" /> {{ filtreKategori }}
            <button
              type="button"
              :aria-label="t('hizliSatis.filtreKaldir')"
              @click="filtreKategori = null"
            >
              <i class="pi pi-times" />
            </button>
          </span>
          <span
            v-if="filtreMarka"
            class="aktif-filtre-cip"
          >
            <i class="pi pi-star" /> {{ filtreMarka }}
            <button
              type="button"
              :aria-label="t('hizliSatis.filtreKaldir')"
              @click="filtreMarka = null"
            >
              <i class="pi pi-times" />
            </button>
          </span>
          <span
            v-if="filtreStokGrubu"
            class="aktif-filtre-cip"
          >
            <i class="pi pi-box" /> {{ filtreStokGrubu }}
            <button
              type="button"
              :aria-label="t('hizliSatis.filtreKaldir')"
              @click="filtreStokGrubu = null"
            >
              <i class="pi pi-times" />
            </button>
          </span>
          <button
            type="button"
            class="aktif-filtre-temizle"
            @click="filtreTemizle"
          >
            {{ t('hizliSatis.filtreTemizle') }}
          </button>
        </div>

        <!-- Cok satanlar. Veri gelene kadar blok ISKELET ile yer ayirir:
             once blok tamamen yokken sonradan eklendigi icin altindaki urun
             izgarasi ~92px asagi kayiyordu (mobil Lighthouse CLS 0.12). -->
        <div
          v-if="cokSatanlar.length > 0 || !cokSatanlarYuklendi"
          class="cok-satanlar-section"
        >
          <div class="cok-satanlar-baslik">
            <i class="pi pi-star-fill" /> {{ t('hizliSatis.cokSatanlar') }}
          </div>
          <div class="cok-satanlar-grid">
            <button
              v-for="u in cokSatanlar"
              :key="u.id"
              type="button"
              class="cok-satan-chip"
              :class="{ 'stok-yok': stokYokMu(u) }"
              :disabled="stokYokMu(u)"
              @click="sepeteEkle(u)"
            >
              <span class="cok-satan-ad">{{ u.ad }}</span>
              <span class="cok-satan-fiyat">{{ formatCurrency(satisFiyati(u)) }}</span>
            </button>
            <span
              v-if="!cokSatanlar.length"
              class="cok-satan-iskelet"
              aria-hidden="true"
            />
          </div>
        </div>

        <PosFavoriGrid
          :favoriler="favoriUrunler"
          @sec="favoriSepeteEkle"
          @cikar="favoriCikar"
        />

        <div class="product-section">
          <div class="product-header">
            <h1 class="product-baslik">
              <i class="pi pi-box" />
              {{ t('hizliSatis.mevcutUrunler') }}
              <!--
                REDTEAM/Faz2.4: Sayaç yalnızca YÜKLÜ ve FİLTRELENMİŞ ürün
                sayısını gösteriyordu (en fazla 50), kullanıcı katalogda 4.000
                ürün olduğunu sanıp "ürün yok" diye kasaya giriyordu.
                Filtre aktifken filtrelenmiş sayı, filtre yoksa sunucudan
                gelen gerçek toplam gösterilir.
              -->
              <!-- Sonuc sayaci: katalog artik sunucudan SAYFALI geliyor.
                   Once yerel `stokStore.stoklar.length` gosteriliyordu; bu
                   yalniz yuklenen sayfayi sayar ve "200 urun" tavani gercek
                   toplamla karistirilirdi. Artik sunucunun `totalElements`
                   degeri kullanilir. -->
              <span class="urun-sayaci">{{
                katalogSonucOzeti != null ? katalogSonucOzeti : katalogToplam
              }}</span>
            </h1>
            <div class="product-header-sag">
              <button
                type="button"
                class="kart-modu-btn"
                :class="{ aktif: kartModu === 'yogun' }"
                :title="t('hizliSatis.kartModu')"
                :aria-label="t('hizliSatis.kartModu')"
                :aria-pressed="kartModu === 'yogun'"
                @click="kartModuDegistir"
              >
                <i
                  class="pi"
                  :class="kartModu === 'yogun' ? 'pi-list' : 'pi-th-large'"
                />
              </button>
              <span class="siralama-etiket">{{ t('hizliSatis.sirala') }}</span>
              <Dropdown
                v-model="siralama"
                :options="siralamaSecenekleri"
                option-label="label"
                option-value="value"
                :aria-label="t('hizliSatis.sirala')"
                class="siralama-dropdown"
              />
            </div>
          </div>

          <!-- Kategori hızlı filtre çipleri. Sayaçlar TÜM katalogdan gelir
               (`gruplama-dagilimi`); once yalnizca yuklenen 200 urunden
               turetiyordu ve yanlis sayi gosteriyordu. -->
          <div
            v-if="kategoriCipleri.length > 1"
            class="kategori-cipler"
          >
            <button
              type="button"
              class="kategori-cip"
              :class="{ aktif: !filtreKategori }"
              @click="filtreKategori = null"
            >
              {{ t('hizliSatis.tumu') }}
            </button>
            <button
              v-for="k in kategoriCipleri"
              :key="k.deger"
              type="button"
              class="kategori-cip"
              :class="{ aktif: filtreKategori === k.deger }"
              @click="filtreKategori = k.deger"
            >
              {{ k.deger }}
              <span class="kategori-cip-adet">{{ k.adet }}</span>
            </button>
            <button
              v-if="gizliKategoriSayisi > 0 || tumKategorilerGoster"
              type="button"
              class="kategori-cip kategori-cip-daha"
              :class="{ aktif: tumKategorilerGoster }"
              @click="tumKategorilerGoster = !tumKategorilerGoster"
            >
              {{ tumKategorilerGoster ? t('hizliSatis.dahaAz') : '+' + gizliKategoriSayisi }}
            </button>
          </div>

          <!-- Izgara bir secim listesi (listbox/option) DEGILDIR: kartlar tiklaninca
               sepete ekleyen butonlardir, favori yildizi da kartin kardesi ayri bir
               butondur. listbox/option semantigi axe aria-required-children ihlali
               uretiyordu (ozellikle favori butonu alt agacta izin verilmeyen oge). -->
          <div
            class="product-grid"
            :class="{ 'izgara-odak': urunIzgaraOdak }"
            role="group"
            :aria-label="t('hizliSatis.urunler')"
            :aria-busy="katalogYukleniyor"
          >
            <!-- Izgara klavyeyle gezilebilir (bir metin alanindayken ↓ ya da F3
                   sonrasi ↓). ↑↓←→ kart secar, Enter sepete ekler, rakamlar + Enter
                   miktari belirler, Shift+Enter adet penceresini acar, Esc izgaradan
                   cikip barkod alanina doner. Once izgara YALNIZCA fareyle
                   kullanilabiliyordu: ok tuslari SEPETI geziyordu ve urun karti hicbir
                   zaman odaklanamiyordu. -->
            <PosUrunKarti
              v-for="(u, i) in gorunenUrunler"
              :key="u.id"
              :urun="u"
              :cari-fiyat="cariFiyati(u.id)"
              :sepette-adet="sepetteAdet(u.id)"
              :odakli="urunIzgaraOdak && i === urunIzgaraIndeks"
              :tabindex="urunIzgaraOdak ? (i === urunIzgaraIndeks ? 0 : -1) : undefined"
              :dom-id="urunKartDomId(i)"
              :favori="favoriMi(u.id)"
              @sec="urunKartiTikla(u)"
              @adet-ist="(olay) => adetPopoverAc(u, i, olay)"
              @favori-toggle="favoriDegistir(u)"
            />

            <!-- REDTEAM/Faz3: Yukleme / bos / hata AYRI gosterilir. Once ucu de
                 ayniydi: istek sirasinda izgara bos gorunup "urun bulunamadi"
                 yaziyordu, hata halinde de ayni mesaj cikiyordu. Boylece kasiyer
                 "urun yok" sanip malzeme aramaya devam ediyordu. -->
            <div
              v-if="katalogYukleniyor && !gorunenUrunler.length"
              class="product-durum"
            >
              <i class="pi pi-spin pi-spinner" />
              <p>{{ t('hizliSatis.katalogYukleniyor') }}</p>
            </div>
            <div
              v-else-if="katalogHatasi"
              class="product-durum product-durum-hata"
            >
              <i class="pi pi-exclamation-triangle" />
              <p>{{ t('hizliSatis.katalogYuklenemedi') }}</p>
              <Button
                :label="t('common.refresh')"
                icon="pi pi-refresh"
                class="p-button-outlined p-button-sm"
                @click="katalogYukle"
              />
            </div>
            <div
              v-else-if="katalogBos"
              class="product-durum"
            >
              <i class="pi pi-inbox" />
              <p>{{ t('hizliSatis.urunBulunamadi') }}</p>
            </div>
          </div>
          <div
            v-if="katalogDahaFazlaVar"
            class="daha-fazla"
          >
            <!-- Sonraki sayfa sunucudan istenir. Once buton yerel listeyi 60'ar
                 buyutuyordu; katalog 200 urunle sinirli oldugu icin "daha fazla"
                 200'de bitiyordu. -->
            <Button
              :label="t('hizliSatis.dahaFazlaGoster', {
                n: Math.min(60, Math.max(0, katalogToplam - gorunenUrunler.length))
              })"
              icon="pi pi-angle-down"
              class="p-button-outlined"
              :loading="katalogYukleniyor"
              @click="dahaFazlaYukle"
            />
          </div>
          <!-- Adet penceresi: kart uzerinde sag tik veya izgarada Shift+Enter.
               Tiklanan noktanin yanina konumlanir (`adetPopoverStil`); once
               sabit yerde acildigi icin hangi karta ait oldugu belirsizdi. -->
          <div
            v-if="adetPopoverUrun"
            class="adet-popover"
            role="dialog"
            :style="adetPopoverStil"
            :aria-label="t('hizliSatis.adetSec')"
          >
            <div class="adet-popover-ust">
              <span class="adet-popover-ad">{{ adetPopoverUrun.ad }}</span>
              <span class="adet-popover-stok">
                {{ t('hizliSatis.stokAdet', { n: adetPopoverUrun.miktar, birim: adetPopoverUrun.birim || t('hizliSatis.adetBirimi') }) }}
              </span>
            </div>
            <div class="adet-popover-govde">
              <button
                type="button"
                class="adet-btn"
                :aria-label="t('hizliSatis.miktarAzalt')"
                @click="adetPopoverOnayla = Math.max(1, (adetPopoverOnayla || 1) - 1)"
              >
                <i class="pi pi-minus" />
              </button>
              <InputNumber
                v-model="adetPopoverOnayla"
                :min="1"
                class="adet-popover-girdi"
                @keyup.enter="adetPopoverOnaylandi"
              />
              <button
                type="button"
                class="adet-btn"
                :aria-label="t('hizliSatis.miktarArtir')"
                @click="adetPopoverOnayla = (adetPopoverOnayla || 1) + 1"
              >
                <i class="pi pi-plus" />
              </button>
              <Button
                :label="t('common.add')"
                size="small"
                @click="adetPopoverOnaylandi"
              />
              <Button
                :label="t('common.cancel')"
                size="small"
                severity="secondary"
                text
                @click="adetPopoverKapat"
              />
            </div>
          </div>
        </div>
      </div>

      <div
        class="pos-right"
        :class="{ acik: sepetDrawerAcik }"
        :inert="darEkran && !sepetDrawerAcik"
        :aria-hidden="darEkran && !sepetDrawerAcik ? 'true' : undefined"
      >
        <!-- Cekmece modunda perde disinda GORUNUR bir kapatma yolu yoktu;
             kullanici yalnizca perdeye dokunabilecegini bilmiyordu. -->
        <button
          v-if="darEkran && sepetDrawerAcik"
          type="button"
          class="sepet-drawer-kapat"
          :aria-label="t('common.close')"
          :title="t('common.close')"
          @click="sepetDrawerAcik = false"
        >
          <i class="pi pi-times" />
        </button>
        <Card class="siparis-kart">
          <template #content>
            <PosMusteriPaneli
              ref="musteriPaneliRef"
              v-model:musteri-acik="musteriAcik"
              v-model:musteri-modu="musteriModu"
              v-model:musteri-giris="musteriGiris"
              v-model:teslimat-acik="teslimatAcik"
              v-model:secili-sofor="seciliSofor"
              v-model:teslimat-adresi="teslimatAdresi"
              v-model:teslim-durumu="teslimDurumu"
              v-model:teslim-notu="teslimNotu"
              :hatalar="hatalar"
              :musteri-modlari="musteriModlari"
              :musteri-onerileri="musteriOnerileri"
              :secili-musteri="seciliMusteri"
              :son-musteriler="sonMusteriler"
              :musteri-bakiye-uyarisi="musteriBakiyeUyarisi"
              :degisim-iade-id="degisimIadeId"
              :soforler="soforler"
              :soforler-yukleniyor="soforlerYukleniyor"
              :teslim-durum-secenekleri="teslimDurumSecenekleri"
              @musteri-ara="musteriAra"
              @musteri-sec="musteriSec"
              @son-musteri-sec="sonMusteriSec"
              @musteri-temizle="musteriTemizle"
              @degisim-kapat="degisimIadeId = null"
              @yeni-musteri="yeniMusteriDialog = true"
            />

            <PosSepetPaneli
              ref="sepetListeRef"
              v-model:indirim-tipi="indirimTipi"
              v-model:indirim-degeri="indirimDegeri"
              v-model:kupon-kodu="kuponKodu"
              v-model:hediye-ceki-kodu="hediyeCekiKodu"
              v-model:sadakat-kullan-puan="sadakatKullanPuan"
              :sepet="sepet"
              :acik="sepetAcik"
              :aktif-satir="aktifSatir"
              :vurgulu-id="vurguluId"
              :suruklenen-idx="suruklenenIdx"
              :geri-al-sepet="geriAlSepet"
              :geri-al-satir="!!geriAlSatir"
              :geri-al-satir-mod="geriAlSatir?.mod || 'sil'"
              :urun-degistir-satir="urunDegistirSatir"
              :urun-onerileri="urunDegistirOnerileri"
              :kayitli-sepet-var="kayitliSepetVar"
              :detay-acik="detayAcik"
              :toplam-ft3="toplamFt3"
              :toplam="toplam"
              :musteri-adi="seciliMusteri?.ad || ''"
              :indirim-tipleri="indirimTipleri"
              :kampanyalar="kampanyalar"
              :kampanya-indirimi="kampanyaIndirimi"
              :hediye-ceki-tutari="hediyeCekiTutari"
              :kupon-sonuc="kuponSonuc"
              :hediye-ceki-sonuc="hediyeCekiSonuc"
              :onizleme-durumu="onizlemeDurumu"
              :maksimum-puan="maksimumPuan"
              @toggle="sepetAcikDegistir"
              @kupon-uygula="kuponUygula"
              @kupon-temizle="kuponTemizle"
              @hediye-ceki-uygula="hediyeCekiUygula"
              @hediye-ceki-temizle="hediyeCekiTemizle"
              @kaydet="sepetKaydet"
              @yukle="sepetYukle"
              @temizle="sepetiGeriAlinabilirTemizle()"
              @geri-al="sepetGeriAl"
              @satir-geri-al="geriAlSatirYap"
              @urun-degistir-ac="(i) => satirAktifYap(urunDegistirAc)(i)"
              @urun-degistir-ara="urunDegistirAra"
              @urun-degistir-sec="urunDegistirSec"
              @urun-degistir-vazgec="urunDegistirKapat"
              @sil="(i) => satirAktifYap(sepetSil)(i)"
              @cogalt="(i) => satirAktifYap(satiriCogalt)(i)"
              @adedi-sifirla="(i) => satirAktifYap(adediSifirla)(i)"
              @miktar-azalt="(i) => satirAktifYap(miktarAzalt)(i)"
              @miktar-artir="(i) => satirAktifYap((x) => miktarDegistir(x, 1, 'adim'))(i)"
              @miktar-degistir="({ idx, miktar }) => { aktifSatir = idx; miktarDegistir(idx, miktar) }"
              @satir-sec="(i) => (aktifSatir = i)"
              @surukleme-basla="suruklemeBasla"
              @surukleme-uzerine="suruklemeUzerine"
              @surukleme-birak="suruklemeBirak"
              @surukleme-bitir="suruklemeBitir"
              @fiyat-tipi-degisti="fiyatTipiDegisti"
              @fiyat-degisti="({ idx, fiyat }) => { aktifSatir = idx; fiyatDegistir(idx, fiyat) }"
              @detay-toggle="detayAclicDegistir"
            />

            <PosOdemeOverlay
              v-model:gorunur="odemeOverlayAcik"
              v-model:odeme-durumu="odemeDurumu"
              v-model:odeme-yontemi="odemeYontemi"
              v-model:odenen-tutar="odenenTutar"
              v-model:alinan-nakit="alinanNakit"
              v-model:taksit-kurum="taksitKurum"
              v-model:taksit-tutar="taksitTutar"
              v-model:taksit-sayisi="taksitSayisi"
              v-model:secili-kasa="seciliKasa"
              v-model:secili-banka="seciliBanka"
              v-model:secili-pos="seciliPos"
              :odeme-tipleri="odemeTipleri"
              :odeme-yontemleri="odemeYontemleri"
              :para-ustu="paraUstu"
              :hizli-nakit="hizliNakit"
              :kasalar="kasalar"
              :bankalar="bankalar"
              :pos-terminalleri="posTerminalleri"
              :secili-pos-bilgi="seciliPosBilgi"
              :hesaplanan-komisyon="hesaplananKomisyon"
              :genel-toplam="genelToplam"
              :kalan-tutar="kalanTutar"
              :odeme-durum-text="odemeDurumText"
              :odeme-durum-severity="odemeDurumSeverity"
              :hatalar="hatalar"
              :nakit-eksik="nakitEksik"
              :kaydediliyor="kaydediliyor"
              :tender-kullan="tenderKullaniliyor"
              :tenderler="tenderler"
              :tender-kalan="tenderKalan"
              :tender-fazla="tenderFazla"
              :tender-gecerli="tenderOzet.gecerli"
              :tender-odenen="tenderOzet.odenenTutar"
              :nakit-hedef="nakitHedef"
              :musteri-var="musteriVarMi"
              @tender-ekle="tenderEkleVeyaBaslat"
              @tender-guncelle="tenderGuncelle"
              @tender-sil="tenderSil"
              @tender-kalan-aktar="tenderKalanAktar"
              @tender-yontem-degistir="tenderYontemDegistir"
              @tamamla="satisiTamamla"
            />

            <!-- FAZ E: coklu sepet (park/askiya al). Sabit (sticky) aksiyon
                 alaninin DISINDA: sticky alan yalnizca toplam + tek birincil
                 aksiyonu tasir. Once park/fis-modu da sticky bloktaydi; 320px'te
                 sabit alan 205px'e cikip sepet satirlarinin ustune biniyordu
                 (olcum: ilk satir y=342, sticky blok y=335..541). -->
            <div class="sepet-park-satir">
              <button
                type="button"
                class="park-btn"
                :disabled="sepet.length === 0 || parklarDolu"
                :title="t('hizliSatis.parkEt')"
                :aria-label="t('hizliSatis.parkEt')"
                @click="sepetiParkEt"
              >
                <i class="pi pi-bookmark" /> {{ t('hizliSatis.parkEt') }}
              </button>
              <button
                v-for="p in sepetParklari"
                :key="p.id"
                type="button"
                class="park-chip"
                :title="p.baslik"
                :aria-label="p.baslik || t('hizliSatis.parkBaslik')"
                @click="sepetParkDevam(p.id)"
              >
                <i class="pi pi-undo" />
                <span class="park-chip-metin">{{ p.baslik || t('hizliSatis.parkBaslik') }}</span>
              </button>
            </div>
            <div class="fis-modu-satir">
              <span class="fis-modu-etiket"><i class="pi pi-print" /> {{ t('hizliSatis.fisModu') }}</span>
              <AppSegment
                v-model="fisFiyatliGecici"
                :options="fisModuSecenekleri"
                boyut="sm"
                :allow-empty="false"
                :aria-etiketi="t('hizliSatis.fisModu')"
              />
            </div>

            <div class="sticky-tamamla">
              <div class="sticky-tutar">
                <span>{{ t('hizliSatis.genelToplam') }}</span>
                <strong>{{ formatCurrency(genelToplam) }}</strong>
                <small
                  v-if="degisimKredisiUygulanan > 0"
                  class="degisim-kredi-bilgi"
                >{{ t('hizliSatis.degisimKredisiUygulandi', { tutar: formatCurrency(degisimKredisiUygulanan) }) }}</small>
              </div>
              <!-- Odeme tek odakli katmanda (PosOdemeOverlay). Alt bloktaki tek
                   birincil "Odeme Al" aksiyonu. -->
              <button
                type="button"
                class="yeni-odeme-btn"
                :disabled="sepet.length === 0 || (!anlikMusteri && !seciliMusteri)"
                @click="odemeAc"
              >
                <i class="pi pi-wallet" />
                <span>{{ t('hizliSatis.odemeAl') }}</span>
              </button>
              <Button
                v-if="sonSatis"
                :label="t('hizliSatis.sonSatisiIptal')"
                icon="pi pi-undo"
                class="p-button-outlined p-button-danger w-full"
                @click="sonSatisiIptalEt"
              />
            </div>

            <!-- Sepet bos olsa bile `sonSatis` varsa gosterilir: sattiktan sonra fisin
                 YENIDEN yazdirilmasi bu bolum uzerinden yapilir. Once yalnizca
                 `sepet.length > 0` ile aciliyordu, yani satis bittikten sonra
                 fiy yeniden basilamiyordu (fare ile bile: bolum kayboluyordu). -->
            <details
              v-if="sepet.length > 0 || sonSepet.length > 0"
              ref="fisDetayRef"
              class="fis-detay pos-bolum"
              @toggle="fisDetayAcikDegisti($event.target.open)"
            >
              <summary class="fis-baslik-satir">
                <span
                  class="katlanir-sol fis-detay-ozet"
                >
                  <i class="pi pi-print" /> {{ t('hizliSatis.fisOnizleme') }}
                  <i class="pi katlanir-ok pi-chevron-down" />
                </span>
                <div
                  class="fis-ayarlar"
                  @click.prevent.stop
                >
                  <Button
                    :label="t('hizliSatis.yazdirF8')"
                    icon="pi pi-print"
                    size="small"
                    @click="fisiYazdir(sepet.length ? null : sonSatis?.faturaNumarasi)"
                  />
                  <Button
                    :label="t('hizliSatis.termalF11')"
                    icon="pi pi-send"
                    size="small"
                    severity="secondary"
                    outlined
                    @click="termalYazdir"
                  />
                </div>
              </summary>
              <div class="fis-onizleme-kapsam">
                <PosFisOnizleme
                  :sirket-logosu="sirketLogosu"
                  :sirket-adi="sirketAdi"
                  :simdiki-tarih="simdikiTarih"
                  :fis-no="fisNo"
                  :musteri-adi="fisOzeti.musteriAdi"
                  :sepet="fisSepeti"
                  :fis-fiyatli="fisOzeti.fisModu ?? fisFiyatliGecici"
                  :toplam="fisOzeti.toplam"
                  :indirim-degeri="fisOzeti.indirimDegeri"
                  :indirim-tipi="fisOzeti.indirimTipi"
                  :indirim-tutari="fisOzeti.indirimTutari"
                  :kampanya-indirimi="fisOzeti.kampanyaIndirimi || 0"
                  :hediye-ceki-tutari="fisOzeti.hediyeCekiTutari || 0"
                  :hediye-ceki-kodu="fisOzeti.hediyeCekiKodu || ''"
                  :genel-toplam="fisOzeti.genelToplam"
                  :odenen-tutar="fisOzeti.odenenTutar"
                  :kalan-tutar="fisOzeti.kalanTutar"
                  :odeme-durum-text="fisOzeti.odemeDurumText"
                  :sadakat-kullanilan-puan="fisOzeti.sadakatKullanilanPuan || 0"
                  :sadakat-kazanilan-puan="fisOzeti.sadakatKazanilanPuan || 0"
                  :musteri-bakiye="fisOzeti.musteriBakiye ?? null"
                  :musteri-sadakat-puan="fisOzeti.musteriSadakatPuan ?? null"
                  :fis-alt-notu="fisAltNotu"
                />
              </div>
            </details>
          </template>
        </Card>
      </div>
    </div>

    <button
      v-show="!sepetDrawerAcik"
      type="button"
      class="sepet-fab"
      @click="sepetDrawerAcik = true"
    >
      <i
        class="pi pi-shopping-cart"
        aria-hidden="true"
      />
      <!-- Görünür adet + tutar erişilebilir adın içinde olmalı (axe
           label-content-name-mismatch). -->
      <span class="sr-only">{{ t('hizliSatis.siparisOzeti', { n: sepet.length }) }}</span>
      <span
        v-if="sepet.length"
        class="sepet-fab-adet"
      >{{ sepet.length }}</span>
      <strong class="sepet-fab-tutar">{{ formatCurrency(genelToplam) }}</strong>
    </button>
    <div
      v-if="sepetDrawerAcik"
      class="sepet-drawer-perde"
      @click="sepetDrawerAcik = false"
    />
    <AppDialog
      v-model:visible="yeniMusteriDialog"
      :header="t('hizliSatis.yeniCari')"
      :modal="true"
      size="xl"
    >
      <template #header>
        <div class="ym-modal-baslik">
          <span
            class="ym-modal-ikon"
            aria-hidden="true"
          >
            <i class="pi pi-user-plus" />
          </span>
          <span class="ym-modal-baslik-metin">
            <span class="ym-modal-baslik-ust">{{ t('hizliSatis.yeniCari') }}</span>
            <span class="ym-modal-alt-baslik">{{ t('hizliSatis.yeniCariAltBaslik') }}</span>
          </span>
        </div>
      </template>

      <div class="ym-form">
        <!-- A. Temel Bilgiler: il/ilce dahil her zaman gorunur -->
        <section
          class="ym-bolum"
          aria-labelledby="ym-temel-baslik"
        >
          <h3
            id="ym-temel-baslik"
            class="ym-bolum-baslik"
          >
            <span
              class="ym-bolum-ikon"
              aria-hidden="true"
            ><i class="pi pi-id-card" /></span>
            {{ t('hizliSatis.temelBilgiler') }}
          </h3>

          <div class="ym-alan">
            <label for="ym-ad">{{ t('hizliSatis.adFirma') }} <span class="required">*</span></label>
            <InputText
              id="ym-ad"
              v-model="yeniMusteri.ad"
              :placeholder="t('hizliSatis.adFirmaPlaceholder')"
              class="w-full"
              data-test="ym-ad"
              :aria-invalid="yeniMusteriHatalari.ad ? 'true' : 'false'"
              :aria-describedby="yeniMusteriHatalari.ad ? 'ym-ad-hata' : undefined"
              @input="yeniMusteriHataTemizle('ad')"
            />
            <small
              v-if="yeniMusteriHatalari.ad"
              id="ym-ad-hata"
              class="ym-hata"
              role="alert"
            >{{ yeniMusteriHatalari.ad }}</small>
          </div>

          <div class="ym-satir">
            <div class="ym-alan">
              <label for="ym-telefon">{{ t('hizliSatis.telefon') }} <small class="ym-opsiyonel">({{ t('hizliSatis.telefonOpsiyonel') }})</small></label>
              <InputText
                id="ym-telefon"
                v-model="yeniMusteri.telefon"
                placeholder="05XX XXX XX XX"
                class="w-full"
                inputmode="tel"
                maxlength="20"
                data-test="ym-telefon"
                :aria-invalid="yeniMusteriHatalari.telefon ? 'true' : 'false'"
                :aria-describedby="yeniMusteriHatalari.telefon ? 'ym-telefon-hata' : undefined"
                @input="yeniMusteriHataTemizle('telefon')"
              />
              <small
                v-if="yeniMusteriHatalari.telefon"
                id="ym-telefon-hata"
                class="ym-hata"
                role="alert"
              >{{ yeniMusteriHatalari.telefon }}</small>
            </div>
            <div class="ym-alan">
              <label
                id="ym-tur-etiket"
                for="ym-tur"
              >{{ t('hizliSatis.cariTuru') }}</label>
              <Dropdown
                v-model="yeniMusteri.tur"
                label-id="ym-tur"
                aria-labelledby="ym-tur-etiket"
                :options="cariTurSecenekleri"
                option-label="label"
                option-value="value"
                :placeholder="$t('hizliSatis.musteriPlaceholder')"
                class="w-full"
                data-test="ym-tur"
              />
            </div>
          </div>

          <div class="ym-satir">
            <div class="ym-alan">
              <label for="ym-vergi">{{ t('hizliSatis.vergiNumarasi') }}</label>
              <InputText
                id="ym-vergi"
                v-model="yeniMusteri.vergiNumarasi"
                :placeholder="t('hizliSatis.vergiPlaceholder')"
                class="w-full"
                inputmode="numeric"
                maxlength="11"
                data-test="ym-vergi"
                :aria-invalid="yeniMusteriHatalari.vergiNumarasi ? 'true' : 'false'"
                :aria-describedby="yeniMusteriHatalari.vergiNumarasi ? 'ym-vergi-hata' : undefined"
                @input="yeniMusteriHataTemizle('vergiNumarasi')"
              />
              <small
                v-if="yeniMusteriHatalari.vergiNumarasi"
                id="ym-vergi-hata"
                class="ym-hata"
                role="alert"
              >{{ yeniMusteriHatalari.vergiNumarasi }}</small>
            </div>
            <div class="ym-alan">
              <label for="ym-vergi-dairesi">{{ t('hizliSatis.vergiDairesi') }}</label>
              <InputText
                id="ym-vergi-dairesi"
                v-model="yeniMusteri.vergiDairesi"
                :placeholder="t('hizliSatis.vergiDairesiPlaceholder')"
                class="w-full"
                data-test="ym-vergi-dairesi"
              />
            </div>
          </div>

          <IlIlceSecici
            v-model:il="yeniMusteri.il"
            v-model:ilce="yeniMusteri.ilce"
            id-prefix="ym"
            class="ym-il-ilce"
            il-data-test="ym-il"
            ilce-data-test="ym-ilce"
            :il-etiket="t('hizliSatis.il')"
            :ilce-etiket="t('hizliSatis.ilce')"
            :il-yer-tutucu="t('hizliSatis.ilSeciniz')"
            :ilce-yer-tutucu="t('hizliSatis.ilceSeciniz')"
            :ilce-once-il-metni="t('hizliSatis.ilceOnceIl')"
          />
        </section>

        <!-- B. Adres & Iletisim: her zaman gorunur -->
        <section
          class="ym-bolum"
          aria-labelledby="ym-iletisim-baslik"
        >
          <h3
            id="ym-iletisim-baslik"
            class="ym-bolum-baslik"
          >
            <span
              class="ym-bolum-ikon"
              aria-hidden="true"
            ><i class="pi pi-map-marker" /></span>
            {{ t('hizliSatis.adresIletisim') }}
          </h3>

          <div class="ym-alan">
            <label for="ym-email">{{ t('hizliSatis.eposta') }}</label>
            <InputText
              id="ym-email"
              v-model="yeniMusteri.email"
              placeholder="ornek@domain.com"
              class="w-full"
              inputmode="email"
              autocomplete="email"
              data-test="ym-email"
              :aria-invalid="yeniMusteriHatalari.email ? 'true' : 'false'"
              :aria-describedby="yeniMusteriHatalari.email ? 'ym-email-hata' : undefined"
              @input="yeniMusteriHataTemizle('email')"
            />
            <small
              v-if="yeniMusteriHatalari.email"
              id="ym-email-hata"
              class="ym-hata"
              role="alert"
            >{{ yeniMusteriHatalari.email }}</small>
          </div>

          <div class="ym-satir">
            <div class="ym-alan">
              <label for="ym-yetkili">{{ t('hizliSatis.yetkiliKisi') }}</label>
              <InputText
                id="ym-yetkili"
                v-model="yeniMusteri.yetkiliKisi"
                :placeholder="t('hizliSatis.yetkiliKisiPlaceholder')"
                class="w-full"
                data-test="ym-yetkili"
              />
            </div>
            <div class="ym-alan">
              <label for="ym-yetkili-telefon">{{ t('hizliSatis.yetkiliTelefon') }}</label>
              <InputText
                id="ym-yetkili-telefon"
                v-model="yeniMusteri.yetkiliTelefon"
                placeholder="0XXX XXX XX XX"
                class="w-full"
                inputmode="tel"
                maxlength="20"
                data-test="ym-yetkili-telefon"
              />
            </div>
          </div>

          <div class="ym-alan">
            <label for="ym-adres">{{ t('hizliSatis.adres') }}</label>
            <Textarea
              id="ym-adres"
              v-model="yeniMusteri.adres"
              rows="2"
              :placeholder="t('hizliSatis.adresPlaceholder')"
              class="w-full"
              data-test="ym-adres"
            />
          </div>
        </section>

        <!-- C. Ticari & Finansal: katlanabilir (varsayilan kapali) -->
        <section class="ym-bolum ym-bolum--ticari">
          <button
            type="button"
            class="ym-ticari-toggle"
            :aria-expanded="yeniMusteriDetayAcik"
            aria-controls="ym-ticari-bolum"
            data-test="ym-detay-toggle"
            @click="yeniMusteriDetayAcik = !yeniMusteriDetayAcik"
          >
            <span class="ym-ticari-toggle-sol">
              <span
                class="ym-bolum-ikon"
                aria-hidden="true"
              ><i class="pi pi-briefcase" /></span>
              <span class="ym-ticari-toggle-metin">
                <span class="ym-ticari-toggle-baslik">{{ t('hizliSatis.ticariFinansal') }}</span>
                <span class="ym-ticari-toggle-alt">{{ t('hizliSatis.ticariFinansalAlt') }}</span>
              </span>
            </span>
            <i
              class="pi pi-chevron-down ym-ticari-ok"
              :class="{ 'ym-ticari-ok--acik': yeniMusteriDetayAcik }"
              aria-hidden="true"
            />
          </button>

          <div
            v-show="yeniMusteriDetayAcik"
            id="ym-ticari-bolum"
            class="ym-ticari-icerik"
            data-test="ym-ticari-bolum"
          >
            <div class="ym-alan">
              <label for="ym-iban">{{ t('hizliSatis.iban') }}</label>
              <InputText
                id="ym-iban"
                v-model="yeniMusteri.iban"
                placeholder="TR..."
                class="w-full"
                maxlength="34"
                data-test="ym-iban"
                :aria-invalid="yeniMusteriHatalari.iban ? 'true' : 'false'"
                :aria-describedby="yeniMusteriHatalari.iban ? 'ym-iban-hata' : undefined"
                @input="yeniMusteriHataTemizle('iban')"
              />
              <small
                v-if="yeniMusteriHatalari.iban"
                id="ym-iban-hata"
                class="ym-hata"
                role="alert"
              >{{ yeniMusteriHatalari.iban }}</small>
            </div>

            <div class="ym-satir">
              <div class="ym-alan">
                <label
                  id="ym-para-birimi-etiket"
                  for="ym-para-birimi"
                >{{ t('hizliSatis.paraBirimi') }}</label>
                <Dropdown
                  v-model="yeniMusteri.paraBirimi"
                  label-id="ym-para-birimi"
                  aria-labelledby="ym-para-birimi-etiket"
                  :options="paraBirimiSecenekleri"
                  option-label="label"
                  option-value="value"
                  class="w-full"
                  data-test="ym-para-birimi"
                />
              </div>
              <div class="ym-alan">
                <label for="ym-kredi-limiti">{{ t('hizliSatis.krediLimiti') }}</label>
                <InputNumber
                  id="ym-kredi-limiti"
                  v-model="yeniMusteri.krediLimiti"
                  :min="0"
                  :min-fraction-digits="2"
                  class="w-full"
                  data-test="ym-kredi-limiti"
                />
              </div>
            </div>

            <div class="ym-satir">
              <div class="ym-alan">
                <label for="ym-odeme-vadesi">{{ t('hizliSatis.odemeVadesi') }}</label>
                <InputNumber
                  id="ym-odeme-vadesi"
                  v-model="yeniMusteri.odemeVadesi"
                  :min="0"
                  :min-fraction-digits="0"
                  class="w-full"
                  data-test="ym-odeme-vadesi"
                />
              </div>
              <div class="ym-alan">
                <label for="ym-etiketler">{{ t('hizliSatis.etiketler') }}</label>
                <InputText
                  id="ym-etiketler"
                  v-model="yeniMusteri.etiketler"
                  :placeholder="t('hizliSatis.etiketlerPlaceholder')"
                  class="w-full"
                  data-test="ym-etiketler"
                />
              </div>
            </div>

            <div class="ym-satir">
              <div class="ym-alan">
                <label for="ym-mersis">{{ t('hizliSatis.mersisNo') }}</label>
                <InputText
                  id="ym-mersis"
                  v-model="yeniMusteri.mersisNo"
                  :placeholder="t('hizliSatis.mersisNoPlaceholder')"
                  class="w-full"
                  maxlength="30"
                  data-test="ym-mersis"
                />
              </div>
              <div class="ym-alan">
                <label for="ym-ticaret-sicil">{{ t('hizliSatis.ticaretSicilNo') }}</label>
                <InputText
                  id="ym-ticaret-sicil"
                  v-model="yeniMusteri.ticaretSicilNo"
                  :placeholder="t('hizliSatis.ticaretSicilNoPlaceholder')"
                  class="w-full"
                  maxlength="50"
                  data-test="ym-ticaret-sicil"
                />
              </div>
            </div>

            <div class="ym-satir">
              <div class="ym-alan">
                <label for="ym-web-sitesi">{{ t('hizliSatis.webSitesi') }}</label>
                <InputText
                  id="ym-web-sitesi"
                  v-model="yeniMusteri.webSitesi"
                  :placeholder="t('hizliSatis.webSitesiPlaceholder')"
                  class="w-full"
                  inputmode="url"
                  maxlength="255"
                  data-test="ym-web-sitesi"
                />
              </div>
              <div class="ym-alan">
                <label for="ym-kep">{{ t('hizliSatis.kepAdresi') }}</label>
                <InputText
                  id="ym-kep"
                  v-model="yeniMusteri.kepAdresi"
                  :placeholder="t('hizliSatis.kepAdresiPlaceholder')"
                  class="w-full"
                  maxlength="255"
                  data-test="ym-kep"
                />
              </div>
            </div>

            <div class="ym-satir">
              <div class="ym-alan ym-alan--switch">
                <label for="ym-efatura">{{ t('hizliSatis.eFaturaMukellefi') }}</label>
                <InputSwitch
                  v-model="yeniMusteri.eFaturaMukellefi"
                  input-id="ym-efatura"
                  data-test="ym-efatura"
                />
              </div>
              <div class="ym-alan ym-alan--switch">
                <label for="ym-earsiv">{{ t('hizliSatis.eArsivMukellefi') }}</label>
                <InputSwitch
                  v-model="yeniMusteri.eArsivMukellefi"
                  input-id="ym-earsiv"
                  data-test="ym-earsiv"
                />
              </div>
            </div>

            <div class="ym-alan">
              <label for="ym-notlar">{{ t('hizliSatis.notlar') }}</label>
              <Textarea
                id="ym-notlar"
                v-model="yeniMusteri.notlar"
                rows="2"
                :placeholder="t('hizliSatis.notlarPlaceholder')"
                class="w-full"
                data-test="ym-notlar"
              />
            </div>
          </div>
        </section>
      </div>
      <template #footer>
        <div class="dialog-footer-btns">
          <Button
            :label="t('common.cancel')"
            icon="pi pi-times"
            class="p-button-text"
            @click="yeniMusteriDialog = false"
          />
          <Button
            :label="t('hizliSatis.kaydetSec')"
            icon="pi pi-check"
            class="p-button-primary"
            :loading="musteriKaydediliyor"
            @click="musteriKaydet"
          />
        </div>
      </template>
    </AppDialog>

    <BarcodeScannerModal
      v-model:visible="scannerAcik"
      @scan="barkodTarandi"
    />

    <AppDialog
      v-model:visible="onayDialog"
      :header="t('hizliSatis.onayBaslik')"
      :modal="true"
      size="xs"
    >
      <div class="satis-onay">
        <i class="pi pi-question-circle satis-onay-ikon" />
        <p class="satis-onay-metin">
          {{ t('hizliSatis.onayMetin') }}
        </p>
        <p class="satis-onay-tutar">
          {{ t('hizliSatis.toplam') }}: <strong>{{ formatCurrency(genelToplam) }}</strong>
        </p>
      </div>
      <template #footer>
        <Button
          :label="t('hizliSatis.onayIptal')"
          severity="secondary"
          text
          @click="satisOnayIptal"
        />
        <Button
          :label="t('hizliSatis.onayOnayla')"
          icon="pi pi-check"
          @click="satisOnayla"
        />
      </template>
    </AppDialog>

    <!-- Bloklayıcı hata: çevrimdışı kuyruğa YAZILAMADI (kota/gizli mod).
         Sepet korunur; "kuyruğa alındı" mesajı verilmez. -->
    <AppDialog
      v-model:visible="kuyrukHatasiDialog"
      :header="t('common.error')"
      :modal="true"
      :closable="false"
      :close-on-escape="false"
      size="xs"
    >
      <div class="satis-onay">
        <i class="pi pi-exclamation-triangle satis-onay-ikon" />
        <p class="satis-onay-metin">
          {{ t('hizliSatis.satisBasarisiz') }}
        </p>
      </div>
      <template #footer>
        <Button
          :label="t('common.close')"
          severity="secondary"
          text
          @click="kuyrukHatasiKapat"
        />
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          @click="kuyrukHatasiTekrarDene"
        />
      </template>
    </AppDialog>

    <PosBugunkuSatislarDialog
      :visible="bugunkuDialog"
      :satislar="gunlukSatislar"
      @update:visible="bugunkuDialog = $event"
      @yenile="gunlukSatislariYukle"
      @goruntule="bugunkuSatisGoruntule"
      @iade-degisim="iadeDegisimAc"
    />

    <PosIadeDegisimDialog
      :visible="iadeDialogAcik"
      :satis="iadeSatisi"
      :kasa-id="seciliKasa"
      :banka-id="seciliBanka"
      @update:visible="iadeDialogAcik = $event"
      @tamamlandi="iadeDegisimTamamlandi"
      @hata="(msg) => toastBildirim.hata(msg)"
    />

    <PosSatisOzetDialog
      :visible="satisOzetDialog"
      :satis-ozet="satisOzet"
      @update:visible="satisOzetDialog = $event"
      @yeni-satis="yeniSatisaBasla"
    />

    <AppDialog
      v-model:visible="hizliUrunDialog"
      :header="t('hizliSatis.hizliUrunBaslik')"
      :modal="true"
      size="xs"
    >
      <div class="form-grup">
        <label for="hizli-urun-barkod">{{ t('stoklar.barkod') }}</label>
        <InputText
          id="hizli-urun-barkod"
          v-model="hizliUrun.barkod"
          class="w-full"
        />
      </div>
      <div class="form-grup">
        <label for="hizli-urun-ad">{{ t('hizliSatis.urunAdi') }}</label>
        <InputText
          id="hizli-urun-ad"
          v-model="hizliUrun.ad"
          class="w-full"
          autofocus
        />
      </div>
      <div class="kurulum-iki-kolon">
        <div class="form-grup">
          <label for="hizli-urun-fiyat">{{ t('stoklar.satisFiyati') }}</label>
          <InputNumber
            v-model="hizliUrun.fiyat"
            input-id="hizli-urun-fiyat"
            mode="currency"
            currency="TRY"
            locale="tr-TR"
            class="w-full"
          />
        </div>
        <div class="form-grup">
          <label for="hizli-urun-miktar">{{ t('hizliSatis.miktar') }}</label>
          <InputNumber
            v-model="hizliUrun.miktar"
            input-id="hizli-urun-miktar"
            :min="0"
            class="w-full"
          />
        </div>
      </div>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          class="p-button-text"
          @click="hizliUrunDialog = false"
        />
        <Button
          :label="t('hizliSatis.kaydetSec')"
          icon="pi pi-check"
          :loading="hizliUrunKaydediliyor"
          @click="hizliUrunKaydet"
        />
      </template>
    </AppDialog>

    <PosVardiyaPanel
      v-model:visible="vardiyaPanelAcik"
      :kasa-id="seciliKasa"
      :kasalar="kasalar"
      @degisti="aktifVardiyaYukle(seciliKasa)"
    />

    <!-- Yonetici onayi (manuel indirim esigi): sifre/token kalici depoya yazilmaz. -->
    <PosYoneticiOnayDialog
      v-model:visible="yoneticiOnayDialog"
      :yukleniyor="yoneticiOnayYukleniyor"
      :hata="yoneticiOnayHatasi"
      :esik-tutar="esikTutar"
      :esik-yuzde="esikYuzde"
      :manuel-indirim="gosterilenManuelIndirim"
      :manuel-indirim-orani="manuelIndirimOrani"
      @onayla="yoneticiOnayGonder"
    />
  </div>
</template>

<script setup>
import { ref, computed, watch, nextTick, onMounted, onUnmounted, shallowRef } from 'vue'
import { unwrapList } from '../api/utils/unwrap.js'
import { useToast } from 'primevue/usetoast'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { cariFormDogrula, ibanGecerliMi } from '../composables/cariFormDogrulama.js'
import { useAuthStore } from '../stores/authStore.js'
import { useSubeStore } from '../stores/subeStore.js'
import { useStokStore } from '../stores/stokStore.js'
import { useMarka } from '../composables/useMarka.js'
import { useI18n } from 'vue-i18n'
import BarcodeScannerModal from '../components/BarcodeScannerModal.vue'
import AppDialog from '../components/AppDialog.vue'
import AppSegment from '../components/AppSegment.vue'
import IlIlceSecici from '../components/cari/IlIlceSecici.vue'

import PosFisOnizleme from '../components/PosFisOnizleme.vue'
import PosSatisOzetDialog from '../components/PosSatisOzetDialog.vue'
import PosBugunkuSatislarDialog from '../components/PosBugunkuSatislarDialog.vue'
import PosUrunKarti from '../components/PosUrunKarti.vue'
import PosOdemeOverlay from '../components/PosOdemeOverlay.vue'
import PosSepetPaneli from '../components/PosSepetPaneli.vue'
import PosYoneticiOnayDialog from '../components/PosYoneticiOnayDialog.vue'
import PosMusteriPaneli from '../components/PosMusteriPaneli.vue'
import PosFavoriGrid from '../components/PosFavoriGrid.vue'
import PosIadeDegisimDialog from '../components/PosIadeDegisimDialog.vue'
import PosVardiyaRozet from '../components/PosVardiyaRozet.vue'
import PosVardiyaPanel from '../components/PosVardiyaPanel.vue'
import { usePosVardiya } from '../composables/usePosVardiya.js'
import { useCariOnerileri, cariHesapCoz } from '../composables/useCariOnerileri.js'
import { faturaAPI, cariHesapAPI, degisimKrediAPI, stokAPI, sirketAPI, teslimatAPI } from '../api/index.js'
import { useOfflineSatisKuyrugu } from '../composables/useOfflineSatisKuyrugu.js'
import { idempotencyAnahtari } from '../api/idempotency.js'
import { useKisayollar } from '../composables/useKisayollar.js'
import { usePosTercih } from '../composables/usePosTercih.js'
import { usePosKisayollar } from '../composables/usePosKisayollar.js'
import { komutCoz, KOMUT_TIP } from '../composables/usePosKomut.js'
import { usePosKomutOnerileri } from '../composables/usePosKomutOnerileri.js'
import { usePosSepetParklari } from '../composables/usePosSepetParklari.js'
import { usePosFavoriler } from '../composables/usePosFavoriler.js'
import {
  bellekDeposu,
  indexedDbDeposu,
  indexedDbVarMi,
  POS_PARK_MAGAZA,
  POS_FAVORI_MAGAZA
} from '../composables/posDeposu.js'
import { usePosKatalog } from '../composables/usePosKatalog.js'
import { usePosSepet } from '../composables/usePosSepet.js'
import { usePosOdeme } from '../composables/usePosOdeme.js'
import { usePosKampanya } from '../composables/usePosKampanya.js'
import { usePosSatisGecmisi } from '../composables/usePosSatisGecmisi.js'
import { formatCurrency, formatDateTime, getLocalDateString } from '../utils/format.js'
import { gridKolonSayisi } from '../utils/gridKolon.js'
import { escPosFisiUret, escPosYazdir } from '../utils/escpos.js'
import { fisPenceresiAcVeYazdir } from '../utils/fisYazdir.js'
import { satisPayloadUret } from '../utils/satisPayload.js'
import { krediLimitiHatasiMi, hataMesaji } from '../utils/hataKodu.js'
import { posFisHtml } from '../utils/posFis.js'
import { teraziSepetParametreleri } from '../utils/posTerazi.js'
import { useRoute, useRouter } from 'vue-router'
import { useConfirm } from 'primevue/useconfirm'

const toast = useToast()
const toastBildirim = useToastBildirim()
const authStore = useAuthStore()
const subeStore = useSubeStore()
const stokStore = useStokStore()
const offlineKuyruk = useOfflineSatisKuyrugu({
  baglam: () => ({
    sirketId: authStore.sirketId ?? null,
    subeId: subeStore.aktifSubeId ?? null,
    kullaniciId: authStore.kullanici?.id ?? null
  })
})
// `online` olayi hem App.vue hem bu ekran tarafindan dinleniyor; ayni sekme
// iki kez senkronlamasin (mukerrer istek trafigi). Anahtar sabit oldugu icin
// sunucuda mukerrer fatura olusmaz, ama gereksiz ikinci POST atilir.
const kuyrukSenkronizeEdiliyor = ref(false)
const { t } = useI18n()
const route = useRoute()
const router = useRouter()
const confirm = useConfirm()

// Değişim akışı: İadeler ekranından "Yeni Satışa Geç" ile gelindiğinde gösterilir.
const degisimIadeId = ref(null)
const { sirketLogosu } = useMarka()

const offlineKuyruguSenkronizeEt = async () => {
  if (kuyrukSenkronizeEdiliyor.value) return
  kuyrukSenkronizeEdiliyor.value = true
  try {
    const gonderilen = await offlineKuyruk.senkronizeEt(
      (s, anahtar) => faturaAPI.create(s, anahtar),
      (meta, yanit) => teslimatKaydiniOlustur(yanit?.data?.id, meta)
    )
    if (gonderilen > 0) {
      toast.add({ severity: 'success', summary: t('hizliSatis.senkronizeEdildi'), detail: t('hizliSatis.satisGonderildi', { n: gonderilen }), life: 3000 })
    }
  } catch {
    /* empty */
  } finally {
    kuyrukSenkronizeEdiliyor.value = false
  }
}

useKisayollar({
  kaydet: () => {
    if (overlayAcik.value && !odemeOverlayAcik.value) return
    if (odemeOverlayAcik.value) return satisiTamamla()
    return odemeAc()
  },
  iptal: () => {
    if (yeniMusteriDialog.value) yeniMusteriDialog.value = false
    else if (scannerAcik.value) scannerAcik.value = false
    else if (satisOzetDialog.value) satisOzetDialog.value = false
    else if (yoneticiOnayDialog.value) yoneticiOnayDialog.value = false
    else if (odemeOverlayAcik.value) odemeOverlayAcik.value = false
    else if (sepetDrawerAcik.value) sepetDrawerAcik.value = false
    else if (adetPopoverUrun.value) adetPopoverKapat()
    else if (urunIzgaraOdak.value) urunIzgaradanCik()
  },
  yazdir: () => fisiYazdir(),
  // `?` POS'ta yerel kisayol seridini acar (global KisayolRehberi degil).
  ipucu: () => ipucuToggle(),
  // POS `n/k/h/t/p/g` harflerini kullaniyor; `g`+harf gezinmesi bu harfleri
  // yutuyordu ve POS'tan cikis kisayolu (`g h`) sessizce oldu.
  gezinmeKapat: true
})

// `girdideMi` artik `usePosKisayollar` icinde (yazarken koruma kuralinin parcası).
const odakla = (r) => {
  r.value?.$el?.focus?.() || r.value?.focus?.()
}

// F7: bugunku satislar diyalogunu acar (yalnizca okunur; POS'tan cikmaz).
const bugunkuSatislariAc = () => {
  bugunkuDialog.value = true
}

// F8: fis onizlemesini acar ve YAZDIR. Fis onizlemesi kapaliysa once acilir;
// `fisiYazdir` sepet bosken geri doner (satistan sonra fiyenin yeniden
// yazdirilmasi bu yoldan yapilir, `sonSatis` uzerinden).
const fisOnizlemeToggle = () => {
  if (!fisAcik.value) {
    fisAcik.value = true
    nextTick(() => {
      const kok = fisDetayRef.value?.$el || fisDetayRef.value
      kok?.querySelector?.('.fis-detay-ozet')?.scrollIntoView?.({ block: 'nearest' })
      // `<details>` acilmasi icin bir sonraki tick gerekiyor.
      nextTick(() => {
        const d = kok?.querySelector?.('details.fis-detay')
        if (d) d.open = true
      })
    })
  }
  if (sonSatis.value || sepet.value.length) {
    const fisNoYaz = sonSatis.value?.faturaNumarasi || null
    const fisModu = satisOzet.value?.fisModu ?? null
    setTimeout(() => fisiYazdir(fisNoYaz, fisModu), 60)
  }
}

// P: fis modunu (fiyatli / fiyatsiz) tek tusla degistirir.
const fisDegiskeniniDegistir = () => {
  fisFiyatliGecici.value = !fisFiyatliGecici.value
}

const odaklaAktifAdet = () => {
  const kok = sepetListeRef.value?.$el || sepetListeRef.value
  const el = kok?.querySelector?.('.sepet-item.aktif-satir .adet-girdi')
  el?.focus?.()
  el?.select?.()
}

// POS tercihleri (gorunurluk, buyuk yazi, onay adimi, fis ayarlari).
// Once bu view'da 14 `localStorage` anahtari ve DORT farkli kalicilik yontemi
// vardi: bazi `watch` ile, bazilari yalniz `@change` aninda, bazilari dogrudan
// `setItem` ile, bir kismi hic yazilmiyordu. Artik hepsi `usePosTercih`
// icinde; okuma/yazma/varsayilan tek yerde, degisikligin aninda kalicilik
// garantili. Bkz. composables/usePosTercih.js.
const {
  ipucuAcik,
  buyukYazi,
  onayIste,
  otomatikYazdir,
  musteriAcik,
  sepetAcik,
  teslimatAcik,
  fisAcik,
  detayAcik,
  kartModu,
  fisFiyatli,
  fisAltNotu,
  fisGenislik,
  // Son kullanilan odeme yontemi/kasa/banka/POS tercihleri (kalici).
  odemeYontemi: odemeYontemiTercih,
  seciliKasa: seciliKasaTercih,
  seciliBanka: seciliBankaTercih,
  seciliPos: seciliPosTercih,
  degistir: tercihDegistir,
  ipucuKapat,
  sunucuAyarlariniUygula
} = usePosTercih({ t })

// Odeme sag panelde yigilmak yerine odakli bir katmanda (overlay) acilir.
const odemeOverlayAcik = ref(false)
// Odeme oncesi onizleme/onay hazirligi surerken cift tiklama ikinci katman acmasin.
const odemeHazirlaniyor = ref(false)
// Yonetici onayi (manuel indirim esigi) — sifre/token kalici depoya yazilmaz.
const yoneticiOnayDialog = ref(false)
const yoneticiOnayHatasi = ref('')
const yoneticiOnayYukleniyor = ref(false)
let yoneticiOnayBekleyen = null

// Tablet/telefon: sepet sagda yer kaplamak yerine cekmece (drawer) olarak acilir.
const sepetDrawerAcik = ref(false)
// CSS esigi ile ayni (<=1280px). Kapali cekmece DOM'da kalir; `inert` +
// `aria-hidden` olmadan gorunmeyen sepet kontrollerine Tab ile girilebiliyor,
// ekran okuyucu da fiyat/adet alanlarini okuyordu.
// Ilk render'dan once belirlenir: mobilde once masaustu yerlesimi cizilip
// sonra cekmece moduna gecmek urun alanini kaydiriyordu (CLS).
const darEkran = ref(
  typeof window !== 'undefined' && typeof window.matchMedia === 'function'
    ? window.matchMedia('(max-width: 1280px)').matches
    : false
)
let darEkranMq = null
const darEkranDegisti = (e) => {
  darEkran.value = e.matches
  // Masaustune gecilirse cekmece durumu anlamsiz kalmasin.
  if (!e.matches) sepetDrawerAcik.value = false
}
onMounted(() => {
  darEkranMq = window.matchMedia('(max-width: 1280px)')
  darEkran.value = darEkranMq.matches
  darEkranMq.addEventListener?.('change', darEkranDegisti)
})
onUnmounted(() => {
  darEkranMq?.removeEventListener?.('change', darEkranDegisti)
  darEkranMq = null
  if (typeof document !== 'undefined' && document.body) {
    document.body.classList.remove('pos-fis-yazdirma')
  }
})

// FAZ E: coklu sepet (park/askiya al). Birden fazla sepet paralel tutulabilir;
// kasiyer bir musteriye gecici ara verip digerine bakabilir.
// v1.49: parklar IndexedDB'de kalicidir (sayfa yenilenince kaybolmaz).
const parkDeposu = indexedDbVarMi()
  ? indexedDbDeposu(POS_PARK_MAGAZA, { keyPath: 'id' })
  : bellekDeposu()
const {
  parklar: sepetParklari,
  parkEt: sepetiParkEtKaydet,
  parkDegistir: sepetParkDegistir,
  doluMu: parklarDolu,
  yukle: sepetParklariYukle
} = usePosSepetParklari({ maks: 5, depo: parkDeposu })
sepetParklariYukle()

// Favori urun tuslari (Alt+1..9) - kalici (IndexedDB).
const favoriDeposu = indexedDbVarMi()
  ? indexedDbDeposu(POS_FAVORI_MAGAZA, { keyPath: 'id' })
  : bellekDeposu()
const {
  favoriler: favoriUrunler,
  yukle: favoriYukle,
  favoriMi,
  degistir: favoriDegistir,
  cikar: favoriCikar
} = usePosFavoriler({ depo: favoriDeposu })
favoriYukle()

const favoriSepeteEkle = async (favori) => {
  if (!favori?.id) return
  const bulunan =
    (katalogUrunleri.value || []).find((u) => u.id === favori.id) ||
    (gorunenUrunler.value || []).find((u) => u.id === favori.id)
  if (bulunan) {
    await sepeteEkle(bulunan)
    return
  }
  try {
    const r = await stokAPI.getById(favori.id)
    const urun = r?.data || r
    if (urun?.id) await sepeteEkle(urun)
  } catch {
    toastBildirim.uyari(t('hizliSatis.stokBulunamadi', { ad: favori.ad }))
  }
}

/** Alt+1..9 kisayolu: ilgili siradaki favori urunu sepete ekler. */
const favoriKisayolu = (sira) => {
  const favori = favoriUrunler.value[sira - 1]
  if (!favori) return
  favoriSepeteEkle(favori)
}

// POS ici iade / degisim (F7 gunluk satis listesindeki iade dugmesi).
const iadeDialogAcik = ref(false)
const iadeSatisi = ref(null)
const iadeDegisimAc = (satis) => {
  if (!satis?.id) return
  bugunkuDialog.value = false
  iadeSatisi.value = satis
  iadeDialogAcik.value = true
}
const iadeDegisimTamamlandi = async (sonuc) => {
  odemeOverlayAcik.value = false
  if (sonuc?.tur === 'DEGISIM') {
    toastBildirim.basarili(t('hizliSatis.degisimOlusturuldu', { tutar: formatCurrency(sonuc.tutar) }))
    // Degisim kredisi musteriye tanimlanir; cari seciliyse POS otomatik uygular.
    const cariId = iadeSatisi.value?.cariHesapId
    if (cariId) {
      try {
        const r = await cariHesapAPI.getById(cariId)
        const c = r?.data || r
        if (c?.id) {
          seciliMusteri.value = c
          musteriModu.value = 'musteri'
          degisimIadeId.value = sonuc.iade?.id ?? null
          await degisimKredisiYukle()
        }
      } catch {
        /* musteri cozulemedi; kullanici elle secebilir */
      }
    }
  } else {
    toastBildirim.basarili(t('hizliSatis.iadeOlusturuldu', { tutar: formatCurrency(sonuc?.tutar || 0) }))
  }
  await gunlukSatislariYukle()
  await katalogYukle()
}

/** Park edilen sepet icin kisa baslik (musteri adi ya da "Perakende"). */
const sepetParkBasligi = () =>
  seciliMusteri.value?.ad || (anlikMusteri.value ? t('hizliSatis.perakende') : '')

/** Aktif sepeti park edip sepeti/musteriyi temizler (yeni satisa hazir). */
const sepetiParkEt = () => {
  if (sepet.value.length === 0) {
    toastBildirim.uyari(t('hizliSatis.parkBosSepet'))
    return
  }
  const kayit = sepetiParkEtKaydet({
    baslik: sepetParkBasligi(),
    sepet: sepet.value,
    musteri: seciliMusteri.value
  })
  if (!kayit) {
    toastBildirim.uyari(t('hizliSatis.parkLimitiDoldu'))
    return
  }
  sepetiTemizle()
  musteriTemizle()
  toastBildirim.basarili(t('hizliSatis.parkEdildi'))
}

/**
 * Parklanan sepeti geri yukler.
 *
 * Aktif sepet doluysa uyarisiz EZILMEZ: once mevcut sepet (basligi ve
 * musterisiyle) park edilir, sonra hedef parktaki sepet geri yuklenir.
 * Park listesi limiti doluyken de calisir cunku hedef kayit `parkDegistir`
 * icinde once listeden cikarilip bir slot acilir; park etme basarisiz olursa
 * hedef geri konur ve aktif sepet oldugu gibi kalir.
 */
const sepetParkDevam = (id) => {
  const aktifDolu = sepet.value.length > 0
  const sonuc = sepetParkDegistir({
    id,
    baslik: aktifDolu ? sepetParkBasligi() : '',
    sepet: sepet.value,
    musteri: aktifDolu ? seciliMusteri.value : null
  })
  if (sonuc.durum === 'yok') return
  if (sonuc.durum === 'hata') {
    toastBildirim.uyari(t('hizliSatis.parkLimitiDoldu'))
    return
  }
  const kayit = sonuc.kayit
  sepet.value = uidTamamla(kayit.sepet || [])
  const yeniMusteri = kayit.musteri || null
  seciliMusteri.value = yeniMusteri
  musteriModu.value = yeniMusteri ? 'musteri' : 'perakende'
  if (sonuc.durum === 'degistirildi') {
    toastBildirim.basarili(t('hizliSatis.parkDegistirildi'))
  } else {
    toastBildirim.basarili(t('hizliSatis.parkGeriAlindi'))
  }
}

/** FAZ G: urun karti modu (vitrin <-> yogun). Tercih olarak kalicidir. */
const kartModuDegistir = () => {
  kartModu.value = kartModu.value === 'yogun' ? 'vitrin' : 'yogun'
}

const ipucuToggle = () => tercihDegistir('ipucuAcik')

// Bugunku satislar: sag sutunda yer kaplamasin diye dialog'da gosterilir.
const bugunkuDialog = ref(false)
// Fis onizleme `<details>` blogu (F8 ile acilip yazdirilir).
const fisDetayRef = ref(null)
// Ctrl+P fis onizleme acikken yalnizca fisi bassin; govde sinifi print
// kurallarini sadece bu ekrana baglar (route prefetch'i tum uygulamaya
// yayilacagi icin unscoped `body *` kurali diger ekranlari bosaltiyordu).
const fisDetayAcikDegisti = (acik) => {
  if (typeof document === 'undefined' || !document.body) return
  document.body.classList.toggle('pos-fis-yazdirma', !!acik)
}

// Panel basliklarindaki katlanir oklar. Once her biri `setItem` cagrisiyordu;
// artik `usePosTercih` icindeki `watch` kaliciligi otomatik yapiyor.
const sepetAcikDegistir = () => tercihDegistir('sepetAcik')
const detayAclicDegistir = () => tercihDegistir('detayAcik')

const onayDialog = ref(false)
const onayBekleyenSatis = ref(false)

// Çevrimdışı kuyruğa YAZILAMAYAN satış: sepet korunur, bloklayıcı hata gösterilir.
// (Kota dolu / gizli mod: satış ne sunucuda ne kuyrukta; sessiz kayıp önlenir.)
const kuyrukHatasiDialog = ref(false)
const bekleyenKuyrukKaydi = ref(null)

const kuyrukHatasiAc = (satis, anahtar) => {
  bekleyenKuyrukKaydi.value = { satis, anahtar }
  kuyrukHatasiDialog.value = true
}

const kuyrukHatasiKapat = () => {
  kuyrukHatasiDialog.value = false
  bekleyenKuyrukKaydi.value = null
}

const kuyrukHatasiTekrarDene = async () => {
  const kayit = bekleyenKuyrukKaydi.value
  if (!kayit) {
    kuyrukHatasiDialog.value = false
    return
  }
  try {
    await offlineKuyruk.ekle(kayit.satis, teslimatMetaUret(), kayit.anahtar)
  } catch {
    return // hâlâ yazılamıyor; diyalog açık kalır, sepet korunur
  }
  kuyrukHatasiDialog.value = false
  bekleyenKuyrukKaydi.value = null
  toast.add({
    severity: 'warn',
    summary: t('hizliSatis.cevrimdisiKuyruk'),
    detail: t('hizliSatis.baglantiGelince'),
    life: 4000
  })
  try {
    fisiYazdir()
  } catch {
    /* empty */
  }
  sepetiTemizle()
}

onMounted(() => {
  window.addEventListener('online', offlineKuyruguSenkronizeEt)
  offlineKuyruk.yenile()
  if (navigator.onLine) offlineKuyruguSenkronizeEt()
})

onUnmounted(() => {
  window.removeEventListener('online', offlineKuyruguSenkronizeEt)
  kampanyaMotoru.value?.durdur?.()
})


const sirketAdi = computed(() => authStore.sirketAdi || '')

// REDTEAM/Faz3: `siralama` ve filtre ref'leri (`filtreKategori`,
// `filtreMarka`, `filtreStokGrubu`, `sadeceStokta`) artik `usePosKatalog`
// icinden geliyor; `gosterilenAdet` yerini "daha fazla" sayfa butonuna birakildi.
const globalBarkod = ref('')
const scannerAcik = ref(false)
// Araç çubuğu popover'ları (filtreler + tercihler)
const filtrePopover = ref(null)
const tercihPopover = ref(null)
const barkodInputRef = ref(null)
const musteriPaneliRef = ref(null)
const sepetListeRef = ref(null)
// `ipucuAcik` yukarida `usePosTercih` icinden geldi.
const hizliUrunDialog = ref(false)
const hizliUrun = ref({ barkod: '', ad: '', fiyat: 0, miktar: 1 })
const hizliUrunKaydediliyor = ref(false)

// POS musteri secici sunucu aramali. Once 50 kayitlik onbellek istemci
// tarafindan filtreleniyordu; kasa basinda 50'den fazla cari olan isletmede
// musterinin bulunmamasi kullaniciyi "yeni cari" yoluna zorluyordu.
const { oneriler: musteriOnerileri, ara: musteriAra, hemenAra: musteriOnerileriYukle } = useCariOnerileri()

const globalBarkodEkle = () => {
  const ham = globalBarkod.value.trim()
  if (!ham) return
  // FAZ C: Tek kutudan komut destegi (usePosKomut). Ayri barkod/musteri kutulari
  // arasinda odak ziplamasini azaltir.
  //   "1234"    -> urun/barkod ara, 1 adet
  //   "3*1234"  -> 1234 urununden 3 adet
  //   "@ali"    -> musteri modu + musteri ara
  const komut = komutCoz(ham)
  if (komut.tip === KOMUT_TIP.MUSTERI) {
    musteriModu.value = 'musteri'
    musteriGiris.value = komut.metin
    // Musteri panelinin arama akisini tetikle (onerileri doldurur).
    musteriAra(komut.metin)
  } else if (komut.tip === KOMUT_TIP.URUN) {
    barkodTarandi(komut.metin, komut.miktar || 1)
  }
  globalBarkod.value = ''
  // Odak tekrar bu inputa gelsin ki USB tarayıcı kesintisiz okusun
  barkodInputRef.value?.$el?.focus?.() || barkodInputRef.value?.focus?.()
}

// --- Tek komut kutusu (barkod + urun arama + @musteri + N* miktar) ---
// Urun aramasinda yalnizca alttaki katalog izgarasi filtrelenir
// (`katalogAramaGuncelle`); ust oneri listesi YALNIZ `@musteri` modunda
// gosterilir. Enter `komutCoz` uygular.
const komutIkonu = computed(() => {
  const t = globalBarkod.value.trim()
  if (t.startsWith('@')) return 'pi-user'
  if (/^\d/.test(t)) return 'pi-barcode'
  return 'pi-search'
})
const komutOnerileri = computed(() => {
  const t = globalBarkod.value.trim()
  return t.startsWith('@') ? musteriOnerileri.value : []
})
// Oneri listesi klavyeyle gezilebilir: ArrowDown/ArrowUp aktif oneriyi
// degistirir, Enter aktif oneriyi secer, Escape kapatir. Liste bosken veya
// aktif oneri yokken Enter eski davranisi (komutCoz) korur.
const {
  acik: komutOnerileriAcik,
  aktifIndeks: komutAktifIndeks,
  gorunur: komutOnerileriGorunur,
  aktifOneri: komutAktifOneri,
  listeId: komutListeId,
  oneriDomId: komutOneriDomId,
  kapat: komutKapat,
  gezin: komutGezin,
  enter: komutEnter,
  hover: komutOneriHover
} = usePosKomutOnerileri({
  oneriler: komutOnerileri,
  sec: (o) => komutSec(o),
  calistir: () => globalBarkodEkle()
})
const komutOdak = () => {
  if (globalBarkod.value.trim().startsWith('@')) {
    komutOnerileriAcik.value = true
    komutAktifIndeks.value = 0
  }
}
const komutAraGecikmeli = () => {
  const q = globalBarkod.value.trim()
  if (q.startsWith('@')) {
    komutOnerileriAcik.value = true
    komutAktifIndeks.value = 0
    musteriAra(q.slice(1))
  } else {
    // Tek filtreleme kaynagi: alttaki urun izgarasi sunucudan filtrelenir.
    komutOnerileriAcik.value = false
    katalogAramaGuncelle(q)
  }
}
const komutBlur = () => {
  setTimeout(() => {
    komutOnerileriAcik.value = false
  }, 150)
}
/**
 * Komut kutusu temizligi.
 *
 * NEDEN: Barkod okutuldugunda/kalem eklendiginde arama sonuclari ve
 * `katalogArama` DOLU kaliyordu. Izgara bir sonraki urune kadar eski aramayla
 * filtrelenmis saniyordu. Basarili eklemeden sonra arama durumu sifirlanir;
 * urun izgarasi tam listeye doner ve kasier bir sonraki okutmaya temiz
 * ekrandan devam eder.
 */
const komutTemizle = () => {
  katalogArama.value = ''
  komutOnerileriAcik.value = false
  komutAktifIndeks.value = 0
}
/** Kutudaki X: hem metni hem izgara filtresini temizler. */
const komutKutuyuTemizle = () => {
  globalBarkod.value = ''
  komutTemizle()
}
// Oneri listesi yalniz musteri onerilerinden olusur.
const komutSec = (o) => {
  komutOnerileriAcik.value = false
  komutAktifIndeks.value = 0
  // Oneri secimi (klavye Enter veya fare) musteri moduna gecirmeli; aksi
  // halde seciliMusteri dolar ama panel perakende kalir ve chip gorunmez.
  musteriModu.value = 'musteri'
  musteriSec({ value: o })
  globalBarkod.value = ''
}

// Terazi barkodu (EAN-13, gomulu fiyat/agirlik): backend `barkod-cozumle`
// yanitindaki `terazi`, `miktar`, `birimFiyat` sepete enjekte edilir.
// Parametre uretimi `utils/posTerazi.js` icinde (saf, test edilebilir).
const teraziSepeteEkle = async (cozum, adet = 1) => {
  const parametre = teraziSepetParametreleri(cozum, adet, t)
  if (!parametre) return false
  await sepeteEkle(parametre.urun, parametre.adet, parametre.secenekler)
  return true
}

const barkodTarandi = async (barkod, adet = 1) => {
  if (!barkod) return
  // REDTEAM/Faz5: basarili ekleme toast'i KALDIRILDI. Hizli bir kasada 5-6
  // kalem eklenince 5-6 bildirim ust uste diziliyor ve `position="top-right"`
  // oldugu icin TUM SAG PANELI (sepet dahil) ortuyordu; kullanicinin hangi
  // kalemi ekledigini gormesi engelleniyordu.
  //
  // Geri bildirim zaten GORSEL: satir aninda belirip pulse animasyonu oynuyor
  // (`vurguluId` -> `.sepet-item.yeni-satir`) ve urun kartinda adet rozeti
  // guncelleniyor. Hata/uyari bildirimleri (stok yok, barkod bulunamadi)
  // KORUNDU.
  //
  // Etiketlerde barkod alani bos urunlerde stok kodu kodlanir; arama her ikisini
  // ve seri numarasini kapsar.
  const eslesir = (s) => s.barkod === barkod || s.seriNo === barkod || s.stokKodu === barkod
  // Barkod/stok kodu benzeri: bosluksuz, en az bir rakam iceren kisa kod.
  // "vida", "vida 5x40" gibi metinler AD ARAMASIDIR; bunlarda urun yok diye
  // "yeni urun" dialogu acmak yanlisti (kullanici yalnizca arama yapiyordu).
  const kodBenzeri = !/\s/.test(barkod) && /\d/.test(barkod) && barkod.length <= 32
  const adAramasi = !kodBenzeri
  // FAZ D: ONCE yuklu POS katalogunda ara (ekrandaki/elde olan urun icin sunucu
  // turu YOK -> barkod aninda sepete duser). Bulunamazsa eski global store,
  // en son sunucu aramasi.
  let urun = katalogUrunleri.value.find(eslesir) || stokStore.stoklar.find(eslesir)
  if (urun) {
    sepeteEkle(urun, adet)
    komutTemizle()
    return
  }

  // Ad aramasinda ilk uygun sonuc alttaki filtrelenmis izgaranin ilk kartidir.
  // Izgara aramasi henuz guncellenmediyse (debounce) sunucu aramasina dusulur.
  if (adAramasi) {
    const aramaGuncel =
      !katalogYukleniyor.value &&
      katalogArama.value.trim().toLowerCase() === barkod.toLowerCase()
    const ilkIzgara = aramaGuncel ? gorunenUrunler.value[0] : null
    if (ilkIzgara) {
      if (stokYokMu(ilkIzgara)) toastBildirim.uyari(t('hizliSatis.stokYokUyari', { ad: ilkIzgara.ad }))
      else sepeteEkle(ilkIzgara, adet)
      komutTemizle()
      return
    }
  }

  // Yerel katalogda yok: kod-benzeri girdide once sunucu barkod cozumleme
  // (ek barkod + terazi). 404/hata olursa asagidaki eski akis aynen calisir.
  if (kodBenzeri) {
    try {
      const r = await stokAPI.barkodCozumle(barkod)
      const cozum = r?.data
      if (cozum?.stok) {
        if (cozum.terazi) await teraziSepeteEkle(cozum, adet)
        else sepeteEkle(cozum.stok, adet)
        komutTemizle()
        return
      }
    } catch {
      /* barkod cozumlenemedi: eski arama / ad aramasi / yeni urun akisina dus */
    }
  }

  // Sunucuda ara (büyük envanterde tümü yüklenmemiş olabilir)
  try {
    const r = await stokAPI.ara(barkod)
    const liste = r.data || []
    const bulunan = liste.find(eslesir)
    if (bulunan) {
      sepeteEkle(bulunan, adet)
      komutTemizle()
      return
    }
    // Ad aramasinda kullanici zaten izgaradan secim yapmis gibi davranilir:
    // ILK sonuc sepete eklenir. Boylece "vida" yazip Enter'a basan kasiyer
    // urunu alir; bos "yeni urun" formuyla karsilasmaz.
    if (adAramasi) {
      const ilk = liste[0]
      if (ilk) {
        if (stokYokMu(ilk)) toastBildirim.uyari(t('hizliSatis.stokYokUyari', { ad: ilk.ad }))
        else sepeteEkle(ilk, adet)
        komutTemizle()
        return
      }
    }
  } catch {
    /* sunucu araması başarısız olabilir */
  }
  if (adAramasi) {
    // Ad aramasinda sonuc yok: yeni urun formu ACILMAZ, yalnizca bilgi verilir.
    toast.add({ severity: 'warn', summary: t('hizliSatis.bulunamadi'), detail: t('hizliSatis.urunAdiBulunamadi', { metin: barkod }), life: 3000 })
    return
  }
  toast.add({ severity: 'warn', summary: t('hizliSatis.bulunamadi'), detail: t('hizliSatis.barkodluUrunBulunamadi', { barkod }), life: 3000 })
  hizliUrun.value = { barkod, ad: '', fiyat: 0, miktar: 1 }
  hizliUrunDialog.value = true
}

// REDTEAM/Faz3: `siralama`, `filtreKategori` / `filtreMarka` /
// `filtreStokGrubu` / `sadeceStokta` artik `usePosKatalog` icinden geliyor.
// `tumKategorilerGoster` (çip listesinin tamamını açma) sunucu tarafi bir sey
// olmadigi icin burada kaliyor.
const tumKategorilerGoster = ref(false)

// REDTEAM/Faz3: filtre ref'leri ve "filtreleri temizle" `usePosKatalog`
// icine tasindi. `tumKategorilerGoster` (çip listesinin tamamını açma)
// sunucu tarafi bir sey olmadigi icin burada kaliyor.

const seciliMusteri = ref(null)
// Son kullanilan 5 musteri (localStorage) musteri panelinde cipler olarak sunulur.
const SON_MUSTERI_ANAHTAR = 'raspel_erp_son_musteriler'
const sonMusterileriOku = () => {
  try {
    const ham = JSON.parse(localStorage.getItem(SON_MUSTERI_ANAHTAR) || '[]')
    return Array.isArray(ham)
      ? ham.filter((m) => m && m.id != null && m.ad).slice(0, 5)
      : []
  } catch {
    return []
  }
}
const sonMusteriler = ref(sonMusterileriOku())
const sonMusteriKaydet = (musteri) => {
  if (!musteri?.id) return
  const kayit = { id: musteri.id, ad: musteri.ad || musteri.unvan || '' }
  if (!kayit.ad) return
  const liste = [kayit, ...sonMusteriler.value.filter((m) => m.id !== kayit.id)].slice(0, 5)
  sonMusteriler.value = liste
  try {
    localStorage.setItem(SON_MUSTERI_ANAHTAR, JSON.stringify(liste))
  } catch {
    /* depolama kapaliysa oturum boyunca bellekte kalir */
  }
}
watch(
  seciliMusteri,
  (m) => {
    if (m?.id) sonMusteriKaydet(m)
  },
  { deep: false }
)
const acikDegisimKredisi = ref(null)
const musteriGiris = ref('')
const seciliSofor = ref(null)
const soforler = ref([])
const soforlerYukleniyor = ref(false)
const teslimatAdresi = ref('')
const teslimDurumu = ref('BEKLIYOR')
const teslimNotu = ref('')
const musteriModu = ref('perakende')
const cariTurSecenekleri = computed(() => [
  { label: t('cariTur.musteri'), value: 'Musteri' },
  { label: t('cariTur.tedarikci'), value: 'Tedarikci' },
  { label: t('cariTur.herIkisi'), value: 'Her Ikisi' }
])
const musteriModlari = computed(() => [
  { label: t('hizliSatis.perakende'), value: 'perakende', icon: 'pi pi-shopping-cart' },
  { label: t('hizliSatis.musteri'), value: 'musteri', icon: 'pi pi-users' }
])
const anlikMusteri = computed(() => musteriModu.value === 'perakende')

watch(musteriModu, (mod) => {
  if (mod === 'perakende') {
    seciliMusteri.value = null
    musteriGiris.value = ''
  }
})
const paraBirimiSecenekleri = [
  { label: 'TRY (₺)', value: 'TRY' },
  { label: 'USD ($)', value: 'USD' },
  { label: 'EUR (€)', value: 'EUR' },
  { label: 'GBP (£)', value: 'GBP' }
]
const bosYeniMusteri = () => ({
  ad: '',
  telefon: '',
  email: '',
  adres: '',
  vergiNumarasi: '',
  vergiDairesi: '',
  tur: 'Musteri',
  yetkiliKisi: '',
  yetkiliTelefon: '',
  il: '',
  ilce: '',
  iban: '',
  paraBirimi: 'TRY',
  krediLimiti: null,
  odemeVadesi: 0,
  etiketler: '',
  notlar: '',
  mersisNo: '',
  ticaretSicilNo: '',
  webSitesi: '',
  kepAdresi: '',
  eFaturaMukellefi: false,
  eArsivMukellefi: false
})
const yeniMusteriDialog = ref(false)
const yeniMusteri = ref(bosYeniMusteri())
const yeniMusteriHatalari = ref({})
const yeniMusteriDetayAcik = ref(false)
const musteriKaydediliyor = ref(false)
const yeniMusteriHataTemizle = (alan) => {
  if (!yeniMusteriHatalari.value[alan]) return
  const yeni = { ...yeniMusteriHatalari.value }
  delete yeni[alan]
  yeniMusteriHatalari.value = yeni
}
watch(yeniMusteriDialog, (acik) => {
  if (!acik) {
    yeniMusteriDetayAcik.value = false
    yeniMusteriHatalari.value = {}
  }
})

const kaydediliyor = ref(false)
const fisNo = ref('')
// Son satisin fis anlik goruntusu: sepet temizlendikten sonra da yeniden yazdirilabilir.
const sonSepet = ref([])
const sonFisOzet = ref(null)
// `fisFiyatli` / `fisAltNotu` / `fisGenislik` artik `usePosTercih` icinde
// tanimli; kalici yazim onun `watch`'i ile otomatik.
// Fiş fiyatlı/fiyatsız seçimi satış başına geçicidir; satış tamamlanınca sunucu ayarına döner.
const fisFiyatliGecici = ref(fisFiyatli.value)

// Sekmeler arası canlı senkron: Ayarlar'da değişince POS'a anında yansır
const dinleyici = (e) => {
  if (e.key === 'raspel_fis_fiyatli' && e.newValue !== null) {
    fisFiyatli.value = e.newValue !== 'false'
    // Kullanıcı bu satış için farklı bir mod seçmediyse varsayılan güncellenir.
    if (fisFiyatliGecici.value === !fisFiyatli.value) fisFiyatliGecici.value = fisFiyatli.value
  } else if (e.key === 'raspel_fis_notu' && e.newValue !== null) {
    fisAltNotu.value = e.newValue
  } else if (e.key === 'raspel_fis_genislik' && e.newValue !== null) {
    fisGenislik.value = e.newValue
  }
}
onMounted(() => window.addEventListener('storage', dinleyici))
onUnmounted(() => window.removeEventListener('storage', dinleyici))

// REDTEAM/Faz7: indirim / odeme yontemi / taksit / kasa-banka-POS secimleri ve
// bunlardan turetilen tutarlar `usePosOdeme` icinde toplandi. Satis SONUCU ve
// gunluk satis gecmisi `usePosSatisGecmisi` icinde; satisi OLUSTURAN
// orkestrasyon (satisiTamamla*) burada kalir (bkz. asagidaki aciklama).

// REDTEAM/Faz3: `benzersizDegerler` KALDIRILDI. Filtre secenekleri artik
// `gruplama-dagilimi` ucundan TUM katalogdan gelir ve gercek urun sayisiyla
// etiketlenir (`kategoriDagilimi` vb.). Once yalnizca yuklenen sayfadan
// turetiyordu; sayilar yanlitti ve 200. urunden sonraki gruplara ulasmak
// mumkun degildi.
const kategoriler = computed(() =>
  kategoriDagilimi.value.map((k) => k.deger).filter(Boolean)
)
const markalar = computed(() =>
  markaDagilimi.value.map((k) => k.deger).filter(Boolean)
)
const stokGruplari = computed(() =>
  stokGrubuDagilimi.value.map((k) => k.deger).filter(Boolean)
)
const cokSatanlar = ref([])
/** "Cok satanlar" ucu bir kez cevap verdiginde true (CLS: yer ayirma). */
const cokSatanlarYuklendi = ref(false)

// Ürün başına çoklu fiyat listesi (stok fiyatları endpoint'inden)
const urunFiyatlari = ref({})
// Cariye özel fiyatlar (stokId -> fiyat)
const cariOzelFiyatlar = ref({})

// Müşterinin ürüne özel fiyatını döndürür
const cariFiyati = (urunId) => cariOzelFiyatlar.value[urunId] || null

// Görünen ürünlerin fiyat listelerini topluca çeker. İstekler sıraya alınır:
// aynı anda tetiklenen "çok satanlar" + görünen ürünler çağrıları aynı id'ler
// için iki kez `stoklar/fiyatlar?ids=...` isteği atmaz.
let fiyatTopluIstek = Promise.resolve()
const urunFiyatlariYuklendi = (id) => Object.prototype.hasOwnProperty.call(urunFiyatlari.value, id)
const urunFiyatlariniYukle = (urunler) => {
  fiyatTopluIstek = fiyatTopluIstek.then(async () => {
    const yeni = { ...urunFiyatlari.value }
    const eksik = (urunler || []).filter((u) => u?.id != null && !urunFiyatlariYuklendi(u.id)).map((u) => u.id)
    if (!eksik.length) return
    try {
      // Ürün başına ayrı istek yerine tek toplu istek.
      const r = await stokAPI.getFiyatlarToplu(eksik)
      const harita = r.data || {}
      for (const id of eksik) {
        const liste = harita[id] || harita[String(id)] || []
        // Boş sonuç da önbelleğe yazılır; aynı id için ikinci kez istek atılmaz.
        yeni[id] = liste.map((f) => ({ ad: f.ad || f.fiyatTipi || f.tip || t('hizliSatis.fiyat'), fiyat: Number(f.fiyat) }))
      }
      urunFiyatlari.value = yeni
    } catch {
      /* fiyat listesi alınamadı */
    }
  })
  return fiyatTopluIstek
}

// Sepete ürün eklenirken çoklu fiyat listesini de getirir
const urunFiyatlariniYukleTek = async (urun) => {
  if (urunFiyatlariYuklendi(urun.id)) return urunFiyatlari.value[urun.id] || []
  try {
    const r = await stokAPI.getFiyatlar(urun.id)
    const liste = r.data || []
    const map = liste.map((f) => ({ ad: f.ad || f.fiyatTipi || 'Fiyat', fiyat: Number(f.fiyat) }))
    urunFiyatlari.value = { ...urunFiyatlari.value, [urun.id]: map }
    return map
  } catch {
    /* */
  }
  return []
}

const cokSatanlariYukle = async () => {
  try {
    const r = await stokAPI.enCokSatanlar(12)
    cokSatanlar.value = r.data || []
    urunFiyatlariniYukle(cokSatanlar.value)
  } catch {
    cokSatanlar.value = []
  } finally {
    // "Cok satanlar" blogu veri gelince eklendiginde altindaki urun izgarasi
    // ~92px asagi kayiyordu (olculen CLS 0.12). Blok, veri gelene kadar
    // iskelet ile yer ayirir; `yuklendi` bayragi iskeleti kaldirir.
    cokSatanlarYuklendi.value = true
  }
}

// Sepet kaydet / yükle
const SEPET_KEY = 'raspel_kayitli_sepet'
const kayitliSepetVar = ref(false)

const sepetKaydet = () => {
  if (!sepet.value.length) return
  try {
    localStorage.setItem(SEPET_KEY, JSON.stringify(sepet.value))
  } catch {
    // Depolama kapali/dolu: sessizce yutulursa kasiyer kaydedildigini sanir.
    toastBildirim.hata(t('hizliSatis.kaydedilemedi'))
    return
  }
  kayitliSepetVar.value = true
  toast.add({ severity: 'success', summary: t('hizliSatis.sepetKaydedildi'), detail: t('hizliSatis.sepetKaydedildiDetay'), life: 3000 })
}

const sepetYukle = () => {
  try {
    const kayit = JSON.parse(localStorage.getItem(SEPET_KEY) || '[]')
    // Bozuk/eski surum kaydi (dizi degilse) sepete yazilirsa `sepet.reduce`
    // coker ve ekran kullanilamaz hale gelir; gecersiz kaydi reddet.
    if (!Array.isArray(kayit) || kayit.some((i) => !i || typeof i !== 'object')) {
      localStorage.removeItem(SEPET_KEY)
      kayitliSepetVar.value = false
      toastBildirim.uyari(t('hizliSatis.sepetYuklenemedi'))
      return
    }
    sepet.value = uidTamamla(kayit)
    kayitliSepetVar.value = false
    localStorage.removeItem(SEPET_KEY)
    toast.add({ severity: 'info', summary: t('hizliSatis.sepetYuklendi'), detail: t('hizliSatis.sepetYuklendiDetay'), life: 3000 })
  } catch {
    /* empty */
  }
}


// `agirlikMetni` ve `teslimDurumEtiketi` artik `utils/posFis.js` icinde:
// fis gorunumunun tamami tek yerde toplandigi icin bu iki bicimlendirici de
// orada. Ekran onizlemesi de ayni metni kullandigi icin tek kaynak dogru.

// REDTEAM/Faz7: indirimTutari / genelToplam / kalanTutar / odemeDurum* ve
// bunlarin odeme durumu <-> odenen tutar senkronu `usePosOdeme` icinde.

const musteriAdi = computed(() => {
  if (anlikMusteri.value) return t('hizliSatis.anlikMusteri')
  return seciliMusteri.value?.ad || ''
})

/** Gercek cari secili mi? (perakende/anlik satista veresiye ve puan yoktur.) */
const musteriVarMi = computed(() => Boolean(seciliMusteri.value) && !anlikMusteri.value)
const musteriSadakatPuan = computed(() =>
  Math.max(0, Number(seciliMusteri.value?.sadakatPuan) || 0)
)
/** Seçili müşterinin açık değişim kredisi (POS sepetine otomatik mahsup edilir). */
const degisimKrediKalan = computed(() => {
  const k = acikDegisimKredisi.value
  if (!musteriVarMi.value || !k || k.durum !== 'ACIK') return 0
  return Math.max(0, Number(k.kalanTutar) || 0)
})

const musteriBakiyeUyarisi = computed(() => {
  if (!seciliMusteri.value) return null
  const bakiye = seciliMusteri.value.bakiye
  const krediLimiti = seciliMusteri.value.krediLimiti
  if (krediLimiti != null && bakiye != null && bakiye < 0 && Math.abs(bakiye) >= krediLimiti) {
    return { seviye: 'danger', mesaj: t('hizliSatis.krediLimitiAsildi', { tutar: formatCurrency(Math.abs(bakiye)) }) }
  }
  if (bakiye != null && bakiye < 0) {
    return { seviye: 'warn', mesaj: t('hizliSatis.borc', { tutar: formatCurrency(Math.abs(bakiye)) }) }
  }
  if (bakiye != null && bakiye > 0) {
    return { seviye: 'info', mesaj: t('hizliSatis.alacak', { tutar: formatCurrency(bakiye) }) }
  }
  return null
})

// REDTEAM/Faz3: `filtrelenmisUrunler` KALDIRILDI. Filtreleme artik sunucu
// tarafindadir (`usePosKatalog`); ayni filtreyi hem sunucuda hem istemcide
// uygulamak "iki kaynak, iki gercek" durumu yaratirdi ve katalog 200 urunle
// sinirli kaldigi icin sonuc zaten yanlitti.
//
// ---------------------------------------------------------------------------
// KATALOG: sunucu tarafi sayfali arama (REDTEAM/Faz3)
// ---------------------------------------------------------------------------
// KATALOG: sunucu tarafi sayfali arama (REDTEAM/Faz3)
// ---------------------------------------------------------------------------
// Once katalog 200 urunle TEK seferde cekilip filtreleme/arama ISTEMCI
// tarafinda yapiliyordu; 200. urunden sonraki malzemeler POS'ta hic
// bulunamiyordu. Artik arama, kategori, marka, stok grubu ve "sadece stokta"
// filtreleri sunucuya gidiyor; "daha fazla" sonraki sayfayi istiyor.
// Ayrinti ve gerekce: composables/usePosKatalog.js
const {
  urunler: katalogUrunleri,
  toplam: katalogToplam,
  yukleniyor: katalogYukleniyor,
  hata: katalogHatasi,
  bosMu: katalogBos,
  dahaFazlaVar: katalogDahaFazlaVar,
  sonucOzeti: katalogSonucOzeti,
  aramaMetni: katalogArama,
  kategori: filtreKategori,
  marka: filtreMarka,
  stokGrubu: filtreStokGrubu,
  sadeceStokta,
  siralama,
  aktifFiltreSayisi: aktifFiltreSayisiPos,
  kategoriDagilimi,
  markaDagilimi,
  stokGrubuDagilimi,
  katalogYukle,
  dahaFazlaYukle,
  filtreTemizle,
  dagilimYukle
} = usePosKatalog({
  onbellekKimligi: () => ({
    sirketId: authStore.sirketId ?? null,
    subeId: subeStore.aktifSubeId ?? null,
    fiyatListesi: 'varsayilan'
  })
})

// ---------------------------------------------------------------------------
// SEPET CEKIRDEGI: satir durumu, islemler, geri alma ve toplamlar.
// ---------------------------------------------------------------------------
// Once bu mantik bu dosyada 400+ satirdi ve view'in geri kaniyla ic ice
// girmisti; sepet davranisini anlamak icin dosyada gezinmek gerekiyordu.
// Kurallar (adet tavani, satir benzersizligi, geri alma) saf fonksiyonlara
// dayanir ve `utils/posAdet.js` + `utils/posSepet.js` icinde birim testlidir.
const {
  sepet,
  aktifSatir,
  vurguluId,
  geriAlSatir,
  geriAlSepet,
  suruklenenIdx,
  toplam,
  toplamFt3,
  toplamAgirlik,
  agirlikVarMi,
  satiriVurgula,
  sepetteAdet,
  satirAktifYap,
  uidTamamla,
  sepeteEkle,
  fiyatTipiDegisti,
  fiyatDegistir,
  sepeteCariFiyatUygula,
  miktarDegistir,
  miktarAzalt,
  adediSifirla,
  sepetSil,
  satiriCogalt,
  aktifSatiriCogalt,
  geriAlSatirYap,
  sepetiGeriAlinabilirTemizle,
  sepetGeriAl,
  geriAlYap: geriAlCekirdek,
  sepetiSifirla,
  suruklemeBasla,
  suruklemeUzerine,
  suruklemeBirak,
  suruklemeBitir
} = usePosSepet({
  t,
  bildir: toastBildirim,
  seciliMusteri,
  urunFiyatlariniYukleTek,
  cariUrunFiyatGecmisi: (cariId, stokId) => faturaAPI.cariUrunFiyatGecmisi(cariId, stokId)
})

// Geri al: cekirdek once SATIR penceresini, sonra sepetin tamamini dener.
// Geri alinacak bir sey yoksa kullaniciyi bilgilendirir (cekirdek yalnizca
// `false` doner; bildirim view'in karari).
const geriAlYap = () => {
  if (!geriAlCekirdek()) {
    toast.add({
      severity: 'info',
      summary: t('common.toastInfo'),
      detail: t('hizliSatis.geriAlinacakSatisYok'),
      life: 2000
    })
  }
}

// ---------------------------------------------------------------------------
// ODEME / INDIRIM: odeme yontemi, taksit, kasa/banka/POS, indirim ve
// bunlardan turetilen tutarlar. `genelToplam` sepet toplamina bagli oldugu
// icin `toplam` disaridan verilir (tek bag).
// ---------------------------------------------------------------------------
// KAMPANYA / KUPON / HEDIYE CEKI / YONETICI ONAYI
// ---------------------------------------------------------------------------
// `usePosOdeme` onizleme tutarlarini okur; `usePosKampanya` ise `usePosOdeme`
// icindeki manuel indirim girdisini (`indirimTipi`/`indirimDegeri`) okur.
// Dairesel tanim olmamasi icin onizleme tek bir computed uzerinden gecilir.
// KRITIK: `kampanyaMotoru` REAKTIF bir shallowRef olmalidir. `usePosOdeme`
// setup sirasinda `genelToplam`/`onizlemeDegeri` computed'lerini degerlendirir;
// motor henuz atanmamisken bu computed `null` okur ve cache'lenir. Duz `let`
// ile sonradan atama bu cache'i gecersiz kilmaz ve onizleme sonsuza kadar
// null kalir (kampanya/hediye satirlari gorunur ama genel toplam degismez).
const kampanyaMotoru = shallowRef(null)
const kampanyaOnizleme = computed(() => kampanyaMotoru.value?.odemeOnizlemesi?.value ?? null)
const {
  indirimTipi,
  indirimTipleri,
  indirimDegeri,
  indirimTutari,
  genelToplam,
  degisimKredisiUygulanan,
  odemeDurumu,
  odemeTipleri,
  odenenTutar,
  odemeYontemi,
  odemeYontemleri,
  sadakatKullanPuan,
  maksimumPuan,
  puanIndirimi,
  taksitKurum,
  taksitTutar,
  taksitSayisi,
  seciliKasa,
  kasalar,
  seciliBanka,
  bankalar,
  seciliPos,
  posTerminalleri,
  seciliPosBilgi,
  hesaplananKomisyon,
  alinanNakit,
  paraUstu,
  hizliNakit,
  kalanTutar,
  odemeDurumText,
  odemeDurumEnum,
  odemeDurumSeverity,
  kasalariYukle,
  bankalariYukle,
  poslariYukle,
  odemeSifirla,
  // v1.49: karma / parcali odeme tenderlari
  tenderler,
  tenderKullaniliyor,
  tenderOzet,
  tenderKalan,
  tenderFazla,
  nakitTender,
  nakitHedef,
  tenderOdemeSatirlari,
  tenderEkle,
  tenderGuncelle,
  tenderSil,
  tenderYontemDegistir,
  tenderKalanAktar,
  karmaBaslat,
  etkinOdenenTutar,
  etkinKalanTutar,
  etkinOdemeYontemi
} = usePosOdeme({
  t,
  toplam,
  tercihler: {
    odemeYontemi: odemeYontemiTercih,
    seciliKasa: seciliKasaTercih,
    seciliBanka: seciliBankaTercih,
    seciliPos: seciliPosTercih,
    musteriVar: musteriVarMi,
    sadakatPuan: musteriSadakatPuan,
    degisimKredisi: degisimKrediKalan
  },
  onizleme: kampanyaOnizleme
})

kampanyaMotoru.value = usePosKampanya({
  t,
  sepet,
  toplam,
  indirimTipi,
  indirimDegeri
})
const {
  kuponKodu,
  hediyeCekiKodu,
  kampanyalar,
  kampanyaIndirimi,
  hediyeCekiTutari,
  kuponSonuc,
  hediyeCekiSonuc,
  onizlemeDurumu,
  onizlemeGecerli,
  yoneticiOnayiDurumu,
  onayTokenGecerli,
  ayarlariYukle,
  onizlemeTazele,
  kuponUygula,
  kuponTemizle,
  hediyeCekiUygula,
  hediyeCekiTemizle,
  onayTokenAl,
  faturaAlanlari,
  cevrimdisiEngel,
  esikTutar,
  esikYuzde,
  gosterilenManuelIndirim,
  manuelIndirimOrani,
  sifirla: kampanyaSifirla
} = kampanyaMotoru.value

const degisimKredisiYukle = async () => {
  const cariId = musteriVarMi.value ? seciliMusteri.value?.id : null
  if (!cariId) {
    acikDegisimKredisi.value = null
    return
  }
  try {
    const r = await degisimKrediAPI.acik(cariId)
    const liste = Array.isArray(r?.data) ? r.data : []
    acikDegisimKredisi.value = liste.find(
      (k) => k?.durum === 'ACIK' && Number(k.kalanTutar) > 0
    ) || null
  } catch {
    acikDegisimKredisi.value = null
  }
}
watch(
  () => [musteriVarMi.value, seciliMusteri.value?.id ?? null],
  () => { degisimKredisiYukle() },
  { immediate: true }
)

// ---------------------------------------------------------------------------
// KASIYER VARDIYASI + KASA SAYIMI
// Header'daki rozet secili kasanin acik vardiyasini gosterir; dokununca
// panel acilir. Vardiya yokken satis ENGELlenmez (cevrimdisi kuyruk akisi
// bozulmasin) — yalnizca gosterge uyarir. Kasa degisince aktif vardiya tazelenir.
// ---------------------------------------------------------------------------
const vardiyaPanelAcik = ref(false)
const {
  aktif: aktifVardiya,
  yukleniyor: vardiyaYukleniyor,
  aktifYukle: aktifVardiyaYukle
} = usePosVardiya()
watch(
  seciliKasa,
  (kasaId) => {
    aktifVardiyaYukle(kasaId)
  },
  { immediate: true }
)

// ---------------------------------------------------------------------------
// SATIS SONUCU ve GUNLUK GECMIS. Satisi OLUSTURAN orkestrasyon
// (`satisiTamamlaOnaysiz`, `satisBasarili`) bilerek view'da kalir: o akis
// sepet + odeme + teslimat + yazdirma + cari olmak uzere ~25 birimi sirayla
// baglar; composable'a tasinsaydi 25 bagimlilik enjekte eden bir "god object"
// olurdu. View'in isi zaten modulleri baglamaktir.
const {
  satisOzet,
  satisOzetDialog,
  sonSatis,
  gunlukSatislar,
  satisSonucunuKaydet,
  satisOzetiKapat,
  gunlukSatislariYukle,
  bugunkuSatisGoruntule: satisGecmisiGoruntule,
  sonSatisiIptalEt: sonSatisiIptalEtCekirdek
} = usePosSatisGecmisi({ t, bildir: toastBildirim, router })

// Liste kapanip faturaya gidilir; dialog kapatma bu ekrana ozgu bir adim.
const bugunkuSatisGoruntule = (satis) => {
  bugunkuDialog.value = false
  satisGecmisiGoruntule(satis)
}

/** Izgarada gosterilen urunler: katalogun SIRALANMIS hali.
 *
 *  Tek yonlu siralama (yalniz "fiyat yuksek->dusuk", "stok cok->az") kasiyeri
 *  kilitliyordu: en ucuz urunu veya bitmek uzere olani gormek icin baska bir
 *  yol yoktu. Artan/azalan secenekleri acikca sunulur.
 */
const gorunenUrunler = computed(() => {
  const liste = [...katalogUrunleri.value]
  switch (siralama.value) {
    case 'fiyat-artan':
      return liste.sort((a, b) => satisFiyati(a) - satisFiyati(b))
    case 'fiyat-azalan':
      return liste.sort((a, b) => satisFiyati(b) - satisFiyati(a))
    case 'stok-az':
      return liste.sort((a, b) => (a.miktar || 0) - (b.miktar || 0))
    case 'stok-cok':
      return liste.sort((a, b) => (b.miktar || 0) - (a.miktar || 0))
    default:
      return liste.sort((a, b) => (a.ad || '').localeCompare(b.ad || '', 'tr'))
  }
})

// Görünen ürünler değiştiğinde çoklu fiyat listelerini besle
watch(gorunenUrunler, (list) => {
  if (list && list.length) urunFiyatlariniYukle(list)
}, { immediate: true })

const siralamaSecenekleri = computed(() => [
  { label: t('hizliSatis.siralaAd'), value: 'ad' },
  { label: t('hizliSatis.siralaFiyatAzalan'), value: 'fiyat-azalan' },
  { label: t('hizliSatis.siralaFiyatArtan'), value: 'fiyat-artan' },
  { label: t('hizliSatis.siralaStokCok'), value: 'stok-cok' },
  { label: t('hizliSatis.siralaStokAz'), value: 'stok-az' }
])

const fisModuSecenekleri = computed(() => [
  { label: t('hizliSatis.fiyatliFis'), value: true },
  { label: t('hizliSatis.fiyatsizFis'), value: false }
])

// Çip listesi: tum katalogdan gelen dagilimin ilk 12'si (+"daha fazla").
// Artik her çip GERCEK urun sayisini tasir (dagilim sorgusu `count(*)` donuyor).
const kategoriCipleri = computed(() =>
  tumKategorilerGoster.value ? kategoriDagilimi.value : kategoriDagilimi.value.slice(0, 12)
)

const gizliKategoriSayisi = computed(() => Math.max(0, kategoriDagilimi.value.length - 12))

// POS'ta satış fiyatı önceliklidir; tanımlı değilse alış fiyatına düşülür.
const satisFiyati = (u) => Number(u?.satisFiyati || u?.fiyat || 0)

const stokYokMu = (u) => Number(u?.miktar || 0) <= 0


// ---------------------------------------------------------------------------

// Adet parametresi: 1 (fare/Enter) veya izgarada yazilan rakam.
const urunKartiTikla = (u, adet = 1) => {
  if (stokYokMu(u)) {
    toastBildirim.uyari(t('hizliSatis.stokYokUyari', { ad: u.ad }))
    return
  }
  sepeteEkle(u, adet)
}

// ---------------------------------------------------------------------------
// Izgara klabye modu (Faz4)
// ---------------------------------------------------------------------------
// Once urun kartlari yalnizca FARE ile secilebiliyordu: `↑/↓` oklari SEPETI
// geziyor, kartlarin `tabindex` degeri vardi ama hicbir sey onlari odaklamiyordu.
// Simdi:
//   F3 / ↑↓ (barkod alanindayken) -> izgaraya gir, ilk kart odaklanir
//   ↑↓←→ -> karti gez (grid genisligine gore satir sonu sarar)
//   Enter -> secili urunu sepete ekle
//   3 + Enter -> 3 adet ekle
//   Sag tik / Shift+Enter -> adet penceresi
//   Esc -> izgaradan cik, barkod alanina don
const urunIzgaraOdak = ref(false)
const urunIzgaraIndeks = ref(0)
// Izgara modunda biriken rakamlar ("3" yazinca Enter bekleniyor).
const urunIzgaraRakam = ref('')
const urunKartDomId = (i) => `pos-urun-kart-${i}`

// Izgaraya girerken seçili ürünü seçer ve kartı odaklar.
// Varsayılan olarak STOKTA OLAN ilk karta odaklanır: stoksuz kart Enter'de
// sadece uyarı üretir, kasiyer ölü bir seçimle karşılaşır.
const urunIzgarayaGir = (yoksaIlkKart = false) => {
  const liste = gorunenUrunler.value
  if (!liste.length) return
  urunIzgaraOdak.value = true
  if (!yoksaIlkKart && urunIzgaraIndeks.value >= liste.length) {
    urunIzgaraIndeks.value = 0
  }
  if (yoksaIlkKart || stokYokMu(liste[urunIzgaraIndeks.value])) {
    const ilkStoklu = liste.findIndex((u) => !stokYokMu(u))
    urunIzgaraIndeks.value = ilkStoklu === -1 ? 0 : ilkStoklu
  }
  urunIzgaraRakam.value = ''
  urunIzgarayiOdakla()
}

const urunIzgarayiOdakla = () => {
  nextTick(() => {
    const el = document.getElementById(urunKartDomId(urunIzgaraIndeks.value))
    el?.focus?.()
    el?.scrollIntoView?.({ block: 'nearest' })
  })
}

const urunIzgaradanCik = () => {
  urunIzgaraOdak.value = false
  urunIzgaraRakam.value = ''
  nextTick(() => odakla(barkodInputRef))
}

const urunIzgaraHareket = (dx, dy) => {
  const liste = gorunenUrunler.value
  if (!liste.length) return
  // Liste modu (`yogun`) her zaman tek sutundur; izgara (`vitrin`) modunda
  // gercek grid kolon sayisi kullanilir. Sabit piksel hesabi mobil/dar
  // kartlarda yanlis satir atlamaya yol aciyordu.
  const gridEl = document.querySelector('.product-grid')
  const sutun = kartModu.value === 'yogun' ? 1 : gridKolonSayisi(gridEl)
  let i = urunIzgaraIndeks.value
  if (dx) i += dx
  if (dy) i += dy * sutun
  urunIzgaraIndeks.value = Math.min(liste.length - 1, Math.max(0, i))
  urunIzgaraRakam.value = ''
  urunIzgarayiOdakla()
}

// Izgarada Enter: once rakam yazildiysa miktarli ekleme, yoksa 1 adet.
const urunIzgaraSec = () => {
  const liste = gorunenUrunler.value
  const u = liste[urunIzgaraIndeks.value]
  if (!u) return
  const adet = urunIzgaraRakam.value ? parseInt(urunIzgaraRakam.value, 10) || 1 : 1
  urunIzgaraRakam.value = ''
  urunKartiTikla(u, adet)
}

// Sag tik / Shift+Enter ile acilan adet penceresi.
const adetPopoverUrun = ref(null)
const adetPopoverIndeks = ref(-1)
const adetPopoverDeger = ref(null)

// ---------------------------------------------------------------------------
// ADET PENCERESI KONUMU (tiklanan kartin yanina)
// ---------------------------------------------------------------------------
// SORUN: Pencere `position: fixed` idi ama `top/left` YOKTU; bu yuzden
// DOM akisindaki sabit yerinde, tiklanan karttan bagimsiz (genelde ekranin
// ortasinda) aciliyordu. Kasiyer "hangi karta tiklamistim?" diye kaybediyordu.
// Artik konum, sag tik / Shift+Enter'in geldigi noktadan (veya odakli kartin
// kutusundan) hesaplanir ve ekran disina tasmayacak sekilde sinirlanir.
const adetPopoverPoz = ref({ x: null, y: null })

/** Pencerenin tahmini olculeri (viewport'a sigdirma icin). */
const ADET_POPOVER_GENISLIK = 320
const ADET_POPOVER_YUKSEKLIK = 190

const adetPopoverStil = computed(() => {
  const { x, y } = adetPopoverPoz.value
  if (x == null || typeof window === 'undefined') return {}
  const genislik = Math.min(ADET_POPOVER_GENISLIK, window.innerWidth - 16)
  const sol = Math.min(Math.max(8, x), Math.max(8, window.innerWidth - genislik - 8))
  const ust = Math.min(Math.max(8, y), Math.max(8, window.innerHeight - ADET_POPOVER_YUKSEKLIK - 8))
  return { left: `${Math.round(sol)}px`, top: `${Math.round(ust)}px` }
})

/** Konumu olaydan (varsa) veya odakli karttan cikarir. */
const adetPopoverKonumlandir = (olay, indeks) => {
  if (olay && typeof olay.clientX === 'number' && (olay.clientX || olay.clientY)) {
    adetPopoverPoz.value = { x: olay.clientX + 8, y: olay.clientY + 8 }
    return
  }
  const el = typeof document !== 'undefined' ? document.getElementById(urunKartDomId(indeks)) : null
  const kutu = el?.getBoundingClientRect?.()
  adetPopoverPoz.value = kutu
    ? { x: kutu.left + 12, y: kutu.bottom + 8 }
    : { x: 8, y: 8 }
}

const adetPopoverAc = (u, i, olay = null) => {
  if (stokYokMu(u)) {
    toastBildirim.uyari(t('hizliSatis.stokYokUyari', { ad: u.ad }))
    return
  }
  const indeks = i ?? urunIzgaraIndeks.value
  adetPopoverKonumlandir(olay, indeks)
  adetPopoverUrun.value = u
  adetPopoverIndeks.value = indeks
  adetPopoverDeger.value = sepetteAdet(u.id) || 1
  adetPopoverOnayla.value = adetPopoverDeger.value
  if (urunIzgaraOdak.value && i != null) urunIzgaraIndeks.value = i
}

const adetPopoverOnayla = ref(1)
const adetPopoverOnaylandi = () => {
  const u = adetPopoverUrun.value
  const ham = adetPopoverOnayla.value
  adetPopoverKapat()
  if (!u) return
  // Dogrulama `sepeteEkle` icinde: adim yuvarlama, stok tavani ve ondalik
  // (kg/m2) kurallari orada tek yerde.
  sepeteEkle(u, Number(ham) || 1)
}

const adetPopoverKapat = () => {
  adetPopoverUrun.value = null
  adetPopoverIndeks.value = -1
  adetPopoverDeger.value = null
}

// Liste daraldiginda (filtre degisimi, urun silme) indeks sinir disinda kalir.
watch(gorunenUrunler, (list) => {
  if (urunIzgaraIndeks.value >= list.length) urunIzgaraIndeks.value = Math.max(0, list.length - 1)
  if (adetPopoverUrun.value && !list.some((u) => u.id === adetPopoverUrun.value.id)) {
    adetPopoverKapat()
  }
})

// ---------------------------------------------------------------------------
// Sunucu taraflı ürün araması
// ---------------------------------------------------------------------------
// Komut kutusu urun aramasinda yalnizca alttaki katalog izgarasini
// (`katalogAramaGuncelle` -> `usePosKatalog`) filtreler; ayri bir urun oneri
// istegi (`satisOnerileri`) YOKTUR. Katalog 50'yi asinca urunler yalniz
// sunucu tarafi aramayla bulunur.
// AutoComplete'in gercek model olayi `@update:model-value`'dur; `@input`
// yayilmaz (PrimeVue 4 emits listesinde yok). Onceki `@input="katalogArama =
// $event.value ?? $event"` bir DOM fallthrough dinleyicisiydi ve arama ref'ine
// EVENT NESNESI yaziyordu; usePosKatalog computed'i `aramaMetni.value?.trim()`
// cagirinca TypeError atip guncellemeyi cokertiyordu (ErrorBoundary:
// "component update"). Sonuc: arama kutusu ne oneri ne izgara aramasi
// tetikliyordu. Yalnizca yazilan METIN (string) aktarilir; secim (obje) veya
// null geldiginde arama temizlenir.
const katalogAramaGuncelle = (v) => {
  katalogArama.value = typeof v === 'string' ? v : ''
}

// Odak, tek komut kutusuna gider (F3 / kısayol). Eski `urunAraAutoRef`
// AutoComplete'i hedefliyordu; artik tek barkod/komut inputu var.
const odaklaUrunArama = () => {
  barkodInputRef.value?.$el?.focus?.() || barkodInputRef.value?.focus?.()
}

// ---------------------------------------------------------------------------
// Sepette ürün değiştirme
// ---------------------------------------------------------------------------
// Yanlış ürün seçildiyse satır silip yeniden eklemek adedi ve seçili fiyat tipini
// kaybettiriyordu. Artık satır yerinde değiştirilir; adet korunur, fiyat tipi
// yeni ürünün listesinde varsa ona göre güncellenir.
const urunDegistirSatir = ref(-1)
const urunDegistirOnerileri = ref([])
let urunDegistirZamanlayici = null
let urunDegistirSeq = 0

const urunDegistirAc = (idx) => {
  const kalem = sepet.value[idx]
  if (!kalem) return
  urunDegistirSatir.value = idx
  urunDegistirOnerileri.value = []
  aktifSatir.value = idx
}

const urunDegistirKapat = () => {
  urunDegistirSatir.value = -1
  urunDegistirOnerileri.value = []
  clearTimeout(urunDegistirZamanlayici)
}

const urunDegistirAra = (event) => {
  const q = (event?.query || '').trim()
  clearTimeout(urunDegistirZamanlayici)
  if (q.length < 2) {
    urunDegistirOnerileri.value = []
    return
  }
  urunDegistirZamanlayici = setTimeout(async () => {
    const seq = ++urunDegistirSeq
    try {
      const r = await stokAPI.satisOnerileri(q, 20)
      if (seq !== urunDegistirSeq) return
      urunDegistirOnerileri.value = Array.isArray(r.data) ? r.data : (r.data?.content || [])
    } catch {
      if (seq === urunDegistirSeq) urunDegistirOnerileri.value = []
    }
  }, 250)
}

const urunDegistirSec = async ({ idx, urun }) => {
  const kalem = sepet.value[idx]
  urunDegistirKapat()
  if (!kalem || !urun) return
  if (urun.id === kalem.id) return

  // Aynı ürün sepette zaten varsa miktarları birleştir, ayrı satır açma.
  const varOlanIndex = sepet.value.findIndex((i, i2) => i2 !== idx && i.id === urun.id)
  if (varOlanIndex >= 0) {
    sepet.value[varOlanIndex].miktar += kalem.miktar
    sepetSil(idx)
    satiriVurgula(urun.id)
    toastBildirim.basarili(t('hizliSatis.urunBirlestirildi', { ad: urun.ad }))
    return
  }

  const seciliTip = kalem.fiyatTipi
  const stdFiyat = Number(urun.satisFiyati || urun.fiyat || 0)

  // Ürün kimliğini ve özelliklerini değiştir; MİKTAR KORUNUR.
  kalem.id = urun.id
  kalem.ad = urun.ad
  kalem.stokKodu = urun.stokKodu
  kalem.barkod = urun.barkod
  // Terazi satiri normal urunle degistirilirse gomulu fiyat/miktar kilidi kalkar.
  delete kalem.terazi
  kalem.kdvOrani = urun.kdvOrani != null ? Number(urun.kdvOrani) : 0
  kalem.birim = urun.birim || kalem.birim
  kalem.birimHacim = urun.birimHacim || kalem.birimHacim
  kalem.agirlik = Number(urun.agirlik) || 0
  kalem.sonAldigiFiyat = null
  kalem.sonAldigiTarih = null
  kalem.fiyatManuel = false

  // Fiyat listesi yeni ürüne göre; aynı fiyat tipi varsa o korunur, yoksa ilk
  // fiyat seçilir. sepete ekleme ile aynı mantık.
  let fiyatlar = [
    { ad: t('hizliSatis.fiyatPerakende'), fiyat: stdFiyat },
    { ad: t('hizliSatis.fiyatToptan'), fiyat: Math.round(stdFiyat * 0.9 * 100) / 100 },
    { ad: t('hizliSatis.fiyatOzel'), fiyat: Math.round(stdFiyat * 0.8 * 100) / 100 }
  ]
  const tckilen = await urunFiyatlariniYukleTek(urun)
  if (tckilen && tckilen.length > 0) fiyatlar = tckilen

  // Kullanıcı bu arada satırı sildiyse/başka ürün çevirdiyse dokunma.
  const guncel = sepet.value[idx]
  if (!guncel || guncel.id !== urun.id) return

  guncel.fiyatlar = fiyatlar
  if (fiyatlar.some((f) => f.ad === seciliTip)) {
    guncel.fiyatTipi = seciliTip
    guncel.fiyat = fiyatlar.find((f) => f.ad === seciliTip).fiyat
  } else {
    guncel.fiyatTipi = fiyatlar[0].ad
    guncel.fiyat = fiyatlar[0].fiyat
  }
  satiriVurgula(urun.id)
}


const simdikiTarih = ref(formatDateTime(new Date()))


onMounted(async () => {
  try {
    await Promise.all([
      // POS musteri secici sunucu aramali; 50 kayitlik onbellek yerine ilk
      // sayfa onerileri yukleniyor, sonraki aramalar sunucuya gidiyor.
      musteriOnerileriYukle(),
      // REDTEAM/Faz3: Katalog artik sunucu tarafi SAYFALI geliyor
      // (`GET /api/stoklar/filtreli`). Once `stokStore.getAll({ size: 200 })`
      // tek seferde 200 urun cekiyor, filtreleme/arama BU KADAR urun uzerinde
      // yerel yapiliyordu; 200. urunden sonraki hicbir malzeme POS'ta
      // bulunamiyordu. "Daha fazla" butonu artik sonraki sayfayi istiyor.
      katalogYukle(),
      // Filtre secenekleri tum katalogdan, gercek urun sayilariyla gelir.
      dagilimYukle(),
      soforleriYukle(),
      cokSatanlariYukle(),
      kasalariYukle(),
      gunlukSatislariYukle(),
      ayarlariYukle()
    ])
    kayitliSepetVar.value = !!localStorage.getItem('raspel_kayitli_sepet')
    await fisAyarlariSunucudanYukle()
    await degisimSorgusunuUygula()
  } catch (e) {
    // Kullanici bos urun listesi gorup "urun yok" sanmasin; yukleme hatasini bildir.
    toastBildirim.hata(e?.response?.data?.message || t('hizliSatis.yuklemeHatasi'))
  }
  nextTick(() => odakla(barkodInputRef))
})

const degisimSorgusunuUygula = async () => {
  const qCari = route.query.cariHesapId
  if (qCari) {
    // Once onbellek, olmazsa tek kayit: liste 50 kayitla sinirli oldugu icin
    // cari listede yoksa musteri sessizce secilmemis kaliyordu.
    const c = await cariHesapCoz(qCari, musteriOnerileri.value)
    if (c) {
      // Musteri moduna gecmeden secim yapilirsa panel gizli kalir ve satis
      // perakende olarak (carisiz) gonderilir; derin baglantida modu da kur.
      musteriModu.value = 'musteri'
      seciliMusteri.value = c
      await musteriTazele(c.id)
    }
  }
  if (route.query.degisim) {
    degisimIadeId.value = route.query.degisim
    // Sorgu temizlenir; sayfa yenilenince banner tekrar açılmasın.
    router.replace({ path: route.path })
  }
}

const fisAyarlariSunucudanYukle = async () => {
  const sirketId = authStore?.sirketId
  if (!sirketId) return
  try {
    const res = await sirketAPI.getPosFisAyarlari(sirketId)
    if (res.data?.ayarlar) {
      // Sunucu degerleri tercih ref'lerine yazilir; kalicilik `usePosTercih`
      // icindeki `watch` ile ayni yola gider. Once burada ayri `setItem`
      // cagrilari vardi ve kalicilik kurali ikiye bolunmustu.
      sunucuAyarlariniUygula(JSON.parse(res.data.ayarlar))
    }
  } catch {
    /* sunucu yoksa yerel önbellek kullanılır */
  }
}

const teslimDurumSecenekleri = computed(() => [
  { label: t('faturalar.durumBekliyor'), value: 'BEKLIYOR' },
  { label: t('faturalar.durumYolda'), value: 'YOLDA' },
  { label: t('faturalar.durumTeslimEdildi'), value: 'TESLIM_EDILDI' }
])

// POS'ta secilen soforun adi; fis/fatura uzerine "Teslim Eden" olarak yazilir.
const teslimEden = computed(() => seciliSofor.value?.ad || '')

const soforleriYukle = async () => {
  soforlerYukleniyor.value = true
  try {
    const r = await teslimatAPI.suruculer()
    soforler.value = unwrapList(r)
  } catch {
    soforler.value = []
  } finally {
    soforlerYukleniyor.value = false
  }
}

// POS teslim durumu -> Teslimat kaydi durumu eslemesi.
const TESLIMAT_DURUM_ESLEME = { BEKLIYOR: 'BEKLEMEDE', YOLDA: 'YOLDA', TESLIM_EDILDI: 'TESLIM_EDILDI' }

const teslimatMetaUret = () => {
  if (!seciliSofor.value?.id) return null
  return {
    driverId: seciliSofor.value.id,
    teslimatAdresi: teslimatAdresi.value.trim(),
    notlar: teslimNotu.value?.trim() || null,
    durum: TESLIMAT_DURUM_ESLEME[teslimDurumu.value] || 'BEKLEMEDE'
  }
}

const teslimatKaydiniOlustur = async (faturaId, meta = null) => {
  const veri = meta || teslimatMetaUret()
  if (!veri || !faturaId) return
  try {
    await teslimatAPI.olustur({ faturaId, ...veri })
  } catch (e) {
    // Satis tamamlandi; teslimat kaydi acilamazsa kullanici bilgilendirilir.
    toastBildirim.uyari(e?.response?.data?.message || t('hizliSatis.teslimatKaydedilemedi'))
  }
}

// Sofor secilince cari adresi otomatik dolar (kullanici elle degistirebilir).
watch([seciliSofor, seciliMusteri], () => {
  if (!seciliSofor.value || teslimatAdresi.value.trim()) return
  const adres = seciliMusteri.value?.adres
  if (adres) teslimatAdresi.value = adres
})

/** Secili musterinin guncel bakiyesini ve sadakat puanini sunucudan tazeler. */
const musteriTazele = async (cariId) => {
  if (!cariId) return
  try {
    const r = await cariHesapAPI.getById(cariId)
    if (r?.data && seciliMusteri.value?.id === cariId) {
      seciliMusteri.value = { ...seciliMusteri.value, ...r.data }
    }
  } catch {
    /* tazeleme basarisizsa eldeki musteri bilgisi korunur */
  }
}

const musteriSec = (event) => {
  const secilen = event?.value || null
  seciliMusteri.value = secilen
  musteriGiris.value = ''
  sepeteCariFiyatUygula()
  cariOzelFiyatlariYukle()
  musteriTazele(secilen?.id)
}

/** Son musteri cipinden secim: kaydi sunucudan tazeler, sonra normal secim akisi. */
const sonMusteriSec = async (musteri) => {
  if (!musteri?.id) return
  try {
    const r = await cariHesapAPI.getById(musteri.id)
    const cari = r?.data
    if (!cari?.id) throw new Error('cari bulunamadi')
    musteriModu.value = 'musteri'
    musteriSec({ value: cari })
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('hizliSatis.musteriSecilemedi'))
  }
}

const musteriTemizle = () => {
  seciliMusteri.value = null
  musteriGiris.value = ''
  cariOzelFiyatlar.value = {}
}

// Cariye özel tanımlı fiyatları yükler (stokId -> fiyat)
const cariOzelFiyatlariYukle = async () => {
  const cariId = seciliMusteri.value?.id
  if (!cariId) return
  try {
    const r = await cariHesapAPI.getFiyatlar(cariId)
    const liste = r.data || []
    const map = {}
    liste.forEach((f) => {
      if (f.stokId != null) map[f.stokId] = f.fiyat
    })
    cariOzelFiyatlar.value = map
  } catch {
    cariOzelFiyatlar.value = {}
  }
}

const musteriKaydet = async () => {
  const hatalar = cariFormDogrula({
    form: yeniMusteri.value,
    ibanGecerli: ibanGecerliMi(yeniMusteri.value.iban),
    t
  })
  yeniMusteriHatalari.value = hatalar
  if (Object.keys(hatalar).length > 0) {
    if (hatalar.ad) toastBildirim.uyari(t('hizliSatis.adFirmaZorunlu'))
    return
  }
  musteriKaydediliyor.value = true
  try {
    const r = await cariHesapAPI.create(yeniMusteri.value)
    seciliMusteri.value = r.data
    musteriGiris.value = ''
    yeniMusteriDialog.value = false
    yeniMusteriDetayAcik.value = false
    yeniMusteri.value = bosYeniMusteri()
    yeniMusteriHatalari.value = {}
    toastBildirim.basarili(t('hizliSatis.cariHesapOlusturuldu'))
    musteriTazele(r.data?.id)
  } catch (e) {
    const mesaj = e?.response?.data?.message || e?.response?.data?.error || ''
    if (/vergi numaras/i.test(mesaj)) {
      yeniMusteriHatalari.value = {
        ...yeniMusteriHatalari.value,
        vergiNumarasi: mesaj || t('hizliSatis.vergiNumarasiKayitli')
      }
    } else {
      toastBildirim.hata(mesaj || t('hizliSatis.kayitBasarisiz'))
    }
  }
  musteriKaydediliyor.value = false
}

// REDTEAM/Faz7: `hizliNakit` `usePosOdeme` icinde (HIZLI_NAKIT).

const fisSepeti = computed(() => (sepet.value.length ? sepet.value : sonSepet.value))

const fisOzeti = computed(() => {
  if (sepet.value.length) {
    return {
      toplam: toplam.value,
      indirimDegeri: indirimDegeri.value,
      indirimTipi: indirimTipi.value,
      indirimTutari: indirimTutari.value,
      genelToplam: genelToplam.value,
      odenenTutar: odenenTutar.value,
      kalanTutar: kalanTutar.value,
      toplamAgirlik: toplamAgirlik.value,
      musteriAdi: musteriAdi.value,
      teslimEden: teslimEden.value,
      teslimDurumu: teslimDurumu.value,
      teslimNotu: teslimNotu.value,
      odemeDurumText: odemeDurumText.value,
      fisModu: fisFiyatliGecici.value,
      kampanyaIndirimi: kampanyaIndirimi.value,
      hediyeCekiTutari: hediyeCekiTutari.value,
      hediyeCekiKodu: hediyeCekiKodu.value,
      sadakatKullanilanPuan: puanIndirimi.value,
      sadakatKazanilanPuan: 0,
      musteriBakiye: musteriVarMi.value ? (seciliMusteri.value?.bakiye ?? null) : null,
      musteriSadakatPuan: musteriVarMi.value ? (seciliMusteri.value?.sadakatPuan ?? null) : null
    }
  }
  return sonFisOzet.value || {}
})

const fisiYazdir = (gercekFaturaNo, fiyatliOverride = null) => {
  if (!fisSepeti.value.length) return
  // Gercek fatura numarasi varsa fise o yazilir; yeniden yazdirmada onceki no korunur.
  if (gercekFaturaNo) fisNo.value = gercekFaturaNo
  else if (!fisNo.value) fisNo.value = 'F-' + Date.now().toString(36).toUpperCase()
  // Fis tarihi her yazdirmada tazelenir; vardiya boyunca sayfa acilis saati kalmasin.
  simdikiTarih.value = formatDateTime(new Date())
  yazdirmaKaydet('TERMAL80')

  // Fis gorunumu utils/posFis.js icinde. Bu fonksiyon artik yalnizca veriyi
  // toplayip pencerede yazdirir; 60 satirlik HTML sablonu + gomulu CSS dahil
  // fis gorunumu tek yerde toplanir.
  const ozet = fisOzeti.value
  const pencere = fisPenceresiAcVeYazdir(
    posFisHtml({
      t,
      sepet: fisSepeti.value,
      fiyatli: fiyatliOverride !== null ? fiyatliOverride : (ozet.fisModu ?? fisFiyatliGecici.value),
      toplam: ozet.toplam,
      indirimDegeri: ozet.indirimDegeri,
      indirimTipi: ozet.indirimTipi,
      indirimTutari: ozet.indirimTutari,
      kampanyaIndirimi: ozet.kampanyaIndirimi,
      hediyeCekiTutari: ozet.hediyeCekiTutari,
      hediyeCekiKodu: ozet.hediyeCekiKodu,
      sadakatKullanilanPuan: ozet.sadakatKullanilanPuan || 0,
      sadakatKazanilanPuan: ozet.sadakatKazanilanPuan || 0,
      musteriBakiye: ozet.musteriBakiye ?? null,
      musteriSadakatPuan: ozet.musteriSadakatPuan ?? null,
      genelToplam: ozet.genelToplam,
      odenenTutar: ozet.odenenTutar,
      kalanTutar: ozet.kalanTutar,
      toplamAgirlik: ozet.toplamAgirlik,
      sirketLogosu: sirketLogosu.value,
      sirketAdi: sirketAdi.value,
      simdikiTarih: simdikiTarih.value,
      fisNo: fisNo.value,
      musteriAdi: ozet.musteriAdi,
      teslimEden: ozet.teslimEden,
      teslimDurumu: ozet.teslimDurumu,
      teslimNotu: ozet.teslimNotu,
      odemeDurumText: ozet.odemeDurumText,
      saticiAdi: authStore?.kullanici?.displayName || '',
      fisGenislik: fisGenislik.value
    })
  )
  if (!pencere) {
    toastBildirim.hata(t('hizliSatis.pencereEngellendi'))
  }
}

const termalYazdir = async () => {
  if (!fisSepeti.value.length) return
  simdikiTarih.value = formatDateTime(new Date())
  const ozet = fisOzeti.value
  const bytes = escPosFisiUret({
    baslik: sirketAdi.value || 'RASPEL ERP',
    tarih: simdikiTarih.value,
    fisNo: fisNo.value || undefined,
    genislik: fisGenislik.value,
    kalemler: fisSepeti.value.map((i) => ({ ad: i.ad, adet: i.miktar, tutar: i.miktar * i.fiyat })),
    toplamAgirlik: agirlikVarMi.value ? ozet.toplamAgirlik : undefined,
    sadakatKullanilanPuan: ozet.sadakatKullanilanPuan || 0,
    sadakatKazanilanPuan: ozet.sadakatKazanilanPuan || 0,
    puanKullanilanEtiket: t('hizliSatis.puanKullanilan'),
    puanKazanilanEtiket: t('hizliSatis.puanKazanilan'),
    toplam: ozet.genelToplam,
    altNot: fisAltNotu.value || undefined
  })
  try {
    const gonderildi = await escPosYazdir(bytes)
    if (!gonderildi) {
      // WebUSB desteklenmiyorsa browser print fallback
      fisiYazdir()
    } else {
      yazdirmaKaydet('TERMAL', gonderildi)
    }
  } catch {
    toastBildirim.hata(t('hizliSatis.termalGonderilemedi'))
  }
}

/** Son oluşturulan faturaya yazdırma izi kaydeder (fatura id yoksa sessizce atlanır). */
const yazdirmaKaydet = (format, yaziciAdi) => {
  const id = sonSatis.value?.id
  if (!id) return
  faturaAPI.yazdirmaKaydet(id, { format, yaziciAdi }).catch(() => {})
}

const hizliUrunKaydet = async () => {
  const u = hizliUrun.value
  if (!u.ad || !u.ad.trim()) {
    toast.add({ severity: 'warn', summary: t('hizliSatis.eksikBilgi'), detail: t('hizliSatis.urunAdiZorunlu'), life: 2500 })
    return
  }
  hizliUrunKaydediliyor.value = true
  try {
    const r = await stokAPI.create({
      ad: u.ad.trim(),
      barkod: u.barkod || null,
      fiyat: Number(u.fiyat) || 0,
      satisFiyati: Number(u.fiyat) || 0,
      miktar: Number(u.miktar) || 0,
      birim: 'Adet'
    })
    const olusan = r.data || { ...u }
    hizliUrunDialog.value = false
    toast.add({ severity: 'success', summary: t('hizliSatis.urunEklendi'), detail: u.ad, life: 2500 })
    await sepeteEkle(olusan)
    if (Number(u.miktar) > 1 && olusan?.id) {
      const item = sepet.value.find((i) => i.id === olusan.id)
      if (item) item.miktar = Number(u.miktar)
    }
  } catch (e) {
    toast.add({
      severity: 'error',
      summary: t('hizliSatis.kaydedilemedi'),
      detail: e?.response?.data?.message || t('hizliSatis.urunOlusturulamadi'),
      life: 3000
    })
  } finally {
    hizliUrunKaydediliyor.value = false
  }
}

// ---------------------------------------------------------------------------
// SATIS DOGRULAMA HATALARI — satir ici gosterim (REDTEAM/Faz5)
// ---------------------------------------------------------------------------
// SORUN: Tamamlama dogrulamalari yalnizca TOAST ile bildiriyordu. Kasiyer
// hangi alanin eksik oldugunu ekranda goremiyordu; dahasi teslimat paneli
// KAPALI oldugu icin zorunlu adres alani HIC gorunmuyordu ("gizli zorunlu
// alan"). Kasa duruyor, kullanici toast'i okuyup paneli elle acmak zorunda
// kaliyordu.
//
// COZUM: Alan bazli hata durumu. Dogrulama basarisiz olunca ilgili panel
// OTOMATIK acilir, alan kirmiziya doner ve altinda aciklama cikar; alan
// doldurulunca hata kendiliginden temizlenir.
const hatalar = ref({ musteri: false, teslimatAdresi: false, taksit: false })

const hataTemizle = (alan) => {
  if (hatalar.value[alan]) hatalar.value = { ...hatalar.value, [alan]: false }
}

/** Dogrulama hatasini isaretler, ilgili paneli acar ve alana odaklanir. */
const hataGoster = (alan) => {
  hatalar.value = { ...hatalar.value, [alan]: true }
  if (alan === 'teslimatAdresi') {
    teslimatAcik.value = true
    nextTick(() => document.getElementById('hizli-teslim-adres')?.focus?.())
  } else if (alan === 'musteri') {
    musteriAcik.value = true
    musteriModu.value = 'musteri'
  }
}

// Surucu secilince teslimat paneli OTOMATIK acilir: adres zorunludur ve
// panel kapaliyken alan render edilmedigi icin kullanici zorunlu alani
// goremiyordu.
watch(seciliSofor, (sofor) => {
  if (sofor) teslimatAcik.value = true
})

// Alan doldurulunca ilgili hatayi temizle (kirmizi cerceve kalmasin).
watch(teslimatAdresi, (v) => {
  if (String(v || '').trim()) hataTemizle('teslimatAdresi')
})
watch([taksitKurum, taksitTutar], () => hataTemizle('taksit'))
watch(seciliMusteri, (m) => {
  if (m) hataTemizle('musteri')
})
watch(musteriModu, (m) => {
  if (m === 'perakende') hataTemizle('musteri')
})

// --- Yonetici onayi (manuel indirim esigi) ---
const yoneticiOnayAc = (bekleyen) => {
  yoneticiOnayBekleyen = bekleyen
  yoneticiOnayHatasi.value = ''
  yoneticiOnayDialog.value = true
}

watch(yoneticiOnayDialog, (acik) => {
  if (!acik) {
    yoneticiOnayHatasi.value = ''
    yoneticiOnayBekleyen = null
  }
})

const yoneticiOnayGonder = async ({ kullaniciAdi, sifre }) => {
  if (yoneticiOnayYukleniyor.value) return
  yoneticiOnayYukleniyor.value = true
  yoneticiOnayHatasi.value = ''
  let sonuc
  try {
    sonuc = await onayTokenAl({ kullaniciAdi, sifre })
  } catch {
    sonuc = { ok: false, hata: t('hizliSatis.yoneticiOnayAlinamadi') }
  }
  yoneticiOnayYukleniyor.value = false
  if (!sonuc?.ok) {
    yoneticiOnayHatasi.value = sonuc?.hata || t('hizliSatis.yoneticiOnayAlinamadi')
    return
  }
  const bekleyen = yoneticiOnayBekleyen
  yoneticiOnayBekleyen = null
  yoneticiOnayDialog.value = false
  if (bekleyen === 'odeme') await odemeAc()
  else if (bekleyen === 'tamamla') await satisiTamamlaOnaysiz()
}

/**
 * Odeme/tamamlama oncesi kampanya kapisi:
 *   - Kupon/hediye ceki girilmisse ve onizleme tazelenemediyse satis engellenir
 *     (gecersiz kod ya da dogrulanamamis cek sessizce yok sayilmaz).
 *   - Yonetici onayi gerekiyorsa ve taze onizleme yoksa engellenir; taze
 *     onizleme gerekiyorsa token yoksa `onay` doner (dialog acilir).
 * @returns {{tur: 'uyari'|'onay', anahtar?: string}|null}
 */
/** Cevrimdisi kuyrukta puan kullanimi ve veresiye de engellenir (bakiye dogrulanamaz). */
const cevrimdisiEkEngeli = (temelEngel, puanKullanimi, veresiye) => {
  if (temelEngel) return temelEngel
  if (puanKullanimi > 0) return 'hizliSatis.cevrimdisiPuanEngel'
  if (veresiye) return 'hizliSatis.cevrimdisiVeresiyeEngel'
  return null
}

const satisOncesiKampanyaEngeli = () => {
  const kodVar = Boolean(
    String(kuponKodu.value || '').trim() || String(hediyeCekiKodu.value || '').trim()
  )
  if (kodVar && !onizlemeGecerli.value) {
    return {
      tur: 'uyari',
      anahtar:
        onizlemeDurumu.value === 'cevrimdisi'
          ? 'hizliSatis.cevrimdisiKampanyaYok'
          : 'hizliSatis.onizlemeHatasi'
    }
  }
  // Puan kullanimi backend'de `kampanyaUygula=true` + taze onizleme ile islenir;
  // bakiye dogrulanamadigi icin cevrimdisi/hata durumunda satis engellenir.
  if (puanIndirimi.value > 0 && !onizlemeGecerli.value) {
    return {
      tur: 'uyari',
      anahtar:
        onizlemeDurumu.value === 'cevrimdisi'
          ? 'hizliSatis.cevrimdisiPuanEngel'
          : 'hizliSatis.onizlemeHatasi'
    }
  }
  const durum = yoneticiOnayiDurumu()
  if (durum.gerekli) {
    if (!onizlemeGecerli.value) {
      let anahtar = 'hizliSatis.onizlemeHatasi'
      if (onizlemeDurumu.value === 'cevrimdisi') {
        anahtar = durum.bilinmiyor
          ? 'hizliSatis.cevrimdisiIndirimOnayEngel'
          : 'hizliSatis.yoneticiOnayCevrimdisi'
      }
      return { tur: 'uyari', anahtar }
    }
    if (!onayTokenGecerli.value) return { tur: 'onay' }
  }
  return null
}

/** Odeme katmaninin banka/POS listeleri bir kez yuklendi mi? */
const odemeVerileriHazir = ref(false)

/** Ödeme katmanını açar; doğrulamalar burada yapılır (tek tamamlama yolu). */
const odemeAc = async () => {
  if (odemeHazirlaniyor.value || odemeOverlayAcik.value) return
  if (!anlikMusteri.value && !seciliMusteri.value) {
    hataGoster('musteri')
    toastBildirim.uyari(t('hizliSatis.musteriGerekli'))
    return
  }
  if (sepet.value.length === 0) {
    toast.add({ severity: 'warn', summary: t('hizliSatis.sepetBos'), detail: t('hizliSatis.onceUrunEkleyin'), life: 2500 })
    return
  }
  // Odeme oncesi kampanya onizlemesini tazele (yetkili tutarlar + onay karari).
  odemeHazirlaniyor.value = true
  try {
    // Banka/POS listeleri yalnizca odeme katmani acilirken gerekir; ilk
    // yuklemede bekletilir (daha hizli POS acilisi).
    if (!odemeVerileriHazir.value) {
      odemeVerileriHazir.value = true
      await Promise.all([bankalariYukle(), poslariYukle()])
    }
    await onizlemeTazele()
    if (sepet.value.length === 0) return
    const engel = satisOncesiKampanyaEngeli()
    if (engel?.tur === 'onay') {
      yoneticiOnayAc('odeme')
      return
    }
    if (engel?.tur === 'uyari') {
      toastBildirim.uyari(t(engel.anahtar))
      return
    }
  } finally {
    odemeHazirlaniyor.value = false
  }
  // Odeme ekrani HER ZAMAN gecerli bir tur/yontemle acilir. Segmente tekrar
  // tiklamak artik secimi temizlemiyor (allow-empty=false), ancak eski bir
  // bos durum (ornegin onceki bir hatadan kalan null) varsa burada varsayilana
  // donulur: tur -> "Tam Odeme", yontem -> "Nakit".
  if (!odemeDurumu.value || !odemeTipleri.value.some((s) => s.value === odemeDurumu.value)) {
    odemeDurumu.value = 'tam'
  }
  if (!odemeYontemleri.value.some((y) => y.value === odemeYontemi.value)) {
    odemeYontemi.value = 'NAKIT'
  }
  odemeOverlayAcik.value = true
}

// Nakit alanı doldurulduysa ve tahsil edilenden azsa satış tamamlanmaz.
// Karma odeme: ilk tender eklendiginde mevcut tek-yontem seciminden baslar;
// sonraki eklemeler kalan tutari onerir.
const tenderEkleVeyaBaslat = () => {
  if (!tenderKullaniliyor.value) return karmaBaslat()
  return tenderEkle('NAKIT')
}

// Nakit alani doldurulduysa ve tahsil edilenden azsa satis tamamlanmaz.
// Karma odemede yalnizca NAKIT tender toplami kadar nakit girisi aranir.
const nakitEksik = computed(() => {
  if (tenderKullaniliyor.value) {
    return (
      nakitTender.value > 0 &&
      alinanNakit.value > 0 &&
      alinanNakit.value < nakitTender.value
    )
  }
  return (
    odemeYontemi.value === 'NAKIT' &&
    odemeDurumu.value !== 'yok' &&
    alinanNakit.value > 0 &&
    alinanNakit.value < odenenTutar.value
  )
})

const satisiTamamla = async () => {
  // Anlik (perakende) satista musteri aranmaz; yalniz "Musteri" modunda zorunlu.
  if (!anlikMusteri.value && !seciliMusteri.value) {
    hataGoster('musteri')
    toastBildirim.uyari(t('hizliSatis.musteriGerekli'))
    return
  }
  if (sepet.value.length === 0) {
    toast.add({ severity: 'warn', summary: t('hizliSatis.sepetBos'), detail: t('hizliSatis.onceUrunEkleyin'), life: 2500 })
    return
  }
  // Kazara satışı önleme: tercih açıksa kısa onay adımı göster.
  if (onayIste.value) {
    onayBekleyenSatis.value = true
    onayDialog.value = true
    return
  }
  await satisiTamamlaOnaysiz()
}

const satisOnayla = async () => {
  onayDialog.value = false
  onayBekleyenSatis.value = false
  await satisiTamamlaOnaysiz()
}

const satisOnayIptal = () => {
  onayDialog.value = false
  onayBekleyenSatis.value = false
}

const satisiTamamlaOnaysiz = async () => {
  // Re-entrancy: overlay butonu + Ctrl+S ayni anda iki fatura uretmesin.
  if (kaydediliyor.value) return
  if (nakitEksik.value) {
    toastBildirim.uyari(t('hizliSatis.nakitEksikUyari'))
    return
  }
  // Karma odeme: tender satirlari odenecek toplami tam kapatmalidir.
  if (tenderKullaniliyor.value && !tenderOzet.value.gecerli) {
    toastBildirim.uyari(t('hizliSatis.tenderEsitsiz'))
    return
  }
  if (!tenderKullaniliyor.value && odemeYontemi.value === 'TAKSIT' && (!taksitKurum.value.trim() || !taksitTutar.value || taksitTutar.value <= 0)) {
    hataGoster('taksit')
    toastBildirim.uyari(t('hizliSatis.taksitZorunlu'))
    return
  }
  // Veresiye yalniz gercek cari seciliyken gecerlidir (anlik/perakende satista yok).
  if (odemeYontemi.value === 'VERESIYE' && !musteriVarMi.value) {
    hataGoster('musteri')
    toastBildirim.uyari(t('hizliSatis.musteriGerekli'))
    return
  }
  // Sofor secildiyse teslimat adresi zorunlu; soforsuz satista adres sorulmaz.
  if (seciliSofor.value && !teslimatAdresi.value.trim()) {
    hataGoster('teslimatAdresi')
    toastBildirim.uyari(t('hizliSatis.teslimatAdresiGerekli'))
    return
  }
  kaydediliyor.value = true
  // Kampanya onizlemesini tazele: gonderilecek kampanya/kupon/hediye alanlari
  // ve yonetici onayi karari yalniz TAZE onizlemeden uretilir.
  await onizlemeTazele()
  if (sepet.value.length === 0) {
    kaydediliyor.value = false
    return
  }
  const kampanyaEngeli = satisOncesiKampanyaEngeli()
  if (kampanyaEngeli) {
    kaydediliyor.value = false
    if (kampanyaEngeli.tur === 'onay') yoneticiOnayAc('tamamla')
    else toastBildirim.uyari(t(kampanyaEngeli.anahtar))
    return
  }
  // Onizleme sonrasi toplam degisimini `usePosOdeme` watcher'lari (odenenTutar
  // senkronu) islesin; nakit yetersiz kaldiysa satis tamamlanmasin.
  await nextTick()
  if (nakitEksik.value) {
    kaydediliyor.value = false
    toastBildirim.uyari(t('hizliSatis.nakitEksikUyari'))
    return
  }
  // Kampanya/indirim sonrasi tender toplami hedefi kapatmiyor olabilir.
  if (tenderKullaniliyor.value && !tenderOzet.value.gecerli) {
    kaydediliyor.value = false
    toastBildirim.uyari(t('hizliSatis.tenderEsitsiz'))
    return
  }
  const kampanyaAlanlari = faturaAlanlari()
  // Idempotency anahtari satis BASLARKEN uretilir: hem ilk POST'a hem de ag
  // kopmasinda kuyruk kaydina AYNI anahtar gider. Once yalnizca kuyruga
  // eklenirken uretiliyordu; sunucu kaydi olusturup yanit kaybolursa kuyruk
  // YENI anahtarla tekrar gonderiliyor, iki fatura + iki stok cikisi olusuyordu.
  const satisAnahtari = idempotencyAnahtari()
  const veresiyeMi =
    odemeYontemi.value === 'VERESIYE' ||
    (tenderKullaniliyor.value && tenderOzet.value.kalanTutar > 0)
  const puanKullanimi = Math.max(0, Math.floor(Number(puanIndirimi.value) || 0))
  const satisVerisi = satisPayloadUret({
    cariHesapId: anlikMusteri.value ? null : seciliMusteri.value.id,
    cariHesapAdi: anlikMusteri.value ? t('hizliSatis.perakendeMusteri') : seciliMusteri.value.ad,
    tur: 'SATIS',
    durum: 'KESILDI',
    tarih: getLocalDateString(),
    aciklama: t('hizliSatis.hizliSatisAciklama'),
    indirim: indirimTutari.value,
    ...kampanyaAlanlari,
    ...(puanKullanimi > 0 ? { sadakatKullanPuan: puanKullanimi } : {}),
    ...(degisimKredisiUygulanan.value > 0 && acikDegisimKredisi.value?.id != null
      ? { degisimKrediId: acikDegisimKredisi.value.id }
      : {}),
    odenenTutar: veresiyeMi ? 0 : odenenTutar.value,
    odemeDurumu: odemeDurumEnum.value,
    odemeYontemi: odemeYontemi.value,
    kalemler: sepet.value.map((i) => ({ stokId: i.id, aciklama: i.ad, adet: i.miktar, birimFiyat: i.fiyat, kdvOrani: i.kdvOrani ?? 0 })),
    ekstra: {
      teslimEden: teslimEden.value || null,
      teslimDurumu: teslimDurumu.value || 'BEKLIYOR',
      teslimNotu: teslimNotu.value || null,
      taksitKurum: odemeYontemi.value === 'TAKSIT' ? taksitKurum.value : null,
      taksitTutar: odemeYontemi.value === 'TAKSIT' ? taksitTutar.value : null,
      taksitSayisi: odemeYontemi.value === 'TAKSIT' ? taksitSayisi.value : null,
      kasaId: odemeYontemi.value === 'NAKIT' ? (seciliKasa.value || null) : null,
      bankaId: odemeYontemi.value === 'HAVALE' || (odemeYontemi.value === 'KART' && !seciliPos.value)
        ? (seciliBanka.value || null)
        : null,
      kartaBankaAktar: odemeYontemi.value === 'KART' && !seciliPos.value && !!seciliBanka.value,
      // POS terminali seçilirse tutar anında bankaya yazılmaz; POS gün sonunda komisyon
      // düşülerek terminalin bankasına aktarılır (çift giriş önlenir).
      posTerminaliId: odemeYontemi.value === 'KART' ? (seciliPos.value || null) : null,
      komisyonTutar: odemeYontemi.value === 'KART' && seciliPos.value ? hesaplananKomisyon.value : null
    }
  })
  // v1.49: karma odemede tender satirlari gonderilir; ozet alanlar backend'de
  // satirlardan yeniden turetilir (istemci degeri bilgilendirme amaclidir).
  if (tenderKullaniliyor.value) {
    satisVerisi.odemeler = tenderOdemeSatirlari.value
    satisVerisi.odenenTutar = tenderOzet.value.odenenTutar
    satisVerisi.odemeYontemi = etkinOdemeYontemi.value
  }
  try {
    const yanit = await faturaAPI.create(satisVerisi, satisAnahtari)
    satisBasarili(yanit)
  } catch (e) {
    // Ağ yoksa satışı kuyruğa al (offline satış). Şoför ataması da kuyrukla
    // taşınır; bağlantı gelince fatura oluşup teslimat kaydı otomatik açılır.
    // Kuyruk kaydı ILK POST'un anahtarını taşır (mükerrer fatura yok).
    if (!e?.response) {
      // Kupon/hediye ceki/yonetici onayi gerektiren satis cevrimdisiyken
      // kuyruga YAZILMAZ (veri butunlugu): kullanici uyarilir, sepet korunur.
      const kuyrukEngeli = cevrimdisiEngel()
      let kuyrukEngeliSon = cevrimdisiEkEngeli(kuyrukEngeli, puanKullanimi, veresiyeMi)
      if (!kuyrukEngeliSon && degisimKredisiUygulanan.value > 0) kuyrukEngeliSon = 'hizliSatis.cevrimdisiDegisimKrediEngel'
      if (kuyrukEngeliSon) {
        toastBildirim.uyari(t(kuyrukEngeliSon))
      } else {
        // Once KUYRUĞA YAZ; ancak yazım başarılıysa kullanıcıya bildir ve sepeti
        // temizle. Böylece "kuyruğa alındı" mesajı yazılamamış bir satış için
        // gösterilmez (Y6).
        let kuyruklandi = false
        try {
          await offlineKuyruk.ekle(satisVerisi, teslimatMetaUret(), satisAnahtari)
          kuyruklandi = true
        } catch {
          // Depolama yazılamadı (kota dolu / gizli mod): satış ne sunucuda ne
          // kuyrukta. Sepet KORUNUR, "kuyruğa alındı" denmez; bloklayıcı hata.
          kuyrukHatasiAc(satisVerisi, satisAnahtari)
        }
        if (kuyruklandi) {
          odemeOverlayAcik.value = false
          toast.add({
            severity: 'warn',
            summary: t('hizliSatis.cevrimdisiKuyruk'),
            detail: t('hizliSatis.baglantiGelince'),
            life: 4000
          })
          try {
            fisiYazdir()
          } catch {
            /* empty */
          }
          sepetiTemizle()
        }
      }
    } else if (krediLimitiHatasiMi(e)) {
      // Kredi limiti sunucu tarafında engellendi; açık onayla bayrak gönderilerek
      // tekrar denenir. Onayli deneme AYRI anahtar kullanir: sunucu ilk anahtarin
      // reddini de cache'liyorsa tekrar ayni reddi alirdik (ilk denemede kayit
      // olusmadigi icin yeni anahtar mukerrer fatura uretmez).
      const krediOnayAnahtari = `${satisAnahtari}-kredi`
      confirm.require({
        message: (hataMesaji(e) || t('hizliSatis.satisBasarisiz')) + ' ' + t('faturalar.krediLimitiDevam'),
        header: t('faturalar.krediLimitiBaslik'),
        icon: 'pi pi-exclamation-triangle',
        acceptLabel: t('faturalar.krediLimitiOnayla'),
        rejectLabel: t('common.vazgec'),
        accept: async () => {
          const krediVerisi = { ...satisVerisi, krediLimitiGormezdenGel: true }
          try {
            satisBasarili(await faturaAPI.create(krediVerisi, krediOnayAnahtari))
          } catch (e2) {
            if (!e2?.response) {
              const kuyrukEngeli2 = cevrimdisiEngel()
              let kuyrukEngeli2Son = cevrimdisiEkEngeli(kuyrukEngeli2, puanKullanimi, veresiyeMi)
              if (!kuyrukEngeli2Son && degisimKredisiUygulanan.value > 0) kuyrukEngeli2Son = 'hizliSatis.cevrimdisiDegisimKrediEngel'
              if (kuyrukEngeli2Son) {
                toastBildirim.uyari(t(kuyrukEngeli2Son))
              } else {
                let kuyruklandi = false
                try {
                  await offlineKuyruk.ekle(krediVerisi, teslimatMetaUret(), krediOnayAnahtari)
                  kuyruklandi = true
                } catch {
                  kuyrukHatasiAc(krediVerisi, krediOnayAnahtari)
                }
                if (kuyruklandi) {
                  odemeOverlayAcik.value = false
                  toast.add({
                    severity: 'warn',
                    summary: t('hizliSatis.cevrimdisiKuyruk'),
                    detail: t('hizliSatis.baglantiGelince'),
                    life: 4000
                  })
                  sepetiTemizle()
                }
              }
            } else {
              toastBildirim.hata(hataMesaji(e2) || t('hizliSatis.satisBasarisiz'))
            }
          }
        }
      })
    } else {
      toastBildirim.hata(hataMesaji(e) || t('hizliSatis.satisBasarisiz'))
    }
  }
  kaydediliyor.value = false
}

// Başarılı satış sonrası ortak işlemler (normal ve kredi limiti onaylı akış).
const satisBasarili = (yanit) => {
  // Yeni akista odeme overlay'i basarili satistan sonra kapanir.
  odemeOverlayAcik.value = false
  // Puan sonuclari yanittan gelir; yoksa istemci tarafindaki kullanim yedek.
  const kullanilanPuan = Number(yanit?.data?.sadakatKullanilanPuan ?? puanIndirimi.value) || 0
  const kazanilanPuan = Number(yanit?.data?.sadakatKazanilanPuan ?? 0) || 0
  const musteriBakiyeSnap = musteriVarMi.value ? (seciliMusteri.value?.bakiye ?? null) : null
  const musteriPuanSnap = musteriVarMi.value ? (seciliMusteri.value?.sadakatPuan ?? null) : null
  // Fis anlik goruntusu: sepet temizlendikten sonra da yeniden yazdirilabilir.
  sonSepet.value = sepet.value.map((i) => ({ ...i }))
  sonFisOzet.value = {
    toplam: toplam.value,
    indirimDegeri: indirimDegeri.value,
    indirimTipi: indirimTipi.value,
    indirimTutari: indirimTutari.value,
    genelToplam: genelToplam.value,
    odenenTutar: etkinOdenenTutar.value,
    kalanTutar: etkinKalanTutar.value,
    toplamAgirlik: toplamAgirlik.value,
    musteriAdi: musteriAdi.value,
    teslimEden: teslimEden.value,
    teslimDurumu: teslimDurumu.value,
    teslimNotu: teslimNotu.value,
    odemeDurumText: odemeDurumText.value,
    fisModu: fisFiyatliGecici.value,
    kampanyaIndirimi: kampanyaIndirimi.value,
    hediyeCekiTutari: hediyeCekiTutari.value,
    hediyeCekiKodu: hediyeCekiKodu.value,
    sadakatKullanilanPuan: kullanilanPuan,
    sadakatKazanilanPuan: kazanilanPuan,
    musteriBakiye: musteriBakiyeSnap,
    musteriSadakatPuan: musteriPuanSnap
  }
  fisNo.value = yanit.data?.faturaNumarasi || fisNo.value
  simdikiTarih.value = formatDateTime(new Date())
  // Sonuc durumu + ozet (`usePosSatisGecmisi`) — tutarlar buradan verilir.
  satisSonucunuKaydet(yanit, {
    genelToplam: genelToplam.value,
    odenenTutar: etkinOdenenTutar.value,
    kalanTutar: etkinKalanTutar.value,
    odemeYontemi: etkinOdemeYontemi.value,
    paraUstu: paraUstu.value,
    fisModu: fisFiyatliGecici.value,
    sadakatKullanilanPuan: kullanilanPuan,
    sadakatKazanilanPuan: kazanilanPuan
  })
  toastBildirim.basarili(t('hizliSatis.satisTamamlandi') + ' - ' + formatCurrency(genelToplam.value))
  // Sofor secimi/tutarlar sepet temizlenince sifirlanacagi icin teslimat
  // meta'sini SIMDI al; arka plan isleri temizlikten sonra da dogru calissin.
  const teslimatMeta = teslimatMetaUret()
  // Kasa "yeni satisa hazir" olsun: sepeti hemen temizle ve odagi barkod
  // kutusuna geri ver. Fis yazdirma ve arka plan tazelemeleri UI boyandiktan
  // sonra (nextTick) calisir; kasiyeri bekletmez.
  sepetiTemizle()
  alinanNakit.value = 0
  // Fiş modu satış başına geçiciydi: sunucu ayarına dön.
  fisFiyatliGecici.value = fisFiyatli.value
  nextTick(() => {
    odakla(barkodInputRef)
    if (otomatikYazdir.value) {
      try {
        fisiYazdir(yanit.data?.faturaNumarasi)
      } catch {
        /* empty */
      }
    }
    // Sofor secildiyse teslimat kaydi acilir (fatura olustuktan sonra).
    teslimatKaydiniOlustur(yanit.data?.id, teslimatMeta)
    gunlukSatislariYukle()
    kasalariYukle()
  })
}

// Son satisi iptal et (stok geri alinir). Iptal cagrisi ve sonuc/hata
// bildirimleri `usePosSatisGecmisi` icinde; burada iptal SONRASI bu ekrana ozgu
// tazelemeler yapilir (stok onbellegi + kasa listesi).
const sonSatisiIptalEt = () =>
  sonSatisiIptalEtCekirdek(async () => {
    // Satis iptal sonrasi stok onbellegi tazelenir.
    stokStore.getAll({ size: 200 })
    kasalariYukle()
  })

// Satış özeti kapatılıp yeni satışa hazırlanır: barkod alanı odaklanır.
const yeniSatisaBasla = () => {
  satisOzetiKapat()
  nextTick(() => odakla(barkodInputRef))
}

// Özet X / Esc / "Yeni Satış" ile kapansa da odak barkod alanına döner.
// Önceden odak dialog içinde kalıyor, kasiyer bir sonraki okutma için fareyle
// kutuya tıklamak zorunda kalıyordu (USB tarayıcı da boşa okuma yapıyordu).
watch(satisOzetDialog, (acik) => {
  if (!acik) nextTick(() => odakla(barkodInputRef))
})

// Satış tamamlandıktan sonra: temizle (geri alınamaz) ve perakende moduna dön.
const sepetiTemizle = () => {
  // Sepet durumu (satirlar + geri alma pencereleri + aktif satir) ve odeme
  // alanlari composable'larin isi; burada yalniz KARSI ALAN (musteri/teslimat)
  // sifirlanir.
  sepetiSifirla()
  odemeSifirla()
  kampanyaSifirla()
  seciliMusteri.value = null
  musteriGiris.value = ''
  seciliSofor.value = null
  teslimatAdresi.value = ''
  teslimDurumu.value = 'BEKLIYOR'
  teslimNotu.value = ''
  musteriModu.value = 'perakende'
}

// POS klavye kisayollari: 25+ kisayol, once TEK bir `handlePosKeys` icinde
// ic ice `if` zinciriydi. Artik `usePosKisayollar` icinde bagimsiz gruplar
// (fonksiyon tuslari / izgara modu / sepet gezinme / harfler) olarak duruyor ve
// `window` dinleyicileri de orada baglaniyor. Siralama kurali (fonksiyon tuslari
// once, izgara modu "oda" gibi, harfler yazarken devre disi) composable
// icinde yorumla belgeli.
// Modal/overlay acikken POS kisayollari susar (yalnizca Esc global katmana kalir).
const overlayAcik = computed(
  () =>
    odemeOverlayAcik.value ||
    yoneticiOnayDialog.value ||
    yeniMusteriDialog.value ||
    scannerAcik.value ||
    satisOzetDialog.value ||
    onayDialog.value ||
    kuyrukHatasiDialog.value ||
    bugunkuDialog.value ||
    iadeDialogAcik.value ||
    hizliUrunDialog.value
)

usePosKisayollar(
  {
    // durum
    overlayAcik,
    odemeOverlayAcik,
    urunIzgaraOdak,
    urunIzgaraIndeks,
    urunIzgaraRakam,
    gorunenUrunler,
    sepet,
    aktifSatir,
    musteriModu,
    odemeDurumu,
    odemeYontemi,
    // DOM ref'leri
    barkodInputRef,
    musteriPaneliRef,
    // eylemler
    sepetiGeriAlinabilirTemizle,
    urunIzgarayaGir,
    urunIzgaradanCik,
    urunIzgarayiOdakla,
    urunIzgaraHareket,
    urunIzgaraSec,
    adetPopoverAc,
    odaklaUrunArama,
    odaklaAktifAdet,
    bugunkuSatislariAc,
    fisOnizlemeToggle,
    termalYazdir,
    // `satisiTamamla` BILINCLI LISTEDE YOK: F9/F10 artik satisi tamamlamiyor
    // (kazara kayit engellendi), baska bir tus de tamamlamayi tetiklemiyor.
    miktarAzalt,
    sepetSil,
    fisDegiskeniniDegistir,
    geriAlYap,
    aktifSatiriCogalt,
    favoriKisayolu
    // `ipucuToggle` BILINCLI LISTEDE YOK: `?` tusu `useKisayollar`'a ait
    // (`ipucu: () => ipucuToggle()` kaydi yukarida). Buraya da eklenseydi ayni
    // tus iki kez islenir ve ipucu acilip kapanirdi.
  },
  {
    t,
    bildir: (severity, detail) =>
      toast.add({ severity, summary: t('common.toastInfo'), detail, life: 2000 })
  }
)
</script>

<style>
@import '../assets/pos-panels.css';
</style>

<style scoped>
@import '../assets/pos-hizli-satis.css';

/* =========================================================================
   MOBIL POS DUZENI (<=640px)
   -------------------------------------------------------------------------
   OLCUM (390px): baslik 103px + arac cubugu 120px = 223px sabit ust alan;
   844px yuksekliginde urun izgarasina yalnizca ~2 satir kaliyordu.
   Arac cubugu, filtre dugmesi alt satira dustugu icin 120px'ti.
   Degisiklikler yalnizca duzen/olcu: hicbir aksiyon kaldirilmaz.
   ========================================================================= */
@media (max-width: 640px) {
  /* Uygulama breadcrumb'i sayfa adini ("Hizli Satis") zaten gosteriyor;
     POS basligindaki buyuk tekrar mobilde dikey alani yiyordu. */
  .pos-marka-metin strong {
    display: none;
  }
  /* Arama kutusu + kamera + filtre TEK satirda kalir (once filtre alt satira
     dusuyordu: 120px). */
  .pos-arac-cubugu {
    flex-wrap: nowrap;
  }
  .komut-kutu-girdi {
    height: 44px;
    min-width: 0;
    padding-right: 5.75rem;
  }
  .komut-kutu-kamera {
    width: 44px;
    height: 44px;
  }
  .komut-kutu-temizle {
    right: 3.25rem;
    width: 32px;
    height: 32px;
  }
  .filtre-btn {
    flex: 0 0 auto;
    min-height: 44px;
    padding-block: 0;
  }
  /* Sabit "sepet" FAB'i (<=1280px) son urun kartlarinin uzerine biniyordu;
     izgaraya nefes payi birakilir. */
  .product-grid {
    padding-bottom: 84px;
  }
}

@media (max-width: 520px) {
  .filtre-btn {
    width: 44px;
    justify-content: center;
    padding-inline: 0;
    gap: 0;
    overflow: hidden;
  }
  /* Fis onizleme basligi: "Fis Onizleme" etiketi 2 satira sikisip Yazdir
     dugmesinin altinda kaliyordu (olcum: etikete ~33px kaliyordu). */
  .fis-baslik-satir {
    flex-wrap: wrap;
    row-gap: var(--space-2);
  }
  .fis-detay-ozet {
    flex: 1 1 auto;
    white-space: nowrap;
  }
  .fis-ayarlar {
    margin-left: auto;
  }
}

/* Tablet araliginda (540-900px) izgara tek sutuna dusuyordu: app.css'teki
   genel kart-izgarasi kurali `grid-template-columns: 1fr !important` ile
   eziyordu (768px'te 744px genisliginde tek kart). Cozum artik app.css'te
   POS'a ozgu TEK yerde: `.pos-container .product-grid` (daha yuksek
   ozgulluk, genel kural kaldirilmadan). Burada tekrar `!important` yazmak
   iki kurali yaris halinde birakiyordu; kaldirildi. */

@media (max-width: 480px) {
  /* Kullanici adi + marka + 3 ikon 320px'te 2 satira tasiyordu (103px).
     Kullanici kimligi kenar cubugu/hesap menusunde mevcut. */
  .user-info {
    display: none;
  }
}

/* Cok satanlar iskeleti: veri gelene kadar cip satirinin yuksekligini tutar
   (olculen cip yuksekligi 49px). Boylece blok eklendiginde altindaki urun
   izgarasi asagi kaymaz. */
.cok-satan-iskelet {
  flex: 0 0 auto;
  width: 132px;
  height: 49px;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
  opacity: 0.6;
}

/* ------------------------------------------------------------------------
   DOKUNMA HEDEFLERI (kasa tableti / telefon): 44x44 CSS px.
   Masaustu olculeri (fare) DEGISMEZ.
   ------------------------------------------------------------------------ */
@media (pointer: coarse) {
  .pos-ikon-btn,
  .pos-tercih-btn,
  .pos-ipucu-btn,
  .kart-modu-btn {
    width: 44px;
    height: 44px;
  }
  .kategori-cipler {
    scroll-snap-type: x proximity;
    scrollbar-width: thin;
  }
  .kategori-cip {
    min-height: var(--dokunma-hedef);
    padding-inline: var(--space-5);
    scroll-snap-align: start;
  }
  .cok-satanlar-grid {
    scroll-snap-type: x proximity;
  }
  .cok-satan-chip {
    min-height: 44px;
    scroll-snap-align: start;
  }
  .park-btn,
  .park-chip {
    min-height: 44px;
  }
  .fis-modu-satir :deep(.p-selectbutton .p-button) {
    min-height: 44px;
  }
  .adet-popover .adet-btn {
    min-width: 44px;
    min-height: 44px;
  }
}
</style>

<style>
/* Fis onizleme yazdirmasi yalnizca `<details>` acikken (body sinifi)
   devreye girer. Once bu blok unscoped `body * { visibility: hidden }`
   kullaniyordu; route prefetch'i CSS'i tum uygulamaya yukledigi icin diger
   ekranlarin ciktisi bos sayfaya donuyordu. */
@media print {
  body.pos-fis-yazdirma * {
    visibility: hidden;
  }
  body.pos-fis-yazdirma #fisOnizleme,
  body.pos-fis-yazdirma #fisOnizleme * {
    visibility: visible;
  }
  body.pos-fis-yazdirma #fisOnizleme {
    position: fixed;
    top: 0;
    left: 0;
    width: 80mm;
    padding: 10mm;
    background: white;
    color: black;
    font-size: var(--font-xs);
    font-family: 'Courier New', monospace;
  }
}
</style>