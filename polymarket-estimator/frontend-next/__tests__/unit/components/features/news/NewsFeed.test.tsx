/**
 * TDD Phase 6: News, Notifications & Polish
 * Test: NewsFeed Component
 * Status: RED - Component doesn't exist yet, tests will fail
 */
import { describe, it, expect, vi } from 'vitest'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { NewsFeed } from '@/components/features/news/NewsFeed'

// Helper to create date string X minutes/hours ago
function dateAgo(amount: number, unit: 'minutes' | 'hours' | 'days'): string {
  const date = new Date()
  if (unit === 'minutes') date.setMinutes(date.getMinutes() - amount)
  if (unit === 'hours') date.setHours(date.getHours() - amount)
  if (unit === 'days') date.setDate(date.getDate() - amount)
  return date.toISOString()
}

describe('NewsFeed', () => {
  const mockNews = [
    {
      id: 'news-1',
      title: 'Bitcoin surges past $95,000 as institutional adoption grows',
      source: 'CryptoNews',
      publishedAt: dateAgo(2, 'hours'),
      summary: 'Bitcoin has reached a new all-time high as major institutions announce increased crypto holdings.',
      url: 'https://example.com/news/bitcoin-surge',
      category: 'crypto',
    },
    {
      id: 'news-2',
      title: 'SpaceX successfully launches Starship test flight',
      source: 'TechCrunch',
      publishedAt: dateAgo(4, 'hours'),
      summary: 'SpaceX completed another successful test flight of its massive Starship rocket.',
      url: 'https://example.com/news/spacex-starship',
      category: 'space',
    },
    {
      id: 'news-3',
      title: 'AI model achieves new benchmark in reasoning tasks',
      source: 'AI Weekly',
      publishedAt: dateAgo(1, 'days'),
      summary: 'A new AI model has demonstrated unprecedented performance on complex reasoning benchmarks.',
      url: 'https://example.com/news/ai-benchmark',
      category: 'technology',
    },
  ]

  it('renders news feed container', () => {
    render(<NewsFeed news={mockNews} />)

    expect(screen.getByTestId('news-feed')).toBeInTheDocument()
  })

  it('renders all news articles', () => {
    render(<NewsFeed news={mockNews} />)

    expect(screen.getByTestId('news-article-news-1')).toBeInTheDocument()
    expect(screen.getByTestId('news-article-news-2')).toBeInTheDocument()
    expect(screen.getByTestId('news-article-news-3')).toBeInTheDocument()
  })

  it('displays news article title', () => {
    render(<NewsFeed news={mockNews} />)

    expect(screen.getByText(/Bitcoin surges past/)).toBeInTheDocument()
  })

  it('displays news source', () => {
    render(<NewsFeed news={mockNews} />)

    expect(screen.getByText('CryptoNews')).toBeInTheDocument()
    expect(screen.getByText('TechCrunch')).toBeInTheDocument()
  })

  it('displays published date', () => {
    render(<NewsFeed news={mockNews} />)

    expect(screen.getByText(/2 hours ago/)).toBeInTheDocument()
    expect(screen.getByText(/4 hours ago/)).toBeInTheDocument()
  })

  it('displays news summary', () => {
    render(<NewsFeed news={mockNews} />)

    expect(screen.getByText(/Bitcoin has reached a new all-time high/)).toBeInTheDocument()
  })

  it('displays category badge', () => {
    render(<NewsFeed news={mockNews} />)

    expect(screen.getByText('crypto')).toBeInTheDocument()
    expect(screen.getByText('space')).toBeInTheDocument()
  })

  it('shows empty state when no news', () => {
    render(<NewsFeed news={[]} />)

    expect(screen.getByText(/no news available/i)).toBeInTheDocument()
  })

  it('shows custom empty message when provided', () => {
    render(<NewsFeed news={[]} emptyMessage="No recent news" />)

    expect(screen.getByText('No recent news')).toBeInTheDocument()
  })

  it('shows loading skeleton when loading is true', () => {
    render(<NewsFeed news={[]} loading />)

    expect(screen.getByTestId('news-skeleton')).toBeInTheDocument()
  })

  it('does not show empty state when loading', () => {
    render(<NewsFeed news={[]} loading />)

    expect(screen.queryByText(/no news available/i)).not.toBeInTheDocument()
  })

  it('calls onArticleClick when article is clicked', async () => {
    const user = userEvent.setup()
    const onArticleClick = vi.fn()

    render(<NewsFeed news={mockNews} onArticleClick={onArticleClick} />)

    const article = screen.getByTestId('news-article-news-1')
    await user.click(article)

    expect(onArticleClick).toHaveBeenCalledWith(mockNews[0])
  })

  it('opens article URL when clicked and no handler provided', async () => {
    const user = userEvent.setup()
    const originalOpen = window.open
    window.open = vi.fn()

    render(<NewsFeed news={mockNews} />)

    const article = screen.getByTestId('news-article-news-1')
    await user.click(article)

    expect(window.open).toHaveBeenCalledWith('https://example.com/news/bitcoin-surge', '_blank')

    window.open = originalOpen
  })

  it('limits articles when maxItems is set', () => {
    render(<NewsFeed news={mockNews} maxItems={2} />)

    expect(screen.getByTestId('news-article-news-1')).toBeInTheDocument()
    expect(screen.getByTestId('news-article-news-2')).toBeInTheDocument()
    expect(screen.queryByTestId('news-article-news-3')).not.toBeInTheDocument()
  })

  it('filters articles by category when category filter is set', () => {
    render(<NewsFeed news={mockNews} filterCategory="crypto" />)

    expect(screen.getByTestId('news-article-news-1')).toBeInTheDocument()
    expect(screen.queryByTestId('news-article-news-2')).not.toBeInTheDocument()
    expect(screen.queryByTestId('news-article-news-3')).not.toBeInTheDocument()
  })

  it('applies custom className', () => {
    const { container } = render(<NewsFeed news={mockNews} className="custom-class" />)

    const wrapper = container.querySelector('[data-testid="news-feed"]')
    expect(wrapper).toHaveClass('custom-class')
  })

  it('renders compact variant when compact is true', () => {
    const { container } = render(<NewsFeed news={mockNews} compact />)

    const wrapper = container.querySelector('[data-testid="news-feed"]')
    expect(wrapper).toHaveClass('compact')
  })

  it('shows "Show More" button when hasMore is true and not all items shown', () => {
    const onLoadMore = vi.fn()
    render(<NewsFeed news={mockNews} maxItems={2} hasMore onLoadMore={onLoadMore} />)

    expect(screen.getByRole('button', { name: /show more/i })).toBeInTheDocument()
  })

  it('calls onLoadMore when Show More button is clicked', async () => {
    const user = userEvent.setup()
    const onLoadMore = vi.fn()

    render(<NewsFeed news={mockNews} maxItems={2} hasMore onLoadMore={onLoadMore} />)

    const showMoreButton = screen.getByRole('button', { name: /show more/i })
    await user.click(showMoreButton)

    expect(onLoadMore).toHaveBeenCalled()
  })

  it('displays article thumbnail when provided', () => {
    const newsWithImage = [
      {
        ...mockNews[0],
        thumbnail: 'https://example.com/images/bitcoin.jpg',
      },
    ]

    render(<NewsFeed news={newsWithImage} />)

    const image = screen.getByRole('img', { name: /Bitcoin surges past/i })
    expect(image).toHaveAttribute('src', 'https://example.com/images/bitcoin.jpg')
  })

  it('shows placeholder when no thumbnail provided', () => {
    render(<NewsFeed news={mockNews} />)

    expect(screen.getByTestId('news-thumbnail-placeholder-news-1')).toBeInTheDocument()
  })
})
