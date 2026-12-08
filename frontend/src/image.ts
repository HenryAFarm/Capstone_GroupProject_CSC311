const MAX_SIDE = 1536

/**
 * Redraws the photo as a modest PNG before sending it. This applies the phone's rotation tag, accepts
 * any format the browser can open, and keeps the upload small (the model only looks at 768 x 768).
 */
export async function toUploadImage(file: File): Promise<Blob> {
  const bitmap = await createImageBitmap(file)
  const scale = Math.min(1, MAX_SIDE / Math.max(bitmap.width, bitmap.height))
  const canvas = document.createElement('canvas')
  canvas.width = Math.max(1, Math.round(bitmap.width * scale))
  canvas.height = Math.max(1, Math.round(bitmap.height * scale))
  canvas.getContext('2d')!.drawImage(bitmap, 0, 0, canvas.width, canvas.height)
  bitmap.close()
  return new Promise((resolve, reject) => {
    canvas.toBlob((blob) => (blob ? resolve(blob) : reject(new Error('Could not read the image.'))), 'image/png')
  })
}
