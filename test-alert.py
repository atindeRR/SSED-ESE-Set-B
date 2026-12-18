"""Run with Python 3 and kubectl on the selected lab cluster."""
import subprocess as sp, time, urllib.request, concurrent.futures
def kube(*args):
    sp.run(['kubectl','-n','food-ordering',*args],check=True)
def rollout(arg):
    kube('set','env','deployment/backend',arg)
    kube('rollout','status','deployment/backend','--timeout=240s')
def slow(_):
    with urllib.request.urlopen('http://127.0.0.1:19080/test/slow',timeout=8) as r:
        assert r.status == 200
if __name__=='__main__':
    proc=None
    try:
        rollout('DEMO_SLOW=true')
        proc=sp.Popen(['kubectl','-n','food-ordering','port-forward','svc/backend','19080:8080'],stdout=sp.DEVNULL)
        time.sleep(4)
        with concurrent.futures.ThreadPoolExecutor(3) as pool:
            start=time.monotonic()
            while time.monotonic()-start<240:
                list(pool.map(slow,range(3)))
                print('Slow requests completed at',round(time.monotonic()-start),'s',flush=True)
    finally:
        if proc: proc.terminate()
        rollout('DEMO_SLOW-')

