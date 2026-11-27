#!/bin/sh
set -eu
cd "$(dirname "$0")"
build=$(mktemp -d)
trap 'rm -rf "$build"' EXIT
javac -d "$build/classes" src/*/*.java

count=0
for source in examples/*.txt examples/checkInterpreter/examples/*.txt; do
    name=${source##*/}
    case "$source" in
        examples/checkInterpreter/*) expected="examples/checkInterpreter/computed/$name" ;;
        *) expected="examples/computed/$name" ;;
    esac
    set --
    if [ "$name" = ok_arguments.txt ]; then
        set -- 4 true '[10,20]' '{"value":3.5}'
    fi
    case "$name" in
        err_*) expected_status=1 ;;
        *) expected_status=0 ;;
    esac

    status=0
    case_dir=$(mktemp -d "$build/case.XXXXXX")
    java -cp "$build/classes" compiler.Main "$source" "$case_dir/Program.j" > "$build/output" || status=$?
    if [ "$status" -eq 0 ]; then
        java -cp 'lib/*' jasmin.Main -d "$case_dir" "$case_dir/Program.j"
        test -s "$case_dir/Program.class"
        java -Xverify:all -cp "$case_dir:$build/classes" Program "$@" > "$build/output" || status=$?
    fi
    if [ "$status" -ne "$expected_status" ]; then
        echo "$source: expected exit $expected_status, got $status" >&2
        cat "$build/output" >&2
        exit 1
    fi
    diff -u "$expected" "$build/output"
    count=$((count + 1))
done
echo "$count examples passed"
