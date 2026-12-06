# Base Finder and Chunk Scanner

Both modules are in the **Exploration** category. They share one scan engine (`scan/ScanService`).

## What they actually do
They read block data from the chunks **already loaded on your client** and score each chunk:

* **Strong evidence** - storage blocks, workstations, beds, doors, redstone parts, valuable blocks.
* **Weak evidence** - planks/bricks/concrete/wool, glass, torches, decor.
* **Tunnels** - straight 1x2 corridors of 8+ blocks with solid walls (strip mines).
* **Natural structures** (villages, mineshafts, strongholds, ancient cities, trial chambers, end cities, monuments,
  fortresses, bastions, spawners) are recognised by signature blocks and **lower** the confidence of anything
  clustered with them.

Neighbouring chunks are merged into one result. Confidence = amount of evidence x variety of evidence x
(1 - natural-structure penalty). Results under *Min Confidence* are hidden.

## Markers (drawn through terrain)
Floating `POTENTIAL BASE` label with X/Y/Z, confidence and distance, a vertical beam, and a bounding-box outline.
`/mon bases` or *Open Results* opens a searchable list; clicking a result sets a waypoint (arrow at the screen edge
when it is off-screen, cleared when you arrive).

## Commands
`/mon bases` (open list), `/mon bases rescan`, `/mon bases clear`.

## Limits (by design)
* Only chunks inside the **server's view distance** exist on your client. The status line shows how many chunks in
  your scan radius are not loaded.
* Servers with **anti-xray** hide ore/cave blocks; the scanner does not try to get around that.
* Plain stone/cobblestone/dirt builds are indistinguishable from terrain; a base needs some of the blocks above.
* Markers use the player's eye position and assume first-person view.
* Scanning is time-sliced on the main thread (chunk data is not safe to read from other threads), default 2 ms/tick.
* Results are kept in memory per world and dropped on disconnect or when both modules are off.
* Many servers forbid this kind of tool. Check the rules of the server you play on.

## Tests
`src/test/java/.../scan/BaseDetectionTest.java` builds synthetic sections (house, village, tunnels, natural terrain)
and checks detection, bounding boxes, merging and false-positive handling.
