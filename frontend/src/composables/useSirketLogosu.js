import { uploadAPI, sirketAPI } from '../api/index.js'

/**
 * Şirket logosu yazma yolu tek kaynak.
 * Dosya yüklenir, ardından logo adresi `PUT /sirketler/{id}/logo` ile şirkete
 * bağlanır (Hesap Ayarları > Marka ve Şirketler ekranları aynı yolu kullanır).
 */
export async function sirketLogosuDosyadanYukle(sirketId, file) {
  if (!sirketId) throw new Error('sirketId gerekli')
  const r = await uploadAPI.uploadSirketLogo(file)
  const url = r.data?.url || ''
  await sirketAPI.updateLogo(sirketId, url)
  return url
}

export async function sirketLogosuKaldir(sirketId) {
  if (!sirketId) return
  await sirketAPI.deleteLogo(sirketId)
}
