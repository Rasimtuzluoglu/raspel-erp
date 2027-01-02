import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { nextTick } from 'vue'
import i18n from '../../../i18n.js'

const leaflet = vi.hoisted(() => {
  const state = { maps: [], markers: [], tileLayers: [], layerGroups: [], divIcons: [] }
  const attributionControl = { addTo: vi.fn(() => attributionControl) }
  const L = {
    control: {
      attribution: vi.fn((opts) => {
        state.attributionOpts = opts
        return attributionControl
      })
    },
    map: vi.fn((el, opts) => {
      const m = {
        el,
        opts,
        setView: vi.fn(),
        fitBounds: vi.fn(),
        getZoom: vi.fn(() => 12),
        invalidateSize: vi.fn(),
        remove: vi.fn()
      }
      state.maps.push(m)
      return m
    }),
    tileLayer: vi.fn((url, opts) => {
      const t = { url, opts, addTo: vi.fn(() => t) }
      state.tileLayers.push(t)
      return t
    }),
    layerGroup: vi.fn(() => {
      const g = { addTo: vi.fn(() => g) }
      state.layerGroups.push(g)
      return g
    }),
    divIcon: vi.fn((opts) => {
      state.divIcons.push(opts)
      return opts
    }),
    marker: vi.fn((latlng, opts) => {
      const handlers = {}
      const el = document.createElement('div')
      const m = {
        latlng,
        opts,
        el,
        handlers,
        popupContent: null,
        addTo: vi.fn(() => m),
        bindPopup: vi.fn((content) => {
          m.popupContent = content
          return m
        }),
        on: vi.fn((olay, cb) => {
          handlers[olay] = cb
          return m
        }),
        getElement: vi.fn(() => el),
        setLatLng: vi.fn((v) => {
          m.latlng = v
        }),
        setIcon: vi.fn((icon) => {
          m.opts.icon = icon
          m.iconSayisi = (m.iconSayisi || 0) + 1
        }),
        setPopupContent: vi.fn((content) => {
          m.popupContent = content
        }),
        setZIndexOffset: vi.fn(),
        openPopup: vi.fn(() => {
          m.popupAcildi = true
        }),
        remove: vi.fn()
      }
      state.markers.push(m)
      return m
    })
  }
  return { state, L }
})

vi.mock('leaflet', () => ({ default: leaflet.L }))

import SahaHarita from '../SahaHarita.vue'

const noktalar = () => [
  {
    id: 1,
    adSoyad: 'Ali Veli',
    enlem: 41.0082,
    boylam: 28.9784,
    durum: 'hareket',
    rozetMetni: '34 ABC 123',
    telefon: '0500 111 22 33',
    durumEtiketi: 'Hareket ediyor',
    guncellemeMetni: '10 sn önce',
    teslimatMetni: 'FTR-1 · Yolda · Acme',
    erisimEtiketi: 'Ali Veli · Hareket ediyor'
  },
  {
    id: 2,
    adSoyad: '<img src=x onerror=alert(1)>',
    enlem: 41.01,
    boylam: 28.98,
    durum: 'durdu',
    rozetMetni: 'Saha Personeli',
    durumEtiketi: 'Durdu'
  }
]

let wrapper = null
let gozlem
const orijinalRO = window.ResizeObserver
let roCallback = null

beforeEach(() => {
  leaflet.state.maps.length = 0
  leaflet.state.markers.length = 0
  leaflet.state.tileLayers.length = 0
  leaflet.state.layerGroups.length = 0
  leaflet.state.divIcons.length = 0
  leaflet.L.map.mockClear()
  leaflet.L.control.attribution.mockClear()
  leaflet.L.tileLayer.mockClear()
  leaflet.L.layerGroup.mockClear()
  leaflet.L.divIcon.mockClear()
  leaflet.L.marker.mockClear()
  gozlem = { observe: vi.fn(), disconnect: vi.fn() }
  window.ResizeObserver = class {
    constructor(cb) {
      roCallback = cb
    }
    observe(el) {
      gozlem.observe(el)
    }
    disconnect() {
      gozlem.disconnect()
    }
  }
})

afterEach(() => {
  wrapper?.unmount()
  wrapper = null
  window.ResizeObserver = orijinalRO
  vi.restoreAllMocks()
})

const kur = async (props = { noktalar: noktalar(), seciliId: null }) => {
  wrapper = mount(SahaHarita, {
    props,
    global: { plugins: [i18n] }
  })
  await nextTick()
  await flushPromises()
  return wrapper
}

describe('SahaHarita (Leaflet)', () => {
  it('haritayı OSM karoları ve zorunlu atıfla başlatır, geçerli noktalar için marker oluşturur', async () => {
    wrapper = await kur()

    expect(leaflet.L.map).toHaveBeenCalledTimes(1)
    expect(leaflet.L.tileLayer).toHaveBeenCalledWith(
      'https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png',
      expect.objectContaining({ attribution: expect.stringContaining('OpenStreetMap') })
    )
    expect(leaflet.state.tileLayers[0].opts.attribution).toContain('© OpenStreetMap')
    expect(leaflet.L.control.attribution).toHaveBeenCalledWith({ prefix: false })
    expect(leaflet.state.attributionOpts).toEqual({ prefix: false })
    expect(leaflet.L.marker).toHaveBeenCalledTimes(2)
    expect(leaflet.L.marker.mock.calls[0][0]).toEqual([41.0082, 28.9784])
    expect(leaflet.state.divIcons[0].className).toContain('saha-harita-marker--hareket')
    expect(leaflet.state.divIcons[1].className).toContain('saha-harita-marker--durdu')
    expect(leaflet.state.maps[0].fitBounds).toHaveBeenCalledTimes(1)

    const el = leaflet.state.markers[0].el
    expect(el.getAttribute('aria-label')).toBe('Ali Veli · Hareket ediyor')
    expect(gozlem.observe).toHaveBeenCalled()

    roCallback?.()
    expect(leaflet.state.maps[0].invalidateSize).toHaveBeenCalled()
  })

  it('geçersiz koordinatlı noktalar için marker oluşturmaz', async () => {
    await kur({ noktalar: [{ id: 9, enlem: null, boylam: 29 }, { id: 10, enlem: 41, boylam: undefined }] })
    expect(leaflet.L.marker).not.toHaveBeenCalled()
    expect(leaflet.state.maps[0].fitBounds).not.toHaveBeenCalled()
  })

  it('marker tıklaması seçim olayını yayınlar', async () => {
    wrapper = await kur()
    leaflet.state.markers[0].handlers.click()
    expect(wrapper.emitted('sec')).toBeTruthy()
    expect(wrapper.emitted('sec')[0]).toEqual([1])
  })

  it('popup içeriği güvenli DOM ile oluşturulur (kullanıcı verisi HTML olarak yorumlanmaz)', async () => {
    await kur()
    const popup = leaflet.state.markers[1].popupContent
    expect(popup).toBeInstanceOf(HTMLElement)
    expect(popup.querySelectorAll('img')).toHaveLength(0)
    expect(popup.textContent).toContain('<img src=x onerror=alert(1)>')
    expect(popup.innerHTML).not.toContain('<img')
    expect(leaflet.state.markers[0].popupContent.textContent).toContain('Ali Veli')
    expect(leaflet.state.markers[0].popupContent.textContent).toContain('FTR-1 · Yolda · Acme')
  })

  it('seçili noktada haritayı odaklar, popup açar ve markerı vurgular', async () => {
    wrapper = await kur()
    await wrapper.setProps({ seciliId: 1 })
    await nextTick()

    const map = leaflet.state.maps[0]
    expect(map.setView).toHaveBeenCalledWith([41.0082, 28.9784], 14, { animate: false })
    const marker = leaflet.state.markers[0]
    expect(marker.openPopup).toHaveBeenCalled()
    expect(marker.setIcon).toHaveBeenCalled()
    const sonIkon = leaflet.state.divIcons[leaflet.state.divIcons.length - 1]
    expect(sonIkon.className).toContain('saha-harita-marker--secili')
    expect(marker.setZIndexOffset).toHaveBeenCalledWith(1000)
  })

  it('nokta listesi değişince markerları günceller ve kaldırılanları siler', async () => {
    wrapper = await kur()
    const ilkMarker = leaflet.state.markers[0]
    await wrapper.setProps({
      noktalar: [
        { ...noktalar()[0], enlem: 41.02, hiz: 0, durum: 'durdu' },
        { id: 3, adSoyad: 'Yeni Kişi', enlem: 40.9, boylam: 29.1, durum: 'hareket' }
      ]
    })
    await nextTick()

    expect(ilkMarker.setLatLng).toHaveBeenCalledWith([41.02, 28.9784])
    expect(leaflet.state.markers[1].remove).toHaveBeenCalled()
    expect(leaflet.L.marker).toHaveBeenCalledTimes(3)
  })

  it('unmount olunca haritayı, markerları ve ResizeObserver izlemeyi temizler', async () => {
    wrapper = await kur()
    const map = leaflet.state.maps[0]
    wrapper.unmount()
    wrapper = null

    expect(leaflet.state.markers[0].remove).toHaveBeenCalled()
    expect(map.remove).toHaveBeenCalled()
    expect(gozlem.disconnect).toHaveBeenCalled()
  })

  it('harita kapsayıcısı erişilebilir aria-label taşır', async () => {
    wrapper = await kur()
    const el = wrapper.get('[data-test="saha-harita"]')
    expect(el.attributes('aria-label')).toBe('Canlı saha haritası')
  })
})
