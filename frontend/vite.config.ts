
import { defineConfig, loadEnv } from 'vite'
import react from '@vitejs/plugin-react'
import tailwindcss from '@tailwindcss/vite'
import { Buffer } from 'node:buffer'

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '')

  const username = env.BACKEND_USERNAME
  const password = env.BACKEND_PASSWORD

  if (!username || !password) {
    throw new Error('Backend credentials missing in .env.local')
  }

  const authorization =
    'Basic ' + Buffer.from(`${username}:${password}`).toString('base64')

  return {
    plugins: [
      react(),
      tailwindcss(),
    ],
    server: {
      port: 5173,
      proxy: {
        '/api': {
          target: 'http://localhost:8081',
          changeOrigin: true,
          configure: (proxy) => {
            proxy.on('proxyReq', (proxyReq) => {
              proxyReq.setHeader('Authorization', authorization)
            })
          },
        },
      },
    },
  }
})
