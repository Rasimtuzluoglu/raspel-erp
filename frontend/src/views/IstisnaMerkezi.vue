<template>
  <div class="ist-sayfa">
    <IstisnaDetayi
      v-if="vakaId"
      :vaka-id="vakaId"
      @geri="vakalaraDon"
    />

    <template v-else>
      <PageHeader
        :title="t('istisna.title')"
        :subtitle="t('istisna.subtitle')"
        icon="pi pi-exclamation-triangle"
      >
        <template #actions>
          <Button
            v-if="canWrite"
            :label="t('istisna.manuel')"
            icon="pi pi-plus"
            size="small"
            data-test="istisna-manuel-ac"
            @click="manuelAc"
          />
          <Button
            v-if="canAdmin"
            :label="t('istisna.tara')"
            icon="pi pi-search"
            size="small"
            outlined
            :loading="taraniyor"
            data-test="istisna-tara"
            @click="tara"
          />
          <Button
            :label="t('istisna.yenile')"
            icon="pi pi-refresh"
            size="small"
            text
            :loading="yenileniyor"
            data-test="istisna-yenile"
            @click="yenile"
          />
        </template>
      </PageHeader>

      <div
        class="ist-sekmeler"
        role="tablist"
        :aria-label="t('istisna.tabsAria')"
      >
        <button
          v-for="sekme in gorunenSekmeler"
          :id="`istisna-tab-${sekme.id}`"
          :key="sekme.id"
          type="button"
          role="tab"
          class="ist-sekme"
          :class="{ 'ist-sekme--aktif': aktifSekme === sekme.id }"
          :aria-selected="aktifSekme === sekme.id ? 'true' : 'false'"
          :aria-controls="`istisna-panel-${sekme.id}`"
          :tabindex="aktifSekme === sekme.id ? 0 : -1"
          :data-test="`istisna-tab-${sekme.id}`"
          @click="sekmeSec(sekme.id)"
          @keydown.right.prevent="sekmeKaydir(1)"
          @keydown.left.prevent="sekmeKaydir(-1)"
        >
          <i
            :class="sekme.icon"
            aria-hidden="true"
          />
          <span>{{ sekme.label }}</span>
        </button>
      </div>

      <section
        :id="`istisna-panel-${aktifSekme}`"
        class="ist-panel"
        role="tabpanel"
        :aria-labelledby="`istisna-tab-${aktifSekme}`"
      >
        <IstisnaKuyrugu
          v-if="aktifSekme === 'vakalar'"
          ref="kuyrukRef"
          :kullanicilar="kullanicilar"
          :roller="roller"
          @vaka-ac="vakaAc"
        />
        <IstisnaKurallari
          v-else-if="aktifSekme === 'kurallar' && kurallarGorunur"
          ref="kurallarRef"
          :roller="roller"
          @erisim-yok="kuralErisimiYok"
        />
        <IstisnaEskalasyon
          v-else-if="aktifSekme === 'eskalasyon' && canAdmin"
          ref="eskalasyonRef"
          :kullanicilar="kullanicilar"
          :roller="roller"
        />
      </section>

      <ManuelIstisnaDialog
        v-model:visible="manuelDialog"
        :kullanicilar="kullanicilar"
        :roller="roller"
        @olusturuldu="manuelOlusturuldu"
      />
    </template>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRoute, useRouter } from 'vue-router'
import '../components/istisna/istisna.css'
import PageHeader from '../components/PageHeader.vue'
import IstisnaKuyrugu from '../components/istisna/IstisnaKuyrugu.vue'
import IstisnaDetayi from '../components/istisna/IstisnaDetayi.vue'
import IstisnaKurallari from '../components/istisna/IstisnaKurallari.vue'
import IstisnaEskalasyon from '../components/istisna/IstisnaEskalasyon.vue'
import ManuelIstisnaDialog from '../components/istisna/ManuelIstisnaDialog.vue'
import { istisnaAPI } from '../api/index.js'
import { useAuthStore } from '../stores/authStore.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { hataMesajiAl } from '../components/istisna/istisnaYardimci.js'

const props = defineProps({
  vakaId: { type: [String, Number], default: '' },
  initialTab: { type: String, default: '' }
})

const { t } = useI18n()
const authStore = useAuthStore()
const toast = useToastBildirim()

const canWrite = computed(() => authStore.hasPermission('ISTISNA_WRITE'))
const canAdmin = computed(() => authStore.isAdmin || authStore.hasPermission('ISTISNA_ADMIN'))

let route = null
let router = null
try {
  route = useRoute()
  router = useRouter()
} catch {
  /* router olmadan izole test */
}

const SEKME_IDLERI = ['vakalar', 'kurallar', 'eskalasyon']
const SEKME_IKONLARI = {
  vakalar: 'pi pi-list-check',
  kurallar: 'pi pi-sliders-h',
  eskalasyon: 'pi pi-sitemap'
}
const SEKME_ANAHTARLARI = {
  vakalar: 'vakalar',
  kurallar: 'kurallar',
  eskalasyon: 'eskalasyonSekmesi'
}

const aktifSekme = ref('vakalar')
const kurallarGorunur = ref(true)
const kullanicilar = ref([])
const roller = ref([])
const manuelDialog = ref(false)
const taraniyor = ref(false)
const yenileniyor = ref(false)
const kuyrukRef = ref(null)
const kurallarRef = ref(null)
const eskalasyonRef = ref(null)

const gorunenSekmeler = computed(() => {
  const liste = []
  for (const id of SEKME_IDLERI) {
    if (id === 'eskalasyon' && !canAdmin.value) continue
    if (id === 'kurallar' && !kurallarGorunur.value) continue
    liste.push({
      id,
      icon: SEKME_IKONLARI[id] || 'pi pi-circle',
      label: t(`istisna.tabs.${SEKME_ANAHTARLARI[id]}`)
    })
  }
  return liste
})

const gecerliSekme = (id) => {
  const deger = Array.isArray(id) ? id[0] : id
  if (!SEKME_IDLERI.includes(deger)) return null
  if (deger === 'eskalasyon' && !canAdmin.value) return null
  if (deger === 'kurallar' && !kurallarGorunur.value) return null
  return deger
}

const ilkSekmeBelirle = () => {
  const sorgu = route?.query?.sekme
  const aday =
    gecerliSekme(sorgu) || gecerliSekme(props.initialTab) || 'vakalar'
  aktifSekme.value = aday
}

const sorguyuGuncelle = (id) => {
  if (!router) return
  try {
    router.replace({ query: { ...(route?.query || {}), sekme: id } })
  } catch {
    /* yoksay */
  }
}

const sekmeSec = (id) => {
  const gecerli = gecerliSekme(id)
  if (!gecerli) return
  aktifSekme.value = gecerli
  sorguyuGuncelle(gecerli)
}

const sekmeKaydir = (yon) => {
  const idler = gorunenSekmeler.value.map((s) => s.id)
  if (!idler.length) return
  const indeks = idler.indexOf(aktifSekme.value)
  const yeni = (indeks + yon + idler.length) % idler.length
  sekmeSec(idler[yeni])
}

const kuralErisimiYok = () => {
  kurallarGorunur.value = false
  if (aktifSekme.value === 'kurallar') {
    aktifSekme.value = 'vakalar'
    sorguyuGuncelle('vakalar')
  }
}

const vakaAc = (vaka) => {
  if (vaka?.id == null || !router) return
  router.push({ name: 'IstisnaDetay', params: { id: vaka.id } })
}

const vakalaraDon = () => {
  if (!router) return
  router.push({ name: 'IstisnaMerkezi' })
}

const manuelAc = () => {
  manuelDialog.value = true
}

const manuelOlusturuldu = (detay) => {
  if (detay?.id != null && router) {
    router.push({ name: 'IstisnaDetay', params: { id: detay.id } })
    return
  }
  aktifSekme.value = 'vakalar'
  kuyrukRef.value?.yenile?.()
}

const tara = async () => {
  if (taraniyor.value) return
  taraniyor.value = true
  try {
    const res = await istisnaAPI.tara()
    const veri = res?.data || {}
    toast.basarili(
      t('istisna.taraSonuc', {
        tarananKural: veri.tarananKural ?? 0,
        tespitEdilenAday: veri.tespitEdilenAday ?? 0,
        acikVaka: veri.acikVaka ?? 0
      })
    )
    await kuyrukRef.value?.yenile?.()
  } catch (err) {
    toast.hata(hataMesajiAl(err, t))
  } finally {
    taraniyor.value = false
  }
}

const yenile = async () => {
  if (yenileniyor.value) return
  yenileniyor.value = true
  try {
    if (aktifSekme.value === 'vakalar') await kuyrukRef.value?.yenile?.()
    else if (aktifSekme.value === 'kurallar') await kurallarRef.value?.yenile?.()
    else if (aktifSekme.value === 'eskalasyon') await eskalasyonRef.value?.yenile?.()
  } finally {
    yenileniyor.value = false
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

onMounted(() => {
  ilkSekmeBelirle()
  secenekleriYukle()
})
</script>
