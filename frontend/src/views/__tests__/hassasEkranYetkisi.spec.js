import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'

/**
 * K2 — hassas ekranlarda sayfa içi izin kapısı.
 *
 * Router meta'sı tek başına yeterli değildir: view doğrudan çağrılırsa (ör.
 * hata ayıklama, gelecekteki bir iç içe rota) de yetkisiz kullanıcı veri
 * çekmemelidir. Bu test üç ekranda `sayfaYetkisiVar` kapısının varlığını ve
 * doğru izin kodunu doğrular.
 */

const SRC = join(process.cwd(), 'src')
const oku = (yol) => readFileSync(join(SRC, yol), 'utf8')

const EKRANLAR = [
  { dosya: 'views/OnayAyarlari.vue', izin: 'SISTEM_READ' },
  { dosya: 'views/Masraflar.vue', izin: 'FINANS_READ' },
  { dosya: 'views/KritikStok.vue', izin: 'STOK_READ' }
]

describe('K2 — hassas ekran yetkisi', () => {
  for (const { dosya, izin } of EKRANLAR) {
    it(`${dosya}: ${izin} kapısı ve yetki-reddi yönlendirmesi var`, () => {
      const kaynak = oku(dosya)
      expect(kaynak).toMatch(/import \{ useAuthStore \} from '\.\.\/stores\/authStore\.js'/)
      expect(kaynak).toContain('sayfaYetkisiVar')
      expect(kaynak).toContain(`authStore.hasPermission('${izin}')`)
      // Yetki listesi yüklenmeden yanlış yönlendirme yapılmaz.
      expect(kaynak).toContain('!authStore.yetkiYuklendi')
      expect(kaynak).toContain("router.replace('/yetki-reddi')")
    })
  }
})
