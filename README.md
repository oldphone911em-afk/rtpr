# FakePlayers
AFK fake players: tab list entry, body with hologram, LuckPerms rank. Only admins can move them.

## Needs
- Paper 26.3 or newer, Java 25
- PacketEvents 2.15.0+ (required)
- LuckPerms (only for ranks)

## Build
Easy way (nothing to install): upload this whole folder to a GitHub repository (keep the .github folder),
open the Actions tab, run "build", and download the FakePlayers file at the bottom of the run.

On your PC: install JDK 25 and Gradle, then run `gradle build`. The jar is in `build/libs`.

Put the jar in `plugins/` together with PacketEvents and LuckPerms, then restart.

## Commands (permission fakeplayers.admin, ops by default)
| Command | Does |
|---|---|
| /fp add Steve | Adds Steve at world spawn |
| /fp movehere Steve | Moves him to where you stand |
| /fp skin Steve Notch | Gives him another account's skin |
| /fp tp Steve | Teleports you to him |
| /fp remove Steve | Removes him |
| /fp list | Lists them |

## Ranks
Use LuckPerms itself, the same as for a real player:

    /lp user Steve parent set vip

The tab list and hologram update within 5 seconds.

## Good to know
- The server list player count is not changed.
- Fake players keep their chunk loaded.
