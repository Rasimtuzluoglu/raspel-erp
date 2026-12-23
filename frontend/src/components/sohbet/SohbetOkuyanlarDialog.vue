<template>
  <AppDialog
    :visible="visible"
    :header="t('sohbet.okuyanlar')"
    size="xs"
    @update:visible="emit('update:visible', $event)"
  >
    <p
      v-if="mesajOzet"
      class="okuyan-mesaj"
    >
      {{ mesajOzet }}
    </p>
    <div
      v-if="yukleniyor"
      class="okuyan-yukleniyor"
      role="status"
      :aria-label="t('common.loading')"
    >
      <i class="pi pi-spin pi-spinner" />
      {{ t('common.loading') }}
    </div>
    <EmptyState
      v-else-if="!okuyanlar.length"
      kompakt
      icon="pi pi-eye"
      :message="t('sohbet.okuyanKisiYok')"
    />
    <ul
      v-else
      class="okuyan-liste"
    >
      <li
        v-for="k in okuyanlar"
        :key="k.kullaniciId"
        class="okuyan-satir"
      >
        <img
          v-if="k.avatarUrl"
          :src="k.avatarUrl"
          :alt="k.kullaniciAd || t('sohbet.bilinmeyen')"
          class="okuyan-avatar"
          loading="lazy"
        >
        <span
          v-else
          class="okuyan-avatar okuyan-avatar-yedek"
          aria-hidden="true"
        >{{ (k.kullaniciAd || '?').charAt(0) }}</span>
        <span class="okuyan-ad">{{ k.kullaniciAd || t('sohbet.bilinmeyen') }}</span>
        <span
          v-if="k.okumaTarihi"
          class="okuyan-zaman"
        >{{ formatZaman(k.okumaTarihi) }}</span>
      </li>
    </ul>
  </AppDialog>
</template>

<script setup>
import { useI18n } from 'vue-i18n'
import AppDialog from '../AppDialog.vue'
import EmptyState from '../EmptyState.vue'

defineProps({
  visible: { type: Boolean, default: false },
  okuyanlar: { type: Array, default: () => [] },
  yukleniyor: { type: Boolean, default: false },
  mesajOzet: { type: String, default: '' }
})
const emit = defineEmits(['update:visible'])
const { t } = useI18n()

const formatZaman = (deger) => {
  if (!deger) return ''
  const d = new Date(deger)
  if (Number.isNaN(d.getTime())) return ''
  return d.toLocaleString(undefined, {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit'
  })
}
</script>

<style scoped>
.okuyan-mesaj {
  margin: 0;
  padding: var(--space-3) var(--space-5);
  border-left: 3px solid var(--accent-border);
  background: var(--bg-muted);
  border-radius: var(--radius-sm);
  color: var(--text-secondary);
  font-size: var(--font-sm);
  overflow-wrap: anywhere;
}
.okuyan-yukleniyor {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  color: var(--text-muted);
  font-size: var(--font-sm);
}
.okuyan-liste {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  max-height: 320px;
  overflow-y: auto;
}
.okuyan-satir {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-2) var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  font-size: var(--font-md);
}
.okuyan-avatar {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  object-fit: cover;
  flex-shrink: 0;
}
.okuyan-avatar-yedek {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  background: var(--accent-soft);
  color: var(--accent-text);
  font-weight: var(--weight-semibold);
  font-size: var(--font-xs);
}
.okuyan-ad {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.okuyan-zaman {
  color: var(--text-muted);
  font-size: var(--font-xs);
  white-space: nowrap;
}
</style>
