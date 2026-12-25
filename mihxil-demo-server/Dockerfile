# The demo, with the java work done on a server, see DemoServer. Built from the root of the project, after
# 'mvn -pl mihxil-demo-server -am package', and bundling the page in the jar:
#   mihxil-demo-server/bundle-page.sh mihxil-demo-server/target/mihxil-demo-server-*.jar docs mihxil-demo-server/target/math-demo.jar
#   docker build -f mihxil-demo-server/Dockerfile -t math-demo .
#   docker run -p 8080:8080 math-demo
# The page is the one of https://mihxil.github.io/math/DEMO.html, with its resources, as they are checked in.
FROM eclipse-temurin:25-jre-alpine

RUN addgroup -S demo && adduser -S -G demo demo
WORKDIR /app
COPY mihxil-demo-server/target/math-demo.jar demo-server.jar

USER demo
EXPOSE 8080
# all addresses of the container, so that it can be reached from outside it
ENTRYPOINT ["java", "-jar", "demo-server.jar", "8080", "-", "0.0.0.0"]
