# Runs the MCP server as a network service (Streamable HTTP on port 3001).
# Build context is this folder: docker build -t pc-shop-mcp-server mcp-server

FROM node:26.7.0-slim AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci
COPY tsconfig.json ./
COPY src src
RUN npm run build

FROM node:26.7.0-slim
WORKDIR /app
ENV NODE_ENV=production
COPY package.json package-lock.json ./
RUN npm ci --omit=dev
COPY --from=build /app/dist dist
# The official image ships an unprivileged "node" user.
USER node
ENV HOST=0.0.0.0 PORT=3001
EXPOSE 3001
CMD ["node", "dist/index.js", "--http"]
