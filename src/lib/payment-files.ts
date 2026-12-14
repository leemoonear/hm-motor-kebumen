export const PAYMENT_FILE_MAX_BYTES = 5 * 1024 * 1024

export function contentTypeFromFileName(fileName: string): string {
  const path = fileName.split(/[?#]/, 1)[0]
  switch (path.split('.').pop()?.toLowerCase()) {
    case 'jpg':
    case 'jpeg': return 'image/jpeg'
    case 'png': return 'image/png'
    case 'webp': return 'image/webp'
    case 'pdf': return 'application/pdf'
    default: return 'application/octet-stream'
  }
}

export function paymentUploadContentType(fileType: string, fileName: string): string | null {
  const normalizedType = fileType.split(';', 1)[0].trim().toLowerCase()
  if (normalizedType === 'image/jpg') return 'image/jpeg'
  if (['image/jpeg', 'image/png', 'application/pdf'].includes(normalizedType)) {
    return normalizedType
  }
  if (normalizedType && normalizedType !== 'application/octet-stream') return null

  const inferredType = contentTypeFromFileName(fileName)
  return ['image/jpeg', 'image/png', 'application/pdf'].includes(inferredType)
    ? inferredType
    : null
}

export function paymentFileExtension(contentType: string): string | null {
  switch (contentType) {
    case 'image/jpeg': return 'jpg'
    case 'image/png': return 'png'
    case 'application/pdf': return 'pdf'
    default: return null
  }
}
