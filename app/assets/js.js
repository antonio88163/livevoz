(function(N){
var w=window;
if(!w.lvbg){w.lvbg=1;
 try{Object.defineProperty(document,'hidden',{configurable:true,get:function(){return false}});
 Object.defineProperty(document,'visibilityState',{configurable:true,get:function(){return 'visible'}})}catch(x){}
 ['visibilitychange','webkitvisibilitychange','pagehide','freeze','blur'].forEach(function(n){w.addEventListener(n,function(ev){if(ev.target===w||ev.target===document)ev.stopImmediatePropagation()},true)});
 w.requestAnimationFrame=function(f){return setTimeout(function(){f(performance.now())},50)};
 w.cancelAnimationFrame=function(i){clearTimeout(i)};
}
var p=location.pathname.toLowerCase(),login=p.indexOf('/login')>=0;
if(!w.lvt||Date.now()-w.lvt>8000){w.lvt=Date.now();
 var j=function(h,id){var m=h.match(new RegExp('<script[^>]*id="'+id+'"[^>]*>([\\s\\S]*?)</scr'+'ipt>'));return m?JSON.parse(m[1]):null};
 fetch('/@'+N+'/live',{credentials:'include'}).then(function(r){return r.text()}).then(function(h){var s=j(h,'SIGI_STATE');var i=s&&s.LiveRoom&&s.LiveRoom.liveRoomUserInfo;
  if(i&&i.user&&i.user.uniqueId.toLowerCase()==N){w.lvf=i.user.avatarLarger||i.user.avatarThumb;var st=(i.liveRoom&&i.liveRoom.status)||i.user.status;w.lvon=st==2}}).catch(function(){});
 if(!w.lvf)fetch('/@'+N,{credentials:'include'}).then(function(r){return r.text()}).then(function(h){var u=j(h,'__UNIVERSAL_DATA_FOR_REHYDRATION__');u=u&&u.__DEFAULT_SCOPE__['webapp.user-detail'];if(u&&u.userInfo)w.lvf=u.userInfo.user.avatarLarger}).catch(function(){});
}
var uid=document.querySelector('[data-e2e="user-profile-uid"]');
var meu=p.indexOf('/@'+N+'/live')==0&&w.lvon!==false&&(!uid||uid.innerText.trim().toLowerCase().replace('@','')==N);
var fim=/LIVE has ended|LIVE ended|LIVE (foi )?encerrad|LIVE terminou/i.test(document.body.innerText);
var chat=!!document.querySelector('[data-e2e="chat-message"],[data-e2e="social-message"],[data-e2e="chat-room"]');
var on=meu&&!fim&&(w.lvon===true||chat);
if(!meu&&!login)document.querySelectorAll('video,audio').forEach(function(v){v.muted=true;v.pause()});
LV.status(on,fim||w.lvon===false,w.lvf||'',login,meu);
// deixa só o vídeo da live, preenchendo o quadro
if(meu&&!login){var v=[].slice.call(document.querySelectorAll('video')).sort(function(x,y){return y.videoWidth*y.videoHeight-x.videoWidth*x.videoHeight})[0];
 if(v){var put=function(e,k,val){e.style.setProperty(k,val,'important')};
  [['position','fixed'],['left','0'],['top','0'],['width','100vw'],['height','100vh'],['max-width','none'],['max-height','none'],['object-fit','cover'],['z-index','2147483647'],['transform','none'],['background','#000']].forEach(function(c){put(v,c[0],c[1])});
  for(var x=v.parentElement;x&&x!==document.body;x=x.parentElement){put(x,'transform','none');put(x,'filter','none');put(x,'perspective','none');put(x,'contain','none');put(x,'will-change','auto');put(x,'z-index','auto')}}}
w.lvst={on:on};
var SEL='[data-e2e="chat-message"],[data-e2e="social-message"],[data-e2e="gift-message"]';
var GIFT=/^(sent|enviou|mandou)\s+/i,FOL=/^(followed|seguiu|começou a seguir)/i,LIK=/^(liked|curtiu)/i;
if(!w.lvscan)w.lvscan=function(){
 var q=document.querySelectorAll(SEL),now=Date.now(),on=w.lvst.on;
 if(!w.lvt0){if(!on)return;w.lvt0=now;w.lvseen={}}
 var old=now-w.lvt0<3000,last=-1,k;
 for(k=0;k<q.length;k++)if(q[k].lv)last=k;
 for(k=0;k<q.length;k++){var e=q[k];if(e.lv)continue;
  var L=e.innerText.split('\n').map(function(x){return x.trim()}).filter(Boolean);
  var o=e.querySelector('[data-e2e="message-owner-name"]');
  var a=o?o.innerText.trim():'',i=a?L.indexOf(a):-1;
  if(i<0){i=0;while(i<L.length-1&&/^[0-9]+$/.test(L[i]))i++;if(!a)a=L[i]||''}
  var t=L.slice(i+1).join(' ').trim();
  if(!a||!t)continue;
  e.lv=1;
  var key=a+'|'+t,seen=w.lvseen[key];w.lvseen[key]=now;
  if(old||!on||k<last||(seen&&now-seen<60000))continue;
  var type=e.getAttribute('data-e2e');
  if(type=='gift-message'||(type=='social-message'&&GIFT.test(t))){
   var g=t.replace(GIFT,'').replace(/\s*[x×]\s*\d+.*$/i,'').trim();
   LV.msg(a,'mandou '+(g||'um presente')+', muito obrigado!',1);
  }else if(type=='social-message'){
   if(FOL.test(t))LV.msg(a,t,2);else if(LIK.test(t))LV.msg(a,t,3);
  }else LV.msg(a,t,0);
 }
};
if(!w.lvobs&&document.body){w.lvobs=new MutationObserver(function(){if(!w.lvwait)w.lvwait=setTimeout(function(){w.lvwait=0;w.lvscan()},150)});w.lvobs.observe(document.body,{childList:true,subtree:true,characterData:true})}
w.lvscan();
})
