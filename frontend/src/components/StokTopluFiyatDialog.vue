<template>
  <AppDialog
    v-model:visible="visible"
    :modal="true"
    size="sm"
  >
    <template #header>
      <div class="dialog-baslik">
        <i class="pi pi-dollar" />
        <span>{{ $t('cmp.topluFiyatHeader') }}</span>
      </div>
    </template>
    <div class="toplu-form">
      <div class="form-grup">
        <label>{{ $t('stoklar.islemYonu') }}</label>
        <Dropdown
          v-model="yon"
          :options="['ARTIR', 'AZALT']"
          class="w-full"
        />
      </div>
      <div class="form-grup">
        <label>{{ $t('stoklar.oranYuzde') }}</label>
        <InputNumber
          v-model="oran"
          :min="0"
          :max="100"
          :min-fraction-digits="1"
          class="w-full"
        />
      </div>
      <div class="form-grup">
        <label>{{ $t('stoklar.kategoriFiltreOps') }}</label>
        <InputText
          v-model="kategori"
          :placeholder="$t('cmp.tumKategoriler')"
          class="w-full"
        />
      </div>
      <div class="form-grup">
        <label>{{ $t('stoklar.stokGrubuFiltreOps') }}</label>
        <AutoComplete
          v-model="stokGrubu"
          :suggestions="gruplar"
          :placeholder="$t('cmp.tumGruplar')"
          dropdown
          class="w-full"
          input-class="w-full"
        />
      </div>
    </div>
    <template #footer>
      <Button
        :label="$t('common.cancel')"
        icon="pi pi-times"
        class="p-button-text"
        @click="visible = false"
      />
      <Button
        :label="$t('common.apply')"
        icon="pi pi-check"
        :loading="loading"
        @click="$emit('uygula')"
      />
    </template>
  </AppDialog>
</template>

<script setup>
import AppDialog from './AppDialog.vue'

defineProps({
  loading: { type: Boolean, default: false },
  gruplar: { type: Array, default: () => [] }
})

defineEmits(['uygula'])

const visible = defineModel('visible', { type: Boolean, default: false })
const yon = defineModel('yon', { type: String, default: 'ARTIR' })
const oran = defineModel('oran', { type: Number, default: 0 })
const kategori = defineModel('kategori', { type: String, default: '' })
const stokGrubu = defineModel('stokGrubu', { type: String, default: '' })
</script>

<style scoped>
.toplu-form {
  display: flex;
  flex-direction: column;
}
.dialog-baslik {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 700;
  font-size: var(--font-15);
}
.dialog-baslik i {
  color: var(--accent-text);
}
.form-grup {
  margin-bottom: 18px;
}
.form-grup label {
  display: block;
  margin-bottom: 6px;
  font-weight: 600;
  color: var(--text-secondary);
  font-size: var(--font-xs);
}
</style>
