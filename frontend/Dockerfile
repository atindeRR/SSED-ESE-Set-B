# ---- build stage: Node + Angular CLI (static output is portable) ----
FROM --platform=$BUILDPLATFORM node:20-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
RUN npx ng build --configuration production

# ---- runtime stage: nginx serves the bundle and proxies /api to the backend Service ----
FROM nginx:1.27-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist/food-ui/browser /usr/share/nginx/html
EXPOSE 80
