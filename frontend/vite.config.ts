import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const frontendDirectory = dirname(fileURLToPath(import.meta.url));

export default defineConfig({
  plugins: [react()],
  build: {
    rollupOptions: {
      input: {
        app: resolve(frontendDirectory, 'index.html'),
        platformAdminDashboard: resolve(
          frontendDirectory,
          'platform-admin/dashboard.html'
        ),
        platformAdminIndex: resolve(frontendDirectory, 'platform-admin/index.html'),
        platformAdminLogin: resolve(frontendDirectory, 'platform-admin/login.html'),
        platformAdminSettings: resolve(frontendDirectory, 'platform-admin/settings.html'),
        platformAdminUsers: resolve(frontendDirectory, 'platform-admin/users.html')
      }
    }
  },
  server: {
    host: 'localhost',
    port: 5173,
    strictPort: true
  }
});
