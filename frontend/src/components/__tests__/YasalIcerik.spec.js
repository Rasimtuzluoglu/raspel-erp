import { describe, it, expect, afterEach } from 'vitest'
import { mount } from '@vue/test-utils'
import { nextTick } from 'vue'
import YasalIcerik from '../YasalIcerik.vue'

/**
 * YASAL ICERIK — arama filtresi ve yazdirma iliskisi.
 *
 * Kural: ekran filtresi yalnizca EKRANDA gizler; yazdirmada belgenin TAMAMI
 * basilir. Bu yuzden tum maddeler her zaman DOM'dadir, eslesmeyenler
 * `.arama-disi` sinifi ile saklanir. Boylece ekranda kalmis bir arama yuzunden
 * hukuki metinden madde eksik cikmaz.
 */

let wrapper = null

const stubs = {
  IconField: { template: '<div><slot /></div>' },
  InputIcon: { template: '<i />' },
  InputText: {
    name: 'InputText',
    props: ['modelValue', 'placeholder'],
    emits: ['update:modelValue'],
    template:
      '<input class="arama" :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value)" />'
  },
  Button: {
    name: 'Button',
    props: ['label'],
    template: '<button @click="$emit(\'click\')">{{ label }}</button>'
  }
}

const maddeler = [
  { id: 1, baslik: 'Amac', kategori: 'Genel', icerik: 'Birinci madde metni.', ipucu: '' },
  { id: 2, baslik: 'Kapsam', kategori: 'Genel', icerik: 'Ikinci madde metni.', ipucu: '' },
  { id: 3, baslik: 'Veri Guvenligi', kategori: 'Teknik', icerik: 'Ucuncu madde metni.', ipucu: '' }
]

const kur = () => {
  wrapper = mount(YasalIcerik, {
    props: {
      kod: 'test',
      maddeler,
      heroBaslik: 'Baslik',
      sonGuncelleme: 'Son guncelleme',
      aramaPlaceholder: 'Ara',
      icindekiler: 'Icindekiler',
      bulunamadi: 'Bulunamadi',
      filtreTemizle: 'Temizle'
    },
    global: { stubs }
  })
  return wrapper
}

afterEach(() => {
  wrapper?.unmount()
  wrapper = null
})

describe('YasalIcerik — arama filtresi', () => {
  it('eslesmeyen maddeler ekranda gizlenir ama DOM`da KALIR', async () => {
    const w = kur()
    expect(w.findAll('.madde-card').length).toBe(3)
    expect(w.findAll('.madde-card.arama-disi').length).toBe(0)

    await w.find('input.arama').setValue('kapsam')
    await nextTick()

    // 3 kart da DOM'da (yazdirmada tamami basilacak), 2'si gizli.
    expect(w.findAll('.madde-card').length).toBe(3)
    expect(w.findAll('.madde-card.arama-disi').length).toBe(2)
    expect(w.find('.madde-card:not(.arama-disi)').text()).toContain('Kapsam')
  })

  it('icindekiler de tum maddeleri numaralar (filtrede numara kaymaz)', async () => {
    const w = kur()
    await w.find('input.arama').setValue('veri')
    await nextTick()

    const toc = w.findAll('.toc-item')
    expect(toc.length).toBe(3)
    expect(toc[2].attributes('href')).toBe('#section-test-3')
    expect(toc[2].text()).toContain('3')
    // Yalnizca eslesen gorsel olarak gorunur.
    expect(toc.filter((t) => t.classes('arama-disi')).length).toBe(2)
  })

  it('hicbir sonuc yoksa bos durum gosterilir', async () => {
    const w = kur()
    await w.find('input.arama').setValue('zzz')
    await nextTick()
    expect(w.find('.no-results').exists()).toBe(true)
    // Kartlar yine de DOM'da: yazdirmada tam belge basilir.
    expect(w.findAll('.madde-card').length).toBe(3)
  })
})
