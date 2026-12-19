import subprocess, sys, zipfile, re, os

def mangle(s):
    out = []
    for ch in s:
        if ch == '/' or ch == '.':
            out.append('_')
        elif ch == '_':
            out.append('_1')
        elif ch == ';':
            out.append('_2')
        elif ch == '[':
            out.append('_3')
        elif ch.isalnum() and ord(ch) < 128:
            out.append(ch)
        else:
            out.append('_0%04x' % ord(ch))
    return ''.join(out)

def natives(jar, prefix):
    z = zipfile.ZipFile(jar)
    classes = [n[:-6] for n in z.namelist() if n.endswith('.class') and n.startswith(prefix) and 'module-info' not in n]
    res = []
    for i in range(0, len(classes), 200):
        chunk = classes[i:i+200]
        out = subprocess.run(['javap', '-p', '-cp', jar] + [c.replace('/', '.') for c in chunk], capture_output=True, text=True).stdout
        cur = None
        for line in out.splitlines():
            m = re.match(r'.*(class|interface|enum) ([\w.$]+)', line)
            if line and not line.startswith(' ') and m and 'Compiled' not in line:
                cur = m.group(2).replace('.', '/')
                continue
            if ' native ' in line and cur:
                mm = re.search(r'([\w$]+)\(', line)
                if mm:
                    res.append((cur, mm.group(1)))
    return res

def exports(so):
    out = subprocess.run(['nm', '-D', '--defined-only', so], capture_output=True, text=True).stdout
    return set(l.split()[-1].split('@')[0] for l in out.splitlines() if 'Java_' in l)

jar, prefix, so = sys.argv[1], sys.argv[2], sys.argv[3]
ex = exports(so)
nat = natives(jar, prefix)
missing = []
for cls, meth in nat:
    base = 'Java_' + mangle(cls) + '_' + mangle(meth)
    if base in ex or any(e.startswith(base + '__') for e in ex):
        continue
    missing.append(base)
print('natives:', len(nat), 'exports:', len(ex), 'missing:', len(missing))
for m in sorted(set(missing))[:80]:
    print('  ', m)
