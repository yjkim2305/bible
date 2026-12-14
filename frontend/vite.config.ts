import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// 서버 없이 정적 파일로 배포한다(GitHub Pages). 데이터·로그인은 Supabase.
// VITE_BASE: GitHub Pages 기본 주소(https://<계정>.github.io/<저장소>/)면 '/bible/',
//            자체 도메인(CNAME)이면 '/'. 배포 워크플로가 넣는다.
export default defineConfig({
  base: process.env.VITE_BASE || '/',
  plugins: [react()],
  server: {
    port: 5173,
  },
})
