import { defineStore } from 'pinia'
import { ref } from 'vue'
import { dovizAPI } from '../api/index.js'

export const useDovizStore = defineStore('doviz', () => {
  const kurlar = ref([
    { kod: 'USD', ad: 'ABD Doları', sembol: '$', alisFiyati: 47.35, satisFiyati: 47.43 },
    { kod: 'EUR', ad: 'Euro', sembol: '€', alisFiyati: 51.2, satisFiyati: 51.3 },
    { kod: 'GBP', ad: 'İngiliz Sterlini', sembol: '£', alisFiyati: 60.4, satisFiyati: 60.55 },
    { kod: 'SAR', ad: 'Suudi Arabistan Riyali', sembol: '﷼', alisFiyati: 12.6, satisFiyati: 12.65 },
    { kod: 'GAU', ad: 'Gram Altın', sembol: 'GAU', alisFiyati: 4200.0, satisFiyati: 4230.0 },
    { kod: 'BTC', ad: 'Bitcoin', sembol: '₿', alisFiyati: 0, satisFiyati: 0 }
  ])
  const aktifParaBirimi = ref('TRY')
  const loading = ref(false)
  const sonGuncelleme = ref(null)
  // Varsayilan kurlar API'den gelmis gibi taze gosterilmesin; ilk basarili yukleme bayragi temizler.
  const bayat = ref(true)
  // API'den en az bir kez basarili kur listesi alindi mi? Dashboard acilisinda tekrar tekrar cekmeyi onler.
  const yuklendi = ref(false)

  const getKur = (kod) => {
    if (kod === 'TRY')
      return {
        kod: 'TRY',
        dovizKodu: 'TRY',
        ad: 'Türk Lirası',
        sembol: '₺',
        alisFiyati: 1,
        satisFiyati: 1,
        alisKuru: 1,
        satisKuru: 1
      }
    const bul = kurlar.value.find((k) => (k.kod || k.dovizKodu) === kod)
    if (bul) {
      return {
        ...bul,
        kod: bul.kod || bul.dovizKodu,
        ad: bul.ad || bul.dovizAdi,
        satisFiyati: bul.satisFiyati || bul.satisKuru || 1,
        alisFiyati: bul.alisFiyati || bul.alisKuru || 1
      }
    }
    return { kod, dovizKodu: kod, ad: kod, sembol: kod, alisFiyati: 1, satisFiyati: 1, alisKuru: 1, satisKuru: 1 }
  }

  const convert = (tutar, kaynak = 'TRY', hedef = 'USD') => {
    if (tutar == null || tutar === 0) return 0
    if (kaynak === hedef) return tutar

    const kKurObj = getKur(kaynak)
    const hKurObj = getKur(hedef)

    const kKur = kaynak === 'TRY' ? 1 : kKurObj.satisFiyati || kKurObj.satisKuru || 1
    const hKur = hedef === 'TRY' ? 1 : hKurObj.satisFiyati || hKurObj.satisKuru || 1

    const tryVal = tutar * kKur
    return tryVal / hKur
  }

  const formatPara = (tutar, birim = 'TRY') => {
    const v = tutar ?? 0
    const sembolMap = { TRY: '₺', USD: '$', EUR: '€', GBP: '£', SAR: '﷼', GAU: ' GAU', BTC: '₿' }
    const sembol = sembolMap[birim] || ` ${birim}`

    const formatted = new Intl.NumberFormat('tr-TR', {
      minimumFractionDigits: 2,
      maximumFractionDigits: 2
    }).format(v)

    return birim === 'GAU' ? `${formatted}${sembol}` : `${formatted} ${sembol}`
  }

  const kurlariYukle = async () => {
    loading.value = true
    try {
      const res = await dovizAPI.getKurlar()
      if (res.data && res.data.length) {
        kurlar.value = res.data
        sonGuncelleme.value = new Date()
        bayat.value = false
        yuklendi.value = true
      } else {
        // Bos yanit varsayilan kurlari "guncel" gibi gostermemeli.
        bayat.value = true
      }
    } catch (e) {
      // Varsayilan kurlarla devam edilir; arayuz "bayat kur" uyarisi gosterebilir.
      bayat.value = true
      console.warn('Döviz kurları yüklenirken hata, varsayılan kurlar kullanılıyor:', e)
    } finally {
      loading.value = false
    }
  }

  const kurlariGuncelle = async () => {
    loading.value = true
    try {
      const res = await dovizAPI.guncelle()
      if (res.data && res.data.length) {
        kurlar.value = res.data
        sonGuncelleme.value = new Date()
        bayat.value = false
        yuklendi.value = true
      } else {
        bayat.value = true
      }
    } catch (e) {
      bayat.value = true
      console.error('Kurlar guncellenemedi:', e)
    } finally {
      loading.value = false
    }
  }

  return { kurlar, aktifParaBirimi, loading, sonGuncelleme, bayat, yuklendi, getKur, convert, formatPara, kurlariYukle, kurlariGuncelle }
})
