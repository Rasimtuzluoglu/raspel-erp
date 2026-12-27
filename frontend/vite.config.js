import { defineConfig } from 'vite'
import { fileURLToPath, URL } from 'node:url'
import vue from '@vitejs/plugin-vue'
import tailwindcss from '@tailwindcss/vite'
import Components from 'unplugin-vue-components/vite'
import { PrimeVueResolver } from '@primevue/auto-import-resolver'
import { VitePWA } from 'vite-plugin-pwa'
import { visualizer } from 'rollup-plugin-visualizer'

export default defineConfig(({ mode }) => ({
  define: {
    // Surum bilgisi build-time gomulur; eski onbellek tespitinde kullanilir.
    __APP_VERSION__: JSON.stringify(process.env.npm_package_version || '0.0.0')
  },
  resolve: {
    alias: {
      // shadcn-vue bilesenleri ve uygulama ici importlar icin tek alias.
      '@': fileURLToPath(new URL('./src', import.meta.url))
    }
  },
  plugins: [
    vue(),
    tailwindcss(),
    Components({
      resolvers: [
        PrimeVueResolver()
      ],
      directives: true,
      // shadcn-vue bilesenleri (src/components/ui) yalnizca acik import ile kullanilir
      // (@/components/ui/...). Otomatik tarama kapatilmazsa ayni adli PrimeVue
      // bilesenleri (Button, Card, Badge, Skeleton) golgelenir ve mevcut ekranlarda
      // label/icon prop'lari calismaz.
      globsExclude: ['src/components/ui/**']
    }),
    VitePWA({
      strategies: 'injectManifest',
      srcDir: 'src',
      filename: 'sw.js',
      registerType: 'autoUpdate',
      injectRegister: false,
      devOptions: { enabled: false },
      // Yalnizca uygulama kabugu (index.html, manifest, ikonlar) precache edilir.
      // Route/vendor JS+CSS parcalari precache disi kalir; ilk ziyarette runtime
      // "static-assets" (CacheFirst) rotasi tarafindan onbellege alinir. Boylece
      // precache boyutu ~4.5MB'den birkac KB'ye iner ve lazy chunk'lar gercekten
      // talep uzerine yuklenir.
      injectManifest: {
        globPatterns: ['**/*.{html,ico,png,svg,webmanifest}'],
        globIgnores: ['**/assets/**']
      },
      manifest: {
        id: '/',
        name: 'RasPel ERP',
        short_name: 'RasPel',
        description: 'RasPel ERP — KOBİ yönetim sistemi',
        theme_color: '#f5f7fa',
        background_color: '#f5f7fa',
        lang: 'tr',
        dir: 'ltr',
        start_url: '/',
        scope: '/',
        display: 'standalone',
        display_override: ['standalone', 'minimal-ui'],
        preferred_related_applications: false,
        orientation: 'any',
        categories: ['business', 'finance', 'productivity'],
        // Uzun basinca / uygulama simgesine basinca cikan kisayollar.
        // Amac: sik kullanilan dort ekrana tek dokunusla erisim.
        shortcuts: [
          {
            name: 'Onaylar',
            short_name: 'Onaylar',
            description: 'Bekleyen onayları aç',
            url: '/onaylar',
            icons: [{ src: '/icon-192.png', sizes: '192x192', type: 'image/png' }]
          },
          {
            name: 'Faturalar',
            short_name: 'Faturalar',
            description: 'Fatura listesini aç',
            url: '/faturalar',
            icons: [{ src: '/icon-192.png', sizes: '192x192', type: 'image/png' }]
          },
          {
            name: 'Kasa',
            short_name: 'Kasa',
            description: 'Kasa hareketlerini aç',
            url: '/kasa',
            icons: [{ src: '/icon-192.png', sizes: '192x192', type: 'image/png' }]
          },
          {
            name: 'Stoklar',
            short_name: 'Stoklar',
            description: 'Stok listesini aç',
            url: '/stoklar',
            icons: [{ src: '/icon-192.png', sizes: '192x192', type: 'image/png' }]
          }
        ],
        icons: [
          {
            src: '/icon-192.png',
            sizes: '192x192',
            type: 'image/png',
            purpose: 'any'
          },
          {
            src: '/icon-512.png',
            sizes: '512x512',
            type: 'image/png',
            purpose: 'any maskable'
          }
        ]
      }
    }),
    // Yalnizca `--mode analyze` ile bundle analiz raporu uretir (uretim paketine girmez)
    mode === 'analyze' &&
      visualizer({
        filename: 'dist/stats.html',
        gzipSize: true,
        brotliSize: true,
        template: 'treemap',
        open: false
      })
  ].filter(Boolean),
  server: {
    port: 5173,
    // `localhost` Windows'ta once IPv6'ya (::1) cozumleniyor, Cypress ise
    // baseUrl'de IPv4 (127.0.0.1) kullaniyor; sunucu yalnizca ::1'e baglaninca
    // E2E testleri ERR_CONNECTION_REFUSED ile kalkiyordu. Her iki istemci de
    // IPv4 kullansin diye sunucuyu acikca 127.0.0.1'e bagliyoruz.
    host: '127.0.0.1',
    proxy: {
      '/api': {
        target: 'http://localhost:8081',
        changeOrigin: true
      },
      '/ws': {
        target: 'http://localhost:8081',
        ws: true,
        changeOrigin: true
      }
    }
  },
  build: {
    rollupOptions: {
      output: {
        manualChunks(id) {
          if (!id.includes('node_modules')) return
          // NOT: PrimeVue tek parca halinde zorlanmaz; PrimeVueResolver bilesenleri
          // kullanan gorunume gore otomatik import ettigi icin Rollup bunlari route
          // bazli boler. Boylece ~1MB'lik tekil primevue chunk'i ilk yukten kalkar.
          if (id.includes('node_modules/primeicons')) {
            return 'primevue-icons'
          }
          // Grafikler yalnizca Dashboard/Muhasebe/StokDetay gibi tembel
          // gorunumlerde kullanilir; kendi chunk'inda kalsin ki baslangicta
          // yuklenmesin. vue-chartjs de buraya dahil (aksi halde vendor
          // chunk'ina girip chart.js'i baslangica surukler).
          if (/[\\/]node_modules[\\/](chart\.js|vue-chartjs)[\\/]/.test(id)) {
            return 'chart-vendor'
          }
          // Cekirdek kutuphane: yalnizca tam paket adi eslesir.
          // (Onceden `node_modules/vue` gecen `vue-chartjs`i de yakaliyor ve
          //  Chart.js'i baslangic yukune sokuyordu.)
          if (/[\\/]node_modules[\\/](vue|vue-router|vue-i18n|pinia|axios|@vue)[\\/]/.test(id)) {
            return 'vue-vendor'
          }
        }
      }
    }
  }
}))
