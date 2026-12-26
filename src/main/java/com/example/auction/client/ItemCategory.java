package com.example.auction.client;

import net.minecraft.world.item.*;

/**
- アイテムカテゴリ 動的判定。保存データ変更なし。
 */
public class ItemCategory {

    public static final String ALL = "全て";
    public static final String[] VALUES = {"全て", "武器", "防具", "道具", "食料", "ブロック", "その他"};

    public static String get(ItemStack stack) {
        if (stack.isEmpty()) return "その他";
        Item item = stack.getItem();

        // 武器: 剣・弓・クロスボウ・トライデント
        if (item instanceof SwordItem
                || item instanceof BowItem
                || item instanceof CrossbowItem
                || item instanceof TridentItem) return "武器";

        // 防具: 盾・装備スロットがあるもの
        if (item instanceof ShieldItem) return "防具";
        Equipable equipable = Equipable.get(stack);
        if (equipable != null && equipable.getEquipmentSlot().isArmor()) return "防具";

        // 道具: ツルハシ・シャベル・斧・クワ
        if (item instanceof HoeItem) return "道具";
        String itemName = item.toString().toLowerCase();
        if (itemName.contains("pickaxe") || itemName.contains("shovel")
                || itemName.contains("axe") || itemName.contains("hoe")) return "道具";

        // 食料
        if (stack.isEdible()) return "食料";

        // ブロック
        if (item instanceof BlockItem) return "ブロック";

        return "その他";
    }
}
