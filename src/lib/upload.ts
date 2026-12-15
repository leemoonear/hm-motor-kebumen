import { supabase } from './supabase'

export async function uploadToBucket(
  bucket: string,
  path: string,
  file: File,
  contentType: string,
  onProgress?: (percent: number) => void,
): Promise<void> {
  const { data } = await supabase.auth.getSession()
  const accessToken = data.session?.access_token
  const supabaseUrl = import.meta.env.VITE_SUPABASE_URL as string | undefined
  const apiKey = import.meta.env.VITE_SUPABASE_PUBLISHABLE_KEY as string | undefined
  if (!supabaseUrl || !apiKey) throw new Error('Konfigurasi upload tidak tersedia.')
  if (!accessToken) throw new Error('Sesi login tidak tersedia. Silakan masuk kembali.')

  const encodedPath = path.split('/').map(encodeURIComponent).join('/')
  const url = `${supabaseUrl.replace(/\/$/, '')}/storage/v1/object/${bucket}/${encodedPath}`

  await new Promise<void>((resolve, reject) => {
    const xhr = new XMLHttpRequest()
    xhr.open('POST', url)
    xhr.setRequestHeader('apikey', apiKey)
    xhr.setRequestHeader('Authorization', `Bearer ${accessToken}`)
    xhr.setRequestHeader('Content-Type', contentType || file.type || 'application/octet-stream')
    xhr.setRequestHeader('x-upsert', 'false')
    xhr.upload.onprogress = (event) => {
      if (event.lengthComputable && onProgress) {
        onProgress(Math.round((event.loaded / event.total) * 100))
      }
    }
    xhr.onerror = () => reject(new Error('Upload gagal. Periksa koneksi lalu coba lagi.'))
    xhr.onload = () => {
      if (xhr.status >= 200 && xhr.status < 300) {
        onProgress?.(100)
        resolve()
        return
      }
      let message = `Upload gagal (${xhr.status}).`
      try {
        const parsed = JSON.parse(xhr.responseText) as { message?: string; error?: string }
        message = parsed.message || parsed.error || message
      } catch {
        if (xhr.responseText) message = xhr.responseText
      }
      reject(new Error(message))
    }
    xhr.send(file)
  })
}
