package gate;

import gate.Gate.Session;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.stream.Stream;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

final class Admin {
   final Gate g;
   final Path root;
   final Set<UUID> imports = new HashSet<>();
   final Map<UUID, Long> start = new HashMap<>();
   final Map<String, Long> backups = new HashMap<>();
   final Map<CommandSender, gate.Admin.Review> reviews = new WeakHashMap<>();

   Admin(Gate var1) {
      this.g = var1;
      this.root = var1.getDataFolder().toPath();
   }

   String inventory(YamlConfiguration var1, String var2) {
      String var3 = var1.getString("state." + var2);
      if (var3 == null) {
         return "(없음)";
      } else {
         ArrayList var4 = new ArrayList();
         int var5 = 0;

         ItemStack[] var9;
         for (ItemStack var6 : var9 = CharacterState.unpack(var3)) {
            var5++;
            if (var6 != null && !var6.getType().isAir()) {
               var4.add(
                  var5
                     + " "
                     + (var6.hasItemMeta() && var6.getItemMeta().hasDisplayName() ? var6.getItemMeta().getDisplayName() : var6.getType().getKey().getKey())
                     + " ×"
                     + var6.getAmount()
               );
            }
         }

         return var4.isEmpty() ? "(비어 있음)" : String.join(", ", var4);
      }
   }

   String summary(YamlConfiguration var1) {
      return "장비·소지품 · " + this.inventory(var1, "inventory") + "\n엔더 상자 · " + this.inventory(var1, "ender");
   }

   Path original(UUID var1) {
      return this.root.resolve("before-install/" + var1 + ".yml");
   }

   Path mark(UUID var1) {
      return this.root.resolve("item-claims/" + var1 + ".yml");
   }

   boolean available(Player var1) {
      UUID var2 = var1.getUniqueId();
      if (Files.exists(this.mark(var2))) {
         return false;
      } else {
         try {
            YamlConfiguration var3 = Profiles.read(this.original(var2));

            for (String var4 : List.of("inventory", "ender")) {
               ItemStack[] var9;
               for (ItemStack var6 : var9 = CharacterState.unpack(var3.getString("state." + var4))) {
                  if (var6 != null && !var6.getType().isAir()) {
                     return true;
                  }
               }
            }
         } catch (Exception var10) {
            this.g.getLogger().warning("기존 아이템 기록 확인 실패 · " + var2);
         }

         return false;
      }
   }

   void first(Player var1) {
      UUID var2 = var1.getUniqueId();
      UUID var3 = (UUID)this.g.gates.get(var2);

      try {
         YamlConfiguration var4 = Profiles.read(this.original(var2));
         Form var5 = new Form(var1, () -> Objects.equals(var3, this.g.gates.get(var2)), "기존 아이템 이전", this.summary(var4) + "\n이 자리의 아이템을 한 캐릭터로 옮길 수 있습니다.");
         var5.actions.put("기존 캐릭터로 이전", () -> {
            this.imports.add(var2);
            this.g.form(var1, false, "받을 캐릭터로 로그인하세요.");
         });
         var5.actions.put("새 캐릭터로 이전", () -> {
            this.imports.add(var2);
            this.g.form(var1, true, "아이템을 받을 캐릭터를 만드세요.");
         });
         var5.actions.put("나중에 하기", () -> {
            this.imports.remove(var2);
            this.g.dialog(var1, "기존 아이템을 보관해 두었습니다.");
         });
         var5.show();
      } catch (Exception var6) {
         this.g.dialog(var1, "기존 아이템 기록을 읽지 못했습니다.");
      }
   }

   static boolean empty(ItemStack var0) {
      return var0 == null || var0.getType().isAir();
   }

   static String merge(String var0, String var1, boolean var2) {
      ItemStack[] var3 = CharacterState.unpack(var1);
      if (var0 == null) {
         return var1;
      } else {
         ItemStack[] var4 = CharacterState.unpack(var0);
         int var5 = var2 ? Math.min(36, var4.length) : var4.length;

         for (int var6 = 0; var6 < Math.min(var3.length, var4.length); var6++) {
            if (!empty(var3[var6]) && empty(var4[var6])) {
               var4[var6] = var3[var6];
               var3[var6] = null;
            }
         }

         for (ItemStack var12 : var3) {
            if (!empty(var12)) {
               for (int var10 = 0; var10 < var5; var10++) {
                  if (!empty(var4[var10]) && var4[var10].isSimilar(var12)) {
                     int var11 = Math.min(var12.getAmount(), Math.max(0, var4[var10].getMaxStackSize() - var4[var10].getAmount()));
                     var4[var10].setAmount(var4[var10].getAmount() + var11);
                     var12.setAmount(var12.getAmount() - var11);
                     if (empty(var12) || var12.getAmount() == 0) {
                        break;
                     }
                  }
               }

               if (var12.getAmount() > 0) {
                  int var13 = 0;

                  while (var13 < var5 && !empty(var4[var13])) {
                     var13++;
                  }

                  if (var13 == var5) {
                     throw new IllegalStateException("공간 부족");
                  }

                  var4[var13] = var12;
               }
            }
         }

         return CharacterState.pack(var4);
      }
   }

   void migrate(String var1, YamlConfiguration var2) throws Exception {
      UUID var3 = UUID.fromString(var2.getString("import-seat"));
      Path var4 = this.mark(var3);
      if (Files.exists(var4) && !var1.equals(Profiles.read(var4).getString("id"))) {
         var2.set("import-seat", null);
         Profiles.write(this.g.store.file(var1), var2);
         throw new IllegalStateException("이전 완료된 자리");
      } else {
         YamlConfiguration var5 = Profiles.read(this.original(var3));
         boolean var6 = !var2.contains("state.inventory");
         String var7 = merge(var2.getString("state.inventory"), var5.getString("state.inventory"), true);
         String var8 = merge(var2.getString("state.ender"), var5.getString("state.ender"), false);
         Profiles.write(this.g.store.file(var1), var2);
         YamlConfiguration var9 = new YamlConfiguration();
         var9.set("id", var1);
         Profiles.write(var4, var9);
         var2.set("state.inventory", var7);
         var2.set("state.ender", var8);
         if (var6) {
            var2.set("state.slot", var5.get("state.slot"));
            var2.set("state.position", this.g.spawn());
         }

         var2.set("import-seat", null);
         Profiles.write(this.g.store.file(var1), var2);
      }
   }

   void gift(CommandSender var1, String[] var2) throws Exception {
      if (var1.hasPermission("charactergate.admin")) {
         Session var3 = var1 instanceof Player var4 ? (Session)this.g.live.get(var4.getUniqueId()) : null;
         String var5 = var2.length == 1 ? Profiles.normalize(var2[0]) : (var2.length == 0 && var3 != null ? var3.id() : "");
         if (!var5.isEmpty() && Files.exists(this.g.store.file(var5))) {
            for (Player var6 : Bukkit.getOnlinePlayers()) {
               Session var8 = (Session)this.g.live.get(var6.getUniqueId());
               if (var8 != null && var5.equals(var8.id())) {
                  List var9 = var8.data().getStringList("reward.queue");
                  ArrayList var10 = new ArrayList(var9);
                  var10.add("?");
                  var8.data().set("reward.queue", var10);
                  if (!this.g.persist(var8)) {
                     var8.data().set("reward.queue", var9);
                     throw new IOException();
                  }

                  var1.sendMessage(var5 + " · 휴식 선물 1회 지급");
                  this.g.reward.deliver(var6, var8);
                  return;
               }
            }

            if (this.g.reserved.contains(var5)) {
               var1.sendMessage("캐릭터 저장 후 다시 시도하세요.");
            } else {
               YamlConfiguration var11 = Profiles.read(this.g.store.file(var5));
               List var12 = var11.getStringList("reward.queue");
               var12.add("?");
               var11.set("reward.queue", var12);
               Profiles.write(this.g.store.file(var5), var11);
               var1.sendMessage(var5 + " · 다음 로그인에 휴식 선물 1회 지급");
            }
         } else {
            var1.sendMessage("/휴식선물 <캐릭터 아이디>");
         }
      }
   }

   // $VF: Could not inline inconsistent finally blocks
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   void backup(Session var1) {
      try {
         if (!var1.data().contains("state.inventory")) {
            return;
         }

         YamlConfiguration var2 = new YamlConfiguration();

         for (String var3 : List.of("inventory", "ender", "slot")) {
            var2.set("state." + var3, var1.data().get("state." + var3));
         }

         long var20 = System.currentTimeMillis();
         Path var5 = this.root.resolve("backups/" + var1.id());
         Profiles.write(var5.resolve(var20 + ".yml"), var2);
         this.backups.put(var1.id(), var20);
         Throwable var6 = null;
         Object var7 = null;

         try {
            Stream<Path> var8 = Files.list(var5);

            try {
               for (Path var9 : var8.filter(var0 -> var0.toString().endsWith(".yml"))
                  .sorted(Comparator.reverseOrder())
                  .skip(Math.max(1, this.g.getConfig().getInt("backup-count", 12)))
                  .toList()) {
                  Files.deleteIfExists(var9);
               }
            } finally {
               if (var8 != null) {
                  var8.close();
               }
            }
         } catch (Throwable var18) {
            if (var6 == null) {
               var6 = var18;
            } else if (var6 != var18) {
               var6.addSuppressed(var18);
            }

            throw var18;
         }
      } catch (Exception var19) {
         this.g.getLogger().warning("백업 실패 · " + var1.id());
      }
   }

   void tick() {
      for (Player var1 : Bukkit.getOnlinePlayers()) {
         Session var3 = (Session)this.g.live.get(var1.getUniqueId());
         if (var3 != null && !var1.isDead()) {
            long var4 = this.g.getConfig().getLong("idle-lock-minutes", 10L);
            if (var4 > 0L && var1.getIdleDuration().toMinutes() >= var4) {
               this.g.logout(var1);
            } else {
               long var6 = this.g.getConfig().getLong("backup-interval-minutes", 15L);
               if (var6 > 0L && (System.currentTimeMillis() - this.backups.getOrDefault(var3.id(), 0L)) / 60000L >= var6) {
                  CharacterState.capture(var1, var3.data());
                  this.backup(var3);
               }
            }
         }
      }
   }

   static boolean valid(String var0) {
      return Form.validPin(var0);
   }

   static void setPassword(YamlConfiguration var0, String var1) {
      byte[] var2 = Profiles.salt();

      try {
         byte[] var3 = Profiles.hash(var1.toCharArray(), var2);
         var0.set("hash", Base64.getEncoder().encodeToString(var3));
         var0.set("salt", Base64.getEncoder().encodeToString(var2));
         var0.set("password", null);
         var0.set("recovery", null);
         var0.set("expires", null);
      } catch (Exception var4) {
         throw new IllegalStateException("비밀번호 저장 실패", var4);
      }
   }

   static boolean matches(YamlConfiguration var0, String var1) {
      try {
         return var0.contains("password")
            ? var1.equals(var0.getString("password"))
            : MessageDigest.isEqual(
               Profiles.hash(var1.toCharArray(), Base64.getDecoder().decode(var0.getString("salt"))), Base64.getDecoder().decode(var0.getString("hash"))
            );
      } catch (Exception var2) {
         return false;
      }
   }

   // $VF: Could not inline inconsistent finally blocks
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   static void migrateSecrets(Path var0, String var1) throws Exception {
      Throwable var2 = null;
      Object var3 = null;

      try {
         DirectoryStream<Path> var4 = Files.newDirectoryStream(var0, var1);

         try {
            for (Path var5 : var4) {
               YamlConfiguration var7 = Profiles.read(var5);
               if (var7.isString("password")) {
                  Object var8 = var7.get("recovery");
                  Object var9 = var7.get("expires");
                  setPassword(var7, var7.getString("password"));
                  var7.set("recovery", var8);
                  var7.set("expires", var9);
                  Profiles.write(var5, var7);
               }
            }
         } finally {
            if (var4 != null) {
               var4.close();
            }
         }
      } catch (Throwable var15) {
         if (var2 == null) {
            var2 = var15;
         } else if (var2 != var15) {
            var2.addSuppressed(var15);
         }

         throw var15;
      }
   }

   void change(Player var1, Session var2) {
      Form var3 = new Form(var1, () -> this.g.live.get(var1.getUniqueId()) == var2, "비밀번호 변경", "숫자 4~8자리를 선택하세요.");
      var3.secrets.put("old", "현재 비밀번호");
      var3.secrets.put("new", "새 비밀번호");
      var3.secrets.put("repeat", "새 비밀번호 확인");
      var3.actions.put("변경", () -> {
         String var4 = var3.get("new");
         if (valid(var4) && var4.equals(var3.get("repeat")) && matches(var2.data(), var3.get("old"))) {
            String var5 = var2.data().saveToString();
            setPassword(var2.data(), var4);
            if (this.g.persist(var2)) {
               var1.sendMessage("비밀번호가 변경되었습니다.");
            } else {
               try {
                  var2.data().loadFromString(var5);
               } catch (Exception var6) {
               }
            }
         } else {
            var1.sendMessage("입력 내용을 확인하세요.");
         }
      });
      var3.show();
   }

   void recover(Player var1) {
      UUID var2 = (UUID)this.g.gates.get(var1.getUniqueId());
      Form var3 = new Form(var1, () -> Objects.equals(var2, this.g.gates.get(var1.getUniqueId())), "비밀번호 복구", "OP가 발급한 일회용 코드를 입력하세요.");
      var3.fields.put("id", "아이디");
      var3.fields.put("code", "복구 코드");
      var3.secrets.put("new", "새 비밀번호");
      var3.secrets.put("repeat", "새 비밀번호 확인");
      var3.actions.put("복구", () -> {
         try {
            String var3x = Profiles.normalize(var3.get("id"));
            String var4 = var3.get("new");
            if (var3x.isEmpty() || this.g.reserved.contains(var3x) || !valid(var4) || !var4.equals(var3.get("repeat"))) {
               throw new IllegalArgumentException();
            }

            Path var5 = this.g.store.file(var3x);
            YamlConfiguration var6 = Profiles.read(var5);
            if (var6.getLong("expires") < System.currentTimeMillis() || !Objects.equals(var6.getString("recovery"), var3.get("code"))) {
               throw new IllegalArgumentException();
            }

            setPassword(var6, var4);
            Profiles.write(var5, var6);
            this.g.dialog(var1, "새 비밀번호로 로그인하세요.");
         } catch (Exception var7) {
            this.g.dialog(var1, "아이디·코드·비밀번호를 확인하세요.");
         }
      });
      var3.actions.put("뒤로", () -> this.g.dialog(var1, "로그인하세요."));
      var3.show();
   }

   // $VF: Could not inline inconsistent finally blocks
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   void command(CommandSender var1, String[] var2) throws Exception {
      if (var2.length == 0) {
         var1.sendMessage("/cgadmin 자리 | 복구코드 <아이디> | 백업 <아이디> | 비교/복원 <아이디> <번호>");
      } else if (var2[0].equals("자리")) {
         for (Player var17 : Bukkit.getOnlinePlayers()) {
            Session var20 = (Session)this.g.live.get(var17.getUniqueId());
            var1.sendMessage(
               this.g.getConfig().getString("seats." + var17.getUniqueId(), var17.getName())
                  + " · "
                  + (
                     var20 == null
                        ? "대기"
                        : var20.id()
                           + " · "
                           + (System.currentTimeMillis() - this.start.getOrDefault(var17.getUniqueId(), System.currentTimeMillis())) / 60000L
                           + "분"
                  )
            );
         }
      } else {
         String var3 = var2.length >= 2 ? Profiles.normalize(var2[1]) : "";
         if (!var3.isEmpty() && Files.exists(this.g.store.file(var3))) {
            Path var4 = this.root.resolve("backups/" + var3);
            if (var2[0].equals("백업")) {
               if (!Files.exists(var4)) {
                  var1.sendMessage("백업 없음");
               } else {
                  Throwable var19 = null;
                  Object var22 = null;

                  try {
                     Stream<Path> var23 = Files.list(var4);

                     try {
                        var23.sorted(Comparator.reverseOrder()).forEach(var1x -> var1.sendMessage(var1x.getFileName().toString().replace(".yml", "")));
                     } finally {
                        if (var23 != null) {
                           var23.close();
                        }
                     }
                  } catch (Throwable var16) {
                     if (var19 == null) {
                        var19 = var16;
                     } else if (var19 != var16) {
                        var19.addSuppressed(var16);
                     }

                     throw var16;
                  }
               }
            } else if (this.g.reserved.contains(var3)) {
               var1.sendMessage("로그아웃 후 가능합니다.");
            } else {
               YamlConfiguration var5 = Profiles.read(this.g.store.file(var3));
               if (var2[0].equals("복구코드")) {
                  String var21 = UUID.randomUUID().toString().replace("-", "").substring(0, 20);
                  var5.set("recovery", var21);
                  var5.set("expires", System.currentTimeMillis() + 600000L);
                  Profiles.write(this.g.store.file(var3), var5);
                  var1.sendMessage("10분간 유효 · " + var21);
               } else if (var2.length == 3 && var2[2].matches("[0-9]{10,17}")) {
                  YamlConfiguration var6 = Profiles.read(var4.resolve(var2[2] + ".yml"));
                  String var7 = var5.getString("state.inventory")
                     + var5.getString("state.ender")
                     + var6.getString("state.inventory")
                     + var6.getString("state.ender");
                  if (var2[0].equals("비교")) {
                     var1.sendMessage("현재\n" + this.summary(var5) + "\n복원 후\n" + this.summary(var6));
                     this.reviews.put(var1, new gate.Admin.Review(var3, var2[2], var7, System.currentTimeMillis() + 120000L));
                     var1.sendMessage("확정: /cgadmin 복원 " + var3 + " " + var2[2]);
                  } else {
                     gate.Admin.Review var8 = this.reviews.remove(var1);
                     if (var2[0].equals("복원")
                        && var8 != null
                        && var8.id.equals(var3)
                        && var8.key.equals(var2[2])
                        && var8.identity.equals(var7)
                        && var8.until >= System.currentTimeMillis()) {
                        this.backup(new Session(var3, var5));

                        for (String var9 : List.of("inventory", "ender", "slot")) {
                           var5.set("state." + var9, var6.get("state." + var9));
                        }

                        Profiles.write(this.g.store.file(var3), var5);
                        var1.sendMessage("복원 완료");
                     } else {
                        var1.sendMessage("먼저 같은 백업을 비교하세요.");
                     }
                  }
               } else {
                  throw new IllegalArgumentException();
               }
            }
         } else {
            throw new IllegalArgumentException();
         }
      }
   }

   record Review(String id, String key, String identity, long until) {
   }
}
