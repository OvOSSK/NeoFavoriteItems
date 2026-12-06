package mycraft.yuyears.neofavoriteitems.application;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.IntPredicate;
import net.minecraft.util.valueproviders.UniformInt;

public final class AutomaticToolSwitchCompatService {
    private AutomaticToolSwitchCompatService() {}

    public static UniformInt[] availableCandidateRanges(UniformInt[] ranges, IntPredicate isLocked) {
        List<UniformInt> available = new ArrayList<>(ranges.length);
        for (UniformInt range : ranges) {
            int start = range.minInclusive();
            int end = range.maxInclusive();
            for (int slot = start; slot <= end; slot++) {
                if (isLocked.test(slot)) {
                    if (start < slot) {
                        available.add(UniformInt.of(start, slot - 1));
                    }
                    start = slot + 1;
                }
            }
            if (start <= end) {
                available.add(UniformInt.of(start, end));
            }
        }
        return available.toArray(UniformInt[]::new);
    }

    public static List<Integer> availableHotbarSlots(Collection<Integer> slots, IntPredicate isLocked) {
        return slots.stream().filter(slot -> !isLocked.test(slot)).toList();
    }
}
