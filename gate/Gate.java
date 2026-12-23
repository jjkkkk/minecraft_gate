package gate;

import io.papermc.paper.event.player.AsyncChatEvent;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;

public final class Gate extends JavaPlugin implements Listener {
   final Map<UUID, gate.Gate.Session> live = new ConcurrentHashMap<>();
   final Map<UUID, UUID> gates = new HashMap<>();
   private final Set<UUID> busy = new HashSet<>();
   private final Set<UUID> internal = new HashSet<>();
   final Set<String> reserved = new HashSet<>();
   private final Map<String, Long> delayed = new HashMap<>();
   private final Map<String, gate.Gate.Session> unsaved = new HashMap<>();
   private final ExecutorService workers = new ThreadPoolExecutor(2, 2, 0L, TimeUnit.SECONDS, new ArrayBlockingQueue<>(12));
   Profiles store;
   private Applications applications;
   MapLink mapLink;
   Guilds guilds;
   Admin admin;
   Reward reward;
   Homes homes;
   Frontier frontier;
   LandRules land;
   Waystones waystones;
   TravelMap travelMap;
   Atlas atlas;
   private static final String OPEN = "charactergate:login";
   private static final String CREATE = "charactergate:create";
   final Map<UUID, Form> forms = new HashMap<>();
   final Map<UUID, String> birthChoices = new HashMap<>();
   final Map<UUID, String> loginIds = new HashMap<>();

   void logout(Player var1) {
      if (this.finish(var1, false)) {
         this.enter(var1);
         var1.sendMessage("캐릭터 저장 완료 · 다음 사람이 로그인할 수 있습니다.");
      }
   }

   private static Component msg(String var0) {
      return Component.text(var0);
   }

   private static long now() {
      return System.currentTimeMillis();
   }

   public void onEnable() {
      this.saveDefaultConfig();
      this.getServer().getMessenger().registerOutgoingPluginChannel(this, "charactergate:keyboard");
      if (!this.getConfig().contains("registration-requires-approval", true)) {
         this.getConfig().set("registration-requires-approval", false);
         this.saveConfig();
      }

      try {
         this.store = new Profiles(this.getDataFolder().toPath().resolve("characters"));
         this.applications = new Applications(this.store);
         Admin.migrateSecrets(this.store.root, "profile-*.yml");
         Admin.migrateSecrets(this.store.root.resolveSibling("applications"), "*.yml");
      } catch (Exception var5) {
         throw new IllegalStateException(var5);
      }

      this.getConfig().options().copyDefaults(true);
      this.saveConfig();
      this.reloadConfig();
      this.mapLink = new MapLink(this);
      this.guilds = new Guilds(this);
      this.admin = new Admin(this);
      this.reward = new Reward(this);

      try {
         this.homes = new Homes(this);
         this.frontier = new Frontier(this);
         this.land = new LandRules(this);
         this.waystones = new Waystones(this);
         this.atlas = new Atlas(this);
         this.travelMap = new TravelMap(this);
      } catch (Exception var4) {
         throw new IllegalStateException(var4);
      }

      for (Listener var1 : List.of(
         this, this.reward, this.homes, this.mapLink, this.guilds, this.frontier, this.atlas, this.waystones, this.travelMap, this.frontier.gifts
      )) {
         Bukkit.getPluginManager().registerEvents(var1, this);
      }

      Bukkit.getScheduler().runTaskTimer(this, this.admin::tick, 100L, 100L);

      for (Player var6 : Bukkit.getOnlinePlayers()) {
         this.enter(var6);
      }

      Bukkit.getScheduler().runTaskTimer(this, () -> {
         this.delayed.values().removeIf(var0 -> var0 <= now());

         for (Entry var1x : new ArrayList<>(this.unsaved.entrySet())) {
            if (this.persist((gate.Gate.Session)var1x.getValue())) {
               this.unsaved.remove(var1x.getKey());
               this.reserved.remove(var1x.getKey());
            }
         }

         int var6x = 0;

         for (Player var7 : Bukkit.getOnlinePlayers()) {
            UUID var4x = var7.getUniqueId();
            gate.Gate.Session var5x = this.live.get(var4x);
            if (var5x != null) {
               Bukkit.getScheduler().runTaskLater(this, () -> {
                  if (var7.isOnline() && !var7.isDead() && this.live.get(var4x) == var5x) {
                     CharacterState.capture(var7, var5x.data);
                     this.persist(var5x);
                  }
               }, 1L + var6x++ % 299);
            }
         }
      }, 300L, 300L);
      Backpacks.install(this);
   }

   boolean persist(gate.Gate.Session var1) {
      try {
         Profiles.write(this.store.file(var1.id), var1.data);
         return true;
      } catch (Exception var3) {
         this.getLogger().severe("캐릭터 저장 실패: " + var1.id + " (" + var3.getClass().getSimpleName() + ")");
         return false;
      }
   }

   Location spawn() {
      return ((World)Bukkit.getWorlds().getFirst()).getSpawnLocation().clone().add(0.5, 0.2, 0.5);
   }

   boolean waiting(Player var1) {
      return !this.live.containsKey(var1.getUniqueId());
   }

   @EventHandler(priority = EventPriority.LOWEST)
   public void join(PlayerJoinEvent var1) {
      this.enter(var1.getPlayer());
   }

   private void enter(Player var1) {
      this.birthChoices.remove(var1.getUniqueId());
      this.frontier.clear(var1);
      UUID var2 = var1.getUniqueId();
      this.gates.put(var2, UUID.randomUUID());
      this.mapLink.snapshot(var1);

      try {
         Path var4 = this.getDataFolder().toPath().resolve("before-install").resolve(var2 + ".yml");
         if (!Files.exists(var4)) {
            YamlConfiguration var3 = new YamlConfiguration();
            CharacterState.capture(var1, var3);
            Profiles.write(var4, var3);
         }

         var1.closeInventory();
         var1.leaveVehicle();
         var1.setGliding(false);
         var1.setFireTicks(0);
         var1.setFallDistance(0.0F);
         var1.clearActivePotionEffects();
         var1.getInventory().clear();
         var1.getEnderChest().clear();
         var1.setItemOnCursor(null);
         var1.setLevel(0);
         var1.setExp(0.0F);
         var1.setTotalExperience(0);
         var1.setAbsorptionAmount(0.0);
         var1.setFoodLevel(20);
         var1.setHealth(Math.min(20.0, var1.getAttribute(Attribute.MAX_HEALTH).getValue()));
         var1.setGameMode(GameMode.SPECTATOR);
         var1.setInvulnerable(true);
         var1.setGravity(false);
         var1.setVelocity(new Vector());
         Location var5 = this.spawn();
         var5.setY(Math.min((double)(var5.getWorld().getMaxHeight() - 3), var5.getY() + 35.0));
         this.internal.add(var2);

         try {
            if (!var1.teleport(var5)) {
               throw new IllegalStateException();
            }
         } finally {
            this.internal.remove(var2);
         }

         var1.displayName(msg(var1.getName()));
         var1.playerListName(null);

         for (Player var6 : Bukkit.getOnlinePlayers()) {
            if (var6 != var1) {
               var6.hidePlayer(this, var1);
               var1.hidePlayer(this, var6);
            }
         }

         Bukkit.getScheduler().runTask(this, () -> {
            if (var1.isOnline() && this.waiting(var1)) {
               if (this.admin.available(var1)) {
                  this.admin.first(var1);
               } else {
                  this.dialog(var1, "서버 전용 아이디와 비밀번호를 입력하세요.");
               }
            }
         });
      } catch (Exception var11) {
         var1.kick(msg("접속 대기 상태 준비에 실패했습니다. 관리자에게 문의하세요."));
      }
   }

   private ActionButton button(String var1, String var2) {
      return ActionButton.builder(msg(var1)).action(DialogAction.customClick(Key.key(var2), null)).build();
   }

   private boolean approvalRequired() {
      return this.getConfig().getBoolean("registration-requires-approval", true);
   }

   Form menuForm(Player var1, String var2, String var3) {
      UUID var4 = var1.getUniqueId();
      UUID var5 = this.gates.get(var4);
      Form var6 = new Form(
         var1,
         () -> Objects.equals(var5, this.gates.get(var4)) && this.waiting(var1) && !this.busy.contains(var4),
         var2,
         var2.equals("캐릭터 메뉴") ? LoginNotice.body(this, var3) : var3
      );
      this.forms.put(var4, var6);
      return var6;
   }

   void dialog(Player var1, String var2) {
      this.loginIds.remove(var1.getUniqueId());
      Form var3 = this.menuForm(var1, "캐릭터 메뉴", var2.equals("서버 전용 아이디와 비밀번호를 입력하세요.") ? "이용할 메뉴를 선택하세요." : var2);
      var3.actions.put("로그인", () -> this.form(var1, false, "아이디와 비밀번호를 입력하세요."));
      var3.actions.put("새 캐릭터 만들기", () -> this.chooseContinent(var1));
      var3.actions.put("계정 도움말", () -> this.help(var1));
      if (this.admin.available(var1)) {
         var3.actions.put("기존 아이템 이전", () -> this.admin.first(var1));
      }

      var3.show();
   }

   void chooseContinent(Player var1) {
      Form var2 = this.menuForm(var1, "시작 대륙 선택", "친구와 같은 대륙을 선택하면 같은 출생지에서 시작합니다.");
      ConfigurationSection var3 = this.getConfig().getConfigurationSection("continents");
      if (var3 != null) {
         for (String var4 : var3.getKeys(false)) {
            String var6 = var3.getString(var4 + ".name", var4);
            String var7 = var3.getString(var4 + ".town", "출생지");
            var2.actions.put(var6 + " · " + var7, () -> {
               this.birthChoices.put(var1.getUniqueId(), var4);
               this.form(var1, true, var6 + " · " + var7);
            });
         }
      }

      var2.actions.put("뒤로", () -> this.dialog(var1, "이용할 메뉴를 선택하세요."));
      var2.show();
   }

   void help(Player var1) {
      Form var2 = this.menuForm(var1, "계정 도움말", "필요한 기능을 선택하세요.");
      var2.actions.put("비밀번호 복구", () -> this.admin.recover(var1));
      var2.actions.put("기존 비밀번호를 숫자로 변경", () -> this.convert(var1, ""));
      var2.actions.put("뒤로", () -> this.dialog(var1, "이용할 메뉴를 선택하세요."));
      var2.show();
   }

   void form(Player var1, boolean var2, String var3) {
      UUID var4 = var1.getUniqueId();
      UUID var5 = this.gates.get(var4);
      if (var2 && !this.birthChoices.containsKey(var4)) {
         this.chooseContinent(var1);
      } else {
         Form var6 = new Form(
            var1,
            () -> Objects.equals(this.gates.get(var4), var5) && this.waiting(var1) && !this.busy.contains(var4),
            var2 ? "새 캐릭터 만들기" : "캐릭터 로그인",
            (var2 ? var3 : LoginNotice.body(this, var3)) + (this.admin.imports.contains(var4) ? "\n기존 아이템 이전 선택됨" : "")
         );
         this.forms.put(var4, var6);
         var6.fields.put("character", var2 ? "아이디 (영문 2~24자)" : "아이디");
         if (var2) {
            var6.fields.put("owner", "공개 캐릭터 이름 (한글·영문·숫자)");
         }

         if (!var2) {
            var6.values.put("character", this.loginIds.getOrDefault(var4, ""));
         }

         var6.keyboardLogin = !var2 && var1.getListeningPluginChannels().contains("charactergate:keyboard");
         if (var6.keyboardLogin) {
            var6.fields.put("secret", "비밀번호");
         } else {
            var6.secrets.put("secret", "비밀번호 입력");
         }

         var6.actions.put(var2 ? (this.approvalRequired() ? "가입 신청" : "캐릭터 생성") : "로그인", () -> {
            if (!var2) {
               this.loginIds.put(var4, var6.get("character"));
            }

            if (this.forms.remove(var4, var6)) {
               this.submit(var1, var2, var6.get("character"), var6.get("secret"), var6.get("owner"), null);
            }
         });
         var6.actions.put(var2 ? "로그인으로 돌아가기" : "뒤로", () -> this.dialog(var1, "이용할 메뉴를 선택하세요."));
         var6.show();
      }
   }

   void convert(Player var1, String var2) {
      UUID var3 = var1.getUniqueId();
      UUID var4 = this.gates.get(var3);
      Form var5 = new Form(
         var1,
         () -> Objects.equals(var4, this.gates.get(var3)) && this.waiting(var1) && !this.busy.contains(var3),
         "기존 비밀번호 전환",
         "새 숫자 비밀번호를 선택한 뒤 기존 비밀번호로 확인합니다."
      );
      var5.fields.put("character", "캐릭터 아이디");
      var5.values.put("character", var2);
      var5.secrets.put("pin", "새 숫자 비밀번호");
      var5.secrets.put("repeat", "새 숫자 비밀번호 확인");
      var5.actions.put("기존 비밀번호 확인", () -> {
         String var3x = var5.get("pin");
         if (Form.validPin(var3x) && var3x.equals(var5.get("repeat"))) {
            UI.ask(var1, "기존 비밀번호 확인", "기존 문자 비밀번호를 입력하세요. 이 칸의 글자는 화면에 보입니다.", List.of(UI.field("old", "기존 비밀번호", 64)), var4x -> {
               if (var5.valid.getAsBoolean()) {
                  this.submit(var1, false, var5.get("character"), var4x.getText("old"), "", var3x);
               }
            });
         } else {
            var1.sendMessage("새 숫자 비밀번호를 두 번 같게 입력하세요.");
            var5.show();
         }
      });
      var5.actions.put("뒤로", () -> this.dialog(var1, "숫자 비밀번호를 입력하세요."));
      var5.show();
   }

   private void submit(Player var1, boolean var2, String var3, String var4, String var5, String var6) {
      UUID var7 = var1.getUniqueId();
      UUID var8 = this.gates.get(var7);
      if (var8 != null && !this.busy.contains(var7) && this.waiting(var1)) {
         String var9 = Profiles.normalize(var3);
         if (!var9.isEmpty()
            && (
               var6 == null
                  ? Form.validPin(var4)
                  : !var2 && Form.validPin(var6) && var4 != null && !Form.validPin(var4) && var4.length() >= 8 && var4.length() <= 64
            )) {
            String var10 = var5.strip();
            if (var2 && !var3.matches("[A-Za-z]{2,24}")) {
               this.form(var1, true, "아이디는 영문 2~24자로 입력하세요.");
            } else if (var2 && !var5.matches("[가-힣A-Za-z0-9]{1,32}")) {
               this.form(var1, var2, "이름은 한글·영문·숫자 1~32자로 입력하세요.");
            } else {
               String var11 = "seat:" + var7;
               String var12 = "id:" + var9;
               if (this.delayed.getOrDefault(var11, 0L) <= now() && this.delayed.getOrDefault(var12, 0L) <= now()) {
                  this.delayed.put(var11, now() + 1500L);
                  this.delayed.put(var12, now() + 1500L);
                  this.busy.add(var7);
                  char[] var13 = var4.toCharArray();

                  try {
                     this.workers.execute(() -> this.verifyLogin(var9, var2, var13, var10, var8, var7, var1, var11, var12, var6));
                  } catch (RejectedExecutionException var14) {
                     Arrays.fill(var13, '\u0000');
                     this.busy.remove(var7);
                     this.form(var1, var2, "로그인이 몰리고 있습니다. 잠시 후 다시 시도하세요.");
                  }
               } else {
                  this.form(var1, var2, "잠시 후 다시 시도하세요.");
               }
            }
         } else {
            this.form(var1, var2, "아이디는 한글·영문·숫자·밑줄, 비밀번호는 숫자 4~8자리입니다.");
         }
      }
   }

   private void activate(Player var1, String var2, YamlConfiguration var3, boolean var4) throws Exception {
      this.loginIds.remove(var1.getUniqueId());
      UUID var5 = var1.getUniqueId();
      gate.Gate.Session var6 = new gate.Gate.Session(var2, var3);
      boolean var7 = !var4 && Profiles.earns(var3.getLong("last-logout"), now(), this.getConfig().getLong("rest-reward-minutes", 120L));
      this.internal.add(var5);

      try {
         CharacterState.apply(var1, var3, this.spawn());
         if (var3.contains("birth-continent") && !var3.getBoolean("start-arrived")) {
            Location var8 = Continents.spawn(this, var3.getString("birth-continent"));
            if (!var1.teleport(var8)) {
               throw new IOException("대륙 출생지 이동 실패");
            }

            var3.set("start-arrived", true);
            this.frontier.firstArrival.put(var5, System.currentTimeMillis() + 60000L);
         }

         int var12 = var3.getInt("start-region");
         if (var12 > 0 && !var3.getBoolean("start-arrived")) {
            if (!var1.teleport(this.frontier.start(var12))) {
               throw new IOException("시작 지역 이동 실패");
            }

            this.frontier.used(var12);
            this.frontier.firstArrival.put(var5, System.currentTimeMillis() + 60000L);
            var1.sendMessage("첫 도착 후 1분 동안 유적 수호자로부터 보호됩니다.");
            var3.set("start-arrived", true);
         }
      } finally {
         this.internal.remove(var5);
      }

      if (!var3.contains("map.key")) {
         var3.set("map.key", UUID.randomUUID().toString());
      }

      this.reward.prepare(var3, var7);
      var3.set("last-logout", 0);
      CharacterState.capture(var1, var3);
      if (!this.persist(var6)) {
         throw new IOException();
      } else {
         this.reserved.add(var2);
         this.live.put(var5, var6);
         this.gates.remove(var5);
         var1.discoverRecipe(this.homes.key);
         var1.displayName(msg(var2));
         var1.playerListName(msg(var3.getString("map.display-name", var2)));
         this.mapLink.snapshot(var1);
         this.waystones.sync(var6);
         this.atlas.send(var1);

         for (Player var13 : Bukkit.getOnlinePlayers()) {
            if (var13 != var1 && !this.waiting(var13)) {
               var1.showPlayer(this, var13);
               var13.showPlayer(this, var1);
            }
         }

         var1.sendMessage(msg(var2 + " 캐릭터로 접속했습니다. /설명서 · /공지 · /제작목록"));
         List var14 = this.getConfig().getStringList("notices");
         if (!var14.isEmpty()) {
            var1.sendMessage("§6[공지] §f" + (String)var14.getLast());
         }

         this.admin.imports.remove(var5);
         this.admin.start.put(var5, now());
         var1.resetIdleDuration();
         this.reward.deliver(var1, var6);
         this.frontier.gifts.deliver(var1, var6);
         this.land.deliver(var1, var6);
      }
   }

   private boolean finish(Player var1, boolean var2) {
      UUID var3 = var1.getUniqueId();
      gate.Gate.Session var4 = this.live.get(var3);
      if (var4 == null) {
         return true;
      } else {
         var1.closeInventory();
         if (var1.isDead()) {
            var1.spigot().respawn();
         }

         CharacterState.capture(var1, var4.data);
         var4.data.set("last-logout", now());
         if (!this.persist(var4)) {
            if (!var2) {
               var4.data.set("last-logout", 0);
               var1.sendMessage(msg("저장 실패로 전환을 중단했습니다."));
               return false;
            }

            this.unsaved.put(var4.id, var4);
         } else {
            this.reserved.remove(var4.id);
            this.admin.backup(var4);
         }

         this.reward.off(var3);
         this.admin.start.remove(var3);
         this.live.remove(var3);
         return true;
      }
   }

   @EventHandler(priority = EventPriority.LOWEST)
   public void quit(PlayerQuitEvent var1) {
      Player var2 = var1.getPlayer();
      UUID var3 = var2.getUniqueId();
      this.loginIds.remove(var3);
      this.birthChoices.remove(var3);
      Form.current.remove(var3);
      this.forms.remove(var3);
      this.finish(var2, true);
      this.admin.imports.remove(var3);
      this.gates.remove(var3);
      this.busy.remove(var3);
   }

   public void onDisable() {
      this.workers.shutdownNow();

      for (Player var1 : new ArrayList<>(Bukkit.getOnlinePlayers())) {
         this.finish(var1, true);
         var1.kick(msg("캐릭터 서버가 종료됩니다."));
      }

      for (gate.Gate.Session var3 : this.unsaved.values()) {
         this.persist(var3);
      }
   }

   public boolean originalCommand(CommandSender var1, Command var2, String var3, String[] var4) {
      if (var2.getName().equals("lootvalue")) {
         LootValue.run(this, var1, var4);
         return true;
      } else if (var2.getName().equals("loginnotice")) {
         LoginNotice.command(this, var1, var4);
         return true;
      } else if (var2.getName().equals("guide") || var2.getName().equals("notice")) {
         this.atlas.info(var1, var2.getName(), var4);
         return true;
      } else if (var2.getName().equals("restgift")) {
         try {
            this.admin.gift(var1, var4);
         } catch (Exception var11) {
            var1.sendMessage("선물을 저장하지 못했습니다.");
         }

         return true;
      } else if (var2.getName().equals("craftlist")) {
         if (var1 instanceof Player var16) {
            int var17 = 0;

            ItemStack[] var23;
            for (ItemStack var19 : var23 = var16.getInventory().getStorageContents()) {
               if (var19 != null && Tag.BEDS.isTagged(var19.getType())) {
                  var17 += var19.getAmount();
               }
            }

            var16.sendMessage("귀환석 · 작업대 9칸에 침대 1개씩 (색상 자유) · 보유 " + var17 + "/9 · " + (var17 >= 9 ? "제작 가능" : "침대 " + (9 - var17) + "개 부족"));
         } else {
            var1.sendMessage("귀환석 · 침대 9개");
         }

         return true;
      } else if (var2.getName().equals("cgadmin")) {
         if (var1 instanceof ConsoleCommandSender || var1 instanceof Player var15 && var15.isOp()) {
            try {
               this.admin.command(var1, var4);
            } catch (Exception var12) {
               var1.sendMessage("아이디·백업번호 또는 저장 파일을 확인하세요.");
            }
         }

         return true;
      } else if (var2.getName().equals("cgjoin")) {
         if (var1 instanceof ConsoleCommandSender || var1 instanceof Player && ((Player)var1).isOp()) {
            try {
               this.applications.review(var1, var4);
            } catch (Exception var13) {
               var1.sendMessage(msg("가입 신청 처리 실패. 저장 폴더를 확인하세요."));
            }

            return true;
         } else {
            var1.sendMessage(msg("OP 전용 명령입니다."));
            return true;
         }
      } else if (var2.getName().equals("cgconfig")) {
         if (var4.length == 1 && var4[0].equalsIgnoreCase("reload")) {
            this.reloadConfig();
            var1.sendMessage(msg("휴식 보상 기준: " + this.getConfig().getLong("rest-reward-minutes", 120L) + "분"));
         } else {
            var1.sendMessage(msg("/cgconfig reload"));
         }

         return true;
      } else if (!(var1 instanceof Player var5)) {
         return true;
      } else if (this.waiting(var5)) {
         this.dialog(var5, "서버 전용 아이디와 비밀번호를 입력하세요.");
         return true;
      } else {
         gate.Gate.Session var6 = this.live.get(var5.getUniqueId());
         if (var2.getName().equals("territory")) {
            try {
               this.land.command(var5, var6, var4);
            } catch (Exception var14) {
               this.getLogger().warning("소유권 확인 실패 · " + var14.getMessage());
               var5.sendMessage("소유권을 확인하지 못했습니다.");
            }

            return true;
         } else if (var2.getName().equals("guild")) {
            this.guilds.command(var5, var6, var4);
            return true;
         } else if (var4.length <= 0) {
            if (!var5.isDead()) {
               long var18 = this.getConfig().getLong("rest-reward-minutes", 120L);
               UI.ask(
                  var5,
                  "캐릭터 전환",
                  var6.id + " 캐릭터를 저장하고 자리를 비웁니다." + (var18 > 0L ? "\n다음 보상 가능 시각 · " + Reward.time(now() + 60000L * var18) : ""),
                  List.of(),
                  var3x -> {
                     if (this.live.get(var5.getUniqueId()) == var6) {
                        this.logout(var5);
                     }
                  }
               );
            }

            return true;
         } else {
            String var7;
            switch ((var7 = var4[0]).hashCode()) {
               case 1429549:
                  if (var7.equals("기록")) {
                     List<String> var21 = var6.data.getStringList("reward.history");
                     if (var21.isEmpty()) {
                        var5.sendMessage("수령 기록 없음");
                     }

                     var21.stream().skip(Math.max(0, var21.size() - 15)).forEach(var5::sendMessage);
                     int var10 = var6.data.getStringList("reward.queue").size();
                     if (var10 > 0) {
                        var5.sendMessage("지급 대기 쿠폰 · " + var10 + "장");
                     }

                     if (var6.data.contains("reward.active")) {
                        var5.sendMessage("중단된 추첨 · /캐릭터 보상");
                     }

                     return true;
                  }
                  break;
               case 1548877:
                  if (var7.equals("보상")) {
                     boolean var20 = this.frontier.db.contains("gifts." + var6.id());
                     this.frontier.gifts.deliver(var5, var6);
                     this.land.deliver(var5, var6);
                     if (var6.data.contains("reward.active")) {
                        this.reward.spin(var5, var6);
                        return true;
                     } else {
                        if (!var6.data.getStringList("reward.queue").isEmpty()
                           || var6.data.getInt("pending-books") > 0
                           || var6.data.getInt("reward.torches") > 0) {
                           this.reward.deliver(var5, var6);
                        } else if (!var20) {
                           var5.sendMessage("대기 중인 보상이 없습니다. 보유한 추첨 쿠폰은 우클릭으로 사용하세요.");
                           return true;
                        }

                        return true;
                     }
                  }
                  break;
               case 1630352:
                  if (var7.equals("이름")) {
                     if (var4.length != 2 || !var4[1].matches("[가-힣]{1,32}")) {
                        var5.sendMessage("/캐릭터 이름 <공개할 한글 이름>");
                        return true;
                     }

                     String var8 = var6.data.getString("map.display-name");
                     var6.data.set("map.display-name", var4[1]);
                     if (this.persist(var6)) {
                        this.atlas.send(var5);
                        var5.playerListName(msg(var4[1]));
                        var5.sendMessage("지도 표시 이름 · " + var4[1]);
                     } else {
                        var6.data.set("map.display-name", var8);
                     }

                     return true;
                  }
                  break;
               case 1498862060:
                  if (var7.equals("비밀번호")) {
                     this.admin.change(var5, var6);
                     return true;
                  }
            }

            var5.sendMessage("/캐릭터 · /캐릭터 비밀번호 · /캐릭터 보상 · /캐릭터 기록");
            return true;
         }
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void move(PlayerMoveEvent var1) {
      if (this.waiting(var1.getPlayer()) && var1.hasChangedPosition()) {
         var1.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void tp(PlayerTeleportEvent var1) {
      if (this.waiting(var1.getPlayer()) && !this.internal.contains(var1.getPlayer().getUniqueId())) {
         var1.setCancelled(true);
      }
   }

   @EventHandler
   public void damage(EntityDamageEvent var1) {
      Entity var2 = var1.getEntity();
      if (var2 instanceof Player && this.waiting((Player)var2)) {
         var1.setCancelled(true);
      }
   }

   @EventHandler
   public void hit(EntityDamageByEntityEvent var1) {
      Entity var2 = var1.getDamager();
      if (var2 instanceof Player && this.waiting((Player)var2)) {
         var1.setCancelled(true);
      }
   }

   @EventHandler
   public void act(PlayerInteractEvent var1) {
      if (this.waiting(var1.getPlayer())) {
         var1.setCancelled(true);
      }
   }

   @EventHandler
   public void entity(PlayerInteractEntityEvent var1) {
      if (this.waiting(var1.getPlayer())) {
         var1.setCancelled(true);
      }
   }

   @EventHandler
   public void chat(AsyncChatEvent var1) {
      if (this.waiting(var1.getPlayer())) {
         var1.setCancelled(true);
      }
   }

   @EventHandler
   public void hunger(FoodLevelChangeEvent var1) {
      HumanEntity var2 = var1.getEntity();
      if (var2 instanceof Player && this.waiting((Player)var2)) {
         var1.setCancelled(true);
      }
   }

   private boolean lockedSlot(Player p,int slot){
      Session session=live.get(p.getUniqueId());
      return session!=null&&slot>=0&&slot<36&&(session.data().getLong("inventory-locks")&(1L<<slot))!=0;
   }

   // Paper does not expose the source slot on PlayerDropItemEvent. Only the
   // selected-slot overload drops from the hotbar. Cursor and container drops
   // must not inherit the lock on an unrelated held item.
   private static final StackWalker DROP_STACK=StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE);
   @EventHandler
   public void drop(PlayerDropItemEvent var1) {
      Player p=var1.getPlayer();
      if (this.waiting(p)||lockedSlot(p,p.getInventory().getHeldItemSlot())&&DROP_STACK.walk(frames->
         frames.anyMatch(f->f.getClassName().equals("net.minecraft.server.level.ServerPlayer")
            &&f.getMethodName().equals("drop")&&f.getDescriptor().equals("(Z)Z")))) {
         var1.setCancelled(true);
      }
   }

   @EventHandler
   public void pickup(EntityPickupItemEvent var1) {
      LivingEntity var2 = var1.getEntity();
      if (var2 instanceof Player && this.waiting((Player)var2)) {
         var1.setCancelled(true);
      }
   }

   @EventHandler
   public void open(InventoryOpenEvent var1) {
      HumanEntity var2 = var1.getPlayer();
      if (var2 instanceof Player && this.waiting((Player)var2)) {
         var1.setCancelled(true);
      }
   }

   @EventHandler
   public void inv(InventoryClickEvent var1) {
      HumanEntity var2 = var1.getWhoClicked();
      if(var2 instanceof Player p&&var1.getClickedInventory()==p.getInventory()&&lockedSlot(p,var1.getSlot())){
         switch(var1.getAction()){
            case DROP_ONE_SLOT,DROP_ALL_SLOT -> var1.setCancelled(true);
            default -> {}
         }
      }
      if (var2 instanceof Player && this.waiting((Player)var2)) {
         var1.setCancelled(true);
      }
   }

   @EventHandler
   public void drag(InventoryDragEvent var1) {
      HumanEntity var2 = var1.getWhoClicked();
      if (var2 instanceof Player && this.waiting((Player)var2)) {
         var1.setCancelled(true);
      }
   }

   @EventHandler
   public void swap(PlayerSwapHandItemsEvent var1) {
      if (this.waiting(var1.getPlayer())) {
         var1.setCancelled(true);
      }
   }

   @EventHandler
   public void block(BlockBreakEvent var1) {
      if (this.waiting(var1.getPlayer())) {
         var1.setCancelled(true);
      }
   }

   @EventHandler
   public void place(BlockPlaceEvent var1) {
      if (this.waiting(var1.getPlayer())) {
         var1.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.LOWEST)
   public void command(PlayerCommandPreprocessEvent var1) {
      if (this.waiting(var1.getPlayer())) {
         var1.setCancelled(true);
         if (!this.busy.contains(var1.getPlayer().getUniqueId())) {
            this.dialog(var1.getPlayer(), "먼저 캐릭터에 로그인하세요.");
         }
      }
   }

   private void verifyLogin(String var1, boolean var2, char[] var3, String var4, UUID var5, UUID var6, Player var7, String var8, String var9, String var10) {
      try {
         Path var12 = this.store.file(var1);
         boolean var13 = Files.exists(var12);
         boolean var14 = Files.exists(this.applications.pending(var1));
         YamlConfiguration var15 = var13 ? Profiles.read(var12) : (var14 && !var2 ? Profiles.read(this.applications.pending(var1)) : new YamlConfiguration());
         String var16 = new String(var3);
         boolean var11 = var2
            ? !var13 && !var14
            : (var13 || var14)
               && (
                  var15.contains("password")
                     ? var16.equals(var15.getString("password"))
                     : var15.contains("hash")
                        && MessageDigest.isEqual(
                           Profiles.hash(var3, Base64.getDecoder().decode(var15.getString("salt"))), Base64.getDecoder().decode(var15.getString("hash"))
                        )
               );
         if (var2 && var11) {
            var15.set("owner-name", var4);
            var15.set("map.display-name", var4);
            var15.set("id", var1);
            Admin.setPassword(var15, var16);
         }

         Bukkit.getScheduler()
            .runTask(
               this,
               () -> {
                  if (var5.equals(this.gates.get(var6)) && var7.isOnline()) {
                     this.busy.remove(var6);
                     if (!var11) {
                        this.delayed.put(var8, now() + 3500L);
                        this.delayed.put(var9, now() + 3500L);
                        this.form(var7, var2, var2 ? "사용할 수 없는 아이디입니다." : "아이디 또는 비밀번호를 확인하세요.");
                     } else if (this.reserved.contains(var1)) {
                        this.dialog(var7, "이미 사용 중인 캐릭터입니다.");
                     } else {
                        try {
                           if (var2 && this.applications.taken(var1)) {
                              this.dialog(var7, "이미 등록된 아이디입니다.");
                              return;
                           }

                           if (var2) {
                              String var14x = this.birthChoices.get(var6);
                              if (var14x == null || !this.getConfig().isConfigurationSection("continents." + var14x)) {
                                 this.chooseContinent(var7);
                                 return;
                              }

                              var15.set("birth-continent", var14x);
                           }

                           if (var2 && this.admin.imports.contains(var6)) {
                              var15.set("import-seat", var6.toString());
                           }

                           if (var2 && this.approvalRequired()) {
                              this.admin.imports.remove(var6);
                              Profiles.write(this.applications.pending(var1), var15);

                              for (Player var18 : Bukkit.getOnlinePlayers()) {
                                 if (var18.isOp() && !this.waiting(var18)) {
                                    var18.sendMessage(msg("가입 신청이 도착했습니다. /cgjoin 목록"));
                                 }
                              }

                              this.dialog(var7, "가입 신청을 접수했습니다. OP 승인 후 로그인하세요.");
                              return;
                           }

                           if (!var2 && !Files.exists(var12)) {
                              this.dialog(var7, Files.exists(this.applications.pending(var1)) ? "OP 승인을 기다리는 중입니다." : "등록된 캐릭터가 없습니다.");
                              return;
                           }

                           YamlConfiguration var13x = var2 ? var15 : Profiles.read(var12);
                           if (!Objects.equals(var13x.getString("hash"), var15.getString("hash"))
                              || !Objects.equals(var13x.getString("password"), var15.getString("password"))) {
                              this.dialog(var7, "다시 로그인하세요.");
                              return;
                           }

                           var13x.set("id", var1);
                           if (var10 != null) {
                              Admin.setPassword(var13x, var10);
                           } else if (var13x.contains("password")) {
                              Admin.setPassword(var13x, var16);
                           }

                           if (!var13x.contains("import-seat") && this.admin.imports.contains(var6)) {
                              var13x.set("import-seat", var6.toString());
                           }

                           if (var13x.contains("import-seat")) {
                              if (var2) {
                                 Profiles.write(var12, var13x);
                              }

                              this.admin.migrate(var1, var13x);
                           }

                           this.activate(var7, var1, var13x, var2);
                        } catch (IllegalStateException var16x) {
                           if (!"공간 부족".equals(var16x.getMessage()) && !"이전 완료된 자리".equals(var16x.getMessage())) {
                              this.getLogger().warning("캐릭터 열기 실패: " + var1);
                              this.enter(var7);
                           } else {
                              this.admin.imports.remove(var6);
                              this.dialog(
                                 var7,
                                 "공간 부족".equals(var16x.getMessage()) ? "이전을 보류했습니다. 로그인해 인벤토리와 엔더 상자를 비운 뒤 다시 시도하세요." : "이 자리의 아이템은 이미 이전됐습니다. 다시 로그인하세요."
                              );
                           }
                        } catch (Exception var17) {
                           this.getLogger().warning("캐릭터 열기 실패: " + var1 + " (" + var17.getClass().getSimpleName() + ")");
                           this.enter(var7);
                        }
                     }
                  }
               }
            );
      } catch (Exception var20) {
         if (this.isEnabled()) {
            Bukkit.getScheduler().runTask(this, () -> {
               if (var5.equals(this.gates.get(var6))) {
                  this.busy.remove(var6);
                  this.dialog(var7, "데이터를 읽지 못했습니다. 관리자에게 문의하세요.");
               }
            });
         }
      } finally {
         Arrays.fill(var3, '\u0000');
      }
   }

   public boolean onCommand(CommandSender var1, Command var2, String var3, String[] var4) {
      return WaypointAccess.command(this, var1, var2, var3, var4);
   }

   record Session(String id, YamlConfiguration data) {
   }
}
