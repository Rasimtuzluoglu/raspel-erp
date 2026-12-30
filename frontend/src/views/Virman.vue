<template>
  <div class="virman-sayfasi">
    <PageHeader
      :title="t('virman.title')"
      :description="t('virman.altBaslik')"
      icon="pi pi-arrow-right-arrow-left"
    >
      <template #actions>
        <Button
          v-if="yazabilir"
          :label="t('virman.yeniVirman')"
          icon="pi pi-plus"
          data-test="virman-yeni"
          @click="yeniAc"
        />
        <Button
          icon="pi pi-refresh"
          :aria-label="t('common.refresh')"
          :title="t('common.refresh')"
          text
          rounded
          :loading="yukleniyor"
          @click="yenile"
        />
      </template>
    </PageHeader>

    <div class="kpi-satiri">
      <template v-if="ozetIskelet">
        <div
          v-for="i in 4"
          :key="i"
          class="kpi-iskelet"
        >
          <SkeletonLoader height="92px" />
        </div>
      </template>
      <template v-else>
        <KpiKart
          :baslik="t('virman.kpiBugunAdet')"
          :deger="ozet.bugunAdet || 0"
          ikon="pi pi-arrow-right-arrow-left"
          ton="bilgi"
          :para-birimi="false"
        >
          <template #alt>
            {{ t('virman.kpiTutarAlt', { tutar: formatCurrency(ozet.bugunTutar) }) }}
          </template>
        </KpiKart>
        <KpiKart
          :baslik="t('virman.kpiBugunHacim')"
          :deger="ozet.bugunTutar || 0"
          ikon="pi pi-chart-line"
          ton="vurgu"
        />
        <KpiKart
          :baslik="t('virman.kpiOnayBekleyen')"
          :deger="ozet.onayBekleyenAdet || 0"
          ikon="pi pi-clock"
          ton="uyari"
          :para-birimi="false"
        >
          <template #alt>
            {{ t('virman.kpiOnayBekleyenAlt') }}
          </template>
        </KpiKart>
        <KpiKart
          :baslik="t('virman.kpiToplam')"
          :deger="ozet.toplamAdet || 0"
          ikon="pi pi-list"
          ton="notr"
          :para-birimi="false"
        >
          <template #alt>
            {{ t('virman.kpiTutarAlt', { tutar: formatCurrency(ozet.toplamTutar) }) }}
          </template>
        </KpiKart>
      </template>
    </div>

    <p
      class="sr-only"
      aria-live="polite"
    >
      {{ canliDuyuru }}
    </p>

    <div
      class="virman-arac filtre-kart"
      role="search"
      :aria-label="t('virman.filtreAra')"
    >
      <IconField class="filtre-arama">
        <InputIcon class="pi pi-search" />
        <InputText
          v-model="q"
          :placeholder="t('virman.aramaPlaceholder')"
          :aria-label="t('virman.aramaPlaceholder')"
          data-test="virman-arama"
          @input="aramaDegisti"
        />
      </IconField>

      <Select
        v-model="tur"
        :options="turFiltreSecenekleri"
        option-label="label"
        option-value="value"
        class="arac-secim"
        :aria-label="t('virman.turFiltre')"
        data-test="virman-tur-filtre"
        @change="filtreDegisti"
      />

      <Select
        v-model="durum"
        :options="durumFiltreSecenekleri"
        option-label="label"
        option-value="value"
        class="arac-secim"
        :aria-label="t('virman.durumFiltre')"
        data-test="virman-durum-filtre"
        @change="filtreDegisti"
      />

      <DatePicker
        :model-value="baslangic"
        date-format="dd.mm.yy"
        show-icon
        class="arac-tarih"
        :placeholder="t('virman.baslangic')"
        :aria-label="t('virman.baslangic')"
        data-test="virman-baslangic"
        @update:model-value="tarihSec('baslangic', $event)"
      />

      <DatePicker
        :model-value="bitis"
        date-format="dd.mm.yy"
        show-icon
        class="arac-tarih"
        :placeholder="t('virman.bitis')"
        :aria-label="t('virman.bitis')"
        data-test="virman-bitis"
        @update:model-value="tarihSec('bitis', $event)"
      />

      <span class="arac-bosluk" />

      <Button
        v-if="filtreVar"
        :label="t('virman.filtreTemizle')"
        icon="pi pi-filter-slash"
        text
        size="small"
        data-test="virman-filtre-temizle"
        @click="filtreTemizle"
      />
    </div>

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
      <SkeletonLoader
        :count="6"
        height="46px"
      />
    </div>

    <div
      v-if="!listeIskelet && !(listeHata && !list.length)"
      class="virman-masa"
    >
      <AppDataTable
        :value="list"
        lazy
        data-key="id"
        :total-records="toplam"
        :rows="boyut"
        :loading="yukleniyor"
        striped-rows
        gorunum-anahtari="virman-listesi"
        :empty-message="filtreVar ? t('virman.filtreYok') : t('virman.empty')"
        @page="sayfaDegisti"
        @row-click="satirTiklandi"
      >
        <template #empty>
          <EmptyState
            v-if="!yukleniyor"
            :message="filtreVar ? t('virman.filtreYok') : t('virman.empty')"
            :sub-message="filtreVar ? null : t('virman.emptyHint')"
            icon="pi pi-arrow-right-arrow-left"
            :action-label="emptyActionLabel"
            :action-icon="filtreVar ? 'pi pi-filter-slash' : 'pi pi-plus'"
            @action="emptyAction"
          />
        </template>

        <Column
          field="virmanNo"
          :header="t('virman.tabloVirmanNo')"
          style="width: 150px"
        >
          <template #body="{ data }">
            <strong>{{ data.virmanNo || `#${data.id}` }}</strong>
          </template>
        </Column>

        <Column
          field="tarih"
          :header="t('virman.tabloTarih')"
          style="width: 120px"
        >
          <template #body="{ data }">
            {{ formatTarih(data.tarih) }}
          </template>
        </Column>

        <Column
          field="tur"
          :header="t('virman.tabloTur')"
          style="width: 190px"
        >
          <template #body="{ data }">
            <Tag
              :value="turEtiketi(data.tur)"
              :severity="turSeverity(data.tur)"
            />
          </template>
        </Column>

        <Column :header="t('virman.tabloKaynakHedef')">
          <template #body="{ data }">
            <div class="akis-hucre">
              <span class="akis-hesap">
                <span class="akis-tur">{{ hesapTurEtiketi(data.kaynakTur) }}</span>
                {{ data.kaynakAd || '-' }}
              </span>
              <i
                class="pi pi-arrow-right akis-ok"
                aria-hidden="true"
              />
              <span class="akis-hesap">
                <span class="akis-tur">{{ hesapTurEtiketi(data.hedefTur) }}</span>
                {{ data.hedefAd || '-' }}
              </span>
            </div>
          </template>
        </Column>

        <Column
          field="tutar"
          :header="t('virman.tabloTutar')"
          style="width: 140px"
        >
          <template #body="{ data }">
            <strong class="gizli-veri">{{ formatCurrency(data.tutar) }}</strong>
            <small
              v-if="virmanDovizMetni(data)"
              class="doviz-alt"
              data-test="virman-doviz-alt"
            >{{ virmanDovizMetni(data) }}</small>
          </template>
        </Column>

        <Column
          field="durum"
          :header="t('virman.tabloDurum')"
          style="width: 140px"
        >
          <template #body="{ data }">
            <Tag
              :value="durumEtiketi(data.durum)"
              :severity="durumSeverity(data.durum)"
            />
          </template>
        </Column>

        <Column
          :header="t('virman.tabloIslemler')"
          style="width: 120px"
        >
          <template #body="{ data }">
            <div
              class="islem-grup"
              @click.stop
            >
              <Button
                icon="pi pi-search"
                text
                rounded
                size="small"
                :aria-label="t('virman.detay')"
                :title="t('virman.detay')"
                data-test="virman-detay"
                @click="detayAc(data)"
              />
              <Button
                v-if="yazabilir && data.durum !== 'IPTAL'"
                icon="pi pi-ban"
                severity="danger"
                text
                rounded
                size="small"
                :disabled="!iptalEdilebilir(data)"
                :aria-label="iptalIpucu(data)"
                :title="iptalIpucu(data)"
                data-test="virman-iptal"
                @click="iptalAc(data)"
              />
            </div>
          </template>
        </Column>
      </AppDataTable>
    </div>

    <!-- Mobil kart görünümü -->
    <div
      v-if="!listeIskelet && !(listeHata && !list.length)"
      class="virman-mobil"
    >
      <div
        v-if="!list.length"
        class="liste-bos-kart"
      >
        <EmptyState
          :message="filtreVar ? t('virman.filtreYok') : t('virman.empty')"
          :sub-message="filtreVar ? null : t('virman.emptyHint')"
          icon="pi pi-arrow-right-arrow-left"
          :action-label="emptyActionLabel"
          :action-icon="filtreVar ? 'pi pi-filter-slash' : 'pi pi-plus'"
          @action="emptyAction"
        />
      </div>
      <div
        v-for="k in list"
        :key="k.id"
        class="virman-mobil-kart"
        data-test="virman-mobil-kart"
      >
        <div class="mobil-ust">
          <strong>{{ k.virmanNo || `#${k.id}` }}</strong>
          <Tag
            :value="durumEtiketi(k.durum)"
            :severity="durumSeverity(k.durum)"
          />
        </div>
        <div class="mobil-satir">
          <Tag
            :value="turEtiketi(k.tur)"
            :severity="turSeverity(k.tur)"
          />
          <span class="mobil-tarih">{{ formatTarih(k.tarih) }}</span>
        </div>
        <div class="akis-hucre">
          <span class="akis-hesap">
            <span class="akis-tur">{{ hesapTurEtiketi(k.kaynakTur) }}</span>
            {{ k.kaynakAd || '-' }}
          </span>
          <i
            class="pi pi-arrow-right akis-ok"
            aria-hidden="true"
          />
          <span class="akis-hesap">
            <span class="akis-tur">{{ hesapTurEtiketi(k.hedefTur) }}</span>
            {{ k.hedefAd || '-' }}
          </span>
        </div>
        <div class="mobil-alt">
          <span class="mobil-tutar">
            <strong class="gizli-veri">{{ formatCurrency(k.tutar) }}</strong>
            <small
              v-if="virmanDovizMetni(k)"
              class="doviz-alt"
              data-test="virman-doviz-alt"
            >{{ virmanDovizMetni(k) }}</small>
          </span>
          <div
            class="islem-grup"
            @click.stop
          >
            <Button
              icon="pi pi-search"
              text
              rounded
              size="small"
              :aria-label="t('virman.detay')"
              :title="t('virman.detay')"
              data-test="virman-mobil-detay"
              @click="detayAc(k)"
            />
            <Button
              v-if="yazabilir && k.durum !== 'IPTAL'"
              icon="pi pi-ban"
              severity="danger"
              text
              rounded
              size="small"
              :disabled="!iptalEdilebilir(k)"
              :aria-label="iptalIpucu(k)"
              :title="iptalIpucu(k)"
              data-test="virman-mobil-iptal"
              @click="iptalAc(k)"
            />
          </div>
        </div>
        <p
          v-if="iptalEngelliIpucu(k)"
          class="iptal-ipucu"
          data-test="virman-iptal-ipucu"
        >
          <i
            class="pi pi-info-circle"
            aria-hidden="true"
          />
          {{ iptalIpucu(k) }}
        </p>
      </div>
    </div>

    <!-- Detay dialog -->
    <AppDialog
      v-model:visible="detayDialog"
      :header="t('virman.detayBaslik')"
      modal
      size="md"
    >
      <dl
        v-if="detayKayit"
        class="detay-liste"
      >
        <div class="detay-satir">
          <dt>{{ t('virman.virmanNo') }}</dt>
          <dd>{{ detayKayit.virmanNo || `#${detayKayit.id}` }}</dd>
        </div>
        <div class="detay-satir">
          <dt>{{ t('virman.tarih') }}</dt>
          <dd>{{ formatTarih(detayKayit.tarih) }}</dd>
        </div>
        <div class="detay-satir">
          <dt>{{ t('virman.valorTarihi') }}</dt>
          <dd>{{ detayKayit.valorTarihi ? formatTarih(detayKayit.valorTarihi) : '-' }}</dd>
        </div>
        <div class="detay-satir">
          <dt>{{ t('virman.tur') }}</dt>
          <dd>{{ turEtiketi(detayKayit.tur) }}</dd>
        </div>
        <div class="detay-satir">
          <dt>{{ t('virman.kaynak') }}</dt>
          <dd>
            {{ detayKayit.kaynakAd || '-' }}
            ({{ hesapTurEtiketi(detayKayit.kaynakTur) }})
          </dd>
        </div>
        <div class="detay-satir">
          <dt>{{ t('virman.hedef') }}</dt>
          <dd>
            {{ detayKayit.hedefAd || '-' }}
            ({{ hesapTurEtiketi(detayKayit.hedefTur) }})
          </dd>
        </div>
        <div class="detay-satir">
          <dt>{{ t('virman.tutar') }}</dt>
          <dd>
            <strong>{{ formatCurrency(detayKayit.tutar) }}</strong>
            <span
              v-if="detayKayit.paraBirimi && detayKayit.paraBirimi !== 'TRY'"
              class="muted"
            > ({{ detayKayit.paraBirimi }})</span>
          </dd>
        </div>
        <div class="detay-satir">
          <dt>{{ t('virman.paraBirimi') }}</dt>
          <dd>{{ detayKayit.paraBirimi || 'TRY' }}</dd>
        </div>
        <div
          v-if="virmanDovizMetni(detayKayit)"
          class="detay-satir"
        >
          <dt>{{ t('virman.dovizKarsiligi') }}</dt>
          <dd data-test="virman-detay-doviz">
            {{ virmanDovizMetni(detayKayit) }}
          </dd>
        </div>
        <div class="detay-satir">
          <dt>{{ t('virman.aciklama') }}</dt>
          <dd>{{ detayKayit.aciklama || '-' }}</dd>
        </div>
        <div class="detay-satir">
          <dt>{{ t('virman.durum') }}</dt>
          <dd>
            <Tag
              :value="durumEtiketi(detayKayit.durum)"
              :severity="durumSeverity(detayKayit.durum)"
            />
          </dd>
        </div>
        <div class="detay-satir">
          <dt>{{ t('virman.olusturan') }}</dt>
          <dd>{{ detayKayit.olusturanId ?? '-' }}</dd>
        </div>
        <div class="detay-satir">
          <dt>{{ t('virman.olusturmaTarihi') }}</dt>
          <dd>{{ detayKayit.olusturmaTarihi ? formatTarihSaat(detayKayit.olusturmaTarihi) : '-' }}</dd>
        </div>
        <template v-if="detayIptalBilgisiVar">
          <div class="detay-satir">
            <dt>{{ t('virman.iptalEden') }}</dt>
            <dd>{{ detayKayit.iptalEdenId ?? '-' }}</dd>
          </div>
          <div class="detay-satir">
            <dt>{{ t('virman.iptalTarihi') }}</dt>
            <dd>{{ detayKayit.iptalTarihi ? formatTarihSaat(detayKayit.iptalTarihi) : '-' }}</dd>
          </div>
          <div class="detay-satir">
            <dt>{{ t('virman.iptalNedeni') }}</dt>
            <dd>{{ detayKayit.iptalNedeni || '-' }}</dd>
          </div>
        </template>
        <template v-if="detayKayit.referansTip || detayKayit.referansId != null">
          <div class="detay-satir">
            <dt>{{ t('virman.referansTip') }}</dt>
            <dd>{{ detayKayit.referansTip || '-' }}</dd>
          </div>
          <div class="detay-satir">
            <dt>{{ t('virman.referansId') }}</dt>
            <dd>{{ detayKayit.referansId ?? '-' }}</dd>
          </div>
        </template>
        <div class="detay-satir">
          <dt>{{ t('virman.kaynakHareketId') }}</dt>
          <dd>{{ detayKayit.kaynakHareketId ?? '-' }}</dd>
        </div>
        <div class="detay-satir">
          <dt>{{ t('virman.hedefHareketId') }}</dt>
          <dd>{{ detayKayit.hedefHareketId ?? '-' }}</dd>
        </div>
      </dl>
      <p
        v-if="detayNotu"
        class="virman-yon-notu"
        data-test="virman-detay-notu"
      >
        <i
          class="pi pi-info-circle"
          aria-hidden="true"
        />
        {{ detayNotu }}
      </p>
      <template #footer>
        <Button
          :label="t('virman.kapat')"
          icon="pi pi-times"
          text
          @click="detayDialog = false"
        />
      </template>
    </AppDialog>

    <!-- İptal dialog -->
    <AppDialog
      v-model:visible="iptalDialog"
      :header="t('virman.iptalBaslik')"
      modal
      size="xs"
      :draggable="false"
    >
      <p class="dialog-metin">
        {{ t('virman.iptalAciklama') }}
      </p>
      <p
        v-if="iptalHedef"
        class="dialog-ozet"
      >
        {{ iptalHedef.virmanNo || `#${iptalHedef.id}` }} · {{ formatCurrency(iptalHedef.tutar) }}
      </p>
      <FormField
        :label="t('virman.iptalGerekce')"
        required
        :error="iptalHata"
      >
        <template #default="{ id }">
          <Textarea
            :id="id"
            v-model="iptalGerekce"
            rows="3"
            class="w-full"
            :placeholder="t('virman.iptalGerekcePlaceholder')"
            data-test="virman-iptal-gerekce"
          />
        </template>
      </FormField>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          text
          @click="iptalDialog = false"
        />
        <Button
          :label="t('virman.iptal')"
          icon="pi pi-ban"
          severity="danger"
          :loading="iptalEdiliyor"
          data-test="virman-iptal-onayla"
          @click="iptalKaydet"
        />
      </template>
    </AppDialog>

    <!-- Yeni virman dialog -->
    <AppDialog
      v-model:visible="yeniDialog"
      :header="t('virman.yeniBaslik')"
      modal
      size="lg"
      :draggable="false"
    >
      <form
        class="virman-form"
        novalidate
        data-test="virman-form"
        @submit.prevent="olustur"
      >
        <div class="virman-form-grid">
          <FormField
            :label="t('virman.kaynakTuru')"
            required
          >
            <template #default="{ id }">
              <Select
                v-model="form.kaynakTur"
                :input-id="id"
                :options="hesapTurSecenekleri"
                option-label="label"
                option-value="value"
                class="w-full"
                data-test="virman-kaynak-tur"
              />
            </template>
          </FormField>
          <FormField
            :label="t('virman.hedefTuru')"
            required
          >
            <template #default="{ id }">
              <Select
                v-model="form.hedefTur"
                :input-id="id"
                :options="hesapTurSecenekleri"
                option-label="label"
                option-value="value"
                class="w-full"
                data-test="virman-hedef-tur"
              />
            </template>
          </FormField>
          <FormField
            :label="t('virman.kaynakHesap')"
            required
            :error="formHatalar.kaynak || ''"
          >
            <template #default="{ id }">
              <Select
                v-model="form.kaynakId"
                :input-id="id"
                :options="kaynakHesapSecenekleri"
                option-label="label"
                option-value="value"
                filter
                :invalid="Boolean(formHatalar.kaynak)"
                :placeholder="t('virman.hesapSecin')"
                class="w-full"
                data-test="virman-kaynak-hesap"
              />
            </template>
          </FormField>
          <FormField
            :label="t('virman.hedefHesap')"
            required
            :error="formHatalar.hedef || ''"
          >
            <template #default="{ id }">
              <Select
                v-model="form.hedefId"
                :input-id="id"
                :options="hedefHesapSecenekleri"
                option-label="label"
                option-value="value"
                filter
                :invalid="Boolean(formHatalar.hedef)"
                :placeholder="t('virman.hesapSecin')"
                class="w-full"
                data-test="virman-hedef-hesap"
              />
            </template>
          </FormField>
          <FormField
            :label="t('virman.tutar')"
            required
            :error="formHatalar.tutar || ''"
            :hint="t('virman.tutarIpucu')"
          >
            <template #default="{ id }">
              <InputNumber
                v-model="form.tutar"
                :input-id="id"
                :min="0.01"
                :min-fraction-digits="2"
                :max-fraction-digits="2"
                :invalid="Boolean(formHatalar.tutar)"
                class="w-full"
                data-test="virman-tutar"
              />
            </template>
          </FormField>
          <FormField
            :label="t('virman.tarih')"
            required
            :error="formHatalar.tarih || ''"
          >
            <template #default="{ id }">
              <DatePicker
                v-model="form.tarih"
                :input-id="id"
                date-format="dd.mm.yy"
                show-icon
                :invalid="Boolean(formHatalar.tarih)"
                class="w-full"
                data-test="virman-tarih"
              />
            </template>
          </FormField>
          <FormField
            :label="t('virman.valorTarihi')"
            :hint="t('virman.valorTarihiIpucu')"
          >
            <template #default="{ id }">
              <DatePicker
                v-model="form.valorTarihi"
                :input-id="id"
                date-format="dd.mm.yy"
                show-icon
                show-clear
                class="w-full"
                data-test="virman-valor-tarihi"
              />
            </template>
          </FormField>
          <FormField
            :label="t('virman.aciklama')"
            class="virman-aciklama-alan"
          >
            <template #default="{ id }">
              <Textarea
                :id="id"
                v-model="form.aciklama"
                rows="2"
                :maxlength="500"
                class="w-full"
                :placeholder="t('virman.aciklamaPlaceholder')"
                data-test="virman-aciklama"
              />
              <small class="karakter-sayaci">{{ aciklamaUzunluk }}/500</small>
            </template>
          </FormField>
        </div>

        <p
          v-if="yonBilgisi"
          class="virman-yon-notu"
          data-test="virman-yon-notu"
        >
          <i
            class="pi pi-info-circle"
            aria-hidden="true"
          />
          {{ yonBilgisi }}
        </p>

        <p
          v-if="dovizliTarafVar"
          class="virman-yon-notu"
          data-test="virman-doviz-notu"
        >
          <i
            class="pi pi-info-circle"
            aria-hidden="true"
          />
          {{ t('virman.dovizNotu') }}
        </p>

        <div
          v-if="kaynakHesap || hedefHesap"
          class="virman-onizleme"
          data-test="virman-onizleme"
        >
          <div
            v-if="kaynakHesap"
            class="onizleme-blok"
          >
            <span class="onizleme-baslik">{{ t('virman.kaynak') }} · {{ kaynakHesap.ad }}</span>
            <div class="onizleme-satir">
              <span>{{ t('virman.oncekiBakiye') }}</span>
              <strong>{{ formatCurrency(kaynakHesap.bakiye) }}</strong>
            </div>
            <div class="onizleme-satir">
              <span>{{ t('virman.sonrakiBakiye') }}</span>
              <strong
                :class="kaynakSonrasi < Number(kaynakHesap.bakiye || 0) ? 'negatif' : 'pozitif'"
                data-test="virman-kaynak-sonraki"
              >{{ formatCurrency(kaynakSonrasi) }}</strong>
            </div>
            <div
              v-if="kaynakDovizKarsiligi"
              class="onizleme-satir"
              data-test="virman-kaynak-doviz"
            >
              <span>{{ t('virman.dovizKarsiligi') }}</span>
              <strong>{{ kaynakDovizKarsiligi }}</strong>
            </div>
          </div>
          <div
            v-if="hedefHesap"
            class="onizleme-blok"
          >
            <span class="onizleme-baslik">{{ t('virman.hedef') }} · {{ hedefHesap.ad }}</span>
            <div class="onizleme-satir">
              <span>{{ t('virman.oncekiBakiye') }}</span>
              <strong>{{ formatCurrency(hedefHesap.bakiye) }}</strong>
            </div>
            <div class="onizleme-satir">
              <span>{{ t('virman.sonrakiBakiye') }}</span>
              <strong
                :class="hedefSonrasi < Number(hedefHesap.bakiye || 0) ? 'negatif' : 'pozitif'"
                data-test="virman-hedef-sonraki"
              >{{ formatCurrency(hedefSonrasi) }}</strong>
            </div>
            <div
              v-if="hedefDovizKarsiligi"
              class="onizleme-satir"
              data-test="virman-hedef-doviz"
            >
              <span>{{ t('virman.dovizKarsiligi') }}</span>
              <strong>{{ hedefDovizKarsiligi }}</strong>
            </div>
          </div>
        </div>

        <p
          v-if="dovizEngelMetni"
          class="virman-uyari"
          role="alert"
          data-test="virman-doviz-engel"
        >
          <i
            class="pi pi-exclamation-triangle"
            aria-hidden="true"
          />
          {{ dovizEngelMetni }}
        </p>

        <p
          v-if="yetersizBakiye"
          class="virman-uyari"
          role="alert"
          data-test="virman-yetersiz-bakiye"
        >
          <i
            class="pi pi-exclamation-triangle"
            aria-hidden="true"
          />
          {{ t('virman.yetersizBakiyeUyari') }}
        </p>

        <p
          v-if="formGenelHata"
          class="virman-uyari"
          role="alert"
          data-test="virman-form-hata"
        >
          <i
            class="pi pi-exclamation-triangle"
            aria-hidden="true"
          />
          {{ formGenelHata }}
        </p>
      </form>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          text
          @click="yeniDialog = false"
        />
        <Button
          :label="t('virman.olustur')"
          icon="pi pi-check"
          :loading="olusturuluyor"
          :disabled="yetersizBakiye || Boolean(dovizEngelMetni)"
          data-test="virman-olustur"
          @click="olustur"
        />
      </template>
    </AppDialog>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted, onBeforeUnmount } from 'vue'
import { useI18n } from 'vue-i18n'
import { virmanAPI, cariHesapAPI, bankaAPI, kasaAPI, dovizAPI } from '../api/index.js'
import { unwrapList } from '../api/utils/unwrap.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { useAuthStore } from '../stores/authStore.js'
import KpiKart from '../components/KpiKart.vue'
import AppDialog from '../components/AppDialog.vue'
import EmptyState from '../components/EmptyState.vue'
import FormField from '../components/FormField.vue'
import {
  formatCurrency,
  formatDoviz,
  formatDovizKur,
  formatKur,
  formatTarih,
  formatTarihSaat,
  getLocalDateString
} from '../utils/format.js'
import { dovizliMi, paraBirimiNormalize } from '../utils/paraBirimi.js'

const { t } = useI18n()
const toastBildirim = useToastBildirim()
const authStore = useAuthStore()

// Yazma yetkisi: Kasa/Tahsilat ekranlariyla ayni kapı (403 onlenir).
const yazabilir = computed(
  () =>
    authStore.isAdmin ||
    authStore.kullanici?.role === 'MUHASEBE' ||
    authStore.hasPermission('FINANS_WRITE')
)

// ---- Etiketler ----
const TUR_ANAHTAR = {
  CARI_CARI: 'turCariCari',
  CARI_BANKA: 'turCariBanka',
  CARI_KASA: 'turCariKasa',
  BANKA_CARI: 'turBankaCari',
  KASA_CARI: 'turKasaCari',
  BANKA_BANKA: 'turBankaBanka',
  BANKA_KASA: 'turBankaKasa',
  KASA_BANKA: 'turKasaBanka',
  KASA_KASA: 'turKasaKasa'
}

const DURUM_ANAHTAR = {
  TAMAMLANDI: 'durumTamamlandi',
  ONAY_BEKLIYOR: 'durumOnayBekliyor',
  REDDEDILDI: 'durumReddedildi',
  IPTAL: 'durumIptal'
}

const HESAP_TUR_ANAHTAR = {
  CARI: 'turCari',
  BANKA: 'turBanka',
  KASA: 'turKasa'
}

const turEtiketi = (tur) => (TUR_ANAHTAR[tur] ? t(`virman.${TUR_ANAHTAR[tur]}`) : tur || '-')
const turSeverity = (tur) => (tur === 'BANKA_BANKA' ? 'warn' : 'info')
const durumEtiketi = (durum) =>
  DURUM_ANAHTAR[durum] ? t(`virman.${DURUM_ANAHTAR[durum]}`) : durum || '-'
const durumSeverity = (durum) =>
  ({ TAMAMLANDI: 'success', ONAY_BEKLIYOR: 'warn', REDDEDILDI: 'danger', IPTAL: 'secondary' })[durum] ||
  'secondary'
const hesapTurEtiketi = (tur) =>
  HESAP_TUR_ANAHTAR[tur] ? t(`virman.${HESAP_TUR_ANAHTAR[tur]}`) : tur || '-'

// ---- Özet / KPI ----
const ozet = ref({
  toplamAdet: 0,
  toplamTutar: 0,
  bugunAdet: 0,
  bugunTutar: 0,
  onayBekleyenAdet: 0,
  iptalAdet: 0,
  turDagilimi: {}
})
const ozetYuklendi = ref(false)
const ozetIskelet = computed(() => !ozetYuklendi.value)

const ozetYukle = async () => {
  try {
    const r = await virmanAPI.ozet()
    ozet.value = { ...ozet.value, ...(r.data || {}) }
  } catch {
    /* ozet alinamazsa mevcut degerler korunur */
  } finally {
    ozetYuklendi.value = true
  }
}

// ---- Filtreler ----
const q = ref('')
const tur = ref('TUMU')
const durum = ref('TUMU')
const baslangic = ref(null)
const bitis = ref(null)
const sayfa = ref(0)
const boyut = ref(25)
let aramaZaman = null

const turFiltreSecenekleri = computed(() => [
  { value: 'TUMU', label: t('virman.tumu') },
  ...Object.keys(TUR_ANAHTAR).map((deger) => ({
    value: deger,
    label: t(`virman.${TUR_ANAHTAR[deger]}`)
  }))
])

const durumFiltreSecenekleri = computed(() => [
  { value: 'TUMU', label: t('virman.tumu') },
  ...Object.keys(DURUM_ANAHTAR).map((deger) => ({
    value: deger,
    label: t(`virman.${DURUM_ANAHTAR[deger]}`)
  }))
])

const filtreVar = computed(
  () =>
    !!q.value?.trim() ||
    tur.value !== 'TUMU' ||
    durum.value !== 'TUMU' ||
    !!baslangic.value ||
    !!bitis.value
)

const filtreParams = () => {
  const p = {}
  if (q.value?.trim()) p.q = q.value.trim()
  if (tur.value && tur.value !== 'TUMU') p.tur = tur.value
  if (durum.value && durum.value !== 'TUMU') p.durum = durum.value
  if (baslangic.value) p.baslangic = getLocalDateString(baslangic.value)
  if (bitis.value) p.bitis = getLocalDateString(bitis.value)
  return p
}

// ---- Liste ----
const list = ref([])
const toplam = ref(0)
const yukleniyor = ref(false)
const listeHata = ref(null)
const listeIskelet = computed(() => yukleniyor.value && !list.value.length)

const listeYukle = async () => {
  yukleniyor.value = true
  listeHata.value = null
  try {
    const r = await virmanAPI.liste({
      ...filtreParams(),
      page: sayfa.value,
      size: boyut.value
    })
    list.value = r.data?.content || []
    toplam.value = r.data?.totalElements ?? list.value.length
  } catch (err) {
    list.value = []
    toplam.value = 0
    listeHata.value = err?.response?.data?.message || t('virman.listeHata')
    toastBildirim.hata(listeHata.value)
  } finally {
    yukleniyor.value = false
  }
}

const canliDuyuru = computed(() => {
  if (yukleniyor.value) return ''
  return t('virman.kayitDuyuru', { gorunen: list.value.length, toplam: toplam.value })
})

const filtreDegisti = () => {
  sayfa.value = 0
  listeYukle()
}

const aramaDegisti = () => {
  if (aramaZaman) clearTimeout(aramaZaman)
  aramaZaman = setTimeout(filtreDegisti, 300)
}

const tarihSec = (alan, deger) => {
  if (alan === 'baslangic') baslangic.value = deger
  else bitis.value = deger
  filtreDegisti()
}

const filtreTemizle = () => {
  q.value = ''
  tur.value = 'TUMU'
  durum.value = 'TUMU'
  baslangic.value = null
  bitis.value = null
  sayfa.value = 0
  listeYukle()
}

const sayfaDegisti = (e) => {
  sayfa.value = e.page
  boyut.value = e.rows
  listeYukle()
}

const yenile = () => {
  ozetYukle()
  listeYukle()
  hesaplariYukle()
}

const emptyActionLabel = computed(() => {
  if (filtreVar.value) return t('virman.filtreTemizle')
  return yazabilir.value ? t('virman.yeniVirman') : ''
})

const emptyAction = () => {
  if (filtreVar.value) filtreTemizle()
  else if (yazabilir.value) yeniAc()
}

const satirTiklandi = (event) => {
  if (event?.data) detayAc(event.data)
}

// ---- Hesaplar ----
const cariler = ref([])
const bankalar = ref([])
const kasalar = ref([])

const hesaplariYukle = async () => {
  const [c, b, k] = await Promise.allSettled([
    cariHesapAPI.getAll({ size: 500 }),
    bankaAPI.getAll(),
    kasaAPI.getAll()
  ])
  cariler.value = c.status === 'fulfilled' ? unwrapList(c.value) : []
  bankalar.value = b.status === 'fulfilled' ? unwrapList(b.value) : []
  kasalar.value = k.status === 'fulfilled' ? unwrapList(k.value) : []
}

const hesapListesi = (hesapTuru) => {
  if (hesapTuru === 'CARI') return cariler.value
  if (hesapTuru === 'BANKA') return bankalar.value
  if (hesapTuru === 'KASA') return kasalar.value
  return []
}

const hesapBul = (hesapTuru, id) => {
  if (id == null) return null
  return hesapListesi(hesapTuru).find((h) => h.id === id) || null
}

// ---- Dovizli hesap gosterimi ----
// Dovizli hesapta ana tutar doviz + kod, TL karsiligi da yaninda gosterilir.
const hesapEtiketi = (h) => {
  if (!h) return ''
  const pb = paraBirimiNormalize(h.paraBirimi)
  if (pb !== 'TRY') {
    return `${h.ad} (${pb}) — ${formatDoviz(h.dovizBakiye, pb)} / ${formatCurrency(h.bakiye)}`
  }
  return `${h.ad} · ${formatCurrency(h.bakiye)}`
}

// Liste/detay tutar hucresinde doviz karsiligi: "10,00 USD @ 34,50".
const virmanDovizMetni = (kayit) => {
  if (!kayit || paraBirimiNormalize(kayit.paraBirimi) === 'TRY') return ''
  const dovizVar = kayit.dovizTutar !== null && kayit.dovizTutar !== undefined
  const kurVar = kayit.kur !== null && kayit.kur !== undefined && kayit.kur !== ''
  if (dovizVar) return formatDovizKur(kayit.dovizTutar, kayit.paraBirimi, kurVar ? kayit.kur : null)
  if (kurVar) return `@ ${formatKur(kayit.kur)}`
  return ''
}

// Guncel satis kurlari (onizleme amacli; alinamazsa yalniz bilgi notu kalir).
const dovizKurlari = ref([])
const kurlariYukle = async () => {
  const istek = dovizAPI?.getKurlar || dovizAPI?.kurlar
  if (typeof istek !== 'function') return
  try {
    const r = await istek()
    const veri = r?.data
    if (Array.isArray(veri)) dovizKurlari.value = veri
    else if (Array.isArray(veri?.content)) dovizKurlari.value = veri.content
    else dovizKurlari.value = []
  } catch {
    dovizKurlari.value = []
  }
}
const satisKuru = (pb) => {
  const kod = paraBirimiNormalize(pb)
  const kayit = dovizKurlari.value.find(
    (k) => String(k?.dovizKodu || k?.kod || '').toUpperCase() === kod
  )
  const deger = Number(kayit?.satisKuru ?? kayit?.satis)
  return Number.isFinite(deger) && deger > 0 ? deger : 0
}

// ---- Detay ----
const detayDialog = ref(false)
const detayKayit = ref(null)

const detayAc = (kayit) => {
  detayKayit.value = kayit
  detayDialog.value = true
}

const detayIptalBilgisiVar = computed(() => {
  const k = detayKayit.value
  return !!(
    k &&
    (k.durum === 'IPTAL' || k.iptalTarihi || k.iptalNedeni || k.iptalEdenId != null)
  )
})

const detayNotu = computed(() => {
  const k = detayKayit.value
  if (!k || k.tur !== 'BANKA_BANKA') return ''
  if (k.durum === 'TAMAMLANDI') return t('virman.iptalBankaBankaIpucu')
  if (k.durum === 'ONAY_BEKLIYOR') return t('virman.bankaBankaOnayNotu')
  return ''
})

// ---- İptal ----
const iptalDialog = ref(false)
const iptalHedef = ref(null)
const iptalGerekce = ref('')
const iptalHata = ref('')
const iptalEdiliyor = ref(false)

const iptalEdilebilir = (kayit) => {
  if (!kayit) return false
  if (kayit.durum === 'IPTAL') return false
  return !(kayit.tur === 'BANKA_BANKA' && kayit.durum === 'TAMAMLANDI')
}

const iptalEngelliIpucu = (kayit) =>
  !!kayit && kayit.tur === 'BANKA_BANKA' && kayit.durum === 'TAMAMLANDI'

const iptalIpucu = (kayit) =>
  iptalEngelliIpucu(kayit) ? t('virman.iptalBankaBankaIpucu') : t('virman.iptal')

const iptalAc = (kayit) => {
  if (!iptalEdilebilir(kayit)) return
  iptalHedef.value = kayit
  iptalGerekce.value = ''
  iptalHata.value = ''
  iptalDialog.value = true
}

const iptalKaydet = async () => {
  if (iptalEdiliyor.value) return
  if (!iptalHedef.value) return
  const gerekce = (iptalGerekce.value || '').trim()
  if (gerekce.length < 3) {
    iptalHata.value = t('virman.iptalGerekceKisa')
    return
  }
  iptalHata.value = ''
  iptalEdiliyor.value = true
  try {
    await virmanAPI.iptal(iptalHedef.value.id, { gerekce })
    toastBildirim.basarili(t('virman.iptalEdildi'))
    iptalDialog.value = false
    await Promise.allSettled([listeYukle(), ozetYukle(), hesaplariYukle()])
  } catch (err) {
    const mesaj = err?.response?.data?.message || err?.message || t('virman.iptalHata')
    iptalHata.value = mesaj
    toastBildirim.hata(mesaj)
  } finally {
    iptalEdiliyor.value = false
  }
}

// ---- Yeni virman ----
const hesapTurSecenekleri = computed(() => [
  { value: 'CARI', label: t('virman.turCari') },
  { value: 'BANKA', label: t('virman.turBanka') },
  { value: 'KASA', label: t('virman.turKasa') }
])

const yeniDialog = ref(false)
const denendi = ref(false)
const olusturuluyor = ref(false)
const formGenelHata = ref('')

const bosForm = () => ({
  kaynakTur: 'CARI',
  kaynakId: null,
  hedefTur: 'BANKA',
  hedefId: null,
  tutar: null,
  tarih: new Date(),
  valorTarihi: null,
  aciklama: ''
})
const form = ref(bosForm())

const kaynakHesapSecenekleri = computed(() =>
  hesapListesi(form.value.kaynakTur).map((h) => ({
    value: h.id,
    label: hesapEtiketi(h)
  }))
)

const hedefHesapSecenekleri = computed(() => {
  const kaynakAyniTurdan = form.value.kaynakTur === form.value.hedefTur
  return hesapListesi(form.value.hedefTur)
    .filter((h) => !kaynakAyniTurdan || h.id !== form.value.kaynakId)
    .map((h) => ({
      value: h.id,
      label: hesapEtiketi(h)
    }))
})

const kaynakHesap = computed(() => hesapBul(form.value.kaynakTur, form.value.kaynakId))
const hedefHesap = computed(() => hesapBul(form.value.hedefTur, form.value.hedefId))
const kaynakDovizli = computed(() => dovizliMi(kaynakHesap.value))
const hedefDovizli = computed(() => dovizliMi(hedefHesap.value))
const dovizliTarafVar = computed(() => kaynakDovizli.value || hedefDovizli.value)

const ayniHesap = computed(
  () =>
    form.value.kaynakId != null &&
    form.value.hedefId != null &&
    form.value.kaynakTur === form.value.hedefTur &&
    form.value.kaynakId === form.value.hedefId
)

const transferTuru = computed(() => `${form.value.kaynakTur}_${form.value.hedefTur}`)

// Yon semantigi:
// - CARI_CARI: kaynak -, hedef +
// - CARI -> BANKA/KASA: iki taraf + (TAHSILAT)
// - BANKA/KASA -> CARI: iki taraf - (ODEME)
// - BANKA/KASA -> BANKA/KASA: kaynak -, hedef +
const kaynakYon = computed(() =>
  form.value.kaynakTur === 'CARI' && form.value.hedefTur !== 'CARI' ? 1 : -1
)
const hedefYon = computed(() =>
  form.value.kaynakTur !== 'CARI' && form.value.hedefTur === 'CARI' ? -1 : 1
)

const tutar = computed(() => {
  const v = Number(form.value.tutar)
  return Number.isFinite(v) && v > 0 ? v : 0
})

const kaynakSonrasi = computed(() => {
  if (!kaynakHesap.value) return 0
  return Number(kaynakHesap.value.bakiye || 0) + kaynakYon.value * tutar.value
})

const hedefSonrasi = computed(() => {
  if (!hedefHesap.value) return 0
  return Number(hedefHesap.value.bakiye || 0) + hedefYon.value * tutar.value
})

const yetersizBakiye = computed(() => {
  if (!kaynakHesap.value) return false
  if (form.value.kaynakTur !== 'BANKA' && form.value.kaynakTur !== 'KASA') return false
  if (kaynakYon.value >= 0) return false
  // Dovizli kaynakta TL bakiye karsilastirmasi yaniltici olur; kontrol backend'e kalir.
  if (kaynakDovizli.value) return false
  return tutar.value > 0 && Number(kaynakHesap.value.bakiye || 0) < tutar.value
})

// Dovizli transfer kurallari: BANKA_BANKA dovizli desteklenmez; CARI disi
// taraflarin para birimleri farkliysa transfer desteklenmez.
const dovizEngelMetni = computed(() => {
  const kaynak = kaynakHesap.value
  const hedef = hedefHesap.value
  if (!kaynak || !hedef) return ''
  if (transferTuru.value === 'BANKA_BANKA' && (kaynakDovizli.value || hedefDovizli.value)) {
    return t('virman.bankaBankaDovizDesteklenmiyor')
  }
  if (form.value.kaynakTur !== 'CARI' && form.value.hedefTur !== 'CARI') {
    if (paraBirimiNormalize(kaynak.paraBirimi) !== paraBirimiNormalize(hedef.paraBirimi)) {
      return t('virman.farkliParaBirimiDesteklenmiyor')
    }
  }
  return ''
})

// Onizleme: dovizli tarafta TL tutarin guncel satis kuruyla doviz karsiligi.
const dovizKarsiligiMetni = (hesap) => {
  if (!hesap || !dovizliMi(hesap) || tutar.value <= 0) return ''
  const pb = paraBirimiNormalize(hesap.paraBirimi)
  const kurDegeri = satisKuru(pb)
  if (!kurDegeri) return ''
  return `≈ ${formatDoviz(tutar.value / kurDegeri, pb)}`
}
const kaynakDovizKarsiligi = computed(() => dovizKarsiligiMetni(kaynakHesap.value))
const hedefDovizKarsiligi = computed(() => dovizKarsiligiMetni(hedefHesap.value))

const tutarOndalikFazla = computed(() => {
  const v = form.value.tutar
  if (v == null || v === '') return false
  const metin = String(v)
  if (/e[-+]/i.test(metin)) return true
  const parca = metin.split('.')
  return parca.length > 1 && parca[1].length > 2
})

const tutarGecerli = computed(() => {
  const v = form.value.tutar
  if (v == null || v === '' || Number.isNaN(Number(v))) return false
  return Number(v) > 0 && !tutarOndalikFazla.value
})

const tutarHatasi = computed(() => {
  if (!denendi.value) return ''
  const v = form.value.tutar
  if (v == null || v === '' || Number.isNaN(Number(v))) return t('virman.tutarZorunlu')
  if (Number(v) <= 0) return t('virman.tutarGecerli')
  if (tutarOndalikFazla.value) return t('virman.tutarOndalik')
  return ''
})

const formHatalar = computed(() => {
  if (!denendi.value) return {}
  const h = {}
  if (form.value.kaynakId == null) h.kaynak = t('virman.kaynakHesapZorunlu')
  if (form.value.hedefId == null) h.hedef = t('virman.hedefHesapZorunlu')
  else if (ayniHesap.value) h.hedef = t('virman.ayniHesapHata')
  if (tutarHatasi.value) h.tutar = tutarHatasi.value
  if (!form.value.tarih) h.tarih = t('virman.tarihZorunlu')
  return h
})

const formGecerli = computed(
  () =>
    form.value.kaynakId != null &&
    form.value.hedefId != null &&
    !!form.value.kaynakTur &&
    !!form.value.hedefTur &&
    !ayniHesap.value &&
    !!form.value.tarih &&
    tutarGecerli.value &&
    !yetersizBakiye.value &&
    !dovizEngelMetni.value
)

const yonBilgisi = computed(() => {
  const turDegeri = transferTuru.value
  if (turDegeri === 'CARI_CARI') return t('virman.yonMahsup')
  if (turDegeri === 'CARI_BANKA' || turDegeri === 'CARI_KASA') return t('virman.yonTahsilat')
  if (turDegeri === 'BANKA_CARI' || turDegeri === 'KASA_CARI') return t('virman.yonOdeme')
  if (turDegeri === 'BANKA_BANKA') return t('virman.bankaBankaOnayNotu')
  return t('virman.yonTransfer')
})

const aciklamaUzunluk = computed(() => (form.value.aciklama || '').length)

const yeniAc = () => {
  form.value = bosForm()
  denendi.value = false
  formGenelHata.value = ''
  yeniDialog.value = true
  kurlariYukle()
}

watch(
  () => [form.value.kaynakId, form.value.hedefId],
  () => {
    if (dovizliTarafVar.value && !dovizKurlari.value.length) kurlariYukle()
  }
)

watch(
  () => form.value.kaynakTur,
  (yeni, eski) => {
    if (yeni === eski) return
    form.value.kaynakId = null
  }
)

watch(
  () => form.value.hedefTur,
  (yeni, eski) => {
    if (yeni === eski) return
    form.value.hedefId = null
  }
)

watch(
  () => [form.value.kaynakTur, form.value.kaynakId],
  () => {
    if (
      form.value.kaynakId != null &&
      form.value.hedefId != null &&
      form.value.kaynakTur === form.value.hedefTur &&
      form.value.kaynakId === form.value.hedefId
    ) {
      form.value.hedefId = null
    }
  }
)

const olustur = async () => {
  if (olusturuluyor.value) return
  denendi.value = true
  formGenelHata.value = ''
  if (dovizEngelMetni.value) {
    toastBildirim.uyari(dovizEngelMetni.value)
    return
  }
  if (!formGecerli.value) {
    if (yetersizBakiye.value) toastBildirim.uyari(t('virman.yetersizBakiyeUyari'))
    else toastBildirim.uyari(t('virman.formGecersiz'))
    return
  }
  olusturuluyor.value = true
  try {
    const tarihStr = getLocalDateString(form.value.tarih)
    const payload = {
      kaynakTur: form.value.kaynakTur,
      kaynakId: form.value.kaynakId,
      hedefTur: form.value.hedefTur,
      hedefId: form.value.hedefId,
      tutar: Number(form.value.tutar),
      tarih: tarihStr,
      valorTarihi: form.value.valorTarihi
        ? getLocalDateString(form.value.valorTarihi)
        : tarihStr,
      aciklama: (form.value.aciklama || '').trim().slice(0, 500) || null
    }
    const r = await virmanAPI.olustur(payload)
    const durum = r?.data?.durum
    toastBildirim.basarili(
      durum === 'ONAY_BEKLIYOR' ? t('virman.onayBekliyorBasarili') : t('virman.olusturuldu')
    )
    yeniDialog.value = false
    await Promise.allSettled([listeYukle(), ozetYukle(), hesaplariYukle()])
  } catch (err) {
    const mesaj = err?.response?.data?.message || err?.message || t('virman.olusturmaHata')
    formGenelHata.value = mesaj
    toastBildirim.hata(mesaj)
  } finally {
    olusturuluyor.value = false
  }
}

onMounted(() => {
  ozetYukle()
  listeYukle()
  hesaplariYukle()
})

onBeforeUnmount(() => {
  if (aramaZaman) clearTimeout(aramaZaman)
})
</script>

<style scoped>
.virman-sayfasi {
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-6);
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
.kpi-satiri {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(170px, 1fr));
  gap: var(--space-5);
}
.kpi-iskelet {
  min-width: 0;
}
.virman-arac {
  margin-bottom: 0;
}
.virman-arac .arac-secim {
  min-width: 140px;
}
.virman-arac .arac-tarih {
  min-width: 170px;
}
.filtre-arama {
  min-width: 220px;
  max-width: 320px;
  flex: 1 1 220px;
}
.arac-bosluk {
  flex: 1 1 auto;
}
.tablo-iskelet {
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  padding: var(--space-4);
  box-shadow: var(--elev-1);
}
.virman-masa {
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  padding: var(--space-4);
  box-shadow: var(--elev-1);
}
.akis-hucre {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: var(--space-2);
  font-size: var(--font-md);
  color: var(--text-primary);
  min-width: 0;
}
.akis-hesap {
  display: inline-flex;
  align-items: baseline;
  gap: var(--space-1);
  min-width: 0;
  overflow-wrap: anywhere;
}
.akis-tur {
  color: var(--text-muted);
  font-size: var(--font-xs);
  font-weight: 600;
}
.akis-ok {
  color: var(--text-muted);
  font-size: var(--font-xs);
  flex-shrink: 0;
}
.islem-grup {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
}
.virman-mobil {
  display: none;
}
.liste-bos-kart {
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  box-shadow: var(--elev-1);
}
.virman-mobil-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  padding: var(--space-5);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-card);
  box-shadow: var(--elev-1);
}
.mobil-ust,
.mobil-alt {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.mobil-ust strong {
  font-size: var(--font-lg);
  overflow-wrap: anywhere;
}
.mobil-satir {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.mobil-tarih {
  font-size: var(--font-xs);
  color: var(--text-secondary);
}
.mobil-alt strong {
  font-size: var(--font-lg);
  color: var(--text-primary);
}
.mobil-tutar {
  display: inline-flex;
  flex-direction: column;
  gap: 2px;
}
.doviz-alt {
  display: block;
  margin-top: 2px;
  font-size: var(--font-xs);
  font-weight: 400;
  color: var(--text-muted);
  font-variant-numeric: tabular-nums;
}
.iptal-ipucu {
  display: flex;
  align-items: flex-start;
  gap: var(--space-2);
  margin: 0;
  font-size: var(--font-xs);
  line-height: 1.45;
  color: var(--warning-text);
}
.virman-form {
  display: flex;
  flex-direction: column;
  gap: var(--space-5);
}
.virman-form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-2) var(--space-6);
}
.virman-form-grid :deep(.form-field) {
  margin-bottom: 0;
}
.virman-aciklama-alan {
  grid-column: 1 / -1;
}
.karakter-sayaci {
  display: block;
  text-align: right;
  font-size: var(--font-xs);
  color: var(--text-muted);
  margin-top: var(--space-1);
}
.virman-onizleme {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
  gap: var(--space-5);
  padding: var(--space-5);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-secondary);
}
.onizleme-blok {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  min-width: 0;
}
.onizleme-baslik {
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.onizleme-satir {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  font-size: var(--font-md);
  color: var(--text-secondary);
}
.onizleme-satir strong {
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
}
.pozitif {
  color: var(--success-text) !important;
}
.negatif {
  color: var(--danger-text) !important;
}
.virman-yon-notu {
  display: flex;
  align-items: flex-start;
  gap: var(--space-2);
  margin: 0;
  padding: var(--space-3) var(--space-4);
  border-radius: var(--radius-md);
  background: var(--info-soft);
  color: var(--info-text);
  font-size: var(--font-md);
  line-height: 1.5;
}
.virman-uyari {
  display: flex;
  align-items: flex-start;
  gap: var(--space-2);
  margin: 0;
  padding: var(--space-3) var(--space-4);
  border-radius: var(--radius-md);
  background: var(--danger-soft);
  color: var(--danger-text);
  font-size: var(--font-md);
  line-height: 1.5;
}
.detay-liste {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
  gap: var(--space-3) var(--space-6);
  margin: 0;
}
.detay-satir {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  padding-bottom: var(--space-3);
  border-bottom: 1px solid var(--border);
  min-width: 0;
}
.detay-satir dt {
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  color: var(--text-muted);
}
.detay-satir dd {
  margin: 0;
  font-size: var(--font-md);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.dialog-metin {
  margin: 0;
  font-size: var(--font-md);
  line-height: 1.5;
  color: var(--text-secondary);
}
.dialog-ozet {
  margin: 0;
  padding: var(--space-3) var(--space-4);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
  color: var(--text-primary);
  font-size: var(--font-md);
  font-variant-numeric: tabular-nums;
}
.muted {
  color: var(--text-muted);
}
.w-full {
  width: 100% !important;
}

@media (max-width: 768px) {
  .virman-masa {
    display: none;
  }
  .virman-mobil {
    display: flex;
    flex-direction: column;
    gap: var(--space-3);
  }
  .virman-arac .arac-secim,
  .virman-arac .arac-tarih,
  .virman-arac .filtre-arama {
    flex: 1 1 100%;
    max-width: none;
    min-width: 0;
  }
  .virman-arac .arac-bosluk {
    display: none;
  }
}
@media (max-width: 640px) {
  .virman-form-grid {
    grid-template-columns: 1fr;
  }
}
</style>
