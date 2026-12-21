import { describe, expect, it } from 'vitest'
import { formatDate, isValidAccount, todayIso } from '../utils/format'

describe('format', () => {
  it('formata data ISO sem deslocar o fuso', () => {
    expect(formatDate('2026-01-05')).toBe('05/01/2026')
  })

  it('gera a data de hoje em ISO', () => {
    expect(todayIso(new Date(2026, 0, 5))).toBe('2026-01-05')
  })

  it('aceita só contas com 10 dígitos', () => {
    expect(isValidAccount('1234567890')).toBe(true)
    expect(isValidAccount('123456789')).toBe(false)
    expect(isValidAccount('12345678901')).toBe(false)
    expect(isValidAccount('12345abcde')).toBe(false)
  })
})
