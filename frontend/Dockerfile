# ---------- Stage 1: BUILD (Node 20 + Angular CLI) ----------
FROM node:20-alpine AS build
WORKDIR /app
COPY package*.json ./
RUN npm install --no-audit --no-fund
COPY . .
RUN npx ng build --configuration production

# ---------- Stage 2: RUNTIME (Nginx serves static files + proxies /api to backend) ----------
FROM nginx:1.27-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
# Angular 18 "application" builder writes to dist/<project>/browser
COPY --from=build /app/dist/food-ui/browser /usr/share/nginx/html
EXPOSE 80
