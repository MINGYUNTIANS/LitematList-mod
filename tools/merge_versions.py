"""从 备份/ 下的独立版本源码生成 litematlist-all 的统一核心源码树。

- 核心版本（core）为 1.21.10；1.17.1~1.21.11 通过 //#if MC == ... 条件编译合并进 src/main/java
- 生成前会折叠旧版源码中残留的 MC_VERSION 预处理器块（对本版本是死代码）
- 生成后逐版本回放校验，确保与原始源码逐行一致
- 26.x 不经过此脚本（Mojang 映射差异大，使用 versions/ 下的独立覆盖源码）
- 用法：python tools/merge_versions.py（DRY_RUN=1 只校验不写文件）
"""

import os
import sys
import difflib
import shutil

ROOT = r'E:\litematlist\litematlist\备份'
PROJ = os.path.join(ROOT, 'litematlist-all')
OUT = os.environ.get('OUT_DIR') or os.path.join(PROJ, 'src', 'main', 'java')

# (display name, mc number, source dir name in 备份)
VERSIONS = [
    ('1.17.1', 11701, '1.17.1'),
    ('1.19.4', 11904, '1.19.4'),
    ('1.20.1', 12001, '1.20.1'),
    ('1.21.1', 12101, '1.21-1.21.1'),
    ('1.21.4', 12104, '1.21.4'),
    ('1.21.8', 12108, '1.21.8'),
    ('1.21.10', 12110, '1.21.10ver'),
    ('1.21.11', 12111, '1.21.11ver'),
]
ORDER = [v[0] for v in VERSIONS]
CORE = '1.21.10'
NUMS = {v[0]: v[1] for v in VERSIONS}
SRCDIRS = {v[0]: os.path.join(ROOT, v[2], 'src', 'main', 'java') for v in VERSIONS}


def eval_legacy(expr, mc):
    expr = expr.strip()
    if '||' in expr:
        return any(eval_legacy(x, mc) for x in expr.split('||'))
    if '&&' in expr:
        return all(eval_legacy(x, mc) for x in expr.split('&&'))
    import re
    m = re.match(r'MC_VERSION\s*(>=|<=|==|!=|>|<)\s*([0-9_]+)$', expr)
    if not m:
        raise ValueError('unsupported legacy expression: ' + expr)
    op, num = m.group(1), int(m.group(2).replace('_', ''))
    return {
        '>=': mc >= num, '<=': mc <= num, '==': mc == num,
        '!=': mc != num, '>': mc > num, '<': mc < num,
    }[op]


def clean_legacy(lines, mc):
    """折叠旧版源码里残留的 MC_VERSION 预处理器块（这些块对本版本是死代码）"""
    out = []
    stack = []
    active = True
    for line in lines:
        s = line.strip()
        if s.startswith('//#if '):
            cond = eval_legacy(s[6:], mc)
            stack.append([active, cond])
            active = active and cond
            continue
        if s.startswith('//#elseif '):
            parent, taken = stack[-1]
            cond = eval_legacy(s[10:], mc)
            active = parent and (not taken) and cond
            stack[-1][1] = taken or cond
            continue
        if s == '//#else':
            parent, taken = stack[-1]
            active = parent and (not taken)
            stack[-1][1] = True
            continue
        if s == '//#endif':
            parent, _ = stack.pop()
            active = parent
            continue
        if not active:
            continue
        if s.startswith('//$$'):
            idx = line.index('//$$')
            line = line[:idx] + line[idx + 4:]
            if line.startswith(' '):
                line = line[1:]
        out.append(line)
    return out


def find_block_start(line):
    """返回行内第一个不在字符串/行注释中的 '/*' 下标，找不到返回 -1"""
    i = 0
    n = len(line)
    in_str = None
    while i < n - 1:
        ch = line[i]
        if in_str:
            if ch == '\\':
                i += 2
                continue
            if ch == in_str:
                in_str = None
        else:
            if ch in ('"', "'"):
                in_str = ch
            elif ch == '/' and line[i + 1] == '/':
                return -1
            elif ch == '/' and line[i + 1] == '*':
                return i
        i += 1
    return -1


def tokenize(lines):
    """把块注释整体当作一个 token，避免在注释内部插入条件编译指令"""
    tokens = []
    i = 0
    n = len(lines)
    while i < n:
        line = lines[i]
        start = find_block_start(line)
        if start < 0:
            tokens.append((line,))
            i += 1
            continue
        rest = line[start + 2:]
        if '*/' in rest:
            tokens.append((line,))
            i += 1
            continue
        block = [line]
        i += 1
        while i < n:
            block.append(lines[i])
            if '*/' in lines[i]:
                i += 1
                break
            i += 1
        tokens.append(tuple(block))
    return tokens


def read_tokens(path, mc):
    with open(path, 'r', encoding='utf-8', newline='') as f:
        text = f.read()
    text = text.replace('\r\n', '\n').replace('\r', '\n')
    return tokenize(clean_legacy(text.split('\n'), mc))


def collect_files():
    rels = set()
    for v in ORDER:
        base = SRCDIRS[v]
        for dirpath, _, files in os.walk(base):
            for fn in files:
                if fn.endswith('.java'):
                    p = os.path.join(dirpath, fn)
                    rels.add(os.path.relpath(p, base).replace('\\', '/'))
    return sorted(rels)


def cond_expr(names):
    nums = sorted(NUMS[n] for n in names)
    return ' || '.join('MC == %d' % n for n in nums)


def progressive_merge(token_texts, present):
    order = [v for v in ORDER if v in present]
    rows = [{order[0]: tok} for tok in token_texts[order[0]]]
    for k in range(1, len(order)):
        prev, cur = order[k - 1], order[k]
        prev_tokens = token_texts[prev]
        cur_tokens = token_texts[cur]
        sm = difflib.SequenceMatcher(None, prev_tokens, cur_tokens, autojunk=False)
        cmap = {}
        inserts = {}
        for tag, i1, i2, j1, j2 in sm.get_opcodes():
            if tag == 'equal':
                for t in range(i2 - i1):
                    cmap[i1 + t] = j1 + t
            elif tag == 'insert':
                inserts.setdefault(i1, []).extend(range(j1, j2))
            elif tag == 'replace':
                if (i2 - i1) == (j2 - j1):
                    for t in range(i2 - i1):
                        cmap[i1 + t] = j1 + t
                else:
                    inserts.setdefault(i1, []).extend(range(j1, j2))
        new_rows = []
        pi = 0
        for row in rows:
            if prev in row:
                if pi in inserts:
                    for j in inserts[pi]:
                        new_rows.append({cur: cur_tokens[j]})
                if pi in cmap:
                    row = dict(row)
                    row[cur] = cur_tokens[cmap[pi]]
                new_rows.append(row)
                pi += 1
            else:
                new_rows.append(row)
        if pi in inserts:
            for j in inserts[pi]:
                new_rows.append({cur: cur_tokens[j]})
        rows = new_rows
    return rows


def emit_rows(rows, present):
    order = [v for v in ORDER if v in present]
    force_comment = CORE not in present
    out = []
    i = 0
    n = len(rows)
    while i < n:
        vals = {v: rows[i].get(v) for v in order}
        key = tuple(vals[v] for v in order)
        j = i + 1
        while j < n and tuple(rows[j].get(v) for v in order) == key:
            j += 1
        count = j - i
        present_vals = {v: vals[v] for v in order if vals[v] is not None}
        uniq = set(present_vals.values())
        if len(uniq) == 1 and len(present_vals) == len(order):
            tok = next(iter(uniq))
            for _ in range(count):
                out.extend(('//$$' + l) if force_comment else l for l in tok)
        else:
            groups = {}
            for v, val in present_vals.items():
                groups.setdefault(val, []).append(v)
            ordered = []
            base_val = present_vals.get(CORE)
            if base_val is not None:
                ordered.append((base_val, groups[base_val], True))
            for val, vs in groups.items():
                if val != base_val:
                    ordered.append((val, vs, False))
            first = True
            for val, vs, is_base in ordered:
                out.append(('//#if ' if first else '//#elseif ') + cond_expr(vs))
                first = False
                commented = (not is_base) or force_comment
                for _ in range(count):
                    out.extend(('//$$' + l) if commented else l for l in val)
            out.append('//#endif')
        i = j
    return out


def eval_cond(expr, mc):
    if '||' in expr:
        return any(eval_cond(x.strip(), mc) for x in expr.split('||'))
    if '&&' in expr:
        return all(eval_cond(x.strip(), mc) for x in expr.split('&&'))
    e = expr.strip()
    assert e.startswith('MC == '), e
    return mc == int(e[6:])


def expand(lines, mc):
    out = []
    stack = []
    active = True
    for line in lines:
        s = line.strip()
        if s.startswith('//#if '):
            cond = eval_cond(s[6:], mc)
            stack.append([active, cond])
            active = active and cond
        elif s.startswith('//#elseif '):
            parent, taken = stack[-1]
            cond = eval_cond(s[10:], mc)
            active = parent and (not taken) and cond
            stack[-1][1] = taken or cond
        elif s == '//#else':
            parent, taken = stack[-1]
            active = parent and (not taken)
            stack[-1][1] = True
        elif s == '//#endif':
            parent, _ = stack.pop()
            active = parent
        else:
            if active:
                out.append(line[4:] if line.startswith('//$$') else line)
    return out


def main():
    rels = collect_files()
    print('files:', len(rels))
    merged = {}
    failures = []
    for rel in rels:
        texts = {}
        for v in ORDER:
            p = os.path.join(SRCDIRS[v], rel)
            if os.path.exists(p):
                texts[v] = read_tokens(p, NUMS[v])
        present = [v for v in ORDER if v in texts]
        out = []
        if len(present) != len(ORDER):
            out.append('//#if ' + cond_expr(present))
        rows = progressive_merge(texts, present)
        out.extend(emit_rows(rows, present))
        if len(present) != len(ORDER):
            out.append('//#endif')
        for v in present:
            original = [l for tok in texts[v] for l in tok]
            got = expand(out, NUMS[v])
            if got != original:
                failures.append((rel, v, len(got), len(original)))
        merged[rel] = out
    print('reconstruction failures:', len(failures))
    for f in failures[:20]:
        print('  FAIL', f)
    if failures:
        sys.exit(2)
    if os.environ.get('DRY_RUN') == '1':
        print('dry run only')
        return
    if os.path.exists(OUT):
        shutil.rmtree(OUT)
    for rel, lines in merged.items():
        p = os.path.join(OUT, rel.replace('/', os.sep))
        os.makedirs(os.path.dirname(p), exist_ok=True)
        with open(p, 'w', encoding='utf-8', newline='') as f:
            f.write('\n'.join(lines))
    print('written:', len(merged))


if __name__ == '__main__':
    main()
