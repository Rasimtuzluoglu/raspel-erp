<template>
  <div
    class="yetki-reddi"
    aria-labelledby="yetki-reddi-baslik"
  >
    <div class="hata-kart">
      <i
        class="pi pi-lock hata-icon"
        aria-hidden="true"
      />
      <h1 id="yetki-reddi-baslik">
        {{ t('yetkiReddi.title') }}
      </h1>
      <p>{{ t('yetkiReddi.description') }}</p>
      <p class="ipucu">
        {{ t('yetkiReddi.hint') }}
      </p>
      <div class="hata-aksiyon">
        <router-link
          to="/"
          class="p-button p-button-primary"
        >
          <i class="pi pi-home" /> {{ t('yetkiReddi.goHome') }}
        </router-link>
      </div>
    </div>
  </div>
</template>

<script setup>
import { useI18n } from 'vue-i18n'

const { t } = useI18n()
</script>

<style scoped>
.yetki-reddi {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 60vh;
  padding: 2rem;
}
.hata-kart {
  text-align: center;
  max-width: 480px;
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-xl);
  padding: 3rem 2rem;
  box-shadow: var(--shadow);
}
.hata-icon {
  font-size: var(--font-r-3500);
  color: var(--amber-500);
  margin-bottom: 1rem;
}
.hata-kart h1 {
  margin: 0 0 0.75rem;
  font-size: var(--font-r-1500);
}
.hata-kart p {
  color: var(--text-secondary);
  margin: 0 0 0.5rem;
  font-size: var(--font-r-0950);
}
.ipucu {
  font-size: var(--font-r-0850) !important;
  color: var(--text-muted) !important;
}
.hata-aksiyon {
  margin-top: 1.5rem;
}
</style>
