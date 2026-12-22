<template>
  <div
    v-if="error"
    class="error-boundary"
  >
    <div class="error-card">
      <i class="pi pi-exclamation-triangle error-icon" />
      <h2>{{ $t('common.errorTitle') }}</h2>
      <p class="error-message">
        {{ $t('common.unexpectedError') }}
      </p>
      <div class="error-actions">
        <button
          class="retry-btn"
          @click="resetError"
        >
          <i class="pi pi-refresh" /> {{ $t('common.retry') }}
        </button>
        <button
          class="home-btn"
          @click="goHome"
        >
          <i class="pi pi-home" /> {{ $t('common.goHome') }}
        </button>
      </div>
    </div>
  </div>
  <slot v-else />
</template>

<script setup>
import { ref, onErrorCaptured } from 'vue'
import { useRouter } from 'vue-router'

const error = ref(null)
const router = useRouter()

onErrorCaptured((err, instance, info) => {
  console.error('ErrorBoundary captured error:', err, info)
  error.value = err
  return false
})

// Not: Rota değişiminde hata sıfırlama, App.vue'da <ErrorBoundary :key="route.fullPath">
// ile sağlanır; böylece bileşen yeni rotada temiz oluşturulur ve bu bileşen
// router enjeksiyonuna bağımlı kalmaz (izole test ortamları için).
const resetError = () => {
  error.value = null
}

const goHome = () => {
  error.value = null
  router.push('/')
}
</script>

<style scoped>
.error-boundary {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 400px;
  padding: 2rem;
}

.error-card {
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-xl);
  padding: 2.5rem;
  text-align: center;
  max-width: 480px;
  width: 100%;
  box-shadow: 0 4px 20px color-mix(in srgb, var(--black) 8%, transparent);
}

.error-icon {
  font-size: var(--font-r-3000);
  color: var(--red-500);
  margin-bottom: 1rem;
}

.error-card h2 {
  margin: 0 0 0.5rem 0;
  font-size: var(--font-r-1500);
  color: var(--text-primary);
}

.error-message {
  color: var(--text-secondary);
  margin-bottom: 1.5rem;
  font-size: var(--font-r-0950);
  word-break: break-word;
}

.error-actions {
  display: flex;
  gap: 0.75rem;
  justify-content: center;
}

.retry-btn,
.home-btn {
  display: inline-flex;
  align-items: center;
  gap: 0.5rem;
  padding: 0.6rem 1.2rem;
  border-radius: var(--radius-md);
  font-weight: 500;
  font-size: var(--font-r-0900);
  cursor: pointer;
  border: none;
  transition: background 0.2s;
}

.retry-btn {
  background: var(--primary-color, var(--accent));
  color: var(--white);
}

.retry-btn:hover {
  background: var(--accent-hover);
}

.home-btn {
  background: var(--bg-secondary);
  color: var(--text-primary);
}

.home-btn:hover {
  background: color-mix(in srgb, var(--slate-400) 18%, transparent);
}
</style>
