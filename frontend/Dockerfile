# Stage 1: Build Angular production bundle
FROM node:22-alpine AS build
WORKDIR /app
COPY package*.json ./
RUN npm install --no-audit --no-fund
COPY angular.json tsconfig.json tsconfig.app.json ./
COPY src ./src
RUN npm run build -- --configuration=production

# Stage 2: Serve static files and reverse-proxy API/metrics via Nginx
FROM nginx:1.27-alpine
COPY --from=build /app/dist/food-ui/browser /usr/share/nginx/html
COPY nginx.conf /etc/nginx/conf.d/default.conf
EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]
