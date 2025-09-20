export const environment = {
  production: false,
  apiBaseUrl: 'http://localhost:9091', // URL de ton backend Spring Boot
  jwtTokenName: 'Authorization', // clé pour le token JWT dans le localStorage/sessionStorage
  defaultTimeout: 30000, // délai par défaut pour les requêtes HTTP (en ms)
  logLevel: 'debug'                   // niveau de log pour developpement
};
