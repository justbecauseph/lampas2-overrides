# Called by player/1s only when an in.pillory armor stand is within 30 blocks.
# Upstream 5.5.1's two pillory lines, unchanged and in order.

loot replace entity @e[type=armor_stand,tag=in.pillory,distance=..30] armor.head loot incendium:castle/base/head_self
tag @e[type=armor_stand,tag=in.pillory,distance=..30] remove in.pillory
