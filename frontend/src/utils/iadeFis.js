import { escapeHtml } from './escapeHtml.js'
import { formatCurrency, formatDate } from './format.js'

/**
 * IADE FISI — yazdirilacak HTML uretimi.
 *
 * POS fisindan farkli olarak iade belgesidir: iade fis no, cari, neden,
 * kalemlerin stok durumu (Satilabilir / Hasarli) ve yonetici onay bilgisi
 * tasir. Stil, uygulamanin tema tokenlarini tasimayan AYRI bir dokumanda
 * gectigi icin burada adlandirilmis renk ve goreli (`em`) birimler kullanilir;
 * tasarim-token nobetcisi ham hex/rgb/px font-size/px radius saymasin.
 */

export const iadeFisStili = () => `
  * { margin: 0; padding: 0; box-sizing: border-box; }
  @page { size: auto; margin: 12mm; }
  body {
    font-family: 'Segoe UI', Arial, sans-serif;
    color: black;
    background: white;
    font-size: 0.85rem;
  }
  .aracubuk {
    position: sticky; top: 0; z-index: 10;
    padding: 0.75em; text-align: center;
    background: darkslategray; color: white;
  }
  .aracubuk button {
    font-family: inherit; font-size: 0.95em; font-weight: 600;
    padding: 0.55em 1.2em; margin: 0 0.3em; border: 0; cursor: pointer;
    background: teal; color: white;
  }
  .aracubuk button.iptal { background: slategray; }
  .belge { max-width: 800px; margin: 0 auto; padding: 1.5em 1.25em; }
  .ust { display: flex; justify-content: space-between; align-items: flex-start; gap: 1em; border-bottom: 2px solid black; padding-bottom: 0.75em; }
  .logo { max-height: 3em; max-width: 9em; object-fit: contain; margin-bottom: 0.3em; }
  .firma { font-size: 1.1em; font-weight: 700; }
  .belge-tur { font-size: 1.25em; font-weight: 700; text-align: right; }
  .fisno { font-size: 0.85em; text-align: right; margin-top: 0.2em; }
  .bilgi { display: grid; grid-template-columns: 1fr 1fr; gap: 0.3em 1em; margin: 0.9em 0; }
  .bilgi-satir { display: flex; gap: 0.4em; }
  .bilgi-etiket { font-weight: 600; }
  .tasma { overflow-wrap: anywhere; }
  table { width: 100%; border-collapse: collapse; margin-top: 0.5em; }
  th, td { text-align: left; padding: 0.45em 0.4em; border-bottom: 1px solid lightgray; vertical-align: top; }
  th { font-size: 0.8em; text-transform: uppercase; color: dimgray; }
  .sag { text-align: right; white-space: nowrap; }
  .durum { display: inline-block; padding: 0.1em 0.45em; font-size: 0.8em; font-weight: 700; }
  .durum-satilabilir { background: palegreen; color: darkgreen; }
  .durum-hasarli { background: mistyrose; color: firebrick; }
  .hasar-not { display: block; font-size: 0.85em; color: firebrick; margin-top: 0.15em; }
  .toplam { display: flex; justify-content: flex-end; gap: 1em; margin-top: 0.9em; font-size: 1.1em; font-weight: 700; }
  .onay { margin-top: 1em; padding-top: 0.6em; border-top: 1px solid lightgray; font-size: 0.85em; }
  .onay-satir { margin-bottom: 0.25em; }
  .aciklama-blok { margin: 0.4em 0 0.2em; font-size: 0.9em; }
  @media print {
    .aracubuk { display: none !important; }
    .belge { padding: 0; max-width: none; }
  }
`

const kalemSatirlari = ({ t, kalemler = [] }) =>
  (kalemler || [])
    .map((k) => {
      const durum = k.stokDurumu === 'HASARLI' ? 'HASARLI' : 'SATILABILIR'
      const durumEtiket = durum === 'HASARLI' ? t('iadeler.hasarli') : t('iadeler.satilabilir')
      const durumSinif = durum === 'HASARLI' ? 'durum-hasarli' : 'durum-satilabilir'
      const ad = escapeHtml(k.stokAd || k.aciklama || '-')
      const kod = k.stokKodu ? ` <small>(${escapeHtml(k.stokKodu)})</small>` : ''
      const hasarNot = durum === 'HASARLI' && k.hasarAciklama
        ? `<span class="hasar-not">${escapeHtml(k.hasarAciklama)}</span>`
        : ''
      const tutar = k.tutar != null ? k.tutar : Number(k.miktar || 0) * Number(k.birimFiyat || 0)
      const birim = k.birim ? ` ${escapeHtml(k.birim)}` : ''
      return `<tr>
        <td>${ad}${kod}${hasarNot}</td>
        <td class="sag">${escapeHtml(String(k.miktar ?? ''))}${birim}</td>
        <td class="sag">${formatCurrency(k.birimFiyat)}</td>
        <td class="sag">${formatCurrency(tutar)}</td>
        <td><span class="durum ${durumSinif}">${escapeHtml(durumEtiket)}</span></td>
      </tr>`
    })
    .join('')

/**
 * Iade fisi icin tam HTML dokumani uretir.
 *
 * @param {object} p
 * @param {Function} p.t vue-i18n `t`
 * @param {object} p.iade IadeDTO benzeri kayit (`iadeFisNo`, `tarih`, `cariHesapAd`, `nedenKodu`, `nedenAciklama`, `kalemler`, `tutar`, `yoneticiOnaylayanId`, `yoneticiOnayTarihi`)
 * @param {string} [p.nedenEtiketi] Neden kodunun cevrilmis etiketi
 * @param {string} [p.sirketAdi]
 * @param {string} [p.sirketLogosu]
 * @returns {string}
 */
export function iadeFisHtml({ t, iade = {}, nedenEtiketi = '', sirketAdi = '', sirketLogosu = '' } = {}) {
  const fisNo = iade.iadeFisNo || '—'
  const tarih = iade.tarih ? formatDate(iade.tarih) : '-'
  const cari = iade.cariHesapAd || (iade.cariHesapId ? `#${iade.cariHesapId}` : '-')
  const neden = nedenEtiketi || iade.nedenKodu || '-'
  const nedenAciklama = iade.nedenAciklama
    ? `<div class="aciklama-blok tasma">${escapeHtml(iade.nedenAciklama)}</div>`
    : ''
  const onayBolumu = iade.yoneticiOnaylayanId != null || iade.yoneticiOnayTarihi
    ? `<div class="onay">
        ${iade.yoneticiOnaylayanId != null ? `<div class="onay-satir">${t('iadeler.yoneticiOnaylayan')}: ${escapeHtml(String(iade.yoneticiOnaylayanId))}</div>` : ''}
        ${iade.yoneticiOnayTarihi ? `<div class="onay-satir">${t('iadeler.yoneticiOnayTarihi')}: ${escapeHtml(String(iade.yoneticiOnayTarihi))}</div>` : ''}
      </div>`
    : ''
  const toplam = iade.tutar != null
    ? iade.tutar
    : (iade.kalemler || []).reduce((top, k) => top + Number(k.miktar || 0) * Number(k.birimFiyat || 0), 0)

  return `<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>${escapeHtml(t('iadeler.iadeFisi'))}</title>
<style>${iadeFisStili()}</style>
</head>
<body>
  <div class="aracubuk">
    <button onclick="window.print()">${escapeHtml(t('common.print'))}</button>
    <button class="iptal" onclick="window.close()">${escapeHtml(t('common.close'))}</button>
  </div>
  <div class="belge">
    <div class="ust">
      <div>
        ${sirketLogosu ? `<img class="logo" src="${escapeHtml(sirketLogosu)}" alt="logo" />` : ''}
        <div class="firma">${escapeHtml(sirketAdi || 'RASPEL ERP')}</div>
      </div>
      <div>
        <div class="belge-tur">${escapeHtml(t('iadeler.iadeFisi'))}</div>
        <div class="fisno">${escapeHtml(t('iadeler.iadeFisNo'))}: ${escapeHtml(String(fisNo))}</div>
      </div>
    </div>
    <div class="bilgi">
      <div class="bilgi-satir"><span class="bilgi-etiket">${escapeHtml(t('common.date'))}:</span><span>${escapeHtml(tarih)}</span></div>
      <div class="bilgi-satir"><span class="bilgi-etiket">${escapeHtml(t('iadeler.cariHesap'))}:</span><span class="tasma">${escapeHtml(String(cari))}</span></div>
      <div class="bilgi-satir"><span class="bilgi-etiket">${escapeHtml(t('iadeler.neden'))}:</span><span>${escapeHtml(String(neden))}</span></div>
    </div>
    ${nedenAciklama}
    <table>
      <thead>
        <tr>
          <th>${escapeHtml(t('iadeler.kalem'))}</th>
          <th class="sag">${escapeHtml(t('iadeler.miktar'))}</th>
          <th class="sag">${escapeHtml(t('iadeler.brFiyat'))}</th>
          <th class="sag">${escapeHtml(t('common.amount'))}</th>
          <th>${escapeHtml(t('iadeler.stokDurumu'))}</th>
        </tr>
      </thead>
      <tbody>
        ${kalemSatirlari({ t, kalemler: iade.kalemler || [] })}
      </tbody>
    </table>
    <div class="toplam"><span>${escapeHtml(t('iadeler.toplam'))}</span><span>${formatCurrency(toplam)}</span></div>
    ${onayBolumu}
  </div>
</body>
</html>`
}
