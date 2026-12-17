<template>
  <!-- Tek kok: ebeveynden gelen class/attr'lar (ör. `tablo-iskelet`)
       kaybolmadan kok elemana uygulanir; Vue "extraneous attrs" uyarisi olmaz. -->
  <div class="skeleton-loader">
    <div
      v-for="i in count"
      :key="i"
      class="skeleton-item"
    >
      <Skeleton
        :width="width"
        :height="height"
        :border-radius="borderRadius"
      />
    </div>
  </div>
</template>

<script setup>
import Skeleton from 'primevue/skeleton'

defineProps({
  width: { type: String, default: '100%' },
  height: { type: String, default: '20px' },
  count: { type: Number, default: 1 },
  borderRadius: { type: String, default: 'var(--radius-md, 10px)' }
})
</script>

<style scoped>
.skeleton-item + .skeleton-item {
  margin-top: 12px;
}
</style>
