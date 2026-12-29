// Arama alanlarindaki ikon/metin hizalama ve tasma regresyon testi.
// Windows %125/%150 olcekleme ve farkli font olculerinde ikonlarin dikey
// merkezden kaymasi / input'u sikistirmasi engellenmeli.
const DIKEY_TOLERANS = 3
const YATAY_TOLERANS = 1

const merkezY = (r) => r.top + r.height / 2

const dikteEt = (rect, ad) => {
  expect(rect.width, `${ad} genislik > 0`).to.be.greaterThan(0)
  expect(rect.height, `${ad} yukseklik > 0`).to.be.greaterThan(0)
}

describe('Arama ikonlari hizalama', () => {
  beforeEach(() => {
    cy.girisYap()
    cy.get('main', { timeout: 15000 }).should('exist')
  })

  const quickSearchKontrolEt = (etiket, { escVar = true } = {}) => {
    cy.window().then((win) => {
      const wrapper = win.document.querySelector('.qs-input-wrapper')
      const icon = win.document.querySelector('.qs-icon')
      const input = win.document.querySelector('.qs-input')
      const mic = win.document.querySelector('.qs-mic-btn')
      const esc = win.document.querySelector('.qs-esc')
      expect(wrapper, `${etiket}: wrapper`).to.exist
      expect(icon, `${etiket}: ikon`).to.exist
      expect(input, `${etiket}: input`).to.exist
      expect(mic, `${etiket}: mic`).to.exist

      const w = wrapper.getBoundingClientRect()
      const i = icon.getBoundingClientRect()
      const inp = input.getBoundingClientRect()
      const m = mic.getBoundingClientRect()
      dikteEt(i, `${etiket} ikon`)
      dikteEt(inp, `${etiket} input`)
      dikteEt(m, `${etiket} mic`)

      const inputMerkez = merkezY(inp)
      expect(
        Math.abs(merkezY(i) - inputMerkez),
        `${etiket}: ikon dikey merkezi input ile ayni (+/-${DIKEY_TOLERANS}px)`
      ).to.be.at.most(DIKEY_TOLERANS)
      expect(
        Math.abs(merkezY(m) - inputMerkez),
        `${etiket}: mic dikey merkezi input ile ayni (+/-${DIKEY_TOLERANS}px)`
      ).to.be.at.most(DIKEY_TOLERANS)

      expect(i.right, `${etiket}: ikon input ile cakismaz`).to.be.at.most(inp.left + YATAY_TOLERANS)
      expect(inp.right, `${etiket}: input mic ile cakismaz`).to.be.at.most(m.left + YATAY_TOLERANS)

      if (escVar) {
        expect(esc, `${etiket}: esc ipucu`).to.exist
        const e = esc.getBoundingClientRect()
        dikteEt(e, `${etiket} esc`)
        expect(
          Math.abs(merkezY(e) - inputMerkez),
          `${etiket}: esc dikey merkezi input ile ayni (+/-${DIKEY_TOLERANS}px)`
        ).to.be.at.most(DIKEY_TOLERANS)
        expect(m.right, `${etiket}: mic esc ile cakismaz`).to.be.at.most(e.left + YATAY_TOLERANS)
      }

      // Input satiri yatayda tasmasin (scrollWidth genisligi asmaz).
      expect(
        wrapper.scrollWidth,
        `${etiket}: input satiri tasmaz`
      ).to.be.at.most(wrapper.clientWidth + YATAY_TOLERANS)
      expect(w.left).to.be.at.least(0)
    })
  }

  for (const [w, h] of [
    [1366, 768],
    [1920, 1080]
  ]) {
    it(`QuickSearch ikonlari ${w}x${h} geometrisinde hizali`, () => {
      cy.viewport(w, h)
      cy.get('body').type('{ctrl}k')
      cy.get('.qs-modal').should('be.visible')
      cy.get('.qs-input-wrapper').should('be.visible')
      quickSearchKontrolEt(`${w}x${h}`)
      cy.get('body').type('{esc}')
      cy.get('.qs-overlay').should('not.exist')
    })
  }

  it('dar ekranda (390x844) ESC ipucu gizlenir, ikon/mic hizali ve tasma yok', () => {
    cy.viewport(390, 844)
    cy.get('body').type('{ctrl}k')
    cy.get('.qs-modal').should('be.visible')
    cy.get('.qs-esc').should('have.css', 'display', 'none')
    quickSearchKontrolEt('390x844', { escVar: false })
    cy.get('body').type('{esc}')
    cy.get('.qs-overlay').should('not.exist')
  })

  it('sidebar arama dugmesinde ikon/metin/kbd hizali ve tasma yok (1440x900)', () => {
    cy.viewport(1440, 900)
    cy.get('.sidebar-arama').should('be.visible')
    cy.window().then((win) => {
      const btn = win.document.querySelector('.sidebar-arama')
      const ikon = btn.querySelector('i')
      const metin = btn.querySelector('span')
      const kbd = btn.querySelector('kbd')
      expect(ikon, 'sidebar ikon').to.exist
      expect(metin, 'sidebar metin').to.exist
      expect(kbd, 'sidebar kbd').to.exist

      const b = btn.getBoundingClientRect()
      const i = ikon.getBoundingClientRect()
      const t = metin.getBoundingClientRect()
      const k = kbd.getBoundingClientRect()
      dikteEt(b, 'sidebar dugme')
      dikteEt(i, 'sidebar ikon')
      dikteEt(t, 'sidebar metin')
      dikteEt(k, 'sidebar kbd')

      const dugmeMerkez = merkezY(b)
      for (const [ad, r] of [
        ['ikon', i],
        ['metin', t],
        ['kbd', k]
      ]) {
        expect(
          Math.abs(merkezY(r) - dugmeMerkez),
          `sidebar ${ad} dikey merkezi dugme ile ayni (+/-${DIKEY_TOLERANS}px)`
        ).to.be.at.most(DIKEY_TOLERANS)
      }
      expect(btn.scrollWidth, 'sidebar arama tasmaz').to.be.at.most(btn.clientWidth + YATAY_TOLERANS)
    })
  })
})
