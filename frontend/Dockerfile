# Stage 1: Build Angular application with Node
FROM node:20-alpine AS builder
WORKDIR /app

ENV NG_CLI_ANALYTICS=false

COPY package*.json ./
RUN npm ci --no-audit --no-fund

COPY . .
RUN npm run build -- --configuration=production

# Stage 2: Serve static bundle with Nginx
FROM nginx:1.27-alpine AS runtime
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=builder /app/dist/food-ui/browser /usr/share/nginx/html

EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]
