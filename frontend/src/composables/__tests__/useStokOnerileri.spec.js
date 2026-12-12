import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { useStokOnerileri } from '../useStokOnerileri.js'

// PrimeVue farklı bileşenleri farklı olay şekilleri yayıyor:
//   Select  -> { originalEvent, value }
//   Dropdown-> { filter }
//   AutoComplete -> { query }
// Hepsi aynı sorguya çözülmeli; `[object Object]` sunucuya gitmemeli.
vi.mock('../../api/index.js', () => ({
  stokAPI: { ara: vi.fn().mockResolvedValue({ data: [{ id: 1, ad: 'Ürün' }] }) }
}))

import { stokAPI } from '../../api/index.js'

describe('useStokOnerileri — olay şekilleri', () => {
  beforeEach(() => {
    vi.useFakeTimers()
    stokAPI.ara.mockClear()
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  const bekle = async () => {
    vi.advanceTimersByTime(300)
    await Promise.resolve()
    await Promise.resolve()
  }

  it('Select olayındaki value alanını sorgu olarak kullanır', async () => {
    const { ara } = useStokOnerileri({ gecikmeMs: 100 })
    ara({ originalEvent: {}, value: 'un' })
    await bekle()
    expect(stokAPI.ara).toHaveBeenCalledWith('un')
  })

  it('Dropdown filter alanını destekler', async () => {
    const { ara } = useStokOnerileri({ gecikmeMs: 100 })
    ara({ filter: 'vida' })
    await bekle()
    expect(stokAPI.ara).toHaveBeenCalledWith('vida')
  })

  it('AutoComplete query alanını destekler', async () => {
    const { ara } = useStokOnerileri({ gecikmeMs: 100 })
    ara({ query: 'civata' })
    await bekle()
    expect(stokAPI.ara).toHaveBeenCalledWith('civata')
  })

  it('düz metin olayını destekler ve [object Object] göndermez', async () => {
    const { ara } = useStokOnerileri({ gecikmeMs: 100 })
    ara('somun')
    await bekle()
    expect(stokAPI.ara).toHaveBeenCalledWith('somun')
    expect(stokAPI.ara).not.toHaveBeenCalledWith('[object Object]')
  })
})
