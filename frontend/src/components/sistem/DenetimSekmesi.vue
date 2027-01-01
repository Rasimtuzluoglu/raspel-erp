<template>
  <div class="sm-icerik">
    <div
      class="sm-alt-sekmeler"
      role="tablist"
      :aria-label="t('sistem.audit.altAria')"
    >
      <button
        v-for="alt in altSekmeler"
        :key="alt.id"
        type="button"
        role="tab"
        class="sm-alt-sekme"
        :class="{ 'sm-alt-sekme--aktif': aktifAlt === alt.id }"
        :aria-selected="aktifAlt === alt.id ? 'true' : 'false'"
        :data-test="`audit-alt-${alt.id}`"
        @click="aktifAlt = alt.id"
      >
        <i
          :class="alt.icon"
          aria-hidden="true"
        />
        {{ alt.label }}
      </button>
    </div>

    <!-- OLAY LISTESI -->
    <template v-if="aktifAlt === 'olaylar'">
      <div class="sm-kart">
        <div class="sm-filtre-bar">
          <div class="sm-filtre-grid">
            <div class="sm-alan">
              <label for="audit-baslangic">{{ t('sistem.audit.baslangic') }}</label>
              <AppDatePicker
                id="audit-baslangic"
                v-model="filtre.baslangic"
                :aria-label="t('sistem.audit.baslangic')"
              />
            </div>
            <div class="sm-alan">
              <label for="audit-bitis">{{ t('sistem.audit.bitis') }}</label>
              <AppDatePicker
                id="audit-bitis"
                v-model="filtre.bitis"
                :aria-label="t('sistem.audit.bitis')"
              />
            </div>
            <div class="sm-alan">
              <label for="audit-kullanici">{{ t('sistem.audit.audit__kullanici') }}</label>
              <Select
                id="audit-kullanici"
                v-model="filtre.kullaniciId"
                :options="kullaniciSecenekleri"
                option-label="label"
                option-value="value"
                class="w-full"
                :aria-label="t('sistem.audit.audit__kullanici')"
              />
            </div>
            <div class="sm-alan">
              <label for="audit-islem">{{ t('sistem.audit.audit__islem') }}</label>
              <Select
                id="audit-islem"
                v-model="filtre.islem"
                :options="islemSecenekleri"
                option-label="label"
                option-value="value"
                class="w-full"
                :aria-label="t('sistem.audit.audit__islem')"
              />
            </div>
            <div class="sm-alan">
              <label for="audit-entity">{{ t('sistem.audit.entity') }}</label>
              <Select
                id="audit-entity"
                v-model="filtre.entityAdi"
                :options="entitySecenekleri"
                option-label="label"
                option-value="value"
                class="w-full"
                :aria-label="t('sistem.audit.entity')"
              />
            </div>
            <div class="sm-alan">
              <label for="audit-entity-id">{{ t('sistem.audit.entityId') }}</label>
              <InputText
                id="audit-entity-id"
                v-model="filtre.entityId"
                inputmode="numeric"
                :aria-label="t('sistem.audit.entityId')"
              />
            </div>
            <div class="sm-alan">
              <label for="audit-modul">{{ t('sistem.audit.audit__modul') }}</label>
              <InputText
                id="audit-modul"
                v-model="filtre.modul"
                :aria-label="t('sistem.audit.audit__modul')"
              />
            </div>
            <div class="sm-alan">
              <label for="audit-kaynak">{{ t('sistem.audit.audit__kaynak') }}</label>
              <InputText
                id="audit-kaynak"
                v-model="filtre.kaynak"
                :aria-label="t('sistem.audit.audit__kaynak')"
              />
            </div>
            <div class="sm-alan">
              <label for="audit-min-risk">{{ t('sistem.audit.minRisk') }}</label>
              <InputNumber
                id="audit-min-risk"
                v-model="filtre.minRisk"
                :min="0"
                :max="100"
                class="w-full"
                :aria-label="t('sistem.audit.minRisk')"
              />
            </div>
            <div class="sm-alan sm-alan-genis">
              <label for="audit-arama">{{ t('sistem.audit.arama') }}</label>
              <InputText
                id="audit-arama"
                v-model="filtre.q"
                :placeholder="t('sistem.audit.aramaPlaceholder')"
                :aria-label="t('sistem.audit.arama')"
                @keyup.enter="sayfaSifirlaVeYukle"
              />
            </div>
            <div class="sm-alan">
              <label for="audit-correlation">{{ t('sistem.audit.correlationId') }}</label>
              <InputText
                id="audit-correlation"
                v-model="filtre.correlationId"
                :aria-label="t('sistem.audit.correlationId')"
                @keyup.enter="sayfaSifirlaVeYukle"
              />
            </div>
            <div class="sm-alan">
              <label>{{ t('sistem.audit.basarili') }}</label>
              <Select
                v-model="filtre.basarili"
                :options="basariliSecenekleri"
                option-label="label"
                option-value="value"
                class="w-full"
                :aria-label="t('sistem.audit.basarili')"
              />
            </div>
          </div>

          <div class="sm-filtre-aksiyonlar">
            <div class="sm-satir-grup">
              <Button
                :label="t('sistem.audit.hizli24')"
                size="small"
                outlined
                @click="hizliAralik(1)"
              />
              <Button
                :label="t('sistem.audit.hizli7')"
                size="small"
                outlined
                @click="hizliAralik(7)"
              />
              <Button
                :label="t('sistem.audit.hizli30')"
                size="small"
                outlined
                @click="hizliAralik(30)"
              />
              <label class="sm-satir-grup">
                <Checkbox
                  v-model="filtre.riskli"
                  :binary="true"
                  input-id="audit-riskli"
                  :aria-label="t('sistem.audit.sadeceRiskli')"
                />
                <span>{{ t('sistem.audit.sadeceRiskli') }}</span>
              </label>
            </div>
            <div class="sm-satir-grup">
              <Button
                :label="t('sistem.audit.zincir.dogrula')"
                icon="pi pi-shield"
                size="small"
                outlined
                :loading="zincirYukleniyor"
                @click="zincirDogrula"
              />
              <Button
                :label="t('sistem.audit.csv')"
                icon="pi pi-download"
                size="small"
                outlined
                @click="csvDisaAktar"
              />
              <Button
                :label="t('sistem.temizle')"
                icon="pi pi-filter-slash"
                size="small"
                text
                @click="filtreTemizle"
              />
              <Button
                :label="t('sistem.uygula')"
                icon="pi pi-search"
                size="small"
                :loading="yukleniyor"
                @click="sayfaSifirlaVeYukle"
              />
            </div>
          </div>
        </div>

        <div
          v-if="zincirSonuc"
          class="sm-bilgi-kutu"
          :class="zincirSonuc.gecerli ? 'sm-bilgi-kutu' : 'sm-tehlike-kutu'"
          role="status"
        >
          <strong>{{ t('sistem.audit.zincir.zincir__baslik') }}:</strong>
          <span v-if="zincirSonuc.gecerli"> {{ t('sistem.audit.zincir.gecerli') }} </span>
          <span v-else> {{ t('sistem.audit.zincir.bozuk') }} </span>
          <span> - {{ t('sistem.audit.zincir.kontrolEdilen') }}: {{ zincirSonuc.kontrolEdilen ?? 0 }}</span>
          <template v-if="!zincirSonuc.gecerli">
            <span v-if="zincirSonuc.bozukKayitId != null">, {{ t('sistem.audit.zincir.bozukKayit') }}: {{ zincirSonuc.bozukKayitId }}</span>
            <span v-if="zincirSonuc.neden">, {{ t('sistem.audit.zincir.neden') }}: {{ zincirSonuc.neden }}</span>
          </template>
        </div>
      </div>

      <div class="sm-kart">
        <div class="sm-kart-ust">
          <h2 class="sm-kart-baslik">
            {{ t('sistem.audit.kayitlar') }}
            <span class="sm-rozet">{{ t('sistem.kayitSayisi', { n: toplamKayit }) }}</span>
          </h2>
          <div class="sm-satir-grup">
            <Button
              icon="pi pi-refresh"
              size="small"
              text
              :aria-label="t('sistem.yenile')"
              :loading="yukleniyor"
              @click="olaylariYukle"
            />
          </div>
        </div>

        <div
          v-if="yukleniyor"
          class="sm-yukleniyor"
        >
          <i
            class="pi pi-spin pi-spinner"
            aria-hidden="true"
          />
          {{ t('sistem.yukleniyor') }}
        </div>
        <div
          v-else-if="!olaylar.length"
          class="sm-bos"
        >
          <i
            class="pi pi-inbox"
            aria-hidden="true"
          />
          <span>{{ t('sistem.audit.bos') }}</span>
        </div>
        <template v-else>
          <div class="sm-tablo-sarici">
            <table class="sm-tablo">
              <thead>
                <tr>
                  <th scope="col">
                    {{ t('sistem.audit.tablo.tablo__tarih') }}
                  </th>
                  <th scope="col">
                    {{ t('sistem.audit.tablo.tablo__kullanici') }}
                  </th>
                  <th scope="col">
                    {{ t('sistem.audit.tablo.tablo__islem') }}
                  </th>
                  <th scope="col">
                    {{ t('sistem.audit.tablo.tablo__kaynak') }}
                  </th>
                  <th scope="col">
                    {{ t('sistem.audit.tablo.tablo__entity') }}
                  </th>
                  <th scope="col">
                    {{ t('sistem.audit.tablo.tablo__aciklama') }}
                  </th>
                  <th scope="col">
                    {{ t('sistem.audit.tablo.risk') }}
                  </th>
                  <th scope="col">
                    {{ t('sistem.audit.tablo.tablo__durum') }}
                  </th>
                  <th scope="col">
                    {{ t('sistem.audit.tablo.islemler') }}
                  </th>
                </tr>
              </thead>
              <tbody>
                <tr
                  v-for="olay in olaylar"
                  :key="olay.id"
                  class="sm-tablo-satir-tikla"
                  :class="{ 'sm-satir-riskli': riskliMi(olay) }"
                  @click="olayAc(olay)"
                >
                  <td class="sm-hucre-dar">
                    {{ formatTarihSaat(olay.tarih) }}
                  </td>
                  <td>{{ olay.kullaniciAd || olay.kullaniciId || '-' }}</td>
                  <td>
                    <span class="sm-rozet">{{ olay.islem || '-' }}</span>
                  </td>
                  <td>
                    <span v-if="olay.kaynak">{{ olay.kaynak }} / </span>{{ olay.modul || '-' }}
                  </td>
                  <td>
                    <template v-if="olay.entityAdi">
                      <button
                        type="button"
                        class="sm-link"
                        @click.stop="kayitAc(olay.entityAdi, olay.entityId)"
                      >
                        {{ olay.entityAdi }}{{ olay.entityId != null ? `#${olay.entityId}` : '' }}
                      </button>
                    </template>
                    <span v-else>-</span>
                  </td>
                  <td class="sm-kisalt">
                    {{ olay.aciklama || '-' }}
                  </td>
                  <td>
                    <span
                      v-if="olay.riskSkoru != null"
                      class="sm-rozet"
                      :class="riskRozetSinifi(olay.riskSkoru)"
                    >{{ olay.riskSkoru }}</span>
                    <span v-else>-</span>
                  </td>
                  <td>
                    <span
                      class="sm-rozet"
                      :class="olay.basarili === false ? 'sm-rozet--kotu' : 'sm-rozet--iyi'"
                    >
                      {{ olay.basarili === false ? t('sistem.audit.basarisiz') : t('sistem.audit.basarili') }}
                    </span>
                  </td>
                  <td class="sm-hucre-dar">
                    <Button
                      v-if="olay.correlationId"
                      :label="t('sistem.audit.iziAc')"
                      size="small"
                      text
                      @click.stop="isiAc(olay.correlationId)"
                    />
                  </td>
                </tr>
              </tbody>
            </table>
          </div>

          <div class="sm-filtre-aksiyonlar">
            <span class="sm-alt-not">{{ t('sistem.audit.kayitlar') }}: {{ toplamKayit }}</span>
            <div class="sm-satir-grup">
              <Button
                :label="t('sistem.onceki')"
                size="small"
                outlined
                :disabled="sayfa <= 0"
                @click="sayfaDegistir(-1)"
              />
              <span class="sm-alt-not">{{ t('sistem.sayfa', { n: sayfa + 1 }) }} / {{ Math.max(1, toplamSayfa) }}</span>
              <Button
                :label="t('sistem.sonraki')"
                size="small"
                outlined
                :disabled="sayfa + 1 >= toplamSayfa"
                @click="sayfaDegistir(1)"
              />
            </div>
          </div>
        </template>
      </div>
    </template>

    <!-- ISLEM IZI -->
    <div
      v-else-if="aktifAlt === 'iz'"
      class="sm-kart"
    >
      <div>
        <h2 class="sm-kart-baslik">
          {{ t('sistem.audit.iz.iz__baslik') }}
        </h2>
        <p class="sm-alt-not">
          {{ t('sistem.audit.iz.iz__aciklama') }}
        </p>
      </div>
      <div class="sm-satir-grup">
        <InputText
          v-model="izCorrelation"
          :placeholder="t('sistem.audit.iz.placeholder')"
          class="sm-girdi-genis"
          :aria-label="t('sistem.audit.correlationId')"
          @keyup.enter="izYukle"
        />
        <Button
          :label="t('sistem.audit.iz.ac')"
          icon="pi pi-search"
          :loading="izYukleniyor"
          @click="izYukle"
        />
      </div>
      <div
        v-if="izYukleniyor"
        class="sm-yukleniyor"
      >
        <i
          class="pi pi-spin pi-spinner"
          aria-hidden="true"
        />
        {{ t('sistem.yukleniyor') }}
      </div>
      <div
        v-else-if="izSonuc && !izZamanCizelgesi.length"
        class="sm-bos"
      >
        <span>{{ t('sistem.audit.iz.iz__bos') }}</span>
      </div>
      <template v-else-if="izSonuc">
        <span class="sm-alt-not">{{ t('sistem.audit.iz.toplam', { n: izZamanCizelgesi.length }) }}</span>
        <ol
          class="sm-zaman-cizelgesi"
          data-test="audit-iz-zaman-cizelgesi"
        >
          <li
            v-for="(oge, indeks) in izZamanCizelgesi"
            :key="`${oge.tur}-${indeks}`"
            class="sm-zaman-oge"
          >
            <div class="sm-zaman-ust">
              <div class="sm-satir-grup">
                <span
                  class="sm-rozet"
                  :class="ogeRozezSinifi(oge.tur)"
                >{{ ogeEtiketi(oge.tur) }}</span>
                <strong>{{ ogeBasligi(oge) }}</strong>
              </div>
              <span class="sm-zaman-tarih">{{ formatTarihSaat(oge.tarih) }}</span>
            </div>
            <p
              v-if="oge.tur === 'olay' && oge.veri.aciklama"
              class="sm-alt-not"
            >
              {{ oge.veri.aciklama }}
            </p>
            <div
              v-if="oge.tur === 'degisiklik'"
              class="sm-icerik"
            >
              <JsonDiff
                :eski="oge.veri.eskiDeger"
                :yeni="oge.veri.yeniDeger"
                :degisen-alanlar="oge.veri.degisenAlanlar"
              />
            </div>
            <div
              v-if="oge.tur === 'hata'"
              class="sm-pre"
            >
              {{ oge.veri.mesaj || oge.veri.stackTrace || '-' }}
            </div>
            <div class="sm-satir-grup">
              <Button
                v-if="oge.tur === 'olay'"
                :label="t('sistem.detay')"
                size="small"
                text
                @click="olayAc(oge.veri)"
              />
              <span
                v-if="oge.veri.correlationId && oge.tur !== 'degisiklik'"
                class="sm-meta-etiket"
              >{{ oge.veri.correlationId }}</span>
            </div>
          </li>
        </ol>
      </template>
    </div>

    <!-- KAYIT GECMISI -->
    <div
      v-else
      class="sm-icerik"
    >
      <div class="sm-kart">
        <div>
          <h2 class="sm-kart-baslik">
            {{ t('sistem.audit.kayit.kayit__baslik') }}
          </h2>
          <p class="sm-alt-not">
            {{ t('sistem.audit.kayit.kayit__aciklama') }}
          </p>
        </div>
        <div class="sm-filtre-grid">
          <div class="sm-alan">
            <label for="audit-kayit-turu">{{ t('sistem.audit.kayit.varlikTuru') }}</label>
            <Select
              id="audit-kayit-turu"
              v-model="kayitForm.varlikTuru"
              :options="varlikTuruSecenekleri"
              option-label="label"
              option-value="value"
              class="w-full"
              editable
              :aria-label="t('sistem.audit.kayit.varlikTuru')"
            />
          </div>
          <div class="sm-alan">
            <label for="audit-kayit-id">{{ t('sistem.audit.kayit.varlikId') }}</label>
            <InputText
              id="audit-kayit-id"
              v-model="kayitForm.varlikId"
              :placeholder="t('sistem.audit.kayit.ornek')"
              :aria-label="t('sistem.audit.kayit.varlikId')"
              @keyup.enter="kayitYukle"
            />
          </div>
        </div>
        <div class="sm-satir-grup">
          <Button
            :label="t('sistem.audit.kayit.kayit__ac')"
            icon="pi pi-history"
            :loading="kayitYukleniyor"
            @click="kayitYukle"
          />
        </div>
      </div>

      <div
        v-if="kayitYukleniyor"
        class="sm-yukleniyor"
      >
        <i
          class="pi pi-spin pi-spinner"
          aria-hidden="true"
        />
        {{ t('sistem.yukleniyor') }}
      </div>
      <div
        v-else-if="kayitSonuc"
        class="sm-icerik"
      >
        <div class="sm-kart">
          <h2 class="sm-kart-baslik">
            {{ t('sistem.audit.kayit.kayit__degisiklikler') }}
            <span class="sm-rozet">{{ t('sistem.kayitSayisi', { n: kayitDegisiklikleri.length }) }}</span>
          </h2>
          <p
            v-if="!kayitDegisiklikleri.length"
            class="sm-bos-yazi"
          >
            {{ t('sistem.audit.kayit.kayit__bos') }}
          </p>
          <div
            v-for="degisiklik in kayitDegisiklikleri"
            :key="degisiklik.id"
            class="sm-kart"
          >
            <div class="sm-zaman-ust">
              <div class="sm-satir-grup">
                <span class="sm-rozet sm-rozet--bilgi">{{ degisiklik.islem || '-' }}</span>
                <span>{{ degisiklik.varlikTuru }} #{{ degisiklik.varlikId }}</span>
              </div>
              <span class="sm-zaman-tarih">{{ formatTarihSaat(degisiklik.olusturmaTarihi) }}</span>
            </div>
            <JsonDiff
              :eski="degisiklik.eskiDeger"
              :yeni="degisiklik.yeniDeger"
              :degisen-alanlar="degisiklik.degisenAlanlar"
            />
            <div
              v-if="degisiklik.correlationId"
              class="sm-satir-grup"
            >
              <span class="sm-meta-etiket">{{ t('sistem.audit.correlationId') }}: {{ degisiklik.correlationId }}</span>
              <Button
                :label="t('sistem.audit.iziAc')"
                size="small"
                text
                @click="isiAc(degisiklik.correlationId)"
              />
            </div>
          </div>
        </div>

        <div class="sm-kart">
          <h2 class="sm-kart-baslik">
            {{ t('sistem.audit.kayit.olaylar') }}
            <span class="sm-rozet">{{ t('sistem.kayitSayisi', { n: kayitOlaylari.length }) }}</span>
          </h2>
          <p
            v-if="!kayitOlaylari.length"
            class="sm-bos-yazi"
          >
            {{ t('sistem.audit.kayit.kayit__bos') }}
          </p>
          <ol
            v-else
            class="sm-zaman-cizelgesi"
          >
            <li
              v-for="olay in kayitOlaylari"
              :key="olay.id"
              class="sm-zaman-oge"
            >
              <div class="sm-zaman-ust">
                <div class="sm-satir-grup">
                  <span class="sm-rozet">{{ olay.islem }}</span>
                  <strong>{{ olay.kullaniciAd || olay.kullaniciId || '-' }}</strong>
                </div>
                <span class="sm-zaman-tarih">{{ formatTarihSaat(olay.tarih) }}</span>
              </div>
              <p
                v-if="olay.aciklama"
                class="sm-alt-not"
              >
                {{ olay.aciklama }}
              </p>
              <div class="sm-satir-grup">
                <Button
                  :label="t('sistem.detay')"
                  size="small"
                  text
                  @click="olayAc(olay)"
                />
                <Button
                  v-if="olay.correlationId"
                  :label="t('sistem.audit.iziAc')"
                  size="small"
                  text
                  @click="isiAc(olay.correlationId)"
                />
              </div>
            </li>
          </ol>
        </div>
      </div>
    </div>

    <!-- OLAY DETAY DIYALOGU -->
    <AppDialog
      v-model:visible="detayAcik"
      :header="t('sistem.audit.audit__detay.audit__detay__baslik')"
      size="xl"
    >
      <div
        v-if="detayYukleniyor"
        class="sm-yukleniyor"
      >
        <i
          class="pi pi-spin pi-spinner"
          aria-hidden="true"
        />
        {{ t('sistem.audit.audit__detay.audit__detay__yukleniyor') }}
      </div>
      <div
        v-else-if="detay"
        class="sm-icerik"
      >
        <div class="sm-detay-grid">
          <div class="sm-meta-alan">
            <span class="sm-meta-etiket">{{ t('sistem.audit.audit__detay.audit__detay__kullanici') }}</span>
            <span class="sm-meta-deger">{{ detay.kullaniciAd || '-' }} ({{ detay.kullaniciId ?? '-' }})</span>
          </div>
          <div class="sm-meta-alan">
            <span class="sm-meta-etiket">{{ t('sistem.audit.audit__detay.audit__detay__ip') }}</span>
            <span class="sm-meta-deger">{{ detay.ipAdresi || '-' }}</span>
          </div>
          <div class="sm-meta-alan">
            <span class="sm-meta-etiket">{{ t('sistem.audit.audit__detay.audit__detay__cihaz') }}</span>
            <span class="sm-meta-deger">{{ detay.cihazId || '-' }}</span>
          </div>
          <div class="sm-meta-alan">
            <span class="sm-meta-etiket">{{ t('sistem.audit.audit__detay.oturum') }}</span>
            <span class="sm-meta-deger">{{ detay.oturumId || '-' }}</span>
          </div>
          <div class="sm-meta-alan">
            <span class="sm-meta-etiket">{{ t('sistem.audit.audit__detay.http') }}</span>
            <span class="sm-meta-deger">{{ detay.httpMethod || '-' }} {{ detay.httpPath || '' }} {{ detay.httpStatus ?? '' }}</span>
          </div>
          <div class="sm-meta-alan">
            <span class="sm-meta-etiket">{{ t('sistem.audit.audit__detay.sure') }}</span>
            <span class="sm-meta-deger">{{ detay.sureMs != null ? `${detay.sureMs} ms` : '-' }}</span>
          </div>
          <div class="sm-meta-alan">
            <span class="sm-meta-etiket">{{ t('sistem.audit.audit__detay.surum') }}</span>
            <span class="sm-meta-deger">{{ detay.uygulamaSurumu || '-' }}</span>
          </div>
          <div class="sm-meta-alan">
            <span class="sm-meta-etiket">{{ t('sistem.audit.audit__detay.audit__detay__risk') }}</span>
            <span class="sm-meta-deger">{{ detay.riskSkoru ?? '-' }}</span>
          </div>
          <div class="sm-meta-alan">
            <span class="sm-meta-etiket">{{ t('sistem.audit.audit__detay.audit__detay__zincir') }}</span>
            <span class="sm-meta-deger">
              #{{ detay.zincirSira ?? '-' }} - {{ detay.oncekiHash || '-' }} -> {{ detay.kayitHash || '-' }}
            </span>
          </div>
          <div class="sm-meta-alan">
            <span class="sm-meta-etiket">{{ t('sistem.audit.audit__detay.userAgent') }}</span>
            <span class="sm-meta-deger">{{ detay.userAgent || '-' }}</span>
          </div>
          <div class="sm-meta-alan">
            <span class="sm-meta-etiket">{{ t('sistem.audit.correlationId') }}</span>
            <span class="sm-meta-deger">{{ detay.correlationId || '-' }}</span>
          </div>
          <div class="sm-meta-alan">
            <span class="sm-meta-etiket">{{ t('sistem.tarih') }}</span>
            <span class="sm-meta-deger">{{ formatTarihSaat(detay.tarih) }}</span>
          </div>
        </div>

        <div class="sm-satir-grup">
          <Button
            v-if="detay.correlationId"
            :label="t('sistem.audit.iziAc')"
            icon="pi pi-sitemap"
            size="small"
            outlined
            @click="isiAc(detay.correlationId)"
          />
          <Button
            v-if="detay.entityAdi"
            :label="t('sistem.audit.kayitAc')"
            icon="pi pi-history"
            size="small"
            outlined
            @click="kayitAc(detay.entityAdi, detay.entityId)"
          />
        </div>

        <div>
          <h3 class="sm-kart-baslik">
            {{ t('sistem.audit.audit__detay.detayJson') }}
          </h3>
          <pre class="sm-pre">{{ jsonYaz(detay.detay) || '-' }}</pre>
        </div>

        <div>
          <h3 class="sm-kart-baslik">
            {{ t('sistem.audit.audit__detay.audit__detay__degisiklikler') }}
          </h3>
          <p
            v-if="!detayDegisiklikleri.length"
            class="sm-bos-yazi"
          >
            {{ t('sistem.audit.audit__detay.degisiklikYok') }}
          </p>
          <div
            v-for="degisiklik in detayDegisiklikleri"
            :key="degisiklik.id"
            class="sm-kart"
          >
            <div class="sm-satir-grup">
              <span class="sm-rozet sm-rozet--bilgi">{{ degisiklik.islem }}</span>
              <span>{{ degisiklik.varlikTuru }} #{{ degisiklik.varlikId }}</span>
              <span class="sm-meta-etiket">{{ formatTarihSaat(degisiklik.olusturmaTarihi) }}</span>
            </div>
            <JsonDiff
              :eski="degisiklik.eskiDeger"
              :yeni="degisiklik.yeniDeger"
              :degisen-alanlar="degisiklik.degisenAlanlar"
            />
          </div>
        </div>

        <div>
          <h3 class="sm-kart-baslik">
            {{ t('sistem.audit.audit__detay.ilgiliHatalar') }}
          </h3>
          <p
            v-if="!detayHatalari.length"
            class="sm-bos-yazi"
          >
            {{ t('sistem.audit.audit__detay.hataYok') }}
          </p>
          <div
            v-for="(hata, idx) in detayHatalari"
            :key="hata.id || idx"
            class="sm-zaman-oge"
          >
            <div class="sm-zaman-ust">
              <strong>{{ hata.tur || hata.seviye || '-' }}</strong>
              <span class="sm-zaman-tarih">{{ formatTarihSaat(hata.olusturmaTarihi || hata.tarih) }}</span>
            </div>
            <pre class="sm-pre">{{ hata.mesaj || hata.stackTrace || '-' }}</pre>
          </div>
        </div>
      </div>
    </AppDialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import AppDialog from '../AppDialog.vue'
import AppDatePicker from '../form/AppDatePicker.vue'
import JsonDiff from './JsonDiff.vue'
import { sistemAuditAPI } from '../../api/index.js'
import { useToastBildirim } from '../../composables/useToastBildirim.js'
import { formatTarihSaat, getLocalDateString } from '../../utils/format.js'
import {
  csvIndir,
  csvOlustur,
  hataMesajiAl,
  jsonYaz,
  kayitTarihi
} from './sistemYardimci.js'

const props = defineProps({
  baslangicIzi: { type: String, default: '' },
  baslangicKayit: { type: Object, default: null }
})

const { t } = useI18n()
const toastBildirim = useToastBildirim()

const VARLIK_TURLERI = [
  'CariHesap',
  'Fatura',
  'Hareket',
  'Stok',
  'StokHareket',
  'Kullanici',
  'Rol',
  'Yetki',
  'Belge',
  'CalismaGorev'
]

const altSekmeler = computed(() => [
  { id: 'olaylar', label: t('sistem.audit.altOlaylar'), icon: 'pi pi-list' },
  { id: 'iz', label: t('sistem.audit.altIz'), icon: 'pi pi-sitemap' },
  { id: 'kayit', label: t('sistem.audit.altKayit'), icon: 'pi pi-history' }
])
const aktifAlt = ref('olaylar')

const bosFiltre = () => ({
  baslangic: '',
  bitis: '',
  kullaniciId: '',
  islem: '',
  entityAdi: '',
  entityId: '',
  modul: '',
  kaynak: '',
  basarili: '',
  riskli: false,
  minRisk: null,
  q: '',
  correlationId: ''
})

const filtre = reactive(bosFiltre())
const olaylar = ref([])
const toplamKayit = ref(0)
const toplamSayfa = ref(0)
const sayfa = ref(0)
const sayfaBoyutu = 50
const yukleniyor = ref(false)
const zincirYukleniyor = ref(false)
const zincirSonuc = ref(null)

const kullanicilar = ref([])
const islemListesi = ref([])
const entityListesi = ref([])

const kullaniciSecenekleri = computed(() => [
  { value: '', label: t('sistem.tumu') },
  ...kullanicilar.value.map((k) => ({
    value: k.id,
    label: k.displayName ? `${k.displayName} (${k.username || k.id})` : k.username || String(k.id)
  }))
])

const islemSecenekleri = computed(() => [
  { value: '', label: t('sistem.tumu') },
  ...islemListesi.value.map((x) => ({ value: String(x), label: String(x) }))
])

const entitySecenekleri = computed(() => [
  { value: '', label: t('sistem.tumu') },
  ...entityListesi.value.map((x) => ({ value: String(x), label: String(x) }))
])

const basariliSecenekleri = computed(() => [
  { value: '', label: t('sistem.tumu') },
  { value: true, label: t('sistem.audit.basarili') },
  { value: false, label: t('sistem.audit.basarisiz') }
])

const varlikTuruSecenekleri = computed(() => [
  ...VARLIK_TURLERI.map((x) => ({ value: x, label: x })),
  { value: 'Diger', label: t('sistem.audit.varlikTurleri.diger') }
])

const listeDegeri = (x) => {
  if (x == null) return ''
  if (typeof x === 'object') return String(x.kod || x.ad || x.islem || x.deger || x.value || '')
  return String(x)
}

const parametreler = () => {
  const params = { page: sayfa.value, size: sayfaBoyutu }
  if (filtre.baslangic) params.baslangic = filtre.baslangic
  if (filtre.bitis) params.bitis = filtre.bitis
  if (filtre.kullaniciId !== '' && filtre.kullaniciId != null) params.kullaniciId = filtre.kullaniciId
  if (filtre.islem) params.islem = filtre.islem
  if (filtre.entityAdi) params.entityAdi = filtre.entityAdi
  if (filtre.entityId !== '' && filtre.entityId != null) {
    const id = Number(filtre.entityId)
    if (Number.isFinite(id)) params.entityId = id
  }
  if (filtre.modul) params.modul = filtre.modul
  if (filtre.kaynak) params.kaynak = filtre.kaynak
  if (filtre.basarili === true || filtre.basarili === false) params.basarili = filtre.basarili
  if (filtre.riskli) params.riskli = true
  if (filtre.minRisk != null && filtre.minRisk !== '') params.minRisk = filtre.minRisk
  if (filtre.q) params.q = filtre.q
  if (filtre.correlationId) params.correlationId = filtre.correlationId
  return params
}

const kayitlariYukle = async () => {
  yukleniyor.value = true
  try {
    const res = await sistemAuditAPI.olaylar(parametreler())
    const veri = res.data || {}
    olaylar.value = Array.isArray(veri.content) ? veri.content : []
    toplamKayit.value = Number(veri.totalElements || olaylar.value.length || 0)
    toplamSayfa.value = Number(veri.totalPages || (toplamKayit.value ? Math.ceil(toplamKayit.value / sayfaBoyutu) : 0))
  } catch (err) {
    olaylar.value = []
    toastBildirim.hata(hataMesajiAl(err, t('sistem.hataYukleme')))
  } finally {
    yukleniyor.value = false
  }
}

const olaylariYukle = () => kayitlariYukle()
const sayfaSifirlaVeYukle = () => {
  sayfa.value = 0
  return kayitlariYukle()
}
const sayfaDegistir = (delta) => {
  const hedef = sayfa.value + delta
  if (hedef < 0 || hedef >= Math.max(1, toplamSayfa.value)) return
  sayfa.value = hedef
  kayitlariYukle()
}

const hizliAralik = (gun) => {
  const bitis = new Date()
  const baslangic = new Date(bitis.getTime() - gun * 24 * 60 * 60 * 1000)
  filtre.baslangic = getLocalDateString(baslangic)
  filtre.bitis = getLocalDateString(bitis)
  sayfaSifirlaVeYukle()
}

const filtreTemizle = () => {
  Object.assign(filtre, bosFiltre())
  sayfaSifirlaVeYukle()
}

const riskliMi = (olay) => olay?.riskli === true || Number(olay?.riskSkoru || 0) >= 50
const riskRozetSinifi = (skor) => {
  const s = Number(skor || 0)
  if (s >= 70) return 'sm-rozet--kotu'
  if (s >= 40) return 'sm-rozet--uyari'
  return 'sm-rozet--notr'
}

const zincirDogrula = async () => {
  zincirYukleniyor.value = true
  try {
    const res = await sistemAuditAPI.zincirDogrula()
    zincirSonuc.value = res.data || null
  } catch (err) {
    zincirSonuc.value = null
    toastBildirim.hata(hataMesajiAl(err, t('sistem.islemBasarisiz')))
  } finally {
    zincirYukleniyor.value = false
  }
}

const csvDisaAktar = () => {
  if (!olaylar.value.length) {
    toastBildirim.uyari(t('sistem.audit.csvBos'))
    return
  }
  const kolonlar = [
    { baslik: t('sistem.audit.tablo.tablo__tarih'), deger: (o) => formatTarihSaat(o.tarih) },
    { baslik: t('sistem.audit.tablo.tablo__kullanici'), deger: (o) => o.kullaniciAd || o.kullaniciId || '' },
    { baslik: t('sistem.audit.tablo.tablo__islem'), deger: (o) => o.islem || '' },
    { baslik: t('sistem.audit.entity'), deger: (o) => o.entityAdi || '' },
    { baslik: t('sistem.audit.entityId'), deger: (o) => o.entityId ?? '' },
    { baslik: t('sistem.audit.audit__modul'), deger: (o) => o.modul || '' },
    { baslik: t('sistem.audit.audit__kaynak'), deger: (o) => o.kaynak || '' },
    { baslik: t('sistem.audit.tablo.tablo__aciklama'), deger: (o) => o.aciklama || '' },
    { baslik: t('sistem.audit.tablo.risk'), deger: (o) => o.riskSkoru ?? '' },
    { baslik: t('sistem.audit.audit__detay.audit__detay__ip'), deger: (o) => o.ipAdresi || '' },
    { baslik: t('sistem.audit.correlationId'), deger: (o) => o.correlationId || '' }
  ]
  const icerik = csvOlustur(kolonlar, olaylar.value)
  if (csvIndir(`denetim-${getLocalDateString()}.csv`, icerik)) {
    toastBildirim.basarili(t('sistem.audit.csvIndirildi'))
  }
}

// Detay dialogu
const detayAcik = ref(false)
const detayYukleniyor = ref(false)
const detay = ref(null)

const olayAc = async (olay) => {
  if (!olay) return
  detay.value = olay
  detayAcik.value = true
  if (olay.id == null) return
  detayYukleniyor.value = true
  try {
    const res = await sistemAuditAPI.olay(olay.id)
    detay.value = { ...olay, ...(res.data || {}) }
  } catch (err) {
    toastBildirim.hata(hataMesajiAl(err, t('sistem.hataYukleme')))
  } finally {
    detayYukleniyor.value = false
  }
}

const detayDegisiklikleri = computed(() => {
  const liste = detay.value?.degisiklikler
  return Array.isArray(liste) ? liste : []
})
const detayHatalari = computed(() => {
  const liste = detay.value?.ilgiliHatalar
  return Array.isArray(liste) ? liste : []
})

// Islem izi
const izCorrelation = ref('')
const izYukleniyor = ref(false)
const izSonuc = ref(null)

const izYukle = async () => {
  const id = String(izCorrelation.value || '').trim()
  if (!id) return
  izYukleniyor.value = true
  try {
    const res = await sistemAuditAPI.iz(id)
    izSonuc.value = res.data || null
  } catch (err) {
    izSonuc.value = null
    toastBildirim.hata(hataMesajiAl(err, t('sistem.hataYukleme')))
  } finally {
    izYukleniyor.value = false
  }
}

const isiAc = (correlationId) => {
  const id = String(correlationId || '').trim()
  if (!id) return
  detayAcik.value = false
  aktifAlt.value = 'iz'
  izCorrelation.value = id
  izYukle()
}

const izZamanCizelgesi = computed(() => {
  if (!izSonuc.value) return []
  const ogeler = []
  for (const olay of izSonuc.value.olaylar || []) {
    ogeler.push({ tur: 'olay', tarih: olay.tarih, veri: olay })
  }
  for (const degisiklik of izSonuc.value.degisiklikler || []) {
    ogeler.push({ tur: 'degisiklik', tarih: degisiklik.olusturmaTarihi, veri: degisiklik })
  }
  for (const erisim of izSonuc.value.erisimler || []) {
    ogeler.push({ tur: 'erisim', tarih: erisim.tarih, veri: erisim })
  }
  for (const hata of izSonuc.value.ilgiliHatalar || []) {
    ogeler.push({ tur: 'hata', tarih: hata.olusturmaTarihi || hata.tarih, veri: hata })
  }
  return ogeler.sort((a, b) => {
    const ta = new Date(a.tarih || 0).getTime()
    const tb = new Date(b.tarih || 0).getTime()
    return (Number.isFinite(ta) ? ta : 0) - (Number.isFinite(tb) ? tb : 0)
  })
})

const ogeEtiketi = (tur) => {
  if (tur === 'olay') return t('sistem.audit.iz.olay')
  if (tur === 'degisiklik') return t('sistem.audit.iz.degisiklik')
  if (tur === 'erisim') return t('sistem.audit.iz.erisim')
  return t('sistem.audit.iz.hata')
}
const ogeRozezSinifi = (tur) => {
  if (tur === 'hata') return 'sm-rozet--kotu'
  if (tur === 'degisiklik') return 'sm-rozet--uyari'
  if (tur === 'erisim') return 'sm-rozet--bilgi'
  return ''
}
const ogeBasligi = (oge) => {
  const v = oge.veri || {}
  if (oge.tur === 'olay') return `${v.islem || ''} ${v.entityAdi ? `${v.entityAdi}${v.entityId != null ? `#${v.entityId}` : ''}` : ''}`.trim()
  if (oge.tur === 'degisiklik') return `${v.varlikTuru || ''} #${v.varlikId ?? ''} (${v.islem || ''})`
  if (oge.tur === 'erisim') return `${v.method || ''} ${v.path || ''}`
  return v.tur || v.mesaj || ''
}

// Kayit gecmisi
const kayitForm = reactive({ varlikTuru: 'CariHesap', varlikId: '' })
const kayitYukleniyor = ref(false)
const kayitSonuc = ref(null)

const kayitYukle = async () => {
  const tur = String(kayitForm.varlikTuru || '').trim()
  const id = String(kayitForm.varlikId || '').trim()
  if (!tur || !id) return
  kayitYukleniyor.value = true
  try {
    const res = await sistemAuditAPI.kayit(tur, id)
    kayitSonuc.value = res.data || null
  } catch (err) {
    kayitSonuc.value = null
    toastBildirim.hata(hataMesajiAl(err, t('sistem.hataYukleme')))
  } finally {
    kayitYukleniyor.value = false
  }
}

const kayitAc = (varlikTuru, varlikId) => {
  if (!varlikTuru) return
  detayAcik.value = false
  aktifAlt.value = 'kayit'
  kayitForm.varlikTuru = varlikTuru
  kayitForm.varlikId = varlikId == null ? '' : String(varlikId)
  kayitYukle()
}

const kayitDegisiklikleri = computed(() => {
  const liste = kayitSonuc.value?.degisiklikler
  return Array.isArray(liste) ? liste : []
})
const kayitOlaylari = computed(() => {
  const liste = kayitSonuc.value?.olaylar
  return Array.isArray(liste) ? liste.slice().sort((a, b) => {
    const ta = new Date(kayitTarihi(a) || 0).getTime()
    const tb = new Date(kayitTarihi(b) || 0).getTime()
    return (Number.isFinite(tb) ? tb : 0) - (Number.isFinite(ta) ? ta : 0)
  }) : []
})

const yardimciListeleriYukle = async () => {
  const [k, i, e] = await Promise.allSettled([
    sistemAuditAPI.kullanicilar(),
    sistemAuditAPI.islemTipleri(),
    sistemAuditAPI.entityListesi()
  ])
  if (k.status === 'fulfilled') kullanicilar.value = Array.isArray(k.value.data) ? k.value.data : []
  if (i.status === 'fulfilled' && Array.isArray(i.value.data)) {
    islemListesi.value = i.value.data.map(listeDegeri).filter(Boolean)
  }
  if (e.status === 'fulfilled' && Array.isArray(e.value.data)) {
    entityListesi.value = e.value.data.map(listeDegeri).filter(Boolean)
  }
}

watch(
  () => props.baslangicIzi,
  (deger) => {
    if (deger) isiAc(deger)
  },
  { immediate: true }
)

watch(
  () => props.baslangicKayit,
  (deger) => {
    if (deger?.varlikTuru) kayitAc(deger.varlikTuru, deger.varlikId)
  },
  { immediate: true, deep: true }
)

onMounted(() => {
  yardimciListeleriYukle()
  kayitlariYukle()
})
</script>

<style scoped>
.sm-girdi-genis {
  min-width: 240px;
  flex: 1;
}
</style>
