# The demo, with the java work done on a server, see DemoServer. Built from the root of the project, after
# 'mvn -pl mihxil-demo-server -am package', and bundling the page in the jar:
#   mihxil-demo-server/bundle-page.sh mihxil-demo-server/target/mihxil-demo-server-*.jar docs mihxil-demo-server/target/math-demo.jar
#   docker build -f mihxil-demo-server/Dockerfile -t math-demo .
#   docker run -p 8080:8080 math-demo
# The page is the one of https://mihxil.github.io/math/DEMO.html, with its resources, as they are checked in.
FROM eclipse-temurin:25-jre-alpine

# rlwrap, for the lines of the notebook on the command line, see docker-entrypoint.sh
RUN apk add --no-cache rlwrap \
    && addgroup -S demo && adduser -S -G demo demo \
    && mkdir /work && chown demo:demo /work
COPY mihxil-demo-server/target/math-demo.jar /app/demo-server.jar
COPY --chmod=755 mihxil-demo-server/docker-entrypoint.sh /app/docker-entrypoint.sh
# where the notebook writes its plots, see below
WORKDIR /work

USER demo
EXPOSE 8080
ENTRYPOINT ["/app/docker-entrypoint.sh"]
# by default the server, on all addresses of the container, so that it can be reached from outside it; other
# arguments replace these, like 'notebook' for the notebook on the command line:
#   docker run -it --rm -v "$PWD:/work" math-demo notebook
CMD ["8080", "-", "0.0.0.0"]
