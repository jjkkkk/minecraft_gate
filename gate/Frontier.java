package gate;

import gate.Gate.Session;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.regex.Pattern;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.entity.EntityTransformEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.persistence.PersistentDataType;

final class Frontier implements Listener {
   final Gate g;
   final CaptureGifts gifts;
   final Garrison army;
   final Map<Integer, Long> healAfter = new HashMap<>();
   final Map<Integer, UUID> fighting = new HashMap<>();
   final Path file;
   final YamlConfiguration db;
   final NamespacedKey mark;
   final Map<UUID, Integer> choices = new HashMap<>();
   final Map<UUID, Integer> current = new HashMap<>();
   final Map<Integer, Integer> pulses = new HashMap<>();
   final Map<UUID, Long> firstArrival = new HashMap<>();
   final Map<UUID, Long> entered = new HashMap<>();
   boolean generating;
   int attempt;
   final Map<Integer, Territory> areas = new HashMap<>();
   final Set<Integer> pending = new HashSet<>();
   final Map<Integer, Integer> attempts = new HashMap<>();
   static final Set<Material> NATURAL = Set.of(
      Material.GRASS_BLOCK,
      Material.DIRT,
      Material.COARSE_DIRT,
      Material.PODZOL,
      Material.SAND,
      Material.RED_SAND,
      Material.STONE,
      Material.GRAVEL,
      Material.SNOW_BLOCK,
      Material.MYCELIUM,
      Material.ROOTED_DIRT,
      Material.MOSS_BLOCK,
      Material.TERRACOTTA,
      Material.MUD
   );

   Frontier(Gate var1) throws Exception {
      this.g = var1;
      this.army = new Garrison(this);
      this.gifts = new CaptureGifts(this);
      this.file = this.g.getDataFolder().toPath().resolve("frontier.yml");
      this.db = Files.exists(this.file) ? Profiles.read(this.file) : new YamlConfiguration();
      this.migrateRuins();
      this.mark = new NamespacedKey(this.g, "ruin_guard");
      Bukkit.getScheduler().runTaskTimer(this.g, this::tick, 20L, 20L);
   }

   void save() {
      try {
         Profiles.write(this.file, this.db);
      } catch (Exception var2) {
         throw new IllegalStateException(var2);
      }
   }

   World world() {
      return this.g.spawn().getWorld();
   }

   int count() {
      return this.db.getInt("count");
   }

   String path(int var1) {
      return (var1 < 1000000 ? "regions." : "exploration.") + var1 + ".";
   }

   String name(int var1) {
      return this.db.getString(this.path(var1) + "name");
   }

   Location naturalCenter(int var1) {
      return new Location(this.world(), Territory.centerX(var1), 64.0, Territory.centerZ(var1));
   }

   Location altar(int var1) {
      String var2 = this.path(var1);
      return new Location(this.world(), this.db.getInt(var2 + "x") + 0.5, this.db.getInt(var2 + "y") + 1, this.db.getInt(var2 + "z") + 0.5);
   }

   String owner(int var1) {
      return this.db.getString(this.path(var1) + "guild", "");
   }

   boolean owns(Session var1, int var2) {
      String var3 = this.owner(var2);
      return var3.isEmpty() ? var1.id().equals(this.db.getString(this.path(var2) + "character")) : var3.equals(var1.data().getString("guild"));
   }

   String holder(int var1) {
      String var2 = this.owner(var1);
      return !var2.isEmpty() ? var2 + " 길드" : this.db.getString(this.path(var1) + "owner-name", "");
   }

   String status(Session var1, int var2) {
      String var3 = this.holder(var2);
      return (var3.isEmpty() ? "미점령" : var3 + " 영지") + " · " + (this.g.waystones.access(var1, var2) ? "이동 가능" : "미활성") + " · " + this.gifts.status(var2);
   }

   boolean inside(Location var1, int var2, double var3) {
      Location var5 = this.altar(var2);
      return var5.getWorld() == var1.getWorld() && var5.distanceSquared(var1) <= var3 * var3;
   }

   Territory naturalArea(int var1) {
      return this.areas.computeIfAbsent(var1, var1x -> {
         Location var2 = this.center(var1x);
         return new Territory(var2.getBlockX(), var2.getBlockZ(), this.world().getSeed());
      });
   }

   boolean built(int var1) {
      return var1 > 0 && this.db.contains(this.path(var1) + "x");
   }

   int naturalRegion(Location var1) {
      if (var1.getWorld() != this.world()) {
         return 0;
      } else {
         int var2 = (int)Math.floor((var1.getX() + 1000.0) / 2000.0);
         int var3 = (int)Math.floor((var1.getZ() + 1000.0) / 2000.0);

         for (int var4 = var2 - 1; var4 <= var2 + 1; var4++) {
            for (int var5 = var3 - 1; var5 <= var3 + 1; var5++) {
               int var6 = Territory.id(var4, var5);
               if (this.area(var6).contains(var1.getX(), var1.getZ())) {
                  return var6;
               }
            }
         }

         return 0;
      }
   }

   void migrateRuins() {
      if (!this.db.getBoolean("independent-regions")) {
         for (int var1 = 1; var1 <= this.count(); var1++) {
            int var2 = this.region(this.altar(var1));
            if (var2 != 0) {
               for (String var3 : List.of("x", "y", "z", "guild")) {
                  this.db.set(this.path(var2) + var3, this.db.get(this.path(var1) + var3));
               }

               this.db.set("legacy-guards." + var1, var2);
            }
         }

         this.db.set("independent-regions", true);
         this.save();
      }
   }

   void explore(Player var1, int var2) {
      if (var2 != 0) {
         if (this.name(var2) == null) {
            Location var3 = var1.getLocation();
            String var4 = var3.getWorld().getBiome(var3).getKey().getKey();
            this.db.set(this.path(var2) + "name", this.themeName(var2, var4));
            this.save();
         }

         if (!this.built(var2) && this.pending.size() < 2 && this.pending.add(var2)) {
            Location var8 = this.center(var2);
            int var9 = this.attempts.merge(var2, 1, Integer::sum);
            Random var5 = new Random(this.world().getSeed() ^ (long)var2 << 24 ^ var9);
            int var6 = var8.getBlockX() + 16 * (var5.nextInt(73) - 36) + 8;
            int var7 = var8.getBlockZ() + 16 * (var5.nextInt(73) - 36) + 8;
            if (this.area(var2).contains(var6, var7) && this.world().getWorldBorder().isInside(new Location(this.world(), var6, 64.0, var7))) {
               this.world().getChunkAtAsync(var6 >> 4, var7 >> 4).whenComplete((var4x, var5x) -> {
                  if (this.g.isEnabled()) {
                     Bukkit.getScheduler().runTask(this.g, () -> {
                        try {
                           if (var5x == null && var4x != null && var4x.getInhabitedTime() < 1200L && !this.built(var2)) {
                              int[] var9x;
                              for (int var6x : var9x = new int[]{0, 3, -3}) {
                                 int[] var13;
                                 for (int var10 : var13 = new int[]{0, 3, -3}) {
                                    if (this.site(var2, var6 + var6x, var7 + var10)) {
                                       return;
                                    }
                                 }
                              }
                           }
                        } finally {
                           this.pending.remove(var2);
                        }
                     });
                  }
               });
            } else {
               this.pending.remove(var2);
            }
         }
      }
   }

   void generate() {
      int var1 = this.count() + 1;
      if (!this.generating && var1 <= this.db.getInt("target", 10)) {
         int var2 = var1 - 1;
         int var3 = (int)Math.ceil((Math.sqrt(var2 + 1) - 1.0) / 2.0);
         int var4 = 2 * var3;
         int var5 = (2 * var3 + 1) * (2 * var3 + 1) - 1 - var2;
         int var6 = 0;
         int var7 = 0;
         if (var4 > 0) {
            if (var5 < var4) {
               var6 = var3 - var5;
               var7 = -var3;
            } else if (var5 < 2 * var4) {
               var6 = -var3;
               var7 = -var3 + var5 - var4;
            } else if (var5 < 3 * var4) {
               var6 = -var3 + var5 - 2 * var4;
               var7 = var3;
            } else {
               var6 = var3;
               var7 = var3 - var5 + 3 * var4;
            }
         }

         int var8 = this.attempt++;
         Random var9 = new Random(this.world().getSeed() ^ (long)var1 << 33 ^ var8);
         int var10 = var6 * 10000 + 16 * (var9.nextInt(121) - 60) + 8;
         int var11 = var7 * 10000 + 16 * (var9.nextInt(121) - 60) + 8;
         World var12 = this.world();
         if (var12.getWorldBorder().isInside(new Location(var12, var10, 80.0, var11))) {
            this.generating = true;
            var12.getChunkAtAsync(var10 >> 4, var11 >> 4).whenComplete((var4x, var5x) -> {
               if (this.g.isEnabled()) {
                  Bukkit.getScheduler().runTask(this.g, () -> {
                     try {
                        if (var5x == null && var4x != null && var4x.getInhabitedTime() <= 1200L) {
                           int[] var9x;
                           for (int var6x : var9x = new int[]{0, -3, 3}) {
                              int[] var13;
                              for (int var10x : var13 = new int[]{0, -3, 3}) {
                                 if (this.site(var1, var10 + var6x, var11 + var10x)) {
                                    this.attempt = 0;
                                    return;
                                 }
                              }
                           }
                        }
                     } finally {
                        this.generating = false;
                     }
                  });
               }
            });
         }
      }
   }

   boolean naturalSite(int var1, int var2, int var3) {
      World var4 = this.world();
      int var5 = var4.getHighestBlockYAt(var2, var3, HeightMap.MOTION_BLOCKING_NO_LEAVES);
      if (var5 + 6 < var4.getMaxHeight() && var5 > var4.getMinHeight()) {
         boolean var6 = var4.getBlockAt(var2, var5, var3).getType() == Material.WATER;

         for (int var7 = -3; var7 <= 3; var7++) {
            for (int var8 = -3; var8 <= 3; var8++) {
               Material var9 = var4.getBlockAt(var2 + var7, var5, var3 + var8).getType();
               if (!NATURAL.contains(var9) && (!var6 || var9 != Material.WATER)) {
                  return false;
               }

               for (int var10 = 1; var10 < 6; var10++) {
                  Material var11 = var4.getBlockAt(var2 + var7, var5 + var10, var3 + var8).getType();
                  if (!var11.isAir() && var11 != Material.SHORT_GRASS && var11 != Material.SNOW && var11 != Material.FERN) {
                     return false;
                  }
               }
            }
         }

         LinkedHashMap<String,Integer> var21 = new LinkedHashMap();

         int[] var28;
         for (int var22 : var28 = new int[]{-3, 0, 3}) {
            int[] var15;
            for (int var12 : var15 = new int[]{-3, 0, 3}) {
               var21.merge(var4.getBiome(var2 + var22, var5, var3 + var12).getKey().getKey(), 1, Integer::sum);
            }
         }

         String var23 = (String)Collections.max(var21.entrySet(), Entry.comparingByValue()).getKey();
         String[] var25 = this.theme(var23);
         Random var27 = new Random(this.world().getSeed() + var1);
         boolean var29 = var1 < 1000000;
         String var30 = var29 ? this.themeName(var1, var23) : this.name(var1);
         String var31 = this.path(var1);
         this.db.set(var31 + "name", var30);
         this.db.set(var31 + "x", var2);
         this.db.set(var31 + "y", var5 + 1);
         this.db.set(var31 + "z", var3);
         if (var29) {
            this.db.set("count", var1);
         }

         try {
            this.save();
         } catch (RuntimeException var20) {
            this.db.set(var31 + "x", null);
            if (var29) {
               this.db.set("regions." + var1, null);
               this.db.set("count", var1 - 1);
            }

            throw var20;
         }

         if (var29) {
            if (var6) {
               for (int var33 = -1; var33 <= 1; var33++) {
                  for (int var41 = -1; var41 <= 1; var41++) {
                     Block var46 = var4.getBlockAt(var2 + var33, var5, var3 + var41);
                     if (var46.getType() == Material.WATER) {
                        var46.setType(Material.OAK_PLANKS, false);
                     }
                  }
               }
            }

            return true;
         } else {
            Material var32 = Material.valueOf(var25[5]);

            for (int var34 = -3; var34 <= 3; var34++) {
               for (int var16 = -3; var16 <= 3; var16++) {
                  if (var6) {
                     var4.getBlockAt(var2 + var34, var5, var3 + var16).setType(var32, false);
                  }

                  if (Math.abs(var34) == 3 && Math.abs(var16) == 3) {
                     int var17 = 2 + var27.nextInt(3);

                     for (int var18 = 1; var18 <= var17; var18++) {
                        var4.getBlockAt(var2 + var34, var5 + var18, var3 + var16).setType(var32, false);
                     }
                  } else if (Math.abs(var34) == 3 && Math.abs(var16) == 2) {
                     var4.getBlockAt(var2 + var34, var5 + 1, var3 + var16).setType(var32, false);
                  }
               }
            }

            if (var32 != Material.SANDSTONE && var32 != Material.DEEPSLATE_BRICKS) {
               if (var32 == Material.MOSSY_STONE_BRICKS) {
                  for (int var37 = -3; var37 <= 0; var37++) {
                     var4.getBlockAt(var2 + var37, var5 + 3, var3 - 3).setType(var32, false);
                  }

                  var4.getBlockAt(var2 - 3, var5 + 4, var3 - 3).setType(Material.MOSS_BLOCK, false);
               } else if (var32 == Material.PRISMARINE_BRICKS) {
                  int[] var51;
                  for (int var38 : var51 = new int[]{-3, 3}) {
                     var4.getBlockAt(var2 + var38, var5 + 1, var3).setType(Material.SEA_LANTERN, false);
                  }
               } else if (var32 == Material.POLISHED_ANDESITE) {
                  int[] var52;
                  for (int var39 : var52 = new int[]{-3, 3}) {
                     var4.getBlockAt(var2, var5 + 1, var3 + var39).setType(Material.BLUE_ICE, false);
                  }
               }
            } else {
               for (int var35 = -2; var35 <= 2; var35++) {
                  var4.getBlockAt(var2 + var35, var5 + 4, var3 - 3).setType(var32, false);
               }

               int[] var50;
               for (int var36 : var50 = new int[]{-3, 3}) {
                  for (int var19 = 1; var19 <= 4; var19++) {
                     var4.getBlockAt(var2 + var36, var5 + var19, var3 - 3).setType(var32, false);
                  }
               }
            }

            var4.getBlockAt(var2, var5 + 1, var3).setType(Material.CHISELED_STONE_BRICKS, false);

            for (Player var40 : Bukkit.getOnlinePlayers()) {
               this.g.atlas.send(var40);
            }

            return true;
         }
      } else {
         return false;
      }
   }

   String[] theme(String var1) {
      String[][] var2 = new String[][]{
         {"desert|badlands|savanna", "붉은모래", "황혼사암", "바람깎인", "사암관문", "SANDSTONE"},
         {"snow|frozen|ice|peak|grove", "서릿발", "흰숨결", "겨울망치", "눈마루", "POLISHED_ANDESITE"},
         {"birch|forest|taiga|jungle|cherry|pale", "은빛잎", "이슬가지", "달그늘", "숲길", "MOSSY_STONE_BRICKS"},
         {"swamp|river|beach|ocean", "물안개", "푸른물결", "갈대바람", "물굽이", "PRISMARINE_BRICKS"},
         {"mountain|hill|stony|windswept", "구름망치", "검은돌", "천둥울림", "고갯길", "DEEPSLATE_BRICKS"},
         {".*", "노을빛", "새벽별", "금빛이삭", "들녘", "STONE_BRICKS"}
      };
      return Arrays.stream(var2).filter(var1x -> Pattern.compile(var1x[0]).matcher(var1).find()).findFirst().orElseThrow();
   }

   String themeName(int var1, String var2) {
      String[] var3;
      String[] var10000;
      label63: {
         label62: {
            var3 = this.theme(var2);
            String var5;
            switch ((var5 = var3[5]).hashCode()) {
               case -1623257533:
                  if (var5.equals("PRISMARINE_BRICKS")) {
                     var10000 = new String[]{var3[4], "나루", "여울", "물가", "포구", "물목", "여울목"};
                     break label63;
                  }
                  break;
               case 43675844:
                  if (var5.equals("DEEPSLATE_BRICKS")) {
                     break label62;
                  }
                  break;
               case 155515457:
                  if (var5.equals("SANDSTONE")) {
                     var10000 = new String[]{var3[4], "모랫길", "바람길", "사구", "고원", "골짜기"};
                     break label63;
                  }
                  break;
               case 1359156148:
                  if (var5.equals("MOSSY_STONE_BRICKS")) {
                     var10000 = new String[]{var3[4], "숲", "고목길", "골짜기", "수풀", "들머리"};
                     break label63;
                  }
                  break;
               case 1707546020:
                  if (var5.equals("POLISHED_ANDESITE")) {
                     break label62;
                  }
            }

            var10000 = new String[]{var3[4], "초원", "언덕", "들판", "길목", "벌판"};
            break label63;
         }

         var10000 = new String[]{var3[4], "봉우리", "고개", "산길", "벼랑", "능선"};
      }

      String[] var4 = var10000;
      Random var11 = new Random(this.world().getSeed() + var1);
      String var6 = var3[1 + var11.nextInt(3)] + var4[var11.nextInt(var4.length)];
      HashSet var7 = new HashSet();

      for (int var8 = 1; var8 <= this.count(); var8++) {
         var7.add(this.name(var8));
      }

      ConfigurationSection var12 = this.db.getConfigurationSection("exploration");
      if (var12 != null) {
         for (String var9 : var12.getKeys(false)) {
            var7.add(var12.getString(var9 + ".name", ""));
         }
      }

      String[] var13 = new String[]{"잔별", "어스름", "달빛", "잊힌", "먼동", "흰구름", "검은바람", "노을", "깊은밤", "솔바람"};
      int var14 = 0;

      while (var7.contains(var6)) {
         var6 = var13[var14 % var13.length] + var3[1 + var11.nextInt(3)] + var4[var11.nextInt(var4.length)];
         if (++var14 > 500) {
            var6 = var3[1] + " 제" + var1 + "관문";
            break;
         }
      }

      return var6;
   }

   void choose(Player var1) {
      this.choose(var1, 0);
   }

   void choose(Player var1, int var2) {
      Form var3 = new Form(var1, () -> this.g.waiting(var1), "시작 지역 선택", "첫 모험을 시작할 지역을 고르세요.");

      for (int var4 = var2 * 8 + 1; var4 <= Math.min(this.count(), var2 * 8 + 8); var4++) {
         int var5 = var4;
         var3.actions.put(this.name(var4), () -> {
            this.choices.put(var1.getUniqueId(), var5);
            this.g.form(var1, true, "시작 지역 · " + this.name(var5));
         });
      }

      if (var2 > 0) {
         var3.actions.put("이전 지역", () -> this.choose(var1, var2 - 1));
      }

      if (this.count() > (var2 + 1) * 8) {
         var3.actions.put("다음 지역", () -> this.choose(var1, var2 + 1));
      }

      var3.actions.put("목록 새로고침", () -> this.choose(var1, var2));
      var3.actions.put("뒤로", () -> this.g.dialog(var1, "캐릭터 로그인"));
      var3.show();
   }

   Location start(int var1) {
      Location var2 = this.altar(var1);
      World var3 = var2.getWorld();

      int[] var7;
      for (int var4 : var7 = new int[]{32, 40, 24, 8, 2}) {
         for (int var8 = 0; var8 < 8; var8++) {
            double var9 = var8 * Math.PI / 4.0;
            int var11 = var2.getBlockX() + (int)(var4 * Math.cos(var9));
            int var12 = var2.getBlockZ() + (int)(var4 * Math.sin(var9));
            Block var13 = var3.getHighestBlockAt(var11, var12, HeightMap.MOTION_BLOCKING_NO_LEAVES);
            if ((NATURAL.contains(var13.getType()) || var4 == 2 && var13.getType().isSolid())
               && var13.getRelative(0, 1, 0).isEmpty()
               && var13.getRelative(0, 2, 0).isEmpty()
               && var3.getWorldBorder().isInside(var13.getLocation())) {
               return var13.getLocation().add(0.5, 1.0, 0.5);
            }
         }
      }

      return var2.add(0.0, 0.0, 0.0);
   }

   void used(int var1) {
      if (!this.db.getBoolean(this.path(var1) + "used")) {
         this.db.set(this.path(var1) + "used", true);
         int var2 = 0;

         for (int var3 = 1; var3 <= this.count(); var3++) {
            if (this.db.getBoolean(this.path(var3) + "used")) {
               var2++;
            }
         }

         int var4 = this.db.getInt("target", 10);
         if (var4 - var2 <= 3) {
            this.db.set("target", var4 + 5);
         }

         this.save();
      }
   }

   boolean enemy(Player var1, int var2) {
      Session var3 = (Session)this.g.live.get(var1.getUniqueId());
      return var3 != null
         && System.currentTimeMillis() >= this.firstArrival.getOrDefault(var1.getUniqueId(), 0L)
         && (var1.getGameMode() == GameMode.SURVIVAL || var1.getGameMode() == GameMode.ADVENTURE)
         && !var1.isDead()
         && this.inside(var1.getLocation(), var2, 18.0)
         && !this.owns(var3, var2);
   }

   boolean nearRuin(Block var1) {
      int var2 = this.region(var1.getLocation());
      return this.built(var2) && this.inside(var1.getLocation(), var2, 8.0);
   }

   @EventHandler(ignoreCancelled = true)
   public void build(BlockPlaceEvent var1) {
      if (this.nearRuin(var1.getBlock())) {
         var1.setCancelled(true);
         var1.getPlayer().sendMessage("유적 안에서는 블록을 놓을 수 없습니다.");
      }
   }

   @EventHandler(ignoreCancelled = true)
   public void breakRuin(BlockBreakEvent var1) {
      if (this.nearRuin(var1.getBlock())) {
         var1.setCancelled(true);
      }
   }

   @EventHandler(ignoreCancelled = true)
   public void bucket(PlayerBucketEmptyEvent var1) {
      if (this.nearRuin(var1.getBlock())) {
         var1.setCancelled(true);
      }
   }

   @EventHandler
   public void explosion(EntityExplodeEvent var1) {
      var1.blockList().removeIf(this::nearRuin);
   }

   @EventHandler
   public void explosion(BlockExplodeEvent var1) {
      var1.blockList().removeIf(this::nearRuin);
   }

   int tagged(Entity var1) {
      int var2 = (Integer)var1.getPersistentDataContainer().getOrDefault(this.mark, PersistentDataType.INTEGER, 0);
      return var2 > 0 && var2 < 1000000 ? this.db.getInt("legacy-guards." + var2) : var2;
   }

   void tick() {
      this.g.land.refreshDay();
      this.generate();
      HashSet<Integer> var1 = new HashSet();

      for (Player var2 : Bukkit.getOnlinePlayers()) {
         Session var4 = (Session)this.g.live.get(var2.getUniqueId());
         if (var4 != null) {
            int var5 = this.region(var2.getLocation());
            int var6 = this.current.getOrDefault(var2.getUniqueId(), 0);
            this.explore(var2, var5);
            if (var6 != var5 && System.currentTimeMillis() - this.entered.getOrDefault(var2.getUniqueId(), 0L) > 4000L) {
               this.current.put(var2.getUniqueId(), var5);
               this.entered.put(var2.getUniqueId(), System.currentTimeMillis());
               if (var5 > 0) {
                  var2.sendTitle("§6" + this.name(var5), "§7" + this.status(var4, var5), 16, 52, 24);
                  List var7 = var4.data().getIntegerList("atlas.visited");
                  if (!var7.contains(var5)) {
                     var7.add(var5);
                     var4.data().set("atlas.visited", var7);
                     this.g.persist(var4);
                  }
               }

               this.g.atlas.send(var2);
            }

            if (this.built(var5) && this.inside(var2.getLocation(), var5, 32.0)) {
               var1.add(var5);
            }
         }
      }

      for (int var8 : List.copyOf(this.fighting.keySet())) {
         if (!var1.contains(var8)) {
            Player var12 = Bukkit.getPlayer(this.fighting.remove(var8));
            if (var12 != null) {
               var12.sendMessage("전투 이탈 · 수호자가 8초 후 회복합니다.");
            }
         }
      }

      for (int var9 : var1) {
         this.army.tick(var9);
      }
   }

   @EventHandler(ignoreCancelled = true)
   public void transform(EntityTransformEvent var1) {
      if (this.tagged(var1.getEntity()) > 0) {
         var1.setCancelled(true);
      }
   }

   @EventHandler
   public void target(EntityTargetLivingEntityEvent var1) {
      int var2 = this.tagged(var1.getEntity());
      if (var2 > 0 && var1.getTarget() != null) {
         LivingEntity var4;
         if ((var4 = var1.getTarget()) instanceof Player) {
            Player var3 = (Player)var4;
            if (this.enemy(var3, var2)) {
               return;
            }
         }

         var1.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void hit(EntityDamageEvent var1) {
      int var2 = this.tagged(var1.getEntity());
      if (var2 != 0) {
         Entity var9;
         if ((var9 = var1.getEntity()) instanceof Mob) {
            Mob var8 = (Mob)var9;
            if (this.army.read(var8, this.army.epoch) != this.army.generation(var2)) {
               var1.setCancelled(true);
               return;
            }
         }

         Entity var7;
         if (var1 instanceof EntityDamageByEntityEvent var10 && (var7 = var10.getDamager()) instanceof Player) {
            Player var6 = (Player)var7;
            if (this.enemy(var6, var2)
               && !(Math.abs(var6.getY() - var1.getEntity().getY()) > 1.8)
               && !(var6.getLocation().distanceSquared(var1.getEntity().getLocation()) > 16.0)
               && var6.hasLineOfSight(var1.getEntity())) {
               if (!this.g.land.attack(var6, var2)) {
                  var1.setCancelled(true);
                  return;
               }

               var1.setDamage(Math.min(var1.getDamage(), 8.0) * Math.min(1.0, 1000.0 / this.army.hp(this.army.defense(var2))));
               return;
            }
         }

         var1.setCancelled(true);
      } else {
         if (var1 instanceof EntityDamageByEntityEvent var3 && this.tagged(var3.getDamager()) > 0) {
            Entity var5;
            if ((var5 = var1.getEntity()) instanceof Player) {
               Player var4 = (Player)var5;
               if (this.enemy(var4, this.tagged(var3.getDamager()))) {
                  return;
               }
            }

            var1.setCancelled(true);
         }
      }
   }

   @EventHandler
   public void death(EntityDeathEvent var1) {
      int var2 = this.tagged(var1.getEntity());
      if (var2 != 0) {
         var1.getDrops().clear();
         var1.setDroppedExp(0);
         Player var3 = var1.getEntity().getKiller();
         if (var3 != null && this.enemy(var3, var2)) {
            LivingEntity var5;
            if ((var5 = var1.getEntity()) instanceof Mob) {
               Mob var4 = (Mob)var5;
               if (this.army.last(var2, var4)) {
                  Session var6 = (Session)this.g.live.get(var3.getUniqueId());
                  this.gifts.capture(var3, var6, var2);
                  this.fighting.remove(var2);
                  this.healAfter.remove(var2);

                  for (Player var7 : Bukkit.getOnlinePlayers()) {
                     var7.sendMessage("⚑ " + this.holder(var2) + " · " + this.name(var2) + " 유적 점령");
                     this.g.atlas.send(var7);
                  }

                  return;
               }
            }
         }
      }
   }

   @EventHandler
   public void quit(PlayerQuitEvent var1) {
      this.clear(var1.getPlayer());
   }

   void clear(Player var1) {
      UUID var2 = var1.getUniqueId();
      this.firstArrival.remove(var2);
      this.choices.remove(var2);
      this.current.remove(var2);
      this.entered.remove(var2);
   }

   Location center(int var1) {
      return ManualRuins.center(this, var1);
   }

   Territory area(int var1) {
      return ManualRuins.area(this, var1);
   }

   int region(Location var1) {
      return ManualRuins.region(this, var1);
   }

   boolean site(int var1, int var2, int var3) {
      return ManualRuins.site(this, var1, var2, var3);
   }
}
