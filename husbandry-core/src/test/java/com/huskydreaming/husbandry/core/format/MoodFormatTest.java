package com.huskydreaming.husbandry.core.format;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.huskydreaming.husbandry.api.model.mood.Mood;
import com.huskydreaming.husbandry.core.storage.CorruptDataException;
import com.huskydreaming.husbandry.core.storage.tree.DataTree;
import org.junit.jupiter.api.Test;

class MoodFormatTest {

    @Test
    void readsBackAMood() {
        var content = new Mood(63);

        assertThat(MoodFormat.read(MoodFormat.write(content))).isEqualTo(content);
    }

    @Test
    void storesItsLevelInVersionOne() {
        var tree = MoodFormat.write(new Mood(63));

        assertThat(tree.getInt(FormatVersion.KEY)).isEqualTo(1);
        assertThat(tree.getInt("level")).isEqualTo(63);
    }

    @Test
    void refusesAMoodFromANewerVersion() {
        var newer = DataTree.builder().putInt(FormatVersion.KEY, 2).putInt("level", 63).build();

        assertThatThrownBy(() -> MoodFormat.read(newer)).isInstanceOf(CorruptDataException.class);
    }
}
