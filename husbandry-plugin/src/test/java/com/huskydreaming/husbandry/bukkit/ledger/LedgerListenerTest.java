package com.huskydreaming.husbandry.bukkit.ledger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.huskydreaming.husbandry.api.model.crop.CropStrain;
import com.huskydreaming.husbandry.api.model.genetics.GenePair;
import com.huskydreaming.husbandry.api.model.genetics.Genome;
import com.huskydreaming.husbandry.api.model.genetics.Sex;
import com.huskydreaming.husbandry.api.model.genetics.Trait;
import com.huskydreaming.husbandry.api.model.soil.SoilPatch;
import com.huskydreaming.husbandry.bukkit.TestAnimals;
import com.huskydreaming.husbandry.bukkit.TestText;
import com.huskydreaming.husbandry.bukkit.storage.BukkitHolders;
import com.huskydreaming.husbandry.bukkit.storage.PdcTrees;
import com.huskydreaming.husbandry.bukkit.text.Languages;
import com.huskydreaming.husbandry.bukkit.text.Text;
import com.huskydreaming.husbandry.core.repository.CropStrainRepository;
import com.huskydreaming.husbandry.core.repository.LivestockRepository;
import com.huskydreaming.husbandry.core.repository.SoilRepository;
import com.huskydreaming.husbandry.core.repository.holder.HolderCropStrainRepository;
import com.huskydreaming.husbandry.core.repository.holder.HolderLivestockRepository;
import com.huskydreaming.husbandry.core.repository.holder.HolderSoilRepository;
import com.huskydreaming.husbandry.core.storage.SafeDecoder;
import com.huskydreaming.husbandry.paper.PaperSupport;
import com.huskydreaming.husbandry.plugin.HusbandryPlugin;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.kyori.adventure.inventory.Book;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Sheep;
import org.bukkit.entity.Villager;
import org.bukkit.event.Event;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;
import org.slf4j.helpers.NOPLogger;

class LedgerListenerTest {

    /** Ticks to wait for a page, which is finished in the background. */
    private static final int MAX_TICKS = 200;
    private static final String GERMAN = "de_de";

    private final LivestockRepository livestock = new HolderLivestockRepository(new SafeDecoder(NOPLogger.NOP_LOGGER));
    private final CropStrainRepository crops = new HolderCropStrainRepository(new SafeDecoder(NOPLogger.NOP_LOGGER));
    private final SoilRepository soils = new HolderSoilRepository(new SafeDecoder(NOPLogger.NOP_LOGGER));

    private ServerMock server;
    private WorldMock world;
    private HusbandryPlugin plugin;
    private BukkitHolders holders;
    private LedgerItem ledgerItem;
    private ReadingPlayer reader;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        world = server.addSimpleWorld("world");
        plugin = MockBukkit.load(HusbandryPlugin.class);
        holders = new BukkitHolders(new PdcTrees(plugin));
        ledgerItem = new LedgerItem(plugin, PaperSupport.create(plugin).itemText(Locale.ROOT));
        reader = new ReadingPlayer(server);
        server.addPlayer(reader);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void readingASheepOpensItsPage() {
        var sheep = spawn(Sheep.class);
        TestAnimals.sex(holders, sheep, Sex.FEMALE);
        sheep.customName(Component.text("Bramble"));
        reader.getInventory().setItemInMainHand(ledgerItem.create());

        var event = rightClick(sheep, EquipmentSlot.HAND);

        assertThat(event.isCancelled()).isTrue();
        assertThat(page(awaitBook())).startsWith("Bramble ♀\nSheep · Founder");
        assertThat(livestock.find(holders.animal(sheep))).isPresent();
    }

    @Test
    void readingAnAnimalGivesItItsSize() {
        var sheep = spawn(Sheep.class);
        TestAnimals.canScale(sheep);
        TestAnimals.track(holders, sheep, 5);
        reader.getInventory().setItemInMainHand(ledgerItem.create());

        rightClick(sheep, EquipmentSlot.HAND);

        assertThat(TestAnimals.sizeModifier(plugin, sheep).getAmount()).isCloseTo(0.1, within(1e-9));
    }

    @Test
    void anAnimalsPageOpensWithItsWordsPutIn() {
        var sheep = spawn(Sheep.class);
        TestAnimals.sex(holders, sheep, Sex.FEMALE);
        reader.getInventory().setItemInMainHand(ledgerItem.create());

        rightClick(sheep, EquipmentSlot.HAND);

        assertThat(husbandryKeys(awaitBook().pages().getFirst())).isEmpty();
    }

    @Test
    void theLedgerWorksFromTheOffHand() {
        var sheep = spawn(Sheep.class);
        TestAnimals.sex(holders, sheep, Sex.MALE);
        reader.getInventory().setItemInOffHand(ledgerItem.create());

        var event = rightClick(sheep, EquipmentSlot.OFF_HAND);

        assertThat(event.isCancelled()).isTrue();
        assertThat(page(awaitBook())).startsWith("Sheep ♂\nFounder");
    }

    @Test
    void aPlainBookReadsNothing() {
        var sheep = spawn(Sheep.class);
        TestAnimals.forget(holders, sheep);
        reader.getInventory().setItemInMainHand(ItemStack.of(Material.BOOK));

        var event = rightClick(sheep, EquipmentSlot.HAND);

        assertThat(event.isCancelled()).isFalse();
        assertThat(livestock.find(holders.animal(sheep))).isEmpty();
    }

    @Test
    void creaturesHusbandryDoesntKeepAreLeftAlone() {
        var villager = spawn(Villager.class);
        reader.getInventory().setItemInMainHand(ledgerItem.create());

        var event = rightClick(villager, EquipmentSlot.HAND);

        assertThat(event.isCancelled()).isFalse();
        assertThat(villager.getPersistentDataContainer().getKeys()).isEmpty();
    }

    @Test
    void readingACropOpensItsPage() {
        var wheat = crop(Material.WHEAT);
        crops.save(holders.crop(wheat), new CropStrain("wheat", Genome.builder()
                .trait(Trait.YIELD, GenePair.of(4, 4))
                .trait(Trait.GROWTH, GenePair.of(2, 2))
                .build()));
        reader.getInventory().setItemInMainHand(ledgerItem.create());

        var event = rightClick(wheat, EquipmentSlot.HAND);

        assertThat(event.useInteractedBlock()).isEqualTo(Event.Result.DENY);
        assertThat(page(reader.openedBook())).isEqualTo("Wheat Crops\n\nYield ★★★★☆\nGrowth ★★☆☆☆\n\nSoil ★★★★★\n");
    }

    @Test
    void aCropsPageShowsTheSoilUnderIt() {
        var carrots = crop(Material.CARROTS);
        farmed(carrots.getRelative(BlockFace.DOWN), 50, "wheat");
        reader.getInventory().setItemInMainHand(ledgerItem.create());

        rightClick(carrots, EquipmentSlot.HAND);

        assertThat(page(reader.openedBook())).endsWith("\n\nSoil ★★★☆☆\nLast crop Wheat\n");
    }

    @Test
    void readingFarmlandOpensItsSoilsPage() {
        var farmland = world.getBlockAt(0, 63, 0);
        farmland.setType(Material.FARMLAND);
        farmed(farmland, 30, "carrots");
        reader.getInventory().setItemInMainHand(ledgerItem.create());

        var event = rightClick(farmland, EquipmentSlot.HAND);

        assertThat(event.useInteractedBlock()).isEqualTo(Event.Result.DENY);
        assertThat(page(reader.openedBook())).startsWith("Farmland\n\nSoil ★★☆☆☆\nLast crop Carrot\n\n");
    }

    @Test
    void aCropsPageOpensWithItsWordsPutIn() {
        var wheat = crop(Material.WHEAT);
        crops.save(holders.crop(wheat), new CropStrain("wheat", Genome.builder()
                .trait(Trait.YIELD, GenePair.of(4, 4))
                .trait(Trait.GROWTH, GenePair.of(2, 2))
                .build()));
        reader.getInventory().setItemInMainHand(ledgerItem.create());

        rightClick(wheat, EquipmentSlot.HAND);

        assertThat(husbandryKeys(reader.openedBook().pages().getFirst())).isEmpty();
    }

    @Test
    void pagesOpenInTheReadersOwnLanguage() throws IOException {
        var pluginManager = server.getPluginManager();
        pluginManager.disablePlugin(plugin);
        var german = plugin.getDataFolder().toPath().resolve(Languages.FOLDER).resolve(GERMAN + Languages.EXTENSION);
        Files.writeString(german, """
                ledger:
                  soil:
                    stars: "Boden"
                """);
        pluginManager.enablePlugin(plugin);
        reader.setLocale(Locale.GERMANY);
        var farmland = world.getBlockAt(0, 63, 0);
        farmland.setType(Material.FARMLAND);
        farmed(farmland, 30, "carrots");
        reader.getInventory().setItemInMainHand(ledgerItem.create());

        rightClick(farmland, EquipmentSlot.HAND);

        var page = reader.openedBook().pages().getFirst();
        assertThat(husbandryKeys(page)).isEmpty();
        assertThat(PlainTextComponentSerializer.plainText().serialize(page)).contains("Boden ★★☆☆☆");
    }

    @Test
    void readingACropWithoutAStrainSaysSo() {
        var carrots = crop(Material.CARROTS);
        reader.getInventory().setItemInOffHand(ledgerItem.create());

        rightClick(carrots, EquipmentSlot.OFF_HAND);

        assertThat(page(reader.openedBook())).startsWith("Carrots\n\nNo known strain");
    }

    @Test
    void otherBlocksHaveNoPage() {
        var dirt = world.getBlockAt(0, 63, 0);
        dirt.setType(Material.DIRT);
        reader.getInventory().setItemInMainHand(ledgerItem.create());

        var event = rightClick(dirt, EquipmentSlot.HAND);

        assertThat(event.useInteractedBlock()).isNotEqualTo(Event.Result.DENY);
        assertThat(reader.openedBook()).isNull();
    }

    private void farmed(Block farmland, int fertility, String lastCrop) {
        soils.save(holders.soil(farmland), new SoilPatch(fertility, lastCrop, world.getGameTime()));
    }

    private Block crop(Material crop) {
        world.getBlockAt(0, 63, 0).setType(Material.FARMLAND);
        var block = world.getBlockAt(0, 64, 0);
        block.setType(crop);
        return block;
    }

    private PlayerInteractEvent rightClick(Block block, EquipmentSlot hand) {
        var item = reader.getInventory().getItem(hand);
        var event = new PlayerInteractEvent(reader, Action.RIGHT_CLICK_BLOCK, item, block, BlockFace.UP, hand);
        server.getPluginManager().callEvent(event);
        return event;
    }

    private <T extends Entity> T spawn(Class<T> type) {
        return world.spawn(new Location(world, 0, 64, 0), type);
    }

    private PlayerInteractEntityEvent rightClick(Entity entity, EquipmentSlot hand) {
        var event = new PlayerInteractEntityEvent(reader, entity, hand);
        server.getPluginManager().callEvent(event);
        return event;
    }

    /** Runs the server until the page has been read in the background and opened on the player's thread. */
    private Book awaitBook() {
        for (int tick = 0; tick < MAX_TICKS && reader.openedBook() == null; tick++) {
            server.getScheduler().waitAsyncTasksFinished();
            server.getScheduler().performOneTick();
        }
        assertThat(reader.openedBook()).as("the book the reader opened").isNotNull();
        return reader.openedBook();
    }

    private static String page(Book book) {
        return TestText.english(book.pages().getFirst());
    }

    /**
     * The keys of Husbandry's words left in the text. Paper sends a book's text just as it is, and no player's game
     * knows Husbandry's keys, so a page with any would show them instead of words.
     */
    private static List<String> husbandryKeys(Component text) {
        var keys = new ArrayList<String>();
        if (text instanceof TranslatableComponent translatable) {
            if (translatable.key().startsWith(Text.PREFIX)) {
                keys.add(translatable.key());
            }
            translatable.arguments().forEach(argument -> keys.addAll(husbandryKeys(argument.asComponent())));
        }
        text.children().forEach(child -> keys.addAll(husbandryKeys(child)));
        return keys;
    }
}
