<div align="center">

**EN** | [繁中](../CONTRIBUTING.md)

</div>

# Contributing

Fixes, features, tests, art and documentation are welcome. Fork and open a pull request. `main` is protected, and the maintainers' own changes go through pull requests too.

## Before you start

- **Look at the issues first** and make sure nobody is already doing the same thing. If somebody is, talk to them there.
- **Open an issue for a bug**, with how to reproduce it. For a **typo**, an issue is enough; no pull request needed.
- Open an issue before adding a dependency, changing the save format, adding a core system, or touching anything under "What this is not".

## Get to know the valley

The code follows the world. Everything you can do here grows out of five rules:

1. The fog takes words: first the names of things, then other people's, last your own.
2. As far as the bell is heard, the fog takes nothing.
3. Somebody who comes out of the fog without a name is lent one by the forest, and a shape to go with it. These are the guests.
4. What is lent comes out of the forest itself. A thing whose word is gone is still there, but nobody can say what it is.
5. Find the thing and write it down, and the word is given back. The more are given back, the further the bell carries.

| In the code | In the world |
|---|---|
| valley / ledger | The valley; the book of what has happened (one for the valley, one for each player) |
| heart | The bell's heart, the piece of bronze in the player's pocket |
| keeper | Whoever keeps the bell: the one before, and now you |
| guest | One of the neighbours |
| species / unnamed / naming | Something that can or cannot be named; writing it down at the desk |
| zone / gate / reach | A part of the valley; how many words open the next; how far the bell carries |
| fog edge | Where the bell stops being heard. Walk in and you come back out |
| rounds | Where the guests are at what hour |
| night tea / tale | The evening at the fire, and what is told there |
| works | The bridge, lamps and bower everybody builds together |
| chestnuts | Money |
| chord | The eight notes together, which the keeper can hear |
| keepsafe | The rules that keep the valley whole and people unhurt |

### What this is not

Half of what this work is lies in what it leaves out. Please do not add:

- **Harm.** No fighting, hunger or penalty for dying, and nothing meant to frighten.
- **Hurry.** No limited events, no streaks, nothing that expires. Nobody loses anything by being away, and nobody is scolded on coming back.
- **Fear of missing out.** Anything once seen at the stall can always be bought. What is out of season comes round again, or can be called early with tea.
- **People as numbers.** Friendship is never shown as a figure, and no present is turned down.

New lines must sound like the guest who says them, in all three languages. Do not borrow characters, lines, lyrics, names or designs from other works.

## AI tools

**Writing code with the help of AI is allowed**, on these terms:

- **Say so.** Tick one of the boxes under "AI assistance" in the pull request. CI fails an outside contributor's pull request with neither ticked.
- **AI is not a co-author.** CI checks that every co-author named in a commit is a real person's GitHub account (use `ID+name@users.noreply.github.com`).
- **Whoever submits it answers for it.** Whatever it was written with, a pull request with a security problem is not merged until it is fixed. The server does not trust the client: screens only send requests (`Ask`), and every check is made on the server.

## Setting up

You need JDK 25 and Python 3. The wrapper in the project downloads Gradle.

```powershell
.\build.ps1 build
```

Use `build.ps1` when the source lies in a synced folder or under a path with Chinese characters; elsewhere `./gradlew build` will do. `.editorconfig` and `.vscode/` are already set up.

## Code and text

Code follows the **[Mistinn Code Style](CODE_STYLE.en.md)** shared by all Mistinn projects. For this one in particular:

- Server logic goes in `src/main`, screens in `src/client`. Use a mixin only where there is no event for it, and start its methods with `woodland$`.
- Everything the player reads is in `assets/woodland/lang`. `zh_tw.json`, `en_gb.json` and `ja_jp.json` are all written by hand; raw machine translation is not accepted.
- When a guest says which line is in `data/woodland/talk.json`. The seasons, hours and places of the hundred and five things are in `data/woodland/species.json`.

## Art

- **Original work only.** Nothing from other games, resource packs or the web.
- **AI-generated pictures, music, sounds and voices are forbidden.** Work drawn or synthesised stroke by stroke by a script is accepted or not by the developers and the core team, going by the result.
- Draw as the game does: outline each part in its own darkest colour, light from the upper left, four or five shades to a material. The palette is moss, verdigris, cream and lantern amber.
- A guest is half animal, half plant or household thing. A new one needs a model of its own.
- Sounds are OGG, and every file is listed in [CREDITS.md](../CREDITS.md). Commit finished files only, not the sources they were made from.
- Art from outside the team is reviewed by a person: CI holds the pull request until a team member approves its latest commit. Please attach pictures from the game.

## Tests

| Command | What it does |
|---|---|
| `.\build.ps1 runGameTest` | Starts a dedicated server and checks the valley, the guests and the rules |
| `.\build.ps1 runClientGameTest -PonlyTest=WoodlandSmokeTest` | Starts the game and walks into a new story valley |
| `.\build.ps1 runClientGameTest -PonlyTest=WoodlandModesTest` | What sets the two modes apart, and who may switch creative on |
| `.\build.ps1 runClientGameTest -PonlyTest=WoodlandStoryTest` | Plays the story from hanging the heart to the end |
| `.\build.ps1 runClientGameTest -PonlyTest=WoodlandTitleTest` | The main menu: every plaque can be pressed and the guest book remembers; also photographs each guest and all three languages |
| `.\build.ps1 runClientGameTest -PonlyTest=WoodlandPhotoTest` | Only takes pictures: every screen, three languages, every place. Look at them when you change anything visible |

The test window is hidden and silent unless you add `-Pvisible` or `-Ploud`. Pictures are saved in `build/run/clientGameTest/photos`.

With `-Pshaders`, Sodium and Iris load too, in the builds the launcher installs. Put a shader pack in `build/run/clientGameTest/shaderpacks` and turn it on in `config/iris.properties`, and `-PonlyTest=WoodlandShadeTest` photographs the fog at the valley's edge, the hours, the lamps at night and an isle under it. The dedicated server test, `WoodlandServeTest`, needs `-Peula`, which says you agree to the [Minecraft EULA](https://aka.ms/MinecraftEULA).

## Checks

Every pull request must pass Build, Server boot, Client boot, Art review, AI disclosure and Co-authors. `build` also runs:

- **Checkstyle** (`config/checkstyle/checkstyle.xml`): one broken rule fails it.
- **Names** (`config/names/check_names.py`): files and the three languages must agree, and nothing in `locked.json` may vanish or change. After adding something, run `python config/names/check_names.py --update` and commit the list with it.
- **Length** (`config/sizes/check_sizes.py`): at most 600 lines to a Java file.

### About the messages

CI is a little dry. Every message says which file, what is wrong and how to mend it, and the joke is always on the line of code, never on whoever wrote it. If one is wrong or makes no sense, open an issue.

## Commits and pull requests

Commit messages and titles take a Conventional Commits prefix (`feat:`, `fix:`, `docs:`, `style:`, `refactor:`, `test:`, `chore:`) and a short description in Traditional Chinese. Fill in the template. If the save format changes, say what happens to old saves.

## Releases

Change `version` in `gradle.properties`, merge it through a pull request, then push the matching tag `vX.Y.Z`. Every check runs again on that commit, and if one fails nothing is published.

## Licence

**AGPL-3.0-only**, by **Keeiv**. Contributions are under the same licence, and contributors keep their copyright notices.
