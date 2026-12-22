export async function isApiAnswering(): Promise<boolean> {
  try {
    const response = await fetch('/api/auth/session')
    return response.status < 500
  } catch {
    return false
  }
}
