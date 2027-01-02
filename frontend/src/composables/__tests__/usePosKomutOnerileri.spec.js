import { describe, it, expect, vi } from 'vitest'
import { ref, nextTick } from 'vue'
import { usePosKomutOnerileri } from '../usePosKomutOnerileri.js'

/**
 * POS komut kutusu `@musteri` onerileri — klavye secimi davranis testleri.
 *
 * Once oneriler yalnizca fareyle secilebiliyordu; Enter dogrudan komutu
 * calistirip yalnizca arama yapiyordu. Kurallar:
 *   - ArrowDown / ArrowUp dongusel gezer,
 *   - Enter aktif oneriyi secer; aktif oneri yoksa komutu calistirir,
 *   - Escape (kapat) listeyi kapatir,
 *   - liste degisince aktif indeks sifirlanir.
 */

const oneri = (id, ad) => ({ id, ad })

const kur = (oneriler = [oneri(1, 'Ali'), oneri(2, 'Ayse'), oneri(3, 'Mehmet')]) => {
  const liste = ref(oneriler)
  const sec = vi.fn()
  const calistir = vi.fn()
  const k = usePosKomutOnerileri({ oneriler: liste, sec, calistir })
  return { ...k, liste, sec, calistir }
}

describe('usePosKomutOnerileri — klavye gezinme', () => {
  it('ArrowDown aktif oneriyi ilerletir ve sona gelince basa doner', () => {
    const k = kur()
    k.ac()
    expect(k.aktifIndeks.value).toBe(0)
    expect(k.aktifOneri.value.id).toBe(1)
    k.gezin(1)
    expect(k.aktifOneri.value.id).toBe(2)
    k.gezin(1)
    expect(k.aktifOneri.value.id).toBe(3)
    k.gezin(1)
    expect(k.aktifOneri.value.id).toBe(1)
  })

  it('ArrowUp ilk oneriden sona sarar', () => {
    const k = kur()
    k.ac()
    k.gezin(-1)
    expect(k.aktifOneri.value.id).toBe(3)
    k.gezin(-1)
    expect(k.aktifOneri.value.id).toBe(2)
  })

  it('liste kapaliyken gezinme aktif oneriyi degistirmez', () => {
    const k = kur()
    k.gezin(1)
    expect(k.aktifIndeks.value).toBe(0)
    expect(k.aktifOneri.value).toBeNull()
  })
})

describe('usePosKomutOnerileri — secim ve kapatma', () => {
  it('Enter aktif oneriyi secer ve komutu calistirmaz', () => {
    const k = kur()
    k.ac()
    k.gezin(1)
    k.enter()
    expect(k.sec).toHaveBeenCalledTimes(1)
    expect(k.sec).toHaveBeenCalledWith(oneri(2, 'Ayse'))
    expect(k.calistir).not.toHaveBeenCalled()
  })

  it('liste bossa Enter mevcut komut davranisini calistirir', () => {
    const k = kur([])
    k.ac()
    expect(k.gorunur.value).toBe(false)
    k.enter()
    expect(k.calistir).toHaveBeenCalledTimes(1)
    expect(k.sec).not.toHaveBeenCalled()
  })

  it('liste kapaliyken (aktif oneri yokken) Enter komutu calistirir', () => {
    const k = kur()
    k.enter()
    expect(k.calistir).toHaveBeenCalledTimes(1)
    expect(k.sec).not.toHaveBeenCalled()
  })

  it('Escape/kapat listeyi kapatir ve aktif indeksi sifirlar', () => {
    const k = kur()
    k.ac()
    k.gezin(2)
    expect(k.aktifIndeks.value).toBe(2)
    k.kapat()
    expect(k.acik.value).toBe(false)
    expect(k.aktifIndeks.value).toBe(0)
    expect(k.gorunur.value).toBe(false)
    expect(k.aktifOneri.value).toBeNull()
  })

  it('aktif indeks ARIA icin karsilik gelen oge id sini uretir', () => {
    const k = kur()
    expect(k.listeId).toBe('pos-komut-onerileri')
    expect(k.oneriDomId(0)).toBe('pos-komut-onerileri-0')
    k.ac()
    k.gezin(1)
    expect(k.oneriDomId(k.aktifIndeks.value)).toBe('pos-komut-onerileri-1')
  })
})

describe('usePosKomutOnerileri — liste degisimi', () => {
  it('arama sonucu degisince aktif indeks sifirlanir', async () => {
    const k = kur()
    k.ac()
    k.gezin(2)
    expect(k.aktifIndeks.value).toBe(2)
    k.liste.value = [oneri(10, 'Yeni 1'), oneri(11, 'Yeni 2')]
    await nextTick()
    expect(k.aktifIndeks.value).toBe(0)
    expect(k.aktifOneri.value.id).toBe(10)
  })

  it('liste bosalinca aktif oneri null olur ve indeks gecerli kalir', async () => {
    const k = kur()
    k.ac()
    k.gezin(2)
    k.liste.value = []
    await nextTick()
    expect(k.aktifIndeks.value).toBe(0)
    expect(k.aktifOneri.value).toBeNull()
  })
})
