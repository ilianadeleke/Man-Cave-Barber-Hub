FROM node:24-alpine AS builder
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
# Set only for production (docker-compose.prod.yml). Without them, the committed dev settings are used.
ARG AUTH0_ISSUER_URI=
ARG AUTH0_AUDIENCE=
ARG AUTH0_SPA_CLIENT_ID=
RUN if [ -n "$AUTH0_ISSUER_URI" ]; then node scripts/set-environment.mjs; fi
RUN npm run build

FROM nginx:alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=builder /app/dist/frontend/browser /usr/share/nginx/html
EXPOSE 80
