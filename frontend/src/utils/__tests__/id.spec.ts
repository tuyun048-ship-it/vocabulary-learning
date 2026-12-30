import { describe, expect, it } from 'vitest'
import { newIdempotencyKey } from '../id'

describe('idempotency key utility', () => {
  it('prefixes keys and produces unique values', () => {
    const first = newIdempotencyKey('answer')
    const second = newIdempotencyKey('answer')
    expect(first).toMatch(/^answer-/)
    expect(second).toMatch(/^answer-/)
    expect(first).not.toBe(second)
  })
})
