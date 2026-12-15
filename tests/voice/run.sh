#!/bin/sh
# 1.0.9: the call and Siri voice filters (native/cpwatch.c voice_coeffs, voice_block) on the PC:
# deep bass and the top end cut, the speech band untouched, peaks held under -3 dBFS.
set -e
HERE=$(cd "$(dirname "$0")" && pwd)
F=$HERE/../../native/cpwatch.c
O=${TMPDIR:-/tmp}/eqe_voicetest
mkdir -p "$O"
{
  printf '#include <math.h>\n#include <stdint.h>\n#include <stdio.h>\n#include <stdlib.h>\n#include <string.h>\n'
  echo 'struct stream { float vc[10]; float vz[2][4]; float venv, vrel; };'
  grep '^#define VOICE_' "$F"
  awk '/^static void voice_coeffs/,/^static int voice_flag/' "$F" | sed '$d'
  cat "$HERE/voice_main.inc"
} > "$O/t.c"
cc -O2 -Wall -o "$O/t" "$O/t.c" -lm
"$O/t"
