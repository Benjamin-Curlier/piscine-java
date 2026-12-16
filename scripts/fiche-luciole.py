#!/usr/bin/env python3
"""Génère la fiche de navigation A4 avec ReportLab, sans image ni police externe."""
import argparse
from io import BytesIO
from pathlib import Path

from reportlab.lib.colors import HexColor
from reportlab.lib.pagesizes import A4
from reportlab.pdfgen.canvas import Canvas

NAVY = "#122F46"
TEAL = "#006D68"
BLUE = "#385A70"
LINE = "#8DAEB6"
GOLD = "#FFCC64"
MINT = "#DFF5F0"
WHITE = "#FFFFFF"
WIDTH, HEIGHT = A4
LEFT, RIGHT = 36, WIDTH - 36


def worksheet():
    pdf = BytesIO()
    c = Canvas(pdf, pagesize=A4, invariant=1, lang="fr-FR")
    c.setTitle("Cap Luciole - Ma première traversée")
    c.setAuthor("Piscine Java")
    c.setSubject("Fiche de bord à imprimer pour préparer et vérifier un trajet")
    c.setLineCap(1)
    c.setLineJoin(1)

    def label(x, y, value, size=11, color=NAVY, bold=False, align="left"):
        face = "Helvetica-Bold" if bold else "Helvetica"
        draw = {"left": c.drawString, "middle": c.drawCentredString, "right": c.drawRightString}
        c.setFont(face, size)
        c.setFillColor(HexColor(color))
        draw[align](x, HEIGHT - y, value)

    def line(x, y, x2, y2, stroke=LINE, weight=0.8):
        c.setStrokeColor(HexColor(stroke))
        c.setLineWidth(weight)
        c.line(x, HEIGHT - y, x2, HEIGHT - y2)

    def box(x, y, w, h, fill=WHITE, stroke=None, radius=0):
        c.setFillColor(HexColor(fill))
        if stroke:
            c.setStrokeColor(HexColor(stroke))
            c.setLineWidth(0.85)
        c.roundRect(x, HEIGHT - y - h, w, h, radius, stroke=bool(stroke), fill=1)

    def shape(x, y, points, fill):
        p = c.beginPath()
        p.moveTo(x + points[0][0], HEIGHT - y - points[0][1])
        for a, b in points[1:]:
            p.lineTo(x + a, HEIGHT - y - b)
        p.close()
        c.setFillColor(HexColor(fill))
        c.drawPath(p, fill=1, stroke=0)

    def arrow(x, y, dx, dy):
        u, v = x + 12 * dx, y + 12 * dy
        line(x, y, u, v, TEAL, 1.5)
        for side in (-4, 4):
            line(u, v, u - 4 * dx + side * dy, v - 4 * dy + side * dx, TEAL, 1.5)

    def title(y, n, text):
        box(LEFT, y - 16, 23, 21, TEAL, radius=6)
        label(LEFT + 11.5, y - 1.7, str(n), 11.5, WHITE, True, "middle")
        label(LEFT + 33, y, text, 16, bold=True)

    def lighthouse(x, y, letter):
        shape(x, y, [(-15, 13), (-6, 8), (6, 8), (15, 13)], TEAL)
        shape(x, y, [(-5, -4), (5, -4), (7, 11), (-7, 11)], NAVY)
        shape(x, y, [(-5, 0), (5, 0), (5.5, 5), (-5.5, 5)], WHITE)
        box(x - 5, y - 12, 10, 7, GOLD, NAVY, 1)
        shape(x, y, [(-7, -12), (0, -17), (7, -12)], NAVY)
        line(x - 7, y - 4, x + 7, y - 4, NAVY, 2.3)
        box(x + 7, y - 25, 16, 16, GOLD, radius=8)
        label(x + 15, y - 13.4, letter, 10, NAVY, True, "middle")

    def reef(x, y):
        shape(x, y, [(-16, 2), (-10, -9), (-5, -12), (2, 2)], BLUE)
        shape(x, y, [(-4, 2), (4, -15), (9, -18), (16, 2)], NAVY)
        shape(x, y, [(-4, 2), (4, -15), (9, -18), (4, 2)], "#5E7C8F")
        label(x, y + 14, "RÉCIF", 8, NAVY, True, "middle")

    def harbour(x, y):
        line(x - 8, y, x - 8, y - 18, NAVY, 1.6)
        shape(x, y, [(-8, -18), (8, -18), (4, -13), (8, -9), (-8, -9)], TEAL)
        box(x - 17, y - 3, 34, 17, NAVY, radius=3)
        label(x, y + 8.5, "PORT", 9, WHITE, True, "middle")

    # Les numéros suivent la convention Java du jeu, de 0 à 24 ligne par ligne.
    def chart(x, y):
        side = 53
        lights = {15: "A", 2: "B", 19: "C"}
        for n in range(25):
            a, b = x + n % 5 * side, y + n // 5 * side
            shade = "#FFF6DD" if n in lights else MINT if n == 22 else WHITE
            box(a, b, side, side, shade, LINE)
            label(a + 4, b + 10, str(n), 8.5, BLUE)
            u, v = a + 26.5, b + 29
            if n in lights:
                lighthouse(u, v, lights[n])
            elif n in (11, 13):
                reef(u, v)
            elif n == 22:
                harbour(u, v)
        for xx in (x, x + side * 5):
            line(xx, y, xx, y + side * 5, TEAL, 1.15)
        for yy in (y, y + side * 5):
            line(x, yy, x + side * 5, yy, TEAL, 1.15)

    # En-tête et deux champs manuscrits.
    shape(36, 30, [(1, 23), (17, 0), (17, 23)], TEAL)
    shape(36, 30, [(20, 7), (31, 23), (20, 23)], NAVY)
    shape(36, 30, [(-1, 26), (35, 26), (28, 33), (6, 33)], "#E49422")
    line(42, 66, 64, 66, TEAL, 1.4)
    label(81, 39, "PISCINE JAVA    /    FICHE DE BORD", 8.5, TEAL, True)
    label(80, 65, "Cap Luciole", 25, bold=True)
    label(302, 39, "NOM DU BATEAU", 8.5, BLUE, True)
    label(473, 39, "DATE", 8.5, BLUE, True)
    line(302, 66, 454, 66)
    line(473, 66, RIGHT, 66)
    line(LEFT, 84, RIGHT, 84, TEAL, 1.2)

    title(111, 1, "Tracer une route")
    label(RIGHT, 110, "20 UNITÉS AU DÉPART", 9.5, TEAL, True, "right")
    label(LEFT, 136, "Partez du port (22), allumez les trois phares dans l’ordre de votre choix et revenez au port.")
    chart(LEFT, 153)

    label(324, 166, "Un cap, une case", 13, bold=True)
    for x, y, d, dx, dy in [(325, 189, "N   Nord", 0, -1), (444, 189, "E   Est", 1, 0),
                             (325, 215, "O   Ouest", -1, 0), (444, 215, "S   Sud", 0, 1)]:
        arrow(x + 6 - dx * 6, y - 4 - dy * 6, dx, dy)
        label(x + 23, y, d, 11, TEAL, True)
    line(324, 230, RIGHT, 230)
    label(324, 251, "Un déplacement coûte une unité.", 11, bold=True)
    label(324, 268, "Si un récif ou le bord bloque le bateau,")
    label(324, 283, "il reste en place et garde son énergie.")
    label(324, 308, "Chaque phare reste allumé après la visite.")
    label(324, 324, "Vous pouvez gagner en rentrant au port")
    label(324, 340, "avec la toute dernière unité.")
    label(324, 369, "Ordre prévu des phares", 11.5, bold=True)
    for i in range(3):
        box(324 + 90 * i, 380, 54, 38, WHITE, LINE, 5)
    for x in (390, 480):
        arrow(x, 399, 1, 0)

    title(452, 2, "Écrire les caps")
    label(LEFT, 475, "Notez une lettre par déplacement (N, E, S ou O). Laissez les cases inutilisées vides.")
    step = (RIGHT - LEFT + 4) / 10
    for i in range(20):
        x, y = LEFT + (i % 10) * step, 489 + 45 * (i // 10)
        box(x, y, step - 4, 40, WHITE, LINE, 4)
        label(x + 4, y + 10, str(i + 1), 8, BLUE)
    label(LEFT, 598, "Énergie prévue", 10.5, bold=True)
    label(LEFT, 619, "20  -", 11.5)
    line(64, 621, 103, 621)
    label(111, 619, "déplacements  =", 11)
    line(201, 621, 244, 621)
    line(283, 586, 283, 625)
    label(307, 598, "Score prévu en cas de victoire", 10.5, bold=True)
    label(307, 619, "100 + 5 ×", 11)
    line(358, 621, 389, 621)
    label(394, 619, "unités restantes =", 11)
    line(486, 621, 523, 621)
    label(RIGHT, 619, "points", align="right")

    title(657, 3, "Essayer et expliquer")
    label(LEFT, 680, "Dans Cap Luciole, jouez votre route avec les flèches. Ouvrez ensuite « Relire mon trajet ».")
    label(LEFT, 706, "Énergie à l’arrivée", 10.5, bold=True)
    line(135, 708, 185, 708)
    label(211, 706, "Score obtenu", 10.5, bold=True)
    line(287, 708, 340, 708)
    label(367, 706, "Ordre observé", 10.5, bold=True)
    line(447, 708, RIGHT, 708)
    label(LEFT, 731, "Votre prévision était-elle juste ? Expliquez le coût d’un déplacement accepté et celui d’un refus.")
    line(LEFT, 754, RIGHT, 754)
    line(LEFT, 775, RIGHT, 775)
    box(LEFT, 790, RIGHT - LEFT, 27, MINT, radius=5)
    label(48, 807, "Dès la mission 4", 9.7, TEAL, True)
    label(136, 807, "Rejouez la commande de « Relire mon trajet » dans le terminal de Piscine Java.", 9.7)
    c.showPage()
    c.save()
    return pdf.getvalue()


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("destination", type=Path)
    args = parser.parse_args()
    content = worksheet()
    with args.destination.open("xb") as file:
        file.write(content)
