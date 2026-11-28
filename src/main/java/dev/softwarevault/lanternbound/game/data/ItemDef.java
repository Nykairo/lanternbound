package dev.softwarevault.lanternbound.game.data;

/** Static description of an item. Stats are flat bonuses; consumables use the effect fields. */
public record ItemDef(
		String id, String name, Type type, int level,
		int atk, int def, int hp, int crit, int speed, int spark,
		Effect effect, float power, float seconds,
		int price, String desc) {

	public enum Type {
		WEAPON, ARMOR, CHARM, CONSUMABLE, MATERIAL, KEY, CRATE
	}

	public enum Effect {
		NONE, HEAL, SPARK, ATK_UP, DEF_UP, SPEED_UP, REVIVE, OPEN,
		// charm specials
		BURN, LIFESTEAL, REGEN, MAGNET, FORTUNE, COOLDOWN, REACH, SWING, KNOCKBACK, DODGE
	}

	public boolean equippable() {
		return type == Type.WEAPON || type == Type.ARMOR || type == Type.CHARM;
	}

	public int sellPrice() {
		return Math.max(1, price / 3);
	}

	public String icon() {
		return "i." + id;
	}
}
