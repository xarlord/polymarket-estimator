/**
 * TDD Phase 2: Core Screens
 * Test: MarketFilters Component
 * Status: RED - Component doesn't exist yet, tests will fail
 */
import { describe, it, expect, vi, beforeEach } from 'vitest'
import { render, screen, fireEvent, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MarketFilters } from '@/components/features/markets/MarketFilters'

// Mock useDebounce hook
vi.mock('@/hooks/useDebounce', () => ({
  useDebounce: (value: any) => value,
}))

describe('MarketFilters', () => {
  const defaultCategories = [
    { id: 'all', name: 'All', icon: 'Grid3x3' },
    { id: 'politics', name: 'Politics', icon: 'Building2' },
    { id: 'sports', name: 'Sports', icon: 'Trophy' },
    { id: 'crypto', name: 'Crypto', icon: 'Coins' },
    { id: 'pop-culture', name: 'Pop Culture', icon: 'Star' },
  ]

  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('renders search input', () => {
    render(<MarketFilters categories={defaultCategories} />)

    expect(screen.getByPlaceholderText(/search markets/i)).toBeInTheDocument()
  })

  it('renders all category chips', () => {
    render(<MarketFilters categories={defaultCategories} />)

    expect(screen.getByText('All')).toBeInTheDocument()
    expect(screen.getByText('Politics')).toBeInTheDocument()
    expect(screen.getByText('Sports')).toBeInTheDocument()
    expect(screen.getByText('Crypto')).toBeInTheDocument()
    expect(screen.getByText('Pop Culture')).toBeInTheDocument()
  })

  it('renders filter button', () => {
    render(<MarketFilters categories={defaultCategories} />)

    expect(screen.getByRole('button', { name: /filter/i })).toBeInTheDocument()
  })

  it('calls onSearchChange when search input changes', async () => {
    const user = userEvent.setup()
    const onSearchChange = vi.fn()

    render(<MarketFilters categories={defaultCategories} onSearchChange={onSearchChange} />)

    const searchInput = screen.getByPlaceholderText(/search markets/i)
    await user.type(searchInput, 'bitcoin')

    expect(onSearchChange).toHaveBeenCalledWith('bitcoin')
  })

  it('calls onCategoryChange when category chip is clicked', async () => {
    const user = userEvent.setup()
    const onCategoryChange = vi.fn()

    render(<MarketFilters categories={defaultCategories} onCategoryChange={onCategoryChange} />)

    const politicsButton = screen.getByText('Politics')
    await user.click(politicsButton)

    expect(onCategoryChange).toHaveBeenCalledWith('politics')
  })

  it('highlights selected category', () => {
    render(<MarketFilters categories={defaultCategories} selectedCategory="sports" />)

    const sportsButton = screen.getByText('Sports')
    expect(sportsButton).toHaveClass('bg-primary', 'text-primary-foreground')
  })

  it('does not highlight other categories when one is selected', () => {
    render(<MarketFilters categories={defaultCategories} selectedCategory="sports" />)

    const politicsButton = screen.getByText('Politics')
    expect(politicsButton).not.toHaveClass('bg-primary', 'text-primary-foreground')
  })

  it('shows active filter count when filters are applied', () => {
    render(
      <MarketFilters
        categories={defaultCategories}
        selectedCategory="crypto"
        searchQuery="bitcoin"
      />
    )

    expect(screen.getByTestId('filter-badge')).toHaveTextContent('2')
  })

  it('does not show filter badge when no filters applied', () => {
    render(<MarketFilters categories={defaultCategories} />)

    expect(screen.queryByTestId('filter-badge')).not.toBeInTheDocument()
  })

  it('opens filter panel when filter button is clicked', async () => {
    const user = userEvent.setup()

    render(<MarketFilters categories={defaultCategories} />)

    const filterButton = screen.getByRole('button', { name: /filter/i })
    await user.click(filterButton)

    expect(screen.getByTestId('filter-panel')).toBeInTheDocument()
  })

  it('closes filter panel when close button is clicked', async () => {
    const user = userEvent.setup()

    render(<MarketFilters categories={defaultCategories} defaultFilterPanelOpen />)

    const closeButton = screen.getByRole('button', { name: /close/i })
    await user.click(closeButton)

    expect(screen.queryByTestId('filter-panel')).not.toBeInTheDocument()
  })

  it('calls onFiltersChange when applying filters in panel', async () => {
    const user = userEvent.setup()
    const onFiltersChange = vi.fn()

    render(
      <MarketFilters
        categories={defaultCategories}
        defaultFilterPanelOpen
        onFiltersChange={onFiltersChange}
      />
    )

    // Click a filter option
    const activeOnlyCheckbox = screen.getByRole('checkbox', { name: /active only/i })
    await user.click(activeOnlyCheckbox)

    // Click apply button
    const applyButton = screen.getByRole('button', { name: /apply/i })
    await user.click(applyButton)

    expect(onFiltersChange).toHaveBeenCalled()
  })

  it('resets all filters when clear button is clicked', async () => {
    const user = userEvent.setup()
    const onClearFilters = vi.fn()

    render(
      <MarketFilters
        categories={defaultCategories}
        selectedCategory="crypto"
        searchQuery="bitcoin"
        onClearFilters={onClearFilters}
        defaultFilterPanelOpen
      />
    )

    const clearButton = screen.getByRole('button', { name: /clear all/i })
    await user.click(clearButton)

    expect(onClearFilters).toHaveBeenCalled()
  })

  it('disables apply button when no changes in filter panel', () => {
    render(
      <MarketFilters
        categories={defaultCategories}
        defaultFilterPanelOpen
      />
    )

    const applyButton = screen.getByRole('button', { name: /apply/i })
    expect(applyButton).toBeDisabled()
  })

  it('renders min price filter input', () => {
    render(<MarketFilters categories={defaultCategories} defaultFilterPanelOpen />)

    expect(screen.getByLabelText(/min price/i)).toBeInTheDocument()
  })

  it('renders max price filter input', () => {
    render(<MarketFilters categories={defaultCategories} defaultFilterPanelOpen />)

    expect(screen.getByLabelText(/max price/i)).toBeInTheDocument()
  })

  it('renders min volume filter input', () => {
    render(<MarketFilters categories={defaultCategories} defaultFilterPanelOpen />)

    expect(screen.getByLabelText(/min volume/i)).toBeInTheDocument()
  })

  it('renders max volume filter input', () => {
    render(<MarketFilters categories={defaultCategories} defaultFilterPanelOpen />)

    expect(screen.getByLabelText(/max volume/i)).toBeInTheDocument()
  })

  it('renders status filter checkbox (active only)', () => {
    render(<MarketFilters categories={defaultCategories} defaultFilterPanelOpen />)

    expect(screen.getByRole('checkbox', { name: /active only/i })).toBeInTheDocument()
  })

  it('renders sort by dropdown', () => {
    render(<MarketFilters categories={defaultCategories} defaultFilterPanelOpen />)

    expect(screen.getByLabelText(/sort by/i)).toBeInTheDocument()
  })

  it('displays current filter values when filters are applied', () => {
    render(
      <MarketFilters
        categories={defaultCategories}
        defaultFilterPanelOpen
        filters={{
          minPrice: 10,
          maxPrice: 90,
          minVolume: 1000000,
          maxVolume: 10000000,
          activeOnly: true,
          sortBy: 'volume',
        }}
      />
    )

    expect(screen.getByDisplayValue('10')).toBeInTheDocument()
    expect(screen.getByDisplayValue('90')).toBeInTheDocument()
    expect(screen.getByRole('checkbox', { name: /active only/i })).toBeChecked()
  })

  it('calls onSortChange when sort option changes', async () => {
    const user = userEvent.setup()
    const onSortChange = vi.fn()

    render(
      <MarketFilters
        categories={defaultCategories}
        defaultFilterPanelOpen
        onSortChange={onSortChange}
      />
    )

    const sortSelect = screen.getByLabelText(/sort by/i)
    await user.selectOptions(sortSelect, 'volume')

    expect(onSortChange).toHaveBeenCalledWith('volume')
  })

  it('applies custom className to container', () => {
    const { container } = render(
      <MarketFilters categories={defaultCategories} className="custom-class" />
    )

    const wrapper = container.querySelector('[data-testid="market-filters"]')
    expect(wrapper).toHaveClass('custom-class')
  })

  it('shows loading state in search input when searchLoading is true', () => {
    render(<MarketFilters categories={defaultCategories} searchLoading />)

    const searchInput = screen.getByPlaceholderText(/search markets/i)
    expect(searchInput).toBeDisabled()
  })

  it('updates local filter state when min price input changes', async () => {
    const user = userEvent.setup()

    render(
      <MarketFilters
        categories={defaultCategories}
        defaultFilterPanelOpen
      />
    )

    const minPriceInput = screen.getByLabelText(/min price/i)
    await user.clear(minPriceInput)
    await user.type(minPriceInput, '25')

    expect(minPriceInput).toHaveValue(25)
  })

  it('calls onFiltersChange when Apply button is clicked after changing min price', async () => {
    const user = userEvent.setup()
    const onFiltersChange = vi.fn()

    render(
      <MarketFilters
        categories={defaultCategories}
        defaultFilterPanelOpen
        onFiltersChange={onFiltersChange}
      />
    )

    const minPriceInput = screen.getByLabelText(/min price/i)
    await user.clear(minPriceInput)
    await user.type(minPriceInput, '25')

    const applyButton = screen.getByRole('button', { name: /apply/i })
    await user.click(applyButton)

    expect(onFiltersChange).toHaveBeenCalledWith(expect.objectContaining({ minPrice: 25 }))
  })

  it('calls onFiltersChange when Apply button is clicked after changing max price', async () => {
    const user = userEvent.setup()
    const onFiltersChange = vi.fn()

    render(
      <MarketFilters
        categories={defaultCategories}
        defaultFilterPanelOpen
        onFiltersChange={onFiltersChange}
      />
    )

    const maxPriceInput = screen.getByLabelText(/max price/i)
    await user.clear(maxPriceInput)
    await user.type(maxPriceInput, '75')

    const applyButton = screen.getByRole('button', { name: /apply/i })
    await user.click(applyButton)

    expect(onFiltersChange).toHaveBeenCalledWith(expect.objectContaining({ maxPrice: 75 }))
  })

  it('calls onFiltersChange when Apply button is clicked after changing min volume', async () => {
    const user = userEvent.setup()
    const onFiltersChange = vi.fn()

    render(
      <MarketFilters
        categories={defaultCategories}
        defaultFilterPanelOpen
        onFiltersChange={onFiltersChange}
      />
    )

    const minVolumeInput = screen.getByLabelText(/min volume/i)
    await user.clear(minVolumeInput)
    await user.type(minVolumeInput, '500000')

    const applyButton = screen.getByRole('button', { name: /apply/i })
    await user.click(applyButton)

    expect(onFiltersChange).toHaveBeenCalledWith(expect.objectContaining({ minVolume: 500000 }))
  })

  it('calls onFiltersChange when Apply button is clicked after changing max volume', async () => {
    const user = userEvent.setup()
    const onFiltersChange = vi.fn()

    render(
      <MarketFilters
        categories={defaultCategories}
        defaultFilterPanelOpen
        onFiltersChange={onFiltersChange}
      />
    )

    const maxVolumeInput = screen.getByLabelText(/max volume/i)
    await user.clear(maxVolumeInput)
    await user.type(maxVolumeInput, '2000000')

    const applyButton = screen.getByRole('button', { name: /apply/i })
    await user.click(applyButton)

    expect(onFiltersChange).toHaveBeenCalledWith(expect.objectContaining({ maxVolume: 2000000 }))
  })

  it('toggles activeOnly checkbox and updates local state when clicked', async () => {
    const user = userEvent.setup()

    render(
      <MarketFilters
        categories={defaultCategories}
        defaultFilterPanelOpen
      />
    )

    const activeOnlyCheckbox = screen.getByRole('checkbox', { name: /active only/i })
    expect(activeOnlyCheckbox).not.toBeChecked()

    await user.click(activeOnlyCheckbox)
    expect(activeOnlyCheckbox).toBeChecked()
  })

  it('calls onFiltersChange with activeOnly when Apply button is clicked', async () => {
    const user = userEvent.setup()
    const onFiltersChange = vi.fn()

    render(
      <MarketFilters
        categories={defaultCategories}
        defaultFilterPanelOpen
        onFiltersChange={onFiltersChange}
      />
    )

    const activeOnlyCheckbox = screen.getByRole('checkbox', { name: /active only/i })
    await user.click(activeOnlyCheckbox)

    const applyButton = screen.getByRole('button', { name: /apply/i })
    await user.click(applyButton)

    expect(onFiltersChange).toHaveBeenCalledWith(expect.objectContaining({ activeOnly: true }))
  })

  it('calls onClearFilters and resets local filters when Clear All button is clicked', async () => {
    const user = userEvent.setup()
    const onClearFilters = vi.fn()

    render(
      <MarketFilters
        categories={defaultCategories}
        defaultFilterPanelOpen
        filters={{ minPrice: 10, maxPrice: 90 }}
        onClearFilters={onClearFilters}
      />
    )

    const clearButton = screen.getByRole('button', { name: /clear all/i })
    await user.click(clearButton)

    expect(onClearFilters).toHaveBeenCalled()
    // Filter panel should close after clearing
    expect(screen.queryByTestId('filter-panel')).not.toBeInTheDocument()
  })
})
