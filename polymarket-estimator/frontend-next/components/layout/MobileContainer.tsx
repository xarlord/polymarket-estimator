/**
 * MobileContainer Component
 * Mobile-first container with max-width constraint
 */
import { cn } from '@/lib/utils'

export interface MobileContainerProps {
  children: React.ReactNode
  className?: string
}

export function MobileContainer({ children, className }: MobileContainerProps) {
  return (
    <div
      data-testid="mobile-container"
      className={cn(
        'mx-auto w-full max-w-[430px]',
        'min-h-screen',
        'bg-background',
        'px-4 py-6',
        className
      )}
    >
      {children}
    </div>
  )
}
