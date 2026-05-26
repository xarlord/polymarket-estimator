/**
 * TopBar Component
 * Sticky header with optional back button and action button
 */
import { ArrowLeft, MoreHorizontal } from 'lucide-react'
import { cn } from '@/lib/utils'

export interface TopBarProps {
  title: string
  showBack?: boolean
  onBack?: () => void
  actionLabel?: string
  onAction?: () => void
  className?: string
}

export function TopBar({
  title,
  showBack = false,
  onBack,
  actionLabel,
  onAction,
  className,
}: TopBarProps) {
  return (
    <header
      role="banner"
      className={cn(
        'sticky top-0 z-50 w-full border-b bg-background',
        'px-4 py-3',
        className
      )}
    >
      <div className="flex items-center justify-between">
        <div className="flex items-center gap-3">
          {showBack && (
            <button
              onClick={onBack}
              aria-label="Go back"
              title="Go back"
              className={cn(
                'flex h-8 w-8 items-center justify-center rounded-full',
                'hover:bg-accent',
                'transition-colors',
                'focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary focus-visible:ring-offset-1 focus-visible:ring-offset-background'
              )}
            >
              <ArrowLeft className="h-5 w-5" />
            </button>
          )}
          <h1 className="text-lg font-semibold text-foreground">{title}</h1>
        </div>

        {actionLabel && onAction && (
          <button
            onClick={onAction}
            className={cn(
              'flex h-8 w-8 items-center justify-center rounded-full',
              'hover:bg-accent',
              'transition-colors',
              'focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary focus-visible:ring-offset-1 focus-visible:ring-offset-background'
            )}
            aria-label={actionLabel}
            title={actionLabel}
          >
            <MoreHorizontal className="h-5 w-5" />
          </button>
        )}
      </div>
    </header>
  )
}
