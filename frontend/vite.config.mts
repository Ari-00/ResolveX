import { defineConfig } from "vite";
import tw from "@tailwindcss/vite";
export default defineConfig({
  plugins: [tw()],
  build: {
    rollupOptions: {
      output: {
        manualChunks: {
          react: ["react", "react-dom", "react-router-dom"],
          charts: ["recharts"],
          icons: ["lucide-react"],
          query: ["@tanstack/react-query", "axios", "zod"],
        },
      },
    },
  },
  server: {
    port: 5183,
    host: "127.0.0.1",
    proxy: { "/api": { target: "http://127.0.0.1:18083", ws: true } },
  },
});
