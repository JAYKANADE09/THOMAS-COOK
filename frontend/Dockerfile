# Multi-stage: build the Angular app, then serve it from Nginx.
FROM node:20-alpine AS build
WORKDIR /app
COPY package*.json ./
RUN npm ci
COPY . .
RUN npm run build:prod

FROM nginx:alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist/hotel-booking-frontend/browser /usr/share/nginx/html
EXPOSE 80
