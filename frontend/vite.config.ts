/// <reference types="vitest/config" />
import react from '@vitejs/plugin-react';
import { defineConfig } from 'vitest/config';

// One site in development too: the dev server proxies the API and the OAuth
// handshake to Spring, so the browser never sees a second origin.
//
// The target is an OBJECT on purpose. Vite forces `changeOrigin: true` when
// the target is a plain string, and that rewrite is what breaks the OAuth
// callback: Spring expands {baseUrl} from the Host header, so a rewritten
// Host of localhost:8080 makes the registered redirect_uri point at :8080
// while the browser is on :5173. With changeOrigin:false the Host stays
// localhost:5173, {baseUrl} expands to the dev origin, and the callback
// comes back to the origin the browser is actually on.
const SPRING = 'http://localhost:8080';

export default defineConfig({
  plugins: [react()],
  server: {
    proxy: {
      '/api': { target: SPRING, changeOrigin: false },
      '/oauth2': { target: SPRING, changeOrigin: false },
      '/login': { target: SPRING, changeOrigin: false },
    },
  },
  test: {
    environment: 'jsdom',
    setupFiles: ['src/test/setup.ts'],
  },
});
