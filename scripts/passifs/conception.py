"""Conception des competences passives (refonte du 2026-11-24).

Une competence passive = une SERIE a rangs (1 Commun .. 6 Legendaire). L'ancien systeme avait un passif par rarete
(Frappe Instinctive, Frappe de Predateur, Frappe de Fureur...) : chaque ancien identifiant devient (serie, rang).

Decisions de l'utilisateur (2026-11-24) :
  - plus aucun passif « qui ne fait rien » (stats jamais lues : vitesse d'attaque, portee de detection, invisibilite...) ;
  - plus de cout en mana ni de recharge sur les passifs (les runes sont les competences actives) ;
  - plus de rang Divin dans les series : le Divin est reserve aux 7 Anges et 7 Peches ;
  - les metiers (etablis) sortent des passifs : parchemins de Metier ;
  - Aura de Dignite passive supprimee (la Rune d'Aura la remplace).

Ce fichier est la SOURCE : gen_passifs.py en tire le Java, les pages, les traductions et le nettoyage du butin.
"""

RANGS = {1: "Commun", 2: "Inhabituel", 3: "Rare", 4: "Épique", 5: "Unique", 6: "Légendaire"}
QUALITE = {1: "Common", 2: "Uncommon", 3: "Rare", 4: "Epic", 5: "Unique", 6: "Legendary"}

# Anciens tiers (dossiers) -> rang
TIER_RANG = {"Common": 1, "Uncommon": 2, "Rare": 3, "Epique": 4, "Unique": 5, "Legendaire": 6, "Divin": 6}


def pct(v):
    s = f"{v:g}"
    return s.replace(".", ",")


# --------------------------------------------------------------------------------------------------------------------
# Effets : (fabrique Java, phrase par rang). Les tableaux ont une valeur par rang 1..6 ; None = rang absent.
# --------------------------------------------------------------------------------------------------------------------

def arr(vals):
    """Tableau Java de 6 valeurs (les rangs absents reprennent la valeur la plus proche)."""
    full = list(vals) + [None] * (6 - len(vals))
    last = next(v for v in full if v is not None)
    out = []
    for v in full:
        if v is None:
            v = last
        last = v
        out.append(v)
    return "new float[]{" + ", ".join(f"{float(v):g}f" for v in out) + "}"


def at(vals, r):
    full = list(vals) + [None] * (6 - len(vals))
    return full[r - 1]


class E:
    """Un effet : code Java + phrase pour un rang."""
    def __init__(self, java, phrase):
        self.java = java
        self.phrase = phrase


def chance_degats(c, b, double=0):
    return E(f"PassiveEffects.chanceDegats({arr(c)}, {arr(b)}, {double}f)",
             lambda r: f"{pct(at(c, r))} % de chance d'infliger +{pct(at(b, r))} % de dégâts"
                       + (f" ; {pct(double * 100)} % de chance de doubler l'impact" if double and r == 6 else "") + ".")


def degats_fixes(v):
    return E(f"PassiveEffects.degatsFixes({arr(v)})", lambda r: f"+{pct(at(v, r))} dégâts à chaque coup.")


def cible_pleine_vie(v):
    return E(f"PassiveEffects.ciblePleineVie({arr(v)})",
             lambda r: f"+{pct(at(v, r))} % de dégâts contre une cible à plus de 90 % de vie.")


def coups_enchaines(v):
    return E(f"PassiveEffects.coupsEnchaines({arr(v)})",
             lambda r: f"Chaque coup de suite sur la même cible : +{pct(at(v, r))} % de dégâts (jusqu'à 5 fois).")


def riposte(v):
    return E(f"PassiveEffects.riposte({arr(v)})",
             lambda r: f"+{pct(at(v, r))} % de dégâts pendant 2 s après avoir été touché.")


def chance_arcane(c, v):
    return E(f"PassiveEffects.chanceDegatsFixes({arr(c)}, {arr(v)})",
             lambda r: f"{pct(at(c, r))} % de chance d'infliger {pct(at(v, r))} dégâts arcaniques en plus.")


def mana_haut(t, b):
    return E(f"PassiveEffects.manaHaut({arr(t)}, {arr(b)})",
             lambda r: f"+{pct(at(b, r))} % de dégâts quand ton mana dépasse {pct(at(t, r))} %.")


def arme(mots, exclus, nom, v):
    jm = "new String[]{" + ", ".join(f'"{m}"' for m in mots) + "}"
    je = "new String[]{" + ", ".join(f'"{m}"' for m in exclus) + "}"
    return E(f"PassiveEffects.arme({jm}, {je}, {arr(v)})", lambda r: f"+{pct(at(v, r))} % de dégâts avec {nom}.")


def reduction_fixe(v):
    return E(f"PassiveEffects.reductionFixe({arr(v)})", lambda r: f"-{pct(at(v, r))} dégâts sur chaque coup reçu.")


def reduction(v):
    return E(f"PassiveEffects.reduction({arr(v)})", lambda r: f"-{pct(at(v, r))} % de dégâts reçus.")


def chance_reduction(c, v):
    return E(f"PassiveEffects.chanceReduction({arr(c)}, {arr(v)})",
             lambda r: f"{pct(at(c, r))} % de chance de réduire un coup reçu de {pct(at(v, r))} %.")


def contre_monstres(v):
    return E(f"PassiveEffects.contreMonstres({arr(v)})", lambda r: f"-{pct(at(v, r))} % de dégâts reçus des monstres.")


def vie_basse(t, v):
    return E(f"PassiveEffects.vieBasse({arr(t)}, {arr(v)})",
             lambda r: f"Sous {pct(at(t, r))} % de vie : -{pct(at(v, r))} % de dégâts reçus.")


def endurance_haute(t, v):
    return E(f"PassiveEffects.enduranceHaute({arr(t)}, {arr(v)})",
             lambda r: f"Endurance au-dessus de {pct(at(t, r))} % : -{pct(at(v, r))} % de dégâts reçus.")


def mana_bouclier(t, v):
    return E(f"PassiveEffects.manaBouclier({arr(t)}, {arr(v)})",
             lambda r: f"Mana au-dessus de {pct(at(t, r))} % : -{pct(at(v, r))} % de dégâts reçus.")


def gros_coups(t, v):
    return E(f"PassiveEffects.grosCoups({arr(t)}, {arr(v)})",
             lambda r: f"Les coups de plus de {pct(at(t, r))} dégâts sont réduits de {pct(at(v, r))} %.")


def esquive(v):
    return E(f"PassiveEffects.esquive({arr(v)})", lambda r: f"+{pct(at(v, r))} % de chance d'esquive automatique (plafond 30 %).")


def endurance_au_coup(c, v):
    return E(f"PassiveEffects.enduranceAuCoup({arr(c)}, {arr(v)})",
             lambda r: f"{pct(at(c, r))} % de chance de rendre {pct(at(v, r))} d'endurance à chaque coup donné.")


def mana_au_coup(c, v):
    return E(f"PassiveEffects.manaAuCoup({arr(c)}, {arr(v)})",
             lambda r: f"{pct(at(c, r))} % de chance de rendre {pct(at(v, r))} de mana à chaque coup donné.")


def soin_touche(c, v):
    return E(f"PassiveEffects.soinTouche({arr(c)}, {arr(v)})",
             lambda r: f"{pct(at(c, r))} % de chance de rendre {pct(at(v, r))} % de ta vie max quand tu es touché.")


def second_souffle(t, c, v):
    return E(f"PassiveEffects.secondSouffle({arr(t)}, {arr(c)}, {arr(v)})",
             lambda r: f"Endurance sous {pct(at(t, r))} % : {pct(at(c, r))} % de chance de rendre {pct(at(v, r))} "
                       f"d'endurance quand tu es touché.")


def soin_vie_basse(t, v):
    return E(f"PassiveEffects.soinVieBasse({arr(t)}, {arr(v)})",
             lambda r: f"Sous {pct(at(t, r))} % de vie : chaque coup reçu rend {pct(at(v, r))} % de ta vie max.")


def radar(m):
    return E(f"PassiveEffects.radar({arr(m)})",
             lambda r: f"Alerte quand une menace (monstre hostile, joueur hors de ton groupe) approche, avec sa distance et sa "
                       f"direction ; portée des menaces ×{pct(at(m, r))} ; révèle les joueurs invisibles.")


AUCUN = lambda phrase: E("PassiveEffects.AUCUN", lambda r: phrase)


# ---- nouveaux passifs du 2026-11-29 -------------------------------------------------------------------------------

def cible_vie_basse(t, b):
    return E(f"PassiveEffects.cibleVieBasse({arr(t)}, {arr(b)})",
             lambda r: f"+{pct(at(b, r))} % de dégâts contre une cible sous {pct(at(t, r))} % de vie.")


def attaque_vie_basse(t, b):
    return E(f"PassiveEffects.attaqueVieBasse({arr(t)}, {arr(b)})",
             lambda r: f"Sous {pct(at(t, r))} % de vie : +{pct(at(b, r))} % de dégâts.")


def dans_le_dos(b):
    return E(f"PassiveEffects.dansLeDos({arr(b)})", lambda r: f"+{pct(at(b, r))} % de dégâts quand tu frappes une cible de dos.")


def brise_armure(v):
    return E(f"PassiveEffects.briseArmure({arr(v)})",
             lambda r: f"Chaque coup affaiblit la cible : +{pct(at(v, r))} % de dégâts subis par charge, de tous les attaquants "
                       f"(5 charges, 5 s).")


def vol_de_vie(v):
    return E(f"PassiveEffects.volDeVie({arr(v)})", lambda r: f"Rend {pct(at(v, r))} % des dégâts infligés en vie.")


def flux_runique(b):
    return E(f"PassiveEffects.fluxRunique({arr(b)})",
             lambda r: f"Après avoir lancé une rune : +{pct(at(b, r))} % de dégâts pendant 5 s.")


def epines(v):
    return E(f"PassiveEffects.epines({arr(v)})",
             lambda r: f"Renvoie {pct(at(v, r))} % des dégâts de corps à corps reçus à l'attaquant.")


def garde(v):
    return E(f"PassiveEffects.garde({arr(v)})",
             lambda r: f"En garde, les coups bloqués usent {pct(at(v, r))} % d'endurance en moins.")


def peau_elementaire(v):
    return E(f"PassiveEffects.peauElementaire({arr(v)})",
             lambda r: f"-{pct(at(v, r))} % de dégâts de feu, de froid et de poison.")


def esprit_calme(x):
    return E(f"PassiveEffects.espritCalme({arr(x)})",
             lambda r: f"Hors combat depuis 5 s : régénération de vie et de mana ×{pct(at(x, r))}.")


def dernier_rempart(cd):
    return E(f"PassiveEffects.dernierRempart({arr(cd)})",
             lambda r: f"Un coup mortel te laisse à 1 PV, puis -50 % de dégâts reçus pendant 3 s "
                       f"(une fois toutes les {pct(at(cd, r) / 60)} min).")


def resistance(mots, v, nom, total=False):
    """-v % des degats dont la cause contient l'un des mots ; total : 100 % annule le coup."""
    jm = "new String[]{" + ", ".join(f'"{m}"' for m in mots) + "}"
    return E(f"PassiveEffects.resistance({jm}, {arr(v)}, {'true' if total else 'false'})",
             lambda r: (f"Aucun dégât de {nom}." if total and at(v, r) >= 100 else f"-{pct(at(v, r))} % de dégâts de {nom}."))


def chance_purge(c):
    return E(f"PassiveEffects.purification({arr(c)})",
             lambda r: f"{pct(at(c, r))} % de chance, quand tu es touché, de retirer tes effets négatifs (poison, gel, lenteur…).")


def contre_plus_fort(v):
    return E(f"PassiveEffects.contrePlusFort({arr(v)})",
             lambda r: f"-{pct(at(v, r))} % de dégâts reçus des ennemis de plus haut niveau que toi.")


def contre_joueurs(v):
    return E(f"PassiveEffects.contreJoueurs({arr(v)})", lambda r: f"-{pct(at(v, r))} % de dégâts reçus des joueurs.")


def cible_plus_forte(b):
    return E(f"PassiveEffects.ciblePlusForte({arr(b)})",
             lambda r: f"+{pct(at(b, r))} % de dégâts contre un ennemi de plus haut niveau que toi.")


def cible_joueur(b):
    return E(f"PassiveEffects.cibleJoueur({arr(b)})", lambda r: f"+{pct(at(b, r))} % de dégâts contre les joueurs.")


def venin(c, dps):
    return E(f"PassiveEffects.venin({arr(c)})",
             lambda r: f"{pct(at(c, r))} % de chance d'empoisonner la cible : {pct(at(dps, r))} dégâts par seconde pendant 4 s.")


def tourbillon(c, part):
    return E(f"PassiveEffects.tourbillon({arr(c)}, {part}f)",
             lambda r: f"{pct(at(c, r))} % de chance que le coup touche aussi les ennemis à 3 blocs, pour {pct(part)} % des dégâts.")


def etourdir(c):
    return E(f"PassiveEffects.etourdir({arr(c)})",
             lambda r: f"{pct(at(c, r))} % de chance d'étourdir la cible 1 s (0,5 s contre un joueur).")


def armure_lourde(v):
    return E(f"PassiveEffects.armureLourde({arr(v)})",
             lambda r: f"-{pct(at(v, r))} % de dégâts reçus par pièce d'armure portée (4 pièces au plus).")


def garde_preparee(v):
    return E(f"PassiveEffects.gardePreparee({arr(v)})",
             lambda r: f"Le premier coup reçu après 8 s sans être touché est réduit de {pct(at(v, r))} %.")


def recul(v):
    return E(f"PassiveEffects.recul({arr(v)})", lambda r: f"-{pct(at(v, r))} % de recul subi quand tu es frappé.")


def contre_attaque(b):
    return E(f"PassiveEffects.contreAttaque({arr(b)})",
             lambda r: f"Après une esquive, ton prochain coup (dans les 3 s) inflige +{pct(at(b, r))} % de dégâts.")


def apres_esquive(v):
    return E(f"PassiveEffects.apresEsquive({arr(v)})",
             lambda r: f"Après une esquive : -{pct(at(v, r))} % de dégâts reçus pendant 2 s.")


def mains_nues(v):
    return E(f"PassiveEffects.mainsNues({arr(v)})", lambda r: f"+{pct(at(v, r))} % de dégâts à mains nues.")


def valeur(vals, texte):
    """Passif applique hors du combat (PassiveHooks) ; texte : phrase avec {v}."""
    return E(f"PassiveEffects.valeur({arr(vals)})", lambda r: texte.replace("{v}", pct(at(vals, r))))

# Stats : (stat Java, mode, valeurs, libelle)
STAT_TXT = {
    "VITALITY": ("Vitalité", "de vie max"),
    "ENDURANCE": ("Endurance max", "d'endurance"),
    "INTELLIGENCE": ("Intelligence", "de mana"),
    "ENDURANCE_DEFENSE": ("% de dégâts reçus en moins", ""),
    "LUCK_CRITICAL": ("% de chance de critique", ""),
    "LUCK_LOOT": ("% de chance de butin", ""),
    "LUCK_EVENT": ("% de chance d'événement rare", ""),
    "AGILITY_SPEED": ("", "de vitesse de déplacement"),
    "AGILITY_JUMP": ("", "de hauteur de saut"),
}


def stats(declencheur, *parts):
    """parts = (stat, 'FLAT'|'MULT'|'REGEN', valeurs)"""
    js = ", ".join(f"PassiveEffects.bonus(\"{s}\", PassiveEffects.Mode.{m}, {arr(v)})" for s, m, v in parts)

    def phrase(r):
        out = []
        for s, m, v in parts:
            x = at(v, r)
            flat_lbl, mult_lbl = STAT_TXT[s]
            if m == "FLAT":
                out.append(f"+{pct(x)} {flat_lbl}")
            elif m == "MULT":
                out.append(f"+{pct(x)} % {mult_lbl}")
            else:
                lbl = "de vie" if s == "VITALITY" else "de mana"
                out.append(f"régénération {lbl} ×{pct(x)}" if x >= 2 else f"+{pct(round((x - 1) * 100))} % de régénération {lbl}")
        txt = ", ".join(out)
        return txt[0].upper() + txt[1:] + "."
    return E(f"PassiveEffects.stats(PassiveEffects.Declencheur.{declencheur}, {js})", phrase)


# --------------------------------------------------------------------------------------------------------------------
# Les series. membres = anciens identifiants -> rang (None = rang tire du dossier de l'ancien passif).
# Le premier membre de rang r de la serie elle-meme donne la page « officielle » de ce rang.
# --------------------------------------------------------------------------------------------------------------------

class Serie:
    def __init__(self, ident, nom, theme, effet, membres, absorbes=(), rang_min=None, noms=None, pages=None):
        self.id = ident
        self.nom = nom
        self.theme = theme
        self.effet = effet
        self.membres = list(membres)        # anciens ids de la serie elle-meme (ordre croissant)
        self.absorbes = list(absorbes)      # (ancien id, rang) venus d'une autre serie fusionnee
        self.rang_min = rang_min
        # Series nouvelles (2026-11-29) : pas d'ancien passif. noms = nom de chaque rang (1..6) ;
        # pages = {page effacee reutilisee: rang} (les autres rangs ont une page neuve skill_page_<id>_<rang>).
        self.noms = list(noms) if noms else None
        self.pages = dict(pages or {})

    @property
    def nouvelle(self):
        return self.noms is not None


ATTAQUE, DEFENSE, VIE, ENDURANCE, AGILITE, CHANCE, MAGIE = "ATTAQUE", "DEFENSE", "VIE", "ENDURANCE", "AGILITE", "CHANCE", "MAGIE"

SERIES = [
    # ---------------------------------------------------------------- ATTAQUE
    Serie("INSTINCTIVE_STRIKE", "Frappe Instinctive", ATTAQUE,
          chance_degats([10, 15, 20, 20, 25, 35], [10, 15, 25, 35, 50, 75], 0.40),
          ["INSTINCTIVE_STRIKE", "PREDATORY_STRIKE", "FURY_STRIKE", "SEISMIC_STRIKE", "PHANTOM_STRIKE", "ANNIHILATOR_STRIKE",
           "JUDGMENT_OF_GENESIS"]),
    Serie("DEEP_SLASH", "Entaille Profonde", ATTAQUE, degats_fixes([1, 2, 4, 6, 9, 12]),
          ["DEEP_SLASH", "SHARP_BLADE", "CRIMSON_BLADE", "VOID_BLADE", "ABYSS_BLADE", "GENESIS_EDGE", "CREATOR_EDGE"]),
    Serie("PRESSURE_POINT", "Point de Pression", ATTAQUE, cible_pleine_vie([15, 25, 35, 45, 55]),
          ["PRESSURE_POINT", "VITAL_PRESSURE", "CRUSHING_PRESSURE", "ANNIHILATING_PRESSURE", "SOUL_CRUSHING_PRESSURE"]),
    Serie("HAUNTING_THRUST", "Traque", ATTAQUE, coups_enchaines([3, 5, 7, 9]),
          ["HAUNTING_THRUST", "RELENTLESS_HUNT", "BLOOD_HUNT", "DEATH_HUNT"]),
    Serie("OPPORTUNIST_STRIKE", "Frappe Opportuniste", ATTAQUE, riposte([12]), ["OPPORTUNIST_STRIKE"]),
    Serie("AXE_MASTERY", "Maîtrise de la Hache", ATTAQUE, arme(["axe"], ["pickaxe"], "une hache", [None, 10, 15, 20, 25, 30]),
          ["AXE_MASTERY", "GREAT_AXE_MASTERY", "WAR_AXE_MASTERY", "LEGENDARY_AXE_MASTERY", "DIVIN_AXE_MASTERY",
           "CREATOR_AXE_MASTERY"]),
    Serie("BOW_MASTERY", "Maîtrise de l'Arc", ATTAQUE, arme(["bow"], [], "un arc", [None, 10, 15, 20, 25]),
          ["BOW_MASTERY", "MARKSMAN_MASTERY", "SNIPER_MASTERY", "LEGENDARY_SNIPER_MASTERY"]),
    Serie("SPEAR_MASTERY", "Maîtrise de la Lance", ATTAQUE, arme(["spear", "halberd", "lance"], [], "une lance", [None, 10, 15, 20]),
          ["SPEAR_MASTERY", "HALBERD_MASTERY", "DRAGON_SPEAR_MASTERY"]),
    Serie("DAGGER_MASTERY", "Maîtrise de la Dague", ATTAQUE, arme(["dagger", "kodachi"], [], "une dague", [None, 10, 15, 20, 25, 30]),
          ["DAGGER_MASTERY", "SHADOW_BLADE_MASTERY", "ASSASSIN_BLADE_MASTERY", "LEGENDARY_DAGGER_MASTERY", "DIVIN_DAGGER_MASTERY",
           "CREATOR_DAGGER_MASTERY"]),
    Serie("SWORD_MASTERY", "Maîtrise de l'Épée", ATTAQUE,
          arme(["sword", "katana", "sabre", "saber"], [], "une épée", [None, 8, 11, 15, 20, 25]),
          ["MINOR_SWORD_MASTERY", "SWORD_MASTERY"]),
    # ---------------------------------------------------------------- MAGIE
    Serie("ARCANE_STRIKE", "Frappe Arcanique", MAGIE, chance_arcane([30, 40, 45, 50, 60, 70], [8, 12, 16, 22, 30, 40]),
          ["ARCANE_STRIKE", "SPELLBLADE", "ARCANE_DEVASTATION", "ARCANE_ANNIHILATION", "ARCANE_OBLIVION", "ARCANE_GENESIS",
           "ARCANE_CREATION"]),
    Serie("OVERFLOWING_POWER", "Puissance Débordante", MAGIE, mana_haut([85, 80, 60, 50, 40], [15, 25, 35, 45, 55]),
          ["OVERFLOWING_POWER", "UNLEASHED_MAGIC", "PURE_MAGIC", "ARCANE_SUPREMACY", "ABSOLUTE_SUPREMACY"]),
    Serie("AWAKENED_MIND", "Esprit Éveillé", MAGIE, stats("AUCUN", ("INTELLIGENCE", "FLAT", [15, 25, 35, 50, 70, 90])),
          ["AWAKENED_MIND", "EXPANDED_MIND", "BRILLIANT_MIND", "GENIUS_MIND", "COSMIC_MIND", "INFINITE_MIND", "CREATOR_MIND"],
          absorbes=[("MANAWELL", 4)]),
    Serie("MANA_FONT", "Source de Mana", MAGIE, stats("AUCUN", ("INTELLIGENCE", "REGEN", [1.2, 2, 3, 4, 6])),
          ["MANA_FONT", "MANA_STREAM", "MANA_RIVER", "MANA_OCEAN", "MANA_INFINITY"]),
    Serie("SPIRITUAL_SIPHON", "Siphon Spirituel", MAGIE, mana_au_coup([30, 40, 45, 50, 60, 70], [5, 8, 12, 16, 22, 30]),
          ["SPIRITUAL_SIPHON", "SOUL_STEALER", "SPIRIT_DRAIN", "ARCANE_VAMPIRISM", "COSMIC_VAMPIRISM", "INFINITE_VAMPIRISM",
           "CREATOR_VAMPIRISM"]),
    Serie("MANA_BARRIER", "Barrière de Mana", MAGIE, mana_bouclier([50, 40, 30, 20], [10, 15, 20, 25]),
          ["MANA_BARRIER", "ARCANE_SHIELD", "MANA_FORTRESS", "MANA_CITADEL"]),
    Serie("MYSTIC_VEIL", "Voile Mystique", MAGIE, chance_reduction([10, 30], [25, 35]), ["MYSTIC_VEIL", "ASTRAL_CLOAK"]),
    Serie("VOL", "Vol", MAGIE, AUCUN("Permet de voler en consommant 20 points de mana par seconde."), ["VOL"]),
    # ---------------------------------------------------------------- DEFENSE
    Serie("IRON_RESOLVE", "Résolution de Fer", DEFENSE, reduction_fixe([3, 5, 8, 12, 16, 20]),
          ["IRON_RESOLVE", "STEEL_RESOLVE", "TITAN_RESOLVE", "GOD_RESOLVE", "IMMORTAL_RESOLVE", "ETERNITY_RESOLVE",
           "ABSOLUTE_RESOLVE"],
          absorbes=[("PAIN_TOLERANCE", 1), ("BATTLE_SCARS", 2), ("WAR_VETERAN", 3), ("WAR_LEGEND", 4)]),
    Serie("MINOR_PARRY", "Parade", DEFENSE, chance_reduction([20, 30, 40, 45, 50, 60], [15, 20, 25, 30, 35, 40]),
          ["MINOR_PARRY", "EXPERT_PARRY", "MASTER_PARRY", "PERFECT_PARRY", "DIVINE_PARRY", "CELESTIAL_PARRY", "CREATOR_PARRY"]),
    Serie("ADAPTIVE_SHIELD", "Rempart", DEFENSE, chance_reduction([10, 20, 30, 40, 45, 50], [15, 30, 40, 50, 60, 70]),
          ["ADAPTIVE_SHIELD", "REACTIVE_BULWARK", "ADAMANTINE_BULWARK", "DIVINE_BULWARK", "COSMIC_BULWARK", "GENESIS_BULWARK",
           "CREATOR_BULWARK"]),
    Serie("HUNTER_GUARD", "Garde du Chasseur", DEFENSE, contre_monstres([10, 15, 20, 25]),
          ["HUNTER_GUARD", "BEAST_GUARD", "MONSTER_SLAYER_GUARD", "DRAGON_SLAYER_GUARD"]),
    # Corps Robuste et Cœur de Chêne : Défense en % depuis le 2026-11-25 (avant : points fixes retirés de chaque coup)
    Serie("STURDY_BODY", "Corps Robuste", DEFENSE, stats("TOUCHE", ("ENDURANCE_DEFENSE", "FLAT", [3, 5, 8, 11, 15])),
          ["STURDY_BODY", "IRON_BODY", "STEEL_BODY", "DIAMOND_BODY", "COSMIC_BODY"],
          absorbes=[("THICK_SKIN", 1), ("ARMORED_SKIN", 2), ("FORTIFIED_SKIN", 3), ("ADAMANTINE_SKIN", 4)]),
    Serie("STONE_SKIN", "Peau de Pierre", DEFENSE, reduction([5, 8, 10, 15, 25, 35]),
          ["STONE_SKIN", "BRONZE_SKIN", "IRON_SKIN", "STEEL_SKIN", "OBSIDIAN_SKIN", "DIAMOND_SKIN", "DIVINE_AEGIS"],
          absorbes=[("HARDENING", 1), ("FORTIFICATION", 2), ("IRON_FORTIFICATION", 3), ("MYTHRIL_FORTIFICATION", 4),
                    ("ETERNAL_FORTIFICATION", 5)]),
    Serie("TENACITY", "Ténacité", DEFENSE, vie_basse([30, 35, 40, 45, 50, 55], [8, 12, 16, 20, 25, 30]),
          ["TENACITY", "UNYIELDING", "UNBREAKABLE", "INVINCIBLE", "IMMORTAL_ABSOLUTE", "CELESTIAL_IMMORTALITY",
           "TRUE_IMMORTALITY"]),
    Serie("SOLID_STANCE", "Posture Solide", DEFENSE, endurance_haute([80, 70, 60, 50, 40, 30], [10, 15, 20, 25, 30, 35]),
          ["SOLID_STANCE", "UNMOVABLE_MOUNTAIN", "LIVING_FORTRESS", "ETERNAL_FORTRESS", "DIVINE_FORTRESS", "CELESTIAL_FORTRESS",
           "CREATOR_FORTRESS"]),
    Serie("STEEL_NERVES", "Nerfs d'Acier", DEFENSE, gros_coups([15, 12], [10, 15]), ["STEEL_NERVES", "IRON_WILL"]),
    # Esquive : valeurs baissées le 2026-11-25 (s'ajoutent à l'Agilité, plafond de l'esquive automatique : 30 %)
    Serie("MIRACLE_DODGE", "Esquive", DEFENSE, esquive([2, 3, 5, 7, 9, 12]),
          ["MIRACLE_DODGE", "PHANTOM_DODGE", "SHADOW_DODGE", "DIMENSIONAL_DODGE", "REALITY_DODGE", "TIME_DODGE", "FATE_DODGE"],
          absorbes=[("TONOSQUIVE", 5)]),
    # ---------------------------------------------------------------- VIE
    Serie("ROBUST_CONSTITUTION", "Constitution", VIE, stats("TOUCHE", ("VITALITY", "FLAT", [5, 10, 15, 20, 25, 30])),
          ["ROBUST_CONSTITUTION", "STEEL_CONSTITUTION", "TITAN_CONSTITUTION", "GOD_CONSTITUTION", "COSMIC_CONSTITUTION",
           "CELESTIAL_CONSTITUTION", "CREATOR_CONSTITUTION"]),
    Serie("LIFE_FORCE", "Force Vitale", VIE, stats("TOUCHE", ("VITALITY", "MULT", [5, 10, 15, 20, 25])),
          ["LIFE_FORCE", "OVERFLOWING_LIFE", "BURSTING_LIFE", "ETERNAL_LIFE", "INFINITE_LIFE"]),
    Serie("VITAL_BLOOD", "Sang Vital", VIE,
          stats("TOUCHE", ("VITALITY", "FLAT", [3, 6, 9, 12]), ("VITALITY", "REGEN", [1.1, 1.2, 1.3, 1.4])),
          ["VITAL_BLOOD", "ENRICHED_BLOOD", "ANCIENT_BLOOD", "DRAGON_BLOOD"]),
    Serie("HEART_OF_OAK", "Cœur de Chêne", VIE,
          stats("TOUCHE", ("VITALITY", "FLAT", [4, 8, 12, 16, 20, 25]), ("ENDURANCE_DEFENSE", "FLAT", [1, 2, 3, 4, 5, 6])),
          ["HEART_OF_OAK", "HEART_OF_IRON", "HEART_OF_STEEL", "HEART_OF_DIAMOND", "HEART_OF_ETERNITY", "HEART_OF_GENESIS",
           "HEART_OF_CREATION"]),
    Serie("CELLULAR_REGENERATION", "Régénération Cellulaire", VIE, soin_touche([20, 30, 40, 45, 50, 60], [5, 8, 12, 16, 20, 25]),
          ["CELLULAR_REGENERATION", "TROLL_BLOOD", "HYDRA_BLOOD", "PHOENIX_BLOOD", "ETERNAL_BLOOD", "GENESIS_BLOOD",
           "CREATOR_BLOOD"]),
    Serie("PERSEVERANCE", "Persévérance", VIE, soin_vie_basse([25, 30], [2, 4]), ["PERSEVERANCE", "UNDYING"]),
    Serie("NATURAL_RECOVERY", "Rétablissement Naturel", VIE, stats("AUCUN", ("VITALITY", "REGEN", [1.2, 2])),
          ["NATURAL_RECOVERY", "VITAL_RECOVERY"]),
    # ---------------------------------------------------------------- ENDURANCE
    Serie("TIRELESS_BREATH", "Souffle Inépuisable", ENDURANCE, stats("AUCUN", ("ENDURANCE", "FLAT", [10, 20, 30, 40, 55, 70])),
          ["TIRELESS_BREATH", "LUNGS_OF_STEEL", "DRAGON_LUNGS", "TITAN_LUNGS", "COSMIC_LUNGS", "CELESTIAL_LUNGS", "CREATOR_LUNGS"]),
    Serie("COMBAT_VIGOR", "Vigueur Combative", ENDURANCE, endurance_au_coup([30, 45, 60, 70, 70], [5, 8, 12, 16, 20]),
          ["COMBAT_VIGOR", "BATTLE_FRENZY", "WAR_FRENZY", "BLOOD_FRENZY", "RAGE_FRENZY"],
          absorbes=[("ACTIVE_BREATHING", 1), ("IRON_LUNGS", 2), ("ADAMANTINE_LUNGS", 3), ("MYTHRIL_LUNGS", 4)]),
    Serie("SECOND_WIND", "Second Souffle", ENDURANCE, second_souffle([20, 25], [20, 30], [25, 40]), ["SECOND_WIND", "SURVIVOR_SPIRIT"]),
    # ---------------------------------------------------------------- AGILITE
    Serie("WIND_STEP", "Pas de Vent", AGILITE, stats("AUCUN", ("AGILITY_SPEED", "MULT", [3, 5, 8, 12, 16, 20])),
          ["WIND_STEP", "GALE_STEP", "STORM_STEP", "VOID_STEP", "DIMENSIONAL_STEP", "CELESTIAL_STEP", "CREATOR_STEP"],
          absorbes=[("ATHLETICISM", 2), ("MARATHON_RUNNER", 3)]),
    Serie("ELDANIOR_SUPPLENESS", "Souplesse", AGILITE, stats("AUCUN", ("AGILITY_JUMP", "MULT", [10, 18, 25, 35])),
          ["ELDANIOR_SUPPLENESS", "CATLIKE_POISE", "ACROBATIC_POISE", "GRAVITY_DEFIANCE"]),
    Serie("SURVIVAL_INSTINCT", "Instinct de Survie", AGILITE, radar([1.5, 1.8, 2.2, 2.8, 3.5]),
          ["SURVIVAL_INSTINCT", "DANGER_SENSE", "COMBAT_INTUITION", "WAR_PROPHECY", "FATE_VISION"],
          absorbes=[("SIXTH_SENSE", 1), ("UNIVERSAL_DETECTION", 4)]),
    Serie("NIGHT_VISION", "Vision Nocturne", AGILITE, AUCUN("Tu vois clair la nuit."), ["NIGHT_VISION"],
          absorbes=[("DARK_VISION", 1), ("ABYSSAL_VISION", 1), ("VOID_SIGHT", 1)]),
    # ---------------------------------------------------------------- CHANCE
    Serie("LUCKY_STRIKE", "Frappe Chanceuse", CHANCE, stats("CRITIQUE", ("LUCK_CRITICAL", "FLAT", [3, 5, 8, 12, 16, 20])),
          ["LUCKY_STRIKE", "CRITICAL_LUCK", "DESTINY_STRIKE", "DIVINE_STRIKE", "COSMIC_STRIKE", "GENESIS_STRIKE", "CREATOR_STRIKE"],
          absorbes=[("KEEN_SENSES", 1), ("RAZOR_SENSES", 2), ("DEADLY_PRECISION", 3), ("FATAL_PRECISION", 4),
                    ("ABSOLUTE_PRECISION", 5), ("OMNISCIENT_PRECISION", 6), ("CREATOR_PRECISION", 6)]),
    Serie("TREASURE_HUNTER", "Chasseur de Trésors", CHANCE, stats("AUCUN", ("LUCK_LOOT", "FLAT", [5, 10, 15, 20, 25])),
          ["TREASURE_HUNTER", "RELIC_HUNTER", "ARTIFACT_HUNTER", "LEGEND_HUNTER", "MYTH_HUNTER"],
          absorbes=[("FORTUNE_COINS", 2), ("GOLDEN_TOUCH", 4)]),
    Serie("GOOD_OMEN", "Bon Présage", CHANCE, stats("AUCUN", ("LUCK_EVENT", "FLAT", [15, 25, 35, 50])),
          ["GOOD_OMEN", "FATED_OMEN", "PROPHECY_OMEN", "COSMIC_OMEN"]),

    # ================================================================ NOUVELLES SERIES (2026-11-29)
    # Liste validee par l'utilisateur le 2026-11-29. Les « Pages effacées » (passifs supprimes le 2026-11-24) reprennent du
    # service : chacune apprend desormais un rang d'une nouvelle serie (rang = sa qualite ; Divin -> rang 6, page en double).
    # Le Flux Runique devait reduire la recharge des runes : impossible cote serveur (le client garde sa propre recharge),
    # il donne a la place un bonus de degats apres une rune.
    # ---------------------------------------------------------------- ATTAQUE
    Serie("EXECUTIONER", "Exécuteur", ATTAQUE, cible_vie_basse([30] * 6, [10, 15, 20, 30, 40, 50]), [],
          noms=["Coup de Grâce", "Achèvement", "Exécution", "Bourreau", "Faucheur", "Jugement Final"],
          pages={"skill_page_koda_judgment": 6}),
    Serie("BACKSTAB", "Coup dans le Dos", ATTAQUE, dans_le_dos([15, 25, 35, 50, 65, 80]), [],
          noms=["Coup Sournois", "Lame Traîtresse", "Poignard Fantôme", "Ombre Mortelle", "Assassinat", "Main de l'Ombre"],
          pages={"skill_page_tracker": 1, "skill_page_master_tracker": 2, "skill_page_detection_of_vital_points": 4}),
    Serie("ARMOR_BREAKER", "Brise-Armure", ATTAQUE, brise_armure([2, 3, 4, 5, 6, 8]), [],
          noms=["Entaille d'Armure", "Fente", "Brèche", "Fracas", "Briseur de Remparts", "Ruine des Titans"],
          pages={"skill_page_mauvais_presage": 5}),
    Serie("BERSERKER_BLOOD", "Sang du Berserker", ATTAQUE, attaque_vie_basse([50] * 6, [8, 12, 16, 20, 25, 30]), [],
          noms=["Rage Contenue", "Colère Montante", "Furie Sanglante", "Sang Bouillant", "Transe du Berserker", "Furie Immortelle"]),
    Serie("WAR_BANNER", "Étendard de Guerre", ATTAQUE,
          valeur([2, 3, 4, 5, 6, 8], "Les membres de ton groupe à moins de 15 blocs infligent +{v} % de dégâts."), [],
          noms=["Cri de Ralliement", "Fanion", "Bannière", "Étendard", "Oriflamme", "Étendard du Roi"]),
    # ---------------------------------------------------------------- DEFENSE
    Serie("THORNS", "Épines", DEFENSE, epines([5, 8, 12, 16, 20, 25]), [],
          noms=["Ronces", "Épines", "Carapace Hérissée", "Peau d'Oursin", "Armure de Ronces", "Égide Vengeresse"],
          pages={"skill_page_dyna_aegis": 6}),
    Serie("ELEMENTAL_SKIN", "Peau Élémentaire", DEFENSE, peau_elementaire([15, 25, 35, 45, 60, 75]), [],
          noms=["Peau Tannée", "Cuir des Steppes", "Peau de Salamandre", "Écailles de Wyverne", "Peau Primordiale",
                "Corps des Éléments"]),
    # ---------------------------------------------------------------- ENDURANCE
    Serie("STEADFAST_GUARD", "Garde Inébranlable", ENDURANCE, garde([10, 15, 20, 30, 40, 50]), [],
          noms=["Garde Ferme", "Garde Solide", "Garde de Fer", "Garde d'Acier", "Garde du Colosse", "Garde Inébranlable"],
          pages={"skill_page_light_reflexes": 1, "skill_page_thunder_reflexes": 2, "skill_page_lightning_reflexes": 3,
                 "skill_page_divine_reflexes": 4, "skill_page_cosmic_reflexes": 5}),
    Serie("LIGHT_STEP", "Pas Léger", ENDURANCE, valeur([5, 10, 15, 20, 25, 30], "Courir use {v} % d'endurance en moins."), [],
          noms=["Foulée Souple", "Pas Léger", "Course du Renard", "Foulée du Cerf", "Course du Vent", "Pas de Plume"]),
    # ---------------------------------------------------------------- VIE
    Serie("BLOODTHIRST", "Soif de Sang", VIE, vol_de_vie([1, 1.5, 2, 3, 4, 5]), [],
          noms=["Goût du Sang", "Soif de Sang", "Sangsue", "Vampirisme", "Seigneur du Sang", "Soif Éternelle"]),
    Serie("VICTOR_FEAST", "Festin du Vainqueur", VIE,
          valeur([3, 5, 7, 10, 13, 16], "Chaque ennemi tué te rend {v} % de ta vie max."), [],
          noms=["Petit Trophée", "Trophée", "Festin", "Grand Festin", "Banquet du Vainqueur", "Festin des Rois"]),
    Serie("CALM_MIND", "Esprit Calme", VIE, esprit_calme([1.5, 2, 2.5, 3, 4, 5]), [],
          noms=["Respiration", "Repos", "Sérénité", "Quiétude", "Paix Intérieure", "Esprit Serein"]),
    Serie("LAST_STAND", "Dernier Rempart", VIE, dernier_rempart([600, 480, 420, 360, 300, 240]), [],
          noms=["Sursaut", "Volonté de Vivre", "Refus de Mourir", "Dernier Rempart", "Cœur Indomptable", "Immortel d'un Instant"]),
    # ---------------------------------------------------------------- AGILITE
    Serie("KILL_MOMENTUM", "Élan du Chasseur", AGILITE,
          valeur([5, 8, 12, 16, 20, 25], "Après chaque ennemi tué : +{v} % de vitesse de déplacement pendant 4 s."), [],
          noms=["Élan", "Course du Traqueur", "Élan du Prédateur", "Ruée Sauvage", "Élan Foudroyant", "Tempête de Chasse"],
          pages={"skill_page_duelist_swiftness": 1, "skill_page_combatant_swiftness": 2, "skill_page_warrior_swiftness": 3,
                 "skill_page_berserker_swiftness": 4, "skill_page_demigod_swiftness": 5, "skill_page_god_slayer_swiftness": 6,
                 "skill_page_creator_swiftness": 6}),
    # ---------------------------------------------------------------- MAGIE
    Serie("RUNE_ATTUNEMENT", "Affinité Runique", MAGIE, valeur([5, 8, 12, 16, 20, 25], "+{v} % de dégâts des runes."), [],
          noms=["Initié des Runes", "Graveur de Runes", "Runiste", "Maître des Runes", "Seigneur Runique", "Runes Primordiales"]),
    Serie("RUNE_FLOW", "Flux Runique", MAGIE, flux_runique([5, 8, 12, 16, 20, 25]), [],
          noms=["Écho Runique", "Résonance", "Flux", "Torrent Runique", "Marée Runique", "Flux Infini"]),
    Serie("MANA_THRIFT", "Économie Arcanique", MAGIE,
          valeur([4, 7, 10, 14, 18, 22], "Chaque rune lancée te rend {v} % de son coût en mana."), [],
          noms=["Prudence", "Parcimonie", "Économie", "Frugalité Arcanique", "Source Intarissable", "Cœur de Mana"],
          pages={"skill_page_mana_heart": 6}),
    # ---------------------------------------------------------------- CHANCE
    Serie("PROSPECTOR", "Prospecteur", CHANCE,
          valeur([5, 8, 12, 16, 20, 25], "{v} % de chance d'obtenir un minerai de plus en cassant un filon."), [],
          noms=["Œil du Mineur", "Flair du Prospecteur", "Veine Riche", "Filon", "Cœur de la Montagne", "Œil des Profondeurs"],
          pages={"skill_page_eagle_eye": 1, "skill_page_hawk_eye": 2, "skill_page_eagle_vision": 3,
                 "skill_page_omniscient_vision": 4, "skill_page_all_seeing_eye": 5, "skill_page_genesis_vision": 6,
                 "skill_page_creator_vision": 6}),
    Serie("SCHOLAR", "Érudit", CHANCE, valeur([3, 5, 8, 11, 15, 20], "+{v} % d'expérience gagnée."), [],
          noms=["Curieux", "Studieux", "Lettré", "Érudit", "Sage", "Grand Sage"],
          pages={"skill_page_psychic_awareness": 2, "skill_page_mind_reader": 3, "skill_page_soul_reader": 4,
                 "skill_page_true_sight": 5, "skill_page_omni_sight": 6, "skill_page_absolute_sight": 6}),
    Serie("SILVER_TONGUE", "Langue d'Argent", CHANCE,
          valeur([2, 3, 5, 7, 9, 12], "Les marchands PNJ te vendent {v} % moins cher et te rachètent {v} % plus cher."), [],
          noms=["Marchandeur", "Beau Parleur", "Négociant", "Langue d'Argent", "Langue d'Or", "Prince des Marchands"]),

    # ================================================================ 2e LOT (2026-11-29) : esquive, resistances, combat,
    # protection, XP et gains. Liste validee par l'utilisateur. Pages neuves pour chaque rang.
    # ---------------------------------------------------------------- ESQUIVE (Agilite)
    Serie("QUICK_REFLEXES", "Réflexes Aiguisés", AGILITE,
          valeur([0.5, 1, 1.5, 2, 2.5, 3], "Attente entre deux esquives automatiques : -{v} s (2 s au moins)."), [],
          noms=["Vif", "Prompt", "Alerte", "Réflexes de Chat", "Réflexes de Faucon", "Instinct Parfait"]),
    Serie("COUNTER_DODGE", "Contre-Attaque", AGILITE, contre_attaque([15, 25, 35, 50, 65, 80]), [],
          noms=["Riposte Vive", "Contre", "Retour de Lame", "Contre Fulgurant", "Châtiment", "Contre Absolu"]),
    Serie("SHADOW_STEP", "Pas de l'Ombre", AGILITE, apres_esquive([10, 15, 20, 30, 40, 50]), [],
          noms=["Silhouette", "Pénombre", "Voile d'Ombre", "Ombre Mouvante", "Spectre", "Insaisissable"]),
    Serie("DODGE_RECOVERY", "Second Élan", AGILITE,
          valeur([2, 3, 4, 6, 8, 10], "Chaque esquive te rend {v} % de ta vie max."), [],
          noms=["Souffle Court", "Reprise", "Regain", "Second Élan", "Renouveau", "Élan Vital"]),
    # ---------------------------------------------------------------- RESISTANCES (Defense)
    Serie("ARROW_WARD", "Pare-Flèches", DEFENSE,
          resistance(["Projectile"], [5, 10, 15, 20, 25, 30], "projectiles (flèches, balles…)"), [],
          noms=["Cuir Épais", "Pare-Traits", "Bouclier de Bois", "Rempart contre les Traits", "Égide des Archers", "Intouchable"]),
    Serie("STORM_SKIN", "Peau du Tonnerre", DEFENSE,
          resistance(["Lightning", "Thunder", "Electric", "Shock"], [15, 25, 35, 45, 60, 75], "foudre"), [],
          noms=["Peau Isolée", "Cuir de Tempête", "Paratonnerre", "Peau d'Orage", "Cœur de Foudre", "Enfant du Tonnerre"]),
    Serie("FEATHER_FALL", "Chute Féline", DEFENSE,
          resistance(["Fall"], [20, 35, 50, 65, 80, 100], "chute", total=True), [],
          noms=["Réception", "Roulade", "Pattes de Chat", "Chute Légère", "Plume", "Apesanteur"]),
    Serie("PURIFICATION", "Sang Pur", DEFENSE, chance_purge([3, 5, 8, 11, 15, 20]), [],
          noms=["Sang Clair", "Sang Sain", "Sang Purifié", "Antidote Vivant", "Sang Sacré", "Pureté Absolue"]),
    Serie("GIANT_WARD", "Défi des Géants", DEFENSE, contre_plus_fort([5, 8, 12, 16, 20, 25]), [],
          noms=["Tête Haute", "Défi", "Cœur Vaillant", "Rempart des Humbles", "Bravoure", "Défi des Géants"]),
    Serie("DUELIST_WARD", "Garde du Duelliste", DEFENSE, contre_joueurs([3, 5, 8, 11, 14, 18]), [],
          noms=["Garde Haute", "Parade du Duelliste", "Garde de Bretteur", "Garde du Champion", "Garde du Maître d'Armes",
                "Garde Invaincue"]),
    # ---------------------------------------------------------------- COMBAT (Attaque)
    Serie("GIANT_SLAYER", "Tueur de Géants", ATTAQUE, cible_plus_forte([8, 12, 16, 22, 28, 35]), [],
          noms=["Chasseur de Grands", "Abatteur", "Tueur de Trolls", "Tueur de Géants", "Fléau des Titans", "Tueur de Colosses"]),
    Serie("BRUTAL_CRIT", "Critique Dévastateur", ATTAQUE,
          valeur([10, 15, 20, 30, 40, 50], "Tes coups critiques infligent {v} % de dégâts en plus."), [],
          noms=["Coup Net", "Coup Précis", "Coup Brutal", "Coup Dévastateur", "Frappe Fatale", "Anéantissement"]),
    Serie("DUELIST", "Duelliste", ATTAQUE, cible_joueur([3, 5, 8, 11, 14, 18]), [],
          noms=["Bretteur", "Escrimeur", "Duelliste", "Champion", "Maître d'Armes", "Lame Invaincue"]),
    Serie("VENOM_BLADE", "Lame Venimeuse", ATTAQUE, venin([8, 10, 12, 14, 16, 20], [2, 3, 4, 6, 8, 10]), [],
          noms=["Lame Souillée", "Lame Toxique", "Croc de Vipère", "Venin de Wyverne", "Lame Nécrosante", "Baiser de l'Hydre"]),
    Serie("CLEAVE", "Tourbillon", ATTAQUE, tourbillon([5, 8, 12, 16, 20, 25], 40), [],
          noms=["Large Coup", "Fauchage", "Moulinet", "Tourbillon", "Cyclone d'Acier", "Tempête de Lames"]),
    Serie("STUN_STRIKE", "Frappe Étourdissante", ATTAQUE, etourdir([2, 3, 4, 5, 6, 8]), [],
          noms=["Coup Sourd", "Choc", "Frappe Assommante", "Coup de Massue", "Fracas", "Frappe du Titan"]),
    # ---------------------------------------------------------------- PROTECTION (Defense)
    Serie("HEAVY_ARMOR", "Armure Lourde", DEFENSE, armure_lourde([1, 1.5, 2, 2.5, 3, 4]), [],
          noms=["Porteur de Mailles", "Fantassin", "Cuirassier", "Chevalier Lourd", "Forteresse Ambulante", "Colosse d'Acier"]),
    Serie("FIRST_HIT_WARD", "Garde Préparée", DEFENSE, garde_preparee([20, 30, 40, 50, 60, 70]), [],
          noms=["Vigilance", "Aux Aguets", "Garde Prête", "Sentinelle", "Vétéran Averti", "Œil du Gardien"]),
    Serie("GUARDIAN", "Protecteur", DEFENSE,
          valeur([2, 3, 4, 5, 6, 8], "Les membres de ton groupe à moins de 10 blocs subissent -{v} % de dégâts."), [],
          noms=["Compagnon", "Protecteur", "Gardien", "Bouclier du Groupe", "Rempart Vivant", "Égide des Siens"]),
    Serie("UNSHAKABLE", "Inébranlable", DEFENSE, recul([15, 25, 35, 50, 65, 80]), [],
          noms=["Pieds Ancrés", "Roc", "Enraciné", "Montagne", "Inébranlable", "Pilier du Monde"]),
    # ---------------------------------------------------------------- XP ET GAINS (Chance)
    Serie("MENTOR", "Mentor", CHANCE,
          valeur([3, 5, 8, 11, 15, 20], "Les membres de ton groupe à moins de 30 blocs gagnent +{v} % d'XP en tuant."), [],
          noms=["Conseiller", "Instructeur", "Mentor", "Maître", "Grand Maître", "Légende Vivante"]),
    Serie("FAST_LEARNER", "Apprenti Prodige", CHANCE,
          valeur([5, 10, 15, 20, 30, 40], "{v} % de chance qu'un déclenchement compte double pour la maîtrise de tes passifs."), [],
          noms=["Élève Attentif", "Apprenti Doué", "Prodige", "Génie", "Virtuose", "Maître Inné"]),
    Serie("FORTUNE", "Fortune", CHANCE,
          valeur([3, 5, 8, 11, 15, 20], "+{v} % d'or gagné (primes, contrats de monstres, récompenses de quêtes et de failles)."), [],
          noms=["Petite Chance", "Bourse Ronde", "Bonne Fortune", "Main d'Or", "Fortune des Rois", "Corne d'Abondance"]),
    Serie("GREEN_THUMB", "Main Verte", CHANCE,
          valeur([5, 8, 12, 16, 20, 25], "{v} % de chance d'obtenir une récolte de plus sur une culture mûre."), [],
          noms=["Jardinier", "Cultivateur", "Main Verte", "Fermier Émérite", "Maître des Récoltes", "Cœur de la Terre"]),
    Serie("LUMBERJACK", "Bûcheron", CHANCE,
          valeur([5, 8, 12, 16, 20, 25], "{v} % de chance d'obtenir une bûche de plus en coupant un tronc."), [],
          noms=["Coupeur", "Bûcheron", "Hache Sûre", "Maître Bûcheron", "Abatteur des Forêts", "Seigneur des Bois"]),
    # ---------------------------------------------------------------- CONTRE LES STATUTS (2026-11-29, package statuts)
    # Valeurs lues par Statuts.java (PassiveHooks.value) ; Echine Droite par RuneAuraSystem (degres de soumission).
    Serie("IRON_SPIRIT", "Esprit d'Acier", DEFENSE,
          valeur([10, 15, 20, 30, 40, 50], "Durée des malédictions subies -{v} %."), [],
          noms=["Esprit Ferme", "Esprit Tenace", "Esprit Trempé", "Esprit d'Acier", "Esprit Indomptable", "Esprit Inaltérable"]),
    Serie("UNBENDING_SOUL", "Âme Inflexible", DEFENSE,
          valeur([5, 8, 12, 16, 22, 30], "{v} % de chance d'ignorer une malédiction."), [],
          noms=["Âme Têtue", "Âme Fière", "Âme Inflexible", "Âme Bénie", "Âme Sacrée", "Âme Intouchable"]),
    Serie("HARDENED_BODY", "Corps Endurci", DEFENSE,
          valeur([10, 15, 20, 30, 40, 50], "Les malus de stats des statuts (malédictions et effets) sont réduits de {v} %."), [],
          noms=["Peau Dure", "Corps Robuste", "Corps Endurci", "Corps de Fer", "Corps d'Airain", "Corps Immuable"]),
    Serie("RESILIENCE", "Résilience", DEFENSE,
          valeur([5, 8, 10, 13, 16, 20], "Quand un effet de combat prend fin, tu y es immunisé pendant {v} s."), [],
          noms=["Endurant", "Coriace", "Résilient", "Increvable", "Indestructible", "Inaltérable"]),
    Serie("DEFIANT_GAZE", "Regard du Défi", DEFENSE,
          valeur([20, 35, 50, 65, 80, 100], "Durée de la Peur -{v} % (immunisé à 100 %)."), [],
          noms=["Sang-Froid", "Nerfs Solides", "Regard Ferme", "Cœur de Lion", "Sans Peur", "Regard du Défi"]),
    Serie("CURSE_REFLECT", "Renvoi du Mal", DEFENSE,
          valeur([3, 5, 8, 11, 15, 20], "{v} % de chance de renvoyer une malédiction à celui qui l'a lancée."), [],
          noms=["Contre-Charme", "Miroir Terni", "Miroir Clair", "Renvoi", "Miroir Sacré", "Retour à l'Envoyeur"]),
    Serie("STRAIGHT_SPINE", "Échine Droite", DEFENSE,
          valeur([1, 1, 2, 2, 3, 4], "L'aura de dignité d'un autre te fait plier de {v} degré(s) de moins (et ses malus avec)."), [],
          noms=["Nuque Raide", "Dos Droit", "Tête Haute", "Échine Droite", "Fierté Inébranlable", "Genou Jamais Plié"]),

    # ================================================================ 3e LOT (2026-12-19) : arts martiaux (docs/plan-magic-emperor.md,
    # « peux tu tous creer ? »). Effets existants du moteur, rangs ramenes a 6 ; le Reseau des Myriades de Souffles (Kage)
    # attend un systeme de reperage partage, il n'est pas cree (pas de passif qui ne fait rien).
    Serie("HEAVENLY_DEMON_ART", "Grande Transformation du Démon Céleste", MAGIE, mana_au_coup([20, 25, 30, 35, 40, 45], [3, 4, 6, 8, 10, 12]), [],
          noms=["Souffle Démoniaque", "Veine Démoniaque", "Cœur Démoniaque", "Transformation Démoniaque", "Démon Éveillé",
                "Démon Céleste"]),
    Serie("DEMON_BODY", "Raffinement du Corps Démoniaque", VIE,
          stats("AUCUN", ("VITALITY", "MULT", [2, 4, 5, 6, 8, 10]), ("ENDURANCE_DEFENSE", "FLAT", [1, 2, 3, 4, 5, 6])), [],
          noms=["Corps Trempé", "Corps Raffiné", "Os Démoniaques", "Chair Démoniaque", "Corps Démoniaque", "Corps du Démon Céleste"]),
    Serie("BLOOD_HEART", "Cœur de Sang", VIE, vol_de_vie([1, 1.5, 2, 2.5, 3, 4]), [],
          noms=["Sang Chaud", "Sang Vif", "Sang Avide", "Cœur Rouge", "Cœur Pourpre", "Cœur de Sang"]),
    Serie("TYRANT_BODY", "Corps du Tyran Impérial", DEFENSE,
          stats("AUCUN", ("ENDURANCE_DEFENSE", "FLAT", [1.5, 3, 4.5, 6, 7.5, 9]), ("VITALITY", "MULT", [1, 2, 3, 4, 6, 10])), [],
          noms=["Corps Robuste", "Corps d'Airain", "Corps Doré", "Corps Royal", "Corps Impérial", "Corps du Tyran"]),
    Serie("DRAGON_SCALES", "Armure d'Écailles du Dragon", DEFENSE,
          resistance(["Physical", "Slashing", "Bludgeoning"], [3, 4, 5, 8, 10, 12], "physiques"), [],
          noms=["Peau Rêche", "Écailles Naissantes", "Écailles de Cuivre", "Écailles d'Or", "Écailles Inversées", "Armure du Dragon"]),
    Serie("SWORD_HEART", "Cœur d'Épée", ATTAQUE,
          arme(["sword", "katana", "sabre", "saber", "bokken"], [], "une épée", [2, 4, 6, 8, 10, 12]), [],
          noms=["Lame Docile", "Lame Fidèle", "Lame Vivante", "Lame Sœur", "Lame de l'Âme", "Cœur d'Épée"]),
    Serie("QILIN_FORCE", "Force du Qilin", ATTAQUE, mains_nues([4, 8, 12, 16, 20, 25]), [],
          noms=["Poing Ferme", "Poing de Pierre", "Poing de Fer", "Poing de Bronze", "Poing du Qilin", "Force du Qilin"]),
    Serie("TWO_SOULS", "Art des Deux Âmes", DEFENSE,
          valeur([10, 15, 20, 25, 30, 35], "Durée de la Peur et de l'Aveuglement -{v} %."), [],
          noms=["Âme Double", "Âme Jumelle", "Âme Sœur", "Seconde Âme", "Âme Gardienne", "Deux Âmes"]),
    Serie("AZURE_FLAME", "Flamme Azur Primordiale", MAGIE,
          valeur([10, 15, 20, 25, 30, 40], "Durée de l'Esprit Embrumé -{v} %."), [],
          noms=["Étincelle Azur", "Flamme Pâle", "Flamme Bleue", "Flamme Azur", "Flamme Céleste", "Flamme Primordiale"]),
]

# Anciens passifs supprimes (ne faisaient rien, faisaient doublon avec une rune, ou rang Divin isole).
SUPPRIMES = {
    # vitesse d'attaque : stat jamais lue par le jeu
    "DUELIST_SWIFTNESS", "COMBATANT_SWIFTNESS", "WARRIOR_SWIFTNESS", "BERSERKER_SWIFTNESS", "DEMIGOD_SWIFTNESS",
    "GOD_SLAYER_SWIFTNESS", "CREATOR_SWIFTNESS",
    "LIGHT_REFLEXES", "THUNDER_REFLEXES", "LIGHTNING_REFLEXES", "DIVINE_REFLEXES", "COSMIC_REFLEXES",
    # portee de detection / invisibilite : stats jamais lues
    "EAGLE_EYE", "HAWK_EYE", "EAGLE_VISION", "OMNISCIENT_VISION", "ALL_SEEING_EYE", "GENESIS_VISION", "CREATOR_VISION",
    "PSYCHIC_AWARENESS", "MIND_READER", "SOUL_READER", "TRUE_SIGHT", "OMNI_SIGHT", "ABSOLUTE_SIGHT",
    # faux actifs (mana + recharge) : le role des runes
    "TRACKER", "MASTER_TRACKER", "KODA_JUDGMENT", "MAUVAIS_PRESAGE", "DETECTIONOFVITALPOINTS",
    # divins isoles (le Divin est reserve aux Anges et Peches)
    "DYNA_AEGIS", "MANA_HEART",
    # aura de dignite passive (remplacee par la Rune d'Aura)
    "DIGNITY_AURA", "DIGNITY_AURA_1", "DIGNITY_AURA_2", "DIGNITY_AURA_3", "DIGNITY_AURA_4", "DIGNITY_AURA_5",
    "BATON_MAGIQUE",
}

# Les 7 Peches et 7 Anges restent des passifs uniques (Divin), un seul a la fois.
DIVINS = ["PECHE_ORGUEIL", "PECHE_COLERE", "PECHE_AVARICE", "PECHE_ENVIE", "PECHE_LUXURE", "PECHE_GOURMANDISE", "PECHE_PARESSE",
          "ANGE_HUMILITE", "ANGE_PATIENCE", "ANGE_TEMPERANCE", "ANGE_CHARITE", "ANGE_BIENVEILLANCE", "ANGE_CHASTETE",
          "ANGE_DILIGENCE"]

# Metiers : (id conserve pour les sauvegardes et la progression, nom, etabli, qualite, objet du parchemin)
METIERS = [
    ("ARTISANAT", "Artisanat", "tous les établis (passe-partout)", "Rare", "Eldanior_Parchemin_Metier_Artisanat"),
    ("CRAFT_ARTISAN_BASE", "Artisan", "l'établi de base", "Common", "Eldanior_Parchemin_Metier_Artisan"),
    ("CRAFT_CUISINE", "Cuisine", "l'établi de cuisine", "Uncommon", "Eldanior_Parchemin_Metier_Cuisine"),
    ("CRAFT_FONDERIE", "Fonderie", "le fourneau", "Epic", "Eldanior_Parchemin_Metier_Fonderie"),
    ("CRAFT_ARMURERIE", "Armurerie", "l'établi d'armurier", "Epic", "Eldanior_Parchemin_Metier_Armurerie"),
    ("CRAFT_FORGE_ARMES", "Forge d'Armes", "l'établi d'armes", "Epic", "Eldanior_Parchemin_Metier_Forge_Armes"),
    ("CRAFT_FORGE_DIVINE", "Forge Divine", "la Forge Divine (artefacts)", "Legendary", "Eldanior_Parchemin_Metier_Forge_Divine"),
    ("CRAFT_TANNERIE", "Tannerie", "la tannerie", "Uncommon", "Eldanior_Parchemin_Metier_Tannerie"),
    ("CRAFT_ALCHIMIE", "Alchimie", "l'établi d'alchimie", "Rare", "Eldanior_Parchemin_Metier_Alchimie"),
    ("CRAFT_SCIERIE", "Scierie", "la scierie", "Uncommon", "Eldanior_Parchemin_Metier_Scierie"),
    ("CRAFT_AGRICULTURE", "Agriculture", "l'établi de ferme", "Common", "Eldanior_Parchemin_Metier_Agriculture"),
    ("CRAFT_RECYCLAGE", "Recyclage", "l'établi de recyclage", "Uncommon", "Eldanior_Parchemin_Metier_Recyclage"),
    # 2026-12-06 : Couture (PNJ Artisans : Metier a tisser et Couture), cle du metier a tisser du jeu
    ("CRAFT_COUTURE", "Couture", "le métier à tisser", "Uncommon", "Eldanior_Parchemin_Metier_Couture"),
    # 2026-12-06 : PNJ Artisans (Tailleur de pierre, Ebeniste, Pecheur), cles des ateliers sans etabli du jeu
    ("CRAFT_MACONNERIE", "Maçonnerie", "l'atelier du tailleur de pierre", "Uncommon", "Eldanior_Parchemin_Metier_Maconnerie"),
    ("CRAFT_EBENISTERIE", "Ébénisterie", "l'atelier de l'ébéniste", "Uncommon", "Eldanior_Parchemin_Metier_Ebenisterie"),
    ("CRAFT_PECHE", "Pêche", "la pêcherie", "Common", "Eldanior_Parchemin_Metier_Peche"),
    # 2026-12-06 : Arcaniste (PNJ Artisan de la magie : bâtons, baguettes, grimoires, totems, clés de portail)
    ("CRAFT_ARCANES", "Arcanes", "l'atelier de l'arcaniste", "Rare", "Eldanior_Parchemin_Metier_Arcanes"),
]
