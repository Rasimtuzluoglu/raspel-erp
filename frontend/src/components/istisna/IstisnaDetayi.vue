<template>
  <div class="ist-icerik">
    <PageHeader
      :title="vaka?.baslik || t('istisna.detay.detayBaslik')"
      :subtitle="vaka?.vakaNo || ''"
      icon="pi pi-exclamation-triangle"
    >
      <template #actions>
        <Button
          :label="t('istisna.geri')"
          icon="pi pi-arrow-left"
          size="small"
          outlined
          data-test="istisna-geri"
          @click="emit('geri')"
        />
        <Button
          :label="t('istisna.yenile')"
          icon="pi pi-refresh"
          size="small"
          text
          :loading="yukleniyor"
          data-test="istisna-detay-yenile"
          @click="detayYukle()"
        />
      </template>
    </PageHeader>

    <div
      v-if="yukleniyor && !vaka"
      class="ist-iskelet-liste"
      aria-hidden="true"
      data-test="istisna-detay-yukleniyor"
    >
      <span
        v-for="satir in 4"
        :key="satir"
        class="ist-iskelet"
      />
    </div>

    <div
      v-else-if="hata && !vaka"
      class="ist-hata-kutu"
      role="alert"
      data-test="istisna-detay-hata"
    >
      <i
        class="pi pi-exclamation-triangle"
        aria-hidden="true"
      />
      <div class="ist-kutu-icerik">
        <p class="ist-kutu-metin">
          {{ hata }}
        </p>
      </div>
      <Button
        :label="t('istisna.yenile')"
        icon="pi pi-refresh"
        size="small"
        outlined
        @click="detayYukle()"
      />
    </div>

    <template v-else-if="vaka">
      <div class="ist-chip-liste">
        <span
          class="ist-rozet"
          :class="durumSinifi(vaka.durum)"
          data-test="istisna-detay-durum"
        >{{ durumEtiketi(vaka.durum, t) }}</span>
        <span
          class="ist-rozet"
          :class="onemSinifi(vaka.onem)"
        >{{ onemEtiketi(vaka.onem, t) }}</span>
        <span class="ist-rozet">{{ kategoriEtiketi(vaka.kategori, t) }}</span>
        <span
          class="ist-rozet"
          :class="slaSinifi(vaka.slaDurumu)"
        >{{ slaEtiketi(vaka.slaDurumu, t) }}</span>
        <span
          v-if="vaka.tekrarSayisi > 1"
          class="ist-rozet ist-rozet--notr"
        >{{ t('istisna.tablo.tekrarChip', { n: vaka.tekrarSayisi }) }}</span>
        <span class="ist-rozet">{{ kaynakEtiketi(vaka.kaynak, t) }}</span>
        <span
          v-if="vaka.kaynakDuzeldi"
          class="ist-rozet ist-rozet--uyari"
          data-test="istisna-kaynak-duzeldi"
        >
          <i
            class="pi pi-check"
            aria-hidden="true"
          />
          {{ t('istisna.detay.kaynakDuzeldi') }}
        </span>
      </div>

      <div
        v-if="canWrite || canAdmin"
        class="ist-kart"
      >
        <div class="ist-aksiyon-bar">
          <Button
            v-if="canWrite && vaka.sorumluKullaniciId == null && !vakaKapali"
            :label="t('istisna.aksiyon.ustlen')"
            icon="pi pi-user-plus"
            size="small"
            :loading="islemde"
            data-test="istisna-aksiyon-ustlen"
            @click="ustlen"
          />
          <Button
            v-if="canWrite && !vakaKapali"
            :label="t('istisna.aksiyon.ata')"
            icon="pi pi-user-edit"
            size="small"
            outlined
            data-test="istisna-aksiyon-ata"
            @click="ataAc"
          />
          <Button
            v-if="canWrite && ['ACIK', 'ATANDI', 'BEKLEMEDE', 'COZULDU'].includes(vaka.durum)"
            :label="t('istisna.aksiyon.incelemeyeAl')"
            icon="pi pi-search"
            size="small"
            outlined
            :loading="islemde"
            data-test="istisna-aksiyon-incele"
            @click="incelemeyeAl"
          />
          <Button
            v-if="canWrite && !vakaKapali && vaka.durum !== 'BEKLEMEDE'"
            :label="t('istisna.aksiyon.beklemeyeAl')"
            icon="pi pi-pause"
            size="small"
            outlined
            data-test="istisna-aksiyon-beklet"
            @click="bekleAc"
          />
          <Button
            v-if="canWrite && ['ACIK', 'ATANDI', 'INCELENIYOR', 'BEKLEMEDE'].includes(vaka.durum)"
            :label="t('istisna.aksiyon.cozuldu')"
            icon="pi pi-check-circle"
            size="small"
            data-test="istisna-aksiyon-cozum"
            @click="cozumAc"
          />
          <Button
            v-if="canWrite && vaka.durum === 'COZULDU'"
            :label="t('istisna.aksiyon.kapat')"
            icon="pi pi-lock"
            size="small"
            data-test="istisna-aksiyon-kapat"
            @click="kapatAc"
          />
          <Button
            v-if="canWrite && !vakaKapali"
            :label="t('istisna.aksiyon.yokSay')"
            icon="pi pi-ban"
            size="small"
            outlined
            severity="secondary"
            data-test="istisna-aksiyon-yoksay"
            @click="redAc('YOK_SAYILDI')"
          />
          <Button
            v-if="canWrite && !vakaKapali"
            :label="t('istisna.aksiyon.iptal')"
            icon="pi pi-times-circle"
            size="small"
            outlined
            severity="danger"
            data-test="istisna-aksiyon-iptal"
            @click="redAc('IPTAL')"
          />
          <Button
            v-if="canWrite && vakaKapali"
            :label="t('istisna.aksiyon.yenidenAc')"
            icon="pi pi-refresh"
            size="small"
            data-test="istisna-aksiyon-yeniden-ac"
            @click="yenidenAcAc"
          />
          <Button
            v-if="canAdmin && !vakaKapali"
            :label="t('istisna.aksiyon.slaUzat')"
            icon="pi pi-clock"
            size="small"
            outlined
            data-test="istisna-aksiyon-sla-uzat"
            @click="slaAc"
          />
        </div>
      </div>

      <div class="ist-kart">
        <h2 class="ist-kart-baslik">
          {{ t('istisna.detay.detayBaslik') }}
        </h2>
        <p
          v-if="vaka.aciklama"
          class="ist-detay-aciklama"
        >
          {{ vaka.aciklama }}
        </p>
        <div class="ist-meta-grid">
          <div class="ist-meta-alan">
            <span class="ist-meta-etiket">{{ t('istisna.detay.sorumlu') }}</span>
            <span class="ist-meta-deger">
              <template v-if="vaka.sorumluKullaniciAd">
                {{ vaka.sorumluKullaniciAd }}
              </template>
              <template v-else-if="vaka.sorumluRol">
                {{ t('istisna.detay.detayRolKuyrugu', { rol: vaka.sorumluRol }) }}
              </template>
              <template v-else>
                {{ t('istisna.tablo.atanmamis') }}
              </template>
            </span>
          </div>
          <div class="ist-meta-alan">
            <span class="ist-meta-etiket">{{ t('istisna.detay.slaSonTarih') }}</span>
            <span class="ist-meta-deger">{{ formatTarihSaat(vaka.sonTarih) }}</span>
          </div>
          <div class="ist-meta-alan">
            <span class="ist-meta-etiket">{{ t('istisna.detay.slaUyariTarih') }}</span>
            <span class="ist-meta-deger">{{ formatTarihSaat(vaka.slaUyariTarihi) }}</span>
          </div>
          <div class="ist-meta-alan">
            <span class="ist-meta-etiket">{{ t('istisna.detay.tekrarSayisi') }}</span>
            <span class="ist-meta-deger">{{ vaka.tekrarSayisi ?? 0 }}</span>
          </div>
          <div class="ist-meta-alan">
            <span class="ist-meta-etiket">{{ t('istisna.detay.ilkTespit') }}</span>
            <span class="ist-meta-deger">{{ formatTarihSaat(vaka.ilkTespit) }}</span>
          </div>
          <div class="ist-meta-alan">
            <span class="ist-meta-etiket">{{ t('istisna.detay.sonTespit') }}</span>
            <span class="ist-meta-deger">{{ formatTarihSaat(vaka.sonTespit) }}</span>
          </div>
          <div class="ist-meta-alan">
            <span class="ist-meta-etiket">{{ t('istisna.detay.detayKaynak') }}</span>
            <span class="ist-meta-deger">{{ kaynakEtiketi(vaka.kaynak, t) }}</span>
          </div>
          <div class="ist-meta-alan">
            <span class="ist-meta-etiket">{{ t('istisna.detay.detayKaynakTuru') }}</span>
            <span class="ist-meta-deger">{{ vaka.kaynakTuru || '-' }}<template v-if="vaka.kaynakNo"> · {{ vaka.kaynakNo }}</template></span>
          </div>
          <div
            v-if="vaka.correlationId"
            class="ist-meta-alan"
          >
            <span class="ist-meta-etiket">{{ t('istisna.detay.correlationId') }}</span>
            <span class="ist-meta-deger ist-satir-grup">
              <code>{{ vaka.correlationId }}</code>
              <button
                type="button"
                class="ist-link"
                data-test="istisna-korelasyon-kopyala"
                @click="kopyalaCorrelation"
              >{{ t('istisna.detay.kopyala') }}</button>
            </span>
          </div>
          <div
            v-if="ilgiliRota"
            class="ist-meta-alan"
          >
            <span class="ist-meta-etiket">{{ t('istisna.detay.ilgiliKayit') }}</span>
            <RouterLink
              class="ist-link"
              :to="ilgiliRota"
              data-test="istisna-ilgili-kayit"
            >
              {{ t('istisna.detay.ilgiliKayitAc') }}
            </RouterLink>
          </div>
          <div
            v-if="vaka.cozumleyenKullaniciAd"
            class="ist-meta-alan"
          >
            <span class="ist-meta-etiket">{{ t('istisna.detay.cozumleyen') }}</span>
            <span class="ist-meta-deger">{{ vaka.cozumleyenKullaniciAd }}</span>
          </div>
          <div
            v-if="vaka.cozumAciklamasi"
            class="ist-meta-alan"
          >
            <span class="ist-meta-etiket">{{ t('istisna.detay.cozumAciklamasi') }}</span>
            <span class="ist-meta-deger">{{ vaka.cozumAciklamasi }}</span>
          </div>
          <div
            v-if="vaka.beklemeNedeni"
            class="ist-meta-alan"
          >
            <span class="ist-meta-etiket">{{ t('istisna.detay.detayBeklemeNedeni') }}</span>
            <span class="ist-meta-deger">{{ vaka.beklemeNedeni }}</span>
          </div>
          <div
            v-if="vaka.kapanisNedeni"
            class="ist-meta-alan"
          >
            <span class="ist-meta-etiket">{{ t('istisna.detay.detayKapanisNedeni') }}</span>
            <span class="ist-meta-deger">{{ vaka.kapanisNedeni }}</span>
          </div>
        </div>
      </div>

      <div
        class="ist-kart"
        data-test="istisna-adimlar"
      >
        <div class="ist-kart-ust">
          <h2 class="ist-kart-baslik">
            {{ t('istisna.detay.detayAdimlar') }}
          </h2>
          <Button
            v-if="canWrite && !vakaKapali"
            :label="t('istisna.detay.detayAdimEkle')"
            icon="pi pi-plus"
            size="small"
            outlined
            data-test="istisna-adim-ekle"
            @click="adimDialogAc"
          />
        </div>
        <p
          v-if="!adimlar.length"
          class="ist-alt-not"
        >
          {{ t('istisna.detay.adimlarBos') }}
        </p>
        <ol
          v-else
          class="ist-adim-liste"
        >
          <li
            v-for="adim in adimlar"
            :key="adim.id"
            class="ist-adim"
            :class="{ 'ist-adim--tamam': adim.tamamlandi === true }"
            :data-test="`istisna-adim-${adim.id}`"
          >
            <div class="ist-adim-ust">
              <label
                class="ist-adim-onay"
                :for="`istisna-adim-onay-${adim.id}`"
              >
                <Checkbox
                  :input-id="`istisna-adim-onay-${adim.id}`"
                  :model-value="adim.tamamlandi === true"
                  binary
                  :disabled="!canWrite || vakaKapali"
                  :aria-label="`${t('istisna.adim.tamamlandi')} ${adim.baslik}`"
                  :data-test="`istisna-adim-onay-${adim.id}`"
                  @update:model-value="(deger) => adimTamamla(adim, deger)"
                />
                <span class="ist-adim-baslik">{{ adim.baslik }}</span>
              </label>
              <span
                class="ist-rozet"
                :class="adim.zorunlu ? 'ist-rozet--uyari' : 'ist-rozet--notr'"
              >{{ adim.zorunlu ? t('istisna.adim.zorunlu') : t('istisna.adim.opsiyonel') }}</span>
            </div>
            <p
              v-if="adim.aciklama"
              class="ist-alt-not"
            >
              {{ adim.aciklama }}
            </p>
            <div
              v-if="canWrite && !vakaKapali"
              class="ist-adim-alt"
            >
              <InputText
                v-model="notaTaslak[adim.id]"
                class="ist-adim-not"
                :placeholder="t('istisna.adim.notPlaceholder')"
                :aria-label="`${t('istisna.adim.not')} ${adim.baslik}`"
              />
              <Button
                :label="t('istisna.adim.notKaydet')"
                icon="pi pi-check"
                size="small"
                text
                :loading="islemde"
                @click="adimNotuKaydet(adim)"
              />
            </div>
            <p
              v-else-if="adim.not"
              class="ist-alt-not"
            >
              <strong>{{ t('istisna.adim.not') }}:</strong> {{ adim.not }}
            </p>
          </li>
        </ol>
      </div>

      <div
        class="ist-kart"
        data-test="istisna-kanit"
      >
        <h2 class="ist-kart-baslik">
          {{ t('istisna.detay.kanit') }}
        </h2>
        <pre
          v-if="kanitVar"
          class="ist-pre"
        >{{ jsonYaz(vaka.kanit) }}</pre>
        <p
          v-else
          class="ist-alt-not"
        >
          {{ t('istisna.detay.kanitYok') }}
        </p>
      </div>

      <div
        class="ist-kart"
        data-test="istisna-gecmis"
      >
        <h2 class="ist-kart-baslik">
          {{ t('istisna.detay.gecmis') }}
        </h2>
        <div
          v-if="canWrite"
          class="ist-form-bolum"
        >
          <label
            class="sr-only"
            for="istisna-yorum"
          >{{ t('istisna.detay.yorumEkle') }}</label>
          <Textarea
            id="istisna-yorum"
            v-model="yorumMetni"
            rows="2"
            class="w-full"
            :placeholder="t('istisna.detay.yorumPlaceholder')"
            :aria-label="t('istisna.detay.yorumPlaceholder')"
          />
          <div>
            <Button
              :label="t('istisna.detay.yorumEkle')"
              icon="pi pi-comment"
              size="small"
              :loading="islemde"
              data-test="istisna-yorum-ekle"
              @click="yorumKaydet"
            />
          </div>
        </div>
        <p
          v-if="!gecmis.length"
          class="ist-alt-not"
        >
          {{ t('istisna.detay.gecmisYok') }}
        </p>
        <ol
          v-else
          class="ist-zaman-cizelgesi"
        >
          <li
            v-for="oge in gecmis"
            :key="oge.id"
            class="ist-zaman-oge"
          >
            <div class="ist-zaman-ust">
              <div class="ist-satir-grup">
                <i
                  :class="gecmisIslemIkonu(oge.islem)"
                  aria-hidden="true"
                />
                <strong>{{ oge.islem || '-' }}</strong>
                <span
                  v-if="oge.kullaniciAd"
                  class="ist-alt-not"
                >{{ oge.kullaniciAd }}</span>
              </div>
              <span class="ist-zaman-tarih">{{ formatTarihSaat(oge.olusturmaTarihi) }}</span>
            </div>
            <p
              v-if="oge.aciklama"
              class="ist-alt-not"
            >
              {{ oge.aciklama }}
            </p>
            <details
              v-if="oge.eskiDeger || oge.yeniDeger"
              class="ist-zaman-degisiklik"
            >
              <summary>{{ t('istisna.detay.degisiklik') }}</summary>
              <div class="ist-zaman-degeri">
                <span class="ist-meta-etiket">{{ t('istisna.detay.eskiDeger') }}</span>
                <pre class="ist-pre">{{ jsonYaz(oge.eskiDeger) }}</pre>
              </div>
              <div class="ist-zaman-degeri">
                <span class="ist-meta-etiket">{{ t('istisna.detay.yeniDeger') }}</span>
                <pre class="ist-pre">{{ jsonYaz(oge.yeniDeger) }}</pre>
              </div>
            </details>
          </li>
        </ol>
      </div>

      <AppDialog
        v-model:visible="ataDialog"
        :header="t('istisna.aksiyon.ataBaslik')"
        size="sm"
      >
        <div class="ist-form-bolum">
          <div
            class="ist-form-satir"
            role="group"
            :aria-label="t('istisna.aksiyon.ataBaslik')"
          >
            <Button
              :label="t('istisna.aksiyon.kullaniciyaAta')"
              size="small"
              :outlined="ataMod !== 'KULLANICI'"
              :aria-pressed="ataMod === 'KULLANICI' ? 'true' : 'false'"
              data-test="istisna-ata-mod-kullanici"
              @click="ataMod = 'KULLANICI'"
            />
            <Button
              :label="t('istisna.aksiyon.roleBirak')"
              size="small"
              :outlined="ataMod !== 'ROL'"
              :aria-pressed="ataMod === 'ROL' ? 'true' : 'false'"
              data-test="istisna-ata-mod-rol"
              @click="ataMod = 'ROL'"
            />
          </div>
          <div
            v-if="ataMod === 'KULLANICI'"
            class="ist-form-alan"
          >
            <label for="istisna-ata-kullanici">{{ t('istisna.aksiyon.hedefKullanici') }}</label>
            <Select
              id="istisna-ata-kullanici"
              v-model="ataKullaniciId"
              :options="kullaniciSecenekleri"
              option-label="label"
              option-value="value"
              class="w-full"
              :aria-label="t('istisna.aksiyon.hedefKullanici')"
            />
          </div>
          <div
            v-else
            class="ist-form-alan"
          >
            <label for="istisna-ata-rol">{{ t('istisna.aksiyon.hedefRol') }}</label>
            <Select
              id="istisna-ata-rol"
              v-model="ataRol"
              :options="rolSecenekleri"
              option-label="label"
              option-value="value"
              class="w-full"
              :aria-label="t('istisna.aksiyon.hedefRol')"
            />
          </div>
        </div>
        <template #footer>
          <Button
            :label="t('istisna.vazgec')"
            icon="pi pi-times"
            text
            @click="ataDialog = false"
          />
          <Button
            :label="t('istisna.kaydet')"
            icon="pi pi-check"
            :loading="islemde"
            data-test="istisna-ata-kaydet"
            @click="ataKaydet"
          />
        </template>
      </AppDialog>

      <AppDialog
        v-model:visible="bekleDialog"
        :header="t('istisna.aksiyon.bekletBaslik')"
        size="sm"
      >
        <div class="ist-form-alan">
          <label for="istisna-bekleme-nedeni">{{ t('istisna.aksiyon.beklemeNedeni') }}</label>
          <Textarea
            id="istisna-bekleme-nedeni"
            v-model="beklemeNedeni"
            rows="3"
            class="w-full"
            :placeholder="t('istisna.aksiyon.beklemePlaceholder')"
            :aria-label="t('istisna.aksiyon.beklemeNedeni')"
          />
        </div>
        <template #footer>
          <Button
            :label="t('istisna.vazgec')"
            icon="pi pi-times"
            text
            @click="bekleDialog = false"
          />
          <Button
            :label="t('istisna.kaydet')"
            icon="pi pi-check"
            :loading="islemde"
            data-test="istisna-beklet-kaydet"
            @click="bekleKaydet"
          />
        </template>
      </AppDialog>

      <AppDialog
        v-model:visible="cozumDialog"
        :header="t('istisna.aksiyon.cozumBaslik')"
        size="sm"
      >
        <div class="ist-form-bolum">
          <div
            v-if="eksikZorunluAdimlar.length"
            class="ist-uyari-kutu"
          >
            <i
              class="pi pi-exclamation-triangle"
              aria-hidden="true"
            />
            <span>{{ t('istisna.aksiyon.cozumAdimUyarisi') }}</span>
          </div>
          <div class="ist-form-alan">
            <label for="istisna-cozum-aciklamasi">{{ t('istisna.aksiyon.cozumAciklama') }}</label>
            <Textarea
              id="istisna-cozum-aciklamasi"
              v-model="cozumAciklamasi"
              rows="3"
              class="w-full"
              :placeholder="t('istisna.aksiyon.cozumPlaceholder')"
              :aria-label="t('istisna.aksiyon.cozumAciklama')"
            />
          </div>
        </div>
        <template #footer>
          <Button
            :label="t('istisna.vazgec')"
            icon="pi pi-times"
            text
            @click="cozumDialog = false"
          />
          <Button
            :label="t('istisna.kaydet')"
            icon="pi pi-check"
            :loading="islemde"
            data-test="istisna-cozum-kaydet"
            @click="cozumKaydet"
          />
        </template>
      </AppDialog>

      <AppDialog
        v-model:visible="kapatDialog"
        :header="t('istisna.aksiyon.kapatBaslik')"
        size="sm"
      >
        <div class="ist-form-alan">
          <label for="istisna-kapanis-nedeni">{{ t('istisna.aksiyon.kapanisNedeni') }}</label>
          <Textarea
            id="istisna-kapanis-nedeni"
            v-model="kapanisNedeni"
            rows="3"
            class="w-full"
            :placeholder="t('istisna.aksiyon.kapanisPlaceholder')"
            :aria-label="t('istisna.aksiyon.kapanisNedeni')"
          />
        </div>
        <template #footer>
          <Button
            :label="t('istisna.vazgec')"
            icon="pi pi-times"
            text
            @click="kapatDialog = false"
          />
          <Button
            :label="t('istisna.kaydet')"
            icon="pi pi-check"
            :loading="islemde"
            data-test="istisna-kapat-kaydet"
            @click="kapatKaydet"
          />
        </template>
      </AppDialog>

      <AppDialog
        v-model:visible="redDialog"
        :header="redBaslik"
        size="sm"
      >
        <div class="ist-form-alan">
          <label for="istisna-red-gerekce">{{ t('istisna.aksiyon.gerekce') }}</label>
          <Textarea
            id="istisna-red-gerekce"
            v-model="redGerekce"
            rows="3"
            class="w-full"
            :placeholder="t('istisna.aksiyon.gerekcePlaceholder')"
            :aria-label="t('istisna.aksiyon.gerekce')"
          />
        </div>
        <template #footer>
          <Button
            :label="t('istisna.vazgec')"
            icon="pi pi-times"
            text
            @click="redDialog = false"
          />
          <Button
            :label="t('istisna.kaydet')"
            icon="pi pi-check"
            :loading="islemde"
            data-test="istisna-red-kaydet"
            @click="redKaydet"
          />
        </template>
      </AppDialog>

      <AppDialog
        v-model:visible="yenidenDialog"
        :header="t('istisna.aksiyon.yenidenAcBaslik')"
        size="sm"
      >
        <div class="ist-form-alan">
          <label for="istisna-yeniden-gerekce">{{ t('istisna.aksiyon.gerekce') }}</label>
          <Textarea
            id="istisna-yeniden-gerekce"
            v-model="yenidenGerekce"
            rows="3"
            class="w-full"
            :placeholder="t('istisna.aksiyon.gerekcePlaceholder')"
            :aria-label="t('istisna.aksiyon.gerekce')"
          />
        </div>
        <template #footer>
          <Button
            :label="t('istisna.vazgec')"
            icon="pi pi-times"
            text
            @click="yenidenDialog = false"
          />
          <Button
            :label="t('istisna.kaydet')"
            icon="pi pi-check"
            :loading="islemde"
            data-test="istisna-yeniden-kaydet"
            @click="yenidenAcKaydet"
          />
        </template>
      </AppDialog>

      <AppDialog
        v-model:visible="slaDialog"
        :header="t('istisna.aksiyon.slaUzatBaslik')"
        size="sm"
      >
        <div class="ist-form-bolum">
          <div
            class="ist-form-satir"
            role="group"
            :aria-label="t('istisna.aksiyon.slaUzatBaslik')"
          >
            <Button
              :label="t('istisna.aksiyon.slaModEkDakika')"
              size="small"
              :outlined="slaMod !== 'ekDakika'"
              :aria-pressed="slaMod === 'ekDakika' ? 'true' : 'false'"
              data-test="istisna-sla-mod-dakika"
              @click="slaMod = 'ekDakika'"
            />
            <Button
              :label="t('istisna.aksiyon.slaModTarih')"
              size="small"
              :outlined="slaMod !== 'sonTarih'"
              :aria-pressed="slaMod === 'sonTarih' ? 'true' : 'false'"
              data-test="istisna-sla-mod-tarih"
              @click="slaMod = 'sonTarih'"
            />
          </div>
          <div
            v-if="slaMod === 'ekDakika'"
            class="ist-form-alan"
          >
            <label for="istisna-sla-dakika">{{ t('istisna.aksiyon.ekDakika') }}</label>
            <InputNumber
              id="istisna-sla-dakika"
              v-model="slaDakika"
              :min="1"
              class="w-full"
              :aria-label="t('istisna.aksiyon.ekDakika')"
            />
          </div>
          <div
            v-else
            class="ist-form-alan"
          >
            <label for="istisna-sla-tarih">{{ t('istisna.aksiyon.yeniSonTarih') }}</label>
            <DatePicker
              id="istisna-sla-tarih"
              v-model="slaTarih"
              date-format="dd.mm.yy"
              class="w-full"
              :aria-label="t('istisna.aksiyon.yeniSonTarih')"
            />
          </div>
          <div class="ist-form-alan">
            <label for="istisna-sla-gerekce">{{ t('istisna.aksiyon.gerekce') }}</label>
            <Textarea
              id="istisna-sla-gerekce"
              v-model="slaGerekce"
              rows="3"
              class="w-full"
              :placeholder="t('istisna.aksiyon.gerekcePlaceholder')"
              :aria-label="t('istisna.aksiyon.gerekce')"
            />
          </div>
        </div>
        <template #footer>
          <Button
            :label="t('istisna.vazgec')"
            icon="pi pi-times"
            text
            @click="slaDialog = false"
          />
          <Button
            :label="t('istisna.kaydet')"
            icon="pi pi-check"
            :loading="islemde"
            data-test="istisna-sla-kaydet"
            @click="slaKaydet"
          />
        </template>
      </AppDialog>

      <AppDialog
        v-model:visible="adimDialog"
        :header="t('istisna.detay.detayAdimEkle')"
        size="sm"
      >
        <div class="ist-form-bolum">
          <div class="ist-form-alan">
            <label for="istisna-adim-baslik">{{ t('istisna.adim.adimBaslikAlani') }}</label>
            <InputText
              id="istisna-adim-baslik"
              v-model="adimForm.baslik"
              class="w-full"
              :aria-label="t('istisna.adim.adimBaslikAlani')"
            />
          </div>
          <div class="ist-form-alan">
            <label for="istisna-adim-aciklama">{{ t('istisna.adim.adimAciklamaAlani') }}</label>
            <Textarea
              id="istisna-adim-aciklama"
              v-model="adimForm.aciklama"
              rows="2"
              class="w-full"
              :aria-label="t('istisna.adim.adimAciklamaAlani')"
            />
          </div>
          <label class="ist-zorunlu-secim">
            <Checkbox
              v-model="adimForm.zorunlu"
              binary
              input-id="istisna-adim-zorunlu"
            />
            <span>{{ t('istisna.adim.zorunlu') }}</span>
          </label>
        </div>
        <template #footer>
          <Button
            :label="t('istisna.vazgec')"
            icon="pi pi-times"
            text
            @click="adimDialog = false"
          />
          <Button
            :label="t('istisna.kaydet')"
            icon="pi pi-check"
            :loading="islemde"
            data-test="istisna-adim-kaydet"
            @click="adimKaydet"
          />
        </template>
      </AppDialog>
    </template>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { RouterLink } from 'vue-router'
import PageHeader from '../PageHeader.vue'
import AppDialog from '../AppDialog.vue'
import { istisnaAPI } from '../../api/index.js'
import { useAuthStore } from '../../stores/authStore.js'
import { useToastBildirim } from '../../composables/useToastBildirim.js'
import { formatTarihSaat } from '../../utils/format.js'
import {
  KAPALI_DURUMLAR,
  adimlarSirali,
  bosMu,
  durumEtiketi,
  durumSinifi,
  gecmisIslemIkonu,
  gecmisSirali,
  hataMesajiAl,
  jsonYaz,
  kategoriEtiketi,
  kaynakEtiketi,
  kaynakRota,
  kullaniciEtiketi,
  onemEtiketi,
  onemSinifi,
  slaEtiketi,
  slaSinifi,
  tarihPayload
} from './istisnaYardimci.js'

const props = defineProps({
  vakaId: { type: [String, Number], required: true }
})

const emit = defineEmits(['geri', 'guncellendi'])
const { t } = useI18n()
const authStore = useAuthStore()
const toast = useToastBildirim()

const canWrite = computed(() => authStore.hasPermission('ISTISNA_WRITE'))
const canAdmin = computed(() => authStore.isAdmin || authStore.hasPermission('ISTISNA_ADMIN'))

const vaka = ref(null)
const yukleniyor = ref(false)
const hata = ref('')
const islemde = ref(false)
const kullanicilar = ref([])
const roller = ref([])
const notaTaslak = reactive({})
const yorumMetni = ref('')

const ataDialog = ref(false)
const ataMod = ref('KULLANICI')
const ataKullaniciId = ref(null)
const ataRol = ref('')

const bekleDialog = ref(false)
const beklemeNedeni = ref('')

const cozumDialog = ref(false)
const cozumAciklamasi = ref('')

const kapatDialog = ref(false)
const kapanisNedeni = ref('')

const redDialog = ref(false)
const redDurum = ref('YOK_SAYILDI')
const redGerekce = ref('')

const yenidenDialog = ref(false)
const yenidenGerekce = ref('')

const slaDialog = ref(false)
const slaMod = ref('ekDakika')
const slaDakika = ref(null)
const slaTarih = ref(null)
const slaGerekce = ref('')

const adimDialog = ref(false)
const adimForm = reactive({ baslik: '', aciklama: '', zorunlu: false })

const vakaKapali = computed(() => Boolean(vaka.value && KAPALI_DURUMLAR.includes(vaka.value.durum)))
const adimlar = computed(() => adimlarSirali(vaka.value?.adimlar))
const gecmis = computed(() => gecmisSirali(vaka.value?.gecmis))
const kanitVar = computed(() => !bosMu(vaka.value?.kanit))
const ilgiliRota = computed(() => kaynakRota(vaka.value?.kaynakTuru))
const eksikZorunluAdimlar = computed(() =>
  adimlar.value.filter((adim) => adim.zorunlu && adim.tamamlandi !== true)
)
const redBaslik = computed(() =>
  redDurum.value === 'IPTAL' ? t('istisna.aksiyon.iptalBaslik') : t('istisna.aksiyon.yokSayBaslik')
)

const kullaniciSecenekleri = computed(() =>
  (kullanicilar.value || []).map((k) => ({
    value: k.id,
    label: kullaniciEtiketi(k) || String(k.id)
  }))
)
const rolSecenekleri = computed(() => (roller.value || []).map((rol) => ({ value: rol, label: rol })))

const notlariEsitle = () => {
  const mevcut = new Set()
  for (const adim of vaka.value?.adimlar || []) {
    mevcut.add(String(adim.id))
    if (!(adim.id in notaTaslak)) notaTaslak[adim.id] = adim.not || ''
  }
  for (const anahtar of Object.keys(notaTaslak)) {
    if (!mevcut.has(String(anahtar))) delete notaTaslak[anahtar]
  }
}

const detayYukle = async (sessiz = false) => {
  if (!sessiz) {
    yukleniyor.value = true
    hata.value = ''
  }
  try {
    const res = await istisnaAPI.detay(props.vakaId)
    vaka.value = res?.data || null
    if (!vaka.value) hata.value = t('istisna.hata.yukleme')
    notlariEsitle()
  } catch (err) {
    if (!sessiz) {
      hata.value = hataMesajiAl(err, t)
      vaka.value = null
    }
  } finally {
    if (!sessiz) yukleniyor.value = false
  }
}

const secenekleriYukle = async () => {
  const sessiz = { meta: { sessiz: true } }
  const [kullaniciSonuc, rolSonuc] = await Promise.allSettled([
    istisnaAPI.kullanicilar(sessiz),
    istisnaAPI.roller(sessiz)
  ])
  if (kullaniciSonuc.status === 'fulfilled') {
    const veri = kullaniciSonuc.value?.data
    kullanicilar.value = Array.isArray(veri) ? veri : []
  }
  if (rolSonuc.status === 'fulfilled') {
    const veri = rolSonuc.value?.data
    roller.value = Array.isArray(veri) ? veri : []
  }
}

const aksiyonCalistir = async (islem, basariAnahtari = 'istisna.aksiyon.durumGuncellendi') => {
  if (islemde.value) return false
  islemde.value = true
  try {
    await islem()
    toast.basarili(t(basariAnahtari))
    await detayYukle(true)
    emit('guncellendi', vaka.value)
    return true
  } catch (err) {
    toast.hata(hataMesajiAl(err, t))
    return false
  } finally {
    islemde.value = false
  }
}

const ustlen = () =>
  aksiyonCalistir(() => istisnaAPI.ustlen(vaka.value.id), 'istisna.aksiyon.ustlendi')

const incelemeyeAl = () =>
  aksiyonCalistir(
    () => istisnaAPI.durum(vaka.value.id, { durum: 'INCELENIYOR' }),
    'istisna.aksiyon.durumGuncellendi'
  )

const ataAc = () => {
  ataMod.value = 'KULLANICI'
  ataKullaniciId.value = vaka.value?.sorumluKullaniciId ?? null
  ataRol.value = vaka.value?.sorumluRol || ''
  ataDialog.value = true
}

const ataKaydet = async () => {
  if (ataMod.value === 'KULLANICI' && ataKullaniciId.value == null) {
    toast.uyari(t('istisna.aksiyon.kullaniciSecin'))
    return
  }
  if (ataMod.value === 'ROL' && !ataRol.value) {
    toast.uyari(t('istisna.aksiyon.rolSecin'))
    return
  }
  const govde =
    ataMod.value === 'KULLANICI'
      ? { sorumluKullaniciId: ataKullaniciId.value }
      : { sorumluKullaniciId: null, sorumluRol: ataRol.value }
  const tamam = await aksiyonCalistir(
    () => istisnaAPI.ata(vaka.value.id, govde),
    'istisna.aksiyon.atandi'
  )
  if (tamam) ataDialog.value = false
}

const bekleAc = () => {
  beklemeNedeni.value = ''
  bekleDialog.value = true
}

const bekleKaydet = async () => {
  const neden = beklemeNedeni.value.trim()
  if (!neden) {
    toast.uyari(t('istisna.aksiyon.beklemeNedeniZorunlu'))
    return
  }
  const tamam = await aksiyonCalistir(() =>
    istisnaAPI.durum(vaka.value.id, { durum: 'BEKLEMEDE', beklemeNedeni: neden })
  )
  if (tamam) bekleDialog.value = false
}

const cozumAc = () => {
  cozumAciklamasi.value = ''
  cozumDialog.value = true
}

const cozumKaydet = async () => {
  const aciklama = cozumAciklamasi.value.trim()
  if (!aciklama) {
    toast.uyari(t('istisna.aksiyon.cozumZorunlu'))
    return
  }
  const tamam = await aksiyonCalistir(() =>
    istisnaAPI.durum(vaka.value.id, { durum: 'COZULDU', cozumAciklamasi: aciklama })
  )
  if (tamam) cozumDialog.value = false
}

const kapatAc = () => {
  kapanisNedeni.value = ''
  kapatDialog.value = true
}

const kapatKaydet = async () => {
  const neden = kapanisNedeni.value.trim()
  const govde = { durum: 'KAPATILDI' }
  if (neden) govde.kapanisNedeni = neden
  const tamam = await aksiyonCalistir(() => istisnaAPI.durum(vaka.value.id, govde))
  if (tamam) kapatDialog.value = false
}

const redAc = (durum) => {
  redDurum.value = durum
  redGerekce.value = ''
  redDialog.value = true
}

const redKaydet = async () => {
  const gerekce = redGerekce.value.trim()
  if (!gerekce) {
    toast.uyari(t('istisna.aksiyon.gerekceZorunlu'))
    return
  }
  const tamam = await aksiyonCalistir(() =>
    istisnaAPI.durum(vaka.value.id, { durum: redDurum.value, gerekce })
  )
  if (tamam) redDialog.value = false
}

const yenidenAcAc = () => {
  yenidenGerekce.value = ''
  yenidenDialog.value = true
}

const yenidenAcKaydet = async () => {
  const gerekce = yenidenGerekce.value.trim()
  if (!gerekce) {
    toast.uyari(t('istisna.aksiyon.gerekceZorunlu'))
    return
  }
  const tamam = await aksiyonCalistir(
    () => istisnaAPI.yenidenAc(vaka.value.id, { gerekce }),
    'istisna.aksiyon.yenidenAcildi'
  )
  if (tamam) yenidenDialog.value = false
}

const slaAc = () => {
  slaMod.value = 'ekDakika'
  slaDakika.value = null
  slaTarih.value = null
  slaGerekce.value = ''
  slaDialog.value = true
}

const slaKaydet = async () => {
  const gerekce = slaGerekce.value.trim()
  if (!gerekce) {
    toast.uyari(t('istisna.aksiyon.gerekceZorunlu'))
    return
  }
  let govde
  if (slaMod.value === 'ekDakika') {
    const dakika = Number(slaDakika.value)
    if (!dakika || dakika <= 0) {
      toast.uyari(t('istisna.aksiyon.slaDegerGerekli'))
      return
    }
    govde = { ekDakika: dakika, gerekce }
  } else {
    const sonTarih = tarihPayload(slaTarih.value)
    if (!sonTarih) {
      toast.uyari(t('istisna.aksiyon.slaDegerGerekli'))
      return
    }
    govde = { sonTarih, gerekce }
  }
  const tamam = await aksiyonCalistir(
    () => istisnaAPI.sonTarih(vaka.value.id, govde),
    'istisna.aksiyon.slaUzatildi'
  )
  if (tamam) slaDialog.value = false
}

const adimDialogAc = () => {
  adimForm.baslik = ''
  adimForm.aciklama = ''
  adimForm.zorunlu = false
  adimDialog.value = true
}

const adimKaydet = async () => {
  const baslik = adimForm.baslik.trim()
  if (!baslik) {
    toast.uyari(t('istisna.adim.baslikZorunlu'))
    return
  }
  const govde = {
    baslik,
    aciklama: adimForm.aciklama.trim() || undefined,
    zorunlu: adimForm.zorunlu === true
  }
  const tamam = await aksiyonCalistir(
    () => istisnaAPI.adimEkle(vaka.value.id, govde),
    'istisna.adim.eklendi'
  )
  if (tamam) adimDialog.value = false
}

const adimTamamla = (adim, deger) =>
  aksiyonCalistir(
    () => istisnaAPI.adimGuncelle(vaka.value.id, adim.id, { tamamlandi: deger === true }),
    'istisna.adim.adimGuncellendi'
  )

const adimNotuKaydet = (adim) =>
  aksiyonCalistir(
    () =>
      istisnaAPI.adimGuncelle(vaka.value.id, adim.id, {
        not: String(notaTaslak[adim.id] ?? '')
      }),
    'istisna.adim.adimGuncellendi'
  )

const yorumKaydet = async () => {
  const metin = yorumMetni.value.trim()
  if (!metin) {
    toast.uyari(t('istisna.detay.yorumZorunlu'))
    return
  }
  const tamam = await aksiyonCalistir(
    () => istisnaAPI.yorumEkle(vaka.value.id, { not: metin }),
    'istisna.detay.yorumEklendi'
  )
  if (tamam) yorumMetni.value = ''
}

const kopyalaCorrelation = async () => {
  if (!vaka.value?.correlationId) return
  try {
    await navigator.clipboard.writeText(String(vaka.value.correlationId))
    toast.basarili(t('istisna.detay.kopyalandi'))
  } catch {
    /* pano erisimi yoksa sessiz gec */
  }
}

watch(
  () => props.vakaId,
  () => {
    vaka.value = null
    detayYukle()
  }
)

onMounted(() => {
  detayYukle()
  secenekleriYukle()
})
</script>
