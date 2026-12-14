#!/bin/bash
set -eu
dir=$(mktemp -d)
trap 'rm -rf "$dir"' EXIT
cat > "$dir/test.cpp" <<'CPP'
#include <cassert>
#define portENTER_CRITICAL(x)
#define portEXIT_CRITICAL(x)
CPP
sed -n '/^const unsigned long FILTRO/p; /^unsigned long total/,/^}/p' firmware/Contador/Contador.ino >> "$dir/test.cpp"
cat >> "$dir/test.cpp" <<'CPP'
int main(){
  medir(true,1); medir(true,100);
  assert(presente && total==0);
  medir(false,101); medir(false,131);
  medir(true,140); medir(false,153); medir(false,190);
  assert(!presente && total==0);
  medir(true,200); medir(true,230); medir(true,8000);
  assert(presente && total==1);
  medir(false,8010); medir(true,8020); medir(true,8070);
  assert(total==1);
  total=0; medir(true,8200); assert(total==0);
  for(int i=0;i<100;i++){
    unsigned long t=9000+i*200;
    medir(false,t); medir(false,t+40);
    medir(true,t+100); medir(true,t+140);
    assert(total==i+1);
  }
}
CPP
g++ "$dir/test.cpp" -o "$dir/test"
"$dir/test"
echo "Conteo correcto"
