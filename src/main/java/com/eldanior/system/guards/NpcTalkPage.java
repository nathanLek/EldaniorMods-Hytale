package com.eldanior.system.guards;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.pages.InteractiveCustomUIPage;
import com.hypixel.hytale.server.core.ui.builder.EventData;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;

/**
 * Dialogue avec un PNJ (2026-12-06, facon cinematique : Npc/NpcDialogue.ui, genere par scripts/npcs/gen_dialogue_pnj.py) :
 * HUD masque et camera sur son visage (NpcDialogue), son nom et sa replique en bas de l'ecran, ses services en lignes
 * cliquables, « Partir » (ou Echap) et « Continuer » (replique suivante) s'il a des repliques.
 *
 * Avant (jusqu'au 2026-12-05) : carte au centre de l'ecran (Npc/Talk.ui, plus utilisee depuis la suppression de FamilierChoicePage le 2026-12-06), « Discuter » parmi
 * les services.
 */
public class NpcTalkPage extends InteractiveCustomUIPage<NpcTalkPage.TalkEventData> {

    private static final int OPTIONS = 5;                                       // = gen_dialogue_pnj.OPTIONS
    private final String postId;
    private String text;
    private int line = -1;
    /** Replique ecrite lettre par lettre (2026-12-07) : tache en cours et nombre de lettres deja montrees. */
    private java.util.concurrent.ScheduledFuture<?> typer;
    private int shown;

    public NpcTalkPage(@Nonnull PlayerRef playerRef, String postId, String greeting) {
        super(playerRef, CustomPageLifetime.CanDismiss, TalkEventData.CODEC);
        this.postId = postId;
        this.text = greeting;
    }

    @Override
    public void build(@Nonnull Ref<EntityStore> ref, @Nonnull UICommandBuilder ui, @Nonnull UIEventBuilder events, @Nonnull Store<EntityStore> store) {
        ui.append("Npc/NpcDialogue.ui");
        for (int i = 0; i < OPTIONS; i++)
            events.addEventBinding(CustomUIEventBindingType.Activating, "#TalkOpt" + i, EventData.of("Action", "opt").append("Index", String.valueOf(i)), false);
        events.addEventBinding(CustomUIEventBindingType.Activating, "#TalkBye", EventData.of("Action", "bye"), false);
        events.addEventBinding(CustomUIEventBindingType.Activating, "#TalkNext", EventData.of("Action", "next"), false);
        fill(ui, ref, store);
        type(store);
    }

    /** Services montres en lignes : tous sauf « Discuter », devenu le bouton Continuer. */
    private static List<NpcServices.Service> options(GuardManager.Post p, Ref<EntityStore> ref, Store<EntityStore> store) {
        List<NpcServices.Service> out = new ArrayList<>(p != null ? NpcServices.services(p, ref, store) : List.of());
        out.remove(NpcServices.Service.DISCUTER);
        return out;
    }

    private void fill(UICommandBuilder ui, Ref<EntityStore> ref, Store<EntityStore> store) {
        GuardManager.Post p = GuardManager.post(postId);
        ui.set("#TalkName.Text", p != null ? GuardManager.nameplate(p) : "");
        ui.set("#TalkText.Text", "");                                            // ecrite par type()
        shown = 0;
        List<NpcServices.Service> list = options(p, ref, store);
        for (int i = 0; i < OPTIONS; i++) {
            boolean shown = i < list.size();
            ui.set("#TalkOptRow" + i + ".Visible", shown);
            if (!shown) continue;
            ui.set("#TalkOptTitle" + i + ".Text", list.get(i).label);
            ui.set("#TalkOptDesc" + i + ".Text", list.get(i).description);
        }
        List<String> lines = p != null ? NpcServices.lines(p) : List.of();       // autre chose a dire que la replique affichee ?
        boolean more = lines.size() > 1 || lines.size() == 1 && !lines.get(0).equals(text);
        ui.set("#TalkNext.Visible", more);
        ui.set("#TalkNextGap.Visible", more);
    }

    @Override
    public void handleDataEvent(@Nonnull Ref<EntityStore> ref, @Nonnull Store<EntityStore> store, @Nonnull TalkEventData data) {
        try {
            handle(ref, store, data);
        } catch (Throwable e) {
            com.eldanior.system.config.EldaniorLogger.error("[PNJ] discussion " + postId + " action " + data.action, e);
            NpcDialogue.end(ref, store);
            close();
        }
    }

    @Override
    public void onDismiss(@Nonnull Ref<EntityStore> ref, @Nonnull Store<EntityStore> store) {
        stopTyping();
        NpcDialogue.end(ref, store);                                            // Echap : camera et HUD rendus
    }

    /**
     * Ecrit la replique lettre par lettre, en un peu moins d'une seconde quelle que soit sa longueur (25 envois par
     * seconde au plus), comme un dialogue de cinematique.
     */
    private void type(Store<EntityStore> store) {
        stopTyping();
        String full = text != null ? text : "";
        World world = store.getExternalData().getWorld();
        if (full.isEmpty() || world == null) return;
        int step = Math.max(1, (int) Math.ceil(full.length() / 22.0));
        typer = com.eldanior.system.config.EldaniorLogger.SCHEDULER.scheduleAtFixedRate(() -> world.execute(() -> {
            try {
                Ref<EntityStore> r = playerRef.getReference();
                Player pl = r != null && r.isValid() ? store.getComponent(r, Player.getComponentType()) : null;
                if (pl == null || pl.getPageManager().getCustomPage() != this) { stopTyping(); return; }
                shown = Math.min(full.length(), shown + step);
                UICommandBuilder u = new UICommandBuilder();
                u.set("#TalkText.Text", full.substring(0, shown));
                sendUpdate(u);
                if (shown >= full.length()) stopTyping();
            } catch (Exception e) {
                stopTyping();
            }
        }), 120, 40, java.util.concurrent.TimeUnit.MILLISECONDS);
    }

    private void stopTyping() {
        if (typer != null) { typer.cancel(false); typer = null; }
    }

    /** Replique encore en cours d'ecriture : l'afficher en entier. */
    private boolean finishTyping() {
        if (typer == null || text == null || shown >= text.length()) return false;
        stopTyping();
        shown = text.length();
        UICommandBuilder u = new UICommandBuilder();
        u.set("#TalkText.Text", text);
        sendUpdate(u);
        return true;
    }

    private void handle(Ref<EntityStore> ref, Store<EntityStore> store, TalkEventData data) {
        GuardManager.Post p = GuardManager.post(postId);
        if (p == null || "bye".equals(data.action)) {
            stopTyping();
            NpcDialogue.end(ref, store);
            close();
            return;
        }
        if ("next".equals(data.action)) {                                       // replique suivante
            if (finishTyping()) return;                                         // d'abord : la replique en cours en entier
            List<String> lines = NpcServices.lines(p);
            if (lines.isEmpty()) return;
            line = (line + 1) % lines.size();
            if (lines.size() > 1 && lines.get(line).equals(text)) line = (line + 1) % lines.size();   // pas deux fois la meme
            text = lines.get(line);
            UICommandBuilder ui = new UICommandBuilder();
            fill(ui, ref, store);
            sendUpdate(ui);
            type(store);
            return;
        }
        List<NpcServices.Service> list = options(p, ref, store);
        int i;
        try { i = Integer.parseInt(data.index); } catch (Exception e) { return; }
        if (i < 0 || i >= list.size()) return;
        NpcServices.Service s = list.get(i);
        stopTyping();
        // Le service ouvre sa propre fenetre (boutique, guilde...) : camera et HUD normaux.
        NpcDialogue.end(ref, store);
        // Ne pas fermer AVANT d'ouvrir la page suivante : close() attend un accuse du client que celui-ci
        // n'envoie pas si une page le remplace aussitot ; le PageManager ignore alors tous les clics de la
        // nouvelle page (boutique figee). openCustomPage remplace deja la page : on ne ferme qu'apres, si rien ne l'a remplacee.
        World world = Universe.get().getWorld(p.getWorld());
        Ref<EntityStore> npc = world != null && p.guard != null ? world.getEntityStore().getRefFromUUID(p.guard) : null;
        NpcServices.run(s, p, npc, ref, store);
        Player player = store.getComponent(ref, Player.getComponentType());
        if (player == null || player.getPageManager().getCustomPage() == this) close();
    }

    public static class TalkEventData {
        public static final BuilderCodec<TalkEventData> CODEC = BuilderCodec.builder(TalkEventData.class, TalkEventData::new)
                .append(new KeyedCodec<>("Action", Codec.STRING), (d, v) -> d.action = v, d -> d.action).add()
                .append(new KeyedCodec<>("Index", Codec.STRING), (d, v) -> d.index = v, d -> d.index).add()
                .build();
        public String action, index;
    }
}
