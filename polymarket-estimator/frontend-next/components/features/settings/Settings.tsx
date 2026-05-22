/**
 * Settings Component
 * User settings and preferences
 */
'use client'

import { useState, useEffect } from 'react'
import { User, LogOut, ChevronRight, Moon, Sun, Palette, Bell, Mail } from 'lucide-react'
import { cn } from '@/lib/utils'

export interface SettingsUser {
  id: string
  email: string
  username: string
  avatar?: string
}

export interface SettingsProps {
  user: SettingsUser
  onLogout?: () => void
  onSave?: (settings: SettingsData) => void | Promise<void>
  version?: string
  privacyUrl?: string
  termsUrl?: string
  compact?: boolean
  showSave?: boolean
  className?: string
}

export interface SettingsData {
  theme: 'light' | 'dark' | 'system'
  currency: 'USD' | 'EUR' | 'GBP'
  pushNotifications: boolean
  emailNotifications: boolean
}

const THEMES = [
  { value: 'light', label: 'Light', icon: Sun },
  { value: 'dark', label: 'Dark', icon: Moon },
  { value: 'system', label: 'System', icon: Palette },
]

const CURRENCIES = [
  { value: 'USD', label: 'USD ($)' },
  { value: 'EUR', label: 'EUR (€)' },
  { value: 'GBP', label: 'GBP (£)' },
]

export function Settings({
  user,
  onLogout,
  onSave,
  version = '1.0.0',
  privacyUrl = '/privacy',
  termsUrl = '/terms',
  compact = false,
  showSave = true,
  className,
}: SettingsProps) {
  const [settings, setSettings] = useState<SettingsData>({
    theme: 'system',
    currency: 'USD',
    pushNotifications: true,
    emailNotifications: true,
  })
  const [saving, setSaving] = useState(false)

  const handleSave = async () => {
    if (onSave) {
      setSaving(true)
      try {
        await onSave(settings)
      } finally {
        setSaving(false)
      }
    }
  }

  const updateSetting = <K extends keyof SettingsData>(key: K, value: SettingsData[K]) => {
    setSettings((prev) => ({ ...prev, [key]: value }))
  }

  return (
    <div
      data-testid="settings"
      className={cn('space-y-6', compact && ['space-y-4', 'compact'], className)}
    >
      {/* Profile Section */}
      <div className="bg-card border rounded-lg p-6">
        <h2 className="text-lg font-semibold text-foreground mb-4">Account</h2>
        <div className="flex items-center gap-4">
          {/* Avatar */}
          {user.avatar ? (
            <img
              src={user.avatar}
              alt={user.username}
              className="h-16 w-16 rounded-full object-cover"
            />
          ) : (
            <div
              data-testid="default-avatar"
              className="h-16 w-16 rounded-full bg-primary/10 flex items-center justify-center text-primary text-2xl font-semibold"
            >
              {user.username.charAt(0).toUpperCase()}
            </div>
          )}

          {/* User Info */}
          <div className="flex-1">
            <h3 className="font-semibold text-foreground">{user.username}</h3>
            <p className="text-sm text-muted-foreground">{user.email}</p>
          </div>

          {/* Actions */}
          <div className="flex gap-2">
            <button
              className="px-4 py-2 text-sm font-medium text-foreground border rounded-lg hover:bg-accent transition-colors"
            >
              Edit Profile
            </button>
            <button
              onClick={onLogout}
              aria-label="Log Out"
              title="Log Out"
              className="px-4 py-2 text-sm font-medium text-destructive border border-destructive/20 rounded-lg hover:bg-destructive/10 transition-colors"
            >
              <LogOut className="h-4 w-4" />
            </button>
          </div>
        </div>
      </div>

      {/* Notifications Section */}
      <div className="bg-card border rounded-lg p-6">
        <h2 className="text-lg font-semibold text-foreground mb-4 flex items-center gap-2">
          <Bell className="h-5 w-5" />
          Notifications
        </h2>
        <div className="space-y-4">
          <div className="flex items-center justify-between">
            <div>
              <div className="font-medium text-foreground">Push Notifications</div>
              <div className="text-sm text-muted-foreground">
                Receive notifications on your device
              </div>
            </div>
            <button
              role="switch"
              aria-label="Push notifications"
              aria-checked={settings.pushNotifications}
              onClick={() => updateSetting('pushNotifications', !settings.pushNotifications)}
              className={cn(
                'relative inline-flex h-6 w-11 items-center rounded-full transition-colors',
                'focus:outline-none focus:ring-2 focus:ring-primary',
                settings.pushNotifications ? 'bg-primary' : 'bg-muted'
              )}
            >
              <span
                className={cn(
                  'inline-block h-5 w-5 rounded-full bg-white shadow transform transition-transform',
                  settings.pushNotifications ? 'translate-x-6' : 'translate-x-1'
                )}
              />
            </button>
          </div>
          <div className="flex items-center justify-between">
            <div>
              <div className="font-medium text-foreground">Email Notifications</div>
              <div className="text-sm text-muted-foreground">
                Receive updates via email
              </div>
            </div>
            <button
              role="switch"
              aria-label="Email notifications"
              aria-checked={settings.emailNotifications}
              onClick={() => updateSetting('emailNotifications', !settings.emailNotifications)}
              className={cn(
                'relative inline-flex h-6 w-11 items-center rounded-full transition-colors',
                'focus:outline-none focus:ring-2 focus:ring-primary',
                settings.emailNotifications ? 'bg-primary' : 'bg-muted'
              )}
            >
              <span
                className={cn(
                  'inline-block h-5 w-5 rounded-full bg-white shadow transform transition-transform',
                  settings.emailNotifications ? 'translate-x-6' : 'translate-x-1'
                )}
              />
            </button>
          </div>
        </div>
      </div>

      {/* Appearance Section */}
      <div className="bg-card border rounded-lg p-6">
        <h2 className="text-lg font-semibold text-foreground mb-4 flex items-center gap-2">
          <Palette className="h-5 w-5" />
          Appearance
        </h2>
        <div className="space-y-4">
          <div>
            <label className="block text-sm font-medium text-foreground mb-2">
              Theme
            </label>
            <select
              role="combobox"
              aria-label="Theme"
              value={settings.theme}
              onChange={(e) => updateSetting('theme', e.target.value as SettingsData['theme'])}
              className="w-full px-4 py-2 bg-muted rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-primary"
            >
              {THEMES.map((theme) => (
                <option key={theme.value} value={theme.value}>
                  {theme.label}
                </option>
              ))}
            </select>
          </div>
          <div>
            <label className="block text-sm font-medium text-foreground mb-2">
              Currency
            </label>
            <select
              role="combobox"
              aria-label="Currency"
              value={settings.currency}
              onChange={(e) => updateSetting('currency', e.target.value as SettingsData['currency'])}
              className="w-full px-4 py-2 bg-muted rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-primary"
            >
              {CURRENCIES.map((currency) => (
                <option key={currency.value} value={currency.value}>
                  {currency.label}
                </option>
              ))}
            </select>
          </div>
        </div>
      </div>

      {/* About Section */}
      <div className="bg-card border rounded-lg p-6">
        <h2 className="text-lg font-semibold text-foreground mb-4">About</h2>
        <div className="space-y-3">
          <div className="flex items-center justify-between text-sm">
            <span className="text-muted-foreground">App Version</span>
            <span className="font-medium text-foreground">{version}</span>
          </div>
          <div className="flex items-center justify-between text-sm">
            <a
              href={privacyUrl}
              className="text-primary hover:underline"
            >
              Privacy Policy
            </a>
            <ChevronRight className="h-4 w-4 text-muted-foreground" />
          </div>
          <div className="flex items-center justify-between text-sm">
            <a
              href={termsUrl}
              className="text-primary hover:underline"
            >
              Terms of Service
            </a>
            <ChevronRight className="h-4 w-4 text-muted-foreground" />
          </div>
        </div>
      </div>

      {/* Save Button */}
      {showSave && onSave && (
        <div className="flex justify-end">
          <button
            onClick={handleSave}
            disabled={saving}
            className={cn(
              'px-6 py-2 rounded-lg font-medium text-white transition-colors',
              'focus:outline-none focus:ring-2 focus:ring-primary',
              'bg-primary hover:bg-primary/90 active:bg-primary/80',
              'disabled:opacity-50 disabled:cursor-not-allowed',
              saving && 'flex items-center gap-2'
            )}
          >
            {saving ? (
              <>
                <div className="h-4 w-4 border-2 border-primary-foreground border-t-transparent rounded-full animate-spin" />
                Saving...
              </>
            ) : (
              'Save Changes'
            )}
          </button>
        </div>
      )}

      {/* Saving indicator */}
      {saving && (
        <div data-testid="settings-saving" className="fixed top-4 right-4 bg-primary text-primary-foreground px-4 py-2 rounded-lg shadow-lg">
          Saving...
        </div>
      )}
    </div>
  )
}
