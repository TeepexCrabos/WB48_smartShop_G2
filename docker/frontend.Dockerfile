# Image du front-end React, construite en deux étapes.

# --- Étape 1 : construire le site avec Node (Vite produit le dossier dist/) ---
FROM node:22-alpine AS construction
WORKDIR /app
# package.json d'abord : les dépendances restent en cache tant qu'il ne change pas
COPY frontend/package*.json ./
RUN npm ci
COPY frontend/ .
RUN npm run build

# --- Étape 2 : servir les fichiers construits avec nginx ---
FROM nginx:alpine
# Notre configuration : sert le site et transmet /api/ au back
COPY docker/nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=construction /app/dist /usr/share/nginx/html
EXPOSE 80
