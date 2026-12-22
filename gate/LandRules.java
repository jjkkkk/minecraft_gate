package gate;

import gate.Gate.Session;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

final class LandRules {
   final Gate g;
   final Frontier f;
   long shownDay = Long.MIN_VALUE;

   void refreshDay() {
      VisitGifts.refresh(this);
   }

   LandRules(Gate var1) {
      this.g = var1;
      this.f = this.g.frontier;
   }

   int setting(String var1, int var2) {
      return Math.max(0, this.g.getConfig().getInt(var1, var2));
   }

   long day(long var1) {
      ZoneId var3 = ZoneId.of("Asia/Seoul");
      return Instant.ofEpochMilli(var1).atZone(var3).minusHours(Math.min(23, this.setting("daily-reset-hour", 0))).toLocalDate().toEpochDay();
   }

   boolean occupied(int var1) {
      return !this.f.holder(var1).isEmpty();
   }

   String claim(Session var1, int var2) {
      return "visits." + var1.id() + "." + var2;
   }

   boolean unclaimed(Session var1, int var2) {
      int var3 = this.setting("visit.daily-per-site", 1);
      String var4 = this.claim(var1, var2);
      return this.occupied(var2)
         && this.g.getConfig().getBoolean("visit.enabled", true)
         && (var3 == 0 || this.f.db.getLong(var4 + ".day", -1L) != this.day(System.currentTimeMillis()) || this.f.db.getInt(var4 + ".count") < var3);
   }

   String marker(Session var1, int var2, String var3) {
      return VisitGifts.marker(this, var1, var2, var3);
   }

   long left(Player var1) {
      return Math.max(0L, this.f.db.getLong("visit-after." + var1.getUniqueId()) - System.currentTimeMillis());
   }

   void visit(Player var1, Session var2, int var3) {
      VisitGifts.visit(this, var1, var2, var3);
   }

   void save(String var1) {
      try {
         this.f.save();
      } catch (RuntimeException var4) {
         try {
            this.f.db.loadFromString(var1);
         } catch (Exception var3) {
         }

         throw var4;
      }
   }

   void deliver(Player var1, Session var2) {
      VisitGifts.deliver(this, var1, var2);
   }

   boolean attack(Player var1, int var2) {
      if (this.occupied(var2) && this.g.getConfig().getBoolean("challenge.enabled", true)) {
         Session var3 = (Session)this.g.live.get(var1.getUniqueId());
         if (var3 == null) {
            return false;
         } else {
            String var4 = this.f.path(var2) + "challenge.";
            long var5 = System.currentTimeMillis();
            long var7 = this.f.db.getLong(var4 + "end");
            if (var7 != 0L && var5 >= var7) {
               String var9 = this.f.db.saveToString();
               this.f.db.set(var4 + "end", null);
               this.f.db.set(var4 + "participants", null);
               this.f.db.set(var4 + "protected-until", var7 + 60000L * this.setting("challenge.protection-minutes", 720));
               this.f.db.set(this.f.path(var2) + "epoch", this.f.army.generation(var2) + 1);
               this.f.db.set(this.f.path(var2) + "defeated", null);
               this.save(var9);
               var7 = 0L;
            }

            long var17 = this.f.db.getLong(var4 + "protected-until") - var5;
            if (var17 > 0L) {
               var1.sendActionBar("점령지 보호 중 · " + (var17 + 59999L) / 60000L + "분 남음");
               return false;
            } else if (var7 > var5 && this.f.db.getBoolean(var4 + "participants." + var3.id())) {
               return true;
            } else {
               String var11 = var4 + "daily." + var3.id() + ".";
               long var12 = this.day(var5);
               int var14 = this.f.db.getLong(var11 + "date", -1L) == var12 ? this.f.db.getInt(var11 + "count") : 0;
               int var15 = this.setting("challenge.daily-attempts", 1);
               if (var15 > 0 && var14 >= var15) {
                  var1.sendActionBar("오늘 이 지역의 도전 기회를 모두 사용했습니다.");
                  return false;
               } else {
                  String var16 = this.f.db.saveToString();
                  if (var7 == 0L) {
                     var7 = var5 + 60000L * Math.max(1, this.setting("challenge.minutes", 60));
                     this.f.db.set(var4 + "end", var7);
                  }

                  this.f.db.set(var4 + "participants." + var3.id(), true);
                  this.f.db.set(var11 + "date", var12);
                  this.f.db.set(var11 + "count", var14 + 1);
                  this.save(var16);
                  var1.sendMessage("점령 도전 · 이 지역의 남은 도전 시간 " + (var7 - var5 + 59999L) / 60000L + "분");
                  return true;
               }
            }
         }
      } else {
         return true;
      }
   }

   void end(int var1) {
      String var2 = this.f.path(var1) + "challenge.";

      for (String var3 : List.of("end", "participants", "protected-until")) {
         this.f.db.set(var2 + var3, null);
      }
   }

   // $VF: Could not inline inconsistent finally blocks
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   void command(Player var1, Session var2, String[] var3) throws Exception {
      int var4 = this.f.region(var1.getLocation());
      if (!this.f.built(var4)) {
         var1.sendMessage("이 지역에는 점령 가능한 유적이 없습니다.");
      } else if (var3.length == 0 || var3[0].equals("소유자")) {
         var1.sendMessage(this.f.name(var4) + " · " + (this.occupied(var4) ? this.f.holder(var4) : "중립"));
      } else if (!var1.hasPermission("charactergate.admin")) {
         var1.sendMessage("관리자만 소유권을 변경할 수 있습니다.");
      } else {
         String var5 = null;
         String var6 = null;
         String var7 = null;
         if (var3.length == 3
            && var3[0].equals("이전")
            && var3[1].equals("길드")
            && this.g.getConfig().getConfigurationSection("guilds").getKeys(false).contains(var3[2])) {
            var5 = var3[2];
         } else if (var3.length == 3 && var3[0].equals("이전") && var3[1].equals("개인")) {
            Throwable var8 = null;
            Object var9 = null;

            try {
               DirectoryStream<Path> var10 = Files.newDirectoryStream(this.g.store.root, "profile-*.yml");

               try {
                  for (Path var11 : var10) {
                     YamlConfiguration var13 = Profiles.read(var11);
                     String var14 = var13.getString("id");
                     if (var14 != null) {
                        String var15 = var13.getString("map.display-name", var14);
                        if (var14.equalsIgnoreCase(var3[2]) || var15.equals(var3[2])) {
                           if (var6 != null) {
                              var1.sendMessage("이름이 중복됩니다. 캐릭터 아이디를 입력하세요.");
                              return;
                           }

                           var6 = var14;
                           var7 = var15;
                        }
                     }
                  }
               } finally {
                  if (var10 != null) {
                     var10.close();
                  }
               }
            } catch (Throwable var21) {
               if (var8 == null) {
                  var8 = var21;
               } else if (var8 != var21) {
                  var8.addSuppressed(var21);
               }

               throw var21;
            }

            if (var6 == null) {
               var1.sendMessage("캐릭터를 찾을 수 없습니다.");
               return;
            }
         } else if (var3.length != 1 || !var3[0].equals("중립화")) {
            var1.sendMessage("/점령지 이전 개인 <캐릭터> · /점령지 이전 길드 <길드> · /점령지 중립화");
            return;
         }

         String var22 = var5;
         String var23 = var6;
         String var24 = var7;
         int var25 = this.f.army.generation(var4);
         Form var26 = new Form(
            var1,
            () -> this.g.live.get(var1.getUniqueId()) == var2 && var1.hasPermission("charactergate.admin") && var25 == this.f.army.generation(var4),
            "점령지 소유권 변경",
            this.f.name(var4)
               + " · "
               + (this.occupied(var4) ? this.f.holder(var4) : "중립")
               + " → "
               + (var5 != null ? var5 + " 길드" : (var7 != null ? var7 : "중립"))
         );
         var26.actions.put("확인", () -> {
            String var7x = this.f.db.saveToString();
            String var8x = this.f.path(var4);
            int var9x = this.f.army.defense(var4);
            this.f.db.set(var8x + "guild", var22);
            this.f.db.set(var8x + "character", var23);
            this.f.db.set(var8x + "owner-name", var24);
            this.f.db.set(var8x + "guard-level", var9x);
            this.f.db.set(var8x + "epoch", var25 + 1);
            this.f.db.set(var8x + "defeated", null);
            this.end(var4);
            this.save(var7x);
            var1.closeDialog();

            for (Player var10x : Bukkit.getOnlinePlayers()) {
               this.g.atlas.send(var10x);
            }

            var1.sendMessage("소유권을 변경했습니다.");
         });
         var26.actions.put("취소", var1::closeDialog);
         var26.show();
      }
   }
}
