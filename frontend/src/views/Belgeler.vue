<template>
  <div class="belge-arsivi">
    <PageHeader
      :title="t('arsiv.baslik')"
      :description="t('arsiv.altBaslik')"
      icon="pi pi-folder-open"
    >
      <template #actions>
        <Button
          icon="pi pi-refresh"
          text
          :aria-label="t('arsiv.yenile')"
          :title="t('arsiv.yenile')"
          :loading="yukleniyor"
          @click="tumunuYenile"
        />
        <Button
          class="mobil-klasor-buton"
          :label="t('arsiv.mobilKlasorler')"
          icon="pi pi-folder"
          outlined
          size="small"
          @click="mobilKlasorDialog = true"
        />
        <Button
          :label="t('arsiv.belgeYukle')"
          icon="pi pi-upload"
          @click="yukleDialoguAc"
        />
      </template>
    </PageHeader>

    <div
      class="kpi-serif"
      role="group"
      :aria-label="t('arsiv.baslik')"
    >
      <button
        v-for="kpi in kpiKartlari"
        :key="kpi.key"
        type="button"
        class="kpi-kart"
        :class="[`kpi-kart--${kpi.ton || 'notr'}`, { aktif: kpi.aktif }]"
        :aria-pressed="!!kpi.aktif"
        @click="kpiTikla(kpi)"
      >
        <span class="kpi-kart-ust">
          <i
            :class="kpi.ikon"
            aria-hidden="true"
          />
          <span>{{ kpi.baslik }}</span>
        </span>
        <strong class="kpi-kart-deger">{{ kpi.deger }}</strong>
        <span
          v-if="kpi.alt"
          class="kpi-kart-alt"
        >{{ kpi.alt }}</span>
      </button>
    </div>

    <div
      class="arsiv-sekmeler"
      role="tablist"
      :aria-label="t('arsiv.sekmeler_aria')"
    >
      <button
        v-for="(sekme, index) in sekmeler"
        :id="`arsiv-sekme-${sekme.key}`"
        :key="sekme.key"
        type="button"
        role="tab"
        class="arsiv-sekme"
        :class="{ aktif: aktifSekme === sekme.key }"
        :aria-selected="aktifSekme === sekme.key"
        :aria-controls="`arsiv-panel-${sekme.key}`"
        :tabindex="aktifSekme === sekme.key ? 0 : -1"
        @click="sekmeSec(sekme.key)"
        @keydown="sekmeTus($event, index)"
      >
        <i
          :class="sekme.ikon"
          aria-hidden="true"
        />
        <span>{{ t(sekme.etiket) }}</span>
        <span
          v-if="sekme.rozet"
          class="sekme-rozet"
        >{{ sekme.rozet }}</span>
      </button>
    </div>

    <section
      v-if="aktifSekme === 'belgeler'"
      id="arsiv-panel-belgeler"
      role="tabpanel"
      aria-labelledby="arsiv-sekme-belgeler"
      class="arsiv-icerik"
    >
      <div class="filtre-cubugu">
        <div class="filtre-satir">
          <InputText
            v-model="filtre.q"
            :placeholder="t('arsiv.filtre_arama')"
            :aria-label="t('arsiv.filtre_arama')"
            class="filtre-arama"
            @input="aramaGecikmeli"
            @keyup.enter="belgeleriYukle"
          />
          <Select
            v-model="filtre.tur"
            :options="turSecenekleri"
            option-label="label"
            option-value="value"
            :aria-label="t('arsiv.filtre_tur')"
            class="filtre-secim"
            @change="belgeleriYukle"
          />
          <Select
            v-model="filtre.onayDurumu"
            :options="onayDurumSecenekleri"
            option-label="label"
            option-value="value"
            :aria-label="t('arsiv.filtre_onayDurumu')"
            class="filtre-secim"
            @change="belgeleriYukle"
          />
          <Select
            v-model="filtre.etiketId"
            :options="etiketSecenekleri"
            option-label="label"
            option-value="value"
            :aria-label="t('arsiv.filtre_etiket')"
            class="filtre-secim"
            @change="belgeleriYukle"
          />
          <Select
            v-model="filtre.sorumluKullaniciId"
            :options="kullaniciSecenekleri"
            option-label="label"
            option-value="value"
            :aria-label="t('arsiv.filtre_sorumlu')"
            class="filtre-secim"
            @change="belgeleriYukle"
          />
          <AppDatePicker
            v-model="filtre.baslangic"
            class="filtre-secim"
            :aria-label="t('arsiv.filtre_baslangic')"
            @change="belgeleriYukle"
          />
          <AppDatePicker
            v-model="filtre.bitis"
            class="filtre-secim"
            :aria-label="t('arsiv.filtre_bitis')"
            @change="belgeleriYukle"
          />
        </div>
        <div class="filtre-satir filtre-satir--alt">
          <label class="onay-kutu">
            <Checkbox
              v-model="filtre.sadeceArsivli"
              binary
              @change="belgeleriYukle"
            />
            <span>{{ t('arsiv.filtre_sadeceArsivli') }}</span>
          </label>
          <Button
            v-if="filtreAktif"
            :label="t('arsiv.filtre_temizle')"
            icon="pi pi-filter-slash"
            text
            size="small"
            @click="filtreTemizle"
          />
          <span class="filtre-bosluk" />
          <div
            class="gorunum-secici"
            role="group"
            :aria-label="t('arsiv.belge_islemler')"
          >
            <Button
              icon="pi pi-list"
              size="small"
              :severity="gorunum === 'liste' ? undefined : 'secondary'"
              :outlined="gorunum !== 'liste'"
              :aria-label="t('arsiv.listeGorunum')"
              :title="t('arsiv.listeGorunum')"
              :aria-pressed="gorunum === 'liste'"
              @click="gorunum = 'liste'"
            />
            <Button
              icon="pi pi-th-large"
              size="small"
              :severity="gorunum === 'kart' ? undefined : 'secondary'"
              :outlined="gorunum !== 'kart'"
              :aria-label="t('arsiv.kartGorunum')"
              :title="t('arsiv.kartGorunum')"
              :aria-pressed="gorunum === 'kart'"
              @click="gorunum = 'kart'"
            />
          </div>
        </div>
      </div>

      <div class="arsiv-govde">
        <aside class="klasor-yani">
          <BelgeKlasorAgaci
            :klasorler="klasorler"
            :secili-klasor-id="seciliKlasorId"
            :ben="ben"
            @sec="klasorSec"
            @ekle="klasorEkleAc"
            @duzenle="klasorDuzenleAc"
            @sil="klasorSil"
            @yetkiler="klasorYetkileriAc"
          />
        </aside>

        <div class="belge-alani">
          <div
            v-if="yukleniyor && !belgeler.length"
            class="liste-iskelet"
            role="status"
            :aria-label="t('arsiv.yukleniyor')"
          >
            <SkeletonLoader
              :count="6"
              height="44px"
            />
          </div>

          <div
            v-else-if="!belgeler.length"
            class="bos-alan"
          >
            <i
              class="pi pi-folder-open bos-ikon"
              aria-hidden="true"
            />
            <p class="bos-baslik">
              {{ filtreAktif || seciliKlasorId != null ? t('arsiv.belge_sonucYok') : t('arsiv.belge_bos') }}
            </p>
            <p
              v-if="!filtreAktif && seciliKlasorId == null"
              class="bos-ipucu"
            >
              {{ t('arsiv.belge_bosIpucu') }}
            </p>
            <Button
              v-if="!filtreAktif && seciliKlasorId == null"
              :label="t('arsiv.belgeYukle')"
              icon="pi pi-upload"
              @click="yukleDialoguAc"
            />
          </div>

          <div
            v-else-if="gorunum === 'liste'"
            class="tablo-sarmal"
          >
            <table class="belge-tablo">
              <thead>
                <tr>
                  <th scope="col">
                    {{ t('arsiv.belge_dosya') }}
                  </th>
                  <th scope="col">
                    {{ t('arsiv.belge_arsivNo') }}
                  </th>
                  <th scope="col">
                    {{ t('arsiv.belge_tur') }}
                  </th>
                  <th scope="col">
                    {{ t('arsiv.belge_klasor') }}
                  </th>
                  <th scope="col">
                    {{ t('arsiv.belge_etiketler') }}
                  </th>
                  <th scope="col">
                    {{ t('arsiv.belge_sorumlu') }}
                  </th>
                  <th scope="col">
                    {{ t('arsiv.belge_sonKullanma') }}
                  </th>
                  <th scope="col">
                    {{ t('arsiv.belge_onay') }}
                  </th>
                  <th scope="col">
                    {{ t('arsiv.belge_butunluk') }}
                  </th>
                  <th scope="col">
                    {{ t('arsiv.belge_surum') }}
                  </th>
                  <th scope="col">
                    {{ t('arsiv.belge_islemler') }}
                  </th>
                </tr>
              </thead>
              <tbody>
                <tr
                  v-for="b in belgeler"
                  :key="b.id"
                  :class="{ 'satir-arsivli': b.arsivlendi }"
                >
                  <td class="hucre-dosya">
                    <button
                      type="button"
                      class="dosya-buton"
                      @click="detayiAc(b.id)"
                    >
                      <i
                        :class="dosyaIkon(b.dosyaAdi, b.mimeTipi)"
                        aria-hidden="true"
                      />
                      <span class="dosya-ad-metin">{{ b.dosyaAdi }}</span>
                    </button>
                    <Tag
                      v-if="b.arsivlendi"
                      severity="secondary"
                      :value="t('arsiv.belge_arsivliRozet')"
                    />
                  </td>
                  <td>{{ b.arsivNo || '-' }}</td>
                  <td>
                    <Tag
                      severity="secondary"
                      :value="turEtiketi(b.tur)"
                    />
                  </td>
                  <td>{{ b.klasorAd || t('arsiv.klasor_genel') }}</td>
                  <td>
                    <div class="etiketler">
                      <span
                        v-for="e in b.etiketler || []"
                        :key="e.id"
                        class="etiket-cip"
                      >
                        {{ e.ad }}
                      </span>
                      <span
                        v-if="!(b.etiketler || []).length"
                        class="bos-deger"
                      >-</span>
                    </div>
                  </td>
                  <td>{{ b.sorumluAd || '-' }}</td>
                  <td>
                    <span
                      v-if="b.sonKullanmaTarihi"
                      class="tarih-durum"
                      :class="tarihSinifi(b)"
                    >{{ tarihEtiketi(b) }}</span>
                    <span
                      v-else
                      class="bos-deger"
                    >-</span>
                  </td>
                  <td>
                    <Tag
                      v-if="b.onayGerekli || (b.onayDurumu && b.onayDurumu !== 'TALEP_YOK')"
                      :severity="onayRengi(b.onayDurumu)"
                      :value="onayEtiketi(b.onayDurumu)"
                    />
                    <span
                      v-else
                      class="bos-deger"
                    >-</span>
                  </td>
                  <td>
                    <Tag
                      :severity="b.butunlukDurumu === 'OK' ? 'success' : b.butunlukDurumu === 'HATA' ? 'danger' : 'secondary'"
                      :value="butunlukEtiketi(b.butunlukDurumu)"
                    />
                  </td>
                  <td>
                    <span class="surum-rozet">{{ b.surumSayisi || 1 }}</span>
                  </td>
                  <td>
                    <div class="satir-aksiyonlar">
                      <Button
                        icon="pi pi-eye"
                        text
                        size="small"
                        :aria-label="t('arsiv.belge_onizle')"
                        :title="t('arsiv.belge_onizle')"
                        @click="detayiAc(b.id)"
                      />
                      <Button
                        icon="pi pi-download"
                        text
                        size="small"
                        :aria-label="t('arsiv.belge_indir')"
                        :title="t('arsiv.belge_indir')"
                        @click="belgeIndir(b)"
                      />
                      <Button
                        v-if="!b.arsivlendi"
                        icon="pi pi-inbox"
                        text
                        size="small"
                        :aria-label="t('arsiv.belge_arsivle')"
                        :title="t('arsiv.belge_arsivle')"
                        @click="belgeArsivle(b)"
                      />
                    </div>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>

          <div
            v-else
            class="kart-izgara"
          >
            <article
              v-for="b in belgeler"
              :key="b.id"
              class="belge-kart"
              :class="{ 'belge-kart--arsivli': b.arsivlendi }"
              :aria-label="t('arsiv.belge_kartAria', { ad: b.dosyaAdi })"
            >
              <div class="kart-ust">
                <i
                  :class="dosyaIkon(b.dosyaAdi, b.mimeTipi)"
                  aria-hidden="true"
                />
                <button
                  type="button"
                  class="kart-dosya-ad"
                  @click="detayiAc(b.id)"
                >
                  {{ b.dosyaAdi }}
                </button>
              </div>
              <div class="kart-meta">
                <span v-if="b.arsivNo">{{ b.arsivNo }}</span>
                <Tag
                  severity="secondary"
                  :value="turEtiketi(b.tur)"
                />
                <Tag
                  v-if="b.arsivlendi"
                  severity="secondary"
                  :value="t('arsiv.belge_arsivliRozet')"
                />
              </div>
              <div class="kart-meta">
                <span>{{ b.klasorAd || t('arsiv.klasor_genel') }}</span>
                <span v-if="b.sorumluAd">{{ b.sorumluAd }}</span>
              </div>
              <div
                v-if="(b.etiketler || []).length"
                class="etiketler"
              >
                <span
                  v-for="e in b.etiketler"
                  :key="e.id"
                  class="etiket-cip"
                >{{ e.ad }}</span>
              </div>
              <div class="kart-durumlar">
                <span
                  v-if="b.sonKullanmaTarihi"
                  class="tarih-durum"
                  :class="tarihSinifi(b)"
                >{{ tarihEtiketi(b) }}</span>
                <Tag
                  v-if="b.onayGerekli || (b.onayDurumu && b.onayDurumu !== 'TALEP_YOK')"
                  :severity="onayRengi(b.onayDurumu)"
                  :value="onayEtiketi(b.onayDurumu)"
                />
                <Tag
                  :severity="b.butunlukDurumu === 'OK' ? 'success' : b.butunlukDurumu === 'HATA' ? 'danger' : 'secondary'"
                  :value="butunlukEtiketi(b.butunlukDurumu)"
                />
                <span class="surum-rozet">{{ t('arsiv.belge_surumSayisi', { n: b.surumSayisi || 1 }) }}</span>
              </div>
              <div class="kart-aksiyonlar">
                <Button
                  :label="t('arsiv.belge_onizle')"
                  icon="pi pi-eye"
                  size="small"
                  text
                  @click="detayiAc(b.id)"
                />
                <Button
                  :label="t('arsiv.belge_indir')"
                  icon="pi pi-download"
                  size="small"
                  text
                  @click="belgeIndir(b)"
                />
                <Button
                  v-if="!b.arsivlendi"
                  :label="t('arsiv.belge_arsivle')"
                  icon="pi pi-inbox"
                  size="small"
                  text
                  @click="belgeArsivle(b)"
                />
              </div>
            </article>
          </div>
        </div>
      </div>
    </section>

    <section
      v-else-if="aktifSekme === 'onaylar'"
      id="arsiv-panel-onaylar"
      role="tabpanel"
      aria-labelledby="arsiv-sekme-onaylar"
    >
      <BelgeOnayPanel
        @belge-ac="detayiAc"
        @yenilendi="ozetYukle"
      />
    </section>

    <section
      v-else-if="aktifSekme === 'yaklasan'"
      id="arsiv-panel-yaklasan"
      role="tabpanel"
      aria-labelledby="arsiv-sekme-yaklasan"
      class="yaklasan-panel"
    >
      <div class="panel-ust">
        <h3>{{ t('arsiv.kpi_yaklasan') }}</h3>
        <Select
          v-model="yaklasanGun"
          :options="gunSecenekleri"
          option-label="label"
          option-value="value"
          :aria-label="t('arsiv.kpi_yaklasan')"
          size="small"
          @change="yaklasanlariYukle"
        />
      </div>
      <div
        v-if="yaklasanYukleniyor"
        class="liste-iskelet"
        role="status"
      >
        <SkeletonLoader
          :count="4"
          height="44px"
        />
      </div>
      <p
        v-else-if="!yaklasanlar.length"
        class="panel-bos"
      >
        {{ t('arsiv.belge_yaklasanYok') }}
      </p>
      <ul
        v-else
        class="yaklasan-liste"
      >
        <li
          v-for="y in yaklasanlar"
          :key="y.id"
          class="yaklasan-satir"
        >
          <button
            type="button"
            class="dosya-buton"
            @click="detayiAc(y.id)"
          >
            <i
              class="pi pi-file"
              aria-hidden="true"
            />
            <span>{{ y.dosyaAdi }}</span>
          </button>
          <span v-if="y.arsivNo">{{ y.arsivNo }}</span>
          <Tag
            v-if="y.tur"
            severity="secondary"
            :value="turEtiketi(y.tur)"
          />
          <span>{{ y.sorumluAd || '-' }}</span>
          <span class="tarih-durum tarih-yaklasan">
            {{ formatDate(y.sonKullanmaTarihi) }} — {{ t('arsiv.belge_kalanGun', { gun: y.kalanGun }) }}
          </span>
          <Tag
            v-if="y.onayDurumu"
            :severity="onayRengi(y.onayDurumu)"
            :value="onayEtiketi(y.onayDurumu)"
          />
        </li>
      </ul>
    </section>

    <section
      v-else-if="aktifSekme === 'butunluk' && ben.arsivAdmin"
      id="arsiv-panel-butunluk"
      role="tabpanel"
      aria-labelledby="arsiv-sekme-butunluk"
      class="butunluk-panel"
    >
      <div class="panel-ust">
        <h3>{{ t('arsiv.butunluk_rapor') }}</h3>
        <Button
          icon="pi pi-refresh"
          size="small"
          text
          :aria-label="t('arsiv.yenile')"
          :title="t('arsiv.yenile')"
          :loading="butunlukYukleniyor"
          @click="butunlukYukle"
        />
      </div>
      <div
        v-if="butunlukYukleniyor"
        class="liste-iskelet"
        role="status"
      >
        <SkeletonLoader
          :count="3"
          height="44px"
        />
      </div>
      <template v-else-if="butunlukRapor">
        <div class="butunluk-ozet">
          <div class="butunluk-huecre">
            <span>{{ t('arsiv.butunluk_toplamBelge') }}</span>
            <strong>{{ butunlukRapor.toplamBelge ?? 0 }}</strong>
          </div>
          <div class="butunluk-huecre">
            <span>{{ t('arsiv.butunluk_hataliBelge') }}</span>
            <strong>{{ butunlukRapor.hataliBelge ?? 0 }}</strong>
          </div>
        </div>
        <p
          v-if="!(butunlukRapor.hatalar || []).length"
          class="panel-bos"
        >
          {{ t('arsiv.butunluk_raporTemiz') }}
        </p>
        <ul
          v-else
          class="butunluk-liste"
        >
          <li
            v-for="(h, index) in butunlukRapor.hatalar"
            :key="h.id || h.belgeId || index"
            class="butunluk-satir"
          >
            <button
              v-if="h.belgeId"
              type="button"
              class="dosya-buton"
              @click="detayiAc(h.belgeId)"
            >
              <i
                class="pi pi-exclamation-triangle"
                aria-hidden="true"
              />
              <span>{{ h.dosyaAdi || h.arsivNo || `#${h.belgeId}` }}</span>
            </button>
            <span v-else>{{ h.dosyaAdi || h.arsivNo || '-' }}</span>
            <Tag
              severity="danger"
              :value="h.durum || t('arsiv.butunluk_durumHata')"
            />
            <span v-if="h.hataMesaji">{{ h.hataMesaji }}</span>
            <span v-if="h.kontrolTarihi">{{ formatTarihSaat(h.kontrolTarihi) }}</span>
          </li>
        </ul>
      </template>
      <p
        v-else
        class="panel-bos"
      >
        {{ t('arsiv.butunluk_raporBos') }}
      </p>
    </section>

    <div
      v-if="mobilKlasorDialog"
      class="mobil-klasor-katman"
    >
      <AppDialog
        v-model:visible="mobilKlasorDialog"
        :header="t('arsiv.mobilKlasorler')"
        modal
        size="xs"
      >
        <BelgeKlasorAgaci
          :klasorler="klasorler"
          :secili-klasor-id="seciliKlasorId"
          :ben="ben"
          @sec="mobilKlasorSec"
          @ekle="klasorEkleAc"
          @duzenle="klasorDuzenleAc"
          @sil="klasorSil"
          @yetkiler="klasorYetkileriAc"
        />
      </AppDialog>
    </div>

    <AppDialog
      v-model:visible="klasorDialog"
      :header="klasorForm.id ? t('arsiv.klasor_duzenle') : t('arsiv.klasor_yeni')"
      modal
      size="sm"
    >
      <div class="klasor-form">
        <div class="form-alan">
          <label for="klasor-ad">{{ t('arsiv.klasor_adi') }}</label>
          <InputText
            id="klasor-ad"
            v-model="klasorForm.ad"
            class="w-full"
            :placeholder="t('arsiv.klasor_adi')"
          />
        </div>
        <div class="form-alan">
          <label for="klasor-ust">{{ t('arsiv.klasor_ust') }}</label>
          <Select
            v-model="klasorForm.ustKlasorId"
            input-id="klasor-ust"
            :options="ustKlasorSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
          />
        </div>
        <div class="form-alan">
          <label for="klasor-aciklama">{{ t('arsiv.klasor_aciklama') }}</label>
          <Textarea
            id="klasor-aciklama"
            v-model="klasorForm.aciklama"
            rows="2"
            auto-resize
            class="w-full"
          />
        </div>
        <div class="klasor-form-satir">
          <div class="form-alan">
            <label for="klasor-renk">{{ t('arsiv.klasor_renk') }}</label>
            <InputText
              id="klasor-renk"
              v-model="klasorForm.renk"
              :placeholder="t('arsiv.klasor_renkIpucu')"
              class="w-full"
            />
          </div>
          <label class="onay-kutu">
            <Checkbox
              v-model="klasorForm.herkeseAcik"
              binary
            />
            <span>{{ t('arsiv.klasor_herkeseAcik') }}</span>
          </label>
        </div>
      </div>
      <template #footer>
        <Button
          :label="t('arsiv.iptal')"
          icon="pi pi-times"
          text
          @click="klasorDialog = false"
        />
        <Button
          :label="t('arsiv.detay_kaydet')"
          icon="pi pi-check"
          :loading="klasorKaydediliyor"
          @click="klasorKaydet"
        />
      </template>
    </AppDialog>

    <BelgeYetkiDialog
      v-model:visible="klasorYetki.visible"
      hedef-tur="KLASOR"
      :hedef-id="klasorYetki.hedefId"
      :kullanicilar="kullanicilar"
      :departmanlar="departmanlar"
      @kaydedildi="klasorleriYukle"
    />

    <BelgeYukleDialog
      v-model:visible="yukleDialog"
      :klasorler="klasorler"
      :etiketler="etiketler"
      :kullanicilar="kullanicilar"
      :departmanlar="departmanlar"
      :baslangic-klasor-id="seciliKlasorId"
      @yuklendi="belgeYuklendi"
      @etiket-olusturuldu="etiketEklendi"
    />

    <BelgeDetayDialog
      v-model:visible="detayDialog"
      :belge-id="seciliBelgeId"
      :klasorler="klasorler"
      :etiketler="etiketler"
      :kullanicilar="kullanicilar"
      :departmanlar="departmanlar"
      :ben="ben"
      @guncellendi="belgeGuncellendi"
      @arsivlendi="belgeGuncellendi"
      @silindi="belgeGuncellendi"
    />
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { useConfirm } from 'primevue/useconfirm'
import PageHeader from '../components/PageHeader.vue'
import SkeletonLoader from '../components/SkeletonLoader.vue'
import AppDialog from '../components/AppDialog.vue'
import AppDatePicker from '../components/form/AppDatePicker.vue'
import BelgeKlasorAgaci from '../components/arsiv/BelgeKlasorAgaci.vue'
import BelgeYukleDialog from '../components/arsiv/BelgeYukleDialog.vue'
import BelgeDetayDialog from '../components/arsiv/BelgeDetayDialog.vue'
import BelgeOnayPanel from '../components/arsiv/BelgeOnayPanel.vue'
import BelgeYetkiDialog from '../components/arsiv/BelgeYetkiDialog.vue'
import { arsivAPI } from '../api/index.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { formatDate, formatTarihSaat } from '../utils/format.js'
import {
  TUR_SECENEKLERI,
  ONAY_DURUMLARI,
  dosyaIkon
} from '../components/arsiv/arsivYardimci.js'

const { t } = useI18n()
const toastBildirim = useToastBildirim()
const confirm = useConfirm()

const yukleniyor = ref(false)
const ben = ref({})
const ozet = ref({})
const klasorler = ref([])
const etiketler = ref([])
const kullanicilar = ref([])
const departmanlar = ref([])
const belgeler = ref([])

const aktifSekme = ref('belgeler')
const gorunum = ref('liste')
const seciliKlasorId = ref(null)
const mobilKlasorDialog = ref(false)

const filtre = ref(bosFiltre())

const yukleDialog = ref(false)
const detayDialog = ref(false)
const seciliBelgeId = ref(null)

const klasorDialog = ref(false)
const klasorForm = ref(bosKlasorForm())
const klasorKaydediliyor = ref(false)
const klasorYetki = ref({ visible: false, hedefId: null })

const yaklasanGun = ref(30)
const yaklasanlar = ref([])
const yaklasanYukleniyor = ref(false)

const butunlukRapor = ref(null)
const butunlukYukleniyor = ref(false)

let aramaZamanlayici = null

function bosFiltre() {
  return {
    q: '',
    tur: null,
    onayDurumu: null,
    etiketId: null,
    sorumluKullaniciId: null,
    baslangic: '',
    bitis: '',
    sadeceArsivli: false
  }
}

function bosKlasorForm() {
  return { id: null, ad: '', ustKlasorId: null, aciklama: '', renk: '', herkeseAcik: true }
}

const veriAl = (yanit) => {
  const veri = yanit?.data
  if (Array.isArray(veri)) return veri
  if (Array.isArray(veri?.content)) return veri.content
  if (Array.isArray(veri?.data)) return veri.data
  return []
}

const turSecenekleri = computed(() => [
  { value: null, label: t('arsiv.filtre_tumTurler') },
  ...TUR_SECENEKLERI.map((v) => ({ value: v, label: t(`arsiv.tur_${v}`) }))
])
const onayDurumSecenekleri = computed(() => [
  { value: null, label: t('arsiv.filtre_tumOnayDurumlari') },
  ...ONAY_DURUMLARI.map((v) => ({ value: v, label: t(`arsiv.onayDurumu_${v}`) }))
])
const etiketSecenekleri = computed(() => [
  { value: null, label: t('arsiv.filtre_tumEtiketler') },
  ...etiketler.value.map((e) => ({ value: e.id, label: e.ad }))
])
const kullaniciSecenekleri = computed(() => [
  { value: null, label: t('arsiv.filtre_tumSorumlular') },
  ...kullanicilar.value.map((k) => ({ value: k.id, label: k.displayName || k.username || `#${k.id}` }))
])
const gunSecenekleri = computed(() => [7, 30, 60, 90].map((g) => ({ value: g, label: t('arsiv.gun', { n: g }) })))

const secmelerTanim = [
  { key: 'belgeler', etiket: 'arsiv.sekmeler_belgeler', ikon: 'pi pi-folder' },
  { key: 'onaylar', etiket: 'arsiv.sekmeler_onaylar', ikon: 'pi pi-check-circle' },
  { key: 'yaklasan', etiket: 'arsiv.sekmeler_yaklasan', ikon: 'pi pi-calendar-clock' },
  { key: 'butunluk', etiket: 'arsiv.sekmeler_butunluk', ikon: 'pi pi-verified' }
]

const sekmeler = computed(() =>
  secmelerTanim
    .filter((s) => s.key !== 'butunluk' || ben.value.arsivAdmin)
    .map((s) => ({
      ...s,
      rozet: s.key === 'onaylar' ? ozet.value.bekleyenOnayim || null : null
    }))
)

const filtreAktif = computed(() => {
  const f = filtre.value
  return !!(
    f.q ||
    f.tur ||
    f.onayDurumu ||
    f.etiketId != null ||
    f.sorumluKullaniciId != null ||
    f.baslangic ||
    f.bitis ||
    f.sadeceArsivli
  )
})

const kpiKartlari = computed(() => {
  const o = ozet.value || {}
  return [
    {
      key: 'toplam',
      baslik: t('arsiv.kpi_toplam'),
      deger: o.toplam ?? 0,
      alt: `${t('arsiv.kpi_aktif')}: ${o.aktif ?? 0} · ${t('arsiv.kpi_arsivli')}: ${o.arsivli ?? 0}`,
      ikon: 'pi pi-folder-open',
      ton: 'notr',
      aktif: aktifSekme.value === 'belgeler' && !filtre.value.sadeceArsivli
    },
    {
      key: 'onayBekleyen',
      baslik: t('arsiv.kpi_onayBekleyen'),
      deger: o.onayBekleyen ?? 0,
      alt: `${t('arsiv.kpi_onayim')}: ${o.bekleyenOnayim ?? 0}`,
      ikon: 'pi pi-check-circle',
      ton: 'bilgi',
      aktif: aktifSekme.value === 'onaylar'
    },
    {
      key: 'yaklasan',
      baslik: t('arsiv.kpi_yaklasan'),
      deger: o.suresiYaklasan ?? 0,
      ikon: 'pi pi-clock',
      ton: 'uyari',
      aktif: aktifSekme.value === 'yaklasan'
    },
    {
      key: 'dolmus',
      baslik: t('arsiv.kpi_dolmus'),
      deger: o.suresiDolmus ?? 0,
      ikon: 'pi pi-exclamation-triangle',
      ton: 'uyari',
      aktif: false
    },
    {
      key: 'butunlukHata',
      baslik: t('arsiv.kpi_butunlukHata'),
      deger: o.butunlukHata ?? 0,
      ikon: 'pi pi-verified',
      ton: 'tehlike',
      aktif: aktifSekme.value === 'butunluk'
    },
    {
      key: 'arsivli',
      baslik: t('arsiv.kpi_arsivli'),
      deger: o.arsivli ?? 0,
      ikon: 'pi pi-inbox',
      ton: 'notr',
      aktif: aktifSekme.value === 'belgeler' && filtre.value.sadeceArsivli
    }
  ]
})

const turEtiketi = (tur) => (tur ? t(`arsiv.tur_${tur}`) : '-')
const onayEtiketi = (durum) => t(`arsiv.onayDurumu_${durum || 'TALEP_YOK'}`)
const onayRengi = (durum) => {
  if (durum === 'ONAYLANDI') return 'success'
  if (durum === 'REDDEDILDI') return 'danger'
  if (durum === 'BEKLIYOR' || durum === 'BEKLEMEDE') return 'warning'
  return 'secondary'
}
const butunlukEtiketi = (durum) => {
  if (durum === 'OK') return t('arsiv.belge_butunlukOk')
  if (durum === 'HATA') return t('arsiv.belge_butunlukHata')
  return t('arsiv.belge_butunlukYok')
}
const tarihSinifi = (b) => {
  if (b.suresiDoldu || (b.kalanGun != null && Number(b.kalanGun) <= 0)) return 'tarih-gecmis'
  if (b.kalanGun != null && Number(b.kalanGun) <= 30) return 'tarih-yaklasan'
  return ''
}
const tarihEtiketi = (b) => {
  if (b.suresiDoldu || (b.kalanGun != null && Number(b.kalanGun) <= 0)) return t('arsiv.belge_suresiDoldu')
  if (b.kalanGun != null && Number(b.kalanGun) <= 30) {
    return `${formatDate(b.sonKullanmaTarihi)} · ${t('arsiv.belge_kalanGun', { gun: b.kalanGun })}`
  }
  return formatDate(b.sonKullanmaTarihi)
}

const belgeParametreleri = () => {
  const f = filtre.value
  const params = { limit: 200 }
  if (seciliKlasorId.value != null) {
    params.klasorId = seciliKlasorId.value
    params.altKlasorlerDahil = true
  }
  if (f.q) params.q = f.q
  if (f.tur) params.tur = f.tur
  if (f.onayDurumu) params.onayDurumu = f.onayDurumu
  if (f.etiketId != null) params.etiketId = f.etiketId
  if (f.sorumluKullaniciId != null) params.sorumluKullaniciId = f.sorumluKullaniciId
  if (f.baslangic) params.baslangic = f.baslangic
  if (f.bitis) params.bitis = f.bitis
  params.arsivli = !!f.sadeceArsivli
  return params
}

const belgeleriYukle = async () => {
  yukleniyor.value = true
  try {
    const yanit = await arsivAPI.belgeler(belgeParametreleri())
    belgeler.value = veriAl(yanit)
  } catch (err) {
    belgeler.value = []
    toastBildirim.hata(err?.response?.data?.message || t('arsiv.belge_hata'))
  } finally {
    yukleniyor.value = false
  }
}

const aramaGecikmeli = () => {
  if (aramaZamanlayici) clearTimeout(aramaZamanlayici)
  aramaZamanlayici = setTimeout(() => belgeleriYukle(), 350)
}

const filtreTemizle = () => {
  filtre.value = bosFiltre()
  belgeleriYukle()
}

const klasorleriYukle = async () => {
  try {
    klasorler.value = veriAl(await arsivAPI.klasorler())
  } catch {
    klasorler.value = []
  }
}

const etiketleriYukle = async () => {
  try {
    etiketler.value = veriAl(await arsivAPI.etiketler())
  } catch {
    etiketler.value = []
  }
}

const ozetYukle = async () => {
  try {
    ozet.value = (await arsivAPI.ozet())?.data || {}
  } catch {
    ozet.value = {}
  }
}

const benYukle = async () => {
  try {
    ben.value = (await arsivAPI.ben())?.data || {}
  } catch {
    ben.value = {}
  }
}

const kullanicilariYukle = async () => {
  try {
    kullanicilar.value = veriAl(await arsivAPI.kullanicilar())
  } catch {
    kullanicilar.value = []
  }
}

const departmanlariYukle = async () => {
  try {
    departmanlar.value = veriAl(await arsivAPI.departmanlar())
  } catch {
    departmanlar.value = []
  }
}

const tumunuYenile = async () => {
  await Promise.allSettled([
    benYukle(),
    ozetYukle(),
    klasorleriYukle(),
    etiketleriYukle(),
    belgeleriYukle()
  ])
}

const klasorSec = (id) => {
  seciliKlasorId.value = id
  if (aktifSekme.value !== 'belgeler') aktifSekme.value = 'belgeler'
  belgeleriYukle()
}

const mobilKlasorSec = (id) => {
  mobilKlasorDialog.value = false
  klasorSec(id)
}

const yukleDialoguAc = () => {
  yukleDialog.value = true
}

const detayiAc = (id) => {
  seciliBelgeId.value = id
  detayDialog.value = true
}

const belgeYuklendi = async () => {
  await Promise.allSettled([belgeleriYukle(), ozetYukle(), klasorleriYukle()])
}

const etiketEklendi = () => {
  etiketleriYukle()
}

const belgeGuncellendi = async () => {
  await Promise.allSettled([belgeleriYukle(), ozetYukle(), klasorleriYukle()])
}

const indirBlobu = (yanit, ad) => {
  const blob = yanit?.data instanceof Blob ? yanit.data : new Blob([yanit?.data])
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = ad || 'belge'
  document.body.appendChild(a)
  a.click()
  a.remove()
  setTimeout(() => URL.revokeObjectURL(url), 1000)
}

const belgeIndir = async (belge) => {
  try {
    const yanit = await arsivAPI.indir(belge.id)
    indirBlobu(yanit, belge.dosyaAdi)
    toastBildirim.bilgi(t('arsiv.indirme_baslatildi'))
  } catch {
    toastBildirim.hata(t('arsiv.indirme_indirilemedi'))
  }
}

const belgeArsivle = (belge) => {
  confirm.require({
    message: t('arsiv.detay_arsivleOnay'),
    header: t('arsiv.belge_arsivle'),
    icon: 'pi pi-inbox',
    acceptLabel: t('arsiv.belge_arsivle'),
    rejectLabel: t('arsiv.vazgec'),
    accept: async () => {
      try {
        await arsivAPI.belgeArsivle(belge.id)
        toastBildirim.basarili(t('arsiv.detay_arsivlendi'))
        await belgeGuncellendi()
      } catch (err) {
        toastBildirim.hata(err?.response?.data?.message || t('arsiv.detay_arsivlenemedi'))
      }
    },
    reject: () => {}
  })
}

const ustKlasorSecenekleri = computed(() => [
  { value: null, label: t('arsiv.klasor_ustYok') },
  ...klasorler.value
    .filter((k) => k.id !== klasorForm.value.id)
    .map((k) => ({ value: k.id, label: k.ad }))
])

const klasorEkleAc = (ustId) => {
  klasorForm.value = { ...bosKlasorForm(), ustKlasorId: ustId ?? null }
  klasorDialog.value = true
}

const klasorDuzenleAc = (klasor) => {
  klasorForm.value = {
    id: klasor.id,
    ad: klasor.ad || '',
    ustKlasorId: klasor.ustKlasorId ?? null,
    aciklama: klasor.aciklama || '',
    renk: klasor.renk || '',
    herkeseAcik: klasor.herkeseAcik !== false
  }
  klasorDialog.value = true
}

const klasorKaydet = async () => {
  if (klasorKaydediliyor.value) return
  const f = klasorForm.value
  if (!String(f.ad || '').trim()) {
    toastBildirim.uyari(t('arsiv.klasor_adZorunlu'))
    return
  }
  const govde = {
    ad: f.ad.trim(),
    ustKlasorId: f.ustKlasorId ?? null,
    aciklama: f.aciklama || null,
    renk: f.renk || null,
    herkeseAcik: !!f.herkeseAcik
  }
  klasorKaydediliyor.value = true
  try {
    if (f.id) await arsivAPI.klasorGuncelle(f.id, govde)
    else await arsivAPI.klasorOlustur(govde)
    toastBildirim.basarili(t(f.id ? 'arsiv.klasor_guncellendi' : 'arsiv.klasor_olusturuldu'))
    klasorDialog.value = false
    await Promise.allSettled([klasorleriYukle(), ozetYukle()])
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('arsiv.klasor_kaydedilemedi'))
  } finally {
    klasorKaydediliyor.value = false
  }
}

const klasorSil = (klasor) => {
  confirm.require({
    message: t('arsiv.klasor_silmeOnay', { ad: klasor.ad }),
    header: t('arsiv.klasor_sil'),
    icon: 'pi pi-exclamation-triangle',
    acceptLabel: t('arsiv.belge_kaliciSil'),
    rejectLabel: t('arsiv.vazgec'),
    accept: async () => {
      try {
        await arsivAPI.klasorSil(klasor.id)
        toastBildirim.basarili(t('arsiv.klasor_silindi'))
        if (Number(seciliKlasorId.value) === Number(klasor.id)) seciliKlasorId.value = null
        await Promise.allSettled([klasorleriYukle(), belgeleriYukle(), ozetYukle()])
      } catch (err) {
        toastBildirim.hata(err?.response?.data?.message || t('arsiv.klasor_silinemedi'))
      }
    },
    reject: () => {}
  })
}

const klasorYetkileriAc = (klasor) => {
  klasorYetki.value = { visible: true, hedefId: klasor.id }
}

const yaklasanlariYukle = async () => {
  yaklasanYukleniyor.value = true
  try {
    yaklasanlar.value = veriAl(await arsivAPI.suresiYaklasanlar(yaklasanGun.value))
  } catch {
    yaklasanlar.value = []
    toastBildirim.hata(t('arsiv.belge_hata'))
  } finally {
    yaklasanYukleniyor.value = false
  }
}

const butunlukYukle = async () => {
  butunlukYukleniyor.value = true
  try {
    butunlukRapor.value = (await arsivAPI.butunlukRaporu())?.data || null
  } catch {
    butunlukRapor.value = null
    toastBildirim.hata(t('arsiv.butunluk_raporYuklenemedi'))
  } finally {
    butunlukYukleniyor.value = false
  }
}

const sekmeSec = (key) => {
  if (key === 'butunluk' && !ben.value.arsivAdmin) return
  aktifSekme.value = key
  if (key === 'yaklasan') yaklasanlariYukle()
  else if (key === 'butunluk') butunlukYukle()
  else if (key === 'onaylar') ozetYukle()
}

const sekmeTus = (olay, index) => {
  const liste = sekmeler.value
  let hedef = null
  if (olay.key === 'ArrowRight') hedef = liste[(index + 1) % liste.length]
  else if (olay.key === 'ArrowLeft') hedef = liste[(index - 1 + liste.length) % liste.length]
  if (hedef) {
    olay.preventDefault()
    sekmeSec(hedef.key)
    const el = document.getElementById(`arsiv-sekme-${hedef.key}`)
    if (el) el.focus()
  }
}

const kpiTikla = (kpi) => {
  if (kpi.key === 'onayBekleyen') sekmeSec('onaylar')
  else if (kpi.key === 'yaklasan' || kpi.key === 'dolmus') sekmeSec('yaklasan')
  else if (kpi.key === 'butunlukHata') {
    if (ben.value.arsivAdmin) sekmeSec('butunluk')
  } else if (kpi.key === 'arsivli') {
    aktifSekme.value = 'belgeler'
    filtre.value.sadeceArsivli = true
    belgeleriYukle()
  } else {
    aktifSekme.value = 'belgeler'
    filtre.value.sadeceArsivli = false
    belgeleriYukle()
  }
}

onMounted(async () => {
  await Promise.allSettled([
    benYukle(),
    ozetYukle(),
    klasorleriYukle(),
    etiketleriYukle(),
    kullanicilariYukle(),
    departmanlariYukle()
  ])
  await belgeleriYukle()
})

defineExpose({
  belgeler,
  ozet,
  ben,
  klasorler,
  etiketler,
  filtre,
  aktifSekme,
  seciliKlasorId,
  kpiKartlari,
  sekmeler,
  belgeleriYukle,
  klasorSec,
  klasorKaydet,
  klasorSil,
  klasorEkleAc,
  klasorDuzenleAc,
  klasorForm,
  klasorDialog,
  belgeArsivle,
  belgeIndir,
  detayiAc,
  sekmeSec,
  kpiTikla,
  filtreTemizle,
  yaklasanlariYukle,
  butunlukYukle,
  detayDialog,
  seciliBelgeId,
  yukleDialog,
  yukleDialoguAc,
  klasorYetki,
  klasorYetkileriAc,
  belgeGuncellendi
})
</script>

<style scoped>
.belge-arsivi {
  display: flex;
  flex-direction: column;
  gap: var(--space-5);
}
.kpi-serif {
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  gap: var(--space-3);
}
.kpi-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  align-items: flex-start;
  padding: var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-card);
  color: var(--text-primary);
  text-align: left;
  cursor: pointer;
  transition: border-color 150ms ease-out, transform 150ms ease-out;
}
.kpi-kart:hover {
  border-color: var(--border-strong);
}
.kpi-kart.aktif {
  border-color: var(--accent-border);
  box-shadow: var(--focus-ring);
}
.kpi-kart-ust {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  font-size: var(--font-xs);
  color: var(--text-muted);
  font-weight: var(--weight-medium);
}
.kpi-kart-ust i {
  color: var(--accent-text);
}
.kpi-kart--uyari .kpi-kart-ust i {
  color: var(--warning);
}
.kpi-kart--tehlike .kpi-kart-ust i {
  color: var(--danger);
}
.kpi-kart--bilgi .kpi-kart-ust i {
  color: var(--accent-text);
}
.kpi-kart-deger {
  font-size: var(--font-2xl);
  font-weight: var(--weight-bold);
  line-height: 1.1;
}
.kpi-kart-alt {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.arsiv-sekmeler {
  display: flex;
  gap: var(--space-1);
  border-bottom: 1px solid var(--border);
  overflow-x: auto;
}
.arsiv-sekme {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  min-height: 40px;
  padding: var(--space-2) var(--space-4);
  border: none;
  border-bottom: 2px solid transparent;
  background: transparent;
  color: var(--text-secondary);
  font-size: var(--font-md);
  white-space: nowrap;
  cursor: pointer;
}
.arsiv-sekme:hover {
  color: var(--text-primary);
}
.arsiv-sekme.aktif {
  color: var(--text-primary);
  border-bottom-color: var(--accent);
  font-weight: var(--weight-semibold);
}
.sekme-rozet {
  min-width: 18px;
  padding: 0 var(--space-1);
  border-radius: var(--radius-pill);
  background: var(--accent);
  color: var(--accent-contrast);
  font-size: var(--font-2xs);
  text-align: center;
}
.arsiv-icerik {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}
.filtre-cubugu {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  padding: var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-card);
}
.filtre-satir {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
  align-items: center;
}
.filtre-satir--alt {
  justify-content: space-between;
}
.filtre-arama {
  flex: 1;
  min-width: 220px;
}
.filtre-secim {
  min-width: 150px;
  flex: 1;
}
.filtre-bosluk {
  flex: 1;
}
.gorunum-secici {
  display: inline-flex;
  gap: var(--space-1);
}
.tarih-girdi {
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
.arsiv-govde {
  display: grid;
  grid-template-columns: 260px minmax(0, 1fr);
  gap: var(--space-4);
  align-items: start;
}
.klasor-yani {
  position: sticky;
  top: var(--space-4);
}
.belge-alani {
  min-width: 0;
}
.liste-iskelet {
  padding: var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-card);
}
.bos-alan {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-8);
  border: 1px dashed var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-card);
  text-align: center;
}
.bos-ikon {
  font-size: var(--font-32);
  color: var(--text-muted);
}
.bos-baslik {
  margin: 0;
  font-size: var(--font-lg);
  color: var(--text-secondary);
}
.bos-ipucu {
  margin: 0;
  font-size: var(--font-sm);
  color: var(--text-muted);
}
.tablo-sarmal {
  overflow-x: auto;
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-card);
}
.belge-tablo {
  width: 100%;
  border-collapse: collapse;
  min-width: 980px;
}
.belge-tablo th,
.belge-tablo td {
  padding: var(--space-3);
  text-align: left;
  border-bottom: 1px solid var(--border);
  font-size: var(--font-sm);
  vertical-align: middle;
}
.belge-tablo th {
  color: var(--text-muted);
  font-weight: var(--weight-semibold);
  white-space: nowrap;
  background: var(--bg-muted);
}
.belge-tablo tbody tr:hover {
  background: var(--surface-row-hover);
}
.belge-tablo tr.satir-arsivli {
  opacity: 0.78;
}
.hucre-dosya {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  min-width: 200px;
}
.dosya-buton {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  border: none;
  background: transparent;
  padding: 0;
  color: var(--text-primary);
  font-size: var(--font-sm);
  font-weight: var(--weight-semibold);
  text-align: left;
  cursor: pointer;
  min-width: 0;
}
.dosya-buton i {
  color: var(--accent-text);
}
.dosya-buton:hover .dosya-ad-metin,
.dosya-buton:hover span {
  text-decoration: underline;
}
.dosya-ad-metin {
  max-width: 220px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.etiketler {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-1);
}
.etiket-cip {
  padding: 0 var(--space-2);
  border-radius: var(--radius-pill);
  background: var(--accent-soft);
  color: var(--accent-text, var(--accent));
  font-size: var(--font-xs);
  white-space: nowrap;
}
.bos-deger {
  color: var(--text-muted);
}
.tarih-durum {
  display: inline-block;
  font-size: var(--font-xs);
  white-space: nowrap;
}
.tarih-gecmis {
  color: var(--danger-text);
  font-weight: var(--weight-semibold);
}
.tarih-yaklasan {
  color: var(--warning-text);
  font-weight: var(--weight-semibold);
}
.surum-rozet {
  display: inline-block;
  padding: 0 var(--space-2);
  border-radius: var(--radius-pill);
  background: var(--bg-muted);
  color: var(--text-secondary);
  font-size: var(--font-xs);
}
.satir-aksiyonlar,
.kart-aksiyonlar {
  display: flex;
  align-items: center;
  gap: var(--space-1);
  flex-wrap: wrap;
}
.kart-izgara {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: var(--space-4);
}
.belge-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  padding: var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-card);
}
.belge-kart--arsivli {
  opacity: 0.78;
}
.kart-ust {
  display: flex;
  align-items: center;
  gap: var(--space-2);
}
.kart-ust i {
  color: var(--accent-text);
}
.kart-dosya-ad {
  border: none;
  background: transparent;
  padding: 0;
  color: var(--text-primary);
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  text-align: left;
  cursor: pointer;
  word-break: break-word;
}
.kart-dosya-ad:hover {
  text-decoration: underline;
}
.kart-meta,
.kart-durumlar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-2);
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.onay-panel,
.yaklasan-panel,
.butunluk-panel {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}
.panel-ust {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
}
.panel-ust h3 {
  margin: 0;
  font-size: var(--font-xl);
}
.panel-bos {
  margin: 0;
  padding: var(--space-8);
  text-align: center;
  color: var(--text-muted);
  border: 1px dashed var(--border);
  border-radius: var(--radius-lg);
}
.yaklasan-liste,
.butunluk-liste {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.yaklasan-satir,
.butunluk-satir {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-wrap: wrap;
  padding: var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
  font-size: var(--font-sm);
  color: var(--text-secondary);
}
.butunluk-ozet {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 200px));
  gap: var(--space-3);
}
.butunluk-huecre {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  padding: var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-card);
}
.butunluk-huecre span {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.butunluk-huecre strong {
  font-size: var(--font-2xl);
}
.klasor-form {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}
.klasor-form-satir {
  display: flex;
  align-items: flex-end;
  gap: var(--space-4);
  flex-wrap: wrap;
}
.form-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
  flex: 1;
}
.form-alan label {
  font-size: var(--font-sm);
  color: var(--text-secondary);
  font-weight: var(--weight-medium);
}
.onay-kutu {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  font-size: var(--font-md);
  color: var(--text-secondary);
  cursor: pointer;
  padding-bottom: var(--space-2);
}
.w-full {
  width: 100%;
}
.mobil-klasor-buton {
  display: none;
}
@media (max-width: 1200px) {
  .kpi-serif {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}
@media (max-width: 900px) {
  .arsiv-govde {
    grid-template-columns: 1fr;
  }
  .klasor-yani {
    display: none;
  }
  .mobil-klasor-buton {
    display: inline-flex;
  }
}
@media (max-width: 640px) {
  .kpi-serif {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .arsiv-sekme {
    min-height: 44px;
  }
  .filtre-arama,
  .filtre-secim {
    min-width: 100%;
  }
  .tarih-girdi {
    width: 100%;
  }
}
</style>
