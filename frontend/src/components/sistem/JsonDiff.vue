<template>
  <div class="sm-diff">
    <table
      v-if="satirlar.length"
      class="sm-tablo sm-diff-tablo"
    >
      <thead>
        <tr>
          <th scope="col">
            {{ t('sistem.alan.alan__alan') }}
          </th>
          <th scope="col">
            {{ t('sistem.alan.eski') }}
          </th>
          <th scope="col">
            {{ t('sistem.alan.yeni') }}
          </th>
        </tr>
      </thead>
      <tbody>
        <tr
          v-for="satir in satirlar"
          :key="satir.alan"
          :class="{ 'sm-diff-degisdi': satir.degisti }"
        >
          <td class="sm-diff-alan">
            {{ satir.alan }}
            <i
              v-if="satir.hassas"
              class="pi pi-lock"
              :title="t('sistem.alan.gizli')"
              aria-hidden="true"
            />
          </td>
          <td class="sm-diff-eski">
            {{ satir.eski }}
          </td>
          <td class="sm-diff-yeni">
            {{ satir.yeni }}
          </td>
        </tr>
      </tbody>
    </table>
    <p
      v-else
      class="sm-bos-yazi"
    >
      {{ t('sistem.alan.farkYok') }}
    </p>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { alanDiffOlustur } from './sistemYardimci.js'

const props = defineProps({
  eski: { type: [Object, Array, String, Number, Boolean], default: null },
  yeni: { type: [Object, Array, String, Number, Boolean], default: null },
  degisenAlanlar: { type: [Array, String, Object], default: null },
  sadeceDegisen: { type: Boolean, default: true }
})

const { t } = useI18n()

const satirlar = computed(() => {
  const tumu = alanDiffOlustur(props.eski, props.yeni, props.degisenAlanlar)
  if (props.sadeceDegisen && tumu.length > 1) {
    const degisenler = tumu.filter((s) => s.degisti)
    return degisenler.length ? degisenler : tumu
  }
  return tumu
})
</script>
