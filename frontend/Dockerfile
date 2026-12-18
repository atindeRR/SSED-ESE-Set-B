FROM node:20-alpine AS build
WORKDIR /app
COPY package.json ./
ENV NG_CLI_ANALYTICS=false NG_BUILD_MAX_WORKERS=2
RUN --mount=type=cache,target=/root/.npm npm install --no-audit --no-fund --prefer-offline
COPY . .
RUN npm run build -- --configuration production

FROM nginxinc/nginx-unprivileged:1.27-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist/food-ui/browser/ /usr/share/nginx/html/
EXPOSE 80
