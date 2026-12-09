import React from 'react';
import { createRoot } from 'react-dom/client';
import PlatformAdminDashboard from './PlatformAdminDashboard';
import './platformAdmin.css';

document.title = 'Platform admin · Vyuh';

createRoot(document.getElementById('root')!).render(
  <React.StrictMode>
    <PlatformAdminDashboard />
  </React.StrictMode>
);
