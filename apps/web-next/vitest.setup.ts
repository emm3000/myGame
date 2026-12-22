import { cleanup } from '@testing-library/react'
import { afterEach, vi } from 'vitest'

vi.mock('next/navigation', () => import('@/testing/fakeNavigation.testSupport'))
vi.mock('next/headers', () => ({ cookies: async () => 'session=open-session' }))

afterEach(cleanup)
