// WAYON Frontend Configuration
// Automatically uses local Spring Boot API on localhost, and production API URL when deployed.
(function initWayonConfig() {
  const host = window.location.hostname;
  const isLocal = host === 'localhost' || host === '127.0.0.1' || host === '';
  const PROD_API_URL = 'https://wayon-backend.onrender.com/api';

  window.WAYON_CONFIG = {
    API_BASE_URL: window.WAYON_API_URL || (isLocal ? 'http://localhost:8080/api' : PROD_API_URL),
    APP_NAME: 'WAYON',
    TAGLINE: 'Move your way.'
  };
})();
