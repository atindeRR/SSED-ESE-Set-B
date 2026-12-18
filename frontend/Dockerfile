# Stage 1: Build production Angular bundle using Node.js
FROM node:20-alpine AS builder
WORKDIR /app

COPY package*.json ./
RUN npm install --no-audit --no-fund

COPY angular.json tsconfig.json tsconfig.app.json ./
COPY src ./src
RUN npm run build -- --configuration production

# Stage 2: Serve static Angular app with Nginx
FROM nginx:1.27-alpine

ENV BACKEND_HOST=backend-service.food-ordering.svc.cluster.local \
    BACKEND_PORT=8080 \
    NGINX_ENVSUBST_FILTER=BACKEND_

RUN rm -f /etc/nginx/conf.d/default.conf
COPY nginx.conf.template /etc/nginx/templates/default.conf.template
COPY --from=builder /app/dist/food-ui/browser /usr/share/nginx/html

EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]
