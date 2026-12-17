import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// Les appels « /api/... » du front sont transmis au back Spring Boot (port 8080).
// Le navigateur ne parle qu'au serveur de Vite : pas de problème de CORS.
// Dans Docker, c'est nginx qui fait le même travail (docker/nginx.conf).
// changeOrigin: false garde l'adresse du site (en-tête Host) : sinon Spring croit que
// la requête vient d'un autre site et refuse les POST (403 « Invalid CORS request »),
// comme expliqué dans docker/nginx.conf.
const proxy = { '/api': { target: 'http://localhost:8080', changeOrigin: false } }

// https://vite.dev/config/
export default defineConfig({
  plugins: [react()],
  server: { proxy },  // npm run dev
  preview: { proxy }, // npm run preview (site construit, pour les tests)
})
