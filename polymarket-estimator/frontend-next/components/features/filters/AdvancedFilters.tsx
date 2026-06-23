/**
 * AdvancedFilters Component
 * Enhanced market filtering with search, categories, and advanced options
 */
'use client'

import { useState } from 'react'
import { Search, SlidersHorizontal, X, ChevronDown } from 'lucide-react'
import { cn } from '@/lib/utils'

export interface Category {
  id: string
  name: string
  icon: string
}

export interface ActiveFilters {
  minPrice?: number
  maxPrice?: number
  minVolume?: number
  endDate?: string
}

export interface AdvancedFiltersProps {
  categories: Category[]
  selectedCategory: string
  searchQuery: string
  onCategoryChange: (category: string) => void
  onSearchChange: (query: string) => void
  activeFilters?: ActiveFilters
  onFiltersChange?: (filters: ActiveFilters) => void
  onClearFilters?: () => void
  showFilterButton?: boolean
  showSortOptions?: boolean
  sortOption?: string
  onSortChange?: (sort: string) => void
  compact?: boolean
  className?: string
}

const SORT_OPTIONS = [
  { value: 'newest', label: 'Newest' },
  { value: 'ending-soon', label: 'Ending Soon' },
  { value: 'volume-high', label: 'Highest Volume' },
  { value: 'volume-low', label: 'Lowest Volume' },
  { value: 'price-high', label: 'Highest Price' },
  { value: 'price-low', label: 'Lowest Price' },
]

export function AdvancedFilters({
  categories,
  selectedCategory,
  searchQuery,
  onCategoryChange,
  onSearchChange,
  activeFilters = {},
  onFiltersChange,
  onClearFilters,
  showFilterButton = true,
  showSortOptions = false,
  sortOption = 'newest',
  onSortChange,
  compact = false,
  className,
}: AdvancedFiltersProps) {
  const [filterPanelOpen, setFilterPanelOpen] = useState(false)

  const handleSearchChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    onSearchChange(e.target.value)
  }

  const handleFilterToggle = () => {
    setFilterPanelOpen(!filterPanelOpen)
  }

  const handleClearFilters = () => {
    onClearFilters?.()
  }

  const activeFilterCount = Object.keys(activeFilters).length

  return (
    <div
      data-testid="advanced-filters"
      className={cn('space-y-3', compact && ['space-y-2', 'compact'], className)}
    >
      {/* Search Bar */}
      <div className="relative">
        <Search className="absolute left-3 top-1/2 -translate-y-1/2 h-4 w-4 text-muted-foreground" />
        <input
          type="search"
          role="searchbox"
          aria-label="Search markets"
          placeholder="Search markets..."
          value={searchQuery}
          onChange={handleSearchChange}
          className={cn(
            'w-full pl-10 pr-4 py-2 bg-card border rounded-lg text-sm',
            'focus:outline-none focus:ring-2 focus:ring-primary',
            'placeholder:text-muted-foreground'
          )}
        />
      </div>

      {/* Category Tabs */}
      <div role="tablist" className="flex gap-1 overflow-x-auto pb-1 scrollbar-hide">
        {categories.map((category) => (
          <button
            key={category.id}
            role="tab"
            aria-selected={selectedCategory === category.id}
            onClick={() => onCategoryChange(category.id)}
            className={cn(
              'px-4 py-2 rounded-lg text-sm font-medium whitespace-nowrap',
              'transition-colors',
              'focus:outline-none focus:ring-2 focus:ring-primary',
              selectedCategory === category.id
                ? 'bg-primary text-primary-foreground'
                : 'bg-card border text-foreground hover:bg-accent'
            )}
          >
            {category.name}
          </button>
        ))}
      </div>

      {/* Actions Row */}
      <div className="flex items-center gap-2">
        {/* Filter Button */}
        {showFilterButton && (
          <button
            onClick={handleFilterToggle}
            aria-expanded={filterPanelOpen}
            aria-controls="filter-panel"
            className={cn(
              'flex items-center gap-2 px-4 py-2 rounded-lg text-sm font-medium',
              'transition-colors',
              'focus:outline-none focus:ring-2 focus:ring-primary',
              filterPanelOpen || activeFilterCount > 0
                ? 'bg-primary text-primary-foreground'
                : 'bg-card border text-foreground hover:bg-accent'
            )}
          >
            <SlidersHorizontal className="h-4 w-4" />
            Filters
            {activeFilterCount > 0 && (
              <span className="ml-1 px-1.5 py-0.5 bg-primary-foreground text-primary rounded-full text-xs">
                {activeFilterCount}
              </span>
            )}
          </button>
        )}

        {/* Sort Options */}
        {showSortOptions && (
          <div className="relative flex-1">
            <select
              role="combobox"
              aria-label="Sort by"
              value={sortOption}
              onChange={(e) => onSortChange?.(e.target.value)}
              className={cn(
                'w-full px-4 py-2 pr-10 bg-card border rounded-lg text-sm appearance-none',
                'focus:outline-none focus:ring-2 focus:ring-primary',
                'text-foreground cursor-pointer'
              )}
            >
              {SORT_OPTIONS.map((option) => (
                <option key={option.value} value={option.value}>
                  {option.label}
                </option>
              ))}
            </select>
            <ChevronDown className="absolute right-3 top-1/2 -translate-y-1/2 h-4 w-4 text-muted-foreground pointer-events-none" />
          </div>
        )}

        {/* Clear Filters Button */}
        {activeFilterCount > 0 && onClearFilters && (
          <button
            onClick={handleClearFilters}
            role="button"
            aria-label="Clear filters"
            className="px-4 py-2 rounded-lg text-sm font-medium text-destructive hover:bg-destructive/10 transition-colors"
          >
            Clear
          </button>
        )}
      </div>

      {/* Filter Panel */}
      {filterPanelOpen && (
        <div data-testid="filter-panel" className="bg-card border rounded-lg p-4 space-y-4">
          {/* Header */}
          <div className="flex items-center justify-between">
            <h3 className="font-semibold text-foreground">Filters</h3>
            <button
              onClick={handleFilterToggle}
              role="button"
              aria-label="Close"
              className="p-1 rounded-md hover:bg-accent transition-colors"
            >
              <X className="h-4 w-4" />
            </button>
          </div>

          {/* Price Range */}
          <div>
            <label className="text-sm font-medium text-foreground mb-2 block">
              Price Range (¢)
            </label>
            <div className="flex items-center gap-2">
              <input
                type="number"
                placeholder="Min"
                min={0}
                max={100}
                value={activeFilters.minPrice || ''}
                onChange={(e) => {
                  const value = e.target.value ? parseInt(e.target.value) : undefined
                  onFiltersChange?.({ ...activeFilters, minPrice: value })
                }}
                className="flex-1 px-3 py-2 bg-muted rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-primary"
              />
              <span className="text-muted-foreground">-</span>
              <input
                type="number"
                placeholder="Max"
                min={0}
                max={100}
                value={activeFilters.maxPrice || ''}
                onChange={(e) => {
                  const value = e.target.value ? parseInt(e.target.value) : undefined
                  onFiltersChange?.({ ...activeFilters, maxPrice: value })
                }}
                className="flex-1 px-3 py-2 bg-muted rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-primary"
              />
            </div>
          </div>

          {/* Volume */}
          <div>
            <label className="text-sm font-medium text-foreground mb-2 block">
              Min Volume ($)
            </label>
            <input
              type="number"
              placeholder="Minimum volume"
              min={0}
              value={activeFilters.minVolume || ''}
              onChange={(e) => {
                const value = e.target.value ? parseInt(e.target.value) : undefined
                onFiltersChange?.({ ...activeFilters, minVolume: value })
              }}
              className="w-full px-3 py-2 bg-muted rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-primary"
            />
          </div>

          {/* End Date */}
          <div>
            <label className="text-sm font-medium text-foreground mb-2 block">
              End Date
            </label>
            <input
              type="date"
              value={activeFilters.endDate || ''}
              onChange={(e) => {
                onFiltersChange?.({ ...activeFilters, endDate: e.target.value || undefined })
              }}
              className="w-full px-3 py-2 bg-muted rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-primary"
            />
          </div>

          {/* Apply Button */}
          <button
            onClick={handleFilterToggle}
            className="w-full py-2 bg-primary text-primary-foreground rounded-lg font-medium hover:bg-primary/90 transition-colors"
          >
            Apply Filters
          </button>
        </div>
      )}
    </div>
  )
}
