FROM node:22-alpine AS build
WORKDIR /app
COPY package*.json ./
RUN npm ci
COPY . .
ARG GATEWAY_PUBLIC_URL=http://localhost:8090
ARG KEYCLOAK_PUBLIC_URL=http://localhost:8180
ARG ANGULAR_URL=http://localhost:4200
RUN VITE_API_URL="$GATEWAY_PUBLIC_URL" VITE_KEYCLOAK_URL="$KEYCLOAK_PUBLIC_URL" VITE_PORTAL_URL="$ANGULAR_URL" npm run build

FROM nginx:1.27-alpine
COPY --from=build /app/dist /usr/share/nginx/html
ENV PUBLIC_ORIGIN=http://localhost:5173
COPY nginx.conf /etc/nginx/templates/default.conf.template
EXPOSE 80
