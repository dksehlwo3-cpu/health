import sys
sys.path.insert(0,'/home/claude/tools')
from poses import SPECS
def f(x): return f"{float(x):.4f}f"
def pose(p):
    return f"GPose({f(p['hip'][0])}, {f(p['hip'][1])}, {f(p['torso'])}, {f(p['uarm'])}, {f(p['farm'])}, {f(p['thigh'])}, {f(p['shin'])}, {f(p['foot'])})"
out=["package com.sanggi.shealth.ui.components","","import com.sanggi.shealth.model.DiagramType","",
"// AUTO-GENERATED from tools/poses.py — 기구 사용법 애니메이션 포즈 데이터","",
"object MachineGuideData {","    val specs: Map<DiagramType, GuideSpec> = mapOf("]
items=[]
for n,s in SPECS.items():
    st=[]
    for g in s['statics']:
        if g[0]=='line': st.append(f"GShape.Line({f(g[1])}, {f(g[2])}, {f(g[3])}, {f(g[4])}, {f(g[5])})")
        elif g[0]=='rect': st.append(f"GShape.Rect({f(g[1])}, {f(g[2])}, {f(g[3])}, {f(g[4])})")
        else: st.append(f"GShape.Circle({f(g[1])}, {f(g[2])}, {f(g[3])})")
    pr=[]
    for g in s['props']:
        k=g[0]
        if k=='cable': pr.append(f"GProp.Cable({f(g[1])}, {f(g[2])})")
        elif k=='lever': pr.append(f"GProp.Lever({f(g[1])}, {f(g[2])})")
        elif k=='lever_from_knee': pr.append("GProp.LeverFromKnee")
        elif k in ('handle','bar','rope'): pr.append("GProp.Handle")
        elif k=='plate': pr.append(f"GProp.Plate({f(g[1])}, {f(g[2])})")
        elif k=='pad': pr.append(f"GProp.Pad(\"{g[1] if g[1]!='hipbar' else 'hip'}\", {f(g[2])})")
    mk=[f"GMarker({f(m[0])}, {f(m[1])}, \"{m[2]}\")" for m in s['markers']]
    items.append(f"""        DiagramType.{n} to GuideSpec(
            front = {str(s['view']=='front').lower()},
            verb = "{s['verb']}",
            start = {pose(s['start'])},
            end = {pose(s['end'])},
            statics = listOf({', '.join(st)}),
            props = listOf({', '.join(pr)}),
            markers = listOf({', '.join(mk)}),
            twoLegs = {str(s['twoLegs']).lower()},
            cycle = {str(s['cycle']).lower()},
            ikArms = {str(bool(s.get('ikArms'))).lower()},
            ikLegs = {str(bool(s.get('ikLegs'))).lower()}
        )""")
out.append(",\n".join(items))
out.append("    )")
out.append("}")
open('/home/claude/out/sanggi-s-health/app/src/main/java/com/sanggi/shealth/ui/components/MachineGuideData.kt','w').write("\n".join(out)+"\n")
print(list(SPECS))
