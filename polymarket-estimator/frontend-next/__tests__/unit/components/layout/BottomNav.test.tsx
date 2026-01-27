/**
 * TDD Phase 1: Foundation
 * Test: BottomNav Component
 * Status: RED - Component doesn't exist yet, tests will fail
 */
import { describe, it, expect, vi } from 'vitest'
import { render, screen } from '@testing-library/react'
import { BottomNav } from '@/components/layout/BottomNav'

// Mock Next.js Link component
vi.mock('next/link', () => ({
  default: ({
    children,
    href,
    className,
    ...props
  }: {
    children: React.ReactNode
    href: string
    className?: string
    [key: string]: any
  }) => (
    <a href={href} className={className} {...props}>
      {children}
    </a>
  ),
}))

describe('BottomNav', () => {
  const navItems = [
    { href: '/', label: 'Home', icon: 'Home' },
    { href: '/explore', label: 'Explore', icon: 'Search' },
    { href: '/portfolio', label: 'Portfolio', icon: 'Wallet' },
    { href: '/settings', label: 'Settings', icon: 'Settings' },
  ]

  it('renders all navigation items', () => {
    render(<BottomNav items={navItems} currentPath="/" />)

    expect(screen.getByRole('link', { name: /home/i })).toBeInTheDocument()
    expect(screen.getByRole('link', { name: /explore/i })).toBeInTheDocument()
    expect(screen.getByRole('link', { name: /portfolio/i })).toBeInTheDocument()
    expect(screen.getByRole('link', { name: /settings/i })).toBeInTheDocument()
  })

  it('highlights the active route', () => {
    render(<BottomNav items={navItems} currentPath="/explore" />)

    const exploreLink = screen.getByRole('link', { name: /explore/i })
    expect(exploreLink).toHaveClass('text-primary')
  })

  it('does not highlight inactive routes', () => {
    render(<BottomNav items={navItems} currentPath="/" />)

    const exploreLink = screen.getByRole('link', { name: /explore/i })
    expect(exploreLink).not.toHaveClass('text-primary')
  })

  it('navigates to correct routes', () => {
    render(<BottomNav items={navItems} currentPath="/" />)

    const exploreLink = screen.getByRole('link', { name: /explore/i })
    expect(exploreLink).toHaveAttribute('href', '/explore')

    const portfolioLink = screen.getByRole('link', { name: /portfolio/i })
    expect(portfolioLink).toHaveAttribute('href', '/portfolio')
  })

  it('renders icons for each navigation item', () => {
    render(<BottomNav items={navItems} currentPath="/" />)

    // Check that icons are rendered (using data-testid or SVG)
    const icons = screen.getAllByTestId(/nav-icon-/i)
    expect(icons).toHaveLength(4)
  })

  it('applies correct styling classes', () => {
    const { container } = render(<BottomNav items={navItems} currentPath="/" />)

    const nav = container.querySelector('nav')
    expect(nav).toHaveClass(
      'fixed',
      'bottom-0',
      'left-0',
      'right-0',
      'border-t',
      'bg-background'
    )
  })

  it('renders with mobile-first responsive classes', () => {
    const { container } = render(<BottomNav items={navItems} currentPath="/" />)

    const nav = container.querySelector('nav')
    expect(nav).toHaveClass('max-w-[430px]', 'mx-auto')
  })
})
