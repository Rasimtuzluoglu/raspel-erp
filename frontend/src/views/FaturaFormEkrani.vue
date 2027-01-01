<template>
  <div class="fatura-form-sayfa">
    <!-- UST KOMUT ALANI: baslik + durum + ana aksiyonlar + ince meta satiri.
         Eski ayri "ozet seridi" kaldirildi; bilgi girisi tek yerde (asagidaki
         Fatura Bilgileri karti). -->
    <header class="fatura-ust-alan">
      <PageHeader
        :title="ustBaslik"
        icon="pi pi-file-edit"
      >
        <template #actions>
          <Button
            v-if="!duzenlemeMi"
            :label="t('faturalar.kaynaktanDoldur')"
            icon="pi pi-download"
            class="p-button-outlined"
            data-test="fatura-kaynaktan-doldur"
            @click="kaynakDialogAc"
          />
          <Button
            :label="t('faturalar.listeyeDon')"
            icon="pi pi-arrow-left"
            class="p-button-text"
            @click="listeyeDon"
          />
        </template>
      </PageHeader>

      <div
        class="fatura-ust-meta"
        :aria-label="ustBaslik"
        data-test="fatura-ozet-seridi"
      >
        <div class="meta-oge meta-cari">
          <span class="meta-etiket">{{ t('faturalar.colCari') }}</span>
          <strong
            class="meta-deger"
            :class="{ 'deger-bos': !cariAdi }"
            data-test="fatura-ozet-cari"
          >{{ cariAdi || t('faturalar.cariSeciniz') }}</strong>
        </div>

        <div
          v-if="mevcutFatura?.faturaNumarasi"
          class="meta-oge"
        >
          <span class="meta-etiket">{{ t('faturalar.colFaturaNo') }}</span>
          <strong
            class="meta-deger meta-no"
            data-test="fatura-ozet-no"
          >{{ mevcutFatura.faturaNumarasi }}</strong>
        </div>

        <div class="meta-durum">
          <Tag
            :value="durumEtiket(durumDegeri)"
            :severity="durumSeverity(durumDegeri)"
            data-test="fatura-ozet-durum"
          />
        </div>
      </div>
    </header>

    <div
      v-if="yukleniyor"
      class="form-yukleniyor"
      :aria-label="t('common.loading')"
    >
      <SkeletonLoader
        :count="4"
        height="52px"
      />
    </div>

    <Message
      v-else-if="yuklemeHatasi"
      severity="error"
      :closable="false"
      :text="yuklemeHatasi"
    />

    <template v-else>
      <div class="fatura-form-grid">
        <!-- TAM GENISLIK: fatura bilgileri karti (eski sol sidebar kaldirildi) -->
        <section
          class="form-panel fatura-bilgi-karti"
          data-test="fatura-bilgi-karti"
        >
          <h2 class="form-panel-baslik">
            <i
              class="pi pi-info-circle"
              aria-hidden="true"
            />
            {{ t('faturalar.bolumFaturaBilgileri') }}
          </h2>

          <div class="bilgi-grid bilgi-grid-ust">
            <div class="form-alan fb-cari">
              <div class="etiket-satir">
                <label
                  class="form-etiket"
                  for="faturaCari"
                >
                  {{ form.tur === 'ALIS' ? t('faturalar.tedarikci') : t('faturalar.musteri') }}
                  <span class="zorunlu">*</span>
                </label>
                <Button
                  v-if="form.cariHesapId && duzenlenebilir"
                  :label="t('faturalar.sonFaturaKopyala')"
                  icon="pi pi-copy"
                  class="p-button-text p-button-sm son-fatura-kopyala"
                  @click="sonFaturayiKopyala"
                />
              </div>
              <AutoComplete
                ref="cariAutoRef"
                v-model="seciliCariNesnesi"
                input-id="faturaCari"
                :suggestions="cariOnerileri"
                option-label="ad"
                :force-selection="false"
                :loading="cariOnerileriYukleniyor"
                :placeholder="form.tur === 'ALIS' ? t('faturalar.tedarikciAra') : t('faturalar.cariAra')"
                :disabled="!duzenlenebilir"
                :pt="{ dropdown: { 'aria-label': form.tur === 'ALIS' ? t('faturalar.tedarikci') : t('faturalar.musteri') } }"
                :title="t('faturalar.kisayolCari')"
                aria-keyshortcuts="F4"
                dropdown
                class="w-full"
                data-test="fatura-cari"
                @complete="cariAra"
                @option-select="cariSecildi"
              >
                <template #option="slotProps">
                  <div class="cari-opsiyon">
                    <span>{{ slotProps.option.ad }}</span>
                    <span class="cari-opsiyon-detay">{{ slotProps.option.vergiNumarasi || slotProps.option.telefon || '' }}</span>
                  </div>
                </template>
              </AutoComplete>
            </div>

            <div class="form-alan fb-tur">
              <label
                class="form-etiket"
                for="faturaTur"
              >
                {{ t('faturalar.faturaTuru') }}
                <span class="zorunlu">*</span>
              </label>
              <Dropdown
                v-model="form.tur"
                input-id="faturaTur"
                :options="turSecenekleri"
                option-label="label"
                option-value="value"
                :disabled="!duzenlenebilir"
                :placeholder="t('faturalar.faturaTuruSeciniz')"
                class="w-full"
                data-test="fatura-tur"
              />
            </div>

            <div class="form-alan fb-tarih">
              <label
                class="form-etiket"
                for="faturaTarih"
              >
                {{ t('common.date') }}
                <span class="zorunlu">*</span>
              </label>
              <AppDatePicker
                id="faturaTarih"
                v-model="form.tarih"
                :disabled="!duzenlenebilir"
                date-format="dd.mm.yy"
                show-icon
                class="w-full"
                data-test="fatura-tarih"
              />
            </div>

            <div class="bilgi-para-grup">
              <div class="form-alan">
                <label
                  class="form-etiket"
                  for="faturaParaBirimi"
                >{{ t('faturalar.paraBirimi') }}</label>
                <Dropdown
                  v-model="form.paraBirimi"
                  input-id="faturaParaBirimi"
                  :options="['TRY', 'USD', 'EUR', 'GBP', 'SAR', 'GAU']"
                  :disabled="!duzenlenebilir"
                  class="w-full"
                  placeholder="TRY (₺)"
                  data-test="fatura-para-birimi"
                />
              </div>

              <div
                v-if="form.paraBirimi && form.paraBirimi !== 'TRY'"
                class="form-alan"
              >
                <label
                  class="form-etiket"
                  for="faturaKur"
                >{{ t('faturalar.kurManuel') }}</label>
                <InputNumber
                  v-model="form.kur"
                  input-id="faturaKur"
                  :min="0"
                  :min-fraction-digits="2"
                  :max-fraction-digits="6"
                  :disabled="kurKilitli || !duzenlenebilir"
                  class="w-full"
                  data-test="fatura-kur"
                />
                <small class="form-ipucu">
                  1 {{ form.paraBirimi }} =
                  <span v-if="kurDegeri != null">{{ formatPara(kurDegeri, 'TRY') }}</span>
                  <span v-else>{{ t('faturalar.kurYuklenemedi') }}</span>
                  <template v-if="kurKilitli"> · {{ t('faturalar.kurDegistirilemez') }}</template>
                </small>
              </div>
            </div>
          </div>

          <h3 class="form-grup-baslik">
            <i
              class="pi pi-sliders-h"
              aria-hidden="true"
            />
            {{ t('faturalar.ekBilgiler') }}
          </h3>

          <div class="bilgi-grid">
            <div class="form-alan fb-depo">
              <label
                class="form-etiket"
                for="faturaDepo"
              >{{ t('faturalar.depo') }}</label>
              <Dropdown
                v-model="form.depoId"
                input-id="faturaDepo"
                :options="depolar"
                option-label="ad"
                option-value="id"
                :placeholder="t('faturalar.depoSecin')"
                :disabled="depoKilitli || !duzenlenebilir"
                :title="depoAdi || t('faturalar.varsayilanDepo')"
                show-clear
                class="w-full"
                data-test="fatura-depo"
              />
              <small
                v-if="depoAdi"
                class="form-ipucu"
              >{{ depoAdi }}</small>
            </div>

            <div class="form-alan fb-proje">
              <label
                class="form-etiket"
                for="faturaProje"
              >{{ t('faturalar.proje') }}</label>
              <Select
                v-model="form.projeId"
                input-id="faturaProje"
                :options="projeler"
                option-label="ad"
                option-value="id"
                :placeholder="t('faturalar.projeSecin')"
                :disabled="!duzenlenebilir"
                filter
                show-clear
                class="w-full"
                data-test="fatura-proje"
              />
            </div>

            <div class="form-alan fb-masraf">
              <label
                class="form-etiket"
                for="faturaMasrafMerkezi"
              >{{ t('faturalar.masrafMerkezi') }}</label>
              <InputText
                id="faturaMasrafMerkezi"
                v-model="form.masrafMerkezi"
                :disabled="!duzenlenebilir"
                maxlength="100"
                :placeholder="t('faturalar.masrafMerkeziPlaceholder')"
                class="w-full"
                data-test="fatura-masraf-merkezi"
              />
            </div>

            <div class="form-alan fb-aciklama">
              <label
                class="form-etiket"
                for="faturaAciklama"
              >{{ t('common.description') }}</label>
              <Textarea
                id="faturaAciklama"
                v-model="form.aciklama"
                :disabled="!duzenlenebilir"
                rows="1"
                auto-resize
                class="w-full"
                data-test="fatura-aciklama"
              />
            </div>
          </div>

          <h3 class="form-grup-baslik">
            <i
              class="pi pi-truck"
              aria-hidden="true"
            />
            {{ t('faturalar.teslimatBilgileri') }}
          </h3>

          <div class="bilgi-grid">
            <div class="form-alan fb-teslim-eden">
              <label
                class="form-etiket"
                for="faturaTeslimEden"
              >{{ t('faturalar.teslimEdenPersonel') }}</label>
              <Dropdown
                v-model="form.teslimEden"
                input-id="faturaTeslimEden"
                :options="personelSecenekleri"
                :placeholder="t('faturalar.teslimEdenPlaceholder')"
                :disabled="!duzenlenebilir"
                editable
                show-clear
                class="w-full"
                data-test="fatura-teslim-eden"
              />
            </div>

            <div class="form-alan fb-teslim-durumu">
              <label
                class="form-etiket"
                for="faturaTeslimDurumu"
              >{{ t('faturalar.teslimDurumu') }}</label>
              <Dropdown
                v-model="form.teslimDurumu"
                input-id="faturaTeslimDurumu"
                :options="teslimDurumSecenekleri"
                option-label="label"
                option-value="value"
                :disabled="!duzenlenebilir"
                class="w-full"
              />
            </div>

            <div class="form-alan fb-teslim-notu">
              <label
                class="form-etiket"
                for="faturaTeslimNotu"
              >{{ t('faturalar.teslimNotu') }}</label>
              <Textarea
                id="faturaTeslimNotu"
                v-model="form.teslimNotu"
                :disabled="!duzenlenebilir"
                rows="1"
                auto-resize
                class="w-full"
              />
            </div>

            <template v-if="form.tur === 'SATIS'">
              <div
                v-if="teslimatVar"
                class="teslimat-mevcut fb-tam"
                data-test="fatura-mevcut-teslimat"
              >
                <Tag
                  :value="t('faturalar.mevcutTeslimat')"
                  severity="info"
                />
                <span v-if="mevcutFatura?.driverAd">{{ mevcutFatura.driverAd }}</span>
                <Button
                  :label="t('faturalar.teslimatAc')"
                  icon="pi pi-external-link"
                  class="p-button-text p-button-sm"
                  @click="router.push({ name: 'Teslimatlar' })"
                />
              </div>
              <template v-else>
                <div class="form-alan fb-sofor">
                  <label
                    class="form-etiket"
                    for="faturaSofor"
                  >{{ t('faturalar.sofor') }}</label>
                  <Dropdown
                    v-model="form.driverId"
                    input-id="faturaSofor"
                    :options="suruculer"
                    option-label="ad"
                    option-value="id"
                    :placeholder="t('faturalar.soforSecin')"
                    :disabled="!duzenlenebilir"
                    show-clear
                    class="w-full"
                    data-test="fatura-sofor"
                  />
                </div>

                <div class="form-alan fb-beklenen">
                  <label
                    class="form-etiket"
                    for="faturaBeklenenTeslim"
                  >{{ t('faturalar.beklenenTeslimTarihi') }}</label>
                  <AppDatePicker
                    id="faturaBeklenenTeslim"
                    v-model="form.beklenenTeslimTarihi"
                    :disabled="!duzenlenebilir"
                    date-format="dd.mm.yy"
                    show-icon
                    class="w-full"
                  />
                </div>

                <div class="form-alan fb-adres">
                  <label
                    class="form-etiket"
                    for="faturaTeslimatAdresi"
                  >{{ t('faturalar.teslimatAdresi') }}</label>
                  <Textarea
                    id="faturaTeslimatAdresi"
                    v-model="form.teslimatAdresi"
                    :disabled="!duzenlenebilir"
                    rows="1"
                    auto-resize
                    class="w-full"
                    data-test="fatura-teslimat-adresi"
                  />
                </div>

                <div class="form-alan fb-teslimat-notu">
                  <label
                    class="form-etiket"
                    for="faturaTeslimatNotu"
                  >{{ t('faturalar.teslimatNotu') }}</label>
                  <Textarea
                    id="faturaTeslimatNotu"
                    v-model="form.teslimatNotu"
                    :disabled="!duzenlenebilir"
                    rows="1"
                    auto-resize
                    class="w-full"
                  />
                </div>
              </template>
            </template>
          </div>

          <Message
            v-if="!duzenlenebilir"
            severity="warn"
            :closable="false"
            :text="kilitNedeni"
            class="form-kilit-mesaji"
            data-test="fatura-kilitli"
          />
        </section>

        <!-- SOL ANA ALAN: kalemler (genis) -->
        <section class="form-panel form-panel-orta">
          <div class="form-panel-ust">
            <h2 class="form-panel-baslik">
              <i
                class="pi pi-list"
                aria-hidden="true"
              />
              {{ t('faturalar.faturaKalemleri') }}
            </h2>
            <span class="panel-sayi">{{ form.kalemler.length }}</span>
          </div>
          <FaturaKalemleri
            ref="kalemlerRef"
            aria-keyshortcuts="F2 F3"
            :oto-odak="false"
            :kalemler="form.kalemler"
            :ara-toplam="araToplam"
            :kdv-toplam="kdvToplam"
            :genel-toplam="genelToplam"
            :ozet-goster="false"
            :kdv-secenekleri="[0, 1, 8, 10, 18, 20]"
            @add="kalemEkle"
            @remove="removeKalem"
            @geri-al="kalemGeriAl"
          />
        </section>

        <!-- SAG: sticky ozet karti (toplamlar, odeme, aksiyonlar) -->
        <aside
          class="form-panel form-panel-sag"
          :aria-label="t('faturalar.toplamlar')"
        >
          <h2 class="form-panel-baslik">
            <i
              class="pi pi-calculator"
              aria-hidden="true"
            />
            {{ t('faturalar.toplamlar') }}
          </h2>

          <div class="ozet-toplam-karti">
            <span class="ozet-toplam-etiket">{{ t('faturaDetay.genelToplam') }}</span>
            <strong
              class="ozet-toplam-deger"
              data-test="fatura-genel-toplam"
            >{{ formatPara(genelToplam, form.paraBirimi) }}</strong>

            <div class="ozet-kirilim">
              <div class="ozet-satir">
                <span>{{ t('faturaDetay.araToplam') }}</span>
                <strong>{{ formatPara(araToplam, form.paraBirimi) }}</strong>
              </div>
              <div class="ozet-satir">
                <span>{{ t('faturalar.kdvToplam') }}</span>
                <strong>{{ formatPara(kdvToplam, form.paraBirimi) }}</strong>
              </div>
            </div>
          </div>

          <div class="odeme-kutu">
            <div class="ozet-satir">
              <span>{{ t('faturaDetay.odemeDurumu') }}</span>
              <span :class="['odeme-badge', (odemeDurumu || '').toLowerCase()]">{{ odemeEtiket(odemeDurumu) }}</span>
            </div>
            <div class="ozet-satir">
              <span>{{ t('faturalar.kalanTutar') }}</span>
              <strong>{{ formatPara(kalanTutar, form.paraBirimi) }}</strong>
            </div>
          </div>

          <Message
            v-if="hata"
            severity="error"
            :closable="false"
            :text="hata"
            class="form-hata"
          />

          <div class="form-aksiyonlar">
            <Button
              v-if="kesilebilir"
              :label="t('faturalar.kaydetVeKes')"
              icon="pi pi-check-circle"
              class="w-full fatura-cta-birincil"
              :loading="saving"
              :disabled="!duzenlenebilir"
              :title="t('faturalar.kisayolKaydetVeKes')"
              aria-keyshortcuts="Control+Shift+Enter"
              data-test="fatura-kaydet-kes"
              @click="kesOnayla"
            />
            <div class="aksiyon-ikincil">
              <Button
                :label="mevcutFatura && mevcutFatura.durum === 'KESILDI' ? t('faturalar.guncelle') : t('faturalar.kaydetTaslak')"
                icon="pi pi-save"
                class="p-button-outlined fatura-kaydet-ikincil"
                :loading="saving"
                :disabled="!duzenlenebilir"
                :title="t('faturalar.kisayolKaydet')"
                aria-keyshortcuts="Control+S"
                data-test="fatura-kaydet"
                @click="taslakKaydet"
              />
              <Button
                :label="t('common.vazgec')"
                icon="pi pi-times"
                class="p-button-text fatura-cta-vazgec"
                @click="vazgec"
              />
            </div>
            <small
              class="form-ipucu form-kisayol-ipucu"
              :title="t('faturalar.kisayolIpucu')"
            >{{ t('faturalar.kisayolIpucu') }}</small>
          </div>

          <div
            v-if="aktifFaturaId"
            class="form-aksiyonlar form-aksiyonlar-ek"
            data-test="fatura-aksiyonlar"
          >
            <h3 class="form-alt-baslik">
              <i
                class="pi pi-print"
                aria-hidden="true"
              />
              {{ t('faturalar.aksiyonlar') }}
            </h3>
            <div class="ek-aksiyonlar">
              <template v-if="mevcutFatura?.durum === 'KESILDI'">
                <Button
                  :label="t('faturalar.pdfIndir')"
                  icon="pi pi-file-pdf"
                  class="p-button-outlined w-full"
                  data-test="fatura-pdf"
                  @click="pdfIndir"
                />
                <Button
                  :label="t('faturalar.onizle')"
                  icon="pi pi-eye"
                  class="p-button-outlined w-full"
                  data-test="fatura-onizle"
                  @click="onizleFatura"
                />
                <Button
                  :label="t('faturalar.epostaGonder')"
                  icon="pi pi-envelope"
                  class="p-button-outlined w-full ek-tam"
                  data-test="fatura-eposta"
                  @click="epostaGonder"
                />

                <div class="efatura-grup">
                  <h4 class="form-alt-baslik efatura-baslik">
                    <i
                      class="pi pi-send"
                      aria-hidden="true"
                    />
                    {{ t('faturalar.efaturaBaslik') }}
                  </h4>

                  <div
                    v-if="eFatura"
                    class="efatura-bilgi"
                    data-test="fatura-efatura-bilgi"
                  >
                    <div class="efatura-satir">
                      <span>{{ t('faturalar.ettn') }}</span>
                      <strong class="efatura-ettn">{{ eFatura.ettn || '-' }}</strong>
                    </div>
                    <div class="efatura-satir">
                      <span>{{ t('faturalar.gibDurum') }}</span>
                      <strong>{{ eFatura.gibDurumKodu || '-' }} {{ eFatura.gibDurumAciklama || '' }}</strong>
                    </div>
                    <div class="efatura-butonlar">
                      <Button
                        v-if="Number(eFatura.gibDurumKodu || 0) < 1200"
                        :label="t('faturalar.efaturaGonder')"
                        icon="pi pi-send"
                        class="p-button-sm"
                        :loading="efaturaIslem"
                        data-test="fatura-gib-gonder"
                        @click="efaturaGonder"
                      />
                      <Button
                        :label="t('faturalar.efaturaDurum')"
                        icon="pi pi-refresh"
                        class="p-button-sm p-button-outlined"
                        :loading="efaturaIslem"
                        data-test="fatura-gib-durum"
                        @click="efaturaDurum"
                      />
                      <Button
                        :label="t('faturalar.efaturaXml')"
                        icon="pi pi-download"
                        class="p-button-sm p-button-outlined"
                        data-test="fatura-efatura-xml"
                        @click="efaturaXml"
                      />
                    </div>
                  </div>
                  <Button
                    v-else
                    :label="t('faturalar.efaturaOlustur')"
                    icon="pi pi-send"
                    class="p-button-outlined w-full"
                    :loading="efaturaIslem"
                    data-test="fatura-efatura-olustur"
                    @click="efaturaOlustur"
                  />
                </div>
              </template>
              <small
                v-else-if="mevcutFatura"
                class="form-ipucu ek-tam"
              >{{ t('faturalar.kesildiktenSonra') }}</small>

              <Button
                :label="t('faturalar.fisYazdir')"
                icon="pi pi-print"
                class="p-button-outlined w-full"
                :disabled="!aktifFaturaId"
                data-test="fatura-fis-yazdir"
                @click="fisYazdir"
              />
              <Button
                :label="t('faturalar.urunEtiketi')"
                icon="pi pi-barcode"
                class="p-button-outlined w-full"
                :loading="etiketYukleniyor"
                :disabled="!etiketlenebilirKalemler.length"
                :title="etiketlenebilirKalemler.length ? '' : t('faturalar.etiketYok')"
                data-test="fatura-urun-etiketi"
                @click="urunEtiketiYazdir"
              />
            </div>
          </div>
        </aside>
      </div>
    </template>

    <FaturaTasarimModal
      v-if="tasarimAcik"
      v-model:visible="tasarimAcik"
      :fatura-id="aktifFaturaId"
    />

    <AppDialog
      v-model:visible="kaynakDialog"
      :header="t('faturalar.kaynaktanDoldur')"
      width="560px"
    >
      <div class="form-alan">
        <label class="form-etiket">{{ t('faturalar.kaynakTuru') }}</label>
        <AppSegment
          v-model="kaynakTuru"
          :options="kaynakTurleri"
          boyut="md"
          :allow-empty="false"
          :aria-etiketi="t('faturalar.kaynakTuru')"
          @change="kaynakTurDegisti"
        />
      </div>
      <div class="form-alan">
        <label class="form-etiket">{{ t('faturalar.kaynakSec') }}</label>
        <Dropdown
          v-model="seciliKaynakId"
          :options="kaynakSecenekleri"
          option-label="etiket"
          option-value="id"
          :loading="kaynaklarYukleniyor"
          :placeholder="t('faturalar.kaynakSec')"
          class="w-full"
          data-test="fatura-kaynak-secim"
        />
      </div>
      <template #footer>
        <Button
          :label="t('common.vazgec')"
          class="p-button-text"
          @click="kaynakDialog = false"
        />
        <Button
          :label="t('faturalar.kaynakGetir')"
          icon="pi pi-check"
          :loading="kaynakDolduruluyor"
          :disabled="!seciliKaynakId"
          data-test="fatura-kaynak-getir"
          @click="kaynaktanDoldurTikla"
        />
      </template>
    </AppDialog>

    <!-- Mobil: alt sticky ozet + kaydet -->
    <div
      v-if="!yukleniyor && !yuklemeHatasi"
      class="fatura-form-mobil-bar"
    >
      <div class="mobil-ozet">
        <span>{{ t('faturaDetay.genelToplam') }}</span>
        <strong>{{ formatPara(genelToplam, form.paraBirimi) }}</strong>
      </div>
      <Button
        :label="mobilKaydetEtiketi"
        :icon="kesilebilir ? 'pi pi-check-circle' : 'pi pi-save'"
        :loading="saving"
        :disabled="!duzenlenebilir"
        :title="kesilebilir ? t('faturalar.kisayolKaydetVeKes') : t('faturalar.kisayolKaydet')"
        aria-keyshortcuts="Control+S"
        data-test="fatura-mobil-kaydet"
        @click="mobilKaydet"
      />
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, defineAsyncComponent } from 'vue'
import { useRouter, onBeforeRouteLeave } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { useConfirm } from 'primevue/useconfirm'
import { useDovizStore } from '../stores/dovizStore.js'
import { formatPara, formatDate } from '../utils/format.js'
import { stokAPI } from '../api/index.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { useFaturaForm } from '../composables/useFaturaForm.js'
import { useKisayollar } from '../composables/useKisayollar.js'
import FaturaKalemleri from '../components/FaturaKalemleri.vue'
import AppSegment from '../components/AppSegment.vue'
import AppDialog from '../components/AppDialog.vue'
import AppDatePicker from '../components/form/AppDatePicker.vue'

// Agir tasarim modali yalnizca acildiginda yuklenir.
const FaturaTasarimModal = defineAsyncComponent(() => import('../components/FaturaTasarimModal.vue'))

const { t } = useI18n()
const router = useRouter()
const confirm = useConfirm()
const dovizStore = useDovizStore()
const toast = useToastBildirim()

const {
  form,
  seciliCariNesnesi,
  mevcutFatura,
  yukleniyor,
  yuklemeHatasi,
  saving,
  hata,
  kirli,
  kaydedildi,
  sonKaydedilenId,
  duzenlemeMi,
  duzenlenebilir,
  kilitNedeni,
  sayfaBasligi,
  depolar,
  depoAdi,
  depoKilitli,
  kurKilitli,
  personelSecenekleri,
  suruculer,
  projeler,
  teslimatVar,
  kaynaklar,
  kaynaklarYukleniyor,
  kaynakYukle,
  kaynaktanDoldur,
  eFatura,
  efaturaIslem,
  pdfIndir,
  onizleFatura,
  epostaGonder,
  efaturaOlustur,
  efaturaGonder,
  efaturaDurum,
  efaturaXml,
  araToplam,
  kdvToplam,
  genelToplam,
  cariOnerileri,
  cariOnerileriYukleniyor,
  cariAra,
  cariSecildi,
  kalemEkle,
  removeKalem,
  kalemGeriAl,
  sonFaturayiKopyala,
  hazirla,
  taslakKaydet,
  kaydetVeKes,
  taslagiBirak
} = useFaturaForm()

const turSecenekleri = computed(() => [
  { label: t('faturalar.satis'), value: 'SATIS' },
  { label: t('faturalar.alis'), value: 'ALIS' }
])

const teslimDurumSecenekleri = computed(() => [
  { label: t('faturalar.durumBekliyor'), value: 'BEKLIYOR' },
  { label: t('faturalar.durumYolda'), value: 'YOLDA' },
  { label: t('faturalar.durumTeslimEdildi'), value: 'TESLIM_EDILDI' }
])

// Ust baslik: duzenlemede fatura no meta satirinda zaten var; baslik sade kalir.
const ustBaslik = computed(() =>
  duzenlemeMi.value ? t('faturalar.dialogDuzenle') : sayfaBasligi.value
)

// Ust meta satiri: secili cari ve fatura no (duzenlemede) tek bakista.
const cariAdi = computed(
  () => seciliCariNesnesi.value?.ad || mevcutFatura.value?.cariHesapAd || ''
)
const durumDegeri = computed(() => mevcutFatura.value?.durum || 'TASLAK')

// C4: kaynaktan doldurma.
const kaynakDialog = ref(false)
const kaynakTuru = ref('SIPARIS')
const seciliKaynakId = ref(null)
const kaynakDolduruluyor = ref(false)

const kaynakTurleri = computed(() => [
  { label: t('faturalar.siparis'), value: 'SIPARIS' },
  { label: t('faturalar.irsaliye'), value: 'IRSALIYE' },
  { label: t('faturalar.teklif'), value: 'TEKLIF' }
])

const kaynakSecenekleri = computed(() =>
  (kaynaklar.value || []).map((k) => {
    const no = k.siparisNo || k.irsaliyeNo || k.teklifNo || `#${k.id}`
    const cari = k.cariHesapAdi || k.cariHesapAd || ''
    return { ...k, etiket: [no, cari, formatDate(k.tarih)].filter(Boolean).join(' · ') }
  })
)

const kaynakDialogAc = async () => {
  kaynakTuru.value = 'SIPARIS'
  seciliKaynakId.value = null
  kaynakDialog.value = true
  await kaynakYukle('SIPARIS')
}

const kaynakTurDegisti = async () => {
  seciliKaynakId.value = null
  await kaynakYukle(kaynakTuru.value)
}

const kaynaktanDoldurTikla = async () => {
  if (!seciliKaynakId.value) return
  kaynakDolduruluyor.value = true
  try {
    const oldu = await kaynaktanDoldur(kaynakTuru.value, seciliKaynakId.value)
    if (oldu) kaynakDialog.value = false
  } finally {
    kaynakDolduruluyor.value = false
  }
}

const kurDegeri = computed(() => {
  if (!form.value.paraBirimi || form.value.paraBirimi === 'TRY') return null
  const kur = dovizStore.getKur?.(form.value.paraBirimi) || {}
  return kur.satisFiyati || kur.satisKuru || null
})

const odemeDurumu = computed(() => mevcutFatura.value?.odemeDurumu || 'ODENMEDI')
const kalanTutar = computed(() => Number(mevcutFatura.value?.kalanTutar || 0))

// C3: kaydedilmis faturada etiket/yazdirma aksiyonlari.
const tasarimAcik = ref(false)
const etiketYukleniyor = ref(false)
const aktifFaturaId = computed(() => mevcutFatura.value?.id || sonKaydedilenId.value)

const etiketlenebilirKalemler = computed(() => {
  const harita = new Map()
  for (const k of form.value.kalemler || []) {
    if (k.stokId == null || !Number(k.adet)) continue
    harita.set(k.stokId, (harita.get(k.stokId) || 0) + Number(k.adet))
  }
  return [...harita.entries()].map(([stokId, adet]) => ({ stokId, adet }))
})

const blobIndir = (blob, ad) => {
  const url = window.URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = ad
  document.body.appendChild(a)
  a.click()
  a.remove()
  setTimeout(() => window.URL.revokeObjectURL(url), 30000)
}

const fisYazdir = () => {
  if (aktifFaturaId.value) tasarimAcik.value = true
}

const urunEtiketiYazdir = async () => {
  if (!etiketlenebilirKalemler.value.length) return
  etiketYukleniyor.value = true
  try {
    const r = await stokAPI.topluEtiket({ tip: 'BARKOD', kalemler: etiketlenebilirKalemler.value })
    blobIndir(new Blob([r.data], { type: 'application/pdf' }), `urun-etiketleri-${aktifFaturaId.value}.pdf`)
    toast.basarili(t('faturalar.etiketIndirildi'))
  } catch {
    toast.hata(t('faturalar.etiketIndirilemedi'))
  } finally {
    etiketYukleniyor.value = false
  }
}

// KESILDI revizyonda yeniden "kes" gerekmez; yalnizca TASLAK ve yeni kayitta sunulur.
const kesilebilir = computed(() => {
  if (!duzenlenebilir.value) return false
  if (!mevcutFatura.value) return true
  return mevcutFatura.value.durum === 'TASLAK'
})

// Mobil sabit bar: masaustundeki birincil aksiyonu tasir. Yeni/taslak
// faturada "Kaydet ve Kes", duzenlemede "Guncelle" (KESILDI revizyonu).
const mobilKaydetEtiketi = computed(() => {
  if (kesilebilir.value) return t('faturalar.kaydetVeKes')
  if (duzenlemeMi.value) return t('faturalar.guncelle')
  return t('faturalar.kaydetTaslak')
})
const mobilKaydet = () => {
  if (kesilebilir.value) kesOnayla()
  else taslakKaydet()
}

const durumEtiket = (durum) => {
  const map = {
    TASLAK: t('faturalar.durumTaslak'),
    TEKLIF: t('faturalar.durumTeklif'),
    KESILDI: t('faturalar.durumKesildi'),
    IPTAL: t('faturalar.durumIptal')
  }
  return map[durum] || durum || '-'
}

const durumSeverity = (durum) =>
  ({ TASLAK: 'warn', KESILDI: 'success', IPTAL: 'danger', TEKLIF: 'info' })[durum] || 'secondary'

const odemeEtiket = (durum) => {
  const map = {
    ODENDI: t('faturaDetay.odendi'),
    KISMI_ODENDI: t('faturaDetay.kismiOdedi'),
    ODENMEDI: t('faturaDetay.odenmedi')
  }
  return map[durum] || t('faturaDetay.odenmedi')
}

const listeyeDon = () => router.push({ name: 'Faturalar' })

// Acikca "Vazgec" secimi: yarim kalan taslak da temizlenir.
const vazgec = () => {
  taslagiBirak()
  listeyeDon()
}

// Klavye kisayolu odak hedefleri (F4 cari, F2/F3 kalem/barkod alani).
const cariAutoRef = ref(null)
const kalemlerRef = ref(null)

const cariOdakla = () => {
  const el =
    cariAutoRef.value?.$el?.querySelector?.('input') ||
    document.getElementById('faturaCari')
  el?.focus?.()
  el?.select?.()
}

const urunOdakla = () => {
  if (kalemlerRef.value?.barkodOdakla) {
    kalemlerRef.value.barkodOdakla()
    return
  }
  document.getElementById('hizli-barkod-input')?.focus?.()
}

const kesOnayla = () => {
  if (!confirm?.require) {
    kaydetVeKes()
    return
  }
  confirm.require({
    message: t('faturalar.kesOnayMesaj'),
    header: t('faturalar.kesOnayBaslik'),
    icon: 'pi pi-check-circle',
    acceptLabel: t('faturalar.kaydetVeKes'),
    rejectLabel: t('common.vazgec'),
    accept: () => kaydetVeKes()
  })
}

// Ctrl+Shift+Enter: yalniz "Kaydet ve Kes" aksiyonu uygun durumdayken
// (mevcut kesilebilir/duzenlenebilir kurallari) onay adimini acar.
const kisayollaKaydetVeKes = () => {
  if (!kesilebilir.value || saving.value) return
  kesOnayla()
}

onBeforeRouteLeave(() => {
  if (kaydedildi.value || !kirli.value) return true
  return window.confirm(t('faturalar.kirliMesaj'))
})

useKisayollar({
  kaydet: () => taslakKaydet(),
  iptal: () => listeyeDon(),
  cariOdak: cariOdakla,
  urunOdak: urunOdakla,
  kaydetVeKes: kisayollaKaydetVeKes
})

onMounted(hazirla)
</script>

<style scoped>
.fatura-form-sayfa {
  padding: 0;
  max-width: 100%;
}

/* ---------- Ust komut alani ---------- */
.fatura-ust-alan {
  margin-bottom: var(--space-5);
  padding: var(--space-4) var(--space-6);
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-xl);
  box-shadow: var(--shadow-surface);
}

.fatura-ust-alan :deep(.page-header) {
  margin-bottom: 0;
}

.fatura-ust-meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: var(--space-2) var(--space-6);
  margin-top: var(--space-3);
  padding-top: var(--space-3);
  border-top: 1px solid var(--border);
  color: var(--text-secondary);
  font-size: var(--font-md);
  min-width: 0;
}

.meta-oge {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  min-width: 0;
}

.meta-etiket {
  font-size: var(--font-xs);
  font-weight: 600;
  letter-spacing: 0.03em;
  text-transform: uppercase;
  color: var(--text-muted);
  white-space: nowrap;
}

.meta-deger {
  font-size: var(--font-lg);
  font-weight: 700;
  color: var(--text-primary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  max-width: 44ch;
}

.meta-deger.deger-bos {
  color: var(--text-muted);
  font-weight: 500;
}

.meta-no {
  font-family: monospace;
  letter-spacing: 0;
}

.meta-durum {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: var(--space-3);
}

/* ---------- Ana duzen: bilgi karti tam genislik + kalemler + sticky ozet ---------- */
.fatura-form-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 340px;
  gap: var(--space-5);
  align-items: start;
}

.fatura-bilgi-karti {
  grid-column: 1 / -1;
  min-width: 0;
}

.form-panel {
  min-width: 0;
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-xl);
  padding: var(--space-6);
}

.fatura-bilgi-karti {
  padding: var(--space-4) var(--space-6);
}

.fatura-bilgi-karti .form-panel-baslik {
  margin-bottom: var(--space-3);
}

.form-panel-sag {
  position: sticky;
  top: 8px;
  max-height: calc(100vh - 16px);
  overflow-y: auto;
  overscroll-behavior: contain;
  scrollbar-width: thin;
}

.form-panel-ust {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-4);
  margin-bottom: var(--space-5);
}

.form-panel-ust .form-panel-baslik {
  margin: 0;
}

.panel-sayi {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 26px;
  padding: 2px var(--space-3);
  border-radius: var(--radius-pill);
  background: var(--bg-muted);
  border: 1px solid var(--border);
  color: var(--text-secondary);
  font-size: var(--font-xs);
  font-weight: 700;
  font-variant-numeric: tabular-nums;
}

.form-panel-baslik {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  margin: 0 0 var(--space-5);
  font-size: var(--font-md);
  font-weight: 700;
  letter-spacing: 0.04em;
  text-transform: uppercase;
  color: var(--text-muted);
}

.form-panel-baslik i {
  color: var(--accent-text);
}

/* ---------- Bilgi karti: 12 / 6 / 4 kolonlu responsive grid ---------- */
.bilgi-grid {
  display: grid;
  grid-template-columns: repeat(12, minmax(0, 1fr));
  gap: var(--space-3) var(--space-5);
  align-items: start;
}

.bilgi-grid .form-alan {
  margin-bottom: 0;
  min-width: 0;
  gap: var(--space-1);
}

.etiket-satir {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  min-width: 0;
}

.bilgi-grid-ust .form-alan > .form-etiket,
.bilgi-grid-ust .etiket-satir {
  min-height: 24px;
  display: flex;
  align-items: center;
}

.bilgi-grid-ust .etiket-satir .form-etiket {
  min-width: 0;
  flex-shrink: 0;
  white-space: nowrap;
}

.fb-cari {
  grid-column: span 4;
}

.fb-tur,
.fb-tarih {
  grid-column: span 2;
}

.bilgi-para-grup {
  grid-column: span 4;
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-4) var(--space-5);
  align-items: start;
  min-width: 0;
}

.bilgi-para-grup .form-alan {
  margin-bottom: 0;
  min-width: 0;
}

/* TRY disi secilmediginde kur alani yok: tek alan grubun tamamini kaplar. */
.bilgi-para-grup .form-alan:only-child {
  grid-column: 1 / -1;
}

.fb-depo,
.fb-proje,
.fb-masraf,
.fb-aciklama {
  grid-column: span 3;
}

.fb-teslim-eden {
  grid-column: span 4;
}

.fb-teslim-durumu {
  grid-column: span 2;
}

.fb-teslim-notu {
  grid-column: span 3;
}

.fb-sofor,
.fb-beklenen {
  grid-column: span 3;
}

.fb-adres {
  grid-column: span 6;
}

.fb-teslimat-notu {
  grid-column: span 3;
}

.fb-tam {
  grid-column: span 12;
}

.form-grup-baslik {
  display: flex;
  align-items: center;
  gap: 7px;
  margin: var(--space-2) 0 var(--space-2);
  padding-top: var(--space-2);
  border-top: 1px solid var(--border);
  font-size: var(--font-xs);
  font-weight: 700;
  line-height: 1.25;
  letter-spacing: 0.04em;
  text-transform: uppercase;
  color: var(--text-muted);
}

.form-grup-baslik i {
  color: var(--accent-text);
}

.form-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  margin-bottom: var(--space-5);
  min-width: 0;
}

.form-alan:last-child {
  margin-bottom: 0;
}

.form-etiket {
  font-size: var(--font-12-5);
  font-weight: 600;
  color: var(--text-secondary);
  line-height: 1.25;
}

.zorunlu {
  color: var(--danger, var(--red-500));
}

.son-fatura-kopyala {
  flex: 0 1 auto;
  min-width: 0;
  min-height: 24px;
  height: auto;
  padding: 0 var(--space-2);
  font-size: var(--font-xs);
  line-height: 1;
  overflow: hidden;
}

.son-fatura-kopyala :deep(.p-button-label) {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.form-ipucu {
  font-size: var(--font-xs);
  color: var(--text-muted);
  line-height: 1.35;
}

.form-alt-baslik {
  display: flex;
  align-items: center;
  gap: 7px;
  margin: 0 0 var(--space-4);
  font-size: var(--font-xs);
  font-weight: 700;
  letter-spacing: 0.04em;
  text-transform: uppercase;
  color: var(--text-muted);
}

.form-alt-baslik i {
  color: var(--accent-text);
}

.form-kilit-mesaji {
  margin-top: var(--space-6);
}

.teslimat-mevcut {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: var(--space-3);
  padding: var(--space-3) var(--space-4);
  background: var(--bg-muted);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  font-size: var(--font-12-5);
  color: var(--text-secondary);
}

/* ---------- Sag panel: sticky ozet ---------- */
.form-panel-sag {
  padding: var(--space-4);
}

.form-panel-sag .form-panel-baslik {
  margin-bottom: var(--space-2);
  font-size: var(--font-xs);
  line-height: 1.25;
}

.ozet-toplam-karti {
  display: flex;
  flex-direction: column;
  padding: var(--space-3) var(--space-4);
  background: var(--bg-muted);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
}

.ozet-toplam-etiket {
  font-size: var(--font-xs);
  font-weight: 600;
  line-height: 1.25;
  letter-spacing: 0.03em;
  text-transform: uppercase;
  color: var(--text-muted);
}

.ozet-toplam-deger {
  font-size: var(--font-24);
  font-weight: 800;
  letter-spacing: -0.02em;
  line-height: 1.05;
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
  overflow-wrap: anywhere;
}

.ozet-kirilim {
  display: flex;
  flex-direction: column;
  margin-top: var(--space-1);
  padding-top: var(--space-1);
  border-top: 1px solid var(--border);
}

.ozet-satir {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-4);
  font-size: var(--font-md);
  line-height: 1.35;
  color: var(--text-secondary);
  padding: 1px 0;
}

.ozet-satir strong {
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}

.odeme-kutu {
  margin-top: var(--space-2);
  padding: var(--space-2) var(--space-3);
  background: var(--bg-muted);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  display: flex;
  flex-direction: column;
}

.odeme-badge {
  display: inline-flex;
  align-items: center;
  padding: 2px var(--space-4);
  border-radius: var(--radius-pill);
  border: 1px solid var(--border);
  background: var(--bg-secondary);
  color: var(--text-secondary);
  font-size: var(--font-xs);
  font-weight: 700;
  white-space: nowrap;
}

.odeme-badge.odendi {
  background: var(--success-soft);
  border-color: var(--success-border);
  color: var(--success-text);
}

.odeme-badge.kismi_odendi {
  background: var(--warning-soft);
  border-color: var(--warning-border);
  color: var(--warning-text);
}

.odeme-badge.odenmedi {
  background: var(--danger-soft);
  border-color: var(--danger-border);
  color: var(--danger-text);
}

.form-hata {
  margin-top: var(--space-3);
}

.form-aksiyonlar {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  margin-top: var(--space-3);
}

.form-aksiyonlar :deep(.p-button) {
  min-height: var(--dokunma-hedef);
}

.aksiyon-ikincil {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: var(--space-2);
}

.fatura-kaydet-ikincil {
  flex: 1 1 140px;
  min-width: 0;
}

.fatura-cta-birincil {
  font-weight: 700;
}

.fatura-cta-vazgec {
  flex: 0 0 auto;
  padding-left: var(--space-3);
  padding-right: var(--space-3);
}

.form-kisayol-ipucu {
  display: block;
  margin-top: 0;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.form-aksiyonlar-ek {
  margin-top: var(--space-2);
  padding-top: var(--space-2);
  border-top: 1px solid var(--border);
}

.form-aksiyonlar-ek .form-alt-baslik {
  margin-bottom: var(--space-2);
}

.ek-aksiyonlar {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-2);
}

.ek-aksiyonlar :deep(.p-button) {
  justify-content: flex-start;
  min-height: var(--dokunma-hedef);
  padding-left: var(--space-3);
  padding-right: var(--space-3);
  white-space: nowrap;
}

.ek-aksiyonlar .ek-tam,
.ek-aksiyonlar .efatura-grup {
  grid-column: 1 / -1;
}

.efatura-grup {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  margin-top: 0;
  padding-top: var(--space-2);
  border-top: 1px dashed var(--border);
}

.efatura-grup .efatura-baslik {
  margin-bottom: 0;
}

.efatura-baslik {
  margin: 0;
}

.efatura-bilgi {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  padding: var(--space-4);
  background: var(--bg-muted);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
}

.efatura-satir {
  display: flex;
  justify-content: space-between;
  gap: var(--space-3);
  font-size: var(--font-xs);
  color: var(--text-secondary);
}

.efatura-satir strong {
  color: var(--text-primary);
  text-align: right;
}

.efatura-ettn {
  font-family: monospace;
  font-size: var(--font-xs);
  word-break: break-all;
}

.efatura-butonlar {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
  margin-top: var(--space-1);
}

.form-yukleniyor {
  padding: var(--space-3) 0;
}

.fatura-form-mobil-bar {
  display: none;
}

/* 901-1100px (tek kolon, orta genislik): tarih ve teslim eden alanlari
   kirpilmasin diye ust satir yeniden dengelenir. */
@media (min-width: 901px) and (max-width: 1100px) {
  .fb-cari {
    grid-column: span 6;
  }
  .fb-tur,
  .fb-tarih {
    grid-column: span 3;
  }
  .bilgi-para-grup {
    grid-column: span 6;
  }
  .fb-teslim-eden {
    grid-column: span 6;
  }
  .fb-teslim-durumu,
  .fb-teslim-notu {
    grid-column: span 3;
  }
  .fb-sofor,
  .fb-beklenen {
    grid-column: span 3;
  }
  .fb-adres {
    grid-column: span 6;
  }
  .fb-teslimat-notu {
    grid-column: span 12;
  }
}

/* 900px altinda bilgi karti 6 kolonlu grid; alanlar yarim/tam satir. */
@media (max-width: 900px) {
  .bilgi-grid {
    grid-template-columns: repeat(6, minmax(0, 1fr));
  }
  .fb-cari,
  .bilgi-para-grup,
  .fb-tam {
    grid-column: span 6;
  }
  .fb-tur,
  .fb-tarih,
  .fb-depo,
  .fb-proje,
  .fb-masraf,
  .fb-aciklama,
  .fb-teslim-eden,
  .fb-teslim-durumu,
  .fb-teslim-notu,
  .fb-sofor,
  .fb-beklenen,
  .fb-adres,
  .fb-teslimat-notu {
    grid-column: span 3;
  }
}

@media (max-width: 1279px) {
  .fatura-form-grid {
    grid-template-columns: minmax(0, 1fr) 320px;
    gap: var(--space-5);
  }
}

/* 1024px ve alti: tek kolon akis (bilgi -> kalemler -> ozet). */
@media (max-width: 1024px) {
  .fatura-form-grid {
    grid-template-columns: minmax(0, 1fr);
    gap: var(--space-4);
  }
  .form-panel-sag {
    position: static;
    max-height: none;
    overflow: visible;
  }
  .bilgi-para-grup {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 767px) {
  .fatura-form-grid {
    grid-template-columns: minmax(0, 1fr);
  }
  .bilgi-grid {
    grid-template-columns: repeat(4, minmax(0, 1fr));
  }
  .bilgi-grid > .form-alan,
  .bilgi-grid > .bilgi-para-grup {
    grid-column: 1 / -1;
  }
  .bilgi-para-grup {
    grid-template-columns: minmax(0, 1fr);
  }
  .form-panel {
    padding: var(--space-5);
  }
  .fatura-ust-alan {
    padding: var(--space-5);
  }
  .meta-durum {
    margin-left: 0;
  }
  .meta-deger {
    max-width: 100%;
  }
  .fatura-form-sayfa {
    padding-bottom: 132px;
  }
  .fatura-form-mobil-bar {
    position: fixed;
    left: 0;
    right: 0;
    bottom: calc(56px + env(safe-area-inset-bottom));
    z-index: 800;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: var(--space-5);
    padding: var(--space-4) 14px;
    background: var(--bg-card);
    border-top: 1px solid var(--border);
    box-shadow: 0 -4px 16px color-mix(in srgb, var(--black) 25%, transparent);
  }
  .mobil-ozet {
    display: flex;
    flex-direction: column;
    min-width: 0;
  }
  .mobil-ozet span {
    font-size: var(--font-xs);
    color: var(--text-muted);
  }
  .mobil-ozet strong {
    font-size: var(--font-15);
    font-weight: 800;
    white-space: nowrap;
    font-variant-numeric: tabular-nums;
  }
}
</style>
