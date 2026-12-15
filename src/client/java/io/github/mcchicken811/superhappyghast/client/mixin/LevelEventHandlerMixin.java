package io.github.mcchicken811.superhappyghast.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import io.github.mcchicken811.superhappyghast.client.DeckMusic;
import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelEventHandler;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.item.JukeboxSong;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Makes the music of a jukebox on a Happy Ghast's deck follow the ghast. */
@Mixin(LevelEventHandler.class)
abstract class LevelEventHandlerMixin {
    @ModifyVariable(method = "playJukeboxSong", at = @At("STORE"))
    private SoundInstance superhappyghast$followGhast(SoundInstance music,
            @Local(argsOnly = true) Holder<JukeboxSong> song, @Local(argsOnly = true) BlockPos pos) {
        ClientLevel level = Minecraft.getInstance().level;
        DeckRegion region = level != null ? DeckRegion.at(level, pos) : null;
        return region != null ? new DeckMusic(song.value().soundEvent().value(), region, pos) : music;
    }
}
