package com.fs.starfarer.api.alcoholism.listeners;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.alcoholism.ModPlugin;
import com.fs.starfarer.api.alcoholism.TooltipHelper;
import com.fs.starfarer.api.alcoholism.memory.Alcohol;
import com.fs.starfarer.api.alcoholism.memory.AlcoholRepo;
import com.fs.starfarer.api.campaign.CargoStackAPI;
import com.fs.starfarer.api.campaign.listeners.CommodityTooltipModifier;
import com.fs.starfarer.api.campaign.listeners.ListenerManagerAPI;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc;

public class AlcoholCommodityTooltipAdder implements CommodityTooltipModifier {

    public static void register() {
        ListenerManagerAPI manager = Global.getSector().getListenerManager();
        if (!manager.hasListenerOfClass(AlcoholCommodityTooltipAdder.class)) {
            ModPlugin.log("creating AlcoholCommodityTooltipAdder instance");
            manager.addListener(new AlcoholCommodityTooltipAdder(), true);
        }
    }

    @Override
    public void addSectionAfterPrice(TooltipMakerAPI info, float width, boolean expanded, CargoStackAPI stack) {
        if (stack == null || !stack.isCommodityStack()) return;

        Alcohol alcohol = AlcoholRepo.get(AlcoholRepo.convertID(stack.getCommodityId()));
        if (alcohol == null) return;

        // the title screen codex has no player fleet
        if (Global.CODEX_TOOLTIP_MODE) return;

        int units = TooltipHelper.getPredictedAmountRequiredForOneMonth(alcohol.getId());
        info.addPara("Your current crew requires %s units per month.", 10f, Misc.getHighlightColor(), Misc.getWithDGS(units));
    }
}
