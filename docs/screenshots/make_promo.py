"""Builds the store and Reddit promo images from raw emulator screenshots.

The raw shots contain a launcher full of unrelated apps, so nothing is used as-is: the widgets
are cut out at their exact bounds and re-composed on a clean background. Everything is
deterministic, so the set can be regenerated after a UI change by re-capturing the emulator
screenshot and re-running this file.

Sizes follow what stores expect: a 1024x500 feature graphic and 1080x1920 (9:16) screenshots.
"""
from PIL import Image, ImageChops, ImageDraw, ImageEnhance, ImageFilter, ImageFont

SRC = 'docs/screenshots'   # raw device screenshots
OUT = 'docs/screenshots'   # generated store images
SHOT = 'k1.png'

FONT_BOLD = '/System/Library/Fonts/Supplemental/Arial Bold.ttf'
FONT_REG = '/System/Library/Fonts/Supplemental/Arial.ttf'

# Widget bounds measured in the 1080x2400 screenshot, and the widget's own corner radius.
CARD_BOX = (56, 231, 1024, 1124)
LIST_BOX = (56, 1167, 1024, 1748)
WIDGET_RADIUS = 58

INK_TOP = (20, 26, 46)
INK_BOTTOM = (31, 42, 71)
HEADLINE = (242, 244, 250)
SUBTLE = (155, 166, 196)
GLYPH = (38, 49, 79)
ACCENT = (240, 184, 96)


def gradient(size, top, bottom):
    w, h = size
    strip = Image.new('RGB', (1, h))
    px = strip.load()
    for y in range(h):
        t = y / max(h - 1, 1)
        px[0, y] = tuple(int(top[i] + (bottom[i] - top[i]) * t) for i in range(3))
    return strip.resize(size, Image.BICUBIC)


def rounded(img, radius):
    mask = Image.new('L', img.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, img.size[0] - 1, img.size[1] - 1], radius, fill=255)
    out = img.convert('RGBA')
    out.putalpha(mask)
    return out


def widget(box, width):
    """Cuts a widget out at its real bounds and rounds it with its real corner radius."""
    crop = Image.open(f'{SRC}/{SHOT}').convert('RGBA').crop(box)
    scale = width / crop.size[0]
    img = crop.resize((width, int(crop.size[1] * scale)), Image.LANCZOS)
    return rounded(img, int(WIDGET_RADIUS * scale))


def perspective_coeffs(src_quad, dst_quad):
    """Solves the 8 coefficients mapping dst -> src, as Image.PERSPECTIVE expects."""
    rows = []
    rhs = []
    for (dx, dy), (sx, sy) in zip(dst_quad, src_quad):
        rows.append([dx, dy, 1, 0, 0, 0, -sx * dx, -sx * dy])
        rhs.append(sx)
        rows.append([0, 0, 0, dx, dy, 1, -sy * dx, -sy * dy])
        rhs.append(sy)

    # Gaussian elimination — avoids a numpy dependency for eight unknowns.
    n = 8
    for col in range(n):
        pivot = max(range(col, n), key=lambda r: abs(rows[r][col]))
        rows[col], rows[pivot] = rows[pivot], rows[col]
        rhs[col], rhs[pivot] = rhs[pivot], rhs[col]
        div = rows[col][col]
        rows[col] = [v / div for v in rows[col]]
        rhs[col] /= div
        for r in range(n):
            if r == col:
                continue
            factor = rows[r][col]
            if factor:
                rows[r] = [v - factor * rows[col][i] for i, v in enumerate(rows[r])]
                rhs[r] -= factor * rhs[col]
    return rhs


def tilt(img, squeeze=0.88, shear=0.035):
    """Leans the image away from the viewer on its right edge."""
    w, h = img.size
    dy = h * (1 - squeeze) / 2
    sh = h * shear
    src = [(0, 0), (w, 0), (w, h), (0, h)]
    dst = [(0, 0), (w, dy + sh), (w, h - dy + sh), (0, h)]
    return img.transform((w, int(h + sh)), Image.PERSPECTIVE,
                         perspective_coeffs(src, dst), Image.BICUBIC)


def shadow_of(canvas, img, xy, blur=44, offset=(20, 36), opacity=140):
    """Shadow traced from the image's own alpha, so it follows a tilted silhouette."""
    alpha = img.split()[3].point(lambda v: v * opacity // 255)
    layer = Image.new('RGBA', canvas.size, (0, 0, 0, 0))
    layer.paste(Image.new('RGBA', img.size, (0, 0, 0, 255)),
                (xy[0] + offset[0], xy[1] + offset[1]), alpha)
    canvas.alpha_composite(layer.filter(ImageFilter.GaussianBlur(blur)))


def phone(card_w, with_list=True, scale=1.0):
    """A phone body holding one or both widgets, built at 2x and downsampled for clean edges."""
    ss = 2
    pw, ph = int(card_w * 1.36) * ss, int(card_w * 2.72) * ss
    body = Image.new('RGBA', (pw, ph), (0, 0, 0, 0))
    ImageDraw.Draw(body).rounded_rectangle([0, 0, pw - 1, ph - 1], int(64 * ss), fill=(16, 18, 26, 255))

    screen = gradient((pw - 20 * ss, ph - 20 * ss), (22, 27, 44), (13, 16, 28)).convert('RGBA')
    inner_w = screen.size[0]
    card = widget(CARD_BOX, int(inner_w * 0.88))
    x = (inner_w - card.size[0]) // 2
    screen.alpha_composite(card, (x, int(150 * ss)))
    if with_list:
        lst = widget(LIST_BOX, card.size[0])
        screen.alpha_composite(lst, (x, int(150 * ss) + card.size[1] + int(40 * ss)))

    ImageDraw.Draw(screen).text((int(46 * ss), int(56 * ss)), '9:41',
                                font=ImageFont.truetype(FONT_REG, int(26 * ss)), fill=(226, 231, 242))
    body.alpha_composite(rounded(screen, int(52 * ss)), (10 * ss, 10 * ss))

    target = (int(pw / ss * scale), int(ph / ss * scale))
    return body.resize(target, Image.LANCZOS)


def glyph_texture(canvas):
    """Oversized Markdown marks, barely lighter than the background — texture, not decoration."""
    d = ImageDraw.Draw(canvas)
    w, h = canvas.size
    marks = [('#', 0.06, 0.55, 0.42), ('- [ ]', 0.55, 0.06, 0.17), ('>', 0.78, 0.62, 0.34)]
    for text, fx, fy, fs in marks:
        d.text((int(w * fx), int(h * fy)), text,
               font=ImageFont.truetype(FONT_BOLD, int(h * fs)), fill=GLYPH)


def headline(canvas, lines, sub_lines, top_frac=0.09, size_div=10.5):
    d = ImageDraw.Draw(canvas)
    w, h = canvas.size
    margin = int(w * 0.06)
    y = int(h * top_frac)
    f = ImageFont.truetype(FONT_BOLD, int(w / size_div))
    for line in lines:
        d.text((margin, y), line, font=f, fill=HEADLINE)
        y += int(f.size * 1.12)
    if sub_lines:
        y += int(f.size * 0.30)
        fs = ImageFont.truetype(FONT_REG, int(f.size * 0.42))
        for line in sub_lines:
            d.text((margin, y), line, font=fs, fill=SUBTLE)
            y += int(fs.size * 1.35)


def canvas_of(size):
    c = gradient(size, INK_TOP, INK_BOTTOM).convert('RGBA')
    glyph_texture(c)
    return c


def plain_cutouts():
    """The bare widgets for the README, rounded so no wallpaper survives in the corners."""
    Image.open(f'{SRC}/{SHOT}').save(f'{OUT}/01-home-both-widgets.png')
    widget(CARD_BOX, 968).save(f'{OUT}/02-card-widget.png')
    widget(LIST_BOX, 968).save(f'{OUT}/03-list-widget.png')


def screenshot_hero():
    c = canvas_of((1080, 1920))
    headline(c, ['Your .md files.', 'On the home screen.'],
             ['Reads a folder you pick. No account,', 'no backend, no database.'])
    ph = tilt(phone(430))
    shadow_of(c, ph, ((1080 - ph.size[0]) // 2, 700))
    c.alpha_composite(ph, ((1080 - ph.size[0]) // 2, 700))
    c.convert('RGB').save(f'{OUT}/store-01-hero.png')


def screenshot_widget(box, out_name, lines, sub_lines):
    c = canvas_of((1080, 1920))
    headline(c, lines, sub_lines)
    img = widget(box, 940)
    y = 780
    shadow_of(c, img, (70, y), blur=36, offset=(0, 26))
    c.alpha_composite(img, (70, y))
    c.convert('RGB').save(f'{OUT}/{out_name}')


def screenshot_claim():
    c = canvas_of((1080, 1920))
    d = ImageDraw.Draw(c)
    f = ImageFont.truetype(FONT_BOLD, 118)
    fs = ImageFont.truetype(FONT_REG, 46)
    d.text((70, 620), 'Zero', font=f, fill=HEADLINE)
    d.text((70, 760), 'permissions.', font=f, fill=ACCENT)
    d.text((70, 940), 'Not even INTERNET.', font=ImageFont.truetype(FONT_BOLD, 74), fill=HEADLINE)
    for i, line in enumerate([
        'The app cannot phone home, because Android',
        'never grants it the ability to. Check the manifest,',
        'or run aapt dump permissions on the APK.',
    ]):
        d.text((70, 1120 + i * 66), line, font=fs, fill=SUBTLE)
    c.convert('RGB').save(f'{OUT}/store-05-permissions.png')


def feature_graphic():
    c = canvas_of((1024, 500))
    d = ImageDraw.Draw(c)
    d.text((60, 150), 'Markdown notes', font=ImageFont.truetype(FONT_BOLD, 76), fill=HEADLINE)
    d.text((60, 240), 'on your home screen', font=ImageFont.truetype(FONT_BOLD, 76), fill=HEADLINE)
    d.text((62, 350), 'Two widgets, git sync status, no permissions.',
           font=ImageFont.truetype(FONT_REG, 34), fill=SUBTLE)

    back = ImageEnhance.Brightness(tilt(phone(230, with_list=False), squeeze=1.12, shear=-0.03)).enhance(0.72)
    front = tilt(phone(260))
    shadow_of(c, back, (600, 90), blur=30, opacity=110)
    c.alpha_composite(back, (600, 90))
    shadow_of(c, front, (760, 60))
    c.alpha_composite(front, (760, 60))
    c.convert('RGB').save(f'{OUT}/store-00-feature.png')


def plain_cutouts():
    """The bare widgets for the README, rounded so no wallpaper survives in the corners."""
    Image.open(f'{SRC}/{SHOT}').save(f'{OUT}/01-home-both-widgets.png')
    widget(CARD_BOX, 968).save(f'{OUT}/02-card-widget.png')
    widget(LIST_BOX, 968).save(f'{OUT}/03-list-widget.png')


def build_legacy():
    """The 1.0-1.5 set. Needs k1.png, the old raw emulator capture, which is no longer in the repo."""
    plain_cutouts()
    screenshot_hero()
    screenshot_widget(CARD_BOX, 'store-02-cards.png',
                      ['Notes, not just', 'note titles.'],
                      ['Headings, links, lists and task checkboxes,', 'rendered on the widget itself.'])
    screenshot_widget(LIST_BOX, 'store-03-list.png',
                      ['Or a compact', 'list of names.'],
                      ['Same folder, denser view.', 'Tap any note to open it.'])
    screenshot_widget(CARD_BOX, 'store-04-sync.png',
                      ['Know when sync', 'broke.'],
                      ['The chip reads .git directly: last pull,', 'a stuck merge, or unpushed work.'])
    screenshot_claim()
    feature_graphic()
    print('hotovo')


# --- 1.6.0 set -------------------------------------------------------------------------------
#
# Same look as above (navy gradient, Markdown glyph texture, a tilted phone), but the raw shots
# are the emulator captures named raw-1.6-*.png in this folder. Widgets are cut out at their real
# bounds from the two home screen captures; app screens go into the phone as they are, so every
# word on them is the real UI. Run from the repo root:  python docs/screenshots/make_promo.py

# Widget bounds in the 1080x2400 home captures (raw-1.6-home-*.png).
TALL_BOX = (67, 232, 1013, 1449)    # note cards, four cards plus buttons and sync chip
ROW_BOX = (67, 1491, 1013, 1764)    # the same widget shrunk to a single row
CHIP_BOX = (700, 1296, 972, 1372)   # the sync chip inside the tall widget
MID_CARD_BOX = (109, 546, 971, 797) # one note card, second from the top
# Taken from the 1.6.0 UI: MyNotes is the app folder, Work is a widget with its own folder.
# raw-1.6-home-mynotes.png: MyNotes tall + Work row. raw-1.6-home-work.png: Work tall + MyNotes row.
W16 = 1080


def raw16(name):
    return Image.open(f'{SRC}/raw-1.6-{name}.png').convert('RGBA')


def rounded_aa(img, radius, ss=4):
    """rounded() with an antialiased mask: the mask is drawn at ss times the size and shrunk."""
    big = Image.new('L', (img.size[0] * ss, img.size[1] * ss), 0)
    ImageDraw.Draw(big).rounded_rectangle([0, 0, big.size[0] - 1, big.size[1] - 1], radius * ss, fill=255)
    out = img.convert('RGBA')
    out.putalpha(big.resize(img.size, Image.LANCZOS))
    return out


def cut(name, box, radius=WIDGET_RADIUS, scale=1.0):
    img = raw16(name).crop(box)
    if scale != 1.0:
        img = img.resize((round(img.size[0] * scale), round(img.size[1] * scale)), Image.LANCZOS)
    return rounded_aa(img, round(radius * scale))


def fade_out(img, height, fade):
    """Crops img to `height` and fades its last `fade` pixels to transparent: a phone running out of the frame."""
    img = img.crop((0, 0, img.size[0], height))
    ramp = Image.new('L', (1, height), 255)
    px = ramp.load()
    for y in range(height - fade, height):
        px[0, y] = int(255 * (height - 1 - y) / fade)
    alpha = ImageChops.multiply(img.split()[3], ramp.resize(img.size))
    img.putalpha(alpha)
    return img


def at_width(img, width):
    return img.resize((width, round(img.size[1] * width / img.size[0])), Image.LANCZOS)


def fit_font(path, text, max_w, size):
    """Largest font up to `size` whose rendering of `text` fits in max_w."""
    while size > 12:
        f = ImageFont.truetype(path, size)
        if f.getlength(text) <= max_w:
            return f
        size -= 2
    return ImageFont.truetype(path, size)


def headline_fit(canvas, lines, sub_lines=(), top=150, size=100, margin=70):
    """Like headline(), but never wider than the canvas: the first set of lines had one clipped."""
    d = ImageDraw.Draw(canvas)
    w = canvas.size[0]
    f = fit_font(FONT_BOLD, max(lines, key=len), w - 2 * margin, size)
    y = top
    for line in lines:
        d.text((margin, y), line, font=f, fill=HEADLINE)
        y += int(f.size * 1.14)
    y += int(f.size * 0.26)
    fs = fit_font(FONT_REG, max(sub_lines, key=len) if sub_lines else 'x', w - 2 * margin, int(f.size * 0.44))
    for line in sub_lines:
        d.text((margin, y), line, font=fs, fill=SUBTLE)
        y += int(fs.size * 1.4)
    return y


def phone_body(width, height, ss=2):
    """Empty dark phone body at ss times the size, plus the inner screen size and its offset."""
    bezel = max(8, round(width * 0.017))
    body = Image.new('RGBA', (width * ss, height * ss), (0, 0, 0, 0))
    ImageDraw.Draw(body).rounded_rectangle([0, 0, width * ss - 1, height * ss - 1],
                                           round(width * 0.105 * ss), fill=(16, 18, 26, 255))
    return body, bezel


def home_phone(widgets, width, aspect=2.0, widget_frac=0.88, ss=2):
    """A phone whose screen holds the given widget cutouts, stacked under a status line."""
    height = round(width * aspect)
    body, bezel = phone_body(width, height, ss)
    iw, ih = (width - 2 * bezel) * ss, (height - 2 * bezel) * ss
    screen = gradient((iw, ih), (22, 27, 44), (13, 16, 28)).convert('RGBA')
    ImageDraw.Draw(screen).text((int(iw * 0.075), int(iw * 0.07)), '9:41',
                                font=ImageFont.truetype(FONT_REG, int(iw * 0.046)), fill=(226, 231, 242))
    y = int(iw * 0.21)
    for img in widgets:
        img = at_width(img, int(iw * widget_frac))
        screen.alpha_composite(img, ((iw - img.size[0]) // 2, y))
        y += img.size[1] + int(iw * 0.045)
    body.alpha_composite(rounded(screen, round(width * 0.085 * ss)), (bezel * ss, bezel * ss))
    return body.resize((width, height), Image.LANCZOS)


def screen_phone(name, width, ss=2):
    """A phone around a full emulator screen capture, untouched. Same aspect as the capture."""
    shot = raw16(name)
    bezel = max(8, round(width * 0.017))
    iw = (width - 2 * bezel) * ss
    ih = round(shot.size[1] * iw / shot.size[0])
    height = ih // ss + 2 * bezel
    body, _ = phone_body(width, height, ss)
    screen = shot.resize((iw, ih), Image.LANCZOS)
    body.alpha_composite(rounded(screen, round(width * 0.085 * ss)), (bezel * ss, bezel * ss))
    return body.resize((width, height), Image.LANCZOS)


def place(canvas, img, xy, shadow=True, **shadow_kw):
    """Composites img at xy even when it runs off the canvas (a phone bleeding off the bottom)."""
    if shadow:
        shadow_of(canvas, img, xy, **shadow_kw)
    canvas.paste(img, xy, img)


def pill(canvas, xy, text, fg=ACCENT, size=34, pad=(30, 16)):
    d = ImageDraw.Draw(canvas)
    f = ImageFont.truetype(FONT_BOLD, size)
    w = int(f.getlength(text)) + 2 * pad[0]
    h = size + 2 * pad[1]
    d.rounded_rectangle([xy[0], xy[1], xy[0] + w, xy[1] + h], h // 2, outline=fg, width=3)
    d.text((xy[0] + pad[0], xy[1] + pad[1] - 2), text, font=f, fill=fg)
    return w, h


def s16_hero():
    c = canvas_of((W16, 1920))
    headline_fit(c, ['Your Markdown notes', 'on the home screen.'],
                 ['Obsidian  ·  Markor  ·  Logseq  ·  Free'], top=150, size=100)
    ph = tilt(home_phone([cut('home-mynotes', TALL_BOX), cut('home-mynotes', ROW_BOX)], 600))
    place(c, ph, ((W16 - ph.size[0]) // 2, 690))
    c.convert('RGB').save(f'{OUT}/store-1.6-01-hero.png')


def s16_works_with():
    c = canvas_of((W16, 1920))
    headline_fit(c, ['Works with Obsidian,', 'Markor and Logseq.'],
                 ['Setup asks which app you write in.', 'No Markdown app yet? It suggests Markor.'],
                 top=150, size=100)
    ph = tilt(screen_phone('wizard-app', 820), squeeze=0.95, shear=0.02)
    ph = fade_out(ph, 1280, 420)
    place(c, ph, ((W16 - ph.size[0]) // 2, 640), shadow=False)
    c.convert('RGB').save(f'{OUT}/store-1.6-02-works-with.png')


def s16_own_folder():
    c = canvas_of((W16, 1920))
    headline_fit(c, ['Each widget,', 'its own folder.'],
                 ['Work, journal, shopping list: one widget', 'for each. Long-press it to pick a folder.'],
                 top=150, size=100)
    left = tilt(home_phone([cut('home-mynotes', TALL_BOX), cut('home-work', TALL_BOX)], 520, aspect=2.45,
                           widget_frac=0.78), squeeze=0.95, shear=0.02)
    right = tilt(screen_phone('widget-folder', 500), squeeze=0.95, shear=0.02)
    place(c, left, (28, 630))
    place(c, right, (W16 - right.size[0] - 28, 760))
    c.convert('RGB').save(f'{OUT}/store-1.6-03-own-folder.png')


def s16_single_row():
    c = canvas_of((W16, 1920))
    headline_fit(c, ['Down to a', 'single row.'],
                 ['Shrink a widget and it shows your', 'first note, so a second one fits below.'],
                 top=150, size=104)
    # No tilt here: the callout below has to line up with the row.
    ph = home_phone([cut('home-work', ROW_BOX), cut('home-work', TALL_BOX)], 640, aspect=2.0)
    x, y = (W16 - ph.size[0]) // 2 + 70, 650
    place(c, ph, (x, y))
    # Row widget: screen top pad .21 of the inner width, widget .88 wide, 273/946 tall.
    bezel = round(640 * 0.017)
    iw = 640 - 2 * bezel
    row_top = y + bezel + int(iw * 0.21)
    row_h = int(iw * 0.88 * 273 / 946)
    d = ImageDraw.Draw(c)
    cy = row_top + row_h // 2
    d.line([(x - 50, cy), (x + 40, cy)], fill=ACCENT, width=5)
    d.polygon([(x + 52, cy), (x + 28, cy - 14), (x + 28, cy + 14)], fill=ACCENT)
    pill(c, (50, cy - 40), '1 row', size=34)
    c.convert('RGB').save(f'{OUT}/store-1.6-04-single-row.png')


def s16_opens_note():
    c = canvas_of((W16, 1920))
    headline_fit(c, ['Tap a note.', 'It opens in your app.'],
                 ['Obsidian, Markor or Logseq, whichever you', 'set. Here it is Markor.'],
                 top=150, size=100)
    card = cut('home-mynotes', MID_CARD_BOX, radius=44, scale=560 / 862)
    place(c, card, (70, 640), blur=30, offset=(0, 22))
    d = ImageDraw.Draw(c)
    ax, ay = 350, 640 + card.size[1] + 24
    d.line([(ax, ay), (ax, ay + 70)], fill=ACCENT, width=6)
    d.polygon([(ax, ay + 96), (ax - 18, ay + 66), (ax + 18, ay + 66)], fill=ACCENT)
    ph = tilt(screen_phone('markor-note', 760), squeeze=0.95, shear=0.02)
    ph = fade_out(ph, 900, 380)
    place(c, ph, ((W16 - ph.size[0]) // 2 + 40, 1020), shadow=False)
    c.convert('RGB').save(f'{OUT}/store-1.6-05-opens-note.png')


def s16_claim():
    c = canvas_of((W16, 1920))
    d = ImageDraw.Draw(c)
    f = ImageFont.truetype(FONT_BOLD, 128)
    d.text((70, 380), 'Free.', font=f, fill=HEADLINE)
    d.text((70, 530), 'Open source.', font=f, fill=ACCENT)
    d.text((70, 680), 'No account.', font=f, fill=HEADLINE)
    x = 70
    for label in ('GPL-3.0', 'Notes stay on your phone'):
        w, _ = pill(c, (x, 930), label, size=36)
        x += w + 24
    fs = ImageFont.truetype(FONT_REG, 46)
    for i, line in enumerate([
        'It reads the files you already have, where they',
        'are. Nothing is copied, converted or uploaded.',
        'Optional analytics stay off until you say yes.',
    ]):
        d.text((70, 1100 + i * 66), line, font=fs, fill=SUBTLE)
    chip = cut('home-mynotes', CHIP_BOX, radius=38, scale=1.6)
    place(c, chip, (70, 1420), blur=20, offset=(0, 14), opacity=110)
    d.text((70, 1420 + chip.size[1] + 36), 'If the folder is a git repo, a chip tells you when sync broke.',
           font=ImageFont.truetype(FONT_REG, 36), fill=SUBTLE)
    c.convert('RGB').save(f'{OUT}/store-1.6-06-free.png')


def s16_feature():
    c = canvas_of((1024, 500))
    d = ImageDraw.Draw(c)
    # Text sits left of x=580 and the phones start right of it, so nothing covers the title.
    tf = ImageFont.truetype(FONT_BOLD, 50)
    d.text((56, 140), 'Markdown notes', font=tf, fill=HEADLINE)
    d.text((56, 200), 'on your home screen', font=tf, fill=HEADLINE)
    d.text((58, 292), 'Obsidian  ·  Markor  ·  Logseq  ·  Free',
           font=fit_font(FONT_REG, 'Obsidian  ·  Markor  ·  Logseq  ·  Free', 480, 30), fill=SUBTLE)
    back = ImageEnhance.Brightness(
        tilt(home_phone([cut('home-work', TALL_BOX)], 300), squeeze=1.12, shear=-0.03)).enhance(0.72)
    front = tilt(home_phone([cut('home-mynotes', TALL_BOX), cut('home-mynotes', ROW_BOX)], 340))
    place(c, back, (612, 100), blur=26, opacity=110)
    place(c, front, (740, 54), blur=34)
    c.convert('RGB').save(f'{OUT}/store-1.6-00-feature.png')


def build_1_6():
    s16_feature()
    s16_hero()
    s16_works_with()
    s16_own_folder()
    s16_single_row()
    s16_opens_note()
    s16_claim()
    print('hotovo')


if __name__ == '__main__':
    import sys
    build_legacy() if sys.argv[1:] == ['legacy'] else build_1_6()
