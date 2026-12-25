import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'

/** Faz 5 — Ayarlar alani cila ve erisilebilirlik (kaynak-tabanli dogrulama). */

const SRC = join(process.cwd(), 'src')
const oku = (...parca) => readFileSync(join(SRC, ...parca), 'utf8')
const kod = oku('views/HesapAyarlari.vue')
const onayKod = oku('views/OnayAyarlari.vue')
const sistemKod = oku('views/SistemDurum.vue')
const fisKod = oku('components/FisYazdirmaAyarlari.vue')
const ipKod = oku('components/anomali/IpWhitelistAyarlari.vue')
const temaKod = oku('components/ThemeSwitcher.vue')
const tercihKod = oku('components/BildirimTercihListesi.vue')
const kanalKod = oku('components/BildirimKanallari.vue')
const qsKod = oku('components/QuickSearch.vue')
const dialogKod = oku('components/AppDialog.vue')
const breadcrumbKod = oku('components/AppBreadcrumb.vue')
const ipucuKod = oku('components/IlkZiyaretIpuclari.vue')
const passkeyKod = oku('components/PasskeyYonetimi.vue')
const oturumKod = oku('components/OturumSayaci.vue')
const appCss = oku('assets/app.css')

describe('Faz 5 — dokunma hedefleri ve odak', () => {
  it('merkezi dokunma hedefi tokeni tanimli ve ayarlar ekranlari bunu kullanir', () => {
    expect(appCss).toMatch(/--dokunma-hedef:\s*44px;/)
    expect(kod).toContain('min-height: var(--dokunma-hedef)')
    expect(kod).toContain('min-width: var(--dokunma-hedef)')
    expect(onayKod).toContain('min-height: var(--dokunma-hedef)')
    expect(sistemKod).toContain('min-height: var(--dokunma-hedef)')
    expect(ipKod).toContain('min-height: var(--dokunma-hedef)')
  })

  it('renk noktalari 44px hedef alanina sahip, ic cember 32px ve CSS degiskeniyle boyanir', () => {
    expect(kod).toMatch(/:style="\{ '--renk-dot': p\.accent \}"/)
    expect(kod).toMatch(/:style="\{ '--renk-dot': accentColor \}"/)
    expect(kod).toMatch(/\.renk-dot\s*\{[\s\S]*?width:\s*var\(--dokunma-hedef\)/)
    expect(kod).toMatch(/\.renk-dot::before\s*\{[\s\S]*?width:\s*32px/)
    expect(kod).toMatch(/\.renk-ozel\s*\{[\s\S]*?width:\s*var\(--dokunma-hedef\)/)
    expect(kod).toMatch(/\.renk-ozel:focus-within\s*\{/)
  })

  it('toggle satirlari ve anahtar kokleri 44px hedefe sahip, gorsel kaydirici 28px kalir', () => {
    expect(tercihKod).toMatch(/\.tercih-satir--ayarlar\s*\{[\s\S]*?min-height:\s*var\(--dokunma-hedef\)/)
    expect(tercihKod).toMatch(/\.p-toggleswitch\)\s*\{[\s\S]*?min-height:\s*var\(--dokunma-hedef\)/)
    expect(tercihKod).toContain('.p-toggleswitch-slider')
    expect(kod).toContain('.p-toggleswitch-slider')
    expect(onayKod).toContain('.p-toggleswitch-slider')
  })

  it('ayarlar sol nav, yonetim baglantilari ve mobil select belirgin focus-visible halkasi tasir', () => {
    expect(kod).toMatch(/\.ayarlar-nav-oge:focus-visible[\s\S]*?outline:\s*2px solid var\(--accent\)/)
    expect(kod).toMatch(/\.ayarlar-nav-baglanti:focus-visible[\s\S]*?outline:\s*2px solid var\(--accent\)/)
    expect(kod).toMatch(/\.ayarlar-nav-merkez:focus-visible/)
    expect(kod).toMatch(/\.sistem-kopru-link:focus-visible[\s\S]*?outline:\s*2px solid var\(--accent\)/)
    expect(kod).toMatch(/\.sistem-kopru-link\s*\{[\s\S]*?min-height:\s*var\(--dokunma-hedef\)/)
    expect(kod).toMatch(/\.bolum-secici-input:focus-visible[\s\S]*?outline:\s*2px solid var\(--accent\)/)
    expect(kod).toMatch(/<label[\s\S]*?for="bolum-secici"[\s\S]*?>[\s\S]*?\{\{ t\('hesapAyarlari\.bolumSec'\) \}\}/)
    expect(temaKod).toContain('.color-dot.custom:focus-within')
    expect(temaKod).toMatch(/\.color-dot:focus-visible[\s\S]*?outline:\s*2px solid var\(--accent\)/)
  })

  it('kapatma/kucuk aksiyon dugmeleri 44px hedefin altina dusmez', () => {
    expect(ipucuKod).toMatch(/\.ipucu-kapat\s*\{[\s\S]*?min-width:\s*var\(--dokunma-hedef\)[\s\S]*?min-height:\s*var\(--dokunma-hedef\)/)
    expect(breadcrumbKod).toMatch(/\.breadcrumb-link\s*\{[\s\S]*?min-height:\s*var\(--dokunma-hedef\)/)
    expect(dialogKod).toMatch(/\.app-dialog \.p-dialog-footer \.p-button\)[\s\S]*?min-height:\s*var\(--dokunma-hedef\)/)
    expect(dialogKod).toMatch(/\.app-dialog \.p-dialog-footer \.p-button\)[\s\S]*?min-width:\s*var\(--dokunma-hedef\)/)
    expect(kanalKod).toMatch(/\.kanal-satir :deep\(\.p-button\)[\s\S]*?min-height:\s*var\(--dokunma-hedef\)/)
  })

  it('QuickSearch ayar sonuclari, komutlar ve arama alani 44px hedef ve erisilebilir etiket tasir', () => {
    expect(qsKod).toMatch(/\.qs-input\s*\{[\s\S]*?min-height:\s*var\(--dokunma-hedef\)/)
    expect(qsKod).toMatch(/\.qs-item\s*\{[\s\S]*?min-height:\s*var\(--dokunma-hedef\)/)
    expect(qsKod).toMatch(/\.qs-komut\s*\{[\s\S]*?min-height:\s*var\(--dokunma-hedef\)/)
    expect(qsKod).toMatch(/\.qs-mic-btn\s*\{[\s\S]*?min-width:\s*var\(--dokunma-hedef\)[\s\S]*?min-height:\s*var\(--dokunma-hedef\)/)
    expect(qsKod).toMatch(/:aria-label="isListening \? \$t\('quickSearch\.dinleniyor'\)/)
    expect(qsKod).toMatch(/@media \(prefers-reduced-motion: reduce\)[\s\S]*?\.qs-mic-btn\.listening[\s\S]*?animation:\s*none/)
  })

  it('yapiskan bolum basligi mobil ust bar yuksekligiyle cakismaz', () => {
    expect(kod).toMatch(/--hesap-yapiskan-ust:\s*calc\(var\(--dokunma-hedef\) \+ var\(--space-6\) \+ 1px\)/)
    expect(kod).not.toMatch(/--hesap-yapiskan-ust:\s*56px/)
  })

  it('kritik oturum sayaci opak yuzey + kirmizi kenarlikla AA kontrast korur', () => {
    expect(oturumKod).toMatch(/\.oturum-sayaci\.kritik\s*\{[\s\S]*?background:\s*var\(--bg-card\)/)
    expect(oturumKod).toMatch(/\.oturum-sayaci\.kritik\s*\{[\s\S]*?border-color:\s*var\(--danger-border\)/)
  })
})

describe('Faz 5 — baslik hiyerarsisi ve kart dili', () => {
  it('kart basliklari h3 kullanir; bildirim kanal alt basliklari h4 kalir', () => {
    expect(appCss).toMatch(/\.p-card-title h3\s*\{/)
    expect(kod).toMatch(/<template #title>[\s\S]*?<h3>/)
    expect(kod).toContain('class="sistem-kopru-link"')
    expect(kod).not.toContain('data-test="guncelleme-kontrol"')
    expect(fisKod).toMatch(/<template #title>[\s\S]*?<h3 class="baslik-ic">/)
    expect(ipKod).toMatch(/<template #title>[\s\S]*?<h3 class="baslik-satir">/)
    expect(passkeyKod).toMatch(/<template #title>[\s\S]*?<h3>/)
    expect(kanalKod).toMatch(/<h4 class="kanal-baslik">/)
    expect(kanalKod).not.toMatch(/<h3 class="kanal-baslik">/)
  })

  it('Onay Ayarlari, Sistem Durumu, Fis Yazdirma ve IP listesi kart/aksiyon dilini tokenlarla hizalar', () => {
    expect(onayKod).toMatch(/\.ayar-kart\s*\{[\s\S]*?border-radius:\s*var\(--radius-lg\)[\s\S]*?box-shadow:\s*var\(--shadow\)/)
    expect(onayKod).not.toMatch(/var\(--radius-lg,\s*14px\)/)
    expect(onayKod).not.toMatch(/#ef4444/)
    expect(onayKod).toContain('width: 230px')
    expect(sistemKod).not.toContain('.sayfa-baslik')
    expect(sistemKod).toMatch(/\.durum-kart,\s*\.bolum\s*\{[\s\S]*?border-radius:\s*var\(--radius-lg\)[\s\S]*?box-shadow:\s*var\(--shadow\)/)
    expect(fisKod).not.toMatch(/\.ayar-kart :deep\(\.p-card-body\)/)
    expect(ipKod).not.toContain('#04211d')
    expect(ipKod).toContain('color: var(--accent-contrast)')
    expect(ipKod).toContain('class="kart-aciklama"')
    expect(ipKod).not.toContain('ai-aciklama')
  })
})
