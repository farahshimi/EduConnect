FROM node:24-alpine AS build

WORKDIR /app

COPY package*.json ./

RUN npm ci

COPY . .

ARG GATEWAY_PUBLIC_URL=http://localhost:8090
ARG KEYCLOAK_PUBLIC_URL=http://localhost:8180
ARG REACT_URL=http://localhost:5173
RUN node -e 'const {GATEWAY_PUBLIC_URL, KEYCLOAK_PUBLIC_URL, REACT_URL} = process.env; console.log("export const urls =", JSON.stringify({GATEWAY_PUBLIC_URL, KEYCLOAK_PUBLIC_URL, REACT_URL}))' > src/environments/urls.ts \
    && npm run build

FROM nginx:alpine

COPY --from=build /app/dist/educonnect-web/browser /usr/share/nginx/html

ENV PUBLIC_ORIGIN=http://localhost:4200
COPY nginx.conf /etc/nginx/templates/default.conf.template

EXPOSE 80

CMD ["nginx", "-g", "daemon off;"]
