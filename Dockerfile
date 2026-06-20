FROM node:26-alpine AS webbuild

WORKDIR /build

COPY gatekeeper-web /build

RUN rm -rf node_modules auto-imports.d.ts components.d.ts pnpm-lock.yaml pnpm-workspace.yaml
RUN npm install -g pnpm
RUN pnpm install
RUN pnpm run build



FROM maven:3.9.16-amazoncorretto-25-alpine AS javabuild

WORKDIR /build

COPY gatekeeper-service /build

COPY --from=webbuild /build/dist src/main/resources/static/

RUN --mount=type=cache,target=/root/.m2 mvn clean package


FROM cimg/openjdk:25.0

WORKDIR /app

COPY --from=javabuild /build/target/*.jar /app/app.jar

CMD ["java", "-jar", "app.jar"]

EXPOSE 8080

VOLUME /app/data



