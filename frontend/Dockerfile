# syntax=docker/dockerfile:1

# ---- build stage ----
FROM node:22-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
RUN npm run build

# ---- runtime stage (nginx 정적 서빙 + /api 프록시) ----
FROM nginx:1.27-alpine
# 업스트림 주소는 환경변수로 받는다(envsubst — 정의된 변수만 치환되므로 $scheme 등 nginx 변수는 그대로).
COPY nginx.conf /etc/nginx/templates/default.conf.template
ENV BIBLE_API_UPSTREAM=bible-api:8089
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80