/** @type {import('tailwindcss').Config} */
module.exports = {
  content: ['./index.html', './src/**/*.{vue,js,ts}'],
  darkMode: ['selector', '[data-theme="dark"]'],
  corePlugins: {
    preflight: false
  },
  theme: {
    extend: {
      // Faz 4.4: kurumsal tasarim token'lari. PrimeVue primary paleti ve
      // app.css `--accent` ile AYNI: teal (#0f766e).
      colors: {
        brand: {
          50: '#f0fdfa',
          100: '#ccfbf1',
          200: '#99f6e4',
          300: '#5eead4',
          400: '#2dd4bf',
          500: '#0f766e',
          600: '#0b665f',
          700: '#0b5b55',
          800: '#0e4d48',
          900: '#103f3b',
          950: '#042f2e'
        },
        // shadcn-vue semantik renkleri: RGB kanal degiskenleri (tailwind.css) —
        // boylece bg-primary/90 gibi opaklik modifierlari da dogru uretilir.
        background: 'rgb(var(--sh-background) / <alpha-value>)',
        foreground: 'rgb(var(--sh-foreground) / <alpha-value>)',
        card: {
          DEFAULT: 'rgb(var(--sh-card) / <alpha-value>)',
          foreground: 'rgb(var(--sh-card-foreground) / <alpha-value>)'
        },
        popover: {
          DEFAULT: 'rgb(var(--sh-popover) / <alpha-value>)',
          foreground: 'rgb(var(--sh-popover-foreground) / <alpha-value>)'
        },
        primary: {
          DEFAULT: 'rgb(var(--sh-primary) / <alpha-value>)',
          foreground: 'rgb(var(--sh-primary-foreground) / <alpha-value>)'
        },
        secondary: {
          DEFAULT: 'rgb(var(--sh-secondary) / <alpha-value>)',
          foreground: 'rgb(var(--sh-secondary-foreground) / <alpha-value>)'
        },
        muted: {
          DEFAULT: 'rgb(var(--sh-muted) / <alpha-value>)',
          foreground: 'rgb(var(--sh-muted-foreground) / <alpha-value>)'
        },
        accent: {
          DEFAULT: 'rgb(var(--sh-accent) / <alpha-value>)',
          foreground: 'rgb(var(--sh-accent-foreground) / <alpha-value>)'
        },
        destructive: {
          DEFAULT: 'rgb(var(--sh-destructive) / <alpha-value>)',
          foreground: 'rgb(var(--sh-destructive-foreground) / <alpha-value>)'
        },
        border: 'rgb(var(--sh-border) / <alpha-value>)',
        input: 'rgb(var(--sh-input) / <alpha-value>)',
        ring: 'rgb(var(--sh-ring) / <alpha-value>)'
      },
      borderRadius: {
        brand: '0.625rem',
        'brand-lg': '0.875rem',
        lg: 'var(--radius-lg)',
        md: 'var(--radius-md)',
        sm: 'var(--radius-sm)',
        xl: 'var(--radius-card)',
        '2xl': 'var(--radius-panel)'
      }
    }
  },
  plugins: [require('tailwindcss-animate')]
}
