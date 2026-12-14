package com.huskydreaming.husbandry.core.format;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.huskydreaming.husbandry.api.model.Samples;
import com.huskydreaming.husbandry.api.model.genetics.Genome;
import com.huskydreaming.husbandry.api.model.genetics.Sex;
import com.huskydreaming.husbandry.api.model.genetics.Trait;
import com.huskydreaming.husbandry.core.storage.CorruptDataException;
import com.huskydreaming.husbandry.core.storage.tree.DataTree;
import com.huskydreaming.husbandry.core.storage.tree.IntListValue;
import com.huskydreaming.husbandry.core.storage.tree.IntValue;
import com.huskydreaming.husbandry.core.storage.tree.StringValue;
import com.huskydreaming.husbandry.core.storage.tree.TreeValue;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LivestockFormatTest {

    @Test
    void readsBackABredAnimal() {
        var bramble = Samples.bramble();

        assertThat(LivestockFormat.read(Samples.BRAMBLE, LivestockFormat.write(bramble))).isEqualTo(bramble);
    }

    @Test
    void readsBackAFounder() {
        var founder = Samples.founder(Samples.OLD_TOM);

        assertThat(LivestockFormat.read(Samples.OLD_TOM, LivestockFormat.write(founder))).isEqualTo(founder);
    }

    @Test
    void writesTheDesignedLayout() {
        var tree = LivestockFormat.write(Samples.bramble());

        assertThat(tree.getInt("version")).isEqualTo(2);
        assertThat(tree.getString("species")).isEqualTo("sheep");
        assertThat(tree.getString("sex")).isEqualTo("female");
        assertThat(tree.getInt("generation")).isEqualTo(2);
        var genome = tree.getTree("genome");
        assertThat(genome.getIntList("size")).containsExactly(5, 3);
        assertThat(genome.getTree("rare_traits").getInt("golden_fleece")).isEqualTo(1);
        var origin = tree.getTree("origin");
        assertThat(origin.getString("kind")).isEqualTo("bred");
        assertThat(origin.getString("mother")).isEqualTo(Samples.DAISY.toString());
        assertThat(origin.getStringList("grandparents")).hasSize(2);
    }

    @Test
    void theIdComesFromTheAnimalTheDataIsOn() {
        var tree = LivestockFormat.write(Samples.bramble());
        var twin = UUID.randomUUID();

        assertThat(tree.has("id")).isFalse();
        assertThat(LivestockFormat.read(twin, tree).id()).isEqualTo(twin);
    }

    @Test
    void readsBackARam() {
        var ram = Samples.founder(Samples.OLD_TOM, Sex.MALE);

        assertThat(LivestockFormat.read(Samples.OLD_TOM, LivestockFormat.write(ram))).isEqualTo(ram);
    }

    @Test
    void animalsSavedBeforeSexesGetTheSexTheirDataSays() {
        var plain = Samples.founder(Samples.OLD_TOM).toBuilder().genome(Genome.EMPTY).build();
        var entries = new HashMap<>(LivestockFormat.write(plain).entries());
        entries.put("version", new IntValue(1));
        entries.remove("sex");

        var read = LivestockFormat.read(Samples.OLD_TOM, new DataTree(entries));

        assertThat(read.sex()).isEqualTo(LegacySex.of(Samples.OLD_TOM, "sheep", Genome.EMPTY));
        assertThat(read.toBuilder().sex(plain.sex()).build()).isEqualTo(plain);
    }

    @Test
    void refusesASexThatIsntOne() {
        var entries = new HashMap<>(LivestockFormat.write(Samples.bramble()).entries());
        entries.put("sex", new StringValue("unknown"));

        assertThatThrownBy(() -> LivestockFormat.read(Samples.BRAMBLE, new DataTree(entries)))
                .isInstanceOf(CorruptDataException.class)
                .hasMessageContaining("unknown");
    }

    @Test
    void refusesDataFromANewerVersion() {
        var entries = new HashMap<>(LivestockFormat.write(Samples.bramble()).entries());
        entries.put("version", new IntValue(LivestockFormat.VERSION + 1));

        assertThatThrownBy(() -> LivestockFormat.read(Samples.BRAMBLE, new DataTree(entries)))
                .isInstanceOf(CorruptDataException.class)
                .hasMessageContaining("version");
    }

    @Test
    void skipsTraitsThisVersionDoesntKnow() {
        var entries = new HashMap<>(LivestockFormat.write(Samples.bramble()).entries());
        var genome = new HashMap<>(((TreeValue) entries.get("genome")).tree().entries());
        genome.put("shininess", new IntListValue(List.of(1, 2)));
        entries.put("genome", new TreeValue(new DataTree(genome)));

        var read = LivestockFormat.read(Samples.BRAMBLE, new DataTree(entries));

        assertThat(read.genome().traits()).containsOnlyKeys(Trait.SIZE, Trait.YIELD, Trait.FERTILITY);
    }
}
