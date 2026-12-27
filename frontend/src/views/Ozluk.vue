<template>
  <div class="oz-sayfa">
    <PageHeader
      :title="t('ozluk.title')"
      :description="t('ozluk.subtitle')"
      icon="pi pi-folder-plus"
    >
      <template #actions>
        <Button
          v-if="yazabilir && ustAksiyon"
          :label="t(ustAksiyon.labelKey)"
          :icon="ustAksiyon.icon"
          :data-test="ustAksiyon.test"
          @click="ustAksiyon.calistir()"
        />
      </template>
    </PageHeader>

    <!-- Sekmeler -->
    <div
      class="oz-sekmeler"
      role="tablist"
      :aria-label="t('ozluk.title')"
    >
      <button
        v-for="sekme in sekmeler"
        :id="`ozluk-tab-${sekme.id}`"
        :key="sekme.id"
        type="button"
        role="tab"
        class="oz-sekme"
        :class="{ 'oz-sekme--aktif': aktifSekme === sekme.id }"
        :aria-selected="aktifSekme === sekme.id ? 'true' : 'false'"
        :aria-controls="`ozluk-panel-${sekme.id}`"
        :tabindex="aktifSekme === sekme.id ? 0 : -1"
        :data-test="`ozluk-tab-${sekme.id}`"
        @click="sekmeSec(sekme.id)"
        @keydown.right.prevent="sekmeKaydir(1)"
        @keydown.left.prevent="sekmeKaydir(-1)"
      >
        <i
          :class="sekme.icon"
          aria-hidden="true"
        />
        <span>{{ t(sekme.labelKey) }}</span>
      </button>
    </div>

    <!-- KPI -->
    <div
      v-if="ozetHata"
      class="oz-hata"
      role="alert"
      data-test="ozluk-ozet-hata"
    >
      <i
        class="pi pi-exclamation-triangle"
        aria-hidden="true"
      />
      <span>{{ ozetHata }}</span>
      <Button
        :label="t('common.tekrarDene')"
        icon="pi pi-refresh"
        size="small"
        outlined
        @click="ozetYukle"
      />
    </div>
    <div
      v-else-if="ozetYukleniyor && !ozet"
      class="oz-kpi-grid"
      aria-hidden="true"
      data-test="ozluk-kpi-iskelet"
    >
      <div
        v-for="i in 8"
        :key="i"
      >
        <SkeletonLoader height="86px" />
      </div>
    </div>
    <div
      v-else
      class="oz-kpi-grid"
      data-test="ozluk-kpi"
    >
      <KpiKart
        :baslik="t('ozluk.kpiDosya')"
        :deger="ozet?.dosyaSayisi ?? 0"
        icon="pi pi-folder"
        ton="vurgu"
        :para-birimi="false"
        data-test="kpi-dosya"
      />
      <KpiKart
        :baslik="t('ozluk.kpiAktifDosya')"
        :deger="ozet?.aktifDosya ?? 0"
        icon="pi pi-check-circle"
        ton="basari"
        :para-birimi="false"
        data-test="kpi-aktif-dosya"
      />
      <KpiKart
        :baslik="t('ozluk.kpiBelge')"
        :deger="ozet?.belgeSayisi ?? 0"
        icon="pi pi-file"
        ton="bilgi"
        :para-birimi="false"
        data-test="kpi-belge"
      />
      <KpiKart
        :baslik="t('ozluk.kpiEksikBelge')"
        :deger="ozet?.eksikBelge ?? 0"
        icon="pi pi-exclamation-circle"
        ton="tehlike"
        :para-birimi="false"
        data-test="kpi-eksik-belge"
      />
      <KpiKart
        :baslik="t('ozluk.kpiYaklasan')"
        :deger="ozet?.suresiYaklasan ?? 0"
        icon="pi pi-clock"
        ton="uyari"
        :para-birimi="false"
        data-test="kpi-yaklasan"
      />
      <KpiKart
        :baslik="t('ozluk.kpiDolan')"
        :deger="ozet?.suresiDolan ?? 0"
        icon="pi pi-calendar-times"
        ton="tehlike"
        :para-birimi="false"
        data-test="kpi-dolan"
      />
      <KpiKart
        :baslik="t('ozluk.kpiAcikGorev')"
        :deger="ozet?.acikGorev ?? 0"
        icon="pi pi-list-check"
        ton="bilgi"
        :para-birimi="false"
        data-test="kpi-acik-gorev"
      />
      <KpiKart
        :baslik="t('ozluk.kpiAyrildi')"
        :deger="ozet?.ayrildi ?? 0"
        icon="pi pi-user-minus"
        ton="notr"
        :para-birimi="false"
        data-test="kpi-ayrildi"
      >
        <template #alt>
          {{ t('ozluk.kpiBuAyAyrilan', { sayi: ozet?.buAyAyrilan ?? 0 }) }}
        </template>
      </KpiKart>
    </div>

    <!-- ================= DOSYALAR ================= -->
    <section
      v-if="aktifSekme === 'dosyalar'"
      id="ozluk-panel-dosyalar"
      class="oz-panel"
      role="tabpanel"
      aria-labelledby="ozluk-tab-dosyalar"
    >
      <div class="oz-filtreler oz-filtreler--iki">
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="dosya-filtre-arama"
          >{{ t('ozluk.filtreAra') }}</label>
          <span class="filtre-girdi">
            <i
              class="pi pi-search"
              aria-hidden="true"
            />
            <InputText
              id="dosya-filtre-arama"
              v-model="dosyaFiltre.q"
              class="w-full"
              :placeholder="t('ozluk.dosyaAraPlaceholder')"
              data-test="dosya-filtre-arama"
            />
          </span>
        </div>
        <div class="filtre-alan">
          <label
            class="filtre-etiket"
            for="dosya-filtre-durum"
          >{{ t('ozluk.durum') }}</label>
          <Select
            v-model="dosyaFiltre.durum"
            input-id="dosya-filtre-durum"
            :aria-label="t('ozluk.durum')"
            :options="dosyaDurumFiltreSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            data-test="dosya-filtre-durum"
            @change="dosyaFiltreDegisti"
          />
        </div>
        <div class="filtre-alan filtre-alan--temizle">
          <Button
            :label="t('ozluk.filtreTemizle')"
            icon="pi pi-filter-slash"
            text
            size="small"
            data-test="dosya-filtre-temizle"
            @click="dosyaFiltreTemizle"
          />
        </div>
      </div>

      <div
        v-if="dosyaHata"
        class="oz-hata"
        role="alert"
        data-test="dosya-list-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ dosyaHata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="dosyalarYukle"
        />
      </div>
      <div
        v-else-if="dosyaYukleniyor && !dosyalar.length"
        class="oz-iskelet"
        aria-hidden="true"
      >
        <SkeletonLoader
          v-for="i in 3"
          :key="i"
          :count="1"
          height="80px"
        />
      </div>
      <EmptyState
        v-else-if="!dosyalar.length"
        yuzey
        icon="pi pi-folder"
        :message="t('ozluk.dosyaListeBos')"
        :sub-message="t('ozluk.dosyaListeBosAlt')"
        data-test="dosya-liste-bos"
      />
      <template v-else>
        <div class="oz-tablo-alan">
          <table
            class="oz-tablo"
            data-test="dosya-listesi"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('ozluk.dosyaNo') }}
                </th>
                <th scope="col">
                  {{ t('ozluk.personel') }}
                </th>
                <th scope="col">
                  {{ t('ozluk.iseGiris') }}
                </th>
                <th scope="col">
                  {{ t('ozluk.cikisTarihi') }}
                </th>
                <th scope="col">
                  {{ t('ozluk.durum') }}
                </th>
                <th
                  scope="col"
                  class="oz-sayi"
                >
                  {{ t('ozluk.belge') }}
                </th>
                <th
                  scope="col"
                  class="oz-sayi"
                >
                  {{ t('ozluk.eksik') }}
                </th>
                <th
                  scope="col"
                  class="oz-sayi"
                >
                  {{ t('ozluk.acikGorev') }}
                </th>
                <th scope="col">
                  {{ t('common.actions') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="dosya in dosyalar"
                :key="dosya.id"
                :data-test="`dosya-satir-${dosya.id}`"
              >
                <td>
                  <span class="oz-no">{{ dosya.dosyaNo || '-' }}</span>
                </td>
                <td>
                  <span class="oz-hucre-ana">{{ dosya.personelAd || '-' }}</span>
                  <span
                    v-if="dosya.departman || dosya.pozisyon"
                    class="oz-hucre-alt"
                  >{{ [dosya.departman, dosya.pozisyon].filter(Boolean).join(' · ') }}</span>
                </td>
                <td>{{ formatTarih(dosya.iseGirisTarihi) }}</td>
                <td>{{ formatTarih(dosya.cikisTarihi) }}</td>
                <td>
                  <Tag
                    :value="dosyaDurumEtiketi(dosya.durum)"
                    :severity="dosyaDurumSeverity(dosya.durum)"
                  />
                </td>
                <td class="oz-sayi">
                  {{ dosya.belgeSayisi ?? 0 }}
                </td>
                <td class="oz-sayi">
                  <span :class="{ 'oz-uyari-sayi': (dosya.eksikBelgeSayisi ?? 0) > 0 }">{{ dosya.eksikBelgeSayisi ?? 0 }}</span>
                </td>
                <td class="oz-sayi">
                  {{ dosya.acikGorevSayisi ?? 0 }}
                </td>
                <td>
                  <Button
                    :label="t('ozluk.detay')"
                    icon="pi pi-eye"
                    size="small"
                    outlined
                    :data-test="`dosya-detay-${dosya.id}`"
                    @click="dosyaDetayAc(dosya.id)"
                  />
                </td>
              </tr>
            </tbody>
          </table>
        </div>
        <div
          v-if="dosyaToplamSayfa > 1"
          class="oz-sayfalama"
          data-test="dosya-sayfalama"
        >
          <Button
            icon="pi pi-chevron-left"
            :aria-label="t('ozluk.sayfaOnceki')"
            outlined
            size="small"
            :disabled="dosyaSayfa <= 0"
            data-test="dosya-sayfa-onceki"
            @click="dosyaSayfaDegistir(dosyaSayfa - 1)"
          />
          <span class="sayfa-bilgi">
            {{ t('ozluk.sayfaBilgi', { sayfa: dosyaSayfa + 1, toplam: dosyaToplamSayfa }) }}
          </span>
          <Button
            icon="pi pi-chevron-right"
            :aria-label="t('ozluk.sayfaSonraki')"
            outlined
            size="small"
            :disabled="dosyaSayfa + 1 >= dosyaToplamSayfa"
            data-test="dosya-sayfa-sonraki"
            @click="dosyaSayfaDegistir(dosyaSayfa + 1)"
          />
        </div>
      </template>
    </section>

    <!-- ================= HATIRLATMALAR ================= -->
    <section
      v-else
      id="ozluk-panel-hatirlatmalar"
      class="oz-panel"
      role="tabpanel"
      aria-labelledby="ozluk-tab-hatirlatmalar"
      data-test="hatirlatmalar"
    >
      <div
        v-if="hatirlatmaHata"
        class="oz-hata"
        role="alert"
        data-test="hatirlatma-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ hatirlatmaHata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="hatirlatmalariYukle"
        />
      </div>
      <div
        v-else-if="hatirlatmaYukleniyor && !hatirlatmaYuklendi"
        class="oz-iskelet"
        aria-hidden="true"
      >
        <SkeletonLoader
          v-for="i in 2"
          :key="i"
          :count="1"
          height="120px"
        />
      </div>
      <EmptyState
        v-else-if="!hatirlatmalar.yaklasan.length && !hatirlatmalar.dolan.length"
        yuzey
        icon="pi pi-bell"
        :message="t('ozluk.hatirlatmaBos')"
        :sub-message="t('ozluk.hatirlatmaBosAlt')"
        data-test="hatirlatma-bos"
      />
      <template v-else>
        <h3 class="oz-bolum-baslik">
          {{ t('ozluk.hatirlatmaYaklasan') }}
        </h3>
        <div class="oz-tablo-alan">
          <table
            class="oz-tablo"
            data-test="hatirlatma-yaklasan-tablo"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('ozluk.personel') }}
                </th>
                <th scope="col">
                  {{ t('ozluk.belgeTuru') }}
                </th>
                <th scope="col">
                  {{ t('ozluk.belgeAdi') }}
                </th>
                <th scope="col">
                  {{ t('ozluk.gecerlilikTarihi') }}
                </th>
                <th
                  scope="col"
                  class="oz-sayi"
                >
                  {{ t('ozluk.kalanGun') }}
                </th>
                <th scope="col">
                  {{ t('ozluk.durum') }}
                </th>
                <th scope="col">
                  {{ t('common.actions') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="(item, i) in hatirlatmalar.yaklasan"
                :key="`y-${item.belgeId ?? i}`"
              >
                <td>{{ item.personelAd || '-' }}</td>
                <td>{{ belgeTuruEtiketi(item.tur) }}</td>
                <td>{{ item.ad || '-' }}</td>
                <td>{{ formatTarih(item.gecerlilikTarihi) }}</td>
                <td class="oz-sayi">
                  <span :class="{ 'oz-kalan--negatif': Number(item.kalanGun) < 0 }">
                    {{ kalanGunMetni(item.kalanGun) }}
                  </span>
                </td>
                <td>
                  <Tag
                    :value="belgeDurumEtiketi(item.durum)"
                    :severity="belgeDurumSeverity(item.durum)"
                  />
                </td>
                <td>
                  <Button
                    :label="t('ozluk.dosyayiAc')"
                    icon="pi pi-folder-open"
                    size="small"
                    outlined
                    :data-test="`hatirlatma-yaklasan-ac-${i}`"
                    @click="hatirlatmaDosyaAc(item.dosyaId)"
                  />
                </td>
              </tr>
              <tr v-if="!hatirlatmalar.yaklasan.length">
                <td colspan="7">
                  {{ t('ozluk.hatirlatmaYaklasanYok') }}
                </td>
              </tr>
            </tbody>
          </table>
        </div>

        <h3 class="oz-bolum-baslik">
          {{ t('ozluk.hatirlatmaDolan') }}
        </h3>
        <div class="oz-tablo-alan">
          <table
            class="oz-tablo"
            data-test="hatirlatma-dolan-tablo"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('ozluk.personel') }}
                </th>
                <th scope="col">
                  {{ t('ozluk.belgeTuru') }}
                </th>
                <th scope="col">
                  {{ t('ozluk.belgeAdi') }}
                </th>
                <th scope="col">
                  {{ t('ozluk.gecerlilikTarihi') }}
                </th>
                <th
                  scope="col"
                  class="oz-sayi"
                >
                  {{ t('ozluk.kalanGun') }}
                </th>
                <th scope="col">
                  {{ t('ozluk.durum') }}
                </th>
                <th scope="col">
                  {{ t('common.actions') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="(item, i) in hatirlatmalar.dolan"
                :key="`d-${item.belgeId ?? i}`"
              >
                <td>{{ item.personelAd || '-' }}</td>
                <td>{{ belgeTuruEtiketi(item.tur) }}</td>
                <td>{{ item.ad || '-' }}</td>
                <td>{{ formatTarih(item.gecerlilikTarihi) }}</td>
                <td class="oz-sayi">
                  <span :class="{ 'oz-kalan--negatif': Number(item.kalanGun) < 0 }">
                    {{ kalanGunMetni(item.kalanGun) }}
                  </span>
                </td>
                <td>
                  <Tag
                    :value="belgeDurumEtiketi(item.durum)"
                    :severity="belgeDurumSeverity(item.durum)"
                  />
                </td>
                <td>
                  <Button
                    :label="t('ozluk.dosyayiAc')"
                    icon="pi pi-folder-open"
                    size="small"
                    outlined
                    :data-test="`hatirlatma-dolan-ac-${i}`"
                    @click="hatirlatmaDosyaAc(item.dosyaId)"
                  />
                </td>
              </tr>
              <tr v-if="!hatirlatmalar.dolan.length">
                <td colspan="7">
                  {{ t('ozluk.hatirlatmaDolanYok') }}
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </template>
    </section>

    <!-- ================= YENI DOSYA FORM ================= -->
    <AppDialog
      v-model:visible="dosyaFormGorunur"
      :header="t('ozluk.yeniDosya')"
      size="md"
      data-test="dosya-form-dialog"
    >
      <form
        class="form-grid"
        novalidate
        data-test="dosya-form"
        @submit.prevent="dosyaKaydet"
      >
        <FormField
          :label="t('ozluk.personel')"
          :required="true"
          :error="dosyaFormHata.personelId"
        >
          <template #default="{ id, etiketId }">
            <Select
              v-model="dosyaForm.personelId"
              :input-id="id"
              :options="personelSecenekListesi"
              option-label="label"
              option-value="value"
              filter
              :placeholder="t('ozluk.personelSec')"
              :aria-labelledby="etiketId"
              class="w-full"
              data-test="dosya-personel"
              @filter="personelAra"
            />
          </template>
        </FormField>
        <FormField :label="t('ozluk.iseGiris')">
          <template #default="{ id }">
            <DatePicker
              v-model="dosyaForm.iseGirisTarihi"
              :input-id="id"
              date-format="dd.mm.yy"
              :aria-label="t('ozluk.iseGiris')"
              class="w-full"
              data-test="dosya-ise-giris"
            />
          </template>
        </FormField>
        <FormField :label="t('ozluk.notlar')">
          <template #default="{ id }">
            <Textarea
              :id="id"
              v-model="dosyaForm.notlar"
              rows="2"
              class="w-full"
              data-test="dosya-notlar"
            />
          </template>
        </FormField>
        <p
          v-if="dosyaFormHata.genel"
          class="alan-hata"
          role="alert"
          data-test="dosya-form-hata"
        >
          {{ dosyaFormHata.genel }}
        </p>
      </form>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="dosya-form-vazgec"
          @click="dosyaFormGorunur = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="dosyaKaydediliyor"
          data-test="dosya-kaydet"
          @click="dosyaKaydet"
        />
      </template>
    </AppDialog>

    <!-- ================= DOSYA DETAY ================= -->
    <AppDialog
      v-model:visible="dosyaDetay.gorunur"
      :header="t('ozluk.dosyaDetayBaslik')"
      size="xl"
      data-test="dosya-detay-dialog"
    >
      <div
        v-if="dosyaDetay.yukleniyor"
        class="oz-durum"
        role="status"
        aria-live="polite"
      >
        <i
          class="pi pi-spin pi-spinner"
          aria-hidden="true"
        />
        <span>{{ t('ozluk.dosyaDetayYukleniyor') }}</span>
      </div>
      <div
        v-else-if="dosyaDetay.hata"
        class="oz-hata"
        role="alert"
        data-test="dosya-detay-hata"
      >
        <span>{{ dosyaDetay.hata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="dosyaDetayYenile"
        />
      </div>
      <template v-else-if="dosyaDetay.dosya">
        <div class="oz-detay-ust">
          <div class="oz-etiketler">
            <span class="oz-no">{{ dosyaDetay.dosya.dosyaNo || '-' }}</span>
            <strong class="oz-ad">{{ dosyaDetay.dosya.personelAd || '-' }}</strong>
            <Tag
              :value="dosyaDurumEtiketi(dosyaDetay.dosya.durum)"
              :severity="dosyaDurumSeverity(dosyaDetay.dosya.durum)"
            />
          </div>
          <div class="oz-durum-aksiyonlar">
            <Button
              v-if="yazabilir && dosyaDetay.dosya.durum !== 'AYRILDI'"
              :label="t('ozluk.ayrilikIslemi')"
              icon="pi pi-user-minus"
              size="small"
              severity="danger"
              outlined
              data-test="dosya-ayrilik-btn"
              @click="ayrilikAc"
            />
          </div>
        </div>
        <div class="oz-kart-meta">
          <span
            v-if="dosyaDetay.dosya.departman || dosyaDetay.dosya.pozisyon"
            class="oz-meta"
          >
            <i
              class="pi pi-sitemap"
              aria-hidden="true"
            />
            {{ [dosyaDetay.dosya.departman, dosyaDetay.dosya.pozisyon].filter(Boolean).join(' · ') }}
          </span>
          <span class="oz-meta">
            <i
              class="pi pi-calendar"
              aria-hidden="true"
            />
            {{ t('ozluk.iseGiris') }}: {{ formatTarih(dosyaDetay.dosya.iseGirisTarihi) }}
          </span>
          <span
            v-if="dosyaDetay.dosya.cikisTarihi"
            class="oz-meta"
          >
            <i
              class="pi pi-calendar-times"
              aria-hidden="true"
            />
            {{ t('ozluk.cikisTarihi') }}: {{ formatTarih(dosyaDetay.dosya.cikisTarihi) }}
          </span>
        </div>

        <div
          class="oz-alt-sekmeler"
          role="tablist"
          :aria-label="t('ozluk.dosyaDetayBaslik')"
        >
          <button
            v-for="talt in detaySekmeleri"
            :id="`ozluk-detay-tab-${talt.id}`"
            :key="talt.id"
            type="button"
            role="tab"
            class="oz-alt-sekme"
            :class="{ 'oz-alt-sekme--aktif': dosyaDetay.sekme === talt.id }"
            :aria-selected="dosyaDetay.sekme === talt.id ? 'true' : 'false'"
            :data-test="`ozluk-detay-tab-${talt.id}`"
            @click="dosyaDetay.sekme = talt.id"
          >
            {{ t(talt.labelKey) }}
          </button>
        </div>

        <!-- Belgeler -->
        <div
          v-if="dosyaDetay.sekme === 'belgeler'"
          class="oz-alt-panel"
        >
          <div class="oz-bolum-ust">
            <h3 class="oz-bolum-baslik">
              {{ t('ozluk.belgeler') }}
            </h3>
            <Button
              v-if="yazabilir"
              :label="t('ozluk.belgeEkle')"
              icon="pi pi-plus"
              size="small"
              outlined
              data-test="belge-ekle"
              @click="belgeYeniAc"
            />
          </div>
          <div class="oz-tablo-alan">
            <table
              class="oz-tablo"
              data-test="dosya-belgeler"
            >
              <thead>
                <tr>
                  <th scope="col">
                    {{ t('ozluk.belgeTuru') }}
                  </th>
                  <th scope="col">
                    {{ t('ozluk.belgeAdi') }}
                  </th>
                  <th scope="col">
                    {{ t('ozluk.gecerlilikTarihi') }}
                  </th>
                  <th
                    scope="col"
                    class="oz-sayi"
                  >
                    {{ t('ozluk.hatirlatmaGun') }}
                  </th>
                  <th scope="col">
                    {{ t('ozluk.durum') }}
                  </th>
                  <th
                    v-if="yazabilir"
                    scope="col"
                  >
                    {{ t('common.actions') }}
                  </th>
                </tr>
              </thead>
              <tbody>
                <tr
                  v-for="belge in dosyaDetay.belgeler"
                  :key="belge.id"
                  :data-test="`belge-satir-${belge.id}`"
                >
                  <td>{{ belgeTuruEtiketi(belge.tur) }}</td>
                  <td>
                    <span class="oz-hucre-ana">{{ belge.ad || '-' }}</span>
                    <span
                      v-if="belge.dosyaAdi"
                      class="oz-hucre-alt"
                    >{{ belge.dosyaAdi }}</span>
                  </td>
                  <td>{{ formatTarih(belge.gecerlilikTarihi) }}</td>
                  <td class="oz-sayi">
                    {{ belge.hatirlatmaGun != null ? t('ozluk.gunSayisi', { sayi: belge.hatirlatmaGun }) : '-' }}
                  </td>
                  <td>
                    <Tag
                      :value="belgeDurumEtiketi(belge.durum)"
                      :severity="belgeDurumSeverity(belge.durum)"
                    />
                  </td>
                  <td v-if="yazabilir">
                    <div class="oz-satir-aksiyon">
                      <Button
                        :label="t('common.edit')"
                        icon="pi pi-pencil"
                        size="small"
                        outlined
                        :data-test="`belge-duzenle-${belge.id}`"
                        @click="belgeDuzenleAc(belge)"
                      />
                      <Button
                        :label="t('common.delete')"
                        icon="pi pi-trash"
                        size="small"
                        text
                        severity="danger"
                        :data-test="`belge-sil-${belge.id}`"
                        @click="belgeSilOnayAc(belge)"
                      />
                    </div>
                  </td>
                </tr>
                <tr v-if="!dosyaDetay.belgeler.length">
                  <td :colspan="yazabilir ? 6 : 5">
                    {{ t('ozluk.belgeYok') }}
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>

        <!-- Gorevler -->
        <div
          v-else-if="dosyaDetay.sekme === 'gorevler'"
          class="oz-alt-panel"
        >
          <div class="oz-bolum-ust">
            <h3 class="oz-bolum-baslik">
              {{ t('ozluk.gorevler') }}
            </h3>
            <Button
              v-if="yazabilir"
              :label="t('ozluk.gorevEkle')"
              icon="pi pi-plus"
              size="small"
              outlined
              data-test="gorev-ekle"
              @click="gorevYeniAc"
            />
          </div>
          <ul
            v-if="dosyaDetay.gorevler.length"
            class="oz-gorev-liste"
            data-test="dosya-gorevler"
          >
            <li
              v-for="gorev in dosyaDetay.gorevler"
              :key="gorev.id"
              class="oz-gorev-kart"
              :data-test="`gorev-satir-${gorev.id}`"
            >
              <div class="oz-kart-ust">
                <div class="oz-kart-baslik">
                  <strong class="oz-ad">
                    <span class="oz-sira">{{ gorev.sira ?? '-' }}.</span>
                    {{ gorev.baslik || '-' }}
                  </strong>
                  <span
                    v-if="gorev.aciklama"
                    class="oz-aciklama"
                  >{{ gorev.aciklama }}</span>
                </div>
                <div class="oz-etiketler">
                  <Tag
                    v-if="gorev.tur"
                    :value="gorevTuruEtiketi(gorev.tur)"
                    severity="secondary"
                  />
                  <Tag
                    v-if="gorev.zorunlu"
                    :value="t('ozluk.zorunlu')"
                    severity="warn"
                  />
                  <Tag
                    :value="gorevDurumEtiketi(gorev.durum)"
                    :severity="gorevDurumSeverity(gorev.durum)"
                  />
                </div>
              </div>
              <div class="oz-kart-meta">
                <span
                  v-if="gorev.atananAd"
                  class="oz-meta"
                >
                  <i
                    class="pi pi-user"
                    aria-hidden="true"
                  />
                  {{ gorev.atananAd }}
                </span>
                <span
                  v-if="gorev.sonTarih"
                  class="oz-meta"
                >
                  <i
                    class="pi pi-calendar"
                    aria-hidden="true"
                  />
                  {{ t('ozluk.sonTarih') }}: {{ formatTarih(gorev.sonTarih) }}
                </span>
              </div>
              <div
                v-if="yazabilir"
                class="oz-kart-aksiyonlar"
              >
                <Button
                  v-if="gorev.durum === 'BEKLIYOR'"
                  :label="t('ozluk.tamamla')"
                  icon="pi pi-check"
                  size="small"
                  outlined
                  :data-test="`gorev-tamamla-${gorev.id}`"
                  @click="gorevDurumAksiyon(gorev, 'TAMAMLANDI')"
                />
                <Button
                  v-if="gorev.durum === 'TAMAMLANDI' || gorev.durum === 'IPTAL'"
                  :label="t('ozluk.geriAl')"
                  icon="pi pi-undo"
                  size="small"
                  outlined
                  :data-test="`gorev-geri-al-${gorev.id}`"
                  @click="gorevDurumAksiyon(gorev, 'BEKLIYOR')"
                />
                <Button
                  v-if="gorev.durum === 'BEKLIYOR'"
                  :label="t('ozluk.iptalEt')"
                  icon="pi pi-ban"
                  size="small"
                  text
                  severity="danger"
                  :data-test="`gorev-iptal-${gorev.id}`"
                  @click="gorevDurumAksiyon(gorev, 'IPTAL')"
                />
                <Button
                  :label="t('common.delete')"
                  icon="pi pi-trash"
                  size="small"
                  text
                  severity="danger"
                  :data-test="`gorev-sil-${gorev.id}`"
                  @click="gorevSilOnayAc(gorev)"
                />
              </div>
            </li>
          </ul>
          <p
            v-else
            class="oz-not"
            data-test="gorev-yok"
          >
            {{ t('ozluk.gorevYok') }}
          </p>
        </div>

        <!-- Olay gecmisi -->
        <div
          v-else-if="dosyaDetay.sekme === 'olaylar'"
          class="oz-alt-panel"
        >
          <h3 class="oz-bolum-baslik">
            {{ t('ozluk.olayGecmisi') }}
          </h3>
          <ol
            v-if="dosyaDetay.olaylar.length"
            class="oz-zaman-cizelgesi"
            data-test="dosya-olaylar"
          >
            <li
              v-for="(olay, i) in dosyaDetay.olaylar"
              :key="olay.id ?? i"
              class="oz-olay"
            >
              <span class="oz-olay-nokta" />
              <div class="oz-olay-icerik">
                <div class="oz-olay-ust">
                  <strong class="oz-hucre-ana">{{ olayTuruEtiketi(olay.tur) }}</strong>
                  <span class="oz-hucre-alt">{{ formatTarihSaat(olay.olusturmaTarihi) }}</span>
                </div>
                <p class="oz-olay-metin">
                  {{ olay.aciklama || '-' }}
                </p>
                <span
                  v-if="olay.kullaniciAd"
                  class="oz-hucre-alt"
                >{{ olay.kullaniciAd }}</span>
              </div>
            </li>
          </ol>
          <p
            v-else
            class="oz-not"
            data-test="olay-yok"
          >
            {{ t('ozluk.olayYok') }}
          </p>
        </div>

        <!-- Dosya bilgisi -->
        <div
          v-else
          class="oz-alt-panel"
        >
          <h3 class="oz-bolum-baslik">
            {{ t('ozluk.dosyaBilgisi') }}
          </h3>
          <form
            class="oz-bilgi-form"
            novalidate
            data-test="dosya-bilgi-form"
            @submit.prevent="dosyaBilgiKaydet"
          >
            <FormField :label="t('ozluk.iseGiris')">
              <template #default="{ id }">
                <DatePicker
                  v-model="dosyaBilgiForm.iseGirisTarihi"
                  :input-id="id"
                  date-format="dd.mm.yy"
                  :aria-label="t('ozluk.iseGiris')"
                  class="w-full"
                  data-test="dosya-bilgi-ise-giris"
                />
              </template>
            </FormField>
            <FormField :label="t('ozluk.notlar')">
              <template #default="{ id }">
                <Textarea
                  :id="id"
                  v-model="dosyaBilgiForm.notlar"
                  rows="3"
                  class="w-full"
                  data-test="dosya-bilgi-notlar"
                />
              </template>
            </FormField>
            <p
              v-if="dosyaBilgiHata"
              class="alan-hata"
              role="alert"
              data-test="dosya-bilgi-hata"
            >
              {{ dosyaBilgiHata }}
            </p>
            <div class="oz-bilgi-aksiyon">
              <Button
                v-if="yazabilir"
                type="button"
                :label="t('common.save')"
                icon="pi pi-check"
                size="small"
                :loading="dosyaBilgiKaydediliyor"
                data-test="dosya-bilgi-kaydet"
                @click="dosyaBilgiKaydet"
              />
            </div>
          </form>
        </div>
      </template>
      <template #footer>
        <Button
          :label="t('common.close')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="dosya-detay-kapat"
          @click="dosyaDetay.gorunur = false"
        />
      </template>
    </AppDialog>

    <!-- ================= BELGE FORM ================= -->
    <AppDialog
      v-model:visible="belgeFormGorunur"
      :header="belgeForm.id ? t('ozluk.belgeDuzenle') : t('ozluk.belgeEkle')"
      size="md"
      data-test="belge-form-dialog"
    >
      <form
        class="form-grid"
        novalidate
        data-test="belge-form"
        @submit.prevent="belgeKaydet"
      >
        <div class="form-iki-kolon">
          <FormField
            :label="t('ozluk.belgeTuru')"
            :required="true"
            :error="belgeFormHata.tur"
          >
            <template #default="{ id, etiketId }">
              <Select
                v-model="belgeForm.tur"
                :input-id="id"
                :options="belgeTuruSecenekleri"
                option-label="label"
                option-value="value"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="belge-tur"
              />
            </template>
          </FormField>
          <FormField
            :label="t('ozluk.belgeAdi')"
            :required="true"
            :error="belgeFormHata.ad"
          >
            <template #default="{ id, hataId, hatali }">
              <InputText
                :id="id"
                v-model="belgeForm.ad"
                class="w-full"
                :invalid="hatali"
                :aria-describedby="hatali ? hataId : undefined"
                data-test="belge-ad"
              />
            </template>
          </FormField>
        </div>
        <div class="form-iki-kolon">
          <FormField :label="t('ozluk.dosyaAdi')">
            <template #default="{ id }">
              <InputText
                :id="id"
                v-model="belgeForm.dosyaAdi"
                class="w-full"
                data-test="belge-dosya-adi"
              />
            </template>
          </FormField>
          <FormField :label="t('ozluk.belgeId')">
            <template #default="{ id }">
              <InputNumber
                v-model="belgeForm.belgeId"
                :input-id="id"
                :aria-label="t('ozluk.belgeId')"
                :min="1"
                :min-fraction-digits="0"
                class="w-full"
                data-test="belge-id"
              />
            </template>
          </FormField>
        </div>
        <div class="form-iki-kolon">
          <FormField :label="t('ozluk.gecerlilikTarihi')">
            <template #default="{ id }">
              <DatePicker
                v-model="belgeForm.gecerlilikTarihi"
                :input-id="id"
                date-format="dd.mm.yy"
                :aria-label="t('ozluk.gecerlilikTarihi')"
                class="w-full"
                data-test="belge-gecerlilik"
              />
            </template>
          </FormField>
          <FormField :label="t('ozluk.hatirlatmaGun')">
            <template #default="{ id }">
              <InputNumber
                v-model="belgeForm.hatirlatmaGun"
                :input-id="id"
                :aria-label="t('ozluk.hatirlatmaGun')"
                :min="0"
                :max="365"
                :min-fraction-digits="0"
                class="w-full"
                data-test="belge-hatirlatma"
              />
            </template>
          </FormField>
        </div>
        <FormField :label="t('ozluk.aciklama')">
          <template #default="{ id }">
            <Textarea
              :id="id"
              v-model="belgeForm.aciklama"
              rows="2"
              class="w-full"
              data-test="belge-aciklama"
            />
          </template>
        </FormField>
        <div class="oz-switch-alan">
          <ToggleSwitch
            v-model="belgeForm.eksik"
            input-id="belge-eksik"
            :aria-label="t('ozluk.belgeEksik')"
            data-test="belge-eksik"
          />
          <label
            class="filtre-etiket"
            for="belge-eksik"
          >{{ t('ozluk.belgeEksik') }}</label>
        </div>
        <p
          v-if="belgeFormHata.genel"
          class="alan-hata"
          role="alert"
          data-test="belge-form-hata"
        >
          {{ belgeFormHata.genel }}
        </p>
      </form>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="belge-form-vazgec"
          @click="belgeFormGorunur = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="belgeKaydediliyor"
          data-test="belge-kaydet"
          @click="belgeKaydet"
        />
      </template>
    </AppDialog>

    <!-- ================= GOREV FORM ================= -->
    <AppDialog
      v-model:visible="gorevFormGorunur"
      :header="t('ozluk.gorevEkle')"
      size="md"
      data-test="gorev-form-dialog"
    >
      <form
        class="form-grid"
        novalidate
        data-test="gorev-form"
        @submit.prevent="gorevKaydet"
      >
        <FormField
          :label="t('ozluk.gorevBaslik')"
          :required="true"
          :error="gorevFormHata.baslik"
        >
          <template #default="{ id, hataId, hatali }">
            <InputText
              :id="id"
              v-model="gorevForm.baslik"
              class="w-full"
              :invalid="hatali"
              :aria-describedby="hatali ? hataId : undefined"
              data-test="gorev-baslik"
            />
          </template>
        </FormField>
        <FormField :label="t('ozluk.aciklama')">
          <template #default="{ id }">
            <Textarea
              :id="id"
              v-model="gorevForm.aciklama"
              rows="2"
              class="w-full"
              data-test="gorev-aciklama"
            />
          </template>
        </FormField>
        <div class="form-iki-kolon">
          <FormField :label="t('ozluk.gorevTuru')">
            <template #default="{ id, etiketId }">
              <Select
                v-model="gorevForm.tur"
                :input-id="id"
                :options="gorevTuruSecenekleri"
                option-label="label"
                option-value="value"
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="gorev-tur"
              />
            </template>
          </FormField>
          <FormField :label="t('ozluk.sira')">
            <template #default="{ id }">
              <InputNumber
                v-model="gorevForm.sira"
                :input-id="id"
                :aria-label="t('ozluk.sira')"
                :min="1"
                :min-fraction-digits="0"
                class="w-full"
                data-test="gorev-sira"
              />
            </template>
          </FormField>
        </div>
        <div class="form-iki-kolon">
          <FormField :label="t('ozluk.atanan')">
            <template #default="{ id, etiketId }">
              <Select
                v-model="gorevForm.atananKullaniciId"
                :input-id="id"
                :options="kullanicilar"
                option-label="ad"
                option-value="id"
                show-clear
                :aria-labelledby="etiketId"
                class="w-full"
                data-test="gorev-atanan"
              />
            </template>
          </FormField>
          <FormField :label="t('ozluk.sonTarih')">
            <template #default="{ id }">
              <DatePicker
                v-model="gorevForm.sonTarih"
                :input-id="id"
                date-format="dd.mm.yy"
                :aria-label="t('ozluk.sonTarih')"
                class="w-full"
                data-test="gorev-son-tarih"
              />
            </template>
          </FormField>
        </div>
        <div class="oz-switch-alan">
          <ToggleSwitch
            v-model="gorevForm.zorunlu"
            input-id="gorev-zorunlu"
            :aria-label="t('ozluk.zorunlu')"
            data-test="gorev-zorunlu"
          />
          <label
            class="filtre-etiket"
            for="gorev-zorunlu"
          >{{ t('ozluk.zorunlu') }}</label>
        </div>
        <p
          v-if="gorevFormHata.genel"
          class="alan-hata"
          role="alert"
          data-test="gorev-form-hata"
        >
          {{ gorevFormHata.genel }}
        </p>
      </form>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="gorev-form-vazgec"
          @click="gorevFormGorunur = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="gorevKaydediliyor"
          data-test="gorev-kaydet"
          @click="gorevKaydet"
        />
      </template>
    </AppDialog>

    <!-- ================= AYRILIK DIALOG ================= -->
    <AppDialog
      v-model:visible="ayrilikFormGorunur"
      :header="t('ozluk.ayrilikIslemi')"
      size="sm"
      data-test="ayrilik-dialog"
    >
      <form
        class="form-grid"
        novalidate
        data-test="ayrilik-form"
        @submit.prevent="ayrilikKaydet"
      >
        <p class="onay-mesaj">
          {{ t('ozluk.ayrilikOnayMesaj', { ad: dosyaDetay.dosya?.personelAd || '' }) }}
        </p>
        <FormField :label="t('ozluk.cikisTarihi')">
          <template #default="{ id }">
            <DatePicker
              v-model="ayrilikForm.cikisTarihi"
              :input-id="id"
              date-format="dd.mm.yy"
              :aria-label="t('ozluk.cikisTarihi')"
              class="w-full"
              data-test="ayrilik-tarih"
            />
          </template>
        </FormField>
        <FormField :label="t('ozluk.aciklama')">
          <template #default="{ id }">
            <Textarea
              :id="id"
              v-model="ayrilikForm.aciklama"
              rows="2"
              class="w-full"
              data-test="ayrilik-aciklama"
            />
          </template>
        </FormField>
        <p
          v-if="ayrilikFormHata"
          class="alan-hata"
          role="alert"
          data-test="ayrilik-hata"
        >
          {{ ayrilikFormHata }}
        </p>
      </form>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="ayrilik-vazgec"
          @click="ayrilikFormGorunur = false"
        />
        <Button
          :label="t('ozluk.ayrilikOnayla')"
          icon="pi pi-check"
          severity="danger"
          :loading="ayrilikKaydediliyor"
          data-test="ayrilik-kaydet"
          @click="ayrilikKaydet"
        />
      </template>
    </AppDialog>

    <!-- ================= ONAY DIALOG ================= -->
    <AppDialog
      v-model:visible="onay.gorunur"
      :header="onay.baslik"
      size="sm"
      data-test="onay-dialog"
    >
      <p class="onay-mesaj">
        {{ onay.mesaj }}
      </p>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          data-test="onay-vazgec"
          @click="onay.gorunur = false"
        />
        <Button
          :label="onay.onayLabel"
          :icon="onay.tehlikeli ? 'pi pi-exclamation-triangle' : 'pi pi-check'"
          :severity="onay.tehlikeli ? 'danger' : undefined"
          :loading="onayYukleniyor"
          data-test="onay-onayla"
          @click="onayla"
        />
      </template>
    </AppDialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onUnmounted, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import PageHeader from '../components/PageHeader.vue'
import KpiKart from '../components/KpiKart.vue'
import AppDialog from '../components/AppDialog.vue'
import EmptyState from '../components/EmptyState.vue'
import SkeletonLoader from '../components/SkeletonLoader.vue'
import FormField from '../components/FormField.vue'
import Button from 'primevue/button'
import Tag from 'primevue/tag'
import InputText from 'primevue/inputtext'
import Textarea from 'primevue/textarea'
import Select from 'primevue/select'
import InputNumber from 'primevue/inputnumber'
import DatePicker from 'primevue/datepicker'
import ToggleSwitch from 'primevue/toggleswitch'
import { ozlukAPI } from '../api/index.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { useAuthStore } from '../stores/authStore.js'
import { formatTarih, formatTarihSaat, getLocalDateString } from '../utils/format.js'

const { t } = useI18n()
const toastBildirim = useToastBildirim()
const authStore = useAuthStore()

const yazabilir = computed(() => {
  try {
    return Boolean(authStore.isAdmin || authStore.hasPermission?.('OZLUK_WRITE'))
  } catch {
    return false
  }
})

const DOSYA_DURUMLARI = ['AKTIF', 'AYRILDI']
const BELGE_TURLERI = [
  'KIMLIK',
  'IKAMETGAH',
  'DIPLOMA',
  'SERTIFIKA',
  'SAGLIK_RAPORU',
  'SOZLESME',
  'SGK_BILDIRGE',
  'ISG_BELGESI',
  'REFERANS',
  'DIGER'
]
const GOREV_TURLERI = ['ONBOARDING', 'OFFBOARDING', 'GENEL']

const hataMetni = (hata, varsayilan) =>
  hata?.response?.data?.message || hata?.response?.data?.error || varsayilan
const sayiVeyaNull = (deger) => {
  if (deger === '' || deger === null || deger === undefined) return null
  const sayi = Number(deger)
  return Number.isFinite(sayi) ? sayi : null
}
const bosMetin = (deger) => String(deger ?? '').trim()
const tariheCevir = (deger) => {
  if (!deger) return null
  const d = deger instanceof Date ? deger : new Date(deger)
  return isNaN(d.getTime()) ? null : d
}
const tarihParam = (deger) => getLocalDateString(deger) || null

/* ------------------------- Sekmeler ------------------------- */
const sekmeler = [
  { id: 'dosyalar', labelKey: 'ozluk.tabDosyalar', icon: 'pi pi-folder' },
  { id: 'hatirlatmalar', labelKey: 'ozluk.tabHatirlatmalar', icon: 'pi pi-bell' }
]
const aktifSekme = ref('dosyalar')

const sekmeSec = (id) => {
  aktifSekme.value = id
  if (id === 'hatirlatmalar') hatirlatmalariYukle()
  if (id === 'dosyalar') dosyalarYukle()
}
const sekmeKaydir = (yon) => {
  const i = sekmeler.findIndex((s) => s.id === aktifSekme.value)
  const yeni = (i + yon + sekmeler.length) % sekmeler.length
  sekmeSec(sekmeler[yeni].id)
  requestAnimationFrame(() => {
    document.getElementById(`ozluk-tab-${sekmeler[yeni].id}`)?.focus?.()
  })
}
const ustAksiyon = computed(() => {
  if (!yazabilir.value || aktifSekme.value !== 'dosyalar') return null
  return { labelKey: 'ozluk.yeniDosya', icon: 'pi pi-plus', test: 'ozluk-yeni-dosya', calistir: dosyaYeniAc }
})

const detaySekmeleri = [
  { id: 'belgeler', labelKey: 'ozluk.belgeler' },
  { id: 'gorevler', labelKey: 'ozluk.gorevler' },
  { id: 'olaylar', labelKey: 'ozluk.olayGecmisi' },
  { id: 'bilgi', labelKey: 'ozluk.dosyaBilgisi' }
]

/* ------------------------- Etiketler ------------------------- */
const dosyaDurumEtiketi = (durum) =>
  ({
    AKTIF: t('ozluk.dosyaDurumAKTIF'),
    AYRILDI: t('ozluk.dosyaDurumAYRILDI')
  })[durum] || durum || '-'
const dosyaDurumSeverity = (durum) => ({ AKTIF: 'success', AYRILDI: 'secondary' })[durum] || 'secondary'
const dosyaDurumFiltreSecenekleri = computed(() => [
  { value: '', label: t('ozluk.tumDurumlar') },
  ...DOSYA_DURUMLARI.map((d) => ({ value: d, label: dosyaDurumEtiketi(d) }))
])

const belgeTuruEtiketi = (tur) =>
  ({
    KIMLIK: t('ozluk.belgeTurKIMLIK'),
    IKAMETGAH: t('ozluk.belgeTurIKAMETGAH'),
    DIPLOMA: t('ozluk.belgeTurDIPLOMA'),
    SERTIFIKA: t('ozluk.belgeTurSERTIFIKA'),
    SAGLIK_RAPORU: t('ozluk.belgeTurSAGLIK_RAPORU'),
    SOZLESME: t('ozluk.belgeTurSOZLESME'),
    SGK_BILDIRGE: t('ozluk.belgeTurSGK_BILDIRGE'),
    ISG_BELGESI: t('ozluk.belgeTurISG_BELGESI'),
    REFERANS: t('ozluk.belgeTurREFERANS'),
    DIGER: t('ozluk.belgeTurDIGER')
  })[tur] || tur || '-'
const belgeTuruSecenekleri = computed(() => BELGE_TURLERI.map((b) => ({ value: b, label: belgeTuruEtiketi(b) })))

const belgeDurumEtiketi = (durum) =>
  ({
    GECERLI: t('ozluk.belgeDurumGECERLI'),
    YAKINDA_SURESI_DOLACAK: t('ozluk.belgeDurumYAKINDA'),
    SURESI_DOLMUS: t('ozluk.belgeDurumSURESI_DOLMUS'),
    EKSIK: t('ozluk.belgeDurumEKSIK')
  })[durum] || durum || '-'
const belgeDurumSeverity = (durum) =>
  ({
    GECERLI: 'success',
    YAKINDA_SURESI_DOLACAK: 'warn',
    SURESI_DOLMUS: 'danger',
    EKSIK: 'warn'
  })[durum] || 'secondary'

const gorevTuruEtiketi = (tur) =>
  ({
    ONBOARDING: t('ozluk.gorevTurONBOARDING'),
    OFFBOARDING: t('ozluk.gorevTurOFFBOARDING'),
    GENEL: t('ozluk.gorevTurGENEL')
  })[tur] || tur || '-'
const gorevTuruSecenekleri = computed(() => GOREV_TURLERI.map((g) => ({ value: g, label: gorevTuruEtiketi(g) })))
const gorevDurumEtiketi = (durum) =>
  ({
    BEKLIYOR: t('ozluk.gorevDurumBEKLIYOR'),
    TAMAMLANDI: t('ozluk.gorevDurumTAMAMLANDI'),
    IPTAL: t('ozluk.gorevDurumIPTAL')
  })[durum] || durum || '-'
const gorevDurumSeverity = (durum) =>
  ({ BEKLIYOR: 'info', TAMAMLANDI: 'success', IPTAL: 'secondary' })[durum] || 'secondary'

const olayTuruEtiketi = (tur) => {
  const harita = {
    OLUSTURMA: t('ozluk.olayOLUSTURMA'),
    BELGE_EKLEME: t('ozluk.olayBELGE_EKLEME'),
    BELGE_GUNCELLEME: t('ozluk.olayBELGE_GUNCELLEME'),
    BELGE_SILME: t('ozluk.olayBELGE_SILME'),
    GOREV_EKLEME: t('ozluk.olayGOREV_EKLEME'),
    GOREV_TAMAMLAMA: t('ozluk.olayGOREV_TAMAMLAMA'),
    AYRILIK: t('ozluk.olayAYRILIK'),
    GUNCELLEME: t('ozluk.olayGUNCELLEME')
  }
  return harita[tur] || tur || '-'
}

const kalanGunMetni = (kalan) => {
  if (kalan == null || kalan === '') return '-'
  const sayi = Number(kalan)
  if (!Number.isFinite(sayi)) return String(kalan)
  return t('ozluk.gunSayisi', { sayi })
}

/* ------------------------- Ozet ------------------------- */
const ozet = ref(null)
const ozetYukleniyor = ref(false)
const ozetHata = ref('')
const ozetYukle = async () => {
  ozetYukleniyor.value = true
  ozetHata.value = ''
  try {
    const res = await ozlukAPI.ozet()
    ozet.value = res?.data || {}
  } catch (e) {
    ozetHata.value = hataMetni(e, t('ozluk.ozetHata'))
  } finally {
    ozetYukleniyor.value = false
  }
}

/* ------------------------- Secim listeleri ------------------------- */
const personeller = ref([])
let personelAramaZamanlayici = null
const personelleriYukle = async (q = '') => {
  try {
    const res = await ozlukAPI.personeller(q ? { q } : {})
    personeller.value = Array.isArray(res?.data) ? res.data : []
  } catch (e) {
    toastBildirim.hata(hataMetni(e, t('ozluk.personellerHata')))
  }
}
const personelAra = (olay) => {
  const q = typeof olay === 'string' ? olay : olay?.value || ''
  if (personelAramaZamanlayici) clearTimeout(personelAramaZamanlayici)
  personelAramaZamanlayici = setTimeout(() => personelleriYukle(q), 300)
}
const personelSecenekListesi = computed(() =>
  personeller.value.map((p) => ({
    value: p.id,
    label: `${p.adSoyad || [p.ad, p.soyad].filter(Boolean).join(' ') || p.id}${p.departman ? ` (${p.departman})` : ''}`
  }))
)

const kullanicilar = ref([])
let kullanicilarYuklendi = false
const kullanicilariYukle = async () => {
  if (kullanicilarYuklendi) return
  try {
    const res = await ozlukAPI.kullanicilar()
    kullanicilar.value = Array.isArray(res?.data) ? res.data : []
    kullanicilarYuklendi = true
  } catch (e) {
    toastBildirim.hata(hataMetni(e, t('ozluk.kullanicilarHata')))
  }
}

/* ------------------------- Onay dialogu ------------------------- */
const onay = reactive({ gorunur: false, baslik: '', mesaj: '', onayLabel: '', tehlikeli: false, islem: null })
const onayYukleniyor = ref(false)
const onayAc = ({ baslik, mesaj, onayLabel, tehlikeli = false, islem }) => {
  onay.baslik = baslik || t('ozluk.onayBaslik')
  onay.mesaj = mesaj
  onay.onayLabel = onayLabel || t('common.onayla')
  onay.tehlikeli = tehlikeli
  onay.islem = islem
  onay.gorunur = true
}
const onayla = async () => {
  if (!onay.islem || onayYukleniyor.value) return
  onayYukleniyor.value = true
  try {
    await onay.islem()
    onay.gorunur = false
  } catch (e) {
    const mesaj = e?.response ? hataMetni(e, t('ozluk.islemHatasi')) : e?.message || t('ozluk.islemHatasi')
    toastBildirim.hata(mesaj)
    onay.gorunur = false
  } finally {
    onayYukleniyor.value = false
  }
}

/* ------------------------- Dosya listesi ------------------------- */
const dosyalar = ref([])
const dosyaYukleniyor = ref(false)
const dosyaHata = ref('')
const dosyaFiltre = reactive({ q: '', durum: '' })
const dosyaSayfa = ref(0)
const dosyaToplamSayfa = ref(0)
let dosyaAramaZamanlayici = null

const dosyalarYukle = async () => {
  dosyaYukleniyor.value = true
  dosyaHata.value = ''
  try {
    const params = { sayfa: dosyaSayfa.value, boyut: 20 }
    if (dosyaFiltre.q?.trim()) params.q = dosyaFiltre.q.trim()
    if (dosyaFiltre.durum) params.durum = dosyaFiltre.durum
    const res = await ozlukAPI.dosyalar(params)
    const veri = res?.data || {}
    dosyalar.value = Array.isArray(veri.content) ? veri.content : []
    dosyaToplamSayfa.value = Number(veri.totalPages) || 0
  } catch (e) {
    dosyaHata.value = hataMetni(e, t('ozluk.dosyaListHata'))
    dosyalar.value = []
    dosyaToplamSayfa.value = 0
  } finally {
    dosyaYukleniyor.value = false
  }
}
const dosyaFiltreDegisti = () => {
  dosyaSayfa.value = 0
  dosyalarYukle()
}
const dosyaFiltreTemizle = () => {
  dosyaFiltre.q = ''
  dosyaFiltre.durum = ''
  dosyaSayfa.value = 0
  dosyalarYukle()
}
const dosyaSayfaDegistir = (yeni) => {
  if (yeni < 0 || (dosyaToplamSayfa.value && yeni >= dosyaToplamSayfa.value)) return
  dosyaSayfa.value = yeni
  dosyalarYukle()
}
watch(
  () => dosyaFiltre.q,
  () => {
    if (dosyaAramaZamanlayici) clearTimeout(dosyaAramaZamanlayici)
    dosyaAramaZamanlayici = setTimeout(() => {
      dosyaSayfa.value = 0
      dosyalarYukle()
    }, 350)
  }
)

/* ------------------------- Dosya formu ------------------------- */
const dosyaFormGorunur = ref(false)
const dosyaKaydediliyor = ref(false)
const dosyaFormHata = reactive({ personelId: '', genel: '' })
const bosDosyaForm = () => ({ personelId: '', iseGirisTarihi: null, notlar: '' })
const dosyaForm = reactive(bosDosyaForm())

const dosyaYeniAc = async () => {
  Object.assign(dosyaForm, bosDosyaForm())
  dosyaFormHata.personelId = ''
  dosyaFormHata.genel = ''
  await personelleriYukle()
  dosyaFormGorunur.value = true
}
const dosyaKaydet = async () => {
  if (dosyaKaydediliyor.value) return
  dosyaFormHata.personelId = dosyaForm.personelId ? '' : t('ozluk.personelZorunlu')
  dosyaFormHata.genel = ''
  if (dosyaFormHata.personelId) return
  const govde = {
    personelId: dosyaForm.personelId,
    iseGirisTarihi: tarihParam(dosyaForm.iseGirisTarihi),
    notlar: bosMetin(dosyaForm.notlar) || null
  }
  dosyaKaydediliyor.value = true
  try {
    const res = await ozlukAPI.dosyaOlustur(govde)
    dosyaFormGorunur.value = false
    toastBildirim.basarili(t('ozluk.dosyaOlusturuldu'))
    await Promise.allSettled([dosyalarYukle(), ozetYukle()])
    const yeniId = res?.data?.dosya?.id
    if (yeniId != null) await dosyaDetayAc(yeniId)
  } catch (e) {
    dosyaFormHata.genel = hataMetni(e, t('ozluk.dosyaKaydetHata'))
  } finally {
    dosyaKaydediliyor.value = false
  }
}

/* ------------------------- Dosya detay ------------------------- */
const dosyaDetay = reactive({
  gorunur: false,
  yukleniyor: false,
  hata: '',
  sekme: 'belgeler',
  dosya: null,
  belgeler: [],
  gorevler: [],
  olaylar: []
})
const seciliDosyaId = ref(null)
const dosyaBilgiForm = reactive({ iseGirisTarihi: null, notlar: '' })
const dosyaBilgiHata = ref('')
const dosyaBilgiKaydediliyor = ref(false)

const dosyaBilgiFormunuDoldur = () => {
  const d = dosyaDetay.dosya
  dosyaBilgiForm.iseGirisTarihi = tariheCevir(d?.iseGirisTarihi)
  dosyaBilgiForm.notlar = d?.notlar || ''
  dosyaBilgiHata.value = ''
}
const dosyaVerisiniUygula = (veri) => {
  if (!veri?.dosya) return false
  dosyaDetay.dosya = veri.dosya
  dosyaDetay.belgeler = Array.isArray(veri.belgeler) ? veri.belgeler : []
  dosyaDetay.gorevler = Array.isArray(veri.gorevler) ? veri.gorevler : []
  dosyaDetay.olaylar = Array.isArray(veri.olaylar) ? veri.olaylar : []
  dosyaBilgiFormunuDoldur()
  return true
}
const dosyaYukle = async (id) => {
  dosyaDetay.yukleniyor = true
  dosyaDetay.hata = ''
  try {
    const res = await ozlukAPI.dosya(id)
    if (!dosyaVerisiniUygula(res?.data || {})) dosyaDetay.hata = t('ozluk.dosyaDetayHata')
  } catch (e) {
    dosyaDetay.hata = hataMetni(e, t('ozluk.dosyaDetayHata'))
  } finally {
    dosyaDetay.yukleniyor = false
  }
}
const dosyaDetayAc = async (id, sekme = null) => {
  seciliDosyaId.value = id
  dosyaDetay.gorunur = true
  dosyaDetay.sekme = sekme || 'belgeler'
  dosyaDetay.yukleniyor = true
  dosyaDetay.hata = ''
  dosyaDetay.dosya = null
  dosyaDetay.belgeler = []
  dosyaDetay.gorevler = []
  dosyaDetay.olaylar = []
  if (!kullanicilarYuklendi) kullanicilariYukle()
  await dosyaYukle(id)
}
const dosyaDetayYenile = () => {
  if (seciliDosyaId.value != null) dosyaYukle(seciliDosyaId.value)
}
const hatirlatmaDosyaAc = (dosyaId) => {
  if (dosyaId == null) return
  dosyaDetayAc(dosyaId, 'belgeler')
}

/* ------------------------- Dosya bilgisi ------------------------- */
const dosyaBilgiKaydet = async () => {
  if (dosyaBilgiKaydediliyor.value || seciliDosyaId.value == null) return
  dosyaBilgiHata.value = ''
  dosyaBilgiKaydediliyor.value = true
  try {
    const govde = {
      iseGirisTarihi: tarihParam(dosyaBilgiForm.iseGirisTarihi),
      cikisTarihi: tarihParam(dosyaDetay.dosya?.cikisTarihi),
      notlar: bosMetin(dosyaBilgiForm.notlar) || null
    }
    const res = await ozlukAPI.dosyaGuncelle(seciliDosyaId.value, govde)
    if (!dosyaVerisiniUygula(res?.data)) await dosyaYukle(seciliDosyaId.value)
    toastBildirim.basarili(t('ozluk.dosyaGuncellendi'))
    await Promise.allSettled([dosyalarYukle(), ozetYukle()])
  } catch (e) {
    dosyaBilgiHata.value = hataMetni(e, t('ozluk.dosyaGuncelleHata'))
  } finally {
    dosyaBilgiKaydediliyor.value = false
  }
}

/* ------------------------- Ayrilik ------------------------- */
const ayrilikFormGorunur = ref(false)
const ayrilikKaydediliyor = ref(false)
const ayrilikFormHata = ref('')
const ayrilikForm = reactive({ cikisTarihi: null, aciklama: '' })

const ayrilikAc = () => {
  ayrilikForm.cikisTarihi = new Date()
  ayrilikForm.aciklama = ''
  ayrilikFormHata.value = ''
  ayrilikFormGorunur.value = true
}
const ayrilikKaydet = async () => {
  if (ayrilikKaydediliyor.value || seciliDosyaId.value == null) return
  ayrilikFormHata.value = ''
  ayrilikKaydediliyor.value = true
  try {
    const res = await ozlukAPI.ayrilik(seciliDosyaId.value, {
      cikisTarihi: tarihParam(ayrilikForm.cikisTarihi),
      aciklama: bosMetin(ayrilikForm.aciklama) || null
    })
    if (!dosyaVerisiniUygula(res?.data)) await dosyaYukle(seciliDosyaId.value)
    ayrilikFormGorunur.value = false
    toastBildirim.basarili(t('ozluk.ayrilikKaydedildi'))
    await Promise.allSettled([dosyalarYukle(), ozetYukle()])
    if (aktifSekme.value === 'hatirlatmalar') await hatirlatmalariYukle()
  } catch (e) {
    ayrilikFormHata.value = hataMetni(e, t('ozluk.ayrilikHata'))
  } finally {
    ayrilikKaydediliyor.value = false
  }
}

/* ------------------------- Belgeler ------------------------- */
const belgeFormGorunur = ref(false)
const belgeKaydediliyor = ref(false)
const belgeFormHata = reactive({ tur: '', ad: '', genel: '' })
const bosBelgeForm = () => ({
  id: null,
  tur: 'KIMLIK',
  ad: '',
  dosyaAdi: '',
  belgeId: null,
  gecerlilikTarihi: null,
  hatirlatmaGun: 30,
  aciklama: '',
  eksik: false,
  oncekiDurum: ''
})
const belgeForm = reactive(bosBelgeForm())

const belgeYeniAc = () => {
  Object.assign(belgeForm, bosBelgeForm())
  belgeFormHata.tur = ''
  belgeFormHata.ad = ''
  belgeFormHata.genel = ''
  belgeFormGorunur.value = true
}
const belgeDuzenleAc = (belge) => {
  Object.assign(belgeForm, bosBelgeForm(), {
    id: belge.id,
    tur: belge.tur || 'KIMLIK',
    ad: belge.ad || '',
    dosyaAdi: belge.dosyaAdi || '',
    belgeId: belge.belgeId ?? null,
    gecerlilikTarihi: tariheCevir(belge.gecerlilikTarihi),
    hatirlatmaGun: belge.hatirlatmaGun ?? 30,
    aciklama: belge.aciklama || '',
    eksik: belge.durum === 'EKSIK',
    oncekiDurum: belge.durum || ''
  })
  belgeFormHata.tur = ''
  belgeFormHata.ad = ''
  belgeFormHata.genel = ''
  belgeFormGorunur.value = true
}
const belgeKaydet = async () => {
  if (belgeKaydediliyor.value || seciliDosyaId.value == null) return
  belgeFormHata.tur = belgeForm.tur ? '' : t('ozluk.belgeTuruZorunlu')
  belgeFormHata.ad = bosMetin(belgeForm.ad) ? '' : t('ozluk.belgeAdiZorunlu')
  belgeFormHata.genel = ''
  if (belgeFormHata.tur || belgeFormHata.ad) return
  const govde = {
    tur: belgeForm.tur,
    ad: bosMetin(belgeForm.ad),
    dosyaAdi: bosMetin(belgeForm.dosyaAdi) || null,
    belgeId: sayiVeyaNull(belgeForm.belgeId),
    gecerlilikTarihi: tarihParam(belgeForm.gecerlilikTarihi),
    hatirlatmaGun: sayiVeyaNull(belgeForm.hatirlatmaGun),
    aciklama: bosMetin(belgeForm.aciklama) || null,
    durum: belgeForm.eksik ? 'EKSIK' : null
  }
  belgeKaydediliyor.value = true
  try {
    const duzenleme = Boolean(belgeForm.id)
    let res
    if (duzenleme) res = await ozlukAPI.belgeGuncelle(belgeForm.id, govde)
    else res = await ozlukAPI.belgeEkle(seciliDosyaId.value, govde)
    if (!dosyaVerisiniUygula(res?.data)) await dosyaYukle(seciliDosyaId.value)
    belgeFormGorunur.value = false
    toastBildirim.basarili(t(duzenleme ? 'ozluk.belgeGuncellendi' : 'ozluk.belgeEklendi'))
    await Promise.allSettled([dosyalarYukle(), ozetYukle()])
  } catch (e) {
    belgeFormHata.genel = hataMetni(e, t('ozluk.belgeKaydetHata'))
  } finally {
    belgeKaydediliyor.value = false
  }
}
const belgeSilOnayAc = (belge) => {
  onayAc({
    baslik: t('ozluk.belgeSil'),
    mesaj: t('ozluk.belgeSilOnay', { ad: belge.ad || '' }),
    onayLabel: t('common.delete'),
    tehlikeli: true,
    islem: async () => {
      try {
        const res = await ozlukAPI.belgeSil(belge.id)
        if (!dosyaVerisiniUygula(res?.data)) await dosyaYukle(seciliDosyaId.value)
      } catch (e) {
        throw new Error(hataMetni(e, t('ozluk.belgeSilHata')))
      }
      toastBildirim.basarili(t('ozluk.belgeSilindi'))
      await Promise.allSettled([dosyalarYukle(), ozetYukle()])
    }
  })
}

/* ------------------------- Gorevler ------------------------- */
const gorevFormGorunur = ref(false)
const gorevKaydediliyor = ref(false)
const gorevFormHata = reactive({ baslik: '', genel: '' })
const bosGorevForm = () => ({
  baslik: '',
  aciklama: '',
  tur: 'ONBOARDING',
  sira: 1,
  zorunlu: false,
  atananKullaniciId: null,
  sonTarih: null
})
const gorevForm = reactive(bosGorevForm())

const gorevYeniAc = async () => {
  Object.assign(gorevForm, bosGorevForm(), {
    sira: (dosyaDetay.gorevler?.length || 0) + 1
  })
  gorevFormHata.baslik = ''
  gorevFormHata.genel = ''
  await kullanicilariYukle()
  gorevFormGorunur.value = true
}
const gorevKaydet = async () => {
  if (gorevKaydediliyor.value || seciliDosyaId.value == null) return
  gorevFormHata.baslik = bosMetin(gorevForm.baslik) ? '' : t('ozluk.gorevBaslikZorunlu')
  gorevFormHata.genel = ''
  if (gorevFormHata.baslik) return
  const govde = {
    baslik: bosMetin(gorevForm.baslik),
    aciklama: bosMetin(gorevForm.aciklama) || null,
    tur: gorevForm.tur || 'GENEL',
    sira: sayiVeyaNull(gorevForm.sira),
    zorunlu: gorevForm.zorunlu === true,
    atananKullaniciId: gorevForm.atananKullaniciId ?? null,
    sonTarih: tarihParam(gorevForm.sonTarih)
  }
  gorevKaydediliyor.value = true
  try {
    const res = await ozlukAPI.gorevEkle(seciliDosyaId.value, govde)
    if (!dosyaVerisiniUygula(res?.data)) await dosyaYukle(seciliDosyaId.value)
    gorevFormGorunur.value = false
    toastBildirim.basarili(t('ozluk.gorevEklendi'))
    await Promise.allSettled([dosyalarYukle(), ozetYukle()])
  } catch (e) {
    gorevFormHata.genel = hataMetni(e, t('ozluk.gorevKaydetHata'))
  } finally {
    gorevKaydediliyor.value = false
  }
}
const gorevDurumAksiyon = async (gorev, durum) => {
  try {
    const res = await ozlukAPI.gorevDurumGuncelle(gorev.id, { durum })
    if (!dosyaVerisiniUygula(res?.data)) await dosyaYukle(seciliDosyaId.value)
    toastBildirim.basarili(t('ozluk.gorevDurumGuncellendi'))
    await Promise.allSettled([dosyalarYukle(), ozetYukle()])
  } catch (e) {
    toastBildirim.hata(hataMetni(e, t('ozluk.gorevDurumHata')))
  }
}
const gorevSilOnayAc = (gorev) => {
  onayAc({
    baslik: t('ozluk.gorevSil'),
    mesaj: t('ozluk.gorevSilOnay', { ad: gorev.baslik || '' }),
    onayLabel: t('common.delete'),
    tehlikeli: true,
    islem: async () => {
      try {
        const res = await ozlukAPI.gorevSil(gorev.id)
        if (!dosyaVerisiniUygula(res?.data)) await dosyaYukle(seciliDosyaId.value)
      } catch (e) {
        throw new Error(hataMetni(e, t('ozluk.gorevSilHata')))
      }
      toastBildirim.basarili(t('ozluk.gorevSilindi'))
      await Promise.allSettled([dosyalarYukle(), ozetYukle()])
    }
  })
}

/* ------------------------- Hatirlatmalar ------------------------- */
const hatirlatmalar = reactive({ yaklasan: [], dolan: [] })
const hatirlatmaYukleniyor = ref(false)
const hatirlatmaYuklendi = ref(false)
const hatirlatmaHata = ref('')

const hatirlatmalariYukle = async () => {
  hatirlatmaYukleniyor.value = true
  hatirlatmaHata.value = ''
  try {
    const res = await ozlukAPI.hatirlatmalar()
    const veri = res?.data || {}
    hatirlatmalar.yaklasan = Array.isArray(veri.yaklasan) ? veri.yaklasan : []
    hatirlatmalar.dolan = Array.isArray(veri.dolan) ? veri.dolan : []
    hatirlatmaYuklendi.value = true
  } catch (e) {
    hatirlatmaHata.value = hataMetni(e, t('ozluk.hatirlatmaHata'))
  } finally {
    hatirlatmaYukleniyor.value = false
  }
}

/* ------------------------- Yasam dongusu ------------------------- */
onMounted(() => {
  ozetYukle()
  dosyalarYukle()
})
onUnmounted(() => {
  if (dosyaAramaZamanlayici) clearTimeout(dosyaAramaZamanlayici)
  if (personelAramaZamanlayici) clearTimeout(personelAramaZamanlayici)
})
</script>

<style scoped>
.oz-sayfa {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
  min-width: 0;
}
.oz-sekmeler {
  display: flex;
  gap: var(--space-1);
  border-bottom: 1px solid var(--border);
  overflow-x: auto;
}
.oz-sekme {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  min-height: var(--dokunma-hedef);
  padding: var(--space-2) var(--space-4);
  border: 0;
  border-bottom: 2px solid transparent;
  background: transparent;
  color: var(--text-secondary);
  font-size: var(--font-md);
  font-weight: var(--weight-medium);
  white-space: nowrap;
  cursor: pointer;
  transition: color var(--dur-fast) ease, border-color var(--dur-fast) ease;
}
.oz-sekme:hover {
  color: var(--text-primary);
}
.oz-sekme--aktif {
  color: var(--accent-text);
  border-bottom-color: var(--accent);
  font-weight: var(--weight-semibold);
}
.oz-sekme:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.oz-panel {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  min-width: 0;
}
.oz-kpi-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: var(--space-3);
}
.oz-filtreler {
  display: grid;
  grid-template-columns: minmax(200px, 1fr) minmax(160px, 220px) auto;
  gap: var(--space-3);
  align-items: end;
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
}
.oz-filtreler--iki {
  grid-template-columns: minmax(200px, 1fr) minmax(160px, 220px) auto;
}
.filtre-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
}
.filtre-alan--temizle {
  align-self: end;
}
.filtre-etiket {
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
}
.filtre-girdi {
  position: relative;
  display: flex;
  align-items: center;
}
.filtre-girdi > i {
  position: absolute;
  left: var(--space-3);
  color: var(--text-muted);
  pointer-events: none;
}
.filtre-girdi :deep(input) {
  padding-left: calc(var(--space-6) + var(--space-1));
}
.oz-hata {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-wrap: wrap;
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--danger-border);
  border-radius: var(--radius-md);
  background: var(--danger-soft);
  color: var(--danger-on-soft);
  font-size: var(--font-sm);
}
.oz-hata span {
  flex: 1 1 200px;
  min-width: 0;
  overflow-wrap: anywhere;
}
.oz-iskelet {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.oz-tablo-alan {
  overflow-x: auto;
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
}
.oz-tablo {
  width: 100%;
  border-collapse: collapse;
  font-size: var(--font-sm);
}
.oz-tablo th,
.oz-tablo td {
  padding: var(--space-2) var(--space-3);
  border-bottom: 1px solid var(--border);
  text-align: left;
  vertical-align: middle;
}
.oz-tablo tbody tr:last-child > td {
  border-bottom: 0;
}
.oz-tablo thead th {
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  color: var(--text-muted);
  white-space: nowrap;
}
.oz-sayi {
  text-align: right;
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}
.oz-no {
  font-size: var(--font-xs);
  font-weight: var(--weight-bold);
  color: var(--accent-text);
  font-variant-numeric: tabular-nums;
}
.oz-ad {
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.oz-aciklama {
  font-size: var(--font-xs);
  color: var(--text-secondary);
  overflow-wrap: anywhere;
}
.oz-hucre-ana {
  display: block;
  color: var(--text-primary);
  font-weight: var(--weight-medium);
  overflow-wrap: anywhere;
}
.oz-hucre-alt {
  display: block;
  margin-top: var(--space-1);
  font-size: var(--font-xs);
  color: var(--text-muted);
  overflow-wrap: anywhere;
}
.oz-uyari-sayi {
  color: var(--danger-text);
  font-weight: var(--weight-semibold);
}
.oz-kalan--negatif {
  color: var(--danger-text);
  font-weight: var(--weight-semibold);
}
.oz-bolum-baslik {
  margin: var(--space-3) 0 0;
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.oz-bolum-ust {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.oz-bolum-ust .oz-bolum-baslik {
  margin-top: 0;
}
.oz-sayfalama {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: var(--space-3);
}
.sayfa-bilgi {
  font-size: var(--font-sm);
  color: var(--text-secondary);
  font-variant-numeric: tabular-nums;
}
.oz-durum {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-4);
  color: var(--text-secondary);
  font-size: var(--font-sm);
}
.oz-detay-ust {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.oz-etiketler {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
}
.oz-durum-aksiyonlar {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
}
.oz-kart-meta {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-wrap: wrap;
  margin-top: var(--space-2);
  font-size: var(--font-xs);
  color: var(--text-secondary);
}
.oz-meta {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  min-width: 0;
  overflow-wrap: anywhere;
}
.oz-meta i {
  color: var(--text-muted);
}
.oz-alt-sekmeler {
  display: flex;
  gap: var(--space-1);
  margin-top: var(--space-3);
  border-bottom: 1px solid var(--border);
  overflow-x: auto;
}
.oz-alt-sekme {
  display: inline-flex;
  align-items: center;
  min-height: var(--dokunma-hedef);
  padding: var(--space-2) var(--space-3);
  border: 0;
  border-bottom: 2px solid transparent;
  background: transparent;
  color: var(--text-secondary);
  font-size: var(--font-sm);
  font-weight: var(--weight-medium);
  white-space: nowrap;
  cursor: pointer;
  transition: color var(--dur-fast) ease, border-color var(--dur-fast) ease;
}
.oz-alt-sekme:hover {
  color: var(--text-primary);
}
.oz-alt-sekme--aktif {
  color: var(--accent-text);
  border-bottom-color: var(--accent);
  font-weight: var(--weight-semibold);
}
.oz-alt-sekme:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.oz-alt-panel {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  padding-top: var(--space-2);
  min-width: 0;
}
.oz-satir-aksiyon {
  display: flex;
  align-items: center;
  gap: var(--space-1);
  flex-wrap: wrap;
}
.oz-not {
  margin: 0;
  padding: var(--space-3) var(--space-4);
  border: 1px dashed var(--border);
  border-radius: var(--radius-md);
  font-size: var(--font-sm);
  color: var(--text-muted);
}
.oz-gorev-liste {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.oz-gorev-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
  min-width: 0;
}
.oz-kart-ust {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.oz-kart-baslik {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
}
.oz-sira {
  color: var(--accent-text);
  font-variant-numeric: tabular-nums;
}
.oz-kart-aksiyonlar {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
  padding-top: var(--space-2);
  border-top: 1px solid var(--border);
}
.oz-zaman-cizelgesi {
  list-style: none;
  margin: 0;
  padding: 0 0 0 var(--space-4);
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  border-left: 2px solid var(--border);
}
.oz-olay {
  position: relative;
  display: flex;
  gap: var(--space-2);
  min-width: 0;
}
.oz-olay-nokta {
  position: absolute;
  left: calc(-1 * var(--space-4) - var(--space-1));
  top: var(--space-1);
  width: var(--space-3);
  height: var(--space-3);
  border-radius: var(--radius-pill);
  background: var(--accent);
}
.oz-olay-icerik {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
}
.oz-olay-ust {
  display: flex;
  align-items: baseline;
  gap: var(--space-2);
  flex-wrap: wrap;
}
.oz-olay-metin {
  margin: 0;
  font-size: var(--font-sm);
  line-height: 1.5;
  color: var(--text-secondary);
  overflow-wrap: anywhere;
  white-space: pre-wrap;
}
.oz-bilgi-form {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  max-width: 560px;
}
.oz-bilgi-aksiyon {
  display: flex;
  justify-content: flex-start;
}
.oz-switch-alan {
  display: flex;
  align-items: center;
  gap: var(--space-2);
}
.form-grid {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
}
.form-iki-kolon {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  column-gap: var(--space-4);
}
.alan-hata {
  margin: 0;
  font-size: var(--font-xs);
  color: var(--danger-text);
}
.onay-mesaj {
  margin: 0;
  font-size: var(--font-sm);
  line-height: 1.5;
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
@media (max-width: 1200px) {
  .oz-kpi-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}
@media (max-width: 900px) {
  .oz-filtreler,
  .oz-filtreler--iki {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
@media (max-width: 640px) {
  .oz-kpi-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .oz-filtreler,
  .oz-filtreler--iki {
    grid-template-columns: 1fr;
  }
  .oz-filtreler .filtre-alan--temizle {
    justify-self: start;
  }
  .form-iki-kolon {
    grid-template-columns: 1fr;
  }
  .oz-kart-aksiyonlar :deep(.p-button),
  .oz-durum-aksiyonlar :deep(.p-button),
  .oz-satir-aksiyon :deep(.p-button) {
    min-height: var(--dokunma-hedef);
  }
}
@media (prefers-reduced-motion: reduce) {
  .oz-sekme,
  .oz-alt-sekme {
    transition: none;
  }
}
</style>
