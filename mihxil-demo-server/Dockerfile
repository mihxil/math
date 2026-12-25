# The demo, with the java work done on a server, see DemoServer. Built from the root of the project, after
# 'mvn -pl mihxil-demo-server -am package':
#   docker build -f mihxil-demo-server/Dockerfile -t math-demo .
#   docker run -p 8080:8080 math-demo
# The page is the one of https://mihxil.github.io/math/DEMO.html, with its resources, as they are checked in.
FROM eclipse-temurin:25-jre-alpine

RUN addgroup -S demo && adduser -S -G demo demo
WORKDIR /app
COPY mihxil-demo-server/target/mihxil-demo-server-*.jar demo-server.jar
COPY docs/DEMO.html web/index.html
COPY docs/index.css docs/coderay-asciidoctor.css web/
COPY docs/resources web/resources

USER demo
EXPOSE 8080
# all addresses of the container, so that it can be reached from outside it
ENTRYPOINT ["java", "-jar", "demo-server.jar", "8080", "web", "0.0.0.0"]
