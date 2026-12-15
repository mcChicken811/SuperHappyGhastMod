package io.github.mcchicken811.superhappyghast.client;

import io.github.mcchicken811.superhappyghast.deck.DeckCell;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/** A jukebox's music that moves with the ghast carrying it. */
public final class DeckMusic extends AbstractTickableSoundInstance {
    // As loud as vanilla's jukeboxes.
    private static final float VOLUME = 4.0F;

    private final DeckCell cell;

    /**
     * Creates the music.
     *
     * @param song the song's sound
     * @param cell the jukebox's cell
     */
    public DeckMusic(SoundEvent song, DeckCell cell) {
        super(song, SoundSource.RECORDS, SoundInstance.createUnseededRandom());
        this.cell = cell;
        this.volume = VOLUME;
        follow();
    }

    private void follow() {
        Vec3 at = cell.centre();
        x = at.x;
        y = at.y;
        z = at.z;
    }

    @Override
    public void tick() {
        if (cell.ghast().isRemoved()) {
            stop();
        } else {
            follow();
        }
    }
}
