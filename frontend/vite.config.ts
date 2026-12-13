import { defineConfig } from "vite";

// The frontend talks to the Spring Boot backend. During development we proxy /api to it so
// there are no CORS surprises and the client code can just call fetch("/api/...").
export default defineConfig({
  server: {
    port: 5173,
    proxy: {
      "/api": {
        target: "http://localhost:8080",
        changeOrigin: true,
      },
    },
  },
  build: {
    outDir: "dist",
  },
});
