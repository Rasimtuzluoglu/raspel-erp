import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'

const SRC = join(process.cwd(), 'src')
const oku = (...parca) => readFileSync(join(SRC, ...parca), 'utf8')

describe('Ağır bileşenlerin tembel yüklenmesi', () => {
  it.each([
    ['Faturalar.vue', 'tasarimModalAcik'],
    ['FaturaFormEkrani.vue', 'tasarimAcik'],
    ['FaturaDetay.vue', 'tasarimModalAcik']
  ])('%s FaturaTasarimModal bileşenini yalnızca açılınca yükler', (dosya, durum) => {
    const kaynak = oku('views', dosya)
    expect(kaynak).toContain("defineAsyncComponent(() => import('../components/FaturaTasarimModal.vue'))")
    expect(kaynak).not.toMatch(/^import FaturaTasarimModal from/m)
    const kullanim = kaynak.slice(kaynak.indexOf('<FaturaTasarimModal'), kaynak.indexOf('<FaturaTasarimModal') + 260)
    expect(kullanim).toContain(`v-if="${durum}"`)
    expect(kullanim).toContain(`v-model:visible="${durum}"`)
  })

  it('SistemMerkezi 12 sekme panelini tembel yükler; aktif sekme dışındakiler yüklenmez', () => {
    const kaynak = oku('views', 'SistemMerkezi.vue')
    const asyncImportlar = [...kaynak.matchAll(/defineAsyncComponent\(\(\) => import\('\.\.\/components\/sistem\/[A-Za-z]+\.vue'\)\)/g)]
    expect(asyncImportlar).toHaveLength(12)
    expect(kaynak).not.toMatch(/^import [A-Za-z]+Sekmesi from '\.\.\/components\/sistem\//m)
    for (const sekme of [
      'DenetimSekmesi', 'DegisiklikSekmesi', 'OturumlarSekmesi', 'CihazlarSekmesi',
      'IpGecmisiSekmesi', 'YetkiSimulasyonuSekmesi', 'IslemOnaylariSekmesi',
      'SupheliIslemlerSekmesi', 'SaglikSekmesi', 'HataMerkeziSekmesi',
      'YedeklemeSekmesi', 'GuncellemelerSekmesi'
    ]) {
      expect(kaynak).toContain(`const ${sekme} = defineAsyncComponent(`)
    }
  })
})
