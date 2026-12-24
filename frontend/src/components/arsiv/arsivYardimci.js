export const MAKS_DOSYA_BOYUTU = 50 * 1024 * 1024

export const KABUL_EDILEN_UZANTILAR = [
  'pdf', 'doc', 'docx', 'xls', 'xlsx', 'ppt', 'pptx', 'odt', 'ods', 'odp',
  'jpg', 'jpeg', 'png', 'gif', 'webp', 'bmp', 'txt', 'csv', 'rtf', 'zip'
]

export const TUR_SECENEKLERI = [
  'DIGER', 'SOZLESME', 'FATURA', 'DEKONT', 'TEKLIF', 'IRSALIYE', 'KIMLIK', 'RUHSAT', 'RAPOR', 'YAZISMA'
]

export const GIZLILIK_SECENEKLERI = ['NORMAL', 'GIZLI', 'COK_GIZLI']

export const ONAY_DURUMLARI = ['BEKLIYOR', 'BEKLEMEDE', 'ONAYLANDI', 'REDDEDILDI', 'TALEP_YOK']

export const VARLIK_TURLERI = [
  'FATURA', 'TEKLIF', 'SIPARIS', 'IRSALIYE', 'CARI_HESAP', 'STOK',
  'PERSONEL', 'PROJE', 'GOREV', 'KASA_HAREKETI', 'BANKA_HAREKETI'
]

export const YETKI_SECENEKLERI = ['OKUMA', 'YAZMA', 'ONAY', 'YONETIM']
export const ETKI_SECENEKLERI = ['IZIN', 'YASAK']
export const OZNE_TURLERI = ['KULLANICI', 'ROL', 'DEPARTMAN']

const RESIM_UZANTILAR = ['jpg', 'jpeg', 'png', 'gif', 'webp', 'bmp']

const uzantiAl = (ad) => {
  if (!ad || typeof ad !== 'string') return ''
  const parca = ad.split('.').pop()
  return parca && parca !== ad ? parca.toLowerCase() : ''
}

export const uzanti = uzantiAl

export const resimMi = (ad, mime) =>
  (mime && String(mime).toLowerCase().startsWith('image/')) || RESIM_UZANTILAR.includes(uzantiAl(ad))

export const pdfMi = (ad, mime) =>
  (mime && String(mime).toLowerCase() === 'application/pdf') || uzantiAl(ad) === 'pdf'

export const onizlenebilirMi = (ad, mime) => resimMi(ad, mime) || pdfMi(ad, mime)

export const dosyaIkon = (ad, mime) => {
  if (resimMi(ad, mime)) return 'pi pi-image'
  if (pdfMi(ad, mime)) return 'pi pi-file-pdf'
  const u = uzantiAl(ad)
  if (['xls', 'xlsx', 'csv', 'ods'].includes(u)) return 'pi pi-file-excel'
  if (['doc', 'docx', 'odt', 'rtf', 'txt'].includes(u)) return 'pi pi-file-word'
  if (['zip'].includes(u)) return 'pi pi-box'
  return 'pi pi-file'
}

export const boslukIndir = (ad) =>
  (ad || '').toLowerCase().endsWith('.zip') ? 'pi pi-box' : null

export const formatBoyut = (bayt) => {
  const sayi = Number(bayt)
  if (!Number.isFinite(sayi) || sayi <= 0) return '-'
  if (sayi < 1024) return `${sayi} B`
  if (sayi < 1024 * 1024) return `${(sayi / 1024).toFixed(1)} KB`
  return `${(sayi / (1024 * 1024)).toFixed(1)} MB`
}

export const shaKisalt = (deger) => {
  if (!deger) return '-'
  const metin = String(deger)
  return metin.length > 16 ? `${metin.slice(0, 8)}...${metin.slice(-8)}` : metin
}

export const tarihGirdi = (deger) => {
  if (!deger) return ''
  if (typeof deger === 'string' && /^\d{4}-\d{2}-\d{2}/.test(deger)) return deger.slice(0, 10)
  const tarih = new Date(deger)
  if (Number.isNaN(tarih.getTime())) return ''
  return tarih.toISOString().slice(0, 10)
}

export const dosyaDogrula = (dosya) => {
  if (!dosya) return { gecerli: false, hata: 'dosyaZorunlu' }
  if (dosya.size > MAKS_DOSYA_BOYUTU) return { gecerli: false, hata: 'dosyaBuyuk' }
  const uz = uzantiAl(dosya.name)
  const mime = String(dosya.type || '').toLowerCase()
  const izinli = uz ? KABUL_EDILEN_UZANTILAR.includes(uz) : false
  const mimeIzinli =
    mime.startsWith('image/') ||
    mime.startsWith('text/') ||
    mime.startsWith('application/') ||
    mime === ''
  if (!izinli && !mimeIzinli) return { gecerli: false, hata: 'dosyaTuruGecersiz' }
  if (uz && !KABUL_EDILEN_UZANTILAR.includes(uz)) return { gecerli: false, hata: 'dosyaTuruGecersiz' }
  return { gecerli: true, hata: null }
}

export const onayEtiketAnahtari = (durum) => (durum ? `arsiv.onayDurumu_${durum}` : 'arsiv.onayDurumu_TALEP_YOK')
