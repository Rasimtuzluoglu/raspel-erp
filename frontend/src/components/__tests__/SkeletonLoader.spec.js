import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import SkeletonLoader from '../SkeletonLoader.vue'

describe('SkeletonLoader', () => {
  it('tek kok elemana sahiptir; ebeveynden gelen class kaybolmaz', () => {
    const Sarmalayici = {
      components: { SkeletonLoader },
      template: '<SkeletonLoader class="tablo-iskelet" :count="3" height="44px" />'
    }
    const w = mount(Sarmalayici, {
      global: { stubs: { Skeleton: true } }
    })
    const kok = w.find('.skeleton-loader')
    expect(kok.exists()).toBe(true)
    expect(kok.classes()).toContain('tablo-iskelet')
    expect(w.findAll('.skeleton-item')).toHaveLength(3)
  })
})
