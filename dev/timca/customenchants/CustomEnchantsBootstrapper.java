package dev.timca.customenchants;

import io.papermc.paper.plugin.bootstrap.BootstrapContext;
import io.papermc.paper.plugin.bootstrap.PluginBootstrap;
import io.papermc.paper.plugin.lifecycle.event.LifecycleEventManager;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.TypedKey;
import io.papermc.paper.registry.data.EnchantmentRegistryEntry.Builder;
import io.papermc.paper.registry.data.EnchantmentRegistryEntry.EnchantmentCost;
import io.papermc.paper.registry.event.RegistryEvents;
import io.papermc.paper.registry.event.WritableRegistry;
import io.papermc.paper.registry.keys.tags.EnchantmentTagKeys;
import io.papermc.paper.registry.keys.tags.ItemTypeTagKeys;
import io.papermc.paper.registry.set.RegistrySet;
import io.papermc.paper.tag.PostFlattenTagRegistrar;
import java.util.List;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.EquipmentSlotGroup;

public class CustomEnchantsBootstrapper implements PluginBootstrap {
   public void bootstrap(BootstrapContext context) {
      LifecycleEventManager<BootstrapContext> manager = context.getLifecycleManager();
      TypedKey<Enchantment> drillKey = TypedKey.create(RegistryKey.ENCHANTMENT, Key.key("customenchants:drill"));
      TypedKey<Enchantment> magnetKey = TypedKey.create(RegistryKey.ENCHANTMENT, Key.key("customenchants:magnet"));
      TypedKey<Enchantment> smelterKey = TypedKey.create(RegistryKey.ENCHANTMENT, Key.key("customenchants:smelter"));
      TypedKey<Enchantment> farmerKey = TypedKey.create(RegistryKey.ENCHANTMENT, Key.key("customenchants:farmer"));
      TypedKey<Enchantment> harpoonKey = TypedKey.create(RegistryKey.ENCHANTMENT, Key.key("customenchants:harpoon"));
      TypedKey<Enchantment> veinminerKey = TypedKey.create(RegistryKey.ENCHANTMENT, Key.key("customenchants:veinminer"));
      TypedKey<Enchantment> lumberjackKey = TypedKey.create(RegistryKey.ENCHANTMENT, Key.key("customenchants:lumberjack"));
      TypedKey<Enchantment> excavatorKey = TypedKey.create(RegistryKey.ENCHANTMENT, Key.key("customenchants:excavator"));
      TypedKey<Enchantment> insightKey = TypedKey.create(RegistryKey.ENCHANTMENT, Key.key("customenchants:insight"));
      manager.registerEventHandler(RegistryEvents.ENCHANTMENT.compose().newHandler(event -> {
         WritableRegistry<Enchantment, Builder> registry = event.registry();
         registry.register(drillKey, builder -> {
            builder.description(Component.text("드릴"));
            builder.supportedItems(event.getOrCreateTag(ItemTypeTagKeys.PICKAXES));
            builder.weight(1);
            builder.maxLevel(3);
            builder.minimumCost(EnchantmentCost.of(20, 10));
            builder.maximumCost(EnchantmentCost.of(60, 20));
            builder.anvilCost(1);
            builder.activeSlots(new EquipmentSlotGroup[]{EquipmentSlotGroup.MAINHAND});
         });
         registry.register(magnetKey, builder -> {
            builder.description(Component.text("자석"));
            builder.supportedItems(event.getOrCreateTag(ItemTypeTagKeys.ENCHANTABLE_MINING));
            builder.weight(1);
            builder.maxLevel(1);
            builder.minimumCost(EnchantmentCost.of(15, 0));
            builder.maximumCost(EnchantmentCost.of(65, 0));
            builder.anvilCost(1);
            builder.activeSlots(new EquipmentSlotGroup[]{EquipmentSlotGroup.MAINHAND});
         });
         TypedKey<Enchantment> silkTouchKey = TypedKey.create(RegistryKey.ENCHANTMENT, Key.key("minecraft:silk_touch"));
         registry.register(smelterKey, builder -> {
            builder.description(Component.text("자동 제련"));
            builder.supportedItems(event.getOrCreateTag(ItemTypeTagKeys.PICKAXES));
            builder.weight(1);
            builder.maxLevel(1);
            builder.minimumCost(EnchantmentCost.of(15, 0));
            builder.maximumCost(EnchantmentCost.of(65, 0));
            builder.anvilCost(1);
            builder.activeSlots(new EquipmentSlotGroup[]{EquipmentSlotGroup.MAINHAND});
            builder.exclusiveWith(RegistrySet.keySet(RegistryKey.ENCHANTMENT, new TypedKey[]{silkTouchKey}));
         });
         registry.register(farmerKey, builder -> {
            builder.description(Component.text("농부"));
            builder.supportedItems(event.getOrCreateTag(ItemTypeTagKeys.HOES));
            builder.weight(1);
            builder.maxLevel(1);
            builder.minimumCost(EnchantmentCost.of(10, 0));
            builder.maximumCost(EnchantmentCost.of(50, 0));
            builder.anvilCost(1);
            builder.activeSlots(new EquipmentSlotGroup[]{EquipmentSlotGroup.MAINHAND});
         });
         TypedKey<Enchantment> channelingKey = TypedKey.create(RegistryKey.ENCHANTMENT, Key.key("minecraft:channeling"));
         TypedKey<Enchantment> riptideKey = TypedKey.create(RegistryKey.ENCHANTMENT, Key.key("minecraft:riptide"));
         registry.register(harpoonKey, builder -> {
            builder.description(Component.text("작살"));
            builder.supportedItems(event.getOrCreateTag(ItemTypeTagKeys.ENCHANTABLE_TRIDENT));
            builder.weight(1);
            builder.maxLevel(3);
            builder.minimumCost(EnchantmentCost.of(10, 10));
            builder.maximumCost(EnchantmentCost.of(30, 20));
            builder.anvilCost(1);
            builder.activeSlots(new EquipmentSlotGroup[]{EquipmentSlotGroup.MAINHAND});
            builder.exclusiveWith(RegistrySet.keySet(RegistryKey.ENCHANTMENT, new TypedKey[]{channelingKey, riptideKey}));
         });
         registry.register(veinminerKey, builder -> {
            builder.description(Component.text("광맥 채굴"));
            builder.supportedItems(event.getOrCreateTag(ItemTypeTagKeys.PICKAXES));
            builder.weight(1);
            builder.maxLevel(1);
            builder.minimumCost(EnchantmentCost.of(15, 0));
            builder.maximumCost(EnchantmentCost.of(65, 0));
            builder.anvilCost(1);
            builder.activeSlots(new EquipmentSlotGroup[]{EquipmentSlotGroup.MAINHAND});
         });
         registry.register(lumberjackKey, builder -> {
            builder.description(Component.text("벌목"));
            builder.supportedItems(event.getOrCreateTag(ItemTypeTagKeys.AXES));
            builder.weight(1);
            builder.maxLevel(1);
            builder.minimumCost(EnchantmentCost.of(15, 0));
            builder.maximumCost(EnchantmentCost.of(65, 0));
            builder.anvilCost(1);
            builder.activeSlots(new EquipmentSlotGroup[]{EquipmentSlotGroup.MAINHAND});
         });
         registry.register(excavatorKey, builder -> {
            builder.description(Component.text("굴착"));
            builder.supportedItems(event.getOrCreateTag(ItemTypeTagKeys.SHOVELS));
            builder.weight(1);
            builder.maxLevel(3);
            builder.minimumCost(EnchantmentCost.of(15, 10));
            builder.maximumCost(EnchantmentCost.of(55, 20));
            builder.anvilCost(1);
            builder.activeSlots(new EquipmentSlotGroup[]{EquipmentSlotGroup.MAINHAND});
         });
         registry.register(insightKey, builder -> {
            builder.description(Component.text("통찰"));
            builder.supportedItems(event.getOrCreateTag(ItemTypeTagKeys.SWORDS));
            builder.weight(1);
            builder.maxLevel(2);
            builder.minimumCost(EnchantmentCost.of(10, 10));
            builder.maximumCost(EnchantmentCost.of(40, 20));
            builder.anvilCost(1);
            builder.activeSlots(new EquipmentSlotGroup[]{EquipmentSlotGroup.MAINHAND});
         });
         registry.register(TypedKey.create(RegistryKey.ENCHANTMENT, Key.key("customenchants:soulbound")), builder -> {
            builder.description(Component.text("영혼 귀속"));
            builder.supportedItems(event.getOrCreateTag(ItemTypeTagKeys.ENCHANTABLE_DURABILITY));
            builder.weight(1);
            builder.maxLevel(1);
            builder.minimumCost(EnchantmentCost.of(10, 10));
            builder.maximumCost(EnchantmentCost.of(40, 20));
            builder.anvilCost(1);
            builder.activeSlots(new EquipmentSlotGroup[]{EquipmentSlotGroup.ANY});
         });
         registry.register(TypedKey.create(RegistryKey.ENCHANTMENT, Key.key("customenchants:ember")), builder -> {
            builder.description(Component.text("잔불"));
            builder.supportedItems(RegistrySet.keySet(RegistryKey.ITEM, TypedKey.create(RegistryKey.ITEM, Key.key("minecraft:shield"))));
            builder.weight(1);
            builder.maxLevel(1);
            builder.minimumCost(EnchantmentCost.of(10, 10));
            builder.maximumCost(EnchantmentCost.of(40, 20));
            builder.anvilCost(1);
            builder.activeSlots(new EquipmentSlotGroup[]{EquipmentSlotGroup.HAND});
         });
      }));
      List<TypedKey<Enchantment>> allEnchants = List.of(
         drillKey,
         magnetKey,
         smelterKey,
         farmerKey,
         harpoonKey,
         veinminerKey,
         lumberjackKey,
         excavatorKey,
         insightKey,
         TypedKey.create(RegistryKey.ENCHANTMENT, Key.key("customenchants:soulbound"))
      );
      manager.registerEventHandler(LifecycleEvents.TAGS.postFlatten(RegistryKey.ENCHANTMENT).newHandler(event -> {
         if (event instanceof PostFlattenTagRegistrar registrar) {
            registrar.addToTag(EnchantmentTagKeys.NON_TREASURE, allEnchants);
            registrar.addToTag(EnchantmentTagKeys.TRADEABLE, allEnchants);
         }
      }));
   }
}
