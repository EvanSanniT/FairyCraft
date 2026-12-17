"""A small kit for box models whose Java geometry and texture are written together, so they cannot drift.

A model is a tree of parts (P), each holding boxes (B) in model units (1/16 block, y down, front toward -z).
pack() gives every box a texture offset; java() writes the Java that builds the same tree; Tex paints the
texture at SCALE times the declared size, so a face that is 8 units wide is 8 * SCALE pixels wide and can carry
fine detail (eyes, rivets, chain mail, trim) while the model keeps vanilla-style UVs.

Look (docs/magic/visual-style-guide.md): cel shading, one lit and one shadow tone per face, dark ink edges.
"""
import math
import random

from PIL import Image

INK = (24, 20, 30)
FACE_SHADE = {"top": 1.12, "bottom": 0.68, "front": 1.0, "back": 0.82, "right": 0.9, "left": 0.9}


def clamp(v):
    return max(0, min(255, int(round(v))))


def shade(c, k):
    return tuple(clamp(ch * k) for ch in c[:3])


def mix(a, b, t):
    return tuple(clamp(a[i] * (1 - t) + b[i] * t) for i in range(3))


def hexc(s):
    s = s.lstrip("#")
    return tuple(int(s[i:i + 2], 16) for i in (0, 2, 4))


class B:
    """A box: corner (x, y, z), size (w, h, d), a painter (a colour or a function(tex, faces)), and options:
    uv fixed offset (for vanilla base boxes), emit=False (exists in the base mesh already), share=<box id> to reuse
    another box's texture area mirrored (left/right pairs), id for sharing."""

    def __init__(self, x, y, z, w, h, d, paint, uv=None, emit=True, share=None, id=None, mirror=False):
        self.x, self.y, self.z, self.w, self.h, self.d = x, y, z, w, h, d
        self.paint, self.uv, self.emit, self.share, self.id = paint, uv, emit, share, id
        self.mirror = mirror or share is not None

    def net(self):
        w, h, d = (math.ceil(v - 1e-6) for v in (self.w, self.h, self.d))
        return 2 * d + 2 * w, d + h


class P:
    """A part: a name, a pose (pivot x, y, z and rotations in radians), boxes and children. base=True means the part
    already exists in a base mesh (vanilla humanoid): only its new children are written."""

    def __init__(self, name, pivot=(0, 0, 0), rot=(0, 0, 0), boxes=(), kids=(), base=False):
        self.name, self.pivot, self.rot = name, pivot, rot
        self.boxes, self.kids, self.base = list(boxes), list(kids), base

    def walk(self, path=()):
        yield path + (self.name,), self
        for k in self.kids:
            yield from k.walk(path + (self.name,))


def all_boxes(parts):
    for p in parts:
        for _, part in p.walk():
            yield from part.boxes


def pack(parts, reserve=None, widths=(64, 128, 256)):
    """Shelf-packs every box without a fixed uv. reserve=(w, h) keeps the top-left corner for the vanilla layout."""
    boxes = [b for b in all_boxes(parts) if b.uv is None and b.share is None]
    boxes.sort(key=lambda b: (-b.net()[1], -b.net()[0]))
    rw, rh = reserve or (0, 0)
    for width in widths:
        y = row = 0
        x = rw if rh > 0 else 0
        spots, ok = {}, True
        for b in boxes:
            bw, bh = b.net()
            if bw > width:
                ok = False
                break
            if x + bw > width:
                y, row = y + row, 0
                x = rw if y < rh else 0
                if x + bw > width:
                    y, x = max(y, rh), 0
            spots[id(b)] = (x, y)
            x, row = x + bw, max(row, bh)
        height = max(y + row, rh)
        if ok and height <= width:
            for b in boxes:
                b.uv = spots[id(b)]
            byid = {b.id: b for b in all_boxes(parts) if b.id}
            for b in all_boxes(parts):
                if b.share is not None:
                    b.uv = byid[b.share].uv
            h = 32
            while h < height:
                h *= 2
            return width, h
    raise SystemExit("model too big to pack")


# ---------------------------------------------------------------- Java

def f(v):
    return f"{float(v):g}F"


def java_part(lines, var, parent, p, n):
    cubes = []
    for b in p.boxes:
        if not b.emit:
            continue
        cubes.append(f".texOffs({b.uv[0]}, {b.uv[1]}).mirror({str(b.mirror).lower()})"
                     f".addBox({f(b.x)}, {f(b.y)}, {f(b.z)}, {f(b.w)}, {f(b.h)}, {f(b.d)})")
    if p.base:
        lines.append(f'        var {var} = {parent}.getChild("{p.name}");')
    else:
        pose = (f"PartPose.offsetAndRotation({', '.join(f(v) for v in p.pivot + p.rot)})" if any(p.rot)
                else f"PartPose.offset({', '.join(f(v) for v in p.pivot)})")
        lines.append(f'        var {var} = {parent}.addOrReplaceChild("{p.name}", CubeListBuilder.create()'
                     + "".join("\n                " + c for c in cubes) + f", {pose});")
    for k in p.kids:
        n[0] += 1
        java_part(lines, f"p{n[0]}", var, k, n)


def java_method(name, parts, tw, th, humanoid, doc):
    lines = [f"    /** {doc} */", f"    public static LayerDefinition {name}() {{"]
    if humanoid:
        lines.append("        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0);")
    else:
        lines.append("        MeshDefinition mesh = new MeshDefinition();")
    lines.append("        PartDefinition root = mesh.getRoot();")
    n = [0]
    for p in parts:
        n[0] += 1
        java_part(lines, f"p{n[0]}", "root", p, n)
    lines += [f"        return LayerDefinition.create(mesh, {tw}, {th});", "    }"]
    return lines


def java_file(package, cls, methods, source):
    out = [f"package {package};", "",
           "import net.minecraft.client.model.HumanoidModel;",
           "import net.minecraft.client.model.geom.PartPose;",
           "import net.minecraft.client.model.geom.builders.CubeDeformation;",
           "import net.minecraft.client.model.geom.builders.CubeListBuilder;",
           "import net.minecraft.client.model.geom.builders.LayerDefinition;",
           "import net.minecraft.client.model.geom.builders.MeshDefinition;",
           "import net.minecraft.client.model.geom.builders.PartDefinition;", "",
           f"/** GENERATED by {source}. Edit the model tables there, not this file: the textures are painted from the same tables. */",
           "@SuppressWarnings(\"unused\")",
           f"public final class {cls} {{", f"    private {cls}() {{}}"]
    for m in methods:
        out.append("")
        out += m
    out.append("}")
    return "\n".join(out) + "\n"


# ---------------------------------------------------------------- painting

class Tex:
    """A texture painted at `scale` pixels per model unit."""

    def __init__(self, w, h, scale, seed):
        self.s = scale
        self.img = Image.new("RGBA", (w * scale, h * scale), (0, 0, 0, 0))
        self.rng = random.Random(seed)

    # -- raw pixels
    def px(self, x, y, c, a=255):
        x, y = int(x), int(y)
        if 0 <= x < self.img.width and 0 <= y < self.img.height:
            if a < 255:
                old = self.img.getpixel((x, y))
                if old[3]:
                    c = mix(old[:3], c, a / 255)
                    a = 255
            self.img.putpixel((x, y), tuple(c[:3]) + (a,))

    def clear(self, x, y):
        x, y = int(x), int(y)
        if 0 <= x < self.img.width and 0 <= y < self.img.height:
            self.img.putpixel((x, y), (0, 0, 0, 0))

    def fill(self, x0, y0, w, h, c, jitter=0, a=255):
        for y in range(int(y0), int(y0 + h)):
            for x in range(int(x0), int(x0 + w)):
                if jitter:
                    j = self.rng.randint(-jitter, jitter)
                    self.px(x, y, tuple(clamp(ch + j) for ch in c), a)
                else:
                    self.px(x, y, c, a)

    # -- faces: rects (x, y, w, h) in pixels
    def faces(self, b):
        s, (u, v) = self.s, b.uv
        w, h, d = b.w * s, b.h * s, b.d * s
        u, v = u * s, v * s
        r = lambda x, y, ww, hh: (int(round(x)), int(round(y)), max(1, int(round(ww))), max(1, int(round(hh))))
        return {"top": r(u + d, v, w, d), "bottom": r(u + d + w, v, w, d), "right": r(u, v + d, d, h),
                "front": r(u + d, v + d, w, h), "left": r(u + d + w, v + d, d, h), "back": r(u + d + w + d, v + d, w, h)}

    def at(self, face, x, y, w, h, c, jitter=0, a=255):
        """A rect inside a face, in pixels from the face's corner; negative x or y count from the far side."""
        fx, fy, fw, fh = face
        if x < 0:
            x = fw + x
        if y < 0:
            y = fh + y
        x0, y0 = max(0, x), max(0, y)
        x1, y1 = min(fw, x + w), min(fh, y + h)
        if x1 > x0 and y1 > y0:
            self.fill(fx + x0, fy + y0, x1 - x0, y1 - y0, c, jitter, a)

    def dot(self, face, x, y, c, a=255):
        fx, fy, fw, fh = face
        if x < 0:
            x = fw + x
        if y < 0:
            y = fh + y
        if 0 <= x < fw and 0 <= y < fh:
            self.px(fx + x, fy + y, c, a)

    def hole(self, face, x, y, w=1, h=1):
        fx, fy, fw, fh = face
        for yy in range(max(0, y), min(fh, y + h)):
            for xx in range(max(0, x), min(fw, x + w)):
                self.clear(fx + xx, fy + yy)

    def disc(self, face, cx, cy, r, c, a=255, ry=None):
        ry = ry or r
        fx, fy, fw, fh = face
        for y in range(int(cy - ry - 1), int(cy + ry + 2)):
            for x in range(int(cx - r - 1), int(cx + r + 2)):
                if ((x + .5 - cx) / r) ** 2 + ((y + .5 - cy) / ry) ** 2 <= 1 and 0 <= x < fw and 0 <= y < fh:
                    self.px(fx + x, fy + y, c, a)

    def line(self, face, x0, y0, x1, y1, c, t=1):
        n = int(max(abs(x1 - x0), abs(y1 - y0))) + 1
        for i in range(n):
            k = i / max(1, n - 1)
            self.at(face, int(round(x0 + (x1 - x0) * k)), int(round(y0 + (y1 - y0) * k)), t, t, c)

    def ink(self, face, c, sides="tblr", t=1):
        fx, fy, fw, fh = face
        e = mix(shade(c, .45), INK, .55)
        if "t" in sides:
            self.at(face, 0, 0, fw, t, e)
        if "b" in sides:
            self.at(face, 0, fh - t, fw, t, e)
        if "l" in sides:
            self.at(face, 0, 0, t, fh, e)
        if "r" in sides:
            self.at(face, fw - t, 0, t, fh, e)

    def cel(self, face, c, kind, jitter=2, ink=True, shadow=.26):
        """One lit tone and one shadow tone (the lower band of side faces), with an ink edge."""
        base = shade(c, FACE_SHADE[kind])
        fx, fy, fw, fh = face
        self.fill(fx, fy, fw, fh, base, jitter)
        if kind in ("front", "back", "left", "right") and fh >= 4:
            sh = max(1, int(fh * shadow))
            self.fill(fx, fy + fh - sh, fw, sh, shade(base, .82), jitter)
        if kind == "top" and fh >= 4:  # a rim light along the front edge
            self.at(face, 0, fh - max(1, self.s // 4), fw, max(1, self.s // 4), shade(base, 1.08))
        if ink:
            self.ink(face, base)

    def box(self, b, c, jitter=2, ink=True, over=None, shadow=.26):
        """Paints every face of box b in colour c (over: {face: colour})."""
        fs = self.faces(b)
        for kind, r in fs.items():
            self.cel(r, (over or {}).get(kind, c), kind, jitter, ink, shadow)
        return fs

    # -- patterns
    def chain(self, face, c, x=0, y=0, w=None, h=None):
        """Chain mail: staggered rings."""
        fx, fy, fw, fh = face
        w, h = w or fw - x, h or fh - y
        dark, lite = shade(c, .55), shade(c, 1.25)
        for yy in range(h):
            for xx in range(w):
                ox = (xx + (2 if (yy // 2) % 2 else 0)) % 4
                oy = yy % 2
                col = lite if (ox, oy) in ((1, 0), (2, 0)) else dark if ox == 0 or (ox, oy) == (3, 1) else c
                self.dot(face, x + xx, y + yy, col)

    def rivets(self, face, pts, c):
        for x, y in pts:
            self.dot(face, x, y, shade(c, 1.35))
            self.dot(face, x + 1, y + 1, shade(c, .5))

    def weave(self, face, c, k=.92):
        """A faint cloth weave."""
        fx, fy, fw, fh = face
        for yy in range(1, fh - 1):
            for xx in range(1, fw - 1):
                if (xx + yy) % 4 == 0:
                    self.dot(face, xx, yy, shade(self.img.getpixel((fx + xx, fy + yy))[:3], k))

    def fur(self, face, c, n=40, k=.86):
        fx, fy, fw, fh = face
        for _ in range(n):
            x, y = self.rng.randrange(1, max(2, fw - 1)), self.rng.randrange(1, max(2, fh - 2))
            col = shade(self.img.getpixel((fx + x, fy + y))[:3], k)
            self.dot(face, x, y, col)
            self.dot(face, x, y + 1, col)

    def save(self, path):
        self.img.save(path)
