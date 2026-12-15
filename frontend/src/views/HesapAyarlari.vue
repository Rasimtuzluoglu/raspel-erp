<template>
  <div class="hesap-ayarlari">
    <PageHeader
      :title="t('hesapAyarlari.title')"
      icon="pi pi-cog"
    />

    <IlkZiyaretIpuclari
      anahtar="hesap-ayarlari"
      :baslik="t('hesapAyarlari.title')"
      :metin="t('hesapAyarlari.introText')"
    />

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
            <span>{{ b.label }}</span>
          </button>
        </template>
      </nav>

      <div class="ayar-icerik">
        <div class="bolum-secici">
          <label
            class="bolum-secici-etiket"
            for="bolum-secici"
          >{{ t('hesapAyarlari.bolumSec') }}</label>
          <select
            id="bolum-secici"
            v-model="bolumSecim"
            class="bolum-secici-input"
            data-test="bolum-secici"
          >
            <option value="genelBakis">
              {{ t('hesapAyarlari.genelBakis') }}
            </option>
            <option
              v-for="b in bolumler"
              :key="b.key"
              :value="b.key"
            >
              {{ b.label }}
            </option>
          </select>
        </div>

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
          <div class="bolum-ust-sag">
            <Button
              v-if="aktifBolumBilgi.aksiyon"
              :label="aktifBolumBilgi.aksiyon.label"
              :icon="aktifBolumBilgi.aksiyon.ikon"
              :loading="bolumAksiyonYukleniyor"
              :disabled="bolumAksiyonEngelli"
              data-test="bolum-kaydet"
              @click="aktifBolumBilgi.aksiyon.calistir()"
            />
            <span
              v-else-if="aktifBolumBilgi.durum === 'islemler'"
              class="bolum-ust-not"
            >
              <i
                class="pi pi-info-circle"
                aria-hidden="true"
              />{{ t('hesapAyarlari.bolumIciIslemler') }}
            </span>
            <span
              v-else-if="aktifBolumBilgi.durum === 'bilgi'"
              class="bolum-ust-not"
            >
              {{ t('hesapAyarlari.anindaUygulanir') }}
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
              class="ozet-kart"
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
                    <span class="ozet-sirket">{{ sirketAdi }}</span>
                  </div>
                </div>
              </div>
              <div class="ozet-aksiyonlar">
                <Button
                  :label="t('hesapAyarlari.profiliDuzenle')"
                  icon="pi pi-pencil"
                  size="small"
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
                  outlined
                  data-test="ozet-sifre-degistir"
                  @click="sifreModalAcik = true"
                />
                <Button
                  :label="t('hesapAyarlari.guvenlikAyarlari')"
                  icon="pi pi-shield"
                  size="small"
                  outlined
                  data-test="ozet-guvenlik-ayarlari"
                  @click="bolumSec('guvenlik')"
                />
                <Button
                  :label="t('hesapAyarlari.passkeyYonetimi')"
                  icon="pi pi-lock"
                  size="small"
                  text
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
                  outlined
                  data-test="ozet-gorunum-duzenle"
                  @click="bolumSec('gorunum')"
                />
              </div>
            </article>

            <article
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
                <Tag
                  v-if="authStore.isAdmin"
                  :value="aiDurum === 'AKTIF' ? t('hesapAyarlari.aiBagli') : t('hesapAyarlari.yapilandirilmadi')"
                  :severity="aiDurum === 'AKTIF' ? 'success' : 'warn'"
                  data-test="ozet-ai-durum"
                />
                <span
                  v-else
                  class="ozet-not"
                >{{ t('hesapAyarlari.aiYonet') }}</span>
              </div>
              <div
                v-if="authStore.isAdmin"
                class="ozet-aksiyonlar"
              >
                <Button
                  :label="t('hesapAyarlari.aiYonet')"
                  icon="pi pi-link"
                  size="small"
                  outlined
                  data-test="ozet-ai-yonet"
                  @click="bolumSec('entegrasyonlar')"
                />
              </div>
            </article>

            <article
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
                <Tag
                  :value="sirketLogosu ? t('hesapAyarlari.logoVar') : t('hesapAyarlari.logoYok')"
                  :severity="sirketLogosu ? 'success' : 'secondary'"
                  data-test="ozet-logo-durum"
                />
              </div>
              <div
                v-if="sirketLogosu"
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
                  outlined
                  data-test="ozet-marka-duzenle"
                  @click="bolumSec('marka')"
                />
              </div>
            </article>

            <article
              class="ozet-kart"
              aria-labelledby="ozet-baglantilar-baslik"
            >
              <div class="ozet-kart-ust">
                <span class="ozet-ikon"><i
                  class="pi pi-th-large"
                  aria-hidden="true"
                /></span>
                <h3
                  id="ozet-baglantilar-baslik"
                  class="ozet-kart-baslik"
                >
                  {{ t('hesapAyarlari.hizliBaglantilar') }}
                </h3>
              </div>
              <ul class="ozet-baglantilar">
                <li
                  v-for="b in hizliBaglantilar"
                  :key="b.key"
                >
                  <button
                    type="button"
                    class="ozet-baglanti"
                    :data-test="`hizli-${b.key}`"
                    @click="hizliGit(b)"
                  >
                    <i
                      :class="b.ikon"
                      aria-hidden="true"
                    />
                    <span>{{ b.etiket }}</span>
                    <i
                      class="pi pi-angle-right"
                      aria-hidden="true"
                    />
                  </button>
                </li>
              </ul>
            </article>
          </div>
        </section>

        <TabView
          v-show="!genelBakis"
          v-model:active-index="aktifBolum"
          class="ayar-sekmeler"
          :pt="{ root: { role: 'presentation' } }"
        >
          <TabPanel>
            <template #header>
              <span class="sekme-baslik"><i :class="bolumler[0].ikon" /> {{ bolumler[0].label }}</span>
            </template>
            <div class="sekme-icerik">
              <div class="ayarlar-grid">
                <Card class="ayar-kart">
                  <template #title>
                    <i class="pi pi-user" />{{ t('hesapAyarlari.profilBilgileri') }}
                  </template>
                  <template #content>
                    <p class="kart-aciklama">
                      {{ t('hesapAyarlari.profilAciklama') }}
                    </p>
                    <div class="form-grid">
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
                      <div class="field">
                        <label for="profil-firma-adi">{{ t('hesapAyarlari.firmaAdi') }}</label>
                        <InputText
                          id="profil-firma-adi"
                          v-model="profilForm.companyName"
                          class="w-full"
                        />
                      </div>
                      <div class="field">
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

                <Card class="ayar-kart">
                  <template #title>
                    <i class="pi pi-lock" />{{ t('hesapAyarlari.sifreDegistir') }}
                  </template>
                  <template #content>
                    <p class="kart-aciklama">
                      {{ t('hesapAyarlari.sifreDegistirAciklama') }}
                    </p>
                  </template>
                  <template #footer>
                    <div class="kart-aksiyon">
                      <!-- Tek kaynak: ayni modal kenar cubugundan da acilir. -->
                      <Button
                        :label="t('hesapAyarlari.sifreDegistirBtn')"
                        icon="pi pi-key"
                        @click="sifreModalAcik = true"
                      />
                    </div>
                  </template>
                </Card>
              </div>
            </div>
          </TabPanel>

          <TabPanel>
            <template #header>
              <span class="sekme-baslik"><i :class="bolumler[1].ikon" /> {{ bolumler[1].label }}</span>
            </template>
            <div class="sekme-icerik">
              <div class="ayarlar-grid">
                <Card class="ayar-kart">
                  <template #title>
                    <i class="pi pi-shield" />{{ t('hesapAyarlari.ikiFaktorluDogrulama') }}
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
                    <i class="pi pi-desktop" />{{ t('hesapAyarlari.aktifOturumlar') }}
                  </template>
                  <template #content>
                    <p class="kart-aciklama">
                      {{ t('hesapAyarlari.oturumAciklama') }}
                    </p>
                    <DataTable
                      :value="aktifOturumlar"
                      :loading="oturumYukleniyor"
                      striped-rows
                      size="small"
                    >
                      <template #empty>
                        <EmptyState />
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
          </TabPanel>

          <TabPanel>
            <template #header>
              <span class="sekme-baslik"><i :class="bolumler[2].ikon" /> {{ bolumler[2].label }}</span>
            </template>
            <div class="sekme-icerik">
              <Card class="ayar-kart">
                <template #title>
                  <i class="pi pi-palette" />{{ t('hesapAyarlari.gorunum') }}
                </template>
                <template #content>
                  <p class="kart-aciklama">
                    {{ t('hesapAyarlari.gorunumAciklama') }}
                  </p>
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
                          v-for="c in renkler"
                          :key="c.value"
                          class="renk-dot"
                          :class="{ aktif: accentColor === c.value }"
                          :style="{ background: c.value }"
                          :title="c.name"
                          :aria-label="c.name"
                          @click="applyColor(c.value)"
                        />
                        <label
                          class="renk-ozel"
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
          </TabPanel>

          <TabPanel>
            <template #header>
              <span class="sekme-baslik"><i :class="bolumler[3].ikon" /> {{ bolumler[3].label }}</span>
            </template>
            <div class="sekme-icerik">
              <Card class="ayar-kart">
                <template #title>
                  <i class="pi pi-bell" />{{ t('hesapAyarlari.bildirimTercihleri') }}
                </template>
                <template #content>
                  <p class="kart-aciklama">
                    {{ t('hesapAyarlari.bildirimAciklama') }}
                  </p>
                  <div class="tercih-liste">
                    <div
                      v-for="tip in bildirimTipleri"
                      :key="tip.value"
                      class="tercih-satir"
                    >
                      <span>{{ tip.label }}</span>
                      <ToggleSwitch v-model="tip.secili" />
                    </div>
                  </div>
                </template>
              </Card>
            </div>
          </TabPanel>

          <TabPanel>
            <template #header>
              <span class="sekme-baslik"><i :class="bolumler[4].ikon" /> {{ bolumler[4].label }}</span>
            </template>
            <div class="sekme-icerik">
              <div
                v-if="authStore.isAdmin"
                class="ayarlar-grid"
              >
                <Card class="ayar-kart ai-ayar-kart">
                  <template #title>
                    <div class="ai-baslik-satir">
                      <div class="baslik-ic ai-baslik-ic">
                        <i class="pi pi-sparkles" />{{ t('hesapAyarlari.yapayZekaEntegrasyonu') }}
                      </div>
                      <Tag
                        :value="aiDurum === 'AKTIF' ? t('hesapAyarlari.aiAktif') : t('hesapAyarlari.yapilandirilmadi')"
                        :severity="aiDurum === 'AKTIF' ? 'success' : 'warn'"
                      />
                    </div>
                  </template>
                  <template #content>
                    <div class="form-grid">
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
                      <div class="field">
                        <label>API Key</label>
                        <div class="p-inputgroup w-full">
                          <InputText
                            v-model="aiForm.apiKey"
                            :type="aiKeyGoster ? 'text' : 'password'"
                            :placeholder="t('hesapAyarlari.apiKeyPlaceholder')"
                            class="w-full"
                          />
                          <Button
                            :icon="aiKeyGoster ? 'pi pi-eye-slash' : 'pi pi-eye'"
                            :aria-label="aiKeyGoster ? t('common.hide') : t('common.show')"
                            severity="secondary"
                            outlined
                            @click="aiKeyGoster = !aiKeyGoster"
                          />
                        </div>
                        <small
                          v-if="aiMevcutMaskeliKey && !aiForm.apiKey"
                          class="text-muted"
                        >
                          {{ t('hesapAyarlari.mevcutAnahtar') }}: <code>{{ aiMevcutMaskeliKey }}</code>
                        </small>
                      </div>
                      <div class="field">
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
                    </div>
                  </template>
                  <template #footer>
                    <div class="kart-aksiyon">
                      <Button
                        :label="t('hesapAyarlari.baglantiyiTestEt')"
                        icon="pi pi-bolt"
                        severity="info"
                        outlined
                        :loading="aiTestEdiliyor"
                        :disabled="aiDurum !== 'AKTIF' && !aiForm.apiKey"
                        @click="aiBaglantiTestEt"
                      />
                      <Button
                        :label="t('hesapAyarlari.aiAyarlariniKaydet')"
                        icon="pi pi-check"
                        :loading="aiKaydediliyor"
                        @click="aiConfigKaydet"
                      />
                      <Button
                        v-if="aiDurum === 'AKTIF'"
                        :label="t('hesapAyarlari.kaldir')"
                        icon="pi pi-trash"
                        severity="danger"
                        outlined
                        :loading="aiKaydediliyor"
                        @click="aiConfigSil"
                      />
                    </div>
                  </template>
                </Card>

                <Card class="ayar-kart">
                  <template #title>
                    <i class="pi pi-key" />{{ t('hesapAyarlari.apiErisimTokenlari') }}
                  </template>
                  <template #content>
                    <p class="kart-aciklama">
                      {{ t('hesapAyarlari.tokenAciklama') }}
                      {{ t('hesapAyarlari.tokenUyariNotu') }} <code>Authorization: Bearer raspel_pat_...</code> {{ t('hesapAyarlari.tokenBaslikIleKullanilir') }}
                    </p>
                    <div
                      v-if="yeniToken"
                      class="token-uyari"
                    >
                      <i class="pi pi-info-circle" />
                      <span>{{ t('hesapAyarlari.yeniTokenUyari') }}</span>
                      <code class="token-deger">{{ yeniToken }}</code>
                    </div>
                    <div class="token-liste">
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
                        @click="tokenOlustur"
                      />
                    </div>
                  </template>
                </Card>
              </div>
              <Message
                v-else
                severity="info"
                :closable="false"
                :text="t('hesapAyarlari.adminGerekli')"
              />
            </div>
          </TabPanel>

          <TabPanel>
            <template #header>
              <span class="sekme-baslik"><i :class="bolumler[5].ikon" /> {{ bolumler[5].label }}</span>
            </template>
            <div class="sekme-icerik">
              <div class="ayarlar-grid">
                <Card class="ayar-kart">
                  <template #title>
                    <div class="baslik-satir">
                      <span><i class="pi pi-print" />{{ t('hesapAyarlari.faturaYazdirmaSablonu') }}</span>
                      <Tag
                        :value="t('hesapAyarlari.ozellestirilebilir')"
                        severity="info"
                      />
                    </div>
                  </template>
                  <template #content>
                    <p class="kart-aciklama">
                      {{ t('hesapAyarlari.faturaSablonAciklama') }}
                    </p>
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
          </TabPanel>

          <TabPanel>
            <template #header>
              <span class="sekme-baslik"><i :class="bolumler[6].ikon" /> {{ bolumler[6].label }}</span>
            </template>
            <div class="sekme-icerik">
              <div
                v-if="authStore.isAdmin"
                class="ayarlar-grid"
              >
                <Card class="ayar-kart">
                  <template #title>
                    <i class="pi pi-cloud-download" />{{ t('hesapAyarlari.guncelleme') }}
                  </template>
                  <template #content>
                    <p class="kart-aciklama">
                      {{ t('hesapAyarlari.guncellemeAciklama') }}
                    </p>
                    <div
                      v-if="guncellemeBilgi"
                      class="guncelleme-bilgi"
                    >
                      <div class="guncelleme-satir">
                        <strong>{{ t('hesapAyarlari.surum') }}:</strong> {{ guncellemeBilgi.mevcutSurum || '-' }}
                      </div>
                      <div
                        v-if="guncellemeBilgi.sonSurum"
                        class="guncelleme-satir"
                      >
                        <strong>{{ t('hesapAyarlari.sonSurum') }}:</strong> {{ guncellemeBilgi.sonSurum }}
                      </div>
                      <div
                        v-if="guncellemeBilgi.sonCommit"
                        class="guncelleme-satir"
                      >
                        <strong>{{ t('hesapAyarlari.sonCommit') }}:</strong> {{ guncellemeBilgi.sonCommit }} — {{ guncellemeBilgi.sonCommitMesaj }}
                      </div>
                      <div
                        v-if="guncellemeBilgi.guncellemeVar"
                        class="guncelleme-satir"
                      >
                        <Tag
                          :value="t('hesapAyarlari.yeniSurumMevcut')"
                          severity="warn"
                        />
                      </div>
                      <p
                        v-if="guncellemeBilgi.hata"
                        class="guncelleme-hata"
                      >
                        {{ guncellemeBilgi.hata }}
                      </p>
                      <p class="guncelleme-ipucu">
                        {{ t('hesapAyarlari.guncellemeIpucu') }}
                        <code>git pull &amp;&amp; docker compose up -d --build</code> {{ t('hesapAyarlari.calistirin') }}
                      </p>
                    </div>
                  </template>
                  <template #footer>
                    <div class="kart-aksiyon">
                      <Button
                        :label="t('hesapAyarlari.githubdanGuncellemeAl')"
                        icon="pi pi-cloud-download"
                        :loading="guncellemeYukleniyor"
                        @click="guncellemeKontrol"
                      />
                    </div>
                  </template>
                </Card>
              </div>
              <Message
                v-else
                severity="info"
                :closable="false"
                :text="t('hesapAyarlari.adminGerekli')"
              />
            </div>
          </TabPanel>

          <TabPanel>
            <template #header>
              <span class="sekme-baslik"><i :class="bolumler[7].ikon" /> {{ bolumler[7].label }}</span>
            </template>
            <div class="sekme-icerik">
              <div class="ayarlar-grid">
                <Card class="ayar-kart">
                  <template #title>
                    <i class="pi pi-image" />{{ t('hesapAyarlari.markaBaslik') }}
                  </template>
                  <template #content>
                    <p class="kart-aciklama">
                      {{ t('hesapAyarlari.markaAciklama') }}
                    </p>
                    <div class="marka-onizleme">
                      <img
                        :src="markaOnizleme"
                        alt="logo"
                        class="marka-logo"
                      >
                    </div>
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
                  </template>
                  <template #footer>
                    <div class="kart-aksiyon">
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
                  </template>
                </Card>
              </div>
            </div>
          </TabPanel>
        </TabView>
      </div>
    </div>

    <FaturaTasarimModal v-model:visible="faturaTasarimModalAcik" />
    <PasswordChangeModal v-model:visible="sifreModalAcik" />
  </div>
</template>

<script setup>
import { ref, computed, onMounted, nextTick, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRoute, useRouter } from 'vue-router'
import { useToast } from 'primevue/usetoast'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { kullaniciAPI, aiConfigAPI, apiTokenAPI, sistemDurumAPI, sirketAPI, uploadAPI } from '../api/index.js'
import { useAuthStore } from '../stores/authStore.js'
import { useConfirm } from 'primevue/useconfirm'
import { useMarka } from '../composables/useMarka.js'
import { useTheme } from '../composables/useTheme.js'
import { useLocale } from '../composables/useLocale.js'
import IlkZiyaretIpuclari from '../components/IlkZiyaretIpuclari.vue'
import FisYazdirmaAyarlari from '../components/FisYazdirmaAyarlari.vue'
import FaturaTasarimModal from '../components/FaturaTasarimModal.vue'
import PasswordChangeModal from '../components/PasswordChangeModal.vue'
import PasskeyYonetimi from '../components/PasskeyYonetimi.vue'
import IpWhitelistAyarlari from '../components/anomali/IpWhitelistAyarlari.vue'
import TabView from 'primevue/tabview'
import TabPanel from 'primevue/tabpanel'
import { formatTarihKisa as formatTarih, formatTarihSaat } from '../utils/format.js'

const { t } = useI18n()
const { aktifDil, dilDegistir } = useLocale()
const router = useRouter()
const route = useRoute()
// Kanonik rota /hesap-ayarlari kalir; bolum ?bolum=<anahtar> query'siyle
// URL'de tasinir (alt rota degil: SAHA/SOFOR path whitelist'i ve testler
// bozulmasin). Query yok/bos/bilinmeyen deger -> Genel Bakis.
const BOLUM_ANAHTARLARI = [
  'profil',
  'guvenlik',
  'gorunum',
  'bildirimler',
  'entegrasyonlar',
  'yazdirma',
  'sistem',
  'marka'
]
const rotaAnahtari = () => {
  const ham = route?.query?.bolum
  const deger = Array.isArray(ham) ? ham[0] : ham
  return typeof deger === 'string' && BOLUM_ANAHTARLARI.includes(deger) ? deger : null
}
const aktifAnahtar = ref(rotaAnahtari())
const genelBakis = computed(() => aktifAnahtar.value === null)
const bolumler = computed(() => [
  {
    key: 'profil',
    index: 0,
    label: t('hesapAyarlari.profil'),
    ikon: 'pi pi-user',
    aciklama: t('hesapAyarlari.bolumAcinlamalari.profilMetni'),
    aksiyon: {
      label: t('hesapAyarlari.profiliKaydet'),
      ikon: 'pi pi-check',
      calistir: profilKaydet,
      yukleniyor: kaydediliyor,
      engelli: profilPasif
    }
  },
  {
    key: 'guvenlik',
    index: 1,
    label: t('hesapAyarlari.guvenlik'),
    ikon: 'pi pi-shield',
    aciklama: t('hesapAyarlari.bolumAcinlamalari.guvenlikMetni'),
    durum: 'islemler'
  },
  {
    key: 'gorunum',
    index: 2,
    label: t('hesapAyarlari.gorunum'),
    ikon: 'pi pi-palette',
    aciklama: t('hesapAyarlari.bolumAcinlamalari.gorunumMetni'),
    durum: 'bilgi'
  },
  {
    key: 'bildirimler',
    index: 3,
    label: t('hesapAyarlari.bildirimler'),
    ikon: 'pi pi-bell',
    aciklama: t('hesapAyarlari.bolumAcinlamalari.bildirimlerMetni'),
    aksiyon: {
      label: t('common.save'),
      ikon: 'pi pi-save',
      calistir: tercihleriKaydet,
      yukleniyor: tercihKaydediliyor,
      engelli: bildirimPasif
    }
  },
  {
    key: 'entegrasyonlar',
    index: 4,
    label: t('hesapAyarlari.entegrasyonlar'),
    ikon: 'pi pi-link',
    aciklama: t('hesapAyarlari.bolumAcinlamalari.entegrasyonlarMetni'),
    durum: 'islemler'
  },
  {
    key: 'yazdirma',
    index: 5,
    label: t('hesapAyarlari.yazdirma'),
    ikon: 'pi pi-print',
    aciklama: t('hesapAyarlari.bolumAcinlamalari.yazdirmaMetni'),
    durum: 'islemler'
  },
  {
    key: 'sistem',
    index: 6,
    label: t('hesapAyarlari.sistem'),
    ikon: 'pi pi-sync',
    aciklama: t('hesapAyarlari.bolumAcinlamalari.sistemMetni')
  },
  {
    key: 'marka',
    index: 7,
    label: t('hesapAyarlari.marka'),
    ikon: 'pi pi-image',
    aciklama: t('hesapAyarlari.bolumAcinlamalari.markaMetni'),
    durum: 'islemler'
  }
])
const bolumIndeksi = (anahtar) => bolumler.value.findIndex((b) => b.key === anahtar)
const aktifBolumBilgi = computed(
  () => bolumler.value.find((b) => b.key === aktifAnahtar.value) || bolumler.value[0]
)
// TabView hala aktif-index ile besleniyor (Faz 2'de kaldirilacak); aktif
// bolum anahtar uzerinden turetilir, sabit index'lere guvenilmez.
const aktifBolum = computed({
  get: () => {
    const indeks = bolumIndeksi(aktifAnahtar.value)
    return indeks >= 0 ? indeks : 0
  },
  set: (index) => {
    const bolum = bolumler.value[index]
    if (bolum) bolumSec(bolum.key)
  }
})
const bolumAksiyonYukleniyor = computed(
  () => aktifBolumBilgi.value?.aksiyon?.yukleniyor?.value === true
)
const bolumAksiyonEngelli = computed(
  () => aktifBolumBilgi.value?.aksiyon?.engelli?.value === true
)
const faturaTasarimModalAcik = ref(false)

// Sol dikey gezinme: bolumler Kisisel (0-3) / Sistem (4-7) basliklariyla
// gruplanir. Native TabView seridi CSS ile gizlenir; icerik ayni kalir.
const navGruplari = computed(() => [
  {
    baslik: t('hesapAyarlari.grupKisisel'),
    bolumler: bolumler.value.slice(0, 4)
  },
  {
    baslik: t('hesapAyarlari.grupSistem'),
    bolumler: bolumler.value.slice(4, 8)
  }
])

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
  if (!BOLUM_ANAHTARLARI.includes(anahtar)) return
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

// URL tek dogruluk kaynagidir: geri/ileri, yenileme, dis baglanti ve /profil
// yonlendirmesi UI'i buradan besler. Ilk yuklemede odak/scroll calismaz.
let rotaIlkUygulama = true
watch(
  () => route?.query?.bolum,
  async () => {
    const anahtar = rotaAnahtari()
    const ilk = rotaIlkUygulama
    rotaIlkUygulama = false
    const degisti = aktifAnahtar.value !== anahtar
    aktifAnahtar.value = anahtar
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
const markaVar = computed(() => !!sirketLogosu.value)
const markaOnizleme = computed(() => sirketLogosu.value || logoIcon.value)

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
    const r = await uploadAPI.uploadSirketLogo(file)
    const url = r.data?.url || ''
    await sirketAPI.updateLogo(authStore.sirketId, url)
    markaAyarla(url)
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
        await sirketAPI.deleteLogo(authStore.sirketId)
        markaAyarla('')
        toastBildirim.basarili(t('hesapAyarlari.logoKaldirildi'))
      } catch {
        toastBildirim.hata(t('hesapAyarlari.logoKaldirilamadi'))
      }
    }
  })
}

// Güncelleme kontrolü (GitHub)
const guncellemeYukleniyor = ref(false)
const guncellemeBilgi = ref(null)

const guncellemeKontrol = async () => {
  guncellemeYukleniyor.value = true
  try {
    const r = await sistemDurumAPI.guncelleme()
    guncellemeBilgi.value = r.data
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('hesapAyarlari.guncellemeKontrolHatasi'))
  }
  guncellemeYukleniyor.value = false
}


const toast = useToast()
const toastBildirim = useToastBildirim()
const authStore = useAuthStore()
const { isDark, mode, accentColor, applyMode, applyColor, initTheme } = useTheme()

const renkler = [
  { name: t('hesapAyarlari.renkPetrol'), value: '#0f766e' },
  { name: t('hesapAyarlari.renkOkyanus'), value: '#3b82f6' },
  { name: t('hesapAyarlari.renkZumrut'), value: '#10b981' },
  { name: t('hesapAyarlari.renkAsilMor'), value: '#8b5cf6' },
  { name: t('hesapAyarlari.renkAmber'), value: '#f59e0b' }
]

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
const temaEtiketi = computed(() => {
  if (mode.value === 'system') return t('hesapAyarlari.sistem')
  return isDark.value ? t('hesapAyarlari.koyu') : t('hesapAyarlari.acik')
})
// Hızlı bağlantılar: kendi sayfası olanlar router.push, bölümü olanlar
// sayfa içinde açılır. Yetkisi olmayan kullanıcıya bağlantı gösterilmez.
const hizliBaglantilar = computed(() => {
  const baglantilar = [
    { key: 'kullanicilar', etiket: t('hesapAyarlari.hizliKullanicilar'), ikon: 'pi pi-users', yol: '/kullanicilar', admin: true },
    { key: 'sirketler', etiket: t('hesapAyarlari.hizliSirketler'), ikon: 'pi pi-building', yol: '/sirketler', admin: true },
    { key: 'subeler', etiket: t('hesapAyarlari.hizliSubeler'), ikon: 'pi pi-map-marker', yol: '/subeler' },
    { key: 'bildirimler', etiket: t('hesapAyarlari.bildirimler'), ikon: 'pi pi-bell', bolum: 'bildirimler' },
    { key: 'yedekler', etiket: t('hesapAyarlari.hizliYedekler'), ikon: 'pi pi-database', yol: '/yedekler', admin: true },
    { key: 'entegrasyonlar', etiket: t('hesapAyarlari.entegrasyonlar'), ikon: 'pi pi-link', bolum: 'entegrasyonlar', admin: true }
  ]
  return baglantilar.filter((b) => !b.admin || authStore.isAdmin)
})

const hizliGit = (b) => {
  if (b.yol) router?.push(b.yol)
  else if (b.bolum) bolumSec(b.bolum)
}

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
    { name: t('hesapAyarlari.modelGeminiFlash'), value: 'gemini-2.5-flash' },
    { name: t('hesapAyarlari.modelGeminiPro'), value: 'gemini-1.5-pro' },
    { name: t('hesapAyarlari.modelGemini15Flash'), value: 'gemini-1.5-flash' }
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

// API Token state
const tokenlar = ref([])
const yeniToken = ref('')

const tokenlariYukle = async () => {
  try {
    const r = await apiTokenAPI.listele()
    tokenlar.value = r.data || []
  } catch {
    tokenlar.value = []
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

const aktifModelListesi = computed(() => {
  return aiModeller[aiForm.value.provider] || aiModeller.OPENAI
})

const onProviderChange = () => {
  const modeller = aktifModelListesi.value
  if (modeller && modeller.length > 0) {
    aiForm.value.model = modeller[0].value
  }
}

const aiConfigGetir = async () => {
  try {
    const res = await aiConfigAPI.getConfig()
    if (res.data) {
      aiDurum.value = res.data.durum || 'YAPILANDIRILMADI'
      if (res.data.provider) aiForm.value.provider = res.data.provider
      if (res.data.model) aiForm.value.model = res.data.model
      aiMevcutMaskeliKey.value = res.data.apiKey || ''
    }
  } catch {
    /* empty */
  }
}

const aiConfigKaydet = async () => {
  if (!aiForm.value.apiKey && !aiMevcutMaskeliKey.value) {
    toastBildirim.uyari(t('hesapAyarlari.gecerliApiAnahtari'))
    return
  }
  aiKaydediliyor.value = true
  durumMesaji.value = ''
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
    if (basarili) {
      toast.add({
        severity: 'success',
      summary: t('hesapAyarlari.baglantiBasarili'),
      detail: res.data.message || t('hesapAyarlari.aiBaglantiDogrulandi'),
        life: 3000
      })
    } else {
      toast.add({
        severity: 'warn',
      summary: t('hesapAyarlari.baglantiUyarisi'),
      detail: res.data?.message || t('hesapAyarlari.baglantiKurulamadi'),
        life: 4000
      })
    }
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('hesapAyarlari.apiAnahtariDogrulanamadi'))
  } finally {
    aiTestEdiliyor.value = false
  }
}

const aiYapilandirmasiniSil = async () => {
  aiKaydediliyor.value = true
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

onMounted(async () => {
  initTheme()
  markaYukle()
  const k = authStore?.kullanici
  if (k) {
    profilForm.value = {
      displayName: k.displayName || '',
      companyName: k.companyName || '',
      avatarUrl: k.avatarUrl || ''
    }
  }
  profilBaseline.value = profilAnlikKopya()
  try {
    const r = await kullaniciAPI.ben()
    const ben = r.data
    twoFactorDurum.value = ben.twoFactorEnabled ? 'ACIK' : 'KAPALI'
  } catch {
    /* empty */
  }
  await aiConfigGetir()
  oturumlariYukle()
  tercihleriYukle()
  tokenlariYukle()
})

const aktifOturumlar = ref([])
const oturumYukleniyor = ref(false)

const oturumlariYukle = async () => {
  oturumYukleniyor.value = true
  try {
    const r = await kullaniciAPI.aktifOturumlar()
    aktifOturumlar.value = r.data || []
  } catch {
    aktifOturumlar.value = []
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

const bildirimTipleri = ref([
  { label: t('hesapAyarlari.bildirimStok'), value: 'STOK', secili: true },
  { label: t('hesapAyarlari.bildirimSiparis'), value: 'SIPARIS', secili: true },
  { label: t('hesapAyarlari.bildirimTeklif'), value: 'TEKLIF', secili: true },
  { label: t('hesapAyarlari.bildirimTeslimat'), value: 'TESLIMAT', secili: true },
  { label: t('hesapAyarlari.bildirimFatura'), value: 'FATURA', secili: true },
  { label: t('hesapAyarlari.bildirimVade'), value: 'VADE', secili: true },
  { label: t('hesapAyarlari.bildirimTahsilat'), value: 'TAKSILAT', secili: true },
  { label: t('hesapAyarlari.bildirimOdeme'), value: 'ODEME', secili: true },
  { label: t('hesapAyarlari.bildirimMasraf'), value: 'MASRAF_TALEBI', secili: true },
  // Bildirim zili ile ayni liste (AJANDA dahil) — iki yerde ayrismasin.
  { label: t('hesapAyarlari.bildirimAjanda'), value: 'AJANDA', secili: true }
])
const tercihKaydediliyor = ref(false)
const seciliBildirimDegerleri = () =>
  bildirimTipleri.value.filter((t) => t.secili).map((t) => t.value)
// Bildirim kaydet butonu yalnizca secimler son kayitli/degerlerinden farkliyken
// aktiftir. Baslangic degeri yuklenen tercihlerdir (yuklenemezse varsayilanlar).
const bildirimBaseline = ref(seciliBildirimDegerleri())
const bildirimDirty = computed(() => {
  const a = seciliBildirimDegerleri()
  const b = bildirimBaseline.value
  return a.length !== b.length || a.some((deger, i) => deger !== b[i])
})
const bildirimPasif = computed(() => !bildirimDirty.value)

const tercihleriYukle = async () => {
  try {
    const r = await kullaniciAPI.bildirimTercihleriGetir()
    const secili = r.data || []
    if (secili.length) {
      bildirimTipleri.value.forEach((t) => { t.secili = secili.includes(t.value) })
    }
  } catch {
    /* empty */
  } finally {
    bildirimBaseline.value = seciliBildirimDegerleri()
  }
}

const tercihleriKaydet = async () => {
  if (!bildirimDirty.value || tercihKaydediliyor.value) return
  tercihKaydediliyor.value = true
  durumMesaji.value = ''
  try {
    const secili = seciliBildirimDegerleri()
    await kullaniciAPI.bildirimTercihleriGuncelle(secili)
    bildirimBaseline.value = [...secili]
    toastBildirim.basarili(t('hesapAyarlari.tercihlerGuncellendi'))
    durumMesaji.value = t('hesapAyarlari.degisikliklerKaydedildi')
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('hesapAyarlari.tercihlerKaydedilemedi'))
  } finally {
    tercihKaydediliyor.value = false
  }
}

const profilKaydet = async () => {
  if (!profilDirty.value || kaydediliyor.value) return
  kaydediliyor.value = true
  durumMesaji.value = ''
  try {
    await kullaniciAPI.beniGuncelle(profilForm.value)
    await authStore.kullaniciGuncelle()
    profilBaseline.value = profilAnlikKopya()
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
  padding: 0;
}
.ayarlar-duzen {
  display: grid;
  grid-template-columns: 260px minmax(0, 1fr);
  gap: 20px;
  align-items: start;
}
.ayarlar-nav {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 10px;
  border: 1px solid var(--border);
  border-radius: 14px;
  background: var(--bg-card);
  position: sticky;
  top: 12px;
}
.ayarlar-nav-grup {
  padding: 8px 10px 4px;
  font-size: var(--font-xs);
  font-weight: 700;
  letter-spacing: 0.6px;
  text-transform: uppercase;
  color: var(--text-muted);
}
.ayarlar-nav-oge {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
  min-height: 40px;
  padding: 8px 10px;
  border: none;
  border-radius: 10px;
  background: transparent;
  color: var(--text-secondary);
  font-size: 13px;
  font-weight: 500;
  cursor: pointer;
  text-align: left;
  transition:
    background var(--dur-fast, 0.15s) ease,
    color var(--dur-fast, 0.15s) ease;
}
.ayarlar-nav-oge i {
  font-size: 15px;
  color: var(--text-muted);
  transition: color var(--dur-fast, 0.15s) ease;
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
  font-weight: 700;
}
.ayarlar-nav-oge.aktif i {
  color: var(--accent-text);
}
/* Genel Bakış girişi: bölümlerden önce, aynı ritim ve aktif stille. */
.ayarlar-nav-merkez {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
  min-height: 40px;
  margin-bottom: var(--space-2);
  padding: 8px 10px;
  border: none;
  border-radius: var(--radius-md);
  background: transparent;
  color: var(--text-primary);
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  text-align: left;
  cursor: pointer;
  transition:
    background var(--dur-fast, 0.15s) ease,
    color var(--dur-fast, 0.15s) ease;
}
.ayarlar-nav-merkez i {
  font-size: var(--font-lg);
  color: var(--text-muted);
  transition: color var(--dur-fast, 0.15s) ease;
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
  outline: 2px solid var(--accent-border);
  outline-offset: 1px;
}
/* Yapiskan bolum basligi + aksiyon cubugu. */
.bolum-ust {
  position: sticky;
  top: var(--hesap-yapiskan-ust);
  z-index: 2;
  display: flex;
  align-items: flex-start;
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
.bolum-baslik {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  margin: 0;
  font-size: var(--font-xl);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  line-height: 1.3;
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
  gap: var(--space-3);
  flex-wrap: wrap;
}
.bolum-ust-not {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  color: var(--text-muted);
  font-size: var(--font-sm);
}
/* Native sekme seridi gizlendi: gezinme sol dikey menude / mobil secicide.
   PrimeVue v4 tablist konteyner sinifi: .p-tabview-tablist-container */
.ayar-sekmeler :deep(.p-tabview-tablist-container) {
  display: none;
}
/* PrimeVue v4 TabView: panelin varsayilan yan dolgusunu sifirla, sekmeler
   icerigi ile hizala. */
.ayar-sekmeler :deep(.p-tabview-panels) {
  padding: 0;
}
/* Tum sekmelerde ortak kart duzeni: sekme-icerik grid, ic grid'ler seffaf
   (display:contents) olur; boylece tek kartli ve cok kartli sekmeler ayni
   sutun sistemini kullanir ve genislik degismez. */
.sekme-icerik {
  display: grid;
  grid-template-columns: minmax(0, 1fr);
  gap: var(--space-4);
  align-items: stretch;
}
.ayarlar-grid {
  display: contents;
}
.sekme-baslik {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}
.ayar-kart {
  display: flex;
  flex-direction: column;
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
}
.ayar-kart :deep(.p-card-title) {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  font-size: var(--font-lg);
}
.ayar-kart :deep(.p-card-title i) {
  margin-right: var(--space-2);
}
.ayar-kart :deep(.p-card-footer) {
  margin-top: var(--space-5);
  padding: var(--space-3) 0 0;
  border-top: 1px solid var(--border);
}
.baslik-satir {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 10px;
  width: 100%;
}
.baslik-satir > span {
  display: inline-flex;
  align-items: center;
  min-width: 0;
}
.baslik-satir > span i {
  margin-right: 8px;
}
.baslik-ic {
  display: inline-flex;
  align-items: center;
}
.baslik-ic i {
  margin-right: 8px;
}
.ai-baslik-ic i {
  color: var(--accent);
}
.iki-fa-ok {
  color: var(--success-text);
}
.iki-fa-kapat-alan {
  margin-top: 14px;
}
.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-4) var(--space-5);
  align-items: start;
}
/* Kart aciklamasi ve genis icerikler iki sutunu birden kaplar. */
.form-grid > .kart-aciklama {
  grid-column: 1 / -1;
}
.kart-aksiyon {
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: var(--space-3);
}
.iki-fa-acik {
  padding: 12px 14px;
  border: 1px solid var(--success-border);
  border-radius: var(--radius-md);
  background: var(--success-soft);
}
.qr-gorsel {
  display: flex;
  justify-content: center;
  margin: 10px 0;
}
.qr-gorsel img {
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  padding: 8px;
  background: var(--bg-card);
}
.field {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.field label {
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
}
.w-full {
  width: 100%;
}
.kod-satir {
  display: flex;
  gap: 8px;
  align-items: center;
  flex-wrap: wrap;
}
.iki-fa-acik .iki-fa-baslik {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: var(--font-lg);
}
.kart-aciklama {
  color: var(--text-secondary);
  margin: 0 0 var(--space-3);
  max-width: 68ch;
  font-size: var(--font-md);
  line-height: 1.5;
}
.guncelleme-bilgi {
  margin-top: 14px;
  padding: 12px;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-primary);
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.guncelleme-satir {
  font-size: var(--font-md);
  color: var(--text-secondary);
}
.guncelleme-satir strong {
  color: var(--text-primary);
}
.guncelleme-hata {
  color: var(--danger-text);
  font-size: var(--font-sm);
}
.guncelleme-ipucu {
  color: var(--text-muted);
  font-size: var(--font-sm);
  margin: 6px 0 0;
}
.guncelleme-ipucu code {
  background: var(--bg-secondary);
  padding: 1px 5px;
  border-radius: var(--radius-xs);
  font-size: var(--font-xs);
}
.ai-baslik-satir {
  display: flex;
  justify-content: space-between;
  align-items: center;
  width: 100%;
}
.secret-kutu {
  display: flex;
  align-items: center;
  gap: 8px;
  background: var(--bg-secondary);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  padding: 8px 12px;
  margin: 8px 0;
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
  gap: 8px;
  flex-wrap: wrap;
}
.renk-secenekleri {
  display: flex;
  gap: 12px;
  padding-top: 4px;
  flex-wrap: wrap;
  align-items: center;
}
.renk-dot {
  width: 32px;
  height: 32px;
  border-radius: var(--radius-pill);
  border: 2px solid transparent;
  cursor: pointer;
  transition: transform var(--dur-fast) var(--ease-standard);
}
.renk-dot:hover {
  transform: scale(1.12);
}
.renk-dot.aktif {
  border-color: var(--text-primary);
  box-shadow: 0 0 0 3px var(--accent-border);
}
.renk-ozel {
  width: 32px;
  height: 32px;
  border-radius: var(--radius-pill);
  overflow: hidden;
  border: 2px solid var(--border);
  cursor: pointer;
  display: inline-flex;
  transition: transform var(--dur-fast) var(--ease-standard);
}
.renk-ozel:hover {
  transform: scale(1.12);
}
.renk-ozel input {
  width: 200%;
  height: 200%;
  margin: -25%;
  border: none;
  padding: 0;
  cursor: pointer;
  background: none;
}
.empty-state {
  text-align: center;
  padding: 1.5rem;
  color: var(--text-muted);
}
.tercih-liste {
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  padding: 0 14px;
  background: var(--bg-secondary);
}
.tercih-satir {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 0;
  border-bottom: 1px solid var(--border);
  font-size: var(--font-lg);
}
.tercih-satir:last-child {
  border-bottom: none;
}
.token-uyari {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: 12px;
  margin-bottom: 12px;
  background: var(--accent-soft);
  border: 1px solid var(--accent);
  border-radius: var(--radius-sm);
  font-size: var(--font-md);
}
.token-deger {
  font-family: monospace;
  word-break: break-all;
  background: var(--bg-secondary);
  padding: 6px 8px;
  border-radius: var(--radius-sm);
  font-size: var(--font-sm);
}
.token-liste {
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-primary);
  overflow: hidden;
}
.token-bos {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 22px 16px;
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
  gap: 10px;
  flex-wrap: wrap;
  padding: 10px 14px;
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
  padding: 10px;
  margin-bottom: 14px;
  border: 1px dashed var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-secondary);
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
  gap: 12px;
}
.avatar-onizleme,
.avatar-bos {
  width: 48px;
  height: 48px;
  border-radius: 50%;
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
  font-size: var(--font-2xl);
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
  color: var(--accent);
  font-size: var(--font-xl);
}
.ozet-aciklama {
  margin: 0;
  max-width: 68ch;
  color: var(--text-secondary);
  font-size: var(--font-md);
  line-height: 1.55;
}
/* Kart sutunlari icerige gore: her kart en az 280px ister; dar icerikte tek
   kolona iner, 1440'ta uc kolon olur. */
.ozet-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(min(100%, 280px), 1fr));
  gap: var(--space-5);
  align-items: start;
}
.ozet-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
  min-width: 0;
  padding: var(--space-5);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background:
    linear-gradient(180deg, var(--bg-muted), transparent 60%),
    var(--bg-card);
  box-shadow: var(--elev-1);
  transition: border-color var(--dur-base) var(--ease-standard);
}
.ozet-kart:hover {
  border-color: var(--accent-border);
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
.ozet-sirket {
  font-size: var(--font-sm);
  color: var(--text-secondary);
  overflow-wrap: anywhere;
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
  gap: var(--space-2);
  margin-top: auto;
}
/* Dokunma hedefi: küçük butonlar bile 44px yüksekliğinde kalır. */
.ozet-aksiyonlar :deep(.p-button) {
  min-height: 44px;
}
.ozet-baglantilar {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  margin: 0;
  padding: 0;
  list-style: none;
}
.ozet-baglanti {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  width: 100%;
  min-height: 44px;
  padding: var(--space-2) var(--space-3);
  border: none;
  border-radius: var(--radius-md);
  background: transparent;
  color: var(--text-secondary);
  font-family: inherit;
  font-size: var(--font-md);
  font-weight: var(--weight-medium);
  text-align: left;
  cursor: pointer;
  transition:
    background var(--dur-fast) var(--ease-standard),
    color var(--dur-fast) var(--ease-standard);
}
.ozet-baglanti i:first-child {
  color: var(--text-muted);
  transition: color var(--dur-fast) var(--ease-standard);
}
.ozet-baglanti i:last-child {
  margin-left: auto;
  color: var(--text-muted);
}
.ozet-baglanti:hover {
  background: var(--accent-soft);
  color: var(--accent-text);
}
.ozet-baglanti:hover i {
  color: var(--accent-text);
}
.ozet-baglanti:focus-visible {
  outline: 2px solid var(--accent-border);
  outline-offset: 1px;
}
/* Kirilma noktalari icerige gore: genis ekranda iki kart yan yana,
   900px altinda tek kolon. 1024px altinda sol nav yerine secici kullanilir. */
@media (max-width: 1023px) {
  .ayarlar-duzen {
    grid-template-columns: minmax(0, 1fr);
    gap: 14px;
  }
  .ayarlar-nav {
    display: none;
  }
  .bolum-secici {
    display: flex;
    flex-direction: column;
    gap: 4px;
    margin-bottom: 12px;
  }
}
@media (max-width: 900px) {
  .hesap-ayarlari {
    /* Mobil sabit ust menu payi: yapiskan cubuk basligin altinda kalsin. */
    --hesap-yapiskan-ust: 60px;
  }
}
@media (max-width: 899px) {
  .form-grid {
    grid-template-columns: minmax(0, 1fr);
  }
}
@media (max-width: 560px) {
  .sekme-icerik {
    gap: 12px;
  }
  .kart-aksiyon {
    justify-content: stretch;
  }
  .kart-aksiyon :deep(.p-button) {
    width: 100%;
  }
  .bolum-aciklama {
    display: none;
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
}
@media (min-width: 900px) and (max-width: 1023px) {
  .sekme-icerik {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
@media (min-width: 1280px) {
  .sekme-icerik {
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: var(--space-5);
  }
}
/* Hareket azaltma tercihi: gecis ve hover buyutmesi kapatilir. */
@media (prefers-reduced-motion: reduce) {
  .ayarlar-nav-oge,
  .ayarlar-nav-merkez,
  .renk-dot,
  .renk-ozel,
  .token-satir,
  .ozet-kart,
  .ozet-baglanti {
    transition: none;
  }
  .renk-dot:hover,
  .renk-ozel:hover {
    transform: none;
  }
}
</style>

