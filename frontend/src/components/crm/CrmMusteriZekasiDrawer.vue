<template>
  <AppDialog
    :visible="visible"
    :header="baslik"
    size="xl"
    modal
    @update:visible="emit('update:visible', $event)"
  >
    <div
      class="musteri-360"
      data-test="crm-musteri-360"
    >
      <div
        v-if="yukleniyor"
        class="m360-yukleniyor"
        role="status"
        aria-live="polite"
      >
        <span class="m360-yukleniyor-metin">{{ t('crmZeka.drawerYukleniyor') }}</span>
        <SkeletonLoader
          :count="6"
          height="22px"
        />
      </div>

      <div
        v-else-if="hata"
        class="m360-hata"
        role="alert"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ hata }}</span>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="yukle(props.cariId)"
        />
      </div>

      <EmptyState
        v-else-if="!musteri"
        icon="pi pi-user"
        :message="t('crmZeka.drawerBos')"
      />

      <template v-else>
        <!-- Kimlik ozeti -->
        <div class="m360-kimlik">
          <div class="m360-kimlik-sol">
            <h3 class="m360-ad">
              {{ musteri.cariAd }}
            </h3>
            <div class="m360-meta">
              <span v-if="musteri.telefon"><i
                class="pi pi-phone"
                aria-hidden="true"
              /> {{ musteri.telefon }}</span>
              <span v-if="musteri.email"><i
                class="pi pi-envelope"
                aria-hidden="true"
              /> {{ musteri.email }}</span>
              <span><i
                class="pi pi-user"
                aria-hidden="true"
              /> {{ musteri.temsilciAd || t('crmZeka.atanmamis') }}</span>
            </div>
          </div>
          <div class="m360-kimlik-sag">
            <Tag
              v-if="musteri.segment"
              :value="segmentEtiketi(musteri.segment)"
              severity="info"
            />
            <Tag
              v-if="seviyeKodu"
              :value="seviyeEtiketi(seviyeKodu)"
              :severity="seviyeSeverity(seviyeKodu)"
            />
          </div>
        </div>

        <!-- Sekmeler -->
        <div
          class="m360-sekmeler"
          role="tablist"
          :aria-label="t('crmZeka.title')"
        >
          <button
            v-for="s in sekmeler"
            :id="`m360-tab-${s.id}`"
            :key="s.id"
            type="button"
            role="tab"
            class="m360-sekme"
            :class="{ 'm360-sekme--aktif': aktifSekme === s.id }"
            :aria-selected="aktifSekme === s.id ? 'true' : 'false'"
            :aria-controls="`m360-panel-${s.id}`"
            :tabindex="aktifSekme === s.id ? 0 : -1"
            :data-test="`m360-tab-${s.id}`"
            @click="aktifSekme = s.id"
            @keydown.right.prevent="sekmeKaydir(1)"
            @keydown.left.prevent="sekmeKaydir(-1)"
          >
            {{ s.label }}
          </button>
        </div>

        <section
          :id="`m360-panel-${aktifSekme}`"
          class="m360-panel"
          role="tabpanel"
          :aria-labelledby="`m360-tab-${aktifSekme}`"
        >
          <!-- OZET -->
          <div
            v-if="aktifSekme === 'ozet'"
            class="m360-bolum"
          >
            <dl class="metrik-grid">
              <div class="metrik-kart metrik-kart--genis">
                <dt>{{ t('crmZeka.metrikSegment') }}</dt>
                <dd>
                  <strong>{{ segmentEtiketi(metrik.segment) }}</strong>
                  <span
                    v-if="metrik.segmentGerekce"
                    class="metrik-alt"
                  >{{ t('crmZeka.segmentGerekce', { gerekce: metrik.segmentGerekce }) }}</span>
                </dd>
              </div>
              <div class="metrik-kart">
                <dt>{{ t('crmZeka.metrikRisk') }}</dt>
                <dd>
                  <strong>{{ seviyeEtiketi(metrik.riskSeviyesi) }} · {{ metrik.riskSkoru ?? '-' }}</strong>
                  <span
                    v-if="metrik.riskGuveni"
                    class="metrik-alt"
                  >{{ t('crmZeka.metrikGuven', { guven: seviyeEtiketi(metrik.riskGuveni) }) }}</span>
                </dd>
              </div>
              <div class="metrik-kart">
                <dt>{{ t('crmZeka.metrikBeklenenAralik') }}</dt>
                <dd>
                  <strong>{{ t('crmZeka.metrikBeklenenAralikDeger', { gun: gunMetni(metrik.beklenenAralikGun) }) }}</strong>
                </dd>
              </div>
              <div class="metrik-kart">
                <dt>{{ t('crmZeka.metrikGecikmeOrani') }}</dt>
                <dd>
                  <strong>{{ carpanMetni(metrik.gecikmeOrani, locale) }}</strong>
                </dd>
              </div>
              <div class="metrik-kart">
                <dt>{{ t('crmZeka.metrikGecenGun') }}</dt>
                <dd>
                  <strong>{{ gunMetni(metrik.gecenGun) }}</strong>
                  <span class="metrik-alt">{{ t('crmZeka.metrikSonAlisveris') }}: {{ formatTarih(metrik.sonAlisverisTarihi) }}</span>
                </dd>
              </div>
              <div class="metrik-kart">
                <dt>{{ t('crmZeka.metrikFaturaCiro') }}</dt>
                <dd>
                  <strong>{{ metrik.faturaSayisi ?? 0 }}</strong>
                  <span class="metrik-alt">{{ formatCurrency(metrik.toplamCiro) }}</span>
                </dd>
              </div>
              <div class="metrik-kart">
                <dt>{{ t('crmZeka.metrikBrutKar') }}</dt>
                <dd>
                  <strong>{{ formatCurrency(metrik.brutKar) }}</strong>
                  <span class="metrik-alt">{{ t('crmZeka.metrikMarj') }}: {{ yuzdeMetni(metrik.karMarjiYuzde, locale) }}</span>
                </dd>
              </div>
              <div class="metrik-kart">
                <dt>{{ t('crmZeka.metrikOrtalamaSepet') }}</dt>
                <dd>
                  <strong>{{ formatCurrency(metrik.ortalamaSiparisTutari) }}</strong>
                  <span class="metrik-alt">{{ t('crmZeka.metrikMedyanSepet') }}: {{ formatCurrency(metrik.medyanSiparisTutari) }}</span>
                </dd>
              </div>
              <div class="metrik-kart">
                <dt>{{ t('crmZeka.metrikLtvGerceklesen') }}</dt>
                <dd>
                  <strong>{{ formatCurrency(metrik.ltvGerceklesen) }}</strong>
                  <span class="metrik-alt">{{ t('crmZeka.metrikLtvTahmini') }}: {{ formatCurrency(metrik.ltvTahmini12Ay) }}</span>
                </dd>
              </div>
            </dl>

            <div class="m360-blok">
              <h4 class="m360-altbaslik">
                {{ t('crmZeka.riskGerekceleri') }}
              </h4>
              <ul
                v-if="metrik.riskGerekceleri?.length"
                class="m360-liste"
                data-test="m360-risk-gerekceleri"
              >
                <li
                  v-for="(g, i) in metrik.riskGerekceleri"
                  :key="i"
                >
                  {{ g }}
                </li>
              </ul>
              <p
                v-else
                class="m360-bos-metin"
              >
                {{ t('crmZeka.riskGerekceYok') }}
              </p>
            </div>

            <div class="m360-blok">
              <h4 class="m360-altbaslik">
                {{ t('crmZeka.aktifSinyal') }}
              </h4>
              <div
                v-if="musteri.aktifRiskSinyali"
                class="m360-sinyal"
                data-test="m360-aktif-sinyal"
              >
                <div class="m360-sinyal-ust">
                  <Tag
                    :value="seviyeEtiketi(musteri.aktifRiskSinyali.seviye)"
                    :severity="seviyeSeverity(musteri.aktifRiskSinyali.seviye)"
                  />
                  <span class="m360-sinyal-skor">{{ t('crmZeka.sutunSkor') }}: {{ musteri.aktifRiskSinyali.skor ?? '-' }}</span>
                  <span class="m360-sinyal-skor">{{ t('crmZeka.sutunGecikme') }}: {{ carpanMetni(musteri.aktifRiskSinyali.gecikmeOrani, locale) }}</span>
                </div>
                <p
                  v-if="musteri.aktifRiskSinyali.gerekceler?.length"
                  class="m360-sinyal-gerekce"
                >
                  {{ musteri.aktifRiskSinyali.gerekceler.join(' · ') }}
                </p>
                <p class="m360-sinyal-gorev">
                  <i
                    class="pi pi-flag"
                    aria-hidden="true"
                  />
                  {{
                    musteri.aktifRiskSinyali.gorevId
                      ? t('crmZeka.gorevVar', { baslik: musteri.aktifRiskSinyali.gorevBaslik || `#${musteri.aktifRiskSinyali.gorevId}` })
                      : t('crmZeka.gorevYok')
                  }}
                </p>
              </div>
              <p
                v-else
                class="m360-bos-metin"
              >
                {{ t('crmZeka.aktifSinyalYok') }}
              </p>
            </div>

            <div class="m360-blok">
              <h4 class="m360-altbaslik">
                {{ t('crmZeka.acikGorevler') }}
              </h4>
              <ul
                v-if="musteri.acikGorevler?.length"
                class="m360-gorev-listesi"
              >
                <li
                  v-for="g in musteri.acikGorevler"
                  :key="g.id"
                  class="m360-gorev"
                >
                  <div class="m360-gorev-ust">
                    <strong>{{ g.baslik }}</strong>
                    <Tag
                      v-if="g.oncelik"
                      :value="oncelikEtiketi(g.oncelik)"
                      :severity="oncelikSeverity(g.oncelik)"
                    />
                  </div>
                  <p
                    v-if="g.aciklama"
                    class="m360-gorev-aciklama"
                  >
                    {{ g.aciklama }}
                  </p>
                  <span
                    v-if="g.bitisTarihi"
                    class="metrik-alt"
                  >{{ formatTarih(g.bitisTarihi) }}</span>
                </li>
              </ul>
              <p
                v-else
                class="m360-bos-metin"
              >
                {{ t('crmZeka.acikGorevYok') }}
              </p>
            </div>

            <div class="m360-blok">
              <h4 class="m360-altbaslik">
                {{ t('crmZeka.urunOnerileri') }}
              </h4>
              <div
                v-if="oneriler.length"
                class="oneriler-grid"
              >
                <div
                  v-for="o in oneriler"
                  :key="`${o.stokId}-${o.kaynak}`"
                  class="oneri-kart"
                >
                  <div class="oneri-ust">
                    <strong>{{ o.urunAd || `#${o.stokId}` }}</strong>
                    <Tag
                      :value="kaynakEtiketi(o.kaynak)"
                      :severity="o.kaynak === 'BIREYSEL' ? 'info' : o.kaynak === 'BIRLIKTE' ? 'success' : 'warning'"
                    />
                  </div>
                  <p class="oneri-gerekce">
                    {{ o.gerekce }}
                  </p>
                  <span class="metrik-alt">{{ t('crmZeka.oneriSkor', { skor: o.skor ?? '-' }) }}</span>
                  <span
                    v-if="o.tahminiYenidenAlimTarihi"
                    class="metrik-alt"
                  >{{ t('crmZeka.oneriTahminiTarih', { tarih: formatTarih(o.tahminiYenidenAlimTarihi) }) }}</span>
                </div>
              </div>
              <p
                v-else
                class="m360-bos-metin"
              >
                {{ t('crmZeka.urunOneriYok') }}
              </p>
            </div>
          </div>

          <!-- PROFIL & OZEL GUNLER -->
          <div
            v-else-if="aktifSekme === 'profil'"
            class="m360-bolum"
          >
            <form
              class="profil-form"
              novalidate
              @submit.prevent="profiliKaydet"
            >
              <h4 class="m360-altbaslik">
                {{ t('crmZeka.profilBaslik') }}
              </h4>
              <div class="form-grid">
                <div class="form-alan">
                  <label for="m360-dogum-gun">{{ t('crmZeka.profilDogumGunu') }}</label>
                  <InputNumber
                    id="m360-dogum-gun"
                    v-model="profilForm.dogumGunu"
                    :min="1"
                    :max="31"
                    :placeholder="t('crmZeka.dogumGunuIpucu')"
                    input-id="m360-dogum-gun"
                    data-test="m360-dogum-gunu"
                  />
                </div>
                <div class="form-alan">
                  <label for="m360-dogum-ay">{{ t('crmZeka.profilDogumAyi') }}</label>
                  <InputNumber
                    id="m360-dogum-ay"
                    v-model="profilForm.dogumAyi"
                    :min="1"
                    :max="12"
                    :placeholder="t('crmZeka.dogumAyiIpucu')"
                    input-id="m360-dogum-ay"
                    data-test="m360-dogum-ayi"
                  />
                </div>
                <div class="form-alan form-alan--anahtar">
                  <span class="form-alan-etiket">{{ t('crmZeka.iletisimIzni') }}</span>
                  <ToggleSwitch
                    v-model="profilForm.iletisimIzni"
                    :aria-label="t('crmZeka.iletisimIzni')"
                    data-test="m360-iletisim-izni"
                  />
                </div>
              </div>
              <p
                v-if="profilHata"
                class="hata-metin"
                role="alert"
              >
                {{ profilHata }}
              </p>
              <div class="profil-aksiyon">
                <Button
                  type="submit"
                  :label="t('crmZeka.profilKaydet')"
                  icon="pi pi-check"
                  :loading="profilKaydediliyor"
                  data-test="m360-profil-kaydet"
                />
              </div>
            </form>

            <div class="m360-blok">
              <h4 class="m360-altbaslik">
                {{ t('crmZeka.ozelGunler') }}
              </h4>
              <ul
                v-if="ozelGunler.length"
                class="ozelgun-listesi"
              >
                <li
                  v-for="og in ozelGunler"
                  :key="og.id"
                  class="ozelgun-satir"
                  data-test="m360-ozelgun-satir"
                >
                  <div class="ozelgun-bilgi">
                    <strong>{{ og.ad }}</strong>
                    <span class="metrik-alt">{{ gunMetni(og.gun) }}.{{ gunMetni(og.ay) }} · {{ t('crmZeka.ozelGunHatirlatma') }}: {{ gunMetni(og.hatirlatmaGunOnce) }}</span>
                  </div>
                  <template v-if="silinecekOzelGunId === og.id">
                    <span class="ozelgun-onay-metni">{{ t('crmZeka.ozelGunSilOnay', { ad: og.ad }) }}</span>
                    <Button
                      :label="t('common.evetSil')"
                      severity="danger"
                      size="small"
                      data-test="m360-ozelgun-sil-onayla"
                      @click="ozelGunuSil(og.id)"
                    />
                    <Button
                      :label="t('common.vazgec')"
                      size="small"
                      text
                      data-test="m360-ozelgun-sil-vazgec"
                      @click="silinecekOzelGunId = null"
                    />
                  </template>
                  <Button
                    v-else
                    icon="pi pi-trash"
                    :aria-label="t('crmZeka.sil')"
                    severity="danger"
                    size="small"
                    text
                    data-test="m360-ozelgun-sil"
                    @click="silinecekOzelGunId = og.id"
                  />
                </li>
              </ul>
              <p
                v-else
                class="m360-bos-metin"
              >
                {{ t('crmZeka.ozelGunKaydiYok') }}
              </p>

              <form
                class="ozelgun-form"
                novalidate
                @submit.prevent="ozelGunEkle"
              >
                <div class="form-alan form-alan--genis">
                  <label for="m360-og-ad">{{ t('crmZeka.ozelGunAd') }}</label>
                  <InputText
                    id="m360-og-ad"
                    v-model="ozelGunForm.ad"
                    class="w-full"
                    data-test="m360-og-ad"
                  />
                </div>
                <div class="form-alan">
                  <label for="m360-og-gun">{{ t('crmZeka.ozelGunGun') }}</label>
                  <InputNumber
                    id="m360-og-gun"
                    v-model="ozelGunForm.gun"
                    :min="1"
                    :max="31"
                    input-id="m360-og-gun"
                    data-test="m360-og-gun"
                  />
                </div>
                <div class="form-alan">
                  <label for="m360-og-ay">{{ t('crmZeka.ozelGunAy') }}</label>
                  <InputNumber
                    id="m360-og-ay"
                    v-model="ozelGunForm.ay"
                    :min="1"
                    :max="12"
                    input-id="m360-og-ay"
                    data-test="m360-og-ay"
                  />
                </div>
                <div class="form-alan">
                  <label for="m360-og-hatirlatma">{{ t('crmZeka.ozelGunHatirlatma') }}</label>
                  <InputNumber
                    id="m360-og-hatirlatma"
                    v-model="ozelGunForm.hatirlatmaGunOnce"
                    :min="0"
                    :max="30"
                    input-id="m360-og-hatirlatma"
                    data-test="m360-og-hatirlatma"
                  />
                </div>
                <div class="ozelgun-ekle-aksiyon">
                  <Button
                    type="submit"
                    :label="t('crmZeka.ozelGunEkle')"
                    icon="pi pi-plus"
                    size="small"
                    :loading="ozelGunEkleniyor"
                    data-test="m360-og-ekle"
                  />
                </div>
              </form>
            </div>
          </div>

          <!-- FIYAT GECMISI -->
          <div
            v-else-if="aktifSekme === 'fiyat'"
            class="m360-bolum"
          >
            <div
              v-if="fiyatYukleniyor"
              class="m360-yukleniyor"
            >
              <SkeletonLoader
                :count="4"
                height="20px"
              />
            </div>
            <div
              v-else-if="fiyatlar.length === 0"
              class="m360-bos"
            >
              <EmptyState
                kompakt
                icon="pi pi-history"
                :message="t('crmZeka.fiyatGecmisiBos')"
              />
            </div>
            <div
              v-else
              class="tablo-kaydir"
            >
              <table class="zeka-tablo">
                <thead>
                  <tr>
                    <th scope="col">
                      {{ t('crmZeka.fiyatTarih') }}
                    </th>
                    <th scope="col">
                      {{ t('crmZeka.urun') }}
                    </th>
                    <th scope="col">
                      {{ t('crmZeka.eskiFiyat') }}
                    </th>
                    <th scope="col">
                      {{ t('crmZeka.yeniFiyat') }}
                    </th>
                    <th scope="col">
                      {{ t('crmZeka.degistiren') }}
                    </th>
                    <th scope="col">
                      {{ t('crmZeka.kaynak') }}
                    </th>
                  </tr>
                </thead>
                <tbody>
                  <tr
                    v-for="f in fiyatlar"
                    :key="f.id"
                  >
                    <td>{{ formatTarih(f.degisimTarihi) }}</td>
                    <td>{{ f.urunAd || `#${f.stokId}` }}</td>
                    <td>{{ formatCurrency(f.eskiFiyat) }}</td>
                    <td>{{ formatCurrency(f.yeniFiyat) }}</td>
                    <td>{{ f.degistirenKullaniciAd || '-' }}</td>
                    <td>{{ f.kaynak || '-' }}</td>
                  </tr>
                </tbody>
              </table>
            </div>
          </div>

          <!-- ZIYARETLER -->
          <div
            v-else-if="aktifSekme === 'ziyaretler'"
            class="m360-bolum"
          >
            <div
              v-if="ziyaretYukleniyor"
              class="m360-yukleniyor"
            >
              <SkeletonLoader
                :count="4"
                height="20px"
              />
            </div>
            <EmptyState
              v-else-if="ziyaretListesi.length === 0"
              kompakt
              icon="pi pi-calendar"
              :message="t('crmZeka.ziyaretMusteriBos')"
            />
            <div
              v-else
              class="tablo-kaydir"
            >
              <table class="zeka-tablo">
                <thead>
                  <tr>
                    <th scope="col">
                      {{ t('crmZeka.ziyaretPlanlanan') }}
                    </th>
                    <th scope="col">
                      {{ t('crmZeka.ziyaretTur') }}
                    </th>
                    <th scope="col">
                      {{ t('crmZeka.ziyaretDurum') }}
                    </th>
                    <th scope="col">
                      {{ t('crmZeka.ziyaretNot') }}
                    </th>
                  </tr>
                </thead>
                <tbody>
                  <tr
                    v-for="z in ziyaretListesi"
                    :key="z.id"
                  >
                    <td>{{ formatTarihSaat(z.planlananTarih) }}</td>
                    <td>{{ turEtiketi(z.tur) }}</td>
                    <td>
                      <Tag
                        :value="ziyaretDurumEtiketi(z.durum)"
                        :severity="ziyaretDurumSeverity(z)"
                      />
                    </td>
                    <td>{{ z.notlar || '-' }}</td>
                  </tr>
                </tbody>
              </table>
            </div>
          </div>

          <!-- SIKAYETLER -->
          <div
            v-else-if="aktifSekme === 'sikayetler'"
            class="m360-bolum"
          >
            <div
              v-if="sikayetYukleniyor"
              class="m360-yukleniyor"
            >
              <SkeletonLoader
                :count="4"
                height="20px"
              />
            </div>
            <EmptyState
              v-else-if="sikayetListesi.length === 0"
              kompakt
              icon="pi pi-exclamation-circle"
              :message="t('crmZeka.sikayetMusteriBos')"
            />
            <div
              v-else
              class="tablo-kaydir"
            >
              <table class="zeka-tablo">
                <thead>
                  <tr>
                    <th scope="col">
                      {{ t('crmZeka.acilis') }}
                    </th>
                    <th scope="col">
                      {{ t('crmZeka.baslik') }}
                    </th>
                    <th scope="col">
                      {{ t('crmZeka.oncelik') }}
                    </th>
                    <th scope="col">
                      {{ t('crmZeka.ziyaretDurum') }}
                    </th>
                  </tr>
                </thead>
                <tbody>
                  <tr
                    v-for="s in sikayetListesi"
                    :key="s.id"
                  >
                    <td>{{ formatTarih(s.acilisTarihi) }}</td>
                    <td>{{ s.baslik }}</td>
                    <td>
                      <Tag
                        :value="oncelikEtiketi(s.oncelik)"
                        :severity="oncelikSeverity(s.oncelik)"
                      />
                    </td>
                    <td>
                      <Tag
                        :value="sikayetDurumEtiketi(s.durum)"
                        :severity="sikayetDurumSeverity(s.durum)"
                      />
                    </td>
                  </tr>
                </tbody>
              </table>
            </div>
          </div>

          <!-- ANKET CEVAPLARI -->
          <div
            v-else-if="aktifSekme === 'cevaplar'"
            class="m360-bolum"
          >
            <div
              v-if="cevapYukleniyor"
              class="m360-yukleniyor"
            >
              <SkeletonLoader
                :count="4"
                height="20px"
              />
            </div>
            <EmptyState
              v-else-if="cevapListesi.length === 0"
              kompakt
              icon="pi pi-comment"
              :message="t('crmZeka.cevapMusteriBos')"
            />
            <div
              v-else
              class="tablo-kaydir"
            >
              <table class="zeka-tablo">
                <thead>
                  <tr>
                    <th scope="col">
                      {{ t('crmZeka.tarih') }}
                    </th>
                    <th scope="col">
                      {{ t('crmZeka.anket') }}
                    </th>
                    <th scope="col">
                      {{ t('crmZeka.puan') }}
                    </th>
                    <th scope="col">
                      {{ t('crmZeka.yorum') }}
                    </th>
                  </tr>
                </thead>
                <tbody>
                  <tr
                    v-for="c in cevapListesi"
                    :key="c.id"
                  >
                    <td>{{ formatTarih(c.olusturmaTarihi) }}</td>
                    <td>{{ c.anketBaslik || c.anketTur }}</td>
                    <td>{{ c.puan }}</td>
                    <td>{{ c.yorum || '-' }}</td>
                  </tr>
                </tbody>
              </table>
            </div>
          </div>
        </section>
      </template>
    </div>
  </AppDialog>
</template>

<script setup>
import { ref, computed, watch, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import AppDialog from '../AppDialog.vue'
import SkeletonLoader from '../SkeletonLoader.vue'
import EmptyState from '../EmptyState.vue'
import Button from 'primevue/button'
import Tag from 'primevue/tag'
import InputText from 'primevue/inputtext'
import InputNumber from 'primevue/inputnumber'
import ToggleSwitch from 'primevue/toggleswitch'
import { crmZekaAPI } from '../../api/index.js'
import { useToastBildirim } from '../../composables/useToastBildirim.js'
import { formatCurrency, formatTarih, formatTarihSaat } from '../../utils/format.js'
import { carpanMetni, gecmisTarihMi, gunMetni, yuzdeMetni } from '../../utils/crmZekaFormat.js'

const props = defineProps({
  visible: { type: Boolean, default: false },
  cariId: { type: [Number, String], default: null }
})
const emit = defineEmits(['update:visible'])

const { t, locale } = useI18n()
const toastBildirim = useToastBildirim()

const yukleniyor = ref(false)
const hata = ref('')
const musteri = ref(null)
const profil = ref(null)
const oneriler = ref([])
const aktifSekme = ref('ozet')

const fiyatlar = ref([])
const fiyatYukleniyor = ref(false)
const fiyatYuklendi = ref(false)
const ziyaretListesi = ref([])
const ziyaretYukleniyor = ref(false)
const ziyaretYuklendi = ref(false)
const sikayetListesi = ref([])
const sikayetYukleniyor = ref(false)
const sikayetYuklendi = ref(false)
const cevapListesi = ref([])
const cevapYukleniyor = ref(false)
const cevapYuklendi = ref(false)

const profilForm = ref({ dogumGunu: null, dogumAyi: null, iletisimIzni: false })
const profilHata = ref('')
const profilKaydediliyor = ref(false)

const ozelGunForm = ref({ ad: '', gun: 1, ay: 1, hatirlatmaGunOnce: 3 })
const ozelGunEkleniyor = ref(false)
const silinecekOzelGunId = ref(null)

let istekSayisi = 0

const metrik = computed(() => musteri.value?.metrik || {})
const seviyeKodu = computed(() => metrik.value.riskSeviyesi || musteri.value?.aktifRiskSinyali?.seviye || '')
const ozelGunler = computed(() => profil.value?.ozelGunler || musteri.value?.profil?.ozelGunler || [])

const baslik = computed(() => {
  const ad = musteri.value?.cariAd || (props.cariId != null ? `#${props.cariId}` : '')
  if (!ad) return t('crmZeka.title')
  return t('crmZeka.drawerBaslik', { ad })
})

const sekmeler = computed(() => [
  { id: 'ozet', label: t('crmZeka.drawerOzet') },
  { id: 'profil', label: t('crmZeka.drawerProfil') },
  { id: 'fiyat', label: t('crmZeka.drawerFiyat') },
  { id: 'ziyaretler', label: t('crmZeka.drawerZiyaretler') },
  { id: 'sikayetler', label: t('crmZeka.drawerSikayetler') },
  { id: 'cevaplar', label: t('crmZeka.drawerCevaplar') }
])

const segmentEtiketi = (segment) => {
  if (!segment) return '-'
  const harita = {
    SADIK: 'crmZeka.segSadik',
    RISKLI: 'crmZeka.segRiskli',
    YENI: 'crmZeka.segYeni',
    POTANSIYEL: 'crmZeka.segPotansiyel',
    UYKUDA: 'crmZeka.segUykuda',
    SAMPION: 'crmZeka.segSampion',
    VIP_KARLI: 'crmZeka.segVipKarli',
    SESSIZ_RISKLI: 'crmZeka.segSessizRiskli',
    BORCLU_RISKLI: 'crmZeka.segBorcluRiskli',
    PASIF: 'crmZeka.segPasif',
    UYUYAN: 'crmZeka.segUyuyan',
    AKTIF: 'crmZeka.segAktif',
    GELISMEDE: 'crmZeka.segGelismede'
  }
  const anahtar = harita[segment]
  return anahtar ? t(anahtar) : String(segment).replace(/_/g, ' ')
}
const seviyeEtiketi = (seviye) => {
  const harita = {
    DUSUK: t('crmZeka.seviyeDUSUK'),
    ORTA: t('crmZeka.seviyeORTA'),
    YUKSEK: t('crmZeka.seviyeYUKSEK')
  }
  return harita[seviye] || seviye || '-'
}
const seviyeSeverity = (seviye) => ({ YUKSEK: 'danger', ORTA: 'warning', DUSUK: 'success' })[seviye] || 'secondary'
const kaynakEtiketi = (kaynak) => {
  const harita = {
    BIREYSEL: t('crmZeka.kaynakBIREYSEL'),
    BIRLIKTE: t('crmZeka.kaynakBIRLIKTE'),
    POPULER: t('crmZeka.kaynakPOPULER')
  }
  return harita[kaynak] || kaynak || '-'
}
const oncelikEtiketi = (oncelik) => {
  const harita = {
    DUSUK: t('crmZeka.oncelikDUSUK'),
    ORTA: t('crmZeka.oncelikORTA'),
    YUKSEK: t('crmZeka.oncelikYUKSEK'),
    KRITIK: t('crmZeka.oncelikKRITIK')
  }
  return harita[oncelik] || oncelik || '-'
}
const oncelikSeverity = (oncelik) => ({ KRITIK: 'danger', YUKSEK: 'danger', ORTA: 'warning', DUSUK: 'info' })[oncelik] || 'secondary'
const turEtiketi = (tur) => {
  const harita = {
    SAHA: t('crmZeka.turSAHA'),
    TELEFON: t('crmZeka.turTELEFON'),
    OFIS: t('crmZeka.turOFIS'),
    ONLINE: t('crmZeka.turONLINE')
  }
  return harita[tur] || tur || '-'
}
const ziyaretDurumEtiketi = (durum) => {
  const harita = {
    PLANLANDI: t('crmZeka.durumPLANLANDI'),
    TAMAMLANDI: t('crmZeka.durumTAMAMLANDI'),
    IPTAL: t('crmZeka.durumIPTAL')
  }
  return harita[durum] || durum || '-'
}
const ziyaretDurumSeverity = (z) => {
  if (z.durum === 'TAMAMLANDI') return 'success'
  if (z.durum === 'IPTAL') return 'secondary'
  return gecmisTarihMi(z.planlananTarih) ? 'danger' : 'info'
}
const sikayetDurumEtiketi = (durum) => {
  const harita = {
    ACIK: t('crmZeka.sikayetDurumACIK'),
    INCELENIYOR: t('crmZeka.sikayetDurumINCELENIYOR'),
    COZULDU: t('crmZeka.sikayetDurumCOZULDU'),
    KAPANDI: t('crmZeka.sikayetDurumKAPANDI')
  }
  return harita[durum] || durum || '-'
}
const sikayetDurumSeverity = (durum) => ({
  ACIK: 'info',
  INCELENIYOR: 'warning',
  COZULDU: 'success',
  KAPANDI: 'secondary'
})[durum] || 'info'

const profilFormunuDoldur = () => {
  profilForm.value = {
    dogumGunu: profil.value?.dogumGunu ?? null,
    dogumAyi: profil.value?.dogumAyi ?? null,
    iletisimIzni: !!profil.value?.iletisimIzni
  }
  profilHata.value = ''
}

const durumlariSifirla = () => {
  musteri.value = null
  profil.value = null
  oneriler.value = []
  hata.value = ''
  aktifSekme.value = 'ozet'
  fiyatlar.value = []
  fiyatYuklendi.value = false
  ziyaretListesi.value = []
  ziyaretYuklendi.value = false
  sikayetListesi.value = []
  sikayetYuklendi.value = false
  cevapListesi.value = []
  cevapYuklendi.value = false
  silinecekOzelGunId.value = null
  ozelGunForm.value = { ad: '', gun: 1, ay: 1, hatirlatmaGunOnce: 3 }
  profilForm.value = { dogumGunu: null, dogumAyi: null, iletisimIzni: false }
}

const yukle = async (cariId) => {
  if (cariId == null) return
  const istek = ++istekSayisi
  yukleniyor.value = true
  hata.value = ''
  try {
    const r = await crmZekaAPI.musteri(cariId)
    if (istek !== istekSayisi) return
    const d = r?.data || null
    musteri.value = d
    profil.value = d?.profil || null
    oneriler.value = Array.isArray(d?.oneriler) ? d.oneriler : []
    if (d && !d.profil) {
      try {
        const pr = await crmZekaAPI.profil(cariId)
        if (istek !== istekSayisi) return
        profil.value = pr?.data || null
      } catch {
        /* profil opsiyonel */
      }
    }
    profilFormunuDoldur()
  } catch (err) {
    if (istek !== istekSayisi) return
    hata.value = err?.response?.data?.message || t('crmZeka.drawerHata')
  } finally {
    if (istek === istekSayisi) yukleniyor.value = false
  }
}

const profilYukle = async () => {
  if (props.cariId == null) return
  try {
    const r = await crmZekaAPI.profil(props.cariId)
    profil.value = r?.data || null
    profilFormunuDoldur()
  } catch {
    /* mevcut profil korunur */
  }
}

const profiliKaydet = async () => {
  const gun = profilForm.value.dogumGunu
  const ay = profilForm.value.dogumAyi
  if (gun != null && (Number(gun) < 1 || Number(gun) > 31)) {
    profilHata.value = t('crmZeka.profilAralikHatasi')
    return
  }
  if (ay != null && (Number(ay) < 1 || Number(ay) > 12)) {
    profilHata.value = t('crmZeka.profilAralikHatasi')
    return
  }
  profilHata.value = ''
  profilKaydediliyor.value = true
  try {
    const payload = {
      dogumGunu: gun == null || gun === '' ? null : Number(gun),
      dogumAyi: ay == null || ay === '' ? null : Number(ay),
      iletisimIzni: !!profilForm.value.iletisimIzni
    }
    const r = await crmZekaAPI.profilKaydet(props.cariId, payload)
    const yeni = r?.data && typeof r.data === 'object' ? { ...(profil.value || {}), ...r.data } : { ...(profil.value || {}), ...payload }
    profil.value = yeni
    if (musteri.value) musteri.value = { ...musteri.value, profil: yeni }
    toastBildirim.basarili(t('crmZeka.profilKaydedildi'))
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('crmZeka.profilKaydetHatasi'))
  } finally {
    profilKaydediliyor.value = false
  }
}

const ozelGunEkle = async () => {
  const ad = String(ozelGunForm.value.ad || '').trim()
  if (!ad) {
    toastBildirim.uyari(t('crmZeka.ozelGunAdZorunlu'))
    return
  }
  const gun = Number(ozelGunForm.value.gun)
  const ay = Number(ozelGunForm.value.ay)
  if (!Number.isFinite(gun) || gun < 1 || gun > 31 || !Number.isFinite(ay) || ay < 1 || ay > 12) {
    toastBildirim.uyari(t('crmZeka.profilAralikHatasi'))
    return
  }
  ozelGunEkleniyor.value = true
  try {
    await crmZekaAPI.ozelGunEkle(props.cariId, {
      ad,
      gun,
      ay,
      hatirlatmaGunOnce: Number(ozelGunForm.value.hatirlatmaGunOnce) || 0
    })
    ozelGunForm.value = { ad: '', gun: 1, ay: 1, hatirlatmaGunOnce: 3 }
    toastBildirim.basarili(t('crmZeka.ozelGunEklendi'))
    await profilYukle()
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('crmZeka.islemBasarisiz'))
  } finally {
    ozelGunEkleniyor.value = false
  }
}

const ozelGunuSil = async (id) => {
  try {
    await crmZekaAPI.ozelGunSil(id)
    silinecekOzelGunId.value = null
    toastBildirim.basarili(t('crmZeka.ozelGunSilindi'))
    await profilYukle()
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('crmZeka.silmeHatasi'))
  }
}

const fiyatlariYukle = async () => {
  if (props.cariId == null || fiyatYuklendi.value) return
  fiyatYukleniyor.value = true
  try {
    const r = await crmZekaAPI.fiyatGecmisi(props.cariId, { limit: 50 })
    const d = r?.data
    fiyatlar.value = Array.isArray(d) ? d : Array.isArray(d?.content) ? d.content : []
    fiyatYuklendi.value = true
  } catch {
    fiyatlar.value = []
  } finally {
    fiyatYukleniyor.value = false
  }
}

const ziyaretleriYukle = async () => {
  if (props.cariId == null || ziyaretYuklendi.value) return
  ziyaretYukleniyor.value = true
  try {
    const r = await crmZekaAPI.ziyaretler({ cariId: props.cariId })
    const d = r?.data
    ziyaretListesi.value = Array.isArray(d) ? d : Array.isArray(d?.content) ? d.content : []
    ziyaretYuklendi.value = true
  } catch {
    ziyaretListesi.value = []
  } finally {
    ziyaretYukleniyor.value = false
  }
}

const sikayetleriYukle = async () => {
  if (props.cariId == null || sikayetYuklendi.value) return
  sikayetYukleniyor.value = true
  try {
    const r = await crmZekaAPI.sikayetler({ cariId: props.cariId })
    const d = r?.data
    sikayetListesi.value = Array.isArray(d) ? d : Array.isArray(d?.content) ? d.content : []
    sikayetYuklendi.value = true
  } catch {
    sikayetListesi.value = []
  } finally {
    sikayetYukleniyor.value = false
  }
}

const cevaplariYukle = async () => {
  if (props.cariId == null || cevapYuklendi.value) return
  cevapYukleniyor.value = true
  try {
    const r = await crmZekaAPI.anketCevaplari({ cariId: props.cariId, limit: 50 })
    const d = r?.data
    cevapListesi.value = Array.isArray(d) ? d : Array.isArray(d?.content) ? d.content : []
    cevapYuklendi.value = true
  } catch {
    cevapListesi.value = []
  } finally {
    cevapYukleniyor.value = false
  }
}

const sekmeKaydir = (yon) => {
  const sira = sekmeler.value.findIndex((s) => s.id === aktifSekme.value)
  const yeni = sekmeler.value[(sira + yon + sekmeler.value.length) % sekmeler.value.length]
  if (!yeni) return
  aktifSekme.value = yeni.id
  nextTick(() => {
    try {
      document.getElementById(`m360-tab-${yeni.id}`)?.focus()
    } catch {
      /* odak opsiyonel */
    }
  })
}

watch(
  () => [props.visible, props.cariId],
  ([gorunur, id]) => {
    if (!gorunur || id == null) return
    durumlariSifirla()
    yukle(id)
  },
  { immediate: true }
)

watch(aktifSekme, (sekme) => {
  if (sekme === 'fiyat') fiyatlariYukle()
  else if (sekme === 'ziyaretler') ziyaretleriYukle()
  else if (sekme === 'sikayetler') sikayetleriYukle()
  else if (sekme === 'cevaplar') cevaplariYukle()
})
</script>

<style scoped>
.musteri-360 {
  display: flex;
  flex-direction: column;
  gap: var(--space-5);
  min-width: 0;
}
.m360-yukleniyor {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  padding: var(--space-3) 0;
}
.m360-yukleniyor-metin {
  font-size: var(--font-md);
  color: var(--text-muted);
}
.m360-hata {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-wrap: wrap;
  padding: var(--space-4);
  border: 1px solid var(--danger-border);
  border-radius: var(--radius-md);
  background: var(--danger-soft);
  color: var(--danger-text);
  font-size: var(--font-md);
}
.m360-kimlik {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: var(--space-4);
  flex-wrap: wrap;
  padding: var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-muted);
}
.m360-kimlik-sol {
  min-width: 0;
  flex: 1 1 220px;
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.m360-kimlik-sag {
  display: flex;
  gap: var(--space-2);
  flex-wrap: wrap;
  align-items: center;
}
.m360-ad {
  margin: 0;
  font-size: var(--font-xl);
  font-weight: 700;
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.m360-meta {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2) var(--space-4);
  font-size: var(--font-sm);
  color: var(--text-muted);
}
.m360-meta span {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  min-width: 0;
  overflow-wrap: anywhere;
}
.m360-sekmeler {
  display: flex;
  gap: var(--space-1);
  border-bottom: 1px solid var(--border);
  overflow-x: auto;
  scrollbar-width: thin;
}
.m360-sekme {
  appearance: none;
  border: 0;
  border-bottom: 2px solid transparent;
  background: transparent;
  color: var(--text-secondary);
  font-family: inherit;
  font-size: var(--font-md);
  font-weight: 600;
  padding: var(--space-3) var(--space-4);
  min-height: var(--dokunma-hedef);
  white-space: nowrap;
  cursor: pointer;
  transition: color var(--dur-fast) ease, border-color var(--dur-fast) ease;
}
.m360-sekme:hover {
  color: var(--text-primary);
}
.m360-sekme--aktif {
  color: var(--accent-text);
  border-bottom-color: var(--accent);
}
.m360-sekme:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: -2px;
}
.m360-panel {
  min-width: 0;
}
.m360-bolum {
  display: flex;
  flex-direction: column;
  gap: var(--space-5);
  min-width: 0;
}
.metrik-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(160px, 1fr));
  gap: var(--space-4);
  margin: 0;
}
.metrik-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  padding: var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
  min-width: 0;
}
.metrik-kart--genis {
  grid-column: span 2;
}
.metrik-kart dt {
  font-size: var(--font-xs);
  font-weight: 600;
  color: var(--text-muted);
  text-transform: uppercase;
  letter-spacing: 0.3px;
}
.metrik-kart dd {
  margin: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  font-size: var(--font-lg);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.metrik-kart dd strong {
  font-weight: 700;
  font-variant-numeric: tabular-nums;
}
.metrik-alt {
  display: block;
  font-size: var(--font-xs);
  color: var(--text-muted);
  overflow-wrap: anywhere;
}
.m360-blok {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  min-width: 0;
}
.m360-altbaslik {
  margin: 0;
  font-size: var(--font-md);
  font-weight: 700;
  color: var(--text-primary);
  text-transform: uppercase;
  letter-spacing: 0.3px;
}
.m360-liste {
  margin: 0;
  padding-left: var(--space-6);
  font-size: var(--font-md);
  color: var(--text-secondary);
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
}
.m360-bos-metin {
  margin: 0;
  font-size: var(--font-md);
  color: var(--text-muted);
}
.m360-sinyal {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  padding: var(--space-4);
  border: 1px solid var(--warning-border);
  border-radius: var(--radius-md);
  background: var(--warning-soft);
}
.m360-sinyal-ust {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.m360-sinyal-skor {
  font-size: var(--font-sm);
  color: var(--warning-on-soft);
  font-variant-numeric: tabular-nums;
}
.m360-sinyal-gerekce,
.m360-sinyal-gorev {
  margin: 0;
  font-size: var(--font-sm);
  color: var(--warning-on-soft);
  display: flex;
  align-items: center;
  gap: var(--space-2);
  overflow-wrap: anywhere;
}
.m360-gorev-listesi {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
}
.m360-gorev {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
}
.m360-gorev-ust {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-2);
  font-size: var(--font-md);
  color: var(--text-primary);
}
.m360-gorev-aciklama {
  margin: 0;
  font-size: var(--font-sm);
  color: var(--text-secondary);
  overflow-wrap: anywhere;
}
.oneriler-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
  gap: var(--space-3);
}
.oneri-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  padding: var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
  min-width: 0;
}
.oneri-ust {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-2);
  font-size: var(--font-md);
  color: var(--text-primary);
  flex-wrap: wrap;
}
.oneri-gerekce {
  margin: 0;
  font-size: var(--font-sm);
  color: var(--text-secondary);
  overflow-wrap: anywhere;
}
.profil-form {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  padding: var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
}
.form-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(150px, 1fr));
  gap: var(--space-4);
  align-items: end;
}
.form-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  min-width: 0;
}
.form-alan label,
.form-alan-etiket {
  font-size: var(--font-xs);
  font-weight: 600;
  color: var(--text-secondary);
  text-transform: uppercase;
  letter-spacing: 0.3px;
}
.form-alan--anahtar {
  align-items: flex-start;
}
.form-alan--genis {
  grid-column: span 2;
}
.w-full {
  width: 100%;
}
.hata-metin {
  margin: 0;
  font-size: var(--font-xs);
  color: var(--danger-text);
}
.profil-aksiyon {
  display: flex;
  justify-content: flex-end;
}
.ozelgun-listesi {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.ozelgun-satir {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
}
.ozelgun-bilgi {
  display: flex;
  flex-direction: column;
  gap: 2px;
  flex: 1 1 180px;
  min-width: 0;
  font-size: var(--font-md);
  color: var(--text-primary);
}
.ozelgun-onay-metni {
  font-size: var(--font-sm);
  color: var(--text-secondary);
  flex: 1 1 180px;
  min-width: 0;
}
.ozelgun-form {
  display: grid;
  grid-template-columns: 2fr repeat(3, minmax(90px, 1fr));
  gap: var(--space-3);
  align-items: end;
  padding: var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-muted);
}
.ozelgun-ekle-aksiyon {
  grid-column: 1 / -1;
  display: flex;
  justify-content: flex-end;
}
.tablo-kaydir {
  width: 100%;
  overflow-x: auto;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
}
.zeka-tablo {
  width: 100%;
  border-collapse: collapse;
  font-size: var(--font-sm);
}
.zeka-tablo th,
.zeka-tablo td {
  padding: var(--space-3) var(--space-4);
  text-align: left;
  border-bottom: 1px solid var(--border);
  color: var(--text-primary);
  vertical-align: top;
}
.zeka-tablo th {
  font-size: var(--font-xs);
  font-weight: 700;
  color: var(--text-muted);
  text-transform: uppercase;
  letter-spacing: 0.3px;
  white-space: nowrap;
  background: var(--bg-muted);
}
.zeka-tablo tbody tr:last-child td {
  border-bottom: 0;
}
@media (max-width: 640px) {
  .metrik-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .metrik-kart--genis {
    grid-column: 1 / -1;
  }
  .form-grid {
    grid-template-columns: 1fr;
  }
  .form-alan--genis {
    grid-column: auto;
  }
  .ozelgun-form {
    grid-template-columns: 1fr 1fr;
  }
  .ozelgun-form .form-alan--genis {
    grid-column: 1 / -1;
  }
}
@media (prefers-reduced-motion: reduce) {
  .m360-sekme {
    transition: none;
  }
}
</style>
