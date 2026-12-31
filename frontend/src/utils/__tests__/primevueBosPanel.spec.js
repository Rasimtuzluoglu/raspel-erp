import { describe, it, expect, afterEach } from 'vitest'
import { mount } from '@vue/test-utils'
import PrimeVue from 'primevue/config'
import Select from 'primevue/select'
import { pvTr, pvEn } from '../primevueLocales.js'

/**
 * Secenek listesi bos olan Select acildiginda PrimeVue `emptyMessage` metnini
 * gosterir. Dil paketinde bu anahtar tanimli olmazsa bos satir ince bir seride
 * dusuyordu; paket ve stil bu davranisi garanti eder.
 */
const kur = (locale) =>
  mount(Select, {
    attachTo: document.body,
    props: {
      modelValue: null,
      options: [],
      optionLabel: 'label',
      optionValue: 'value'
    },
    global: {
      plugins: [[PrimeVue, { locale }]]
    }
  })

afterEach(() => {
  document.body.innerHTML = ''
})

describe('Select bos panel mesaji', () => {
  it('tr paketiyle "Kayıt bulunamadı" gosterir', async () => {
    const w = kur(pvTr)
    await w.vm.show()
    await w.vm.$nextTick()
    const bos = document.body.querySelector('.p-select-empty-message')
    const metin = document.body.textContent
    expect(metin).toContain('Kayıt bulunamadı')
    // Tema yuklu olmadigi icin cx sinifi uretilmeyebilir; olsa da dogru metin.
    if (bos) expect(bos.textContent).toContain('Kayıt bulunamadı')
    w.unmount()
  })

  it('en paketiyle "No records found" gosterir', async () => {
    const w = kur(pvEn)
    await w.vm.show()
    await w.vm.$nextTick()
    expect(document.body.textContent).toContain('No records found')
    w.unmount()
  })
})
