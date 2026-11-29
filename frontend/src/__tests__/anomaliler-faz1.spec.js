import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'

/**
 * Anomaliler — Faz 1: gelen kutusu iskeleti.
 * Eski KPI kartı, iki sekme ve kart duvarı beklentileri kaldırıldı.
 */

const SRC = join(process.cwd(), 'src')
const oku = (p) => readFileSync(join(SRC, p), 'utf8')
const tr = JSON.parse(oku('locales/tr.json'))
const en = JSON.parse(oku('locales/en.json'))
const view = oku('views/Anomaliler.vue')

describe('Anomaliler — Faz 1', () => {
  it('finansal başlık ve kural tabanlı alt başlık kullanılır', () => {
    expect(tr.anomaliler.title).toBe('Finansal Anomaliler')
    expect(tr.anomaliler.subtitle).toContain('Kural tabanlı')
    expect(en.anomaliler.title).toBe('Financial Anomalies')
    expect(view).toContain("t('anomaliler.title')")
    expect(view).toContain("t('anomaliler.subtitle')")
  })

  it('eski KPI/tab/kart duvarı ve AI-güvenlik iddiası kaldırıldı', () => {
    expect(view).not.toMatch(/<KpiKart/)
    expect(view).not.toMatch(/<TabView/)
    expect(view).not.toMatch(/Kritik \/ Yüksek/)
    expect(view).not.toMatch(/Yapay zeka|Güvenlik|şüpheli giriş/i)
    expect(view).not.toContain('kpi-satiri')
    expect(view).not.toContain('anomali-grid')
  })

  it('dört kompakt özet çipi ve tek liste vardır', () => {
    expect(view).toContain('anomali-ozet-cip')
    expect(view).toContain("deger: 'ACIK'")
    expect(view).toContain("deger: 'YUKSEK'")
    expect(view).toContain("deger: 'INCELENDI'")
    expect(view).toContain("deger: 'YOK_SAYILDI'")
    expect(view).toContain('anomali-tablo')
    expect(view).toContain('data-test="anomali-satir"')
    expect(view).toContain('data-test="anomali-durum"')
  })

  it('özet ve liste aynı saf filtre yardımcılarını kullanır', () => {
    expect(view).toContain('gorunurFiltre')
    expect(view).toContain('ozetHesapla')
    expect(view).toContain('anomaliGelenKutusu')
  })

  it('yeni i18n anahtarları tr/en için tamdır', () => {
    const anahtarlar = [
      'ozetAcik', 'ozetYuksek', 'ozetIncelendi', 'ozetGizlenen', 'ozetErtelenen',
      'filtreDurum', 'filtreSeviye', 'filtreTur', 'durumAcik',
      'durumIncelendi', 'durumYokSayildi', 'durumErtelendi', 'listeBaslik', 'kayitSayisi',
      'ertele', 'erteleBaslik', 'topluErteleBaslik', 'ertelemeyiKaldir',
      'gorunumTekil', 'gorunumVaka', 'vakaSayisi', 'vakaUyeleri',
      'sutunBulgu', 'sutunKaynak', 'sutunSorumlu', 'sutunTarih', 'sutunDurum',
      'tumunuSec', 'seciliSayisi', 'secimiTemizle', 'topluAksiyonlar',
      'filtreSorumlu', 'sorumlu', 'atanmamis', 'ata', 'ataBaslik',
      'topluYokSayBaslik', 'topluAtandi', 'sorumlularYuklenemedi',
      'hataBaslik', 'yetkiBaslik', 'ipListesi'
    ]
    for (const anahtar of anahtarlar) {
      expect(tr.anomaliler[anahtar]).toBeTruthy()
      expect(en.anomaliler[anahtar]).toBeTruthy()
    }
  })
})
