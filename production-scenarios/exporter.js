'use strict';
const fs = require('node:fs');
const http = require('node:http');
const fault = require('./shared/faults.js');
process.chdir(__dirname);
const signal = require('./shared/signals.js');
function cases() {
  return fs.readdirSync('.run',{withFileTypes:true})
    .filter(d=>d.isDirectory() && /^[0-9]{2}-[a-z0-9-]+$/.test(d.name))
    .map(d=>d.name).sort();
}
const cache = new Map();

function metrics(name) {
  const file = '.run/'+name+'/samples.tsv';
  const stat = fs.lstatSync(file,{throwIfNoEntry:false});
  if (!stat?.isFile()) return '';
  const key = stat.mtimeMs+':'+stat.size;
  if (cache.get(name)?.key === key) return cache.get(name).text;
  const rows = fs.readFileSync(file,'utf8').split('\n').slice(1,-1).map(s=>s.split('\t'));
  if (!rows.length || rows.some(r=>r.length!==9)) return '';
  const id = name.slice(0,2);
  const labels = 'scenario="'+id+'",lab="'+name.slice(3)+'"';
  const problem = r=>fault(Number(id),r);
  const groups = ['baseline','incident','recovery'].map(p=>rows.filter(r=>r[1]===p));
  const [base,incident,recovery]=groups;
  const last = rows.at(-1);
  const clean = base.length>0 && !base.some(problem);
  const seen = incident.some(problem);
  const restored = recovery.length>=5 && !recovery.slice(-5).some(problem);
  let text='';
  function add(metric,value,extra='') {
    text+='lab_'+metric+'{'+labels+extra+'} '+value+'\n';
  }
  add('capture_start_seconds',Date.parse(rows[0][0])/1000);
  add('last_probe_seconds',Date.parse(last[0])/1000);
  add('phase',groups.findIndex(g=>g.includes(last))+1);
  add('problem_observed',Number(seen));
  add('recovered',Number(clean && seen && restored));
  add('recent_fault_percent',100*rows.slice(-10).filter(problem).length/Math.min(10,rows.length));
  for (const group of groups) {
    if (!group.length) continue;
    const phase=',phase="'+group[0][1]+'"';
    const representative = group===incident ? group.findLast(problem) || group.at(-1) : group.at(-1);
    const [label,value]=signal(Number(id),representative);
    add('signal',value,phase+',signal="'+label+'"');
    const sorted=group.map(r=>Number(r[4])).sort((a,b)=>a-b);
    const count=group.filter(problem).length;
    add('probes',group.length,phase);
    add('affected_probes',count,phase);
    add('affected_percent',100*count/group.length,phase);
    add('p95_ms',sorted[Math.ceil(sorted.length*0.95)-1],phase);
    add('non_2xx',group.filter(r=>Number(r[3])>=300).length,phase);
  }
  cache.set(name,{key,text});
  return text;
}
http.createServer((req,res)=>{
  if (req.method!=='GET'||req.url!=='/metrics') return res.writeHead(404).end();
  try {
    const body=cases().map(metrics).join('');
    res.writeHead(200,{'Content-Type':'text/plain; version=0.0.4; charset=utf-8'});
    res.end(body);
  } catch(e) {
    console.error(e.message);
    res.writeHead(500).end();
  }
}).listen(20991,process.env.LAB_BIND || '127.0.0.1',()=>console.log('Incident metrics ready on port 20991'));
