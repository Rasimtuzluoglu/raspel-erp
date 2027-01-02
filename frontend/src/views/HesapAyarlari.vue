<template>
  <div class="hesap-ayarlari">
    <PageHeader
      :title="t('hesapAyarlari.title')"
      icon="pi pi-cog"
    >
      <template #actions>
        <IlkZiyaretIpuclari
          anahtar="hesap-ayarlari"
          :baslik="t('hesapAyarlari.title')"
          :metin="t('hesapAyarlari.introText')"
        />
      </template>
    </PageHeader>

    <div class="ayarlar-duzen">
      <nav
        class="ayarlar-nav"
        :aria-label="t('hesapAyarlari.title')"
      >
        <!-- Genel Bakış: bölüm seçilmeden önce hesabın tek ekranlık özeti.
             Raporlar'daki merkez girişiyle aynı desen ve aktif stil. -->
        <button
          type="button"
          class="ayarlar-nav-merkez"
          :class="{ aktif: genelBakis }"
          :aria-current="genelBakis ? 'page' : undefined"
          @click="genelBakisaDon"
        >
          <i
            class="pi pi-th-large"
            aria-hidden="true"
          />
          <span>{{ t('hesapAyarlari.genelBakis') }}</span>
        </button>
        <template
          v-for="g in navGruplari"
          :key="g.baslik"
        >
          <div class="ayarlar-nav-grup">
            {{ g.baslik }}
          </div>
          <button
            v-for="b in g.bolumler"
            :key="b.key"
            type="button"
            class="ayarlar-nav-oge"
            :class="{ aktif: !genelBakis && aktifAnahtar === b.key }"
            :aria-current="!genelBakis && aktifAnahtar === b.key ? 'page' : undefined"
            @click="bolumSec(b.key)"
          >
            <i
              :class="b.ikon"
              aria-hidden="true"
            />
            <span class="ayarlar-nav-oge-metin">{{ b.label }}</span>
            <span
              v-if="bolumKirli(b.key)"
              class="ayarlar-nav-kirli"
              aria-hidden="true"
            />
            <span
              v-if="bolumKirli(b.key)"
              class="sr-only"
            >{{ t('hesapAyarlari.kaydedilmemisDegisiklik') }}</span>
          </button>
        </template>
        <template v-if="yonetimNav.length">
          <div class="ayarlar-nav-grup">
            {{ t('hesapAyarlari.grupYonetim') }}
          </div>
          <template
            v-for="grup in yonetimGruplariNav"
            :key="`grup-${grup.key}`"
          >
            <div
              class="ayarlar-nav-alt-grup"
              :data-test="`yonetim-grup-${grup.key}`"
            >
              {{ grup.baslik }}
            </div>
            <router-link
              v-for="b in grup.baglantilar"
              :key="`nav-${b.key}`"
              :to="b.yol"
              class="ayarlar-nav-baglanti"
              :data-test="`yonetim-${b.key}`"
              :title="b.aciklama"
            >
              <i
                :class="b.ikon"
                aria-hidden="true"
              />
              <span class="ayarlar-nav-baglanti-metin">
                <span>{{ b.etiket }}</span>
                <small>{{ b.aciklama }}</small>
              </span>
              <i
                class="pi pi-angle-right ayarlar-nav-ok"
                aria-hidden="true"
              />
            </router-link>
          </template>
        </template>
      </nav>

      <div class="ayar-icerik">
        <div class="bolum-secici">
          <label
            class="bolum-secici-etiket"
            for="bolum-secici"
          >{{ t('hesapAyarlari.bolumSec') }}</label>
          <AppSelect
            id="bolum-secici"
            v-model="bolumSecim"
            class="bolum-secici-input"
            :options="bolumSecenekleri"
            :aria-label="t('hesapAyarlari.bolumSec')"
            data-test="bolum-secici"
          />
        </div>

        <nav
          v-if="yonetimNav.length"
          class="yonetim-mobil"
          :aria-label="t('hesapAyarlari.grupYonetim')"
          data-test="yonetim-mobil"
        >
          <div class="ayarlar-nav-grup">
            {{ t('hesapAyarlari.grupYonetim') }}
          </div>
          <template
            v-for="grup in yonetimGruplariNav"
            :key="`mobil-grup-${grup.key}`"
          >
            <div
              class="ayarlar-nav-alt-grup"
              :data-test="`yonetim-mobil-grup-${grup.key}`"
            >
              {{ grup.baslik }}
            </div>
            <router-link
              v-for="b in grup.baglantilar"
              :key="`mobil-${b.key}`"
              :to="b.yol"
              class="ayarlar-nav-baglanti"
              :data-test="`yonetim-mobil-${b.key}`"
            >
              <i
                :class="b.ikon"
                aria-hidden="true"
              />
              <span class="ayarlar-nav-baglanti-metin">
                <span>{{ b.etiket }}</span>
                <small>{{ b.aciklama }}</small>
              </span>
              <i
                class="pi pi-angle-right ayarlar-nav-ok"
                aria-hidden="true"
              />
            </router-link>
          </template>
        </nav>

        <div
          v-show="!genelBakis"
          ref="icerikUst"
          class="bolum-ust"
        >
          <div class="bolum-ust-metin">
            <h2
              ref="bolumBasligi"
              class="bolum-baslik"
              tabindex="-1"
            >
              <i
                :class="aktifBolumBilgi.ikon"
                aria-hidden="true"
              />{{ aktifBolumBilgi.label }}
            </h2>
            <p class="bolum-aciklama">
              {{ aktifBolumBilgi.aciklama }}
            </p>
          </div>
          <div
            v-if="!bolumYetkisiz"
            class="bolum-ust-sag"
          >
            <span
              v-if="aktifBolumKirli"
              class="bolum-ust-durum"
              role="status"
            >{{ t('hesapAyarlari.kaydedilmemisDegisiklik') }}</span>
            <span
              v-else-if="aktifBolumKaydedildi"
              class="bolum-ust-durum bolum-ust-durum--basarili"
              role="status"
            >{{ t('hesapAyarlari.kaydedildiDurumu') }}</span>
            <Button
              v-if="aktifBolumBilgi.aksiyon"
              :label="aktifBolumBilgi.aksiyon.label"
              :icon="aktifBolumBilgi.aksiyon.ikon"
              :loading="bolumAksiyonYukleniyor"
              :disabled="bolumAksiyonEngelli"
              :outlined="bolumAksiyonEngelli"
              :severity="bolumAksiyonEngelli ? 'secondary' : undefined"
              data-test="bolum-kaydet"
              @click="aktifBolumBilgi.aksiyon.calistir()"
            />
            <span
              v-else-if="aktifBolumBilgi.ustNot"
              class="bolum-ust-not"
            >
              <i
                class="pi pi-info-circle"
                aria-hidden="true"
              />{{ aktifBolumBilgi.ustNot }}
            </span>
          </div>
          <p
            class="sr-only"
            role="status"
            aria-live="polite"
          >
            {{ durumMesaji }}
          </p>
        </div>

        <!-- Genel Bakış katmanı: bölüm seçilmeden önce özet. Bölüm seçilince
             kapanır, bölüm başlığı + kaydet çubuğu açılır. -->
        <section
          v-if="genelBakis"
          ref="ozetUst"
          class="ozet"
          aria-labelledby="ozet-baslik"
        >
          <header class="ozet-giris">
            <h2
              id="ozet-baslik"
              ref="ozetBaslikEl"
              class="ozet-baslik"
              tabindex="-1"
            >
              <i
                class="pi pi-th-large"
                aria-hidden="true"
              />{{ t('hesapAyarlari.genelBakis') }}
            </h2>
            <p class="ozet-aciklama">
              {{ t('hesapAyarlari.ozetAciklama') }}
            </p>
          </header>

          <div class="ozet-grid">
            <article
              class="ozet-kart ozet-kart--profil"
              aria-labelledby="ozet-profil-baslik"
            >
              <div class="ozet-kart-ust">
                <span class="ozet-ikon"><i
                  class="pi pi-user"
                  aria-hidden="true"
                /></span>
                <h3
                  id="ozet-profil-baslik"
                  class="ozet-kart-baslik"
                >
                  {{ t('hesapAyarlari.profilKarti') }}
                </h3>
              </div>
              <div class="ozet-profil">
                <img
                  v-if="avatarGorunen"
                  :src="avatarGorunen"
                  class="ozet-avatar"
                  alt=""
                >
                <span
                  v-else
                  class="ozet-avatar ozet-avatar--harf"
                  aria-hidden="true"
                >{{ basHarfler }}</span>
                <div class="ozet-profil-metin">
                  <span class="ozet-ad">{{ gorunenAd }}</span>
                  <span class="ozet-alt">@{{ kullanici?.username }}</span>
                  <div class="ozet-etiketler">
                    <Tag
                      :value="rolEtiketi"
                      severity="secondary"
                    />
                  </div>
                </div>
              </div>
              <dl class="ozet-liste ozet-meta">
                <div class="ozet-liste-satir">
                  <dt>{{ t('hesapAyarlari.eposta') }}</dt>
                  <dd data-test="ozet-profil-eposta">
                    {{ epostaMetni }}
                  </dd>
                </div>
                <div class="ozet-liste-satir">
                  <dt>{{ t('hesapAyarlari.sirket') }}</dt>
                  <dd data-test="ozet-profil-sirket">
                    {{ sirketMetni }}
                  </dd>
                </div>
                <div class="ozet-liste-satir">
                  <dt>{{ t('hesapAyarlari.hesapOlusturma') }}</dt>
                  <dd data-test="ozet-profil-tarih">
                    {{ olusturmaTarihiMetni }}
                  </dd>
                </div>
              </dl>
              <div class="ozet-aksiyonlar">
                <Button
                  :label="t('hesapAyarlari.profiliDuzenle')"
                  icon="pi pi-pencil"
                  size="small"
                  severity="secondary"
                  outlined
                  data-test="ozet-profil-duzenle"
                  @click="bolumSec('profil')"
                />
              </div>
            </article>

            <article
              class="ozet-kart"
              aria-labelledby="ozet-guvenlik-baslik"
            >
              <div class="ozet-kart-ust">
                <span class="ozet-ikon"><i
                  class="pi pi-shield"
                  aria-hidden="true"
                /></span>
                <h3
                  id="ozet-guvenlik-baslik"
                  class="ozet-kart-baslik"
                >
                  {{ t('hesapAyarlari.guvenlikKarti') }}
                </h3>
              </div>
              <div class="ozet-durum">
                <Tag
                  :value="twoFactorDurum === 'ACIK' ? t('hesapAyarlari.durumAcik') : t('hesapAyarlari.durumKapali')"
                  :severity="twoFactorDurum === 'ACIK' ? 'success' : 'warn'"
                  data-test="ozet-2fa-durum"
                />
                <span class="ozet-durum-etiket">{{ t('hesapAyarlari.ikiFaktorluDogrulama') }}</span>
              </div>
              <div class="ozet-aksiyonlar">
                <Button
                  :label="t('hesapAyarlari.sifreDegistir')"
                  icon="pi pi-key"
                  size="small"
                  severity="secondary"
                  outlined
                  data-test="ozet-sifre-degistir"
                  @click="sifreModalAcik = true"
                />
                <Button
                  :label="t('hesapAyarlari.guvenlikAyarlari')"
                  icon="pi pi-shield"
                  size="small"
                  severity="secondary"
                  outlined
                  data-test="ozet-guvenlik-ayarlari"
                  @click="bolumSec('guvenlik')"
                />
                <Button
                  :label="t('hesapAyarlari.passkeyYonetimi')"
                  icon="pi pi-lock"
                  size="small"
                  severity="secondary"
                  outlined
                  data-test="ozet-passkey"
                  @click="bolumSec('guvenlik')"
                />
              </div>
            </article>

            <article
              class="ozet-kart"
              aria-labelledby="ozet-gorunum-baslik"
            >
              <div class="ozet-kart-ust">
                <span class="ozet-ikon"><i
                  class="pi pi-palette"
                  aria-hidden="true"
                /></span>
                <h3
                  id="ozet-gorunum-baslik"
                  class="ozet-kart-baslik"
                >
                  {{ t('hesapAyarlari.gorunumKarti') }}
                </h3>
              </div>
              <dl class="ozet-liste">
                <div class="ozet-liste-satir">
                  <dt>{{ t('hesapAyarlari.temaModu') }}</dt>
                  <dd>{{ temaEtiketi }}</dd>
                </div>
                <div class="ozet-liste-satir">
                  <dt>{{ t('hesapAyarlari.vurguRengi') }}</dt>
                  <dd class="ozet-renk">
                    <span
                      class="ozet-renk-nokta"
                      :style="{ background: accentColor }"
                      aria-hidden="true"
                    />
                    <span>{{ accentColor.toUpperCase() }}</span>
                  </dd>
                </div>
                <div class="ozet-liste-satir">
                  <dt>{{ t('hesapAyarlari.dil') }}</dt>
                  <dd>{{ aktifDil === 'en' ? 'English' : t('hesapAyarlari.turkce') }}</dd>
                </div>
              </dl>
              <div class="ozet-aksiyonlar">
                <Button
                  :label="t('hesapAyarlari.gorunumuDuzenle')"
                  icon="pi pi-palette"
                  size="small"
                  severity="secondary"
                  outlined
                  data-test="ozet-gorunum-duzenle"
                  @click="bolumSec('gorunum')"
                />
              </div>
            </article>

            <article
              class="ozet-kart"
              aria-labelledby="ozet-bildirim-baslik"
            >
              <div class="ozet-kart-ust">
                <span class="ozet-ikon"><i
                  class="pi pi-bell"
                  aria-hidden="true"
                /></span>
                <h3
                  id="ozet-bildirim-baslik"
                  class="ozet-kart-baslik"
                >
                  {{ t('hesapAyarlari.bildirimler') }}
                </h3>
              </div>
              <dl class="ozet-liste">
                <div class="ozet-liste-satir">
                  <dt>{{ t('hesapAyarlari.bildirimTurleri') }}</dt>
                  <dd data-test="ozet-bildirim-sayac">
                    {{ bildirimSayaci }}
                  </dd>
                </div>
                <div class="ozet-liste-satir">
                  <dt>{{ t('bildirim.masaustuBaslik') }}</dt>
                  <dd
                    data-test="ozet-masaustu-durum"
                    :data-acik="masaustuIzinli ? 'true' : 'false'"
                  >
                    {{ masaustuDurumEtiketi }}
                  </dd>
                </div>
              </dl>
              <div class="ozet-aksiyonlar">
                <Button
                  :label="t('hesapAyarlari.bildirimleriDuzenle')"
                  icon="pi pi-bell"
                  size="small"
                  severity="secondary"
                  outlined
                  data-test="ozet-bildirim-duzenle"
                  @click="bolumSec('bildirimler')"
                />
              </div>
            </article>

            <article
              v-if="sirketAyarlariDuzenlenebilir"
              class="ozet-kart"
              aria-labelledby="ozet-yazdirma-baslik"
            >
              <div class="ozet-kart-ust">
                <span class="ozet-ikon"><i
                  class="pi pi-print"
                  aria-hidden="true"
                /></span>
                <h3
                  id="ozet-yazdirma-baslik"
                  class="ozet-kart-baslik"
                >
                  {{ t('hesapAyarlari.yazdirma') }}
                </h3>
              </div>
              <dl class="ozet-liste">
                <div class="ozet-liste-satir">
                  <dt>{{ t('hesapAyarlari.faturaSablonu') }}</dt>
                  <dd>
                    {{ t('hesapAyarlari.ozellestirilebilir') }}
                  </dd>
                </div>
                <div class="ozet-liste-satir">
                  <dt>{{ t('hesapAyarlari.fisYazdirmaAyarlari') }}</dt>
                  <dd data-test="ozet-fis-ozet">
                    {{ fisOzeti }}
                  </dd>
                </div>
              </dl>
              <div class="ozet-aksiyonlar">
                <Button
                  :label="t('hesapAyarlari.faturaSablonuTasarla')"
                  icon="pi pi-palette"
                  size="small"
                  severity="secondary"
                  outlined
                  data-test="ozet-fatura-tasarim"
                  @click="faturaTasarimModalAcik = true"
                />
                <Button
                  :label="t('hesapAyarlari.yazdirmaAyarlari')"
                  icon="pi pi-print"
                  size="small"
                  severity="secondary"
                  outlined
                  data-test="ozet-yazdirma-duzenle"
                  @click="bolumSec('yazdirma')"
                />
              </div>
            </article>

            <article
              v-if="authStore.isAdmin"
              class="ozet-kart"
              aria-labelledby="ozet-entegrasyon-baslik"
            >
              <div class="ozet-kart-ust">
                <span class="ozet-ikon"><i
                  class="pi pi-sparkles"
                  aria-hidden="true"
                /></span>
                <h3
                  id="ozet-entegrasyon-baslik"
                  class="ozet-kart-baslik"
                >
                  {{ t('hesapAyarlari.entegrasyonKarti') }}
                </h3>
              </div>
              <div class="ozet-durum">
                <SkeletonLoader
                  v-if="aiYukleniyor && !aiYuklendi"
                  :count="1"
                  width="5rem"
                  height="22px"
                />
                <Tag
                  v-else-if="aiYuklendi"
                  :value="aiDurum === 'AKTIF' ? t('hesapAyarlari.aiBagli') : t('hesapAyarlari.yapilandirilmadi')"
                  :severity="aiDurum === 'AKTIF' ? 'success' : 'warn'"
                  data-test="ozet-ai-durum"
                />
                <span
                  v-else
                  class="ozet-not"
                >{{ t('hesapAyarlari.durumIcinBolumuAcin') }}</span>
              </div>
              <dl
                v-if="aiYuklendi && aiDurum === 'AKTIF'"
                class="ozet-liste"
              >
                <div class="ozet-liste-satir">
                  <dt>{{ t('hesapAyarlari.aiSaglayici') }}</dt>
                  <dd data-test="ozet-ai-saglayici">
                    {{ aiSaglayiciEtiketi }}
                  </dd>
                </div>
                <div class="ozet-liste-satir">
                  <dt>{{ t('hesapAyarlari.model') }}</dt>
                  <dd data-test="ozet-ai-model">
                    {{ aiModelEtiketi }}
                  </dd>
                </div>
              </dl>
              <div class="ozet-aksiyonlar">
                <Button
                  :label="t('hesapAyarlari.aiYonet')"
                  icon="pi pi-link"
                  size="small"
                  severity="secondary"
                  outlined
                  data-test="ozet-ai-yonet"
                  @click="bolumSec('entegrasyonlar')"
                />
              </div>
            </article>

            <article
              v-if="sirketAyarlariDuzenlenebilir"
              class="ozet-kart"
              aria-labelledby="ozet-marka-baslik"
            >
              <div class="ozet-kart-ust">
                <span class="ozet-ikon"><i
                  class="pi pi-image"
                  aria-hidden="true"
                /></span>
                <h3
                  id="ozet-marka-baslik"
                  class="ozet-kart-baslik"
                >
                  {{ t('hesapAyarlari.markaKarti') }}
                </h3>
              </div>
              <div class="ozet-durum">
                <SkeletonLoader
                  v-if="!markaLogoYuklendi && !markaLogoHata"
                  :count="1"
                  width="5rem"
                  height="22px"
                />
                <Tag
                  v-else-if="markaLogoHata"
                  :value="t('hesapAyarlari.logoYuklenemedi')"
                  severity="warn"
                  data-test="ozet-logo-durum"
                />
                <Tag
                  v-else
                  :value="sirketLogosu ? t('hesapAyarlari.logoVar') : t('hesapAyarlari.logoYok')"
                  :severity="sirketLogosu ? 'success' : 'secondary'"
                  data-test="ozet-logo-durum"
                />
              </div>
              <dl
                v-if="sirketAdi"
                class="ozet-liste"
              >
                <div class="ozet-liste-satir">
                  <dt>{{ t('hesapAyarlari.sirket') }}</dt>
                  <dd data-test="ozet-marka-sirket">
                    {{ sirketMetni }}
                  </dd>
                </div>
              </dl>
              <div
                v-if="markaLogoYuklendi && sirketLogosu"
                class="ozet-logo-kutu"
              >
                <img
                  :src="sirketLogosu"
                  :alt="t('hesapAyarlari.markaBaslik')"
                  class="ozet-logo"
                >
              </div>
              <div class="ozet-aksiyonlar">
                <Button
                  :label="t('hesapAyarlari.markaDuzenle')"
                  icon="pi pi-upload"
                  size="small"
                  severity="secondary"
                  outlined
                  data-test="ozet-marka-duzenle"
                  @click="bolumSec('marka')"
                />
              </div>
            </article>
          </div>
        </section>

        <div
          v-if="bolumYetkisiz"
          class="erisim-kutu"
          role="status"
          data-test="bolum-erisim-yok"
        >
          <Message
            severity="info"
            :closable="false"
            :text="t('hesapAyarlari.erisimYetkisiYok')"
          />
          <div class="erisim-aksiyon">
            <Button
              :label="t('hesapAyarlari.genelBakis')"
              icon="pi pi-th-large"
              outlined
              data-test="erisim-genel-bakis"
              @click="genelBakisaDon"
            />
          </div>
        </div>
        <template v-else>
          <div
            v-if="aktifAnahtar === 'profil'"
            class="sekme-icerik"
            data-bolum="profil"
          >
            <div class="ayarlar-grid">
              <Card class="ayar-kart">
                <template #title>
                  <h3>
                    <i
                      class="pi pi-user"
                      aria-hidden="true"
                    />{{ t('hesapAyarlari.profilBilgileri') }}
                  </h3>
                </template>
                <template #content>
                  <div class="form-grid profil-form-grid">
                    <div class="field">
                      <label for="profil-kullanici-adi">{{ t('hesapAyarlari.kullaniciAdi') }}</label>
                      <InputText
                        id="profil-kullanici-adi"
                        :model-value="kullanici?.username"
                        disabled
                        class="w-full"
                      />
                    </div>
                    <div class="field">
                      <label for="profil-gorunen-ad">{{ t('hesapAyarlari.gorunenAd') }}</label>
                      <InputText
                        id="profil-gorunen-ad"
                        v-model="profilForm.displayName"
                        class="w-full"
                      />
                    </div>
                    <div class="field field--tam">
                      <label for="profil-firma-adi">{{ t('hesapAyarlari.profilFirmaAdi') }}</label>
                      <InputText
                        id="profil-firma-adi"
                        v-model="profilForm.companyName"
                        class="w-full"
                        aria-describedby="profil-firma-adi-yardim"
                      />
                      <small
                        id="profil-firma-adi-yardim"
                        class="field-ipucu"
                      >
                        {{ t('hesapAyarlari.profilFirmaAdiYardim') }}
                      </small>
                      <Button
                        v-if="authStore.isAdmin"
                        :label="t('hesapAyarlari.sirketBilgileriniDuzenle')"
                        icon="pi pi-building"
                        size="small"
                        text
                        class="profil-sirket-baglanti"
                        data-test="profil-sirket-baglanti"
                        @click="sirketAyarlarinaGit"
                      />
                    </div>
                    <div class="field field--tam">
                      <label>{{ t('hesapAyarlari.avatar') }}</label>
                      <div class="avatar-satir">
                        <img
                          v-if="profilForm.avatarUrl"
                          :src="profilForm.avatarUrl"
                          class="avatar-onizleme"
                          alt=""
                        >
                        <span
                          v-else
                          class="avatar-bos"
                        ><i class="pi pi-user" /></span>
                        <Button
                          :label="t('hesapAyarlari.avatarYukle')"
                          icon="pi pi-upload"
                          size="small"
                          class="p-button-outlined"
                          :loading="avatarYukleniyor"
                          @click="avatarInput?.click()"
                        />
                        <input
                          ref="avatarInput"
                          type="file"
                          accept="image/*"
                          class="gizli-input"
                          @change="avatarSec"
                        >
                      </div>
                      <InputText
                        v-model="profilForm.avatarUrl"
                        class="w-full"
                        :placeholder="t('hesapAyarlari.avatarUrl')"
                      />
                    </div>
                  </div>
                </template>
              </Card>

              <!-- Sifre degistirme tek kaynak: PasswordChangeModal. Iki sutunlu
                   kart izgarasinda yarim kalan bos kart yerine ince serit. -->
              <section
                class="sifre-serit"
                aria-labelledby="profil-sifre-baslik"
              >
                <div class="sifre-serit-metin">
                  <h3
                    id="profil-sifre-baslik"
                    class="sifre-serit-baslik"
                  >
                    <i
                      class="pi pi-lock"
                      aria-hidden="true"
                    />{{ t('hesapAyarlari.sifreDegistir') }}
                  </h3>
                  <p class="sifre-serit-aciklama">
                    {{ t('hesapAyarlari.sifreDegistirAciklama') }}
                  </p>
                </div>
                <Button
                  :label="t('hesapAyarlari.sifreDegistirBtn')"
                  icon="pi pi-key"
                  severity="secondary"
                  outlined
                  @click="sifreModalAcik = true"
                />
              </section>
            </div>
          </div>

          <div
            v-else-if="aktifAnahtar === 'guvenlik'"
            class="sekme-icerik sekme-icerik--ikili"
            data-bolum="guvenlik"
          >
            <div class="ayarlar-grid">
              <Card class="ayar-kart">
                <template #title>
                  <div class="baslik-satir">
                    <h3 class="baslik-ic">
                      <i
                        class="pi pi-shield"
                        aria-hidden="true"
                      />{{ t('hesapAyarlari.ikiFaktorluDogrulama') }}
                    </h3>
                    <Tag
                      :value="twoFactorDurum === 'ACIK' ? t('hesapAyarlari.durumAcik') : t('hesapAyarlari.durumKapali')"
                      :severity="twoFactorDurum === 'ACIK' ? 'success' : 'warn'"
                      data-test="iki-fa-durum"
                    />
                  </div>
                </template>
                <template #content>
                  <div
                    v-if="twoFactorDurum === 'ACIK'"
                    class="iki-fa-acik"
                  >
                    <div class="iki-fa-baslik">
                      <i class="pi pi-check-circle iki-fa-ok" />
                      <span>2FA <strong>{{ t('hesapAyarlari.aktif') }}</strong>. {{ t('hesapAyarlari.hesabinizGuvende') }}</span>
                    </div>
                    <div class="field iki-fa-kapat-alan">
                      <label>{{ t('hesapAyarlari.kapatmaKoduLabel') }}</label>
                      <div class="kod-satir">
                        <InputText
                          v-model="kapatmaKodu"
                          class="w-full"
                          :placeholder="t('hesapAyarlari.altiHaneliKod')"
                        />
                        <Button
                          :label="t('hesapAyarlari.ikiFaKapat')"
                          icon="pi pi-shield"
                          severity="danger"
                          outlined
                          :loading="kaydediliyor"
                          @click="ikiFakapat"
                        />
                      </div>
                    </div>
                  </div>
                  <div v-else>
                    <template v-if="!kurulumData">
                      <p class="kart-aciklama">
                        {{ t('hesapAyarlari.ikiFaAciklama') }}
                      </p>
                      <Button
                        :label="t('hesapAyarlari.ikiFaKur')"
                        icon="pi pi-qrcode"
                        :loading="kaydediliyor"
                        @click="kurulumBaslat"
                      />
                    </template>
                    <template v-else>
                      <div class="iki-fa-kurulum">
                        <p>
                          <strong>1.</strong> {{ t('hesapAyarlari.adim1Metin') }}
                        </p>
                        <div class="secret-kutu">
                          <code>{{ kurulumData.secret }}</code>
                          <Button
                            icon="pi pi-copy"
                            :aria-label="$t('common.copy')"
                            rounded
                            text
                            @click="kopyala(kurulumData.secret)"
                          />
                        </div>
                        <div
                          v-if="qrGorselUrl"
                          class="qr-gorsel"
                        >
                          <img
                            :src="qrGorselUrl"
                            :alt="t('hesapAyarlari.qrAlt')"
                            width="180"
                            height="180"
                          >
                        </div>
                        <p class="otpauth-satir">
                          <small>{{ kurulumData.qrCodeUri }}</small>
                        </p>
                        <p><strong>2.</strong> {{ t('hesapAyarlari.adim2Metin') }}</p>
                        <div class="kod-satir">
                          <InputText
                            v-model="dogrulamaKodu"
                            class="w-full"
                            :placeholder="t('hesapAyarlari.altiHaneliKod')"
                          />
                          <Button
                            :label="t('hesapAyarlari.dogrulaAktifEt')"
                            icon="pi pi-check"
                            :loading="kaydediliyor"
                            @click="ikiFakAktifEt"
                          />
                        </div>
                      </div>
                    </template>
                  </div>
                </template>
              </Card>

              <PasskeyYonetimi />

              <Card class="ayar-kart">
                <template #title>
                  <h3>
                    <i
                      class="pi pi-desktop"
                      aria-hidden="true"
                    />{{ t('hesapAyarlari.aktifOturumlar') }}
                  </h3>
                </template>
                <template #content>
                  <p class="kart-aciklama">
                    {{ t('hesapAyarlari.oturumAciklama') }}
                  </p>
                  <SkeletonLoader
                    v-if="oturumYukleniyor && !oturumYuklendi"
                    :count="3"
                    height="44px"
                  />
                  <div
                    v-else-if="oturumHata && !oturumYuklendi"
                    class="ayar-hata"
                    role="alert"
                    data-test="oturum-hata"
                  >
                    <i
                      class="pi pi-exclamation-triangle"
                      aria-hidden="true"
                    />
                    <span>{{ oturumHata }}</span>
                    <Button
                      :label="t('common.retry')"
                      icon="pi pi-refresh"
                      size="small"
                      text
                      @click="oturumlariYukle"
                    />
                  </div>
                  <DataTable
                    v-else
                    class="oturum-tablo"
                    :value="aktifOturumlar"
                    :loading="oturumYukleniyor"
                    size="small"
                  >
                    <template #empty>
                      <div
                        class="tablo-bos"
                        data-test="oturum-bos"
                      >
                        <i
                          class="pi pi-desktop"
                          aria-hidden="true"
                        />
                        <span>{{ t('hesapAyarlari.aktifOturumYok') }}</span>
                      </div>
                    </template>
                    <Column
                      :header="t('hesapAyarlari.kullanici')"
                      field="kullaniciAdi"
                    />
                    <Column header="IP">
                      <template #body="s">
                        {{ s.data.ip || '-' }}
                      </template>
                    </Column>
                    <Column :header="t('hesapAyarlari.girisZamani')">
                      <template #body="s">
                        {{ formatTarihSaat(s.data.girisZamani, '-') }}
                      </template>
                    </Column>
                    <Column
                      header=""
                      style="width: 90px"
                    >
                      <template #body="s">
                        <Button
                          v-if="s.data.kullaniciId !== authStore?.kullanici?.id"
                          :label="t('hesapAyarlari.sonlandir')"
                          icon="pi pi-sign-out"
                          size="small"
                          severity="danger"
                          text
                          @click="oturumSonlandir(s.data)"
                        />
                      </template>
                    </Column>
                  </DataTable>
                </template>
                <template #footer>
                  <div class="kart-aksiyon">
                    <Button
                      :label="$t('common.refresh')"
                      icon="pi pi-refresh"
                      size="small"
                      text
                      @click="oturumlariYukle"
                    />
                  </div>
                </template>
              </Card>
              <IpWhitelistAyarlari v-if="authStore.isAdmin" />
            </div>
          </div>

          <div
            v-else-if="aktifAnahtar === 'gorunum'"
            class="sekme-icerik"
            data-bolum="gorunum"
          >
            <Card class="ayar-kart">
              <template #title>
                <h3>
                  <i
                    class="pi pi-palette"
                    aria-hidden="true"
                  />{{ t('hesapAyarlari.gorunumKartBaslik') }}
                </h3>
              </template>
              <template #content>
                <div class="form-grid">
                  <div class="field">
                    <label>{{ t('hesapAyarlari.temaModu') }}</label>
                    <div class="tema-butonlari">
                      <Button
                        :label="t('hesapAyarlari.acik')"
                        icon="pi pi-sun"
                        :severity="!isDark && mode !== 'system' ? 'contrast' : 'secondary'"
                        :outlined="isDark || mode === 'system'"
                        @click="applyMode('light')"
                      />
                      <Button
                        :label="t('hesapAyarlari.koyu')"
                        icon="pi pi-moon"
                        :severity="isDark && mode !== 'system' ? 'contrast' : 'secondary'"
                        :outlined="!isDark || mode === 'system'"
                        @click="applyMode('dark')"
                      />
                      <Button
                        :label="t('hesapAyarlari.sistem')"
                        icon="pi pi-desktop"
                        :severity="mode === 'system' ? 'contrast' : 'secondary'"
                        :outlined="mode !== 'system'"
                        :title="t('theme.systemHint')"
                        @click="applyMode('system')"
                      />
                    </div>
                  </div>
                  <div class="field">
                    <label>{{ t('hesapAyarlari.vurguRengi') }}</label>
                    <div class="renk-secenekleri">
                      <button
                        v-for="p in temaPaletleri"
                        :key="p.id"
                        type="button"
                        class="renk-dot"
                        :class="{ aktif: accentColor === p.accent }"
                        :style="{ '--renk-dot': p.accent }"
                        :title="p.name"
                        :aria-label="p.name"
                        @click="applyColor(p.accent)"
                      />
                      <label
                        class="renk-ozel"
                        :style="{ '--renk-dot': accentColor }"
                        :title="t('hesapAyarlari.ozelRenk')"
                      >
                        <input
                          type="color"
                          :value="accentColor"
                          :aria-label="t('hesapAyarlari.ozelRenk')"
                          @input="applyColor($event.target.value)"
                        >
                      </label>
                    </div>
                  </div>
                  <div class="field">
                    <label>{{ t('hesapAyarlari.dil') }}</label>
                    <div class="tema-butonlari">
                      <Button
                        :label="t('hesapAyarlari.turkce')"
                        icon="pi pi-flag"
                        :severity="aktifDil === 'tr' ? 'contrast' : 'secondary'"
                        :outlined="aktifDil !== 'tr'"
                        @click="dilDegistir('tr')"
                      />
                      <Button
                        label="English"
                        icon="pi pi-globe"
                        :severity="aktifDil === 'en' ? 'contrast' : 'secondary'"
                        :outlined="aktifDil !== 'en'"
                        @click="dilDegistir('en')"
                      />
                    </div>
                  </div>
                </div>
              </template>
            </Card>
          </div>

          <div
            v-else-if="aktifAnahtar === 'bildirimler'"
            class="sekme-icerik"
            data-bolum="bildirimler"
          >
            <Card class="ayar-kart">
              <template #title>
                <h3>
                  <i
                    class="pi pi-bell"
                    aria-hidden="true"
                  />{{ t('hesapAyarlari.bildirimTercihleri') }}
                </h3>
              </template>
              <template #content>
                <p class="kart-aciklama">
                  {{ t('hesapAyarlari.bildirimAciklama') }}
                </p>
                <SkeletonLoader
                  v-if="tercihYukleniyor && !tercihYuklendi"
                  :count="4"
                  height="32px"
                />
                <div
                  v-else-if="tercihHata"
                  class="ayar-hata"
                  role="alert"
                  data-test="bildirim-hata"
                >
                  <i
                    class="pi pi-exclamation-triangle"
                    aria-hidden="true"
                  />
                  <span>{{ tercihHata }}</span>
                  <Button
                    :label="t('common.retry')"
                    icon="pi pi-refresh"
                    size="small"
                    text
                    @click="tercihleriYukle"
                  />
                </div>
                <BildirimTercihListesi
                  v-else
                  id-onek="bildirim"
                />
                <BildirimKanallari />
              </template>
            </Card>
          </div>

          <div
            v-else-if="aktifAnahtar === 'entegrasyonlar'"
            class="sekme-icerik sekme-icerik--ikili"
            data-bolum="entegrasyonlar"
          >
            <div class="ayarlar-grid">
              <Card class="ayar-kart ai-ayar-kart">
                <template #title>
                  <div class="ai-baslik-satir">
                    <h3 class="baslik-ic ai-baslik-ic">
                      <i
                        class="pi pi-sparkles"
                        aria-hidden="true"
                      />{{ t('hesapAyarlari.yapayZekaEntegrasyonu') }}
                    </h3>
                    <Tag
                      v-if="aiYuklendi"
                      :value="aiDurum === 'AKTIF' ? t('hesapAyarlari.aiAktif') : t('hesapAyarlari.yapilandirilmadi')"
                      :severity="aiDurum === 'AKTIF' ? 'success' : 'warn'"
                    />
                  </div>
                </template>
                <template #content>
                  <SkeletonLoader
                    v-if="aiYukleniyor && !aiYuklendi"
                    :count="3"
                    height="40px"
                  />
                  <div
                    v-else-if="aiHata"
                    class="ayar-hata"
                    role="alert"
                    data-test="ai-hata"
                  >
                    <i
                      class="pi pi-exclamation-triangle"
                      aria-hidden="true"
                    />
                    <span>{{ aiHata }}</span>
                    <Button
                      :label="t('common.retry')"
                      icon="pi pi-refresh"
                      size="small"
                      text
                      @click="aiConfigGetir"
                    />
                  </div>
                  <div
                    v-else
                    class="form-grid ai-form-grid"
                  >
                    <p class="kart-aciklama">
                      {{ t('hesapAyarlari.aiAciklama') }}
                    </p>
                    <div class="field">
                      <label>{{ t('hesapAyarlari.aiSaglayici') }}</label>
                      <Dropdown
                        v-model="aiForm.provider"
                        :options="aiSaglayicilar"
                        option-label="name"
                        option-value="value"
                        :placeholder="t('hesapAyarlari.saglayiciSecin')"
                        class="w-full"
                        @change="onProviderChange"
                      />
                    </div>
                    <div class="field ai-model-alan">
                      <label>{{ t('hesapAyarlari.model') }}</label>
                      <Dropdown
                        v-model="aiForm.model"
                        :options="aktifModelListesi"
                        option-label="name"
                        option-value="value"
                        :placeholder="t('hesapAyarlari.modelSecin')"
                        class="w-full"
                      />
                    </div>
                    <div class="field ai-api-key-alan">
                      <label>API Key</label>
                      <div class="ai-key-satir">
                        <InputText
                          v-model="aiForm.apiKey"
                          :type="aiKeyGoster ? 'text' : 'password'"
                          :placeholder="aiKeyPlaceholder"
                          class="ai-key-input"
                        />
                        <Button
                          :icon="aiKeyGoster ? 'pi pi-eye-slash' : 'pi pi-eye'"
                          :aria-label="aiKeyGoster ? t('common.hide') : t('common.show')"
                          :title="aiKeyGoster ? t('common.hide') : t('common.show')"
                          severity="secondary"
                          outlined
                          @click="aiKeyGoster = !aiKeyGoster"
                        />
                      </div>
                      <small
                        v-if="aiMevcutMaskeliKey && !aiForm.apiKey"
                        class="metin-soluk"
                      >
                        {{ t('hesapAyarlari.mevcutAnahtar') }}: <code>{{ aiMevcutMaskeliKey }}</code>
                      </small>
                      <a
                        v-if="aiApiKeyYardimUrl"
                        :href="aiApiKeyYardimUrl"
                        class="ai-api-key-yardim"
                        data-test="ai-api-key-yardim"
                        target="_blank"
                        rel="noopener noreferrer"
                      >
                        <i
                          class="pi pi-external-link"
                          aria-hidden="true"
                        />
                        {{ t('hesapAyarlari.apiKeyNasilAlinir') }}
                      </a>
                    </div>
                  </div>
                  <div
                    v-if="aiTestSonucu"
                    class="ai-test-sonuc"
                    :class="aiTestSonucu.basarili ? 'ai-test-sonuc--basarili' : 'ai-test-sonuc--hata'"
                    :role="aiTestSonucu.basarili ? 'status' : 'alert'"
                    data-test="ai-test-sonuc"
                  >
                    <i
                      :class="aiTestSonucu.basarili ? 'pi pi-check-circle' : 'pi pi-exclamation-triangle'"
                      aria-hidden="true"
                    />
                    <div class="ai-test-sonuc-metin">
                      <strong>
                        {{ aiTestSonucu.basarili ? t('hesapAyarlari.aiTestBasariliBaslik') : t('hesapAyarlari.aiTestBasarisizBaslik') }}
                      </strong>
                      <span>{{ aiTestSonucu.mesaj }}</span>
                    </div>
                    <span class="ai-test-sonuc-saat">{{ aiTestSonucu.zaman }}</span>
                  </div>
                </template>
                <template
                  v-if="aiYuklendi && !aiHata"
                  #footer
                >
                  <div class="kart-aksiyon ai-kart-aksiyon">
                    <Button
                      v-if="aiDurum === 'AKTIF'"
                      class="ai-kaldir-btn"
                      :label="t('hesapAyarlari.kaldir')"
                      icon="pi pi-trash"
                      severity="danger"
                      outlined
                      :loading="aiKaydediliyor"
                      @click="aiConfigSil"
                    />
                    <Button
                      :label="t('hesapAyarlari.baglantiyiTestEt')"
                      icon="pi pi-bolt"
                      severity="info"
                      outlined
                      :loading="aiTestEdiliyor"
                      :disabled="aiDurum !== 'AKTIF' && !aiForm.apiKey"
                      data-test="ai-baglanti-test"
                      @click="aiBaglantiTestEt"
                    />
                    <Button
                      :label="t('hesapAyarlari.aiAyarlariniKaydet')"
                      icon="pi pi-check"
                      :loading="aiKaydediliyor"
                      data-test="ai-ayarlari-kaydet"
                      @click="aiConfigKaydet"
                    />
                  </div>
                </template>
              </Card>

              <Card class="ayar-kart token-kart">
                <template #title>
                  <h3>
                    <i
                      class="pi pi-key"
                      aria-hidden="true"
                    />{{ t('hesapAyarlari.apiErisimTokenlari') }}
                  </h3>
                </template>
                <template #content>
                  <p class="kart-aciklama">
                    {{ t('hesapAyarlari.tokenAciklama') }}
                    <code>{{ t('hesapAyarlari.tokenUyariNotu') }}</code> {{ t('hesapAyarlari.tokenBaslikIleKullanilir') }}
                  </p>
                  <div
                    v-if="yeniToken"
                    class="token-uyari"
                  >
                    <i class="pi pi-info-circle" />
                    <span>{{ t('hesapAyarlari.yeniTokenUyari') }}</span>
                    <code class="token-deger">{{ yeniToken }}</code>
                  </div>
                  <SkeletonLoader
                    v-if="tokenYukleniyor && !tokenYuklendi"
                    :count="3"
                    height="44px"
                  />
                  <div
                    v-else-if="tokenHata"
                    class="ayar-hata"
                    role="alert"
                    data-test="token-hata"
                  >
                    <i
                      class="pi pi-exclamation-triangle"
                      aria-hidden="true"
                    />
                    <span>{{ tokenHata }}</span>
                    <Button
                      :label="t('common.retry')"
                      icon="pi pi-refresh"
                      size="small"
                      text
                      @click="tokenlariYukle"
                    />
                  </div>
                  <div
                    v-else
                    class="token-liste"
                  >
                    <div
                      v-if="tokenlar.length === 0 && !yeniToken"
                      class="token-bos"
                    >
                      <i class="pi pi-key" />
                      <span>{{ t('hesapAyarlari.tokenYok') }}</span>
                    </div>
                    <div
                      v-for="token in tokenlar"
                      :key="token.id"
                      class="token-satir"
                    >
                      <div class="token-bilgi">
                        <span class="token-ad">{{ token.ad }}</span>
                        <span class="token-tarih">{{ token.olusturmaTarihi ? formatTarih(token.olusturmaTarihi) : '' }}</span>
                      </div>
                      <Button
                        icon="pi pi-trash"
                        :aria-label="$t('common.delete')"
                        rounded
                        text
                        severity="danger"
                        @click="tokenSil(token)"
                      />
                    </div>
                  </div>
                </template>
                <template #footer>
                  <div class="kart-aksiyon">
                    <Button
                      icon="pi pi-plus"
                      :label="t('hesapAyarlari.yeniToken')"
                      :disabled="tokenYukleniyor && !tokenYuklendi"
                      @click="tokenOlustur"
                    />
                  </div>
                </template>
              </Card>
            </div>
          </div>

          <div
            v-else-if="aktifAnahtar === 'yazdirma'"
            class="sekme-icerik sekme-icerik--ikili"
            data-bolum="yazdirma"
          >
            <div class="ayarlar-grid">
              <Card class="ayar-kart">
                <template #title>
                  <h3 class="baslik-satir">
                    <span><i
                      class="pi pi-print"
                      aria-hidden="true"
                    />{{ t('hesapAyarlari.faturaYazdirmaSablonu') }}</span>
                    <Tag
                      :value="t('hesapAyarlari.ozellestirilebilir')"
                      severity="info"
                    />
                  </h3>
                </template>
                <template #content>
                  <p class="kart-aciklama">
                    {{ t('hesapAyarlari.faturaSablonAciklama') }}
                  </p>
                  <ul class="sablon-ozellikler">
                    <li>
                      <i
                        class="pi pi-check"
                        aria-hidden="true"
                      />
                      <span>{{ t('hesapAyarlari.sablonOzellikLogo') }}</span>
                    </li>
                    <li>
                      <i
                        class="pi pi-check"
                        aria-hidden="true"
                      />
                      <span>{{ t('hesapAyarlari.sablonOzellikTablosu') }}</span>
                    </li>
                    <li>
                      <i
                        class="pi pi-check"
                        aria-hidden="true"
                      />
                      <span>{{ t('hesapAyarlari.sablonOzellikOdeme') }}</span>
                    </li>
                    <li>
                      <i
                        class="pi pi-check"
                        aria-hidden="true"
                      />
                      <span>{{ t('hesapAyarlari.sablonOzellikCikti') }}</span>
                    </li>
                  </ul>
                </template>
                <template #footer>
                  <div class="kart-aksiyon">
                    <Button
                      :label="t('hesapAyarlari.faturaSablonTasarimci')"
                      icon="pi pi-palette"
                      @click="faturaTasarimModalAcik = true"
                    />
                  </div>
                </template>
              </Card>

              <FisYazdirmaAyarlari />
            </div>
          </div>

          <div
            v-else-if="aktifAnahtar === 'marka'"
            class="sekme-icerik"
            data-bolum="marka"
          >
            <div class="ayarlar-grid">
              <Card class="ayar-kart marka-kart">
                <template #title>
                  <h3>
                    <i
                      class="pi pi-image"
                      aria-hidden="true"
                    />{{ t('hesapAyarlari.markaBaslik') }}
                  </h3>
                </template>
                <template #content>
                  <div
                    class="marka-duzen"
                    :class="{ 'marka-duzen--hata': markaLogoHata }"
                  >
                    <div v-if="!markaLogoHata">
                      <SkeletonLoader
                        v-if="!markaLogoYuklendi"
                        :count="1"
                        height="110px"
                      />
                      <div
                        v-else
                        class="marka-onizleme"
                      >
                        <img
                          :src="markaOnizleme"
                          alt="logo"
                          class="marka-logo"
                        >
                      </div>
                    </div>
                    <div class="marka-bilgi">
                      <p class="kart-aciklama">
                        {{ t('hesapAyarlari.markaAciklama') }}
                      </p>
                      <div
                        v-if="authStore.isAdmin"
                        class="marka-sirket-yonlendirme"
                        data-test="marka-sirketler-notu"
                      >
                        <span>{{ t('hesapAyarlari.markaDigerSirketlerNotu') }}</span>
                        <Button
                          :label="t('hesapAyarlari.sirketBilgileriniDuzenle')"
                          icon="pi pi-building"
                          size="small"
                          text
                          data-test="marka-sirketler-baglanti"
                          @click="sirketAyarlarinaGit"
                        />
                      </div>
                      <div
                        v-if="markaLogoHata"
                        class="ayar-hata"
                        role="alert"
                        data-test="marka-hata"
                      >
                        <i
                          class="pi pi-exclamation-triangle"
                          aria-hidden="true"
                        />
                        <span>{{ markaLogoHata }}</span>
                        <Button
                          :label="t('common.retry')"
                          icon="pi pi-refresh"
                          size="small"
                          text
                          @click="markaLogoYukle(true)"
                        />
                      </div>
                      <p
                        v-else-if="markaLogoYuklendi && !markaVar"
                        class="marka-bos-not"
                      >
                        {{ t('hesapAyarlari.logoYok') }}
                      </p>
                      <input
                        ref="markaInput"
                        type="file"
                        accept="image/png,image/jpeg,image/webp,image/gif"
                        class="gizli-input"
                        @change="markaSec"
                      >
                      <small
                        v-if="markaHata"
                        class="p-error"
                      >{{ markaHata }}</small>
                      <div
                        v-if="markaLogoYuklendi && !markaLogoHata"
                        class="kart-aksiyon marka-eylemler"
                      >
                        <Button
                          :label="t('hesapAyarlari.logoYukle')"
                          icon="pi pi-upload"
                          :loading="markaYukleniyor"
                          @click="$refs.markaInput.click()"
                        />
                        <Button
                          v-if="markaVar"
                          :label="t('hesapAyarlari.logoKaldir')"
                          icon="pi pi-trash"
                          severity="danger"
                          outlined
                          @click="markaKaldir"
                        />
                      </div>
                    </div>
                  </div>
                </template>
              </Card>
            </div>
          </div>
        </template>
      </div>
    </div>

    <FaturaTasarimModal
      v-if="faturaTasarimModalAcik"
      v-model:visible="faturaTasarimModalAcik"
    />
    <PasswordChangeModal
      v-if="sifreModalAcik"
      v-model:visible="sifreModalAcik"
    />
  </div>
</template>

<script setup>
import { ref, computed, h, inject, onMounted, onBeforeUnmount, nextTick, watch, defineAsyncComponent } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRoute, useRouter, onBeforeRouteLeave, matchedRouteKey } from 'vue-router'
import { useToast } from 'primevue/usetoast'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { kullaniciAPI, aiConfigAPI, apiTokenAPI, uploadAPI } from '../api/index.js'
import { useAuthStore } from '../stores/authStore.js'
import { useConfirm } from 'primevue/useconfirm'
import { useMarka } from '../composables/useMarka.js'
import { useTheme, TEMA_PALETLERI } from '../composables/useTheme.js'
import { useLocale } from '../composables/useLocale.js'
import { useBildirimTercihleri } from '../composables/useBildirimTercihleri.js'
import { useMasaustuBildirim } from '../composables/useMasaustuBildirim.js'
import { sirketLogosuDosyadanYukle, sirketLogosuKaldir } from '../composables/useSirketLogosu.js'
import {
  AYAR_BOLUMLERI,
  AYAR_BOLUM_ANAHTARLARI,
  ayarBolumuErisilebilir,
  sirketAyarlariDuzenlenebilir as kullaniciSirketAyariDuzenleyebilir,
  yonetimGruplari
} from '../config/ayarlar.js'
import IlkZiyaretIpuclari from '../components/IlkZiyaretIpuclari.vue'
import AppSelect from '../components/form/AppSelect.vue'
import BildirimTercihListesi from '../components/BildirimTercihListesi.vue'
import BildirimKanallari from '../components/BildirimKanallari.vue'
import SkeletonLoader from '../components/SkeletonLoader.vue'
import { formatDate, formatTarihKisa as formatTarih, formatTarihSaat } from '../utils/format.js'

// Agir modallar yalnizca acildiklarinda yuklenir (bilesenin ana chunk'ini sisirmez).
const FaturaTasarimModal = defineAsyncComponent(() => import('../components/FaturaTasarimModal.vue'))
const PasswordChangeModal = defineAsyncComponent(() => import('../components/PasswordChangeModal.vue'))

// Bolum alt bilesenleri de yalnizca ilgili bolum acildiginda yuklenir; ayarlar
// rotasinin ana chunk'i kucuk kalir. Yukleme sirasinda ince iskelet, chunk
// hatasinda sessiz yedek metin gosterilir.
const AyarlarAsyncYukleniyor = {
  name: 'AyarlarAsyncYukleniyor',
  render() {
    return h('div', { class: 'ayar-async-yukleniyor', 'aria-hidden': 'true' }, [
      h('span', { class: 'ayar-async-satir' }),
      h('span', { class: 'ayar-async-satir ayar-async-satir--kisa' })
    ])
  }
}
const AyarlarAsyncHata = {
  name: 'AyarlarAsyncHata',
  setup() {
    const { t } = useI18n()
    return () =>
      h('div', { class: 'ayar-async-hata', role: 'status' }, t('hesapAyarlari.bolumYuklenemedi'))
  }
}
const asyncAyarBileseni = (yukleyici) =>
  defineAsyncComponent({
    loader: yukleyici,
    loadingComponent: AyarlarAsyncYukleniyor,
    errorComponent: AyarlarAsyncHata,
    delay: 0,
    timeout: 15000,
    onError(_hata, _tekrar, basarisiz) {
      basarisiz()
    }
  })
const FisYazdirmaAyarlari = asyncAyarBileseni(() => import('../components/FisYazdirmaAyarlari.vue'))
const PasskeyYonetimi = asyncAyarBileseni(() => import('../components/PasskeyYonetimi.vue'))
const IpWhitelistAyarlari = asyncAyarBileseni(() => import('../components/anomali/IpWhitelistAyarlari.vue'))

const { t, locale } = useI18n()
const { aktifDil, dilDegistir } = useLocale()
const router = useRouter()
const route = useRoute()
const authStore = useAuthStore()
// Kanonik rota /hesap-ayarlari kalir; bolum ?bolum=<anahtar> query'siyle
// URL'de tasinir (alt rota degil: SAHA/SOFOR path whitelist'i ve testler
// bozulmasin). Query yok/bos/bilinmeyen deger -> Genel Bakis.
const rotaAnahtari = () => {
  const ham = route?.query?.bolum
  const deger = Array.isArray(ham) ? ham[0] : ham
  return typeof deger === 'string' && AYAR_BOLUM_ANAHTARLARI.includes(deger) ? deger : null
}
const aktifAnahtar = ref(rotaAnahtari())
const genelBakis = computed(() => aktifAnahtar.value === null)

// Bolum erisimi config/ayarlar.js icindeki tek kaynaktan gelir.
const sirketAyarlariDuzenlenebilir = computed(() =>
  kullaniciSirketAyariDuzenleyebilir(authStore)
)
const bolumErisilebilir = (anahtar) => ayarBolumuErisilebilir(anahtar, authStore)
const bolumYetkisiz = computed(
  () => aktifAnahtar.value !== null && !bolumErisilebilir(aktifAnahtar.value)
)

// Aksiyonlar lazy computed: profilKaydet/tercihleriKaydet gibi const'lar
// setup sonunda tanimlandigi icin erken degerlendirmede TDZ olusmasin.
const bolumAksiyonlari = computed(() => ({
  profil: {
    labelKey: 'hesapAyarlari.profiliKaydet',
    ikon: 'pi pi-check',
    calistir: profilKaydet,
    yukleniyor: kaydediliyor,
    engelli: profilPasif
  },
  bildirimler: {
    labelKey: 'common.save',
    ikon: 'pi pi-save',
    calistir: tercihleriKaydet,
    yukleniyor: tercihKaydediliyor,
    engelli: bildirimPasif
  }
}))

const bolumler = computed(() =>
  AYAR_BOLUMLERI.map((bolum) => {
    const aksiyon = bolumAksiyonlari.value[bolum.key]
    return {
      ...bolum,
      label: t(bolum.labelKey),
      aciklama: t(bolum.aciklamaKey),
      ustNot: bolum.ustNotKey ? t(bolum.ustNotKey) : '',
      ...(aksiyon
        ? {
            aksiyon: {
              label: t(aksiyon.labelKey),
              ikon: aksiyon.ikon,
              calistir: aksiyon.calistir,
              yukleniyor: aksiyon.yukleniyor,
              engelli: aksiyon.engelli
            }
          }
        : {})
    }
  })
)
const gorunurBolumler = computed(() => bolumler.value.filter((b) => bolumErisilebilir(b.key)))
const aktifBolumBilgi = computed(
  () => bolumler.value.find((b) => b.key === aktifAnahtar.value) || bolumler.value[0]
)
const bolumAksiyonYukleniyor = computed(
  () => aktifBolumBilgi.value?.aksiyon?.yukleniyor?.value === true
)
const bolumAksiyonEngelli = computed(
  () => aktifBolumBilgi.value?.aksiyon?.engelli?.value === true
)
const faturaTasarimModalAcik = ref(false)

// Sol dikey gezinme: yalnizca kullanicinin erisebildigi bolumler gruplanir.
const navGruplari = computed(() =>
  [
    {
      baslik: t('hesapAyarlari.grupKisisel'),
      bolumler: gorunurBolumler.value.filter((b) => b.grup === 'kisisel')
    },
    {
      baslik: t('hesapAyarlari.grupSistem'),
      bolumler: gorunurBolumler.value.filter((b) => b.grup === 'sistem')
    }
  ].filter((grup) => grup.bolumler.length > 0)
)

// Yonetim baglantilari 4 alt grupta tek kaynaktan (config/ayarlar.js) gelir;
// bos gruplar elenir, her baglanti icin etiket/aciklama i18n'den cozulur.
const yonetimGruplariNav = computed(() =>
  yonetimGruplari(authStore).map((grup) => ({
    ...grup,
    baslik: t(grup.labelKey),
    baglantilar: grup.baglantilar.map((baglanti) => ({
      ...baglanti,
      etiket: t(baglanti.labelKey),
      aciklama: t(baglanti.aciklamaKey)
    }))
  }))
)
const yonetimNav = computed(() => yonetimGruplariNav.value.flatMap((grup) => grup.baglantilar))

// Bolum degisince icerik basina yumusak kaydir ve basligi odakla (klavye,
// ekran okuyucu ve mobil secici icin ortak davranis).
const icerikUst = ref(null)
const bolumBasligi = ref(null)
const ozetUst = ref(null)
const ozetBaslikEl = ref(null)
const durumMesaji = ref('')

const bolumOdakla = async () => {
  await nextTick()
  bolumBasligi.value?.focus?.({ preventScroll: true })
  const ust = icerikUst.value
  if (ust && typeof ust.scrollIntoView === 'function') {
    const azHareket =
      typeof window !== 'undefined' &&
      window.matchMedia?.('(prefers-reduced-motion: reduce)')?.matches
    ust.scrollIntoView({ behavior: azHareket ? 'auto' : 'smooth', block: 'start' })
  }
}

const ozetOdakla = async () => {
  await nextTick()
  ozetBaslikEl.value?.focus?.({ preventScroll: true })
  ozetUst.value?.scrollIntoView?.({ behavior: 'auto', block: 'start' })
}

// Bolum secimi URL'e yazilir; query degisimi asagidaki watcher'i tetikler.
// Kullanici gezinmesinde replace kullanilir: bolum degistirmek gecmisi
// kalabaliklastirmaz; geri tusu bir onceki sayfaya doner. Dis baglanti,
// yenileme ve /profil yonlendirmesi dogrudan query'yi tasir.
const urlBolumAyarla = (anahtar) => {
  const yeniQuery = { ...(route?.query || {}) }
  if (anahtar) yeniQuery.bolum = anahtar
  else delete yeniQuery.bolum
  if (router?.replace) {
    router.replace({ path: route?.path || '/hesap-ayarlari', query: yeniQuery })
    return
  }
  // Router kurulu degilse (izole bilesen testi) durumu yerelde uygula.
  const degisti = aktifAnahtar.value !== anahtar
  aktifAnahtar.value = anahtar
  if (!degisti) return
  if (anahtar) bolumOdakla()
  else ozetOdakla()
}

// Bolum secimi tek kapidan gecer: nav, mobil secici ve genel bakis kartlari
// ayni davranisi paylasir. Ayni bolum secilirse URL degismez; odak elle verilir.
const bolumSec = (anahtar) => {
  if (!AYAR_BOLUM_ANAHTARLARI.includes(anahtar)) return
  if (aktifAnahtar.value === anahtar) {
    bolumOdakla()
    return
  }
  urlBolumAyarla(anahtar)
}

const genelBakisaDon = () => {
  if (aktifAnahtar.value === null) {
    ozetOdakla()
    return
  }
  urlBolumAyarla(null)
}

// Mobil secici "Genel Bakış" + 8 bölümü tek listede sunar; genel bakış için
// 'genelBakis' sentinel değeri kullanılır.
const bolumSecim = computed({
  get: () => aktifAnahtar.value ?? 'genelBakis',
  set: (deger) => {
    if (deger === 'genelBakis') {
      genelBakisaDon()
      return
    }
    bolumSec(deger)
  }
})

const bolumSecenekleri = computed(() => {
  const secenekler = [{ label: t('hesapAyarlari.genelBakis'), value: 'genelBakis' }]
  if (bolumYetkisiz.value) {
    secenekler.push({
      label: aktifBolumBilgi.value.label,
      value: aktifAnahtar.value,
      disabled: true
    })
  }
  return secenekler.concat(
    gorunurBolumler.value.map((bolum) => ({ label: bolum.label, value: bolum.key }))
  )
})

// Sekme basligi mevcut rota desenini korur: "<Bolum> · RasPel ERP";
// Genel Bakis'ta "Ayarlar · RasPel ERP" (nav.hesapAyarlari). Router afterEach
// ayni rota query degisiminde title'i "Ayarlar" olarak yazar; bu yuzden
// guncelleme bir sonraki tick'te yapilir ve yalniz bu rota uzerindeyken
// uygulanir (sayfadan cikinca router meta basligi devralir).
const AYARLAR_SAYFA_YOLU = '/hesap-ayarlari'
const guncelleSekmeBasligi = () => {
  if (typeof document === 'undefined') return
  if (route?.path !== AYARLAR_SAYFA_YOLU) return
  const bolum = aktifAnahtar.value
    ? bolumler.value.find((b) => b.key === aktifAnahtar.value)
    : null
  const baslik = bolum?.label || t('nav.hesapAyarlari')
  document.title = `${baslik} · RasPel ERP`
}

// URL tek dogruluk kaynagidir: geri/ileri, yenileme, dis baglanti ve /profil
// yonlendirmesi UI'i buradan besler. Ilk yuklemede odak/scroll calismaz.
let rotaIlkUygulama = true
watch(
  [() => route?.query?.bolum, locale],
  async () => {
    const anahtar = rotaAnahtari()
    const ilk = rotaIlkUygulama
    rotaIlkUygulama = false
    const degisti = aktifAnahtar.value !== anahtar
    aktifAnahtar.value = anahtar
    if (!ilk && degisti) rotaVerileriniYukle(anahtar)
    await nextTick()
    guncelleSekmeBasligi()
    if (ilk || !degisti) return
    if (anahtar) await bolumOdakla()
    else await ozetOdakla()
  },
  { immediate: true }
)

// Sifre degistirme tek kaynaktan (PasswordChangeModal) yapilir.
const sifreModalAcik = ref(false)

// ---- Kurumsal marka (logo) ----
const { sirketLogosu, logoIcon, yukle: markaYukle, ayarla: markaAyarla } = useMarka()
const confirm = useConfirm()
const markaInput = ref(null)
const markaYukleniyor = ref(false)
const markaHata = ref('')
const markaLogoYukleniyor = ref(false)
const markaLogoHata = ref('')
const markaLogoYuklendi = ref(false)
const markaVar = computed(() => !!sirketLogosu.value)
const markaOnizleme = computed(() => sirketLogosu.value || logoIcon.value)

// Logo bilgisi store uzerinden tek kaynaktan okunur; yalnizca backend yetkisi
// olan roller icin ve bolum ilk acildiginda/hazir degilse yuklenir.
const markaLogoYukle = async (zorla = false) => {
  if (!sirketAyarlariDuzenlenebilir.value) return
  if (markaLogoYuklendi.value && !zorla) return
  if (markaLogoYukleniyor.value) return
  markaLogoYukleniyor.value = true
  markaLogoHata.value = ''
  try {
    await markaYukle({ hataFirlat: true })
    markaLogoYuklendi.value = true
  } catch (err) {
    markaLogoHata.value = err?.response?.data?.message || t('hesapAyarlari.logoYuklenemedi')
    markaLogoYuklendi.value = false
  } finally {
    markaLogoYukleniyor.value = false
  }
}

const markaSec = async (e) => {
  const file = e.target.files?.[0]
  if (!file) return
  markaHata.value = ''
  if (!file.type.startsWith('image/')) {
    markaHata.value = t('hesapAyarlari.logoGecersiz')
    return
  }
  if (file.size > 5 * 1024 * 1024) {
    markaHata.value = t('hesapAyarlari.logoBoyut')
    return
  }
  markaYukleniyor.value = true
  try {
    const url = await sirketLogosuDosyadanYukle(authStore.sirketId, file)
    markaAyarla(url)
    markaLogoYuklendi.value = true
    markaLogoHata.value = ''
    toastBildirim.basarili(t('hesapAyarlari.logoYuklendi'))
  } catch (err) {
    markaHata.value = err?.response?.data?.message || t('hesapAyarlari.logoYuklenemedi')
  } finally {
    markaYukleniyor.value = false
    if (markaInput.value) markaInput.value.value = ''
  }
}

const markaKaldir = () => {
  confirm.require({
    message: t('hesapAyarlari.logoKaldirOnay'),
    header: t('common.silmeOnayi'),
    icon: 'pi pi-exclamation-triangle',
    rejectProps: { label: t('common.vazgec'), severity: 'secondary', outlined: true, size: 'small' },
    acceptProps: { label: t('common.evetSil'), severity: 'danger', size: 'small' },
    accept: async () => {
      try {
        await sirketLogosuKaldir(authStore.sirketId)
        markaAyarla('')
        toastBildirim.basarili(t('hesapAyarlari.logoKaldirildi'))
      } catch {
        toastBildirim.hata(t('hesapAyarlari.logoKaldirilamadi'))
      }
    }
  })
}

const toast = useToast()
const toastBildirim = useToastBildirim()
const { isDark, mode, accentColor, applyMode, applyColor, initTheme } = useTheme()

// Renk secenekleri tek kaynak: useTheme.TEMA_PALETLERI (sirket paletleriyle ayni).
const temaPaletleri = computed(() =>
  TEMA_PALETLERI.map((palet) => ({ ...palet, name: t(palet.labelKey) }))
)

const sirketAyarlarinaGit = () => {
  router?.push('/sirketler')
}

const kullanici = computed(() => authStore?.kullanici)
const kaydediliyor = ref(false)

const profilForm = ref({ displayName: '', companyName: '', avatarUrl: '' })
// Profil kaydet butonu yalnizca form baslangic degerinden farkliyken aktiftir.
const profilBaseline = ref({ displayName: '', companyName: '', avatarUrl: '' })
const profilDirty = computed(() => {
  const a = profilForm.value
  const b = profilBaseline.value
  return (
    (a.displayName || '') !== (b.displayName || '') ||
    (a.companyName || '') !== (b.companyName || '') ||
    (a.avatarUrl || '') !== (b.avatarUrl || '')
  )
})
// Kaydet butonu kirli degilken pasiftir (disabled).
const profilPasif = computed(() => !profilDirty.value)
const profilAnlikKopya = () => ({
  displayName: profilForm.value.displayName || '',
  companyName: profilForm.value.companyName || '',
  avatarUrl: profilForm.value.avatarUrl || ''
})

// ---- Genel Bakış özeti ----
// Kartlar yalnızca okur; düzenleme ilgili bölüme yönlendirir.
const avatarGorunen = computed(() => kullanici.value?.avatarUrl || '')
const gorunenAd = computed(() => kullanici.value?.displayName || kullanici.value?.username || '')
const basHarfler = computed(() => {
  const ad = gorunenAd.value.trim()
  if (!ad) return '?'
  const parcalar = ad.split(/\s+/).filter(Boolean)
  const harfler = parcalar[0][0] + (parcalar.length > 1 ? parcalar[parcalar.length - 1][0] : '')
  return harfler.toLocaleUpperCase('tr-TR')
})
const rolEtiketi = computed(() => {
  const rol = kullanici.value?.role
  if (rol === 'ADMIN') return t('hesapAyarlari.rolAdmin')
  if (rol === 'DRIVER') return t('hesapAyarlari.rolSofor')
  if (rol === 'USER') return t('hesapAyarlari.rolKullanici')
  return rol || t('hesapAyarlari.rolDiger')
})
const sirketAdi = computed(
  () => authStore.sirketAdi || authStore.companyName || kullanici.value?.companyName || ''
)
// ---- Genel Bakış kart içerikleri ----
const OZET_DEGER_YOK = '—'
const epostaMetni = computed(() => kullanici.value?.email || OZET_DEGER_YOK)
const sirketMetni = computed(() => sirketAdi.value || OZET_DEGER_YOK)
const olusturmaTarihiMetni = computed(() => {
  const ham = kullanici.value?.olusturmaTarihi
  if (!ham) return OZET_DEGER_YOK
  return formatDate(ham, '') || OZET_DEGER_YOK
})
const { izinli: masaustuIzinli } = useMasaustuBildirim()
const bildirimAcikSayisi = computed(
  () => bildirimTipleri.value.filter((tip) => tip.secili).length
)
const bildirimSayaci = computed(() =>
  t('hesapAyarlari.bildirimSayisi', {
    acik: bildirimAcikSayisi.value,
    toplam: bildirimTipleri.value.length
  })
)
const masaustuDurumEtiketi = computed(() =>
  masaustuIzinli.value ? t('hesapAyarlari.durumAcik') : t('hesapAyarlari.durumKapali')
)
const aiSaglayiciEtiketi = computed(() => {
  const saglayici = aiSaglayicilar.find((s) => s.value === aiForm.value.provider)
  return saglayici?.name || aiForm.value.provider || OZET_DEGER_YOK
})
const aiModelEtiketi = computed(() => {
  const modeller = aiModeller[aiForm.value.provider] || []
  const model = modeller.find((m) => m.value === aiForm.value.model)
  return model?.name || aiForm.value.model || OZET_DEGER_YOK
})
// Fiş yazdırma özeti: FisYazdirmaAyarlari bileşeninin localStorage önbelleğinden
// okunur (varsayılan 80 mm, fiyatlı); Genel Bakış her açıldığında tazelenir.
const fisGenislikOzet = ref('80')
const fisFiyatliOzet = ref(true)
const fisOzetiOku = () => {
  try {
    fisGenislikOzet.value = localStorage.getItem('raspel_fis_genislik') === '58' ? '58' : '80'
    fisFiyatliOzet.value = localStorage.getItem('raspel_fis_fiyatli') !== 'false'
  } catch {
    /* depolama kapalı olabilir */
  }
}
const fisOzeti = computed(() =>
  t('hesapAyarlari.fisOzeti', {
    genislik: fisGenislikOzet.value,
    fiyat: fisFiyatliOzet.value ? t('hesapAyarlari.fiyatli') : t('hesapAyarlari.fiyatsiz')
  })
)
const temaEtiketi = computed(() => {
  if (mode.value === 'system') return t('hesapAyarlari.sistem')
  return isDark.value ? t('hesapAyarlari.koyu') : t('hesapAyarlari.acik')
})
// Avatar yukleme: URL elle girisi yerine dosya yukleme (onizlemeli).
const avatarInput = ref(null)
const avatarYukleniyor = ref(false)
const avatarSec = async (e) => {
  const file = e.target.files?.[0]
  if (!file) return
  avatarYukleniyor.value = true
  try {
    const r = await uploadAPI.foto(file)
    const url = r.data?.url || ''
    if (url) profilForm.value.avatarUrl = url
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('hesapAyarlari.avatarYuklenemedi'))
  } finally {
    avatarYukleniyor.value = false
    if (avatarInput.value) avatarInput.value.value = ''
  }
}

const twoFactorDurum = ref('KAPALI') // ACIK / KAPALI / KURULUM
const kurulumData = ref(null)
const qrGorselUrl = ref('')
const dogrulamaKodu = ref('')
const kapatmaKodu = ref('')

// AI Yapılandırma State
const aiSaglayicilar = [
  { name: 'OpenAI (ChatGPT)', value: 'OPENAI' },
  { name: 'Google Gemini', value: 'GOOGLE' },
  { name: 'Anthropic Claude', value: 'ANTHROPIC' }
]

const aiModeller = {
  OPENAI: [
    { name: t('hesapAyarlari.modelGpt4o'), value: 'gpt-4o' },
    { name: t('hesapAyarlari.modelGpt4oMini'), value: 'gpt-4o-mini' },
    { name: t('hesapAyarlari.modelGpt4Turbo'), value: 'gpt-4-turbo' }
  ],
  GOOGLE: [
    { name: t('hesapAyarlari.modelGemini35FlashLite'), value: 'gemini-3.5-flash-lite' },
    { name: t('hesapAyarlari.modelGemini31FlashLite'), value: 'gemini-3.1-flash-lite' },
    { name: t('hesapAyarlari.modelGemini3FlashPreview'), value: 'gemini-3-flash-preview' }
  ],
  ANTHROPIC: [
    { name: t('hesapAyarlari.modelClaudeSonnet'), value: 'claude-3-5-sonnet-20241022' },
    { name: t('hesapAyarlari.modelClaudeHaiku'), value: 'claude-3-5-haiku-20241022' },
    { name: t('hesapAyarlari.modelClaudeOpus'), value: 'claude-3-opus-20240229' }
  ]
}

const aiForm = ref({ provider: 'OPENAI', apiKey: '', model: 'gpt-4o' })
const aiDurum = ref('YAPILANDIRILMADI') // AKTIF / YAPILANDIRILMADI
const aiMevcutMaskeliKey = ref('')
const aiKeyGoster = ref(false)
const aiYukleniyor = ref(false)
const aiHata = ref('')
const aiYuklendi = ref(false)

// API Token state
const tokenlar = ref([])
const yeniToken = ref('')
const tokenYukleniyor = ref(false)
const tokenHata = ref('')
const tokenYuklendi = ref(false)

const tokenlariYukle = async () => {
  if (tokenYukleniyor.value) return
  tokenYukleniyor.value = true
  tokenHata.value = ''
  try {
    const r = await apiTokenAPI.listele()
    tokenlar.value = Array.isArray(r.data) ? r.data : []
    tokenYuklendi.value = true
  } catch (err) {
    tokenHata.value = err?.response?.data?.message || t('hesapAyarlari.tokenlarYuklenemedi')
    tokenYuklendi.value = false
  } finally {
    tokenYukleniyor.value = false
  }
}

const tokenOlustur = async () => {
  try {
    const r = await apiTokenAPI.olustur('API Token')
    yeniToken.value = r.data?.token || ''
    tokenlariYukle()
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('hesapAyarlari.tokenOlusturulamadi'))
  }
}

const tokeniSil = async (token) => {
  try {
    await apiTokenAPI.sil(token.id)
    tokenlar.value = tokenlar.value.filter((x) => x.id !== token.id)
    toast.add({ severity: 'success', summary: t('hesapAyarlari.tokenSilindi'), detail: t('hesapAyarlari.tokenSilindi'), life: 3000 })
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('hesapAyarlari.tokenSilinemedi'))
  }
}

// API tokeni geri alinamaz; yeniden olusturulmasi gerekir. Onay istenir.
const tokenSil = (token) => {
  confirm.require({
    message: t('hesapAyarlari.tokenSilOnayMesaj', { ad: token.ad || token.aciklama || `#${token.id}` }),
    header: t('common.silmeOnayi'),
    icon: 'pi pi-exclamation-triangle',
    rejectProps: { label: t('common.vazgec'), severity: 'secondary', outlined: true, size: 'small' },
    acceptProps: { label: t('common.evetSil'), severity: 'danger', size: 'small' },
    accept: () => tokeniSil(token),
    reject: () => {}
  })
}
const aiKaydediliyor = ref(false)
const aiTestEdiliyor = ref(false)
/** Son baglanti testinin kalici sonucu: { basarili, mesaj, zaman }. */
const aiTestSonucu = ref(null)
const aiTestSaati = () => {
  try {
    return new Date().toLocaleTimeString(locale.value || 'tr-TR', {
      hour: '2-digit',
      minute: '2-digit'
    })
  } catch {
    return ''
  }
}

const aktifModelListesi = computed(() => {
  return aiModeller[aiForm.value.provider] || aiModeller.OPENAI
})

/** Saglayiciya gore API anahtari ipucu metni. */
const AI_KEY_PLACEHOLDER_ANAHTARLARI = {
  OPENAI: 'hesapAyarlari.apiKeyPlaceholderOpenai',
  GOOGLE: 'hesapAyarlari.apiKeyPlaceholderGemini',
  ANTHROPIC: 'hesapAyarlari.apiKeyPlaceholderAnthropic'
}
const aiKeyPlaceholder = computed(() => {
  const anahtar = AI_KEY_PLACEHOLDER_ANAHTARLARI[aiForm.value.provider]
  return anahtar ? t(anahtar) : t('hesapAyarlari.apiKeyPlaceholder')
})

/** Saglayiciya gore API anahtarinin alinacagi resmi sayfa. */
const AI_API_KEY_YARDIM_URL = {
  OPENAI: 'https://platform.openai.com/api-keys',
  GOOGLE: 'https://aistudio.google.com/app/apikey',
  ANTHROPIC: 'https://console.anthropic.com/settings/keys'
}
const aiApiKeyYardimUrl = computed(() => AI_API_KEY_YARDIM_URL[aiForm.value.provider] || '')

const onProviderChange = () => {
  const modeller = aktifModelListesi.value
  if (modeller && modeller.length > 0) {
    aiForm.value.model = modeller[0].value
  }
}

const aiConfigGetir = async () => {
  if (aiYukleniyor.value) return
  aiYukleniyor.value = true
  aiHata.value = ''
  aiTestSonucu.value = null
  try {
    const res = await aiConfigAPI.getConfig()
    if (res.data) {
      aiDurum.value = res.data.durum || 'YAPILANDIRILMADI'
      if (res.data.provider) aiForm.value.provider = res.data.provider
      // Eski/kayitli model guncel listede yoksa ilk gecerli modele dus (backend da eski Gemini modellerini esler).
      const modeller = aiModeller[aiForm.value.provider] || []
      if (res.data.model && modeller.some((m) => m.value === res.data.model)) {
        aiForm.value.model = res.data.model
      } else if (modeller.length > 0) {
        aiForm.value.model = modeller[0].value
      }
      aiMevcutMaskeliKey.value = res.data.apiKey || ''
    }
    aiYuklendi.value = true
  } catch (err) {
    aiHata.value = err?.response?.data?.message || t('hesapAyarlari.aiYuklenemedi')
    aiYuklendi.value = false
  } finally {
    aiYukleniyor.value = false
  }
}

const aiConfigKaydet = async () => {
  if (!aiForm.value.apiKey && !aiMevcutMaskeliKey.value) {
    toastBildirim.uyari(t('hesapAyarlari.gecerliApiAnahtari'))
    return
  }
  aiKaydediliyor.value = true
  durumMesaji.value = ''
  aiTestSonucu.value = null
  try {
    const payload = {
      provider: aiForm.value.provider,
      apiKey: aiForm.value.apiKey || undefined,
      model: aiForm.value.model,
      aktif: true
    }
    const res = await aiConfigAPI.saveConfig(payload)
    if (res.data) {
      aiDurum.value = res.data.durum || 'AKTIF'
      aiMevcutMaskeliKey.value = res.data.apiKey || ''
      aiForm.value.apiKey = ''
    }
    toastBildirim.basarili(t('hesapAyarlari.aiAyarlariKaydedildi'))
    durumMesaji.value = t('hesapAyarlari.degisikliklerKaydedildi')
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('hesapAyarlari.ayarlarKaydedilemedi'))
  } finally {
    aiKaydediliyor.value = false
  }
}

const aiBaglantiTestEt = async () => {
  aiTestEdiliyor.value = true
  try {
    const res = await aiConfigAPI.testConnection()
    // Backend { success: boolean, message } dondurur (status degil).
    const basarili = res.data && (res.data.success === true || res.data.status === 'SUCCESS')
    const mesaj = res.data?.message || (basarili
      ? t('hesapAyarlari.aiBaglantiDogrulandi')
      : t('hesapAyarlari.baglantiKurulamadi'))
    aiTestSonucu.value = { basarili: Boolean(basarili), mesaj, zaman: aiTestSaati() }
    if (basarili) {
      toast.add({
        severity: 'success',
        summary: t('hesapAyarlari.baglantiBasarili'),
        detail: mesaj,
        life: 3000
      })
    } else {
      toast.add({
        severity: 'warn',
        summary: t('hesapAyarlari.baglantiUyarisi'),
        detail: mesaj,
        life: 4000
      })
    }
  } catch (err) {
    const mesaj = err?.response?.data?.message || t('hesapAyarlari.apiAnahtariDogrulanamadi')
    aiTestSonucu.value = { basarili: false, mesaj, zaman: aiTestSaati() }
    toastBildirim.hata(mesaj)
  } finally {
    aiTestEdiliyor.value = false
  }
}

const aiYapilandirmasiniSil = async () => {
  aiKaydediliyor.value = true
  aiTestSonucu.value = null
  try {
    await aiConfigAPI.deleteConfig()
    aiDurum.value = 'YAPILANDIRILMADI'
    aiMevcutMaskeliKey.value = ''
    aiForm.value = { provider: 'OPENAI', apiKey: '', model: 'gpt-4o' }
    toastBildirim.basarili(t('hesapAyarlari.aiYapilandirmasiKaldirildi'))
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('hesapAyarlari.yapilandirmaSilinemedi'))
  } finally {
    aiKaydediliyor.value = false
  }
}

// AI API anahtari ve saglayici ayari silinir; yeniden girilmesi gerekir.
const aiConfigSil = () => {
  confirm.require({
    message: t('hesapAyarlari.aiYapilandirmaSilOnayMesaj'),
    header: t('common.silmeOnayi'),
    icon: 'pi pi-exclamation-triangle',
    rejectProps: { label: t('common.vazgec'), severity: 'secondary', outlined: true, size: 'small' },
    acceptProps: { label: t('common.evetSil'), severity: 'danger', size: 'small' },
    accept: () => aiYapilandirmasiniSil(),
    reject: () => {}
  })
}

// Bolum bazli tembel yukleme: yalnizca ilgili bolum ilk kez acildiginda ve
// kullanicinin yetkisi olan uclara istek atilir. Basarili yuklemeden sonra
// tekrar acilista istek tekrarlanmaz; hata olursa bolum/retry yeniden dener.
// Genel Bakis: admin icin AI entegrasyon durumu on yuklenir; kart ilk
// acilista "durumu gormek icin bolumu acin" yerine gercek durumu gosterir.
const ozetVerileriniYukle = () => {
  fisOzetiOku()
  // Bildirim kartı tüm rollerde görünür; tercihler paylaşılan durumdan okunur.
  if (!tercihYuklendi.value && !tercihYukleniyor.value) bildirimTercihleriniYukle()
  if (!authStore.isAdmin) return
  if (!aiYuklendi.value && !aiYukleniyor.value) aiConfigGetir()
}

const bolumVerileriniYukle = (anahtar) => {
  if (!anahtar || !bolumErisilebilir(anahtar)) return
  if (anahtar === 'guvenlik' && !oturumYuklendi.value && !oturumYukleniyor.value) {
    oturumlariYukle()
  } else if (anahtar === 'bildirimler' && !tercihYuklendi.value && !tercihYukleniyor.value) {
    bildirimTercihleriniYukle()
  } else if (anahtar === 'entegrasyonlar' && authStore.isAdmin === true) {
    if (!aiYuklendi.value && !aiYukleniyor.value) aiConfigGetir()
    if (!tokenYuklendi.value && !tokenYukleniyor.value) tokenlariYukle()
  }
}

// Bolum yoksa (Genel Bakis) yalniz ozet kartlarinin ihtiyac duydugu veri yuklenir.
const rotaVerileriniYukle = (anahtar) => {
  if (!anahtar) {
    ozetVerileriniYukle()
    return
  }
  bolumVerileriniYukle(anahtar)
}

onMounted(async () => {
  initTheme()
  if (sirketAyarlariDuzenlenebilir.value) markaLogoYukle()
  const k = authStore?.kullanici
  if (k) {
    profilForm.value = {
      displayName: k.displayName || '',
      companyName: k.companyName || '',
      avatarUrl: k.avatarUrl || ''
    }
  }
  profilBaseline.value = profilAnlikKopya()
  rotaVerileriniYukle(aktifAnahtar.value)
  try {
    const r = await kullaniciAPI.ben()
    const ben = r.data
    twoFactorDurum.value = ben.twoFactorEnabled ? 'ACIK' : 'KAPALI'
  } catch {
    /* empty */
  }
})

const aktifOturumlar = ref([])
const oturumYukleniyor = ref(false)
const oturumHata = ref('')
const oturumYuklendi = ref(false)

const oturumlariYukle = async () => {
  if (oturumYukleniyor.value) return
  oturumYukleniyor.value = true
  oturumHata.value = ''
  try {
    const r = await kullaniciAPI.aktifOturumlar()
    aktifOturumlar.value = Array.isArray(r.data) ? r.data : []
    oturumYuklendi.value = true
  } catch (err) {
    oturumHata.value = err?.response?.data?.message || t('hesapAyarlari.oturumlarYuklenemedi')
    oturumYuklendi.value = false
  } finally {
    oturumYukleniyor.value = false
  }
}

const oturumSonlandir = async (oturum) => {
  try {
    await kullaniciAPI.oturumIptal(oturum.jti)
    toastBildirim.basarili(t('hesapAyarlari.oturumSonlandirildi'))
    oturumlariYukle()
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('hesapAyarlari.oturumSonlandirilamadi'))
  }
}

// Bildirim tercihleri tek kaynak: Ayarlar (toplu kaydetme) ve BildirimZili
// (anlik kaydetme) ayni composable'in paylasilan reaktif durumunu kullanir.
const {
  tipler: bildirimTipleri,
  yukleniyor: tercihYukleniyor,
  yuklendi: tercihYuklendi,
  hata: tercihHata,
  kaydediliyor: tercihKaydediliyor,
  kayitHata: tercihKayitHata,
  dirty: bildirimDirty,
  pasif: bildirimPasif,
  yukle: bildirimTercihleriniYukle,
  kaydet: bildirimTercihleriniKaydet
} = useBildirimTercihleri()

// ---- Kaydedilmemis degisiklik korumasi ----
// Bolum ici gecisler (?bolum=...) veriyi korur ve uyari cikarmaz; koruma
// yalniz sayfadan cikista ve sekme kapanisinda devreye girer.
const kirliMi = computed(() => profilDirty.value || bildirimDirty.value)
const bolumKirli = (anahtar) => {
  if (anahtar === 'profil') return profilDirty.value
  if (anahtar === 'bildirimler') return bildirimDirty.value
  return false
}
const aktifBolumKirli = computed(() => bolumKirli(aktifAnahtar.value))

// Toplu kaydedilen bolumlerde basarili kayittan sonra gorunur "Kaydedildi"
// durumu; form yeniden kirlenince yerini "Kaydedilmemis degisiklikler" alir.
const kaydedilenBolum = ref(null)
const aktifBolumKaydedildi = computed(
  () => kaydedilenBolum.value === aktifAnahtar.value && !aktifBolumKirli.value
)

const sayfadanAyrilmaOnayi = () => {
  if (!kirliMi.value) return true
  if (typeof window === 'undefined' || typeof window.confirm !== 'function') return true
  return window.confirm(t('hesapAyarlari.sayfadanAyrilmaOnayi'))
}

// RouterView icinde standart bilesen guard'i; RouterView disinda mount edilen
// birim testlerinde ayni koruma router seviyesinde kaydedilir. Iki yol da
// sayfadan cikista ayni onayi sorar.
let rotaGuardKaldir = null
if (inject(matchedRouteKey, null)?.value) {
  onBeforeRouteLeave(() => sayfadanAyrilmaOnayi())
} else if (router?.beforeEach) {
  rotaGuardKaldir = router.beforeEach((to, from) => {
    if (to.path === from.path) return true
    return sayfadanAyrilmaOnayi()
  })
}

const beforeUnloadUyari = (olay) => {
  if (!kirliMi.value) return
  olay.preventDefault()
  olay.returnValue = ''
}
onMounted(() => {
  window.addEventListener('beforeunload', beforeUnloadUyari)
})
onBeforeUnmount(() => {
  window.removeEventListener('beforeunload', beforeUnloadUyari)
  if (typeof rotaGuardKaldir === 'function') rotaGuardKaldir()
})

const tercihleriYukle = () => bildirimTercihleriniYukle({ zorla: true })

const tercihleriKaydet = async () => {
  durumMesaji.value = ''
  const basarili = await bildirimTercihleriniKaydet()
  if (!basarili) {
    if (tercihKayitHata.value) toastBildirim.hata(tercihKayitHata.value)
    return
  }
  kaydedilenBolum.value = 'bildirimler'
  toastBildirim.basarili(t('hesapAyarlari.tercihlerGuncellendi'))
  durumMesaji.value = t('hesapAyarlari.degisikliklerKaydedildi')
}

const profilKaydet = async () => {
  if (!profilDirty.value || kaydediliyor.value) return
  kaydediliyor.value = true
  durumMesaji.value = ''
  try {
    await kullaniciAPI.beniGuncelle(profilForm.value)
    await authStore.kullaniciGuncelle()
    profilBaseline.value = profilAnlikKopya()
    kaydedilenBolum.value = 'profil'
    toastBildirim.basarili(t('hesapAyarlari.profilGuncellendi'))
    durumMesaji.value = t('hesapAyarlari.degisikliklerKaydedildi')
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('hesapAyarlari.profilGuncellenemedi'))
  } finally {
    kaydediliyor.value = false
  }
}

const kurulumBaslat = async () => {
  kaydediliyor.value = true
  try {
    const r = await kullaniciAPI.setup2fa()
    kurulumData.value = r.data
    twoFactorDurum.value = 'KURULUM'
    // otpauth URI'sini taranabilir QR PNG'ye cevir (authenticator icin).
    qrGorselUrl.value = ''
    if (r.data?.qrCodeUri) {
      try {
        const qr = await kullaniciAPI.twoFactorQr(r.data.qrCodeUri)
        qrGorselUrl.value = window.URL.createObjectURL(new Blob([qr.data], { type: 'image/png' }))
      } catch {
        qrGorselUrl.value = ''
      }
    }
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('hesapAyarlari.ikiFaKurulumBaslatilamadi'))
  }
  kaydediliyor.value = false
}

const ikiFakAktifEt = async () => {
  if (!dogrulamaKodu.value) {
    toastBildirim.uyari(t('hesapAyarlari.dogrulamaKoduGirin'))
    return
  }
  kaydediliyor.value = true
  try {
    await kullaniciAPI.enable2fa({ code: dogrulamaKodu.value })
    twoFactorDurum.value = 'ACIK'
    kurulumData.value = null
    qrGorselUrl.value = ''
    dogrulamaKodu.value = ''
    toastBildirim.basarili(t('hesapAyarlari.ikifaAktifEdildi'))
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('hesapAyarlari.kodGecersiz'))
  }
  kaydediliyor.value = false
}

const ikiFakapat = async () => {
  if (!kapatmaKodu.value) {
    toastBildirim.uyari(t('hesapAyarlari.dogrulamaKoduGirin'))
    return
  }
  kaydediliyor.value = true
  try {
    await kullaniciAPI.disable2fa({ code: kapatmaKodu.value })
    twoFactorDurum.value = 'KAPALI'
    kapatmaKodu.value = ''
    toastBildirim.basarili(t('hesapAyarlari.ikiFaKapatildi'))
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('hesapAyarlari.kodGecersiz'))
  }
  kaydediliyor.value = false
}

const kopyala = async (text) => {
  try {
    await navigator.clipboard.writeText(text)
    toast.add({ severity: 'success', summary: t('hesapAyarlari.kopyalandi'), detail: t('hesapAyarlari.gizliAnahtarKopyalandi'), life: 2000 })
  } catch {
    /* empty */
  }
}
</script>

<style scoped>
.hesap-ayarlari {
  /* Yapiskan bolum cubugunun tepe ofseti; mobilde sabit ust menu payi eklenir. */
  --hesap-yapiskan-ust: 0px;
  /* Ayar ekrani form agirlikli: genis ekranda mevcut alani kullanir, asiri
     genislikte okunabilirlik icin sinirlanir ve ortalanir. 1440px ve altinda
     max-width devreye girmez; mevcut gorunum korunur. */
  --ayarlar-maks: 1600px;
  /* Tek kartli bolumlerde (Profil, Gorunum, Bildirimler, Marka) okunabilir
     icerik genisligi; genis ekranda kart sonsuz uzayip dagilmaz. */
  --ayarlar-tek-maks: 1080px;
  /* Masaustu ince isaretci icin kompakt buton hedefi (44 - 8 = 36px). */
  --ayarlar-hedef-masaustu: calc(var(--dokunma-hedef) - var(--space-3));
  padding: 0;
  max-width: var(--ayarlar-maks);
  margin-inline: auto;
}
.ayarlar-duzen {
  display: grid;
  grid-template-columns: 248px minmax(0, 1fr);
  gap: var(--space-7);
  align-items: start;
}
.ayarlar-nav {
  display: flex;
  flex-direction: column;
  gap: calc(var(--space-1) / 2);
  padding: var(--space-2) var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
  position: sticky;
  top: var(--space-5);
  align-self: start;
  /* Nav kendi icinde kayar, sayfayi uzatmaz; yapiskan kalma alani korunur.
     Boylece uzun bolumlerde de bolum degistirmek icin yukari donmek gerekmez. */
  max-height: calc(100vh - var(--space-8));
  overflow-y: auto;
  overscroll-behavior: contain;
  scrollbar-width: thin;
}
.ayarlar-nav > * {
  flex-shrink: 0;
}
.ayarlar-nav-grup {
  padding: var(--space-3) var(--space-4) var(--space-1);
  font-size: var(--font-xs);
  font-weight: var(--weight-bold);
  letter-spacing: 0.6px;
  text-transform: uppercase;
  color: var(--text-muted);
}
.ayarlar-nav-alt-grup {
  padding: var(--space-2) var(--space-4) var(--space-1);
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
}
.ayarlar-nav-oge {
  display: flex;
  align-items: center;
  gap: var(--space-4);
  width: 100%;
  min-height: 44px;
  padding: var(--space-3) var(--space-4);
  border: none;
  border-radius: var(--radius-md);
  background: transparent;
  color: var(--text-secondary);
  font-size: var(--font-md);
  font-weight: var(--weight-medium);
  cursor: pointer;
  text-align: left;
  transition:
    background var(--dur-fast) ease,
    color var(--dur-fast) ease;
}
.ayarlar-nav-oge i {
  font-size: var(--font-lg);
  color: var(--text-muted);
  transition: color var(--dur-fast) ease;
}
.ayarlar-nav-oge-metin {
  flex: 1;
  min-width: 0;
  overflow-wrap: anywhere;
}
/* Kaydedilmemis degisiklik isareti: renk yaninda nokta, ekran okuyucu icin
   ayni nav ogesinde sr-only metin bulunur. */
.ayarlar-nav-kirli {
  width: var(--space-3);
  height: var(--space-3);
  border-radius: var(--radius-pill);
  background: var(--warning);
  box-shadow: 0 0 0 2px var(--warning-soft);
  flex-shrink: 0;
}
.ayarlar-nav-oge:hover {
  background: var(--accent-soft);
  color: var(--accent-text);
}
.ayarlar-nav-oge:hover i {
  color: var(--accent-text);
}
.ayarlar-nav-oge.aktif {
  background: var(--accent-soft);
  color: var(--accent-text);
  font-weight: var(--weight-bold);
}
.ayarlar-nav-oge.aktif i {
  color: var(--accent-text);
}
.ayarlar-nav-oge:focus-visible,
.ayarlar-nav-merkez:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
/* Yonetim/kesif baglantilari (ayri sayfalara router-link). */
.ayarlar-nav-baglanti {
  display: flex;
  align-items: flex-start;
  gap: var(--space-3);
  width: 100%;
  min-height: 44px;
  padding: var(--space-3) var(--space-4);
  border-radius: var(--radius-md);
  color: var(--text-secondary);
  text-decoration: none;
  font-size: var(--font-md);
  transition:
    background var(--dur-fast) ease,
    color var(--dur-fast) ease;
}
.ayarlar-nav-baglanti > i:first-child {
  margin-top: var(--space-1);
  font-size: var(--font-lg);
  color: var(--text-muted);
  flex-shrink: 0;
  transition: color var(--dur-fast) ease;
}
.ayarlar-nav-baglanti:hover {
  background: var(--accent-soft);
  color: var(--accent-text);
}
.ayarlar-nav-baglanti:hover > i {
  color: var(--accent-text);
}
.ayarlar-nav-baglanti:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.ayarlar-nav-baglanti-metin {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
  flex: 1;
  font-weight: var(--weight-medium);
}
.ayarlar-nav-baglanti-metin small {
  color: var(--text-muted);
  font-size: var(--font-xs);
  font-weight: 400;
  line-height: 1.35;
}
.ayarlar-nav-baglanti:hover .ayarlar-nav-baglanti-metin small {
  color: var(--text-secondary);
}
.ayarlar-nav-ok {
  margin-top: var(--space-1);
  font-size: var(--font-sm) !important;
  color: var(--text-muted);
  flex-shrink: 0;
}
.yonetim-mobil {
  display: none;
}
/* Genel Bakış girişi: bölümlerden önce, aynı ritim ve aktif stille. */
.ayarlar-nav-merkez {
  display: flex;
  align-items: center;
  gap: var(--space-4);
  width: 100%;
  min-height: 44px;
  margin-bottom: var(--space-2);
  padding: var(--space-3) var(--space-4);
  border: none;
  border-radius: var(--radius-md);
  background: transparent;
  color: var(--text-primary);
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  text-align: left;
  cursor: pointer;
  transition:
    background var(--dur-fast) ease,
    color var(--dur-fast) ease;
}
.ayarlar-nav-merkez i {
  font-size: var(--font-lg);
  color: var(--text-muted);
  transition: color var(--dur-fast) ease;
}
.ayarlar-nav-merkez:hover,
.ayarlar-nav-merkez.aktif {
  background: var(--accent-soft);
  color: var(--accent-text);
}
.ayarlar-nav-merkez:hover i,
.ayarlar-nav-merkez.aktif i {
  color: var(--accent-text);
}
.ayarlar-nav-merkez.aktif {
  font-weight: var(--weight-bold);
}
/* Masaustu yogunlugu: yonetim linkleri tek satir (aciklama title'da ve mobil
   listede kalir), satir yuksekligi kisalir; nav 900px viewport'a sigar. */
@media (min-width: 1200px) {
  .ayarlar-nav-merkez {
    min-height: 32px;
    margin-bottom: var(--space-1);
    padding: var(--space-1) var(--space-4);
  }
  .ayarlar-nav-grup {
    padding: var(--space-2) var(--space-4) var(--space-1);
  }
  .ayarlar-nav-alt-grup {
    padding: var(--space-2) var(--space-4) 0;
    line-height: 1.2;
  }
  .ayarlar-nav-oge {
    min-height: 32px;
    padding: var(--space-1) var(--space-4);
  }
  .ayarlar-nav-baglanti {
    min-height: 28px;
    align-items: center;
    padding: var(--space-1) var(--space-4);
  }
  .ayarlar-nav-baglanti > i:first-child,
  .ayarlar-nav-ok {
    margin-top: 0;
  }
  .ayarlar-nav-baglanti-metin {
    gap: 0;
  }
  .ayarlar-nav-baglanti-metin small {
    display: none;
  }
}
/* Birincil buton metni artik useTheme'in olctugu --accent-contrast token'ini
   kullanir; burada sabit renk zorlamaya gerek yok. */
.hesap-ayarlari :deep(.p-button:not(.p-button-outlined):not(.p-button-text):not(.p-button-secondary):not(.p-button-danger):not(.p-button-success):not(.p-button-info):not(.p-button-warning):not(.p-button-contrast) .p-button-label) {
  color: var(--accent-contrast);
}
.ayar-icerik {
  min-width: 0;
}
.bolum-secici {
  display: none;
}
.bolum-secici-etiket {
  font-size: var(--font-sm);
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
}
.bolum-secici-input {
  width: 100%;
  min-height: 44px;
  padding: var(--space-2) var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
  color: var(--text-primary);
  font-family: inherit;
  font-size: var(--font-md);
}
.bolum-secici-input:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
/* Yapiskan bolum basligi + aksiyon cubugu. */
.bolum-ust {
  position: sticky;
  top: var(--hesap-yapiskan-ust);
  z-index: 2;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-4);
  flex-wrap: wrap;
  margin-bottom: var(--space-4);
  padding: var(--space-3) 0;
  background: var(--bg-primary);
  border-bottom: 1px solid var(--border);
  scroll-margin-top: calc(var(--hesap-yapiskan-ust) + var(--space-4));
}
.bolum-ust-metin {
  flex: 1 1 260px;
  min-width: 0;
}
/* Baslik programatik olarak odaklanir (tabindex="-1"); odak halkasi
   satirin tamamina degil yalniz baslik icerigine yayilir. */
.bolum-baslik {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  width: fit-content;
  max-width: 100%;
  margin: 0;
  border-radius: var(--radius-sm);
  font-size: var(--font-xl);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  line-height: 1.3;
}
.bolum-baslik:focus {
  outline: none;
}
.bolum-baslik:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: var(--space-1);
}
.bolum-baslik i {
  color: var(--accent-text);
}
.bolum-aciklama {
  margin: var(--space-1) 0 0;
  max-width: 68ch;
  color: var(--text-secondary);
  font-size: var(--font-md);
  line-height: 1.5;
}
.bolum-ust-sag {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: var(--space-3);
  flex-wrap: wrap;
  min-width: 0;
  margin-left: auto;
}
.bolum-ust-durum {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  color: var(--warning-text);
  font-size: var(--font-sm);
  font-weight: var(--weight-semibold);
}
.bolum-ust-durum::before {
  content: '';
  width: var(--space-2);
  height: var(--space-2);
  border-radius: var(--radius-pill);
  background: var(--warning);
  flex-shrink: 0;
}
.bolum-ust-durum--basarili {
  color: var(--success-text);
}
.bolum-ust-durum--basarili::before {
  background: var(--success);
}
.bolum-ust-not {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  color: var(--text-muted);
  font-size: var(--font-sm);
}
/* Erisim yetkisi olmayan bolume dogrudan gelindiginde cikmaz sokak yerine
   kisa bilgi + Genel Bakis'a donus sunulur. */
.erisim-kutu {
  display: flex;
  flex-direction: column;
  gap: var(--space-5);
  padding: var(--space-6);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-card);
}
.erisim-aksiyon {
  display: flex;
  justify-content: flex-start;
}
.ayar-hata {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: var(--space-3);
  padding: var(--space-4);
  border: 1px solid var(--danger-border);
  border-radius: var(--radius-md);
  background: var(--danger-soft);
  color: var(--danger-on-soft);
  font-size: var(--font-md);
}
.ayar-hata i {
  color: var(--danger-text);
}
.marka-bos-not {
  margin: 0;
  color: var(--text-muted);
  font-size: var(--font-md);
}
.marka-sirket-yonlendirme {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: var(--space-2);
  margin-bottom: var(--space-3);
  color: var(--text-secondary);
  font-size: var(--font-md);
}
/* Tum bolumlerde ortak kart duzeni: tek kartli bolumler tek sutun ve
   okunabilir genislikte kalir; gercekten ikili bolumler (Guvenlik,
   Entegrasyonlar, Yazdirma) masaustunde sabit 2 sutundur, 900px ve altinda
   tek sutuna iner. Icerik grid'leri seffaf (display:contents) kalir. */
.sekme-icerik {
  display: grid;
  grid-template-columns: minmax(0, 1fr);
  gap: var(--space-4);
  align-items: start;
  max-width: var(--ayarlar-tek-maks);
}
.sekme-icerik--ikili {
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-5);
  align-items: stretch;
  max-width: none;
}
.ayarlar-grid {
  display: contents;
}
/* Ikili bolumde tek kalan son kart (or. admin olmayan kullanicida IP
   karti gizlenince ucuncu kart) satiri tek basina doldurur; sagda bosluk kalmaz. */
.sekme-icerik--ikili .ayarlar-grid > .ayar-kart:last-child:nth-child(odd) {
  grid-column: 1 / -1;
}
/* Ayni satirdaki kartlar esit yukseklikte; govde esner, footer alta yaslanir. */
.ayar-kart {
  display: flex;
  flex-direction: column;
  min-width: 0;
  height: 100%;
}
.ayar-kart :deep(.p-card-body) {
  display: flex;
  flex-direction: column;
  flex: 1;
  min-height: 0;
}
.ayar-kart :deep(.p-card-content) {
  padding-top: var(--space-3);
  flex: 1;
  min-width: 0;
}
.ayar-kart :deep(.p-card-title) {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  font-size: var(--font-lg);
}
.ayar-kart :deep(.p-card-title i) {
  margin-right: var(--space-2);
  color: var(--accent-text);
}
.ayar-kart :deep(.p-card-footer) {
  margin-top: auto;
  padding: var(--space-4) 0 0;
  border-top: 1px solid var(--border);
}
/* Guvenlik kartlarindaki tablolar IP listesiyle ayni sade dili paylasir:
   seffaf baslik zemini, hairline alt cizgiler, muted baslik metni. app.css
   `@layer(app)` icinde `!important` kullandigi icin ayni katmanda ezilir. */
@layer app {
.oturum-tablo.p-datatable :deep(.p-datatable-thead > tr > th),
.oturum-tablo.p-datatable :deep(.p-datatable-header-cell) {
  background: transparent !important;
  padding: var(--space-3) var(--space-4) !important;
  border: none !important;
  border-bottom: 1px solid var(--border) !important;
  color: var(--text-muted) !important;
  font-size: var(--font-sm) !important;
  font-weight: var(--weight-semibold) !important;
  letter-spacing: normal !important;
  text-transform: none !important;
  text-align: left;
}
.oturum-tablo.p-datatable :deep(.p-datatable-tbody > tr > td) {
  padding: var(--space-3) var(--space-4) !important;
  border: none !important;
  border-bottom: 1px solid var(--border) !important;
  background: transparent !important;
  color: var(--text-secondary) !important;
  font-size: var(--font-md) !important;
}
.oturum-tablo.p-datatable :deep(.p-datatable-tbody > tr:nth-child(even)) {
  background: transparent !important;
}
.oturum-tablo.p-datatable :deep(.p-datatable-tbody > tr:last-child > td) {
  border-bottom: none !important;
}
.oturum-tablo.p-datatable :deep(.p-datatable-tbody > tr > td:has(> .tablo-bos)),
.oturum-tablo.p-datatable :deep(.p-datatable-empty-message > td) {
  padding: 0 !important;
  border-bottom: none !important;
}
}
.tablo-bos {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: var(--space-2);
  padding: var(--space-6) var(--space-4);
  color: var(--text-muted);
  font-size: var(--font-md);
  text-align: center;
}
.tablo-bos i {
  font-size: var(--font-xl);
  opacity: 0.65;
}
/* Tembel yuklenen alt bilesenler icin ince iskelet ve sessiz hata kutusu. */
.hesap-ayarlari :deep(.ayar-async-yukleniyor) {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  padding: var(--space-6);
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
  min-width: 0;
}
.hesap-ayarlari :deep(.ayar-async-satir) {
  display: block;
  height: var(--space-8);
  border-radius: var(--radius-md);
  background: var(--bg-muted);
}
.hesap-ayarlari :deep(.ayar-async-satir--kisa) {
  width: 60%;
}
.hesap-ayarlari :deep(.ayar-async-hata) {
  padding: var(--space-5) var(--space-6);
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
  color: var(--text-muted);
  font-size: var(--font-md);
  line-height: 1.5;
}
.baslik-satir {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: var(--space-4);
  width: 100%;
}
.baslik-satir > span {
  display: inline-flex;
  align-items: center;
  min-width: 0;
}
.baslik-satir > span i {
  margin-right: var(--space-3);
}
.baslik-ic {
  display: inline-flex;
  align-items: center;
}
.baslik-ic i {
  margin-right: var(--space-3);
}
.ai-baslik-ic i {
  color: var(--accent-text);
}
.iki-fa-ok {
  color: var(--success-text);
}
.iki-fa-kapat-alan {
  margin-top: var(--space-6);
}
.form-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(min(100%, 320px), 1fr));
  gap: var(--space-4) var(--space-5);
  align-items: start;
}
/* Kart aciklamasi ve genis icerikler iki sutunu birden kaplar. */
.form-grid > .kart-aciklama {
  grid-column: 1 / -1;
}
/* Profil formu her zaman iki sutun: tek sutunlu bolumde genis ekranda
   alanlar ucuncu bir bos sutuna kaymaz. */
.profil-form-grid {
  grid-template-columns: repeat(2, minmax(0, 1fr));
}
.kart-aksiyon {
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: var(--space-3);
}
/* Ayarlar alanindaki etkilesim hedefleri: masaustunde (pointer: fine)
   kompakt 36px, dokunmatikte 44px token korunur. Form alanlari 44px kalir. */
.hesap-ayarlari :deep(.p-button),
.hesap-ayarlari :deep(.p-button.p-button-icon-only),
.hesap-ayarlari :deep(.p-button.p-button-rounded) {
  min-width: var(--ayarlar-hedef-masaustu);
  min-height: var(--ayarlar-hedef-masaustu);
}
.hesap-ayarlari :deep(.p-inputtext) {
  min-height: var(--dokunma-hedef);
  font-size: var(--font-lg);
}
.hesap-ayarlari :deep(.p-togglebutton) {
  min-height: var(--dokunma-hedef);
}
.hesap-ayarlari :deep(.p-select),
.hesap-ayarlari :deep(.p-dropdown),
.hesap-ayarlari :deep(.p-inputnumber) {
  min-height: var(--dokunma-hedef) !important;
}
.hesap-ayarlari :deep(.p-toggleswitch) {
  display: inline-flex;
  align-items: center;
  min-height: var(--dokunma-hedef);
}
.hesap-ayarlari :deep(.p-toggleswitch .p-toggleswitch-slider) {
  height: calc(var(--space-8) + var(--space-1));
}
/* Dokunmatikte hedefler 44px'e doner; masaustu kompaktligi burada gecerli degildir. */
@media (pointer: coarse) {
  .hesap-ayarlari :deep(.p-button),
  .hesap-ayarlari :deep(.p-button.p-button-icon-only),
  .hesap-ayarlari :deep(.p-button.p-button-rounded) {
    min-width: var(--dokunma-hedef);
    min-height: var(--dokunma-hedef);
  }
}
.iki-fa-acik {
  padding: var(--space-5) var(--space-6);
  border: 1px solid var(--success-border);
  border-radius: var(--radius-md);
  background: var(--success-soft);
}
.qr-gorsel {
  display: flex;
  justify-content: center;
  margin: var(--space-4) 0;
}
.qr-gorsel img {
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  padding: var(--space-3);
  background: var(--bg-card);
}
.field {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  min-width: 0;
  max-width: 480px;
}
/* Profilde firma adi ve avatar gibi genis alanlar satiri tamamen kaplar;
   uzun URL ve yardim metni sikismaz. */
.field--tam {
  grid-column: 1 / -1;
}
.field label {
  font-size: var(--font-lg);
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
}
.w-full {
  width: 100%;
}
.kod-satir {
  display: flex;
  gap: var(--space-3);
  align-items: center;
  flex-wrap: wrap;
}
.iki-fa-acik .iki-fa-baslik {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  font-size: var(--font-lg);
}
.kart-aciklama {
  color: var(--text-secondary);
  margin: 0 0 var(--space-3);
  max-width: 68ch;
  font-size: var(--font-md);
  line-height: 1.5;
}
/* Guncelleme ve sistem islemleri Yonetim'deki tek Sistem Merkezi baglantisiyla
   yonetilir; Entegrasyonlar bolumunde ayri bir guncelleme koprusu tutulmaz. */
.ai-baslik-satir {
  display: flex;
  justify-content: space-between;
  align-items: center;
  width: 100%;
}
/* AI formu tek sutunda: model adlari (or. "Gemini 3.5 Flash Lite (Onerilen)")
   dar yarim sutunda kirpiliyordu; her alan tam genislik alir. */
.ai-form-grid {
  grid-template-columns: minmax(0, 1fr);
}
/* API anahtari + gorunurluk butonu tek satirda kalir; eski kapsayici
   butonu alt satira dusuruyordu. */
.ai-key-satir {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  width: 100%;
  min-width: 0;
}
.ai-key-satir :deep(.ai-key-input) {
  flex: 1 1 auto;
  min-width: 0;
  width: auto;
}
.ai-key-satir :deep(.p-button) {
  flex-shrink: 0;
  height: var(--ayarlar-hedef-masaustu);
  padding-block: 0;
}
.ai-model-alan,
.ai-api-key-alan {
  grid-column: 1 / -1;
  min-width: 0;
}
.ai-api-key-yardim {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  margin-top: var(--space-2);
  color: var(--accent-text);
  font-size: var(--font-md);
  font-weight: 600;
  text-decoration: underline;
  text-underline-offset: 2px;
}
.ai-api-key-yardim:hover {
  color: var(--accent-hover);
}
.ai-api-key-yardim:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
  border-radius: var(--radius-xs);
}
.ai-form-grid :deep(.p-dropdown),
.ai-form-grid :deep(.p-select) {
  width: 100%;
  min-width: 0;
}
.ai-form-grid :deep(.p-dropdown-label),
.ai-form-grid :deep(.p-select-label) {
  overflow: visible;
  text-overflow: clip;
  white-space: normal;
  line-height: 1.3;
}
.ai-kart-aksiyon {
  align-items: center;
}
.ai-kaldir-btn {
  margin-right: auto;
}
.ai-test-sonuc {
  display: flex;
  align-items: flex-start;
  gap: var(--space-3);
  margin-top: var(--space-4);
  padding: var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
  color: var(--text-primary);
}
.ai-test-sonuc > i {
  flex: 0 0 auto;
  margin-top: 2px;
}
.ai-test-sonuc--basarili {
  border-color: var(--success-border);
  background: var(--success-soft);
}
.ai-test-sonuc--basarili > i {
  color: var(--success-text);
}
.ai-test-sonuc--hata {
  border-color: var(--danger-border);
  background: var(--danger-soft);
}
.ai-test-sonuc--hata > i {
  color: var(--danger-text);
}
.ai-test-sonuc-metin {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  flex: 1 1 auto;
  min-width: 0;
}
.ai-test-sonuc-metin strong {
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
}
.ai-test-sonuc-metin span {
  color: var(--text-secondary);
  overflow-wrap: anywhere;
}
.ai-test-sonuc-saat {
  flex: 0 0 auto;
  font-size: var(--font-xs);
  font-variant-numeric: tabular-nums;
  color: var(--text-muted);
}
.secret-kutu {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  background: var(--bg-secondary);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  padding: var(--space-3) var(--space-5);
  margin: var(--space-3) 0;
}
.secret-kutu code {
  font-family: monospace;
  font-size: var(--font-lg);
  letter-spacing: 2px;
  flex: 1;
}
.otpauth-satir {
  color: var(--text-muted);
  word-break: break-all;
}
.tema-butonlari {
  display: flex;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.renk-secenekleri {
  display: flex;
  gap: var(--space-2);
  padding-top: var(--space-1);
  flex-wrap: wrap;
  align-items: center;
}
/* 44px dokunma hedefi; gorsel renk cemberi 32px, hedef ortasinda kalir. */
.renk-dot {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: var(--dokunma-hedef);
  height: var(--dokunma-hedef);
  padding: 0;
  border: none;
  border-radius: var(--radius-pill);
  background: transparent;
  cursor: pointer;
  transition: transform var(--dur-fast) var(--ease-standard);
}
.renk-dot::before {
  content: '';
  width: 32px;
  height: 32px;
  border-radius: var(--radius-pill);
  border: 2px solid transparent;
  background: var(--renk-dot);
}
.renk-dot:hover {
  transform: scale(1.08);
}
.renk-dot.aktif::before {
  border-color: var(--text-primary);
  box-shadow: 0 0 0 3px var(--accent-border);
}
.renk-dot:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.renk-ozel {
  position: relative;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: var(--dokunma-hedef);
  height: var(--dokunma-hedef);
  border-radius: var(--radius-pill);
  cursor: pointer;
  transition: transform var(--dur-fast) var(--ease-standard);
}
.renk-ozel::before {
  content: '';
  width: 32px;
  height: 32px;
  border-radius: var(--radius-pill);
  border: 2px solid var(--border);
  background: var(--renk-dot);
}
.renk-ozel:hover {
  transform: scale(1.08);
}
.renk-ozel:focus-within {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.renk-ozel input {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  margin: 0;
  padding: 0;
  border: none;
  opacity: 0;
  cursor: pointer;
  background: none;
}
.empty-state {
  text-align: center;
  padding: var(--space-8);
  color: var(--text-muted);
}
.field-ipucu {
  color: var(--text-muted);
  font-size: var(--font-md);
  line-height: 1.4;
}
/* Form kontrolleri: secim ve sayi girisleri de 14px tabanla hizalanir. */
.hesap-ayarlari :deep(.p-select-label),
.hesap-ayarlari :deep(.p-dropdown-label),
.hesap-ayarlari :deep(.p-inputnumber-input) {
  font-size: var(--font-lg);
}
.ai-api-key-alan small,
.hesap-ayarlari small.p-error {
  font-size: var(--font-md);
}
.profil-sirket-baglanti {
  align-self: flex-start;
  padding-left: 0;
}
.token-uyari {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  padding: var(--space-5);
  margin-bottom: var(--space-5);
  background: var(--accent-soft);
  border: 1px solid var(--accent);
  border-radius: var(--radius-sm);
  font-size: var(--font-md);
}
.token-deger {
  font-family: monospace;
  word-break: break-all;
  background: var(--bg-secondary);
  padding: var(--space-2) var(--space-3);
  border-radius: var(--radius-sm);
  font-size: var(--font-sm);
}
.token-liste {
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-primary);
  overflow: hidden;
}
/* Empty token list fills the remaining card height and centers the message. */
.token-kart :deep(.p-card-content) {
  display: flex;
  flex-direction: column;
}
.token-liste:has(> .token-bos:only-child) {
  display: flex;
  flex: 1;
  flex-direction: column;
  justify-content: center;
  border-color: transparent;
  background: transparent;
}
.sablon-ozellikler {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  margin: var(--space-4) 0 0;
  padding: 0;
  list-style: none;
  color: var(--text-secondary);
  font-size: var(--font-md);
  line-height: 1.45;
}
.sablon-ozellikler li {
  display: flex;
  align-items: flex-start;
  gap: var(--space-3);
}
.sablon-ozellikler i {
  margin-top: 2px;
  color: var(--accent-text);
  font-size: var(--font-sm);
  flex-shrink: 0;
}
.token-bos {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: var(--space-3);
  padding: var(--space-8) var(--space-6);
  color: var(--text-muted);
  font-size: var(--font-md);
}
.token-bos .pi {
  opacity: 0.6;
}
.token-satir {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: var(--space-4);
  flex-wrap: wrap;
  padding: var(--space-4) var(--space-6);
  border-bottom: 1px solid var(--border);
  transition: background var(--dur-fast) var(--ease-standard);
}
.token-satir:hover {
  background: var(--bg-secondary);
}
.token-satir:last-child {
  border-bottom: none;
}
.token-bilgi {
  min-width: 0;
}
.token-ad {
  font-weight: var(--weight-semibold);
  font-size: var(--font-md);
  display: block;
}
.token-tarih {
  font-size: var(--font-sm);
  color: var(--text-muted);
}
.marka-onizleme {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 180px;
  max-width: 100%;
  height: 110px;
  padding: var(--space-4);
  border: 1px dashed var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-secondary);
}
/* Marka karti masaustunde iki sutun: solda onizleme, sagda bilgi + aksiyon. */
.marka-duzen {
  display: grid;
  grid-template-columns: 200px minmax(0, 1fr);
  gap: var(--space-8);
  align-items: start;
}
.marka-duzen--hata {
  grid-template-columns: minmax(0, 1fr);
}
.marka-bilgi {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  min-width: 0;
}
.marka-bilgi .kart-aciklama {
  margin-bottom: 0;
}
.marka-eylemler {
  justify-content: flex-start;
  margin-top: var(--space-2);
}
/* Profilde sifre degistirme tek satirlik serit kart. */
.sifre-serit {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-5);
  flex-wrap: wrap;
  padding: var(--space-5) var(--space-6);
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
  box-shadow: var(--elev-1);
}
.sifre-serit-metin {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
  flex: 1 1 260px;
}
.sifre-serit-baslik {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  margin: 0;
  font-size: var(--font-lg);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
}
.sifre-serit-baslik i {
  color: var(--accent-text);
}
.sifre-serit-aciklama {
  margin: 0;
  color: var(--text-secondary);
  font-size: var(--font-md);
  line-height: 1.5;
}
.marka-logo {
  max-width: 100%;
  max-height: 100%;
  object-fit: contain;
}
.gizli-input {
  display: none;
}
.avatar-satir {
  display: flex;
  align-items: center;
  gap: var(--space-5);
}
.avatar-onizleme,
.avatar-bos {
  width: 48px;
  height: 48px;
  border-radius: var(--radius-pill);
  object-fit: cover;
  flex-shrink: 0;
}
.avatar-bos {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  background: var(--accent-soft-strong);
  color: var(--accent-text);
  font-size: var(--font-2xl);
}
/* ---------- Genel Bakış ---------- */
.ozet {
  display: flex;
  flex-direction: column;
  gap: var(--space-6);
  min-width: 0;
}
.ozet-giris {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.ozet-baslik {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  margin: 0;
  font-size: var(--font-xl);
  font-weight: var(--weight-semibold);
  letter-spacing: -0.02em;
  color: var(--text-primary);
}
.ozet-baslik:focus {
  outline: none;
}
.ozet-baslik:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: var(--space-1);
  border-radius: var(--radius-sm);
}
.ozet-baslik i {
  color: var(--accent-text);
  font-size: var(--font-xl);
}
.ozet-aciklama {
  margin: 0;
  max-width: 68ch;
  color: var(--text-secondary);
  font-size: var(--font-md);
  line-height: 1.55;
}
/* Genel Bakis: Profil tam genislik kimlik seridi; kalan kartlar (Guvenlik,
   Gorunum, Bildirimler, Yazdirma/Entegrasyonlar, Marka) her genislikte
   dengeli iki sutunlu satirlar olusturur. */
.ozet-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-5);
  align-items: stretch;
}
.ozet-kart--profil {
  grid-column: 1 / -1;
}
@media (max-width: 640px) {
  .ozet-grid {
    grid-template-columns: minmax(0, 1fr);
  }
}
.ozet-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
  height: 100%;
  min-width: 0;
  padding: var(--space-5);
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
  box-shadow: var(--elev-1);
  transition: border-color var(--dur-base) var(--ease-out);
}
/* Profil kartı geniş ekranda yatay kimlik şeridi; kırılımda tekrar dikey. */
@media (min-width: 768px) {
  .ozet-kart--profil {
    display: grid;
    grid-template-columns: minmax(0, 1fr) auto;
    grid-template-areas:
      'ust eylem'
      'profil eylem'
      'meta eylem';
    align-items: center;
    column-gap: var(--space-6);
    row-gap: var(--space-3);
  }
  .ozet-kart--profil .ozet-kart-ust {
    grid-area: ust;
  }
  .ozet-kart--profil .ozet-profil {
    grid-area: profil;
  }
  .ozet-kart--profil .ozet-meta {
    grid-area: meta;
  }
  .ozet-kart--profil .ozet-aksiyonlar {
    grid-area: eylem;
    margin-top: 0;
    padding-top: 0;
  }
}
@media (hover: hover) and (pointer: fine) {
  .ozet-kart:hover {
    border-color: var(--accent-border);
  }
}
.ozet-kart-ust {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  min-width: 0;
}
.ozet-ikon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 30px;
  height: 30px;
  border-radius: var(--radius-md);
  background: var(--accent-soft);
  color: var(--accent-text);
  font-size: var(--font-lg);
  flex-shrink: 0;
}
.ozet-kart-baslik {
  margin: 0;
  font-size: var(--font-lg);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.ozet-profil {
  display: flex;
  align-items: center;
  gap: var(--space-4);
  min-width: 0;
}
.ozet-avatar {
  width: 48px;
  height: 48px;
  border-radius: var(--radius-pill);
  object-fit: cover;
  flex-shrink: 0;
}
.ozet-avatar--harf {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  background: var(--accent-soft-strong);
  color: var(--accent-text);
  font-size: var(--font-xl);
  font-weight: var(--weight-bold);
  letter-spacing: 0.02em;
}
.ozet-profil-metin {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
}
.ozet-ad {
  font-size: var(--font-lg);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.ozet-alt {
  font-size: var(--font-sm);
  color: var(--text-muted);
  overflow-wrap: anywhere;
}
.ozet-etiketler {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-2);
  margin-top: var(--space-1);
}
.ozet-durum {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-2);
}
.ozet-durum-etiket {
  font-size: var(--font-md);
  color: var(--text-secondary);
}
.ozet-not {
  margin: 0;
  font-size: var(--font-md);
  color: var(--text-muted);
}
.ozet-liste {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  margin: 0;
}
.ozet-liste-satir {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  min-width: 0;
}
.ozet-liste-satir dt {
  color: var(--text-secondary);
  font-size: var(--font-md);
}
.ozet-liste-satir dd {
  margin: 0;
  color: var(--text-primary);
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  text-align: right;
  overflow-wrap: anywhere;
}
/* Profil meta alani: genis seritte etiket/deger ciftleri yatay kolonlar
   halinde dizilir, dar ekranda alt alta yigar. */
.ozet-meta {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(160px, 1fr));
  gap: var(--space-4);
  padding-top: var(--space-4);
  border-top: 1px solid var(--border);
}
.ozet-meta .ozet-liste-satir {
  flex-direction: column;
  align-items: flex-start;
  gap: var(--space-1);
}
.ozet-meta .ozet-liste-satir dd {
  text-align: left;
}
.ozet-renk {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  font-variant-numeric: tabular-nums;
}
.ozet-renk-nokta {
  width: 14px;
  height: 14px;
  border-radius: var(--radius-pill);
  border: 1px solid var(--border);
  flex-shrink: 0;
}
.ozet-logo-kutu {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 64px;
  padding: var(--space-2);
  border: 1px dashed var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
}
.ozet-logo {
  max-width: 100%;
  max-height: 100%;
  object-fit: contain;
}
.ozet-aksiyonlar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-2);
  margin-top: auto;
  padding-top: var(--space-2);
}
/* 1199px altinda sol nav yerine secici kullanilir; kartlar her genislikte
   tek sutun baslar, yalniz --ikili bolumler icerik sigdiginda ikiye acilir. */
@media (max-width: 1199px) {
  .ayarlar-duzen {
    grid-template-columns: minmax(0, 1fr);
    gap: var(--space-6);
  }
  .ayarlar-nav {
    display: none;
  }
  .bolum-secici {
    display: flex;
    flex-direction: column;
    gap: var(--space-1);
    margin-bottom: var(--space-5);
  }
  /* Mobilde yonetim kisayollari ana icerigin (Genel Bakis / bolum) altina
     iner; ekrana ilk once secili bolumun karti gelir. */
  .ayar-icerik {
    display: flex;
    flex-direction: column;
    min-width: 0;
  }
  .yonetim-mobil {
    display: flex;
    flex-direction: column;
    order: 50;
    gap: var(--space-1);
    margin-top: var(--space-5);
    margin-bottom: 0;
    padding: var(--space-3);
    border: 1px solid var(--border);
    border-radius: var(--radius-lg);
    background: var(--bg-card);
  }
}
@media (max-width: 900px) {
  .hesap-ayarlari {
    /* Mobil sabit ust bar payi: marka min-hedef (44) + dikey dolgu (16)
       + alt kenarlik (1) = 61px. Yapiskan cubuk basligin altinda kalir. */
    --hesap-yapiskan-ust: calc(var(--dokunma-hedef) + var(--space-6) + 1px);
  }
  .sekme-icerik--ikili {
    grid-template-columns: minmax(0, 1fr);
  }
}
@media (max-width: 899px) {
  .form-grid {
    grid-template-columns: minmax(0, 1fr);
  }
  .marka-duzen {
    grid-template-columns: minmax(0, 1fr);
    gap: var(--space-5);
  }
}
@media (max-width: 560px) {
  .sekme-icerik {
    gap: var(--space-5);
  }
  .kart-aksiyon {
    justify-content: stretch;
  }
  .kart-aksiyon :deep(.p-button) {
    width: 100%;
  }
  .ai-kaldir-btn {
    margin-right: 0;
  }
  .ai-test-sonuc {
    flex-wrap: wrap;
  }
  /* Aciklama tamamen gizlenmez; iki satira kirpilir ve baglam korunur. */
  .bolum-aciklama {
    display: -webkit-box;
    font-size: var(--font-sm);
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
    overflow: hidden;
  }
  .bolum-ust-sag :deep(.p-button) {
    width: 100%;
  }
  .bolum-ust-sag {
    width: 100%;
  }
  .bolum-ust-not {
    display: none;
  }
  .sifre-serit {
    align-items: stretch;
  }
}
/* Hareket azaltma tercihi: gecis ve hover buyutmesi kapatilir. */
@media (prefers-reduced-motion: reduce) {
  .ayarlar-nav-oge,
  .ayarlar-nav-merkez,
  .ayarlar-nav-baglanti,
  .renk-dot,
  .renk-ozel,
  .token-satir,
  .ozet-kart {
    transition: none;
  }
  .renk-dot:hover,
  .renk-ozel:hover {
    transform: none;
  }
}
</style>


