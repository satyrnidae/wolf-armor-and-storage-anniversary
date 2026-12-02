// Copies the data pack that mc-build wrote in datapack/data into src/main/resources/data. The two namespace folders are
// replaced, so a file that the build no longer makes is removed from the jar too.
//
// usage: node scripts/sync.js
const fs = require("fs");
const path = require("path");

const from = path.resolve(__dirname, "../data");
const to = path.resolve(__dirname, "../../src/main/resources/data");

if (!fs.existsSync(from)) throw new Error(`missing ${from}, did mcb build run?`);

let count = 0;
for (const namespace of fs.readdirSync(from)) {
	const target = path.join(to, namespace);
	fs.rmSync(target, { recursive: true, force: true });
	fs.cpSync(path.join(from, namespace), target, { recursive: true });
	count += fs.readdirSync(target, { recursive: true }).length;
}
console.log(`synced ${count} entries into ${path.relative(process.cwd(), to)}`);
