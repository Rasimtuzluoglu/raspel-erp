import { describe, it, expect } from 'vitest'
import { topluEtiketKalemleri } from '../../utils/etiketKalemleri.js'

describe('topluEtiketKalemleri (toplu etiket ek barkod secimi)', () => {
  it('tek urunde secilen ek barkodu kaleme ekler', () => {
    expect(topluEtiketKalemleri([{ id: 4 }], 2, '8690009')).toEqual([
      { stokId: 4, adet: 2, barkod: '8690009' }
    ])
  })

  it('tek urunde secim yoksa barkod alani gonderilmez (birincil kullanilir)', () => {
    const kalemler = topluEtiketKalemleri([{ id: 4 }], 1, '')
    expect(kalemler).toEqual([{ stokId: 4, adet: 1 }])
    expect('barkod' in kalemler[0]).toBe(false)
  })

  it('coklu secimde secim gonderilse bile barkod eklenmez', () => {
    expect(topluEtiketKalemleri([{ id: 4 }, { id: 5 }], 1, '8690009')).toEqual([
      { stokId: 4, adet: 1 },
      { stokId: 5, adet: 1 }
    ])
  })

  it('bos listede bos dizi doner', () => {
    expect(topluEtiketKalemleri(null, 1, '8690009')).toEqual([])
  })
})
