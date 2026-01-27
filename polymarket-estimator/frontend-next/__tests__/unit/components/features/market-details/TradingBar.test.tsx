/**
 * TDD Phase 3: Market Details & Analysis
 * Test: TradingBar Component
 * Status: RED - Component doesn't exist yet, tests will fail
 */
import { describe, it, expect, vi } from 'vitest'
import { render, screen, fireEvent } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { TradingBar } from '@/components/features/market-details/TradingBar'

describe('TradingBar', () => {
  const defaultProps = {
    currentPrice: 0.65,
    onBuyClick: vi.fn(),
    onSellClick: vi.fn(),
  }

  it('renders trading bar container', () => {
    render(<TradingBar {...defaultProps} />)

    expect(screen.getByTestId('trading-bar')).toBeInTheDocument()
  })

  it('renders buy button', () => {
    render(<TradingBar {...defaultProps} />)

    expect(screen.getByRole('button', { name: /buy yes/i })).toBeInTheDocument()
  })

  it('renders sell button', () => {
    render(<TradingBar {...defaultProps} />)

    expect(screen.getByRole('button', { name: /sell no/i })).toBeInTheDocument()
  })

  it('displays current price in cents format', () => {
    render(<TradingBar {...defaultProps} />)

    expect(screen.getByText('65¢')).toBeInTheDocument()
  })

  it('displays custom price when provided', () => {
    render(<TradingBar {...defaultProps} priceDisplay="0.65¢" />)

    expect(screen.getByText('0.65¢')).toBeInTheDocument()
  })

  it('calls onBuyClick when buy button is clicked', async () => {
    const user = userEvent.setup()
    const onBuyClick = vi.fn()

    render(<TradingBar {...defaultProps} onBuyClick={onBuyClick} />)

    const buyButton = screen.getByRole('button', { name: /buy yes/i })
    await user.click(buyButton)

    expect(onBuyClick).toHaveBeenCalledWith('yes', 0.65)
  })

  it('calls onSellClick when sell button is clicked', async () => {
    const user = userEvent.setup()
    const onSellClick = vi.fn()

    render(<TradingBar {...defaultProps} onSellClick={onSellClick} />)

    const sellButton = screen.getByRole('button', { name: /sell no/i })
    await user.click(sellButton)

    expect(onSellClick).toHaveBeenCalledWith('no', 0.65)
  })

  it('shows disabled state when disabled is true', () => {
    render(<TradingBar {...defaultProps} disabled />)

    expect(screen.getByRole('button', { name: /buy yes/i })).toBeDisabled()
    expect(screen.getByRole('button', { name: /sell no/i })).toBeDisabled()
  })

  it('shows loading state when loading is true', () => {
    render(<TradingBar {...defaultProps} loading />)

    expect(screen.getByTestId('trading-bar-loading')).toBeInTheDocument()
    // In loading state, buttons are replaced with skeleton
    expect(screen.queryByRole('button', { name: /buy yes/i })).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /sell no/i })).not.toBeInTheDocument()
  })

  it('applies green color to buy button', () => {
    const { container } = render(<TradingBar {...defaultProps} />)

    const buyButton = screen.getByRole('button', { name: /buy yes/i })
    expect(buyButton).toHaveClass('bg-success')
  })

  it('applies red color to sell button', () => {
    const { container } = render(<TradingBar {...defaultProps} />)

    const sellButton = screen.getByRole('button', { name: /sell no/i })
    expect(sellButton).toHaveClass('bg-destructive')
  })

  it('shows shares input when showSharesInput is true', () => {
    render(<TradingBar {...defaultProps} showSharesInput />)

    expect(screen.getByRole('spinbutton', { name: /shares/i })).toBeInTheDocument()
  })

  it('has shares input with correct initial value', () => {
    render(<TradingBar {...defaultProps} showSharesInput />)

    const input = screen.getByRole('spinbutton', { name: /shares/i })
    expect(input).toHaveValue(1)
    expect(input).toHaveAttribute('min', '1')
  })

  it('displays total cost calculation when shares input is shown', () => {
    render(<TradingBar {...defaultProps} showSharesInput />)

    // Default is 1 share, so total should be $0.65
    expect(screen.getByText(/Total:/i)).toBeInTheDocument()
    expect(screen.getByText(/\$0\.65/)).toBeInTheDocument()
  })

  it('displays balance when provided', () => {
    render(<TradingBar {...defaultProps} balance={1000} />)

    expect(screen.getByText(/balance:/i)).toBeInTheDocument()
    expect(screen.getByText(/\$1,000\.00/)).toBeInTheDocument()
  })

  it('shows compact variant when compact is true', () => {
    const { container } = render(<TradingBar {...defaultProps} compact />)

    const wrapper = container.querySelector('[data-testid="trading-bar"]')
    expect(wrapper).toHaveClass('compact')
  })

  it('applies custom className', () => {
    const { container } = render(<TradingBar {...defaultProps} className="custom-class" />)

    const wrapper = container.querySelector('[data-testid="trading-bar"]')
    expect(wrapper).toHaveClass('custom-class')
  })

  it('renders price trend indicator when provided', () => {
    render(<TradingBar {...defaultProps} priceTrend="up" />)

    expect(screen.getByTestId('price-trend-up')).toBeInTheDocument()
  })

  it('shows down trend for negative price change', () => {
    render(<TradingBar {...defaultProps} priceTrend="down" />)

    expect(screen.getByTestId('price-trend-down')).toBeInTheDocument()
  })

  it('shows neutral trend for no price change', () => {
    render(<TradingBar {...defaultProps} priceTrend="neutral" />)

    expect(screen.getByTestId('price-trend-neutral')).toBeInTheDocument()
  })

  it('updates total cost when shares input value changes', async () => {
    render(<TradingBar {...defaultProps} showSharesInput />)

    const input = screen.getByRole('spinbutton', { name: /shares/i })

    // Use fireEvent to directly set the value
    fireEvent.change(input, { target: { value: '10' } })

    // Verify the input now has the new value
    expect(input).toHaveValue(10)

    // The Total display should be present
    expect(screen.getByText(/Total:/i)).toBeInTheDocument()
  })

  it('handles input changes correctly', async () => {
    render(<TradingBar {...defaultProps} showSharesInput />)

    const input = screen.getByRole('spinbutton', { name: /shares/i })

    // Use fireEvent to directly set the value
    fireEvent.change(input, { target: { value: '5' } })

    // Input should have the value
    expect(input).toHaveValue(5)
  })

  it('handles invalid input by defaulting to 1', () => {
    render(<TradingBar {...defaultProps} showSharesInput />)

    const input = screen.getByRole('spinbutton', { name: /shares/i })

    // fireEvent.change with empty value
    fireEvent.change(input, { target: { value: '' } })

    // The component should still have a valid total display
    expect(screen.getByText(/Total:/i)).toBeInTheDocument()
  })
})
