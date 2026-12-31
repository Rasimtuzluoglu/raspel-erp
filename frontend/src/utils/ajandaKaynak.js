/**
 * Ajanda gorevi `kaynakTur` degerini kullaniciya gosterilecek yerellestirilmis
 * etikete cevirir. Manuel gorevlerde (kaynakTur bos/null) null doner.
 *
 * Backend'de otomatik olusturulan CRM gorevleri `CRM_*` bicimindedir; bilinen
 * alt turler kendi etiketini alir, kalan CRM_* tureleri genel CRM etiketiyle
 * gosterilir. Bilinmeyen dolu degerler "Otomatik" olarak isaretlenir.
 */
export function ajandaKaynakEtiketi(tur, t) {
  const deger = typeof tur === 'string' ? tur.trim() : ''
  if (!deger) return null
  if (deger === 'CRM_RISK') return t('ajanda.kaynakCrmRisk')
  if (deger === 'CRM_DOGUM_GUNU') return t('ajanda.kaynakCrmDogumGunu')
  if (deger === 'CRM_OZEL_GUN') return t('ajanda.kaynakCrmOzelGun')
  if (deger.startsWith('CRM_')) return t('ajanda.kaynakCrm')
  return t('ajanda.kaynakOtomatik')
}
