import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import { fileURLToPath, URL } from 'node:url';

export default defineConfig({
  plugins: [react()],

  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },

  server: {
    host: 'localhost',
    port: 5173,
    strictPort: true,

    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
      '/actuator': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
    },
  },

  preview: {
    host: 'localhost',
    port: 4173,
    strictPort: true,
  },

  build: {
    outDir: 'dist',
    sourcemap: false,
    emptyOutDir: true,

    // Cache the framework and HTTP client separately from application code.
    // Keep page-specific charts and UI controls in Vite's automatic chunks.
    rolldownOptions: {
      output: {
        codeSplitting: {
          groups: [
            {
              name: 'framework',
              test: /node_modules[\\/](?:react|react-dom|scheduler|react-router|react-router-dom)[\\/]/,
            },
            {
              name: 'http-client',
              test: /node_modules[\\/]axios[\\/]/,
            },
          ],
        },
      },
    },
  },
});
