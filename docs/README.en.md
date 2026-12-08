<div align="center">

**EN** | [繁中](../README.md)

# Mistinn: Woodland

**There is a valley in the fog that has been silent for nineteen years. Its bell's heart is in your pocket.**

A slow-living mod for Minecraft Java: hang the bell again, get to know eight neighbours,<br>
and give the forest back the words it lent, one at a time. No fighting, no hunger, and nothing that has to be done today.

[![CI](https://github.com/keeiv/mistinn-woodland/actions/workflows/ci.yml/badge.svg)](https://github.com/keeiv/mistinn-woodland/actions/workflows/ci.yml)
![Minecraft](https://img.shields.io/badge/minecraft-26.3-62B47A)
![Fabric](https://img.shields.io/badge/fabric_loader-0.20.1-DBD0B4)
![Java](https://img.shields.io/badge/java-25-E76F00)
![License](https://img.shields.io/badge/license-AGPL--3.0--only-F99549)

[MoriTeahouse](https://moriteahouse.shizune.life) ·
[Two modes](#two-modes) ·
[What there is to do](#what-there-is-to-do) ·
[The guests](#the-guests) ·
[Playing](#playing) ·
[Contributing](CONTRIBUTING.en.md)

</div>

![The clearing: the House of Names on the left, the verdigris bell hanging from the bent tree's long branch, the fire burning in front](images/clearing.jpg)

<details>
<summary>Main menu</summary>

![The main menu: a misty wood at night, a hut with a lit window, a fire, and the bell on its bent tree](images/title-en.jpg)

</details>

<details>
<summary>Thread Stream and the fall</summary>

![The wooden bridge over Thread Stream, with the fall coming down into the valley behind it](images/stream.jpg)

</details>

<details>
<summary>The valley</summary>

![From above the Old Orchard: the garden, the stall, the fire and the two cottages](images/valley.jpg)

</details>

<details>
<summary>Night tea</summary>

![After dark the guests sit down round the fire](images/tea.jpg)

</details>

## What this is

Woodland and [Mistinn: Exile](https://github.com/keeiv/mistinn-exile) are two works set in the same fog. This is not another edition of Exile. It has its own story and its own rules, and you need not have played the other. The two mods cannot be installed together.

The fog takes words from people who walk in it. One winter, long ago, a child came out of it without a single word left. The forest lent the child its own, and the keeper of the bell walked with the child as far as the road. Neither came back. The bell has been empty ever since, and the valley silent for nineteen years.

Now you are here. Your name is sewn inside your coat, and the piece of bronze in your pocket grows warmer with every step.

## Two modes

| Mode | |
|---|---|
| **Story** | Begins as you walk into the clearing. The more words you give back, the further the bell carries, and the valley opens part by part: Thread Stream, Windlean Meadow, the Whispering Pines, the Old Orchard, Quilt Marsh. You can only take away blocks you placed yourself, so the valley cannot be spoilt by accident. |
| **Free** | The whole valley is open and everybody is at home. No story to follow. Creative can be switched on and off from the notebook at any time; friends on your network can too if you allow commands. |

Either way you choose how time passes: **the forest's own** (a day is 48 minutes, a season seven days) or **yours** (your computer's clock and month).

## What there is to do

- **Write words.** Take what you cannot name to the desk in the House of Names, write it down, and let it go. From then on everybody can say it, and what the guests say changes with it. There are fifty-six.
- **Catch insects without a net.** Crouch and go slowly, or simply stand still, hold out an open hand and wait.
- **Fish.** Look for the shadow. Draw in when the float goes under.
- **Pick things up.** Fallen branches, pebbles, dry reed and clay turn up every day. Make furniture at the workbench, or build a bridge, lamps and a bower together.
- **Night tea.** After dark everyone comes to the fire. Ring the bell and somebody tells a tale. Bring tea, and a visitor out of season may drop by tomorrow.
- **Shop.** Burr's stall has three new things a day. Anything you have seen there once can always be bought later.

Nothing expires and there are no streaks. However long you stay away, the guests are only glad to see you.

## The guests

| | | |
|---|---|---|
| **Whorl** | A snail whose shell is a scroll of old paper | Keeps the House of Names. Read the clearing's words aloud every day for nineteen years |
| **Burr** | A badger in a chestnut burr | Runs the stall. Gruff, on the outside |
| **Ringlet** | A hare with tree-ring ears | Carpenter. Measures everything |
| **Longreed** | A heron with a cloak of reeds | Stands by the stream. Says little |
| **Frond** | A pangolin with leaves for scales | Gardener. Very shy |
| **Kettle** | A salamander who lives in a clay kettle | Keeps the tea fire. The youngest |
| **Nightpost** | A moth with envelopes for wings | Delivers by night |
| **Patter** | A frog under a lily leaf | Plays the drum to the rain |

Each of them remembers one note that the keeper used to hum.

## Playing

You need Minecraft Java 26.3, [Fabric Loader](https://fabricmc.net/use/installer/) 0.20.1 or later, Java 25 and [Fabric API](https://modrinth.com/mod/fabric-api).

1. Download the JAR from [Releases](https://github.com/keeiv/mistinn-woodland/releases) and put it in your `mods` folder with Fabric API.
2. Start the game, choose "A new valley", then a mode.
3. Press `N` for the notebook: what you might do next, the words you have given back, and where your neighbours are.

The mod is written in Traditional Chinese, British English and Japanese. When you play with friends, the valley's words, works and story are shared; friendships and chestnuts are each person's own. With the game in any other language you see British English, or Traditional Chinese if it is a kind of Chinese. A dedicated server always runs the story; set `level-type` to `woodland\:valley` in `server.properties` before the world is made.

## Building

```powershell
git clone https://github.com/keeiv/mistinn-woodland.git
cd mistinn-woodland
.\build.ps1 build
```

You need JDK 25 and Python 3. The JAR is in `build/libs`. For tests and rules see the [contributing guide](CONTRIBUTING.en.md); for why it is the way it is, the [design](design.md) (spoilers).

## Licence

Code and original assets are **AGPL-3.0-only**, by **Keeiv**. See [LICENSE](../LICENSE), [NOTICE](../NOTICE) and [CREDITS.md](../CREDITS.md).

Not an official Minecraft product. Not associated with Mojang or Microsoft.
