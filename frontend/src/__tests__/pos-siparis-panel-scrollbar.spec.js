import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'

/**
 * Sag siparis paneli (`.siparis-kart`) icerik kapsayicisi:
 *
 *  - Bos sepette birkac piksellik tasma (1440x900 olcum: icerik 722px,
 *    kapsayici 707px) sag kenarda dikey scrollbar cikariyordu. Native
 *    scrollbar gizlenir (Firefox/Chromium `scrollbar-width: none` +
 *    WebKit/Blink `::-webkit-scrollbar { display: none }`), kaydirma
 *    yetenegi (`overflow-y: auto`) korunur.
 *  - Bos sepet durumunda bolum araligi 12px'e duser; boylece icerik
 *    kapsayiciya sigar ve tasma olmaz. Dolu sepette 18px ritim aynen kalir
 *    ve `.sticky-tamamla` / "Odeme Al" butonu gorunur kalir.
 *  - 1280px altindaki cekmece `overflow-y: auto`'yu yeniden acar; scrollbar
 *    gizleme ayni elemana uygulandigi icin cekmecede de gecerlidir.
 */
const css = readFileSync(join(process.cwd(), 'src', 'assets', 'pos-hizli-satis.css'), 'utf8')
const yorumsuz = css
  .replace(/\/\*[\s\S]*?\*\//g, '')
  .split(/\r?\n/)
  .map((satir) => satir.replace(/(^|\s)\/\/.*$/, ''))
  .join('\n')

const icerikBlogu = (secici) => {
  const kacis = secici.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')
  const eslesme = yorumsuz.match(new RegExp(`${kacis}\\s*\\{([^}]*)\\}`))
  return eslesme ? eslesme[1] : ''
}

describe('POS sag siparis paneli kaydirma kabugu', () => {
  it('icerik kapsayicisi kaydirilabilir kalir', () => {
    const blok = icerikBlogu('.siparis-kart :deep(.p-card-content)')
    expect(blok).toMatch(/overflow-y:\s*auto/)
    expect(blok).toMatch(/flex:\s*1 1 auto/)
    expect(blok).toMatch(/min-height:\s*0/)
  })

  it('native dikey scrollbar gizlenir (Firefox + WebKit/Blink)', () => {
    const blok = icerikBlogu('.siparis-kart :deep(.p-card-content)')
    expect(blok).toMatch(/scrollbar-width:\s*none/)
    const webkit = icerikBlogu('.siparis-kart :deep(.p-card-content)::-webkit-scrollbar')
    expect(webkit).toMatch(/display:\s*none/)
  })

  it('bos sepette tasma olmayacak sekilde aralik kisalir, dolu sepette ritim korunur', () => {
    const taban = icerikBlogu('.siparis-kart :deep(.p-card-content)')
    expect(taban).toMatch(/gap:\s*18px/)
    const bos = icerikBlogu('.siparis-kart :deep(.p-card-content):has(.sepet-bos)')
    expect(bos).toMatch(/gap:\s*12px/)
  })

  it('sticky ozet ve tek birincil aksiyon konumu korunur', () => {
    const sticky = icerikBlogu('.sticky-tamamla')
    expect(sticky).toMatch(/position:\s*sticky/)
    expect(sticky).toMatch(/bottom:\s*0/)
    const bloklar = yorumsuz.slice(yorumsuz.indexOf('.sticky-tamamla'))
    expect(bloklar).toContain('.yeni-odeme-btn')
  })

  it('mobil/tablet cekmecesi kendi icinde kaydirmayi yeniden acar', () => {
    const cekmece = yorumsuz.slice(yorumsuz.indexOf('.pos-right .siparis-kart :deep(.p-card-content)'))
    expect(cekmece).toMatch(/overflow-y:\s*auto/)
    expect(cekmece).toMatch(/flex:\s*1 1 auto/)
    expect(cekmece).toMatch(/min-height:\s*0/)
  })

  it('kaydirma cubugu kurallari ham renk icermez (yalnizca token)', () => {
    const gizleme = yorumsuz.slice(
      yorumsuz.indexOf('.siparis-kart :deep(.p-card-content)::-webkit-scrollbar'),
      yorumsuz.indexOf('.sticky-tamamla')
    )
    expect(gizleme).not.toMatch(/#[0-9a-fA-F]{3,8}\b/)
    expect(gizleme).not.toMatch(/rgba?\(/)
  })
})
