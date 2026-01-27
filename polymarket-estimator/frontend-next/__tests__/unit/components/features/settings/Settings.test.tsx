/**
 * TDD Phase 5: Portfolio & Settings
 * Test: Settings Component
 * Status: RED - Component doesn't exist yet, tests will fail
 */
import { describe, it, expect, vi } from 'vitest'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { Settings } from '@/components/features/settings/Settings'

describe('Settings', () => {
  const defaultProps = {
    user: {
      id: 'user-1',
      email: 'user@example.com',
      username: 'testuser',
      avatar: 'https://example.com/avatar.png',
    },
    onLogout: vi.fn(),
    onSave: vi.fn(),
  }

  it('renders settings container', () => {
    render(<Settings {...defaultProps} />)

    expect(screen.getByTestId('settings')).toBeInTheDocument()
  })

  it('renders settings sections', () => {
    render(<Settings {...defaultProps} />)

    // Component has different section names - checking for the actual headings
    expect(screen.getByText('Account')).toBeInTheDocument()
    expect(screen.getByText('Notifications')).toBeInTheDocument()
    expect(screen.getByText('Appearance')).toBeInTheDocument()
    expect(screen.getByText('About')).toBeInTheDocument()
  })

  it('renders user profile information', () => {
    render(<Settings {...defaultProps} />)

    expect(screen.getByText('testuser')).toBeInTheDocument()
    expect(screen.getByText('user@example.com')).toBeInTheDocument()
  })

  it('renders avatar when provided', () => {
    render(<Settings {...defaultProps} />)

    const avatar = screen.getByRole('img', { name: /testuser/i })
    expect(avatar).toHaveAttribute('src', 'https://example.com/avatar.png')
  })

  it('shows edit profile button', () => {
    render(<Settings {...defaultProps} />)

    expect(screen.getByRole('button', { name: /edit profile/i })).toBeInTheDocument()
  })

  it('calls onLogout when logout button is clicked', async () => {
    const user = userEvent.setup()

    render(<Settings {...defaultProps} />)

    // The logout button is the one with LogOut icon
    const logoutButtons = screen.getAllByRole('button')
    const logoutButton = logoutButtons.find(b => b.textContent === '')
    await user.click(logoutButton!)

    expect(defaultProps.onLogout).toHaveBeenCalled()
  })

  it('toggles notification switches', async () => {
    const user = userEvent.setup()

    render(<Settings {...defaultProps} />)

    const pushSwitch = screen.getByRole('switch', { name: /push notifications/i })
    await user.click(pushSwitch)

    // Toggle should flip the aria-checked attribute
    expect(pushSwitch).toHaveAttribute('aria-checked', 'false')
  })

  it('toggles email toggle', async () => {
    const user = userEvent.setup()

    render(<Settings {...defaultProps} />)

    const emailSwitch = screen.getByRole('switch', { name: /email notifications/i })
    await user.click(emailSwitch)

    // Toggle should flip the aria-checked attribute
    expect(emailSwitch).toHaveAttribute('aria-checked', 'false')
  })

  it('renders theme selector', () => {
    render(<Settings {...defaultProps} />)

    expect(screen.getByRole('combobox', { name: /theme/i })).toBeInTheDocument()
  })

  it('changes theme selection', async () => {
    const user = userEvent.setup()

    render(<Settings {...defaultProps} />)

    const themeSelect = screen.getByRole('combobox', { name: /theme/i })
    await user.selectOptions(themeSelect, 'dark')

    expect(themeSelect).toHaveValue('dark')
  })

  it('renders currency selector', () => {
    render(<Settings {...defaultProps} />)

    expect(screen.getByRole('combobox', { name: /currency/i })).toBeInTheDocument()
  })

  it('changes currency selection', async () => {
    const user = userEvent.setup()

    render(<Settings {...defaultProps} />)

    const currencySelect = screen.getByRole('combobox', { name: /currency/i })
    await user.selectOptions(currencySelect, 'EUR')

    expect(currencySelect).toHaveValue('EUR')
  })

  it('shows app version', () => {
    render(<Settings {...defaultProps} version="1.0.0" />)

    // Version is displayed as just the number
    expect(screen.getByText('1.0.0')).toBeInTheDocument()
  })

  it('links to privacy policy', () => {
    render(<Settings {...defaultProps} />)

    const link = screen.getByRole('link', { name: /privacy policy/i })
    expect(link).toHaveAttribute('href', '/privacy')
  })

  it('links to terms of service', () => {
    render(<Settings {...defaultProps} />)

    const link = screen.getByRole('link', { name: /terms/i })
    expect(link).toHaveAttribute('href', '/terms')
  })

  it('applies custom className', () => {
    const { container } = render(<Settings {...defaultProps} className="custom-class" />)

    const wrapper = container.querySelector('[data-testid="settings"]')
    expect(wrapper).toHaveClass('custom-class')
  })

  it('calls onSave when save button is clicked', async () => {
    const user = userEvent.setup()
    const onSave = vi.fn()

    render(<Settings {...defaultProps} onSave={onSave} />)

    const saveButton = screen.getByRole('button', { name: /save/i })
    await user.click(saveButton)

    expect(onSave).toHaveBeenCalled()
  })

  it('renders compact variant when compact is true', () => {
    const { container } = render(<Settings {...defaultProps} compact />)

    const wrapper = container.querySelector('[data-testid="settings"]')
    expect(wrapper).toHaveClass('compact')
  })

  it('shows loading state when saving', async () => {
    const user = userEvent.setup()
    const onSave = vi.fn(() => new Promise(resolve => setTimeout(resolve, 100)))

    render(<Settings {...defaultProps} onSave={onSave} />)

    const saveButton = screen.getByRole('button', { name: /save/i })
    await user.click(saveButton)

    expect(screen.getByTestId('settings-saving')).toBeInTheDocument()
  })

  it('hides save button when showSave is false', () => {
    render(<Settings {...defaultProps} showSave={false} />)

    expect(screen.queryByRole('button', { name: /save/i })).not.toBeInTheDocument()
  })

  it('displays default avatar when not provided', () => {
    render(<Settings {...defaultProps} user={{ ...defaultProps.user, avatar: undefined }} />)

    // Should show default avatar placeholder
    expect(screen.getByTestId('default-avatar')).toBeInTheDocument()
  })
})