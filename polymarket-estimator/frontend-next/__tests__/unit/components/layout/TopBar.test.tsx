/**
 * TDD Phase 1: Foundation
 * Test: TopBar Component
 * Status: RED - Component doesn't exist yet, tests will fail
 */
import { describe, it, expect, vi } from 'vitest'
import { render, screen, fireEvent } from '@testing-library/react'
import { TopBar } from '@/components/layout/TopBar'

describe('TopBar', () => {
  it('renders title prop', () => {
    render(<TopBar title="Dashboard" />)
    expect(screen.getByText('Dashboard')).toBeInTheDocument()
  })

  it('renders back button when showBack is true', () => {
    render(<TopBar title="Details" showBack />)
    const backButton = screen.getByRole('button', { name: /back/i })
    expect(backButton).toBeInTheDocument()
  })

  it('calls onBack when back button is clicked', () => {
    const onBack = vi.fn()
    render(<TopBar title="Details" showBack onBack={onBack} />)
    const backButton = screen.getByRole('button', { name: /back/i })
    fireEvent.click(backButton)
    expect(onBack).toHaveBeenCalledTimes(1)
  })

  it('does not render back button when showBack is false or undefined', () => {
    render(<TopBar title="Dashboard" />)
    const backButton = screen.queryByRole('button', { name: /back/i })
    expect(backButton).not.toBeInTheDocument()
  })

  it('renders action button when actionLabel is provided', () => {
    const onAction = vi.fn()
    render(<TopBar title="Test" actionLabel="Settings" onAction={onAction} />)
    const actionButton = screen.getByRole('button', { name: /settings/i })
    expect(actionButton).toBeInTheDocument()
  })

  it('calls onAction when action button is clicked', () => {
    const onAction = vi.fn()
    render(<TopBar title="Test" actionLabel="Settings" onAction={onAction} />)
    const actionButton = screen.getByRole('button', { name: /settings/i })
    fireEvent.click(actionButton)
    expect(onAction).toHaveBeenCalledTimes(1)
  })

  it('applies correct styling classes', () => {
    render(<TopBar title="Test" />)
    const container = screen.getByRole('banner')
    expect(container).toHaveClass('sticky', 'top-0', 'z-50')
  })

  it('applies dark mode styles correctly', () => {
    render(<TopBar title="Test" />)
    const container = screen.getByRole('banner')
    expect(container).toHaveClass('bg-background', 'border-b')
  })
})
