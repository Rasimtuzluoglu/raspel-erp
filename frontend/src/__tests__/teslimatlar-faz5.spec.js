import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'

/**
 * Teslimatlar — Sevk Kontrol Kulesi (board) kaynak-tabanlı doğrulama.
 * Eski KPI/şoför rayı/⋮ menü beklentileri kaldırıldı; board ucu, 3 kolon,
 * gün/şoför/arama filtreleri, detay çekmecesi, DRIVER yönlendirmesi ve
 * korunan Excel/fiş/imza akışı doğrulanır.
 */

const SRC = join(process.cwd(), 'src')
const oku = (p) => readFileSync(join(SRC, p), 'utf8')

const teslimat = oku('views/Teslimatlar.vue')
const kart = oku('components/teslimat/TeslimatBoardKarti.vue')
const cekmece = oku('components/teslimat/TeslimatDetayCekmecesi.vue')
const ticaretApi = oku('api/modules/ticaret.js')
const dosyaApi = oku('api/modules/dosya.js')
const router = oku('router/index.js')

describe('Teslimatlar board revizyonu', () => {
  it('board ucu ve API metodu ekli', () => {
    expect(ticaretApi).toContain('board(params = {})')
    expect(ticaretApi).toContain("'/deliveries/board'")
    expect(teslimat).toContain('teslimatAPI.board(')
  })

  it('uc durum kolonu: Bekleyen / Yolda / Tamamlanan-Sorunlu', () => {
    expect(teslimat).toContain("anahtar: 'BEKLEMEDE'")
    expect(teslimat).toContain("anahtar: 'YOLDA'")
    expect(teslimat).toContain("anahtar: 'TAMAMLANAN'")
    expect(teslimat).toContain('boardTamamlanan')
    expect(teslimat).toContain("teslim.durum === 'TESLIM_EDILDI' || teslim.durum === 'IPTAL'")
  })

  it('gun sekmeleri, sofor cipleri ve istemci aramasi', () => {
    expect(teslimat).toContain("deger: 'TUMU'")
    expect(teslimat).toContain("deger: 'BUGUN'")
    expect(teslimat).toContain("deger: 'YARIN'")
    expect(teslimat).toContain("deger: 'TARIHSIZ'")
    expect(teslimat).toContain('boardTarihsiz')
    expect(teslimat).toContain('boardYarin')
    expect(teslimat).toContain('boardArama')
    expect(teslimat).toContain('const soforler = computed')
    expect(teslimat).toContain('data-test="teslimat-sofor-tumu"')
  })

  it('kompakt kart ve detay cekmecesi bilesenleri kullanilir', () => {
    expect(teslimat).toContain('TeslimatBoardKarti')
    expect(teslimat).toContain('TeslimatDetayCekmecesi')
    expect(kart).toContain('teslimat-board-kart')
    expect(kart).toContain('teslimat-board-gecikti')
    expect(kart).toContain('teslimat-board-sorunlu')
    expect(cekmece).toContain('<Drawer')
    expect(cekmece).toContain('data-test="teslimat-detay"')
    expect(teslimat).toContain('teslimatAPI.gecmis')
  })

  it('DRIVER /teslimatlar yerine Saha Portali\'ne yonlendirilir', () => {
    // Y3: rotaya özel yama genel beyaz liste kuralına taşındı; şoför için
    // `/teslimatlar` haritası portal hedefini verir.
    expect(router).toContain("SOFOR_YONLENDIRME = { '/': '/saha-portali', '/teslimatlar': '/saha-portali' }")
    expect(router).toContain('const hedef = sofor ? SOFOR_YONLENDIRME[to.path] : null')
    expect(router).not.toContain("next('/teslimatlar')")
    // Beyaz liste izin kontrolünden ÖNCE değerlendirilir.
    const whitelistIdx = router.indexOf('authStore.isSaha || authStore.isDriver')
    const izinIdx = router.indexOf('to.meta.permission && !authStore.hasPermission')
    expect(whitelistIdx).toBeGreaterThan(-1)
    expect(izinIdx).toBeGreaterThan(whitelistIdx)
  })

  it('eski KPI karti, sofor rayi, rehber ve satir menusu kaldirildi', () => {
    expect(teslimat).not.toContain('<KpiKart')
    expect(teslimat).not.toContain('surucu-listesi')
    expect(teslimat).not.toContain('<SatirEylemleri')
    expect(teslimat).not.toContain('nasil-kart')
    expect(teslimat).not.toContain('durum-dropdown')
  })

  it('Excel, fis, imza ve fotograf akisi korunur', () => {
    expect(dosyaApi).toContain('/exports/teslimatlar')
    expect(teslimat).toContain('excelAPI.teslimatlar(')
    expect(teslimat).toContain('teslimatAPI.fis(')
    expect(teslimat).toContain('teslimatAPI.teslimEt(')
    expect(teslimat).toContain('teslimatAPI.fotoYukle(')
    expect(teslimat).toContain('ImzaPad')
    expect(teslimat).toContain('teslimatAPI.durumGuncelle(')
  })

  it('mobilde kolonlar segment sekmelerine donusur', () => {
    expect(teslimat).toContain('board-segmentler')
    expect(teslimat).toContain('board-kolon--mobil-aktif')
    expect(teslimat).toContain('@media (max-width: 768px)')
  })
})
