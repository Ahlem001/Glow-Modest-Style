#!/usr/bin/env python3
"""Publish gateway-addressed snapshots from Springdoc exports. No secrets."""
from pathlib import Path
import json, copy
root=Path(__file__).resolve().parents[1]
src=root/'contracts/openapi/generated'
out=root/'api-gateway/src/main/resources/static/openapi'
out.mkdir(parents=True,exist_ok=True)
for name in ('profile-service','catalog-service','planner-service','favorites-service','partner-store-service','glow-challenges-service'):
    d=json.loads((src/(name+'.json')).read_text())
    d['servers']=[{'url':'/','description':'API Gateway (same origin)'}]
    d.setdefault('components',{}).setdefault('securitySchemes',{})['bearerAuth']={'type':'http','scheme':'bearer','bearerFormat':'JWT'}
    mapped={}
    for path,ops in d['paths'].items():
        if name=='catalog-service': new=path.replace('/api/v1/','/api/v1/catalog/',1)
        elif name=='profile-service': new=path.replace('/api/','/api/v1/',1)
        elif name=='glow-challenges-service':
            if path.startswith('/internal/benefits/'): new=path.replace('/internal/benefits/','/api/v1/benefits/',1)
            elif path.startswith('/api/admin/'): new=path.replace('/api/admin/','/api/v1/admin/',1)
            else: continue
        else: new=path
        for method,op in ops.items():
            if method not in ('get','post','put','patch','delete','head','options') or not isinstance(op,dict): continue
            public=(name=='catalog-service' and method=='get') or (name=='profile-service' and new in ('/api/v1/auth/login','/api/v1/auth/register','/api/v1/auth/public/partners'))
            op['security']=[] if public else [{'bearerAuth':[]}]
            op.pop('servers',None)
        mapped[new]=ops
    d['paths']=mapped
    d['info']['description']='Contrat exporté de Springdoc, chemins adaptés à la Gateway. Rafraîchir après changement des API.'
    (out/(name+'.json')).write_text(json.dumps(d,ensure_ascii=False,indent=2)+'\n')
