/**
 * PrimeVue semantik renk semasi (light + dark).
 *
 * Renkler ham hex degil, `app.css`'teki tema token'laridir (`var(--...)`).
 * Boylece tek renk kaynagi `app.css` kalir: PrimeVue bilesenleri de ayni
 * paleti (yuzey, metin, cizgi, aksan) kullanir ve acik/koyu tema gecisi
 * `html[data-theme]` uzerinden aninda calisir.
 *
 * `main.js` bu nesneyi `RaspelPreset` icinde `semantic.colorScheme` olarak
 * kullanir ve `darkModeSelector: '.p-dark'` ile koyu semayi
 * `<html class="p-dark">` altinda etkinlestirir. `useTheme` ve
 * `public/tema-erken.js` bu sinifi zaten yonetir.
 *
 * PrimeVue yuzey olcegi sozlesmesi: `surface.0` en acik, `surface.950`
 * en koyu tondur. Asagidaki eslemeler bu yonu korur; koyu semada
 * `--bg-card` / `--bg-muted` / `--border` gibi app.css koyu paletine,
 * acik semada ayni token'larin acik degerlerine baglanir.
 */

const YUZEY_ACIK = {
  0: 'var(--white)',
  50: 'var(--bg-muted)',
  100: 'var(--bg-muted)',
  200: 'var(--border)',
  300: 'var(--border-strong)',
  400: 'var(--text-muted)',
  500: 'var(--text-muted)',
  600: 'var(--text-secondary)',
  700: 'var(--text-primary)',
  800: 'var(--text-primary)',
  900: 'var(--text-primary)',
  950: 'var(--text-primary)'
}

const YUZEY_KOYU = {
  0: 'var(--white)',
  50: 'var(--slate-25)',
  100: 'var(--text-primary)',
  200: 'var(--text-secondary)',
  300: 'var(--slate-350)',
  400: 'var(--text-muted)',
  500: 'var(--slate-450)',
  600: 'var(--border-strong)',
  700: 'var(--border)',
  800: 'var(--bg-muted)',
  900: 'var(--bg-card)',
  950: 'var(--bg-primary)'
}

/**
 * Iki semada da ayni app.css token'larina baglanan ortak semantik katman.
 * Token'larin degeri `data-theme`'e gore app.css icinde degistigi icin
 * acik/koyu sema ayrimi tek yerde (app.css) kalir.
 */
function ortakSemantik(yuzey) {
  const yuzeyKarti = 'var(--bg-card)'
  const cizgi = 'var(--border)'
  const metin = 'var(--text-primary)'

  return {
    surface: yuzey,
    primary: {
      color: 'var(--accent)',
      contrastColor: 'var(--accent-contrast)',
      hoverColor: 'var(--accent-hover)',
      activeColor: 'var(--accent-hover)'
    },
    highlight: {
      background: 'var(--accent-soft)',
      focusBackground: 'var(--accent-soft-strong)',
      color: 'var(--accent-text)',
      focusColor: 'var(--accent-text)'
    },
    formField: {
      background: yuzeyKarti,
      disabledBackground: 'var(--bg-muted)',
      filledBackground: 'var(--bg-muted)',
      filledHoverBackground: 'var(--bg-muted)',
      filledFocusBackground: yuzeyKarti,
      borderColor: cizgi,
      hoverBorderColor: 'var(--accent)',
      focusBorderColor: 'var(--accent)',
      color: metin,
      disabledColor: 'var(--text-muted)',
      placeholderColor: 'var(--text-muted)',
      floatLabelColor: 'var(--text-muted)',
      floatLabelFocusColor: 'var(--accent)',
      floatLabelActiveColor: 'var(--text-muted)',
      iconColor: 'var(--text-muted)'
    },
    text: {
      color: metin,
      hoverColor: metin,
      mutedColor: 'var(--text-muted)',
      hoverMutedColor: 'var(--text-secondary)'
    },
    content: {
      background: yuzeyKarti,
      hoverBackground: 'var(--bg-muted)',
      borderColor: cizgi,
      color: metin,
      hoverColor: metin
    },
    overlay: {
      select: { background: yuzeyKarti, borderColor: cizgi, color: metin },
      popover: { background: yuzeyKarti, borderColor: cizgi, color: metin },
      modal: { background: yuzeyKarti, borderColor: cizgi, color: metin }
    }
  }
}

export const semantikRenkSemasi = {
  light: ortakSemantik(YUZEY_ACIK),
  dark: ortakSemantik(YUZEY_KOYU)
}

/**
 * Yukleme yuzeyleri (iskelet, tablo yukleme katmani, spinner).
 *
 * Skeleton'in koyu sema varsayilani yari saydam acik beyaz tonludur; sayfa
 * gecisinde acik tema dolgusuyla karisip beyaz parlama gibi gorunebiliyordu.
 * Burada app.css paletine baglanir. Tablo maskesi `semantic.mask`
 * uzerinden PrimeVue koyu semasiyla gelir.
 */
export const yuklemeBilesenSemasi = {
  skeleton: {
    colorScheme: {
      dark: {
        root: {
          background: 'var(--bg-muted)',
          animationBackground: 'var(--border-strong)'
        }
      }
    }
  }
}
