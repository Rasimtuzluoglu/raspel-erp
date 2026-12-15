import { describe, it, expect, vi, afterEach } from 'vitest'
import { defineComponent, h, nextTick } from 'vue'
import { mount } from '@vue/test-utils'
import { useSayacSayi } from '../dashboard/kokpit/useSayacSayi.js'

const SayacBileseni = defineComponent({
  props: {
    deger: { type: [Number, String], default: null },
    aninda: { type: Boolean, default: null }
  },
  setup(props) {
    const { gorunen } = useSayacSayi(() => props.deger, { sure: 500, aninda: props.aninda })
    return () => h('span', gorunen.value === null || gorunen.value === undefined ? '' : String(gorunen.value))
  }
})

const orijinalRaf = window.requestAnimationFrame
const orijinalCaf = window.cancelAnimationFrame

afterEach(() => {
  window.requestAnimationFrame = orijinalRaf
  window.cancelAnimationFrame = orijinalCaf
  vi.restoreAllMocks()
})

describe('useSayacSayi', () => {
  it('aninda modda hedef degere gecikmesiz ulasir', () => {
    const wrapper = mount(SayacBileseni, { props: { deger: 500, aninda: true } })
    expect(wrapper.text()).toBe('500')

    return wrapper.setProps({ deger: 1250 }).then(() => {
      expect(wrapper.text()).toBe('1250')
    })
  })

  it('animasyonda zamanla hedefe yaklasir ve tam hedefle biter', async () => {
    const kuyruk = []
    window.requestAnimationFrame = (cb) => {
      kuyruk.push(cb)
      return kuyruk.length
    }
    window.cancelAnimationFrame = () => {}

    const wrapper = mount(SayacBileseni, { props: { deger: 100, aninda: false } })
    expect(wrapper.text()).toBe('0')
    expect(kuyruk.length).toBe(1)

    kuyruk.shift()(0)
    expect(kuyruk.length).toBe(1)
    kuyruk.shift()(250)
    await nextTick()
    const ara = Number(wrapper.text())
    expect(ara).toBeGreaterThan(0)
    expect(ara).toBeLessThan(100)
    expect(kuyruk.length).toBe(1)

    kuyruk.shift()(500)
    await nextTick()
    expect(wrapper.text()).toBe('100')
    expect(kuyruk.length).toBe(0)
  })

  it('null veya sayisal olmayan degerde bos kalir', () => {
    const wrapper = mount(SayacBileseni, { props: { deger: null, aninda: true } })
    expect(wrapper.text()).toBe('')
  })
})
