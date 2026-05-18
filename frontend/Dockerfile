FROM node:20-alpine AS build
WORKDIR /app

COPY package*.json ./
# 使用国内 npm 镜像源加速依赖安装（符合 user_rule 推荐）
RUN npm config set registry https://registry.npmmirror.com \
  && (npm ci || npm install)

COPY . .
RUN npm run build

FROM nginx:alpine
WORKDIR /usr/share/nginx/html

COPY --from=build /app/dist ./
COPY nginx.conf /etc/nginx/nginx.conf

EXPOSE 80

