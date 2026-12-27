<template>
  <!-- Tek seviyeli sayfalarda (Ana Sayfa > Sayfa) tekrar eden kirintiyi gizle;
       yalnizca derin rotalarda yon gosterimi olarak kal. -->
  <nav
    v-if="items && items.length > 2"
    class="breadcrumb"
    :aria-label="t('common.breadcrumb')"
  >
    <ol class="breadcrumb-list">
      <li
        v-for="(item, i) in items"
        :key="item.path"
        class="breadcrumb-item"
      >
        <template v-if="i < items.length - 1">
          <router-link
            :to="item.path"
            class="breadcrumb-link"
          >
            <i
              v-if="i === 0"
              class="pi pi-home breadcrumb-home"
              aria-hidden="true"
            />
            <span>{{ item.label }}</span>
          </router-link>
          <i
            class="pi pi-chevron-right breadcrumb-sep"
            aria-hidden="true"
          />
        </template>
        <span
          v-else
          class="breadcrumb-current"
          aria-current="page"
        >{{ item.label }}</span>
      </li>
    </ol>
  </nav>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { rotaBasligi, rotaOzelBasligi } from '../config/navigasyon.js'

const route = useRoute()
const { t } = useI18n()

function pathLabel(path) {
  // Birebir eslesen rotada meta.titleKey onceliklidir (registry disi yeni sayfalar).
  if (path === route.path && route.meta?.titleKey) return t(route.meta.titleKey)
  const key = rotaBasligi(path)
  if (key) return t(key)
  return path
    .replace(/^\//, '')
    .replace(/-/g, ' ')
    .replace(/\b\w/g, (c) => c.toLocaleUpperCase('tr-TR'))
}

const items = computed(() => {
  // 404: ham yol yerine sade "Ana Sayfa > Sayfa Bulunamadı" kirintisi.
  if (route.name === 'NotFound') {
    return [
      { path: '/', label: t('nav.dashboard') },
      { path: route.fullPath, label: t('rotaBasliklari.sayfaBulunamadi') }
    ]
  }

  // Parametreli fatura rotalari: ID'yi kirinti olarak gosterme; anlamli baslik
  // ve tek ust seviye kullan (Ana Sayfa > Faturalar > Yeni Fatura / Fatura Duzenle).
  const ozel = rotaOzelBasligi(route.path)
  if (ozel) {
    const crumbs = [{ path: '/', label: t('nav.dashboard') }]
    if (ozel.ustYol) {
      const ustAnahtar = rotaBasligi(ozel.ustYol)
      crumbs.push({
        path: ozel.ustYol,
        label: ustAnahtar ? t(ustAnahtar) : ozel.ustYol
      })
    }
    crumbs.push({ path: route.path, label: t(ozel.labelKey) })
    return crumbs
  }

  const segments = route.path.split('/').filter(Boolean)
  if (segments.length === 0) {
    return [{ path: '/', label: t('nav.dashboard') }]
  }
  const crumbs = [{ path: '/', label: t('nav.dashboard') }]
  let current = ''
  for (const seg of segments) {
    current += '/' + seg
    crumbs.push({ path: current, label: pathLabel(current) })
  }
  return crumbs
})
</script>

<style scoped>
.breadcrumb {
  padding: 0;
  margin: 0 0 8px;
  border-bottom: 1px solid var(--border, color-mix(in srgb, var(--slate-400) 18%, transparent));
  background: transparent;
  max-width: 100%;
  overflow: hidden;
}
.breadcrumb-list {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 2px;
  min-width: 0;
}
.breadcrumb-item {
  display: flex;
  align-items: center;
  font-size: var(--font-md);
}
.breadcrumb-link {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  min-height: var(--dokunma-hedef);
  padding: 0 6px;
  color: var(--text-secondary, var(--slate-500));
  text-decoration: none;
  border-radius: var(--radius-xs);
  transition:
    color var(--dur-fast) var(--ease-standard),
    background var(--dur-fast) var(--ease-standard);
}
.breadcrumb-link:hover {
  color: var(--primary-color, var(--accent));
  background: color-mix(in srgb, var(--slate-400) 14%, transparent);
}
.breadcrumb-home {
  font-size: var(--font-md);
}
.breadcrumb-sep {
  font-size: var(--font-xs);
  color: var(--text-muted, var(--slate-400));
  margin: 0 4px;
}
.breadcrumb-current {
  display: inline-block;
  min-height: var(--dokunma-hedef);
  line-height: var(--dokunma-hedef);
  padding: 0 6px;
  color: var(--text-primary);
  font-weight: 500;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  max-width: 240px;
}
</style>
