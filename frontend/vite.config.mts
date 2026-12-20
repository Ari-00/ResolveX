import { defineConfig } from "vite";
import tw from "@tailwindcss/vite";
export default defineConfig({
  plugins: [tw()],
  server: {
    port: 5183,
    host: "127.0.0.1",
    proxy: { "/api": { target: "http://127.0.0.1:18083", ws: true } },
  },
});
