#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
exec python tools/runtime/setup.py "$@"
