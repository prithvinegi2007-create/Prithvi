import {t,lang,setLanguage,number,date,dateTime} from './i18n.js';
import {api,post,isDemo,getToken,setToken,clearToken,privateImage} from './api.js';
import {el,icon,link,btn,action,field,select,notice,empty,showError,modal,img} from './ui.js';
import {createWorkspace} from './workspace.js';
const root=document.getElementById('app');
let account=null,catalog={categories:[],localities:[],skills:[]},generation=0,poll=null,unread=0,flash='',drawer=false,railExpanded=false;
let theme=localStorage.getItem('sk-theme')==='dark'?'dark':'light';
document.documentElement.dataset.theme=theme;
const go=route=>{if(location.hash==='#'+route)render();else location.hash=route;};
const nameOf=x=>lang()==='hi'?x.nameHi:x.nameEn;
const choices=items=>items.map(x=>({value:x.id,label:nameOf(x)}));
const opts=keys=>keys.map(k=>({value:k,label:t(k)}));
const input=(name,type='text',value='',attrs={})=>el('input',{name,type,value,...attrs});
const area=(name,value='',max=1000)=>el('textarea',{name,maxlength:max,rows:4},value||'');
const check=(name,label,checked=false)=>{const x=input(name,'checkbox','true',{checked});const id='check-'+crypto.randomUUID();x.id=id;return el('div',{class:'check-field'},el('div',{class:'check'},x,el('label',{for:id},label)),el('span',{class:'field-error',id:id+'-error','aria-live':'polite'}));};
const control=(name,items,value='',placeholder='')=>select(name,items,value,placeholder);
const panel=(...children)=>el('section',{class:'panel'},children);
const title=(key,copy='')=>el('div',{class:'page-heading'},el('h1',{},t(key)),copy&&el('p',{},t(copy)));
const actions=(...children)=>el('div',{class:'actions'},children);
const button=(key,fn,cls='button secondary')=>btn(t(key),()=>run(fn),cls);
const postGo=async(path,body,dest)=>{await post(path,body);flash=t('saved');go(dest);};
async function run(fn){try{await fn();}catch(e){flash=e.status===429?t('rateLimited'):e.status===401?t('signedOut'):t('failed');showFlash();}}
function showFlash(){const n=document.getElementById('flash');if(n&&flash){n.replaceChildren(notice(flash));flash='';}}
function form(fields,label,handler,validate){
 const submit=el('button',{type:'submit',class:'button primary'},t(label));
 const f=el('form',{class:'stack',novalidate:true},fields,submit);
 f.addEventListener('submit',async e=>{
  e.preventDefault();const values={};
  for(const x of f.querySelectorAll('[name]')) values[x.name]=x.type==='checkbox'?x.checked:x.type==='file'?x.files[0]:x.type==='number'?(x.value===''?null:Number(x.value)):x.type==='password'?x.value:x.value.trim();
  let valid=true;
  for(const x of f.querySelectorAll('[name]')){
   let error='';
   if(x.required && (x.type==='checkbox'?!x.checked:!x.value.trim()))error=t('required');
   else if(x.type==='email'&&x.value&&!x.validity.valid)error=t('invalidEmail');
   else if(x.minLength>0 && x.value.length<x.minLength)error=t(x.type==='password'?'shortPassword':'invalid');
   else if(!x.validity.valid)error=t('invalid');
   if(error)valid=false;showError(x,error);
  }
  const custom=validate?.(values,f)||{};
  for(const [key,error] of Object.entries(custom)){const x=f.elements.namedItem(key);if(x){showError(x,error);valid=false;}}
  if(!valid){f.querySelector('[aria-invalid=true]')?.focus();return;}
  submit.disabled=true;submit.classList.add('loading-button');
  try{await handler(values,f);}catch(err){const msg=err.status===401?t('loginFailed'):err.status===429?t('rateLimited'):t('failed');f.querySelector('.form-feedback')?.remove();f.prepend(el('div',{class:'form-feedback'},notice(msg,'error')));}
  finally{submit.disabled=false;submit.classList.remove('loading-button');}
 });return f;
}
function badge(busy,checked){return el('div',{class:'badges'},el('span',{class:'badge '+(busy?'busy':'available')},el('i',{class:'dot'}),t(busy?'busy':'availableLabel')),checked&&el('span',{class:'badge checked'},icon('shield',15),t('checked')));}
function price(p){return p.priceFrom==null||!p.priceUnit||p.priceUnit==='ON_REQUEST'?t('onRequest'):t('from')+' ₹'+number(p.priceFrom)+' '+t(p.priceUnit);}
function tags(items=[]){return el('div',{class:'tags'},items.map(s=>el('span',{class:'tag'},s)));}
const serviceKinds=[
 {key:'tutor',icon:'book',match:/tutor|शिक्षक|ट्यूटर/i},
 {key:'plumber',icon:'tool',match:/plumb|प्लंबर/i},
 {key:'electrician',icon:'bolt',match:/electric|इलेक्ट्री/i},
 {key:'contractor',icon:'build',match:/contract|ठेकेदार/i},
 {key:'ro',icon:'drop',match:/\b(?:ro|reverse osmosis|water purifier)\b|आरओ/i},
 {key:'ac',icon:'wind',match:/\b(?:ac|air condition(?:er|ing))\b|एसी/i}
];
function serviceKind(name){return serviceKinds.find(k=>k.match.test(String(name||'')));}
function artwork(p){const kind=serviceKind(p.category)||serviceKind(p.categoryNameEn)||serviceKind(p.categoryNameHi);return kind?.key==='ro'||kind?.key==='ac'?'assets/images/work-placeholder.svg':'assets/images/'+(kind?.key||'contractor')+'-work.svg';}
function card(p){
 const pic=p.firstPhotoUrl||artwork(p);
 return el('article',{class:'provider-card'},el('a',{href:'#/provider/'+p.id,class:'card-art','aria-label':t('viewProfile')+' · '+p.name},img(pic,'', 'cover')),
  el('div',{class:'card-body'},badge(p.busy,p.checkedBadge),el('h3',{},link(p.name,'/provider/'+p.id)),el('p',{class:'muted meta'},icon('pin',16),p.category+' · '+p.locality),
  el('p',{class:'card-facts'},number(p.experienceYears)+' '+t('years')+' · '+price(p)),tags(p.skills),
  el('div',{class:'card-bottom'},el('span',{class:'rating'},icon('star',17),t('neighbours',{n:number(p.recommendationCount)})),
    link(t('viewProfile'),'/provider/'+p.id,'text-link'),protectedLink(t('message'),'/start-chat/'+p.id,'CUSTOMER','button secondary'))));
}
function pager(p,path,params=new URLSearchParams()){
 if(!p||p.pages<=1)return null;
 const target=n=>{const q=new URLSearchParams(params);q.set('page',n);return path+'?'+q;};
 return el('nav',{class:'pager','aria-label':t('page')},p.page>0&&link(t('previous'),target(p.page-1),'button secondary'),
  t('page')+' '+number(p.page+1)+' / '+number(p.pages),p.page+1<p.pages&&link(t('next'),target(p.page+1),'button secondary'));
}
function requireLogin(route,role=''){
 if(!account){sessionStorage.setItem('sk-return',route);go('/login');return false;}
 if(role&&account.role!==role){flash=t('roleRequired');showFlash();return false;}return true;
}
function protectedLink(label,route,role,cls='button primary'){
 return btn(label,()=>{if(requireLogin(route,role))go(route);},cls);
}
function toggleGroup(label,values,active,fn,cls){
 return el('div',{class:'toggle '+cls,role:'group','aria-label':label},values.map(v=>
  el('button',{type:'button',class:v.value===active?'selected':'','aria-pressed':v.value===active,on:{click:()=>fn(v.value)}},v.label)));
}
function navItems(){
 const items=[['home','home','/'],['search','search','/search'],['how','grid','/how']];
 if(account)items.push(['inbox','chat','/inbox']);
 if(account?.role==='PROVIDER')items.push(['dashboard','user','/dashboard']);
 if(account?.role==='ADMIN')items.push(['admin','shield','/admin/pending']);
 return items;
}
function navList(cls){
 const path=location.hash.slice(1).split('?')[0]||'/';
 return el('nav',{class:cls,'aria-label':t('nav')},navItems().map(([key,ic,route])=>
  el('a',{href:'#'+route,class:'nav-item '+(path===route?'active':''),'aria-label':t(key),'aria-current':path===route?'page':null,on:{click:()=>{drawer=false;}}},
   icon(ic),el('span',{},t(key)),key==='inbox'&&unread>0&&el('b',{class:'count'},number(unread))))); 
}
function menuButton(){
 const b=btn(icon('menu'),()=>{drawer=!drawer;shell();render();},'icon-button mobile-menu');
 b.setAttribute('aria-label',t('menu'));b.setAttribute('aria-expanded',String(drawer));return b;
}
function header(){
 const language=toggleGroup(t('language'),[{value:'en',label:'English'},{value:'hi',label:'हिन्दी'}],lang(),async v=>{
  if(v===lang())return;setLanguage(v);if(account)run(()=>post('/account/language',{language:v}));shell();render();
 },'language-toggle');
 const themes=toggleGroup(t('theme'),[{value:'light',label:icon('sun',19)},{value:'dark',label:icon('moon',19)}],theme,v=>{
  theme=v;localStorage.setItem('sk-theme',v);document.documentElement.dataset.theme=v;
  document.querySelectorAll('.theme-toggle button').forEach((b,i)=>b.setAttribute('aria-pressed',String((i===0?'light':'dark')===v)));
 },'theme-toggle');
 [...themes.children].forEach((b,i)=>b.setAttribute('aria-label',t(i?'dark':'light')));
 const accountControl=account?el('details',{class:'account-menu'},el('summary',{class:'button secondary'},icon('user',18),account.name),
  el('div',{class:'account-pop'},link(t('inbox'),'/inbox'),account.role==='PROVIDER'&&link(t('dashboard'),'/dashboard'),
   account.role==='ADMIN'&&link(t('admin'),'/admin/pending'),button('logout',async()=>{try{await post('/logout');}finally{clearToken();account=null;unread=0;shell();go('/');}}))):
  el('a',{href:'#/login',class:'button primary login-link',on:{click:()=>{const current=location.hash.slice(1)||'/';if(!current.startsWith('/login')&&!current.startsWith('/register'))sessionStorage.setItem('sk-return',current);}}},t('login'));
 return el('header',{class:'site-header'},el('div',{class:'header-inner'},
  menuButton(),
  el('a',{href:'#/',class:'brand','aria-label':'ServiceKart · '+t('home')},img('assets/images/servicekart-logo.svg','ServiceKart')),
  el('div',{class:'header-tools'},account&&el('a',{href:'#/inbox',class:'icon-button inbox-link','aria-label':t('inbox')+(unread?' '+number(unread):'')},icon('chat',20),unread>0&&el('b',{class:'count'},number(unread))),isDemo&&el('span',{class:'demo-pill'},el('i',{class:'dot'}),t('demo')),language,themes,accountControl)));
}
function rail(){
 const toggle=btn(icon('menu',20),()=>{railExpanded=!railExpanded;const r=root.querySelector('.rail');r.classList.toggle('expanded',railExpanded);toggle.setAttribute('aria-expanded',String(railExpanded));},'rail-toggle');
 toggle.setAttribute('aria-label',t('menu'));toggle.setAttribute('aria-expanded',String(railExpanded));
 return el('aside',{class:'rail'+(railExpanded?' expanded':'')},navList('rail-nav'),toggle);
}
function shell(){
 const main=el('main',{id:'main',tabindex:'-1',class:'main-content'});
 const skip=document.querySelector('.skip');if(skip)skip.textContent=t('skip');
 root.replaceChildren(header(),rail(),
  ...(drawer?[el('div',{class:'drawer-backdrop',on:{click:e=>{if(e.target===e.currentTarget){drawer=false;shell();render();}}}},
   el('div',{class:'drawer'},btn(icon('close'),()=>{drawer=false;shell();render();},'icon-button drawer-close'),navList('drawer-nav'),
    link(t('join'),'/register','button secondary')))]:[]),
  el('div',{id:'flash',class:'flash-region','aria-live':'polite'}),main,el('footer',{class:'site-footer'},el('span',{},'ServiceKart · '+t('footer')),link(t('privacy'),'/privacy')));
 if(drawer){const close=root.querySelector('.drawer-close');close?.setAttribute('aria-label',t('close'));close?.focus();}
 showFlash();
}
function sectionHeading(key,copy,extra){return el('div',{class:'section-heading'},el('div',{},el('h2',{},t(key)),copy&&el('p',{},t(copy))),extra);}
function homeSearch(){
 const c=control('category',choices(catalog.categories),'',t('allServices'));
 const l=control('locality',choices(catalog.localities),'',t('allAreas'));
 const f=el('form',{class:'hero-search'},field(t('service'),c),field(t('local'),l),el('button',{type:'submit',class:'button primary search-button'},icon('search',20),t('find')));
 f.addEventListener('submit',e=>{e.preventDefault();const q=new URLSearchParams();if(c.value)q.set('category',c.value);if(l.value)q.set('locality',l.value);go('/search'+(q.size?'?'+q:''));});return f;
}
async function home(){
 const result=await api('/search?language='+lang());
 const hero=el('section',{class:'hero'},el('div',{class:'hero-copy'},
  el('div',{class:'eyebrow'},el('i',{class:'dot'}),t('eyebrow')),
  el('h1',{},t('heroStart'),el('br'),el('em',{},t('heroAccent'))),el('p',{class:'hero-description'},t('heroCopy')),homeSearch()),
  el('div',{class:'hero-art'},img('assets/images/neighbourhood.svg','', 'neighbourhood'),
   el('div',{class:'art-label'},icon('shield',21),t('verified'))));
 const rank=name=>{const i=serviceKinds.findIndex(k=>k.match.test(name));return i<0?serviceKinds.length:i;};
 const ordered=[...catalog.categories].sort((a,b)=>rank(a.nameEn)-rank(b.nameEn));
 const categories=el('section',{class:'section'},sectionHeading('popular','popularCopy',action(t('viewAll'),'arrow','/search','text-link')),
  el('div',{class:'category-grid'},ordered.slice(0,6).map((c,i)=>{
   const kind=serviceKind(c.nameEn);
   return el('a',{class:'category-card',href:'#/search?category='+c.id},
    el('div',{class:'category-icon tone-'+(i%4)},icon(kind?.icon||'grid',27)),
    el('div',{},el('h3',{},nameOf(c)),kind&&el('p',{},t(kind.key+'Desc'))),icon('chevron',18));
  })));
 const rec=el('section',{class:'section'},sectionHeading('neighboursTitle','neighboursCopy',action(t('viewProviders'),'arrow','/search','text-link')),
  result.results.items.length?el('div',{class:'provider-grid'},result.results.items.slice(0,3).map(card)):empty(t('noResults')));
 const steps=el('section',{class:'section'},sectionHeading('stepsTitle','',null),
  el('div',{class:'steps-grid'},[1,2,3].map(n=>el('article',{class:'step-card'},el('span',{class:'step-number'},'0'+n),
   el('h3',{},t('step'+n)),el('p',{},t('step'+n+'Copy'))))));
 const join=el('section',{class:'join-banner'},el('div',{},el('h2',{},t('joinTitle')),el('p',{},t('joinCopy'))),
  link(t('join'),'/register?role=PROVIDER','button primary'));
 return el('div',{class:'home-page'},hero,categories,rec,steps,join);
}
async function search(params){
 const q=new URLSearchParams(params);q.set('language',lang());
 const data=await api('/search?'+q);
 const filters=[
  field(t('category'),control('category',choices(catalog.categories),params.get('category')||'',t('allServices'))),
  field(t('locality'),control('locality',choices(catalog.localities),params.get('locality')||'',t('allAreas'))),
  field(t('skill'),control('skill',catalog.skills.map(s=>({value:s,label:s})),params.get('skill')||'',t('allSkills'))),
  field(t('maxPrice'),input('maxPrice','number',params.get('maxPrice')||'',{min:0,max:1000000})),
  field(t('minExperience'),input('minExperience','number',params.get('minExperience')||'',{min:0,max:60})),
  field(t('minRecommendations'),input('minRecommendations','number',params.get('minRecommendations')||'',{min:1,max:50})),
  field(t('sortLabel'),control('sort',opts(['recommended','price_low','experienceSort','newest']).map(x=>({...x,value:x.value==='experienceSort'?'experience':x.value})),params.get('sort')||'recommended')),
  check('available',t('availableOnly'),params.get('available')==='true'),check('checked',t('checked'),params.get('checked')==='true')];
 const f=el('form',{class:'filter-form'},el('div',{class:'filter-grid'},filters),actions(el('button',{class:'button primary',type:'submit'},t('apply')),link(t('clear'),'/search','button secondary')));
 f.addEventListener('submit',e=>{e.preventDefault();const n=new URLSearchParams();for(const [k,v] of new FormData(f))if(v)n.set(k,v);go('/search?'+n);});
 const details=el('details',{class:'panel filter-panel'},el('summary',{},icon('filter'),t('filters'),el('span',{class:'filter-count'},number([...params.keys()].filter(k=>!['page','sort'].includes(k)).length))),f);
 if(matchMedia('(min-width: 800px)').matches)details.open=true;
 const chips=el('div',{class:'chips'},[...params.entries()].filter(([k])=>!['page','sort'].includes(k)).map(([k,v])=>{
  const n=new URLSearchParams(params);n.delete(k);n.delete('page');
  let label=v;if(k==='category'||k==='locality'){const item=(k==='category'?catalog.categories:catalog.localities).find(x=>String(x.id)===v);if(item)label=nameOf(item);}
  else if(v==='true')label=t(k==='available'?'availableOnly':'checked');
  return link(label+' ×','/search'+(n.size?'?'+n:''),'chip');
 }));
 return el('div',{class:'content-page'},title('resultsTitle','resultsCopy'),details,chips,
  el('div',{class:'section-heading'},el('h2',{},t('resultsCount',{n:number(data.results.total)}))),
  data.onRequestExcludedCount>0&&notice(t('priceExcluded')),data.results.items.length?el('div',{class:'provider-grid'},data.results.items.map(card)):empty(t('noResults')),
  pager(data.results,'/search',params));
}
async function profile(id,params){
 const data=await api('/providers/'+id+'?page='+(params.get('page')||0)),p=data.provider;
 const category=lang()==='hi'?p.categoryNameHi:p.categoryNameEn;
 const gallery=data.photos.length?el('div',{class:'photo-grid'},data.photos.map(photo=>{
  const source=photo.imageUrl||photo.thumbnailUrl;
  return el('figure',{},btn(img(source,photo.caption||t('photo'),'cover'),()=>modal(el('figure',{},img(source,photo.caption||t('photo'),'large-photo'),el('figcaption',{},photo.caption)),t('enlarge')),'photo-button'),el('figcaption',{},photo.caption));
 })):empty(t('noPhotos'));
 const recs=data.recommendations.items.map(r=>panel(el('h3',{},r.firstName+' · '+r.locality),el('strong',{},r.jobDone),el('p',{},r.note),
  r.hired&&el('span',{class:'badge checked'},t('hired')),el('small',{class:'muted'},date(r.date)),
  r.ownedByViewer&&actions(link(t('edit'),'/recommend-edit/'+r.id,'button secondary'),button('delete',async()=>{if(confirm(t('confirmDelete'))){await api('/recommendations/'+r.id,{method:'DELETE'});render();}}))));
 return el('div',{class:'content-page'},el('section',{class:'profile-hero panel'},
  el('div',{},el('div',{class:'eyebrow'},category+' · '+p.localityName),el('h1',{},p.providerName),badge(p.effectivelyBusy,p.checkedByAdmin),
  el('p',{},p.description),el('p',{class:'muted'},number(p.experienceYears)+' '+t('years')+' · '+price(p)),tags(p.skills),
  actions(protectedLink(t('msgProvider'),'/start-chat/'+id,'CUSTOMER'),protectedLink(t('recommendAction'),data.ownRecommendationId?'/recommend-edit/'+data.ownRecommendationId:'/recommend/'+id,'CUSTOMER','button secondary'))),
  img(data.photos[0]?.imageUrl||artwork(p),'','profile-art')),
  el('section',{class:'section'},sectionHeading('work','',null),gallery),
  el('section',{class:'section'},el('h2',{},t('neighbours',{n:number(data.recommendations.total)})),recs.length?el('div',{class:'stack'},recs):empty(t('noRecommendations')),pager(data.recommendations,'/provider/'+id,params)));
}
function auth(kind,params){
 const registering=kind==='register',role=params.get('role')==='PROVIDER'?'PROVIDER':'CUSTOMER';
 const email=input('email','text','',{required:true,maxlength:255,autocomplete:'username'});
 const pass=input('password','password','',{required:true,minlength:8,maxlength:100,autocomplete:registering?'new-password':'current-password'});
 const fields=registering?[
  field(t('role'),control('role',opts(['CUSTOMER','PROVIDER']),role)),
  field(t('name'),input('name','text','',{required:true,minlength:2,maxlength:120,autocomplete:'name'})),
  field(t(isDemo?'emailPhone':'email'),email,isDemo?t('phoneDemo'):''),field(t('password'),pass,t('passwordHint')),
  field(t('locality'),control('localityId',choices(catalog.localities),'',t('locality'))),
  field(t('language'),control('language',[{value:'en',label:'English'},{value:'hi',label:'हिन्दी'}],lang()))
 ]:[field(t(isDemo?'emailPhone':'email'),email),field(t('password'),pass),
  isDemo&&field(t('demoRole'),control('demoRole',opts(['CUSTOMER','PROVIDER','ADMIN']),'CUSTOMER'),t('demoLogin'))];
 return el('div',{class:'auth-page'},title(registering?'signUp':'signIn'),panel(
  form(fields,registering?'signUp':'login',async v=>{
   if(registering){v.localityId=Number(v.localityId);await api('/register',{method:'POST',body:v,anonymous:true});flash=t('registerDone');go('/login');}
   else{const r=await api('/login',{method:'POST',body:v,anonymous:true});setToken(r.token);account=r.account;
    const next=sessionStorage.getItem('sk-return');sessionStorage.removeItem('sk-return');shell();go(next&&/^\/(?!\/)[a-z0-9/-]*(?:\?[a-z0-9=&%+_.-]*)?$/i.test(next)?next:account.role==='PROVIDER'?'/dashboard':account.role==='ADMIN'?'/admin/pending':'/');updateUnread();}
  },v=>{const errors={};if(v.email&&!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(v.email)&&!(isDemo&&/^\+?\d{10,15}$/.test(v.email)))errors.email=t('invalidEmail');if(registering&&!v.localityId)errors.localityId=t('required');return errors;}),
  el('p',{class:'muted'},link(t(registering?'login':'signUp'),registering?'/login':'/register','text-link'))));
}
const workspace=createWorkspace({el,icon,link,btn,field,img,modal,notice,empty,t,lang,number,date,api,post,isDemo,dateTime,go,render,run,flash:v=>{flash=v;showFlash();},
 getAccount:()=>account,getCatalog:()=>catalog,nameOf,choices,opts,input,area,check,control,panel,title,actions,button,form,badge,tags,pager,setPoll:fn=>{poll=fn;}});
async function screen(){
 const raw=location.hash.slice(1)||'/',u=new URL(raw,location.origin),parts=u.pathname.split('/').filter(Boolean),[route,id]=parts,params=u.searchParams;
 if(!route)return home();
 if(route==='search')return search(params);
 if(route==='provider'&&/^\d+$/.test(id||''))return profile(id,params);
 if(route==='login'||route==='register')return auth(route,params);
 if(route==='privacy')return el('div',{class:'content-page'},title('privacy'),panel(el('p',{},t('privacyCopy'))));
 if(route==='how')return el('div',{class:'content-page'},title('stepsTitle'),[1,2,3].map(n=>panel(el('h2',{},t('step'+n)),el('p',{},t('step'+n+'Copy')))),link(t('find'),'/search','button primary'));
 if(!account){sessionStorage.setItem('sk-return',raw);return el('div',{class:'auth-page'},title('signInRequired','signInCopy'),link(t('login'),'/login','button primary'));}
 if(route==='start-chat'&&account.role==='CUSTOMER'&&/^\d+$/.test(id||''))return workspace.startChat(id);
 return workspace.screen(route,id,params);
}
async function render(){
 const current=++generation;poll=null;const main=document.getElementById('main');if(!main)return;
 main.setAttribute('aria-busy','true');main.replaceChildren(el('div',{class:'loading'},el('i',{class:'spinner'}),t('loading')));
 try{const view=await screen();if(current===generation)main.replaceChildren(view);}
 catch{if(current===generation)main.replaceChildren(notice(t('failed'),'error'),button('submit',render));}
 finally{if(current===generation){main.removeAttribute('aria-busy');showFlash();}}
}
async function updateUnread(){
 if(!account||document.visibilityState!=='visible')return;
 try{const r=await api('/chat/unread-count');if(unread!==r.count){unread=r.count;const aside=root.querySelector('.rail');if(aside)aside.querySelector('nav')?.replaceWith(navList('rail-nav'));const a=root.querySelector('.inbox-link');if(a){a.querySelector('.count')?.remove();a.setAttribute('aria-label',t('inbox')+(unread?' '+number(unread):''));if(unread)a.append(el('b',{class:'count'},number(unread)));}}}catch{}
}
document.querySelector('.skip')?.addEventListener('click',e=>{e.preventDefault();document.getElementById('main')?.focus();});
document.addEventListener('keydown',e=>{if(e.key==='Escape'&&drawer){drawer=false;shell();render();root.querySelector('.mobile-menu')?.focus();}});
window.addEventListener('hashchange',()=>{drawer=false;shell();render();updateUnread();window.scrollTo(0,0);});
setInterval(()=>{if(document.visibilityState==='visible'&&poll)run(poll);},12000);
setInterval(updateUnread,30000);
document.addEventListener('visibilitychange',()=>{if(document.visibilityState==='visible')updateUnread();});
async function start(){shell();try{catalog=await api('/catalog',{anonymous:true});if(getToken()){try{account=await api('/account');}catch{clearToken();}}shell();await render();updateUnread();}catch{document.getElementById('main').replaceChildren(notice(t('failed'),'error'),button('submit',start));}}
start();