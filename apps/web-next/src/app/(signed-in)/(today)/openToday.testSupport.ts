import { openSignedIn } from '@/testing/openSignedIn.testSupport'
import TodayPage from './page'

export const openToday = (): Promise<void> => openSignedIn('/', TodayPage)
