#!/bin/sh
# Gera a versão de tela de início (iPhone/PWA) em ./pwa a partir do index.html
set -e
D=$(cd "$(dirname "$0")" && pwd); P="$D/pwa"; mkdir -p "$P"
cp "$D/android/app/src/main/assets/www/three.min.js" "$P/three.min.js"
python3 - "$D" <<'PY'
import sys,base64,re,os,hashlib
D=sys.argv[1];P=D+'/pwa'
s=open(D+'/index.html').read()
a='<script src="https://cdn.jsdelivr.net/npm/three@0.149.0/build/three.min.js"></script>'
assert s.count(a)==1; s=s.replace(a,'<script src="three.min.js"></script>')
fd=D+'/android/app/src/main/assets/www/fonts'
css=open(fd+'/manrope.css').read()
css=re.sub(r"url\((fonts/[^)]+)\)",lambda m:"url(data:font/woff2;base64,"+base64.b64encode(open(D+'/android/app/src/main/assets/www/'+m.group(1),'rb').read()).decode()+")",css)
a='<link href="https://fonts.googleapis.com/css2?family=Manrope:wght@400;500;600;700;800&display=swap" rel="stylesheet">'
assert s.count(a)==1; s=s.replace(a,'<style>'+css+'</style>')
head='''<link rel="manifest" href="manifest.webmanifest">
<link rel="apple-touch-icon" href="icons/icon-180.png">
<link rel="icon" type="image/png" sizes="192x192" href="icons/icon-192.png">
<meta name="apple-mobile-web-app-capable" content="yes">
<meta name="mobile-web-app-capable" content="yes">
<meta name="apple-mobile-web-app-title" content="Meu pet">
<meta name="apple-mobile-web-app-status-bar-style" content="default">
<meta name="theme-color" content="#FBF5EE">
'''
s=s.replace('<meta charset="UTF-8">','<meta charset="UTF-8">\n'+head,1)
inst='''<div id="ios" hidden><div class="iosc"><b>Instale na sua tela de início</b><p>Toque em <span class="ioi"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 3v12M8 7l4-4 4 4"/><path d="M5 12v7a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2v-7"/></svg></span> <b>Compartilhar</b> lá embaixo e depois em <b>Adicionar à Tela de Início</b>. Pronto: o app fica no seu celular e abre até sem internet.</p><button class="tb" id="iosX">Agora não</button></div></div>
<style>#ios{position:fixed;left:12px;right:12px;top:calc(12px + env(safe-area-inset-top,0px));z-index:70}#ios[hidden]{display:none}.iosc{background:var(--sf);border-radius:20px;padding:16px 16px 8px;box-shadow:var(--lift);border:2px solid #7FD99A}.iosc p{margin:6px 0 4px;color:var(--mut);font-weight:600;font-size:15px}.ioi svg{width:18px;height:18px;vertical-align:-3px;color:#2F7DF6}</style>
<script>
(function(){
  if('serviceWorker' in navigator)addEventListener('load',function(){navigator.serviceWorker.register('sw.js').catch(function(){})});
  var ios=/iPhone|iPad|iPod/.test(navigator.userAgent)||(navigator.platform==='MacIntel'&&navigator.maxTouchPoints>1);
  var standalone=navigator.standalone||matchMedia('(display-mode: standalone)').matches;
  if(ios&&!standalone&&!localStorage.getItem('iosHint')){addEventListener('load',function(){var e=document.getElementById('ios');e.hidden=false;document.getElementById('iosX').onclick=function(){e.hidden=true;localStorage.setItem('iosHint','1')}})}
  try{if(navigator.storage&&navigator.storage.persist)navigator.storage.persist()}catch(e){}
})();
</script>
'''
s=s.replace('</body>',inst+'</body>',1)
open(P+'/index.html','w').write(s)
ver=hashlib.sha1((s+str(os.path.getsize(P+'/three.min.js'))).encode()).hexdigest()[:10]
open(P+'/sw.js','w').write('''const V='meupet-%s';
const FILES=['./','index.html','three.min.js','manifest.webmanifest','icons/icon-180.png','icons/icon-192.png','icons/icon-512.png'];
self.addEventListener('install',e=>{e.waitUntil(caches.open(V).then(c=>c.addAll(FILES)).then(()=>self.skipWaiting()))});
self.addEventListener('activate',e=>{e.waitUntil(caches.keys().then(k=>Promise.all(k.filter(x=>x!==V).map(x=>caches.delete(x)))).then(()=>self.clients.claim()))});
self.addEventListener('fetch',e=>{const r=e.request;if(r.method!=='GET')return;const u=new URL(r.url);
  if(u.origin===location.origin){e.respondWith(caches.match(r,{ignoreSearch:true}).then(m=>m||fetch(r).then(res=>{const c=res.clone();caches.open(V).then(x=>x.put(r,c));return res})).catch(()=>caches.match('index.html')));return}
  if(/fonts\\.(googleapis|gstatic)\\.com/.test(u.host))e.respondWith(caches.open(V+'-f').then(c=>c.match(r).then(m=>m||fetch(r).then(res=>{c.put(r,res.clone());return res}))));
});
'''%ver)
open(P+'/manifest.webmanifest','w').write('''{"name":"Meu amor, meu pet","short_name":"Meu pet","start_url":"./","scope":"./","display":"standalone","background_color":"#FBF5EE","theme_color":"#FBF5EE","orientation":"portrait","lang":"pt-BR",
"icons":[{"src":"icons/icon-192.png","sizes":"192x192","type":"image/png"},{"src":"icons/icon-512.png","sizes":"512x512","type":"image/png"},{"src":"icons/icon-512.png","sizes":"512x512","type":"image/png","purpose":"maskable"}]}
''')
print('pwa ok',ver)
PY
