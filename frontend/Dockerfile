FROM node:22.16.0-alpine AS build
WORKDIR /ui
COPY package*.json ./
RUN npm ci --no-audit --no-fund
COPY . .
RUN npm run build -- --configuration production && test -f dist/food-ui/browser/index.html

FROM nginx:1.28.0-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /ui/dist/food-ui/browser/ /usr/share/nginx/html/
EXPOSE 80
