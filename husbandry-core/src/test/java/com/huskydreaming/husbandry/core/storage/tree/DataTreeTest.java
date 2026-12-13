package com.huskydreaming.husbandry.core.storage.tree;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.huskydreaming.husbandry.core.storage.CorruptDataException;
import java.util.List;
import org.junit.jupiter.api.Test;

class DataTreeTest {

    private final DataTree tree = DataTree.builder()
            .putInt("count", 3)
            .putString("name", "Daisy")
            .putIntList("copies", List.of(5, 3))
            .putTree("child", DataTree.builder().putLong("born_at", 5L).build())
            .build();

    @Test
    void readsValuesOfTheRightKind() {
        assertThat(tree.getInt("count")).isEqualTo(3);
        assertThat(tree.getIntList("copies")).containsExactly(5, 3);
        assertThat(tree.getTree("child").getLong("born_at")).isEqualTo(5L);
        assertThat(tree.findString("name")).contains("Daisy");
    }

    @Test
    void aMissingValueIsDamagedForGetButEmptyForFind() {
        assertThatThrownBy(() -> tree.getInt("missing")).isInstanceOf(CorruptDataException.class);
        assertThat(tree.findString("missing")).isEmpty();
    }

    @Test
    void aValueOfTheWrongKindIsDamagedData() {
        assertThatThrownBy(() -> tree.getString("count"))
                .isInstanceOf(CorruptDataException.class)
                .hasMessageContaining("count");
    }

    @Test
    void rejectsKeysPlatformsCantStore() {
        assertThatIllegalArgumentException().isThrownBy(() -> DataTree.builder().putInt("Bad Key", 1));
    }
}
