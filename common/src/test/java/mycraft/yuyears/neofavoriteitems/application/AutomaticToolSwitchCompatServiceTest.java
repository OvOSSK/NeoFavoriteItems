package mycraft.yuyears.neofavoriteitems.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
import net.minecraft.util.valueproviders.UniformInt;
import org.junit.jupiter.api.Test;

class AutomaticToolSwitchCompatServiceTest {
    @Test
    void skipsLockedSourcesAndKeepsRemainingCandidatesInTweakerooOrder() {
        UniformInt[] ranges = {UniformInt.of(36, 39), UniformInt.of(9, 13)};
        Set<Integer> locked = Set.of(36, 38, 11, 12, 13);

        var available = AutomaticToolSwitchCompatService.availableCandidateRanges(ranges, locked::contains);

        assertEquals(List.of(37, 39, 9, 10), Arrays.stream(available)
            .flatMapToInt(range -> IntStream.rangeClosed(range.minInclusive(), range.maxInclusive()))
            .boxed()
            .toList());
    }

    @Test
    void returnsNoCandidateWhenEveryToolSourceIsLocked() {
        UniformInt[] ranges = {UniformInt.of(36, 44), UniformInt.of(9, 35)};

        assertEquals(0, AutomaticToolSwitchCompatService.availableCandidateRanges(ranges, slot -> true).length);
    }

    @Test
    void excludesProtectedHotbarDestinationsIncludingEmptyLockedSlots() {
        List<Integer> configuredDestinations = List.of(6, 3, 1);

        assertEquals(List.of(3), AutomaticToolSwitchCompatService.availableHotbarSlots(
            configuredDestinations, Set.of(1, 6)::contains));
        assertEquals(List.of(), AutomaticToolSwitchCompatService.availableHotbarSlots(
            configuredDestinations, slot -> true));
    }
}
