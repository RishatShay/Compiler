#!/bin/sh
set -eu
if [ "$#" -lt 1 ]; then
    echo "Usage: sh run.sh <source-file> [main arguments...]" >&2
    exit 1
fi
project=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
build=$(mktemp -d)
trap 'rm -rf "$build"' EXIT
source=$1
shift
javac -d "$build/classes" "$project"/src/*/*.java
java -cp "$build/classes" compiler.Main "$source" "$build/Program.j"
java -cp "$project/lib/*" jasmin.Main -d "$build" "$build/Program.j"
test -s "$build/Program.class"
java -cp "$build:$build/classes" Program "$@"
