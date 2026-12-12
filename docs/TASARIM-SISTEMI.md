# Tasarım Sistemi Sözleşmesi — RasPel ERP

Bu belge, uygulamanın tek bir ürün gibi görünmesini sağlayan kuralları tanımlar.
Yeni ekran ve bileşenler bu sözleşmeye uyar; istisnalar burada gerekçelendirilir.

## 1. Tek kaynak: token'lar

Tüm renk, tipografi, boşluk, yarıçap ve gölge değerleri `frontend/src/assets/app.css`
içindeki CSS değişkenlerinden gelir.

| Katman | Örnek | Kullanım |
|---|---|---|
| Primitive | `--slate-400`, `--white` | Yalnız token tanımında |
| Semantik | `--bg-card`, `--text-secondary`, `--accent-soft` | Bileşenlerde doğrudan |
| Bileşen | `--kokpit-kart-pad`, `--sidebar-w` | Yalnız ilgili modülde |

Kurallar:

- Yeni renk için ham `#hex` / `rgba()` yazılmaz; semantik token eklenir.
- Metin renkleri için `--text-*`, durum metinleri için `--success-text`,
  `--danger-text`, `--warning-text`, `--info-text` kullanılır. Yumuşak zeminlerde
  `--*-on-soft` tercih edilir.
- Yarıçap `--radius-xs|sm|md|lg|xl|pill`, boşluk `--space-1..8` ölçeğinden seçilir.
- Tipografi `--font-2xs..3xl` ölçeğinden seçilir. Görünür metin 12 px'in altına inmez.

Yardımcı sınıflar: `.text-primary`, `.text-secondary`, `.text-muted`, `.text-accent`,
`.text-success|warning|danger|info`, `.bg-*-soft`, `.surface`, `.border-default`.

## 2. Yoğunluk

- Masaüstü (fare, ≥901 px): taban 14 px / 1.5, form kontrolü 34 px,
  sayfa başlığı 20 px, sidebar 216 px.
- Mobil / dokunmatik: giriş alanları 16 px (iOS zoom'unu önler), dokunma hedefi
  en az 44×44 px. Masaüstü kompakt kuralları dokunmatiği etkilemez.
- Sayfa içi boşluk `--space-*` ölçeğinden; 13 px gibi ölçek dışı değerler yeni kodda
  kullanılmaz.

## 3. Sayfa iskeleti

Her sayfa tek bir `PageHeader` ile başlar (global kayıtlı):

```vue
<PageHeader :title="t('stoklar.title')" icon="pi pi-box">
  <template #actions>
    <Button :label="t('stoklar.yeniUrun')" icon="pi pi-plus" @click="openDialog" />
  </template>
</PageHeader>
```

- Sayfada tek `h1` bulunur; `PageHeader` bunu sağlar. Alt bölümler `h2 → h3` sırasıyla
  ilerler, seviye atlanmaz.
- Filtre çubuğu, tablo ve kartlar aynı dikey ritmi kullanır (`--space-*`).
- Liste ekranları `AppDataTable` + `ListeDurumu` kullanır; boş, yükleme ve hata
  durumları ayrı ayrı gösterilir.
- Filtreler: masaüstünde arama + temel filtreler görünür, ikincil filtreler popover'da;
  mobilde tek `Filtreler (n)` düğmesi alt sheet açar ve aktif filtreler çip olarak kalır.
- Diyaloglar `AppDialog` (xs–xl/full) standardını kullanır; ham `<Dialog>` yeni kodda
  tercih edilmez.

## 4. Durumlar ve etkileşim

- Boş: `EmptyState`, yükleme: `SkeletonLoader`/`ListeDurumu`, hata: aynı bileşen +
  yeniden dene.
- Yıkıcı işlem onay ister; geri alınabilir işlemlerde geri-al bandı gösterilir.
- İkon-only butonların `aria-label`'ı zorunludur.
- Odak halkası `--focus-ring`; klavye ile tüm akışlar tamamlanabilir.
- Hareket `--dur-*` / `--ease-*` tokenlarını kullanır; `prefers-reduced-motion`
  desteklenir.

## 5. Koruma kapısı

`npm run design:check`, `frontend/src` altında (test/locale/app.css hariç) ham
`hex`, `rgb`, `font-size px/rem` ve `border-radius px` sayılarını izler.
`scripts/design-token-baseline.json` mevcut borcu tutar; sayı artarsa CI kırılır.

- Borç azaldığında tabanı düşürmek için: `npm run design:update`.
- Yeni kod token kullanmalıdır; ham değer eklemek için gerekçe ve baseline
  güncellemesi gerekir.

## 6. Mevcut borç ve sıradaki geçiş

Ölçüm (2026-12, Saha/Sohbet/Cari geçişi sonrası): ~800 ham hex, ~421 `rgb()`,
~1383 ham `font-size`, ~567 ham `border-radius`. Dağınıklık ağırlıklı olarak eski
view'ların scoped bloklarında.

### Geçiş durumu

| Alan | Durum |
|---|---|
| Standart sayfa başlığı | **Tamam** — 27 ekran `PageHeader` kullanıyor (Saha Portalı dahil) |
| Özel yerleşimler | Dashboard, Fatura Detay, Hızlı Satış, Yönetici Kokpiti (bilinçli) |
| Kompakt KPI / ipucu varyantları | **Tamam** — `KpiKart` `ton`+`compact`, `IlkZiyaretIpuclari` `compact` |
| Token koruma kapısı | **Tamam** — `design:check` CI'da |
| Tailwind `dark:*` renk sınıfları | **Tamam** — semantik tokenlara çevrildi |
| Çip/segment ortak bileşeni | **Tamam** — `AppCip` (durum/filtre/aksiyon) + `AppSegment` (kısa etiket, 44 px mobil, `aria-label`) |
| Ham `<Dialog>` → `AppDialog` | **Tamam** — 138/138; ham `<Dialog>` yalnız `AppDialog` sarmalayıcısında |
| Ham renk borcunun azaltılması | Devam ediyor — hex 800, rgb 421, font 1451→1383, radius 567 (baseline ratchet) |
| Boş/yükleme/hata durumları | Kısmi — 12 liste ekranı ortak `EmptyState`/`ListeDurumu`'ya taşındı |

Sıradaki adımlar:

1. Ham renkleri semantik tokenlara çevir; `design-token-baseline` ratchet'ını sürdür.
2. POS ödeme türündeki `allowEmpty` tutarsızlığını ve 390 px POS yerleşimini düzelt.
3. `contentMaxHeight` ve `size` varyantlarını yeni diyaloglarda tutarlı kullan.
