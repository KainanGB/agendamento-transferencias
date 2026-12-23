import { describe, expect, it } from 'vitest'
import { daysBetween, formatDate, isValidAccount, todayIso } from '../utils/format'

describe('format', () => {
  it('formata data ISO sem deslocar o fuso', () => {
    expect(formatDate('2026-01-05')).toBe('05/01/2026')
  })

  it('usa a data de São Paulo, não a do navegador', () => {
    expect(todayIso(new Date('2026-01-05T02:59:00Z'))).toBe('2026-01-04')
    expect(todayIso(new Date('2026-01-05T03:00:00Z'))).toBe('2026-01-05')
  })

  it('aceita só contas com 10 dígitos', () => {
    expect(isValidAccount('1234567890')).toBe(true)
    expect(isValidAccount('123456789')).toBe(false)
    expect(isValidAccount('12345678901')).toBe(false)
    expect(isValidAccount('12345abcde')).toBe(false)
  })
})

describe('daysBetween', () => {
  it('conta dias corridos entre datas ISO', () => {
    expect(daysBetween('2026-01-10', '2026-01-10')).toBe(0)
    expect(daysBetween('2026-01-10', '2026-02-01')).toBe(22)
    expect(daysBetween('2026-03-01', '2026-02-28')).toBe(-1)
  })
})
