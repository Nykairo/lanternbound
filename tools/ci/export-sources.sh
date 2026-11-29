#!/usr/bin/env bash
# Dumps the 26.2 API surface we depend on (javap signatures and a few
# decompiled classes) to the mc-sources branch for reference.
set -u
./gradlew genSources --no-daemon -q || true
out="$(mktemp -d)"
mc_jar="$(find ~/.gradle .gradle -name 'minecraft-*.jar' -path '*26.2*' ! -name '*sources*' 2>/dev/null | head -1)"
src_jar="$(find ~/.gradle .gradle -name '*26.2*sources.jar' -path '*minecraft*' 2>/dev/null | head -1)"
echo "mc jar: $mc_jar" > "$out/INFO"
echo "sources jar: $src_jar" >> "$out/INFO"
find ~/.gradle .gradle -name '*.jar' -path '*fabric*' 2>/dev/null | sort > "$out/jars.txt"
# authlib and friends live outside the fabric folders
mojang_jars="$(find ~/.gradle -name '*.jar' \( -path '*com.mojang*' -o -path '*com.google.guava*' \) 2>/dev/null | sort | tr '\n' ':')"

classes=(
  net.minecraft.client.gui.GuiGraphicsExtractor
  net.minecraft.client.gui.screens.Screen
  net.minecraft.client.gui.components.EditBox
  net.minecraft.client.input.KeyEvent
  net.minecraft.client.input.CharacterEvent
  net.minecraft.client.input.MouseButtonEvent
  net.minecraft.client.KeyMapping
  net.minecraft.client.KeyMapping\$Category
  net.minecraft.client.Minecraft
  net.minecraft.client.User
  net.minecraft.client.Options
  net.minecraft.client.gui.Gui
  net.minecraft.client.DeltaTracker
  net.minecraft.client.renderer.RenderPipelines
  net.minecraft.client.resources.sounds.SimpleSoundInstance
  net.minecraft.client.resources.sounds.AbstractSoundInstance
  net.minecraft.client.sounds.SoundManager
  net.minecraft.sounds.SoundEvent
  net.minecraft.sounds.SoundSource
  net.minecraft.sounds.Music
  net.minecraft.resources.Identifier
  net.minecraft.network.chat.Component
  net.minecraft.ChatFormatting
  net.minecraft.world.scores.Scoreboard
  net.minecraft.world.scores.PlayerTeam
  net.minecraft.world.scores.Objective
  net.minecraft.world.scores.DisplaySlot
  net.minecraft.client.multiplayer.PlayerInfo
  net.minecraft.client.multiplayer.ClientPacketListener
  net.minecraft.client.multiplayer.ServerData
  com.mojang.blaze3d.platform.InputConstants
  com.mojang.blaze3d.platform.InputConstants\$Key
  com.mojang.blaze3d.platform.Window
  net.minecraft.client.gui.Font
  net.minecraft.util.StringUtil
  com.mojang.blaze3d.platform.NativeImage
  net.minecraft.client.resources.DefaultPlayerSkin
  net.minecraft.client.resources.SkinManager
  net.minecraft.world.entity.player.PlayerSkin
  net.minecraft.world.entity.player.PlayerModelType
  net.minecraft.core.ClientAsset
  net.minecraft.core.ClientAsset\$Texture
  net.minecraft.core.ClientAsset\$ResourceTexture
  net.minecraft.core.ClientAsset\$DownloadedTexture
  net.minecraft.server.Services
  net.minecraft.server.packs.resources.ResourceManager
  net.minecraft.server.packs.resources.ResourceProvider
  net.minecraft.server.packs.resources.Resource
  net.minecraft.util.Util
  com.mojang.authlib.GameProfile
  com.mojang.authlib.properties.Property
  com.mojang.authlib.properties.PropertyMap
  com.mojang.authlib.minecraft.MinecraftSessionService
  com.mojang.authlib.minecraft.MinecraftProfileTexture
  com.mojang.authlib.minecraft.MinecraftProfileTextures
  com.mojang.authlib.yggdrasil.ProfileResult
)
cp_all="$(cat "$out/jars.txt" | tr '\n' ':')$mojang_jars$mc_jar"
for c in "${classes[@]}"; do
  javap -public -cp "$cp_all" "$c" > "$out/javap_${c//\$/_}.txt" 2>&1
done
for c in net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper \
         net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry \
         net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement \
         net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements \
         net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents \
         net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents\$Game \
         net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents\$AllowGame \
         net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents \
         net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents \
         net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents \
         net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback \
         net.fabricmc.fabric.api.client.command.v2.ClientCommands ; do
  javap -public -cp "$cp_all" "$c" > "$out/javap_${c//\$/_}.txt" 2>&1
done

if [ -n "$src_jar" ]; then
  mkdir -p "$out/src"
  (cd "$out/src" && unzip -q -o "$src_jar" \
    'net/minecraft/client/gui/GuiGraphicsExtractor.java' \
    'net/minecraft/client/gui/screens/Screen.java' \
    'net/minecraft/client/gui/screens/TitleScreen.java' \
    'net/minecraft/client/gui/Gui.java' \
    'net/minecraft/client/KeyMapping.java' \
    'net/minecraft/client/resources/sounds/SimpleSoundInstance.java' \
    'net/minecraft/client/gui/components/toasts/*' \
    'net/minecraft/client/sounds/MusicManager.java' \
    'net/minecraft/sounds/Music.java' \
    'net/minecraft/sounds/SoundEvent.java' \
    'com/mojang/blaze3d/platform/InputConstants.java' \
    'net/minecraft/client/User.java' \
    'net/minecraft/client/resources/DefaultPlayerSkin.java' \
    'net/minecraft/client/resources/SkinManager.java' \
    'net/minecraft/client/renderer/texture/SkinTextureDownloader.java' \
    'net/minecraft/world/entity/player/PlayerSkin.java' \
    'net/minecraft/core/ClientAsset.java' \
    'com/mojang/blaze3d/platform/NativeImage.java' 2>/dev/null || true)
fi

cd "$out"
git init -q -b mc-sources
git config user.name "lanternbound-ci"
git config user.email "ci@softwarevault.dev"
git add -A
git commit -q -m "26.2 API reference"
git push -q -f "https://x-access-token:${GITHUB_TOKEN}@github.com/${GITHUB_REPOSITORY}.git" mc-sources
