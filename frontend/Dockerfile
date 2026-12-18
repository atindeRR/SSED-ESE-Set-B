FROM node:20-alpine AS build
WORKDIR /app
COPY package*.json ./
RUN npm ci || npm install
COPY . .
RUN npm run build && ls -laR /app/dist

FROM nginx:1.27-alpine AS runtime
RUN rm -f /etc/nginx/conf.d/default.conf /etc/nginx/conf.d/default.conf.template
COPY nginx.conf /etc/nginx/conf.d/default.conf
RUN mkdir -p /usr/share/nginx/html
COPY --from=build /app/dist/ /tmp/ng-dist/
RUN set -e; \
    if [ -f /tmp/ng-dist/food-ui/browser/index.html ]; then \
      cp -r /tmp/ng-dist/food-ui/browser/. /usr/share/nginx/html/; \
    elif [ -f /tmp/ng-dist/food-ui/index.html ]; then \
      cp -r /tmp/ng-dist/food-ui/. /usr/share/nginx/html/; \
    else \
      SRC_INDEX=$(find /tmp/ng-dist -name index.html | head -n 1); \
      cp -r "$(dirname "$SRC_INDEX")/." /usr/share/nginx/html/; \
    fi; \
    rm -rf /tmp/ng-dist
EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]
