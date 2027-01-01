<template>
  <AppDialog
    :visible="visible"
    modal
    size="xl"
    :draggable="false"
    @update:visible="kapat"
  >
    <template #header>
      <div class="detay-baslik">
        <i
          :class="dosyaIkon(detay?.dosyaAdi, detay?.mimeTipi)"
          aria-hidden="true"
        />
        <div class="detay-baslik-metin">
          <strong>{{ detay?.dosyaAdi || t('arsiv.detay_baslik') }}</strong>
          <span
            v-if="detay?.arsivNo"
            class="detay-arsiv-no"
          >{{ detay.arsivNo }}</span>
        </div>
        <Tag
          v-if="detay?.arsivlendi"
          severity="secondary"
          :value="t('arsiv.belge_arsivliRozet')"
        />
        <Tag
          v-if="detay?.gizlilik && detay.gizlilik !== 'NORMAL'"
          severity="warning"
          :value="t(`arsiv.gizlilik_${detay.gizlilik}`)"
        />
      </div>
    </template>

    <div
      v-if="yukleniyor && !detay"
      class="detay-yukleniyor"
      role="status"
    >
      <i
        class="pi pi-spin pi-spinner"
        aria-hidden="true"
      /> {{ t('arsiv.yukleniyor') }}
    </div>

    <div
      v-else-if="hata && !detay"
      class="detay-hata"
      role="alert"
    >
      <i
        class="pi pi-exclamation-triangle"
        aria-hidden="true"
      />
      <span>{{ hata }}</span>
      <Button
        :label="t('arsiv.yenile')"
        icon="pi pi-refresh"
        size="small"
        outlined
        @click="detayYukle"
      />
    </div>

    <div
      v-else-if="detay"
      class="detay-icerik"
    >
      <div
        class="detay-sekmeler"
        role="tablist"
        :aria-label="t('arsiv.detay_baslik')"
      >
        <button
          v-for="sekme in sekmeler"
          :id="`belge-sekme-${sekme.key}`"
          :key="sekme.key"
          type="button"
          role="tab"
          class="detay-sekme"
          :class="{ aktif: aktifBolum === sekme.key }"
          :aria-selected="aktifBolum === sekme.key"
          :aria-controls="`belge-panel-${sekme.key}`"
          :tabindex="aktifBolum === sekme.key ? 0 : -1"
          @click="aktifBolum = sekme.key"
          @keydown="sekmeTus($event, sekme)"
        >
          <i
            :class="sekme.ikon"
            aria-hidden="true"
          />
          <span>{{ t(sekme.etiket) }}</span>
        </button>
      </div>

      <section
        v-if="aktifBolum === 'genel'"
        id="belge-panel-genel"
        role="tabpanel"
        aria-labelledby="belge-sekme-genel"
        class="detay-panel"
      >
        <div class="detay-ust-bilgi">
          <span v-if="detay.olusturanAd">
            {{ t('arsiv.detay_olusturan') }}: <strong>{{ detay.olusturanAd }}</strong>
          </span>
          <span v-if="detay.olusturmaTarihi">
            {{ t('arsiv.detay_olusturmaTarihi') }}: <strong>{{ formatTarihSaat(detay.olusturmaTarihi) }}</strong>
          </span>
          <span v-if="detay.guncellemeTarihi">
            {{ t('arsiv.detay_guncellemeTarihi') }}: <strong>{{ formatTarihSaat(detay.guncellemeTarihi) }}</strong>
          </span>
          <span v-if="detay.boyut != null">
            {{ t('arsiv.detay_boyut') }}: <strong>{{ formatBoyut(detay.boyut) }}</strong>
          </span>
          <span v-if="detay.sha256">
            {{ t('arsiv.detay_sha') }}: <code :title="detay.sha256">{{ shaKisalt(detay.sha256) }}</code>
          </span>
        </div>

        <div
          v-if="detay.kaynak === 'EPOSTA'"
          class="detay-kaynak"
          data-test="detay-kaynak"
        >
          <Tag
            severity="info"
            :value="t('arsiv.kaynak_epostaRozet')"
          />
          <span
            v-if="detay.epostaGonderen"
            class="detay-kaynak-alan"
          >
            <strong>{{ t('arsiv.kaynak_gonderen') }}:</strong> {{ detay.epostaGonderen }}
          </span>
          <span
            v-if="detay.epostaKonu"
            class="detay-kaynak-alan"
          >
            <strong>{{ t('arsiv.kaynak_konu') }}:</strong> {{ detay.epostaKonu }}
          </span>
        </div>

        <div class="detay-genel-grid">
          <div class="onizleme-panel">
            <div class="panel-baslik">
              <h4>{{ t('arsiv.detay_onizleme') }}</h4>
              <div class="onizleme-arac">
                <Select
                  v-if="(detay.surumler || []).length > 1"
                  v-model="seciliSurumId"
                  :options="surumSecenekleri"
                  option-label="label"
                  option-value="value"
                  :aria-label="t('arsiv.detay_surumSec')"
                  size="small"
                  @change="onizlemeYukle"
                />
                <Button
                  icon="pi pi-download"
                  :aria-label="t('arsiv.belge_indir')"
                  :title="t('arsiv.belge_indir')"
                  size="small"
                  outlined
                  @click="indir(seciliSurumId)"
                />
              </div>
            </div>
            <div
              v-if="onizlemeYukleniyor"
              class="onizleme-durum"
              role="status"
            >
              <i
                class="pi pi-spin pi-spinner"
                aria-hidden="true"
              /> {{ t('arsiv.yukleniyor') }}
            </div>
            <div
              v-else-if="onizlemeUrl"
              class="onizleme-alan"
            >
              <iframe
                v-if="pdfMi(seciliDosyaAdi, seciliMime)"
                :src="onizlemeUrl"
                class="onizleme-cerceve"
                :title="t('arsiv.detay_onizleme')"
              />
              <img
                v-else
                :src="onizlemeUrl"
                class="onizleme-resim"
                :alt="t('arsiv.detay_onizleme')"
              >
            </div>
            <div
              v-else
              class="onizleme-durum onizleme-yok"
            >
              <i
                class="pi pi-file"
                aria-hidden="true"
              />
              <p>{{ onizlemeHata || t('arsiv.detay_onizlemeYok') }}</p>
              <Button
                :label="t('arsiv.belge_indir')"
                icon="pi pi-download"
                size="small"
                @click="indir(seciliSurumId)"
              />
            </div>
          </div>

          <div class="meta-panel">
            <div class="panel-baslik">
              <h4>{{ t('arsiv.detay_genel') }}</h4>
              <Button
                v-if="yonetim"
                :label="t('arsiv.yetki_yonet')"
                icon="pi pi-shield"
                size="small"
                text
                @click="yetkiDialog = true"
              />
            </div>
            <form
              class="meta-form"
              @submit.prevent="metaKaydet"
            >
              <div class="form-alan form-alan--genis">
                <label for="detay-dosya-adi">{{ t('arsiv.detay_dosyaAdi') }}</label>
                <InputText
                  id="detay-dosya-adi"
                  v-model="metaForm.dosyaAdi"
                  :disabled="!yazma"
                  class="w-full"
                />
              </div>
              <div class="form-alan">
                <label for="detay-tur">{{ t('arsiv.detay_tur') }}</label>
                <Select
                  v-model="metaForm.tur"
                  input-id="detay-tur"
                  :options="turSecenekleri"
                  option-label="label"
                  option-value="value"
                  :disabled="!yazma"
                  class="w-full"
                />
              </div>
              <div class="form-alan">
                <label for="detay-gizlilik">{{ t('arsiv.detay_gizlilik') }}</label>
                <Select
                  v-model="metaForm.gizlilik"
                  input-id="detay-gizlilik"
                  :options="gizlilikSecenekleri"
                  option-label="label"
                  option-value="value"
                  :disabled="!yazma"
                  class="w-full"
                />
              </div>
              <div class="form-alan">
                <label for="detay-klasor">{{ t('arsiv.detay_klasor') }}</label>
                <Select
                  v-model="metaForm.klasorId"
                  input-id="detay-klasor"
                  :options="klasorSecenekleri"
                  option-label="label"
                  option-value="value"
                  :placeholder="t('arsiv.seciniz')"
                  :disabled="!yazma"
                  class="w-full"
                />
              </div>
              <div class="form-alan">
                <label for="detay-etiketler">{{ t('arsiv.detay_etiketler') }}</label>
                <MultiSelect
                  v-model="metaForm.etiketIdleri"
                  input-id="detay-etiketler"
                  :options="etiketListesi"
                  option-label="ad"
                  option-value="id"
                  :disabled="!yazma"
                  :placeholder="t('arsiv.seciniz')"
                  class="w-full"
                  filter
                />
              </div>
              <div class="form-alan form-alan--genis">
                <label for="detay-aciklama">{{ t('arsiv.detay_aciklama') }}</label>
                <Textarea
                  id="detay-aciklama"
                  v-model="metaForm.aciklama"
                  rows="2"
                  auto-resize
                  :disabled="!yazma"
                  class="w-full"
                />
              </div>
              <div class="form-alan form-alan--genis">
                <label for="detay-dahili-not">{{ t('arsiv.detay_dahiliNot') }}</label>
                <Textarea
                  id="detay-dahili-not"
                  v-model="metaForm.dahiliNot"
                  rows="2"
                  auto-resize
                  :disabled="!yazma && detay.dahiliNot == null"
                  class="w-full"
                />
                <small
                  v-if="!yazma && detay.dahiliNot == null"
                  class="alan-ipucu"
                >
                  {{ t('arsiv.detay_dahiliNotYetkiYok') }}
                </small>
              </div>
              <div class="form-alan">
                <label for="detay-sorumlu">{{ t('arsiv.detay_sorumluKullanici') }}</label>
                <Select
                  v-model="metaForm.sorumluKullaniciId"
                  input-id="detay-sorumlu"
                  :options="kullaniciSecenekleri"
                  option-label="label"
                  option-value="value"
                  :disabled="!yazma"
                  :placeholder="t('arsiv.seciniz')"
                  show-clear
                  class="w-full"
                />
              </div>
              <div class="form-alan">
                <label for="detay-departman">{{ t('arsiv.detay_sorumluDepartman') }}</label>
                <Select
                  v-model="metaForm.sorumluDepartmanId"
                  input-id="detay-departman"
                  :options="departmanSecenekleri"
                  option-label="label"
                  option-value="value"
                  :disabled="!yazma"
                  :placeholder="t('arsiv.seciniz')"
                  show-clear
                  class="w-full"
                />
              </div>
              <div class="form-alan">
                <label for="detay-son-kullanma">{{ t('arsiv.detay_sonKullanma') }}</label>
                <AppDatePicker
                  id="detay-son-kullanma"
                  v-model="metaForm.sonKullanmaTarihi"
                  class="w-full"
                  :disabled="!yazma"
                />
              </div>
              <div class="form-alan">
                <label for="detay-sozlesme-baslangic">{{ t('arsiv.detay_sozlesmeBaslangic') }}</label>
                <AppDatePicker
                  id="detay-sozlesme-baslangic"
                  v-model="metaForm.sozlesmeBaslangic"
                  class="w-full"
                  :disabled="!yazma"
                />
              </div>
              <div class="form-alan">
                <label for="detay-sozlesme-bitis">{{ t('arsiv.detay_sozlesmeBitis') }}</label>
                <AppDatePicker
                  id="detay-sozlesme-bitis"
                  v-model="metaForm.sozlesmeBitis"
                  class="w-full"
                  :disabled="!yazma"
                />
              </div>
              <div class="form-alan">
                <label for="detay-hatirlatma">{{ t('arsiv.detay_hatirlatmaGunleri') }}</label>
                <InputText
                  id="detay-hatirlatma"
                  v-model="metaForm.hatirlatmaGunleri"
                  :disabled="!yazma"
                  class="w-full"
                />
              </div>
              <div class="form-alan form-alan--onaylar">
                <label class="onay-kutu">
                  <Checkbox
                    v-model="metaForm.onayGerekli"
                    binary
                    :disabled="!yazma"
                  />
                  <span>{{ t('arsiv.detay_onayGerekli') }}</span>
                </label>
                <label class="onay-kutu">
                  <Checkbox
                    v-model="metaForm.hatirlatmaAktif"
                    binary
                    :disabled="!yazma"
                  />
                  <span>{{ t('arsiv.detay_hatirlatmaAktif') }}</span>
                </label>
              </div>
              <div
                v-if="yazma"
                class="meta-kaydet"
              >
                <Button
                  type="submit"
                  :label="t('arsiv.detay_kaydet')"
                  icon="pi pi-check"
                  size="small"
                  :loading="metaKaydediliyor"
                />
              </div>
            </form>
          </div>
        </div>
      </section>

      <section
        v-else-if="aktifBolum === 'ocr'"
        id="belge-panel-ocr"
        role="tabpanel"
        aria-labelledby="belge-sekme-ocr"
        class="detay-panel"
        data-test="belge-ocr-panel"
      >
        <div
          v-if="ocrYukleniyor"
          class="ocr-durum"
          role="status"
          data-test="ocr-yukleniyor"
        >
          <i
            class="pi pi-spin pi-spinner"
            aria-hidden="true"
          />
          <span>{{ t('arsiv.ocr_yukleniyor') }}</span>
        </div>

        <div
          v-else-if="ocrHata"
          class="ocr-hata"
          role="alert"
          data-test="ocr-hata"
        >
          <i
            class="pi pi-exclamation-triangle"
            aria-hidden="true"
          />
          <span>{{ ocrHata }}</span>
          <Button
            :label="t('arsiv.ocr_tekrarDene')"
            icon="pi pi-refresh"
            size="small"
            outlined
            data-test="ocr-tekrar-dene"
            @click="ocrOku"
          />
        </div>

        <div
          v-else-if="!ocrKaydi"
          class="ocr-bos"
          data-test="ocr-bos"
        >
          <i
            class="pi pi-sparkles ocr-bos-ikon"
            aria-hidden="true"
          />
          <h4>{{ t('arsiv.ocr_baslik') }}</h4>
          <p>{{ t('arsiv.ocr_aciklama') }}</p>
          <Button
            :label="t('arsiv.ocr_oku')"
            icon="pi pi-sparkles"
            data-test="ocr-oku"
            @click="ocrOku"
          />
        </div>

        <template v-else>
          <div
            v-if="ocrKaydi.durum === 'HATA'"
            class="ocr-hata"
            role="alert"
            data-test="ocr-hata-sonuc"
          >
            <i
              class="pi pi-exclamation-triangle"
              aria-hidden="true"
            />
            <span>{{ t('arsiv.ocr_hataBaslik') }}: {{ ocrKaydi.hataMesaji || t('arsiv.ocr_hata') }}</span>
            <Button
              :label="t('arsiv.ocr_tekrarDene')"
              icon="pi pi-refresh"
              size="small"
              outlined
              data-test="ocr-tekrar-dene"
              @click="ocrOku"
            />
          </div>

          <template v-else>
            <div class="panel-baslik">
              <h4>{{ t('arsiv.ocr_ozet') }}</h4>
              <span
                v-if="ocrKaydi.guncellemeTarihi"
                class="ocr-guncelleme"
              >
                {{ t('arsiv.ocr_guncelleme') }}: {{ formatTarihSaat(ocrKaydi.guncellemeTarihi) }}
              </span>
            </div>

            <dl
              class="ocr-ozet"
              data-test="ocr-ozet"
            >
              <div>
                <dt>{{ t('arsiv.ocr_faturaNo') }}</dt>
                <dd>{{ ocrKaydi.faturaNo || '-' }}</dd>
              </div>
              <div>
                <dt>{{ t('arsiv.ocr_tarih') }}</dt>
                <dd>{{ ocrKaydi.tarih || '-' }}</dd>
              </div>
              <div>
                <dt>{{ t('arsiv.ocr_cari') }}</dt>
                <dd>{{ ocrKaydi.cari || '-' }}</dd>
              </div>
              <div>
                <dt>{{ t('arsiv.ocr_genelToplam') }}</dt>
                <dd>{{ ocrKaydi.genelToplam != null ? ocrKaydi.genelToplam : '-' }}</dd>
              </div>
            </dl>

            <div class="panel-baslik">
              <h4>{{ t('arsiv.ocr_kalemler') }}</h4>
            </div>
            <p
              v-if="!(ocrKaydi.kalemler || []).length"
              class="panel-bos"
            >
              {{ t('arsiv.ocr_kalemYok') }}
            </p>
            <div
              v-else
              class="ocr-tablo-sarmal"
            >
              <table
                class="ocr-tablo"
                data-test="ocr-kalemler"
              >
                <thead>
                  <tr>
                    <th scope="col">
                      {{ t('arsiv.ocr_kalemAd') }}
                    </th>
                    <th scope="col">
                      {{ t('arsiv.ocr_kalemAdet') }}
                    </th>
                    <th scope="col">
                      {{ t('arsiv.ocr_kalemBirimFiyat') }}
                    </th>
                    <th scope="col">
                      {{ t('arsiv.ocr_kalemKdv') }}
                    </th>
                  </tr>
                </thead>
                <tbody>
                  <tr
                    v-for="(kalem, index) in ocrKaydi.kalemler"
                    :key="index"
                  >
                    <td>{{ kalem.ad || '-' }}</td>
                    <td>{{ kalem.adet ?? '-' }}</td>
                    <td>{{ kalem.birimFiyat ?? '-' }}</td>
                    <td>{{ kalem.kdv ?? '-' }}</td>
                  </tr>
                </tbody>
              </table>
            </div>

            <div class="ocr-taslak">
              <div class="panel-baslik">
                <h4>{{ t('arsiv.ocr_taslakBaslik') }}</h4>
              </div>
              <p class="ocr-taslak-aciklama">
                {{ t('arsiv.ocr_taslakAciklama') }}
              </p>
              <div class="ocr-taslak-grid">
                <div class="ocr-taslak-blok">
                  <label for="ocr-masraf-kategori">{{ t('arsiv.ocr_masrafKategori') }}</label>
                  <Select
                    v-model="masrafKategori"
                    input-id="ocr-masraf-kategori"
                    :options="masrafKategoriSecenekleri"
                    option-label="label"
                    option-value="value"
                    class="w-full"
                    data-test="ocr-masraf-kategori"
                  />
                  <Button
                    :label="t('arsiv.ocr_masrafTaslak')"
                    icon="pi pi-receipt"
                    size="small"
                    :loading="ocrTaslakYukleniyor.MASRAF"
                    data-test="ocr-masraf-taslak"
                    @click="ocrTaslakOlustur('MASRAF')"
                  />
                </div>
                <div class="ocr-taslak-blok">
                  <label for="ocr-cari-arama">{{ t('arsiv.ocr_faturaCari') }}</label>
                  <InputText
                    id="ocr-cari-arama"
                    v-model="cariArama"
                    :placeholder="t('arsiv.ocr_faturaCariAra')"
                    class="w-full"
                    data-test="ocr-cari-arama"
                  />
                  <Select
                    v-model="faturaCariId"
                    input-id="ocr-fatura-cari"
                    :aria-label="t('arsiv.ocr_faturaCari')"
                    :options="cariSecenekleri"
                    option-label="label"
                    option-value="value"
                    :placeholder="t('arsiv.ocr_faturaCariSec')"
                    :loading="cariYukleniyor"
                    filter
                    class="w-full"
                    data-test="ocr-fatura-cari"
                  />
                  <p
                    v-if="cariHata"
                    class="alan-hata"
                    role="alert"
                    data-test="ocr-cari-hata"
                  >
                    {{ cariHata }}
                  </p>
                  <p
                    v-else-if="!cariYukleniyor && !cariSecenekleri.length"
                    class="alan-ipucu"
                    data-test="ocr-cari-yok"
                  >
                    {{ t('arsiv.ocr_faturaCariYok') }}
                  </p>
                  <Button
                    :label="t('arsiv.ocr_faturaTaslak')"
                    icon="pi pi-file"
                    size="small"
                    :loading="ocrTaslakYukleniyor.FATURA"
                    data-test="ocr-fatura-taslak"
                    @click="ocrTaslakOlustur('FATURA')"
                  />
                </div>
              </div>

              <div
                v-if="ocrTaslakHata"
                class="ocr-hata"
                role="alert"
                data-test="ocr-taslak-hata"
              >
                <i
                  class="pi pi-exclamation-triangle"
                  aria-hidden="true"
                />
                <span>{{ ocrTaslakHata }}</span>
              </div>

              <div
                v-if="ocrTaslakSonuc"
                class="ocr-taslak-sonuc"
                role="status"
                data-test="ocr-taslak-sonuc"
              >
                <i
                  class="pi pi-check-circle"
                  aria-hidden="true"
                />
                <span>{{ ocrTaslakSonuc.mesaj || t('arsiv.ocr_taslakOlusturuldu') }}</span>
                <router-link
                  v-if="ocrTaslakSonuc.url"
                  :to="ocrTaslakSonuc.url"
                  class="ocr-taslak-baglanti"
                  data-test="ocr-taslak-baglanti"
                >
                  {{ t('arsiv.ocr_taslakAc') }}
                </router-link>
              </div>
            </div>
          </template>
        </template>
      </section>

      <section
        v-else-if="aktifBolum === 'surumler'"
        id="belge-panel-surumler"
        role="tabpanel"
        aria-labelledby="belge-sekme-surumler"
        class="detay-panel"
      >
        <div
          v-if="yazma"
          class="surum-yukle"
        >
          <input
            id="detay-yeni-surum-dosya"
            ref="surumDosyaInput"
            type="file"
            class="surum-dosya-girdi"
            :accept="kabulEdilen"
            :aria-label="t('arsiv.surum_yeniYukle')"
            @change="surumDosyaSecildi"
          >
          <InputText
            v-model="yeniSurumNotu"
            :placeholder="t('arsiv.surum_degisiklikNotu')"
            :aria-label="t('arsiv.surum_degisiklikNotu')"
            class="surum-not-girdi"
          />
          <Button
            :label="t('arsiv.surum_yeniYukle')"
            icon="pi pi-upload"
            size="small"
            :loading="surumYukleniyor"
            @click="surumYukle"
          />
        </div>

        <p
          v-if="!(detay.surumler || []).length"
          class="panel-bos"
        >
          {{ t('arsiv.surum_yok') }}
        </p>
        <ul
          v-else
          class="surum-liste"
        >
          <li
            v-for="s in detay.surumler"
            :key="s.id"
            class="surum-satir"
            :class="{ secili: Number(seciliSurumId) === Number(s.id) }"
          >
            <div class="surum-sol">
              <div class="surum-ust">
                <strong>{{ t('arsiv.surum_no', { n: s.surumNo }) }}</strong>
                <Tag
                  v-if="s.guncel"
                  severity="success"
                  :value="t('arsiv.surum_guncel')"
                />
                <Tag
                  v-if="s.onayDurumu"
                  severity="secondary"
                  :value="t(`arsiv.onayDurumu_${s.onayDurumu}`)"
                />
              </div>
              <div class="surum-ad">
                {{ s.orijinalAd }}
              </div>
              <div class="surum-meta">
                <span>{{ t('arsiv.surum_yukleyen') }}: {{ s.yukleyenAd || '-' }}</span>
                <span>{{ t('arsiv.surum_tarih') }}: {{ formatTarihSaat(s.olusturmaTarihi) }}</span>
                <span>{{ formatBoyut(s.boyut) }}</span>
                <span v-if="s.sha256">{{ t('arsiv.surum_sha') }}: <code :title="s.sha256">{{ shaKisalt(s.sha256) }}</code></span>
              </div>
              <p
                v-if="s.degisiklikNotu"
                class="surum-not"
              >
                {{ s.degisiklikNotu }}
              </p>
            </div>
            <div class="surum-aksiyonlar">
              <Button
                icon="pi pi-eye"
                size="small"
                text
                :aria-label="t('arsiv.surum_onizle')"
                :title="t('arsiv.surum_onizle')"
                @click="surumuOnizle(s)"
              />
              <Button
                icon="pi pi-download"
                size="small"
                text
                :aria-label="t('arsiv.surum_indir')"
                :title="t('arsiv.surum_indir')"
                @click="indir(s.id)"
              />
              <Button
                v-if="!s.guncel && yazma"
                :label="t('arsiv.surum_geriYukle')"
                icon="pi pi-history"
                size="small"
                outlined
                @click="surumGeriYukle(s)"
              />
            </div>
          </li>
        </ul>
      </section>

      <section
        v-else-if="aktifBolum === 'baglantilar'"
        id="belge-panel-baglantilar"
        role="tabpanel"
        aria-labelledby="belge-sekme-baglantilar"
        class="detay-panel"
      >
        <div
          v-if="yazma"
          class="baglanti-ekle-satir"
        >
          <Select
            v-model="yeniBaglanti.varlikTuru"
            :options="varlikTuruSecenekleri"
            option-label="label"
            option-value="value"
            :placeholder="t('arsiv.baglanti_varlikTuru')"
            :aria-label="t('arsiv.baglanti_varlikTuru')"
            class="baglanti-tur"
          />
          <InputText
            v-model="yeniBaglanti.varlikId"
            type="number"
            min="1"
            :placeholder="t('arsiv.baglanti_varlikId')"
            :aria-label="t('arsiv.baglanti_varlikId')"
            class="baglanti-id"
          />
          <Button
            :label="t('arsiv.baglanti_ekle')"
            icon="pi pi-link"
            size="small"
            @click="baglantiEkle"
          />
        </div>

        <p
          v-if="!(detay.baglantilar || []).length"
          class="panel-bos"
        >
          {{ t('arsiv.baglanti_yok') }}
        </p>
        <ul
          v-else
          class="baglanti-kartlar"
        >
          <li
            v-for="b in detay.baglantilar"
            :key="b.id"
            class="baglanti-kart"
            :class="{ oneri: b.durum === 'ONERI' }"
          >
            <div class="baglanti-sol">
              <div class="baglanti-ust">
                <Tag :value="`${t(`arsiv.varlikTuru_${b.varlikTuru}`)} #${b.varlikId}`" />
                <Tag
                  v-if="b.durum === 'ONERI'"
                  severity="warning"
                  :value="t('arsiv.baglanti_otomatikOneri')"
                />
                <Tag
                  v-else-if="b.durum"
                  :severity="b.durum === 'ONAYLANDI' ? 'success' : b.durum === 'REDDEDILDI' ? 'danger' : 'secondary'"
                  :value="b.durum"
                />
                <span
                  v-if="b.etiket"
                  class="baglanti-etiket"
                >{{ b.etiket }}</span>
              </div>
              <div
                v-if="b.aciklama"
                class="baglanti-aciklama"
              >
                {{ b.aciklama }}
              </div>
              <div class="baglanti-meta">
                <span v-if="b.kaynak">{{ t('arsiv.baglanti_kaynak') }}: {{ b.kaynak }}</span>
                <span v-if="b.guvenSkoru != null">{{ t('arsiv.baglanti_guven') }}: {{ b.guvenSkoru }}</span>
                <span v-if="b.olusturmaTarihi">{{ formatTarihSaat(b.olusturmaTarihi) }}</span>
              </div>
            </div>
            <div class="baglanti-aksiyonlar">
              <template v-if="b.durum === 'ONERI'">
                <Button
                  :label="t('arsiv.onay_onayla')"
                  icon="pi pi-check"
                  severity="success"
                  size="small"
                  @click="baglantiKarar(b, true)"
                />
                <Button
                  :label="t('arsiv.onay_reddet')"
                  icon="pi pi-times"
                  severity="danger"
                  size="small"
                  outlined
                  @click="baglantiKarar(b, false)"
                />
              </template>
              <Button
                v-if="baglantiUrl(b)"
                icon="pi pi-external-link"
                size="small"
                text
                :aria-label="t('arsiv.baglanti_ac')"
                :title="t('arsiv.baglanti_ac')"
                @click="baglantiAc(b)"
              />
              <Button
                v-if="yazma || yonetim"
                icon="pi pi-trash"
                size="small"
                text
                severity="danger"
                :aria-label="t('arsiv.baglanti_sil')"
                :title="t('arsiv.baglanti_sil')"
                @click="baglantiSil(b)"
              />
            </div>
          </li>
        </ul>
      </section>

      <section
        v-else-if="aktifBolum === 'onay'"
        id="belge-panel-onay"
        role="tabpanel"
        aria-labelledby="belge-sekme-onay"
        class="detay-panel"
      >
        <div class="panel-arac">
          <h4>{{ t('arsiv.onay_baslik') }}</h4>
          <Button
            v-if="yazma"
            :label="t('arsiv.onay_gonder')"
            icon="pi pi-send"
            size="small"
            @click="onayaGonderAc"
          />
        </div>

        <div
          v-if="onayBekleyenAdim"
          class="onay-karar-kutusu"
        >
          <div>
            <strong>{{ onayBekleyenAdim.onaylayiciAd || ben?.displayName || ben?.username }}</strong>
            <span class="onay-adim-etiket">
              {{ t('arsiv.onay_adim', { no: onayBekleyenAdim.adimNo, toplam: onayBekleyenAdim.toplamAdim }) }}
            </span>
          </div>
          <div class="onay-karar-butonlar">
            <Button
              :label="t('arsiv.onay_onayla')"
              icon="pi pi-check"
              severity="success"
              size="small"
              :loading="onayIslemde"
              @click="onaylaOnay"
            />
            <Button
              :label="t('arsiv.onay_reddet')"
              icon="pi pi-times"
              severity="danger"
              outlined
              size="small"
              :loading="onayIslemde"
              @click="redDialogAc"
            />
          </div>
        </div>

        <p
          v-if="!(detay.onaylar || []).length"
          class="panel-bos"
        >
          {{ t('arsiv.onay_yok') }}
        </p>
        <ul
          v-else
          class="onay-liste"
        >
          <li
            v-for="o in detay.onaylar"
            :key="o.id"
            class="onay-kart"
          >
            <div class="onay-kart-ust">
              <strong>{{ t('arsiv.onay_adim', { no: o.adimNo, toplam: o.toplamAdim }) }}</strong>
              <Tag
                :severity="onayDurumRengi(o.durum)"
                :value="onayDurumEtiketi(o.durum)"
              />
            </div>
            <div class="onay-kart-meta">
              <span>{{ t('arsiv.onay_onaylayici') }}: {{ o.onaylayiciAd || '-' }}</span>
              <span v-if="o.talepEdenKullaniciId">
                {{ t('arsiv.onay_talepEden') }}: {{ o.talepEdenAd || `#${o.talepEdenKullaniciId}` }}
              </span>
              <span v-if="o.talepTarihi">{{ t('arsiv.onay_talepTarihi') }}: {{ formatTarihSaat(o.talepTarihi) }}</span>
              <span v-if="o.kararTarihi">{{ t('arsiv.onay_kararTarihi') }}: {{ formatTarihSaat(o.kararTarihi) }}</span>
            </div>
            <p
              v-if="o.gerekce"
              class="onay-gerekce"
            >
              {{ t('arsiv.onay_gerekce') }}: {{ o.gerekce }}
            </p>
          </li>
        </ul>
      </section>

      <section
        v-else-if="aktifBolum === 'notlar'"
        id="belge-panel-notlar"
        role="tabpanel"
        aria-labelledby="belge-sekme-notlar"
        class="detay-panel"
      >
        <div class="not-ekle">
          <Textarea
            v-model="yeniNot.icerik"
            rows="2"
            auto-resize
            :placeholder="t('arsiv.not_icerik')"
            :aria-label="t('arsiv.not_icerik')"
            class="w-full"
          />
          <div class="not-ekle-alt">
            <label class="onay-kutu">
              <Checkbox
                v-model="yeniNot.dahili"
                binary
              />
              <span>{{ t('arsiv.not_dahili') }}</span>
            </label>
            <Button
              :label="t('arsiv.not_ekle')"
              icon="pi pi-plus"
              size="small"
              :loading="notIslemde"
              @click="notEkle"
            />
          </div>
        </div>

        <p
          v-if="!(detay.notlar || []).length"
          class="panel-bos"
        >
          {{ t('arsiv.not_yok') }}
        </p>
        <ul
          v-else
          class="not-liste"
        >
          <li
            v-for="n in detay.notlar"
            :key="n.id"
            class="not-kart"
          >
            <div class="not-kart-ust">
              <strong>{{ n.kullaniciAd || `#${n.kullaniciId}` }}</strong>
              <Tag
                v-if="n.dahili"
                severity="warning"
                :value="t('arsiv.not_dahiliRozet')"
              />
              <span class="not-tarih">{{ formatTarihSaat(n.guncellemeTarihi || n.olusturmaTarihi) }}</span>
            </div>
            <template v-if="notDuzenleId === n.id">
              <Textarea
                v-model="notDuzenleIcerik"
                rows="2"
                auto-resize
                :aria-label="t('arsiv.not_icerik')"
                class="w-full"
              />
              <div class="not-kart-aksiyonlar">
                <Button
                  :label="t('arsiv.not_kaydet')"
                  icon="pi pi-check"
                  size="small"
                  :loading="notIslemde"
                  @click="notGuncelle(n)"
                />
                <Button
                  :label="t('arsiv.iptal')"
                  icon="pi pi-times"
                  size="small"
                  text
                  @click="notDuzenleId = null"
                />
              </div>
            </template>
            <template v-else>
              <p class="not-icerik">
                {{ n.icerik }}
              </p>
              <div class="not-kart-aksiyonlar">
                <Button
                  :label="t('arsiv.not_duzenle')"
                  icon="pi pi-pencil"
                  size="small"
                  text
                  @click="notDuzenleAc(n)"
                />
                <Button
                  :label="t('common.delete')"
                  icon="pi pi-trash"
                  size="small"
                  text
                  severity="danger"
                  @click="notSil(n)"
                />
              </div>
            </template>
          </li>
        </ul>
      </section>

      <section
        v-else-if="aktifBolum === 'butunluk'"
        id="belge-panel-butunluk"
        role="tabpanel"
        aria-labelledby="belge-sekme-butunluk"
        class="detay-panel"
      >
        <div class="panel-arac">
          <h4>{{ t('arsiv.butunluk_baslik') }}</h4>
          <Button
            :label="butunlukDogrulaniyor ? t('arsiv.butunluk_dogrulaniyor') : t('arsiv.butunluk_dogrula')"
            icon="pi pi-verified"
            size="small"
            :loading="butunlukDogrulaniyor"
            @click="butunlukDogrula"
          />
        </div>
        <p
          v-if="!sonKontrol"
          class="panel-bos"
        >
          {{ t('arsiv.butunluk_kontrolYok') }}
        </p>
        <div
          v-else
          class="butunluk-kart"
          :class="{ hatali: sonKontrol.durum === 'HATA' }"
        >
          <Tag
            :severity="sonKontrol.durum === 'OK' ? 'success' : 'danger'"
            :value="sonKontrol.durum === 'OK' ? t('arsiv.butunluk_durumOk') : t('arsiv.butunluk_durumHata')"
          />
          <div class="butunluk-sha">
            <span>{{ t('arsiv.butunluk_beklenen') }}: <code :title="sonKontrol.beklenenSha256">{{ shaKisalt(sonKontrol.beklenenSha256) }}</code></span>
            <span>{{ t('arsiv.butunluk_bulunan') }}: <code :title="sonKontrol.bulunanSha256">{{ shaKisalt(sonKontrol.bulunanSha256) }}</code></span>
          </div>
          <div class="butunluk-meta">
            <span v-if="sonKontrol.surumNo">{{ t('arsiv.surum_no', { n: sonKontrol.surumNo }) }}</span>
            <span>{{ t('arsiv.butunluk_kontrolTarihi') }}: {{ formatTarihSaat(sonKontrol.kontrolTarihi) }}</span>
          </div>
          <p
            v-if="sonKontrol.hataMesaji"
            class="butunluk-hata"
          >
            {{ t('arsiv.butunluk_hataMesaji') }}: {{ sonKontrol.hataMesaji }}
          </p>
        </div>
        <ul
          v-if="(detay.butunlukKontrolleri || []).length > 1"
          class="butunluk-gecmis"
        >
          <li
            v-for="k in detay.butunlukKontrolleri"
            :key="k.id"
          >
            <Tag
              :severity="k.durum === 'OK' ? 'success' : 'danger'"
              :value="k.durum"
            />
            <span>{{ formatTarihSaat(k.kontrolTarihi) }}</span>
            <code :title="k.bulunanSha256">{{ shaKisalt(k.bulunanSha256) }}</code>
          </li>
        </ul>
      </section>

      <section
        v-else
        id="belge-panel-indirmeler"
        role="tabpanel"
        aria-labelledby="belge-sekme-indirmeler"
        class="detay-panel"
      >
        <div class="panel-arac">
          <h4>{{ t('arsiv.indirme_baslik') }}</h4>
          <Button
            icon="pi pi-refresh"
            size="small"
            text
            :aria-label="t('arsiv.yenile')"
            :title="t('arsiv.yenile')"
            @click="indirmeleriYukle"
          />
        </div>
        <p
          v-if="!(indirmeler || []).length"
          class="panel-bos"
        >
          {{ t('arsiv.indirme_yok') }}
        </p>
        <div
          v-else
          class="indirme-liste"
        >
          <div
            v-for="d in indirmeler"
            :key="d.id"
            class="indirme-satir"
          >
            <Tag
              :severity="d.basarili ? 'success' : 'danger'"
              :value="d.basarili ? t('arsiv.indirme_basarili') : t('arsiv.indirme_basarisiz')"
            />
            <span class="indirme-islem">{{ d.islem === 'ONIZLEME' ? t('arsiv.indirme_onizleme') : t('arsiv.indirme_indirme') }}</span>
            <span>{{ d.kullaniciAd || '-' }}</span>
            <span>{{ formatTarihSaat(d.olusturmaTarihi) }}</span>
            <span class="indirme-ip">{{ d.ip }}</span>
            <span
              v-if="d.userAgent"
              class="indirme-ua"
              :title="d.userAgent"
            >{{ d.userAgent }}</span>
          </div>
        </div>
      </section>
    </div>

    <template #footer>
      <div class="detay-alt-butonlar">
        <div class="detay-alt-sol">
          <Button
            v-if="detay && (yazma || yonetim)"
            :label="t('arsiv.imzayaGonder')"
            icon="pi pi-signature"
            size="small"
            outlined
            data-test="belge-imzaya-gonder"
            @click="imzayaGonder"
          />
          <Button
            v-if="detay && !detay.arsivlendi && (yazma || yonetim)"
            :label="t('arsiv.belge_arsivle')"
            icon="pi pi-inbox"
            size="small"
            outlined
            @click="arsivle"
          />
          <Button
            v-if="detay && detay.arsivlendi && (yazma || yonetim)"
            :label="t('arsiv.belge_geriAl')"
            icon="pi pi-replay"
            size="small"
            outlined
            @click="geriAl"
          />
          <Button
            v-if="detay && detay.arsivlendi && ben?.arsivAdmin"
            :label="t('arsiv.belge_kaliciSil')"
            icon="pi pi-trash"
            size="small"
            severity="danger"
            outlined
            @click="kaliciSil"
          />
        </div>
        <Button
          :label="t('arsiv.kapat')"
          icon="pi pi-times"
          size="small"
          @click="kapat"
        />
      </div>
    </template>
  </AppDialog>

  <BelgeYetkiDialog
    v-if="detay"
    v-model:visible="yetkiDialog"
    hedef-tur="BELGE"
    :hedef-id="detay.id"
    :kullanicilar="kullanicilar"
    :departmanlar="departmanlar"
    @kaydedildi="detayYukle"
  />

  <AppDialog
    v-model:visible="redDialog"
    :header="t('arsiv.onay_redBaslik')"
    modal
    size="sm"
  >
    <p class="red-aciklama">
      {{ t('arsiv.onay_redAciklama') }}
    </p>
    <div class="form-alan">
      <label for="belge-red-gerekce">{{ t('arsiv.onay_redGerekce') }}</label>
      <Textarea
        id="belge-red-gerekce"
        v-model="redGerekce"
        rows="3"
        auto-resize
        :placeholder="t('arsiv.onay_redGerekcePlaceholder')"
        class="w-full"
      />
      <small
        v-if="redHata"
        class="alan-hata"
        role="alert"
      >{{ redHata }}</small>
    </div>
    <template #footer>
      <Button
        :label="t('arsiv.iptal')"
        icon="pi pi-times"
        text
        @click="redDialog = false"
      />
      <Button
        :label="t('arsiv.onay_reddet')"
        icon="pi pi-times"
        severity="danger"
        :loading="onayIslemde"
        @click="reddetGonder"
      />
    </template>
  </AppDialog>

  <AppDialog
    v-model:visible="gonderDialog"
    :header="t('arsiv.onay_gonderBaslik')"
    modal
    size="md"
  >
    <div class="gonder-icerik">
      <p class="gonder-aciklama">
        {{ t('arsiv.onay_onaylayicilariSec') }}
      </p>
      <div class="gonder-ekle">
        <Select
          v-model="secilecekOnaylayici"
          :options="onaylayiciSecenekleri"
          option-label="label"
          option-value="value"
          :placeholder="t('arsiv.onay_onaylayiciSec')"
          :aria-label="t('arsiv.onay_onaylayiciSec')"
          class="gonder-select"
        />
        <Button
          :label="t('arsiv.onay_onaylayiciEkle')"
          icon="pi pi-plus"
          size="small"
          outlined
          @click="onaylayiciEkle"
        />
      </div>
      <p
        v-if="!gonderListesi.length"
        class="panel-bos"
      >
        {{ t('arsiv.onay_onaylayiciGerekli') }}
      </p>
      <ol
        v-else
        class="gonder-liste"
      >
        <li
          v-for="(id, index) in gonderListesi"
          :key="id"
        >
          <span class="gonder-sira">{{ t('arsiv.onay_sira', { n: index + 1 }) }}</span>
          <span class="gonder-ad">{{ kullaniciAdi(id) }}</span>
          <Button
            icon="pi pi-times"
            text
            size="small"
            :aria-label="t('arsiv.yukle_baglantiKaldir')"
            :title="t('arsiv.yukle_baglantiKaldir')"
            @click="gonderListesi.splice(index, 1)"
          />
        </li>
      </ol>
    </div>
    <template #footer>
      <Button
        :label="t('arsiv.iptal')"
        icon="pi pi-times"
        text
        @click="gonderDialog = false"
      />
      <Button
        :label="t('arsiv.onay_gonder')"
        icon="pi pi-send"
        :loading="gonderiliyor"
        @click="onayaGonder"
      />
    </template>
  </AppDialog>
</template>

<script setup>
import { computed, onBeforeUnmount, reactive, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRouter } from 'vue-router'
import { useConfirm } from 'primevue/useconfirm'
import AppDialog from '../AppDialog.vue'
import AppDatePicker from '../form/AppDatePicker.vue'
import BelgeYetkiDialog from './BelgeYetkiDialog.vue'
import { arsivAPI, cariHesapAPI } from '../../api/index.js'
import { unwrapList } from '../../api/utils/unwrap.js'
import { useToastBildirim } from '../../composables/useToastBildirim.js'
import { formatTarihSaat } from '../../utils/format.js'
import {
  TUR_SECENEKLERI,
  GIZLILIK_SECENEKLERI,
  VARLIK_TURLERI,
  dosyaDogrula,
  formatBoyut,
  shaKisalt,
  tarihGirdi,
  dosyaIkon,
  pdfMi,
  onizlenebilirMi
} from './arsivYardimci.js'

const props = defineProps({
  visible: { type: Boolean, default: false },
  belgeId: { type: [Number, String], default: null },
  klasorler: { type: Array, default: () => [] },
  etiketler: { type: Array, default: () => [] },
  kullanicilar: { type: Array, default: () => [] },
  departmanlar: { type: Array, default: () => [] },
  ben: { type: Object, default: null }
})
const emit = defineEmits(['update:visible', 'guncellendi', 'arsivlendi', 'silindi'])
const { t } = useI18n()
const toastBildirim = useToastBildirim()
const confirm = useConfirm()
const router = useRouter()

const kabulEdilen =
  '.pdf,.doc,.docx,.xls,.xlsx,.ppt,.pptx,.odt,.ods,.odp,.jpg,.jpeg,.png,.gif,.webp,.bmp,.txt,.csv,.rtf,.zip'

const sekmeler = [
  { key: 'genel', etiket: 'arsiv.detay_genel', ikon: 'pi pi-info-circle' },
  { key: 'ocr', etiket: 'arsiv.ocr_sekme', ikon: 'pi pi-sparkles' },
  { key: 'surumler', etiket: 'arsiv.surum_baslik', ikon: 'pi pi-history' },
  { key: 'baglantilar', etiket: 'arsiv.baglanti_baslik', ikon: 'pi pi-link' },
  { key: 'onay', etiket: 'arsiv.onay_baslik', ikon: 'pi pi-check-circle' },
  { key: 'notlar', etiket: 'arsiv.not_baslik', ikon: 'pi pi-comments' },
  { key: 'butunluk', etiket: 'arsiv.butunluk_baslik', ikon: 'pi pi-verified' },
  { key: 'indirmeler', etiket: 'arsiv.indirme_baslik', ikon: 'pi pi-download' }
]

const detay = ref(null)
const yukleniyor = ref(false)
const hata = ref('')
const aktifBolum = ref('genel')
const yetkiDialog = ref(false)

const metaForm = ref(bosMetaForm())
const metaKaydediliyor = ref(false)
const etiketListesi = ref([])

const seciliSurumId = ref(null)
const onizlemeUrl = ref('')
const onizlemeYukleniyor = ref(false)
const onizlemeHata = ref('')

const surumDosyaInput = ref(null)
const yeniSurumDosyasi = ref(null)
const yeniSurumNotu = ref('')
const surumYukleniyor = ref(false)

const yeniBaglanti = ref({ varlikTuru: null, varlikId: null })

const yeniNot = ref({ icerik: '', dahili: false })
const notDuzenleId = ref(null)
const notDuzenleIcerik = ref('')
const notIslemde = ref(false)

const indirmeler = ref([])
const butunlukDogrulaniyor = ref(false)

const redDialog = ref(false)
const redGerekce = ref('')
const redHata = ref('')
const onayIslemde = ref(false)

const gonderDialog = ref(false)
const gonderListesi = ref([])
const secilecekOnaylayici = ref(null)
const gonderiliyor = ref(false)

// OCR (AI) ve taslak olusturma
const OCR_MASRAF_KATEGORILERI = ['DIGER', 'YAKIT', 'YEMEK', 'KONAKLAMA', 'ULASIM', 'MALZEME']
const ocrYukleniyor = ref(false)
const ocrHata = ref('')
const ocrSonuc = ref(null)
const ocrTaslakYukleniyor = reactive({ MASRAF: false, FATURA: false })
const ocrTaslakHata = ref('')
const ocrTaslakSonuc = ref(null)
const masrafKategori = ref('DIGER')
const faturaCariId = ref(null)
const cariListesi = ref([])
const cariYukleniyor = ref(false)
const cariHata = ref('')
const cariArama = ref('')

function bosMetaForm() {
  return {
    dosyaAdi: '',
    aciklama: '',
    dahiliNot: '',
    tur: 'DIGER',
    gizlilik: 'NORMAL',
    klasorId: null,
    etiketIdleri: [],
    sonKullanmaTarihi: '',
    sozlesmeBaslangic: '',
    sozlesmeBitis: '',
    hatirlatmaGunleri: '',
    hatirlatmaAktif: false,
    sorumluKullaniciId: null,
    sorumluDepartmanId: null,
    onayGerekli: false
  }
}

const ben = computed(() => props.ben || {})
const yonetim = computed(() => !!(detay.value?.yetkiler?.yonetim || ben.value.admin || ben.value.arsivAdmin))
const yazma = computed(
  () =>
    !!(
      detay.value?.yetkiler?.yazma ||
      detay.value?.yazabilir ||
      ben.value.admin ||
      ben.value.arsivAdmin ||
      ben.value.yazmaYetkisi
    )
)
const onayYetkisi = computed(
  () => !!(detay.value?.yetkiler?.onay || ben.value.onayYetkisi || ben.value.admin || ben.value.arsivAdmin)
)

const turSecenekleri = computed(() =>
  TUR_SECENEKLERI.map((v) => ({ value: v, label: t(`arsiv.tur_${v}`) }))
)
const gizlilikSecenekleri = computed(() =>
  GIZLILIK_SECENEKLERI.map((v) => ({ value: v, label: t(`arsiv.gizlilik_${v}`) }))
)
const varlikTuruSecenekleri = computed(() =>
  VARLIK_TURLERI.map((v) => ({ value: v, label: t(`arsiv.varlikTuru_${v}`) }))
)
const klasorSecenekleri = computed(() => [
  { value: null, label: t('arsiv.klasor_genel') },
  ...(props.klasorler || []).map((k) => ({ value: k.id, label: k.ad }))
])
const kullaniciSecenekleri = computed(() =>
  (props.kullanicilar || []).map((k) => ({ value: k.id, label: k.displayName || k.username || `#${k.id}` }))
)
const departmanSecenekleri = computed(() =>
  (props.departmanlar || []).map((d) => ({ value: d.id, label: d.ad || d.kod || `#${d.id}` }))
)

const ocrKaydi = computed(() => ocrSonuc.value || detay.value?.ocr || null)
const masrafKategoriSecenekleri = computed(() =>
  OCR_MASRAF_KATEGORILERI.map((v) => ({ value: v, label: t(`arsiv.ocr_kategori_${v}`) }))
)
const cariSecenekleri = computed(() => {
  const q = cariArama.value.trim().toLocaleLowerCase('tr-TR')
  return cariListesi.value
    .filter((c) => !q || String(c.ad || '').toLocaleLowerCase('tr-TR').includes(q))
    .map((c) => ({ value: c.id, label: c.ad || `#${c.id}` }))
})

const kullaniciAdi = (id) => {
  const k = (props.kullanicilar || []).find((x) => Number(x.id) === Number(id))
  return k ? k.displayName || k.username || `#${id}` : `#${id}`
}

const surumSecenekleri = computed(() =>
  (detay.value?.surumler || []).map((s) => ({
    value: s.id,
    label: `${t('arsiv.surum_no', { n: s.surumNo })}${s.guncel ? ` (${t('arsiv.surum_guncel')})` : ''}`
  }))
)

const seciliSurum = computed(() =>
  (detay.value?.surumler || []).find((s) => Number(s.id) === Number(seciliSurumId.value)) || null
)
const seciliDosyaAdi = computed(
  () => seciliSurum.value?.orijinalAd || detay.value?.dosyaAdi || ''
)
const seciliMime = computed(() => seciliSurum.value?.mimeTipi || detay.value?.mimeTipi || '')
const onizlenebilir = computed(() => onizlenebilirMi(seciliDosyaAdi.value, seciliMime.value))

const onayBekleyenAdim = computed(() => {
  const liste = detay.value?.onaylar || []
  const bekleyenler = liste.filter((o) => o.durum === 'BEKLIYOR' || o.durum === 'BEKLEMEDE')
  if (!bekleyenler.length) return null
  const banaAtanan = bekleyenler.find((o) => Number(o.onaylayiciKullaniciId) === Number(ben.value.id))
  if (banaAtanan) return banaAtanan
  if (onayYetkisi.value) return bekleyenler[0]
  return null
})

const onayDurumRengi = (durum) => {
  if (durum === 'ONAYLANDI') return 'success'
  if (durum === 'REDDEDILDI') return 'danger'
  return 'warning'
}
const onayDurumEtiketi = (durum) => {
  if (durum === 'ONAYLANDI') return t('arsiv.onay_onaylandi')
  if (durum === 'REDDEDILDI') return t('arsiv.onay_reddedildi')
  if (durum === 'BEKLEMEDE') return t('arsiv.onay_beklemede')
  return t('arsiv.onay_bekliyor')
}

const sonKontrol = computed(() => {
  const liste = detay.value?.butunlukKontrolleri || []
  if (!liste.length) return null
  return [...liste].sort((a, b) => {
    if (a.id != null && b.id != null) return Number(b.id) - Number(a.id)
    return String(b.kontrolTarihi || '').localeCompare(String(a.kontrolTarihi || ''))
  })[0]
})

const onaylayiciSecenekleri = computed(() => {
  const haric = new Set([Number(ben.value.id), Number(detay.value?.olusturanKullaniciId)])
  const secili = new Set(gonderListesi.value.map(Number))
  return (props.kullanicilar || [])
    .filter((k) => !haric.has(Number(k.id)) && !secili.has(Number(k.id)))
    .map((k) => ({ value: k.id, label: k.displayName || k.username || `#${k.id}` }))
})

const urlTemizle = () => {
  if (onizlemeUrl.value && typeof URL !== 'undefined' && URL.revokeObjectURL) {
    URL.revokeObjectURL(onizlemeUrl.value)
  }
  onizlemeUrl.value = ''
}

const metaDoldur = () => {
  const d = detay.value
  metaForm.value = {
    dosyaAdi: d?.dosyaAdi || '',
    aciklama: d?.aciklama || '',
    dahiliNot: d?.dahiliNot || '',
    tur: d?.tur || 'DIGER',
    gizlilik: d?.gizlilik || 'NORMAL',
    klasorId: d?.klasorId ?? null,
    etiketIdleri: (d?.etiketler || []).map((e) => e.id),
    sonKullanmaTarihi: tarihGirdi(d?.sonKullanmaTarihi),
    sozlesmeBaslangic: tarihGirdi(d?.sozlesmeBaslangic),
    sozlesmeBitis: tarihGirdi(d?.sozlesmeBitis),
    hatirlatmaGunleri: d?.hatirlatmaGunleri || '',
    hatirlatmaAktif: !!d?.hatirlatmaAktif,
    sorumluKullaniciId: d?.sorumluKullaniciId ?? null,
    sorumluDepartmanId: d?.sorumluDepartmanId ?? null,
    onayGerekli: !!d?.onayGerekli
  }
}

const cariListesiYukle = async () => {
  if (cariYukleniyor.value) return
  cariYukleniyor.value = true
  cariHata.value = ''
  try {
    const yanit = await cariHesapAPI.getAll({ size: 200 })
    cariListesi.value = unwrapList(yanit)
  } catch (err) {
    cariHata.value = err?.response?.data?.message || t('arsiv.ocr_cariYuklenemedi')
    cariListesi.value = []
  } finally {
    cariYukleniyor.value = false
  }
}

const ocrOku = async () => {
  if (!detay.value || ocrYukleniyor.value) return
  ocrYukleniyor.value = true
  ocrHata.value = ''
  ocrTaslakHata.value = ''
  ocrTaslakSonuc.value = null
  try {
    const yanit = await arsivAPI.ocr(detay.value.id)
    const veri = yanit?.data || null
    if (!veri) {
      ocrHata.value = t('arsiv.ocr_hata')
      return
    }
    ocrSonuc.value = veri
    detay.value.ocr = veri
    if (veri.durum === 'OK' && !cariListesi.value.length) cariListesiYukle()
  } catch (err) {
    ocrHata.value = err?.response?.data?.message || t('arsiv.ocr_hata')
  } finally {
    ocrYukleniyor.value = false
  }
}

const ocrTaslakOlustur = async (tur) => {
  if (!detay.value || ocrTaslakYukleniyor[tur]) return
  ocrTaslakHata.value = ''
  ocrTaslakSonuc.value = null
  const govde = { tur }
  if (tur === 'MASRAF') govde.kategori = masrafKategori.value || undefined
  if (tur === 'FATURA' && faturaCariId.value != null) govde.cariId = faturaCariId.value
  ocrTaslakYukleniyor[tur] = true
  try {
    const yanit = await arsivAPI.ocrTaslak(detay.value.id, govde)
    const veri = yanit?.data || {}
    ocrTaslakSonuc.value = {
      tur: veri.tur || tur,
      id: veri.id ?? null,
      url: veri.url || (tur === 'MASRAF' ? '/masraflar' : null),
      mesaj: veri.mesaj || ''
    }
    toastBildirim.basarili(veri.mesaj || t('arsiv.ocr_taslakOlusturuldu'))
    emit('guncellendi', detay.value.id)
  } catch (err) {
    ocrTaslakHata.value = err?.response?.data?.message || t('arsiv.ocr_taslakOlusturulamadi')
  } finally {
    ocrTaslakYukleniyor[tur] = false
  }
}

const imzayaGonder = () => {
  if (!detay.value) return
  router.push({ path: '/imzalar', query: { belgeId: detay.value.id } })
}

const detayYukle = async () => {
  if (!props.belgeId) return
  yukleniyor.value = true
  hata.value = ''
  try {
    const yanit = await arsivAPI.belge(props.belgeId)
    const veri = yanit?.data || null
    detay.value = veri
    if (veri) {
      etiketListesi.value = [...(props.etiketler || [])]
      metaDoldur()
      if (veri.ocr?.durum === 'OK' && !cariListesi.value.length) cariListesiYukle()
      const guncel = (veri.surumler || []).find((s) => s.guncel)
      if (seciliSurumId.value == null) {
        seciliSurumId.value = veri.guncelSurumId ?? guncel?.id ?? (veri.surumler || [])[0]?.id ?? null
      }
      await onizlemeYukle()
      if (yonetim.value || veri.yetkiler?.yonetim || veri.yazabilir) indirmeleriYukle()
    }
  } catch (err) {
    hata.value = err?.response?.data?.message || t('arsiv.detay_detayYuklenemedi')
    toastBildirim.hata(hata.value)
  } finally {
    yukleniyor.value = false
  }
}

const onizlemeYukle = async () => {
  urlTemizle()
  onizlemeHata.value = ''
  if (!detay.value || !onizlenebilir.value) {
    onizlemeYukleniyor.value = false
    return
  }
  onizlemeYukleniyor.value = true
  try {
    const yanit = await arsivAPI.onizleme(detay.value.id, seciliSurumId.value || undefined)
    const blob = yanit?.data instanceof Blob ? yanit.data : new Blob([yanit?.data])
    urlTemizle()
    onizlemeUrl.value = URL.createObjectURL(blob)
  } catch {
    onizlemeHata.value = t('arsiv.detay_onizlemeHata')
  } finally {
    onizlemeYukleniyor.value = false
  }
}

const sifirla = () => {
  urlTemizle()
  detay.value = null
  hata.value = ''
  yukleniyor.value = false
  aktifBolum.value = 'genel'
  seciliSurumId.value = null
  metaForm.value = bosMetaForm()
  indirmeler.value = []
  yeniNot.value = { icerik: '', dahili: false }
  notDuzenleId.value = null
  yeniBaglanti.value = { varlikTuru: null, varlikId: null }
  yeniSurumDosyasi.value = null
  yeniSurumNotu.value = ''
  redDialog.value = false
  gonderDialog.value = false
  yetkiDialog.value = false
  onizlemeHata.value = ''
  ocrYukleniyor.value = false
  ocrHata.value = ''
  ocrSonuc.value = null
  ocrTaslakYukleniyor.MASRAF = false
  ocrTaslakYukleniyor.FATURA = false
  ocrTaslakHata.value = ''
  ocrTaslakSonuc.value = null
  masrafKategori.value = 'DIGER'
  faturaCariId.value = null
  cariListesi.value = []
  cariArama.value = ''
  cariHata.value = ''
  cariYukleniyor.value = false
}

watch(
  () => [props.visible, props.belgeId],
  ([gorunur]) => {
    if (gorunur && props.belgeId) {
      sifirla()
      detayYukle()
    } else if (!gorunur) {
      sifirla()
    }
  },
  { immediate: true }
)

onBeforeUnmount(urlTemizle)

const sekmeTus = (olay, sekme) => {
  const index = sekmeler.findIndex((s) => s.key === sekme.key)
  let hedef = null
  if (olay.key === 'ArrowRight') hedef = sekmeler[(index + 1) % sekmeler.length]
  else if (olay.key === 'ArrowLeft') hedef = sekmeler[(index - 1 + sekmeler.length) % sekmeler.length]
  if (hedef) {
    olay.preventDefault()
    aktifBolum.value = hedef.key
    const el = document.getElementById(`belge-sekme-${hedef.key}`)
    if (el) el.focus()
  }
}

const metaKaydet = async () => {
  if (!yazma.value || metaKaydediliyor.value || !detay.value) return
  const f = metaForm.value
  const govde = {
    dosyaAdi: f.dosyaAdi,
    aciklama: f.aciklama,
    dahiliNot: f.dahiliNot,
    tur: f.tur,
    gizlilik: f.gizlilik,
    klasorId: f.klasorId,
    sonKullanmaTarihi: f.sonKullanmaTarihi || null,
    sozlesmeBaslangic: f.sozlesmeBaslangic || null,
    sozlesmeBitis: f.sozlesmeBitis || null,
    hatirlatmaGunleri: f.hatirlatmaGunleri,
    hatirlatmaAktif: f.hatirlatmaAktif,
    sorumluKullaniciId: f.sorumluKullaniciId,
    sorumluDepartmanId: f.sorumluDepartmanId,
    onayGerekli: f.onayGerekli,
    etiketIdleri: f.etiketIdleri
  }
  metaKaydediliyor.value = true
  try {
    await arsivAPI.belgeGuncelle(detay.value.id, govde)
    toastBildirim.basarili(t('arsiv.detay_kaydedildi'))
    emit('guncellendi', detay.value.id)
    await detayYukle()
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('arsiv.detay_kaydedilemedi'))
  } finally {
    metaKaydediliyor.value = false
  }
}

const orijinalAdBul = (surumId) => {
  const s = (detay.value?.surumler || []).find((x) => Number(x.id) === Number(surumId))
  return s?.orijinalAd || detay.value?.dosyaAdi || 'belge'
}

const indir = async (surumId) => {
  if (!detay.value) return
  try {
    const yanit = await arsivAPI.indir(detay.value.id, surumId || undefined)
    const blob = yanit?.data instanceof Blob ? yanit.data : new Blob([yanit?.data])
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = orijinalAdBul(surumId)
    document.body.appendChild(a)
    a.click()
    a.remove()
    setTimeout(() => URL.revokeObjectURL(url), 1000)
    toastBildirim.bilgi(t('arsiv.indirme_baslatildi'))
  } catch {
    toastBildirim.hata(t('arsiv.indirme_indirilemedi'))
  }
}

const surumuOnizle = (s) => {
  seciliSurumId.value = s.id
  aktifBolum.value = 'genel'
  onizlemeYukle()
}

const surumDosyaSecildi = (olay) => {
  const dosya = olay?.target?.files?.[0]
  if (!dosya) return
  const sonuc = dosyaDogrula(dosya)
  if (!sonuc.gecerli) {
    toastBildirim.uyari(t(`arsiv.yukle_${sonuc.hata}`))
    return
  }
  yeniSurumDosyasi.value = dosya
}

const surumYukle = async () => {
  if (surumYukleniyor.value || !detay.value) return
  if (!yeniSurumDosyasi.value) {
    toastBildirim.uyari(t('arsiv.surum_dosyaZorunlu'))
    return
  }
  surumYukleniyor.value = true
  try {
    await arsivAPI.surumEkle(detay.value.id, yeniSurumDosyasi.value, yeniSurumNotu.value)
    toastBildirim.basarili(t('arsiv.surum_yuklendi'))
    yeniSurumDosyasi.value = null
    yeniSurumNotu.value = ''
    if (surumDosyaInput.value) surumDosyaInput.value.value = ''
    seciliSurumId.value = null
    await detayYukle()
    emit('guncellendi', detay.value?.id)
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('arsiv.surum_yuklenemedi'))
  } finally {
    surumYukleniyor.value = false
  }
}

const surumGeriYukle = (surum) => {
  if (!detay.value) return
  confirm.require({
    message: t('arsiv.surum_geriYukleOnay', { n: surum.surumNo }),
    header: t('arsiv.detay_baslik'),
    icon: 'pi pi-exclamation-triangle',
    acceptLabel: t('arsiv.surum_geriYukle'),
    rejectLabel: t('arsiv.vazgec'),
    accept: async () => {
      try {
        await arsivAPI.surumGeriYukle(detay.value.id, surum.id)
        toastBildirim.basarili(t('arsiv.surum_geriYuklendi'))
        seciliSurumId.value = null
        await detayYukle()
        emit('guncellendi', detay.value?.id)
      } catch (err) {
        toastBildirim.hata(err?.response?.data?.message || t('arsiv.surum_geriYuklenemedi'))
      }
    },
    reject: () => {}
  })
}

const baglantiEkle = async () => {
  if (!detay.value) return
  const tur = yeniBaglanti.value.varlikTuru
  const id = Number(yeniBaglanti.value.varlikId)
  if (!tur || !Number.isFinite(id) || id <= 0) {
    toastBildirim.uyari(t('arsiv.baglanti_idGerekli'))
    return
  }
  try {
    await arsivAPI.baglantiEkle(detay.value.id, { varlikTuru: tur, varlikId: id })
    yeniBaglanti.value = { varlikTuru: null, varlikId: null }
    toastBildirim.basarili(t('arsiv.baglanti_eklendi'))
    await detayYukle()
    emit('guncellendi', detay.value?.id)
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('arsiv.baglanti_eklenemedi'))
  }
}

const baglantiKarar = async (baglanti, onay) => {
  if (!detay.value) return
  try {
    await arsivAPI.baglantiKarar(detay.value.id, baglanti.id, onay)
    toastBildirim.basarili(onay ? t('arsiv.baglanti_onaylandi') : t('arsiv.baglanti_reddedildi'))
    await detayYukle()
    emit('guncellendi', detay.value?.id)
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('arsiv.baglanti_islemHatasi'))
  }
}

const baglantiSil = (baglanti) => {
  if (!detay.value) return
  confirm.require({
    message: t('arsiv.baglanti_silmeOnay'),
    header: t('arsiv.detay_silmeOnayi'),
    icon: 'pi pi-exclamation-triangle',
    acceptLabel: t('arsiv.evet'),
    rejectLabel: t('arsiv.vazgec'),
    accept: async () => {
      try {
        await arsivAPI.baglantiSil(detay.value.id, baglanti.id)
        toastBildirim.basarili(t('arsiv.baglanti_silindi'))
        await detayYukle()
        emit('guncellendi', detay.value?.id)
      } catch (err) {
        toastBildirim.hata(err?.response?.data?.message || t('arsiv.baglanti_silinemedi'))
      }
    },
    reject: () => {}
  })
}

const VARLIK_YOLLARI = {
  FATURA: '/faturalar',
  TEKLIF: '/teklifler',
  SIPARIS: '/siparisler',
  IRSALIYE: '/irsaliyeler',
  CARI_HESAP: '/cari-hesaplar',
  STOK: '/stoklar',
  PERSONEL: '/personel',
  PROJE: '/projeler',
  GOREV: '/calisma',
  KASA_HAREKETI: '/kasa',
  BANKA_HAREKETI: '/bankalar'
}

const baglantiUrl = (b) => {
  if (b?.url) return b.url
  const taban = VARLIK_YOLLARI[b?.varlikTuru]
  if (taban && b?.varlikId != null) return `${taban}/${b.varlikId}`
  return null
}

const baglantiAc = (b) => {
  const url = baglantiUrl(b)
  if (!url) return
  if (/^https?:\/\//i.test(url)) window.open(url, '_blank', 'noopener')
  else router.push(url)
}

const notEkle = async () => {
  if (!detay.value || notIslemde.value) return
  const icerik = String(yeniNot.value.icerik || '').trim()
  if (!icerik) return
  notIslemde.value = true
  try {
    await arsivAPI.notEkle(detay.value.id, { icerik, dahili: !!yeniNot.value.dahili })
    yeniNot.value = { icerik: '', dahili: false }
    toastBildirim.basarili(t('arsiv.not_eklendi'))
    await detayYukle()
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('arsiv.not_islemHatasi'))
  } finally {
    notIslemde.value = false
  }
}

const notDuzenleAc = (not) => {
  notDuzenleId.value = not.id
  notDuzenleIcerik.value = not.icerik || ''
}

const notGuncelle = async (not) => {
  if (!detay.value || notIslemde.value) return
  const icerik = String(notDuzenleIcerik.value || '').trim()
  if (!icerik) return
  notIslemde.value = true
  try {
    await arsivAPI.notGuncelle(detay.value.id, not.id, { icerik })
    notDuzenleId.value = null
    toastBildirim.basarili(t('arsiv.not_guncellendi'))
    await detayYukle()
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('arsiv.not_islemHatasi'))
  } finally {
    notIslemde.value = false
  }
}

const notSil = (not) => {
  if (!detay.value) return
  confirm.require({
    message: t('arsiv.not_silmeOnay'),
    header: t('arsiv.detay_silmeOnayi'),
    icon: 'pi pi-exclamation-triangle',
    acceptLabel: t('arsiv.evet'),
    rejectLabel: t('arsiv.vazgec'),
    accept: async () => {
      try {
        await arsivAPI.notSil(detay.value.id, not.id)
        toastBildirim.basarili(t('arsiv.not_silindi'))
        await detayYukle()
      } catch (err) {
        toastBildirim.hata(err?.response?.data?.message || t('arsiv.not_islemHatasi'))
      }
    },
    reject: () => {}
  })
}

const indirmeleriYukle = async () => {
  if (!detay.value) return
  try {
    const yanit = await arsivAPI.indirmeler(detay.value.id)
    const veri = yanit?.data
    indirmeler.value = Array.isArray(veri) ? veri : veri?.content || []
  } catch {
    indirmeler.value = []
  }
}

const butunlukDogrula = async () => {
  if (!detay.value || butunlukDogrulaniyor.value) return
  butunlukDogrulaniyor.value = true
  try {
    const yanit = await arsivAPI.butunlukDogrula(detay.value.id, seciliSurumId.value || undefined)
    const sonuc = yanit?.data
    if (sonuc) {
      const mevcut = detay.value.butunlukKontrolleri || []
      detay.value.butunlukKontrolleri = [sonuc, ...mevcut.filter((k) => k.id !== sonuc.id)]
      detay.value.butunlukDurumu = sonuc.durum
      toastBildirim.basarili(sonuc.durum === 'OK' ? t('arsiv.butunluk_ok') : t('arsiv.butunluk_hata'))
    }
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('arsiv.butunluk_dogrulamaHatasi'))
  } finally {
    butunlukDogrulaniyor.value = false
  }
}

const onaylaOnay = () => {
  const adim = onayBekleyenAdim.value
  if (!adim) return
  confirm.require({
    message: t('arsiv.onay_onaylaOnay'),
    header: t('arsiv.onay_onaylaBaslik'),
    icon: 'pi pi-check-circle',
    acceptLabel: t('arsiv.onay_onayla'),
    rejectLabel: t('arsiv.vazgec'),
    accept: async () => {
      onayIslemde.value = true
      try {
        await arsivAPI.onayla(adim.id, '')
        toastBildirim.basarili(t('arsiv.onay_onaylandiBildir'))
        await detayYukle()
        emit('guncellendi', detay.value?.id)
      } catch (err) {
        toastBildirim.hata(err?.response?.data?.message || t('arsiv.onay_islemHatasi'))
      } finally {
        onayIslemde.value = false
      }
    },
    reject: () => {}
  })
}

const redDialogAc = () => {
  redGerekce.value = ''
  redHata.value = ''
  redDialog.value = true
}

const reddetGonder = async () => {
  const adim = onayBekleyenAdim.value
  if (!adim || onayIslemde.value) return
  if (String(redGerekce.value || '').trim().length < 3) {
    redHata.value = t('arsiv.onay_redGerekceZorunlu')
    return
  }
  onayIslemde.value = true
  redHata.value = ''
  try {
    await arsivAPI.reddet(adim.id, redGerekce.value.trim())
    redDialog.value = false
    toastBildirim.basarili(t('arsiv.onay_reddedildiBildir'))
    await detayYukle()
    emit('guncellendi', detay.value?.id)
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('arsiv.onay_islemHatasi'))
  } finally {
    onayIslemde.value = false
  }
}

const onayaGonderAc = () => {
  gonderListesi.value = []
  secilecekOnaylayici.value = null
  gonderDialog.value = true
}

const onaylayiciEkle = () => {
  const id = secilecekOnaylayici.value
  if (id == null) return
  if (Number(id) === Number(ben.value.id) || Number(id) === Number(detay.value?.olusturanKullaniciId)) {
    toastBildirim.uyari(t('arsiv.onay_kendiSecilemez'))
    return
  }
  if (gonderListesi.value.length >= 10) {
    toastBildirim.uyari(t('arsiv.onay_enFazlaOn'))
    return
  }
  if (!gonderListesi.value.some((x) => Number(x) === Number(id))) gonderListesi.value.push(id)
  secilecekOnaylayici.value = null
}

const onayaGonder = async () => {
  if (!detay.value || gonderiliyor.value) return
  if (!gonderListesi.value.length) {
    toastBildirim.uyari(t('arsiv.onay_onaylayiciGerekli'))
    return
  }
  gonderiliyor.value = true
  try {
    await arsivAPI.onayaGonder(detay.value.id, gonderListesi.value.map(Number))
    gonderDialog.value = false
    toastBildirim.basarili(t('arsiv.onay_gonderildi'))
    await detayYukle()
    emit('guncellendi', detay.value?.id)
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('arsiv.onay_gonderilemedi'))
  } finally {
    gonderiliyor.value = false
  }
}

const arsivle = () => {
  if (!detay.value) return
  confirm.require({
    message: t('arsiv.detay_arsivleOnay'),
    header: t('arsiv.belge_arsivle'),
    icon: 'pi pi-inbox',
    acceptLabel: t('arsiv.belge_arsivle'),
    rejectLabel: t('arsiv.vazgec'),
    accept: async () => {
      try {
        await arsivAPI.belgeArsivle(detay.value.id)
        toastBildirim.basarili(t('arsiv.detay_arsivlendi'))
        emit('arsivlendi', detay.value.id)
        await detayYukle()
        emit('guncellendi', detay.value?.id)
      } catch (err) {
        toastBildirim.hata(err?.response?.data?.message || t('arsiv.detay_arsivlenemedi'))
      }
    },
    reject: () => {}
  })
}

const geriAl = () => {
  if (!detay.value) return
  confirm.require({
    message: t('arsiv.detay_geriAlOnay'),
    header: t('arsiv.belge_geriAl'),
    icon: 'pi pi-replay',
    acceptLabel: t('arsiv.belge_geriAl'),
    rejectLabel: t('arsiv.vazgec'),
    accept: async () => {
      try {
        await arsivAPI.belgeGeriAl(detay.value.id)
        toastBildirim.basarili(t('arsiv.detay_geriAlindi'))
        emit('arsivlendi', detay.value.id)
        await detayYukle()
        emit('guncellendi', detay.value?.id)
      } catch (err) {
        toastBildirim.hata(err?.response?.data?.message || t('arsiv.detay_geriAlinamadi'))
      }
    },
    reject: () => {}
  })
}

const kaliciSil = () => {
  if (!detay.value) return
  confirm.require({
    message: t('arsiv.detay_kaliciSilOnay'),
    header: t('arsiv.belge_kaliciSil'),
    icon: 'pi pi-exclamation-triangle',
    acceptLabel: t('arsiv.belge_kaliciSil'),
    rejectLabel: t('arsiv.vazgec'),
    accept: async () => {
      try {
        await arsivAPI.belgeSil(detay.value.id, true)
        toastBildirim.basarili(t('arsiv.detay_kaliciSilindi'))
        emit('silindi', detay.value.id)
        kapat()
      } catch (err) {
        toastBildirim.hata(err?.response?.data?.message || t('arsiv.detay_kaliciSilinemedi'))
      }
    },
    reject: () => {}
  })
}

const kapat = () => emit('update:visible', false)

defineExpose({
  detayYukle,
  metaKaydet,
  metaForm,
  detay,
  indir,
  onizlemeYukle,
  surumYukle,
  surumGeriYukle,
  baglantiEkle,
  baglantiKarar,
  baglantiAc,
  baglantiUrl,
  notEkle,
  notGuncelle,
  notSil,
  butunlukDogrula,
  onaylaOnay,
  reddetGonder,
  onayaGonder,
  arsivle,
  geriAl,
  kaliciSil,
  onayBekleyenAdim,
  sonKontrol,
  onayaGonderAc,
  onaylayiciEkle,
  yeniBaglanti,
  yeniNot,
  gonderListesi,
  onizlemeUrl,
  seciliSurumId,
  redDialog,
  redGerekce,
  redHata,
  gonderDialog,
  secilecekOnaylayici,
  notDuzenleId,
  notDuzenleIcerik,
  notDuzenleAc,
  indirmeler,
  yeniSurumDosyasi,
  yeniSurumNotu,
  surumDosyaSecildi,
  aktifBolum,
  onayIslemde,
  butunlukDogrulaniyor,
  metaKaydediliyor,
  ocrOku,
  ocrTaslakOlustur,
  ocrKaydi,
  ocrYukleniyor,
  ocrHata,
  ocrSonuc,
  ocrTaslakSonuc,
  ocrTaslakHata,
  ocrTaslakYukleniyor,
  masrafKategori,
  faturaCariId,
  cariListesi,
  cariArama,
  cariSecenekleri,
  cariListesiYukle,
  imzayaGonder
})
</script>

<style scoped>
.detay-baslik {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  min-width: 0;
  flex-wrap: wrap;
}
.detay-baslik > i {
  color: var(--accent-text);
  font-size: var(--font-xl);
}
.detay-baslik-metin {
  display: flex;
  flex-direction: column;
  min-width: 0;
}
.detay-baslik-metin strong {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  max-width: 60vw;
}
.detay-arsiv-no {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.detay-yukleniyor,
.detay-hata {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: var(--space-3);
  padding: var(--space-8);
  color: var(--text-secondary);
}
.detay-icerik {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}
.detay-sekmeler {
  display: flex;
  gap: var(--space-1);
  overflow-x: auto;
  border-bottom: 1px solid var(--border);
  padding-bottom: var(--space-1);
}
.detay-sekme {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  min-height: 36px;
  padding: var(--space-2) var(--space-3);
  border: none;
  border-bottom: 2px solid transparent;
  background: transparent;
  color: var(--text-secondary);
  font-size: var(--font-md);
  white-space: nowrap;
  cursor: pointer;
}
.detay-sekme:hover {
  color: var(--text-primary);
}
.detay-sekme.aktif {
  color: var(--accent-text, var(--accent));
  border-bottom-color: var(--accent);
  font-weight: var(--weight-semibold);
}
.detay-panel {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
  min-height: 320px;
}
.detay-ust-bilgi {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-4);
  font-size: var(--font-sm);
  color: var(--text-secondary);
}
.detay-kaynak {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: var(--space-3);
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--info-border, var(--border));
  border-radius: var(--radius-md);
  background: var(--info-soft, var(--bg-muted));
  font-size: var(--font-sm);
  color: var(--text-secondary);
}
.detay-kaynak-alan {
  min-width: 0;
  overflow-wrap: anywhere;
}
.ocr-durum {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: var(--space-3);
  padding: var(--space-8);
  color: var(--text-secondary);
}
.ocr-hata {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: var(--space-3);
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--danger-border, var(--border-strong));
  border-radius: var(--radius-md);
  background: var(--danger-soft, var(--bg-muted));
  color: var(--danger-on-soft, var(--danger-text));
  font-size: var(--font-sm);
}
.ocr-hata span {
  flex: 1 1 200px;
  min-width: 0;
  overflow-wrap: anywhere;
}
.ocr-bos {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-8) var(--space-4);
  border: 1px dashed var(--border);
  border-radius: var(--radius-md);
  text-align: center;
  color: var(--text-secondary);
}
.ocr-bos-ikon {
  font-size: var(--font-32);
  color: var(--accent-text);
  line-height: 1;
}
.ocr-bos h4 {
  margin: 0;
  font-size: var(--font-lg);
  color: var(--text-primary);
}
.ocr-bos p {
  margin: 0;
  max-width: 60ch;
  line-height: 1.5;
  font-size: var(--font-md);
}
.ocr-guncelleme {
  font-size: var(--font-xs);
  color: var(--text-muted);
  font-variant-numeric: tabular-nums;
}
.ocr-ozet {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: var(--space-3);
  margin: 0;
}
.ocr-ozet > div {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  padding: var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
  min-width: 0;
}
.ocr-ozet dt {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.ocr-ozet dd {
  margin: 0;
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.ocr-tablo-sarmal {
  overflow-x: auto;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
}
.ocr-tablo {
  width: 100%;
  border-collapse: collapse;
  font-size: var(--font-sm);
}
.ocr-tablo th,
.ocr-tablo td {
  padding: var(--space-2) var(--space-3);
  text-align: left;
  border-bottom: 1px solid var(--border);
  white-space: nowrap;
}
.ocr-tablo th {
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
  background: var(--bg-muted);
}
.ocr-tablo tbody tr:last-child td {
  border-bottom: none;
}
.ocr-taslak {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  padding: var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-muted);
}
.ocr-taslak-aciklama {
  margin: 0;
  font-size: var(--font-sm);
  color: var(--text-secondary);
}
.ocr-taslak-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-4);
}
.ocr-taslak-blok {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  min-width: 0;
}
.ocr-taslak-blok > label {
  font-size: var(--font-sm);
  font-weight: var(--weight-medium);
  color: var(--text-secondary);
}
.ocr-taslak-sonuc {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: var(--space-2);
  padding: var(--space-3);
  border: 1px solid var(--success-border, var(--border));
  border-radius: var(--radius-md);
  background: var(--success-soft, var(--bg-card));
  color: var(--success-on-soft, var(--success-text));
  font-size: var(--font-sm);
}
.ocr-taslak-baglanti {
  color: var(--accent-text);
  font-weight: var(--weight-semibold);
  text-decoration: underline;
}
.detay-ust-bilgi code,
.surum-meta code,
.butunluk-sha code {
  font-family: var(--font-mono, monospace);
  font-size: var(--font-xs);
}
.detay-genel-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1.1fr);
  gap: var(--space-5);
  align-items: start;
}
.onizleme-panel,
.meta-panel {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  min-width: 0;
}
.panel-baslik,
.panel-arac {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.panel-baslik h4,
.panel-arac h4 {
  margin: 0;
  font-size: var(--font-lg);
}
.onizleme-arac {
  display: flex;
  align-items: center;
  gap: var(--space-2);
}
.onizleme-alan {
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-muted);
  overflow: hidden;
  min-height: 320px;
  display: flex;
  align-items: center;
  justify-content: center;
}
.onizleme-cerceve {
  width: 100%;
  height: 460px;
  border: none;
}
.onizleme-resim {
  max-width: 100%;
  max-height: 460px;
  object-fit: contain;
}
.onizleme-durum {
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-muted);
  min-height: 200px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: var(--space-3);
  padding: var(--space-6);
  color: var(--text-secondary);
  text-align: center;
}
.onizleme-yok i {
  font-size: var(--font-32);
  color: var(--text-muted);
}
.meta-form {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-3);
}
.form-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
}
.form-alan--genis {
  grid-column: 1 / -1;
}
.form-alan > label {
  font-size: var(--font-sm);
  color: var(--text-secondary);
  font-weight: var(--weight-medium);
}
.form-alan--onaylar {
  grid-column: 1 / -1;
  flex-direction: row;
  gap: var(--space-5);
  flex-wrap: wrap;
}
.onay-kutu {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  font-size: var(--font-md);
  color: var(--text-secondary);
  cursor: pointer;
}
.meta-kaydet {
  grid-column: 1 / -1;
  display: flex;
  justify-content: flex-end;
}
.tarih-girdi {
  width: 100%;
  min-height: 38px;
  padding: 0 var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-primary);
  color: var(--text-primary);
  font-size: var(--font-md);
}
.tarih-girdi:focus-visible {
  outline: none;
  border-color: var(--accent);
  box-shadow: var(--focus-ring);
}
.w-full {
  width: 100%;
}
.alan-ipucu {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.alan-hata {
  font-size: var(--font-xs);
  color: var(--danger);
}
.panel-bos {
  margin: 0;
  padding: var(--space-6);
  text-align: center;
  color: var(--text-muted);
  border: 1px dashed var(--border);
  border-radius: var(--radius-md);
  font-size: var(--font-md);
}
.surum-yukle {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
  align-items: center;
  padding: var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-muted);
}
.surum-dosya-girdi {
  flex: 1;
  min-width: 180px;
  color: var(--text-secondary);
  font-size: var(--font-sm);
}
.surum-not-girdi {
  flex: 1;
  min-width: 180px;
}
.surum-liste,
.baglanti-kartlar,
.onay-liste,
.not-liste,
.butunluk-gecmis,
.gonder-liste {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
}
.surum-satir,
.baglanti-kart,
.onay-kart,
.not-kart {
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  padding: var(--space-4);
  background: var(--bg-card);
  display: flex;
  gap: var(--space-4);
  justify-content: space-between;
  align-items: flex-start;
}
.surum-satir.secili {
  border-color: var(--accent-border);
  background: var(--accent-soft);
}
.surum-sol {
  min-width: 0;
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
}
.surum-ust,
.baglanti-ust,
.onay-kart-ust,
.not-kart-ust {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
}
.surum-ad {
  font-size: var(--font-md);
  color: var(--text-primary);
  word-break: break-word;
}
.surum-meta,
.baglanti-meta,
.onay-kart-meta,
.butunluk-meta,
.butunluk-sha {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-3);
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.surum-not,
.onay-gerekce,
.not-icerik {
  margin: var(--space-1) 0 0;
  font-size: var(--font-md);
  color: var(--text-secondary);
  white-space: pre-wrap;
  word-break: break-word;
}
.surum-aksiyonlar,
.baglanti-aksiyonlar,
.onay-karar-butonlar,
.not-kart-aksiyonlar {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
}
.baglanti-ekle-satir,
.gonder-ekle,
.not-ekle-alt {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
}
.baglanti-tur,
.gonder-select {
  flex: 1;
  min-width: 170px;
}
.baglanti-id {
  width: 130px;
}
.baglanti-kart.oneri {
  border-color: var(--warning-border, var(--border-strong));
  background: var(--warning-soft, var(--bg-muted));
}
.baglanti-sol {
  min-width: 0;
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
}
.baglanti-etiket {
  font-size: var(--font-xs);
  color: var(--text-secondary);
}
.baglanti-aciklama {
  font-size: var(--font-md);
  color: var(--text-secondary);
}
.onay-karar-kutusu {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-4);
  flex-wrap: wrap;
  padding: var(--space-4);
  border: 1px solid var(--accent-border);
  border-radius: var(--radius-md);
  background: var(--accent-soft);
}
.onay-adim-etiket {
  margin-left: var(--space-2);
  font-size: var(--font-xs);
  color: var(--text-secondary);
}
.not-ekle {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  padding: var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-muted);
}
.not-kart {
  flex-direction: column;
  align-items: stretch;
  gap: var(--space-2);
}
.not-tarih {
  margin-left: auto;
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.butunluk-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  padding: var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
}
.butunluk-kart.hatali {
  border-color: var(--danger-border, var(--border-strong));
}
.butunluk-hata {
  margin: 0;
  color: var(--danger-text, var(--danger));
  font-size: var(--font-md);
}
.butunluk-gecmis li {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  font-size: var(--font-sm);
  color: var(--text-secondary);
  padding: var(--space-2) 0;
  border-bottom: 1px solid var(--border);
}
.indirme-liste {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.indirme-satir {
  display: grid;
  grid-template-columns: auto auto 1fr 1fr 1fr;
  gap: var(--space-3);
  align-items: center;
  padding: var(--space-2) var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  font-size: var(--font-sm);
  color: var(--text-secondary);
}
.indirme-ip,
.indirme-ua {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.indirme-ua {
  grid-column: 1 / -1;
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.detay-alt-butonlar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
  width: 100%;
}
.detay-alt-sol {
  display: flex;
  gap: var(--space-2);
  flex-wrap: wrap;
}
.red-aciklama,
.gonder-aciklama {
  margin: 0 0 var(--space-3);
  font-size: var(--font-md);
  color: var(--text-secondary);
}
.gonder-icerik {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}
.gonder-liste li {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-2) var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
}
.gonder-sira {
  font-size: var(--font-xs);
  color: var(--text-muted);
  min-width: 68px;
}
.gonder-ad {
  flex: 1;
  font-size: var(--font-md);
}
@media (max-width: 900px) {
  .detay-genel-grid {
    grid-template-columns: 1fr;
  }
  .ocr-ozet {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
@media (max-width: 640px) {
  .meta-form {
    grid-template-columns: 1fr;
  }
  .ocr-ozet,
  .ocr-taslak-grid {
    grid-template-columns: 1fr;
  }
  .detay-sekme {
    min-height: 44px;
  }
  .surum-satir,
  .baglanti-kart,
  .onay-kart {
    flex-direction: column;
  }
  .indirme-satir {
    grid-template-columns: 1fr 1fr;
  }
}
</style>
