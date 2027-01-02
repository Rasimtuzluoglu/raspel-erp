import { apiClient } from '../client.js'

/**
 * Saha portalı ve canlı saha takibi uçları. Tüm veriler oturum kullanıcısına göre daraltılır.
 */
export const sahaAPI = {
  /** Bugünkü teslimat/ziyaret/talep özeti. */
  ozet() {
    return apiClient.get('/saha/ozet')
  },
  /**
   * Anlık konum bildirimi (yalnızca oturumdaki personel için; backend personelId'yi oturumdan çözer).
   * Gövde: { enlem, boylam, dogruluk?, hiz?, yon?, kaynak: 'PERIYODIK'|'TESLIMAT'|'ZIYARET', teslimatId? }
   */
  konumGonder(govde) {
    return apiClient.post('/saha/konum', govde)
  },
  /** Canlı saha/filo haritası: aktif personel + son konum + aktif teslimat. */
  konumlar(config) {
    return apiClient.get('/saha/konumlar', config)
  },
  /** Opsiyonel: personel konum geçmişi (MVP ekranında kullanılmaz). */
  konumGecmis(params, config) {
    return apiClient.get('/saha/konum-gecmis', { ...config, params })
  }
}
