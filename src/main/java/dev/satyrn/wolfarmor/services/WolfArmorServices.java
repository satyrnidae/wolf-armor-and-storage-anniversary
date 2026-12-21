// Holds the service of each server mixin target that has no wolf object to carry a duck interface. The mod
// initializer sets the services at start. Each field has a default that runs the vanilla path, because some targets,
// such as Enchantment, can run before the initializer.
package dev.satyrn.wolfarmor.services;

public final class WolfArmorServices {
	private static volatile WolfArmorEnchantRules enchantRules = WolfArmorEnchantRules.VANILLA;
	private static volatile SmithingResultFix smithingFix = (result, access) -> result;
	private static volatile OutgoingPacketRewriter packetRewriter = (packet, receiver) -> packet;
	private static volatile OrbWolfAttraction orbAttraction = OrbWolfAttraction.NONE;
	private static volatile EntityNameAccess entityNames;

	private WolfArmorServices() {
	}

	public static WolfArmorEnchantRules enchantRules() {
		return enchantRules;
	}

	public static void enchantRules(WolfArmorEnchantRules value) {
		enchantRules = value;
	}

	public static SmithingResultFix smithingFix() {
		return smithingFix;
	}

	public static void smithingFix(SmithingResultFix value) {
		smithingFix = value;
	}

	public static OutgoingPacketRewriter packetRewriter() {
		return packetRewriter;
	}

	public static void packetRewriter(OutgoingPacketRewriter value) {
		packetRewriter = value;
	}

	public static OrbWolfAttraction orbAttraction() {
		return orbAttraction;
	}

	public static void orbAttraction(OrbWolfAttraction value) {
		orbAttraction = value;
	}

	/** The name accessors. Throws if the mod initializer did not run, because no vanilla default exists. */
	public static EntityNameAccess entityNames() {
		EntityNameAccess names = entityNames;
		if (names == null) {
			throw new IllegalStateException("The mod initializer did not set the entity name accessors");
		}
		return names;
	}

	public static void entityNames(EntityNameAccess value) {
		entityNames = value;
	}
}
