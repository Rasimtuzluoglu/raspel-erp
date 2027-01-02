<template>
  <div class="resmi-ik-sayfasi">
    <PageHeader
      :title="t('resmiIk.baslik')"
      :subtitle="t('resmiIk.aciklama')"
      icon="pi pi-file-check"
    >
      <template #actions>
        <Button
          icon="pi pi-refresh"
          :label="t('common.refresh')"
          class="p-button-outlined"
          :loading="yukleniyor"
          data-test="resmi-ik-yenile"
          @click="tumunuYenile"
        />
      </template>
    </PageHeader>

    <div
      class="ri-bilgi"
      role="note"
    >
      <i
        class="pi pi-info-circle"
        aria-hidden="true"
      />
      <span>{{ t('resmiIk.manuelBilgi') }}</span>
    </div>

    <div class="kpi-satiri ri-kpi">
      <KpiKart
        :baslik="t('resmiIk.kpiTaslak')"
        :deger="ozet.taslak ?? 0"
        ikon="pi pi-file-edit"
        ton="uyari"
        :para-birimi="false"
      />
      <KpiKart
        :baslik="t('resmiIk.kpiHazir')"
        :deger="ozet.hazir ?? 0"
        ikon="pi pi-check"
        ton="bilgi"
        :para-birimi="false"
      />
      <KpiKart
        :baslik="t('resmiIk.kpiGonderilen')"
        :deger="ozet.gonderilen ?? 0"
        ikon="pi pi-send"
        ton="vurgu"
        :para-birimi="false"
      />
      <KpiKart
        :baslik="t('resmiIk.kpiOnaylanan')"
        :deger="ozet.onaylanan ?? 0"
        ikon="pi pi-verified"
        ton="basari"
        :para-birimi="false"
      />
      <KpiKart
        :baslik="t('resmiIk.kpiReddedilen')"
        :deger="(ozet.reddedilen ?? 0) + (ozet.iptal ?? 0)"
        ikon="pi pi-times-circle"
        ton="tehlike"
        :para-birimi="false"
      />
    </div>

    <div class="ri-sekmeler">
      <AppSegment
        v-model="aktifSekme"
        :options="sekmeSecenekleri"
        :aria-etiketi="t('resmiIk.baslik')"
        @change="sekmeDegisti"
      />
    </div>

    <!-- BİLDİRİMLER / İŞKUR -->
    <section
      v-if="aktifSekme === 'bildirimler' || aktifSekme === 'iskur'"
      class="ri-kart"
      :aria-label="aktifSekme === 'iskur' ? t('resmiIk.sekmeIskur') : t('resmiIk.sekmeBildirimler')"
    >
      <p
        v-if="aktifSekme === 'iskur'"
        class="ri-aciklama"
      >
        {{ t('resmiIk.iskurAciklama') }}
      </p>

      <div class="ri-arac">
        <span class="arac-arama ri-arama">
          <i
            class="pi pi-search"
            aria-hidden="true"
          />
          <InputText
            v-model="filtre.q"
            :placeholder="t('resmiIk.aramaPlaceholder')"
            :aria-label="t('resmiIk.aramaEtiketi')"
            class="arama-input"
            data-test="resmi-ik-arama"
            @input="aramaGirdi"
          />
        </span>
        <AppSelect
          v-if="aktifSekme === 'bildirimler'"
          v-model="filtre.tur"
          :options="turFiltreSecenekleri"
          :placeholder="t('resmiIk.filtreTur')"
          :aria-label="t('resmiIk.filtreTur')"
          show-clear
          class="ri-filtre"
          @change="filtreDegisti"
        />
        <AppSelect
          v-model="filtre.durum"
          :options="durumFiltreSecenekleri"
          :placeholder="t('resmiIk.filtreDurum')"
          :aria-label="t('resmiIk.filtreDurum')"
          show-clear
          class="ri-filtre"
          @change="filtreDegisti"
        />
        <AppSelect
          v-model="filtre.donem"
          :options="donemSecenekleri"
          :placeholder="t('resmiIk.filtreDonem')"
          :aria-label="t('resmiIk.filtreDonem')"
          show-clear
          class="ri-filtre"
          @change="filtreDegisti"
        />
        <Button
          v-if="filtreVar"
          :label="t('resmiIk.filtreTemizle')"
          icon="pi pi-filter-slash"
          severity="secondary"
          text
          size="small"
          @click="filtreTemizle"
        />
        <span class="ri-arac-bosluk" />
        <Button
          v-if="aktifSekme === 'bildirimler'"
          :label="t('resmiIk.taslakTamamla')"
          icon="pi pi-magic-wand"
          severity="secondary"
          outlined
          size="small"
          :loading="taslakTamamlaniyor"
          data-test="resmi-ik-taslak-tamamla"
          @click="taslaklariTamamla"
        />
        <Button
          :label="aktifSekme === 'iskur' ? t('resmiIk.yeniIskur') : t('resmiIk.yeniBildirim')"
          icon="pi pi-plus"
          size="small"
          data-test="resmi-ik-yeni"
          @click="yeniBildirimAc"
        />
      </div>

      <div class="ri-tablo-kaydir">
        <table class="ri-tablo">
          <thead>
            <tr>
              <th scope="col">
                {{ t('resmiIk.tabloTur') }}
              </th>
              <th scope="col">
                {{ t('resmiIk.tabloPersonel') }}
              </th>
              <th scope="col">
                {{ t('resmiIk.tabloDonem') }}
              </th>
              <th scope="col">
                {{ t('resmiIk.tabloIslemTarihi') }}
              </th>
              <th scope="col">
                {{ t('resmiIk.tabloPrimKazanc') }}
              </th>
              <th scope="col">
                {{ t('resmiIk.tabloDurum') }}
              </th>
              <th scope="col">
                {{ t('resmiIk.tabloBelge') }}
              </th>
              <th scope="col">
                {{ t('resmiIk.tabloAksiyon') }}
              </th>
            </tr>
          </thead>
          <tbody>
            <tr v-if="yukleniyor && !bildirimler.length">
              <td
                colspan="8"
                class="ri-tablo-bos"
              >
                <i
                  class="pi pi-spin pi-spinner"
                  aria-hidden="true"
                />
                {{ t('resmiIk.yukleniyor') }}
              </td>
            </tr>
            <tr v-else-if="!bildirimler.length">
              <td
                colspan="8"
                class="ri-tablo-bos"
              >
                {{ aktifSekme === 'iskur' ? t('resmiIk.iskurBos') : (filtreVar ? t('resmiIk.filtreBos') : t('resmiIk.listeBos')) }}
              </td>
            </tr>
            <tr
              v-for="b in bildirimler"
              v-else
              :key="b.id"
              :data-test="`resmi-ik-satir-${b.id}`"
            >
              <td>
                <span class="ri-tur-hucre">
                  <strong>{{ turEtiket(b.tur) }}</strong>
                  <small v-if="altTurEtiket(b.altTur)">{{ altTurEtiket(b.altTur) }}</small>
                </span>
              </td>
              <td>
                <span class="ri-tur-hucre">
                  <span>{{ b.personelAdSoyad || '-' }}</span>
                  <small v-if="b.personelTcKimlik">{{ b.personelTcKimlik }}</small>
                </span>
              </td>
              <td>{{ b.donem || '-' }}</td>
              <td>{{ formatDate(b.islemTarihi) || '-' }}</td>
              <td>
                <span
                  v-if="b.primGunSayisi != null || b.kazanc != null"
                  class="ri-tur-hucre"
                >
                  <span v-if="b.primGunSayisi != null">{{ b.primGunSayisi }} {{ t('resmiIk.gunKisa') }}</span>
                  <small v-if="b.kazanc != null">{{ formatCurrency(b.kazanc) }}</small>
                </span>
                <span v-else>-</span>
              </td>
              <td>
                <span
                  class="ri-rozet"
                  :class="durumSinifi(b.durum)"
                >{{ durumEtiket(b.durum) }}</span>
              </td>
              <td>
                <span
                  class="ri-belge-durum"
                  :class="{ 'ri-belge-durum--var': b.dosyaVar }"
                >
                  <i
                    class="pi"
                    :class="b.dosyaVar ? 'pi-paperclip' : 'pi-minus'"
                    aria-hidden="true"
                  />
                  {{ b.dosyaVar ? t('resmiIk.dosyaVar') : t('resmiIk.dosyaYok') }}
                </span>
              </td>
              <td>
                <div class="ri-aksiyonlar">
                  <Button
                    v-if="b.durum === 'TASLAK' || b.durum === 'HAZIR'"
                    icon="pi pi-pencil"
                    severity="secondary"
                    text
                    rounded
                    size="small"
                    :aria-label="t('resmiIk.aksiyonDuzenle')"
                    :title="t('resmiIk.aksiyonDuzenle')"
                    :data-test="`resmi-ik-duzenle-${b.id}`"
                    @click="duzenleAc(b)"
                  />
                  <Button
                    icon="pi pi-check-circle"
                    severity="secondary"
                    text
                    rounded
                    size="small"
                    :aria-label="t('resmiIk.aksiyonDurum')"
                    :title="t('resmiIk.aksiyonDurum')"
                    :data-test="`resmi-ik-durum-${b.id}`"
                    @click="durumAc(b)"
                  />
                  <Button
                    icon="pi pi-paperclip"
                    severity="secondary"
                    text
                    rounded
                    size="small"
                    :aria-label="t('resmiIk.aksiyonDosya')"
                    :title="t('resmiIk.aksiyonDosya')"
                    :data-test="`resmi-ik-dosya-${b.id}`"
                    @click="dosyaAc(b)"
                  />
                  <Button
                    icon="pi pi-print"
                    severity="secondary"
                    text
                    rounded
                    size="small"
                    :aria-label="t('resmiIk.aksiyonYazdir')"
                    :title="t('resmiIk.aksiyonYazdir')"
                    :data-test="`resmi-ik-yazdir-${b.id}`"
                    @click="yazdirAc(b)"
                  />
                  <Button
                    v-if="b.durum === 'TASLAK'"
                    icon="pi pi-trash"
                    severity="danger"
                    text
                    rounded
                    size="small"
                    :aria-label="t('resmiIk.aksiyonSil')"
                    :title="t('resmiIk.aksiyonSil')"
                    :data-test="`resmi-ik-sil-${b.id}`"
                    @click="silAc(b)"
                  />
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>

    <!-- AYLIK E-BİLDİRGE -->
    <section
      v-if="aktifSekme === 'ebildirge'"
      class="ri-kart"
      :aria-label="t('resmiIk.sekmeEbildirge')"
    >
      <div class="ri-arac">
        <div class="ri-alan">
          <label for="ri-eb-donem">{{ t('resmiIk.ebildirgeDonem') }}</label>
          <AppSelect
            id="ri-eb-donem"
            v-model="ebildirgeDonem"
            :options="donemSecenekleri"
            :aria-label="t('resmiIk.ebildirgeDonem')"
            class="ri-filtre"
            @change="ebildirgeYenile"
          />
        </div>
        <div class="ri-alan">
          <label for="ri-eb-alt">{{ t('resmiIk.ebildirgeAltTur') }}</label>
          <AppSelect
            id="ri-eb-alt"
            v-model="ebildirgeAltTur"
            :options="ebildirgeAltTurSecenekleri"
            :aria-label="t('resmiIk.ebildirgeAltTur')"
            class="ri-filtre"
            @change="ebildirgeYenile"
          />
        </div>
        <Button
          :label="t('resmiIk.ebildirgeOnizleme')"
          icon="pi pi-search"
          severity="secondary"
          outlined
          size="small"
          :loading="ebildirgeYukleniyor"
          data-test="resmi-ik-eb-onizleme"
          @click="loadMutabakat"
        />
        <Button
          :label="t('resmiIk.ebildirgeOlustur')"
          icon="pi pi-plus-circle"
          size="small"
          :loading="ebildirgeOlusturuluyor"
          data-test="resmi-ik-eb-olustur"
          @click="ebildirgeTaslakOlustur"
        />
        <span class="ri-arac-bosluk" />
        <Button
          :label="t('resmiIk.ebildirgeCsv')"
          icon="pi pi-file"
          severity="secondary"
          size="small"
          :loading="disaAktarim === 'csv'"
          data-test="resmi-ik-eb-csv"
          @click="ebildirgeIndir('csv')"
        />
        <Button
          :label="t('resmiIk.ebildirgeExcel')"
          icon="pi pi-file-excel"
          severity="secondary"
          size="small"
          :loading="disaAktarim === 'xlsx'"
          data-test="resmi-ik-eb-excel"
          @click="ebildirgeIndir('xlsx')"
        />
      </div>

      <div
        v-if="mutabakat"
        class="ri-eb-ozet"
      >
        <span class="ri-eb-pill">
          {{ t('resmiIk.ebildirgeOzetPersonel') }}: <strong>{{ mutabakat.personelSayisi ?? 0 }}</strong>
        </span>
        <span class="ri-eb-pill ri-eb-pill--uyari">
          {{ t('resmiIk.ebildirgeOzetTaslak') }}: <strong>{{ mutabakat.taslakSayisi ?? 0 }}</strong>
        </span>
        <span class="ri-eb-pill ri-eb-pill--basari">
          {{ t('resmiIk.ebildirgeOzetGonderilen') }}: <strong>{{ mutabakat.gonderilenSayisi ?? 0 }}</strong>
        </span>
        <span class="ri-eb-pill ri-eb-pill--tehlike">
          {{ t('resmiIk.ebildirgeOzetEksik') }}: <strong>{{ mutabakat.eksikSayisi ?? 0 }}</strong>
        </span>
      </div>

      <div class="ri-tablo-kaydir">
        <table class="ri-tablo">
          <thead>
            <tr>
              <th scope="col">
                {{ t('resmiIk.ebildirgeTabloPersonel') }}
              </th>
              <th scope="col">
                {{ t('resmiIk.ebildirgeTabloTc') }}
              </th>
              <th scope="col">
                {{ t('resmiIk.ebildirgeTabloMeslek') }}
              </th>
              <th scope="col">
                {{ t('resmiIk.ebildirgeTabloPrim') }}
              </th>
              <th scope="col">
                {{ t('resmiIk.ebildirgeTabloKazanc') }}
              </th>
              <th scope="col">
                {{ t('resmiIk.ebildirgeTabloDurum') }}
              </th>
              <th scope="col">
                {{ t('resmiIk.ebildirgeTabloGonderim') }}
              </th>
            </tr>
          </thead>
          <tbody>
            <tr v-if="ebildirgeYukleniyor && !mutabakat">
              <td
                colspan="7"
                class="ri-tablo-bos"
              >
                <i
                  class="pi pi-spin pi-spinner"
                  aria-hidden="true"
                />
                {{ t('resmiIk.yukleniyor') }}
              </td>
            </tr>
            <tr v-else-if="mutabakat && !mutabakat.satirlar?.length">
              <td
                colspan="7"
                class="ri-tablo-bos"
              >
                {{ t('resmiIk.ebildirgeBos') }}
              </td>
            </tr>
            <tr v-else-if="!mutabakat">
              <td
                colspan="7"
                class="ri-tablo-bos"
              >
                {{ t('resmiIk.ebildirgeIpucu') }}
              </td>
            </tr>
            <tr
              v-for="s in (mutabakat?.satirlar || [])"
              v-else
              :key="s.personelId"
            >
              <td>{{ s.adSoyad }}</td>
              <td>{{ s.tcKimlik || '-' }}</td>
              <td>{{ s.meslekKodu || '-' }}</td>
              <td>{{ s.primGunSayisi ?? '-' }}</td>
              <td>{{ s.kazanc != null ? formatCurrency(s.kazanc) : '-' }}</td>
              <td>
                <span
                  v-if="s.durum"
                  class="ri-rozet"
                  :class="durumSinifi(s.durum)"
                >{{ durumEtiket(s.durum) }}</span>
                <span
                  v-else
                  class="ri-rozet ri-rozet--eksik"
                >{{ t('resmiIk.ebildirgeDurumYok') }}</span>
              </td>
              <td>{{ s.gonderimTarihi ? formatDateTime(s.gonderimTarihi) : '-' }}</td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>

    <!-- AYARLAR -->
    <section
      v-if="aktifSekme === 'ayarlar'"
      class="ri-kart"
      :aria-label="t('resmiIk.sekmeAyarlar')"
    >
      <h2 class="ri-kart-baslik">
        {{ t('resmiIk.ayarBaslik') }}
      </h2>
      <div class="ri-ayar-form">
        <div class="field">
          <label for="ri-ayar-sicil">{{ t('resmiIk.ayarSicil') }}</label>
          <InputText
            id="ri-ayar-sicil"
            v-model="ayar.isyeriSicilNo"
            class="w-full"
            maxlength="50"
            data-test="resmi-ik-ayar-sicil"
          />
        </div>
        <div class="field">
          <label for="ri-ayar-isyeri">{{ t('resmiIk.ayarIsyeriAdi') }}</label>
          <InputText
            id="ri-ayar-isyeri"
            v-model="ayar.isyeriAdi"
            class="w-full"
            maxlength="200"
            data-test="resmi-ik-ayar-isyeri"
          />
        </div>
        <div class="field">
          <label for="ri-ayar-isveren">{{ t('resmiIk.ayarIsverenUnvan') }}</label>
          <InputText
            id="ri-ayar-isveren"
            v-model="ayar.isverenUnvan"
            class="w-full"
            maxlength="255"
            data-test="resmi-ik-ayar-isveren"
          />
        </div>
        <div class="ri-ayar-aksiyon">
          <Button
            :label="t('resmiIk.ayarKaydet')"
            icon="pi pi-check"
            :loading="ayarKaydediliyor"
            data-test="resmi-ik-ayar-kaydet"
            @click="ayarKaydet"
          />
        </div>
      </div>
    </section>

    <!-- BİLDİRİM FORMU -->
    <AppDialog
      v-model:visible="bildirimDialog"
      :header="duzenlemeId ? t('resmiIk.formDuzenleBaslik') : t('resmiIk.formYeniBaslik')"
      modal
      size="md"
    >
      <div class="form-grid">
        <div class="field-row">
          <div class="field">
            <label for="ri-form-tur">{{ t('resmiIk.alanTur') }}</label>
            <AppSelect
              id="ri-form-tur"
              v-model="form.tur"
              :options="turFormSecenekleri"
              :placeholder="t('common.select')"
              :aria-label="t('resmiIk.alanTur')"
              class="w-full"
              @change="turDegisti"
            />
          </div>
          <div class="field">
            <label for="ri-form-personel">{{ t('resmiIk.alanPersonel') }}</label>
            <AppSelect
              id="ri-form-personel"
              v-model="form.personelId"
              :options="personelSecenekleri"
              :placeholder="t('resmiIk.alanPersonelPlaceholder')"
              :aria-label="t('resmiIk.alanPersonel')"
              filter
              class="w-full"
            />
          </div>
        </div>
        <div
          v-if="altTurGoster"
          class="field"
        >
          <label for="ri-form-alttur">{{ t('resmiIk.alanAltTur') }}</label>
          <AppSelect
            id="ri-form-alttur"
            v-model="form.altTur"
            :options="formAltTurSecenekleri"
            :placeholder="t('resmiIk.alanAltTurPlaceholder')"
            :aria-label="t('resmiIk.alanAltTur')"
            class="w-full"
          />
        </div>
        <div class="field-row">
          <div
            v-if="form.tur === 'AYLIK_EBILDIRGE'"
            class="field"
          >
            <label for="ri-form-donem">{{ t('resmiIk.alanDonem') }}</label>
            <AppSelect
              id="ri-form-donem"
              v-model="form.donem"
              :options="donemSecenekleri"
              :placeholder="t('resmiIk.alanDonem')"
              :aria-label="t('resmiIk.alanDonem')"
              class="w-full"
              @change="donemSecildi"
            />
          </div>
          <div
            v-if="form.tur !== 'AYLIK_EBILDIRGE'"
            class="field"
          >
            <label for="ri-form-tarih">{{ t('resmiIk.alanIslemTarihi') }}</label>
            <AppDatePicker
              id="ri-form-tarih"
              v-model="form.islemTarihi"
              mode="date"
              :aria-label="t('resmiIk.alanIslemTarihi')"
              class="w-full"
            />
          </div>
          <div
            v-if="form.tur === 'ISCIKIS'"
            class="field"
          >
            <label for="ri-form-cikis-kodu">{{ t('resmiIk.alanCikisKodu') }}</label>
            <InputText
              id="ri-form-cikis-kodu"
              v-model="form.cikisKodu"
              class="w-full"
              maxlength="10"
              :placeholder="t('resmiIk.alanCikisKoduIpucu')"
            />
          </div>
        </div>
        <div
          v-if="form.tur === 'AYLIK_EBILDIRGE'"
          class="field-row"
        >
          <div class="field">
            <label for="ri-form-prim">{{ t('resmiIk.alanPrimGun') }}</label>
            <InputNumber
              v-model="form.primGunSayisi"
              input-id="ri-form-prim"
              :min="0"
              :max="31"
              :use-grouping="false"
              class="w-full"
            />
          </div>
          <div class="field">
            <label for="ri-form-kazanc">{{ t('resmiIk.alanKazanc') }}</label>
            <InputNumber
              v-model="form.kazanc"
              input-id="ri-form-kazanc"
              mode="currency"
              currency="TRY"
              :min="0"
              class="w-full"
            />
          </div>
        </div>
        <div class="field">
          <label for="ri-form-notlar">{{ t('resmiIk.alanNotlar') }}</label>
          <Textarea
            id="ri-form-notlar"
            v-model="form.notlar"
            rows="3"
            class="w-full"
            maxlength="4000"
          />
        </div>
      </div>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          @click="bildirimDialog = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="formKaydediliyor"
          data-test="resmi-ik-form-kaydet"
          @click="formKaydet"
        />
      </template>
    </AppDialog>

    <!-- DURUM GÜNCELLE -->
    <AppDialog
      v-model:visible="durumDialog"
      :header="t('resmiIk.durumDialogBaslik')"
      modal
      size="sm"
    >
      <div class="form-grid">
        <div class="field">
          <label for="ri-durum-yeni">{{ t('resmiIk.alanYeniDurum') }}</label>
          <AppSelect
            id="ri-durum-yeni"
            v-model="durumForm.durum"
            :options="durumFormSecenekleri"
            :aria-label="t('resmiIk.alanYeniDurum')"
            class="w-full"
          />
        </div>
        <div class="field-row">
          <div class="field">
            <label for="ri-durum-ref">{{ t('resmiIk.alanReferansNo') }}</label>
            <InputText
              id="ri-durum-ref"
              v-model="durumForm.referansNo"
              class="w-full"
              maxlength="100"
            />
          </div>
          <div class="field">
            <label for="ri-durum-tarih">{{ t('resmiIk.alanGonderimTarihi') }}</label>
            <AppDatePicker
              id="ri-durum-tarih"
              v-model="durumForm.gonderimTarihi"
              mode="datetime"
              :aria-label="t('resmiIk.alanGonderimTarihi')"
              class="w-full"
            />
          </div>
        </div>
        <div class="field">
          <label for="ri-durum-not">{{ t('resmiIk.alanDurumNotu') }}</label>
          <Textarea
            id="ri-durum-not"
            v-model="durumForm.notlar"
            rows="2"
            class="w-full"
            maxlength="4000"
          />
        </div>
      </div>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          @click="durumDialog = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="durumKaydediliyor"
          data-test="resmi-ik-durum-kaydet"
          @click="durumKaydet"
        />
      </template>
    </AppDialog>

    <!-- BELGE / MAKBUZ -->
    <AppDialog
      v-model:visible="dosyaDialog"
      :header="t('resmiIk.dosyaDialogBaslik')"
      modal
      size="sm"
    >
      <div class="ri-dosya-icerik">
        <p v-if="dosyaHedef?.dosyaVar && dosyaHedef?.dosyaAdi">
          {{ t('resmiIk.dosyaMevcut', { ad: dosyaHedef.dosyaAdi }) }}
        </p>
        <p v-else>
          {{ t('resmiIk.dosyaYok') }}
        </p>
        <div class="field">
          <label for="ri-dosya-sec">{{ t('resmiIk.dosyaSecEtiket') }}</label>
          <input
            id="ri-dosya-sec"
            type="file"
            class="ri-dosya-input"
            accept=".pdf,.jpg,.jpeg,.png,.xls,.xlsx,.doc,.docx,.zip"
            @change="dosyaSecildi"
          >
        </div>
        <div class="ri-dosya-aksiyon">
          <Button
            v-if="dosyaHedef?.dosyaVar"
            :label="t('resmiIk.dosyaIndir')"
            icon="pi pi-download"
            severity="secondary"
            outlined
            size="small"
            @click="dosyaIndir(dosyaHedef)"
          />
          <Button
            :label="t('resmiIk.dosyaYukleButon')"
            icon="pi pi-upload"
            size="small"
            :disabled="!dosyaSecili"
            :loading="dosyaYukleniyor"
            data-test="resmi-ik-dosya-gonder"
            @click="dosyaGonder"
          />
        </div>
      </div>
      <template #footer>
        <Button
          :label="t('common.close')"
          icon="pi pi-times"
          class="p-button-text"
          @click="dosyaDialog = false"
        />
      </template>
    </AppDialog>

    <!-- YAZDIRMA ÖNİZLEMESİ -->
    <AppDialog
      v-model:visible="yazdirDialog"
      :header="t('resmiIk.yazdirBaslik')"
      modal
      size="md"
      class="ri-yazdir-dialog"
    >
      <div
        v-if="yazdirHedef"
        class="ri-yazdir-alani"
      >
        <h2 class="ri-yazdir-baslik">
          {{ t('resmiIk.baslik') }}
        </h2>
        <dl class="ri-yazdir-liste">
          <div v-if="ayar.isyeriAdi || ayar.isverenUnvan">
            <dt>{{ t('resmiIk.yazdirIsyeri') }}</dt>
            <dd>{{ ayar.isyeriAdi || ayar.isverenUnvan }}</dd>
          </div>
          <div v-if="ayar.isverenUnvan">
            <dt>{{ t('resmiIk.yazdirIsveren') }}</dt>
            <dd>{{ ayar.isverenUnvan }}</dd>
          </div>
          <div v-if="ayar.isyeriSicilNo">
            <dt>{{ t('resmiIk.yazdirSicil') }}</dt>
            <dd>{{ ayar.isyeriSicilNo }}</dd>
          </div>
          <div>
            <dt>{{ t('resmiIk.yazdirPersonel') }}</dt>
            <dd>{{ yazdirHedef.personelAdSoyad || '-' }}</dd>
          </div>
          <div v-if="yazdirHedef.personelTcKimlik">
            <dt>{{ t('resmiIk.yazdirTc') }}</dt>
            <dd>{{ yazdirHedef.personelTcKimlik }}</dd>
          </div>
          <div v-if="yazdirHedef.meslekKodu">
            <dt>{{ t('resmiIk.yazdirMeslek') }}</dt>
            <dd>{{ yazdirHedef.meslekKodu }}</dd>
          </div>
          <div>
            <dt>{{ t('resmiIk.yazdirTur') }}</dt>
            <dd>
              {{ turEtiket(yazdirHedef.tur) }}<span v-if="altTurEtiket(yazdirHedef.altTur)"> / {{ altTurEtiket(yazdirHedef.altTur) }}</span>
            </dd>
          </div>
          <div v-if="yazdirHedef.donem">
            <dt>{{ t('resmiIk.yazdirDonem') }}</dt>
            <dd>{{ yazdirHedef.donem }}</dd>
          </div>
          <div v-if="yazdirHedef.islemTarihi">
            <dt>{{ t('resmiIk.yazdirIslem') }}</dt>
            <dd>{{ formatDate(yazdirHedef.islemTarihi) }}</dd>
          </div>
          <div v-if="yazdirHedef.primGunSayisi != null">
            <dt>{{ t('resmiIk.yazdirPrim') }}</dt>
            <dd>{{ yazdirHedef.primGunSayisi }}</dd>
          </div>
          <div v-if="yazdirHedef.kazanc != null">
            <dt>{{ t('resmiIk.yazdirKazanc') }}</dt>
            <dd>{{ formatCurrency(yazdirHedef.kazanc) }}</dd>
          </div>
          <div>
            <dt>{{ t('resmiIk.yazdirDurum') }}</dt>
            <dd>{{ durumEtiket(yazdirHedef.durum) }}</dd>
          </div>
          <div v-if="yazdirHedef.referansNo">
            <dt>{{ t('resmiIk.yazdirReferans') }}</dt>
            <dd>{{ yazdirHedef.referansNo }}</dd>
          </div>
          <div v-if="yazdirHedef.gonderimTarihi">
            <dt>{{ t('resmiIk.yazdirGonderim') }}</dt>
            <dd>{{ formatDateTime(yazdirHedef.gonderimTarihi) }}</dd>
          </div>
          <div v-if="yazdirHedef.notlar">
            <dt>{{ t('resmiIk.yazdirNot') }}</dt>
            <dd>{{ yazdirHedef.notlar }}</dd>
          </div>
          <div>
            <dt>{{ t('resmiIk.yazdirTarih') }}</dt>
            <dd>{{ formatDate(yeniTarih) }}</dd>
          </div>
        </dl>
      </div>
      <template #footer>
        <Button
          :label="t('common.close')"
          icon="pi pi-times"
          class="p-button-text"
          @click="yazdirDialog = false"
        />
        <Button
          :label="t('resmiIk.yazdirButon')"
          icon="pi pi-print"
          data-test="resmi-ik-yazdir-buton"
          @click="yazdirCalistir"
        />
      </template>
    </AppDialog>

    <!-- SİLME ONAYI -->
    <AppDialog
      v-model:visible="silDialog"
      :header="t('resmiIk.silBaslik')"
      modal
      size="xs"
    >
      <p>{{ t('resmiIk.silMesaj') }}</p>
      <template #footer>
        <Button
          :label="t('resmiIk.ortakVazgec')"
          icon="pi pi-times"
          class="p-button-text"
          @click="silDialog = false"
        />
        <Button
          :label="t('resmiIk.ortakEvet')"
          icon="pi pi-trash"
          severity="danger"
          :loading="silYukleniyor"
          data-test="resmi-ik-sil-onay"
          @click="silOnayla"
        />
      </template>
    </AppDialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { resmiIkAPI, personelAPI } from '../api/index.js'
import { unwrapList } from '../api/utils/unwrap.js'
import { formatCurrency, formatDate, formatDateTime, getLocalDateString } from '../utils/format.js'
import PageHeader from '../components/PageHeader.vue'
import KpiKart from '../components/KpiKart.vue'
import AppSegment from '../components/AppSegment.vue'
import AppDialog from '../components/AppDialog.vue'
import AppSelect from '../components/form/AppSelect.vue'
import AppDatePicker from '../components/form/AppDatePicker.vue'
import { useRoute } from 'vue-router'

const { t } = useI18n()
const route = useRoute()
const toastBildirim = useToastBildirim()

// ------------------------------------------------------------------ Sekmeler
const GECERLI_SEKMELER = ['bildirimler', 'ebildirge', 'iskur', 'ayarlar']
const aktifSekme = ref(
  GECERLI_SEKMELER.includes(String(route?.query?.sekme || '')) ? String(route.query.sekme) : 'bildirimler'
)

const sekmeSecenekleri = computed(() => [
  { value: 'bildirimler', label: t('resmiIk.sekmeBildirimler'), icon: 'pi pi-list' },
  { value: 'ebildirge', label: t('resmiIk.sekmeEbildirge'), icon: 'pi pi-file' },
  { value: 'iskur', label: t('resmiIk.sekmeIskur'), icon: 'pi pi-briefcase' },
  { value: 'ayarlar', label: t('resmiIk.sekmeAyarlar'), icon: 'pi pi-cog' }
])

// ------------------------------------------------------------------ Veri
const yukleniyor = ref(false)
const ozet = ref({})
const bildirimler = ref([])
const personeller = ref([])
const filtre = ref({ q: '', tur: null, durum: null, donem: null })
const taslakTamamlaniyor = ref(false)

const filtreVar = computed(
  () => !!filtre.value.q.trim() || !!filtre.value.tur || !!filtre.value.durum || !!filtre.value.donem
)

// ------------------------------------------------------------------ Seçenekler
const TUR_ANAHTARLARI = {
  ISEGIRIS: 'resmiIk.turISEGIRIS',
  ISCIKIS: 'resmiIk.turISCIKIS',
  AYLIK_EBILDIRGE: 'resmiIk.turAYLIK_EBILDIRGE',
  ISKUR: 'resmiIk.turISKUR'
}
const ALT_TUR_ANAHTARLARI = {
  ASIL: 'resmiIk.altASIL',
  EK: 'resmiIk.altEK',
  ISBAS_EGITIM: 'resmiIk.altISBAS_EGITIM',
  KURSIYER: 'resmiIk.altKURSIYER',
  TESVIK: 'resmiIk.altTESVIK',
  DIGER: 'resmiIk.altDIGER'
}
const DURUM_ANAHTARLARI = {
  TASLAK: 'resmiIk.durumTASLAK',
  HAZIR: 'resmiIk.durumHAZIR',
  E_DEVLETTE_GONDERILDI: 'resmiIk.durumE_DEVLETTE_GONDERILDI',
  ONAYLANDI: 'resmiIk.durumONAYLANDI',
  REDDEDILDI: 'resmiIk.durumREDDEDILDI',
  IPTAL: 'resmiIk.durumIPTAL'
}
const DURUM_SINIFLARI = {
  TASLAK: 'ri-rozet--uyari',
  HAZIR: 'ri-rozet--bilgi',
  E_DEVLETTE_GONDERILDI: 'ri-rozet--vurgu',
  ONAYLANDI: 'ri-rozet--basari',
  REDDEDILDI: 'ri-rozet--tehlike',
  IPTAL: 'ri-rozet--notr'
}

const turEtiket = (tur) => (TUR_ANAHTARLARI[tur] ? t(TUR_ANAHTARLARI[tur]) : tur || '-')
const altTurEtiket = (altTur) => (ALT_TUR_ANAHTARLARI[altTur] ? t(ALT_TUR_ANAHTARLARI[altTur]) : '')
const durumEtiket = (durum) => (DURUM_ANAHTARLARI[durum] ? t(DURUM_ANAHTARLARI[durum]) : durum || '-')
const durumSinifi = (durum) => DURUM_SINIFLARI[durum] || 'ri-rozet--notr'

const turFiltreSecenekleri = computed(() => [
  { value: 'ISEGIRIS', label: t('resmiIk.turISEGIRIS') },
  { value: 'ISCIKIS', label: t('resmiIk.turISCIKIS') },
  { value: 'AYLIK_EBILDIRGE', label: t('resmiIk.turAYLIK_EBILDIRGE') },
  { value: 'ISKUR', label: t('resmiIk.turISKUR') }
])
const turFormSecenekleri = turFiltreSecenekleri

const durumFiltreSecenekleri = computed(() =>
  Object.entries(DURUM_ANAHTARLARI).map(([value, key]) => ({ value, label: t(key) }))
)
const durumFormSecenekleri = durumFiltreSecenekleri

const AYLIK_AY_ARALIGI = 12
const donemSecenekleri = computed(() => {
  const sonuc = []
  const simdi = new Date()
  for (let i = 0; i < AYLIK_AY_ARALIGI; i++) {
    const d = new Date(simdi.getFullYear(), simdi.getMonth() - i, 1)
    const deger = `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`
    sonuc.push({ value: deger, label: deger })
  }
  return sonuc
})

const ebildirgeAltTurSecenekleri = computed(() => [
  { value: 'ASIL', label: t('resmiIk.altASIL') },
  { value: 'EK', label: t('resmiIk.altEK') }
])
const iskurAltTurSecenekleri = computed(() => [
  { value: 'ISBAS_EGITIM', label: t('resmiIk.altISBAS_EGITIM') },
  { value: 'KURSIYER', label: t('resmiIk.altKURSIYER') },
  { value: 'TESVIK', label: t('resmiIk.altTESVIK') },
  { value: 'DIGER', label: t('resmiIk.altDIGER') }
])
const altTurGoster = computed(
  () => form.value.tur === 'AYLIK_EBILDIRGE' || form.value.tur === 'ISKUR'
)
const formAltTurSecenekleri = computed(() =>
  form.value.tur === 'AYLIK_EBILDIRGE' ? ebildirgeAltTurSecenekleri.value : iskurAltTurSecenekleri.value
)

const personelSecenekleri = computed(() =>
  personeller.value.map((p) => ({
    value: p.id,
    label: `${(p.ad || '').trim()} ${(p.soyad || '').trim()}`.trim() || `#${p.id}`
  }))
)

// ------------------------------------------------------------------ Yükleme
const loadOzet = async () => {
  try {
    const r = await resmiIkAPI.ozet()
    ozet.value = r?.data || {}
  } catch {
    // özet ikincil; hata toast spam'i üretme
  }
}

const loadPersoneller = async () => {
  try {
    const r = await personelAPI.filtreli({ page: 0, size: 500, sort: 'ad,asc' })
    personeller.value = unwrapList(r)
  } catch {
    personeller.value = []
  }
}

const loadBildirimler = async () => {
  yukleniyor.value = true
  try {
    const params = {}
    if (aktifSekme.value === 'iskur') {
      params.tur = 'ISKUR'
    } else if (filtre.value.tur) {
      params.tur = filtre.value.tur
    }
    if (filtre.value.durum) params.durum = filtre.value.durum
    if (filtre.value.donem) params.donem = filtre.value.donem
    if (filtre.value.q.trim()) params.q = filtre.value.q.trim()
    const r = await resmiIkAPI.bildirimler(params)
    bildirimler.value = unwrapList(r)
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || err?.message || t('resmiIk.hataYukleme'))
  } finally {
    yukleniyor.value = false
  }
}

let aramaZamanlayici = null
const aramaGirdi = () => {
  clearTimeout(aramaZamanlayici)
  aramaZamanlayici = setTimeout(loadBildirimler, 300)
}

const filtreDegisti = () => loadBildirimler()

const filtreTemizle = () => {
  filtre.value = { q: '', tur: null, durum: null, donem: null }
  loadBildirimler()
}

const sekmeDegisti = async () => {
  if (aktifSekme.value === 'bildirimler' || aktifSekme.value === 'iskur') {
    filtre.value = { q: '', tur: null, durum: null, donem: null }
    await loadBildirimler()
  } else if (aktifSekme.value === 'ebildirge' && !mutabakat.value) {
    await loadMutabakat()
  } else if (aktifSekme.value === 'ayarlar') {
    await loadAyar()
  }
}

const tumunuYenile = async () => {
  await Promise.all([loadOzet(), loadPersoneller()])
  if (aktifSekme.value === 'bildirimler' || aktifSekme.value === 'iskur') {
    await loadBildirimler()
  } else if (aktifSekme.value === 'ebildirge') {
    await loadMutabakat()
  } else if (aktifSekme.value === 'ayarlar') {
    await loadAyar()
  }
}

// ------------------------------------------------------------------ Form
const bildirimDialog = ref(false)
const duzenlemeId = ref(null)
const formKaydediliyor = ref(false)
const bosForm = () => ({
  tur: 'ISEGIRIS',
  personelId: null,
  altTur: 'ASIL',
  donem: donemSecenekleri.value[0]?.value || '',
  islemTarihi: getLocalDateString(new Date()),
  cikisKodu: '',
  primGunSayisi: null,
  kazanc: null,
  notlar: ''
})
const form = ref(bosForm())

const aySonuTarihi = (donem) => {
  const [yil, ay] = String(donem || '').split('-').map(Number)
  if (!yil || !ay) return getLocalDateString(new Date())
  return getLocalDateString(new Date(yil, ay, 0))
}

const turDegisti = () => {
  if (form.value.tur === 'AYLIK_EBILDIRGE') {
    form.value.altTur = 'ASIL'
    form.value.donem = form.value.donem || donemSecenekleri.value[0]?.value || ''
    form.value.islemTarihi = aySonuTarihi(form.value.donem)
  } else if (form.value.tur === 'ISKUR') {
    form.value.altTur = form.value.altTur || 'DIGER'
  } else {
    form.value.altTur = null
  }
}

const donemSecildi = () => {
  form.value.islemTarihi = aySonuTarihi(form.value.donem)
}

const yeniBildirimAc = () => {
  duzenlemeId.value = null
  form.value = bosForm()
  if (aktifSekme.value === 'iskur') {
    form.value.tur = 'ISKUR'
    form.value.altTur = 'DIGER'
  }
  bildirimDialog.value = true
}

const duzenleAc = (b) => {
  duzenlemeId.value = b.id
  form.value = {
    tur: b.tur,
    personelId: b.personelId,
    altTur: b.altTur || (b.tur === 'ISKUR' ? 'DIGER' : 'ASIL'),
    donem: b.donem || donemSecenekleri.value[0]?.value || '',
    islemTarihi:
      b.islemTarihi || (b.tur === 'AYLIK_EBILDIRGE' ? aySonuTarihi(b.donem) : getLocalDateString(new Date())),
    cikisKodu: '',
    primGunSayisi: b.primGunSayisi,
    kazanc: b.kazanc,
    notlar: b.notlar || ''
  }
  bildirimDialog.value = true
}

const formKaydet = async () => {
  if (!form.value.tur) {
    toastBildirim.uyari(t('resmiIk.dogrulaTur'))
    return
  }
  if (!form.value.personelId) {
    toastBildirim.uyari(t('resmiIk.dogrulaPersonel'))
    return
  }
  if (form.value.tur === 'AYLIK_EBILDIRGE' && !form.value.donem) {
    toastBildirim.uyari(t('resmiIk.dogrulaDonem'))
    return
  }
  formKaydediliyor.value = true
  try {
    const govde = {
      personelId: form.value.personelId,
      tur: form.value.tur,
      altTur: form.value.altTur || null,
      donem: form.value.tur === 'AYLIK_EBILDIRGE' ? form.value.donem : null,
      islemTarihi: form.value.islemTarihi || null,
      cikisKodu: form.value.tur === 'ISCIKIS' ? form.value.cikisKodu || null : null,
      primGunSayisi: form.value.tur === 'AYLIK_EBILDIRGE' ? form.value.primGunSayisi : null,
      kazanc: form.value.tur === 'AYLIK_EBILDIRGE' ? form.value.kazanc : null,
      notlar: form.value.notlar || null
    }
    if (duzenlemeId.value) await resmiIkAPI.bildirimGuncelle(duzenlemeId.value, govde)
    else await resmiIkAPI.bildirimOlustur(govde)
    bildirimDialog.value = false
    toastBildirim.basarili(t('resmiIk.kaydedildi'))
    await Promise.all([loadBildirimler(), loadOzet()])
    if (aktifSekme.value === 'ebildirge' || mutabakat.value) mutabakat.value = null
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || err?.message || t('resmiIk.hataKaydet'))
  } finally {
    formKaydediliyor.value = false
  }
}

// ------------------------------------------------------------------ Durum güncelle
const durumDialog = ref(false)
const durumHedef = ref(null)
const durumKaydediliyor = ref(false)
const durumForm = ref({ durum: 'HAZIR', referansNo: '', gonderimTarihi: '', notlar: '' })

const durumAc = (b) => {
  durumHedef.value = b
  durumForm.value = {
    durum: b.durum,
    referansNo: b.referansNo || '',
    gonderimTarihi: b.gonderimTarihi ? String(b.gonderimTarihi).slice(0, 16) : '',
    notlar: b.notlar || ''
  }
  durumDialog.value = true
}

const durumKaydet = async () => {
  if (!durumHedef.value) return
  durumKaydediliyor.value = true
  try {
    await resmiIkAPI.durumGuncelle(durumHedef.value.id, {
      durum: durumForm.value.durum,
      referansNo: durumForm.value.referansNo || null,
      gonderimTarihi: durumForm.value.gonderimTarihi || null,
      notlar: durumForm.value.notlar || null
    })
    durumDialog.value = false
    toastBildirim.basarili(t('resmiIk.durumKaydedildi'))
    await Promise.all([loadBildirimler(), loadOzet()])
    if (aktifSekme.value === 'ebildirge') mutabakat.value = null
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || err?.message || t('resmiIk.hataDurum'))
  } finally {
    durumKaydediliyor.value = false
  }
}

// ------------------------------------------------------------------ Dosya
const dosyaDialog = ref(false)
const dosyaHedef = ref(null)
const dosyaSecili = ref(null)
const dosyaYukleniyor = ref(false)

const dosyaAc = (b) => {
  dosyaHedef.value = b
  dosyaSecili.value = null
  dosyaDialog.value = true
}

const dosyaSecildi = (e) => {
  dosyaSecili.value = e?.target?.files?.[0] || null
}

const dosyaGonder = async () => {
  if (!dosyaHedef.value || !dosyaSecili.value) return
  dosyaYukleniyor.value = true
  try {
    const r = await resmiIkAPI.dosyaYukle(dosyaHedef.value.id, dosyaSecili.value)
    const guncel = r?.data
    if (guncel) {
      dosyaHedef.value = { ...dosyaHedef.value, ...guncel }
      const idx = bildirimler.value.findIndex((x) => x.id === guncel.id)
      if (idx >= 0) bildirimler.value[idx] = { ...bildirimler.value[idx], ...guncel }
    }
    dosyaSecili.value = null
    toastBildirim.basarili(t('resmiIk.dosyaYuklenmis'))
    dosyaDialog.value = false
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || err?.message || t('resmiIk.hataDosya'))
  } finally {
    dosyaYukleniyor.value = false
  }
}

const blobIndir = (veri, dosyaAdi) => {
  const url = window.URL.createObjectURL(new Blob([veri]))
  const link = document.createElement('a')
  link.href = url
  link.setAttribute('download', dosyaAdi)
  document.body.appendChild(link)
  link.click()
  link.remove()
  window.URL.revokeObjectURL(url)
}

const dosyaIndir = async (b) => {
  if (!b?.id) return
  try {
    const r = await resmiIkAPI.dosyaIndir(b.id)
    blobIndir(r.data, b.dosyaAdi || `resmi-ik-${b.id}`)
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || err?.message || t('resmiIk.hataIndir'))
  }
}

// ------------------------------------------------------------------ Yazdırma
const yazdirDialog = ref(false)
const yazdirHedef = ref(null)
const yeniTarih = new Date()

const yazdirAc = (b) => {
  yazdirHedef.value = b
  yazdirDialog.value = true
}

const yazdirCalistir = () => {
  window.print()
}

// Yazdırma stilleri yalnızca önizleme açıkken (body sınıfı) devreye girer.
watch(yazdirDialog, (acik) => {
  document.body.classList.toggle('resmi-ik-yazdirma-acik', !!acik)
})
onBeforeUnmount(() => {
  if (typeof document !== 'undefined') {
    document.body.classList.remove('resmi-ik-yazdirma-acik')
  }
})

// ------------------------------------------------------------------ Silme
const silDialog = ref(false)
const silHedef = ref(null)
const silYukleniyor = ref(false)

const silAc = (b) => {
  silHedef.value = b
  silDialog.value = true
}

const silOnayla = async () => {
  if (!silHedef.value) return
  silYukleniyor.value = true
  try {
    await resmiIkAPI.bildirimSil(silHedef.value.id)
    silDialog.value = false
    toastBildirim.basarili(t('resmiIk.silindi'))
    await Promise.all([loadBildirimler(), loadOzet()])
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || err?.message || t('resmiIk.hataSil'))
  } finally {
    silYukleniyor.value = false
  }
}

// ------------------------------------------------------------------ e-Bildirge
const ebildirgeDonem = ref(donemSecenekleri.value[0]?.value || '')
const ebildirgeAltTur = ref('ASIL')
const mutabakat = ref(null)
const ebildirgeYukleniyor = ref(false)
const ebildirgeOlusturuluyor = ref(false)
const disaAktarim = ref(null)

const loadMutabakat = async () => {
  if (!ebildirgeDonem.value) return
  ebildirgeYukleniyor.value = true
  try {
    const r = await resmiIkAPI.ebildirgeMutabakat(ebildirgeDonem.value, ebildirgeAltTur.value)
    mutabakat.value = r?.data || null
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || err?.message || t('resmiIk.hataMutabakat'))
  } finally {
    ebildirgeYukleniyor.value = false
  }
}

const ebildirgeYenile = async () => {
  mutabakat.value = null
  await loadMutabakat()
}

const ebildirgeTaslakOlustur = async () => {
  if (!ebildirgeDonem.value) return
  ebildirgeOlusturuluyor.value = true
  try {
    const r = await resmiIkAPI.ebildirgeOlustur(ebildirgeDonem.value, ebildirgeAltTur.value)
    const d = r?.data || {}
    toastBildirim.basarili(
      t('resmiIk.ebildirgeOlusturuldu', {
        olusturulan: d.olusturulan ?? 0,
        guncellenen: d.guncellenen ?? 0,
        atlanan: d.atlanan ?? 0
      })
    )
    await loadMutabakat()
    await loadOzet()
    if (aktifSekme.value === 'bildirimler' || aktifSekme.value === 'iskur') await loadBildirimler()
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || err?.message || t('resmiIk.hataTaslakOlustur'))
  } finally {
    ebildirgeOlusturuluyor.value = false
  }
}

const ebildirgeIndir = async (format) => {
  if (!ebildirgeDonem.value) return
  disaAktarim.value = format
  try {
    const r = await resmiIkAPI.ebildirgeDisaAktar(ebildirgeDonem.value, ebildirgeAltTur.value, format)
    blobIndir(r.data, `e-bildirge-${ebildirgeDonem.value}-${ebildirgeAltTur.value}.${format}`)
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || err?.message || t('resmiIk.hataIndir'))
  } finally {
    disaAktarim.value = null
  }
}

// ------------------------------------------------------------------ Ayar
const ayar = ref({ isyeriSicilNo: '', isyeriAdi: '', isverenUnvan: '' })
const ayarKaydediliyor = ref(false)

const loadAyar = async () => {
  try {
    const r = await resmiIkAPI.ayarGetir()
    const d = r?.data || {}
    ayar.value = {
      isyeriSicilNo: d.isyeriSicilNo || '',
      isyeriAdi: d.isyeriAdi || '',
      isverenUnvan: d.isverenUnvan || ''
    }
  } catch {
    // ayar yüklenemezse form boş kalır
  }
}

const ayarKaydet = async () => {
  ayarKaydediliyor.value = true
  try {
    const r = await resmiIkAPI.ayarKaydet({
      isyeriSicilNo: ayar.value.isyeriSicilNo || null,
      isyeriAdi: ayar.value.isyeriAdi || null,
      isverenUnvan: ayar.value.isverenUnvan || null
    })
    const d = r?.data || {}
    ayar.value = {
      isyeriSicilNo: d.isyeriSicilNo || '',
      isyeriAdi: d.isyeriAdi || '',
      isverenUnvan: d.isverenUnvan || ''
    }
    toastBildirim.basarili(t('resmiIk.ayarKaydedildi'))
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || err?.message || t('resmiIk.hataAyar'))
  } finally {
    ayarKaydediliyor.value = false
  }
}

// ------------------------------------------------------------------ Eksik taslak
const taslaklariTamamla = async () => {
  taslakTamamlaniyor.value = true
  try {
    const r = await resmiIkAPI.taslaklariTamamla()
    toastBildirim.basarili(t('resmiIk.taslakTamamlandi', { sayi: r?.data?.olusturulan ?? 0 }))
    await Promise.all([loadBildirimler(), loadOzet()])
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || err?.message || t('resmiIk.hataTaslakOlustur'))
  } finally {
    taslakTamamlaniyor.value = false
  }
}

onMounted(async () => {
  await Promise.all([loadOzet(), loadPersoneller(), loadAyar()])
  if (aktifSekme.value === 'ebildirge') await loadMutabakat()
  else await loadBildirimler()
})
</script>

<style scoped>
.resmi-ik-sayfasi {
  display: flex;
  flex-direction: column;
  gap: var(--space-6);
  min-width: 0;
}

.ri-bilgi {
  display: flex;
  align-items: flex-start;
  gap: var(--space-3);
  padding: var(--space-3) var(--space-5);
  border: 1px solid var(--info-border);
  border-radius: var(--radius-lg);
  background: var(--info-soft);
  color: var(--text-secondary);
  font-size: var(--font-md);
  line-height: 1.5;
}

.ri-bilgi i {
  color: var(--info-text);
  margin-top: 2px;
}

.ri-kpi {
  margin-bottom: 0;
}

.ri-sekmeler {
  display: flex;
  justify-content: flex-start;
  min-width: 0;
  overflow-x: auto;
}

.ri-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-5);
  padding: var(--space-6);
  border: 1px solid var(--border);
  border-radius: var(--radius-xl);
  background: var(--bg-card);
  min-width: 0;
}

.ri-kart-baslik {
  margin: 0;
  font-size: var(--font-xl);
  color: var(--text-primary);
}

.ri-aciklama {
  margin: 0;
  color: var(--text-muted);
  font-size: var(--font-md);
}

.ri-arac {
  display: flex;
  align-items: flex-end;
  flex-wrap: wrap;
  gap: var(--space-4);
  min-width: 0;
}

.ri-arac-bosluk {
  flex: 1 1 auto;
}

.ri-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
}

.ri-alan label {
  font-size: var(--font-sm);
  color: var(--text-muted);
}

.ri-alan .ri-filtre {
  min-width: 130px;
}

.ri-arama {
  min-width: 220px;
  flex: 1 1 240px;
}

.ri-filtre {
  min-width: 160px;
}

.ri-tablo-kaydir {
  width: 100%;
  overflow-x: auto;
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
}

.ri-tablo {
  width: 100%;
  border-collapse: collapse;
  font-size: var(--font-md);
  color: var(--text-secondary);
}

.ri-tablo th,
.ri-tablo td {
  padding: var(--space-4);
  text-align: left;
  vertical-align: middle;
  border-bottom: 1px solid var(--border);
  white-space: nowrap;
}

.ri-tablo th {
  color: var(--text-muted);
  font-size: var(--font-sm);
  font-weight: var(--weight-semibold);
  background: var(--bg-muted);
}

.ri-tablo tbody tr:last-child td {
  border-bottom: 0;
}

.ri-tablo tbody tr:hover td {
  background: var(--bg-muted);
}

.ri-tablo-bos {
  text-align: center !important;
  color: var(--text-muted);
  padding: var(--space-7) !important;
  white-space: normal !important;
}

.ri-tur-hucre {
  display: inline-flex;
  flex-direction: column;
  gap: 2px;
  white-space: normal;
}

.ri-tur-hucre small {
  color: var(--text-muted);
  font-size: var(--font-xs);
}

.ri-rozet {
  display: inline-flex;
  align-items: center;
  padding: 2px var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-pill);
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
  background: var(--bg-muted);
  white-space: nowrap;
}

.ri-rozet--uyari {
  border-color: var(--warning-border);
  background: var(--warning-soft);
  color: var(--warning-text);
}

.ri-rozet--bilgi {
  border-color: var(--info-border);
  background: var(--info-soft);
  color: var(--info-text);
}

.ri-rozet--vurgu {
  border-color: var(--accent-border);
  background: var(--accent-soft);
  color: var(--accent-text);
}

.ri-rozet--basari {
  border-color: var(--success-border);
  background: var(--success-soft);
  color: var(--success-text);
}

.ri-rozet--tehlike {
  border-color: var(--danger-border);
  background: var(--danger-soft);
  color: var(--danger-text);
}

.ri-rozet--notr {
  border-color: var(--border);
  background: var(--bg-muted);
  color: var(--text-muted);
}

.ri-rozet--eksik {
  border-color: var(--danger-border);
  background: var(--danger-soft);
  color: var(--danger-text);
}

.ri-belge-durum {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  color: var(--text-muted);
  font-size: var(--font-xs);
}

.ri-belge-durum--var {
  color: var(--success-text);
}

.ri-aksiyonlar {
  display: flex;
  align-items: center;
  gap: 2px;
}

.ri-eb-ozet {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-3);
}

.ri-eb-pill {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  padding: var(--space-2) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-pill);
  background: var(--bg-muted);
  color: var(--text-secondary);
  font-size: var(--font-sm);
}

.ri-eb-pill--uyari {
  border-color: var(--warning-border);
  background: var(--warning-soft);
  color: var(--warning-text);
}

.ri-eb-pill--basari {
  border-color: var(--success-border);
  background: var(--success-soft);
  color: var(--success-text);
}

.ri-eb-pill--tehlike {
  border-color: var(--danger-border);
  background: var(--danger-soft);
  color: var(--danger-text);
}

.ri-ayar-form {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(240px, 1fr));
  gap: var(--space-5);
  align-items: end;
}

.ri-ayar-aksiyon {
  display: flex;
  align-items: flex-end;
}

.ri-dosya-icerik {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}

.ri-dosya-input {
  width: 100%;
  color: var(--text-secondary);
  font-size: var(--font-md);
}

.ri-dosya-aksiyon {
  display: flex;
  justify-content: flex-end;
  flex-wrap: wrap;
  gap: var(--space-3);
}

.ri-yazdir-alani {
  color: var(--text-primary);
}

.ri-yazdir-baslik {
  margin: 0 0 var(--space-5);
  font-size: var(--font-xl);
}

.ri-yazdir-liste {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
  gap: var(--space-4) var(--space-6);
  margin: 0;
}

.ri-yazdir-liste dt {
  color: var(--text-muted);
  font-size: var(--font-sm);
}

.ri-yazdir-liste dd {
  margin: 2px 0 0;
  color: var(--text-primary);
  font-size: var(--font-lg);
  white-space: pre-wrap;
}

@media (max-width: 640px) {
  .ri-kart {
    padding: var(--space-4);
  }

  .ri-arama {
    flex-basis: 100%;
  }

  .ri-filtre {
    flex: 1 1 140px;
    min-width: 0;
  }
}

</style>

<style>
/* Yazdırma yalnızca ResmiIk önizlemesi açıkken (body sınıfı) devreye girer.
   PrimeVue Dialog body'ye teleport edildiği için bu kurallar body sınıfıyla
   sınırlanır. */
@media print {
  body.resmi-ik-yazdirma-acik #app,
  body.resmi-ik-yazdirma-acik .p-toast {
    display: none !important;
  }

  body.resmi-ik-yazdirma-acik .p-dialog-mask:not(:has(.ri-yazdir-dialog)) {
    display: none !important;
  }

  body.resmi-ik-yazdirma-acik .p-dialog-mask {
    position: static !important;
    inset: auto !important;
    display: block !important;
    width: auto !important;
    height: auto !important;
    max-height: none !important;
    margin: 0 !important;
    padding: 0 !important;
    overflow: visible !important;
    background: transparent !important;
    backdrop-filter: none !important;
    pointer-events: auto !important;
    z-index: auto !important;
  }

  body.resmi-ik-yazdirma-acik .p-dialog.ri-yazdir-dialog {
    position: static !important;
    inset: auto !important;
    display: block !important;
    width: 100% !important;
    max-width: none !important;
    height: auto !important;
    max-height: none !important;
    margin: 0 !important;
    padding: 0 !important;
    border: none !important;
    border-radius: 0 !important;
    box-shadow: none !important;
    overflow: visible !important;
    background: transparent !important;
    transform: none !important;
  }

  body.resmi-ik-yazdirma-acik .ri-yazdir-dialog > .p-dialog-header,
  body.resmi-ik-yazdirma-acik .ri-yazdir-dialog > .p-dialog-footer {
    display: none !important;
  }

  body.resmi-ik-yazdirma-acik .ri-yazdir-dialog .p-dialog-content,
  body.resmi-ik-yazdirma-acik .ri-yazdir-dialog .app-dialog-icerik {
    display: block !important;
    height: auto !important;
    max-height: none !important;
    overflow: visible !important;
    padding: 0 !important;
    border: none !important;
    background: transparent !important;
  }

  body.resmi-ik-yazdirma-acik .ri-yazdir-alani {
    padding: 10mm 14mm !important;
    color: var(--text-primary);
    -webkit-print-color-adjust: exact;
    print-color-adjust: exact;
  }
}
</style>
