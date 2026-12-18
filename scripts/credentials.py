"""Make private local credentials and optionally install them into the cluster."""
import json, secrets, subprocess, sys
from pathlib import Path

env = Path('.env')
if not env.exists():
    with env.open('x') as f:
        f.write('MYSQL_DATABASE=food\nMYSQL_USER=food\n')
        for name in ['MYSQL_PASSWORD', 'MYSQL_ROOT_PASSWORD', 'GRAFANA_PASSWORD']:
            f.write(name+'='+secrets.token_hex(20)+'\n')
v = dict(line.split('=', 1) for line in env.read_text().splitlines() if '=' in line and not line.startswith('#'))
if '--apply' in sys.argv:
    for ns, name, fields in [('food-ordering','mysql-auth',['MYSQL_USER','MYSQL_PASSWORD','MYSQL_ROOT_PASSWORD']),
                             ('monitoring','grafana-auth',['GRAFANA_PASSWORD'])]:
        data = {k: v[k] for k in fields}
        if any(not value or value.startswith('change-') for value in data.values()):
            raise ValueError('Set private credentials in .env first')
        obj = dict(apiVersion='v1', kind='Secret', metadata=dict(name=name,namespace=ns), stringData=data)
        subprocess.run(['kubectl','--cache-dir=D:/ese/.kube/cache','--context','kind-ssed-ese','apply','--server-side','-f','-'],
                       input=json.dumps(obj),text=True,check=True)
