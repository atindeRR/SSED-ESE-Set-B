FROM node:22-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci
COPY angular.json tsconfig*.json ./
COPY src src
RUN npm run build -- --configuration production

FROM nginx:1.27-alpine
COPY --chmod=0644 nginx.conf /etc/nginx/conf.d/default.conf
COPY --chmod=0755 --from=build /app/dist/food-ui/browser/ /usr/share/nginx/html/
EXPOSE 80
