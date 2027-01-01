import tailwindcss from "@tailwindcss/vite";
import react from "@vitejs/plugin-react";
import { defineConfig } from "vite";

export default defineConfig({
  plugins: [react(), tailwindcss()],
  server: {
    port: 5173,
    strictPort: true,
    // The browser calls /api on this same address, and Vite passes it to the gateway.
    proxy: {
      "/api": "http://localhost:8080",
    },
  },
});
