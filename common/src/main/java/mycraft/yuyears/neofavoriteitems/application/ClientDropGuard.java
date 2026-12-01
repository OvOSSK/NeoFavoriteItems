package mycraft.yuyears.neofavoriteitems.application;

import mycraft.yuyears.neofavoriteitems.client.ClientInteractionFeedback;
import mycraft.yuyears.neofavoriteitems.domain.InteractionType;

public final class ClientDropGuard {
    private ClientDropGuard() {}

    public static boolean shouldBlockSelectedHotbarDrop(int selectedSlot, boolean hasSelectedItem) {
        boolean denied = InteractionGuardService.getInstance()
            .evaluate(selectedSlot, InteractionType.DROP, false, hasSelectedItem)
            .denied();
        if (denied) ClientInteractionFeedback.playDeniedSound();
        return denied;
    }
}
