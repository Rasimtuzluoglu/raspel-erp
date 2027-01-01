import { describe, it, expect } from 'vitest'
import { readdirSync, readFileSync, statSync } from 'node:fs'
import { join, relative } from 'node:path'

const SRC = join(process.cwd(), 'src')

/** src altindaki tum .vue dosyalarini dondurur. */
function vueDosyalari(klasor = SRC, sonuc = []) {
  for (const ad of readdirSync(klasor)) {
    const tam = join(klasor, ad)
    if (statSync(tam).isDirectory()) {
      vueDosyalari(tam, sonuc)
    } else if (ad.endsWith('.vue')) {
      sonuc.push(tam)
    }
  }
  return sonuc
}

// Native date/datetime-local inputu kullanan dosyalarin AppDatePicker'a gecmis
// olmasi beklenir. Yeni bir dosya eklenirse buraya eklenmeli.
const GECMIS_DOSYALAR = [
  'components/istisna/IstisnaKuyrugu.vue',
  'components/SadakatEkstreDialog.vue',
  'components/sistem/DenetimSekmesi.vue',
  'components/sohbet/SohbetHatirlaticiDialog.vue',
  'components/sistem/IpGecmisiSekmesi.vue',
  'components/GorevNotPaneli.vue',
  'components/dashboard/kokpit/KokpitTahsilatDialog.vue',
  'components/arsiv/BelgeDetayDialog.vue',
  'components/sistem/HataMerkeziSekmesi.vue',
  'components/arsiv/BelgeYukleDialog.vue',
  'views/Teklifler.vue',
  'components/sistem/DegisiklikSekmesi.vue',
  'components/sohbet/SohbetGorevDialog.vue',
  'components/sohbet/SohbetAramaPaneli.vue',
  'views/TedarikTeklif.vue',
  'views/Demirbaslar.vue',
  'views/Calisma.vue',
  'views/SubeTransferleri.vue',
  'views/Belgeler.vue',
  'views/Imzalar.vue',
  'components/calisma/CalismaGorevDialog.vue',
  'views/Otomasyon.vue',
  'views/PerakendeRaporlari.vue',
  'views/SahaPortali.vue'
]

describe('native tarih inputlari (sozlesme)', () => {
  it('src altindaki hicbir .vue dosyasinda type="date" / type="datetime-local" kalmadi', () => {
    const ihlaller = []
    for (const dosya of vueDosyalari()) {
      const icerik = readFileSync(dosya, 'utf8')
      if (/type\s*=\s*["'](date|datetime-local)["']/.test(icerik)) {
        ihlaller.push(relative(SRC, dosya))
      }
    }
    expect(ihlaller).toEqual([])
  })

  it('gecmis bilesenler AppDatePicker kullanir', () => {
    for (const rel of GECMIS_DOSYALAR) {
      const icerik = readFileSync(join(SRC, rel), 'utf8')
      expect(icerik, rel).toContain('<AppDatePicker')
      expect(icerik, rel).toContain('AppDatePicker.vue')
    }
  })

  it('AppDatePicker model degeri string kalir (ISO date / datetime)', () => {
    const kaynak = readFileSync(join(SRC, 'components/form/AppDatePicker.vue'), 'utf8')
    expect(kaynak).toContain("emit('update:modelValue', metin)")
    expect(kaynak).toMatch(/yyyy-MM-dd/)
    expect(kaynak).toContain('hour-format="24"')
  })
})
