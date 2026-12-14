# Husbandry

Selective breeding for Paper servers. Every cow, sheep, pig, chicken, goat and rabbit carries genes that it passes on
to its young, and better animals really are better: bigger, more productive and quicker to breed. Wheat, carrots,
potatoes and beetroots come in strains that players can cross and improve too. The Farmer's Ledger shows players what
they're breeding, in plain stars.

<p align="center">
  <img src="docs/ledger.png" alt="The Farmer's Ledger open on a cow's page" width="520">
</p>

## How it works

**Every animal has three traits**, each graded from 1 to 5 stars.

| Trait     | What it means                             |
|-----------|-------------------------------------------|
| Size      | How large it grows                        |
| Yield     | Its wool, milk, eggs or meat              |
| Fertility | How soon it can breed again               |

**Three stars is vanilla.** Better and worse animals differ like this:

|                        | ★                     | ★★★ (vanilla)  | ★★★★★                       |
|------------------------|-----------------------|----------------|-----------------------------|
| Size                   | 85%                   | 100%           | 110%                        |
| Wool when sheared      | 2 less, at least 1    | 1 to 3         | 2 more                      |
| Pork and rabbit meat   | 2 less, at least 1    | as vanilla     | 2 more                      |
| Time between eggs      | 50% longer            | 5 to 10 min    | 40% shorter                 |
| Milk                   | dry half the time     | every time     | a second bucket half the time |
| Wait to breed again    | 10 min                | 5 min          | 2.5 min                     |

Two and four stars fall in between. Even the biggest cow, sheep or pig still walks through a 1-block gap.

**Young inherit from both parents.** An animal has two copies of every gene, and each parent passes on one of its
copies at random. A great copy can hide behind a weak one and turn up again generations later. Now and then a copy
shifts a grade up or down, so a patient breeder can end up with better animals than any they started with.

**It takes a female and a male.** Every animal is one or the other, half and half. Two ewes or two rams fed together
show hearts but have no lamb, and the player who fed them is told why. Only females give milk and lay eggs: bulls and
billy goats can't be milked, and roosters never lay. A male's milk or egg stars are what he passes on to his
daughters.

**Breeding relatives costs you.** The young of siblings, or of a parent and its own young, often come out a grade
weaker. Cousins and other distant kin are less risky, but not free.

**Every species has a rare trait**, carried on the X chromosome, or the Z for chickens. About one in ten of the
females already in your world secretly carries it (roosters, for chickens). Males have only one X, so a carrier's sons
show the trait half the time, while her daughters need it from both parents. Chickens are the other way round: hens
show it from one copy, and roosters carry it hidden.

An animal that shows its species' rare trait has something its herd doesn't:

| Animal  | Rare trait    | What it does                                                                                |
|---------|---------------|---------------------------------------------------------------------------------------------|
| Cow     | Rich milk     | Its milk fills hunger when drunk, as well as clearing effects                               |
| Sheep   | Golden fleece | Shearing it drops 1 to 3 gold nuggets with the wool, half the time                          |
| Pig     | Truffle snout | Now and then digs up a mushroom from dirt or grass, or rarely an emerald                    |
| Chicken | Double yolk   | Lays double-yolked eggs, sometimes two at once, which hatch more often and into more chicks |
| Goat    | Sure foot     | Never takes fall damage, and regrows the horns it sheds                                     |
| Rabbit  | Lucky foot    | Drops a rabbit's foot at least half the time when a player kills it                         |

**The studbook remembers every family.** An animal joins it when it is born on the farm, has young or gets a name,
and its parents, grandparents and name are kept there even after it dies. Every animal gets its genes the moment it
appears, and animals that were around before Husbandry get theirs the first time their chunk loads. Animals not bred
on the farm become founders with random genes: most are average, and a few are great. Wild animals nobody breeds or
names never reach the studbook, so it stays small.

## Crops

**Wheat, carrots, potatoes and beetroots come in strains**, and each strain has two traits, graded from 1 to 5 stars
like an animal's. Seeds show their strain's stars.

|                               | ★               | ★★★ (vanilla) | ★★★★★              |
|-------------------------------|-----------------|---------------|--------------------|
| Yield: harvest of a ripe crop | 60%, at least 1 | as vanilla    | 150%               |
| Growth: how fast it grows     | half as fast    | as vanilla    | half as fast again |

Yield changes the wheat, carrots, potatoes or beetroots a ripe crop gives, not its seeds.

**A strain starts when you plant ordinary seeds.** The first crop you plant from a stack of ordinary seeds starts a
new strain with random genes, and the rest of the stack becomes that strain too. So a field planted from one stack is
one strain, and its seeds stack together.

**Seeds keep their strain.** Harvesting a ripe crop gives seeds of its strain, and planting them grows it again.
Breaking a crop that isn't ripe gives its seeds back, as they were.

**Crops beside each other cross.** A ripe crop with a crop of another strain growing next to it, to the north, south,
east or west, gives seeds that are a cross of the two: like an animal's young, they get one copy of each gene from each
plant, and now and then a copy shifts a grade. Plant your best strains side by side to breed better ones.

Crops no player planted, such as a village's, have no strain, and nor do crops planted before Husbandry. Their seeds
are ordinary until you plant them. A crop knocked off trampled farmland, or harvested by a villager, gives ordinary
seeds.

## The Farmer's Ledger

Craft one from a **book** and **wheat**. It's in every player's recipe book.

Right-click an animal with the Ledger to open its page:

- its name, ♂ or ♀, and its generation (or *Founder* if its parents are unknown)
- a star grade for each trait
- its mother and father by name, marked *(died)* if they're gone
- **✦ Carries a hidden trait** if it carries its species' rare trait, or the trait's name once it shows

Right-click a planted crop with it to see its strain's stars.

Players only ever see stars and names, never the genes behind them.

## Coming next

- Soil that wears out and recovers, and animal mood, all in the Ledger.

## Installing

1. You need a [Paper](https://papermc.io) server for Minecraft 26.3, on Java 25. Folia works too.
2. Download `husbandry-paper-<version>.jar` from [Releases](https://github.com/HuskyDreaming/Husbandry/releases) and put it in your `plugins` folder.
3. Start the server. That's it.

There are no commands or permissions. Everything happens in the world.

## Languages

Husbandry comes in English, and every word players see can be translated: messages, the Ledger's name and its pages.
Each player sees Husbandry in their own Minecraft language when there is a file for it.

To add a language, copy `plugins/Husbandry/lang/en_us.yml` to a file named after the language's code in Minecraft,
such as `de_de.yml` for German, translate the words in quotes and restart the server. One file serves the whole
language, so Austrian and Swiss players get `de_de.yml` too unless they have files of their own. The words are
[MiniMessage](https://docs.papermc.io/adventure/minimessage/format/), so colors and styles can be changed as well.

Players whose language has no file see the language `config.yml` sets, English to begin with:

```yaml
language: en_us
player-languages: true   # false shows every player the language above
```

## Database

Husbandry keeps the studbook in a SQLite file in `plugins/Husbandry`, and that needs no setup. To use a database you
already run, or to share one studbook between several servers, change `database` in `plugins/Husbandry/config.yml`
and restart:

```yaml
database:
  type: mysql          # sqlite, mysql, mariadb or postgresql
  host: localhost
  port: 0              # 0 uses the usual port: 3306, or 5432 for PostgreSQL
  name: husbandry
  username: husbandry
  password: 'change me'
  table-prefix: husbandry_
```

MySQL needs version 8.0.19 or newer. Husbandry creates and upgrades its own tables. Paper already comes with the
SQLite and MySQL drivers, and the MariaDB or PostgreSQL driver is downloaded the first time the server starts with it.

## Building

You need JDK 25. Gradle can download it for you.

```sh
./gradlew build
```

The plugin ends up in `husbandry-paper/build/libs`. The MySQL, MariaDB and PostgreSQL tests run in Docker, and are
skipped when Docker isn't running.

| Module            | What's in it                                                         |
|-------------------|----------------------------------------------------------------------|
| `husbandry-api`   | The data model: genes, animals and the studbook                      |
| `husbandry-core`  | Breeding, the Ledger and the database, the same on every platform    |
| `husbandry-paper` | The Paper plugin                                                     |

Versions follow [Semantic Versioning](https://semver.org). See the [changelog](CHANGELOG.md) for what changed.

## License

[MIT](LICENSE)
