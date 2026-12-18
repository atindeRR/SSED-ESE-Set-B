# build stage: compile the Angular app
FROM node:20-alpine AS build
WORKDIR /src
COPY package.json ./
RUN npm install --no-audit --no-fund
COPY . .
RUN npx ng build --configuration production

# runtime stage: nginx serves static files and proxies /api to the backend Service
FROM nginx:1.27-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /src/dist/food-ui/browser /usr/share/nginx/html
EXPOSE 80
