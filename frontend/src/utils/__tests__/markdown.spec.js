import { describe, it, expect } from 'vitest'
import { markdownGuvenli } from '../markdown.js'

describe('markdownGuvenli', () => {
  it('baslik, kalin, italik, kod, liste ve satir sonlarini render eder', () => {
    const html = markdownGuvenli(
      [
        '# Baslik',
        '',
        'Bu **kalin** ve *italik* bir metin.',
        'Ikinci satir.',
        '',
        '- birinci',
        '- ikinci',
        '',
        '1. adim',
        '2. adim',
        '',
        '`kod` parcasi'
      ].join('\n')
    )
    expect(html).toContain('<h1>Baslik</h1>')
    expect(html).toContain('<strong>kalin</strong>')
    expect(html).toContain('<em>italik</em>')
    expect(html).toContain('<br />')
    expect(html).toContain('<ul><li>birinci</li><li>ikinci</li></ul>')
    expect(html).toContain('<ol><li>adim</li><li>adim</li></ol>')
    expect(html).toContain('<code>kod</code>')
  })

  it('kod blogunu kacisli olarak pre/code icine alir', () => {
    const html = markdownGuvenli('```\nconst x = 1 < 2\n```')
    expect(html).toContain('<pre><code>const x = 1 &lt; 2</code></pre>')
  })

  it('HTML enjeksiyonunu kacisir ve script etiketi uretmez', () => {
    const html = markdownGuvenli('<script>alert(1)</script><img src=x onerror=alert(2)>')
    expect(html).not.toContain('<script')
    expect(html).not.toContain('<img')
    expect(html).toContain('&lt;script&gt;alert(1)&lt;/script&gt;')
  })

  it('yalnizca http ve https baglantilarini linke cevirir', () => {
    const html = markdownGuvenli('[iyi](https://ornek.com/a?b=1) [kotu](javascript:alert(1))')
    expect(html).toContain('<a href="https://ornek.com/a?b=1" target="_blank" rel="noopener noreferrer">iyi</a>')
    expect(html).not.toContain('href="javascript:')
    expect(html).toContain('[kotu](javascript:alert(1))')
  })

  it('bos veya null girdide bos string doner', () => {
    expect(markdownGuvenli('')).toBe('')
    expect(markdownGuvenli(null)).toBe('')
  })
})
