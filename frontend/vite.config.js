import { defineConfig, loadEnv } from 'vite';
import react from '@vitejs/plugin-react';
import tailwindcss from '@tailwindcss/vite';

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '');
  const proxy = { '/api': { target: env.EVENTO_API_TARGET || 'http://127.0.0.1:8080', changeOrigin: true } };
  return { plugins: [react(), tailwindcss()], server: { proxy }, preview: { proxy } };
});
