import { describe, it, expect, beforeEach } from 'vitest'
import { mount } from '@vue/test-utils'
import { nextTick } from 'vue'
import i18n from '../../i18n.js'
import tr from '../../locales/tr.json'
import GuncellemeNotlari from '../../components/GuncellemeNotlari.vue'

// main.js bu anahtara artik YAZMAZ (bakim icin 'raspel_bakim_surum' kullanir).
// Anahtar yalnizca changelog kapatildiginda yazilir; bu dosya o sozlesmeyi korur.
const ANAHTAR = 'raspel_gorulen_surum'
// Test ortaminda __APP_VERSION__ tanimli degil; bilesen yedek surumunu kullanir.
const YEDEK_SURUM = '1.17.0'

const AppDialogStub = {
  name: 'AppDialog',
  props: { visible: { type: Boolean, default: false } },
  emits: ['update:visible'],
  template: '<div v-if="visible" class="dialog"><slot /><slot name="footer" /></div>'
}

const ButtonStub = {
  name: 'Button',
  props: ['label', 'icon'],
  emits: ['click'],
  template: '<button class="kapat-btn" @click="$emit(\'click\')">{{ label }}</button>'
}

const mountNotlar = () =>
  mount(GuncellemeNotlari, {
    global: {
      plugins: [i18n],
      stubs: { AppDialog: AppDialogStub, Button: ButtonStub }
    }
  })

describe('GuncellemeNotlari.vue', () => {
  beforeEach(() => {
    localStorage.clear()
  })

  it('ilk kurulumda (anahtar yok) changelog gostermez ama baseline surumu yazar', async () => {
    const w = mountNotlar()
    await nextTick()

    expect(w.find('.dialog').exists()).toBe(false)
    expect(localStorage.getItem(ANAHTAR)).toBe(YEDEK_SURUM)
  })

  it('baseline yazildiktan sonra yeni surum gelince changelog acilir', async () => {
    // 1) Ilk kurulum: anahtar yok -> sessizce guncel surum baseline olarak yazilir.
    const ilk = mountNotlar()
    await nextTick()
    expect(ilk.find('.dialog').exists()).toBe(false)
    expect(localStorage.getItem(ANAHTAR)).toBe(YEDEK_SURUM)

    // 2) Daha eski bir surumden gelmis gibi anahtari geriye cekip yeniden mount.
    localStorage.setItem(ANAHTAR, '1.16.0')
    const w = mountNotlar()
    await nextTick()
    expect(w.find('.dialog').exists()).toBe(true)
  })

  it('eski surum kayitliysa changelog acilir ve guncel surum notlari listelenir', async () => {
    localStorage.setItem(ANAHTAR, '1.16.0')
    const w = mountNotlar()
    // onMounted -> goster=true; gorunum bir sonraki tick'te guncellenir.
    await nextTick()

    expect(w.find('.dialog').exists()).toBe(true)
    // Surum etiketi guncel surumu gosterir.
    expect(w.find('.surum-etiketi').text()).toBe('v' + YEDEK_SURUM)
    // Liste i18n'den geldigi gibi (tek tek) render edilir.
    for (const madde of tr.guncellemeNotlari.guncel) {
      expect(w.text()).toContain(madde)
    }
  })

  it('ayni surum kayitliysa changelog acilmaz', async () => {
    localStorage.setItem(ANAHTAR, YEDEK_SURUM)
    const w = mountNotlar()
    await nextTick()

    expect(w.find('.dialog').exists()).toBe(false)
  })

  it('kapatinca gorulen surumu yazar ve sonraki acilista tekrar gostermez', async () => {
    localStorage.setItem(ANAHTAR, '1.16.0')
    const w = mountNotlar()
    await nextTick()
    expect(w.find('.dialog').exists()).toBe(true)

    await w.find('.kapat-btn').trigger('click')
    await nextTick()

    expect(w.find('.dialog').exists()).toBe(false)
    expect(localStorage.getItem(ANAHTAR)).toBe(YEDEK_SURUM)

    // Ayni oturumda yeniden mount (ornek: sayfa yenileme) -> bir daha acilmaz.
    const w2 = mountNotlar()
    await nextTick()
    expect(w2.find('.dialog').exists()).toBe(false)
  })

  it('maske/X ile kapatma (visible=false) da anahtari yazar', async () => {
    localStorage.setItem(ANAHTAR, '1.16.0')
    const w = mountNotlar()
    await nextTick()
    expect(w.find('.dialog').exists()).toBe(true)

    w.findComponent(AppDialogStub).vm.$emit('update:visible', false)
    await nextTick()

    expect(localStorage.getItem(ANAHTAR)).toBe(YEDEK_SURUM)
  })
})
