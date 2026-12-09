export type ThemeMode = 'dark' | 'light'

export function readThemePreference(key: string): ThemeMode {
  try {
    return window.localStorage.getItem(key) === 'light' ? 'light' : 'dark'
  } catch (error) {
    console.error('Tema tersimpan tidak dapat dibaca.', error)
    return 'dark'
  }
}

export function saveThemePreference(key: string, theme: ThemeMode): void {
  try {
    window.localStorage.setItem(key, theme)
  } catch (error) {
    console.error('Preferensi tema tidak dapat disimpan.', error)
  }
}
