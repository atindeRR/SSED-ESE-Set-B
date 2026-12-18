
# Stage 1: Build Angular application
FROM node:20-alpine AS build

WORKDIR /app

# Copy package configuration
COPY package.json ./

# Install dependencies
RUN npm install

# Copy Angular source code
COPY . .

# Build production application
RUN npm run build

# Stage 2: Serve Angular using Nginx
FROM nginx:alpine

# Copy production build into Nginx
COPY --from=build /app/dist/food-ui/browser/ /usr/share/nginx/html/

# Configure Nginx reverse proxy
COPY nginx.conf /etc/nginx/conf.d/default.conf

EXPOSE 80

CMD ["nginx", "-g", "daemon off;"]
