# Generated with MC-Build

execute unless score @s wolfarmor.howl = @s wolfarmor.howl run return run function wolfarmor:howl/reset_timer
scoreboard players remove @s wolfarmor.howl 1
execute if score @s wolfarmor.howl matches ..0 run function wolfarmor:howl/howl