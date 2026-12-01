import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import {
  ANOMALI_SAYFA_BOYUTU,
  urlFiltreParametreleri,
  urlFiltreleriniOku
} from '../utils/anomaliGelenKutusu.js'

/**
 * Anomaliler — Faz 2C-2B: IP listesi Hesap Ayarları > Güvenlik'e taşındı,
 * bildirim digest'i açık kayıtlarla sınırlandı, sayfa boyutu URL'de taşınır.
 */

const SRC = join(process.cwd(), 'src')
const oku = (p) => readFileSync(join(SRC, p), 'utf8')
const view = oku('views/Anomaliler.vue')
const hesapAyarlari = oku('views/HesapAyarlari.vue')
const ipAyarlari = oku('components/anomali/IpWhitelistAyarlari.vue')
const util = oku('utils/anomaliGelenKutusu.js')

describe('Anomaliler — Faz 2C-2B', () => {
  it('IP listesi Anomaliler başlığından kaldırıldı', () => {
    expect(view).not.toContain('IpWhitelistDialog')
    expect(view).not.toContain('anomali-ip-listesi')
    expect(view).not.toContain('ipDialogAcik')
  })

  it('IP listesi Hesap Ayarları > Güvenlik sekmesinde admin kartı olarak durur', () => {
    expect(hesapAyarlari).toContain('IpWhitelistAyarlari')
    expect(hesapAyarlari).toContain('<IpWhitelistAyarlari v-if="authStore.isAdmin" />')
    expect(ipAyarlari).toContain('data-test="ip-whitelist-ayarlari"')
    expect(ipAyarlari).toContain('anomaliAPI.getIpWhitelist()')
    expect(ipAyarlari).toContain('excelAPI.ipWhitelist()')
  })

  it('sayfa boyutu varsayılan dışında URL query ile taşınır', () => {
    expect(ANOMALI_SAYFA_BOYUTU).toBe(20)
    expect(urlFiltreParametreleri({ size: 20 })).not.toHaveProperty('size')
    expect(urlFiltreParametreleri({ size: 50 })).toEqual({ size: '50' })
    expect(urlFiltreParametreleri({ size: 500 }).size).toBe('100')
    expect(urlFiltreleriniOku({ size: '50' }).size).toBe(50)
    expect(urlFiltreleriniOku({}).size).toBe(20)
    expect(urlFiltreleriniOku({ size: 'abc' }).size).toBe(20)
  })

  it('tam vaka ucu tür ve cari ile çağrılır', () => {
    expect(util).toBeTruthy()
    expect(view).toContain('anomaliAPI.vaka(vaka.tur, vaka.cariId)')
    expect(view).toContain('vakaTam')
    expect(view).toContain('data-test="anomali-vaka-tam-bilgi"')
  })

  it('vaka API sözleşmesi tür ve cari parametrelerini taşır', () => {
    const api = oku('api/modules/sistem.js')
    expect(api).toMatch(/vaka\(tur, cariId = null\)/)
    expect(api).toContain("apiClient.get('/anomaliler/vaka', { params })")
    expect(api).toContain('cariId == null ? { tur } : { tur, cariId }')
  })

  it('görünüm başlangıç boyutunu URL’den okur ve yazar', () => {
    expect(util).toContain('size = ANOMALI_SAYFA_BOYUTU')
    expect(util).toContain('query.size = String(boyut)')
    expect(view).toContain('const sayfaBoyut = ref(baslangic.size)')
    expect(view).toContain('size: sayfaBoyut.value')
  })
})
