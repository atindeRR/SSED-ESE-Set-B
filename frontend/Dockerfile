# Stage 1: Build Angular production bundle
FROM node:22-alpine AS builder
WORKDIR /app

ENV NODE_OPTIONS="--dns-result-order=ipv4first"
COPY package.json ./
RUN npm install --no-audit --no-fund --maxsockets=5

COPY angular.json tsconfig.json tsconfig.app.json ./
COPY src ./src
RUN npm run build -- --configuration=production

# Stage 2: Serve static assets with Nginx
FROM nginx:1.27-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=builder /app/dist/food-ui/browser /usr/share/nginx/html

EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]
