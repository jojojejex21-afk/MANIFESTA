import re,glob,os,sys
files=sorted(glob.glob('app/src/**/*.kt',recursive=True))
def strip(code):
    code=re.sub(r'/\*.*?\*/','',code,flags=re.S)
    code=re.sub(r'//[^\n]*','',code)
    code=re.sub(r'"""(.*?)"""','""',code,flags=re.S)
    code=re.sub(r'"(?:\\.|[^"\\])*"','""',code)
    return code
# top-level + nested declared names per package and project-wide
decl_by_pkg={}; decl_all=set()
pat=re.compile(r'\b(?:class|object|interface|enum class|typealias|data class|sealed class|annotation class)\s+([A-Z]\w*)')
for f in files:
    s=open(f).read()
    pkg=re.search(r'^package\s+([\w.]+)',s,re.M).group(1)
    names=set(pat.findall(s))
    names|=set(re.findall(r'\bfun\s+(?:[\w.<>?,\s]+\.)?([A-Z]\w*)\s*\(',s))   # composables / factories
    names|=set(re.findall(r'\b(?:val|var)\s+([A-Z]\w*)\b',s))
    decl_by_pkg.setdefault(pkg,set()).update(names); decl_all|=names
builtins=set('''String Int Long Float Double Boolean Char Byte Short Unit Nothing Any List Set Map MutableList MutableMap MutableSet
Pair Triple Array Result Exception IllegalArgumentException IllegalStateException Throwable Comparable Iterable Sequence Collection
Number Regex Math Override Deprecated JvmInline Suppress OptIn Composable Suppress Locale Enum Companion Charsets Class
Regex ByteArray IntArray Math Process StringBuilder Thread System Runnable Character CharSequence Void Object Error
RuntimeException CharArray ArrayList HashMap HashSet LinkedHashMap LinkedHashSet SecurityException NumberFormatException IndexOutOfBoundsException UnsupportedOperationException NoSuchElementException ArithmeticException Iterator Lazy'''.split())
issues=[]
for f in files:
    raw=open(f).read(); code=strip(raw)
    imports=re.findall(r'^import\s+([\w.]+)(?:\s+as\s+(\w+))?',raw,re.M)
    imported=set(); wild=[]
    for path,alias in imports:
        imported.add(alias or path.split('.')[-1])
    wild=[p for p,a in imports if p.endswith('*')]
    pkg=re.search(r'^package\s+([\w.]+)',raw,re.M).group(1)
    body='\n'.join(l for l in code.split('\n') if not l.startswith('import ') and not l.startswith('package '))
    local=set(pat.findall(body))|set(re.findall(r'\bfun\s+(?:[\w.<>?,\s]+\.)?([A-Z]\w*)\s*\(',body))
    # identifiers not preceded by '.' and starting uppercase, with at least one lowercase letter (skip CONSTANTS)
    for m in re.finditer(r'(?<![.\w@])([A-Z][A-Za-z0-9_]*[a-z][A-Za-z0-9_]*)\b',body):
        n=m.group(1)
        if n in imported or n in local or n in builtins or n in decl_by_pkg.get(pkg,set()): continue
        if n=='R': continue
        issues.append((f,n, 'declared elsewhere in project (needs import)' if n in decl_all else 'UNKNOWN'))
seen=set(); out=[]
for f,n,k in issues:
    if (f,n) in seen: continue
    seen.add((f,n)); out.append(f"{f.replace('app/src/','')}: {n}  [{k}]")
# Icon import check
for f in files:
    raw=open(f).read(); code=strip(raw)
    for sety,name in re.findall(r'Icons\.(Outlined|Filled|AutoMirrored\.Outlined|AutoMirrored\.Filled)\.(\w+)',raw):
        pkg='androidx.compose.material.icons.'+sety.lower().replace('automirrored.outlined','automirrored.outlined').replace('automirrored.filled','automirrored.filled')+'.'+name
        if f'import {pkg}\n' not in raw and 'icons.outlined.*' not in raw:
            out.append(f"{f.replace('app/src/','')}: missing icon import {pkg}")
print("\n".join(out) if out else "AUDIT CLEAN")
print("files audited:",len(files))
