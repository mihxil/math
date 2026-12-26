The [demos of mihxil-math](https://mihxil.github.io/math/DEMO.html), with the java done on a server, which is much faster, to run yourself.
It is not a release of the library: `math-demo.jar` is replaced with every change of the demo.

Download [math-demo.jar](https://github.com/mihxil/math/releases/download/demo/math-demo.jar), run it with java 17 or later, and open http://localhost:8080/:

    java -jar math-demo.jar

Without java, use [JBang](https://www.jbang.dev/download/), which gets java itself:

    jbang https://github.com/mihxil/math/releases/download/demo/math-demo.jar

or [docker](https://docs.docker.com/get-started/get-docker/):

    docker run -p 8080:8080 ghcr.io/mihxil/math-demo

More about how it works: [mihxil-demo-server](https://github.com/mihxil/math/tree/main/mihxil-demo-server).
