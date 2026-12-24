<template>
  <Drawer
    :visible="visible"
    position="right"
    :header="t('calisma.gorevDetayi')"
    class="cd-drawer"
    :style="{ width: '640px' }"
    :breakpoints="{ '575px': '96vw' }"
    @update:visible="emit('update:visible', $event)"
  >
    <div
      v-if="yukleniyor && !gorev"
      class="cd-iskelet"
      aria-hidden="true"
    >
      <SkeletonLoader
        :count="5"
        height="36px"
      />
    </div>

    <div
      v-else-if="hata && !gorev"
      class="cd-hata-kutu"
      role="alert"
    >
      <i
        class="pi pi-exclamation-triangle"
        aria-hidden="true"
      />
      <span>{{ hata }}</span>
      <Button
        type="button"
        :label="t('calisma.tekrarDene')"
        icon="pi pi-refresh"
        size="small"
        outlined
        @click="yukleDetay(gorevId)"
      />
    </div>

    <div
      v-else-if="gorev"
      class="cd-icerik"
      data-test="calisma-detay"
    >
      <header class="cd-ust">
        <h2 class="cd-baslik">
          {{ gorev.baslik }}
        </h2>
        <div class="cd-etiketler">
          <span
            class="cd-etiket"
            :class="durumSinifi(gorev.durum)"
          >{{ durumEtiketi(t, gorev.durum) }}</span>
          <span
            class="cd-etiket"
            :class="oncelikSinifi(gorev.oncelik)"
          >{{ oncelikEtiketi(t, gorev.oncelik) }}</span>
          <span
            v-if="gorev.gecikti"
            class="cd-etiket cd-etiket--gecikti"
          >{{ t('calisma.gunGecikme', { n: gorev.gecikmeGun || 0 }) }}</span>
          <span
            v-if="gorev.onayGerekli"
            class="cd-etiket"
            :class="gorev.onayDurumu === 'ONAYLANDI' ? 'cg-durum--tamam' : gorev.onayDurumu === 'REDDEDILDI' ? 'cg-durum--iptal' : 'cg-durum--onay'"
          >{{ t('calisma.onayBilgisi') }}: {{ onayDurumuEtiketi(t, gorev.onayDurumu) }}</span>
          <span
            v-if="gorev.gorunurluk"
            class="cd-etiket cd-etiket--notr"
          >{{ gorunurlukEtiketi(t, gorev.gorunurluk) }}</span>
        </div>
      </header>

      <div class="cd-aksiyonlar">
        <div
          v-if="yetki('durumDegistir')"
          class="cd-durum-alan"
        >
          <span class="cd-etiket-metin">{{ t('calisma.durum') }}</span>
          <Select
            :input-id="`cd-durum-${gorev.id}`"
            :model-value="gorev.durum"
            :options="durumSecenekleri"
            option-label="label"
            option-value="value"
            class="cd-durum-sec"
            :disabled="islemYukleniyor"
            :aria-label="t('calisma.durumDegistir')"
            @update:model-value="durumDegistir"
          />
        </div>
        <Button
          v-if="onayaGonderilebilir"
          type="button"
          :label="t('calisma.onayaGonder')"
          icon="pi pi-send"
          size="small"
          severity="info"
          outlined
          :loading="islemYukleniyor"
          data-test="cd-onaya-gonder"
          @click="onayaGonder"
        />
        <Button
          v-if="gorev.onayDurumu === 'BEKLIYOR' && yetki('onayla')"
          type="button"
          :label="t('calisma.onayla')"
          icon="pi pi-check"
          size="small"
          severity="success"
          outlined
          :disabled="islemYukleniyor"
          data-test="cd-onayla"
          @click="kararAc('onayla')"
        />
        <Button
          v-if="gorev.onayDurumu === 'BEKLIYOR' && yetki('onayla')"
          type="button"
          :label="t('calisma.reddet')"
          icon="pi pi-times"
          size="small"
          severity="danger"
          outlined
          :disabled="islemYukleniyor"
          data-test="cd-reddet"
          @click="kararAc('reddet')"
        />
        <Button
          v-if="yenidenAcilabilir"
          type="button"
          :label="t('calisma.yenidenAc')"
          icon="pi pi-replay"
          size="small"
          severity="secondary"
          outlined
          :disabled="islemYukleniyor"
          data-test="cd-yeniden-ac"
          @click="kararAc('yenidenAc')"
        />
        <Button
          v-if="yetki('atama')"
          type="button"
          :label="t('calisma.atamaDuzenle')"
          icon="pi pi-users"
          size="small"
          outlined
          :disabled="islemYukleniyor"
          @click="atamaAc"
        />
        <Button
          v-if="yetki('duzenle')"
          type="button"
          :label="t('calisma.duzenle')"
          icon="pi pi-pencil"
          size="small"
          outlined
          :disabled="islemYukleniyor"
          data-test="cd-duzenle"
          @click="emit('duzenle', gorev)"
        />
        <Button
          type="button"
          :label="t('calisma.gorevSohbeti')"
          icon="pi pi-comments"
          size="small"
          outlined
          :loading="sohbetAciliniyor"
          data-test="cd-sohbet"
          @click="sohbetAc"
        />
        <Button
          v-if="yetki('sil')"
          type="button"
          :label="t('calisma.gorevSil')"
          icon="pi pi-trash"
          size="small"
          severity="danger"
          text
          :disabled="islemYukleniyor"
          data-test="cd-sil"
          @click="silAc"
        />
      </div>

      <dl class="cd-meta">
        <div class="cd-meta-alan">
          <dt>{{ t('calisma.sorumlu') }}</dt>
          <dd>{{ gorev.sorumluAd || t('calisma.atanmamis') }}</dd>
        </div>
        <div class="cd-meta-alan">
          <dt>{{ t('calisma.departman') }}</dt>
          <dd>{{ gorev.departmanAd || '-' }}</dd>
        </div>
        <div class="cd-meta-alan">
          <dt>{{ t('calisma.olusturan') }}</dt>
          <dd>{{ gorev.olusturanAd || '-' }}</dd>
        </div>
        <div class="cd-meta-alan">
          <dt>{{ t('calisma.oncelik') }}</dt>
          <dd>{{ oncelikEtiketi(t, gorev.oncelik) }}</dd>
        </div>
        <div class="cd-meta-alan">
          <dt>{{ t('calisma.baslangicTarihi') }}</dt>
          <dd>{{ tarih(gorev.baslangicTarihi) }}</dd>
        </div>
        <div class="cd-meta-alan">
          <dt>{{ t('calisma.sonTeslimTarihi') }}</dt>
          <dd :class="{ 'cd-gecikti-metin': gorev.gecikti }">
            {{ tarih(gorev.sonTeslimTarihi) }}
          </dd>
        </div>
        <div
          v-if="gorev.tamamlanmaTarihi"
          class="cd-meta-alan"
        >
          <dt>{{ t('calisma.tamamlanmaTarihi') }}</dt>
          <dd>{{ tarihSaat(gorev.tamamlanmaTarihi) }}</dd>
        </div>
        <div
          v-if="gorev.tekrarTip && gorev.tekrarTip !== 'YOK'"
          class="cd-meta-alan"
        >
          <dt>{{ t('calisma.tekrar') }}</dt>
          <dd>
            {{ tekrarEtiketi(t, gorev.tekrarTip) }}
            <span v-if="gorev.tekrarAralik"> · {{ t('calisma.tekrarAralikDeger', { n: gorev.tekrarAralik }) }}</span>
          </dd>
        </div>
      </dl>

      <div class="cd-ilerleme-blok">
        <div class="cd-ilerleme-ust">
          <span>{{ t('calisma.ilerleme') }}</span>
          <span class="cd-ilerleme-yuzde">{{ sayi(gorev.ilerlemeYuzde) }}%</span>
        </div>
        <div
          class="cd-ilerleme"
          role="progressbar"
          :aria-label="t('calisma.ilerleme')"
          :aria-valuenow="sayi(gorev.ilerlemeYuzde)"
          aria-valuemin="0"
          aria-valuemax="100"
        >
          <span
            class="cd-ilerleme-dolgu"
            :style="{ width: `${Math.min(100, Math.max(0, sayi(gorev.ilerlemeYuzde)))}%` }"
          />
        </div>
      </div>

      <div
        v-if="gorev.atananlar?.length"
        class="cd-blok"
      >
        <h3 class="cd-blok-baslik">
          {{ t('calisma.atananlar') }}
        </h3>
        <ul class="cd-kisi-listesi">
          <li
            v-for="a in gorev.atananlar"
            :key="a.kullaniciId"
            class="cd-kisi"
          >
            <i
              class="pi pi-user"
              aria-hidden="true"
            />
            <span>{{ a.ad || kullaniciEtiketi(a.kullaniciId) }}</span>
            <span
              v-if="a.rol"
              class="cd-rol"
            >{{ t('calisma.rolEtiket', { rol: a.rol }) }}</span>
          </li>
        </ul>
      </div>

      <div
        v-if="gorev.onayGerekli || gorev.onayDurumu !== 'YOK'"
        class="cd-onay-bilgi"
      >
        <h3 class="cd-blok-baslik">
          {{ t('calisma.onayBilgisi') }}
        </h3>
        <p class="cd-onay-satir">
          <span>{{ t('calisma.onayDurumu') }}:</span>
          <strong>{{ onayDurumuEtiketi(t, gorev.onayDurumu) }}</strong>
        </p>
        <p
          v-if="gorev.onaylayanAd"
          class="cd-onay-satir"
        >
          <span>{{ t('calisma.onaylayan') }}:</span>
          <strong>{{ gorev.onaylayanAd }}</strong>
        </p>
        <p
          v-if="gorev.onayTarihi"
          class="cd-onay-satir"
        >
          <span>{{ t('calisma.onayTarihi') }}:</span>
          <strong>{{ tarihSaat(gorev.onayTarihi) }}</strong>
        </p>
        <p
          v-if="gorev.redGerekcesi"
          class="cd-red-gerekce"
        >
          <span>{{ t('calisma.redGerekcesi') }}:</span>
          <span>{{ gorev.redGerekcesi }}</span>
        </p>
      </div>

      <div
        v-if="gorev.aciklama"
        class="cd-blok"
      >
        <h3 class="cd-blok-baslik">
          {{ t('calisma.aciklama') }}
        </h3>
        <p class="cd-metin">
          {{ gorev.aciklama }}
        </p>
      </div>

      <!-- Alt gorevler -->
      <section class="cd-blok">
        <h3 class="cd-blok-baslik">
          {{ t('calisma.altGorevler') }}
          <span class="cd-sayi">{{ (gorev.altGorevler || []).length }}</span>
        </h3>
        <p
          v-if="!(gorev.altGorevler || []).length"
          class="cd-bos"
        >
          {{ t('calisma.altGorevYok') }}
        </p>
        <ul
          v-else
          class="cd-liste"
        >
          <li
            v-for="ag in gorev.altGorevler"
            :key="`ag-${ag.id}`"
          >
            <button
              type="button"
              class="cd-liste-oge"
              @click="emit('gorev-sec', ag.id)"
            >
              <span class="cd-liste-ad">{{ ag.baslik }}</span>
              <span
                class="cd-etiket"
                :class="durumSinifi(ag.durum)"
              >{{ durumEtiketi(t, ag.durum) }}</span>
            </button>
          </li>
        </ul>
        <div class="cd-ekle-satir">
          <InputText
            v-model="yeniAltBaslik"
            maxlength="240"
            class="w-full"
            :placeholder="t('calisma.altGorevEkleBaslik')"
            :aria-label="t('calisma.altGorevEkleBaslik')"
            data-test="cd-alt-baslik"
          />
          <Button
            type="button"
            :label="t('calisma.altGorevEkle')"
            icon="pi pi-plus"
            size="small"
            :loading="islemYukleniyor"
            :disabled="!yeniAltBaslik.trim()"
            data-test="cd-alt-ekle"
            @click="altGorevEkle"
          />
        </div>
      </section>

      <!-- Kontrol maddeleri -->
      <section class="cd-blok">
        <h3 class="cd-blok-baslik">
          {{ t('calisma.kontrolMaddeleriBaslik') }}
          <span class="cd-sayi">{{ kontrolOzet }}</span>
        </h3>
        <p
          v-if="!(gorev.kontrolMaddeleri || []).length"
          class="cd-bos"
        >
          {{ t('calisma.kontrolMaddesiYok') }}
        </p>
        <ul
          v-else
          class="cd-maddeler"
        >
          <li
            v-for="m in gorev.kontrolMaddeleri"
            :key="`km-${m.id}`"
            class="cd-madde"
          >
            <label class="cd-madde-kutu">
              <input
                type="checkbox"
                :checked="m.tamamlandi === true"
                :disabled="islemYukleniyor"
                :aria-label="m.baslik"
                @change="maddeDegistir(m)"
              >
              <span :class="{ 'cd-madde-tamam': m.tamamlandi }">{{ m.baslik }}</span>
            </label>
            <Button
              type="button"
              icon="pi pi-times"
              text
              size="small"
              severity="secondary"
              :aria-label="t('calisma.maddeSil')"
              :title="t('calisma.maddeSil')"
              :disabled="islemYukleniyor"
              @click="maddeSil(m)"
            />
          </li>
        </ul>
        <div class="cd-ekle-satir">
          <InputText
            v-model="yeniKontrolBaslik"
            maxlength="240"
            class="w-full"
            :placeholder="t('calisma.kontrolMaddesiEkle')"
            :aria-label="t('calisma.kontrolMaddesiEkle')"
            data-test="cd-madde-baslik"
          />
          <Button
            type="button"
            :label="t('calisma.maddeEkle')"
            icon="pi pi-plus"
            size="small"
            :loading="islemYukleniyor"
            :disabled="!yeniKontrolBaslik.trim()"
            data-test="cd-madde-ekle"
            @click="maddeEkle"
          />
        </div>
      </section>

      <!-- Bagimliliklar -->
      <section class="cd-blok">
        <h3 class="cd-blok-baslik">
          {{ t('calisma.bagimliliklar') }}
        </h3>
        <p
          v-if="!(gorev.bagimliliklar || []).length"
          class="cd-bos"
        >
          {{ t('calisma.bagimlilikYok') }}
        </p>
        <ul
          v-else
          class="cd-liste"
        >
          <li
            v-for="b in gorev.bagimliliklar"
            :key="`b-${b.bagimlilikId}`"
            class="cd-liste-satir"
          >
            <button
              type="button"
              class="cd-liste-oge"
              @click="emit('gorev-sec', b.gorevId)"
            >
              <span class="cd-liste-ad">{{ b.baslik }}</span>
              <span
                v-if="b.durum"
                class="cd-etiket"
                :class="durumSinifi(b.durum)"
              >{{ durumEtiketi(t, b.durum) }}</span>
            </button>
            <Button
              type="button"
              icon="pi pi-times"
              text
              size="small"
              severity="secondary"
              :aria-label="t('calisma.bagimliligiKaldir')"
              :title="t('calisma.bagimliligiKaldir')"
              :disabled="islemYukleniyor"
              @click="bagimlilikSil(b)"
            />
          </li>
        </ul>

        <div
          v-if="gorev.ardillar?.length"
          class="cd-ardil"
        >
          <h4 class="cd-alt-baslik">
            {{ t('calisma.ardillar') }}
          </h4>
          <ul class="cd-liste">
            <li
              v-for="a in gorev.ardillar"
              :key="`a-${a.bagimlilikId}`"
              class="cd-liste-satir"
            >
              <button
                type="button"
                class="cd-liste-oge"
                @click="emit('gorev-sec', a.gorevId)"
              >
                <span class="cd-liste-ad">{{ a.baslik }}</span>
                <span
                  v-if="a.durum"
                  class="cd-etiket"
                  :class="durumSinifi(a.durum)"
                >{{ durumEtiketi(t, a.durum) }}</span>
              </button>
            </li>
          </ul>
        </div>

        <div class="cd-bagimlilik-ekle">
          <InputText
            v-model="bagimlilikArama"
            maxlength="120"
            class="w-full"
            :placeholder="t('calisma.bagimlilikAra')"
            :aria-label="t('calisma.bagimlilikAra')"
            @keyup.enter="bagimlilikAdaylariniYukle(bagimlilikArama)"
          />
          <Button
            type="button"
            icon="pi pi-search"
            size="small"
            outlined
            :aria-label="t('calisma.commonAra')"
            :title="t('calisma.commonAra')"
            :loading="bagimlilikYukleniyor"
            @click="bagimlilikAdaylariniYukle(bagimlilikArama)"
          />
        </div>
        <div class="cd-ekle-satir">
          <Select
            v-model="seciliBagimlilikId"
            :options="bagimlilikSecenekleri"
            option-label="etiket"
            option-value="id"
            show-clear
            filter
            :placeholder="t('calisma.bagimlilikSec')"
            :aria-label="t('calisma.bagimlilikSec')"
            class="w-full"
            data-test="cd-bagimlilik-sec"
          />
          <Button
            type="button"
            :label="t('calisma.bagimlilikEkle')"
            icon="pi pi-plus"
            size="small"
            :loading="islemYukleniyor"
            :disabled="seciliBagimlilikId == null"
            data-test="cd-bagimlilik-ekle"
            @click="bagimlilikEkle"
          />
        </div>
      </section>

      <!-- Yorumlar -->
      <section class="cd-blok">
        <h3 class="cd-blok-baslik">
          {{ t('calisma.yorumlar') }}
          <span class="cd-sayi">{{ yorumlar.length }}</span>
        </h3>
        <p
          v-if="!yorumlar.length"
          class="cd-bos"
        >
          {{ t('calisma.yorumYok') }}
        </p>
        <ul
          v-else
          class="cd-yorumlar"
        >
          <li
            v-for="y in yorumlar"
            :key="`y-${y.id}`"
            class="cd-yorum"
          >
            <div class="cd-yorum-ust">
              <strong>{{ y.kullaniciAd || kullaniciEtiketleri(y.kullaniciId) }}</strong>
              <span class="cd-yorum-zaman">{{ tarihSaat(y.olusturmaTarihi) }}</span>
            </div>
            <div
              v-if="duzenlenenYorumId === y.id"
              class="cd-yorum-duzenle"
            >
              <Textarea
                v-model="duzenlenenYorumMetni"
                rows="2"
                maxlength="2000"
                class="w-full"
                :aria-label="t('calisma.yorumDuzenle')"
              />
              <div class="cd-yorum-butonlar">
                <Button
                  type="button"
                  :label="t('calisma.yorumKaydet')"
                  icon="pi pi-check"
                  size="small"
                  :disabled="!duzenlenenYorumMetni.trim()"
                  @click="yorumGuncelle(y)"
                />
                <Button
                  type="button"
                  :label="t('common.cancel')"
                  size="small"
                  text
                  @click="yorumDuzenlemeyiKapat"
                />
              </div>
            </div>
            <template v-else>
              <p class="cd-yorum-metin">
                {{ y.icerik }}
              </p>
              <div
                v-if="yorumSahibiMi(y)"
                class="cd-yorum-butonlar"
              >
                <Button
                  type="button"
                  :label="t('calisma.yorumDuzenle')"
                  icon="pi pi-pencil"
                  size="small"
                  text
                  @click="yorumDuzenleBasla(y)"
                />
                <Button
                  type="button"
                  :label="t('calisma.yorumSil')"
                  icon="pi pi-trash"
                  size="small"
                  text
                  severity="danger"
                  @click="yorumSil(y)"
                />
              </div>
            </template>
          </li>
        </ul>
        <div class="cd-yorum-form">
          <Textarea
            v-model="yorumMetni"
            rows="2"
            maxlength="2000"
            class="w-full"
            :placeholder="t('calisma.yorumEklePlaceholder')"
            :aria-label="t('calisma.yorumEklePlaceholder')"
            data-test="cd-yorum-metni"
          />
          <Button
            type="button"
            :label="t('calisma.yorumGonder')"
            icon="pi pi-send"
            size="small"
            :loading="yorumGonderiliyor"
            :disabled="!yorumMetni.trim()"
            data-test="cd-yorum-gonder"
            @click="yorumEkle"
          />
        </div>
      </section>

      <!-- Ekler -->
      <section class="cd-blok">
        <h3 class="cd-blok-baslik">
          {{ t('calisma.ekler') }}
          <span class="cd-sayi">{{ ekler.length }}</span>
        </h3>
        <p
          v-if="!ekler.length"
          class="cd-bos"
        >
          {{ t('calisma.ekYok') }}
        </p>
        <ul
          v-else
          class="cd-liste"
        >
          <li
            v-for="ek in ekler"
            :key="`ek-${ek.id}`"
            class="cd-liste-satir"
          >
            <span class="cd-ek-bilgi">
              <i
                class="pi pi-paperclip"
                aria-hidden="true"
              />
              <span class="cd-liste-ad">{{ ekAdi(ek) }}</span>
              <span
                v-if="ekBoyut(ek) != null"
                class="cd-ek-boyut"
              >{{ dosyaBoyutu(ekBoyut(ek)) }}</span>
            </span>
            <span class="cd-ek-butonlar">
              <Button
                type="button"
                icon="pi pi-download"
                text
                size="small"
                :aria-label="t('calisma.ekIndir')"
                :title="t('calisma.ekIndir')"
                @click="ekIndir(ek)"
              />
              <Button
                type="button"
                icon="pi pi-trash"
                text
                size="small"
                severity="danger"
                :aria-label="t('calisma.ekSil')"
                :title="t('calisma.ekSil')"
                :disabled="islemYukleniyor"
                @click="ekSil(ek)"
              />
            </span>
          </li>
        </ul>
        <input
          ref="ekInput"
          type="file"
          class="sr-only"
          :aria-label="t('calisma.ekSec')"
          data-test="cd-ek-input"
          @change="ekYukle"
        >
        <Button
          type="button"
          :label="t('calisma.ekYukle')"
          icon="pi pi-upload"
          size="small"
          outlined
          :loading="ekYukleniyor"
          data-test="cd-ek-yukle"
          @click="ekInput?.click?.()"
        />
      </section>

      <!-- Gecmis -->
      <section class="cd-blok">
        <h3 class="cd-blok-baslik">
          {{ t('calisma.gecmis') }}
        </h3>
        <p
          v-if="!gecmis.length"
          class="cd-bos"
        >
          {{ t('calisma.gecmisYok') }}
        </p>
        <ol
          v-else
          class="cd-gecmis"
        >
          <li
            v-for="(h, index) in gecmis"
            :key="`h-${h.id ?? index}`"
            class="cd-gecmis-oge"
          >
            <span
              class="cd-gecmis-nokta"
              aria-hidden="true"
            />
            <div class="cd-gecmis-icerik">
              <div class="cd-gecmis-ust">
                <strong>{{ h.kullaniciAd || '-' }}</strong>
                <span class="cd-yorum-zaman">{{ tarihSaat(h.olusturmaTarihi) }}</span>
              </div>
              <p class="cd-gecmis-olay">
                {{ h.olay }}
                <template v-if="h.eskiDeger || h.yeniDeger">
                  : {{ h.eskiDeger || '-' }} → {{ h.yeniDeger || '-' }}
                </template>
              </p>
              <p
                v-if="h.aciklama"
                class="cd-gecmis-aciklama"
              >
                {{ h.aciklama }}
              </p>
            </div>
          </li>
        </ol>
      </section>
    </div>

    <template #footer>
      <Button
        type="button"
        :label="t('common.close')"
        class="p-button-text"
        @click="emit('update:visible', false)"
      />
    </template>
  </Drawer>

  <!-- Karar dialogu (onayla / reddet / yeniden ac) -->
  <AppDialog
    v-model:visible="kararGorunur"
    :header="kararBaslik"
    size="sm"
    :draggable="false"
  >
    <p class="cd-karar-aciklama">
      {{ kararAciklama }}
    </p>
    <div class="cd-alan">
      <label
        class="cd-etiket-metin"
        for="cd-karar-gerekce"
      >{{ t('calisma.gerekce') }}</label>
      <Textarea
        id="cd-karar-gerekce"
        v-model="kararGerekce"
        rows="3"
        maxlength="500"
        class="w-full"
        data-test="cd-karar-gerekce"
      />
      <p
        v-if="kararHata"
        class="cd-hata-metin"
        role="alert"
      >
        {{ kararHata }}
      </p>
    </div>
    <template #footer>
      <Button
        type="button"
        :label="t('common.cancel')"
        class="p-button-text"
        :disabled="kararKaydediliyor"
        @click="kararGorunur = false"
      />
      <Button
        type="button"
        :label="kararButonEtiketi"
        :severity="kararTuru === 'reddet' ? 'danger' : kararTuru === 'onayla' ? 'success' : 'secondary'"
        :loading="kararKaydediliyor"
        data-test="cd-karar-onay"
        @click="kararUygula"
      />
    </template>
  </AppDialog>

  <!-- Atama dialogu -->
  <AppDialog
    v-model:visible="atamaGorunur"
    :header="t('calisma.atamaBaslik')"
    size="sm"
    :draggable="false"
  >
    <div class="cd-alan">
      <span class="cd-etiket-metin">{{ t('calisma.sorumlu') }}</span>
      <Select
        v-model="atamaForm.sorumluKullaniciId"
        input-id="cd-atama-sorumlu"
        :options="kullaniciSecenekleri"
        option-label="etiket"
        option-value="id"
        show-clear
        filter
        :placeholder="t('calisma.sorumluSec')"
        :aria-label="t('calisma.sorumlu')"
        class="w-full"
      />
    </div>
    <div class="cd-alan">
      <span class="cd-etiket-metin">{{ t('calisma.atananKullanicilar') }}</span>
      <MultiSelect
        v-model="atamaForm.atananKullaniciIdleri"
        input-id="cd-atama-atananlar"
        :options="kullaniciSecenekleri"
        option-label="etiket"
        option-value="id"
        filter
        display="chip"
        :placeholder="t('calisma.atananlarSec')"
        :aria-label="t('calisma.atananKullanicilar')"
        class="w-full"
      />
    </div>
    <template #footer>
      <Button
        type="button"
        :label="t('common.cancel')"
        class="p-button-text"
        :disabled="atamaKaydediliyor"
        @click="atamaGorunur = false"
      />
      <Button
        type="button"
        :label="t('calisma.gorevKaydet')"
        icon="pi pi-check"
        :loading="atamaKaydediliyor"
        :disabled="atamaForm.sorumluKullaniciId == null"
        data-test="cd-atama-kaydet"
        @click="atamaKaydet"
      />
    </template>
  </AppDialog>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { useConfirm } from 'primevue/useconfirm'
import Drawer from 'primevue/drawer'
import Button from 'primevue/button'
import InputText from 'primevue/inputtext'
import Select from 'primevue/select'
import Textarea from 'primevue/textarea'
import MultiSelect from 'primevue/multiselect'
import SkeletonLoader from '../SkeletonLoader.vue'
import AppDialog from '../AppDialog.vue'
import { useToastBildirim } from '../../composables/useToastBildirim.js'
import { formatDate, formatDateTime } from '../../utils/format.js'
import { calismaAPI } from '../../api/index.js'
import {
  DURUMLAR,
  durumEtiketi,
  onayDurumuEtiketi,
  oncelikEtiketi,
  gorunurlukEtiketi,
  tekrarEtiketi,
  durumSinifi,
  oncelikSinifi,
  kullaniciAdi,
  sayi,
  dosyaBoyutu
} from './calismaYardimci.js'

const props = defineProps({
  visible: { type: Boolean, default: false },
  gorevId: { type: [Number, String], default: null },
  ben: { type: Object, default: null },
  kullanicilar: { type: Array, default: () => [] },
  yenileAnahtar: { type: Number, default: 0 }
})
const emit = defineEmits(['update:visible', 'degisti', 'gorev-sec', 'duzenle', 'silindi'])
const { t } = useI18n()
const router = useRouter()
const confirm = useConfirm()
const toastBildirim = useToastBildirim()

const gorev = ref(null)
const yukleniyor = ref(false)
const hata = ref('')
const islemYukleniyor = ref(false)

const yorumlar = ref([])
const ekler = ref([])
const gecmis = ref([])
const yorumMetni = ref('')
const yorumGonderiliyor = ref(false)
const duzenlenenYorumId = ref(null)
const duzenlenenYorumMetni = ref('')

const yeniAltBaslik = ref('')
const yeniKontrolBaslik = ref('')

const bagimlilikAdaylari = ref([])
const bagimlilikArama = ref('')
const seciliBagimlilikId = ref(null)
const bagimlilikYukleniyor = ref(false)

const ekInput = ref(null)
const ekYukleniyor = ref(false)
const sohbetAciliniyor = ref(false)

const kararGorunur = ref(false)
const kararTuru = ref('onayla')
const kararGerekce = ref('')
const kararHata = ref('')
const kararKaydediliyor = ref(false)

const atamaGorunur = ref(false)
const atamaForm = ref({ sorumluKullaniciId: null, atananKullaniciIdleri: [] })
const atamaKaydediliyor = ref(false)

const tarih = (v) => formatDate(v, '-')
const tarihSaat = (v) => formatDateTime(v, '-')

const veri = (r) => r?.data ?? null
const liste = (r) => {
  const d = r?.data
  if (Array.isArray(d)) return d
  if (Array.isArray(d?.content)) return d.content
  return []
}

const hataMesaji = (err) => err?.response?.data?.message || t('calisma.islemBasarisiz')

const yetki = (anahtar) => gorev.value?.yetkiler?.[anahtar] === true

const durumSecenekleri = computed(() => DURUMLAR.map((d) => ({ value: d, label: durumEtiketi(t, d) })))

const kullaniciSecenekleri = computed(() =>
  props.kullanicilar.map((k) => ({ id: k.id, etiket: kullaniciAdi(k) }))
)

const kullaniciEtiketi = (id) => {
  const k = props.kullanicilar.find((u) => String(u.id) === String(id))
  return k ? kullaniciAdi(k) : `#${id}`
}
const kullaniciEtiketleri = kullaniciEtiketi

const onayaGonderilebilir = computed(() => {
  if (!gorev.value) return false
  if (!gorev.value.onayGerekli) return false
  if (gorev.value.onayDurumu === 'BEKLIYOR') return false
  if (gorev.value.onayDurumu === 'ONAYLANDI') return false
  return gorev.value.durum !== 'TAMAMLANDI' && gorev.value.durum !== 'IPTAL'
})

const yenidenAcilabilir = computed(() => {
  if (!gorev.value) return false
  return (
    gorev.value.durum === 'TAMAMLANDI' ||
    gorev.value.durum === 'IPTAL' ||
    gorev.value.onayDurumu === 'REDDEDILDI'
  )
})

const kontrolOzet = computed(() => {
  const listeM = gorev.value?.kontrolMaddeleri || []
  if (gorev.value?.kontrolToplam != null) {
    return `${sayi(gorev.value.kontrolTamam)}/${sayi(gorev.value.kontrolToplam)}`
  }
  const tamam = listeM.filter((m) => m.tamamlandi).length
  return `${tamam}/${listeM.length}`
})

const kararBaslik = computed(() => {
  if (kararTuru.value === 'onayla') return t('calisma.kararBaslikOnayla')
  if (kararTuru.value === 'reddet') return t('calisma.kararBaslikReddet')
  return t('calisma.kararBaslikYenidenAc')
})

const kararAciklama = computed(() => {
  if (kararTuru.value === 'onayla') return t('calisma.kararAciklamaOnayla')
  if (kararTuru.value === 'reddet') return t('calisma.kararAciklamaReddet')
  return t('calisma.kararAciklamaYenidenAc')
})

const kararButonEtiketi = computed(() => {
  if (kararTuru.value === 'onayla') return t('calisma.onayla')
  if (kararTuru.value === 'reddet') return t('calisma.reddet')
  return t('calisma.yenidenAc')
})

const yorumlariYukle = async (id) => {
  try {
    yorumlar.value = liste(await calismaAPI.yorumlar(id))
  } catch {
    yorumlar.value = []
  }
}

const ekleriYukle = async (id) => {
  try {
    ekler.value = liste(await calismaAPI.ekler(id))
  } catch {
    ekler.value = []
  }
}

const gecmisiYukle = async (id) => {
  try {
    gecmis.value = liste(await calismaAPI.gecmis(id))
  } catch {
    gecmis.value = []
  }
}

const bagimlilikAdaylariniYukle = async (q) => {
  bagimlilikYukleniyor.value = true
  try {
    const params = q ? { q } : {}
    bagimlilikAdaylari.value = liste(await calismaAPI.gorevler(params))
  } catch {
    /* aday listesi bos kalir */
  } finally {
    bagimlilikYukleniyor.value = false
  }
}

const bagimlilikSecenekleri = computed(() => {
  const mevcutIdler = new Set([
    String(gorev.value?.id),
    ...((gorev.value?.bagimliliklar || []).map((b) => String(b.gorevId)))
  ])
  return bagimlilikAdaylari.value
    .filter((g) => g?.id != null && !mevcutIdler.has(String(g.id)))
    .map((g) => ({ id: g.id, etiket: `${g.baslik || `#${g.id}`} · ${durumEtiketi(t, g.durum)}` }))
})

const yukleDetay = async (id = props.gorevId) => {
  if (id == null) return
  yukleniyor.value = true
  hata.value = ''
  try {
    const r = await calismaAPI.gorev(id)
    gorev.value = veri(r) || null
    if (gorev.value) {
      await Promise.allSettled([
        yorumlariYukle(id),
        ekleriYukle(id),
        gecmisiYukle(id),
        bagimlilikAdaylariniYukle('')
      ])
    }
  } catch (err) {
    hata.value = hataMesaji(err)
  } finally {
    yukleniyor.value = false
  }
}

watch(
  () => [props.visible, props.gorevId],
  ([gorunur, id]) => {
    if (gorunur && id != null) {
      if (!gorev.value || String(gorev.value.id) !== String(id)) gorev.value = null
      yukleDetay(id)
    } else if (!gorunur) {
      kararGorunur.value = false
      atamaGorunur.value = false
    }
  },
  { immediate: true }
)

watch(
  () => props.yenileAnahtar,
  () => {
    if (props.visible && props.gorevId != null) yukleDetay(props.gorevId)
  }
)

const islemYap = async (fn, basariAnahtari) => {
  if (islemYukleniyor.value) return false
  islemYukleniyor.value = true
  try {
    await fn()
    if (basariAnahtari) toastBildirim.basarili(t(basariAnahtari))
    await yukleDetay(props.gorevId)
    emit('degisti')
    return true
  } catch (err) {
    toastBildirim.hata(hataMesaji(err))
    return false
  } finally {
    islemYukleniyor.value = false
  }
}

const durumDegistir = async (yeni) => {
  if (!gorev.value || !yeni || yeni === gorev.value.durum) return
  await islemYap(() => calismaAPI.durumDegistir(gorev.value.id, yeni), 'calisma.durumGuncellendi')
}

const onayaGonder = async () => {
  if (!gorev.value) return
  await islemYap(() => calismaAPI.onayaGonder(gorev.value.id), 'calisma.onayaGonderildi')
}

const kararAc = (tur) => {
  kararTuru.value = tur
  kararGerekce.value = ''
  kararHata.value = ''
  kararGorunur.value = true
}

const kararUygula = async () => {
  if (!gorev.value || kararKaydediliyor.value) return
  const gerekce = kararGerekce.value.trim()
  if ((kararTuru.value === 'reddet' || kararTuru.value === 'yenidenAc') && !gerekce) {
    kararHata.value = t('calisma.gerekceZorunlu')
    return
  }
  kararKaydediliyor.value = true
  kararHata.value = ''
  try {
    if (kararTuru.value === 'onayla') {
      await calismaAPI.onayla(gorev.value.id, gerekce)
      toastBildirim.basarili(t('calisma.onaylandi'))
    } else if (kararTuru.value === 'reddet') {
      await calismaAPI.reddet(gorev.value.id, gerekce)
      toastBildirim.basarili(t('calisma.reddedildi'))
    } else {
      await calismaAPI.yenidenAc(gorev.value.id, gerekce)
      toastBildirim.basarili(t('calisma.yenidenAcildi'))
    }
    kararGorunur.value = false
    await yukleDetay(props.gorevId)
    emit('degisti')
  } catch (err) {
    toastBildirim.hata(hataMesaji(err))
  } finally {
    kararKaydediliyor.value = false
  }
}

const atamaAc = () => {
  if (!gorev.value) return
  atamaForm.value = {
    sorumluKullaniciId: gorev.value.sorumluKullaniciId ?? null,
    atananKullaniciIdleri: (gorev.value.atananlar || []).map((a) => a.kullaniciId).filter((id) => id != null)
  }
  atamaGorunur.value = true
}

const atamaKaydet = async () => {
  if (!gorev.value || atamaKaydediliyor.value) return
  if (atamaForm.value.sorumluKullaniciId == null) return
  atamaKaydediliyor.value = true
  try {
    await calismaAPI.atamaGuncelle(gorev.value.id, {
      sorumluKullaniciId: atamaForm.value.sorumluKullaniciId,
      atananKullaniciIdleri: (atamaForm.value.atananKullaniciIdleri || []).filter((id) => id != null)
    })
    atamaGorunur.value = false
    toastBildirim.basarili(t('calisma.atamaKaydedildi'))
    await yukleDetay(props.gorevId)
    emit('degisti')
  } catch (err) {
    toastBildirim.hata(hataMesaji(err))
  } finally {
    atamaKaydediliyor.value = false
  }
}

const silAc = () => {
  if (!gorev.value) return
  const id = gorev.value.id
  confirm.require({
    message: t('calisma.gorevSilOnay'),
    header: t('calisma.gorevSil'),
    icon: 'pi pi-exclamation-triangle',
    rejectProps: { label: t('common.vazgec'), severity: 'secondary', outlined: true, size: 'small' },
    acceptProps: { label: t('common.evetSil'), severity: 'danger', size: 'small' },
    accept: async () => {
      try {
        await calismaAPI.gorevSil(id)
        toastBildirim.basarili(t('calisma.gorevSilindi'))
        emit('silindi', id)
        emit('update:visible', false)
      } catch (err) {
        toastBildirim.hata(hataMesaji(err))
      }
    }
  })
}

const sohbetAc = async () => {
  if (!gorev.value || sohbetAciliniyor.value) return
  sohbetAciliniyor.value = true
  try {
    const r = await calismaAPI.gorevSohbetOdasi(gorev.value.id)
    const oda = veri(r) || {}
    const odaId = oda.id ?? oda.odaId
    if (odaId == null) {
      toastBildirim.hata(t('calisma.sohbetAcilamadi'))
      return
    }
    if (router?.push) await router.push({ path: '/sohbet', query: { oda: odaId } })
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('calisma.sohbetAcilamadi'))
  } finally {
    sohbetAciliniyor.value = false
  }
}

const altGorevEkle = async () => {
  const baslik = yeniAltBaslik.value.trim()
  if (!baslik || !gorev.value) return
  const ana = gorev.value
  const basarili = await islemYap(
    () =>
      calismaAPI.altGorevOlustur(ana.id, {
        baslik,
        aciklama: '',
        departmanId: ana.departmanId ?? null,
        sorumluKullaniciId: ana.sorumluKullaniciId ?? null,
        atananKullaniciIdleri: [],
        oncelik: ana.oncelik || 'ORTA',
        baslangicTarihi: ana.baslangicTarihi || null,
        sonTeslimTarihi: ana.sonTeslimTarihi || null,
        onayGerekli: false,
        gorunurluk: ana.gorunurluk || 'DEPARTMAN',
        tekrarTip: 'YOK',
        tekrarAralik: null,
        tekrarHaftaGunleri: null,
        tekrarBitisTarihi: null,
        kontrolMaddeleri: []
      }),
    'calisma.altGorevEklendi'
  )
  if (basarili) yeniAltBaslik.value = ''
}

const maddeDegistir = async (madde) => {
  if (!gorev.value) return
  await islemYap(() =>
    calismaAPI.kontrolMaddesiGuncelle(gorev.value.id, madde.id, {
      tamamlandi: !madde.tamamlandi,
      baslik: madde.baslik
    })
  )
}

const maddeEkle = async () => {
  const baslik = yeniKontrolBaslik.value.trim()
  if (!baslik || !gorev.value) return
  const sira = (gorev.value.kontrolMaddeleri || []).length + 1
  const basarili = await islemYap(
    () => calismaAPI.kontrolMaddesiEkle(gorev.value.id, { baslik, sira }),
    'calisma.maddeEklendi'
  )
  if (basarili) yeniKontrolBaslik.value = ''
}

const maddeSil = async (madde) => {
  if (!gorev.value) return
  await islemYap(() => calismaAPI.kontrolMaddesiSil(gorev.value.id, madde.id), 'calisma.maddeSilindi')
}

const bagimlilikEkle = async () => {
  if (!gorev.value || seciliBagimlilikId.value == null) return
  const basarili = await islemYap(
    () => calismaAPI.bagimlilikEkle(gorev.value.id, seciliBagimlilikId.value),
    'calisma.bagimlilikEklendi'
  )
  if (basarili) seciliBagimlilikId.value = null
}

const bagimlilikSil = async (baglanti) => {
  if (!gorev.value) return
  await islemYap(
    () => calismaAPI.bagimlilikSil(gorev.value.id, baglanti.bagimlilikId),
    'calisma.bagimlilikKaldirildi'
  )
}

const yorumSahibiMi = (y) =>
  props.ben?.id != null && String(y.kullaniciId) === String(props.ben.id)

const yorumEkle = async () => {
  const icerik = yorumMetni.value.trim()
  if (!icerik || !gorev.value) return
  yorumGonderiliyor.value = true
  try {
    await calismaAPI.yorumEkle(gorev.value.id, icerik)
    yorumMetni.value = ''
    toastBildirim.basarili(t('calisma.yorumEklendi'))
    await yorumlariYukle(gorev.value.id)
  } catch (err) {
    toastBildirim.hata(hataMesaji(err))
  } finally {
    yorumGonderiliyor.value = false
  }
}

const yorumDuzenleBasla = (y) => {
  duzenlenenYorumId.value = y.id
  duzenlenenYorumMetni.value = y.icerik || ''
}

const yorumDuzenlemeyiKapat = () => {
  duzenlenenYorumId.value = null
  duzenlenenYorumMetni.value = ''
}

const yorumGuncelle = async (y) => {
  if (!gorev.value) return
  const icerik = duzenlenenYorumMetni.value.trim()
  if (!icerik) return
  try {
    await calismaAPI.yorumGuncelle(gorev.value.id, y.id, icerik)
    yorumDuzenlemeyiKapat()
    toastBildirim.basarili(t('calisma.yorumGuncellendi'))
    await yorumlariYukle(gorev.value.id)
  } catch (err) {
    toastBildirim.hata(hataMesaji(err))
  }
}

const yorumSil = async (y) => {
  if (!gorev.value) return
  try {
    await calismaAPI.yorumSil(gorev.value.id, y.id)
    if (duzenlenenYorumId.value === y.id) yorumDuzenlemeyiKapat()
    toastBildirim.basarili(t('calisma.yorumSilindi'))
    await yorumlariYukle(gorev.value.id)
  } catch (err) {
    toastBildirim.hata(hataMesaji(err))
  }
}

const ekAdi = (ek) =>
  ek?.dosyaAd || ek?.ad || ek?.dosyaAdi || ek?.originalFilename || ek?.filename || t('calisma.ek')
const ekBoyut = (ek) => ek?.boyut ?? ek?.dosyaBoyutu ?? ek?.size

const ekYukle = async (event) => {
  const dosya = event?.target?.files?.[0]
  if (!dosya || !gorev.value) return
  ekYukleniyor.value = true
  try {
    await calismaAPI.ekYukle(gorev.value.id, dosya)
    toastBildirim.basarili(t('calisma.ekYuklendi'))
    await ekleriYukle(gorev.value.id)
    emit('degisti')
  } catch (err) {
    toastBildirim.hata(hataMesaji(err))
  } finally {
    ekYukleniyor.value = false
    if (ekInput.value) ekInput.value.value = ''
  }
}

const ekIndir = async (ek) => {
  if (!gorev.value) return
  try {
    const r = await calismaAPI.ekIndir(gorev.value.id, ek.id)
    const blob = r?.data instanceof Blob ? r.data : new Blob([r?.data])
    if (typeof URL === 'undefined' || typeof URL.createObjectURL !== 'function') return
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = ekAdi(ek)
    document.body.appendChild(a)
    a.click()
    a.remove()
    setTimeout(() => URL.revokeObjectURL(url), 0)
  } catch (err) {
    toastBildirim.hata(hataMesaji(err))
  }
}

const ekSil = async (ek) => {
  if (!gorev.value) return
  try {
    await calismaAPI.ekSil(gorev.value.id, ek.id)
    toastBildirim.basarili(t('calisma.ekSilindi'))
    await ekleriYukle(gorev.value.id)
    emit('degisti')
  } catch (err) {
    toastBildirim.hata(hataMesaji(err))
  }
}
</script>

<style scoped>
.cd-iskelet,
.cd-icerik {
  display: flex;
  flex-direction: column;
  gap: var(--space-6);
}

.cd-hata-kutu {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-4);
  padding: var(--space-5);
  background: var(--danger-soft);
  border: 1px solid var(--danger-border);
  border-radius: var(--radius-md);
  color: var(--danger-text);
  font-size: var(--font-md);
}

.cd-ust {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}

.cd-baslik {
  margin: 0;
  color: var(--text-primary);
  font-size: var(--font-2xl);
  line-height: 1.3;
  letter-spacing: -0.02em;
  overflow-wrap: anywhere;
}

.cd-etiketler {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-3);
}

.cd-etiket {
  display: inline-flex;
  align-items: center;
  padding: 2px var(--space-4);
  border-radius: var(--radius-pill);
  border: 1px solid var(--border);
  background: var(--bg-muted);
  color: var(--text-secondary);
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  white-space: nowrap;
}

.cd-etiket--notr {
  background: var(--bg-muted);
}

.cd-etiket--gecikti,
.cg-oncelik--acil {
  background: var(--danger-soft);
  border-color: var(--danger-border);
  color: var(--danger-text);
}

.cg-oncelik--dusuk {
  background: var(--bg-muted);
}

.cg-oncelik--orta {
  background: var(--info-soft);
  border-color: var(--info-border);
  color: var(--info-text);
}

.cg-oncelik--yuksek {
  background: var(--warning-soft);
  border-color: var(--warning-border);
  color: var(--warning-text);
}

.cg-durum--yapilacak {
  background: var(--bg-muted);
}

.cg-durum--devam {
  background: var(--info-soft);
  border-color: var(--info-border);
  color: var(--info-text);
}

.cg-durum--beklemede {
  background: var(--warning-soft);
  border-color: var(--warning-border);
  color: var(--warning-text);
}

.cg-durum--onay {
  background: var(--purple-soft);
  border-color: var(--purple-border);
  color: var(--purple-on-soft);
}

.cg-durum--tamam {
  background: var(--success-soft);
  border-color: var(--success-border);
  color: var(--success-text);
}

.cg-durum--iptal {
  background: var(--bg-muted);
  color: var(--text-muted);
}

.cd-aksiyonlar {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  gap: var(--space-4);
  padding: var(--space-5);
  background: var(--bg-secondary);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
}

.cd-durum-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  min-width: 180px;
}

.cd-etiket-metin {
  color: var(--text-secondary);
  font-size: var(--font-sm);
  font-weight: var(--weight-semibold);
}

.cd-meta {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-4) var(--space-6);
  margin: 0;
  padding: var(--space-5);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-secondary);
}

.cd-meta-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
}

.cd-meta-alan dt {
  color: var(--text-muted);
  font-size: var(--font-xs);
}

.cd-meta-alan dd {
  margin: 0;
  color: var(--text-primary);
  font-size: var(--font-md);
  font-weight: var(--weight-medium);
  overflow-wrap: anywhere;
}

.cd-gecikti-metin {
  color: var(--danger-text);
}

.cd-ilerleme-blok {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
}

.cd-ilerleme-ust {
  display: flex;
  justify-content: space-between;
  color: var(--text-secondary);
  font-size: var(--font-sm);
}

.cd-ilerleme-yuzde {
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
}

.cd-ilerleme {
  height: 8px;
  border-radius: var(--radius-pill);
  background: var(--bg-muted);
  overflow: hidden;
}

.cd-ilerleme-dolgu {
  display: block;
  height: 100%;
  border-radius: var(--radius-pill);
  background: var(--accent);
  transition: width var(--dur-base) var(--ease-out);
}

.cd-blok {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
  padding-top: var(--space-5);
  border-top: 1px solid var(--border);
}

.cd-blok-baslik {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  margin: 0;
  color: var(--text-primary);
  font-size: var(--font-lg);
  font-weight: var(--weight-semibold);
}

.cd-alt-baslik {
  margin: 0 0 var(--space-3);
  color: var(--text-secondary);
  font-size: var(--font-sm);
  font-weight: var(--weight-semibold);
}

.cd-sayi {
  padding: 1px var(--space-3);
  border-radius: var(--radius-pill);
  background: var(--bg-muted);
  color: var(--text-secondary);
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
}

.cd-bos {
  margin: 0;
  color: var(--text-muted);
  font-size: var(--font-sm);
}

.cd-metin {
  margin: 0;
  color: var(--text-secondary);
  font-size: var(--font-md);
  line-height: 1.6;
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}

.cd-kisi-listesi,
.cd-liste,
.cd-maddeler,
.cd-yorumlar,
.cd-gecmis {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  margin: 0;
  padding: 0;
  list-style: none;
}

.cd-kisi {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  color: var(--text-primary);
  font-size: var(--font-md);
}

.cd-rol {
  color: var(--text-muted);
  font-size: var(--font-xs);
}

.cd-onay-bilgi {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  padding: var(--space-5);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-secondary);
}

.cd-onay-satir {
  display: flex;
  gap: var(--space-3);
  margin: 0;
  color: var(--text-secondary);
  font-size: var(--font-sm);
}

.cd-onay-satir strong {
  color: var(--text-primary);
}

.cd-red-gerekce {
  margin: var(--space-2) 0 0;
  padding: var(--space-4);
  background: var(--danger-soft);
  border: 1px solid var(--danger-border);
  border-radius: var(--radius-sm);
  color: var(--danger-text);
  font-size: var(--font-sm);
  overflow-wrap: anywhere;
}

.cd-liste-satir {
  display: flex;
  align-items: center;
  gap: var(--space-3);
}

.cd-liste-oge {
  display: flex;
  flex: 1;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-4);
  min-height: var(--dokunma-hedef);
  padding: var(--space-3) var(--space-4);
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  color: var(--text-primary);
  font-size: var(--font-md);
  text-align: left;
  cursor: pointer;
}

.cd-liste-oge:hover,
.cd-liste-oge:focus-visible {
  border-color: var(--accent-border);
  outline: none;
}

.cd-liste-ad {
  overflow-wrap: anywhere;
}

.cd-ekle-satir {
  display: flex;
  gap: var(--space-3);
  align-items: center;
}

.cd-bagimlilik-ekle {
  display: flex;
  gap: var(--space-3);
  align-items: center;
}

.cd-joker {
  display: none;
}

.cd-madde {
  display: flex;
  align-items: center;
  gap: var(--space-3);
}

.cd-madde-kutu {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex: 1;
  min-height: var(--dokunma-hedef);
  color: var(--text-primary);
  font-size: var(--font-md);
  cursor: pointer;
  overflow-wrap: anywhere;
}

.cd-madde-tamam {
  color: var(--text-muted);
  text-decoration: line-through;
}

.cd-yorum {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  padding: var(--space-4) var(--space-5);
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
}

.cd-yorum-ust {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-3);
  color: var(--text-primary);
  font-size: var(--font-sm);
}

.cd-yorum-zaman {
  color: var(--text-muted);
  font-size: var(--font-xs);
}

.cd-yorum-metin {
  margin: 0;
  color: var(--text-secondary);
  font-size: var(--font-md);
  line-height: 1.5;
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}

.cd-yorum-butonlar {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-3);
}

.cd-yorum-form,
.cd-yorum-duzenle {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
}

.cd-ek-bilgi {
  display: inline-flex;
  align-items: center;
  gap: var(--space-3);
  flex: 1;
  min-width: 0;
  padding: var(--space-3) var(--space-4);
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  color: var(--text-primary);
  font-size: var(--font-md);
}

.cd-ek-boyut {
  color: var(--text-muted);
  font-size: var(--font-xs);
  white-space: nowrap;
}

.cd-ek-butonlar {
  display: inline-flex;
  gap: var(--space-2);
}

.cd-gecmis-oge {
  display: flex;
  gap: var(--space-4);
}

.cd-gecmis-nokta {
  width: 8px;
  height: 8px;
  margin-top: var(--space-3);
  border-radius: var(--radius-pill);
  background: var(--accent);
  flex-shrink: 0;
}

.cd-gecmis-icerik {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  min-width: 0;
}

.cd-gecmis-ust {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-3);
  color: var(--text-primary);
  font-size: var(--font-sm);
}

.cd-gecmis-olay,
.cd-gecmis-aciklama {
  margin: 0;
  color: var(--text-secondary);
  font-size: var(--font-sm);
  overflow-wrap: anywhere;
}

.cd-gecmis-aciklama {
  color: var(--text-muted);
}

.cd-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  margin-bottom: var(--space-5);
}

.cd-karar-aciklama {
  margin: 0 0 var(--space-5);
  color: var(--text-secondary);
  font-size: var(--font-md);
  line-height: 1.5;
}

.cd-hata-metin {
  margin: 0;
  color: var(--danger-text);
  font-size: var(--font-sm);
}

@media (max-width: 575px) {
  .cd-meta {
    grid-template-columns: minmax(0, 1fr);
  }

  .cd-ekle-satir {
    flex-direction: column;
    align-items: stretch;
  }
}
</style>
