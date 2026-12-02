# Generated with MC-Build

schedule function wolfarmor:howl/poll 20t replace
execute if score #howl wolfarmor.cfg matches 1 as @e[type=minecraft:wolf] at @s if function wolfarmor:howl/is_wild if predicate wolfarmor:howl/full_moon_night run function wolfarmor:howl/step
execute in minecraft:overworld unless predicate wolfarmor:howl/full_moon_night run scoreboard players reset * wolfarmor.howl