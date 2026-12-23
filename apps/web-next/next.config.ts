import type { NextConfig } from 'next'
import { apiUrl } from './src/api/apiUrl'

const config: NextConfig = {
  typedRoutes: true,
  agentRules: false,
  experimental: { agentUpgrade: false },
  rewrites: async () => [{ source: '/api/:path*', destination: `${apiUrl}/:path*` }],
}

export default config
