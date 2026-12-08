#!/usr/bin/env python3
"""Generate the Garde-Manger grocery catalog and its vector icons.

Original artwork drawn for Garde-Manger. No third-party icon set is used.
Emoji are used only when the glyph depicts that exact food.

Extend the catalog by adding a row to PRODUCTS and, when the row has no
emoji, a drawer function whose name is the product id with hyphens replaced
by underscores. Then run: python3 tools/generate_catalog.py
"""

from __future__ import annotations

import math
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
DRAWABLE = ROOT / "app/src/main/res/drawable"
JAVA = ROOT / "app/src/main/java/com/gardemanger/app/catalog"
PREVIEW = ROOT / "tools/catalog-preview.html"

# id, english, french, category, location, unit, emoji (or ""), aliases
PRODUCTS = [
    ("apple", "Apple", "Pomme", "Fruit", "Fridge", "piece", "🍎", "pommes"),
    ("green-apple", "Green apple", "Pomme verte", "Fruit", "Fridge", "piece", "🍏", ""),
    ("banana", "Banana", "Banane", "Fruit", "Pantry", "piece", "🍌", "bananes"),
    ("orange", "Orange", "Orange", "Fruit", "Fridge", "piece", "🍊", "oranges"),
    ("lemon", "Lemon", "Citron", "Fruit", "Fridge", "piece", "🍋", "citrons"),
    ("pear", "Pear", "Poire", "Fruit", "Fridge", "piece", "🍐", "poires"),
    ("peach", "Peach", "Pêche", "Fruit", "Fridge", "piece", "🍑", "peches"),
    ("cherries", "Cherries", "Cerises", "Fruit", "Fridge", "g", "🍒", "cerise"),
    ("strawberry", "Strawberry", "Fraise", "Fruit", "Fridge", "g", "🍓", "fraises"),
    ("grapes", "Grapes", "Raisin", "Fruit", "Fridge", "g", "🍇", "raisins"),
    ("watermelon", "Watermelon", "Pastèque", "Fruit", "Fridge", "piece", "🍉", ""),
    ("melon", "Melon", "Melon", "Fruit", "Fridge", "piece", "🍈", ""),
    ("pineapple", "Pineapple", "Ananas", "Fruit", "Pantry", "piece", "🍍", ""),
    ("mango", "Mango", "Mangue", "Fruit", "Fridge", "piece", "🥭", ""),
    ("kiwi", "Kiwi", "Kiwi", "Fruit", "Fridge", "piece", "🥝", ""),
    ("coconut", "Coconut", "Noix de coco", "Fruit", "Pantry", "piece", "🥥", ""),
    ("blueberry", "Blueberry", "Myrtille", "Fruit", "Fridge", "g", "🫐", "myrtilles,blueberries"),
    ("avocado", "Avocado", "Avocat", "Fruit", "Fridge", "piece", "🥑", "avocats"),
    ("raspberry", "Raspberry", "Framboise", "Fruit", "Fridge", "g", "", "framboises"),
    ("clementine", "Clementine", "Clémentine", "Fruit", "Fridge", "piece", "", "mandarine,clementines"),
    ("lime", "Lime", "Citron vert", "Fruit", "Fridge", "piece", "", "limes"),
    ("grapefruit", "Grapefruit", "Pamplemousse", "Fruit", "Fridge", "piece", "", ""),
    ("apricot", "Apricot", "Abricot", "Fruit", "Fridge", "piece", "", "abricots"),
    ("carrot", "Carrot", "Carotte", "Vegetables", "Fridge", "piece", "🥕", "carottes"),
    ("tomato", "Tomato", "Tomate", "Vegetables", "Fridge", "piece", "🍅", "tomates"),
    ("potato", "Potato", "Pomme de terre", "Vegetables", "Pantry", "piece", "🥔", "pommes de terre,patate,patates"),
    ("onion", "Onion", "Oignon", "Vegetables", "Pantry", "piece", "🧅", "oignons"),
    ("garlic", "Garlic", "Ail", "Vegetables", "Pantry", "piece", "🧄", ""),
    ("broccoli", "Broccoli", "Brocoli", "Vegetables", "Fridge", "piece", "🥦", ""),
    ("cucumber", "Cucumber", "Concombre", "Vegetables", "Fridge", "piece", "🥒", "concombres"),
    ("bell-pepper", "Bell pepper", "Poivron", "Vegetables", "Fridge", "piece", "🫑", "poivrons"),
    ("eggplant", "Eggplant", "Aubergine", "Vegetables", "Fridge", "piece", "🍆", "aubergines"),
    ("corn", "Corn", "Maïs", "Vegetables", "Fridge", "piece", "🌽", "mais"),
    ("mushroom", "Mushroom", "Champignon", "Vegetables", "Fridge", "g", "🍄", "champignons"),
    ("lettuce", "Lettuce", "Laitue", "Vegetables", "Fridge", "piece", "🥬", "salade"),
    ("chili", "Chili", "Piment", "Vegetables", "Fridge", "piece", "🌶️", "chilli"),
    ("leek", "Leek", "Poireau", "Vegetables", "Fridge", "piece", "", "poireaux"),
    ("celery", "Celery", "Céleri", "Vegetables", "Fridge", "piece", "", "celeri"),
    ("zucchini", "Zucchini", "Courgette", "Vegetables", "Fridge", "piece", "", "courgettes"),
    ("spinach", "Spinach", "Épinards", "Vegetables", "Fridge", "g", "", "epinard"),
    ("cabbage", "Cabbage", "Chou", "Vegetables", "Fridge", "piece", "", ""),
    ("cauliflower", "Cauliflower", "Chou-fleur", "Vegetables", "Fridge", "piece", "", "chou fleur"),
    ("green-beans", "Green beans", "Haricots verts", "Vegetables", "Fridge", "g", "", "haricot vert"),
    ("peas", "Peas", "Petits pois", "Vegetables", "Freezer", "g", "", "petit pois"),
    ("radish", "Radish", "Radis", "Vegetables", "Fridge", "piece", "", ""),
    ("pumpkin", "Pumpkin", "Potiron", "Vegetables", "Pantry", "piece", "", "citrouille"),
    ("sweet-potato", "Sweet potato", "Patate douce", "Vegetables", "Pantry", "piece", "", "patates douces"),
    ("ginger", "Ginger", "Gingembre", "Vegetables", "Pantry", "g", "", ""),
    ("milk", "Milk", "Lait", "Dairy", "Fridge", "litre", "🥛", ""),
    ("butter", "Butter", "Beurre", "Dairy", "Fridge", "g", "🧈", ""),
    ("emmental", "Emmental", "Emmental", "Dairy", "Fridge", "g", "🧀", "emmental cheese"),
    ("yogurt", "Yogurt", "Yaourt", "Dairy", "Fridge", "g", "", "yoghurt,yaourts"),
    ("creme-fraiche", "Crème fraîche", "Crème fraîche", "Dairy", "Fridge", "g", "", "creme fraiche"),
    ("cream", "Single cream", "Crème liquide", "Dairy", "Fridge", "ml", "", "creme,cream"),
    ("mozzarella", "Mozzarella", "Mozzarella", "Dairy", "Fridge", "g", "", ""),
    ("cheddar", "Cheddar", "Cheddar", "Dairy", "Fridge", "g", "", ""),
    ("brie", "Brie", "Brie", "Dairy", "Fridge", "g", "", ""),
    ("camembert", "Camembert", "Camembert", "Dairy", "Fridge", "g", "", ""),
    ("goat-cheese", "Goat cheese", "Chèvre", "Dairy", "Fridge", "g", "", "chevre,chevre cheese"),
    ("parmesan", "Parmesan", "Parmesan", "Dairy", "Fridge", "g", "", "parmesan cheese"),
    ("eggs", "Eggs", "Œufs", "Eggs", "Fridge", "dozen", "🥚", "egg,oeuf,oeufs"),
    ("chicken", "Chicken", "Poulet", "Meat", "Fridge", "g", "🍗", ""),
    ("beef-steak", "Beef steak", "Steak de bœuf", "Meat", "Fridge", "g", "🥩", "beef,boeuf,steak"),
    ("bacon", "Bacon", "Bacon", "Meat", "Fridge", "g", "🥓", ""),
    ("pork", "Pork chop", "Côte de porc", "Meat", "Fridge", "g", "", "porc,pork"),
    ("ham", "Ham", "Jambon", "Meat", "Fridge", "g", "", ""),
    ("ground-beef", "Ground beef", "Viande hachée", "Meat", "Fridge", "g", "", "boeuf hache,mince"),
    ("sausage", "Sausage", "Saucisse", "Meat", "Fridge", "g", "", "saucisses"),
    ("chorizo", "Chorizo", "Chorizo", "Meat", "Fridge", "g", "", ""),
    ("lardons", "Lardons", "Lardons", "Meat", "Fridge", "g", "", "lardon"),
    ("shrimp", "Shrimp", "Crevettes", "Fish", "Fridge", "g", "🦐", "crevette,prawns"),
    ("salmon", "Salmon", "Saumon", "Fish", "Fridge", "g", "", ""),
    ("tuna", "Tuna", "Thon", "Fish", "Fridge", "g", "", ""),
    ("cod", "Cod", "Cabillaud", "Fish", "Fridge", "g", "", ""),
    ("sardines", "Sardines", "Sardines", "Fish", "Pantry", "pack", "", "sardine"),
    ("bread", "Bread", "Pain", "Bakery", "Pantry", "piece", "🍞", ""),
    ("baguette", "Baguette", "Baguette", "Bakery", "Pantry", "piece", "🥖", ""),
    ("croissant", "Croissant", "Croissant", "Bakery", "Pantry", "piece", "🥐", ""),
    ("bagel", "Bagel", "Bagel", "Bakery", "Pantry", "piece", "🥯", ""),
    ("sliced-bread", "Sliced bread", "Pain de mie", "Bakery", "Pantry", "pack", "", "pain de mie"),
    ("wholemeal", "Wholemeal bread", "Pain complet", "Bakery", "Pantry", "piece", "", "pain complet,whole wheat"),
    ("brioche", "Brioche", "Brioche", "Bakery", "Pantry", "piece", "", ""),
    ("rice", "Rice", "Riz", "Pantry", "Pantry", "g", "🍚", ""),
    ("spaghetti", "Spaghetti", "Spaghetti", "Pantry", "Pantry", "g", "🍝", "pates,pasta"),
    ("honey", "Honey", "Miel", "Pantry", "Pantry", "g", "🍯", ""),
    ("salt", "Salt", "Sel", "Pantry", "Pantry", "g", "🧂", ""),
    ("peanuts", "Peanuts", "Cacahuètes", "Pantry", "Pantry", "g", "🥜", "cacahuete,peanut"),
    ("chocolate", "Chocolate", "Chocolat", "Pantry", "Pantry", "g", "🍫", ""),
    ("cookies", "Cookies", "Biscuits", "Pantry", "Pantry", "pack", "🍪", "biscuit"),
    ("olives", "Olives", "Olives", "Pantry", "Pantry", "g", "🫒", "olive"),
    ("flour", "Flour", "Farine", "Pantry", "Pantry", "g", "", ""),
    ("sugar", "Sugar", "Sucre", "Pantry", "Pantry", "g", "", ""),
    ("oats", "Oats", "Flocons d'avoine", "Pantry", "Pantry", "g", "", "flocons d avoine,porridge"),
    ("cereal", "Breakfast cereal", "Céréales", "Pantry", "Pantry", "pack", "", "cereales"),
    ("lentils", "Lentils", "Lentilles", "Pantry", "Pantry", "g", "", "lentille"),
    ("chickpeas", "Chickpeas", "Pois chiches", "Pantry", "Pantry", "g", "", "pois chiche"),
    ("white-beans", "White beans", "Haricots blancs", "Pantry", "Pantry", "g", "", "haricots"),
    ("canned-tomatoes", "Canned tomatoes", "Tomates pelées", "Pantry", "Pantry", "pack", "", "tomates pelees"),
    ("tomato-sauce", "Tomato sauce", "Sauce tomate", "Pantry", "Pantry", "g", "", ""),
    ("olive-oil", "Olive oil", "Huile d'olive", "Pantry", "Pantry", "ml", "", "huile d olive"),
    ("vinegar", "Vinegar", "Vinaigre", "Pantry", "Pantry", "ml", "", ""),
    ("mustard", "Mustard", "Moutarde", "Pantry", "Pantry", "g", "", ""),
    ("mayonnaise", "Mayonnaise", "Mayonnaise", "Pantry", "Fridge", "g", "", "mayo"),
    ("ketchup", "Ketchup", "Ketchup", "Pantry", "Fridge", "g", "", ""),
    ("jam", "Jam", "Confiture", "Pantry", "Pantry", "g", "", ""),
    ("peanut-butter", "Peanut butter", "Beurre de cacahuète", "Pantry", "Pantry", "g", "", "beurre de cacahuete"),
    ("almonds", "Almonds", "Amandes", "Pantry", "Pantry", "g", "", "amande"),
    ("couscous", "Couscous", "Couscous", "Pantry", "Pantry", "g", "", ""),
    ("stock", "Stock cube", "Bouillon", "Pantry", "Pantry", "pack", "", "bouillon cube"),
    ("black-pepper", "Black pepper", "Poivre", "Spices", "Pantry", "g", "", "poivre"),
    ("paprika", "Paprika", "Paprika", "Spices", "Pantry", "g", "", ""),
    ("cumin", "Cumin", "Cumin", "Spices", "Pantry", "g", "", ""),
    ("curry", "Curry powder", "Curry", "Spices", "Pantry", "g", "", ""),
    ("basil", "Basil", "Basilic", "Spices", "Fridge", "g", "", ""),
    ("herbes", "Herbes de Provence", "Herbes de Provence", "Spices", "Pantry", "g", "", "herbes de provence"),
    ("ice-cream", "Ice cream", "Glace", "Frozen", "Freezer", "litre", "🍨", "glace"),
    ("fries", "Fries", "Frites", "Frozen", "Freezer", "g", "🍟", ""),
    ("pizza", "Pizza", "Pizza", "Frozen", "Freezer", "piece", "🍕", ""),
    ("coffee", "Coffee", "Café", "Drinks", "Pantry", "g", "☕", "cafe"),
    ("tea", "Tea", "Thé", "Drinks", "Pantry", "g", "🍵", "the"),
    ("water", "Water", "Eau", "Drinks", "Pantry", "litre", "💧", ""),
    ("wine", "Wine", "Vin", "Drinks", "Pantry", "piece", "🍷", ""),
    ("beer", "Beer", "Bière", "Drinks", "Pantry", "piece", "🍺", "biere"),
    ("orange-juice", "Orange juice", "Jus d'orange", "Drinks", "Fridge", "litre", "", "jus d orange"),
    ("apple-juice", "Apple juice", "Jus de pomme", "Drinks", "Fridge", "litre", "", "jus de pomme"),
    ("cola", "Cola", "Cola", "Drinks", "Pantry", "litre", "", ""),
    ("sparkling-water", "Sparkling water", "Eau gazeuse", "Drinks", "Pantry", "litre", "", "eau petillante"),
]


def ellipse(cx, cy, rx, ry):
    k = 0.5522847498
    ox, oy = rx * k, ry * k
    return (
        f"M{cx-rx:.2f},{cy:.2f} "
        f"C{cx-rx:.2f},{cy-oy:.2f} {cx-ox:.2f},{cy-ry:.2f} {cx:.2f},{cy-ry:.2f} "
        f"C{cx+ox:.2f},{cy-ry:.2f} {cx+rx:.2f},{cy-oy:.2f} {cx+rx:.2f},{cy:.2f} "
        f"C{cx+rx:.2f},{cy+oy:.2f} {cx+ox:.2f},{cy+ry:.2f} {cx:.2f},{cy+ry:.2f} "
        f"C{cx-ox:.2f},{cy+ry:.2f} {cx-rx:.2f},{cy+oy:.2f} {cx-rx:.2f},{cy:.2f} Z"
    )


def rrect(x, y, w, h, r):
    r = min(r, w / 2, h / 2)
    return (
        f"M{x+r:.2f},{y:.2f} H{x+w-r:.2f} "
        f"A{r:.2f},{r:.2f} 0 0 1 {x+w:.2f},{y+r:.2f} "
        f"V{y+h-r:.2f} A{r:.2f},{r:.2f} 0 0 1 {x+w-r:.2f},{y+h:.2f} "
        f"H{x+r:.2f} A{r:.2f},{r:.2f} 0 0 1 {x:.2f},{y+h-r:.2f} "
        f"V{y+r:.2f} A{r:.2f},{r:.2f} 0 0 1 {x+r:.2f},{y:.2f} Z"
    )


def poly(pts):
    (x0, y0), *rest = pts
    d = f"M{x0:.2f},{y0:.2f}"
    for x, y in rest:
        d += f" L{x:.2f},{y:.2f}"
    return d + " Z"


def arc_band(cx, cy, r_in, r_out, a0, a1, steps=14):
    def pt(r, a):
        rad = math.radians(a)
        return (cx + r * math.cos(rad), cy + r * math.sin(rad))

    pts = [pt(r_out, a0 + (a1 - a0) * i / steps) for i in range(steps + 1)]
    pts += [pt(r_in, a1 + (a0 - a1) * i / steps) for i in range(steps + 1)]
    return poly(pts)


def leaf(cx, cy, w, h):
    return (
        f"M{cx:.2f},{cy-h/2:.2f} "
        f"C{cx+w/2:.2f},{cy-h/5:.2f} {cx+w/2:.2f},{cy+h/5:.2f} {cx:.2f},{cy+h/2:.2f} "
        f"C{cx-w/2:.2f},{cy+h/5:.2f} {cx-w/2:.2f},{cy-h/5:.2f} {cx:.2f},{cy-h/2:.2f} Z"
    )


class Icon:
    def __init__(self):
        self.nodes = []

    def p(self, color, d, fill="nonzero"):
        self.nodes.append(("path", color, d, fill))

    def e(self, color, cx, cy, rx, ry):
        self.p(color, ellipse(cx, cy, rx, ry))

    def r(self, color, x, y, w, h, rad=2):
        self.p(color, rrect(x, y, w, h, rad))

    def g(self, rot, px, py, build):
        sub = Icon()
        build(sub)
        self.nodes.append(("group", rot, px, py, sub.nodes))


def ring(icon, color, cx, cy, r_out, r_in):
    icon.p(color, ellipse(cx, cy, r_out, r_out) + ellipse(cx, cy, r_in, r_in), "evenOdd")


# --- drawers -----------------------------------------------------------------

def raspberry(ic: Icon):
    green, red, hole = "#2E7D32", "#D32F2F", "#7A1515"
    ic.p(green, leaf(24, 10, 16, 10))
    ic.e("#1B5E20", 24, 12, 2, 1.2)
    for x, y, r in [(24, 18, 4.2), (17, 24, 4.4), (31, 24, 4.4), (14, 31, 4.2), (24, 32, 4.6), (34, 31, 4.2), (24, 38, 3.6)]:
        ic.e(red, x, y, r, r)
    ic.e(hole, 24, 17, 1.6, 1.6)


def clementine(ic: Icon):
    ic.e("#F28C28", 22, 27, 12, 12)
    ic.e("#FFD18A", 17, 22, 3, 2)
    ic.p("#E36B12", arc_band(34, 26, 3, 6, 200, 430))
    ic.p("#3E8F4A", leaf(30, 12, 12, 8))
    ic.r("#6B4A1B", 21, 14, 2, 5, 1)


def lime(ic: Icon):
    ic.e("#7CB342", 24, 26, 11, 14)
    ic.e("#C5E17A", 18, 20, 3, 4)
    ic.e("#558B2F", 24, 12, 2.2, 2.2)
    ic.r("#33691E", 23, 8, 2, 5, 1)


def grapefruit(ic: Icon):
    # Cut face: thick rind and eight pink segments. No spokes that read as a letter.
    ic.e("#F6C445", 24, 24, 16, 16)
    ic.e("#FFF8E1", 24, 24, 13, 13)
    for i in range(8):
        start = i * 45 - 16
        ic.p("#F48FB1", arc_band(24, 24, 3.2, 12.4, start, start + 30, steps=8))
    ic.e("#FFFFFF", 24, 24, 3.2, 3.2)


def apricot(ic: Icon):
    # Two halves and a stone, so it is not a plain orange disc.
    ic.e("#F4A259", 15, 26, 9, 11)
    ic.e("#FFCC80", 15, 26, 6, 8)
    ic.e("#6D4C41", 15, 26, 2.4, 3.2)
    ic.e("#F4A259", 31, 26, 9, 11)
    ic.e("#FFE0B2", 28, 21, 2.2, 1.6)
    ic.e("#8D6E63", 31, 14, 1.6, 1.4)


def leek(ic: Icon):
    ic.p("#3E8F4A", poly([(24, 4), (30, 28), (24, 24), (18, 28)]))
    ic.p("#2E7D32", poly([(16, 8), (22, 30), (14, 26)]))
    ic.p("#66BB6A", poly([(32, 8), (26, 30), (34, 26)]))
    ic.e("#F7F3E8", 24, 36, 7, 8)
    ic.e("#E7E1D2", 24, 40, 5, 4)
    ic.r("#C5D6B0", 20, 28, 8, 6, 2)


def celery(ic: Icon):
    ic.r("#DCECC4", 10, 16, 7, 26, 3)
    ic.r("#C5E1A5", 20, 14, 8, 28, 3)
    ic.r("#E8F5D6", 30, 16, 7, 26, 3)
    ic.p("#7CB342", leaf(13, 10, 8, 12))
    ic.p("#689F38", leaf(24, 8, 10, 14))
    ic.p("#9CCC65", leaf(34, 10, 8, 12))


def zucchini(ic: Icon):
    ic.r("#2E7D32", 6, 16, 36, 16, 8)
    ic.r("#81C784", 10, 20, 26, 3, 1.5)
    ic.e("#E8F5E9", 8, 24, 4, 6)
    ic.e("#1B5E20", 40, 24, 3, 5)


def spinach(ic: Icon):
    spots = [(24, 16, 0), (14, 24, -30), (34, 24, 30), (18, 34, -10), (30, 34, 12)]
    for x, y, rot in spots:
        ic.g(rot, x, y, lambda s, x=x, y=y: s.p("#1B5E20", leaf(x, y, 12, 16)))
        ic.r("#A5D6A7", x - 0.6, y - 6, 1.2, 12, 0.5)
    ic.p("#33691E", poly([(24, 40), (22, 44), (26, 44)]))


def cabbage(ic: Icon):
    ic.e("#66BB6A", 24, 28, 15, 13)
    ic.e("#A5D6A7", 16, 30, 9, 8)
    ic.e("#C8E6C9", 32, 26, 8, 9)
    ic.e("#E8F5E9", 24, 24, 8, 7)
    ic.e("#81C784", 24, 32, 6, 4)
    ic.r("#2E7D32", 22, 9, 4, 7, 2)


def cauliflower(ic: Icon):
    ic.p("#7CB342", leaf(12, 34, 14, 16))
    ic.p("#8BC34A", leaf(36, 34, 14, 16))
    for x, y, r in [(24, 22, 7), (16, 26, 6), (32, 26, 6), (20, 16, 5), (28, 16, 5), (24, 30, 5)]:
        ic.e("#FFFEFB", x, y, r, r)
        ic.e("#F0EDE4", x - 1.5, y - 1.5, r * 0.35, r * 0.35)


def green_beans(ic: Icon):
    for i, rot in enumerate((-28, 0, 26)):
        ic.g(rot, 24, 24, lambda s, i=i: s.r("#43A047", 20, 8 + i, 7, 30, 3))
        ic.g(rot, 24, 24, lambda s, i=i: s.r("#C8E6C9", 22.4, 12 + i, 2, 22, 1))


def peas(ic: Icon):
    ic.p("#66BB6A", poly([(8, 30), (16, 16), (40, 14), (42, 22), (18, 26), (14, 36)]))
    ic.p("#A5D6A7", poly([(14, 32), (20, 24), (40, 20), (38, 26), (20, 30)]))
    for x in (22, 28, 34):
        ic.e("#2E7D32", x, 23, 3.2, 3.2)
        ic.e("#C8E6C9", x - 1, 22, 1, 1)


def radish(ic: Icon):
    ic.p("#43A047", leaf(16, 12, 10, 14))
    ic.p("#66BB6A", leaf(28, 10, 12, 16))
    ic.e("#E53935", 24, 28, 10, 12)
    ic.e("#FFCDD2", 19, 24, 2.4, 3)
    ic.p("#FFFEFB", poly([(24, 36), (20, 40), (28, 40), (24, 44)]))


def pumpkin(ic: Icon):
    ic.e("#EF6C00", 24, 27, 15, 13)
    ic.e("#E65100", 24, 27, 5, 13)
    ic.e("#FB8C00", 15, 27, 4, 12)
    ic.e("#FB8C00", 33, 27, 4, 12)
    ic.r("#6D4C41", 22, 8, 4, 8, 1.5)
    ic.p("#5D4037", poly([(26, 10), (32, 8), (30, 13)]))


def sweet_potato(ic: Icon):
    ic.p("#E65100", poly([(6, 28), (14, 16), (30, 14), (42, 22), (38, 32), (22, 38), (8, 34)]))
    ic.p("#FF8A65", poly([(12, 24), (20, 18), (28, 20), (18, 28)]))
    ic.e("#BF360C", 10, 30, 2, 3)


def ginger(ic: Icon):
    ic.e("#E6C48A", 20, 28, 10, 8)
    ic.e("#D7B074", 30, 20, 8, 7)
    ic.e("#F0D7A8", 32, 32, 7, 6)
    ic.e("#C4A06A", 12, 20, 5, 4)
    ic.e("#EFE0C4", 18, 24, 2, 1.4)


def yogurt(ic: Icon):
    ic.p("#F48FB1", poly([(14, 14), (34, 14), (32, 18), (16, 18)]))
    ic.p("#FFFEFB", poly([(16, 18), (32, 18), (30, 40), (18, 40)]))
    ic.e("#E57373", 24, 28, 3.2, 3.2)
    ic.e("#F8BBD0", 23, 27, 1, 1)
    ic.r("#AD1457", 20, 12, 8, 3, 1)


def creme_fraiche(ic: Icon):
    ic.e("#90CAF9", 24, 26, 16, 12)
    ic.e("#FFFEFB", 24, 26, 13, 9)
    ic.e("#E3F2FD", 24, 22, 7, 3)
    ic.p("#1565C0", arc_band(24, 26, 11, 13.5, 200, 340))


def cream(ic: Icon):
    ic.p("#FFFEFB", poly([(16, 16), (20, 10), (28, 10), (32, 16), (32, 40), (16, 40)]))
    ic.p("#BBDEFB", poly([(16, 16), (20, 10), (24, 16)]))
    ic.p("#E3F2FD", poly([(24, 16), (28, 10), (32, 16)]))
    ic.r("#1E88E5", 16, 24, 16, 6, 0)
    ic.r("#90CAF9", 20, 33, 8, 3, 1)


def mozzarella(ic: Icon):
    for x, y, r in [(18, 30, 8), (30, 28, 7), (24, 16, 6)]:
        ic.e("#E0E0E0", x + 1, y + 1, r, r)
        ic.e("#FFFEFB", x, y, r, r)
        ic.e("#F5F5F5", x - 2, y - 2, r * 0.28, r * 0.28)


def cheddar(ic: Icon):
    ic.p("#FB8C00", poly([(8, 18), (30, 18), (30, 36), (8, 36)]))
    ic.p("#F57C00", poly([(30, 18), (40, 24), (40, 40), (30, 36)]))
    ic.p("#FFE0B2", poly([(8, 18), (30, 18), (40, 24), (16, 24)]))
    ic.r("#E65100", 14, 24, 8, 2, 0)


def brie(ic: Icon):
    ic.e("#FFF8E1", 22, 30, 14, 8)
    ic.e("#FFFEFB", 22, 27, 14, 6)
    ic.e("#FFE082", 22, 27, 8, 3)
    ic.p("#FFE082", poly([(30, 22), (42, 30), (32, 34)]))
    ic.p("#FFF8E1", poly([(32, 24), (40, 30), (34, 32)]))


def camembert(ic: Icon):
    ic.e("#A1887F", 24, 34, 14, 6)
    ic.r("#8D6E63", 10, 20, 28, 14, 2)
    ic.e("#D7CCC8", 24, 20, 14, 6)
    ic.e("#EFEBE9", 24, 19, 10, 4)
    ic.r("#FFFEFB", 18, 24, 12, 7, 1)
    ic.e("#C62828", 24, 27, 2, 2)


def goat_cheese(ic: Icon):
    ic.e("#B0BEC5", 12, 26, 6, 8)
    ic.e("#B0BEC5", 36, 26, 6, 8)
    ic.r("#FFFEFB", 12, 18, 24, 16, 2)
    ic.e("#FFFEFB", 12, 26, 6, 8)
    ic.e("#FFFEFB", 36, 26, 6, 8)
    ic.r("#CFD8DC", 22, 18, 4, 16, 0)
    ic.e("#ECEFF1", 16, 24, 2, 1.2)


def parmesan(ic: Icon):
    ic.p("#FFE082", poly([(8, 40), (34, 10), (42, 16), (18, 44)]))
    ic.p("#8D6E63", poly([(34, 10), (42, 16), (40, 20), (32, 14)]))
    ic.p("#FFF8E1", poly([(14, 36), (30, 18), (34, 22), (18, 40)]))
    ic.e("#FFD54F", 20, 32, 1.2, 1)
    ic.e("#FFD54F", 24, 28, 1, 1)
    ic.e("#FFD54F", 26, 34, 1, 1)


def pork(ic: Icon):
    ic.p("#F48FB1", poly([(10, 16), (30, 12), (38, 22), (34, 36), (16, 38), (8, 26)]))
    ic.e("#FFFEFB", 14, 18, 5, 5)
    ic.e("#F8BBD0", 14, 18, 2.4, 2.4)
    ic.r("#FFFEFB", 12, 18, 3, 12, 1)
    ic.e("#FCE4EC", 28, 22, 3, 2)


def ham(ic: Icon):
    ic.e("#F48FB1", 24, 34, 14, 6)
    ic.e("#F8BBD0", 24, 28, 13, 5.5)
    ic.e("#FCE4EC", 24, 22, 12, 5)
    ic.e("#FFFEFB", 16, 22, 3, 4)
    ic.e("#FFFEFB", 16, 28, 3, 4.5)
    ic.r("#E57373", 22, 20, 10, 2, 1)


def ground_beef(ic: Icon):
    blobs = [(18, 30, 7), (28, 32, 8), (24, 22, 7), (14, 22, 5), (34, 22, 6), (22, 16, 4), (32, 16, 4), (16, 34, 4)]
    for x, y, r in blobs:
        ic.e("#B71C1C", x, y, r, r * 0.86)
        ic.e("#E57373", x - 1.4, y - 1.2, r * 0.28, r * 0.22)


def sausage(ic: Icon):
    ic.g(-18, 24, 24, lambda s: s.r("#F48FB1", 6, 20, 12, 8, 4))
    ic.r("#F48FB1", 18, 20, 12, 8, 4)
    ic.g(16, 24, 24, lambda s: s.r("#F48FB1", 30, 20, 12, 8, 4))
    ic.e("#C2185B", 17, 24, 2, 2)
    ic.e("#C2185B", 31, 24, 2, 2)
    ic.e("#FCE4EC", 12, 22, 1.4, 1)


def chorizo(ic: Icon):
    ic.g(-28, 24, 24, lambda s: s.r("#C62828", 8, 18, 32, 11, 5.5))
    ic.g(-28, 24, 24, lambda s: s.e("#FFCDD2", 16, 23, 1.3, 0.9))
    ic.g(-28, 24, 24, lambda s: s.e("#FFEBEE", 24, 22, 1.4, 0.9))
    ic.g(-28, 24, 24, lambda s: s.e("#FFCDD2", 32, 24, 1.2, 0.8))
    ic.g(-28, 24, 24, lambda s: s.e("#FFEBEE", 28, 26, 1.1, 0.7))


def lardons(ic: Icon):
    spots = [(10, 14), (22, 12), (34, 16), (14, 26), (26, 28), (36, 30)]
    for x, y in spots:
        ic.r("#F48FB1", x, y, 10, 7, 1.5)
        ic.r("#FFFEFB", x, y, 3, 7, 1)


def salmon(ic: Icon):
    ic.p("#FF8A65", poly([(6, 30), (14, 14), (40, 18), (42, 28), (16, 36)]))
    ic.g(-20, 24, 24, lambda s: s.r("#FFFEFB", 16, 18, 16, 1.6, 0.6))
    ic.g(-20, 24, 24, lambda s: s.r("#FFFEFB", 18, 24, 16, 1.6, 0.6))
    ic.g(-20, 24, 24, lambda s: s.r("#FFFEFB", 14, 30, 14, 1.6, 0.6))


def tuna(ic: Icon):
    ic.e("#6D1A26", 24, 24, 15, 15)
    ic.e("#F3D5C4", 24, 24, 11, 11)
    ic.e("#8E2432", 24, 24, 7, 7)
    ic.e("#FFCDD2", 18, 18, 2, 1.4)


def cod(ic: Icon):
    ic.p("#ECEFF1", poly([(8, 30), (16, 14), (42, 18), (40, 32), (18, 36)]))
    ic.p("#90A4AE", poly([(10, 32), (18, 36), (40, 32), (38, 28), (16, 30)]))
    ic.e("#FFFEFB", 20, 22, 4, 2)


def sardines(ic: Icon):
    for y, color in ((14, "#B0BEC5"), (24, "#90A4AE"), (34, "#CFD8DC")):
        ic.e(color, 24, y, 12, 4)
        ic.p(color, poly([(10, y), (4, y - 3.5), (4, y + 3.5)]))
        ic.e("#263238", 30, y - 1, 1, 1)
        ic.e("#FFFEFB", 22, y - 1.2, 2, 0.6)


def sliced_bread(ic: Icon):
    ic.p("#C48A4A", poly([(10, 34), (12, 18), (24, 10), (36, 18), (38, 34), (10, 34)]))
    ic.p("#FFF8E1", poly([(14, 34), (16, 20), (24, 15), (32, 20), (34, 34)]))
    ic.r("#E0C090", 14, 30, 20, 8, 1)
    ic.r("#A9743A", 12, 36, 24, 4, 1)


def wholemeal(ic: Icon):
    ic.p("#8D6E63", poly([(10, 34), (12, 18), (24, 10), (36, 18), (38, 34), (10, 34)]))
    ic.p("#D7B48A", poly([(14, 34), (16, 20), (24, 15), (32, 20), (34, 34)]))
    ic.r("#B08968", 14, 30, 20, 8, 1)
    ic.e("#A9743A", 20, 24, 1, 1)
    ic.e("#A9743A", 28, 26, 1, 1)
    ic.r("#6D4C41", 12, 36, 24, 4, 1)


def brioche(ic: Icon):
    ic.e("#F4C56A", 24, 30, 14, 10)
    ic.e("#FFE082", 24, 16, 6, 6)
    ic.e("#FFF3C4", 20, 26, 3, 2)
    ic.r("#E0A84A", 22, 21, 4, 4, 1)


def flour(ic: Icon):
    ic.p("#F6F1E4", poly([(16, 22), (20, 16), (30, 16), (34, 22), (36, 42), (14, 42)]))
    ic.p("#E6D8B8", poly([(20, 16), (24, 12), (28, 16)]))
    ic.r("#C4A574", 21, 20, 8, 2, 1)
    ic.r("#8D6E63", 23.2, 18, 1.6, 16, 0.6)
    ic.e("#F2C14E", 18, 14, 2.4, 4)
    ic.e("#F2C14E", 24, 10, 2.6, 4.4)
    ic.e("#F2C14E", 30, 14, 2.4, 4)
    ic.e("#C48A3A", 24, 16, 1.4, 2)
    ic.p("#7CB342", leaf(16, 20, 7, 6))
    ic.p("#7CB342", leaf(32, 20, 7, 6))


def sugar(ic: Icon):
    def cube(s, x, y):
        s.p("#FFFEFB", poly([(x, y), (x + 10, y), (x + 10, y + 10), (x, y + 10)]))
        s.p("#F5F5F5", poly([(x + 10, y), (x + 14, y - 4), (x + 14, y + 6), (x + 10, y + 10)]))
        s.p("#E0E0E0", poly([(x, y), (x + 4, y - 4), (x + 14, y - 4), (x + 10, y)]))
    cube(ic, 8, 26)
    cube(ic, 22, 26)
    cube(ic, 15, 12)


def oats(ic: Icon):
    ic.p("#90A4AE", poly([(8, 26), (12, 40), (36, 40), (40, 26)]))
    ic.e("#ECEFF1", 24, 26, 16, 5)
    for x, y, rot in [(16, 22, -20), (24, 20, 10), (32, 23, -8), (20, 16, 16), (28, 15, -14)]:
        ic.g(rot, x, y, lambda s, x=x, y=y: s.e("#E6C48A", x, y, 4, 2))


def cereal(ic: Icon):
    ic.p("#90A4AE", poly([(6, 28), (10, 42), (30, 42), (34, 28)]))
    ic.e("#ECEFF1", 20, 28, 14, 4)
    for x, y in [(14, 24), (22, 22), (28, 25), (18, 18)]:
        ring(ic, "#F9A825", x, y, 3.2, 1.5)
    ic.e("#FFFEFB", 20, 30, 6, 1.5)


def lentils(ic: Icon):
    spots = [(12, 30), (20, 26), (28, 30), (36, 28), (16, 20), (24, 18), (32, 20), (24, 34), (30, 14), (18, 14)]
    for x, y in spots:
        ic.e("#BF6B2A", x, y, 4.2, 2.6)
        ic.e("#E09A55", x - 1, y - 0.6, 1.2, 0.7)


def chickpeas(ic: Icon):
    for x, y, r in [(16, 30, 6), (28, 32, 6.5), (24, 20, 6), (34, 20, 5), (14, 18, 4.5)]:
        ic.e("#E6D3A1", x, y, r, r * 0.92)
        ic.p("#C4A574", poly([(x + r * 0.4, y), (x + r, y - r * 0.2), (x + r * 0.7, y + r * 0.3)]))
        ic.e("#F6E7C1", x - r * 0.3, y - r * 0.3, r * 0.22, r * 0.16)


def white_beans(ic: Icon):
    beans = [(14, 28, -20), (26, 30, 15), (34, 20, -10), (18, 16, 20), (30, 14, -25)]
    for x, y, rot in beans:
        ic.g(rot, x, y, lambda s, x=x, y=y: s.e("#FFFEFB", x, y, 7, 4))
        ic.g(rot, x, y, lambda s, x=x, y=y: s.e("#E0E0E0", x + 1, y, 2, 2.4))


def canned_tomatoes(ic: Icon):
    ic.e("#CFD8DC", 24, 36, 12, 5)
    ic.r("#ECEFF1", 12, 14, 24, 22, 1)
    ic.e("#B0BEC5", 24, 14, 12, 5)
    ic.r("#E53935", 12, 20, 24, 10, 0)
    ic.e("#C62828", 24, 25, 3.4, 3.4)
    ic.p("#2E7D32", leaf(29, 22, 6, 5))


def tomato_sauce(ic: Icon):
    ic.r("#C62828", 16, 16, 16, 22, 3)
    ic.p("#FFCDD2", poly([(18, 18), (22, 18), (20, 28)]))
    ic.r("#2E7D32", 18, 10, 12, 7, 2)
    ic.e("#81C784", 24, 12, 3, 2)
    ic.r("#E0E0E0", 20, 36, 8, 3, 1)


def olive_oil(ic: Icon):
    ic.p("#2E7D32", poly([(20, 8), (28, 8), (30, 16), (34, 22), (34, 40), (14, 40), (14, 22), (18, 16)]))
    ic.r("#1B5E20", 20, 6, 8, 4, 1)
    ic.p("#C0CA33", poly([(18, 24), (22, 20), (24, 30), (18, 34)]))
    ic.e("#AED581", 22, 28, 2, 3)


def vinegar(ic: Icon):
    ic.p("#ECEFF1", poly([(20, 6), (28, 6), (27, 14), (34, 20), (34, 42), (14, 42), (14, 20), (21, 14)]))
    ic.p("#E6A23C", poly([(16, 26), (32, 26), (32, 40), (16, 40)]))
    ic.r("#B0BEC5", 20, 4, 8, 4, 1)
    ic.e("#FFE082", 22, 32, 2, 3)


def mustard(ic: Icon):
    ic.r("#F9A825", 14, 18, 20, 20, 4)
    ic.r("#F57F17", 14, 14, 20, 6, 2)
    ic.e("#FFF59D", 24, 28, 5, 4)
    ic.e("#FBC02D", 22, 26, 1.4, 1)


def mayonnaise(ic: Icon):
    ic.r("#FFFEFB", 14, 16, 20, 24, 4)
    ic.r("#CFD8DC", 14, 12, 20, 6, 2)
    ic.e("#FFF8E1", 24, 28, 5, 4)
    ic.p("#FFE082", arc_band(24, 28, 2, 4, 20, 200))


def ketchup(ic: Icon):
    ic.p("#D32F2F", poly([(20, 8), (28, 8), (30, 14), (32, 18), (32, 40), (16, 40), (16, 18), (18, 14)]))
    ic.r("#B71C1C", 20, 5, 8, 4, 1)
    ic.e("#FFFEFB", 24, 28, 5, 6)
    ic.e("#EF9A9A", 24, 28, 2, 2.4)


def jam(ic: Icon):
    ic.r("#C62828", 15, 18, 18, 20, 3)
    ic.e("#FFCDD2", 20, 24, 2, 3)
    for i, color in enumerate(["#C62828", "#FFFEFB"] * 4):
        ic.r(color, 14 + i * 2.6, 12, 2.6, 6, 0)
    ic.r("#B0BEC5", 20, 36, 8, 3, 1)


def peanut_butter(ic: Icon):
    ic.r("#A9743A", 14, 18, 20, 20, 4)
    ic.r("#D7B48A", 14, 13, 20, 7, 2)
    ic.e("#E6C48A", 24, 28, 4, 3)
    ic.p("#8D6E63", poly([(22, 26), (28, 24), (26, 30)]))
    ic.e("#6D4C41", 20, 30, 1.2, 1.6)


def almonds(ic: Icon):
    for x, y, rot in [(16, 30, -25), (26, 28, 10), (32, 16, -15)]:
        ic.g(rot, x, y, lambda s, x=x, y=y: s.p("#E6C48A", leaf(x, y, 10, 16)))
        ic.g(rot, x, y, lambda s, x=x, y=y: s.r("#A9743A", x - 0.5, y - 5, 1, 10, 0.4))


def couscous(ic: Icon):
    ic.p("#90A4AE", poly([(8, 28), (14, 42), (34, 42), (40, 28)]))
    ic.e("#ECEFF1", 24, 28, 16, 4)
    import random
    rnd = random.Random(3)
    for _ in range(36):
        x = rnd.uniform(14, 34)
        y = rnd.uniform(16, 28)
        ic.e("#F9A825", x, y, 1.15, 1.15)


def stock(ic: Icon):
    ic.p("#C48A3A", poly([(12, 18), (32, 18), (36, 24), (36, 38), (12, 38)]))
    ic.p("#E6C15A", poly([(12, 18), (20, 12), (36, 12), (32, 18)]))
    ic.p("#FFE082", poly([(20, 12), (24, 8), (28, 12)]))
    ic.r("#8D6E63", 18, 26, 12, 6, 1)


def black_pepper(ic: Icon):
    ic.p("#263238", poly([(18, 6), (30, 6), (34, 14), (30, 18), (30, 34), (34, 40), (14, 40), (18, 34), (18, 18), (14, 14)]))
    ic.r("#B0BEC5", 18, 20, 12, 3, 0)
    ic.e("#ECEFF1", 24, 10, 2, 1.2)
    ic.e("#000000", 22, 30, 1.2, 1.2)
    ic.e("#000000", 27, 32, 1, 1)


def paprika(ic: Icon):
    ic.e("#D32F2F", 18, 24, 10, 7)
    ic.p("#B71C1C", poly([(26, 22), (42, 16), (42, 20), (28, 26)]))
    ic.e("#FFCDD2", 14, 22, 3, 2)
    ic.r("#C62828", 16, 30, 8, 2, 1)


def cumin(ic: Icon):
    seeds = [(12, 30, -20), (22, 28, 15), (32, 32, -8), (16, 18, 30), (26, 16, -16), (34, 20, 8), (24, 36, 4)]
    for x, y, rot in seeds:
        ic.g(rot, x, y, lambda s, x=x, y=y: s.e("#8D6E63", x, y, 5, 2.1))
        ic.g(rot, x, y, lambda s, x=x, y=y: s.r("#5D4037", x - 2, y - 0.4, 4, 0.8, 0.3))


def curry(ic: Icon):
    ic.e("#8D6E63", 24, 28, 14, 10)
    ic.e("#FFEE58", 24, 26, 11, 7)
    ic.e("#FBC02D", 20, 24, 3, 2)
    ic.r("#6D4C41", 22, 14, 4, 6, 1)


def basil(ic: Icon):
    ic.r("#2E7D32", 23, 16, 2, 26, 1)
    for x, y, w, h, rot in [
        (24, 14, 10, 12, 0),
        (16, 22, 12, 8, -40),
        (32, 22, 12, 8, 40),
        (16, 32, 12, 8, -20),
        (32, 32, 12, 8, 20),
    ]:
        ic.g(rot, x, y, lambda s, x=x, y=y, w=w, h=h: s.p("#43A047", leaf(x, y, w, h)))
        ic.g(rot, x, y, lambda s, x=x, y=y, h=h: s.r("#1B5E20", x - 0.4, y - h / 4, 0.8, h / 2, 0.3))


def herbes(ic: Icon):
    # A little bowl of mixed dried herbs, not a fresh sprig.
    ic.p("#8D6E63", poly([(8, 26), (14, 40), (34, 40), (40, 26)]))
    ic.e("#D7CCC8", 24, 26, 16, 5)
    flecks = [
        (16, 22, "#7CB342"), (22, 18, "#8D6E63"), (28, 20, "#AED581"),
        (34, 22, "#6D4C41"), (18, 16, "#9CCC65"), (26, 14, "#A1887F"),
        (32, 16, "#689F38"), (24, 22, "#C4A574"), (20, 24, "#558B2F"),
        (30, 24, "#795548"),
    ]
    for x, y, color in flecks:
        ic.e(color, x, y, 2.2, 1.3)


def orange_juice(ic: Icon):
    ic.p("#FB8C00", poly([(14, 12), (30, 12), (34, 40), (10, 40)]))
    ic.p("#FFE0B2", poly([(16, 14), (22, 14), (20, 26)]))
    # A wedge of orange on the rim, not a spoked wheel.
    ic.p("#F57C00", poly([(30, 16), (42, 10), (42, 22)]))
    ic.p("#FFE0B2", poly([(33, 16), (40, 12), (40, 18)]))
    ic.p("#E65100", poly([(30, 16), (42, 16), (42, 18), (32, 18)]))


def apple_juice(ic: Icon):
    ic.r("#F6E7C1", 14, 10, 20, 30, 3)
    ic.p("#C5E1A5", poly([(14, 10), (24, 4), (34, 10)]))
    ic.r("#AED581", 14, 18, 20, 12, 0)
    ic.e("#F9A825", 24, 24, 4, 4)
    ic.p("#558B2F", leaf(30, 14, 8, 6))


def cola(ic: Icon):
    ic.p("#4E342E", poly([(16, 12), (32, 12), (36, 40), (12, 40)]))
    ic.e("#D7CCC8", 24, 14, 8, 3)
    ic.r("#FFFEFB", 18, 20, 8, 6, 1)
    for x, y in [(20, 30), (26, 34), (30, 28), (22, 36)]:
        ic.e("#BCAAA4", x, y, 1.3, 1.3)
    ic.r("#FFFEFB", 16, 16, 6, 4, 1)


def sparkling_water(ic: Icon):
    ic.p("#90CAF9", ellipse(24, 28, 12, 14) + ellipse(24, 28, 9, 11), "evenOdd")
    ic.r("#BBDEFB", 20, 8, 8, 8, 2)
    ic.e("#E3F2FD", 24, 16, 3, 2)
    for x, y, r in [(20, 26, 1.4), (26, 30, 1.6), (22, 34, 1.2), (28, 24, 1.1)]:
        ic.e("#42A5F5", x, y, r, r)


DRAWERS = {
    "raspberry": raspberry,
    "clementine": clementine,
    "lime": lime,
    "grapefruit": grapefruit,
    "apricot": apricot,
    "leek": leek,
    "celery": celery,
    "zucchini": zucchini,
    "spinach": spinach,
    "cabbage": cabbage,
    "cauliflower": cauliflower,
    "green-beans": green_beans,
    "peas": peas,
    "radish": radish,
    "pumpkin": pumpkin,
    "sweet-potato": sweet_potato,
    "ginger": ginger,
    "yogurt": yogurt,
    "creme-fraiche": creme_fraiche,
    "cream": cream,
    "mozzarella": mozzarella,
    "cheddar": cheddar,
    "brie": brie,
    "camembert": camembert,
    "goat-cheese": goat_cheese,
    "parmesan": parmesan,
    "pork": pork,
    "ham": ham,
    "ground-beef": ground_beef,
    "sausage": sausage,
    "chorizo": chorizo,
    "lardons": lardons,
    "salmon": salmon,
    "tuna": tuna,
    "cod": cod,
    "sardines": sardines,
    "sliced-bread": sliced_bread,
    "wholemeal": wholemeal,
    "brioche": brioche,
    "flour": flour,
    "sugar": sugar,
    "oats": oats,
    "cereal": cereal,
    "lentils": lentils,
    "chickpeas": chickpeas,
    "white-beans": white_beans,
    "canned-tomatoes": canned_tomatoes,
    "tomato-sauce": tomato_sauce,
    "olive-oil": olive_oil,
    "vinegar": vinegar,
    "mustard": mustard,
    "mayonnaise": mayonnaise,
    "ketchup": ketchup,
    "jam": jam,
    "peanut-butter": peanut_butter,
    "almonds": almonds,
    "couscous": couscous,
    "stock": stock,
    "black-pepper": black_pepper,
    "paprika": paprika,
    "cumin": cumin,
    "curry": curry,
    "basil": basil,
    "herbes": herbes,
    "orange-juice": orange_juice,
    "apple-juice": apple_juice,
    "cola": cola,
    "sparkling-water": sparkling_water,
}


def icon_for(pid: str) -> Icon:
    icon = Icon()
    DRAWERS[pid](icon)
    return icon


def emit_nodes_xml(nodes, indent):
    lines = []
    pad = "    " * indent
    for node in nodes:
        if node[0] == "path":
            _, color, d, fill = node
            extra = "" if fill == "nonzero" else f'\n{pad}    android:fillType="{fill}"'
            lines.append(
                f'{pad}<path\n{pad}    android:fillColor="{color}"{extra}\n{pad}    android:pathData="{d}" />'
            )
        else:
            _, rot, px, py, children = node
            lines.append(
                f'{pad}<group android:rotation="{rot:.1f}" android:pivotX="{px:.1f}" android:pivotY="{py:.1f}">'
            )
            lines.extend(emit_nodes_xml(children, indent + 1))
            lines.append(f"{pad}</group>")
    return lines


def emit_nodes_svg(nodes):
    parts = []
    for node in nodes:
        if node[0] == "path":
            _, color, d, fill = node
            rule = "" if fill == "nonzero" else ' fill-rule="evenodd"'
            parts.append(f'<path fill="{color}"{rule} d="{d}"/>')
        else:
            _, rot, px, py, children = node
            inner = "".join(emit_nodes_svg(children))
            parts.append(f'<g transform="rotate({rot:.1f} {px:.1f} {py:.1f})">{inner}</g>')
    return parts


def kt_string(value: str) -> str:
    escaped = value.replace("\\", "\\\\").replace('"', '\\"')
    return f'"{escaped}"'


def write_outputs():
    custom = []
    emoji = []
    for row in PRODUCTS:
        pid, _, _, _, _, _, glyph, _ = row
        if glyph:
            emoji.append(row)
        else:
            if pid not in DRAWERS:
                raise SystemExit(f"Missing icon drawer for {pid}")
            custom.append(row)
    extra = set(DRAWERS) - {row[0] for row in custom}
    if extra:
        raise SystemExit(f"Unused drawers: {sorted(extra)}")

    DRAWABLE.mkdir(parents=True, exist_ok=True)
    # Remove icons that are no longer in the catalog so a shrink of the list
    # does not leave a wrong drawable behind.
    expected = {f"ic_food_{row[0].replace('-', '_')}.xml" for row in custom}
    for existing in DRAWABLE.glob("ic_food_*.xml"):
        if existing.name not in expected:
            existing.unlink()

    svg_by_id = {}
    for row in custom:
        pid = row[0]
        icon = icon_for(pid)
        name = f"ic_food_{pid.replace('-', '_')}"
        xml = [
            '<?xml version="1.0" encoding="utf-8"?>',
            '<vector xmlns:android="http://schemas.android.com/apk/res/android"',
            '    android:width="48dp"',
            '    android:height="48dp"',
            '    android:viewportWidth="48"',
            '    android:viewportHeight="48">',
            *emit_nodes_xml(icon.nodes, 1),
            "</vector>",
            "",
        ]
        (DRAWABLE / f"{name}.xml").write_text("\n".join(xml), encoding="utf-8")
        svg_by_id[pid] = "".join(emit_nodes_svg(icon.nodes))

    product_lines = []
    for pid, en, fr, category, location, unit, glyph, aliases in PRODUCTS:
        alias_items = [a.strip() for a in aliases.split(",") if a.strip()]
        alias_src = ", ".join(kt_string(a) for a in alias_items)
        icon_name = "null" if glyph else kt_string(f"ic_food_{pid.replace('-', '_')}")
        emoji_src = "null" if not glyph else kt_string(glyph)
        product_lines.append(
            "    CatalogProduct(\n"
            f"        id = {kt_string(pid)},\n"
            f"        nameEn = {kt_string(en)},\n"
            f"        nameFr = {kt_string(fr)},\n"
            f"        category = {kt_string(category)},\n"
            f"        defaultLocation = {kt_string(location)},\n"
            f"        defaultUnit = {kt_string(unit)},\n"
            f"        emoji = {emoji_src},\n"
            f"        iconName = {icon_name},\n"
            f"        aliases = listOf({alias_src}),\n"
            "    ),"
        )
    products_kt = """package com.gardemanger.app.catalog

/**
 * Built-in grocery catalog. Generated by tools/generate_catalog.py.
 * Edit that script and rerun it; do not edit this file by hand.
 */
internal val groceryProducts: List<CatalogProduct> = listOf(
""" + "\n".join(product_lines) + "\n)\n"
    (JAVA / "GroceryProducts.kt").write_text(products_kt, encoding="utf-8")

    when_lines = []
    for row in custom:
        res = f"ic_food_{row[0].replace('-', '_')}"
        when_lines.append(f'    "{res}" -> R.drawable.{res}')
    icons_kt = """package com.gardemanger.app.catalog

import com.gardemanger.app.R

/**
 * Static drawable references so release resource shrinking keeps every icon.
 * Generated by tools/generate_catalog.py.
 */
internal fun catalogIconRes(iconName: String): Int = when (iconName) {
""" + "\n".join(when_lines) + "\n    else -> 0\n}\n"
    (JAVA / "CatalogIconRes.kt").write_text(icons_kt, encoding="utf-8")

    cards = []
    for pid, en, fr, category, location, unit, glyph, _ in PRODUCTS:
        if glyph:
            art = f'<div class="emoji" aria-hidden="true">{glyph}</div>'
            kind = "emoji"
        else:
            art = f'<svg viewBox="0 0 48 48" width="72" height="72">{svg_by_id[pid]}</svg>'
            kind = "vector"
        cards.append(
            f'<figure class="{kind}"><div class="art">{art}</div>'
            f'<figcaption><strong>{en}</strong><span>{fr}</span>'
            f'<em>{category} · {location} · {unit}</em></figcaption></figure>'
        )
    html = f"""<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8"/>
<title>Garde-Manger catalog icons</title>
<style>
  body {{ margin: 0; font-family: "Segoe UI", sans-serif; background: #f7f5ed; color: #243229; }}
  header {{ padding: 28px 32px 8px; }}
  h1 {{ margin: 0 0 8px; font-size: 28px; }}
  p {{ margin: 0; max-width: 760px; line-height: 1.45; color: #4d5b52; }}
  .grid {{ display: grid; grid-template-columns: repeat(auto-fill, minmax(180px, 1fr)); gap: 14px; padding: 24px 32px 48px; }}
  figure {{ margin: 0; background: white; border-radius: 16px; padding: 12px; box-shadow: 0 1px 2px rgba(0,0,0,.05); }}
  .art {{ height: 84px; display: flex; align-items: center; justify-content: center; background: #e5ede2; border-radius: 12px; }}
  .emoji {{ font-size: 48px; line-height: 1; }}
  figcaption {{ display: flex; flex-direction: column; gap: 2px; padding-top: 8px; }}
  strong {{ font-size: 15px; }}
  span {{ color: #58745e; font-size: 13px; }}
  em {{ color: #778078; font-style: normal; font-size: 11px; }}
  figure.vector {{ outline: 1px solid #d5e0d4; }}
</style>
</head>
<body>
<header>
  <h1>Garde-Manger catalog · {len(PRODUCTS)} products</h1>
  <p>{len(emoji)} exact emoji, {len(custom)} original vector drawables. Each icon is drawn for that product only. Vectors are original Garde-Manger artwork (no third-party icon set).</p>
</header>
<main class="grid">
{''.join(cards)}
</main>
</body>
</html>
"""
    PREVIEW.write_text(html, encoding="utf-8")
    print(f"products={len(PRODUCTS)} emoji={len(emoji)} vector={len(custom)}")


if __name__ == "__main__":
    write_outputs()
