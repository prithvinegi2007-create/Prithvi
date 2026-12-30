import {t} from './i18n.js';
import {privateImage,getToken} from './api.js';
const paths = {
 home:'M3 10l9-7 9 7v10a1 1 0 0 1-1 1h-5v-7H9v7H4a1 1 0 0 1-1-1z',
 search:'M11 19a8 8 0 1 0 0-16 8 8 0 0 0 0 16z M17 17l4 4',
 grid:'M3 3h8v8H3z M13 3h8v8h-8z M3 13h8v8H3z M13 13h8v8h-8z',
 chat:'M21 11a8 8 0 0 1-8 8H8l-5 3v-6a8 8 0 0 1-1-5 9 9 0 0 1 9-9h1a9 9 0 0 1 9 9z',
 user:'M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8z M4 21v-2a8 8 0 0 1 16 0v2',
 shield:'M12 22s8-4 8-11V5l-8-3-8 3v6c0 7 8 11 8 11z M8 12l3 3 5-6',
 check:'M5 12l4 4L19 6',
 arrow:'M4 12h15 M14 7l5 5-5 5',
 chevron:'M9 18l6-6-6-6',
 pin:'M20 10c0 5-8 12-8 12S4 15 4 10a8 8 0 1 1 16 0z M12 13a3 3 0 1 0 0-6 3 3 0 0 0 0 6z',
 book:'M12 6c-3-3-7-3-10-2v15c4-1 7-1 10 2 3-3 6-3 10-2V4c-3-1-7-1-10 2z M12 6v15',
 tool:'M14 6a5 5 0 0 0-6 6L2 18l4 4 6-6a5 5 0 0 0 6-6l-4 3-3-3z',
 bolt:'M13 2L4 14h7l-1 8 10-13h-7z',
 build:'M3 21h18 M5 21V8l7-5 7 5v13 M9 21v-7h6v7',
 drop:'M12 2c-3 5-7 9-7 13a7 7 0 0 0 14 0c0-4-4-8-7-13z', wind:'M3 8h13a3 3 0 1 0-3-3 M2 12h18a3 3 0 1 1-3 3 M4 16h8a3 3 0 1 1-3 3', sun:'M12 16a4 4 0 1 0 0-8 4 4 0 0 0 0 8z M12 2v2 M12 20v2 M2 12h2 M20 12h2 M5 5l2 2 M17 17l2 2 M19 5l-2 2 M7 17l-2 2',
 moon:'M20 15a9 9 0 0 1-11-11 9 9 0 1 0 11 11z',
 menu:'M3 6h18 M3 12h18 M3 18h18',
 filter:'M3 5h18 M6 12h12 M9 19h6',
 close:'M6 6l12 12 M18 6L6 18',
 star:'M12 2l3 6 7 1-5 5 1 7-6-3-6 3 1-7-5-5 7-1z',
 image:'M3 4h18v16H3z M3 16l5-5 4 4 3-3 6 6 M16 9a2 2 0 1 0 0-4 2 2 0 0 0 0 4z',
 copy:'M8 8h13v13H8z M16 8V3H3v13h5'
};
export function icon(name, size=22) {
  const svg=document.createElementNS('http://www.w3.org/2000/svg','svg');
  for (const [key,value] of Object.entries({viewBox:'0 0 24 24',width:size,height:size,fill:'none',stroke:'currentColor','stroke-width':'1.7','stroke-linecap':'round','stroke-linejoin':'round','aria-hidden':'true'})) svg.setAttribute(key,value);
  const path=document.createElementNS(svg.namespaceURI,'path'); path.setAttribute('d',paths[name] || paths.grid); svg.append(path); return svg;
}
export function el(tag, props={}, ...children) {
  const node=document.createElement(tag);
  for (const [key,value] of Object.entries(props)) {
    if (value === null || value === undefined || value === false) continue;
    if (key === 'class') node.className=value;
    else if (key === 'on') for (const [event,fn] of Object.entries(value)) node.addEventListener(event,fn);
    else if (key === 'value') node.value=value;
    else if (key === 'checked' || key === 'disabled' || key === 'required' || key === 'multiple') node[key]=Boolean(value);
    else node.setAttribute(key,String(value));
  }
  for (const child of children.flat(Infinity)) if (child !== null && child !== undefined && child !== false) node.append(child instanceof Node ? child : document.createTextNode(String(child)));
  return node;
}
export const link=(label,route,cls='')=>el('a',{href:'#'+route,class:cls},label);
export const btn=(label,fn,cls='button')=>el('button',{type:'button',class:cls,on:{click:fn}},label);
export const action=(label,name,route,cls='button')=>link([icon(name,19),label],route,cls);
export function field(label,input,hint='') {
  const id=input.id || 'field-'+crypto.randomUUID(); input.id=id;
  const error=el('span',{class:'field-error',id:id+'-error','aria-live':'polite'});
  input.setAttribute('aria-describedby',id+'-error');
  return el('div',{class:'field'},el('label',{for:id},label),input,hint && el('small',{},hint),error);
}
export function select(name,items,selected='',placeholder='') {
  const node=el('select',{name});
  if (placeholder) node.append(el('option',{value:''},placeholder));
  for (const item of items) node.append(el('option',{value:item.value},item.label));
  node.value=String(selected ?? ''); return node;
}
export function notice(message,type='info') { return el('div',{class:'notice '+type,role:type==='error'?'alert':'status'},message); }
export function empty(message) { return el('div',{class:'empty'},icon('grid',30),el('p',{},message)); }
export function showError(input,message) {
  const target=document.getElementById(input.id+'-error');
  if (target) target.textContent=message;
  input.setAttribute('aria-invalid',message?'true':'false');
}
export function modal(content,label) {
  const dialog=el('dialog',{class:'dialog','aria-label':label},btn(icon('close'),()=>dialog.close(),'icon-button dialog-close'),content);
  dialog.querySelector('.dialog-close').setAttribute('aria-label',t('close'));
  dialog.addEventListener('close',()=>dialog.remove(),{once:true});
  document.body.append(dialog); dialog.showModal(); return dialog;
}
export function safeImage(url) {
  if (!url) return '';
  if (/^data:image\/(jpeg|png|webp);base64,/i.test(url)) return url;
  if (/^\/media\/[0-9a-f-]{36}\/(thumbnail|original)$/i.test(url)) return 'assets/images/work-placeholder.svg';
  try {
    const parsed=new URL(url,location.href);
    if (['http:','https:','blob:'].includes(parsed.protocol) && (parsed.origin===location.origin || parsed.origin==='http://localhost:8080' || parsed.protocol==='https:' || parsed.protocol==='blob:')) return parsed.href;
  } catch {}
  return '';
}
export function img(src,alt,cls=''){
 const node=el('img',{src:safeImage(src),alt,class:cls,loading:'lazy'});
 if(/^\/media\/[0-9a-f-]{36}\/(thumbnail|original)$/i.test(src||'')&&getToken())
  privateImage(src).then(url=>{if(url){node.src=url;if(url.startsWith('blob:'))node.addEventListener('load',()=>URL.revokeObjectURL(url),{once:true});}}).catch(()=>{});
 return node;
}