package dev.bobbyboss;

import dev.bobbyboss.armor.LegendaryArmor;
import dev.bobbyboss.armor.ProtectionListener;
import dev.bobbyboss.armor.Rewards;
import dev.bobbyboss.boss.BossManager;
import dev.bobbyboss.commands.BobbyCommand;
import dev.bobbyboss.config.ConfigLoader;
import dev.bobbyboss.core.config.Settings;
import dev.bobbyboss.core.progress.EncounterStatus;
import dev.bobbyboss.listeners.BossListener;
import dev.bobbyboss.listeners.ProgressListener;
import dev.bobbyboss.persistence.Store;
import dev.bobbyboss.ui.Hud;
import dev.bobbyboss.ui.Menu;
import dev.bobbyboss.armor.RewardDrops;
import dev.bobbyboss.commands.AdminActions;
import dev.bobbyboss.ui.AdminMenu;
import dev.bobbyboss.util.Lang;
import dev.bobbyboss.util.Tags;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class BobbyPlugin extends JavaPlugin {
    private Settings settings;
    private Tags tags;
    private Lang lang;
    private Store store;
    private Hud hud;
    private Menu menu;
    private AdminMenu adminMenu;
    private AdminActions adminActions;
    private RewardDrops drops;
    private LegendaryArmor armor;
    private ProtectionListener protection;
    private Rewards rewards;
    private BossManager bosses;
    private ProgressListener progress;
    private long tick;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        ConfigLoader.migrate(this);
        settings = ConfigLoader.load(this);
        tags = new Tags(this);
        lang = new Lang(this);
        store = new Store(this);
        try {
            store.load();
        } catch (Exception e) {
            // never continue with an empty counter: that would overwrite earned progress
            getLogger().severe("Cannot read state.yml, disabling to protect progress: " + e);
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        // a counter left stopped by an older version starts again
        if (settings.repeatable && store.state().status == EncounterStatus.DEFEATED) {
            store.state().reset();
            store.saveNow();
        }
        armor = new LegendaryArmor(this);
        rewards = new Rewards(this);
        hud = new Hud(this);
        menu = new Menu(this);
        adminMenu = new AdminMenu(this);
        adminActions = new AdminActions(this);
        drops = new RewardDrops(this);
        bosses = new BossManager(this);
        protection = new ProtectionListener(this);

        var pm = getServer().getPluginManager();
        progress = new ProgressListener(this);
        pm.registerEvents(progress, this);
        pm.registerEvents(new BossListener(this), this);
        pm.registerEvents(protection, this);
        pm.registerEvents(menu, this);
        pm.registerEvents(adminMenu, this);
        dev.bobbyboss.ui.Menu.animate(this);
        pm.registerEvents(drops, this);
        pm.registerEvents(hud, this);
        pm.registerEvents(rewards, this);

        PluginCommand command = getCommand("bobby");
        BobbyCommand handler = new BobbyCommand(this);
        command.setExecutor(handler);
        command.setTabCompleter(handler);
        pm.registerEvents(handler, this);

        bosses.sweep();
        protection.scanLoaded();
        getServer().getScheduler().runTaskTimer(this, this::tick, 1, 1);
    }

    private void tick() {
        tick++;
        bosses.tick();
        protection.tick(tick);
        drops.tick();
        if (tick % 20 == 0) hud.refresh();
        if (tick % 100 == 0) rewards.deliverAll();
    }

    @Override
    public void onDisable() {
        if (bosses != null) bosses.shutdown();
        if (menu != null) menu.closeAll();
        if (adminMenu != null) adminMenu.closeAll();
        if (drops != null) drops.shutdown();
        if (hud != null) hud.shutdown();
        if (protection != null) protection.shutdown();
        if (store != null && store.loaded()) store.saveNow();
        if (lang != null) lang.shutdown();
    }

    public void reload() {
        reloadConfig();
        settings = ConfigLoader.load(this);
        lang.reload();
        hud.refresh();
    }

    public Settings settings() {
        return settings;
    }

    public Tags tags() {
        return tags;
    }

    public Lang lang() {
        return lang;
    }

    public Store store() {
        return store;
    }

    public Hud hud() {
        return hud;
    }

    public Menu menu() {
        return menu;
    }

    public AdminMenu adminMenu() {
        return adminMenu;
    }

    public AdminActions adminActions() {
        return adminActions;
    }

    public RewardDrops drops() {
        return drops;
    }

    public LegendaryArmor armor() {
        return armor;
    }

    public Rewards rewards() {
        return rewards;
    }

    public ProgressListener progress() {
        return progress;
    }

    public BossManager bosses() {
        return bosses;
    }
}
