# Changelog

Every version of Husbandry, newest first.

## How versions are numbered

Husbandry uses [Semantic Versioning](https://semver.org): `MAJOR.MINOR.PATCH`.

- Until the first public release, versions start with `0.`. The minor number goes up for new features and for
  changes that break saved data or the API. The patch number goes up for fixes.
- From `1.0.0`, the major number goes up for breaking changes, the minor number for new features, and the patch
  number for fixes.
- Every commit that changes the plugin raises the version and adds its section here, in the same commit.
- A published version is tagged `vX.Y.Z` on the commit that has it.

The version is written in one place, `gradle.properties`. The build copies it into `plugin.yml`, `paper-plugin.yml`
and the jar's name, and fails if this file has no section for it.

Saved data has version numbers of its own. Each stored format and the database schema count up only when the way
data is stored changes, so an older plugin never misreads data from a newer one.

## [0.15.0] - 2026-12-15

### Added

- When a server's `config.yml`, `balance.yml` or `lang/en_us.yml` lacks settings or words this version of Husbandry
  has, such as the `mood` section 0.14.0 brought, Husbandry adds them as the server starts, with its own values and
  the comments that go with them, at the end of the section they belong in. The server log lists what it added.
- Nothing else in those files changes: the server's own values, comments, order, indentation and line endings stay as
  they are. Each addition is kept only if the file still reads the same with it, so one that can't go in cleanly, such
  as a setting in a section written on one line, is left out, and the log says to copy it in by hand.
- A file is written whole or not at all, so a crash while writing can't damage it.
- Other languages' files are left alone, as server owners write those, and English still fills in what they lack.

### Changed

- A setting taken out of `balance.yml` comes back with Husbandry's own value the next time the server starts, so it
  plays as before, but the setting is there to see.

## [0.14.0] - 2026-12-15

### Added

- Every animal Husbandry keeps has a mood: Miserable, Unhappy, Calm, Content or Happy. It starts out Calm, and young
  don't inherit it.
- About once a minute each animal looks around itself, and its mood moves a little toward what it finds. Standing on
  the ground its kind lives on in the wild, which is grass, or for goats stone and snow too and for rabbits sand and
  snow, makes it happier, and so does open sky above it. More than 4 other animals within 3 blocks crowd it, and each
  one more makes it unhappier. Its first look comes at a random time within the first minute, so the animals of a
  chunk that has just loaded don't all look at once.
- Feeding an animal by hand, as when breeding it, cheers it up, and being hurt upsets it.
- Mood changes the wool, meat, eggs and milk an animal gives, on top of its Yield stars: a Happy animal gives 25% more
  on average, a Content one 10% more, an Unhappy one 10% less and a Miserable one 25% less. A happy hen lays sooner, a
  happy cow or goat sometimes fills a second bucket, and a miserable one sometimes gives no milk.
- A Miserable animal eats what it is fed but won't go into love mode, and the player who fed it is told why. Being fed
  cheers it up, so feeding it again may be enough.
- An animal's page in the Farmer's Ledger shows its mood below its traits.
- `balance.yml` has a `mood` section with every number above, and the language files have the words for each mood.

### Changed

- An animal's mood is stored on it apart from its genes, and only once it has changed, so no saved data needs
  upgrading.
- On Spigot, an animal can have several routines running at once, so a pig with the truffle snout or a goat with the
  sure foot looks around itself as well.

## [0.13.0] - 2026-12-14

### Changed

- Husbandry is built for Minecraft 26.4 on Paper, Folia and Spigot. `plugin.yml` and `paper-plugin.yml` ask for API
  version 26.4, so Spigot 26.3 won't load it. Paper and Folia 26.3 still do, as they don't turn a plugin away for
  asking for a newer API, but 26.4 is what Husbandry is built for.
- It's compiled against Paper's 26.4 alpha builds, as Paper has no stable 26.4 yet, and Spigot's 26.4 API.
- The tests still run on MockBukkit's 26.3 and the Paper API it was built for, as MockBukkit has no 26.4 yet.

## [0.12.0] - 2026-12-14

### Added

- Husbandry runs on Spigot 26.3 as well as on Paper and Folia, from the same jar, now named `husbandry-<version>.jar`.
  Spigot reads `plugin.yml` and Paper and Folia read the new `paper-plugin.yml`, so each server takes the one meant for
  it.
- On Spigot, the server downloads Adventure, HikariCP and the MariaDB and PostgreSQL drivers from Maven Central the
  first time it starts, through `plugin.yml`'s `libraries`. Paper and Folia still download only HikariCP and the one
  driver `config.yml` names, and only if the server hasn't got them.
- The log says which kind of server Husbandry is running on as it starts.

### Changed

- A few things work differently on Spigot, which lacks some of Paper's API:
  - The names and lore of Husbandry's items are in the server's language rather than each player's, as Spigot keeps an
    item's text as plain words. Messages and the Ledger's pages are still in each player's own language.
  - Spigot can't change when a chicken lays, so a hen lays at vanilla's times, and her Yield changes how many eggs she
    lays at once instead: sometimes two for a fast layer, sometimes none for a slow one, so that on average she lays as
    often as on Paper. A rooster's eggs are taken away as they come, rather than its egg timer being stopped.
  - A name tag is noticed a tick after it is used, once the animal has its new name.
  - The wool a shorn sheep drops is caught and dropped again a tick later with its Yield's count, as Spigot's shear
    events don't say what falls. A golden fleece's gold comes either way.
  - A double-yolked egg shot from a dispenser hatches like any other egg, as Spigot has no event for it. One a player
    throws hatches as on Paper.
  - A crop broken without a player, such as one washed away, leaves its strain stored where it stood until something
    is planted there. Nothing reads it in the meantime.
- The project has new modules: `husbandry-bukkit` holds everything Paper and Spigot share, `husbandry-paper` and
  `husbandry-spigot` what each does its own way, and `husbandry-plugin` the plugin class and the jar. The plugin class
  is now `com.huskydreaming.husbandry.plugin.HusbandryPlugin`.

## [0.11.0] - 2026-12-14

### Added

- `plugins/Husbandry/balance.yml` holds every number Husbandry plays by: the chances behind breeding, what an
  animal's and a crop's stars do, what each rare trait does, and how soil wears out, recovers and changes harvests.
  Husbandry writes it the first time it starts, so servers that already have a `config.yml` get it too, with a comment
  on every setting. It is read as the server starts, and a setting it leaves out keeps the value Husbandry comes with.
- A setting that can't work, such as a chance above 1, a list without a value for each star grade, or text where a
  number belongs, stops Husbandry from starting rather than letting it play by numbers nobody meant. The log names the
  setting and what is wrong, such as `'breeding.mutation-chance' must be from 0 to 1, but was 1.5`. A file that isn't
  YAML stops it too.
- A setting Husbandry doesn't have, such as a misspelt one, is named in a warning as the server starts, and does
  nothing.

### Changed

- The core starts with the settings it is given, rather than always with its own, and its rules check their values
  the same way everywhere, naming the rule and the problem apart, so a settings file can name its own setting instead.

## [0.10.1] - 2026-12-14

### Fixed

- The Farmer's Ledger showed its pages as keys, such as `husbandry.ledger.page.title`, instead of words, ever since
  0.7.0. Paper sends the text of a book just as it is, and no player's game knows Husbandry's keys, so a page now has
  its words put in, in the reader's own language, before it opens.

## [0.10.0] - 2026-12-14

### Added

- Every block of farmland has soil, graded from 1 to 5 stars, with 0 to 100 fertility. Untouched soil is as rich as it
  gets.
- A ripe crop a player harvests takes 4 fertility from its soil, or 20 when it is the same crop as the last one
  harvested there, so crops that take turns spare the soil. Soil regains 5 fertility every Minecraft day, with or
  without a crop growing in it.
- Worn soil gives smaller harvests: 5 star soil gives a ripe crop's whole harvest, 4 stars 90%, 3 stars 80%, 2 stars
  65% and 1 star 50%, on top of the strain's yield. Seeds that aren't also the harvest come as usual, and carrots and
  potatoes always leave one to plant again.
- Bone meal on bare farmland adds 10 fertility, and isn't used on soil that is already as rich as it gets.
- A crop's page in the Farmer's Ledger ends with its soil's stars and the crop last harvested there, and right-clicking
  bare farmland with the Ledger opens a page for its soil.
- The language files have the soil's words, and the Ledger's description mentions farmland.

### Changed

- A strain's yield still never takes a harvest below 1, but worn soil can, so a crop in poor soil sometimes gives no
  wheat or beetroot at all. Its seeds come as usual.
- Soil is kept for each block of farmland rather than for each chunk, with the game time it was last brought up to
  date. Farmland keeps its soil when it dries out or is trampled into dirt and is tilled again. No soil was stored
  before this version, so nothing needs upgrading.

## [0.9.0] - 2026-12-14

### Added

- Wheat, carrots, potatoes and beetroots come in strains. A strain has two traits, graded from 1 to 5 stars: yield,
  how much a ripe crop gives (from 60% to 150% of vanilla, at least 1), and growth, how fast it grows (from half as
  fast to half as fast again). Three stars is vanilla.
- The first crop planted from a stack of ordinary seeds starts a new strain with random genes, and the rest of the
  stack becomes that strain too, so a field planted from one stack is one strain.
- Seeds carry their strain and show its stars, so seeds of one strain stack together and apart from any other.
  Harvesting a ripe crop gives seeds of its strain, and breaking an unripe one gives its seeds back as they were.
- A ripe crop with a crop of another strain beside it, to the north, south, east or west, gives crossed seeds: one
  copy of each gene from each plant, with the same small chance of a copy shifting a grade as an animal's young.
- Right-clicking a planted crop with the Farmer's Ledger shows its strain's stars, or that it has no known strain.
- The language files have the crop page's words, and the Ledger's description mentions crops.

### Changed

- Crops no player planted, such as a village's, crops planted before this version, and crops harvested by villagers
  or knocked off trampled farmland give ordinary seeds, as in vanilla.

## [0.8.1] - 2026-12-14

### Changed

- Nothing is written straight into the code any more: every key in the language files, every setting's name in
  `config.yml`, every species' and rare trait's id, the names Husbandry gives its saved data and recipe, and every
  fixed number now has one named constant that all the code uses. Players and server owners see no difference.

## [0.8.0] - 2026-12-14

### Added

- Every rare trait now does something once an animal shows it:
  - **Rich milk:** a cow's milk fills hunger when drunk, as well as clearing effects. The bucket is called Rich Milk
    Bucket, and can be drunk even when full. A cow that gives an extra bucket gives rich milk in that one too.
  - **Golden fleece:** shearing a sheep, by hand or with a dispenser, drops 1 to 3 gold nuggets with the wool half the
    time.
  - **Truffle snout:** a grown pig standing on dirt, grass, podzol, moss or mud digs now and then. About once every
    five minutes it digs up a brown or red mushroom, or rarely an emerald.
  - **Double yolk:** a hen's eggs are double-yolked, and say so. Half the time she lays two at once. A thrown
    double-yolked egg hatches far more often than an ordinary one, and always hatches at least two chicks.
    Double-yolked eggs stack only with each other.
  - **Sure foot:** a goat never takes fall damage, and regrows a horn it has shed every ten minutes, so it can shed
    them again.
  - **Lucky foot:** a grown rabbit killed by a player drops a rabbit's foot at least half the time.
- The language files have the rich milk bucket's name and description, and the double-yolked egg's description.

## [0.7.0] - 2026-12-14

### Added

- Every word players see can be translated: the messages, the Ledger's name, its description and recipe-book entry,
  and every line of its pages. Husbandry writes its English to `plugins/Husbandry/lang/en_us.yml`. To add a language,
  copy that file to one named after the language's code in Minecraft, such as `de_de.yml`, and translate it.
- Each player sees Husbandry in their own Minecraft language when the `lang` folder has it. A language's file also
  serves its other countries, so `de_de.yml` covers Austrian and Swiss players too, unless they have a file of their
  own.
- New settings in `config.yml`: `language` picks the language for players whose own language has no file, English to
  begin with, and `player-languages: false` shows every player that language.
- Language files are MiniMessage, so server owners can change the colors and styles of Husbandry's text too. Anything
  a file leaves out comes from the server's language, then from English, so a file can stay short.

### Changed

- A Ledger crafted before this version gets its new name and description the next time it is used, so it reads in its
  holder's language. A Ledger also keeps its English name in case Husbandry is ever removed.

## [0.6.1] - 2026-12-14

### Changed

- Only females give milk and lay eggs. Bulls and billy goats can't be milked, and a player who tries is told, such as
  "Bulls don't give milk." Roosters never lay, and not even the laying sound plays: a rooster's egg timer is set so
  far off that it never runs out, the moment it appears or its chunk loads. Wool and meat come from both sexes, as
  before.
- A male's Ledger page still shows his milk or egg stars, since that is what he passes on to his daughters.

## [0.6.0] - 2026-12-14

### Added

- Every animal is female or male, for life, and half of all animals are each. It takes one of each to have young: two
  ewes or two rams fed together show hearts but have no lamb, and the player who fed them is told, such as "Two rams
  can't have young." They can be fed again straight away. Milk and eggs stay as they were: every cow still gives milk
  and every chicken still lays.
- Sex chromosomes, hidden like genes: mammals are XX or XY, and chickens ZZ or ZW. A species' rare trait is on the X,
  or the Z for chickens. An animal with one X shows the trait from a single copy, while one with two needs it on both
  and otherwise carries it hidden. So a carrier ewe's ram lambs show it half the time, and with chickens it is the
  hens that show it and the roosters that carry it.
- The Ledger shows ♂ or ♀ after an animal's name.

### Changed

- A newborn's mother is always the female and its father the male, not whichever the game named first. The Ledger
  shows the parents of animals bred before this version the same way.
- Only wild females, or roosters for chickens, can carry a rare trait, so a founder still never shows one.
- Animals from before this version get a sex the first time Husbandry reads them. It comes from the animal's id, so it
  is always the same, and an animal that carries a rare trait gets the sex that keeps it hidden, so its Ledger page
  doesn't change.
- Animal data is now stored in format version 2, and the studbook's database gets a `sex` column (schema 2). Husbandry
  0.5 can't use a database once 0.6.0 has updated it.

## [0.5.1] - 2026-12-14

### Fixed

- An animal no longer changes size in front of a player the first time it breeds or is read with the Farmer's
  Ledger. Every animal now gets its genes, and with them its size, the moment it spawns, hatches or is generated with
  its chunk. Animals already in the world get theirs the first time their chunk loads, or as the server starts if
  they are in the spawn chunks.

### Changed

- The studbook keeps only the animals that matter: those born on the farm, those that have young and those with a
  name. A wild animal's genes are saved on the animal alone, so exploring new land and killing wild animals for food
  write nothing to the database. Reading an animal with the Ledger no longer adds it to the studbook, unless it has a
  name. Entries already in the studbook stay.

## [0.5.0] - 2026-12-14

### Added

- An animal's stars now change it in the world. Three stars behaves exactly as in vanilla, and so do animals Husbandry
  doesn't track yet.
  - Size: an animal grows from 85% of its normal size at 1 star to 110% at 5 stars. At 110% a cow, sheep or pig still
    fits through a 1-block gap. Animals tracked before this version get their size the next time they load.
  - Yield, for sheep: up to 2 more or fewer wool when sheared, by a player or a dispenser, and never less than 1.
  - Yield, for pigs and rabbits: up to 2 more or fewer porkchops or rabbit meat when they die, and never less than 1
    when vanilla drops some.
  - Yield, for chickens: the time between eggs runs from 150% of vanilla's at 1 star to 60% at 5 stars.
  - Yield, for cows and goats: at 1 and 2 stars, milking gives nothing half or a quarter of the time. At 4 and 5 stars,
    it fills a second empty bucket the player carries a quarter or half of the time. Players in creative mode get no
    extra buckets.
  - Fertility: the wait before an animal can breed again runs from 10 minutes at 1 star to 2.5 minutes at 5 stars.
    Vanilla's is 5.

## [0.4.0] - 2026-12-14

### Added

- The Farmer's Ledger. Players craft it from a book and wheat, and every player finds the recipe in their recipe book.
  Right-click a cow, sheep, pig, chicken, goat or rabbit with it to open the animal's page: its name, generation, a
  star grade from 1 to 5 for size, yield and fertility, its mother and father by name, even after they died, and a
  mark when it carries its species' rare trait. The rare trait is named once it shows. Reading an animal Husbandry
  hasn't seen before makes it a founder, as breeding does.
- Naming an animal with a name tag records its new name in the studbook, so its young show it in the Ledger.

### Changed

- The studbook keeps an animal's name from the moment Husbandry starts tracking it, not only from when it dies. A
  dead animal keeps the name it died with.
- A Ledger can't be used up as a plain book: it can't be crafted into anything, such as a bookshelf, or enchanted.

## [0.3.1] - 2026-12-14

### Fixed

- Husbandry no longer downloads a MySQL or SQLite driver on Paper. Paper ships both, and the server's own copy is
  always the one used, so the download was wasted. Husbandry now uses the server's driver and says so in the log, and
  only downloads a driver or HikariCP that the server doesn't have, such as the MariaDB and PostgreSQL drivers.

## [0.3.0] - 2026-12-14

### Added

- MySQL, MariaDB and PostgreSQL, as well as SQLite. Several servers can share one studbook by using the same database.
- `config.yml`, to choose the database and how to reach it. SQLite stays the default and needs no setup.
- A table prefix, `husbandry_` by default, so Husbandry can share a database with other plugins or other servers.
- Database migrations. Husbandry brings its tables up to date when the server starts, runs each change once, and
  refuses to use a database that a newer version of Husbandry has updated. Servers that share a database and start at
  the same moment take turns.

### Changed

- Connections come from a HikariCP pool. When the server starts, Paper downloads HikariCP and only the driver for the
  database in `config.yml`, so the plugin jar stays small. Restart after changing the database type.
- A mistake in `config.yml`, or a database that can't be reached, stops the plugin at startup with a clear message.
- Tables are named with the prefix, such as `husbandry_studbook`, and the schema version is kept in
  `husbandry_schema_history`. A SQLite studbook from 0.1.0 or 0.2.0 isn't carried over; neither version was published.

## [0.2.0] - 2026-12-14

### Added

- Breeding. A newborn cow, sheep, pig, chicken, goat or rabbit inherits one copy of each gene from each parent, and
  a copy sometimes mutates a grade up or down.
- Founders. An animal Husbandry sees for the first time, such as a parent with no record, gets random genes. Most are
  average and few are great. Some secretly carry their species' rare trait.
- Rare traits only show in an animal that inherits them from both parents.
- Young of related parents are weaker: more so for parent and child or siblings, less for cousins.
- The studbook records every birth, and every death with its cause and the animal's name.

### Changed

- Objects are wired with plain constructor injection instead of Guice, so Paper no longer downloads Guice and Guava
  when the server starts.
- Database work runs on the server's own async scheduler, which works on Paper and Folia, instead of on a thread of
  Husbandry's own. Writes keep their order, and the last ones are finished when the server stops.

## [0.1.0] - 2026-12-14

### Added

- The data layer: genes, livestock, the studbook database, crop strains and soil, stored on Paper's entities,
  chunks, blocks and items. (Its build was still labelled `1.0.0-SNAPSHOT`, from before versions were set up.)
