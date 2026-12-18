import { describe, it, expect } from 'vitest'
import i18n from '../../i18n.js'
import { iadeFisHtml } from '../iadeFis.js'

const t = i18n.global.t

const iade = {
  id: 7,
  iadeFisNo: 'IAD-000123',
  tarih: '2026-12-18',
  cariHesapAd: 'ABC Ltd',
  nedenKodu: 'KUSURLU_URUN',
  nedenAciklama: 'Kutu ezik',
  tutar: 250,
  kalemler: [
    {
      stokAd: 'Vida M8',
      stokKodu: 'STK-1',
      miktar: 2,
      birim: 'Adet',
      birimFiyat: 100,
      tutar: 200,
      stokDurumu: 'HASARLI',
      hasarAciklama: 'Diş açılmış'
    },
    {
      stokAd: 'Somun M8',
      miktar: 1,
      birimFiyat: 50,
      tutar: 50,
      stokDurumu: 'SATILABILIR'
    }
  ],
  yoneticiOnaylayanId: 9,
  yoneticiOnayTarihi: '2026-12-18T10:30:00'
}

describe('iadeFisHtml — iade fisi dokumani', () => {
  it('fis no, cari, neden, kalemler, durum etiketleri ve toplam yazilir', () => {
    const html = iadeFisHtml({
      t,
      iade,
      nedenEtiketi: t('iadeler.nedenKusurluUrun'),
      sirketAdi: 'Raspel Ltd'
    })
    expect(html).toContain('IAD-000123')
    expect(html).toContain('ABC Ltd')
    expect(html).toContain(t('iadeler.nedenKusurluUrun'))
    expect(html).toContain('Kutu ezik')
    expect(html).toContain('Vida M8')
    expect(html).toContain('Diş açılmış')
    expect(html).toContain(t('iadeler.hasarli'))
    expect(html).toContain(t('iadeler.satilabilir'))
    expect(html).toContain('250,00')
    expect(html).toContain('Raspel Ltd')
  })

  it('yonetici onaylayan ve tarih bilgisi varsa eklenir; yoksa bos kalir', () => {
    const onayli = iadeFisHtml({ t, iade, nedenEtiketi: 'Kusurlu Ürün' })
    expect(onayli).toContain(t('iadeler.yoneticiOnaylayan'))
    expect(onayli).toContain('9')
    expect(onayli).toContain(t('iadeler.yoneticiOnayTarihi'))

    const onaysiz = iadeFisHtml({
      t,
      iade: { ...iade, yoneticiOnaylayanId: null, yoneticiOnayTarihi: null }
    })
    expect(onaysiz).not.toContain(t('iadeler.yoneticiOnaylayan'))
  })

  it('eski kayitta iadeFisNo yoksa tire gosterilir', () => {
    const html = iadeFisHtml({ t, iade: { ...iade, iadeFisNo: null } })
    expect(html).toContain('—')
  })

  it('HTML ozel karakterleri kacisla yazilir', () => {
    const html = iadeFisHtml({
      t,
      iade: {
        ...iade,
        cariHesapAd: '<script>alert(1)</script>',
        kalemler: [{ ...iade.kalemler[0], stokAd: '<b>X</b>' }]
      }
    })
    expect(html).not.toContain('<script>alert(1)</script>')
    expect(html).toContain('&lt;script&gt;')
    expect(html).toContain('&lt;b&gt;X&lt;/b&gt;')
  })
})
