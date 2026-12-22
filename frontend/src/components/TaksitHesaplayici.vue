<template>
  <AppDialog
    :visible="visible"
    :header="$t('taksitHesaplayici.title')"
    :modal="false"
    size="xs"
    :draggable="true"
    :closable="true"
    @update:visible="$emit('update:visible', $event)"
  >
    <div class="taksit-form">
      <div class="form-satir">
        <label>{{ $t('taksitHesaplayici.tutar') }}</label><InputNumber
          v-model="tutar"
          :min="0"
          class="w-full"
        />
      </div>
      <div class="form-satir">
        <label>{{ $t('taksitHesaplayici.taksitSayisi') }}</label><Select
          v-model="taksit"
          :options="taksitler"
          class="w-full"
        />
      </div>
      <div class="form-satir">
        <label>{{ $t('taksitHesaplayici.faizOrani') }}</label><InputNumber
          v-model="faiz"
          :min="0"
          :max="100"
          class="w-full"
        />
      </div>
      <DataTable
        :value="plan"
        size="small"
        class="mt-3"
      >
        <template #empty>
          <EmptyState />
        </template>
        <Column
          field="ay"
          :header="$t('taksitHesaplayici.ay')"
          style="width: 50px"
        />
        <Column
          field="taksit"
          :header="$t('taksitHesaplayici.taksit')"
        >
          <template #body="s">
            {{ format(s.data.taksit) }}
          </template>
        </Column>
        <Column
          field="kalan"
          :header="$t('taksitHesaplayici.kalan')"
        >
          <template #body="s">
            {{ format(s.data.kalan) }}
          </template>
        </Column>
      </DataTable>
      <div class="taksit-ozet">
        <div class="ozet-satir">
          <span>{{ $t('taksitHesaplayici.aylikTaksit') }}</span>
          <strong>{{ format(aylikTaksit) }}</strong>
        </div>
        <div class="ozet-satir">
          <span>{{ $t('taksitHesaplayici.toplamOdeme') }}</span>
          <strong>{{ format(toplam) }}</strong>
        </div>
        <div class="ozet-satir">
          <span>{{ $t('taksitHesaplayici.toplamFaiz') }}</span>
          <strong class="faiz">{{ format(toplamFaiz) }}</strong>
        </div>
      </div>
    </div>
  </AppDialog>
</template>

<script setup>
import { ref, computed } from 'vue'
import AppDialog from './AppDialog.vue'
defineProps({ visible: Boolean })
defineEmits(['update:visible'])

const tutar = ref(10000)
const taksit = ref(6)
const faiz = ref(2)
const taksitler = [2, 3, 4, 5, 6, 9, 12, 18, 24]

const plan = computed(() => {
  const t = tutar.value || 0
  const n = taksit.value
  const r = (faiz.value || 0) / 100
  const aylik = r > 0 ? (t * r) / (1 - Math.pow(1 + r, -n)) : t / n
  const p = []
  let kalan = t
  for (let i = 1; i <= n; i++) {
    kalan -= aylik - kalan * r
    p.push({ ay: i, taksit: aylik, kalan: Math.max(0, kalan) })
  }
  return p
})
const toplam = computed(() => plan.value.reduce((s, p) => s + p.taksit, 0))
const toplamFaiz = computed(() => toplam.value - (tutar.value || 0))
const aylikTaksit = computed(() => (plan.value.length ? plan.value[0].taksit : 0))
const format = (v) => new Intl.NumberFormat('tr-TR', { style: 'currency', currency: 'TRY' }).format(v)
</script>

<style scoped>
.taksit-form {
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.form-satir label {
  display: block;
  font-size: var(--font-md);
  color: var(--text-secondary);
  margin-bottom: 4px;
}
.taksit-ozet {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: 12px 14px;
  background: var(--bg-secondary);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
}
.ozet-satir {
  display: flex;
  justify-content: space-between;
  font-size: var(--font-lg);
  color: var(--text-secondary);
}
.ozet-satir strong {
  color: var(--text-primary);
  font-family: monospace;
}
.ozet-satir .faiz {
  color: var(--amber-500);
}
</style>
