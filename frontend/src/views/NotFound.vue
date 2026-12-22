<template>
  <div class="not-found">
    <div class="not-found-content">
      <h1>404</h1>
      <p>{{ t('notFound.bulunamadi') }}</p>
      <!-- Tek etkilesimli oge: ic ice link+button yerine buton gorunumlu link. -->
      <Button
        as="router-link"
        to="/"
        :label="t('notFound.anaSayfa')"
        icon="pi pi-home"
      />
    </div>
  </div>
</template>

<script setup>
import { useI18n } from 'vue-i18n'

const { t } = useI18n()
</script>

<style scoped>
.not-found {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 60vh;
}

.not-found-content {
  text-align: center;
}

.not-found-content h1 {
  font-size: var(--font-96);
  margin: 0;
  color: var(--p-primary-color);
}

.not-found-content p {
  font-size: var(--font-18);
  margin: 16px 0 24px;
  color: var(--text-secondary);
}
</style>
