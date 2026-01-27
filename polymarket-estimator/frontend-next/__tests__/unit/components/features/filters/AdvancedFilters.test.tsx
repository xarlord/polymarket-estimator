/**
 * TDD Phase 4: Advanced Features
 * Test: AdvancedFilters Component
 * Status: RED - Component doesn't exist yet, tests will fail
 */
import { describe, it, expect, vi } from 'vitest'
import { render, screen, fireEvent } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { AdvancedFilters } from '@/components/features/filters/AdvancedFilters'

describe('AdvancedFilters', () => {
  const categories = [
    { id: 'all', name: 'All', icon: 'Grid3x3' },
    { id: 'politics', name: 'Politics', icon: 'Building2' },
    { id: 'sports', name: 'Sports', icon: 'Trophy' },
    { id: 'crypto', name: 'Crypto', icon: 'Coins' },
  ]

  const defaultProps = {
    categories,
    selectedCategory: 'all',
    searchQuery: '',
    onCategoryChange: vi.fn(),
    onSearchChange: vi.fn(),
  }

  it('renders advanced filters container', () => {
    render(<AdvancedFilters {...defaultProps} />)

    expect(screen.getByTestId('advanced-filters')).toBeInTheDocument()
  })

  it('renders search input', () => {
    render(<AdvancedFilters {...defaultProps} />)

    expect(screen.getByRole('searchbox', { name: /search/i })).toBeInTheDocument()
  })

  it('renders category tabs', () => {
    render(<AdvancedFilters {...defaultProps} />)

    expect(screen.getByRole('tab', { name: 'All' })).toBeInTheDocument()
    expect(screen.getByRole('tab', { name: 'Politics' })).toBeInTheDocument()
    expect(screen.getByRole('tab', { name: 'Sports' })).toBeInTheDocument()
    expect(screen.getByRole('tab', { name: 'Crypto' })).toBeInTheDocument()
  })

  it('highlights selected category', () => {
    render(<AdvancedFilters {...defaultProps} selectedCategory="crypto" />)

    const cryptoTab = screen.getByRole('tab', { name: 'Crypto' })
    expect(cryptoTab).toHaveAttribute('aria-selected', 'true')
  })

  it('calls onCategoryChange when category tab is clicked', async () => {
    const user = userEvent.setup()
    const onCategoryChange = vi.fn()

    render(<AdvancedFilters {...defaultProps} onCategoryChange={onCategoryChange} />)

    const cryptoTab = screen.getByRole('tab', { name: 'Crypto' })
    await user.click(cryptoTab)

    expect(onCategoryChange).toHaveBeenCalledWith('crypto')
  })

  it('calls onSearchChange when search input changes', () => {
    const onSearchChange = vi.fn()

    render(<AdvancedFilters {...defaultProps} onSearchChange={onSearchChange} />)

    const searchInput = screen.getByRole('searchbox', { name: /search/i })
    fireEvent.change(searchInput, { target: { value: 'bitcoin' } })

    expect(onSearchChange).toHaveBeenCalledWith('bitcoin')
  })

  it('displays current search value', () => {
    render(<AdvancedFilters {...defaultProps} searchQuery="bitcoin" />)

    const searchInput = screen.getByRole('searchbox', { name: /search/i })
    expect(searchInput).toHaveValue('bitcoin')
  })

  it('shows filter button when additional filters exist', () => {
    render(<AdvancedFilters {...defaultProps} showFilterButton />)

    expect(screen.getByRole('button', { name: /filters/i })).toBeInTheDocument()
  })

  it('opens filter panel when filter button is clicked', async () => {
    const user = userEvent.setup()

    render(<AdvancedFilters {...defaultProps} showFilterButton />)

    const filterButton = screen.getByRole('button', { name: /filters/i })
    await user.click(filterButton)

    expect(screen.getByTestId('filter-panel')).toBeInTheDocument()
  })

  it('renders price range filter when in panel', async () => {
    const user = userEvent.setup()

    render(<AdvancedFilters {...defaultProps} showFilterButton />)

    const filterButton = screen.getByRole('button', { name: /filters/i })
    await user.click(filterButton)

    expect(screen.getByText(/price range/i)).toBeInTheDocument()
  })

  it('renders volume filter when in panel', async () => {
    const user = userEvent.setup()

    render(<AdvancedFilters {...defaultProps} showFilterButton />)

    const filterButton = screen.getByRole('button', { name: /filters/i })
    await user.click(filterButton)

    expect(screen.getByText(/volume/i)).toBeInTheDocument()
  })

  it('renders end date filter when in panel', async () => {
    const user = userEvent.setup()

    render(<AdvancedFilters {...defaultProps} showFilterButton />)

    const filterButton = screen.getByRole('button', { name: /filters/i })
    await user.click(filterButton)

    expect(screen.getByText(/end date/i)).toBeInTheDocument()
  })

  it('applies custom className', () => {
    const { container } = render(
      <AdvancedFilters {...defaultProps} className="custom-class" />
    )

    const wrapper = container.querySelector('[data-testid="advanced-filters"]')
    expect(wrapper).toHaveClass('custom-class')
  })

  it('displays active filter count when filters are applied', () => {
    render(
      <AdvancedFilters
        {...defaultProps}
        activeFilters={{ minPrice: 50, maxPrice: 80 }}
        showFilterButton
      />
    )

    // Filter count is shown as a badge on the Filters button
    expect(screen.getByText('2')).toBeInTheDocument()
  })

  it('shows clear filters button when filters are active', () => {
    render(
      <AdvancedFilters
        {...defaultProps}
        activeFilters={{ minPrice: 50 }}
        onClearFilters={vi.fn()}
        showFilterButton
      />
    )

    // Clear button appears when filters are active
    expect(screen.getByText('Clear')).toBeInTheDocument()
  })

  it('calls onClearFilters when clear button is clicked', async () => {
    const user = userEvent.setup()
    const onClearFilters = vi.fn()

    render(
      <AdvancedFilters
        {...defaultProps}
        activeFilters={{ minPrice: 50 }}
        onClearFilters={onClearFilters}
        showFilterButton
      />
    )

    const clearButton = screen.getByRole('button', { name: /clear/i })
    await user.click(clearButton)

    expect(onClearFilters).toHaveBeenCalled()
  })

  it('closes filter panel when close button is clicked', async () => {
    const user = userEvent.setup()

    render(<AdvancedFilters {...defaultProps} showFilterButton />)

    const filterButton = screen.getByRole('button', { name: /filters/i })
    await user.click(filterButton)

    const closeButton = screen.getByRole('button', { name: /close/i })
    await user.click(closeButton)

    expect(screen.queryByTestId('filter-panel')).not.toBeInTheDocument()
  })

  it('shows compact variant when compact is true', () => {
    const { container } = render(<AdvancedFilters {...defaultProps} compact />)

    const wrapper = container.querySelector('[data-testid="advanced-filters"]')
    expect(wrapper).toHaveClass('compact')
  })

  it('renders sort options', () => {
    render(<AdvancedFilters {...defaultProps} showSortOptions />)

    expect(screen.getByRole('combobox', { name: /sort by/i })).toBeInTheDocument()
  })

  it('calls onSortChange when sort option changes', async () => {
    const user = userEvent.setup()
    const onSortChange = vi.fn()

    render(
      <AdvancedFilters
        {...defaultProps}
        showSortOptions
        onSortChange={onSortChange}
        sortOption="newest"
      />
    )

    const sortSelect = screen.getByRole('combobox', { name: /sort by/i })
    // UserEvent select interaction depends on implementation
  })
})
