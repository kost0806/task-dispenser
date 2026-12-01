import { defineConfig } from 'vite';

// 봇 웹: 디자인 시스템(../design)의 CSS·마크업을 그대로 가져다 쓴다.
export default defineConfig({
  server: { fs: { allow: ['..'] }, host: '127.0.0.1', port: 5173 },
  build: { outDir: 'dist', emptyOutDir: true, sourcemap: false, chunkSizeWarningLimit: 1200 },
});
