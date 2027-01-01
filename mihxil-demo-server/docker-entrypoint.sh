#!/bin/sh
# The entry point of the docker image, see Dockerfile: the server, or with 'notebook' the notebook on the command line,
# which, if it is typed in (docker run -it), reads its lines with rlwrap, for editing them and their history, as
# docker gives the keys to the container as they are, so that rlwrap around docker itself can't.
if [ "$1" = notebook ] && [ -t 0 ]; then
    exec rlwrap -a -H "$HOME/.notebook_history" java -jar /app/demo-server.jar "$@"
fi
exec java -jar /app/demo-server.jar "$@"
