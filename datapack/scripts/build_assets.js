// Generates the JSON of the resource pack in src/main/resources/assets/wolfarmor. Textures and sounds are hand made or
// copied once, and this script never writes them. Tier ids come from tiers.js. The script lists any texture that the
// JSON points at and that does not exist.
//
// usage: node scripts/build_assets.js
const fs = require("fs");
const path = require("path");
const { tiers } = require("../tiers.js");

const LEATHER_BROWN = -6265536; // 0xA06540 as signed argb
const HOWLS = ["howl1", "howl2"];

const ns = path.resolve(__dirname, "../../src/main/resources/assets/wolfarmor");
const missing = [];

function writeJson(file, data) {
	fs.mkdirSync(path.dirname(file), { recursive: true });
	fs.writeFileSync(file, JSON.stringify(data, null, 2) + "\n");
}

function need(file) {
	if (!fs.existsSync(file)) missing.push(path.relative(ns, file));
}

const body = path.join(ns, "textures/entity/equipment/wolf_body");

// One image per layer. The vanilla glint is drawn on the first layer only, so the belt, straps and plates are one image.
// Leather keeps its overlay as a second layer, because the base is dyed and the overlay is not.
for (const tier of tiers) {
	const dyeable = Boolean(tier.dyeable);
	need(path.join(body, `${tier.id}.png`));
	const layer = { texture: `wolfarmor:${tier.id}` };
	if (dyeable) layer.dyeable = { color_when_undyed: LEATHER_BROWN };
	const layers = [layer];
	if (dyeable) {
		need(path.join(body, `${tier.id}_overlay.png`));
		layers.push({ texture: `wolfarmor:${tier.id}_overlay` });
	}
	writeJson(path.join(ns, "equipment", `${tier.id}.json`), { layers: { wolf_body: layers } });

	const item = `${tier.id}_wolf_armor`;
	need(path.join(ns, "textures/item", `${item}.png`));
	const model = { parent: "minecraft:item/generated", textures: { layer0: `wolfarmor:item/${item}` } };
	const entry = { type: "minecraft:model", model: `wolfarmor:item/${item}` };
	if (dyeable) {
		need(path.join(ns, "textures/item", `${item}_overlay.png`));
		model.textures.layer1 = `wolfarmor:item/${item}_overlay`;
		entry.tints = [{ type: "minecraft:dye", default: LEATHER_BROWN }, { type: "minecraft:constant", value: -1 }];
	}
	writeJson(path.join(ns, "models/item", `${item}.json`), model);
	writeJson(path.join(ns, "items", `${item}.json`), { model: entry });
}

// Smithing hammer
need(path.join(ns, "textures/item/smithing_hammer.png"));
writeJson(path.join(ns, "models/item/smithing_hammer.json"), {
	parent: "minecraft:item/handheld",
	textures: { layer0: "wolfarmor:item/smithing_hammer" },
});
writeJson(path.join(ns, "items/smithing_hammer.json"), {
	model: { type: "minecraft:model", model: "wolfarmor:item/smithing_hammer" },
});

// Wolf howl. Own sound event, because minecraft:entity.wolf.howl no longer exists. The audio files are copied once from
// an old asset index and committed. They are not copied again here.
for (const name of HOWLS) need(path.join(ns, "sounds/wolf", `${name}.ogg`));
writeJson(path.join(ns, "sounds.json"), {
	"wolf.howl": { subtitle: "subtitles.wolfarmor.wolf_howl", sounds: HOWLS.map((name) => `wolfarmor:wolf/${name}`) },
});
writeJson(path.join(ns, "lang/en_us.json"), { "subtitles.wolfarmor.wolf_howl": "Wolf howls" });

console.log("built", ns);
if (missing.length > 0) {
	console.log("files the JSON points at that do not exist:\n  " + missing.join("\n  "));
}
