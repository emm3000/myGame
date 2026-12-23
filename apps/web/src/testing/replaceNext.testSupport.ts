import { vi } from 'vitest'

vi.mock('next/navigation', () => import('./fakeNavigation.testSupport'))
vi.mock('next/headers', () => ({ cookies: async () => 'session=open-session' }))
vi.mock('next/link', () => import('./FakeLink.testSupport'))
