# Tasarım Sistemi Sözleşmesi — RasPel ERP

Bu belge, uygulamanın tek bir ürün gibi görünmesini sağlayan kuralları tanımlar.
Yeni ekran ve bileşenler bu sözleşmeye uyar; istisnalar burada gerekçelendirilir.

## 0. Görsel dil: "Sakin Kurumsal / Finans Ofisi"

Hedef; finans ofisi ciddiyetinde, nötr yüzeylerin baskın olduğu, tek kurumsal
aksanın (petrol) yönlendirdiği, düşük süslemeli bir arayüz. Göz önce içeriğe
(başlık, tutar, tablo) gider; renk yalnız anlam ve eylem için kullanılır.

- **Varsayılan tema: AÇIK (light).** Yeni ziyaretçi açık temayı görür; koyu tema
  seçenek olarak korunur ve aynı sakin paletle yazılır. Kullanıcının kayıtlı
  tema tercihi (`raspel_erp_theme`) korunur.
- **60-30-10:** Nötr yüzeyler baskın, ikincil nötr, aksan yalnız vurgu.
- **Düşük süsleme:** Kart ve paneller düz yüzey; gradyan, parlama (glow) ve
  neon gölge yoktur. Hareket kısa ve geri bildirim amaçlıdır.
- **Tek aksan:** Varsayılan aksan petrol `#0f766e`; şirket paleti veya
  kullanıcı seçimi aksanı değiştirebilir (bkz. §2).

## 1. Tek kaynak: token'lar

Tüm renk, tipografi, boşluk, yarıçap ve gölge değerleri
`frontend/src/assets/app.css` içindeki CSS değişkenlerinden gelir.
`:root` koyu temayı, `[data-theme='light']` açık temayı tanımlar; açık tema
varsayılandır ve ilk boyamadan önce `public/tema-erken.js` ile işaretlenir.

| Katman | Örnek | Kullanım |
|---|---|---|
| Primitive | `--slate-400`, `--white` | Yalnız token tanımında |
| Semantik | `--bg-card`, `--text-secondary`, `--accent-soft` | Bileşenlerde doğrudan |
| Bileşen | `--shadow-kart`, `--sidebar-w`, `--kpi-value` | Yalnız ilgili modülde |

### Tema token tablosu

| Token | Açık tema (varsayılan) | Koyu tema | Rol |
|---|---|---|---|
| `--bg-primary` | `#f5f7fa` | `#0f172a` | Sayfa zemini |
| `--bg-secondary` | `#ffffff` | `#162033` | Sidebar / ikincil yüzey |
| `--bg-card` | `#ffffff` | `#162033` | Kart, panel, dialog |
| `--bg-muted` | `#f2f4f7` | `#1b2538` | Başlık satırı, pasif alan |
| `--bg-header` | `rgba(255,255,255,0.92)` | `rgba(15,23,42,0.9)` | Yapışkan başlık |
| `--text-primary` | `#101828` | `#f1f5f9` | Başlık, değer |
| `--text-secondary` | `#475467` | `#cbd5e1` | Gövde, etiket |
| `--text-muted` | `#5b6b80` | `#94a3b8` | Yardımcı metin |
| `--border` | `#e4e7ec` | `rgba(148,163,184,0.16)` | İnce ayırıcı |
| `--border-strong` | `#d0d5dd` | `rgba(148,163,184,0.28)` | Form kontrolü sınırı |
| `--accent` | `#0f766e` | `#0f766e` | Birincil eylem |
| `--accent-hover` | `#0b665f` | `#0b665f` | Hover (AA için koyu) |
| `--accent-contrast` | `#ffffff` | `#ffffff` | Aksan üzeri metin |
| `--accent-soft` | `rgba(15,118,110,0.18)` | `rgba(15,118,110,0.18)` | Seçili/aktif zemin |
| `--success` | `#067647` | `#34d399` | Başarı |
| `--warning` | `#b54708` | `#fbbf24` | Uyarı |
| `--danger` | `#b42318` | `#f97066` | Hata / kritik |
| `--info` | `#175cd3` | `#60a5fa` | Bilgi |
| `--purple` | `#6941c6` | `#a78bfa` | Kategori / yardımcı |
| `--elev-1..3` | düşük alfalı nötr gölge | düşük alfalı nötr gölge | Katman |
| `--surface-glow` | `none` | `none` | Parlama yok |
| `--surface-ambient` | `none` | `none` | Ortam gradyanı yok |
| `--surface-highlight` | `none` | `none` | Üst ışık yok |
| `--surface-bg` | `var(--bg-card)` | `var(--bg-card)` | Düz kart yüzeyi |
| `--surface-row-hover` | `var(--bg-muted)` | nötr slate | Satır hover (aksan değil) |
| `--kpi-*-bg` / `--kpi-*-kenar` | `var(--bg-card)` / `var(--border)` | aynı | KPI düz yüzey |

Metin/ikon durum renkleri için `--success-text`, `--danger-text`,
`--warning-text`, `--info-text`; yumuşak zeminlerde `--*-on-soft` kullanılır.

### Ölçekler

- **Yarıçap:** küçük kontrol `--radius-md` 8px, büyük kontrol `--radius-lg`
  10px, kart `--radius-card` 12px, panel `--radius-panel` 16px, hap
  `--radius-pill`.
- **Boşluk:** `--space-1..8` (4/6/8/10/12/16/20/24px). Bölüm içi boşluk <
  bölümler arası boşluk.
- **Tipografi:** tek aile (Inter). Gövde 14px/1.5, başlık ölçeği modüler;
  görünür metin 12px altına inmez. Başlıklarda `letter-spacing` -0.01..-0.03em.
- **Hareket:** `--dur-fast` 150ms, `--dur-base` 200ms, `--dur-slow` 300ms;
  `ease-out` tabanlı. Yalnız `transform`/`opacity`/renk geçişi; `prefers-reduced-motion`
  global olarak desteklenir. Buton/kart hover'ında zıplama (translateY) yoktur.

## 2. Aksan paletleri

`useTheme.js` içindeki `TEMA_PALETLERI` tek kaynaktır; `SIRKET_PALETLERI`
bundan türetilir (`şirket id % 6`). İndeks 4 (varsayılan demo şirketi) petrol
aksanına denk gelir. Tüm tonlar iki temada da AA kontrast testlerinden geçer.

| Sıra | id | Etiket (tr / en) | Aksan | Hover |
|---|---|---|---|---|
| 0 | `okyanus` | Okyanus Mavisi / Ocean Blue | `#175cd3` | `#1249a8` |
| 1 | `mor` | Asil Mor / Royal Purple | `#6941c6` | `#55309e` |
| 2 | `pembe` | Gül / Rose | `#be185d` | `#9d174d` |
| 3 | `amber` | Sıcak Amber / Warm Amber | `#b54708` | `#93370d` |
| 4 | `petrol` | Petrol Yeşili / Petrol Green | `#0f766e` | `#0d9488` |
| 5 | `turkuaz` | Camgöbeği / Cyan | `#0e7090` | `#155e75` |

Varsayılan aksan petrol `#0f766e`'dir. Runtime'da `useTheme` seçili aksana
göre `--accent`, `--accent-text`, `--accent-contrast` ve PrimeVue primary
token'larını üretir; kontrast 4.5:1 altına düşecek hover tonu otomatik
koyulaştırılır. PrimeVue preset (`main.js`) ve Tailwind `brand` paleti de
petrol 500 = `#0f766e` ile hizalanmıştır.

Grafik/KPI paleti `src/utils/grafikRenkleri.js` içinde düşük doygun kurumsal
tonlardır (mavi, yeşil, amber, mor, kırmızı, camgöbeği, lime); tema duyarlı
grafikler `--info`, `--success`, `--warning`, `--purple`, `--danger`, `--accent`
token'larını okur. Grafik yeşili `#067647`, mavi `#175cd3`, gül/camgöbeği gibi
neon olmayan tonlardır.

## 3. Yüzey ve kabuk dili

- **Sidebar:** Açık temada beyaz (`--bg-secondary`), sağda ince `--border`.
  Aktif öğe `--accent-soft` zemin + solda 3px `--accent` çizgi; hover nötr
  `--bg-muted`. Grup başlıkları 12px, 600, hafif aralıklı, `--text-muted`.
  `--sidebar-w` ve mobil erişilebilirlik yapısı korunur.
- **Kartlar (`p-card`, `.card`, `.surface`, `PanelKart`, `KpiKart`):** düz
  `--bg-card`, 1px `--border`, `--radius-card` (12px), `--shadow-kart`
  (düşük gölge). Hover'da yükselme/parlama yok; en fazla sınır tonu değişir.
  `PanelKart` `--radius-panel` (16px) kullanır; KPI yüzeyleri tonlu gradyan
  taşımaz.
- **DataTable:** başlık satırı `--bg-muted` + `--text-secondary`, satır
  zemini şeffaf, ince `--border`, zebra `--bg-primary`, hover
  `--surface-row-hover`. Seçili satır solunda ince aksan çizgisi.
- **Dialog/Drawer:** `--bg-card` yüzey, `--radius-panel`, maske düz yarı
  saydam; blur yok. Başlık/gövde/footer aynı yüzeyi paylaşır.
- **Form kontrolleri:** `--bg-card` zemin, `--border-strong` sınır,
  `--radius-md`; odakta `--accent` sınır + `--accent-soft` halka. Placeholder
  `--text-muted`. Dokunmatikte alan yazısı 16px, hedef ≥44px.
- **Butonlar:** birincil dolu `--accent` + `--accent-contrast`; ikincil
  `--bg-card` + `--border`; metin butonu şeffaf; `p-button-info/success/...`
  gradyansız düz semantik tonlar. Aynı ekranda tek birincil CTA olur.
- **Giriş ekranı:** açık temada `#f5f7fa` zemin, beyaz form kartı, ince sınır,
  petrol buton; mesh/grid dokusu çok düşük opaklıkta nötr kalır. Koyu temada
  `#0f172a` tabanlı sakin karşılık kullanılır.
- **Çevrimdışı/bekleyen şeritler:** `--warning-soft`/`--warning-on-soft` ve
  `--info-soft`/`--info-on-soft` token'ları; sabit sarı/mavi hex yoktur.

## 4. Sayfa iskeleti

Her sayfa tek bir `PageHeader` ile başlar (global kayıtlı):

```vue
<PageHeader :title="t('stoklar.title')" icon="pi pi-box">
  <template #actions>
    <Button :label="t('stoklar.yeniUrun')" icon="pi pi-plus" @click="openDialog" />
  </template>
</PageHeader>
```

- Sayfada tek `h1` bulunur; alt başlıklar `h2 → h3` sırasıyla ilerler.
- Filtre çubuğu, tablo ve kartlar aynı dikey ritmi kullanır (`--space-*`).
- Liste ekranları `AppDataTable` + `ListeDurumu` kullanır; boş, yükleme ve hata
  durumları ayrı gösterilir.
- Diyaloglar `AppDialog` (xs–xl/full) standardını kullanır; ham `<Dialog>` yeni
  kodda tercih edilmez.
- Durumlar: `EmptyState`, `SkeletonLoader`/`ListeDurumu`, hata için aynı
  bileşen + yeniden dene. Tehlikeli işlem onay ister; geri alınabilir
  işlemlerde geri-al bandı gösterilir.
- İkon-only butonlarda `aria-label` zorunludur. Odak halkası `--focus-ring`;
  klavye ile tüm akışlar tamamlanabilir.

## 5. Yasaklar

- Mor-mavi "AI gradient" estetiği, neon glow, pembe/mor ağırlıklı palet,
  kartlarda parlama ve süs amaçlı gradyan.
- Yüzey/kart/buton üzerinde `linear-gradient`/`radial-gradient` (yalnız giriş
  ekranındaki düşük opaklıkta doku istisnadır).
- Bileşen içinde ham `#hex`, `rgba()`, ham `font-size px/rem` veya ham
  `border-radius px` yazmak.
- Emoji'yi ikon yerine kullanmak; ikon gerekiyorsa PrimeIcons seti kullanılır.
- Kullanıcının marka rengini, logosunu veya metinlerini sormadan değiştirmek.
- Uydurma içerik, lorem ipsum, sahte istatistik, olmayan müşteri logosu eklemek.
- Çalışan bir özelliği görsel gerekçeyle bozmak.

## 6. Koruma kapısı

`npm run design:check`, `frontend/src` altında (test/locale/app.css hariç) ham
`hex`, `rgb`, `font-size px/rem` ve `border-radius px` sayılarını izler.
`scripts/design-token-baseline.json` mevcut borcu tutar; sayı artarsa CI
kırılır. Borç azaldığında tabanı düşürmek için `npm run design:update` çalıştırılır.

- Yeni kod token kullanmalıdır; ham değer eklemek için gerekçe ve baseline
  güncellemesi gerekir.
- Tema/palet davranışı `useTheme.spec` ile iki temada AA kontrastı, varsayılan
  açık tema ve `theme-color` senkronizasyonu açısından test edilir.

## 7. Göç durumu

| Alan | Durum |
|---|---|
| Token katmanı (açık varsayılan + sakin palet) | **Tamam** — `app.css`, `main.js`, Tailwind, PWA `theme-color` |
| Tema varsayılanı ve erken yükleme | **Tamam** — `useTheme.js` + `public/tema-erken.js` |
| Kabuk (sidebar, kart, tablo, dialog, form, buton) | **Tamam** — token tabanlı sakin yüzey |
| Giriş ekranı | **Tamam** — açık varsayılan, düz petrol buton, sade doku |
| Grafik renkleri | **Tamam** — düşük doygun kurumsal palet |
| Standart sayfa başlığı | **Tamam** — 27 ekran `PageHeader` kullanıyor |
| Özel ekran içerikleri (Dashboard, POS, Cari, Fatura, Ayarlar) | **Tamam (v2.4.0)** — finans bandı, sade satır aksiyonları, Stoklar kolon/fallback düzeni, yardım popover'ı |
| Motion / etkileşim | **Tamam (v2.4.0)** — `--ease-out`, `--dur-press`, buton `:active`, hover-only kurallar, reduced-motion |
| Ham değer borcu | **Tamam (v2.4.0)** — hex 134, rgb 30, fontPxRem 12, radiusPx 3; %92,9 azalma; `design:check` ratchet |

Sıradaki adımlar:

1. Script içi sabit renkler (grafik paletleri, tema paletleri, canvas, fiş/yazdırma HTML'i) bilinçli olarak ham bırakıldı; yeni ekranlarda ham değer eklenmemeli.
2. `color-mix()` kullanan yüzeyler modern tarayıcı gerektirir; eski tarayıcı desteği gerekirse fallback değerleri eklenmeli.
3. `contentMaxHeight` ve `size` varyantlarını yeni diyaloglarda tutarlı kullan.
4. Yeni ekranlarda `IlkZiyaretIpuclari`'ni üst şerit olarak değil, PageHeader `?` yardım popover'ı olarak kullan; boş durumlarda `EmptyState` + birincil CTA'yı koru.
