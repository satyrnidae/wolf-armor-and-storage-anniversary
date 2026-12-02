# Generated with MC-Build

execute if block ~ ~ ~ minecraft:chest run return run loot insert ~ ~ ~ loot wolfarmor:inject/simple_dungeon
scoreboard players add #steps wolfarmor.tmp 1
execute if score #steps wolfarmor.tmp matches ..59 positioned ^ ^ ^0.1 run function wolfarmor:loot/ray