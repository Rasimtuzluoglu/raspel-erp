import { describe, it, expect, beforeEach, afterEach, vi } from 'vitest'
import { setActivePinia, createPinia } from 'pinia'

describe('useChartTema', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    localStorage.clear()
    document.documentElement.setAttribute('data-theme', 'dark')
    document.documentElement.style.setProperty('--text-secondary', '#cbd5e1')
    document.documentElement.style.setProperty('--text-primary', '#f8fafc')
    document.documentElement.style.setProperty('--bg-card', '#141b26')
    document.documentElement.style.setProperty('--border', 'rgba(148, 163, 184, 0.18)')
  })

  afterEach(() => {
    document.documentElement.style.removeProperty('--text-primary')
    document.documentElement.style.removeProperty('--bg-card')
  })

  it('CSS degiskenlerinden tema renklerini okur', async () => {
    const { useChartTema } = await import('../useChartTema.js')
    const { palet } = useChartTema()
    expect(palet.value.metin).toBe('#cbd5e1')
    expect(palet.value.metinBirincil).toBe('#f8fafc')
    expect(palet.value.yuzey).toBe('#141b26')
    expect(palet.value.izgara).toContain('148')
    expect(typeof palet.value.vurgu).toBe('string')
  })

  it('lejant renkli ve noktali secenek uretir', async () => {
    const { useChartTema } = await import('../useChartTema.js')
    const { lejant } = useChartTema()
    const l = lejant()
    expect(l.position).toBe('bottom')
    expect(l.labels.color).toBe('#cbd5e1')
    expect(l.labels.usePointStyle).toBe(true)
  })

  it('tema duyarli renk, seri ve durum paletini dondurur', async () => {
    document.documentElement.style.setProperty('--success', '#11aa11')
    document.documentElement.style.setProperty('--accent', '#00aaaa')
    const { useChartTema } = await import('../useChartTema.js')
    const { renkler, seri, durumRenkleri } = useChartTema()
    expect(renkler.value.yesil).toBe('#11aa11')
    expect(renkler.value.teal).toBe('#00aaaa')
    expect(seri.value).toHaveLength(7)
    expect(durumRenkleri.value.basarili).toBe('#11aa11')
    document.documentElement.style.removeProperty('--success')
    document.documentElement.style.removeProperty('--accent')
  })

  it('CSS degiskeni yoksa varsayilana duser', async () => {
    vi.resetModules()
    document.documentElement.style.removeProperty('--text-secondary')
    document.documentElement.style.removeProperty('--border')
    const { useChartTema } = await import('../useChartTema.js')
    const { palet } = useChartTema()
    expect(palet.value.metin).toBe('#94a3b8')
    expect(palet.value.izgara).toContain('148')
  })
})
