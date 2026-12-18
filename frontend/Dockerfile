# ---------- Stage 1: build (Node 20) ----------
FROM node:20-alpine AS build
WORKDIR /app

COPY package*.json ./
RUN npm install

COPY . .
RUN npx ng build --configuration production

# ---------- Stage 2: runtime (nginx) ----------
FROM nginx:1.27-alpine

# nginx.conf: static files serve karta hai aur /api/ ko http://backend:8080 pe proxy karta hai
RUN rm -f /etc/nginx/conf.d/default.conf
COPY nginx.conf /etc/nginx/conf.d/default.conf

# Angular 18 (application builder) output "browser" subfolder me deta hai
COPY --from=build /app/dist/food-ui/browser /usr/share/nginx/html

EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]
