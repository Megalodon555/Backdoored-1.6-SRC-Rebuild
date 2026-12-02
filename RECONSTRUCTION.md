# Backdoored 1.6 reconstruction audit

**115 original modules**, **102 registered at startup**, **95 represented in the rebuild**, plus the optional Compact Gui. The original JAR was inspected statically.

Every original module inherits `Is Visible` and `Bind`; the settings column lists additional constructor options.
“Port” means implemented in the rebuild, not demonstrated byte-for-byte parity.

| Original | Category | Startup | Status | Settings | Source hooks |
| --- | --- | --- | --- | --- | --- |
| [Announcer](backdoored/client/modules/impl/chatbot/Announcer.java) | CHATBOT | Yes | Partial — Forge gameplay events, fixed messages and cooldown; legacy scripting not attached. | Movement, Block Place, Block Break, Attack Entities, Gui, Screenshot | AttackEntityEvent, BlockEvent, BreakEvent, CPacketPlayerTryUseItemOnBlock, GuiOpenEvent, ScreenshotEvent, SubscribeEvent |
| [Chat Bot](backdoored/client/modules/impl/chatbot/ChatBot.java) | CHATBOT | Yes | Partial — Matches local JSON chat rules, with the original five-second interval; does not execute JavaScript. | — | SPacketChat, SubscribeEvent |
| [Anti FOV](backdoored/client/modules/impl/client/AntiFOV.java) | CLIENT | Yes | Port | Max FOV | EntityViewRenderEvent, SubscribeEvent |
| [Better Screenshot](backdoored/client/modules/impl/client/BetterScreenshot.java) | CLIENT | Yes | Port | — | SubscribeEvent |
| [Better Sign](backdoored/client/modules/impl/client/BetterSign.java) | CLIENT | Yes | Port | — | GuiOpenEvent, SubscribeEvent |
| [BetterHighlightBox](backdoored/client/modules/impl/client/BetterHighlightBox.java) | CLIENT | Yes | Port | Width, Red, Green, Blue, Alpha | DrawBlockHighlightEvent, SubscribeEvent |
| [Camera Clip](backdoored/client/modules/impl/client/CameraClip.java) | CLIENT | Yes | Port | Distance | — |
| [Chat Filter](backdoored/client/modules/impl/client/ChatFilter.java) | CLIENT | Yes | Port | Allow Whispers, Allow Mentions, Allow Game Info | ClientChatReceivedEvent, SubscribeEvent |
| [Chat Timestamps](backdoored/client/modules/impl/client/ChatTimestamps.java) | CLIENT | Yes | Port | Seconds, Milliseconds, Hour format, Colour, Brackets | ClientChatReceivedEvent, SubscribeEvent |
| [Chunk Anim](backdoored/client/modules/impl/client/ChunkAnim.java) | CLIENT | No | Port | Duration | SubscribeEvent |
| [Debug Crosshair](backdoored/client/modules/impl/client/DebugCrosshair.java) | CLIENT | Yes | Port | — | RenderGameOverlayEvent, SubscribeEvent |
| [Extra Tab](backdoored/client/modules/impl/client/ExtraTab.java) | CLIENT | Yes | Partial — Expands the roster past 80 but uses a simplified header and list. | — | SubscribeEvent |
| [InfiniteChatLength](backdoored/client/modules/impl/client/InfiniteChatLength.java) | CLIENT | Yes | Port | — | SubscribeEvent |
| [Logout Spots](backdoored/client/modules/impl/client/LogoutSpots.java) | CLIENT | Yes | Partial — Player-list comparison and colored outlines; no floating nametags. | Red, Green, Blue, Alpha | ClientTickEvent, RenderWorldLastEvent, SubscribeEvent, TickEvent |
| [Map Tooltip](backdoored/client/modules/impl/client/MapTooltip.java) | CLIENT | Yes | Port | — | ItemTooltipEvent, RenderTooltipEvent, SubscribeEvent |
| [MsgOnToggle](backdoored/client/modules/impl/client/MsgOnToggle.java) | CLIENT | Yes | Port | — | SubscribeEvent |
| [Notifications](backdoored/client/modules/impl/client/Notifications.java) | CLIENT | Yes | Port | Visual Range, Queue | SPacketChat, SubscribeEvent |
| [Shulker Faker](backdoored/client/modules/impl/client/ShulkerFaker.java) | CLIENT | Yes | Port | — | SubscribeEvent |
| [Shulker Preview](backdoored/client/modules/impl/client/ShulkerPreview.java) | CLIENT | Yes | Partial — Renders item preview locally from the selected stack. | — | ItemTooltipEvent, RenderTooltipEvent, SubscribeEvent |
| [Anti Death Screen](backdoored/client/modules/impl/combat/AntiDeathScreen.java) | COMBAT | Yes | Partial — Suppresses an incorrect death screen only while alive. | — | GuiOpenEvent, SubscribeEvent |
| [Armor Durability Alert](backdoored/client/modules/impl/combat/ArmorDurabilityAlert.java) | COMBAT | Yes | Port | Max Damage, x, y | — |
| [Auto Crystal](backdoored/client/modules/impl/combat/AutoCrystal.java) | COMBAT | Yes | Partial — Selects end-crystal targets and uses normal placement and attacks; no original target highlight. | Place Per Tick, Place, Break, Switch, No Gapple Switch, Dont cancel mining, Place Range, Break Range, Raytrace Place Range, Min Damage | RenderWorldLastEvent, SubscribeEvent |
| [Auto Totem](backdoored/client/modules/impl/combat/AutoTotem.java) | COMBAT | Yes | Partial — Uses the open player inventory and vanilla clicks. | Always Holding, Min Health to Equip, Refill Hotbar Slot, Hotbar Slot | — |
| [Auto Trap](backdoored/client/modules/impl/combat/AutoTrap.java) | COMBAT | Yes | Partial — Normal reachable block placement; placement sequence simplified. | Range, Millisecond delay | — |
| [Auto32k](backdoored/client/modules/impl/combat/Auto32k.java) | COMBAT | Yes | Excluded — Automates access to invalidly enchanted items via a server exploit. | SecretClose | — |
| [AutoEz](backdoored/client/modules/impl/combat/AutoEz.java) | COMBAT | Yes | Partial — Keeps recent target tracking; text is editable rather than a fixed selection. | Text | AttackEntityEvent, SubscribeEvent |
| [Boat Aura](backdoored/client/modules/impl/combat/BoatAura.java) | COMBAT | Yes | Partial — Uses normal attacks, with a tick interval. | Range, Boats, Minecarts | — |
| [Bow Spam](backdoored/client/modules/impl/combat/BowSpam.java) | COMBAT | Yes | Excluded — The original forges movement and teleport confirmation packets. | Delay | — |
| [Godmode Crystal Remover](backdoored/client/modules/impl/combat/GodmodeCrystalRemover.java) | COMBAT | No | Partial — Removes stale local crystal entities using the client sound event. | — | SPacketSoundEffect, SoundEvents, SubscribeEvent |
| [Hole Filler](backdoored/client/modules/impl/combat/HoleFiller.java) | COMBAT | Yes | Partial — Uses normal, reachable placement; visits one hole per action. | Radius, Range | — |
| [HopperAura](backdoored/client/modules/impl/combat/HopperAura.java) | COMBAT | Yes | Partial — Uses normal mining and optional rotation; no paired packet shortcut. | Distance, LockRotations, Break Own | CPacketPlayerDigging, PlayerInteractEvent, SubscribeEvent |
| [InvisDetect](backdoored/client/modules/impl/combat/InvisDetect.java) | COMBAT | Yes | Port | — | PlaySoundAtEntityEvent, SoundEvents, SubscribeEvent |
| [Kill Aura](backdoored/client/modules/impl/combat/KillAura.java) | COMBAT | Yes | Port | Range, 32k Only, Players only, Delay in ticks | — |
| [Middle Click Inv See](backdoored/client/modules/impl/combat/MiddleClickInvSee.java) | COMBAT | Yes | Partial — Shows publicly synchronized equipment in a read-only screen. | — | MouseEvent, SubscribeEvent |
| [Strength Pot Detect](backdoored/client/modules/impl/combat/StrengthPotDetect.java) | COMBAT | Yes | Port | — | — |
| [Surround](backdoored/client/modules/impl/combat/Surround.java) | COMBAT | Yes | Partial — Builds support and an obsidian ring at the original feet-level anchor, then disables when the player leaves it. | — | — |
| [Web Aura](backdoored/client/modules/impl/combat/WebAura.java) | COMBAT | Yes | Partial — Places a web using normal interactions; neighbor placement simplified. | Range, Only in hole | — |
| [Anti Lag](backdoored/client/modules/impl/exploit/AntiLag.java) | EXPLOIT | Yes | Partial — Deduplicates sounds at playback instead of intercepting network packets. | Anti Sound | ActionEvent, SPacketSoundEffect, SoundEvent, SubscribeEvent |
| [CoordTpExploit](backdoored/client/modules/impl/exploit/CoordTpExploit.java) | EXPLOIT | Yes | Excluded — Derives remote player positions from an unintended server disclosure. | Mode, Min Distance | — |
| [Entity Control](backdoored/client/modules/impl/exploit/EntityControl.java) | EXPLOIT | Yes | Excluded — The original changes the client steering-authority check for mounts. | Do Pig AI | — |
| [Entity Desync](backdoored/client/modules/impl/exploit/EntityDesync.java) | EXPLOIT | No | Excluded — Desynchronizes riding state with the server. | Send Entity Movement Packets | — |
| [Fake Creative](backdoored/client/modules/impl/exploit/FakeCreative.java) | EXPLOIT | Yes | Partial — Local read-only item palette; never changes the player's actual mode. | — | — |
| [Foot Spam](backdoored/client/modules/impl/exploit/FootSpam.java) | EXPLOIT | Yes | Excluded — The original repeatedly sends animation traffic to impose sound spam on other players. | Delay | — |
| [God Mode](backdoored/client/modules/impl/exploit/GodMode.java) | EXPLOIT | Yes | Excluded — Exploits death or portal state for invulnerability. | Portal God Mode, Spoof Death | — |
| [Hausemaster Finder](backdoored/client/modules/impl/exploit/HausemasterFinder.java) | EXPLOIT | Yes | Partial — Observes only the roster visible to the client. | Max Player Count | SPacketPlayerListItem, SubscribeEvent |
| [Map Spam](backdoored/client/modules/impl/exploit/MapSpam.java) | EXPLOIT | No | Excluded — Attempts to disrupt server map state. | Delay | — |
| [NoSwing](backdoored/client/modules/impl/exploit/NoSwing.java) | EXPLOIT | Yes | Partial — Hides first-person swing locally instead of suppressing outgoing animation traffic. | — | CPacketAnimation, SubscribeEvent |
| [Offhand Lag](backdoored/client/modules/impl/exploit/OffhandLag.java) | EXPLOIT | Yes | Excluded — Targets server or client availability. | — | — |
| [PacketMine](backdoored/client/modules/impl/exploit/PacketMine.java) | EXPLOIT | Yes | Excluded — Uses mining packet manipulation to evade normal mining progression. | — | — |
| [Ping Spoof](backdoored/client/modules/impl/exploit/PingSpoof.java) | EXPLOIT | Yes | Excluded — Manipulates the connection's keepalive exchange. | Delay | — |
| [Popbob S3x Dupe](backdoored/client/modules/impl/exploit/PopbobS3xDupe.java) | EXPLOIT | Yes | Partial — Local skin and name preview, not an item duplication operation. | — | PlayerEvent, SubscribeEvent |
| [Secret Close](backdoored/client/modules/impl/exploit/SecretClose.java) | EXPLOIT | Yes | Excluded — Keeps a server-side container open for access to invalid items. | Range Render, AutoOff | — |
| [Secret Open](backdoored/client/modules/impl/exploit/SecretOpen.java) | EXPLOIT | No | Excluded — Depends on the exploit container state for reopening views. | — | — |
| [Server Crasher](backdoored/client/modules/impl/exploit/ServerCrasher.java) | EXPLOIT | Yes | Excluded — Targets server availability. | Mode | — |
| [SoundCoordLogger](backdoored/client/modules/impl/exploit/SoundCoordLogger.java) | EXPLOIT | Yes | Port | — | SPacketEffect, SubscribeEvent |
| [Vanish Detector](backdoored/client/modules/impl/exploit/VanishDetector.java) | EXPLOIT | Yes | Excluded — Uses unintended player-list data to reveal players hidden by a server. | — | — |
| [Auto Reply](backdoored/client/modules/impl/misc/AutoReply.java) | MISC | Yes | Partial — Replies to vanilla private messages, without matching arbitrary chat. | Text | ClientChatReceivedEvent, SubscribeEvent |
| [Chat Append](backdoored/client/modules/impl/misc/ChatAppend.java) | MISC | Yes | Port | — | CPacketChatMessage, SubscribeEvent |
| [Disconenct](backdoored/client/modules/impl/misc/Disconenct.java) | MISC | Yes | Port | — | — |
| [Donkey Drop](backdoored/client/modules/impl/misc/DonkeyDrop.java) | MISC | No | Partial — Drops cargo from the current mount container using normal inventory clicks. | — | — |
| [Grab Coords](backdoored/client/modules/impl/misc/GrabCoords.java) | MISC | Yes | Port | — | — |
| [GreenText](backdoored/client/modules/impl/misc/GreenText.java) | MISC | Yes | Port | — | ClientChatEvent, SubscribeEvent |
| [ReloadSoundSystem](backdoored/client/modules/impl/misc/ReloadSoundSystem.java) | MISC | Yes | Port | — | — |
| [Skin Derp](backdoored/client/modules/impl/misc/SkinDerp.java) | MISC | Yes | Port | Speed | — |
| [Visual Range](backdoored/client/modules/impl/misc/VisualRange.java) | MISC | Yes | Partial — Client player tracking with private or public messaging. | Color, Mode | — |
| [BoatFly](backdoored/client/modules/impl/movement/BoatFly.java) | MOVEMENT | Yes | Excluded — The original alters riding and movement state using spoofed server-bound packets. | — | — |
| [ElytraFlight](backdoored/client/modules/impl/movement/ElytraFlight.java) | MOVEMENT | Yes | Partial — Glide motion modes without forced ability changes or raw packet injection. | Mode, Boost-Speed, Flight-Speed, Control-Speed | CPacketEntityAction |
| [Fast Ice](backdoored/client/modules/impl/movement/FastIce.java) | MOVEMENT | Yes | Port | Speed (0.6 is best) | — |
| [Gui Move](backdoored/client/modules/impl/movement/GuiMove.java) | MOVEMENT | Yes | Partial — Movement in container screens; original all-screen scope and arrow look not complete. | — | SubscribeEvent |
| [No Slow](backdoored/client/modules/impl/movement/NoSlow.java) | MOVEMENT | Yes | Partial — Local water movement adjustment, not the original water hook. | Water Speed | SubscribeEvent |
| [Packet Fly](backdoored/client/modules/impl/movement/PacketFly.java) | MOVEMENT | Yes | Excluded — Uses a crafted packet sequence to break the server's movement assumptions. | — | — |
| [Phase](backdoored/client/modules/impl/movement/Phase.java) | MOVEMENT | Yes | Excluded — Leverages collision and movement inconsistencies to pass through blocks. | — | — |
| [Pull Down](backdoored/client/modules/impl/movement/PullDown.java) | MOVEMENT | Yes | Port | Speed | LivingEvent, LivingJumpEvent, SubscribeEvent |
| [Speed](backdoored/client/modules/impl/movement/Speed.java) | MOVEMENT | Yes | Port | Only Forward, Preset(Options below for Custom), Jump height, Ground Boost, In Air Boost | SubscribeEvent |
| [Anti Bed Trap](backdoored/client/modules/impl/player/AntiBedTrap.java) | PLAYER | Yes | Partial — Cancels local bed interactions instead of suppressing server messages. | — | SPacketUseBed, SubscribeEvent |
| [Auto Wither](backdoored/client/modules/impl/player/AutoWither.java) | PLAYER | Yes | Partial — Builds the original shape through sequential, reachable interactions. | — | SubscribeEvent |
| [AutoSign](backdoored/client/modules/impl/player/AutoSign.java) | PLAYER | No | Partial — Places a sign and submits the fixed original text through the vanilla editor. | — | CPacketUpdateSign |
| [Chat Modifier](backdoored/client/modules/impl/player/ChatModifier.java) | PLAYER | Yes | Port | Emphasize, Reverse, Chav, JustLearntEngrish, L33t, Disabled, Fancy | CPacketChatMessage, SubscribeEvent |
| [Chunk Logger](backdoored/client/modules/impl/player/ChunkLogger.java) | PLAYER | No | Partial — Scans loaded chest tiles and appends local log entries. | — | ChunkEvent, SPacketChunkData, SubscribeEvent |
| [ConstantQMain](backdoored/client/modules/impl/player/ConstantQMain.java) | PLAYER | Yes | Port | Only in end | — |
| [Fake Item](backdoored/client/modules/impl/player/FakeItem.java) | PLAYER | Yes | Partial — Locks a real local hotbar slot rather than spoofing a held-item packet. | — | CPacketHeldItemChange, SubscribeEvent |
| [Fake Rotation](backdoored/client/modules/impl/player/FakeRotation.java) | PLAYER | Yes | Partial — Modifies only the local rendering pose. | — | CPacketPlayer, SubscribeEvent |
| [FastPlace](backdoored/client/modules/impl/player/FastPlace.java) | PLAYER | Yes | Port | Whitelist | — |
| [Hotbar Replenish](backdoored/client/modules/impl/player/HotbarReplenish.java) | PLAYER | No | Port | Cooldown in ticks, Min Stack Size (percent) | — |
| [Instant Portal](backdoored/client/modules/impl/player/InstantPortal.java) | PLAYER | Yes | Partial — Supports configured portal timing for the local integrated-server player. | Cooldown, Wait Time | SubscribeEvent |
| [Inventory Preview](backdoored/client/modules/impl/player/InventoryPreview.java) | PLAYER | Yes | Port | x, y | — |
| [Liquid Interact](backdoored/client/modules/impl/player/LiquidInteract.java) | PLAYER | Yes | Partial — Fluid ray tracing when using an empty bucket. | — | SubscribeEvent |
| [No Break Delay](backdoored/client/modules/impl/player/NoBreakDelay.java) | PLAYER | Yes | Port | — | — |
| [Pickup Tweaks](backdoored/client/modules/impl/player/PickupTweaks.java) | PLAYER | Yes | Partial — Labels items client-side; pickup rules apply to the local integrated-server player. | Pickup Delay, No Pikcup | EntityItemPickupEvent, SubscribeEvent |
| [Rotation Lock](backdoored/client/modules/impl/player/RotationLock.java) | PLAYER | Yes | Port | Facing | — |
| [Scaffold](backdoored/client/modules/impl/player/Scaffold.java) | PLAYER | Yes | Partial — Targets the block below the player's collision box. Radius 0 keeps placement in that column; Down and Tower are available. | Radius, Down, Tower | LivingEvent, LivingJumpEvent, LivingUpdateEvent, SubscribeEvent |
| [Spammer](backdoored/client/modules/impl/player/Spammer.java) | PLAYER | Yes | Excluded — The original has modes dedicated to repeatedly flooding server chat. | Mode, Delay | — |
| [Twerk](backdoored/client/modules/impl/player/Twerk.java) | PLAYER | Yes | Partial — Alternates normal sneak input rather than constructing raw action packets. | Chat log | CPacketEntityAction |
| [Anti Overlay](backdoored/client/modules/impl/render/AntiOverlay.java) | RENDER | Yes | Port | Fire, Blocks, Water | RenderBlockOverlayEvent, SubscribeEvent |
| [Chest ESP](backdoored/client/modules/impl/render/ChestESP.java) | RENDER | Yes | Port | No Nether, Chams, Outlines, Chests, Ender Chests, Beds, Chests R, Chests G, Chests B, Chests A, Beds R, Beds G, Beds B, Beds A, E Chests R, E Chests G, E Chests B, E Chests A | RenderWorldLastEvent, SubscribeEvent |
| [Csgo esp](backdoored/client/modules/impl/render/CsgoEsp.java) | RENDER | No | Port | r, g, b, a, Line Width | RenderGameOverlayEvent, SubscribeEvent |
| [Full Bright](backdoored/client/modules/impl/render/FullBright.java) | RENDER | Yes | Port | — | SubscribeEvent |
| [Hitbox ESP](backdoored/client/modules/impl/render/HitboxESP.java) | RENDER | Yes | Port | Show friends hitbox, Show others hitbox | RenderWorldLastEvent, SubscribeEvent |
| [Hole ESP](backdoored/client/modules/impl/render/HoleESP.java) | RENDER | Yes | Partial — Draws block outlines with the original options; vertical scan is bounded. | Hole Radius, Hole height 3, Whitelist, Max Y | RenderWorldLastEvent, SubscribeEvent |
| [Mob Owner](backdoored/client/modules/impl/render/MobOwner.java) | RENDER | Yes | Partial — Displays owner of the targeted pet using local network information. | — | — |
| [No Fireworks](backdoored/client/modules/impl/render/NoFireworks.java) | RENDER | Yes | Port | — | SubscribeEvent |
| [No Fog](backdoored/client/modules/impl/render/NoFog.java) | RENDER | Yes | Port | — | EntityViewRenderEvent, SubscribeEvent |
| [No Hands](backdoored/client/modules/impl/render/NoHands.java) | RENDER | Yes | Port | Blacklist, Mainhand Offset, Offhand Offset | RenderSpecificHandEvent, SubscribeEvent |
| [No Render](backdoored/client/modules/impl/render/NoRender.java) | RENDER | Yes | Partial — Forge overlay filters and client particle suppression; no change to explosion physics. | Stop Explosions, Stop Particles, helmet, portal, crosshair, bosshealth, bossinfo, armor, health, food, air, hotbar, experience, text, horse health, horse jump, chat, playerlist, potion icon, subtitles, fps graph, vignette | RenderGameOverlayEvent, SPacketExplosion, SPacketParticles, SubscribeEvent |
| [Rainbow Enchant](backdoored/client/modules/impl/render/RainbowEnchant.java) | RENDER | Yes | Port | — | — |
| [ClickGui](backdoored/client/modules/impl/ui/ClickGui.java) | UI | Yes | Partial — Original panel layout, colors and interactions, including session-wide panel layering and expanded settings. | — | — |
| [Coordinates](backdoored/client/modules/impl/ui/Coordinates.java) | UI | Yes | Port | x, y | — |
| [Csgo Gui](backdoored/client/modules/impl/w/ui/CsgoGui.java) | UI | No | Original stub — its draw call specifies a zero-area rectangle. | — | — |
| [Gui 2](backdoored/client/modules/impl/w/ui/Gui2.java) | UI | No | Partial — Uses the original WIP palette in an alternate compact panel layout. | — | — |
| [Hud](backdoored/client/modules/impl/w/ui/Hud.java) | UI | Yes | Partial — Renders at the original experience overlay stage; includes icon, watermark, alignment and the original rainbow timing. Alphabetical sorting is functional. | Icon, Watermark, Module List, Mod Align, Custom-x, Custom-y, Mod Order, Rainbow Colour | RenderGameOverlayEvent, SubscribeEvent |
| [LateMattGui](backdoored/client/modules/impl/w/ui/LateMattGui.java) | UI | Yes | Partial — Uses its original translucent palette and category columns in a separate screen. | — | — |
| [Radar](backdoored/client/modules/impl/ui/Radar.java) | UI | No | Partial — Uses the original positions, spacing and color options. | x, y, Text Height, r, g, b, a | — |
| [Swing](backdoored/client/modules/impl/w/ui/Swing.java) | UI | Yes | Partial — Separate desktop chat/console/module-list window on the Swing event thread. | Show Chat | — |
| [Tab Gui](backdoored/client/modules/impl/w/ui/TabGui.java) | UI | Yes | Port | x, y | InputEvent, KeyInputEvent, SubscribeEvent |
| [Time](backdoored/client/modules/impl/ui/Time.java) | UI | Yes | Port | Ingame Time, Radius, x, y, Circle Accuracy | — |

## Other entry points

- Original startup lists 16 command classes. The rebuilt `/bd` command and the configurable chat prefix (`.` by default; `-` remains accepted) expose `fakemsg`, `friend`, `help`, `prefix`, `spectate`, `toggle`, `save`, `nomadbase`, `load`, `bind`, `fakeplayer`, `import`, `viewinv`, `unbind`, `drawn` and `builder`.
- `viewinv` shows data actually synchronized to the client. `fakeplayer` and `fakemsg` are local. `builder` and `nomadbase` use normal reachable interactions. `/bd import` takes an explicit local file path.
- [`backdoored/client/i`](backdoored/client/i) contains the original ClickGui, rendering, dragging and input.
- [`backdoored/client/modules/impl/w/ui`](backdoored/client/modules/impl/w/ui) contains the HUD and alternate GUI modules.
- [`backdoored/client/w/c.java`](backdoored/client/w/c.java) saves `Hacks`, `EnumCategory` and `Commands` in `Backdoored/config.json`.
- [`backdoored/client/q/x/c.java`](backdoored/client/q/x/c.java) stores the local `Backdoored/friends.txt` list.
- [`com/backdoored/mixin`](com/backdoored/mixin) contains original hooks. The current build uses Forge events plus a [render-only coremod](src/main/java/com/backdoored/client/core/VisualTransformer.java).
- The rebuild includes the original standard icon, inventory slot texture and local preview skin.
- The original login UI, network cape lists, crash-report sender, native DLL, Discord RPC and hardware license are absent from this build.

### Hook inventory

| Configured in the original JAR | Rebuilt counterpart |
| --- | --- |
| [MixinAbstractClientPlayer](com/backdoored/mixin/MixinAbstractClientPlayer.java) | Local skin preview in VisualCore. |
| [MixinBlock](com/backdoored/mixin/MixinBlock.java) | No direct replacement for this original hook. |
| [MixinBlockLadder](com/backdoored/mixin/MixinBlockLadder.java) | No direct replacement for this original hook. |
| [MixinBlockLiquid](com/backdoored/mixin/MixinBlockLiquid.java) | Client liquid ray tracing with an empty bucket. |
| [MixinBlockShulkerBox](com/backdoored/mixin/MixinBlockShulkerBox.java) | Forge tooltip/preview renderer; changes are local. |
| [MixinChunkRenderContainer](com/backdoored/mixin/MixinChunkRenderContainer.java) | Chunk-animation draw hook in VisualCore. |
| [MixinCrashReport](com/backdoored/mixin/MixinCrashReport.java) | Original crash-report sender not bundled. |
| [MixinEntity](com/backdoored/mixin/MixinEntity.java) | Portal timing in local worlds and Forge rendering events. |
| [MixinEntityItem](com/backdoored/mixin/MixinEntityItem.java) | Local-world item toss/pickup events and age labels. |
| [MixinEntityLivingBase](com/backdoored/mixin/MixinEntityLivingBase.java) | No direct replacement for this original hook. |
| [MixinEntityPig](com/backdoored/mixin/MixinEntityPig.java) | The original steering override is excluded. |
| [MixinEntityPlayer](com/backdoored/mixin/MixinEntityPlayer.java) | Local-world settings and standard player input events. |
| [MixinEntityPlayerMP](com/backdoored/mixin/MixinEntityPlayerMP.java) | Local integrated-server player tick only, no remote server changes. |
| [MixinEntityPlayerSP](com/backdoored/mixin/MixinEntityPlayerSP.java) | Forge input/tick events for movement and local actions. |
| [MixinEntityRenderer](com/backdoored/mixin/MixinEntityRenderer.java) | Camera rays/distance in VisualCore and Forge fog/FOV events. |
| [MixinGuiConnecting](com/backdoored/mixin/MixinGuiConnecting.java) | No direct replacement for this original hook. |
| [MixinGuiMainMenu](com/backdoored/mixin/MixinGuiMainMenu.java) | Forge menu entry for ClickGui; legacy credential UI not bundled. |
| [MixinGuiPlayerTabOverlay](com/backdoored/mixin/MixinGuiPlayerTabOverlay.java) | Forge overlay for enlarged player lists. |
| [MixinGuiScreen](com/backdoored/mixin/MixinGuiScreen.java) | No direct replacement for this original hook. |
| [MixinItem](com/backdoored/mixin/MixinItem.java) | No direct replacement for this original hook. |
| [MixinItemRenderer](com/backdoored/mixin/MixinItemRenderer.java) | Hand transforms in VisualCore and Forge hand/overlay events. |
| [MixinItemStack](com/backdoored/mixin/MixinItemStack.java) | No direct replacement for this original hook. |
| [MixinKeyBinding](com/backdoored/mixin/MixinKeyBinding.java) | No direct replacement for this original hook. |
| [MixinLayerArmorBase](com/backdoored/mixin/MixinLayerArmorBase.java) | No direct replacement for this original hook. |
| [MixinMinecraft](com/backdoored/mixin/MixinMinecraft.java) | No direct replacement for this original hook. |
| [MixinNetHandlerPlayClient](com/backdoored/mixin/MixinNetHandlerPlayClient.java) | No direct replacement for this original hook. |
| [MixinNetworkManager](com/backdoored/mixin/MixinNetworkManager.java) | Original packet-interception hooks not bundled. |
| [MixinNewGuiChat](com/backdoored/mixin/MixinNewGuiChat.java) | Expandable local chat history. |
| [MixinRenderChunk](com/backdoored/mixin/MixinRenderChunk.java) | Render-chunk position hook in VisualCore. |
| [MixinRenderGlobal](com/backdoored/mixin/MixinRenderGlobal.java) | No direct replacement for this original hook. |
| [MixinRenderItem](com/backdoored/mixin/MixinRenderItem.java) | Enchantment tint hook in VisualCore. |
| [MixinRenderPig](com/backdoored/mixin/MixinRenderPig.java) | No direct replacement for this original hook. |
| [MixinScreenshotHelper](com/backdoored/mixin/MixinScreenshotHelper.java) | Forge screenshot hook and background writer. |
| [MixinVisGraph](com/backdoored/mixin/MixinVisGraph.java) | No direct replacement for this original hook. |
| [MixinWorldClient](com/backdoored/mixin/MixinWorldClient.java) | Firework rendering hook in VisualCore; local world event listener. |
| [MixinWorldProviderHell](com/backdoored/mixin/MixinWorldProviderHell.java) | No direct replacement for this original hook. |

### Original textures

| Texture | Bundled |
| --- | --- |
| `backdoored-standard-client.png` | Yes |
| `cape.png` | No |
| `cape_backdoored.png` | No |
| `cape_backdoored_dev.png` | No |
| `dev-donor-client.png` | No |
| `inv_slot.png` | Yes |
| `plebcape.png` | No |
| `popbob.png` | Yes |
| `prelives_warhammer.png` | No |
| `stevepig.png` | No |
| `white.png` | Yes |

## Running the rebuilt client

- Build with JDK 8 and `./gradlew build` (`.\gradlew.bat build` on Windows).
- Install `build/libs/backdoored-1.6-rebuilt.jar` in a Minecraft 1.12.2 / Forge 14.23.5.2864 profile.
- Open ClickGui with `;` or `/bd menu`. Right-click a category to expand it, right-click a module to edit its options, drag a category header to move it. Use `/bd compact` for the optional alternate menu.
- Tab Gui uses the arrow keys to navigate, and Enter or Right to open a category or toggle a module. Better Sign restores the original four-line editor and its Done, Cancel, Shift and Clear controls.
- Chunk Logger appends to `Backdoored/ChunkLogs.txt` inside the instance's game directory. The file is created when the module first finds a chest in a loaded chunk; the line records the dimension, chunk X/Z (not block X/Z), and chest count.
- Chat Bot reads `Backdoored/chatbot.json`, a JSON object mapping text to replies, such as `{"hello": "Hi!"}`. Toggle the module off and on to reload its rules.

Regenerate this audit from the project root using `python tools/audit_original.py` (requires `javap`).
