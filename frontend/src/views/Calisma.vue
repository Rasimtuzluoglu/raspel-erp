<template>
  <div class="cl-sayfa">
    <PageHeader
      :title="t('calisma.title')"
      :subtitle="t('calisma.subtitle')"
      icon="pi pi-clipboard"
    >
      <template #actions>
        <Button
          type="button"
          :label="t('calisma.yenile')"
          icon="pi pi-refresh"
          outlined
          :loading="genelYukleniyor"
          data-test="cl-yenile"
          @click="tumunuYenile"
        />
        <Button
          type="button"
          :label="t('calisma.yeniGorev')"
          icon="pi pi-plus"
          data-test="cl-yeni-gorev"
          @click="gorevDialogAc()"
        />
      </template>
    </PageHeader>

    <div
      class="cl-sekmeler"
      role="tablist"
      :aria-label="t('calisma.sekmelerAria')"
    >
      <button
        v-for="s in sekmeler"
        :id="`cl-tab-${s.id}`"
        :key="s.id"
        type="button"
        role="tab"
        class="cl-sekme"
        :class="{ 'cl-sekme--aktif': aktifSekme === s.id }"
        :aria-selected="aktifSekme === s.id ? 'true' : 'false'"
        :aria-controls="`cl-panel-${s.id}`"
        :tabindex="aktifSekme === s.id ? 0 : -1"
        :data-test="`cl-tab-${s.id}`"
        @click="sekmeSec(s.id)"
        @keydown.right.prevent="sekmeKaydir(1)"
        @keydown.left.prevent="sekmeKaydir(-1)"
      >
        <i
          :class="s.icon"
          aria-hidden="true"
        />
        {{ s.label }}
      </button>
    </div>

    <section
      :id="`cl-panel-${aktifSekme}`"
      class="cl-panel"
      role="tabpanel"
      :aria-labelledby="`cl-tab-${aktifSekme}`"
    >
      <h2 class="sr-only">
        {{ aktifSekmeBasligi }}
      </h2>

      <!-- OZET -->
      <div
        v-if="aktifSekme === 'ozet'"
        class="cl-icerik"
        data-test="cl-panel-ozet"
      >
        <div
          v-if="ozetHata"
          class="cl-hata-serit"
          role="alert"
        >
          <i
            class="pi pi-exclamation-triangle"
            aria-hidden="true"
          />
          <span>{{ ozetHata }}</span>
          <Button
            type="button"
            :label="t('calisma.tekrarDene')"
            icon="pi pi-refresh"
            size="small"
            outlined
            @click="ozetYukle"
          />
        </div>
        <div
          v-if="ozetYukleniyor && !ozet"
          class="cl-iskelet"
          aria-hidden="true"
        >
          <SkeletonLoader
            :count="4"
            height="42px"
          />
        </div>
        <template v-else>
          <div
            class="cl-kpi-grid"
            data-test="cl-kpi-grid"
          >
            <KpiKart
              :baslik="t('calisma.kpiAcik')"
              :deger="sayi(ozet?.acik)"
              icon="pi pi-list"
              ton="bilgi"
            >
              <template #deger>
                {{ sayi(ozet?.acik) }}
              </template>
            </KpiKart>
            <KpiKart
              :baslik="t('calisma.kpiGeciken')"
              :deger="sayi(ozet?.geciken)"
              icon="pi pi-exclamation-triangle"
              ton="tehlike"
            >
              <template #deger>
                {{ sayi(ozet?.geciken) }}
              </template>
            </KpiKart>
            <KpiKart
              :baslik="t('calisma.kpiBugunBitecek')"
              :deger="sayi(ozet?.bugunBitecek)"
              icon="pi pi-calendar"
              ton="uyari"
            >
              <template #deger>
                {{ sayi(ozet?.bugunBitecek) }}
              </template>
            </KpiKart>
            <KpiKart
              :baslik="t('calisma.kpiBenim')"
              :deger="sayi(ozet?.benim)"
              icon="pi pi-user"
              ton="vurgu"
            >
              <template #deger>
                {{ sayi(ozet?.benim) }}
              </template>
            </KpiKart>
            <KpiKart
              :baslik="t('calisma.kpiOnayBekleyen')"
              :deger="sayi(ozet?.onayBekleyen)"
              icon="pi pi-clock"
              ton="basari"
            >
              <template #deger>
                {{ sayi(ozet?.onayBekleyen) }}
              </template>
            </KpiKart>
            <KpiKart
              :baslik="t('calisma.kpiTamamlananBuAy')"
              :deger="sayi(ozet?.tamamlananBuAy)"
              icon="pi pi-check-circle"
              ton="basari"
            >
              <template #deger>
                {{ sayi(ozet?.tamamlananBuAy) }}
              </template>
            </KpiKart>
          </div>

          <div class="cl-iki-kolon">
            <section class="cl-kart">
              <h2 class="cl-kart-baslik">
                {{ t('calisma.durumDagilimi') }}
              </h2>
              <ul class="cl-dagilim">
                <li
                  v-for="s in durumDagilimSatirlari"
                  :key="`dd-${s.deger}`"
                  class="cl-dagilim-satir"
                >
                  <span class="cl-dagilim-etiket">{{ s.etiket }}</span>
                  <span class="cl-dagilim-bar">
                    <span
                      class="cl-dagilim-dolgu"
                      :style="{ width: `${s.oran}%` }"
                    />
                  </span>
                  <span class="cl-dagilim-sayi">{{ s.adet }}</span>
                </li>
              </ul>
            </section>
            <section class="cl-kart">
              <h2 class="cl-kart-baslik">
                {{ t('calisma.oncelikDagilimi') }}
              </h2>
              <ul class="cl-dagilim">
                <li
                  v-for="s in oncelikDagilimSatirlari"
                  :key="`od-${s.deger}`"
                  class="cl-dagilim-satir"
                >
                  <span class="cl-dagilim-etiket">{{ s.etiket }}</span>
                  <span class="cl-dagilim-bar">
                    <span
                      class="cl-dagilim-dolgu"
                      :class="oncelikSinifi(s.deger)"
                      :style="{ width: `${s.oran}%` }"
                    />
                  </span>
                  <span class="cl-dagilim-sayi">{{ s.adet }}</span>
                </li>
              </ul>
            </section>
          </div>

          <div class="cl-iki-kolon">
            <section class="cl-kart">
              <h2 class="cl-kart-baslik">
                {{ t('calisma.banaAtananlar') }}
              </h2>
              <p
                v-if="!benimGorevler.length"
                class="cl-bos"
              >
                {{ t('calisma.hizliListeBos') }}
              </p>
              <ul
                v-else
                class="cl-hizli-liste"
              >
                <li
                  v-for="g in benimGorevler.slice(0, 8)"
                  :key="`bg-${g.id}`"
                >
                  <button
                    type="button"
                    class="cl-hizli-oge"
                    @click="detayAc(g.id)"
                  >
                    <span class="cl-hizli-ad">{{ g.baslik }}</span>
                    <span
                      class="cl-etiket"
                      :class="durumSinifi(g.durum)"
                    >{{ durumEtiketi(t, g.durum) }}</span>
                    <span class="cl-hizli-tarih">{{ tarih(g.sonTeslimTarihi) }}</span>
                  </button>
                </li>
              </ul>
            </section>
            <section class="cl-kart">
              <h2 class="cl-kart-baslik">
                {{ t('calisma.gecikenler') }}
              </h2>
              <p
                v-if="!gecikenGorevler.length"
                class="cl-bos"
              >
                {{ t('calisma.hizliListeBos') }}
              </p>
              <ul
                v-else
                class="cl-hizli-liste"
              >
                <li
                  v-for="g in gecikenGorevler.slice(0, 8)"
                  :key="`gg-${g.id}`"
                >
                  <button
                    type="button"
                    class="cl-hizli-oge"
                    @click="detayAc(g.id)"
                  >
                    <span class="cl-hizli-ad">{{ g.baslik }}</span>
                    <span class="cl-etiket cd-gecikti">{{ t('calisma.gunGecikme', { n: g.gecikmeGun || 0 }) }}</span>
                    <span class="cl-hizli-tarih">{{ tarih(g.sonTeslimTarihi) }}</span>
                  </button>
                </li>
              </ul>
            </section>
          </div>
        </template>
      </div>

      <!-- LISTE -->
      <div
        v-else-if="aktifSekme === 'liste'"
        class="cl-icerik"
        data-test="cl-panel-liste"
      >
        <form
          class="cl-filtre-bar"
          @submit.prevent="listeyiYukle"
        >
          <div class="cl-filtre-alan cl-filtre-alan--genis">
            <label :for="'cl-liste-arama'">{{ t('calisma.arama') }}</label>
            <InputText
              id="cl-liste-arama"
              v-model="listeFiltre.q"
              :placeholder="t('calisma.aramaPlaceholder')"
              class="w-full"
              data-test="cl-liste-arama"
            />
          </div>
          <div class="cl-filtre-alan">
            <span class="cl-filtre-etiket">{{ t('calisma.durum') }}</span>
            <Select
              v-model="listeFiltre.durum"
              input-id="cl-liste-durum"
              :options="durumSecenekleri"
              option-label="label"
              option-value="value"
              show-clear
              :placeholder="t('calisma.tumu')"
              :aria-label="t('calisma.durum')"
              class="w-full"
              data-test="cl-liste-durum"
            />
          </div>
          <div class="cl-filtre-alan">
            <span class="cl-filtre-etiket">{{ t('calisma.oncelik') }}</span>
            <Select
              v-model="listeFiltre.oncelik"
              input-id="cl-liste-oncelik"
              :options="oncelikSecenekleri"
              option-label="label"
              option-value="value"
              show-clear
              :placeholder="t('calisma.tumu')"
              :aria-label="t('calisma.oncelik')"
              class="w-full"
            />
          </div>
          <div class="cl-filtre-alan">
            <span class="cl-filtre-etiket">{{ t('calisma.departman') }}</span>
            <Select
              v-model="listeFiltre.departmanId"
              input-id="cl-liste-departman"
              :options="departmanSecenekleri"
              option-label="etiket"
              option-value="id"
              show-clear
              filter
              :placeholder="t('calisma.tumu')"
              :aria-label="t('calisma.departman')"
              class="w-full"
            />
          </div>
          <div class="cl-filtre-alan">
            <span class="cl-filtre-etiket">{{ t('calisma.sorumlu') }}</span>
            <Select
              v-model="listeFiltre.sorumluKullaniciId"
              input-id="cl-liste-sorumlu"
              :options="kullaniciSecenekleri"
              option-label="etiket"
              option-value="id"
              show-clear
              filter
              :placeholder="t('calisma.tumu')"
              :aria-label="t('calisma.sorumlu')"
              class="w-full"
            />
          </div>
          <div class="cl-filtre-onaylar">
            <label class="cl-onay">
              <input
                v-model="listeFiltre.benim"
                type="checkbox"
              >
              <span>{{ t('calisma.sadeceBenim') }}</span>
            </label>
            <label class="cl-onay">
              <input
                v-model="listeFiltre.geciken"
                type="checkbox"
              >
              <span>{{ t('calisma.sadeceGeciken') }}</span>
            </label>
            <label class="cl-onay">
              <input
                v-model="listeFiltre.acik"
                type="checkbox"
              >
              <span>{{ t('calisma.sadeceAcik') }}</span>
            </label>
          </div>
          <div class="cl-filtre-butonlar">
            <Button
              type="submit"
              :label="t('calisma.filtrele')"
              icon="pi pi-filter"
              size="small"
              :loading="listeYukleniyor"
              data-test="cl-liste-filtrele"
            />
            <Button
              type="button"
              :label="t('calisma.filtreTemizle')"
              icon="pi pi-filter-slash"
              size="small"
              outlined
              @click="listeFiltreTemizle"
            />
          </div>
        </form>

        <p class="cl-sonuc-sayisi">
          {{ t('calisma.filtreSonuc', { n: gorevListesi.length }) }}
        </p>

        <div
          v-if="listeYukleniyor && !gorevListesi.length"
          class="cl-iskelet"
          aria-hidden="true"
        >
          <SkeletonLoader
            :count="4"
            height="40px"
          />
        </div>
        <EmptyState
          v-else-if="!gorevListesi.length"
          icon="pi pi-list"
          :message="t('calisma.gorevYok')"
        />
        <div
          v-else
          class="cl-tablo-kapsam"
        >
          <table
            class="cl-tablo"
            data-test="cl-liste-tablo"
          >
            <caption class="sr-only">
              {{ t('calisma.listeTabloBaslik') }}
            </caption>
            <thead>
              <tr>
                <th scope="col">
                  {{ t('calisma.baslik') }}
                </th>
                <th scope="col">
                  {{ t('calisma.tabloSorumlu') }}
                </th>
                <th scope="col">
                  {{ t('calisma.tabloDepartman') }}
                </th>
                <th scope="col">
                  {{ t('calisma.durum') }}
                </th>
                <th scope="col">
                  {{ t('calisma.oncelik') }}
                </th>
                <th scope="col">
                  {{ t('calisma.baslangicTarihi') }}
                </th>
                <th scope="col">
                  {{ t('calisma.sonTeslimTarihi') }}
                </th>
                <th
                  scope="col"
                  class="cl-sayi"
                >
                  {{ t('calisma.ilerleme') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="g in gorevListesi"
                :key="g.id"
                class="cl-tablo-satir"
                @click="detayAc(g.id)"
              >
                <td>
                  <button
                    type="button"
                    class="cl-baslik-link"
                    @click.stop="detayAc(g.id)"
                  >
                    {{ g.baslik }}
                  </button>
                </td>
                <td>{{ g.sorumluAd || t('calisma.atanmamis') }}</td>
                <td>{{ g.departmanAd || '-' }}</td>
                <td @click.stop>
                  <Select
                    :model-value="g.durum"
                    :options="durumSecenekleri"
                    option-label="label"
                    option-value="value"
                    class="cl-durum-sec"
                    :aria-label="t('calisma.durumDegistir')"
                    :data-test="`cl-liste-durum-${g.id}`"
                    @update:model-value="(v) => hizliDurumDegistir(g, v)"
                  />
                </td>
                <td>
                  <span
                    class="cl-etiket"
                    :class="oncelikSinifi(g.oncelik)"
                  >{{ oncelikEtiketi(t, g.oncelik) }}</span>
                </td>
                <td>{{ tarih(g.baslangicTarihi) }}</td>
                <td :class="{ 'cd-gecikti': g.gecikti }">
                  {{ tarih(g.sonTeslimTarihi) }}
                  <span
                    v-if="g.gecikti && g.gecikmeGun > 0"
                    class="cl-gecikme-not"
                  >{{ t('calisma.gunGecikme', { n: g.gecikmeGun }) }}</span>
                </td>
                <td class="cl-sayi">
                  <span class="cl-il-bar">
                    <span
                      class="cl-il-dolgu"
                      :style="{ width: `${Math.min(100, Math.max(0, sayi(g.ilerlemeYuzde)))}%` }"
                    />
                  </span>
                  <span class="cl-il-sayi">{{ sayi(g.ilerlemeYuzde) }}%</span>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <!-- KANBAN -->
      <div
        v-else-if="aktifSekme === 'kanban'"
        class="cl-icerik"
        data-test="cl-panel-kanban"
      >
        <form
          class="cl-filtre-bar"
          @submit.prevent="kanbanYukle"
        >
          <div class="cl-filtre-alan cl-filtre-alan--genis">
            <label for="cl-kanban-arama">{{ t('calisma.arama') }}</label>
            <InputText
              id="cl-kanban-arama"
              v-model="kanbanFiltre.q"
              :placeholder="t('calisma.aramaPlaceholder')"
              class="w-full"
            />
          </div>
          <div class="cl-filtre-alan">
            <span class="cl-filtre-etiket">{{ t('calisma.departman') }}</span>
            <Select
              v-model="kanbanFiltre.departmanId"
              input-id="cl-kanban-departman"
              :options="departmanSecenekleri"
              option-label="etiket"
              option-value="id"
              show-clear
              filter
              :placeholder="t('calisma.tumu')"
              :aria-label="t('calisma.departman')"
              class="w-full"
            />
          </div>
          <div class="cl-filtre-alan">
            <span class="cl-filtre-etiket">{{ t('calisma.sorumlu') }}</span>
            <Select
              v-model="kanbanFiltre.sorumluKullaniciId"
              input-id="cl-kanban-sorumlu"
              :options="kullaniciSecenekleri"
              option-label="etiket"
              option-value="id"
              show-clear
              filter
              :placeholder="t('calisma.tumu')"
              :aria-label="t('calisma.sorumlu')"
              class="w-full"
            />
          </div>
          <div class="cl-filtre-alan">
            <span class="cl-filtre-etiket">{{ t('calisma.oncelik') }}</span>
            <Select
              v-model="kanbanFiltre.oncelik"
              input-id="cl-kanban-oncelik"
              :options="oncelikSecenekleri"
              option-label="label"
              option-value="value"
              show-clear
              :placeholder="t('calisma.tumu')"
              :aria-label="t('calisma.oncelik')"
              class="w-full"
            />
          </div>
          <div class="cl-filtre-onaylar">
            <label class="cl-onay">
              <input
                v-model="kanbanFiltre.benim"
                type="checkbox"
              >
              <span>{{ t('calisma.sadeceBenim') }}</span>
            </label>
          </div>
          <div class="cl-filtre-butonlar">
            <Button
              type="submit"
              :label="t('calisma.filtrele')"
              icon="pi pi-filter"
              size="small"
              :loading="kanbanYukleniyor"
            />
          </div>
        </form>

        <p
          v-if="kanbanToplam != null"
          class="cl-sonuc-sayisi"
        >
          {{ t('calisma.kanbanToplam', { n: kanbanToplam }) }}
        </p>
        <div
          v-if="kanbanYukleniyor && !kanbanYuklendi"
          class="cl-iskelet"
          aria-hidden="true"
        >
          <SkeletonLoader
            :count="4"
            height="42px"
          />
        </div>
        <CalismaKanban
          v-else
          :kolonlar="kanbanKolonlar"
          @gorev-sec="detayAc"
          @durum-degistir="kanbanDurumDegistir"
        />
      </div>

      <!-- TAKVIM -->
      <div
        v-else-if="aktifSekme === 'takvim'"
        class="cl-icerik"
        data-test="cl-panel-takvim"
      >
        <CalismaTakvim
          :ay="takvimAy"
          :gorevler="takvimGorevler"
          :secili-gun="takvimSeciliGun"
          @ay-degistir="takvimAyDegistir"
          @gun-sec="takvimGunSec"
          @gorev-sec="detayAc"
          @gorev-olustur="gorevDialogAcTarih"
        />
      </div>

      <!-- GANTT -->
      <div
        v-else-if="aktifSekme === 'gantt'"
        class="cl-icerik"
        data-test="cl-panel-gantt"
      >
        <form
          class="cl-filtre-bar"
          @submit.prevent="ganttYukle"
        >
          <div class="cl-filtre-alan">
            <label for="cl-gantt-baslangic">{{ t('calisma.ganttBaslangic') }}</label>
            <input
              id="cl-gantt-baslangic"
              v-model="ganttBaslangic"
              type="date"
              class="cl-girdi"
            >
          </div>
          <div class="cl-filtre-alan">
            <label for="cl-gantt-bitis">{{ t('calisma.ganttBitis') }}</label>
            <input
              id="cl-gantt-bitis"
              v-model="ganttBitis"
              type="date"
              class="cl-girdi"
            >
          </div>
          <div class="cl-filtre-butonlar">
            <Button
              type="submit"
              :label="t('calisma.ganttUygula')"
              icon="pi pi-calendar"
              size="small"
              :loading="ganttYukleniyor"
            />
          </div>
        </form>
        <div
          v-if="ganttYukleniyor && !ganttYuklendi"
          class="cl-iskelet"
          aria-hidden="true"
        >
          <SkeletonLoader
            :count="4"
            height="42px"
          />
        </div>
        <CalismaGantt
          v-else
          :gorevler="ganttGorevler"
          :baslangic="ganttBaslangic"
          :bitis="ganttBitis"
          @gorev-sec="detayAc"
        />
      </div>

      <!-- IS YUKU -->
      <div
        v-else-if="aktifSekme === 'isYuku'"
        class="cl-icerik"
        data-test="cl-panel-is-yuku"
      >
        <div
          v-if="isYukuHata"
          class="cl-hata-serit"
          role="alert"
        >
          <i
            class="pi pi-exclamation-triangle"
            aria-hidden="true"
          />
          <span>{{ isYukuHata }}</span>
          <Button
            type="button"
            :label="t('calisma.tekrarDene')"
            icon="pi pi-refresh"
            size="small"
            outlined
            @click="isYukuYukle"
          />
        </div>
        <div
          v-if="isYukuYukleniyor && !isYuku"
          class="cl-iskelet"
          aria-hidden="true"
        >
          <SkeletonLoader
            :count="4"
            height="42px"
          />
        </div>
        <template v-else>
          <div class="cl-kpi-grid">
            <KpiKart
              :baslik="t('calisma.isYukuToplamAcik')"
              :deger="sayi(isYuku?.toplamAcik)"
              icon="pi pi-list"
              ton="bilgi"
            >
              <template #deger>
                {{ sayi(isYuku?.toplamAcik) }}
              </template>
            </KpiKart>
            <KpiKart
              :baslik="t('calisma.isYukuToplamAgirlik')"
              :deger="sayi(isYuku?.toplamAgirlik)"
              icon="pi pi-chart-bar"
              ton="vurgu"
            >
              <template #deger>
                {{ sayi(isYuku?.toplamAgirlik) }}
              </template>
            </KpiKart>
          </div>

          <EmptyState
            v-if="!(isYuku?.satirlar || []).length"
            icon="pi pi-users"
            :message="t('calisma.isYukuBos')"
          />
          <div
            v-else
            class="cl-yuk-grid"
          >
            <article
              v-for="s in isYuku?.satirlar || []"
              :key="`iy-${s.kullaniciId}`"
              class="cl-yuk-kart"
              :class="{ 'cl-yuk-kart--yuksek': yuksekYuk(s) }"
            >
              <header class="cl-yuk-ust">
                <span class="cl-yuk-ad">{{ s.ad || `#${s.kullaniciId}` }}</span>
                <span
                  v-if="yuksekYuk(s)"
                  class="cl-etiket cd-gecikti"
                >{{ t('calisma.isYukuYuksek') }}</span>
              </header>
              <div
                class="cl-yuk-bar"
                role="progressbar"
                :aria-label="t('calisma.isYukuBarAria', { ad: s.ad || `#${s.kullaniciId}`, yuk: sayi(s.agirlikliYuk) })"
                :aria-valuenow="sayi(s.agirlikliYuk)"
                aria-valuemin="0"
                :aria-valuemax="maxYuk"
              >
                <span
                  class="cl-yuk-dolgu"
                  :style="{ width: `${yukOrani(s)}%` }"
                />
              </div>
              <dl class="cl-yuk-metrikler">
                <div>
                  <dt>{{ t('calisma.isYukuAgirlikliYuk') }}</dt>
                  <dd>{{ sayi(s.agirlikliYuk) }}</dd>
                </div>
                <div>
                  <dt>{{ t('calisma.isYukuAcikGorev') }}</dt>
                  <dd>{{ sayi(s.acikGorev) }}</dd>
                </div>
                <div>
                  <dt>{{ t('calisma.isYukuGeciken') }}</dt>
                  <dd>{{ sayi(s.geciken) }}</dd>
                </div>
                <div>
                  <dt>{{ t('calisma.isYukuBuHafta') }}</dt>
                  <dd>{{ sayi(s.buHaftaBitecek) }}</dd>
                </div>
                <div>
                  <dt>{{ t('calisma.isYukuDevamEden') }}</dt>
                  <dd>{{ sayi(s.devamEden) }}</dd>
                </div>
                <div>
                  <dt>{{ t('calisma.isYukuOnayBekleyen') }}</dt>
                  <dd>{{ sayi(s.onayBekleyen) }}</dd>
                </div>
                <div>
                  <dt>{{ t('calisma.isYukuSon30Tamamlanan') }}</dt>
                  <dd>{{ sayi(s.son30Tamamlanan) }}</dd>
                </div>
              </dl>
            </article>
          </div>
        </template>
      </div>

      <!-- PERFORMANS -->
      <div
        v-else-if="aktifSekme === 'performans'"
        class="cl-icerik"
        data-test="cl-panel-performans"
      >
        <form
          class="cl-filtre-bar"
          @submit.prevent="performansYukle"
        >
          <div class="cl-filtre-alan">
            <label for="cl-perf-baslangic">{{ t('calisma.perfBaslangic') }}</label>
            <input
              id="cl-perf-baslangic"
              v-model="perfBaslangic"
              type="date"
              class="cl-girdi"
            >
          </div>
          <div class="cl-filtre-alan">
            <label for="cl-perf-bitis">{{ t('calisma.perfBitis') }}</label>
            <input
              id="cl-perf-bitis"
              v-model="perfBitis"
              type="date"
              class="cl-girdi"
            >
          </div>
          <div class="cl-filtre-alan">
            <span class="cl-filtre-etiket">{{ t('calisma.perfDepartman') }}</span>
            <Select
              v-model="perfDepartmanId"
              input-id="cl-perf-departman"
              :options="departmanSecenekleri"
              option-label="etiket"
              option-value="id"
              show-clear
              filter
              :placeholder="t('calisma.tumu')"
              :aria-label="t('calisma.perfDepartman')"
              class="w-full"
            />
          </div>
          <div class="cl-filtre-butonlar">
            <Button
              type="submit"
              :label="t('calisma.perfUygula')"
              icon="pi pi-filter"
              size="small"
              :loading="performansYukleniyor"
            />
          </div>
        </form>

        <div
          v-if="performansYukleniyor && !performans"
          class="cl-iskelet"
          aria-hidden="true"
        >
          <SkeletonLoader
            :count="4"
            height="42px"
          />
        </div>
        <template v-else-if="performans">
          <div class="cl-kpi-grid">
            <KpiKart
              :baslik="t('calisma.perfTamamlanan')"
              :deger="sayi(performans.toplamTamamlanan)"
              icon="pi pi-check-circle"
              ton="basari"
            >
              <template #deger>
                {{ sayi(performans.toplamTamamlanan) }}
              </template>
            </KpiKart>
            <KpiKart
              :baslik="t('calisma.perfZamaninda')"
              :deger="sayi(performans.zamanindaYuzde)"
              icon="pi pi-clock"
              ton="vurgu"
            >
              <template #deger>
                {{ yuzdeMetni(performans.zamanindaYuzde) }}
              </template>
            </KpiKart>
            <KpiKart
              :baslik="t('calisma.perfGecikenAcik')"
              :deger="sayi(performans.toplamGecikenAcik)"
              icon="pi pi-exclamation-triangle"
              ton="tehlike"
            >
              <template #deger>
                {{ sayi(performans.toplamGecikenAcik) }}
              </template>
            </KpiKart>
            <KpiKart
              :baslik="t('calisma.perfAcikToplam')"
              :deger="sayi(performans.toplamAcik)"
              icon="pi pi-list"
              ton="bilgi"
            >
              <template #deger>
                {{ sayi(performans.toplamAcik) }}
              </template>
            </KpiKart>
          </div>

          <EmptyState
            v-if="!(performans.satirlar || []).length"
            icon="pi pi-chart-bar"
            :message="t('calisma.perfBos')"
          />
          <div
            v-else
            class="cl-tablo-kapsam"
          >
            <table
              class="cl-tablo"
              data-test="cl-performans-tablo"
            >
              <caption class="sr-only">
                {{ t('calisma.perfTabloBaslik') }}
              </caption>
              <thead>
                <tr>
                  <th scope="col">
                    {{ t('calisma.perfTabloKullanici') }}
                  </th>
                  <th
                    scope="col"
                    class="cl-sayi"
                  >
                    {{ t('calisma.perfTabloTamamlanan') }}
                  </th>
                  <th
                    scope="col"
                    class="cl-sayi"
                  >
                    {{ t('calisma.perfTabloZamaninda') }}
                  </th>
                  <th
                    scope="col"
                    class="cl-sayi"
                  >
                    {{ t('calisma.perfTabloGeciken') }}
                  </th>
                  <th
                    scope="col"
                    class="cl-sayi"
                  >
                    {{ t('calisma.perfTabloDevam') }}
                  </th>
                  <th
                    scope="col"
                    class="cl-sayi"
                  >
                    {{ t('calisma.perfTabloAcik') }}
                  </th>
                  <th
                    scope="col"
                    class="cl-sayi"
                  >
                    {{ t('calisma.perfTabloOrtSure') }}
                  </th>
                </tr>
              </thead>
              <tbody>
                <tr
                  v-for="r in performans.satirlar"
                  :key="`pf-${r.kullaniciId}`"
                >
                  <td>{{ r.ad || `#${r.kullaniciId}` }}</td>
                  <td class="cl-sayi">
                    {{ sayi(r.tamamlanan) }}
                  </td>
                  <td class="cl-sayi">
                    {{ yuzdeMetni(r.zamanindaYuzde) }}
                  </td>
                  <td class="cl-sayi">
                    {{ sayi(r.gecikenAcik) }}
                  </td>
                  <td class="cl-sayi">
                    {{ sayi(r.devamEden) }}
                  </td>
                  <td class="cl-sayi">
                    {{ sayi(r.toplamAcik) }}
                  </td>
                  <td class="cl-sayi">
                    {{ t('calisma.perfGunDeger', { n: sayi(r.ortalamaTamamlamaGun) }) }}
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </template>
      </div>

      <!-- ONAYLAR -->
      <div
        v-else-if="aktifSekme === 'onaylar'"
        class="cl-icerik"
        data-test="cl-panel-onaylar"
      >
        <p class="cl-panel-aciklama">
          {{ t('calisma.onaylarAciklama') }}
        </p>
        <div
          v-if="onayYukleniyor && !onayListesi.length"
          class="cl-iskelet"
          aria-hidden="true"
        >
          <SkeletonLoader
            :count="4"
            height="40px"
          />
        </div>
        <EmptyState
          v-else-if="!onayListesi.length"
          icon="pi pi-check-circle"
          :message="t('calisma.onaylarBos')"
        />
        <div
          v-else
          class="cl-tablo-kapsam"
        >
          <table
            class="cl-tablo"
            data-test="cl-onaylar-tablo"
          >
            <caption class="sr-only">
              {{ t('calisma.onaylarBaslik') }}
            </caption>
            <thead>
              <tr>
                <th scope="col">
                  {{ t('calisma.baslik') }}
                </th>
                <th scope="col">
                  {{ t('calisma.tabloSorumlu') }}
                </th>
                <th scope="col">
                  {{ t('calisma.tabloDepartman') }}
                </th>
                <th scope="col">
                  {{ t('calisma.oncelik') }}
                </th>
                <th scope="col">
                  {{ t('calisma.sonTeslimTarihi') }}
                </th>
                <th scope="col">
                  {{ t('calisma.islem') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="g in onayListesi"
                :key="`on-${g.id}`"
              >
                <td>
                  <button
                    type="button"
                    class="cl-baslik-link"
                    @click="detayAc(g.id)"
                  >
                    {{ g.baslik }}
                  </button>
                </td>
                <td>{{ g.sorumluAd || t('calisma.atanmamis') }}</td>
                <td>{{ g.departmanAd || '-' }}</td>
                <td>
                  <span
                    class="cl-etiket"
                    :class="oncelikSinifi(g.oncelik)"
                  >{{ oncelikEtiketi(t, g.oncelik) }}</span>
                </td>
                <td>{{ tarih(g.sonTeslimTarihi) }}</td>
                <td>
                  <div class="cl-islem-butonlar">
                    <Button
                      type="button"
                      :label="t('calisma.onayla')"
                      icon="pi pi-check"
                      size="small"
                      severity="success"
                      outlined
                      :data-test="`cl-onayla-${g.id}`"
                      @click="onayKararAc(g, 'onayla')"
                    />
                    <Button
                      type="button"
                      :label="t('calisma.reddet')"
                      icon="pi pi-times"
                      size="small"
                      severity="danger"
                      outlined
                      :data-test="`cl-reddet-${g.id}`"
                      @click="onayKararAc(g, 'reddet')"
                    />
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <!-- DEPARTMANLAR -->
      <div
        v-else-if="aktifSekme === 'departmanlar'"
        class="cl-icerik"
        data-test="cl-panel-departmanlar"
      >
        <div class="cl-bolum-ust">
          <p class="cl-panel-aciklama">
            {{ t('calisma.deptAciklama') }}
          </p>
          <Button
            v-if="departmanYonetebilir"
            type="button"
            :label="t('calisma.deptYeni')"
            icon="pi pi-plus"
            size="small"
            data-test="cl-dept-yeni"
            @click="departmanDialogAc()"
          />
        </div>
        <div
          v-if="departmanYukleniyor && !departmanlar.length"
          class="cl-iskelet"
          aria-hidden="true"
        >
          <SkeletonLoader
            :count="4"
            height="40px"
          />
        </div>
        <EmptyState
          v-else-if="!departmanlar.length"
          icon="pi pi-sitemap"
          :message="t('calisma.deptBos')"
        />
        <div
          v-else
          class="cl-tablo-kapsam"
        >
          <table
            class="cl-tablo"
            data-test="cl-dept-tablo"
          >
            <caption class="sr-only">
              {{ t('calisma.deptBaslik') }}
            </caption>
            <thead>
              <tr>
                <th scope="col">
                  {{ t('calisma.deptAd') }}
                </th>
                <th scope="col">
                  {{ t('calisma.deptKod') }}
                </th>
                <th scope="col">
                  {{ t('calisma.aciklama') }}
                </th>
                <th scope="col">
                  {{ t('calisma.deptYonetici') }}
                </th>
                <th
                  scope="col"
                  class="cl-sayi"
                >
                  {{ t('calisma.deptKullaniciSayisi') }}
                </th>
                <th
                  scope="col"
                  class="cl-sayi"
                >
                  {{ t('calisma.deptAcikGorev') }}
                </th>
                <th scope="col">
                  {{ t('calisma.durum') }}
                </th>
                <th
                  v-if="departmanYonetebilir"
                  scope="col"
                >
                  {{ t('calisma.islem') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="d in departmanlar"
                :key="`dep-${d.id}`"
              >
                <td>
                  <span class="cl-dept-ad">
                    <span
                      class="cl-renk-nokta"
                      :style="{ backgroundColor: d.renk || 'var(--accent)' }"
                      aria-hidden="true"
                    />
                    {{ d.ad }}
                  </span>
                </td>
                <td>{{ d.kod }}</td>
                <td>{{ d.aciklama || '-' }}</td>
                <td>{{ d.yoneticiAd || t('calisma.atanmamis') }}</td>
                <td class="cl-sayi">
                  {{ sayi(d.kullaniciSayisi) }}
                </td>
                <td class="cl-sayi">
                  {{ sayi(d.acikGorevSayisi) }}
                </td>
                <td>
                  <span
                    class="cl-etiket"
                    :class="d.aktif ? 'cg-durum--tamam' : 'cg-durum--iptal'"
                  >{{ d.aktif ? t('common.active') : t('common.passive') }}</span>
                </td>
                <td v-if="departmanYonetebilir">
                  <div class="cl-islem-butonlar">
                    <Button
                      type="button"
                      :label="t('calisma.duzenle')"
                      icon="pi pi-pencil"
                      size="small"
                      outlined
                      :data-test="`cl-dept-duzenle-${d.id}`"
                      @click="departmanDialogAc(d)"
                    />
                    <Button
                      type="button"
                      :label="d.aktif ? t('calisma.deptPasiflestir') : t('calisma.deptAktiflestir')"
                      icon="pi pi-power-off"
                      size="small"
                      outlined
                      :data-test="`cl-dept-durum-${d.id}`"
                      @click="departmanDurumDegistir(d)"
                    />
                    <Button
                      v-if="departmanYonetebilir"
                      type="button"
                      :label="t('common.delete')"
                      icon="pi pi-trash"
                      size="small"
                      severity="danger"
                      text
                      :data-test="`cl-dept-sil-${d.id}`"
                      @click="departmanSilAc(d)"
                    />
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </section>

    <CalismaDetayDrawer
      v-model:visible="detayGorunur"
      :gorev-id="seciliGorevId"
      :ben="ben"
      :kullanicilar="kullanicilar"
      :yenile-anahtar="detayYenileAnahtar"
      @gorev-sec="detayAc"
      @duzenle="detayDuzenle"
      @degisti="detayDegisti"
      @silindi="detaySilindi"
    />

    <CalismaGorevDialog
      v-model:visible="gorevDialogGorunur"
      :gorev="gorevDialogKayit"
      :kullanicilar="kullanicilar"
      :departmanlar="departmanlar"
      :kaydediliyor="gorevKaydediliyor"
      :varsayilan-tarih="gorevVarsayilanTarih"
      :varsayilan-sorumlu="gorevVarsayilanSorumlu"
      @kaydet="gorevKaydet"
    />

    <AppDialog
      v-model:visible="onayKararGorunur"
      :header="onayKararTuru === 'reddet' ? t('calisma.kararBaslikReddet') : t('calisma.kararBaslikOnayla')"
      size="sm"
      :draggable="false"
    >
      <p class="cl-dialog-aciklama">
        {{ onayKararTuru === 'reddet' ? t('calisma.kararAciklamaReddet') : t('calisma.kararAciklamaOnayla') }}
      </p>
      <div class="cl-dialog-alan">
        <label
          class="cl-etiket-metin"
          for="cl-onay-gerekce"
        >{{ t('calisma.gerekce') }}</label>
        <Textarea
          id="cl-onay-gerekce"
          v-model="onayKararGerekce"
          rows="3"
          maxlength="500"
          class="w-full"
          data-test="cl-onay-gerekce"
        />
        <p
          v-if="onayKararHata"
          class="cl-hata-metin"
          role="alert"
        >
          {{ onayKararHata }}
        </p>
      </div>
      <template #footer>
        <Button
          type="button"
          :label="t('common.cancel')"
          class="p-button-text"
          :disabled="onayKararKaydediliyor"
          @click="onayKararGorunur = false"
        />
        <Button
          type="button"
          :label="onayKararTuru === 'reddet' ? t('calisma.reddet') : t('calisma.onayla')"
          :icon="onayKararTuru === 'reddet' ? 'pi pi-times' : 'pi pi-check'"
          :severity="onayKararTuru === 'reddet' ? 'danger' : 'success'"
          :loading="onayKararKaydediliyor"
          data-test="cl-onay-karar-onay"
          @click="onayKararUygula"
        />
      </template>
    </AppDialog>

    <AppDialog
      v-model:visible="departmanDialogGorunur"
      :header="departmanKayit?.id ? t('calisma.deptDuzenle') : t('calisma.deptYeni')"
      size="sm"
      :draggable="false"
    >
      <form
        class="cl-dept-form"
        @submit.prevent="departmanKaydet"
      >
        <div class="cl-dialog-alan">
          <label
            class="cl-etiket-metin"
            for="cl-dept-ad"
          >{{ t('calisma.deptAd') }} *</label>
          <InputText
            id="cl-dept-ad"
            v-model="departmanForm.ad"
            maxlength="120"
            class="w-full"
            data-test="cl-dept-ad"
          />
        </div>
        <div class="cl-dialog-alan">
          <label
            class="cl-etiket-metin"
            for="cl-dept-kod"
          >{{ t('calisma.deptKod') }} *</label>
          <InputText
            id="cl-dept-kod"
            v-model="departmanForm.kod"
            maxlength="40"
            class="w-full"
            data-test="cl-dept-kod"
          />
        </div>
        <div class="cl-dialog-alan">
          <label
            class="cl-etiket-metin"
            for="cl-dept-aciklama"
          >{{ t('calisma.aciklama') }}</label>
          <Textarea
            id="cl-dept-aciklama"
            v-model="departmanForm.aciklama"
            rows="2"
            maxlength="500"
            class="w-full"
          />
        </div>
        <div class="cl-dialog-grid">
          <div class="cl-dialog-alan">
            <label
              class="cl-etiket-metin"
              for="cl-dept-renk"
            >{{ t('calisma.deptRenk') }}</label>
            <input
              id="cl-dept-renk"
              v-model="departmanForm.renk"
              type="color"
              class="cl-renk-secici"
            >
          </div>
          <div class="cl-dialog-alan">
            <span class="cl-etiket-metin">{{ t('calisma.deptYonetici') }}</span>
            <Select
              v-model="departmanForm.yoneticiKullaniciId"
              input-id="cl-dept-yonetici"
              :options="kullaniciSecenekleri"
              option-label="etiket"
              option-value="id"
              show-clear
              filter
              :placeholder="t('calisma.deptYoneticiSec')"
              :aria-label="t('calisma.deptYonetici')"
              class="w-full"
            />
          </div>
        </div>
        <div class="cl-dept-aktif">
          <label
            class="cl-etiket-metin"
            for="cl-dept-aktif"
          >{{ t('calisma.deptAktif') }}</label>
          <ToggleSwitch
            v-model="departmanForm.aktif"
            input-id="cl-dept-aktif"
          />
        </div>
        <p
          v-if="departmanFormHata"
          class="cl-hata-metin"
          role="alert"
        >
          {{ departmanFormHata }}
        </p>
      </form>
      <template #footer>
        <Button
          type="button"
          :label="t('common.cancel')"
          class="p-button-text"
          :disabled="departmanKaydediliyor"
          @click="departmanDialogGorunur = false"
        />
        <Button
          type="button"
          :label="t('calisma.gorevKaydet')"
          icon="pi pi-check"
          :loading="departmanKaydediliyor"
          data-test="cl-dept-kaydet"
          @click="departmanKaydet"
        />
      </template>
    </AppDialog>
  </div>
</template>

<script setup>
import { computed, getCurrentInstance, nextTick, onMounted, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { getActivePinia } from 'pinia'
import { useConfirm } from 'primevue/useconfirm'
import PageHeader from '../components/PageHeader.vue'
import KpiKart from '../components/KpiKart.vue'
import EmptyState from '../components/EmptyState.vue'
import SkeletonLoader from '../components/SkeletonLoader.vue'
import AppDialog from '../components/AppDialog.vue'
import Button from 'primevue/button'
import InputText from 'primevue/inputtext'
import Select from 'primevue/select'
import Textarea from 'primevue/textarea'
import ToggleSwitch from 'primevue/toggleswitch'
import CalismaKanban from '../components/calisma/CalismaKanban.vue'
import CalismaTakvim from '../components/calisma/CalismaTakvim.vue'
import CalismaGantt from '../components/calisma/CalismaGantt.vue'
import CalismaGorevDialog from '../components/calisma/CalismaGorevDialog.vue'
import CalismaDetayDrawer from '../components/calisma/CalismaDetayDrawer.vue'
import { calismaAPI } from '../api/index.js'
import { useAuthStore } from '../stores/authStore.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { formatDate } from '../utils/format.js'
import {
  DURUMLAR,
  ONCELIKLER,
  KANBAN_KOLONLARI,
  durumEtiketi,
  oncelikEtiketi,
  oncelikSinifi,
  durumSinifi,
  kullaniciAdi,
  sayi,
  bugunIso,
  gunEkle,
  ayristirIso,
  isoGun
} from '../components/calisma/calismaYardimci.js'

const { t } = useI18n()
const globalProps = getCurrentInstance()?.appContext?.config?.globalProperties
const authStore = getActivePinia() ? useAuthStore() : null
const confirm = useConfirm()
const toastBildirim = useToastBildirim()

const tarih = (v) => formatDate(v, '-')
const yuzdeMetni = (v) => `${Number(sayi(v)).toFixed(1)}%`

const veri = (r) => r?.data ?? null
const liste = (r) => {
  const d = r?.data
  if (Array.isArray(d)) return d
  if (Array.isArray(d?.content)) return d.content
  return []
}
const hataMesaji = (err) => err?.response?.data?.message || t('calisma.islemBasarisiz')

const sekmeler = computed(() => [
  { id: 'ozet', label: t('calisma.sekmeOzet'), icon: 'pi pi-chart-pie' },
  { id: 'liste', label: t('calisma.sekmeListe'), icon: 'pi pi-list' },
  { id: 'kanban', label: t('calisma.sekmeKanban'), icon: 'pi pi-th-large' },
  { id: 'takvim', label: t('calisma.sekmeTakvim'), icon: 'pi pi-calendar' },
  { id: 'gantt', label: t('calisma.sekmeGantt'), icon: 'pi pi-chart-bar' },
  { id: 'isYuku', label: t('calisma.sekmeIsYuku'), icon: 'pi pi-users' },
  { id: 'performans', label: t('calisma.sekmePerformans'), icon: 'pi pi-gauge' },
  { id: 'onaylar', label: t('calisma.sekmeOnaylar'), icon: 'pi pi-check-circle' },
  { id: 'departmanlar', label: t('calisma.sekmeDepartmanlar'), icon: 'pi pi-sitemap' }
])

const aktifSekme = ref('ozet')
const genelYukleniyor = ref(false)
const aktifSekmeBasligi = computed(
  () => sekmeler.value.find((s) => s.id === aktifSekme.value)?.label || ''
)

const ben = ref(null)
const kullanicilar = ref([])
const departmanlar = ref([])

const durumSecenekleri = computed(() => DURUMLAR.map((d) => ({ value: d, label: durumEtiketi(t, d) })))
const oncelikSecenekleri = computed(() => ONCELIKLER.map((o) => ({ value: o, label: oncelikEtiketi(t, o) })))
const kullaniciSecenekleri = computed(() =>
  kullanicilar.value.map((k) => ({ id: k.id, etiket: kullaniciAdi(k) }))
)
const departmanSecenekleri = computed(() =>
  departmanlar.value.map((d) => ({ id: d.id, etiket: d.ad || d.kod || `#${d.id}` }))
)

const departmanYonetebilir = computed(() => {
  if (ben.value?.admin === true) return true
  const rol = String(ben.value?.role || '').toUpperCase()
  if (rol === 'ADMIN') return true
  if (authStore?.yetkiYuklendi && authStore.hasPermission('CALISMA_ADMIN')) return true
  return false
})

// --- Ozet -----------------------------------------------------------------
const ozet = ref(null)
const ozetYukleniyor = ref(false)
const ozetHata = ref('')
const benimGorevler = ref([])
const gecikenGorevler = ref([])

const dagilimSatirlari = (dagilim, degerler, etiketFn) => {
  const toplam = degerler.reduce((acc, d) => acc + sayi(dagilim?.[d]), 0)
  return degerler.map((d) => {
    const adet = sayi(dagilim?.[d])
    return {
      deger: d,
      etiket: etiketFn(d),
      adet,
      oran: toplam > 0 ? Math.round((adet / toplam) * 100) : 0
    }
  })
}

const durumDagilimSatirlari = computed(() =>
  dagilimSatirlari(ozet.value?.durumDagilimi, DURUMLAR, (d) => durumEtiketi(t, d))
)
const oncelikDagilimSatirlari = computed(() =>
  dagilimSatirlari(ozet.value?.oncelikDagilimi, ONCELIKLER, (o) => oncelikEtiketi(t, o))
)

const ozetYukle = async () => {
  ozetYukleniyor.value = true
  ozetHata.value = ''
  try {
    const [o, b, g] = await Promise.allSettled([
      calismaAPI.ozet(),
      calismaAPI.gorevler({ benim: true, acik: true }),
      calismaAPI.gorevler({ geciken: true })
    ])
    if (o.status === 'fulfilled') ozet.value = veri(o.value) || {}
    else ozetHata.value = hataMesaji(o.reason)
    benimGorevler.value = b.status === 'fulfilled' ? liste(b.value) : []
    gecikenGorevler.value = g.status === 'fulfilled' ? liste(g.value) : []
  } finally {
    ozetYukleniyor.value = false
  }
}

// --- Liste ----------------------------------------------------------------
const bosListeFiltre = () => ({
  q: '',
  durum: null,
  oncelik: null,
  departmanId: null,
  sorumluKullaniciId: null,
  benim: false,
  geciken: false,
  acik: false
})
const listeFiltre = ref(bosListeFiltre())
const gorevListesi = ref([])
const listeYukleniyor = ref(false)

const listeyiParametreleri = () => {
  const f = listeFiltre.value
  const p = {}
  if (String(f.q || '').trim()) p.q = String(f.q).trim()
  if (f.durum) p.durum = f.durum
  if (f.oncelik) p.oncelik = f.oncelik
  if (f.departmanId != null) p.departmanId = f.departmanId
  if (f.sorumluKullaniciId != null) p.sorumluKullaniciId = f.sorumluKullaniciId
  if (f.benim) p.benim = true
  if (f.geciken) p.geciken = true
  if (f.acik) p.acik = true
  return p
}

const listeyiYukle = async () => {
  listeYukleniyor.value = true
  try {
    gorevListesi.value = liste(await calismaAPI.gorevler(listeyiParametreleri()))
  } catch (err) {
    toastBildirim.hata(hataMesaji(err))
  } finally {
    listeYukleniyor.value = false
  }
}

const listeFiltreTemizle = () => {
  listeFiltre.value = bosListeFiltre()
  listeyiYukle()
}

const hizliDurumDegistir = async (gorev, yeniDurum) => {
  if (!gorev || !yeniDurum || yeniDurum === gorev.durum) return
  try {
    await calismaAPI.durumDegistir(gorev.id, yeniDurum)
    toastBildirim.basarili(t('calisma.durumGuncellendi'))
    await listeyiYukle()
  } catch (err) {
    toastBildirim.hata(hataMesaji(err))
  }
}

// --- Kanban ---------------------------------------------------------------
const bosKolonlar = () => Object.fromEntries(KANBAN_KOLONLARI.map((k) => [k, []]))
const kanbanFiltre = ref({ q: '', departmanId: null, sorumluKullaniciId: null, oncelik: null, benim: false })
const kanbanKolonlar = ref(bosKolonlar())
const kanbanToplam = ref(null)
const kanbanYukleniyor = ref(false)
const kanbanYuklendi = ref(false)

const kanbanYukle = async () => {
  kanbanYukleniyor.value = true
  try {
    const f = kanbanFiltre.value
    const p = {}
    if (String(f.q || '').trim()) p.q = String(f.q).trim()
    if (f.departmanId != null) p.departmanId = f.departmanId
    if (f.sorumluKullaniciId != null) p.sorumluKullaniciId = f.sorumluKullaniciId
    if (f.oncelik) p.oncelik = f.oncelik
    if (f.benim) p.benim = true
    const d = veri(await calismaAPI.kanban(p)) || {}
    const kolonlar = d.kolonlar || {}
    kanbanKolonlar.value = Object.fromEntries(
      KANBAN_KOLONLARI.map((k) => [k, Array.isArray(kolonlar[k]) ? kolonlar[k] : []])
    )
    kanbanToplam.value = d.toplam != null ? sayi(d.toplam) : null
    kanbanYuklendi.value = true
  } catch (err) {
    toastBildirim.hata(hataMesaji(err))
  } finally {
    kanbanYukleniyor.value = false
  }
}

const kanbanDurumDegistir = async (id, hedefDurum) => {
  const tumu = KANBAN_KOLONLARI.flatMap((k) => kanbanKolonlar.value[k] || [])
  const gorev = tumu.find((g) => String(g.id) === String(id))
  if (!gorev || gorev.durum === hedefDurum) return
  try {
    await calismaAPI.durumDegistir(id, hedefDurum)
    toastBildirim.basarili(t('calisma.durumGuncellendi'))
    await kanbanYukle()
  } catch (err) {
    toastBildirim.hata(hataMesaji(err))
  }
}

// --- Takvim ---------------------------------------------------------------
const takvimAy = ref(bugunIso().slice(0, 7))
const takvimGorevler = ref([])
const takvimSeciliGun = ref(null)
const takvimYukleniyor = ref(false)

const takvimGridAraligi = (ay) => {
  const ilk = ayristirIso(`${ay}-01`) || new Date()
  const haftaGunu = (ilk.getDay() + 6) % 7
  const basDate = new Date(ilk)
  basDate.setDate(ilk.getDate() - haftaGunu)
  const bitDate = new Date(basDate)
  bitDate.setDate(basDate.getDate() + 41)
  return [isoGun(basDate), isoGun(bitDate)]
}

const takvimYukle = async () => {
  takvimYukleniyor.value = true
  try {
    const [baslangic, bitis] = takvimGridAraligi(takvimAy.value)
    takvimGorevler.value = liste(await calismaAPI.takvim({ baslangic, bitis }))
  } catch (err) {
    toastBildirim.hata(hataMesaji(err))
  } finally {
    takvimYukleniyor.value = false
  }
}

const takvimAyDegistir = (yeniAy) => {
  if (!yeniAy) return
  takvimAy.value = yeniAy
  takvimSeciliGun.value = null
  takvimYukle()
}

const takvimGunSec = (gun) => {
  takvimSeciliGun.value = gun
}

// --- Gantt ----------------------------------------------------------------
const ganttBaslangic = ref(gunEkle(bugunIso(), -7))
const ganttBitis = ref(gunEkle(bugunIso(), 30))
const ganttGorevler = ref([])
const ganttYukleniyor = ref(false)
const ganttYuklendi = ref(false)

const ganttYukle = async () => {
  if (!ganttBaslangic.value || !ganttBitis.value) return
  if (ganttBaslangic.value > ganttBitis.value) {
    toastBildirim.uyari(t('calisma.tarihHatasi'))
    return
  }
  ganttYukleniyor.value = true
  try {
    const ham = liste(
      await calismaAPI.gantt({ baslangic: ganttBaslangic.value, bitis: ganttBitis.value })
    )
    // Gantt listesi gorev ozetlerini dondurur; bagimlilik oklari icin ilk
    // MAKS_GANTT_BAGIMLILIK gorevin detayi (bagimliliklar alani) zenginlestirilir.
    const MAKS_GANTT_BAGIMLILIK = 30
    const zenginlenecek = ham.slice(0, MAKS_GANTT_BAGIMLILIK)
    const detaylar = await Promise.allSettled(zenginlenecek.map((g) => calismaAPI.gorev(g.id)))
    const detayMap = new Map()
    detaylar.forEach((sonuc, indeks) => {
      if (sonuc.status !== 'fulfilled') return
      const detay = veri(sonuc.value)
      if (detay) detayMap.set(String(detay.id ?? zenginlenecek[indeks].id), detay)
    })
    ganttGorevler.value = ham.map((g) => {
      const detay = detayMap.get(String(g.id))
      return Array.isArray(detay?.bagimliliklar) ? { ...g, bagimliliklar: detay.bagimliliklar } : g
    })
    ganttYuklendi.value = true
  } catch (err) {
    toastBildirim.hata(hataMesaji(err))
  } finally {
    ganttYukleniyor.value = false
  }
}

// --- Is yuku --------------------------------------------------------------
const isYuku = ref(null)
const isYukuYukleniyor = ref(false)
const isYukuHata = ref('')

const isYukuYukle = async () => {
  isYukuYukleniyor.value = true
  isYukuHata.value = ''
  try {
    const d = veri(await calismaAPI.isYuku()) || {}
    isYuku.value = {
      satirlar: Array.isArray(d.satirlar) ? d.satirlar : [],
      toplamAcik: sayi(d.toplamAcik),
      toplamAgirlik: sayi(d.toplamAgirlik)
    }
  } catch (err) {
    isYukuHata.value = hataMesaji(err)
  } finally {
    isYukuYukleniyor.value = false
  }
}

const maxYuk = computed(() => {
  const satirlar = isYuku.value?.satirlar || []
  return satirlar.reduce((m, s) => Math.max(m, sayi(s.agirlikliYuk)), 0)
})
const ortalamaYuk = computed(() => {
  const satirlar = isYuku.value?.satirlar || []
  if (!satirlar.length) return 0
  return satirlar.reduce((acc, s) => acc + sayi(s.agirlikliYuk), 0) / satirlar.length
})
const yukOrani = (s) => (maxYuk.value > 0 ? Math.round((sayi(s.agirlikliYuk) / maxYuk.value) * 100) : 0)
const yuksekYuk = (s) => sayi(s.agirlikliYuk) > 0 && sayi(s.agirlikliYuk) >= ortalamaYuk.value * 1.25

// --- Performans -----------------------------------------------------------
const perfBaslangic = ref(`${bugunIso().slice(0, 8)}01`)
const perfBitis = ref(bugunIso())
const perfDepartmanId = ref(null)
const performans = ref(null)
const performansYukleniyor = ref(false)

const performansYukle = async () => {
  if (!perfBaslangic.value || !perfBitis.value) return
  if (perfBaslangic.value > perfBitis.value) {
    toastBildirim.uyari(t('calisma.tarihHatasi'))
    return
  }
  performansYukleniyor.value = true
  try {
    const p = { baslangic: perfBaslangic.value, bitis: perfBitis.value }
    if (perfDepartmanId.value != null) p.departmanId = perfDepartmanId.value
    const d = veri(await calismaAPI.performans(p)) || {}
    performans.value = { ...d, satirlar: Array.isArray(d.satirlar) ? d.satirlar : [] }
  } catch (err) {
    toastBildirim.hata(hataMesaji(err))
  } finally {
    performansYukleniyor.value = false
  }
}

// --- Onaylar --------------------------------------------------------------
const onayListesi = ref([])
const onayYukleniyor = ref(false)
const onayKararGorunur = ref(false)
const onayKararTuru = ref('onayla')
const onayKararGorev = ref(null)
const onayKararGerekce = ref('')
const onayKararHata = ref('')
const onayKararKaydediliyor = ref(false)

const onaylariYukle = async () => {
  onayYukleniyor.value = true
  try {
    onayListesi.value = liste(await calismaAPI.onaylar())
  } catch (err) {
    toastBildirim.hata(hataMesaji(err))
  } finally {
    onayYukleniyor.value = false
  }
}

const onayKararAc = (gorev, tur) => {
  onayKararGorev.value = gorev
  onayKararTuru.value = tur
  onayKararGerekce.value = ''
  onayKararHata.value = ''
  onayKararGorunur.value = true
}

const onayKararUygula = async () => {
  if (!onayKararGorev.value || onayKararKaydediliyor.value) return
  const gerekce = String(onayKararGerekce.value || '').trim()
  if (onayKararTuru.value === 'reddet' && !gerekce) {
    onayKararHata.value = t('calisma.gerekceZorunlu')
    return
  }
  onayKararKaydediliyor.value = true
  onayKararHata.value = ''
  try {
    if (onayKararTuru.value === 'reddet') {
      await calismaAPI.reddet(onayKararGorev.value.id, gerekce)
      toastBildirim.basarili(t('calisma.reddedildi'))
    } else {
      await calismaAPI.onayla(onayKararGorev.value.id, gerekce)
      toastBildirim.basarili(t('calisma.onaylandi'))
    }
    onayKararGorunur.value = false
    await onaylariYukle()
    await ozetYukle()
  } catch (err) {
    toastBildirim.hata(hataMesaji(err))
  } finally {
    onayKararKaydediliyor.value = false
  }
}

// --- Departmanlar ---------------------------------------------------------
const departmanYukleniyor = ref(false)
const departmanDialogGorunur = ref(false)
const departmanKayit = ref(null)
const departmanForm = ref({ ad: '', kod: '', aciklama: '', renk: '', aktif: true, yoneticiKullaniciId: null })
const departmanFormHata = ref('')
const departmanKaydediliyor = ref(false)

const departmanlariYukle = async () => {
  departmanYukleniyor.value = true
  try {
    departmanlar.value = liste(await calismaAPI.departmanlar())
  } catch (err) {
    toastBildirim.hata(hataMesaji(err))
  } finally {
    departmanYukleniyor.value = false
  }
}

const varsayilanRenk = () => {
  try {
    if (typeof window === 'undefined' || typeof window.getComputedStyle !== 'function') return ''
    const deger = window.getComputedStyle(document.documentElement).getPropertyValue('--accent')
    return String(deger || '').trim()
  } catch {
    return ''
  }
}

const departmanDialogAc = (departman = null) => {
  departmanKayit.value = departman
  departmanFormHata.value = ''
  if (departman) {
    departmanForm.value = {
      ad: departman.ad || '',
      kod: departman.kod || '',
      aciklama: departman.aciklama || '',
      renk: departman.renk || varsayilanRenk(),
      aktif: departman.aktif !== false,
      yoneticiKullaniciId: departman.yoneticiKullaniciId ?? null
    }
  } else {
    departmanForm.value = {
      ad: '',
      kod: '',
      aciklama: '',
      renk: varsayilanRenk(),
      aktif: true,
      yoneticiKullaniciId: null
    }
  }
  departmanDialogGorunur.value = true
}

const departmanKaydet = async () => {
  if (departmanKaydediliyor.value) return
  const f = departmanForm.value
  if (!String(f.ad || '').trim() || !String(f.kod || '').trim()) {
    departmanFormHata.value = t('calisma.deptZorunlu')
    return
  }
  departmanKaydediliyor.value = true
  departmanFormHata.value = ''
  try {
    const govde = {
      ad: String(f.ad).trim(),
      kod: String(f.kod).trim(),
      aciklama: String(f.aciklama || '').trim(),
      renk: f.renk || null,
      aktif: f.aktif === true,
      yoneticiKullaniciId: f.yoneticiKullaniciId ?? ''
    }
    if (departmanKayit.value?.id != null) {
      await calismaAPI.departmanGuncelle(departmanKayit.value.id, { ...govde, id: departmanKayit.value.id })
      toastBildirim.basarili(t('calisma.deptGuncellendi'))
    } else {
      await calismaAPI.departmanOlustur(govde)
      toastBildirim.basarili(t('calisma.deptEklendi'))
    }
    departmanDialogGorunur.value = false
    await departmanlariYukle()
  } catch (err) {
    departmanFormHata.value = hataMesaji(err)
    toastBildirim.hata(hataMesaji(err))
  } finally {
    departmanKaydediliyor.value = false
  }
}

const departmanDurumDegistir = async (departman) => {
  try {
    await calismaAPI.departmanGuncelle(departman.id, {
      id: departman.id,
      ad: departman.ad,
      kod: departman.kod,
      aciklama: departman.aciklama || '',
      renk: departman.renk || null,
      aktif: !(departman.aktif !== false),
      yoneticiKullaniciId: departman.yoneticiKullaniciId ?? ''
    })
    toastBildirim.basarili(t('calisma.deptGuncellendi'))
    await departmanlariYukle()
  } catch (err) {
    toastBildirim.hata(hataMesaji(err))
  }
}

const departmanSilAc = (departman) => {
  confirm.require({
    message: t('calisma.deptSilOnay'),
    header: t('calisma.deptSil'),
    icon: 'pi pi-exclamation-triangle',
    rejectProps: { label: t('common.vazgec'), severity: 'secondary', outlined: true, size: 'small' },
    acceptProps: { label: t('common.evetSil'), severity: 'danger', size: 'small' },
    accept: async () => {
      try {
        await calismaAPI.departmanSil(departman.id)
        toastBildirim.basarili(t('calisma.deptSilindi'))
        await departmanlariYukle()
      } catch (err) {
        toastBildirim.hata(hataMesaji(err))
      }
    }
  })
}

// --- Gorev dialog & detay -------------------------------------------------
const gorevDialogGorunur = ref(false)
const gorevDialogKayit = ref(null)
const gorevKaydediliyor = ref(false)
const gorevVarsayilanTarih = ref('')
const gorevVarsayilanSorumlu = ref(null)

const detayGorunur = ref(false)
const seciliGorevId = ref(null)
const detayYenileAnahtar = ref(0)

const gorevDialogAc = (gorev = null, tarihDegeri = '') => {
  gorevDialogKayit.value = gorev
  gorevVarsayilanTarih.value = tarihDegeri || ''
  gorevVarsayilanSorumlu.value = gorev ? null : ben.value?.id ?? null
  gorevDialogGorunur.value = true
}

const gorevDialogAcTarih = (tarihDegeri) => {
  gorevDialogAc(null, tarihDegeri)
}

const gorevKaydet = async (payload) => {
  if (gorevKaydediliyor.value) return
  gorevKaydediliyor.value = true
  try {
    const duzenleme = gorevDialogKayit.value?.id != null
    if (duzenleme) {
      const govde = {
        baslik: payload.baslik,
        aciklama: payload.aciklama,
        oncelik: payload.oncelik,
        departmanId: payload.departmanId,
        baslangicTarihi: payload.baslangicTarihi,
        sonTeslimTarihi: payload.sonTeslimTarihi,
        gorunurluk: payload.gorunurluk,
        onayGerekli: payload.onayGerekli,
        tekrarTip: payload.tekrarTip,
        tekrarAralik: payload.tekrarAralik,
        tekrarHaftaGunleri: payload.tekrarHaftaGunleri,
        tekrarBitisTarihi: payload.tekrarBitisTarihi
      }
      await calismaAPI.gorevGuncelle(gorevDialogKayit.value.id, govde)
      toastBildirim.basarili(t('calisma.gorevGuncellendi'))
      detayYenileAnahtar.value += 1
    } else {
      const govde = {
        baslik: payload.baslik,
        aciklama: payload.aciklama,
        departmanId: payload.departmanId,
        projeId: null,
        sorumluKullaniciId: payload.sorumluKullaniciId,
        atananKullaniciIdleri: payload.atananKullaniciIdleri,
        oncelik: payload.oncelik,
        baslangicTarihi: payload.baslangicTarihi,
        sonTeslimTarihi: payload.sonTeslimTarihi,
        onayGerekli: payload.onayGerekli,
        gorunurluk: payload.gorunurluk,
        kaynakTur: null,
        kaynakId: null,
        tekrarTip: payload.tekrarTip,
        tekrarAralik: payload.tekrarAralik,
        tekrarHaftaGunleri: payload.tekrarHaftaGunleri,
        tekrarBitisTarihi: payload.tekrarBitisTarihi,
        kontrolMaddeleri: payload.kontrolMaddeleri
      }
      if (payload.toplu) {
        await calismaAPI.topluGorevOlustur({ ...govde, altGorevler: payload.altGorevler })
        toastBildirim.basarili(t('calisma.topluGorevOlusturuldu'))
      } else {
        await calismaAPI.gorevOlustur(govde)
        toastBildirim.basarili(t('calisma.gorevOlusturuldu'))
      }
    }
    gorevDialogGorunur.value = false
    await yukleAktifSekme()
  } catch (err) {
    toastBildirim.hata(hataMesaji(err))
  } finally {
    gorevKaydediliyor.value = false
  }
}

const detayAc = (id) => {
  if (id == null) return
  seciliGorevId.value = id
  detayGorunur.value = true
}

const detayDuzenle = (gorev) => {
  if (!gorev) return
  gorevDialogAc(gorev)
}

const detayDegisti = () => {
  if (aktifSekme.value === 'ozet') ozetYukle()
  else if (aktifSekme.value === 'liste') listeyiYukle()
  else if (aktifSekme.value === 'kanban') kanbanYukle()
  else if (aktifSekme.value === 'takvim') takvimYukle()
  else if (aktifSekme.value === 'gantt') ganttYukle()
  else if (aktifSekme.value === 'isYuku') isYukuYukle()
  else if (aktifSekme.value === 'performans') performansYukle()
  else if (aktifSekme.value === 'onaylar') onaylariYukle()
  else if (aktifSekme.value === 'departmanlar') departmanlariYukle()
}

const detaySilindi = () => {
  detayGorunur.value = false
  detayDegisti()
}

// --- Sekme / yasam dongusu -----------------------------------------------
const yukleAktifSekme = async () => {
  if (aktifSekme.value === 'ozet') await ozetYukle()
  else if (aktifSekme.value === 'liste') await listeyiYukle()
  else if (aktifSekme.value === 'kanban') await kanbanYukle()
  else if (aktifSekme.value === 'takvim') await takvimYukle()
  else if (aktifSekme.value === 'gantt') await ganttYukle()
  else if (aktifSekme.value === 'isYuku') await isYukuYukle()
  else if (aktifSekme.value === 'performans') await performansYukle()
  else if (aktifSekme.value === 'onaylar') await onaylariYukle()
  else if (aktifSekme.value === 'departmanlar') await departmanlariYukle()
}

const sekmeSec = (id) => {
  if (!id || aktifSekme.value === id) return
  aktifSekme.value = id
  yukleAktifSekme()
}

const sekmeKaydir = (yon) => {
  const listeS = sekmeler.value
  const index = listeS.findIndex((s) => s.id === aktifSekme.value)
  if (index < 0) return
  const yeni = listeS[(index + yon + listeS.length) % listeS.length]
  if (!yeni) return
  sekmeSec(yeni.id)
  nextTick(() => {
    try {
      document.getElementById(`cl-tab-${yeni.id}`)?.focus?.()
    } catch {
      /* yoksay */
    }
  })
}

const temelYukle = async () => {
  genelYukleniyor.value = true
  try {
    const [b, k, d] = await Promise.allSettled([
      calismaAPI.ben(),
      calismaAPI.kullanicilar(),
      calismaAPI.departmanlar()
    ])
    if (b.status === 'fulfilled') ben.value = veri(b.value) || null
    if (k.status === 'fulfilled') kullanicilar.value = liste(k.value)
    if (d.status === 'fulfilled') departmanlar.value = liste(d.value)
  } finally {
    genelYukleniyor.value = false
  }
}

const tumunuYenile = async () => {
  await temelYukle()
  await yukleAktifSekme()
}

onMounted(async () => {
  await temelYukle()
  await yukleAktifSekme()
  const gorevParam = globalProps?.$route?.query?.gorev
  if (gorevParam != null && gorevParam !== '') {
    const id = Array.isArray(gorevParam) ? gorevParam[0] : gorevParam
    detayAc(id)
  }
})

</script>

<style scoped>
.cl-sayfa {
  display: flex;
  flex-direction: column;
  gap: var(--space-6);
  min-width: 0;
  max-width: 100%;
  padding: 0;
}

.cl-sekmeler {
  display: flex;
  align-items: stretch;
  gap: var(--space-1);
  border-bottom: 1px solid var(--border);
  overflow-x: auto;
  scrollbar-width: thin;
  -webkit-overflow-scrolling: touch;
  min-width: 0;
}

.cl-sekme {
  appearance: none;
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  min-height: var(--dokunma-hedef);
  padding: var(--space-2) var(--space-4);
  border: 0;
  border-bottom: 2px solid transparent;
  background: transparent;
  color: var(--text-secondary);
  font-family: inherit;
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  white-space: nowrap;
  cursor: pointer;
  transition: color var(--dur-fast) var(--ease-out),
    border-color var(--dur-fast) var(--ease-out);
}

.cl-sekme:hover {
  color: var(--text-primary);
}

.cl-sekme--aktif {
  color: var(--accent-text);
  border-bottom-color: var(--accent);
}

.cl-sekme:focus-visible {
  outline: none;
  box-shadow: var(--focus-ring);
  border-radius: var(--radius-sm);
}

.cl-panel,
.cl-icerik {
  display: flex;
  flex-direction: column;
  gap: var(--space-6);
  min-width: 0;
}

.cl-icerik {
  gap: var(--space-5);
}

.cl-hata-serit {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-4);
  padding: var(--space-4) var(--space-5);
  background: var(--danger-soft);
  border: 1px solid var(--danger-border);
  border-radius: var(--radius-md);
  color: var(--danger-text);
  font-size: var(--font-md);
}

.cl-iskelet {
  padding: var(--space-4) 0;
}

.cl-kpi-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(170px, 1fr));
  gap: var(--space-4);
  min-width: 0;
}

.cl-iki-kolon {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-5);
  min-width: 0;
}

.cl-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
  padding: var(--space-5);
  background: var(--bg-secondary);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  min-width: 0;
}

.cl-kart-baslik {
  margin: 0;
  color: var(--text-primary);
  font-size: var(--font-lg);
  font-weight: var(--weight-semibold);
}

.cl-dagilim {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  margin: 0;
  padding: 0;
  list-style: none;
}

.cl-dagilim-satir {
  display: grid;
  grid-template-columns: 90px minmax(0, 1fr) 40px;
  align-items: center;
  gap: var(--space-3);
  font-size: var(--font-sm);
}

.cl-dagilim-etiket {
  color: var(--text-secondary);
}

.cl-dagilim-bar {
  height: 8px;
  border-radius: var(--radius-pill);
  background: var(--bg-muted);
  overflow: hidden;
}

.cl-dagilim-dolgu {
  display: block;
  height: 100%;
  border-radius: var(--radius-pill);
  background: var(--accent);
  transition: width var(--dur-base) var(--ease-out);
}

.cl-dagilim-sayi {
  color: var(--text-primary);
  font-weight: var(--weight-semibold);
  text-align: right;
  font-variant-numeric: tabular-nums;
}

.cl-bos {
  margin: 0;
  color: var(--text-muted);
  font-size: var(--font-sm);
}

.cl-hizli-liste {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  margin: 0;
  padding: 0;
  list-style: none;
}

.cl-hizli-oge {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  width: 100%;
  min-height: var(--dokunma-hedef);
  padding: var(--space-2) var(--space-4);
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  color: var(--text-primary);
  font-size: var(--font-md);
  text-align: left;
  cursor: pointer;
}

.cl-hizli-oge:hover,
.cl-hizli-oge:focus-visible {
  border-color: var(--accent-border);
  outline: none;
}

.cl-hizli-ad {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.cl-hizli-tarih {
  color: var(--text-muted);
  font-size: var(--font-xs);
  white-space: nowrap;
}

.cl-etiket {
  display: inline-flex;
  align-items: center;
  padding: 2px var(--space-4);
  border-radius: var(--radius-pill);
  border: 1px solid var(--border);
  background: var(--bg-muted);
  color: var(--text-secondary);
  font-size: var(--font-2xs);
  font-weight: var(--weight-semibold);
  white-space: nowrap;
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

.cg-oncelik--acil {
  background: var(--danger-soft);
  border-color: var(--danger-border);
  color: var(--danger-text);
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

.cd-gecikti {
  background: var(--danger-soft);
  border-color: var(--danger-border);
  color: var(--danger-text);
}

.cl-filtre-bar {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  gap: var(--space-4);
  padding: var(--space-5);
  background: var(--bg-secondary);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
}

.cl-filtre-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  min-width: 150px;
}

.cl-filtre-alan--genis {
  flex: 1 1 220px;
}

.cl-filtre-alan label,
.cl-filtre-alan .cl-filtre-etiket,
.cl-etiket-metin {
  color: var(--text-secondary);
  font-size: var(--font-sm);
  font-weight: var(--weight-semibold);
}

.cl-filtre-onaylar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-4);
  min-height: var(--dokunma-hedef);
}

.cl-onay {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  min-height: var(--dokunma-hedef);
  color: var(--text-primary);
  font-size: var(--font-sm);
  cursor: pointer;
}

.cl-filtre-butonlar {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-3);
  align-items: center;
}

.cl-girdi {
  min-height: var(--dokunma-hedef);
  padding: var(--space-3) var(--space-5);
  background: var(--bg-card);
  color: var(--text-primary);
  border: 1px solid var(--border-strong);
  border-radius: var(--radius-md);
  font-size: var(--font-md);
  font-family: inherit;
}

.cl-girdi:focus-visible {
  outline: none;
  box-shadow: var(--focus-ring);
  border-color: var(--accent);
}

.cl-sonuc-sayisi {
  margin: 0;
  color: var(--text-muted);
  font-size: var(--font-sm);
}

.cl-tablo-kapsam {
  width: 100%;
  overflow-x: auto;
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-secondary);
}

.cl-tablo {
  width: 100%;
  border-collapse: collapse;
  min-width: 760px;
  font-size: var(--font-md);
}

.cl-tablo th {
  padding: var(--space-4) var(--space-5);
  background: var(--bg-muted);
  border-bottom: 1px solid var(--border);
  color: var(--text-secondary);
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  text-align: left;
  white-space: nowrap;
}

.cl-tablo td {
  padding: var(--space-4) var(--space-5);
  border-bottom: 1px solid var(--border);
  color: var(--text-primary);
  vertical-align: middle;
}

.cl-tablo tbody tr:last-child td {
  border-bottom: none;
}

.cl-tablo-satir {
  cursor: pointer;
}

.cl-tablo-satir:hover td {
  background: var(--surface-row-hover);
}

.cl-sayi {
  text-align: right;
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}

.cl-baslik-link {
  padding: 0;
  background: none;
  border: none;
  color: var(--text-primary);
  font-family: inherit;
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  text-align: left;
  cursor: pointer;
  overflow-wrap: anywhere;
}

.cl-baslik-link:hover {
  color: var(--accent-text);
}

.cl-baslik-link:focus-visible {
  outline: none;
  box-shadow: var(--focus-ring);
  border-radius: var(--radius-sm);
}

.cl-durum-sec {
  min-width: 150px;
}

.cl-gecikme-not {
  display: block;
  color: var(--danger-text);
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
}

.cl-il-bar {
  display: inline-flex;
  width: 70px;
  height: 6px;
  margin-right: var(--space-2);
  border-radius: var(--radius-pill);
  background: var(--bg-muted);
  overflow: hidden;
  vertical-align: middle;
}

.cl-il-dolgu {
  display: block;
  height: 100%;
  background: var(--accent);
}

.cl-il-sayi {
  font-size: var(--font-xs);
}

.cl-panel-aciklama {
  margin: 0;
  color: var(--text-secondary);
  font-size: var(--font-md);
  line-height: 1.5;
}

.cl-bolum-ust {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-4);
}

.cl-yuk-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(280px, 1fr));
  gap: var(--space-5);
}

.cl-yuk-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
  padding: var(--space-5);
  background: var(--bg-secondary);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
}

.cl-yuk-kart--yuksek {
  border-color: var(--danger-border);
  box-shadow: inset 3px 0 0 var(--danger);
}

.cl-yuk-ust {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
}

.cl-yuk-ad {
  color: var(--text-primary);
  font-size: var(--font-lg);
  font-weight: var(--weight-semibold);
  overflow-wrap: anywhere;
}

.cl-yuk-bar {
  height: 10px;
  border-radius: var(--radius-pill);
  background: var(--bg-muted);
  overflow: hidden;
}

.cl-yuk-dolgu {
  display: block;
  height: 100%;
  border-radius: var(--radius-pill);
  background: var(--accent);
  transition: width var(--dur-base) var(--ease-out);
}

.cl-yuk-kart--yuksek .cl-yuk-dolgu {
  background: var(--danger);
}

.cl-yuk-metrikler {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-3);
  margin: 0;
}

.cl-yuk-metrikler div {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.cl-yuk-metrikler dt {
  color: var(--text-muted);
  font-size: var(--font-xs);
}

.cl-yuk-metrikler dd {
  margin: 0;
  color: var(--text-primary);
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  font-variant-numeric: tabular-nums;
}

.cl-islem-butonlar {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-3);
}

.cl-dept-ad {
  display: inline-flex;
  align-items: center;
  gap: var(--space-3);
  font-weight: var(--weight-semibold);
}

.cl-renk-nokta {
  width: 12px;
  height: 12px;
  border-radius: var(--radius-pill);
  border: 1px solid var(--border);
  flex-shrink: 0;
}

.cl-dialog-aciklama {
  margin: 0 0 var(--space-5);
  color: var(--text-secondary);
  font-size: var(--font-md);
  line-height: 1.5;
}

.cl-dialog-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  margin-bottom: var(--space-5);
}

.cl-dialog-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-5);
}

.cl-dept-form {
  display: flex;
  flex-direction: column;
}

.cl-dept-aktif {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-4);
  min-height: var(--dokunma-hedef);
}

.cl-renk-secici {
  width: 100%;
  min-height: var(--dokunma-hedef);
  padding: var(--space-2);
  background: var(--bg-card);
  border: 1px solid var(--border-strong);
  border-radius: var(--radius-md);
  cursor: pointer;
}

.cl-hata-metin {
  margin: 0;
  color: var(--danger-text);
  font-size: var(--font-sm);
}

@media (max-width: 900px) {
  .cl-iki-kolon {
    grid-template-columns: minmax(0, 1fr);
  }
}

@media (max-width: 575px) {
  .cl-filtre-alan {
    min-width: 100%;
  }

  .cl-dialog-grid {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
