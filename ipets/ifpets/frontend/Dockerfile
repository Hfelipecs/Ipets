# Etapa 1: gera os arquivos estáticos do Vue
FROM node:20-alpine AS build
WORKDIR /app
COPY package*.json ./
RUN npm install --no-audit --no-fund
COPY . .
# Contatos do rodapé (valem no momento do build)
ARG VITE_CONTATO_EMAIL
ARG VITE_CONTATO_WHATSAPP
ARG VITE_CONTATO_WHATSAPP_TEXTO
ENV VITE_CONTATO_EMAIL=$VITE_CONTATO_EMAIL \
    VITE_CONTATO_WHATSAPP=$VITE_CONTATO_WHATSAPP \
    VITE_CONTATO_WHATSAPP_TEXTO=$VITE_CONTATO_WHATSAPP_TEXTO
RUN npm run build

# Etapa 2: nginx serve o site e repassa /api e /uploads para o back-end
FROM nginx:1.27-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80
