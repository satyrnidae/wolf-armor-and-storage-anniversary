# Generated with MC-Build

execute if predicate wolfarmor:howl/is_baby run return run function wolfarmor:howl/howl_baby
execute store result score #p wolfarmor.tmp run random value 0..4
execute if score #p wolfarmor.tmp matches 0 run playsound wolfarmor:wolf.howl neutral @a ~ ~ ~ 5 0.75
execute if score #p wolfarmor.tmp matches 1 run playsound wolfarmor:wolf.howl neutral @a ~ ~ ~ 5 0.8125
execute if score #p wolfarmor.tmp matches 2 run playsound wolfarmor:wolf.howl neutral @a ~ ~ ~ 5 0.875
execute if score #p wolfarmor.tmp matches 3 run playsound wolfarmor:wolf.howl neutral @a ~ ~ ~ 5 0.9375
execute if score #p wolfarmor.tmp matches 4 run playsound wolfarmor:wolf.howl neutral @a ~ ~ ~ 5 1
function wolfarmor:howl/reset_timer