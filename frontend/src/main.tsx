import React from 'react';
import ReactDOM from 'react-dom/client';
import App from './App';
import './index.css';
import { initKeycloak } from './lib/keycloak';

// Initialize Keycloak SSO in background; if server is offline, fallback is active
initKeycloak().catch((err) => {
  console.warn('Keycloak initialization check:', err);
});

ReactDOM.createRoot(document.getElementById('root')!).render(
  <React.StrictMode>
    <App />
  </React.StrictMode>
);
