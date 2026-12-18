#!/bin/sh
# Copia o app (index.html) pra dentro do APK, trocando o three.js e a fonte por cópias locais (funciona sem internet)
set -e
D=$(cd "$(dirname "$0")" && pwd); W="$D/app/src/main/assets/www"
[ -f "$W/three.min.js" ] || cp /tmp/claude-0/s/656776619329/scratchpad/three149/package/build/three.min.js "$W/three.min.js"
python3 - "$D/../index.html" "$W/index.html" <<'PY'
import sys
s=open(sys.argv[1]).read()
a='<script src="https://cdn.jsdelivr.net/npm/three@0.149.0/build/three.min.js"></script>'
assert s.count(a)==1; s=s.replace(a,'<script src="three.min.js"></script>')
a='<link href="https://fonts.googleapis.com/css2?family=Manrope:wght@400;500;600;700;800&display=swap" rel="stylesheet">'
import base64,re,os
fd=os.path.join(os.path.dirname(sys.argv[2]),'fonts')
css=open(os.path.join(fd,'manrope.css')).read()
css=re.sub(r"url\((fonts/[^)]+)\)",lambda m:"url(data:font/woff2;base64,"+base64.b64encode(open(os.path.join(os.path.dirname(sys.argv[2]),m.group(1)),'rb').read()).decode()+")",css)
assert s.count(a)==1; s=s.replace(a,'<style>'+css+'</style>')
open(sys.argv[2],'w').write(s)
PY
echo "www pronto"
