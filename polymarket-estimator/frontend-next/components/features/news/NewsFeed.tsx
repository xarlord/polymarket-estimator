/**
 * News Feed Component
 * Displays market-related news articles
 */
'use client'

import { Newspaper, Clock, ExternalLink, TrendingUp } from 'lucide-react'
import { cn } from '@/lib/utils'

export interface NewsArticle {
  id: string
  title: string
  source: string
  publishedAt: string // ISO 8601 date string
  summary: string
  url: string
  category?: string
  thumbnail?: string
}

export interface NewsFeedProps {
  news: NewsArticle[]
  loading?: boolean
  emptyMessage?: string
  maxItems?: number
  filterCategory?: string
  hasMore?: boolean
  compact?: boolean
  onArticleClick?: (article: NewsArticle) => void
  onLoadMore?: () => void
  className?: string
}

// Format relative time
function formatRelativeTime(dateString: string): string {
  const date = new Date(dateString)
  const now = new Date()
  const diffMs = now.getTime() - date.getTime()
  const diffMins = Math.floor(diffMs / 60000)
  const diffHours = Math.floor(diffMins / 60)
  const diffDays = Math.floor(diffHours / 24)

  if (diffMins < 60) return `${diffMins} minutes ago`
  if (diffHours < 24) return `${diffHours} hours ago`
  return `${diffDays} days ago`
}

export function NewsFeed({
  news,
  loading = false,
  emptyMessage = 'No news available',
  maxItems,
  filterCategory,
  hasMore = false,
  compact = false,
  onArticleClick,
  onLoadMore,
  className,
}: NewsFeedProps) {
  // Filter by category if specified
  const filteredNews = filterCategory
    ? news.filter((article) => article.category === filterCategory)
    : news

  // Limit items if maxItems is set
  const displayedNews = maxItems ? filteredNews.slice(0, maxItems) : filteredNews
  const showLoadMore = hasMore && maxItems && filteredNews.length > maxItems

  if (loading) {
    return (
      <div data-testid="news" className={cn('space-y-4', className)}>
        <div
          data-testid="news-skeleton"
          className="bg-card border rounded-lg p-6 animate-pulse space-y-4"
        >
          <div className="h-6 bg-muted rounded w-1/3" />
          <div className="h-4 bg-muted rounded w-full" />
          <div className="h-4 bg-muted rounded w-2/3" />
        </div>
        {[0, 1, 2].map((i) => (
          <div key={i} className="bg-card border rounded-lg p-4 animate-pulse space-y-2">
            <div className="h-4 bg-muted rounded w-3/4" />
            <div className="h-3 bg-muted rounded w-1/2" />
          </div>
        ))}
      </div>
    )
  }

  if (filteredNews.length === 0) {
    return (
      <div data-testid="news-feed" className={cn('space-y-4', className)}>
        <div className="bg-card border rounded-lg p-8 text-center text-muted-foreground">
          {emptyMessage}
        </div>
      </div>
    )
  }

  return (
    <div data-testid="news-feed" className={cn('space-y-4', compact && ['space-y-3', 'compact'], className)}>
      {/* Header */}
      <div className="flex items-center gap-2 mb-4">
        <Newspaper className="h-5 w-5 text-primary" />
        <h3 className="text-lg font-semibold text-foreground">Latest News</h3>
        {filterCategory && (
          <span className="px-2 py-0.5 bg-primary/10 text-primary text-xs rounded-full">
            {filterCategory}
          </span>
        )}
      </div>

      {/* News Articles */}
      <div className="space-y-4">
        {displayedNews.map((article) => (
          <NewsArticleCard
            key={article.id}
            article={article}
            onClick={onArticleClick}
          />
        ))}
      </div>

      {/* Show More Button */}
      {showLoadMore && onLoadMore && (
        <div className="text-center pt-4">
          <button
            role="button"
            onClick={onLoadMore}
            className="px-6 py-2 text-sm font-medium text-primary hover:bg-primary/10 rounded-lg transition-colors"
          >
            Show More
          </button>
        </div>
      )}
    </div>
  )
}

function NewsArticleCard({
  article,
  onClick,
}: {
  article: NewsArticle
  onClick?: (article: NewsArticle) => void
}) {
  const handleClick = () => {
    if (onClick) {
      onClick(article)
    } else {
      window.open(article.url, '_blank')
    }
  }

  return (
    <article
      role="button"
      tabIndex={0}
      data-testid={`news-article-${article.id}`}
      onClick={handleClick}
      onKeyDown={(e) => {
        if (e.key === 'Enter' || e.key === ' ') {
          e.preventDefault()
          handleClick()
        }
      }}
      className="bg-card border rounded-lg p-4 cursor-pointer transition-all hover:shadow-md hover:border-primary/50 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary"
    >
      <div className="flex gap-4">
        {/* Thumbnail */}
        {article.thumbnail ? (
          <img
            src={article.thumbnail}
            alt={article.title}
            className="w-20 h-20 rounded-lg object-cover flex-shrink-0"
          />
        ) : (
          <div
            data-testid={`news-thumbnail-placeholder-${article.id}`}
            className="w-20 h-20 rounded-lg bg-muted flex items-center justify-center flex-shrink-0"
          >
            <TrendingUp className="h-8 w-8 text-muted-foreground/50" />
          </div>
        )}

        {/* Content */}
        <div className="flex-1 min-w-0">
          {/* Title and source */}
          <div className="flex items-start justify-between gap-2 mb-1">
            <h4 className="font-medium text-foreground text-sm line-clamp-2 flex-1">
              {article.title}
            </h4>
            {!onClick && <ExternalLink className="h-4 w-4 text-muted-foreground flex-shrink-0" />}
          </div>

          {/* Meta */}
          <div className="flex items-center gap-3 text-xs text-muted-foreground mb-2">
            <span className="font-medium">{article.source}</span>
            <span className="flex items-center gap-1">
              <Clock className="h-3 w-3" />
              {formatRelativeTime(article.publishedAt)}
            </span>
            {article.category && (
              <span className="px-1.5 py-0.5 bg-muted text-muted-foreground rounded">
                {article.category}
              </span>
            )}
          </div>

          {/* Summary */}
          <p className="text-sm text-muted-foreground line-clamp-2">
            {article.summary}
          </p>
        </div>
      </div>
    </article>
  )
}
