/**
 * BottomNav Component
 * Fixed bottom navigation bar with mobile-first design
 */
import { Home, Search, Wallet, Settings, type LucideIcon } from 'lucide-react'
import Link from 'next/link'
import { cn } from '@/lib/utils'

export interface NavItem {
  href: string
  label: string
  icon: string
}

export interface BottomNavProps {
  items: NavItem[]
  currentPath: string
  className?: string
}

// Map icon names to Lucide components
const iconMap: Record<string, LucideIcon> = {
  Home,
  Search,
  Wallet,
  Settings,
}

export function BottomNav({ items, currentPath, className }: BottomNavProps) {
  return (
    <nav
      className={cn(
        'fixed bottom-0 left-0 right-0 border-t bg-background',
        'max-w-[430px] mx-auto',
        className
      )}
    >
      <ul className="flex items-center justify-around py-2">
        {items.map((item) => {
          const isActive = currentPath === item.href
          const IconComponent = iconMap[item.icon]

          return (
            <li key={item.href}>
              <Link
                href={item.href}
                className={cn(
                  'flex flex-col items-center gap-1',
                  'px-4 py-2 rounded-lg',
                  'transition-colors',
                  'focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary focus-visible:ring-offset-1 focus-visible:ring-offset-background',
                  isActive
                    ? 'text-primary'
                    : 'text-muted-foreground hover:text-foreground'
                )}
                aria-current={isActive ? 'page' : undefined}
              >
                {IconComponent && (
                  <IconComponent
                    className="h-5 w-5"
                    data-testid={`nav-icon-${item.icon.toLowerCase()}`}
                  />
                )}
                <span className="text-xs">{item.label}</span>
              </Link>
            </li>
          )
        })}
      </ul>
    </nav>
  )
}
