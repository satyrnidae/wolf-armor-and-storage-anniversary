# Generated with MC-Build

schedule function wolfarmor:armor_poll 20t replace
execute as @e[type=minecraft:wolf,predicate=wolfarmor:armored,tag=!wolfarmor.armored] run function wolfarmor:zzz/1
execute as @e[type=minecraft:wolf,tag=wolfarmor.armored,predicate=!wolfarmor:armored] run tag @s remove wolfarmor.armored