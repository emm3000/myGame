import type { NextConfig } from 'next'
import { apiUrl } from './src/api/apiUrl'

const config: NextConfig = {
  agentRules: false,
  cacheComponents: true,
  experimental: { agentUpgrade: false },
  partialPrefetching: true,
  rewrites: async () => [{ source: '/api/:path*', destination: `${apiUrl}/:path*` }],
}

export default config
