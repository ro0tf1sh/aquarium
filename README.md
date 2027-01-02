<p align="center"><img src="docs/reef.webp" alt="Eight seconds of the reef by day: shoals cross the tank, light moves over the sand and a whale passes behind the rocks" width="100%"></p>

# Aquarium

A calm coral reef for the desktop. It follows the time of day, and if you let it, it moves with the music the
computer plays. The reef grows anew at every start. Shoals, a dozen kinds of fish, jellyfish, garden eels and a
crab live in it. Now and then a guest passes through (a whale, a shark, a turtle) or something from another era
sinks to the ground (a record, floppy disks, a cassette, a television, a tape head, a bottle).

Everything is computed while you watch: the rock, the corals, the fish and the light that falls through the moving
waves. There are no pictures, models or sounds in the program. The graphics card draws it all. If the card cannot be
used, the program falls back to a simpler, flat tank drawn in software.

<p align="center"><img src="docs/night.jpg" alt="The reef at night: glowing jellyfish, coloured fish in the dark, a television with a page of text" width="100%"></p>
<p align="center"><img src="docs/cats.jpg" alt="Cat cinema: bright yellow fish near the glass" width="100%"></p>

## Install

Version 2.0.2 comes as a package for Debian 13 (trixie) on x86-64, on the
[releases page](https://github.com/ro0tf1sh/aquarium/releases). It installs the Java runtime it needs and puts
"Aquarium" into the menu of the desktop, with the entries "In a window", "Cat cinema" and "With music".

```sh
sudo apt install ./aquarium_2.0.2-1_amd64.deb
```

After that `aquarium` starts it from a terminal, with the options below.

## Requirements

To build it yourself:

- Java 21 or newer
- Linux on x86-64 (the fetch script loads the Linux build of the graphics library)
- OpenGL 3.3 for the reef; without it the program shows a simpler, flat tank. Integrated graphics are enough: if the
  card cannot keep up, the picture is worked out a little coarser

## Build and run

```sh
./fetch-libs.sh   # once: loads LWJGL 3.4.3 into lib/ and checks every file against a pinned SHA-256
./build.sh
./run.sh
```

`packaging/build-deb.sh` builds the package for Debian from that.

## First steps

1. **Start it.** Choose "Aquarium" in the menu of the desktop, or type `aquarium --fullscreen` in a terminal.
   The tank fills the screen. `F` switches between fullscreen and a window, `Esc` closes it.
2. **Let it be.** The tank shows the time of day of your clock: light by day, dark with glowing jellyfish at
   night. Every few minutes a guest passes through or something sinks to the ground. `1` to `9` call a guest
   at once.
3. **Switch the music on.** Press `M` while some program plays music. A burst of bubbles answers, and from
   then on bubbles rise with the beat. The tank remembers this: the next start has the music on, until you
   press `M` again.
4. **Feed them.** Click into the water, or tap it on a touch screen, and crumbs sink down; the fish nearby come for them.
5. **Work next to it.** In fullscreen the tank stays where it is when you click into another window, for
   example on a second screen.
6. **For the cat.** `C` switches the cat cinema on: three bright fish that flee from the pointer, or from a
   paw on a touch screen.

## Options

| Option | Meaning |
|---|---|
| `--fullscreen` | start in fullscreen |
| `--screen NAME` | start in fullscreen on this screen, for example `DP-1`, or its number; a wrong name lists the screens there are (not with `--software`) |
| `--cats` | cat cinema: three bright fish join the others, dart about and flee from the pointer |
| `--music` | the tank listens to what the computer plays and moves with it, see below |
| `--day MINUTES` | a whole day passes in this many minutes, starting at the time of `--hour` or at the local time |
| `--summon name,name` | guests that are there from the start: `whale`, `shark`, `turtle`, `record`, `floppies`, `cassette`, `television`, `tapehead`, `bottle` |
| `--pace X` | time between guests, 1 = often, 10 = rarely |
| `--hour H` | time of day in the tank, 0 to 24 (default: local time) |
| `--pixel` | draw the finds from another era as picture elements |
| `--fps N` | frames per second, 5 to 120 (default 30) |
| `--seed N` | the same number gives the same tank |
| `--software` | let the processor draw a simpler, flat tank instead of the graphics card |
| `--snapshot FILE [--at SECONDS] [--size WxH]` | render one frame to a PNG without opening a window |

## Keys

| Key | Action |
|---|---|
| F or F11 | fullscreen |
| C | cat cinema on and off |
| M | music on and off |
| P | pixel look for the finds |
| 1 to 9 | call a guest |
| Space | pause |
| Esc or Q | quit |
| Click or tap | feed the fish (not in the cat cinema, where the pointer is the paw) |

Nothing is computed or drawn while the window is minimised.

## Music

<p align="center"><img src="docs/music.jpg" alt="The reef with music: bubbles rise and the shafts of light are brighter" width="100%"></p>

With `--music`, or after the key M, the tank listens to what the computer is playing, whichever program plays
it. Every beat sends bubbles up, the fish hop, the jellyfish pulse and the light breathes with it, and the louder it
gets the more the plants sway and the faster the shoals swim. When the music stops the tank is as calm as before.

For this the program reads the output of the sound server through `parec` (package `pulseaudio-utils`) or
`pw-record` (package `pipewire-bin`), whichever is there. If the sound moves to another output, the tank finds it again after a quarter of a minute of silence. The sound is turned into two numbers, how loud it is
and whether a beat just fell, and thrown away. Nothing is stored and nothing leaves the program. The key M is remembered: switched on once, the
music is on at the next start too, until M switches it off again. Before that, and without `--music`, nothing is
read at all.

## The day in the tank

<p align="center"><img src="docs/dawn.jpg" alt="The reef in the evening: red light under the surface, a whale passes" width="100%"></p>

The tank keeps the time of the clock. Around noon the light falls deep into the water. While the sun stands
low, in the morning and in the evening, the water near the surface turns warm. At night it is dark: the
jellyfish glow, some corals shine in the dark, the shoal swims slower and lower, and guests come less often. `--hour` holds one time
of day, `--day 10` lets a whole day pass in ten minutes.

## Licence

MIT, see [LICENSE](LICENSE). The graphics library LWJGL is not part of this repository; the package for
Debian contains it unchanged. Its licence and the licences of the libraries built into it are in
[licenses/](licenses), see [NOTICE](NOTICE).
