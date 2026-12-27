"""Techniques martiales (2026-12-19, docs/plan-magic-emperor.md v3) : 35 techniques actives et bascules de la voie martiale.

Corrige le 2026-12-20 (demande de l'utilisateur) : ce sont des TECHNIQUES MARTIALES, pas des techniques de famille ni de clan.
- Toutes les classes de la voie martiale (8 classes, de l'Apprenti au Dieu Martial) peuvent les apprendre ; niveau du
  personnage requis a la lecture du manuel (ArtsMartiaux.LEVELS, ecrit par apres()).
- Manuel de la voie martiale Eldanior_Manuel_Luo_<Id> (Empire Luo > Arts Martiaux, gen_voie_martiale_objets.py, liste ARTS),
  rune rangee avec les competences de la voie (Empire Luo > Runes), type Luo. Jamais de manuel de magie.
- Les familles n'ont qu'UN manuel chacune (leur Mouvement) : rien ici ne s'y ajoute.
- Quatre sortes d'arts martiaux : deplacement, epee, Ki, renforcement. Transformations, avatars et invocations retires
  (Avatar du Demon de Sang, Transformation de l'Ancetre Dragon, Nid des Dragons Noirs).
- Bascules (Sang Sauvage, Foudre Pourpre) et techniques de sang : payees en PV (overrides : mana 0, raison donnee).
Mecaniques reprises de l'oeuvre, jamais ses noms.

Gestes : jeu Eldanior_Arts (scripts/runes/arts/gen_arts_anims.py) : gestes du jeu a mains nues + 8 gestes crees.
"""
import re

from common import R, SAFE, CASTS

CLS = "apprenti_arts_martiaux, disciple_martial, expert_martial, maitre_martial, grand_maitre_martial, saint_martial, maitre_supreme, dieu_martial"
FAM = "Techniques martiales"
PAGE_SUFFIX = ""

_A = "Eldanior_Arts"
CASTS.update({
    "arts_poing":   dict(animationSet=_A, charging="Garde", release="PoingAbattu", chargeTime=0.15, releaseTime=0.35, moveSpeed=0.8, releaseSound="SFX_Light_Melee_T2_Lunge"),
    "arts_doigt":   dict(animationSet=_A, charging="Garde", release="DoigtTendu", chargeTime=0.2, releaseTime=0.45, moveSpeed=0.5),
    "arts_oeil":    dict(animationSet=_A, charging="Garde", release="Oeil", chargeTime=0.15, releaseTime=0.6, moveSpeed=0.4, cameraEffect="Ability_Cast_Generic"),
    "arts_ciel":    dict(animationSet=_A, charging="Garde", release="MainsCiel", chargeTime=0.2, releaseTime=1.0, moveSpeed=0.0, cameraEffect="Ability_Cast_Generic"),
    "arts_entaille": dict(animationSet=_A, charging="Garde", release="Entaille", chargeTime=0.1, releaseTime=0.5, moveSpeed=0.5),
    "arts_uppercut": dict(animationSet=_A, charging="Garde", release="UppercutGauche", chargeTime=0.2, releaseTime=0.6, moveSpeed=0.4),
    "arts_avatar":  dict(animationSet=_A, charging="Garde", release="AvatarSang", chargeTime=0.1, releaseTime=0.8, moveSpeed=0.0, cameraEffect="Ability_Cast_Generic"),
    "arts_griffe":  dict(animationSet=_A, charging="Garde", release="GriffeMontante", chargeTime=0.15, releaseTime=0.4, moveSpeed=0.7, releaseSound="SFX_Light_Melee_T2_Lunge"),
    "arts_souffle": dict(animationSet=_A, charging="Garde", release="Souffle", chargeTime=0.2, releaseTime=0.6, moveSpeed=0.3),
    "arts_genou":   dict(animationSet=_A, charging="Garde", release="GenouTerre", chargeTime=0.1, releaseTime=1.0, moveSpeed=0.0, cameraEffect="Ability_Cast_Generic"),
    "arts_lame":    dict(animationSet=_A, charging="Garde", release="LamePlantee", chargeTime=0.4, releaseTime=0.8, moveSpeed=0.0, releaseSound="SFX_Longsword_Special_Impact"),
    "arts_pied":    dict(animationSet=_A, charging="Garde", release="PiedTornade", chargeTime=0.15, releaseTime=0.45, moveSpeed=0.8),
    "arts_ruee":    dict(animationSet=_A, charging="Garde", release="RueeAvant", chargeTime=0.3, releaseTime=0.35, moveSpeed=0.6),
    "arts_ruee_cote": dict(animationSet=_A, charging="Garde", release="RueeGauche", chargeTime=0.05, releaseTime=0.3, moveSpeed=1.0),
    "arts_salut":   dict(animationSet=_A, charging="Garde", release="Salut", chargeTime=0.1, releaseTime=0.6, moveSpeed=0.4),
    "arts_garde":   dict(animationSet=_A, charging="Garde", release="Garde", chargeTime=0.1, releaseTime=0.5, moveSpeed=0.6),
    "arts_bond":    dict(animationSet="Daggers", charging="Guard", release="Pounce", chargeTime=0.2, releaseTime=0.45, moveSpeed=0.8, releaseSound="SFX_Daggers_T1_Pounce"),
    "arts_bond_poing": dict(animationSet="Battleaxe", charging="DownstrikeCharging", release="DownstrikeLeap", chargeTime=0.25, releaseTime=0.5, moveSpeed=0.6),
    "epee_abattue": dict(animationSet="Sword", charging="SwingLeftCharging", release="SwingDownStrong", chargeTime=0.4, releaseTime=0.45, moveSpeed=0.3, releaseSound="SFX_Sword_T2_Swing_Down"),
    "epee_sceau":   dict(animationSet="Sword", charging="CastLeftCharging", release="CastLeft", chargeTime=0.25, releaseTime=0.4, moveSpeed=0.5, cameraEffect="Ability_Cast_Generic"),
    "epee_voute":   dict(animationSet="Sword", charging="Guard", release="Guard", chargeTime=0.05, releaseTime=0.2, moveSpeed=0.3),
    # 2026-12-20 : gestes des techniques a figures (le sort demarre avec le geste, phases du code alignees dessus)
    "arts_phenix":  dict(animationSet=_A, charging="Garde", release="AppelPhenix", chargeTime=0.1, releaseTime=1.75, moveSpeed=0.0, cameraEffect="Ability_Cast_Generic"),
    "arts_paumes":  dict(animationSet=_A, charging="Garde", release="PaumesDragon", chargeTime=0.1, releaseTime=1.1, moveSpeed=0.1),
    "arts_griffe_dragon": dict(animationSet=_A, charging="Garde", release="GriffeDragon", chargeTime=0.05, releaseTime=0.9, moveSpeed=0.7, releaseSound="SFX_Light_Melee_T2_Lunge"),
    # 2026-12-20 (2e vague) : gestes martiaux a la place des gestes de grimoire
    "arts_main":    dict(animationSet=_A, charging="Garde", release="MainSaisie", chargeTime=0.05, releaseTime=1.0, moveSpeed=0.4),
    "arts_etreinte": dict(animationSet=_A, charging="Garde", release="Etreinte", chargeTime=0.05, releaseTime=3.5, moveSpeed=0.15),
    "arts_paume":   dict(animationSet=_A, charging="Garde", release="PaumeFrappe", chargeTime=0.05, releaseTime=0.8, moveSpeed=0.8, releaseSound="SFX_Light_Melee_T2_Lunge"),
    "arts_cri":     dict(animationSet=_A, charging="Garde", release="Cri", chargeTime=0.05, releaseTime=1.25, moveSpeed=0.2, cameraEffect="Ability_Cast_Generic"),
    "arts_moisson": dict(animationSet=_A, charging="Garde", release="Moisson", chargeTime=0.05, releaseTime=1.35, moveSpeed=0.3),
    "arts_revers":  dict(animationSet=_A, charging="Garde", release="ReversDroit", chargeTime=0.1, releaseTime=0.5, moveSpeed=0.7),
    "arts_orbe":    dict(animationSet=_A, charging="Garde", release="PaumesDragon", chargeTime=0.05, releaseTime=1.1, moveSpeed=0.2),
    "arts_fleurs":  dict(animationSet=_A, charging="Garde", release="MainsCiel", chargeTime=0.1, releaseTime=1.6, moveSpeed=0.0, cameraEffect="Ability_Cast_Generic"),
    "arts_rugissement": dict(animationSet=_A, charging="Garde", release="Rugissement", chargeTime=0.1, releaseTime=2.0, moveSpeed=0.0, cameraEffect="Ability_Cast_Generic"),
})

# ---------------------------------------------------------------------------------------------------------------------
# Techniques d'epee en etapes (2026-12-20, 3e vague) : comme les signatures d'epee du jeu (Vortexstrike), la lame laisse une
# trainee de couleur (Server/Entity/Trails/Arts_Lame_*.json + la distorsion vanilla), luit pendant la preparation
# (Sword_Charged_Trail_Blade sur l'os Handle), la camera suit le coup, et le sort Java ("$spell") part a l'image d'impact du
# geste (instants releves dans les attaques d'epee vanilla : SwingDownStrong 0,36 s, estocs au debut du geste « Charged »).
_S = "Sword"


def _trail(tid):
    return {"PositionOffset": {"X": 0.8, "Y": 0, "Z": 0}, "RotationOffset": {"Pitch": 0, "Roll": 90, "Yaw": 0},
            "TargetNodeName": "Handle", "TrailId": tid}


def _lame(tid):
    return [_trail(tid), _trail("Sword_Distortion")]


def _on_blade(system, scale=1.0, x=0.0):
    return {"SystemId": system, "TargetNodeName": "Handle", "Scale": scale,
            "PositionOffset": {"X": x, "Y": 0}, "RotationOffset": {"Pitch": 0, "Roll": 0, "Yaw": 0}}


_GLOW = _on_blade("Sword_Charged_Trail_Blade")
_DASH = [_on_blade("Sword_Signature_Dash_Effect", x=-1.0),
         {"SystemId": "Sword_Signature_Dash_Trail", "TargetEntityPart": "Entity", "TargetNodeName": "Hip",
          "PositionOffset": {"Y": 0.5, "Z": 0.5}, "RotationOffset": {"Yaw": -90.0}}]
_TOUR = {"SystemId": "Sword_Signature_AoE", "Scale": 1, "TargetNodeName": "Hip", "TargetEntityPart": "Entity",
         "PositionOffset": {"Y": 1.0}}


def _g(aset, anim, t, speed=0.5, trails=None, parts=None, cam=None, snd=None, clear=False):
    """Geste (jeu aset, cle anim) tenu t secondes, avec ses effets."""
    e = {"ItemPlayerAnimationsId": aset, "ItemAnimationId": anim, "WaitForAnimationToFinish": False}
    if trails: e["Trails"] = trails
    if parts: e["Particles"] = parts
    if cam: e["CameraEffect"] = cam
    if snd: e["WorldSoundEventId"] = snd
    if clear: e["ClearAnimationOnFinish"] = True
    return {"Type": "Simple", "RunTime": t, "HorizontalSpeedMultiplier": speed, "Effects": e}


def _fx(t, speed=0.5, trails=None, parts=None, cam=None, snd=None):
    """Effets seuls (sans geste) pendant t secondes, en parallele d'un geste (comme Vortexstrike_Spin_Effect)."""
    e = {}
    if trails: e["Trails"] = trails
    if parts: e["Particles"] = parts
    if cam: e["CameraEffect"] = cam
    if snd: e["WorldSoundEventId"] = snd
    return {"Type": "Simple", "RunTime": t, "HorizontalSpeedMultiplier": speed, "Effects": e}


def _wait(t):
    return {"Type": "Simple", "RunTime": t}


def _par(*branches):
    return {"Type": "Parallel", "Interactions": [{"Interactions": list(b)} for b in branches]}


def _steps(*steps, **base):
    return dict(animationSet=_S, charging="Guard", release="Guard", chargeTime=0.1, releaseTime=0.1, moveSpeed=0.5,
                steps=list(steps), **base)


CASTS.update({
    # Lame Perce-Barriere : pointe ramenee en arriere (la lame luit), puis estoc en ruee : trainee blanche, sillage du jeu
    "epee_estoc_v3": _steps(
        _g(_S, "StabDashCharging", 0.35, 0.3, parts=[_GLOW], snd="SFX_Ability_Charged_Shot_Charge"),
        _par(["$spell"], [_g(_S, "StabDashCharged", 0.45, 0.6, trails=_lame("Arts_Lame_Blanche"), parts=_DASH,
                             cam="Sword_Stab", snd="SFX_Light_Melee_T2_Lunge", clear=True)])),
    # Frappe Brise-Ciel : lame levee a deux mains 0,6 s (Ki d'or qui brule le long de la lame), abattue : impact a 0,1 s
    "epee_brise_ciel": _steps(
        _g(_A, "LameLevee", 0.6, 0.25, parts=[_GLOW, _on_blade("Feu_Or", 0.45, 0.7)], snd="SFX_Ability_Charged_Shot_Charge"),
        _par([_wait(0.1), "$spell"], [_g(_A, "LameAbattue", 0.85, 0.2, trails=_lame("Arts_Lame_Or"),
                                         cam="Sword_Swing_Vertical", snd="SFX_Sword_T2_Swing_Down", clear=True)])),
    # Neuf Formes : garde prete, puis les neuf gestes (joues par le code) laissent une trainee blanche continue 2,75 s
    "epee_neuf_formes": _steps(
        _g(_S, "SwingLeftCharging", 0.15, 0.6, parts=[_GLOW]),
        _par(["$spell"], [_fx(2.75, 0.7, trails=_lame("Arts_Lame_Blanche"))])),
    # Envol Explosif : tour complet sur soi (tourbillon du jeu, camera qui tourne), armement, puis estoc ascendant en ruee
    "epee_envol": _steps(
        _par([_g(_S, "SpinRightCharging", 0.435, 0.3), _g(_S, "SpinRightCharged", 0.13, 0.3)],
             [_fx(0.565, 0.3, trails=_lame("Arts_Lame_Blanche"), parts=[_TOUR], cam="Sword_Spin", snd="SFX_Sword_T2_Signature_Part_1")]),
        _g(_S, "SpinRightStabDashCharging", 0.2, 0.2, parts=[_GLOW]),
        _par(["$spell"], [_g(_S, "SpinRightStabDashCharged", 0.45, 0.6, trails=_lame("Arts_Lame_Blanche"), parts=_DASH,
                             cam="Sword_Stab", snd="SFX_Sword_T2_Signature_Part_2", clear=True)])),
    # Deux Lunes : la pointe se charge, puis trace son cercle : trainee argent qui vire au noir
    "epee_lunes": _steps(
        _g(_S, "CastLeftCharging", 0.3, 0.5, parts=[_GLOW], cam="Ability_Cast_Generic"),
        _par(["$spell"], [_g(_S, "CastLeft", 0.5, 0.6, trails=_lame("Arts_Lame_Lune"), snd="SFX_Sword_T2_Swing", clear=True)])),
    # Lame de la Voute : garde haute TENUE 2 s (Ki pourpre sur la lame), puis la coupe : trainee pourpre (le code lance la lame
    # de Ki a 2,08 s, quand la lame passe devant)
    "epee_voute_v3": _steps(
        _par(["$spell"], [_g(_S, "Guard", 2.0, 0.25, parts=[_GLOW, _on_blade("Arts_Ki_Spectral", 0.5, 0.6)]),
                          _g(_S, "SwingLeftCharged", 0.45, 0.5, trails=_lame("Arts_Lame_Pourpre"),
                             cam="Sword_Swing_Diagonal_Right", snd="SFX_Longsword_Special_Swing", clear=True)])),
    # Sceau de l'Espace : lame levee puis plantee (image 28 = 0,47 s) ; le sceau part quand la pointe touche le sol
    "epee_espace": _steps(
        _par([_g(_A, "LamePlantee", 1.7, 0.0, clear=True)],
             [_fx(0.45, 0.0, trails=_lame("Arts_Lame_Azur"), parts=[_GLOW]),
              _fx(0.05, 0.0, cam="Impact_Strong", snd="SFX_Longsword_Special_Impact"), "$spell"])),
})

CATEGORY = "Eldanior_Empire_Luo.Runes"                     # avec les competences de la voie martiale
MARTIAL = ("apprenti_arts_martiaux, disciple_martial, expert_martial, maitre_martial, grand_maitre_martial, saint_martial, "
           "maitre_supreme, dieu_martial")                 # les 8 classes de la voie martiale (comme Rune_KiEpee)
SORTES = {"deplacement": "de déplacement", "epee": "d'épée", "ki": "de Ki", "renforcement": "de renforcement"}
RAR_F = {"Uncommon": "peu commune", "Rare": "rare", "Epic": "épique", "Unique": "unique", "Legendaire": "légendaire"}


def T(niveau, sorte, id, nom, type, rar, cast, emblem, resume, description, manuel, kw=("Damage",), bal=None, cible="ennemis",
      hp_cost=None, toggle=False):
    """Une technique martiale : niveau requis, sorte (deplacement, epee, ki, renforcement). hp_cost : cout en PV a la place du mana."""
    description = re.sub(r"^(?:Art martial|Technique) [^.,]*", f"Technique {SORTES[sorte]} {RAR_F[rar]}", description, count=1)
    acces = f" Technique martiale : toutes les classes de la voie martiale, niveau {niveau}."
    r = R(id, nom, "Luo", rar, [], cast, emblem, resume, description, manuel + acces, kw=kw, bal=bal, cible=cible)
    r["niveau"], r["sorte"] = niveau, sorte
    spec = {"classes": MARTIAL, "loot": {}, "category": CATEGORY, "manual": "Eldanior_Manuel_Luo_" + id[5:]}
    if toggle:
        spec["overrides"] = {"mana": 0, "cooldown": 1, "reason": "bascule (rallumer = eteindre) payee en PV chaque seconde, "
                                                                  "comme Renforcement du Corps"}
    elif hp_cost:
        spec["overrides"] = {"mana": 0, "cooldown": None, "reason": hp_cost}
    r["spec"] = spec
    return r


RUNES = [
    # ================================================================ A. Demon Celeste
    T(40, "ki", "Rune_GriffeDragonSpectral", "Rune de la Griffe du Dragon Spectral", "Luo", "Uncommon", "arts_poing", "GriffeSpectrale",
      "bond de 5 blocs sur l'ennemi vise, griffe : 130 degats + saignement 8 s ; x1,5 dans le dos.",
      "Art martial peu commun des ténèbres. Vous vous ramassez et bondissez de 5 blocs sur l'ennemi visé, puis votre main en "
      "griffe le lacère : 130 dégâts et 2 cumuls de Saignement (8 s). Dans le dos, les dégâts sont multipliés par 1,5.",
      "Un traité de griffes noires dont les pages portent des traces d'ongles.",
      ("Damage", "Melee", "Dash"), bal=(2, 1, 1, 2, 0, 0, 1, 2, 0, 1), cible="cible"),
    T(120, "deplacement", "Rune_EnvolDragonDemoniaque", "Rune de l'Envol du Dragon Démoniaque", "Luo", "Rare", "arts_bond", "EnvolDemoniaque",
      "bond en arc de 12 blocs vers le point vise, intouchable 0,6 s ; atterrissage : 80 degats a 3 blocs + ralenti.",
      "Art martial rare de l'air. Vous prenez votre élan et partez en arc vers le point visé, jusqu'à 12 blocs, intouchable "
      "pendant les 0,6 premières secondes. À l'atterrissage, les ennemis à 3 blocs subissent 80 dégâts et sont ralentis 3 s. "
      "Aucun dégât de chute.",
      "Quelques feuillets froissés, comme arrachés par le vent.",
      ("Dash", "Damage", "Aoe"), bal=(1, 3, 0, 3, 1, 1, 2, 1, 0, 1), cible="zone"),
    T(260, "ki", "Rune_HurlementDragonSpectral", "Rune du Hurlement du Dragon Spectral", "Luo", "Epic", "cri", "HurlementSpectral",
      "cone de 10 blocs : 250 degats qui ignorent l'armure + peur 2 s ; achève un monstre non-boss sous 12 % de PV.",
      "Art martial épique des ténèbres. Vous inspirez puis hurlez comme un dragon : dans un cône de 10 blocs devant vous, les "
      "ennemis subissent 250 dégâts qui ignorent l'armure et fuient de peur 2 s. Un monstre (non boss) sous 12 % de ses PV "
      "meurt sur le coup." + SAFE,
      "Un rouleau noir. Le lire à voix haute fait trembler la flamme des chandelles.",
      ("Damage", "Aoe", "Control"), bal=(3, 2, 1, 0, 2, 0, 3, 1, 0, 1), cible="cone"),
    T(180, "ki", "Rune_DoigtDeLaMort", "Rune du Doigt de la Mort", "Luo", "Rare", "arts_doigt", "DoigtMort",
      "trait instantane a 20 blocs : 260 degats qui ignorent armure et boucliers + esprit embrume.",
      "Art martial rare de l'espace. Vous tendez deux doigts vers votre cible : un trait d'espace plié la frappe aussitôt, "
      "jusqu'à 20 blocs, pour 260 dégâts qui passent l'armure et les boucliers, et lui embrume l'esprit (Esprit Embrumé).",
      "Une seule page, percée d'un trou net en son centre.",
      ("Damage", "Projectile"), bal=(3, 3, 0, 0, 1, 0, 1, 1, 0, 1), cible="cible"),
    T(300, "ki", "Rune_OeilDuVide", "Rune de l'Œil du Vide", "Luo", "Epic", "arts_oeil", "OeilVide",
      "echange votre place avec une cible a 25 blocs (non boss) ; elle est exposee 5 s (+20 % de degats subis) et ralentie.",
      "Art martial épique de l'espace. Vous couvrez votre œil droit puis le dévoilez sur une cible à 25 blocs (joueur ou "
      "monstre non boss) en vue directe : vous échangez vos places. À l'arrivée, elle est Exposée 5 s (+20 % de dégâts "
      "subis) et fortement ralentie.",
      "Un traité dont l'encre semble bouger quand on ne la regarde pas.",
      ("Teleport", "Control", "Debuff"), bal=(1, 3, 1, 3, 2, 0, 1, 1, 0, 2), cible="cible"),
    T(600, "ki", "Rune_ToucherDevorant", "Rune du Toucher Dévorant", "Luo", "Legendaire", "livre_onde", "ToucherDevorant",
      "saisit une cible a 8 blocs 3 s : immobilisee, 30 % de mana et d'endurance voles, 6 % de PV max par seconde (900 max).",
      "Art martial légendaire des ténèbres. Une main d'ombre jaillit de votre paume et saisit une cible à 8 blocs pendant 3 s : "
      "elle est immobilisée, vous lui volez 30 % de son mana et de son endurance actuels et elle perd 6 % de ses PV max par "
      "seconde (900 au plus), que vous récupérez. Un coup reçu de plus de 10 % de vos PV max rompt la prise.",
      "Un livre relié de peau sombre, froid au toucher, qui semble boire la chaleur des mains.",
      ("Damage", "Control", "Drain"), bal=(3, 1, 2, 0, 3, 0, 1, 1, 0, 2), cible="cible"),
    # ================================================================ B. Culte du Demon de Sang
    T(60, "ki", "Rune_LamesDeSang", "Rune des Lames de Sang", "Luo", "Uncommon", "livre", "LamesSang",
      "coute 4 % de vos PV : 3 croissants de sang en eventail, 15 blocs, 60 degats chacun + saignement.",
      "Art martial peu commun des ténèbres, payé de votre sang (4 % de vos PV actuels, aucun mana). D'un revers du bras, vous "
      "lancez trois croissants de sang en éventail qui filent sur 15 blocs : 60 dégâts et un cumul de Saignement à chaque "
      "ennemi touché.",
      "Un carnet aux pages tachées de rouge, qui sent le fer.",
      ("Damage", "Projectile"), bal=(1, 2, 0, 0, 0, 0, 2, 2, 0, 0), cible="eventail",
      hp_cost="technique du sang : 4 % des PV actuels a la place du mana (docs/plan-magic-emperor.md, question 3)"),
    T(140, "ki", "Rune_PaumeOmbreSanglante", "Rune de la Paume de l'Ombre Sanglante", "Luo", "Rare", "livre_onde", "PaumeSanglante",
      "pas glisse + paume : 180 degats + saignement + Sang Inverse 8 s (les soins recus blessent de 50 % du soin).",
      "Art martial rare des ténèbres. Vous glissez de 2 blocs et frappez de la paume au plexus : 180 dégâts, un cumul de "
      "Saignement et Sang Inversé pendant 8 s : chaque soin reçu par la cible lui inflige la moitié de ce soin en dégâts.",
      "Un manuel à l'encre brune. Une empreinte de main en couvre la première page.",
      ("Damage", "Melee", "Debuff"), bal=(2, 1, 2, 1, 1, 0, 1, 1, 0, 1), cible="cible"),
    T(100, "deplacement", "Rune_OmbreDeSang", "Rune de l'Ombre de Sang", "Luo", "Rare", "arts_entaille", "OmbreSang",
      "coute 5 % de vos PV : une ombre de sang court 40 blocs ; 12 s vous voyez les ennemis a 15 blocs d'elle ; relance : echange.",
      "Technique rare des ténèbres, payée de votre sang (5 % de vos PV actuels). Vous vous entaillez la paume : une ombre de "
      "sang file droit devant sur 40 blocs. Pendant 12 s, les ennemis à 15 blocs d'elle sont marqués pour vous seul. "
      "Relancez la rune pendant ce temps pour échanger votre place avec l'ombre (une fois). Si l'ombre est détruite, vous êtes "
      "épuisé.",
      "Un rouleau scellé de cire rouge, marqué du sceau d'un maître des ombres.",
      ("Scout", "Teleport"), bal=(0, 3, 3, 3, 0, 0, 0, 1, 0, 2), cible="aucune",
      hp_cost="technique du sang : 5 % des PV actuels a la place du mana (docs/plan-magic-emperor.md, question 3)"),
    T(250, "renforcement", "Rune_SangSauvage", "Rune du Sang Sauvage", "Luo", "Epic", "cri", "SangSauvage",
      "bascule : +30 % de degats et +20 % de vitesse d'attaque, coute 1,5 % des PV par seconde ; s'eteint sous 20 % de PV.",
      "Art martial épique de combat, à allumer et éteindre. Allumé, votre sang bout : +30 % de dégâts et +20 % de vitesse "
      "d'attaque, au prix de 1,5 % de vos PV max par seconde. Il s'éteint de lui-même sous 20 % de PV. À l'extinction, vous "
      "êtes épuisé 15 s.",
      "Un manuel aux pages rougies, comme cuites au soleil.",
      ("Buff", "Toggle"), bal=(2, 0, 3, 0, 0, 0, 0, 1, 0, 1), cible="soi", toggle=True),
    T(320, "ki", "Rune_MoissonDeSang", "Rune de la Moisson de Sang", "Luo", "Epic", "arts_uppercut", "MoissonSang",
      "consomme les saignements a 10 blocs : 80 degats par cumul (240 max), soigne de 50 % du total (30 % des PV max au plus).",
      "Art martial épique des ténèbres. Vous serrez le poing et appelez le sang versé : chaque ennemi qui saigne à 10 blocs "
      "perd tous ses cumuls de Saignement et subit 80 dégâts par cumul (240 au plus). Vous récupérez la moitié du total en "
      "PV, jusqu'à 30 % de vos PV max." + SAFE,
      "Un registre où chaque ligne est une goutte de sang séchée.",
      ("Damage", "Aoe", "Heal"), bal=(3, 2, 0, 0, 0, 1, 3, 1, 0, 2), cible="zone"),
    # ================================================================ C. Dragon d'Or
    T(160, "ki", "Rune_GriffeDragonDevorant", "Rune de la Griffe du Dragon Dévorant", "Luo", "Rare", "arts_griffe", "GriffeDevorante",
      "griffe montante a 3 blocs : 200 degats, la cible est tiree de 3 blocs vers vous et affaiblie.",
      "Art martial rare de combat. Votre main gauche monte en griffe, accroche l'ennemi devant vous (3 blocs) et le ramène : "
      "200 dégâts, tiré de 3 blocs vers vous et Affaibli 6 s (-15 % de dégâts infligés).",
      "Un manuel doré sur tranche, aux illustrations de serres.",
      ("Damage", "Melee", "Control"), bal=(2, 1, 1, 0, 2, 0, 1, 1, 0, 1), cible="cible"),
    T(180, "ki", "Rune_PaumeDragonRevenant", "Rune de la Paume du Dragon Revenant", "Luo", "Rare", "livre_onde", "PaumeRevenant",
      "cone de 6 blocs : 200 degats + projetes ; 1 s plus tard le souffle revient : ramenes a 2 blocs, 100 degats + ralentis.",
      "Technique rare de combat. Vos deux paumes poussent ensemble : dans un cône de 6 blocs, 200 dégâts et les ennemis sont "
      "projetés. Une seconde plus tard, vos mains ramènent le souffle : les cibles reviennent à 2 blocs de vous, subissent "
      "100 dégâts et sont fortement ralenties." + SAFE,
      "Un rouleau d'un maître du poing, noué d'un cordon d'or.",
      ("Damage", "Aoe", "Control"), bal=(2, 1, 1, 0, 2, 0, 2, 1, 0, 1), cible="cone"),
    T(280, "ki", "Rune_RugissementDragonRevenant", "Rune du Rugissement du Dragon Revenant", "Luo", "Epic", "cri", "RugissementRevenant",
      "rugissement a 8 blocs autour : 220 degats + projetes a 5 blocs + peur 1,5 s.",
      "Art martial épique draconique. Pieds écartés, vous rugissez tête levée : tous les ennemis à 8 blocs subissent 220 "
      "dégâts, sont projetés à 5 blocs et fuient de peur 1,5 s." + SAFE,
      "Un traité dont la couverture porte une gueule de dragon gravée.",
      ("Damage", "Aoe", "Control"), bal=(2, 2, 1, 0, 2, 0, 3, 1, 0, 0), cible="zone"),
    T(300, "renforcement", "Rune_EcaillesDOr", "Rune des Écailles d'Or", "Luo", "Epic", "arts_garde", "EcaillesOr",
      "8 s : bouclier de 25 % de vos PV max ; tant qu'il tient, les projectiles ne vous touchent pas.",
      "Art martial épique draconique. Avant-bras croisés, vous faites lever des écailles d'or sur votre peau : pendant 8 s, "
      "un bouclier absorbe jusqu'à 25 % de vos PV max, et tant qu'il tient, les projectiles ne vous font rien.",
      "Un manuel couvert d'écailles dorées cousues une à une.",
      ("Shield", "Buff"), bal=(0, 0, 2, 0, 0, 3, 0, 1, 0, 0), cible="soi"),
    T(450, "ki", "Rune_FlammeDoreeBruleCiel", "Rune de la Flamme Dorée Brûle-Ciel", "Luo", "Unique", "arts_souffle", "FlammeDoree",
      "souffle de flamme doree canalise 2 s, cone de 12 blocs : 6 x 70 degats + brulure 4 s ; l'herbe brule puis repousse.",
      "Art martial unique du feu. Mains en coupe devant la bouche, vous soufflez une flamme dorée pendant 2 s : dans un cône "
      "de 12 blocs, 6 vagues de 70 dégâts et une brûlure de 4 s. L'herbe et les feuilles touchées brûlent et repoussent "
      "après 30 s." + SAFE,
      "Un livre roussi aux coins, encore tiède, qui sent la braise.",
      ("Damage", "Aoe", "Channel", "Elemental"), bal=(3, 3, 1, 0, 0, 0, 3, 1, 1, 1), cible="cone"),
    # ================================================================ D. Epee Celeste (epee requise)
    T(150, "epee", "Rune_LamePerceBarriere", "Rune de la Lame Perce-Barrière", "Luo", "Rare", "epee_estoc_v3", "PerceBarriere",
      "estoc en ruee de 6 blocs : 200 degats ; retire tous les boucliers et la peau de pierre de la cible.",
      "Art martial rare de l'épée. Pointe en avant, vous foncez sur 6 blocs : le premier ennemi touché subit 200 dégâts et "
      "perd tous ses boucliers et sa Peau de Pierre.",
      "Un manuel d'escrime dont une page est transpercée de part en part.",
      ("Damage", "Melee", "Dash"), bal=(2, 2, 0, 2, 0, 0, 1, 1, 0, 1), cible="cible"),
    T(200, "epee", "Rune_FrappeBriseCiel", "Rune de la Frappe Brise-Ciel", "Luo", "Rare", "epee_brise_ciel", "BriseCiel",
      "taille verticale qui fend le sol sur 10 blocs : 240 degats a chaque ennemi + armure brisee.",
      "Art martial rare de l'épée. Lame levée à deux mains, vous l'abattez si fort que le sol se fend sur 10 blocs devant "
      "vous : 240 dégâts à chaque ennemi sur la ligne et Armure Brisée 8 s (+15 % de dégâts subis)." + SAFE,
      "Un traité fendu en deux, recousu au fil de cuivre.",
      ("Damage", "Aoe", "Debuff"), bal=(2, 2, 1, 0, 0, 0, 2, 1, 0, 0), cible="ligne"),
    T(280, "epee", "Rune_NeufFormesFleuve", "Rune des Neuf Formes du Fleuve", "Luo", "Epic", "epee_neuf_formes", "NeufFormes",
      "9 coups en 2,5 s sur la cible a 4 blocs : 8 x 35 puis la 9e forme, 220 degats qui ignorent la moitie de l'armure.",
      "Technique épique de l'épée. Vos neuf formes s'enchaînent seules en 2,5 s sur l'ennemi devant vous (4 blocs) : huit "
      "coups de 35 dégâts, puis la neuvième forme, une taille abattue de 220 dégâts qui ignore la moitié de l'armure. "
      "L'enchaînement s'arrête si vous êtes étourdi.",
      "Un rouleau d'un maître de l'épée, aux neuf caractères tracés d'un seul trait.",
      ("Damage", "Melee", "Combo"), bal=(3, 1, 1, 0, 0, 0, 1, 1, 0, 2), cible="cible"),
    T(320, "epee", "Rune_EnvolExplosif", "Rune de l'Envol Explosif", "Luo", "Epic", "epee_envol", "EnvolExplosif",
      "tour sur soi puis estoc ascendant en ruee de 4 blocs : 300 degats ; interrompt une cible qui incante et la desarme 2 s.",
      "Art martial épique de l'épée. Vous tournez sur vous-même puis jaillissez en estoc ascendant sur 4 blocs : 300 dégâts "
      "au premier ennemi touché. S'il préparait une compétence, elle est interrompue et il est désarmé 2 s.",
      "Un manuel aux marges couvertes de flèches et de tourbillons.",
      ("Damage", "Melee", "Interrupt"), bal=(3, 1, 0, 2, 2, 0, 1, 1, 0, 1), cible="cible"),
    T(350, "epee", "Rune_SceauDeuxLunes", "Rune du Sceau des Deux Lunes", "Luo", "Epic", "epee_lunes", "DeuxLunes",
      "marque une cible a 12 blocs 6 s (120 degats) ; si un membre du groupe la frappe : figee 2 s + 250 degats.",
      "Technique épique de l'épée. La pointe trace un cercle vers la cible (12 blocs) : 120 dégâts, et deux croissants, l'un "
      "blanc, l'autre noir, la marquent 6 s. Si un autre membre de votre groupe la frappe pendant ce temps, les croissants se "
      "referment : la cible est figée 2 s et subit 250 dégâts.",
      "Un rouleau à deux sceaux, l'un d'argent, l'autre de jais.",
      ("Damage", "Control", "Group"), bal=(2, 2, 2, 0, 2, 0, 1, 1, 0, 2), cible="cible"),
    T(450, "epee", "Rune_LameVoute", "Rune de la Lame de la Voûte", "Luo", "Unique", "epee_voute_v3", "LameVoute",
      "garde 2 s : les degats recus sont annules et mis en reserve (800 max), puis coupe en ligne de 12 blocs : reserve x 1,5.",
      "Technique unique de l'épée. Vous tenez une garde haute 2 s : les dégâts reçus sont annulés et mis en réserve, jusqu'à "
      "800. Puis vous libérez une coupe horizontale qui file en ligne sur 12 blocs : chaque ennemi subit la réserve "
      "multipliée par 1,5 (150 au moins)." + SAFE,
      "Un rouleau scellé d'un maître de l'épée, frappé d'une voûte étoilée.",
      ("Damage", "Defense", "Counter"), bal=(3, 2, 1, 0, 0, 3, 2, 1, 0, 2), cible="ligne"),
    T(650, "epee", "Rune_SceauEspace", "Rune du Sceau de l'Espace", "Luo", "Legendaire", "epee_espace", "SceauEspace",
      "lame plantee : zone de 10 blocs, ennemis figes 3 s, aucune ruee ni teleportation 8 s, puis 600 degats a ceux restes dedans.",
      "Technique légendaire de l'espace. Vous plantez votre lame dans le sol : au point visé, une zone de 10 blocs se fige. "
      "Les ennemis sont figés 3 s ; pendant 8 s, ceux qui sont dedans ne peuvent ni ruer ni se téléporter ; à la fin, chaque "
      "ennemi resté dans la zone subit 600 dégâts." + SAFE,
      "Le rouleau le plus ancien d'un maître de l'épée. L'air semble plus lourd autour de lui.",
      ("Damage", "Aoe", "Control"), bal=(3, 2, 3, 0, 3, 0, 3, 1, 0, 2), cible="zone"),

    # ================================================================ E. Qilin (mains nues)
    T(160, "ki", "Rune_PiedQilin", "Rune du Pied du Qilin", "Luo", "Rare", "arts_pied", "PiedQilin",
      "coup de pied tournant saute puis pied retourne : 2 x 110 degats, le second projette a 5 blocs.",
      "Technique rare de combat. Vous avancez de 2 blocs d'un coup de pied tournant sauté (110 dégâts), puis enchaînez un "
      "pied retourné (110 dégâts) qui projette l'ennemi à 5 blocs.",
      "Un rouleau d'un maître du poing, l'empreinte d'un sabot gravée sur le sceau.",
      ("Damage", "Melee"), bal=(2, 1, 0, 1, 1, 0, 1, 1, 0, 1), cible="cone"),
    T(300, "ki", "Rune_PoingQilin", "Rune du Poing du Qilin", "Luo", "Epic", "arts_bond_poing", "PoingQilin",
      "bond de 3 blocs puis poing au sol : 320 degats a 5 blocs + souleves + armure brisee ; etourdit 1,5 s sous 30 % de PV.",
      "Technique épique de la terre. Vous bondissez de 3 blocs vers le point visé et abattez le poing au sol à la retombée : "
      "les ennemis à 5 blocs subissent 320 dégâts, sont soulevés et ont l'Armure Brisée ; ceux sous 30 % de PV sont étourdis "
      "1,5 s." + SAFE,
      "Un rouleau d'un maître du poing, alourdi d'un poing de bronze en guise de fermoir.",
      ("Damage", "Aoe", "Control"), bal=(3, 1, 0, 1, 2, 0, 3, 1, 1, 1), cible="zone"),

    # ================================================================ F. Tonnerre
    T(50, "ki", "Rune_DoigtTonnerre", "Rune du Doigt du Tonnerre", "Luo", "Uncommon", "arts_doigt", "DoigtTonnerre",
      "eclair instantane a 20 blocs : 120 degats + vulnerable a la foudre 15 s.",
      "Art martial peu commun de la foudre. Vous pointez l'index : un éclair frappe aussitôt votre cible jusqu'à 20 blocs, "
      "120 dégâts, et la rend Vulnérable à la foudre 15 s.",
      "Une tablette de bambou noircie, qui picote les doigts.",
      ("Damage", "Elemental"), bal=(1, 3, 1, 0, 0, 0, 1, 2, 0, 0), cible="cible"),
    T(140, "ki", "Rune_BalayageDragonTempete", "Rune du Balayage du Dragon-Tempête", "Luo", "Rare", "lance_balaye", "BalayageTempete",
      "tour complet sur soi : 180 degats a 5 blocs autour + projetes + ralentis.",
      "Art martial rare de la foudre. Vous tournez sur vous-même, l'arme chargée d'éclairs : les ennemis à 5 blocs subissent "
      "180 dégâts, sont projetés et ralentis 3 s." + SAFE,
      "Une tablette de bambou gravée d'un dragon enroulé dans un nuage d'orage.",
      ("Damage", "Aoe", "Elemental"), bal=(2, 1, 0, 0, 1, 0, 3, 1, 0, 0), cible="zone"),
    T(180, "ki", "Rune_EmbrasementPourpre", "Rune de l'Embrasement Pourpre", "Luo", "Rare", "livre", "EmbrasementPourpre",
      "boule d'eclair violette lancee a 20 blocs, explose a 3 blocs : 160 degats + ralenti.",
      "Art martial rare de la foudre. Vous ramenez une boule d'éclair violette à l'épaule et la lancez : elle file sur 20 "
      "blocs et explose au premier contact, 160 dégâts et ralenti 3 s aux ennemis à 3 blocs." + SAFE,
      "Une tablette violacée, chaude comme une pierre au soleil.",
      ("Damage", "Projectile", "Aoe"), bal=(2, 3, 0, 0, 1, 0, 2, 1, 0, 0), cible="zone"),
    T(200, "renforcement", "Rune_FoudrePourpre", "Rune de la Foudre Pourpre", "Luo", "Epic", "cri", "FoudrePourpre",
      "bascule : +20 % de degats, +25 % de vitesse, coups qui rendent vulnerable a la foudre ; 1,5 % des PV par seconde.",
      "Art martial épique de la foudre, à allumer et éteindre. Allumé, la foudre court dans vos avant-bras : +20 % de dégâts, "
      "+25 % de vitesse de déplacement, et chaque coup rend la cible Vulnérable à la foudre ; il coûte 1,5 % de vos PV max "
      "par seconde et s'éteint de lui-même sous 20 % de PV.",
      "Une tablette fendue, dont la fissure luit d'un éclat pourpre.",
      ("Buff", "Toggle", "Elemental"), bal=(2, 0, 3, 1, 0, 0, 0, 1, 0, 1), cible="soi", toggle=True),
    T(450, "ki", "Rune_PhenixDevoreurCiel", "Rune du Phénix Dévoreur de Ciel", "Luo", "Unique", "arts_ruee", "PhenixDevoreur",
      "le corps devient eclair et file 15 blocs en ligne, intouchable : 450 degats a chaque ennemi traverse + vulnerable.",
      "Art martial unique de la foudre. Accroupi, une main au sol, votre corps se change en éclair et file 15 blocs en ligne "
      "droite, intouchable : chaque ennemi traversé subit 450 dégâts et devient Vulnérable à la foudre. Vous réapparaissez "
      "au bout de la ligne." + SAFE,
      "La dernière tablette du chef des bandits, ornée d'un oiseau de foudre.",
      ("Damage", "Dash", "Elemental"), bal=(3, 2, 0, 3, 0, 1, 2, 1, 0, 1), cible="ligne"),

    # ================================================================ G. Ame
    T(150, "ki", "Rune_MainFantome", "Rune de la Main Fantôme", "Luo", "Rare", "livre_onde", "MainFantome",
      "main spectrale : cible a 12 blocs tiree a 2 blocs de vous, 120 degats + desarmee 1 s.",
      "Art martial rare des ténèbres. Une main spectrale jaillit de la vôtre et saisit une cible à 12 blocs : elle est tirée "
      "à 2 blocs de vous, subit 120 dégâts et lâche sa garde (désarmée 1 s).",
      "Un traité de la vallée des enfers, dont les gravures de mains semblent se tendre vers le lecteur.",
      ("Damage", "Control"), bal=(1, 2, 0, 0, 2, 0, 1, 1, 0, 1), cible="cible"),
    T(420, "ki", "Rune_SceauVisageDemon", "Rune du Sceau du Visage Démoniaque", "Luo", "Unique", "arts_oeil", "VisageDemon",
      "cible a 15 blocs : 520 degats qui passent garde, esquive et boucliers + silence 3 s + esprit embrume x2.",
      "Technique unique des ténèbres. Vous ôtez un masque invisible de votre visage et le tendez vers une cible à 15 blocs : "
      "un masque d'ombre se plaque sur elle et se brise, 520 dégâts qui passent la garde, l'esquive et les boucliers, "
      "Silence 3 s et deux cumuls d'Esprit Embrumé.",
      "Un rouleau d'un maître des ombres, roulé autour d'un masque de bois sans visage.",
      ("Damage", "Control", "Debuff"), bal=(3, 2, 1, 0, 2, 0, 1, 1, 0, 1), cible="cible"),

    # ================================================================ H. Pas et formations
    T(120, "deplacement", "Rune_PasMilleReflets", "Rune du Pas des Mille Reflets", "Luo", "Rare", "arts_ruee_cote", "MilleReflets",
      "pas chasse de 6 blocs, 2 reflets restent 4 s et attirent les monstres ; votre prochain coup sous 3 s : +40 %.",
      "Technique rare de l'air. Vous glissez de 6 blocs dans la direction où vous marchez ; deux reflets de vous restent en "
      "arrière 4 s et attirent les monstres. Votre prochain coup dans les 3 s inflige 40 % de dégâts en plus.",
      "Un rouleau d'une maîtresse des fleurs, peint de silhouettes qui se dédoublent.",
      ("Dash", "Decoy", "Buff"), bal=(1, 2, 1, 3, 1, 1, 0, 1, 0, 1), cible="soi"),
    T(220, "deplacement", "Rune_VoileFleurs", "Rune du Voile des Fleurs Flottantes", "Luo", "Epic", "benir", "VoileFleurs",
      "zone de 8 blocs 8 s : allies +2 % de PV/s, saignement et poisons retires ; un ennemi qui entre est aveugle 2 s.",
      "Technique épique de la lumière. Vous tournez lentement, bras ouverts, et des pétales se mettent à tomber autour de vous "
      "pendant 8 s (8 blocs) : vous et vos alliés dedans récupérez 2 % de vos PV max par seconde et perdez Saignement et "
      "poisons ; un ennemi qui y entre est aveuglé 2 s (une fois)." + SAFE,
      "Un rouleau d'une maîtresse des fleurs, dont s'échappent des pétales séchés.",
      ("Heal", "Aoe", "Duration"), bal=(0, 2, 2, 0, 1, 2, 3, 1, 0, 0), cible="zone"),
    T(300, "renforcement", "Rune_FormationQuatrePoints", "Rune de la Formation des Quatre Points Cardinaux", "Luo", "Epic", "arts_salut", "QuatrePoints",
      "seulement a 4 membres du groupe a 12 blocs : 15 s de +15 % de degats et -10 % de degats subis pour les quatre.",
      "Art martial épique de combat, pour quatre. Poing contre paume, vous saluez vos frères d'armes : si au moins trois "
      "autres membres de votre groupe sont à 12 blocs ou moins, vous et eux gagnez 15 % de dégâts et 10 % de dégâts subis "
      "en moins pendant 15 s. Sinon, rien ne se passe et votre mana vous est rendu.",
      "Un manuel à quatre rubans, un par point cardinal.",
      ("Buff", "Group"), bal=(1, 2, 3, 0, 0, 2, 3, 1, 0, 2), cible="groupe"),
]


# Couleur de la lumiere des techniques d'epee (celle de leur trainee de lame) ; les autres prennent l'ecole de HABILLAGE.
ECOLE_EPEE = {"Rune_LamePerceBarriere": "blanc", "Rune_FrappeBriseCiel": "or", "Rune_NeufFormesFleuve": "blanc",
              "Rune_EnvolExplosif": "feu", "Rune_SceauDeuxLunes": "blanc", "Rune_LameVoute": "foudre", "Rune_SceauEspace": "ki"}


def apres(root):
    """Ecrit skills/runes/spells/ArtsMartiaux.java : niveau requis et sorte de chaque technique martiale."""
    import os
    lines = [f'            Map.entry("{r["id"]}", {r["niveau"]})' for r in RUNES]
    ecoles = {r["id"]: (HABILLAGE[r["id"]][1] if r["id"] in HABILLAGE else ECOLE_EPEE.get(r["id"], "blanc")) for r in RUNES}
    elines = [f'            Map.entry("{k}", "{v}")' for k, v in ecoles.items()]
    java = f'''package com.eldanior.system.skills.runes.spells;

import java.util.Map;

/**
 * Techniques martiales (2026-12-19, docs/plan-magic-emperor.md ; corrige le 2026-12-20) : toutes les classes de la voie martiale
 * les apprennent dans leur manuel Eldanior_Manuel_Luo_&lt;Id> (LuoManuels), au niveau du personnage indique ici.
 * GENERE par scripts/runes/familles/gen_familles.py new arts (arts.py) : modifier la conception, pas ce fichier.
 */
public final class ArtsMartiaux {{
    private ArtsMartiaux() {{}}

    public static final Map<String, Integer> LEVELS = Map.ofEntries(
{(","+chr(10)).join(lines)});

    /** Niveau requis pour apprendre cette technique martiale (0 si ce n'en est pas une). */
    public static int level(String runeId) {{ return runeId == null ? 0 : LEVELS.getOrDefault(runeId, 0); }}

    /** true si cette rune est une technique martiale de cette liste. */
    public static boolean is(String runeId) {{ return level(runeId) > 0; }}

    /**
     * Ecole de chaque technique (2026-12-20, 6e vague) : couleur de la lumiere posee sur le lanceur et des eclairs d'impact
     * (Lumieres.java, modeles Arts_Lueur_/Arts_Eclat_&lt;Ecole>).
     */
    public static final Map<String, String> ECOLES = Map.ofEntries(
{(","+chr(10)).join(elines)});

    /** Ecole de la technique (feu, or, foudre, ki, ombre, sang, fleurs, blanc), null si ce n'est pas une technique martiale. */
    public static String ecole(String runeId) {{ return runeId == null ? null : ECOLES.get(runeId); }}
}}
'''
    path = os.path.join(root, "src/main/java/com/eldanior/system/skills/runes/spells/ArtsMartiaux.java")
    with open(path, "w", encoding="utf-8") as f: f.write(java)
    print("  ArtsMartiaux.java :", len(lines), "techniques martiales")


# ======================================================================== refonte du 2026-12-20
# Demande de l'utilisateur : « il faut developper au maximum une competence [...] tu as cree une competence phenix, alors
# pourquoi je ne vois pas de phenix de feu lors de l'attaque ? ». Les techniques a creature montrent la creature (figures :
# scripts/runes/arts/gen_figures_martiales.py, Figure.java) ; chaque technique se deroule entierement meme sans ennemi.
REFONTE = {
    "Rune_PhenixDevoreurCiel": ("arts_phenix",
        "un phenix de feu jaillit de votre dos, fond sur les ennemis (450 degats chacun) et explose en gerbe de feu (250 a 4,5 blocs).",
        "Technique de Ki unique. Accroupi, une paume au sol, vous appelez le feu : les braises montent autour de vous (vous "
        "encaissez moitié moins pendant l'appel). Vous vous redressez bras au ciel et un phénix de feu jaillit de votre dos "
        "dans un cri, monte au-dessus de vous puis pique et file au ras du sol sur 26 blocs en s'incurvant vers les ennemis. "
        "Chacun de ceux qu'il traverse subit 450 dégâts de feu, est projeté en l'air, brûle 4 s et devient Vulnérable au feu "
        "15 s. Sa traînée laisse le sol en flammes 6 s. Au bout de sa course, il se cabre et explose : 250 dégâts à 4,5 blocs."),
    "Rune_PaumeDragonRevenant": ("arts_paumes",
        "double paume : un dragon d'or fonce sur 11 blocs (200 degats, projetes) puis revient en ramenant les survivants (100 + ralenti).",
        "Technique de Ki rare. En posture du cavalier, vous ramenez les paumes aux hanches puis les poussez ensemble : un dragon "
        "d'or jaillit de vos mains en rugissant et fonce droit devant sur 11 blocs. Chaque ennemi percuté subit 200 dégâts et est "
        "projeté. Au bout de sa course, le dragon fait demi-tour et revient vers vos paumes : ceux qu'il croise au retour sont "
        "ramenés à 2 blocs de vous, subissent 100 dégâts et sont fortement ralentis." + SAFE),
    "Rune_GriffeDragonSpectral": ("arts_griffe_dragon",
        "bond de 5 blocs ; un dragon de Ki spectral pique a travers la cible avec votre griffe : 130 degats + saignement, x1,5 dans le dos.",
        "Technique de Ki peu commune. Vous bondissez de 5 blocs sur l'ennemi visé, la main levée en griffe ; quand elle s'abat, "
        "un dragon de Ki spectral surgit dans votre dos et traverse la cible en piquant : trois entailles, 130 dégâts et 2 "
        "cumuls de Saignement (8 s). Dans le dos, les dégâts sont multipliés par 1,5."),
    "Rune_HurlementDragonSpectral": ("arts_rugissement",
        "un dragon spectral geant se dresse et rugit avec vous : onde en cone de 10 blocs, 250 degats sans armure + peur 2 s.",
        "Technique de Ki épique. Vous aspirez le Ki puis hurlez : un dragon de Ki spectral géant se dresse au-dessus de vous et "
        "rugit avec vous. L'onde part dans un cône de 10 blocs en arrachant la poussière du sol ; chaque ennemi qu'elle atteint "
        "subit 250 dégâts qui ignorent l'armure et fuit de peur 2 s. Un monstre (non boss) sous 12 % de ses PV meurt sur le "
        "coup." + SAFE),
    "Rune_EnvolDragonDemoniaque": (None,
        "un dragon de Ki vous emporte en arc sur 12 blocs, intouchable 0,6 s ; il s'ecrase a l'arrivee : 80 degats a 3 blocs.",
        "Technique de déplacement rare. Un dragon de Ki spectral surgit sous vos pieds et vous emporte en arc vers le point "
        "visé, jusqu'à 12 blocs, intouchable pendant les 0,6 premières secondes. À l'arrivée, il s'écrase devant vous et fend le "
        "sol : les ennemis à 3 blocs subissent 80 dégâts et sont ralentis 3 s. Aucun dégât de chute."),
    "Rune_GriffeDragonDevorant": ("arts_griffe_dragon",
        "un dragon d'or jaillit de votre griffe, mord l'ennemi a 6 blocs (200 degats) et le ramene a vous, affaibli.",
        "Technique de Ki rare. Votre main s'abat en griffe et un dragon d'or en jaillit : il fond sur l'ennemi visé (6 blocs), "
        "le mord (200 dégâts) et revient vers vous en le traînant ; la cible finit à vos pieds, Affaiblie 6 s (-15 % de dégâts "
        "infligés). Les joueurs et les boss sont mordus mais pas traînés."),
    "Rune_RugissementDragonRevenant": ("arts_rugissement",
        "un dragon d'or geant sort de terre et rugit en s'enroulant autour de vous : 220 degats a 8 blocs, projetes, peur 1,5 s.",
        "Technique de Ki épique. Le sol tremble, puis un dragon d'or géant jaillit de terre sous vos pieds, se dresse et rugit en "
        "s'enroulant autour de vous. L'onde part dans toutes les directions : chaque ennemi à 8 blocs qu'elle atteint subit 220 "
        "dégâts, est projeté à 5 blocs et fuit de peur 1,5 s." + SAFE),
    "Rune_PiedQilin": (None,
        "pied tournant saute puis pied retourne (2 x 110) : un qilin de feu jaillit de la jambe et charge 8 blocs.",
        "Technique de Ki rare. Vous avancez de 2 blocs d'un coup de pied tournant sauté qui laisse un arc de flammes (110 "
        "dégâts), puis enchaînez un pied retourné (110 dégâts, projection à 5 blocs) : un qilin de jade aux sabots de feu "
        "jaillit de votre jambe et charge au galop sur 8 blocs, renversant ceux qu'il percute (55 dégâts) et laissant des "
        "empreintes de feu."),
    "Rune_PoingQilin": (None,
        "bond puis poing au sol : 320 degats a 5 blocs + armure brisee ; un qilin sort de la faille et charge 10 blocs (160).",
        "Technique de Ki épique. Vous bondissez de 3 blocs et abattez le poing au sol à la retombée : la terre se fend en croix, "
        "les ennemis à 5 blocs subissent 320 dégâts, sont soulevés et ont l'Armure Brisée ; ceux sous 30 % de PV sont étourdis "
        "1,5 s. Un qilin de jade aux sabots de feu sort alors de la faille et charge sur 10 blocs en fendant la terre : 160 "
        "dégâts et projection à ceux qu'il percute." + SAFE),
    # 2e vague (2026-12-20) : chaque technique montre ce qu'elle fait, en phases calees sur son geste
    "Rune_MainFantome": ("arts_main",
        "une main d'ombre geante file saisir l'ennemi (12 blocs) et le ramene a 2 blocs : 120 degats + desarme 1 s.",
        "Technique de Ki rare. Vous tendez le bras : une main d'ombre géante jaillit de votre paume et file vers l'ennemi visé "
        "(12 blocs). Elle se plaque sur lui et le tient ; quand vous ramenez le bras, elle revient en le traînant jusqu'à 2 blocs "
        "devant vous : 120 dégâts et il lâche sa garde (désarmé 1 s). Sans cible, la main file droit devant et saisit le premier "
        "ennemi qu'elle croise. Joueurs et boss sont saisis et frappés, mais pas traînés."),
    "Rune_ToucherDevorant": ("arts_etreinte",
        "une main d'ombre geante sort de terre et etreint l'ennemi 3 s : vol de mana/endurance, 6 % de PV par seconde rendus.",
        "Technique de Ki légendaire. Le sol se fend d'ombre sous l'ennemi visé (8 blocs) et une main d'ombre géante en sort dans "
        "son dos pour l'envelopper. Pendant 3 s, elle le tient immobile et se serre à chaque seconde : à la prise, 30 % de son "
        "mana et de son endurance vous reviennent ; à chaque serrement, il perd 6 % de ses PV max (900 au plus en tout), qui "
        "remontent jusqu'à vous en un filet d'ombre. Puis la main replonge dans le sol. Un coup reçu de plus de 10 % de vos PV "
        "max rompt la prise."),
    "Rune_PaumeOmbreSanglante": ("arts_paume",
        "pas glisse + paume : une main de sang traverse la cible (180 degats, saignement, Sang Inverse 8 s).",
        "Technique de Ki rare. Vous glissez de 2 blocs et frappez de la paume : l'empreinte de votre main jaillit en une main de "
        "sang géante qui traverse l'ennemi et file 5 blocs derrière lui. Il subit 180 dégâts, un cumul de Saignement et Sang "
        "Inversé pendant 8 s : chaque soin qu'il reçoit lui inflige la moitié de ce soin en dégâts. Sans ennemi au contact, la "
        "main de sang frappe le premier qu'elle croise."),
    "Rune_MoissonDeSang": ("arts_moisson",
        "main levee : une main de sang geante recolte le sang des ennemis qui saignent (80 par cumul) et vous soigne.",
        "Technique de Ki épique. Vous levez la main en griffe : de chaque ennemi qui saigne à 10 blocs, des filets de sang "
        "montent vers elle et une main de sang géante se forme au-dessus de vous. Quand vous refermez le poing, elle plonge et "
        "se brise au sol : chez chaque ennemi qui saignait, le sang explose — il perd ses cumuls de Saignement et subit 80 "
        "dégâts par cumul (240 au plus). Le sang récolté vous revient : vous récupérez la moitié du total (30 % de vos PV max au "
        "plus)."),
    "Rune_SceauVisageDemon": (None,
        "vous arrachez un masque de demon de votre visage : il se plaque sur l'ennemi (15 blocs) et se brise, 520 degats + silence.",
        "Technique de Ki unique. Votre main passe devant votre visage et en arrache un masque de démon aux cornes d'os, aux yeux "
        "de braise. Il fixe l'ennemi visé (15 blocs), fond sur lui et se plaque sur son visage, le figeant un instant, puis se "
        "brise : 520 dégâts qui passent la garde, l'esquive et les boucliers, Silence 3 s et deux cumuls d'Esprit Embrumé. Sans "
        "cible, le masque se brise sur le premier ennemi qu'il croise."),
    "Rune_LamesDeSang": ("arts_revers",
        "coute 4 % de vos PV : 3 croissants de sang en eventail, 15 blocs, 60 degats chacun + saignement.",
        "Technique de Ki peu commune, payée de votre sang (4 % de vos PV actuels, aucun mana). D'un revers du bras, vous lancez "
        "trois croissants de sang en éventail qui filent sur 15 blocs en semant des gouttes ; chacun s'ouvre sur le premier "
        "ennemi touché : 60 dégâts et un cumul de Saignement."),
    "Rune_DoigtDeLaMort": (None,
        "une aiguille de Ki du vide part de l'index et transperce la cible (20 blocs) : 260 degats sans armure + esprit embrume.",
        "Technique de Ki rare. Le Ki du vide se ramasse au bout de votre index, puis d'une pichenette vous tirez une aiguille de "
        "Ki longue et fine qui transperce l'ennemi visé (20 blocs) de part en part : 260 dégâts qui passent l'armure et les "
        "boucliers, et un cumul d'Esprit Embrumé. Sans cible, l'aiguille file dans l'axe de votre regard et perce le premier "
        "ennemi qu'elle croise."),
    "Rune_OeilDuVide": (None,
        "un oeil du vide s'ouvre au-dessus de la cible (25 blocs) : vous echangez vos places ; elle est exposee et ralentie.",
        "Technique de Ki épique. Vous couvrez votre œil puis l'ouvrez : un œil du vide géant s'ouvre au-dessus de l'ennemi visé "
        "(25 blocs, en vue directe, pas un boss) et le fixe. Le vide vous avale tous les deux et vous recrache à la place l'un de "
        "l'autre : il est Exposé 5 s (+20 % de dégâts subis) et Ralenti 4 s."),
    "Rune_DoigtTonnerre": (None,
        "l'index pointe : la foudre tombe du ciel sur la cible (20 blocs) : 120 degats de foudre + vulnerable a la foudre.",
        "Technique de Ki peu commune. Des étincelles courent le long de votre bras jusqu'à l'index ; le ciel s'éclaire au-dessus "
        "de l'ennemi visé (20 blocs), puis la foudre tombe sur lui tandis qu'un arc jaillit de votre doigt : 120 dégâts de foudre "
        "et Vulnérable à la foudre 15 s. Sans cible, la foudre tombe au point visé."),
    "Rune_FlammeDoreeBruleCiel": (None,
        "souffle de flammes d'or 2 s en cone de 12 blocs (suit le regard) : 6 x 70 degats de feu + brulure ; le sol brule.",
        "Technique de Ki unique. Vous aspirez le Ki d'or, puis soufflez un torrent de flammes d'or dont le front avance jusqu'à "
        "12 blocs ; le cône (60°) suit votre regard pendant 2 s. Six vagues : chaque ennemi pris dedans subit 70 dégâts de feu "
        "et brûle 4 s. L'herbe calcinée et les plantes brûlées reprennent leur place après 30 s."),
    "Rune_BalayageDragonTempete": (None,
        "un dragon-tempete fait le tour de vous : chaque ennemi a 5 blocs, 180 degats de foudre, projete, ralenti.",
        "Technique de Ki rare. D'un balayage tournoyant, vous appelez un dragon-tempête parcouru d'éclairs qui fait un tour "
        "complet autour de vous à hauteur de buste : chaque ennemi à 5 blocs est frappé au moment où il passe devant lui — 180 "
        "dégâts de foudre, projeté, Ralenti 3 s. Puis le dragon s'envole en spirale et disparaît dans un coup de tonnerre."),
    "Rune_EmbrasementPourpre": ("arts_orbe",
        "une boule de foudre pourpre se forme entre vos paumes puis part (20 blocs) : eclate a 3 blocs, 160 degats + ralenti.",
        "Technique de Ki rare. Paumes aux hanches, vous condensez une boule de foudre pourpre qui grossit en crépitant, puis la "
        "poussez droit devant : elle file sur 20 blocs en tournoyant, lançant des arcs vers les ennemis qu'elle frôle. Au premier "
        "ennemi, contre un mur ou au bout de sa course, elle éclate : 160 dégâts de foudre et Ralenti 3 s à 3 blocs."),
    "Rune_SangSauvage": ("arts_cri",
        "bascule : votre sang bout (+40 % de degats), 1,5 % de PV par seconde ; epuise a l'extinction.",
        "Technique de renforcement épique, payée de votre sang. Vous inspirez et poussez un cri : votre sang bout et jaillit, le "
        "sol se fend sous vos pieds. Tant qu'elle brûle, +30 % de dégâts, plus 10 % à la place de la vitesse d'attaque, une "
        "vapeur de sang s'échappe de vos épaules et chacun de vos coups fait gicler le sang ; elle coûte 1,5 % de vos PV max par "
        "seconde et s'éteint sous 20 % de PV. Relancez-la pour l'éteindre : vous êtes alors Épuisé 15 s."),
    "Rune_FoudrePourpre": ("arts_cri",
        "bascule : la foudre tombe sur vous et reste dans vos bras (+20 % de degats, vitesse), 1,5 % de PV par seconde.",
        "Technique de renforcement épique, payée de votre sang. Au cri, la foudre tombe du ciel sur vous, sans vous blesser, et "
        "reste dans vos bras : +20 % de dégâts et plus de vitesse, des éclairs courent sur vos avant-bras et chaque coup envoie un "
        "arc de foudre qui rend la cible Vulnérable à la foudre 15 s. Elle coûte 1,5 % de vos PV max par seconde et s'éteint sous "
        "20 % de PV ; relancez-la pour l'éteindre."),
    "Rune_EcaillesDOr": (None,
        "un dragon d'or s'enroule autour de vous et devient des ecailles : bouclier de 25 % des PV, projectiles annules, 8 s.",
        "Technique de renforcement épique. Un petit dragon d'or jaillit du sol, monte en spirale autour de vous et se défait en "
        "écailles d'or sur votre peau. Pendant 8 s, elles forment un bouclier de 25 % de vos PV max ; tant qu'il tient, les "
        "flèches et autres projectiles ricochent sans l'entamer. Chaque coup arrêté fait jaillir un éclat d'or ; quand le "
        "bouclier cède, les écailles volent en éclats."),
    "Rune_FormationQuatrePoints": (None,
        "a quatre du groupe (12 blocs) : mains d'or et carre de fils d'or, +15 % de degats et -10 % de degats subis 15 s.",
        "Technique de renforcement épique. Vous saluez poing contre paume : si trois membres de votre groupe sont à 12 blocs, "
        "une main d'or se lève au-dessus de chacun de vous quatre et des fils d'or vous relient en un carré. Pendant 15 s, vous "
        "quatre infligez 15 % de dégâts en plus et en subissez 10 % de moins. Sans eux, rien ne se passe et le mana est rendu."),
    "Rune_VoileFleurs": ("arts_fleurs",
        "bras au ciel : une pluie de petales couvre 8 blocs 8 s ; allies soignes (2 %/s, saignement retire), ennemis aveugles.",
        "Technique de déplacement épique. Vous levez les bras : des fleurs éclosent autour de vous ; en les rabattant, vous "
        "faites tomber une pluie de pétales roses qui tournoient sur 8 blocs pendant 8 s. Vous et vos alliés dedans récupérez 2 % "
        "de vos PV max par seconde et perdez le Saignement ; un ennemi qui entre est pris dans un tourbillon de pétales et Aveuglé "
        "2 s."),
    "Rune_PasMilleReflets": (None,
        "pas chasse de 6 blocs : une file d'images, deux reflets attirent les monstres 4 s ; prochain coup +40 %.",
        "Technique de déplacement rare. Vous glissez de 6 blocs sur le côté en laissant une file d'images rémanentes ; deux "
        "reflets de vous restent sur le trajet 4 s et attirent les monstres à 12 blocs, puis se dissolvent. Votre prochain coup "
        "dans les 3 s inflige 40 % de dégâts en plus."),
    "Rune_OmbreDeSang": (None,
        "coute 5 % de vos PV : une ombre de sang court 40 blocs et vous montre les ennemis 12 s ; clic droit : echange de place.",
        "Technique de déplacement rare, payée de votre sang (5 % de vos PV actuels). Vous entaillez votre paume : votre sang tombe "
        "au sol et une ombre de sang à votre image s'en relève, puis court 40 blocs droit devant en laissant des flaques de sang. "
        "Pendant 12 s, vous voyez seul les ennemis à 15 blocs d'elle ; un clic droit échange vos places une fois. Si elle est "
        "détruite, elle éclate en sang et vous êtes Épuisé."),
    "Rune_LamePerceBarriere": (None,
        "estoc en ruee (6 blocs) prolonge d'une lance de Ki : 200 degats, protections et peau de pierre detruites.",
        "Technique d'épée rare. Vous chargez de 6 blocs en estoc ; une lance de Ki blanc prolonge la pointe de votre lame. Au "
        "premier ennemi, elle crève ses protections dans un bruit de verre : 200 dégâts, il perd ses protections magiques et sa "
        "Peau de Pierre ; la lance le traverse et file dans son dos avant de se dissoudre."),
    "Rune_FrappeBriseCiel": (None,
        "taille abattue : un croissant d'or geant file au ras du sol sur 10 blocs en fendant la terre : 240 degats + armure brisee.",
        "Technique d'épée rare. Vous levez la lame, le Ki d'or y monte, puis vous l'abattez : un croissant d'or vertical plus haut "
        "que vous s'en détache et file au ras du sol sur 10 blocs en fendant la terre. Chaque ennemi qu'il traverse subit 240 "
        "dégâts et a l'Armure Brisée 8 s ; au bout de sa course, il se brise en éclats d'or."),
    "Rune_NeufFormesFleuve": (None,
        "neuf coups enchaines en 2,5 s, chacun laisse un croissant de Ki : 8 x 35 puis un grand croissant de 220.",
        "Technique d'épée épique. Vous enchaînez seul neuf formes en 2,5 s ; chacune laisse devant la lame un croissant de Ki "
        "blanc dans le sens de la taille, et vous avancez vers l'ennemi s'il recule. Les huit premières infligent 35 dégâts "
        "chacune ; la neuvième abat un grand croissant vertical qui traverse la cible : 220 dégâts dont la moitié passe l'armure, "
        "et la projette."),
    "Rune_EnvolExplosif": (None,
        "tour sur soi puis estoc ascendant : un croissant de Ki explose sur l'ennemi, 300 degats, projete, interrompu, desarme.",
        "Technique d'épée épique. Vous pivotez sur vous-même, le Ki tourbillonne autour de la lame, puis vous jaillissez en estoc "
        "ascendant sur 4 blocs, un croissant de Ki devant la pointe. Il explose sur le premier ennemi : 300 dégâts, projeté en "
        "l'air, interrompu et Désarmé 2 s. Sans ennemi, il explose dans le vide."),
    "Rune_SceauDeuxLunes": (None,
        "deux lunes de Ki (blanche et d'ombre) marquent la cible 6 s (120) ; frappee par un allie : figee 2 s + 250.",
        "Technique d'épée épique. La pointe trace un cercle : une lune blanche et une lune d'ombre s'en détachent et filent vers "
        "l'ennemi visé (12 blocs) — 120 dégâts — puis tournent au-dessus de sa tête pendant 6 s. Si un autre membre de votre "
        "groupe le frappe pendant ce temps, les deux lunes se referment sur lui et se brisent : figé 2 s et 250 dégâts."),
    "Rune_LameVoute": (None,
        "garde 2 s : les coups recus nourrissent un croissant pourpre qui grandit, puis part sur 12 blocs (reserve x 1,5).",
        "Technique d'épée unique. Vous tenez la garde haute 2 s : les dégâts reçus sont annulés et mis en réserve (800 au plus) ; "
        "la force retenue prend forme devant votre lame en un croissant pourpre qui grandit à chaque tiers de la réserve. Puis "
        "vous ripostez d'une coupe horizontale : le croissant file en ligne droite sur 12 blocs et chaque ennemi qu'il traverse "
        "subit la réserve × 1,5 (150 au moins)."),
    "Rune_SceauEspace": (None,
        "lame plantee : l'espace se fige sur 10 blocs (fissures de lumiere), ennemis figes 3 s, retenus 8 s, puis 600 degats.",
        "Technique d'épée légendaire. Vous plantez la lame : au point visé (20 blocs), l'espace se fige sur 10 blocs — des "
        "fissures de lumière restent suspendues dans l'air et la poussière s'arrête. Les ennemis dedans sont figés 3 s ; pendant "
        "8 s, celui qui tente de s'échapper d'une ruée ou d'une téléportation est ramené à sa place. À la fin, les fissures se "
        "précipitent au centre et l'espace se brise : 600 dégâts à chaque ennemi resté dedans."),
}
for _r in RUNES:
    if _r["id"] in REFONTE:
        _cast, _resume, _desc = REFONTE[_r["id"]]
        if _cast:
            _r["cast"] = _cast
        _r["resume"] = _resume
        _r["description"] = re.sub(r"^(?:Art martial|Technique) [^.,]*",
                                   "Technique " + SORTES[_r["sorte"]] + " " + RAR_F[_r["rar"]], _desc, count=1)



# ---------------------------------------------------------------------------------------------------------------------
# Habillage des techniques a mains nues (2026-12-20, 4e vague) : meme geste et memes temps qu'avant (le code est cale
# dessus), mais l'incantation passe en etapes pour porter ce qui rend un coup lisible, comme les attaques du jeu :
#  - trainee de couleur de l'ecole sur le membre qui frappe (os R-Hand, L-Hand, R-Foot, L-Foot ; Arts_Trace_*.json) ;
#  - aura qui monte dans les mains pendant la preparation et le geste (particules accrochees aux mains) ;
#  - camera du lanceur qui encaisse l'impact a l'image ou le coup porte (impact = secondes depuis le debut du geste) ;
#  - ruees : sillage de distorsion et trait de vitesse des ruees de dagues du jeu.
_H = {"main": ("R-Hand",), "mains": ("R-Hand", "L-Hand"), "pieds": ("R-Foot", "L-Foot")}
_AURA = {"ombre": ("Arts_Ki_Spectral", 0.45), "sang": ("Blood_Effect_Daggers", 0.6), "or": ("Feu_Or", 0.35),
         "feu": ("Arts_Braises", 0.5), "foudre": ("Goblin_Decorative_Lightning", 0.35), "fleurs": ("Arts_Petales", 0.4),
         "ki": ("Arts_Ki_Or", 0.4)}
_TRACE = {"ombre": "Arts_Trace_Ombre", "sang": "Arts_Trace_Sang", "or": "Arts_Trace_Or", "feu": "Arts_Trace_Feu",
          "foudre": "Arts_Trace_Foudre", "fleurs": "Arts_Trace_Fleurs", "ki": "Arts_Trace_Ki"}
_RUEE = [{"TargetNodeName": "Hip", "TrailId": "Daggers_Dash_Distortion", "PositionOffset": {"Y": 1.0}},
         {"TargetNodeName": "Head", "TrailId": "Daggers_Dash_Straight", "PositionOffset": {"Y": -0.5}}]


def _limb_trail(node, tid):
    return {"TargetNodeName": node, "TrailId": tid, "PositionOffset": {"X": 0, "Y": 0, "Z": 0},
            "RotationOffset": {"Pitch": 0, "Roll": 90, "Yaw": 0}}


def _aura(nodes, ecole):
    sid, sc = _AURA[ecole]
    return [{"SystemId": sid, "TargetEntityPart": "Entity", "TargetNodeName": n, "Scale": sc} for n in nodes]


def _habille(base, membre, ecole, impact=None, cam=None, ruee=False, depart=None, trace=True):
    """Incantation en etapes a partir d'une incantation simple (base = entree de CASTS), memes gestes et memes temps."""
    c = dict(animationSet="Staff", moveSpeed=0.5, cameraEffect=None, sound=None, releaseSound=None)
    c.update(base)
    mains = _H["mains"] if membre == "pieds" else _H[membre]
    charge = _g(c["animationSet"], c["charging"], c["chargeTime"], c["moveSpeed"], parts=_aura(mains, ecole),
                cam=c.get("cameraEffect"), snd=c.get("sound"))
    trails = [_limb_trail(n, _TRACE[ecole]) for n in _H[membre]] if trace else []
    if ruee: trails += _RUEE
    release = _g(c["animationSet"], c["release"], c["releaseTime"], min(1.0, c["moveSpeed"] + 0.2), trails=trails or None,
                 parts=_aura(mains, ecole), cam=depart, snd=c.get("releaseSound"), clear=True)
    branches = [["$spell"], [release]]
    if cam and impact is not None:
        branches.append([_wait(impact), _fx(0.05, cam=cam)] if impact > 0 else [_fx(0.05, cam=cam)])
    return dict(animationSet=c["animationSet"], charging=c["charging"], release=c["release"], chargeTime=c["chargeTime"],
                releaseTime=c["releaseTime"], moveSpeed=c["moveSpeed"], steps=[charge, _par(*branches)])


# id -> (membre, ecole, instant d'impact dans le geste, camera, options) ; instants : images cles de gen_arts_anims.py / 60
HABILLAGE = {
    # A. Demon Celeste : Ki spectral
    "Rune_GriffeDragonSpectral": ("main", "ombre", 0.35, "Impact", {}),
    "Rune_EnvolDragonDemoniaque": ("pieds", "ombre", None, None, {"ruee": True, "depart": "Daggers_Jump"}),
    "Rune_HurlementDragonSpectral": ("mains", "ombre", 0.6, "Impact_Strong", {}),
    "Rune_DoigtDeLaMort": ("main", "ombre", 0.35, "Impact_Light", {}),
    "Rune_OeilDuVide": ("main", "ombre", 0.42, "Impact", {}),
    "Rune_ToucherDevorant": ("main", "ombre", 0.4, "Impact", {}),
    # B. Culte du Demon de Sang : sang
    "Rune_LamesDeSang": ("main", "sang", 0.11, "Unarmed_Swing_Horizontal", {}),
    "Rune_PaumeOmbreSanglante": ("main", "sang", 0.3, "Impact", {"ruee": True}),
    "Rune_OmbreDeSang": ("mains", "sang", 0.4, "Impact_Light", {"ruee": True}),
    "Rune_SangSauvage": ("mains", "sang", 0.47, "Impact_Strong", {}),
    "Rune_MoissonDeSang": ("main", "sang", 0.7, "Impact_Strong", {}),
    # C. Dragon d'Or : flamme d'or
    "Rune_GriffeDragonDevorant": ("main", "or", 0.35, "Impact", {}),
    "Rune_PaumeDragonRevenant": ("mains", "or", 0.57, "Impact", {}),
    "Rune_RugissementDragonRevenant": ("mains", "or", 0.6, "Impact_Strong", {}),
    "Rune_EcaillesDOr": ("mains", "or", None, None, {"trace": False, "depart": "Ability_Cast_Generic"}),
    "Rune_FlammeDoreeBruleCiel": ("mains", "or", 0.4, "Impact", {}),
    # E. Qilin : braises
    "Rune_PiedQilin": ("pieds", "feu", 0.2, "Unarmed_Swing_Horizontal", {}),
    "Rune_PoingQilin": ("mains", "feu", None, None, {"depart": "Daggers_Jump"}),
    # F. Tonnerre : foudre (le phenix : braises)
    "Rune_DoigtTonnerre": ("main", "foudre", 0.35, "Impact", {}),
    "Rune_BalayageDragonTempete": ("mains", "foudre", 0.2, "Unarmed_Swing_Horizontal", {}),
    "Rune_EmbrasementPourpre": ("mains", "foudre", 0.57, "Impact", {}),
    "Rune_FoudrePourpre": ("mains", "foudre", 0.47, "Impact_Strong", {}),
    "Rune_PhenixDevoreurCiel": ("mains", "feu", 0.82, "Impact_Strong", {}),
    # G. Ame
    "Rune_MainFantome": ("main", "ombre", 0.55, "Impact", {}),
    "Rune_SceauVisageDemon": ("main", "ombre", 0.42, "Impact", {}),
    # H. Pas et formations
    "Rune_PasMilleReflets": ("pieds", "ki", None, None, {"ruee": True, "depart": "Daggers_Dash_Side", "trace": False}),
    "Rune_VoileFleurs": ("mains", "fleurs", 1.1, "Impact_Light", {}),
    "Rune_FormationQuatrePoints": ("main", "ki", 0.3, "Impact_Light", {}),
}
for _r in RUNES:
    if _r["id"] in HABILLAGE:
        _m, _e, _t, _cam, _o = HABILLAGE[_r["id"]]
        _k = "v4_" + _r["id"][5:]
        CASTS[_k] = _habille(CASTS[_r["cast"]], _m, _e, _t, _cam, **_o)
        _r["cast"] = _k
