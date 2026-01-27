/**
 * MarketFilters Component
 * Search, category selection, and advanced filters for markets
 */
'use client'

import { useState, useMemo, useEffect } from 'react'
import { Search, SlidersHorizontal, X, Grid3x3, Building2, Trophy, Coins, Star } from 'lucide-react'
import { cn } from '@/lib/utils'
import { useDebounce } from '@/hooks/useDebounce'

export interface Category {
  id: string
  name: string
  icon: string
}

export interface MarketFiltersProps {
  categories: Category[]
  selectedCategory?: string
  searchQuery?: string
  filters?: FilterValues
  onCategoryChange?: (categoryId: string) => void
  onSearchChange?: (query: string) => void
  onFiltersChange?: (filters: FilterValues) => void
  onClearFilters?: () => void
  onSortChange?: (sortBy: SortOption) => void
  searchLoading?: boolean
  defaultFilterPanelOpen?: boolean
  className?: string
}

export interface FilterValues {
  minPrice?: number
  maxPrice?: number
  minVolume?: number
  maxVolume?: number
  activeOnly?: boolean
  sortBy?: SortOption
}

export type SortOption = 'trending' | 'volume' | 'newest' | 'price-high' | 'price-low'

const sortOptions: { value: SortOption; label: string }[] = [
  { value: 'trending', label: 'Trending' },
  { value: 'volume', label: 'Volume' },
  { value: 'newest', label: 'Newest' },
  { value: 'price-high', label: 'Price (High to Low)' },
  { value: 'price-low', label: 'Price (Low to High)' },
]

const iconMap: Record<string, React.ComponentType<{ className?: string }>> = {
  Grid3x3,
  Building2,
  Trophy,
  Coins,
  Star,
}

export function MarketFilters({
  categories,
  selectedCategory = 'all',
  searchQuery = '',
  filters = {},
  onCategoryChange,
  onSearchChange,
  onFiltersChange,
  onClearFilters,
  onSortChange,
  searchLoading = false,
  defaultFilterPanelOpen = false,
  className,
}: MarketFiltersProps) {
  const [filterPanelOpen, setFilterPanelOpen] = useState(defaultFilterPanelOpen)
  const [localFilters, setLocalFilters] = useState<FilterValues>(filters)
  const [searchInput, setSearchInput] = useState(searchQuery)

  // Debounce search input
  const debouncedSearch = useDebounce(searchInput, 500)

  // Call onSearchChange when debounced value changes
  useEffect(() => {
    if (debouncedSearch !== searchQuery && onSearchChange) {
      onSearchChange(debouncedSearch)
    }
  }, [debouncedSearch, searchQuery, onSearchChange])

  // Calculate active filter count
  const activeFilterCount = useMemo(() => {
    let count = 0
    if (selectedCategory !== 'all') count++
    if (searchQuery.trim()) count++
    if (filters.minPrice !== undefined) count++
    if (filters.maxPrice !== undefined) count++
    if (filters.minVolume !== undefined) count++
    if (filters.maxVolume !== undefined) count++
    if (filters.activeOnly) count++
    return count
  }, [selectedCategory, searchQuery, filters])

  // Check if local filters differ from applied filters
  const hasFilterChanges = useMemo(() => {
    return JSON.stringify(localFilters) !== JSON.stringify(filters)
  }, [localFilters, filters])

  const handleCategoryClick = (categoryId: string) => {
    if (onCategoryChange) {
      onCategoryChange(categoryId)
    }
  }

  const handleFilterChange = (key: keyof FilterValues, value: any) => {
    setLocalFilters((prev) => ({ ...prev, [key]: value }))
  }

  const handleApplyFilters = () => {
    if (onFiltersChange) {
      onFiltersChange(localFilters)
    }
    setFilterPanelOpen(false)
  }

  const handleClearFilters = () => {
    const emptyFilters: FilterValues = {}
    setLocalFilters(emptyFilters)
    if (onClearFilters) {
      onClearFilters()
    }
    setFilterPanelOpen(false)
  }

  const handleSearchChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    setSearchInput(e.target.value)
  }

  return (
    <div data-testid="market-filters" className={cn('space-y-4', className)}>
      {/* Search and Filter Button Row */}
      <div className="flex gap-2">
        {/* Search Input */}
        <div className="relative flex-1">
          <Search className="absolute left-3 top-1/2 -translate-y-1/2 h-4 w-4 text-muted-foreground" />
          <input
            type="text"
            placeholder="Search markets..."
            value={searchInput}
            onChange={handleSearchChange}
            disabled={searchLoading}
            className={cn(
              'w-full pl-10 pr-4 py-2.5',
              'bg-card border rounded-lg',
              'text-sm text-foreground placeholder:text-muted-foreground',
              'focus:outline-none focus:ring-2 focus:ring-primary',
              'disabled:opacity-50 disabled:cursor-not-allowed'
            )}
            data-testid="search-input"
          />
        </div>

        {/* Filter Button */}
        <button
          onClick={() => setFilterPanelOpen(true)}
          aria-label="Filter"
          className={cn(
            'relative px-4 py-2.5',
            'bg-card border rounded-lg',
            'hover:bg-accent transition-colors',
            'focus:outline-none focus:ring-2 focus:ring-primary'
          )}
        >
          <SlidersHorizontal className="h-4 w-4" aria-hidden="true" />
          {activeFilterCount > 0 && (
            <span
              data-testid="filter-badge"
              className={cn(
                'absolute -top-1 -right-1',
                'h-5 w-5 rounded-full',
                'bg-primary text-primary-foreground',
                'text-xs font-medium',
                'flex items-center justify-center'
              )}
            >
              {activeFilterCount}
            </span>
          )}
        </button>
      </div>

      {/* Category Chips */}
      <div className="flex gap-2 overflow-x-auto pb-2 scrollbar-hide">
        {categories.map((category) => {
          const Icon = iconMap[category.icon] || Grid3x3
          const isSelected = selectedCategory === category.id

          return (
            <button
              key={category.id}
              onClick={() => handleCategoryClick(category.id)}
              className={cn(
                'flex items-center gap-1.5 px-3 py-1.5 rounded-full',
                'text-sm font-medium whitespace-nowrap',
                'transition-colors',
                isSelected
                  ? 'bg-primary text-primary-foreground'
                  : 'bg-card border text-foreground hover:bg-accent',
                'focus:outline-none focus:ring-2 focus:ring-primary'
              )}
            >
              <Icon className="h-3.5 w-3.5" />
              {category.name}
            </button>
          )
        })}
      </div>

      {/* Filter Panel (Slide-over) */}
      {filterPanelOpen && (
        <>
          {/* Backdrop */}
          <div
            className="fixed inset-0 bg-black/50 z-40"
            onClick={() => setFilterPanelOpen(false)}
            data-testid="filter-backdrop"
          />

          {/* Panel */}
          <div
            data-testid="filter-panel"
            className={cn(
              'fixed right-0 top-0 h-full w-full max-w-sm',
              'bg-card border-l shadow-xl z-50',
              'flex flex-col'
            )}
          >
            {/* Panel Header */}
            <div className="flex items-center justify-between p-4 border-b">
              <h2 className="text-lg font-semibold text-foreground">Filters</h2>
              <button
                onClick={() => setFilterPanelOpen(false)}
                className={cn(
                  'p-2 rounded-md',
                  'hover:bg-accent',
                  'focus:outline-none focus:ring-2 focus:ring-primary'
                )}
                aria-label="Close"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            {/* Panel Content */}
            <div className="flex-1 overflow-y-auto p-4 space-y-6">
              {/* Price Range */}
              <div className="space-y-3">
                <h3 className="text-sm font-medium text-foreground">Price Range (¢)</h3>
                <div className="grid grid-cols-2 gap-3">
                  <div>
                    <label htmlFor="min-price" className="sr-only">
                      Min Price
                    </label>
                    <input
                      id="min-price"
                      type="number"
                      min="0"
                      max="100"
                      placeholder="Min"
                      value={localFilters.minPrice ?? ''}
                      onChange={(e) =>
                        handleFilterChange(
                          'minPrice',
                          e.target.value ? parseInt(e.target.value) : undefined
                        )
                      }
                      className={cn(
                        'w-full px-3 py-2',
                        'bg-background border rounded-md',
                        'text-sm text-foreground placeholder:text-muted-foreground',
                        'focus:outline-none focus:ring-2 focus:ring-primary'
                      )}
                      aria-label="Min price"
                    />
                  </div>
                  <div>
                    <label htmlFor="max-price" className="sr-only">
                      Max Price
                    </label>
                    <input
                      id="max-price"
                      type="number"
                      min="0"
                      max="100"
                      placeholder="Max"
                      value={localFilters.maxPrice ?? ''}
                      onChange={(e) =>
                        handleFilterChange(
                          'maxPrice',
                          e.target.value ? parseInt(e.target.value) : undefined
                        )
                      }
                      className={cn(
                        'w-full px-3 py-2',
                        'bg-background border rounded-md',
                        'text-sm text-foreground placeholder:text-muted-foreground',
                        'focus:outline-none focus:ring-2 focus:ring-primary'
                      )}
                      aria-label="Max price"
                    />
                  </div>
                </div>
              </div>

              {/* Volume Range */}
              <div className="space-y-3">
                <h3 className="text-sm font-medium text-foreground">Volume Range ($)</h3>
                <div className="grid grid-cols-2 gap-3">
                  <div>
                    <label htmlFor="min-volume" className="sr-only">
                      Min Volume
                    </label>
                    <input
                      id="min-volume"
                      type="number"
                      min="0"
                      placeholder="Min"
                      value={localFilters.minVolume ?? ''}
                      onChange={(e) =>
                        handleFilterChange(
                          'minVolume',
                          e.target.value ? parseInt(e.target.value) : undefined
                        )
                      }
                      className={cn(
                        'w-full px-3 py-2',
                        'bg-background border rounded-md',
                        'text-sm text-foreground placeholder:text-muted-foreground',
                        'focus:outline-none focus:ring-2 focus:ring-primary'
                      )}
                      aria-label="Min volume"
                    />
                  </div>
                  <div>
                    <label htmlFor="max-volume" className="sr-only">
                      Max Volume
                    </label>
                    <input
                      id="max-volume"
                      type="number"
                      min="0"
                      placeholder="Max"
                      value={localFilters.maxVolume ?? ''}
                      onChange={(e) =>
                        handleFilterChange(
                          'maxVolume',
                          e.target.value ? parseInt(e.target.value) : undefined
                        )
                      }
                      className={cn(
                        'w-full px-3 py-2',
                        'bg-background border rounded-md',
                        'text-sm text-foreground placeholder:text-muted-foreground',
                        'focus:outline-none focus:ring-2 focus:ring-primary'
                      )}
                      aria-label="Max volume"
                    />
                  </div>
                </div>
              </div>

              {/* Active Only */}
              <div className="flex items-center gap-2">
                <input
                  id="active-only"
                  type="checkbox"
                  checked={localFilters.activeOnly ?? false}
                  onChange={(e) => handleFilterChange('activeOnly', e.target.checked)}
                  className={cn(
                    'h-4 w-4 rounded',
                    'border-primary text-primary',
                    'focus:ring-2 focus:ring-primary'
                  )}
                  aria-label="Active only"
                />
                <label
                  htmlFor="active-only"
                  className="text-sm text-foreground cursor-pointer"
                >
                  Active markets only
                </label>
              </div>

              {/* Sort By */}
              <div className="space-y-3">
                <label htmlFor="sort-by" className="text-sm font-medium text-foreground">
                  Sort By
                </label>
                <select
                  id="sort-by"
                  value={localFilters.sortBy ?? 'trending'}
                  onChange={(e) => {
                    const value = e.target.value as SortOption
                    handleFilterChange('sortBy', value)
                    if (onSortChange) onSortChange(value)
                  }}
                  className={cn(
                    'w-full px-3 py-2',
                    'bg-background border rounded-md',
                    'text-sm text-foreground',
                    'focus:outline-none focus:ring-2 focus:ring-primary'
                  )}
                  aria-label="Sort by"
                >
                  {sortOptions.map((option) => (
                    <option key={option.value} value={option.value}>
                      {option.label}
                    </option>
                  ))}
                </select>
              </div>
            </div>

            {/* Panel Footer */}
            <div className="flex gap-3 p-4 border-t">
              <button
                onClick={handleClearFilters}
                className={cn(
                  'flex-1 px-4 py-2.5',
                  'bg-background border rounded-lg',
                  'text-sm font-medium text-foreground',
                  'hover:bg-accent transition-colors',
                  'focus:outline-none focus:ring-2 focus:ring-primary'
                )}
              >
                Clear All
              </button>
              <button
                onClick={handleApplyFilters}
                disabled={!hasFilterChanges}
                className={cn(
                  'flex-1 px-4 py-2.5',
                  'bg-primary text-primary-foreground rounded-lg',
                  'text-sm font-medium',
                  'hover:opacity-90 transition-opacity',
                  'focus:outline-none focus:ring-2 focus:ring-primary',
                  'disabled:opacity-50 disabled:cursor-not-allowed'
                )}
              >
                Apply
              </button>
            </div>
          </div>
        </>
      )}
    </div>
  )
}
