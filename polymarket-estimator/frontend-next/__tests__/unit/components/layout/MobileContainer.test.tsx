/**
 * TDD Phase 1: Foundation
 * Test: MobileContainer Component
 * Status: RED - Component doesn't exist yet, tests will fail
 */
import { describe, it, expect } from 'vitest'
import { render, screen } from '@testing-library/react'
import { MobileContainer } from '@/components/layout/MobileContainer'

describe('MobileContainer', () => {
  it('renders children', () => {
    render(
      <MobileContainer>
        <div>Test Content</div>
      </MobileContainer>
    )
    expect(screen.getByText('Test Content')).toBeInTheDocument()
  })

  it('applies max-width constraint for mobile', () => {
    render(
      <MobileContainer>
        <div>Content</div>
      </MobileContainer>
    )
    const container = screen.getByTestId('mobile-container')
    expect(container).toHaveClass('max-w-[430px]')
  })

  it('centers container with margin auto', () => {
    render(
      <MobileContainer>
        <div>Content</div>
      </MobileContainer>
    )
    const container = screen.getByTestId('mobile-container')
    expect(container).toHaveClass('mx-auto')
  })

  it('applies padding for mobile-safe areas', () => {
    render(
      <MobileContainer>
        <div>Content</div>
      </MobileContainer>
    )
    const container = screen.getByTestId('mobile-container')
    expect(container).toHaveClass('px-4')
  })

  it('uses full height on mobile', () => {
    render(
      <MobileContainer>
        <div>Content</div>
      </MobileContainer>
    )
    const container = screen.getByTestId('mobile-container')
    expect(container).toHaveClass('min-h-screen')
  })

  it('applies background color', () => {
    render(
      <MobileContainer>
        <div>Content</div>
      </MobileContainer>
    )
    const container = screen.getByTestId('mobile-container')
    expect(container).toHaveClass('bg-background')
  })

  it('accepts custom className prop', () => {
    render(
      <MobileContainer className="custom-class">
        <div>Content</div>
      </MobileContainer>
    )
    const container = screen.getByTestId('mobile-container')
    expect(container).toHaveClass('custom-class')
  })
})
