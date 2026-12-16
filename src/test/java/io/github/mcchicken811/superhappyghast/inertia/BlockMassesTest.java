package io.github.mcchicken811.superhappyghast.inertia;

import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BlockMassesTest {
    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static List<BlockMasses.Entry> parse(String namespace, String json) {
        return BlockMasses.parse(namespace, JsonParser.parseString(json));
    }

    @Test
    void theHighestPriorityCounts() {
        String stone = "{'block': 'minecraft:stone', 'mass': %s, 'friction': 0.5}";
        List<BlockMasses.Entry> entries = new ArrayList<>(parse("superhappyghast",
                "[{'block': 'minecraft:stone', 'mass': 1, 'priority': 10}]"));
        assertEquals(1.0, BlockMasses.find(entries, Blocks.STONE.defaultBlockState()));
        // Without a priority, the namespace decides, as in Valkyrien Skies. A file can be a single entry.
        entries.addAll(parse("valkyrienskies", stone.formatted(2)));
        assertEquals(2.0, BlockMasses.find(entries, Blocks.STONE.defaultBlockState()));
        entries.addAll(0, parse("somemod", stone.formatted(3)));
        assertEquals(3.0, BlockMasses.find(entries, Blocks.STONE.defaultBlockState()));
        entries.addAll(0, parse("custom", stone.formatted(4)));
        assertEquals(4.0, BlockMasses.find(entries, Blocks.STONE.defaultBlockState()));
        assertEquals(BlockMasses.DEFAULT, BlockMasses.find(entries, Blocks.DIRT.defaultBlockState()));
    }

    @Test
    void mistakesAreRefused() {
        for (String json : new String[] {"{'mass': 5}", "{'block': 'minecraft:stone'}", "{'tag': 'NOT A NAME', 'mass': 5}",
                "{'block': 'minecraft:stone', 'mass': -5}"}) {
            assertThrows(JsonParseException.class, () -> parse("custom", json), json);
        }
    }
}
