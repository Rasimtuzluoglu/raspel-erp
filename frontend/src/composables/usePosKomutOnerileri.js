import { computed, ref, watch } from 'vue'

/**
 * POS komut kutusu musteri onerileri — klavye ile gezinme ve secim durumu.
 *
 * Onceden `@musteri` onerileri yalnizca fareyle secilebiliyordu; Enter
 * dogrudan `globalBarkodEkle`'yi calistirip yalnizca arama yapiyordu.
 * Bu composable aktif oneri indeksini ve ARIA listbox durumunu yonetir:
 *   - ArrowDown / ArrowUp: aktif oneriyi dongusel gez
 *   - Enter: aktif oneri varsa sec, yoksa komutu uygula (eski davranis)
 *   - Escape: listeyi kapat
 * Arama sonucu (liste) degisince aktif indeks sifirlanir; boylece eski
 * sonuca ait indeks yeni listede yanlis satiri secmez.
 */
export function usePosKomutOnerileri({
  oneriler,
  sec,
  calistir,
  listeId = 'pos-komut-onerileri'
}) {
  const acik = ref(false)
  const aktifIndeks = ref(0)

  const liste = computed(() => {
    const v = oneriler?.value
    return Array.isArray(v) ? v : []
  })

  const gorunur = computed(() => acik.value && liste.value.length > 0)

  const aktifOneri = computed(() => {
    if (!gorunur.value) return null
    return liste.value[aktifIndeks.value] ?? null
  })

  const oneriDomId = (i) => `${listeId}-${i}`

  // Sonuc listesi degisince (veya aralik daralinca) aktif indeks gecersiz kalmasin.
  watch(liste, () => {
    aktifIndeks.value = 0
  })

  watch(acik, (yanit) => {
    if (!yanit) aktifIndeks.value = 0
  })

  const ac = () => {
    acik.value = true
    aktifIndeks.value = 0
  }

  const kapat = () => {
    acik.value = false
    aktifIndeks.value = 0
  }

  /** Dongusel gezinme: son oneriden sonra basa, ilkinden once sona doner. */
  const gezin = (yon) => {
    if (!gorunur.value) return
    const n = liste.value.length
    if (!n) return
    const adim = Number(yon) || 0
    aktifIndeks.value = (((Number(aktifIndeks.value) || 0) + adim) % n + n) % n
  }

  const hover = (i) => {
    if (!gorunur.value) return
    if (i >= 0 && i < liste.value.length) aktifIndeks.value = i
  }

  const secAktif = () => {
    if (!aktifOneri.value) return false
    sec?.(aktifOneri.value)
    return true
  }

  /** Enter: aktif oneri varsa sec, yoksa komutu calistir. */
  const enter = () => {
    if (secAktif()) return
    calistir?.()
  }

  return {
    acik,
    aktifIndeks,
    gorunur,
    aktifOneri,
    listeId,
    oneriDomId,
    ac,
    kapat,
    gezin,
    hover,
    secAktif,
    enter
  }
}
