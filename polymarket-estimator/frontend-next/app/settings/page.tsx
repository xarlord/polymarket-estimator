/**
 * Settings Page
 * User settings and preferences
 */
import { MobileContainer } from '@/components/layout/MobileContainer'
import { TopBar } from '@/components/layout/TopBar'
import { BottomNav } from '@/components/layout/BottomNav'
import { Settings, type SettingsUser, type SettingsData } from '@/components/features/settings/Settings'

// Server-side fetch initial user and settings data
async function getSettingsData() {
  try {
    const baseUrl = process.env.NEXT_PUBLIC_API_URL || ''
    const [userResponse, settingsResponse] = await Promise.all([
      fetch(`${baseUrl}/api/user`, {
        next: { revalidate: 60 },
      }),
      fetch(`${baseUrl}/api/settings`, {
        next: { revalidate: 60 },
      }),
    ])

    const user = userResponse.ok ? await userResponse.json() : {
      id: 'guest',
      email: 'guest@example.com',
      username: 'Guest User',
    }

    const settingsData = settingsResponse.ok ? await settingsResponse.json() : {
      theme: 'system' as const,
      currency: 'USD' as const,
      pushNotifications: true,
      emailNotifications: true,
    }

    return { user, settings: settingsData }
  } catch (error) {
    console.error('Error fetching settings data:', error)
    return {
      user: {
        id: 'guest',
        email: 'guest@example.com',
        username: 'Guest User',
      },
      settings: {
        theme: 'system' as const,
        currency: 'USD' as const,
        pushNotifications: true,
        emailNotifications: true,
      },
    }
  }
}

export default async function SettingsPage() {
  const { user, settings: initialSettings } = await getSettingsData()

  const handleLogout = () => {
    // Navigate to sign in page
    window.location.href = '/signin'
  }

  const handleSave = async (settings: SettingsData) => {
    'use server'
    try {
      const baseUrl = process.env.NEXT_PUBLIC_API_URL || ''
      const response = await fetch(`${baseUrl}/api/settings`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
        },
        body: JSON.stringify(settings),
      })

      if (!response.ok) {
        throw new Error(`Failed to save settings: ${response.status}`)
      }

      return await response.json()
    } catch (error) {
      console.error('Error saving settings:', error)
      throw error
    }
  }

  return (
    <MobileContainer>
      {/* Header */}
      <TopBar title="Settings" />

      {/* Content */}
      <main className="px-4 pb-20">
        <Settings
          user={user}
          onLogout={handleLogout}
          onSave={handleSave}
          version="1.0.0"
          privacyUrl="/privacy"
          termsUrl="/terms"
        />
      </main>

      {/* Bottom Navigation */}
      <BottomNav />
    </MobileContainer>
  )
}
