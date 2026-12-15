import react from '@vitejs/plugin-react'
import { defineConfig, loadEnv } from 'vite'
import { fileURLToPath, URL } from 'node:url'

//https://vite.dev/config/
export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '')
  const publicSiteUrl = (env.VITE_PUBLIC_SITE_URL || process.env.VITE_PUBLIC_SITE_URL || 'https://rajawali-motor-app.pages.dev').replace(/\/$/, '')
  return {
  plugins: [
    react(),
    {
      name: 'public-site-url',
      transformIndexHtml(html: string) {
        return html.replaceAll('%VITE_PUBLIC_SITE_URL%', publicSiteUrl)
      },
    },
  ],
  build: {
    rolldownOptions: {
      input: {
        customer: fileURLToPath(new URL('./index.html', import.meta.url)),
        admin: fileURLToPath(new URL('./admin.html', import.meta.url)),
        app: fileURLToPath(new URL('./app.html', import.meta.url)),
        privacy: fileURLToPath(new URL('./privacy.html', import.meta.url)),
      },
      output: {
        codeSplitting: {
          groups: [
            {
              name: 'motion-vendor',
              test: /node_modules[\\/]framer-motion[\\/]/,
            },
          ],
        },
      },
    },
  },
  }
})
