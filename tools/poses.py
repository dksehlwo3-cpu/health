# Machine guide pose specs. Units: box height = 1.0, width = 1.6. y grows downward.
# Angles in degrees: 0 = right, 90 = down, -90 = up, 180 = left.
import math

L = dict(torso=0.30, uarm=0.17, farm=0.15, thigh=0.22, shin=0.21, foot=0.07, head_off=0.09, head_r=0.055,
         sh_half=0.11, hip_half=0.06)

def P(**kw):
    return kw

FLOOR = 0.95
SPECS = {}

def spec(name, **kw):
    kw.setdefault('view', 'side')
    kw.setdefault('statics', [])
    kw.setdefault('props', [])
    kw.setdefault('markers', [])
    kw.setdefault('twoLegs', False)
    kw.setdefault('cycle', False)
    end = dict(kw['start']); end.update(kw.get('end', {}))
    kw['end'] = end
    SPECS[name] = kw

floor = ('line', 0.05, FLOOR, 1.55, FLOOR, 0.012)

# ---------- CHEST PRESS (seated, facing right) ----------
spec('CHEST_PRESS', verb='밀기', ikArms=True,
     start=P(hip=(0.62, 0.64), torso=-100, uarm=125, farm=-15, thigh=0, shin=90, foot=0),
     end=P(uarm=-3, farm=-3),
     statics=[floor, ('rect', 0.50, 0.66, 0.24, 0.035), ('line', 0.62, 0.70, 0.62, FLOOR, 0.02),
              ('line', 0.55, 0.65, 0.48, 0.24, 0.035), ('line', 1.25, FLOOR, 1.25, 0.15, 0.03)],
     props=[('lever', 1.25, 0.18), ('handle',)],
     markers=[(0.43, 0.68, '1'), (0.66, 0.24, '2')])

# ---------- INCLINE PRESS ----------
spec('INCLINE_PRESS', verb='밀기', ikArms=True,
     start=P(hip=(0.60, 0.66), torso=-120, uarm=100, farm=-45, thigh=-5, shin=90, foot=0),
     end=P(uarm=-35, farm=-35),
     statics=[floor, ('rect', 0.48, 0.68, 0.24, 0.035), ('line', 0.60, 0.72, 0.60, FLOOR, 0.02),
              ('line', 0.54, 0.67, 0.38, 0.30, 0.035), ('line', 1.15, FLOOR, 1.15, 0.05, 0.03)],
     props=[('lever', 1.15, 0.08), ('handle',)],
     markers=[(0.41, 0.70, '1'), (0.57, 0.25, '2')])

# ---------- PEC DECK (front view, arms open -> close) ----------
spec('PEC_DECK', view='front', verb='모으기',
     start=P(hip=(0.80, 0.62), torso=-90, uarm=5, farm=-80, thigh=95, shin=90, foot=90),
     end=P(uarm=106, farm=-86),
     statics=[floor, ('rect', 0.66, 0.63, 0.28, 0.035), ('line', 0.80, 0.67, 0.80, FLOOR, 0.02),
              ('rect', 0.70, 0.20, 0.20, 0.42)],
     props=[('pad', 'uarm', 0.85), ('handle',)],
     markers=[(0.56, 0.66, '1'), (1.12, 0.33, '2')])

# ---------- LAT PULLDOWN (side) ----------
spec('LAT_PULLDOWN', verb='당기기', ikArms=True,
     start=P(hip=(0.70, 0.66), torso=-100, uarm=-100, farm=-76, thigh=0, shin=90, foot=0),
     end=P(torso=-105, uarm=120, farm=-75),
     statics=[floor, ('rect', 0.58, 0.68, 0.24, 0.035), ('line', 0.70, 0.72, 0.70, FLOOR, 0.02),
              ('rect', 0.86, 0.56, 0.08, 0.06), ('line', 1.15, FLOOR, 1.15, 0.03, 0.03),
              ('line', 1.15, 0.03, 0.64, 0.03, 0.03), ('circle', 0.64, 0.035, 0.022)],
     props=[('cable', 0.64, 0.05), ('bar',)],
     markers=[(0.90, 0.52, '1'), (0.53, 0.68, '2')])

# ---------- SEATED ROW ----------
spec('SEATED_ROW', verb='당기기', ikArms=True,
     start=P(hip=(0.55, 0.70), torso=-85, uarm=20, farm=5, thigh=-10, shin=20, foot=-70),
     end=P(torso=-92, uarm=125, farm=-5),
     statics=[floor, ('rect', 0.40, 0.72, 0.30, 0.035), ('line', 0.55, 0.76, 0.55, FLOOR, 0.02),
              ('line', 0.98, 0.62, 0.98, 0.95, 0.03), ('line', 1.20, 0.30, 1.20, FLOOR, 0.03),
              ('circle', 1.20, 0.40, 0.022)],
     props=[('cable', 1.20, 0.40), ('handle',)],
     markers=[(0.98, 0.58, '1'), (0.52, 0.30, '2')])

# ---------- SHOULDER PRESS ----------
spec('SHOULDER_PRESS', verb='밀기', ikArms=True,
     start=P(hip=(0.70, 0.64), torso=-95, uarm=165, farm=-85, thigh=0, shin=90, foot=0),
     end=P(uarm=-80, farm=-85),
     statics=[floor, ('rect', 0.58, 0.66, 0.24, 0.035), ('line', 0.70, 0.70, 0.70, FLOOR, 0.02),
              ('line', 0.62, 0.65, 0.60, 0.18, 0.035), ('line', 1.15, FLOOR, 1.15, 0.03, 0.03)],
     props=[('lever', 1.15, 0.06), ('handle',)],
     markers=[(0.50, 0.68, '1'), (0.80, 0.22, '2')])

# ---------- LATERAL RAISE (front view) ----------
spec('LATERAL_RAISE', view='front', verb='들어올리기',
     start=P(hip=(0.80, 0.64), torso=-90, uarm=80, farm=85, thigh=95, shin=90, foot=90),
     end=P(uarm=5, farm=10),
     statics=[floor, ('rect', 0.66, 0.65, 0.28, 0.035), ('line', 0.80, 0.69, 0.80, FLOOR, 0.02),
              ('rect', 0.73, 0.22, 0.14, 0.42)],
     props=[('pad', 'uarm', 0.9)],
     markers=[(0.56, 0.68, '1'), (1.12, 0.40, '2')])

# ---------- FACE PULL (side, standing, cable at face height) ----------
spec('FACE_PULL', verb='당기기', ikArms=True,
     start=P(hip=(0.60, 0.53), torso=-95, uarm=-10, farm=-5, thigh=95, shin=85, foot=0),
     end=P(uarm=170, farm=-70),
     statics=[floor, ('line', 1.30, 0.05, 1.30, FLOOR, 0.03), ('circle', 1.30, 0.20, 0.022)],
     props=[('cable', 1.30, 0.20), ('rope',)],
     markers=[(1.40, 0.20, '1'), (0.46, 0.92, '2')])

# ---------- LEG PRESS (45deg sled, side) ----------
spec('LEG_PRESS', verb='밀기', ikLegs=True,
     start=P(hip=(0.55, 0.74), torso=-150, uarm=80, farm=30, thigh=-75, shin=15, foot=-60),
     end=P(thigh=-32, shin=-30, foot=-120),
     statics=[floor, ('line', 0.56, 0.76, 0.27, 0.59, 0.04), ('line', 0.47, 0.78, 0.66, 0.78, 0.04),
              ('line', 0.56, 0.80, 0.56, FLOOR, 0.025), ('line', 0.80, 0.68, 1.10, 0.50, 0.025),
              ('line', 1.10, 0.50, 1.10, FLOOR, 0.025)],
     props=[('plate', 59, 0.22)],
     markers=[(0.30, 0.50, '1'), (1.02, 0.40, '2')])

# ---------- LEG EXTENSION ----------
spec('LEG_EXTENSION', verb='펴기',
     start=P(hip=(0.62, 0.62), torso=-100, uarm=100, farm=20, thigh=0, shin=100, foot=10),
     end=P(shin=5, foot=-80),
     statics=[floor, ('rect', 0.52, 0.64, 0.30, 0.035), ('line', 0.62, 0.68, 0.62, FLOOR, 0.02),
              ('line', 0.55, 0.63, 0.50, 0.25, 0.035), ('circle', 0.84, 0.64, 0.02)],
     props=[('pad', 'shin', 0.85), ('lever_from_knee',)],
     markers=[(0.84, 0.55, '1'), (1.12, 0.78, '2')])

# ---------- LEG CURL (seated) ----------
spec('LEG_CURL', verb='구부리기',
     start=P(hip=(0.62, 0.62), torso=-100, uarm=100, farm=20, thigh=0, shin=5, foot=-80),
     end=P(shin=110, foot=20),
     statics=[floor, ('rect', 0.52, 0.64, 0.30, 0.035), ('line', 0.62, 0.68, 0.62, FLOOR, 0.02),
              ('line', 0.55, 0.63, 0.50, 0.25, 0.035), ('rect', 0.74, 0.55, 0.12, 0.03)],
     props=[('pad', 'shin', 0.88), ('lever_from_knee',)],
     markers=[(0.80, 0.50, '1'), (1.12, 0.56, '2')])

# ---------- HIP ABDUCTION (front, legs open) ----------
spec('HIP_ABDUCTION', view='front', verb='벌리기',
     start=P(hip=(0.80, 0.50), torso=-90, uarm=75, farm=100, thigh=88, shin=90, foot=90),
     end=P(thigh=58, shin=62, foot=62),
     statics=[floor, ('rect', 0.72, 0.12, 0.16, 0.38), ('rect', 0.62, 0.48, 0.36, 0.03)],
     props=[('pad', 'thigh', 0.85)],
     markers=[(0.56, 0.50, '1'), (1.10, 0.72, '2')])

# ---------- BICEP CURL (preacher machine, side) ----------
spec('BICEP_CURL', verb='구부리기',
     start=P(hip=(0.55, 0.66), torso=-80, uarm=40, farm=20, thigh=0, shin=90, foot=0),
     end=P(farm=-110),
     statics=[floor, ('rect', 0.44, 0.68, 0.24, 0.035), ('line', 0.55, 0.72, 0.55, FLOOR, 0.02),
              ('line', 0.68, 0.38, 0.86, 0.52, 0.035), ('line', 0.80, 0.50, 0.80, FLOOR, 0.03)],
     props=[('handle',)],
     markers=[(0.38, 0.70, '1'), (0.92, 0.42, '2')])

# ---------- TRICEP PUSHDOWN (standing, side) ----------
spec('TRICEP_PUSHDOWN', verb='펴기',
     start=P(hip=(0.62, 0.53), torso=-95, uarm=95, farm=-30, thigh=90, shin=90, foot=0),
     end=P(farm=85),
     statics=[floor, ('line', 1.05, 0.03, 1.05, FLOOR, 0.03), ('line', 1.05, 0.04, 0.80, 0.04, 0.025),
              ('circle', 0.80, 0.05, 0.02)],
     props=[('cable', 0.80, 0.06), ('bar',)],
     markers=[(0.88, 0.00 + 0.10, '1'), (0.45, 0.48, '2')])

# ---------- CRUNCH MACHINE ----------
spec('CRUNCH_MACHINE', verb='말아내리기',
     start=P(hip=(0.62, 0.64), torso=-95, uarm=-60, farm=10, thigh=0, shin=90, foot=0),
     end=P(torso=-45, uarm=-5, farm=60),
     statics=[floor, ('rect', 0.50, 0.66, 0.26, 0.035), ('line', 0.62, 0.70, 0.62, FLOOR, 0.02),
              ('line', 0.52, 0.65, 0.48, 0.30, 0.035), ('line', 1.15, FLOOR, 1.15, 0.10, 0.03)],
     props=[('handle',)],
     markers=[(0.42, 0.68, '1'), (0.82, 0.24, '2')])

# ---------- PLANK ----------
spec('PLANK', verb='버티기',
     start=P(hip=(0.78, 0.76), torso=178, uarm=90, farm=180, thigh=12, shin=12, foot=90),
     end=P(hip=(0.78, 0.75)),
     statics=[floor, ('rect', 0.30, FLOOR - 0.01, 1.1, 0.012)],
     markers=[(0.80, 0.62, '1'), (0.40, 0.70, '2')])

# ---------- INCLINE WALK ----------
spec('INCLINE_WALK', verb='걷기', twoLegs=True, cycle=True,
     start=P(hip=(0.78, 0.47), torso=-88, uarm=110, farm=60, thigh=115, shin=95, foot=-5),
     end=P(uarm=70, farm=40, thigh=65, shin=110, foot=-20),
     statics=[('line', 0.35, 0.92, 1.35, 0.84, 0.035), ('line', 1.25, 0.84, 1.15, 0.30, 0.03),
              ('line', 1.15, 0.30, 0.98, 0.33, 0.03), ('line', 0.40, 0.92, 0.40, FLOOR + 0.02, 0.02)],
     markers=[(1.40, 0.80, '1'), (1.25, 0.25, '2')])

# ---------- BIKE ----------
spec('BIKE', verb='페달링', twoLegs=True, cycle=True,
     start=P(hip=(0.58, 0.50), torso=-60, uarm=20, farm=10, thigh=-10, shin=110, foot=10),
     end=P(thigh=40, shin=75, foot=0),
     statics=[floor, ('rect', 0.48, 0.52, 0.18, 0.03), ('line', 0.58, 0.55, 0.62, FLOOR, 0.025),
              ('circle', 0.86, 0.80, 0.05), ('line', 0.86, 0.80, 1.05, 0.30, 0.025),
              ('line', 0.62, FLOOR, 1.10, FLOOR, 0.03)],
     markers=[(0.42, 0.52, '1'), (1.12, 0.26, '2')])

# ---------- CALF RAISE (standing machine) ----------
spec('CALF_RAISE', verb='발뒤꿈치 들기',
     start=P(hip=(0.75, 0.50), torso=-90, uarm=80, farm=-80, thigh=90, shin=90, foot=10),
     end=P(hip=(0.75, 0.45), foot=-35),
     statics=[floor, ('rect', 0.70, 0.905, 0.14, 0.04), ('line', 1.05, 0.0, 1.05, FLOOR, 0.03),
              ('rect', 0.66, 0.16, 0.20, 0.03)],
     props=[],
     markers=[(0.60, 0.92, '1'), (0.95, 0.12, '2')])

# ---------- HIP THRUST ----------
spec('HIP_THRUST', verb='밀어올리기', ikLegs=True,
     start=P(hip=(0.70, 0.84), torso=-160, uarm=170, farm=150, thigh=-40, shin=82, foot=0),
     end=P(hip=(0.70, 0.70), torso=-175, thigh=5, shin=95, foot=0),
     statics=[floor, ('rect', 0.30, 0.66, 0.16, 0.29)],
     props=[('pad', 'hipbar', 0)],
     markers=[(0.30, 0.60, '1'), (1.10, 0.88, '2')])

# ---------- BACK EXTENSION (45deg) ----------
spec('BACK_EXTENSION', verb='펴기',
     start=P(hip=(0.75, 0.50), torso=120, uarm=120, farm=-160, thigh=40, shin=40, foot=-50),
     end=P(torso=-140, uarm=-140, farm=60),
     statics=[floor, ('line', 0.82, 0.52, 1.02, 0.70, 0.04), ('line', 1.10, 0.92, 1.30, 0.92, 0.03),
              ('line', 1.00, 0.70, 1.20, FLOOR, 0.025), ('circle', 1.14, 0.85, 0.02)],
     markers=[(1.05, 0.60, '1'), (1.30, 0.86, '2')])

# ---------- DEAD BUG (supine) ----------
spec('DEAD_BUG', verb='뻗기',
     start=P(hip=(0.85, 0.85), torso=180, uarm=-90, farm=-90, thigh=-90, shin=0, foot=-90),
     end=P(uarm=-160, farm=-165, thigh=-15, shin=-5, foot=-80),
     statics=[floor, ('rect', 0.30, FLOOR - 0.012, 1.0, 0.012)],
     markers=[(0.60, 0.75, '1'), (1.20, 0.60, '2')])

# ---------- OVERHEAD TRICEP (cable behind, facing away) ----------
spec('OVERHEAD_TRICEP', verb='펴기',
     start=P(hip=(0.70, 0.56), torso=-80, uarm=-55, farm=150, thigh=100, shin=80, foot=0),
     end=P(farm=-45),
     statics=[floor, ('line', 0.25, 0.05, 0.25, FLOOR, 0.03), ('circle', 0.25, 0.58, 0.02)],
     props=[('cable', 0.25, 0.58), ('rope',)],
     markers=[(0.15, 0.58, '1'), (0.88, 0.10, '2')])

# Reverse fly (rear delt) front-ish view: arms close -> open
spec('REVERSE_FLY', view='front', verb='벌리기',
     start=P(hip=(0.80, 0.62), torso=-90, uarm=70, farm=80, thigh=95, shin=90, foot=90),
     end=P(uarm=-3, farm=0),
     statics=[floor, ('rect', 0.66, 0.63, 0.28, 0.035), ('line', 0.80, 0.67, 0.80, FLOOR, 0.02),
              ('rect', 0.72, 0.20, 0.16, 0.42)],
     props=[('handle',)],
     markers=[(0.56, 0.66, '1'), (1.12, 0.30, '2')])


def dirv(a):
    r = math.radians(a)
    return math.cos(r), math.sin(r)

def add(p, a, l):
    dx, dy = dirv(a)
    return (p[0] + dx * l, p[1] + dy * l)

def joints(pose):
    hip = pose['hip']
    sh = add(hip, pose['torso'], L['torso'])
    head = add(sh, pose['torso'], L['head_off'])
    el = add(sh, pose['uarm'], L['uarm'])
    hand = add(el, pose['farm'], L['farm'])
    kn = add(hip, pose['thigh'], L['thigh'])
    an = add(kn, pose['shin'], L['shin'])
    toe = add(an, pose['foot'], L['foot'])
    return dict(hip=hip, sh=sh, head=head, el=el, hand=hand, kn=kn, an=an, toe=toe)

def ik2(root, target, l1, l2, bend):
    dx, dy = target[0]-root[0], target[1]-root[1]
    d = math.hypot(dx, dy)
    d = max(1e-6, min(d, l1+l2-1e-4))
    base = math.atan2(dy, dx)
    cosA = (l1*l1 + d*d - l2*l2) / (2*l1*d)
    cosA = max(-1, min(1, cosA))
    a1 = base + bend*math.acos(cosA)
    mid = (root[0]+math.cos(a1)*l1, root[1]+math.sin(a1)*l1)
    return mid

def bend_sign(root, mid, tip):
    cx = (mid[0]-root[0])*(tip[1]-root[1]) - (mid[1]-root[1])*(tip[0]-root[0])
    return -1 if cx > 0 else 1

def lerp_pose(a, b, t):
    out = {}
    for k in a:
        if k == 'hip':
            out[k] = (a[k][0] + (b[k][0] - a[k][0]) * t, a[k][1] + (b[k][1] - a[k][1]) * t)
        else:
            d = ((b[k] - a[k] + 180) % 360) - 180
            out[k] = a[k] + d * t
    return out


def lerp_pt(a, b, t):
    return (a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t)

def solve(spec, t):
    pose = lerp_pose(spec['start'], spec['end'], t)
    j = joints(pose)
    js, je = joints(spec['start']), joints(spec['end'])
    if spec.get('ikArms'):
        hand = lerp_pt(js['hand'], je['hand'], t)
        b = bend_sign(js['sh'], js['el'], js['hand'])
        j['el'] = ik2(j['sh'], hand, L['uarm'], L['farm'], b)
        dx, dy = hand[0]-j['el'][0], hand[1]-j['el'][1]
        d = math.hypot(dx, dy) or 1
        j['hand'] = (j['el'][0]+dx/d*L['farm'], j['el'][1]+dy/d*L['farm'])
    if spec.get('ikLegs'):
        an = lerp_pt(js['an'], je['an'], t)
        b = bend_sign(js['hip'], js['kn'], js['an'])
        j['kn'] = ik2(j['hip'], an, L['thigh'], L['shin'], b)
        dx, dy = an[0]-j['kn'][0], an[1]-j['kn'][1]
        d = math.hypot(dx, dy) or 1
        j['an'] = (j['kn'][0]+dx/d*L['shin'], j['kn'][1]+dy/d*L['shin'])
        j['toe'] = add(j['an'], pose['foot'], L['foot'])
    return pose, j
