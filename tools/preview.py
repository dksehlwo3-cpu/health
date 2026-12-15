import sys, math
sys.path.insert(0, '/home/claude/tools')
from PIL import Image, ImageDraw, ImageFont
from poses import SPECS, L, joints, lerp_pose, dirv, add, solve

S = 260  # px per unit
W, H = int(1.6 * S), S
font = ImageFont.truetype('/usr/share/fonts/opentype/noto/NotoSansCJK-Bold.ttc', 22)

def px(p):
    return (p[0] * S, p[1] * S)

def front_joints(pose):
    hip = pose['hip']
    shc = (hip[0], hip[1] - L['torso'])
    head = (hip[0], shc[1] - L['head_off'])
    out = dict(hip=hip, shc=shc, head=head, sides=[])
    for sgn in (1, -1):
        sh = (shc[0] + sgn * L['sh_half'], shc[1])
        hp = (hip[0] + sgn * L['hip_half'], hip[1])
        m = (lambda a: a) if sgn == 1 else (lambda a: 180 - a)
        el = add(sh, m(pose['uarm']), L['uarm'])
        hand = add(el, m(pose['farm']), L['farm'])
        kn = add(hp, m(pose['thigh']), L['thigh'])
        an = add(kn, m(pose['shin']), L['shin'])
        toe = add(an, m(pose['foot']), L['foot'])
        out['sides'].append(dict(sh=sh, hip=hp, el=el, hand=hand, kn=kn, an=an, toe=toe))
    return out

def line(d, a, b, w, c):
    d.line([px(a), px(b)], fill=c, width=max(1, int(w * S)))
    r = w * S / 2
    for p in (a, b):
        q = px(p); d.ellipse([q[0] - r, q[1] - r, q[0] + r, q[1] + r], fill=c)

def draw(spec, t, d, ghost=False):
    pose = lerp_pose(spec['start'], spec['end'], t)
    body = (226, 232, 240) if not ghost else (90, 100, 120)
    far = (120, 132, 150)
    machine = (71, 85, 105)
    if not ghost:
        for s in spec['statics']:
            if s[0] == 'line':
                line(d, (s[1], s[2]), (s[3], s[4]), s[5], machine)
            elif s[0] == 'rect':
                d.rounded_rectangle([px((s[1], s[2])), px((s[1] + s[3], s[2] + s[4]))], radius=6, fill=machine)
            elif s[0] == 'circle':
                c = px((s[1], s[2])); r = s[3] * S
                d.ellipse([c[0] - r, c[1] - r, c[0] + r, c[1] + r], outline=machine, width=4)
    if spec['view'] == 'side':
        pose, j = solve(spec, t)
        if not ghost:
            for pr in spec['props']:
                if pr[0] == 'cable':
                    line(d, (pr[1], pr[2]), j['hand'], 0.006, (148, 163, 184))
                if pr[0] == 'lever':
                    line(d, (pr[1], pr[2]), j['hand'], 0.025, (100, 116, 139))
                if pr[0] == 'lever_from_knee':
                    line(d, j['kn'], add(j['kn'], pose['shin'], L['shin'] * 0.85), 0.02, (100, 116, 139))
        if spec['twoLegs']:
            p2 = lerp_pose(spec['start'], spec['end'], 1 - t)
            j2 = joints(dict(pose, thigh=p2['thigh'], shin=p2['shin'], foot=p2['foot']))
            line(d, j2['hip'], j2['kn'], 0.05, far); line(d, j2['kn'], j2['an'], 0.045, far); line(d, j2['an'], j2['toe'], 0.03, far)
        line(d, j['hip'], j['sh'], 0.075, body)
        line(d, j['hip'], j['kn'], 0.055, body); line(d, j['kn'], j['an'], 0.048, body); line(d, j['an'], j['toe'], 0.03, body)
        line(d, j['sh'], j['el'], 0.045, body); line(d, j['el'], j['hand'], 0.04, body)
        c = px(j['head']); r = L['head_r'] * S
        d.ellipse([c[0] - r, c[1] - r, c[0] + r, c[1] + r], fill=body)
        if not ghost:
            for pr in spec['props']:
                if pr[0] in ('handle', 'bar', 'rope'):
                    c = px(j['hand']); r = 0.025 * S
                    d.ellipse([c[0] - r, c[1] - r, c[0] + r, c[1] + r], fill=(245, 158, 11))
                if pr[0] == 'plate':
                    a = pr[1]; half = pr[2] / 2
                    dx, dy = dirv(a)
                    m = j['an']
                    line(d, (m[0] - dx * half, m[1] - dy * half), (m[0] + dx * half, m[1] + dy * half), 0.03, (245, 158, 11))
                if pr[0] == 'pad':
                    seg = {'shin': ('kn', 'an'), 'uarm': ('sh', 'el'), 'thigh': ('hip', 'kn')}.get(pr[1])
                    if seg:
                        a, b = j[seg[0]], j[seg[1]]
                        m = (a[0] + (b[0] - a[0]) * pr[2], a[1] + (b[1] - a[1]) * pr[2])
                    else:
                        m = j['hip']
                    c = px(m); r = 0.035 * S
                    d.ellipse([c[0] - r, c[1] - r, c[0] + r, c[1] + r], fill=(245, 158, 11))
    else:
        fj = front_joints(pose)
        line(d, fj['hip'], fj['shc'], 0.10, body)
        for sd in fj['sides']:
            line(d, sd['sh'], (fj['shc'][0], fj['shc'][1]), 0.05, body)
            line(d, sd['hip'], fj['hip'], 0.05, body)
            line(d, sd['hip'], sd['kn'], 0.055, body); line(d, sd['kn'], sd['an'], 0.048, body); line(d, sd['an'], sd['toe'], 0.03, body)
            line(d, sd['sh'], sd['el'], 0.045, body); line(d, sd['el'], sd['hand'], 0.04, body)
            if not ghost:
                for pr in spec['props']:
                    if pr[0] == 'handle':
                        c = px(sd['hand']); r = 0.025 * S
                        d.ellipse([c[0] - r, c[1] - r, c[0] + r, c[1] + r], fill=(245, 158, 11))
                    if pr[0] == 'pad':
                        seg = {'shin': ('kn', 'an'), 'uarm': ('sh', 'el'), 'thigh': ('hip', 'kn')}[pr[1]]
                        a, b = sd[seg[0]], sd[seg[1]]
                        m = (a[0] + (b[0] - a[0]) * pr[2], a[1] + (b[1] - a[1]) * pr[2])
                        c = px(m); r = 0.035 * S
                        d.ellipse([c[0] - r, c[1] - r, c[0] + r, c[1] + r], fill=(245, 158, 11))
        c = px(fj['head']); r = L['head_r'] * S
        d.ellipse([c[0] - r, c[1] - r, c[0] + r, c[1] + r], fill=body)
    if not ghost:
        for (x, y, lab) in spec['markers']:
            c = px((x, y)); r = 0.045 * S
            d.ellipse([c[0] - r, c[1] - r, c[0] + r, c[1] + r], fill=(56, 189, 248))
            d.text((c[0] - 6, c[1] - 15), lab, fill=(4, 19, 30), font=font)

names = sys.argv[1:] or list(SPECS)
tiles = []
for n in names:
    sp = SPECS[n]
    row = Image.new('RGB', (W * 3, H + 30), (20, 25, 35))
    for i, t in enumerate((0, 0.5, 1)):
        im = Image.new('RGB', (W, H), (28, 35, 49))
        d = ImageDraw.Draw(im)
        if t == 0:
            draw(sp, 1, d, ghost=True)
        draw(sp, t, d)
        row.paste(im, (i * W, 30))
    ImageDraw.Draw(row).text((8, 0), f"{n} ({sp['verb']})", fill=(255, 255, 255), font=font)
    tiles.append(row)
out = Image.new('RGB', (W * 3, sum(t.height for t in tiles)))
y = 0
for t in tiles:
    out.paste(t, (0, y)); y += t.height
out.save('/home/claude/tools/preview.png')
print(out.size)
