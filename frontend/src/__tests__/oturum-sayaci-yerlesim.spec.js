import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'

/**
 * Oturum sayaci yerlesim rezervleri (kaynak-tabanli dogrulama).
 *
 * Sabit `.oturum-sayaci-sabit` kapsulu sag ustte durur ve altindaki
 * aksiyonlari (PageHeader, kokpit filtre seridi, POS header, ayarlar bolum
 * cubugu) ortuyordu. app.css icindeki rezerv kurallari `@layer(app)` altinda
 * yuklendigi icin katmansiz scoped `padding: 0` kurallari tarafindan
 * eziliyordu; bu yuzden `!important` zorunludur.
 */

const SRC = join(process.cwd(), 'src')
const appCss = readFileSync(join(SRC, 'assets/app.css'), 'utf8')
const mainCss = readFileSync(join(SRC, 'assets', 'main.css'), 'utf8')

const normal = (secici) =>
  new RegExp(
    `\\.app-container:has\\(> \\.oturum-sayaci-sabit:not\\(\\.kritik\\)\\) ${secici}\\s*\\{\\s*padding-right:\\s*112px !important;`
  )
const kritik = (secici) =>
  new RegExp(
    `\\.app-container:has\\(> \\.oturum-sayaci-sabit\\.kritik\\) ${secici}\\s*\\{\\s*padding-right:\\s*184px !important;`
  )

describe('Oturum sayaci yerlesim rezervleri', () => {
  const hedefler = [
    ['PageHeader aksiyonlari', '\\.page-header-actions'],
    ['POS header sag aksiyonlari', '\\.pos-header-sag'],
    ['Ayarlar bolum ust sag aksiyonu', '\\.hesap-ayarlari \\.bolum-ust-sag']
  ]

  it.each(hedefler)('%s icin normal durumda 112px rezerv vardir', (_ad, secici) => {
    expect(appCss).toMatch(normal(secici))
  })

  it.each(hedefler)('%s icin kritik durumda 184px rezerv vardir', (_ad, secici) => {
    expect(appCss).toMatch(kritik(secici))
  })

  it('rezervler yalnizca 901px ve uzeri icin tanimlanir (mobilde sayac alta tasinir)', () => {
    // Rezerv blogu: `@media (min-width: 901px)` acilisi ile takip eden
    // `@media (max-width: 900px)` arasindaki parca.
    const rezervBlok = appCss.match(
      /@media \(min-width: 901px\) \{([\s\S]*?)\r?\n\}\r?\n@media \(max-width: 900px\) \{/
    )?.[1]
    expect(rezervBlok).toBeTruthy()
    // Uc bilesen x iki durum (normal 112px / kritik 184px) = 6 rezerv.
    expect(rezervBlok.match(/padding-right:\s*(112|184)px !important;/g)?.length).toBe(6)
    expect(rezervBlok).toMatch(/\.pos-header-sag\s*\{\s*padding-right:\s*112px !important;/)
    expect(rezervBlok).not.toMatch(/@media/)
  })

  it('kokpit filtre seridi icin oturum sayaci rezervi yoktur (kontroller kart hizasinda biter)', () => {
    // Yeni ust karsilama seridi sayesinde filtre satiri sabit sayacin altinda
    // baslar; padding-right rezervi grubu 112/184px iceri itip sagda bosluk
    // acardigi icin kaldirildi.
    expect(appCss).not.toMatch(/\.kokpit-filtre\s*\{\s*padding-right:/)
    expect(appCss).not.toMatch(/\.oturum-sayaci-sabit[^}]*\)\s*\.kokpit-filtre/)
  })

  it('kokpit kontrol grubu sag kenara dayanir (margin-left: auto + flex-end)', () => {
    const filtre = readFileSync(
      join(SRC, 'components/dashboard/kokpit/KokpitGlobalFiltre.vue'),
      'utf8'
    )
    expect(filtre).toMatch(
      /\.kokpit-kontroller\s*\{[^}]*justify-content:\s*flex-end[^}]*margin-left:\s*auto/
    )
    // Filtre seridinin kendisi de bosluk/çerçeve eklemeden sade kalir.
    expect(filtre).toMatch(/\.kokpit-filtre\s*\{[^}]*padding:\s*0;/)
  })

  it('app.css uygulamada @layer(app) icinde yuklenir (nedeniyle !important gerekir)', () => {
    expect(mainCss).toMatch(/@import '\.\/app\.css' layer\(app\);/)
    expect(appCss).toContain('!important')
  })
})
