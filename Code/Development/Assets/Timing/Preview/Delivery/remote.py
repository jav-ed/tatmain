"""Stage private evaluation files separately from approved app objects; activation requires a clean exact runtime commit."""
import fcntl
import json
import os
from pathlib import Path
import platform
import re
import subprocess
import sys

from preview_bundle import verify

ROOT = Path('/srv/hosting/tatmain/preview/store/reviews/maidah')
RUNTIME = Path('/home/javed/Desk/Code/01_Infrastruc/10_Web_Runtime')
MARKER = {'format':'private-review-store/v1','purpose':'owner-evaluation; unapproved timing drafts'}


def run(*args):
    return subprocess.check_output(args, text=True, timeout=30).strip()


def main():
    value=json.loads(sys.argv[1]); ident=value['revision']; action=value['action']
    if platform.node()!='mail.zetunweb.com' or not re.fullmatch('[a-f0-9]{64}',ident):
        raise ValueError('Preview stage reached the wrong host or revision')
    for folder in reversed((ROOT,*ROOT.parents)):
        if folder.is_symlink() or folder.exists() and not folder.is_dir():
            raise ValueError('Private preview root traverses an unexpected file/link: '+str(folder))
    ROOT.parent.mkdir(mode=0o700,exist_ok=True)
    ROOT.mkdir(mode=0o700,exist_ok=True)
    marker=ROOT/'.owner.json'
    if not marker.exists():
        if list(ROOT.iterdir()): raise ValueError('Refusing to adopt a nonempty unmanaged preview directory')
        marker.write_text(json.dumps(MARKER));marker.chmod(0o600)
    if marker.is_symlink() or json.loads(marker.read_text())!=MARKER:
        raise ValueError('Private preview ownership marker differs')
    with (ROOT/'.lock').open('a') as lock:
        fcntl.flock(lock,fcntl.LOCK_EX|fcntl.LOCK_NB)
        for name in ('incoming','revisions'):
            child=ROOT/name
            if child.is_symlink():raise ValueError('Managed preview child is a link: '+name)
            child.mkdir(mode=0o700,exist_ok=True)
        incoming=ROOT/'incoming'/ident;final=ROOT/'revisions'/ident
        if incoming.is_symlink() or final.is_symlink():raise ValueError('Preview revision directories must be regular directories')
        if action=='reserve':
            if final.exists():verify(final)
            else:incoming.mkdir(mode=0o700,exist_ok=True)
            print(json.dumps({'already_staged':final.exists(),'incoming':str(incoming)}));return
        if action=='finalize':
            selected=final if final.exists() else incoming
            partial=selected/'.rsync-partial'
            if partial.exists():
                if partial.is_symlink() or any(partial.iterdir()):raise ValueError('A partial transfer remains; resume before finalizing')
                partial.rmdir()
            verify(selected)
            # Re-staging an active revision must not change ACL masks and revoke Caddy's existing read access.
            if selected==incoming:
                for path in selected.iterdir():path.chmod(0o400)
                incoming.rename(final)
            print(json.dumps({'staged':str(final),'revision':ident,'activation_changed':False}));return
        if action!='activate':raise ValueError('Unknown private preview operation')
        commit=value['runtime_commit']
        if not re.fullmatch('[a-f0-9]{40}',commit):raise ValueError('Activation needs a full exact runtime commit')
        if run('git','-C',str(RUNTIME),'status','--porcelain','--untracked-files=normal'):
            raise ValueError('Runtime checkout has local work; private preview activation is blocked until it is resolved')
        if run('git','-C',str(RUNTIME),'rev-parse','HEAD')!=commit:
            raise ValueError('Runtime checkout differs from the exact reviewed route commit')
        route=(RUNTIME/'Web_Layer/10_Infrastructure/10_Public_Facing/tatmain.caddy').read_text()
        if 'basic_auth @private_review' not in route or str(ROOT/'current') not in route:
            raise ValueError('Reviewed runtime does not contain the separately authenticated private preview route')
        verify(final)
        # Grant only traversal to the private subtree and reading of this verified revision. Incoming/journals stay private.
        for path in (ROOT.parent,ROOT,ROOT/'revisions'):run('setfacl','-m','u:caddy:--x',str(path))
        # file_server needs to open the selected directory to resolve index.html; URL listing remains disabled.
        run('setfacl','-m','u:caddy:r-x',str(final))
        for path in final.iterdir():run('setfacl','-m','u:caddy:r--',str(path))
        current=ROOT/'current'
        if current.exists() and not current.is_symlink():raise ValueError('Current preview pointer is not a managed link')
        if current.is_symlink() and not re.fullmatch('revisions/[a-f0-9]{64}',os.readlink(current)):
            raise ValueError('Current preview link points outside its managed revision namespace')
        temporary=ROOT/('.current-'+ident)
        if temporary.exists() or temporary.is_symlink():raise ValueError('A previous activation pointer remains; inspect it before resuming')
        os.symlink('revisions/'+ident,temporary);os.replace(temporary,current)
        print(json.dumps({'activated':ident,'runtime_commit':commit,'public_app_publication':False,'caddy_reloaded':False}))


if __name__=='__main__':main()
