import { vi, describe, it, expect, beforeEach } from 'vitest'

vi.mock('../client.js', () => ({
  apiClient: {
    get: vi.fn(() => Promise.resolve({ data: {} })),
    post: vi.fn(() => Promise.resolve({ data: {} })),
    put: vi.fn(() => Promise.resolve({ data: {} })),
    patch: vi.fn(() => Promise.resolve({ data: {} })),
    delete: vi.fn(() => Promise.resolve({ data: {} }))
  }
}))

import { apiClient } from '../client.js'
import { cariHesapAPI, faturaAPI, siparisAPI } from '../modules/ticaret.js'
import { stokAPI, depoAPI } from '../modules/stok.js'
import { personelAPI } from '../modules/ik.js'
import { bankaAPI, kasaAPI } from '../modules/finans.js'
import { subeAPI } from '../modules/kimlik.js'
import {
  sohbetAPI,
  sohbetOdaAPI,
  ajandaAPI,
  notAPI,
  projeAPI,
  onaySayilariAPI,
  sifreKasaAPI
} from '../modules/sistem.js'
import { belgeAPI } from '../modules/dosya.js'

const SESSIZ = { meta: { sessiz: true } }

describe('API modulleri — sessiz meta config destegi', () => {
  beforeEach(() => {
    apiClient.get.mockClear()
  })

  it('params alan metotlar config ile birlikte params korur', () => {
    faturaAPI.getAll({ size: 10 }, SESSIZ)
    expect(apiClient.get).toHaveBeenLastCalledWith('/faturalar', { meta: { sessiz: true }, params: { size: 10 } })

    cariHesapAPI.search('abc', SESSIZ)
    expect(apiClient.get).toHaveBeenLastCalledWith('/cari-hesaplar/search', {
      meta: { sessiz: true },
      params: { q: 'abc' }
    })

    stokAPI.ara('vida', SESSIZ)
    expect(apiClient.get).toHaveBeenLastCalledWith('/stoklar/ara', {
      meta: { sessiz: true },
      params: { q: 'vida' }
    })

    siparisAPI.getAll({ size: 100 }, SESSIZ)
    expect(apiClient.get).toHaveBeenLastCalledWith('/siparisler', {
      meta: { sessiz: true },
      params: { size: 100 }
    })

    personelAPI.getAll({ size: 100 }, SESSIZ)
    expect(apiClient.get).toHaveBeenLastCalledWith('/personel', {
      meta: { sessiz: true },
      params: { size: 100 }
    })

    depoAPI.getAll({ size: 100 }, SESSIZ)
    expect(apiClient.get).toHaveBeenLastCalledWith('/depolar', {
      meta: { sessiz: true },
      params: { size: 100 }
    })

    bankaAPI.getAll({ size: 100 }, SESSIZ)
    expect(apiClient.get).toHaveBeenLastCalledWith('/bankalar', {
      meta: { sessiz: true },
      params: { size: 100 }
    })

    kasaAPI.getAll({ size: 100 }, SESSIZ)
    expect(apiClient.get).toHaveBeenLastCalledWith('/kasalar', {
      meta: { sessiz: true },
      params: { size: 100 }
    })

    notAPI.getAll({ size: 100 }, SESSIZ)
    expect(apiClient.get).toHaveBeenLastCalledWith('/notlar', {
      meta: { sessiz: true },
      params: { size: 100 }
    })

    projeAPI.getAll({ size: 100 }, SESSIZ)
    expect(apiClient.get).toHaveBeenLastCalledWith('/projeler', {
      meta: { sessiz: true },
      params: { size: 100 }
    })

    belgeAPI.tumBelgeler(undefined, SESSIZ)
    expect(apiClient.get).toHaveBeenLastCalledWith('/belgeler', { meta: { sessiz: true }, params: undefined })
  })

  it('config almayan cagrilar eski sekli korur', () => {
    stokAPI.ara('un')
    expect(apiClient.get).toHaveBeenLastCalledWith('/stoklar/ara', { params: { q: 'un' } })

    faturaAPI.getAll({ size: 5 })
    expect(apiClient.get).toHaveBeenLastCalledWith('/faturalar', { params: { size: 5 } })

    subeAPI.getAll()
    expect(apiClient.get).toHaveBeenLastCalledWith('/subeler', {})
  })

  it('params almadan config alan uclar dogru aktarilir', () => {
    sohbetAPI.okunmamis(SESSIZ)
    expect(apiClient.get).toHaveBeenLastCalledWith('/sohbet/okunmamis', SESSIZ)

    sohbetOdaAPI.odalar(SESSIZ)
    expect(apiClient.get).toHaveBeenLastCalledWith('/sohbet/odalar', SESSIZ)

    ajandaAPI.gorevler(SESSIZ)
    expect(apiClient.get).toHaveBeenLastCalledWith('/ajanda/tasks', SESSIZ)

    onaySayilariAPI.get(SESSIZ)
    expect(apiClient.get).toHaveBeenLastCalledWith('/onay-sayilari', SESSIZ)

    sifreKasaAPI.ozet(SESSIZ)
    expect(apiClient.get).toHaveBeenLastCalledWith('/sifre-kasa/ozet', SESSIZ)

    subeAPI.getAll({ size: 100 }, SESSIZ)
    expect(apiClient.get).toHaveBeenLastCalledWith('/subeler', {
      meta: { sessiz: true },
      params: { size: 100 }
    })
  })

  it('tum metotlar config olmadan da cagrilabilir', () => {
    for (const cagri of [
      () => cariHesapAPI.search('a'),
      () => faturaAPI.getAll({}),
      () => siparisAPI.getAll({}),
      () => stokAPI.ara('a'),
      () => depoAPI.getAll({}),
      () => personelAPI.getAll({}),
      () => bankaAPI.getAll({}),
      () => kasaAPI.getAll({}),
      () => subeAPI.getAll(),
      () => sohbetAPI.okunmamis(),
      () => sohbetOdaAPI.odalar(),
      () => ajandaAPI.gorevler(),
      () => notAPI.getAll({}),
      () => projeAPI.getAll({}),
      () => onaySayilariAPI.get(),
      () => sifreKasaAPI.ozet(),
      () => belgeAPI.tumBelgeler()
    ]) {
      expect(cagri()).toBeDefined()
    }
  })
})
