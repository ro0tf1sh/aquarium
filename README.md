<p align="center"><img src="docs/aquarium.png" alt="The tank by day: a shoal, loners, jellyfish, a crab and a cassette on the ground" width="100%"></p>

# Aquarium

A calm aquarium for the desktop. A shoal, a few loners, jellyfish and a crab live in it. Now and then a guest
passes through (a whale, a shark, a turtle) or something from another era sinks to the ground (a record, floppy
disks, a cassette, a television, a tape head, a bottle).

The graphics card draws the picture, so the processor stays nearly idle. If the card cannot be used, the program
falls back to drawing in software.

<p align="center"><img src="docs/cats.png" alt="Cat cinema: three bright yellow fish among the others" width="100%"></p>
<p align="center"><img src="docs/night.png" alt="The tank at night with a television on the ground" width="100%"></p>

## Install

Version 1.0 comes as a package for Debian 13 (trixie) on x86-64, on the
[releases page](https://github.com/ro0tf1sh/aquarium/releases). It installs the Java runtime it needs and puts
"Aquarium" into the menu of the desktop, with the entries "In a window" and "Cat cinema".

```sh
sudo apt install ./aquarium_1.0-1_amd64.deb
```

After that `aquarium` starts it from a terminal, with the options below.

## Requirements

To build it yourself:


- Java 21 or newer
- Linux on x86-64 (the fetch script loads the Linux build of the graphics library)
- OpenGL 3.2 for the fast path; without it the software path is used

## Build and run

```sh
./fetch-libs.sh   # once: loads LWJGL 3.4.3 into lib/ and checks every file against a pinned SHA-256
./build.sh
./run.sh
```

`packaging/build-deb.sh` builds the package for Debian from that.

## Options

| Option | Meaning |
|---|---|
| `--fullscreen` | start in fullscreen |
| `--cats` | cat cinema: three bright fish join the others, dart about and flee from the pointer |
| `--summon name,name` | guests that are there from the start: `whale`, `shark`, `turtle`, `record`, `floppies`, `cassette`, `television`, `tapehead`, `bottle` |
| `--pace X` | time between guests, 1 = often, 10 = rarely |
| `--hour H` | time of day in the tank, 0 to 24 (default: local time) |
| `--pixel` | draw the finds from another era as picture elements |
| `--fps N` | frames per second, 5 to 120 (default 30) |
| `--seed N` | the same number gives the same tank |
| `--software` | let the processor draw instead of the graphics card |
| `--snapshot FILE [--at SECONDS] [--size WxH]` | render one frame to a PNG without opening a window |

## Keys

| Key | Action |
|---|---|
| F or F11 | fullscreen |
| C | cat cinema on and off |
| P | pixel look for the finds |
| 1 to 9 | call a guest |
| Space | pause |
| Esc or Q | quit |

Nothing is computed or drawn while the window is minimised.

## Licence

MIT, see [LICENSE](LICENSE). The graphics library LWJGL is not part of this repository; the package for
Debian contains it unchanged. Its licence and the licences of the libraries built into it are in
[licenses/](licenses), see [NOTICE](NOTICE).
