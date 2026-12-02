# Generated with MC-Build

execute store result score #p wolfarmor.tmp run random value 0..5
execute if score #p wolfarmor.tmp matches 0 run playsound wolfarmor:wolf.howl neutral @a ~ ~ ~ 5 0.75
execute if score #p wolfarmor.tmp matches 1 run playsound wolfarmor:wolf.howl neutral @a ~ ~ ~ 5 1
execute if score #p wolfarmor.tmp matches 2 run playsound wolfarmor:wolf.howl neutral @a ~ ~ ~ 5 1.25
execute if score #p wolfarmor.tmp matches 3 run playsound wolfarmor:wolf.howl neutral @a ~ ~ ~ 5 1.5
execute if score #p wolfarmor.tmp matches 4 run playsound wolfarmor:wolf.howl neutral @a ~ ~ ~ 5 1.75
execute if score #p wolfarmor.tmp matches 5 run playsound wolfarmor:wolf.howl neutral @a ~ ~ ~ 5 2
function wolfarmor:howl/reset_timer