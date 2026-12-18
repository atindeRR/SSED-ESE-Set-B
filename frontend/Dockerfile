FROM node:22-alpine AS build
WORKDIR /ui
COPY package*.json ./
RUN npm ci --no-audit --no-fund
COPY . .
RUN npm run build -- --configuration production

FROM nginxinc/nginx-unprivileged:1.27.4-alpine
LABEL org.opencontainers.image.authors="Ity Gaur"
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /ui/dist/food-ui/browser/ /usr/share/nginx/html/
EXPOSE 8080
