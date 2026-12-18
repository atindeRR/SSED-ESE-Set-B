# syntax=docker/dockerfile:1

# ---- Build stage ----
FROM node:20-alpine AS build
WORKDIR /app

COPY package*.json ./
# No package-lock.json is shipped in the starter; use npm install when ci is unavailable.
RUN if [ -f package-lock.json ]; then npm ci --no-audit --no-fund; else npm install --no-audit --no-fund; fi

COPY . .
RUN npm run build -- --configuration=production && \
    if [ -d /app/dist/food-ui/browser ]; then cp -r /app/dist/food-ui/browser /tmp/out; else cp -r /app/dist/food-ui /tmp/out; fi

# ---- Runtime stage ----
FROM nginx:1.27-alpine

# Remove default config and use our SPA + API proxy config
RUN rm -f /etc/nginx/conf.d/default.conf
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /tmp/out /usr/share/nginx/html

EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]
