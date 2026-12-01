// 한 페이지 스토리북을 스크립트 하나(IIFE) + CSS 하나로 만든다. assemble.mjs 가 이를 HTML 한 장으로 합친다.
import { defineConfig } from 'vite';
import { fileURLToPath } from 'node:url';

const here = (p) => fileURLToPath(new URL(p, import.meta.url));

export default defineConfig({
  build: {
    outDir: here('../showcase-dist/build'),
    emptyOutDir: true,
    lib: {
      entry: here('./main.js'),
      formats: ['iife'],
      name: 'TdStorybook',
      fileName: () => 'app.js',
      cssFileName: 'app',
    },
  },
});
