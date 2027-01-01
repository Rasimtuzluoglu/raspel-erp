<template>
  <div
    ref="kabukRef"
    class="sohbet-sayfasi"
  >
    <PageHeader
      :title="aktifMod === 'ai' ? t('sohbet.aiAsistan') : t('sohbet.ekipSohbeti')"
      :icon="aktifMod === 'ai' ? 'pi pi-sparkles' : 'pi pi-comments'"
    >
      <template #actions>
        <div class="header-sag">
          <AppSegment
            v-if="aiErisimVar"
            v-model="aktifMod"
            :options="modSecenekleri"
            :aria-etiketi="t('common.mod')"
            class="mod-secici"
          />
          <div
            v-if="aktifMod === 'ekip'"
            class="ekip-araclar"
            role="group"
            :aria-label="t('sohbet.araclar')"
          >
            <Button
              icon="pi pi-search"
              class="p-button-text p-button-sm ekip-arac-btn"
              :title="t('sohbet.gelismisArama')"
              :aria-label="t('sohbet.gelismisArama')"
              @click="aramaAc"
            />
            <Button
              icon="pi pi-folder"
              class="p-button-text p-button-sm ekip-arac-btn"
              :title="t('sohbet.dosyaMerkezi')"
              :aria-label="t('sohbet.dosyaMerkezi')"
              @click="dosyaMerkeziAc"
            />
            <Button
              icon="pi pi-list-check"
              class="p-button-text p-button-sm ekip-arac-btn"
              :title="t('sohbet.baglantilar')"
              :aria-label="t('sohbet.baglantilar')"
              @click="baglantilarAc"
            />
          </div>
          <!-- Durum rozeti: masaustunde metin, mobilde yalnizca renkli nokta.
               Mobilde metin gizlense de erisilebilir ad korunur. -->
          <span
            v-if="aktifMod === 'ai'"
            class="ai-durum"
            :class="aiYapilandirildi ? 'ai-durum--hazir' : 'ai-durum--kural'"
            role="status"
            :title="aiDurumEtiketi"
            :aria-label="aiDurumEtiketi"
          >
            <i
              class="pi pi-circle-fill ai-durum-nokta"
              aria-hidden="true"
            />
            <span
              class="ai-durum-metin"
              aria-hidden="true"
            >{{ aiDurumEtiketi }}</span>
          </span>
          <span
            v-else-if="bagli"
            class="bagli-durum"
          ><i
            class="pi pi-circle-fill"
            aria-hidden="true"
          /> {{ t('sohbet.bagli') }}</span>
          <span
            v-else
            class="bagli-durum bagli-degil"
          ><i
            class="pi pi-circle-fill"
            aria-hidden="true"
          /> {{ t('sohbet.baglaniyor') }}</span>
        </div>
      </template>
    </PageHeader>

    <!-- AI Asistan Hızlı Sorular: etiket ayri satir, cipler tek yatay ray -->
    <div
      v-if="aktifMod === 'ai'"
      class="ai-oneriler"
    >
      <span class="oneri-baslik"><i
        class="pi pi-bolt"
        aria-hidden="true"
      /> {{ t('sohbet.hizliSorular') }}</span>
      <div
        class="oneri-ray"
        role="group"
        :aria-label="t('sohbet.hizliSorular')"
      >
        <!-- Fatura/Fis Oku rayin basinda sabittir (mobilde kaydirirken yerinde kalir). -->
        <button
          type="button"
          class="oneri-cip oneri-ocr"
          @click="dosyaInput.click()"
        >
          <i
            class="pi pi-camera"
            aria-hidden="true"
          /> {{ t('sohbet.faturaFisOku') }}
        </button>
        <button
          v-for="oneri in hizliSorular"
          :key="oneri"
          type="button"
          class="oneri-cip"
          @click="hizliSoruSor(oneri)"
        >
          {{ oneri }}
        </button>
      </div>
      <input
        ref="dosyaInput"
        type="file"
        accept="image/*"
        hidden
        @change="faturaOku"
      >
    </div>

    <!-- OCR Yükleniyor -->
    <div
      v-if="ocrYukleniyor"
      class="ocr-bilgi"
    >
      <i class="pi pi-spin pi-spinner" /> {{ t('sohbet.ocrAnaliz') }}
    </div>

    <!-- Ekip Modu: oda listesi + mesaj alanı -->
    <div
      v-if="aktifMod === 'ekip'"
      class="ekip-duzen"
    >
      <nav
        class="oda-listesi"
        :aria-label="t('sohbet.sohbetKanallari')"
      >
        <div class="oda-listesi-baslik">
          <span>{{ t('sohbet.sohbetKanallari') }}</span>
          <Button
            icon="pi pi-plus"
            class="p-button-text p-button-sm"
            :title="t('sohbet.yeniOda')"
            :aria-label="t('sohbet.yeniOda')"
            @click="odadanOlusturAc"
          />
        </div>
        <button
          class="oda-ogesi"
          :class="{ aktif: seciliOdaId === null }"
          :aria-current="seciliOdaId === null ? 'true' : undefined"
          @click="genelSec"
        >
          <i class="pi pi-users" />
          <span>{{ t('sohbet.genelSohbet') }}</span>
          <span
            v-if="genelOkunmamis > 0 && seciliOdaId !== null"
            class="okunmamis-rozet"
          >{{ genelOkunmamis }}</span>
        </button>
        <EmptyState
          v-if="!odalar.length"
          kompakt
          icon="pi pi-hashtag"
          :message="t('sohbet.odaYok')"
        />
        <button
          v-for="o in odalar"
          :key="o.id"
          class="oda-ogesi"
          :class="{ aktif: seciliOdaId === o.id }"
          :aria-current="seciliOdaId === o.id ? 'true' : undefined"
          @click="odaSec(o)"
        >
          <i :class="odaIkonu(o)" />
          <span class="oda-ad">{{ o.ad }}</span>
          <span
            v-if="o.duyuruModu"
            class="oda-rozet"
            :title="t('sohbet.duyuruKanali')"
            :aria-label="t('sohbet.duyuruKanali')"
          >
            <i
              class="pi pi-megaphone"
              aria-hidden="true"
            />
          </span>
          <span
            v-if="o.tur === 'KONU' && o.baglamEtiket"
            class="oda-tur-etiket"
            :title="o.baglamEtiket"
          >{{ o.baglamEtiket }}</span>
          <span
            v-else-if="o.tur === 'DEPARTMAN'"
            class="oda-tur-etiket"
          >{{ departmanEtiketi(o.departmanKodu) || t('sohbet.kanalTuruDepartman') }}</span>
          <span
            v-if="o.uyeMi && o.okunmamisSayisi > 0 && seciliOdaId !== o.id"
            class="okunmamis-rozet"
          >{{ o.okunmamisSayisi }}</span>
          <i
            v-if="!o.uyeMi"
            class="pi pi-sign-in oda-katil"
            :title="t('sohbet.katil')"
          />
        </button>
      </nav>

      <div class="oda-icerik">
        <div
          v-if="seciliOdaId !== null && seciliOda"
          class="oda-ust"
        >
          <span class="oda-baslik">
            <i :class="odaIkonu(seciliOda)" /> {{ seciliOda.ad }}
            <Tag
              :value="t('sohbet.uyeSayisi', { n: seciliOda.uyeSayisi })"
              severity="info"
            />
            <span
              v-if="seciliOda.duyuruModu"
              class="oda-rozet oda-rozet--baslik"
              :title="t('sohbet.duyuruKanali')"
            >
              <i
                class="pi pi-megaphone"
                aria-hidden="true"
              /> {{ t('sohbet.duyuruKanali') }}
            </span>
            <span
              v-if="seciliOda.tur === 'KONU' && seciliOda.baglamEtiket"
              class="oda-baglam"
            >
              <i
                class="pi pi-link"
                aria-hidden="true"
              />
              {{ seciliOda.baglamEtiket }}
              <a
                v-if="guvenliBaglamUrl(seciliOda.baglamUrl)"
                :href="guvenliBaglamUrl(seciliOda.baglamUrl)"
                class="baglam-link"
                @click.prevent="baglamaGit(seciliOda.baglamUrl)"
              >{{ t('sohbet.ilgiliKaydaGit') }}</a>
            </span>
            <span
              v-else-if="seciliOda.tur === 'DEPARTMAN'"
              class="oda-baglam"
            >
              <i
                class="pi pi-building"
                aria-hidden="true"
              />
              {{ departmanEtiketi(seciliOda.departmanKodu) || t('sohbet.kanalTuruDepartman') }}
            </span>
          </span>
          <div class="oda-aksiyonlar">
            <Button
              v-if="authStore.isAdmin"
              :label="t('sohbet.uyeler')"
              icon="pi pi-users"
              class="p-button-sm p-button-outlined"
              @click="uyeYonetAc"
            />
            <Button
              v-if="seciliOda.uyeMi"
              :label="t('sohbet.ayril')"
              icon="pi pi-sign-out"
              class="p-button-sm p-button-text p-button-danger"
              @click="odadanAyril"
            />
            <Button
              v-if="odaYoneticisiMi(seciliOda)"
              icon="pi pi-pencil"
              class="p-button-sm p-button-text"
              :title="t('sohbet.odaDuzenle')"
              :aria-label="t('sohbet.odaDuzenle')"
              @click="odaDuzenleAc"
            />
            <Button
              v-if="odaYoneticisiMi(seciliOda)"
              icon="pi pi-trash"
              class="p-button-sm p-button-text p-button-danger"
              :title="t('sohbet.odaSil')"
              :aria-label="t('sohbet.odaSil')"
              @click="odayiSil"
            />
          </div>
        </div>

        <SohbetSabitBar
          v-if="seciliOdaId !== null && sabitler.length"
          :sabitler="sabitler"
          @sec="sabiteGit"
        />

        <div
          ref="mesajKutusu"
          class="mesaj-kutusu"
          role="log"
          aria-live="polite"
          aria-relevant="additions"
          :aria-label="seciliOdaId ? t('sohbet.odaMesajlari') : t('sohbet.genelSohbet')"
          @scroll.passive="mesajKutusuKaydirildi"
        >
          <div
            v-if="yukleniyor || odaYukleniyor"
            class="mesaj-iskelet"
            role="status"
            :aria-label="t('common.loading')"
          >
            <SkeletonLoader
              :count="3"
              height="56px"
            />
          </div>
          <EmptyState
            v-else-if="seciliOdaId !== null && !seciliOda?.uyeMi"
            kompakt
            icon="pi pi-lock"
            :message="t('sohbet.odayaKatilin')"
          />
          <EmptyState
            v-else-if="!aktifMesajlar.length"
            kompakt
            icon="pi pi-comments"
            :message="t('sohbet.mesajYok')"
          />
          <div
            v-if="dahaVar"
            class="daha-eski"
          >
            <Button
              :label="t('sohbet.dahaEski')"
              icon="pi pi-angle-up"
              class="p-button-sm p-button-text"
              :loading="eskiYukleniyor"
              @click="dahaEskiYukle"
            />
          </div>
          <div
            v-for="m in aktifMesajlar"
            :key="m.id"
            class="mesaj"
            :class="{
              kendi: m.kullaniciId === kendiId,
              'ic-not': m.icNot === true,
              vurgulu: vurguluMu(m)
            }"
            :data-mesaj-id="m.id"
          >
            <div class="mesaj-ust">
              <strong>{{ m.kullaniciAd || t('sohbet.bilinmeyen') }}</strong>
              <span class="mesaj-zaman">{{ formatZaman(m.olusturmaTarihi) }}</span>
              <span
                v-if="m.icNot"
                class="mesaj-ic-not"
              >
                <i
                  class="pi pi-lock"
                  aria-hidden="true"
                /> {{ t('sohbet.icNotEtiket') }}
              </span>
              <div
                v-if="m.id"
                class="mesaj-aksiyonlar"
              >
                <Button
                  v-if="seciliOdaId !== null && odaYoneticisiMi(seciliOda)"
                  :icon="sabitMi(m) ? 'pi pi-thumbtack' : 'pi pi-thumbtack'"
                  class="p-button-text p-button-rounded p-button-sm mesaj-eylem-btn"
                  :class="{ 'mesaj-eylem-btn--aktif': sabitMi(m) }"
                  :title="sabitMi(m) ? t('sohbet.sabitleKaldir') : t('sohbet.sabitle')"
                  :aria-label="sabitMi(m) ? t('sohbet.sabitleKaldir') : t('sohbet.sabitle')"
                  :aria-pressed="sabitMi(m)"
                  @click="sabitDegistir(m)"
                />
                <Button
                  icon="pi pi-list-check"
                  class="p-button-text p-button-rounded p-button-sm mesaj-eylem-btn"
                  :title="t('sohbet.gorevOlustur')"
                  :aria-label="t('sohbet.gorevOlustur')"
                  @click="gorevDialogAc(m)"
                />
                <Button
                  icon="pi pi-clipboard"
                  class="p-button-text p-button-rounded p-button-sm mesaj-eylem-btn"
                  :title="t('calisma.sohbetGorevOlustur')"
                  :aria-label="t('calisma.sohbetGorevOlustur')"
                  data-test="sohbet-calisma-gorev"
                  @click="calismaGorevDialogAc(m)"
                />
                <Button
                  icon="pi pi-bell"
                  class="p-button-text p-button-rounded p-button-sm mesaj-eylem-btn"
                  :title="t('sohbet.hatirlaticiOlustur')"
                  :aria-label="t('sohbet.hatirlaticiOlustur')"
                  @click="hatirlaticiDialogAc(m)"
                />
                <Button
                  v-if="adminMi"
                  icon="pi pi-trash"
                  class="p-button-text p-button-rounded p-button-sm mesaj-sil-btn"
                  :title="t('sohbet.mesajSil')"
                  :aria-label="t('sohbet.mesajSil')"
                  @click="mesajSil(m)"
                />
              </div>
            </div>
            <div class="mesaj-icerik">
              <template v-if="m.tur === 'SESLI' && guvenliDosyaUrl(m.dosyaUrl)">
                <div class="sesli-mesaj">
                  <i
                    class="pi pi-microphone sesli-ikon"
                    aria-hidden="true"
                  />
                  <audio
                    class="sesli-player"
                    controls
                    preload="metadata"
                    :src="guvenliDosyaUrl(m.dosyaUrl)"
                    :aria-label="t('sohbet.sesliMesaj')"
                  />
                  <span
                    v-if="m.sesSuresiMs"
                    class="sesli-sure"
                  >{{ formatSure(m.sesSuresiMs) }}</span>
                </div>
              </template>
              <template v-else-if="guvenliDosyaUrl(m.dosyaUrl)">
                <a
                  :href="guvenliDosyaUrl(m.dosyaUrl)"
                  target="_blank"
                  rel="noopener noreferrer"
                  class="mesaj-dosya"
                >
                  <img
                    v-if="resimMi(m.dosyaUrl)"
                    :src="guvenliDosyaUrl(m.dosyaUrl)"
                    class="mesaj-gorsel"
                    :alt="t('sohbet.paylasilanGorsel')"
                  >
                  <span v-else><i class="pi pi-paperclip" /> {{ m.mesaj || t('sohbet.dosya') }}</span>
                </a>
              </template>
              <template v-if="m.mesaj && !(guvenliDosyaUrl(m.dosyaUrl) && !resimMi(m.dosyaUrl))">
                {{ m.mesaj }}
              </template>
            </div>
            <div
              v-if="m.id && okuyanSayisi(m) > 0"
              class="mesaj-alt"
            >
              <button
                type="button"
                class="goruldu-btn"
                :aria-label="`${t('sohbet.okuyanlar')}: ${t('sohbet.goruldu', { n: okuyanSayisi(m) })}`"
                @click="okuyanlariAc(m)"
              >
                <i
                  class="pi pi-eye"
                  aria-hidden="true"
                /> {{ t('sohbet.goruldu', { n: okuyanSayisi(m) }) }}
              </button>
            </div>
            <div
              v-if="mesajGorevleri(m).length || mesajCalismaGorevleri(m).length || mesajHatirlaticilari(m).length"
              class="mesaj-cipler"
            >
              <span
                v-for="g in mesajGorevleri(m)"
                :key="`g-${g.baglantiId || g.gorevId}`"
                class="mesaj-cip"
              >
                <i
                  class="pi pi-list-check"
                  aria-hidden="true"
                /> {{ g.baslik }} · {{ gorevDurumEtiketi(g.durum) }}
              </span>
              <RouterLink
                v-for="cg in mesajCalismaGorevleri(m)"
                :key="`cg-${cg.id}`"
                :to="{ path: '/calisma', query: { gorev: cg.id } }"
                class="mesaj-cip mesaj-cip--link"
                data-test="sohbet-calisma-gorev-link"
              >
                <i
                  class="pi pi-clipboard"
                  aria-hidden="true"
                /> {{ cg.baslik }} · {{ t('calisma.goreviAc') }}
              </RouterLink>
              <span
                v-for="h in mesajHatirlaticilari(m)"
                :key="`h-${h.baglantiId || h.hatirlaticiId}`"
                class="mesaj-cip"
              >
                <i
                  class="pi pi-bell"
                  aria-hidden="true"
                /> {{ h.baslik }}
              </span>
            </div>
          </div>
          <button
            v-if="enAltaGoster"
            type="button"
            class="en-alta-btn"
            data-test="sohbet-en-alta"
            :aria-label="t('sohbet.enAltaIn')"
            @click="enAltaIn"
          >
            <i
              class="pi pi-arrow-down"
              aria-hidden="true"
            />
            <span>{{ t('sohbet.enAltaIn') }}</span>
          </button>
        </div>

        <div
          class="yaziyor-gosterge"
          aria-live="polite"
        >
          <span v-if="yaziyorKullanici">{{ yaziyorKullanici }} {{ t('sohbet.yaziyor') }}</span>
        </div>
        <div
          v-if="duyuruKilitli"
          class="duyuru-bilgi"
          role="status"
        >
          <i
            class="pi pi-megaphone"
            aria-hidden="true"
          /> {{ t('sohbet.duyuruYazmaKisitli') }}
        </div>
        <div
          v-if="sesKaydediyor || sesGonderiliyor"
          class="ses-kayit-cubugu"
          role="status"
          aria-live="polite"
        >
          <template v-if="sesKaydediyor">
            <span
              class="ses-kayit-nokta"
              aria-hidden="true"
            />
            <span class="ses-kayit-metin">{{ t('sohbet.sesKayitSuruyor') }} · {{ formatSure(sesKayitSuresi) }}</span>
            <Button
              icon="pi pi-times"
              class="p-button-text p-button-sm"
              :title="t('sohbet.sesKayitIptal')"
              :aria-label="t('sohbet.sesKayitIptal')"
              @click="sesKaydiniIptalEt"
            />
            <Button
              icon="pi pi-send"
              :label="t('sohbet.sesKayitDurdur')"
              :aria-label="t('sohbet.sesKayitDurdur')"
              class="p-button-sm"
              @click="sesKaydiniBitirVeGonder"
            />
          </template>
          <template v-else>
            <i
              class="pi pi-spin pi-spinner"
              aria-hidden="true"
            />
            <span class="ses-kayit-metin">{{ t('sohbet.sesGonderiliyor') }}</span>
          </template>
        </div>
        <div
          v-else
          class="mesaj-giris"
          :class="{ 'duyuru-kilitli': duyuruKilitli }"
        >
          <Button
            icon="pi pi-paperclip"
            class="p-button-text"
            :title="t('sohbet.dosyaGorselPaylas')"
            :aria-label="t('sohbet.dosyaGorselPaylas')"
            :disabled="gonderiliyor || duyuruKilitli"
            @click="sohbetDosyaInput.click()"
          />
          <input
            ref="sohbetDosyaInput"
            type="file"
            hidden
            :disabled="duyuruKilitli"
            @change="sohbetDosyaYukle"
          >
          <InputText
            v-model="yeniMesaj"
            :placeholder="t('sohbet.mesajPlaceholder')"
            class="mesaj-input"
            maxlength="4000"
            :disabled="gonderiliyor || duyuruKilitli"
            @keyup.enter="gonder"
            @input="yaziyorGonder"
          />
          <label
            class="ic-not-secim"
            :title="t('sohbet.icNotAciklama')"
          >
            <input
              v-model="icNot"
              type="checkbox"
              :disabled="gonderiliyor || duyuruKilitli"
            >
            <span>{{ t('sohbet.icNot') }}</span>
          </label>
          <Button
            icon="pi pi-microphone"
            class="p-button-text ses-btn"
            :title="t('sohbet.sesKaydet')"
            :aria-label="t('sohbet.sesKaydet')"
            :disabled="gonderiliyor || duyuruKilitli"
            @click="sesKaydiniBaslat"
          />
          <Button
            icon="pi pi-send"
            :label="t('sohbet.gonder')"
            :aria-label="t('sohbet.gonder')"
            class="gonder-btn"
            :class="{ 'duyuru-kilitli-btn': duyuruKilitli }"
            :aria-disabled="duyuruKilitli || undefined"
            :tabindex="duyuruKilitli ? -1 : 0"
            :loading="gonderiliyor"
            :disabled="gonderiliyor || !yeniMesaj.trim()"
            @click="gonder"
          />
        </div>
      </div>
    </div>

    <!-- AI Modu -->
    <template v-else>
      <div
        ref="mesajKutusu"
        class="mesaj-kutusu ai-mesaj-kutusu"
        role="log"
        aria-live="polite"
        aria-relevant="additions"
        :aria-busy="aiYukleniyor ? 'true' : 'false'"
        :aria-label="t('sohbet.aiAsistan')"
        @scroll.passive="mesajKutusuKaydirildi"
      >
        <EmptyState
          v-if="(!aiMesajlar || !aiMesajlar.length)"
          class="ai-bos-durum"
          icon="pi pi-sparkles"
          :message="t('sohbet.aiBaslik')"
          :sub-message="t('sohbet.aiAciklama')"
        />
        <div
          v-for="m in aiMesajlar"
          :key="m.id"
          class="mesaj"
          :class="{ kendi: m.rol === 'user', 'ai-cevap': m.rol === 'ai' }"
          :data-ai-mesaj-id="m.id"
        >
          <div class="mesaj-ust">
            <strong>
              <i :class="m.rol === 'user' ? 'pi pi-user' : 'pi pi-sparkles'" />
              {{ m.rol === 'user' ? t('sohbet.siz') : t('sohbet.raspelAi') }}
            </strong>
            <span class="mesaj-zaman">{{ formatZaman(m.zaman) }}</span>
          </div>
          <div class="mesaj-icerik">
            <p>{{ m.metin }}</p>

            <p
              v-if="m.maliyetUyarisi"
              class="ai-maliyet-uyari"
              role="status"
            >
              <i
                class="pi pi-info-circle"
                aria-hidden="true"
              /> {{ m.maliyetUyarisi }}
            </p>

            <div
              v-if="m.tabloVerisi && m.tabloVerisi.length"
              class="ai-tablo-wrapper"
            >
              <table class="ai-tablo">
                <thead>
                  <tr>
                    <th
                      v-for="(val, key) in m.tabloVerisi[0]"
                      :key="key"
                    >
                      {{ formatTabloBaslik(key) }}
                    </th>
                  </tr>
                </thead>
                <tbody>
                  <tr
                    v-for="(row, rIndex) in m.tabloVerisi"
                    :key="rIndex"
                  >
                    <td
                      v-for="(val, key) in row"
                      :key="key"
                    >
                      {{ val }}
                    </td>
                  </tr>
                </tbody>
              </table>
            </div>

            <div
              v-if="m.grafikTipi && m.grafikTipi !== 'none' && m.grafikVerisi"
              class="ai-grafik"
            >
              <component
                :is="grafikBileseni(m.grafikTipi)"
                :data="m.grafikVerisi"
                :options="aiGrafikOptions"
              />
            </div>

            <div
              v-else-if="m.grafikVerisi && m.grafikVerisi.labels"
              class="ai-rozet-grid"
            >
              <div
                v-for="(lbl, lIdx) in m.grafikVerisi.labels"
                :key="lIdx"
                class="ai-rozet"
              >
                <span>{{ lbl }}</span>
                <strong>{{ m.grafikVerisi.datasets?.[0]?.data?.[lIdx] }}{{ rozetBirimi(m) }}</strong>
              </div>
            </div>
          </div>
        </div>
        <div
          v-if="aiYukleniyor"
          class="ai-loading"
        >
          <i class="pi pi-spin pi-spinner" /> {{ t('sohbet.aiAnaliz') }}
        </div>
        <button
          v-if="enAltaGoster"
          type="button"
          class="en-alta-btn"
          data-test="sohbet-en-alta"
          :aria-label="t('sohbet.enAltaIn')"
          @click="enAltaIn"
        >
          <i
            class="pi pi-arrow-down"
            aria-hidden="true"
          />
          <span>{{ t('sohbet.enAltaIn') }}</span>
        </button>
      </div>

      <div class="mesaj-giris">
        <InputText
          v-model="yeniMesaj"
          :placeholder="t('sohbet.aiPlaceholder')"
          class="mesaj-input"
          maxlength="4000"
          :readonly="aiYukleniyor"
          @keyup.enter="gonder"
        />
        <Button
          icon="pi pi-sparkles"
          :label="t('sohbet.sor')"
          :aria-label="t('sohbet.sor')"
          class="gonder-btn"
          :loading="gonderiliyor || aiYukleniyor"
          :disabled="aiYukleniyor || !yeniMesaj.trim()"
          @click="gonder"
        />
      </div>
    </template>

    <!-- Yeni Oda Dialog -->
    <AppDialog
      v-model:visible="odaDialogAc"
      :header="t('sohbet.yeniOdaBaslik')"
      size="sm"
    >
      <div class="ajanda-form">
        <div class="field">
          <label>{{ t('sohbet.odaAdiZorunlu') }}</label>
          <InputText
            v-model="odaForm.ad"
            :placeholder="t('sohbet.odaAdiPlaceholder')"
            maxlength="100"
            class="w-full"
          />
        </div>
        <div class="field">
          <label>{{ t('common.description') }}</label>
          <InputText
            v-model="odaForm.aciklama"
            :placeholder="t('sohbet.aciklamaPlaceholder')"
            maxlength="300"
            class="w-full"
          />
        </div>
        <div class="field">
          <label>{{ t('sohbet.uyelerSec') }}</label>
          <MultiSelect
            v-model="odaForm.uyeIdleri"
            :options="kullanicilar"
            option-label="displayName"
            option-value="id"
            filter
            display="chip"
            :placeholder="t('sohbet.uyeEkle')"
            class="w-full"
          />
        </div>
        <div class="field ozel-kanal-alan">
          <InputSwitch v-model="odaForm.ozel" />
          <div>
            <label class="ozel-kanal-etiket">{{ t('sohbet.ozelKanal') }}</label>
            <small>{{ t('sohbet.ozelKanalAciklama') }}</small>
          </div>
        </div>
        <div
          class="field ozel-kanal-alan"
        >
          <InputSwitch
            v-model="odaForm.duyuruModu"
            input-id="oda-duyuru-modu"
          />
          <div>
            <label
              class="ozel-kanal-etiket"
              for="oda-duyuru-modu"
            >{{ t('sohbet.duyuruKanali') }}</label>
            <small>{{ t('sohbet.duyuruKanaliAciklama') }}</small>
          </div>
        </div>
      </div>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          class="p-button-text"
          @click="odaDialogAc = false"
        />
        <Button
          :label="t('sohbet.olustur')"
          icon="pi pi-check"
          :loading="odaKaydediliyor"
          @click="odaOlustur"
        />
      </template>
    </AppDialog>

    <!-- Oda Düzenle Dialog -->
    <AppDialog
      v-model:visible="duzenleDialogAc"
      :header="t('sohbet.odaDuzenle')"
      size="sm"
    >
      <div class="ajanda-form">
        <div class="field">
          <label>{{ t('sohbet.odaAdiZorunlu') }}</label>
          <InputText
            v-model="duzenleForm.ad"
            maxlength="100"
            class="w-full"
          />
        </div>
        <div class="field">
          <label>{{ t('common.description') }}</label>
          <InputText
            v-model="duzenleForm.aciklama"
            maxlength="300"
            class="w-full"
          />
        </div>
        <div class="field ozel-kanal-alan">
          <InputSwitch v-model="duzenleForm.ozel" />
          <div>
            <label class="ozel-kanal-etiket">{{ t('sohbet.ozelKanal') }}</label>
            <small>{{ t('sohbet.ozelKanalAciklama') }}</small>
          </div>
        </div>
        <div
          v-if="adminMi || odaYoneticisiMi(seciliOda)"
          class="field ozel-kanal-alan"
        >
          <InputSwitch
            v-model="duzenleForm.duyuruModu"
            input-id="oda-duzenle-duyuru"
          />
          <div>
            <label
              class="ozel-kanal-etiket"
              for="oda-duzenle-duyuru"
            >{{ t('sohbet.duyuruKanali') }}</label>
            <small>{{ t('sohbet.duyuruKanaliAciklama') }}</small>
          </div>
        </div>
      </div>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          class="p-button-text"
          @click="duzenleDialogAc = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="duzenleKaydediliyor"
          @click="odaDuzenleKaydet"
        />
      </template>
    </AppDialog>

    <!-- Üye Yönetim Dialog -->
    <AppDialog
      v-model:visible="uyeDialogAc"
      :header="t('sohbet.odaUyeleri')"
      size="sm"
    >
      <div class="uye-listesi">
        <div
          v-for="u in (seciliOda?.uyeler || [])"
          :key="u.kullaniciId"
          class="uye-satir"
        >
          <i class="pi pi-user" />
          <span>{{ u.kullaniciAd || ('#' + u.kullaniciId) }}</span>
          <button
            v-if="u.kullaniciId !== kendiId"
            class="uye-cikar"
            :title="t('sohbet.cikar')"
            @click="uyeCikar(u.kullaniciId)"
          >
            <i class="pi pi-times" />
          </button>
        </div>
      </div>
      <div class="uye-ekle">
        <Dropdown
          v-model="eklenecekKullaniciId"
          :options="eklenecekKullanicilar"
          option-label="displayName"
          option-value="id"
          filter
          :placeholder="t('sohbet.uyeEkle')"
          class="uye-dropdown"
        />
        <Button
          icon="pi pi-plus"
          class="p-button-sm"
          :title="t('sohbet.ekle')"
          :aria-label="t('sohbet.ekle')"
          @click="uyeEkle"
        />
      </div>
      <template #footer>
        <Button
          :label="t('common.close')"
          class="p-button-text"
          @click="uyeDialogAc = false"
        />
      </template>
    </AppDialog>

    <SohbetOkuyanlarDialog
      v-model:visible="okuyanlarDialogAc"
      :okuyanlar="okuyanlarListe"
      :yukleniyor="okuyanlarYukleniyor"
      :mesaj-ozet="okuyanlarMesajOzet"
    />

    <SohbetGorevDialog
      v-model:visible="gorevDialogGorunur"
      :mesaj="gorevMesaj"
      :kullanicilar="kullanicilar"
      :kullanici-id="gorevVarsayilanKullaniciId"
      :kaydediliyor="gorevKaydediliyor"
      @kaydet="gorevKaydet"
    />

    <CalismaGorevDialog
      v-model:visible="calismaGorevDialogGorunur"
      :sohbet-mesaj="calismaGorevMesaj"
      :sohbet-modu="true"
      :kullanicilar="kullanicilar"
      :departmanlar="calismaDepartmanlar"
      :kaydediliyor="calismaGorevKaydediliyor"
      :varsayilan-sorumlu="kendiId"
      @kaydet="calismaGorevKaydet"
    />

    <SohbetHatirlaticiDialog
      v-model:visible="hatirlaticiDialogGorunur"
      :mesaj="hatirlaticiMesaj"
      :kullanici-id="kendiId"
      :kaydediliyor="hatirlaticiKaydediliyor"
      @kaydet="hatirlaticiKaydet"
    />

    <SohbetAramaPaneli
      v-model:visible="aramaDialogGorunur"
      :oda-id="seciliOdaId"
      :kullanicilar="kullanicilar"
      @sec="aramaSonucunaGit"
      @hata="aramaHatasiGoster"
    />

    <SohbetDosyaMerkezi
      v-model:visible="dosyaMerkeziGorunur"
      :odalar="odalar"
    />

    <SohbetBaglantilarDialog
      v-model:visible="baglantilarDialogGorunur"
      :oda-id="seciliOdaId"
      :kullanici-id="kendiId"
      @veri="baglantiVerisiGuncelle"
      @gorev-guncellendi="baglantiGoreviGuncelle"
    />
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onUnmounted, nextTick, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { unwrapList } from '../api/utils/unwrap.js'
import { useAuthStore } from '../stores/authStore.js'
import { sohbetAPI, sohbetOdaAPI, sohbetEkAPI, aiConfigAPI, kullaniciAPI, calismaAPI } from '../api/index.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { useHareketAzaltma } from '../composables/useHareketAzaltma.js'
import { useConfirm } from 'primevue/useconfirm'
import { useI18n } from 'vue-i18n'
import AppDialog from '../components/AppDialog.vue'
import AppSegment from '../components/AppSegment.vue'
import EmptyState from '../components/EmptyState.vue'
import SkeletonLoader from '../components/SkeletonLoader.vue'
import SohbetSabitBar from '../components/sohbet/SohbetSabitBar.vue'
import SohbetOkuyanlarDialog from '../components/sohbet/SohbetOkuyanlarDialog.vue'
import SohbetGorevDialog from '../components/sohbet/SohbetGorevDialog.vue'
import CalismaGorevDialog from '../components/calisma/CalismaGorevDialog.vue'
import SohbetHatirlaticiDialog from '../components/sohbet/SohbetHatirlaticiDialog.vue'
import SohbetAramaPaneli from '../components/sohbet/SohbetAramaPaneli.vue'
import SohbetDosyaMerkezi from '../components/sohbet/SohbetDosyaMerkezi.vue'
import SohbetBaglantilarDialog from '../components/sohbet/SohbetBaglantilarDialog.vue'
import { formatSure, guvenliBaglamUrl } from '../components/sohbet/sohbetYardimci.js'
import { Bar, Doughnut, Line } from 'vue-chartjs'
import {
  Chart as ChartJS,
  Title,
  Tooltip,
  Legend,
  BarElement,
  CategoryScale,
  LinearScale,
  ArcElement,
  PointElement,
  LineElement
} from 'chart.js'

ChartJS.register(Title, Tooltip, Legend, BarElement, CategoryScale, LinearScale, ArcElement, PointElement, LineElement)

const aiGrafikOptions = {
  responsive: true,
  maintainAspectRatio: false,
  plugins: { legend: { position: 'bottom' } }
}
const grafikBileseni = (tip) => ({ bar: Bar, doughnut: Doughnut, line: Line }[tip] || Bar)

const authStore = useAuthStore()
const toastBildirim = useToastBildirim()
const { azaltHareket } = useHareketAzaltma()
const confirm = useConfirm()
const { t, locale } = useI18n()
const route = useRoute()
const router = useRouter()

// Faz 8: AI finansal verileri okuyabildigi icin DRIVER rolune kapali.
// (Backend'de de ayni uc @PreAuthorize ile korunuyor.)
const kullaniciRolu = computed(() => String(authStore?.kullanici?.role || '').toUpperCase())
const aiErisimVar = computed(() => ['ADMIN', 'USER', 'MUHASEBE'].includes(kullaniciRolu.value))
const aktifMod = ref(aiErisimVar.value ? 'ai' : 'ekip')
const aiYapilandirildi = ref(false)
/** AI durum rozetinin erisilebilir adi (mobilde yalnizca nokta gorunur). */
const aiDurumEtiketi = computed(() =>
  aiYapilandirildi.value ? t('sohbet.gercekAi') : t('sohbet.kuralTabanliAi')
)
const modSecenekleri = computed(() =>
  aiErisimVar.value
    ? [
        { label: t('sohbet.aiAsistan'), kisa: t('sohbet.aiKisa'), value: 'ai', icon: 'pi pi-sparkles' },
        { label: t('sohbet.ekipSohbeti'), kisa: t('sohbet.ekipKisa'), value: 'ekip', icon: 'pi pi-comments' }
      ]
    : [{ label: t('sohbet.ekipSohbeti'), kisa: t('sohbet.ekipKisa'), value: 'ekip', icon: 'pi pi-comments' }]
)

const hizliSorular = computed(() => [
  t('sohbet.soruCiro'),
  t('sohbet.soruVade'),
  t('sohbet.soruBakiye'),
  t('sohbet.soruKritikStok'),
  t('sohbet.soruKarliUrun')
])

const mesajlar = ref([])
const odaMesajlar = ref([])
const odalar = ref([])
const seciliOdaId = ref(null)
const aiMesajlar = ref([])
const yeniMesaj = ref('')
const gonderiliyor = ref(false)
const aiYukleniyor = ref(false)
const ocrYukleniyor = ref(false)
const yukleniyor = ref(false)
const odaYukleniyor = ref(false)
const bagli = ref(false)
const mesajKutusu = ref(null)
const dosyaInput = ref(null)
const sohbetDosyaInput = ref(null)
const yaziyorKullanici = ref('')
// Faz 3.3: oda mesajlarında cursor tabanlı "daha eski yükle".
const mesajCursor = ref(null)
const dahaVar = ref(false)
const eskiYukleniyor = ref(false)

const odaDialogAc = ref(false)
const odaKaydediliyor = ref(false)
const odaForm = ref({ ad: '', aciklama: '', ozel: false, duyuruModu: false, uyeIdleri: [] })
const uyeDialogAc = ref(false)
const kullanicilar = ref([])
const eklenecekKullaniciId = ref(null)

// --- Sohbet genisletme durumu ---------------------------------------------
const icNot = ref(false)
const sabitler = ref([])
const vurguluMesajId = ref(null)
const okuyanSayilari = ref({})
const okuyanlarDialogAc = ref(false)
const okuyanlarListe = ref([])
const okuyanlarYukleniyor = ref(false)
const okuyanlarMesaj = ref(null)
const gorevler = ref([])
const hatirlaticilar = ref([])
const gorevDialogGorunur = ref(false)
const gorevMesaj = ref(null)
const gorevKaydediliyor = ref(false)
const calismaGorevDialogGorunur = ref(false)
const calismaGorevMesaj = ref(null)
const calismaGorevKaydediliyor = ref(false)
const calismaGorevleri = ref([])
const calismaDepartmanlar = ref([])
const hatirlaticiDialogGorunur = ref(false)
const hatirlaticiMesaj = ref(null)
const hatirlaticiKaydediliyor = ref(false)
const aramaDialogGorunur = ref(false)
const dosyaMerkeziGorunur = ref(false)
const baglantilarDialogGorunur = ref(false)
const sesKaydediyor = ref(false)
const sesGonderiliyor = ref(false)
const sesKayitSuresi = ref(0)
let medyaKayitci = null
let sesAkis = null
let sesParcalari = []
let sesZamanlayici = null
let sesBaslangic = 0
let sesBitiriliyor = false
let vurguZamanlayici = null
let okunduYenilemeZamanlayici = null

const kendiId = computed(() => authStore?.kullanici?.id)
const adminMi = computed(() => String(authStore?.kullanici?.role || '').toUpperCase() === 'ADMIN')

const seciliOda = computed(() => odalar.value.find((o) => o.id === seciliOdaId.value) || null)
const aktifMesajlar = computed(() => (seciliOdaId.value ? odaMesajlar.value : mesajlar.value))
const eklenecekKullanicilar = computed(() => {
  const mevcut = new Set((seciliOda.value?.uyeler || []).map((u) => u.kullaniciId))
  return kullanicilar.value.filter((k) => !mevcut.has(k.id))
})

const ayniId = (a, b) => a != null && b != null && String(a) === String(b)

const departmanEtiketi = (kod) => {
  const k = String(kod || '').toUpperCase()
  if (k === 'SATIS') return t('sohbet.departmanSatis')
  if (k === 'MUHASEBE') return t('sohbet.departmanMuhasebe')
  if (k === 'DEPO') return t('sohbet.departmanDepo')
  if (k === 'YONETIM') return t('sohbet.departmanYonetim')
  return ''
}

const odaIkonu = (oda) => {
  if (oda?.tur === 'DEPARTMAN') return 'pi pi-sitemap'
  if (oda?.tur === 'KONU') return 'pi pi-link'
  return oda?.ozel ? 'pi pi-lock' : 'pi pi-hashtag'
}

const baglamaGit = (url) => {
  const guvenli = guvenliBaglamUrl(url)
  if (!guvenli) return
  if (router?.push) router.push(guvenli)
  else if (typeof window !== 'undefined') window.location.assign(guvenli)
}

/** Genel sohbet veya oda mesajlarindan gorev/hatirlatici chip'leri. */
const mesajGorevleri = (m) =>
  m?.id == null ? [] : gorevler.value.filter((g) => ayniId(g.mesajId, m.id))
const mesajHatirlaticilari = (m) =>
  m?.id == null ? [] : hatirlaticilar.value.filter((h) => ayniId(h.mesajId, m.id))

const gorevDurumEtiketi = (durum) => {
  if (durum === 'TAMAMLANDI') return t('sohbet.gorevDurumTamamlandi')
  if (durum === 'IPTAL') return t('sohbet.gorevDurumIptal')
  return t('sohbet.gorevDurumBekliyor')
}

const okuyanSayisi = (m) => {
  if (m?.id == null) return 0
  const deger = okuyanSayilari.value?.[m.id] ?? okuyanSayilari.value?.[String(m.id)]
  const sayi = Number(deger ?? m.okuyanSayisi ?? 0)
  return Number.isFinite(sayi) && sayi > 0 ? sayi : 0
}

const okuyanlarMesajOzet = computed(() => {
  const metin = String(okuyanlarMesaj.value?.mesaj || '').trim()
  if (!metin) return okuyanlarMesaj.value?.dosyaUrl ? t('sohbet.dosya') : ''
  return metin.length > 160 ? `${metin.slice(0, 157)}...` : metin
})

const aktifMesajIdler = () =>
  (seciliOdaId.value ? odaMesajlar.value : mesajlar.value)
    .map((m) => m.id)
    .filter((id) => id != null)

const okuyanlariYukle = async (mesajIdler = aktifMesajIdler()) => {
  if (!mesajIdler.length) return
  const odaId = seciliOdaId.value ?? null
  try {
    const r = await sohbetEkAPI.okuyanSayilari(odaId, mesajIdler)
    const veri = r?.data
    if (!veri || typeof veri !== 'object') return
    if ((seciliOdaId.value ?? null) !== odaId) return
    const yeni = { ...okuyanSayilari.value }
    for (const [k, v] of Object.entries(veri)) yeni[k] = Number(v) || 0
    okuyanSayilari.value = yeni
  } catch {
    /* okundu bilgisi ikincil; sessizce gec */
  }
}

const okunduYenilePlanla = () => {
  if (okunduYenilemeZamanlayici) clearTimeout(okunduYenilemeZamanlayici)
  okunduYenilemeZamanlayici = setTimeout(() => {
    okunduYenilemeZamanlayici = null
    okuyanlariYukle()
  }, 300)
}

const okuyanlariAc = async (m) => {
  if (!m?.id) return
  okuyanlarMesaj.value = m
  okuyanlarListe.value = []
  okuyanlarDialogAc.value = true
  okuyanlarYukleniyor.value = true
  try {
    const r = await sohbetEkAPI.okuyanlar(m.id)
    okuyanlarListe.value = Array.isArray(r?.data) ? r.data : []
  } catch {
    toastBildirim.hata(t('sohbet.okuyanlarYuklenemedi'))
  } finally {
    okuyanlarYukleniyor.value = false
  }
}

const sabitlerYukle = async () => {
  const odaId = seciliOdaId.value
  if (!odaId) {
    sabitler.value = []
    return
  }
  try {
    const r = await sohbetEkAPI.sabitler(odaId)
    if (seciliOdaId.value !== odaId) return
    sabitler.value = Array.isArray(r?.data) ? r.data : []
  } catch {
    if (seciliOdaId.value === odaId) sabitler.value = []
  }
}

const sabitMi = (m) =>
  m?.id != null && sabitler.value.some((s) => ayniId(s.mesajId, m.id))

const sabitTemizle = (mesajId) => {
  if (mesajId == null) return
  sabitler.value = sabitler.value.filter((s) => !ayniId(s.mesajId, mesajId))
}

const sabitDegistir = async (m) => {
  if (!seciliOdaId.value || !m?.id) return
  const odaId = seciliOdaId.value
  try {
    if (sabitMi(m)) {
      await sohbetEkAPI.sabitleKaldir(odaId, m.id)
      sabitTemizle(m.id)
    } else {
      const r = await sohbetEkAPI.sabitle(odaId, m.id)
      const pin =
        r?.data && typeof r.data === 'object'
          ? r.data
          : { id: `pin-${m.id}`, mesajId: m.id, mesaj: m.mesaj, dosyaUrl: m.dosyaUrl }
      if (seciliOdaId.value !== odaId) return
      const mesajId = pin.mesajId ?? m.id
      if (!sabitler.value.some((s) => ayniId(s.mesajId, mesajId))) {
        sabitler.value = [...sabitler.value, { ...pin, mesajId }]
      }
    }
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('sohbet.sabitlemeYapilamadi'))
  }
}

const vurguluMu = (m) => m?.id != null && ayniId(vurguluMesajId.value, m.id)

const mesajiVurgula = (id) => {
  if (id == null) return
  vurguluMesajId.value = id
  nextTick(() => {
    const guvenli = String(id).replace(/["\\]/g, '')
    const el = mesajKutusu.value?.querySelector(`[data-mesaj-id="${guvenli}"]`)
    if (el?.scrollIntoView) {
      el.scrollIntoView({ behavior: azaltHareket.value ? 'auto' : 'smooth', block: 'center' })
    }
  })
  if (vurguZamanlayici) clearTimeout(vurguZamanlayici)
  vurguZamanlayici = setTimeout(() => {
    vurguluMesajId.value = null
  }, 2400)
}

/** Hedef mesaj gorunen aralikta degilse eski sayfalari yukleyip arar. */
const mesajHedefineGit = async (id, bulunamadiAnahtari = 'sohbet.sabitMesajBulunamadi') => {
  if (id == null) return
  const varMi = () => aktifMesajlar.value.some((m) => ayniId(m.id, id))
  if (!varMi()) {
    let deneme = 0
    while (!varMi() && dahaVar.value && deneme < 12) {
      await dahaEskiYukle()
      deneme++
    }
  }
  if (varMi()) mesajiVurgula(id)
  else toastBildirim.bilgi(t(bulunamadiAnahtari))
}

const sabiteGit = async (sabit) => {
  const id = sabit?.mesajId ?? sabit?.id
  if (id == null) return
  await mesajHedefineGit(id)
}

const baglantilariYukle = async () => {
  const odaId = seciliOdaId.value ?? null
  try {
    const r = await sohbetEkAPI.baglantilar(odaId)
    if ((seciliOdaId.value ?? null) !== odaId) return
    const veri = r?.data || {}
    gorevler.value = Array.isArray(veri.gorevler) ? veri.gorevler : []
    hatirlaticilar.value = Array.isArray(veri.hatirlaticilar) ? veri.hatirlaticilar : []
  } catch {
    if ((seciliOdaId.value ?? null) === odaId) {
      gorevler.value = []
      hatirlaticilar.value = []
    }
  }
}

const baglantiVerisiGuncelle = ({ odaId, gorevler: gList, hatirlaticilar: hList }) => {
  if ((seciliOdaId.value ?? null) !== (odaId ?? null)) return
  gorevler.value = Array.isArray(gList) ? gList : []
  hatirlaticilar.value = Array.isArray(hList) ? hList : []
}

const baglantiGoreviGuncelle = (guncel) => {
  if (!guncel) return
  const id = guncel.gorevId ?? guncel.id
  const idx = gorevler.value.findIndex((g) => ayniId(g.gorevId ?? g.id, id))
  if (idx >= 0) gorevler.value[idx] = { ...gorevler.value[idx], ...guncel }
}

const gorevVarsayilanKullaniciId = computed(() => kendiId.value ?? null)

const gorevDialogAc = async (m) => {
  if (!m?.id) return
  gorevMesaj.value = m
  gorevDialogGorunur.value = true
  if (!kullanicilar.value.length) await kullanicilariYukle()
}

const gorevKaydet = async (data) => {
  if (!gorevMesaj.value?.id || gorevKaydediliyor.value) return
  const mesajId = gorevMesaj.value.id
  gorevKaydediliyor.value = true
  try {
    const r = await sohbetEkAPI.gorevOlustur(mesajId, data)
    const gorev = r?.data && typeof r.data === 'object' ? r.data : null
    if (gorev) {
      const kayit = { ...gorev, mesajId: gorev.mesajId ?? mesajId }
      const idx = gorevler.value.findIndex((g) => ayniId(g.gorevId ?? g.id, kayit.gorevId ?? kayit.id))
      if (idx >= 0) gorevler.value[idx] = { ...gorevler.value[idx], ...kayit }
      else gorevler.value = [...gorevler.value, kayit]
    }
    gorevDialogGorunur.value = false
    toastBildirim.basarili(t('sohbet.gorevOlusturuldu'))
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('sohbet.gorevOlusturulamadi'))
  } finally {
    gorevKaydediliyor.value = false
  }
}

const mesajCalismaGorevleri = (m) =>
  m?.id == null ? [] : calismaGorevleri.value.filter((g) => ayniId(g.mesajId, m.id))

const calismaDepartmanlariniYukle = async () => {
  if (calismaDepartmanlar.value.length) return
  try {
    const r = await calismaAPI?.departmanlar?.()
    const d = r?.data
    calismaDepartmanlar.value = Array.isArray(d) ? d : Array.isArray(d?.content) ? d.content : []
  } catch {
    calismaDepartmanlar.value = []
  }
}

const calismaGorevDialogAc = async (m) => {
  if (!m?.id) return
  calismaGorevMesaj.value = m
  calismaGorevDialogGorunur.value = true
  if (!kullanicilar.value.length) await kullanicilariYukle()
  await calismaDepartmanlariniYukle()
}

const calismaGorevKaydet = async (data) => {
  const mesaj = calismaGorevMesaj.value
  if (!mesaj?.id || calismaGorevKaydediliyor.value) return
  calismaGorevKaydediliyor.value = true
  try {
    const govde = {
      baslik: data?.baslik || '',
      aciklama: data?.aciklama || '',
      sorumluKullaniciId: data?.sorumluKullaniciId ?? null,
      departmanId: data?.departmanId ?? null,
      oncelik: data?.oncelik || 'ORTA',
      sonTeslimTarihi: data?.sonTeslimTarihi || null,
      onayGerekli: data?.onayGerekli === true
    }
    const r = await calismaAPI.sohbettenGorev(mesaj.id, govde)
    const gorev = r?.data && typeof r.data === 'object' ? r.data : {}
    if (gorev.id != null) {
      calismaGorevleri.value = [
        ...calismaGorevleri.value.filter((g) => !ayniId(g.id, gorev.id)),
        { id: gorev.id, baslik: gorev.baslik || govde.baslik, mesajId: mesaj.id }
      ]
    }
    calismaGorevDialogGorunur.value = false
    toastBildirim.basarili(t('calisma.sohbetGorevOlusturuldu'))
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('calisma.sohbetGorevOlusturulamadi'))
  } finally {
    calismaGorevKaydediliyor.value = false
  }
}

const hatirlaticiDialogAc = (m) => {
  if (!m?.id) return
  hatirlaticiMesaj.value = m
  hatirlaticiDialogGorunur.value = true
}

const hatirlaticiKaydet = async (payload) => {
  if (!hatirlaticiMesaj.value?.id || hatirlaticiKaydediliyor.value) return
  const mesajId = hatirlaticiMesaj.value.id
  const zaman = payload?.hatirlatmaZamani
  const zamanMs = zaman ? new Date(zaman).getTime() : NaN
  if (!Number.isFinite(zamanMs) || zamanMs <= Date.now()) {
    toastBildirim.uyari(t('sohbet.hatirlaticiGecmis'))
    return
  }
  hatirlaticiKaydediliyor.value = true
  try {
    const r = await sohbetEkAPI.hatirlaticiOlustur(mesajId, {
      baslik: payload.baslik,
      hatirlatmaZamani: zaman,
      kullaniciId: payload.kullaniciId ?? kendiId.value ?? null
    })
    const hatirlatici = r?.data && typeof r.data === 'object' ? r.data : null
    if (hatirlatici) {
      const kayit = { ...hatirlatici, mesajId: hatirlatici.mesajId ?? mesajId }
      const varMi = hatirlaticilar.value.some((h) =>
        ayniId(h.hatirlaticiId ?? h.baglantiId, kayit.hatirlaticiId ?? kayit.baglantiId)
      )
      if (!varMi) hatirlaticilar.value = [...hatirlaticilar.value, kayit]
    }
    hatirlaticiDialogGorunur.value = false
    toastBildirim.basarili(t('sohbet.hatirlaticiOlusturuldu'))
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('sohbet.hatirlaticiOlusturulamadi'))
  } finally {
    hatirlaticiKaydediliyor.value = false
  }
}

const aramaAc = async () => {
  aramaDialogGorunur.value = true
  if (!kullanicilar.value.length) await kullanicilariYukle()
}

const aramaHatasiGoster = (mesaj) => {
  if (mesaj) toastBildirim.uyari(mesaj)
}

const dosyaMerkeziAc = () => {
  dosyaMerkeziGorunur.value = true
}

const baglantilarAc = () => {
  baglantilarDialogGorunur.value = true
}

const aramaSonucunaGit = async (sonuc) => {
  if (!sonuc?.id) return
  aktifMod.value = 'ekip'
  if (sonuc.odaId != null) {
    const oda = odalar.value.find((o) => ayniId(o.id, sonuc.odaId))
    if (!oda) {
      toastBildirim.hata(t('sohbet.odaBulunamadi'))
      return
    }
    if (!ayniId(seciliOdaId.value, oda.id)) await odaSec(oda)
    else if (!odaMesajlar.value.some((m) => ayniId(m.id, sonuc.id))) await odaMesajlariYukle(oda.id)
  } else {
    if (seciliOdaId.value !== null) await genelSec()
    else if (!mesajlar.value.some((m) => ayniId(m.id, sonuc.id))) await yukle()
  }
  await mesajHedefineGit(sonuc.id, 'sohbet.aramaSonucuBulunamadi')
}

const odaQueryUygula = async () => {
  let odaParam = route?.query?.oda
  if (odaParam == null && typeof window !== 'undefined') {
    try {
      odaParam = new URLSearchParams(window.location.search).get('oda')
    } catch {
      odaParam = null
    }
  }
  if (odaParam == null || odaParam === '') return
  const raw = Array.isArray(odaParam) ? odaParam[0] : odaParam
  try {
    if (router?.replace) {
      const yeniQuery = { ...(route?.query || {}) }
      delete yeniQuery.oda
      await router.replace({ path: route?.path || '/sohbet', query: yeniQuery })
    } else if (typeof window !== 'undefined') {
      const url = new URL(window.location.href)
      url.searchParams.delete('oda')
      window.history.replaceState({}, '', url.pathname + url.search + url.hash)
    }
  } catch {
    /* query temizlenemezse akis devam eder */
  }
  const id = Number(raw)
  if (!Number.isFinite(id)) {
    toastBildirim.hata(t('sohbet.odaBulunamadi'))
    return
  }
  const oda = odalar.value.find((o) => Number(o.id) === id)
  if (!oda) {
    toastBildirim.hata(t('sohbet.odaBulunamadi'))
    return
  }
  aktifMod.value = 'ekip'
  await odaSec(oda)
}

let stompClient = null
let subscription = null
let silSubscription = null
let rozetSubscription = null
let odaSilBildirimSubscription = null
let genelOkunduSubscription = null
let odaSubscription = null
let odaSilSubscription = null
let yaziyorSubscription = null
let sabitlemeSubscription = null
let okunduSubscription = null
let yaziyorZamanlayici = null
let yaziyorGizlemeZamanlayici = null

const formatZaman = (t) => {
  if (!t) return ''
  const d = new Date(t)
  if (isNaN(d.getTime())) return ''
  // Faz 8: tarih de arayuz diline uyar (onceden sabit tr-TR idi).
  return d.toLocaleString(locale.value === 'en' ? 'en-GB' : 'tr-TR', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit'
  })
}

/** Yerel listeye mesajı (id'ye göre tekrarı önleyerek) ekler ve kaydırır. */
const mesajEkle = (hedefRef, m, zorla = false) => {
  if (!hedefRef || !hedefRef.value || !m) return
  if (m.id != null && hedefRef.value.some((x) => x.id === m.id)) return
  hedefRef.value.push(m)
  kaydir(zorla)
}

/** Yalnızca ADMIN mesaj silebilir. Genel sohbet veya oda mesajı silinir. */
const mesajSil = (m) => {
  if (!m?.id) return
  confirm.require({
    message: t('common.silmeOnayMesaji'),
    header: t('common.silmeOnayi'),
    icon: 'pi pi-exclamation-triangle',
    rejectProps: { label: t('common.vazgec'), severity: 'secondary', outlined: true, size: 'small' },
    acceptProps: { label: t('common.evetSil'), severity: 'danger', size: 'small' },
    accept: async () => {
      try {
        if (seciliOdaId.value) {
          await sohbetOdaAPI.mesajSil(seciliOdaId.value, m.id)
          odaMesajlar.value = odaMesajlar.value.filter((x) => x.id !== m.id)
          sabitTemizle(m.id)
        } else {
          await sohbetAPI.mesajSil(m.id)
          mesajlar.value = mesajlar.value.filter((x) => x.id !== m.id)
          sabitTemizle(m.id)
        }
      } catch (err) {
        toastBildirim.hata(err?.response?.data?.message || t('sohbet.mesajSilinemedi'))
      }
    }
  })
}

const formatTabloBaslik = (key) => {  const map = {
    sira: '#',
    musteri: t('sohbet.musteri'),
    ciro: t('sohbet.toplamCiro'),
    faturaNo: t('sohbet.faturaNo'),
    cari: t('sohbet.cariHesap'),
    vade: t('sohbet.vadeTarihi'),
    tur: t('sohbet.islemTuru'),
    tutar: t('common.amount'),
    hesap: t('sohbet.hesapAdi'),
    bakiye: t('sohbet.bakiye'),
    stok: t('sohbet.urun'),
    miktar: t('sohbet.miktar'),
    durum: t('common.status'),
    maliyet: t('sohbet.maliyet'),
    satis: t('sohbet.satisFiyati'),
    marj: t('sohbet.karMarji'),
    // Faz 8: backend `marjYuzde` gonderiyordu; baslikta ham anahtar gorunuyordu.
    marjYuzde: t('sohbet.karMarji')
  }
  return map[key] || key
}

/**
 * Rozet birimi. Onceden her deger `₺` ile gosteriliyordu; stok adetleri ve
 * yuzdeler de para birimi gibi gorunuyordu. Intent'e gore birim secilir.
 */
const rozetBirimi = (m) => {
  if (m?.intent === 'KARLILIK') return ' %'
  if (m?.intent === 'STOK_DURUM') return ''
  return ' ₺'
}

/** Dibe yapisik sayilmak icin kalan mesafe esigi (px). */
const DIPTE_ESIK = 56

/** Kullanici mesaj kutusunun dibine yakin mi? */
const dipteMiHesapla = (el) =>
  !el || el.scrollHeight - el.scrollTop - el.clientHeight <= DIPTE_ESIK

const dibeYapisik = ref(true)

/** AI cevabinda uzun-cevap politikasi devrede mi (bas sabit, takip durdu)? */
const aiUzunCevap = ref(false)

/**
 * Kullanici takibi acikca istedi mi ("En alta in" veya elle dibe kaydirma).
 * Akis yeniden baslayana kadar cevabin basi sabitlenmez; boylece uzun cevap
 * sirasinda dibe inildiginde sonraki token'larda takip gercekten surer.
 */
const aiTakipZorlandi = ref(false)

/**
 * Kullanici mesaj kutusunu elle kaydirdiginda "dipte" durumunu gunceller.
 * Programatik kaydirmalar da scroll olayi uretir; sonuc ayni hesaba cikar.
 *
 * Uzun AI cevabinda bas sabitlenmisti (aiUzunCevap) ve kullanici yeniden dibe
 * geldiyse kilit kalkar; aksi halde sonraki token'da cevap tekrar basa
 * zipkalanir ve "En alta in" ise yaramaz. Programatik bas-sabitleme dibe
 * gitmedigi icin bu kosul yalnizca gercek kullanici donusunde tetiklenir.
 */
const mesajKutusuKaydirildi = () => {
  const el = mesajKutusu.value
  if (!el) return
  dibeYapisik.value = dipteMiHesapla(el)
  if (!dibeYapisik.value || aktifMod.value !== 'ai' || !aiUzunCevap.value) return
  aiUzunCevap.value = false
  aiTakipZorlandi.value = true
}

/** Kullanici dipte degilken (ozellikle uzun AI cevabi akarken) gorunur. */
const enAltaGoster = computed(
  () => !dibeYapisik.value && (aktifMesajlar.value.length > 0 || aiMesajlar.value.length > 0)
)

let kaydirIstegi = null

/** Gercek kaydirma: kare basina tek kez, rAF icinde uygulanir. */
const kaydirUygula = () => {
  kaydirIstegi = null
  const el = mesajKutusu.value
  if (!el) return
  el.scrollTop = el.scrollHeight
  dibeYapisik.value = true
}

const kaydirPlanla = () => {
  if (kaydirIstegi !== null) return
  kaydirIstegi = typeof requestAnimationFrame === 'function'
    ? requestAnimationFrame(kaydirUygula)
    : setTimeout(kaydirUygula, 0)
}

/**
 * Mesaj kutusunu kaydırır.
 *
 * Karar DOM guncellenmeden ONCE, mevcut `dibeYapisik || zorla` uzerinden
 * verilir; nextTick sonrasi rAF tek karede kaydirir. Boylece yeni mesajda
 * scrollHeight buyudugu icin "dipte degil" sanilip kaydirmanin atlanmasi
 * engellenir.
 */
const kaydir = (zorla = false) => {
  if (!zorla && !dibeYapisik.value) return
  if (zorla) dibeYapisik.value = true
  nextTick(kaydirPlanla)
}

/** "En alta in" dugmesi: acik tercihle en alta kaydirir. */
const enAltaIn = () => {
  // Acik tercih: uzun-cevap kilidi kalkar, sonraki token'larda takip surer.
  aiUzunCevap.value = false
  aiTakipZorlandi.value = true
  kaydir(true)
}

/** Son AI cevabinin DOM elemani (uzunluk olcumu ve bas sabitleme icin). */
const sonAiMesajiBul = () => {
  const el = mesajKutusu.value
  if (!el || aktifMod.value !== 'ai') return null
  const son = aiMesajlar.value[aiMesajlar.value.length - 1]
  if (!son || son.rol !== 'ai') return null
  const guvenli = String(son.id).replace(/["\\]/g, '')
  return el.querySelector(`[data-ai-mesaj-id="${guvenli}"]`)
}

/**
 * Icerik yuksekligi degistikten sonra (token, tablo, grafik, mesaj ekleme)
 * kaydirma kararini verir:
 *  - Kullanici dipteyse ve yeni AI cevabi viewport'a sigiyorsa altta kalir.
 *  - Cevap viewport'tan uzunsa cevabin BASI gorunur sabitlenir; otomatik
 *    takip durdurulur ve "En alta in" dugmesi cikar.
 *  - Kullanici takibi acikca istediyse (aiTakipZorlandi) bas sabitlenmez.
 *  - Kullanici dipte degilse mevcut konumu korur (hicbir sey yapilmaz).
 */
const icerikBuyudu = () => {
  const el = mesajKutusu.value
  if (!el || !dibeYapisik.value) return
  if (aktifMod.value === 'ai') {
    if (aiUzunCevap.value) return
    const aiEl = aiTakipZorlandi.value ? null : sonAiMesajiBul()
    if (aiEl) {
      const gorunen = el.clientHeight || 0
      const cevapYuksekligi = aiEl.offsetHeight || 0
      if (gorunen > 0 && cevapYuksekligi > gorunen) {
        const icPay = parseFloat(window.getComputedStyle?.(el)?.paddingTop || '0') || 0
        const cevapUst = aiEl.getBoundingClientRect().top - el.getBoundingClientRect().top
        el.scrollTop = Math.max(0, el.scrollTop + cevapUst - icPay)
        aiUzunCevap.value = true
        dibeYapisik.value = dipteMiHesapla(el)
        return
      }
    }
  }
  kaydirUygula()
}

let icerikIstegi = null

/** Ayni karede birden fazla buyume bildirimini tek kontrole indirger. */
const icerikBuyumePlanla = () => {
  if (icerikIstegi !== null) return
  const calistir = () => {
    icerikIstegi = null
    icerikBuyudu()
  }
  icerikIstegi = typeof requestAnimationFrame === 'function'
    ? requestAnimationFrame(calistir)
    : setTimeout(calistir, 0)
}

let mesajGozlemci = null

/**
 * Mesaj kutusu ve mesaj balonlarini izler. AI tablo/grafik gibi sonradan
 * yukseklik degistiren iceriklerde de takip karari tazelenir.
 */
const mesajGozlemcisiniYenile = () => {
  const el = mesajKutusu.value
  if (mesajGozlemci) {
    mesajGozlemci.disconnect()
    mesajGozlemci = null
  }
  if (!el || typeof ResizeObserver === 'undefined') return
  mesajGozlemci = new ResizeObserver(() => icerikBuyumePlanla())
  mesajGozlemci.observe(el)
  for (const cocuk of el.children) mesajGozlemci.observe(cocuk)
}

const mesajGozlemcisiniBitir = () => {
  if (mesajGozlemci) {
    mesajGozlemci.disconnect()
    mesajGozlemci = null
  }
  if (icerikIstegi !== null) {
    if (typeof cancelAnimationFrame === 'function') cancelAnimationFrame(icerikIstegi)
    else clearTimeout(icerikIstegi)
    icerikIstegi = null
  }
}

const oruntuIptal = (istek) => {
  if (istek === null) return
  if (typeof cancelAnimationFrame === 'function') cancelAnimationFrame(istek)
  else clearTimeout(istek)
}

/** Rozet tazelemesini layout'a bildirir (sidebar 30 sn'lik yoklamayi beklemez). */
const rozetYenile = () => {
  window.dispatchEvent(new CustomEvent('raspel:sohbet-guncelle'))
}

const hizliSoruSor = (soru) => {
  if (aiYukleniyor.value) return
  yeniMesaj.value = soru
  gonder()
}

// Faz 4.2: AI yapılandırılmışsa token token (SSE) akıtır; başarısız olursa
// yapısal (kural tabanlı, grafik/tablo üreten) uca düşer. Kural tabanlı uçta
// LLM olmadığı için akış yalnızca AI yapılandırıldığında anlamlıdır.
let aiYerelSayac = 0

/** AI mesaji: yerel kararli id + reaktif nesne (token mutasyonlari DOM'a akar). */
const aiYeniMesaj = (alanlar) => {
  aiYerelSayac += 1
  return reactive({
    id: `ai-${aiYerelSayac}`,
    zaman: new Date(),
    ...alanlar
  })
}

// Token'lar rAF basina gruplanir: uzun cevaplarda token basina render/scroll
// firtinasi olmaz, DOM metni yine akiskan guncellenir.
const aiSseAkis = (metin, aiMesaj) =>
  new Promise((resolve) => {
    let alindi = false
    let bitti = false
    let tampon = ''
    let zamanlayici = null
    const base = import.meta.env.VITE_API_BASE_URL || '/api'
    const es = new EventSource(`${base}/sohbet/ai-sorgu-stream?soru=${encodeURIComponent(metin)}`)
    const uygula = () => {
      zamanlayici = null
      if (!tampon) return
      aiMesaj.metin += tampon
      tampon = ''
      icerikBuyumePlanla()
    }
    const planla = () => {
      if (zamanlayici !== null) return
      zamanlayici = typeof requestAnimationFrame === 'function'
        ? requestAnimationFrame(uygula)
        : setTimeout(uygula, 16)
    }
    const kapat = (ok) => {
      if (bitti) return
      bitti = true
      if (zamanlayici !== null) oruntuIptal(zamanlayici)
      zamanlayici = null
      if (tampon) {
        aiMesaj.metin += tampon
        tampon = ''
      }
      es.close()
      resolve(ok)
    }
    es.addEventListener('token', (e) => {
      try {
        tampon += JSON.parse(e.data)
        alindi = true
        planla()
      } catch {
        /* tek token atlanır */
      }
    })
    // Sunucu hata olayı ve bağlantı kapanması aynı isimde gelir; token alındıysa başarı.
    es.onerror = () => kapat(alindi)
  })

const aiStreamGonder = async (metin) => {
  // Faz 8: paralel akislar cevaplari karistiriyordu.
  if (aiYukleniyor.value) return
  aiUzunCevap.value = false
  aiTakipZorlandi.value = false
  aiMesajlar.value.push(aiYeniMesaj({ rol: 'user', metin }))
  yeniMesaj.value = ''
  const aiMesaj = aiYeniMesaj({ rol: 'ai', metin: '' })
  aiMesajlar.value.push(aiMesaj)
  // Acik kullanici gonderimi: gecmis yukarida okunuyor olsa da yeni soru ve
  // cevabi gorunur alana gelir (mesajlar en altta baslar).
  kaydir(true)
  aiYukleniyor.value = true

  if (aiYapilandirildi.value && typeof EventSource !== 'undefined') {
    const basarili = await aiSseAkis(metin, aiMesaj)
    if (basarili) {
      aiYukleniyor.value = false
      nextTick(icerikBuyumePlanla)
      return
    }
    // SSE başarısız: yapısal uca düşmek için metni sıfırla.
    aiMesaj.metin = ''
    aiUzunCevap.value = false
  }

  try {
    const res = await sohbetAPI.aiSorgu(metin)
    const data = res.data || {}
    aiMesaj.metin = data.cevapMetni || t('sohbet.hataAi')
    aiMesaj.grafikTipi = data.grafikTipi
    aiMesaj.grafikVerisi = data.grafikVerisi
    aiMesaj.tabloVerisi = data.tabloVerisi
    aiMesaj.intent = data.intent
    aiMesaj.maliyetUyarisi = data.maliyetUyarisi || ''
    aiMesaj.kaynak = data.kaynak || ''
  } catch {
    if (!aiMesaj.metin) aiMesaj.metin = t('sohbet.hataAi')
  } finally {
    aiYukleniyor.value = false
    nextTick(icerikBuyumePlanla)
  }
}

const faturaOku = async (event) => {
  const dosya = event.target.files?.[0]
  if (!dosya) return
  ocrYukleniyor.value = true
  // Onceki uzun cevabin bas-sabitlemesi yeni mesaji gizlemesin.
  aiUzunCevap.value = false
  aiTakipZorlandi.value = false
  try {
    const base64 = await dosyaBase64(dosya)
    const res = await sohbetAPI.aiOcr(base64, dosya.type || 'image/jpeg')
    const sonuc = res.data?.sonuc || ''
    aiMesajlar.value.push(
      aiYeniMesaj({
        rol: 'ai',
        metin: '📄 ' + t('sohbet.okunanFatura') + '\n' + sonuc
      })
    )
    kaydir()
  } catch (err) {
    const mesaj = err?.response?.data?.message || t('sohbet.faturaOkunamadi')
    aiMesajlar.value.push(aiYeniMesaj({ rol: 'ai', metin: mesaj }))
    kaydir()
  } finally {
    ocrYukleniyor.value = false
    if (event.target) event.target.value = ''
  }
}

const dosyaBase64 = (dosya) =>
  new Promise((resolve, reject) => {
    const okuyucu = new FileReader()
    okuyucu.onload = () => {
      const sonuc = okuyucu.result || ''
      const virgul = sonuc.indexOf(',')
      resolve(virgul >= 0 ? sonuc.substring(virgul + 1) : sonuc)
    }
    okuyucu.onerror = reject
    okuyucu.readAsDataURL(dosya)
  })

const gonder = async () => {
  const metin = yeniMesaj.value.trim()
  if (!metin) return

  if (aktifMod.value === 'ai') {
    // Faz 8: AI istegi surerken ikinci istek baslatilmaz.
    if (aiYukleniyor.value) return
    aiStreamGonder(metin)
    return
  }

  // Faz 8: Enter'a iki kez basmak iki mesaj gonderiyordu (buton loading olsa
  // da tus isleyicisi korunmuyordu).
  if (gonderiliyor.value) return
  if (!yazmaYetkisiVar.value) return
  gonderiliyor.value = true
  try {
    const govde = { mesaj: metin, icNot: icNot.value === true }
    let gonderilen
    if (seciliOdaId.value) {
      const r = await sohbetOdaAPI.mesajGonder(seciliOdaId.value, govde)
      gonderilen = r.data
    } else {
      const r = await sohbetAPI.gonder(govde)
      gonderilen = r.data
    }
    mesajEkle(seciliOdaId.value ? odaMesajlar : mesajlar, gonderilen, true)
    yeniMesaj.value = ''
    icNot.value = false
    if (!seciliOdaId.value) genelOkunduIsaretle()
    rozetYenile()
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('sohbet.mesajGonderilemedi'))
  } finally {
    gonderiliyor.value = false
  }
}

/** Genel sohbette okunan son mesajı SUNUCUYA bildirir (cihazdan bağımsız). */
const genelOkunmamis = ref(0)
let sonBildirilenOkumaId = 0
const genelRozetYukle = async () => {
  try {
    const r = await sohbetAPI.okunmamis()
    genelOkunmamis.value = Number(r.data?.okunmamis || 0)
  } catch {
    genelOkunmamis.value = 0
  }
}
const genelOkunduIsaretle = () => {
  const son = mesajlar.value[mesajlar.value.length - 1]
  if (son?.id == null) return
  genelOkunmamis.value = 0
  if (son.id <= sonBildirilenOkumaId) return
  sonBildirilenOkumaId = son.id
  sohbetAPI.okunduGenel(son.id).catch(() => {
    // Sunucuya yazılamazsa bir sonraki açılışta tekrar denenir.
    sonBildirilenOkumaId = 0
  })
  rozetYenile()
}

const yukle = async () => {
  yukleniyor.value = true
  try {
    const r = await sohbetAPI.sonMesajlar({ limit: MESAJ_SAYFA })
    mesajlar.value = r.data || []
    // Faz 8: genel sohbet de cursor ile sayfalanir.
    mesajCursor.value = mesajlar.value.length ? mesajlar.value[0].id : null
    dahaVar.value = mesajlar.value.length === MESAJ_SAYFA
    kaydir(true)
    genelOkunduIsaretle()
    okuyanlariYukle()
    baglantilariYukle()
  } catch {
    mesajlar.value = []
    mesajCursor.value = null
    dahaVar.value = false
  }
  yukleniyor.value = false
}

const odalariYukle = async () => {
  try {
    const r = await sohbetOdaAPI.odalar()
    odalar.value = r.data || []
  } catch {
    odalar.value = []
  }
  return odalar.value
}

const kullanicilariYukle = async () => {
  try {
    const r = await kullaniciAPI.getAll({ size: 500 })
    const tumu = unwrapList(r)
    kullanicilar.value = tumu.filter((k) => k.sirketId === authStore.sirketId)
  } catch {
    kullanicilar.value = []
  }
}

const genelSec = async () => {
  seciliOdaId.value = null
  dahaVar.value = false
  eskiYukleniyor.value = false
  sabitler.value = []
  gorevler.value = []
  hatirlaticilar.value = []
  odaAboneligiYenile()
  await yukle()
}

const odaSec = async (o) => {
  if (!o.uyeMi) {
    try {
      await sohbetOdaAPI.katil(o.id)
      await odalariYukle()
    } catch (err) {
      toastBildirim.hata(err?.response?.data?.message || t('sohbet.odayaKatilnamadi'))
      return
    }
  }
  seciliOdaId.value = o.id
  sabitler.value = []
  gorevler.value = []
  hatirlaticilar.value = []
  odaAboneligiYenile()
  await odaMesajlariYukle(o.id)
  o.okunmamisSayisi = 0
  sohbetOdaAPI.okundu(o.id).catch(() => {})
  genelRozetYukle()
  rozetYenile()
}

const MESAJ_SAYFA = 50

const odaMesajlariYukle = async (odaId) => {
  odaYukleniyor.value = true
  mesajCursor.value = null
  dahaVar.value = false
  try {
    const r = await sohbetOdaAPI.mesajlar(odaId, { limit: MESAJ_SAYFA })
    const liste = r.data || []
    odaMesajlar.value = liste
    // Dönen liste eskiden yeniye sıralıdır; en eski (ilk) mesajın id'si cursordur.
    mesajCursor.value = liste.length ? liste[0].id : null
    dahaVar.value = liste.length === MESAJ_SAYFA
    kaydir(true)
  } catch {
    odaMesajlar.value = []
  }
  odaYukleniyor.value = false
  if (seciliOdaId.value === odaId) {
    await Promise.all([sabitlerYukle(), okuyanlariYukle(), baglantilariYukle()])
  }
}

// Faz 3.3: cursor'dan önceki (daha eski) mesajları yükler ve başa ekler.
// Faz 8: genel sohbet için de çalışır; ekleme sonrası kaydırma konumu korunur.
const dahaEskiYukle = async () => {
  if (!dahaVar.value || !mesajCursor.value || eskiYukleniyor.value) return
  eskiYukleniyor.value = true
  const el = mesajKutusu.value
  const oncekiYukseklik = el?.scrollHeight || 0
  const oncekiUst = el?.scrollTop || 0
  try {
    const r = seciliOdaId.value
      ? await sohbetOdaAPI.mesajlar(seciliOdaId.value, { cursor: mesajCursor.value, limit: MESAJ_SAYFA })
      : await sohbetAPI.sonMesajlar({ cursor: mesajCursor.value, limit: MESAJ_SAYFA })
    const eski = r.data || []
    if (eski.length) {
      if (seciliOdaId.value) odaMesajlar.value = [...eski, ...odaMesajlar.value]
      else mesajlar.value = [...eski, ...mesajlar.value]
      mesajCursor.value = eski[0].id
    }
    dahaVar.value = eski.length === MESAJ_SAYFA
    // Başa ekleme görünümü aşağı kaydırır; kullanıcı aynı mesajda kalsın.
    nextTick(() => {
      if (el) el.scrollTop = oncekiUst + (el.scrollHeight - oncekiYukseklik)
    })
    if (eski.length) okuyanlariYukle()
  } catch {
    /* sessiz: kullanıcı tekrar deneyebilir */
  } finally {
    eskiYukleniyor.value = false
  }
}

const odaOlustur = async () => {
  if (!odaForm.value.ad.trim()) {
    toastBildirim.uyari(t('sohbet.odaAdiZorunluUyari'))
    return
  }
  odaKaydediliyor.value = true
  try {
    const r = await sohbetOdaAPI.olustur({
      ad: odaForm.value.ad.trim(),
      aciklama: odaForm.value.aciklama,
      ozel: odaForm.value.ozel,
      duyuruModu: odaForm.value.duyuruModu === true,
      uyeIdleri: odaForm.value.uyeIdleri
    })
    odalar.value.push(r.data)
    odaDialogAc.value = false
    odaForm.value = { ad: '', aciklama: '', ozel: false, duyuruModu: false, uyeIdleri: [] }
    seciliOdaId.value = r.data.id
    odaAboneligiYenile()
    odaMesajlariYukle(r.data.id)
    rozetYenile()
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('sohbet.odaOlusturulamadi'))
  } finally {
    odaKaydediliyor.value = false
  }
}

/** Oda yöneticisi mi? (global ADMIN, kurucu veya OWNER/ADMIN üyelik) */
const odaYoneticisiMi = (oda) => {
  if (!oda) return false
  if (adminMi.value) return true
  if (oda.olusturanKullaniciId === kendiId.value) return true
  return (oda.uyeler || []).some(
    (u) => u.kullaniciId === kendiId.value && ['OWNER', 'ADMIN'].includes(String(u.rol || '').toUpperCase())
  )
}

/** Duyuru kanalinda yazma yalnizca oda yoneticisi/ADMIN icin aciktir. */
const duyuruKilitli = computed(() => {
  const oda = seciliOda.value
  if (!oda || oda.duyuruModu !== true) return false
  return !odaYoneticisiMi(oda)
})
const yazmaYetkisiVar = computed(() => !duyuruKilitli.value)

const odadanOlusturAc = async () => {
  odaDialogAc.value = true
  if (!kullanicilar.value.length) await kullanicilariYukle()
}

/**
 * Faz 8: onaysiz ayrilma tek tiklama ile kanali silebiliyordu. Kurucu ayrilirsa
 * yonetim en eski uyeye devredilir; son uye ayrilirsa oda silinir.
 */
const odadanAyril = () => {
  if (!seciliOdaId.value || !seciliOda.value) return
  const oda = seciliOda.value
  const kurucu = oda.olusturanKullaniciId === kendiId.value
  confirm.require({
    message: kurucu ? t('sohbet.ayrilKurucuOnay') : t('sohbet.ayrilOnay'),
    header: t('sohbet.ayrilOnayBaslik'),
    icon: 'pi pi-exclamation-triangle',
    rejectProps: { label: t('common.vazgec'), severity: 'secondary', outlined: true, size: 'small' },
    acceptProps: { label: t('sohbet.ayril'), severity: 'danger', size: 'small' },
    accept: async () => {
      try {
        await sohbetOdaAPI.ayril(seciliOdaId.value)
        toastBildirim.basarili(t('sohbet.odadanAyrildiniz'))
        seciliOdaId.value = null
        odaMesajlar.value = []
        await odalariYukle()
        odaAboneligiYenile()
        yukle()
        rozetYenile()
      } catch (err) {
        toastBildirim.hata(err?.response?.data?.message || t('sohbet.islemBasarisiz'))
      }
    }
  })
}

/** Odayı (ve mesajlarını) siler; yalnızca yönetici. */
const odayiSil = () => {
  if (!seciliOdaId.value || !seciliOda.value) return
  const odaId = seciliOdaId.value
  confirm.require({
    message: t('sohbet.odaSilOnay', { ad: seciliOda.value.ad }),
    header: t('sohbet.odaSil'),
    icon: 'pi pi-exclamation-triangle',
    rejectProps: { label: t('common.vazgec'), severity: 'secondary', outlined: true, size: 'small' },
    acceptProps: { label: t('sohbet.odaSil'), severity: 'danger', size: 'small' },
    accept: async () => {
      try {
        await sohbetOdaAPI.sil(odaId)
        toastBildirim.basarili(t('sohbet.odaSilindi'))
        seciliOdaId.value = null
        odaMesajlar.value = []
        await odalariYukle()
        odaAboneligiYenile()
        yukle()
        rozetYenile()
      } catch (err) {
        toastBildirim.hata(err?.response?.data?.message || t('sohbet.islemBasarisiz'))
      }
    }
  })
}

// --- Oda düzenleme (ad/açıklama/özel kanal/duyuru modu) ---------------------
const duzenleDialogAc = ref(false)
const duzenleKaydediliyor = ref(false)
const duzenleForm = ref({ ad: '', aciklama: '', ozel: false, duyuruModu: false })

const odaDuzenleAc = () => {
  const oda = seciliOda.value
  if (!oda) return
  duzenleForm.value = {
    ad: oda.ad || '',
    aciklama: oda.aciklama || '',
    ozel: oda.ozel === true,
    duyuruModu: oda.duyuruModu === true
  }
  duzenleDialogAc.value = true
}

const odaDuzenleKaydet = async () => {
  if (!seciliOdaId.value) return
  if (!duzenleForm.value.ad.trim()) {
    toastBildirim.uyari(t('sohbet.odaAdiZorunluUyari'))
    return
  }
  duzenleKaydediliyor.value = true
  try {
    const r = await sohbetOdaAPI.guncelle(seciliOdaId.value, {
      ad: duzenleForm.value.ad.trim(),
      aciklama: duzenleForm.value.aciklama,
      ozel: duzenleForm.value.ozel,
      duyuruModu: duzenleForm.value.duyuruModu === true
    })
    const idx = odalar.value.findIndex((o) => o.id === r.data.id)
    if (idx >= 0) odalar.value[idx] = r.data
    duzenleDialogAc.value = false
    toastBildirim.basarili(t('sohbet.odaDuzenlendi'))
    rozetYenile()
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('sohbet.islemBasarisiz'))
  } finally {
    duzenleKaydediliyor.value = false
  }
}

const uyeYonetAc = async () => {
  uyeDialogAc.value = true
  kullanicilariYukle()
}

const uyeEkle = async () => {
  if (!eklenecekKullaniciId.value || !seciliOdaId.value) return
  try {
    await sohbetOdaAPI.uyeEkle(seciliOdaId.value, eklenecekKullaniciId.value)
    eklenecekKullaniciId.value = null
    await odalariYukle()
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('sohbet.uyeEklenemedi'))
  }
}

const uyeCikar = async (kullaniciId) => {
  if (!seciliOdaId.value) return
  try {
    await sohbetOdaAPI.uyeCikar(seciliOdaId.value, kullaniciId)
    await odalariYukle()
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('sohbet.uyeCikarilamadi'))
  }
}

const baglan = () => {
  const SOCKET_URL = import.meta.env.VITE_WS_URL || window.location.origin + '/ws'
  import('sockjs-client')
    .then((SockJS) => {
      import('@stomp/stompjs').then(({ Client }) => {
        const socket = new SockJS.default(SOCKET_URL)
        stompClient = new Client({
          webSocketFactory: () => socket,
          reconnectDelay: 5000,
          onConnect: () => {
            bagli.value = true
            globalAbonelikleriYenile()
          },
          onDisconnect: () => {
            bagli.value = false
          }
        })
        stompClient.activate()
      })
    })
    .catch(() => {})
}

/**
 * Şirket geneli abonelikler: genel sohbet, silme, rozet ve oda silme.
 * Yeniden bağlanmada eski abonelikler kapatılır (çift mesaj olmasın).
 */
const globalAbonelikleriYenile = () => {
  if (!stompClient || !stompClient.connected) return
  const sirketId = authStore.sirketId
  ;[
    subscription,
    silSubscription,
    rozetSubscription,
    odaSilBildirimSubscription,
    genelOkunduSubscription
  ].forEach((s) => s?.unsubscribe?.())
  subscription = stompClient.subscribe(`/topic/sohbet/${sirketId}`, (msg) => {
    try {
      const m = JSON.parse(msg.body)
      mesajEkle(mesajlar, m)
      // Genel sohbet ekrandaysa yeni mesaj okunmuş sayılır.
      if (seciliOdaId.value === null) {
        if (typeof document === 'undefined' || document.visibilityState === 'visible') {
          genelOkunduIsaretle()
        }
      } else {
        genelRozetYukle()
        rozetYenile()
      }
    } catch {
      /* empty */
    }
  })
  silSubscription = stompClient.subscribe(`/topic/sohbet/${sirketId}/sil`, (msg) => {
    const id = Number(msg.body)
    mesajlar.value = mesajlar.value.filter((x) => x.id !== id)
    sabitTemizle(id)
  })
  // Genel sohbet okundu olayi: gorunen mesajlarin okuyan sayilarini tazele.
  genelOkunduSubscription = stompClient.subscribe(`/topic/sohbet/${sirketId}/okundu`, () => {
    try {
      if (seciliOdaId.value === null) okunduYenilePlanla()
    } catch {
      /* empty */
    }
  })
  // Faz 8: seçili olmayan odalarda gelen mesaj rozeti anında tazeler.
  rozetSubscription = stompClient.subscribe(`/topic/sohbet/${sirketId}/rozet`, (msg) => {
    try {
      const veri = JSON.parse(msg.body)
      if (veri?.odaId !== seciliOdaId.value) {
        odalariYukle()
        rozetYenile()
      }
    } catch {
      /* empty */
    }
  })
  // Faz 8: silinen oda listede kalmasın.
  odaSilBildirimSubscription = stompClient.subscribe(`/topic/sohbet/${sirketId}/oda-sil`, (msg) => {
    const odaId = Number(msg.body)
    odalar.value = odalar.value.filter((o) => o.id !== odaId)
    if (seciliOdaId.value === odaId) {
      seciliOdaId.value = null
      odaMesajlar.value = []
      sabitler.value = []
      odaAboneligiYenile()
      yukle()
    }
    rozetYenile()
  })
  odaAboneligiYenile()
}

const sabitlemeOlayiIsle = (msg) => {
  try {
    const veri = JSON.parse(msg.body)
    if (veri?.eylem === 'EKLE') {
      const pin = veri.sabitleme
      if (pin && pin.mesajId != null) {
        if (!sabitler.value.some((s) => ayniId(s.mesajId, pin.mesajId))) {
          sabitler.value = [...sabitler.value, pin]
        }
      }
    } else if (veri?.eylem === 'CIKAR') {
      const mesajId = veri?.mesajId ?? veri?.sabitleme?.mesajId
      if (mesajId != null) sabitTemizle(mesajId)
    }
  } catch {
    /* empty */
  }
}

const odaAboneligiYenile = () => {
  if (odaSubscription) {
    odaSubscription.unsubscribe()
    odaSubscription = null
  }
  if (odaSilSubscription) {
    odaSilSubscription.unsubscribe()
    odaSilSubscription = null
  }
  if (yaziyorSubscription) {
    yaziyorSubscription.unsubscribe()
    yaziyorSubscription = null
  }
  if (sabitlemeSubscription) {
    sabitlemeSubscription.unsubscribe()
    sabitlemeSubscription = null
  }
  if (okunduSubscription) {
    okunduSubscription.unsubscribe()
    okunduSubscription = null
  }
  yaziyorKullanici.value = ''
  if (stompClient && stompClient.connected && seciliOdaId.value) {
    const sirketId = authStore.sirketId
    const odaId = seciliOdaId.value
    odaSubscription = stompClient.subscribe(`/topic/sohbet/oda/${sirketId}/${odaId}`, (msg) => {
      try {
        const m = JSON.parse(msg.body)
        if (!odaMesajlar.value.some((x) => x.id === m.id)) {
          odaMesajlar.value.push(m)
          kaydir()
        }
        // Aktif oda gorunurken gelen mesaj okundu sayilir.
        if (typeof document === 'undefined' || document.visibilityState === 'visible') {
          sohbetOdaAPI.okundu(odaId).catch(() => {})
          if (m?.id != null) okunduYenilePlanla()
        }
      } catch {
        /* empty */
      }
    })
    odaSilSubscription = stompClient.subscribe(`/topic/sohbet/oda/${sirketId}/${odaId}/sil`, (msg) => {
      const id = Number(msg.body)
      odaMesajlar.value = odaMesajlar.value.filter((x) => x.id !== id)
      sabitTemizle(id)
    })
    sabitlemeSubscription = stompClient.subscribe(
      `/topic/sohbet/oda/${sirketId}/${odaId}/sabitleme`,
      sabitlemeOlayiIsle
    )
    okunduSubscription = stompClient.subscribe(`/topic/sohbet/oda/${sirketId}/${odaId}/okundu`, () => {
      try {
        okunduYenilePlanla()
      } catch {
        /* empty */
      }
    })
    yaziyorSubscription = stompClient.subscribe(`/topic/sohbet/oda/${sirketId}/${odaId}/yaziyor`, (msg) => {
      try {
        const y = JSON.parse(msg.body)
        if (y.kullaniciAd && y.kullaniciAd !== authStore?.kullanici?.displayName) {
          yaziyorKullanici.value = y.kullaniciAd
          if (yaziyorGizlemeZamanlayici) clearTimeout(yaziyorGizlemeZamanlayici)
          yaziyorGizlemeZamanlayici = setTimeout(() => {
            yaziyorKullanici.value = ''
          }, 2500)
        }
      } catch {
        /* empty */
      }
    })
  }
}

const yaziyorGonder = () => {
  if (!stompClient || !stompClient.connected || !seciliOdaId.value) return
  if (yaziyorZamanlayici) clearTimeout(yaziyorZamanlayici)
  yaziyorZamanlayici = setTimeout(() => {
    stompClient.publish({
      destination: '/app/sohbet/oda/yaziyor',
      body: JSON.stringify({
        sirketId: authStore.sirketId,
        odaId: seciliOdaId.value,
        kullaniciAd: authStore?.kullanici?.displayName
      })
    })
  }, 400)
}

const resimMi = (url) => /\.(png|jpe?g|gif|webp|bmp)$/i.test(url || '')

/** XSS/gizlilik koruması: yalnızca kendi yükleme yolumuz ve blob URL'ler.
 *  Harici http(s) adresler (eski mesajlarda kalmış olabilir) ve `//evil.com`
 *  gibi protokol-göreli adresler RENDER EDİLMEZ; aksi halde oda üyelerinin
 *  tarayıcısı dış siteye istek atıyordu (IP/tracking sızıntısı). */
const guvenliDosyaUrl = (url) => {
  const u = String(url || '').trim()
  return u.startsWith('/api/uploads/') || u.startsWith('blob:') ? u : null
}

const sohbetDosyaYukle = async (event) => {
  const dosya = event.target.files?.[0]
  if (!dosya) return
  if (!yazmaYetkisiVar.value) {
    event.target.value = ''
    return
  }
  gonderiliyor.value = true
  try {
    let url
    if (seciliOdaId.value) {
      const res = await sohbetOdaAPI.dosyaYukle(seciliOdaId.value, dosya)
      url = res.data?.url
    } else {
      const res = await sohbetAPI.dosya(dosya)
      url = res.data?.url
    }
    if (!url) throw new Error(t('sohbet.dosyaYuklenemedi'))
    const govde = { mesaj: dosya.name, dosyaUrl: url, icNot: icNot.value === true }
    let gonderilen
    if (seciliOdaId.value) {
      const r = await sohbetOdaAPI.mesajGonder(seciliOdaId.value, govde)
      gonderilen = r.data
    } else {
      const r = await sohbetAPI.gonder(govde)
      gonderilen = r.data
    }
    mesajEkle(seciliOdaId.value ? odaMesajlar : mesajlar, gonderilen, true)
    icNot.value = false
    if (!seciliOdaId.value) genelOkunduIsaretle()
    rozetYenile()
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || err?.message || t('sohbet.dosyaYuklenemedi'))
  } finally {
    gonderiliyor.value = false
    event.target.value = ''
  }
}

// --- Sesli mesaj kaydi (MediaRecorder) ------------------------------------
const sesKayitUzantisi = (mime) => {
  const m = String(mime || '').toLowerCase()
  if (m.includes('ogg')) return 'ogg'
  if (m.includes('mp4') || m.includes('m4a')) return 'm4a'
  if (m.includes('mpeg') || m.includes('mp3')) return 'mp3'
  if (m.includes('wav')) return 'wav'
  return 'webm'
}

const sesKaynaklariniTemizle = () => {
  if (sesZamanlayici) {
    clearInterval(sesZamanlayici)
    sesZamanlayici = null
  }
  try {
    sesAkis?.getTracks?.().forEach((track) => track.stop())
  } catch {
    /* akis kapanirsa yoksay */
  }
  sesAkis = null
  medyaKayitci = null
  sesParcalari = []
}

const sesKaydiniBaslat = async () => {
  if (sesKaydediyor.value || sesGonderiliyor.value) return
  if (!yazmaYetkisiVar.value) return
  const destekVar =
    typeof navigator !== 'undefined' &&
    !!navigator.mediaDevices?.getUserMedia &&
    typeof window !== 'undefined' &&
    typeof window.MediaRecorder !== 'undefined'
  if (!destekVar) {
    toastBildirim.bilgi(t('sohbet.sesKayitDestekYok'))
    return
  }
  try {
    const akis = await navigator.mediaDevices.getUserMedia({ audio: true })
    let kayitci
    try {
      kayitci = new window.MediaRecorder(akis)
    } catch {
      try {
        akis.getTracks().forEach((track) => track.stop())
      } catch {
        /* yoksay */
      }
      toastBildirim.hata(t('sohbet.sesKayitHata'))
      return
    }
    sesAkis = akis
    medyaKayitci = kayitci
    sesParcalari = []
    sesBitiriliyor = false
    kayitci.ondataavailable = (e) => {
      if (e?.data && e.data.size > 0) sesParcalari.push(e.data)
    }
    kayitci.onerror = () => {
      toastBildirim.hata(t('sohbet.sesKayitHata'))
      sesKaynaklariniTemizle()
      sesKaydediyor.value = false
    }
    kayitci.start()
    sesBaslangic = Date.now()
    sesKayitSuresi.value = 0
    sesKaydediyor.value = true
    sesZamanlayici = setInterval(() => {
      sesKayitSuresi.value = Math.min(60000, Date.now() - sesBaslangic)
      if (sesKayitSuresi.value >= 60000) {
        sesKaydiniBitirVeGonder()
      }
    }, 200)
  } catch {
    toastBildirim.hata(t('sohbet.sesKayitIzinHata'))
  }
}

const sesKaydiniIptalEt = () => {
  const kayitci = medyaKayitci
  sesBitiriliyor = true
  try {
    if (kayitci && kayitci.state !== 'inactive') {
      kayitci.onstop = null
      kayitci.ondataavailable = null
      kayitci.stop()
    }
  } catch {
    /* durdurulamazsa yoksay */
  }
  sesKaynaklariniTemizle()
  sesKaydediyor.value = false
  sesGonderiliyor.value = false
  sesKayitSuresi.value = 0
  sesBitiriliyor = false
}

const sesKaydiniBitirVeGonder = async () => {
  if (sesBitiriliyor || sesGonderiliyor.value) return
  const kayitci = medyaKayitci
  if (!kayitci || kayitci.state === 'inactive') {
    sesKaydiniIptalEt()
    return
  }
  sesBitiriliyor = true
  const sureMs = Math.min(60000, Math.max(0, Date.now() - sesBaslangic))
  const blob = await new Promise((resolve) => {
    let cozuldu = false
    const bitir = (deger) => {
      if (cozuldu) return
      cozuldu = true
      resolve(deger)
    }
    kayitci.onstop = () => {
      try {
        const parcalar = sesParcalari.slice()
        const mime = kayitci.mimeType || parcalar[0]?.type || 'audio/webm'
        bitir(parcalar.length ? new Blob(parcalar, { type: mime }) : null)
      } catch {
        bitir(null)
      }
    }
    try {
      kayitci.stop()
    } catch {
      bitir(null)
    }
    // Bazi ortamlarda onstop hic cagrilmazsa takili kalma.
    setTimeout(() => bitir(null), 4000)
  })
  sesKaynaklariniTemizle()
  sesKaydediyor.value = false
  sesBitiriliyor = false
  sesKayitSuresi.value = 0
  if (!blob || !blob.size) {
    toastBildirim.hata(t('sohbet.sesKayitHata'))
    return
  }
  await sesGonder(blob, sureMs)
}

const sesGonder = async (blob, sureMs) => {
  if (!yazmaYetkisiVar.value) return
  sesGonderiliyor.value = true
  try {
    const mime = blob.type || 'audio/webm'
    const uzanti = sesKayitUzantisi(mime)
    const file = new File([blob], `ses-${Date.now()}.${uzanti}`, { type: mime })
    let url
    if (seciliOdaId.value) {
      const r = await sohbetOdaAPI.dosyaYukle(seciliOdaId.value, file)
      url = r?.data?.url
    } else {
      const r = await sohbetAPI.dosya(file)
      url = r?.data?.url
    }
    if (!url) throw new Error(t('sohbet.dosyaYuklenemedi'))
    const govde = {
      mesaj: '',
      dosyaUrl: url,
      tur: 'SESLI',
      sesSuresiMs: Math.round(sureMs),
      icNot: icNot.value === true
    }
    let gonderilen
    if (seciliOdaId.value) {
      const r = await sohbetOdaAPI.mesajGonder(seciliOdaId.value, govde)
      gonderilen = r.data
    } else {
      const r = await sohbetAPI.gonder(govde)
      gonderilen = r.data
    }
    mesajEkle(seciliOdaId.value ? odaMesajlar : mesajlar, gonderilen, true)
    icNot.value = false
    if (!seciliOdaId.value) genelOkunduIsaretle()
    rozetYenile()
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || err?.message || t('sohbet.sesGonderilemedi'))
  } finally {
    sesGonderiliyor.value = false
  }
}

watch(seciliOdaId, () => {
  odaAboneligiYenile()
})

/**
 * AI <-> Ekip gecisinde mesaj kutusu v-if/v-else ile yeniden mount olur;
 * eski mesajdan acilmamasi icin yeni kutu son mesaja konumlanir.
 */
watch(aktifMod, () => {
  dibeYapisik.value = true
  aiUzunCevap.value = false
  aiTakipZorlandi.value = false
  kaydir(true)
  nextTick(mesajGozlemcisiniYenile)
})

// Yeni mesaj eklendiginde gozlemci hedefleri ve uzun-cevap kontrolu tazelenir.
watch(
  [() => aktifMesajlar.value.length, () => aiMesajlar.value.length],
  () => {
    nextTick(() => {
      mesajGozlemcisiniYenile()
      icerikBuyumePlanla()
    })
  }
)

watch(
  () => route?.query?.oda,
  (yeni) => {
    if (yeni != null && yeni !== '') odaQueryUygula()
  }
)

/** Pencere gorunur oldugunda aktif kanalin son mesajini okundu isaretle. */
const gorunurlukDegisti = () => {
  if (typeof document === 'undefined' || document.visibilityState !== 'visible') return
  if (aktifMod.value !== 'ekip') return
  if (seciliOdaId.value) {
    sohbetOdaAPI.okundu(seciliOdaId.value).catch(() => {})
  } else if (mesajlar.value.length) {
    genelOkunduIsaretle()
  }
}

// --- Kabuk yuksekligi: gercek ust konumdan olcum ---------------------------
// Sabit px varsayimi (masaustu 80 / mobil 124) yalnizca ILK boyama icin.
// Sayfa ustune serit geldiginde (PWA "ana ekrana ekle", cevrimdisi serit,
// bekleyen satis bandi) kabuk asagi itiliyor ve composer mobil alt menunun
// arkasinda kaliyordu. Gercek ust konumu olcup `--sohbet-ust-pay`'a yaziyoruz.
const kabukRef = ref(null)
let kabukArtikOlcek = null
let kabukArtikGozlemci = null
let kabukOlcumIstegi = null

/**
 * Kabugun belge icindeki ust konumunu ve kapsayicinin alt boslugunu olcup
 * CSS degiskenlerine yazar. Boylece ust seritler (PWA/cevrimdisi) acilip
 * kapansa da composer alt menunun ustunde kalir.
 */
const kabukUstPayiOlc = () => {
  const el = kabukRef.value
  if (!el || typeof window === 'undefined') return
  const kaydirma = window.scrollY || window.pageYOffset || 0
  const top = el.getBoundingClientRect().top + kaydirma
  // Olculemeyen/anlamsiz degerlerde CSS varsayilani korunur.
  if (!Number.isFinite(top) || top < 0) return
  el.style.setProperty('--sohbet-ust-pay', `${Math.round(top)}px`)

  const kap = el.parentElement
  if (!kap) return
  const kapStil = window.getComputedStyle(kap)
  const altBosluk = parseFloat(kapStil.paddingBottom || '0')
  if (!Number.isFinite(altBosluk) || altBosluk < 0) return
  // Mobilde kapsayicinin alt boslugu zaten alt menuyu (56px) kapsiyor;
  // cift saymamak icin yalnizca alt payi asan kismi ayrica dusulur.
  const altPay = parseFloat(window.getComputedStyle(el).getPropertyValue('--sohbet-alt-pay')) || 0
  const kalan = Math.max(0, altBosluk - altPay)
  el.style.setProperty('--sohbet-alt-bosluk', `${Math.round(kalan)}px`)
}

/** Ayni karede birden fazla olcum istegini tek olcume indirger. */
const kabukOlcumPlanla = () => {
  if (kabukOlcumIstegi !== null) return
  const calistir = () => {
    kabukOlcumIstegi = null
    kabukUstPayiOlc()
  }
  kabukOlcumIstegi = typeof requestAnimationFrame === 'function'
    ? requestAnimationFrame(calistir)
    : setTimeout(calistir, 0)
}

const kabukOlcumunuBaslat = () => {
  // Ilk olcum senkron: ilk boyamadan once dogru yukseklik (CLS yok).
  kabukUstPayiOlc()
  window.addEventListener('resize', kabukOlcumPlanla)
  const kap = kabukRef.value?.parentElement
  if (!kap) return
  if (typeof ResizeObserver !== 'undefined') {
    kabukArtikOlcek = new ResizeObserver(kabukOlcumPlanla)
    kabukArtikOlcek.observe(kap)
  }
  // Seritler v-if ile eklenip kaldiriliyor: DOM degisimini de dinle.
  if (typeof MutationObserver !== 'undefined') {
    kabukArtikGozlemci = new MutationObserver(kabukOlcumPlanla)
    kabukArtikGozlemci.observe(kap, { childList: true })
  }
}

const kabukOlcumunuBitir = () => {
  window.removeEventListener('resize', kabukOlcumPlanla)
  if (kabukArtikOlcek) kabukArtikOlcek.disconnect()
  if (kabukArtikGozlemci) kabukArtikGozlemci.disconnect()
  kabukArtikOlcek = null
  kabukArtikGozlemci = null
  if (kabukOlcumIstegi !== null) {
    if (typeof cancelAnimationFrame === 'function') cancelAnimationFrame(kabukOlcumIstegi)
    else clearTimeout(kabukOlcumIstegi)
    kabukOlcumIstegi = null
  }
}

onMounted(async () => {
  kabukOlcumunuBaslat()
  nextTick(mesajGozlemcisiniYenile)
  if (typeof document !== 'undefined') {
    document.addEventListener('visibilitychange', gorunurlukDegisti)
  }
  yukle()
  genelRozetYukle()
  baglan()
  const odalarHazir = odalariYukle()
  try {
    const res = await aiConfigAPI.getConfig()
    if (res.data && res.data.durum === 'AKTIF') {
      aiYapilandirildi.value = true
    }
  } catch {
    /* empty */
  }
  await odalarHazir
  await odaQueryUygula()
})

onUnmounted(() => {
  kabukOlcumunuBitir()
  mesajGozlemcisiniBitir()
  oruntuIptal(kaydirIstegi)
  kaydirIstegi = null
  if (typeof document !== 'undefined') {
    document.removeEventListener('visibilitychange', gorunurlukDegisti)
  }
  if (subscription) subscription.unsubscribe()
  if (silSubscription) silSubscription.unsubscribe()
  if (rozetSubscription) rozetSubscription.unsubscribe()
  if (odaSilBildirimSubscription) odaSilBildirimSubscription.unsubscribe()
  if (genelOkunduSubscription) genelOkunduSubscription.unsubscribe()
  if (odaSubscription) odaSubscription.unsubscribe()
  if (odaSilSubscription) odaSilSubscription.unsubscribe()
  if (yaziyorSubscription) yaziyorSubscription.unsubscribe()
  if (sabitlemeSubscription) sabitlemeSubscription.unsubscribe()
  if (okunduSubscription) okunduSubscription.unsubscribe()
  if (yaziyorZamanlayici) clearTimeout(yaziyorZamanlayici)
  if (yaziyorGizlemeZamanlayici) clearTimeout(yaziyorGizlemeZamanlayici)
  if (vurguZamanlayici) clearTimeout(vurguZamanlayici)
  if (okunduYenilemeZamanlayici) clearTimeout(okunduYenilemeZamanlayici)
  if (sesKaydediyor.value) sesKaydiniIptalEt()
  else sesKaynaklariniTemizle()
  if (stompClient) stompClient.deactivate()
})
</script>

<style scoped>
.sohbet-sayfasi {
  /* Yukseklik tek yerden: viewport - olculen ust pay - mobil alt menu -
     kapsayicinin alt boslugu - safe-area.
     Ust pay ve alt bosluk JS ile olculur (onMounted); buradaki degerler
     yalnizca ILK boyama icin tahmindir (serit yokken olculmus degerler). */
  --sohbet-ust-pay: 57px;
  --sohbet-alt-pay: 0px;
  --sohbet-alt-bosluk: 20px;
  /* Balon okunabilirlik sinirlari (panel tam genislikte kalir). */
  --sohbet-balon-max: 820px;
  --sohbet-balon-ai-max: 1040px;
  --sohbet-yukseklik: calc(
    100dvh - var(--sohbet-ust-pay) - var(--sohbet-alt-pay) - var(--sohbet-alt-bosluk) - env(safe-area-inset-bottom, 0px)
  );
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  height: var(--sohbet-yukseklik);
  max-height: var(--sohbet-yukseklik);
  /* Cok kisa pencerede composer erisilebilir kalsin. */
  min-height: 380px;
  min-width: 0;
  max-width: 100%;
  padding: 0;
}
/* Baslik alani sarsa bile mesaj alani kuculur, composer gorunur kalir. */
.sohbet-sayfasi > :deep(.page-header) {
  flex-shrink: 0;
  margin-bottom: 0;
  min-width: 0;
}
@media (max-width: 900px) {
  .sohbet-sayfasi {
    /* 56px = mobil alt menu; safe-area kapsayici padding'inde zaten var.
       Serit yokken olculen: ust 105, alt menuyu asan bosluk 16. */
    --sohbet-ust-pay: 105px;
    --sohbet-alt-pay: 56px;
    --sohbet-alt-bosluk: 16px;
    min-height: 320px;
  }
}
.header-sag {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  min-width: 0;
}
.mod-secici {
  flex-shrink: 0;
}
.ai-durum {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-1) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-pill);
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  white-space: nowrap;
}
.ai-durum-nokta {
  font-size: var(--font-2xs);
}
.ai-durum--hazir {
  color: var(--success-on-soft);
  background: var(--success-soft);
  border-color: var(--success-border);
}
.ai-durum--kural {
  color: var(--info-on-soft);
  background: var(--info-soft);
  border-color: var(--info-border);
}
.bagli-durum {
  font-size: var(--font-xs);
  color: var(--success-text);
  display: flex;
  align-items: center;
  gap: var(--space-1);
  white-space: nowrap;
}
.bagli-durum.bagli-degil {
  color: var(--warning-text);
}
/* Mobil: aksiyonlar tam genislikte alt satira iner; mod secici iki esit segment.
   Durum metni kendi satirina gecer ki sagdan kirpilmasin. */
@media (max-width: 640px) {
  /* Baslik satirinda yer kalmadiginda aksiyonlar alt satira iner ve tam genislik alir. */
  .sohbet-sayfasi :deep(.page-header-actions) {
    width: 100%;
  }
  .header-sag {
    width: 100%;
    flex-wrap: wrap;
    gap: var(--space-2) var(--space-3);
  }
  .mod-secici {
    flex: 1 1 auto;
    min-width: 0;
  }
  .ai-durum {
    flex: 0 0 auto;
    width: 20px;
    height: 20px;
    padding: 0;
    justify-content: center;
    gap: 0;
    border: 0;
    background: transparent;
  }
  .ai-durum--kural,
  .ai-durum--hazir {
    background: transparent;
  }
  .ai-durum-metin {
    display: none;
  }
  .ai-durum-nokta {
    font-size: var(--font-md);
  }
  /* Durum metni kirpilmaz: kendi satirina iner, solda hizalanir. */
  .bagli-durum {
    flex: 1 1 100%;
    justify-content: flex-start;
    white-space: nowrap;
    overflow: visible;
    text-overflow: clip;
  }
}
/* Hizli sorular: etiket ayri satirda, cipler kendi rayinda. */
.ai-oneriler {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  flex-shrink: 0;
  min-width: 0;
}
.oneri-baslik {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  font-size: var(--font-xs);
  font-weight: var(--weight-bold);
  color: var(--text-muted);
  white-space: nowrap;
}
.oneri-ray {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  min-width: 0;
  overflow-x: auto;
  overflow-y: hidden;
  padding-bottom: var(--space-1);
  scroll-snap-type: x proximity;
  overscroll-behavior-x: contain;
  scrollbar-width: thin;
}
.oneri-cip {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  flex: 0 0 auto;
  scroll-snap-align: start;
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-pill);
  padding: var(--space-1) var(--space-5);
  font-family: inherit;
  font-size: var(--font-xs);
  color: var(--text-secondary);
  cursor: pointer;
  white-space: nowrap;
  transition: background var(--dur-fast) var(--ease-standard),
    border-color var(--dur-fast) var(--ease-standard), color var(--dur-fast) var(--ease-standard);
}
.oneri-cip:hover {
  background: var(--accent-soft);
  border-color: var(--accent-border);
  color: var(--accent-text);
}
.oneri-cip:focus-visible {
  outline: 2px solid var(--accent-border);
  outline-offset: 2px;
}
/* Rayin ilk ogesi: her zaman gorunur ve digerlerinden ayrilir. */
.oneri-cip.oneri-ocr {
  background: var(--accent-soft);
  border-color: var(--accent-border);
  color: var(--accent-text);
  font-weight: var(--weight-semibold);
}
.oneri-cip.oneri-ocr:hover {
  background: var(--accent-soft-strong);
}
/* Mobil: tek satir ray, gizli scrollbar, sag kenarda fade; OCR cipi sabit. */
@media (max-width: 900px) {
  .oneri-ray {
    scrollbar-width: none;
    padding-inline: var(--space-1) var(--space-8);
    -webkit-overflow-scrolling: touch;
    mask-image: linear-gradient(
      to right,
      currentColor 0,
      currentColor calc(100% - var(--space-8)),
      transparent 100%
    );
    -webkit-mask-image: linear-gradient(
      to right,
      currentColor 0,
      currentColor calc(100% - var(--space-8)),
      transparent 100%
    );
  }
  .oneri-ray::-webkit-scrollbar {
    display: none;
  }
  .oneri-cip {
    min-height: 44px;
  }
  .oneri-cip.oneri-ocr {
    position: sticky;
    left: var(--space-1);
    z-index: 1;
  }
}
@media (min-width: 901px) {
  /* Masaustunde cipler sarar; yatay kaydirma/kesilme olmaz. */
  .oneri-ray {
    flex-wrap: wrap;
    overflow: visible;
  }
}
.ocr-bilgi {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-4) var(--space-5);
  flex-shrink: 0;
  background: var(--info-soft);
  border: 1px solid var(--info-border);
  border-radius: var(--radius-md);
  font-size: var(--font-md);
  color: var(--info-on-soft);
}
.ekip-duzen {
  flex: 1 1 auto;
  display: flex;
  gap: var(--space-5);
  min-height: 0;
}
.oda-listesi {
  width: 220px;
  min-width: 200px;
  flex-shrink: 0;
  min-height: 0;
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  padding: var(--space-4);
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
}
.oda-listesi-baslik {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: var(--font-xs);
  font-weight: var(--weight-bold);
  color: var(--text-muted);
  padding: 0 var(--space-1) var(--space-2);
}
.oda-ogesi {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-3) var(--space-4);
  border-radius: var(--radius-sm);
  border: none;
  background: transparent;
  color: var(--text-secondary);
  cursor: pointer;
  font-size: var(--font-md);
  text-align: left;
  width: 100%;
}
.oda-ogesi:hover {
  background: var(--bg-primary);
}
.oda-ogesi.aktif {
  background: var(--accent-soft);
  color: var(--accent-text);
  font-weight: var(--weight-semibold);
}
.oda-ad {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.oda-katil {
  font-size: var(--font-xs);
  opacity: 0.7;
}
.okunmamis-rozet {
  min-width: 20px;
  height: 20px;
  padding: 0 var(--space-2);
  border-radius: var(--radius-pill);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: var(--font-xs);
  font-weight: var(--weight-bold);
  background: var(--accent);
  color: var(--accent-contrast);
}
.oda-icerik {
  flex: 1 1 auto;
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
  min-width: 0;
  min-height: 0;
}
/* Mobilde kanal listesi mesajlarin ustune yigilir; yan yana dizilince mesaj
   alani ~40px'e sikisip metin harf harf kiriliyordu. */
@media (max-width: 768px) {
  .ekip-duzen {
    flex-direction: column;
    gap: var(--space-3);
  }
  .oda-listesi {
    width: 100%;
    min-width: 0;
    flex: 0 0 auto;
    max-height: 132px;
  }
}
.oda-ust {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-4);
  flex-wrap: wrap;
}
.oda-baslik {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  font-weight: var(--weight-semibold);
  font-size: var(--font-lg);
  min-width: 0;
}
.oda-aksiyonlar {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.mesaj-kutusu {
  /* Kabuk icinde kalan, kendi icinde kaydirilan alan. Kabuk genisliginin
     tamamini kullanir (PageHeader ile ayni sol/sag kenar). */
  flex: 1 1 auto;
  min-height: 0;
  width: 100%;
  overflow-y: auto;
  overscroll-behavior: contain;
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  padding: var(--space-6);
  display: flex;
  flex-direction: column;
  gap: var(--space-6);
}
/* AI sohbeti: kisa gecmiste mesajlar alta yaslanir, son mesaj composer'a yakin
   kalir (goz ocak noktasindan yeniden baslamak zorunda kalmaz). `margin-top:
   auto` serbest alan negatife donunce 0'a duser; icerik tasarsa kaydirma
   normal calisir (justify-content: flex-end'in aksine ust icerik kesilmez). */
.ai-mesaj-kutusu > .mesaj:first-of-type {
  margin-top: auto;
}
/* "En alta in": kullanici yukaridayken mesaj alaninin altinda sabit kalir.
   Kutu akisina katilir (sticky); boylece composer'i itmez. */
.en-alta-btn {
  position: sticky;
  bottom: var(--space-2);
  align-self: center;
  z-index: 1;
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  min-height: var(--cip-yukseklik-sm);
  padding: var(--space-1) var(--space-5);
  border: 1px solid var(--accent-border);
  border-radius: var(--radius-pill);
  background: var(--bg-card);
  color: var(--accent-text);
  font-family: inherit;
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  white-space: nowrap;
  cursor: pointer;
  box-shadow: var(--shadow-kart);
  transition:
    background-color var(--dur-fast) var(--ease-out),
    border-color var(--dur-fast) var(--ease-out);
}
.en-alta-btn:hover {
  background: var(--accent-soft);
  border-color: var(--accent);
}
.en-alta-btn:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
  box-shadow: var(--focus-ring);
}
@media (max-width: 640px) {
  .en-alta-btn {
    min-height: var(--cip-yukseklik-dokunma);
  }
}
@media (prefers-reduced-motion: reduce) {
  .en-alta-btn {
    transition: none;
  }
}
.mesaj-iskelet {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
}
/* AI bos durumu EmptyState'i kullanir; baslik hiyerarsisi ve aksan rengi
   sohbet baglaminda korunur. */
.ai-bos-durum {
  margin: auto;
  max-width: 420px;
  color: var(--text-muted);
}
.ai-bos-durum :deep(.empty-state-icon) {
  color: var(--accent-text);
}
.ai-bos-durum :deep(.empty-state-text) {
  font-size: var(--font-xl);
  letter-spacing: -0.02em;
  color: var(--text-primary);
}
.ai-bos-durum :deep(.empty-state-sub) {
  max-width: 100%;
  line-height: 1.55;
}
.mesaj {
  /* Balonlar sola/sag yasli kalir; okunabilirlik icin ust sinir balonda. */
  max-width: min(78%, var(--sohbet-balon-max));
  align-self: flex-start;
  min-width: 0;
  background: var(--bg-primary);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  padding: var(--space-5) var(--space-6);
}
.mesaj.kendi {
  align-self: flex-end;
  background: var(--accent-soft);
  border-color: var(--accent-border);
}
/* AI cevaplari tablo/grafik tasir; kullanici balonundan biraz daha genis. */
.mesaj.ai-cevap {
  background: var(--success-soft);
  border-color: var(--success-border);
  max-width: min(88%, var(--sohbet-balon-ai-max));
}
.mesaj-ust {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: var(--space-2) var(--space-3);
  margin-bottom: var(--space-2);
  min-width: 0;
}
.mesaj-ust strong {
  font-size: var(--font-md);
  display: flex;
  align-items: center;
  gap: var(--space-1);
  min-width: 0;
  overflow-wrap: anywhere;
}
.mesaj-zaman {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.mesaj-sil-btn {
  margin-left: auto;
  width: 1.6rem;
  height: 1.6rem;
  color: var(--text-muted);
}
.mesaj-sil-btn:hover {
  color: var(--danger-text);
}
.mesaj-icerik {
  font-size: var(--font-lg);
  white-space: pre-wrap;
  word-break: break-word;
  overflow-wrap: anywhere;
}
.ai-tablo-wrapper {
  margin-top: var(--space-4);
  max-width: 100%;
  overflow-x: auto;
}
.ai-tablo {
  width: 100%;
  border-collapse: collapse;
  font-size: var(--font-xs);
}
.ai-tablo th {
  background: var(--bg-muted);
  padding: var(--space-2) var(--space-4);
  text-align: left;
  border-bottom: 1px solid var(--border);
}
.ai-tablo td {
  padding: var(--space-2) var(--space-4);
  border-bottom: 1px solid var(--border);
}
.ai-grafik {
  position: relative;
  height: 260px;
  max-width: 100%;
  margin-top: var(--space-5);
}
.ai-rozet-grid {
  display: flex;
  gap: var(--space-3);
  margin-top: var(--space-4);
  flex-wrap: wrap;
}
.ai-rozet {
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  padding: var(--space-2) var(--space-5);
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
}
.ai-rozet span {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.ai-rozet strong {
  font-size: var(--font-md);
  color: var(--success-text);
}
.ai-loading {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  color: var(--text-muted);
  font-size: var(--font-md);
  padding: var(--space-3) var(--space-5);
}
.mesaj-giris {
  display: flex;
  gap: var(--space-3);
  align-items: center;
  flex-shrink: 0;
  width: 100%;
}
.mesaj-input {
  flex: 1;
  min-width: 0;
}
/* Mobilde gonder butonu 44px ikon hedefi; metin gizlenir, ad aria-label'dan gelir. */
@media (max-width: 640px) {
  .gonder-btn {
    width: 44px;
    height: 44px;
    min-width: 44px;
    padding: 0;
    flex-shrink: 0;
  }
  .gonder-btn :deep(.p-button-icon) {
    margin: 0;
    font-size: var(--font-xl);
  }
  .gonder-btn :deep(.p-button-label) {
    display: none;
  }
}
.yaziyor-gosterge {
  display: flex;
  align-items: center;
  min-height: 20px;
  flex-shrink: 0;
  font-size: var(--font-xs);
  color: var(--text-muted);
  padding: 0 var(--space-1);
}
.mesaj-dosya {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  color: var(--accent-text);
  text-decoration: none;
}
.mesaj-gorsel {
  max-width: 220px;
  max-height: 220px;
  border-radius: var(--radius-md);
  display: block;
  margin: var(--space-1) 0;
}
.ajanda-form {
  display: flex;
  flex-direction: column;
  gap: var(--space-5);
}
.ajanda-form .field {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.ajanda-form .field label {
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
}
.ajanda-form .w-full {
  width: 100%;
}
.ozel-kanal-alan {
  flex-direction: row !important;
  align-items: flex-start;
  gap: var(--space-4) !important;
}
.ozel-kanal-etiket {
  display: block;
  font-weight: var(--weight-semibold);
}
.ozel-kanal-alan small {
  color: var(--text-muted);
  font-size: var(--font-xs);
}
.uye-listesi {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  margin-bottom: var(--space-5);
  max-height: 260px;
  overflow-y: auto;
}
.uye-satir {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  font-size: var(--font-md);
}
.uye-satir span {
  flex: 1;
}
.uye-cikar {
  background: transparent;
  border: none;
  color: var(--text-muted);
  cursor: pointer;
  font-size: var(--font-md);
  border-radius: var(--radius-xs);
  padding: var(--space-1) var(--space-2);
}
.uye-cikar:hover {
  color: var(--danger-text);
  background: var(--danger-soft);
}
.uye-ekle {
  display: flex;
  gap: var(--space-3);
  align-items: center;
}
.uye-dropdown {
  flex: 1;
}
.ai-maliyet-uyari {
  display: flex;
  align-items: flex-start;
  gap: var(--space-2);
  margin-top: var(--space-2);
  padding: var(--space-2) var(--space-3);
  border: 1px solid var(--warning-border, var(--border));
  border-radius: var(--radius-sm);
  background: var(--warning-soft);
  color: var(--warning-on-soft);
  font-size: var(--font-sm);
}
/* --- Sohbet genisletme stilleri (mobil tasma korumali) ------------------- */
.ekip-araclar {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  flex-shrink: 0;
}
.ekip-arac-btn {
  min-width: 32px;
  min-height: 32px;
  padding: 0;
  color: var(--text-secondary);
}
.ekip-arac-btn:hover {
  color: var(--accent-text);
  background: var(--accent-soft);
}
.oda-rozet {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: var(--space-1);
  padding: var(--space-1) var(--space-2);
  border: 1px solid var(--warning-border);
  border-radius: var(--radius-pill);
  background: var(--warning-soft);
  color: var(--warning-on-soft);
  font-size: var(--font-2xs);
  font-weight: var(--weight-semibold);
  flex-shrink: 0;
}
.oda-rozet--baslik {
  padding: var(--space-1) var(--space-3);
  white-space: nowrap;
}
.oda-tur-etiket {
  max-width: 9ch;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: var(--font-2xs);
  color: var(--text-muted);
  flex-shrink: 0;
}
.oda-baglam {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  font-size: var(--font-xs);
  font-weight: var(--weight-medium);
  color: var(--text-muted);
  min-width: 0;
  flex-wrap: wrap;
}
.baglam-link {
  color: var(--accent-text);
  text-decoration: underline;
  text-underline-offset: 2px;
  white-space: nowrap;
}
.baglam-link:hover {
  color: var(--accent-text);
}
.baglam-link:focus-visible {
  outline: 2px solid var(--accent-border);
  outline-offset: 2px;
  border-radius: var(--radius-xs);
}
.mesaj.vurgulu {
  box-shadow: 0 0 0 2px var(--accent-border);
  animation: sohbet-vurgu var(--dur-slow) var(--ease-out);
}
@keyframes sohbet-vurgu {
  from {
    background: var(--accent-soft-strong);
  }
  to {
    background: var(--bg-primary);
  }
}
.mesaj.ic-not {
  border-left: 3px solid var(--warning-border);
  background: var(--warning-soft);
}
.mesaj.ic-not.kendi {
  background: color-mix(in srgb, var(--warning-soft) 70%, var(--accent-soft));
}
.mesaj-ic-not {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  padding: var(--space-1) var(--space-3);
  border: 1px solid var(--warning-border);
  border-radius: var(--radius-pill);
  background: var(--bg-card);
  color: var(--warning-on-soft);
  font-size: var(--font-2xs);
  font-weight: var(--weight-semibold);
  white-space: normal;
  overflow-wrap: anywhere;
  max-width: 100%;
}
.mesaj-aksiyonlar {
  margin-left: auto;
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  flex-wrap: wrap;
  justify-content: flex-end;
}
.mesaj-eylem-btn {
  width: 1.7rem;
  height: 1.7rem;
  padding: 0;
  color: var(--text-muted);
}
.mesaj-eylem-btn:hover {
  color: var(--accent-text);
  background: var(--accent-soft);
}
.mesaj-eylem-btn--aktif {
  color: var(--warning-on-soft);
  background: var(--warning-soft);
}
.mesaj-aksiyonlar .mesaj-sil-btn {
  margin-left: 0;
}
.mesaj-alt {
  display: flex;
  justify-content: flex-end;
  margin-top: var(--space-2);
}
.goruldu-btn {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  padding: var(--space-1) var(--space-2);
  border: none;
  border-radius: var(--radius-xs);
  background: transparent;
  color: var(--text-muted);
  font-family: inherit;
  font-size: var(--font-2xs);
  cursor: pointer;
  transition: color var(--dur-fast) var(--ease-out),
    background var(--dur-fast) var(--ease-out);
}
.goruldu-btn:hover {
  color: var(--accent-text);
  background: var(--accent-soft);
}
.goruldu-btn:focus-visible {
  outline: 2px solid var(--accent-border);
  outline-offset: 2px;
}
.mesaj-cipler {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
  margin-top: var(--space-2);
}
.mesaj-cip {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  padding: var(--space-1) var(--space-3);
  border: 1px solid var(--info-border);
  border-radius: var(--radius-pill);
  background: var(--info-soft);
  color: var(--info-on-soft);
  font-size: var(--font-2xs);
  font-weight: var(--weight-medium);
  max-width: 100%;
  overflow-wrap: anywhere;
}
.mesaj-cip--link {
  text-decoration: none;
}
.mesaj-cip--link:hover,
.mesaj-cip--link:focus-visible {
  border-color: var(--accent-border);
  outline: none;
}
.sesli-mesaj {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-wrap: wrap;
  margin: var(--space-1) 0;
}
.sesli-ikon {
  color: var(--accent-text);
  font-size: var(--font-lg);
}
.sesli-player {
  max-width: 100%;
  height: 40px;
  min-width: 200px;
}
.sesli-sure {
  font-size: var(--font-xs);
  color: var(--text-muted);
  font-variant-numeric: tabular-nums;
}
.duyuru-bilgi {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-3) var(--space-5);
  border: 1px solid var(--warning-border);
  border-radius: var(--radius-md);
  background: var(--warning-soft);
  color: var(--warning-on-soft);
  font-size: var(--font-sm);
  flex-shrink: 0;
}
.mesaj-giris.duyuru-kilitli {
  opacity: 0.72;
}
.mesaj-giris.duyuru-kilitli .duyuru-kilitli-btn {
  pointer-events: none;
}
.ic-not-secim {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  font-size: var(--font-xs);
  color: var(--text-secondary);
  white-space: nowrap;
  cursor: pointer;
  user-select: none;
  flex-shrink: 0;
}
.ic-not-secim input {
  width: 16px;
  height: 16px;
  accent-color: var(--accent);
  cursor: pointer;
}
.ic-not-secim:focus-within {
  outline: 2px solid var(--accent-border);
  outline-offset: 2px;
  border-radius: var(--radius-xs);
}
.ses-btn {
  color: var(--text-secondary);
  flex-shrink: 0;
}
.ses-btn:hover {
  color: var(--accent-text);
  background: var(--accent-soft);
}
.ses-kayit-cubugu {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-3) var(--space-5);
  border: 1px solid var(--danger-border);
  border-radius: var(--radius-md);
  background: var(--danger-soft);
  color: var(--danger-on-soft);
  flex-shrink: 0;
  flex-wrap: wrap;
}
.ses-kayit-nokta {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: var(--danger);
  animation: ses-nabiz 1s ease-in-out infinite;
}
.ses-kayit-metin {
  flex: 1;
  min-width: 0;
  font-size: var(--font-sm);
  font-variant-numeric: tabular-nums;
}
@keyframes ses-nabiz {
  0%,
  100% {
    opacity: 1;
    transform: scale(1);
  }
  50% {
    opacity: 0.45;
    transform: scale(0.82);
  }
}
@media (max-width: 640px) {
  .ekip-arac-btn {
    min-width: var(--dokunma-hedef);
    min-height: var(--dokunma-hedef);
  }
  .mesaj-aksiyonlar {
    flex: 1 1 100%;
    margin-left: 0;
    order: 6;
  }
  .mesaj-ic-not {
    order: 5;
  }
  .mesaj-giris {
    flex-wrap: wrap;
    gap: var(--space-2);
  }
  .mesaj-giris .p-button {
    min-width: var(--dokunma-hedef);
    min-height: var(--dokunma-hedef);
  }
  .mesaj-input {
    flex: 1 1 140px;
  }
  .ic-not-secim {
    min-height: var(--dokunma-hedef);
    order: 5;
  }
  .mesaj-giris .gonder-btn {
    order: 4;
  }
  .mesaj-giris .ses-btn {
    order: 3;
  }
  .sesli-player {
    min-width: 0;
    width: 100%;
  }
}
@media (prefers-reduced-motion: reduce) {
  .mesaj.vurgulu,
  .ses-kayit-nokta {
    animation: none;
  }
  .goruldu-btn,
  .oda-ogesi,
  .sabit-oge {
    transition: none;
  }
}
</style>
