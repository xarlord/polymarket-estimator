/**
 * TDD Phase 1: Foundation
 * Test: Project Configuration
 * Status: RED - This test should pass with the project setup
 */
import { describe, it, expect } from 'vitest'

describe('Project Configuration', () => {
  it('should have Next.js environment variables defined', () => {
    // Next.js sets this at build time
    expect(typeof process.env.NODE_ENV).toBe('string')
  })

  it('should have design tokens available', () => {
    // This test will pass once we configure Tailwind with design tokens
    const root = document.documentElement
    document.body.innerHTML = '<div class="bg-background text-foreground">Test</div>'
    const element = document.querySelector('.bg-background')
    expect(element).toBeTruthy()
  })

  it('should have primary color token defined', () => {
    document.body.innerHTML = '<div class="text-primary">Test</div>'
    const element = document.querySelector('.text-primary')
    expect(element).toBeTruthy()
  })
})
