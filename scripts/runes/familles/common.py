"""Briques communes de la conception des runes de famille (2026-12-14).

Une rune = R(...) : identifiant, nom, type, rarete, classes qui la recoivent (catalogue des classes), geste d'incantation,
embleme, resume, description du jeu, texte du manuel, mots-cles et notes d'equilibrage. gen_familles.py en fait une fiche
scripts/runes/specs/<Id>.json puis appelle rune_tool.py new.
"""

# Gestes d'incantation (jeux d'animations vanilla verifies avec rune_tool.py assets anims <jeu>)
CASTS = {
    "epee":        dict(animationSet="Sword", charging="SwingLeftCharging", release="SwingLeftCharged", chargeTime=0.25, releaseTime=0.35, moveSpeed=0.7, releaseSound="SFX_Sword_T2_Swing"),
    "epee_estoc":  dict(animationSet="Sword", charging="StabDashCharging", release="StabDashCharged", chargeTime=0.3, releaseTime=0.35, moveSpeed=0.6, releaseSound="SFX_Light_Melee_T2_Lunge"),
    "epee_tour":   dict(animationSet="Sword", charging="SpinRightCharging", release="SpinRightCharged", chargeTime=0.3, releaseTime=0.45, moveSpeed=0.6, releaseSound="SFX_Sword_T2_Swing"),
    "epee_saut":   dict(animationSet="Sword", charging="SwingLeftSpinJumpCharging", release="SwingLeftSpinJumpCharged", chargeTime=0.35, releaseTime=0.5, moveSpeed=0.6, releaseSound="SFX_Sword_T2_Swing_Down"),
    "epee_iai":    dict(animationSet="Sword", charging="SpinRightStabDashCharging", release="SpinRightStabDashCharged", chargeTime=0.6, releaseTime=0.4, moveSpeed=0.2, releaseSound="SFX_Longsword_Special_Swing"),
    "cri":         dict(animationSet="Sword", charging="CastLeftCharging", release="CastEnrage", chargeTime=0.35, releaseTime=0.5, moveSpeed=0.5, cameraEffect="Ability_Cast_Generic"),
    "benir":       dict(animationSet="Sword", charging="CastLeftCharging", release="CastEnchant", chargeTime=0.4, releaseTime=0.5, moveSpeed=0.5, cameraEffect="Ability_Cast_Generic"),
    "garde":       dict(animationSet="Sword", charging="Guard", release="GuardBash", chargeTime=0.2, releaseTime=0.35, moveSpeed=0.6, releaseSound="SFX_Shield_T2_Impact"),
    "hache":       dict(animationSet="Battleaxe", charging="DownstrikeCharging", release="DownstrikeCharged", chargeTime=0.35, releaseTime=0.45, moveSpeed=0.5, releaseSound="SFX_Battleaxe_T2_Swing_Charged"),
    "hache_bond":  dict(animationSet="Battleaxe", charging="SwingLeftLeapFalling", release="SwingLeftLeapCharged", chargeTime=0.35, releaseTime=0.5, moveSpeed=0.5, releaseSound="SFX_Battleaxe_T2_Signature_Swing"),
    "masse":       dict(animationSet="Mace", charging="SwingDownCharging", release="SwingDownCharged", chargeTime=0.4, releaseTime=0.45, moveSpeed=0.5, releaseSound="SFX_Mace_T1_Swing_Charged"),
    "massue":      dict(animationSet="Club", charging="SwingDownCharging", release="SwingDownCharged", chargeTime=0.35, releaseTime=0.45, moveSpeed=0.5, releaseSound="SFX_Club_Steel_Swing"),
    "lance":       dict(animationSet="Spear", charging="ThrowCharging", release="ThrowCharged", chargeTime=0.35, releaseTime=0.4, moveSpeed=0.6, releaseSound="SFX_Battleaxe_T1_Swing"),
    "lance_balaye": dict(animationSet="Spear", charging="Guard", release="SpinSwingLeftHeavy", chargeTime=0.25, releaseTime=0.45, moveSpeed=0.6, releaseSound="SFX_Battleaxe_T1_Swing"),
    "dagues":      dict(animationSet="Daggers", charging="RazorstrikeCharging", release="RazorstrikeLunge", chargeTime=0.2, releaseTime=0.35, moveSpeed=0.8, releaseSound="SFX_Daggers_T2_Swing"),
    "dagues_estoc": dict(animationSet="Daggers", charging="StabDoubleCharging", release="StabDoubleCharged", chargeTime=0.2, releaseTime=0.35, moveSpeed=0.8, releaseSound="SFX_Daggers_T2_Swing_Double"),
    "dagues_bond": dict(animationSet="Daggers", charging="PounceStabCharging", release="PounceStab", chargeTime=0.25, releaseTime=0.4, moveSpeed=0.8, releaseSound="SFX_Daggers_T1_Pounce"),
    "dagues_recul": dict(animationSet="Daggers", charging="Guard", release="DashBackward", chargeTime=0.15, releaseTime=0.35, moveSpeed=0.9),
    "dagues_salto": dict(animationSet="Daggers", charging="Guard", release="Backflip", chargeTime=0.15, releaseTime=0.45, moveSpeed=0.9),
    "dagues_tour": dict(animationSet="Daggers", charging="StabDoubleSpinCharging", release="KickTornadoRight", chargeTime=0.25, releaseTime=0.45, moveSpeed=0.8, releaseSound="SFX_Daggers_T2_Swing_Double"),
    "dagues_garde": dict(animationSet="Daggers", charging="Guard", release="GuardBash", chargeTime=0.3, releaseTime=0.35, moveSpeed=0.6, cameraEffect="Ability_Cast_Generic"),
    "lancer":      dict(animationSet="Item", charging="Interact", release="Throw", chargeTime=0.2, releaseTime=0.35, moveSpeed=0.8, releaseSound="SFX_Goblin_Feastmaster_Whoosh_Quick"),
    "arc":         dict(animationSet="Shortbow", charging="ShootCharging", release="ShootCharged", chargeTime=0.35, releaseTime=0.35, moveSpeed=0.6, sound="SFX_Bow_T2_Draw", releaseSound="SFX_Bow_T2_Shoot"),
    "arc_lourd":   dict(animationSet="Bow", charging="ShootCharging", release="ShootCharged", chargeTime=0.8, releaseTime=0.35, moveSpeed=0.3, sound="SFX_Bow_T2_Draw", releaseSound="SFX_Bow_T2_Signature_Shoot"),
    "arc_rafale":  dict(animationSet="Shortbow", charging="ShootChargingHold", release="ShootBurst", chargeTime=0.3, releaseTime=0.5, moveSpeed=0.6, sound="SFX_Bow_T2_Draw", releaseSound="SFX_Bow_T2_Shoot"),
    "arc_salto":   dict(animationSet="Shortbow", charging="Guard", release="Backflip", chargeTime=0.15, releaseTime=0.45, moveSpeed=0.9, releaseSound="SFX_Bow_T2_Shoot"),
    "arc_ciel":    dict(animationSet="Bow", charging="ShootCharging", release="ShootCharged", chargeTime=0.6, releaseTime=0.4, moveSpeed=0.4, sound="SFX_Bow_T2_Signature_Nock", releaseSound="SFX_Bow_T2_Signature_Shoot", cameraEffect="Ability_Cast_Generic"),
    "arbalete":    dict(animationSet="Crossbow", charging="ReloadReady", release="ShootCharged", chargeTime=0.4, releaseTime=0.35, moveSpeed=0.5, sound="SFX_Hand_Crossbow_T2_Reload_Start", releaseSound="SFX_Bow_T2_Shoot"),
    "livre":       dict(animationSet="Spellbook", charging="CastHurlCharging", release="CastHurlCharged", chargeTime=0.3, releaseTime=0.35, moveSpeed=0.6),
    "livre_onde":  dict(animationSet="Spellbook", charging="CastPushCharging", release="CastPushCharged", chargeTime=0.4, releaseTime=0.4, moveSpeed=0.5, cameraEffect="Ability_Cast_Generic"),
    "baton":       dict(animationSet="Staff", charging="CastSummonCharging", release="CastSummon", chargeTime=0.5, releaseTime=0.45, moveSpeed=0.4, cameraEffect="Ability_Cast_Generic"),
    "baton_long":  dict(animationSet="Staff", charging="CastSummonCharging", release="CastSummon", chargeTime=1.0, releaseTime=0.5, moveSpeed=0.2, cameraEffect="Ability_Cast_Generic"),
}

SAFE = " Épargne votre groupe, votre guilde et votre famille."


def R(id, nom, type, rar, classes, cast, emblem, resume, description, manuel, kw=("Damage",), persistent=True, bal=None, cible="ennemis"):
    """Une rune de famille. classes : ids du catalogue qui la recoivent (la lignee et ses evolutions sont ajoutees par
    gen_familles.py) ; bal : (degats, portee, duree, mobilite, controle, defense, cibles, frequence, terrain, difficulte)."""
    return dict(id=id, nom=nom, type=type, rar=rar, classes=list(classes), cast=cast, emblem=emblem, resume=resume,
                description=description, manuel=manuel, kw=list(kw), persistent=persistent, bal=bal or (1,) * 10, cible=cible)
