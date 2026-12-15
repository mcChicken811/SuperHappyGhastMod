package io.github.mcchicken811.superhappyghast.client;

import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/** A jukebox's music that moves with the ghast carrying it. */
public final class DeckMusic extends AbstractTickableSoundInstance {
    // As loud as vanilla's jukeboxes.
    private static final float VOLUME = 4.0F;

    private final DeckRegion region;
    private final BlockPos jukebox;

    /**
     * Creates the music.
     *
     * @param song the song's sound
     * @param region the ghast's region
     * @param jukebox the jukebox's position there
     */
    public DeckMusic(SoundEvent song, DeckRegion region, BlockPos jukebox) {
        super(song, SoundSource.RECORDS, SoundInstance.createUnseededRandom());
        this.region = region;
        this.jukebox = jukebox.immutable();
        this.volume = VOLUME;
        follow();
    }

    private void follow() {
        Vec3 at = region.centre(jukebox);
        x = at.x;
        y = at.y;
        z = at.z;
    }

    @Override
    public void tick() {
        if (region.ghast().isRemoved()) {
            stop();
        } else {
            follow();
        }
    }
}
