/**
 * FeaturedCarousel Component
 * Displays featured/hero markets in a swipeable carousel
 */
'use client'

import { useState, useCallback, useRef, useEffect } from 'react'
import { ChevronLeft, ChevronRight } from 'lucide-react'
import { MarketCard, Market } from '@/components/features/markets/MarketCard'
import { cn } from '@/lib/utils'

export interface FeaturedCarouselProps {
  markets: Market[]
  history?: Record<string, Market['history']>
  loading?: boolean
  autoPlay?: boolean
  autoPlayInterval?: number
  showNavigation?: boolean
  showEmpty?: boolean
  title?: string
  emptyMessage?: string
  className?: string
}

const SKELETON_COUNT = 3

export function FeaturedCarousel({
  markets,
  history,
  loading = false,
  autoPlay = false,
  autoPlayInterval = 5000,
  showNavigation = false,
  showEmpty = false,
  title = 'Featured',
  emptyMessage = 'No featured markets',
  className,
}: FeaturedCarouselProps) {
  const [currentIndex, setCurrentIndex] = useState(0)
  const scrollRef = useRef<HTMLDivElement>(null)
  const autoPlayRef = useRef<NodeJS.Timeout | null>(null)

  // Auto-play functionality
  useEffect(() => {
    if (!autoPlay || markets.length <= 1) return

    autoPlayRef.current = setInterval(() => {
      setCurrentIndex((prev) => (prev + 1) % markets.length)
    }, autoPlayInterval)

    return () => {
      if (autoPlayRef.current) {
        clearInterval(autoPlayRef.current)
      }
    }
  }, [autoPlay, markets.length, autoPlayInterval])

  // Scroll to current index
  useEffect(() => {
    if (scrollRef.current && currentIndex > 0 && typeof scrollRef.current.scrollTo === 'function') {
      const container = scrollRef.current
      const scrollWidth = container.clientWidth
      container.scrollTo({ left: scrollWidth * currentIndex, behavior: 'smooth' })
    }
  }, [currentIndex])

  const handlePrev = useCallback(() => {
    setCurrentIndex((prev) => (prev - 1 + markets.length) % markets.length)
  }, [markets.length])

  const handleNext = useCallback(() => {
    setCurrentIndex((prev) => (prev + 1) % markets.length)
  }, [markets.length])

  const handleScroll = useCallback(() => {
    if (scrollRef.current) {
      const container = scrollRef.current
      const scrollLeft = container.scrollLeft
      const itemWidth = container.clientWidth
      const newIndex = Math.round(scrollLeft / itemWidth)
      setCurrentIndex(newIndex)
    }
  }, [])

  if (loading) {
    return (
      <div data-testid="featured-wrapper" className={cn('space-y-3', className)}>
        <h2 className="text-lg font-semibold text-foreground px-1">{title}</h2>
        <div className="flex gap-4 overflow-x-auto pb-2">
          {Array.from({ length: SKELETON_COUNT }).map((_, i) => (
            <div
              key={i}
              data-testid={`featured-skeleton-${i}`}
              className={cn(
                'flex-shrink-0 w-[85vw] max-w-[320px]',
                'bg-card border rounded-lg p-4',
                'animate-pulse'
              )}
            >
              <div className="h-4 bg-muted rounded w-3/4 mb-3" />
              <div className="h-3 bg-muted rounded w-1/2 mb-4" />
              <div className="h-8 bg-muted rounded w-full" />
            </div>
          ))}
        </div>
      </div>
    )
  }

  if (markets.length === 0) {
    if (showEmpty) {
      return (
        <div data-testid="featured-wrapper" className={cn('space-y-3', className)}>
          <h2 className="text-lg font-semibold text-foreground px-1">{title}</h2>
          <div className="text-center py-8 text-muted-foreground">
            {emptyMessage}
          </div>
        </div>
      )
    }
    return null
  }

  const hasMultipleMarkets = markets.length > 1

  return (
    <div data-testid="featured-wrapper" className={cn('space-y-3', className)}>
      {/* Header */}
      <div className="flex items-center justify-between px-1">
        <h2 className="text-lg font-semibold text-foreground">{title}</h2>
        {showNavigation && hasMultipleMarkets && currentIndex > 0 && (
          <button
            onClick={handlePrev}
            className={cn(
              'p-2 rounded-full bg-card border',
              'hover:bg-accent transition-colors',
              'focus:outline-none focus:ring-2 focus:ring-primary'
            )}
            aria-label="Previous"
          >
            <ChevronLeft className="h-4 w-4" />
          </button>
        )}
      </div>

      {/* Carousel */}
      <div className="relative">
        <div
          ref={scrollRef}
          data-testid="featured-carousel"
          onScroll={handleScroll}
          className={cn(
            'flex gap-4 overflow-x-auto pb-2 scrollbar-hide',
            'snap-x snap-mandatory',
            '-mx-4 px-4'
          )}
          style={{ scrollbarWidth: 'none', msOverflowStyle: 'none' }}
        >
          {markets.map((market, index) => (
            <div
              key={market.id}
              className={cn(
                'flex-shrink-0 w-[85vw] max-w-[320px]',
                'snap-start'
              )}
            >
              <MarketCard market={market} history={history?.[market.id]} />
            </div>
          ))}
        </div>

        {/* Navigation dots */}
        {autoPlay && hasMultipleMarkets && (
          <div data-testid="carousel-dots" className="flex justify-center gap-2 mt-3">
            {markets.map((_, index) => (
              <button
                key={index}
                data-testid={`carousel-dot-${index}`}
                onClick={() => setCurrentIndex(index)}
                className={cn(
                  'h-2 rounded-full transition-all',
                  'focus:outline-none focus:ring-2 focus:ring-primary',
                  currentIndex === index
                    ? 'bg-primary w-6'
                    : 'bg-muted w-2 hover:bg-muted-foreground/50'
                )}
                aria-label={`Go to slide ${index + 1}`}
              />
            ))}
          </div>
        )}

        {/* Next button */}
        {showNavigation && hasMultipleMarkets && (
          <button
            onClick={handleNext}
            className={cn(
              'absolute right-0 top-1/2 -translate-y-1/2',
              'p-2 rounded-full bg-card border shadow-md',
              'hover:bg-accent transition-colors',
              'focus:outline-none focus:ring-2 focus:ring-primary'
            )}
            aria-label="Next"
          >
            <ChevronRight className="h-4 w-4" />
          </button>
        )}
      </div>
    </div>
  )
}
