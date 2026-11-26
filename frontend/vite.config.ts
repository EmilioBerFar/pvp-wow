/// <reference types="vitest/config" />
import react from '@vitejs/plugin-react';
import { defineConfig } from 'vitest/config';

// One site in development too: the dev server proxies the API and the OAuth
// handshake to Spring, so the browser never sees a second origin.
const SPRING = 'http://localhost:8080';

export default defineConfig({
  plugins: [react()],
  server: {
    proxy: {
      '/api': SPRING,
      '/oauth2': SPRING,
      '/login': SPRING,
    },
  },
  test: {
    environment: 'jsdom',
    setupFiles: ['src/test/setup.ts'],
  },
});
