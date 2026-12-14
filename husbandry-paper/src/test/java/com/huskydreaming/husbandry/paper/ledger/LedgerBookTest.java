package com.huskydreaming.husbandry.paper.ledger;

import static org.assertj.core.api.Assertions.assertThat;

import com.huskydreaming.husbandry.api.model.Samples;
import com.huskydreaming.husbandry.api.model.genetics.Sex;
import com.huskydreaming.husbandry.api.model.genetics.Trait;
import com.huskydreaming.husbandry.core.service.ledger.AnimalPage;
import com.huskydreaming.husbandry.core.service.ledger.Parent;
import com.huskydreaming.husbandry.core.service.ledger.RareTraitState;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.inventory.Book;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

class LedgerBookTest {

    private static final Map<Trait, Integer> GRADES = Map.of(Trait.SIZE, 4, Trait.YIELD, 3, Trait.FERTILITY, 5);

    @Test
    void aBredAnimalsPageShowsItsStarsAndParents() {
        var page = new AnimalPage(Samples.BRAMBLE, "Bramble", "sheep", Sex.FEMALE, 2, GRADES,
                new Parent(Samples.DAISY, "Daisy", true), new Parent(Samples.OLD_TOM, "Old Tom", false),
                "golden_fleece", RareTraitState.CARRIED);

        assertThat(text(LedgerBook.render(page))).isEqualTo("""
                Bramble ♀
                Sheep · Generation 2

                Size ★★★★☆
                Wool ★★★☆☆
                Fertility ★★★★★

                Mother Daisy
                Father Old Tom (died)

                ✦ Carries a hidden trait""");
    }

    @Test
    void anUnnamedFounderIsCalledByItsSpecies() {
        var page = new AnimalPage(UUID.randomUUID(), null, "cow", Sex.MALE, 0, GRADES, null, null, "rich_milk",
                RareTraitState.SHOWN);

        assertThat(text(LedgerBook.render(page))).isEqualTo("""
                Cow ♂
                Founder

                Size ★★★★☆
                Milk ★★★☆☆
                Fertility ★★★★★

                Parents unknown

                ✦ Rich milk""");
    }

    @Test
    void unnamedParentsAndNoRareTrait() {
        var page = new AnimalPage(UUID.randomUUID(), "Cluck", "chicken", Sex.FEMALE, 1, Map.of(Trait.SIZE, 1),
                new Parent(UUID.randomUUID(), null, true), new Parent(UUID.randomUUID(), null, false),
                "double_yolk", RareTraitState.NONE);

        assertThat(text(LedgerBook.render(page))).isEqualTo("""
                Cluck ♀
                Chicken · Generation 1

                Size ★☆☆☆☆
                Eggs ☆☆☆☆☆
                Fertility ☆☆☆☆☆

                Mother unnamed
                Father unnamed (died)""");
    }

    @Test
    void theBookIsTheFarmersLedger() {
        var page = new AnimalPage(UUID.randomUUID(), null, "pig", Sex.MALE, 0, GRADES, null, null, "truffle_snout",
                RareTraitState.NONE);

        var book = LedgerBook.render(page);

        assertThat(PlainTextComponentSerializer.plainText().serialize(book.title())).isEqualTo("Farmer's Ledger");
        assertThat(book.pages()).hasSize(1);
        assertThat(text(book)).contains("Meat ★★★☆☆");
    }

    private static String text(Book book) {
        return PlainTextComponentSerializer.plainText().serialize(book.pages().getFirst());
    }
}
