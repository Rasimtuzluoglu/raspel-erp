import { ref } from 'vue'
import { posVardiyaAPI } from '../api/index.js'
import { unwrap, unwrapList } from '../api/utils/unwrap.js'

/**
 * Kasiyer vardiyasi (acik vardiya + gecmis) durum yonetimi.
 *
 * Tum fonksiyonlar kasaId parametresi alir; kasa secimi view'dadir (HizliSatis
 * secili kasa tercihini, Kasa ekrani kart secimini aktarir). Boylece composable
 * tercih deposuna bagimli olmadan test edilebilir.
 *
 * Hatalar yutulur ve bos durum doner: vardiya bilgisi alinamazsa POS satisi
 * engellenmez (cevrimdisi kuyruk akisi bozulmaz), yalnizca gosterge kapali kalir.
 */
export function usePosVardiya() {
  const aktif = ref(null)
  const gecmis = ref([])
  const yukleniyor = ref(false)
  const gecmisYukleniyor = ref(false)
  const islemde = ref(false)

  const aktifYukle = async (kasaId) => {
    if (kasaId === null || kasaId === undefined || kasaId === '') {
      aktif.value = null
      return null
    }
    yukleniyor.value = true
    try {
      const r = await posVardiyaAPI.aktif(kasaId)
      const veri = unwrap(r, null)
      aktif.value = Array.isArray(veri) ? veri[0] || null : veri && veri.id ? veri : null
      return aktif.value
    } catch {
      aktif.value = null
      return null
    } finally {
      yukleniyor.value = false
    }
  }

  const gecmisYukle = async (kasaId, adet = 10) => {
    if (kasaId === null || kasaId === undefined || kasaId === '') {
      gecmis.value = []
      return []
    }
    gecmisYukleniyor.value = true
    try {
      const r = await posVardiyaAPI.listele({ kasaId })
      gecmis.value = unwrapList(r).slice(0, adet)
      return gecmis.value
    } catch {
      gecmis.value = []
      return []
    } finally {
      gecmisYukleniyor.value = false
    }
  }

  const ac = async (payload) => {
    islemde.value = true
    try {
      const r = await posVardiyaAPI.ac(payload)
      const veri = unwrap(r, null)
      if (veri && veri.id) aktif.value = veri
      return veri
    } finally {
      islemde.value = false
    }
  }

  const kapat = async (id, payload) => {
    islemde.value = true
    try {
      const r = await posVardiyaAPI.kapat(id, payload)
      const veri = unwrap(r, null)
      aktif.value = null
      return veri
    } finally {
      islemde.value = false
    }
  }

  const nakitHareket = async (id, payload) => {
    islemde.value = true
    try {
      const r = await posVardiyaAPI.nakitHareket(id, payload)
      return unwrap(r, null)
    } finally {
      islemde.value = false
    }
  }

  const xRaporu = async (id) => unwrap(await posVardiyaAPI.xRaporu(id), null)
  const zRaporu = async (id) => unwrap(await posVardiyaAPI.zRaporu(id), null)

  return {
    aktif,
    gecmis,
    yukleniyor,
    gecmisYukleniyor,
    islemde,
    aktifYukle,
    gecmisYukle,
    ac,
    kapat,
    nakitHareket,
    xRaporu,
    zRaporu
  }
}
