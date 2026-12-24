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
import {
  sistemAuditAPI,
  sistemGuvenlikAPI,
  islemOnayAPI,
  sistemRiskAPI,
  sistemSaglikAPI,
  sistemHataAPI,
  sistemYedeklemeAPI,
  sistemGuncellemeAPI
} from '../modules/sistemMerkezi.js'

describe('sistemMerkezi API modulu', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('denetim uclari dogru path ve parametrelerle cagrilir', () => {
    sistemAuditAPI.olaylar({ page: 1, size: 50, riskli: true })
    expect(apiClient.get).toHaveBeenCalledWith('/sistem/audit', { params: { page: 1, size: 50, riskli: true } })
    sistemAuditAPI.olay(12)
    expect(apiClient.get).toHaveBeenLastCalledWith('/sistem/audit/12')
    sistemAuditAPI.iz('corr/1 2')
    expect(apiClient.get).toHaveBeenLastCalledWith('/sistem/audit/iz/corr%2F1%202')
    sistemAuditAPI.kayit('CariHesap', 42)
    expect(apiClient.get).toHaveBeenLastCalledWith('/sistem/audit/kayit/CariHesap/42')
    sistemAuditAPI.degisiklikler({ varlikTuru: 'Fatura', limit: 100 })
    expect(apiClient.get).toHaveBeenLastCalledWith('/sistem/audit/degisiklikler', {
      params: { varlikTuru: 'Fatura', limit: 100 }
    })
    sistemAuditAPI.zincirDogrula()
    expect(apiClient.get).toHaveBeenLastCalledWith('/sistem/audit/zincir-dogrula')
    sistemAuditAPI.kullanicilar()
    expect(apiClient.get).toHaveBeenLastCalledWith('/sistem/kullanicilar')
    sistemAuditAPI.islemTipleri()
    expect(apiClient.get).toHaveBeenLastCalledWith('/audit-log/islem-tipleri')
    sistemAuditAPI.entityListesi()
    expect(apiClient.get).toHaveBeenLastCalledWith('/audit-log/entity-listesi')
  })

  it('oturum, cihaz, IP ve yetki simulasyonu uclari', () => {
    sistemGuvenlikAPI.oturumlar({ aktif: true, limit: 200 })
    expect(apiClient.get).toHaveBeenLastCalledWith('/sistem/oturumlar', {
      params: { aktif: true, limit: 200 }
    })
    sistemGuvenlikAPI.oturumSonlandir('jti-9')
    expect(apiClient.delete).toHaveBeenLastCalledWith('/sistem/oturumlar/jti-9')
    sistemGuvenlikAPI.cihazlar({ kullaniciId: 3 })
    expect(apiClient.get).toHaveBeenLastCalledWith('/sistem/cihazlar', { params: { kullaniciId: 3 } })
    sistemGuvenlikAPI.cihazGuncelle(5, { durum: 'ENGELLENDI', neden: 'x' })
    expect(apiClient.put).toHaveBeenLastCalledWith('/sistem/cihazlar/5', { durum: 'ENGELLENDI', neden: 'x' })
    sistemGuvenlikAPI.ipGecmisi({ limit: 200 })
    expect(apiClient.get).toHaveBeenLastCalledWith('/sistem/ip-gecmisi', { params: { limit: 200 } })
    sistemGuvenlikAPI.yetkiSimulasyonu({ rol: 'ADMIN' })
    expect(apiClient.get).toHaveBeenLastCalledWith('/sistem/yetki-simulasyonu', { params: { rol: 'ADMIN' } })
  })

  it('islem onayi uclari', () => {
    islemOnayAPI.politikalar()
    expect(apiClient.get).toHaveBeenLastCalledWith('/sistem/islem-onay/politikalar')
    islemOnayAPI.politikaKaydet({ islemKodu: 'X' })
    expect(apiClient.post).toHaveBeenLastCalledWith('/sistem/islem-onay/politikalar', { islemKodu: 'X' })
    islemOnayAPI.politikaSil(7)
    expect(apiClient.delete).toHaveBeenLastCalledWith('/sistem/islem-onay/politikalar/7')
    islemOnayAPI.talepler({ durum: 'BEKLIYOR' })
    expect(apiClient.get).toHaveBeenLastCalledWith('/sistem/islem-onay/talepler', {
      params: { durum: 'BEKLIYOR' }
    })
    islemOnayAPI.benimBekleyenler()
    expect(apiClient.get).toHaveBeenLastCalledWith('/sistem/islem-onay/benim-bekleyenler')
    islemOnayAPI.talepOlustur({ islemKodu: 'X', onaylayicilar: [1] })
    expect(apiClient.post).toHaveBeenLastCalledWith('/sistem/islem-onay/talepler', {
      islemKodu: 'X',
      onaylayicilar: [1]
    })
    islemOnayAPI.onayla(9, { gerekce: 'ok' })
    expect(apiClient.post).toHaveBeenLastCalledWith('/sistem/islem-onay/talepler/9/onayla', { gerekce: 'ok' })
    islemOnayAPI.reddet(9, { gerekce: 'hayir' })
    expect(apiClient.post).toHaveBeenLastCalledWith('/sistem/islem-onay/talepler/9/reddet', { gerekce: 'hayir' })
    islemOnayAPI.iptal(9)
    expect(apiClient.post).toHaveBeenLastCalledWith('/sistem/islem-onay/talepler/9/iptal')
  })

  it('risk ve saglik uclari', () => {
    sistemRiskAPI.kurallar()
    expect(apiClient.get).toHaveBeenLastCalledWith('/sistem/risk/kurallar')
    sistemRiskAPI.kuralKaydet({ kod: 'K' })
    expect(apiClient.post).toHaveBeenLastCalledWith('/sistem/risk/kurallar', { kod: 'K' })
    sistemRiskAPI.uyarilar({ durum: 'YENI' })
    expect(apiClient.get).toHaveBeenLastCalledWith('/sistem/risk/uyarilar', { params: { durum: 'YENI' } })
    sistemRiskAPI.uyariGuncelle(4, { durum: 'COZULDU' })
    expect(apiClient.put).toHaveBeenLastCalledWith('/sistem/risk/uyarilar/4', { durum: 'COZULDU' })
    sistemRiskAPI.tara()
    expect(apiClient.post).toHaveBeenLastCalledWith('/sistem/risk/tara')
    sistemRiskAPI.ozet()
    expect(apiClient.get).toHaveBeenLastCalledWith('/sistem/risk/ozet')

    sistemSaglikAPI.durum()
    expect(apiClient.get).toHaveBeenLastCalledWith('/sistem/saglik')
    sistemSaglikAPI.gecmis(12)
    expect(apiClient.get).toHaveBeenLastCalledWith('/sistem/saglik/gecmis', { params: { saat: 12 } })
    sistemSaglikAPI.gecmis()
    expect(apiClient.get).toHaveBeenLastCalledWith('/sistem/saglik/gecmis', { params: { saat: 24 } })
    sistemSaglikAPI.snapshot()
    expect(apiClient.post).toHaveBeenLastCalledWith('/sistem/saglik/snapshot')
  })

  it('hata merkezi uclari', () => {
    sistemHataAPI.liste({ kaynak: 'FRONTEND', page: 0, size: 30 })
    expect(apiClient.get).toHaveBeenLastCalledWith('/sistem/hatalar', {
      params: { kaynak: 'FRONTEND', page: 0, size: 30 }
    })
    sistemHataAPI.ozet()
    expect(apiClient.get).toHaveBeenLastCalledWith('/sistem/hatalar/ozet')
    sistemHataAPI.detay(3)
    expect(apiClient.get).toHaveBeenLastCalledWith('/sistem/hatalar/3')
    sistemHataAPI.guncelle(3, { durum: 'COZULDU' })
    expect(apiClient.put).toHaveBeenLastCalledWith('/sistem/hatalar/3', { durum: 'COZULDU' })
  })

  it('yedekleme ve guncelleme uclari', () => {
    sistemYedeklemeAPI.ozet()
    expect(apiClient.get).toHaveBeenLastCalledWith('/sistem/yedekleme/ozet')
    sistemYedeklemeAPI.gecmis()
    expect(apiClient.get).toHaveBeenLastCalledWith('/sistem/yedekleme/gecmis')
    sistemYedeklemeAPI.manuel('DAILY')
    expect(apiClient.post).toHaveBeenLastCalledWith('/sistem/yedekleme/manuel', null, {
      params: { type: 'DAILY' }
    })
    sistemYedeklemeAPI.dogrula()
    expect(apiClient.post).toHaveBeenLastCalledWith('/sistem/yedekleme/dogrula')
    sistemYedeklemeAPI.tatbikat('a.sql.gz')
    expect(apiClient.post).toHaveBeenLastCalledWith('/sistem/yedekleme/tatbikat', null, {
      params: { filename: 'a.sql.gz' }
    })
    sistemYedeklemeAPI.restore('a.sql.gz', { sifre: 's', gerekce: 'g' })
    expect(apiClient.post).toHaveBeenLastCalledWith('/sistem/yedekleme/restore/a.sql.gz', {
      sifre: 's',
      gerekce: 'g'
    })
    sistemYedeklemeAPI.sil('a.sql.gz')
    expect(apiClient.delete).toHaveBeenLastCalledWith('/sistem/yedekleme/a.sql.gz')
    sistemYedeklemeAPI.indir('a.sql.gz')
    expect(apiClient.get).toHaveBeenLastCalledWith('/sistem/yedekleme/indir/a.sql.gz', {
      responseType: 'blob'
    })
    sistemYedeklemeAPI.cloudConfig()
    expect(apiClient.get).toHaveBeenLastCalledWith('/sistem/yedekleme/cloud-config')
    sistemYedeklemeAPI.cloudConfigKaydet({ aktif: true })
    expect(apiClient.post).toHaveBeenLastCalledWith('/sistem/yedekleme/cloud-config', { aktif: true })
    sistemYedeklemeAPI.cloudSync('a.sql.gz')
    expect(apiClient.post).toHaveBeenLastCalledWith('/sistem/yedekleme/cloud-sync', null, {
      params: { filename: 'a.sql.gz' }
    })

    sistemGuncellemeAPI.surumGecmisi()
    expect(apiClient.get).toHaveBeenLastCalledWith('/sistem/surum-gecmisi')
    sistemGuncellemeAPI.guncelleme()
    expect(apiClient.get).toHaveBeenLastCalledWith('/sistem/guncelleme')
  })
})
