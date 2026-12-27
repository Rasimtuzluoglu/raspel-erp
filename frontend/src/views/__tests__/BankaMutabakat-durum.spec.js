import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'

const kaynak = readFileSync(join(process.cwd(), 'src', 'views', 'BankaMutabakat.vue'), 'utf8')
const tr = JSON.parse(readFileSync(join(process.cwd(), 'src', 'locales', 'tr.json'), 'utf8'))
const en = JSON.parse(readFileSync(join(process.cwd(), 'src', 'locales', 'en.json'), 'utf8'))

describe('BankaMutabakat — sessiz hata yerine anlamli durum', () => {
  it('banka ve fatura listesi hatalari yakalanir, retry ve bos durum notu gosterilir', () => {
    expect(kaynak).toMatch(/catch \{\s*bankalar\.value = \[\]\s*bankaHata\.value = t\('bankaMutabakat\.bankaYuklenemedi'\)/)
    expect(kaynak).toMatch(/catch \{\s*faturalar\.value = \[\]\s*faturaHata\.value = t\('bankaMutabakat\.faturaYuklenemedi'\)/)
    expect(kaynak).toContain(':yeniden-dene="yardimciVerileriYukle"')
    expect(kaynak).toContain('data-test="mutabakat-banka-yok"')
    expect(kaynak).toContain('data-test="mutabakat-fatura-yok"')
  })

  it('hareket listesi hatasi bos liste olarak gosterilmez; retry vardir', () => {
    expect(kaynak).toContain('data-test="mutabakat-liste-hata"')
    expect(kaynak).toContain(':hata="listeHatasi"')
    expect(kaynak).toContain(':yeniden-dene="yukle"')
    expect(kaynak).toContain('listeHatasi.value = err?.response?.data?.message || t(\'bankaMutabakat.hataYukleme\')')
    expect(kaynak).toContain('hareketler.value = []')
  })

  it('yeni anahtarlar tr/en simetrik', () => {
    for (const k of ['bankaYuklenemedi', 'faturaYuklenemedi', 'bankaYok', 'eslestirilebilirFaturaYok']) {
      expect(tr.bankaMutabakat[k], `tr ${k}`).toBeTruthy()
      expect(en.bankaMutabakat[k], `en ${k}`).toBeTruthy()
    }
  })
})
