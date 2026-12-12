package dev.NoCoPa.cAuctionHouse;

import dev.NoCoPa.cAuctionHouse.command.AdminCommand;
import dev.NoCoPa.cAuctionHouse.command.AhCommand;
import dev.NoCoPa.cAuctionHouse.dialog.Prompts;
import dev.NoCoPa.cAuctionHouse.gui.ListingDisplay;
import dev.NoCoPa.cAuctionHouse.gui.MenuItems;
import dev.NoCoPa.cAuctionHouse.gui.MenuListener;
import dev.NoCoPa.cAuctionHouse.gui.Sessions;
import dev.NoCoPa.cAuctionHouse.hook.Papi;
import dev.NoCoPa.cAuctionHouse.sprite.Base64Sprites;
import dev.NoCoPa.cAuctionHouse.sprite.SpriteRegistry;
import dev.NoCoPa.cAuctionHouse.listener.JoinListener;
import dev.NoCoPa.cAuctionHouse.log.ActionLog;
import dev.NoCoPa.cAuctionHouse.service.AuctionService;
import dev.NoCoPa.cAuctionHouse.service.EconomyHook;
import dev.NoCoPa.cAuctionHouse.storage.DataStore;
import dev.NoCoPa.cAuctionHouse.text.Formats;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

public final class CAuctionHouse extends JavaPlugin {

    private Configs configs;
    private Settings settings;
    private Formats formats;
    private Messages messages;
    private MenuItems menuItems;
    private ListingDisplay display;
    private EconomyHook economy;
    private DataStore store;
    private AuctionService service;
    private ActionLog actionLog;
    private Prompts prompts;
    private Sessions sessions;
    private SpriteRegistry sprites;
    private Base64Sprites base64;
    private BukkitTask expireTask;
    private BukkitTask saveTask;

    @Override
    public void onEnable() {
        configs = new Configs(this);
        settings = new Settings();
        formats = new Formats(settings);
        messages = new Messages(this);
        configs.load();
        settings.load(configs.main());
        sprites = new SpriteRegistry(this);
        sprites.load(settings);
        base64 = new Base64Sprites(this);
        base64.load();

        economy = new EconomyHook(this);
        store = new DataStore(this);
        store.load();
        actionLog = new ActionLog(this);
        menuItems = new MenuItems(this);
        display = new ListingDisplay(this);
        service = new AuctionService(this);
        prompts = new Prompts(this);
        sessions = new Sessions();

        Bukkit.getPluginManager().registerEvents(new MenuListener(), this);
        Bukkit.getPluginManager().registerEvents(new JoinListener(this), this);

        AhCommand ah = new AhCommand(this);
        PluginCommand ahCommand = getCommand("ah");
        if (ahCommand != null) {
            ahCommand.setExecutor(ah);
            ahCommand.setTabCompleter(ah);
        }
        AdminCommand admin = new AdminCommand(this);
        PluginCommand adminCommand = getCommand("cauctionhouse");
        if (adminCommand != null) {
            adminCommand.setExecutor(admin);
            adminCommand.setTabCompleter(admin);
        }

        scheduleTasks();
        Papi.init(this);
        Bukkit.getScheduler().runTask(this, () -> {
            if (!economy.available()) {
                getLogger().warning("No economy provider is registered with Vault. Purchases are disabled until one is available.");
            }
        });
    }

    @Override
    public void onDisable() {
        if (expireTask != null) {
            expireTask.cancel();
        }
        if (saveTask != null) {
            saveTask.cancel();
        }
        Papi.shutdown();
        if (store != null) {
            store.flush(true);
        }
        if (actionLog != null) {
            actionLog.close();
        }
    }

    public void reloadAll() {
        configs.load();
        settings.load(configs.main());
        sprites.load(settings);
        base64.load();
        scheduleTasks();
    }

    private void scheduleTasks() {
        if (expireTask != null) {
            expireTask.cancel();
        }
        if (saveTask != null) {
            saveTask.cancel();
        }
        long expireTicks = settings.expireCheckSeconds * 20L;
        long saveTicks = settings.autosaveSeconds * 20L;
        expireTask = Bukkit.getScheduler().runTaskTimer(this, () -> service.expireDue(), expireTicks, expireTicks);
        saveTask = Bukkit.getScheduler().runTaskTimer(this, () -> store.flush(false), saveTicks, saveTicks);
    }

    public SpriteRegistry sprites() {
        return sprites;
    }

    public Base64Sprites base64() {
        return base64;
    }

    public Configs configs() {
        return configs;
    }

    public Settings settings() {
        return settings;
    }

    public Formats formats() {
        return formats;
    }

    public Messages messages() {
        return messages;
    }

    public MenuItems menuItems() {
        return menuItems;
    }

    public ListingDisplay display() {
        return display;
    }

    public EconomyHook economy() {
        return economy;
    }

    public DataStore store() {
        return store;
    }

    public AuctionService service() {
        return service;
    }

    public ActionLog actionLog() {
        return actionLog;
    }

    public Prompts prompts() {
        return prompts;
    }

    public Sessions sessions() {
        return sessions;
    }
}
