# ---------- Stage 1: build the Angular app with Node ----------
# Build stage runs on the build machine's native platform (static files are platform independent)
FROM --platform=$BUILDPLATFORM node:20-alpine AS build
WORKDIR /app
COPY package*.json ./
# npm ci when a lock file is committed, otherwise npm install
RUN if [ -f package-lock.json ]; then npm ci --no-audit --no-fund; else npm install --no-audit --no-fund; fi
COPY . .
RUN npx ng build --configuration production

# ---------- Stage 2: serve the static build with Nginx ----------
FROM nginx:1.27-alpine
# nginx.conf serves the SPA and proxies /api/ to the backend Service (http://backend:8080)
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist/food-ui/browser /usr/share/nginx/html
EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]
