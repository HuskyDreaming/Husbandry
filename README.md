<div align="center">

# 🐑 Husbandry

**Selective breeding for Paper servers.**<br>
Animals and crops carry genes, pass them on, and get better the more carefully you breed them.

[![Latest release](https://img.shields.io/github/v/release/HuskyDreaming/Husbandry?style=for-the-badge&label=release&color=2ea043)](https://github.com/HuskyDreaming/Husbandry/releases/latest)
[![Paper 26.3](https://img.shields.io/badge/Paper-26.3-1e88e5?style=for-the-badge)](https://papermc.io)
[![Folia supported](https://img.shields.io/badge/Folia-supported-8250df?style=for-the-badge)](https://papermc.io/software/folia)
[![Java 25](https://img.shields.io/badge/Java-25-e76f00?style=for-the-badge&logo=openjdk&logoColor=white)](https://adoptium.net)
[![License: MIT](https://img.shields.io/badge/license-MIT-0969da?style=for-the-badge)](LICENSE)

[Features](#-features) · [Animals](#-animals) · [Crops](#-crops) · [Soil](#-soil) · [Ledger](#-the-farmers-ledger) ·
[Installing](#-installing) · [Balance](#%EF%B8%8F-balance) · [Languages](#-languages) · [Database](#-database) ·
[Building](#-building)

<img src="docs/screenshots/ledger-sheep.png" alt="The Farmer's Ledger open on a ewe's page, with her stars and her mother and father" width="300">

</div>

## ✨ Features

- 🧬 **Real genetics.** Every animal and crop has two copies of each gene and passes one on, so strong genes can hide
  and turn up again generations later.
- ⭐ **Stars, not numbers.** Players only ever see grades from 1 to 5 stars. Three stars is vanilla.
- ♀️ **Females and males.** It takes one of each to breed, and only females give milk and lay eggs.
- 💎 **Rare traits.** Each species has one, hidden on the X chromosome, with an effect of its own.
- 🌾 **Crop strains.** Seeds carry their strain, and strains grown side by side cross.
- 🪱 **Soil.** Farmland wears out as you harvest it. Rotate crops, rest it or spread bone meal to keep it rich.
- 📖 **The Farmer's Ledger.** Right-click any animal, crop or farmland to read its page.
- ⚖️ **Your own balance.** Every chance and number Husbandry plays by can be changed in one file.
- 🌍 **Every language.** Each player reads Husbandry in their own Minecraft language.
- ⚡ **No setup.** No commands or permissions, and a SQLite studbook out of the box. Folia works too.

## 🐄 Animals

Cows, sheep, pigs, chickens, goats and rabbits all carry genes.

<p align="center">
<img src="docs/screenshots/sheep-in-field.png" alt="A sheep named Sarah in a field, with her flock behind her" width="600">
</p>

### ⭐ Three traits

| Trait            | What it means                |
|------------------|------------------------------|
| 📏 **Size**      | How large it grows           |
| 🧺 **Yield**     | Its wool, milk, eggs or meat |
| 💞 **Fertility** | How soon it can breed again  |

### 📊 What the stars do

|                      | ★                  | ★★★ (vanilla) | ★★★★★                         |
|----------------------|--------------------|---------------|-------------------------------|
| Size                 | 85%                | 100%          | 110%                          |
| Wool when sheared    | 2 less, at least 1 | 1 to 3        | 2 more                        |
| Pork and rabbit meat | 2 less, at least 1 | as vanilla    | 2 more                        |
| Time between eggs    | 50% longer         | 5 to 10 min   | 40% shorter                   |
| Milk                 | dry half the time  | every time    | a second bucket half the time |
| Wait to breed again  | 10 min             | 5 min         | 2.5 min                       |

Two and four stars fall in between.

> [!TIP]
> Even the biggest cow, sheep or pig still walks through a 1-block gap.

### 🧬 How young inherit

- An animal has **two copies of every gene**, and each parent passes on one of its copies at random.
- A great copy can **hide behind a weak one** and turn up again generations later.
- Now and then a copy **shifts a grade up or down**, so a patient breeder can end up with better animals than any
  they started with.

### ♀️ Females and males

Every animal is one or the other, half and half. Two ewes or two rams fed together show hearts but have no lamb, and
the player who fed them is told why.

> [!IMPORTANT]
> Only females give milk and lay eggs. Bulls and billy goats can't be milked, and roosters never lay. A male's milk
> or egg stars are what he passes on to his daughters.

> [!WARNING]
> **Breeding relatives costs you.** The young of siblings, or of a parent and its own young, often come out a grade
> weaker. Cousins and other distant kin are less risky, but not free.

### 💎 Rare traits

Every species has a rare trait, carried on the X chromosome, or the Z for chickens. About one in ten of the females
already in your world secretly carries it (roosters, for chickens). Males have only one X, so a carrier's sons show
the trait half the time, while her daughters need it from both parents. Chickens are the other way round: hens show
it from one copy, and roosters carry it hidden.

| Animal     | Rare trait       | What it does                                                                |
|------------|------------------|-----------------------------------------------------------------------------|
| 🐄 Cow     | 🥛 Rich milk     | Its milk fills hunger when drunk, as well as clearing effects               |
| 🐑 Sheep   | ✨ Golden fleece | Shearing it drops 1 to 3 gold nuggets with the wool, half the time          |
| 🐖 Pig     | 🍄 Truffle snout | Now and then digs up a mushroom from dirt or grass, or rarely an emerald    |
| 🐔 Chicken | 🥚 Double yolk   | Lays double-yolked eggs, sometimes two at once, that hatch into more chicks |
| 🐐 Goat    | 🪨 Sure foot     | Never takes fall damage, and regrows the horns it sheds                     |
| 🐇 Rabbit  | 🍀 Lucky foot    | Drops a rabbit's foot at least half the time when a player kills it         |

### 📚 The studbook

The studbook remembers every family. An animal joins it when it is born on the farm, has young or gets a name, and its
parents, grandparents and name are kept there even after it dies.

- Every animal gets its genes **the moment it appears**. Animals that were around before Husbandry get theirs the
  first time their chunk loads.
- Animals not bred on the farm become **founders** with random genes: most are average, and a few are great.
- Wild animals nobody breeds or names never reach the studbook, so it stays small.

## 🌾 Crops

Wheat, carrots, potatoes and beetroots come in **strains**. Seeds show their strain's stars.

<p align="center">
<img src="docs/screenshots/wheat-seeds.png" alt="Wheat seeds in a player's inventory, showing their strain's yield and growth stars" width="360">
</p>

### ⭐ Two traits

|                                      | ★               | ★★★ (vanilla) | ★★★★★              |
|--------------------------------------|-----------------|---------------|--------------------|
| 🧺 **Yield:** harvest of a ripe crop | 60%, at least 1 | as vanilla    | 150%               |
| 🌱 **Growth:** how fast it grows     | half as fast    | as vanilla    | half as fast again |

Yield changes the wheat, carrots, potatoes or beetroots a ripe crop gives, not its seeds.

### 🌱 How strains work

1. **Plant ordinary seeds to start a strain.** The first crop you plant from a stack of ordinary seeds starts a new
   strain with random genes, and the rest of the stack becomes that strain too. A field planted from one stack is one
   strain, and its seeds stack together.
2. **Harvest to keep it.** A ripe crop gives seeds of its strain, and planting them grows it again. Breaking a crop
   that isn't ripe gives its seeds back as they were.
3. **Grow strains side by side to cross them.** A ripe crop with a crop of another strain growing next to it, to the
   north, south, east or west, gives seeds that are a cross of the two. Like an animal's young, they get one copy of
   each gene from each plant, and now and then a copy shifts a grade.

> [!TIP]
> Plant your best strains side by side to breed better ones.

> [!NOTE]
> Crops no player planted, such as a village's, have no strain, and nor do crops planted before Husbandry. Their seeds
> are ordinary until you plant them. A crop knocked off trampled farmland, or harvested by a villager, gives ordinary
> seeds.

## 🪱 Soil

Every block of farmland has soil, graded from 1 to 5 stars. Untouched soil has 5, as rich as it gets.

<p align="center">
<img src="docs/screenshots/ledger-farmland.png" alt="The Farmer's Ledger open on a block of farmland's page, with its soil's stars" width="260">
</p>

### ⛏️ How soil wears out and recovers

Soil has 0 to 100 fertility, and each star stands for 20 of it.

|                                            | Fertility |
|--------------------------------------------|-----------|
| Harvesting a different crop from last time | −4        |
| Harvesting the same crop as last time      | −20       |
| Every Minecraft day (20 minutes)           | +5        |
| Bone meal on bare farmland                 | +10       |

A crop ripens in one to two and a half Minecraft days, so soil that grows the same crop over and over wears out over a
few hours of play, while soil whose crops take turns stays rich.

### 📊 What the stars do

|         | ★   | ★★  | ★★★ | ★★★★ | ★★★★★ |
|---------|-----|-----|-----|------|-------|
| Harvest | 50% | 65% | 80% | 90%  | 100%  |

Soil changes the wheat, carrots, potatoes or beetroots a ripe crop gives, on top of its strain's yield, not its seeds.
In poor soil a wheat or beetroot crop sometimes gives no wheat or beetroot at all, while carrots and potatoes always
leave one to plant again.

> [!TIP]
> Take turns: wheat, then carrots, then wheat again. Leave worn soil empty for a while, or spread bone meal on it.

> [!NOTE]
> Only ripe crops that players harvest wear soil out, and only theirs are smaller. Soil stays with its place, so
> farmland that dries out or is trampled into dirt, then tilled again, keeps its soil.

## 📖 The Farmer's Ledger

Craft one from a **book** and **wheat**. It's in every player's recipe book.

| Right-click…     | to see                                                                                     |
|------------------|--------------------------------------------------------------------------------------------|
| 🐄 **an animal** | its name, ♂ or ♀, and its generation (or *Founder*)<br>a star grade for each trait<br>its mother and father by name, marked *(died)* if they're gone<br>**✦ Carries a hidden trait**, or the trait's name once it shows |
| 🌾 **a crop**    | its strain's stars, or that it has no known strain<br>its soil's stars and the crop last harvested there |
| 🪱 **farmland**  | its soil's stars and the crop last harvested there                                         |

> [!NOTE]
> Players only ever see stars and names, never the genes behind them.

## 📦 Installing

| Needs     | Supported                                                |
|-----------|----------------------------------------------------------|
| 🖥️ Server | [Paper](https://papermc.io) for Minecraft 26.3, or Folia |
| ☕ Java   | 25                                                       |

1. Download `husbandry-paper-<version>.jar` from [Releases](https://github.com/HuskyDreaming/Husbandry/releases).
2. Put it in your server's `plugins` folder.
3. Start the server. That's it.

> [!TIP]
> There are no commands or permissions. Everything happens in the world.

## ⚖️ Balance

Every number Husbandry plays by is in `plugins/Husbandry/balance.yml`, with a comment on each: the chances behind
breeding, what an animal's and a crop's stars do, what each rare trait does, and how soil wears out and recovers. The
numbers in this README are the ones Husbandry comes with.

```yaml
breeding:
  mutation-chance: 0.05                  # how often a gene shifts a grade up or down
animals:
  sizes: [0.85, 0.925, 1.0, 1.05, 1.1]   # ★ to ★★★★★, as a multiple of normal size
soil:
  same-crop-wear: 20                     # fertility taken by growing the same crop again
```

1. Change the numbers. Chances run from 0 (never) to 1 (always), and lists have one value for each star grade,
   1 star first.
2. Restart the server.

> [!IMPORTANT]
> A setting that can't work, such as a chance above 1, stops Husbandry from starting, and the server log says which
> setting and why. A setting with a misspelt name only gets a warning, and does nothing.

> [!TIP]
> Take out a setting to go back to Husbandry's own value. Delete the whole file to get it back as it came, comments
> and all, the next time the server starts.

## 🌍 Languages

Husbandry comes in English, and every word players see can be translated: messages, the Ledger's name and its pages,
and the names of the items it adds. Each player sees Husbandry in their own Minecraft language when there is a file
for it.

**To add a language:**

1. Copy `plugins/Husbandry/lang/en_us.yml` to a file named after the language's code in Minecraft, such as
   `de_de.yml` for German.
2. Translate the words in quotes.
3. Restart the server.

One file serves the whole language, so Austrian and Swiss players get `de_de.yml` too unless they have files of their
own. Players whose language has no file see the language `config.yml` sets, English to begin with:

```yaml
language: en_us
player-languages: true   # false shows every player the language above
```

> [!TIP]
> The words are [MiniMessage](https://docs.papermc.io/adventure/minimessage/format/), so you can change their colors
> and styles too.

## 💾 Database

Husbandry keeps the studbook in a **SQLite** file in `plugins/Husbandry`, and that needs no setup. To use a database
you already run, or to share one studbook between several servers, change `database` in
`plugins/Husbandry/config.yml` and restart.

| Database      | Driver                                              |
|---------------|-----------------------------------------------------|
| SQLite        | comes with Paper                                    |
| MySQL 8.0.19+ | comes with Paper                                    |
| MariaDB       | downloaded the first time the server starts with it |
| PostgreSQL    | downloaded the first time the server starts with it |

<details>
<summary><b>Example: MySQL</b></summary>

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

</details>

> [!NOTE]
> Husbandry creates and upgrades its own tables.

## 🔨 Building

You need JDK 25. Gradle can download it for you.

```sh
./gradlew build
```

The plugin ends up in `husbandry-paper/build/libs`.

| Module            | What's in it                                                          |
|-------------------|-----------------------------------------------------------------------|
| `husbandry-api`   | The data model: genes, animals, crops, soil and the studbook          |
| `husbandry-core`  | Breeding, crops, soil, the Ledger and the database, on every platform |
| `husbandry-paper` | The Paper plugin                                                      |

> [!NOTE]
> The MySQL, MariaDB and PostgreSQL tests run in Docker, and are skipped when Docker isn't running.

Versions follow [Semantic Versioning](https://semver.org). The [changelog](CHANGELOG.md) says what changed in each.

## 🚧 Coming next

- 😊 Animal mood, shown in the Ledger

## 📜 License

Husbandry is released under the [MIT License](LICENSE).

<div align="center">
<br>

[Report an issue](https://github.com/HuskyDreaming/Husbandry/issues) · [Releases](https://github.com/HuskyDreaming/Husbandry/releases) · [Changelog](CHANGELOG.md)

</div>
