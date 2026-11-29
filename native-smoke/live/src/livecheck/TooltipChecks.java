package livecheck;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.alcoholism.TooltipHelper;
import com.fs.starfarer.api.alcoholism.memory.Alcohol;
import com.fs.starfarer.api.alcoholism.memory.AlcoholRepo;
import com.fs.starfarer.api.campaign.CargoAPI;
import com.fs.starfarer.api.campaign.CargoStackAPI;
import com.fs.starfarer.api.campaign.CoreUITabId;
import com.fs.starfarer.api.campaign.InteractionDialogAPI;
import com.fs.starfarer.api.campaign.InteractionDialogPlugin;
import com.fs.starfarer.api.campaign.listeners.ListenerUtil;
import com.fs.starfarer.api.campaign.rules.MemoryAPI;
import com.fs.starfarer.api.combat.EngagementResultAPI;
import com.fs.starfarer.api.impl.campaign.ids.Commodities;
import com.fs.starfarer.api.ui.CustomPanelAPI;
import com.fs.starfarer.api.ui.LabelAPI;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.ui.UIComponentAPI;
import com.fs.starfarer.api.ui.UIPanelAPI;
import com.fs.starfarer.api.util.Misc;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

// drink commodity tooltips: the lines through the listener call the vanilla tooltip makes, then a held trade screen for hover captures
public final class TooltipChecks {
    private static final String CREW = "Your current crew requires ";

    private TooltipChecks() {
    }

    private static final class Bare implements InteractionDialogPlugin {
        InteractionDialogAPI dialog;

        @Override
        public void init(InteractionDialogAPI dialog) {
            this.dialog = dialog;
        }

        @Override
        public void optionSelected(String text, Object data) {
        }

        @Override
        public void optionMousedOver(String text, Object data) {
        }

        @Override
        public void advance(float amount) {
        }

        @Override
        public void backFromEngagement(EngagementResultAPI result) {
        }

        @Override
        public Object getContext() {
            return null;
        }

        @Override
        public Map<String, MemoryAPI> getMemoryMap() {
            return null;
        }
    }

    // same width and text width override as the vanilla commodity tooltip
    private static String text(String commodityId, boolean expanded) {
        CustomPanelAPI panel = Global.getSettings().createCustom(707f, 3000f, null);
        TooltipMakerAPI tt = panel.createUIElement(707f, 3000f, false);
        tt.setTextWidthOverride(550f);
        CargoStackAPI stack = Global.getFactory().createCargoStack(CargoAPI.CargoItemType.RESOURCES, commodityId, null);
        ListenerUtil.addCommodityTooltipSectionAfterPrice(tt, 707f, expanded, stack);
        StringBuilder out = new StringBuilder();
        walk(tt, out);
        return out.toString();
    }

    private static void walk(UIComponentAPI node, StringBuilder out) {
        if (node instanceof LabelAPI) out.append(((LabelAPI) node).getText()).append('\n');
        if (node instanceof UIPanelAPI) for (UIComponentAPI child : ((UIPanelAPI) node).getChildrenCopy2()) walk(child, out);
    }

    private static String crewLine(String id) {
        return CREW + Misc.getWithDGS(TooltipHelper.getPredictedAmountRequiredForOneMonth(id)) + " units per month.";
    }

    private static void lines(Ctx c) {
        String id = AlcoholRepo.STOUT;
        Alcohol stout = Kit.drink(id);

        String idle = text(stout.getCommodityId(), false);
        c.expect(idle.contains(crewLine(id)), "tooltip idle shows '" + crewLine(id) + "'");
        c.expect(idle.contains("minor negative side") && !idle.contains("Effect Information"), "tooltip idle shows the effect summary without its heading");
        c.expect(!idle.contains("Positive Effect"), "tooltip idle has no current effect section");
        c.expect(text(stout.getCommodityId(), true).contains("Effect Information"), "tooltip idle expanded shows the effect summary heading");

        Kit.consume(id, 0.5f, 100f);
        String drinking = text(stout.getCommodityId(), false);
        c.expect(drinking.contains(crewLine(id)), "tooltip drinking shows '" + crewLine(id) + "'");
        c.expect(drinking.contains("Positive Effect") && drinking.contains("Negative Effect"), "tooltip drinking shows the current effect sections");
        c.expect(!drinking.contains("minor negative side"), "tooltip drinking has no effect summary");

        String supplies = text(Commodities.SUPPLIES, false);
        c.expect(!supplies.contains(CREW) && !supplies.contains("Effect"), "tooltip supplies unchanged");

        Global.CODEX_TOOLTIP_MODE = true;
        try {
            String codex = text(stout.getCommodityId(), false);
            c.expect(!codex.contains(CREW), "tooltip codex skips the crew line");
            c.expect(codex.contains("Positive Effect") && codex.contains("Withdrawal Effect"), "tooltip codex shows every effect section");
        } finally {
            Global.CODEX_TOOLTIP_MODE = false;
        }
    }

    public static List<Step> steps() {
        List<Step> steps = new ArrayList<>();
        Bare plugin = new Bare();
        steps.add(c -> {
            Kit.reset();
            lines(c);
            Kit.reset();
        });
        // stout drinking, tears of ludd idle, both as commodities in the player cargo of the trade screen
        steps.add(c -> {
            Kit.consume(AlcoholRepo.STOUT, 0.5f, 120f);
            Kit.cargo().addCommodity(Kit.drink(AlcoholRepo.TEARS).getCommodityId(), 40f);
            c.keepDialog(true);
            Global.getSector().getCampaignUI().showInteractionDialog(plugin, Global.getSector().getEconomy().getMarket("jangala").getPrimaryEntity());
            c.frames(30);
        });
        steps.add(c -> {
            c.expect(plugin.dialog != null, "tooltip trade dialog open");
            if (plugin.dialog != null) plugin.dialog.getVisualPanel().showCore(CoreUITabId.CARGO, plugin.dialog.getInteractionTarget(), () -> {
            });
            c.frames(60);
        });
        steps.add(c -> {
            c.shot("tooltip-trade");
        });
        steps.add(Ctx::hold);
        return steps;
    }
}
